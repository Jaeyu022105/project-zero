"""The guards' pea whistle, made from scratch: three takes (one long blast, short-long, short-short-long).

Writes assets/projectzero/sounds/guard/whistle_{0,1,2}.ogg (mono, so the game places them in the world).
Needs numpy and ffmpeg. Run:  python tools/sounds/guard_whistle.py
"""
import subprocess
from pathlib import Path

import numpy as np

RATE = 44100
OUT = Path("src/main/resources/assets/projectzero/sounds/guard")
rng = np.random.default_rng(11)


def band(x, lo, hi):
    f = np.fft.rfft(x)
    w = np.fft.rfftfreq(len(x), 1 / RATE)
    f[(w < lo) | (w > hi)] = 0
    return np.fft.irfft(f, len(x))


def blow(sec, pea=34.0):
    """Two close tones chopped by the rattling pea, over a breath of air."""
    n = int(sec * RATE)
    t = np.arange(n) / RATE
    end = sec - t
    rattle = np.sin(2 * np.pi * np.cumsum(pea * (1 + 0.12 * np.sin(2 * np.pi * 3.1 * t) + 0.25 * np.exp(-t / 0.05))) / RATE)
    press = 1 - 0.14 * np.exp(-t / 0.018) - 0.05 * np.clip(1 - end / 0.06, 0, 1)
    out = np.zeros(n)
    for f, g in ((2480.0, 1.0), (2690.0, 0.75)):
        ph = 2 * np.pi * np.cumsum(f * press * (1 + 0.018 * rattle)) / RATE
        out += g * (np.sin(ph) + 0.16 * np.sin(2 * ph) + 0.05 * np.sin(3 * ph))
    out *= 0.62 + 0.38 * rattle
    out += 0.35 * band(rng.standard_normal(n), 1800, 7000) * (0.6 + 0.8 * np.exp(-t / 0.03))
    return out * np.clip(t / 0.012, 0, 1) * np.clip(end / 0.05, 0, 1) ** 1.4


def gap(sec):
    return np.zeros(int(sec * RATE))


def echo(x):
    out = np.concatenate([x, gap(0.4)])
    for d, g in ((0.061, 0.16), (0.137, 0.10), (0.229, 0.06)):
        k = int(d * RATE)
        out[k:k + len(x)] += x * g
    return out


def main():
    OUT.mkdir(parents=True, exist_ok=True)
    takes = ([blow(0.75)], [blow(0.16), gap(0.07), blow(0.62, 37)], [blow(0.13), gap(0.06), blow(0.13), gap(0.06), blow(0.5, 32)])
    for i, parts in enumerate(takes):
        x = echo(np.concatenate(parts))
        pcm = (x / np.abs(x).max() * 0.6 * 32767).astype("<i2").tobytes()
        subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-f", "s16le", "-ar", str(RATE), "-ac", "1", "-i", "-",
                        "-c:a", "libvorbis", "-q:a", "4", str(OUT / f"whistle_{i}.ogg")], input=pcm, check=True)
        print(i, round(len(x) / RATE, 2), "s")


if __name__ == "__main__":
    main()
