package com.meshpay.link.internal

import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse

/**
 * Only in the `instrumentedTest` build type, which only this module's androidTest
 * uses: lets instrumented tests answer the Link WebView's requests in place of
 * the network, so they can serve a stub Link page at the Link origin and drive
 * the real bridge. Debug and release, the builds an app can consume, get the
 * no-op in `src/noRequestHook`, with no hook to set.
 */
internal object LinkRequestHook {
    /** Set only by this module's tests. Called on a WebView background thread. */
    @Volatile
    var interceptor: ((WebResourceRequest) -> WebResourceResponse?)? = null

    /** The test's response, or `null` for the network. */
    fun intercept(request: WebResourceRequest): WebResourceResponse? = interceptor?.invoke(request)
}
