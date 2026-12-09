package org.readest.app.domain

import kotlinx.serialization.Serializable

@Serializable
data class CapturedArticle(
    val id: String,
    val title: String,
    val sourceUrl: String,
    val text: String,
    val capturedAtMillis: Long
)
