package io.github.artemiygaer.hedgehog.letters

import io.github.artemiygaer.hedgehog.learning.AnswerOutcome
import kotlin.random.Random

/** Считаем разные прогулки, даже если одна буква попалась в них несколько раз. */
data class LetterRecall(val lastWalk: Int, val cleanWalks: Int)

data class FireflyProgress(
    val walks: Int = 0,
    val path: String = "",
    val step: Int = 0,
    val recall: Map<Letter, LetterRecall> = emptyMap(),
    val revisit: Set<Letter> = emptySet(),
) {
    val toRepeat: List<Letter>
        get() = Letter.entries.filter { it in revisit || recall[it]?.cleanWalks == 0 }

    // Не меняем набор посреди прогулки, даже после выхода из приложения.
    fun plan(focus: Letter? = null, random: Random = Random.Default): String {
        if (path.isNotEmpty()) return path
        val order = LetterCourse.lessons.flatMap { it.introduction }
        val byAge =
            order.filter { it in recall || it in revisit }.sortedBy { recall[it]?.lastWalk ?: 0 }
        val weak = byAge.filter { it in revisit || recall[it]?.cleanWalks == 0 }
        val recent = byAge.filter { recall[it]?.cleanWalks == 1 }
        val fresh = order.filter { it !in byAge }
        val pool = linkedSetOf<Letter>()
        if (focus != null) pool.add(focus)
        if (byAge.isEmpty()) {
            pool.addAll(fresh.filterNot { it == focus }.take(2 - pool.size))
        } else {
            // После трудного раунда повторяем знакомое, не застревая на одном наборе.
            if (weak.size < 2 || walks % 2 == 0) fresh.firstOrNull()?.let { pool.add(it) }
            pool.addAll(weak + recent + byAge)
        }
        val selected = pool.take(3)
        val a = selected[0]
        val b = selected[1]
        val c = selected.getOrNull(2)
        val targets =
            when {
                c == null -> listOf(a, b, a, b, a)
                random.nextBoolean() -> listOf(a, b, c, a, b)
                else -> listOf(a, b, a, c, b)
            }
        return targets.joinToString("") { it.glyph }
    }

    fun record(round: Int, route: String, index: Int, outcome: AnswerOutcome): FireflyProgress {
        if (round != walks || step != index || (path.isNotEmpty() && path != route)) return this
        require(route.length == STEPS && index in route.indices)
        val letter = target(route, index)
        val old = recall[letter]
        val count =
            when {
                outcome != AnswerOutcome.Independent -> 0
                old?.lastWalk == walks + 1 -> old.cleanWalks
                else -> minOf(2, (old?.cleanWalks ?: 0) + 1)
            }
        val complete = index == route.lastIndex
        return FireflyProgress(
            walks = if (complete) walks + 1 else walks,
            path = if (complete) "" else route,
            step = if (complete) 0 else index + 1,
            recall = recall + (letter to LetterRecall(walks + 1, count)),
            revisit = revisit - letter,
        )
    }

    companion object {
        const val STEPS = 5

        fun target(route: String, index: Int) =
            Letter.entries.single { it.glyph[0] == route[index] }

        fun group(route: String) = route.indices.map { target(route, it) }.distinct()
    }
}
