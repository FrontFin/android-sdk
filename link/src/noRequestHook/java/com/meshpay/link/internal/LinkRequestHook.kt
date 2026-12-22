package com.meshpay.link.internal

import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse

/**
 * Debug and release builds: every request goes to the network. The test hook
 * exists only in the `instrumentedTest` build type (`src/instrumentedTest`),
 * which only this module's androidTest uses, so no build an app can consume
 * has anything to set.
 */
internal object LinkRequestHook {
    fun intercept(request: WebResourceRequest): WebResourceResponse? = null
}
