package com.example.data.audio

import android.content.Context
import android.media.MediaPlayer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.example.domain.model.Accent
import com.example.domain.model.PronunciationVariant
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.util.Locale

sealed interface AudioPlaybackState {
    data object Idle : AudioPlaybackState
    data class Playing(
        val wordEntryId: String,
        val accent: Accent,
        val sourceLabel: String
    ) : AudioPlaybackState
    data class Unavailable(val message: String) : AudioPlaybackState
}

data class TtsEngineMetadata(
    val packageName: String = "",
    val label: String = "Android Open TextToSpeech",
    val isKnownOpenSource: Boolean = false,
    val availableEngines: List<Pair<String, String>> = emptyList()
)

class PronunciationPlayer(
    context: Context,
    private val gameAudioManager: GameAudioManager? = null
) {
    private val appContext = context.applicationContext
    private val _playbackState = MutableStateFlow<AudioPlaybackState>(AudioPlaybackState.Idle)
    val playbackState: StateFlow<AudioPlaybackState> = _playbackState.asStateFlow()

    private val _engineMetadata = MutableStateFlow(TtsEngineMetadata())
    val engineMetadata: StateFlow<TtsEngineMetadata> = _engineMetadata.asStateFlow()

    private var tts: TextToSpeech? = null
    private var isTtsReady = false
    private var mediaPlayer: MediaPlayer? = null

    private val knownOpenSourcePackages = mapOf(
        "com.reecedunn.espeak" to "eSpeak NG (GPLv3 Open-Source)",
        "com.github.olga_yakovleva.rhvoice.android" to "RHVoice (LGPL Open-Source)",
        "com.k2fsa.sherpa.onnx.tts" to "Sherpa-ONNX Piper TTS (Apache 2.0)",
        "edu.cmu.cs.speech.tts.flite" to "CMU Flite (BSD Open-Source)",
        "org.nobody.multitts" to "MultiTTS"
    )

    init {
        initTts(preferredEnginePackage = null)
    }

    private fun initTts(preferredEnginePackage: String?) {
        try {
            tts?.shutdown()
            isTtsReady = false
            val listener = TextToSpeech.OnInitListener { status ->
                isTtsReady = (status == TextToSpeech.SUCCESS)
                if (isTtsReady) {
                    refreshEngineMetadata()
                }
            }
            tts = if (preferredEnginePackage.isNullOrBlank()) {
                TextToSpeech(appContext, listener)
            } else {
                TextToSpeech(appContext, listener, preferredEnginePackage)
            }.apply {
                setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {}
                    override fun onDone(utteranceId: String?) {
                        _playbackState.value = AudioPlaybackState.Idle
                        gameAudioManager?.endSpeechInteraction("tts")
                    }
                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        _playbackState.value = AudioPlaybackState.Idle
                        gameAudioManager?.endSpeechInteraction("tts")
                    }
                })
            }
        } catch (_: Exception) {
            isTtsReady = false
        }
    }

    private fun refreshEngineMetadata() {
        val engine = tts ?: return
        try {
            val defaultPkg = engine.defaultEngine.orEmpty()
            val engines = engine.engines.map { it.name to it.label }
            // Auto-prefer an installed true open-source engine if present and no explicit choice was made
            val openPkg = engines.firstOrNull { (pkg, _) -> pkg in knownOpenSourcePackages }?.first
            val activePkg = defaultPkg.ifBlank { openPkg.orEmpty() }
            val openLabel = knownOpenSourcePackages[activePkg]
            val fallbackLabel = engines.firstOrNull { it.first == activePkg }?.second ?: "Android AOSP TextToSpeech"
            _engineMetadata.value = TtsEngineMetadata(
                packageName = activePkg,
                label = openLabel ?: fallbackLabel,
                isKnownOpenSource = activePkg in knownOpenSourcePackages,
                availableEngines = engines
            )
        } catch (_: Exception) {
            // Keep default metadata in Robolectric/headless environments
        }
    }

    fun switchTtsEngine(enginePackage: String) {
        stop()
        initTts(preferredEnginePackage = enginePackage)
    }

    fun play(
        wordEntryId: String,
        textToSpeak: String,
        accent: Accent,
        variant: PronunciationVariant?,
        speechRate: Float = 1.0f
    ) {
        stop()

        if (variant != null && !variant.isAvailable) {
            _playbackState.value = AudioPlaybackState.Unavailable(
                "${accent.displayLabel} audio variant is not available for this entry."
            )
            return
        }

        val localPath = variant?.localAudioPath
        if (!localPath.isNullOrBlank() && File(localPath).exists()) {
            try {
                gameAudioManager?.beginSpeechInteraction("tts", requiresMicPause = false)
                val player = MediaPlayer().apply {
                    setDataSource(localPath)
                    prepare()
                    setOnCompletionListener {
                        _playbackState.value = AudioPlaybackState.Idle
                        gameAudioManager?.endSpeechInteraction("tts")
                        it.release()
                        mediaPlayer = null
                    }
                    start()
                }
                mediaPlayer = player
                _playbackState.value = AudioPlaybackState.Playing(
                    wordEntryId = wordEntryId,
                    accent = accent,
                    sourceLabel = "${accent.displayLabel} Studio Audio"
                )
                return
            } catch (_: Exception) {
                gameAudioManager?.endSpeechInteraction("tts")
                mediaPlayer?.release()
                mediaPlayer = null
            }
        }

        val engine = tts
        if (!isTtsReady || engine == null) {
            _playbackState.value = AudioPlaybackState.Unavailable(
                "${accent.displayLabel} voice engine is unavailable on this device."
            )
            return
        }

        val locale = if (accent == Accent.UK) Locale.UK else Locale.US
        val availability = engine.setLanguage(locale)
        if (availability == TextToSpeech.LANG_MISSING_DATA || availability == TextToSpeech.LANG_NOT_SUPPORTED) {
            _playbackState.value = AudioPlaybackState.Unavailable(
                "${accent.displayLabel} English voice pack is not installed on this device."
            )
            return
        }

        engine.setSpeechRate(speechRate.coerceIn(0.6f, 1.4f))
        val engineName = _engineMetadata.value.label
        gameAudioManager?.beginSpeechInteraction("tts", requiresMicPause = false)
        _playbackState.value = AudioPlaybackState.Playing(
            wordEntryId = wordEntryId,
            accent = accent,
            sourceLabel = "${accent.displayLabel} • $engineName"
        )
        engine.speak(textToSpeak, TextToSpeech.QUEUE_FLUSH, null, "${wordEntryId}_${accent.code}")
    }

    fun stop() {
        mediaPlayer?.let {
            if (it.isPlaying) it.stop()
            it.release()
        }
        mediaPlayer = null
        tts?.stop()
        gameAudioManager?.endSpeechInteraction("tts")
        _playbackState.value = AudioPlaybackState.Idle
    }

    fun release() {
        stop()
        tts?.shutdown()
        tts = null
    }
}
