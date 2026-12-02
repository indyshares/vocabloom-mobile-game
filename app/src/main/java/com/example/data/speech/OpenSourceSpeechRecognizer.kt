package com.example.data.speech

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import com.example.data.audio.GameAudioManager
import com.example.domain.model.Accent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import org.vosk.Model
import org.vosk.Recognizer
import org.vosk.android.RecognitionListener
import org.vosk.android.SpeechService
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.concurrent.TimeUnit
import java.util.zip.ZipInputStream

sealed interface SpeechCaptureState {
    data object Idle : SpeechCaptureState
    data class DownloadingModel(val progressPercent: Int) : SpeechCaptureState
    data class Listening(
        val engineLabel: String,
        val partialText: String = "",
        val rmsLevel: Float = 0f
    ) : SpeechCaptureState
    data class Captured(
        val hypotheses: List<String>,
        val engineLabel: String
    ) : SpeechCaptureState
    data class Error(
        val messageKey: String,
        val detail: String = "",
        val canDownloadVosk: Boolean = false
    ) : SpeechCaptureState
}

/**
 * Dual-layer Open-Source Android Speech-to-Text engine:
 * 1. Primary: Vosk Offline STT (com.alphacephei:vosk-android, Apache 2.0) when local model is installed.
 * 2. Fallback: Android AOSP SpeechRecognizer (on-device / system recognition service).
 */
