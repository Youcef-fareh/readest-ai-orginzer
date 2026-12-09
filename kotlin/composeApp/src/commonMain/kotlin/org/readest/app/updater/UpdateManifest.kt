package org.readest.app.updater

import kotlinx.serialization.Serializable

@Serializable
data class UpdateManifest(
    val version: String,
    val url: String,
    val sha256: String,
    val mandatory: Boolean = false,
    val notes: String = ""
)
