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
