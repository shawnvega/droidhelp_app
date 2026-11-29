package com.bighelp.droidhelp.pairing

/**
 * Pairing administration interface.
 *
 * Mirrors the iOS `HermesPairingManaging` protocol from
 * `DirectHermesPairingClient.swift`.
 *
 * Pairing administration is separate from bighelp notification registration.
 * Approval accepts only the exact server-side request ID returned by the pairing list;
 * it never accepts, displays, or stores a DM pairing code.
 */
interface HermesPairingManaging {

    /**
     * Returns the pairing catalog for the given profile.
     *
     * @param profileID The profile identifier to query.
     * @return A catalog containing pending requests and approved users.
     * @throws WorkspaceClientError.InvalidRequest if the profile ID is invalid.
     * @throws WorkspaceClientError.InvalidResponse if the server response is malformed.
     * @throws WorkspaceClientError.OwnerChanged if the workspace owner changed mid-flight.
     */
    suspend fun list(profileID: String): HermesPairingCatalog

    /**
     * Approves a pending pairing request.
     *
     * @param request The pending request to approve (must match an entry from [list]).
     * @param profileID The profile identifier.
     * @return The newly approved user entry.
     * @throws WorkspaceClientError.InvalidRequest if the request or profile is invalid.
     * @throws WorkspaceClientError.Conflict if the request is not present in the pending list.
     * @throws WorkspaceClientError.OutcomeUnknown if the server response is unexpected.
     * @throws WorkspaceClientError.OwnerChanged if the workspace owner changed mid-flight.
     */
    suspend fun approve(
        request: HermesPairingPendingRequest,
        profileID: String,
    ): HermesPairingApprovedUser

    /**
     * Revokes an approved pairing.
     *
     * @param user The approved user to revoke (must match an entry from [list]).
     * @param profileID The profile identifier.
     * @throws WorkspaceClientError.InvalidRequest if the user or profile is invalid.
     * @throws WorkspaceClientError.Conflict if the user is not present in the approved list.
     * @throws WorkspaceClientError.OutcomeUnknown if the server response is unexpected.
     * @throws WorkspaceClientError.OwnerChanged if the workspace owner changed mid-flight.
     */
    suspend fun revoke(user: HermesPairingApprovedUser, profileID: String)

    /**
     * Clears all pending pairing requests for a profile.
     *
     * @param profileID The profile identifier.
     * @return The number of pending requests that were cleared.
     * @throws WorkspaceClientError.InvalidRequest if the profile is invalid.
     * @throws WorkspaceClientError.OutcomeUnknown if the server response is unexpected.
     * @throws WorkspaceClientError.OwnerChanged if the workspace owner changed mid-flight.
     */
    suspend fun clearPending(profileID: String): Int
}
