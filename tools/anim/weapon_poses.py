"""Per-weapon movesets (owner playtest 2026-12-14): every weapon type gets its own whole-body moves.

Jaime: "the combat animations are janky and aren't well thought of, no exaggeration and interaction with the
surroundings; why is there a smash with hands animation for sword? blades, heavy swords, rapiers, spears,
daggers, katanas etc. should all have different animations."

Built on tools/anim/souls_poses.py (same key format, the same off-hand grip solver and preview renderer).
Every move follows the same beats, taken as ideas from the learning set (the "make a sword hit feel heavy"
breakdown and the anime slash clips), never copied:
  anticipation  - the body loads the other way first (hips and shoulders turned back, weight on the back leg);
  hold          - a short beat at the top so the eye reads the wind-up;
  snap          - the strike covers most of its arc in one or two frames;
  overshoot     - the arm and body carry past the target (follow-through), the front knee takes the weight;
  settle        - a slow return, never a pop back to idle.
Body motion the limbs can't do (spins, hops, dashes) is listed in MOTION and played by PlayerAnimEvents;
the real forward travel comes from each move's "step" in data/projectzero/movesets.

Run:  python3 tools/anim/weapon_poses.py [out_dir]
"""
from __future__ import annotations

import math
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import souls_poses as sp  # noqa: E402
from souls_poses import K  # noqa: E402

def A(aim, key):
    """Key whose main arm (and elbow) is solved so the blade points along aim = (right, up, forward)."""
    key["aim"] = aim
    return key


GUARD = (-0.95, -0.35, -0.15)      # one-handed off arm: up in front of the chest as a guard
BACK = (0.55, 0.25, -0.35)         # off arm thrown back for balance on a big one-handed strike
FENCE = (-2.35, -0.40, -0.55)      # rapier off hand raised behind the head
CHIN = (-1.20, 0.40, 0.0)           # boxing: the other fist stays by the chin (elbow about 1.8)
SHIELD = (-1.35, 0.55, 0.05)       # shield arm: forearm across the chest, shield face forward (mace and shield)

