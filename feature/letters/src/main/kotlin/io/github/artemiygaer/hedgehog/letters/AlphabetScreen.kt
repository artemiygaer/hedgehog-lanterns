package io.github.artemiygaer.hedgehog.letters

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import io.github.artemiygaer.hedgehog.audio.SpeechPlayer
import io.github.artemiygaer.hedgehog.design.DrawIcon
import io.github.artemiygaer.hedgehog.design.ForestColors
import io.github.artemiygaer.hedgehog.design.LanternIcon
import io.github.artemiygaer.hedgehog.design.LanternButton
import io.github.artemiygaer.hedgehog.design.LetterTile
import io.github.artemiygaer.hedgehog.design.RoundControl
import java.io.Reader

data class AlphabetCard(
    val glyph: String,
    val id: String,
    val reading: String,
    val word: String,
    val soft: String,
) {
    val sign = glyph == "Ъ" || glyph == "Ь"
    val sample = if (sign) "letters/sign_$id.wav" else "letters/sound_$id.wav"
    val name = "letters/name_$id.wav"
    val wordClip = "letters/word_$id.wav"
    val examples = buildList {
        add(reading to "letters/read_$id.wav")
        if (soft.isNotEmpty()) add(soft to "letters/soft_$id.wav")
        add(word to wordClip)
    }
}

fun readAlphabet(reader: Reader): List<AlphabetCard> = reader.readLines().map { row ->
    val (glyph, id, reading, word, soft) = row.split('|')
    AlphabetCard(glyph, id, reading, word, soft)
}

@Composable
fun AlphabetScreen(speech: SpeechPlayer, onBack: () -> Unit, modifier: Modifier = Modifier,
                   onPractice: ((Letter) -> Unit)? = null) {
    val assets = LocalContext.current.assets
    val cards = remember(assets) {
        assets.open("letters/alphabet.txt").bufferedReader().use(::readAlphabet)
    }
    var selected by rememberSaveable { mutableStateOf<String?>(null) }
    BoxWithConstraints(modifier.padding(horizontal = 16.dp)) {
        val columns = ((maxWidth + 8.dp) / 64.dp).toInt().coerceIn(2, 6)
        Column(
            Modifier.padding(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                RoundControl(LanternIcon.Back, "На карту", onBack)
                Text("Азбука", Modifier.padding(start = 16.dp), style = MaterialTheme.typography.headlineMedium)
            }
            Column(
                Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(9.dp),
            ) {
                for (row in cards.chunked(columns)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (card in row) {
                            LetterTile(card.glyph, Modifier.weight(1f)) { selected = card.id }
                        }
                        repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
    }
    val card = cards.firstOrNull { it.id == selected } ?: return
    fun close() {
        speech.stop()
        selected = null
    }
    Dialog(onDismissRequest = ::close) {
        LaunchedEffect(card.id) {
            speech.playSample(card.sample, example = card.wordClip)
        }
        Surface(color = ForestColors.Pine, shape = RoundedCornerShape(28.dp)) {
            Column(
                Modifier.verticalScroll(rememberScrollState()).padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    RoundControl(LanternIcon.Back, "Ко всем буквам", ::close)
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = { speech.playSample(card.name) }) {
                        DrawIcon(LanternIcon.Book, ForestColors.Mint)
                        Text("Название", Modifier.padding(start = 8.dp), color = ForestColors.Mint)
                    }
                }
                LetterTile(card.glyph, marker = LanternIcon.Sound) {
                    speech.playSample(card.sample, example = card.wordClip)
                }
                val caption = when {
                    card.sign -> "Своего звука нет"
                    card.glyph in listOf("Е", "Ё", "Ю", "Я") -> "В начале слова и после согласной"
                    else -> "Читаем вместе"
                }
                Text(caption, color = ForestColors.Cream)
                if (onPractice != null) {
                    LanternButton("Поиграть с «${card.glyph}»", {
                        onPractice(Letter.entries.single { it.id == card.id })
                    }, trailing = LanternIcon.Play)
                }
                for ((label, path) in card.examples) {
                    Surface(
                        onClick = { speech.playSample(path) },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 60.dp),
                        color = ForestColors.ButtonMint,
                        contentColor = ForestColors.Ink,
                        shape = RoundedCornerShape(18.dp),
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            DrawIcon(LanternIcon.Sound, ForestColors.Ink)
                            Text(label, color = ForestColors.Ink, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
