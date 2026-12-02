package com.example.domain.logic

import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

enum class PronunciationGrade {
    EXCELLENT,
    GOOD,
    NEEDS_PRACTICE
}

data class PronunciationCheckResult(
    val targetWord: String,
    val recognizedText: String,
    val scorePercent: Int,
    val grade: PronunciationGrade,
    val targetPhonetic: String,
    val spokenPhonetic: String,
    val engineUsed: String,
    val isExactMatch: Boolean
)

/**
 * Pure-Kotlin Open-Source Pronunciation Scorer (Grapheme-to-Phoneme + IPA Alignment + Levenshtein).
 * Runs 100% locally on Android with zero cloud dependencies.
 */
object PhoneticPronunciationScorer {

    fun evaluate(
        targetWord: String,
        targetIpa: String?,
        spokenHypotheses: List<String>,
        engineUsed: String
    ): PronunciationCheckResult {
        val cleanTarget = normalizeText(targetWord)
        val candidates = spokenHypotheses
            .map { normalizeText(it) }
            .filter { it.isNotBlank() }
            .distinct()

        if (cleanTarget.isBlank() || candidates.isEmpty()) {
            return PronunciationCheckResult(
                targetWord = targetWord,
                recognizedText = "",
                scorePercent = 0,
                grade = PronunciationGrade.NEEDS_PRACTICE,
                targetPhonetic = toPhoneticCode(targetWord),
                spokenPhonetic = "",
                engineUsed = engineUsed,
                isExactMatch = false
            )
        }

        val targetPhon = toPhoneticCode(cleanTarget)
        val targetIpaNorm = ipaToComparablePhonemes(targetIpa)

        var bestCandidate = candidates.first()
        var bestScore = -1
        var bestSpokenPhon = ""
        var bestExact = false

        for (cand in candidates) {
            // Also check single-word slice if STT returned a short phrase containing the word
            val tokens = cand.split(" ").filter { it.isNotBlank() }
            val subCandidates = if (tokens.size > 1 && !cleanTarget.contains(" ")) {
                listOf(cand) + tokens
            } else {
                listOf(cand)
            }

            for (sub in subCandidates) {
                val exact = sub == cleanTarget
                val textSim = normalizedSimilarity(cleanTarget, sub)
                val candPhon = toPhoneticCode(sub)
                val phonSim = normalizedSimilarity(targetPhon, candPhon)
                val ipaSim = if (targetIpaNorm.isNotBlank()) {
                    normalizedSimilarity(targetIpaNorm, candPhon)
                } else {
                    phonSim
                }

                val combined = if (exact) {
                    100
                } else {
                    ((textSim * 0.40 + phonSim * 0.42 + ipaSim * 0.18) * 100.0)
                        .roundToInt()
                        .coerceIn(0, 99)
                }

                if (combined > bestScore) {
                    bestScore = combined
                    bestCandidate = cand
                    bestSpokenPhon = candPhon
                    bestExact = exact
                }
            }
        }

        val grade = when {
            bestScore >= 85 -> PronunciationGrade.EXCELLENT
            bestScore >= 65 -> PronunciationGrade.GOOD
            else -> PronunciationGrade.NEEDS_PRACTICE
        }

        return PronunciationCheckResult(
            targetWord = targetWord,
            recognizedText = bestCandidate,
            scorePercent = bestScore.coerceIn(0, 100),
            grade = grade,
            targetPhonetic = targetPhon,
            spokenPhonetic = bestSpokenPhon,
            engineUsed = engineUsed,
            isExactMatch = bestExact
        )
    }

    fun normalizeText(raw: String): String {
        return raw.lowercase()
            .replace(Regex("[^a-z\\s'-]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    /**
     * Converts English spelling into a simplified ARPAbet/IPA-inspired phonetic string
     * so homophones and minor spelling differences (e.g. 'ph' vs 'f', 'c' vs 'k'/'s') align accurately.
     */
    fun toPhoneticCode(raw: String): String {
        var s = normalizeText(raw).replace("'", "").replace("-", "")
        if (s.isEmpty()) return ""

        val replacements = listOf(
            "tion" to "SHAN",
            "sion" to "ZHAN",
            "tious" to "SHAS",
            "cious" to "SHAS",
            "ough" to "OF",
            "aught" to "OT",
            "ought" to "OT",
            "igh" to "AY",
            "eigh" to "AY",
            "ph" to "F",
            "sh" to "SH",
            "ch" to "CH",
            "th" to "TH",
            "wh" to "W",
            "qu" to "KW",
            "kn" to "N",
            "wr" to "R",
            "gn" to "N",
            "ck" to "K",
            "dg" to "J",
            "ce" to "SE",
            "ci" to "SI",
            "cy" to "SI",
            "ge" to "JE",
            "gi" to "JI",
            "gy" to "JI",
            "oo" to "U",
            "ee" to "I",
            "ea" to "I",
            "ai" to "AY",
            "ay" to "AY",
            "oi" to "OY",
            "oy" to "OY",
            "ou" to "AW",
            "ow" to "AW",
            "au" to "O",
            "aw" to "O"
        )
        for ((from, to) in replacements) {
            s = s.replace(from, to)
        }
        // Replace remaining 'c' -> 'k', 'x' -> 'ks', 'z' -> 's'
        s = s.replace('c', 'k').replace('x', 'k').replace('q', 'k')
        // Collapse consecutive duplicate characters
        val sb = StringBuilder()
        var prev: Char? = null
        for (ch in s.lowercase()) {
            if (ch == ' ') {
                sb.append(' ')
                prev = null
                continue
            }
            if (ch != prev) {
                sb.append(ch)
                prev = ch
            }
        }
        val out = sb.toString().trim()
        return if (out.length > 3 && out.endsWith("e")) out.dropLast(1) else out
    }

    fun ipaToComparablePhonemes(ipa: String?): String {
        if (ipa.isNullOrBlank()) return ""
        return ipa.lowercase()
            .replace("/", "")
            .replace("ˈ", "")
            .replace("ˌ", "")
            .replace("ː", "")
            .replace("ə", "a")
            .replace("ʌ", "a")
            .replace("ɑ", "a")
            .replace("æ", "a")
            .replace("ɪ", "i")
            .replace("i", "i")
            .replace("ʊ", "u")
            .replace("u", "u")
            .replace("ɛ", "e")
            .replace("ɔ", "o")
            .replace("ʃ", "sh")
            .replace("tʃ", "ch")
            .replace("dʒ", "j")
            .replace("θ", "th")
            .replace("ð", "th")
            .replace("ŋ", "ng")
            .replace(Regex("[^a-z\\s]"), "")
            .trim()
    }

    private fun normalizedSimilarity(a: String, b: String): Double {
        if (a == b) return 1.0
        val maxLen = max(a.length, b.length)
        if (maxLen == 0) return 1.0
        val dist = levenshtein(a, b)
        return (1.0 - dist.toDouble() / maxLen.toDouble()).coerceIn(0.0, 1.0)
    }

    private fun levenshtein(a: String, b: String): Int {
        if (a == b) return 0
        if (a.isEmpty()) return b.length
        if (b.isEmpty()) return a.length
        var prev = IntArray(b.length + 1) { it }
        var curr = IntArray(b.length + 1)
        for (i in 1..a.length) {
            curr[0] = i
            for (j in 1..b.length) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                curr[j] = min(
                    min(curr[j - 1] + 1, prev[j] + 1),
                    prev[j - 1] + cost
                )
            }
            val tmp = prev
            prev = curr
            curr = tmp
        }
        return prev[b.length]
    }
}
