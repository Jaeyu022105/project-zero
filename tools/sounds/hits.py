"""Every hit, swing and parry sound: what struck (7 kinds) times what it met (16 surfaces), four takes of each.

Each take mixes different recordings (tools/sounds/kenney, CC0) with our own synthesis, so four takes are four
different hits, not one hit at four pitches. The game shuffles them (com.projectzero.combat.sound.HitSounds).
Writes assets/projectzero/sounds/combat/**.ogg (mono) and the "combat." entries of sounds.json and en_us.json.
Needs numpy and ffmpeg. Run from the repo root:  python tools/sounds/hits.py
"""
import json
import subprocess
import zlib
from concurrent.futures import ThreadPoolExecutor
from functools import lru_cache
from pathlib import Path

import numpy as np

RATE = 44100
TAKES = 4
HERE = Path(__file__).parent
ASSETS = Path("src/main/resources/assets/projectzero")
OUT = ASSETS / "sounds/combat"

STRIKES = {"slash": "Blade", "chop": "Heavy blade", "pierce": "Point", "blunt": "Blunt weapon", "fist": "Fist",
           "lash": "Whip", "claw": "Claws"}
SURFACES = {"flesh": "flesh", "hide": "hide", "scale": "scales", "chitin": "shell", "bone": "bone",
            "plate": "plate armor", "mail": "chain mail", "stone": "stone", "wood": "wood", "slime": "slime",
            "crystal": "crystal", "spirit": "a spirit", "soft": "something soft", "shield": "a shield",
            "iron_shield": "an iron shield", "weapon": "a weapon"}
SWINGS = {"light": "Weapon swings", "blade": "Blade swings", "heavy": "Heavy weapon swings",
          "thrust": "Weapon thrusts", "lash": "Whip lashes", "fist": "Fist swings"}
# Surfaces an edge cuts into; on the others it skids and rings.
SOFT = {"flesh", "hide", "slime", "spirit", "soft"}
RINGS = {"plate", "iron_shield", "weapon", "mail"}


# ---------------------------------------------------------------- building blocks

@lru_cache(None)
def rec(name):
    raw = subprocess.run(["ffmpeg", "-v", "error", "-i", str(HERE / "kenney" / f"{name}.mp3"), "-ac", "1", "-ar",
                          str(RATE), "-f", "f32le", "-"], capture_output=True, check=True).stdout
    x = np.frombuffer(raw, np.float32).astype(float)
    x = x[np.argmax(np.abs(x) > 0.08 * np.abs(x).max()):]
    return x / np.abs(x).max()


def pitch(x, p):
    n = int(len(x) / p)
    return np.interp(np.arange(n) * p, np.arange(len(x)), x)


def band(x, lo, hi):
    f = np.fft.rfft(x)
    w = np.fft.rfftfreq(len(x), 1 / RATE)
    f *= 1 / (1 + (lo / np.maximum(w, 1)) ** 6) / (1 + (w / hi) ** 6)
    return np.fft.irfft(f, len(x))


def decay(x, sec):
    return x * np.exp(-np.arange(len(x)) / RATE / sec)


