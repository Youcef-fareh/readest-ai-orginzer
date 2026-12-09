package org.readest.app

import org.readest.app.domain.Book
import org.readest.app.domain.BookFormat
import org.readest.app.domain.ReadingSettings
import org.readest.app.platform.exportMoonPlusCsv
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
        assertTrue(book.annotations.any { it.selectedText == "Selected passage" })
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

    @Test
    fun sortingIsDeterministicByTitle() {
        val state = LibraryState()
        state.sortMode = "Title"
        assertEquals("Designing Data-Intensive Applications", state.filteredBooks.first().title)
    }

    @Test
    fun readingSettingsArePerBook() {
        val state = LibraryState()
        state.setReadingSettings(
            "sample-epub",
            ReadingSettings(fontScale = 1.25f, paginated = false, eInkMode = true)
        )
        val book = state.books.first { it.id == "sample-epub" }
        assertEquals(1.25f, book.readingSettings.fontScale)
        assertEquals(false, book.readingSettings.paginated)
        assertEquals(true, book.readingSettings.eInkMode)
    }

    @Test
    fun dictionaryCanBeAddedAndRemoved() {
        val state = LibraryState()
        state.addDictionary("C:\\Dictionaries\\jmdict.zip", "JMdict")
        assertEquals(1, state.dictionaries.size)
        state.removeDictionary(state.dictionaries.single().id)
        assertTrue(state.dictionaries.isEmpty())
    }

    @Test
    fun capturedArticleIsStored() {
        val state = LibraryState()
        state.captureArticle("https://example.com/article", "Example", "Article text")
        assertTrue(state.capturedArticles.any { it.title == "Example" })
    }

    @Test
    fun moonPlusCsvIsExportedWithAnnotationFields() {
        val state = LibraryState()
        state.addAnnotation("sample-epub", "quoted text", "my note")
        val book = state.books.first { it.id == "sample-epub" }
        val csv = exportMoonPlusCsv(book)
        assertTrue(csv.contains("quoted text"))
        assertTrue(csv.contains("my note"))
    }
}
