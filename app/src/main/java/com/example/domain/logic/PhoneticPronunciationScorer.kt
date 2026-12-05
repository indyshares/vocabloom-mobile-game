package com.example.domain.logic

import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

enum class PronunciationGrade {
    EXCELLENT,
    GOOD,
    NEEDS_PRACTICE
}

enum class ThaiL1PitfallTag {
    FINAL_CONSONANT_DROP,
    DENTAL_FRICATIVE_TH,
    R_L_SUBSTITUTION,
    V_W_F_SUBSTITUTION,
    CONSONANT_CLUSTER
}

data class PronunciationCheckResult(
    val targetWord: String,
    val recognizedText: String,
    val scorePercent: Int,
    val grade: PronunciationGrade,
    val targetPhonetic: String,
    val spokenPhonetic: String,
    val engineUsed: String,
    val isExactMatch: Boolean,
    val diagnosticTipTh: String? = null,
    val diagnosticTipEn: String? = null,
    val pitfallTag: ThaiL1PitfallTag? = null
)

/**
 * Pure-Kotlin Open-Source Pronunciation Scorer (Thai-L1 Aware G2P + IPA Alignment + Levenshtein).
 * Runs 100% locally on Android with zero cloud dependencies.
 */
object PhoneticPronunciationScorer {

