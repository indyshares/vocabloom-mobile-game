package com.example.domain.model

enum class PartOfSpeech(val label: String, val shortCode: String) {
    NOUN("noun", "n."),
    VERB("verb", "v."),
    ADJECTIVE("adjective", "adj."),
    ADVERB("adverb", "adv."),
    PREPOSITION("preposition", "prep."),
    PHRASE("phrase", "phr.");

    companion object {
        fun fromRaw(raw: String): PartOfSpeech {
            return entries.firstOrNull {
                it.name.equals(raw, ignoreCase = true) ||
                    it.label.equals(raw, ignoreCase = true)
            } ?: NOUN
        }
    }
}

enum class Accent(val code: String, val displayLabel: String) {
    UK("uk", "UK"),
    US("us", "US");

    companion object {
        fun fromCode(code: String): Accent =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: US
    }
}

enum class ClassificationScheme(val code: String, val label: String) {
    CEFR("cefr", "CEFR"),
    OXFORD_3000("oxford_3000", "Oxford 3000"),
    OXFORD_5000("oxford_5000", "Oxford 5000"),
    A_LEVEL("a_level", "A-Level"),
    TGAT("tgat", "TGAT"),
    IELTS("ielts", "IELTS"),
    CAMBRIDGE_EVP("cambridge_evp", "Cambridge EVP"),
    GSE("gse", "GSE"),
    TOEFL("toefl", "TOEFL"),
    TOEIC("toeic", "TOEIC"),
    SAT_GRE_GMAT("sat_gre_gmat", "SAT / GRE / GMAT"),
    AWL("awl", "AWL"),
    NGSL("ngsl", "NGSL"),
    SIGHT_WORDS("sight_words", "Sight Words"),
    CU_TEP("cu_tep", "CU-TEP"),
    TU_GET("tu_get", "TU-GET");

    companion object {
        fun fromCode(code: String): ClassificationScheme =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: CEFR
    }
}

data class WordbookOption(
    val id: String,
    val displayName: String,
    val shortLabel: String,
    val subtitle: String,
    val schemes: Set<ClassificationScheme>
)

object WordbookCatalog {
    val cefrLevels: List<String> = listOf("A1", "A2", "B1", "B2", "C1", "C2")

    val allWordbooks: List<WordbookOption> = listOf(
        WordbookOption(
            id = "oxford",
            displayName = "Oxford (3000 / 5000)",
            shortLabel = "Oxford",
            subtitle = "Core 3000 & Expanded 5000 reference",
            schemes = setOf(ClassificationScheme.OXFORD_3000, ClassificationScheme.OXFORD_5000)
        ),
        WordbookOption(
            id = "cefr",
            displayName = "CEFR (A1–C2)",
            shortLabel = "CEFR",
            subtitle = "CEFR-J & Octanove A1–C2 profile",
            schemes = setOf(ClassificationScheme.CEFR)
        ),
        WordbookOption(
            id = "a_level",
            displayName = "A-Level",
            shortLabel = "A-Level",
            subtitle = "TCAS A-Level English vocabulary",
            schemes = setOf(ClassificationScheme.A_LEVEL)
        ),
        WordbookOption(
            id = "tgat",
            displayName = "TGAT",
            shortLabel = "TGAT",
            subtitle = "TGAT1 English Communication",
            schemes = setOf(ClassificationScheme.TGAT)
        ),
        WordbookOption(
            id = "ielts",
            displayName = "IELTS",
            shortLabel = "IELTS",
            subtitle = "Academic & General Training bands",
            schemes = setOf(ClassificationScheme.IELTS)
        ),
        WordbookOption(
            id = "cambridge_evp",
            displayName = "Cambridge English Vocabulary Profile",
            shortLabel = "Cambridge EVP",
            subtitle = "Learner profile mapped A1–C2",
            schemes = setOf(ClassificationScheme.CAMBRIDGE_EVP)
        ),
        WordbookOption(
            id = "gse",
            displayName = "GSE (Global Scale of English)",
            shortLabel = "GSE",
            subtitle = "Global Scale of English (22–90)",
            schemes = setOf(ClassificationScheme.GSE)
        ),
        WordbookOption(
            id = "toefl",
            displayName = "TOEFL",
            shortLabel = "TOEFL",
            subtitle = "TOEFL iBT university academic",
            schemes = setOf(ClassificationScheme.TOEFL)
        ),
        WordbookOption(
            id = "toeic",
            displayName = "TOEIC",
            shortLabel = "TOEIC",
            subtitle = "International Communication (TSL)",
            schemes = setOf(ClassificationScheme.TOEIC)
        ),
        WordbookOption(
            id = "sat_gre_gmat",
            displayName = "SAT / GRE / GMAT",
            shortLabel = "SAT / GRE / GMAT",
            subtitle = "Analytical & graduate exams",
            schemes = setOf(ClassificationScheme.SAT_GRE_GMAT)
        ),
        WordbookOption(
            id = "awl",
            displayName = "AWL (Academic Word List)",
            shortLabel = "AWL",
            subtitle = "Coxhead 570 academic families",
            schemes = setOf(ClassificationScheme.AWL)
        ),
        WordbookOption(
            id = "ngsl",
            displayName = "NGSL (New General Service List)",
            shortLabel = "NGSL",
            subtitle = "Core 2,800 high-frequency words",
            schemes = setOf(ClassificationScheme.NGSL)
        ),
        WordbookOption(
            id = "sight_words",
            displayName = "Sight Words (Dolch / Fry)",
            shortLabel = "Sight Words",
            subtitle = "Dolch 220 & Fry 1000 instant words",
            schemes = setOf(ClassificationScheme.SIGHT_WORDS)
        ),
        WordbookOption(
            id = "cu_tep",
            displayName = "CU-TEP",
            shortLabel = "CU-TEP",
            subtitle = "Chulalongkorn Univ. proficiency",
            schemes = setOf(ClassificationScheme.CU_TEP)
        ),
        WordbookOption(
            id = "tu_get",
            displayName = "TU-GET",
            shortLabel = "TU-GET",
            subtitle = "Thammasat Univ. General English",
            schemes = setOf(ClassificationScheme.TU_GET)
        )
    )

