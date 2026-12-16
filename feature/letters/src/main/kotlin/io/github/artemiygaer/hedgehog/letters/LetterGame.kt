package io.github.artemiygaer.hedgehog.letters

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import io.github.artemiygaer.hedgehog.design.FindReward
import io.github.artemiygaer.hedgehog.design.ForestColors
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
    practice: Boolean,
    speech: SpeechPlayer,
    effects: Boolean,
    saving: Boolean,
    onRecord: (Int, AnswerOutcome) -> Unit,
    onBack: () -> Unit,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var taskIndex by rememberSaveable(lesson.card.id) { mutableIntStateOf(startTask) }
    var introIndex by
        rememberSaveable(lesson.card.id) {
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
    val words = LocalWords.current
    val activeClip by speech.playing.collectAsState()
    val screen = LocalConfiguration.current
    val compact = screen.screenHeightDp < 670 || screen.fontScale > 1.15f
    val sceneHeight =
        when {
            compact -> 94.dp
            screen.screenHeightDp > 900 -> 212.dp
            else -> 144.dp
        }
    val lessonNumber = LetterCourse.lessons.indexOf(lesson).coerceAtLeast(0)
    val reward = LetterRewards.forTask(lessonNumber, taskIndex)
    val voiceSet = lessonNumber + if (practice) 1 else 0
    val previousFinds = LetterRewards.earnedForLesson(lessonNumber, taskIndex)

    fun listen(letter: Letter, introduce: Boolean = false, onHeard: (() -> Unit)? = null) {
        speech.playSample(
            letter.soundClip,
            before = LetterVoice.Intro.clip.takeIf { introduce && introIndex == 0 },
            example = words[letter].next(),
            after = LetterVoice.Arrow.clip.takeIf { introduce && introIndex == 0 },
            onHeard = onHeard,
        )
    }

    fun repeat() {
        if (introduction != null) {
            listen(introduction, introduce = true)
        } else if (findLetter) {
            speech.playSample(
                task.target.exerciseClip,
                before = LetterVoice.FindLetter.clip,
                example = words[task.target].next(),
            )
        } else {
            speech.play(LetterVoice.FindSound.clip)
        }
    }

    fun askHedgehog() {
        when {
            answered -> listen(task.target)
            introduction != null -> repeat()
            findLetter ->
                speech.playSample(
                    task.target.soundClip,
                    example = words[task.target].next(),
                    after = LetterVoice.GuideLetter.clip,
                )
            else -> speech.play(LetterVoice.GuideSound.clip)
        }
    }

    LaunchedEffect(introIndex, taskIndex) { if (!answered) repeat() }

    fun choose(letter: Letter) {
        if (answered) return
        if (letter == task.target) {
            onRecord(taskIndex, attempt.outcome())
            answered = true
            speech.celebrate(
                reward.sound.clip.takeIf { effects },
                reward.invitation.forLesson(voiceSet),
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
                    listen(introduction)
                }
                HedgehogGuide(
                    speaking,
                    ::askHedgehog,
                    Modifier.weight(1f).height(126.dp),
                    actionLabel = "Ёжик, покажи звук",
                )
            }
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                RoundControl(
                    LanternIcon.Sound,
                    "Звук",
                    { listen(introduction) },
                    highlighted = true,
                )
                RoundControl(
                    LanternIcon.Book,
                    "Название буквы",
                    { speech.playSample(introduction.nameClip) },
                )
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
        Row(Modifier.padding(vertical = 7.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            repeat(lesson.tasks.size) { index ->
                val color =
                    when {
                        index < taskIndex || index == taskIndex && answered -> ForestColors.Amber
                        index == taskIndex -> ForestColors.Leaf
                        else -> ForestColors.Moss
                    }
                Box(Modifier.size(8.dp).background(color, CircleShape))
            }
        }
        if (answered) {
            val last = taskIndex == lesson.tasks.lastIndex
            var advanceRequested by rememberSaveable(taskIndex) { mutableStateOf(false) }
            LaunchedEffect(advanceRequested, saving) {
                if (advanceRequested && !saving) {
                    speech.stop()
                    if (last) onFinished() else taskIndex++
                }
            }
            FindReward(
                find = reward.find,
                glyph = task.target.glyph,
                reaction = reward.reaction,
                previousFinds = previousFinds,
                speaking = speaking,
                collected = collected,
                height =
                    when {
                        compact -> 194.dp
                        screen.screenHeightDp > 900 -> 334.dp
                        else -> 252.dp
                    },
                onListen = ::askHedgehog,
                onCollect = {
                    if (!collected && answered) {
                        collected = true
                        speech.celebrate(
                            reward.pickup.clip.takeIf { effects },
                            reward.thanks.forLesson(voiceSet),
                            afterPlaying = task.target.soundClip,
                        )
                    }
                },
                nextLabel = if (last) "Зажечь фонарик" else "Дальше",
                nextEnabled = !advanceRequested,
                onNext = { advanceRequested = true },
            )
            return@Column
        }
        Text(prompt, style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(8.dp))
        Text(instruction, textAlign = TextAlign.Center, color = ForestColors.Mint)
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
                gesture = HedgehogReaction.Guide,
                actionLabel = "Ёжик, помоги с заданием",
                finds = previousFinds,
                event = taskIndex,
            )
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            choices.forEachIndexed { index, letter ->
                val color =
                    when {
                        letter == task.target && showedHint -> ForestColors.Amber
                        index == 0 -> ForestColors.Mint
                        index == 1 -> ForestColors.Peach
                        else -> ForestColors.Berry
                    }
                if (findLetter) {
                    LetterTile(
                        letter.glyph,
                        Modifier.weight(1f),
                        limit = 102.dp,
                        highlighted = showedHint && letter == task.target,
                        onClick = { choose(letter) },
                    )
                } else {
                    val flag = 1 shl index
                    val heard = heardMask and flag != 0
                    SoundChoice(
                        index = index + 1,
                        heard = heard,
                        playing =
                            activeClip?.first == letter.soundClip ||
                                words[letter].contains(activeClip?.first),
                        tint = color,
                        onListen = { listen(letter) { heardMask = heardMask or flag } },
                        onChoose = { choose(letter) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        when {
            showedHint -> {
                DrawIcon(LanternIcon.Hint, ForestColors.Amber)
                Text(
                    "Попробуй выделенный вариант",
                    textAlign = TextAlign.Center,
                    color = ForestColors.Amber,
                )
            }
            else -> {
                TextButton(
                    onClick = {
                        showedHint = true
                        speech.playSample(
                            task.target.soundClip,
                            before = LetterVoice.Hint.clip,
                            example = words[task.target].next(),
                        )
                    },
                    modifier = Modifier.heightIn(min = 52.dp),
                ) {
                    DrawIcon(LanternIcon.Hint, ForestColors.Amber, Modifier.padding(end = 7.dp))
                    Text("Подсказка", color = ForestColors.Amber)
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
    tint: androidx.compose.ui.graphics.Color,
    onListen: () -> Unit,
    onChoose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Surface(
            onClick = onListen,
            modifier =
                Modifier.fillMaxWidth().heightIn(min = 72.dp).semantics {
                    contentDescription = "Послушать звук $index"
                },
            color = tint,
            border = if (playing) BorderStroke(4.dp, ForestColors.Amber) else null,
            shape = RoundedCornerShape(20.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                DrawIcon(LanternIcon.Sound, ForestColors.Ink)
                if (heard)
                    DrawIcon(
                        LanternIcon.Check,
                        ForestColors.Ink,
                        Modifier.align(Alignment.TopEnd).padding(7.dp).size(16.dp),
                    )
            }
        }
        Surface(
            modifier =
                Modifier.fillMaxWidth()
                    .heightIn(min = 64.dp)
                    .clickable(
                        enabled = heard,
                        indication = null,
                        interactionSource = null,
                        role = Role.Button,
                        onClick = onChoose,
                    )
                    .semantics { contentDescription = "Выбрать звук $index" },
            color = if (heard) ForestColors.Amber else ForestColors.Pine,
            shape = RoundedCornerShape(18.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                val color = if (heard) ForestColors.Ink else ForestColors.Leaf.copy(alpha = 0.55f)
                DrawIcon(LanternIcon.Check, color)
            }
        }
    }
}
