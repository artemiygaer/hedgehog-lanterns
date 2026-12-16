package io.github.artemiygaer.hedgehoglanterns

import android.os.Bundle
import android.graphics.Color
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.key
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import io.github.artemiygaer.hedgehog.audio.SpeechPlayer
import io.github.artemiygaer.hedgehog.blending.*
import io.github.artemiygaer.hedgehog.learning.AnswerOutcome
import io.github.artemiygaer.hedgehog.learning.LessonCard
import androidx.compose.runtime.CompositionLocalProvider
import io.github.artemiygaer.hedgehog.letters.LocalWords
import io.github.artemiygaer.hedgehog.design.LocalMouthOpening
import io.github.artemiygaer.hedgehog.letters.WordBank
import io.github.artemiygaer.hedgehog.design.ForestBackdrop
import io.github.artemiygaer.hedgehog.design.ForestColors
import io.github.artemiygaer.hedgehog.design.LanternTheme
import io.github.artemiygaer.hedgehog.letters.LetterCourse
import io.github.artemiygaer.hedgehog.letters.AlphabetScreen
import io.github.artemiygaer.hedgehog.letters.LetterGame
import io.github.artemiygaer.hedgehog.letters.LetterRewards
import io.github.artemiygaer.hedgehog.letters.LetterEffect
import io.github.artemiygaer.hedgehog.letters.LetterVoice
import io.github.artemiygaer.hedgehog.letters.Letter
import io.github.artemiygaer.hedgehog.letters.FireflyGame
import java.io.IOException
import java.util.UUID
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private lateinit var speech: SpeechPlayer

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        speech = SpeechPlayer(this)
        val progress = LocalProgress(applicationContext,
            LetterCourse.lessons.map { it.card } + RiverCourse.chapters.map { it.card } + SyllableCourse.card)
        val words = WordBank(applicationContext)
        setContent {
            LanternTheme {
                LaunchedEffect(speech) { speech.trackSpeech() }
                CompositionLocalProvider(LocalWords provides words, LocalMouthOpening provides speech::mouthOpening) {
                    Game(prog = progress, speech = speech)
                }
            }
        }
    }

    override fun onStop() {
        speech.interrupt()
        super.onStop()
    }
}

