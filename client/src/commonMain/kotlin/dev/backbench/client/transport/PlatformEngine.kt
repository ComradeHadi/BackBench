package dev.backbench.client.transport

import io.ktor.client.engine.HttpClientEngineFactory

/**
 * The HTTP engine with WebSocket support on this platform. Chosen explicitly because automatic
 * selection can pick an engine without WebSockets when several are on the classpath (on the desktop,
 * the AI client brings Apache5).
 */
internal expect val platformEngine: HttpClientEngineFactory<*>
