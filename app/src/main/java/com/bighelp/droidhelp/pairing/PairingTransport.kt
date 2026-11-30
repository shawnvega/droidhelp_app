package com.bighelp.droidhelp.pairing

import kotlinx.serialization.json.JsonObject

/**
 * Seam for HTTP transport used by [DirectHermesPairingClient].
 *
 * Implementations should perform the actual network request and return the parsed JSON response.
 */
fun interface PairingHttpTransport {
    suspend fun request(request: PairingHttpRequest): JsonObject
}

/**
 * HTTP request descriptor for pairing operations.
 *
 * @param path The API path (e.g., "/api/pairing").
 * @param method The HTTP method.
 * @param query Optional query parameters.
 * @param body Optional JSON body.
 */
data class PairingHttpRequest(
    val path: String,
    val method: PairingHttpMethod,
    val query: List<PairingQueryItem> = emptyList(),
    val body: JsonObject? = null,
)

/**
 * HTTP methods supported by the pairing transport.
 */
enum class PairingHttpMethod {
    GET,
    POST,
}

/**
 * A single query parameter.
 */
data class PairingQueryItem(val key: String, val value: String)
