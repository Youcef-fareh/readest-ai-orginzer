package org.readest.app.platform

import kotlinx.serialization.encodeToString
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardOpenOption

private val libraryJson = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
    prettyPrint = true
}

private fun libraryFile(): Path {
    val appData = System.getenv("APPDATA")
        ?.let { Path.of(it) }
        ?: Path.of(System.getProperty("user.home"), "AppData", "Roaming")
    val directory = appData.resolve("Readest")
    Files.createDirectories(directory)
    return directory.resolve("library.json")
}

actual fun loadLibrarySnapshot(): LibrarySnapshot? {
    val file = libraryFile()
    if (!Files.exists(file)) return null
    return try {
        libraryJson.decodeFromString<LibrarySnapshot>(Files.readString(file))
    } catch (_: Exception) {
        null
    }
}

actual fun saveLibrarySnapshot(snapshot: LibrarySnapshot) {
    val file = libraryFile()
    Files.writeString(
        file,
        libraryJson.encodeToString(snapshot),
        StandardOpenOption.CREATE,
        StandardOpenOption.TRUNCATE_EXISTING,
        StandardOpenOption.WRITE
    )
}

actual fun exportLibraryBackup(serialized: String, onResult: (String?) -> Unit) {
    java.awt.EventQueue.invokeLater {
        val chooser = javax.swing.JFileChooser().apply {
            dialogTitle = "Export Readest backup"
            selectedFile = java.io.File("readest-backup.json")
        }
        if (chooser.showSaveDialog(null) == javax.swing.JFileChooser.APPROVE_OPTION) {
            try {
                val file = chooser.selectedFile
                val target = if (file.name.endsWith(".json", ignoreCase = true)) file else java.io.File(file.parentFile, file.name + ".json")
                java.nio.file.Files.writeString(target.toPath(), serialized)
                onResult(target.absolutePath)
            } catch (error: Exception) {
                onResult(null)
            }
        } else {
            onResult(null)
        }
    }
}

actual fun importLibraryBackup(onResult: (String?) -> Unit) {
    java.awt.EventQueue.invokeLater {
        val chooser = javax.swing.JFileChooser().apply {
            dialogTitle = "Restore Readest backup"
        }
        if (chooser.showOpenDialog(null) == javax.swing.JFileChooser.APPROVE_OPTION) {
            try {
                onResult(java.nio.file.Files.readString(chooser.selectedFile.toPath()))
            } catch (error: Exception) {
                onResult(null)
            }
        } else {
            onResult(null)
        }
    }
}
