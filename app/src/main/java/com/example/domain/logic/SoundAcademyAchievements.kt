package com.example.domain.logic

import com.example.domain.model.AchievementCategory
import com.example.domain.model.AchievementTier
import com.example.domain.model.EmblemShape

/**
 * Defines the 11 Sound Academy achievements triggered strictly by real Room Sound Academy progress.
 */
object SoundAcademyAchievements {
    fun buildSpecs(startingSeed: Int): List<GamificationEngine.AchievementSpec> {
        var seed = startingSeed
        return listOf(
            GamificationEngine.AchievementSpec(
                id = "sa_first_sound",
                titleEn = "First Sound Step",
                titleTh = "ก้าวแรกสู่โลกของเสียง",
                descEn = "Complete your first Sound Academy lesson",
                descTh = "เรียนจบบทเรียนแรกใน Sound Academy",
                badgeIcon = "graphic_eq",
                category = AchievementCategory.SOUND_ACADEMY,
                tier = AchievementTier.BRONZE,
                emblemShape = EmblemShape.CIRCLE,
                emblemSeed = seed++,
                target = 1,
                progressSelector = { it.saCompletedLessonsCount }
            ),
            GamificationEngine.AchievementSpec(
                id = "sa_ipa_explorer",
                titleEn = "IPA Symbol Explorer",
                titleTh = "นักสำรวจสัทอักษร IPA",
                descEn = "Complete Module 2 (IPA Fundamentals)",
                descTh = "เรียนจบโมดูลที่ 2 พื้นฐาน IPA ครบทุกบท",
                badgeIcon = "translate",
                category = AchievementCategory.SOUND_ACADEMY,
                tier = AchievementTier.BRONZE,
                emblemShape = EmblemShape.HEXAGON,
                emblemSeed = seed++,
                target = 1,
                progressSelector = { if ("sa_mod_02_ipa" in it.saModulesCompletedIds) 1 else 0 }
            ),
            GamificationEngine.AchievementSpec(
                id = "sa_consonant_crafter",
                titleEn = "Consonant Crafter",
                titleTh = "ผู้พิชิตเสียงพยัญชนะ 24 เสียง",
                descEn = "Complete Module 3 (All 24 English Consonants)",
                descTh = "เรียนจบโมดูลที่ 3 เสียงพยัญชนะอังกฤษครบทั้ง 24 เสียง",
                badgeIcon = "record_voice_over",
                category = AchievementCategory.SOUND_ACADEMY,
                tier = AchievementTier.SILVER,
                emblemShape = EmblemShape.SHIELD,
                emblemSeed = seed++,
                target = 1,
                progressSelector = { if ("sa_mod_03_consonants" in it.saModulesCompletedIds) 1 else 0 }
            ),
            GamificationEngine.AchievementSpec(
                id = "sa_vowel_artist",
                titleEn = "Vowel & Diphthong Artist",
                titleTh = "ศิลปินเสียงสระและสระประสม",
                descEn = "Complete Module 4 (Monophthongs & Diphthongs)",
                descTh = "เรียนจบโมดูลที่ 4 เสียงสระเดี่ยว 12 และสระประสม 8 เสียง",
                badgeIcon = "music_note",
                category = AchievementCategory.SOUND_ACADEMY,
                tier = AchievementTier.SILVER,
                emblemShape = EmblemShape.ROSETTE,
                emblemSeed = seed++,
                target = 1,
                progressSelector = { if ("sa_mod_04_vowels" in it.saModulesCompletedIds) 1 else 0 }
            ),
            GamificationEngine.AchievementSpec(
                id = "sa_minimal_pair_detective",
                titleEn = "Minimal Pair Detective",
                titleTh = "นักสืบคู่เสียงต่าง",
                descEn = "Complete Module 5 (Minimal Pairs)",
                descTh = "เรียนจบโมดูลที่ 5 คู่เทียบเสียงต่างที่เปลี่ยนความหมาย",
                badgeIcon = "compare_arrows",
                category = AchievementCategory.SOUND_ACADEMY,
                tier = AchievementTier.GOLD,
                emblemShape = EmblemShape.DIAMOND,
                emblemSeed = seed++,
                target = 1,
                progressSelector = { if ("sa_mod_05_minimal_pairs" in it.saModulesCompletedIds) 1 else 0 }
            ),
            GamificationEngine.AchievementSpec(
                id = "sa_stress_master",
                titleEn = "Word Stress Master",
                titleTh = "เจ้าแห่งการเน้นเสียงคำ",
                descEn = "Complete Module 6 (Syllables & Word Stress)",
                descTh = "เรียนจบโมดูลที่ 6 พยางค์และการเน้นพยางค์ในคำ",
                badgeIcon = "equalizer",
                category = AchievementCategory.SOUND_ACADEMY,
                tier = AchievementTier.GOLD,
                emblemShape = EmblemShape.STAR_BURST,
                emblemSeed = seed++,
                target = 1,
                progressSelector = { if ("sa_mod_06_syllables_stress" in it.saModulesCompletedIds) 1 else 0 }
            ),
            GamificationEngine.AchievementSpec(
                id = "sa_rhythm_keeper",
                titleEn = "Rhythm Keeper",
                titleTh = "ผู้คุมจังหวะประโยค",
                descEn = "Complete Module 7 (Sentence Stress & Rhythm)",
                descTh = "เรียนจบโมดูลที่ 7 จังหวะประโยคแบบ Stress-timed",
                badgeIcon = "waves",
                category = AchievementCategory.SOUND_ACADEMY,
                tier = AchievementTier.EMERALD,
                emblemShape = EmblemShape.BANNER,
                emblemSeed = seed++,
                target = 1,
                progressSelector = { if ("sa_mod_07_rhythm" in it.saModulesCompletedIds) 1 else 0 }
            ),
            GamificationEngine.AchievementSpec(
                id = "sa_intonation_speaker",
                titleEn = "Intonation Speaker",
                titleTh = "ผู้ถ่ายทอดทำนองเสียง",
                descEn = "Complete Module 8 (Intonation & Pitch Contours)",
                descTh = "เรียนจบโมดูลที่ 8 ทำนองเสียงสูงต่ำในประโยค",
                badgeIcon = "show_chart",
                category = AchievementCategory.SOUND_ACADEMY,
                tier = AchievementTier.EMERALD,
                emblemShape = EmblemShape.HEXAGON,
                emblemSeed = seed++,
                target = 1,
                progressSelector = { if ("sa_mod_08_intonation" in it.saModulesCompletedIds) 1 else 0 }
            ),
            GamificationEngine.AchievementSpec(
                id = "sa_flow_linker",
                titleEn = "Connected Speech Linker",
                titleTh = "นักเชื่อมเสียงพูดลื่นไหล",
                descEn = "Complete Module 9 (Connected Speech)",
                descTh = "เรียนจบโมดูลที่ 9 การเชื่อมเสียง ตัดเสียง และเสียงอ่อน",
                badgeIcon = "link",
                category = AchievementCategory.SOUND_ACADEMY,
                tier = AchievementTier.SAPPHIRE,
                emblemShape = EmblemShape.SHIELD,
                emblemSeed = seed++,
                target = 1,
                progressSelector = { if ("sa_mod_09_connected_speech" in it.saModulesCompletedIds) 1 else 0 }
            ),
            GamificationEngine.AchievementSpec(
                id = "sa_course_graduate",
                titleEn = "Sound Academy Graduate",
                titleTh = "บัณฑิตแห่ง Sound Academy",
                descEn = "Complete all 10 Sound Academy modules",
                descTh = "เรียนจบหลักสูตร Sound Academy ครบทั้ง 10 โมดูล",
                badgeIcon = "school",
                category = AchievementCategory.SOUND_ACADEMY,
                tier = AchievementTier.MYTHIC,
                emblemShape = EmblemShape.CROWN_CREST,
                emblemSeed = seed++,
                target = 10,
                progressSelector = { it.saCompletedModulesCount }
            ),
            GamificationEngine.AchievementSpec(
                id = "sa_pronunciation_champion",
                titleEn = "Sound Mastery Champion",
                titleTh = "แชมป์สัทศาสตร์และการออกเสียง",
                descEn = "Pass at least 30 Sound Academy exercises and finish Module 10",
                descTh = "ผ่านแบบฝึกหัด Sound Academy ครบ 30 ข้อและจบโมดูลที่ 10",
                badgeIcon = "workspace_premium",
                category = AchievementCategory.SOUND_ACADEMY,
                tier = AchievementTier.MYTHIC,
                emblemShape = EmblemShape.CROWN_CREST,
                emblemSeed = seed++,
                target = 30,
                progressSelector = {
                    if ("sa_mod_10_mastery" in it.saModulesCompletedIds) it.saPassedExercisesCount
                    else it.saPassedExercisesCount.coerceAtMost(29)
                }
            )
        )
    }
}
