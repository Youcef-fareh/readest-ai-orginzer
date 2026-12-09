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
