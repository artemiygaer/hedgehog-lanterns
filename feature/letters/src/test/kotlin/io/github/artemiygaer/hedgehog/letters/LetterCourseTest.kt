package io.github.artemiygaer.hedgehog.letters

import io.github.artemiygaer.hedgehog.learning.AnswerOutcome
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LetterCourseTest {
    @Test
    fun courseCoversTenLettersWithoutTestingUnintroducedMaterial() {
        val lessons = LetterCourse.lessons
        assertEquals(6, lessons.size)
        assertEquals(6, lessons.map { it.card.id }.distinct().size)
        assertEquals(30, lessons.sumOf { it.tasks.size })

        val introduced = mutableSetOf<Letter>()
        val exercises = mutableSetOf<LetterExercise>()
        for (lesson in lessons) {
            assertEquals(lesson.tasks.size, lesson.card.taskCount)
            assertTrue(lesson.introduction.none { it in introduced })
            introduced += lesson.introduction
            for (task in lesson.tasks) {
                assertTrue(task.choices.all { it in introduced })
                assertEquals(1, task.choices.count { it == task.target })
                exercises += task.exercise
            }
        }
        assertEquals(Letter.entries.toSet(), introduced)
        assertEquals(LetterExercise.entries.toSet(), exercises)
    }

    @Test
    fun aHintAndARetryHaveDistinctOutcomes() {
        assertEquals(AnswerOutcome.Independent, Attempt().outcome())
        assertEquals(AnswerOutcome.Retry, Attempt().wrongAnswer().outcome())
        assertEquals(AnswerOutcome.Guided, Attempt().hint().outcome())
        assertEquals(AnswerOutcome.Guided, Attempt().wrongAnswer().wrongAnswer().outcome())
    }
}
