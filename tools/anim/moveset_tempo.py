"""Gives every weapon class its own attack speed and makes every swing a commitment (owner 2026-12-14:
"in souls games we also can't spam the hit because of animations, which gives it weight, so each weapon
also has its attacking speed").

For each data/projectzero/movesets/<class>.json the whole moveset is retimed so its first light attack
lasts TEMPO[class] ticks (wind-up, active and recovery scale together, so the poses keep their beats),
and cancel_from is set late in the recovery: a light attack can chain only after ~65% of its recovery,
heavies and charged attacks only after ~85%. Clicking faster than that only buffers one input.

Idempotent: re-running with the same table changes nothing. Run from the repo root:
  python3 tools/anim/moveset_tempo.py
"""
import json
import math
from pathlib import Path

DIR = Path("src/main/resources/data/projectzero/movesets")

# Ticks for the first light attack (20 ticks = 1 s). Fast, light weapons first; the heavy two-handers last.
TEMPO = {
    "fist": 9, "gauntlet": 10, "improvised": 11, "dagger": 10, "twin_daggers": 10, "rapier": 11, "wand": 12, "short_sword": 12,
    "katana": 14, "curved_blade": 14, "longsword": 15, "whip": 15, "staff": 15, "tool": 15,
    "spear": 16, "axe": 18, "scythe": 21, "greatsword": 24, "great_axe": 26, "hammer": 26,
}
LIGHT_CANCEL = 0.65
HEAVY_CANCEL = 0.85


def main():
    for path in sorted(DIR.glob("*.json")):
        cls = path.stem
        if cls not in TEMPO:
            print("skip", cls)
            continue
        d = json.loads(path.read_text())
        moves = d["moves"]
        first = moves[d["light_chain"][0]]
        total = first["windup"] + first["active"] + first["recovery"]
        f = TEMPO[cls] / total
        lights = set(d["light_chain"]) | set(d.get("gauntlet_chain", [])) | set(d.get("mastery_moves", []))
        lights |= {d.get("running"), d.get("jumping")}
        for name, m in moves.items():
            if abs(f - 1.0) > 0.02:
                w = max(1, round(m["windup"] * f))
                a = max(1, round(m["active"] * f))
                t = max(w + a + 2, round((m["windup"] + m["active"] + m["recovery"]) * f))
                m["windup"], m["active"], m["recovery"] = w, a, t - w - a
            share = LIGHT_CANCEL if name in lights else HEAVY_CANCEL
            m["cancel_from"] = max(1, math.ceil(m["recovery"] * share))
        path.write_text(json.dumps(d, indent=2) + "\n")
        print(f"{cls:13s} x{f:.2f}  light {TEMPO[cls]}t")


if __name__ == "__main__":
    main()
