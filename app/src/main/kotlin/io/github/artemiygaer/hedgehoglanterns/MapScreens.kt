package io.github.artemiygaer.hedgehoglanterns

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.artemiygaer.hedgehog.design.DrawIcon
import io.github.artemiygaer.hedgehog.design.Cottage
import io.github.artemiygaer.hedgehog.design.ForestColors
import io.github.artemiygaer.hedgehog.design.HedgehogGuide
import io.github.artemiygaer.hedgehog.design.HedgehogReaction
import io.github.artemiygaer.hedgehog.design.LanternArt
import io.github.artemiygaer.hedgehog.design.LanternButton
import io.github.artemiygaer.hedgehog.design.LanternIcon
import io.github.artemiygaer.hedgehog.design.LetterTile
import io.github.artemiygaer.hedgehog.design.RoundControl
import io.github.artemiygaer.hedgehog.learning.LessonCard
import io.github.artemiygaer.hedgehog.blending.RiverCourse

@Composable
internal fun CourseMap(
    lessons: List<LessonCard>,
    progress: CourseProgress,
    onOpen: (LessonCard) -> Unit,
    onWalk: () -> Unit,
    onRiver: () -> Unit,
    onSettings: () -> Unit,
    onAlphabet: () -> Unit,
    onListen: () -> Unit,
    onHedgehog: () -> Unit,
    speaking: Boolean,
    modifier: Modifier = Modifier,
    finds: Int = 0,
) {
    val firstOpen = lessons.indexOfFirst { !progress[it.id].isComplete(it.taskCount) }
    val next = lessons.getOrNull(firstOpen) ?: lessons.first()
    val unlockedCount = lessons.count { progress[it.id].isComplete(it.taskCount) }
    Column(
        modifier.verticalScroll(rememberScrollState()).padding(start = 19.dp, end = 19.dp, bottom = 22.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            LanternArt(lit = unlockedCount > 0, animate = false, Modifier.size(58.dp))
            Text(
                "$unlockedCount из ${lessons.size} фонариков",
                color = ForestColors.Cream,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f).padding(start = 5.dp),
            )
            RoundControl(LanternIcon.Sound, "Послушать ёжика", onListen, Modifier.padding(end = 8.dp))
            RoundControl(LanternIcon.Settings, "Для родителей", onSettings)
        }
        Spacer(Modifier.height(5.dp))
        Hero(speaking, onHedgehog, finds)
        Spacer(Modifier.height(9.dp))
        Surface(onClick = onWalk, shape = RoundedCornerShape(22.dp),
            color = ForestColors.ButtonMint, contentColor = ForestColors.Ink) {
            Row(Modifier.fillMaxWidth().heightIn(min = 74.dp).padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                Cottage(Modifier.size(54.dp))
                Column(Modifier.weight(1f)) {
                    Text("Дом светлячков",style = MaterialTheme.typography.titleMedium,color = ForestColors.Ink)
                    val lit = progress.home.step
                    Text(if (lit == 0) "Буквы за 5 шагов" else "Огоньки · $lit из 5",
                        style = MaterialTheme.typography.bodyMedium, color = ForestColors.Ink, fontWeight = FontWeight.Medium)
                }
                DrawIcon(LanternIcon.Play, ForestColors.Ink)
            }
        }
        Spacer(Modifier.height(9.dp))
        val route = RiverCourse.route(progress.fullRoute)
        val passed = route.sumOf { progress[it.id].completedTasks }
        val total = route.sumOf { it.steps.size }
        Surface(onClick = onRiver, shape = RoundedCornerShape(22.dp),
            color = ForestColors.ButtonAmber, contentColor = ForestColors.Ink) {
            Row(Modifier.fillMaxWidth().heightIn(min = 70.dp).padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LanternArt(passed == total, false, Modifier.size(44.dp))
                Column(Modifier.weight(1f)) {
                    Text("Через ручей",style = MaterialTheme.typography.titleMedium,color = ForestColors.Ink)
                    Text(when (passed) {
                        0 -> "Буквы, слоги и слова"
                        total -> "Мостик пройден!"
                        else -> "Пройдено $passed из $total"
                    }, style = MaterialTheme.typography.bodyMedium, color = ForestColors.Ink, fontWeight = FontWeight.Medium)
                }
                DrawIcon(LanternIcon.Play, ForestColors.Ink)
            }
        }
        Spacer(Modifier.height(9.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Лесная тропа", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, color = ForestColors.Cream)
            Surface(onClick = onAlphabet, color = ForestColors.ButtonMint,
                contentColor = ForestColors.Ink, shape = RoundedCornerShape(16.dp)) {
                Row(
                    Modifier.heightIn(min = 48.dp).padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    DrawIcon(LanternIcon.Book, ForestColors.Ink)
                    Text("Азбука", Modifier.padding(start = 7.dp), color = ForestColors.Ink, fontWeight = FontWeight.Bold)
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        LanternButton(
            when {
                firstOpen < 0 -> "Играть ещё"
                unlockedCount > 0 || progress[next.id].completedTasks > 0 -> "Продолжить"
                else -> "Играть"
            },
            { onOpen(next) },
            trailing = LanternIcon.Play,
            secondary = true,
        )
        Spacer(Modifier.height(10.dp))
        for ((index, lesson) in lessons.withIndex()) {
            val complete = progress[lesson.id].isComplete(lesson.taskCount)
            val open = firstOpen < 0 || index <= firstOpen
            LessonTile(lesson, complete, open, current = index == firstOpen, onClick = { onOpen(lesson) })
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun Hero(speaking: Boolean, onHedgehog: () -> Unit, finds: Int) {
    val shape = RoundedCornerShape(29.dp)
    Box(
        Modifier.fillMaxWidth().heightIn(min = 124.dp)
            .background(Brush.linearGradient(listOf(ForestColors.Pine, ColorTeal)), shape)
            .border(1.dp, ForestColors.Leaf.copy(alpha = 0.3f), shape),
    ) {
        Column(Modifier.fillMaxWidth(0.64f).padding(start = 14.dp, top = 17.dp, bottom = 14.dp)) {
            Text(
                "Фонарики\nдля ёжика",
                style = MaterialTheme.typography.headlineMedium,
                color = ForestColors.Cream,
            )
            Spacer(Modifier.height(6.dp))
            Text("Буквы и чтение", style = MaterialTheme.typography.bodyMedium, color = ForestColors.Mint)
        }
        HedgehogGuide(
            speaking, onHedgehog,
            Modifier.align(Alignment.BottomEnd).padding(end = 7.dp, bottom = 7.dp)
                .fillMaxWidth(0.46f).height(116.dp),
            finds = finds,
        )
    }
}

private val ColorTeal = androidx.compose.ui.graphics.Color(0xFF3B6A53)

@Composable
private fun LessonTile(
    lesson: LessonCard,
    complete: Boolean,
    open: Boolean,
    current: Boolean,
    onClick: () -> Unit,
) {
    val status = when {
        complete -> "Фонарик зажжён"
        open -> "Можно играть"
        else -> "Откроется после предыдущего занятия"
    }
    val shape = RoundedCornerShape(20.dp)
    Surface(
        onClick = onClick,
        enabled = open,
        color = if (current) ForestColors.ButtonActive else ForestColors.Pine,
        contentColor = ForestColors.Cream,
        shape = shape,
        modifier = Modifier.fillMaxWidth().heightIn(min = 67.dp)
            .border(1.dp, ForestColors.Leaf.copy(alpha = if (current) 0.55f else 0.22f), shape)
            .semantics { contentDescription = "${lesson.title}. $status" },
    ) {
        Row(Modifier.padding(start = 7.dp, end = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            LanternArt(complete, animate = false, Modifier.size(60.dp))
            Column(Modifier.weight(1f).padding(vertical = 8.dp)) {
                Text(lesson.title, fontWeight = FontWeight.Bold, color = ForestColors.Cream)
                val glyphs = lesson.letters.split("  ")
                if (glyphs.all { it.length == 1 }) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        for (glyph in glyphs) LetterTile(glyph, limit = 24.dp)
                    }
                } else {
                    Text(lesson.letters, fontSize = 13.sp, color = ForestColors.Mint)
                }
            }
            val icon = when {
                complete -> LanternIcon.Check
                open -> LanternIcon.Play
                else -> LanternIcon.Lock
            }
            DrawIcon(icon, if (open) ForestColors.Amber else ForestColors.Leaf)
        }
    }
}

@Composable
internal fun RewardScreen(
    lesson: LessonCard,
    speaking: Boolean,
    onCelebrate: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    finds: Int = 0,
) {
    val compact = LocalConfiguration.current.screenHeightDp < 670
    Column(
        modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(Modifier.fillMaxWidth()) { RoundControl(LanternIcon.Back, "На карту", onBack) }
        Spacer(Modifier.height(if (compact) 6.dp else 22.dp))
        LanternArt(
            true,
            animate = true,
            Modifier.size(if (compact) 128.dp else 192.dp)
                .semantics { contentDescription = "Послушать фонарик" }
                .clickable(role = Role.Button, onClick = onCelebrate),
        )
        Text("Фонарик зажжён!", style = MaterialTheme.typography.headlineLarge, textAlign = TextAlign.Center)
        Spacer(Modifier.height(7.dp))
        Text(lesson.title, color = ForestColors.Mint, textAlign = TextAlign.Center)
        HedgehogGuide(
            speaking, onCelebrate, Modifier.fillMaxWidth().height(if (compact) 112.dp else 152.dp),
            reaction = HedgehogReaction.Hop,
            actionLabel = "Порадоваться с ёжиком",
            finds = finds,
        )
        LanternButton("К лесной тропе", onBack, trailing = LanternIcon.Play)
    }
}

@Composable
internal fun ParentScreen(
    lessons: List<LessonCard>,
    progress: CourseProgress,
    onBack: () -> Unit,
    onEffects: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val stats = lessons.map { progress[it.id] }
    Column(
        modifier.verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        RoundControl(LanternIcon.Back, "На карту", onBack)
        Text("Для родителей", style = MaterialTheme.typography.headlineMedium)
        Text("Прослушайте звук вместе с ребёнком. Кнопка повтора доступна в каждом задании.")
        SettingsPanel {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Звуковые эффекты", fontWeight = FontWeight.Bold)
                    Text("Голос ёжика звучит при любом положении", color = ForestColors.Mint)
                }
                Switch(
                    checked = progress.effects,
                    onCheckedChange = onEffects,
                    modifier = Modifier.semantics { contentDescription = "Звуковые эффекты" },
                )
            }
        }
        Text("Лесная тропа · первый раз", style = MaterialTheme.typography.titleMedium)
        SettingsPanel {
            Stat("С первой попытки", stats.sumOf { it.independent })
            Stat("После повторной попытки", stats.sumOf { it.retried })
            Stat("С подсказкой", stats.sumOf { it.guided })
        }
        Text("Дом светлячков", style = MaterialTheme.typography.titleMedium)
        SettingsPanel {
            val home = progress.home
            Text("Завершено прогулок · ${home.walks}")
            val repeat = home.toRepeat
            val known = home.recall.filter { (letter, mark) ->
                mark.cleanWalks >= 2 && letter !in repeat
            }.keys
            Text("Узнал с первой попытки в двух прогулках · ${known.size} из 33")
            if (known.isNotEmpty()) Text(known.joinToString("  ") { it.glyph }, color = ForestColors.Mint)
            if (repeat.isNotEmpty()) {
                Text("Повторить · " + repeat.joinToString("  ") { it.glyph }, color = ForestColors.Amber)
            }
            Text("В прогулке пять ответов подряд без подсказок. После ошибки раунд начинается заново. Букву для тренировки можно выбрать в азбуке между прогулками.",
                style = MaterialTheme.typography.bodyMedium)
        }
        val repeats = lessons.mapNotNull { progress.practice[it.id] }
        if (repeats.any { it.completedTasks > 0 }) {
            Text("Последний повтор каждого занятия",style = MaterialTheme.typography.titleMedium)
            SettingsPanel {
                Stat("С первой попытки",repeats.sumOf { it.independent })
                Stat("После повтора или с помощью",repeats.sumOf { it.retried + it.guided })
            }
        }
        Text("Через ручей",style = MaterialTheme.typography.titleMedium)
        Text("Дайте ребёнку прочитать до того, как откроете картинки или включите голос. Игра учитывает выбор, речь ребёнка не записывает.")
        SettingsPanel {
            RiverCourse.chapters.forEach { chapter ->
                val first = progress[chapter.id]
                val practice = progress.practice.getValue(chapter.id)
                Text(chapter.title, fontWeight = FontWeight.Bold)
                Text("Пройдено ${first.completedTasks} из ${chapter.steps.size} · сразу выбрано ${first.independent}")
                if (practice.completedTasks > 0) Text("Повтор · сразу выбрано ${practice.independent} из ${practice.completedTasks}")
            }
        }
        Text(
            "Результаты сохраняются на этом устройстве.",
            color = ForestColors.Mint,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
private fun SettingsPanel(content: @Composable () -> Unit) {
    Surface(
        color = ForestColors.Pine,
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) { content() }
    }
}

@Composable
private fun Stat(label: String, count: Int) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, modifier = Modifier.weight(1f))
        Box(
            Modifier.size(40.dp).background(ForestColors.Moss, CircleShape),
            contentAlignment = Alignment.Center,
        ) { Text(count.toString(), color = ForestColors.Cream, fontWeight = FontWeight.Bold) }
    }
}
