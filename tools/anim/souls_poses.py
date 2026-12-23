"""Whole-body poses for the Souls melee overhaul (DESIGN-DOCUMENT.md §26a), authored once here.

Writes the Java Key arrays and joint rows for client/anim/PlayerPoses.java, and renders preview
sheets that follow AnimatedPlayerModel.applyPose + PlayerAnimEvents (lean about the feet, the extra
whole-body spin and roll) so every pose can be checked before it ships.

Run:  python3 tools/anim/souls_poses.py [out_dir]
Conventions (right-handed player; the game mirrors for left-handers):
  arm xRot - raises the arm forward (-1.57 = straight ahead, -3.0 = overhead)
  arm yRot + swings toward the model's right side; right arm zRot + is outward
  body  = torso twist (+ = right shoulder back), lean = whole-body lean in degrees (+ forward)
  pitch = torso pitch, rleg/lleg = leg xRot (- = forward), j = (main elbow, off elbow, knees)
  fp    = first-person item offset (x, y, z, xDeg, yDeg, zDeg)
Inspiration notes from the learning set (2026-12-13, ideas only): a heavy hit reads when the swing
starts in the legs and hips, holds a beat at the top, snaps through, and carries the body after the
blade; a big blade is swung with both hands and its weight pulls the wielder round.
"""
from __future__ import annotations

import math
import sys
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw

sys.path.insert(0, str(Path(__file__).resolve().parents[1] / "mobs"))
from mobmodel import Part, pack, render, face_regions  # noqa: E402

EX = 1.12          # AnimatedPlayerModel.POSE_EXAGGERATION
LEAN_MUL = 1.15    # AnimatedPlayerModel.animLean


def K(t, r, l, body=0.0, lean=0.0, pitch=0.0, rleg=0.0, lleg=0.0, fp=(0, 0, 0, 0, 0, 0), j=(0.0, 0.0, 0.0),
      wrist=0.0):
    """wrist: radians the main hand cocks the held item toward the forearm (AnimatedPlayerModel.translateToHand).
    0 is Minecraft's fist grip (blade square to the forearm); ~1.4 lines the blade up with an extended arm,
    which a thrust needs or the point ends at the hip, hidden behind the body."""
    return dict(t=t, r=r, l=l, body=body, lean=lean, pitch=pitch, rleg=rleg, lleg=lleg, fp=fp, j=j, wrist=wrist)


