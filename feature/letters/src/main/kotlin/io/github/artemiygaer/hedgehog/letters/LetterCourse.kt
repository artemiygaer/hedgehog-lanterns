package io.github.artemiygaer.hedgehog.letters

import io.github.artemiygaer.hedgehog.learning.LessonCard

enum class Letter(val glyph: String, val id: String) {
    A("А", "a"),
    O("О", "o"),
    U("У", "u"),
    M("М", "m"),
    S("С", "s"),
    N("Н", "n"),
    L("Л", "l"),
    R("Р", "r"),
    K("К", "k"),
    T("Т", "t");

    val soundClip: String get() = "letters/sound_$id.wav"
    val wordClip: String get() = "letters/word_$id.wav"
    val nameClip: String get() = "letters/name_$id.wav"
    val exerciseClip: String get() = when (this) {
        A, O, U -> soundClip
        else -> "letters/cue_$id.wav"
    }
}

enum class LetterExercise {
    FindLetter,
    FindSound,
}

data class LetterTask(
    val exercise: LetterExercise,
    val target: Letter,
    val choices: List<Letter>,
) {
    init {
        require(choices.size in 2..3 && choices.distinct() == choices)
        require(target in choices)
    }
}

data class LetterLesson(
    val card: LessonCard,
    val introduction: List<Letter>,
    val tasks: List<LetterTask>,
)

object LetterCourse {
    private fun letter(target: Letter, vararg choices: Letter) =
        LetterTask(LetterExercise.FindLetter, target, choices.toList())

    private fun sound(target: Letter, vararg choices: Letter) =
        LetterTask(LetterExercise.FindSound, target, choices.toList())

    private fun lesson(
        id: String,
        title: String,
        letters: List<Letter>,
        vararg tasks: LetterTask,
    ) = LetterLesson(
        LessonCard(id, title, letters.joinToString("  ") { it.glyph }, tasks.size),
        letters,
        tasks.toList(),
    )

    private val a = Letter.A
    private val o = Letter.O
    private val u = Letter.U
    private val m = Letter.M
    private val s = Letter.S
    private val n = Letter.N
    private val l = Letter.L
    private val r = Letter.R
    private val k = Letter.K
    private val t = Letter.T

    val lessons: List<LetterLesson> = listOf(
        lesson(
            "clearing", "Первые огоньки", listOf(a, o, u),
            letter(a, a, o), sound(o, a, o), letter(u, o, a, u),
            sound(a, u, a, o), letter(o, u, o, a),
        ),
        lesson(
            "grass", "Шорох в траве", listOf(m, s),
            letter(m, a, m), sound(s, s, m), letter(s, m, o, s),
            sound(m, u, m, s), letter(a, a, s, m),
        ),
        lesson(
            "stream", "У тихого ручья", listOf(n, l),
            letter(n, n, m), sound(l, n, l), letter(l, n, a, l),
            sound(n, l, n, m), letter(m, l, m, n),
        ),
        lesson(
            "trees", "Высокие сосны", listOf(r, k),
            letter(r, k, r), sound(k, k, r), letter(k, r, k, l),
            sound(r, l, n, r), letter(s, s, r, k),
        ),
        lesson(
            "hill", "Свет на холме", listOf(t),
            letter(t, k, t), sound(t, t, s), letter(k, t, n, k),
            sound(l, n, l, t), letter(t, t, r, s),
        ),
        lesson(
            "festival", "Праздник фонарей", emptyList(),
            letter(u, o, u, a), sound(m, n, l, m), letter(r, r, t, l),
            sound(k, t, k, s), letter(n, n, s, m),
        ).let { it.copy(card = it.card.copy(letters = "Повторяем звуки")) },
    )
}
