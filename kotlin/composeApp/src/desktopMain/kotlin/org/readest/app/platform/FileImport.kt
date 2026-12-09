package org.readest.app.platform

import java.io.File
import javax.swing.JFileChooser
import javax.swing.SwingUtilities
import javax.swing.filechooser.FileNameExtensionFilter

actual fun pickBookFiles(onResult: (FileImportResult) -> Unit) {
    SwingUtilities.invokeLater {
        val chooser = JFileChooser().apply {
            dialogTitle = "Import books"
            isMultiSelectionEnabled = true
            fileFilter = FileNameExtensionFilter(
                "Supported books",
                "epub",
                "pdf",
                "mobi",
                "azw3",
                "kf8",
                "fb2",
                "cbz",
                "txt",
                "html",
                "htm",
                "md",
                "markdown",
                "mp3",
                "m4a",
                "m4b"
            )
        }

        val selected = chooser.showOpenDialog(null)
        if (selected != JFileChooser.APPROVE_OPTION) {
            onResult(FileImportResult(emptyList()))
            return@invokeLater
        }

        val files = chooser.selectedFiles.mapNotNull { file: File ->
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

        onResult(
            if (files.isEmpty()) {
                FileImportResult(emptyList(), "Selected files could not be read.")
            } else {
                FileImportResult(files)
            }
        )
    }
}
