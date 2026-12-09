package org.readest.app.platform

import kotlin.js.JsName

@JsName("readestOpenReader")
private external fun readestOpenReader()

actual fun pickBookFiles(onResult: (FileImportResult) -> Unit) {
    readestOpenReader()
    onResult(FileImportResult(emptyList(), "Use the Foliate reader file picker to open a book."))
}
