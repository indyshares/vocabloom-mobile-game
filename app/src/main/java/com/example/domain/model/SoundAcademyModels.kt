package com.example.domain.model

enum class ReferenceAccent(
    val accent: Accent,
    val titleEn: String,
    val titleTh: String,
    val shortBadge: String
) {
    SSBE_RP(
        accent = Accent.UK,
        titleEn = "British English (SSBE / RP Reference)",
        titleTh = "อังกฤษบริติช (อ้างอิง SSBE / RP)",
        shortBadge = "UK • SSBE/RP"
    ),
    GENERAL_AMERICAN(
        accent = Accent.US,
        titleEn = "American English (General American)",
        titleTh = "อังกฤษอเมริกัน (General American)",
        shortBadge = "US • GA"
    );

    companion object {
        fun fromAccent(accent: Accent): ReferenceAccent =
            if (accent == Accent.UK) SSBE_RP else GENERAL_AMERICAN
    }
}

enum class PhonemeCategory(val labelEn: String, val labelTh: String) {
    CONSONANT("Consonant", "พยัญชนะ"),
    MONOPHTHONG("Monophthong", "สระเดี่ยว"),
    DIPHTHONG("Diphthong", "สระประสม")
}

enum class VoicingType(val labelEn: String, val labelTh: String) {
    VOICELESS("Voiceless (No throat vibration)", "ไม่ก้อง (ลำคอไม่สั่น)"),
    VOICED("Voiced (Vocal folds vibrate)", "ก้อง (สายเสียงสั่น)"),
    NA("Vowel Resonance", "เสียงสระ (ก้อง)")
}

enum class PlaceOfArticulation(val labelEn: String, val labelTh: String) {
    BILABIAL("Bilabial (Both lips)", "ริมฝีปากคู่"),
    LABIODENTAL("Labiodental (Lower lip + upper teeth)", "ริมฝีปากล่าง-ฟันบน"),
    DENTAL("Dental (Tongue tip + teeth)", "ปลายลิ้น-ฟัน"),
    ALVEOLAR("Alveolar (Tongue tip + alveolar ridge)", "ปุ่มเหงือก"),
    POST_ALVEOLAR("Post-Alveolar (Behind ridge + hard palate)", "หลังปุ่มเหงือก"),
    PALATAL("Palatal (Tongue blade + hard palate)", "เพดานแข็ง"),
    VELAR("Velar (Back of tongue + soft palate)", "เพดานอ่อน"),
    GLOTTAL("Glottal (Vocal folds / throat)", "เส้นเสียง"),
    VOWEL_SPACE("Oral Vowel Cavity", "ช่องปากและลิ้น")
}

enum class MannerOfArticulation(val labelEn: String, val labelTh: String) {
    PLOSIVE("Plosive / Stop (Burst release)", "เสียงกักแล้วระเบิด"),
    FRICATIVE("Fricative (Narrow continuous friction)", "เสียงเสียดแทรก"),
    AFFRICATE("Affricate (Stop + friction release)", "เสียงกักเสียดแทรก"),
    NASAL("Nasal (Air exits through nose)", "เสียงนาสิก (ผ่านจมูก)"),
    APPROXIMANT("Approximant / Liquid / Glide", "เสียงเปิดคล้ายสระ"),
    MONOPHTHONG("Single steady vowel posture", "สระเดี่ยวคงที่"),
    DIPHTHONG("Gliding vowel transition", "สระเลื่อนสองตำแหน่ง")
}

enum class LessonStepKind(
    val stepNumber: Int,
    val titleTh: String,
    val titleEn: String
) {
    DISCOVER(1, "รู้จักเสียง (Discover)", "Discover"),
    LISTEN(2, "ฟังตัวอย่าง (Listen)", "Listen"),
    OBSERVE(3, "สังเกตปากและลิ้น (Observe)", "Observe"),
    UNDERSTAND(4, "เข้าใจหลักการ (Understand)", "Understand"),
    PRACTICE(5, "ฝึกปฏิบัติ (Practice)", "Practice"),
    CHALLENGE(6, "ท้าทาย (Challenge)", "Challenge"),
    REVIEW(7, "สรุปบทเรียน (Review)", "Review")
}

enum class SoundExerciseType(val labelTh: String, val labelEn: String) {
    SOUND_MATCH("จับคู่เสียงและสัทอักษร", "Sound Match"),
    LISTEN_AND_CHOOSE("ฟังเสียงแล้วเลือกคำตอบ", "Listen & Choose"),
    SOUND_SORTING("แยกประเภทกลุ่มเสียง", "Sound Sorting"),
    MINIMAL_PAIR_BATTLE("ดวลคู่เทียบเสียงต่าง", "Minimal Pair Battle"),
    MOUTH_POSITION("ตำแหน่งปากและลิ้น", "Mouth Position"),
    WORD_BUILDER("ต่อชิ้นส่วนเป็นคำ", "Word & IPA Builder"),
    STRESS_DETECTIVE("นักสืบตำแหน่งเน้นเสียง", "Stress Detective"),
    INTONATION_CHALLENGE("ทายทำนองเสียงสูงต่ำ", "Intonation Challenge"),
    SHADOWING("ฝึกพูดตามและเทียบเสียงตนเอง", "Shadowing & Playback"),
    SOUND_MASTER_QUIZ("แบบทดสอบรวมความเชี่ยวชาญ", "Mastery Assessment")
}

enum class PitchContourKind {
    RISING,
    FALLING,
    FALL_RISE,
    LEVEL_STRESS
}

