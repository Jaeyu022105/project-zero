"""Impact frames for big hits (owner, 2026-12-06): four black-and-white manga-burst frames.

Our own drawing: radial speed lines bursting from a clear centre, stepped on a 2-px grid so they stay
pixel-art friendly. The client stretches them over the screen at about 28% opacity for 3-4 frames on
ultimates and full-charge finishers (toggle: magic.impactFrames).
  0: white field, thick black spikes        1: inverted (black field, white spikes)
  2: white field, thin long spikes          3: sparse spikes, fading out
Run: python tools/textures/impact_frames.py
"""
import math
import os
import random

from PIL import Image, ImageDraw

OUT = os.path.join(os.path.dirname(__file__), "..", "..", "src", "main", "resources", "assets", "projectzero",
                   "textures", "gui", "magic")
W, H = 320, 180


def frame(seed, invert, count, thick, reach, field_alpha):
    rnd = random.Random(seed)
    bg = (0, 0, 0) if invert else (255, 255, 255)
    fg = (255, 255, 255) if invert else (0, 0, 0)
    im = Image.new("RGBA", (W, H), bg + (field_alpha,))
    d = ImageDraw.Draw(im)
    cx, cy = W / 2, H / 2
    for i in range(count):
        a = (i + rnd.random() * 0.8) / count * math.tau
        inner = rnd.uniform(0.18, 0.42) * reach
        outer = 1.4 * max(W, H)
        w = rnd.uniform(0.5, 1.0) * thick
        ca, sa = math.cos(a), math.sin(a)
        px, py = -sa, ca
        tip = (cx + ca * inner, cy + sa * inner * 0.6)
        half = w * outer * 0.5
        b1 = (cx + ca * outer + px * half, cy + sa * outer + py * half)
        b2 = (cx + ca * outer - px * half, cy + sa * outer - py * half)
        d.polygon([tip, b1, b2], fill=fg + (255,))
    # A clear centre so the hit itself stays visible.
    r = reach * 0.16
    d.ellipse([cx - r * 1.6, cy - r, cx + r * 1.6, cy + r], fill=bg + (0,))
    # Step to a 2-px grid: crisp, blocky edges.
    small = im.resize((W // 2, H // 2), Image.BOX)
    px = small.load()
    for y in range(small.height):
        for x in range(small.width):
            r, g, b, a = px[x, y]
            v = 255 if (r + g + b) / 3 >= 128 else 0
            px[x, y] = (v, v, v, a if a < 8 or a > 247 else (255 if a >= 128 else 0) if field_alpha == 255 else a)
    return small.resize((W, H), Image.NEAREST)


if __name__ == "__main__":
    os.makedirs(OUT, exist_ok=True)
    specs = [(3, False, 46, 0.09, H, 255), (5, True, 40, 0.08, H, 255), (8, False, 64, 0.04, H * 1.2, 255),
             (13, False, 28, 0.03, H * 1.5, 140)]
    for i, s in enumerate(specs):
        path = os.path.join(OUT, f"impact_frame_{i}.png")
        frame(*s).save(path)
        print("wrote", os.path.normpath(path))