class OpenSourceSpeechRecognizer(
    context: Context,
    private val gameAudioManager: GameAudioManager? = null
) {
    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())

    private val _captureState = MutableStateFlow<SpeechCaptureState>(SpeechCaptureState.Idle)
    val captureState: StateFlow<SpeechCaptureState> = _captureState.asStateFlow()

    private val _voskModelInstalled = MutableStateFlow(checkVoskModelOnDisk())
    val voskModelInstalled: StateFlow<Boolean> = _voskModelInstalled.asStateFlow()

    private var voskModel: Model? = null
    private var voskService: SpeechService? = null
    private var androidRecognizer: SpeechRecognizer? = null

    private val modelDir: File
        get() = File(appContext.filesDir, "vosk-model-en")

    private fun checkVoskModelOnDisk(): Boolean {
        val dir = modelDir
        return dir.exists() && File(dir, "conf/mfcc.conf").exists()
    }

    fun isSystemSpeechRecognizerAvailable(): Boolean {
        return try {
            SpeechRecognizer.isRecognitionAvailable(appContext)
        } catch (_: Exception) {
            false
        }
    }

    suspend fun downloadVoskOfflineModel(): Result<Unit> = withContext(Dispatchers.IO) {
        if (checkVoskModelOnDisk()) {
            _voskModelInstalled.value = true
            return@withContext Result.success(Unit)
        }

        val zipFile = File(appContext.cacheDir, "vosk-model-small-en-us-0.15.zip")
        val tempExtractDir = File(appContext.filesDir, "vosk-model-en-staging")
        try {
            _captureState.value = SpeechCaptureState.DownloadingModel(0)
            val client = OkHttpClient.Builder()
                .connectTimeout(20, TimeUnit.SECONDS)
                .readTimeout(90, TimeUnit.SECONDS)
                .build()
            val req = Request.Builder()
                .url(VOSK_EN_MODEL_URL)
                .get()
                .build()

            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    throw IllegalStateException("HTTP ${resp.code}")
                }
                val body = resp.body ?: throw IllegalStateException("Empty response")
                val total = body.contentLength()
                var downloaded = 0L
                body.byteStream().use { input ->
                    FileOutputStream(zipFile).use { out ->
                        val buf = ByteArray(8192)
                        var n = input.read(buf)
                        while (n != -1) {
                            out.write(buf, 0, n)
                            downloaded += n
                            if (total > 0) {
                                val pct = ((downloaded * 85) / total).toInt().coerceIn(0, 85)
                                _captureState.value = SpeechCaptureState.DownloadingModel(pct)
                            }
                            n = input.read(buf)
                        }
                    }
                }
            }

            if (tempExtractDir.exists()) tempExtractDir.deleteRecursively()
            tempExtractDir.mkdirs()

            val canonicalDest = tempExtractDir.canonicalPath + File.separator
            ZipInputStream(zipFile.inputStream().buffered()).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    val outFile = File(tempExtractDir, entry.name)
                    if (!outFile.canonicalPath.startsWith(canonicalDest)) {
                        throw SecurityException("Blocked unsafe zip entry: ${entry.name}")
                    }
                    if (entry.isDirectory) {
                        outFile.mkdirs()
                    } else {
                        outFile.parentFile?.mkdirs()
                        FileOutputStream(outFile).use { fos ->
                            zis.copyTo(fos)
                        }
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }

            _captureState.value = SpeechCaptureState.DownloadingModel(95)

            // Handle single nested top-level folder inside zip (vosk-model-small-en-us-0.15/...)
            val extractedRoot = tempExtractDir.listFiles()?.firstOrNull {
                it.isDirectory && File(it, "conf/mfcc.conf").exists()
            } ?: tempExtractDir

            if (modelDir.exists()) modelDir.deleteRecursively()
            if (!extractedRoot.renameTo(modelDir)) {
                extractedRoot.copyRecursively(modelDir, overwrite = true)
            }
            tempExtractDir.deleteRecursively()

            val ready = checkVoskModelOnDisk()
            _voskModelInstalled.value = ready
            _captureState.value = SpeechCaptureState.Idle
            if (ready) {
                Result.success(Unit)
            } else {
                Result.failure(IllegalStateException("Extracted Vosk model missing conf/mfcc.conf"))
            }
        } catch (e: Exception) {
            tempExtractDir.deleteRecursively()
            _captureState.value = SpeechCaptureState.Error(
                messageKey = "pron_stt_download_failed",
                detail = e.message.orEmpty(),
                canDownloadVosk = true
            )
            Result.failure(e)
        } finally {
            if (zipFile.exists()) zipFile.delete()
        }
    }

    suspend fun startListening(accent: Accent) {
        stopListening()
        gameAudioManager?.beginSpeechInteraction("stt", requiresMicPause = true)
        if (checkVoskModelOnDisk()) {
            startVoskListening()
        } else if (isSystemSpeechRecognizerAvailable()) {
            startAndroidSpeechRecognizer(accent)
        } else {
            gameAudioManager?.endSpeechInteraction("stt")
            _captureState.value = SpeechCaptureState.Error(
                messageKey = "pron_stt_no_engine",
                canDownloadVosk = true
            )
        }
    }

    private suspend fun startVoskListening() {
        try {
            _captureState.value = SpeechCaptureState.Listening(
                engineLabel = VOSK_ENGINE_LABEL,
                partialText = "",
                rmsLevel = 0.1f
            )
            val model = withContext(Dispatchers.IO) {
                voskModel ?: Model(modelDir.absolutePath).also { voskModel = it }
            }
            val recognizer = Recognizer(model, 16000.0f)
            val service = SpeechService(recognizer, 16000.0f)
            voskService = service
            service.startListening(object : RecognitionListener {
                override fun onPartialResult(hypothesis: String?) {
                    val partial = extractJsonField(hypothesis, "partial")
                    if (partial.isNotBlank()) {
                        _captureState.value = SpeechCaptureState.Listening(
                            engineLabel = VOSK_ENGINE_LABEL,
                            partialText = partial,
                            rmsLevel = 0.65f
                        )
                    }
                }

                override fun onResult(hypothesis: String?) {
                    val text = extractJsonField(hypothesis, "text")
                    if (text.isNotBlank()) {
                        service.stop()
                        gameAudioManager?.endSpeechInteraction("stt")
                        _captureState.value = SpeechCaptureState.Captured(
                            hypotheses = listOf(text),
                            engineLabel = VOSK_ENGINE_LABEL
                        )
                    }
                }

                override fun onFinalResult(hypothesis: String?) {
                    val text = extractJsonField(hypothesis, "text")
                    service.stop()
                    gameAudioManager?.endSpeechInteraction("stt")
                    if (text.isNotBlank()) {
                        _captureState.value = SpeechCaptureState.Captured(
                            hypotheses = listOf(text),
                            engineLabel = VOSK_ENGINE_LABEL
                        )
                    } else if (_captureState.value is SpeechCaptureState.Listening) {
                        _captureState.value = SpeechCaptureState.Error(
                            messageKey = "pron_stt_no_speech",
                            canDownloadVosk = false
                        )
                    }
                }

                override fun onError(exception: Exception?) {
                    gameAudioManager?.endSpeechInteraction("stt")
                    _captureState.value = SpeechCaptureState.Error(
                        messageKey = "pron_stt_error",
                        detail = exception?.message.orEmpty()
                    )
                }

                override fun onTimeout() {
                    service.stop()
                    gameAudioManager?.endSpeechInteraction("stt")
                    if (_captureState.value is SpeechCaptureState.Listening) {
                        _captureState.value = SpeechCaptureState.Error(messageKey = "pron_stt_no_speech")
                    }
                }
            })
        } catch (e: Exception) {
            _captureState.value = SpeechCaptureState.Error(
                messageKey = "pron_stt_error",
                detail = e.message.orEmpty(),
                canDownloadVosk = !checkVoskModelOnDisk()
            )
        }
    }

    private fun startAndroidSpeechRecognizer(accent: Accent) {
        mainHandler.post {
            try {
                androidRecognizer?.destroy()
                val sr = SpeechRecognizer.createSpeechRecognizer(appContext)
                androidRecognizer = sr
                sr.setRecognitionListener(object : android.speech.RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) {
                        _captureState.value = SpeechCaptureState.Listening(
                            engineLabel = ANDROID_STT_LABEL,
                            partialText = "",
                            rmsLevel = 0.15f
                        )
                    }

                    override fun onBeginningOfSpeech() {}

                    override fun onRmsChanged(rmsdB: Float) {
                        val current = _captureState.value
                        if (current is SpeechCaptureState.Listening) {
                            val normalized = ((rmsdB + 2f) / 12f).coerceIn(0.05f, 1f)
                            _captureState.value = current.copy(rmsLevel = normalized)
                        }
                    }

                    override fun onBufferReceived(buffer: ByteArray?) {}
                    override fun onEndOfSpeech() {}

                    override fun onError(error: Int) {
                        gameAudioManager?.endSpeechInteraction("stt")
                        val key = when (error) {
                            SpeechRecognizer.ERROR_NO_MATCH,
                            SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "pron_stt_no_speech"
                            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "pron_stt_permission_denied"
                            else -> "pron_stt_error"
                        }
                        _captureState.value = SpeechCaptureState.Error(
                            messageKey = key,
                            canDownloadVosk = !checkVoskModelOnDisk()
                        )
                    }

                    override fun onResults(results: Bundle?) {
                        gameAudioManager?.endSpeechInteraction("stt")
                        val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
                        if (matches.isEmpty()) {
                            _captureState.value = SpeechCaptureState.Error(messageKey = "pron_stt_no_speech")
                        } else {
                            _captureState.value = SpeechCaptureState.Captured(
                                hypotheses = matches,
                                engineLabel = ANDROID_STT_LABEL
                            )
                        }
                    }

                    override fun onPartialResults(partialResults: Bundle?) {
                        val partial = partialResults
                            ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            ?.firstOrNull()
                            .orEmpty()
                        val current = _captureState.value
                        if (partial.isNotBlank() && current is SpeechCaptureState.Listening) {
                            _captureState.value = current.copy(partialText = partial)
                        }
                    }

                    override fun onEvent(eventType: Int, params: Bundle?) {}
                })

                val langTag = if (accent == Accent.UK) Locale.UK.toLanguageTag() else Locale.US.toLanguageTag()
                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, langTag)
                    putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                    putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
                    putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
                }
                sr.startListening(intent)
            } catch (e: Exception) {
                _captureState.value = SpeechCaptureState.Error(
                    messageKey = "pron_stt_error",
                    detail = e.message.orEmpty(),
                    canDownloadVosk = !checkVoskModelOnDisk()
                )
            }
        }
    }

    fun stopListening() {
        try {
            voskService?.stop()
            voskService?.shutdown()
        } catch (_: Exception) {
        }
        voskService = null

        mainHandler.post {
            try {
                androidRecognizer?.stopListening()
                androidRecognizer?.destroy()
            } catch (_: Exception) {
            }
            androidRecognizer = null
        }

        gameAudioManager?.endSpeechInteraction("stt")
        if (_captureState.value is SpeechCaptureState.Listening) {
            _captureState.value = SpeechCaptureState.Idle
        }
    }

    fun resetState() {
        stopListening()
        _captureState.value = SpeechCaptureState.Idle
    }

    fun release() {
        stopListening()
        try {
            voskModel?.close()
        } catch (_: Exception) {
        }
        voskModel = null
    }

    private fun extractJsonField(raw: String?, field: String): String {
        if (raw.isNullOrBlank()) return ""
        return try {
            JSONObject(raw).optString(field, "").trim()
        } catch (_: Exception) {
            ""
        }
    }

    companion object {
        const val VOSK_EN_MODEL_URL =
            "https://alphacephei.com/vosk/models/vosk-model-small-en-us-0.15.zip"
        const val VOSK_ENGINE_LABEL = "Vosk Offline STT (Apache 2.0)"
        const val ANDROID_STT_LABEL = "Android SpeechRecognizer"
    }
}
