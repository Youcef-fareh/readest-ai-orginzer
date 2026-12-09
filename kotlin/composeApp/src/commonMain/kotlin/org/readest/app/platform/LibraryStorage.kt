package org.readest.app.platform

import kotlinx.serialization.Serializable
import org.readest.app.domain.Book
import org.readest.app.domain.Shelf
import org.readest.app.domain.DictionaryPack
import org.readest.app.domain.CapturedArticle

@Serializable
data class LibrarySnapshot(
    val books: List<Book>,
    val shelves: List<Shelf>,
    val activeShelfId: String,
    val dictionaries: List<DictionaryPack> = emptyList(),
    val capturedArticles: List<CapturedArticle> = emptyList()
)

expect fun loadLibrarySnapshot(): LibrarySnapshot?
expect fun saveLibrarySnapshot(snapshot: LibrarySnapshot)
expect fun exportLibraryBackup(serialized: String, onResult: (String?) -> Unit)
expect fun importLibraryBackup(onResult: (String?) -> Unit)