POSES = {
    # ------------------------------------------------------------------ one-handed sword (longsword)
    # Light 1: high over the right shoulder, held, then a diagonal cut to low left; the off arm swings back.
    "SWORD_CUT_DIAG": [
        K(0.10, (-2.45, 0.85, 0.55), GUARD, body=0.85, lean=-5, pitch=-0.10, rleg=0.30, lleg=-0.20,
          fp=(0.25, 0.25, 0.10, 40, 35, -35), j=(0.60, 1.00, 0.30)),
        K(0.28, (-2.70, 0.95, 0.60), GUARD, body=1.00, lean=-8, pitch=-0.15, rleg=0.35, lleg=-0.30,
          fp=(0.30, 0.35, 0.15, 50, 45, -40), j=(0.80, 1.00, 0.40)),
        K(0.38, (-0.30, -0.70, 0.15), BACK, body=-0.85, lean=13, pitch=0.28, rleg=0.40, lleg=-0.60,
          fp=(-0.25, -0.30, -0.10, -45, -55, 40), j=(0.05, 0.50, 0.70)),
        K(0.54, (0.25, -0.95, 0.10), BACK, body=-1.10, lean=14, pitch=0.30, rleg=0.42, lleg=-0.62,
          fp=(-0.30, -0.40, -0.05, -60, -65, 40), j=(0.05, 0.50, 0.75)),
        K(0.86, (-0.35, -0.45, 0.10), GUARD, body=-0.40, lean=4, pitch=0.10, rleg=0.18, lleg=-0.20,
          fp=(-0.15, -0.20, 0, -30, -35, 25), j=(0.30, 0.90, 0.30)),
    ],
    # Light 2: from low left back up to high right (a rising backhand), weight shifts onto the right foot.
    "SWORD_CUT_RISE": [
        K(0.10, (0.30, -0.95, 0.10), GUARD, body=-1.10, lean=10, pitch=0.22, rleg=0.38, lleg=-0.45,
          fp=(-0.30, -0.40, 0, -55, -60, 40), j=(0.05, 0.90, 0.60)),
        K(0.26, (0.45, -1.05, 0.10), GUARD, body=-1.25, lean=12, pitch=0.28, rleg=0.42, lleg=-0.50,
          fp=(-0.35, -0.45, 0, -60, -65, 40), j=(0.05, 0.90, 0.70)),
        K(0.36, (-1.65, 0.75, 0.45), BACK, body=0.75, lean=-3, pitch=-0.08, rleg=-0.40, lleg=0.35,
          fp=(0.30, 0.20, 0.05, 30, 55, -40), j=(0.25, 0.50, 0.40)),
        K(0.52, (-2.45, 0.95, 0.55), BACK, body=1.05, lean=-6, pitch=-0.14, rleg=-0.45, lleg=0.42,
          fp=(0.32, 0.30, 0.10, 45, 60, -40), j=(0.55, 0.50, 0.45)),
        K(0.86, (-1.85, 0.45, 0.30), GUARD, body=0.40, lean=0, pitch=0.0, rleg=-0.15, lleg=0.15,
          fp=(0.15, 0.15, 0.05, 20, 25, -15), j=(0.60, 0.90, 0.25)),
    ],
    # Light 3: a deep lunge thrust. Sword pulled back to the hip, then the whole body drives the point out.
    # Thrust keys lock the arm out at shoulder height with the wrist cocked (wrist=), see the rapier note.
    "SWORD_LUNGE": [
        K(0.12, (0.65, 0.30, 0.20), (-0.80, -0.30, -0.15), body=0.70, lean=-6, pitch=-0.05, rleg=0.45, lleg=-0.15,
          fp=(0.05, -0.05, 0.35, 0, 0, 0), j=(1.30, 0.90, 0.45)),
        K(0.30, (0.75, 0.35, 0.20), (-0.85, -0.30, -0.15), body=0.80, lean=-8, pitch=-0.08, rleg=0.50, lleg=-0.18,
          fp=(0.05, -0.05, 0.40, 0, 0, 0), j=(1.40, 0.90, 0.60)),
        K(0.40, (-1.50, -0.05, 0.0), BACK, body=-0.55, lean=20, pitch=0.15, rleg=0.75, lleg=-0.90,
          fp=(0.0, 0.05, -0.50, -50, 0, 0), j=(0.0, 0.50, 0.90), wrist=1.40),
        K(0.62, (-1.45, -0.05, 0.0), BACK, body=-0.50, lean=18, pitch=0.12, rleg=0.70, lleg=-0.85,
          fp=(0.0, 0.05, -0.48, -48, 0, 0), j=(0.0, 0.50, 0.85), wrist=1.40),
        K(0.88, (-0.60, -0.10, 0.0), GUARD, body=-0.15, lean=5, pitch=0.04, rleg=0.25, lleg=-0.30,
          fp=(0.0, 0.0, -0.20, -15, 0, 0), j=(0.30, 0.90, 0.35), wrist=0.60),
    ],
    # Heavy: one-handed overhead chop. Rise onto the toes with the blade straight up, then drop the body with it.
    "SWORD_OVERHEAD": [
        K(0.12, (-2.95, 0.15, 0.15), (-0.40, 0.0, -0.40), body=0.15, lean=-10, pitch=-0.22, rleg=0.25, lleg=-0.25,
          fp=(0.10, 0.45, 0.20, 65, 10, -10), j=(0.60, 0.60, 0.20)),
        K(0.36, (-3.15, 0.15, 0.15), (-0.30, 0.0, -0.45), body=0.20, lean=-13, pitch=-0.28, rleg=0.30, lleg=-0.30,
          fp=(0.10, 0.50, 0.25, 70, 5, -5), j=(0.90, 0.60, 0.25)),
        K(0.46, (-0.10, -0.15, 0.05), BACK, body=-0.20, lean=24, pitch=0.50, rleg=0.60, lleg=-0.70,
          fp=(0.0, -0.45, -0.10, -80, 0, 0), j=(0.05, 0.40, 1.00)),
        K(0.68, (0.05, -0.15, 0.05), BACK, body=-0.20, lean=22, pitch=0.48, rleg=0.58, lleg=-0.66,
          fp=(0.0, -0.45, -0.10, -78, 0, 0), j=(0.05, 0.40, 0.95)),
        K(0.92, (-0.40, -0.10, 0.05), GUARD, body=0.0, lean=6, pitch=0.15, rleg=0.20, lleg=-0.25,
          fp=(0.0, -0.20, 0, -35, 0, 0), j=(0.30, 0.90, 0.40)),
    ],
    # Charged: a leaping cleave. Coil low with the blade behind the hip, spring (MOTION hops the body),
    # the blade comes over the head at the top of the jump and is driven into the ground on landing.
    "SWORD_LEAP_CLEAVE": [
        K(0.10, (0.70, 0.55, 0.35), (-0.60, -0.20, -0.30), body=0.80, lean=12, pitch=0.25, rleg=0.60, lleg=-0.35,
          fp=(0.10, -0.10, 0.30, -10, 30, 0), j=(0.40, 0.90, 1.20)),
        K(0.26, (0.80, 0.60, 0.35), (-0.60, -0.20, -0.30), body=0.90, lean=15, pitch=0.30, rleg=0.65, lleg=-0.40,
          fp=(0.10, -0.10, 0.35, -10, 30, 0), j=(0.40, 0.90, 1.40)),
        K(0.40, (-3.05, 0.20, 0.20), (-2.40, 0.0, 0.40), body=0.10, lean=-12, pitch=-0.25, rleg=-0.80, lleg=0.25,
          fp=(0.10, 0.50, 0.25, 70, 5, -5), j=(0.70, 0.50, 1.30)),
        K(0.54, (-0.05, -0.10, 0.05), BACK, body=-0.15, lean=28, pitch=0.60, rleg=0.75, lleg=-0.80,
          fp=(0.0, -0.45, -0.10, -82, 0, 0), j=(0.05, 0.40, 1.40)),
        K(0.74, (0.05, -0.10, 0.05), BACK, body=-0.15, lean=26, pitch=0.55, rleg=0.72, lleg=-0.78,
          fp=(0.0, -0.45, -0.10, -80, 0, 0), j=(0.05, 0.40, 1.35)),
        K(0.94, (-0.40, -0.10, 0.05), GUARD, body=0.0, lean=6, pitch=0.15, rleg=0.20, lleg=-0.25,
          fp=(0.0, -0.20, 0, -35, 0, 0), j=(0.30, 0.90, 0.45)),
    ],

    # ------------------------------------------------------------------ short blade (fast, flat, flowing)
    # Light 1: a flat cut at chest height, right to left, the hips whip round ahead of the arm.
    "BLADE_CUT_FLAT": [
        K(0.10, (-0.75, 1.20, 0.50), GUARD, body=0.95, lean=2, pitch=0.05, rleg=0.35, lleg=-0.25,
          fp=(0.35, -0.05, 0.05, 0, 70, -15), j=(0.30, 1.00, 0.40)),
        K(0.22, (-0.80, 1.30, 0.55), GUARD, body=1.10, lean=3, pitch=0.06, rleg=0.38, lleg=-0.28,
          fp=(0.40, -0.05, 0.05, 0, 80, -15), j=(0.35, 1.00, 0.50)),
        K(0.32, (-0.80, -1.10, 0.10), BACK, body=-1.00, lean=10, pitch=0.10, rleg=0.30, lleg=-0.50,
          fp=(-0.35, -0.10, -0.05, 0, -70, 15), j=(0.05, 0.50, 0.55)),
        K(0.50, (-0.70, -1.35, 0.10), BACK, body=-1.20, lean=11, pitch=0.12, rleg=0.30, lleg=-0.52,
          fp=(-0.40, -0.10, -0.05, 0, -80, 15), j=(0.05, 0.50, 0.55)),
        K(0.86, (-0.50, -0.60, 0.10), GUARD, body=-0.40, lean=4, pitch=0.04, rleg=0.15, lleg=-0.20,
          fp=(-0.20, -0.05, 0, 0, -40, 10), j=(0.25, 1.00, 0.30)),
    ],
    # Light 2: the return cut, left to right, backhand, stepping across.
    "BLADE_CUT_BACK": [
        K(0.10, (-0.75, -1.25, 0.10), GUARD, body=-1.10, lean=6, pitch=0.08, rleg=0.20, lleg=-0.40,
          fp=(-0.40, -0.10, -0.05, 0, -80, 15), j=(0.10, 1.00, 0.45)),
        K(0.22, (-0.80, -1.35, 0.10), GUARD, body=-1.20, lean=7, pitch=0.08, rleg=0.22, lleg=-0.42,
          fp=(-0.40, -0.10, -0.05, 0, -85, 15), j=(0.10, 1.00, 0.50)),
        K(0.32, (-0.85, 1.15, 0.50), BACK, body=1.00, lean=8, pitch=0.08, rleg=-0.45, lleg=0.30,
          fp=(0.35, -0.05, 0.05, 0, 70, -15), j=(0.10, 0.50, 0.50)),
        K(0.50, (-0.75, 1.40, 0.60), BACK, body=1.25, lean=9, pitch=0.10, rleg=-0.48, lleg=0.32,
          fp=(0.40, -0.05, 0.05, 0, 85, -15), j=(0.10, 0.50, 0.50)),
        K(0.86, (-0.55, 0.50, 0.30), GUARD, body=0.40, lean=3, pitch=0.03, rleg=-0.15, lleg=0.12,
          fp=(0.20, -0.05, 0, 0, 40, -10), j=(0.25, 1.00, 0.30)),
    ],
    # Light 3: a spinning cut (MOTION turns the body once round), blade and off arm flung wide.
    "BLADE_SPIN_CUT": [
        K(0.10, (-0.50, 1.20, 0.55), (-0.40, -1.10, -0.50), body=1.00, lean=6, pitch=0.10, rleg=0.45, lleg=-0.35,
          fp=(0.35, -0.15, 0.05, -10, 70, -20), j=(0.15, 0.30, 0.60)),
        K(0.24, (-0.55, 1.30, 0.60), (-0.40, -1.20, -0.55), body=1.15, lean=8, pitch=0.12, rleg=0.50, lleg=-0.40,
          fp=(0.40, -0.15, 0.05, -10, 80, -20), j=(0.15, 0.30, 0.75)),
        K(0.36, (-1.20, 0.30, 1.30), (-1.10, -0.20, -1.20), body=0.10, lean=8, pitch=0.12, rleg=0.30, lleg=-0.30,
          fp=(0.0, -0.10, -0.15, 0, -10, -10), j=(0.05, 0.10, 0.65)),
        K(0.60, (-1.20, 0.25, 1.30), (-1.10, -0.20, -1.20), body=0.05, lean=8, pitch=0.12, rleg=0.30, lleg=-0.30,
          fp=(-0.30, -0.15, -0.10, 0, -70, 10), j=(0.05, 0.10, 0.70)),
        K(0.88, (-0.40, -0.50, 0.15), GUARD, body=-0.40, lean=5, pitch=0.08, rleg=0.20, lleg=-0.25,
          fp=(-0.15, -0.20, 0, -20, -40, 20), j=(0.20, 1.00, 0.40)),
    ],
    # Heavy: a cross cut, high right to low left, then straight back up high left to low right.
    "BLADE_CROSS_CUT": [
        K(0.10, (-2.50, 0.85, 0.55), GUARD, body=0.85, lean=-5, pitch=-0.10, rleg=0.30, lleg=-0.25,
          fp=(0.25, 0.25, 0.10, 40, 35, -35), j=(0.60, 1.00, 0.35)),
        K(0.28, (-0.25, -0.75, 0.15), BACK, body=-0.85, lean=12, pitch=0.25, rleg=0.40, lleg=-0.55,
          fp=(-0.25, -0.30, -0.10, -45, -55, 40), j=(0.05, 0.50, 0.65)),
        K(0.40, (-2.55, -0.85, -0.25), GUARD, body=-0.90, lean=-4, pitch=-0.10, rleg=0.35, lleg=-0.50,
          fp=(-0.25, 0.25, 0.10, 40, -35, 35), j=(0.60, 1.00, 0.50)),
        K(0.54, (-0.20, 0.80, 0.45), BACK, body=0.85, lean=14, pitch=0.28, rleg=-0.50, lleg=0.40,
          fp=(0.25, -0.30, -0.10, -45, 55, -40), j=(0.05, 0.50, 0.70)),
        K(0.70, (0.15, 1.00, 0.50), BACK, body=1.05, lean=13, pitch=0.26, rleg=-0.50, lleg=0.40,
          fp=(0.30, -0.40, -0.05, -60, 65, -40), j=(0.05, 0.50, 0.70)),
        K(0.92, (-0.40, 0.30, 0.20), GUARD, body=0.30, lean=4, pitch=0.08, rleg=-0.15, lleg=0.12,
          fp=(0.15, -0.20, 0, -30, 30, -20), j=(0.30, 1.00, 0.35)),
    ],
    # Charged: dash cut. Crouched low with the blade trailing behind the hip, then a burst forward (the move's
    # step carries the body several blocks) finishing with the blade out wide on the far side.
    "BLADE_DASH_CUT": [
        K(0.10, (0.70, 0.75, 0.45), (-0.70, -0.40, -0.30), body=1.00, lean=16, pitch=0.30, rleg=0.75, lleg=-0.30,
          fp=(0.30, -0.10, 0.30, -10, 50, -10), j=(0.30, 1.00, 1.30)),
        K(0.30, (0.80, 0.80, 0.50), (-0.70, -0.40, -0.30), body=1.10, lean=18, pitch=0.34, rleg=0.80, lleg=-0.35,
          fp=(0.30, -0.10, 0.35, -10, 55, -10), j=(0.30, 1.00, 1.45)),
        K(0.40, (-0.85, -1.20, 0.10), (0.70, 0.40, -0.40), body=-1.15, lean=24, pitch=0.30, rleg=0.90, lleg=-1.00,
          fp=(-0.40, -0.10, -0.05, 0, -80, 15), j=(0.05, 0.30, 1.10)),
        K(0.66, (-0.80, -1.40, 0.10), (0.70, 0.40, -0.40), body=-1.30, lean=20, pitch=0.26, rleg=0.85, lleg=-0.95,
          fp=(-0.40, -0.10, -0.05, 0, -85, 15), j=(0.05, 0.30, 1.05)),
        K(0.92, (-0.50, -0.70, 0.10), GUARD, body=-0.50, lean=6, pitch=0.08, rleg=0.25, lleg=-0.30,
          fp=(-0.20, -0.05, 0, 0, -40, 10), j=(0.25, 1.00, 0.40)),
    ],

    # ------------------------------------------------------------------ katana (two hands, draw cuts)
    # Light 1: a draw cut. The hand starts on the grip at the left hip (blade still in the scabbard),
    # the off hand on the scabbard mouth, then the blade leaves the sheath in one flat cut to the right.
    "KATANA_DRAW": [
        K(0.10, (0.10, -0.95, 0.10), (0.20, -0.55, 0.20), body=-0.55, lean=10, pitch=0.18, rleg=0.55, lleg=-0.25,
          fp=(-0.25, -0.35, 0.30, -80, -60, 40), j=(0.90, 0.80, 0.80)),
        K(0.28, (0.15, -1.00, 0.10), (0.20, -0.55, 0.20), body=-0.65, lean=13, pitch=0.22, rleg=0.60, lleg=-0.30,
          fp=(-0.25, -0.35, 0.30, -80, -65, 40), j=(0.95, 0.80, 0.95)),
        K(0.36, (-1.15, 1.20, 0.65), (0.35, -0.30, -0.10), body=0.95, lean=16, pitch=0.20, rleg=0.70, lleg=-0.80,
          fp=(0.40, -0.05, 0.05, 0, 80, -15), j=(0.05, 0.60, 0.90)),
        K(0.58, (-1.10, 1.40, 0.70), (0.35, -0.30, -0.10), body=1.15, lean=15, pitch=0.18, rleg=0.68, lleg=-0.78,
          fp=(0.40, -0.05, 0.05, 0, 85, -15), j=(0.05, 0.60, 0.85)),
        K(0.88, (-1.30, 0.20, 0.25), (-1.10, -0.10, 0.0), body=0.15, lean=3, pitch=0.03, rleg=0.20, lleg=-0.20,
          fp=(0.05, 0.10, 0, 10, 10, -5), j=(0.80, 0.90, 0.30)),
    ],
    # Light 2: two-handed diagonal from high right to low left (both hands on the long grip).
    "KATANA_KESA": [
        K(0.10, (-2.70, 0.65, 0.40), (-2.40, 0.30, 0.0), body=0.70, lean=-5, pitch=-0.12, rleg=0.30, lleg=-0.30,
          fp=(0.25, 0.25, 0.10, 40, 35, -35), j=(0.55, 0.90, 0.30)),
        K(0.26, (-2.90, 0.75, 0.45), (-2.55, 0.30, 0.0), body=0.85, lean=-7, pitch=-0.16, rleg=0.35, lleg=-0.40,
          fp=(0.30, 0.35, 0.15, 50, 45, -40), j=(0.70, 1.00, 0.40)),
        K(0.36, (-0.20, -0.55, 0.15), (-0.30, -0.30, 0.0), body=-0.70, lean=14, pitch=0.30, rleg=0.45, lleg=-0.60,
          fp=(-0.25, -0.30, -0.10, -45, -55, 40), j=(0.10, 0.50, 0.75)),
        K(0.56, (0.25, -0.80, 0.10), (0.15, -0.45, 0.0), body=-0.95, lean=14, pitch=0.30, rleg=0.45, lleg=-0.58,
          fp=(-0.30, -0.40, -0.05, -60, -65, 40), j=(0.05, 0.40, 0.78)),
        K(0.88, (-1.10, -0.20, 0.10), (-1.0, -0.1, 0.0), body=-0.25, lean=4, pitch=0.08, rleg=0.15, lleg=-0.20,
          fp=(-0.05, 0.0, 0, 0, -10, 5), j=(0.60, 0.80, 0.30)),
    ],
    # Light 3: rising cut from low left to high right, both hands, stepping through.
    "KATANA_RISE": [
        K(0.10, (0.30, -0.85, 0.10), (0.20, -0.50, 0.0), body=-1.00, lean=10, pitch=0.24, rleg=0.40, lleg=-0.50,
          fp=(-0.30, -0.40, 0, -55, -60, 40), j=(0.05, 0.40, 0.70)),
        K(0.26, (0.40, -0.95, 0.10), (0.25, -0.55, 0.0), body=-1.15, lean=12, pitch=0.28, rleg=0.45, lleg=-0.55,
          fp=(-0.35, -0.45, 0, -60, -65, 40), j=(0.05, 0.40, 0.80)),
        K(0.36, (-1.60, 0.70, 0.45), (-1.40, 0.30, 0.0), body=0.70, lean=-2, pitch=-0.06, rleg=-0.50, lleg=0.40,
          fp=(0.30, 0.20, 0.05, 30, 55, -40), j=(0.25, 0.80, 0.50)),
        K(0.54, (-2.40, 0.85, 0.50), (-2.10, 0.30, 0.0), body=0.95, lean=-5, pitch=-0.12, rleg=-0.52, lleg=0.45,
          fp=(0.32, 0.30, 0.10, 45, 60, -40), j=(0.55, 0.90, 0.50)),
        K(0.88, (-1.20, 0.15, 0.15), (-1.05, -0.05, 0.0), body=0.10, lean=2, pitch=0.02, rleg=-0.10, lleg=0.10,
          fp=(0.05, 0.05, 0, 10, 10, -5), j=(0.70, 0.85, 0.30)),
    ],
    # Heavy: straight overhead cut (jodan). The blade goes straight up and back, the body rises, then
    # drops with a stamp of the front foot as the blade comes straight down the centre line.
    "KATANA_OVERHEAD": [
        K(0.12, (-3.00, 0.05, 0.10), (-2.85, 0.0, 0.0), body=0.05, lean=-9, pitch=-0.20, rleg=0.30, lleg=-0.30,
          fp=(0.0, 0.45, 0.20, 70, 0, 0), j=(0.60, 0.80, 0.25)),
        K(0.34, (-3.15, 0.05, 0.10), (-3.00, 0.0, 0.0), body=0.05, lean=-12, pitch=-0.25, rleg=0.35, lleg=-0.35,
          fp=(0.0, 0.50, 0.25, 75, 0, 0), j=(0.90, 1.00, 0.30)),
        K(0.44, (-0.25, -0.05, 0.05), (-0.25, 0.0, 0.0), body=-0.05, lean=20, pitch=0.42, rleg=0.65, lleg=-0.65,
          fp=(0.0, -0.40, -0.10, -75, 0, 0), j=(0.05, 0.30, 0.95)),
        K(0.66, (-0.15, -0.05, 0.05), (-0.15, 0.0, 0.0), body=-0.05, lean=18, pitch=0.40, rleg=0.62, lleg=-0.62,
          fp=(0.0, -0.40, -0.10, -72, 0, 0), j=(0.05, 0.30, 0.90)),
        K(0.92, (-1.10, 0.0, 0.05), (-1.0, 0.0, 0.0), body=0.0, lean=4, pitch=0.08, rleg=0.20, lleg=-0.20,
          fp=(0.0, 0.0, 0, 0, 0, 0), j=(0.60, 0.80, 0.35)),
    ],
    # Charged: flash step. Crouched at the scabbard for the charge, then the body is through the enemy in an
    # instant (big step) and ends with the blade out to the side behind; a slow flick and re-sheath to close.
    "KATANA_FLASH": [
        K(0.10, (0.10, -1.00, 0.10), (0.20, -0.55, 0.20), body=-0.70, lean=20, pitch=0.35, rleg=0.85, lleg=-0.30,
          fp=(-0.25, -0.35, 0.30, -80, -65, 40), j=(0.95, 0.80, 1.40)),
        K(0.30, (0.15, -1.05, 0.10), (0.20, -0.55, 0.20), body=-0.80, lean=24, pitch=0.40, rleg=0.90, lleg=-0.35,
          fp=(-0.25, -0.35, 0.30, -80, -70, 40), j=(1.00, 0.80, 1.55)),
        K(0.38, (-0.70, 1.55, 0.80), (0.60, 0.30, -0.50), body=1.25, lean=26, pitch=0.30, rleg=0.95, lleg=-1.05,
          fp=(0.40, -0.10, 0.10, -10, 90, -15), j=(0.05, 0.30, 1.20)),
        K(0.66, (-0.60, 1.60, 0.85), (0.60, 0.30, -0.50), body=1.30, lean=22, pitch=0.26, rleg=0.90, lleg=-1.00,
          fp=(0.40, -0.10, 0.10, -10, 92, -15), j=(0.05, 0.30, 1.15)),
        K(0.80, (0.30, 0.60, 0.30), (0.20, -0.40, 0.15), body=0.20, lean=8, pitch=0.10, rleg=0.35, lleg=-0.40,
          fp=(0.10, -0.30, 0.10, -70, 30, 10), j=(0.40, 0.80, 0.60)),
        K(0.96, (0.10, -0.90, 0.10), (0.20, -0.55, 0.20), body=-0.30, lean=3, pitch=0.05, rleg=0.10, lleg=-0.10,
          fp=(-0.25, -0.35, 0.30, -80, -60, 40), j=(0.90, 0.80, 0.25)),
    ],

    # ------------------------------------------------------------------ rapier (side-on, point first)
    # The sword arm leads every rapier move: en garde it is half out in front with the point up at the
    # opponent's eyes, and every thrust locks it out at shoulder height with the wrist cocked so the blade
    # runs on from the arm (wrist=). Owner playtest 2026-12-21: the first set kept the fist at the hip with
    # the blade square to the forearm, so from behind the rapier hid end-on behind the body and the moves
    # read as the raised empty off hand doing the work.
    # Light 1: the lunge. En garde side-on with the off hand up behind; the back leg straightens and the
    # front foot shoots forward, the arm extends before the body follows.
    "RAPIER_LUNGE": [
        K(0.10, (-0.95, 0.25, 0.10), FENCE, body=0.85, lean=-2, pitch=0.0, rleg=0.40, lleg=-0.20,
          fp=(0.05, -0.05, 0.25, -10, 0, 0), j=(0.80, 1.40, 0.55), wrist=0.85),
        K(0.24, (-0.85, 0.30, 0.10), FENCE, body=0.90, lean=-4, pitch=-0.03, rleg=0.45, lleg=-0.22,
          fp=(0.05, -0.05, 0.30, -5, 0, 0), j=(0.95, 1.40, 0.65), wrist=0.80),
        K(0.34, (-1.55, -0.10, 0.0), (0.45, 0.30, -0.50), body=0.55, lean=22, pitch=0.12, rleg=-0.95, lleg=0.85,
          fp=(0.0, 0.05, -0.55, -50, 0, 0), j=(0.0, 0.20, 1.00), wrist=1.40),
        K(0.58, (-1.50, -0.10, 0.0), (0.45, 0.30, -0.50), body=0.55, lean=20, pitch=0.10, rleg=-0.90, lleg=0.80,
          fp=(0.0, 0.05, -0.52, -48, 0, 0), j=(0.0, 0.20, 0.95), wrist=1.40),
        K(0.88, (-0.90, 0.20, 0.10), FENCE, body=0.85, lean=0, pitch=0.0, rleg=0.30, lleg=-0.15,
          fp=(0.05, -0.05, 0.15, -10, 0, 0), j=(0.80, 1.40, 0.45), wrist=0.85),
    ],
    # Light 2: double touch. Two short extensions, the second a little lower, without stepping out of guard.
    "RAPIER_DOUBLE": [
        K(0.08, (-0.95, 0.25, 0.10), FENCE, body=0.85, lean=0, rleg=0.30, lleg=-0.20,
          fp=(0.05, -0.05, 0.25, -10, 0, 0), j=(0.80, 1.40, 0.50), wrist=0.85),
        K(0.22, (-1.50, -0.05, 0.0), FENCE, body=0.70, lean=12, rleg=-0.30, lleg=0.30,
          fp=(0.0, 0.05, -0.45, -45, 0, 0), j=(0.0, 1.40, 0.60), wrist=1.40),
        K(0.40, (-0.95, 0.25, 0.10), FENCE, body=0.85, lean=2, rleg=0.25, lleg=-0.20,
          fp=(0.05, -0.05, 0.25, -10, 0, 0), j=(0.85, 1.40, 0.55), wrist=0.85),
        K(0.56, (-1.30, -0.10, 0.0), FENCE, body=0.70, lean=15, pitch=0.08, rleg=-0.40, lleg=0.40,
          fp=(0.0, -0.05, -0.50, -55, 0, 0), j=(0.0, 1.40, 0.70), wrist=1.40),
        K(0.88, (-0.90, 0.20, 0.10), FENCE, body=0.85, lean=1, rleg=0.25, lleg=-0.15,
          fp=(0.05, -0.05, 0.15, -10, 0, 0), j=(0.80, 1.40, 0.45), wrist=0.85),
    ],
    # Light 3: a wrist flick cut, high outside to low inside; small arm, fast blade.
    "RAPIER_FLICK": [
        K(0.10, (-1.55, 0.70, 0.45), FENCE, body=0.70, lean=0, rleg=0.30, lleg=-0.20,
          fp=(0.30, 0.20, 0.05, 30, 55, -40), j=(0.40, 1.40, 0.45), wrist=0.30),
        K(0.24, (-1.70, 0.80, 0.50), FENCE, body=0.80, lean=-2, rleg=0.32, lleg=-0.20,
          fp=(0.32, 0.25, 0.05, 35, 60, -40), j=(0.50, 1.40, 0.50), wrist=0.30),
        K(0.32, (-1.10, -0.60, 0.10), FENCE, body=0.30, lean=9, pitch=0.10, rleg=-0.30, lleg=0.25,
          fp=(-0.25, -0.30, -0.10, -45, -55, 40), j=(0.05, 1.40, 0.55), wrist=0.80),
        K(0.52, (-1.00, -0.75, 0.10), FENCE, body=0.20, lean=9, pitch=0.10, rleg=-0.30, lleg=0.25,
          fp=(-0.30, -0.35, -0.05, -55, -60, 40), j=(0.05, 1.40, 0.55), wrist=0.80),
        K(0.88, (-0.90, 0.20, 0.10), FENCE, body=0.85, lean=1, rleg=0.25, lleg=-0.15,
          fp=(0.05, -0.05, 0.15, -10, 0, 0), j=(0.80, 1.40, 0.45), wrist=0.85),
    ],
    # Heavy: rising thrust. Drop low under the guard, then drive the point up and forward from the knees.
    "RAPIER_RISING": [
        K(0.12, (-0.45, 0.25, 0.10), (-0.60, -0.30, -0.30), body=0.80, lean=14, pitch=0.30, rleg=0.75, lleg=-0.45,
          fp=(0.05, -0.15, 0.30, -20, 0, 0), j=(0.60, 1.00, 1.35), wrist=0.90),
        K(0.32, (-0.40, 0.30, 0.10), (-0.60, -0.30, -0.30), body=0.85, lean=16, pitch=0.34, rleg=0.80, lleg=-0.50,
          fp=(0.05, -0.15, 0.35, -20, 0, 0), j=(0.65, 1.00, 1.50), wrist=0.90),
        K(0.42, (-2.05, -0.10, 0.0), FENCE, body=0.40, lean=8, pitch=-0.10, rleg=-0.70, lleg=0.60,
          fp=(0.0, 0.10, -0.50, -25, 0, 0), j=(0.0, 1.40, 0.60), wrist=1.35),
        K(0.66, (-2.10, -0.10, 0.0), FENCE, body=0.40, lean=6, pitch=-0.12, rleg=-0.65, lleg=0.55,
          fp=(0.0, 0.10, -0.48, -22, 0, 0), j=(0.0, 1.40, 0.55), wrist=1.35),
        K(0.90, (-0.90, 0.20, 0.10), FENCE, body=0.85, lean=1, rleg=0.25, lleg=-0.15,
          fp=(0.05, -0.05, 0.15, -10, 0, 0), j=(0.80, 1.40, 0.45), wrist=0.85),
    ],
    # Charged: fleche. Off-balance on purpose: the body falls forward, the back leg passes the front one and
    # the arm is locked out the whole way (the step carries the run).
    "RAPIER_FLECHE": [
        K(0.10, (-0.95, 0.25, 0.10), FENCE, body=0.90, lean=4, rleg=0.45, lleg=-0.25,
          fp=(0.05, -0.05, 0.25, -10, 0, 0), j=(0.85, 1.40, 0.80), wrist=0.85),
        K(0.28, (-0.90, 0.30, 0.10), FENCE, body=0.95, lean=8, pitch=0.08, rleg=0.55, lleg=-0.30,
          fp=(0.05, -0.05, 0.30, -5, 0, 0), j=(0.95, 1.40, 1.00), wrist=0.80),
        K(0.38, (-1.50, -0.10, 0.0), (0.70, 0.40, -0.30), body=0.40, lean=30, pitch=0.20, rleg=0.60, lleg=-0.95,
          fp=(0.0, 0.05, -0.58, -50, 0, 0), j=(0.0, 0.20, 0.70), wrist=1.40),
        K(0.62, (-1.50, -0.10, 0.0), (0.70, 0.40, -0.30), body=0.40, lean=28, pitch=0.18, rleg=-0.95, lleg=0.65,
          fp=(0.0, 0.05, -0.58, -50, 0, 0), j=(0.0, 0.20, 0.70), wrist=1.40),
        K(0.90, (-0.90, 0.20, 0.10), FENCE, body=0.85, lean=2, rleg=0.25, lleg=-0.15,
          fp=(0.05, -0.05, 0.15, -10, 0, 0), j=(0.80, 1.40, 0.45), wrist=0.85),
    ],

    # ------------------------------------------------------------------ spear (two hands on the haft)
    # Light 1: two-handed thrust from the hip, rear hand pushing the butt, a skip step in.
    "SPEAR_THRUST": [
        K(0.12, (0.55, 0.25, 0.15), (0.40, 0.0, 0.0), body=0.75, lean=-4, pitch=0.0, rleg=0.40, lleg=-0.15,
          fp=(0.05, -0.05, 0.35, 0, 0, 0), j=(1.20, 0.80, 0.45)),
        K(0.30, (0.65, 0.30, 0.15), (0.45, 0.0, 0.0), body=0.85, lean=-6, pitch=-0.03, rleg=0.45, lleg=-0.18,
          fp=(0.05, -0.05, 0.40, 0, 0, 0), j=(1.35, 0.80, 0.55)),
        K(0.40, (-0.35, -0.05, 0.0), (-0.20, 0.0, 0.0), body=-0.35, lean=18, pitch=0.12, rleg=0.65, lleg=-0.85,
          fp=(0.0, 0.0, -0.55, 0, 0, 0), j=(0.0, 0.40, 0.85)),
        K(0.62, (-0.30, -0.05, 0.0), (-0.15, 0.0, 0.0), body=-0.30, lean=16, pitch=0.10, rleg=0.60, lleg=-0.80,
          fp=(0.0, 0.0, -0.52, 0, 0, 0), j=(0.0, 0.40, 0.80)),
        K(0.90, (0.20, 0.10, 0.10), (0.20, 0.0, 0.0), body=0.40, lean=3, pitch=0.02, rleg=0.25, lleg=-0.25,
          fp=(0.03, -0.03, 0.15, 0, 0, 0), j=(0.80, 0.70, 0.35)),
    ],
    # Light 3: overhead slam with the haft: spear raised high across the head, then brought down flat.
    "SPEAR_OVERHEAD": [
        K(0.12, (-2.90, 0.20, 0.20), (-2.70, 0.0, 0.0), body=0.25, lean=-9, pitch=-0.20, rleg=0.35, lleg=-0.35,
          fp=(0.10, 0.45, 0.20, 65, 10, -10), j=(0.80, 1.00, 0.35)),
        K(0.34, (-3.10, 0.20, 0.20), (-2.90, 0.0, 0.0), body=0.30, lean=-12, pitch=-0.26, rleg=0.40, lleg=-0.40,
          fp=(0.10, 0.50, 0.25, 70, 5, -5), j=(0.90, 1.00, 0.45)),
        K(0.44, (-0.10, -0.10, 0.05), (-0.10, 0.10, 0.0), body=-0.10, lean=22, pitch=0.50, rleg=0.62, lleg=-0.70,
          fp=(0.0, -0.45, -0.10, -80, 0, 0), j=(0.05, 0.30, 1.00)),
        K(0.66, (0.0, -0.10, 0.05), (0.0, 0.10, 0.0), body=-0.10, lean=20, pitch=0.48, rleg=0.60, lleg=-0.68,
          fp=(0.0, -0.45, -0.10, -78, 0, 0), j=(0.05, 0.30, 0.95)),
        K(0.92, (0.20, 0.10, 0.10), (0.20, 0.0, 0.0), body=0.30, lean=4, pitch=0.05, rleg=0.20, lleg=-0.25,
          fp=(0.03, -0.03, 0.15, 0, 0, 0), j=(0.80, 0.70, 0.40)),
    ],
    # Heavy: drive. A two-step charge thrust, the whole body behind the point, rear leg fully extended.
    "SPEAR_DRIVE": [
        K(0.12, (0.70, 0.30, 0.15), (0.50, 0.0, 0.0), body=0.90, lean=6, pitch=0.12, rleg=0.65, lleg=-0.25,
          fp=(0.05, -0.05, 0.40, 0, 0, 0), j=(1.40, 0.80, 1.00)),
        K(0.34, (0.75, 0.30, 0.15), (0.55, 0.0, 0.0), body=0.95, lean=8, pitch=0.15, rleg=0.70, lleg=-0.30,
          fp=(0.05, -0.05, 0.45, 0, 0, 0), j=(1.45, 0.80, 1.15)),
        K(0.44, (-0.40, -0.05, 0.0), (-0.25, 0.0, 0.0), body=-0.40, lean=28, pitch=0.18, rleg=0.90, lleg=-1.10,
          fp=(0.0, 0.0, -0.60, 0, 0, 0), j=(0.0, 0.40, 1.00)),
        K(0.68, (-0.35, -0.05, 0.0), (-0.20, 0.0, 0.0), body=-0.35, lean=25, pitch=0.16, rleg=0.85, lleg=-1.05,
          fp=(0.0, 0.0, -0.58, 0, 0, 0), j=(0.0, 0.40, 0.95)),
        K(0.92, (0.20, 0.10, 0.10), (0.20, 0.0, 0.0), body=0.40, lean=4, pitch=0.04, rleg=0.25, lleg=-0.30,
          fp=(0.03, -0.03, 0.15, 0, 0, 0), j=(0.80, 0.70, 0.40)),
    ],
    # Charged: skewer. A vault (MOTION hops the body): spear raised point-down at the top, then driven down
    # into the ground in front on landing.
    "SPEAR_SKEWER": [
        K(0.10, (0.60, 0.25, 0.15), (0.45, 0.0, 0.0), body=0.70, lean=14, pitch=0.30, rleg=0.75, lleg=-0.35,
          fp=(0.05, -0.05, 0.35, 0, 0, 0), j=(1.30, 0.80, 1.35)),
        K(0.28, (0.65, 0.25, 0.15), (0.50, 0.0, 0.0), body=0.75, lean=16, pitch=0.34, rleg=0.80, lleg=-0.40,
          fp=(0.05, -0.05, 0.40, 0, 0, 0), j=(1.35, 0.80, 1.50)),
        K(0.42, (-2.70, 0.10, 0.15), (-2.55, 0.0, 0.0), body=0.10, lean=-8, pitch=-0.15, rleg=-0.80, lleg=0.20,
          fp=(0.0, 0.45, 0.20, 70, 0, 0), j=(0.50, 0.70, 1.30)),
        K(0.56, (0.35, -0.05, 0.10), (0.25, 0.0, 0.0), body=0.0, lean=34, pitch=0.55, rleg=0.80, lleg=-0.85,
          fp=(0.0, -0.45, -0.10, -88, 0, 0), j=(0.05, 0.20, 1.45)),
        K(0.78, (0.40, -0.05, 0.10), (0.30, 0.0, 0.0), body=0.0, lean=30, pitch=0.52, rleg=0.78, lleg=-0.82,
          fp=(0.0, -0.45, -0.10, -86, 0, 0), j=(0.05, 0.20, 1.40)),
        K(0.94, (0.20, 0.10, 0.10), (0.20, 0.0, 0.0), body=0.30, lean=5, pitch=0.06, rleg=0.25, lleg=-0.30,
          fp=(0.03, -0.03, 0.15, 0, 0, 0), j=(0.80, 0.70, 0.45)),
    ],

    # ------------------------------------------------------------------ dagger (low, close, quick)
    # Light 1: a backhand slash across the throat line, low crouch, off hand forward to grab.
    "DAGGER_SLASH": [
        K(0.08, (-1.20, -1.05, 0.10), (-1.20, 0.40, 0.10), body=-0.80, lean=10, pitch=0.15, rleg=0.45, lleg=-0.30,
          fp=(-0.35, -0.05, 0.0, 0, -75, 15), j=(0.90, 0.50, 0.70)),
        K(0.20, (-1.25, -1.15, 0.10), (-1.25, 0.45, 0.10), body=-0.90, lean=12, pitch=0.18, rleg=0.48, lleg=-0.32,
          fp=(-0.35, -0.05, 0.0, 0, -80, 15), j=(1.00, 0.50, 0.80)),
        K(0.28, (-1.05, 1.15, 0.60), (-0.60, -0.40, -0.20), body=0.90, lean=12, pitch=0.15, rleg=0.30, lleg=-0.50,
          fp=(0.35, -0.05, 0.0, 0, 75, -15), j=(0.10, 0.80, 0.75)),
        K(0.48, (-0.95, 1.35, 0.65), (-0.60, -0.40, -0.20), body=1.05, lean=11, pitch=0.14, rleg=0.30, lleg=-0.50,
          fp=(0.40, -0.05, 0.0, 0, 85, -15), j=(0.10, 0.80, 0.70)),
        K(0.86, (0.30, 0.20, 0.15), (-1.10, 0.40, 0.0), body=0.30, lean=6, pitch=0.08, rleg=0.25, lleg=-0.25,
          fp=(0.05, -0.05, 0.20, 0, 0, 0), j=(1.10, 1.20, 0.50)),
    ],
    # Light 3: low gut stab, the body ducks and the point comes up from below.
    "DAGGER_STAB_LOW": [
        K(0.10, (0.75, 0.30, 0.15), (-1.10, 0.40, 0.0), body=0.55, lean=16, pitch=0.30, rleg=0.65, lleg=-0.35,
          fp=(0.05, -0.15, 0.30, -20, 0, 0), j=(1.30, 1.25, 1.20)),
        K(0.26, (0.85, 0.30, 0.15), (-1.10, 0.40, 0.0), body=0.60, lean=18, pitch=0.34, rleg=0.70, lleg=-0.40,
          fp=(0.05, -0.15, 0.35, -20, 0, 0), j=(1.40, 1.25, 1.35)),
        K(0.36, (-0.70, -0.05, 0.0), (0.40, 0.20, -0.30), body=-0.45, lean=20, pitch=0.25, rleg=0.75, lleg=-0.85,
          fp=(0.0, 0.05, -0.45, 20, 0, 0), j=(0.0, 0.50, 1.10)),
        K(0.58, (-0.65, -0.05, 0.0), (0.40, 0.20, -0.30), body=-0.40, lean=18, pitch=0.22, rleg=0.72, lleg=-0.80,
          fp=(0.0, 0.05, -0.42, 20, 0, 0), j=(0.0, 0.50, 1.05)),
        K(0.88, (0.30, 0.20, 0.15), (-1.10, 0.40, 0.0), body=0.30, lean=6, pitch=0.08, rleg=0.25, lleg=-0.25,
          fp=(0.05, -0.05, 0.20, 0, 0, 0), j=(1.10, 1.20, 0.50)),
    ],
    # Heavy: spinning slash, crouched low, the body turned once round (MOTION), arms flung wide.
    "DAGGER_SPIN": [
        K(0.10, (-0.70, 1.15, 0.55), (-0.60, -1.00, -0.50), body=1.00, lean=14, pitch=0.25, rleg=0.65, lleg=-0.40,
          fp=(0.35, -0.10, 0.0, 0, 70, -15), j=(0.20, 0.30, 1.20)),
        K(0.26, (-0.75, 1.25, 0.60), (-0.60, -1.10, -0.55), body=1.10, lean=16, pitch=0.28, rleg=0.70, lleg=-0.45,
          fp=(0.40, -0.10, 0.0, 0, 80, -15), j=(0.20, 0.30, 1.35)),
        K(0.36, (-1.25, 0.30, 1.35), (-1.15, -0.20, -1.25), body=0.10, lean=14, pitch=0.25, rleg=0.55, lleg=-0.55,
          fp=(0.0, -0.10, -0.15, 0, -10, -10), j=(0.05, 0.10, 1.20)),
        K(0.62, (-1.25, 0.25, 1.35), (-1.15, -0.20, -1.25), body=0.05, lean=14, pitch=0.25, rleg=0.55, lleg=-0.55,
          fp=(-0.30, -0.15, -0.10, 0, -70, 10), j=(0.05, 0.10, 1.20)),
        K(0.90, (0.30, 0.20, 0.15), (-1.10, 0.40, 0.0), body=0.30, lean=6, pitch=0.08, rleg=0.25, lleg=-0.25,
          fp=(0.05, -0.05, 0.20, 0, 0, 0), j=(1.10, 1.20, 0.50)),
    ],
    # Charged: pounce. Coil like a cat, spring (MOTION hops the body, the step carries it), dagger raised
    # point-down, and land on the target with a downward stab.
    "DAGGER_POUNCE": [
        K(0.10, (0.70, 0.30, 0.15), (-0.70, 0.30, 0.10), body=0.40, lean=26, pitch=0.45, rleg=0.90, lleg=-0.50,
          fp=(0.05, -0.15, 0.30, -20, 0, 0), j=(1.30, 1.20, 1.60)),
        K(0.28, (0.80, 0.30, 0.15), (-0.75, 0.30, 0.10), body=0.45, lean=30, pitch=0.50, rleg=0.95, lleg=-0.55,
          fp=(0.05, -0.15, 0.35, -20, 0, 0), j=(1.35, 1.20, 1.75)),
        K(0.42, (-2.80, 0.20, 0.25), (-1.40, -0.30, -0.40), body=0.10, lean=-4, pitch=-0.10, rleg=-0.90, lleg=0.10,
          fp=(0.0, 0.45, 0.20, 70, 0, 0), j=(0.70, 0.60, 1.40)),
        K(0.56, (0.35, -0.05, 0.10), (0.30, 0.20, -0.30), body=0.0, lean=32, pitch=0.55, rleg=0.85, lleg=-0.85,
          fp=(0.0, -0.45, -0.10, -88, 0, 0), j=(0.05, 0.50, 1.50)),
        K(0.78, (0.40, -0.05, 0.10), (0.30, 0.20, -0.30), body=0.0, lean=28, pitch=0.50, rleg=0.80, lleg=-0.82,
          fp=(0.0, -0.45, -0.10, -86, 0, 0), j=(0.05, 0.50, 1.45)),
        K(0.94, (0.30, 0.20, 0.15), (-1.10, 0.40, 0.0), body=0.30, lean=6, pitch=0.08, rleg=0.25, lleg=-0.25,
          fp=(0.05, -0.05, 0.20, 0, 0, 0), j=(1.10, 1.20, 0.50)),
    ],

    # ------------------------------------------------------------------ mace and shield (DESIGN §32b)
    # Owner reference 2026-12-21 (an anime mace-and-kite-shield moveset): short heavy chops with the shield held
    # up in front the whole time, a wide flat crescent, a leaping slam, a shield bash and a pivot sweep out of a
    # roll. Ours: the shield never leaves the guard line except in the bash and the leap, and every strike
    # lands with the body behind it (a mace has no edge, the weight does the work).
    # Light 1: short overhead chop, mace cocked behind the head, brought straight down over the shield rim.
    "MACE_CHOP": [
        K(0.10, (-2.70, 0.25, 0.20), SHIELD, body=0.35, lean=-5, pitch=-0.10, rleg=0.30, lleg=-0.20,
          fp=(0.10, 0.35, 0.10, 55, 10, -10), j=(0.60, 0.90, 0.30)),
        K(0.28, (-2.95, 0.20, 0.20), SHIELD, body=0.45, lean=-8, pitch=-0.15, rleg=0.35, lleg=-0.30,
          fp=(0.10, 0.45, 0.15, 65, 10, -10), j=(0.80, 0.90, 0.40)),
        K(0.38, (-0.40, -0.10, 0.05), SHIELD, body=-0.25, lean=16, pitch=0.30, rleg=0.45, lleg=-0.60,
          fp=(0.0, -0.35, -0.10, -75, 0, 0), j=(0.05, 0.90, 0.75)),
        K(0.56, (-0.25, -0.10, 0.05), SHIELD, body=-0.30, lean=15, pitch=0.28, rleg=0.42, lleg=-0.58,
          fp=(0.0, -0.40, -0.05, -78, 0, 0), j=(0.05, 0.90, 0.70)),
        K(0.86, (-0.60, 0.0, 0.05), SHIELD, body=0.0, lean=4, pitch=0.08, rleg=0.15, lleg=-0.20,
          fp=(0.0, -0.10, 0, -30, 0, 0), j=(0.40, 0.90, 0.30)),
    ],
    # Light 2: rising backhand from low left up past the right shoulder; the shield turns with the hips.
    "MACE_BACKHAND": [
        K(0.10, (0.30, -0.95, 0.10), SHIELD, body=-1.00, lean=10, pitch=0.22, rleg=0.38, lleg=-0.45,
          fp=(-0.30, -0.40, 0, -55, -60, 40), j=(0.05, 0.90, 0.60)),
        K(0.26, (0.45, -1.05, 0.10), SHIELD, body=-1.15, lean=12, pitch=0.28, rleg=0.42, lleg=-0.50,
          fp=(-0.35, -0.45, 0, -60, -65, 40), j=(0.05, 0.90, 0.70)),
        K(0.36, (-1.65, 0.75, 0.45), SHIELD, body=0.75, lean=-3, pitch=-0.08, rleg=-0.40, lleg=0.35,
          fp=(0.30, 0.20, 0.05, 30, 55, -40), j=(0.25, 0.90, 0.40)),
        K(0.52, (-2.40, 0.95, 0.55), SHIELD, body=1.00, lean=-6, pitch=-0.14, rleg=-0.45, lleg=0.42,
          fp=(0.32, 0.30, 0.10, 45, 60, -40), j=(0.55, 0.90, 0.45)),
        K(0.86, (-1.20, 0.35, 0.25), SHIELD, body=0.35, lean=0, pitch=0.0, rleg=-0.15, lleg=0.15,
          fp=(0.15, 0.15, 0.05, 20, 25, -15), j=(0.50, 0.90, 0.25)),
    ],
    # Light 3: the wide crescent. Wound far round to the right, then one flat sweep across the whole front with
    # the hips leading; the shield arm swings out wide to balance the weight.
    "MACE_CRESCENT": [
        K(0.10, (-0.85, 1.25, 0.50), SHIELD, body=1.15, lean=3, pitch=0.08, rleg=0.40, lleg=-0.30,
          fp=(0.40, -0.05, 0.05, 0, 75, -15), j=(0.30, 0.90, 0.45)),
        K(0.26, (-0.90, 1.35, 0.55), SHIELD, body=1.30, lean=4, pitch=0.10, rleg=0.45, lleg=-0.32,
          fp=(0.45, -0.05, 0.05, 0, 85, -15), j=(0.35, 0.90, 0.55)),
        K(0.36, (-0.85, -1.10, 0.10), BACK, body=-1.10, lean=12, pitch=0.12, rleg=0.30, lleg=-0.55,
          fp=(-0.40, -0.10, -0.05, 0, -75, 15), j=(0.05, 0.50, 0.60)),
        K(0.54, (-0.75, -1.40, 0.10), BACK, body=-1.35, lean=12, pitch=0.14, rleg=0.30, lleg=-0.58,
          fp=(-0.45, -0.10, -0.05, 0, -85, 15), j=(0.05, 0.50, 0.60)),
        K(0.88, (-0.55, -0.55, 0.10), SHIELD, body=-0.40, lean=4, pitch=0.04, rleg=0.15, lleg=-0.20,
          fp=(-0.20, -0.05, 0, 0, -40, 10), j=(0.30, 0.90, 0.30)),
    ],
    # Heavy: the run-up leap. Crouch with the mace low behind, spring (MOTION hop, the move's leap), mace raised
    # two-handed-high over the head at the top with the shield flung back, and drive it into the ground; the
    # shock ring goes off on landing.
    "MACE_LEAP_SLAM": [
        K(0.10, (0.70, 0.55, 0.35), SHIELD, body=0.70, lean=14, pitch=0.28, rleg=0.65, lleg=-0.35,
          fp=(0.10, -0.10, 0.30, -10, 30, 0), j=(0.40, 0.90, 1.30)),
        K(0.24, (0.80, 0.60, 0.35), SHIELD, body=0.80, lean=17, pitch=0.32, rleg=0.70, lleg=-0.40,
          fp=(0.10, -0.10, 0.35, -10, 30, 0), j=(0.40, 0.90, 1.45)),
        K(0.40, (-3.10, 0.15, 0.20), BACK, body=0.10, lean=-12, pitch=-0.25, rleg=-0.85, lleg=0.25,
          fp=(0.10, 0.50, 0.25, 72, 5, -5), j=(0.70, 0.50, 1.35)),
        K(0.54, (0.0, -0.10, 0.05), BACK, body=-0.15, lean=30, pitch=0.62, rleg=0.80, lleg=-0.85,
          fp=(0.0, -0.48, -0.10, -84, 0, 0), j=(0.05, 0.40, 1.45)),
        K(0.76, (0.08, -0.10, 0.05), BACK, body=-0.15, lean=28, pitch=0.58, rleg=0.76, lleg=-0.82,
          fp=(0.0, -0.48, -0.10, -82, 0, 0), j=(0.05, 0.40, 1.40)),
        K(0.94, (-0.40, -0.05, 0.05), SHIELD, body=0.0, lean=6, pitch=0.15, rleg=0.20, lleg=-0.25,
          fp=(0.0, -0.20, 0, -35, 0, 0), j=(0.30, 0.90, 0.45)),
    ],
    # Shield bash: shield pulled in tight and the left shoulder loaded back, then the whole body drives the
    # shield face forward off the front foot; the mace stays cocked low at the hip, ready for the riposte.
    "MACE_SHIELD_BASH": [
        K(0.10, (0.35, 0.25, 0.20), (-0.85, 0.95, 0.15), body=-0.55, lean=-4, pitch=-0.05, rleg=-0.20, lleg=0.30,
          fp=(0.10, -0.15, 0.30, 0, 0, 0), j=(1.20, 1.40, 0.45)),
        K(0.24, (0.40, 0.25, 0.20), (-0.80, 1.05, 0.15), body=-0.65, lean=-6, pitch=-0.08, rleg=-0.25, lleg=0.35,
          fp=(0.10, -0.15, 0.32, 0, 0, 0), j=(1.25, 1.50, 0.55)),
        K(0.34, (0.45, 0.20, 0.20), (-1.55, -0.05, -0.05), body=0.55, lean=15, pitch=0.22, rleg=0.30, lleg=-0.75,
          fp=(0.10, -0.15, 0.30, 0, 0, 0), j=(1.25, 0.15, 0.85)),
        K(0.58, (0.45, 0.20, 0.20), (-1.50, -0.05, -0.05), body=0.50, lean=13, pitch=0.20, rleg=0.28, lleg=-0.70,
          fp=(0.10, -0.15, 0.30, 0, 0, 0), j=(1.25, 0.20, 0.80)),
        K(0.88, (0.30, 0.20, 0.15), SHIELD, body=0.10, lean=4, pitch=0.06, rleg=0.10, lleg=-0.20,
          fp=(0.05, -0.05, 0.20, 0, 0, 0), j=(1.10, 0.90, 0.35)),
    ],
    # After a roll: come up out of the tumble into one full turn (MOTION spin) with the mace held out flat at
    # arm's length and the shield tucked to the chest, then settle back behind the shield.
    "MACE_PIVOT_SWEEP": [
        K(0.08, (-0.50, 1.20, 0.55), SHIELD, body=1.00, lean=14, pitch=0.25, rleg=0.60, lleg=-0.40,
          fp=(0.35, -0.15, 0.05, -10, 70, -20), j=(0.15, 0.90, 1.20)),
        K(0.22, (-0.55, 1.30, 0.60), SHIELD, body=1.10, lean=12, pitch=0.22, rleg=0.55, lleg=-0.40,
          fp=(0.40, -0.15, 0.05, -10, 80, -20), j=(0.15, 0.90, 1.00)),
        K(0.36, (-1.25, 0.30, 1.35), (-1.20, 0.60, 0.10), body=0.10, lean=10, pitch=0.15, rleg=0.35, lleg=-0.35,
          fp=(0.0, -0.10, -0.15, 0, -10, -10), j=(0.05, 1.10, 0.75)),
        K(0.60, (-1.25, 0.25, 1.35), (-1.20, 0.60, 0.10), body=0.05, lean=10, pitch=0.15, rleg=0.35, lleg=-0.35,
          fp=(-0.30, -0.15, -0.10, 0, -70, 10), j=(0.05, 1.10, 0.75)),
        K(0.88, (-0.45, -0.40, 0.15), SHIELD, body=-0.30, lean=5, pitch=0.08, rleg=0.20, lleg=-0.25,
          fp=(-0.15, -0.20, 0, -20, -40, 20), j=(0.25, 0.90, 0.40)),
    ],
    # ------------------------------------------------------------------ boxing (bare fists and worn gauntlets only)
    # Main fist leads with the jab and the hook, the rear fist throws the cross and the uppercut; the first-person
    # fists (PlayerAnimEvents.renderFist) follow the same order. Every punch starts in the back foot and the hips.
    "JAB": [
        K(0.12, (-1.10, -0.30, 0.0), CHIN, body=0.30, lean=-1, pitch=0.04, rleg=0.20, lleg=-0.25,
          fp=(-0.08, 0.04, 0.08, -20, -30, 15), j=(1.95, 1.80, 0.35)),
        K(0.38, (-1.62, 0.28, 0.0), CHIN, body=-0.35, lean=7, pitch=0.08, rleg=-0.45, lleg=0.35,
          fp=(0.0, -0.08, -0.18, -55, 8, 0), j=(0.03, 1.85, 0.40)),
        K(0.75, (-1.60, 0.24, 0.0), CHIN, body=-0.30, lean=6, pitch=0.06, rleg=-0.40, lleg=0.30,
          fp=(0.0, -0.08, -0.18, -55, 8, 0), j=(0.08, 1.80, 0.35)),
    ],
    "CROSS": [
        K(0.12, (-1.20, -0.40, 0.0), (-0.75, 0.10, -0.10), body=-0.45, lean=-3, pitch=0.02, rleg=-0.30, lleg=0.30,
          j=(1.80, 2.00, 0.40)),
        K(0.38, (-1.10, -0.45, 0.0), (-1.62, -0.62, 0.0), body=0.75, lean=11, pitch=0.12, rleg=-0.50, lleg=0.50,
          j=(1.90, 0.02, 0.55)),
        K(0.75, (-1.10, -0.45, 0.0), (-1.60, -0.56, 0.0), body=0.68, lean=9, pitch=0.10, rleg=-0.45, lleg=0.45,
          j=(1.90, 0.08, 0.50)),
    ],
    "HOOK": [
        K(0.15, (-1.10, 0.95, 0.10), CHIN, body=0.75, lean=0, pitch=0.08, rleg=0.30, lleg=-0.30,
          j=(1.50, 1.80, 0.50)),
        K(0.42, (-1.50, -0.80, 0.0), CHIN, body=-0.80, lean=7, pitch=0.10, rleg=-0.35, lleg=0.40,
          j=(1.35, 1.90, 0.50)),
        K(0.75, (-1.45, -0.95, 0.0), CHIN, body=-0.95, lean=6, pitch=0.10, rleg=-0.35, lleg=0.38,
          j=(1.35, 1.90, 0.45)),
    ],
    "UPPERCUT": [
        K(0.18, (-1.15, -0.40, 0.0), (0.10, 0.15, -0.10), body=-0.55, lean=10, pitch=0.25, rleg=-0.45, lleg=0.30,
          j=(1.85, 1.60, 1.10)),
        K(0.45, (-1.00, -0.45, 0.0), (-2.45, 0.15, 0.0), body=0.55, lean=-9, pitch=-0.18, rleg=-0.20, lleg=0.35,
          j=(1.90, 0.90, 0.10)),
        K(0.78, (-1.00, -0.45, 0.0), (-2.60, 0.15, 0.0), body=0.60, lean=-8, pitch=-0.16, rleg=-0.20, lleg=0.32,
          j=(1.90, 0.95, 0.10)),
    ],
    # Holding the button: both fists drawn to the ribs, sinking into the stance.
    "BOX_CHARGE": [
        K(0.06, (0.35, 0.10, 0.20), (0.10, -0.10, -0.20), body=0.30, lean=4, pitch=0.15, rleg=0.45, lleg=-0.45,
          fp=(0.05, -0.05, 0.25, 0, 0, 0), j=(1.85, 1.80, 0.70)),
        K(0.20, (0.60, 0.15, 0.25), (0.35, -0.10, -0.25), body=0.45, lean=7, pitch=0.20, rleg=0.55, lleg=-0.50,
          fp=(0.05, -0.08, 0.32, 0, 0, 0), j=(2.05, 2.00, 0.95)),
        K(1.00, (0.60, 0.15, 0.25), (0.35, -0.10, -0.25), body=0.45, lean=7, pitch=0.20, rleg=0.55, lleg=-0.50,
          fp=(0.05, -0.08, 0.32, 0, 0, 0), j=(2.05, 2.00, 0.95)),
    ],

    # ------------------------------------------------------------------ worn gauntlets with a weapon in hand
    # One-handed weapon: the free gauntlet punches between cuts. The cut has just thrown the sword arm across or
    # back, so the punch rides the hips coming round; the blade trails low on the other side.
    "GAUNTLET_CROSS": [
        K(0.10, (-0.50, -0.55, 0.10), (0.20, -0.15, -0.20), body=-0.60, lean=-3, pitch=0.02, rleg=-0.25, lleg=0.35,
          fp=(0.02, -0.08, 0.05, -10, -15, 5), j=(0.60, 2.00, 0.40)),
        K(0.28, (-0.35, -0.60, 0.10), (0.45, -0.15, -0.25), body=-0.75, lean=-5, pitch=0.0, rleg=-0.25, lleg=0.42,
          fp=(0.02, -0.10, 0.08, -10, -20, 5), j=(0.60, 2.10, 0.50)),
        K(0.38, (0.45, 0.30, 0.35), (-1.60, -0.68, 0.0), body=0.80, lean=14, pitch=0.12, rleg=0.60, lleg=-0.65,
          fp=(0.18, -0.20, 0.20, -15, 25, -15), j=(0.35, 0.0, 0.65)),
        K(0.58, (0.55, 0.35, 0.38), (-1.55, -0.70, 0.0), body=0.90, lean=14, pitch=0.12, rleg=0.60, lleg=-0.65,
          fp=(0.20, -0.22, 0.22, -15, 28, -15), j=(0.35, 0.05, 0.65)),
        K(0.88, (-0.20, 0.30, 0.25), GUARD, body=0.35, lean=4, pitch=0.05, rleg=0.20, lleg=-0.25,
          fp=(0.08, -0.08, 0.08, -5, 12, -5), j=(0.50, 1.20, 0.30)),
    ],
    # The second punch: a wide hook that crosses the body and loads the next cut.
    "GAUNTLET_HOOK": [
        K(0.10, (-0.60, 0.10, 0.20), (-0.90, -0.85, -0.25), body=-0.70, lean=2, pitch=0.08, rleg=-0.30, lleg=0.35,
          fp=(0.05, -0.05, 0.05, -5, 0, 0), j=(0.70, 1.50, 0.55)),
        K(0.28, (-0.50, 0.10, 0.20), (-0.95, -1.05, -0.30), body=-0.90, lean=3, pitch=0.10, rleg=-0.32, lleg=0.42,
          fp=(0.05, -0.08, 0.08, -5, 0, 0), j=(0.70, 1.50, 0.70)),
        K(0.38, (0.10, 0.65, 0.45), (-1.50, 0.65, 0.0), body=0.85, lean=11, pitch=0.12, rleg=0.50, lleg=-0.50,
          fp=(0.22, -0.15, 0.15, -10, 35, -15), j=(0.40, 1.25, 0.60)),
        K(0.58, (0.10, 0.80, 0.50), (-1.45, 0.90, 0.0), body=1.10, lean=11, pitch=0.12, rleg=0.50, lleg=-0.52,
          fp=(0.26, -0.16, 0.16, -10, 42, -15), j=(0.40, 1.35, 0.60)),
        K(0.88, (-0.90, 0.60, 0.40), GUARD, body=0.45, lean=2, pitch=0.03, rleg=0.20, lleg=-0.20,
          fp=(0.15, 0.0, 0.08, 5, 25, -15), j=(0.60, 1.10, 0.30)),
    ],
    # Two hands on a katana, spear or staff: they stay on the grip, so the armoured fists drive the pommel (or the
    # butt of the haft) straight into the face. The wrist cocks back so the blade tips out of the way behind.
    "GAUNTLET_POMMEL": [
        K(0.10, (-1.00, -0.15, 0.10), (-1.0, 0.4, 0.0), body=0.50, lean=-5, pitch=-0.05, rleg=0.35, lleg=-0.25,
          fp=(0.05, 0.12, 0.18, 35, 0, 0), j=(1.60, 1.5, 0.45), wrist=-0.50),
        K(0.28, (-0.95, -0.15, 0.10), (-1.0, 0.4, 0.0), body=0.62, lean=-8, pitch=-0.08, rleg=0.42, lleg=-0.30,
          fp=(0.05, 0.15, 0.25, 45, 0, 0), j=(1.80, 1.6, 0.60), wrist=-0.60),
        K(0.38, (-1.45, -0.35, 0.0), (-1.4, 0.4, 0.0), body=-0.35, lean=17, pitch=0.18, rleg=-0.75, lleg=0.65,
          fp=(-0.12, 0.10, -0.35, 60, 0, 0), j=(0.25, 0.5, 0.75), wrist=-0.95),
        K(0.58, (-1.42, -0.35, 0.0), (-1.4, 0.4, 0.0), body=-0.32, lean=15, pitch=0.16, rleg=-0.70, lleg=0.62,
          fp=(-0.12, 0.10, -0.32, 58, 0, 0), j=(0.30, 0.5, 0.72), wrist=-0.95),
        K(0.88, (-1.10, -0.10, 0.10), (-1.1, 0.4, 0.0), body=0.15, lean=3, pitch=0.04, rleg=-0.20, lleg=0.20,
          fp=(0.0, 0.05, -0.05, 20, 0, 0), j=(0.90, 1.0, 0.35), wrist=-0.20),
    ],
    # A blade too heavy to stop: it drags behind while the wielder rams in shoulder first, the free gauntlet
    # folded across the chest as a shield. The turn winds the hips up for the next swing.
    "GAUNTLET_SHOULDER": [
        K(0.10, (0.30, 0.30, 0.25), (-1.00, 0.35, 0.0), body=0.30, lean=2, pitch=0.12, rleg=0.45, lleg=-0.35,
          fp=(0.15, -0.20, 0.10, -20, 20, -10), j=(0.20, 1.70, 0.80)),
        K(0.28, (0.45, 0.35, 0.30), (-1.05, 0.40, 0.0), body=0.45, lean=0, pitch=0.18, rleg=0.55, lleg=-0.40,
          fp=(0.18, -0.25, 0.15, -25, 25, -10), j=(0.20, 1.90, 1.10)),
        K(0.38, (0.75, 0.30, 0.35), (-1.25, 0.70, 0.0), body=1.15, lean=24, pitch=0.15, rleg=0.90, lleg=-0.85,
          fp=(0.25, -0.35, 0.25, -30, 35, -15), j=(0.10, 1.95, 0.75)),
        K(0.60, (0.75, 0.30, 0.35), (-1.20, 0.70, 0.0), body=1.20, lean=21, pitch=0.14, rleg=0.80, lleg=-0.80,
          fp=(0.25, -0.35, 0.25, -30, 35, -15), j=(0.10, 1.95, 0.80)),
        K(0.88, (0.40, 0.40, 0.35), (-0.80, 0.30, 0.0), body=0.70, lean=6, pitch=0.08, rleg=0.35, lleg=-0.35,
          fp=(0.15, -0.20, 0.10, -15, 25, -10), j=(0.15, 1.20, 0.45)),
    ],

    # ------------------------------------------------------------------ anything that isn't a weapon (food, ingots, paper)
    # You hit with the thing you hold: a slap out, a slap back, and an overarm bonk. No boxing guard, no blade form.
    "ITEM_SWAT": [
        K(0.14, (-1.45, 0.95, 0.40), (-0.35, 0.0, -0.20), body=0.50, lean=-3, pitch=-0.04, rleg=0.25, lleg=-0.20,
          fp=(0.22, 0.10, 0.05, 10, 40, -20), j=(1.20, 0.60, 0.20)),
        K(0.40, (-1.25, -0.70, 0.10), (0.35, 0.10, -0.30), body=-0.50, lean=8, pitch=0.10, rleg=-0.40, lleg=0.35,
          fp=(-0.25, -0.05, -0.15, -20, -45, 20), j=(0.25, 0.50, 0.35)),
        K(0.72, (-1.10, -0.85, 0.10), (0.35, 0.10, -0.30), body=-0.58, lean=6, pitch=0.08, rleg=-0.35, lleg=0.30,
          fp=(-0.28, -0.08, -0.12, -20, -50, 20), j=(0.30, 0.50, 0.30)),
    ],
    "ITEM_BACKSWAT": [
        K(0.14, (-1.20, -0.95, 0.10), (0.15, 0.10, -0.25), body=-0.55, lean=3, pitch=0.06, rleg=-0.25, lleg=0.25,
          fp=(-0.25, 0.0, 0.0, 0, -45, 20), j=(1.10, 0.50, 0.30)),
        K(0.40, (-1.45, 0.75, 0.35), (-0.20, 0.0, -0.45), body=0.55, lean=6, pitch=0.05, rleg=0.35, lleg=-0.40,
          fp=(0.22, 0.05, -0.12, 0, 45, -25), j=(0.20, 0.50, 0.35)),
        K(0.72, (-1.40, 0.90, 0.40), (-0.20, 0.0, -0.45), body=0.62, lean=4, pitch=0.04, rleg=0.30, lleg=-0.35,
          fp=(0.25, 0.05, -0.10, 0, 50, -25), j=(0.25, 0.50, 0.30)),
    ],
    "ITEM_BONK": [
        K(0.16, (-2.85, 0.15, 0.25), (-0.60, 0.10, -0.30), body=0.35, lean=-8, pitch=-0.15, rleg=0.35, lleg=-0.25,
          fp=(0.08, 0.35, 0.12, 45, 5, -10), j=(1.30, 0.70, 0.25)),
        K(0.42, (-0.75, -0.25, 0.05), (0.45, 0.15, -0.30), body=-0.40, lean=16, pitch=0.28, rleg=-0.55, lleg=0.50,
          fp=(-0.05, -0.20, -0.20, -60, -5, 5), j=(0.10, 0.40, 0.65)),
        K(0.74, (-0.65, -0.25, 0.05), (0.40, 0.15, -0.30), body=-0.36, lean=13, pitch=0.24, rleg=-0.50, lleg=0.45,
          fp=(-0.05, -0.22, -0.18, -58, -5, 5), j=(0.12, 0.40, 0.60)),
    ],
}

