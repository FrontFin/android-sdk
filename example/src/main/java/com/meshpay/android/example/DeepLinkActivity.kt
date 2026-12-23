package com.meshpay.android.example

import android.app.Activity
import android.content.Intent
import android.os.Bundle

/**
 * Receives `mfs-android://…` links.
 *
 * - `mfs-android://link?token=<link token>` (sent by the `mesh-token` CLI) opens
 *   [MainActivity] with the token, which fills in the form and opens Link. A Link
 *   session already open is closed first.
 * - Any other `mfs-android://…` link, e.g. a wallet or exchange app returning the
 *   user, only brings the app back: an open Link session resumes untouched. So
 *   does a `link?token=…` whose token [IncomingLink.parse] rejects.
 *
 * `singleTask` places this Activity in the app's own task even when another app
 * opens the link, so finishing it reveals whatever was on top.
 */
class DeepLinkActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val data = intent.data
        // From Recents, Android replays the link that first started the app, with a spent token.
        val fromRecents = (intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY) != 0
        when {
            // Checked here, not only in MainActivity: CLEAR_TOP closes an open Link session.
            !fromRecents && IncomingLink.parse(data) != null ->
                startActivity(
                    Intent(this, MainActivity::class.java)
                        .setData(data)
                        .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),
                )

            isTaskRoot -> startActivity(Intent(this, MainActivity::class.java))
        }
        finish()
    }
}
