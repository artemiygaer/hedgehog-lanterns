package io.github.artemiygaer.hedgehog.letters

import io.github.artemiygaer.hedgehog.learning.AnswerOutcome

data class Attempt(val mistakes: Int = 0, val showedHint: Boolean = false) {
    fun wrongAnswer(): Attempt = copy(mistakes = mistakes + 1, showedHint = showedHint || mistakes >= 1)
    fun hint(): Attempt = copy(showedHint = true)

    fun outcome(): AnswerOutcome = when {
        showedHint -> AnswerOutcome.Guided
        mistakes > 0 -> AnswerOutcome.Retry
        else -> AnswerOutcome.Independent
    }
}