# Blade directions (right, up, forward) the main arm is solved to, per key; None keeps the authored arm.
R_BACK, L_BACK = (1.0, 0.05, -0.3), (-1.0, 0.05, -0.3)
R_FWD, L_FWD = (0.9, 0.05, 0.45), (-0.9, 0.05, 0.45)
FWD, FWD_UP, FWD_LOW = (0.0, 0.05, 1.0), (0.0, 0.45, 0.9), (0.0, -0.2, 1.0)
SHEATH, HIP_BACK = (-0.25, -0.35, -0.9), (0.35, -0.35, -0.9)
SIDE = (1.0, 0.0, 0.1)
AIMS = {
    "BLADE_CUT_FLAT": [R_BACK, R_BACK, L_FWD, L_BACK, None],
    "BLADE_CUT_BACK": [L_BACK, L_BACK, R_FWD, R_BACK, None],
    "BLADE_SPIN_CUT": [R_BACK, R_BACK, SIDE, SIDE, None],
    "BLADE_DASH_CUT": [HIP_BACK, HIP_BACK, L_FWD, L_BACK, None],
    "KATANA_DRAW": [SHEATH, SHEATH, R_FWD, R_BACK, FWD_UP],
    "KATANA_FLASH": [SHEATH, SHEATH, R_BACK, R_BACK, (0.3, -0.6, 0.7), SHEATH],
    "DAGGER_SLASH": [L_BACK, L_BACK, R_FWD, R_BACK, FWD],
    "DAGGER_SPIN": [R_BACK, R_BACK, SIDE, SIDE, FWD],
    "DAGGER_STAB_LOW": [FWD_LOW, FWD_LOW, (0.0, 0.35, 0.95), (0.0, 0.35, 0.95), FWD],
    "RAPIER_LUNGE": [FWD_UP, FWD_UP, FWD, FWD, FWD_UP],
    "RAPIER_DOUBLE": [FWD_UP, FWD, FWD_UP, FWD_LOW, FWD_UP],
    "RAPIER_FLICK": [(0.6, 0.7, 0.3), (0.7, 0.65, 0.2), (-0.5, -0.2, 0.85), (-0.7, -0.3, 0.6), FWD_UP],
    "RAPIER_RISING": [FWD_LOW, FWD_LOW, (0.0, 0.55, 0.85), (0.0, 0.6, 0.8), FWD_UP],
    "RAPIER_FLECHE": [FWD_UP, FWD_UP, FWD, FWD, FWD_UP],
    "SWORD_LUNGE": [FWD, FWD, FWD, FWD, FWD_UP],
    "SPEAR_THRUST": [FWD, FWD, FWD, FWD, FWD_UP],
    "SPEAR_DRIVE": [FWD, FWD, FWD, FWD, FWD_UP],
    "MACE_CHOP": [(0.1, 0.6, -0.8), (0.1, 0.7, -0.7), FWD_LOW, (0.0, -0.5, 0.85), FWD_UP],
    "MACE_CRESCENT": [R_BACK, R_BACK, L_FWD, L_BACK, None],
    "MACE_LEAP_SLAM": [None, None, (0.0, 0.7, -0.7), (0.0, -0.6, 0.8), (0.0, -0.6, 0.8), FWD_UP],
    "MACE_PIVOT_SWEEP": [R_BACK, R_BACK, SIDE, SIDE, None],
}
for _n, _aims in AIMS.items():
    for _k, _a in zip(POSES[_n], _aims):
        if _a is not None:
            A(_a, _k)

