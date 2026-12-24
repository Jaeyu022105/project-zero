"""When each body part reaches each key of an attack pose: the preview twin of client/anim/PoseTiming.java.

souls_poses.py and weapon_poses.py say what an attack looks like; this plays them over a move's real
wind-up/active/recovery ticks (data/projectzero/movesets), the way the game does, and renders the result
beside the old playback so a timing change can be judged as motion instead of as numbers.
Change this file and PoseTiming.java together.

Run:  python3 tools/anim/pose_timing.py [out_dir] [weapon:move ...]
"""
from __future__ import annotations

import json
import math
import re
import sys
from pathlib import Path

from PIL import Image, ImageDraw

sys.path.insert(0, str(Path(__file__).resolve().parent))
import souls_poses as sp  # noqa: E402

GIVE = 0.10
SPINS = {"HEAVY_SPIN", "BLADE_SPIN_CUT", "DAGGER_SPIN", "MACE_PIVOT_SWEEP", "TWIN_WHIRL", "TWIN_CYCLONE", "BOX_BACKFIST",
         "DAGGER_SHADOWTURN", "BLADE_CRESCENT_MOON", "SPEAR_WHEEL", "CHOP_AVALANCHE",
         "ART_TWIN", "ART_SPEAR", "ART_HEAVY"}
BEATS = {**{n: (2, 3, 3) for n in SPINS}, "BLADE_CROSS_CUT": (1, 3, 4), "DAGGER_FLURRY": (1, 3, 4),
         **{n: (1, 3, 3) for n in ("RAPIER_DOUBLE", "TWIN_FLURRY", "KATANA_SWALLOW", "RAPIER_TRIAD", "SPEAR_RAIN")},
         **{n: (1, 5, 5) for n in ("ART_BOX", "ART_RAPIER")}, "ART_BLADE": (1, 3, 3), "ART_SPEAR": (1, 3, 3),
         **{n: (1, 4, 4) for n in ("ART_DAGGER", "ART_TWIN", "ART_CHOP", "ART_HEAVY")},
         "PLUNGE_ATTACK": (2, 2, 2), "KATANA_FLASH": (2, 2, 3)}
BY_LENGTH = {1: (0, 0, 0), 2: (1, 1, 1), 3: (1, 1, 2), 4: (2, 2, 3), 5: (2, 2, 3)}


def ease_out(x):
    return 1 - (1 - x) ** 3


def smooth(x):
    return x * x * (3 - 2 * x)


def clamp(x):
    return max(0.0, min(1.0, x))


class Timeline:
    """One attack's beats in ticks. See PoseTiming.Timeline for what each beat is for."""

    def __init__(self, anim, n_keys, windup, active, total):
        self.n, self.total, self.spins = n_keys, total, anim in SPINS
        self.first, self.last, self.over = BEATS.get(anim) or BY_LENGTH.get(n_keys, (3, 3, 4))
        self.heft = h = clamp((windup - 4) / 8)
        self.sink = 0.02 + 0.05 * h
        single = self.first == self.last
        self.strike = windup - min(windup * 0.45, 1.4 + h)
        self.gather = self.strike * (0.62 - 0.17 * h)
        self.last_hit = windup + 0.4 if single else windup + active
        self.turns = 2 if anim.startswith("ART_") else 1
        self.spin_share = {"ART_HEAVY": 0.7, "ART_TWIN": 0.8}.get(anim, 1.0)
        share = 0.3 if self.spins and self.turns == 1 else 1 / (self.last - self.first + 1)
        self.first_hit = self.last_hit if single else self.strike + (self.last_hit - self.strike) * share
        self.follow = self.last_hit + (1.2 + 0.8 * h if self.over > self.last else 0)
        landed = max(self.follow, windup + active)
        self.plant = landed + max(0, total - landed) * (0.15 + 0.27 * h)
        self.heave = self.plant + (total - self.plant) * 0.65

    def at(self, t):
        hold, end = self.first - 1, self.n - 1
        if t < self.strike:
            return self._wind_up(max(0.0, t), hold)
        if t < self.last_hit:
            return self._strike(t, hold)
        if t < self.follow:
            return self.last, ease_out((t - self.last_hit) / (self.follow - self.last_hit))
        if t < self.plant:
            x = (t - self.follow) / (self.plant - self.follow)
            f = -0.10 * self.heft * math.exp(-3 * x) * math.sin(x * 3 * math.pi)
            if self.over < end:
                return self.over, max(0.0, f) + GIVE * x
            return (0, 0.0) if self.over == 0 else (self.over - 1, 1 - abs(f))
        if self.over >= end:
            return (0, 0.0) if end == 0 else (end - 1, 1.0)
        x = min(1.0, (t - self.plant) / max(0.01, self.heave - self.plant)) * (end - self.over)
        seg = min(end - 1, self.over + int(x))
        f = smooth(min(1.0, x - (seg - self.over)))
        return seg, GIVE + (1 - GIVE) * f if seg == self.over else f

    def _wind_up(self, t, hold):
        if hold < 0:
            return 0, 0.0
        if hold == 0:
            return 0, -self.sink * t / self.strike
        if hold == 1:
            if t < self.gather:
                return 0, ease_out(t / self.gather)
            return 1, -self.sink * (t - self.gather) / (self.strike - self.gather)
        spring = self.strike * 0.55
        if t < spring:
            x = t / spring
            return 0, 0.8 * ease_out(x / 0.6) if x < 0.6 else 0.8 + 0.2 * (x - 0.6) / 0.4
        return 1, smooth((t - spring) / (self.strike - spring))

    def _strike(self, t, hold):
        if hold < 0:
            return 0, 0.0
        if t < self.first_hit:
            x = (t - self.strike) / (self.first_hit - self.strike)
            c = 1.1 * self.heft
            start = 0.0 if hold > 1 else -self.sink
            return hold, start + (1 - start) * x * x * ((c + 1) * x - c)
        x = (t - self.first_hit) / (self.last_hit - self.first_hit) * (self.last - self.first)
        seg = min(self.last - 1, self.first + int(x))
        f = min(1.0, x - (seg - self.first))
        return seg, f if self.spins else smooth(f)

    def weight(self, t):
        w_in = clamp(t / max(1.0, self.gather * 0.7))
        fade = self.plant + (self.total - self.plant) * (0.4 if self.over < self.n - 1 else 0.1)
        return smooth(min(w_in, clamp((self.total - t) / max(0.5, self.total - fade))))

    def spin(self, t):
        if not self.spins or t <= self.strike:
            return 0.0
        if t < self.last_hit:
            return 360 * self.turns * smooth(min(1.0, (t - self.strike) / ((self.last_hit - self.strike) * self.spin_share)))
        return 14 * self.heft * math.sin(min(1.0, (t - self.last_hit) / 6) * math.pi)