class Mix:
    def __init__(self, seed):
        self.r = np.random.default_rng(zlib.crc32(seed.encode()))
        self.x = np.zeros(int(1.2 * RATE))

    def add(self, x, gain=1.0, at=0.0):
        """Layers are levelled before the gain, so gains compare how loud things are, not how they were recorded."""
        k = int(at * RATE)
        x = x[:len(self.x) - k]
        if len(x):
            self.x[k:k + len(x)] += x / (np.abs(x).max() + 1e-9) * gain
        return self

    def take(self, group, i, gain, p=1.0, at=0.0, lo=20, hi=16000, dec=None):
        """Recording i of a numbered group, its pitch a little off so no two takes share a tone."""
        x = pitch(rec(f"{group}_00{i % 5}"), p * self.r.uniform(0.95, 1.05))
        return self.shaped(x, gain, at, lo, hi, dec)

    def one(self, names, i, gain, p=1.0, at=0.0, lo=20, hi=16000, dec=None):
        x = pitch(rec(names[i % len(names)]), p * self.r.uniform(0.92, 1.08))
        return self.shaped(x, gain, at, lo, hi, dec)

    def shaped(self, x, gain, at, lo, hi, dec):
        x = band(x, lo, hi)
        return self.add(decay(x, dec) if dec else x, gain, at)

    def noise(self, sec, lo, hi, dec, gain, at=0.0, attack=0.001):
        n = int(sec * RATE)
        x = band(self.r.standard_normal(n), lo, hi) * np.clip(np.arange(n) / RATE / attack, 0, 1)
        return self.add(decay(x, dec), gain, at)

    def ring(self, base, dec, gain, at=0.0, modes=(1, 2.76, 5.40, 8.93)):
        """A struck bar of steel: its uneven overtones, the high ones dying first. Each take is struck elsewhere."""
        t = np.arange(int(min(1.0, dec * 6) * RATE)) / RATE
        x = np.zeros(len(t))
        for k, m in enumerate(modes):
            f = base * m * self.r.uniform(0.985, 1.015)
            if f > 15000:
                continue
            a = self.r.uniform(0.35, 1.0) / (1 + 0.45 * k)
            for beat in (0, self.r.uniform(2, 9)):
                x += a * np.sin(2 * np.pi * (f + beat) * t + self.r.uniform(0, 6.28)) * np.exp(-t / (dec / (1 + 0.6 * k)))
        return self.add(x * np.clip(t / 0.0007, 0, 1), gain, at)

    def wet(self, gain, at=0.0, sec=0.13, lo=500, hi=3800):
        """Flesh parting: noise that flutters unevenly as it closes."""
        n = int(sec * RATE)
        t = np.arange(n) / RATE
        flutter = np.interp(t, np.linspace(0, sec, 14), self.r.uniform(0.15, 1.0, 14))
        x = band(self.r.standard_normal(n), lo, hi) * flutter * np.clip(t / 0.004, 0, 1)
        return self.add(decay(x, sec * 0.4), gain, at)

    def blip(self, f0, f1, sec, gain, at=0.0):
        """A gulp of slime: a tone sliding between two pitches."""
        n = int(sec * RATE)
        t = np.arange(n) / RATE
        f = f0 * (f1 / f0) ** (t / sec) * self.r.uniform(0.9, 1.1)
        return self.add(np.sin(2 * np.pi * np.cumsum(f) / RATE) * np.sin(np.pi * t / sec) ** 0.6, gain, at)

    def crumbs(self, n, lo, hi, span, gain, at=0.0):
        """Small bits breaking off: a handful of tiny clicks thinning out."""
        for _ in range(n):
            u = self.r.random() ** 1.7
            self.noise(0.02, lo, hi, 0.003, gain * self.r.uniform(0.3, 1.0) * (1 - 0.6 * u), at + u * span)
        return self


# ---------------------------------------------------------------- what it met

