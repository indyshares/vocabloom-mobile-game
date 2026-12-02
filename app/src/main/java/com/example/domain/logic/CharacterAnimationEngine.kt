package com.example.domain.logic

import com.example.domain.model.MascotAnimationState
import com.example.domain.model.MascotReactionEvent
import com.example.domain.model.MotionQuality
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/**
 * Shared reaction event bus connecting verified learning and progression milestones
 * (flashcards, quiz, pronunciation, SRS, achievements, level up, rank up) to the active mascot.
 */
object MascotReactionBus {
    private val _events = MutableSharedFlow<MascotReactionEvent>(extraBufferCapacity = 16)
    val events: SharedFlow<MascotReactionEvent> = _events.asSharedFlow()

    fun emit(state: MascotAnimationState, source: String) {
        val priority = CharacterAnimationEngine.priorityFor(state)
        _events.tryEmit(MascotReactionEvent(state = state, priorityTier = priority, source = source))
    }
}

/**
 * Pre-allocated particle descriptor stored in a fixed-capacity ring buffer to prevent GC churn.
 */
data class PooledParticle(
    var active: Boolean = false,
    var angleRad: Float = 0f,
    var radiusScale: Float = 1.0f,
    var sizeRatio: Float = 0.03f,
    var alpha: Float = 0.7f
)

class PooledParticleRingBuffer(maxCapacity: Int = 24) {
    private val pool = Array(maxCapacity.coerceAtLeast(0)) { PooledParticle() }

    fun activeParticlesFor(motionQuality: MotionQuality, countRequested: Int): List<PooledParticle> {
        val limit = when (motionQuality) {
            MotionQuality.REDUCE_MOTION -> 0
            MotionQuality.LOW -> countRequested.coerceAtMost(10).coerceAtMost(pool.size)
            MotionQuality.NORMAL -> countRequested.coerceAtMost(pool.size)
        }
        if (limit == 0) return emptyList()
        val result = ArrayList<PooledParticle>(limit)
        for (i in 0 until limit) {
            val p = pool[i]
            p.active = true
            p.angleRad = (i.toFloat() / limit.toFloat()) * (2f * Math.PI.toFloat())
            p.radiusScale = 1.0f + (i % 2) * 0.08f
            p.sizeRatio = if (i % 2 == 0) 0.032f else 0.022f
            p.alpha = if (motionQuality == MotionQuality.LOW) 0.55f else 0.78f
            result += p
        }
        return result
    }
}

/**
 * 7-tier priority state machine and interruption queue for Mascot animations.
 * Priority order:
 * 7: RANK_UP
 * 6: LEVEL_UP
 * 5: ACHIEVEMENT / CELEBRATE
 * 4: MISSION_COMPLETE
 * 3: CORRECT / WRONG / HAPPY / SAD / WAVE / JUMP / SURPRISE
 * 2: CUSTOM_POSE / READING / THINKING / WALKING / DANCE / SLEEP
 * 1: IDLE / BLINK / LOOK_AROUND
 */
