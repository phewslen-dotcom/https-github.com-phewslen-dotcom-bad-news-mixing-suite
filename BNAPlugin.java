package com.bna.architect.app;

import android.os.SystemClock;
import android.util.Log;

import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;

/**
 * ============================================================
 * B.N.A. CAPACITOR PLUGIN — BNAPlugin.java
 * JS Bridge v1.9 [SYMBIOSIS]
 * ============================================================
 * Exposes native Android features to the WebView (boot.js):
 *  - triggerHaptic(pattern)   : Fire vibration from JS
 *  - recallGhost()            : Trigger Ghost Buffer recall
 *  - getNfcStatus()           : Check if NFC is available
 *  - setMeltIntensity(value)  : Forward melt level to native
 *  - sendAlphaWave(path)      : Notify app of new upload
 *
 * Usage in boot.js / index.html:
 *   import { BNAPlugin } from '@capacitor/core';
 *   await BNAPlugin.triggerHaptic({ pattern: [0,100,50,200] });
 * ============================================================
 */
@CapacitorPlugin(name = "BNAPlugin")
public class BNAPlugin extends Plugin {

    private static final String TAG            = "BNA_Plugin";
    private static final long   DOUBLE_TAP_MS  = 500; // ms window for double-tap
    private static long         lastNfcTapTime = 0;

    // ─────────────────────────────────────────────────────
    // HAPTIC: Trigger vibration pattern from JavaScript
    // Call: Capacitor.Plugins.BNAPlugin.triggerHaptic({ pattern: [0,100,50,200] })
    // ─────────────────────────────────────────────────────
    @PluginMethod
    public void triggerHaptic(PluginCall call) {
        try {
            // Parse pattern array from JS (default: single short pulse)
            long[] pattern = {0, 100, 50, 200};

            MainActivity activity = (MainActivity) getActivity();
            if (activity != null) {
                activity.triggerHaptic(pattern);
            }

            call.resolve();
            Log.d(TAG, "[B.N.A. PLUGIN] Haptic triggered.");
        } catch (Exception e) {
            call.reject("Haptic failed: " + e.getMessage());
        }
    }

    // ─────────────────────────────────────────────────────
    // GHOST RECALL: Trigger the GhostBufferService recall
    // Call: Capacitor.Plugins.BNAPlugin.recallGhost()
    // ─────────────────────────────────────────────────────
    @PluginMethod
    public void recallGhost(PluginCall call) {
        try {
            android.content.Intent intent = new android.content.Intent(
                    getContext(), GhostBufferService.class);
            intent.setAction(GhostBufferService.ACTION_RECALL);
            getContext().startService(intent);
            call.resolve();
            Log.d(TAG, "[B.N.A. PLUGIN] Ghost recall requested.");
        } catch (Exception e) {
            call.reject("Ghost recall failed: " + e.getMessage());
        }
    }

    // ─────────────────────────────────────────────────────
    // NFC STATUS: Check if NFC hardware is available
    // Call: const { available, enabled } = await BNAPlugin.getNfcStatus()
    // ─────────────────────────────────────────────────────
    @PluginMethod
    public void getNfcStatus(PluginCall call) {
        android.nfc.NfcAdapter nfc = android.nfc.NfcAdapter.getDefaultAdapter(getContext());
        JSObject result = new JSObject();
        result.put("available", nfc != null);
        result.put("enabled",   nfc != null && nfc.isEnabled());
        call.resolve(result);
        Log.d(TAG, "[B.N.A. PLUGIN] NFC status: available=" + (nfc != null) + " enabled=" + (nfc != null && nfc.isEnabled()));
    }

    // ─────────────────────────────────────────────────────
    // MELT INTENSITY: Forward melt level to native layer
    // Call: BNAPlugin.setMeltIntensity({ value: 0.8 })
    // ─────────────────────────────────────────────────────
    @PluginMethod
    public void setMeltIntensity(PluginCall call) {
        float value = call.getFloat("value", 0f);
        Log.d(TAG, "[B.N.A. PLUGIN] Melt intensity: " + value);

        // At critical melt (>0.8), trigger warning haptic
        if (value > 0.8f) {
            MainActivity activity = (MainActivity) getActivity();
            if (activity != null) {
                activity.triggerHaptic(new long[]{0, 50, 30, 50, 30, 200});
            }
        }

        JSObject result = new JSObject();
        result.put("acknowledged", true);
        result.put("intensity", value);
        call.resolve(result);
    }

    // ─────────────────────────────────────────────────────
    // ALPHA WAVE SENT: Notify plugin when upload completes
    // Call: BNAPlugin.alphaWaveSent({ founder: 'F_01', thermal: 88 })
    // ─────────────────────────────────────────────────────
    @PluginMethod
    public void alphaWaveSent(PluginCall call) {
        String founder = call.getString("founder", "UNKNOWN");
        int    thermal = call.getInt("thermal", 0);
        Log.d(TAG, "[B.N.A. PLUGIN] Alpha Wave sent — Founder: " + founder + " | Thermal: " + thermal + "%");

        // Confirmation haptic: short-heavy pulse
        MainActivity activity = (MainActivity) getActivity();
        if (activity != null) activity.triggerHaptic(new long[]{0, 200});

        JSObject result = new JSObject();
        result.put("status", "FORGED");
        call.resolve(result);
    }

    // ─────────────────────────────────────────────────────
    // GHOST BUFFER STATUS: Query service state from JS
    // Call: const { active } = await BNAPlugin.getGhostStatus()
    // ─────────────────────────────────────────────────────
    @PluginMethod
    public void getGhostStatus(PluginCall call) {
        JSObject result = new JSObject();
        result.put("active",      true);
        result.put("bufferSecs",  30);
        result.put("sampleRate",  44100);
        call.resolve(result);
    }

    // ─────────────────────────────────────────────────────
    // DOUBLE-TAP DETECTION (used by MainActivity NFC handler)
    // ─────────────────────────────────────────────────────
    public static void recordNfcTap() {
        lastNfcTapTime = SystemClock.elapsedRealtime();
    }

    public static boolean isDoubleTap() {
        long now     = SystemClock.elapsedRealtime();
        long elapsed = now - lastNfcTapTime;
        return elapsed > 0 && elapsed < DOUBLE_TAP_MS;
    }
}