def body(m, s, i, hard):
    """The struck thing's own voice. hard: 0 for a light touch, 1 for a full blow."""
    if s == "flesh":
        m.take("impactPunch_medium", i, 0.75).wet(0.30, 0.006)
    elif s == "hide":
        m.take("impactSoft_heavy", i, 0.8, 1.35).one(["dropLeather", "handleSmallLeather", "cloth2", "cloth4"], i, 0.35, 1.1, dec=0.08)
    elif s == "scale":
        m.take("impactPlank_medium", i, 0.6, 1.5, dec=0.06).take("impactPunch_medium", i + 1, 0.55)
        m.crumbs(7, 2500, 7000, 0.07, 0.30, 0.008)
    elif s == "chitin":
        m.take("impactWood_light", i, 0.8, 1.7).crumbs(12, 1800, 8000, 0.06, 0.42, 0.004).wet(0.16, 0.03)
    elif s == "bone":
        m.take("impactWood_light", i, 0.85, 2.1).take("impactGeneric_light", i, 0.5, 1.6)
        m.take("impactWood_light", i + 2, 0.40, 2.5, at=m.r.uniform(0.028, 0.055))
    elif s == "plate":
        m.take("impactPlate_medium", i, 0.85).take("impactMetal_medium", i + 1, 0.5)
        m.ring(m.r.uniform(620, 860), 0.10, 0.30)
    elif s == "mail":
        m.take("impactPunch_medium", i, 0.5).one(["metalLatch", "beltHandle1", "beltHandle2"], i, 0.5, 0.9, dec=0.09)
        for _ in range(6):
            m.ring(m.r.uniform(2600, 5200), 0.018, m.r.uniform(0.08, 0.26), m.r.uniform(0, 0.07), (1, 1.52, 2.3))
    elif s == "stone":
        m.take("impactMining", i, 0.85, 1.15).take("impactGeneric_light", i, 0.55).crumbs(9, 900, 5000, 0.16, 0.30, 0.02)
    elif s == "wood":
        m.take("impactWood_medium", i, 0.9).take("impactPlank_medium", i + 1, 0.4)
    elif s == "slime":
        m.take("impactSoft_heavy", i, 0.6, 1.5).blip(520, 130, 0.09, 0.38, 0.004).wet(0.42, 0.01, 0.2, 300, 2200)
        m.blip(180, 420, 0.06, 0.20, m.r.uniform(0.09, 0.14))
    elif s == "crystal":
        m.take("impactGlass_medium", i, 0.8, 1.1).take("impactGlass_heavy", i + 1, 0.5)
        m.ring(m.r.uniform(1900, 2700), 0.12, 0.20, modes=(1, 1.59, 2.14, 2.65)).crumbs(8, 4000, 11000, 0.14, 0.22, 0.02)
    elif s == "spirit":
        m.noise(0.34, 250, 1400, 0.11, 0.6, attack=0.02).noise(0.30, 2200, 6000, 0.07, 0.25, 0.01, attack=0.03)
        m.ring(m.r.uniform(300, 380), 0.13, 0.16, 0.01, (1, 1.5, 2.02))
    elif s == "soft":
        m.take("footstep_grass", i, 0.7, 0.9).take("impactSoft_medium", i, 0.7, 1.2).noise(0.12, 500, 3500, 0.03, 0.22)
    elif s == "shield":
        # Planks behind a leather face, with an iron rim and boss that answer a moment later.
        m.take("impactWood_heavy", i, 0.9, 1.15).take("impactPlank_medium", i, 0.5)
        m.take("impactPlate_light", i + 1, 0.55, 0.95, at=0.003).ring(m.r.uniform(780, 1020), 0.12, 0.34, 0.002)
    elif s == "iron_shield":
        m.take("impactPlate_heavy", i, 0.8, 1.1).take("impactBell_heavy", i, 0.45, 1.25, dec=0.16)
        m.take("impactWood_heavy", i + 1, 0.4).ring(m.r.uniform(430, 560), 0.20, 0.38)
    elif s == "weapon":
        m.take("impactMetal_light", i, 0.7, 0.95).take("impactMetal_medium", i + 1, 0.45)
        m.ring(m.r.uniform(1150, 1500), 0.18, 0.45)


# ---------------------------------------------------------------- what struck

SLICES = ["knifeSlice", "knifeSlice2", "drawKnife3", "drawKnife2"]


def contact(m, k, s, i):
    """The weapon's own voice, which depends on whether it bites or skids."""
    bites = s in SOFT
    if k == "slash":
        if bites:
            m.one(SLICES, i, 0.55, 1.25, lo=1200, dec=0.06).noise(0.05, 2500, 9000, 0.012, 0.35)
            if s == "flesh":
                m.wet(0.32, 0.015, 0.16, 900, 5000)
        else:
            m.take("impactMetal_light", i, 0.45, 1.1).noise(0.10, 3200, 9500, 0.03, 0.28)
            m.ring(m.r.uniform(2100, 2900), 0.10 if s in RINGS else 0.05, 0.30 if s in RINGS else 0.16)
    elif k == "chop":
        m.take("impactSoft_heavy", i, 0.55, 1.1).one(["chop"], i, 0.5, m.r.uniform(0.75, 0.95), dec=0.07)
        if bites:
            m.wet(0.38 if s == "flesh" else 0.15, 0.012, 0.2, 350, 3000)
        else:
            m.take("impactMetal_medium", i, 0.55, 0.85).ring(m.r.uniform(900, 1250), 0.13 if s in RINGS else 0.05, 0.30)
    elif k == "pierce":
        m.noise(0.02, 2500, 11000, 0.004, 0.6)
        if bites:
            m.one(SLICES, i + 1, 0.32, 1.6, 0.004, lo=1800, dec=0.035)
            if s == "flesh":
                m.wet(0.26, 0.02, 0.10, 700, 3200)
        else:
            m.take("impactMetal_light", i + 2, 0.55, 1.35).ring(m.r.uniform(3100, 4100), 0.045, 0.24)
    elif k == "blunt":
        m.take("impactPunch_heavy", i, 0.8, 1.0, lo=60).take("impactSoft_heavy", i, 0.4)
        m.take("impactPunch_medium", i + 1, 0.45, 1.3, lo=250)
        if not bites:
            m.take("impactGeneric_light", i, 0.7, 0.8, lo=150)
        if s in RINGS:
            m.take("impactMetal_heavy", i, 0.85, lo=150).ring(m.r.uniform(330, 470), 0.18, 0.40)
        if s in ("bone", "chitin", "crystal"):
            m.crumbs(9, 900, 6000, 0.12, 0.45, 0.01)
    elif k == "fist":
        m.take("impactPunch_medium", i + 2, 0.8, 1.15).take("impactGeneric_light", i, 0.22 if bites else 0.4, 1.2)
    elif k == "lash":
        # The tip breaks the sound barrier: a needle of noise, then its slap.
        m.noise(0.05, 1800, 14000, 0.006, 1.0, attack=0.0003).noise(0.12, 900, 4500, 0.03, 0.35, 0.004)
    elif k == "claw":
        gap = m.r.uniform(0.018, 0.028)
        for n in range(3):
            if bites:
                m.noise(0.07, 1100, 6500, 0.02, 0.42 - 0.08 * n, n * gap, 0.006)
            else:
                m.noise(0.09, 2600, 8500, 0.03, 0.40 - 0.08 * n, n * gap, 0.004)
                m.ring(m.r.uniform(2300, 3300), 0.03, 0.12, n * gap)
        if s == "flesh":
            m.wet(0.35, 0.02, 0.18, 500, 3600)


