package com.meshpay.link.internal

import android.os.Handler
import android.os.Looper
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
     */
    private val pendingOnLoad = sortedMapOf<Long, (LinkLoad) -> Unit>()
    private var nextLaunchId = 1L

    /** Stores [onLoad] for one launch and returns the ID to put in its Intent. */
    @Synchronized
    fun offerOnLoad(onLoad: (LinkLoad) -> Unit): Long {
        val id = nextLaunchId++
        pendingOnLoad[id] = onLoad
        return id
    }

    /**
     * Takes the callback for launch [id], once. Launches start in order, so
     * callbacks of older launches whose Activity never started are dropped too
     * instead of being held for good.
     */
    @Synchronized
    fun takeOnLoad(id: Long): ((LinkLoad) -> Unit)? {
        val onLoad = pendingOnLoad[id]
        pendingOnLoad.headMap(id + 1).clear()
        return onLoad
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
