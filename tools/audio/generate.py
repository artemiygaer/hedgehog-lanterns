#!/usr/bin/env python3
"""Подготавливает фонемы, русские реплики, названия букв и лесные эффекты."""

import argparse
import hashlib
from pathlib import Path
import wave

import numpy as np
from scipy import signal

from alphabet import COURSE_CONSONANTS, catalog, reading_lines
from prepare_phonemes import PHONEMES, PRESENCE, RELEASES


ROOT = Path(__file__).resolve().parents[2]
OUTPUT = ROOT / "feature/letters/src/main/assets/letters"
RATE = 48000
MODEL_SHA256 = "d7d361caf78b8480bcd65a0c367af665a2bf6f06c8507306e3781dc7c6ce781b"

# Ударения передаются в модель явно. Одно действие занимает одну короткую фразу.
LINES = {
    "map_river": "Пойд+ём ч+ерез руч+ей! Выбир+ай дор+ожку и нажим+ай на зел+ёную стр+елку.",
    "route_six": "Шесть б+укв. И ср+азу на м+остик!",
    "route_all": "Все б+уквы. А пот+ом на м+остик!",
    "basket": "Нажм+и на под+арок для +ёжика!",
    "home_welcome": "Прив+ет! Нажм+и на д+омик. Зажж+ём огоньк+и!",
    "home_start": "Провод+и мен+я дом+ой! Зажж+ём п+ять огоньк+ов!",
    "home_meet": "Посмотр+и на б+укву. Сл+ушай и повтор+яй.",
    "home_find": "Найд+и б+укву.",
    "home_show": "Покаж+и мне б+укву.",
    "home_again": "Ой! Н+ужно нач+ать снач+ала. Попр+обуем ещё раз?",
    "home_retry": "Дав+ай начн+ём зан+ово! Нажм+и на кр+углую стр+елку.",
    "home_fly": "В+ерно! Провед+и светлячк+а к д+омику!",
    "home_pair": "Зд+орово! Два огоньк+а!",
    "home_trio": "Ур+а! Уж+е тр+и!",
    "home_near": "Чет+ыре! Ещё од+ин, и мы д+ома!",
    "home_cheer": "Ур+а! Мы д+ома! Дай п+ять!",
    "home_high_five": "Дай п+ять! Мы спр+авились!",
    "home_one": "П+ервый огон+ёк!",
    "home_two": "Ещё светляч+ок!",
    "home_three": "К+ак светл+о!",
    "home_four": "Д+омик уж+е бл+изко!",
    "home_end": "Мы д+ома! Все п+ять огоньк+ов гор+ят!",
    "intro": "Косн+ись б+уквы. Сл+ушай и повтор+яй.",
    "arrow": "А теп+ерь нажм+и на зел+ёную стр+елку.",
    "find_letter": "Посл+ушай. Где б+уква?",
    "find_sound": "Посл+ушай зв+уки. Выбер+и н+ужный г+алочкой.",
    "guide_letter": "Теп+ерь нажм+и на б+укву.",
    "guide_sound": "Нажм+и на дин+амик. Пот+ом на г+алочку под н+им.",
    "hint": "Посмотр+и, чт+о подсв+ечено.",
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
    "found_mushroom": "В+от и гриб+очек! Смотр+и, как ск+ачет!",
    "invite_apple": "В+от +это д+а! Возьм+и +яблоко!",
    "found_apple": "+Яблоко на иг+олках! Нес+у дом+ой!",
    "invite_firefly_2": "Ой, огон+ёк! Пойм+ай ег+о!",
    "invite_firefly_3": "В+идишь светлячк+а? Косн+ись ег+о!",
    "found_firefly_2": "Он танц+ует!",
    "found_firefly_3": "Лет+и со мн+ой, друж+ок!",
    "invite_leaf_2": "Лист+очек! Подбер+и ег+о!",
    "invite_leaf_3": "Косн+ись листк+а. Полет+им!",
    "found_leaf_2": "Как кр+ужится лист+ок!",
    "found_leaf_3": "Шурш+ит на сп+инке!",
    "invite_lantern_2": "Дав+ай зажж+ём фон+арик!",
    "invite_lantern_3": "Нажм+и на фон+арик!",
    "found_lantern_2": "Как светл+о!",
    "found_lantern_3": "Теп+ерь в+идно троп+инку!",
    "invite_mushroom_2": "Как+ой гриб+ок! Бер+ём?",
    "invite_mushroom_3": "Полож+и гриб+ок мне на сп+инку!",
    "found_mushroom_2": "Оп! Ус+елся!",
    "found_mushroom_3": "Кр+епко держ+ись, гриб+ок!",
    "invite_apple_2": "В+ижу +яблоко! Подбер+и ег+о!",
    "invite_apple_3": "Косн+ись +яблока!",
    "found_apple_2": "Как п+ахнет л+етом!",
    "found_apple_3": "Угощ+у друз+ей!",
    "lantern_2": "Ещё од+ин огон+ёк на троп+инке!",
    "lantern_3": "Мы спр+авились! Фон+арик гор+ит!",
}