# ----------------------------------------------------------------------------- the poses
# Heavy blade (greatsword, great axe, hammer, scythe heavies): two hands on the grip, the off hand
# under the main one. Wind-ups load the back leg and twist the hips away; strikes step through.
POSES = {
    # Light 1: high over the right shoulder, diagonal down to low left; the body follows the blade round.
    # (A held item points out of the front of the fist: arm down = blade forward, arm up = blade up,
    # arm overhead = blade back, arm swung back = blade down.)
    "HEAVY_SLASH_1": [
        K(0.12, (-2.60, 0.70, 0.50), (-2.3, 0.3, 0.0), body=0.75, lean=-5, pitch=-0.12, rleg=0.30, lleg=-0.30,
          fp=(0.25, 0.25, 0.10, 40, 35, -35), j=(0.55, 0.9, 0.30)),
        K(0.34, (-2.85, 0.80, 0.55), (-2.5, 0.3, 0.0), body=0.95, lean=-8, pitch=-0.18, rleg=0.38, lleg=-0.42,
          fp=(0.30, 0.35, 0.15, 50, 45, -40), j=(0.70, 1.0, 0.40)),
        K(0.46, (-0.25, -0.60, 0.15), (-0.3, -0.3, 0.0), body=-0.75, lean=14, pitch=0.32, rleg=0.45, lleg=-0.58,
          fp=(-0.25, -0.30, -0.10, -45, -55, 40), j=(0.10, 0.5, 0.72)),
        K(0.62, (0.30, -0.85, 0.10), (0.2, -0.5, 0.0), body=-1.05, lean=13, pitch=0.30, rleg=0.42, lleg=-0.52,
          fp=(-0.30, -0.40, -0.05, -60, -65, 40), j=(0.05, 0.4, 0.75)),
        K(0.88, (-0.25, -0.45, 0.10), (-0.3, -0.2, 0.0), body=-0.45, lean=5, pitch=0.12, rleg=0.20, lleg=-0.25,
          fp=(-0.15, -0.20, 0, -30, -35, 25), j=(0.25, 0.6, 0.35)),
    ],
    # Light 2: the blade comes back up from low left and rises to high right, ending on the shoulder
    # (a backhand that spends the weight left over from the first cut).
    "HEAVY_SLASH_2": [
        K(0.12, (0.30, -0.90, 0.10), (0.2, -0.5, 0.0), body=-1.10, lean=9, pitch=0.25, rleg=0.40, lleg=-0.48,
          fp=(-0.30, -0.40, 0, -55, -60, 40), j=(0.05, 0.4, 0.68)),
        K(0.32, (0.45, -1.00, 0.10), (0.3, -0.6, 0.0), body=-1.25, lean=11, pitch=0.30, rleg=0.45, lleg=-0.52,
          fp=(-0.35, -0.45, 0, -60, -65, 40), j=(0.05, 0.4, 0.78)),
        K(0.46, (-1.55, 0.70, 0.45), (-1.4, 0.3, 0.0), body=0.70, lean=-3, pitch=-0.08, rleg=-0.35, lleg=0.35,
          fp=(0.30, 0.20, 0.05, 30, 55, -40), j=(0.25, 0.8, 0.40)),
        K(0.62, (-2.30, 0.85, 0.50), (-2.0, 0.3, 0.0), body=0.95, lean=-5, pitch=-0.12, rleg=-0.40, lleg=0.40,
          fp=(0.32, 0.30, 0.10, 45, 60, -40), j=(0.55, 0.9, 0.42)),
        K(0.88, (-1.90, 0.45, 0.30), (-1.7, 0.2, 0.0), body=0.40, lean=0, pitch=0.0, rleg=-0.15, lleg=0.15,
          fp=(0.15, 0.15, 0.05, 20, 25, -15), j=(0.60, 0.8, 0.25)),
    ],
    # Light 3: a full spin. The pose holds the blade flat out to the side; PlayerAnimEvents turns the
    # whole body through 360 degrees from the wind-up to the end of the active frames.
    "HEAVY_SPIN": [
        K(0.12, (0.25, 1.15, 0.45), (0.1, 0.8, 0.0), body=1.05, lean=5, pitch=0.12, rleg=0.45, lleg=-0.40,
          fp=(0.35, -0.20, 0.05, -20, 70, -20), j=(0.10, 0.6, 0.65)),
        K(0.30, (0.30, 1.25, 0.50), (0.15, 0.9, 0.0), body=1.20, lean=7, pitch=0.15, rleg=0.50, lleg=-0.45,
          fp=(0.40, -0.20, 0.05, -20, 80, -20), j=(0.10, 0.6, 0.80)),
        K(0.40, (-0.45, 0.20, 0.95), (-0.5, -0.2, 0.3), body=0.10, lean=10, pitch=0.18, rleg=0.30, lleg=-0.30,
          fp=(0.0, -0.15, -0.15, 0, -10, -10), j=(0.05, 0.5, 0.70)),
        K(0.60, (-0.45, 0.15, 0.95), (-0.5, -0.2, 0.3), body=0.05, lean=10, pitch=0.18, rleg=0.30, lleg=-0.30,
          fp=(-0.30, -0.15, -0.10, 0, -70, 10), j=(0.05, 0.5, 0.75)),
        K(0.86, (0.15, -0.50, 0.15), (0.0, -0.2, 0.0), body=-0.50, lean=6, pitch=0.12, rleg=0.25, lleg=-0.25,
          fp=(-0.15, -0.25, 0, -30, -40, 20), j=(0.15, 0.5, 0.40)),
    ],
    # Hold to charge: the blade goes back over the shoulder until it hangs down the back, deep stance,
    # weight on the back leg. Held while the button is held.
    "HEAVY_CHARGE": [
        K(0.06, (-2.70, 0.30, 0.30), (-2.5, 0.0, 0.0), body=0.40, lean=-8, pitch=-0.15, rleg=0.45, lleg=-0.45,
          fp=(0.15, 0.35, 0.20, 50, 15, -15), j=(1.0, 1.2, 0.60)),
        K(0.20, (-3.05, 0.30, 0.30), (-2.8, 0.0, 0.0), body=0.45, lean=-11, pitch=-0.22, rleg=0.55, lleg=-0.50,
          fp=(0.15, 0.45, 0.25, 65, 15, -15), j=(1.5, 1.6, 0.85)),
        K(1.00, (-3.05, 0.30, 0.30), (-2.8, 0.0, 0.0), body=0.45, lean=-11, pitch=-0.22, rleg=0.55, lleg=-0.50,
          fp=(0.15, 0.45, 0.25, 65, 15, -15), j=(1.5, 1.6, 0.85)),
    ],
    # Heavy / charged release: from down the back, over the head, into the ground in front.
    "HEAVY_SLAM": [
        K(0.10, (-2.95, 0.25, 0.30), (-2.7, 0.0, 0.0), body=0.40, lean=-9, pitch=-0.20, rleg=0.50, lleg=-0.45,
          fp=(0.15, 0.45, 0.20, 60, 10, -10), j=(1.35, 1.5, 0.70)),
        K(0.36, (-3.10, 0.10, 0.20), (-2.9, 0.0, 0.0), body=0.20, lean=-12, pitch=-0.25, rleg=0.55, lleg=-0.55,
          fp=(0.10, 0.50, 0.25, 70, 5, -5), j=(0.80, 1.1, 0.55)),
        K(0.46, (-0.05, -0.10, 0.05), (-0.1, 0.2, 0.0), body=-0.10, lean=24, pitch=0.55, rleg=0.65, lleg=-0.70,
          fp=(0.0, -0.45, -0.10, -80, 0, 0), j=(0.05, 0.3, 1.05)),
        K(0.70, (0.05, -0.10, 0.05), (0.0, 0.2, 0.0), body=-0.10, lean=22, pitch=0.50, rleg=0.62, lleg=-0.68,
          fp=(0.0, -0.45, -0.10, -78, 0, 0), j=(0.05, 0.3, 1.00)),
        K(0.92, (-0.35, -0.10, 0.05), (-0.4, 0.2, 0.0), body=0.0, lean=8, pitch=0.18, rleg=0.25, lleg=-0.30,
          fp=(0.0, -0.20, 0, -35, 0, 0), j=(0.30, 0.5, 0.45)),
    ],
    # The blade stood upright in front of the body as a wall, the off hand pressed on the flat. Braced, low.
    "FLAT_BLADE_GUARD": [
        K(0.25, (-0.70, -1.25, 0.15), (-1.0, 0.5, 0.0), body=-0.20, lean=-3, pitch=-0.05, rleg=0.35, lleg=-0.25,
          fp=(-0.10, 0.10, 0.05, 15, -75, 75), j=(1.05, 1.0, 0.45)),
        K(1.00, (-0.70, -1.25, 0.15), (-1.0, 0.5, 0.0), body=-0.20, lean=-3, pitch=-0.05, rleg=0.35, lleg=-0.25,
          fp=(-0.10, 0.10, 0.05, 15, -75, 75), j=(1.05, 1.0, 0.45)),
    ],
    # Chamber low at the hip with the point forward, step in, drive the point out.
    "LIGHT_THRUST": [
        K(0.15, (0.55, 0.25, 0.15), (-0.60, -0.30, -0.10), body=0.55, lean=-3, pitch=0.0, rleg=0.30, lleg=-0.15,
          fp=(0.05, -0.05, 0.30, 0, 0, 0), j=(1.20, 0.70, 0.30)),
        K(0.40, (-0.30, -0.05, 0.00), (0.35, 0.10, -0.15), body=-0.50, lean=14, pitch=0.12, rleg=0.45, lleg=-0.65,
          fp=(0.0, 0.0, -0.40, 0, 0, 0), j=(0.0, 0.40, 0.65)),
        K(0.70, (-0.25, -0.05, 0.00), (0.30, 0.10, -0.15), body=-0.45, lean=12, pitch=0.10, rleg=0.42, lleg=-0.60,
          fp=(0.0, 0.0, -0.38, 0, 0, 0), j=(0.0, 0.40, 0.60)),
    ],
    # In the air: blade high behind, legs tucked, then a chop down in front as you land.
    "JUMP_ATTACK": [
        K(0.12, (-2.85, 0.40, 0.30), (-2.6, 0.1, 0.0), body=0.35, lean=-8, pitch=-0.20, rleg=-0.70, lleg=0.15,
          fp=(0.10, 0.40, 0.20, 55, 20, -20), j=(0.80, 1.0, 1.25)),
        K(0.40, (0.10, -0.20, 0.05), (0.0, 0.1, 0.0), body=-0.25, lean=16, pitch=0.35, rleg=-0.30, lleg=0.35,
          fp=(0.0, -0.35, -0.10, -70, -15, 10), j=(0.05, 0.3, 0.80)),
        K(0.72, (0.15, -0.20, 0.05), (0.05, 0.1, 0.0), body=-0.25, lean=14, pitch=0.32, rleg=0.35, lleg=-0.40,
          fp=(0.0, -0.35, -0.10, -65, -15, 10), j=(0.05, 0.3, 0.70)),
    ],
    # Falling from height: both hands lift the blade overhead, then the body tips into a dive so the
    # point aims down, and it is driven into the ground on landing (a crouch that takes the fall).
    "PLUNGE_ATTACK": [
        K(0.10, (-2.60, 0.05, 0.20), (-2.5, 0.0, 0.0), body=0.0, lean=-6, pitch=-0.15, rleg=-0.55, lleg=-0.25,
          fp=(0.0, 0.45, 0.20, 70, 0, 0), j=(0.40, 0.6, 1.10)),
        K(0.30, (0.30, -0.05, 0.10), (0.2, 0.0, 0.0), body=0.0, lean=40, pitch=0.40, rleg=-0.65, lleg=-0.35,
          fp=(0.0, -0.40, -0.10, -85, 0, 0), j=(0.05, 0.2, 1.30)),
        K(0.55, (0.40, -0.05, 0.10), (0.3, 0.0, 0.0), body=0.0, lean=28, pitch=0.55, rleg=0.75, lleg=-0.85,
          fp=(0.0, -0.45, -0.10, -88, 0, 0), j=(0.05, 0.2, 1.45)),
        K(0.88, (-0.20, -0.05, 0.10), (-0.3, 0.0, 0.0), body=0.0, lean=10, pitch=0.25, rleg=0.35, lleg=-0.45,
          fp=(0.0, -0.20, 0, -40, 0, 0), j=(0.25, 0.4, 0.70)),
    ],
    # A whip crack: the arm loads high and back with the elbow bent, then snaps forward and down.
    "WHIP_LASH": [
        K(0.18, (-2.95, 0.50, 0.35), (-0.50, -0.20, -0.20), body=0.50, lean=-7, pitch=-0.12, rleg=0.30, lleg=-0.25,
          fp=(0.15, 0.40, 0.15, 55, 25, -25), j=(1.60, 0.40, 0.30)),
        K(0.40, (-0.35, -0.20, 0.05), (0.30, 0.10, -0.20), body=-0.45, lean=11, pitch=0.18, rleg=0.35, lleg=-0.45,
          fp=(0.0, -0.20, -0.20, -45, -20, 15), j=(0.0, 0.35, 0.50)),
        K(0.72, (-0.25, -0.20, 0.05), (0.25, 0.10, -0.20), body=-0.40, lean=9, pitch=0.15, rleg=0.30, lleg=-0.40,
          fp=(0.0, -0.20, -0.18, -40, -20, 15), j=(0.10, 0.35, 0.45)),
    ],
    # A low, wide reap pulled from right to left: the hips lead, both hands drag the blade through.
    "SCYTHE_REAP": [
        K(0.15, (-0.30, 1.20, 0.55), (-0.3, 0.8, 0.0), body=0.95, lean=4, pitch=0.12, rleg=0.45, lleg=-0.35,
          fp=(0.35, -0.10, 0.05, -10, 70, -25), j=(0.30, 0.8, 0.65)),
        K(0.38, (-0.35, 1.30, 0.60), (-0.35, 0.9, 0.0), body=1.10, lean=6, pitch=0.15, rleg=0.50, lleg=-0.40,
          fp=(0.40, -0.10, 0.05, -10, 80, -25), j=(0.30, 0.8, 0.80)),
        K(0.50, (-0.40, -1.15, 0.10), (-0.4, -0.7, 0.0), body=-1.00, lean=14, pitch=0.25, rleg=0.30, lleg=-0.60,
          fp=(-0.35, -0.20, -0.05, -15, -75, 25), j=(0.20, 0.6, 0.85)),
        K(0.82, (-0.25, -1.00, 0.10), (-0.3, -0.6, 0.0), body=-0.85, lean=9, pitch=0.18, rleg=0.25, lleg=-0.45,
          fp=(-0.30, -0.18, 0, -15, -65, 20), j=(0.25, 0.6, 0.55)),
    ],
    # Two fast stabs from the hip, off hand up as a guard.
    "DAGGER_FLURRY": [
        K(0.10, (0.45, 0.30, 0.15), (-1.20, 0.45, 0.00), body=0.40, lean=0, rleg=0.20, lleg=-0.15,
          fp=(0.05, -0.05, 0.25, 0, 0, 0), j=(1.25, 1.25, 0.30)),
        K(0.30, (-0.30, -0.10, 0.00), (-1.25, 0.50, 0.00), body=-0.35, lean=8, rleg=0.30, lleg=-0.40,
          fp=(0.0, 0.0, -0.35, 0, 0, 0), j=(0.0, 1.25, 0.45)),
        K(0.48, (0.40, 0.25, 0.15), (-1.20, 0.45, 0.00), body=0.30, lean=3, rleg=0.25, lleg=-0.25,
          fp=(0.05, -0.05, 0.20, 0, 0, 0), j=(1.20, 1.25, 0.40)),
        K(0.66, (-0.35, -0.20, 0.00), (-1.25, 0.50, 0.00), body=-0.45, lean=10, rleg=0.35, lleg=-0.45,
          fp=(0.0, 0.0, -0.40, 0, 0, 0), j=(0.0, 1.25, 0.50)),
        K(0.86, (-0.25, -0.15, 0.00), (-1.20, 0.45, 0.00), body=-0.35, lean=7, rleg=0.30, lleg=-0.40,
          fp=(0.0, 0.0, -0.35, 0, 0, 0), j=(0.10, 1.20, 0.45)),
    ],
    # Polearm sweep at waist height, two hands spread on the haft.
    "SPEAR_SWEEP": [
        K(0.15, (-0.45, 1.10, 0.40), (-0.5, 0.7, 0.0), body=0.90, lean=2, pitch=0.05, rleg=0.40, lleg=-0.30,
          fp=(0.35, -0.05, 0.05, 0, 65, -15), j=(0.35, 0.7, 0.50)),
        K(0.40, (-0.50, 1.20, 0.45), (-0.55, 0.8, 0.0), body=1.05, lean=4, pitch=0.08, rleg=0.45, lleg=-0.35,
          fp=(0.40, -0.05, 0.05, 0, 75, -15), j=(0.35, 0.7, 0.60)),
        K(0.52, (-0.55, -1.05, 0.10), (-0.6, -0.5, 0.0), body=-0.95, lean=10, pitch=0.12, rleg=0.30, lleg=-0.50,
          fp=(-0.35, -0.10, -0.05, 0, -70, 15), j=(0.15, 0.6, 0.60)),
        K(0.82, (-0.40, -0.90, 0.10), (-0.5, -0.4, 0.0), body=-0.80, lean=6, pitch=0.08, rleg=0.25, lleg=-0.35,
          fp=(-0.30, -0.08, 0, 0, -60, 12), j=(0.25, 0.6, 0.45)),
    ],
    # Dodge roll: a tight tuck. PlayerAnimEvents tumbles the whole body once round its hips in the
    # direction you move, so this only has to read as a ball.
    "DODGE_ROLL": [
        K(0.06, (-1.00, 0.10, 0.35), (-1.00, -0.10, -0.35), body=0.0, lean=0, pitch=0.55, rleg=-1.25, lleg=-1.05,
          fp=(0.0, -0.40, 0.10, -20, 0, 0), j=(1.60, 1.60, 2.00)),
        K(0.80, (-1.00, 0.10, 0.35), (-1.00, -0.10, -0.35), body=0.0, lean=0, pitch=0.55, rleg=-1.25, lleg=-1.05,
          fp=(0.0, -0.40, 0.10, -20, 0, 0), j=(1.60, 1.60, 2.00)),
        K(0.96, (-0.40, 0.10, 0.25), (-0.40, -0.10, -0.25), body=0.0, lean=4, pitch=0.25, rleg=-0.45, lleg=0.25,
          fp=(0.0, -0.15, 0, -10, 0, 0), j=(0.80, 0.80, 0.90)),
    ],
    # Backstep: a short hop back, weight on the heels, weapon up between you and the enemy.
    "BACKSTEP": [
        K(0.12, (-0.60, 0.10, 0.10), (-1.05, 0.30, -0.10), body=0.15, lean=-12, pitch=-0.15, rleg=0.45, lleg=-0.35,
          fp=(0.0, 0.10, 0.15, 10, 0, 0), j=(0.90, 1.00, 0.55)),
        K(0.70, (-0.55, 0.10, 0.10), (-1.00, 0.30, -0.10), body=0.10, lean=-8, pitch=-0.10, rleg=0.30, lleg=-0.25,
          fp=(0.0, 0.05, 0.10, 5, 0, 0), j=(0.80, 0.95, 0.45)),
    ],
}

