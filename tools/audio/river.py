"""Озвучка путешествия. Используем тот же голос, что в азбуке."""
import argparse
from pathlib import Path
import wave

import numpy as np

from generate import ROOT, OUTPUT as LETTERS, master, padded, save, stretch, voice_renderer

OUTPUT = ROOT / "feature/blending/src/main/assets/river"

LINES = {
    "assemble": "Посл+ушай сл+ог. Доб+авь б+укву в пуст+ое ок+ошко.",
    "assemble_next": "Собер+и сл+ог.",
    "assemble_done": "Ур+а! Мы собр+али все п+ять слог+ов!",
    "welcome": "Помог+и мне перейт+и ч+ерез руч+ей! Снач+ала познак+омимся с б+уквами.",
    "meet": "Сл+ушай и повтор+яй.",
    "find": "Найд+и +эту б+укву.",
    "again": "Попр+обуй ещё раз!",
    "good": "В+ерно! Ид+ём д+альше.",
    "great": "Зд+орово!",
    "step": "Ур+а! Ещё шаж+ок!",
    "lit": "Смотр+и! Фон+арик загор+елся!",
    "tread": "Шаг за ш+агом!",
    "near": "Б+ерег уж+е близк+о!",
    "right": "Т+очно!",
    "clever": "Вот это д+а!",
    "keep": "Всё получ+ается!",
    "bridge": "Провед+и п+альчиком по дор+ожке. Прочит+аем вм+есте!",
    "together": "Чит+аем вм+есте. Нажм+и на светлячк+а.",
    "your_turn": "Прочит+ай сл+ог. Пот+ом нажм+и на стр+елку.",
    "pair": "Нажм+и на +оба дин+амика. Пот+ом в+ыбери г+алочкой.",
    "word": "Прочит+ай сл+ово. Пот+ом нажм+и на стр+елку.",
    "vowel": "Посмотр+и на б+укву. Произнес+и зв+ук. Нажм+и на стр+елку.",
    "sounds": "Посл+ушай +оба зв+ука. Отм+еть г+алочкой н+ужный.",
    "pause": "Мы прошл+и ещё ч+асть пут+и. М+ожем отдохн+уть!",
    "picture": "Выбер+и карт+инку к сл+ову.",
    "end_k": "Дочит+аем до конц+а. Нажм+и на светлячк+а.",
    "mak_done": "Мы посад+или кр+асный м+ак!",
    "sok_done": "Как+ой вк+усный с+ок!",
    "som_done": "А в+от и с+ом! Пом+ашем ем+у!",
    "finish": "Мы перешл+и ч+ерез руч+ей! Все фон+арики гор+ят. Спас+ибо теб+е!",
    "so": "С+о.",
    "su": "С+у.",
    "sok": "С+ок.",
    "som": "С+ом.",
}


# Пары времён в мс до и после растяжения. Границы подобраны для данных дублей.
GUIDES = {
    "guide_ma": (LETTERS / "read_m.wav", [(110, 110), (196, 446), (253, 503), (360, 730), (590, 960)]),
    "guide_so": (OUTPUT / "so.wav", [(110, 110), (196, 446), (253, 503), (360, 730), (590, 960)]),
    "guide_mak": (LETTERS / "word_m.wav", [(110, 110), (170, 420), (230, 480), (320, 690), (456, 816)]),
}


def guided_sample(path, points):
    with wave.open(str(path)) as clip:
        x = np.frombuffer(clip.readframes(clip.getnframes()), dtype="<i2").astype(np.float64) / 32767
    return stretch(x, points)


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--model", type=Path, required=True)
    args = parser.parse_args()
    render = voice_renderer(args.model)
    OUTPUT.mkdir(parents=True, exist_ok=True)
    for name, line in LINES.items():
        save(name, padded(master(render(line), 0.14, 12)), OUTPUT)
    for name, (source, times) in GUIDES.items():
        save(name, guided_sample(source, times), OUTPUT)
