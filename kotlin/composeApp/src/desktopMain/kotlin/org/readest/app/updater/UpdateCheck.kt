package org.readest.app.updater

import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import kotlinx.serialization.json.Json
import java.time.Duration

private val updateJson = Json { ignoreUnknownKeys = true }

fun checkForUpdate(manifestUrl: String, currentVersion: String): UpdateManifest? {
    if (manifestUrl.isBlank()) return null
    return try {
        val response = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build()
            .send(
                HttpRequest.newBuilder(URI(manifestUrl))
                    .timeout(Duration.ofSeconds(15))
                    .GET()
                    .build(),
                HttpResponse.BodyHandlers.ofString()
            )
        if (response.statusCode() != 200) return null
        val manifest = updateJson.decodeFromString<UpdateManifest>(response.body())
        manifest.takeIf { it.version != currentVersion }
    } catch (_: Exception) {
        null
    }
}
