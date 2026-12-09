package org.readest.app.platform

actual fun loadLibrarySnapshot(): LibrarySnapshot? = null
actual fun saveLibrarySnapshot(snapshot: LibrarySnapshot) = Unit
actual fun exportLibraryBackup(serialized: String, onResult: (String?) -> Unit) {
    onResult(null)
}
actual fun importLibraryBackup(onResult: (String?) -> Unit) {
    onResult(null)
}
