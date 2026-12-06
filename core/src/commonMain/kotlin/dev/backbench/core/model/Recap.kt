package dev.backbench.core.model

import kotlinx.serialization.Serializable

/**
 * The post-lecture recap the lecturer sends to every student.
 *
 * @property takeaways short key points, already reviewed and edited by the lecturer.
 */
@Serializable
data class Recap(
    val headline: String,
    val takeaways: List<String>,
    val origin: ContentOrigin,
    val publishedAtMillis: Long,
)
