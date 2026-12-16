package io.github.artemiygaer.hedgehog.letters

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf

/** Один порядок примеров для всех режимов. Прямое нажатие на слово всегда читает именно его. */
class WordCycle(
    val entries: List<Pair<String, String>>,
    first: Int = 0,
    private val save: (Int) -> Unit = {},
) {
    private var cursor = first.mod(entries.size)
    private var shown by mutableIntStateOf(0)
    val current
        get() = entries[shown]

    fun next(): String {
        shown = cursor
        cursor = (cursor + 1) % entries.size
        save(cursor)
        return current.second
    }

    fun contains(clip: String?) = entries.any { it.second == clip }
}

class WordBank(context: Context) {
    val cards = context.assets.open("letters/alphabet.txt").bufferedReader().use(::readAlphabet)
    private val prefs = context.getSharedPreferences("spoken_examples", Context.MODE_PRIVATE)
    private val cycles =
        cards.associate { card ->
            card.glyph to
                WordCycle(card.words, prefs.getInt(card.id, 0)) { next ->
                    prefs.edit().putInt(card.id, next).apply()
                }
        }

    operator fun get(glyph: String) = cycles.getValue(glyph)

    operator fun get(letter: Letter) = get(letter.glyph)
}

val LocalWords = staticCompositionLocalOf<WordBank> { error("Не загружены слова азбуки") }
