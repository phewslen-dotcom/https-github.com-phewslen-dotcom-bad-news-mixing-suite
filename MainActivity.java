package com.bna.architect.app;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Intent;
import android.nfc.NdefMessage;
import android.nfc.NdefRecord;
import android.nfc.NfcAdapter;
import android.nfc.Tag;
import android.os.Build;
import android.os.Bundle;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.os.VibratorManager;
import android.util.Log;
import android.webkit.WebSettings;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.core.content.ContextCompat;

import com.getcapacitor.BridgeActivity;

import java.util.ArrayList;
import java.util.List;

/**
 * ============================================================
 * B.N.A. ARCHITECT — MainActivity.java
 * Capacitor Bridge Activity v1.9 [SYMBIOSIS]
 * ============================================================
 * Responsibilities:
 *  1. Boot the Capacitor WebView (loads index.html)
 *  2. Handle NFC tag discovery (Kinetic Gear Handshake)
 *  3. Request all runtime permissions (Audio, BT, NFC, Storage)
 *  4. Start/stop the GhostBufferService (background recording)
 *  5. Fire native haptic patterns (Command-V1 sync)
 *  6. Create notification channels for foreground service
 * ============================================================
 */
public class MainActivity extends BridgeActivity {

    private static final String TAG = "BNA_MainActivity";

    // ── Notification Channel IDs ──────────────────────────
    public static final String CHANNEL_GHOST    = "bna_ghost_buffer";
    public static final String CHANNEL_ALERTS   = "bna_alerts";

    // ── NFC ───────────────────────────────────────────────
    private NfcAdapter nfcAdapter;

    // ── Permission Launcher ───────────────────────────────
    private ActivityResultLauncher<String[]> permissionLauncher;
    private static final String[] REQUIRED_PERMISSIONS = buildPermissionList();

    // ─────────────────────────────────────────────────────
    // LIFECYCLE: onCreate
    // ─────────────────────────────────────────────────────
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // 1. Register Capacitor plugins
        registerPlugin(BNAPlugin.class);

        // 2. Create notification channels (required before service starts)
        createNotificationChannels();

        // 3. Configure WebView for B.N.A. audio/NFC features
        configureWebView();

        // 4. Set up permission request launcher
        setupPermissionLauncher();

        // 5. Request all permissions on first launch
        requestAllPermissions();

        // 6. Init NFC adapter
        nfcAdapter = NfcAdapter.getDefaultAdapter(this);

        // 7. Start Ghost Buffer foreground service
        startGhostBufferService();

