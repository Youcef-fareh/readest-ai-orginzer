package org.readest.app.platform

import kotlinx.serialization.Serializable
import org.readest.app.domain.Book
import org.readest.app.domain.Shelf

@Serializable
data class LibrarySnapshot(
    val books: List<Book>,
    val shelves: List<Shelf>,
    val activeShelfId: String
)

expect fun loadLibrarySnapshot(): LibrarySnapshot?
expect fun saveLibrarySnapshot(snapshot: LibrarySnapshot)
