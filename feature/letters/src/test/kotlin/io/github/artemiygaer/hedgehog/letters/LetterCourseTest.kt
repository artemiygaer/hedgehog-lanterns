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
        assertEquals(AnswerOutcome.Retry, Attempt().wrongAnswer().wrongAnswer().outcome())
    }
}
