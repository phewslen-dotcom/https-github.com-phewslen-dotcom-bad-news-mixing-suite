package com.bna.architect.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log

/**
 * B.N.A. BOOT RECEIVER — BootReceiver.kt
 * Restarts GhostBufferService after device reboot — Kotlin
 *
 * Registered in AndroidManifest.xml with:
 *   android.intent.action.BOOT_COMPLETED
 */
class BootReceiver : BroadcastReceiver() {

    companion object { private const val TAG = "BNA_BootReceiver" }

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED &&
            action != "android.intent.action.QUICKBOOT_POWERON") return

        Log.d(TAG, "[B.N.A. BOOT] Device rebooted — restarting GhostBufferService...")

        val serviceIntent = Intent(context, GhostBufferService::class.java)
            .setAction(GhostBufferService.ACTION_START)

        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(serviceIntent)
            } else {
                context.startService(serviceIntent)
            }
            Log.d(TAG, "[B.N.A. BOOT] GhostBufferService restarted.")
        }.onFailure {
            Log.e(TAG, "[B.N.A. BOOT] Restart failed: ${it.message}")
        }
    }
}