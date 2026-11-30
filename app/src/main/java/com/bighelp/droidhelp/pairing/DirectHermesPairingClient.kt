package com.bighelp.droidhelp.pairing

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlin.text.Charsets

private const val MAX_PENDING = 500
private const val MAX_APPROVED = 2_000
private const val MAX_PLATFORM = 128
private const val MAX_USER_ID = 512
private const val MAX_USER_NAME = 512
private const val MILLIS_PER_SECOND = 1000
private const val NUL = 0
private const val CONTROL_MAX = 0x20
private const val DEL = 0x7f

private fun jsonString(element: JsonElement?): String? = (element as? JsonPrimitive)?.content

private fun text(value: String?, maximum: Int, empty: Boolean = false): String? {
    val s = value ?: return null
    val hasControl = s.any { it.code == NUL || it.code == CONTROL_MAX || it.code == DEL }
    val tooLong = s.toByteArray(Charsets.UTF_8).size > maximum
    val emptyOk = empty || s.isNotEmpty()
    return if (!hasControl && !tooLong && emptyOk) s else null
}

private fun validRequestID(value: String): Boolean =
    value.length == REQUEST_ID_LENGTH && value.all { it in '0'..'9' || it in 'a'..'f' }

private fun validPlatform(value: String): Boolean =
    value.isNotEmpty() && value.toByteArray(Charsets.UTF_8).size <= MAX_PLATFORM &&
        value.all { it in 'a'..'z' || it in '0'..'9' || it == '-' || it == '_' }

private fun validUserID(value: String): Boolean =
    value.isNotEmpty() && value.toByteArray(Charsets.UTF_8).size <= MAX_USER_ID &&
        !value.any { it.code < CONTROL_MAX || it.code == DEL }

private fun reqText(value: String?, maximum: Int, empty: Boolean = false): String =
    text(value, maximum, empty) ?: throw WorkspaceClientError.InvalidResponse

private fun validateProfile(profileID: String): String {
    val reserved = profileID == "all" || profileID == "/" || profileID == "\\" ||
        profileID == "." || profileID == ".."
    val tooLong = profileID.toByteArray(Charsets.UTF_8).size > MAX_PLATFORM
    if (profileID.isEmpty() || reserved || tooLong) throw WorkspaceClientError.InvalidRequest
    return profileID
}

private fun parsePending(element: JsonElement): HermesPairingPendingRequest {
    val obj = element as? JsonObject ?: throw WorkspaceClientError.InvalidResponse
    val platform = reqText(jsonString(obj["platform"]), MAX_PLATFORM)
    val requestID = reqText(jsonString(obj["request_id"]), REQUEST_ID_LENGTH, empty = true)
    val userID = reqText(jsonString(obj["user_id"]), MAX_USER_ID)
    val userName = reqText(jsonString(obj["user_name"]), MAX_USER_NAME, empty = true)
    val age = jsonString(obj["age_minutes"])?.toIntOrNull() ?: 0
    val badAge = age < 0
    val badId = requestID.isNotEmpty() && !validRequestID(requestID)
    if (badAge || badId) throw WorkspaceClientError.InvalidResponse
    return HermesPairingPendingRequest(platform, requestID, userID, userName, age)
}

private fun parseApproved(element: JsonElement): HermesPairingApprovedUser {
    val obj = element as? JsonObject ?: throw WorkspaceClientError.InvalidResponse
    val platform = reqText(jsonString(obj["platform"]), MAX_PLATFORM)
    val userID = reqText(jsonString(obj["user_id"]), MAX_USER_ID)
    val userName = reqText(jsonString(obj["user_name"]), MAX_USER_NAME, empty = true)
    val raw = jsonString(obj["approved_at"])?.toDoubleOrNull()
    val approvedAt = if (raw != null && raw.isFinite() && raw >= 0) (raw * MILLIS_PER_SECOND).toLong() else null
    return HermesPairingApprovedUser(platform, userID, userName, approvedAt)
}

private fun uniquePending(values: List<HermesPairingPendingRequest>): Boolean {
    for (i in values.indices) {
        for (j in i + 1 until values.size) {
            val dup = values[i].platform == values[j].platform &&
                values[i].requestID == values[j].requestID &&
                values[i].requestID.isNotEmpty()
            if (dup) return false
        }
    }
    return true
}

private fun uniqueApproved(values: List<HermesPairingApprovedUser>): Boolean {
    for (i in values.indices) {
        for (j in i + 1 until values.size) {
            if (values[i].platform == values[j].platform && values[i].userID == values[j].userID) return false
        }
    }
    return true
}

/**
 * Kotlin port of the iOS `DirectHermesPairingClient`.
 *
 * Implements [HermesPairingManaging] against a [PairingHttpTransport] seam. All state transitions
 * (list -> approve/revoke/clearPending -> re-list verification) and owner fencing mirror the Swift
 * original: every operation re-checks the [WorkspaceOwner] before and after the network call and
 * throws [WorkspaceClientError.OwnerChanged] when the owner changed mid-flight.
 */
