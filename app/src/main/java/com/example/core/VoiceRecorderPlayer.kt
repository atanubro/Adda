package com.example.core

import android.content.Context
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import android.util.Base64
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest
import kotlin.math.roundToInt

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
                // Compact voice bitrate (~3 KB/sec) so recordings sync reliably in Firestore
                setAudioChannels(1)
                setAudioEncodingBitRate(24_000)
                setAudioSamplingRate(16_000)
                setMaxDuration(90_000)
                setOutputFile(outFile.absolutePath)
                prepare()
                start()
            }
            recorder = mediaRecorder
            currentFile = outFile
            startTimeMs = System.currentTimeMillis()
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start recording", e)
            stopRecording(cancel = true)
            false
        }
    }

    fun getMaxAmplitudeNormalized(): Float {
        return try {
            val amp = recorder?.maxAmplitude ?: 0
            // Boost quiet conversational speech so waveform bars stay visually expressive
            val scaled = kotlin.math.sqrt((amp / 32767f).coerceIn(0f, 1f))
            scaled.coerceIn(0.10f, 1f)
        } catch (_: Exception) {
            0.12f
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
            if (cancel || file == null || !file.exists() || file.length() == 0L) {
                file?.delete()
                null
            } else {
                VoiceRecordingResult(file.absolutePath, elapsedSec)
            }
        } catch (e: Exception) {
            Log.w(TAG, "Error stopping recorder: ${e.message}")
            try { activeRecorder.release() } catch (_: Exception) {}
            file?.delete()
            null
        }
    }

    fun playAudio(source: String, onCompletion: () -> Unit): Boolean {
        stopPlayback()
        if (source.isBlank()) return false
        val file = resolvePlayableAudioFile(source) ?: return false
        if (!file.exists() || file.length() == 0L) return false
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
            Log.e(TAG, "Playback error", e)
            stopPlayback()
            false
        }
    }

    fun getPlaybackProgress(): Float {
        val active = player ?: return 0f
        return try {
            val duration = active.duration
            if (duration > 0 && active.isPlaying) {
                (active.currentPosition.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
            } else 0f
        } catch (_: Exception) {
            0f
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

    private fun resolvePlayableAudioFile(source: String): File? {
        return if (source.startsWith(AUDIO_DATA_URI_PREFIX)) {
            decodeDataUriToCacheFile(context, source)
        } else {
            File(source).takeIf { it.exists() }
        }
    }

    companion object {
        private const val TAG = "VoiceRecorder"
        const val AUDIO_DATA_URI_PREFIX = "data:audio/mp4;base64,"
        const val MAX_FIRESTORE_AUDIO_RAW_BYTES = 320_000
        const val DEFAULT_WAVEFORM_BINS = 24

        suspend fun encodeAudioFileToDataUri(
            filePath: String,
            maxRawBytes: Int = MAX_FIRESTORE_AUDIO_RAW_BYTES
        ): String? = withContext(Dispatchers.IO) {
            try {
                val file = File(filePath)
                if (!file.exists() || file.length() <= 0L) return@withContext null
                val bytes = file.readBytes()
                if (bytes.size > maxRawBytes) {
                    Log.w(TAG, "Audio file exceeds Firestore payload limit (${bytes.size} bytes)")
                    return@withContext null
                }
                val b64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
                AUDIO_DATA_URI_PREFIX + b64
            } catch (e: Exception) {
                Log.e(TAG, "Failed to encode audio file for Firestore", e)
                null
            }
        }

        fun decodeDataUriToCacheFile(context: Context, dataUri: String): File? {
            return try {
                val base64Part = dataUri.substringAfter("base64,", missingDelimiterValue = "")
                if (base64Part.isBlank()) return null
                val bytes = Base64.decode(base64Part, Base64.DEFAULT)
                if (bytes.isEmpty()) return null
                val digest = MessageDigest.getInstance("SHA-256")
                    .digest(bytes)
                    .take(10)
                    .joinToString("") { "%02x".format(it) }
                val dir = File(context.cacheDir, "voice_playback").apply { mkdirs() }
                val cached = File(dir, "voice_$digest.m4a")
                if (!cached.exists() || cached.length() != bytes.size.toLong()) {
                    cached.writeBytes(bytes)
                }
                cached
            } catch (e: Exception) {
                Log.e(TAG, "Failed to decode Firestore audio data URI", e)
                null
            }
        }

        fun encodeWaveform(samples: List<Float>, bins: Int = DEFAULT_WAVEFORM_BINS): String {
            val safeBins = bins.coerceIn(8, 32)
            val resampled = resampleWaveform(samples, safeBins)
            return resampled.joinToString(",") { amp ->
                (amp.coerceIn(0.10f, 1f) * 100f).roundToInt().coerceIn(10, 100).toString()
            }
        }

        fun decodeWaveform(encoded: String, bins: Int = DEFAULT_WAVEFORM_BINS): List<Float> {
            val safeBins = bins.coerceIn(8, 32)
            val parsed = encoded
                .split(",")
                .mapNotNull { it.trim().toIntOrNull()?.coerceIn(10, 100)?.div(100f) }
            if (parsed.isEmpty()) {
                return List(safeBins) { idx ->
                    val pattern = listOf(0.24f, 0.45f, 0.72f, 0.56f, 0.88f, 0.64f, 0.38f, 0.78f)
                    pattern[idx % pattern.size]
                }
            }
            return resampleWaveform(parsed, safeBins)
        }

        fun resampleWaveform(samples: List<Float>, targetBins: Int = DEFAULT_WAVEFORM_BINS): List<Float> {
            val safeBins = targetBins.coerceAtLeast(1)
            if (samples.isEmpty()) {
                return List(safeBins) { 0.25f }
            }
            if (samples.size == safeBins) {
                return samples.map { it.coerceIn(0.10f, 1f) }
            }
            return List(safeBins) { i ->
                val start = (i * samples.size) / safeBins
                val end = (((i + 1) * samples.size) / safeBins).coerceAtLeast(start + 1).coerceAtMost(samples.size)
                var peak = 0.12f
                for (j in start until end) {
                    val v = samples[j].coerceIn(0.10f, 1f)
                    if (v > peak) peak = v
                }
                peak
            }
        }
    }
}
