package com.meshpay.link

import com.meshpay.link.internal.LinkMessage
import com.meshpay.link.internal.buildCloseRequestedScript
import com.meshpay.link.internal.buildDocumentStartScript
import com.meshpay.link.internal.buildSdkSpecsScript
import com.meshpay.link.internal.parseLinkMessage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Message parsing and injected-script building. */
@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE)
class BridgeMessageTest {
    private fun exitOf(json: String): LinkResult.Exit = (parseLinkMessage(json) as LinkMessage.Close).exit

    private fun loadOf(json: String): LinkLoad = (parseLinkMessage(json) as LinkMessage.Loaded).load

    private val verifyJson =
        """{"address":"0xabc","message":"Sign me","signedMessageHash":"0xsig",""" +
            """"timeStamp":1734441600000,"isVerified":true}"""

    private val verify = LinkVerifyResult("0xabc", "Sign me", "0xsig", 1_734_441_600_000L, true)

    // --- close: legacy payloads ---------------------------------------------

    @Test
    fun `close with success status`() {
        val message = parseLinkMessage("""{"type":"close","payload":{"status":"success"}}""")
        assertEquals(LinkMessage.Close(LinkResult.Exit(LinkExitStatus.SUCCESS)), message)
        assertEquals(LinkExitStatus.SUCCESS, (message as LinkMessage.Close).exit.status)
    }

    @Test
    fun `close with canceled status`() {
        val message = parseLinkMessage("""{"type":"close","payload":{"status":"canceled"}}""")
        assertEquals(LinkMessage.Close(LinkResult.Exit(LinkExitStatus.CANCELED)), message)
    }

    @Test
    fun `close without a payload is canceled`() {
        assertEquals(LinkResult.Exit(LinkExitStatus.CANCELED), exitOf("""{"type":"close"}"""))
    }

    @Test
    fun `close with a null or non-object payload is canceled`() {
        assertEquals(LinkResult.Exit(LinkExitStatus.CANCELED), exitOf("""{"type":"close","payload":null}"""))
        assertEquals(LinkResult.Exit(LinkExitStatus.CANCELED), exitOf("""{"type":"close","payload":"success"}"""))
        assertEquals(LinkResult.Exit(LinkExitStatus.CANCELED), exitOf("""{"type":"close","payload":[1]}"""))
    }

    @Test
    fun `close with an unknown or non-string status is canceled`() {
        assertEquals(
            LinkResult.Exit(LinkExitStatus.CANCELED),
            exitOf("""{"type":"close","payload":{"status":"whatever"}}"""),
        )
        assertEquals(LinkResult.Exit(LinkExitStatus.CANCELED), exitOf("""{"type":"close","payload":{"status":1}}"""))
    }

    @Test
    fun `old Link payload with only page and status leaves every new field null`() {
        val exit = exitOf("""{"type":"close","payload":{"page":"preview.submittingWallet","status":"success"}}""")
        assertEquals(LinkExitStatus.SUCCESS, exit.status)
        assertNull(exit.outcome)
        assertNull(exit.flow)
        assertNull(exit.step)
        assertNull(exit.failureReason)
        assertNull(exit.transferId)
        assertNull(exit.verifyResult)
    }

    // --- close: outcome payloads --------------------------------------------

    @Test
    fun `full deposit payload`() {
        val exit =
            exitOf(
                """{"type":"close","payload":{"page":"done","status":"success","step":"done",""" +
                    """"outcome":"succeeded","flow":"deposit","transferId":"tr-1"}}""",
            )
        assertEquals(
            LinkResult.Exit(
                LinkExitStatus.SUCCESS,
                LinkExitOutcome.SUCCEEDED,
                LinkFlow.DEPOSIT,
                "done",
                null,
                "tr-1",
                null,
            ),
            exit,
        )
    }

    @Test
    fun `verified payload with a verify result`() {
        val exit =
            exitOf(
                """{"type":"close","payload":{"page":"v","status":"success","outcome":"verified",""" +
                    """"flow":"verify","verifyResult":$verifyJson}}""",
            )
        assertEquals(LinkExitOutcome.VERIFIED, exit.outcome)
        assertEquals(LinkFlow.VERIFY, exit.flow)
        assertEquals(verify, exit.verifyResult)
        assertEquals("0xabc", exit.verifyResult?.address)
        assertEquals("Sign me", exit.verifyResult?.message)
        assertEquals("0xsig", exit.verifyResult?.signedMessageHash)
        assertEquals(1_734_441_600_000L, exit.verifyResult?.timeStamp)
        assertEquals(true, exit.verifyResult?.isVerified)
    }

