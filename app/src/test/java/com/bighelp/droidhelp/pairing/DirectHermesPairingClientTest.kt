package com.bighelp.droidhelp.pairing

import com.bighelp.droidhelp.transport.Owner
import com.bighelp.droidhelp.transport.SignIn
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DirectHermesPairingClientTest {

    private fun owner(): WorkspaceOwner {
        val signIn = SignIn("http://localhost", "user", 1L)
        return WorkspaceOwner(Owner(signIn, 0L), WorkspaceOwnerKind.DIRECT)
    }

    private fun catalogJson(): JsonObject = buildJsonObject {
        put("pending", buildJsonArray {
            add(
                buildJsonObject {
                    put("platform", JsonPrimitive("android"))
                    put("request_id", JsonPrimitive("0123456789abcdef"))
                    put("user_id", JsonPrimitive("user1"))
                    put("user_name", JsonPrimitive("Alice"))
                    put("age_minutes", JsonPrimitive(10))
                },
            )
        })
        put("approved", buildJsonArray { })
    }

    @Test
    fun `list parses catalog`() = runTest {
        val own = owner()
        val transport = PairingHttpTransport { request ->
            when (request.path) {
                "/api/pairing" -> catalogJson()
                else -> buildJsonObject { put("ok", JsonPrimitive(true)) }
            }
        }
        val client = DirectHermesPairingClient(transport, own, { own })
        val result = client.list("profile123")
        assertEquals("profile123", result.profileID)
        assertEquals(1, result.pending.size)
        assertEquals("0123456789abcdef", result.pending[0].requestID)
        assertEquals("Alice", result.pending[0].userName)
    }

    @Test
    fun `list rejects invalid profile`() = runTest {
        val own = owner()
        val transport = PairingHttpTransport { request ->
            buildJsonObject { put("ok", JsonPrimitive(true)) }
        }
        val client = DirectHermesPairingClient(transport, own, { own })
        val thrown = runCatching { client.list("all") }
        assertTrue(thrown.isFailure)
    }

    @Test
    fun `clearPending returns cleared count`() = runTest {
        val own = owner()
        var listCalls = 0
        val transport = PairingHttpTransport { request ->
            when (request.path) {
                "/api/pairing" -> {
                    listCalls += 1
                    if (listCalls == 1) catalogJson() else buildJsonObject {
                        put("pending", buildJsonArray { })
                        put("approved", buildJsonArray { })
                    }
                }
                "/api/pairing/clear-pending" -> buildJsonObject {
                    put("ok", JsonPrimitive(true))
                    put("cleared", JsonPrimitive(1))
                }
                else -> buildJsonObject { put("ok", JsonPrimitive(true)) }
            }
        }
        val client = DirectHermesPairingClient(transport, own, { own })
        val cleared = client.clearPending("profile123")
        assertEquals(1, cleared)
    }
}

