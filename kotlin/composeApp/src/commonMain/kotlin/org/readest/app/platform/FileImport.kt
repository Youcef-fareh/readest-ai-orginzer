package org.readest.app.platform

data class ImportedBookFile(
    val name: String,
    val path: String?,
    val bytes: ByteArray
)

data class FileImportResult(
    val files: List<ImportedBookFile>,
    val error: String? = null
)

expect fun pickBookFiles(onResult: (FileImportResult) -> Unit)
expect fun readTextFile(path: String?, format: String): String?
expect fun speakText(text: String): Boolean
expect fun stopSpeaking()
expect fun pickDictionaryFile(onResult: (String?, String?) -> Unit)
expect fun exportTextFile(fileName: String, text: String, onResult: (String?) -> Unit)
