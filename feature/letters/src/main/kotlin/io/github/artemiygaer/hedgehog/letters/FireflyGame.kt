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

private val praise =
    listOf(
        LetterVoice.HomeOne,
        LetterVoice.HomeTwo,
        LetterVoice.HomeThree,
        LetterVoice.HomeFour,
        LetterVoice.HomeEnd,
    )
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
    var errors by rememberSaveable(step) { mutableIntStateOf(0) }
    var helped by rememberSaveable(step) { mutableStateOf(false) }
    val target = FireflyProgress.target(path, step)
    val seed = rememberSaveable(step) { Random.nextInt() }
    val choices = remember(step, seed) { group.shuffled(Random(seed)) }
    val finished = answered && step == path.lastIndex
    val lit = step + if (answered) 1 else 0
    val speaking by speech.speaking.collectAsState()
    val playing by speech.playing.collectAsState()
    val config = LocalConfiguration.current
    val compact = config.screenHeightDp < 670 || config.fontScale > 1.15f
    fun listen(letter: Letter) =
        speech.playSample(letter.soundClip, example = letter.wordClip) {
            if (answered && !finished) advance = true
        }
    fun introduce(intro: LetterVoice) {
        speech.introduce(
            intro.clip,
            group.map { it.soundClip to it.wordClip },
            LetterVoice.Arrow.clip,
        )
    }
    fun prompt(withExample: Boolean = true) {
        when {
            finished -> speech.play(LetterVoice.HomeEnd.clip)
            answered -> listen(target)
            meet -> introduce(LetterVoice.HomeMeet)
            else -> {
                val line =
                    when {
                        helped -> LetterVoice.Hint
                        errors > 0 -> LetterVoice.HomeAgain
                        step % 2 == 0 -> LetterVoice.HomeFind
                        else -> LetterVoice.HomeShow
                    }
                speech.playSample(
                    if (target.sign) target.nameClip else target.soundClip,
                    before = line.clip,
                    example = target.wordClip.takeIf { withExample },
                )
            }
        }
    }

    LaunchedEffect(step, meet, answered) {
        if (meet) introduce(LetterVoice.HomeStart)
        else if (!answered) {
            // Повторная встреча проверяет узнавание без привычного слова.
            prompt(
                withExample =
                    target.sign || path.indexOf(path[step]) == step || helped || errors > 0
            )
        } else {
            speech.celebrate(lights[step].clip.takeIf { effects }, praise[step].clip) {
                if (!finished) advance = true
            }
        }
    }
    LaunchedEffect(advance, saving) {
        if (advance && !saving && !finished) {
            speech.stop()
            step++
        }
    }

    fun choose(letter: Letter) {
        if (answered || meet) return
        if (letter != target) {
            errors++
            if (errors >= 2) helped = true
            prompt()
            return
        }
        answered = true
        onRecord(step, Attempt(errors, helped).outcome())
    }

    Column(
        modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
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
            { prompt() },
            Modifier.fillMaxWidth()
                .heightIn(max = if (compact) 158.dp else 286.dp)
                .aspectRatio(1.82f),
        )
        Text(
            when {
                finished -> "Мы дома!"
                meet -> "Слушай и повторяй"
                answered -> "Получилось!"
                helped -> "Буква светится"
                errors > 0 -> "Послушай ещё раз"
                else -> "Найди букву"
            },
            style = MaterialTheme.typography.headlineMedium,
            color = if (answered || helped) ForestColors.Amber else ForestColors.Cream,
        )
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
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        } else {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                for (letter in if (meet || finished) group else choices) {
                    val playingLetter =
                        playing?.first == letter.soundClip || playing?.first == letter.wordClip
                    LetterTile(
                        letter.glyph,
                        Modifier.weight(1f),
                        limit = if (compact) 96.dp else 124.dp,
                        highlighted =
                            if (meet || finished) playingLetter else helped && letter == target,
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
                    onAgain,
                    enabled = !saving,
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
                    { advance = true },
                    enabled = !advance,
                    trailing = LanternIcon.Play,
                )
            else ->
                RoundControl(
                    LanternIcon.Hint,
                    "Подсказка",
                    {
                        helped = true
                        prompt()
                    },
                    highlighted = true,
                )
        }
    }
}
