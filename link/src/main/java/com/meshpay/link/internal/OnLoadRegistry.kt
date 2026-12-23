package com.meshpay.link.internal

import android.content.Context
import android.content.Intent
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import com.meshpay.link.LinkLoad

/**
 * Hands the `onLoad` callback of [com.meshpay.link.LinkContract] to the
 * [LinkActivity] it launches.
 *
 * A function can't travel in an Intent. [LinkActivity] runs in this process, so
 * the Intent carries a launch ID and the Activity looks the callback up by it.
 * Two launches can both reach `createIntent` before either Activity starts (a
 * fast double tap), so each callback is keyed by its own launch ID, never by
 * "the next session".
 *
 * The callback usually captures the host, so it is held here, and only here,
 * until the first of: Link loads, the session ends, or the host is destroyed.
 * [LinkActivity] keeps only a [LaunchOnLoad].
 */
internal object OnLoadRegistry {
    /** The launch ID of the host's `onLoad` callback. */
    const val EXTRA_LOAD_ID = "com.meshpay.link.LOAD_ID"

    private val pending = sortedMapOf<Long, PendingOnLoad>()
    private var nextLaunchId = 1L

    private class PendingOnLoad(
        val onLoad: (LinkLoad) -> Unit,
        val release: () -> Unit,
    ) {
        /** Whether this launch's [LinkActivity] has started. */
        var started = false
    }

    /**
     * Holds [onLoad], if any, for the launch [intent] starts, and puts its launch
     * ID in [intent]. The Activity Result API passes the host Activity as
     * [context]: its lifecycle bounds how long the callback is held.
     */
    fun attach(
        intent: Intent,
        onLoad: ((LinkLoad) -> Unit)?,
        context: Context,
    ): Intent {
        if (onLoad == null) return intent
        return intent.putExtra(EXTRA_LOAD_ID, offer(onLoad, (context as? LifecycleOwner)?.lifecycle))
    }

    /** The `onLoad` of the launch [intent] started, for its [LinkActivity]. Call once, from `onCreate`. */
    fun claim(intent: Intent): LaunchOnLoad {
        if (!intent.hasExtra(EXTRA_LOAD_ID)) return LaunchOnLoad(null)
        val id = intent.getLongExtra(EXTRA_LOAD_ID, 0L)
        start(id)
        return LaunchOnLoad(id)
    }

    /**
     * Stores [onLoad] for one launch and returns its ID. When [host] is destroyed
     * (including a configuration change) the callback is dropped: it never runs
     * on a destroyed host or keeps it in memory. Call on the main thread, as
     * `createIntent` is.
     */
    @Synchronized
    fun offer(
        onLoad: (LinkLoad) -> Unit,
        host: Lifecycle?,
    ): Long {
        val id = nextLaunchId++
        if (host?.currentState == Lifecycle.State.DESTROYED) return id
        val observer = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_DESTROY) drop(id) }
        host?.addObserver(observer)
        pending[id] = PendingOnLoad(onLoad) { host?.removeObserver(observer) }
        return id
    }

    /**
     * Marks launch [id] as started. Launches start in order, so callbacks of
     * older launches whose Activity never started are dropped instead of held.
     */
    @Synchronized
    fun start(id: Long) {
        pending.headMap(id).filterValues { !it.started }.keys.forEach { drop(it) }
        pending[id]?.started = true
    }

    /** Takes the callback for launch [id], once. */
    @Synchronized
    fun take(id: Long): ((LinkLoad) -> Unit)? =
        pending.remove(id)?.let {
            it.release()
            it.onLoad
        }

    /** Drops the callback for launch [id], if still held. */
    @Synchronized
    fun drop(id: Long) {
        pending.remove(id)?.release()
    }
}

/**
 * The host's `onLoad` for one [LinkActivity], by launch ID. It runs at most once:
 * the ID is cleared on first use.
 */
internal class LaunchOnLoad(
    private var id: Long?,
) {
    /**
     * Calls `onLoad` with [load] the first time Link loads, unless the session
     * has already ended. Link posts `loaded` again after a reload; that does nothing.
     */
    fun deliver(
        load: LinkLoad,
        sessionOpen: Boolean,
    ) {
        val id = id ?: return
        this.id = null
        val callback = OnLoadRegistry.take(id)
        if (sessionOpen) callback?.invoke(load)
    }

    /** Drops `onLoad` if it was never called. Call from `onDestroy`. */
    fun release() {
        id?.let { OnLoadRegistry.drop(it) }
        id = null
    }
}
