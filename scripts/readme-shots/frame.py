"""Frames three of the screenshots as the README's 1600x1000 images: the middle phone upright and in
front, the two others tilted out behind it, on a soft colour blob over a dark ground.

Usage: frame.py <out.jpg> <#rrggbb> <left.png> <middle.png> <right.png>"""
import sys
from PIL import Image, ImageDraw, ImageFilter

W, H, BG = 1600, 1000, (20, 20, 26)

def phone(shot, h):
    s = Image.open(shot).convert("RGB")
    w = round(h * s.width / s.height)
    s = s.resize((w, h), Image.LANCZOS)
    b, r = 14, 58
    body = Image.new("RGBA", (w + 2 * b, h + 2 * b), (0, 0, 0, 0))
    d = ImageDraw.Draw(body)
    d.rounded_rectangle((0, 0, w + 2 * b - 1, h + 2 * b - 1), r, fill=(38, 38, 44, 255))
    d.rounded_rectangle((3, 3, w + 2 * b - 4, h + 2 * b - 4), r - 3, fill=(12, 12, 14, 255))
    mask = Image.new("L", (w, h), 0)
    ImageDraw.Draw(mask).rounded_rectangle((0, 0, w - 1, h - 1), r - b, fill=255)
    body.paste(s, (b, b), mask)
    return body

def place(canvas, ph, cx, cy, angle):
    ph = ph.rotate(angle, resample=Image.BICUBIC, expand=True)
    a = ph.getchannel("A").point(lambda v: int(v * 0.55))
    a = a.resize((ph.width // 4, ph.height // 4)).filter(ImageFilter.GaussianBlur(6))
    pad = 40
    big = Image.new("L", (a.width + 2 * pad // 4 * 2, a.height + 2 * pad // 4 * 2), 0)
    big.paste(a, (pad // 4 * 2, pad // 4 * 2))
    big = big.filter(ImageFilter.GaussianBlur(6)).resize((big.width * 4, big.height * 4))
    shadow = Image.new("RGBA", big.size, (0, 0, 0, 255))
    shadow.putalpha(big)
    x, y = cx - ph.width // 2, cy - ph.height // 2
    canvas.alpha_composite(shadow, (x + 10 - pad // 4 * 8, y + 24 - pad // 4 * 8))
    canvas.alpha_composite(ph, (x, y))

def main(out, color, left, center, right):
    c = Image.new("RGBA", (W, H), BG + (255,))
    rgb = tuple(int(color[i:i + 2], 16) for i in (1, 3, 5))
    blob = Image.new("RGBA", (W // 4, H // 4), (0, 0, 0, 0))
    ImageDraw.Draw(blob).ellipse((W // 4 * 0.12, H // 4 * 0.08, W // 4 * 0.94, H // 4 * 1.12), fill=rgb + (255,))
    c.alpha_composite(blob.filter(ImageFilter.GaussianBlur(1.5)).resize((W, H), Image.LANCZOS))
    place(c, phone(left, 800), 360, 560, 9)
    place(c, phone(right, 800), 1240, 560, -9)
    place(c, phone(center, 860), 800, 520, 0)
    c.convert("RGB").save(out, quality=88)

main(*sys.argv[1:])
