package com.meshpay.link

import android.webkit.WebResourceResponse
import com.meshpay.link.internal.LinkRequestHook
import java.io.ByteArrayInputStream

/**
 * Serves stub pages to the Link WebView instead of the network, through
 * [LinkRequestHook] (instrumentedTest build type only). The WebView treats them
 * as real pages of their URL's origin, so a page at [LINK_ORIGIN] gets the SDK's
 * `JSBridge` exactly as hosted Link does, and no token or network is needed.
 */
internal object StubLink {
    /** The origin `LinkConfiguration` without an environment loads (production). */
    const val LINK_ORIGIN = "https://link.meshpay.com"

    /** Any origin other than Link's. */
    const val OTHER_ORIGIN = "https://other.example"

    /**
     * Serves [pages] by `origin + path` (the query is ignored, so `"$LINK_ORIGIN/"`
     * is the Link URL itself). Every other request gets a 404, never the network.
     */
    fun serve(pages: Map<String, String>) {
        LinkRequestHook.interceptor = { request ->
            val url = request.url
            val html = pages["${url.scheme}://${url.authority}${url.path}"]
            if (html != null) {
                response(200, "OK", "text/html", html)
            } else {
                response(404, "Not Found", "text/plain", "")
            }
        }
    }

    fun reset() {
        LinkRequestHook.interceptor = null
    }

    /**
     * A page whose [script] runs at load. `post(message)` sends a message object
     * to the SDK through `JSBridge.postMessage`, the way hosted Link does.
     */
    fun page(
        script: String,
        body: String = "",
    ): String =
        """
        <!doctype html>
        <html><head><meta charset="utf-8"></head><body>$body
        <script>
          function post(message) { JSBridge.postMessage(JSON.stringify(message)); }
          $script
        </script>
        </body></html>
        """.trimIndent()

    private fun response(
        status: Int,
        reason: String,
        mimeType: String,
        body: String,
    ): WebResourceResponse =
        WebResourceResponse(
            mimeType,
            "utf-8",
            status,
            reason,
            mapOf("Cache-Control" to "no-store"),
            ByteArrayInputStream(body.toByteArray()),
        )
}
