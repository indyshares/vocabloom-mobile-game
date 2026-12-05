package com.example.data.repository

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import android.util.JsonWriter
import androidx.room.withTransaction
import com.example.data.local.AppDatabase
import com.example.data.local.BackupJsonSerializer
import com.example.data.local.CollectionDao
import com.example.data.local.CollectionEntity
import com.example.data.local.CollectionItemEntity
import com.example.data.local.DailyActivityEntity
import com.example.data.local.DatasetDao
import com.example.data.local.DatasetPackageJsonParser
import com.example.data.local.FavoriteEntity
import com.example.data.local.InstalledDatasetEntity
import com.example.data.local.LearningJourneyNodeProgressEntity
import com.example.data.local.MonthlyBadgeProgressEntity
import com.example.data.local.PlayerProfileEntity
import com.example.data.local.PlayerProgressDao
import com.example.data.local.ProgressEventEntity
import com.example.data.local.QuestProgressEntity
import com.example.data.local.ReviewDao
import com.example.data.local.ReviewStateEntity
import com.example.data.local.SettingsDataStore
import com.example.data.local.StarterVocabularyData
import com.example.data.local.UnlockedAchievementEntity
import com.example.data.local.UserSoundProgressEntity
import com.example.data.local.ContentUpdateHistoryEntity
import com.example.data.local.PlayerMissionHistoryEntity
import com.example.data.local.VocabularyDao
import com.example.data.local.WordEntryWithRelations
import com.example.data.remote.SupabaseContentService
import com.example.domain.logic.DailyMissionGenerator
import com.example.domain.logic.DatasetValidator
import com.example.domain.logic.GamificationEngine
import com.example.domain.logic.RewardConfig
import com.example.domain.logic.SrsScheduler
import com.example.domain.model.Accent
import com.example.domain.model.Achievement
import com.example.domain.model.AmbientSoundId
import com.example.domain.model.AppLanguage
import com.example.domain.model.AppSettings
import com.example.domain.model.GraphicsProfileMode
import com.example.domain.model.MotionQuality
import com.example.domain.model.BackupValidationResult
import com.example.domain.model.ClassificationScheme
import com.example.domain.model.CollectionGroup
import com.example.domain.model.ContinueLearningState
import com.example.domain.model.CustomPlayMode
import com.example.domain.model.DailyActivity
import com.example.domain.model.DailyRewardStatus
import com.example.domain.model.DatasetManifest
import com.example.domain.model.ExampleSentence
import com.example.domain.model.InstalledDataset
import com.example.domain.model.JourneyNodeStatus
import com.example.domain.model.JourneyNodeType
import com.example.domain.model.Meaning
import com.example.domain.model.ModeSessionSnapshot
import com.example.domain.model.PartOfSpeech
import com.example.domain.model.PersonalStats
import com.example.domain.model.VocabCourseCatalog
import com.example.domain.model.PlayerProfile
import com.example.domain.model.ProgressEvent
import com.example.domain.model.ProgressEventType
import com.example.domain.model.PronunciationVariant
import com.example.domain.model.QuestProgress
import com.example.domain.model.RestoreResult
import com.example.domain.model.RestoreStrategy
import com.example.domain.model.ReviewRating
import com.example.domain.model.ReviewState
import com.example.domain.model.SessionFilter
import com.example.domain.model.StressPattern
import com.example.domain.model.ThemeMode
import com.example.domain.model.UpdateCheckState
import com.example.domain.model.VerificationStatus
import com.example.domain.model.WordClassification
import com.example.domain.model.WordEntry
import com.example.domain.model.WordbookCatalog
import com.example.domain.repository.BackupRepository
import com.example.domain.repository.CollectionRepository
import com.example.domain.repository.DatasetRepository
import com.example.domain.repository.GamificationRepository
import com.example.domain.repository.ReviewRepository
import com.example.domain.repository.SettingsRepository
import com.example.domain.repository.VocabularyRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate
import java.util.UUID
import java.util.zip.ZipInputStream

internal fun WordEntryWithRelations.toDomain(): WordEntry {
    return WordEntry(
        id = entry.wordEntryId,
        headwordId = entry.headwordId,
        lemma = entry.lemma,
        normalizedLemma = entry.normalizedLemma,
        partOfSpeech = PartOfSpeech.fromRaw(entry.partOfSpeech),
        variantLabel = entry.variantLabel,
        ukIpa = entry.ukIpa,
        usIpa = entry.usIpa,
        thaiPronunciation = entry.thaiPronunciation,
        syllableText = entry.syllableText,
        syllableCount = entry.syllableCount,
        stressPattern = StressPattern(
            primaryIndex = entry.primaryStressIndex,
            secondaryIndex = entry.secondaryStressIndex
        ),
        datasetRevision = entry.datasetRevision,
        isArchived = entry.isArchived,
        meanings = meanings.sortedBy { it.senseOrder }.map { m ->
            Meaning(
                id = m.id,
                wordEntryId = m.wordEntryId,
                languageCode = m.languageCode,
                definition = m.definition,
                senseOrder = m.senseOrder,
                usageLabel = m.usageLabel
            )
        },
        examples = examples.sortedBy { it.exampleOrder }.map { ex ->
            ExampleSentence(
                id = ex.id,
                wordEntryId = ex.wordEntryId,
                sentence = ex.sentence,
                translation = ex.translation,
                highlightedTerms = ex.highlightedTermsPipe.split("|").filter { it.isNotBlank() },
                exampleOrder = ex.exampleOrder,
                sourceName = ex.sourceName
            )
        },
        pronunciations = pronunciations.map { p ->
            PronunciationVariant(
                id = p.id,
                wordEntryId = p.wordEntryId,
                accent = Accent.fromCode(p.accent),
                remoteAudioPath = p.remoteAudioPath,
                localAudioPath = p.localAudioPath,
                audioFormat = p.audioFormat,
                durationMs = p.durationMs,
                speakerOrSource = p.speakerOrSource,
                isAvailable = p.isAvailable
            )
        },
        classifications = classifications.map { c ->
            WordClassification(
                id = c.id,
                wordEntryId = c.wordEntryId,
                scheme = ClassificationScheme.fromCode(c.scheme),
                value = c.value,
                verificationStatus = VerificationStatus.fromCode(c.verificationStatus),
                sourceName = c.sourceName,
                licenseName = c.licenseName,
                notes = c.notes
            )
        },
        reviewState = reviewState?.let { r ->
            ReviewState(
                wordEntryId = r.wordEntryId,
                dueAtMs = r.dueAtMs,
                intervalDays = r.intervalDays,
                easeFactor = r.easeFactor,
                repetitions = r.repetitions,
                lapses = r.lapses,
                lastReviewedAtMs = r.lastReviewedAtMs,
                lastRating = ReviewRating.fromRaw(r.lastRating),
                updatedAtMs = r.updatedAtMs
            )
        },
        isFavorite = favorite != null
    )
}

class VocabularyRepositoryImpl(
    private val vocabularyDao: VocabularyDao,
    private val collectionDao: CollectionDao
) : VocabularyRepository {

    override fun observeWordEntries(query: String?): Flow<List<WordEntry>> {
        val clean = query?.trim().orEmpty()
        val source = if (clean.isEmpty()) {
            vocabularyDao.observeAllActiveWordEntries()
        } else {
            vocabularyDao.searchActiveWordEntries(clean.lowercase())
        }
        return source.map { list -> list.map { it.toDomain() } }
    }

    override suspend fun getWordEntry(id: String): WordEntry? =
        vocabularyDao.getWordEntryById(id)?.toDomain()

    override suspend fun getAllActiveEntries(): List<WordEntry> =
        vocabularyDao.getAllActiveWordEntriesOnce().map { it.toDomain() }

    override suspend fun getWordEntriesByIds(ids: List<String>): List<WordEntry> {
        if (ids.isEmpty()) return emptyList()
        val byId = getAllActiveEntries().associateBy { it.id }
        return ids.mapNotNull { byId[it] }
    }

    override suspend fun getJourneyUnitCohortEntries(
        trackId: String,
        cefr: String,
        unitSize: Int
    ): List<WordEntry> {
        val all = getAllActiveEntries()
        val cleanTrack = trackId.ifBlank { VocabCourseCatalog.DEFAULT_TRACK_ID }
        val trackFiltered = all.filter { it.matchesCourseTrack(cleanTrack) }.ifEmpty { all }
        val cefrUpper = cefr.uppercase().trim()
        val cefrFiltered = trackFiltered.filter {
            it.cefrLevel.equals(cefrUpper, ignoreCase = true)
        }.ifEmpty { trackFiltered }

        val hintOrder = GamificationEngine.unitKeyWordHints(cefrUpper)
            .mapIndexed { i, w -> w.lowercase() to i }
            .toMap()

        // Deterministic cohort selection: hint keywords first, then stable lemma ordering
        return cefrFiltered.sortedWith(
            compareBy<WordEntry> { hintOrder[it.normalizedLemma] ?: Int.MAX_VALUE }
                .thenBy { it.normalizedLemma }
                .thenBy { it.id }
        ).take(unitSize.coerceAtLeast(1))
    }

    override suspend fun getLeechWordEntries(trackId: String, limit: Int): List<WordEntry> {
        val all = getAllActiveEntries()
        val cleanTrack = trackId.ifBlank { VocabCourseCatalog.DEFAULT_TRACK_ID }
        val scoped = all.filter { it.matchesCourseTrack(cleanTrack) }.ifEmpty { all }
        val leeches = scoped.filter { entry ->
            val st = entry.reviewState
            st != null && (st.lapses > 0 || st.easeFactor < 2.2)
        }.sortedWith(
            compareByDescending<WordEntry> { it.reviewState?.lapses ?: 0 }
                .thenBy { it.reviewState?.easeFactor ?: 2.5 }
        )
        return (if (leeches.isNotEmpty()) leeches else scoped.filter { it.reviewState != null })
            .take(limit.coerceAtLeast(1))
    }

    override suspend fun getUpcomingReviewEntries(trackId: String, nowMs: Long, limit: Int): List<WordEntry> {
        val all = getAllActiveEntries()
        val cleanTrack = trackId.ifBlank { VocabCourseCatalog.DEFAULT_TRACK_ID }
        val scoped = all.filter { it.matchesCourseTrack(cleanTrack) }.ifEmpty { all }
        return scoped.filter { entry ->
            val st = entry.reviewState
            st != null && st.dueAtMs > nowMs
        }.sortedBy { it.reviewState?.dueAtMs ?: Long.MAX_VALUE }
            .take(limit.coerceAtLeast(1))
    }

    override suspend fun getSessionWordEntries(filter: SessionFilter): List<WordEntry> {
        val all = getAllActiveEntries()
        val collectionWordIds = if (filter.collectionId != null) {
            collectionDao.getAllCollectionItemsOnce()
                .filter { it.collectionId == filter.collectionId }
                .map { it.wordEntryId }
                .toSet()
        } else {
            null
        }

        val cefrFilter = filter.effectiveCefrLevels
        val posFilter = filter.effectivePartsOfSpeech
        val wordbookFilter = filter.effectiveWordbooks

        val filtered = all.filter { entry ->
            val matchCefr = cefrFilter.isEmpty() ||
                (entry.cefrLevel != null && cefrFilter.any { it.equals(entry.cefrLevel, ignoreCase = true) })
            val matchPos = posFilter.isEmpty() || entry.partOfSpeech in posFilter
            val matchBook = wordbookFilter.isEmpty() || wordbookFilter.any { entry.matchesWordbook(it) }
            val matchFav = !filter.favoritesOnly || entry.isFavorite
            val matchCol = collectionWordIds == null || entry.id in collectionWordIds
            matchCefr && matchPos && matchBook && matchFav && matchCol
        }

        val ordered = if (filter.unlearnedFirst) {
            filtered.sortedWith(
                compareBy<WordEntry> { it.reviewState != null }
                    .thenBy { it.reviewState?.dueAtMs ?: 0L }
                    .thenBy { it.normalizedLemma }
            )
        } else {
            filtered.shuffled()
        }
        return ordered.take(filter.sessionSize.coerceAtLeast(1))
    }

    override suspend fun toggleFavorite(wordEntryId: String): Boolean {
        val exists = collectionDao.isFavorite(wordEntryId)
        return if (exists) {
            collectionDao.deleteFavorite(wordEntryId)
            false
        } else {
            collectionDao.insertFavorite(FavoriteEntity(wordEntryId, System.currentTimeMillis()))
            true
        }
    }
}

