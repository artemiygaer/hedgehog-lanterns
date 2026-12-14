package io.github.artemiygaer.hedgehog.letters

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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.artemiygaer.hedgehog.audio.SpeechPlayer
import io.github.artemiygaer.hedgehog.design.*
import io.github.artemiygaer.hedgehog.learning.AnswerOutcome
import kotlin.random.Random
import kotlinx.coroutines.delay

private val praise =
    listOf(
        listOf(LetterVoice.HomeFly),
        listOf(LetterVoice.HomePair, LetterVoice.HomeTwo),
        listOf(LetterVoice.HomeTrio, LetterVoice.HomeThree),
        listOf(LetterVoice.HomeNear, LetterVoice.HomeFour),
        listOf(LetterVoice.HomeCheer),
    )
private val cheers = listOf("Первый огонёк!", "Уже два!", "Здорово! Три!", "Ещё один!", "Мы дома!")
private val lights =
    listOf(
        LetterEffect.Spark,
        LetterEffect.Glide,
        LetterEffect.Light,
        LetterEffect.Bounce,
        LetterEffect.Lantern,
    )

@Composable
fun FireflyGame(
    path: String,
    start: Int,
    speech: SpeechPlayer,
    effects: Boolean,
    saving: Boolean,
    roundSaved: Boolean,
    onRecord: (Int, AnswerOutcome) -> Unit,
    onBack: () -> Unit,
    onAgain: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val assets = LocalContext.current.assets
    val words =
        remember(assets) {
            assets.open("letters/alphabet.txt").bufferedReader().use(::readAlphabet).associate {
                it.id to it.word
            }
        }
    val group = remember(path) { FireflyProgress.group(path) }
    var meet by rememberSaveable { mutableStateOf(start == 0) }
    var step by rememberSaveable { mutableIntStateOf(start) }
    var answered by rememberSaveable(step) { mutableStateOf(false) }
    var advance by rememberSaveable(step) { mutableStateOf(false) }
    var reactionShown by remember(step) { mutableStateOf(false) }
    var failed by rememberSaveable(step) { mutableStateOf(false) }
    var replay by rememberSaveable { mutableStateOf(false) }
    val target = FireflyProgress.target(path, step)
    val seed = rememberSaveable(step) { Random.nextInt() }
    val choices =
        remember(step, seed, meet) { group.shuffled(Random(if (meet) seed.inv() else seed)) }
    val finished = answered && step == path.lastIndex
    val lit = step + if (answered) 1 else 0
    val speaking by speech.speaking.collectAsState()
    val playing by speech.playing.collectAsState()
    val config = LocalConfiguration.current
    val compact = config.screenHeightDp < 670 || config.fontScale > 1.15f
    val trailHeight =
        if (compact) 184.dp
        else minOf(320.dp, (minOf(540.dp, config.screenWidthDp.dp) - 32.dp) / 1.48f)
    fun listen(letter: Letter) =
        speech.playSample(letter.soundClip, example = letter.wordClip) {
            if (answered && !finished) advance = true
        }
    fun introduce(intro: LetterVoice) {
        speech.introduce(
            intro.clip,
            choices.map { it.soundClip to it.wordClip },
            LetterVoice.Arrow.clip,
        )
    }
    fun prompt() {
        when {
            failed -> speech.play(LetterVoice.HomeRetry.clip)
            finished -> speech.play(LetterVoice.HomeCheer.clip)
            answered -> listen(target)
            meet -> introduce(LetterVoice.HomeMeet)
            else -> {
                val line = if (step % 2 == 0) LetterVoice.HomeFind else LetterVoice.HomeShow
                speech.playSample(
                    if (target.sign) target.nameClip else target.soundClip,
                    before = line.clip,
                )
            }
        }
    }

    LaunchedEffect(step, meet, answered, failed) {
        when {
            failed -> speech.play(LetterVoice.HomeAgain.clip)
            meet -> introduce(LetterVoice.HomeStart)
            !answered -> prompt()
            else -> {
                val line = praise[step].random(Random(seed))
                speech.celebrate(lights[step].clip.takeIf { effects }, line.clip) {
                    if (!finished) advance = true
                }
            }
        }
    }
    LaunchedEffect(replay, saving, roundSaved) { if (replay && !saving && roundSaved) onAgain() }
    LaunchedEffect(answered) {
        // Если звуковые эффекты отключены, короткая похвала заканчивается раньше прыжка.
        if (answered && !finished) {
            delay(if (step == 3) 2520L else 2020L)
            reactionShown = true
        }
    }
    LaunchedEffect(advance, saving, reactionShown) {
        if (advance && reactionShown && !saving && !finished) {
            speech.stop()
            step++
        }
    }

    fun choose(letter: Letter) {
        if (answered || failed || meet || saving) return
        if (letter != target) {
            failed = true
            onRecord(step, AnswerOutcome.Retry)
            return
        }
        answered = true
        onRecord(step, AnswerOutcome.Independent)
    }

    Column(
        // Резервируем место для двух кнопок на финише, чтобы тропа не прыгала при ответе.
        modifier
            .heightIn(min = trailHeight + if (compact) 368.dp else 425.dp)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(if (compact) 9.dp else 15.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            RoundControl(LanternIcon.Back, "На карту", onBack)
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Дом светлячков", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Огоньки · $lit из ${path.length}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ForestColors.Mint,
                )
            }
            RoundControl(LanternIcon.Sound, "Послушать снова", { prompt() }, highlighted = true)
        }
        FireflyTrail(
            lit,
            path.length,
            speaking,
            onListen = {
                if (finished)
                    speech.celebrate(
                        LetterEffect.Light.clip.takeIf { effects },
                        LetterVoice.HomeHighFive.clip,
                        afterPlaying = LetterVoice.HomeCheer.clip,
                    )
                else if (!answered) prompt()
            },
            failed = failed,
            celebrating = answered,
            onSpark = { if (effects) speech.playEffectIfIdle(LetterEffect.Glide.clip) },
            modifier = Modifier.fillMaxWidth().height(trailHeight),
        )
        Text(
            when {
                failed -> "Начнём сначала?"
                meet -> "Слушай и повторяй"
                answered -> cheers[step]
                else -> "Найди букву"
            },
            style = MaterialTheme.typography.headlineMedium,
            color = if (answered) ForestColors.Amber else ForestColors.Cream,
        )
        if (failed) {
            LanternButton(
                "Начать заново",
                { replay = true },
                enabled = !replay,
                trailing = LanternIcon.Restart,
            )
            LanternButton("К лесной тропе", onBack, secondary = true, trailing = LanternIcon.Back)
            return@Column
        }
        if (answered && !finished) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally),
            ) {
                LetterTile(
                    target.glyph,
                    limit = 82.dp,
                    highlighted = true,
                    marker = LanternIcon.Sound,
                ) {
                    listen(target)
                }
                Text(
                    buildAnnotatedString {
                        for (ch in words.getValue(target.id)) {
                            if (ch == target.glyph[0])
                                withStyle(SpanStyle(color = ForestColors.Amber)) { append(ch) }
                            else append(ch)
                        }
                    },
                    modifier = Modifier.widthIn(min = 124.dp),
                    fontSize = (30 / LocalDensity.current.fontScale).sp,
                    lineHeight = (34 / LocalDensity.current.fontScale).sp,
                    softWrap = false,
                    maxLines = 1,
                    fontWeight = FontWeight.Bold,
                )
            }
        } else {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                for (letter in choices) {
                    val playingLetter =
                        playing?.first == letter.soundClip || playing?.first == letter.wordClip
                    LetterTile(
                        letter.glyph,
                        Modifier.weight(1f),
                        limit = if (compact) 96.dp else 124.dp,
                        highlighted = (meet || finished) && playingLetter,
                        marker = if (meet || finished) LanternIcon.Sound else null,
                    ) {
                        if (meet || finished) listen(letter) else choose(letter)
                    }
                }
            }
        }
        when {
            finished -> {
                LanternButton("К лесной тропе", onBack, trailing = LanternIcon.Play)
                LanternButton(
                    "Ещё прогулка",
                    { replay = true },
                    enabled = !replay,
                    secondary = true,
                    trailing = LanternIcon.Play,
                )
            }
            meet ->
                LanternButton(
                    "Найти букву",
                    {
                        speech.stop()
                        meet = false
                    },
                    trailing = LanternIcon.Play,
                )
            answered ->
                LanternButton(
                    "Дальше",
                    {
                        reactionShown = true
                        advance = true
                    },
                    enabled = !advance || !reactionShown,
                    trailing = LanternIcon.Play,
                )
        }
    }
}
