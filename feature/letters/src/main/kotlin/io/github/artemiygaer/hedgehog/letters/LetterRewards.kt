package io.github.artemiygaer.hedgehog.letters

import io.github.artemiygaer.hedgehog.design.ForestFind
import io.github.artemiygaer.hedgehog.design.HedgehogReaction

internal data class RewardCue(
    val find: ForestFind,
    val invitation: LetterVoice,
    val thanks: LetterVoice,
    val sound: LetterEffect,
    val reaction: HedgehogReaction,
)

object LetterRewards {
    private val discoveries = listOf(
        RewardCue(ForestFind.Firefly, LetterVoice.InviteFirefly, LetterVoice.FoundFirefly, LetterEffect.Spark, HedgehogReaction.Fireflies),
        RewardCue(ForestFind.Leaf, LetterVoice.InviteLeaf, LetterVoice.FoundLeaf, LetterEffect.Leaf, HedgehogReaction.Leaf),
        RewardCue(ForestFind.Lantern, LetterVoice.InviteLantern, LetterVoice.FoundLantern, LetterEffect.Lantern, HedgehogReaction.Lantern),
        RewardCue(ForestFind.Mushroom, LetterVoice.InviteMushroom, LetterVoice.FoundMushroom, LetterEffect.Mushroom, HedgehogReaction.Mushroom),
        RewardCue(ForestFind.Apple, LetterVoice.InviteApple, LetterVoice.FoundApple, LetterEffect.Apple, HedgehogReaction.Run),
    )

    internal fun forTask(lessonIndex: Int, taskIndex: Int) = discoveries[(lessonIndex * 2 + taskIndex) % discoveries.size]

    fun earnedForLesson(lessonIndex: Int, completedTasks: Int): Int =
        (0 until completedTasks).fold(0) { finds, task -> finds or forTask(lessonIndex, task).find.mask }
}
