package org.readest.app

import org.readest.app.domain.Book
import org.readest.app.domain.BookFormat
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class LibraryStateTest {
    @Test
    fun searchMatchesTitleAndAuthor() {
        val state = LibraryState()
        state.query = "martin"

        assertEquals(1, state.filteredBooks.size)
        assertEquals("Designing Data-Intensive Applications", state.filteredBooks.single().title)
    }

    @Test
    fun finishedShelfContainsFinishedBook() {
        val state = LibraryState()
        state.selectedShelfId = "finished"

        assertTrue(state.filteredBooks.all { it.progress.finished })
        assertEquals(1, state.filteredBooks.size)
    }

    @Test
    fun progressUpdateIsPreservedInLibrary() {
        val state = LibraryState()
        state.setProgress("sample-epub", 0.75f)

        val book = state.books.first { it.id == "sample-epub" }
        assertEquals(75, book.progressPercent)
        assertEquals(false, book.progress.finished)
    }

    @Test
    fun customShelfCanBeAdded() {
        val state = LibraryState()
        state.addShelf("Classics")

        assertTrue(state.shelves.any { it.name == "Classics" })
    }

    @Test
    fun annotationIsAttachedToBook() {
        val state = LibraryState()
        state.addAnnotation("sample-epub", "Selected passage", "Remember this")

        val book = state.books.first { it.id == "sample-epub" }
        assertEquals(1, book.annotations.size)
        assertEquals("Selected passage", book.annotations.single().selectedText)
    }

    @Test
    fun backupRoundTripPreservesLibrary() {
        val state = LibraryState()
        state.addShelf("Research")
        val backup = state.backupJson()

        val restored = LibraryState()
        assertTrue(restored.restoreBackupJson(backup))
        assertTrue(restored.shelves.any { it.name == "Research" })
    }
}
