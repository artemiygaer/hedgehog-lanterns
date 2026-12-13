package io.github.artemiygaer.hedgehog.blending

import io.github.artemiygaer.hedgehog.learning.LessonCard
import kotlin.random.Random

data class RiverLetter(val sample: String, val name: String, val example: String, val word: String)

enum class Kind {
    Letter,
    Blend,
    Read,
    Picture,
}

data class RiverStep(
    val kind: Kind,
    val text: String,
    val alternatives: List<String> = emptyList(),
) {
    fun choices(seed: Int) = (alternatives + text).shuffled(Random(seed))
}

data class Crossing(val id: String, val title: String, val steps: List<RiverStep>) {
    val card = LessonCard(id, title, "", steps.size)
}

object RiverCourse {
    const val first = "АОУМСК"
    const val rest = "НЛРТИБВГДПЗФХЫЭЙЕЁЮЯЖШЧЩЦЬЪ"
    val words = listOf("МАК", "СОК", "СОМ")

    private fun letters(sequence: String, known: String) =
        sequence.mapIndexed { i, c ->
            val previous = (known + sequence.take(i)).ifEmpty { "О" }
            val others = previous.takeLast(2).map { it.toString() }
            RiverStep(Kind.Letter, c.toString(), others)
        }

    val start = Crossing("river_bank_v1", "У берега", letters(first, ""))
    val forest = Crossing("river_abc_v1", "Лесная азбука", letters(rest, first))
    val bridge =
        Crossing(
            "river_bridge_v1",
            "Слоги на мосту",
            listOf(
                RiverStep(Kind.Read, "У", listOf("О")),
                RiverStep(Kind.Blend, "МА"),
                RiverStep(Kind.Read, "МУ", listOf("МА")),
                RiverStep(Kind.Read, "МО", listOf("МУ")),
                RiverStep(Kind.Blend, "СО"),
                RiverStep(Kind.Read, "СУ", listOf("МУ")),
            ),
        )
    val meadow =
        Crossing(
            "river_meadow_v1",
            "На другом берегу",
            listOf(RiverStep(Kind.Blend, "МАК")) +
                words.map { RiverStep(Kind.Picture, it, words - it) },
        )
    val chapters = listOf(start, forest, bridge, meadow)

    fun route(full: Boolean) = chapters.filter { full || it != forest }

    fun next(full: Boolean, done: (LessonCard) -> Boolean): Crossing? =
        route(full).firstOrNull { !done(it.card) }

    // Сначала шесть дощечек до второго фонаря, затем четыре до берега.
    fun distance(chapter: Crossing, completed: Int): Float {
        val fraction = completed.coerceIn(0, chapter.steps.size).toFloat() / chapter.steps.size
        return when (chapter) {
            bridge -> fraction * 2f / 3
            meadow -> (2f + fraction) / 3
            else -> 0f
        }
    }

    fun sample(text: String): String =
        when (text) {
            "У" -> "letters/sound_u.wav"
            "О" -> "letters/sound_o.wav"
            "МА" -> "letters/read_m.wav"
            "МУ" -> "letters/read_u.wav"
            "МО" -> "letters/read_o.wav"
            "СО" -> voice("so")
            "СУ" -> voice("su")
            "МАК" -> "letters/word_m.wav"
            "СОК" -> voice("sok")
            "СОМ" -> voice("som")
            else -> error("Нет записи для $text")
        }

    fun voice(name: String) = "river/$name.wav"

    fun guide(text: String) =
        when (text) {
            "МА" -> voice("guide_ma")
            "СО" -> voice("guide_so")
            "МАК" -> voice("guide_mak")
            else -> error("Нет слитного образца для $text")
        }
}
