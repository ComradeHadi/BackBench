package dev.backbench.server.http

import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.ApplicationCall
import io.ktor.server.response.header
import io.ktor.server.response.respond
import io.ktor.server.response.respondBytes
import io.ktor.server.response.respondText
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap

/**
 * Serves the student web client (the production Kotlin/Wasm build) from the classpath, so a phone
 * that scans the QR code gets the app straight from the lecturer's laptop with no install.
 *
 * Every response carries an ETag and `Cache-Control: no-cache`: phones revalidate cheaply on every
 * visit and always run the latest build, which matters because file names are not content-hashed.
 */
class WebAssets(
    private val resourceRoot: String = "web",
    private val classLoader: ClassLoader = WebAssets::class.java.classLoader,
) {
    private val cache = ConcurrentHashMap<String, Asset>()

    /** Whether a web client build is bundled. */
    val isBundled: Boolean get() = load(INDEX) != null

    /** Responds with the asset at [path] (the index for `/`). */
    suspend fun respond(call: ApplicationCall, path: String) {
        val clean = path.trim('/').ifEmpty { INDEX }
        if (clean.split('/').any { it == ".." || it.isEmpty() }) {
            call.respond(HttpStatusCode.BadRequest)
            return
        }
        val asset = load(clean)
        when {
            asset != null -> {
                send(call, asset)
            }

            clean == INDEX -> {
                call.respondText(
                    MISSING_CLIENT_PAGE,
                    ContentType.Text.Html,
                    HttpStatusCode.ServiceUnavailable,
                )
            }

            else -> {
                call.respond(HttpStatusCode.NotFound)
            }
        }
    }

    private suspend fun send(call: ApplicationCall, asset: Asset) {
        call.response.header(HttpHeaders.CacheControl, "no-cache")
        call.response.header(HttpHeaders.ETag, asset.etag)
        if (call.request.headers[HttpHeaders.IfNoneMatch] == asset.etag) {
            call.respond(HttpStatusCode.NotModified)
        } else {
            call.respondBytes(asset.bytes, asset.contentType)
        }
    }

    private fun load(path: String): Asset? = cache[path] ?: classLoader
        .getResourceAsStream("$resourceRoot/$path")
        ?.use { it.readBytes() }
        ?.let { bytes -> Asset(bytes, contentTypeOf(path), etagOf(bytes)) }
        ?.also { cache[path] = it }

    private class Asset(val bytes: ByteArray, val contentType: ContentType, val etag: String)

    companion object {
        private const val INDEX = "index.html"

        /** MIME type for [path]; `.wasm` must be `application/wasm` for streaming compilation. */
        fun contentTypeOf(path: String): ContentType = when (path.substringAfterLast('.', "").lowercase()) {
            "html" -> ContentType.Text.Html
            "js", "mjs" -> ContentType.Application.JavaScript
            "wasm" -> ContentType("application", "wasm")
            "css" -> ContentType.Text.CSS
            "json", "map" -> ContentType.Application.Json
            "svg" -> ContentType.Image.SVG
            "png" -> ContentType.Image.PNG
            "ico" -> ContentType("image", "x-icon")
            "ttf" -> ContentType("font", "ttf")
            "otf" -> ContentType("font", "otf")
            "woff2" -> ContentType("font", "woff2")
            "xml", "cvr" -> ContentType.Application.Xml
            "txt" -> ContentType.Text.Plain
            else -> ContentType.Application.OctetStream
        }

        private fun etagOf(bytes: ByteArray): String {
            val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
            return "\"" + digest.take(ETAG_BYTES).joinToString("") { "%02x".format(it) } + "\""
        }

        private const val ETAG_BYTES = 12

        private val MISSING_CLIENT_PAGE =
            """
            <!doctype html><html lang="en"><meta charset="utf-8"><meta name="viewport" content="width=device-width">
            <title>Backbench</title><body style="font-family:sans-serif;background:#14171C;color:#ECEAE4;padding:24px">
            <h1>Backbench</h1><p>The student web app is not bundled in this build.
            Run <code>./gradlew :desktopApp:run</code>, which builds it automatically.</p></body></html>
            """.trimIndent()
    }
}