# Held-weapon carry stances (HeavyCarry), applied as a held pose (t = 0.5) when idle or sprinting.
CARRY = {
    # Blade resting on the right shoulder, grip at chest height, off hand loose at the side.
    "CARRY_REST": [K(0.5, (-1.95, -0.45, 0.10), (-0.25, 0.0, -0.10), body=0.10, lean=0, j=(1.90, 0.15, 0.0))],
    # Sprinting: the blade trails low behind on the right, arm swung back.
    "CARRY_DRAG": [K(0.5, (0.75, 0.25, 0.30), (-0.45, 0.0, -0.10), body=0.20, lean=0, j=(0.0, 0.45, 0.0))],
}

# Whole-body extras PlayerAnimEvents adds (preview only; the Java lives there).
SPIN = {"HEAVY_SPIN": (0.30, 0.62)}      # 360 degrees of yaw between these t, eased
ROLL = {"DODGE_ROLL": (0.06, 0.86)}      # one forward tumble about the hips


def ease_out(f):
    return 1 - (1 - f) ** 3


def smooth(x):
    return x * x * (3 - 2 * x)


def sample(keys, t):
    if t <= keys[0]["t"]:
        return keys[0]
    for a, b in zip(keys, keys[1:]):
        if t <= b["t"]:
            f = ease_out((t - a["t"]) / (b["t"] - a["t"]))
            out = {}
            for k in a:
                if k == "t":
                    out[k] = t
                elif isinstance(a[k], tuple):
                    out[k] = tuple(x + (y - x) * f for x, y in zip(a[k], b[k]))
                else:
                    out[k] = a[k] + (b[k] - a[k]) * f
            return out
    return keys[-1]


