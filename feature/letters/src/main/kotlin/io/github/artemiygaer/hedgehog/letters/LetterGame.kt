package io.github.artemiygaer.hedgehog.letters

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.artemiygaer.hedgehog.audio.SpeechPlayer
import io.github.artemiygaer.hedgehog.design.DrawIcon
import io.github.artemiygaer.hedgehog.design.ForestColors
import io.github.artemiygaer.hedgehog.design.HedgehogReaction
import io.github.artemiygaer.hedgehog.design.HedgehogStage
import io.github.artemiygaer.hedgehog.design.LanternButton
import io.github.artemiygaer.hedgehog.design.LanternIcon
import io.github.artemiygaer.hedgehog.design.RoundControl
import io.github.artemiygaer.hedgehog.learning.AnswerOutcome
import kotlinx.coroutines.launch

private const val VOICE = "letters/voice_"

@Composable
fun LetterGame(
    lesson: LetterLesson,
    startTask: Int,
    speech: SpeechPlayer,
    effects: Boolean,
    onRecord: suspend (Int, AnswerOutcome) -> Unit,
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
    var heardMask by rememberSaveable(taskIndex) { mutableIntStateOf(0) }
    var committing by remember(taskIndex) { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val attempt = Attempt(mistakes, showedHint)

    fun repeat() {
        if (introduction != null) {
            speech.play("${VOICE}intro.wav", introduction.soundClip)
        } else if (findLetter) {
            speech.play("${VOICE}find_letter.wav", task.target.soundClip)
        } else {
            speech.play("${VOICE}find_sound.wav")
        }
    }

    LaunchedEffect(introIndex, taskIndex) {
        if (!answered) repeat()
    }

    fun choose(letter: Letter) {
        if (answered) return
        if (letter == task.target) {
            answered = true
            if (effects) {
                speech.play(task.target.soundClip, "${VOICE}good.wav", "letters/reward.wav")
            } else {
                speech.play(task.target.soundClip, "${VOICE}good.wav")
            }
        } else {
            val next = attempt.wrongAnswer()
            mistakes = next.mistakes
            showedHint = next.showedHint
        }
    }

    Column(
        modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 12.dp),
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
        Spacer(Modifier.height(18.dp))
        if (introduction != null) {
            Text("Знакомимся", style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(12.dp))
            LetterPlate(introduction.glyph, onListen = { speech.play(introduction.soundClip) })
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                RoundControl(LanternIcon.Sound, "Звук", { speech.play(introduction.soundClip) }, highlighted = true)
                RoundControl(LanternIcon.Book, "Название буквы", { speech.play(introduction.nameClip) })
            }
            Spacer(Modifier.height(22.dp))
            LanternButton(
                if (introIndex + 1 == lesson.introduction.size) "Играть" else "Дальше",
                { introIndex++ },
                trailing = LanternIcon.Play,
            )
            return@Column
        }

        Text("Задание ${taskIndex + 1} из ${lesson.tasks.size}", color = ForestColors.Mint)
        Spacer(Modifier.height(7.dp))
        Text(prompt, style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(8.dp))
        Text(instruction, textAlign = TextAlign.Center, color = ForestColors.Mint)
        val lessonNumber = LetterCourse.lessons.indexOf(lesson).coerceAtLeast(0)
        val reaction = if (answered) HedgehogReaction.forAnswer(lessonNumber, taskIndex) else null
        if (findLetter) {
            HedgehogStage(reaction, Modifier.height(138.dp).fillMaxWidth(0.64f))
        } else {
            Spacer(Modifier.height(16.dp))
            Box(Modifier.fillMaxWidth().height(126.dp)) {
                val alignment = if (reaction == null) Alignment.Center else Alignment.CenterStart
                LetterPlate(task.target.glyph, Modifier.align(alignment))
                if (reaction != null) {
                    HedgehogStage(
                        reaction,
                        Modifier.align(Alignment.CenterEnd).fillMaxWidth(0.49f).height(126.dp),
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            task.choices.forEachIndexed { index, letter ->
                val color = when {
                    letter == task.target && (answered || showedHint) -> ForestColors.Amber
                    index == 0 -> ForestColors.Mint
                    index == 1 -> ForestColors.Peach
                    else -> ForestColors.Berry
                }
                if (findLetter) {
                    Surface(
                        modifier = Modifier.weight(1f).heightIn(min = 88.dp)
                            .clickable(enabled = !answered, role = Role.Button) { choose(letter) },
                        color = color,
                        shape = RoundedCornerShape(22.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(letter.glyph, fontSize = 48.sp, fontWeight = FontWeight.Black, color = ForestColors.Ink)
                        }
                    }
                } else {
                    val flag = 1 shl index
                    val heard = heardMask and flag != 0
                    SoundChoice(
                        index = index + 1,
                        heard = heard,
                        available = !answered,
                        tint = color,
                        onListen = {
                            heardMask = heardMask or flag
                            speech.play(letter.soundClip)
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
                LanternButton(
                    if (taskIndex + 1 == lesson.tasks.size) "Зажечь фонарик" else "Дальше",
                    onClick = {
                        if (!committing) {
                            committing = true
                            scope.launch {
                                onRecord(taskIndex, attempt.outcome())
                                if (taskIndex + 1 == lesson.tasks.size) onFinished() else taskIndex++
                            }
                        }
                    },
                    enabled = !committing,
                    trailing = LanternIcon.Play,
                )
            }
            showedHint -> {
                DrawIcon(LanternIcon.Hint, ForestColors.Amber)
                Text("Попробуй выделенный вариант", textAlign = TextAlign.Center, color = ForestColors.Amber)
            }
            else -> {
                TextButton(
                    onClick = {
                        showedHint = true
                        speech.play("${VOICE}hint.wav", task.target.soundClip)
                    },
                    modifier = Modifier.heightIn(min = 52.dp),
                ) {
                    DrawIcon(LanternIcon.Hint, ForestColors.Amber, Modifier.padding(end = 7.dp))
                    Text("Подсказка")
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun LetterPlate(letter: String, modifier: Modifier = Modifier, onListen: (() -> Unit)? = null) {
    val card = modifier.fillMaxWidth(0.48f).heightIn(min = 126.dp)
    Surface(
        color = ForestColors.Cream,
        shape = RoundedCornerShape(28.dp),
        modifier = if (onListen == null) card else card.clickable(role = Role.Button, onClick = onListen),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(letter, fontSize = 80.sp, fontWeight = FontWeight.Black, color = ForestColors.Ink)
            if (onListen != null) {
                DrawIcon(
                    LanternIcon.Sound, ForestColors.Ink,
                    Modifier.align(Alignment.TopEnd).padding(top = 12.dp, end = 12.dp),
                )
            }
        }
    }
}

@Composable
private fun SoundChoice(
    index: Int,
    heard: Boolean,
    available: Boolean,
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
            shape = RoundedCornerShape(20.dp),
        ) {
            Box(contentAlignment = Alignment.Center) { DrawIcon(LanternIcon.Sound, ForestColors.Ink) }
        }
        Surface(
            onClick = onChoose,
            enabled = available && heard,
            modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp)
                .semantics { contentDescription = "Выбрать звук $index" },
            color = if (heard && available) ForestColors.Amber else ForestColors.Pine,
            shape = RoundedCornerShape(18.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                val color = if (heard && available) ForestColors.Ink else ForestColors.Leaf.copy(alpha = 0.55f)
                DrawIcon(LanternIcon.Check, color)
            }
        }
    }
}
