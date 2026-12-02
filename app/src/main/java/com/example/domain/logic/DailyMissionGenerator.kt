package com.example.domain.logic

import com.example.domain.model.MissionTemplate
import com.example.domain.model.QuestDifficulty
import com.example.domain.model.QuestProgress
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.random.Random

/**
 * Generates non-repeating, context-aware Daily Missions from a 54-template library
 * across 17 categories, seeded by Asia/Bangkok cycle date and previous mission IDs.
 */
object DailyMissionGenerator {

    data class PlayerMissionContext(
        val learnedCount: Int = 0,
        val dueReviewsCount: Int = 0,
        val lastActiveDate: String? = null,
        val todayDate: String = RewardConfig.currentBangkokDate(),
        val yesterdayMissionIds: Set<String> = emptySet(),
        val recentMissionIds: Set<String> = emptySet(),
        val installedWordbookIds: Set<String> = emptySet()
    ) {
        val daysSinceLastActive: Int
            get() {
                val prev = lastActiveDate ?: return 0
                return try {
                    ChronoUnit.DAYS.between(LocalDate.parse(prev), LocalDate.parse(todayDate)).toInt().coerceAtLeast(0)
                } catch (_: Exception) {
                    0
                }
            }
    }

    /**
     * 54 distinct mission templates spanning 17 gameplay & learning categories.
     */
    val allTemplates: List<MissionTemplate> by lazy { buildTemplates() }

    fun generateDailyMissions(
        ctx: PlayerMissionContext,
        desiredCount: Int = 4
    ): List<QuestProgress> {
        val eligible = allTemplates.filter { tpl ->
            val okLearned = ctx.learnedCount >= tpl.minLearnedRequired
            val okSrs = !tpl.requiresSrsDue || ctx.dueReviewsCount > 0 || ctx.learnedCount >= 3
            val okComeback = tpl.requiresComebackDays == 0 || ctx.daysSinceLastActive >= tpl.requiresComebackDays
            okLearned && okSrs && okComeback
        }

        // Strict non-repeat filter against yesterday + recent days
        val freshPool = eligible.filter { it.templateId !in ctx.yesterdayMissionIds && it.templateId !in ctx.recentMissionIds }
            .ifEmpty { eligible.filter { it.templateId !in ctx.yesterdayMissionIds } }
            .ifEmpty { eligible }

        val seed = ctx.todayDate.hashCode().toLong() * 31L + ctx.learnedCount
        val rng = Random(seed)

        val chosen = mutableListOf<MissionTemplate>()
        val usedCategories = mutableSetOf<String>()

        fun pickFrom(pool: List<MissionTemplate>, difficulty: QuestDifficulty?) {
            val candidates = pool.filter { t ->
                (difficulty == null || t.difficulty == difficulty) &&
                    t.templateId !in chosen.map { it.templateId } &&
                    t.category !in usedCategories
            }.ifEmpty {
                pool.filter { t ->
                    (difficulty == null || t.difficulty == difficulty) &&
                        t.templateId !in chosen.map { it.templateId }
                }
            }
            if (candidates.isNotEmpty()) {
                val selected = candidates[rng.nextInt(candidates.size)]
                chosen += selected
                usedCategories += selected.category
            }
        }

        // Balanced mix: 1 Easy, 2 Medium (one pronunciation/quiz/srs friendly), 1 Hard
        pickFrom(freshPool, QuestDifficulty.EASY)
        pickFrom(freshPool, QuestDifficulty.MEDIUM)
        pickFrom(freshPool, QuestDifficulty.MEDIUM)
        pickFrom(freshPool, QuestDifficulty.HARD)

        while (chosen.size < desiredCount && chosen.size < freshPool.size) {
            pickFrom(freshPool, null)
        }

        return chosen.map { tpl ->
            QuestProgress(
                questId = tpl.templateId,
                cycleDate = ctx.todayDate,
                title = tpl.titleTh,
                description = tpl.descriptionTh,
                targetCount = tpl.targetCount,
                currentCount = 0,
                xpReward = tpl.xpReward,
                coinReward = tpl.coinReward,
                difficulty = tpl.difficulty,
                isClaimed = false
            )
        }
    }

