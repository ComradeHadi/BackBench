package dev.backbench.core.model

import kotlinx.serialization.Serializable

/** The kind of device a student joined from, shown as an icon in the joined count. */
@Serializable
enum class ClientPlatform {
    Android,
    Ios,
    Web,
    Desktop,
}