    private val VOICED_TH_WORDS = setOf(
        "the", "this", "that", "these", "those", "they", "them", "their", "theirs",
        "there", "then", "than", "though", "thus", "with", "within", "without",
        "mother", "father", "brother", "other", "another", "together", "weather",
        "feather", "leather", "breathe", "smooth", "bathe", "clothe", "soothe"
    )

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
                isExactMatch = false,
                diagnosticTipTh = "ยังจับเสียงพูดไม่ชัดเจน ลองพูดใกล้ไมโครโฟนและออกเสียงให้เต็มคำอีกครั้ง",
                diagnosticTipEn = "No speech captured clearly. Speak closer to the mic and articulate clearly."
            )
        }

        val targetPhon = toPhoneticCode(cleanTarget, targetIpa)
        val targetIpaNorm = ipaToComparablePhonemes(targetIpa)

        var bestCandidate = candidates.first()
        var bestSubCandidate = candidates.first()
        var bestScore = -1
        var bestSpokenPhon = ""
        var bestExact = false

        for (cand in candidates) {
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
                    ((textSim * 0.36 + phonSim * 0.44 + ipaSim * 0.20) * 100.0)
                        .roundToInt()
                        .coerceIn(0, 99)
                }

                if (combined > bestScore) {
                    bestScore = combined
                    bestCandidate = cand
                    bestSubCandidate = sub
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

        val (pitfall, tipTh, tipEn) = if (bestExact || bestScore >= 92) {
            Triple(null, null, null)
        } else {
            diagnoseThaiL1Pitfall(cleanTarget, bestSubCandidate, targetIpa)
        }

        return PronunciationCheckResult(
            targetWord = targetWord,
            recognizedText = bestCandidate,
            scorePercent = bestScore.coerceIn(0, 100),
            grade = grade,
            targetPhonetic = targetPhon,
            spokenPhonetic = bestSpokenPhon,
            engineUsed = engineUsed,
            isExactMatch = bestExact,
            diagnosticTipTh = tipTh,
            diagnosticTipEn = tipEn,
            pitfallTag = pitfall
        )
    }

    private fun diagnoseThaiL1Pitfall(
        target: String,
        spoken: String,
        targetIpa: String?
    ): Triple<ThaiL1PitfallTag?, String?, String?> {
        val ipa = targetIpa.orEmpty()
        val hasDental = "θ" in ipa || "ð" in ipa || target.contains("th")
        if (hasDental && !spoken.contains("th") && spoken != target) {
            val isVoiced = "ð" in ipa || target in VOICED_TH_WORDS
            return Triple(
                ThaiL1PitfallTag.DENTAL_FRICATIVE_TH,
                if (isVoiced) "เสียง /ð/ ต้องแลบลิ้นแตะฟันบนเบา ๆ พร้อมสั่นคอ (ระวังอย่าออกเป็น /ด/ หรือ /ซ/)" else "เสียง /θ/ ต้องแลบลิ้นแตะฟันบนแล้วเป่าลมผ่าน (ระวังอย่าออกเป็น /ท/ หรือ /ส/)",
                if (isVoiced) "Place tongue tip lightly between teeth and vibrate vocal folds for /ð/." else "Place tongue tip between teeth and blow steady air for /θ/."
            )
        }

        val targetFinal = target.lastOrNull()
        val finalObstruents = setOf('t', 'd', 's', 'z', 'k', 'p', 'v', 'f', 'h')
        if (targetFinal in finalObstruents && spoken.length < target.length && spoken.lastOrNull() != targetFinal) {
            return Triple(
                ThaiL1PitfallTag.FINAL_CONSONANT_DROP,
                "ระวังเสียงท้ายคำ '$targetFinal' หล่นหาย (ภาษาไทยมักกักเสียงท้าย ให้ปล่อยลมเบา ๆ ตอนจบคำ)",
                "Release the final consonant '$targetFinal' clearly instead of stopping it silently."
            )
        }

        if (('r' in target && 'l' in spoken && 'l' !in target) || ('l' in target && 'r' in spoken && 'r' !in target)) {
            return Triple(
                ThaiL1PitfallTag.R_L_SUBSTITUTION,
                "สังเกตเสียง /r/ (ห่อลิ้นไม่แตะเพดาน) กับ /l/ (ปลายลิ้นแตะปุ่มเหงือกชัดเจน)",
                "Distinguish /r/ (tongue curled back without touching) from /l/ (tip touches alveolar ridge)."
            )
        }

        if (('v' in target && ('w' in spoken || 'f' in spoken)) || ('w' in target && 'v' in spoken)) {
            return Triple(
                ThaiL1PitfallTag.V_W_F_SUBSTITUTION,
                "เสียง /v/ ให้ฟันบนแตะริมฝีปากล่างแล้วสั่นคอ ส่วน /w/ ให้ห่อปากกลมไม่ต้องแตะฟัน",
                "For /v/, touch upper teeth to lower lip with voicing; for /w/, round lips without contact."
            )
        }

        if (Regex("^[bcdfghjklmnpqrstvwxyz]{2,}|[bcdfghjklmnpqrstvwxyz]{2,}$").containsMatchIn(target)) {
            return Triple(
                ThaiL1PitfallTag.CONSONANT_CLUSTER,
                "คำนี้มีเสียงควบกล้ำ ลองออกเสียงพยัญชนะคู่ติดกันโดยไม่แทรกสระระหว่างกลาง",
                "Pronounce the consonant cluster smoothly without inserting an extra vowel."
            )
        }

        return Triple(null, null, null)
    }

    fun normalizeText(raw: String): String {
        return raw.lowercase()
            .replace(Regex("[^a-z\\s'-]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    /**
     * Converts English spelling into an IPA-aligned phonetic string distinguishing
     * voiced /ð/ vs voiceless /θ/, /ks/ for 'x', and preserving final consonants.
     */
    fun toPhoneticCode(raw: String, targetIpa: String? = null): String {
        var s = normalizeText(raw).replace("'", "").replace("-", "")
        if (s.isEmpty()) return ""

        val thToken = when {
            targetIpa != null && "ð" in targetIpa -> "DH"
            s in VOICED_TH_WORDS -> "DH"
            else -> "TH"
        }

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
            "zh" to "ZH",
            "th" to thToken,
            "ng" to "NG",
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
            "aw" to "O",
            "x" to "KS"
        )
        for ((from, to) in replacements) {
            s = s.replace(from, to)
        }
        s = s.replace('c', 'k').replace('q', 'k')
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
        // Only drop silent trailing 'e' when preceded by consonant and not a short 2-3 char word
        return if (out.length > 3 && out.endsWith("e") && out[out.length - 2] !in "aeiou") out.dropLast(1) else out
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
            .replace("ʒ", "zh")
            .replace("θ", "th")
            .replace("ð", "dh")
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
