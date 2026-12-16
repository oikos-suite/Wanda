"""Frames three of the screenshots as one of the README's 1600x1000 images, on the suite's banner
ground (the same as Agro's scripts/promo/banner.py): Wanda's green, deepened, with film grain,
faint concentric arcs rising from below, the name as a ribbon along the top and bottom edges, and
Oikos scalloped shapes, two solid behind the phones and two as frosted glass over them. The phones
stand upright side by side, the middle one raised. Run from the repository root. Needs Pillow.

Usage: frame.py <out.jpg> <left.png> <middle.png> <right.png>
"""
import math
import sys

from PIL import Image, ImageChops, ImageDraw, ImageFilter, ImageFont

W, H = 1600, 1000
FONT = "app/src/main/res/font/google_sans_flex.ttf"

# base: the ground; glow: a soft light in its upper right; light: arcs, ribbon and shapes.
WANDA = dict(base=(0, 98, 84), glow=(18, 142, 120), light=(78, 226, 192))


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


def shape(canvas, tone, x, y, size, lobes, depth, turn):
    """A solid shape in the light tone, set behind the devices."""
    mask = scallop(size, lobes, depth, turn).point(lambda v: v * 150 // 255).filter(ImageFilter.GaussianBlur(2))
    layer = Image.new("RGBA", (size, size), tone["light"] + (0,))
    layer.putalpha(mask)
    canvas.alpha_composite(layer, (x, y))


def glass(canvas, tone, x, y, size, lobes, depth, turn):
    """A frosted-glass shape over whatever is under it: blurred, tinted, with a faint bright rim."""
    mask = scallop(size, lobes, depth, turn)
    under = canvas.crop((x, y, x + size, y + size)).filter(ImageFilter.GaussianBlur(16))
    under.alpha_composite(Image.new("RGBA", (size, size), tone["light"] + (90,)))
    under.putalpha(mask.filter(ImageFilter.GaussianBlur(1.2)))
    canvas.alpha_composite(under, (x, y))
    rim = Image.new("RGBA", (size, size), (255, 255, 255, 0))
    rim.putalpha(ImageChops.subtract(mask, mask.filter(ImageFilter.MinFilter(5))).point(lambda v: v * 70 // 255))
    canvas.alpha_composite(rim, (x, y))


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


def place(canvas, body, x, y):
    """Sets a phone down at (x, y) with a deep, soft shadow under it, blurred at quarter size."""
    pad = 84
    alpha = body.getchannel("A").point(lambda v: int(v * 0.4))
    spread = Image.new("L", (body.width + 2 * pad, body.height + 2 * pad), 0)
    spread.paste(alpha, (pad, pad))
    spread = spread.resize((spread.width // 4, spread.height // 4)).filter(ImageFilter.GaussianBlur(9))
    spread = spread.resize((body.width + 2 * pad, body.height + 2 * pad))
    dark = Image.new("RGBA", spread.size, (2, 14, 12, 255))
    dark.putalpha(spread)
    canvas.alpha_composite(dark, (x - pad, y - pad + 26))
    canvas.alpha_composite(body, (x, y))


def main(out, *shots):
    tone = WANDA
    canvas = ground(tone)
    arcs(canvas, tone)
    ribbon(canvas, tone, "Wanda")
    shape(canvas, tone, 40, 60, 260, lobes=9, depth=0.08, turn=0.2)
    shape(canvas, tone, 1360, 640, 300, lobes=6, depth=0.12, turn=0.5)
    canvas = grain(canvas)
    bodies = [phone(path) for path in shots]
    x = (W - sum(b.width for b in bodies) - 2 * GAP) // 2
    lefts = []
    for body, top in zip(bodies, TOPS):
        place(canvas, body, x, top)
        lefts.append(x)
        x += body.width + GAP
    glass(canvas, tone, lefts[0] + bodies[0].width - 90, 120, 170, lobes=12, depth=0.06, turn=0.1)
    glass(canvas, tone, lefts[2] - 80, 800, 190, lobes=9, depth=0.08, turn=0.3)
    canvas.convert("RGB").save(out, quality=92)


if __name__ == "__main__":
    main(*sys.argv[1:])
