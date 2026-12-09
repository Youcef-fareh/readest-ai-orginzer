package org.readest.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.readest.app.domain.Book
import org.readest.app.platform.pickBookFiles
import org.readest.app.platform.scanBookFolders
import org.readest.app.platform.readTextFile
import org.readest.app.platform.exportLibraryBackup
import org.readest.app.platform.importLibraryBackup
import org.readest.app.platform.speakText
import org.readest.app.platform.stopSpeaking
import org.readest.app.platform.pickDictionaryFile
import org.readest.app.platform.exportTextFile
import org.readest.app.platform.exportMoonPlusCsv
import org.readest.app.domain.ReadingSettings

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun App(initialFilePath: String? = null) {
    val state = remember(initialFilePath) {
        LibraryState(initialFilePath)
    }
    var darkTheme by remember { mutableStateOf(false) }
    var language by remember { mutableStateOf("English") }
    var paginated by remember { mutableStateOf(true) }
    val colorScheme = if (darkTheme) darkColorScheme() else lightColorScheme()
    MaterialTheme(colorScheme = colorScheme) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text(when (language) { "Arabic" -> "ريديست"; "Français" -> "Readest"; else -> "Readest Kotlin" }) },
                    actions = {
                        FilterChip(
                            selected = darkTheme,
                            onClick = { darkTheme = !darkTheme },
                            label = { Text(if (darkTheme) "Dark" else "Light") },
                            modifier = Modifier.padding(end = 8.dp)
                        )
                        FilterChip(
                            selected = paginated,
                            onClick = { paginated = !paginated },
                            label = { Text(if (paginated) "Paged" else "Scroll") },
                            modifier = Modifier.padding(end = 8.dp)
                        )
                        FilterChip(
                            selected = true,
                            onClick = {
                                language = when (language) {
                                    "English" -> "Français"
                                    "Français" -> "Arabic"
                                    else -> "English"
                                }
                            },
                            label = { Text(language) },
                            modifier = Modifier.padding(end = 8.dp)
                        )
                    }
                )
            }
        ) { padding ->
            if (state.selectedBook != null) {
                ReaderScreen(
                    book = state.selectedBook!!,
                    onBack = { state.selectedBookId = null },
                    onProgress = { state.setProgress(state.selectedBook!!.id, it) },
                    onSettings = { state.setReadingSettings(state.selectedBook!!.id, it) },
                    onAnnotation = { selectedText, note ->
                        state.addAnnotation(state.selectedBook!!.id, selectedText, note)
                    },
                    modifier = Modifier.fillMaxSize().padding(padding)
                )
            } else {
                LibraryScreen(
                    state = state,
                    modifier = Modifier.fillMaxSize().padding(padding)
                )
            }
        }
    }
}

