package com.bna.architect.app;

import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.media.AudioFormat;
import android.media.AudioRecord;
import android.media.MediaRecorder;
import android.os.Build;
import android.os.IBinder;
import android.util.Log;

import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.FloatBuffer;

/**
 * ============================================================
 * B.N.A. GHOST BUFFER SERVICE — GhostBufferService.java
 * Foreground Service v1.9 [SHADOW CAPTURE]
 * ============================================================
 * Keeps a 30-second rolling circular audio buffer alive
 * even when the B.N.A. Studio app is backgrounded.
 *
 * Audio captured at 44100Hz, 16-bit PCM, Mono.
 * Buffer size: 44100 * 30 = 1,323,000 samples (~2.5MB RAM).
 *
 * On RECALL: Exports the last 30s as a .wav file and
 * broadcasts the path back to the MainActivity/WebView.
 * ============================================================
 */
public class GhostBufferService extends Service {

    private static final String TAG = "BNA_GhostBuffer";

    // ── Intent Actions ────────────────────────────────────
    public static final String ACTION_START  = "com.bna.architect.ACTION_GHOST_START";
    public static final String ACTION_STOP   = "com.bna.architect.ACTION_GHOST_STOP";
    public static final String ACTION_RECALL = "com.bna.architect.ACTION_GHOST_RECALL";

    // ── Broadcast: notify app that recall file is ready ──
    public static final String BROADCAST_RECALL_READY = "com.bna.architect.GHOST_RECALL_READY";
    public static final String EXTRA_RECALL_PATH      = "recall_file_path";

    // ── Notification ─────────────────────────────────────
    private static final int NOTIFICATION_ID = 1001;

    // ── Audio Config ─────────────────────────────────────
    private static final int SAMPLE_RATE   = 44100;
    private static final int BUFFER_SECS   = 30;
    private static final int CHANNEL_CONFIG = AudioFormat.CHANNEL_IN_MONO;
    private static final int AUDIO_FORMAT  = AudioFormat.ENCODING_PCM_16BIT;
    private static final int TOTAL_SAMPLES = SAMPLE_RATE * BUFFER_SECS;  // 1,323,000

    // ── Circular Buffer ───────────────────────────────────
    private short[]  circularBuffer;
    private int      writeIndex = 0;
    private boolean  isCapturing = false;
    private boolean  isFull      = false;

    // ── AudioRecord ───────────────────────────────────────
    private AudioRecord audioRecord;
    private Thread      captureThread;
    private int         minBufferSize;

    // ─────────────────────────────────────────────────────
    // SERVICE LIFECYCLE: onCreate
    // ─────────────────────────────────────────────────────
    @Override
    public void onCreate() {
        super.onCreate();

        // Allocate the 30-second circular buffer in RAM
        circularBuffer = new short[TOTAL_SAMPLES];
        Log.d(TAG, "[GHOST] Circular buffer allocated: " + TOTAL_SAMPLES + " samples.");

        // Calculate minimum AudioRecord buffer
        minBufferSize = AudioRecord.getMinBufferSize(
                SAMPLE_RATE, CHANNEL_CONFIG, AUDIO_FORMAT);
        if (minBufferSize == AudioRecord.ERROR_BAD_VALUE) {
            minBufferSize = 4096;
        }
    }

