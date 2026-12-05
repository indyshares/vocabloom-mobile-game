package com.example.data.local

import com.example.domain.model.Accent
import com.example.domain.model.AmbientSoundId
import com.example.domain.model.AppLanguage
import com.example.domain.model.AppSettings
import com.example.domain.model.BackupValidationResult
import com.example.domain.model.EquipmentSlot
import com.example.domain.model.GraphicsProfileMode
import com.example.domain.model.MotionQuality
import com.example.domain.model.ThemeMode
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant

data class ParsedBackupData(
    val formatVersion: Int,
    val appVersion: String,
    val exportedAt: String,
    val installedDatasetVersion: String,
    val profile: PlayerProfileEntity?,
    val settings: AppSettings?,
    val reviewStates: List<ReviewStateEntity>,
    val favorites: List<FavoriteEntity>,
    val collections: List<CollectionEntity>,
    val collectionItems: List<CollectionItemEntity>,
    val achievements: List<UnlockedAchievementEntity>,
    val quests: List<QuestProgressEntity>,
    val dailyActivities: List<DailyActivityEntity>,
    val referencedSourceModules: List<String> = emptyList(),
    val ownedCosmetics: List<OwnedCosmeticEntity> = emptyList(),
    val equippedCosmetics: List<EquippedCosmeticEntity> = emptyList(),
    val claimedLevelRewards: List<ClaimedLevelRewardEntity> = emptyList(),
    val rewardLedger: List<RewardLedgerEntity> = emptyList(),
    val missionHistory: List<PlayerMissionHistoryEntity> = emptyList(),
    val journeyNodes: List<LearningJourneyNodeProgressEntity> = emptyList(),
    val monthlyBadges: List<MonthlyBadgeProgressEntity> = emptyList()
)

object BackupJsonSerializer {
    const val CURRENT_BACKUP_FORMAT_VERSION = 2

