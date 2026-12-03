package app.nonet.android

import android.content.Context
import android.content.Intent
import android.net.VpnService
import android.os.ParcelFileDescriptor
import java.io.FileInputStream

/**
 * Local "black hole" VPN. Only the selected apps are routed into the tunnel
 * (addAllowedApplication); every packet they send is read and dropped, so they
 * get no internet on Wi-Fi or mobile data. All other apps bypass the VPN.
 */
class BlockerVpnService : VpnService() {

    private var tun: ParcelFileDescriptor? = null
    private var reader: Thread? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val blocked = BlockStore.get(this)
        if (blocked.isEmpty()) {
            teardown()
            stopSelf()
            return START_NOT_STICKY
        }
        apply(blocked)
        return START_STICKY
    }

    private fun apply(blocked: Set<String>) {
        val builder = Builder()
            .setSession("Block Network")
            .setMtu(1500)
            .addAddress("10.255.0.2", 32)
            .addAddress("fd00::2", 128)
            .addRoute("0.0.0.0", 0)
            .addRoute("::", 0)
            .setBlocking(true)

        var added = 0
        for (pkg in blocked) {
            try {
                builder.addAllowedApplication(pkg)
                added++
            } catch (_: Exception) {
                // app was uninstalled
            }
        }
        if (added == 0) {
            teardown(); stopSelf(); return
        }

        val fresh = builder.establish() ?: run { stopSelf(); return }
        teardown()
        tun = fresh
        reader = Thread {
            val buf = ByteArray(32767)
            try {
                FileInputStream(fresh.fileDescriptor).use { input ->
                    while (!Thread.currentThread().isInterrupted) {
                        if (input.read(buf) < 0) break // drop packet
                    }
                }
            } catch (_: Exception) {
            }
        }.also { it.isDaemon = true; it.start() }
    }

    private fun teardown() {
        reader?.interrupt()
        reader = null
        try { tun?.close() } catch (_: Exception) {}
        tun = null
    }

    override fun onRevoke() {
        teardown()
        stopSelf()
    }

    override fun onDestroy() {
        teardown()
        super.onDestroy()
    }

    companion object {
        /** Start, or re-apply after the blocked list changed. Stops itself if list is empty. */
        fun sync(ctx: Context) {
            ctx.startService(Intent(ctx, BlockerVpnService::class.java))
        }
    }
}
