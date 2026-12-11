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
        val clips = Letter.entries.flatMap { listOf(it.soundClip, it.nameClip) } +
            LetterVoice.entries.map { it.clip } + LetterEffect.entries.map { it.clip }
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
        } finally {
            instrumentation.runOnMainSync { player.stop() }
        }
    }

    @Test
    fun completesEveryLessonAndShowsPersistedResults() {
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
                    }
                    LetterExercise.FindSound -> {
                        waitFor(By.text(task.target.glyph))
                        if (lessonIndex == 0 && taskIndex == 1) capture("sound")
                        val correct = task.choices.indexOf(task.target) + 1
                        if (lessonIndex == 0 && taskIndex == 1) {
                            val other = if (correct == 1) 2 else 1
                            click(By.desc("Послушать звук $other"))
                            click(By.desc("Выбрать звук $other"))
                            assertTrue(!device.hasObject(By.text("Получилось!")))
                            assertTrue(!device.hasObject(By.desc("Поднять листик")))
                        }
                        click(By.desc("Послушать звук $correct"))
                        click(By.desc("Выбрать звук $correct"))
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
        waitFor(By.text("6 из 6 фонариков"))
        device.pressBack()
        launchGame()
        waitFor(By.text("6 из 6 фонариков"))
        capture("map-complete")
        click(By.text("Играть ещё"))
        waitFor(By.text("Знакомимся"))
        capture("replay-intro")
        device.pressBack()
        click(By.desc("Для родителей"))
        waitFor(By.text("28"))
    }

    private fun click(selector: BySelector) = waitFor(selector).click()

    private fun waitFor(selector: BySelector) =
        checkNotNull(device.wait(Until.findObject(selector), 9_000)) { "Элемент не найден: $selector" }

    private fun launchGame() {
        device.executeShellCommand("am start -W -n ${context.packageName}/.MainActivity")
    }

    private fun capture(name: String) {
        SystemClock.sleep(120)
        assertTrue(device.takeScreenshot(File(context.cacheDir, "$name.png")))
    }
}
