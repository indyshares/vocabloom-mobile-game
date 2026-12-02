package com.example.data.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.SoundPool
import android.os.Build
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import com.example.data.local.SettingsDataStore
import com.example.domain.model.AmbientSoundId
import com.example.domain.model.AppSettings
import com.example.domain.model.AudioAssetMetadata
import com.example.domain.model.AudioChannel
import com.example.domain.model.AudioLicenseStatus
import com.example.domain.model.BgmTrackId
import com.example.domain.model.GameplaySfxEvent
import com.example.domain.model.MascotAudioEvent
import com.example.domain.model.UiSfxEvent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File
import java.util.concurrent.ConcurrentHashMap

data class AudioPlaybackDiagnostics(
    val activeBgmTrack: BgmTrackId? = null,
    val activeAmbient: AmbientSoundId = AmbientSoundId.NONE,
    val lastSfxAssetId: String? = null,
    val isDucked: Boolean = false,
    val isBackgroundPaused: Boolean = false,
    val hasAudioFocus: Boolean = false
)

/**
 * Centralized VOCABLOOM Audio Manager.
 * Coordinates BGM, UI SFX, Gameplay SFX, Mascot Audio, Cosmetic Previews, Ambient loops,
 * AudioFocus, TTS/STT ducking, overlap cooldowns, and verified CC0/CC-BY license checks.
 */
