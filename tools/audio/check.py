"""Проверяет мастер-файлы озвучки и, при передаче --apk, их упаковку в игру."""

import argparse
from pathlib import Path
import wave
from zipfile import ZIP_STORED, ZipFile

import numpy as np
from scipy import signal

from alphabet import ALPHABET, COURSE_CONSONANTS, SIGNS, catalog, reading_lines
from generate import LINES, OUTPUT, PHONEMES, PICKUPS, RATE
from river import GUIDES, LINES as RIVER_LINES, OUTPUT as RIVER_OUTPUT


def check(path: Path) -> None:
    with wave.open(str(path), "rb") as wav:
        if (wav.getframerate(), wav.getnchannels(), wav.getsampwidth()) != (RATE, 1, 2):
            raise ValueError(f"{path.name}: ожидался монофонический PCM 48 кГц, 16 бит")
        x = np.frombuffer(wav.readframes(wav.getnframes()), dtype="<i2").astype(float) / 32768
    peak = np.max(np.abs(signal.resample_poly(x, 4, 1)))
    if not 0.01 < peak < 0.8:
        raise ValueError(f"{path.name}: проверьте уровень сигнала, пик {peak:.3f}")
    active = np.flatnonzero(np.abs(x) > peak * 0.01)
    if active[0] < RATE * 0.03 or len(x) - active[-1] < RATE * 0.06:
        raise ValueError(f"{path.name}: слишком мало тишины на краю")
    # Длинная пауза в WAV прежде скрывала фрагменты [к] и [т] длиной 13–17 мс.
    span_ms = (active[-1] - active[0] + 1) * 1000 / RATE
    if span_ms < 80:
        raise ValueError(f"{path.name}: слишком короткий сигнал ({span_ms:.1f} мс)")
    print(f"{path.name:28s} {span_ms:6.1f} мс   {20 * np.log10(peak):5.1f} дБ")


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--apk", type=Path)
    args = parser.parse_args()
    letters = "".join(row[0] for row in ALPHABET)
    if letters != "АБВГДЕЁЖЗИЙКЛМНОПРСТУФХЦЧШЩЪЫЬЭЮЯ":
        raise ValueError(f"Проверьте порядок букв: {letters}")
    keys = {row[1] for row in ALPHABET}
    if len(keys) != 33 or keys - SIGNS.keys() != PHONEMES.keys():
        raise ValueError("Нужны образцы всех букв, кроме Ъ и Ь")
    if (OUTPUT / "alphabet.txt").read_text(encoding="utf-8") != catalog():
        raise ValueError("Обновите каталог азбуки")
    for row in catalog().splitlines():
        letter, _, _, word, _, *extra = row.split("|")
        words = [word, *extra]
        if len(words) != 5 or len(set(words)) != 5 or any(letter not in w for w in words):
            raise ValueError(f"Для {letter} нужны пять разных слов с этой буквой")
    groups = {"sound": PHONEMES, "voice": LINES, "cue": COURSE_CONSONANTS,
              "fx": ("spark", "leaf", "lantern", "found", "mushroom", "apple", *PICKUPS)}
    expected = {f"{group}_{key}.wav" for group, keys in groups.items() for key in keys}
    expected.update(f"{name}.wav" for name, _ in reading_lines())
    difference = expected ^ {file.name for file in OUTPUT.glob("*.wav")}
    if difference:
        raise ValueError(f"Расхождение с каталогом: {sorted(difference)}")
    for name in sorted(expected):
        check(OUTPUT / name)
    river = {f"{key}.wav" for key in RIVER_LINES.keys() | GUIDES.keys()}
    difference = river ^ {file.name for file in RIVER_OUTPUT.glob("*.wav")}
    if difference:
        raise ValueError(f"Расхождение с каталогом приключения: {sorted(difference)}")
    for name in sorted(river):
        check(RIVER_OUTPUT / name)
    for key in COURSE_CONSONANTS:
        def pcm(group):
            with wave.open(str(OUTPUT / f"{group}_{key}.wav"), "rb") as wav:
                return wav.readframes(wav.getnframes())
        if pcm("cue") != pcm("sound") + bytes(2 * round(RATE * 0.065)) + pcm("read"):
            raise ValueError(f"Проверьте звук и слог для {key}")
    if args.apk:
        with ZipFile(args.apk) as apk:
            if apk.read("assets/letters/alphabet.txt") != (OUTPUT / "alphabet.txt").read_bytes():
                raise ValueError("Каталог в APK отличается от исходного")
            for directory, names in [(OUTPUT, expected), (RIVER_OUTPUT, river)]:
                for name in names:
                    entry = apk.getinfo(f"assets/{directory.name}/{name}")
                    if entry.compress_type != ZIP_STORED or apk.read(entry) != (directory / name).read_bytes():
                        raise ValueError(f"{name}: файл сжат или изменён в APK")
    print(f"Проверено записей: {len(expected) + len(river)}")


if __name__ == "__main__":
    main()
