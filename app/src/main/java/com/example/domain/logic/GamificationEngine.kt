package com.example.domain.logic

import com.example.domain.model.Achievement
import com.example.domain.model.AchievementCategory
import com.example.domain.model.AchievementTier
import com.example.domain.model.EmblemShape
import com.example.domain.model.JourneyNodeStatus
import com.example.domain.model.JourneyNodeType
import com.example.domain.model.JourneyPathNode
import com.example.domain.model.JourneyUnitSection
import com.example.domain.model.LearningJourneyRealm
import com.example.domain.model.LevelInfo
import com.example.domain.model.MascotMood
import com.example.domain.model.MonthlyBadge
import com.example.domain.model.PartOfSpeech
import com.example.domain.model.QuestDifficulty
import com.example.domain.model.QuestProgress
import com.example.domain.model.WordbookCatalog
import java.time.LocalDate
import java.time.temporal.ChronoUnit

object GamificationEngine {

    const val MAX_LEVEL = 100

    fun xpRequiredForLevel(level: Int): Int {
        val safeLevel = level.coerceIn(1, MAX_LEVEL)
        return 100 + 25 * (safeLevel - 1)
    }

    fun computeLevelInfo(totalXp: Int): LevelInfo {
        val safeXp = totalXp.coerceAtLeast(0)
        var level = 1
        var thresholdStart = 0
        var stepSize = xpRequiredForLevel(1)

        while (level < MAX_LEVEL && safeXp >= thresholdStart + stepSize) {
            thresholdStart += stepSize
            level += 1
            stepSize = xpRequiredForLevel(level)
        }

        val xpIntoLevel = if (level >= MAX_LEVEL) stepSize else (safeXp - thresholdStart)
        val rank = com.example.domain.model.PlayerRank.forLevel(level)
        val title = "${rank.titleEn} • Lv.$level"
        val fraction = if (level >= MAX_LEVEL) 1f else (xpIntoLevel.toFloat() / stepSize.toFloat()).coerceIn(0f, 1f)

        return LevelInfo(
            level = level,
            title = title,
            currentLevelXp = xpIntoLevel,
            nextLevelRequiredXp = stepSize,
            progressFraction = fraction
        )
    }

    fun buildLevelMilestones(
        claimedLevels: Set<Int> = emptySet()
    ): List<com.example.domain.model.LevelMilestoneReward> {
        val milestoneLevels = buildList {
            for (lvl in 1..MAX_LEVEL) {
                val isRankBoundary = lvl in listOf(1, 11, 26, 41, 56, 71, 86, 100)
                if (lvl % 5 == 0 || isRankBoundary) add(lvl)
            }
        }.distinct().sorted()

        val milestoneCosmetics = mapOf(
            1 to "cos_outfit_001",
            5 to "cos_headwear_005",
            10 to "cos_frame_010",
            11 to "cos_outfit_011",
            15 to "cos_companion_015",
            20 to "cos_flashcard_theme_020",
            25 to "cos_aura_trail_025",
            26 to "cos_outfit_026",
            30 to "cos_correct_effect_030",
            35 to "cos_emote_pose_035",
            40 to "cos_profile_background_040",
            41 to "cos_outfit_041",
            45 to "cos_learning_scene_045",
            50 to "cos_frame_050",
            55 to "cos_companion_055",
            56 to "cos_outfit_056",
            60 to "cos_aura_trail_060",
            65 to "cos_headwear_065",
            70 to "cos_sound_pack_070",
            71 to "cos_outfit_071",
            75 to "cos_correct_effect_075",
            80 to "cos_learning_scene_080",
            85 to "cos_companion_085",
            86 to "cos_outfit_086",
            90 to "cos_aura_trail_090",
            95 to "cos_frame_095",
            100 to "cos_outfit_100"
        )

        return milestoneLevels.map { lvl ->
            val rank = com.example.domain.model.PlayerRank.forLevel(lvl)
            val isRankTransition = lvl in listOf(1, 11, 26, 41, 56, 71, 86)
            val isMajorTen = lvl % 10 == 0
            val coins = when {
                lvl == 100 -> 1000
                isMajorTen -> 120 + lvl
                isRankTransition -> 90 + lvl
                else -> 40 + (lvl / 2)
            }
            val freeCosmetic = milestoneCosmetics[lvl]
            val titleEn = if (isRankTransition || lvl == 100) "${rank.symbol} ${rank.titleEn}" else null
            val titleTh = if (isRankTransition || lvl == 100) "${rank.symbol} ${rank.titleTh}" else null
            val descTh = buildString {
                append("รับฟรี $coins เหรียญ")
                if (freeCosmetic != null) append(" + ไอเทมพิเศษ")
                if (titleTh != null) append(" + ฉายา $titleTh")
            }
            val descEn = buildString {
                append("Free $coins Coins")
                if (freeCosmetic != null) append(" + Exclusive Item")
                if (titleEn != null) append(" + Title $titleEn")
            }
            com.example.domain.model.LevelMilestoneReward(
                level = lvl,
                rank = rank,
                freeCoinBonus = coins,
                freeCosmeticItemId = freeCosmetic,
                titleUnlockedEn = titleEn,
                titleUnlockedTh = titleTh,
                descriptionTh = descTh,
                descriptionEn = descEn,
                isClaimed = lvl in claimedLevels
            )
        }
    }

    fun updateStreak(
        currentStreak: Int,
        longestStreak: Int,
        lastActiveDate: String?,
        todayDate: String
    ): Pair<Int, Int> {
        if (lastActiveDate == null) {
            return 1 to maxOf(1, longestStreak)
        }
        if (lastActiveDate == todayDate) {
            val safeCurrent = maxOf(1, currentStreak)
            return safeCurrent to maxOf(safeCurrent, longestStreak)
        }
        return try {
            val prev = LocalDate.parse(lastActiveDate)
            val today = LocalDate.parse(todayDate)
            val diff = ChronoUnit.DAYS.between(prev, today)
            val newStreak = if (diff == 1L) currentStreak + 1 else 1
            newStreak to maxOf(newStreak, longestStreak)
        } catch (_: Exception) {
            1 to maxOf(1, longestStreak)
        }
    }

    fun computeMascotMood(
        currentStreak: Int,
        todayActivityCount: Int,
        justCelebrated: Boolean = false
    ): MascotMood {
        if (justCelebrated) return MascotMood.CELEBRATING
        if (currentStreak == 0 && todayActivityCount == 0) return MascotMood.SLEEPY
        if (currentStreak >= 3 && todayActivityCount > 0) return MascotMood.CELEBRATING
        return MascotMood.HAPPY
    }

    fun dailyRewardForCycleDay(dayCycle: Int): Pair<Int, Int> {
        // Returns (xpReward, coinReward) for Days 1..7
        return when (dayCycle.coerceIn(1, 7)) {
            1 -> 20 to 15
            2 -> 30 to 20
            3 -> 40 to 30
            4 -> 50 to 40
            5 -> 65 to 50
            6 -> 80 to 65
            else -> 120 to 100
        }
    }

