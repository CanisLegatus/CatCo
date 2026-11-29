package com.catco.app.learning

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FsrsTest {
    @Test
    fun schedulesFirstObjectiveSuccessFromDefaultParameters() {
        val first = Fsrs.review(null, 0L, 0L, correct = true)
        assertEquals(2.3065, first.memory.stability, 0.000001)
        assertEquals(2L * DAY_MS, first.dueAt)
    }

    @Test
    fun successfulReviewGrowsStabilityAndLapseSchedulesRelearning() {
        val first = Fsrs.review(null, 0L, 0L, correct = true)
        val second = Fsrs.review(first.memory, 0L, first.dueAt, correct = true)
        assertTrue(second.memory.stability > first.memory.stability)
        val lapse = Fsrs.review(second.memory, first.dueAt, second.dueAt, correct = false)
        assertTrue(lapse.memory.stability < second.memory.stability)
        assertEquals(second.dueAt + 600_000L, lapse.dueAt)
    }
}