    // ─────────────────────────────────────────────────────
    // SERVICE LIFECYCLE: onStartCommand — Handle actions
    // ─────────────────────────────────────────────────────
    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent == null) return START_STICKY;

        String action = intent.getAction();
        if (action == null) action = ACTION_START;

        switch (action) {
            case ACTION_START:
                startForegroundCapture();
                break;
            case ACTION_STOP:
                stopCapture();
                stopSelf();
                break;
            case ACTION_RECALL:
                recallGhostBuffer();
                break;
        }

        // START_STICKY: Android restarts the service if killed
        return START_STICKY;
    }

    // ─────────────────────────────────────────────────────
    // START: Initialize AudioRecord and begin capture
    // ─────────────────────────────────────────────────────
    private void startForegroundCapture() {
        // Promote to foreground with persistent notification
        startForeground(NOTIFICATION_ID, buildNotification());

        if (isCapturing) {
            Log.d(TAG, "[GHOST] Already capturing.");
            return;
        }

        try {
            audioRecord = new AudioRecord(
                    MediaRecorder.AudioSource.MIC,
                    SAMPLE_RATE,
                    CHANNEL_CONFIG,
                    AUDIO_FORMAT,
                    minBufferSize * 4);

            if (audioRecord.getState() != AudioRecord.STATE_INITIALIZED) {
                Log.e(TAG, "[GHOST] AudioRecord initialization failed.");
                return;
            }

            audioRecord.startRecording();
            isCapturing = true;

            // Launch capture thread
            captureThread = new Thread(this::captureLoop, "BNA-GhostCapture");
            captureThread.setDaemon(true);
            captureThread.start();

            Log.d(TAG, "[GHOST] Shadow Capture: ACTIVE at " + SAMPLE_RATE + "Hz.");

        } catch (SecurityException e) {
            Log.e(TAG, "[GHOST] RECORD_AUDIO permission denied: " + e.getMessage());
        } catch (Exception e) {
            Log.e(TAG, "[GHOST] Start failed: " + e.getMessage());
        }
    }

    // ─────────────────────────────────────────────────────
    // CAPTURE LOOP: Continuously fill circular buffer
    // ─────────────────────────────────────────────────────
    private void captureLoop() {
        short[] readBuffer = new short[minBufferSize];

        while (isCapturing && !Thread.currentThread().isInterrupted()) {
            int read = audioRecord.read(readBuffer, 0, readBuffer.length);
            if (read > 0) {
                writeToCircularBuffer(readBuffer, read);
            }
        }

        Log.d(TAG, "[GHOST] Capture loop exited.");
    }

    // ─────────────────────────────────────────────────────
    // CIRCULAR BUFFER: Write samples with wraparound
    // ─────────────────────────────────────────────────────
    private synchronized void writeToCircularBuffer(short[] data, int length) {
        for (int i = 0; i < length; i++) {
            circularBuffer[writeIndex] = data[i];
            writeIndex = (writeIndex + 1) % TOTAL_SAMPLES;
            if (writeIndex == 0) isFull = true;
        }
    }

    // ─────────────────────────────────────────────────────
    // RECALL: Export last 30s as a WAV file
    // ─────────────────────────────────────────────────────
    private synchronized void recallGhostBuffer() {
        Log.d(TAG, "[GHOST] Recall triggered — extracting last 30 seconds...");

        try {
            // Reorder circular buffer into linear timeline
            short[] linear = new short[TOTAL_SAMPLES];
            int readStart = isFull ? writeIndex : 0;
            int count     = isFull ? TOTAL_SAMPLES : writeIndex;

            for (int i = 0; i < count; i++) {
                linear[i] = circularBuffer[(readStart + i) % TOTAL_SAMPLES];
            }

            // Write as WAV file to app files directory
            File outputDir  = getFilesDir();
            File outputFile = new File(outputDir, "GHOST_RECALL_" + System.currentTimeMillis() + ".wav");
            writeWav(outputFile, linear, count);

            Log.d(TAG, "[GHOST] Recall saved: " + outputFile.getAbsolutePath());

            // Broadcast path back to MainActivity/WebView
            Intent broadcast = new Intent(BROADCAST_RECALL_READY);
            broadcast.putExtra(EXTRA_RECALL_PATH, outputFile.getAbsolutePath());
            sendBroadcast(broadcast);

            // Haptic confirmation: double pulse
            triggerHapticFromService(new long[]{0, 80, 40, 180});

        } catch (IOException e) {
            Log.e(TAG, "[GHOST] Recall write failed: " + e.getMessage());
        }
    }

    // ─────────────────────────────────────────────────────
    // WAV WRITER: Encode short[] PCM as standard .wav file
    // ─────────────────────────────────────────────────────
    private void writeWav(File file, short[] pcmData, int sampleCount) throws IOException {
        int byteCount    = sampleCount * 2; // 16-bit = 2 bytes per sample
        int totalSize    = byteCount + 36;  // WAV header = 44 bytes - 8

        FileOutputStream fos = new FileOutputStream(file);

        // RIFF header
        fos.write(new byte[]{'R','I','F','F'});
        writeInt(fos, totalSize);
        fos.write(new byte[]{'W','A','V','E'});

        // fmt chunk
        fos.write(new byte[]{'f','m','t',' '});
        writeInt(fos,  16);          // chunk size
        writeShort(fos, (short) 1);  // PCM format
        writeShort(fos, (short) 1);  // mono
        writeInt(fos, SAMPLE_RATE);
        writeInt(fos, SAMPLE_RATE * 2);  // byte rate
        writeShort(fos, (short) 2);  // block align
        writeShort(fos, (short) 16); // bits per sample

        // data chunk
        fos.write(new byte[]{'d','a','t','a'});
        writeInt(fos, byteCount);

        // Write PCM samples (little-endian)
        for (int i = 0; i < sampleCount; i++) {
            short s = pcmData[i];
            fos.write(s & 0xFF);
            fos.write((s >> 8) & 0xFF);
        }

        fos.flush();
        fos.close();
    }

    private void writeInt(FileOutputStream fos, int value) throws IOException {
        fos.write(value & 0xFF);
        fos.write((value >> 8) & 0xFF);
        fos.write((value >> 16) & 0xFF);
        fos.write((value >> 24) & 0xFF);
    }

    private void writeShort(FileOutputStream fos, short value) throws IOException {
        fos.write(value & 0xFF);
        fos.write((value >> 8) & 0xFF);
    }

    // ─────────────────────────────────────────────────────
    // STOP: Release AudioRecord resources
    // ─────────────────────────────────────────────────────
    private void stopCapture() {
        isCapturing = false;
        if (captureThread != null) {
            captureThread.interrupt();
            captureThread = null;
        }
        if (audioRecord != null) {
            try {
                audioRecord.stop();
                audioRecord.release();
            } catch (Exception ignored) {}
            audioRecord = null;
        }
        stopForeground(true);
        Log.d(TAG, "[GHOST] Shadow Capture stopped.");
    }

    // ─────────────────────────────────────────────────────
    // NOTIFICATION: Required for foreground service
    // ─────────────────────────────────────────────────────
    private Notification buildNotification() {
        // Tap notification -> open app
        Intent openIntent = new Intent(this, MainActivity.class);
        PendingIntent pendingOpen = PendingIntent.getActivity(
                this, 0, openIntent,
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                        ? PendingIntent.FLAG_IMMUTABLE : 0);

        // Recall action from notification
        Intent recallIntent = new Intent(this, GhostBufferService.class);
        recallIntent.setAction(ACTION_RECALL);
        PendingIntent pendingRecall = PendingIntent.getService(
                this, 1, recallIntent,
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                        ? PendingIntent.FLAG_IMMUTABLE : 0);

        return new NotificationCompat.Builder(this, MainActivity.CHANNEL_GHOST)
                .setContentTitle("B.N.A. ARCHITECT")
                .setContentText("Ghost Buffer: Shadow recording active")
                .setSmallIcon(android.R.drawable.ic_btn_speak_now)
                .setOngoing(true)
                .setSilent(true)
                .setContentIntent(pendingOpen)
                .addAction(
                    android.R.drawable.ic_menu_revert,
                    "RECALL GHOST",
                    pendingRecall)
                .build();
    }

    // ─────────────────────────────────────────────────────
    // HAPTIC: Trigger from service context
    // ─────────────────────────────────────────────────────
    private void triggerHapticFromService(long[] pattern) {
        try {
            android.os.Vibrator v = (android.os.Vibrator) getSystemService(VIBRATOR_SERVICE);
            if (v == null) return;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                v.vibrate(android.os.VibrationEffect.createWaveform(pattern, -1));
            } else {
                v.vibrate(pattern, -1);
            }
        } catch (Exception ignored) {}
    }

    // ─────────────────────────────────────────────────────
    // BINDER: Not used (started service, not bound)
    // ─────────────────────────────────────────────────────
    @Nullable
    @Override
    public IBinder onBind(Intent intent) { return null; }

    @Override
    public void onDestroy() {
        stopCapture();
        Log.d(TAG, "[GHOST] GhostBufferService destroyed.");
        super.onDestroy();
    }
}