def weight(t, keys):
    w_in = min(1.0, t / max(0.05, keys[0]["t"] * 0.6))
    w_out = max(0.0, (1 - t) / 0.3) if t > 0.7 else 1.0
    return smooth(min(w_in, w_out))


# ----------------------------------------------------------------------------- preview model
MATS = {"skin": (214, 170, 140), "shirt": (60, 92, 140), "pants": (52, 52, 70), "hair": (60, 40, 30),
        "blade": (205, 212, 222), "grip": (90, 60, 40), "sleeve": (70, 104, 150)}


def arm(name, px, pivot_y=2.0):
    up = Part(name, (px, pivot_y, 0.0))
    x0 = -3.0 if px < 0 else -1.0
    up.box("sleeve", x0, -2, -2, 4, 6, 4)
    low = up.add(Part(name + "_lower", (x0 + 2.0, 4.0, 0.0)))
    low.box("shirt", -2, -1, -2, 4, 5, 4)
    low.box("skin", -2, 4, -2, 4, 2, 4)
    return up, low


def leg(name, px):
    up = Part(name, (px, 12.0, 0.0))
    up.box("pants", -2, 0, -2, 4, 6, 4)
    low = up.add(Part(name + "_lower", (0.0, 6.0, 0.0)))
    low.box("pants", -2, -1, -2, 4, 7, 4)
    return up, low


