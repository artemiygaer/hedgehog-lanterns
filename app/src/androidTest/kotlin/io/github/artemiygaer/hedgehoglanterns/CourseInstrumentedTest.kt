package io.github.artemiygaer.hedgehoglanterns

import android.media.MediaMetadataRetriever
import android.os.SystemClock
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.BySelector
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import io.github.artemiygaer.hedgehog.audio.SpeechPlayer
import io.github.artemiygaer.hedgehog.letters.Letter
import io.github.artemiygaer.hedgehog.letters.LetterCourse
import io.github.artemiygaer.hedgehog.letters.LetterEffect
import io.github.artemiygaer.hedgehog.letters.LetterExercise
import io.github.artemiygaer.hedgehog.letters.LetterVoice
import java.io.File
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CourseInstrumentedTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext
    private val device = UiDevice.getInstance(instrumentation)

    @Test
    fun allRecordedClipsAreReadableAsOfflineAudio() {
        val clips = listOf("letters", "river").flatMap { dir ->
            context.assets.list(dir).orEmpty().filter { it.endsWith(".wav") }.map { "$dir/$it" }
        }
        val courseClips = Letter.entries.flatMap { listOf(it.soundClip, it.nameClip, it.exerciseClip) } +
            LetterVoice.entries.map { it.clip } + LetterEffect.entries.map { it.clip }
        assertTrue(clips.containsAll(courseClips))
        for (clip in clips) {
            context.assets.openFd(clip).use { asset ->
                val metadata = MediaMetadataRetriever()
                try {
                    metadata.setDataSource(asset.fileDescriptor, asset.startOffset, asset.length)
                    val milliseconds = metadata.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                    assertTrue("Запись $clip имеет ненулевую длительность", (milliseconds?.toLongOrNull() ?: 0) >= 70)
                } finally {
                    metadata.release()
                }
            }
        }

        launchGame()
        waitFor(By.text("Лесная тропа"))
        val player = SpeechPlayer(context)
        val line = LetterVoice.GuideSound.clip
        instrumentation.runOnMainSync { player.play(line) }
        try {
            val deadline = SystemClock.elapsedRealtime() + 3000
            while (!player.speaking.value && SystemClock.elapsedRealtime() < deadline) SystemClock.sleep(30)
            assertTrue("Реплика начала звучать", player.speaking.value)
            instrumentation.runOnMainSync {
                player.play(line)
                assertTrue("Повтор не прерывает текущую реплику", player.speaking.value)
                player.play(line, Letter.M.soundClip)
                assertTrue("Общая первая реплика продолжает звучать", player.speaking.value)
                player.celebrate(null, LetterVoice.FoundLeaf.clip, afterPlaying = line)
                assertTrue("Награда ждёт окончания уже звучащего клипа", player.speaking.value)
            }

            val heard = CopyOnWriteArrayList<Letter>()
            val done = CountDownLatch(1)
            instrumentation.runOnMainSync {
                player.playSample(Letter.K.soundClip) { heard.add(Letter.K) }
                player.playSample(Letter.M.soundClip) { heard.add(Letter.M) }
                player.playSample(Letter.T.soundClip) {
                    heard.add(Letter.T)
                    done.countDown()
                }
                assertTrue("Касание ещё не означает прослушивание", heard.isEmpty())
            }
            assertTrue("Очередь не завершилась", done.await(5, TimeUnit.SECONDS))
            assertEquals(listOf(Letter.K, Letter.T), heard)
        } finally {
            instrumentation.runOnMainSync { player.stop() }
        }
    }

    @Test
    fun completesEveryLessonAndShowsPersistedResults() {
        var firstChoices = 0
        val discoveries = listOf(
            "Поймать светлячка", "Поднять листик", "Зажечь маленький фонарик",
            "Подобрать грибочек", "Подобрать яблоко",
        )
        launchGame()
        waitFor(By.text("Лесная тропа"))
        capture("map")
        click(By.desc("Позвать ёжика"))
        waitFor(By.descContains("Ёжик смотрит на тебя"))
        capture("face")
        for ((lessonIndex, lesson) in LetterCourse.lessons.withIndex()) {
            click(By.text(if (lessonIndex == 0) "Играть" else "Продолжить"))
            for ((index, letter) in lesson.introduction.withIndex()) {
                waitFor(By.text(letter.glyph))
                if (lessonIndex == 0 && index == 0) capture("intro")
                click(By.text(if (index + 1 == lesson.introduction.size) "Играть" else "Дальше"))
            }
            for ((taskIndex, task) in lesson.tasks.withIndex()) {
                waitFor(By.text("Задание ${taskIndex + 1} из ${lesson.tasks.size}"))
                if (lessonIndex == 1 && taskIndex == 0) capture("lesson-reset")
                when (task.exercise) {
                    LetterExercise.FindLetter -> {
                        if (lessonIndex == 0 && taskIndex == 0) {
                            click(By.desc("Ёжик, помоги с заданием"))
                            capture("letter")
                            repeat(3) { click(By.text(task.choices.first { it != task.target }.glyph)) }
                            assertTrue(!device.hasObject(By.text("Получилось!")))
                            assertTrue(!device.hasObject(By.desc("Поймать светлячка")))
                            assertTrue(!device.hasObject(By.text("Попробуй выделенный вариант")))
                        }
                        click(By.text(task.target.glyph))
                        if (lessonIndex != 0 || taskIndex != 0) firstChoices++
                    }
                    LetterExercise.FindSound -> {
                        waitFor(By.text(task.target.glyph))
                        if (lessonIndex == 0 && taskIndex == 1) capture("sound")
                        for (position in 1..task.choices.size) {
                            click(By.desc("Послушать звук $position"))
                            click(By.desc("Выбрать звук $position").enabled(true))
                            if (device.wait(Until.hasObject(By.text("Получилось!")), 1500)) {
                                if (position == 1) firstChoices++
                                break
                            }
                        }
                    }
                }
                if (lessonIndex == 0 && taskIndex in discoveries.indices) {
                    waitFor(By.text("Получилось!"))
                    val find = By.desc(discoveries[taskIndex])
                    waitFor(find)
                    if (taskIndex == 0) capture("reaction")
                    if (taskIndex == 4) capture("finds")
                    SystemClock.sleep(540)
                    click(find)
                    waitFor(By.desc(if (taskIndex == 2) "Маленький фонарик горит" else "Находка у ёжика"))
                }
                click(By.text(if (taskIndex + 1 == lesson.tasks.size) "Зажечь фонарик" else "Дальше"))
                if (lessonIndex == 0 && taskIndex == 0) {
                    device.pressBack()
                    click(By.text("Продолжить"))
                    waitFor(By.text("Задание 2 из 5"))
                }
            }
            waitFor(By.text("Фонарик зажжён!"))
            if (lessonIndex == 0) {
                click(By.desc("Порадоваться с ёжиком"))
                capture("reward")
            }
            click(By.text("К лесной тропе"))
        }
        waitFor(By.text("18 из 18 фонариков"))
        device.pressBack()
        launchGame()
        waitFor(By.text("18 из 18 фонариков"))
        capture("map-complete")
        click(By.text("Играть ещё"))
        waitFor(By.text("Знакомимся"))
        capture("replay-intro")
        device.pressBack()
        click(By.desc("Для родителей"))
        waitFor(By.text(firstChoices.toString()))
    }

    @Test
    fun acrossTheStream() {
        launchGame()
        click(By.text("Через ручей"))
        waitFor(By.text("Пройдено букв — 0 из 33"))
        click(By.text("Первые 6"))
        click(By.text("Начать путь"))
        for (glyph in "АОУМСК") {
            waitFor(By.text(glyph.toString()))
            click(By.text("Найти букву"))
            waitFor(By.text("Найди букву"))
            click(By.text(glyph.toString()))
            waitFor(By.text("Получилось!"))
            if (glyph == 'А') {
                device.pressBack()
                click(By.text("Продолжить путь"))
            } else click(By.text("Дальше").enabled(true))
        }
        for (syllable in listOf("У","МА","МУ","МО","СО","СУ","МАК")) {
            waitFor(By.text(syllable))
            if (syllable in listOf("МА","СО","МАК")) {
                if (syllable == "МА") capture("river-guide")
                click(By.text("Прочитать вместе"))
            } else {
                val unit = if (syllable == "У") "звук" else "слог"
                assertTrue(!device.hasObject(By.desc("Послушать $unit 1")))
                click(By.text("Сверить"))
                for (i in 1..2) click(By.desc("Послушать $unit $i"))
                click(By.desc("Выбрать $unit 1").enabled(true))
                if (!device.wait(Until.hasObject(By.text("Получилось!")), 2000)) {
                    click(By.desc("Выбрать $unit 2").enabled(true))
                }
            }
            waitFor(By.text("Получилось!"))
            click(By.text("Дальше").enabled(true))
        }
        for (word in listOf("МАК","СОК","СОМ")) {
            waitFor(By.text("Прочитай слово"))
            waitFor(By.text(word))
            assertTrue(!device.hasObject(By.desc("Рисунок $word")))
            click(By.text("Картинки"))
            waitFor(By.desc("Рисунок $word"))
            if (word == "СОК") capture("river-choice")
            click(By.desc("Рисунок $word"))
            click(By.text(if (word == "СОМ") "Зажечь фонарики" else "Дальше").enabled(true))
        }
        waitFor(By.text("Мы перешли ручей!"))
        capture("river-end")
        click(By.text("К лесной тропе"))
        waitFor(By.text("Мостик пройден!"))
        click(By.text("Азбука"))
        waitFor(By.desc("На карту"))
        click(By.text("А"))
        waitFor(By.desc("Ко всем буквам"))
        capture("alphabet")
        click(By.text("Поиграть с «А»"))
        waitFor(By.text("Слушай и повторяй"))
        capture("home-intro")
        click(By.text("Найти букву"))
        waitFor(By.text("Найди букву"))
        click(By.text("А"))
        waitFor(By.text("Огоньки · 1 из 5"))
        device.pressBack()
        waitFor(By.text("Лесная тропа"))
        click(By.text("Дом светлячков"))
        waitFor(By.text("Найди букву"))
        waitFor(By.text("Огоньки · 1 из 5"))
        capture("home-resumed")
        check(!device.hasObject(By.desc("Подсказка")))
        click(By.text("А"))
        waitFor(By.desc("Грустный ёжик"))
        capture("home-retry")
        click(By.text("Начать заново"))
        waitFor(By.text("Огоньки · 0 из 5"))
        waitFor(By.text("Слушай и повторяй"))
        device.pressBack()
        waitFor(By.text("Лесная тропа"))
    }

    private fun click(selector: BySelector) = waitFor(selector).click()

    private fun waitFor(selector: BySelector) =
        checkNotNull(device.wait(Until.findObject(selector), 30_000)) {
            val visible = device.findObjects(By.pkg(context.packageName))
                .mapNotNull { it.text ?: it.contentDescription }.joinToString()
            "Элемент не найден: $selector. На экране: $visible"
        }

    private fun launchGame() {
        device.executeShellCommand("am start -W -n ${context.packageName}/.MainActivity")
    }

    private fun capture(name: String) {
        SystemClock.sleep(120)
        assertTrue(device.takeScreenshot(File(context.cacheDir, "$name.png")))
    }
}
