package dev.backbench.client.transport

import io.ktor.client.engine.HttpClientEngineFactory
import io.ktor.client.engine.cio.CIO

internal actual val platformEngine: HttpClientEngineFactory<*> = CIO