def build(blade_len, twin=False):
    root = Part("root")
    model = root.add(Part("model"))
    head = model.add(Part("head", (0, 0, 0)))
    head.box("skin", -4, -8, -4, 8, 8, 8)
    head.box("hair", -4.2, -8.4, -1, 8.4, 3, 5.4)
    body = model.add(Part("body", (0, 0, 0)))
    body.box("shirt", -4, 0, -2, 8, 12, 4)
    ra, ral = arm("right_arm", -5.0)
    la, lal = arm("left_arm", 5.0)
    model.add(ra)
    model.add(la)
    rl, _ = leg("right_leg", -1.9)
    ll, _ = leg("left_leg", 1.9)
    model.add(rl)
    model.add(ll)
    # The held weapon, roughly where ItemInHandLayer puts a handheld item: from the fist, forward and up.
    w = ral.add(Part("weapon", (0.0, 5.5, -1.0), (-0.20, 0.0, 0.0)))
    w.box("grip", -0.6, -0.6, -1.0, 1.2, 1.2, 5.0)
    w.box("grip", -2.0, -0.8, -1.8, 4.0, 1.6, 0.8)
    w.box("blade", -0.35, -1.6, -1.8 - blade_len, 0.7, 3.2, blade_len)
    if twin:        # the second dagger (mastery_poses.py)
        o = lal.add(Part("weapon_left", (0.0, 5.5, -1.0), (-0.20, 0.0, 0.0)))
        o.box("grip", -0.6, -0.6, -1.0, 1.2, 1.2, 5.0)
        o.box("grip", -2.0, -0.8, -1.8, 4.0, 1.6, 0.8)
        o.box("blade", -0.35, -1.6, -1.8 - blade_len, 0.7, 3.2, blade_len)
    return root


