package io.github.artemiygaer.hedgehog.letters

import io.github.artemiygaer.hedgehog.design.ForestFind
import io.github.artemiygaer.hedgehog.learning.AnswerOutcome
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LetterCourseTest {
    @Test
    fun allAlphabetAndCourseRecordingsExist() {
        val assets = File("src/main/assets")
        val alphabet = assets.resolve("letters/alphabet.txt").bufferedReader().use(::readAlphabet)
        assertEquals("АБВГДЕЁЖЗИЙКЛМНОПРСТУФХЦЧШЩЪЫЬЭЮЯ", alphabet.joinToString("") { it.glyph })
        assertEquals(33, alphabet.distinctBy { it.id }.size)
        assertEquals(listOf("Ъ", "Ь"), alphabet.filter { it.sign }.map { it.glyph })
        assertEquals(15, alphabet.count { it.soft.isNotEmpty() })
        for (card in alphabet) {
            assertEquals(card.sign, card.sample.startsWith("letters/sign_"))
            assertTrue(card.reading.isNotBlank() && card.word.isNotBlank())
            for (file in listOf(card.name, card.sample) + card.examples.map { it.second }) {
                assertTrue(file, assets.resolve(file).length() > 44)
            }
        }
        for (letter in Letter.entries) {
            val card = alphabet.single { it.glyph == letter.glyph }
            assertEquals(card.sample, letter.soundClip)
            assertEquals(card.name, letter.nameClip)
            assertEquals(card.wordClip, letter.wordClip)
            assertEquals(card.word, card.examples.single { it.second == letter.wordClip }.first)
            assertTrue(assets.resolve(letter.exerciseClip).length() > 44)
        }
        assertEquals("МА", alphabet.single { it.glyph == "М" }.reading)
        assertEquals("НА", alphabet.single { it.glyph == "Н" }.reading)
    }

    @Test
    fun allRewardsHaveThreeVoicePairsAndDistinctPickupSounds() {
        val assets = File("src/main/assets")
        val variants = mutableMapOf<ForestFind, MutableSet<Pair<String, String>>>()
        val sounds = mutableSetOf<LetterEffect>()
        LetterCourse.lessons.forEachIndexed { index, lesson ->
            val finds = mutableSetOf<ForestFind>()
            lesson.tasks.indices.forEach { task ->
                val cue = LetterRewards.forTask(index, task)
                assertTrue(finds.add(cue.find))
                sounds.add(cue.pickup)
                val pair = cue.invitation.forLesson(index) to cue.thanks.forLesson(index)
                variants.getOrPut(cue.find) { mutableSetOf() }.add(pair)
                for (file in
                    listOf(
                        pair.first,
                        pair.second,
                        cue.pickup.clip,
                        LetterVoice.Lantern.forLesson(index),
                    )) {
                    assertTrue(file, assets.resolve(file).length() > 44)
                }
            }
            assertEquals(ForestFind.entries.toSet(), finds)
        }
        assertEquals(5, sounds.size)
        assertTrue(variants.values.all { it.size == 3 })
    }

    @Test
    fun courseCoversAllLettersWithoutTestingUnintroducedMaterial() {
        val lessons = LetterCourse.lessons
        assertEquals(18, lessons.size)
        assertEquals(18, lessons.map { it.card.id }.distinct().size)
        assertEquals(90, lessons.sumOf { it.tasks.size })
        assertEquals(
            listOf("clearing", "grass", "stream", "trees", "hill", "festival"),
            lessons.take(6).map { it.card.id },
        )
        val tasks = lessons.flatMap { it.tasks }
        assertEquals(33, Letter.entries.size)
        assertEquals(
            Letter.entries.toSet(),
            tasks.filter { it.exercise == LetterExercise.FindLetter }.map { it.target }.toSet(),
        )
        assertEquals(
            Letter.entries.filterNot { it.sign }.toSet(),
            tasks.filter { it.exercise == LetterExercise.FindSound }.map { it.target }.toSet(),
        )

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
    fun walksTeachAllLettersAndRepeatThemInDifferentRounds() {
        var data = FireflyProgress()
        val random = kotlin.random.Random(823)
        repeat(55) {
            val route = data.plan(random = random)
            assertEquals(5, route.length)
            assertTrue(FireflyProgress.group(route).size in 2..3)
            assertTrue(route.zipWithNext().none { (a, b) -> a == b })
            val round = data.walks
            for (i in route.indices) {
                if (i > 0) assertEquals(route, data.plan())
                data = data.record(round, route, i, AnswerOutcome.Independent)
                assertEquals(data, data.record(round, route, i, AnswerOutcome.Retry))
            }
            assertEquals(round + 1, data.walks)
            assertEquals(0, data.step)
        }
        assertEquals(33, data.recall.size)
        assertTrue(data.recall.values.all { it.cleanWalks == 2 })
        for (letter in Letter.entries) {
            assertTrue(FireflyProgress().plan(letter).count { it.toString() == letter.glyph } >= 2)
            assertTrue(data.plan(letter).count { it.toString() == letter.glyph } >= 2)
        }
    }

    @Test
    fun helpAndMistakesBringLettersBackWithoutAwardingExtraCredit() {
        var data = FireflyProgress(revisit = setOf(Letter.Sch))
        val path = data.plan()
        assertTrue("Щ" in path)
        path.indices.forEach { index ->
            data =
                data.record(
                    0,
                    path,
                    index,
                    if (index == 0) AnswerOutcome.Guided else AnswerOutcome.Independent,
                )
        }
        assertEquals(0, data.recall.getValue(FireflyProgress.target(path, 0)).cleanWalks)
        assertTrue(data.recall.values.all { it.cleanWalks <= 1 })
        assertTrue(path.first() in data.plan())
        assertEquals(1, data.toRepeat.size)
        assertEquals(0, data.revisit.size)
    }

    @Test
    fun aHintAndARetryHaveDistinctOutcomes() {
        assertEquals(AnswerOutcome.Independent, Attempt().outcome())
        assertEquals(AnswerOutcome.Retry, Attempt().wrongAnswer().outcome())
        assertEquals(AnswerOutcome.Guided, Attempt().hint().outcome())
        assertEquals(AnswerOutcome.Retry, Attempt().wrongAnswer().wrongAnswer().outcome())
    }
}
