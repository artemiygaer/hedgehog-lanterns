package io.github.artemiygaer.hedgehoglanterns

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.os.Looper
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import io.github.artemiygaer.hedgehog.audio.SpeechPlayer
import io.github.artemiygaer.hedgehog.blending.RiverCourse
import io.github.artemiygaer.hedgehog.blending.SyllableCourse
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

    @Test
    fun buildSyllablesAndResumeAfterClosing() {
        val card = SyllableCourse.card
        val data = LocalProgress(ui.activity, listOf(card))
        tap("Собери слог")
        capture("assemble-start")
        tap("О")
        ui.onNodeWithText("Ещё разок").assertIsDisplayed()
        Assert.assertEquals(0, runBlocking { data.changes.first()[card.id].completedTasks })
        for ((i, syllable) in SyllableCourse.syllables.withIndex()) {
            icon("Послушать слог").performClick()
            tap(syllable.last().toString())
            ui.onNodeWithText(syllable).assertIsDisplayed()
            if (i == 0) capture("assemble-yes", "Дальше")
            if (i == 1) {
                icon("На карту").performClick()
                waitFor(hasText("Собери слог") and hasClickAction())
                tap("Собери слог")
            } else tap(if (i == 4) "На поляну" else "Дальше")
        }
        waitFor(hasText("Лесная тропа"))
        val result = runBlocking { data.changes.first()[card.id] }
        Assert.assertEquals(1, result.retried)
        Assert.assertEquals(4, result.independent)
    }

    @Test
    fun movesOnEveryBankAndBridgeStep() {
        tap("Первые 6")
        tap("Начать путь")
        fun position() = icon("Повторить с ёжиком").fetchSemanticsNode().boundsInRoot.center.x
        for (c in RiverCourse.first) {
            tap("Найти букву")
            val x = position()
            tap(c.toString())
            ui.mainClock.advanceTimeBy(1100)
            Assert.assertTrue("Ёжик остановился на $c", position() > x + 10)
            if (c == 'А') {
                icon("Поймать светлячка").performClick()
                capture("bank-first")
            }
            tap("Дальше")
        }
        tap("Сверить")
        icon("Послушать звук 1").performClick()
        finishSound()
        icon("Послушать звук 2").performClick()
        finishSound()
        val x = position()
        ui.mainClock.autoAdvance = false
        try {
            for (i in 1..2) {
                icon("Выбрать звук $i").performClick()
                ui.mainClock.advanceTimeBy(48)
                if (ui.onAllNodesWithText("Получилось!").fetchSemanticsNodes().isNotEmpty()) break
            }
            capture("bridge-before")
            ui.mainClock.advanceTimeBy(350)
            val mid = position()
            capture("bridge-mid")
            ui.mainClock.advanceTimeBy(620)
            val end = position()
            capture("bridge-after")
            Assert.assertTrue("Позиции на мосту $x $mid $end", x < mid && mid < end)
        } finally {
            ui.mainClock.autoAdvance = true
        }
        tap("Дальше")
        ui.onNodeWithText("МА").assertIsDisplayed()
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

    // Проверяем именно нарисованные буквы. Границы берём у Text без окружающей
    // кнопки и её значка, чтобы тёмная стрелка не скрыла исчезновение надписи.
    private fun capture(name: String, vararg labels: String) {
        ui.waitForIdle()
        val regions =
            labels.associateWith { label ->
                val node = ui.onNodeWithText(label, useUnmergedTree = true).assertIsDisplayed()
                val bounds = node.fetchSemanticsNode().boundsInRoot
                // У центрированной надписи Text может занимать всю ширину планшета.
                val layouts = mutableListOf<TextLayoutResult>()
                node.performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
                val layout = layouts.single()
                val lines = 0 until layout.lineCount
                // У строки с переносом по ширине содержимого родитель мог уже
                // центрировать Text. Не выходим за пределы его видимой области.
                val width = lines.maxOf { layout.getLineRight(it) - layout.getLineLeft(it) }
                if (width >= bounds.width - 1f) bounds
                else
                    bounds
                        .copy(
                            left = bounds.left + lines.minOf { layout.getLineLeft(it) },
                            right = bounds.left + lines.maxOf { layout.getLineRight(it) },
                        )
                        .intersect(bounds)
            }
        ui.runOnIdle {
            val view = ui.activity.window.decorView
            val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
            view.draw(Canvas(bitmap))
            val folder = File("build/screenshots").apply { mkdirs() }
            File(folder, "$name.png").outputStream().use {
                bitmap.compress(Bitmap.CompressFormat.PNG, 95, it)
            }
            regions.forEach { (label, area) ->
                val pixels = mutableListOf<Float>()
                for (y in area.top.toInt() until area.bottom.toInt()) {
                    for (x in area.left.toInt() until area.right.toInt()) {
                        pixels.add(Color.luminance(bitmap.getPixel(x, y)))
                    }
                }
                pixels.sort()
                // Отбрасываем единичные точки и шум по краям.
                val dark = pixels[pixels.size / 25]
                val bright = pixels[pixels.lastIndex - pixels.size / 25]
                val ratio = (bright + .05f) / (dark + .05f)
                println("$name «$label» $ratio")
                Assert.assertTrue("Слабый контраст «$label» на $name ($ratio)", ratio >= 4.5f)
            }
            bitmap.recycle()
        }
    }

    @Test
    @Config(qualifiers = "w320dp-h568dp-night-mdpi")
    fun nightModeKeepsLightAndDarkButtonCaptionsVisible() {
        val attr = android.util.TypedValue()
        Assert.assertTrue(
            ui.activity.theme.resolveAttribute(android.R.attr.forceDarkAllowed, attr, true)
        )
        Assert.assertEquals(0, attr.data)
        capture(
            "night-map",
            "Играть",
            "Азбука",
            "Дом светлячков",
            "Через ручей",
            "Начать путь",
            "Собери слог",
        )
        val play = ui.onNodeWithText("Играть")
        play.performTouchInput { down(center) }
        try {
            ui.mainClock.advanceTimeBy(180)
            capture("night-pressed", "Играть")
        } finally {
            play.performTouchInput { cancel() }
        }
        tap("Через ручей")
        capture("night-menu", "Все 33", "Первые 6", "Начать путь", "У берега")
        tap("Первые 6")
        capture("night-short", "Все 33", "Первые 6")
        tap("Начать путь")
        capture("night-letter", "Найти букву", "АИСТ")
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
        capture("$device-map", "Играть", "Азбука", "Дом светлячков", "Через ручей")
        tap("Через ручей")
        if (!full) tap("Первые 6")
        capture("$device-menu", "Все 33", "Первые 6", "Начать путь")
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
                    capture("$device-blend", "Прочитать вместе")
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
    @Config(qualifiers = "w800dp-h1280dp-mdpi")
    fun sixSavedLessonsOpenSeventhAndSendMissedLetterToWalk() {
        runBlocking {
            ui.activity.gameData.edit { data ->
                listOf("clearing", "grass", "stream", "trees", "hill", "festival").forEach { id ->
                    data[intPreferencesKey("v1_${id}_independent")] = 5
                }
            }
        }
        waitFor(hasText("6 из 18 фонариков"))
        tap("Продолжить")
        ui.onNodeWithText("И").assertIsDisplayed()
        tap("Дальше")
        ui.onNodeWithText("П").assertIsDisplayed()
        tap("Играть")
        tap("Н")
        tap("И")
        icon("На карту").performClick()
        waitFor(hasText("Лесная тропа"))
        icon("Для родителей").performClick()
        ui.onNodeWithText("Повторить · И").performScrollTo().assertIsDisplayed()
        icon("На карту").performScrollTo().performClick()
        tap("Дом светлячков")
        ui.onNodeWithText("И").assertIsDisplayed()
        capture("home-tablet")
    }

    @Test
    fun fiveFirefliesResumeAfterOneStepAndKeepMistakes() {
        val store = LocalProgress(ui.activity, emptyList())
        fun data() = runBlocking { store.changes.first().home }
        fun practice(letter: String) {
            tap("Азбука")
            ui.onNodeWithText(letter).performScrollTo().performClick()
            ui.onNodeWithText("Поиграть с «$letter»")
                .performScrollTo()
                .assertIsDisplayed()
                .performClick()
        }
        practice("А")
        capture("home-intro")
        tap("Найти букву")
        capture("home-question")
        val top = icon("На карту").getUnclippedBoundsInRoot().top
        icon("Подсказка").assertDoesNotExist()
        tap("А")
        ui.onNodeWithText("Огоньки · 1 из 5").assertExists()
        icon("На карту").performClick()
        waitFor(hasText("Лесная тропа"))
        ui.onNodeWithText("Огоньки · 1 из 5").assertExists()
        val path = data().path
        tap("Дом светлячков")
        waitFor(hasText("Найди букву"))
        ui.onNodeWithText("Огоньки · 1 из 5").assertExists()
        icon("Провести светлячка к домику").performTouchInput {
            swipe(percentOffset(.29f, .18f), percentOffset(.68f, .36f), 400)
        }
        captureReward("home-flight")
        Assert.assertEquals(1, data().step)
        for (i in 1..4) {
            icon("Подсказка").assertDoesNotExist()
            tap(path[i].toString())
            Assert.assertEquals(top, icon("На карту").getUnclippedBoundsInRoot().top)
            if (i == 2) captureReward("home-step")
            ui.mainClock.advanceTimeBy(2600)
            finishSound()
            if (i < 4) waitFor(hasText("Найди букву"))
        }
        waitFor(hasText("Мы дома!"))
        capture("home-end", "К лесной тропе", "Ещё прогулка")
        icon("Дать пять ёжику").performClick()
        captureReward("home-high-five")
        Assert.assertEquals(1, data().walks)
        Assert.assertEquals(0, data().step)
        Assert.assertTrue(data().toRepeat.isEmpty())
        Assert.assertEquals(1, data().recall.getValue(Letter.A).cleanWalks)
        tap("Ещё прогулка")
        waitFor(hasText("Слушай и повторяй"))
        icon("На карту").performClick()
        practice("Щ")
        tap("Найти букву")
        tap("Щ")
        ui.mainClock.advanceTimeBy(2600)
        finishSound()
        waitFor(hasText("Найди букву"))
        val next = data().path
        for (i in 1..3) {
            tap(next[i].toString())
            ui.mainClock.advanceTimeBy(2600)
            finishSound()
            waitFor(hasText("Найди букву"))
        }
        tap(next.first { it != next.last() }.toString())
        icon("Грустный ёжик").assertExists()
        icon("Подсказка").assertDoesNotExist()
        ui.onNodeWithText(next.last().toString()).assertDoesNotExist()
        finishSound()
        capture("home-fail", "Начать заново", "К лесной тропе")
        icon("Послушать снова").performClick()
        tap("Начать заново")
        waitFor(hasText("Слушай и повторяй"))
        ui.onNodeWithText("Огоньки · 0 из 5").assertIsDisplayed()
        ui.onNodeWithText(next.last().toString()).assertIsDisplayed()
        Assert.assertEquals(1, data().walks)
        Assert.assertEquals(1, data().failures)
        Assert.assertEquals(0, data().step)
        Assert.assertEquals(listOf(FireflyProgress.target(next, 4)), data().toRepeat)
    }

    @Test
    @Config(qualifiers = "w392dp-h790dp-xhdpi")
    fun fireflyWordFitsOneLineAndMistakeCanRestartImmediately() {
        tap("Азбука")
        ui.onNodeWithText("У").performScrollTo().performClick()
        ui.onNodeWithText("Поиграть с «У»").performScrollTo().performClick()
        tap("Найти букву")
        icon("Послушать снова").performClick()
        val words =
            ui.activity.assets
                .open("letters/alphabet.txt")
                .bufferedReader()
                .use(::readAlphabet)
                .single { it.glyph == "У" }
                .words
                .map { it.first }
        words.forEach { ui.onNodeWithText(it).assertDoesNotExist() }
        // Пока измеряем слово, реплика должна оставаться активной до ручного перехода.
        ShadowMediaPlayer.setMediaInfoProvider { ShadowMediaPlayer.MediaInfo(8000, 1) }
        tap("У")
        val layouts = mutableListOf<TextLayoutResult>()
        val word = words.single { ui.onAllNodesWithText(it).fetchSemanticsNodes().isNotEmpty() }
        ui.onNodeWithText(word).performSemanticsAction(SemanticsActions.GetTextLayoutResult) {
            it(layouts)
        }
        Assert.assertEquals(1, layouts.single().lineCount)
        val layout = layouts.single()
        capture("home-word")
        Assert.assertFalse(
            "Границы слова ${layout.size} и строка ${layout.getLineRight(0)} × ${layout.getLineBottom(0)}",
            layout.hasVisualOverflow,
        )
        tap("Дальше")
        waitFor(hasText("Найди букву"))
        tap("У")
        icon("Грустный ёжик").assertExists()
        tap("Начать заново")
        waitFor(hasText("Слушай и повторяй"))
        ui.onNodeWithText("Огоньки · 0 из 5").assertIsDisplayed()
    }

    @Test
    fun fireflyChimeNeverInterruptsSpeechOrRequestsAReplay() {
        finishSound()
        val player = ui.runOnIdle { SpeechPlayer(ui.activity) }
        ui.runOnIdle {
            player.playSample(Letter.M.soundClip)
            player.playEffectIfIdle(LetterEffect.Glide.clip)
        }
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(20))
        Assert.assertEquals(Letter.M.soundClip, player.playing.value?.first)
        finishSound()
        ui.runOnIdle { player.playEffectIfIdle(LetterEffect.Glide.clip) }
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(20))
        Assert.assertEquals(LetterEffect.Glide.clip, player.playing.value?.first)
        ui.runOnIdle { player.interrupt() }
        Assert.assertFalse(player.needsRetry.value)
    }

    @Test
    fun introKeepsTheExampleWhenTheChildTapsAnotherLetter() {
        val player = ui.runOnIdle { SpeechPlayer(ui.activity) }
        val a = Letter.A
        val m = Letter.M
        ui.runOnIdle {
            player.introduce(
                LetterVoice.HomeStart.clip,
                listOf(a.soundClip to a.wordClip, m.soundClip to m.wordClip),
                LetterVoice.Arrow.clip,
            )
        }
        fun advance(ms: Long) = shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(ms))
        advance(190)
        Assert.assertEquals(a.soundClip, player.playing.value?.first)
        player.playSample(m.soundClip, example = m.wordClip)
        advance(150)
        Assert.assertEquals(a.wordClip, player.playing.value?.first)
        advance(150)
        Assert.assertEquals(m.soundClip, player.playing.value?.first)
        advance(150)
        Assert.assertEquals(m.wordClip, player.playing.value?.first)
        finishSound()
        Assert.assertNull(player.playing.value)
    }

    @Test
    fun everyAlphabetCard() {
        tap("Азбука")
        capture("alphabet-grid")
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
                    if (num == 0 && i == 1) capture("classic-success", "Дальше")
                    tap(if (i == 4) "Зажечь фонарик" else "Дальше")
                }
            }
            tap("К лесной тропе")
        }
        ui.onNodeWithText("18 из 18 фонариков").assertExists()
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
