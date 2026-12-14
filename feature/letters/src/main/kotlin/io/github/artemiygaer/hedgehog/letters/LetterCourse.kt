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
    T("Т", "t"),
    I("И", "i"),
    P("П", "p"),
    B("Б", "b"),
    Y("Ы", "y"),
    V("В", "v"),
    D("Д", "d"),
    G("Г", "g"),
    Z("З", "z"),
    F("Ф", "f"),
    H("Х", "h"),
    E("Э", "e"),
    J("Й", "j"),
    Ye("Е", "ye"),
    Zh("Ж", "zh"),
    Yo("Ё", "yo"),
    Sh("Ш", "sh"),
    Yu("Ю", "yu"),
    Ch("Ч", "ch"),
    Ya("Я", "ya"),
    Sch("Щ", "sch"),
    Ts("Ц", "ts"),
    Soft("Ь", "soft"),
    Hard("Ъ", "hard");

    val sign: Boolean get() = this == Soft || this == Hard
    val soundClip: String get() = if (sign) "letters/sign_$id.wav" else "letters/sound_$id.wav"
    val wordClip: String get() = "letters/word_$id.wav"
    val nameClip: String get() = "letters/name_$id.wav"
    val exerciseClip: String get() = when (this) {
        A, O, U, I, Y, E, Ye, Yo, Yu, Ya -> soundClip
        Soft, Hard -> nameClip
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
        require(exercise != LetterExercise.FindSound || choices.none { it.sign })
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

    // У каждой новой буквы есть поиск по образцу и обратное задание на слух.
    private fun pair(id: String, title: String, first: Letter, second: Letter, review: Letter) =
        lesson(
            id, title, listOf(first, second),
            letter(first, first, review), sound(second, first, second),
            letter(second, first, second, review), sound(first, first, review, second),
            letter(review, second, first, review),
        )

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
        pair("needles", "Хвоя на тропинке", Letter.I, Letter.P, Letter.N),
        pair("nuts", "Беличьи запасы", Letter.B, Letter.Y, Letter.P),
        pair("oak", "Домик в дубе", Letter.V, Letter.D, Letter.B),
        pair("nest", "Гнездо на ветке", Letter.G, Letter.Z, Letter.S),
        pair("moss", "Мягкий мох", Letter.F, Letter.H, Letter.V),
        pair("echo", "Лесное эхо", Letter.E, Letter.J, Letter.I),
        pair("beetle", "Жук на ели", Letter.Ye, Letter.Zh, Letter.E),
        pair("cones", "Шишки под ёлкой", Letter.Yo, Letter.Sh, Letter.Ye),
        pair("bee", "Пчёлка на лугу", Letter.Yu, Letter.Ch, Letter.U),
        pair("berries", "Ягодная поляна", Letter.Ya, Letter.Sch, Letter.Sh),
        lesson(
            "heron", "В гости к цапле", listOf(Letter.Ts),
            letter(Letter.Ts, Letter.S, Letter.Ts), sound(Letter.U, Letter.U, Letter.Yu),
            letter(Letter.Ch, Letter.Ch, Letter.Ts, Letter.Sch), sound(Letter.Ts, Letter.Ch, Letter.Ts),
            letter(Letter.Ts, Letter.S, Letter.Ts, Letter.Ch),
        ),
        lesson(
            "signs", "Два тихих знака", listOf(Letter.Soft, Letter.Hard),
            letter(Letter.Soft, Letter.Soft, Letter.B), letter(Letter.Hard, Letter.Hard, Letter.Soft),
            letter(Letter.Y, Letter.Y, Letter.Soft, Letter.Hard),
            letter(Letter.Soft, Letter.Y, Letter.Hard, Letter.Soft),
            letter(Letter.Hard, Letter.Soft, Letter.Hard, Letter.B),
        ),
    )
}
