#!/usr/bin/env python3
"""Выделяет десять фонем из записей МФА. Поддерживает локальный кэш исходников."""

import argparse
from dataclasses import dataclass
import hashlib
import io
from pathlib import Path
from urllib.request import Request, urlopen
import wave

import numpy as np
from scipy import signal
import soundfile

from generate import OUTPUT, RATE, resample


@dataclass(frozen=True)
class Recording:
    url: str
    sha256: str
    start: float
    end: float


COMMONS = "https://upload.wikimedia.org/wikipedia/commons/"
FREESOUND = "https://cdn.freesound.org/previews/640/"
RECORDINGS = {
    "a": Recording(COMMONS + "5/50/Open_central_unrounded_vowel.ogg",
                   "b3605147629e685b66cef62127fef196f708a159a6fbed1fd05e9ec37f66bd9c", 0.220, 0.620),
    "o": Recording(COMMONS + "8/84/Close-mid_back_rounded_vowel.ogg",
                   "cef0c5c4b905afac7d4405b6838ca310d4035a05e6731cb113e349b29ed23c26", 0.060, 0.349),
    "u": Recording(COMMONS + "5/5d/Close_back_rounded_vowel.ogg",
                   "3597a60cbf5197882365d58a4251db925f9f6855ba8c612e870817cb9eab8bac", 0.040, 0.600),
    "m": Recording(FREESOUND + "640382_14110264-hq.mp3",
                   "a079b83bf56f6431abaa3273359ad7932d2a52ff1c476b02fe714d51ad1bef33", 1.590, 1.837),
    "s": Recording(FREESOUND + "640416_14110264-hq.mp3",
                   "445e2802f61c2389d424ba4d0b6ee294d1d3f755db4064b06828cca0a437f850", 0.023, 0.253),
    "n": Recording(COMMONS + "e/eb/Voiced_Dental_Nasal.ogg",
                   "1b660fd658d665be412dd268a412337f10537eec7ad692670717535a71d2523d", 0.850, 1.095),
    "l": Recording(COMMONS + "d/d3/Velarized_alveolar_lateral_approximant.ogg",
                   "596f6aebc3cc82a99b3fe9d3acd18c2f60a44e9e292fe9463f5e3020de4a873a", 1.420, 1.633),
    "r": Recording(FREESOUND + "640409_14110264-hq.mp3",
                   "4091b2c936f32fae3e3659646d8cd098f73b86a06e4143750e1115df335b54a3", 1.248, 1.405),
    "k": Recording(FREESOUND + "640378_14110264-hq.mp3",
                   "749ad0574574c0d076060acec724cc9eed7eaa32edad6c20001ba0866312a9a4", 1.331, 1.348),
    "t": Recording(FREESOUND + "640415_14110264-hq.mp3",
                   "32ae2aa2c25970c2f78f7f5fe3c065c83c3637a1187f590c6d9c03e1fa032e19", 1.452, 1.465),
}


def confirmed_bytes(recording: Recording, cache: Path) -> bytes:
    path = cache / recording.url.rsplit("/", 1)[-1]
    if path.exists():
        data = path.read_bytes()
    else:
        request = Request(recording.url, headers={"User-Agent": "HedgehogLanterns/0.3.1 (public domain IPA audio)"})
        with urlopen(request, timeout=30) as response:
            data = response.read()
    if hashlib.sha256(data).hexdigest() != recording.sha256:
        raise ValueError(f"Контрольная сумма исходной записи изменилась: {recording.url}")
    if not path.exists():
        path.write_bytes(data)
    return data


def prepare(key: str, recording: Recording, cache: Path) -> None:
    source, rate = soundfile.read(io.BytesIO(confirmed_bytes(recording, cache)), always_2d=True)
    excerpt = source[round(recording.start * rate):round(recording.end * rate)].mean(axis=1)
    samples = resample(excerpt, rate)
    stop = key in {"k", "t"}
    # У взрывных оставляем раскрытие смычки. Фильтр убирает низкочастотный фон.
    cutoff = 240 if stop else 65
    samples = signal.sosfiltfilt(signal.butter(2, cutoff, btype="high", fs=RATE, output="sos"), samples)
    onset = 0.001 if stop else 0.014
    release = 0.002 if stop else 0.021
    for boundary, duration in ((samples, onset), (samples[::-1], release)):
        count = round(RATE * duration)
        boundary[:count] *= np.sin(np.linspace(0, np.pi / 2, count)) ** 2
    rms = float(np.sqrt(np.mean(samples ** 2)))
    peak = float(np.max(np.abs(samples)))
    gain = 0.74 / peak if stop else min(0.13 / rms, 0.8 / peak)
    samples = np.pad(samples * gain, (round(RATE * 0.024), round(RATE * 0.096)))
    with wave.open(str(OUTPUT / f"sound_{key}.wav"), "wb") as target:
        target.setparams((1, 2, RATE, 0, "NONE", "not compressed"))
        target.writeframes(np.rint(samples * 32767).astype("<i2").tobytes())
    print(f"{key}: {recording.end - recording.start:.3f} с звучания")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--cache", type=Path, default=Path(".supergoal/phoneme-sources"))
    args = parser.parse_args()
    args.cache.mkdir(parents=True, exist_ok=True)
    OUTPUT.mkdir(parents=True, exist_ok=True)
    for key, recording in RECORDINGS.items():
        prepare(key, recording, args.cache)