    @Test
    fun `verified without a verify result`() {
        val exit = exitOf("""{"type":"close","payload":{"status":"success","outcome":"verified","flow":"verify"}}""")
        assertEquals(LinkExitOutcome.VERIFIED, exit.outcome)
        assertNull(exit.verifyResult)
    }

    @Test
    fun `pending payload keeps the transfer id and has no failure reason`() {
        val exit =
            exitOf(
                """{"type":"close","payload":{"page":"p","status":"canceled","outcome":"pending",""" +
                    """"flow":"withdrawal","transferId":"tr-9"}}""",
            )
        assertEquals(LinkExitOutcome.PENDING, exit.outcome)
        assertEquals(LinkFlow.WITHDRAWAL, exit.flow)
        assertEquals("tr-9", exit.transferId)
        assertNull(exit.failureReason)
    }

    @Test
    fun `canceled and failed payloads carry the failure reason`() {
        val canceled =
            exitOf(
                """{"type":"close","payload":{"status":"canceled","outcome":"canceled",""" +
                    """"failureReason":"USER_CLOSED"}}""",
            )
        assertEquals(LinkExitOutcome.CANCELED, canceled.outcome)
        assertEquals("USER_CLOSED", canceled.failureReason)

        val failed =
            exitOf(
                """{"type":"close","payload":{"status":"canceled","outcome":"failed",""" +
                    """"flow":"read-only","failureReason":"RAMP.KYC_REQUIRED"}}""",
            )
        assertEquals(LinkExitOutcome.FAILED, failed.outcome)
        assertEquals(LinkFlow.READ_ONLY, failed.flow)
        assertEquals("RAMP.KYC_REQUIRED", failed.failureReason)
    }

    @Test
    fun `boot error screen sends only an outcome`() {
        val exit = exitOf("""{"type":"close","payload":{"outcome":"failed"}}""")
        assertEquals(LinkResult.Exit(LinkExitStatus.CANCELED, "failed", null, null, null, null, null), exit)
    }

    @Test
    fun `unknown outcome, flow and failure reason pass through unchanged`() {
        val exit =
            exitOf(
                """{"type":"close","payload":{"status":"success","outcome":"refunded_later",""" +
                    """"flow":"subscription","failureReason":"SOMETHING.NEW"}}""",
            )
        assertEquals("refunded_later", exit.outcome)
        assertEquals("subscription", exit.flow)
        assertEquals("SOMETHING.NEW", exit.failureReason)
        assertEquals(LinkExitStatus.SUCCESS, exit.status)
    }

    @Test
    fun `step comes only from Link's step field, never from page`() {
        assertNull(exitOf("""{"type":"close","payload":{"page":"home","status":"canceled"}}""").step)
        assertEquals("review", exitOf("""{"type":"close","payload":{"page":"home","step":"review"}}""").step)
    }

    @Test
    fun `badly typed or empty fields are dropped, the rest kept`() {
        val exit =
            exitOf(
                """{"type":"close","payload":{"status":"success","outcome":1,"flow":null,"step":"",""" +
                    """"failureReason":{"code":"X"},"transferId":["tr"],"verifyResult":"yes"}}""",
            )
        assertEquals(LinkResult.Exit(LinkExitStatus.SUCCESS), exit)

        val partly = exitOf("""{"type":"close","payload":{"status":"canceled","outcome":"failed","flow":7}}""")
        assertEquals("failed", partly.outcome)
        assertNull(partly.flow)
    }

    @Test
    fun `a verify result missing or mistyping any field is dropped whole`() {
        val broken =
            listOf(
                """{"message":"m","signedMessageHash":"s","timeStamp":1,"isVerified":true}""",
                """{"address":"a","signedMessageHash":"s","timeStamp":1,"isVerified":true}""",
                """{"address":"a","message":"m","timeStamp":1,"isVerified":true}""",
                """{"address":"a","message":"m","signedMessageHash":"s","isVerified":true}""",
                """{"address":"a","message":"m","signedMessageHash":"s","timeStamp":1}""",
                """{"address":1,"message":"m","signedMessageHash":"s","timeStamp":1,"isVerified":true}""",
                """{"address":"a","message":"m","signedMessageHash":"s","timeStamp":"1","isVerified":true}""",
                """{"address":"a","message":"m","signedMessageHash":"s","timeStamp":1,"isVerified":false}""",
                """{"address":"a","message":"m","signedMessageHash":"s","timeStamp":1,"isVerified":"true"}""",
                """{"address":"a","message":"m","signedMessageHash":null,"timeStamp":1,"isVerified":true}""",
                """{"address":"","message":"m","signedMessageHash":"s","timeStamp":1,"isVerified":true}""",
                """{"address":"a","message":"","signedMessageHash":"s","timeStamp":1,"isVerified":true}""",
                """{"address":"a","message":"m","signedMessageHash":"","timeStamp":1,"isVerified":true}""",
            )
        broken.forEach { json ->
            val exit =
                exitOf("""{"type":"close","payload":{"status":"success","outcome":"verified","verifyResult":$json}}""")
            assertNull(json, exit.verifyResult)
            assertEquals(LinkExitOutcome.VERIFIED, exit.outcome)
        }
    }