        Log.d(TAG, "[B.N.A. BOOT] MainActivity initialized.");
    }

    // ─────────────────────────────────────────────────────
    // LIFECYCLE: onResume — Re-enable NFC foreground dispatch
    // ─────────────────────────────────────────────────────
    @Override
    protected void onResume() {
        super.onResume();
        enableNfcForegroundDispatch();
    }

    // ─────────────────────────────────────────────────────
    // LIFECYCLE: onPause — Disable NFC foreground dispatch
    // ─────────────────────────────────────────────────────
    @Override
    protected void onPause() {
        super.onPause();
        disableNfcForegroundDispatch();
    }

    // ─────────────────────────────────────────────────────
    // LIFECYCLE: onNewIntent — Handle NFC tag taps
    // ─────────────────────────────────────────────────────
    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);

        String action = intent.getAction();
        if (NfcAdapter.ACTION_NDEF_DISCOVERED.equals(action)
                || NfcAdapter.ACTION_TECH_DISCOVERED.equals(action)
                || NfcAdapter.ACTION_TAG_DISCOVERED.equals(action)) {

            handleNfcTag(intent);
        }
    }

    // ─────────────────────────────────────────────────────
    // NFC: Handle tag discovery from Kinetic Gear
    // ─────────────────────────────────────────────────────
    private void handleNfcTag(Intent intent) {
        Tag tag = intent.getParcelableExtra(NfcAdapter.EXTRA_TAG);
        if (tag == null) return;

        String tagId = bytesToHex(tag.getId());
        Log.d(TAG, "[B.N.A. NFC] Tag detected: " + tagId);

        // Check for double-tap (Ghost Recall) vs single tap (Thermal Pulse)
        boolean isDoubleTap = BNAPlugin.isDoubleTap();

        if (isDoubleTap) {
            // Double-tap: Recall Ghost Buffer
            triggerHaptic(new long[]{0, 100, 50, 200});
            bridge.getWebView().evaluateJavascript(
                "window.triggerGhostRecall && window.triggerGhostRecall();", null);
            Log.d(TAG, "[B.N.A. NFC] Double-tap: Ghost Recall triggered.");
        } else {
            // Single tap: Thermal Pulse Handshake
            triggerHaptic(new long[]{0, 100, 50, 200});
            bridge.getWebView().evaluateJavascript(
                "window.triggerThermalPulse && window.triggerThermalPulse();", null);

            // Also fire nfc_handshake_success event for BNAMaster module
            bridge.getWebView().evaluateJavascript(
                "window.dispatchEvent(new Event('nfc_handshake_success'));", null);
            Log.d(TAG, "[B.N.A. NFC] Single tap: Thermal Pulse triggered.");
        }

        // Store last tap time for double-tap detection
        BNAPlugin.recordNfcTap();
    }

    // ─────────────────────────────────────────────────────
    // NFC: Enable foreground dispatch (intercept tags while open)
    // ─────────────────────────────────────────────────────
    private void enableNfcForegroundDispatch() {
        if (nfcAdapter == null || !nfcAdapter.isEnabled()) return;
        try {
            Intent intent = new Intent(this, getClass())
                    .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP);
            android.app.PendingIntent pendingIntent = android.app.PendingIntent.getActivity(
                    this, 0, intent,
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                            ? android.app.PendingIntent.FLAG_MUTABLE
                            : 0);
            nfcAdapter.enableForegroundDispatch(this, pendingIntent, null, null);
            Log.d(TAG, "[B.N.A. NFC] Foreground dispatch enabled.");
        } catch (Exception e) {
            Log.e(TAG, "[B.N.A. NFC] Foreground dispatch failed: " + e.getMessage());
        }
    }

    private void disableNfcForegroundDispatch() {
        if (nfcAdapter != null) {
            try { nfcAdapter.disableForegroundDispatch(this); } catch (Exception ignored) {}
        }
    }

    // ─────────────────────────────────────────────────────
    // HAPTICS: Trigger vibration patterns (Command-V1 sync)
    // ─────────────────────────────────────────────────────
    public void triggerHaptic(long[] pattern) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                VibratorManager vm = (VibratorManager) getSystemService(VIBRATOR_MANAGER_SERVICE);
                if (vm != null) {
                    vm.getDefaultVibrator().vibrate(
                        VibrationEffect.createWaveform(pattern, -1));
                }
            } else {
                Vibrator v = (Vibrator) getSystemService(VIBRATOR_SERVICE);
                if (v != null) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        v.vibrate(VibrationEffect.createWaveform(pattern, -1));
                    } else {
                        v.vibrate(pattern, -1);
                    }
                }
            }
        } catch (Exception e) {
            Log.w(TAG, "[B.N.A. HAPTIC] Vibration failed: " + e.getMessage());
        }
    }

    // ─────────────────────────────────────────────────────
    // GHOST SERVICE: Start background recording service
    // ─────────────────────────────────────────────────────
    private void startGhostBufferService() {
        Intent serviceIntent = new Intent(this, GhostBufferService.class);
        serviceIntent.setAction(GhostBufferService.ACTION_START);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(serviceIntent);
        } else {
            startService(serviceIntent);
        }
        Log.d(TAG, "[B.N.A. GHOST] GhostBufferService started.");
    }

    // ─────────────────────────────────────────────────────
    // NOTIFICATION CHANNELS
    // ─────────────────────────────────────────────────────
    private void createNotificationChannels() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return;

        NotificationManager nm = getSystemService(NotificationManager.class);
        if (nm == null) return;

        // Ghost Buffer channel (persistent, low priority)
        NotificationChannel ghostChannel = new NotificationChannel(
                CHANNEL_GHOST,
                "Ghost Buffer",
                NotificationManager.IMPORTANCE_LOW);
        ghostChannel.setDescription("B.N.A. shadow recording is active");
        ghostChannel.setShowBadge(false);
        nm.createNotificationChannel(ghostChannel);

        // Alerts channel (Review Room, Melt warnings)
        NotificationChannel alertChannel = new NotificationChannel(
                CHANNEL_ALERTS,
                "B.N.A. Alerts",
                NotificationManager.IMPORTANCE_DEFAULT);
        alertChannel.setDescription("Review Room and system alerts");
        nm.createNotificationChannel(alertChannel);

        Log.d(TAG, "[B.N.A.] Notification channels created.");
    }

    // ─────────────────────────────────────────────────────
    // WEBVIEW CONFIG: Enable audio, hardware acceleration
    // ─────────────────────────────────────────────────────
    private void configureWebView() {
        if (bridge == null || bridge.getWebView() == null) return;
        WebSettings settings = bridge.getWebView().getSettings();

        // Enable Web Audio API
        settings.setMediaPlaybackRequiresUserGesture(false);

        // JavaScript & DOM Storage
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);

        // Allow mixed content (for local server calls)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            settings.setMixedContentMode(WebSettings.MIXED_CONTENT_ALWAYS_ALLOW);
        }

        // Zoom disabled (full-screen tactile UI)
        settings.setSupportZoom(false);
        settings.setBuiltInZoomControls(false);
        settings.setDisplayZoomControls(false);

        Log.d(TAG, "[B.N.A. WEBVIEW] Configured for audio + hardware acceleration.");
    }

    // ─────────────────────────────────────────────────────
    // PERMISSIONS: Build list based on SDK version
    // ─────────────────────────────────────────────────────
    private static String[] buildPermissionList() {
        List<String> perms = new ArrayList<>();
        perms.add(android.Manifest.permission.RECORD_AUDIO);
        perms.add(android.Manifest.permission.VIBRATE);
        perms.add(android.Manifest.permission.NFC);
        perms.add(android.Manifest.permission.CAMERA);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            perms.add(android.Manifest.permission.BLUETOOTH_SCAN);
            perms.add(android.Manifest.permission.BLUETOOTH_CONNECT);
        } else {
            perms.add(android.Manifest.permission.BLUETOOTH);
            perms.add(android.Manifest.permission.ACCESS_FINE_LOCATION);
        }

        if (Build.VERSION.SDK_INT >= 33) { // TIRAMISU
            perms.add(android.Manifest.permission.READ_MEDIA_AUDIO);
            perms.add(android.Manifest.permission.POST_NOTIFICATIONS);
        } else {
            perms.add(android.Manifest.permission.READ_EXTERNAL_STORAGE);
            perms.add(android.Manifest.permission.WRITE_EXTERNAL_STORAGE);
        }

        return perms.toArray(new String[0]);
    }

    private void setupPermissionLauncher() {
        permissionLauncher = registerForActivityResult(
            new ActivityResultContracts.RequestMultiplePermissions(),
            result -> {
                result.forEach((permission, granted) ->
                    Log.d(TAG, "[B.N.A. PERM] " + permission + ": " + (granted ? "GRANTED" : "DENIED"))
                );
            }
        );
    }

    private void requestAllPermissions() {
        permissionLauncher.launch(REQUIRED_PERMISSIONS);
    }

    // ─────────────────────────────────────────────────────
    // UTILITY: Byte array to hex string (for NFC tag ID)
    // ─────────────────────────────────────────────────────
    private static String bytesToHex(byte[] bytes) {
        if (bytes == null) return "null";
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) sb.append(String.format("%02X", b));
        return sb.toString();
    }
}