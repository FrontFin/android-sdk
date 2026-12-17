package com.meshpay.link.internal

import android.os.Handler
import android.os.Looper
import com.meshpay.link.LinkLoad

/**
 * Bridges [com.meshpay.link.LinkHandle.close] to the running [LinkActivity], and
 * hands the `onLoad` callback of [com.meshpay.link.LinkContract] to the
 * [LinkActivity] it launches. At most one session is active at a time, so a
 * single slot is enough for each.
 */
internal object ActiveSession {
    private val mainHandler = Handler(Looper.getMainLooper())

    @Volatile
    private var pendingOnLoad: ((LinkLoad) -> Unit)? = null

    /** Set by `LinkContract.createIntent` for the next session; `null` clears an older one. */
    fun offerOnLoad(onLoad: ((LinkLoad) -> Unit)?) {
        pendingOnLoad = onLoad
    }

    /** Taken once by the next [LinkActivity], so it never reaches a later session. */
    fun takeOnLoad(): ((LinkLoad) -> Unit)? {
        val onLoad = pendingOnLoad
        pendingOnLoad = null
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
