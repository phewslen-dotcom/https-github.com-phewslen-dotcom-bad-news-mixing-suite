package com.bna.architect.app

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Build
import android.os.IBinder
import android.os.VibrationEffect
import android.os.Vibrator
import android.util.Log
import androidx.core.app.NotificationCompat
import java.io.File
import java.io.FileOutputStream
import java.io.IOException

/**
 * B.N.A. GHOST BUFFER SERVICE — GhostBufferService.kt
 * Foreground Service v1.9 [SHADOW CAPTURE] — Kotlin
 *
 * Keeps a 30-second rolling circular audio buffer alive
 * when the app is backgrounded. On RECALL, exports last
 * 30 seconds as a .wav file and broadcasts the path back.
 *
 * Audio: 44100Hz | 16-bit PCM | Mono
 * Buffer: 44100 * 30 = 1,323,000 samples (~2.5MB RAM)
 */
class GhostBufferService : Service() {

    companion object {
        private const val TAG             = "BNA_GhostBuffer"
        const val ACTION_START            = "com.bna.architect.ACTION_GHOST_START"
        const val ACTION_STOP             = "com.bna.architect.ACTION_GHOST_STOP"
        const val ACTION_RECALL           = "com.bna.architect.ACTION_GHOST_RECALL"
        const val BROADCAST_RECALL_READY  = "com.bna.architect.GHOST_RECALL_READY"
        const val EXTRA_RECALL_PATH       = "recall_file_path"
        private const val NOTIFICATION_ID = 1001
        private const val SAMPLE_RATE     = 44100
        private const val BUFFER_SECS     = 30
        private const val TOTAL_SAMPLES   = SAMPLE_RATE * BUFFER_SECS
    }

    // Circular buffer
    private val circularBuffer = ShortArray(TOTAL_SAMPLES)
    private var writeIndex     = 0
    private var isFull         = false
    @Volatile private var isCapturing = false

    private var audioRecord: AudioRecord? = null
    private var captureThread: Thread?    = null
    private var minBufferSize             = 4096

    override fun onCreate() {
        super.onCreate()
        minBufferSize = AudioRecord.getMinBufferSize(
            SAMPLE_RATE,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(4096)
        Log.d(TAG, "[GHOST] Service created. Buffer: $TOTAL_SAMPLES samples.")
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action ?: ACTION_START) {
            ACTION_START  -> startForegroundCapture()
            ACTION_STOP   -> { stopCapture(); stopSelf() }
            ACTION_RECALL -> recallGhostBuffer()
        }
        return START_STICKY
    }

    private fun startForegroundCapture() {
        startForeground(NOTIFICATION_ID, buildNotification())
        if (isCapturing) { Log.d(TAG, "[GHOST] Already capturing."); return }
        try {
            audioRecord = AudioRecord(
                MediaRecorder.AudioSource.MIC,
                SAMPLE_RATE,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                minBufferSize * 4
            ).also {
                if (it.state != AudioRecord.STATE_INITIALIZED) {
                    Log.e(TAG, "[GHOST] AudioRecord init failed."); return
                }
                it.startRecording()
            }
            isCapturing  = true
            captureThread = Thread(::captureLoop, "BNA-GhostCapture")
                .apply { isDaemon = true; start() }
            Log.d(TAG, "[GHOST] Shadow Capture ACTIVE at ${SAMPLE_RATE}Hz.")
        } catch (e: SecurityException) {
            Log.e(TAG, "[GHOST] RECORD_AUDIO permission denied: ${e.message}")
        } catch (e: Exception) {
            Log.e(TAG, "[GHOST] Start failed: ${e.message}")
        }
    }

    private fun captureLoop() {
        val readBuffer = ShortArray(minBufferSize)
        while (isCapturing && !Thread.currentThread().isInterrupted) {
            val read = audioRecord?.read(readBuffer, 0, readBuffer.size) ?: break
            if (read > 0) writeToCircularBuffer(readBuffer, read)
        }
        Log.d(TAG, "[GHOST] Capture loop exited.")
    }

    @Synchronized
    private fun writeToCircularBuffer(data: ShortArray, length: Int) {
        for (i in 0 until length) {
            circularBuffer[writeIndex] = data[i]
            writeIndex = (writeIndex + 1) % TOTAL_SAMPLES
            if (writeIndex == 0) isFull = true
        }
    }