class ReviewRepositoryImpl(
    private val db: AppDatabase,
    private val reviewDao: ReviewDao,
    private val gamificationRepository: GamificationRepositoryImpl,
    private val settingsStore: SettingsDataStore
) : ReviewRepository {

    override fun observeDueReviews(nowMs: Long): Flow<List<WordEntry>> =
        reviewDao.observeDueWordEntries(nowMs).map { list -> list.map { it.toDomain() } }

    override fun observeDueCount(nowMs: Long): Flow<Int> =
        reviewDao.observeDueCount(nowMs)

    override suspend fun submitRating(
        wordEntryId: String,
        rating: ReviewRating,
        reviewedAtMs: Long
    ) {
        val targetRetention = settingsStore.settingsFlow.first().srsTargetRetention.toDouble()
        db.withTransaction {
            val currentEntity = reviewDao.getReviewState(wordEntryId)
            val currentDomain = currentEntity?.let {
                ReviewState(
                    wordEntryId = it.wordEntryId,
                    dueAtMs = it.dueAtMs,
                    intervalDays = it.intervalDays,
                    easeFactor = it.easeFactor,
                    repetitions = it.repetitions,
                    lapses = it.lapses,
                    lastReviewedAtMs = it.lastReviewedAtMs,
                    lastRating = ReviewRating.fromRaw(it.lastRating),
                    updatedAtMs = it.updatedAtMs
                )
            }
            val next = SrsScheduler.scheduleNext(
                wordEntryId = wordEntryId,
                current = currentDomain,
                rating = rating,
                nowMs = reviewedAtMs,
                targetRetention = targetRetention
            )
            reviewDao.upsertReviewState(
                ReviewStateEntity(
                    wordEntryId = next.wordEntryId,
                    dueAtMs = next.dueAtMs,
                    intervalDays = next.intervalDays,
                    easeFactor = next.easeFactor,
                    repetitions = next.repetitions,
                    lapses = next.lapses,
                    lastReviewedAtMs = next.lastReviewedAtMs,
                    lastRating = next.lastRating?.name,
                    updatedAtMs = next.updatedAtMs
                )
            )
        }
        gamificationRepository.recordSrsRatingInternal(wordEntryId, rating)
    }
}

