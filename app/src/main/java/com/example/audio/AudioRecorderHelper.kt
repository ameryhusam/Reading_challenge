package com.example.audio

import android.content.Context
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import android.util.Log
import java.io.File

class AudioRecorderHelper(private val context: Context) {

    private var recorder: MediaRecorder? = null
    private var player: MediaPlayer? = null
    private var currentFilePath: String? = null

    fun startRecording(): String? {
        stopRecording()
        return try {
            val dir = File(context.filesDir, "recordings").apply { mkdirs() }
            val outFile = File(dir, "reading_${System.currentTimeMillis()}.m4a")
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
                setAudioEncodingBitRate(96000)
                setAudioSamplingRate(44100)
                setOutputFile(outFile.absolutePath)
                prepare()
                start()
            }
            recorder = mediaRecorder
            currentFilePath = outFile.absolutePath
            outFile.absolutePath
        } catch (e: Exception) {
            Log.w("AudioRecorderHelper", "Could not start MediaRecorder: ${e.message}")
            recorder?.release()
            recorder = null
            currentFilePath = null
            null
        }
    }

    fun stopRecording(): String? {
        val path = currentFilePath
        try {
            recorder?.apply {
                stop()
                release()
            }
        } catch (e: Exception) {
            Log.w("AudioRecorderHelper", "MediaRecorder stop warning: ${e.message}")
            recorder?.release()
        } finally {
            recorder = null
        }
        return path?.takeIf { File(it).exists() && File(it).length() > 0L }
    }

    fun playRecording(
        filePath: String,
        onCompletion: () -> Unit,
        onError: (String) -> Unit,
    ) {
        stopPlayback()
        val file = File(filePath)
        if (!file.exists()) {
            onError("ملف التسجيل غير موجود.")
            return
        }
        try {
            player = MediaPlayer().apply {
                setDataSource(filePath)
                setOnCompletionListener {
                    stopPlayback()
                    onCompletion()
                }
                setOnErrorListener { _, _, _ ->
                    stopPlayback()
                    onError("تعذر تشغيل التسجيل الصوتي.")
                    true
                }
                prepare()
                start()
            }
        } catch (e: Exception) {
            Log.e("AudioRecorderHelper", "Playback failed", e)
            stopPlayback()
            onError("تعذر تشغيل التسجيل الصوتي.")
        }
    }

    fun stopPlayback() {
        try {
            player?.apply {
                if (isPlaying) stop()
                release()
            }
        } catch (e: Exception) {
            Log.w("AudioRecorderHelper", "Player release warning: ${e.message}")
        } finally {
            player = null
        }
    }

    fun releaseAll() {
        stopRecording()
        stopPlayback()
    }
}