    fun defaultDailyQuests(cycleDate: String): List<QuestProgress> = listOf(
        QuestProgress(
            questId = "quest_pick_cards",
            cycleDate = cycleDate,
            title = "เรียนรู้คำศัพท์วันนี้ 10 คำ",
            description = "เปิดดูและเรียนรู้คำศัพท์ 10 คำ",
            targetCount = 10,
            currentCount = 0,
            xpReward = 50,
            coinReward = 20,
            difficulty = QuestDifficulty.EASY,
            isClaimed = false
        ),
        QuestProgress(
            questId = "quest_quiz_answers",
            cycleDate = cycleDate,
            title = "ตอบควิซถูก 5 ข้อ",
            description = "ตอบคำถามควิซถูกต้องอย่างน้อย 5 ข้อ",
            targetCount = 5,
            currentCount = 0,
            xpReward = 60,
            coinReward = 25,
            difficulty = QuestDifficulty.MEDIUM,
            isClaimed = false
        ),
        QuestProgress(
            questId = "quest_pronunciation",
            cycleDate = cycleDate,
            title = "ฝึกออกเสียง 3 คำ",
            description = "ฝึกพูดและฟังเสียงคำศัพท์ 3 คำ",
            targetCount = 3,
            currentCount = 0,
            xpReward = 50,
            coinReward = 20,
            difficulty = QuestDifficulty.MEDIUM,
            isClaimed = false
        ),
        QuestProgress(
            questId = "quest_srs_reviews",
            cycleDate = cycleDate,
            title = "ทบทวน SRS 10 คำ",
            description = "ทบทวนความจำด้วยระบบ SRS 10 ครั้ง",
            targetCount = 10,
            currentCount = 0,
            xpReward = 80,
            coinReward = 40,
            difficulty = QuestDifficulty.HARD,
            isClaimed = false
        )
    )

    fun questDifficultyFor(questId: String): QuestDifficulty = when (questId) {
        "quest_pick_cards" -> QuestDifficulty.EASY
        "quest_quiz_answers", "quest_pronunciation" -> QuestDifficulty.MEDIUM
        else -> QuestDifficulty.HARD
    }

    fun buildLearningJourneyRealms(
        cefrBreakdown: Map<String, Pair<Int, Int>>,
        overallQuizAccuracyPercent: Int
    ): List<LearningJourneyRealm> {
        val specs = listOf(
            Triple("A1", "Sprout Village", "หมู่บ้านต้นกล้า"),
            Triple("A2", "Bloom Forest", "ป่าผลิบาน"),
            Triple("B1", "Word Valley", "หุบเขาคำศัพท์"),
            Triple("B2", "Wisdom Mountain", "ขุนเขาปัญญา"),
            Triple("C1", "Fluent Kingdom", "อาณาจักรคล่องแคล่ว"),
            Triple("C2", "Mastery Realm", "ดินแดนปรมาจารย์")
        )

        var previousRealmCleared = true
        return specs.mapIndexed { idx, (cefr, nameEn, nameTh) ->
            val (learned, total) = cefrBreakdown[cefr] ?: (0 to 0)
            val isUnlocked = idx == 0 || previousRealmCleared || learned > 0
            val masteryRatio = if (total > 0) learned.toFloat() / total.toFloat() else 0f
            val isMastered = total > 0 && masteryRatio >= 0.7f && overallQuizAccuracyPercent >= 70
            // Previous realm counts as cleared for progression once >= 12 words or >= 15% of that realm are learned
            previousRealmCleared = total == 0 || learned >= 12 || masteryRatio >= 0.15f
            LearningJourneyRealm(
                cefrLevel = cefr,
                nameEn = nameEn,
                nameTh = nameTh,
                totalWords = total,
                learnedWords = learned,
                quizAccuracyPercent = overallQuizAccuracyPercent,
                isUnlocked = isUnlocked,
                isMastered = isMastered
            )
        }
    }

    data class StoredJourneyNodeProgress(
        val nodeId: String,
        val status: String,
        val starsEarned: Int,
        val bestScorePercent: Int,
        val completionsCount: Int,
        val chestClaimed: Boolean
    )

    data class StoredMonthlyBadge(
        val badgeId: String,
        val year: Int,
        val month: Int,
        val xpProgress: Int,
        val xpTarget: Int,
        val lessonsCompleted: Int,
        val lessonsTarget: Int,
        val isUnlocked: Boolean,
        val unlockedAtMs: Long?
    )

    private data class UnitBlueprint(
        val cefr: String,
        val sectionNumber: Int,
        val unitNumber: Int,
        val titleEn: String,
        val titleTh: String,
        val subtitleEn: String,
        val subtitleTh: String,
        val guidebookSummaryTh: String,
        val guidebookSummaryEn: String,
        val keyWordHints: List<String>,
        val accentHex: Long
    )

