package com.example.data.repository

import android.content.Context
import com.example.domain.model.ExerciseOption
import com.example.domain.model.ListenPromptItem
import com.example.domain.model.MannerOfArticulation
import com.example.domain.model.MinimalPairItem
import com.example.domain.model.PhonemeCategory
import com.example.domain.model.PhonemeSpec
import com.example.domain.model.PitchContourKind
import com.example.domain.model.PlaceOfArticulation
import com.example.domain.model.PronunciationRule
import com.example.domain.model.SoundCourse
import com.example.domain.model.SoundExercise
import com.example.domain.model.SoundExerciseType
import com.example.domain.model.SoundLesson
import com.example.domain.model.SoundModule
import com.example.domain.model.VoicingType
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

object SoundAcademyCurriculumLoader {

    private const val BUNDLED_PATH = "source_game/sound_academy/curriculum_v220.json"

    fun loadCourse(context: Context): SoundCourse {
        val overrideFile = File(context.filesDir, "source_game/sound_academy_core/active/curriculum_v220.json")
        val raw = if (overrideFile.exists()) {
            overrideFile.readText(Charsets.UTF_8)
        } else {
            context.assets.open(BUNDLED_PATH).bufferedReader(Charsets.UTF_8).use { it.readText() }
        }
        return parseCourseJson(raw)
    }

    fun parseCourseJson(raw: String): SoundCourse {
        val root = JSONObject(raw)
        val phonemes = parsePhonemes(root.optJSONArray("phonemes"))
        val minimalPairs = parseMinimalPairs(root.optJSONArray("minimal_pairs"))
        val modules = parseModules(root.optJSONArray("modules"))
        return SoundCourse(
            courseId = root.optString("course_id", "sound_academy_v220"),
            version = root.optString("version", "2.2.0"),
            titleTh = root.optString("title_th", "Sound Academy สัทศาสตร์และการออกเสียง"),
            titleEn = root.optString("title_en", "Sound Academy"),
            phonemes = phonemes,
            minimalPairs = minimalPairs,
            modules = modules
        )
    }

