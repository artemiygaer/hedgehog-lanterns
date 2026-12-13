package io.github.artemiygaer.hedgehog.blending

import java.io.File
import org.junit.Assert.*
import org.junit.Test

class RiverCourseTest {
    private val course = RiverCourse
    private val alphabet = "АБВГДЕЁЖЗИЙКЛМНОПРСТУФХЦЧШЩЪЫЬЭЮЯ"

    @Test
    fun allLettersHaveOneStepAndBothRoutesTeachBeforeReading() {
        for (full in listOf(false, true)) {
            val steps = course.route(full).flatMap { it.steps }
            val letters = steps.takeWhile { it.kind == Kind.Letter }.joinToString("") { it.text }
            assertEquals(
                if (full) alphabet.toList() else "АКМОСУ".toList(),
                letters.toList().sortedBy { alphabet.indexOf(it) },
            )
            for (step in steps.drop(letters.length)) {
                assertTrue(step.text.all { it in letters })
                assertTrue(step.alternatives.all { option -> option.all { it in letters } })
            }
            assertEquals(
                listOf("МАК", "СОК", "СОМ"),
                steps.filter { it.kind == Kind.Picture }.map { it.text },
            )
        }
    }

    @Test
    fun routesShareProgressAndKeepExtraLettersBeforeTheBridge() {
        assertEquals(course.start, course.next(true) { false })
        assertEquals(course.forest, course.next(true) { it == course.start.card })
        assertEquals(course.bridge, course.next(false) { it == course.start.card })
        assertNull(course.next(false) { it != course.forest.card })
        assertEquals(course.forest, course.next(true) { it != course.forest.card })
        assertNull(course.next(true) { true })
        assertEquals(4, course.chapters.map { it.id }.distinct().size)
    }

    @Test
    fun ordersSurviveRecreationAndOnlyOneChoiceMatches() {
        for (step in course.chapters.flatMap { it.steps }.filter { it.kind != Kind.Blend }) {
            val positions =
                (0..40).map { seed ->
                    val options = step.choices(seed)
                    assertEquals(options, step.choices(seed))
                    assertEquals(options.distinct(), options)
                    assertEquals(1, options.count { it == step.text })
                    if (step.kind == Kind.Read) assertEquals(2, options.size)
                    options.indexOf(step.text)
                }
            assertTrue(positions.distinct().size > 1)
        }
    }

    @Test
    fun eachFinishedStepLightsOnePlankAndTheRouteHasThreeLanterns() {
        assertEquals(0f, course.distance(course.start, 6))
        val progress =
            listOf(course.bridge, course.meadow).flatMap { ch ->
                (1..ch.steps.size).map { course.distance(ch, it) }
            }
        assertTrue(progress.zipWithNext().all { (a, b) -> a < b })
        assertEquals(course.distance(course.meadow, 0), progress[5])
        assertEquals(listOf(0, 0, 1, 1, 1, 2, 2, 2, 2, 3), progress.map { (it * 3).toInt() })
        assertEquals(1f, progress.last())
    }

    @Test
    fun allReadingsAndExamplesExist() {
        val letters = File("../letters/src/main/assets/letters/alphabet.txt").readLines()
        assertEquals(alphabet, letters.joinToString("") { it.substringBefore('|') })
        val files =
            course.chapters
                .flatMap { it.steps }
                .filter { it.kind != Kind.Letter }
                .flatMap { it.choices(1) }
                .map { course.sample(it) }
                .toSet()
        val guides =
            course.chapters
                .flatMap { it.steps }
                .filter { it.kind == Kind.Blend }
                .map { course.guide(it.text) }
        for (file in files + guides) {
            val base = if (file.startsWith("letters")) "../letters" else "."
            assertTrue(file, File("$base/src/main/assets/$file").length() > 44)
        }
    }
}