    private val journeyBlueprints = listOf(
        UnitBlueprint(
            cefr = "A1",
            sectionNumber = 1,
            unitNumber = 1,
            titleEn = "Sprout Basics & Daily Greetings",
            titleTh = "ก้าวแรกคำศัพท์พื้นฐานและชีวิตประจำวัน",
            subtitleEn = "Warm up core nouns, greetings & essential verbs",
            subtitleTh = "ปูพื้นฐานคำศัพท์ใช้บ่อย ทักทาย และกริยาจำเป็น",
            guidebookSummaryTh = "เน้นคำศัพท์ชีวิตประจำวัน คำทักทาย สิ่งของรอบตัว และเสียงพยัญชนะชัดเจน แนะนำฝึก Flashcards ตามด้วย Quiz และพูดตาม 1 รอบ",
            guidebookSummaryEn = "Focus on everyday greetings, high-frequency objects, and clean pronunciation. Pair Flashcards with a quick Quiz and Speaking drill.",
            keyWordHints = listOf("hello", "friend", "family", "morning", "water", "happy"),
            accentHex = 0xFF55B987L
        ),
        UnitBlueprint(
            cefr = "A2",
            sectionNumber = 2,
            unitNumber = 2,
            titleEn = "Bloom Travel & Town Explorer",
            titleTh = "ผจญภัยรอบเมืองและการเดินทาง",
            subtitleEn = "Navigate cafés, directions, weather & hobbies",
            subtitleTh = "คำศัพท์ร้านอาหาร การเดินทาง สภาพอากาศ และงานอดิเรก",
            guidebookSummaryTh = "ขยายคลังคำศัพท์สำหรับการสื่อสารจริง ฝึกเลือกคำตอบในบริบทประโยคและทบทวนคำที่จำยากด้วยระบบ SRS",
            guidebookSummaryEn = "Build practical travel & conversation vocabulary with sentence-context quizzes and spaced-repetition memory reinforcement.",
            keyWordHints = listOf("ticket", "journey", "market", "weather", "museum", "prepare"),
            accentHex = 0xFFF5A044L
        ),
        UnitBlueprint(
            cefr = "B1",
            sectionNumber = 3,
            unitNumber = 3,
            titleEn = "Word Valley Work & Opinions",
            titleTh = "คำศัพท์การทำงานและการแสดงความเห็น",
            subtitleEn = "Express ideas clearly at school & office",
            subtitleTh = "คำศัพท์การเรียน การงาน การวางแผน และการสื่อสาร",
            guidebookSummaryTh = "เตรียมความพร้อมสู่ระดับกลาง ฝึกแยกแยะชนิดของคำ (POS) และเน้นการออกเสียง Stress พยางค์หลักให้เป็นธรรมชาติ",
            guidebookSummaryEn = "Bridge into intermediate fluency by practicing parts of speech, workplace collocations, and primary word stress.",
            keyWordHints = listOf("achieve", "schedule", "discuss", "improve", "opinion", "confident"),
            accentHex = 0xFF3E9DF6L
        ),
        UnitBlueprint(
            cefr = "B2",
            sectionNumber = 4,
            unitNumber = 4,
            titleEn = "Wisdom Mountain Fluency",
            titleTh = "ยกระดับการวิเคราะห์และสอบมาตรฐาน",
            subtitleEn = "Master TGAT, IELTS & academic vocabulary",
            subtitleTh = "เจาะลึกคำศัพท์ข้อสอบ TGAT, IELTS และการเขียนเชิงวิชาการ",
            guidebookSummaryTh = "รวบรวมคำศัพท์เชิงวิเคราะห์ คำเชื่อมความหมายซับซ้อน และการจับคู่คำที่มีความหมายใกล้เคียงกัน",
            guidebookSummaryEn = "Strengthen analytical and exam-ready English with nuance-rich adjectives, formal verbs, and academic idioms.",
            keyWordHints = listOf("analyze", "crucial", "perspective", "sustainable", "evidence", "impact"),
            accentHex = 0xFF8B63E6L
        ),
        UnitBlueprint(
            cefr = "C1",
            sectionNumber = 5,
            unitNumber = 5,
            titleEn = "Fluent Kingdom Mastery",
            titleTh = "สื่อสารอย่างคล่องแคล่วระดับสูง",
            subtitleEn = "Nuanced expressions for essays & presentations",
            subtitleTh = "สำนวนและศัพท์ขั้นสูงสำหรับบทความและการนำเสนอ",
            guidebookSummaryTh = "เน้นความแม่นยำในการใช้คำระดับ C1 ทั้งในเชิงธุรกิจ วิชาการ และการออกเสียงต่อเนื่องได้อย่างมั่นใจ",
            guidebookSummaryEn = "Refine precision across formal prose, nuanced persuasion, and natural connected-speech articulation.",
            keyWordHints = listOf("articulate", "pragmatic", "resilience", "comprehensive", "paradigm", "eloquent"),
            accentHex = 0xFFE9708CL
        ),
        UnitBlueprint(
            cefr = "C2",
            sectionNumber = 6,
            unitNumber = 6,
            titleEn = "Grand Chicken Summit",
            titleTh = "ยอดเขานักปราชญ์คำศัพท์ระดับ C2",
            subtitleEn = "Peak lexical depth & mastery challenges",
            subtitleTh = "บททดสอบขั้นสุดยอดและคลังศัพท์เชิงลึก",
            guidebookSummaryTh = "ด่านสูงสุดของ VOCABLOOM รวมคำศัพท์วรรณกรรม วิชาการขั้นสูง และบอสชาเลนจ์ทดสอบความแม่นยำ 100%",
            guidebookSummaryEn = "The crowning summit of VOCABLOOM featuring nuanced literary lexicon, executive vocabulary, and mastery Boss challenges.",
            keyWordHints = listOf("ubiquitous", "ephemeral", "serendipity", "quintessential", "lucid", "mitigate"),
            accentHex = 0xFFF3C75BL
        )
    )

    fun scopedJourneyNodeId(trackId: String, baseNodeId: String): String {
        val cleanTrack = trackId.ifBlank { com.example.domain.model.VocabCourseCatalog.DEFAULT_TRACK_ID }
        val cleanBase = baseJourneyNodeId(baseNodeId)
        return if (cleanTrack == com.example.domain.model.VocabCourseCatalog.DEFAULT_TRACK_ID) {
            cleanBase
        } else {
            "$cleanTrack::$cleanBase"
        }
    }

    fun baseJourneyNodeId(nodeId: String): String =
        if ("::" in nodeId) nodeId.substringAfter("::") else nodeId

    fun trackIdFromJourneyNodeId(nodeId: String): String =
        if ("::" in nodeId) {
            nodeId.substringBefore("::").ifBlank { com.example.domain.model.VocabCourseCatalog.DEFAULT_TRACK_ID }
        } else {
            com.example.domain.model.VocabCourseCatalog.DEFAULT_TRACK_ID
        }

    fun unitCefrFromJourneyNodeId(nodeId: String): String =
        baseJourneyNodeId(nodeId).substringBefore("_").uppercase()

    fun unitKeyWordHints(cefr: String): List<String> =
        journeyBlueprints.firstOrNull { it.cefr.equals(cefr, ignoreCase = true) }?.keyWordHints ?: emptyList()

    fun orderedJourneyNodeIds(
        trackId: String = com.example.domain.model.VocabCourseCatalog.DEFAULT_TRACK_ID,
        availableCefrs: Set<String>? = null
    ): List<String> {
        val cleanTrack = trackId.ifBlank { com.example.domain.model.VocabCourseCatalog.DEFAULT_TRACK_ID }
        val filteredBlueprints = if (
            cleanTrack != com.example.domain.model.VocabCourseCatalog.DEFAULT_TRACK_ID &&
            !availableCefrs.isNullOrEmpty()
        ) {
            journeyBlueprints.filter { it.cefr in availableCefrs }.ifEmpty { journeyBlueprints }
        } else {
            journeyBlueprints
        }
        return filteredBlueprints.flatMap { bp ->
            val prefix = bp.cefr.lowercase()
            listOf(
                scopedJourneyNodeId(cleanTrack, "${prefix}_node_1_intro"),
                scopedJourneyNodeId(cleanTrack, "${prefix}_node_2_quiz"),
                scopedJourneyNodeId(cleanTrack, "${prefix}_node_3_speak"),
                scopedJourneyNodeId(cleanTrack, "${prefix}_node_4_chest"),
                scopedJourneyNodeId(cleanTrack, "${prefix}_node_5_srs"),
                scopedJourneyNodeId(cleanTrack, "${prefix}_node_6_boss")
            )
        }
    }