def between(keys, pos):
    seg, f = pos
    if seg >= len(keys) - 1:
        return dict(keys[-1])
    a, b = keys[seg], keys[seg + 1]
    return {k: tuple(x + (y - x) * f for x, y in zip(a[k], b[k])) if isinstance(a[k], tuple) else a[k] + (b[k] - a[k]) * f
            for k in a if k != "aim"}


REST = dict(t=0.0, r=(0, 0, 0), l=(0, 0, 0), body=0.0, lean=0.0, pitch=0.0, rleg=0.0, lleg=0.0, fp=(0,) * 6,
            j=(0, 0, 0), wrist=0.0)
PARTS = {"r": 0, "l": 0, "fp": 0, "body": 1, "lean": 1, "pitch": 1, "rleg": 2, "lleg": 2, "wrist": 0}


def frame(anim, keys, windup, active, total, t, carry=None):
    """(pose with the weights already in it, spin degrees). carry = the pose the last move left behind."""
    line = Timeline(anim, len(keys), windup, active, total)
    h = line.heft
    ticks = (t, t + 0.2 + 0.5 * h, t + 0.4 + 0.8 * h)        # arms, torso, legs
    k = [between(keys, line.at(x)) for x in ticks]
    w = [line.weight(x) for x in ticks]
    elbow, hand = between(keys, line.at(t - 0.2 - 0.3 * h)), between(keys, line.at(t - 0.3 - 0.4 * h))
    src = {name: k[p][name] for name, p in PARTS.items()}
    src["wrist"] = hand["wrist"]
    src["j"] = (elbow["j"][0], elbow["j"][1], k[2]["j"][2])
    base = carry if carry is not None and t < line.gather else REST

    def mix(a, b, f):
        return tuple(x + (y - x) * f for x, y in zip(a, b)) if isinstance(b, tuple) else a + (b - a) * f

    out = {"t": t / total}
    for name, p in PARTS.items():
        out[name] = mix(base[name], src[name], w[p])
    out["j"] = tuple(base["j"][i] + (src["j"][i] - base["j"][i]) * w[2 if i == 2 else 0] for i in range(3))
    return out, line.spin(t)


# ----------------------------------------------------------------------------- preview
MOVES = Path(__file__).resolve().parents[2] / "src/main/resources/data/projectzero/movesets"
JAVA = Path(__file__).resolve().parents[2] / "src/main/java/com/projectzero/client/anim/PlayerPoses.java"
BLADES = {"dagger": 7, "spear": 22, "rapier": 15, "short_sword": 11, "longsword": 14, "katana": 17, "mace": 10,
          "axe": 11}


