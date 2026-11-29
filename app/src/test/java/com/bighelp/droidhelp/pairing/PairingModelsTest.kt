package com.bighelp.droidhelp.pairing

import kotlinx.coroutines.test.runTest
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

/** Unit tests for JSON serialization of the pairing data models. */
class PairingModelsTest {

    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun `BeginPairingInput roundtrips through json`() = runTest {
        val input = BeginPairingInput(
            requestId = "request-1",
            deviceId = "device-1",
            timestamp = 1_700_000_000L,
        )

        val jsonString = Json.encodeToString(BeginPairingInput.serializer(), input)
        val decoded = Json.decodeFromString(BeginPairingInput.serializer(), jsonString)

        assertEquals(input, decoded)
    }

    @Test
    fun `ApprovePairingInput roundtrips through json`() = runTest {
        val input = ApprovePairingInput(
            requestId = "request-2",
            approved = true,
        )

        val jsonString = Json.encodeToString(ApprovePairingInput.serializer(), input)
        val decoded = Json.decodeFromString(ApprovePairingInput.serializer(), jsonString)

        assertEquals(input, decoded)
    }

    @Test
    fun `ClaimPairingInput roundtrips through json`() = runTest {
        val input = ClaimPairingInput(
            requestId = "request-3",
            claimCode = "claim-code-1",
        )

        val jsonString = Json.encodeToString(ClaimPairingInput.serializer(), input)
        val decoded = Json.decodeFromString(ClaimPairingInput.serializer(), jsonString)

        assertEquals(input, decoded)
    }

    @Test
    fun `InspectedPairing roundtrips through json`() = runTest {
        val input = InspectedPairing(
            pairingId = "pairing-1",
            inspector = "inspector-1",
            status = "pending",
        )

        val jsonString = Json.encodeToString(InspectedPairing.serializer(), input)
        val decoded = Json.decodeFromString(InspectedPairing.serializer(), jsonString)

        assertEquals(input, decoded)
    }

    @Test
    fun `HermesPairingPendingRequest round-trips through JSON`() {
        val original = HermesPairingPendingRequest(
            platform = "android",
            requestID = "a1b2c3d4e5f6a7b8",
            userID = "user-123",
            userName = "alice",
            ageMinutes = 5,
        )

        val jsonString = json.encodeToString(original)
        val parsed = json.decodeFromString<HermesPairingPendingRequest>(jsonString)

        assertEquals(original.platform, parsed.platform)
        assertEquals(original.requestID, parsed.requestID)
        assertEquals(original.userID, parsed.userID)
        assertEquals(original.userName, parsed.userName)
        assertEquals(original.ageMinutes, parsed.ageMinutes)
    }

    @Test
    fun `HermesPairingPendingRequest decodes snake_case JSON keys`() {
        val jsonString = """
            {
                "platform": "ios",
                "request_id": "deadbeefcafebabe",
                "user_id": "user-456",
                "user_name": "bob",
                "age_minutes": 120
            }
        """.trimIndent()

        val parsed = json.decodeFromString<HermesPairingPendingRequest>(jsonString)

        assertEquals("ios", parsed.platform)
        assertEquals("deadbeefcafebabe", parsed.requestID)
        assertEquals("user-456", parsed.userID)
        assertEquals("bob", parsed.userName)
        assertEquals(120, parsed.ageMinutes)
    }

    @Test
    fun `HermesPairingApprovedUser round-trips through JSON`() {
        val original = HermesPairingApprovedUser(
            platform = "android",
            userID = "user-123",
            userName = "alice",
            approvedAt = 1700000000L,
        )

        val jsonString = json.encodeToString<HermesPairingApprovedUser>(original)
        val parsed = json.decodeFromString<HermesPairingApprovedUser>(jsonString)

        assertEquals(original.platform, parsed.platform)
        assertEquals(original.userID, parsed.userID)
        assertEquals(original.userName, parsed.userName)
        assertEquals(original.approvedAt, parsed.approvedAt)
    }

    @Test
    fun `HermesPairingApprovedUser decodes null approvedAt`() {
        val jsonString = """
            {
                "platform": "ios",
                "user_id": "user-456",
                "user_name": "bob",
                "approved_at": null
            }
        """.trimIndent()

        val parsed = json.decodeFromString<HermesPairingApprovedUser>(jsonString)

        assertNull(parsed.approvedAt)
        assertEquals("user-456", parsed.userID)
    }

