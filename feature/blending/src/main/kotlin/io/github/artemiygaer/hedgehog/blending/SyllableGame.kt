package io.github.artemiygaer.hedgehog.blending

import android.animation.ValueAnimator
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.artemiygaer.hedgehog.audio.SpeechPlayer
import io.github.artemiygaer.hedgehog.design.*
import io.github.artemiygaer.hedgehog.learning.AnswerOutcome
import io.github.artemiygaer.hedgehog.learning.LessonCard
import kotlin.random.Random

object SyllableCourse {
    val syllables = listOf("МА", "СО", "МУ", "СУ", "МО")
    val card = LessonCard("syllables_v1", "Собери слог", "", syllables.size)
}

@Composable
fun SyllableGame(
    start: Int,
    speech: SpeechPlayer,
    effects: Boolean,
    saving: Boolean,
    onRecord: (Int, AnswerOutcome) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier,
) {
    val route = SyllableCourse.syllables
    var index by rememberSaveable { mutableIntStateOf(start) }
    var solved by rememberSaveable(index) { mutableStateOf(false) }
    var retry by rememberSaveable(index) { mutableStateOf(false) }
    var advance by rememberSaveable(index) { mutableStateOf(false) }
    val seed = rememberSaveable(index) { Random.nextInt() }
    val variants = remember(seed) { "АОУ".toList().shuffled(Random(seed)) }
    val target = route[index]
    val sound = RiverCourse.sample(target)
    val speaking by speech.speaking.collectAsState()
    val compact = LocalConfiguration.current.screenHeightDp < 690
    val final = solved && index == route.lastIndex
    fun prompt() =
        speech.playSample(
            sound,
            before =
                if (solved) null
                else RiverCourse.voice(if (index == 0) "assemble" else "assemble_next"),
        )
    LaunchedEffect(index) { if (!solved) prompt() }
    LaunchedEffect(advance, saving) {
        if (advance && !saving) {
            speech.stop()
            if (final) onBack() else index++
        }
    }
    fun choose(choice: Char) {
        if (solved || saving) return
        if (choice != target.last()) {
            retry = true
            speech.playSample(sound, before = RiverCourse.voice("again"))
            return
        }
        solved = true
        onRecord(index, if (retry) AnswerOutcome.Retry else AnswerOutcome.Independent)
        speech.playSample(
            sound,
            after =
                RiverCourse.voice(
                    if (index == route.lastIndex) "assemble_done"
                    else if (index % 2 == 0) "great" else "right"
                ),
        )
    }
    Column(
        modifier
            .heightIn(min = if (compact) 505.dp else 638.dp)
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 14.dp),
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RoundControl(LanternIcon.Back, "На карту", onBack)
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(SyllableCourse.card.title, style = MaterialTheme.typography.titleMedium)
                Text("Слог ${index+1} из ${route.size}", color = ForestColors.Mint)
            }
            RoundControl(LanternIcon.Sound, "Послушать слог", ::prompt, highlighted = true)
        }
        FireflyTrail(
            index + if (solved) 1 else 0,
            route.size,
            speaking,
            { if (final) speech.play("letters/voice_home_high_five.wav") else prompt() },
            false,
            solved,
            { if (effects) speech.playEffectIfIdle("letters/fx_light.wav") },
            Modifier.fillMaxWidth().height(if (compact) 134.dp else 197.dp),
        )
        Text(
            when {
                final -> "Все пять слогов!"
                solved -> "Получилось!"
                retry -> "Ещё разок"
                else -> "Добавь букву"
            },
            style = MaterialTheme.typography.headlineMedium,
            color = if (solved) ForestColors.Amber else ForestColors.Cream,
        )
        if (solved) {
            // Сначала видны две знакомые буквы, затем они сходятся в один слог.
            val gap =
                remember(target) {
                    Animatable(if (ValueAnimator.areAnimatorsEnabled()) 54f else 0f)
                }
            LaunchedEffect(gap) { if (gap.value > 0f) gap.animateTo(0f, tween(480)) }
            androidx.compose.material3.Surface(
                onClick = ::prompt,
                shape = androidx.compose.foundation.shape.RoundedCornerShape(24.dp),
                color = ForestColors.ButtonAmber,
                modifier = Modifier.width(214.dp).height(if (compact) 85.dp else 103.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        target,
                        fontSize = 54.sp,
                        letterSpacing = gap.value.sp,
                        maxLines = 1,
                        fontWeight = androidx.compose.ui.text.font.FontWeight.Black,
                        color = ForestColors.Ink,
                    )
                }
            }
            LanternButton(
                if (final) "На поляну" else "Дальше",
                { advance = true },
                enabled = !advance,
                trailing = LanternIcon.Play,
            )
        } else {
            Row(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val side = if (compact) 80.dp else 100.dp
                LetterTile(
                    target.first().toString(),
                    highlighted = true,
                    limit = side,
                    onClick = ::prompt,
                )
                Text("+", fontSize = 28.sp)
                LetterTile("?", limit = side, onClick = ::prompt)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                for (choice in variants) LetterTile(
                    choice.toString(),
                    Modifier.weight(1f),
                    limit = if (compact) 86.dp else 112.dp,
                ) {
                    choose(choice)
                }
            }
        }
    }
}
