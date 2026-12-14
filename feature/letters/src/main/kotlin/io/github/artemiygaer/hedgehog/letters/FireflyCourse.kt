package io.github.artemiygaer.hedgehog.letters

import io.github.artemiygaer.hedgehog.learning.AnswerOutcome
import kotlin.random.Random

/** Различаем успешные прогулки, даже если в каждой буква встретилась несколько раз. */
data class LetterRecall(val lastWalk: Int, val cleanWalks: Int)

data class FireflyProgress(
    val walks: Int = 0,
    val path: String = "",
    val step: Int = 0,
    val recall: Map<Letter, LetterRecall> = emptyMap(),
    val revisit: Set<Letter> = emptySet(),
    val failures: Int = 0,
    val lastPath: String = "",
) {
    val round: Int
        get() = walks + failures

    val toRepeat: List<Letter>
        get() = Letter.entries.filter { it in revisit || recall[it]?.cleanWalks == 0 }

    fun plan(
        focus: Letter? = null,
        random: Random = Random.Default,
        previous: String = lastPath,
    ): String {
        if (path.isNotEmpty()) return path
        val order = LetterCourse.lessons.flatMap { it.introduction }
        val byAge =
            order
                .filter { it in recall || it in revisit }
                .shuffled(random)
                .sortedBy { recall[it]?.lastWalk ?: 0 }
        val due = toRepeat.toSet()
        val weak = byAge.filter { it in due }
        val recent = byAge.filter { recall[it]?.cleanWalks == 1 }
        // Знакомимся с буквами небольшими группами. Последнюю в группе не пропускаем.
        val fresh = order.filterNot { it in byAge }.chunked(6).flatMap { it.shuffled(random) }
        val count = if (walks == 0) 2 else 3
        val pool = linkedSetOf<Letter>()
        if (focus != null) pool.add(focus)
        if (weak.isNotEmpty()) pool.add(weak.first())
        if (weak.size < 2 || round % 2 == 0) fresh.firstOrNull()?.let { pool.add(it) }
        pool.addAll(weak + recent + byAge + fresh)
        val chosen = pool.take(count).toMutableList()
        if (chosen.all { it.glyph in previous }) {
            chosen[chosen.lastIndex] = pool.first { it.glyph !in previous }
        }
        // В азбуке выбранная буква идёт первой. В обычной игре порядок меняется.
        if (focus == null) chosen.shuffle(random)
        val (a, b) = chosen
        val c = chosen.getOrNull(2)
        val targets =
            when {
                c == null -> listOf(a, b, a, b, a)
                else ->
                    listOf(
                            listOf(a, b, c, a, b),
                            listOf(a, b, a, c, b),
                            listOf(a, b, c, b, a),
                            listOf(a, b, c, a, c),
                            listOf(a, b, a, c, a),
                        )
                        .random(random)
            }
        return targets.joinToString("") { it.glyph }
    }

    /** Ответ записывается один раз. В зачёт идут только пять верных ответов подряд. */
    fun record(round: Int, route: String, index: Int, outcome: AnswerOutcome): FireflyProgress {
        if (round != this.round || step != index || (path.isNotEmpty() && path != route))
            return this
        require(route.length == STEPS && index in route.indices)
        if (outcome != AnswerOutcome.Independent) {
            val missed = target(route, index)
            return copy(
                path = "",
                step = 0,
                failures = failures + 1,
                lastPath = route,
                recall = recall + (missed to LetterRecall(round + 1, 0)),
                revisit = revisit + missed,
            )
        }
        if (index < route.lastIndex) return copy(path = route, step = index + 1)
        val letters = group(route)
        val updates =
            letters.associateWith {
                val old = recall[it]
                // В версии 0.5.1 часть ответов могла быть зачтена ещё до конца прогулки.
                if (old?.lastWalk == round + 1) old
                else LetterRecall(round + 1, minOf(2, (old?.cleanWalks ?: 0) + 1))
            }
        return copy(
            walks = walks + 1,
            step = 0,
            path = "",
            lastPath = route,
            recall = recall + updates,
            revisit = revisit - letters.toSet(),
        )
    }

    companion object {
        const val STEPS = 5

        fun target(route: String, index: Int) =
            Letter.entries.single { it.glyph[0] == route[index] }

        fun group(route: String) = route.indices.map { target(route, it) }.distinct()
    }
}
