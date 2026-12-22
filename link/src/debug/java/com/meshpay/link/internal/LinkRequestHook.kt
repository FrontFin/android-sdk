package com.meshpay.link.internal

import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse

/**
 * Debug builds only (the release build has a no-op copy in `src/release`, with
 * no hook to set): lets instrumented tests answer the Link WebView's requests in
 * place of the network, so they can serve a stub Link page at the Link origin
 * and drive the real bridge.
 */
internal object LinkRequestHook {
    /** Set only by this module's tests. Called on a WebView background thread. */
    @Volatile
    var interceptor: ((WebResourceRequest) -> WebResourceResponse?)? = null

    /** The test's response, or `null` for the network. */
    fun intercept(request: WebResourceRequest): WebResourceResponse? = interceptor?.invoke(request)
}
