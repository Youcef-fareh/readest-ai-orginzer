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