def hit(k, s, i):
    m = Mix(f"{k}/{s}/{i}")
    contact(m, k, s, i)
    loud = m.x.copy()
    m.x[:] = 0
    # A fist barely wakes a steel plate; a hammer makes everything speak.
    body(m, s, i, 1)
    m.x = loud * {"lash": 1.0, "blunt": 0.8}.get(k, 0.85) + m.x * {"fist": 0.6, "lash": 0.55, "pierce": 0.65, "claw": 0.7,
                                                                   "blunt": 1.0, "chop": 1.0, "slash": 0.8}[k]
    return m.x


# ---------------------------------------------------------------- swings, parry, weight

def swing(k, i):
    m = Mix(f"swing/{k}/{i}")
    sec, lo, hi, peak, body_gain = {"light": (0.17, 1300, 5200, 0.45, 0.0), "blade": (0.24, 850, 4200, 0.5, 0.0),
                                    "heavy": (0.42, 260, 1900, 0.6, 0.5), "thrust": (0.15, 1500, 6500, 0.35, 0.0),
                                    "lash": (0.26, 900, 5200, 0.75, 0.0), "fist": (0.14, 450, 2200, 0.45, 0.2)}[k]
    sec *= m.r.uniform(0.9, 1.12)
    n = int(sec * RATE)
    t = np.arange(n) / n
    src = m.r.standard_normal(n)
    x = np.zeros(n)
    peak += m.r.uniform(-0.06, 0.06)
    # The pitch of the air climbs with the blade's speed and falls after it: three bands crossfaded by speed.
    speed = np.exp(-((t - peak) / np.where(t < peak, 0.24, 0.17)) ** 2)
    for b in range(5):
        c = lo * (hi / lo) ** (b / 4)
        x += band(src, c * 0.75, c * 1.33) * np.exp(-((speed * 4 - b) / 1.1) ** 2) * (1.0 - 0.1 * b)
    m.add(x * speed ** 1.4)
    if body_gain:
        m.noise(sec, 70, 320, sec, body_gain, attack=sec * 0.5)
    if k == "lash":
        m.noise(0.05, 2000, 14000, 0.005, 0.8, sec * peak, 0.0003)
    if k == "blade":
        m.ring(m.r.uniform(2300, 3000), 0.05, 0.05, sec * peak * 0.8)
    return m.x


def parry(i):
    """The one sound that must cut through a fight: steel turned aside, bright and long."""
    m = Mix(f"parry/{i}")
    m.take("impactMetal_light", i, 0.6, 1.15).take("impactMetal_medium", i, 0.5).take("impactBell_heavy", i % 2, 0.22, 2.0, dec=0.2)
    base = 1480 * (1, 1.035, 0.97, 1.015)[i]
    return m.ring(base, 0.30, 0.75).ring(base * 1.5, 0.2, 0.25, 0.004).noise(0.12, 4000, 12000, 0.03, 0.3).x


