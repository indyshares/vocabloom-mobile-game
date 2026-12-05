package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.Accent
import com.example.domain.model.AmbientSoundId
import com.example.domain.model.AppLanguage
import com.example.domain.model.AppSettings
import com.example.domain.model.ContinueLearningState
import com.example.domain.model.CustomPlayMode
import com.example.domain.model.GraphicsProfileMode
import com.example.domain.model.ModeSessionSnapshot
import com.example.domain.model.MotionQuality
import com.example.domain.model.PartOfSpeech
import com.example.domain.model.SessionFilter
import com.example.domain.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "english_flashcard_prefs")

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val APP_LANGUAGE = stringPreferencesKey("app_language")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val PREFERRED_ACCENT = stringPreferencesKey("preferred_accent")
        val SOUND_EFFECTS = booleanPreferencesKey("sound_effects_enabled")
        val AUTO_PLAY_PRONUNCIATION = booleanPreferencesKey("auto_play_pronunciation")
        val SPEECH_RATE = floatPreferencesKey("speech_rate")
        val AUTO_CHECK_UPDATES = booleanPreferencesKey("auto_check_updates")
        val AUTO_DOWNLOAD_UPDATES = booleanPreferencesKey("auto_download_updates")
        val WIFI_ONLY_DOWNLOADS = booleanPreferencesKey("wifi_only_downloads")
        val ALLOW_MOBILE_DATA_UPDATES = booleanPreferencesKey("allow_mobile_data_updates")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val DAILY_GOAL_CARDS = intPreferencesKey("daily_goal_cards")

        // Continue learning & reward cycle persistence
        val LAST_STUDY_MODE = stringPreferencesKey("last_study_mode")
        val LAST_STUDY_WORDBOOK = stringPreferencesKey("last_study_wordbook")
        val LAST_STUDY_WORD_LEMMA = stringPreferencesKey("last_study_word_lemma")
        val LAST_STUDY_TIMESTAMP = longPreferencesKey("last_study_timestamp")
        val DAILY_REWARD_DAY_CYCLE = intPreferencesKey("daily_reward_day_cycle")
        val DEVICE_STORAGE_GRANTED = booleanPreferencesKey("device_storage_granted")
        val DATASET_STORAGE_TREE_URI = stringPreferencesKey("dataset_storage_tree_uri")

        // Audio Mixer & Motion Quality (v2.2.0)
        val MUTE_ALL_AUDIO = booleanPreferencesKey("mute_all_audio")
        val BGM_ENABLED = booleanPreferencesKey("bgm_enabled")
        val UI_SFX_ENABLED = booleanPreferencesKey("ui_sfx_enabled")
        val GAMEPLAY_SFX_ENABLED = booleanPreferencesKey("gameplay_sfx_enabled")
        val MASCOT_AUDIO_ENABLED = booleanPreferencesKey("mascot_audio_enabled")
        val AMBIENT_AUDIO_ENABLED = booleanPreferencesKey("ambient_audio_enabled")
        val MASTER_VOLUME = floatPreferencesKey("master_volume")
        val BGM_VOLUME = floatPreferencesKey("bgm_volume")
        val UI_SFX_VOLUME = floatPreferencesKey("ui_sfx_volume")
        val GAMEPLAY_SFX_VOLUME = floatPreferencesKey("gameplay_sfx_volume")
        val MASCOT_AUDIO_VOLUME = floatPreferencesKey("mascot_audio_volume")
        val AMBIENT_VOLUME = floatPreferencesKey("ambient_volume")
        val ACTIVE_AMBIENT_SOUND = stringPreferencesKey("active_ambient_sound")
        val ACTIVE_SOUND_PACK_ID = stringPreferencesKey("active_sound_pack_id")
        val MOTION_QUALITY = stringPreferencesKey("motion_quality")
        val GRAPHICS_PROFILE_MODE = stringPreferencesKey("graphics_profile_mode")
        val LAST_UPDATE_CHECK_MS = longPreferencesKey("last_update_check_ms")
        val ACTIVE_COURSE_TRACK_ID = stringPreferencesKey("active_course_track_id")
        val SRS_TARGET_RETENTION = floatPreferencesKey("srs_target_retention")
        val MODE_SESSION_SNAPSHOTS_JSON = stringPreferencesKey("mode_session_snapshots_json")
        val CUSTOM_PLAY_CONFIG_JSON = stringPreferencesKey("custom_play_config_json")
    }

    val settingsFlow: Flow<AppSettings> = context.settingsDataStore.data.map { prefs ->
        AppSettings(
            hasCompletedOnboarding = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            language = prefs[Keys.APP_LANGUAGE]?.let { AppLanguage.fromCode(it) } ?: AppLanguage.THAI,
            themeMode = prefs[Keys.THEME_MODE]?.let { raw ->
                ThemeMode.entries.firstOrNull { it.name == raw }
            } ?: ThemeMode.SYSTEM,
            preferredAccent = prefs[Keys.PREFERRED_ACCENT]?.let { Accent.fromCode(it) } ?: Accent.US,
            soundEffectsEnabled = prefs[Keys.SOUND_EFFECTS] ?: true,
            autoPlayPronunciation = prefs[Keys.AUTO_PLAY_PRONUNCIATION] ?: false,
            speechRate = (prefs[Keys.SPEECH_RATE] ?: 1.0f).coerceIn(0.6f, 1.4f),
            autoCheckUpdates = prefs[Keys.AUTO_CHECK_UPDATES] ?: true,
            autoDownloadUpdates = prefs[Keys.AUTO_DOWNLOAD_UPDATES] ?: false,
            wifiOnlyDownloads = prefs[Keys.WIFI_ONLY_DOWNLOADS] ?: true,
            allowMobileDataUpdates = prefs[Keys.ALLOW_MOBILE_DATA_UPDATES] ?: false,
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: false,
            dailyGoalCards = (prefs[Keys.DAILY_GOAL_CARDS] ?: 10).coerceIn(5, 50),
            deviceStorageGranted = prefs[Keys.DEVICE_STORAGE_GRANTED] ?: false,
            datasetStorageTreeUri = prefs[Keys.DATASET_STORAGE_TREE_URI]?.takeIf { it.isNotBlank() },
            muteAllAudio = prefs[Keys.MUTE_ALL_AUDIO] ?: false,
            bgmEnabled = prefs[Keys.BGM_ENABLED] ?: true,
            uiSfxEnabled = prefs[Keys.UI_SFX_ENABLED] ?: (prefs[Keys.SOUND_EFFECTS] ?: true),
            gameplaySfxEnabled = prefs[Keys.GAMEPLAY_SFX_ENABLED] ?: (prefs[Keys.SOUND_EFFECTS] ?: true),
            mascotAudioEnabled = prefs[Keys.MASCOT_AUDIO_ENABLED] ?: (prefs[Keys.SOUND_EFFECTS] ?: true),
            ambientAudioEnabled = prefs[Keys.AMBIENT_AUDIO_ENABLED] ?: false,
            masterVolume = (prefs[Keys.MASTER_VOLUME] ?: 0.85f).coerceIn(0f, 1f),
            bgmVolume = (prefs[Keys.BGM_VOLUME] ?: 0.45f).coerceIn(0f, 1f),
            uiSfxVolume = (prefs[Keys.UI_SFX_VOLUME] ?: 0.80f).coerceIn(0f, 1f),
            gameplaySfxVolume = (prefs[Keys.GAMEPLAY_SFX_VOLUME] ?: 0.85f).coerceIn(0f, 1f),
            mascotAudioVolume = (prefs[Keys.MASCOT_AUDIO_VOLUME] ?: 0.80f).coerceIn(0f, 1f),
            ambientVolume = (prefs[Keys.AMBIENT_VOLUME] ?: 0.35f).coerceIn(0f, 1f),
            activeAmbientSound = prefs[Keys.ACTIVE_AMBIENT_SOUND]?.let { raw ->
                AmbientSoundId.entries.firstOrNull { it.name == raw }
            } ?: AmbientSoundId.NONE,
            activeSoundPackId = prefs[Keys.ACTIVE_SOUND_PACK_ID] ?: "cos_sound_pack_001",
            motionQuality = prefs[Keys.MOTION_QUALITY]?.let { raw ->
                MotionQuality.entries.firstOrNull { it.name == raw }
            } ?: MotionQuality.NORMAL,
            graphicsProfileMode = prefs[Keys.GRAPHICS_PROFILE_MODE]?.let { raw ->
                GraphicsProfileMode.entries.firstOrNull { it.name == raw }
            } ?: GraphicsProfileMode.AUTO,
            lastUpdateCheckMs = prefs[Keys.LAST_UPDATE_CHECK_MS] ?: 0L,
            activeCourseTrackId = prefs[Keys.ACTIVE_COURSE_TRACK_ID]?.takeIf { it.isNotBlank() } ?: "core_cefr",
            srsTargetRetention = (prefs[Keys.SRS_TARGET_RETENTION] ?: 0.90f).coerceIn(0.80f, 0.97f)
        )
    }

    val modeSessionSnapshotsFlow: Flow<Map<String, ModeSessionSnapshot>> = context.settingsDataStore.data.map { prefs ->
        parseModeSnapshots(prefs[Keys.MODE_SESSION_SNAPSHOTS_JSON])
    }

    val savedCustomPlayConfigFlow: Flow<Pair<CustomPlayMode, SessionFilter>> = context.settingsDataStore.data.map { prefs ->
        parseCustomPlayConfig(prefs[Keys.CUSTOM_PLAY_CONFIG_JSON])
    }

    val continueLearningFlow: Flow<ContinueLearningState> = context.settingsDataStore.data.map { prefs ->
        ContinueLearningState(
            modeRoute = prefs[Keys.LAST_STUDY_MODE] ?: "flashcards",
            wordbookId = prefs[Keys.LAST_STUDY_WORDBOOK]?.takeIf { it.isNotBlank() },
            lastWordLemma = prefs[Keys.LAST_STUDY_WORD_LEMMA]?.takeIf { it.isNotBlank() },
            lastTimestampMs = prefs[Keys.LAST_STUDY_TIMESTAMP] ?: 0L
        )
    }

    val dailyRewardCycleFlow: Flow<Int> = context.settingsDataStore.data.map { prefs ->
        (prefs[Keys.DAILY_REWARD_DAY_CYCLE] ?: 1).coerceIn(1, 7)
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.settingsDataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.settingsDataStore.edit { it[Keys.APP_LANGUAGE] = language.code }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.settingsDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setPreferredAccent(accent: Accent) {
        context.settingsDataStore.edit { it[Keys.PREFERRED_ACCENT] = accent.code }
    }

    suspend fun setSoundEffectsEnabled(enabled: Boolean) {
        context.settingsDataStore.edit {
            it[Keys.SOUND_EFFECTS] = enabled
            it[Keys.UI_SFX_ENABLED] = enabled
            it[Keys.GAMEPLAY_SFX_ENABLED] = enabled
            it[Keys.MASCOT_AUDIO_ENABLED] = enabled
        }
    }

    suspend fun setAutoPlayPronunciation(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.AUTO_PLAY_PRONUNCIATION] = enabled }
    }

    suspend fun setSpeechRate(rate: Float) {
        context.settingsDataStore.edit { it[Keys.SPEECH_RATE] = rate.coerceIn(0.6f, 1.4f) }
    }

    suspend fun setAutoCheckUpdates(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.AUTO_CHECK_UPDATES] = enabled }
    }

    suspend fun setAutoDownloadUpdates(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.AUTO_DOWNLOAD_UPDATES] = enabled }
    }

    suspend fun setWifiOnlyDownloads(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.WIFI_ONLY_DOWNLOADS] = enabled }
    }

    suspend fun setAllowMobileDataUpdates(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.ALLOW_MOBILE_DATA_UPDATES] = enabled }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun setDailyGoalCards(goal: Int) {
        context.settingsDataStore.edit { it[Keys.DAILY_GOAL_CARDS] = goal.coerceIn(5, 50) }
    }

    suspend fun setMuteAllAudio(muted: Boolean) {
        context.settingsDataStore.edit { it[Keys.MUTE_ALL_AUDIO] = muted }
    }

    suspend fun setBgmEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.BGM_ENABLED] = enabled }
    }

    suspend fun setUiSfxEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.UI_SFX_ENABLED] = enabled }
    }

    suspend fun setGameplaySfxEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.GAMEPLAY_SFX_ENABLED] = enabled }
    }

    suspend fun setMascotAudioEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.MASCOT_AUDIO_ENABLED] = enabled }
    }

    suspend fun setAmbientAudioEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.AMBIENT_AUDIO_ENABLED] = enabled }
    }

    suspend fun setMasterVolume(volume: Float) {
        context.settingsDataStore.edit { it[Keys.MASTER_VOLUME] = volume.coerceIn(0f, 1f) }
    }

    suspend fun setBgmVolume(volume: Float) {
        context.settingsDataStore.edit { it[Keys.BGM_VOLUME] = volume.coerceIn(0f, 1f) }
    }

    suspend fun setUiSfxVolume(volume: Float) {
        context.settingsDataStore.edit { it[Keys.UI_SFX_VOLUME] = volume.coerceIn(0f, 1f) }
    }

    suspend fun setGameplaySfxVolume(volume: Float) {
        context.settingsDataStore.edit { it[Keys.GAMEPLAY_SFX_VOLUME] = volume.coerceIn(0f, 1f) }
    }

    suspend fun setMascotAudioVolume(volume: Float) {
        context.settingsDataStore.edit { it[Keys.MASCOT_AUDIO_VOLUME] = volume.coerceIn(0f, 1f) }
    }

    suspend fun setAmbientVolume(volume: Float) {
        context.settingsDataStore.edit { it[Keys.AMBIENT_VOLUME] = volume.coerceIn(0f, 1f) }
    }

    suspend fun setActiveAmbientSound(sound: AmbientSoundId) {
        context.settingsDataStore.edit {
            it[Keys.ACTIVE_AMBIENT_SOUND] = sound.name
            it[Keys.AMBIENT_AUDIO_ENABLED] = sound != AmbientSoundId.NONE
        }
    }

    suspend fun setActiveSoundPackId(packId: String) {
        context.settingsDataStore.edit { it[Keys.ACTIVE_SOUND_PACK_ID] = packId }
    }

    suspend fun setMotionQuality(quality: MotionQuality) {
        context.settingsDataStore.edit { it[Keys.MOTION_QUALITY] = quality.name }
    }

    suspend fun setGraphicsProfileMode(mode: GraphicsProfileMode) {
        context.settingsDataStore.edit { it[Keys.GRAPHICS_PROFILE_MODE] = mode.name }
    }

    suspend fun setLastUpdateCheckMs(timestampMs: Long) {
        context.settingsDataStore.edit { it[Keys.LAST_UPDATE_CHECK_MS] = timestampMs }
    }

    suspend fun setActiveCourseTrackId(trackId: String) {
        context.settingsDataStore.edit {
            it[Keys.ACTIVE_COURSE_TRACK_ID] = trackId.ifBlank { "core_cefr" }
        }
    }

    suspend fun setSrsTargetRetention(retention: Float) {
        context.settingsDataStore.edit {
            it[Keys.SRS_TARGET_RETENTION] = retention.coerceIn(0.80f, 0.97f)
        }
    }

    suspend fun saveModeSessionSnapshot(snapshot: ModeSessionSnapshot) {
        if (snapshot.wordEntryIds.isEmpty()) return
        context.settingsDataStore.edit { prefs ->
            val current = parseModeSnapshots(prefs[Keys.MODE_SESSION_SNAPSHOTS_JSON]).toMutableMap()
            val key = "${snapshot.courseTrackId}::${snapshot.modeId}"
            current[key] = snapshot
            prefs[Keys.MODE_SESSION_SNAPSHOTS_JSON] = serializeModeSnapshots(current)
        }
    }

    suspend fun getModeSessionSnapshotOnce(trackId: String, modeId: String): ModeSessionSnapshot? {
        val raw = context.settingsDataStore.data.first()[Keys.MODE_SESSION_SNAPSHOTS_JSON]
        return parseModeSnapshots(raw)["$trackId::$modeId"]
    }

    suspend fun clearModeSessionSnapshots() {
        context.settingsDataStore.edit { prefs ->
            prefs.remove(Keys.MODE_SESSION_SNAPSHOTS_JSON)
        }
    }

    suspend fun saveCustomPlayConfig(mode: CustomPlayMode, filter: SessionFilter) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.CUSTOM_PLAY_CONFIG_JSON] = serializeCustomPlayConfig(mode, filter)
        }
    }

    suspend fun recordContinueLearning(
        modeRoute: String,
        wordbookId: String?,
        lastWordLemma: String?
    ) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.LAST_STUDY_MODE] = modeRoute
            if (wordbookId != null) {
                prefs[Keys.LAST_STUDY_WORDBOOK] = wordbookId
            } else {
                prefs.remove(Keys.LAST_STUDY_WORDBOOK)
            }
            if (lastWordLemma != null) {
                prefs[Keys.LAST_STUDY_WORD_LEMMA] = lastWordLemma
            }
            prefs[Keys.LAST_STUDY_TIMESTAMP] = System.currentTimeMillis()
        }
    }

    suspend fun advanceDailyRewardCycle(nextCycle: Int) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.DAILY_REWARD_DAY_CYCLE] = nextCycle.coerceIn(1, 7)
        }
    }

    suspend fun setDeviceStoragePermission(granted: Boolean, treeUri: String? = null) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.DEVICE_STORAGE_GRANTED] = granted
            if (treeUri != null) {
                prefs[Keys.DATASET_STORAGE_TREE_URI] = treeUri
            }
        }
    }

    suspend fun getDeviceStorageTreeUriOnce(): String? {
        return context.settingsDataStore.data.first()[Keys.DATASET_STORAGE_TREE_URI]
            ?.takeIf { it.isNotBlank() }
    }

    private fun parseModeSnapshots(raw: String?): Map<String, ModeSessionSnapshot> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching {
            val root = JSONObject(raw)
            val result = LinkedHashMap<String, ModeSessionSnapshot>()
            val keys = root.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val obj = root.optJSONObject(k) ?: continue
                val idsArr = obj.optJSONArray("wordEntryIds") ?: JSONArray()
                val ids = (0 until idsArr.length()).mapNotNull { i ->
                    idsArr.optString(i).takeIf { it.isNotBlank() }
                }
                if (ids.isEmpty()) continue
                val prevArr = obj.optJSONArray("previewWords") ?: JSONArray()
                val previews = (0 until prevArr.length()).mapNotNull { i ->
                    prevArr.optString(i).takeIf { it.isNotBlank() }
                }
                val lastScore = if (obj.has("lastScorePercent") && !obj.isNull("lastScorePercent")) {
                    obj.optInt("lastScorePercent")
                } else null
                result[k] = ModeSessionSnapshot(
                    modeId = obj.optString("modeId", k.substringAfter("::")),
                    courseTrackId = obj.optString("courseTrackId", k.substringBefore("::")),
                    wordEntryIds = ids,
                    previewWords = previews,
                    lastScorePercent = lastScore,
                    customModeName = obj.optString("customModeName").takeIf { it.isNotBlank() },
                    updatedAtMs = obj.optLong("updatedAtMs", 0L)
                )
            }
            result
        }.getOrDefault(emptyMap())
    }

    private fun serializeModeSnapshots(map: Map<String, ModeSessionSnapshot>): String {
        val root = JSONObject()
        map.forEach { (k, snap) ->
            val obj = JSONObject().apply {
                put("modeId", snap.modeId)
                put("courseTrackId", snap.courseTrackId)
                put("wordEntryIds", JSONArray(snap.wordEntryIds))
                put("previewWords", JSONArray(snap.previewWords))
                if (snap.lastScorePercent != null) {
                    put("lastScorePercent", snap.lastScorePercent)
                }
                if (!snap.customModeName.isNullOrBlank()) {
                    put("customModeName", snap.customModeName)
                }
                put("updatedAtMs", snap.updatedAtMs)
            }
            root.put(k, obj)
        }
        return root.toString()
    }

    private fun parseCustomPlayConfig(raw: String?): Pair<CustomPlayMode, SessionFilter> {
        if (raw.isNullOrBlank()) return CustomPlayMode.FLASHCARDS to SessionFilter(sessionSize = 10)
        return runCatching {
            val obj = JSONObject(raw)
            val mode = CustomPlayMode.entries.firstOrNull {
                it.name == obj.optString("mode")
            } ?: CustomPlayMode.FLASHCARDS
            val cefrsArr = obj.optJSONArray("cefrLevels") ?: JSONArray()
            val cefrs = (0 until cefrsArr.length()).mapNotNull { cefrsArr.optString(it).takeIf { s -> s.isNotBlank() } }.toSet()
            val posArr = obj.optJSONArray("partsOfSpeech") ?: JSONArray()
            val pos = (0 until posArr.length()).mapNotNull { i ->
                PartOfSpeech.entries.firstOrNull { it.name == posArr.optString(i) }
            }.toSet()
            val booksArr = obj.optJSONArray("wordbooks") ?: JSONArray()
            val books = (0 until booksArr.length()).mapNotNull { booksArr.optString(it).takeIf { s -> s.isNotBlank() } }.toSet()
            val filter = SessionFilter(
                cefrLevels = cefrs,
                partsOfSpeech = pos,
                wordbooks = books,
                favoritesOnly = obj.optBoolean("favoritesOnly", false),
                unlearnedFirst = obj.optBoolean("unlearnedFirst", true),
                sessionSize = obj.optInt("sessionSize", 10).coerceIn(5, 40)
            )
            mode to filter
        }.getOrDefault(CustomPlayMode.FLASHCARDS to SessionFilter(sessionSize = 10))
    }

    private fun serializeCustomPlayConfig(mode: CustomPlayMode, filter: SessionFilter): String {
        return JSONObject().apply {
            put("mode", mode.name)
            put("cefrLevels", JSONArray(filter.effectiveCefrLevels.toList()))
            put("partsOfSpeech", JSONArray(filter.effectivePartsOfSpeech.map { it.name }))
            put("wordbooks", JSONArray(filter.effectiveWordbooks.toList()))
            put("favoritesOnly", filter.favoritesOnly)
            put("unlearnedFirst", filter.unlearnedFirst)
            put("sessionSize", filter.sessionSize)
        }.toString()
    }
}
