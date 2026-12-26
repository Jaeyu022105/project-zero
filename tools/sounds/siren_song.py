"""The sirens' voices (DESIGN-DOCUMENT §36p), made from scratch: three loops without a seam (high, middle, low), a scream,
a cry of pain and a last breath.

A voice is a row of overtones shaped by the mouth: each vowel is three humps over frequency, and the vowels run into
each other as she sings. The three loops share one scale without a half step, so they fit together wherever each begins.
Writes assets/projectzero/sounds/siren/*.ogg (mono). Needs numpy and ffmpeg.
Run:  python tools/sounds/siren_song.py
"""
import subprocess
from pathlib import Path

import numpy as np

RATE, SECONDS = 44100, 20
OUT = Path("src/main/resources/assets/projectzero/sounds/siren")
rng = np.random.default_rng(36)
A, C, D, E, G = 220.0, 261.63, 293.66, 329.63, 392.0
VOWELS = {"o": ((430, 90, 1.0), (820, 120, 0.42), (2700, 260, 0.05)), "a": ((780, 120, 1.0), (1250, 150, 0.5), (2850, 280, 0.10)),
          "u": ((330, 70, 1.0), (720, 110, 0.22), (2500, 250, 0.03)), "e": ((480, 90, 1.0), (1950, 200, 0.28), (2800, 280, 0.10))}


def smooth(x, seconds):
    """Runs of values blurred over a time, round the loop's seam."""
    n = len(x)
    k = np.exp(-0.5 * (np.minimum(np.arange(n), n - np.arange(n)) / (seconds * RATE)) ** 2)
    return np.fft.irfft(np.fft.rfft(x) * np.fft.rfft(k / k.sum()), n)


def noise(n, lo, hi):
    f = np.fft.rfftfreq(n, 1 / RATE)
    x = np.fft.irfft(((f > lo) & (f < hi)) * np.exp(2j * np.pi * rng.random(len(f))), n)
    return x / np.sqrt(np.mean(x ** 2))


def voice(pitch, loud, vowels, breath=0.05, partials=18):
    """pitch: hertz at every sample; vowels: list of (name, weight at every sample)."""
    phase = 2 * np.pi * np.cumsum(pitch) / RATE
    # the last sample has to run into the first, so the whole phase is stretched to end on a full turn
    phase *= np.round(phase[-1] / (2 * np.pi)) * 2 * np.pi / phase[-1]
    out = np.zeros(len(pitch))
    for h in range(1, partials + 1):
        f, amp = pitch * h, 0
        for name, w in vowels:
            amp = amp + w * sum(g * np.exp(-0.5 * ((f - c) / b / 1.6) ** 2) for c, b, g in VOWELS[name])
        out += (amp + 0.02) * np.sin(phase * h + h) / h ** 0.55 * (f < 9000)
    air = noise(len(pitch), 1500, 7000) * breath
    return (out + air) * loud


def hall(x, seconds, wet, loop=True):
    """Wide wet rock: a tail of noise that dies away, brighter at first."""
    n = len(x)
    m = int(seconds * RATE)
    t = np.arange(m) / RATE
    tail = np.zeros(n)
    tail[:m] = (noise(m, 150, 2600) + 0.5 * noise(m, 2600, 6000) * np.exp(-t * 5)) * np.exp(-t * 6.9 / seconds) * np.minimum(1, t / 0.03)
    tail /= np.sqrt(np.sum(tail ** 2))
    return x + wet * np.fft.irfft(np.fft.rfft(x) * np.fft.rfft(tail), n)


def save(name, x, loud=0.75, drive=1.3):
    x = np.tanh(x / np.max(np.abs(x)) * drive) / np.tanh(drive)
    f = np.fft.rfft(x)
    f[np.fft.rfftfreq(len(x), 1 / RATE) < 90] = 0          # nothing under the lowest note but rumble
    x = np.fft.irfft(f, len(x))
    x *= loud / np.max(np.abs(x))
    OUT.mkdir(parents=True, exist_ok=True)
    subprocess.run(["ffmpeg", "-v", "error", "-y", "-f", "s16le", "-ar", str(RATE), "-ac", "1", "-i", "-",
                    "-c:a", "libvorbis", "-q:a", "4", str(OUT / f"{name}.ogg")],
                   input=(x * 32767).astype("<i2").tobytes(), check=True)
    print("wrote", OUT / f"{name}.ogg")


