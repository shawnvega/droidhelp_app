package com.bighelp.droidhelp.pairing

/**
 * Errors that can occur during pairing administration operations.
 * Mirrors the iOS `WorkspaceClientError` enum.
 */
sealed class WorkspaceClientError(override val message: String) : Exception(message) {
    /** The requested operation is not available. */
    data class Unavailable(val reason: String) : WorkspaceClientError("Unavailable: $reason")

    /** The workspace owner changed mid-flight. */
    data object OwnerChanged : WorkspaceClientError("Owner changed")

    /** Authentication is required but not present. */
    data object AuthenticationRequired : WorkspaceClientError("Authentication required")

    /** The request was invalid (malformed, missing fields, etc.). */
    data object InvalidRequest : WorkspaceClientError("Invalid request")

    /** The server response was invalid or malformed. */
    data object InvalidResponse : WorkspaceClientError("Invalid response")

    /** The transport layer is unavailable. */
    data object TransportUnavailable : WorkspaceClientError("Transport unavailable")

    /** The server explicitly rejected the request. */
    data class Rejected(val code: Int, override val message: String) :
        WorkspaceClientError("Rejected: $code - $message")

    /** A conflict occurred (e.g., trying to approve a non-existent request). */
    data object Conflict : WorkspaceClientError("Conflict")

    /** The outcome of the operation is unknown (server didn't confirm). */
    data object OutcomeUnknown : WorkspaceClientError("Outcome unknown")

    /** The request or response exceeded size limits. */
    data object CapacityExceeded : WorkspaceClientError("Capacity exceeded")
}

/**
 * Represents the kind of workspace owner.
 */
enum class WorkspaceOwnerKind {
    DIRECT,
    PLUGIN,
}

/**
 * A workspace owner with authentication and connection generation tracking.
 * Mirrors the iOS `WorkspaceOwner` struct.
 */
data class WorkspaceOwner(
    val owner: com.bighelp.droidhelp.transport.Owner,
    val kind: WorkspaceOwnerKind,
) {
    /**
     * Returns the canonical endpoint from the owner's sign-in.
     */
    val canonicalEndpoint: String
        get() = owner.signIn.canonicalEndpoint

    /**
     * Returns the verified principal from the owner's sign-in.
     */
    val verifiedPrincipal: String
        get() = owner.signIn.verifiedPrincipal

    /**
     * Returns the authentication generation from the owner's sign-in.
     */
    val authenticationGeneration: Long
        get() = owner.signIn.authenticationGeneration

    /**
     * Returns the workspace connection generation.
     */
    val connectionGeneration: Long
        get() = owner.workspaceConnectionGeneration
}