    fun findById(id: String): WordbookOption? =
        allWordbooks.firstOrNull { it.id.equals(id, ignoreCase = true) }
}

enum class VerificationStatus(val code: String) {
    VERIFIED("verified"),
    UNVERIFIED("unverified"),
    REJECTED("rejected");

    companion object {
        fun fromCode(code: String): VerificationStatus =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: UNVERIFIED
    }
}

data class StressPattern(
    val primaryIndex: Int? = null,
    val secondaryIndex: Int? = null
)

data class Meaning(
    val id: String,
    val wordEntryId: String,
    val languageCode: String,
    val definition: String,
    val senseOrder: Int,
    val usageLabel: String? = null
)

data class ExampleSentence(
    val id: String,
    val wordEntryId: String,
    val sentence: String,
    val translation: String? = null,
    val highlightedTerms: List<String> = emptyList(),
    val exampleOrder: Int = 1,
    val sourceName: String? = null
)

data class PronunciationVariant(
    val id: String,
    val wordEntryId: String,
    val accent: Accent,
    val remoteAudioPath: String,
    val localAudioPath: String? = null,
    val audioFormat: String = "mp3",
    val durationMs: Int? = null,
    val speakerOrSource: String? = null,
    val isAvailable: Boolean = true
)

data class WordClassification(
    val id: String,
    val wordEntryId: String,
    val scheme: ClassificationScheme,
    val value: String,
    val verificationStatus: VerificationStatus,
    val sourceName: String? = null,
    val licenseName: String? = null,
    val notes: String? = null
)

data class WordEntry(
    val id: String,
    val headwordId: String,
    val lemma: String,
    val normalizedLemma: String,
    val partOfSpeech: PartOfSpeech,
    val variantLabel: String? = null,
    val ukIpa: String? = null,
    val usIpa: String? = null,
    val thaiPronunciation: String? = null,
    val syllableText: String? = null,
    val syllableCount: Int? = null,
    val stressPattern: StressPattern = StressPattern(),
    val datasetRevision: Int = 1,
    val isArchived: Boolean = false,
    val meanings: List<Meaning> = emptyList(),
    val examples: List<ExampleSentence> = emptyList(),
    val pronunciations: List<PronunciationVariant> = emptyList(),
    val classifications: List<WordClassification> = emptyList(),
    val reviewState: ReviewState? = null,
    val isFavorite: Boolean = false
) {
    val cefrLevel: String?
        get() = classifications.firstOrNull {
            it.scheme == ClassificationScheme.CEFR &&
                it.verificationStatus == VerificationStatus.VERIFIED
        }?.value

    val verifiedOxfordLabels: List<String>
        get() = classifications.filter {
            (it.scheme == ClassificationScheme.OXFORD_3000 ||
                it.scheme == ClassificationScheme.OXFORD_5000) &&
                it.verificationStatus == VerificationStatus.VERIFIED
        }.map { it.scheme.label }

    val wordbookLabels: List<String>
        get() = classifications.filter {
            it.scheme != ClassificationScheme.CEFR &&
                it.verificationStatus == VerificationStatus.VERIFIED
        }.map { it.scheme.label }.distinct()

    fun matchesWordbook(wordbookId: String): Boolean {
        val option = WordbookCatalog.findById(wordbookId)
        val schemes = option?.schemes ?: setOf(ClassificationScheme.fromCode(wordbookId))
        return classifications.any {
            it.verificationStatus == VerificationStatus.VERIFIED && it.scheme in schemes
        }
    }

    fun ipaFor(accent: Accent): String? = when (accent) {
        Accent.UK -> ukIpa ?: usIpa
        Accent.US -> usIpa ?: ukIpa
    }

    fun pronunciationFor(accent: Accent): PronunciationVariant? =
        pronunciations.firstOrNull { it.accent == accent && it.isAvailable }
}

enum class ReviewRating(val label: String, val xpReward: Int) {
    AGAIN("Again", 5),
    HARD("Hard", 10),
    GOOD("Good", 15),
    EASY("Easy", 20);

    companion object {
        fun fromRaw(raw: String?): ReviewRating? =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) }
    }
}

data class ReviewState(
    val wordEntryId: String,
    val dueAtMs: Long,
    val intervalDays: Double,
    val easeFactor: Double,
    val repetitions: Int,
    val lapses: Int,
    val lastReviewedAtMs: Long?,
    val lastRating: ReviewRating?,
    val updatedAtMs: Long
)