# Two-handed moves: the off hand is solved onto the grip (katana: close behind the main hand; spear: far
# down the haft).
TWO_HANDED = {"KATANA_KESA", "KATANA_RISE", "KATANA_OVERHEAD", "GAUNTLET_POMMEL",
              "SPEAR_THRUST", "SPEAR_OVERHEAD", "SPEAR_DRIVE", "SPEAR_SKEWER"}
GRIP = {}   # the solver tries several places on the grip / haft and keeps the closest

# Whole-body motion: spins are played by PlayerAnimEvents.applySoulsBodyMotion; hops are real jumps
# (MoveRunner.LEAP_POSES lifts the player halfway through the wind-up), listed here for the sheets only.
MOTION = {
    "BLADE_SPIN_CUT": dict(spin=(0.30, 0.62, 360.0)),
    "DAGGER_SPIN": dict(spin=(0.30, 0.64, 360.0)),
    "SWORD_LEAP_CLEAVE": dict(hop=(0.28, 0.56, 0.85)),
    "SPEAR_SKEWER": dict(hop=(0.30, 0.58, 0.95)),
    "DAGGER_POUNCE": dict(hop=(0.30, 0.58, 0.75)),
    "MACE_LEAP_SLAM": dict(hop=(0.28, 0.56, 0.85)),
    "MACE_PIVOT_SWEEP": dict(spin=(0.30, 0.62, 360.0)),
}
BLADES = {"SWORD": 20, "BLADE": 15, "KATANA": 22, "RAPIER": 24, "SPEAR": 30, "DAGGER": 8, "MACE": 14,
          "JAB": 0, "CROSS": 0, "HOOK": 0, "UPPERCUT": 0, "BOX": 0, "GAUNTLET": 18, "ITEM": 4}