@Composable
private fun Game(prog: LocalProgress, speech: SpeechPlayer) {
    val context = LocalContext.current
    val progress by prog.changes.collectAsState(initial = null)
    val speaking by speech.speaking.collectAsState()
    var lessonId by rememberSaveable { mutableStateOf<String?>(null) }
    var rewardId by rememberSaveable { mutableStateOf<String?>(null) }
    var settings by rememberSaveable { mutableStateOf(false) }
    var alphabet by rememberSaveable { mutableStateOf(false) }
    var walk by rememberSaveable { mutableStateOf<String?>(null) }
    var previousWalk by rememberSaveable { mutableStateOf<String?>(null) }
    var walkNumber by rememberSaveable { mutableIntStateOf(0) }
    var practice by rememberSaveable { mutableStateOf<String?>(null) }
    var river by rememberSaveable { mutableStateOf(false) }
    var full by rememberSaveable { mutableStateOf(true) }
    var pending by rememberSaveable { mutableStateOf<Int?>(null) }
    var leaving by rememberSaveable { mutableStateOf(false) }
    var playThrough by rememberSaveable { mutableStateOf(false) }
    var outcome by rememberSaveable { mutableStateOf(AnswerOutcome.Independent) }
    var saveFailed by remember { mutableStateOf(false) }
    val audioFailed by speech.needsRetry.collectAsState()
    val readFailed by prog.readFailed.collectAsState()
    var welcomed by rememberSaveable { mutableStateOf(false) }
    val course = remember { LetterCourse.lessons }
    val cards = remember { course.map { it.card } }
    val scope = rememberCoroutineScope()

    fun map() {
        if (pending != null) return
        speech.stop()
        lessonId = null
        rewardId = null
        settings = false
        alphabet = false
        walk = null
        river = false
    }

    fun back() {
        if (pending != null) {
            leaving = true
            return
        }
        if (river && lessonId != null) {
            speech.stop()
            lessonId = null
        } else map()
    }
    fun record(index: Int, result: AnswerOutcome) {
        if (pending != null) return
        outcome = result
        pending = index
    }
    BackHandler(enabled = lessonId != null || rewardId != null || settings || alphabet || river || walk != null) { back() }
    val current = progress
    Box(Modifier.fillMaxSize()) {
        ForestBackdrop(Modifier.fillMaxSize())
        Box(
            Modifier.fillMaxSize().safeDrawingPadding(),
            contentAlignment = Alignment.Center,
        ) {
            val body = Modifier.widthIn(max = 540.dp).fillMaxWidth()
            if (current == null) {
                if (readFailed) Text("Загружаем сохранённую игру…") else CircularProgressIndicator()
                return@Box
            }
            fun done(card: LessonCard) = current[card.id].isComplete(card.taskCount)
            fun open(card: LessonCard) {
                speech.stop()
                practice = if (done(card)) UUID.randomUUID().toString() else null
                lessonId = card.id
            }
            val lesson = course.firstOrNull { it.card.id == lessonId }
            val chapter = RiverCourse.chapters.firstOrNull { it.id == lessonId }
            val syllables = SyllableCourse.card.takeIf { it.id == lessonId }
            val card = lesson?.card ?: chapter?.card ?: syllables
            fun selectRoute(all: Boolean) {
                full = all
                speech.play(if (all) LetterVoice.RouteAll.clip else LetterVoice.RouteSix.clip)
                scope.launch {
                    try { prog.setFullRoute(all) } catch (_: IOException) {
                        Toast.makeText(context, "Не удалось запомнить маршрут", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            val saving = pending != null
            val path = walk
            fun startWalk(focus: Letter? = null) {
                speech.stop()
                alphabet = false
                walkNumber = current.home.round
                walk = current.home.plan(focus, previous = previousWalk ?: current.home.lastPath)
                previousWalk = walk
            }
            LaunchedEffect(pending, saveFailed) {
                val index = pending ?: return@LaunchedEffect
                if (!saveFailed) {
                    try {
                        if (path != null) {
                            prog.recordWalk(walkNumber, path, index, outcome)
                        } else if (card != null) {
                            val step = chapter?.steps?.get(index)
                            val target = lesson?.tasks?.get(index)?.target
                                ?: if (step?.kind == Kind.Letter) Letter.entries.find { it.glyph == step.text } else null
                            prog.record(card, index, outcome, practice, target)
                        }
                        pending = null
                        if (leaving) {
                            leaving = false
                            back()
                        }
                    } catch (_: IOException) {
                        saveFailed = true
                    }
                }
            }
            val reward = cards.firstOrNull { it.id == rewardId }
            val finds = cards.foldIndexed(0) { index, carried, card ->
                carried or LetterRewards.earnedForLesson(index, current[card.id].completedTasks)
            }
            when {
                path != null -> key(walkNumber, path) {
                    FireflyGame(
                        path, current.home.step, speech, current.effects, saving, current.home.round > walkNumber,
                        ::record, ::back, { startWalk() }, body,
                    )
                }
                syllables != null -> SyllableGame(
                    if (practice != null) 0 else current[syllables.id].completedTasks,
                    speech,current.effects,saving,::record,::back,body,
                )
                chapter != null -> key(chapter.id) {
                    val bank = LocalWords.current
                    val letters = remember(bank) {
                        bank.cards.associate {
                            val words = bank[it.glyph]
                            it.glyph to RiverLetter(it.sample, it.name, words::next,
                                { words.current }, words::contains)
                        }
                    }
                    RiverGame(
                        chapter, if (practice != null) 0 else current[chapter.id].completedTasks,
                        letters, speech, current.effects, saving, ::record, ::back, onNext = {
                            val route = RiverCourse.route(full)
                            val next = route.getOrNull(route.indexOf(chapter) + 1)
                            when {
                                next == null -> map()
                                practice != null && !playThrough -> back()
                                else -> open(next.card)
                            }
                        }, modifier = body,
                    )
                }
                river -> RiverMenu(full, ::selectRoute, { current[it.id].completedTasks }, speech, ::back, { selected, continuous ->
                    playThrough = continuous
                    open(selected.card)
                }, body)
                alphabet -> AlphabetScreen(speech, onBack = { map() }, modifier = body,
                    onPractice = if (current.home.step == 0) ::startWalk else null)
                settings -> ParentScreen(
                    cards, current, onBack = { map() },
                    onEffects = { enabled ->
                        scope.launch {
                            try {
                                prog.setEffects(enabled)
                            } catch (_: IOException) {
                                Toast.makeText(context, "Настройку не удалось сохранить", Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                    modifier = body,
                )
                reward != null -> {
                    fun celebrate() {
                        speech.celebrate(
                            LetterEffect.Lantern.clip.takeIf { current.effects },
                            LetterVoice.Lantern.forLesson(cards.indexOf(reward)),
                        )
                    }
                    LaunchedEffect(reward.id) {
                        celebrate()
                    }
                    RewardScreen(reward, speaking, onCelebrate = { celebrate() }, onBack = { map() }, modifier = body, finds = finds)
                }
                lesson != null -> LetterGame(
                    lesson = lesson,
                    practice = practice != null,
                    startTask = if (practice != null) 0 else current[lesson.card.id].completedTasks,
                    speech = speech,
                    effects = current.effects,
                    saving = saving,
                    onRecord = ::record,
                    onBack = ::back,
                    onFinished = {
                        speech.stop()
                        lessonId = null
                        rewardId = lesson.card.id
                    },
                    modifier = body,
                )
                else -> {
                    LaunchedEffect(Unit) {
                        if (!welcomed) {
                            welcomed = true
                            speech.play(LetterVoice.MapRiver.clip)
                        }
                    }
                    CourseMap(
                        lessons = cards,
                        progress = current,
                        onOpen = ::open,
                        onWalk = { startWalk() },
                        setRoute = ::selectRoute,
                        startRoute = { all ->
                            full = all
                            river = true
                            playThrough = true
                            open((RiverCourse.next(all,::done) ?: RiverCourse.start).card)
                        },
                        onRiver = {
                            speech.stop()
                            full = current.fullRoute
                            river = true
                        },
                        onSettings = {
                            speech.stop()
                            settings = true
                        },
                        onAlphabet = {
                            speech.stop()
                            alphabet = true
                        },
                        onListen = { speech.play(LetterVoice.MapRiver.clip) },
                        onHedgehog = { speech.play(LetterVoice.Greeting.clip) },
                        speaking = speaking,
                        modifier = body,
                        finds = finds,
                    )
                }
            }
            if (saveFailed) {
                AlertDialog(onDismissRequest = {},
                    containerColor = ForestColors.Pine,
                    title = { Text("Не удалось сохранить ответ") },
                    text = { Text("Повтори сохранение или вернись на карту без этого ответа.") },
                    confirmButton = { TextButton(onClick = { saveFailed = false }) { Text("Сохранить", color = ForestColors.Cream) } },
                    dismissButton = { TextButton(onClick = {
                        pending = null
                        leaving = false
                        saveFailed = false
                        map()
                    }) { Text("На карту", color = ForestColors.Cream) } })
            } else if (audioFailed) {
                AlertDialog(onDismissRequest = { speech.stop() },
                    containerColor = ForestColors.Pine,
                    title = { Text("Звук прервался") },
                    confirmButton = { TextButton(onClick = { speech.retry() }) { Text("Послушать снова", color = ForestColors.Cream) } },
                    dismissButton = { TextButton(onClick = { speech.stop() }) { Text("Закрыть", color = ForestColors.Cream) } })
            }
        }
    }
}