    @Test
    fun `HermesPairingCatalog round-trips through JSON`() {
        val original = HermesPairingCatalog(
            profileID = "profile-abc",
            pending = listOf(
                HermesPairingPendingRequest(
                    platform = "android",
                    requestID = "a1b2c3d4e5f6a7b8",
                    userID = "user-123",
                    userName = "alice",
                    ageMinutes = 5,
                ),
                HermesPairingPendingRequest(
                    platform = "ios",
                    requestID = "deadbeefcafebabe",
                    userID = "user-456",
                    userName = "bob",
                    ageMinutes = 120,
                ),
            ),
            approved = listOf(
                HermesPairingApprovedUser(
                    platform = "android",
                    userID = "user-123",
                    userName = "alice",
                    approvedAt = 1700000000L,
                ),
            ),
        )

        val jsonString = json.encodeToString<HermesPairingCatalog>(original)
        val parsed = json.decodeFromString<HermesPairingCatalog>(jsonString)

        assertEquals(original.profileID, parsed.profileID)
        assertEquals(original.pending.size, parsed.pending.size)
        assertEquals(original.approved.size, parsed.approved.size)

        assertEquals(original.pending[0].requestID, parsed.pending[0].requestID)
        assertEquals(original.pending[1].userName, parsed.pending[1].userName)
        assertEquals(original.approved[0].userID, parsed.approved[0].userID)
        assertEquals(original.approved[0].approvedAt, parsed.approved[0].approvedAt)
    }

    @Test
    fun `HermesPairingCatalog decodes snake_case JSON keys`() {
        val jsonString = """
            {
                "profile_id": "profile-xyz",
                "pending": [
                    {
                        "platform": "android",
                        "request_id": "a1b2c3d4e5f6a7b8",
                        "user_id": "user-123",
                        "user_name": "alice",
                        "age_minutes": 5
                    }
                ],
                "approved": [
                    {
                        "platform": "ios",
                        "user_id": "user-456",
                        "user_name": "bob",
                        "approved_at": 1700000000
                    }
                ]
            }
        """.trimIndent()

        val parsed = json.decodeFromString<HermesPairingCatalog>(jsonString)

        assertEquals("profile-xyz", parsed.profileID)
        assertEquals(1, parsed.pending.size)
        assertEquals("a1b2c3d4e5f6a7b8", parsed.pending[0].requestID)
        assertEquals("alice", parsed.pending[0].userName)
        assertEquals(5, parsed.pending[0].ageMinutes)
        assertEquals(1, parsed.approved.size)
        assertEquals("user-456", parsed.approved[0].userID)
        assertEquals(1700000000L, parsed.approved[0].approvedAt)
    }

    @Test
    fun `HermesPairingCatalog handles empty lists`() {
        val original = HermesPairingCatalog(
            profileID = "profile-empty",
            pending = emptyList(),
            approved = emptyList(),
        )

        val jsonString = json.encodeToString<HermesPairingCatalog>(original)
        val parsed = json.decodeFromString<HermesPairingCatalog>(jsonString)

        assertEquals("profile-empty", parsed.profileID)
        assertEquals(0, parsed.pending.size)
        assertEquals(0, parsed.approved.size)
    }

    @Test
    fun `HermesPairingPendingRequest decodes empty user_name`() {
        val jsonString = """
            {
                "platform": "android",
                "request_id": "a1b2c3d4e5f6a7b8",
                "user_id": "user-123",
                "user_name": "",
                "age_minutes": 0
            }
        """.trimIndent()

        val parsed = json.decodeFromString<HermesPairingPendingRequest>(jsonString)

        assertEquals("", parsed.userName)
        assertEquals(0, parsed.ageMinutes)
    }

    @Test
    fun `HermesPairingApprovedUser decodes missing approved_at`() {
        val jsonString = """
            {
                "platform": "android",
                "user_id": "user-123",
                "user_name": "alice"
            }
        """.trimIndent()

        val parsed = json.decodeFromString<HermesPairingApprovedUser>(jsonString)

        assertNull(parsed.approvedAt)
    }

    @Test
    fun `HermesPairingPendingRequest JSON contains expected keys`() {
        val original = HermesPairingPendingRequest(
            platform = "android",
            requestID = "a1b2c3d4e5f6a7b8",
            userID = "user-123",
            userName = "alice",
            ageMinutes = 5,
        )

        val jsonString = json.encodeToString(original)
        val obj = json.parseToJsonElement(jsonString) as JsonObject

        assertNotNull(obj["platform"])
        assertNotNull(obj["request_id"])
        assertNotNull(obj["user_id"])
        assertNotNull(obj["user_name"])
        assertNotNull(obj["age_minutes"])
        assertEquals(JsonPrimitive("android"), obj["platform"])
        assertEquals(JsonPrimitive("a1b2c3d4e5f6a7b8"), obj["request_id"])
        assertEquals(JsonPrimitive(5), obj["age_minutes"])
    }
}
