package org.readest.app.domain

import kotlinx.serialization.Serializable

@Serializable
data class Shelf(
    val id: String,
    val name: String,
    val builtIn: Boolean = false
)