class GamificationRepositoryImpl(
    private val db: AppDatabase,
    private val progressDao: PlayerProgressDao,
    private val vocabularyDao: VocabularyDao,
    private val reviewDao: ReviewDao,
    private val collectionDao: CollectionDao,
    private val settingsDataStore: SettingsDataStore
) : GamificationRepository {

    private val rewardValidator by lazy { RewardValidationService(db.economyAndCosmeticDao()) }

    private fun todayIso(): String = RewardConfig.currentBangkokDate()

    override suspend fun ensureLocalProfile() {
        db.withTransaction {
            if (progressDao.getProfileOnce() == null) {
                progressDao.upsertProfile(
                    PlayerProfileEntity(
                        id = "local_player",
                        displayName = "Word Explorer",
                        createdAtMs = System.currentTimeMillis(),
                        totalXp = 0,
                        level = 1,
                        currentStreak = 0,
                        longestStreak = 0,
                        lastActiveDate = null,
                        dailyGoalCards = 10,
                        coins = 0,
                        lastDailyRewardDate = null,
                        equippedTitleId = "🌱 ผู้เริ่มผลิบาน",
                        activeMascotPose = "HAPPY"
                    )
                )
            }
            ensureTodayQuests(todayIso())
        }
    }

    private suspend fun ensureTodayQuests(today: String): List<QuestProgressEntity> {
        val existing = progressDao.getQuestsForDateOnce(today)
        if (existing.isNotEmpty()) return existing

        val economyDao = db.economyAndCosmeticDao()
        val recentHistory = economyDao.getRecentMissionsOnce()
        val yesterdayDate = RewardConfig.previousBangkokDate()
        val yesterdayIds = recentHistory.filter { it.cycleDate == yesterdayDate }.map { it.templateId }.toSet()
        val recentIds = recentHistory.take(16).map { it.templateId }.toSet()
        val learnedCount = reviewDao.getAllReviewStates().size
        val nowMs = System.currentTimeMillis()
        val dueCount = reviewDao.getAllReviewStates().count { it.dueAtMs <= nowMs }
        val lastActive = progressDao.getProfileOnce()?.lastActiveDate

        val generated = DailyMissionGenerator.generateDailyMissions(
            DailyMissionGenerator.PlayerMissionContext(
                learnedCount = learnedCount,
                dueReviewsCount = dueCount,
                lastActiveDate = lastActive,
                todayDate = today,
                yesterdayMissionIds = yesterdayIds,
                recentMissionIds = recentIds
            )
        )
        val created = generated.map {
            QuestProgressEntity(
                questId = it.questId,
                cycleDate = it.cycleDate,
                title = it.title,
                description = it.description,
                targetCount = it.targetCount,
                currentCount = it.currentCount,
                xpReward = it.xpReward,
                isClaimed = it.isClaimed,
                coinReward = it.coinReward
            )
        }
        progressDao.upsertQuests(created)

        val historyRows = generated.map { q ->
            val tpl = DailyMissionGenerator.allTemplates.firstOrNull { it.templateId == q.questId }
            PlayerMissionHistoryEntity(
                missionRecordId = "${today}_${q.questId}",
                templateId = q.questId,
                cycleDate = today,
                titleTh = tpl?.titleTh ?: q.title,
                titleEn = tpl?.titleEn ?: q.title,
                difficulty = q.difficulty.name,
                category = tpl?.category ?: "GENERAL",
                targetCount = q.targetCount,
                completedCount = 0,
                xpReward = q.xpReward,
                coinReward = q.coinReward,
                claimedAtMs = null
            )
        }
        economyDao.upsertMissionHistory(historyRows)
        return created
    }

    override fun observePlayerProfile(): Flow<PlayerProfile> =
        progressDao.observeProfile().map { entity ->
            val p = entity ?: PlayerProfileEntity(
                id = "local_player",
                displayName = "Word Explorer",
                createdAtMs = System.currentTimeMillis(),
                totalXp = 0,
                level = 1,
                currentStreak = 0,
                longestStreak = 0,
                lastActiveDate = null,
                dailyGoalCards = 10,
                coins = 0,
                lastDailyRewardDate = null
            )
            PlayerProfile(
                id = p.id,
                displayName = p.displayName,
                createdAtMs = p.createdAtMs,
                totalXp = p.totalXp,
                level = p.level,
                currentStreak = p.currentStreak,
                longestStreak = p.longestStreak,
                lastActiveDate = p.lastActiveDate,
                dailyGoalCards = p.dailyGoalCards,
                coins = p.coins,
                lastDailyRewardDate = p.lastDailyRewardDate,
                equippedTitleId = p.equippedTitleId,
                activeMascotPose = p.activeMascotPose
            )
        }

    override fun observeDailyRewardStatus(): Flow<DailyRewardStatus> = combine(
        observePlayerProfile(),
        settingsDataStore.dailyRewardCycleFlow
    ) { profile, cycleDay ->
        val today = todayIso()
        val claimedToday = profile.lastDailyRewardDate == today
        val (xp, coins) = GamificationEngine.dailyRewardForCycleDay(cycleDay)
        DailyRewardStatus(
            todayDate = today,
            isClaimedToday = claimedToday,
            currentDayCycle = cycleDay,
            xpReward = xp,
            coinReward = coins
        )
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observeDailyQuests(): Flow<List<QuestProgress>> {
        val todayFlow = flow { emit(todayIso()) }
        return todayFlow.flatMapLatest { today ->
            ensureTodayQuests(today)
            progressDao.observeQuestsForDate(today).map { list ->
                list.map { q ->
                    val tpl = DailyMissionGenerator.allTemplates.firstOrNull { it.templateId == q.questId }
                    QuestProgress(
                        questId = q.questId,
                        cycleDate = q.cycleDate,
                        title = q.title,
                        description = q.description,
                        targetCount = q.targetCount,
                        currentCount = q.currentCount,
                        xpReward = q.xpReward,
                        coinReward = q.coinReward,
                        difficulty = tpl?.difficulty ?: GamificationEngine.questDifficultyFor(q.questId),
                        isClaimed = q.isClaimed
                    )
                }
            }
        }
    }

    override fun observeAchievements(): Flow<List<Achievement>> = combine(
        progressDao.observeUnlockedAchievements(),
        observePlayerProfile(),
        vocabularyDao.observeAllActiveWordEntries(),
        collectionDao.observeFavorites(),
        collectionDao.observeCollections(),
        progressDao.observeRecentDailyActivity()
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val unlocked = values[0] as List<UnlockedAchievementEntity>
        val profile = values[1] as PlayerProfile
        @Suppress("UNCHECKED_CAST")
        val entries = values[2] as List<WordEntryWithRelations>
        @Suppress("UNCHECKED_CAST")
        val favorites = values[3] as List<FavoriteEntity>
        @Suppress("UNCHECKED_CAST")
        val collections = values[4] as List<CollectionEntity>
        @Suppress("UNCHECKED_CAST")
        val activities = values[5] as List<DailyActivityEntity>

        val allEvents = progressDao.getAllProgressEventsOnce()
        val allQuests = progressDao.getAllQuestsOnce()
        val soundProgress = db.soundAcademyDao().getAllLessonProgressOnce()
        val passedSoundExercises = db.soundAcademyDao().countPassedDistinctExercisesOnce()
        val metrics = computeAchievementMetrics(
            profile = profile,
            entries = entries,
            favoritesCount = favorites.size,
            customDecksCount = collections.size,
            activities = activities,
            allEvents = allEvents,
            claimedQuestsCount = allQuests.count { it.isClaimed },
            soundProgress = soundProgress,
            passedSoundExercises = passedSoundExercises
        )
        val map = unlocked.associate { it.achievementId to it.unlockedAtMs }
        GamificationEngine.buildAchievementsList(map, metrics)
    }

    override fun observePersonalStats(): Flow<PersonalStats> {
        val currentYear = runCatching { LocalDate.parse(todayIso()).year }.getOrDefault(LocalDate.now().year)
        val coreStatsFlow = combine(
            vocabularyDao.observeAllActiveWordEntries(),
            collectionDao.observeFavorites(),
            progressDao.observeRecentDailyActivity(),
            progressDao.observeRecentProgressEvents()
        ) { entries, favorites, activities, events ->
            arrayOf(entries, favorites, activities, events)
        }
        return combine(
            coreStatsFlow,
            progressDao.observeJourneyNodeProgress(),
            progressDao.observeMonthlyBadges(currentYear),
            settingsDataStore.settingsFlow
        ) { core, journeyRows, badgeRows, settings ->
            @Suppress("UNCHECKED_CAST")
            val entries = core[0] as List<WordEntryWithRelations>
            @Suppress("UNCHECKED_CAST")
            val favorites = core[1] as List<FavoriteEntity>
            @Suppress("UNCHECKED_CAST")
            val activities = core[2] as List<DailyActivityEntity>
            @Suppress("UNCHECKED_CAST")
            val events = core[3] as List<ProgressEventEntity>

            val activeTrackId = settings.activeCourseTrackId
            val activeTrack = com.example.domain.model.VocabCourseCatalog.findById(activeTrackId)
            val targetSchemes: Set<String> = activeTrack.wordbookId?.let { bookId ->
                WordbookCatalog.findById(bookId)?.schemes?.map { it.code }?.toSet()
                    ?: setOf(bookId)
            }.orEmpty()

            val now = System.currentTimeMillis()
            val learnedCount = entries.count { it.reviewState != null }
            val dueCount = entries.count { it.reviewState != null && it.reviewState.dueAtMs <= now }
            val totalReviews = entries.sumOf { (it.reviewState?.repetitions ?: 0) + (it.reviewState?.lapses ?: 0) }
            val quizCorrect = activities.sumOf { it.quizCorrect }
            val quizTotal = activities.sumOf { it.quizTotal }
            val accuracy = if (quizTotal > 0) ((quizCorrect * 100) / quizTotal) else 0

            val cefrLevels = listOf("A1", "A2", "B1", "B2", "C1", "C2")
            val cefrMap = cefrLevels.associateWith { level ->
                val matching = entries.filter { we ->
                    we.classifications.any {
                        it.scheme == "cefr" &&
                            it.verificationStatus == "verified" &&
                            it.value.equals(level, ignoreCase = true)
                    }
                }
                val learnedInLevel = matching.count { it.reviewState != null }
                learnedInLevel to matching.size
            }

            val trackEntries = if (targetSchemes.isEmpty()) {
                entries
            } else {
                entries.filter { we ->
                    we.classifications.any {
                        it.verificationStatus == "verified" && it.scheme in targetSchemes
                    }
                }
            }
            val trackCefrMap = if (targetSchemes.isEmpty()) {
                cefrMap
            } else {
                cefrLevels.associateWith { level ->
                    val matching = trackEntries.filter { we ->
                        we.classifications.any {
                            it.scheme == "cefr" &&
                                it.verificationStatus == "verified" &&
                                it.value.equals(level, ignoreCase = true)
                        }
                    }
                    val learnedInLevel = matching.count { it.reviewState != null }
                    learnedInLevel to matching.size
                }
            }

            val today = LocalDate.parse(todayIso())
            val todayIsoStr = today.toString()
            val actMap = activities.associateBy { it.activityDate }
            val last7 = (6 downTo 0).map { offset ->
                val d = today.minusDays(offset.toLong()).toString()
                val found = actMap[d]
                DailyActivity(
                    activityDate = d,
                    studyDurationMs = found?.studyDurationMs ?: 0L,
                    entriesReviewed = found?.entriesReviewed ?: 0,
                    quizCorrect = found?.quizCorrect ?: 0,
                    quizTotal = found?.quizTotal ?: 0,
                    xpEarned = found?.xpEarned ?: 0
                )
            }

            val recentEvents = events.mapNotNull { e ->
                val type = ProgressEventType.entries.firstOrNull { it.name == e.eventType } ?: return@mapNotNull null
                ProgressEvent(
                    id = e.id,
                    eventType = type,
                    xpDelta = e.xpDelta,
                    wordEntryId = e.wordEntryId,
                    createdAtMs = e.createdAtMs
                )
            }

            val journeys = GamificationEngine.buildLearningJourneyRealms(
                cefrBreakdown = cefrMap,
                overallQuizAccuracyPercent = accuracy
            )
            val storedNodeMap = journeyRows
                .filter { row ->
                    val rowTrack = row.courseTrackId.ifBlank { GamificationEngine.trackIdFromJourneyNodeId(row.nodeId) }
                    rowTrack == activeTrackId
                }
                .associate { row ->
                    row.nodeId to GamificationEngine.StoredJourneyNodeProgress(
                        nodeId = row.nodeId,
                        status = row.status,
                        starsEarned = row.starsEarned,
                        bestScorePercent = row.bestScorePercent,
                        completionsCount = row.completionsCount,
                        chestClaimed = row.chestClaimed
                    )
                }
            val journeyUnits = GamificationEngine.buildJourneyUnits(
                cefrBreakdown = trackCefrMap,
                storedProgress = storedNodeMap,
                trackId = activeTrackId
            )
            val storedBadgeMap = badgeRows.associate { b ->
                b.badgeId to GamificationEngine.StoredMonthlyBadge(
                    badgeId = b.badgeId,
                    year = b.year,
                    month = b.month,
                    xpProgress = b.xpProgress,
                    xpTarget = b.xpTarget,
                    lessonsCompleted = b.lessonsCompleted,
                    lessonsTarget = b.lessonsTarget,
                    isUnlocked = b.isUnlocked,
                    unlockedAtMs = b.unlockedAtMs
                )
            }
            val monthlyBadges = GamificationEngine.buildMonthlyBadges(
                year = currentYear,
                storedBadges = storedBadgeMap
            )

            PersonalStats(
                totalWordsInstalled = entries.size,
                learnedWordsCount = learnedCount,
                dueReviewsCount = dueCount,
                favoritesCount = favorites.size,
                totalReviewsCompleted = totalReviews,
                quizAccuracyPercent = accuracy,
                cefrBreakdown = cefrMap,
                recentSevenDays = last7,
                recentXpHistory = recentEvents,
                activeDates = activities.filter { it.xpEarned > 0 || it.entriesReviewed > 0 }.map { it.activityDate }.toSet(),
                journeys = journeys,
                todayLearnedCount = actMap[todayIsoStr]?.entriesReviewed ?: 0,
                journeyUnits = journeyUnits,
                monthlyBadges = monthlyBadges
            )
        }
    }

    override suspend fun recordFlashcardPick(wordEntryId: String) {
        val outcome = db.withTransaction {
            rewardValidator.validateAndRecordRegularActivity(
                eventId = "fc_${UUID.randomUUID()}",
                activityType = "FLASHCARD_LEARN",
                sourceId = wordEntryId,
                baseXp = RewardConfig.XP_FLASHCARD_LEARN,
                baseCoins = RewardConfig.COIN_FLASHCARD_LEARN
            )
        }
        awardProgress(
            eventType = ProgressEventType.FLASHCARD_PICK_LEARN,
            xpDelta = outcome.xpAwarded,
            coinsDelta = outcome.coinsAwarded,
            wordEntryId = wordEntryId,
            activityMetricKey = "PICK_CARDS",
            reviewedDelta = 1
        )
    }

    suspend fun recordSrsRatingInternal(wordEntryId: String, rating: ReviewRating) {
        val baseXp = when (rating) {
            ReviewRating.AGAIN -> RewardConfig.XP_SRS_AGAIN
            ReviewRating.HARD -> RewardConfig.XP_SRS_HARD
            ReviewRating.GOOD -> RewardConfig.XP_SRS_GOOD
            ReviewRating.EASY -> RewardConfig.XP_SRS_EASY
        }
        val baseCoins = if (rating == ReviewRating.AGAIN) 1 else RewardConfig.COIN_SRS_REVIEW
        val outcome = db.withTransaction {
            rewardValidator.validateAndRecordRegularActivity(
                eventId = "srs_${UUID.randomUUID()}",
                activityType = "SRS_REVIEW",
                sourceId = wordEntryId,
                baseXp = baseXp,
                baseCoins = baseCoins
            )
        }
        awardProgress(
            eventType = ProgressEventType.SRS_REVIEW,
            xpDelta = outcome.xpAwarded,
            coinsDelta = outcome.coinsAwarded,
            wordEntryId = wordEntryId,
            activityMetricKey = "SRS_REVIEW",
            reviewedDelta = 1
        )
    }

    override suspend fun recordQuizAnswer(wordEntryId: String, isCorrect: Boolean) {
        val baseXp = if (isCorrect) RewardConfig.XP_QUIZ_CORRECT else RewardConfig.XP_QUIZ_INCORRECT
        val baseCoins = if (isCorrect) RewardConfig.COIN_QUIZ_CORRECT else 0
        val outcome = db.withTransaction {
            rewardValidator.validateAndRecordRegularActivity(
                eventId = "quiz_${UUID.randomUUID()}",
                activityType = "QUIZ_ANSWER",
                sourceId = wordEntryId,
                baseXp = baseXp,
                baseCoins = baseCoins
            )
        }
        awardProgress(
            eventType = ProgressEventType.QUIZ_CORRECT,
            xpDelta = outcome.xpAwarded,
            coinsDelta = outcome.coinsAwarded,
            wordEntryId = wordEntryId,
            activityMetricKey = if (isCorrect) "QUIZ_ANSWER" else null,
            quizCorrectDelta = if (isCorrect) 1 else 0,
            quizTotalDelta = 1
        )
    }

    override suspend fun recordQuizSessionComplete(
        correctCount: Int,
        totalCount: Int,
        durationMs: Long
    ) {
        val perfect = totalCount > 0 && correctCount == totalCount
        val bonusXp = if (perfect) RewardConfig.XP_QUIZ_SESSION_PERFECT_BONUS else RewardConfig.XP_QUIZ_SESSION_COMPLETE
        val bonusCoins = if (perfect) RewardConfig.COIN_QUIZ_SESSION_PERFECT else RewardConfig.COIN_QUIZ_SESSION_COMPLETE
        db.withTransaction {
            rewardValidator.recordBonusOrSpendEvent(
                eventType = "QUIZ_SESSION",
                activityType = "QUIZ_SESSION",
                sourceId = if (perfect) "quiz_perfect" else "quiz_complete",
                xpDelta = bonusXp,
                coinDelta = bonusCoins,
                reason = if (perfect) "ควิซคะแนนเต็ม 100%" else "จบโหมดควิซ"
            )
        }
        awardProgress(
            eventType = ProgressEventType.QUIZ_COMPLETE,
            xpDelta = bonusXp,
            coinsDelta = bonusCoins,
            wordEntryId = null,
            activityMetricKey = if (perfect) "QUIZ_PERFECT" else "QUIZ_SESSION",
            durationDeltaMs = durationMs
        )
    }

    override suspend fun recordPronunciationPractice(wordEntryId: String) {
        val outcome = db.withTransaction {
            rewardValidator.validateAndRecordRegularActivity(
                eventId = "pron_${UUID.randomUUID()}",
                activityType = "PRONUNCIATION",
                sourceId = wordEntryId,
                baseXp = RewardConfig.XP_PRONUNCIATION,
                baseCoins = RewardConfig.COIN_PRONUNCIATION
            )
        }
        awardProgress(
            eventType = ProgressEventType.PRONUNCIATION_PRACTICE,
            xpDelta = outcome.xpAwarded,
            coinsDelta = outcome.coinsAwarded,
            wordEntryId = wordEntryId,
            activityMetricKey = "PRONUNCIATION",
            reviewedDelta = 1
        )
    }

    override suspend fun recordSoundAcademyMilestone(
        eventId: String,
        eventType: ProgressEventType,
        sourceId: String,
        xpDelta: Int,
        coinDelta: Int,
        reason: String
    ): Boolean {
        var shouldAward = false
        db.withTransaction {
            val alreadyExists = db.economyAndCosmeticDao().hasLedgerEvent(eventId)
            if (!alreadyExists) {
                rewardValidator.recordBonusOrSpendEvent(
                    eventId = eventId,
                    eventType = eventType.name,
                    activityType = "SOUND_ACADEMY",
                    sourceId = sourceId,
                    xpDelta = xpDelta,
                    coinDelta = coinDelta,
                    reason = reason
                )
                shouldAward = true
            }
        }
        if (shouldAward) {
            awardProgress(
                eventType = eventType,
                xpDelta = xpDelta,
                coinsDelta = coinDelta,
                wordEntryId = null,
                activityMetricKey = "SOUND_ACADEMY",
                reviewedDelta = if (eventType == ProgressEventType.SOUND_ACADEMY_LESSON) 1 else 0
            )
        } else {
            evaluateSoundAcademyAchievementsOnly()
        }
        return shouldAward
    }

    private suspend fun evaluateSoundAcademyAchievementsOnly() {
        val now = System.currentTimeMillis()
        db.withTransaction {
            val profileEntity = progressDao.getProfileOnce() ?: return@withTransaction
            val alreadyUnlocked = progressDao.getUnlockedAchievementsOnce().map { it.achievementId }.toSet()
            val allEntries = vocabularyDao.getAllActiveWordEntriesOnce()
            val favCount = collectionDao.getFavoritesOnce().size
            val decksCount = collectionDao.getCollectionsOnce().size
            val allActivities = progressDao.getAllDailyActivityOnce()
            val allEvents = progressDao.getAllProgressEventsOnce()
            val claimedCount = progressDao.getAllQuestsOnce().count { it.isClaimed }
            val soundProgress = db.soundAcademyDao().getAllLessonProgressOnce()
            val passedSoundExercises = db.soundAcademyDao().countPassedDistinctExercisesOnce()
            val domainProfile = PlayerProfile(
                id = profileEntity.id,
                displayName = profileEntity.displayName,
                createdAtMs = profileEntity.createdAtMs,
                totalXp = profileEntity.totalXp,
                level = profileEntity.level,
                currentStreak = profileEntity.currentStreak,
                longestStreak = profileEntity.longestStreak,
                lastActiveDate = profileEntity.lastActiveDate,
                dailyGoalCards = profileEntity.dailyGoalCards,
                coins = profileEntity.coins,
                lastDailyRewardDate = profileEntity.lastDailyRewardDate
            )
            val metrics = computeAchievementMetrics(
                profile = domainProfile,
                entries = allEntries,
                favoritesCount = favCount,
                customDecksCount = decksCount,
                activities = allActivities,
                allEvents = allEvents,
                claimedQuestsCount = claimedCount,
                soundProgress = soundProgress,
                passedSoundExercises = passedSoundExercises
            )
            val newIds = GamificationEngine.evaluateNewAchievementUnlocks(alreadyUnlocked, metrics)
            if (newIds.isNotEmpty()) {
                progressDao.unlockAchievements(newIds.map { UnlockedAchievementEntity(it, now) })
            }
        }
    }

    override suspend fun claimQuestReward(questId: String): Pair<Int, Int> {
        var claimedXp = 0
        var claimedCoins = 0
        val today = todayIso()
        db.withTransaction {
            val quests = ensureTodayQuests(today)
            val target = quests.firstOrNull { it.questId == questId } ?: return@withTransaction
            if (target.currentCount >= target.targetCount && !target.isClaimed) {
                claimedXp = target.xpReward
                claimedCoins = target.coinReward
                progressDao.upsertQuests(listOf(target.copy(isClaimed = true)))
                val history = db.economyAndCosmeticDao().getMissionsForCycle(today)
                    .firstOrNull { it.templateId == questId }
                if (history != null) {
                    db.economyAndCosmeticDao().upsertMissionHistory(
                        listOf(history.copy(completedCount = target.currentCount, claimedAtMs = System.currentTimeMillis()))
                    )
                }
                rewardValidator.recordBonusOrSpendEvent(
                    eventId = "quest_${today}_$questId",
                    eventType = "DAILY_MISSION",
                    activityType = "DAILY_MISSION",
                    sourceId = questId,
                    xpDelta = claimedXp,
                    coinDelta = claimedCoins,
                    reason = "ภารกิจ: ${target.title}"
                )
            }
        }
        if (claimedXp > 0 || claimedCoins > 0) {
            awardProgress(
                eventType = ProgressEventType.QUEST_CLAIM,
                xpDelta = claimedXp,
                coinsDelta = claimedCoins,
                wordEntryId = null,
                activityMetricKey = null
            )
        }
        return claimedXp to claimedCoins
    }

    override suspend fun claimDailyReward(): Pair<Int, Int> {
        val today = todayIso()
        val cycleDay = settingsDataStore.dailyRewardCycleFlow.first()
        var awardedXp = 0
        var awardedCoins = 0
        var shouldAdvance = false

        db.withTransaction {
            val profile = progressDao.getProfileOnce() ?: return@withTransaction
            if (profile.lastDailyRewardDate == today) return@withTransaction
            val (xp, coins) = GamificationEngine.dailyRewardForCycleDay(cycleDay)
            awardedXp = xp
            awardedCoins = coins
            shouldAdvance = true
            progressDao.upsertProfile(profile.copy(lastDailyRewardDate = today))
            rewardValidator.recordBonusOrSpendEvent(
                eventId = "daily_${today}_day$cycleDay",
                eventType = "DAILY_CHECKIN",
                activityType = "DAILY_CHECKIN",
                sourceId = "day_$cycleDay",
                xpDelta = awardedXp,
                coinDelta = awardedCoins,
                reason = "รางวัลประจำวัน วันที่ $cycleDay/7"
            )
        }

        if (shouldAdvance) {
            val nextCycle = if (cycleDay >= 7) 1 else cycleDay + 1
            settingsDataStore.advanceDailyRewardCycle(nextCycle)
            awardProgress(
                eventType = ProgressEventType.DAILY_REWARD,
                xpDelta = awardedXp,
                coinsDelta = awardedCoins,
                wordEntryId = null,
                activityMetricKey = null
            )
        }
        return awardedXp to awardedCoins
    }

    private suspend fun availableCefrsForTrack(trackId: String): Set<String>? {
        val track = com.example.domain.model.VocabCourseCatalog.findById(trackId)
        val bookId = track.wordbookId ?: return null
        val schemes = WordbookCatalog.findById(bookId)?.schemes?.map { it.code }?.toSet() ?: setOf(bookId)
        val entries = vocabularyDao.getAllActiveWordEntriesOnce()
        val cefrs = entries.filter { we ->
            we.classifications.any { it.verificationStatus == "verified" && it.scheme in schemes }
        }.mapNotNull { we ->
            we.classifications.firstOrNull {
                it.scheme == "cefr" && it.verificationStatus == "verified"
            }?.value?.uppercase()
        }.toSet()
        return cefrs.takeIf { it.isNotEmpty() }
    }

    override suspend fun recordJourneyNodeCompletion(nodeId: String, scorePercent: Int): Pair<Int, Int> =
        withContext(NonCancellable) {
            val now = System.currentTimeMillis()
            val trackId = GamificationEngine.trackIdFromJourneyNodeId(nodeId)
            val availableCefrs = availableCefrsForTrack(trackId)
            val orderedIds = GamificationEngine.orderedJourneyNodeIds(trackId, availableCefrs)
            val idx = orderedIds.indexOf(nodeId)
            val clampedScore = scorePercent.coerceIn(0, 100)
            val passed = clampedScore >= 50
            val stars = when {
                clampedScore >= 90 -> 3
                clampedScore >= 75 -> 2
                passed -> 1
                else -> 0
            }
            val status = when {
                stars == 3 -> JourneyNodeStatus.MASTERED
                passed -> JourneyNodeStatus.COMPLETED
                else -> JourneyNodeStatus.AVAILABLE
            }
            val unitCefr = GamificationEngine.unitCefrFromJourneyNodeId(nodeId)
            var xpAward = if (passed) 25 else 5
            var coinAward = if (passed) 15 else 0

            db.withTransaction {
                val existing = progressDao.getJourneyNodeOnce(nodeId)
                val isFirstClear = existing == null || existing.completionsCount == 0
                if (passed && !isFirstClear) {
                    xpAward = 10
                    coinAward = 5
                }
                val resolvedStatus = when {
                    existing?.status == JourneyNodeStatus.MASTERED.name -> JourneyNodeStatus.MASTERED.name
                    existing?.status == JourneyNodeStatus.COMPLETED.name && !passed -> JourneyNodeStatus.COMPLETED.name
                    else -> status.name
                }
                val updated = LearningJourneyNodeProgressEntity(
                    nodeId = nodeId,
                    unitCefr = existing?.unitCefr ?: unitCefr,
                    nodeIndex = existing?.nodeIndex ?: (idx.coerceAtLeast(0) % 6),
                    status = resolvedStatus,
                    starsEarned = maxOf(existing?.starsEarned ?: 0, stars),
                    bestScorePercent = maxOf(existing?.bestScorePercent ?: 0, clampedScore),
                    completionsCount = if (passed) (existing?.completionsCount ?: 0) + 1 else (existing?.completionsCount ?: 0),
                    chestClaimed = existing?.chestClaimed ?: false,
                    updatedAtMs = now,
                    courseTrackId = trackId
                )
                progressDao.upsertJourneyNodeProgress(updated)

                if (passed && idx >= 0 && idx + 1 < orderedIds.size) {
                    val nextId = orderedIds[idx + 1]
                    val nextExisting = progressDao.getJourneyNodeOnce(nextId)
                    if (nextExisting == null || nextExisting.status == JourneyNodeStatus.LOCKED.name) {
                        val nextUnit = GamificationEngine.unitCefrFromJourneyNodeId(nextId)
                        progressDao.upsertJourneyNodeProgress(
                            LearningJourneyNodeProgressEntity(
                                nodeId = nextId,
                                unitCefr = nextUnit,
                                nodeIndex = (idx + 1) % 6,
                                status = JourneyNodeStatus.AVAILABLE.name,
                                updatedAtMs = now,
                                courseTrackId = trackId
                            )
                        )
                    }
                }

                rewardValidator.recordBonusOrSpendEvent(
                    eventId = "node_${nodeId}_${now}_${UUID.randomUUID()}",
                    eventType = "JOURNEY_NODE",
                    activityType = "JOURNEY_NODE",
                    sourceId = nodeId,
                    xpDelta = xpAward,
                    coinDelta = coinAward,
                    reason = if (passed) "ผ่านด่าน $unitCefr ($clampedScore%)" else "ฝึกซ้อมด่าน $unitCefr ($clampedScore%)"
                )
            }

            awardProgress(
                eventType = ProgressEventType.QUIZ_COMPLETE,
                xpDelta = xpAward,
                coinsDelta = coinAward,
                wordEntryId = null,
                activityMetricKey = null,
                lessonIncrement = if (passed) 1 else 0
            )
            xpAward to coinAward
        }

    override suspend fun claimJourneyChest(nodeId: String): Pair<Int, Int> =
        withContext(NonCancellable) {
            val now = System.currentTimeMillis()
            val trackId = GamificationEngine.trackIdFromJourneyNodeId(nodeId)
            val availableCefrs = availableCefrsForTrack(trackId)
            val orderedIds = GamificationEngine.orderedJourneyNodeIds(trackId, availableCefrs)
            val idx = orderedIds.indexOf(nodeId)
            val unitCefr = GamificationEngine.unitCefrFromJourneyNodeId(nodeId)
            val unitIdx = listOf("A1", "A2", "B1", "B2", "C1", "C2").indexOf(unitCefr).coerceAtLeast(0)
            val chestCoins = 40 + unitIdx * 15
            val chestXp = 35 + unitIdx * 10
            var claimedNow = false

            db.withTransaction {
                val existing = progressDao.getJourneyNodeOnce(nodeId)
                val alreadyLedger = db.economyAndCosmeticDao().hasLedgerEvent("chest_$nodeId")
                if (existing?.chestClaimed == true || alreadyLedger) {
                    return@withTransaction
                }
                claimedNow = true
                progressDao.upsertJourneyNodeProgress(
                    LearningJourneyNodeProgressEntity(
                        nodeId = nodeId,
                        unitCefr = unitCefr,
                        nodeIndex = existing?.nodeIndex ?: 3,
                        status = JourneyNodeStatus.COMPLETED.name,
                        starsEarned = 3,
                        bestScorePercent = 100,
                        completionsCount = (existing?.completionsCount ?: 0) + 1,
                        chestClaimed = true,
                        updatedAtMs = now,
                        courseTrackId = trackId
                    )
                )
                if (idx >= 0 && idx + 1 < orderedIds.size) {
                    val nextId = orderedIds[idx + 1]
                    val nextExisting = progressDao.getJourneyNodeOnce(nextId)
                    if (nextExisting == null || nextExisting.status == JourneyNodeStatus.LOCKED.name) {
                        progressDao.upsertJourneyNodeProgress(
                            LearningJourneyNodeProgressEntity(
                                nodeId = nextId,
                                unitCefr = GamificationEngine.unitCefrFromJourneyNodeId(nextId),
                                nodeIndex = (idx + 1) % 6,
                                status = JourneyNodeStatus.AVAILABLE.name,
                                updatedAtMs = now,
                                courseTrackId = trackId
                            )
                        )
                    }
                }
                rewardValidator.recordBonusOrSpendEvent(
                    eventId = "chest_$nodeId",
                    eventType = "JOURNEY_CHEST",
                    activityType = "JOURNEY_CHEST",
                    sourceId = nodeId,
                    xpDelta = chestXp,
                    coinDelta = chestCoins,
                    reason = "เปิดหีบสมบัติประจำบท $unitCefr"
                )
            }

            if (claimedNow) {
                awardProgress(
                    eventType = ProgressEventType.DAILY_REWARD,
                    xpDelta = chestXp,
                    coinsDelta = chestCoins,
                    wordEntryId = null,
                    activityMetricKey = null
                )
                return@withContext chestXp to chestCoins
            }
            0 to 0
        }

    private fun computeAchievementMetrics(
        profile: PlayerProfile,
        entries: List<WordEntryWithRelations>,
        favoritesCount: Int,
        customDecksCount: Int,
        activities: List<DailyActivityEntity>,
        allEvents: List<ProgressEventEntity>,
        claimedQuestsCount: Int,
        soundProgress: List<UserSoundProgressEntity> = emptyList(),
        passedSoundExercises: Int = 0
    ): GamificationEngine.AchievementMetrics {
        val learnedEntries = entries.filter { it.reviewState != null }
        val totalReviews = entries.sumOf { (it.reviewState?.repetitions ?: 0) + (it.reviewState?.lapses ?: 0) }
        val masteredWords = entries.count { (it.reviewState?.repetitions ?: 0) >= 3 && (it.reviewState?.intervalDays ?: 0.0) >= 7.0 }
        val multiPosCount = learnedEntries.groupBy { it.entry.headwordId }.count { it.value.size >= 2 }

        val cefrCounts = mutableMapOf<String, Int>()
        val wordbookCounts = mutableMapOf<String, Int>()
        val posCounts = mutableMapOf<PartOfSpeech, Int>()

        for (item in learnedEntries) {
            val domain = item.toDomain()
            domain.cefrLevel?.uppercase()?.let { lvl ->
                cefrCounts[lvl] = (cefrCounts[lvl] ?: 0) + 1
            }
            for (book in WordbookCatalog.allWordbooks) {
                if (domain.matchesWordbook(book.id)) {
                    wordbookCounts[book.id] = (wordbookCounts[book.id] ?: 0) + 1
                }
            }
            posCounts[domain.partOfSpeech] = (posCounts[domain.partOfSpeech] ?: 0) + 1
        }

        val quizCorrect = activities.sumOf { it.quizCorrect }
        val quizTotal = activities.sumOf { it.quizTotal }
        val quizSessions = allEvents.count { it.eventType == ProgressEventType.QUIZ_COMPLETE.name }
        val perfectQuizzes = allEvents.count {
            it.eventType == ProgressEventType.QUIZ_COMPLETE.name && it.xpDelta >= ProgressEventType.QUIZ_COMPLETE.baseXp
        }
        val pronPracticed = allEvents.count { it.eventType == ProgressEventType.PRONUNCIATION_PRACTICE.name }
        val pickedCards = allEvents.count { it.eventType == ProgressEventType.FLASHCARD_PICK_LEARN.name }

        val completedSoundLessons = soundProgress.filter { it.isCompleted }
        val completedSoundModules = completedSoundLessons
            .groupBy { it.moduleId }
            .filterValues { list -> list.size >= 2 }
            .keys

        return GamificationEngine.AchievementMetrics(
            learnedWordsCount = learnedEntries.size,
            totalReviewsCompleted = totalReviews,
            masteredWordsCount = masteredWords,
            quizCorrectCount = quizCorrect,
            quizTotalCount = quizTotal,
            quizSessionsCompleted = quizSessions,
            perfectQuizzesCompleted = perfectQuizzes,
            pronunciationsPracticed = pronPracticed,
            currentStreak = profile.currentStreak,
            longestStreak = profile.longestStreak,
            favoritesCount = favoritesCount,
            customDecksCount = customDecksCount,
            level = profile.level,
            totalXp = profile.totalXp,
            coins = profile.coins,
            questsClaimedCount = claimedQuestsCount,
            multiPosHeadwordsCount = multiPosCount,
            pickedCardsCount = pickedCards,
            cefrLearnedCounts = cefrCounts,
            wordbookLearnedCounts = wordbookCounts,
            posLearnedCounts = posCounts,
            saCompletedLessonsCount = completedSoundLessons.size,
            saCompletedModulesCount = completedSoundModules.size,
            saPassedExercisesCount = passedSoundExercises,
            saModulesCompletedIds = completedSoundModules
        )
    }

    private suspend fun awardProgress(
        eventType: ProgressEventType,
        xpDelta: Int,
        coinsDelta: Int = 0,
        wordEntryId: String?,
        activityMetricKey: String?,
        reviewedDelta: Int = 0,
        quizCorrectDelta: Int = 0,
        quizTotalDelta: Int = 0,
        durationDeltaMs: Long = 0L,
        lessonIncrement: Int = 0
    ) {
        val now = System.currentTimeMillis()
        val today = todayIso()
        val bangkokLocal = runCatching { LocalDate.parse(today) }.getOrDefault(LocalDate.now())
        val monthBadgeId = "%04d-%02d".format(bangkokLocal.year, bangkokLocal.monthValue)
        val effectiveLessonInc = when {
            lessonIncrement > 0 -> lessonIncrement
            eventType == ProgressEventType.QUIZ_COMPLETE || eventType == ProgressEventType.SOUND_ACADEMY_LESSON -> 1
            else -> 0
        }

        db.withTransaction {
            val currentProfile = progressDao.getProfileOnce() ?: PlayerProfileEntity(
                id = "local_player",
                displayName = "Word Explorer",
                createdAtMs = now,
                totalXp = 0,
                level = 1,
                currentStreak = 0,
                longestStreak = 0,
                lastActiveDate = null,
                dailyGoalCards = 10,
                coins = 0,
                lastDailyRewardDate = null
            )

            val newTotalXp = (currentProfile.totalXp + xpDelta).coerceAtLeast(0)
            val newLevel = GamificationEngine.computeLevelInfo(newTotalXp).level
            val newCoins = (currentProfile.coins + coinsDelta).coerceAtLeast(0)
            val (newStreak, newLongest) = GamificationEngine.updateStreak(
                currentStreak = currentProfile.currentStreak,
                longestStreak = currentProfile.longestStreak,
                lastActiveDate = currentProfile.lastActiveDate,
                todayDate = today
            )

            val updatedProfileEntity = currentProfile.copy(
                totalXp = newTotalXp,
                level = newLevel,
                currentStreak = newStreak,
                longestStreak = newLongest,
                lastActiveDate = today,
                coins = newCoins
            )
            progressDao.upsertProfile(updatedProfileEntity)

            progressDao.insertProgressEvent(
                ProgressEventEntity(
                    id = UUID.randomUUID().toString(),
                    eventType = eventType.name,
                    xpDelta = xpDelta,
                    wordEntryId = wordEntryId,
                    createdAtMs = now
                )
            )

            val existingDaily = progressDao.getDailyActivityOnce(today) ?: DailyActivityEntity(
                activityDate = today,
                studyDurationMs = 0L,
                entriesReviewed = 0,
                quizCorrect = 0,
                quizTotal = 0,
                xpEarned = 0
            )
            progressDao.upsertDailyActivity(
                existingDaily.copy(
                    studyDurationMs = existingDaily.studyDurationMs + durationDeltaMs,
                    entriesReviewed = existingDaily.entriesReviewed + reviewedDelta,
                    quizCorrect = existingDaily.quizCorrect + quizCorrectDelta,
                    quizTotal = existingDaily.quizTotal + quizTotalDelta,
                    xpEarned = existingDaily.xpEarned + xpDelta
                )
            )

            if (xpDelta > 0 || effectiveLessonInc > 0) {
                val existingBadge = progressDao.getMonthlyBadgeOnce(monthBadgeId)
                    ?: MonthlyBadgeProgressEntity(
                        badgeId = monthBadgeId,
                        year = bangkokLocal.year,
                        month = bangkokLocal.monthValue
                    )
                val nextXp = existingBadge.xpProgress + xpDelta.coerceAtLeast(0)
                val nextLessons = existingBadge.lessonsCompleted + effectiveLessonInc
                val nowUnlocked = existingBadge.isUnlocked ||
                    nextXp >= existingBadge.xpTarget ||
                    nextLessons >= existingBadge.lessonsTarget
                progressDao.upsertMonthlyBadge(
                    existingBadge.copy(
                        xpProgress = nextXp,
                        lessonsCompleted = nextLessons,
                        isUnlocked = nowUnlocked,
                        unlockedAtMs = existingBadge.unlockedAtMs ?: if (nowUnlocked) now else null
                    )
                )
            }

            if (activityMetricKey != null) {
                val quests = ensureTodayQuests(today)
                val updatedQuests = quests.mapNotNull { target ->
                    if (target.currentCount < target.targetCount &&
                        DailyMissionGenerator.matchesActivity(target.questId, activityMetricKey)
                    ) {
                        target.copy(currentCount = (target.currentCount + 1).coerceAtMost(target.targetCount))
                    } else null
                }
                if (updatedQuests.isNotEmpty()) {
                    progressDao.upsertQuests(updatedQuests)
                }
            }

            // Evaluate 1,100+ achievements
            val alreadyUnlocked = progressDao.getUnlockedAchievementsOnce().map { it.achievementId }.toSet()
            val allEntries = vocabularyDao.getAllActiveWordEntriesOnce()
            val favCount = collectionDao.getFavoritesOnce().size
            val decksCount = collectionDao.getCollectionsOnce().size
            val allActivities = progressDao.getAllDailyActivityOnce()
            val allEvents = progressDao.getAllProgressEventsOnce()
            val claimedCount = progressDao.getAllQuestsOnce().count { it.isClaimed }
            val soundProgress = db.soundAcademyDao().getAllLessonProgressOnce()
            val passedSoundExercises = db.soundAcademyDao().countPassedDistinctExercisesOnce()

            val domainProfile = PlayerProfile(
                id = updatedProfileEntity.id,
                displayName = updatedProfileEntity.displayName,
                createdAtMs = updatedProfileEntity.createdAtMs,
                totalXp = updatedProfileEntity.totalXp,
                level = updatedProfileEntity.level,
                currentStreak = updatedProfileEntity.currentStreak,
                longestStreak = updatedProfileEntity.longestStreak,
                lastActiveDate = updatedProfileEntity.lastActiveDate,
                dailyGoalCards = updatedProfileEntity.dailyGoalCards,
                coins = updatedProfileEntity.coins,
                lastDailyRewardDate = updatedProfileEntity.lastDailyRewardDate
            )

            val metrics = computeAchievementMetrics(
                profile = domainProfile,
                entries = allEntries,
                favoritesCount = favCount,
                customDecksCount = decksCount,
                activities = allActivities,
                allEvents = allEvents,
                claimedQuestsCount = claimedCount,
                soundProgress = soundProgress,
                passedSoundExercises = passedSoundExercises
            )
            val newIds = GamificationEngine.evaluateNewAchievementUnlocks(alreadyUnlocked, metrics)
            if (newIds.isNotEmpty()) {
                progressDao.unlockAchievements(
                    newIds.map { UnlockedAchievementEntity(it, now) }
                )
            }
        }
    }
}

class CollectionRepositoryImpl(
    private val db: AppDatabase,
    private val collectionDao: CollectionDao
) : CollectionRepository {

    override fun observeCollections(): Flow<List<CollectionGroup>> =
        combine(
            collectionDao.observeCollections(),
            collectionDao.observeAllCollectionItems()
        ) { collections, items ->
            val itemsByCol = items.groupBy { it.collectionId }
            collections.map { c ->
                CollectionGroup(
                    id = c.id,
                    name = c.name,
                    emoji = c.emoji,
                    description = c.description,
                    wordEntryIds = itemsByCol[c.id]?.map { it.wordEntryId } ?: emptyList(),
                    createdAtMs = c.createdAtMs
                )
            }
        }

    override suspend fun createCollection(name: String, emoji: String, description: String): String {
        val id = "col_${UUID.randomUUID()}"
        collectionDao.upsertCollection(
            CollectionEntity(
                id = id,
                name = name.trim().take(60),
                emoji = emoji.trim().ifBlank { "📚" },
                description = description.trim().take(200),
                createdAtMs = System.currentTimeMillis()
            )
        )
        return id
    }

    override suspend fun deleteCollection(collectionId: String) {
        db.withTransaction {
            collectionDao.deleteItemsForCollection(collectionId)
            collectionDao.deleteCollection(collectionId)
        }
    }

    override suspend fun addWordToCollection(collectionId: String, wordEntryId: String) {
        collectionDao.insertCollectionItem(
            CollectionItemEntity(collectionId, wordEntryId, System.currentTimeMillis())
        )
    }

    override suspend fun removeWordFromCollection(collectionId: String, wordEntryId: String) {
        collectionDao.removeCollectionItem(collectionId, wordEntryId)
    }
}

class DatasetRepositoryImpl(
    private val context: Context,
    private val db: AppDatabase,
    private val vocabularyDao: VocabularyDao,
    private val datasetDao: DatasetDao,
    private val remoteService: SupabaseContentService,
    private val settingsStore: SettingsDataStore? = null
) : DatasetRepository {

    private val installMutex = Mutex()

    private val _updateState = MutableStateFlow<UpdateCheckState>(UpdateCheckState.Idle)
    override val updateState: StateFlow<UpdateCheckState> = _updateState.asStateFlow()

    private val _hasUpdateAvailable = MutableStateFlow(false)
    override val hasUpdateAvailable: StateFlow<Boolean> = _hasUpdateAvailable.asStateFlow()

    @Volatile
    private var hasCheckedOnAppLaunch = false

    override fun observeInstalledDataset(): Flow<InstalledDataset?> =
        datasetDao.observeInstalledDataset().map { e ->
            e?.let {
                InstalledDataset(
                    version = it.version,
                    schemaVersion = it.schemaVersion,
                    checksumSha256 = it.checksumSha256,
                    packageSizeBytes = it.packageSizeBytes,
                    installedAtMs = it.installedAtMs,
                    releaseNotes = it.releaseNotesJoined.split("\n").filter { line -> line.isNotBlank() },
                    entryCount = it.entryCount,
                    isBundledStarter = it.isBundledStarter,
                    releaseId = it.releaseId,
                    contentRevision = it.contentRevision
                )
            }
        }

    override suspend fun ensureStarterDatasetInstalled() = withContext(Dispatchers.IO) {
        installMutex.withLock {
            val targetVersion = "2.1.0"
            val targetChecksum = "bundled-starter-v2.1-bilingual-th"
            val existing = datasetDao.getInstalledDatasetOnce()
            val activeCount = vocabularyDao.getActiveEntryCount()
            val needsStarterUpgrade = existing != null &&
                existing.isBundledStarter &&
                existing.checksumSha256 != targetChecksum
            if (existing != null && activeCount > 0 && !needsStarterUpgrade) return@withLock

            val bundle = StarterVocabularyData.buildStarterBundle(context)
            db.withTransaction {
                vocabularyDao.activateDatasetPackage(
                    entries = bundle.entries,
                    meanings = bundle.meanings,
                    examples = bundle.examples,
                    pronunciations = bundle.pronunciations,
                    classifications = bundle.classifications,
                    installedDataset = InstalledDatasetEntity(
                        id = "active",
                        version = targetVersion,
                        schemaVersion = 2,
                        checksumSha256 = targetChecksum,
                        packageSizeBytes = 0L,
                        installedAtMs = System.currentTimeMillis(),
                        releaseNotesJoined = "100% Thai-bilingual vocabulary across CEFR A1–C2 and 15 study wordbooks",
                        entryCount = bundle.entries.size,
                        isBundledStarter = true,
                        releaseId = null,
                        contentRevision = 0L
                    ),
                    datasetDao = datasetDao
                )
            }
        }
    }

    override suspend fun checkForUpdatesOnLaunchIfNeeded(isNetworkAvailable: Boolean) {
        if (!isNetworkAvailable || hasCheckedOnAppLaunch) return
        hasCheckedOnAppLaunch = true
        checkForUpdates()
    }

    companion object {
        fun isRemoteDatasetUpdateAvailable(
            installed: InstalledDatasetEntity?,
            manifest: DatasetManifest,
            remoteCount: Int,
            activeCount: Int
        ): Boolean {
            if (installed == null) return true
            val effectiveRemoteCount = maxOf(remoteCount, manifest.entryCount)
            // Prevent accidental downgrade when server revision is strictly older
            if (manifest.contentRevision > 0L && installed.contentRevision > 0L) {
                if (manifest.contentRevision < installed.contentRevision) {
                    return false
                }
                if (manifest.contentRevision > installed.contentRevision) {
                    return true
                }
            }
            if (!manifest.releaseId.isNullOrBlank() && installed.releaseId != manifest.releaseId) {
                if (installed.releaseId.isNullOrBlank()) return true
                // Only treat distinct releaseId as update if revision isn't lower
                return manifest.contentRevision >= installed.contentRevision
            }
            if (manifest.contentRevision == 0L && DatasetValidator.isNewerVersion(manifest.datasetVersion, installed.version)) {
                return true
            }
            return effectiveRemoteCount > activeCount
        }
    }

    override suspend fun checkForUpdates(): UpdateCheckState {
        _updateState.value = UpdateCheckState.Checking
        val installedEntity = datasetDao.getInstalledDatasetOnce()
        val installedVer = installedEntity?.version ?: "2.1.0"
        val activeCount = vocabularyDao.getActiveEntryCount()

        if (!remoteService.isConfigured()) {
            _hasUpdateAvailable.value = false
            val state = UpdateCheckState.Error(
                message = "ยังไม่ได้ตั้งค่าเซิร์ฟเวอร์อัปเดต (กำลังใช้คลังคำศัพท์ในเครื่อง $activeCount คำ)",
                isOfflineOrUnconfigured = true
            )
            _updateState.value = state
            return state
        }

        val manifestResult = remoteService.fetchPublishedManifest()
        val remoteCountResult = remoteService.fetchPublishedWordEntryCount()
        val remoteCount = remoteCountResult.getOrNull() ?: 0

        val manifest = manifestResult.getOrElse { err ->
            _hasUpdateAvailable.value = false
            val state = UpdateCheckState.Error(
                message = "ตรวจสอบเซิร์ฟเวอร์ไม่สำเร็จ: ${err.message ?: "Unable to reach update server"}",
                isOfflineOrUnconfigured = true
            )
            _updateState.value = state
            return state
        }

        val effectiveRemoteCount = maxOf(remoteCount, manifest.entryCount)
        val hasUpdate = isRemoteDatasetUpdateAvailable(
            installed = installedEntity,
            manifest = manifest,
            remoteCount = remoteCount,
            activeCount = activeCount
        )

        val nextState = if (hasUpdate) {
            _hasUpdateAvailable.value = true
            UpdateCheckState.UpdateAvailable(
                manifest = manifest,
                isCompatible = true,
                compatibilityMessage = null,
                remoteEntryCount = effectiveRemoteCount
            )
        } else {
            _hasUpdateAvailable.value = false
            UpdateCheckState.UpToDate(installedVer, activeCount)
        }

        _updateState.value = nextState
        return nextState
    }

    override suspend fun syncFromLiveTables() {
        val currentInstalled = datasetDao.getInstalledDatasetOnce()
        val remoteManifest = remoteService.fetchPublishedManifest().getOrNull()
        if (remoteManifest == null) {
            _updateState.value = UpdateCheckState.Error(
                "ไม่สามารถอ่านข้อมูลเวอร์ชันจากเซิร์ฟเวอร์ได้ กรุณาลองใหม่"
            )
            return
        }
        val targetVersion = remoteManifest.datasetVersion
        val targetRevision = maxOf(remoteManifest.contentRevision, (currentInstalled?.contentRevision ?: 0L) + 1L)
        val schemaVer = remoteManifest.schemaVersion.coerceAtLeast(1)

        try {
            _updateState.value = UpdateCheckState.Downloading(remoteManifest, 5)
            val bundleResult = remoteService.fetchLiveBundleFromTables(
                datasetRevision = schemaVer,
                onProgress = { pct ->
                    _updateState.value = UpdateCheckState.Downloading(remoteManifest, pct)
                }
            )
            val bundle = bundleResult.getOrElse { err ->
                _updateState.value = UpdateCheckState.Error(
                    err.message ?: "Update download failed. Offline dataset preserved."
                )
                return
            }
            if (bundle.entries.isEmpty()) {
                _updateState.value = UpdateCheckState.Error(
                    "Update server returned 0 published entries."
                )
                return
            }
            _updateState.value = UpdateCheckState.Installing(remoteManifest)
            val savedBytes = persistDatasetSnapshotToDeviceStorage(bundle, targetVersion)
            db.withTransaction {
                vocabularyDao.activateDatasetPackage(
                    entries = bundle.entries,
                    meanings = bundle.meanings,
                    examples = bundle.examples,
                    pronunciations = bundle.pronunciations,
                    classifications = bundle.classifications,
                    installedDataset = InstalledDatasetEntity(
                        id = "active",
                        version = targetVersion,
                        schemaVersion = schemaVer,
                        checksumSha256 = remoteManifest.sha256.ifBlank { "device-dataset-${bundle.entries.size}" },
                        packageSizeBytes = savedBytes,
                        installedAtMs = System.currentTimeMillis(),
                        releaseNotesJoined = remoteManifest.releaseNotes.joinToString("\n")
                            .ifBlank { "Downloaded ${bundle.entries.size} entries to device" },
                        entryCount = bundle.entries.size,
                        isBundledStarter = false,
                        releaseId = remoteManifest.releaseId,
                        contentRevision = targetRevision
                    ),
                    datasetDao = datasetDao
                )
                db.sourceGameDao().insertUpdateHistory(
                    ContentUpdateHistoryEntity(
                        id = UUID.randomUUID().toString(),
                        targetType = "VOCABULARY",
                        packageId = "vocabulary_dataset",
                        fromVersion = currentInstalled?.version ?: "2.1.0",
                        toVersion = targetVersion,
                        newAudioCount = 0,
                        updatedAudioCount = 0,
                        newAnimationCount = 0,
                        updatedAnimationCount = 0,
                        releaseNotes = "Downloaded ${bundle.entries.size} vocabulary entries",
                        status = "INSTALLED",
                        timestampMs = System.currentTimeMillis()
                    )
                )
            }
            settingsStore?.setLastUpdateCheckMs(System.currentTimeMillis())
            _hasUpdateAvailable.value = false
            _updateState.value = UpdateCheckState.Installed(targetVersion, bundle.entries.size)
        } catch (e: Exception) {
            _updateState.value = UpdateCheckState.Error(
                "Sync failed safely (previous dataset preserved): ${e.message}"
            )
        }
    }

    override suspend fun downloadAndInstallUpdate(manifest: DatasetManifest) {
        val stagingFile = File(context.cacheDir, "staging_dataset_${manifest.datasetVersion}.pkg")
        try {
            _updateState.value = UpdateCheckState.Downloading(manifest, 0)
            val downloadResult = remoteService.downloadPackage(
                packagePath = manifest.packagePath,
                destinationFile = stagingFile,
                onProgress = { pct ->
                    _updateState.value = UpdateCheckState.Downloading(manifest, pct)
                }
            )
            val currentInstalled = datasetDao.getInstalledDatasetOnce()
            val schemaVer = manifest.schemaVersion.coerceAtLeast(1)
            val nextContentRevision = maxOf(manifest.contentRevision, (currentInstalled?.contentRevision ?: 0L) + 1L)
            val bundle: com.example.data.local.DatasetPackageBundle
            if (downloadResult.isFailure) {
                // Fallback to direct table sync if Storage archive isn't uploaded yet
                val liveResult = remoteService.fetchLiveBundleFromTables(
                    datasetRevision = schemaVer,
                    onProgress = { pct ->
                        _updateState.value = UpdateCheckState.Downloading(manifest, pct)
                    }
                )
                if (liveResult.isFailure) {
                    _updateState.value = UpdateCheckState.Error(
                        downloadResult.exceptionOrNull()?.message ?: "Download interrupted. Previous dataset preserved."
                    )
                    return
                }
                bundle = liveResult.getOrThrow()
            } else {
                _updateState.value = UpdateCheckState.Verifying(manifest)
                val (validFile, integrityError) = DatasetValidator.verifyFileIntegrity(
                    file = stagingFile,
                    expectedSha256 = manifest.sha256,
                    expectedSizeBytes = manifest.packageSizeBytes
                )
                if (!validFile) {
                    stagingFile.delete()
                    _updateState.value = UpdateCheckState.Error(
                        integrityError ?: "Checksum verification failed. Previous dataset retained."
                    )
                    return
                }
                _updateState.value = UpdateCheckState.Installing(manifest)
                val jsonPayload = extractDatasetJson(stagingFile)
                bundle = DatasetPackageJsonParser.parse(jsonPayload, schemaVer)
            }

            if (bundle.entries.isEmpty()) {
                _updateState.value = UpdateCheckState.Error(
                    "Invalid dataset schema: package contains 0 word entries. Previous dataset retained."
                )
                return
            }

            val savedBytes = persistDatasetSnapshotToDeviceStorage(bundle, manifest.datasetVersion)
            db.withTransaction {
                val prevVersion = currentInstalled?.version ?: "2.1.0"
                vocabularyDao.activateDatasetPackage(
                    entries = bundle.entries,
                    meanings = bundle.meanings,
                    examples = bundle.examples,
                    pronunciations = bundle.pronunciations,
                    classifications = bundle.classifications,
                    installedDataset = InstalledDatasetEntity(
                        id = "active",
                        version = manifest.datasetVersion,
                        schemaVersion = schemaVer,
                        checksumSha256 = manifest.sha256,
                        packageSizeBytes = if (savedBytes > 0L) savedBytes else manifest.packageSizeBytes,
                        installedAtMs = System.currentTimeMillis(),
                        releaseNotesJoined = manifest.releaseNotes.joinToString("\n"),
                        entryCount = bundle.entries.size,
                        isBundledStarter = false,
                        releaseId = manifest.releaseId,
                        contentRevision = nextContentRevision
                    ),
                    datasetDao = datasetDao
                )
                db.sourceGameDao().insertUpdateHistory(
                    ContentUpdateHistoryEntity(
                        id = UUID.randomUUID().toString(),
                        targetType = "VOCABULARY",
                        packageId = "vocabulary_dataset",
                        fromVersion = prevVersion,
                        toVersion = manifest.datasetVersion,
                        newAudioCount = 0,
                        updatedAudioCount = 0,
                        newAnimationCount = 0,
                        updatedAnimationCount = 0,
                        releaseNotes = manifest.releaseNotes.joinToString("; "),
                        status = "INSTALLED",
                        timestampMs = System.currentTimeMillis()
                    )
                )
            }
            settingsStore?.setLastUpdateCheckMs(System.currentTimeMillis())
            _hasUpdateAvailable.value = false
            _updateState.value = UpdateCheckState.Installed(manifest.datasetVersion, bundle.entries.size)
        } catch (e: Exception) {
            _updateState.value = UpdateCheckState.Error(
                "Import failed safely (previous dataset preserved): ${e.message}"
            )
        } finally {
            if (stagingFile.exists()) stagingFile.delete()
        }
    }

    private fun extractDatasetJson(pkgFile: File): String {
        val header = ByteArray(2)
        pkgFile.inputStream().use { it.read(header) }
        val isZip = header[0] == 'P'.code.toByte() && header[1] == 'K'.code.toByte()
        if (!isZip) {
            return pkgFile.readText(Charsets.UTF_8)
        }
        ZipInputStream(pkgFile.inputStream().buffered()).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                if (!entry.isDirectory && entry.name.endsWith(".json")) {
                    return zis.readBytes().toString(Charsets.UTF_8)
                }
                entry = zis.nextEntry
            }
        }
        error("Dataset ZIP package does not contain a JSON payload.")
    }

    private suspend fun persistDatasetSnapshotToDeviceStorage(
        bundle: com.example.data.local.DatasetPackageBundle,
        version: String
    ): Long = withContext(Dispatchers.IO) {
        val datasetDir = File(context.filesDir, "datasets")
        if (!datasetDir.exists()) datasetDir.mkdirs()
        val activeFile = File(datasetDir, "vocab_dataset_active.json")
        val tempFile = File(datasetDir, "vocab_dataset_active.tmp")

        val meaningsByEntry = bundle.meanings.groupBy { it.wordEntryId }
        val examplesByEntry = bundle.examples.groupBy { it.wordEntryId }
        val pronsByEntry = bundle.pronunciations.groupBy { it.wordEntryId }
        val classByEntry = bundle.classifications.groupBy { it.wordEntryId }

        tempFile.outputStream().bufferedWriter(Charsets.UTF_8).use { bw ->
            JsonWriter(bw).use { writer ->
                writer.beginObject()
                writer.name("version").value(version)
                writer.name("savedAtMs").value(System.currentTimeMillis())
                writer.name("entryCount").value(bundle.entries.size)
                writer.name("wordEntries").beginArray()
                for (entry in bundle.entries) {
                    writer.beginObject()
                    writer.name("wordEntryId").value(entry.wordEntryId)
                    writer.name("headwordId").value(entry.headwordId)
                    writer.name("lemma").value(entry.lemma)
                    writer.name("normalizedLemma").value(entry.normalizedLemma)
                    writer.name("partOfSpeech").value(entry.partOfSpeech)
                    if (entry.variantLabel != null) writer.name("variantLabel").value(entry.variantLabel)
                    if (entry.ukIpa != null) writer.name("ukIpa").value(entry.ukIpa)
                    if (entry.usIpa != null) writer.name("usIpa").value(entry.usIpa)
                    if (entry.thaiPronunciation != null) writer.name("thaiPronunciation").value(entry.thaiPronunciation)
                    if (entry.syllableText != null) writer.name("syllableText").value(entry.syllableText)
                    if (entry.syllableCount != null) writer.name("syllableCount").value(entry.syllableCount)
                    if (entry.primaryStressIndex != null) writer.name("primaryStressIndex").value(entry.primaryStressIndex)
                    if (entry.secondaryStressIndex != null) writer.name("secondaryStressIndex").value(entry.secondaryStressIndex)

                    writer.name("meanings").beginArray()
                    meaningsByEntry[entry.wordEntryId].orEmpty().forEach { m ->
                        writer.beginObject()
                        writer.name("id").value(m.id)
                        writer.name("languageCode").value(m.languageCode)
                        writer.name("definition").value(m.definition)
                        writer.name("senseOrder").value(m.senseOrder)
                        if (m.usageLabel != null) writer.name("usageLabel").value(m.usageLabel)
                        writer.endObject()
                    }
                    writer.endArray()

                    writer.name("examples").beginArray()
                    examplesByEntry[entry.wordEntryId].orEmpty().forEach { ex ->
                        writer.beginObject()
                        writer.name("id").value(ex.id)
                        writer.name("sentence").value(ex.sentence)
                        if (ex.translation != null) writer.name("translation").value(ex.translation)
                        writer.name("highlightedTerms").beginArray()
                        ex.highlightedTermsPipe.split("|").filter { it.isNotBlank() }.forEach { writer.value(it) }
                        writer.endArray()
                        writer.name("exampleOrder").value(ex.exampleOrder)
                        if (ex.sourceName != null) writer.name("sourceName").value(ex.sourceName)
                        writer.endObject()
                    }
                    writer.endArray()

                    writer.name("pronunciations").beginArray()
                    pronsByEntry[entry.wordEntryId].orEmpty().forEach { p ->
                        writer.beginObject()
                        writer.name("id").value(p.id)
                        writer.name("accent").value(p.accent)
                        writer.name("remoteAudioPath").value(p.remoteAudioPath)
                        writer.name("audioFormat").value(p.audioFormat)
                        if (p.durationMs != null) writer.name("durationMs").value(p.durationMs)
                        if (p.speakerOrSource != null) writer.name("speakerOrSource").value(p.speakerOrSource)
                        writer.name("isAvailable").value(p.isAvailable)
                        writer.endObject()
                    }
                    writer.endArray()

                    writer.name("classifications").beginArray()
                    classByEntry[entry.wordEntryId].orEmpty().forEach { c ->
                        writer.beginObject()
                        writer.name("id").value(c.id)
                        writer.name("scheme").value(c.scheme)
                        writer.name("value").value(c.value)
                        writer.name("verificationStatus").value(c.verificationStatus)
                        if (c.sourceName != null) writer.name("sourceName").value(c.sourceName)
                        if (c.licenseName != null) writer.name("licenseName").value(c.licenseName)
                        if (c.notes != null) writer.name("notes").value(c.notes)
                        writer.endObject()
                    }
                    writer.endArray()

                    writer.endObject()
                }
                writer.endArray()
                writer.endObject()
            }
        }
        if (activeFile.exists()) activeFile.delete()
        tempFile.renameTo(activeFile)

        val treeUriRaw = settingsStore?.getDeviceStorageTreeUriOnce()
        if (!treeUriRaw.isNullOrBlank()) {
            runCatching {
                val treeUri = Uri.parse(treeUriRaw)
                val docId = DocumentsContract.getTreeDocumentId(treeUri)
                val dirUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                val targetUri = DocumentsContract.createDocument(
                    context.contentResolver,
                    dirUri,
                    "application/json",
                    "vocabloom_dataset_v$version.json"
                )
                if (targetUri != null) {
                    context.contentResolver.openOutputStream(targetUri, "wt")?.use { out ->
                        activeFile.inputStream().use { input ->
                            input.copyTo(out)
                        }
                    }
                }
            }
        }

        if (activeFile.exists()) activeFile.length() else 0L
    }

    override suspend fun getStorageUsageBytes(): Pair<Long, Long> = withContext(Dispatchers.IO) {
        val dbFile = context.getDatabasePath("english_flashcard.db")
        val datasetDir = File(context.filesDir, "datasets")
        val datasetBytes = if (datasetDir.exists()) {
            datasetDir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
        } else 0L
        val dbBytes = (if (dbFile.exists()) dbFile.length() else 0L) + datasetBytes
        val mediaDir = File(context.filesDir, "audio_cache")
        val mediaBytes = if (mediaDir.exists()) {
            mediaDir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
        } else 0L
        dbBytes to mediaBytes
    }

    override suspend fun clearDownloadedMediaCache(): Long = withContext(Dispatchers.IO) {
        val mediaDir = File(context.filesDir, "audio_cache")
        var freed = 0L
        if (mediaDir.exists()) {
            mediaDir.walkTopDown().filter { it.isFile }.forEach { file ->
                freed += file.length()
                file.delete()
            }
        }
        freed
    }

    private fun getAppVersionName(): String {
        return try {
            val info = context.packageManager.getPackageInfo(context.packageName, 0)
            info.versionName ?: "2.1.0"
        } catch (_: Exception) {
            "2.1.0"
        }
    }
}

