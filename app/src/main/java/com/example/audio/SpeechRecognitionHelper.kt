package com.example.audio

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log

/**
 * On-device & offline-first Arabic SpeechRecognizer wrapper.
 * - Uses SpeechRecognizer.createOnDeviceSpeechRecognizer on Android 12+ when supported.
 * - Falls back to standard SpeechRecognizer with EXTRA_PREFER_OFFLINE when offline is requested.
 * - Automatically restarts between reading pauses without interrupting the student.
 */
interface BalloonSpeechController {
    var onTranscriptUpdated: ((fullText: String, interimText: String) -> Unit)?
    var onErrorStatus: ((String) -> Unit)?
    fun isAvailable(): Boolean
    fun isOnDeviceSupported(): Boolean
    fun startListening(preferOffline: Boolean = true)
    fun stopListening(): String
}

/** Android SpeechRecognizer adapter used by the production application. */
class SpeechRecognitionHelper(private val context: Context) : BalloonSpeechController {

    private var speechRecognizer: SpeechRecognizer? = null
    private var shouldContinue = false
    private var usingOnDeviceEngine = false
    private var consecutiveHardErrors = 0
    private val mainHandler = Handler(Looper.getMainLooper())
    private val finalizedChunks = StringBuilder()

    override var onTranscriptUpdated: ((fullText: String, interimText: String) -> Unit)? = null
    override var onErrorStatus: ((String) -> Unit)? = null

