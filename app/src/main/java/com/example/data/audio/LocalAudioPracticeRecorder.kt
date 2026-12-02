package com.example.data.audio

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaPlayer
import android.media.MediaRecorder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder

sealed interface ShadowRecordingState {
    data object Idle : ShadowRecordingState
    data class Recording(val startedAtMs: Long) : ShadowRecordingState
    data class ReadyToCompare(val filePath: String, val durationMs: Long) : ShadowRecordingState
    data class PlayingBack(val filePath: String) : ShadowRecordingState
    data class Error(val message: String) : ShadowRecordingState
}

/**
 * Stage 2 local self-comparison audio recorder for Sound Academy shadowing.
 * Records directly to app cache WAV and plays back cleanly via MediaPlayer.
 * Does NOT fabricate phoneme-level accuracy percentages.
 */
class LocalAudioPracticeRecorder(
    context: Context,
    private val gameAudioManager: GameAudioManager
) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _state = MutableStateFlow<ShadowRecordingState>(ShadowRecordingState.Idle)
    val state: StateFlow<ShadowRecordingState> = _state.asStateFlow()

    private var recordJob: Job? = null
    private var audioRecord: AudioRecord? = null
    private var playbackPlayer: MediaPlayer? = null

    private fun outputWavFile(): File = File(appContext.cacheDir, "sa_shadow_latest.wav")

    @SuppressLint("MissingPermission")
    fun startRecording() {
        stopPlayback()
        if (recordJob?.isActive == true) return

        val sampleRate = 16000
        val channelConfig = AudioFormat.CHANNEL_IN_MONO
        val encoding = AudioFormat.ENCODING_PCM_16BIT
        val minBuf = AudioRecord.getMinBufferSize(sampleRate, channelConfig, encoding).coerceAtLeast(4096)

        val recorder = runCatching {
            AudioRecord(
                MediaRecorder.AudioSource.MIC,
                sampleRate,
                channelConfig,
                encoding,
                minBuf * 2
            )
        }.getOrNull()

        if (recorder == null || recorder.state != AudioRecord.STATE_INITIALIZED) {
            runCatching { recorder?.release() }
            _state.value = ShadowRecordingState.Error("Microphone unavailable on this device.")
            return
        }

        gameAudioManager.beginSpeechInteraction("sa_mic", requiresMicPause = true)
        audioRecord = recorder
        val startedMs = System.currentTimeMillis()
        _state.value = ShadowRecordingState.Recording(startedMs)

        recordJob = scope.launch {
            val pcmOut = ByteArrayOutputStream()
            val buf = ByteArray(minBuf)
            try {
                recorder.startRecording()
                while (isActive && recorder.recordingState == AudioRecord.RECORDSTATE_RECORDING) {
                    val read = recorder.read(buf, 0, buf.size)
                    if (read > 0) {
                        pcmOut.write(buf, 0, read)
                    }
                    if (System.currentTimeMillis() - startedMs > 12_000L) {
                        break
                    }
                }
            } catch (e: SecurityException) {
                _state.value = ShadowRecordingState.Error("Microphone permission is required.")
                return@launch
            } catch (_: Exception) {
                // Handled below
            } finally {
                runCatching { recorder.stop() }
                runCatching { recorder.release() }
                audioRecord = null
                gameAudioManager.endSpeechInteraction("sa_mic")
            }

            val pcmBytes = pcmOut.toByteArray()
            if (pcmBytes.isNotEmpty()) {
                val outFile = outputWavFile()
                writeWavFile(outFile, pcmBytes, sampleRate)
                val durationMs = (System.currentTimeMillis() - startedMs).coerceAtLeast(300L)
                _state.value = ShadowRecordingState.ReadyToCompare(outFile.absolutePath, durationMs)
            } else if (_state.value !is ShadowRecordingState.Error) {
                _state.value = ShadowRecordingState.Idle
            }
        }
    }

    fun stopRecording() {
        runCatching { audioRecord?.stop() }
        recordJob?.cancel()
        recordJob = null
        gameAudioManager.endSpeechInteraction("sa_mic")
    }

    fun playLastRecording(path: String? = null) {
        val targetPath = path ?: (state.value as? ShadowRecordingState.ReadyToCompare)?.filePath
            ?: outputWavFile().takeIf { it.exists() }?.absolutePath
            ?: return
        val file = File(targetPath)
        if (!file.exists()) return

        stopPlayback()
        runCatching {
            gameAudioManager.beginSpeechInteraction("sa_playback", requiresMicPause = false)
            val player = MediaPlayer().apply {
                setDataSource(file.absolutePath)
                prepare()
                setOnCompletionListener { mp ->
                    runCatching { mp.release() }
                    if (playbackPlayer === mp) playbackPlayer = null
                    gameAudioManager.endSpeechInteraction("sa_playback")
                    _state.value = ShadowRecordingState.ReadyToCompare(file.absolutePath, 1000L)
                }
                start()
            }
            playbackPlayer = player
            _state.value = ShadowRecordingState.PlayingBack(file.absolutePath)
        }.onFailure {
            gameAudioManager.endSpeechInteraction("sa_playback")
            _state.value = ShadowRecordingState.Error("Unable to play recorded sample.")
        }
    }

    fun stopPlayback() {
        runCatching {
            playbackPlayer?.let {
                if (it.isPlaying) it.stop()
                it.release()
            }
        }
        playbackPlayer = null
        gameAudioManager.endSpeechInteraction("sa_playback")
        val file = outputWavFile()
        if (_state.value is ShadowRecordingState.PlayingBack && file.exists()) {
            _state.value = ShadowRecordingState.ReadyToCompare(file.absolutePath, 1000L)
        }
    }

    fun reset() {
        stopRecording()
        stopPlayback()
        _state.value = ShadowRecordingState.Idle
    }

    private fun writeWavFile(file: File, pcmData: ByteArray, sampleRate: Int) {
        val channels = 1
        val bitsPerSample = 16
        val byteRate = sampleRate * channels * bitsPerSample / 8
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray())
            putInt(36 + pcmData.size)
            put("WAVE".toByteArray())
            put("fmt ".toByteArray())
            putInt(16)
            putShort(1.toShort())
            putShort(channels.toShort())
            putInt(sampleRate)
            putInt(byteRate)
            putShort((channels * bitsPerSample / 8).toShort())
            putShort(bitsPerSample.toShort())
            put("data".toByteArray())
            putInt(pcmData.size)
        }.array()

        FileOutputStream(file).use { out ->
            out.write(header)
            out.write(pcmData)
        }
    }
}
