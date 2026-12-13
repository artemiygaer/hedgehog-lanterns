package io.github.artemiygaer.hedgehog.letters

import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.artemiygaer.hedgehog.audio.SpeechPlayer
import io.github.artemiygaer.hedgehog.design.DrawIcon
import io.github.artemiygaer.hedgehog.design.ForestColors
import io.github.artemiygaer.hedgehog.design.ForestFind
import io.github.artemiygaer.hedgehog.design.ForestFindButton
import io.github.artemiygaer.hedgehog.design.HedgehogGuide
import io.github.artemiygaer.hedgehog.design.HedgehogReaction
import io.github.artemiygaer.hedgehog.design.LanternButton
import io.github.artemiygaer.hedgehog.design.LanternIcon
import io.github.artemiygaer.hedgehog.design.LetterTile
import io.github.artemiygaer.hedgehog.design.RoundControl
import io.github.artemiygaer.hedgehog.learning.AnswerOutcome
import kotlin.random.Random

@Composable
fun LetterGame(
    lesson: LetterLesson,
    startTask: Int,
    speech: SpeechPlayer,
    effects: Boolean,
    saving: Boolean,
    onRecord: (Int, AnswerOutcome) -> Unit,
    onBack: () -> Unit,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var taskIndex by rememberSaveable(lesson.card.id) { mutableIntStateOf(startTask) }
    var introIndex by rememberSaveable(lesson.card.id) {
        mutableIntStateOf(if (startTask == 0) 0 else lesson.introduction.size)
    }
    val introduction = lesson.introduction.getOrNull(introIndex)
    val task = lesson.tasks.getOrNull(taskIndex)
    if (task == null) {
        LaunchedEffect(lesson.card.id) { onFinished() }
        return
    }
    val findLetter = task.exercise == LetterExercise.FindLetter
    val prompt = if (findLetter) "Покажи букву" else "Узнай звук"
    val instruction = if (findLetter) "Нажми на нужную букву" else "Слушай варианты, затем выбери"
    var mistakes by rememberSaveable(taskIndex) { mutableIntStateOf(0) }
    var showedHint by rememberSaveable(taskIndex) { mutableStateOf(false) }
    var answered by rememberSaveable(taskIndex) { mutableStateOf(false) }
    var collected by rememberSaveable(taskIndex) { mutableStateOf(false) }
    var heardMask by rememberSaveable(taskIndex) { mutableIntStateOf(0) }
    val seed = rememberSaveable(taskIndex) { Random.nextInt() }
    val choices = remember(task, seed) { task.choices.shuffled(Random(seed)) }
    val attempt = Attempt(mistakes, showedHint)
    val speaking by speech.speaking.collectAsState()
    val activeClip by speech.playing.collectAsState()
    val screen = LocalConfiguration.current
    val compact = screen.screenHeightDp < 670 || screen.fontScale > 1.15f
    val sceneHeight = when {
        compact -> 94.dp
        screen.screenHeightDp > 900 -> 212.dp
        else -> 144.dp
    }
    val lessonNumber = LetterCourse.lessons.indexOf(lesson).coerceAtLeast(0)
    val reward = LetterRewards.forTask(lessonNumber, taskIndex)
    val previousFinds = LetterRewards.earnedForLesson(lessonNumber, taskIndex)

    fun repeat() {
        if (introduction != null) {
            speech.playSample(introduction.exerciseClip, before = LetterVoice.Intro.clip)
        } else if (findLetter) {
            speech.playSample(task.target.exerciseClip, before = LetterVoice.FindLetter.clip)
        } else {
            speech.play(LetterVoice.FindSound.clip)
        }
    }

    fun askHedgehog() {
        when {
            answered -> speech.playSample(task.target.soundClip)
            introduction != null -> repeat()
            findLetter -> speech.playSample(task.target.exerciseClip, after = LetterVoice.GuideLetter.clip)
            else -> speech.play(LetterVoice.GuideSound.clip)
        }
    }

    LaunchedEffect(introIndex, taskIndex) {
        if (!answered) repeat()
    }

    fun choose(letter: Letter) {
        if (answered) return
        if (letter == task.target) {
            onRecord(taskIndex, attempt.outcome())
            answered = true
            speech.celebrate(
                reward.sound.clip.takeIf { effects }, reward.invitation.clip,
                afterPlaying = task.target.soundClip,
            )
        } else {
            mistakes = attempt.wrongAnswer().mistakes
        }
    }

    Column(
        modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            RoundControl(LanternIcon.Back, "На карту", onBack)
            Text(
                lesson.card.title,
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
            )
            RoundControl(LanternIcon.Sound, "Повторить задание", { repeat() }, highlighted = true)
        }
        Spacer(Modifier.height(if (compact) 6.dp else 18.dp))
        if (introduction != null) {
            Text("Знакомимся", style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(12.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LetterTile(introduction.glyph, Modifier.weight(1f), marker = LanternIcon.Sound) {
                    speech.playSample(introduction.soundClip)
                }
                HedgehogGuide(
                    speaking, ::askHedgehog, Modifier.weight(1f).height(126.dp),
                    actionLabel = "Ёжик, покажи звук",
                )
            }
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                RoundControl(LanternIcon.Sound, "Звук", { speech.playSample(introduction.soundClip) }, highlighted = true)
                RoundControl(LanternIcon.Book, "Название буквы", { speech.playSample(introduction.nameClip) })
            }
            Spacer(Modifier.height(22.dp))
            LanternButton(
                if (introIndex + 1 == lesson.introduction.size) "Играть" else "Дальше",
                {
                    speech.stop()
                    introIndex++
                },
                trailing = LanternIcon.Play,
            )
            return@Column
        }

        Text("Задание ${taskIndex + 1} из ${lesson.tasks.size}", color = ForestColors.Mint)
        Row(
            Modifier.padding(vertical = 7.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            repeat(lesson.tasks.size) { index ->
                val color = when {
                    index < taskIndex || index == taskIndex && answered -> ForestColors.Amber
                    index == taskIndex -> ForestColors.Leaf
                    else -> ForestColors.Moss
                }
                Box(Modifier.size(8.dp).background(color, CircleShape))
            }
        }
        Text(prompt, style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(8.dp))
        if (!compact || !answered) Text(instruction, textAlign = TextAlign.Center, color = ForestColors.Mint)
        val reaction = when {
            collected -> when (reward.find) {
                ForestFind.Firefly -> HedgehogReaction.Wink
                ForestFind.Apple -> HedgehogReaction.Apple
                else -> HedgehogReaction.Wave
            }
            answered -> reward.reaction
            else -> null
        }
        Row(
            Modifier.fillMaxWidth().height(sceneHeight),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (!findLetter) {
                LetterTile(task.target.glyph, Modifier.weight(0.43f), limit = 104.dp)
            }
            HedgehogGuide(
                speaking = speaking,
                onTap = ::askHedgehog,
                modifier = Modifier.weight(1f).height(sceneHeight),
                reaction = reaction,
                gesture = HedgehogReaction.Guide,
                actionLabel = if (answered) "Ёжик, повтори звук" else "Ёжик, помоги с заданием",
                finds = previousFinds or if (answered) reward.find.mask else 0,
                event = taskIndex,
            )
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            choices.forEachIndexed { index, letter ->
                val color = when {
                    letter == task.target && (answered || showedHint) -> ForestColors.Amber
                    index == 0 -> ForestColors.Mint
                    index == 1 -> ForestColors.Peach
                    else -> ForestColors.Berry
                }
                if (findLetter) {
                    val correct = answered && letter == task.target
                    LetterTile(
                        letter.glyph,
                        Modifier.weight(1f),
                        limit = 102.dp,
                        highlighted = correct || showedHint && letter == task.target,
                        marker = if (correct) LanternIcon.Check else null,
                        onClick = if (!answered) ({ choose(letter) }) else null,
                    )
                } else {
                    val flag = 1 shl index
                    val heard = heardMask and flag != 0
                    SoundChoice(
                        index = index + 1,
                        heard = heard,
                        playing = activeClip?.first == letter.exerciseClip,
                        available = !answered,
                        correct = answered && letter == task.target,
                        tint = color,
                        onListen = {
                            speech.playSample(letter.exerciseClip) { heardMask = heardMask or flag }
                        },
                        onChoose = { choose(letter) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        when {
            answered -> {
                Text("Получилось!", color = ForestColors.Amber, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(9.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ForestFindButton(
                        find = reward.find,
                        collected = collected,
                        onCollect = {
                            if (!collected) {
                                collected = true
                                speech.celebrate(
                                    LetterEffect.Found.clip.takeIf { effects }, reward.thanks.clip,
                                    afterPlaying = task.target.soundClip,
                                )
                            }
                        },
                    )
                    LanternButton(
                        if (taskIndex + 1 == lesson.tasks.size) "Зажечь фонарик" else "Дальше",
                        onClick = {
                            if (!saving && answered) {
                                answered = false
                                speech.stop()
                                if (taskIndex + 1 == lesson.tasks.size) onFinished() else taskIndex++
                            }
                        },
                        modifier = Modifier.weight(1f),
                        enabled = !saving,
                        trailing = LanternIcon.Play,
                    )
                }
            }
            showedHint -> {
                DrawIcon(LanternIcon.Hint, ForestColors.Amber)
                Text("Попробуй выделенный вариант", textAlign = TextAlign.Center, color = ForestColors.Amber)
            }
            else -> {
                TextButton(
                    onClick = {
                        showedHint = true
                        speech.playSample(task.target.exerciseClip, before = LetterVoice.Hint.clip)
                    },
                    modifier = Modifier.heightIn(min = 52.dp),
                ) {
                    DrawIcon(LanternIcon.Hint, ForestColors.Amber, Modifier.padding(end = 7.dp))
                    Text("Подсказка")
                }
            }
        }
        Spacer(Modifier.height(if (compact) 4.dp else 16.dp))
    }
}

@Composable
private fun SoundChoice(
    index: Int,
    heard: Boolean,
    playing: Boolean,
    available: Boolean,
    correct: Boolean,
    tint: androidx.compose.ui.graphics.Color,
    onListen: () -> Unit,
    onChoose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Surface(
            onClick = onListen,
            modifier = Modifier.fillMaxWidth().heightIn(min = 72.dp)
                .semantics { contentDescription = "Послушать звук $index" },
            color = tint,
            border = if (playing) BorderStroke(4.dp, ForestColors.Amber) else null,
            shape = RoundedCornerShape(20.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                DrawIcon(LanternIcon.Sound, ForestColors.Ink)
                if (heard) DrawIcon(LanternIcon.Check, ForestColors.Ink,
                    Modifier.align(Alignment.TopEnd).padding(7.dp).size(16.dp))
            }
        }
        Surface(
            modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp)
                .clickable(
                    enabled = available && heard,
                    indication = null,
                    interactionSource = null,
                    role = Role.Button,
                    onClick = onChoose,
                )
                .semantics { contentDescription = "Выбрать звук $index" },
            color = if (correct || heard && available) ForestColors.Amber else ForestColors.Pine,
            shape = RoundedCornerShape(18.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                val color = if (correct || heard && available) ForestColors.Ink else ForestColors.Leaf.copy(alpha = 0.55f)
                DrawIcon(LanternIcon.Check, color)
            }
        }
    }
}
