package com.meshpay.link

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.result.ActivityResultLauncher
import java.util.concurrent.LinkedBlockingQueue

/**
 * A host app's Activity: registers [contract] with the Activity Result API and
 * queues each [LinkResult] it receives. Set [contract] before launching it.
 */
class LinkTestHostActivity : ComponentActivity() {
    lateinit var launcher: ActivityResultLauncher<LinkConfiguration>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        launcher = registerForActivityResult(checkNotNull(contract) { "set contract first" }) { results.put(it) }
    }

    companion object {
        @Volatile
        var contract: LinkContract? = null

        val results = LinkedBlockingQueue<LinkResult>()
    }
}