data class PhonemeSpec(
    val id: String,
    val ipa: String,
    val category: PhonemeCategory,
    val voicing: VoicingType,
    val place: PlaceOfArticulation,
    val manner: MannerOfArticulation,
    val vowelChartX: Float = 0.5f, // 0f = front, 1f = back
    val vowelChartY: Float = 0.5f, // 0f = close, 1f = open
    val glideEndX: Float? = null,
    val glideEndY: Float? = null,
    val isRounded: Boolean = false,
    val isLong: Boolean = false,
    val ssbeIpa: String,
    val gaIpa: String,
    val accentDifferenceNoteTh: String = "",
    val accentDifferenceNoteEn: String = "",
    val ukExampleWord: String,
    val ukExampleIpa: String,
    val usExampleWord: String,
    val usExampleIpa: String,
    val articulatorsTh: String,
    val articulatorsEn: String,
    val airflowTipTh: String,
    val airflowTipEn: String,
    val thaiPitfallNote: String,
    val cueAudioId: String? = null
) {
    fun displayIpa(accent: Accent): String = if (accent == Accent.UK) ssbeIpa else gaIpa
    fun exampleWord(accent: Accent): String = if (accent == Accent.UK) ukExampleWord else usExampleWord
    fun exampleIpa(accent: Accent): String = if (accent == Accent.UK) ukExampleIpa else usExampleIpa
}

data class ListenPromptItem(
    val id: String,
    val titleTh: String,
    val titleEn: String,
    val textToSpeak: String,
    val ukIpa: String,
    val usIpa: String,
    val audioCueId: String? = null,
    val noteTh: String = "",
    val noteEn: String = "",
    val contour: PitchContourKind? = null
)

data class MinimalPairItem(
    val id: String,
    val contrastLabel: String,
    val wordA: String,
    val ipaAUk: String,
    val ipaAUs: String,
    val meaningATh: String,
    val wordB: String,
    val ipaBUk: String,
    val ipaBUs: String,
    val meaningBTh: String,
    val tipTh: String,
    val tipEn: String
)

data class PronunciationRule(
    val id: String,
    val titleTh: String,
    val titleEn: String,
    val bodyTh: String,
    val bodyEn: String,
    val examples: List<String> = emptyList()
)

data class ExerciseOption(
    val id: String,
    val label: String,
    val ipaSub: String = "",
    val spokenText: String? = null,
    val cueAudioId: String? = null,
    val groupKey: String = ""
)

data class SoundExercise(
    val exerciseId: String,
    val lessonId: String,
    val type: SoundExerciseType,
    val promptTh: String,
    val promptEn: String,
    val targetIpa: String = "",
    val speechText: String = "",
    val audioCueId: String? = null,
    val accentScopeNote: String = "",
    val options: List<ExerciseOption>,
    val correctOptionIds: List<String>, // Single ID for choice, ordered IDs for WORD_BUILDER
    val explanationTh: String,
    val explanationEn: String,
    val contour: PitchContourKind? = null,
    val stressSyllables: List<String> = emptyList(),
    val targetPhonemeId: String? = null
)

data class SoundLesson(
    val lessonId: String,
    val moduleId: String,
    val orderIndex: Int,
    val titleTh: String,
    val titleEn: String,
    val objectiveTh: String,
    val objectiveEn: String,
    val estimatedMinutes: Int,
    val xpReward: Int = 20,
    val discoverSummaryTh: String,
    val discoverSummaryEn: String,
    val listenPrompts: List<ListenPromptItem>,
    val observePhonemeIds: List<String>,
    val understandRules: List<PronunciationRule>,
    val thaiPitfallBannerTh: String,
    val thaiPitfallBannerEn: String,
    val practiceExercises: List<SoundExercise>,
    val challengeExercises: List<SoundExercise>,
    val reviewTakeawaysTh: List<String>,
    val reviewTakeawaysEn: List<String>
)

data class SoundModule(
    val moduleId: String,
    val moduleNumber: Int,
    val titleTh: String,
    val titleEn: String,
    val subtitleTh: String,
    val subtitleEn: String,
    val badgeTag: String,
    val accentFocusNoteTh: String,
    val accentFocusNoteEn: String,
    val phonemeIds: List<String>,
    val lessons: List<SoundLesson>,
    val completionXpBonus: Int = 50
)

data class SoundCourse(
    val courseId: String,
    val version: String,
    val titleTh: String,
    val titleEn: String,
    val phonemes: List<PhonemeSpec>,
    val minimalPairs: List<MinimalPairItem>,
    val modules: List<SoundModule>
) {
    val phonemeById: Map<String, PhonemeSpec> by lazy { phonemes.associateBy { it.id } }
    val lessonById: Map<String, SoundLesson> by lazy {
        modules.flatMap { it.lessons }.associateBy { it.lessonId }
    }
    val moduleById: Map<String, SoundModule> by lazy { modules.associateBy { it.moduleId } }
}

data class UserSoundLessonProgress(
    val lessonId: String,
    val moduleId: String,
    val isCompleted: Boolean,
    val bestScorePercent: Int,
    val xpClaimed: Int,
    val lastStepIndex: Int,
    val attemptsCount: Int,
    val completedAtMs: Long?
)

enum class SoundAudioOrigin {
    BUNDLED_CC0_CUE,
    INSTALLED_STUDIO_PACK,
    SUPPLEMENTARY_TTS
}

data class SoundPlaybackStatus(
    val isPlaying: Boolean = false,
    val activeLabel: String = "",
    val origin: SoundAudioOrigin = SoundAudioOrigin.SUPPLEMENTARY_TTS,
    val isSlowSpeed: Boolean = false,
    val errorMessage: String? = null
)
