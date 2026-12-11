#!/usr/bin/env python3
"""Подготавливает короткие русские реплики, звуки букв и лесные эффекты."""

import argparse
import ctypes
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
CONSONANTS = {"m": "m", "s": "s", "n": "n", "l": "l", "r": "ar", "k": "k", "t": "t"}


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


def steady_voiced(samples: np.ndarray) -> np.ndarray:
    # Снимаем спектр одного периода из середины фонемы. Осциллятор сохраняет её
    # тембр, а плавная огибающая даёт единственную атаку и единое окончание.
    voiced = active_audio(samples)
    center = len(voiced) // 2
    probe = voiced[center - RATE // 230:center + RATE // 230]
    periods = np.arange(RATE // 240, min(RATE // 80, len(voiced) - center - len(probe) // 2))
    origin = center - len(probe) // 2
    similarity = []
    for period in periods:
        window = voiced[origin + period:origin + period + len(probe)]
        norm = np.linalg.norm(probe) * np.linalg.norm(window)
        similarity.append(np.dot(probe, window) / max(norm, 1e-8))
    peaks, _ = signal.find_peaks(similarity)
    pitch = next((periods[index] for index in peaks if similarity[index] > 0.87),
                 periods[int(np.argmax(similarity))])
    cycle = voiced[center - pitch // 2:center - pitch // 2 + pitch]
    spectrum = 2 * np.fft.rfft(cycle) / pitch
    time = np.arange(round(RATE * 0.29)) / RATE
    frequency = RATE / pitch
    phase = 2 * np.pi * frequency * (1.025 * time - 0.10 * time * time)
    harmonics = np.arange(1, min(len(spectrum), int(8500 / frequency)))
    output = np.real(np.exp(1j * np.outer(phase, harmonics)) @ spectrum[harmonics])
    onset = np.sin(np.minimum(time / 0.030, 1) * np.pi / 2)
    release = np.sin(np.minimum((time[-1] - time) / 0.052, 1) * np.pi / 2)
    return output * onset * release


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
        if key in {"a", "o", "u"}:
            save(f"sound_{key}", samples, 0.16)


def synthesize_consonants() -> None:
    from espeakng_loader import get_data_path, load_library

    library = load_library()
    if library is None:
        raise RuntimeError("eSpeak NG недоступен")

    class PhonemeEvent(ctypes.Structure):
        _fields_ = [
            ("kind", ctypes.c_int), ("identifier", ctypes.c_uint), ("text_position", ctypes.c_int),
            ("length", ctypes.c_int), ("milliseconds", ctypes.c_int), ("sample", ctypes.c_int),
            ("user_data", ctypes.c_void_p), ("phoneme", ctypes.c_char * 8),
        ]

    callback_type = ctypes.CFUNCTYPE(
        ctypes.c_int, ctypes.POINTER(ctypes.c_short), ctypes.c_int, ctypes.POINTER(PhonemeEvent),
    )
    chunks = []
    phoneme_starts = []

    @callback_type
    def collect(data, count, events):
        if data and count:
            chunks.append(ctypes.string_at(data, count * 2))
        if events:
            index = 0
            while events[index].kind:
                event = events[index]
                if event.kind == 7:
                    phoneme_starts.append((event.phoneme, event.milliseconds))
                index += 1
        return 0

    library.espeak_Initialize.argtypes = [ctypes.c_int, ctypes.c_int, ctypes.c_char_p, ctypes.c_int]
    library.espeak_SetSynthCallback.argtypes = [callback_type]
    library.espeak_SetVoiceByName.argtypes = [ctypes.c_char_p]
    library.espeak_Synth.argtypes = [
        ctypes.c_char_p, ctypes.c_size_t, ctypes.c_uint, ctypes.c_int,
        ctypes.c_uint, ctypes.c_uint, ctypes.c_void_p, ctypes.c_void_p,
    ]
    rate = library.espeak_Initialize(2, 0, str(Path(get_data_path()).parent).encode(), 1)
    if rate <= 0 or library.espeak_SetVoiceByName(b"ru") != 0:
        raise RuntimeError("Русский голос eSpeak NG недоступен")
    library.espeak_SetSynthCallback(collect)
    try:
        for key, code in CONSONANTS.items():
            chunks.clear()
            phoneme_starts.clear()
            # Длительность формирует сам синтезатор. У смычных сохраняем один короткий импульс.
            library.espeak_SetParameter(1, 128 if key in {"k", "t", "r"} else 80, 0)
            phonemes = f"[[{code}]]".encode("ascii")
            result = library.espeak_Synth(phonemes, len(phonemes) + 1, 0, 1, 0, 0x101, None, None)
            if result != 0:
                raise RuntimeError(f"Ошибка синтеза eSpeak NG для {key}: {result}")
            library.espeak_Synchronize()
            raw = np.frombuffer(b"".join(chunks), dtype="<i2") / 32768
            if key == "r":
                # После гласного движок формирует трель без добавочного [ə].
                # Точная метка фонемы сохраняет только [р] из контекста «ар».
                onset = next((milliseconds for name, milliseconds in phoneme_starts if name == b"r"), None)
                if onset is None or onset <= 0:
                    raise ValueError(f"Движок не отметил начало [р]: {phoneme_starts}")
                raw = raw[round(rate * onset / 1000):]
            samples = resample(raw, rate)
            if key in {"m", "n", "l"}:
                samples = steady_voiced(samples)
            save(f"sound_{key}", samples, 0.16)
    finally:
        library.espeak_Terminate()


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
    parser.add_argument("--model", type=Path, help="Официальный v5_cis_base_nostress.jit")
    parser.add_argument("--consonants-only", action="store_true", help="Перегенерировать согласные и эффекты")
    args = parser.parse_args()
    if not args.consonants_only and args.model is None:
        parser.error("Укажите --model или --consonants-only")
    OUTPUT.mkdir(parents=True, exist_ok=True)
    if not args.consonants_only:
        synthesize_voice(args.model)
    synthesize_consonants()
    make_effects()
