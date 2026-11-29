package com.catco.app.learning

import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToLong

const val DAY_MS = 86_400_000L

data class Memory(val stability: Double, val difficulty: Double)

data class ScheduledReview(val memory: Memory, val dueAt: Long)

/**
 * FSRS-6 memory model with the default parameter vector.
 * The app uses independent objective grades (Again and Good) and deterministic intervals.
 */
object Fsrs {
    private val weights = doubleArrayOf(
        0.212, 1.2931, 2.3065, 8.2956, 6.4133, 0.8334, 3.0194,
        0.001, 1.8722, 0.1666, 0.796, 1.4835, 0.0614, 0.2629,
        1.6483, 0.6014, 1.8729, 0.5425, 0.0912, 0.0658, 0.1542,
    )
    private const val RETENTION = 0.9
    private val decay = -weights[20]
    private val factor = RETENTION.pow(1 / decay) - 1

    fun review(previous: Memory?, previousAt: Long, at: Long, correct: Boolean): ScheduledReview {
        require(at >= previousAt)
        val rating = if (correct) 3 else 1
        val memory = if (previous == null) {
            Memory(weights[rating - 1], initialDifficulty(rating).coerceIn(1.0, 10.0))
        } else {
            val elapsedDays = (at - previousAt) / DAY_MS
            Memory(
                stability = updatedStability(previous, elapsedDays, rating).coerceAtLeast(0.001),
                difficulty = updatedDifficulty(previous.difficulty, rating),
            )
        }
        val interval = if (correct) {
            val days = (memory.stability / factor * (RETENTION.pow(1 / decay) - 1))
                .roundToLong().coerceIn(1L, 36_500L)
            days * DAY_MS
        } else {
            10 * 60_000L
        }
        return ScheduledReview(memory, at + interval)
    }

    private fun initialDifficulty(rating: Int) = weights[4] - exp(weights[5] * (rating - 1)) + 1

    private fun updatedDifficulty(difficulty: Double, rating: Int): Double {
        val change = -weights[6] * (rating - 3)
        val damped = difficulty + (10 - difficulty) * change / 9
        return (weights[7] * initialDifficulty(4) + (1 - weights[7]) * damped).coerceIn(1.0, 10.0)
    }

    private fun updatedStability(memory: Memory, elapsedDays: Long, rating: Int): Double {
        val (stability, difficulty) = memory
        if (elapsedDays == 0L) {
            val growth = exp(weights[17] * (rating - 3 + weights[18])) * stability.pow(-weights[19])
            return stability * if (rating == 3) max(1.0, growth) else growth
        }
        val retrievability = (1 + factor * elapsedDays / stability).pow(decay)
        return if (rating == 1) {
            val forgotten = weights[11] * difficulty.pow(-weights[12]) *
                ((stability + 1).pow(weights[13]) - 1) * exp((1 - retrievability) * weights[14])
            min(forgotten, stability / exp(weights[17] * weights[18]))
        } else {
            stability * (1 + exp(weights[8]) * (11 - difficulty) * stability.pow(-weights[9]) *
                (exp((1 - retrievability) * weights[10]) - 1))
        }
    }
}