def paint(root, tw=256, th=256):
    pack(root, tw, th)
    img = Image.new("RGBA", (tw, th), (0, 0, 0, 0))
    px = img.load()
    rng = np.random.default_rng(3)
    for p in root.walk():
        for b in p.boxes:
            base = np.array(MATS[b.mat], float)
            for fname, (u0, v0, u1, v1) in face_regions(b).items():
                for u in range(int(u0), max(int(u0) + 1, int(math.ceil(u1)))):
                    for v in range(int(v0), max(int(v0) + 1, int(math.ceil(v1)))):
                        if 0 <= u < tw and 0 <= v < th:
                            c = base * (0.92 + 0.08 * rng.random())
                            px[u, v] = (*np.clip(c, 0, 255).astype(int), 255)
    return img


def pose_dict(s, t, keys, anim):
    """Model rotations for one sampled key, following AnimatedPlayerModel.applyPose (weight applied)."""
    w = weight(t, keys)
    by = s["body"] * EX * w
    rx, ry, rz = (v * EX * w for v in s["r"])
    lx, ly, lz = (v * EX * w for v in s["l"])
    me, oe, kn = (v * 1.08 * w for v in s["j"])
    d = {
        "body": {"rot": (s["pitch"] * EX * w, by, 0.0)},
        "right_arm": {"rot": (rx, ry + by, rz), "pivot": (-math.cos(by) * 5, 2.0, math.sin(by) * 5)},
        "left_arm": {"rot": (lx, ly + by, lz), "pivot": (math.cos(by) * 5, 2.0, -math.sin(by) * 5)},
        "right_arm_lower": {"rot": (-me, 0, 0)},
        "left_arm_lower": {"rot": (-oe, 0, 0)},
        "right_leg": {"rot": (s["rleg"] * EX * w, 0, 0)},
        "left_leg": {"rot": (s["lleg"] * EX * w, 0, 0)},
        "right_leg_lower": {"rot": (kn, 0, 0)},
        "left_leg_lower": {"rot": (kn, 0, 0)},
        "weapon": {"rot": (-0.20 + s.get("wrist", 0.0) * w, 0.0, 0.0)},
        "weapon_left": {"rot": (-0.20 + s.get("wrist", 0.0) * w, 0.0, 0.0)},
    }
    lean = math.radians(s["lean"] * LEAN_MUL * w)
    yaw = 0.0
    tumble = 0.0
    if anim in SPIN:
        a, b = SPIN[anim]
        f = min(1, max(0, (t - a) / (b - a)))
        yaw = -2 * math.pi * smooth(f)
    if anim in ROLL:
        a, b = ROLL[anim]
        f = min(1, max(0, (t - a) / (b - a)))
        tumble = 2 * math.pi * smooth(f)
    return d, lean, yaw, tumble