    @Synchronized
    private fun recallGhostBuffer() {
        Log.d(TAG, "[GHOST] Recall triggered — extracting last 30 seconds...")
        try {
            val linear    = ShortArray(TOTAL_SAMPLES)
            val readStart = if (isFull) writeIndex else 0
            val count     = if (isFull) TOTAL_SAMPLES else writeIndex
            for (i in 0 until count) {
                linear[i] = circularBuffer[(readStart + i) % TOTAL_SAMPLES]
            }
            val outputFile = File(filesDir, "GHOST_RECALL_${System.currentTimeMillis()}.wav")
            writeWav(outputFile, linear, count)
            Log.d(TAG, "[GHOST] Saved: ${outputFile.absolutePath}")
            sendBroadcast(Intent(BROADCAST_RECALL_READY).apply {
                putExtra(EXTRA_RECALL_PATH, outputFile.absolutePath)
            })
            triggerHaptic(longArrayOf(0, 80, 40, 180))
        } catch (e: IOException) {
            Log.e(TAG, "[GHOST] Recall write failed: ${e.message}")
        }
    }

    private fun writeWav(file: File, pcm: ShortArray, sampleCount: Int) {
        val byteCount = sampleCount * 2
        FileOutputStream(file).use { fos ->
            // RIFF header
            fos.write("RIFF".toByteArray())
            fos.writeInt(byteCount + 36)
            fos.write("WAVE".toByteArray())
            // fmt chunk
            fos.write("fmt ".toByteArray())
            fos.writeInt(16)
            fos.writeShort(1)           // PCM
            fos.writeShort(1)           // Mono
            fos.writeInt(SAMPLE_RATE)
            fos.writeInt(SAMPLE_RATE * 2)
            fos.writeShort(2)
            fos.writeShort(16)
            // data chunk
            fos.write("data".toByteArray())
            fos.writeInt(byteCount)
            for (i in 0 until sampleCount) {
                val s = pcm[i]
                fos.write(s.toInt() and 0xFF)
                fos.write((s.toInt() shr 8) and 0xFF)
            }
        }
    }

    // Extension helpers for WAV header writing
    private fun FileOutputStream.writeInt(value: Int) {
        write(value and 0xFF)
        write((value shr 8) and 0xFF)
        write((value shr 16) and 0xFF)
        write((value shr 24) and 0xFF)
    }
    private fun FileOutputStream.writeShort(value: Int) {
        write(value and 0xFF)
        write((value shr 8) and 0xFF)
    }

    private fun stopCapture() {
        isCapturing = false
        captureThread?.interrupt(); captureThread = null
        runCatching { audioRecord?.stop(); audioRecord?.release() }
        audioRecord = null
        stopForeground(true)
        Log.d(TAG, "[GHOST] Shadow Capture stopped.")
    }

    private fun buildNotification(): Notification {
        val openPi = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java),
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S)
                PendingIntent.FLAG_IMMUTABLE else 0)
        val recallPi = PendingIntent.getService(
            this, 1,
            Intent(this, GhostBufferService::class.java).setAction(ACTION_RECALL),
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S)
                PendingIntent.FLAG_IMMUTABLE else 0)
        return NotificationCompat.Builder(this, MainActivity.CHANNEL_GHOST)
            .setContentTitle("B.N.A. ARCHITECT")
            .setContentText("Ghost Buffer: Shadow recording active")
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setOngoing(true)
            .setSilent(true)
            .setContentIntent(openPi)
            .addAction(android.R.drawable.ic_menu_revert, "RECALL GHOST", recallPi)
            .build()
    }

    private fun triggerHaptic(pattern: LongArray) {
        runCatching {
            @Suppress("DEPRECATION")
            val v = getSystemService(VIBRATOR_SERVICE) as? Vibrator
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                v?.vibrate(VibrationEffect.createWaveform(pattern, -1))
            } else {
                @Suppress("DEPRECATION")
                v?.vibrate(pattern, -1)
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        stopCapture()
        Log.d(TAG, "[GHOST] GhostBufferService destroyed.")
        super.onDestroy()
    }
}