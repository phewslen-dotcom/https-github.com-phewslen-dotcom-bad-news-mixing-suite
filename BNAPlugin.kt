package com.bna.architect.app

import android.content.Intent
import android.os.SystemClock
import android.util.Log
import com.getcapacitor.JSObject
import com.getcapacitor.Plugin
import com.getcapacitor.PluginCall
import com.getcapacitor.PluginMethod
import com.getcapacitor.annotation.CapacitorPlugin

/**
 * B.N.A. CAPACITOR PLUGIN — BNAPlugin.kt
 * JS Bridge v1.9 [SYMBIOSIS] — Kotlin
 *
 * Exposes native Android features to boot.js / index.html:
 *   triggerHaptic()    Fire vibration from JS
 *   recallGhost()      Trigger Ghost Buffer recall
 *   getNfcStatus()     Check NFC hardware availability
 *   setMeltIntensity() Forward melt level to native layer
 *   alphaWaveSent()    Confirm Review Room upload
 *   getGhostStatus()   Query service state
 */
@CapacitorPlugin(name = "BNAPlugin")
class BNAPlugin : Plugin() {

    companion object {
        private const val TAG           = "BNA_Plugin"
        private const val DOUBLE_TAP_MS = 500L
        private var lastNfcTapTime      = 0L

        fun recordNfcTap()  { lastNfcTapTime = SystemClock.elapsedRealtime() }
        fun isDoubleTap()   = SystemClock.elapsedRealtime() - lastNfcTapTime in 1L until DOUBLE_TAP_MS
    }

    // Trigger vibration from JavaScript
    // Usage: Capacitor.Plugins.BNAPlugin.triggerHaptic({ pattern: [0,100,50,200] })
    @PluginMethod
    fun triggerHaptic(call: PluginCall) {
        runCatching {
            (activity as? MainActivity)?.triggerHaptic(longArrayOf(0, 100, 50, 200))
            call.resolve()
            Log.d(TAG, "[B.N.A. PLUGIN] Haptic triggered.")
        }.onFailure { call.reject("Haptic failed: ${it.message}") }
    }

    // Trigger Ghost Buffer recall -> saves last 30s as .wav
    // Usage: await Capacitor.Plugins.BNAPlugin.recallGhost()
    @PluginMethod
    fun recallGhost(call: PluginCall) {
        runCatching {
            context.startService(
                Intent(context, GhostBufferService::class.java)
                    .setAction(GhostBufferService.ACTION_RECALL))
            call.resolve()
            Log.d(TAG, "[B.N.A. PLUGIN] Ghost recall requested.")
        }.onFailure { call.reject("Ghost recall failed: ${it.message}") }
    }

    // Check NFC hardware status
    // Usage: const { available, enabled } = await BNAPlugin.getNfcStatus()
    @PluginMethod
    fun getNfcStatus(call: PluginCall) {
        val nfc = android.nfc.NfcAdapter.getDefaultAdapter(context)
        call.resolve(JSObject().apply {
            put("available", nfc != null)
            put("enabled",   nfc?.isEnabled == true)
        })
    }

    // Forward melt intensity — triggers warning haptic at >0.8
    // Usage: BNAPlugin.setMeltIntensity({ value: 0.9 })
    @PluginMethod
    fun setMeltIntensity(call: PluginCall) {
        val value = call.getFloat("value", 0f)
        Log.d(TAG, "[B.N.A. PLUGIN] Melt intensity: $value")
        if (value > 0.8f) {
            (activity as? MainActivity)?.triggerHaptic(longArrayOf(0, 50, 30, 50, 30, 200))
        }
        call.resolve(JSObject().apply {
            put("acknowledged", true)
            put("intensity",    value)
        })
    }

    // Confirm Alpha Wave upload to Review Room backend
    // Usage: BNAPlugin.alphaWaveSent({ founder: "F_01", thermal: 88 })
    @PluginMethod
    fun alphaWaveSent(call: PluginCall) {
        val founder = call.getString("founder", "UNKNOWN")
        val thermal = call.getInt("thermal", 0)
        Log.d(TAG, "[B.N.A. PLUGIN] Alpha Wave sent — $founder @ $thermal%")
        (activity as? MainActivity)?.triggerHaptic(longArrayOf(0, 200))
        call.resolve(JSObject().apply { put("status", "FORGED") })
    }

    // Query Ghost Buffer service state from JavaScript
    @PluginMethod
    fun getGhostStatus(call: PluginCall) {
        call.resolve(JSObject().apply {
            put("active",     true)
            put("bufferSecs", 30)
            put("sampleRate", 44100)
        })
    }
}