def solve_aims(root):
    import numpy as np
    for name, keys in POSES.items():
        for i, k in enumerate(keys):
            if "aim" not in k:
                continue
            a = np.array(k["aim"], float)
            a = a / np.linalg.norm(a)
            target = np.array([-a[0], -a[1], -a[2]])      # model space: -x right, -y up, -z forward
            # The aim is in the world; the whole-body lean (about the feet) is applied on top of the arm,
            # so undo it here or a leaning lunge points the blade into the ground.
            la = -math.radians(k["lean"] * sp.LEAN_MUL)
            c, si = math.cos(la), math.sin(la)
            target = np.array([[1, 0, 0], [0, c, -si], [0, si, c]]) @ target
            g = np.array([*k["r"], k["j"][0]], float)

            def cost(v):
                kk = dict(k, r=tuple(v[:3]), j=(max(0.0, v[3]), k["j"][1], k["j"][2]))
                _, _, b = sp.hands(root, kk)
                return 12.0 * (1.0 - float(b @ target)) + 0.08 * float(np.sum((v - g) ** 2)), kk

            v = g.copy()
            c, best = cost(v)
            step = 0.4
            while step > 0.01:
                moved = False
                for d in range(4):
                    for sgn in (1, -1):
                        w = v.copy()
                        w[d] += sgn * step
                        c2, k2 = cost(w)
                        if c2 < c:
                            v, c, best, moved = w, c2, k2, True
                if not moved:
                    step *= 0.5
            best["r"] = tuple(round(x, 2) for x in best["r"])
            best["j"] = tuple(round(x, 2) for x in best["j"])
            _, _, b = sp.hands(root, best)
            err = math.degrees(math.acos(max(-1.0, min(1.0, float(b @ target)))))
            if err > 12:
                print(f"  aim {name} t={k['t']}: {err:.0f} deg off")
            best.pop("aim", None)
            keys[i] = best


