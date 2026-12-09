package org.readest.app.domain

import kotlinx.serialization.Serializable

@Serializable
enum class BookFormat {
    EPUB,
    PDF,
    MOBI,
    KF8,
    FB2,
    CBZ,
    TXT,
    HTML,
    MARKDOWN,
    AUDIOBOOK,
    UNKNOWN
}
@Serializable
data class ReadingProgress(
    val percent: Float = 0f,
    val cfi: String? = null,
    val page: Int? = null,
    val finished: Boolean = false
)

@Serializable
data class Annotation(
    val id: String,
    val selectedText: String,
    val note: String = "",
    val location: String? = null,
    val createdAtMillis: Long
)

@Serializable
data class Book(
    val id: String,
    val title: String,
    val authors: List<String> = emptyList(),
    val format: BookFormat,
    val sourcePath: String? = null,
    val addedAtMillis: Long,
    val progress: ReadingProgress = ReadingProgress(),
    val shelfIds: Set<String> = emptySet(),
    val annotations: List<Annotation> = emptyList()
) {
    val progressPercent: Int
        get() = (progress.percent.coerceIn(0f, 1f) * 100f).toInt()
}

