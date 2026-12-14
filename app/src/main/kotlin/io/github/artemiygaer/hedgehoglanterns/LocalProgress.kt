package io.github.artemiygaer.hedgehoglanterns

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import io.github.artemiygaer.hedgehog.learning.AnswerOutcome
import io.github.artemiygaer.hedgehog.learning.LessonCard
import io.github.artemiygaer.hedgehog.learning.LessonProgress
import io.github.artemiygaer.hedgehog.letters.FireflyProgress
import io.github.artemiygaer.hedgehog.letters.Letter
import io.github.artemiygaer.hedgehog.letters.LetterRecall
import java.io.IOException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.retryWhen

internal val Context.gameData by preferencesDataStore(name = "game_progress")
private val effectsKey = booleanPreferencesKey("effects")
private val fullRouteKey = booleanPreferencesKey("river_full")
private val homeWalks = intPreferencesKey("home_walks")
private val homeFailures = intPreferencesKey("home_failures")
private val homePrevious = stringPreferencesKey("home_previous")
private val homePath = stringPreferencesKey("home_path")
private val homeStep = intPreferencesKey("home_step")
private val revisit = stringPreferencesKey("home_review")

internal data class CourseProgress(
    val lessons: Map<String, LessonProgress>,
    val effects: Boolean,
    val practice: Map<String, LessonProgress>,
    val fullRoute: Boolean,
    val home: FireflyProgress,
) {
    operator fun get(id: String): LessonProgress = lessons[id] ?: LessonProgress()
}

internal class LocalProgress(context: Context, private val lessons: List<LessonCard>) {
    private val store = context.gameData
    val readFailed = MutableStateFlow(false)
    val changes =
        store.data
            .retryWhen { failure, _ ->
                if (failure !is IOException) return@retryWhen false
                readFailed.value = true
                delay(1000)
                true
            }
            .map { preferences ->
                readFailed.value = false
                CourseProgress(
                    lessons.associate { it.id to preferences.lesson(it.id) },
                    preferences[effectsKey] ?: true,
                    lessons.associate { it.id to preferences.lesson("practice_" + it.id) },
                    preferences[fullRouteKey] ?: true,
                    preferences.fireflies(),
                )
            }

    suspend fun record(
        lesson: LessonCard,
        taskIndex: Int,
        outcome: AnswerOutcome,
        practiceId: String?,
        letter: Letter? = null,
    ) {
        require(taskIndex in 0 until lesson.taskCount)
        store.edit { preferences ->
            val id = if (practiceId == null) lesson.id else "practice_" + lesson.id
            val session = stringPreferencesKey("session_$id")
            val newPractice = practiceId != null && preferences[session] != practiceId
            val current = if (newPractice) LessonProgress() else preferences.lesson(id)
            if (taskIndex > current.completedTasks) throw IOException("Пропущен шаг занятия")
            val next = current.record(taskIndex, outcome)
            if (next != current) {
                if (practiceId != null) preferences[session] = practiceId
                preferences[key(id, "independent")] = next.independent
                preferences[key(id, "retried")] = next.retried
                preferences[key(id, "guided")] = next.guided
                if (letter != null && outcome != AnswerOutcome.Independent) {
                    val due = preferences[revisit].orEmpty()
                    if (letter.glyph !in due) preferences[revisit] = due + letter.glyph
                }
            }
        }
    }

    private fun Preferences.fireflies() =
        FireflyProgress(
            walks = this[homeWalks] ?: 0,
            failures = this[homeFailures] ?: 0,
            lastPath = this[homePrevious].orEmpty(),
            path = this[homePath].orEmpty(),
            step = this[homeStep] ?: 0,
            recall =
                buildMap {
                    for (letter in Letter.entries) {
                        val last = this@fireflies[key(letter.id, "walk")] ?: continue
                        put(
                            letter,
                            LetterRecall(last, this@fireflies[key(letter.id, "clean")] ?: 0),
                        )
                    }
                },
            revisit =
                Letter.entries.filterTo(mutableSetOf()) { it.glyph in this[revisit].orEmpty() },
        )

    suspend fun recordWalk(round: Int, path: String, step: Int, result: AnswerOutcome) {
        store.edit { prefs ->
            val current = prefs.fireflies()
            val next = current.record(round, path, step, result)
            if (next == current) return@edit
            for ((letter, mark) in next.recall) {
                if (current.recall[letter] == mark) continue
                prefs[key(letter.id, "walk")] = mark.lastWalk
                prefs[key(letter.id, "clean")] = mark.cleanWalks
            }
            prefs[homeWalks] = next.walks
            prefs[homeFailures] = next.failures
            prefs[homePrevious] = next.lastPath
            prefs[homePath] = next.path
            prefs[homeStep] = next.step
            prefs[revisit] = next.revisit.joinToString("") { it.glyph }
        }
    }

    suspend fun setEffects(enabled: Boolean) {
        store.edit { it[effectsKey] = enabled }
    }

    suspend fun setFullRoute(full: Boolean) {
        store.edit { it[fullRouteKey] = full }
    }

    private fun Preferences.lesson(id: String): LessonProgress =
        LessonProgress(
            independent = this[key(id, "independent")] ?: 0,
            retried = this[key(id, "retried")] ?: 0,
            guided = this[key(id, "guided")] ?: 0,
        )

    private fun key(id: String, kind: String) = intPreferencesKey("v1_${id}_$kind")
}
