"""Flame sprites for breath/spell bolts (WyvernBoltRenderer and DuskBoltRenderer).

Writes a 4-frame strip (4 x 32x32) per bolt: a ragged flame puff with a hot core. Fully transparent pixels
stay black so the same sprite works alpha-blended (entityTranslucentEmissive) and additive (eyes glow halo).
Run from the repo root:  python tools/textures/fire_bolts.py
"""
import math
import random
from pathlib import Path

from PIL import Image

OUT = Path("src/main/resources/assets/projectzero/textures/entity")
N, S = 4, 32

# heat 0..1 -> colour ramps (outer edge first)
RAMPS = {
    "wyvern_fire": [(0.00, (90, 14, 4)), (0.25, (196, 44, 8)), (0.50, (246, 112, 18)),
                    (0.72, (255, 190, 54)), (0.90, (255, 240, 170)), (1.00, (255, 255, 236))],
    "dusk_bolt": [(0.00, (34, 8, 52)), (0.25, (88, 24, 128)), (0.50, (150, 62, 210)),
                  (0.72, (204, 130, 246)), (0.90, (240, 214, 255)), (1.00, (255, 250, 255))],
}


def ramp(stops, t):
    t = max(0.0, min(1.0, t))
    for (a, ca), (b, cb) in zip(stops, stops[1:]):
        if t <= b:
            k = (t - a) / (b - a)
            return tuple(round(ca[i] + (cb[i] - ca[i]) * k) for i in range(3))
    return stops[-1][1]


def frame(stops, seed):
    rnd = random.Random(seed)
    # angular flame lobes: a few sine harmonics with random phase
    harm = [(rnd.randint(3, 4), rnd.uniform(0, 6.28), 0.12), (rnd.randint(5, 7), rnd.uniform(0, 6.28), 0.08),
            (rnd.randint(9, 11), rnd.uniform(0, 6.28), 0.05)]
    im = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    px = im.load()
    c = (S - 1) / 2
    for y in range(S):
        for x in range(S):
            dx, dy = (x - c) / c, (y - c) / c
            r = math.hypot(dx, dy)
            a = math.atan2(dy, dx)
            edge = 0.78 + sum(amp * math.sin(k * a + ph) for k, ph, amp in harm)
            heat = 1.0 - r / edge
            heat += rnd.uniform(-0.05, 0.05)
            if heat <= 0.02:
                continue
            col = ramp(stops, heat * 1.25)
            alpha = min(255, round(255 * min(1.0, heat * 3.2)))
            px[x, y] = (*col, alpha)
    return im


def main():
    OUT.mkdir(parents=True, exist_ok=True)
    for name, stops in RAMPS.items():
        strip = Image.new("RGBA", (S * N, S), (0, 0, 0, 0))
        for i in range(N):
            strip.paste(frame(stops, 7100 + i * 31 + len(name)), (i * S, 0))
        strip.save(OUT / f"{name}.png")
        print("wrote", name)


if __name__ == "__main__":
    main()
