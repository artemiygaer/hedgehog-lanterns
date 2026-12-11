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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import io.github.artemiygaer.hedgehog.audio.SpeechPlayer
import io.github.artemiygaer.hedgehog.design.ForestBackdrop
import io.github.artemiygaer.hedgehog.design.LanternTheme
import io.github.artemiygaer.hedgehog.letters.LetterCourse
import io.github.artemiygaer.hedgehog.letters.LetterGame
import io.github.artemiygaer.hedgehog.letters.LetterRewards
import io.github.artemiygaer.hedgehog.letters.LetterEffect
import io.github.artemiygaer.hedgehog.letters.LetterVoice
import java.io.IOException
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
        val progress = LocalProgress(applicationContext, LetterCourse.lessons.map { it.card })
        setContent { LanternTheme { Game(prog = progress, speech = speech) } }
    }

    override fun onStop() {
        speech.stop()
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
    var isPractice by rememberSaveable { mutableStateOf(false) }
    var welcomed by rememberSaveable { mutableStateOf(false) }
    val course = remember { LetterCourse.lessons }
    val cards = remember { course.map { it.card } }
    val scope = rememberCoroutineScope()

    fun map() {
        speech.stop()
        lessonId = null
        rewardId = null
        settings = false
    }

    BackHandler(enabled = lessonId != null || rewardId != null || settings) { map() }
    val current = progress
    Box(Modifier.fillMaxSize()) {
        ForestBackdrop(Modifier.fillMaxSize())
        Box(
            Modifier.fillMaxSize().safeDrawingPadding(),
            contentAlignment = Alignment.TopCenter,
        ) {
            val body = Modifier.widthIn(max = 540.dp).fillMaxWidth()
            if (current == null) {
                CircularProgressIndicator(Modifier.align(Alignment.Center))
                return@Box
            }
            val lesson = course.firstOrNull { it.card.id == lessonId }
            val reward = cards.firstOrNull { it.id == rewardId }
            val finds = cards.foldIndexed(0) { index, carried, card ->
                carried or LetterRewards.earnedForLesson(index, current[card.id].completedTasks)
            }
            when {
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
                        speech.celebrate(LetterEffect.Lantern.clip.takeIf { current.effects }, LetterVoice.Lantern.clip)
                    }
                    LaunchedEffect(reward.id) {
                        celebrate()
                    }
                    RewardScreen(reward, speaking, onCelebrate = { celebrate() }, onBack = { map() }, modifier = body, finds = finds)
                }
                lesson != null -> LetterGame(
                    lesson = lesson,
                    startTask = if (isPractice) 0 else current[lesson.card.id].completedTasks,
                    speech = speech,
                    effects = current.effects,
                    onRecord = { index, outcome ->
                        if (!isPractice) {
                            try {
                                prog.record(lesson.card, index, outcome)
                            } catch (_: IOException) {
                                Toast.makeText(context, "Прогресс не удалось сохранить", Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                    onBack = { map() },
                    onFinished = {
                        speech.stop()
                        lessonId = null
                        rewardId = lesson.card.id
                    },
                    modifier = body,
                    earnedFinds = finds,
                )
                else -> {
                    LaunchedEffect(Unit) {
                        if (!welcomed) {
                            welcomed = true
                            speech.play(LetterVoice.Welcome.clip)
                        }
                    }
                    CourseMap(
                        lessons = cards,
                        progress = current,
                        onOpen = { card ->
                            speech.stop()
                            isPractice = current[card.id].isComplete(card.taskCount)
                            lessonId = card.id
                        },
                        onSettings = {
                            speech.stop()
                            settings = true
                        },
                        onListen = { speech.play(LetterVoice.Welcome.clip) },
                        onHedgehog = { speech.play(LetterVoice.Greeting.clip) },
                        speaking = speaking,
                        modifier = body,
                        finds = finds,
                    )
                }
            }
        }
    }
}