SPEAKER = 37  # ru_oksana во всех записях


def ms(value: int) -> int:
    return round(RATE * value / 1000)


def master(samples: np.ndarray, level: float, fade: int = 8) -> np.ndarray:
    # Нормализация по громким участкам без тишины. Проверяем пики с 4-кратной
    # передискретизацией и оставляем запас без нелинейного ограничения.
    x = samples.astype(np.float64)
    if not np.isfinite(x).all() or np.max(np.abs(x)) < 0.0001:
        raise ValueError("Нет корректного сигнала")
    x = signal.sosfiltfilt(signal.butter(2, 65, "highpass", fs=RATE, output="sos"), x)
    for edge, length in ((x, fade), (x[::-1], fade)):
        count = min(ms(length), len(x) // 4)
        edge[:count] *= np.sin(np.linspace(0, np.pi / 2, count)) ** 2

    block = ms(20)
    frames = x[:len(x) // block * block].reshape(-1, block)
    energy = np.sqrt(np.mean(frames ** 2, axis=1))
    rms = np.quantile(energy[energy > energy.max() * 0.04], 0.75)
    peak = np.max(np.abs(signal.resample_poly(x, 4, 1)))
    x *= min(level / rms, 0.76 / peak)
    return x


def padded(x: np.ndarray) -> np.ndarray:
    # Поля защищают атаку согласной и дают паузу перед следующим клипом.
    return np.pad(x, (ms(50), ms(95)))


def stretch(x, points):
    """WSOLA. Растягиваем согласный без повтора атаки и изменения высоты голоса."""
    src, dst = np.array([(0, 0), *points], dtype=int).T
    hop = ms(12)
    fade = np.sin(np.linspace(0, np.pi / 2, hop)) ** 2
    tail = ms(dst[-1])
    assert tail % hop == 0 and ms(src[-1]) + 2 * hop < len(x)
    y = np.zeros(len(x) + tail - ms(src[-1]))
    y[:hop] = x[:hop]
    for i in range(0, tail, hop):
        p = round(np.interp(i, dst * ms(1), src * ms(1)))
        delta = min(ms(7), p) if p != i else 0
        windows = np.lib.stride_tricks.sliding_window_view(x[p-delta:p+delta+hop], hop)
        match = np.einsum("ij,j->i", windows, y[i:i+hop]) / np.sqrt(np.einsum("ij,ij->i", windows, windows) + 1e-9)
        j = p - delta + match.argmax()
        y[i:i+hop] += (x[j:j+hop] - y[i:i+hop]) * fade
        y[i+hop:i+2*hop] = x[j+hop:j+2*hop]
    y[tail:] = x[ms(src[-1]):]
    return y

def make_sound(key, render):
    line, start, end, level, fade = PHONEMES[key]
    take = render(line)
    if end is not None and ms(end) > len(take):
        raise ValueError(f"Изменилась длительность дубля {key}")
    part = take[ms(start):ms(end) if end is not None else None]
    x = master(part, level, fade)
    if key in RELEASES:
        source, offset, position, gain = RELEASES[key]
        tail = master(render(source)[ms(offset):ms(offset + 116)], 0.064, 5)
        i = ms(position)
        x = np.pad(x, (0, i + len(tail) - len(x)))
        x[i:] += tail * gain
    if key in PRESENCE:
        high = signal.butter(2, 400, "highpass", fs=RATE, output="sos")
        x += (PRESENCE[key] - 1) * signal.sosfiltfilt(high, x)
        x *= min(1.0, 0.76 / np.max(np.abs(signal.resample_poly(x, 4, 1))))
    if key == "n":
        return stretch(padded(x), [(78, 78), (132, 324), (180, 372)])
    return padded(x)


def save(name: str, x: np.ndarray, output: Path = OUTPUT) -> None:
    pcm = np.rint(x * 32767).astype("<i2")
    with wave.open(str(output / f"{name}.wav"), "wb") as file:
        file.setparams((1, 2, RATE, 0, "NONE", "not compressed"))
        file.writeframes(pcm.tobytes())
    print(f"{name}: {len(pcm) / RATE:.2f} с")


def voice_renderer(path: Path):
    import torch

    with path.open("rb") as model_file:
        if hashlib.file_digest(model_file, "sha256").hexdigest() != MODEL_SHA256:
            raise ValueError("Файл Silero не совпадает с версией из документации")

    torch.set_num_threads(3)
    model = torch.jit.load(str(path), map_location="cpu").eval()
    # Алфавит и индексы взяты из официального примера v5_cis_base_jit.
    symbols = "|||!'+,-.:;?hабвгдежзийклмнопрстуфхцчшщъыьэюяёєіїјўґғҕҗҙқҝҡңҥҫүұҳҷҹһӑӗәӝӟӣӥӧөӯӱӳӵӏ—… "
    alphabet = {character: index for index, character in enumerate(symbols)}

    def render(line: str) -> np.ndarray:
        # Каждый дубль воспроизводим независимо от порядка записей в каталоге.
        torch.manual_seed(12)
        ids = torch.tensor([[2, *(alphabet[c] for c in line.lower()), 1]])
        with torch.inference_mode():
            x = model(ids, torch.tensor([SPEAKER])).reshape(-1).cpu().numpy()
        peak = np.max(np.abs(x))
        if not np.isfinite(peak) or peak < 0.0001:
            raise ValueError(f"Ошибка синтеза: {line}")
        audible = np.flatnonzero(np.abs(x) > peak * 0.0075)
        return x[max(0, audible[0] - ms(29)):audible[-1] + ms(65)]

    return render


def synthesize_voice(path: Path) -> None:
    render = voice_renderer(path)
    sounds = {}
    for key in PHONEMES:
        sounds[key] = make_sound(key, render)
        save(f"sound_{key}", sounds[key])

    for name, line in reading_lines():
        take = render(line)
        # Убираем выдох после конечного [л] в паре с разделительным знаком.
        if name in ("read_hard", "word_hard"):
            take = take[:ms(436 if name == "read_hard" else 595)]
        clip = padded(master(take, 0.14, 26 if name in ("read_hard", "word_hard") else 14))
        save(name, clip)
        key = name.removeprefix("read_")
        if key in COURSE_CONSONANTS:
            save(f"cue_{key}", np.concatenate((sounds[key], np.zeros(ms(65)), clip)))

    for key, line in LINES.items():
        save(f"voice_{key}", padded(master(render(line), 0.14, 12)))
    (OUTPUT / "alphabet.txt").write_text(catalog(), encoding="utf-8", newline="\n")


# Время акцентов совпадает с полётом и приземлением находки.
PICKUPS = {
    "glide": ((0, 784), (.14, 988), (.29, 1175), (.46, 1568), (.65, 1319)),
    "rustle": ((.05, 659), (.30, 523), (.57, 784)),
    "light": ((0, 392), (.24, 587), (.55, 784), (.61, 988), (.66, 1175)),
    "bounce": ((0, 294), (.39, 440), (.62, 587), (.79, 740)),
    "roll": ((0, 523), (.12, 440), (.28, 392), (.56, 330), (.67, 659)),
}


def pickup_sound(name: str) -> np.ndarray:
    t = np.arange(ms(1090)) / RATE
    mix = np.zeros_like(t)
    if name == "rustle":
        noise = np.random.default_rng(42).standard_normal(len(t))
        leaves = signal.sosfilt(signal.butter(2, (1200, 5400), "bandpass", fs=RATE, output="sos"), noise)
        mix += .34 * leaves * (np.exp(-((t-.18)/.12)**2) + np.exp(-((t-.5)/.14)**2))
    for offset, hz in PICKUPS[name]:
        age = np.maximum(0, t-offset)
        attack = np.sin(np.minimum(1, age/.009)*np.pi/2)**2
        decay = {"light": 7, "bounce": 19, "roll": 15}.get(name, 12)
        bend = {"bounce": -.28, "roll": .16}.get(name, 0)
        phase = 2*np.pi*hz*(age + bend*.044*(1-np.exp(-age/.044)))
        for ratio, gain in ((1, 1), (2.01, .18), (3.4, .08)):
            mix += gain * attack * np.exp(-age*decay*ratio**.55)*np.sin(phase*ratio)
    return padded(master(mix, .045, 38))


def make_effects() -> None:
    for name in PICKUPS:
        save(f"fx_{name}", pickup_sound(name))
    arrangements = {
        "spark": ((0, 659.25, 16), (0.08, 880, 14), (0.16, 1046.5, 12)),
        "leaf": ((0, 392, 13), (0.11, 523.25, 12), (0.22, 659.25, 10)),
        "lantern": ((0, 523.25, 9), (0.10, 659.25, 9), (0.20, 783.99, 8)),
        "found": ((0, 783.99, 22), (0.07, 1046.5, 18)),
        "mushroom": ((0, 329.63, 24), (0.11, 523.25, 16), (0.24, 698.46, 11)),
        "apple": ((0, 523.25, 16), (0.08, 698.46, 21), (0.16, 587.33, 17), (0.26, 880, 14)),
    }
    for name, notes in arrangements.items():
        time = np.arange(round(RATE * (notes[-1][0] + 0.31))) / RATE
        samples = np.zeros_like(time)
        for offset, hz, decay in notes:
            age = np.maximum(0, time - offset)
            attack = np.sin(np.minimum(1, age / 0.016) * np.pi / 2) ** 2
            # Мягкий деревянный перезвон с более короткими обертонами.
            for partial, gain in ((1.0, 1.0), (2.0, 0.14), (3.0, 0.035)):
                envelope = attack * np.exp(-age * decay * partial ** 0.6)
                samples += gain * envelope * np.sin(2 * np.pi * partial * hz * age)
        save(f"fx_{name}", padded(master(samples, 0.05, 18)))


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--model", type=Path, required=True, help="Официальный v5_cis_base_nostress.jit")
    args = parser.parse_args()
    OUTPUT.mkdir(parents=True, exist_ok=True)
    synthesize_voice(args.model)
    make_effects()
