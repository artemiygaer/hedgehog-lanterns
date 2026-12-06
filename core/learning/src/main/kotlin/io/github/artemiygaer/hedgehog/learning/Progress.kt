package io.github.artemiygaer.hedgehog.learning

enum class AnswerOutcome {
    Independent,
    Retry,
    Guided,
}

data class LessonProgress(
    val independent: Int = 0,
    val retried: Int = 0,
    val guided: Int = 0,
) {
    val completedTasks: Int get() = independent + retried + guided

    fun record(taskIndex: Int, outcome: AnswerOutcome): LessonProgress {
        if (taskIndex != completedTasks) return this
        return when (outcome) {
            AnswerOutcome.Independent -> copy(independent = independent + 1)
            AnswerOutcome.Retry -> copy(retried = retried + 1)
            AnswerOutcome.Guided -> copy(guided = guided + 1)
        }
    }

    fun isComplete(taskCount: Int): Boolean = completedTasks >= taskCount
}

data class LessonCard(
    val id: String,
    val title: String,
    val letters: String,
    val taskCount: Int,
)
