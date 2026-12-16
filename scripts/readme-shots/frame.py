"""Frames three of the screenshots as one of the README's 1600x1000 images: the phones upright side
by side, the middle one raised, each on a soft halo of its own screen's most vivid colour, over a
light ground with a fine dot grid.

Usage: frame.py <out.jpg> <left.png> <middle.png> <right.png>
"""
import sys

import numpy as np
from PIL import Image, ImageDraw, ImageFilter

W, H = 1600, 1000
PHONE_H, GAP = 820, 70
TOPS = (150, 90, 150)


def ground():
    """A soft top-to-bottom light."""
    y = np.linspace(0, 1, H)[:, None, None]
    top, bottom = np.array([252.0, 252, 253]), np.array([244.0, 244, 247])
    pixels = (top * (1 - y) + bottom * y) * np.ones((1, W, 1))
    return Image.fromarray(pixels.astype("uint8")).convert("RGBA")


def dots(canvas):
    """A dot every 22 px, darkening whatever is under it a little, halos included."""
    pixels = np.asarray(canvas.convert("RGB")).astype(np.float32)
    rows, cols = np.mgrid[0:H, 0:W]
    grid = (rows % 22 < 2) & (cols % 22 < 2)
    pixels[grid] *= 0.93
    return Image.fromarray(pixels.astype("uint8")).convert("RGBA")


def vivid(path):
    """The screen's main colour: the commonest hue among its vivid pixels, so a blue sky and a
    yellow sun give blue, not the grey their mean would be."""
    small = Image.open(path).convert("RGB").resize((108, 240))
    rgb = np.asarray(small).reshape(-1, 3)
    hsv = np.asarray(small.convert("HSV")).reshape(-1, 3).astype(int)
    lively = (hsv[:, 1] > 90) & (hsv[:, 2] > 80)
    if not lively.any():
        return (190, 190, 200)
    bins = hsv[lively, 0] * 12 // 256
    chosen = rgb[lively][bins == np.bincount(bins, minlength=12).argmax()]
    mean = Image.new("RGB", (1, 1), tuple(int(v) for v in chosen.mean(axis=0)))
    hue, sat, _ = mean.convert("HSV").getpixel((0, 0))
    # As a glow, not a stain: always saturated and bright, whatever the screen's own shade.
    return Image.new("HSV", (1, 1), (hue, max(sat, 150), 235)).convert("RGB").getpixel((0, 0))


def halos(canvas, shots, places):
    """A wide, soft glow behind each phone, drawn and blurred at quarter size."""
    layer = Image.new("RGBA", (W // 4, H // 4), (0, 0, 0, 0))
    for path, (x, top, width) in zip(shots, places):
        glow = Image.new("RGBA", layer.size, (0, 0, 0, 0))
        box = ((x - 170) // 4, (top - 70) // 4, (x + width + 170) // 4, (top + PHONE_H + 160) // 4)
        ImageDraw.Draw(glow).ellipse(box, fill=vivid(path) + (165,))
        layer.alpha_composite(glow.filter(ImageFilter.GaussianBlur(24)))
    canvas.alpha_composite(layer.resize((W, H), Image.BICUBIC))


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
    places, x = [], (W - sum(b.width for b in bodies) - 2 * GAP) // 2
    for body, top in zip(bodies, TOPS):
        places.append((x, top, body.width))
        x += body.width + GAP
    halos(canvas, shots, places)
    canvas = dots(canvas)
    for body, (x, top, _) in zip(bodies, places):
        shadow(canvas, body, x, top)
        canvas.alpha_composite(body, (x, top))
    canvas.convert("RGB").save(out, quality=92)


if __name__ == "__main__":
    main(*sys.argv[1:])
