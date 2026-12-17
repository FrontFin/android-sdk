package com.meshpay.link.internal

import android.os.Handler
import android.os.Looper
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.meshpay.link.LinkLoad

/**
 * Bridges [com.meshpay.link.LinkHandle.close] to the running [LinkActivity], and
 * hands the `onLoad` callback of [com.meshpay.link.LinkContract] to the
 * [LinkActivity] it launches. At most one session is active at a time, so a
 * single slot is enough for the closer.
 */
internal object ActiveSession {
    private val mainHandler = Handler(Looper.getMainLooper())

    /**
     * `onLoad` callbacks by launch ID. Two launches can both reach `createIntent`
     * before either Activity starts (a fast double tap), so each callback is keyed
     * by an ID its Intent carries, never by "the next session".
     *
     * The callback usually captures the host, so it is held here, and only here,
     * until the first of: Link loads, the session ends, or the host is destroyed.
     * [LinkActivity] keeps only the ID.
     */
    private val pendingOnLoad = sortedMapOf<Long, PendingOnLoad>()
    private var nextLaunchId = 1L

    private class PendingOnLoad(
        val onLoad: (LinkLoad) -> Unit,
        val release: () -> Unit,
    ) {
        /** Whether this launch's [LinkActivity] has started. */
        var started = false
    }

    /**
     * Stores [onLoad] for one launch and returns the ID to put in its Intent.
     * When [host] is destroyed (including a configuration change) the callback
     * is dropped: it never runs on a destroyed host or keeps it in memory. Call on
     * the main thread, as `createIntent` is.
     */
    @Synchronized
    fun offerOnLoad(
        onLoad: (LinkLoad) -> Unit,
        host: Lifecycle?,
    ): Long {
        val id = nextLaunchId++
        if (host?.currentState == Lifecycle.State.DESTROYED) return id
        val observer = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_DESTROY) dropOnLoad(id) }
        host?.addObserver(observer)
        pendingOnLoad[id] = PendingOnLoad(onLoad) { host?.removeObserver(observer) }
        return id
    }

    /**
     * Marks launch [id] as started. Launches start in order, so callbacks of
     * older launches whose Activity never started are dropped instead of held.
     */
    @Synchronized
    fun startOnLoad(id: Long) {
        pendingOnLoad.headMap(id).filterValues { !it.started }.keys.forEach { dropOnLoad(it) }
        pendingOnLoad[id]?.started = true
    }

    /** Takes the callback for launch [id], once. */
    @Synchronized
    fun takeOnLoad(id: Long): ((LinkLoad) -> Unit)? =
        pendingOnLoad.remove(id)?.let {
            it.release()
            it.onLoad
        }

    /** Drops the callback for launch [id], if still held. */
    @Synchronized
    fun dropOnLoad(id: Long) {
        pendingOnLoad.remove(id)?.release()
    }

    @Volatile
    private var closer: (() -> Unit)? = null

    fun register(closer: () -> Unit) {
        this.closer = closer
    }

    fun unregister(closer: () -> Unit) {
        if (this.closer === closer) this.closer = null
    }

    fun requestClose() {
        val current = closer ?: return
        if (Looper.myLooper() == Looper.getMainLooper()) {
            current()
        } else {
            // Re-check on the main thread: the session may have ended (and its
            // Activity been destroyed) between this post and the time it runs.
            mainHandler.post { if (closer === current) current() }
        }
    }
}
