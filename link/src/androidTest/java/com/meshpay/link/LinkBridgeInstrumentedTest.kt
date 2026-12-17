package com.meshpay.link

import android.os.Looper
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.LargeTest
import androidx.test.platform.app.InstrumentationRegistry
import androidx.webkit.WebViewFeature
import com.meshpay.link.StubLink.LINK_ORIGIN
import com.meshpay.link.StubLink.OTHER_ORIGIN
import com.meshpay.link.internal.LinkActivity
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.CopyOnWriteArrayList

/**
 * The Link bridge in a real WebView, through `WebViewCompat.addWebMessageListener`
 * (the JVM tests drive the legacy `addJavascriptInterface` bridge instead). A stub
 * page served at the Link origin posts Link's messages; see [StubLink].
 */
@RunWith(AndroidJUnit4::class)
@LargeTest
class LinkBridgeInstrumentedTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    /** Each `onLoad` call, and whether it ran on the main thread. */
    private val loads = CopyOnWriteArrayList<Pair<LinkLoad, Boolean>>()
    private val contract = LinkContract { loads += it to (Looper.myLooper() == Looper.getMainLooper()) }

    @Before
    fun requireWebMessageListener() {
        // Fail, never skip: without it the SDK falls back to the legacy bridge and
        // these tests would not cover the one they are for.
        assertTrue(
            "WebView lacks WEB_MESSAGE_LISTENER",
            WebViewFeature.isFeatureSupported(WebViewFeature.WEB_MESSAGE_LISTENER),
        )
    }

    @After
    fun tearDown() {
        StubLink.reset()
    }

    @Test
    fun loadedTwiceCallsOnLoadOnceOnTheMainThreadWithLinksModeAndTier() {
        val result =
            openLink(
                """
                post({ type: 'loaded', payload: { mode: 'backup', tier: 2 } });
                post({ type: 'loaded', payload: { mode: 'normal', tier: 1 } });
                post({ type: 'close', payload: { status: 'canceled' } });
                """,
            )

        assertEquals(listOf(LinkLoad(LinkLoadMode.BACKUP, 2) to true), loads)
        assertEquals(LinkResult.Exit(LinkExitStatus.CANCELED), result)
    }

    @Test
    fun loadedWithoutPayloadReadsAsNormalTier1() {
        openLink(
            """
            post({ type: 'loaded' });
            post({ type: 'close' });
            """,
        )

        assertEquals(listOf(LinkLoad(LinkLoadMode.NORMAL, 1) to true), loads)
    }

    @Test
    fun closeOutcomeFieldsReachTheExitResult() {
        // Every field at once, to check each one is passed through.
        val result =
            openLink(
                """
                post({ type: 'loaded' });
                post({
                  type: 'close',
                  payload: {
                    page: 'p', status: 'success', outcome: 'verified', flow: 'verify', step: 'signature',
                    failureReason: 'USER_CLOSED', transferId: 'tr-9',
                    verifyResult: {
                      address: '0xabc', message: 'hello', signedMessageHash: '0xsig',
                      timeStamp: 1700000000000, isVerified: true
                    }
                  }
                });
                """,
            )

        assertEquals(
            LinkResult.Exit(
                LinkExitStatus.SUCCESS,
                LinkExitOutcome.VERIFIED,
                LinkFlow.VERIFY,
                "signature",
                LinkFailureReason.USER_CLOSED,
                "tr-9",
                LinkVerifyResult("0xabc", "hello", "0xsig", 1_700_000_000_000L, true),
            ),
            result,
        )
    }

    @Test
    fun closeBeforeLoadedEndsTheSessionWithoutOnLoad() {
        val result =
            openLink(
                """
                post({
                  type: 'close',
                  payload: { status: 'canceled', outcome: 'canceled', failureReason: 'USER_CLOSED' },
                });
                post({ type: 'loaded' });
                """,
            )
        InstrumentationRegistry.getInstrumentation().waitForIdleSync()

        assertEquals(
            LinkResult.Exit(
                LinkExitStatus.CANCELED,
                LinkExitOutcome.CANCELED,
                null,
                null,
                LinkFailureReason.USER_CLOSED,
                null,
                null,
            ),
            result,
        )
        assertEquals(emptyList<Pair<LinkLoad, Boolean>>(), loads)
    }

    @Test
    fun messagesFromALinkOriginSubframeAreIgnored() {
        // The subframe gets JSBridge (same origin) and posts `loaded` and a
        // `success` close; neither may count. It then tells the main frame, which
        // closes with what the subframe saw in `flow`.
        val result = runWithSubframe("$LINK_ORIGIN/frame")

        assertEquals(
            LinkResult.Exit(LinkExitStatus.CANCELED, null, "object", "main", null, null, null),
            result,
        )
        assertEquals(emptyList<Pair<LinkLoad, Boolean>>(), loads)
    }

    @Test
    fun anotherOriginGetsNoBridge() {
        // The WebView injects JSBridge only into frames of the Link origin.
        val result = runWithSubframe("$OTHER_ORIGIN/frame")

        assertEquals(
            LinkResult.Exit(LinkExitStatus.CANCELED, null, "undefined", "main", null, null, null),
            result,
        )
        assertEquals(emptyList<Pair<LinkLoad, Boolean>>(), loads)
    }

    // --- Helpers -------------------------------------------------------------

    /** Opens Link on a stub page that runs [script], and returns the session's result. */
    private fun openLink(
        script: String,
        extraPages: Map<String, String> = emptyMap(),
        body: String = "",
    ): LinkResult {
        StubLink.serve(mapOf("$LINK_ORIGIN/" to StubLink.page(script, body)) + extraPages)
        val intent = contract.createIntent(context, LinkConfiguration("tok", "cid"))
        return ActivityScenario.launchActivityForResult<LinkActivity>(intent).use { scenario ->
            // Waits for LinkActivity to finish. ActivityScenario hands the result
            // over without the app's class loader, which the framework sets for a
            // real host Activity, so set it before parsing like the host would.
            val result = scenario.result
            val data = result.resultData?.apply { setExtrasClassLoader(LinkResult::class.java.classLoader) }
            assertTrue("no LinkResult in the result", data?.hasExtra(LinkActivity.EXTRA_RESULT) == true)
            contract.parseResult(result.resultCode, data)
        }
    }

    /**
     * The main page embeds [frameUrl], whose page tries to post `loaded` and a
     * `success` close through JSBridge, then tells the main page what
     * `typeof JSBridge` was. The main page waits, so any subframe message would
     * have arrived first, and closes with `flow` = that type and `step` = `main`.
     */
    private fun runWithSubframe(frameUrl: String): LinkResult {
        val frame =
            """
            <!doctype html>
            <html><body><script>
              var bridge = typeof JSBridge;
              if (bridge !== 'undefined') {
                JSBridge.postMessage(JSON.stringify({ type: 'loaded', payload: { mode: 'backup', tier: 2 } }));
                JSBridge.postMessage(JSON.stringify({ type: 'close', payload: { status: 'success', step: 'frame' } }));
              }
              parent.postMessage({ bridge: bridge }, '*');
            </script></body></html>
            """.trimIndent()
        return openLink(
            """
            window.addEventListener('message', function (event) {
              if (!event.data || !event.data.bridge) return;
              var bridge = event.data.bridge;
              setTimeout(function () {
                post({ type: 'close', payload: { status: 'canceled', flow: bridge, step: 'main' } });
              }, 1000);
            });
            """,
            extraPages = mapOf(frameUrl to frame),
            body = "<iframe src=\"$frameUrl\"></iframe>",
        )
    }
}
