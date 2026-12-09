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