    /**
     * Maps raw player activity metrics to matching dynamic daily quest progress increments.
     */
    fun matchesActivity(questId: String, activityMetricKey: String): Boolean {
        val tpl = allTemplates.firstOrNull { it.templateId == questId }
        if (tpl != null) {
            return tpl.activityMetricKey == activityMetricKey ||
                (tpl.activityMetricKey == "ANY_STUDY" && activityMetricKey in setOf("PICK_CARDS", "SRS_REVIEW", "QUIZ_ANSWER", "PRONUNCIATION", "SOUND_ACADEMY"))
        }
        // Fallback compatibility with legacy quest IDs
        return when (questId) {
            "quest_pick_cards" -> activityMetricKey == "PICK_CARDS"
            "quest_quiz_answers" -> activityMetricKey == "QUIZ_ANSWER"
            "quest_pronunciation" -> activityMetricKey == "PRONUNCIATION"
            "quest_srs_reviews" -> activityMetricKey == "SRS_REVIEW"
            else -> false
        }
    }

    private fun buildTemplates(): List<MissionTemplate> = listOf(
        // 1. Vocabulary Learning (4)
        MissionTemplate("m_vocab_5", "VOCABULARY_LEARN", QuestDifficulty.EASY, "เรียนรู้คำใหม่ 5 คำ", "Learn 5 Words", "เปิดดูและทำความเข้าใจคำศัพท์ 5 คำ", "Inspect and learn 5 vocabulary cards", "PICK_CARDS", 5, 35, 15),
        MissionTemplate("m_vocab_10", "VOCABULARY_LEARN", QuestDifficulty.EASY, "นักสำรวจคำศัพท์ 10 คำ", "Explore 10 Words", "เปิดดูและเรียนรู้คำศัพท์ 10 คำ", "Reveal 10 vocabulary cards today", "PICK_CARDS", 10, 50, 22),
        MissionTemplate("m_vocab_18", "VOCABULARY_LEARN", QuestDifficulty.MEDIUM, "เติมคลังสมอง 18 คำ", "Study 18 Cards", "เรียนรู้คำศัพท์หลากหลายคำในวันนี้ 18 คำ", "Learn 18 vocabulary items", "PICK_CARDS", 18, 75, 32, minLearnedRequired = 10),
        MissionTemplate("m_vocab_30", "VOCABULARY_LEARN", QuestDifficulty.HARD, "มาราธอนคำศัพท์ 30 คำ", "30-Card Marathon", "เปิดและทบทวนคำศัพท์ครบ 30 คำในวันเดียว", "Complete 30 flashcard reveals today", "PICK_CARDS", 30, 110, 48, minLearnedRequired = 25),

        // 2. Quick Review / Flashcard Recall (3)
        MissionTemplate("m_recall_8", "QUICK_RECALL", QuestDifficulty.EASY, "ทบทวนไว 8 ครั้ง", "Quick Recall 8", "ทบทวนแฟลชการ์ดหรือ SRS 8 ครั้ง", "Complete 8 quick card reviews", "ANY_STUDY", 8, 40, 18),
        MissionTemplate("m_recall_15", "QUICK_RECALL", QuestDifficulty.MEDIUM, "อุ่นเครื่องสมอง 15 ครั้ง", "Brain Warmup 15", "ฝึกเรียนรู้รวม 15 ครั้งในโหมดใดก็ได้", "Complete 15 learning actions", "ANY_STUDY", 15, 65, 28),
        MissionTemplate("m_recall_25", "QUICK_RECALL", QuestDifficulty.HARD, "ฝึกเข้มตลอดวัน 25 ครั้ง", "All-Day Focus 25", "ฝึกเรียนรู้สะสม 25 ครั้งในวันนี้", "Complete 25 total learning interactions", "ANY_STUDY", 25, 95, 42, minLearnedRequired = 15),

        // 3. Quiz Challenge (4)
        MissionTemplate("m_quiz_5", "QUIZ_CHALLENGE", QuestDifficulty.EASY, "ตอบควิซถูก 5 ข้อ", "Quiz 5 Correct", "ตอบคำถามควิซถูกต้องอย่างน้อย 5 ข้อ", "Answer 5 quiz questions correctly", "QUIZ_ANSWER", 5, 45, 20),
        MissionTemplate("m_quiz_10", "QUIZ_CHALLENGE", QuestDifficulty.MEDIUM, "สายฟ้าควิซ 10 ข้อ", "Quiz 10 Correct", "พิชิตคำถามควิซให้ถูก 10 ข้อ", "Answer 10 quiz questions correctly", "QUIZ_ANSWER", 10, 70, 30),
        MissionTemplate("m_quiz_15", "QUIZ_CHALLENGE", QuestDifficulty.HARD, "มือแม่นควิซ 15 ข้อ", "Quiz Sharpshooter 15", "ตอบคำถามควิซถูก 15 ข้อในวันนี้", "Get 15 quiz answers right", "QUIZ_ANSWER", 15, 95, 44, minLearnedRequired = 15),
        MissionTemplate("m_quiz_round_2", "QUIZ_CHALLENGE", QuestDifficulty.MEDIUM, "พิชิตควิซ 2 รอบ", "Finish 2 Quiz Rounds", "เล่นโหมดควิซให้จบ 2 รอบ", "Finish 2 full quiz rounds", "QUIZ_SESSION", 2, 75, 34),

        // 4. Accuracy Challenge (3)
        MissionTemplate("m_acc_perfect_1", "ACCURACY", QuestDifficulty.MEDIUM, "ควิซเป๊ะ 100% (1 รอบ)", "Flawless Quiz Round", "ทำคะแนนควิซเต็ม 100% อย่างน้อย 1 รอบ", "Score 100% on a quiz session", "QUIZ_PERFECT", 1, 80, 38),
        MissionTemplate("m_acc_perfect_2", "ACCURACY", QuestDifficulty.HARD, "ไร้ที่ติ 100% (2 รอบ)", "Double Flawless Quiz", "ทำคะแนนควิซเต็ม 100% สองรอบในวันนี้", "Score 100% on 2 quiz rounds", "QUIZ_PERFECT", 2, 120, 55, minLearnedRequired = 20),
        MissionTemplate("m_acc_streak_6", "ACCURACY", QuestDifficulty.MEDIUM, "ตอบถูกต่อเนื่องในควิซ", "Steady Accuracy 6", "ตอบคำถามควิซให้ถูก 6 ข้อ", "Answer 6 quiz items accurately", "QUIZ_ANSWER", 6, 55, 24),

        // 5. Speed / Sprint Challenge (3)
        MissionTemplate("m_sprint_pick_12", "SPEED_CHALLENGE", QuestDifficulty.MEDIUM, "สปรินต์คำศัพท์ 12 คำ", "Word Sprint 12", "เปิดเรียนรู้แฟลชการ์ดต่อเนื่อง 12 คำ", "Reveal 12 cards swiftly", "PICK_CARDS", 12, 60, 26),
        MissionTemplate("m_sprint_quiz_8", "SPEED_CHALLENGE", QuestDifficulty.MEDIUM, "สปีดควิซ 8 ข้อ", "Speed Quiz 8", "ทำควิซให้ถูกครบ 8 ข้ออย่างรวดเร็ว", "Answer 8 quiz questions correctly", "QUIZ_ANSWER", 8, 65, 28),
        MissionTemplate("m_sprint_srs_12", "SPEED_CHALLENGE", QuestDifficulty.HARD, "สปรินต์ความจำ 12 คำ", "Memory Sprint 12", "ทบทวน SRS 12 คำแบบต่อเนื่อง", "Review 12 SRS cards", "SRS_REVIEW", 12, 90, 40, requiresSrsDue = true),

        // 6. Pronunciation Practice (4)
        MissionTemplate("m_pron_3", "PRONUNCIATION", QuestDifficulty.EASY, "ฝึกออกเสียง 3 คำ", "Speak 3 Words", "ฝึกฟังและพูดออกเสียงคำศัพท์ 3 คำ", "Practice pronunciation for 3 words", "PRONUNCIATION", 3, 45, 20),
        MissionTemplate("m_pron_6", "PRONUNCIATION", QuestDifficulty.MEDIUM, "เสียงใสชัดเป๊ะ 6 คำ", "Clear Voice 6", "ฝึกออกเสียงภาษาอังกฤษให้ครบ 6 คำ", "Practice speaking 6 words", "PRONUNCIATION", 6, 70, 30),
        MissionTemplate("m_pron_10", "PRONUNCIATION", QuestDifficulty.HARD, "สตูดิโอเสียง 10 คำ", "Voice Studio 10", "ฝึกออกเสียงในสตูดิโอครบ 10 คำ", "Complete 10 pronunciation checks", "PRONUNCIATION", 10, 100, 45, minLearnedRequired = 8),
        MissionTemplate("m_pron_15", "PRONUNCIATION", QuestDifficulty.HARD, "นักพากย์ตัวจริง 15 คำ", "Master Speaker 15", "ฝึกพูดออกเสียงครบ 15 คำในวันนี้", "Practice speaking 15 words today", "PRONUNCIATION", 15, 130, 58, minLearnedRequired = 20),

        // 7. CEFR Focus (3)
        MissionTemplate("m_cefr_a1_a2", "CEFR_FOCUS", QuestDifficulty.EASY, "ปูพื้นฐานศัพท์ 7 คำ", "CEFR Foundation 7", "เรียนรู้หรือทบทวนคำศัพท์พื้นฐาน 7 คำ", "Learn or review 7 core CEFR words", "PICK_CARDS", 7, 45, 20),
        MissionTemplate("m_cefr_b1_b2", "CEFR_FOCUS", QuestDifficulty.MEDIUM, "ไต่ระดับ B1-B2 วันละ 9 คำ", "CEFR Intermediate 9", "เปิดเรียนรู้คำศัพท์ระดับกลาง 9 คำ", "Study 9 intermediate words", "PICK_CARDS", 9, 65, 28, minLearnedRequired = 15),
        MissionTemplate("m_cefr_master", "CEFR_FOCUS", QuestDifficulty.HARD, "ลุยคลังคำขั้นสูง 14 คำ", "CEFR Mastery 14", "ฝึกฝนคำศัพท์ท้าทาย 14 คำ", "Study 14 vocabulary entries", "PICK_CARDS", 14, 90, 38, minLearnedRequired = 30),

        // 8. Category / Wordbook Focus (3)
        MissionTemplate("m_book_exam", "WORDBOOK_FOCUS", QuestDifficulty.MEDIUM, "เก็บคลังข้อสอบ 8 คำ", "Exam Prep 8", "เรียนรู้คำศัพท์ชุดเตรียมสอบ 8 คำ", "Study 8 vocabulary cards for exams", "PICK_CARDS", 8, 55, 24),
        MissionTemplate("m_book_daily", "WORDBOOK_FOCUS", QuestDifficulty.EASY, "ศัพท์ใช้จริงทุกวัน 6 คำ", "Daily Life Words 6", "เรียนรู้คำศัพท์ชีวิตประจำวัน 6 คำ", "Learn 6 everyday words", "PICK_CARDS", 6, 40, 18),
        MissionTemplate("m_book_oxford", "WORDBOOK_FOCUS", QuestDifficulty.MEDIUM, "ตามรอยคลัง Oxford 12 คำ", "Core Wordbook 12", "ศึกษาคำศัพท์สำคัญ 12 คำ", "Study 12 key lexicon words", "PICK_CARDS", 12, 70, 30, minLearnedRequired = 10),

        // 9. SRS Due Clearing (4)
        MissionTemplate("m_srs_5", "SRS_CLEARING", QuestDifficulty.EASY, "ทบทวน SRS 5 คำ", "Clear 5 SRS Due", "ทบทวนความจำด้วยระบบ SRS 5 ครั้ง", "Complete 5 SRS memory reviews", "SRS_REVIEW", 5, 45, 20, requiresSrsDue = true),
        MissionTemplate("m_srs_10", "SRS_CLEARING", QuestDifficulty.MEDIUM, "รักษาความจำ SRS 10 คำ", "Clear 10 SRS Due", "ทบทวนคำที่ถึงกำหนดด้วย SRS 10 ครั้ง", "Complete 10 SRS reviews", "SRS_REVIEW", 10, 75, 34, requiresSrsDue = true),
        MissionTemplate("m_srs_15", "SRS_CLEARING", QuestDifficulty.HARD, "กวาดเรียบ SRS 15 คำ", "Clear 15 SRS Due", "เคลียร์คิวทบทวนความจำ SRS 15 ครั้ง", "Complete 15 SRS reviews", "SRS_REVIEW", 15, 105, 48, requiresSrsDue = true),
        MissionTemplate("m_srs_20", "SRS_CLEARING", QuestDifficulty.HARD, "ผู้พิทักษ์ความจำ 20 คำ", "Memory Fortress 20", "ทบทวน SRS ครบ 20 ครั้ง", "Finish 20 SRS repetitions", "SRS_REVIEW", 20, 130, 56, requiresSrsDue = true, minLearnedRequired = 20),

        // 10. Custom Deck Study (3)
        MissionTemplate("m_custom_fav_5", "CUSTOM_DECK", QuestDifficulty.EASY, "บันทึกคำโปรด 2 คำ", "Bookmark 2 Favorites", "กดหัวใจเก็บคำศัพท์ที่ชอบเพิ่ม 2 คำ", "Bookmark 2 favorite vocabulary cards", "FAVORITE_ADD", 2, 35, 15),
        MissionTemplate("m_custom_study_8", "CUSTOM_DECK", QuestDifficulty.MEDIUM, "ทบทวนชุดคำที่ชอบ 8 คำ", "Favorite Study 8", "เรียนรู้คำศัพท์ที่บันทึกไว้หรือคำใหม่ 8 คำ", "Review 8 chosen vocabulary cards", "ANY_STUDY", 8, 50, 22),
        MissionTemplate("m_custom_mix_12", "CUSTOM_DECK", QuestDifficulty.MEDIUM, "จัดชุดฝึกเอง 12 ครั้ง", "Personal Mix 12", "ฝึกเรียนรู้คำศัพท์ในแบบของคุณ 12 ครั้ง", "Complete 12 personal study actions", "ANY_STUDY", 12, 65, 28, minLearnedRequired = 10),

        // 11. Mixed Mode Mastery (3)
        MissionTemplate("m_mix_quiz_pron", "MIXED_MASTERY", QuestDifficulty.MEDIUM, "ผสมผสาน: ฝึกทักษะ 10 ครั้ง", "Balanced Study 10", "ทำกิจกรรมเรียนคำศัพท์รวม 10 ครั้ง", "Complete 10 mixed learning actions", "ANY_STUDY", 10, 60, 26),
        MissionTemplate("m_mix_tri", "MIXED_MASTERY", QuestDifficulty.HARD, "ครบเครื่องสามสาย 20 ครั้ง", "Tri-Mode Mastery 20", "เรียนรู้ ควิซ และออกเสียงรวม 20 ครั้ง", "Complete 20 activities across modes", "ANY_STUDY", 20, 95, 42, minLearnedRequired = 12),
        MissionTemplate("m_mix_daily_30", "MIXED_MASTERY", QuestDifficulty.HARD, "สุดยอดนักเรียน 30 ครั้ง", "Master Learner 30", "สะสมกิจกรรมเรียนรู้รวม 30 ครั้งในวันนี้", "Complete 30 total study actions", "ANY_STUDY", 30, 135, 60, minLearnedRequired = 30),

        // 12. Streak Builder (3)
        MissionTemplate("m_streak_ignite", "STREAK_BUILDER", QuestDifficulty.EASY, "จุดไฟความต่อเนื่องวันนี้", "Keep Streak Alive", "เรียนรู้อย่างน้อย 4 คำเพื่อต่อสถิติประจำวัน", "Complete 4 study steps to guard your streak", "ANY_STUDY", 4, 40, 18),
        MissionTemplate("m_streak_solid", "STREAK_BUILDER", QuestDifficulty.MEDIUM, "สะสมวินัย 12 คำวันนี้", "Disciplined Day 12", "ฝึกฝนคำศัพท์ 12 ครั้งเพื่อเสริมวินัย", "Finish 12 study steps today", "ANY_STUDY", 12, 65, 28),
        MissionTemplate("m_streak_fire", "STREAK_BUILDER", QuestDifficulty.HARD, "ไฟแรงต่อเนื่อง 22 ครั้ง", "Unstoppable Flame 22", "ฝึกเรียนรู้ 22 ครั้งอย่างไม่หยุดยั้ง", "Finish 22 study steps today", "ANY_STUDY", 22, 100, 44, minLearnedRequired = 15),

        // 13. Comeback / Recovery (3)
        MissionTemplate("m_comeback_easy", "COMEBACK_RECOVERY", QuestDifficulty.EASY, "ยินดีต้อนรับกลับมา! อุ่นเครื่อง 4 คำ", "Welcome Back Warmup 4", "ทบทวนหรือเปิดคำศัพท์เบาๆ 4 คำเพื่อเริ่มต้นใหม่", "Ease back in with 4 card studies", "ANY_STUDY", 4, 55, 28, requiresComebackDays = 2),
        MissionTemplate("m_comeback_quiz", "COMEBACK_RECOVERY", QuestDifficulty.MEDIUM, "กลับมาลุยควิซ 4 ข้อ", "Comeback Quiz 4", "ลองตอบควิซทบทวนความจำ 4 ข้อ", "Score 4 quiz answers on your return", "QUIZ_ANSWER", 4, 65, 32, requiresComebackDays = 2),
        MissionTemplate("m_comeback_srs", "COMEBACK_RECOVERY", QuestDifficulty.MEDIUM, "ฟื้นความจำที่ค้างอยู่ 6 คำ", "Refresh Memory 6", "ทบทวน SRS 6 คำหลังห่างหายไป", "Review 6 SRS cards to recover", "SRS_REVIEW", 6, 75, 35, requiresComebackDays = 2, requiresSrsDue = true),

        // 14. Word Family & Grammar Explorer (3)
        MissionTemplate("m_grammar_pos_6", "GRAMMAR_EXPLORER", QuestDifficulty.EASY, "สำรวจชนิดของคำ 6 คำ", "POS Explorer 6", "เรียนรู้คำนาม กริยา และคุณศัพท์ 6 คำ", "Explore 6 entries with grammar notes", "PICK_CARDS", 6, 45, 20),
        MissionTemplate("m_grammar_pos_12", "GRAMMAR_EXPLORER", QuestDifficulty.MEDIUM, "เจาะลึกไวยากรณ์ 12 คำ", "Grammar Deep Dive 12", "ศึกษาการใช้งานคำศัพท์ในประโยค 12 คำ", "Study 12 word usages and examples", "PICK_CARDS", 12, 70, 30),
        MissionTemplate("m_grammar_quiz_7", "GRAMMAR_EXPLORER", QuestDifficulty.MEDIUM, "ทดสอบแยกแยะความหมาย 7 ข้อ", "Meaning Match 7", "ตอบควิซความหมายให้ถูก 7 ข้อ", "Answer 7 quiz definitions correctly", "QUIZ_ANSWER", 7, 60, 26),

        // 15. Exploration / Discovery (3)
        MissionTemplate("m_explore_shop", "EXPLORATION", QuestDifficulty.EASY, "ช้อปปิ้งและตกแต่งมาสคอต", "Mascot Wardrobe", "ลองเปิดดูและเลือกชุดหรือทบทวน 3 คำ", "Check out study progress with 3 actions", "ANY_STUDY", 3, 35, 16),
        MissionTemplate("m_explore_new_9", "EXPLORATION", QuestDifficulty.MEDIUM, "ค้นพบคำศัพท์ใหม่ 9 คำ", "Discover 9 New Words", "เปิดแฟลชการ์ดเรียนรู้คำศัพท์เพิ่ม 9 คำ", "Explore 9 flashcards today", "PICK_CARDS", 9, 58, 25),
        MissionTemplate("m_explore_deep_16", "EXPLORATION", QuestDifficulty.HARD, "นักเดินทางคลังศัพท์ 16 คำ", "Lexicon Traveler 16", "สำรวจและเรียนรู้คำศัพท์ 16 คำ", "Explore 16 flashcards today", "PICK_CARDS", 16, 88, 38, minLearnedRequired = 12),

        // 16. Deep Practice (3)
        MissionTemplate("m_deep_study_14", "DEEP_PRACTICE", QuestDifficulty.MEDIUM, "ฝึกสมาธิลึก 14 ครั้ง", "Deep Focus 14", "เรียนรู้หรือทบทวนอย่างตั้งใจ 14 ครั้ง", "Complete 14 focused reviews", "ANY_STUDY", 14, 72, 32),
        MissionTemplate("m_deep_srs_14", "DEEP_PRACTICE", QuestDifficulty.HARD, "ย้ำจำลึกซึ้ง 14 คำ", "Deep SRS Recall 14", "ทบทวน SRS อย่างต่อเนื่อง 14 ครั้ง", "Complete 14 SRS reviews cleanly", "SRS_REVIEW", 14, 100, 44, requiresSrsDue = true),
        MissionTemplate("m_deep_voice_8", "DEEP_PRACTICE", QuestDifficulty.MEDIUM, "เกลาสำเนียงชัด 8 คำ", "Accent Polish 8", "ฝึกออกเสียงให้ชัดเจน 8 คำ", "Complete 8 pronunciation sessions", "PRONUNCIATION", 8, 82, 36),

        // 17. Milestone Mini-Sprint (3)
        MissionTemplate("m_mini_combo_5", "MILESTONE_SPRINT", QuestDifficulty.EASY, "มินิสปรินต์ 5 คำก่อนนอน", "Mini Sprint 5", "ฝึกเรียนรู้ 5 ครั้งสั้นๆ แต่ได้ผล", "Complete 5 quick learning checks", "ANY_STUDY", 5, 38, 16),
        MissionTemplate("m_mini_quiz_3", "MILESTONE_SPRINT", QuestDifficulty.EASY, "วอร์มอัพควิซ 3 ข้อ", "Mini Quiz 3", "ตอบควิซถูกต้อง 3 ข้อ", "Get 3 quiz answers right", "QUIZ_ANSWER", 3, 35, 16),
        MissionTemplate("m_mini_pron_4", "MILESTONE_SPRINT", QuestDifficulty.EASY, "ฝึกพูด 4 คำรับเหรียญ", "Voice Sprint 4", "ฝึกออกเสียงคำศัพท์ 4 คำ", "Practice 4 words out loud", "PRONUNCIATION", 4, 48, 22)
    )
}
