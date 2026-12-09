package org.readest.app.platform

import java.io.File

actual fun readTextFile(path: String?, format: String): String? {
    if (path.isNullOrBlank()) return null
    if (format !in setOf("TXT", "HTML", "MARKDOWN")) return null
    return try {
        File(path).readText()
    } catch (_: Exception) {
        null
    }
}

actual fun speakText(text: String): Boolean {
    return try {
        val process = ProcessBuilder(
            "PowerShell",
            "-NoProfile",
            "-Command",
            "\$speak = New-Object -ComObject SAPI.SpVoice; \$speak.Speak([Console]::In.ReadToEnd())"
        )
        process.redirectError(ProcessBuilder.Redirect.DISCARD)
        val running = process.start()
        running.outputStream.bufferedWriter().use { it.write(text) }
        true
    } catch (_: Exception) {
        false
    }
}

actual fun stopSpeaking() {
}

actual fun pickDictionaryFile(onResult: (String?, String?) -> Unit) {
    java.awt.EventQueue.invokeLater {
        val chooser = javax.swing.JFileChooser().apply {
            dialogTitle = "Import dictionary"
            fileFilter = javax.swing.filechooser.FileNameExtensionFilter(
                "Dictionary packs",
                "zip",
                "mdx",
                "dz"
            )
        }
        if (chooser.showOpenDialog(null) == javax.swing.JFileChooser.APPROVE_OPTION) {
            val file = chooser.selectedFile
            onResult(file.absolutePath, file.name)
        } else {
            onResult(null, null)
        }
    }
}

actual fun exportTextFile(fileName: String, text: String, onResult: (String?) -> Unit) {
    java.awt.EventQueue.invokeLater {
        val chooser = javax.swing.JFileChooser().apply {
            dialogTitle = "Export annotations"
            selectedFile = java.io.File(fileName)
        }
        if (chooser.showSaveDialog(null) == javax.swing.JFileChooser.APPROVE_OPTION) {
            try {
                java.nio.file.Files.writeString(chooser.selectedFile.toPath(), text)
                onResult(chooser.selectedFile.absolutePath)
            } catch (_: Exception) {
                onResult(null)
            }
        } else {
            onResult(null)
        }
    }
}
