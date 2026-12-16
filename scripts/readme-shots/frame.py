"""Frames three of the screenshots as one of the README's 1600x1000 images: the phones upright side
by side, the middle one raised, on a light ground with a fine dot grid. The screens bring the
colour; the ground stays plain.

Usage: frame.py <out.jpg> <left.png> <middle.png> <right.png>
"""
import sys

import numpy as np
from PIL import Image, ImageDraw, ImageFilter

W, H = 1600, 1000
PHONE_H, GAP = 820, 70
TOPS = (150, 90, 150)


def ground():
    """A soft top-to-bottom light, and a dot every 24 px, barely darker than the ground."""
    y = np.linspace(0, 1, H)[:, None, None]
    top, bottom = np.array([252.0, 252, 253]), np.array([245.0, 245, 247])
    pixels = (top * (1 - y) + bottom * y) * np.ones((1, W, 1))
    rows, cols = np.mgrid[0:H, 0:W]
    pixels[(rows % 24 < 2) & (cols % 24 < 2)] -= 10
    return Image.fromarray(pixels.astype("uint8")).convert("RGBA")


def rounded(image, radius):
    mask = Image.new("L", image.size, 0)
    ImageDraw.Draw(mask).rounded_rectangle((0, 0, image.width - 1, image.height - 1), radius, fill=255)
    image = image.convert("RGBA")
    image.putalpha(mask)
    return image


def phone(path):
    """The screenshot in a thin dark body with a light hairline, as a phone seen from the front."""
    screen = Image.open(path).convert("RGB")
    screen = screen.resize((round(PHONE_H * screen.width / screen.height), PHONE_H), Image.LANCZOS)
    bezel, radius = 10, int(PHONE_H * 0.055)
    body = Image.new("RGBA", (screen.width + 2 * bezel, PHONE_H + 2 * bezel), (0, 0, 0, 0))
    draw = ImageDraw.Draw(body)
    draw.rounded_rectangle((0, 0, body.width - 1, body.height - 1), radius + bezel, fill=(24, 26, 28, 255))
    draw.rounded_rectangle((1, 1, body.width - 2, body.height - 2), radius + bezel - 1,
                           outline=(255, 255, 255, 200), width=2)
    body.alpha_composite(rounded(screen, radius), (bezel, bezel))
    return body


def shadow(canvas, body, x, y):
    """A soft shadow under the phone, blurred at quarter size."""
    pad = 84
    alpha = body.getchannel("A").point(lambda v: int(v * 0.18))
    spread = Image.new("L", (body.width + 2 * pad, body.height + 2 * pad), 0)
    spread.paste(alpha, (pad, pad))
    spread = spread.resize((spread.width // 4, spread.height // 4)).filter(ImageFilter.GaussianBlur(7))
    spread = spread.resize((body.width + 2 * pad, body.height + 2 * pad))
    dark = Image.new("RGBA", spread.size, (0, 0, 0, 255))
    dark.putalpha(spread)
    canvas.alpha_composite(dark, (x - pad, y - pad + 30))


def main(out, *shots):
    canvas = ground()
    bodies = [phone(path) for path in shots]
    x = (W - sum(b.width for b in bodies) - 2 * GAP) // 2
    for body, top in zip(bodies, TOPS):
        shadow(canvas, body, x, top)
        canvas.alpha_composite(body, (x, top))
        x += body.width + GAP
    canvas.convert("RGB").save(out, quality=92)


if __name__ == "__main__":
    main(*sys.argv[1:])
