package com.example.domain.logic

import com.example.domain.model.WordEntry
import kotlin.math.abs
import kotlin.random.Random

enum class QuizQuestionType(val label: String) {
    MEANING_EN_TO_TH("Meaning Match"),
    HEADWORD_FROM_MEANING("Word Recall"),
    CONTEXT_CLOZE("Sentence Blank"),
    LISTENING_COMPREHENSION("Audio Match"),
    PART_OF_SPEECH("Part of Speech")
}

data class QuizQuestion(
    val id: String,
    val wordEntry: WordEntry,
    val type: QuizQuestionType,
    val prompt: String,
    val subtitleHint: String?,
    val options: List<String>,
    val correctOptionIndex: Int,
    val explanation: String,
    val optionNotes: Map<Int, String> = emptyMap(),
    val isRetry: Boolean = false
)

object QuizGenerator {

    private val CONFUSABLE_FAMILIES = listOf(
        // Personal & possessive pronouns / determiners
        setOf("i", "me", "my", "mine", "myself"),
        setOf("you", "your", "yours", "yourself", "yourselves"),
        setOf("he", "him", "his", "himself"),
        setOf("she", "her", "hers", "herself"),
        setOf("it", "its", "itself"),
        setOf("we", "us", "our", "ours", "ourselves"),
        setOf("they", "them", "their", "theirs", "themselves"),
        setOf("your", "you", "our", "my", "their", "his", "her", "its", "yours"),
        // Demonstratives & Quantifiers
        setOf("this", "that", "these", "those"),
        setOf("some", "any", "all", "every", "each", "both", "neither", "either", "none"),
        setOf("many", "much", "few", "little", "several", "more", "most", "less", "least"),
        // WH Questions
        setOf("who", "whom", "whose", "which", "what", "where", "when", "why", "how"),
        // Prepositions
        setOf("in", "on", "at", "by", "to", "for", "with", "from", "about", "into", "through", "under", "over", "above", "below", "between"),
        // Common Auxiliaries / Modals
        setOf("can", "could", "may", "might", "must", "shall", "should", "will", "would"),
        setOf("do", "did", "does", "done", "have", "has", "had", "be", "is", "am", "are", "was", "were"),
        // Common Adverbs of Frequency & Time
        setOf("always", "usually", "often", "sometimes", "rarely", "seldom", "never"),
        setOf("now", "then", "soon", "later", "already", "yet", "still", "today", "yesterday", "tomorrow"),
        // Common Numbers / Ordinals
        setOf("one", "two", "three", "four", "five", "six", "seven", "eight", "nine", "ten"),
        setOf("first", "second", "third", "fourth", "fifth", "last", "next"),
        // Colors
        setOf("red", "blue", "green", "yellow", "orange", "purple", "black", "white", "gray", "brown", "pink"),
        // Thai EFL Orthographic & Phonetic Confusables
        setOf("though", "thought", "through", "thorough"),
        setOf("adapt", "adopt", "adept"),
        setOf("affect", "effect"),
        setOf("quiet", "quite", "quit"),
        setOf("desert", "dessert"),
        setOf("lose", "loose", "loss"),
        setOf("live", "leave", "life"),
        setOf("cheap", "sheep", "ship"),
        setOf("bath", "path", "math"),
        setOf("think", "thing", "thank", "thick"),
        setOf("than", "then"),
        setOf("wear", "where", "were"),
        setOf("accept", "except", "expect"),
        setOf("advice", "advise"),
        setOf("principal", "principle"),
        // Common Core Adjectives & Opposites
        setOf("good", "bad", "great", "fine", "nice", "terrible", "wonderful"),
        setOf("big", "small", "large", "little", "huge", "tiny", "giant"),
        setOf("hot", "cold", "warm", "cool"),
        setOf("easy", "hard", "difficult", "simple"),
        setOf("high", "low", "tall", "short"),
        setOf("fast", "slow", "quick", "rapid"),
        setOf("old", "new", "young", "fresh"),
        setOf("happy", "sad", "angry", "calm", "excited", "scared"),
        setOf("right", "wrong", "true", "false", "correct"),
        setOf("light", "dark", "bright", "dim"),
        // Common Action Verbs
        setOf("look", "see", "watch", "notice", "view"),
        setOf("hear", "listen", "sound"),
        setOf("say", "tell", "speak", "talk", "chat"),
        setOf("go", "come", "leave", "arrive", "reach"),
        setOf("buy", "sell", "pay", "cost", "spend"),
        setOf("give", "take", "receive", "bring", "send"),
        setOf("eat", "drink", "cook", "taste"),
        setOf("run", "walk", "jump", "ride", "drive")
    )

