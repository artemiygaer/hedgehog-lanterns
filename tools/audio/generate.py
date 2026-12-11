#!/usr/bin/env python3
"""Подготавливает русские реплики, названия букв и лесные эффекты."""

import argparse
import hashlib
import math
from pathlib import Path
import wave

import numpy as np
from scipy import signal


ROOT = Path(__file__).resolve().parents[2]
OUTPUT = ROOT / "feature/letters/src/main/assets/letters"
RATE = 24000
MODEL_SHA256 = "d7d361caf78b8480bcd65a0c367af665a2bf6f06c8507306e3781dc7c6ce781b"

# Ударения передаются в модель явно. Одно действие занимает одну короткую фразу.
LINES = {
    "intro": "Косн+ись б+уквы. Сл+ышишь зв+ук?",
    "find_letter": "Лов+и зв+ук! Где ег+о б+уква?",
    "find_sound": "Посл+ушай вари+анты. Выбер+и зв+ук г+алочкой.",
    "guide_letter": "Теп+ерь нажм+и на б+укву.",
    "guide_sound": "Снач+ала нажм+и дин+амик. Пот+ом г+алочку под н+ужным зв+уком.",
    "hint": "Посмотр+и на ж+ёлтую к+арточку.",
    "welcome": "Прив+ет! Я +ёжик. Пойд+ём зажиг+ать фон+арики?",
    "greeting": "Прив+ет! Я тут! Позов+и мен+я, +если н+ужна подск+азка.",
    "lantern": "Ур+а! Мы зажгл+и фон+арик!",
    "invite_firefly": "Ур+а! Пойм+ай светлячк+а!",
    "invite_leaf": "Ух т+ы! Л+истик! Подним+и ег+о!",
    "invite_lantern": "Т+очно! Зажг+и фон+арик!",
    "found_firefly": "Светляч+ок теп+ерь со мн+ой!",
    "found_leaf": "Л+истик на иг+олках! Щек+отно!",
    "found_lantern": "Свет+и, фон+арик!",
    "invite_mushroom": "Зд+орово! Подбер+и гриб+очек!",
    "found_mushroom": "Гриб+очек со мн+ой! Смотр+и, как ск+ачет!",
    "invite_apple": "Вот +это д+а! Возьм+и +яблоко!",
    "found_apple": "+Яблоко на иг+олках! Вот так нош+у!",
}
NAMES = {
    "a": "+А.", "o": "+О.", "u": "+У.", "m": "+Эм.", "s": "+Эс.",
    "n": "+Эн.", "l": "+Эль.", "r": "+Эр.", "k": "К+а.", "t": "Т+э.",
}


def resample(samples: np.ndarray, sample_rate: int) -> np.ndarray:
    factor = math.gcd(RATE, sample_rate)
    if sample_rate == RATE:
        return samples.astype(np.float64)
    return signal.resample_poly(samples, RATE // factor, sample_rate // factor)


def active_audio(samples: np.ndarray) -> np.ndarray:
    # При тихих согласных сохраняем края реплики и убираем только длинную тишину.
    peak = float(np.max(np.abs(samples)))
    if peak < 0.001:
        raise ValueError("Фонограмма слишком тихая")
    audible = np.flatnonzero(np.abs(samples) > max(0.0004, peak * 0.014))
    margin = RATE // 120
    return samples[max(0, audible[0] - margin):audible[-1] + margin + 1]


def save(name: str, samples: np.ndarray, level: float, ceiling: float = 0.86) -> None:
    active = active_audio(samples).copy()
    frame = RATE // 120
    energy = [float(np.sqrt(np.mean(chunk * chunk))) for chunk in
              (active[i:i + frame] for i in range(0, len(active), frame))]
    rms = max(float(np.quantile(energy, 0.78)), 0.001)
    peak = float(np.max(np.abs(active)))
    active *= min(level / rms, ceiling / peak)
    fade = min(RATE // 330, len(active) // 8)
    ramp = np.linspace(0.0, 1.0, fade)
    active[:fade] *= ramp
    active[-fade:] *= ramp[::-1]
    # Небольшие поля нужны для мгновенного повтора и смены клипов на Android.
    active = np.pad(active, (RATE // 50, RATE // 14))
    pcm = np.rint(active * 32767).astype("<i2")
    with wave.open(str(OUTPUT / f"{name}.wav"), "wb") as file:
        file.setparams((1, 2, RATE, 0, "NONE", "not compressed"))
        file.writeframes(pcm.tobytes())
    print(f"{name}: {len(pcm) / RATE:.2f} с")


def synthesize_voice(path: Path) -> None:
    import torch

    with path.open("rb") as model_file:
        if hashlib.file_digest(model_file, "sha256").hexdigest() != MODEL_SHA256:
            raise ValueError("Файл Silero не совпадает с версией из документации")

    torch.set_num_threads(3)
    torch.manual_seed(12)
    model = torch.jit.load(str(path), map_location="cpu").eval()
    # Алфавит и индексы взяты из официального примера v5_cis_base_jit.
    symbols = "|||!'+,-.:;?hабвгдежзийклмнопрстуфхцчшщъыьэюяёєіїјўґғҕҗҙқҝҡңҥҫүұҳҷҹһӑӗәӝӟӣӥӧөӯӱӳӵӏ—… "
    alphabet = {character: index for index, character in enumerate(symbols)}
    character_voice = torch.tensor([44])  # ru_vika
    teaching_voice = torch.tensor([22])  # ru_alexandr

    def render(line: str, speaker, rate: int = 48000) -> np.ndarray:
        ids = torch.tensor([[2, *(alphabet[character] for character in line.lower()), 1]])
        with torch.inference_mode():
            samples = model(ids, speaker).reshape(-1).cpu().numpy()
            return resample(samples, rate)

    for key, line in LINES.items():
        save(f"voice_{key}", render(line, character_voice, rate=49920), 0.15)
    for key, line in NAMES.items():
        samples = render(line, teaching_voice)
        save(f"name_{key}", samples, 0.15)


def make_effects() -> None:
    arrangements = {
        "spark": ((0, 659.25, 16), (0.08, 880, 14), (0.16, 1046.5, 12)),
        "leaf": ((0, 392, 13), (0.11, 523.25, 12), (0.22, 659.25, 10)),
        "lantern": ((0, 523.25, 9), (0.10, 659.25, 9), (0.20, 783.99, 8)),
        "found": ((0, 783.99, 22), (0.07, 1046.5, 18)),
        "mushroom": ((0, 329.63, 24), (0.11, 523.25, 16), (0.24, 698.46, 11)),
        "apple": ((0, 523.25, 16), (0.08, 698.46, 21), (0.16, 587.33, 17), (0.26, 880, 14)),
    }
    time = np.arange(round(RATE * 0.55)) / RATE
    for name, notes in arrangements.items():
        samples = np.zeros_like(time)
        for offset, hz, decay in notes:
            age = np.maximum(0, time - offset)
            envelope = np.minimum(1, age * 160) * np.exp(-age * decay)
            samples += envelope * (np.sin(2 * np.pi * hz * age) + 0.12 * np.sin(4 * np.pi * hz * age))
        save(f"fx_{name}", samples, 0.075, 0.48)


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--model", type=Path, required=True, help="Официальный v5_cis_base_nostress.jit")
    args = parser.parse_args()
    OUTPUT.mkdir(parents=True, exist_ok=True)
    synthesize_voice(args.model)
    make_effects()