def shipped_poses():
    """The poses as the game has them, read back out of PlayerPoses.java (off hands and aims already solved)."""
    src = JAVA.read_text()
    num = r"-?\d*\.?\d+"
    rows = {n: [float(x) for x in re.findall(num, v.replace("F", ""))]
            for n, v in re.findall(r"^        joints\((\w+), ([^)]*)\);", src, re.M)}
    cocks = {n: [float(x) for x in re.findall(num, v.replace("F", ""))]
             for n, v in re.findall(r"^        wrists\((\w+), ([^)]*)\);", src, re.M)}
    out = {}
    for name, body in re.findall(r"Key\[\] (\w+) = \{(.*?)\};", src, re.S):
        keys = []
        for args, brace in re.findall(r"\bk\(([^)]*)\)(, [^)]*\))?", body):
            v = [float(x) for x in re.findall(num, args.replace("F", ""))]
            b = [float(x) for x in re.findall(num, brace.replace("F", ""))] if brace else [0.0, 0.0, 0.0]
            i = len(keys)
            keys.append(sp.K(v[0], tuple(v[1:4]), tuple(v[4:7]), body=v[7], lean=v[8], pitch=b[0], rleg=b[1], lleg=b[2],
                             fp=tuple(v[9:15]), j=tuple(rows[name][i * 3:i * 3 + 3]) if name in rows else (0.0, 0.0, 0.0),
                             wrist=cocks[name][i] if name in cocks else 0.0))
        out[name] = keys
    return out


def load(name):
    weapon, move = name.split(":")
    data = json.loads((MOVES / f"{weapon}.json").read_text())
    m = data.get("moves", data)
    m = m[move] if isinstance(m, dict) else next(x for x in m if x["id"] == move)
    return m["pose"], m["windup"], m["active"], m["recovery"], m.get("cancel_from", m["recovery"])


def draw(root, tex, pose, spin, view=(140, -10)):
    """render_frame with a ready-made pose: weights are already in it, so play it at full weight."""
    keys = [dict(pose, t=0.0), dict(pose, t=1.0)]
    old, sp.SPIN = sp.SPIN, {"": (0.0, 1.0)}
    smooth_inv, sp.smooth = sp.smooth, (lambda x: x)
    weight, sp.weight = sp.weight, (lambda t, k: 1.0)
    sample, sp.sample = sp.sample, (lambda k, t: pose)
    try:
        return sp.render_frame(root, tex, "", keys, (spin % 360) / 360, view)
    finally:
        sp.SPIN, sp.smooth, sp.weight, sp.sample = old, smooth_inv, weight, sample


def before(anim, keys, total, t):
    """The old playback: fixed key times, every part together, easing out of every key."""
    s, w = sp.sample(keys, t / total), sp.weight(t / total, keys)
    out = {k: tuple(x * w for x in v) if isinstance(v, tuple) else v * w for k, v in s.items() if k != "aim"}
    x = clamp((t / total - 0.30) / 0.32)
    return out, 360 * smooth(x) if anim in SPINS else 0.0


def chain(names, poses, step=0.5):
    """Every half tick of a combo as (label, before, after); each move cuts in as early as the game allows."""
    out, carry = [], None
    for i, name in enumerate(names):
        anim, wu, ac, rec, cancel = load(name)
        keys, total = poses[anim], wu + ac + rec
        stop = total if i == len(names) - 1 else wu + ac + cancel
        t = 0.0
        while t < stop:
            new = frame(anim, keys, wu, ac, total, t, carry)
            label = "wind-up" if t < wu else "HIT" if t < wu + ac else "recovery"
            out.append((f"{name}  {label}", before(anim, keys, total, t), new))
            t += step
        carry = frame(anim, keys, wu, ac, total, stop, carry)[0]
    return out


def main():
    out = Path(sys.argv[1]) if len(sys.argv) > 1 else Path("/tmp/pose_timing")
    out.mkdir(parents=True, exist_ok=True)
    combos = [a.split("+") for a in sys.argv[2:]] or [["greatsword:light_1", "greatsword:light_2", "greatsword:heavy"]]
    poses = shipped_poses()
    for combo in combos:
        root = sp.build(BLADES.get(combo[0].split(":")[0], 20))
        tex = sp.paint(root)
        frames = []
        for label, old, new in chain(combo, poses):
            a, b = draw(root, tex, *old), draw(root, tex, *new)
            img = Image.new("RGB", (a.width * 2, a.height + 20), (24, 26, 32))
            img.paste(a, (0, 20))
            img.paste(b, (a.width, 20))
            d = ImageDraw.Draw(img)
            d.text((6, 4), "before", fill=(170, 170, 180))
            d.text((a.width + 6, 4), "after   " + label, fill=(255, 214, 120))
            frames.append(img)
        frames += [frames[-1]] * 16
        # A tick is 50 ms; half ticks at 30 ms play a little slower than the game (GIFs round to 10 ms).
        name = "_".join(c.replace(":", "-") for c in combo)
        frames[0].save(out / f"{name}.gif", save_all=True, append_images=frames[1:], duration=30, loop=0)
        print("wrote", out / f"{name}.gif", len(frames), "frames")


if __name__ == "__main__":
    main()