def main():
    out = Path(sys.argv[1] if len(sys.argv) > 1 else "build/weapon_poses")
    out.mkdir(parents=True, exist_ok=True)
    sp.POSES = POSES
    sp.TWO_HANDED = TWO_HANDED
    sp.GRIP = GRIP
    probe = sp.build(20)
    for n, m in MOTION.items():
        if "spin" in m:
            sp.SPIN[n] = m["spin"][:2]
    solve_aims(probe)
    sp.grips(probe)
    sp.blade_report(probe)
    for name, keys in POSES.items():
        sp.sheet(name, keys, out, BLADES[name.split("_")[0]])
    body = ["    // ---- Per-weapon movesets (owner playtest 2026-12-14). Generated by tools/anim/weapon_poses.py. ----"]
    body += [sp.java(n, k) for n, k in POSES.items()]
    (out / "PlayerPoses_weapons.java.txt").write_text("\n".join(body) + "\n")
    wr = [w for w in (sp.java_wrists(n, k) for n, k in POSES.items()) if w]
    (out / "PlayerPoses_weapons_wrists.java.txt").write_text("\n".join(wr) + "\n")
    (out / "PlayerPoses_weapons_joints.java.txt").write_text(
        "\n".join(sp.java_joints(n, k) for n, k in POSES.items()) + "\n")
    print("wrote", out)


if __name__ == "__main__":
    main()