    fun serialize(
        appVersion: String,
        installedDatasetVersion: String,
        profile: PlayerProfileEntity?,
        settings: AppSettings,
        reviewStates: List<ReviewStateEntity>,
        favorites: List<FavoriteEntity>,
        collections: List<CollectionEntity>,
        collectionItems: List<CollectionItemEntity>,
        achievements: List<UnlockedAchievementEntity>,
        quests: List<QuestProgressEntity>,
        dailyActivities: List<DailyActivityEntity>,
        installedSourcePackages: List<InstalledSourcePackageEntity> = emptyList(),
        ownedCosmetics: List<OwnedCosmeticEntity> = emptyList(),
        equippedCosmetics: List<EquippedCosmeticEntity> = emptyList(),
        claimedLevelRewards: List<ClaimedLevelRewardEntity> = emptyList(),
        rewardLedger: List<RewardLedgerEntity> = emptyList(),
        missionHistory: List<PlayerMissionHistoryEntity> = emptyList(),
        journeyNodes: List<LearningJourneyNodeProgressEntity> = emptyList(),
        monthlyBadges: List<MonthlyBadgeProgressEntity> = emptyList()
    ): String {
        val root = JSONObject()
        root.put("backupFormatVersion", CURRENT_BACKUP_FORMAT_VERSION)
        root.put("appVersion", appVersion)
        root.put("exportedAt", Instant.now().toString())
        root.put("installedDatasetVersion", installedDatasetVersion)

        profile?.let { p ->
            root.put(
                "profile",
                JSONObject().apply {
                    put("id", p.id)
                    put("displayName", p.displayName)
                    put("createdAtMs", p.createdAtMs)
                    put("totalXp", p.totalXp)
                    put("level", p.level)
                    put("currentStreak", p.currentStreak)
                    put("longestStreak", p.longestStreak)
                    put("lastActiveDate", p.lastActiveDate ?: JSONObject.NULL)
                    put("dailyGoalCards", p.dailyGoalCards)
                    put("coins", p.coins)
                    put("lastDailyRewardDate", p.lastDailyRewardDate ?: JSONObject.NULL)
                    put("equippedTitleId", p.equippedTitleId ?: JSONObject.NULL)
                    put("activeMascotPose", p.activeMascotPose)
                }
            )
        }

        root.put(
            "settings",
            JSONObject().apply {
                put("hasCompletedOnboarding", settings.hasCompletedOnboarding)
                put("language", settings.language.code)
                put("themeMode", settings.themeMode.name)
                put("preferredAccent", settings.preferredAccent.code)
                put("soundEffectsEnabled", settings.soundEffectsEnabled)
                put("autoPlayPronunciation", settings.autoPlayPronunciation)
                put("speechRate", settings.speechRate.toDouble())
                put("autoCheckUpdates", settings.autoCheckUpdates)
                put("autoDownloadUpdates", settings.autoDownloadUpdates)
                put("wifiOnlyDownloads", settings.wifiOnlyDownloads)
                put("allowMobileDataUpdates", settings.allowMobileDataUpdates)
                put("notificationsEnabled", settings.notificationsEnabled)
                put("dailyGoalCards", settings.dailyGoalCards)
                put("muteAllAudio", settings.muteAllAudio)
                put("bgmEnabled", settings.bgmEnabled)
                put("uiSfxEnabled", settings.uiSfxEnabled)
                put("gameplaySfxEnabled", settings.gameplaySfxEnabled)
                put("mascotAudioEnabled", settings.mascotAudioEnabled)
                put("ambientAudioEnabled", settings.ambientAudioEnabled)
                put("masterVolume", settings.masterVolume.toDouble())
                put("bgmVolume", settings.bgmVolume.toDouble())
                put("uiSfxVolume", settings.uiSfxVolume.toDouble())
                put("gameplaySfxVolume", settings.gameplaySfxVolume.toDouble())
                put("mascotAudioVolume", settings.mascotAudioVolume.toDouble())
                put("ambientVolume", settings.ambientVolume.toDouble())
                put("activeAmbientSound", settings.activeAmbientSound.name)
                put("activeSoundPackId", settings.activeSoundPackId)
                put("motionQuality", settings.motionQuality.name)
                put("graphicsProfileMode", settings.graphicsProfileMode.name)
                put("activeCourseTrackId", settings.activeCourseTrackId)
            }
        )

        root.put("reviewStates", JSONArray().apply {
            reviewStates.forEach { r ->
                put(JSONObject().apply {
                    put("wordEntryId", r.wordEntryId)
                    put("dueAtMs", r.dueAtMs)
                    put("intervalDays", r.intervalDays)
                    put("easeFactor", r.easeFactor)
                    put("repetitions", r.repetitions)
                    put("lapses", r.lapses)
                    put("lastReviewedAtMs", r.lastReviewedAtMs ?: JSONObject.NULL)
                    put("lastRating", r.lastRating ?: JSONObject.NULL)
                    put("updatedAtMs", r.updatedAtMs)
                })
            }
        })

        root.put("favorites", JSONArray().apply {
            favorites.forEach { f ->
                put(JSONObject().apply {
                    put("wordEntryId", f.wordEntryId)
                    put("createdAtMs", f.createdAtMs)
                })
            }
        })

        root.put("collections", JSONArray().apply {
            collections.forEach { c ->
                put(JSONObject().apply {
                    put("id", c.id)
                    put("name", c.name)
                    put("emoji", c.emoji)
                    put("description", c.description)
                    put("createdAtMs", c.createdAtMs)
                })
            }
        })

        root.put("collectionItems", JSONArray().apply {
            collectionItems.forEach { ci ->
                put(JSONObject().apply {
                    put("collectionId", ci.collectionId)
                    put("wordEntryId", ci.wordEntryId)
                    put("addedAtMs", ci.addedAtMs)
                })
            }
        })

        root.put("achievements", JSONArray().apply {
            achievements.forEach { a ->
                put(JSONObject().apply {
                    put("achievementId", a.achievementId)
                    put("unlockedAtMs", a.unlockedAtMs)
                })
            }
        })

        root.put("quests", JSONArray().apply {
            quests.forEach { q ->
                put(JSONObject().apply {
                    put("questId", q.questId)
                    put("cycleDate", q.cycleDate)
                    put("title", q.title)
                    put("description", q.description)
                    put("targetCount", q.targetCount)
                    put("currentCount", q.currentCount)
                    put("xpReward", q.xpReward)
                    put("coinReward", q.coinReward)
                    put("isClaimed", q.isClaimed)
                })
            }
        })

        root.put("dailyActivities", JSONArray().apply {
            dailyActivities.forEach { d ->
                put(JSONObject().apply {
                    put("activityDate", d.activityDate)
                    put("studyDurationMs", d.studyDurationMs)
                    put("entriesReviewed", d.entriesReviewed)
                    put("quizCorrect", d.quizCorrect)
                    put("quizTotal", d.quizTotal)
                    put("xpEarned", d.xpEarned)
                })
            }
        })

        root.put("installedSourcePackages", JSONArray().apply {
            installedSourcePackages.forEach { pkg ->
                put(JSONObject().apply {
                    put("moduleId", pkg.moduleId)
                    put("version", pkg.version)
                    put("isOptional", pkg.isOptional)
                })
            }
        })

        root.put("ownedCosmetics", JSONArray().apply {
            ownedCosmetics.forEach { oc ->
                put(JSONObject().apply {
                    put("itemId", oc.itemId)
                    put("acquiredAtMs", oc.acquiredAtMs)
                    put("acquisitionSource", oc.acquisitionSource)
                    put("purchasePriceCoins", oc.purchasePriceCoins)
                    put("transactionId", oc.transactionId)
                })
            }
        })

        root.put("equippedCosmetics", JSONArray().apply {
            equippedCosmetics.forEach { ec ->
                put(JSONObject().apply {
                    put("slot", ec.slot)
                    put("itemId", ec.itemId)
                    put("equippedAtMs", ec.equippedAtMs)
                })
            }
        })

        root.put("claimedLevelRewards", JSONArray().apply {
            claimedLevelRewards.forEach { cr ->
                put(JSONObject().apply {
                    put("level", cr.level)
                    put("claimedAtMs", cr.claimedAtMs)
                    put("coinDelta", cr.coinDelta)
                    put("cosmeticItemId", cr.cosmeticItemId ?: JSONObject.NULL)
                    put("titleId", cr.titleId ?: JSONObject.NULL)
                })
            }
        })

        root.put("rewardLedger", JSONArray().apply {
            rewardLedger.forEach { rl ->
                put(JSONObject().apply {
                    put("eventId", rl.eventId)
                    put("eventType", rl.eventType)
                    put("activityType", rl.activityType)
                    put("sourceId", rl.sourceId)
                    put("xpDelta", rl.xpDelta)
                    put("coinDelta", rl.coinDelta)
                    put("timestampMs", rl.timestampMs)
                    put("validationStatus", rl.validationStatus)
                    put("reason", rl.reason)
                    put("syncStatus", rl.syncStatus)
                    put("bangkokDate", rl.bangkokDate)
                })
            }
        })

        root.put("missionHistory", JSONArray().apply {
            missionHistory.forEach { mh ->
                put(JSONObject().apply {
                    put("missionRecordId", mh.missionRecordId)
                    put("templateId", mh.templateId)
                    put("cycleDate", mh.cycleDate)
                    put("titleTh", mh.titleTh)
                    put("titleEn", mh.titleEn)
                    put("difficulty", mh.difficulty)
                    put("category", mh.category)
                    put("targetCount", mh.targetCount)
                    put("completedCount", mh.completedCount)
                    put("xpReward", mh.xpReward)
                    put("coinReward", mh.coinReward)
                    put("claimedAtMs", mh.claimedAtMs ?: JSONObject.NULL)
                })
            }
        })

        root.put("journeyNodes", JSONArray().apply {
            journeyNodes.forEach { jn ->
                put(JSONObject().apply {
                    put("nodeId", jn.nodeId)
                    put("unitCefr", jn.unitCefr)
                    put("nodeIndex", jn.nodeIndex)
                    put("status", jn.status)
                    put("starsEarned", jn.starsEarned)
                    put("bestScorePercent", jn.bestScorePercent)
                    put("completionsCount", jn.completionsCount)
                    put("chestClaimed", jn.chestClaimed)
                    put("updatedAtMs", jn.updatedAtMs)
                    put("courseTrackId", jn.courseTrackId)
                })
            }
        })

        root.put("monthlyBadges", JSONArray().apply {
            monthlyBadges.forEach { mb ->
                put(JSONObject().apply {
                    put("badgeId", mb.badgeId)
                    put("year", mb.year)
                    put("month", mb.month)
                    put("xpProgress", mb.xpProgress)
                    put("xpTarget", mb.xpTarget)
                    put("lessonsCompleted", mb.lessonsCompleted)
                    put("lessonsTarget", mb.lessonsTarget)
                    put("isUnlocked", mb.isUnlocked)
                    put("unlockedAtMs", mb.unlockedAtMs ?: JSONObject.NULL)
                })
            }
        })

        return root.toString(2)
    }

