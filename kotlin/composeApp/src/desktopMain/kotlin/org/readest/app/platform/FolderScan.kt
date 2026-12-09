package org.readest.app.platform

import java.io.File
import javax.swing.JFileChooser
import javax.swing.SwingUtilities

actual fun scanBookFolders(onResult: (FileImportResult) -> Unit) {
    SwingUtilities.invokeLater {
        val chooser = JFileChooser().apply {
            dialogTitle = "Scan folder for books"
            fileSelectionMode = JFileChooser.DIRECTORIES_ONLY
        }

        if (chooser.showOpenDialog(null) != JFileChooser.APPROVE_OPTION) {
            onResult(FileImportResult(emptyList()))
            return@invokeLater
        }

        val extensions = setOf(
            "epub", "pdf", "mobi", "azw3", "kf8", "fb2", "cbz",
            "txt", "html", "htm", "md", "markdown",
            "mp3", "m4a", "m4b"
        )

        val files = chooser.selectedFile.walkTopDown()
            .filter { it.isFile && it.extension.lowercase() in extensions }
            .take(10_000)
            .mapNotNull { file ->
                try {
                    ImportedBookFile(
                        name = file.name,
                        path = file.absolutePath,
                        bytes = file.readBytes()
                    )
                } catch (_: Exception) {
                    null
                }
            }
            .toList()

        onResult(
            if (files.isEmpty()) {
                FileImportResult(emptyList(), "No supported books were found.")
            } else {
                FileImportResult(files)
            }
        )
    }
}
