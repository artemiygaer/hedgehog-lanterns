package io.github.artemiygaer.hedgehog.blending

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.artemiygaer.hedgehog.audio.SpeechPlayer
import io.github.artemiygaer.hedgehog.blending.RiverCourse.sample
import io.github.artemiygaer.hedgehog.blending.RiverCourse.voice
import io.github.artemiygaer.hedgehog.design.*
import io.github.artemiygaer.hedgehog.learning.AnswerOutcome
import kotlin.random.Random

@Composable
fun RiverGame(
    chapter: Crossing,
    start: Int,
    alphabet: Map<String, RiverLetter>,
    speech: SpeechPlayer,
    effects: Boolean,
    saving: Boolean,
    onRecord: (Int, AnswerOutcome) -> Unit,
    onBack: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier,
) {
    var index by rememberSaveable(chapter.id) { mutableIntStateOf(start) }
    val speaking by speech.speaking.collectAsState()
    val screen = LocalConfiguration.current
    val tablet = screen.screenHeightDp >= 860 && screen.screenWidthDp >= 600
    val compact = screen.screenHeightDp < 640 || screen.fontScale > 1.15f
    if (index >= chapter.steps.size) {
        fun finish() =
            speech.celebrate("letters/fx_lantern.wav".takeIf { effects }, voice("finish"))
        LaunchedEffect(Unit) { finish() }
        Column(
            modifier.verticalScroll(rememberScrollState()).padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text("Мы перешли ручей!", style = MaterialTheme.typography.headlineMedium)
            RiverScene(
                1f,
                speaking,
                ::finish,
                Modifier.fillMaxWidth().height(if (tablet) 254.dp else 172.dp),
                flowers = true,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RiverCourse.words.forEach { word ->
                    Surface(
                        onClick = { speech.playSample(sample(word)) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(20.dp),
                        color = ForestColors.Cream,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Picture(
                                word,
                                Modifier.fillMaxWidth().height(if (tablet) 140.dp else 80.dp),
                            )
                            Text(
                                word,
                                Modifier.padding(bottom = 10.dp),
                                color = ForestColors.Ink,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
            LanternButton("К лесной тропе", onNext, trailing = LanternIcon.Play)
        }
        return
    }
    key(chapter.id, index) {
        val step = chapter.steps[index]
        val text = step.text
        val letter = if (step.kind == Kind.Letter) alphabet.getValue(text) else null
        val vowel = step.kind == Kind.Read && text.length == 1
        val seed = rememberSaveable { Random.nextInt() }
        val choices = remember(seed) { step.choices(seed) }
        var choosing by rememberSaveable { mutableStateOf(false) }
        var answered by rememberSaveable { mutableStateOf(false) }
        var arrived by remember { mutableStateOf(false) }
        var advanceRequested by rememberSaveable { mutableStateOf(false) }
        var mistake by rememberSaveable { mutableStateOf(false) }
        var helped by rememberSaveable { mutableStateOf(false) }
        var showHint by rememberSaveable { mutableStateOf(false) }
        var speaker by remember { mutableIntStateOf(-1) }
        var heard by rememberSaveable { mutableIntStateOf(0) }
        val last = index == chapter.steps.lastIndex
        // Ребёнок может нажать стрелку, пока DataStore ещё записывает ответ.
        // Переходим один раз после записи, не требуя второго касания.
        LaunchedEffect(advanceRequested, saving, arrived) {
            if (advanceRequested && answered && arrived && !saving) {
                speech.stop()
                if (last && chapter != RiverCourse.meadow) onNext() else index++
            }
        }
        val target =
            letter?.sample ?: if (step.kind == Kind.Blend) RiverCourse.guide(text) else sample(text)
        val active by speech.playing.collectAsState()
        val approach = if (letter == null) null else RiverCourse.approach(chapter, index)
        val reward = ForestFind.entries[index % ForestFind.entries.size]
        var collected by rememberSaveable { mutableStateOf(false) }
        val carried =
            if (approach == null) 0
            else
                ((index - approach.index) until (index + if (collected) 1 else 0)).fold(0) {
                    items,
                    i ->
                    items or ForestFind.entries[i % ForestFind.entries.size].mask
                }
        val from = approach?.start ?: RiverCourse.distance(chapter, index)
        val to = approach?.end ?: RiverCourse.distance(chapter, index + 1)
        val lightsLamp = letter == null && (to * 3).toInt() > (from * 3).toInt()
        val exampleLetter = letter ?: if (vowel) alphabet.getValue(text) else null

        fun listen() = speech.playSample(target, example = exampleLetter?.nextExample?.invoke())

        fun repeat() {
            when {
                answered -> listen()
                letter != null && choosing ->
                    speech.playSample(
                        target,
                        before = voice("find"),
                        example = letter.nextExample(),
                    )
                letter != null ->
                    speech.playSample(
                        target,
                        before = if (index == 0) voice("meet") else null,
                        example = letter.nextExample(),
                        after = if (index == 0) "letters/voice_arrow.wav" else null,
                    )
                step.kind == Kind.Blend ->
                    speech.play(
                        voice(
                            when {
                                text.length == 3 -> "end_k"
                                text == "МА" -> "bridge"
                                else -> "together"
                            }
                        )
                    )
                vowel -> speech.play(voice(if (choosing) "sounds" else "vowel"))
                step.kind == Kind.Read -> speech.play(voice(if (choosing) "pair" else "your_turn"))
                else -> speech.play(voice(if (choosing) "picture" else "word"))
            }
        }
        LaunchedEffect(choosing) { if (!answered) repeat() }

        fun answer(value: String) {
            if (answered) return
            if (value != text) {
                mistake = true
                speech.play(voice("again"))
                return
            }
            answered = true
            onRecord(
                index,
                when {
                    helped || step.kind == Kind.Blend -> AnswerOutcome.Guided
                    mistake -> AnswerOutcome.Retry
                    else -> AnswerOutcome.Independent
                },
            )
            if (step.kind == Kind.Picture) {
                val line =
                    when (text) {
                        "МАК" -> "mak_done"
                        "СОК" -> "sok_done"
                        else -> "som_done"
                    }
                speech.playSample(target, after = voice(line))
            } else {
                val pause = chapter == RiverCourse.forest && (index + 1) % 5 == 0
                val praise =
                    when {
                        pause -> "pause"
                        lightsLamp -> "lit"
                        chapter == RiverCourse.meadow -> "near"
                        letter == null -> if (index % 2 == 0) "step" else "tread"
                        else ->
                            when (index % 6) {
                                0 -> "good"
                                1 -> "great"
                                2 -> "right"
                                3 -> "keep"
                                4 -> "clever"
                                else -> "great"
                            }
                    }
                val chime =
                    when {
                        lightsLamp -> "lantern"
                        index % 3 == 0 -> "spark"
                        index % 3 == 1 -> "found"
                        else -> "leaf"
                    }
                speech.celebrate(
                    "letters/fx_$chime.wav".takeIf { effects },
                    voice(praise),
                    afterPlaying = target,
                ) {
                    if (chapter == RiverCourse.start && index == 0 && !collected)
                        speech.play("letters/voice_basket.wav")
                }
            }
        }

        val isGuide = step.kind == Kind.Blend
        val allHeard = heard == (1 shl choices.size) - 1
        fun read() {
            speaker = -1
            if (answered) listen()
            else if (isGuide) {
                speech.playSample(target, before = if (text == "МАК") sample("МА") else null) {
                    answer(text)
                }
            } else {
                helped = true
                listen()
            }
        }

        val prompt =
            when {
                answered -> "Получилось!"
                letter != null -> if (choosing) "Найди букву" else "Слушай и повторяй"
                isGuide -> if (text.length == 3) "МА → МАК" else "Читаем вместе"
                choosing && step.kind == Kind.Read && !allHeard ->
                    if (heard == 0) "Послушай оба варианта" else "Послушай ещё один"
                vowel -> if (choosing) "Выбери звук" else "Произнеси звук"
                !choosing -> if (step.kind == Kind.Picture) "Прочитай слово" else "Прочитай слог"
                step.kind == Kind.Picture -> "Найди картинку"
                else -> "Как звучит слог?"
            }
        Column(
            modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement =
                Arrangement.spacedBy(if (compact) 6.dp else if (tablet) 16.dp else 10.dp),
        ) {
            RiverHeader(onBack, ::repeat)
            Text(
                "${chapter.title}   ·   ${index + 1} из ${chapter.steps.size}",
                style = MaterialTheme.typography.bodyMedium,
                color = ForestColors.Mint,
            )
            RiverScene(
                if (answered) to else from,
                speaking,
                ::repeat,
                Modifier.fillMaxWidth()
                    .height(
                        when {
                            tablet -> 210.dp
                            compact -> 100.dp
                            else -> 138.dp
                        }
                    ),
                flowers = chapter == RiverCourse.meadow && (index > 1 || index == 1 && answered),
                success = answered,
                start = from,
                bank = approach,
                finds = carried,
                onArrived = { arrived = true },
                turn = index,
                prize = text.takeIf { step.kind == Kind.Picture && answered },
            )
            Text(
                prompt,
                style = MaterialTheme.typography.titleMedium,
                color = if (answered) ForestColors.Amber else ForestColors.Cream,
            )
            if (letter != null) {
                if (!choosing) {
                    LetterTile(
                        text,
                        marker = LanternIcon.Sound,
                        limit = if (tablet) 180.dp else 124.dp,
                    ) {
                        listen()
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        RoundControl(LanternIcon.Sound, "Звук буквы", ::listen)
                        RoundControl(
                            LanternIcon.Book,
                            "Название буквы",
                            { speech.playSample(letter.name) },
                        )
                        TextButton(
                            onClick = { speech.playSample(letter.currentWord().second) },
                            modifier = Modifier.heightIn(min = 52.dp),
                        ) {
                            Text(
                                letter.currentWord().first,
                                color = ForestColors.Mint,
                                fontSize = 20.sp,
                                softWrap = false,
                                maxLines = 1,
                            )
                        }
                    }
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        choices.forEach { choice ->
                            LetterTile(
                                choice,
                                Modifier.weight(1f),
                                highlighted = (answered || showHint) && choice == text,
                            ) {
                                answer(choice)
                            }
                        }
                    }
                }
            } else {
                // Прослушивание варианта не должно подсказывать ответ движением светлячка.
                ReadingTile(
                    text,
                    speech,
                    target,
                    isGuide,
                    !choosing || answered || speaker == -1,
                    tablet,
                    ::read,
                )
                if (choosing) {
                    Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                        choices.forEachIndexed { pos, choice ->
                            val correct = text == choice && (answered || showHint)
                            if (step.kind == Kind.Picture) {
                                Surface(
                                    onClick = { answer(choice) },
                                    modifier =
                                        Modifier.weight(1f).semantics {
                                            contentDescription = "Рисунок $choice"
                                            selected = correct
                                        },
                                    shape = RoundedCornerShape(19.dp),
                                    color = if (correct) ForestColors.Amber else ForestColors.Cream,
                                ) {
                                    Picture(
                                        choice,
                                        Modifier.fillMaxWidth()
                                            .height(if (tablet) 150.dp else 96.dp)
                                            .padding(4.dp),
                                    )
                                }
                            } else {
                                val flag = 1 shl pos
                                val example = if (vowel) alphabet.getValue(choice) else null
                                val listening =
                                    speaker == pos &&
                                        (active?.first == sample(choice) ||
                                            example != null && example.isExample(active?.first))
                                Column(
                                    Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Surface(
                                        onClick = {
                                            speaker = pos
                                            speech.playSample(
                                                sample(choice),
                                                example = example?.nextExample?.invoke(),
                                            ) {
                                                heard = heard or flag
                                            }
                                        },
                                        modifier =
                                            Modifier.fillMaxWidth()
                                                .height(if (tablet) 80.dp else 58.dp)
                                                .semantics {
                                                    contentDescription =
                                                        if (vowel) "Послушать звук ${pos+1}"
                                                        else "Послушать слог ${pos+1}"
                                                },
                                        shape = RoundedCornerShape(18.dp),
                                        border =
                                            if (listening) BorderStroke(4.dp, ForestColors.Amber)
                                            else null,
                                        color =
                                            if (pos == 0) ForestColors.Mint else ForestColors.Peach,
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            DrawIcon(LanternIcon.Sound, ForestColors.Ink)
                                            if (heard and flag != 0)
                                                DrawIcon(
                                                    LanternIcon.Check,
                                                    ForestColors.Ink,
                                                    Modifier.align(Alignment.TopEnd)
                                                        .padding(7.dp)
                                                        .size(16.dp),
                                                )
                                        }
                                    }
                                    val ready = allHeard && !answered
                                    val lit = answered && correct || ready && (correct || !showHint)
                                    Surface(
                                        onClick = { if (ready) answer(choice) },
                                        enabled = ready,
                                        modifier =
                                            Modifier.fillMaxWidth()
                                                .height(if (tablet) 72.dp else 56.dp)
                                                .semantics {
                                                    contentDescription =
                                                        if (vowel) "Выбрать звук ${pos+1}"
                                                        else "Выбрать слог ${pos+1}"
                                                },
                                        shape = RoundedCornerShape(16.dp),
                                        color = if (lit) ForestColors.Amber else ForestColors.Pine,
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            DrawIcon(
                                                LanternIcon.Check,
                                                if (lit) ForestColors.Ink else ForestColors.Leaf,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            when {
                answered ->
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (letter != null) {
                            ForestFindButton(
                                reward,
                                collected,
                                {
                                    collected = true
                                    if (effects) speech.playEffectIfIdle("letters/fx_found.wav")
                                },
                            )
                        }
                        LanternButton(
                            if (last && chapter == RiverCourse.meadow) "Зажечь фонарики"
                            else "Дальше",
                            { advanceRequested = true },
                            modifier = Modifier.weight(1f),
                            enabled = !advanceRequested,
                            trailing = LanternIcon.Play,
                        )
                    }
                isGuide -> LanternButton("Прочитать вместе", ::read, trailing = LanternIcon.Sound)
                !choosing ->
                    LanternButton(
                        when (step.kind) {
                            Kind.Letter -> "Найти букву"
                            Kind.Picture -> "Картинки"
                            else -> "Сверить"
                        },
                        {
                            speech.stop()
                            choosing = true
                        },
                        trailing = LanternIcon.Play,
                    )
                else ->
                    TextButton(
                        onClick = {
                            helped = true
                            showHint = true
                            speaker = -1
                            listen()
                        },
                        modifier = Modifier.heightIn(min = 50.dp),
                    ) {
                        DrawIcon(LanternIcon.Hint, ForestColors.Amber)
                        Text(
                            if (mistake) "Давай вместе" else "Подсказка",
                            Modifier.padding(start = 8.dp),
                            color = ForestColors.Amber,
                        )
                    }
            }
            if (answered && chapter == RiverCourse.forest && (index + 1) % 5 == 0) {
                TextButton(onClick = onBack, enabled = !saving) {
                    Text("Отдохнуть", color = ForestColors.Mint)
                }
            }
        }
    }
}

@Composable
private fun ReadingTile(
    text: String,
    speech: SpeechPlayer,
    target: String,
    guide: Boolean,
    showReading: Boolean,
    tablet: Boolean,
    play: () -> Unit,
) {
    val playing by speech.playing.collectAsState()
    val light = remember { Animatable(0f) }
    LaunchedEffect(playing, showReading) {
        if (!showReading) {
            light.snapTo(0f)
            return@LaunchedEffect
        }
        val clip = playing ?: return@LaunchedEffect
        if (clip.first == target) {
            light.snapTo(0f)
            light.animateTo(1f, tween((clip.second - 220).coerceAtLeast(1), easing = LinearEasing))
        }
    }
    val gesture =
        if (guide)
            Modifier.pointerInput(play) {
                var distance = 0f
                detectHorizontalDragGestures(onDragStart = { distance = 0f }) { _, delta ->
                    distance += delta
                    if (distance > size.width * .35f) {
                        distance = Float.NEGATIVE_INFINITY
                        play()
                    }
                }
            }
        else Modifier
    Surface(
        onClick = play,
        modifier = Modifier.fillMaxWidth().then(gesture),
        color = ForestColors.Pine,
        shape = RoundedCornerShape(24.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            DrawIcon(
                LanternIcon.Sound,
                ForestColors.Mint,
                Modifier.align(Alignment.TopEnd).padding(12.dp).size(20.dp),
            )
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                val size = ((if (tablet) 92 else 64) / LocalDensity.current.fontScale).sp
                Text(
                    text,
                    fontSize = size,
                    lineHeight = size * 1.15f,
                    fontWeight = FontWeight.Black,
                    color = ForestColors.Cream,
                )
                Canvas(Modifier.width((text.length * if (tablet) 74 else 52).dp).height(32.dp)) {
                    val y = this.size.height * .36f
                    drawLine(
                        ForestColors.Leaf.copy(alpha = .4f),
                        Offset(0f, y),
                        Offset(this.size.width, y),
                        4.dp.toPx(),
                        StrokeCap.Round,
                    )
                    val center = Offset(light.value * this.size.width, y)
                    if (light.value > 0f) {
                        drawLine(
                            ForestColors.Amber,
                            Offset(0f, y),
                            center,
                            4.dp.toPx(),
                            StrokeCap.Round,
                        )
                        for (i in 1..6) {
                            val x = center.x - i * 5.dp.toPx()
                            if (x > 0)
                                drawCircle(
                                    ForestColors.Cream.copy(alpha = 1f - i * .14f),
                                    (3f - i * .33f).dp.toPx(),
                                    Offset(x, y),
                                )
                        }
                    }
                    val radius = 19.dp.toPx()
                    drawCircle(
                        Brush.radialGradient(
                            listOf(ForestColors.Amber, Color.Transparent),
                            center,
                            radius,
                        ),
                        radius,
                        center,
                    )
                    drawCircle(ForestColors.Cream, 6.dp.toPx(), center)
                }
            }
        }
    }
}