def render_frame(root, tex, anim, keys, t, view):
    s = sample(keys, t)
    d, lean, yaw, tumble = pose_dict(s, t, keys, anim)
    # Whole-body transforms on the "model" part: lean about the feet (y = 24), spin about the up axis,
    # the roll about the hips (y = 15).
    R = np.eye(3)
    pivot = np.array([0.0, 24.0, 0.0])

    def rx(a):
        c, si = math.cos(a), math.sin(a)
        return np.array([[1, 0, 0], [0, c, -si], [0, si, c]])

    def ry(a):
        c, si = math.cos(a), math.sin(a)
        return np.array([[c, 0, si], [0, 1, 0], [-si, 0, c]])

    # Model space is y down with the front at -z: a forward lean turns the head toward -z.
    R = ry(yaw) @ rx(lean)
    off = pivot - R @ pivot
    if tumble:
        hip = np.array([0.0, 15.0, 0.0])
        Rt = rx(tumble)
        off = Rt @ (off - hip) + hip
        R = Rt @ R
        off += np.array([0.0, 6.0 * math.sin(tumble / 2), 0.0])   # sinks to the ground mid-roll
    # Express as rot + pivot on the "model" part (mobmodel composes R then children).
    # mobmodel only takes Euler rotations, so bake the matrix into an equivalent ZYX triple.
    sy = -R[2, 0]
    cy = math.sqrt(max(0.0, 1 - sy * sy))
    if cy > 1e-6:
        ex = math.atan2(R[2, 1], R[2, 2]); ey = math.asin(max(-1, min(1, sy))); ez = math.atan2(R[1, 0], R[0, 0])
    else:
        ex = math.atan2(-R[1, 2], R[1, 1]); ey = math.asin(max(-1, min(1, sy))); ez = 0.0
    d["model"] = {"rot": (ex, ey, ez), "pivot": tuple(off)}
    return render(root, tex, d, view=view, size=(260, 300), scale=5.0, center=np.array([0, 8, 0]),
                  bg=(46, 52, 62), ground=False)


def sheet(anim, keys, out, blade_len, frames=(0.0, 0.2, 0.36, 0.46, 0.6, 0.85), twin=False):
    root = build(blade_len, twin)
    tex = paint(root)
    rows = []
    for view in ((200, -12), (120, -12)):
        rows.append([render_frame(root, tex, anim, keys, t, view) for t in frames])
    W, H = rows[0][0].size
    img = Image.new("RGB", (W * len(frames), H * 2 + 24), (30, 30, 36))
    dr = ImageDraw.Draw(img)
    dr.text((6, 4), anim, fill=(240, 240, 240))
    for r, row in enumerate(rows):
        for c, im in enumerate(row):
            img.paste(im, (c * W, 24 + r * H))
            if r == 0:
                dr.text((c * W + 6, 26), f"t={frames[c]:.2f}", fill=(220, 220, 120))
    img.save(out / f"{anim.lower()}.png")


# ----------------------------------------------------------------------------- java
def jf(v):
    s = f"{v:.2f}".rstrip("0").rstrip(".")
    if s in ("-0", ""):
        s = "0"
    return s + "F"


def java(name, keys):
    lines = [f"    public static final Key[] {name} = {{"]
    for i, k in enumerate(keys):
        fp = ", ".join(str(int(round(x))) if j >= 3 else jf(x) for j, x in enumerate(k["fp"]))
        arms = ", ".join(jf(x) for x in (*k["r"], *k["l"]))
        sep = "," if i < len(keys) - 1 else "};"
        lines.append(f"            full(k({jf(k['t'])}, {arms}, {jf(k['body'])}, {jf(k['lean'])}, {fp}), "
                     f"{jf(k['pitch'])}, {jf(k['rleg'])}, {jf(k['lleg'])}){sep}")
    return "\n".join(lines)


def java_joints(name, keys):
    vals = ", ".join(jf(x) for k in keys for x in k["j"])
    return f"        joints({name}, {vals});"


def java_wrists(name, keys):
    if not any(k.get("wrist", 0.0) for k in keys):
        return None
    vals = ", ".join(jf(k.get("wrist", 0.0)) for k in keys)
    return f"        wrists({name}, {vals});"


# ----------------------------------------------------------------------------- two-handed grip
from mobmodel import world_transforms, point  # noqa: E402

TWO_HANDED = {"HEAVY_SLASH_1", "HEAVY_SLASH_2", "HEAVY_SPIN", "HEAVY_CHARGE", "HEAVY_SLAM", "JUMP_ATTACK",
              "PLUNGE_ATTACK", "SCYTHE_REAP", "SPEAR_SWEEP", "FLAT_BLADE_GUARD"}
