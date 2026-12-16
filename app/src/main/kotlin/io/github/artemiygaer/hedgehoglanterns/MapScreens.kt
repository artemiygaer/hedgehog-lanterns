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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.artemiygaer.hedgehog.blending.RiverCourse
import io.github.artemiygaer.hedgehog.blending.RiverScene
import io.github.artemiygaer.hedgehog.blending.SyllableCourse
import io.github.artemiygaer.hedgehog.design.Cottage
import io.github.artemiygaer.hedgehog.design.DrawIcon
import io.github.artemiygaer.hedgehog.design.ForestColors
import io.github.artemiygaer.hedgehog.design.HedgehogGuide
import io.github.artemiygaer.hedgehog.design.HedgehogReaction
import io.github.artemiygaer.hedgehog.design.LanternArt
import io.github.artemiygaer.hedgehog.design.LanternButton
import io.github.artemiygaer.hedgehog.design.LanternIcon
import io.github.artemiygaer.hedgehog.design.LetterTile
import io.github.artemiygaer.hedgehog.design.RoundControl
import io.github.artemiygaer.hedgehog.learning.LessonCard

@Composable
internal fun CourseMap(
    lessons: List<LessonCard>,
    progress: CourseProgress,
    onOpen: (LessonCard) -> Unit,
    onWalk: () -> Unit,
    onRiver: () -> Unit,
    setRoute: (Boolean) -> Unit,
    startRoute: (Boolean) -> Unit,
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
    val compact = LocalConfiguration.current.screenHeightDp < 690
    var full by rememberSaveable { mutableStateOf(progress.fullRoute) }
    var expanded by rememberSaveable { mutableStateOf(false) }
    val chapter = RiverCourse.next(full) { progress[it.id].isComplete(it.taskCount) }
    val route = RiverCourse.route(full)
    val steps = route.sumOf { progress[it.id].completedTasks }
    val bridge =
        if (chapter == null) 1f
        else RiverCourse.distance(chapter, progress[chapter.id].completedTasks)
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier.verticalScroll(rememberScrollState()).padding(horizontal = 14.dp, vertical = 7.dp),
        verticalArrangement = Arrangement.spacedBy(if (compact) 7.dp else 12.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            RoundControl(LanternIcon.Sound, "Послушать ёжика", onListen)
            Column(
                Modifier.weight(1f)
                    .clip(shape)
                    .clickable(onClick = onRiver)
                    .padding(vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    "Через ручей",
                    fontSize = if (compact) 23.sp else 27.sp,
                    fontWeight = FontWeight.Black,
                    color = ForestColors.Cream,
                )
                Text(
                    if (chapter == null) "Мостик пройден!" else "Выбрать главу  ›",
                    color = ForestColors.Mint,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            RoundControl(LanternIcon.Settings, "Для родителей", onSettings)
        }
        RiverScene(
            bridge,
            speaking,
            onHedgehog,
            Modifier.fillMaxWidth()
                .height(
                    if (compact) 120.dp
                    else if (LocalConfiguration.current.screenHeightDp > 900) 228.dp else 174.dp
                ),
            finds = finds,
            actionLabel = "Позвать ёжика",
            flowers = bridge > .75f,
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            listOf(true, false).forEach { all ->
                val selectedRoute = full == all
                Surface(
                    onClick = {
                        full = all
                        setRoute(all)
                    },
                    shape = shape,
                    modifier = Modifier.weight(1f).semantics { selected = selectedRoute },
                    color = if (selectedRoute) ForestColors.ButtonAmber else ForestColors.Pine,
                    contentColor = if (selectedRoute) ForestColors.Ink else ForestColors.Cream,
                ) {
                    Row(
                        Modifier.heightIn(min = if (compact) 52.dp else 62.dp)
                            .padding(horizontal = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        if (selectedRoute)
                            DrawIcon(LanternIcon.Check, ForestColors.Ink, Modifier.size(24.dp))
                        Text(
                            if (all) "Все 33" else "Первые 6",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (selectedRoute) ForestColors.Ink else ForestColors.Cream,
                        )
                    }
                }
            }
        }
        LanternButton(
            when {
                chapter == null -> "Пройти ещё раз"
                steps == 0 -> "Начать путь"
                else -> "Продолжить путь"
            },
            { startRoute(full) },
            trailing = LanternIcon.Play,
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val lit = progress.home.step
            GameDoor(
                "Дом светлячков",
                onWalk,
                Modifier.weight(1f),
                if (lit == 0) null else "Огоньки · $lit из 5",
            ) {
                Cottage(Modifier.size(48.dp))
            }
            val assembled = progress[SyllableCourse.card.id].completedTasks
            GameDoor(
                "Собери слог",
                { onOpen(SyllableCourse.card) },
                Modifier.weight(1f),
                if (assembled == 0) null
                else "Слоги · $assembled из ${SyllableCourse.card.taskCount}",
                accent = true,
            ) {
                Text(
                    "М + А",
                    fontWeight = FontWeight.Black,
                    fontSize = 23.sp,
                    color = ForestColors.Ink,
                )
            }
            GameDoor("Азбука", onAlphabet, Modifier.weight(1f)) {
                DrawIcon(LanternIcon.Book, ForestColors.Ink, Modifier.size(38.dp))
            }
        }
        Row(
            Modifier.fillMaxWidth()
                .clip(shape)
                .background(ForestColors.Pine)
                .padding(start = 5.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                Modifier.weight(1f)
                    .clip(shape)
                    .clickable { expanded = !expanded }
                    .heightIn(min = 54.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LanternArt(unlockedCount > 0, false, Modifier.size(if (compact) 37.dp else 52.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        "Лесная тропа",
                        fontWeight = FontWeight.Bold,
                        color = ForestColors.Cream,
                        fontSize = 16.sp,
                    )
                    Text(
                        "$unlockedCount из ${lessons.size} фонариков",
                        fontSize = 13.sp,
                        color = ForestColors.Mint,
                    )
                }
                Text(
                    if (expanded) "−" else "+",
                    fontSize = 20.sp,
                    color = ForestColors.Mint,
                    modifier = Modifier.padding(end = 7.dp),
                )
            }
            Surface(
                onClick = { onOpen(next) },
                shape = RoundedCornerShape(15.dp),
                color = ForestColors.ButtonMint,
            ) {
                Box(
                    Modifier.heightIn(min = 50.dp).padding(horizontal = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        when {
                            firstOpen < 0 -> "Играть ещё"
                            unlockedCount > 0 || progress[next.id].completedTasks > 0 ->
                                "Продолжить"
                            else -> "Играть"
                        },
                        color = ForestColors.Ink,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                    )
                }
            }
        }
        if (expanded)
            for ((index, lesson) in lessons.withIndex()) {
                val complete = progress[lesson.id].isComplete(lesson.taskCount)
                val open = firstOpen < 0 || index <= firstOpen
                LessonTile(
                    lesson,
                    complete,
                    open,
                    current = index == firstOpen,
                    onClick = { onOpen(lesson) },
                )
                Spacer(Modifier.height(8.dp))
            }
    }
}

@Composable
private fun GameDoor(
    label: String,
    onOpen: () -> Unit,
    modifier: Modifier,
    count: String? = null,
    accent: Boolean = false,
    art: @Composable () -> Unit,
) {
    Surface(
        onClick = onOpen,
        modifier = modifier,
        shape = RoundedCornerShape(19.dp),
        color = if (accent) ForestColors.ButtonAmber else ForestColors.ButtonMint,
    ) {
        Column(Modifier.padding(3.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.height(48.dp), contentAlignment = Alignment.Center) { art() }
            Box(Modifier.heightIn(min = 39.dp), contentAlignment = Alignment.Center) {
                Text(
                    label,
                    color = ForestColors.Ink,
                    textAlign = TextAlign.Center,
                    fontSize = 15.sp,
                    lineHeight = 17.sp,
                    fontWeight = FontWeight.ExtraBold,
                )
            }
            if (count != null)
                Text(
                    count,
                    color = ForestColors.Ink,
                    fontSize = 12.sp,
                    lineHeight = 13.sp,
                    textAlign = TextAlign.Center,
                )
        }
    }
}

@Composable
private fun LessonTile(
    lesson: LessonCard,
    complete: Boolean,
    open: Boolean,
    current: Boolean,
    onClick: () -> Unit,
) {
    val status =
        when {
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
        modifier =
            Modifier.fillMaxWidth()
                .heightIn(min = 67.dp)
                .border(1.dp, ForestColors.Leaf.copy(alpha = if (current) 0.55f else 0.22f), shape)
                .semantics { contentDescription = "${lesson.title}. $status" },
    ) {
        Row(
            Modifier.padding(start = 7.dp, end = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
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
            val icon =
                when {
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
        modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 10.dp),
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
        Text(
            "Фонарик зажжён!",
            style = MaterialTheme.typography.headlineLarge,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(7.dp))
        Text(lesson.title, color = ForestColors.Mint, textAlign = TextAlign.Center)
        HedgehogGuide(
            speaking,
            onCelebrate,
            Modifier.fillMaxWidth().height(if (compact) 112.dp else 152.dp),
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
            val known =
                home.recall
                    .filter { (letter, mark) -> mark.cleanWalks >= 2 && letter !in repeat }
                    .keys
            Text("Узнал с первой попытки в двух прогулках · ${known.size} из 33")
            if (known.isNotEmpty())
                Text(known.joinToString("  ") { it.glyph }, color = ForestColors.Mint)
            if (repeat.isNotEmpty()) {
                Text(
                    "Повторить · " + repeat.joinToString("  ") { it.glyph },
                    color = ForestColors.Amber,
                )
            }
            Text(
                "В прогулке пять ответов подряд без подсказок. После ошибки раунд начинается заново. Букву для тренировки можно выбрать в азбуке между прогулками.",
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        val repeats = lessons.mapNotNull { progress.practice[it.id] }
        if (repeats.any { it.completedTasks > 0 }) {
            Text("Последний повтор каждого занятия", style = MaterialTheme.typography.titleMedium)
            SettingsPanel {
                Stat("С первой попытки", repeats.sumOf { it.independent })
                Stat("После повтора или с помощью", repeats.sumOf { it.retried + it.guided })
            }
        }
        Text("Через ручей", style = MaterialTheme.typography.titleMedium)
        Text(
            "Дайте ребёнку прочитать до того, как откроете картинки или включите голос. Игра учитывает выбор, речь ребёнка не записывает."
        )
        SettingsPanel {
            RiverCourse.chapters.forEach { chapter ->
                val first = progress[chapter.id]
                val practice = progress.practice.getValue(chapter.id)
                Text(chapter.title, fontWeight = FontWeight.Bold)
                Text(
                    "Пройдено ${first.completedTasks} из ${chapter.steps.size} · сразу выбрано ${first.independent}"
                )
                if (practice.completedTasks > 0)
                    Text(
                        "Повтор · сразу выбрано ${practice.independent} из ${practice.completedTasks}"
                    )
            }
        }
        Text("Собери слог", style = MaterialTheme.typography.titleMedium)
        SettingsPanel {
            val first = progress[SyllableCourse.card.id]
            val replay = progress.practice[SyllableCourse.card.id]
            Stat("Пройдено из 5", first.completedTasks)
            Stat("С первой попытки", first.independent)
            if (replay != null && replay.completedTasks > 0)
                Text("Повтор · сразу выбрано ${replay.independent} из ${replay.completedTasks}")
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
        Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
            content()
        }
    }
}

@Composable
private fun Stat(label: String, count: Int) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, modifier = Modifier.weight(1f))
        Box(
            Modifier.size(40.dp).background(ForestColors.Moss, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(count.toString(), color = ForestColors.Cream, fontWeight = FontWeight.Bold)
        }
    }
}
