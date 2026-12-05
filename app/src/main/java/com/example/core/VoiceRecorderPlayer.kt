package com.example.core

import android.content.Context
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import android.util.Log
import java.io.File

data class VoiceRecordingResult(
    val filePath: String,
    val durationSec: Long
)

class VoiceRecorderPlayer(private val context: Context) {
    private var recorder: MediaRecorder? = null
    private var player: MediaPlayer? = null
    private var currentFile: File? = null
    private var startTimeMs: Long = 0L

    fun startRecording(): Boolean {
        return try {
            stopRecording(cancel = true)
            val outDir = File(context.cacheDir, "voice_notes").apply { mkdirs() }
            val outFile = File(outDir, "voice_${System.currentTimeMillis()}.m4a")
            val mediaRecorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            mediaRecorder.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioEncodingBitRate(64_000)
                setAudioSamplingRate(22_050)
                setOutputFile(outFile.absolutePath)
                prepare()
                start()
            }
            recorder = mediaRecorder
            currentFile = outFile
            startTimeMs = System.currentTimeMillis()
            true
        } catch (e: Exception) {
            Log.e("VoiceRecorder", "Failed to start recording", e)
            stopRecording(cancel = true)
            false
        }
    }

    fun getMaxAmplitudeNormalized(): Float {
        return try {
            val amp = recorder?.maxAmplitude ?: 0
            (amp / 32767f).coerceIn(0.08f, 1f)
        } catch (_: Exception) {
            0.1f
        }
    }

    fun stopRecording(cancel: Boolean = false): VoiceRecordingResult? {
        val activeRecorder = recorder ?: return null
        val file = currentFile
        val elapsedSec = ((System.currentTimeMillis() - startTimeMs) / 1000L).coerceAtLeast(1L)
        recorder = null
        currentFile = null
        return try {
            activeRecorder.stop()
            activeRecorder.release()
            if (cancel || file == null || !file.exists()) {
                file?.delete()
                null
            } else {
                VoiceRecordingResult(file.absolutePath, elapsedSec)
            }
        } catch (e: Exception) {
            Log.w("VoiceRecorder", "Error stopping recorder: ${e.message}")
            try { activeRecorder.release() } catch (_: Exception) {}
            file?.delete()
            null
        }
    }

    fun playAudio(filePath: String, onCompletion: () -> Unit): Boolean {
        stopPlayback()
        val file = File(filePath)
        if (!file.exists()) return false
        return try {
            player = MediaPlayer().apply {
                setDataSource(file.absolutePath)
                setOnCompletionListener {
                    stopPlayback()
                    onCompletion()
                }
                prepare()
                start()
            }
            true
        } catch (e: Exception) {
            Log.e("VoiceRecorder", "Playback error", e)
            stopPlayback()
            false
        }
    }

    fun stopPlayback() {
        try {
            player?.stop()
        } catch (_: Exception) {}
        try {
            player?.release()
        } catch (_: Exception) {}
        player = null
    }

    fun release() {
        stopRecording(cancel = true)
        stopPlayback()
    }
}
