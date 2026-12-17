package com.meshpay.link

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Smoke test that the contract builds an Intent for the SDK's Activity. The
 * bridge in a real WebView is covered by [LinkBridgeInstrumentedTest].
 */
@RunWith(AndroidJUnit4::class)
class LinkActivityInstrumentedTest {
    @Test
    fun contractBuildsALaunchableIntent() {
        val context = androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().targetContext
        val intent = LinkContract().createIntent(context, LinkConfiguration("tok", "cid"))
        assertNotNull(intent.component)
    }
}