    fun parseAndValidate(
        rawJson: String,
        activeWordEntryIds: Set<String>,
        installedSourceModuleIds: Set<String> = emptySet()
    ): Pair<BackupValidationResult, ParsedBackupData?> {
        if (rawJson.isBlank() || rawJson.length > 12_000_000) {
            return BackupValidationResult(
                isValid = false,
                errorMessage = "Backup file is empty or exceeds safe size limit."
            ) to null
        }
        return try {
            val root = JSONObject(rawJson)
            if (!root.has("backupFormatVersion")) {
                return BackupValidationResult(
                    isValid = false,
                    errorMessage = "Missing backupFormatVersion field."
                ) to null
            }
            val version = root.getInt("backupFormatVersion")
            if (version <= 0 || version > CURRENT_BACKUP_FORMAT_VERSION) {
                return BackupValidationResult(
                    isValid = false,
                    errorMessage = "Unsupported backup format version: $version."
                ) to null
            }

            val appVersion = root.optString("appVersion", "1.0")
            val exportedAt = root.optString("exportedAt", "")
            val datasetVersion = root.optString("installedDatasetVersion", "unknown")

            val profile = root.optJSONObject("profile")?.let { p ->
                PlayerProfileEntity(
                    id = "local_player",
                    displayName = p.optString("displayName", "Player").take(40),
                    createdAtMs = p.optLong("createdAtMs", System.currentTimeMillis()),
                    totalXp = p.optInt("totalXp", 0).coerceAtLeast(0),
                    level = p.optInt("level", 1).coerceAtLeast(1),
                    currentStreak = p.optInt("currentStreak", 0).coerceAtLeast(0),
                    longestStreak = p.optInt("longestStreak", 0).coerceAtLeast(0),
                    lastActiveDate = p.optString("lastActiveDate").takeIf { it.isNotBlank() && it != "null" },
                    dailyGoalCards = p.optInt("dailyGoalCards", 10).coerceIn(5, 50),
                    coins = p.optInt("coins", 0).coerceAtLeast(0),
                    lastDailyRewardDate = p.optString("lastDailyRewardDate").takeIf { it.isNotBlank() && it != "null" },
                    equippedTitleId = p.optString("equippedTitleId").takeIf { it.isNotBlank() && it != "null" },
                    activeMascotPose = p.optString("activeMascotPose", "HAPPY").ifBlank { "HAPPY" }
                )
            }

            val settings = root.optJSONObject("settings")?.let { s ->
                AppSettings(
                    hasCompletedOnboarding = s.optBoolean("hasCompletedOnboarding", true),
                    language = AppLanguage.fromCode(s.optString("language", "th")),
                    themeMode = ThemeMode.entries.firstOrNull {
                        it.name == s.optString("themeMode")
                    } ?: ThemeMode.SYSTEM,
                    preferredAccent = Accent.fromCode(s.optString("preferredAccent", "us")),
                    soundEffectsEnabled = s.optBoolean("soundEffectsEnabled", true),
                    autoPlayPronunciation = s.optBoolean("autoPlayPronunciation", false),
                    speechRate = s.optDouble("speechRate", 1.0).toFloat().coerceIn(0.6f, 1.4f),
                    autoCheckUpdates = s.optBoolean("autoCheckUpdates", true),
                    autoDownloadUpdates = s.optBoolean("autoDownloadUpdates", false),
                    wifiOnlyDownloads = s.optBoolean("wifiOnlyDownloads", true),
                    allowMobileDataUpdates = s.optBoolean("allowMobileDataUpdates", false),
                    notificationsEnabled = s.optBoolean("notificationsEnabled", false),
                    dailyGoalCards = s.optInt("dailyGoalCards", 10).coerceIn(5, 50),
                    muteAllAudio = s.optBoolean("muteAllAudio", false),
                    bgmEnabled = s.optBoolean("bgmEnabled", true),
                    uiSfxEnabled = s.optBoolean("uiSfxEnabled", true),
                    gameplaySfxEnabled = s.optBoolean("gameplaySfxEnabled", true),
                    mascotAudioEnabled = s.optBoolean("mascotAudioEnabled", true),
                    ambientAudioEnabled = s.optBoolean("ambientAudioEnabled", false),
                    masterVolume = s.optDouble("masterVolume", 0.85).toFloat().coerceIn(0f, 1f),
                    bgmVolume = s.optDouble("bgmVolume", 0.45).toFloat().coerceIn(0f, 1f),
                    uiSfxVolume = s.optDouble("uiSfxVolume", 0.80).toFloat().coerceIn(0f, 1f),
                    gameplaySfxVolume = s.optDouble("gameplaySfxVolume", 0.85).toFloat().coerceIn(0f, 1f),
                    mascotAudioVolume = s.optDouble("mascotAudioVolume", 0.80).toFloat().coerceIn(0f, 1f),
                    ambientVolume = s.optDouble("ambientVolume", 0.35).toFloat().coerceIn(0f, 1f),
                    activeAmbientSound = AmbientSoundId.entries.firstOrNull {
                        it.name == s.optString("activeAmbientSound")
                    } ?: AmbientSoundId.NONE,
                    activeSoundPackId = s.optString("activeSoundPackId", "cos_sound_pack_001"),
                    motionQuality = MotionQuality.entries.firstOrNull {
                        it.name == s.optString("motionQuality")
                    } ?: MotionQuality.NORMAL,
                    graphicsProfileMode = GraphicsProfileMode.entries.firstOrNull {
                        it.name == s.optString("graphicsProfileMode")
                    } ?: GraphicsProfileMode.AUTO,
                    activeCourseTrackId = s.optString("activeCourseTrackId", "core_cefr").ifBlank { "core_cefr" }
                )
            }

            val reviews = mutableListOf<ReviewStateEntity>()
            val reviewsArr = root.optJSONArray("reviewStates") ?: JSONArray()
            for (i in 0 until reviewsArr.length()) {
                val r = reviewsArr.getJSONObject(i)
                reviews.add(
                    ReviewStateEntity(
                        wordEntryId = r.getString("wordEntryId"),
                        dueAtMs = r.getLong("dueAtMs"),
                        intervalDays = r.getDouble("intervalDays").coerceAtLeast(0.0),
                        easeFactor = r.getDouble("easeFactor").coerceIn(1.3, 3.5),
                        repetitions = r.getInt("repetitions").coerceAtLeast(0),
                        lapses = r.getInt("lapses").coerceAtLeast(0),
                        lastReviewedAtMs = if (r.isNull("lastReviewedAtMs")) null else r.optLong("lastReviewedAtMs"),
                        lastRating = if (r.isNull("lastRating")) null else r.optString("lastRating"),
                        updatedAtMs = r.optLong("updatedAtMs", System.currentTimeMillis())
                    )
                )
            }

            val favorites = mutableListOf<FavoriteEntity>()
            val favArr = root.optJSONArray("favorites") ?: JSONArray()
            for (i in 0 until favArr.length()) {
                val f = favArr.getJSONObject(i)
                favorites.add(
                    FavoriteEntity(
                        wordEntryId = f.getString("wordEntryId"),
                        createdAtMs = f.optLong("createdAtMs", System.currentTimeMillis())
                    )
                )
            }

            val collections = mutableListOf<CollectionEntity>()
            val colArr = root.optJSONArray("collections") ?: JSONArray()
            for (i in 0 until colArr.length()) {
                val c = colArr.getJSONObject(i)
                collections.add(
                    CollectionEntity(
                        id = c.getString("id"),
                        name = c.getString("name").take(60),
                        emoji = c.optString("emoji", "📚").take(8),
                        description = c.optString("description", "").take(200),
                        createdAtMs = c.optLong("createdAtMs", System.currentTimeMillis())
                    )
                )
            }

            val collectionItems = mutableListOf<CollectionItemEntity>()
            val ciArr = root.optJSONArray("collectionItems") ?: JSONArray()
            for (i in 0 until ciArr.length()) {
                val ci = ciArr.getJSONObject(i)
                collectionItems.add(
                    CollectionItemEntity(
                        collectionId = ci.getString("collectionId"),
                        wordEntryId = ci.getString("wordEntryId"),
                        addedAtMs = ci.optLong("addedAtMs", System.currentTimeMillis())
                    )
                )
            }

            val achievements = mutableListOf<UnlockedAchievementEntity>()
            val achArr = root.optJSONArray("achievements") ?: JSONArray()
            for (i in 0 until achArr.length()) {
                val a = achArr.getJSONObject(i)
                achievements.add(
                    UnlockedAchievementEntity(
                        achievementId = a.getString("achievementId"),
                        unlockedAtMs = a.getLong("unlockedAtMs")
                    )
                )
            }

            val quests = mutableListOf<QuestProgressEntity>()
            val qArr = root.optJSONArray("quests") ?: JSONArray()
            for (i in 0 until qArr.length()) {
                val q = qArr.getJSONObject(i)
                quests.add(
                    QuestProgressEntity(
                        questId = q.getString("questId"),
                        cycleDate = q.getString("cycleDate"),
                        title = q.getString("title"),
                        description = q.getString("description"),
                        targetCount = q.getInt("targetCount").coerceAtLeast(1),
                        currentCount = q.getInt("currentCount").coerceAtLeast(0),
                        xpReward = q.getInt("xpReward").coerceAtLeast(0),
                        isClaimed = q.getBoolean("isClaimed"),
                        coinReward = q.optInt("coinReward", 15).coerceAtLeast(0)
                    )
                )
            }

            val dailyActivities = mutableListOf<DailyActivityEntity>()
            val daArr = root.optJSONArray("dailyActivities") ?: JSONArray()
            for (i in 0 until daArr.length()) {
                val d = daArr.getJSONObject(i)
                dailyActivities.add(
                    DailyActivityEntity(
                        activityDate = d.getString("activityDate"),
                        studyDurationMs = d.optLong("studyDurationMs", 0L).coerceAtLeast(0L),
                        entriesReviewed = d.optInt("entriesReviewed", 0).coerceAtLeast(0),
                        quizCorrect = d.optInt("quizCorrect", 0).coerceAtLeast(0),
                        quizTotal = d.optInt("quizTotal", 0).coerceAtLeast(0),
                        xpEarned = d.optInt("xpEarned", 0).coerceAtLeast(0)
                    )
                )
            }

            // v2 fields (backward compatible if absent in v1)
            val referencedSourceModules = mutableListOf<String>()
            val spArr = root.optJSONArray("installedSourcePackages") ?: JSONArray()
            for (i in 0 until spArr.length()) {
                val pkg = spArr.getJSONObject(i)
                val mid = pkg.optString("moduleId")
                if (mid.isNotBlank() && pkg.optBoolean("isOptional", false)) {
                    referencedSourceModules += mid
                }
            }

            val ownedCosmetics = mutableListOf<OwnedCosmeticEntity>()
            val ocArr = root.optJSONArray("ownedCosmetics") ?: JSONArray()
            for (i in 0 until ocArr.length()) {
                val oc = ocArr.getJSONObject(i)
                ownedCosmetics += OwnedCosmeticEntity(
                    itemId = oc.getString("itemId"),
                    acquiredAtMs = oc.optLong("acquiredAtMs", System.currentTimeMillis()),
                    acquisitionSource = oc.optString("acquisitionSource", "BACKUP_RESTORE"),
                    purchasePriceCoins = oc.optInt("purchasePriceCoins", 0),
                    transactionId = oc.optString("transactionId", "restored_$i")
                )
            }

            val equippedCosmetics = mutableListOf<EquippedCosmeticEntity>()
            val ecArr = root.optJSONArray("equippedCosmetics") ?: JSONArray()
            for (i in 0 until ecArr.length()) {
                val ec = ecArr.getJSONObject(i)
                val normalizedSlot = EquipmentSlot.fromRawOrNull(ec.getString("slot")) ?: continue
                equippedCosmetics += EquippedCosmeticEntity(
                    slot = normalizedSlot.name,
                    itemId = ec.getString("itemId"),
                    equippedAtMs = ec.optLong("equippedAtMs", System.currentTimeMillis())
                )
            }

            val claimedLevelRewards = mutableListOf<ClaimedLevelRewardEntity>()
            val crArr = root.optJSONArray("claimedLevelRewards") ?: JSONArray()
            for (i in 0 until crArr.length()) {
                val cr = crArr.getJSONObject(i)
                claimedLevelRewards += ClaimedLevelRewardEntity(
                    level = cr.getInt("level"),
                    claimedAtMs = cr.optLong("claimedAtMs", System.currentTimeMillis()),
                    coinDelta = cr.optInt("coinDelta", 0),
                    cosmeticItemId = cr.optString("cosmeticItemId").takeIf { it.isNotBlank() && it != "null" },
                    titleId = cr.optString("titleId").takeIf { it.isNotBlank() && it != "null" }
                )
            }

            val rewardLedger = mutableListOf<RewardLedgerEntity>()
            val rlArr = root.optJSONArray("rewardLedger") ?: JSONArray()
            for (i in 0 until rlArr.length()) {
                val rl = rlArr.getJSONObject(i)
                rewardLedger += RewardLedgerEntity(
                    eventId = rl.getString("eventId"),
                    eventType = rl.getString("eventType"),
                    activityType = rl.getString("activityType"),
                    sourceId = rl.optString("sourceId", ""),
                    xpDelta = rl.optInt("xpDelta", 0),
                    coinDelta = rl.optInt("coinDelta", 0),
                    timestampMs = rl.optLong("timestampMs", 0L),
                    validationStatus = rl.optString("validationStatus", "APPROVED"),
                    reason = rl.optString("reason", ""),
                    syncStatus = rl.optString("syncStatus", "LOCAL"),
                    bangkokDate = rl.optString("bangkokDate", "")
                )
            }

            val missionHistory = mutableListOf<PlayerMissionHistoryEntity>()
            val mhArr = root.optJSONArray("missionHistory") ?: JSONArray()
            for (i in 0 until mhArr.length()) {
                val mh = mhArr.getJSONObject(i)
                missionHistory += PlayerMissionHistoryEntity(
                    missionRecordId = mh.getString("missionRecordId"),
                    templateId = mh.getString("templateId"),
                    cycleDate = mh.getString("cycleDate"),
                    titleTh = mh.optString("titleTh", ""),
                    titleEn = mh.optString("titleEn", ""),
                    difficulty = mh.optString("difficulty", "MEDIUM"),
                    category = mh.optString("category", ""),
                    targetCount = mh.optInt("targetCount", 1),
                    completedCount = mh.optInt("completedCount", 0),
                    xpReward = mh.optInt("xpReward", 0),
                    coinReward = mh.optInt("coinReward", 0),
                    claimedAtMs = if (mh.isNull("claimedAtMs")) null else mh.optLong("claimedAtMs")
                )
            }

            val referencedWordIds = (reviews.map { it.wordEntryId } +
                favorites.map { it.wordEntryId } +
                collectionItems.map { it.wordEntryId }).distinct()
            val orphaned = if (activeWordEntryIds.isEmpty()) emptyList()
            else referencedWordIds.filter { it !in activeWordEntryIds }

            val missingModules = if (installedSourceModuleIds.isEmpty()) referencedSourceModules
            else referencedSourceModules.filter { it !in installedSourceModuleIds }

            val validation = BackupValidationResult(
                isValid = true,
                backupFormatVersion = version,
                exportedAt = exportedAt,
                installedDatasetVersion = datasetVersion,
                reviewCount = reviews.size,
                favoriteCount = favorites.size,
                collectionCount = collections.size,
                achievementCount = achievements.size,
                orphanedWordIds = orphaned,
                ownedCosmeticCount = ownedCosmetics.size,
                missingSourceModules = missingModules
            )

            val journeyNodes = mutableListOf<LearningJourneyNodeProgressEntity>()
            val jnArr = root.optJSONArray("journeyNodes") ?: JSONArray()
            for (i in 0 until jnArr.length()) {
                val jn = jnArr.getJSONObject(i)
                journeyNodes += LearningJourneyNodeProgressEntity(
                    nodeId = jn.getString("nodeId"),
                    unitCefr = jn.optString("unitCefr", "A1"),
                    nodeIndex = jn.optInt("nodeIndex", i),
                    status = jn.optString("status", "AVAILABLE"),
                    starsEarned = jn.optInt("starsEarned", 0).coerceIn(0, 3),
                    bestScorePercent = jn.optInt("bestScorePercent", 0).coerceIn(0, 100),
                    completionsCount = jn.optInt("completionsCount", 0).coerceAtLeast(0),
                    chestClaimed = jn.optBoolean("chestClaimed", false),
                    updatedAtMs = jn.optLong("updatedAtMs", 0L),
                    courseTrackId = jn.optString("courseTrackId", "core_cefr").ifBlank { "core_cefr" }
                )
            }

            val monthlyBadges = mutableListOf<MonthlyBadgeProgressEntity>()
            val mbArr = root.optJSONArray("monthlyBadges") ?: JSONArray()
            for (i in 0 until mbArr.length()) {
                val mb = mbArr.getJSONObject(i)
                monthlyBadges += MonthlyBadgeProgressEntity(
                    badgeId = mb.getString("badgeId"),
                    year = mb.optInt("year", 2026),
                    month = mb.optInt("month", 1).coerceIn(1, 12),
                    xpProgress = mb.optInt("xpProgress", 0).coerceAtLeast(0),
                    xpTarget = mb.optInt("xpTarget", 600).coerceAtLeast(1),
                    lessonsCompleted = mb.optInt("lessonsCompleted", 0).coerceAtLeast(0),
                    lessonsTarget = mb.optInt("lessonsTarget", 12).coerceAtLeast(1),
                    isUnlocked = mb.optBoolean("isUnlocked", false),
                    unlockedAtMs = if (mb.isNull("unlockedAtMs")) null else mb.optLong("unlockedAtMs")
                )
            }

            val parsed = ParsedBackupData(
                formatVersion = version,
                appVersion = appVersion,
                exportedAt = exportedAt,
                installedDatasetVersion = datasetVersion,
                profile = profile,
                settings = settings,
                reviewStates = reviews,
                favorites = favorites,
                collections = collections,
                collectionItems = collectionItems,
                achievements = achievements,
                quests = quests,
                dailyActivities = dailyActivities,
                referencedSourceModules = referencedSourceModules,
                ownedCosmetics = ownedCosmetics,
                equippedCosmetics = equippedCosmetics,
                claimedLevelRewards = claimedLevelRewards,
                rewardLedger = rewardLedger,
                missionHistory = missionHistory,
                journeyNodes = journeyNodes,
                monthlyBadges = monthlyBadges
            )
            validation to parsed
        } catch (e: Exception) {
            BackupValidationResult(
                isValid = false,
                errorMessage = "Invalid backup JSON: ${e.message ?: "Malformed structure"}"
            ) to null
        }
    }
}
