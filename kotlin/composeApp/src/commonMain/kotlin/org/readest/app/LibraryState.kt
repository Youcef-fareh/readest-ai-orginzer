package org.readest.app

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.serialization.json.Json
import kotlinx.serialization.encodeToString
import kotlinx.serialization.decodeFromString
import kotlinx.datetime.Clock
import org.readest.app.domain.Book
import org.readest.app.domain.BookFormat
import org.readest.app.domain.ReadingProgress
import org.readest.app.domain.Shelf
import org.readest.app.domain.Annotation
import org.readest.app.domain.DictionaryPack
import org.readest.app.domain.CapturedArticle
import org.readest.app.domain.ReadingSettings
import org.readest.app.platform.FileImportResult
import org.readest.app.platform.LibrarySnapshot
import org.readest.app.platform.loadLibrarySnapshot
import org.readest.app.platform.saveLibrarySnapshot
import kotlin.random.Random

class LibraryState(initialFilePath: String? = null) {
    var shelves by mutableStateOf(
        listOf(
            Shelf("library", "Library", builtIn = true),
            Shelf("reading", "Reading", builtIn = true),
            Shelf("finished", "Finished", builtIn = true),
            Shelf("audiobooks", "Audiobooks", builtIn = true)
        )
    )
        private set

    var books by mutableStateOf(
        listOf(
            Book(
                id = "sample-epub",
                title = "The Pragmatic Programmer",
                authors = listOf("David Thomas", "Andrew Hunt"),
                format = BookFormat.EPUB,
                addedAtMillis = 1735689600000L,
                progress = ReadingProgress(percent = 0.42f)
            ),
            Book(
                id = "sample-pdf",
                title = "Designing Data-Intensive Applications",
                authors = listOf("Martin Kleppmann"),
                format = BookFormat.PDF,
                addedAtMillis = 1735776000000L,
                progress = ReadingProgress(percent = 1f, finished = true)
            )
        )
    )
        private set

    var query by mutableStateOf("")
    var selectedShelfId by mutableStateOf("library")
    var selectedBookId by mutableStateOf<String?>(null)
    var importMessage by mutableStateOf<String?>(null)
    var dictionaries by mutableStateOf(emptyList<DictionaryPack>())
    var capturedArticles by mutableStateOf(emptyList<CapturedArticle>())
    var sortMode by mutableStateOf("Title")

    init {
        val snapshot = loadLibrarySnapshot()
        if (snapshot != null) {
            shelves = snapshot.shelves
            books = snapshot.books
            selectedShelfId = snapshot.activeShelfId
            dictionaries = snapshot.dictionaries
            capturedArticles = snapshot.capturedArticles
        }
        if (!initialFilePath.isNullOrBlank()) {
            val fileName = initialFilePath
                .substringAfterLast('\\')
                .substringAfterLast('/')
            val openedBook = Book(
                id = "opened-${Random.nextLong()}",
                title = fileName.substringBeforeLast('.').ifBlank { fileName },
                format = formatForFile(fileName),
                sourcePath = initialFilePath,
                addedAtMillis = Clock.System.now().toEpochMilliseconds()
            )
            books = listOf(openedBook) + books
            selectedBookId = openedBook.id
            persist()
        }
    }

    val filteredBooks: List<Book>
        get() {
            val byShelf = when (selectedShelfId) {
                "reading" -> books.filter {
                    it.progress.percent > 0f && !it.progress.finished
                }
                "finished" -> books.filter { it.progress.finished }
                "audiobooks" -> books.filter { it.format == BookFormat.AUDIOBOOK }
                else -> books
            }
            val normalizedQuery = query.trim().lowercase()
            val searched = if (normalizedQuery.isEmpty()) byShelf else byShelf.filter { book ->
                book.title.lowercase().contains(normalizedQuery) ||
                    book.authors.any { it.lowercase().contains(normalizedQuery) } ||
                    book.format.name.lowercase().contains(normalizedQuery)
            }
            return when (sortMode) {
                "Author" -> searched.sortedBy { it.authors.firstOrNull().orEmpty().lowercase() }
                "Progress" -> searched.sortedByDescending { it.progress.percent }
                "Recent" -> searched.sortedByDescending { it.addedAtMillis }
                else -> searched.sortedBy { it.title.lowercase() }
            }
        }

    val selectedBook: Book?
        get() = books.firstOrNull { it.id == selectedBookId }

