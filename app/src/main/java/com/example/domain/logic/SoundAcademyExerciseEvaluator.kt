package com.example.domain.logic

import com.example.domain.model.SoundExercise
import com.example.domain.model.SoundExerciseType

data class ExerciseEvaluationResult(
    val exerciseId: String,
    val isCorrect: Boolean,
    val selectedOptionIds: List<String>,
    val expectedOptionIds: List<String>,
    val feedbackTh: String,
    val feedbackEn: String
)

object SoundAcademyExerciseEvaluator {

    fun evaluate(
        exercise: SoundExercise,
        selectedOptionIds: List<String>,
        hasRecordedSelfComparison: Boolean = false
    ): ExerciseEvaluationResult {
        val cleanedSelection = selectedOptionIds.filter { it.isNotBlank() }
        val expected = exercise.correctOptionIds

        val isCorrect = when (exercise.type) {
            SoundExerciseType.WORD_BUILDER -> {
                cleanedSelection == expected
            }
            SoundExerciseType.SHADOWING -> {
                val chosen = cleanedSelection.firstOrNull()
                chosen != null && (chosen in expected || hasRecordedSelfComparison)
            }
            SoundExerciseType.SOUND_MATCH,
            SoundExerciseType.LISTEN_AND_CHOOSE,
            SoundExerciseType.SOUND_SORTING,
            SoundExerciseType.MINIMAL_PAIR_BATTLE,
            SoundExerciseType.MOUTH_POSITION,
            SoundExerciseType.STRESS_DETECTIVE,
            SoundExerciseType.INTONATION_CHALLENGE,
            SoundExerciseType.SOUND_MASTER_QUIZ -> {
                if (expected.size == 1) {
                    cleanedSelection.size == 1 && cleanedSelection.first() == expected.first()
                } else {
                    cleanedSelection.toSet() == expected.toSet()
                }
            }
        }

        val fbTh = if (isCorrect) {
            exercise.explanationTh
        } else {
            val answerLabel = expected.mapNotNull { id ->
                exercise.options.firstOrNull { it.id == id }?.label
            }.joinToString(" → ")
            if (answerLabel.isNotBlank()) {
                "ลองสังเกตอีกครั้ง: คำตอบที่ถูกคือ \"$answerLabel\" — ${exercise.explanationTh}"
            } else {
                exercise.explanationTh
            }
        }

        val fbEn = if (isCorrect) {
            exercise.explanationEn
        } else {
            val answerLabel = expected.mapNotNull { id ->
                exercise.options.firstOrNull { it.id == id }?.label
            }.joinToString(" -> ")
            if (answerLabel.isNotBlank()) {
                "Almost there — expected \"$answerLabel\". ${exercise.explanationEn}"
            } else {
                exercise.explanationEn
            }
        }

        return ExerciseEvaluationResult(
            exerciseId = exercise.exerciseId,
            isCorrect = isCorrect,
            selectedOptionIds = cleanedSelection,
            expectedOptionIds = expected,
            feedbackTh = fbTh,
            feedbackEn = fbEn
        )
    }

    fun computeScorePercent(
        totalExercises: Int,
        passedExerciseIds: Set<String>
    ): Int {
        if (totalExercises <= 0) return 100
        return ((passedExerciseIds.size.toFloat() / totalExercises.toFloat()) * 100f)
            .toInt()
            .coerceIn(0, 100)
    }
}
