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
import java.io.IOException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.retryWhen

internal val Context.gameData by preferencesDataStore(name = "game_progress")
private val effectsKey = booleanPreferencesKey("effects")
private val fullRouteKey = booleanPreferencesKey("river_full")

internal data class CourseProgress(
    val lessons: Map<String, LessonProgress>,
    val effects: Boolean,
    val practice: Map<String, LessonProgress>,
    val fullRoute: Boolean,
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
                )
            }

    suspend fun record(
        lesson: LessonCard,
        taskIndex: Int,
        outcome: AnswerOutcome,
        practiceId: String?,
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
            }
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