@Composable
private fun LibraryScreen(
    state: LibraryState,
    modifier: Modifier = Modifier
) {
    var newShelfName by remember { mutableStateOf("") }
    var captureUrl by remember { mutableStateOf("") }
    var captureTitle by remember { mutableStateOf("") }
    Column(modifier = modifier.padding(16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = state.query,
                onValueChange = { state.query = it },
                label = { Text("Search library") },
                modifier = Modifier.weight(1f)
            )
            Button(onClick = { pickBookFiles(state::onImportResult) }) {
                Text("Import")
            }
            Button(onClick = { scanBookFolders(state::onImportResult) }) {
                Text("Scan")
            }
            Button(onClick = {
                exportLibraryBackup(state.backupJson()) { path ->
                    state.importMessage = if (path == null) "Backup cancelled or failed." else "Backup saved: $path"
                }
            }) {
                Text("Backup")
            }
            Button(onClick = {
                importLibraryBackup { serialized ->
                    state.importMessage = if (serialized != null && state.restoreBackupJson(serialized)) {
                        "Backup restored."
                    } else {
                        "Restore cancelled or failed."
                    }
                }
            }) {
                Text("Restore")
            }
        }

        state.importMessage?.let { message ->
            Text(
                text = message,
                modifier = Modifier.padding(top = 8.dp),
                style = MaterialTheme.typography.bodyMedium
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            state.shelves.forEach { shelf ->
                FilterChip(
                    selected = state.selectedShelfId == shelf.id,
                    onClick = { state.selectShelf(shelf.id) },
                    label = { Text(shelf.name) }
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = newShelfName,
                onValueChange = { newShelfName = it },
                label = { Text("New shelf") },
                modifier = Modifier.weight(1f)
            )
            Button(onClick = {
                state.addShelf(newShelfName)
                newShelfName = ""
            }) {
                Text("Add")
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("Title", "Author", "Progress", "Recent").forEach { mode ->
                FilterChip(
                    selected = state.sortMode == mode,
                    onClick = { state.sortMode = mode },
                    label = { Text(mode) }
                )
            }
            Button(onClick = {
                pickDictionaryFile { path, name ->
                    if (path != null && name != null) state.addDictionary(path, name)
                }
            }) {
                Text("Dictionary")
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = captureUrl,
                onValueChange = { captureUrl = it },
                label = { Text("Capture URL") },
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = captureTitle,
                onValueChange = { captureTitle = it },
                label = { Text("Title") },
                modifier = Modifier.weight(1f)
            )
            Button(onClick = {
                state.captureArticle(captureUrl, captureTitle, "")
                captureUrl = ""
                captureTitle = ""
            }) {
                Text("Capture")
            }
        }

        if (state.filteredBooks.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text("No books match this view.")
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(state.filteredBooks, key = { it.id }) { book ->
                    BookCard(
                        book = book,
                        onOpen = { state.selectedBookId = book.id }
                    )
                }
            }
        }
    }
}

@Composable
private fun BookCard(
    book: Book,
    onOpen: () -> Unit
) {
    Card(
        onClick = onOpen,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(book.title, style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = book.authors.joinToString(", ").ifBlank { "Unknown author" },
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                Text(
                    text = book.format.name,
                    style = MaterialTheme.typography.labelLarge
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LinearProgressIndicator(
                    progress = { book.progress.percent.coerceIn(0f, 1f) },
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("${book.progressPercent}%")
            }
        }
    }
}

@Composable
private fun ReaderScreen(
    book: Book,
    onBack: () -> Unit,
    onProgress: (Float) -> Unit,
    onSettings: (ReadingSettings) -> Unit,
    onAnnotation: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedText by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var settings by remember(book.id) { mutableStateOf(book.readingSettings) }
    val textContent = readTextFile(book.sourcePath, book.format.name)
    Column(modifier = modifier.padding(16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(onClick = onBack) {
                Text("Back")
            }
            Text("${book.progressPercent}%")
        }

        Column(
            modifier = Modifier.fillMaxSize().padding(top = 24.dp),
            verticalArrangement = Arrangement.Top,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(book.title, style = MaterialTheme.typography.headlineSmall)
            Text(
                text = "Reader renderer prototype",
                modifier = Modifier.padding(top = 8.dp)
            )
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = settings.paginated,
                    onClick = {
                        settings = settings.copy(paginated = !settings.paginated)
                        onSettings(settings)
                    },
                    label = { Text(if (settings.paginated) "Paginated" else "Scrolled") }
                )
                FilterChip(
                    selected = settings.eInkMode,
                    onClick = {
                        settings = settings.copy(eInkMode = !settings.eInkMode)
                        onSettings(settings)
                    },
                    label = { Text("E-ink") }
                )
                FilterChip(
                    selected = settings.rtl,
                    onClick = {
                        settings = settings.copy(rtl = !settings.rtl)
                        onSettings(settings)
                    },
                    label = { Text("RTL") }
                )
            }
            textContent?.let { content ->
                Text(
                    text = content.take(4_000),
                    modifier = Modifier.padding(top = 16.dp)
                )
            }
            OutlinedTextField(
                value = selectedText,
                onValueChange = { selectedText = it },
                label = { Text("Selected text") },
                modifier = Modifier.fillMaxWidth().padding(top = 16.dp)
            )
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Annotation") },
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
            )
            Button(
                onClick = {
                    onAnnotation(selectedText, note)
                    selectedText = ""
                    note = ""
                },
                modifier = Modifier.padding(top = 8.dp)
            ) {
                Text("Save annotation")
            }
            book.annotations.forEach { annotation ->
                Text(
                    text = "\"${annotation.selectedText}\"${if (annotation.note.isBlank()) "" else " - ${annotation.note}"}",
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
            if (book.annotations.isNotEmpty()) {
                Row(
                    modifier = Modifier.padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(onClick = {
                        exportTextFile(
                            "${book.title}-moon-plus.csv",
                            exportMoonPlusCsv(book)
                        ) {}
                    }) {
                        Text("Export Moon+ CSV")
                    }
                }
            }
            Button(
                onClick = { onProgress((book.progress.percent + 0.1f).coerceAtMost(1f)) },
                modifier = Modifier.padding(top = 24.dp)
            ) {
                Text("Mark 10% progress")
            }
            if (textContent != null) {
                Row(
                    modifier = Modifier.padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(onClick = { speakText(textContent.take(10_000)) }) {
                        Text("Read aloud")
                    }
                    Button(onClick = { stopSpeaking() }) {
                        Text("Stop")
                    }
                }
            }
        }
    }
}

