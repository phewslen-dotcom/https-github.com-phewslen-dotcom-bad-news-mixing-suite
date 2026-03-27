package com.bna.architect.app;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.util.Log;

/**
 * ============================================================
 * B.N.A. BOOT RECEIVER — BootReceiver.java
 * Restarts GhostBufferService after device reboot
 * ============================================================
 * Registered in AndroidManifest.xml with:
 *   android.intent.action.BOOT_COMPLETED
 *
 * Ensures the 30-second shadow recording restarts
 * automatically when the device reboots, so Founders
 * never miss a perfect session on power-on.
 * ============================================================
 */
public class BootReceiver extends BroadcastReceiver {

    private static final String TAG = "BNA_BootReceiver";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null) return;

        String action = intent.getAction();
        if (!Intent.ACTION_BOOT_COMPLETED.equals(action)
                && !"android.intent.action.QUICKBOOT_POWERON".equals(action)) {
            return;
        }

        Log.d(TAG, "[B.N.A. BOOT] Device restarted — restarting GhostBufferService...");

        Intent serviceIntent = new Intent(context, GhostBufferService.class);
        serviceIntent.setAction(GhostBufferService.ACTION_START);

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(serviceIntent);
            } else {
                context.startService(serviceIntent);
            }
            Log.d(TAG, "[B.N.A. BOOT] GhostBufferService restarted after reboot.");
        } catch (Exception e) {
            Log.e(TAG, "[B.N.A. BOOT] Failed to restart service: " + e.getMessage());
        }
    }
}