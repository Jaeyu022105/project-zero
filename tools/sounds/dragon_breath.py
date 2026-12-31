"""The held dragon breaths, made from scratch: four loops without a seam (fire roar, frost hiss, venom spray, storm).

Everything is built in the frequency domain over the loop's length, so the end runs into the start by itself.
Writes assets/projectzero/sounds/wyrm/breath_{fire,frost,venom,storm}.ogg (mono). Needs numpy and ffmpeg.
Run:  python tools/sounds/dragon_breath.py
"""
import subprocess
from pathlib import Path

import numpy as np

RATE, SECONDS = 44100, 4
N = RATE * SECONDS
OUT = Path("src/main/resources/assets/projectzero/sounds/wyrm")
rng = np.random.default_rng(26)
F = np.fft.rfftfreq(N, 1 / RATE)


def shaped(curve):
    """Noise with the loudness ``curve`` over frequency; periodic over the loop."""
    f = curve * np.exp(2j * np.pi * rng.random(len(F)))
    x = np.fft.irfft(f, N)
    return x / np.sqrt(np.mean(x ** 2))


def hump(mid, width):
    return np.exp(-(np.log2(np.maximum(F, 1) / mid) / width) ** 2)


def flutter(top, depth):
    """Slow uneven breathing in loudness, from a few hertz up to ``top``."""
    x = shaped(((F > 0.2) & (F < top)).astype(float))
    return np.clip(1 + depth * x, 0.15, 3)


def crackle(rate, lo, hi):
    x = np.zeros(N)
    for at in rng.integers(0, N, int(rate * SECONDS)):
        n = int(rng.uniform(0.002, 0.012) * RATE)
        t = np.arange(n) / RATE
        pop = np.sin(2 * np.pi * rng.uniform(lo, hi) * t) * np.exp(-t * 450) * rng.uniform(0.2, 1)
        np.add.at(x, (at + np.arange(n)) % N, pop)
    return x


def save(name, x):
    x = np.tanh(x / np.max(np.abs(x)) * 1.8) * 0.8
    OUT.mkdir(parents=True, exist_ok=True)
    subprocess.run(["ffmpeg", "-v", "error", "-y", "-f", "s16le", "-ar", str(RATE), "-ac", "1", "-i", "-",
                    "-c:a", "libvorbis", "-q:a", "4", str(OUT / f"{name}.ogg")],
                   input=(x * 32767).astype("<i2").tobytes(), check=True)
    print("wrote", OUT / f"{name}.ogg")


def main():
    roar = shaped(hump(95, 1.0)) * flutter(9, 0.30) * 1.0
    body = shaped(hump(420, 1.1)) * flutter(14, 0.35) * 0.55
    air = shaped(hump(2600, 1.2)) * flutter(18, 0.30) * 0.16
    save("breath_fire", roar + body + air + crackle(45, 900, 3200) * 1.1)
    wind = shaped(hump(700, 0.8)) * flutter(5, 0.30) * 0.45
    hiss = shaped(hump(5200, 0.9)) * flutter(16, 0.25) * 0.5
    save("breath_frost", wind + hiss + crackle(60, 3500, 8500) * 0.9 + shaped(hump(120, 0.8)) * 0.3)
    spray = shaped(hump(1500, 1.1)) * flutter(22, 0.45) * 0.6
    save("breath_venom", spray + shaped(hump(170, 0.9)) * flutter(11, 0.4) * 0.6 + crackle(90, 250, 900) * 1.2)
    hum = np.sign(np.sin(2 * np.pi * 60 * np.arange(N) / RATE)) * flutter(12, 0.5) * 0.25
    zap = shaped(hump(3200, 1.3)) * np.clip(flutter(30, 1.1) - 0.6, 0, 3) * 0.8
    save("breath_storm", hum + zap + shaped(hump(80, 0.9)) * flutter(8, 0.4) * 0.8 + crackle(120, 1500, 7000) * 1.5)


if __name__ == "__main__":
    main()