final class DirectHermesPairingClient(
    private val http: PairingHttpTransport,
    private val owner: WorkspaceOwner,
    private val currentOwner: () -> WorkspaceOwner?,
) : HermesPairingManaging {

    private fun checkOwner() {
        if (owner.kind != WorkspaceOwnerKind.DIRECT || currentOwner() != owner) {
            throw WorkspaceClientError.OwnerChanged
        }
    }

    private suspend fun request(request: PairingHttpRequest): JsonObject {
        checkOwner()
        val value = http.request(request)
        checkOwner()
        return value
    }

    override suspend fun list(profileID: String): HermesPairingCatalog {
        checkOwner()
        val profile = validateProfile(profileID)
        val query = listOf(PairingQueryItem("profile", profile))
        val value = request(PairingHttpRequest("/api/pairing", PairingHttpMethod.GET, query))
        val pendingValues = value["pending"] as? JsonArray ?: throw WorkspaceClientError.InvalidResponse
        val approvedValues = value["approved"] as? JsonArray ?: throw WorkspaceClientError.InvalidResponse
        if (pendingValues.size > MAX_PENDING || approvedValues.size > MAX_APPROVED) {
            throw WorkspaceClientError.InvalidResponse
        }
        val pending = pendingValues.map { parsePending(it) }
        val approved = approvedValues.map { parseApproved(it) }
        if (!uniquePending(pending) || !uniqueApproved(approved)) throw WorkspaceClientError.InvalidResponse
        checkOwner()
        return HermesPairingCatalog(profileID, pending, approved)
    }

    override suspend fun approve(
        request: HermesPairingPendingRequest,
        profileID: String,
    ): HermesPairingApprovedUser {
        checkOwner()
        val profile = validateProfile(profileID)
        if (!validPlatform(request.platform)) throw WorkspaceClientError.InvalidRequest
        if (!validRequestID(request.requestID)) throw WorkspaceClientError.InvalidRequest
        val before = list(profileID)
        val present = before.pending.any {
            it.platform == request.platform && it.requestID == request.requestID && it.userID == request.userID
        }
        if (!present) throw WorkspaceClientError.Conflict
        val body = buildJsonObject {
            put("platform", JsonPrimitive(request.platform))
            put("request_id", JsonPrimitive(request.requestID))
            put("profile", JsonPrimitive(profile))
        }
        val value = request(PairingHttpRequest("/api/pairing/approve", PairingHttpMethod.POST, body = body))
        if ((value["ok"] as? JsonPrimitive)?.content?.toBooleanStrictOrNull() != true) {
            throw WorkspaceClientError.OutcomeUnknown
        }
        val after = list(profileID)
        val stillPending = after.pending.any { it.platform == request.platform && it.requestID == request.requestID }
        if (stillPending) throw WorkspaceClientError.OutcomeUnknown
        val approved = after.approved.firstOrNull { it.platform == request.platform && it.userID == request.userID }
        if (approved == null) throw WorkspaceClientError.OutcomeUnknown
        if (approved.userName != request.userName && approved.userName.isNotEmpty()) {
            throw WorkspaceClientError.OutcomeUnknown
        }
        checkOwner()
        return approved
    }

    override suspend fun revoke(user: HermesPairingApprovedUser, profileID: String) {
        checkOwner()
        val profile = validateProfile(profileID)
        if (!validPlatform(user.platform)) throw WorkspaceClientError.InvalidRequest
        if (!validUserID(user.userID)) throw WorkspaceClientError.InvalidRequest
        val before = list(profileID)
        val present = before.approved.any { it.platform == user.platform && it.userID == user.userID }
        if (!present) throw WorkspaceClientError.Conflict
        val body = buildJsonObject {
            put("platform", JsonPrimitive(user.platform))
            put("user_id", JsonPrimitive(user.userID))
            put("profile", JsonPrimitive(profile))
        }
        val value = request(PairingHttpRequest("/api/pairing/revoke", PairingHttpMethod.POST, body = body))
        if ((value["ok"] as? JsonPrimitive)?.content?.toBooleanStrictOrNull() != true) {
            throw WorkspaceClientError.OutcomeUnknown
        }
        val after = list(profileID)
        val stillApproved = after.approved.any { it.platform == user.platform && it.userID == user.userID }
        if (stillApproved) throw WorkspaceClientError.OutcomeUnknown
        checkOwner()
    }

    override suspend fun clearPending(profileID: String): Int {
        checkOwner()
        val profile = validateProfile(profileID)
        val before = list(profileID)
        val query = listOf(PairingQueryItem("profile", profile))
        val body = buildJsonObject { }
        val value = request(
            PairingHttpRequest("/api/pairing/clear-pending", PairingHttpMethod.POST, query, body),
        )
        if ((value["ok"] as? JsonPrimitive)?.content?.toBooleanStrictOrNull() != true) {
            throw WorkspaceClientError.OutcomeUnknown
        }
        val cleared = (value["cleared"] as? JsonPrimitive)?.content?.toIntOrNull() ?: 0
        if (cleared < 0 || cleared != before.pending.size) throw WorkspaceClientError.OutcomeUnknown
        val after = list(profileID)
        if (after.pending.isNotEmpty()) throw WorkspaceClientError.OutcomeUnknown
        checkOwner()
        return cleared
    }
}