    override fun isAvailable(): Boolean {
        val onDevice = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            SpeechRecognizer.isOnDeviceRecognitionAvailable(context)
        } else {
            false
        }
        return onDevice || SpeechRecognizer.isRecognitionAvailable(context)
    }

    override fun isOnDeviceSupported(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            SpeechRecognizer.isOnDeviceRecognitionAvailable(context)
        } else {
            false
        }
    }

    override fun startListening(preferOffline: Boolean) {
        if (!isAvailable()) {
            onErrorStatus?.invoke("خدمة التعرف الصوتي غير متوفرة على هذا الجهاز — يمكنك استخدام التسجيل الصوتي المحلي أو التقييم التجريبي.")
            return
        }
        finalizedChunks.clear()
        consecutiveHardErrors = 0
        shouldContinue = true
        createAndStartRecognizer(preferOffline, allowFallbackToStandard = true)
    }

    private fun createAndStartRecognizer(
        preferOffline: Boolean,
        allowFallbackToStandard: Boolean,
    ) {
        if (!shouldContinue) return
        try {
            val canUseOnDevice = preferOffline &&
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                SpeechRecognizer.isOnDeviceRecognitionAvailable(context)
            val intent = buildRecognitionIntent(preferOffline)
            val existingRecognizer = speechRecognizer
            if (existingRecognizer != null && usingOnDeviceEngine == canUseOnDevice) {
                // Reuse the recognizer between result chunks instead of destroying and
                // recreating the Android speech service after every short pause.
                mainHandler.postDelayed({
                    if (shouldContinue && speechRecognizer === existingRecognizer) {
                        runCatching { existingRecognizer.startListening(intent) }
                            .onFailure { error ->
                                Log.w("SpeechRecHelper", "Could not resume recognition", error)
                            }
                    }
                }, 120L)
                return
            }

            speechRecognizer?.destroy()
            val recognizer = if (canUseOnDevice) {
                usingOnDeviceEngine = true
                SpeechRecognizer.createOnDeviceSpeechRecognizer(context)
            } else {
                usingOnDeviceEngine = false
                SpeechRecognizer.createSpeechRecognizer(context)
            }
            speechRecognizer = recognizer

            recognizer.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    consecutiveHardErrors = 0
                }
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() {}

                override fun onError(error: Int) {
                    if (!shouldContinue) return
                    when (error) {
                        SpeechRecognizer.ERROR_NO_MATCH,
                        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> {
                            consecutiveHardErrors = 0
                            // Silence or pause while reading: silently restart without interrupting student
                            createAndStartRecognizer(preferOffline, allowFallbackToStandard)
                        }
                        SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED,
                        SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE -> {
                            if (preferOffline && allowFallbackToStandard && SpeechRecognizer.isRecognitionAvailable(context)) {
                                onErrorStatus?.invoke("حزمة اللغة العربية غير متوفرة محلياً؛ تم التحويل إلى التعرف الصوتي عبر النظام.")
                                createAndStartRecognizer(preferOffline = false, allowFallbackToStandard = false)
                            } else {
                                shouldContinue = false
                                onErrorStatus?.invoke("يرجى تنزيل حزمة اللغة العربية (ar-SA) من إعدادات الصوت في الجهاز للعمل بدون إنترنت.")
                            }
                        }
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> {
                            shouldContinue = false
                            onErrorStatus?.invoke("يرجى منح صلاحية الميكروفون للاستماع إلى القراءة.")
                        }
                        SpeechRecognizer.ERROR_NETWORK,
                        SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> {
                            if (allowFallbackToStandard && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && SpeechRecognizer.isOnDeviceRecognitionAvailable(context)) {
                                createAndStartRecognizer(preferOffline = true, allowFallbackToStandard = false)
                            } else {
                                onErrorStatus?.invoke("لا يوجد اتصال بالإنترنت وحزمة الصوت المحلية غير مثبتة؛ يمكنك التسجيل المحلي.")
                                shouldContinue = false
                            }
                        }
                        else -> {
                            consecutiveHardErrors++
                            Log.w("SpeechRecHelper", "SpeechRecognizer error code: $error (attempt=$consecutiveHardErrors, onDevice=$usingOnDeviceEngine)")
                            if (consecutiveHardErrors >= 3) {
                                shouldContinue = false
                                onErrorStatus?.invoke("تعذر استمرار التعرف الصوتي على هذا الجهاز؛ يمكنك استخدام التقييم اليدوي أو التسجيل المحلي.")
                            } else {
                                mainHandler.postDelayed({
                                    if (shouldContinue) {
                                        createAndStartRecognizer(preferOffline, allowFallbackToStandard)
                                    }
                                }, 250L)
                            }
                        }
                    }
                }

                override fun onResults(results: Bundle?) {
                    consecutiveHardErrors = 0
                    val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val best = matches?.firstOrNull().orEmpty().trim()
                    if (best.isNotEmpty()) {
                        if (finalizedChunks.isNotEmpty()) finalizedChunks.append(' ')
                        finalizedChunks.append(best)
                    }
                    onTranscriptUpdated?.invoke(finalizedChunks.toString(), "")
                    if (shouldContinue) {
                        createAndStartRecognizer(preferOffline, allowFallbackToStandard)
                    }
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val interim = matches?.firstOrNull().orEmpty().trim()
                    onTranscriptUpdated?.invoke(finalizedChunks.toString(), interim)
                }

                override fun onEvent(eventType: Int, params: Bundle?) {}
            })

            recognizer.startListening(intent)
        } catch (e: Exception) {
            Log.e("SpeechRecHelper", "Failed to start recognizer", e)
            shouldContinue = false
            onErrorStatus?.invoke("تعذر تشغيل التعرف التلقائي على الصوت.")
        }
    }

    private fun buildRecognitionIntent(preferOffline: Boolean): Intent =
        Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ar-SA")
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "ar-SA")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            if (preferOffline) putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
        }

    override fun stopListening(): String {
        shouldContinue = false
        mainHandler.removeCallbacksAndMessages(null)
        try {
            speechRecognizer?.stopListening()
            speechRecognizer?.destroy()
        } catch (e: Exception) {
            Log.w("SpeechRecHelper", "Stop warning: ${e.message}")
        } finally {
            speechRecognizer = null
        }
        return finalizedChunks.toString().trim()
    }
}
