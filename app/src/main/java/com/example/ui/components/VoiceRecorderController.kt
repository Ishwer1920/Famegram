package com.example.ui.components

import android.content.Context
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import android.util.Log
import java.io.File

private const val VOICE_TAG = "VoiceNoteController"

/**
 * Real Android MediaRecorder / MediaPlayer voice note controller.
 * Records AAC audio (.m4a) to app-private storage, tracks duration, supports cancel/discard,
 * preview before send, and inline playback in DM chat rooms.
 */
class VoiceNoteController(private val context: Context) {
    private var recorder: MediaRecorder? = null
    private var player: MediaPlayer? = null
    private var activeRecordingFile: File? = null
    private var recordingStartMs: Long = 0L

    var isRecording: Boolean = false
        private set

    fun startRecording(): Boolean {
        stopPlayback()
        releaseRecorder()
        return try {
            val dir = File(context.filesDir, "voice_notes").apply { mkdirs() }
            val outFile = File(dir, "voice_${System.currentTimeMillis()}.m4a")
            val mr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            mr.setAudioSource(MediaRecorder.AudioSource.MIC)
            mr.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            mr.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            mr.setAudioEncodingBitRate(96_000)
            mr.setAudioSamplingRate(44_100)
            mr.setOutputFile(outFile.absolutePath)
            mr.prepare()
            mr.start()
            recorder = mr
            activeRecordingFile = outFile
            recordingStartMs = System.currentTimeMillis()
            isRecording = true
            true
        } catch (e: Exception) {
            Log.w(VOICE_TAG, "startRecording failed: ${e.message}")
            releaseRecorder()
            false
        }
    }

    /**
     * Stops recording and returns Pair(fileUriString, durationSeconds) if valid, or null on failure.
     */
    fun stopRecording(): Pair<String, Long>? {
        if (!isRecording) return null
        val elapsedSec = ((System.currentTimeMillis() - recordingStartMs) / 1_000L).coerceAtLeast(1L)
        val file = activeRecordingFile
        return try {
            recorder?.stop()
            releaseRecorder()
            if (file != null && file.exists() && file.length() > 0L) {
                file.toURI().toString() to elapsedSec
            } else {
                null
            }
        } catch (e: Exception) {
            Log.w(VOICE_TAG, "stopRecording failed: ${e.message}")
            releaseRecorder()
            file?.delete()
            null
        }
    }

    fun cancelRecording() {
        val file = activeRecordingFile
        try {
            if (isRecording) recorder?.stop()
        } catch (_: Exception) {
        }
        releaseRecorder()
        file?.delete()
    }

    fun playVoiceNote(
        uriOrPath: String,
        onCompleted: () -> Unit,
        onError: (String) -> Unit
    ) {
        stopPlayback()
        try {
            val cleanPath = uriOrPath.removePrefix("file://")
            val mp = MediaPlayer().apply {
                setDataSource(cleanPath)
                setOnCompletionListener {
                    stopPlayback()
                    onCompleted()
                }
                setOnErrorListener { _, _, _ ->
                    stopPlayback()
                    onError("Could not play audio clip")
                    true
                }
                prepare()
                start()
            }
            player = mp
        } catch (e: Exception) {
            Log.w(VOICE_TAG, "playVoiceNote failed: ${e.message}")
            onError("Audio file unavailable on this device")
        }
    }

    fun stopPlayback() {
        try {
            player?.stop()
        } catch (_: Exception) {
        }
        try {
            player?.release()
        } catch (_: Exception) {
        }
        player = null
    }

    private fun releaseRecorder() {
        try {
            recorder?.reset()
            recorder?.release()
        } catch (_: Exception) {
        }
        recorder = null
        activeRecordingFile = null
        isRecording = false
    }

    fun releaseAll() {
        cancelRecording()
        stopPlayback()
    }
}