def weight(i):
    """Under heavy blows: the thump you feel more than hear."""
    m = Mix(f"weight/{i}")
    n = int(0.3 * RATE)
    t = np.arange(n) / RATE
    f = 48 + 75 * np.exp(-t / 0.03)
    m.add(np.sin(2 * np.pi * np.cumsum(f) / RATE) * np.exp(-t / 0.075) * np.clip(t / 0.002, 0, 1), 1.0)
    return m.take("impactSoft_heavy", i, 0.7, 0.8).take("impactPunch_heavy", i, 0.5, 0.75).x


# ---------------------------------------------------------------- files

def finish(x, level):
    """Same loudness for every take (loudest 40 ms), peaks rounded off, the silent tail cut."""
    x = band(x, 35, 17000)
    win = int(0.04 * RATE)
    rms = np.sqrt(np.convolve(x ** 2, np.ones(win) / win, "valid").max())
    x = x / rms * level
    x = np.where(np.abs(x) > 0.5, np.sign(x) * (0.5 + 0.3 * np.tanh((np.abs(x) - 0.5) / 0.3)), x)
    last = np.nonzero(np.abs(x) > 0.004)[0][-1] + 1
    x = x[:last]
    fade = min(len(x), int(0.012 * RATE))
    x[-fade:] *= np.linspace(1, 0, fade)
    return x


def write(job):
    path, make, level = job
    x = finish(make(), level)
    f = OUT / f"{path}.ogg"
    f.parent.mkdir(parents=True, exist_ok=True)
    subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-f", "s16le", "-ar", str(RATE), "-ac", "1", "-i", "-",
                    "-map_metadata", "-1", "-fflags", "+bitexact", "-flags:a", "+bitexact", "-c:a", "libvorbis",
                    "-q:a", "3", str(f)], input=(x * 32767).astype("<i2").tobytes(), check=True)


def main():
    jobs, events = [], {}

    def event(name, i, make, level, subtitle):
        jobs.append((f"{name}_{i + 1}", make, level))
        # Each take is its own event, so the server can deal them out like cards and never repeat one.
        events[f"combat.{name.replace('/', '.')}.{i + 1}"] = {
            "subtitle": f"subtitles.projectzero.combat.{subtitle}", "sounds": [f"projectzero:combat/{name}_{i + 1}"]}

    for i in range(TAKES):
        for k in STRIKES:
            for s in SURFACES:
                event(f"{k}/{s}", i, lambda k=k, s=s, i=i: hit(k, s, i), 0.24, f"{k}.{s}")
        for k in SWINGS:
            event(f"swing/{k}", i, lambda k=k, i=i: swing(k, i), 0.15, f"swing.{k}")
        event("parry", i, lambda i=i: parry(i), 0.26, "parry")
        event("weight", i, lambda i=i: weight(i), 0.28, "weight")

    with ThreadPoolExecutor(4) as pool:
        list(pool.map(write, jobs))

    path = ASSETS / "sounds.json"
    table = {k: v for k, v in json.loads(path.read_text("utf-8")).items() if not k.startswith("combat.")}
    table.update(events)
    path.write_text(json.dumps(table, indent=2, ensure_ascii=False) + "\n", "utf-8")

    path = ASSETS / "lang/en_us.json"
    text = path.read_text("utf-8")
    lang = {k: v for k, v in json.loads(text).items() if not k.startswith("subtitles.projectzero.combat.")}
    lang.update({f"subtitles.projectzero.combat.{k}.{s}": f"{a} {'hit' if a == 'Claws' else 'hits'} {b}"
                 for k, a in STRIKES.items() for s, b in SURFACES.items()})
    lang.update({f"subtitles.projectzero.combat.swing.{k}": v for k, v in SWINGS.items()})
    lang.update({"subtitles.projectzero.combat.parry": "Blow parried", "subtitles.projectzero.combat.weight": "Heavy blow lands"})
    path.write_text(json.dumps(lang, indent=2, ensure_ascii=False) + "\n", "utf-8")
    print(len(jobs), "takes,", sum(f.stat().st_size for f in OUT.rglob("*.ogg")) // 1024, "KB")


if __name__ == "__main__":
    main()
