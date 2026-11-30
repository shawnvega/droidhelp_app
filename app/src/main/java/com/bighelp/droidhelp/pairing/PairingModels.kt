package com.bighelp.droidhelp.pairing

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class BeginPairingInput(
    val requestId: String,
    val deviceId: String,
    val timestamp: Long,
) {
    init {
        require(requestId.isNotEmpty()) { "requestId must not be empty" }
        require(deviceId.isNotEmpty()) { "deviceId must not be empty" }
        require(timestamp >= 0L) { "timestamp must be non-negative: $timestamp" }
    }
}

@Serializable
data class ApprovePairingInput(
    val requestId: String,
    val approved: Boolean,
) {
    init {
        require(requestId.isNotEmpty()) { "requestId must not be empty" }
    }
}

@Serializable
data class ClaimPairingInput(
    val requestId: String,
    val claimCode: String,
) {
    init {
        require(requestId.isNotEmpty()) { "requestId must not be empty" }
        require(claimCode.isNotEmpty()) { "claimCode must not be empty" }
    }
}

@Serializable
data class InspectedPairing(
    val pairingId: String,
    val inspector: String,
    val status: String,
) {
    init {
        require(pairingId.isNotEmpty()) { "pairingId must not be empty" }
        require(inspector.isNotEmpty()) { "inspector must not be empty" }
        require(status.isNotEmpty()) { "status must not be empty" }
    }
}

/**
 * The length of a valid request ID in hex characters.
 */
const val REQUEST_ID_LENGTH = 16

/**
 * A pending pairing request returned by the pairing list endpoint.
 *
 * Mirrors the iOS `HermesPairingPendingRequest` struct from
 * `DirectHermesPairingClient.swift`.
 *
 * @param platform The platform identifier (e.g., "android", "ios").
 * @param requestID The server-side request ID (16 hex chars). Empty for legacy entries.
 * @param userID The user identifier on the platform.
 * @param userName The user's display name.
 * @param ageMinutes How long the request has been pending, in minutes.
 */
@Serializable
data class HermesPairingPendingRequest(
    val platform: String,
    @SerialName("request_id") val requestID: String,
    @SerialName("user_id") val userID: String,
    @SerialName("user_name") val userName: String,
    @SerialName("age_minutes") val ageMinutes: Int,
) {
    /**
     * Returns a stable identity for this pending request, combining platform and userID
     * with a NUL byte separator (matching the iOS implementation).
     */
    fun identity(): String = "$platform\u0000$userID"

    /**
     * Returns true if this request can be approved by exact request ID.
     * Only requests with a valid 16-hex-char requestID can be approved this way.
     */
    fun canApproveByExactID(): Boolean =
        requestID.length == REQUEST_ID_LENGTH &&
            requestID.all { it in '0'..'9' || it in 'a'..'f' }
}

/**
 * An approved pairing user returned by the pairing list endpoint.
 *
 * Mirrors the iOS `HermesPairingApprovedUser` struct from
 * `DirectHermesPairingClient.swift`.
 *
 * @param platform The platform identifier.
 * @param userID The user identifier on the platform.
 * @param userName The user's display name.
 * @param approvedAt Unix timestamp in milliseconds when the pairing was approved, or null if unknown.
 */
@Serializable
data class HermesPairingApprovedUser(
    val platform: String,
    @SerialName("user_id") val userID: String,
    @SerialName("user_name") val userName: String,
    @SerialName("approved_at") val approvedAt: Long? = null,
)

/**
 * The full pairing catalog for a profile: pending requests and approved users.
 *
 * Mirrors the iOS `HermesPairingCatalog` struct from
 * `DirectHermesPairingClient.swift`.
 *
 * @param profileID The profile identifier this catalog belongs to.
 * @param pending List of pending pairing requests.
 * @param approved List of approved pairing users.
 */
@Serializable
data class HermesPairingCatalog(
    @SerialName("profile_id") val profileID: String,
    val pending: List<HermesPairingPendingRequest>,
    val approved: List<HermesPairingApprovedUser>,
)
