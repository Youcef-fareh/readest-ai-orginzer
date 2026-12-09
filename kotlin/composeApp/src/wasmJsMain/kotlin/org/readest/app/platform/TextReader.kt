package org.readest.app.platform

import kotlin.js.JsName

@JsName("readestSpeak")
private external fun readestSpeak(text: String): Boolean

@JsName("readestStopSpeaking")
private external fun readestStopSpeaking()

actual fun readTextFile(path: String?, format: String): String? = null
actual fun speakText(text: String): Boolean = readestSpeak(text)
actual fun stopSpeaking() = readestStopSpeaking()

actual fun pickDictionaryFile(onResult: (String?, String?) -> Unit) {
    onResult(null, null)
}

actual fun exportTextFile(fileName: String, text: String, onResult: (String?) -> Unit) {
    onResult(null)
}
