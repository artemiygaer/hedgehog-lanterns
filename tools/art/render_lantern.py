#!/usr/bin/env python3
"""Рендер двух состояний фонарика с Forma. Требуются Node.js и Pillow."""

import os
from pathlib import Path
import subprocess
import tempfile

from PIL import Image, ImageChops


ROOT = Path(__file__).resolve().parents[2]
SOURCE = Path(__file__).with_name("lantern.forma")
OUTPUT = ROOT / "core/design/src/main/res/drawable-nodpi"
PALETTES = {
    "on": ("(1.0,0.69,0.22)", "(0.94,0.32,0.06)", "(0.79,0.44,0.18)"),
    "off": ("(0.22,0.37,0.34)", "(0.0,0.0,0.0)", "(0.32,0.43,0.34)"),
}


def lantern_mask(image: Image.Image) -> Image.Image:
    # В тёплом рендере латунь и стекло отделяются от холодного пола студии.
    # Геометрия и ракурс совпадают, поэтому одну маску можно применить к обоим кадрам.
    red, green, blue = image.convert("RGB").split()
    warmth = ImageChops.darker(ImageChops.subtract(red, green), ImageChops.subtract(red, blue))
    return warmth.point(lambda value: min(255, max(0, (value - 7) * 28)))


def main() -> None:
    OUTPUT.mkdir(parents=True, exist_ok=True)
    launcher = "npx.cmd" if os.name == "nt" else "npx"
    with tempfile.TemporaryDirectory() as work:
        temporary = Path(work)
        images = {}
        for state, (glass, glow, frame) in PALETTES.items():
            script = temporary / (state + ".forma")
            script.write_text(
                SOURCE.read_text(encoding="utf-8").replace("GLASS", glass)
                .replace("GLOW", glow).replace("FRAME", frame),
                encoding="utf-8",
            )
            preview = temporary / (state + ".png")
            subprocess.run(
                [launcher, "--yes", "forma-3d@0.4.5", "render", "--scene", "--view",
                 "iso", "--size", "512", "--out", str(preview), str(script)],
                check=True,
            )
            with Image.open(preview) as image:
                images[state] = image.convert("RGBA")
        mask = lantern_mask(images["on"])
        bounds = mask.getbbox()
        if bounds is None:
            raise RuntimeError("Forma вернула пустой рисунок")
        for state, image in images.items():
            image.putalpha(mask)
            sprite = image.crop(bounds)
            sprite.thumbnail((232, 232), Image.Resampling.LANCZOS)
            canvas = Image.new("RGBA", (256, 256))
            canvas.alpha_composite(sprite, ((256 - sprite.width) // 2, (256 - sprite.height) // 2))
            canvas.save(OUTPUT / ("lantern_" + state + ".png"), optimize=True)


if __name__ == "__main__":
    main()
