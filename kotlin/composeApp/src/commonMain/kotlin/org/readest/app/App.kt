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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.readest.app.domain.Book
import org.readest.app.platform.pickBookFiles
import org.readest.app.platform.scanBookFolders

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun App() {
    val state = remember { LibraryState() }
    MaterialTheme {
        Scaffold(
            topBar = { TopAppBar(title = { Text("Readest Kotlin") }) }
        ) { padding ->
            if (state.selectedBook != null) {
                ReaderScreen(
                    book = state.selectedBook!!,
                    onBack = { state.selectedBookId = null },
                    onProgress = { state.setProgress(state.selectedBook!!.id, it) },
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
    modifier: Modifier = Modifier
) {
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
            Button(
                onClick = { onProgress((book.progress.percent + 0.1f).coerceAtMost(1f)) },
                modifier = Modifier.padding(top = 24.dp)
            ) {
                Text("Mark 10% progress")
            }
        }
    }
}

