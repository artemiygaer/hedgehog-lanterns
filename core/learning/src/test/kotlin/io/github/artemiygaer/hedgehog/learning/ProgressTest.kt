package io.github.artemiygaer.hedgehog.learning

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProgressTest {
    @Test
    fun recordsAnswersInOrderAndIgnoresDuplicateOrSkippedEvents() {
        val first = LessonProgress().record(0, AnswerOutcome.Independent)
        assertEquals(first, first.record(0, AnswerOutcome.Guided))
        assertEquals(first, first.record(2, AnswerOutcome.Retry))
        val complete = first.record(1, AnswerOutcome.Retry).record(2, AnswerOutcome.Guided)
        assertEquals(LessonProgress(1, 1, 1), complete)
        assertTrue(complete.isComplete(3))
        assertFalse(complete.isComplete(4))
    }
}