    fun buildJourneyUnits(
        cefrBreakdown: Map<String, Pair<Int, Int>>,
        storedProgress: Map<String, StoredJourneyNodeProgress> = emptyMap(),
        trackId: String = com.example.domain.model.VocabCourseCatalog.DEFAULT_TRACK_ID
    ): List<JourneyUnitSection> {
        val cleanTrack = trackId.ifBlank { com.example.domain.model.VocabCourseCatalog.DEFAULT_TRACK_ID }
        val activeBlueprints = if (cleanTrack == com.example.domain.model.VocabCourseCatalog.DEFAULT_TRACK_ID) {
            journeyBlueprints
        } else {
            journeyBlueprints.filter { (cefrBreakdown[it.cefr]?.second ?: 0) > 0 }
                .ifEmpty { journeyBlueprints }
        }

        var previousUnitCleared = true
        return activeBlueprints.mapIndexed { uIdx, bp ->
            val (learned, total) = cefrBreakdown[bp.cefr] ?: (0 to 0)
            val prefix = bp.cefr.lowercase()
            val specs = listOf(
                Triple(scopedJourneyNodeId(cleanTrack, "${prefix}_node_1_intro"), JourneyNodeType.FLASHCARDS, "flashcards"),
                Triple(scopedJourneyNodeId(cleanTrack, "${prefix}_node_2_quiz"), JourneyNodeType.QUIZ, "quiz"),
                Triple(scopedJourneyNodeId(cleanTrack, "${prefix}_node_3_speak"), JourneyNodeType.PRONUNCIATION, "pronunciation"),
                Triple(scopedJourneyNodeId(cleanTrack, "${prefix}_node_4_chest"), JourneyNodeType.TREASURE_CHEST, "chest"),
                Triple(scopedJourneyNodeId(cleanTrack, "${prefix}_node_5_srs"), JourneyNodeType.SRS_REVIEW, "review"),
                Triple(scopedJourneyNodeId(cleanTrack, "${prefix}_node_6_boss"), JourneyNodeType.BOSS_CHALLENGE, "quiz")
            )

            val anyStoredInUnit = specs.any { (id, _, _) ->
                val st = storedProgress[id]
                st != null && st.status != JourneyNodeStatus.LOCKED.name
            }
            val unitUnlocked = uIdx == 0 || previousUnitCleared || learned > 0 || anyStoredInUnit

            val nodes = mutableListOf<JourneyPathNode>()
            var priorNodeCompleted = unitUnlocked
            specs.forEachIndexed { nIdx, (nodeId, type, route) ->
                val stored = storedProgress[nodeId]
                val (titleEn, titleTh, subEn, subTh) = when (type) {
                    JourneyNodeType.FLASHCARDS, JourneyNodeType.VOCAB_INTRO -> listOf(
                        "${bp.cefr} Word Deck",
                        "เปิดการ์ดศัพท์ ${bp.cefr}",
                        "Learn key ${bp.cefr} cards with Thai meanings",
                        "เรียนรู้ชุดคำศัพท์หลักระดับ ${bp.cefr}"
                    )
                    JourneyNodeType.QUIZ -> listOf(
                        "${bp.cefr} Meaning Check",
                        "ควิซทายความหมาย",
                        "Pick exact translations in context",
                        "ทดสอบเลือกความหมายที่ถูกต้อง"
                    )
                    JourneyNodeType.PRONUNCIATION -> listOf(
                        "Speak with Chick",
                        "ฝึกพูดออกเสียง ${bp.cefr}",
                        "Say the words aloud for IPA feedback",
                        "ออกเสียงตามสำเนียงและเช็กความชัด"
                    )
                    JourneyNodeType.TREASURE_CHEST -> listOf(
                        "Golden Egg Chest",
                        "หีบสมบัติประจำบท",
                        "Tap to collect bonus Coins & XP!",
                        "แตะเพื่อรับเหรียญและ XP โบนัส"
                    )
                    JourneyNodeType.SRS_REVIEW -> listOf(
                        "Memory Boost SRS",
                        "ทบทวนจำแม่น SRS",
                        "Strengthen words before they fade",
                        "ตอกย้ำคำที่เพิ่งเรียนให้จำระยะยาว"
                    )
                    JourneyNodeType.BOSS_CHALLENGE -> listOf(
                        "${bp.cefr} Unit Boss",
                        "บอสพิชิตบท ${bp.cefr}",
                        "Clear the final quiz to unlock the next unit!",
                        "ผ่านบททดสอบปิดบทเพื่อปลดล็อกด่านถัดไป"
                    )
                }

                val parsedStatus = when {
                    stored != null -> runCatching { JourneyNodeStatus.valueOf(stored.status) }
                        .getOrDefault(JourneyNodeStatus.AVAILABLE)
                    priorNodeCompleted -> JourneyNodeStatus.AVAILABLE
                    else -> JourneyNodeStatus.LOCKED
                }
                val effectiveStatus = if (parsedStatus == JourneyNodeStatus.LOCKED && priorNodeCompleted) {
                    JourneyNodeStatus.AVAILABLE
                } else {
                    parsedStatus
                }
                val isDone = effectiveStatus == JourneyNodeStatus.COMPLETED || effectiveStatus == JourneyNodeStatus.MASTERED
                priorNodeCompleted = isDone

                val stars = stored?.starsEarned?.coerceIn(0, 3) ?: 0
                nodes += JourneyPathNode(
                    nodeId = nodeId,
                    unitCefr = bp.cefr,
                    nodeIndex = nIdx,
                    titleEn = titleEn,
                    titleTh = titleTh,
                    subtitleEn = subEn,
                    subtitleTh = subTh,
                    type = type,
                    status = effectiveStatus,
                    starsEarned = stars,
                    bestScorePercent = stored?.bestScorePercent ?: 0,
                    completionsCount = stored?.completionsCount ?: 0,
                    chestClaimed = stored?.chestClaimed ?: false,
                    chestCoinReward = 40 + uIdx * 15,
                    chestXpReward = 35 + uIdx * 10,
                    targetRoute = route
                )
            }

            val bossNode = nodes.lastOrNull()
            previousUnitCleared = (bossNode?.status == JourneyNodeStatus.COMPLETED ||
                bossNode?.status == JourneyNodeStatus.MASTERED) ||
                learned >= 12 ||
                (total > 0 && learned.toFloat() / total.toFloat() >= 0.15f)

            val nonChestNodes = nodes.filter { it.type != JourneyNodeType.TREASURE_CHEST }
            val starsEarned = nonChestNodes.sumOf { it.starsEarned }
            val starsTotal = nonChestNodes.size * 3

            JourneyUnitSection(
                cefrLevel = bp.cefr,
                sectionNumber = uIdx + 1,
                unitNumber = uIdx + 1,
                titleEn = bp.titleEn,
                titleTh = bp.titleTh,
                subtitleEn = bp.subtitleEn,
                subtitleTh = bp.subtitleTh,
                guidebookSummaryTh = bp.guidebookSummaryTh,
                guidebookSummaryEn = bp.guidebookSummaryEn,
                keyWordHints = bp.keyWordHints,
                accentColorHex = bp.accentHex,
                nodes = nodes,
                totalWords = total,
                learnedWords = learned,
                starsEarned = starsEarned,
                starsTotal = starsTotal,
                isUnlocked = unitUnlocked,
                courseTrackId = cleanTrack
            )
        }
    }

    fun findActiveJourneyNodeId(units: List<JourneyUnitSection>): String? {
        val allNodes = units.flatMap { it.nodes }
        return allNodes.firstOrNull {
            it.status == JourneyNodeStatus.AVAILABLE &&
                !(it.type == JourneyNodeType.TREASURE_CHEST && it.chestClaimed)
        }?.nodeId ?: allNodes.firstOrNull()?.nodeId
    }

