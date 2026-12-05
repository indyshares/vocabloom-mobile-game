package com.example.domain.logic

import com.example.domain.model.WordEntry
import kotlin.math.abs
import kotlin.random.Random

enum class QuizQuestionType(val label: String) {
    MEANING_EN_TO_TH("Meaning Match"),
    HEADWORD_FROM_MEANING("Word Recall"),
    CONTEXT_CLOZE("Sentence Blank"),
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
    val explanation: String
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
        // Cross-pronoun possessive / pronoun family (very common beginner confusion)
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
        // Common Core Opposites / Adjective Clusters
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
        // Reject synthetic placeholder generation artifacts, HTML remnants, or inappropriate snippets
        if (lower.startsWith("practice using")) return false
        if (lower.contains("clear english sentence")) return false
        if (lower.contains("use the word")) return false
        if (lower.contains("sentence using")) return false
        if (lower.contains("example sentence for")) return false
        if (lower.startsWith("the word \"") && lower.contains("means")) return false
        if (lowerRaw.contains("s&m") || lowerRaw.contains("s&amp;m") || lower.contains("s&m")) return false
        if (Regex("<[^>]+>").containsMatchIn(sentence)) return false
        // Must contain lemma as a distinct word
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

        // 1. Direct Confusable Family Match:
        val inSameFamily = CONFUSABLE_FAMILIES.any { family ->
            targetLemmaLower in family && candLemmaLower in family
        }
        if (inSameFamily) {
            score += 800
        }

        // 2. Part of Speech Alignment:
        if (candidate.partOfSpeech == target.partOfSpeech) {
            score += 300
        } else {
            score -= 250 // Strongly penalize mismatching POS
        }

        // 3. Thai Translation Semantic / Syntactic Role Alignment:
        val targetIsPossessive = targetMeaning.startsWith("ของ")
        val candIsPossessive = candMeaning.startsWith("ของ")
        if (targetIsPossessive && candIsPossessive) {
            score += 450
        } else if (targetIsPossessive != candIsPossessive) {
            if (targetIsPossessive) score -= 350
        }

        val targetIsAdjPrefix = targetMeaning.startsWith("ที่") || targetMeaning.startsWith("น่า") || targetMeaning.startsWith("อัน")
        val candIsAdjPrefix = candMeaning.startsWith("ที่") || candMeaning.startsWith("น่า") || candMeaning.startsWith("อัน")
        if (targetIsAdjPrefix && candIsAdjPrefix) {
            score += 150
        }

        val targetIsActionNoun = targetMeaning.startsWith("การ")
        val candIsActionNoun = candMeaning.startsWith("การ")
        if (targetIsActionNoun && candIsActionNoun) {
            score += 150
        }

        val targetIsStateNoun = targetMeaning.startsWith("ความ")
        val candIsStateNoun = candMeaning.startsWith("ความ")
        if (targetIsStateNoun && candIsStateNoun) {
            score += 150
        }

        // 4. Same CEFR Level:
        if (!target.cefrLevel.isNullOrBlank() && target.cefrLevel.equals(candidate.cefrLevel, ignoreCase = true)) {
            score += 100
        }

        // 5. Shared Classification Schemes / Wordbooks:
        val targetSchemes = target.classifications.map { "${it.scheme}:${it.value}" }.toSet()
        val candSchemes = candidate.classifications.map { "${it.scheme}:${it.value}" }.toSet()
        val sharedCount = targetSchemes.intersect(candSchemes).size
        score += sharedCount * 25

        // 6. Length and form similarity:
        val lenDiff = abs(targetLemmaLower.length - candLemmaLower.length)
        if (lenDiff <= 1) score += 30
        else if (lenDiff <= 2) score += 15

        if (targetLemmaLower.firstOrNull() == candLemmaLower.firstOrNull()) {
            score += 20
        }

        return score
    }

    private fun selectMeaningDistractors(
        target: WordEntry,
        primaryMeaning: String,
        distractorPool: List<WordEntry>,
        random: Random
    ): List<String> {
        val targetMeaningsNorm = normalizedMeanings(target) + primaryMeaning.lowercase()
        val eligible = distractorPool.filter { c ->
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

        if (eligible.size < 3) return emptyList()

        val scored = eligible.map { (cand, meaning) ->
            val score = scoreDistractorCandidate(target, cand, primaryMeaning, meaning)
            Triple(cand, meaning, score)
        }.sortedByDescending { it.third }

        // Take top cohesive candidates and shuffle with random for variety
        val topCandidates = scored.take(8).map { it.second }.shuffled(random)
        return topCandidates.take(3)
    }

    private fun selectHeadwordDistractors(
        target: WordEntry,
        primaryMeaning: String,
        distractorPool: List<WordEntry>,
        random: Random
    ): List<String> {
        val targetMeaningsNorm = normalizedMeanings(target) + primaryMeaning.lowercase()
        val eligible = distractorPool.filter { c ->
            c.id != target.id &&
                !c.lemma.equals(target.lemma, ignoreCase = true) &&
                normalizedMeanings(c).none { it in targetMeaningsNorm }
        }.distinctBy { it.lemma.lowercase() }

        if (eligible.size < 3) return emptyList()

        val scored = eligible.map { cand ->
            val candMeaning = getPrimaryMeaning(cand) ?: ""
            val score = scoreDistractorCandidate(target, cand, primaryMeaning, candMeaning)
            cand to score
        }.sortedByDescending { it.second }

        val topCandidates = scored.take(8).map { it.first.lemma }.shuffled(random)
        return topCandidates.take(3)
    }

    fun generateQuestions(
        pool: List<WordEntry>,
        questionCount: Int = 8,
        random: Random = Random.Default,
        distractorPool: List<WordEntry> = pool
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
                }
                // Only allow CONTEXT_CLOZE if there is a natural, non-synthetic sentence
                if (hasNaturalExample) {
                    add(QuizQuestionType.CONTEXT_CLOZE)
                }
                // Only ask PART_OF_SPEECH when context sentence disambiguates it OR headword has 1 POS
                if (hasNaturalExample || isUnambiguousPos) {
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
                val distractors = selectMeaningDistractors(target, primaryMeaning, pool, random)
                if (distractors.size < 3) return null
                val options = (distractors + primaryMeaning).shuffled(random)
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
                    explanation = "${target.lemma} (${target.partOfSpeech.shortCode}) แปลว่า \"$primaryMeaning\""
                )
            }

            QuizQuestionType.HEADWORD_FROM_MEANING -> {
                val distractors = selectHeadwordDistractors(target, primaryMeaning, pool, random)
                if (distractors.size < 3) return null
                val options = (distractors + target.lemma).shuffled(random)
                QuizQuestion(
                    id = "q_${idx}_${target.id}",
                    wordEntry = target,
                    type = type,
                    prompt = primaryMeaning,
                    subtitleHint = "เลือกคำศัพท์ภาษาอังกฤษที่มีความหมายนี้",
                    options = options,
                    correctOptionIndex = options.indexOf(target.lemma),
                    explanation = "\"$primaryMeaning\" ตรงกับคำว่า ${target.lemma} (${target.partOfSpeech.label})"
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
                val distractors = selectHeadwordDistractors(target, primaryMeaning, pool, random)
                if (distractors.size < 3) return null
                val options = (distractors + target.lemma).shuffled(random)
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
                    explanation = explanationText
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
