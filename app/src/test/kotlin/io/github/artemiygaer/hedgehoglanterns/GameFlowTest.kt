package io.github.artemiygaer.hedgehoglanterns

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.edit
import io.github.artemiygaer.hedgehog.audio.SpeechPlayer
import io.github.artemiygaer.hedgehog.blending.RiverCourse
import io.github.artemiygaer.hedgehog.design.ForestFind
import io.github.artemiygaer.hedgehog.letters.*
import java.io.File
import java.time.Duration
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowMediaPlayer

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w320dp-h568dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class GameFlowTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()

    @Before
    fun start() {
        ShadowMediaPlayer.setMediaInfoProvider { ShadowMediaPlayer.MediaInfo(150, 1) }
        // Robolectric может переиспользовать виртуальное хранилище между сценариями.
        runBlocking { ui.activity.gameData.edit { it.clear() } }
        waitFor(hasText("Через ручей"))
        ui.waitForIdle()
    }

    private fun waitFor(matcher: SemanticsMatcher) {
        ui.waitUntil(10000) { ui.onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty() }
    }

    private fun tap(text: String) {
        waitFor(hasText(text) and isEnabled())
        val control = ui.onNodeWithText(text).assertIsDisplayed()
        if (text == "Дальше") control.assertHeightIsAtLeast(64.dp).assertWidthIsAtLeast(170.dp)
        val rect = control.getUnclippedBoundsInRoot()
        val root = ui.onRoot().getUnclippedBoundsInRoot()
        Assert.assertTrue(
            "Кнопка «$text» выходит за экран: $rect / $root",
            rect.bottom <= root.bottom && rect.top >= root.top,
        )
        if (text == "Дальше") {
            control.performTouchInput { click(percentOffset(.8f, .5f)) }
            // Compose может простаивать, пока DataStore сохраняет ответ в фоновом потоке.
            // Ждём ухода со сцены награды после единственного касания.
            ui.waitUntil(10000) {
                ui.onAllNodesWithText("Получилось!").fetchSemanticsNodes().isEmpty()
            }
        } else control.performClick()
        ui.waitForIdle()
    }

    private fun icon(label: String) = ui.onNodeWithContentDescription(label)

    private fun finishSound() {
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(2))
        ui.mainClock.advanceTimeBy(800)
        ui.waitForIdle()
    }

    private fun capture(name: String) {
        ui.waitForIdle()
        ui.runOnIdle {
            val view = ui.activity.window.decorView
            val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
            view.draw(Canvas(bitmap))
            val folder = File("build/screenshots").apply { mkdirs() }
            File(folder, "$name.png").outputStream().use {
                bitmap.compress(Bitmap.CompressFormat.PNG, 95, it)
            }
            bitmap.recycle()
        }
    }

    @Test fun allLettersThenIndependentReading() = play(true)

    // Вручную продвигаем часы Compose, чтобы видеть движение, а не только финальный кадр.
    private fun captureReward(name: String) {
        ui.mainClock.autoAdvance = false
        try {
            if (System.getenv("BABY_READER_PREVIEW") == "1") {
                for (i in 0..44) {
                    ui.mainClock.advanceTimeBy(48)
                    capture("$name-${i.toString().padStart(2, '0')}")
                }
            } else {
                ui.mainClock.advanceTimeBy(480)
                capture(name)
            }
        } finally {
            ui.mainClock.autoAdvance = true
        }
    }

    @Test @Config(qualifiers = "w800dp-h1280dp-mdpi") fun shorterPathOnTablet() = play(false)

    private fun play(full: Boolean) {
        val device = if (full) "phone" else "tablet"
        capture("$device-map")
        tap("Через ручей")
        if (!full) tap("Первые 6")
        capture("$device-menu")
        tap("Начать путь")
        capture("$device-letter")
        for (c in RiverCourse.first + if (full) RiverCourse.rest else "") {
            ui.onNodeWithText(c.toString()).assertIsDisplayed()
            tap("Найти букву")
            if (c == 'А') {
                tap("О")
                ui.onNodeWithText("Получилось!").assertDoesNotExist()
            }
            if (full && c == 'М') {
                ui.onNodeWithText("М").performClick()
                captureReward("phone-celebrate")
            } else tap(c.toString())
            if (c == 'А' || c == 'Л') {
                icon("Назад").performClick()
                tap("Продолжить путь")
            } else tap("Дальше")
        }
        for (s in listOf("У", "МА", "МУ", "МО", "СО", "СУ", "МАК")) {
            ui.onNodeWithText(s).assertIsDisplayed()
            if (s in listOf("МА", "СО", "МАК")) {
                if (s == "МА") {
                    capture("$device-blend")
                    ui.onNodeWithText(s).performTouchInput { swipeRight() }
                } else tap("Прочитать вместе")
            } else {
                val k = if (s == "У") "звук" else "слог"
                icon("Послушать $k 1").assertDoesNotExist()
                tap("Сверить")
                icon("Выбрать $k 1").assertIsNotEnabled()
                for (i in 1..2) {
                    icon("Послушать $k $i").assertIsDisplayed().performClick()
                    finishSound()
                    if (i == 1) icon("Выбрать $k 1").assertIsNotEnabled()
                }
                if (s == "МУ") capture("$device-compare")
                for (pos in 1..2) {
                    icon("Выбрать $k $pos").assertIsEnabled().performClick()
                    if (full && s == "МУ") captureReward("phone-step")
                    ui.waitForIdle()
                    if (ui.onAllNodesWithText("Получилось!").fetchSemanticsNodes().isNotEmpty())
                        break
                }
            }
            finishSound()
            if (s == "МУ") capture("$device-first-light")
            tap("Дальше")
        }
        for (w in RiverCourse.words) {
            icon("Рисунок $w").assertDoesNotExist()
            tap("Картинки")
            if (w == "СОК") {
                capture("$device-word")
                tap(w)
                finishSound()
                icon("Рисунок $w").assertIsNotSelected()
            }
            if (w == "СОМ") {
                icon("Рисунок МАК").performClick()
                tap("Давай вместе")
                icon("Рисунок $w").assertIsSelected()
            }
            if (!full && w == "СОМ") {
                finishDuringSave()
                continue
            }
            icon("Рисунок $w").assertIsDisplayed().performClick()
            if (full)
                captureReward(
                    "phone-" +
                        when (w) {
                            "МАК" -> "poppy"
                            "СОК" -> "juice"
                            else -> "fish"
                        }
                )
            tap(if (w == "СОМ") "Зажечь фонарики" else "Дальше")
        }
        waitFor(hasText("Мы перешли ручей!"))
        capture("$device-done")
        tap("К лесной тропе")
        ui.onNodeWithText("Мостик пройден!").assertExists()
        val store = LocalProgress(ui.activity, RiverCourse.chapters.map { it.card })
        val progress = runBlocking { store.changes.first() }
        Assert.assertEquals(full, progress.fullRoute)
        Assert.assertEquals(1, progress[RiverCourse.start.id].retried)
        val words = progress[RiverCourse.meadow.id]
        Assert.assertEquals(1, words.independent)
        Assert.assertEquals(3, words.guided)
    }

    private fun finishDuringSave() = runBlocking {
        val store = ui.activity.gameData
        val locked = CompletableDeferred<Unit>()
        val release = CompletableDeferred<Unit>()
        val write =
            launch(Dispatchers.IO) {
                store.edit {
                    locked.complete(Unit)
                    release.await()
                }
            }
        try {
            withTimeout(5000) { locked.await() }
            icon("Рисунок СОМ").performClick()
            tap("Зажечь фонарики")
            ui.onNodeWithText("Зажечь фонарики").assertIsNotEnabled()
            ui.onNodeWithText("Мы перешли ручей!").assertDoesNotExist()
        } finally {
            release.complete(Unit)
            write.join()
        }
    }

    @Test
    fun everyAlphabetCard() {
        tap("Азбука")
        val letters =
            ui.activity.assets.open("letters/alphabet.txt").bufferedReader().use(::readAlphabet)
        for (card in letters) {
            ui.onNodeWithText(card.glyph)
                .performScrollTo()
                .assertHeightIsAtLeast(48.dp)
                .assertWidthIsAtLeast(48.dp)
                .performClick()
            ui.onNodeWithText("Название").assertIsDisplayed().performClick()
            for ((label, _) in card.examples) {
                ui.onNodeWithText(label).performScrollTo().assertIsDisplayed().performClick()
                finishSound()
            }
            icon("Ко всем буквам").performClick()
        }
        icon("На карту").assertIsDisplayed().performClick()
        waitFor(hasText("Через ручей"))
    }

    @Test
    fun classicCourseAndReplay() {
        for ((num, lesson) in LetterCourse.lessons.withIndex()) {
            tap(if (num == 0) "Играть" else "Продолжить")
            lesson.introduction.indices.forEach {
                tap(if (it == lesson.introduction.lastIndex) "Играть" else "Дальше")
            }
            for ((i, task) in lesson.tasks.withIndex()) {
                ui.onNodeWithText("Задание ${i+1} из 5").assertExists()
                if (task.exercise == LetterExercise.FindLetter) tap(task.target.glyph)
                else {
                    if (num == 0 && i == 1) capture("classic-sound")
                    for (n in 1..task.choices.size) {
                        icon("Послушать звук $n").assertIsDisplayed().performClick()
                        finishSound()
                        icon("Выбрать звук $n").assertIsEnabled().performClick()
                        ui.waitForIdle()
                        if (ui.onAllNodesWithText("Получилось!").fetchSemanticsNodes().isNotEmpty())
                            break
                    }
                }
                if (num == 0) {
                    val find = ForestFind.entries[i]
                    val scene = "bonus-" + find.name.lowercase()
                    capture("$scene-ready")
                    icon(find.action).assertIsEnabled().assertHeightIsAtLeast(60.dp).performClick()
                    captureReward(scene)
                    icon(
                            if (find == ForestFind.Lantern) "Маленький фонарик горит"
                            else "Находка у ёжика"
                        )
                        .assertIsNotEnabled()
                    capture("$scene-done")
                }
                if (num == 0 && i == 0) {
                    icon("На карту").performClick()
                    tap("Продолжить")
                } else {
                    if (num == 0 && i == 1) capture("classic-success")
                    tap(if (i == 4) "Зажечь фонарик" else "Дальше")
                }
            }
            tap("К лесной тропе")
        }
        ui.onNodeWithText("6 из 6 фонариков").assertExists()
        tap("Играть ещё")
        ui.onNodeWithText("Знакомимся").assertIsDisplayed()
    }

    @Test
    fun tappingTwoSoundsKeepsEachWordAndOnlyThenCountsAsHeard() {
        finishSound()
        val p = ui.runOnIdle { SpeechPlayer(ui.activity) }
        val completed = mutableListOf<String>()
        fun play(id: String) =
            p.playSample("letters/sound_$id.wav", example = "letters/word_$id.wav") {
                completed.add(id)
            }
        fun advance(ms: Long) = shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(ms))
        ui.runOnIdle {
            play("m")
            p.playSample("letters/sound_m.wav", example = "letters/word_m.wav")
            play("a")
            play("n")
        }
        advance(190)
        Assert.assertEquals("letters/word_m.wav", p.playing.value?.first)
        Assert.assertTrue(completed.isEmpty())
        advance(150)
        Assert.assertEquals("letters/sound_n.wav", p.playing.value?.first)
        Assert.assertEquals(listOf("m"), completed)
        advance(150)
        Assert.assertEquals("letters/word_n.wav", p.playing.value?.first)
        p.interrupt()
        Assert.assertEquals(listOf("m"), completed)
        p.retry()
        finishSound()
        Assert.assertEquals(listOf("m", "n"), completed)
    }

    @Test
    fun examplePlaysToTheEndBeforeNextSound() {
        finishSound()
        val p = ui.runOnIdle { SpeechPlayer(ui.activity) }
        val sound = "letters/sound_m.wav"
        val example = "letters/read_m.wav"
        val other = "letters/sound_n.wav"
        fun advance(ms: Long) = shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(ms))
        ui.runOnIdle { p.playSample(sound, example = example) }
        advance(190)
        Assert.assertEquals(example, p.playing.value?.first)
        p.playSample(other)
        advance(30)
        Assert.assertEquals(example, p.playing.value?.first)
        advance(120)
        Assert.assertEquals(other, p.playing.value?.first)
        finishSound()
        Assert.assertNull(p.playing.value)
    }

    @Test
    fun interruptedAndRapidPlayback() {
        finishSound()
        val p = ui.runOnIdle { SpeechPlayer(ui.activity) }
        val completed = mutableListOf<String>()
        fun play(id: String) = p.playSample("letters/sound_$id.wav") { completed.add(id) }
        ui.runOnIdle {
            play("m")
            play("a")
            play("n")
            p.interrupt()
            Assert.assertTrue(p.needsRetry.value)
            Assert.assertTrue(completed.isEmpty())
            p.retry()
        }
        finishSound()
        Assert.assertEquals(listOf("m", "n"), completed)
        ui.runOnIdle {
            p.playSample("missing.wav") { completed.add("error") }
            Assert.assertTrue(p.needsRetry.value)
            p.stop()
            Assert.assertFalse(p.needsRetry.value)
            Assert.assertEquals(2, completed.size)
        }
    }
}