def line(notes, depth, glide=0.09):
    """notes: (hertz or 0 for a breath, beats, vowel). Fills the loop and sings it with a slow vibrato."""
    n = RATE * SECONDS
    beats = sum(b for _, b, _ in notes)
    pitch, loud, at, last = np.zeros(n), np.zeros(n), 0.0, next(p for p, _, _ in reversed(notes) if p)
    says = {v: np.zeros(n) for v in VOWELS}
    for p, b, v in notes:
        i, j = int(round(at / beats * n)), int(round((at + b) / beats * n))
        pitch[i:j] = p or last
        # every note swells and thins again
        s = np.linspace(0, 1, j - i, endpoint=False)
        loud[i:j] = (0.55 + 0.45 * np.sin(np.pi * s ** 0.8)) if p else 0
        says[v][i:j] = 1
        last, at = p or last, at + b
    t = np.arange(n) / RATE
    pitch = np.exp(smooth(np.log(pitch), glide))
    wobble = np.round(5.1 * SECONDS) / SECONDS
    pitch *= 1 + depth * np.sin(2 * np.pi * wobble * t) * smooth(loud, 0.5) + 0.0025 * smooth(noise(n, 0.3, 4), 0.02)
    return voice(pitch, smooth(loud, 0.16), [(v, smooth(w, 0.2)) for v, w in says.items() if w.any()])


def main():
    hi = line([(A * 2, 3, "u"), (C * 2, 1, "o"), (D * 2, 4, "a"), (C * 2, 1, "o"), (A * 2, 3, "o"), (0, 1, "u"),
               (G, 1, "u"), (A * 2, 2, "o"), (E * 2, 4, "a"), (D * 2, 1, "a"), (C * 2, 1, "o"), (A * 2, 4, "u"), (0, 2, "u")], 0.011)
    mid = line([(E, 4, "u"), (G, 2, "o"), (A * 2, 4, "o"), (0, 1, "o"), (G, 2, "a"), (E, 3, "o"), (D, 2, "o"), (E, 6, "u"), (0, 2, "u")], 0.009)
    low = line([(A, 7, "u"), (G / 2, 4, "o"), (0, 1, "u"), (A, 5, "o"), (C, 3, "o"), (D, 2, "o"), (A, 5, "u"), (0, 1, "u")], 0.006)
    save("song_high", hall(hi, 3.4, 0.9), 0.62)
    save("song_mid", hall(mid, 3.4, 0.9), 0.62)
    save("song_low", hall(low, 3.4, 0.9), 0.66)

    def cry(name, seconds, points, loud, rough, wet, breath):
        n = int(seconds * RATE)
        t = np.linspace(0, 1, n)
        p = np.interp(t, [a for a, _ in points], [b for _, b in points])
        p = p * (1 + rough * smooth(noise(n, 20, 90), 0.0005))
        env = np.interp(t, [a for a, _ in loud], [b for _, b in loud])
        two = voice(p, env, [("a", np.ones(n))], breath, 26) + 0.7 * voice(p * 1.493, env, [("e", np.ones(n))], breath, 16)
        x = np.concatenate([two, np.zeros(int(1.2 * RATE))])
        save(name, hall(x, 1.1, wet), 0.85, 2.2)
    cry("scream", 1.3, [(0, 620), (0.12, 1250), (0.55, 1330), (1, 700)], [(0, 0), (0.05, 1), (0.6, 0.9), (1, 0)], 0.055, 0.5, 0.35)
    cry("hurt_1", 0.34, [(0, 780), (0.25, 1010), (1, 560)], [(0, 0), (0.06, 1), (1, 0)], 0.03, 0.4, 0.2)
    cry("hurt_2", 0.42, [(0, 900), (0.3, 820), (1, 480)], [(0, 0), (0.06, 1), (1, 0)], 0.035, 0.4, 0.2)
    cry("death", 1.9, [(0, 980), (0.15, 1080), (0.6, 520), (1, 230)], [(0, 0), (0.04, 1), (0.5, 0.6), (1, 0)], 0.02, 0.8, 0.12)


if __name__ == "__main__":
    main()
