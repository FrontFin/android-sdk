package com.meshpay.link

import android.content.Context
import android.content.Intent
import androidx.activity.result.contract.ActivityResultContract
import androidx.lifecycle.LifecycleOwner
import com.meshpay.link.internal.ActiveSession
import com.meshpay.link.internal.LinkActivity

/**
 * The Activity Result contract that opens Link and delivers its outcome.
 *
 * ```kotlin
 * val linkLauncher = registerForActivityResult(LinkContract()) { result ->
 *     when (result) {
 *         is LinkResult.Exit  -> handle(result.status)
 *         is LinkResult.Error -> log(result.error.code)
 *     }
 * }
 *
 * linkLauncher.launch(LinkConfiguration(token = sessionToken, clientId = clientId))
 * ```
 *
 * The result is delivered exactly once and survives host Activity recreation. A
 * blank `token` or `clientId` is reported as [LinkResult.Error] with
 * [LinkErrorCode.LOAD_ERROR], not thrown.
 *
 * To know when Link has loaded, pass an `onLoad` callback:
 *
 * ```kotlin
 * registerForActivityResult(LinkContract(onLoad = { load -> log(load.mode, load.tier) })) { … }
 * ```
 */
public class LinkContract : ActivityResultContract<LinkConfiguration, LinkResult> {
    private val onLoad: ((LinkLoad) -> Unit)?

    /** A contract that only delivers the [LinkResult]. */
    public constructor() : super() {
        onLoad = null
    }

    /**
     * A contract that also reports when Link has loaded.
     *
     * @param onLoad called once per session, on the main thread, when Link has
     *   loaded. Link is in front then, so your Activity may be stopped: update
     *   state, not the UI's fragments or dialogs. Not called when the session
     *   ends before Link loads, and not called again after process death. If
     *   your Activity is destroyed while Link is open (including a configuration
     *   change), `onLoad` is dropped: neither the old nor the new instance gets
     *   it. The [LinkResult] still arrives.
     */
    public constructor(onLoad: (LinkLoad) -> Unit) : super() {
        this.onLoad = onLoad
    }

    override fun createIntent(
        context: Context,
        input: LinkConfiguration,
    ): Intent {
        // A function can't travel in an Intent. LinkActivity runs in this process,
        // so the Intent carries a launch ID and the Activity looks the callback up by
        // it. The Activity Result API passes the host Activity as `context`: its
        // lifecycle bounds how long the callback is held.
        val intent = LinkActivity.newIntent(context, input)
        onLoad?.let {
            val id = ActiveSession.offerOnLoad(it, (context as? LifecycleOwner)?.lifecycle)
            intent.putExtra(LinkActivity.EXTRA_LOAD_ID, id)
        }
        return intent
    }

    override fun parseResult(
        resultCode: Int,
        intent: Intent?,
    ): LinkResult =
        LinkActivity.resultFrom(intent)
            // No result extra means the Activity went away without reporting one
            // (e.g. the task was removed). Treat it as a cancel, never an error.
            ?: LinkResult.Exit(LinkExitStatus.CANCELED)
}
