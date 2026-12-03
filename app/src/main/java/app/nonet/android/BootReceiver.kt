package app.nonet.android

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.VpnService

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        // Only start if VPN consent was already granted and something is blocked.
        if (BlockStore.get(context).isNotEmpty() && VpnService.prepare(context) == null) {
            BlockerVpnService.sync(context)
        }
    }
}
