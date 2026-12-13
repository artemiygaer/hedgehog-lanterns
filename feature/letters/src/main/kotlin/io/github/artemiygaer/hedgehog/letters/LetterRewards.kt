package io.github.artemiygaer.hedgehog.letters

import io.github.artemiygaer.hedgehog.design.ForestFind
import io.github.artemiygaer.hedgehog.design.HedgehogReaction

internal data class RewardCue(
    val find: ForestFind,
    val invitation: LetterVoice,
    val thanks: LetterVoice,
    val sound: LetterEffect,
    val pickup: LetterEffect,
    val reaction: HedgehogReaction,
)

object LetterRewards {
    private val discoveries =
        listOf(
            RewardCue(
                ForestFind.Firefly,
                LetterVoice.InviteFirefly,
                LetterVoice.FoundFirefly,
                LetterEffect.Spark,
                LetterEffect.Glide,
                HedgehogReaction.Wink,
            ),
            RewardCue(
                ForestFind.Leaf,
                LetterVoice.InviteLeaf,
                LetterVoice.FoundLeaf,
                LetterEffect.Leaf,
                LetterEffect.Rustle,
                HedgehogReaction.Leaf,
            ),
            RewardCue(
                ForestFind.Lantern,
                LetterVoice.InviteLantern,
                LetterVoice.FoundLantern,
                LetterEffect.Lantern,
                LetterEffect.Light,
                HedgehogReaction.Wave,
            ),
            RewardCue(
                ForestFind.Mushroom,
                LetterVoice.InviteMushroom,
                LetterVoice.FoundMushroom,
                LetterEffect.Mushroom,
                LetterEffect.Bounce,
                HedgehogReaction.Mushroom,
            ),
            RewardCue(
                ForestFind.Apple,
                LetterVoice.InviteApple,
                LetterVoice.FoundApple,
                LetterEffect.Apple,
                LetterEffect.Roll,
                HedgehogReaction.Apple,
            ),
        )

    internal fun forTask(lessonIndex: Int, taskIndex: Int) =
        discoveries[(lessonIndex * 2 + taskIndex) % discoveries.size]

    fun earnedForLesson(lessonIndex: Int, completedTasks: Int): Int =
        (0 until completedTasks).fold(0) { finds, task ->
            finds or forTask(lessonIndex, task).find.mask
        }
}
