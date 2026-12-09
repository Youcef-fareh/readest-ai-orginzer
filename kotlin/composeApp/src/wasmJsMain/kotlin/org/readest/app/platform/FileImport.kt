package org.readest.app.platform

actual fun pickBookFiles(onResult: (FileImportResult) -> Unit) {
    onResult(
        FileImportResult(
            emptyList(),
            "Browser file import will be enabled in the next PWA implementation milestone."
        )
    )
}
