package com.meshpay.link

import android.content.Context
import android.content.ContextWrapper
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry

/** A resumed host with its own lifecycle, as the Activity Result API passes the host Activity to `createIntent`. */
internal class TestHost(
    base: Context,
) : ContextWrapper(base),
    LifecycleOwner {
    val registry: LifecycleRegistry =
        LifecycleRegistry.createUnsafe(this).apply { currentState = Lifecycle.State.RESUMED }

    override val lifecycle: Lifecycle get() = registry

    fun destroy() {
        registry.currentState = Lifecycle.State.DESTROYED
    }
}