    fun cleanText(raw: String): String {
        if (raw.isBlank()) return ""
        return raw
            .replace("&amp;", "&", ignoreCase = true)
            .replace("&quot;", "\"", ignoreCase = true)
            .replace("&#39;", "'", ignoreCase = true)
            .replace("&apos;", "'", ignoreCase = true)
            .replace("&lt;", "<", ignoreCase = true)
            .replace("&gt;", ">", ignoreCase = true)
            .replace("&nbsp;", " ", ignoreCase = true)
            .replace(Regex("<[^>]+>"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    fun isNaturalExampleSentence(sentence: String, lemma: String): Boolean {
        val cleaned = cleanText(sentence)
        if (cleaned.length < 15) return false
        val lower = cleaned.lowercase()
        val lowerRaw = sentence.lowercase().trim()
        val lowerLemma = lemma.lowercase().trim()
        if (lowerLemma.isBlank()) return false
        if (lower.startsWith("practice using")) return false
        if (lower.contains("clear english sentence")) return false
        if (lower.contains("use the word")) return false
        if (lower.contains("sentence using")) return false
        if (lower.contains("example sentence for")) return false
        if (lower.startsWith("the word \"") && lower.contains("means")) return false
        if (lowerRaw.contains("s&m") || lowerRaw.contains("s&amp;m")) return false
        if (Regex("<[^>]+>").containsMatchIn(sentence)) return false
        val pattern = "\\b${Regex.escape(lowerLemma)}\\b".toRegex(RegexOption.IGNORE_CASE)
        if (!pattern.containsMatchIn(cleaned)) return false
        if (cleaned.split("\\s+".toRegex()).size < 4) return false
        return true
    }

    private fun getPrimaryMeaning(entry: WordEntry): String? {
        val raw = entry.meanings.firstOrNull { it.languageCode == "th" }?.definition
            ?: entry.meanings.firstOrNull()?.definition
            ?: return null
        return cleanText(raw).takeIf { it.isNotBlank() }
    }

    private fun normalizedMeanings(entry: WordEntry): Set<String> =
        entry.meanings
            .map { cleanText(it.definition).lowercase() }
            .filter { it.isNotBlank() }
            .toSet()

    private fun scoreDistractorCandidate(
        target: WordEntry,
        candidate: WordEntry,
        targetMeaning: String,
        candMeaning: String
    ): Int {
        var score = 0
        val targetLemmaLower = target.lemma.lowercase().trim()
        val candLemmaLower = candidate.lemma.lowercase().trim()

        // 1. Direct Confusable Family Match (highest priority for meaningful discrimination)
        val inSameFamily = CONFUSABLE_FAMILIES.any { family ->
            targetLemmaLower in family && candLemmaLower in family
        }
        if (inSameFamily) {
            score += 800
        }

        // 2. Part of Speech Alignment (crucial for Cloze & Meaning match)
        if (candidate.partOfSpeech == target.partOfSpeech) {
            score += 320
        } else {
            score -= 260
        }

        // 3. Thai Translation Semantic / Syntactic Role Alignment
        val targetIsPossessive = targetMeaning.startsWith("ของ")
        val candIsPossessive = candMeaning.startsWith("ของ")
        if (targetIsPossessive && candIsPossessive) {
            score += 450
        } else if (targetIsPossessive != candIsPossessive && targetIsPossessive) {
            score -= 350
        }

        val targetIsAdjPrefix = targetMeaning.startsWith("ที่") || targetMeaning.startsWith("น่า") || targetMeaning.startsWith("อัน")
        val candIsAdjPrefix = candMeaning.startsWith("ที่") || candMeaning.startsWith("น่า") || candMeaning.startsWith("อัน")
        if (targetIsAdjPrefix && candIsAdjPrefix) score += 150

        if (targetMeaning.startsWith("การ") && candMeaning.startsWith("การ")) score += 150
        if (targetMeaning.startsWith("ความ") && candMeaning.startsWith("ความ")) score += 150

        // 4. Same CEFR Level & Wordbook Frequency
        if (!target.cefrLevel.isNullOrBlank() && target.cefrLevel.equals(candidate.cefrLevel, ignoreCase = true)) {
            score += 110
        }
        val targetSchemes = target.classifications.map { "${it.scheme}:${it.value}" }.toSet()
        val candSchemes = candidate.classifications.map { "${it.scheme}:${it.value}" }.toSet()
        score += targetSchemes.intersect(candSchemes).size * 25

        // 5. Syllable, Suffix & Orthographic Form Plausibility
        val targetSyllables = target.syllableCount ?: 1
        val candSyllables = candidate.syllableCount ?: 1
        if (targetSyllables == candSyllables) score += 45

        val lenDiff = abs(targetLemmaLower.length - candLemmaLower.length)
        if (lenDiff <= 1) score += 35 else if (lenDiff <= 2) score += 18

        if (targetLemmaLower.firstOrNull() == candLemmaLower.firstOrNull()) score += 25
        if (targetLemmaLower.takeLast(2) == candLemmaLower.takeLast(2) && targetLemmaLower.length >= 4) score += 30

        return score
    }

    private fun prefilterPool(target: WordEntry, distractorPool: List<WordEntry>): List<WordEntry> {
        if (distractorPool.size <= 160) return distractorPool
        val targetLower = target.lemma.lowercase().trim()
        val familyLemmas = CONFUSABLE_FAMILIES.firstOrNull { targetLower in it }.orEmpty()
        val familyMatches = if (familyLemmas.isNotEmpty()) {
            distractorPool.filter { it.lemma.lowercase().trim() in familyLemmas }
        } else emptyList()
        val samePosSameCefr = distractorPool.asSequence()
            .filter {
                it.partOfSpeech == target.partOfSpeech &&
                    (target.cefrLevel.isNullOrBlank() || it.cefrLevel.equals(target.cefrLevel, ignoreCase = true))
            }
            .take(80)
            .toList()
        val samePos = if (samePosSameCefr.size < 40) {
            distractorPool.asSequence()
                .filter { it.partOfSpeech == target.partOfSpeech }
                .take(80)
                .toList()
        } else emptyList()
        val fallback = distractorPool.asSequence().take(48).toList()
        return (familyMatches + samePosSameCefr + samePos + fallback).distinctBy { it.id }
    }

    private fun selectMeaningDistractors(
        target: WordEntry,
        primaryMeaning: String,
        distractorPool: List<WordEntry>,
        random: Random
    ): List<Pair<WordEntry, String>> {
        val targetMeaningsNorm = normalizedMeanings(target) + primaryMeaning.lowercase()
        val narrowedPool = prefilterPool(target, distractorPool)
        var eligible = narrowedPool.filter { c ->
            c.id != target.id && !c.lemma.equals(target.lemma, ignoreCase = true)
        }.mapNotNull { c ->
            val meaning = getPrimaryMeaning(c)
            if (meaning.isNullOrBlank()) {
                null
            } else {
                val candNorm = normalizedMeanings(c) + meaning.lowercase()
                if (candNorm.any { it in targetMeaningsNorm }) null
                else c to meaning
            }
        }.distinctBy { it.second.lowercase() }

        if (eligible.size < 3 && narrowedPool.size < distractorPool.size) {
            eligible = distractorPool.asSequence().filter { c ->
                c.id != target.id && !c.lemma.equals(target.lemma, ignoreCase = true)
            }.mapNotNull { c ->
                val meaning = getPrimaryMeaning(c)
                if (meaning.isNullOrBlank()) {
                    null
                } else {
                    val candNorm = normalizedMeanings(c) + meaning.lowercase()
                    if (candNorm.any { it in targetMeaningsNorm }) null
                    else c to meaning
                }
            }.distinctBy { it.second.lowercase() }.take(32).toList()
        }

        if (eligible.size < 3) return emptyList()

        val scored = eligible.map { (cand, meaning) ->
            val score = scoreDistractorCandidate(target, cand, primaryMeaning, meaning)
            Triple(cand, meaning, score)
        }.sortedByDescending { it.third }

        val topCandidates = scored.take(8).map { it.first to it.second }.shuffled(random)
        return topCandidates.take(3)
    }

    private fun selectHeadwordDistractors(
        target: WordEntry,
        primaryMeaning: String,
        distractorPool: List<WordEntry>,
        random: Random
    ): List<Pair<WordEntry, String>> {
        val targetMeaningsNorm = normalizedMeanings(target) + primaryMeaning.lowercase()
        val narrowedPool = prefilterPool(target, distractorPool)
        var eligible = narrowedPool.filter { c ->
            c.id != target.id &&
                !c.lemma.equals(target.lemma, ignoreCase = true) &&
                normalizedMeanings(c).none { it in targetMeaningsNorm }
        }.distinctBy { it.lemma.lowercase() }

        if (eligible.size < 3 && narrowedPool.size < distractorPool.size) {
            eligible = distractorPool.asSequence().filter { c ->
                c.id != target.id &&
                    !c.lemma.equals(target.lemma, ignoreCase = true) &&
                    normalizedMeanings(c).none { it in targetMeaningsNorm }
            }.distinctBy { it.lemma.lowercase() }.take(32).toList()
        }

        if (eligible.size < 3) return emptyList()

        val scored = eligible.map { cand ->
            val candMeaning = getPrimaryMeaning(cand) ?: ""
            val score = scoreDistractorCandidate(target, cand, primaryMeaning, candMeaning)
            Triple(cand, candMeaning, score)
        }.sortedByDescending { it.third }

        return scored.take(8).map { it.first to it.second }.shuffled(random).take(3)
    }

    fun generateQuestions(
        pool: List<WordEntry>,
        questionCount: Int = 8,
        random: Random = Random.Default,
        distractorPool: List<WordEntry> = pool,
        includeListeningQuestions: Boolean = true
    ): List<QuizQuestion> {
        if (pool.isEmpty() || distractorPool.size < 4) return emptyList()
        val lemmaPosCount = distractorPool
            .groupBy { it.lemma.lowercase().trim() }
            .mapValues { (_, entries) -> entries.map { it.partOfSpeech }.distinct().size }
        val selected = pool.shuffled(random).take(questionCount.coerceAtMost(pool.size))
        return selected.mapIndexedNotNull { idx, target ->
            val hasNaturalExample = target.examples.any { ex -> isNaturalExampleSentence(ex.sentence, target.lemma) }
            val isUnambiguousPos = (lemmaPosCount[target.lemma.lowercase().trim()] ?: 1) <= 1
            val availableTypes = buildList {
                if (target.meanings.any { it.languageCode == "th" } || target.meanings.isNotEmpty()) {
                    add(QuizQuestionType.MEANING_EN_TO_TH)
                    add(QuizQuestionType.HEADWORD_FROM_MEANING)
                    if (includeListeningQuestions) {
                        add(QuizQuestionType.LISTENING_COMPREHENSION)
                    }
                }
                if (hasNaturalExample) {
                    add(QuizQuestionType.CONTEXT_CLOZE)
                }
                // Only use PART_OF_SPEECH occasionally when a natural sentence genuinely disambiguates usage
                if (hasNaturalExample && isUnambiguousPos && idx % 5 == 4) {
                    add(QuizQuestionType.PART_OF_SPEECH)
                }
            }
            if (availableTypes.isEmpty()) return@mapIndexedNotNull null
            val type = availableTypes[idx % availableTypes.size]
            buildQuestion(idx, target, distractorPool, type, random)
        }
    }

    private fun buildQuestion(
        idx: Int,
        target: WordEntry,
        pool: List<WordEntry>,
        type: QuizQuestionType,
        random: Random
    ): QuizQuestion? {
        val primaryMeaning = getPrimaryMeaning(target) ?: return null

        return when (type) {
            QuizQuestionType.MEANING_EN_TO_TH -> {
                val distractorPairs = selectMeaningDistractors(target, primaryMeaning, pool, random)
                if (distractorPairs.size < 3) return null
                val tagged = (distractorPairs.map { it.second to "${it.first.lemma} (${it.first.partOfSpeech.shortCode}) แปลว่า \"${it.second}\"" } +
                    (primaryMeaning to "")).shuffled(random)
                val options = tagged.map { it.first }
                val optionNotes = tagged.mapIndexedNotNull { i, pair ->
                    pair.second.takeIf { it.isNotBlank() }?.let { i to it }
                }.toMap()
                val ipa = (target.usIpa ?: target.ukIpa)?.takeIf { it.isNotBlank() }
                val hint = if (ipa != null) "การออกเสียง: $ipa" else "เลือกความหมายภาษาไทยที่ถูกต้อง"
                QuizQuestion(
                    id = "q_${idx}_${target.id}",
                    wordEntry = target,
                    type = type,
                    prompt = target.lemma,
                    subtitleHint = hint,
                    options = options,
                    correctOptionIndex = options.indexOf(primaryMeaning),
                    explanation = "${target.lemma} (${target.partOfSpeech.shortCode}) แปลว่า \"$primaryMeaning\"",
                    optionNotes = optionNotes
                )
            }

            QuizQuestionType.HEADWORD_FROM_MEANING -> {
                val distractorPairs = selectHeadwordDistractors(target, primaryMeaning, pool, random)
                if (distractorPairs.size < 3) return null
                val tagged = (distractorPairs.map { it.first.lemma to "${it.first.lemma} แปลว่า \"${it.second}\"" } +
                    (target.lemma to "")).shuffled(random)
                val options = tagged.map { it.first }
                val optionNotes = tagged.mapIndexedNotNull { i, pair ->
                    pair.second.takeIf { it.isNotBlank() }?.let { i to it }
                }.toMap()
                QuizQuestion(
                    id = "q_${idx}_${target.id}",
                    wordEntry = target,
                    type = type,
                    prompt = primaryMeaning,
                    subtitleHint = "เลือกคำศัพท์ภาษาอังกฤษที่มีความหมายนี้",
                    options = options,
                    correctOptionIndex = options.indexOf(target.lemma),
                    explanation = "\"$primaryMeaning\" ตรงกับคำว่า ${target.lemma} (${target.partOfSpeech.label})",
                    optionNotes = optionNotes
                )
            }

            QuizQuestionType.LISTENING_COMPREHENSION -> {
                val distractorPairs = selectMeaningDistractors(target, primaryMeaning, pool, random)
                if (distractorPairs.size < 3) return null
                val tagged = (distractorPairs.map { it.second to "${it.first.lemma} แปลว่า \"${it.second}\"" } +
                    (primaryMeaning to "")).shuffled(random)
                val options = tagged.map { it.first }
                val optionNotes = tagged.mapIndexedNotNull { i, pair ->
                    pair.second.takeIf { it.isNotBlank() }?.let { i to it }
                }.toMap()
                QuizQuestion(
                    id = "q_${idx}_${target.id}",
                    wordEntry = target,
                    type = type,
                    prompt = "ฟังเสียงแล้วเลือกความหมายที่ถูกต้อง",
                    subtitleHint = "แตะลำโพงเพื่อฟังซ้ำ (ซ่อนคำศัพท์เพื่อฝึกการฟังจริง)",
                    options = options,
                    correctOptionIndex = options.indexOf(primaryMeaning),
                    explanation = "เสียงที่ได้ยินคือ \"${target.lemma}\" (${target.partOfSpeech.shortCode}) แปลว่า \"$primaryMeaning\"",
                    optionNotes = optionNotes
                )
            }

            QuizQuestionType.CONTEXT_CLOZE -> {
                val example = target.examples.firstOrNull {
                    isNaturalExampleSentence(it.sentence, target.lemma)
                } ?: return null
                val cleanSentence = cleanText(example.sentence)
                val blanked = cleanSentence.replace(
                    Regex("\\b${Regex.escape(target.lemma)}\\b", RegexOption.IGNORE_CASE),
                    "_____"
                )
                val distractorPairs = selectHeadwordDistractors(target, primaryMeaning, pool, random)
                if (distractorPairs.size < 3) return null
                val tagged = (distractorPairs.map { it.first.lemma to "${it.first.lemma} แปลว่า \"${it.second}\"" } +
                    (target.lemma to "")).shuffled(random)
                val options = tagged.map { it.first }
                val optionNotes = tagged.mapIndexedNotNull { i, pair ->
                    pair.second.takeIf { it.isNotBlank() }?.let { i to it }
                }.toMap()
                val cleanTranslation = example.translation?.let { cleanText(it) }?.takeIf {
                    it.isNotBlank() && !it.contains("ประโยคตัวอย่างใช้คำว่า", ignoreCase = true)
                }
                val explanationText = if (!cleanTranslation.isNullOrBlank()) {
                    "ประโยคเต็ม: \"$cleanSentence\"\nคำแปล: \"$cleanTranslation\""
                } else {
                    "ประโยคเต็ม: \"$cleanSentence\"\nคำศัพท์: ${target.lemma} (${target.partOfSpeech.label}) แปลว่า \"$primaryMeaning\""
                }
                QuizQuestion(
                    id = "q_${idx}_${target.id}",
                    wordEntry = target,
                    type = type,
                    prompt = blanked,
                    subtitleHint = "เลือกคำศัพท์ที่เติมลงในช่องว่างของประโยคนี้ให้ถูกต้อง",
                    options = options,
                    correctOptionIndex = options.indexOf(target.lemma),
                    explanation = explanationText,
                    optionNotes = optionNotes
                )
            }

            QuizQuestionType.PART_OF_SPEECH -> {
                val naturalExample = target.examples.firstOrNull {
                    isNaturalExampleSentence(it.sentence, target.lemma)
                }?.sentence?.let { cleanText(it) }
                val correctPos = target.partOfSpeech.label
                val allPos = listOf("noun", "verb", "adjective", "adverb", "preposition", "phrase")
                val distractors = allPos.filter { it != correctPos }.shuffled(random).take(3)
                val options = (distractors + correctPos).shuffled(random)
                QuizQuestion(
                    id = "q_${idx}_${target.id}",
                    wordEntry = target,
                    type = type,
                    prompt = if (naturalExample != null) {
                        "คำว่า \"${target.lemma}\" ในประโยคนี้ทำหน้าที่เป็นคำชนิดใด?\n\"$naturalExample\""
                    } else {
                        "คำว่า \"${target.lemma}\" ทำหน้าที่เป็นคำชนิดใด?"
                    },
                    subtitleHint = "ระบุหน้าที่ของคำ (Part of Speech) ให้ถูกต้อง",
                    options = options,
                    correctOptionIndex = options.indexOf(correctPos),
                    explanation = "คำว่า \"${target.lemma}\" ในบริบทนี้เป็น ${target.partOfSpeech.label} (แปลว่า \"$primaryMeaning\")"
                )
            }
        }
    }
}
