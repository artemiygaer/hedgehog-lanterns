package io.github.artemiygaer.hedgehoglanterns

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import io.github.artemiygaer.hedgehog.learning.AnswerOutcome
import io.github.artemiygaer.hedgehog.learning.LessonCard
import io.github.artemiygaer.hedgehog.learning.LessonProgress
import java.io.IOException
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

private val Context.gameData by preferencesDataStore(name = "game_progress")
private val effectsKey = booleanPreferencesKey("effects")

internal data class CourseProgress(
    val lessons: Map<String, LessonProgress>,
    val effects: Boolean,
) {
    operator fun get(id: String): LessonProgress = lessons[id] ?: LessonProgress()
}

internal class LocalProgress(context: Context, private val lessons: List<LessonCard>) {
    private val store = context.gameData
    val changes = store.data
        .catch { failure ->
            if (failure is IOException) emit(emptyPreferences()) else throw failure
        }
        .map { preferences ->
            CourseProgress(lessons.associate { it.id to preferences.lesson(it.id) }, preferences[effectsKey] ?: true)
        }

    suspend fun record(lesson: LessonCard, taskIndex: Int, outcome: AnswerOutcome) {
        if (taskIndex !in 0 until lesson.taskCount) return
        store.edit { preferences ->
            val current = preferences.lesson(lesson.id)
            val next = current.record(taskIndex, outcome)
            if (next != current) {
                preferences[key(lesson.id, "independent")] = next.independent
                preferences[key(lesson.id, "retried")] = next.retried
                preferences[key(lesson.id, "guided")] = next.guided
            }
        }
    }

    suspend fun setEffects(enabled: Boolean) {
        store.edit { it[effectsKey] = enabled }
    }

    private fun Preferences.lesson(id: String): LessonProgress = LessonProgress(
        independent = this[key(id, "independent")] ?: 0,
        retried = this[key(id, "retried")] ?: 0,
        guided = this[key(id, "guided")] ?: 0,
    )

    private fun key(id: String, kind: String) = intPreferencesKey("v1_${id}_$kind")
}
