"""The trains' voices, made from scratch: a two-tone electric train horn and a three-note steam whistle.

Writes assets/projectzero/sounds/train/{horn,whistle}.ogg (mono, so the game places them in the world).
Needs numpy and ffmpeg. Run:  python tools/sounds/train_horns.py
"""
import subprocess
from pathlib import Path

import numpy as np

RATE = 44100
OUT = Path("src/main/resources/assets/projectzero/sounds/train")
rng = np.random.default_rng(7)


def envelope(n, up, down):
    t = np.arange(n) / RATE
    end = n / RATE
    return np.clip(t / up, 0, 1) ** 0.7 * np.clip((end - t) / down, 0, 1) ** 1.6


def band(x, lo, hi):
    f = np.fft.rfft(x)
    w = np.fft.rfftfreq(len(x), 1 / RATE)
    f[(w < lo) | (w > hi)] = 0
    return np.fft.irfft(f, len(x))


def echo(x, tail=0.7):
    out = np.concatenate([x, np.zeros(int(tail * RATE))])
    for d, g in ((0.083, 0.22), (0.171, 0.14), (0.293, 0.09), (0.431, 0.05)):
        k = int(d * RATE)
        out[k:k + len(x)] += x * g
    return out


def horn():
    """Two reeds a little under a major third apart, blown once short and once long."""
    def blow(sec):
        n = int(sec * RATE)
        t = np.arange(n) / RATE
        settle = 1 - 0.035 * np.exp(-t / 0.035)
        out = np.zeros(n)
        for f, g in ((370.0, 1.0), (311.1, 0.9)):
            ph = 2 * np.pi * np.cumsum(f * settle * (1 + 0.0015 * np.sin(2 * np.pi * 5.3 * t))) / RATE
            for k in range(1, 15):
                out += g * np.sin(k * ph + k * 0.7) / k ** 0.85 * np.exp(-((k - 3) / 6.5) ** 2)
        out += 0.12 * band(rng.standard_normal(n), 900, 5000) * np.exp(-t / 0.5)
        return out * envelope(n, 0.03, 0.12)
    return echo(np.concatenate([blow(0.28), np.zeros(int(0.12 * RATE)), blow(0.95)]))


def whistle():
    """Three bells of one chime whistle over the rush of steam, sliding up as the pressure comes and down at the end."""
    n = int(1.9 * RATE)
    t = np.arange(n) / RATE
    slide = 1 - 0.16 * np.exp(-t / 0.07) - 0.10 * np.clip((t - 1.55) / 0.35, 0, 1) ** 2
    wobble = 1 + 0.004 * np.sin(2 * np.pi * 6.1 * t) + 0.002 * np.sin(2 * np.pi * 9.7 * t)
    out = np.zeros(n)
    for f, g in ((523.3, 1.0), (622.3, 0.8), (784.0, 0.75)):
        ph = 2 * np.pi * np.cumsum(f * slide * wobble) / RATE
        for k, h in ((1, 1.0), (2, 0.22), (3, 0.30), (5, 0.08)):
            out += g * h * np.sin(k * ph)
    breath = band(rng.standard_normal(n), 1200, 9000)
    out += 0.55 * breath * (0.7 + 0.6 * np.exp(-t / 0.12))
    return echo(out * envelope(n, 0.05, 0.4), 0.8)


def main():
    OUT.mkdir(parents=True, exist_ok=True)
    for name, x in (("horn", horn()), ("whistle", whistle())):
        x = np.tanh(1.3 * x / np.abs(x).max())
        pcm = (x / np.abs(x).max() * 0.82 * 32767).astype("<i2").tobytes()
        subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-f", "s16le", "-ar", str(RATE), "-ac", "1", "-i", "-",
                        "-c:a", "libvorbis", "-q:a", "4", str(OUT / f"{name}.ogg")], input=pcm, check=True)
        print(name, round(len(x) / RATE, 2), "s")


if __name__ == "__main__":
    main()