class CharacterAnimationEngine(
    private var baseState: MascotAnimationState = MascotAnimationState.IDLE
) {
    private data class ActiveClip(
        val state: MascotAnimationState,
        val priority: Int,
        val startedAtMs: Long,
        val expiresAtMs: Long
    )

    private var activeClip: ActiveClip? = null
    private val pendingQueue = ArrayDeque<Pair<MascotAnimationState, Long>>()

    val currentState: MascotAnimationState
        get() = activeClip?.state ?: baseState

    fun setBaseState(newBase: MascotAnimationState) {
        baseState = newBase
    }

    fun triggerReaction(
        state: MascotAnimationState,
        nowMs: Long = System.currentTimeMillis()
    ): MascotAnimationState {
        val prio = priorityFor(state)
        val dur = durationFor(state)
        val current = activeClip

        if (current == null || nowMs >= current.expiresAtMs || prio > current.priority) {
            if (prio >= PRIORITY_RANK_UP) {
                pendingQueue.clear()
            }
            activeClip = ActiveClip(
                state = state,
                priority = prio,
                startedAtMs = nowMs,
                expiresAtMs = nowMs + dur
            )
        } else if (prio == current.priority && prio <= PRIORITY_REACTION) {
            // Same-tier quick reaction replaces current reaction immediately for snappy quiz/study feedback
            activeClip = ActiveClip(
                state = state,
                priority = prio,
                startedAtMs = nowMs,
                expiresAtMs = nowMs + dur
            )
        } else {
            // Queue behind higher-priority animation (max queue 4, 2500ms freshness window)
            if (pendingQueue.size < 4) {
                pendingQueue.addLast(state to nowMs)
            }
        }
        return currentState
    }

    fun tick(nowMs: Long = System.currentTimeMillis()): MascotAnimationState {
        val current = activeClip ?: return baseState
        if (nowMs < current.expiresAtMs) return current.state

        activeClip = null
        while (pendingQueue.isNotEmpty()) {
            val (nextState, queuedAt) = pendingQueue.removeFirst()
            if (nowMs - queuedAt <= 2_500L) {
                val dur = durationFor(nextState)
                activeClip = ActiveClip(
                    state = nextState,
                    priority = priorityFor(nextState),
                    startedAtMs = nowMs,
                    expiresAtMs = nowMs + dur
                )
                return nextState
            }
        }
        return baseState
    }

    companion object {
        const val PRIORITY_IDLE = 1
        const val PRIORITY_CUSTOM_POSE = 2
        const val PRIORITY_REACTION = 3
        const val PRIORITY_MISSION_COMPLETE = 4
        const val PRIORITY_ACHIEVEMENT = 5
        const val PRIORITY_LEVEL_UP = 6
        const val PRIORITY_RANK_UP = 7

        fun priorityFor(state: MascotAnimationState): Int = when (state) {
            MascotAnimationState.RANK_UP -> PRIORITY_RANK_UP
            MascotAnimationState.LEVEL_UP -> PRIORITY_LEVEL_UP
            MascotAnimationState.CELEBRATE -> PRIORITY_ACHIEVEMENT
            MascotAnimationState.CORRECT,
            MascotAnimationState.WRONG,
            MascotAnimationState.HAPPY,
            MascotAnimationState.SAD,
            MascotAnimationState.JUMP,
            MascotAnimationState.WAVE,
            MascotAnimationState.SURPRISE -> PRIORITY_REACTION
            MascotAnimationState.CUSTOM_POSE,
            MascotAnimationState.READING,
            MascotAnimationState.THINKING,
            MascotAnimationState.WALKING,
            MascotAnimationState.DANCE,
            MascotAnimationState.SLEEP -> PRIORITY_CUSTOM_POSE
            MascotAnimationState.IDLE,
            MascotAnimationState.BLINK,
            MascotAnimationState.LOOK_AROUND -> PRIORITY_IDLE
        }

        fun durationFor(state: MascotAnimationState): Long = when (state) {
            MascotAnimationState.RANK_UP -> 2_200L
            MascotAnimationState.LEVEL_UP -> 1_800L
            MascotAnimationState.CELEBRATE -> 1_500L
            MascotAnimationState.HAPPY,
            MascotAnimationState.WAVE,
            MascotAnimationState.SURPRISE -> 1_100L
            MascotAnimationState.CORRECT,
            MascotAnimationState.WRONG,
            MascotAnimationState.SAD,
            MascotAnimationState.JUMP -> 950L
            MascotAnimationState.BLINK -> 320L
            MascotAnimationState.LOOK_AROUND -> 1_400L
            else -> 1_200L
        }

        /**
         * Maps each MascotAnimationState to its packed sprite sheet ID and cell frame indices.
         * anim_idle_4x3: frames 0..11 (0..5 breath, 6..8 blink, 9..11 look/wave)
         * anim_reactions_4x3: 0=HAPPY, 1=THINKING, 2=READING, 3=WALK, 4=JUMP, 5=WAVE,
         *                     6=DANCE, 7=CELEBRATE, 8=CORRECT, 9=WRONG, 10=SLEEP, 11=SURPRISE
         */
        fun resolveSpriteSheetFrame(state: MascotAnimationState, phase: Float): Pair<String, Int> {
            val p = phase.coerceIn(0f, 0.9999f)
            return when (state) {
                MascotAnimationState.IDLE -> {
                    val idx = when {
                        p > 0.88f -> 6 + (((p - 0.88f) / 0.12f) * 3f).toInt().coerceIn(0, 2)
                        else -> (p * 6f / 0.88f).toInt().coerceIn(0, 5)
                    }
                    "anim_idle_4x3" to idx
                }
                MascotAnimationState.BLINK -> {
                    val idx = 6 + (p * 3f).toInt().coerceIn(0, 2)
                    "anim_idle_4x3" to idx
                }
                MascotAnimationState.LOOK_AROUND -> {
                    val idx = 9 + (p * 3f).toInt().coerceIn(0, 2)
                    "anim_idle_4x3" to idx
                }
                MascotAnimationState.HAPPY -> "anim_reactions_4x3" to 0
                MascotAnimationState.THINKING -> "anim_reactions_4x3" to 1
                MascotAnimationState.READING -> "anim_reactions_4x3" to 2
                MascotAnimationState.WALKING -> "anim_reactions_4x3" to 3
                MascotAnimationState.JUMP -> "anim_reactions_4x3" to 4
                MascotAnimationState.WAVE -> "anim_reactions_4x3" to 5
                MascotAnimationState.DANCE -> "anim_reactions_4x3" to 6
                MascotAnimationState.CELEBRATE -> "anim_reactions_4x3" to 7
                MascotAnimationState.CORRECT -> "anim_reactions_4x3" to 8
                MascotAnimationState.WRONG, MascotAnimationState.SAD -> "anim_reactions_4x3" to 9
                MascotAnimationState.SLEEP -> "anim_reactions_4x3" to 10
                MascotAnimationState.SURPRISE -> "anim_reactions_4x3" to 11
                MascotAnimationState.LEVEL_UP -> "anim_reactions_4x3" to 7
                MascotAnimationState.RANK_UP -> "anim_reactions_4x3" to (if (p < 0.5f) 4 else 7)
                MascotAnimationState.CUSTOM_POSE -> "anim_idle_4x3" to 11
            }
        }
    }
}
