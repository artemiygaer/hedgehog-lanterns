#!/usr/bin/env python3
"""Выравнивает утверждённые ракурсы ёжика по высоте и по линии лап."""

import argparse
from pathlib import Path

import numpy as np
from PIL import Image, ImageChops
from scipy import ndimage


ROOT = Path(__file__).resolve().parents[2]
OUTPUT = ROOT / "core/design/src/main/res/drawable-nodpi"
FRAME = (720, 600)


def frame(image: Image.Image) -> Image.Image:
    image = image.convert("RGBA")
    alpha = image.getchannel("A")
    islands, _ = ndimage.label(np.asarray(alpha) >= 92)
    sizes = np.bincount(islands.ravel())
    sizes[0] = 0
    if not sizes.max():
        raise ValueError("Кадр должен содержать рисунок с альфа-каналом")
    silhouette = ndimage.maximum_filter(islands == sizes.argmax(), size=19)
    mask = ImageChops.multiply(alpha, Image.fromarray(silhouette.astype(np.uint8) * 255))
    image.putalpha(mask)
    crop = image.crop(mask.getbbox())
    crop.thumbnail((684, 562), Image.Resampling.LANCZOS)
    canvas = Image.new("RGBA", FRAME)
    canvas.alpha_composite(crop, ((FRAME[0] - crop.width) // 2, 580 - crop.height))
    return canvas


def save(name, image):
    frame(image).save(OUTPUT / f"hedgehog_{name}.webp", quality=94, method=6, exact=True)


def cells(image: Image.Image, columns: int, rows: int):
    for row in range(rows):
        for column in range(columns):
            yield image.crop((
                image.width * column // columns, image.height * row // rows,
                image.width * (column + 1) // columns, image.height * (row + 1) // rows,
            ))


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    for key in ("side", "turning", "front", "poses", "front-poses", "eyes"):
        parser.add_argument("--" + key, type=Path, required=True)
    args = parser.parse_args()
    OUTPUT.mkdir(parents=True, exist_ok=True)
    for name in ("side", "turning", "front"):
        with Image.open(getattr(args, name)) as image:
            save(name, image)
    with Image.open(args.poses) as image:
        for name, pose in zip(("blink", "talk", "wave", "run"), cells(image, 2, 2)):
            save(name, pose)
    with Image.open(args.front_poses) as image:
        for name, pose in zip(("front_talk", "front_wave"), cells(image, 2, 1)):
            save(name, pose)
    with Image.open(args.eyes) as image:
        for name, pose in zip(("front_blink", "look_left", "look_right", "wink"), cells(image, 2, 2)):
            save(name, pose)


if __name__ == "__main__":
    main()
