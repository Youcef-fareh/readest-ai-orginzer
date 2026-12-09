package org.readest.app.domain

import kotlinx.serialization.Serializable

@Serializable
data class DictionaryPack(
    val id: String,
    val name: String,
    val sourcePath: String?,
    val format: String,
    val addedAtMillis: Long
)
