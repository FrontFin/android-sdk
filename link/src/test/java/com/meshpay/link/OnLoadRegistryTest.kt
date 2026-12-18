package com.meshpay.link

import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import com.meshpay.link.internal.OnLoadRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** How [LinkContract] hands its `onLoad` to [OnLoadRegistry], by launch ID. */
@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE)
class OnLoadRegistryTest {
    private val context = ApplicationProvider.getApplicationContext<android.content.Context>()

    @Test
    fun `each launch carries the ID of its own onLoad callback, taken once`() {
        val first: (LinkLoad) -> Unit = {}
        val second: (LinkLoad) -> Unit = {}
        // Both launches are created before either Activity starts (a double tap).
        val firstId = loadId(LinkContract(first).createIntent(context, LinkConfiguration("tok", "cid")))
        val secondId = loadId(LinkContract(second).createIntent(context, LinkConfiguration("tok", "cid")))

        assertSame(first, OnLoadRegistry.take(firstId))
        assertSame(second, OnLoadRegistry.take(secondId))
        assertNull(OnLoadRegistry.take(firstId))
        assertNull(OnLoadRegistry.take(secondId))
    }

    @Test
    fun `starting a launch drops older ones whose Activity never started`() {
        val staleId = loadId(LinkContract {}.createIntent(context, LinkConfiguration("tok", "cid")))
        val id = loadId(LinkContract {}.createIntent(context, LinkConfiguration("tok", "cid")))

        OnLoadRegistry.start(id)

        assertNull(OnLoadRegistry.take(staleId))
        OnLoadRegistry.drop(id)
    }

    @Test
    fun `a started launch keeps its callback when a later launch starts`() {
        val first: (LinkLoad) -> Unit = {}
        val firstId = loadId(LinkContract(first).createIntent(context, LinkConfiguration("tok", "cid")))
        val secondId = loadId(LinkContract {}.createIntent(context, LinkConfiguration("tok", "cid")))

        OnLoadRegistry.start(firstId)
        OnLoadRegistry.start(secondId)

        assertSame(first, OnLoadRegistry.take(firstId))
        OnLoadRegistry.drop(secondId)
    }

    @Test
    fun `the callback is dropped when the host is destroyed, and stops watching it once taken`() {
        val destroyed = TestHost(context)
        val destroyedId = loadId(LinkContract {}.createIntent(destroyed, LinkConfiguration("tok", "cid")))
        assertEquals(1, destroyed.registry.observerCount)

        destroyed.destroy()

        assertNull(OnLoadRegistry.take(destroyedId))
        assertEquals(0, destroyed.registry.observerCount)

        val alive = TestHost(context)
        val onLoad: (LinkLoad) -> Unit = {}
        val aliveId = loadId(LinkContract(onLoad).createIntent(alive, LinkConfiguration("tok", "cid")))
        assertSame(onLoad, OnLoadRegistry.take(aliveId))
        assertEquals(0, alive.registry.observerCount)
    }

    @Test
    fun `a host already destroyed has its callback never held`() {
        val host = TestHost(context).apply { destroy() }
        val id = loadId(LinkContract {}.createIntent(host, LinkConfiguration("tok", "cid")))

        assertNull(OnLoadRegistry.take(id))
        assertEquals(0, host.registry.observerCount)
    }

    @Test
    fun `a contract without onLoad puts no launch ID in the Intent`() {
        val intent = LinkContract().createIntent(context, LinkConfiguration("tok", "cid"))
        assertFalse(intent.hasExtra(OnLoadRegistry.EXTRA_LOAD_ID))
    }

    private fun loadId(intent: Intent): Long {
        assertTrue(intent.hasExtra(OnLoadRegistry.EXTRA_LOAD_ID))
        return intent.getLongExtra(OnLoadRegistry.EXTRA_LOAD_ID, 0L)
    }
}
