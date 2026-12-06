#!/usr/bin/env python3
"""Подготавливает локальные записи голоса, фонем и звука награды."""

from array import array
import ctypes
import io
import math
from pathlib import Path
import wave

from espeakng_loader import get_data_path, load_library
from rhvoice_wrapper import TTS


ROOT = Path(__file__).resolve().parents[2]
OUTPUT = ROOT / "feature/letters/src/main/assets/letters"

VOICE = {
    "intro": "Нажми на букву, чтобы послушать звук.",
    "find_letter": "Послушай звук. Покажи нужную букву.",
    "find_sound": "Посмотри на букву. Послушай варианты. Нажми галочку под нужным звуком.",
    "hint": "Вот подсказка. Выбери выделенный вариант.",
    "good": "Получилось!",
    "lantern": "Ура! Фонарик зажёгся. Жёлтая кнопка вернёт тебя на тропу.",
    "welcome": "Привет! Помоги ёжику зажечь фонарики. Нажми жёлтую кнопку с треугольником.",
}

# Ключ, название печатной буквы, код изолированной фонемы eSpeak NG.
LETTERS = {
    "a": ("а", "a"),
    "o": ("о", "o"),
    "u": ("у", "u"),
    "m": ("эм", "m"),
    "s": ("эс", "s"),
    "n": ("эн", "n"),
    "l": ("эль", "l"),
    "r": ("эр", "r"),
    "k": ("ка", "k"),
    "t": ("тэ", "t"),
}


def hold_sound(samples: array, rate: int, duration: float) -> array:
    target = round(rate * duration)
    if len(samples) >= target:
        return samples

    # Продлеваем устойчивый участок, плавно смешивая соседние копии.
    # Короткие взрывные [к] и [т] сюда не передаются.
    margin = len(samples) // 5
    middle = samples[margin:len(samples) - margin]
    if len(middle) < 4:
        return samples
    overlap = max(1, min(rate // 240, len(middle) // 4))
    result = samples[:len(samples) - margin]
    while len(result) + margin < target:
        for i in range(overlap):
            ratio = (i + 1) / (overlap + 1)
            result[-overlap + i] = round(result[-overlap + i] * (1 - ratio) + middle[i] * ratio)
        result.extend(middle[overlap:])
    result.extend(samples[len(samples) - margin:])
    return result


def save(name: str, rate: int, samples: array, hold: float = 0.0) -> None:
    peak = max(abs(value) for value in samples)
    if peak < 60:
        raise ValueError(f"{name}: фонограмма слишком тихая")
    threshold = max(40, peak // 55)
    first = next(i for i, value in enumerate(samples) if abs(value) >= threshold)
    last = next(i for i in range(len(samples) - 1, -1, -1) if abs(samples[i]) >= threshold)
    active = samples[max(0, first - rate // 100): min(len(samples), last + rate // 100)]
    if hold:
        active = hold_sound(active, rate, hold)
    target_peak = 19000 if name.startswith("sound_") else 21000
    scaled = array("h", (round(value * target_peak / peak) for value in active))
    result = array("h", [0]) * (rate // 14) + scaled + array("h", [0]) * (rate // 8)
    with wave.open(str(OUTPUT / f"{name}.wav"), "wb") as file:
        file.setparams((1, 2, rate, 0, "NONE", "not compressed"))
        file.writeframes(result.tobytes())
    print(f"{name}: {len(result) / rate:.2f} с")


def synthesize_phonemes() -> None:
    library = load_library()
    if library is None:
        raise RuntimeError("eSpeak NG недоступен")

    callback_type = ctypes.CFUNCTYPE(
        ctypes.c_int, ctypes.POINTER(ctypes.c_short), ctypes.c_int, ctypes.c_void_p
    )
    samples = array("h")

    @callback_type
    def collect(data, count, _events):
        if data and count:
            samples.frombytes(ctypes.string_at(data, count * 2))
        return 0

    library.espeak_Initialize.argtypes = [ctypes.c_int, ctypes.c_int, ctypes.c_char_p, ctypes.c_int]
    library.espeak_SetSynthCallback.argtypes = [callback_type]
    library.espeak_SetVoiceByName.argtypes = [ctypes.c_char_p]
    library.espeak_Synth.argtypes = [
        ctypes.c_char_p, ctypes.c_size_t, ctypes.c_uint, ctypes.c_int,
        ctypes.c_uint, ctypes.c_uint, ctypes.c_void_p, ctypes.c_void_p,
    ]
    rate = library.espeak_Initialize(2, 0, str(Path(get_data_path()).parent).encode(), 0)
    if rate <= 0 or library.espeak_SetVoiceByName(b"ru") != 0:
        raise RuntimeError("Русский голос eSpeak NG недоступен")
    library.espeak_SetSynthCallback(collect)
    library.espeak_SetParameter(1, 135, 0)
    try:
        for key, (_name, code) in LETTERS.items():
            del samples[:]
            phonemes = f"[[{code}]]".encode("ascii")
            flags = 0x100 | 1
            result = library.espeak_Synth(phonemes, len(phonemes) + 1, 0, 1, 0, flags, None, None)
            if result != 0:
                raise RuntimeError(f"Ошибка синтеза eSpeak NG для {key}: {result}")
            library.espeak_Synchronize()
            duration = 0.0 if key in {"k", "t", "r"} else 0.22
            save(f"sound_{key}", rate, samples, hold=duration)
    finally:
        library.espeak_Terminate()


def synthesize_speech() -> None:
    speaker = TTS(threads=1, quiet=True)
    voice = next((name for name in speaker.voice_profiles if name.lower() == "aleksandr-hq"), None)
    try:
        if voice is None:
            raise RuntimeError("Установите именно RHVoice Aleksandr-hq из проекта RHVoice/aleksandr-hq-rus")
        for name, line in {**{f"voice_{key}": text for key, text in VOICE.items()},
                           **{f"name_{key}": name for key, (name, _code) in LETTERS.items()}}.items():
            recording = speaker.get(line, voice=voice, format_="wav", sets={"relative_rate": 0.92})
            with wave.open(io.BytesIO(recording), "rb") as file:
                if file.getnchannels() != 1 or file.getsampwidth() != 2:
                    raise ValueError("Ожидалась монофоническая 16-битная запись")
                samples = array("h")
                samples.frombytes(file.readframes(file.getnframes()))
                save(name, file.getframerate(), samples)
    finally:
        speaker.join()


def make_reward() -> None:
    rate = 22050
    samples = array("h")
    for i in range(int(rate * 0.58)):
        time = i / rate
        value = 0.0
        for offset, hz in ((0.0, 554.37), (0.105, 659.25), (0.205, 830.61)):
            age = time - offset
            if age >= 0:
                envelope = min(1.0, age * 160) * math.exp(-11 * age)
                value += envelope * (math.sin(2 * math.pi * hz * age) + 0.13 * math.sin(4 * math.pi * hz * age))
        samples.append(round(4000 * value))
    save("reward", rate, samples)


if __name__ == "__main__":
    OUTPUT.mkdir(parents=True, exist_ok=True)
    synthesize_phonemes()
    synthesize_speech()
    make_reward()