GRIP = {"SPEAR_SWEEP": -7.0, "FLAT_BLADE_GUARD": 9.0}   # off hand along the weapon (+ = toward the tip)


def hands(root, k):
    d, *_ = pose_dict(k, 0.5, [dict(k, t=0.0)], "")
    tr = world_transforms(root, d)
    main = point(tr, "right_arm_lower", (0, 5.5, -1.0))
    off = point(tr, "left_arm_lower", (0, 5.5, -1.0))
    R, _ = tr["weapon"]
    blade = R @ np.array([0, 0, -1.0])
    return main, off, blade


def solve_off_hand(root, k, along, prev=None):
    """Grid + refine search for the off arm (lx, ly, lz, off elbow) that puts the off hand on the grip.
    prev (the previous key's answer) adds a small pull toward it so the off arm doesn't flail between keys."""
    main, _, blade = hands(root, k)
    target = main + blade * along
    best = None

    def cost(lx, ly, lz, oe):
        kk = dict(k, l=(lx, ly, lz), j=(k["j"][0], oe, k["j"][2]))
        _, off, _ = hands(root, kk)
        c = float(np.linalg.norm(off - target))
        if prev is not None:
            c += 1.2 * float(np.linalg.norm(np.array([lx, ly, lz, oe]) - prev))
        return c, kk

    for lx in np.linspace(-3.2, 1.0, 15):
        for ly in np.linspace(-1.6, 1.6, 13):
            for oe in (0.0, 0.5, 1.0, 1.5, 2.0):
              for lz in (-0.6, 0.0, 0.6):
                c, kk = cost(lx, ly, lz, oe)
                if best is None or c < best[0]:
                    best = (c, kk)
    c, kk = best
    step = 0.12
    for _ in range(60):
        improved = False
        for dl in ((step, 0, 0, 0), (-step, 0, 0, 0), (0, step, 0, 0), (0, -step, 0, 0), (0, 0, step, 0),
                   (0, 0, -step, 0), (0, 0, 0, step), (0, 0, 0, -step)):
            lx, ly, lz = kk["l"]
            oe = kk["j"][1]
            c2, k2 = cost(lx + dl[0], ly + dl[1], lz + dl[2], min(2.2, max(0.0, oe + dl[3])))
            if c2 < c:
                c, kk, improved = c2, k2, True
        if not improved:
            step *= 0.5
            if step < 0.01:
                break
    _, off, _ = hands(root, kk)
    return kk, float(np.linalg.norm(off - target))


def grips(root):
    for name in TWO_HANDED:
        keys = POSES[name]
        alongs = (GRIP[name],) if name in GRIP else (-2.6, -5.5, 2.5)   # anywhere on a long grip will do
        prev = None
        for i, k in enumerate(keys):
            kk, c = min((solve_off_hand(root, k, a, prev) for a in alongs), key=lambda r: r[1])
            prev = np.array([*kk["l"], kk["j"][1]])
            kk["l"] = tuple(round(x, 2) for x in kk["l"])
            kk["j"] = tuple(round(x, 2) for x in kk["j"])
            keys[i] = kk
            if c > 2.5:
                print(f"  {name} t={k['t']}: off hand {c:.1f}px from the grip")


def blade_report(root):
    for name, keys in POSES.items():
        dirs = []
        for k in keys:
            _, _, b = hands(root, k)
            # model space: x right is -x, up is -y, forward is -z
            dirs.append(f"t{k['t']:.2f}:R{-b[0]:+.1f}U{-b[1]:+.1f}F{-b[2]:+.1f}")
        print(name.ljust(17), " ".join(dirs))


def main():
    out = Path(sys.argv[1]) if len(sys.argv) > 1 else Path("/tmp/souls_poses")
    out.mkdir(parents=True, exist_ok=True)
    probe = build(20)
    grips(probe)
    blade_report(probe)
    blades = {"LIGHT_THRUST": 12, "DAGGER_FLURRY": 7, "WHIP_LASH": 10, "SPEAR_SWEEP": 22, "BACKSTEP": 12,
              "DODGE_ROLL": 12}
    for name, keys in {**POSES, **CARRY}.items():
        sheet(name, keys, out, blades.get(name, 20))
    body = ["    // ---- Souls melee overhaul (§26a). Generated by tools/anim/souls_poses.py. ----"]
    for name, keys in {**POSES, **CARRY}.items():
        body.append(java(name, keys))
    (out / "PlayerPoses_souls.java.txt").write_text("\n".join(body) + "\n")
    (out / "PlayerPoses_souls_joints.java.txt").write_text(
        "\n".join(java_joints(n, k) for n, k in {**POSES, **CARRY}.items()) + "\n")
    print("wrote", out)


if __name__ == "__main__":
    main()
