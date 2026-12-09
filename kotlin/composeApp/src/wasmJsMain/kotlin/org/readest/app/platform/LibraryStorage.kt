package org.readest.app.platform

import kotlin.js.JsName
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@JsName("readestGetStorage")
private external fun readestGetStorage(key: String): String?

@JsName("readestSetStorage")
private external fun readestSetStorage(key: String, value: String)

private val browserLibraryJson = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
}

actual fun loadLibrarySnapshot(): LibrarySnapshot? {
    val serialized = readestGetStorage("readest-kotlin-library") ?: return null
    return try {
        browserLibraryJson.decodeFromString<LibrarySnapshot>(serialized)
    } catch (_: Exception) {
        null
    }
}

actual fun saveLibrarySnapshot(snapshot: LibrarySnapshot) {
    readestSetStorage(
        "readest-kotlin-library",
        browserLibraryJson.encodeToString(snapshot)
    )
}
actual fun exportLibraryBackup(serialized: String, onResult: (String?) -> Unit) {
    onResult(null)
}
actual fun importLibraryBackup(onResult: (String?) -> Unit) {
    onResult(null)
}