    fun buildMonthlyBadges(
        year: Int,
        storedBadges: Map<String, StoredMonthlyBadge> = emptyMap()
    ): List<MonthlyBadge> {
        val meta = listOf(
            Triple(1, "January Sprout" to "หน่ออ่อนมกราคม", 0xFF55B987L),
            Triple(2, "February Heartwing" to "ปีกอุ่นกุมภาพันธ์", 0xFFE9708CL),
            Triple(3, "March Breeze" to "สายลมมีนาคม", 0xFF3E9DF6L),
            Triple(4, "April Songkran Sun" to "ตะวันเมษายน", 0xFFF5A044L),
            Triple(5, "May Blossom" to "ดอกไม้พฤษภาคม", 0xFFF3C75BL),
            Triple(6, "June Raindrop" to "หยาดฝนมรกตมิถุนายน", 0xFF3CB39BL),
            Triple(7, "July Starlight" to "แสงดาวกรกฎาคม", 0xFF8B63E6L),
            Triple(8, "August Harvest" to "รวงทองสิงหาคม", 0xFFE88D38L),
            Triple(9, "September Scholar" to "นักปราชญ์กันยายน", 0xFF4A90E2L),
            Triple(10, "October Lantern" to "โคมสว่างตุลาคม", 0xFFD97736L),
            Triple(11, "November Crown" to "มงกุฎพฤศจิกายน", 0xFFB06AE8L),
            Triple(12, "December Golden Wings" to "ปีกทองธันวาคม", 0xFFF5A044L)
        )
        return meta.map { (month, titles, hex) ->
            val id = "%04d-%02d".format(year, month)
            val saved = storedBadges[id]
            val xpProg = saved?.xpProgress ?: 0
            val xpTarget = saved?.xpTarget ?: 600
            val lessonProg = saved?.lessonsCompleted ?: 0
            val lessonTarget = saved?.lessonsTarget ?: 12
            val unlocked = saved?.isUnlocked ?: (xpProg >= xpTarget || lessonProg >= lessonTarget)
            MonthlyBadge(
                badgeId = id,
                year = year,
                month = month,
                titleEn = titles.first,
                titleTh = titles.second,
                themeColorHex = hex,
                xpProgress = xpProg,
                xpTarget = xpTarget,
                lessonsCompleted = lessonProg,
                lessonsTarget = lessonTarget,
                isUnlocked = unlocked,
                unlockedAtMs = saved?.unlockedAtMs
            )
        }
    }

    data class AchievementMetrics(
        val learnedWordsCount: Int = 0,
        val totalReviewsCompleted: Int = 0,
        val masteredWordsCount: Int = 0,
        val quizCorrectCount: Int = 0,
        val quizTotalCount: Int = 0,
        val quizSessionsCompleted: Int = 0,
        val perfectQuizzesCompleted: Int = 0,
        val pronunciationsPracticed: Int = 0,
        val currentStreak: Int = 0,
        val longestStreak: Int = 0,
        val favoritesCount: Int = 0,
        val customDecksCount: Int = 0,
        val level: Int = 1,
        val totalXp: Int = 0,
        val coins: Int = 0,
        val questsClaimedCount: Int = 0,
        val multiPosHeadwordsCount: Int = 0,
        val pickedCardsCount: Int = 0,
        val cefrLearnedCounts: Map<String, Int> = emptyMap(),
        val wordbookLearnedCounts: Map<String, Int> = emptyMap(),
        val posLearnedCounts: Map<PartOfSpeech, Int> = emptyMap(),
        val saCompletedLessonsCount: Int = 0,
        val saCompletedModulesCount: Int = 0,
        val saPassedExercisesCount: Int = 0,
        val saModulesCompletedIds: Set<String> = emptySet()
    )

    data class AchievementSpec(
        val id: String,
        val titleEn: String,
        val titleTh: String,
        val descEn: String,
        val descTh: String,
        val badgeIcon: String,
        val category: AchievementCategory,
        val tier: AchievementTier,
        val emblemShape: EmblemShape,
        val emblemSeed: Int,
        val target: Int,
        val progressSelector: (AchievementMetrics) -> Int
    )

    val achievementCatalog: List<AchievementSpec> by lazy { buildFullCatalog() }

    private fun tierForRatio(index: Int, total: Int): AchievementTier {
        val pct = index.toFloat() / total.coerceAtLeast(1).toFloat()
        return when {
            pct < 0.22f -> AchievementTier.BRONZE
            pct < 0.44f -> AchievementTier.SILVER
            pct < 0.65f -> AchievementTier.GOLD
            pct < 0.82f -> AchievementTier.EMERALD
            pct < 0.94f -> AchievementTier.SAPPHIRE
            else -> AchievementTier.MYTHIC
        }
    }