    fun onImportResult(result: FileImportResult) {
        if (result.error != null) {
            importMessage = result.error
            return
        }

        if (result.files.isEmpty()) {
            importMessage = "No supported book files selected."
            return
        }

        val newBooks = result.files.map { file ->
            Book(
                id = "import-${Random.nextLong()}",
                title = file.name.substringBeforeLast('.').ifBlank { file.name },
                format = formatForFile(file.name),
                sourcePath = file.path,
                addedAtMillis = Clock.System.now().toEpochMilliseconds()
            )
        }

        books = newBooks + books
        importMessage = "${newBooks.size} book(s) added."
        persist()
    }

    fun setProgress(bookId: String, percent: Float) {
        val normalized = percent.coerceIn(0f, 1f)
        books = books.map { book ->
            if (book.id == bookId) {
                book.copy(progress = ReadingProgress(normalized, finished = normalized >= 1f))
            } else {
                book
            }
        }
        persist()
    }

    fun setReadingSettings(bookId: String, settings: ReadingSettings) {
        books = books.map { book ->
            if (book.id == bookId) book.copy(readingSettings = settings) else book
        }
        persist()
    }

    fun addDictionary(path: String, name: String) {
        val trimmedName = name.trim()
        if (trimmedName.isEmpty()) return
        dictionaries = dictionaries + DictionaryPack(
            id = "dictionary-${Random.nextLong()}",
            name = trimmedName,
            sourcePath = path,
            format = if (path.lowercase().endsWith(".zip")) "YOMITAN" else "LOCAL",
            addedAtMillis = Clock.System.now().toEpochMilliseconds()
        )
        persist()
    }

    fun removeDictionary(id: String) {
        dictionaries = dictionaries.filterNot { it.id == id }
        persist()
    }

    fun captureArticle(url: String, title: String, text: String) {
        if (url.trim().isEmpty()) return
        capturedArticles = capturedArticles + CapturedArticle(
            id = "article-${Random.nextLong()}",
            title = title.trim().ifBlank { url },
            sourceUrl = url.trim(),
            text = text.trim(),
            capturedAtMillis = Clock.System.now().toEpochMilliseconds()
        )
        persist()
    }

    fun addShelf(name: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty() || shelves.any { it.name.equals(trimmed, ignoreCase = true) }) {
            return
        }
        shelves = shelves + Shelf(
            id = "shelf-${Random.nextInt(1_000_000)}",
            name = trimmed
        )
        persist()
    }

    fun selectShelf(shelfId: String) {
        selectedShelfId = shelfId
        persist()
    }

    fun persist() {
        saveLibrarySnapshot(
            LibrarySnapshot(
                books = books,
                shelves = shelves,
                activeShelfId = selectedShelfId,
                dictionaries = dictionaries,
                capturedArticles = capturedArticles
            )
        )
    }

    fun addAnnotation(bookId: String, selectedText: String, note: String) {
        val text = selectedText.trim()
        if (text.isEmpty()) return
        val annotation = Annotation(
            id = "annotation-${Random.nextLong()}",
            selectedText = text,
            note = note.trim(),
            createdAtMillis = Clock.System.now().toEpochMilliseconds()
        )
        books = books.map { book ->
            if (book.id == bookId) {
                book.copy(annotations = listOf(annotation) + book.annotations)
            } else {
                book
            }
        }
        persist()
    }

    fun backupJson(): String = json.encodeToString(
        LibrarySnapshot(
            books = books,
            shelves = shelves,
            activeShelfId = selectedShelfId,
            dictionaries = dictionaries,
            capturedArticles = capturedArticles
        )
    )

    fun restoreBackupJson(serialized: String): Boolean {
        return try {
            val snapshot = json.decodeFromString<LibrarySnapshot>(serialized)
            if (snapshot.books.isEmpty() && snapshot.shelves.isEmpty()) false
            else {
                books = snapshot.books
                shelves = snapshot.shelves
                selectedShelfId = snapshot.activeShelfId
                persist()
                true
            }
        } catch (_: Exception) {
            false
        }
    }

    companion object {
        val json = Json {
            prettyPrint = true
            encodeDefaults = true
        }
    }
}

private fun formatForFile(name: String): BookFormat {
    return when (name.substringAfterLast('.', "").lowercase()) {
        "epub" -> BookFormat.EPUB
        "pdf" -> BookFormat.PDF
        "mobi" -> BookFormat.MOBI
        "azw3", "kf8" -> BookFormat.KF8
        "fb2" -> BookFormat.FB2
        "cbz" -> BookFormat.CBZ
        "txt" -> BookFormat.TXT
        "html", "htm" -> BookFormat.HTML
        "md", "markdown" -> BookFormat.MARKDOWN
        "mp3", "m4a", "m4b" -> BookFormat.AUDIOBOOK
        else -> BookFormat.UNKNOWN
    }
}

