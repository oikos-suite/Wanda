"""Frames three of the screenshots as one of the README's 1600x1000 images, on the suite's banner
ground (as Agro's scripts/promo/banner.py): a deep tone with film grain, faint concentric arcs
rising from below, the name as a ribbon along the top and bottom edges, and Oikos scalloped shapes,
two solid behind the phones and two of frosted glass beside them, never over a screen. Each image
has its own tone and its own shapes, placed at random but the same every run for the same output
name. The phones stand upright side by side, the middle one raised. Run from the repository root.
Needs Pillow.

Usage: frame.py <out.jpg> <left.png> <middle.png> <right.png> [tone]   tone: one of TONES
"""
import math
import os
import random
import sys

from PIL import Image, ImageChops, ImageDraw, ImageFilter, ImageFont

W, H = 1600, 1000
FONT = "app/src/main/res/font/google_sans_flex.ttf"

# base: the ground; glow: a soft light in its upper right; light: arcs, ribbon and shapes.
TONES = {
    "green": dict(base=(0, 98, 84), glow=(18, 142, 120), light=(78, 226, 192)),
    "blue": dict(base=(14, 56, 118), glow=(36, 94, 168), light=(116, 176, 248)),
    "violet": dict(base=(60, 36, 118), glow=(94, 64, 168), light=(192, 164, 255)),
    "amber": dict(base=(118, 58, 8), glow=(168, 94, 22), light=(255, 192, 112)),
    "rose": dict(base=(116, 26, 62), glow=(162, 50, 94), light=(255, 152, 188)),
}