    private fun buildFullCatalog(): List<AchievementSpec> {
        val list = ArrayList<AchievementSpec>(1200)
        var seedCounter = 100

        // Preserve core legacy IDs seamlessly
        list += AchievementSpec(
            id = "first_pick",
            titleEn = "First Pick!",
            titleTh = "เปิดการ์ดใบแรก",
            descEn = "Reveal your very first flashcard",
            descTh = "เปิดดูคำแปลแฟลชการ์ดใบแรกของคุณ",
            badgeIcon = "auto_awesome",
            category = AchievementCategory.VOCABULARY,
            tier = AchievementTier.BRONZE,
            emblemShape = EmblemShape.STAR_BURST,
            emblemSeed = seedCounter++,
            target = 1,
            progressSelector = { maxOf(it.pickedCardsCount, it.learnedWordsCount) }
        )
        list += AchievementSpec(
            id = "ten_words",
            titleEn = "Curious Mind",
            titleTh = "นักสำรวจคำศัพท์ 10 คำ",
            descEn = "Learn 10 different word entries",
            descTh = "เรียนรู้คำศัพท์ครบ 10 รายการ",
            badgeIcon = "menu_book",
            category = AchievementCategory.VOCABULARY,
            tier = AchievementTier.BRONZE,
            emblemShape = EmblemShape.SHIELD,
            emblemSeed = seedCounter++,
            target = 10,
            progressSelector = { it.learnedWordsCount }
        )
        list += AchievementSpec(
            id = "streak_3",
            titleEn = "3-Day Spark",
            titleTh = "ไฟแรงต่อเนื่อง 3 วัน",
            descEn = "Keep a 3-day personal study streak",
            descTh = "เรียนต่อเนื่องติดต่อกัน 3 วัน",
            badgeIcon = "local_fire_department",
            category = AchievementCategory.STREAK,
            tier = AchievementTier.BRONZE,
            emblemShape = EmblemShape.CIRCLE,
            emblemSeed = seedCounter++,
            target = 3,
            progressSelector = { it.longestStreak }
        )
        list += AchievementSpec(
            id = "streak_7",
            titleEn = "Weekly Habit",
            titleTh = "วินัยรายสัปดาห์ 7 วัน",
            descEn = "Keep a 7-day personal study streak",
            descTh = "เรียนต่อเนื่องติดต่อกันครบ 7 วัน",
            badgeIcon = "bolt",
            category = AchievementCategory.STREAK,
            tier = AchievementTier.SILVER,
            emblemShape = EmblemShape.HEXAGON,
            emblemSeed = seedCounter++,
            target = 7,
            progressSelector = { it.longestStreak }
        )
        list += AchievementSpec(
            id = "quiz_ace",
            titleEn = "Quiz Ace",
            titleTh = "เซียนควิซ 100%",
            descEn = "Score 100% on a quiz session",
            descTh = "ทำคะแนนควิซเต็ม 100% ในรอบเดียว",
            badgeIcon = "workspace_premium",
            category = AchievementCategory.QUIZ,
            tier = AchievementTier.GOLD,
            emblemShape = EmblemShape.CROWN_CREST,
            emblemSeed = seedCounter++,
            target = 1,
            progressSelector = { it.perfectQuizzesCompleted }
        )
        list += AchievementSpec(
            id = "collector_5",
            titleEn = "Bookmark Buddy",
            titleTh = "นักสะสมคำโปรด",
            descEn = "Save 5 favorite word entries",
            descTh = "บันทึกคำโปรดครบ 5 คำ",
            badgeIcon = "favorite",
            category = AchievementCategory.COLLECTION,
            tier = AchievementTier.BRONZE,
            emblemShape = EmblemShape.ROSETTE,
            emblemSeed = seedCounter++,
            target = 5,
            progressSelector = { it.favoritesCount }
        )
        list += AchievementSpec(
            id = "pos_polymath",
            titleEn = "Grammar Explorer",
            titleTh = "ผู้เข้าใจหลายหน้าที่คำ",
            descEn = "Review 2 parts of speech for the same headword",
            descTh = "ทบทวนคำเดียวกันที่มีมากกว่า 1 ชนิดของคำ",
            badgeIcon = "style",
            category = AchievementCategory.GRAMMAR,
            tier = AchievementTier.SILVER,
            emblemShape = EmblemShape.DIAMOND,
            emblemSeed = seedCounter++,
            target = 1,
            progressSelector = { it.multiPosHeadwordsCount }
        )
        list += AchievementSpec(
            id = "level_3",
            titleEn = "Rising Star",
            titleTh = "ดาวรุ่งเลเวล 3",
            descEn = "Reach Level 3 in your personal journey",
            descTh = "พัฒนาตัวละครถึงระดับ Level 3",
            badgeIcon = "star",
            category = AchievementCategory.LEVEL_COINS,
            tier = AchievementTier.BRONZE,
            emblemShape = EmblemShape.STAR_BURST,
            emblemSeed = seedCounter++,
            target = 3,
            progressSelector = { it.level }
        )

        val shapes = EmblemShape.entries

        // 1. Vocabulary Learned (120 additional milestones -> up to 1,320)
        val vocabTargets = buildList {
            for (i in 1..30) if (i != 10) add(i)
            for (i in 35..150 step 5) add(i)
            for (i in 160..500 step 10) add(i)
            for (i in 525..1350 step 25) add(i)
        }.take(120)
        vocabTargets.forEachIndexed { idx, target ->
            list += AchievementSpec(
                id = "vocab_learned_$target",
                titleEn = "Word Collector $target",
                titleTh = "นักสะสมคำศัพท์ $target คำ",
                descEn = "Learn $target unique vocabulary entries",
                descTh = "เรียนรู้คำศัพท์สะสมครบ $target คำ",
                badgeIcon = "menu_book",
                category = AchievementCategory.VOCABULARY,
                tier = tierForRatio(idx, vocabTargets.size),
                emblemShape = shapes[(idx + 0) % shapes.size],
                emblemSeed = seedCounter++,
                target = target,
                progressSelector = { it.learnedWordsCount }
            )
        }

        // 2. Cards Picked in Flashcards (60)
        val pickTargets = ((1..25).map { it * 2 } + (6..40).map { it * 10 }).distinct().take(60)
        pickTargets.forEachIndexed { idx, target ->
            list += AchievementSpec(
                id = "flashcard_pick_$target",
                titleEn = "Card Flipper $target",
                titleTh = "นักเปิดแฟลชการ์ด $target ครั้ง",
                descEn = "Reveal & inspect $target flashcards",
                descTh = "พลิกดูแฟลชการ์ดสะสม $target ครั้ง",
                badgeIcon = "style",
                category = AchievementCategory.VOCABULARY,
                tier = tierForRatio(idx, pickTargets.size),
                emblemShape = shapes[(idx + 2) % shapes.size],
                emblemSeed = seedCounter++,
                target = target,
                progressSelector = { it.pickedCardsCount }
            )
        }

        // 3. Quiz Correct Answers (75) + Quiz Perfects & Sessions (35) = 110
        val quizCorrectTargets = buildList {
            addAll(1..20)
            for (i in 25..150 step 5) add(i)
            for (i in 175..600 step 25) add(i)
            for (i in 650..1200 step 50) add(i)
        }.take(75)
        quizCorrectTargets.forEachIndexed { idx, target ->
            list += AchievementSpec(
                id = "quiz_correct_$target",
                titleEn = "Quiz Sharpshooter $target",
                titleTh = "แม่นยำควิซ $target ข้อ",
                descEn = "Answer $target quiz questions correctly",
                descTh = "ตอบคำถามควิซถูกต้องสะสม $target ข้อ",
                badgeIcon = "quiz",
                category = AchievementCategory.QUIZ,
                tier = tierForRatio(idx, quizCorrectTargets.size),
                emblemShape = shapes[(idx + 1) % shapes.size],
                emblemSeed = seedCounter++,
                target = target,
                progressSelector = { it.quizCorrectCount }
            )
        }

        val sessionTargets = (1..20).toList()
        sessionTargets.forEachIndexed { idx, target ->
            list += AchievementSpec(
                id = "quiz_session_$target",
                titleEn = "Quiz Challenger $target",
                titleTh = "ผู้ท้าทายควิซ $target รอบ",
                descEn = "Complete $target full quiz sessions",
                descTh = "เล่นควิซจบครบ $target รอบ",
                badgeIcon = "emoji_events",
                category = AchievementCategory.QUIZ,
                tier = tierForRatio(idx, sessionTargets.size),
                emblemShape = shapes[(idx + 3) % shapes.size],
                emblemSeed = seedCounter++,
                target = target,
                progressSelector = { it.quizSessionsCompleted }
            )
        }

        val perfectTargets = listOf(2, 3, 5, 7, 10, 15, 20, 25, 30, 40, 50, 65, 80, 100, 150)
        perfectTargets.forEachIndexed { idx, target ->
            list += AchievementSpec(
                id = "quiz_perfect_$target",
                titleEn = "Flawless Streak $target",
                titleTh = "ควิซไร้พ่าย $target รอบ",
                descEn = "Score 100% accuracy in $target quiz rounds",
                descTh = "ทำคะแนนเต็ม 100% ได้ครบ $target รอบ",
                badgeIcon = "workspace_premium",
                category = AchievementCategory.QUIZ,
                tier = tierForRatio(idx, perfectTargets.size),
                emblemShape = EmblemShape.CROWN_CREST,
                emblemSeed = seedCounter++,
                target = target,
                progressSelector = { it.perfectQuizzesCompleted }
            )
        }

        // 4. Streaks (75)
        val streakTargets = buildList {
            for (d in 1..30) if (d != 3 && d != 7) add(d)
            for (d in 35..180 step 5) add(d)
            for (d in 190..365 step 10) add(d)
        }.take(75)
        streakTargets.forEachIndexed { idx, target ->
            list += AchievementSpec(
                id = "streak_day_$target",
                titleEn = "$target-Day Flame",
                titleTh = "สถิติต่อเนื่อง $target วัน",
                descEn = "Maintain a study streak of $target days",
                descTh = "ฝึกฝนภาษาอังกฤษต่อเนื่องครบ $target วัน",
                badgeIcon = "local_fire_department",
                category = AchievementCategory.STREAK,
                tier = tierForRatio(idx, streakTargets.size),
                emblemShape = shapes[(idx + 4) % shapes.size],
                emblemSeed = seedCounter++,
                target = target,
                progressSelector = { it.longestStreak }
            )
        }

        // 5. Pronunciation Studio (80)
        val pronTargets = buildList {
            addAll(1..25)
            for (i in 30..150 step 5) add(i)
            for (i in 175..500 step 25) add(i)
            for (i in 550..1300 step 50) add(i)
        }.take(80)
        pronTargets.forEachIndexed { idx, target ->
            list += AchievementSpec(
                id = "pron_practice_$target",
                titleEn = "Voice Artist $target",
                titleTh = "นักฝึกออกเสียง $target คำ",
                descEn = "Practice pronunciation for $target words",
                descTh = "ฝึกออกเสียงคำศัพท์ครบ $target ครั้ง",
                badgeIcon = "graphic_eq",
                category = AchievementCategory.PRONUNCIATION,
                tier = tierForRatio(idx, pronTargets.size),
                emblemShape = shapes[(idx + 5) % shapes.size],
                emblemSeed = seedCounter++,
                target = target,
                progressSelector = { it.pronunciationsPracticed }
            )
        }

        // 6. SRS Reviews & Mastered Words (110)
        val srsTargets = buildList {
            addAll(1..20)
            for (i in 25..200 step 5) add(i)
            for (i in 225..800 step 25) add(i)
            for (i in 850..1500 step 50) add(i)
        }.take(70)
        srsTargets.forEachIndexed { idx, target ->
            list += AchievementSpec(
                id = "srs_review_$target",
                titleEn = "Memory Guard $target",
                titleTh = "นักทบทวน SRS $target ครั้ง",
                descEn = "Complete $target spaced-repetition reviews",
                descTh = "ทบทวนความจำด้วยระบบ SRS สะสม $target ครั้ง",
                badgeIcon = "psychology",
                category = AchievementCategory.SRS,
                tier = tierForRatio(idx, srsTargets.size),
                emblemShape = shapes[(idx + 6) % shapes.size],
                emblemSeed = seedCounter++,
                target = target,
                progressSelector = { it.totalReviewsCompleted }
            )
        }

        val masteredTargets = buildList {
            addAll(1..15)
            for (i in 20..120 step 5) add(i)
            for (i in 150..500 step 25) add(i)
        }.take(40)
        masteredTargets.forEachIndexed { idx, target ->
            list += AchievementSpec(
                id = "srs_mastered_$target",
                titleEn = "Long-Term Master $target",
                titleTh = "จำแม่นระยะยาว $target คำ",
                descEn = "Master $target words via multiple SRS intervals",
                descTh = "ทบทวนคำศัพท์จนจำแม่นขึ้นใจ $target คำ",
                badgeIcon = "verified",
                category = AchievementCategory.SRS,
                tier = tierForRatio(idx, masteredTargets.size),
                emblemShape = EmblemShape.SHIELD,
                emblemSeed = seedCounter++,
                target = target,
                progressSelector = { it.masteredWordsCount }
            )
        }

        // 7. Wordbooks Mastery: 15 Wordbooks x 22 tiers = 330 Achievements!
        val bookTiers = listOf(1, 2, 3, 5, 8, 10, 12, 15, 20, 25, 30, 40, 50, 60, 75, 90, 110, 130, 160, 200, 250, 300)
        WordbookCatalog.allWordbooks.forEachIndexed { bookIdx, book ->
            bookTiers.forEachIndexed { tierIdx, target ->
                list += AchievementSpec(
                    id = "book_${book.id}_$target",
                    titleEn = "${book.shortLabel} Scholar $target",
                    titleTh = "คลัง ${book.shortLabel} $target คำ",
                    descEn = "Learn $target words from ${book.displayName}",
                    descTh = "เรียนรู้คำศัพท์จากชุด ${book.shortLabel} ครบ $target คำ",
                    badgeIcon = "auto_stories",
                    category = AchievementCategory.WORDBOOKS,
                    tier = tierForRatio(tierIdx, bookTiers.size),
                    emblemShape = shapes[(bookIdx + tierIdx) % shapes.size],
                    emblemSeed = seedCounter++,
                    target = target,
                    progressSelector = { it.wordbookLearnedCounts[book.id] ?: 0 }
                )
            }
        }

        // 8. CEFR Realms A1..C2: 6 Levels x 20 tiers = 120 Achievements!
        val cefrTiers = listOf(1, 3, 5, 8, 10, 15, 20, 25, 35, 45, 60, 75, 90, 110, 130, 150, 175, 200, 225, 250)
        WordbookCatalog.cefrLevels.forEachIndexed { cIdx, level ->
            cefrTiers.forEachIndexed { tierIdx, target ->
                list += AchievementSpec(
                    id = "cefr_${level}_$target",
                    titleEn = "CEFR $level Pioneer $target",
                    titleTh = "ผู้พิชิต $level ครบ $target คำ",
                    descEn = "Learn $target vocabulary words at CEFR $level",
                    descTh = "เรียนรู้คำศัพท์ระดับ $level สะสมครบ $target คำ",
                    badgeIcon = "explore",
                    category = AchievementCategory.CEFR,
                    tier = tierForRatio(tierIdx, cefrTiers.size),
                    emblemShape = shapes[(cIdx * 2 + tierIdx) % shapes.size],
                    emblemSeed = seedCounter++,
                    target = target,
                    progressSelector = { it.cefrLearnedCounts[level] ?: 0 }
                )
            }
        }

        // 9. Part of Speech Mastery: 8 POS x 14 tiers = 112 Achievements!
        val posTiers = listOf(1, 3, 5, 10, 15, 20, 30, 40, 50, 75, 100, 150, 200, 250)
        PartOfSpeech.entries.forEachIndexed { pIdx, pos ->
            posTiers.forEachIndexed { tierIdx, target ->
                list += AchievementSpec(
                    id = "pos_${pos.name.lowercase()}_$target",
                    titleEn = "${pos.label.replaceFirstChar { it.uppercase() }} Guru $target",
                    titleTh = "เชี่ยวชาญ ${pos.shortCode} $target คำ",
                    descEn = "Learn $target ${pos.label} entries",
                    descTh = "เรียนรู้คำชนิด ${pos.label} ครบ $target คำ",
                    badgeIcon = "category",
                    category = AchievementCategory.GRAMMAR,
                    tier = tierForRatio(tierIdx, posTiers.size),
                    emblemShape = shapes[(pIdx + tierIdx + 1) % shapes.size],
                    emblemSeed = seedCounter++,
                    target = target,
                    progressSelector = { it.posLearnedCounts[pos] ?: 0 }
                )
            }
        }

        // 10. Collection, Favorites, Levels, XP, Coins & Missions (110+)
        val favTargets = listOf(1, 2, 3, 10, 15, 20, 25, 35, 50, 75, 100, 150, 200, 300, 500)
        favTargets.forEachIndexed { idx, target ->
            list += AchievementSpec(
                id = "fav_count_$target",
                titleEn = "Heart Keeper $target",
                titleTh = "คลังหัวใจ $target คำ",
                descEn = "Favorite $target words in your library",
                descTh = "กดถูกใจคำศัพท์สะสม $target คำ",
                badgeIcon = "favorite",
                category = AchievementCategory.COLLECTION,
                tier = tierForRatio(idx, favTargets.size),
                emblemShape = EmblemShape.ROSETTE,
                emblemSeed = seedCounter++,
                target = target,
                progressSelector = { it.favoritesCount }
            )
        }

        val deckTargets = listOf(1, 2, 3, 5, 7, 10, 15, 20, 25, 30)
        deckTargets.forEachIndexed { idx, target ->
            list += AchievementSpec(
                id = "custom_decks_$target",
                titleEn = "Deck Architect $target",
                titleTh = "นักจัดชุดคำศัพท์ $target ชุด",
                descEn = "Create $target personal vocabulary decks",
                descTh = "สร้างชุดคำศัพท์ส่วนตัวครบ $target ชุด",
                badgeIcon = "collections_bookmark",
                category = AchievementCategory.COLLECTION,
                tier = tierForRatio(idx, deckTargets.size),
                emblemShape = EmblemShape.BANNER,
                emblemSeed = seedCounter++,
                target = target,
                progressSelector = { it.customDecksCount }
            )
        }

        val levelTargets = (2..35).filter { it != 3 }
        levelTargets.forEachIndexed { idx, target ->
            list += AchievementSpec(
                id = "player_level_$target",
                titleEn = "Rank Level $target",
                titleTh = "นักผจญภัย Level $target",
                descEn = "Level up your profile to Level $target",
                descTh = "อัปเลเวลผู้เล่นถึงระดับ $target",
                badgeIcon = "star",
                category = AchievementCategory.LEVEL_COINS,
                tier = tierForRatio(idx, levelTargets.size),
                emblemShape = shapes[(idx + 3) % shapes.size],
                emblemSeed = seedCounter++,
                target = target,
                progressSelector = { it.level }
            )
        }

        val xpTargets = listOf(50, 100, 200, 350, 500, 750, 1000, 1500, 2000, 3000, 5000, 7500, 10000, 15000, 20000, 30000, 50000)
        xpTargets.forEachIndexed { idx, target ->
            list += AchievementSpec(
                id = "xp_total_$target",
                titleEn = "XP Legend $target",
                titleTh = "สะสมพลัง $target XP",
                descEn = "Earn $target total XP across all modes",
                descTh = "สะสมประสบการณ์รวมครบ $target XP",
                badgeIcon = "bolt",
                category = AchievementCategory.LEVEL_COINS,
                tier = tierForRatio(idx, xpTargets.size),
                emblemShape = EmblemShape.DIAMOND,
                emblemSeed = seedCounter++,
                target = target,
                progressSelector = { it.totalXp }
            )
        }

        val coinTargets = listOf(20, 50, 100, 150, 250, 400, 600, 800, 1000, 1500, 2500, 4000, 6000, 10000)
        coinTargets.forEachIndexed { idx, target ->
            list += AchievementSpec(
                id = "coins_total_$target",
                titleEn = "Gold Hoard $target",
                titleTh = "นักสะสม $target เหรียญ",
                descEn = "Collect $target Vocabloom Coins",
                descTh = "สะสมเหรียญ Vocabloom ครบ $target เหรียญ",
                badgeIcon = "monetization_on",
                category = AchievementCategory.LEVEL_COINS,
                tier = tierForRatio(idx, coinTargets.size),
                emblemShape = EmblemShape.CIRCLE,
                emblemSeed = seedCounter++,
                target = target,
                progressSelector = { it.coins }
            )
        }

        val questTargets = listOf(1, 3, 5, 10, 15, 20, 30, 50, 75, 100, 150, 200)
        questTargets.forEachIndexed { idx, target ->
            list += AchievementSpec(
                id = "quests_claimed_$target",
                titleEn = "Mission Hero $target",
                titleTh = "ผู้พิชิตภารกิจ $target ครั้ง",
                descEn = "Complete and claim $target daily missions",
                descTh = "ทำภารกิจรายวันและรับรางวัลครบ $target ครั้ง",
                badgeIcon = "flag",
                category = AchievementCategory.LEVEL_COINS,
                tier = tierForRatio(idx, questTargets.size),
                emblemShape = EmblemShape.BANNER,
                emblemSeed = seedCounter++,
                target = target,
                progressSelector = { it.questsClaimedCount }
            )
        }

        list += SoundAcademyAchievements.buildSpecs(seedCounter)
        seedCounter += 11

        return list
    }

