package org.readest.app.platform

actual fun scanBookFolders(onResult: (FileImportResult) -> Unit) {
    onResult(FileImportResult(emptyList(), "Folder scanning is not available in a browser."))
}