class GameAudioManager(
    context: Context,
    private val settingsStore: SettingsDataStore
) : DefaultLifecycleObserver {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager

    private val _diagnostics = MutableStateFlow(AudioPlaybackDiagnostics())
    val diagnostics: StateFlow<AudioPlaybackDiagnostics> = _diagnostics.asStateFlow()

    private val _verifiedCatalog = MutableStateFlow<List<AudioAssetMetadata>>(emptyList())
    val verifiedCatalog: StateFlow<List<AudioAssetMetadata>> = _verifiedCatalog.asStateFlow()

    @Volatile
    private var currentSettings: AppSettings = AppSettings()

    private var soundPool: SoundPool? = null
    private val loadedSoundIds = ConcurrentHashMap<String, Int>()
    private val lastEventTimesMs = ConcurrentHashMap<String, Long>()
    private var lastMascotChirpMs: Long = 0L

    private var bgmPlayer: MediaPlayer? = null
    private var currentBgmTrack: BgmTrackId? = null
    private var ambientPlayer: MediaPlayer? = null
    private var currentAmbient: AmbientSoundId = AmbientSoundId.NONE

    private val activeSpeechTokens = ConcurrentHashMap.newKeySet<String>()
    private var isMicrophoneActive: Boolean = false
    private var isBackgroundPaused: Boolean = false

    private var focusRequest: AudioFocusRequest? = null
    private val focusListener = AudioManager.OnAudioFocusChangeListener { change ->
        when (change) {
            AudioManager.AUDIOFOCUS_LOSS,
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                _diagnostics.value = _diagnostics.value.copy(hasAudioFocus = false)
                pauseLoopsInternal()
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                applyLoopVolumes()
            }
            AudioManager.AUDIOFOCUS_GAIN -> {
                _diagnostics.value = _diagnostics.value.copy(hasAudioFocus = true)
                if (!isBackgroundPaused && !isMicrophoneActive) {
                    resumeLoopsInternal()
                    applyLoopVolumes()
                }
            }
        }
    }

    init {
        initSoundPool()
        loadCatalogAndPreload()
        scope.launch {
            settingsStore.settingsFlow.collect { updated ->
                val ambientChanged = updated.activeAmbientSound != currentSettings.activeAmbientSound ||
                    updated.ambientAudioEnabled != currentSettings.ambientAudioEnabled
                currentSettings = updated
                applyLoopVolumes()
                if (ambientChanged) {
                    syncAmbientTrack()
                }
            }
        }
    }

    private fun initSoundPool() {
        runCatching {
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            soundPool = SoundPool.Builder()
                .setMaxStreams(6)
                .setAudioAttributes(attrs)
                .build()
        }
    }

    private fun loadCatalogAndPreload() {
        scope.launch(Dispatchers.IO) {
            val catalog = AudioLicensePolicyValidator.loadBundledAudioManifest(appContext)
                .filter { AudioLicensePolicyValidator.isAllowedForPlaybackAndDistribution(it) }
            _verifiedCatalog.value = catalog
            val pool = soundPool ?: return@launch
            catalog.filter {
                it.policyStatus == AudioLicenseStatus.VERIFIED_PERMISSIVE &&
                    it.channel != AudioChannel.BGM &&
                    it.channel != AudioChannel.AMBIENT
            }.forEach { entry ->
                preloadAssetIntoPool(pool, entry)
            }
        }
    }

    private fun preloadAssetIntoPool(pool: SoundPool, entry: AudioAssetMetadata) {
        if (loadedSoundIds.containsKey(entry.assetId)) return
        runCatching {
            val overrideFile = resolveInstalledAudioFile(entry.assetId, entry.filePath)
            val id = if (overrideFile != null && overrideFile.exists()) {
                pool.load(overrideFile.absolutePath, 1)
            } else {
                appContext.assets.openFd("source_game/${entry.filePath}").use { afd ->
                    pool.load(afd, 1)
                }
            }
            if (id > 0) loadedSoundIds[entry.assetId] = id
        }
    }

    private fun resolveInstalledAudioFile(assetId: String, relativePath: String): File? {
        val activePack = currentSettings.activeSoundPackId
        val sourceDir = File(appContext.filesDir, "source_game")
        val packSpecific = File(sourceDir, "source_game_audio/active/packs/$activePack/$assetId.wav")
        if (packSpecific.exists()) return packSpecific
        val directOverride = File(sourceDir, "source_game_audio/active/$relativePath")
        return directOverride.takeIf { it.exists() }
    }

    fun effectiveChannelVolume(channel: AudioChannel): Float {
        val s = currentSettings
        if (s.muteAllAudio) return 0f
        val enabled = when (channel) {
            AudioChannel.BGM -> s.bgmEnabled
            AudioChannel.UI_SFX, AudioChannel.SOUND_PACK -> s.uiSfxEnabled
            AudioChannel.GAMEPLAY_SFX -> s.gameplaySfxEnabled
            AudioChannel.MASCOT_AUDIO -> s.mascotAudioEnabled
            AudioChannel.COSMETIC_PREVIEW -> s.uiSfxEnabled || s.gameplaySfxEnabled
            AudioChannel.AMBIENT -> s.ambientAudioEnabled && s.activeAmbientSound != AmbientSoundId.NONE
        }
        if (!enabled) return 0f

        val chVol = when (channel) {
            AudioChannel.BGM -> s.bgmVolume
            AudioChannel.UI_SFX, AudioChannel.SOUND_PACK -> s.uiSfxVolume
            AudioChannel.GAMEPLAY_SFX -> s.gameplaySfxVolume
            AudioChannel.MASCOT_AUDIO -> s.mascotAudioVolume
            AudioChannel.COSMETIC_PREVIEW -> maxOf(s.uiSfxVolume, s.gameplaySfxVolume)
            AudioChannel.AMBIENT -> s.ambientVolume
        }
        val duckMultiplier = if (activeSpeechTokens.isNotEmpty() &&
            (channel == AudioChannel.BGM || channel == AudioChannel.AMBIENT)
        ) {
            0.18f
        } else {
            1.0f
        }
        return (s.masterVolume * chVol * duckMultiplier).coerceIn(0f, 1f)
    }

    fun playUiSfx(event: UiSfxEvent, nowMs: Long = System.currentTimeMillis()) {
        playPooled(
            eventKey = "ui_${event.name}",
            assetId = event.assetId,
            channel = AudioChannel.UI_SFX,
            cooldownMs = 70L,
            nowMs = nowMs
        )
    }

    fun playGameplaySfx(event: GameplaySfxEvent, nowMs: Long = System.currentTimeMillis()) {
        playPooled(
            eventKey = "gp_${event.name}",
            assetId = event.assetId,
            channel = AudioChannel.GAMEPLAY_SFX,
            cooldownMs = 90L,
            nowMs = nowMs
        )
    }

    fun playMascotAudio(event: MascotAudioEvent, nowMs: Long = System.currentTimeMillis()) {
        if (nowMs - lastMascotChirpMs < 1600L) return
        val played = playPooled(
            eventKey = "mascot_${event.name}",
            assetId = event.assetId,
            channel = AudioChannel.MASCOT_AUDIO,
            cooldownMs = 1500L,
            nowMs = nowMs
        )
        if (played) lastMascotChirpMs = nowMs
    }

    fun previewCosmeticSound(assetId: String) {
        val target = assetId.ifBlank { UiSfxEvent.EQUIP_ITEM.assetId }
        val resolved = if (loadedSoundIds.containsKey(target)) target else UiSfxEvent.EQUIP_ITEM.assetId
        playPooled(
            eventKey = "preview_$resolved",
            assetId = resolved,
            channel = AudioChannel.COSMETIC_PREVIEW,
            cooldownMs = 120L,
            nowMs = System.currentTimeMillis()
        )
    }

    fun previewChannel(channel: AudioChannel) {
        when (channel) {
            AudioChannel.BGM -> playUiSfx(UiSfxEvent.SUCCESS_NOTICE)
            AudioChannel.UI_SFX, AudioChannel.SOUND_PACK -> playUiSfx(UiSfxEvent.BUTTON_TAP)
            AudioChannel.GAMEPLAY_SFX -> playGameplaySfx(GameplaySfxEvent.QUIZ_CORRECT)
            AudioChannel.MASCOT_AUDIO -> {
                lastMascotChirpMs = 0L
                playMascotAudio(MascotAudioEvent.HAPPY)
            }
            AudioChannel.AMBIENT -> playUiSfx(UiSfxEvent.TOGGLE_ON)
            AudioChannel.COSMETIC_PREVIEW -> previewCosmeticSound(UiSfxEvent.PURCHASE_SUCCESS.assetId)
        }
    }

    private fun playPooled(
        eventKey: String,
        assetId: String,
        channel: AudioChannel,
        cooldownMs: Long,
        nowMs: Long
    ): Boolean {
        if (isBackgroundPaused || isMicrophoneActive) return false
        val vol = effectiveChannelVolume(channel)
        if (vol <= 0.005f) return false

        val last = lastEventTimesMs[eventKey] ?: 0L
        if (nowMs - last < cooldownMs) return false

        val meta = _verifiedCatalog.value.firstOrNull { it.assetId == assetId }
        if (meta != null && !AudioLicensePolicyValidator.isAllowedForPlaybackAndDistribution(meta)) {
            return false
        }

        lastEventTimesMs[eventKey] = nowMs
        _diagnostics.value = _diagnostics.value.copy(lastSfxAssetId = assetId)

        val soundId = loadedSoundIds[assetId] ?: return true
        runCatching {
            soundPool?.play(soundId, vol, vol, 1, 0, 1.0f)
        }
        return true
    }

    fun setScreenBgm(track: BgmTrackId) {
        if (currentBgmTrack == track && bgmPlayer != null) {
            applyLoopVolumes()
            return
        }
        currentBgmTrack = track
        _diagnostics.value = _diagnostics.value.copy(activeBgmTrack = track)
        startOrCrossfadeBgm(track)
    }

    private fun startOrCrossfadeBgm(track: BgmTrackId) {
        runCatching { bgmPlayer?.stop(); bgmPlayer?.release() }
        bgmPlayer = null

        val vol = effectiveChannelVolume(AudioChannel.BGM)
        if (vol <= 0.005f || isBackgroundPaused || isMicrophoneActive) return

        val meta = _verifiedCatalog.value.firstOrNull { it.assetId == track.assetId } ?: return
        if (!AudioLicensePolicyValidator.isAllowedForPlaybackAndDistribution(meta)) return
        requestTransientOrGameFocus()

        runCatching {
            val player = MediaPlayer()
            val installed = resolveInstalledAudioFile(meta.assetId, meta.filePath)
            if (installed != null && installed.exists()) {
                player.setDataSource(installed.absolutePath)
            } else {
                appContext.assets.openFd("source_game/${meta.filePath}").use { afd ->
                    player.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                }
            }
            player.isLooping = true
            player.setVolume(vol, vol)
            player.prepare()
            player.start()
            bgmPlayer = player
        }.onFailure {
            runCatching { bgmPlayer?.release() }
            bgmPlayer = null
        }
    }

    private fun syncAmbientTrack() {
        val desired = currentSettings.activeAmbientSound
        if (!currentSettings.ambientAudioEnabled || desired == AmbientSoundId.NONE) {
            runCatching { ambientPlayer?.stop(); ambientPlayer?.release() }
            ambientPlayer = null
            currentAmbient = AmbientSoundId.NONE
            _diagnostics.value = _diagnostics.value.copy(activeAmbient = AmbientSoundId.NONE)
            return
        }
        if (currentAmbient == desired && ambientPlayer != null) {
            applyLoopVolumes()
            return
        }
        currentAmbient = desired
        _diagnostics.value = _diagnostics.value.copy(activeAmbient = desired)
        runCatching { ambientPlayer?.stop(); ambientPlayer?.release() }
        ambientPlayer = null

        val vol = effectiveChannelVolume(AudioChannel.AMBIENT)
        if (vol <= 0.005f || isBackgroundPaused || isMicrophoneActive) return

        val meta = _verifiedCatalog.value.firstOrNull { it.assetId == desired.assetId } ?: return
        runCatching {
            val player = MediaPlayer()
            appContext.assets.openFd("source_game/${meta.filePath}").use { afd ->
                player.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
            }
            player.isLooping = true
            player.setVolume(vol, vol)
            player.prepare()
            player.start()
            ambientPlayer = player
        }.onFailure {
            runCatching { ambientPlayer?.release() }
            ambientPlayer = null
        }
    }

    /**
     * Called by PronunciationPlayer or OpenSourceSpeechRecognizer when TTS or Mic starts.
     * Avoids audio focus conflict cleanly by ducking (TTS) or pausing (Mic).
     */
    fun beginSpeechInteraction(token: String, requiresMicPause: Boolean = false) {
        activeSpeechTokens.add(token)
        if (requiresMicPause) {
            isMicrophoneActive = true
            pauseLoopsInternal()
        }
        _diagnostics.value = _diagnostics.value.copy(isDucked = true)
        applyLoopVolumes()
    }

    fun endSpeechInteraction(token: String) {
        activeSpeechTokens.remove(token)
        if (activeSpeechTokens.isEmpty()) {
            isMicrophoneActive = false
            _diagnostics.value = _diagnostics.value.copy(isDucked = false)
            if (!isBackgroundPaused) {
                resumeLoopsInternal()
                applyLoopVolumes()
            }
        }
    }

    override fun onStop(owner: LifecycleOwner) {
        isBackgroundPaused = true
        _diagnostics.value = _diagnostics.value.copy(isBackgroundPaused = true)
        pauseLoopsInternal()
    }

    override fun onStart(owner: LifecycleOwner) {
        isBackgroundPaused = false
        _diagnostics.value = _diagnostics.value.copy(isBackgroundPaused = false)
        if (!isMicrophoneActive) {
            resumeLoopsInternal()
            applyLoopVolumes()
        }
    }

    private fun pauseLoopsInternal() {
        runCatching { if (bgmPlayer?.isPlaying == true) bgmPlayer?.pause() }
        runCatching { if (ambientPlayer?.isPlaying == true) ambientPlayer?.pause() }
    }

    private fun resumeLoopsInternal() {
        if (effectiveChannelVolume(AudioChannel.BGM) > 0.005f) {
            if (bgmPlayer == null && currentBgmTrack != null) {
                startOrCrossfadeBgm(currentBgmTrack!!)
            } else {
                runCatching { bgmPlayer?.start() }
            }
        }
        if (effectiveChannelVolume(AudioChannel.AMBIENT) > 0.005f) {
            if (ambientPlayer == null && currentAmbient != AmbientSoundId.NONE) {
                syncAmbientTrack()
            } else {
                runCatching { ambientPlayer?.start() }
            }
        }
    }

    private fun applyLoopVolumes() {
        val bgmVol = effectiveChannelVolume(AudioChannel.BGM)
        val ambVol = effectiveChannelVolume(AudioChannel.AMBIENT)
        runCatching {
            if (bgmVol <= 0.005f) {
                if (bgmPlayer?.isPlaying == true) bgmPlayer?.pause()
            } else {
                bgmPlayer?.setVolume(bgmVol, bgmVol)
                if (!isBackgroundPaused && !isMicrophoneActive && bgmPlayer != null && bgmPlayer?.isPlaying == false) {
                    bgmPlayer?.start()
                }
            }
        }
        runCatching {
            if (ambVol <= 0.005f) {
                if (ambientPlayer?.isPlaying == true) ambientPlayer?.pause()
            } else {
                ambientPlayer?.setVolume(ambVol, ambVol)
                if (!isBackgroundPaused && !isMicrophoneActive && ambientPlayer != null && ambientPlayer?.isPlaying == false) {
                    ambientPlayer?.start()
                }
            }
        }
    }

    private fun requestTransientOrGameFocus() {
        val am = audioManager ?: return
        runCatching {
            val res = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setOnAudioFocusChangeListener(focusListener)
                    .build()
                focusRequest = req
                am.requestAudioFocus(req)
            } else {
                @Suppress("DEPRECATION")
                am.requestAudioFocus(focusListener, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN)
            }
            _diagnostics.value = _diagnostics.value.copy(
                hasAudioFocus = res == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
            )
        }
    }

    fun release() {
        runCatching { bgmPlayer?.stop(); bgmPlayer?.release() }
        runCatching { ambientPlayer?.stop(); ambientPlayer?.release() }
        runCatching { soundPool?.release() }
        bgmPlayer = null
        ambientPlayer = null
        soundPool = null
        val am = audioManager
        if (am != null) {
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    focusRequest?.let { am.abandonAudioFocusRequest(it) }
                } else {
                    @Suppress("DEPRECATION")
                    am.abandonAudioFocus(focusListener)
                }
            }
        }
    }
}