    fun evaluateNewAchievementUnlocks(
        alreadyUnlockedIds: Set<String>,
        metrics: AchievementMetrics
    ): List<String> {
        val newlyUnlocked = ArrayList<String>()
        for (spec in achievementCatalog) {
            if (spec.id !in alreadyUnlockedIds) {
                val progress = spec.progressSelector(metrics)
                if (progress >= spec.target) {
                    newlyUnlocked.add(spec.id)
                }
            }
        }
        return newlyUnlocked
    }

    fun buildAchievementsList(
        unlockedMap: Map<String, Long>,
        metrics: AchievementMetrics = AchievementMetrics()
    ): List<Achievement> {
        return achievementCatalog.map { spec ->
            val unlockedAt = unlockedMap[spec.id]
            val current = spec.progressSelector(metrics).coerceAtMost(spec.target)
            Achievement(
                id = spec.id,
                title = spec.titleEn,
                titleTh = spec.titleTh,
                description = spec.descEn,
                descriptionTh = spec.descTh,
                badgeIcon = spec.badgeIcon,
                category = spec.category,
                tier = spec.tier,
                emblemShape = spec.emblemShape,
                emblemSeed = spec.emblemSeed,
                progressCurrent = if (unlockedAt != null) spec.target else current,
                progressTarget = spec.target,
                isUnlocked = unlockedAt != null,
                unlockedAtMs = unlockedAt
            )
        }
    }
}
