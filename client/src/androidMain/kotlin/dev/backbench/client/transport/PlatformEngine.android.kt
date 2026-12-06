package dev.backbench.client.transport

import io.ktor.client.engine.HttpClientEngineFactory
import io.ktor.client.engine.okhttp.OkHttp

internal actual val platformEngine: HttpClientEngineFactory<*> = OkHttp