    @Test
    fun `a fractional verify time stamp is truncated to whole milliseconds`() {
        val json = """{"address":"a","message":"m","signedMessageHash":"s","timeStamp":1.9,"isVerified":true}"""
        val exit = exitOf("""{"type":"close","payload":{"verifyResult":$json}}""")
        assertEquals(1L, exit.verifyResult?.timeStamp)
    }

    // --- loaded -------------------------------------------------------------

    @Test
    fun `loaded without a payload reads as normal tier 1`() {
        assertEquals(LinkMessage.Loaded(LinkLoad(LinkLoadMode.NORMAL, 1)), parseLinkMessage("""{"type":"loaded"}"""))
        assertEquals(LinkLoad(LinkLoadMode.NORMAL, 1), loadOf("""{"type":"loaded","payload":null}"""))
    }

    @Test
    fun `loaded with mode and tier`() {
        assertEquals(LinkLoad("normal", 1), loadOf("""{"type":"loaded","payload":{"mode":"normal","tier":1}}"""))
        assertEquals(LinkLoad("backup", 2), loadOf("""{"type":"loaded","payload":{"mode":"backup","tier":2}}"""))
        assertEquals(LinkLoad("backup", 2), loadOf("""{"type":"loaded","payload":{"mode":"backup","tier":2.0}}"""))
        assertEquals(LinkLoad("backup", 2), loadOf("""{"type":"loaded","payload":{"mode":"backup","tier":2e0}}"""))
        assertEquals(LinkLoad("normal", 1), loadOf("""{"type":"loaded","payload":{"tier":2.5}}"""))
    }

    @Test
    fun `loaded with an unknown or mistyped mode or tier falls back to normal tier 1`() {
        assertEquals(LinkLoad("normal", 1), loadOf("""{"type":"loaded","payload":{"mode":"lite","tier":3}}"""))
        assertEquals(LinkLoad(LinkLoadMode.NORMAL, 1), loadOf("""{"type":"loaded","payload":{"mode":1,"tier":"2"}}"""))
    }

    @Test
    fun `dropped and malformed messages yield null`() {
        assertNull(parseLinkMessage("""{"type":"transferFinished","payload":{"userId":"u"}}"""))
        assertNull(parseLinkMessage("""{"type":"brokerageAccountAccessToken"}"""))
        assertNull(parseLinkMessage("""{"type":"unknown"}"""))
        assertNull(parseLinkMessage("""{"no":"type"}"""))
        assertNull(parseLinkMessage("""not json"""))
        assertNull(parseLinkMessage("""[1,2,3]"""))
        assertNull(parseLinkMessage(null))
        assertNull(parseLinkMessage(""))
        assertNull(parseLinkMessage("""{"type":"close","payload":{"status":"success"""))
        assertNull(parseLinkMessage("""{"type":1}"""))
    }

    @Test
    fun `document start script sets the platform and version globals`() {
        val script = buildDocumentStartScript("1.2.3")
        assertTrue(script.contains("""window.meshSdkPlatform = "android";"""))
        assertTrue(script.contains("""window.meshSdkVersion = "1.2.3";"""))
    }

    @Test
    fun `sdk specs script posts the handshake with JSON-encoded values`() {
        val script = buildSdkSpecsScript("1.2.3")
        assertTrue(script.startsWith("window.postMessage("))
        assertTrue(script.contains("\"type\":\"meshSDKSpecs\""))
        assertTrue(script.contains("\"platform\":\"android\""))
        assertTrue(script.contains("\"version\":\"1.2.3\""))
        assertTrue(script.contains(", '*');"))
    }

    @Test
    fun `close requested script posts the closeRequested message`() {
        assertEquals("""window.postMessage({"type":"closeRequested"}, '*');true;""", buildCloseRequestedScript())
    }
}