class BackupRepositoryImpl(
    private val context: Context,
    private val db: AppDatabase,
    private val vocabularyDao: VocabularyDao,
    private val reviewDao: ReviewDao,
    private val progressDao: PlayerProgressDao,
    private val collectionDao: CollectionDao,
    private val datasetDao: DatasetDao,
    private val settingsStore: SettingsDataStore
) : BackupRepository {

    override suspend fun exportBackup(destination: Uri): Result<String> = withContext(Dispatchers.IO) {
        try {
            val appVersion = try {
                context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "2.2.0"
            } catch (_: Exception) {
                "2.2.0"
            }
            val installedVersion = datasetDao.getInstalledDatasetOnce()?.version ?: "2.2.0"
            val profile = progressDao.getProfileOnce()
            val settings = settingsStore.settingsFlow.first()
            val reviews = reviewDao.getAllReviewStates()
            val favorites = collectionDao.getFavoritesOnce()
            val collections = collectionDao.getCollectionsOnce()
            val collectionItems = collectionDao.getAllCollectionItemsOnce()
            val achievements = progressDao.getUnlockedAchievementsOnce()
            val quests = progressDao.getAllQuestsOnce()
            val dailyActivities = progressDao.getAllDailyActivityOnce()
            val economyDao = db.economyAndCosmeticDao()
            val sourcePkgs = db.sourceGameDao().getInstalledPackagesOnce()
            val ownedCosmetics = economyDao.getOwnedCosmeticsOnce()
            val equippedCosmetics = economyDao.getEquippedCosmeticsOnce()
            val claimedRewards = economyDao.getClaimedLevelRewardsOnce()
            val rewardLedger = economyDao.getAllLedgerOnce()
            val missionHistory = economyDao.getRecentMissionsOnce()
            val journeyNodes = progressDao.getJourneyNodeProgressOnce()
            val monthlyBadges = progressDao.getMonthlyBadgesOnce()

            val json = BackupJsonSerializer.serialize(
                appVersion = appVersion,
                installedDatasetVersion = installedVersion,
                profile = profile,
                settings = settings,
                reviewStates = reviews,
                favorites = favorites,
                collections = collections,
                collectionItems = collectionItems,
                achievements = achievements,
                quests = quests,
                dailyActivities = dailyActivities,
                installedSourcePackages = sourcePkgs,
                ownedCosmetics = ownedCosmetics,
                equippedCosmetics = equippedCosmetics,
                claimedLevelRewards = claimedRewards,
                rewardLedger = rewardLedger,
                missionHistory = missionHistory,
                journeyNodes = journeyNodes,
                monthlyBadges = monthlyBadges
            )

            context.contentResolver.openOutputStream(destination)?.use { out ->
                out.write(json.toByteArray(Charsets.UTF_8))
            } ?: return@withContext Result.failure(IllegalStateException("Could not open backup destination."))

            Result.success("Exported ${reviews.size} reviews, ${favorites.size} favorites, ${ownedCosmetics.size} cosmetics.")
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun validateBackup(source: Uri): BackupValidationResult = withContext(Dispatchers.IO) {
        try {
            val raw = context.contentResolver.openInputStream(source)?.use { input ->
                input.bufferedReader().readText()
            } ?: return@withContext BackupValidationResult(
                isValid = false,
                errorMessage = "Unable to read selected backup file."
            )
            val activeIds = vocabularyDao.getAllActiveWordEntryIds().toSet()
            val installedModules = db.sourceGameDao().getInstalledPackagesOnce().map { it.moduleId }.toSet()
            BackupJsonSerializer.parseAndValidate(raw, activeIds, installedModules).first
        } catch (e: Exception) {
            BackupValidationResult(
                isValid = false,
                errorMessage = "Failed to read backup: ${e.message}"
            )
        }
    }

    override suspend fun restoreBackup(
        source: Uri,
        strategy: RestoreStrategy
    ): RestoreResult = withContext(Dispatchers.IO) {
        try {
            val raw = context.contentResolver.openInputStream(source)?.use { input ->
                input.bufferedReader().readText()
            } ?: return@withContext RestoreResult.Failure("Unable to read selected backup file.")

            val activeIds = vocabularyDao.getAllActiveWordEntryIds().toSet()
            val installedModules = db.sourceGameDao().getInstalledPackagesOnce().map { it.moduleId }.toSet()
            val (validation, parsed) = BackupJsonSerializer.parseAndValidate(raw, activeIds, installedModules)
            if (!validation.isValid || parsed == null) {
                return@withContext RestoreResult.Failure(
                    validation.errorMessage ?: "Invalid backup file."
                )
            }

            val economyDao = db.economyAndCosmeticDao()
            db.withTransaction {
                if (strategy == RestoreStrategy.REPLACE) {
                    reviewDao.clearAllReviewStates()
                    collectionDao.clearAllFavorites()
                    collectionDao.clearAllCollectionItems()
                    collectionDao.clearAllCollections()
                    progressDao.clearAllAchievements()
                    progressDao.clearAllQuests()
                    progressDao.clearAllDailyActivity()
                    progressDao.clearAllJourneyNodes()
                    progressDao.clearAllMonthlyBadges()
                    economyDao.clearOwnedCosmetics()
                    economyDao.clearEquippedCosmetics()
                    economyDao.clearClaimedLevelRewards()
                    economyDao.clearLedger()
                    economyDao.clearMissionHistory()
                }

                parsed.profile?.let { incoming ->
                    val existing = progressDao.getProfileOnce()
                    val targetProfile = if (strategy == RestoreStrategy.MERGE && existing != null) {
                        existing.copy(
                            totalXp = maxOf(existing.totalXp, incoming.totalXp),
                            level = maxOf(existing.level, incoming.level),
                            currentStreak = maxOf(existing.currentStreak, incoming.currentStreak),
                            longestStreak = maxOf(existing.longestStreak, incoming.longestStreak),
                            coins = maxOf(existing.coins, incoming.coins),
                            equippedTitleId = incoming.equippedTitleId ?: existing.equippedTitleId,
                            activeMascotPose = incoming.activeMascotPose
                        )
                    } else {
                        incoming
                    }
                    progressDao.upsertProfile(targetProfile)
                }

                reviewDao.upsertReviewStates(parsed.reviewStates)
                collectionDao.insertFavorites(parsed.favorites)
                collectionDao.upsertCollections(parsed.collections)
                collectionDao.insertCollectionItems(parsed.collectionItems)
                progressDao.unlockAchievements(parsed.achievements)
                progressDao.upsertQuests(parsed.quests)
                progressDao.upsertDailyActivities(parsed.dailyActivities)
                if (parsed.journeyNodes.isNotEmpty()) progressDao.upsertJourneyNodes(parsed.journeyNodes)
                if (parsed.monthlyBadges.isNotEmpty()) progressDao.upsertMonthlyBadges(parsed.monthlyBadges)
                if (parsed.ownedCosmetics.isNotEmpty()) economyDao.upsertOwnedCosmetics(parsed.ownedCosmetics)
                if (parsed.equippedCosmetics.isNotEmpty()) economyDao.upsertEquippedCosmetics(parsed.equippedCosmetics)
                parsed.claimedLevelRewards.forEach { economyDao.insertClaimedLevelReward(it) }
                if (parsed.rewardLedger.isNotEmpty()) economyDao.insertLedgerEntries(parsed.rewardLedger)
                if (parsed.missionHistory.isNotEmpty()) economyDao.upsertMissionHistory(parsed.missionHistory)
            }

            parsed.settings?.let { s ->
                settingsStore.setLanguage(s.language)
                settingsStore.setThemeMode(s.themeMode)
                settingsStore.setPreferredAccent(s.preferredAccent)
                settingsStore.setSoundEffectsEnabled(s.soundEffectsEnabled)
                settingsStore.setAutoPlayPronunciation(s.autoPlayPronunciation)
                settingsStore.setSpeechRate(s.speechRate)
                settingsStore.setAutoCheckUpdates(s.autoCheckUpdates)
                settingsStore.setAutoDownloadUpdates(s.autoDownloadUpdates)
                settingsStore.setWifiOnlyDownloads(s.wifiOnlyDownloads)
                settingsStore.setAllowMobileDataUpdates(s.allowMobileDataUpdates)
                settingsStore.setNotificationsEnabled(s.notificationsEnabled)
                settingsStore.setDailyGoalCards(s.dailyGoalCards)
                settingsStore.setMuteAllAudio(s.muteAllAudio)
                settingsStore.setBgmEnabled(s.bgmEnabled)
                settingsStore.setUiSfxEnabled(s.uiSfxEnabled)
                settingsStore.setGameplaySfxEnabled(s.gameplaySfxEnabled)
                settingsStore.setMascotAudioEnabled(s.mascotAudioEnabled)
                settingsStore.setAmbientAudioEnabled(s.ambientAudioEnabled)
                settingsStore.setMasterVolume(s.masterVolume)
                settingsStore.setBgmVolume(s.bgmVolume)
                settingsStore.setUiSfxVolume(s.uiSfxVolume)
                settingsStore.setGameplaySfxVolume(s.gameplaySfxVolume)
                settingsStore.setMascotAudioVolume(s.mascotAudioVolume)
                settingsStore.setAmbientVolume(s.ambientVolume)
                settingsStore.setActiveAmbientSound(s.activeAmbientSound)
                settingsStore.setActiveSoundPackId(s.activeSoundPackId)
                settingsStore.setMotionQuality(s.motionQuality)
                settingsStore.setGraphicsProfileMode(s.graphicsProfileMode)
                settingsStore.setActiveCourseTrackId(s.activeCourseTrackId)
            }

            RestoreResult.Success(
                restoredReviews = parsed.reviewStates.size,
                restoredFavorites = parsed.favorites.size,
                restoredCollections = parsed.collections.size,
                orphanedWordCount = validation.orphanedWordIds.size,
                restoredCosmeticsCount = parsed.ownedCosmetics.size,
                missingSourceModules = validation.missingSourceModules
            )
        } catch (e: Exception) {
            RestoreResult.Failure("Restore aborted without modifying data: ${e.message}")
        }
    }
}

class SettingsRepositoryImpl(
    private val store: SettingsDataStore
) : SettingsRepository {
    override val settings: Flow<AppSettings> = store.settingsFlow
    override val continueLearning: Flow<ContinueLearningState> = store.continueLearningFlow
    override val modeSessionSnapshots: Flow<Map<String, ModeSessionSnapshot>> = store.modeSessionSnapshotsFlow
    override val savedCustomPlayConfig: Flow<Pair<CustomPlayMode, SessionFilter>> = store.savedCustomPlayConfigFlow
    override suspend fun setOnboardingCompleted(completed: Boolean) = store.setOnboardingCompleted(completed)
    override suspend fun setLanguage(language: AppLanguage) = store.setLanguage(language)
    override suspend fun setThemeMode(mode: ThemeMode) = store.setThemeMode(mode)
    override suspend fun setPreferredAccent(accent: Accent) = store.setPreferredAccent(accent)
    override suspend fun setSoundEffectsEnabled(enabled: Boolean) = store.setSoundEffectsEnabled(enabled)
    override suspend fun setAutoPlayPronunciation(enabled: Boolean) = store.setAutoPlayPronunciation(enabled)
    override suspend fun setSpeechRate(rate: Float) = store.setSpeechRate(rate)
    override suspend fun setAutoCheckUpdates(enabled: Boolean) = store.setAutoCheckUpdates(enabled)
    override suspend fun setAutoDownloadUpdates(enabled: Boolean) = store.setAutoDownloadUpdates(enabled)
    override suspend fun setWifiOnlyDownloads(enabled: Boolean) = store.setWifiOnlyDownloads(enabled)
    override suspend fun setAllowMobileDataUpdates(enabled: Boolean) = store.setAllowMobileDataUpdates(enabled)
    override suspend fun setNotificationsEnabled(enabled: Boolean) = store.setNotificationsEnabled(enabled)
    override suspend fun setDailyGoalCards(goal: Int) = store.setDailyGoalCards(goal)
    override suspend fun setDeviceStoragePermission(granted: Boolean, treeUri: String?) =
        store.setDeviceStoragePermission(granted, treeUri)
    override suspend fun setMuteAllAudio(muted: Boolean) = store.setMuteAllAudio(muted)
    override suspend fun setBgmEnabled(enabled: Boolean) = store.setBgmEnabled(enabled)
    override suspend fun setUiSfxEnabled(enabled: Boolean) = store.setUiSfxEnabled(enabled)
    override suspend fun setGameplaySfxEnabled(enabled: Boolean) = store.setGameplaySfxEnabled(enabled)
    override suspend fun setMascotAudioEnabled(enabled: Boolean) = store.setMascotAudioEnabled(enabled)
    override suspend fun setAmbientAudioEnabled(enabled: Boolean) = store.setAmbientAudioEnabled(enabled)
    override suspend fun setMasterVolume(volume: Float) = store.setMasterVolume(volume)
    override suspend fun setBgmVolume(volume: Float) = store.setBgmVolume(volume)
    override suspend fun setUiSfxVolume(volume: Float) = store.setUiSfxVolume(volume)
    override suspend fun setGameplaySfxVolume(volume: Float) = store.setGameplaySfxVolume(volume)
    override suspend fun setMascotAudioVolume(volume: Float) = store.setMascotAudioVolume(volume)
    override suspend fun setAmbientVolume(volume: Float) = store.setAmbientVolume(volume)
    override suspend fun setActiveAmbientSound(sound: AmbientSoundId) = store.setActiveAmbientSound(sound)
    override suspend fun setActiveSoundPackId(packId: String) = store.setActiveSoundPackId(packId)
    override suspend fun setMotionQuality(quality: MotionQuality) = store.setMotionQuality(quality)
    override suspend fun setGraphicsProfileMode(mode: GraphicsProfileMode) = store.setGraphicsProfileMode(mode)
    override suspend fun setLastUpdateCheckMs(timestampMs: Long) = store.setLastUpdateCheckMs(timestampMs)
    override suspend fun setActiveCourseTrackId(trackId: String) = store.setActiveCourseTrackId(trackId)
    override suspend fun setSrsTargetRetention(retention: Float) = store.setSrsTargetRetention(retention)
    override suspend fun recordContinueLearning(modeRoute: String, wordbookId: String?, lastWordLemma: String?) =
        store.recordContinueLearning(modeRoute, wordbookId, lastWordLemma)
    override suspend fun saveModeSessionSnapshot(snapshot: ModeSessionSnapshot) =
        store.saveModeSessionSnapshot(snapshot)
    override suspend fun getModeSessionSnapshotOnce(trackId: String, modeId: String): ModeSessionSnapshot? =
        store.getModeSessionSnapshotOnce(trackId, modeId)
    override suspend fun clearModeSessionSnapshots() =
        store.clearModeSessionSnapshots()
    override suspend fun saveCustomPlayConfig(mode: CustomPlayMode, filter: SessionFilter) =
        store.saveCustomPlayConfig(mode, filter)
}
