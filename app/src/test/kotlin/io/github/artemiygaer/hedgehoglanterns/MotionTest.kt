package io.github.artemiygaer.hedgehoglanterns

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import io.github.artemiygaer.hedgehog.audio.VoiceEnvelope
import io.github.artemiygaer.hedgehog.blending.RiverCourse
import io.github.artemiygaer.hedgehog.blending.RiverScene
import io.github.artemiygaer.hedgehog.design.*
import io.github.artemiygaer.hedgehog.letters.LetterVoice
import java.io.File
import org.junit.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Проверяем границы изменения пикселей. По запросу сохраняем кадры для просмотра. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w420dp-h336dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MotionTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()

    @Test
    fun speechOnlyChangesTheMouth() {
        val audio =
            ui.activity.assets.open(LetterVoice.MapRiver.clip).use {
                VoiceEnvelope.decode(it.readBytes())
            }
        Assert.assertEquals(0f, audio.opening(0), .001f)
        Assert.assertTrue((0..5500 step 25).any { audio.opening(it.toLong()) > .6f })
        var openness by mutableFloatStateOf(0f)
        var reaction by mutableStateOf<HedgehogReaction?>(null)
        var board by mutableIntStateOf(0)
        var move by mutableStateOf(false)
        ui.runOnUiThread {
            ui.activity.setContent {
                LanternTheme {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        ForestBackdrop(Modifier.fillMaxSize())
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                if (board == 0) "Послушай ёжика" else "Через ручей",
                                style = MaterialTheme.typography.headlineMedium,
                            )
                            Spacer(Modifier.height(8.dp))
                            if (board == 0)
                                CompositionLocalProvider(LocalMouthOpening provides { openness }) {
                                    HedgehogGuide(
                                        true,
                                        {},
                                        Modifier.size(242.dp),
                                        reaction = reaction,
                                        showSoundBadge = false,
                                    )
                                }
                            else
                                key(board) {
                                    fun at(n: Int) =
                                        if (n <= 6) RiverCourse.distance(RiverCourse.bridge, n)
                                        else RiverCourse.distance(RiverCourse.meadow, n - 6)
                                    RiverScene(
                                        if (move) at(board) else at(board - 1),
                                        false,
                                        {},
                                        Modifier.fillMaxWidth()
                                            .padding(horizontal = 14.dp)
                                            .height(211.dp),
                                        success = move,
                                        start = at(board - 1),
                                        turn = board - 1,
                                        flowers = board >= 8,
                                        prize =
                                            if (move) RiverCourse.words.getOrNull(board - 8)
                                            else null,
                                    )
                                }
                        }
                    }
                }
            }
        }
        ui.waitForIdle()
        ui.mainClock.autoAdvance = false
        val view = ui.activity.window.decorView
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val folder = File("build/screenshots").apply { mkdirs() }
        fun draw(name: String) {
            ui.runOnUiThread { view.draw(canvas) }
            File(folder, "$name.jpg").outputStream().use {
                bitmap.compress(Bitmap.CompressFormat.JPEG, 97, it)
            }
        }
        fun pixels(): IntArray =
            IntArray(bitmap.width * bitmap.height).also {
                bitmap.getPixels(it, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
            }
        try {
            draw("mouth-rest")
            val rest = pixels()
            openness = .97f
            ui.mainClock.advanceTimeBy(32)
            draw("mouth-open")
            val opened = pixels()
            val changes = rest.indices.filter { rest[it] != opened[it] }
            Assert.assertTrue("Рот не открывается", changes.size > 120)
            val xs = changes.map { it % bitmap.width }
            val ys = changes.map { it / bitmap.width }
            Assert.assertTrue(
                "Смещение тела: ${xs.max()-xs.min()} × ${ys.max()-ys.min()}",
                xs.max() - xs.min() < 65 && ys.max() - ys.min() < 45,
            )
            for (pose in
                listOf(
                    HedgehogReaction.Wave,
                    HedgehogReaction.Sad,
                    HedgehogReaction.Triumph,
                    HedgehogReaction.Joy,
                )) {
                // Сначала применяем смену позы и ждём окончания жеста. Затем
                // сравниваем два кадра этой же позы при разном раскрытии рта.
                ui.runOnIdle {
                    reaction = pose
                    openness = 0f
                }
                ui.mainClock.advanceTimeBy(64)
                ui.waitForIdle()
                ui.mainClock.advanceTimeBy(2020)
                ui.waitForIdle()
                draw("speech-$pose-rest")
                val before = pixels()
                ui.runOnIdle { openness = .93f }
                ui.mainClock.advanceTimeBy(32)
                ui.waitForIdle()
                draw("speech-$pose-open")
                val after = pixels()
                val changed = before.indices.filter { before[it] != after[it] }
                Assert.assertTrue("Нет артикуляции в позе $pose", changed.size > 120)
                val x = changed.map { it % bitmap.width }
                val y = changed.map { it / bitmap.width }
                Assert.assertTrue(
                    "Смещение в позе $pose: ${x.max()-x.min()} × ${y.max()-y.min()}",
                    x.max() - x.min() < 76 && y.max() - y.min() < 50,
                )
            }
            if (System.getenv("BABY_READER_PREVIEW") == "1") {
                ui.runOnIdle { reaction = null }
                ui.mainClock.advanceTimeBy(64)
                ui.waitForIdle()
                ui.mainClock.advanceTimeBy(440)
                var frame = 0
                fun render() {
                    ui.mainClock.advanceTimeBy(32)
                    draw("motion-${frame.toString().padStart(4,'0')}")
                    frame++
                }
                repeat(180) {
                    openness = audio.opening(it * 32L)
                    render()
                }
                for (i in 1..10) {
                    board = i
                    move = false
                    repeat(2) { render() }
                    move = true
                    repeat(if (i == 10) 90 else 46) { render() }
                }
            }
        } finally {
            ui.mainClock.autoAdvance = true
            bitmap.recycle()
        }
    }
}
