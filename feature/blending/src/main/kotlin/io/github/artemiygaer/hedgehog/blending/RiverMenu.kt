package io.github.artemiygaer.hedgehog.blending

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.artemiygaer.hedgehog.audio.SpeechPlayer
import io.github.artemiygaer.hedgehog.design.*
import io.github.artemiygaer.hedgehog.learning.LessonCard

@Composable
fun RiverMenu(
    full: Boolean,
    setFull: (Boolean) -> Unit,
    count: (LessonCard) -> Int,
    speech: SpeechPlayer,
    onBack: () -> Unit,
    open: (Crossing, Boolean) -> Unit,
    modifier: Modifier,
) {
    val speaking by speech.speaking.collectAsState()
    fun repeat() = speech.play(RiverCourse.voice("welcome"))
    LaunchedEffect(Unit) { repeat() }
    val route = RiverCourse.route(full)
    val next = RiverCourse.next(full) { count(it) == it.taskCount }
    val letters = route.takeWhile { it != RiverCourse.bridge }.sumOf { count(it.card) }
    Column(
        modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        RiverHeader(onBack, ::repeat)
        RiverScene(
            if (next == null) 1f else RiverCourse.distance(next, count(next.card)),
            speaking,
            ::repeat,
            Modifier.fillMaxWidth().height(132.dp),
            flowers = count(RiverCourse.meadow.card) >= 2,
        )
        Text("Сначала учим буквы", style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(true, false).forEach { all ->
                Surface(
                    onClick = { setFull(all) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(18.dp),
                    color = if (full == all) ForestColors.ButtonMint else ForestColors.Pine,
                    contentColor = if (full == all) ForestColors.Ink else ForestColors.Cream,
                ) {
                    Row(
                        Modifier.heightIn(min = 54.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (full == all) DrawIcon(LanternIcon.Check, ForestColors.Ink)
                        Text(
                            if (all) "Все 33" else "Первые 6",
                            color = if (full == all) ForestColors.Ink else ForestColors.Cream,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
        Text(
            if (full) "Пройдено букв — $letters из 33" else "А О У М С К   ·   $letters из 6",
            color = ForestColors.Mint,
        )
        LanternButton(
            when {
                next == null -> "Пройти ещё раз"
                next == RiverCourse.start && letters == 0 -> "Начать путь"
                else -> "Продолжить путь"
            },
            { open(next ?: route.first(), true) },
            trailing = LanternIcon.Play,
        )
        route.forEachIndexed { index, chapter ->
            val total = chapter.steps.size
            val n = count(chapter.card)
            val available = next == null || index <= route.indexOf(next)
            Surface(
                onClick = { open(chapter, false) },
                enabled = available,
                shape = RoundedCornerShape(18.dp),
                color = if (next == chapter) ForestColors.ButtonActive else ForestColors.Pine,
                contentColor = ForestColors.Cream,
            ) {
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    DrawIcon(
                        when {
                            !available -> LanternIcon.Lock
                            total == n -> LanternIcon.Check
                            else -> LanternIcon.Play
                        },
                        if (available) ForestColors.Amber else ForestColors.Leaf,
                    )
                    Text(chapter.title, Modifier.weight(1f), color = ForestColors.Cream, fontWeight = FontWeight.Bold)
                    Text("$n/$total", color = ForestColors.Mint)
                }
            }
        }
    }
}

@Composable
internal fun RiverHeader(onBack: () -> Unit, repeat: () -> Unit) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        RoundControl(LanternIcon.Back, "Назад", onBack)
        Text("Через ручей", style = MaterialTheme.typography.titleMedium)
        RoundControl(LanternIcon.Sound, "Повторить задание", repeat, highlighted = true)
    }
}