def ground(tone):
    canvas = Image.new("RGBA", (W, H), tone["base"] + (255,))
    glow = Image.new("RGBA", (W // 4, H // 4), (0, 0, 0, 0))
    ImageDraw.Draw(glow).ellipse((W // 4 * 0.45, -H // 4 * 0.5, W // 4 * 1.3, H // 4 * 0.75), fill=tone["glow"] + (200,))
    canvas.alpha_composite(glow.filter(ImageFilter.GaussianBlur(40)).resize((W, H), Image.BICUBIC))
    return canvas


def arcs(canvas, tone):
    """Rings every 72 px around a point below the bottom edge, like sound spreading upwards."""
    layer = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    draw = ImageDraw.Draw(layer)
    cx, cy = W * 0.5, H * 1.3
    for r in range(380, 2000, 72):
        draw.ellipse((cx - r, cy - r, cx + r, cy + r), outline=tone["light"] + (60,), width=3)
    canvas.alpha_composite(layer.filter(ImageFilter.GaussianBlur(1.0)))


def ribbon(canvas, tone, word):
    """The name in spaced capitals along the top and bottom edges, the bottom row offset."""
    layer = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    draw = ImageDraw.Draw(layer)
    font = ImageFont.truetype(FONT, 19)
    font.set_variation_by_axes([650, 65])
    text = f"{word.upper()}   •   " * 40
    for y, x in ((20, -60), (H - 42, -160)):
        for char in text:
            draw.text((x, y), char, font=font, fill=tone["light"] + (88,))
            x += font.getlength(char) + 3
            if x > W:
                break
    canvas.alpha_composite(layer)


def scallop(size, lobes, depth, turn):
    """An Oikos scalloped shape as a mask: a circle whose edge swells into `lobes` soft bumps."""
    big = size * 4
    mask = Image.new("L", (big, big), 0)
    points = []
    for i in range(720):
        t = 2 * math.pi * i / 720
        r = big / 2 * (1 - depth) * (1 + depth * math.cos(lobes * (t + turn)))
        points.append((big / 2 + r * math.cos(t), big / 2 + r * math.sin(t)))
    ImageDraw.Draw(mask).polygon(points, fill=255)
    return mask.resize((size, size), Image.LANCZOS)


def shape(canvas, tone, box, lobes, depth, turn):
    """A solid shape in the light tone, set behind the phones. It may run off the canvas."""
    x, y, size = box
    mask = scallop(size, lobes, depth, turn).point(lambda v: v * 150 // 255).filter(ImageFilter.GaussianBlur(2))
    full = Image.new("L", (W, H), 0)
    full.paste(mask, (x, y))
    layer = Image.new("RGBA", (W, H), tone["light"] + (0,))
    layer.putalpha(full)
    canvas.alpha_composite(layer)


def glass(canvas, tone, box, lobes, depth, turn):
    """A frosted-glass shape over the ground: blurred, tinted, with a faint bright rim."""
    x, y, size = box
    mask = Image.new("L", (W, H), 0)
    mask.paste(scallop(size, lobes, depth, turn), (x, y))
    frosted = canvas.resize((W // 2, H // 2)).filter(ImageFilter.GaussianBlur(8)).resize((W, H))
    frosted.alpha_composite(Image.new("RGBA", (W, H), tone["light"] + (90,)))
    frosted.putalpha(mask.filter(ImageFilter.GaussianBlur(1.2)))
    canvas.alpha_composite(frosted)
    rim = Image.new("RGBA", (W, H), (255, 255, 255, 0))
    rim.putalpha(ImageChops.subtract(mask, mask.filter(ImageFilter.MinFilter(5))).point(lambda v: v * 70 // 255))
    canvas.alpha_composite(rim)


def overlaps(box, rects, margin):
    x, y, size = box
    return any(x < r[2] + margin and x + size > r[0] - margin and y < r[3] + margin and y + size > r[1] - margin
               for r in rects)


def free(box, rects):
    """How much of a shape's square is on the canvas and not behind a phone, from 0 to 1."""
    x, y, size = box
    points = [(x + size * (i + 0.5) / 12, y + size * (j + 0.5) / 12) for i in range(12) for j in range(12)]
    seen = [(px, py) for px, py in points if 0 <= px < W and 0 <= py < H
            and not any(r[0] <= px < r[2] and r[1] <= py < r[3] for r in rects)]
    return len(seen) / len(points)


def square(box):
    return box[0], box[1], box[0] + box[2], box[1] + box[2]


def layout(rng, phones):
    """Two solid shapes behind the phones, one on each half, and two glass shapes clear of every phone.

    A solid shape may hide partly behind a phone but stays mostly in view; a glass one sits only on
    the ground, so it never covers a screen, and tries to overlap a solid one, where the frost shows.
    """
    solid = []
    for half in (0, 1):
        for _ in range(4000):
            size = rng.randint(200, 320)
            box = (rng.randint(-size // 3, W - size * 2 // 3), rng.randint(-size // 3, H - size * 2 // 3), size)
            centre = box[0] + size / 2
            if (centre < W / 2) == (half == 0) and free(box, phones) >= 0.5:
                solid.append(box)
                break
    clear = []
    for attempt in range(6000):
        if len(clear) == 2:
            break
        size = rng.randint(120, 190)
        box = (rng.randint(-size // 3, W - size * 2 // 3), rng.randint(-size // 3, H - size * 2 // 3), size)
        if overlaps(box, phones, 16) or free(box, []) < 0.55 or overlaps(box, [square(c) for c in clear], 40):
            continue
        if attempt < 3000 and not overlaps(box, [square(b) for b in solid], -40):
            continue
        clear.append(box)
    return solid, clear


def grain(canvas, sigma=11):
    """Film grain: grey noise added around zero to every channel."""
    noise = Image.effect_noise((W, H), sigma)
    grey = Image.merge("RGB", (noise, noise, noise))
    return ImageChops.add(canvas.convert("RGB"), grey, 1.0, -128).convert("RGBA")


PHONE_H, GAP = 780, 70
TOPS = (170, 110, 170)


def rounded(image, radius):
    mask = Image.new("L", image.size, 0)
    ImageDraw.Draw(mask).rounded_rectangle((0, 0, image.width - 1, image.height - 1), radius, fill=255)
    image = image.convert("RGBA")
    image.putalpha(mask)
    return image


def phone(path):
    """The screenshot in a thin dark body with a faint light hairline, as a phone seen from the front."""
    screen = Image.open(path).convert("RGB")
    screen = screen.resize((round(PHONE_H * screen.width / screen.height), PHONE_H), Image.LANCZOS)
    bezel, radius = 10, int(PHONE_H * 0.055)
    body = Image.new("RGBA", (screen.width + 2 * bezel, PHONE_H + 2 * bezel), (0, 0, 0, 0))
    draw = ImageDraw.Draw(body)
    draw.rounded_rectangle((0, 0, body.width - 1, body.height - 1), radius + bezel, fill=(18, 18, 22, 255))
    draw.rounded_rectangle((1, 1, body.width - 2, body.height - 2), radius + bezel - 1,
                           outline=(255, 255, 255, 90), width=2)
    body.alpha_composite(rounded(screen, radius), (bezel, bezel))
    return body


def place(canvas, body, x, y, tone):
    """Sets a phone down at (x, y) with a deep, soft shadow under it, blurred at quarter size."""
    pad = 84
    alpha = body.getchannel("A").point(lambda v: int(v * 0.4))
    spread = Image.new("L", (body.width + 2 * pad, body.height + 2 * pad), 0)
    spread.paste(alpha, (pad, pad))
    spread = spread.resize((spread.width // 4, spread.height // 4)).filter(ImageFilter.GaussianBlur(9))
    spread = spread.resize((body.width + 2 * pad, body.height + 2 * pad))
    dark = Image.new("RGBA", spread.size, tuple(c // 7 for c in tone["base"]) + (255,))
    dark.putalpha(spread)
    canvas.alpha_composite(dark, (x - pad, y - pad + 26))
    canvas.alpha_composite(body, (x, y))


def main(out, left, middle, right, tone_name="green"):
    tone = TONES[tone_name]
    rng = random.Random(os.path.basename(out))
    bodies = [phone(path) for path in (left, middle, right)]
    x = (W - sum(b.width for b in bodies) - 2 * GAP) // 2
    spots = []
    for body, top in zip(bodies, TOPS):
        spots.append((x, top))
        x += body.width + GAP
    rects = [(x, y, x + b.width, y + b.height) for (x, y), b in zip(spots, bodies)]
    solid, clear = layout(rng, rects)

    canvas = ground(tone)
    arcs(canvas, tone)
    ribbon(canvas, tone, "Wanda")
    for box in solid:
        shape(canvas, tone, box, lobes=rng.choice((6, 8, 9, 10)), depth=rng.uniform(0.07, 0.12), turn=rng.random())
    canvas = grain(canvas)
    for body, (x, y) in zip(bodies, spots):
        place(canvas, body, x, y, tone)
    for box in clear:
        glass(canvas, tone, box, lobes=rng.choice((9, 12)), depth=rng.uniform(0.05, 0.08), turn=rng.random())
    canvas.convert("RGB").save(out, quality=92)


if __name__ == "__main__":
    main(*sys.argv[1:])
