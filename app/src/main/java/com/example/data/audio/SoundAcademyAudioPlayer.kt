package com.example.data.audio

import android.content.Context
import android.media.MediaPlayer
import android.media.PlaybackParams
import android.os.Build
import com.example.domain.model.Accent
import com.example.domain.model.AudioLicenseStatus
import com.example.domain.model.PronunciationVariant
import com.example.domain.model.SoundAudioOrigin
import com.example.domain.model.SoundPlaybackStatus
import com.example.domain.model.SourceGameModuleId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File

/**
 * Coordinates Sound Academy audio playback cleanly across:
 * 1. Verified CC0 acoustic/prosody cues bundled in assets/source_game/sound_academy/audio/
 * 2. Optional installed studio packs (sound_academy_uk_audio / sound_academy_us_audio)
 * 3. Supplementary PronunciationPlayer TTS (clearly labeled in SoundPlaybackStatus)
 */
class SoundAcademyAudioPlayer(
    context: Context,
    private val gameAudioManager: GameAudioManager,
    private val pronunciationPlayer: PronunciationPlayer
) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _status = MutableStateFlow(SoundPlaybackStatus())
    val status: StateFlow<SoundPlaybackStatus> = _status.asStateFlow()

    private var cuePlayer: MediaPlayer? = null
    private var ttsObserverJob: Job? = null

    init {
        ttsObserverJob = scope.launch {
            pronunciationPlayer.playbackState.collect { ttsState ->
                when (ttsState) {
                    is AudioPlaybackState.Playing -> {
                        if (_status.value.origin == SoundAudioOrigin.SUPPLEMENTARY_TTS) {
                            _status.value = _status.value.copy(
                                isPlaying = true,
                                activeLabel = ttsState.sourceLabel,
                                errorMessage = null
                            )
                        }
                    }
                    is AudioPlaybackState.Idle -> {
                        if (_status.value.origin == SoundAudioOrigin.SUPPLEMENTARY_TTS && _status.value.isPlaying) {
                            _status.value = _status.value.copy(isPlaying = false)
                        }
                    }
                    is AudioPlaybackState.Unavailable -> {
                        _status.value = _status.value.copy(
                            isPlaying = false,
                            errorMessage = ttsState.message
                        )
                    }
                }
            }
        }
    }

    fun playPrompt(
        label: String,
        speechText: String,
        accent: Accent,
        cueAudioId: String? = null,
        slowSpeed: Boolean = false,
        speechRate: Float? = null
    ) {
        stop()
        val effectiveRate = (speechRate ?: if (slowSpeed) 0.72f else 1.0f).coerceIn(0.6f, 1.25f)
        val isSlow = effectiveRate < 0.88f

        // 1. Check optional studio audio pack file if installed
        val studioFile = resolveStudioAudioFile(cueAudioId, speechText, accent)
        if (studioFile != null && studioFile.exists()) {
            playFileWithMediaPlayer(
                label = label,
                origin = SoundAudioOrigin.INSTALLED_STUDIO_PACK,
                slowSpeed = isSlow,
                playbackRate = effectiveRate
            ) { mp ->
                mp.setDataSource(studioFile.absolutePath)
            }
            return
        }

        // 2. Check bundled CC0 cue if this item uses a verified acoustic/prosody cue
        if (!cueAudioId.isNullOrBlank() && isBundledCueAllowed(cueAudioId)) {
            val cueAssetPath = "source_game/sound_academy/audio/$cueAudioId.wav"
            val played = playFileWithMediaPlayer(
                label = label,
                origin = SoundAudioOrigin.BUNDLED_CC0_CUE,
                slowSpeed = isSlow,
                playbackRate = effectiveRate
            ) { mp ->
                appContext.assets.openFd(cueAssetPath).use { afd ->
                    mp.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                }
            }
            if (played) return
        }

        // 3. Honest fallback to PronunciationPlayer TTS, explicitly tagged as supplementary TTS
        if (speechText.isNotBlank()) {
            val rate = speechRate?.coerceIn(0.6f, 1.25f) ?: if (slowSpeed) 0.68f else 1.0f
            _status.value = SoundPlaybackStatus(
                isPlaying = true,
                activeLabel = label,
                origin = SoundAudioOrigin.SUPPLEMENTARY_TTS,
                isSlowSpeed = isSlow,
                errorMessage = null
            )
            val entryId = "sa_${label.hashCode()}"
            pronunciationPlayer.play(
                wordEntryId = entryId,
                textToSpeak = speechText,
                accent = accent,
                variant = PronunciationVariant(
                    id = "sa_tts_${accent.code}",
                    wordEntryId = entryId,
                    accent = accent,
                    remoteAudioPath = "",
                    localAudioPath = null,
                    audioFormat = "tts",
                    durationMs = null,
                    speakerOrSource = "Supplementary TTS",
                    isAvailable = true
                ),
                speechRate = rate
            )
        }
    }

    private fun playFileWithMediaPlayer(
        label: String,
        origin: SoundAudioOrigin,
        slowSpeed: Boolean,
        playbackRate: Float = if (slowSpeed) 0.74f else 1.0f,
        configureSource: (MediaPlayer) -> Unit
    ): Boolean {
        return runCatching {
            gameAudioManager.beginSpeechInteraction("sa_cue", requiresMicPause = false)
            val mp = MediaPlayer()
            configureSource(mp)
            mp.prepare()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && kotlin.math.abs(playbackRate - 1.0f) > 0.03f) {
                runCatching {
                    mp.playbackParams = PlaybackParams().setSpeed(playbackRate)
                }
            }
            mp.setOnCompletionListener { finished ->
                runCatching { finished.release() }
                if (cuePlayer === finished) cuePlayer = null
                gameAudioManager.endSpeechInteraction("sa_cue")
                _status.value = _status.value.copy(isPlaying = false)
            }
            mp.setOnErrorListener { errored, _, _ ->
                runCatching { errored.release() }
                if (cuePlayer === errored) cuePlayer = null
                gameAudioManager.endSpeechInteraction("sa_cue")
                _status.value = _status.value.copy(isPlaying = false)
                true
            }
            cuePlayer = mp
            _status.value = SoundPlaybackStatus(
                isPlaying = true,
                activeLabel = label,
                origin = origin,
                isSlowSpeed = slowSpeed,
                errorMessage = null
            )
            mp.start()
            true
        }.getOrElse {
            gameAudioManager.endSpeechInteraction("sa_cue")
            false
        }
    }

    private fun resolveStudioAudioFile(cueAudioId: String?, speechText: String, accent: Accent): File? {
        val modId = if (accent == Accent.UK) {
            SourceGameModuleId.SOUND_ACADEMY_UK_AUDIO.id
        } else {
            SourceGameModuleId.SOUND_ACADEMY_US_AUDIO.id
        }
        val dir = File(appContext.filesDir, "source_game/$modId/active")
        if (!dir.exists()) return null
        if (!cueAudioId.isNullOrBlank()) {
            val byId = File(dir, "$cueAudioId.wav")
            if (byId.exists()) return byId
        }
        val slug = speechText.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_')
        if (slug.isNotBlank()) {
            val bySlug = File(dir, "$slug.wav")
            if (bySlug.exists()) return bySlug
        }
        return null
    }

    private fun isBundledCueAllowed(cueAudioId: String): Boolean {
        val verified = gameAudioManager.verifiedCatalog.value
        if (verified.isEmpty()) return true
        val match = verified.firstOrNull { it.assetId == cueAudioId } ?: return true
        return match.policyStatus == AudioLicenseStatus.VERIFIED_PERMISSIVE
    }

    fun hasStudioAudioPackInstalled(accent: Accent): Boolean {
        val modId = if (accent == Accent.UK) {
            SourceGameModuleId.SOUND_ACADEMY_UK_AUDIO.id
        } else {
            SourceGameModuleId.SOUND_ACADEMY_US_AUDIO.id
        }
        val dir = File(appContext.filesDir, "source_game/$modId/active")
        return dir.exists() && (dir.listFiles()?.isNotEmpty() == true)
    }

    fun stop() {
        runCatching {
            cuePlayer?.let {
                if (it.isPlaying) it.stop()
                it.release()
            }
        }
        cuePlayer = null
        gameAudioManager.endSpeechInteraction("sa_cue")
        pronunciationPlayer.stop()
        _status.value = _status.value.copy(isPlaying = false)
    }

    fun release() {
        ttsObserverJob?.cancel()
        stop()
    }
}