    private fun parsePhonemes(arr: JSONArray?): List<PhonemeSpec> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            PhonemeSpec(
                id = o.getString("id"),
                ipa = o.getString("ipa"),
                category = enumOrDefault(o.optString("category"), PhonemeCategory.CONSONANT),
                voicing = enumOrDefault(o.optString("voicing"), VoicingType.NA),
                place = enumOrDefault(o.optString("place"), PlaceOfArticulation.VOWEL_SPACE),
                manner = enumOrDefault(o.optString("manner"), MannerOfArticulation.MONOPHTHONG),
                vowelChartX = o.optDouble("vowel_chart_x", 0.5).toFloat(),
                vowelChartY = o.optDouble("vowel_chart_y", 0.5).toFloat(),
                glideEndX = if (o.isNull("glide_end_x")) null else o.optDouble("glide_end_x").toFloat(),
                glideEndY = if (o.isNull("glide_end_y")) null else o.optDouble("glide_end_y").toFloat(),
                isRounded = o.optBoolean("is_rounded", false),
                isLong = o.optBoolean("is_long", false),
                ssbeIpa = o.optString("ssbe_ipa", o.getString("ipa")),
                gaIpa = o.optString("ga_ipa", o.getString("ipa")),
                accentDifferenceNoteTh = o.optString("accent_difference_note_th", ""),
                accentDifferenceNoteEn = o.optString("accent_difference_note_en", ""),
                ukExampleWord = o.optString("uk_example_word", ""),
                ukExampleIpa = o.optString("uk_example_ipa", ""),
                usExampleWord = o.optString("us_example_word", ""),
                usExampleIpa = o.optString("us_example_ipa", ""),
                articulatorsTh = o.optString("articulators_th", ""),
                articulatorsEn = o.optString("articulators_en", ""),
                airflowTipTh = o.optString("airflow_tip_th", ""),
                airflowTipEn = o.optString("airflow_tip_en", ""),
                thaiPitfallNote = o.optString("thai_pitfall_note", ""),
                cueAudioId = o.optString("cue_audio_id").takeIf { it.isNotBlank() && it != "null" }
            )
        }
    }

    private fun parseMinimalPairs(arr: JSONArray?): List<MinimalPairItem> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            MinimalPairItem(
                id = o.getString("id"),
                contrastLabel = o.getString("contrast_label"),
                wordA = o.getString("word_a"),
                ipaAUk = o.getString("ipa_a_uk"),
                ipaAUs = o.getString("ipa_a_us"),
                meaningATh = o.getString("meaning_a_th"),
                wordB = o.getString("word_b"),
                ipaBUk = o.getString("ipa_b_uk"),
                ipaBUs = o.getString("ipa_b_us"),
                meaningBTh = o.getString("meaning_b_th"),
                tipTh = o.optString("tip_th", ""),
                tipEn = o.optString("tip_en", "")
            )
        }
    }

    private fun parseModules(arr: JSONArray?): List<SoundModule> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            SoundModule(
                moduleId = o.getString("module_id"),
                moduleNumber = o.optInt("module_number", i + 1),
                titleTh = o.getString("title_th"),
                titleEn = o.getString("title_en"),
                subtitleTh = o.optString("subtitle_th", ""),
                subtitleEn = o.optString("subtitle_en", ""),
                badgeTag = o.optString("badge_tag", ""),
                accentFocusNoteTh = o.optString("accent_focus_note_th", ""),
                accentFocusNoteEn = o.optString("accent_focus_note_en", ""),
                phonemeIds = parseStringList(o.optJSONArray("phoneme_ids")),
                lessons = parseLessons(o.optJSONArray("lessons")),
                completionXpBonus = o.optInt("completion_xp_bonus", 50)
            )
        }
    }

    private fun parseLessons(arr: JSONArray?): List<SoundLesson> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            SoundLesson(
                lessonId = o.getString("lesson_id"),
                moduleId = o.getString("module_id"),
                orderIndex = o.optInt("order_index", i + 1),
                titleTh = o.getString("title_th"),
                titleEn = o.getString("title_en"),
                objectiveTh = o.optString("objective_th", ""),
                objectiveEn = o.optString("objective_en", ""),
                estimatedMinutes = o.optInt("estimated_minutes", 5),
                xpReward = o.optInt("xp_reward", 20),
                discoverSummaryTh = o.optString("discover_summary_th", ""),
                discoverSummaryEn = o.optString("discover_summary_en", ""),
                listenPrompts = parseListenPrompts(o.optJSONArray("listen_prompts")),
                observePhonemeIds = parseStringList(o.optJSONArray("observe_phoneme_ids")),
                understandRules = parseRules(o.optJSONArray("understand_rules")),
                thaiPitfallBannerTh = o.optString("thai_pitfall_banner_th", ""),
                thaiPitfallBannerEn = o.optString("thai_pitfall_banner_en", ""),
                practiceExercises = parseExercises(o.optJSONArray("practice_exercises")),
                challengeExercises = parseExercises(o.optJSONArray("challenge_exercises")),
                reviewTakeawaysTh = parseStringList(o.optJSONArray("review_takeaways_th")),
                reviewTakeawaysEn = parseStringList(o.optJSONArray("review_takeaways_en"))
            )
        }
    }

    private fun parseListenPrompts(arr: JSONArray?): List<ListenPromptItem> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            val contourStr = o.optString("contour")
            ListenPromptItem(
                id = o.getString("id"),
                titleTh = o.optString("title_th", ""),
                titleEn = o.optString("title_en", ""),
                textToSpeak = o.optString("text_to_speak", ""),
                ukIpa = o.optString("uk_ipa", ""),
                usIpa = o.optString("us_ipa", ""),
                audioCueId = o.optString("audio_cue_id").takeIf { it.isNotBlank() && it != "null" },
                noteTh = o.optString("note_th", ""),
                noteEn = o.optString("note_en", ""),
                contour = contourStr.takeIf { it.isNotBlank() && it != "null" }
                    ?.let { enumOrDefault(it, PitchContourKind.LEVEL_STRESS) }
            )
        }
    }

    private fun parseRules(arr: JSONArray?): List<PronunciationRule> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            PronunciationRule(
                id = o.getString("id"),
                titleTh = o.optString("title_th", ""),
                titleEn = o.optString("title_en", ""),
                bodyTh = o.optString("body_th", ""),
                bodyEn = o.optString("body_en", ""),
                examples = parseStringList(o.optJSONArray("examples"))
            )
        }
    }

    private fun parseExercises(arr: JSONArray?): List<SoundExercise> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            val contourStr = o.optString("contour")
            SoundExercise(
                exerciseId = o.getString("exercise_id"),
                lessonId = o.getString("lesson_id"),
                type = enumOrDefault(o.optString("type"), SoundExerciseType.SOUND_MATCH),
                promptTh = o.optString("prompt_th", ""),
                promptEn = o.optString("prompt_en", ""),
                targetIpa = o.optString("target_ipa", ""),
                speechText = o.optString("speech_text", ""),
                audioCueId = o.optString("audio_cue_id").takeIf { it.isNotBlank() && it != "null" },
                accentScopeNote = o.optString("accent_scope_note", ""),
                options = parseOptions(o.optJSONArray("options")),
                correctOptionIds = parseStringList(o.optJSONArray("correct_option_ids")),
                explanationTh = o.optString("explanation_th", ""),
                explanationEn = o.optString("explanation_en", ""),
                contour = contourStr.takeIf { it.isNotBlank() && it != "null" }
                    ?.let { enumOrDefault(it, PitchContourKind.LEVEL_STRESS) },
                stressSyllables = parseStringList(o.optJSONArray("stress_syllables")),
                targetPhonemeId = o.optString("target_phoneme_id").takeIf { it.isNotBlank() && it != "null" }
            )
        }
    }

    private fun parseOptions(arr: JSONArray?): List<ExerciseOption> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            ExerciseOption(
                id = o.getString("id"),
                label = o.optString("label", ""),
                ipaSub = o.optString("ipa_sub", ""),
                spokenText = o.optString("spoken_text").takeIf { it.isNotBlank() && it != "null" },
                cueAudioId = o.optString("cue_audio_id").takeIf { it.isNotBlank() && it != "null" },
                groupKey = o.optString("group_key", "")
            )
        }
    }

    private fun parseStringList(arr: JSONArray?): List<String> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            arr.optString(i).takeIf { it.isNotBlank() && it != "null" }
        }
    }

    private inline fun <reified T : Enum<T>> enumOrDefault(name: String?, fallback: T): T {
        if (name.isNullOrBlank()) return fallback
        return enumValues<T>().firstOrNull { it.name.equals(name.trim(), ignoreCase = true) } ?: fallback
    }
}
