package com.meshpay.android.example

import android.net.Uri
import android.util.Base64
import com.meshpay.link.LinkEnvironment

/** What `mfs-android://link?token=…` carries, decoded from the link token. */
internal class IncomingLink(
    val token: String,
    val clientId: String,
    val environment: LinkEnvironment?,
) {
    internal companion object {
        /** The host of `mfs-android://link?token=…`. */
        const val HOST = "link"

        /**
         * Reads `mfs-android://link?token=<link token>`, as sent by the `mesh-token` CLI.
         * The link token is a base64-encoded Link URL,
         * `https://link.<env>.meshpay.com/?token=…&clientId=…`; a percent-encoded plain URL also works.
         * Returns `null` for any other link.
         */
        fun parse(data: Uri?): IncomingLink? {
            if (data?.host != HOST) return null
            val linkToken = data.getQueryParameter("token")?.trim().orEmpty()
            if (linkToken.isEmpty()) return null
            val url = Uri.parse(decodeLinkUrl(linkToken) ?: return null)
            // Base64 can decode to an opaque URI (`mailto:…`), whose getQueryParameter throws.
            if (url.scheme != "https" || url.isOpaque) return null
            val token = url.getQueryParameter("token")?.takeIf { it.isNotBlank() } ?: return null
            return IncomingLink(
                token = token,
                clientId = url.getQueryParameter("clientId")?.takeIf { it.isNotBlank() } ?: return null,
                environment = environmentFor(url.host) ?: return null,
            )
        }

        private fun decodeLinkUrl(linkToken: String): String? =
            if (linkToken.startsWith("https://")) {
                linkToken
            } else {
                runCatching { String(Base64.decode(linkToken, Base64.DEFAULT), Charsets.UTF_8) }.getOrNull()
            }

        private fun environmentFor(host: String?): LinkEnvironment? =
            when (host) {
                "link.meshpay.com" -> LinkEnvironment.PROD
                "link.sbx.meshpay.com" -> LinkEnvironment.SBX
                "link.dev.meshpay.com" -> LinkEnvironment.DEV
                else -> null
            }
    }
}
