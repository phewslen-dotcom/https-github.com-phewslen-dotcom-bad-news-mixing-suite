package com.bna.architect.app

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.nfc.NfcAdapter
import android.nfc.Tag
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import android.webkit.WebSettings
import androidx.activity.result.contract.ActivityResultContracts
import com.getcapacitor.BridgeActivity

/**
 * B.N.A. ARCHITECT — MainActivity.kt
 * Capacitor Bridge Activity v1.9 [SYMBIOSIS] — Kotlin
 *
 * Responsibilities:
 *  1. Boot Capacitor WebView (loads index.html)
 *  2. Handle NFC tag discovery (Kinetic Gear Handshake)
 *  3. Request all runtime permissions
 *  4. Start GhostBufferService (30s shadow recording)
 *  5. Fire native haptic patterns (Command-V1 sync)
 *  6. Create notification channels for foreground service
 */
class MainActivity : BridgeActivity() {

    companion object {
        private const val TAG           = "BNA_MainActivity"
        const val CHANNEL_GHOST         = "bna_ghost_buffer"
        const val CHANNEL_ALERTS        = "bna_alerts"
        private const val DOUBLE_TAP_MS = 500L

        fun buildPermissionList(): Array<String> = buildList {
            add(android.Manifest.permission.RECORD_AUDIO)
            add(android.Manifest.permission.VIBRATE)
            add(android.Manifest.permission.NFC)
            add(android.Manifest.permission.CAMERA)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                add(android.Manifest.permission.BLUETOOTH_SCAN)
                add(android.Manifest.permission.BLUETOOTH_CONNECT)
            } else {
                @Suppress("DEPRECATION")
                add(android.Manifest.permission.BLUETOOTH)
                @Suppress("DEPRECATION")
                add(android.Manifest.permission.ACCESS_FINE_LOCATION)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(android.Manifest.permission.READ_MEDIA_AUDIO)
                add(android.Manifest.permission.POST_NOTIFICATIONS)
            } else {
                @Suppress("DEPRECATION")
                add(android.Manifest.permission.READ_EXTERNAL_STORAGE)
                @Suppress("DEPRECATION")
                add(android.Manifest.permission.WRITE_EXTERNAL_STORAGE)
            }
        }.toTypedArray()
    }

    private var nfcAdapter: NfcAdapter? = null
    private var lastNfcTapMs = 0L

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        results.forEach { (permission, granted) ->
            Log.d(TAG, "[B.N.A. PERM] $permission: ${if (granted) "GRANTED" else "DENIED"}")
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        registerPlugin(BNAPlugin::class.java)
        createNotificationChannels()
        configureWebView()
        permissionLauncher.launch(buildPermissionList())
        nfcAdapter = NfcAdapter.getDefaultAdapter(this)
        startGhostBufferService()
        Log.d(TAG, "[B.N.A. BOOT] MainActivity v1.9 Symbiosis initialized.")
    }

    override fun onResume() {
        super.onResume()
        enableNfcForegroundDispatch()
    }

    override fun onPause() {
        super.onPause()
        nfcAdapter?.disableForegroundDispatch(this)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val action = intent.action ?: return
        if (action in listOf(
                NfcAdapter.ACTION_NDEF_DISCOVERED,
                NfcAdapter.ACTION_TECH_DISCOVERED,
                NfcAdapter.ACTION_TAG_DISCOVERED)) {
            handleNfcTag(intent)
        }
    }

    private fun handleNfcTag(intent: Intent) {
        val tag: Tag? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(NfcAdapter.EXTRA_TAG, Tag::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(NfcAdapter.EXTRA_TAG)
        }
        val tagId = tag?.id?.joinToString("") { "%02X".format(it) } ?: "UNKNOWN"
        Log.d(TAG, "[B.N.A. NFC] Tag: $tagId")

        val now = System.currentTimeMillis()
        val isDoubleTap = (now - lastNfcTapMs) < DOUBLE_TAP_MS
        lastNfcTapMs = now

        triggerHaptic(longArrayOf(0, 100, 50, 200))

        if (isDoubleTap) {
            Log.d(TAG, "[B.N.A. NFC] Double-tap -> Ghost Recall")
            bridge.webView.evaluateJavascript(
                "window.triggerGhostRecall && window.triggerGhostRecall();", null)
        } else {
            Log.d(TAG, "[B.N.A. NFC] Single-tap -> Thermal Pulse")
            bridge.webView.evaluateJavascript(
                "window.triggerThermalPulse && window.triggerThermalPulse();", null)
            bridge.webView.evaluateJavascript(
                "window.dispatchEvent(new Event('nfc_handshake_success'));", null)
        }
    }

    private fun enableNfcForegroundDispatch() {
        val adapter = nfcAdapter?.takeIf { it.isEnabled } ?: return
        runCatching {
            val intent = Intent(this, javaClass).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
            val flags  = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S)
                PendingIntent.FLAG_MUTABLE else 0
            val pi = PendingIntent.getActivity(this, 0, intent, flags)
            adapter.enableForegroundDispatch(this, pi, null, null)
            Log.d(TAG, "[B.N.A. NFC] Foreground dispatch enabled.")
        }.onFailure { Log.e(TAG, "[B.N.A. NFC] Dispatch failed: ${it.message}") }
    }

    fun triggerHaptic(pattern: LongArray) {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = getSystemService(VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator?.vibrate(VibrationEffect.createWaveform(pattern, -1))
            } else {
                @Suppress("DEPRECATION")
                val v = getSystemService(VIBRATOR_SERVICE) as? Vibrator
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    v?.vibrate(VibrationEffect.createWaveform(pattern, -1))
                } else {
                    @Suppress("DEPRECATION")
                    v?.vibrate(pattern, -1)
                }
            }
        }.onFailure { Log.w(TAG, "[B.N.A. HAPTIC] Failed: ${it.message}") }
    }

    private fun startGhostBufferService() {
        val intent = Intent(this, GhostBufferService::class.java)
            .setAction(GhostBufferService.ACTION_START)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(intent)
        } else {
            startService(intent)
        }
        Log.d(TAG, "[B.N.A. GHOST] GhostBufferService started.")
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = getSystemService(NotificationManager::class.java) ?: return
        NotificationChannel(CHANNEL_GHOST, "Ghost Buffer", NotificationManager.IMPORTANCE_LOW)
            .apply { description = "B.N.A. shadow recording active"; setShowBadge(false) }
            .also { nm.createNotificationChannel(it) }
        NotificationChannel(CHANNEL_ALERTS, "B.N.A. Alerts", NotificationManager.IMPORTANCE_DEFAULT)
            .apply { description = "Review Room and system alerts" }
            .also { nm.createNotificationChannel(it) }
        Log.d(TAG, "[B.N.A.] Notification channels created.")
    }

    private fun configureWebView() {
        bridge?.webView?.settings?.apply {
            mediaPlaybackRequiresUserGesture = false
            javaScriptEnabled               = true
            domStorageEnabled               = true
            setSupportZoom(false)
            builtInZoomControls  = false
            displayZoomControls  = false
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
            }
        }
        Log.d(TAG, "[B.N.A. WEBVIEW] Configured.")
    }
}