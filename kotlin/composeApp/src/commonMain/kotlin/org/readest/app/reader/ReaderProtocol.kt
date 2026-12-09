package org.readest.app.reader

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
sealed interface ReaderCommand

@Serializable
@SerialName("open")
data class OpenDocument(val sourcePath: String?, val format: String) : ReaderCommand

@Serializable
@SerialName("navigate")
data class Navigate(val location: String) : ReaderCommand

@Serializable
@SerialName("search")
data class SearchDocument(val query: String) : ReaderCommand

@Serializable
@SerialName("setTheme")
data class SetTheme(val theme: String, val fontScale: Float) : ReaderCommand

@Serializable
sealed interface ReaderEvent

@Serializable
@SerialName("locationChanged")
data class LocationChanged(val location: String, val percent: Float) : ReaderEvent

@Serializable
@SerialName("searchResult")
data class SearchResult(val location: String, val excerpt: String) : ReaderEvent

@Serializable
@SerialName("error")
data class ReaderError(val message: String) : ReaderEvent
