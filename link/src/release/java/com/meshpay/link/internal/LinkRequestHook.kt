package com.meshpay.link.internal

import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse

/**
 * Release builds: every request goes to the network. The test hook exists only
 * in the debug build (`src/debug`), so the published AAR has nothing to set.
 */
internal object LinkRequestHook {
    fun intercept(request: WebResourceRequest): WebResourceResponse? = null
}
