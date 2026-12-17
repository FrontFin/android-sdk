package com.meshpay.link

import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.webkit.WebView
import androidx.test.core.app.ApplicationProvider
import com.meshpay.link.internal.LinkActivity
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import java.time.Duration

/** The `close` outcome reaching `LinkResult.Exit`, and `onLoad` from `loaded`. */
@RunWith(RobolectricTestRunner::class)
class LinkActivityOutcomeTest {
    private val context = ApplicationProvider.getApplicationContext<android.content.Context>()
    private val looper = shadowOf(Looper.getMainLooper())

    @Test
    fun `close payload fields reach the Exit result`() {
        val activity = launch(LinkContract())
        postFromLink(activity, """{"type":"loaded"}""")
        postFromLink(
            activity,
            """{"type":"close","payload":{"page":"p","status":"canceled","outcome":"pending",""" +
                """"flow":"deposit","step":"p","transferId":"tr-9"}}""",
        )

        assertEquals(
            LinkResult.Exit(LinkExitStatus.CANCELED, LinkExitOutcome.PENDING, "deposit", "p", null, "tr-9", null),
            result(activity),
        )
    }

    @Test
    fun `onLoad fires once per session with Link's mode and tier`() {
        val loads = mutableListOf<LinkLoad>()
        val activity = launch(LinkContract { loads += it })

        postFromLink(activity, """{"type":"loaded","payload":{"mode":"backup","tier":2}}""")
        postFromLink(activity, """{"type":"loaded","payload":{"mode":"normal","tier":1}}""")

        assertEquals(listOf(LinkLoad(LinkLoadMode.BACKUP, 2)), loads)
    }

    @Test
    fun `onLoad from an old Link without a payload reads as normal tier 1`() {
        val loads = mutableListOf<LinkLoad>()
        val activity = launch(LinkContract { loads += it })

        postFromLink(activity, """{"type":"loaded"}""")

        assertEquals(listOf(LinkLoad(LinkLoadMode.NORMAL, 1)), loads)
    }

    @Test
    fun `onLoad does not fire after the session ended, or for a later session`() {
        val loads = mutableListOf<LinkLoad>()
        val first = launch(LinkContract { loads += it })
        postFromLink(first, """{"type":"close","payload":{"status":"canceled"}}""")
        postFromLink(first, """{"type":"loaded"}""")

        val second = launch(LinkContract())
        postFromLink(second, """{"type":"loaded"}""")

        assertEquals(emptyList<LinkLoad>(), loads)
    }

    @Test
    fun `two launches created before either starts each get their own onLoad`() {
        val first = mutableListOf<LinkLoad>()
        val second = mutableListOf<LinkLoad>()
        // A double tap: both Intents exist before either Activity is created.
        val firstIntent = LinkContract { first += it }.createIntent(context, LinkConfiguration("tok", "cid"))
        val secondIntent = LinkContract { second += it }.createIntent(context, LinkConfiguration("tok", "cid"))
        val firstActivity = Robolectric.buildActivity(LinkActivity::class.java, firstIntent).setup().get()
        val secondActivity = Robolectric.buildActivity(LinkActivity::class.java, secondIntent).setup().get()

        postFromLink(secondActivity, """{"type":"loaded","payload":{"mode":"backup","tier":2}}""")
        postFromLink(firstActivity, """{"type":"loaded"}""")

        assertEquals(listOf(LinkLoad(LinkLoadMode.NORMAL, 1)), first)
        assertEquals(listOf(LinkLoad(LinkLoadMode.BACKUP, 2)), second)
    }

    @Test
    fun `onLoad is dropped when the host is destroyed while Link is open`() {
        val loads = mutableListOf<LinkLoad>()
        val host = TestHost(context)
        val intent = LinkContract { loads += it }.createIntent(host, LinkConfiguration("tok", "cid"))
        val activity = Robolectric.buildActivity(LinkActivity::class.java, intent).setup().get()

        host.destroy() // e.g. "Don't keep activities", or a rotation applied when the host comes back
        postFromLink(activity, """{"type":"loaded"}""")

        assertEquals(emptyList<LinkLoad>(), loads)
        assertEquals(0, host.registry.observerCount)
    }

    @Test
    fun `the host is no longer watched once the session ends before Link loads`() {
        val host = TestHost(context)
        val controller =
            Robolectric.buildActivity(
                LinkActivity::class.java,
                LinkContract {}.createIntent(host, LinkConfiguration("tok", "cid")),
            )
        controller.setup()
        assertEquals(1, host.registry.observerCount)

        controller.destroy()

        assertEquals(0, host.registry.observerCount)
    }

    @Test
    fun `onLoad does not fire when Link never loads`() {
        val loads = mutableListOf<LinkLoad>()
        val activity = launch(LinkContract { loads += it })

        looper.idleFor(Duration.ofMinutes(1))

        assertEquals(LinkErrorCode.LOAD_TIMEOUT, (result(activity) as LinkResult.Error).error.code)
        assertEquals(emptyList<LinkLoad>(), loads)
    }

    // --- Helpers -------------------------------------------------------------

    /** Launches through [contract], as the Activity Result API does. */
    private fun launch(contract: LinkContract): LinkActivity =
        Robolectric
            .buildActivity(
                LinkActivity::class.java,
                contract.createIntent(context, LinkConfiguration("tok", "cid")),
            ).setup()
            .get()

    private fun result(activity: LinkActivity): LinkResult? = LinkActivity.resultFrom(shadowOf(activity).resultIntent)

    /** Sends [json] through the SDK's `JSBridge`, the way Link's page does. */
    private fun postFromLink(
        activity: LinkActivity,
        json: String,
    ) {
        val bridge = checkNotNull(shadowOf(findWebView(activity.window.decorView)).getJavascriptInterface("JSBridge"))
        bridge.javaClass
            .getMethod("sendNativeMessage", String::class.java)
            .apply { isAccessible = true }
            .invoke(bridge, json)
        looper.idle()
    }

    private fun findWebView(view: View): WebView = findWebViewOrNull(view) ?: error("no WebView")

    private fun findWebViewOrNull(view: View): WebView? =
        view as? WebView
            ?: (view as? ViewGroup)?.let { group ->
                (0 until group.childCount).firstNotNullOfOrNull { findWebViewOrNull(group.getChildAt(it)) }
            }
}
