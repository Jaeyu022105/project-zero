"""Phase 2 round 2 gate monsters: models, textures, glow layers and previews.

Run from the repo root:  python tools/mobs/round2.py [--preview DIR]

All eight share one biped skeleton (root -> body/legs, body -> head/arms/tail, right_arm -> right_hand) so one
Java animator (client/mob/Round2BipedModel.java) drives them; each still has its own body, gear and texture.
For each mob this writes the createBodyLayer() body into client/mob/<Name>Model.java (between the GENERATED
markers), textures/entity/<id>.png and textures/entity/<id>_glow.png. It also draws the Scalekin egg block.

Our own designs (AGENTS.md section 3, nothing copied):
- Scalekin Warrior: squat moss-green swamp lizard, a salt-crusted shell on its back and left arm, stone club.
- Scalekin Spitter: lean and long-necked, a swollen blue-green brine sac under the jaw, a long whip tail.
- Scalekin Brood-priest: old and stooped, a cloak of pale shed skins, a staff hung with egg-shell charms.
- Vowless Sworn / Lancer / Banneret: empty dull-steel plate, a cold blue flame where the face should be;
  sword and kite shield / long lance with a red pennon / a tall standard with a faded gold field.
- Rime Husk: a gaunt dead body sealed in grey-blue rime, icicles from jaw and forearms.
- Salt-walker: a dead body under a lumpy white salt crust, brown dried skin showing at the joints.
"""
from __future__ import annotations

import math
import random
import sys
from pathlib import Path

import numpy as np
from PIL import Image

sys.path.insert(0, str(Path(__file__).parent))
from mobmodel import Part, pack, java_layer, render, face_regions  # noqa: E402
import anatomy as A  # noqa: E402
from anatomy import kid, sb  # noqa: E402

ROOT = Path(__file__).resolve().parents[2]
JAVA_DIR = ROOT / "src/main/java/com/projectzero/client/mob"
TEX_DIR = ROOT / "src/main/resources/assets/projectzero/textures/entity"
BLOCK_DIR = ROOT / "src/main/resources/assets/projectzero/textures/block"

# material: (base, highlight, shadow, pattern, glows)
MATS = {
    "scale_moss": ((70, 98, 62), (102, 132, 84), (42, 62, 38), "scale", False),
    "scale_belly": ((178, 170, 126), (206, 198, 152), (132, 124, 90), "bands", False),
    "scale_lean": ((84, 112, 74), (118, 146, 100), (52, 74, 46), "scale", False),
    "scale_old": ((98, 104, 78), (128, 132, 104), (64, 68, 50), "scale", False),
    "salt_shell": ((222, 216, 200), (244, 240, 230), (170, 162, 144), "salt", False),
    "club_stone": ((112, 110, 104), (146, 144, 136), (74, 72, 68), "rock", False),
    "club_wood": ((96, 70, 48), (126, 96, 70), (62, 44, 30), "grain", False),
    "sac": ((90, 170, 150), (150, 220, 200), (50, 110, 96), "sac", True),
    "eye_yellow": ((240, 214, 60), (255, 246, 170), (160, 130, 20), "eye", True),
    "claw": ((40, 36, 32), (70, 64, 58), (22, 20, 18), "smooth", False),
    "shed_skin": ((196, 186, 150), (222, 214, 182), (150, 140, 108), "cloth", False),
    "egg_charm": ((232, 226, 206), (250, 248, 236), (180, 172, 150), "speck", False),
    "steel": ((104, 108, 116), (150, 156, 166), (62, 64, 72), "metal", False),
    "steel_dark": ((60, 62, 70), (88, 92, 100), (36, 38, 44), "metal", False),
    "steel_trim": ((150, 132, 86), (196, 176, 120), (100, 86, 52), "metal", False),
    "chain": ((86, 88, 94), (120, 124, 130), (52, 54, 60), "chain", False),
    "soul_flame": ((90, 190, 255), (200, 240, 255), (40, 110, 220), "flame", True),
    "pennon_red": ((136, 36, 36), (170, 58, 52), (90, 22, 24), "cloth", False),
    "banner_gold": ((178, 146, 70), (210, 182, 104), (126, 98, 44), "cloth", False),
    "banner_blue": ((52, 64, 104), (74, 90, 136), (32, 40, 70), "cloth", False),
    "lance_wood": ((112, 86, 60), (142, 112, 82), (74, 54, 36), "grain", False),
    "leather": ((84, 60, 44), (110, 82, 62), (54, 38, 28), "skin", False),
    "rime": ((150, 178, 196), (206, 226, 240), (96, 120, 142), "ice", False),
    "rime_glow": ((170, 220, 255), (230, 248, 255), (110, 170, 220), "ice", True),
    "dead_skin": ((106, 112, 118), (134, 140, 146), (70, 74, 80), "skin", False),
    "icicle": ((200, 230, 246), (240, 250, 255), (140, 180, 210), "ice", False),
    "salt_crust": ((232, 228, 218), (250, 248, 242), (184, 176, 160), "salt", False),
    "dried_skin": ((120, 92, 68), (150, 118, 90), (80, 58, 42), "skin", False),
    "eye_salt": ((255, 160, 80), (255, 220, 170), (180, 90, 30), "eye", True),
    "socket": ((20, 16, 16), (34, 28, 28), (10, 8, 8), "smooth", False),
    "lip": ((44, 52, 40), (64, 74, 58), (26, 32, 24), "smooth", False),
    "mouth": ((140, 58, 62), (176, 88, 86), (84, 30, 38), "skin", False),
    "tongue": ((178, 84, 92), (212, 120, 120), (120, 48, 60), "skin", False),
    "tooth": ((222, 214, 188), (244, 238, 220), (170, 160, 130), "smooth", False),
    "scale_moss_dark": ((44, 66, 44), (68, 94, 60), (26, 42, 28), "scale", False),
    "scale_lean_dark": ((52, 78, 60), (80, 110, 80), (32, 50, 40), "scale", False),
    "scale_old_dark": ((68, 72, 56), (96, 100, 78), (42, 46, 36), "scale", False),
    "shed_dark": ((150, 138, 106), (184, 172, 138), (108, 98, 72), "cloth", False),
    "rust": ((120, 78, 52), (152, 106, 72), (78, 48, 32), "rock", False),
    "gambeson": ((58, 54, 62), (82, 78, 88), (34, 32, 38), "cloth", False),
    "dead_dark": ((66, 72, 80), (90, 96, 104), (42, 46, 54), "skin", False),
    "dead_rag": ((74, 66, 60), (100, 92, 84), (46, 40, 36), "cloth", False),
    "dried_dark": ((76, 54, 40), (102, 76, 58), (48, 34, 26), "skin", False),
    "salt_shade": ((196, 190, 178), (224, 218, 206), (146, 138, 124), "salt", False),
    "egg_leather": ((214, 204, 176), (236, 228, 204), (160, 148, 118), "speck", False),
}


def paint(root: Part, tw: int, th: int, seed: int):
    rng = random.Random(seed)
    img = np.zeros((th, tw, 4), np.uint8)
    glow = np.zeros((th, tw, 4), np.uint8)

    def lerp(a, b, t):
        t = max(0.0, min(1.0, t))
        return tuple(a[i] + (b[i] - a[i]) * t for i in range(3))

    for part in root.walk():
        for b in part.boxes:
            base, hi, lo, pat, glows = MATS[b.mat]
            for fname, (u0, v0, u1, v1) in face_regions(b).items():
                iu0, iv0 = int(math.floor(u0)), int(math.floor(v0))
                iu1, iv1 = max(iu0 + 1, int(math.ceil(u1))), max(iv0 + 1, int(math.ceil(v1)))
                fw, fh = iu1 - iu0, iv1 - iv0
                side = fname in ("west", "east", "north", "south")
                for y in range(iv0, iv1):
                    for x in range(iu0, iu1):
                        if not (0 <= x < tw and 0 <= y < th):
                            continue
                        fx = (x - iu0) / max(1, fw - 1)
                        fy = (y - iv0) / max(1, fh - 1)
                        c = base
                        if fname == "top":
                            c = lerp(c, hi, 0.35)
                        elif fname == "bottom":
                            c = lerp(c, lo, 0.5)
                        elif side:
                            c = lerp(c, hi, 0.3 * (1 - fy)) if fy < 0.5 else lerp(c, lo, 0.5 * (fy - 0.5))
                        r = rng.random()
                        if pat == "scale":
                            # offset rows of small scales, each lit on top and shaded underneath
                            row = (y - iv0) // 2
                            col = ((x - iu0) + (row % 2)) // 2
                            top = (y - iv0) % 2 == 0
                            c = lerp(c, hi, 0.3) if top else lerp(c, lo, 0.25)
                            if (col + row) % 5 == 0:
                                c = lerp(c, lo, 0.3)
                        elif pat == "bands":
                            c = lerp(c, lo, 0.35) if (y - iv0) % 3 == 0 else c
                        elif pat == "salt":
                            # lumpy crust: bright nodules, grey cracks
                            c = lerp(c, hi, 0.6) if r < 0.22 else lerp(c, lo, 0.55) if r > 0.9 else c
                            if (x * 5 + y * 3) % 11 == 0:
                                c = lerp(c, lo, 0.45)
                        elif pat == "rock":
                            c = lerp(c, hi, 0.4) if r < 0.2 else lerp(c, lo, 0.4) if r > 0.8 else c
                        elif pat == "grain":
                            c = lerp(c, lo, 0.3) if (x + 2 * y) % 4 == 0 else c
                        elif pat == "sac":
                            vein = (x + y) % 5 == 0
                            c = lerp(base, lo, 0.4) if vein else lerp(base, hi, 0.4 * (1 - abs(fy - 0.5) * 2))
                        elif pat == "eye":
                            c = hi if (fx < 0.5 and fy < 0.5) else base
                        elif pat == "cloth":
                            c = lerp(c, lo, 0.2) if (x + y) % 2 == 0 else c
                            if fy > 0.85 and (x % 3 == 0):
                                c = lerp(c, lo, 0.5)            # frayed hem
                        elif pat == "speck":
                            c = lerp(c, (120, 110, 90), 0.6) if r < 0.08 else c
                        elif pat == "metal":
                            edge = fx < 0.1 or fx > 0.9 or fy < 0.12 or fy > 0.88
                            c = lerp(c, hi, 0.5) if (edge and fy < 0.2) else lerp(c, lo, 0.35) if edge else c
                            if edge and (x + y) % 4 == 0:
                                c = lerp(c, hi, 0.7)            # rivets
                            if r < 0.05:
                                c = lerp(c, (110, 70, 40), 0.5)  # rust spots
                        elif pat == "chain":
                            c = lerp(c, hi, 0.5) if (x % 2 == 0) ^ (y % 2 == 0) else lerp(c, lo, 0.4)
                        elif pat == "flame":
                            c = hi if r < 0.35 else lerp(base, lo, 0.3) if r > 0.85 else base
                        elif pat == "ice":
                            streak = (x - y) % 5 == 0
                            c = lerp(c, hi, 0.55) if streak else lerp(c, lo, 0.2) if r > 0.85 else c
                        elif pat == "skin":
                            c = lerp(c, lo, 0.25) if (x + 2 * y) % 6 == 0 else c
                        jitter = rng.uniform(-4, 4)
                        c = tuple(int(max(0, min(255, v + jitter))) for v in c)
                        img[y, x] = (*c, 255)
                        if glows:
                            glow[y, x] = (*c, 255)
    return Image.fromarray(img, "RGBA"), Image.fromarray(glow, "RGBA")


# ---------------------------------------------------------------- the shared skeleton

def biped(leg_len: float, torso_h: float, torso_w: float, arm_len: float, lean: float = 0.0, stance: float = 0.0):
    """root -> body, left_leg, right_leg; body -> head, left_arm, right_arm; right_arm -> right_hand. Pivots only:
    each mob hangs its own flesh on them. Feet stand on y=24.
    Returns (root, body, head, {side: arm}, {side: leg}, right_hand)."""
    root = Part("root")
    hip_y = 24 - leg_len
    body = root.add(Part("body", (0, hip_y, 0), (lean, 0, 0)))
    head = body.add(Part("head", (0, -torso_h, 0), (0, 0, 0)))
    legs, arms = {}, {}
    for side, s in A.sides():
        legs[side] = root.add(Part(f"{side}_leg", (s * (torso_w / 4 + 0.2 + stance), hip_y, 0), (0, 0, 0)))
    for side, s in A.sides():
        arms[side] = body.add(Part(f"{side}_arm", (s * (torso_w / 2 + 1.0), -torso_h + 1.5, 0), (0, 0, 0)))
    hand = arms["right"].add(Part("right_hand", (0, arm_len - 1.5, 0), (0, 0, 0)))
    return root, body, head, arms, legs, hand


def lizard_head(head: Part, skin: str, dark: str, l: float, w: float, spikes: int = 3):
    """Crocodile-like head: stepped snout with nostrils, brow ridges over forward-looking slit eyes, two rows of teeth."""
    m = {"fur": skin, "dark": dark, "nose": dark, "socket": "socket", "lip": "lip", "tooth": "tooth", "mouth": "mouth", "tongue": "tongue"}
    head.box(skin, -w / 2, -4.0, -3.0, w, 3.8, 5.2)
    head.box(dark, -w * 0.36, -4.7, -2.2, w * 0.72, 0.9, 4.2)
    head.box(skin, -w * 0.42, -1.2, -2.4, w * 0.84, 1.4, 4.4)
    A.muzzle(head, m, -2.8, l, w * 0.80, w * 0.50, 2.5, 1.7, -3.0, nose=0.8, steps=3, tooth_n=4, fang_h=1.3, snarl=0)
    for s in (1, -1):
        A.eye(head, s, (w * 0.34, -3.35, -3.0), 1.5, 1.05, ("socket", "eye_yellow"), yaw=0.62, tilt=0.18, brow=dark, slit="socket")
        for i in range(3):                                                    # cheek plates stepping back to the frill
            c = kid(head, (s * w / 2, -2.6 + i * 0.7, -1.4 + i * 0.9), (0, s * 0.3, 0))
            sb(c, dark if i % 2 else skin, s, -0.3, -0.7, -0.8, 0.8, 1.3, 1.9)
    for side, s in A.sides():
        frill = head.add(Part(f"{side}_frill", (s * (w / 2), -3.0, 0.5), (0, 0, s * 0.5)))
        for i in range(spikes):
            q = kid(frill, (0, 0.2 + i * 0.4, 0.6 + i * 0.5), (-0.5 - i * 0.35, 0, s * (0.05 + i * 0.32)))
            q.box(skin, -0.45, -2.3, -0.5, 0.9, 2.6, 1.3, s < 0)
            q.box("claw", -0.2, -3.3, -0.2, 0.4, 1.2, 0.6, s < 0)
    jaw = head.add(Part("jaw", (0, -0.8, -2.0), (0, 0, 0)))
    A.lower_jaw(jaw, {**m, "fur": "scale_belly"}, l + 0.8, w * 0.72, w * 0.46, h=1.1, tooth_n=4, fang_h=1.0)
    return jaw


def lizard_tail(body: Part, mat: str, dark: str, segs: int, length: float, w: float):
    seg, pivot = body, (0, -1.0, 2.0)
    for k in range(segs):
        ww = max(0.9, w * (1 - k / segs * 0.75))
        t = seg.add(Part(f"tail{k + 1}", pivot, (0.5 if k == 0 else -0.12, 0, 0)))
        t.box(mat, -ww / 2, -ww / 2, 0, ww, ww, length)
        t.box(mat, -ww * 0.62, -ww * 0.3, 0.2, ww * 1.24, ww * 0.65, length - 0.4)
        t.box("scale_belly", -ww * 0.34, ww * 0.42, 0.1, ww * 0.68, 0.5, length - 0.2)
        A.scutes(t, dark, -ww / 2, (0.8, length - 1.0, 2), ww * 0.55, 0.5, spike=ww * 0.35, tipmat="claw")
        seg, pivot = t, (0, 0, length - 0.3)
    seg.box(mat, -0.35, -0.35, length - 0.3, 0.7, 0.7, 1.6)


def lizard_torso(body, skin, dark, h, w, d):
    """Barrel chest, waist, belly plates one under another, collar bones, scales over the shoulders and ribs."""
    body.box(skin, -w * 0.46, -h, -d / 2, w * 0.92, h * 0.55, d)
    body.box(skin, -w * 0.40, -h * 0.55, -d * 0.46, w * 0.80, h * 0.38, d * 0.92)
    body.box(skin, -w * 0.43, -h * 0.24, -d * 0.48, w * 0.86, h * 0.26, d * 0.96)
    body.box(dark, -w * 0.34, -h - 0.7, -d * 0.36, w * 0.68, 1.4, d * 0.8)
    n = round(h / 1.6)
    for i in range(n):
        f = i / n
        q = kid(body, (0, -h * 0.92 + h * 0.9 * f, -d / 2), (-0.12, 0, 0))
        ww = w * (0.62 - 0.14 * abs(f - 0.3))
        q.box("scale_belly", -ww / 2, 0, -0.45, ww, h / n * 0.95, 0.7)
    A.scale_side(body, dark, w * 0.44, [-h * 0.9 + i * 1.7 for i in range(int(h / 1.9))], (-d * 0.4, d * 0.42, 3), 1.6)


def lizard_arm(a, s, skin, dark, l, w, grip=False):
    """Upper arm hanging back from the shoulder, forearm coming forward, clawed hand at the length the old arm had."""
    a.box(skin, -w * 0.55, -1.2, -w * 0.6, w * 1.1, 2.6, w * 1.2, s < 0)
    parts = A.leg(a, s, l - 2.6, [(0.28, 0.5, w * 0.95, w * 0.75, w, w * 0.8, skin), (-0.34, 0.5, w * 0.82, w * 0.62, w * 0.85, w * 0.62, skin)], joints=dark)
    for i in range(3):
        q = kid(parts[1], (s * w * 0.3, 0.6 + i * 1.1, w * 0.3), (0.5, 0, s * -0.2))
        q.box(dark, -0.45, -0.3, -0.2, 0.9, 1.5, 0.6, s < 0)
    if grip:
        A.fist(parts[2], s, w * 0.95, skin, dark, y=-0.4, h=2.2)
    else:
        A.hand(parts[2], s, w * 0.95, skin, "claw", fingers=3, fl=1.7, palm=1.3, claw=1.0, splay=0.2)
    return parts


def lizard_leg(lg, s, skin, dark, h, w):
    """Heavy thigh forward, shank back, a high heel and three spread toes."""
    p = A.leg(lg, s, h - 1.2, [(-0.42, 0.42, w * 1.05, w * 0.85, w * 1.25, w, skin), (0.62, 0.36, w * 0.8, w * 0.6, w * 0.85, w * 0.6, skin),
                               (-0.34, 0.24, w * 0.6, w * 0.66, w * 0.62, w * 0.7, dark)])
    sb(p[0], dark, s, w * 0.3, 0.2, -w * 0.45, w * 0.3, h * 0.26, w * 0.9)
    A.paw(p[3], s, w * 1.25, w * 1.35, skin, dark, "claw", toes=3, h=1.2, cl=1.1)


def scalekin_warrior() -> Part:
    root, body, head, arms, legs, hand = biped(8.0, 10.0, 10.0, 9.0, 0.18)
    skin, dark = "scale_moss", "scale_moss_dark"
    lizard_torso(body, skin, dark, 10.0, 10.0, 6.0)
    shell = body.add(Part("shell", (0, -9.5, 3.0), (0.1, 0, 0)))
    shell.box("salt_shell", -5.2, 0, -0.4, 10.4, 9.0, 1.6)
    shell.box("salt_shell", -4.4, 0.8, 1.0, 8.8, 7.4, 1.2)
    shell.box("salt_shell", -3.0, 1.8, 2.0, 6.0, 5.2, 1.0)
    for r in range(3):                                                        # the plates of the shell, salt grown over the seams
        for c in range(3 - r % 2):
            o = c - (2 - r % 2) / 2
            q = kid(shell, (o * 3.2, 1.6 + r * 2.8, 2.0 - abs(o) * 0.8), (0.1 * (r - 1), o * 0.35, 0))
            q.box("salt_shade", -1.4, -1.2, -0.3, 2.8, 2.5, 1.0)
            q.box("salt_shell", -0.9, -0.8, 0.5, 1.8, 1.7, 0.6)
    A.rubble(shell, ["salt_shell"], (-5.2, 0, -0.4, 10.4, 9.0, 2.4), 12, 5, (0.8, 1.7), 0.9, ("w", "e", "u", "s"))
    lizard_head(head, skin, dark, 3.4, 6.0)
    for side, s in A.sides():
        lizard_arm(arms[side], s, skin, dark, 9.0, 3.6, grip=side == "right")
        lizard_leg(legs[side], s, skin, dark, 8.0, 3.8)
    sh = A.pauldron(arms["left"], 1, (0.4, -1.0, 0), 4.4, 5.0, "salt_shell", "salt_shade", 2, 0.2)
    A.rubble(sh, ["salt_shell"], (-1.8, -1.6, -2, 3.6, 1.0, 4), 4, 9, (0.7, 1.3), 1.0, ("u",))
    buckler = arms["left"].add(Part("buckler", (1.8, 4.8, -0.6), (0, 0, 0)))
    buckler.box("salt_shade", 0, -3.9, -2.6, 0.9, 7.8, 5.2)
    buckler.box("salt_shade", 0, -2.6, -3.9, 0.9, 5.2, 7.8)
    buckler.box("salt_shell", 0.7, -2.9, -2.9, 0.9, 5.8, 5.8)
    buckler.box("salt_shell", 1.4, -1.6, -1.6, 0.8, 3.2, 3.2)
    for i in range(8):                                                        # ribs of the shell shield, a chipped rim
        a = i * math.pi / 4
        q = kid(buckler, (1.1, 0, 0), (a, 0, 0))
        q.box("salt_shell", 0, -3.9 - (i % 3) * 0.3, -0.45, 0.9, 2.4, 0.9)
    buckler.box("leather", -0.5, -0.8, -2.4, 0.6, 1.6, 4.8)
    club = hand.add(Part("weapon", (0, 0.5, -0.5), (1.4, 0, 0)))
    club.box("club_wood", -0.55, -2.2, -0.55, 1.1, 9.6, 1.1)
    for i in range(4):
        club.box("leather", -0.75, -1.4 + i * 1.0, -0.75, 1.5, 0.6, 1.5)
    club.box("club_wood", -0.9, 5.0, -0.9, 1.8, 2.4, 1.8)
    club.box("club_stone", -1.9, 6.6, -1.7, 3.8, 4.2, 3.4)
    club.box("club_stone", -1.5, 7.2, -2.3, 3.0, 3.0, 4.6)
    A.rubble(club, ["club_stone", "salt_shell"], (-1.9, 6.6, -1.9, 3.8, 4.2, 3.8), 10, 3, (0.9, 1.8), 0.9)
    for z in (-1.6, 1.0):
        club.box("leather", -2.05, 7.4 + z * 0.3, -1.85, 4.1, 0.6, 3.7)       # hide lashing round the head
    lizard_tail(body, skin, dark, 3, 4.5, 3.4)
    body.box("leather", -4.7, -1.9, -3.2, 9.4, 1.2, 6.4)
    A.drape(body, "leather", 3.4, 4.6, 3, at=(0, -0.9, -3.2), rx=-0.2, rag=0.3, seed=3)
    for i, x in enumerate((-3.4, -2.2, 2.4, 3.5)):                             # teeth and shells hung on the belt
        A.fang(body, "tooth", (x, -0.9, -3.4), 1.5 + 0.3 * (i % 2), 0.6)
    return root


def scalekin_spitter() -> Part:
    root, body, head, arms, legs, hand = biped(9.0, 9.0, 7.0, 8.5, 0.25)
    skin, dark = "scale_lean", "scale_lean_dark"
    lizard_torso(body, skin, dark, 9.0, 7.0, 4.6)
    neck = body.add(Part("neck", (0, -9.0, -0.5), (0.1, 0, 0)))
    for i in range(4):                                                        # ringed neck with a pale throat
        neck.box(skin if i % 2 else dark, -1.7 + i * 0.08, -1.3 - i * 1.25, -1.7 + i * 0.06, 3.4 - i * 0.16, 1.5, 3.4 - i * 0.12)
        neck.box("scale_belly", -1.1, -1.2 - i * 1.25, -2.0, 2.2, 1.1, 0.6)
    head.pivot = (0, -9.0, 0)
    body.children.remove(head)
    neck.add(head)
    head.pivot = (0, -4.5, 0)
    head.rot = (-0.1, 0, 0)
    lizard_head(head, skin, dark, 4.2, 5.0, spikes=4)
    sac = head.add(Part("sac", (0, 0.4, -1.5), (0, 0, 0)))
    sac.box("sac", -1.9, 0, -1.7, 3.8, 2.4, 3.2)
    sac.box("sac", -1.4, 1.8, -1.3, 2.8, 1.4, 2.4)
    sac.box("sac", -2.4, 0.5, -1.1, 4.8, 1.4, 2.0)
    for x in (-1.2, 0.0, 1.2):                                                # veins standing out over the swollen brine
        sac.box("lip", x - 0.12, 0.3, -1.95, 0.24, 1.9, 0.4)
    for s in (1, -1):
        A.lock(sac, dark, (s * 2.0, 0, 0.2), (0.2, 0, s * -0.2), 1.6, 1.8, 0.4)
    for i in range(3):
        sp = body.add(Part(f"spine{i}", (0, -8.0 + i * 2.6, 2.3), (-0.4, 0, 0)))
        sp.box("salt_shell", -0.5, -2.0, 0, 1.0, 2.2, 1.6)
        sp.box("salt_shell", -0.25, -3.4, 0.6, 0.5, 1.6, 0.8)
        for s in (1, -1):
            A.shard(sp, "salt_shade", (s * 1.0, 0.4, 0.2), (-0.6, 0, s * 0.6), 0.7, 1.7)
    for side, s in A.sides():
        lizard_arm(arms[side], s, skin, dark, 8.5, 2.6)
        lizard_leg(legs[side], s, skin, dark, 9.0, 2.9)
        fin = kid(arms[side], (s * 0.6, 3.0, 1.0), (0.4, 0, 0))                # webbed fin off the elbow
        A.fan(fin, "sac", dark, (0, 0, 0), 4, 2.6, 0.9, -1.9, -0.7)
    lizard_tail(body, skin, dark, 5, 3.8, 2.6)
    A.straps(body, "leather", "claw", 6.4, 5.2, -8.4, -1.2)
    for i in range(3):                                                        # brine gourds on the strap
        q = kid(body, (-1.9 + i * 1.7, -2.6 - i * 1.6, -2.9), (0, 0, 0.6))
        q.box("club_wood", -0.5, 0, -0.5, 1.0, 1.5, 1.0)
        q.box("sac", -0.3, -0.5, -0.3, 0.6, 0.6, 0.6)
    return root


def scalekin_priest() -> Part:
    root, body, head, arms, legs, hand = biped(9.0, 11.0, 8.0, 10.0, 0.35)
    skin, dark = "scale_old", "scale_old_dark"
    lizard_torso(body, skin, dark, 11.0, 7.4, 4.8)
    cloak = body.add(Part("cloak", (0, -11.0, 0), (0, 0, 0)))
    for i, (y, w, d) in enumerate(((-0.6, 7.6, 5.6), (0.8, 9.0, 6.4))):        # skins laid over the shoulders like shingles
        for face, ww, off in ((0, w, d / 2), (math.pi, w, d / 2), (math.pi / 2, d, w / 2), (-math.pi / 2, d, w / 2)):
            A.drape(cloak, "shed_skin", ww, 3.2 - i * 0.2, 4, at=(-math.sin(face) * off, y, -math.cos(face) * off), face=face,
                    rx=-0.28, rag=0.25, seed=i * 7 + int(face * 3), alt="shed_dark")
    A.drape(cloak, "shed_skin", 9.0, 12.6, 6, at=(0, 1.2, 3.0), rx=0.10, rag=0.28, seed=4, alt="shed_dark", flare=0.25)
    for s in (1, -1):
        A.drape(cloak, "shed_skin", 2.6, 10.5, 2, at=(s * 3.2, 2.0, -3.1), rx=-0.05, rag=0.25, seed=8 + s, alt="shed_dark")
    for i in range(7):                                                        # necklace of teeth and shell
        a = -1.2 + i * 0.4
        A.fang(cloak, "tooth" if i % 2 else "egg_charm", (math.sin(a) * 3.0, 1.6 + math.cos(a) * 1.6, -3.7), 1.5, 0.6)
    hood = head.add(Part("hood", (0, 0, 0), (0, 0, 0)))
    hood.box("shed_skin", -3.4, -5.3, -1.2, 6.8, 1.0, 5.0)
    hood.box("shed_skin", -3.5, -4.8, 2.0, 7.0, 5.0, 1.6)
    for s in (1, -1):
        sb(hood, "shed_skin", s, 2.7, -4.8, -1.6, 0.9, 4.8, 4.6)
        A.lock(hood, "shed_dark", (s * 3.0, -4.6, -1.7), (0.05, 0, s * -0.05), 1.0, 5.2, 0.6)
    hood.box("shed_dark", -3.0, -5.6, -2.2, 6.0, 0.8, 1.4)
    A.drape(hood, "shed_dark", 5.4, 5.0, 3, at=(0, -0.4, 3.2), rx=0.25, rag=0.3, seed=2)
    lizard_head(head, skin, dark, 3.6, 5.4, spikes=2)
    A.beard(head.children[-1], "shed_skin", (0, 0.8, -3.2), 3, 3.4, 0.8, 0.7, 0.4)
    for side, s in A.sides():
        lizard_arm(arms[side], s, skin, dark, 10.0, 2.8, grip=side == "right")
        lizard_leg(legs[side], s, skin, dark, 9.0, 3.1)
        A.drape(arms[side], "shed_skin", 4.2, 4.2, 3, at=(s * 1.7, -1.4, 0), face=s * -math.pi / 2, rx=-0.15, rag=0.3, seed=11 + s, alt="shed_dark")
    staff = hand.add(Part("weapon", (0, 0.5, 0), (0, 0, 0)))
    staff.box("club_wood", -0.5, -13.0, -0.5, 1.0, 21.0, 1.0)
    for i, y in enumerate((-11.6, -7.4, -3.0, 3.6, 6.4)):
        staff.box("club_wood", -0.75, y, -0.75, 1.5, 0.9, 1.5)
    for i in range(4):
        staff.box("leather", -0.65, -1.4 + i * 0.9, -0.65, 1.3, 0.55, 1.3)
    for i in range(4):                                                        # claw of roots holding the great egg
        a = i * math.pi / 2 + 0.4
        q = kid(staff, (0, -12.4, 0), (math.cos(a) * 0.55, 0, math.sin(a) * 0.55))
        q.box("club_wood", -0.35, -3.2, -0.35, 0.7, 3.4, 0.7)
        r = kid(q, (0, -3.1, 0), (-math.cos(a) * 0.9, 0, -math.sin(a) * 0.9))
        r.box("club_wood", -0.25, -2.0, -0.25, 0.5, 2.1, 0.5)
    staff.box("egg_charm", -1.2, -16.4, -1.2, 2.4, 2.8, 2.4)
    staff.box("egg_charm", -0.8, -17.0, -0.8, 1.6, 4.0, 1.6)
    staff.box("egg_charm", -1.45, -15.8, -0.9, 2.9, 1.7, 1.8)
    for i, (y, x) in enumerate(((-11.0, 1.4), (-10.6, -1.4), (-9.6, 0.9), (-9.2, -0.8))):
        q = kid(staff, (x * 0.5, y, -0.3 + 0.3 * (i % 2)), (0, 0, x * -0.14))
        q.box("leather", -0.1, 0, -0.1, 0.2, 1.8 + i * 0.4, 0.2)
        q.box("egg_charm" if i % 2 else "tooth", -0.55, 1.7 + i * 0.4, -0.55, 1.1, 1.5, 1.1)
    lizard_tail(body, skin, dark, 3, 4.0, 2.8)
    return root


def knight(gear: str) -> Part:
    root, body, head, arms, legs, hand = biped(13.0, 13.0, 9.0, 12.0)
    # body: padded coat, mail, a two-part breastplate with a keel, a backplate, a segmented belly
    body.box("gambeson", -3.8, -12.6, -2.1, 7.6, 12.6, 4.2)
    body.box("steel", -4.3, -12.4, -2.7, 8.6, 5.0, 5.2)
    body.box("steel", -3.9, -7.6, -2.6, 7.8, 1.8, 4.9)
    for s in (1, -1):
        q = kid(body, (s * 2.1, -9.6, -2.6), (0.08, s * -0.22, 0))
        q.box("steel", -2.1, -2.6, -0.6, 4.2, 4.6, 1.0, s < 0)
        q = kid(body, (s * 2.1, -9.6, 2.5), (-0.06, s * 0.2, 0))
        q.box("steel_dark", -2.0, -2.6, -0.4, 4.0, 5.2, 0.9, s < 0)
    body.box("steel_trim", -0.35, -12.2, -3.65, 0.7, 6.0, 0.7)
    A.lames(body, "steel_dark", "steel", 7.4, 4.7, -6.0, 1.5, 3, 0.15)
    A.belt(body, "leather", "steel_trim", 8.4, 5.6, -1.8, 1.2, pouch="leather" if gear != "lancer" else None)
    A.skirt(body, "chain", 8.2, 5.2, -0.8, 3.6, 4, t=0.5)
    for s in (1, -1):                                                        # tassets over the mail, hung on straps
        q = kid(body, (s * 2.3, -0.7, -3.1), (-0.10, 0, s * -0.05))
        q.box("steel", -1.8, 0, -0.4, 3.6, 2.2, 0.7, s < 0)
        q.box("steel", -1.6, 2.0, -0.6, 3.2, 1.9, 0.7, s < 0)
        q.box("steel_trim", -1.7, 3.6, -0.65, 3.4, 0.45, 0.8, s < 0)
        q.box("leather", -0.9, -0.8, -0.5, 0.5, 1.4, 0.3, s < 0)
        q.box("leather", 0.5, -0.8, -0.5, 0.5, 1.4, 0.3, s < 0)
    A.lames(body, "steel_dark", "steel_trim", 6.0, 4.8, -14.0, 0.8, 2, 0.5)    # gorget
    A.rivets(body, "steel_trim", [(x, y, -3.35) for x in (-3.7, 3.7) for y in (-11.6, -9.8, -8.0)], 0.45)
    A.rubble(body, ["rust"], (-4.3, -12.4, -2.6, 8.6, 6.6, 5.0), 7, 21, (0.5, 1.2), 0.35, ("n", "s", "w", "e"))
    for side, s in A.sides():
        pd = body.add(Part(f"{side}_pauldron", (s * 5.9, -12.8, 0), (0, 0, s * 0.20)))
        for i in range(3):
            q = kid(pd, (s * i * 0.45, i * 1.15, 0), (0, 0, s * 0.10 * i))
            sb(q, "steel_dark" if i else "steel", s, -2.3 + i * 0.15, -1.3, -2.6 + i * 0.15, 4.6 - i * 0.2, 1.6, 5.2 - i * 0.3)
            sb(q, "steel_trim", s, -2.4 + i * 0.15, 0.1, -2.75 + i * 0.15, 4.8 - i * 0.2, 0.4, 5.5 - i * 0.3)
        q = kid(pd, (s * -1.4, -1.2, 0), (0, 0, s * -0.25))
        q.box("steel", -0.4, -2.2, -2.2, 0.8, 2.4, 4.4, s < 0)                 # raised neck guard
        a = arms[side]
        a.box("chain", -1.45, -0.8, -1.45, 2.9, 4.0, 2.9, s < 0)
        a.box("steel", -1.6, 1.2, -1.6, 3.2, 2.6, 3.2, s < 0)
        fore = kid(a, (0, 4.6, 0.2), (-0.22, 0, 0))
        a.box("chain", -1.35, 3.6, -1.3, 2.7, 1.6, 2.8, s < 0)
        fore.box("steel_dark", -1.75, -1.0, -1.9, 3.5, 1.8, 3.4, s < 0)        # elbow cop with its wing
        q = kid(fore, (s * 1.6, -0.1, 0), (0.3, 0, s * 0.35))
        sb(q, "steel", s, 0, -1.4, -1.3, 0.5, 2.6, 2.8)
        fore.box("steel_trim", -0.5, -0.7, -2.3, 1.0, 1.2, 0.6, s < 0)
        A.cuff(fore, s, "steel", "steel_trim", 0.9, 3.6, 2.9)
        fore.box("steel_dark", -1.75, 4.2, -1.75, 3.5, 1.4, 3.5, s < 0)        # flared gauntlet cuff
        g = kid(fore, (0, 5.4, 0), (0.22, 0, 0))
        if side == "right":
            A.fist(g, s, 2.9, "steel", "steel_dark", h=2.3)
        else:
            A.hand(g, s, 2.8, "steel_dark", None, fingers=4, fl=1.9, palm=1.6)
        lg = legs[side]
        lg.box("gambeson", -1.7, -0.6, -1.7, 3.4, 6.4, 3.4, s < 0)
        lg.box("steel", -1.95, 1.2, -2.1, 3.9, 3.9, 3.4, s < 0)                # cuisse
        lg.box("steel_trim", -2.05, 1.0, -2.2, 4.1, 0.5, 3.6, s < 0)
        lg.box("steel", -0.4, 1.6, -2.5, 0.8, 3.2, 0.6, s < 0)
        lg.box("steel_dark", -1.9, 5.2, -2.4, 3.8, 1.9, 3.8, s < 0)            # knee cop
        lg.box("steel_trim", -0.6, 5.5, -2.8, 1.2, 1.3, 0.6, s < 0)
        q = kid(lg, (s * 1.8, 6.1, 0), (0, 0, s * 0.3))
        sb(q, "steel", s, 0, -1.2, -1.2, 0.5, 2.4, 2.6)
        A.cuff(lg, s, "steel", "steel_dark", 7.0, 4.0, 3.4, 3.5)
        f = kid(lg, (0, 13.0, 0))                                              # sabaton: overlapping plates to a point
        f.box("steel_dark", -1.7, -2.2, -1.5, 3.4, 2.2, 3.4, s < 0)
        for i in range(4):
            f.box("steel" if i % 2 else "steel_dark", -1.75 + i * 0.12, -1.7 + i * 0.25, -2.3 - i * 0.7, 3.5 - i * 0.24, 1.7 - i * 0.25, 1.1, s < 0)
        f.box("steel_trim", -0.4, -0.7, -5.2, 0.8, 0.7, 0.9, s < 0)
    # helm: an open skull with nothing in it but the flame; brow, cheek plates, a slit visor you can see the light through
    head.box("socket", -2.5, -6.4, -2.2, 5.0, 6.0, 4.8)
    head.box("steel", -3.0, -7.0, -2.4, 6.0, 1.6, 5.4)
    head.box("steel", -2.5, -7.7, -1.9, 5.0, 0.9, 4.4)
    head.box("steel", -3.0, -5.6, 1.6, 6.0, 5.4, 1.4)
    head.box("steel_dark", -3.2, -0.9, 0.6, 6.4, 1.2, 2.8)                     # tail of the helm
    for s in (1, -1):
        sb(head, "steel", s, 2.3, -5.6, -2.4, 0.8, 5.2, 4.4)
        q = kid(head, (s * 1.55, -2.3, -2.7), (0, s * -0.30, 0))
        q.box("steel", -1.6, -1.6, -0.5, 3.2, 3.9, 0.9, s < 0)                # visor wings meeting in a keel
        for i in range(3):
            q.box("socket", -0.9, -0.5 + i * 0.8, -0.62, 1.7, 0.35, 0.3, s < 0)
        q = kid(head, (s * 1.55, -5.3, -2.7), (0.1, s * -0.30, 0))
        q.box("steel_dark", -1.75, -0.9, -0.7, 3.5, 1.3, 1.1, s < 0)
        q.box("steel_trim", -1.75, 0.2, -0.78, 3.5, 0.35, 1.0, s < 0)
        sb(head, "steel_trim", s, 2.9, -4.6, -1.4, 0.5, 1.2, 1.2)             # visor pivot
        A.rivets(head, "steel_trim", [(s * 3.1, y, 0.8) for y in (-6.0, -3.4, -1.8)], 0.4)
    head.box("steel_trim", -0.35, -5.6, -3.5, 0.7, 5.8, 0.7)
    for i in range(5):
        head.box("steel_trim", -0.4, -8.4 - math.sin(i / 4 * math.pi) * 0.9, -2.4 + i * 1.05, 0.8, 1.6, 1.1)
    flame = head.add(Part("flame", (0, -4.3, -1.0), (0, 0, 0)))
    flame.box("soul_flame", -2.1, -0.4, -1.55, 4.2, 0.8, 1.0)                   # the light in the slit
    flame.box("soul_flame", -1.5, -1.6, -1.2, 3.0, 3.0, 2.6)
    for s in (1, -1):
        flame.box("soul_flame", s * 1.1 - 0.45, -0.55, -1.75, 0.9, 1.0, 0.5, s < 0)
    plume = head.add(Part("plume", (0, -7.5, 1.0), (0, 0, 0)))
    for i, (z, h, rx) in enumerate(((-1.6, 2.6, -0.1), (-0.5, 3.8, -0.35), (0.7, 4.4, -0.65), (1.7, 4.0, -1.0), (2.4, 3.4, -1.45))):
        A.lock(plume, "soul_flame", (0.25 * (-1) ** i, -0.8 + i * 0.2, z), (rx, 0, 0.1 * (-1) ** i), 1.2, h, 1.0, up=True)
    if gear == "sworn":
        sword = hand.add(Part("weapon", (0, 0.5, -0.5), (1.5708, 0, 0)))
        sword.box("steel_trim", -2.2, -0.9, -0.55, 4.4, 0.8, 1.1)
        for s in (1, -1):
            q = kid(sword, (s * 2.1, -0.5, 0), (0, 0, s * 0.45))
            sb(q, "steel_trim", s, -0.2, -0.45, -0.45, 1.3, 0.8, 0.9)
        sword.box("leather", -0.45, -0.2, -0.45, 0.9, 3.0, 0.9)
        for i in range(3):
            sword.box("steel_trim", -0.5, 0.3 + i * 0.9, -0.5, 1.0, 0.25, 1.0)
        sword.box("steel_trim", -0.75, 2.7, -0.75, 1.5, 1.2, 1.5)
        sword.box("steel", -0.95, -9.0, -0.3, 1.9, 8.4, 0.6)
        sword.box("steel", -0.75, -13.4, -0.25, 1.5, 4.6, 0.5)
        sword.box("steel", -0.4, -15.4, -0.2, 0.8, 2.2, 0.4)
        sword.box("steel_dark", -0.25, -11.0, -0.4, 0.5, 10.2, 0.8)            # fuller
        shield = arms["left"].add(Part("shield", (2.0, 5.0, 0), (0, 0, 0)))
        for i, (y, hh, ww) in enumerate(((-5.4, 6.6, 8.0), (1.0, 2.2, 6.8), (3.0, 2.0, 5.0), (4.8, 1.8, 3.0), (6.4, 1.4, 1.4))):
            shield.box("steel_dark", -0.1, y, -ww / 2 - 0.4, 0.8, hh, ww + 0.8)
            shield.box("banner_blue", 0.5, y + (0.4 if i == 0 else 0), -ww / 2, 0.7, hh, ww)
        shield.box("steel_trim", 1.0, -5.2, -0.55, 0.5, 12.4, 1.1)
        shield.box("steel_trim", 1.0, -2.4, -4.0, 0.5, 1.1, 8.0)
        shield.box("steel", 1.0, -3.2, -1.3, 1.1, 2.7, 2.6)
        shield.box("steel_trim", 1.9, -2.5, -0.6, 0.6, 1.3, 1.2)
        A.rivets(shield, "steel_trim", [(1.2, y, z) for y in (-4.7, -0.2) for z in (-3.4, 3.4)] + [(1.2, 2.2, -2.6), (1.2, 2.2, 2.6)], 0.6)
        for z in (-2.4, 1.6):
            shield.box("leather", -0.6, -2.4, z, 0.6, 1.2, 1.0)
    elif gear == "lancer":
        lance = hand.add(Part("weapon", (0, 0.5, 0), (1.5708, 0, 0)))
        for y, h, w in ((-30.0, 9.0, 1.0), (-22.0, 10.0, 1.3), (-13.0, 11.0, 1.7), (-2.4, 7.0, 1.2)):
            lance.box("lance_wood", -w / 2, y, -w / 2, w, h, w)
        for i in range(7):
            lance.box("pennon_red" if i % 2 else "steel_trim", -0.95 + (6 - i) * 0.03, -21.5 + i * 2.6, -0.95 + (6 - i) * 0.03, 1.9 - (6 - i) * 0.06, 0.5, 1.9 - (6 - i) * 0.06)
        for i, w in enumerate((2.0, 3.0, 4.2)):                                # bell guard
            lance.box("steel", -w / 2, -3.2 + i * 0.8, -w / 2, w, 0.95, w)
        lance.box("steel_trim", -2.3, -1.1, -2.3, 4.6, 0.4, 4.6)
        lance.box("steel_trim", -0.9, 3.8, -0.9, 1.8, 1.4, 1.8)
        lance.box("steel", -0.8, -31.4, -0.8, 1.6, 1.8, 1.6)
        lance.box("steel", -0.55, -33.4, -0.55, 1.1, 2.2, 1.1)
        lance.box("steel", -0.28, -35.0, -0.28, 0.56, 1.8, 0.56)
        pennon = lance.add(Part("pennon", (0.7, -27.0, 0), (0, 0, 0)))
        for i in range(4):
            pennon.box("pennon_red", i * 1.5, 0.3 * i, -0.12 + 0.18 * (i % 2), 1.6, 3.4 - 0.6 * i, 0.24)
        pennon.box("banner_gold", 0.2, 0.4, -0.2, 0.5, 2.6, 0.4)
        cape = body.add(Part("half_cape", (2.4, -12.6, 2.8), (0.05, 0, 0)))
        A.drape(cape, "pennon_red", 4.6, 11.0, 4, rag=0.3, seed=6, rx=0.08)
        A.rivets(cape, "steel_trim", [(1.6, 0.2, -0.2)], 1.4)
    else:  # banneret
        pole = hand.add(Part("weapon", (0, 0.5, 0), (0, 0, 0)))
        pole.box("lance_wood", -0.6, -26.0, -0.6, 1.2, 34.0, 1.2)
        for y in (-24.6, -13.2, -4.0, 3.4, 7.2):
            pole.box("steel_trim", -0.85, y, -0.85, 1.7, 0.7, 1.7)
        pole.box("steel_trim", -1.1, -27.2, -1.1, 2.2, 1.4, 2.2)
        pole.box("steel", -0.8, -30.0, -0.25, 1.6, 2.8, 0.5)
        pole.box("steel", -0.4, -31.6, -0.2, 0.8, 1.8, 0.4)
        pole.box("steel_dark", -0.5, 7.8, -0.5, 1.0, 1.4, 1.0)
        pole.box("steel_trim", -0.4, -25.9, -0.4, 9.6, 0.8, 0.8)               # crossbar the cloth hangs from
        pole.box("steel_trim", 9.0, -26.2, -0.7, 1.2, 1.4, 1.4)
        flag = pole.add(Part("banner", (0.7, -25.5, 0), (0, 0, 0)))
        for i in range(5):
            z = 0.22 * (-1) ** i
            l = 12.0 - (i % 2) * 1.4
            flag.box("banner_gold", 0.1 + i * 1.65, 0.3, -0.18 + z, 1.75, l, 0.36)
            flag.box("banner_blue", 0.1 + i * 1.65, l - 0.7, -0.24 + z, 1.75, 0.9, 0.48)
            if i in (1, 2, 3):
                flag.box("banner_blue", 0.1 + i * 1.65, 3.0 + abs(i - 2) * 0.9, -0.3 + z, 1.75, 5.4 - abs(i - 2) * 1.8, 0.6)
            for k in range(2):
                flag.box("banner_gold", 0.3 + i * 1.65 + k * 0.8, l + 0.1, -0.1 + z, 0.4, 1.0 + 0.4 * k, 0.2)
        flag.box("steel_trim", 3.8, 4.8, -0.65, 0.9, 1.8, 1.3)
        cape = body.add(Part("cape", (0, -12.5, 2.6), (0.08, 0, 0)))
        A.drape(cape, "banner_blue", 8.4, 14.0, 6, rag=0.2, seed=5, rx=0.05, flare=0.15)
        A.drape(cape, "banner_gold", 8.8, 2.2, 5, at=(0, -0.6, 0.3), rx=0.15, rag=0.2, seed=9)
        for x in (-3.8, 3.8):
            A.rivets(cape, "steel_trim", [(x, 0, -0.4)], 1.5)
    return root


def husk_body(root, body, arms, legs, skin, dark, h, w, rag, starved=1.0):
    """A dried or frozen corpse: ribs over a hollow belly, collar bones, spine, knobbly joints, rags at the hips."""
    body.box(skin, -w * 0.44, -h, -1.9, w * 0.88, h * 0.18, 3.8)
    body.box(dark, -w * 0.34, -h * 0.86, -1.5, w * 0.68, h * 0.56, 3.2)
    body.box(skin, -w * 0.27, -h * 0.36, -1.3, w * 0.54, h * 0.26, 2.8)
    body.box(skin, -w * 0.38, -h * 0.16, -1.8, w * 0.76, h * 0.17, 3.6)
    for i in range(4):                                                        # ribs, front to back
        y = -h * 0.80 + i * h * 0.115
        ww = w * (0.86 - 0.05 * i)
        for s in (1, -1):
            q = kid(body, (0, y, -1.75), (0, s * -0.12, s * 0.16))
            sb(q, skin, s, 0.3, -0.35, -0.35, ww / 2 - 0.3, 0.75, 0.7)
            sb(body, skin, s, ww / 2 - 0.45, y - 0.7, -1.7, 0.7, 0.75, 3.6)
        body.box(skin, -ww / 2 + 0.3, y - 0.9, 1.5, ww - 0.6, 0.7, 0.6)
    body.box(skin, -0.5, -h * 0.84, -2.15, 1.0, h * 0.42, 0.6)
    for i in range(6):
        body.box(skin, -0.5, -h * 0.94 + i * h * 0.16, 1.8, 1.0, 1.0, 1.0)
    for s in (1, -1):
        q = kid(body, (0, -h * 0.94, -1.9), (0, 0, s * -0.12))
        sb(q, skin, s, 0.4, -0.35, -0.4, w * 0.42, 0.8, 0.8)
    A.skirt(body, rag, w * 0.82, 3.8, -h * 0.13, 5.0, 4, rag=0.5, lean=-0.06)
    for side, s in A.sides():
        a = arms[side]
        a.box(skin, -1.3, -1.1, -1.3, 2.6, 2.2, 2.6, s < 0)
        p = A.leg(a, s, 9.4, [(0.14, 0.5, 1.8, 1.4, 1.8, 1.5, skin), (-0.30, 0.5, 1.7, 1.2, 1.6, 1.2, skin)], joints=dark)
        p[1].box(dark, -1.0, -0.9, -1.0, 2.0, 1.7, 2.0, s < 0)
        A.hand(p[2], s, 2.4, skin, dark, fingers=4, fl=2.6, palm=1.6, curl=0.3, claw=0.9, splay=0.12)
        lg = legs[side]
        q = A.leg(lg, s, 10.8, [(-0.16, 0.5, 2.7, 1.9, 2.9, 2.1, skin), (0.18, 0.5, 2.0, 1.5, 2.2, 1.5, skin)], joints=skin)
        q[1].box(dark, -1.2, -1.0, -1.5, 2.4, 1.9, 2.2, s < 0)
        A.paw(q[2], s, 2.8, 3.4, skin, skin, dark, toes=4, h=1.2, cl=0.5)


def corpse_head(head, skin, dark, eye, h=6.5):
    m = {"skin": skin, "dark": dark, "socket": "socket", "eye": eye, "lip": dark, "tooth": "tooth", "blink": False}
    head.box(skin, -2.8, -h, -2.7, 5.6, h * 0.62, 5.6)
    head.box(skin, -2.3, -h * 0.42, -2.6, 4.6, h * 0.30, 4.6)
    head.box(dark, -1.6, -1.2, -1.2, 3.2, 1.6, 2.6)                            # stringy neck
    A.human_face(head, m, 5.6, h, 5.4, gaunt=True, mouth=False, eye_w=1.35, eye_h=1.0, nose=0.55, ears=0.8, tilt=0.18)
    for i in range(6):
        head.box("tooth", -1.5 + i * 0.52, -h * 0.17, -2.75, 0.4, 0.75, 0.5)
    jaw = head.add(Part("jaw", (0, -1.6, -1.0), (0.2, 0, 0)))
    jaw.box(skin, -2.2, 0.3, -1.9, 4.4, 1.2, 3.4)
    jaw.box(dark, -1.5, 0.2, -1.6, 3.0, 0.5, 3.0)
    jaw.box(skin, -1.1, 0.9, -2.3, 2.2, 0.9, 0.9)
    for i in range(5):
        jaw.box("tooth", -1.3 + i * 0.54, -0.35, -1.95, 0.4, 0.8, 0.45)
    for s in (1, -1):
        sb(jaw, skin, s, 1.7, -1.4, 0.2, 0.7, 2.2, 1.2)
    return jaw


def rime_husk() -> Part:
    root, body, head, arms, legs, hand = biped(12.0, 12.0, 8.0, 12.0, 0.22)
    husk_body(root, body, arms, legs, "dead_skin", "dead_dark", 12.0, 8.0, "dead_rag")
    rime = body.add(Part("rime", (0, -12.0, 0), (0, 0, 0)))                     # frost plate that breaks away when it thaws
    rime.box("rime", -4.3, -0.3, -2.5, 8.6, 2.6, 5.0)
    rime.box("rime", -3.9, 2.2, -2.6, 4.4, 3.4, 5.2)
    rime.box("rime", 0.8, 2.2, 0.2, 3.1, 4.6, 2.4)
    A.rubble(rime, ["rime", "icicle"], (-4.3, -0.4, -2.6, 8.6, 6.0, 5.2), 26, 4, (1.0, 2.4), 1.0)
    for i, (x, z, h, rx, rz) in enumerate(((-3.4, 1.4, 4.6, -0.5, -0.5), (-1.4, 2.2, 6.0, -0.75, -0.2), (1.0, 2.2, 5.2, -0.7, 0.18), (3.2, 1.4, 4.8, -0.45, 0.5), (0, 0.8, 3.4, -0.3, 0), (4.0, -0.4, 3.2, 0, 0.8), (-4.0, -0.4, 3.8, 0, -0.8))):
        A.shard(rime, "icicle", (x, 0, z), (rx, 0, rz), 1.2, h, "rime_glow")
    for i in range(7):
        rime.box("icicle", -3.8 + i * 1.2, 5.0 - (i % 3), -2.9, 0.6, 1.6 + (i * 5 % 4) * 0.6, 0.6)
    jaw = corpse_head(head, "dead_skin", "dead_dark", "rime_glow")
    head.box("rime", -3.1, -7.2, -3.0, 6.2, 1.9, 6.2)
    head.box("rime", -2.5, -7.9, -2.2, 5.0, 1.0, 4.8)
    A.rubble(head, ["rime", "icicle"], (-3.1, -7.2, -3.0, 6.2, 2.6, 6.2), 12, 8, (0.9, 1.9), 0.9)
    for i, (x, z, h, rx, rz) in enumerate(((-2.0, 0.6, 3.4, -0.7, -0.4), (0.2, 1.0, 4.4, -0.8, 0), (2.0, 0.6, 3.2, -0.7, 0.4), (-0.8, -1.2, 2.2, -0.3, -0.1))):
        A.shard(head, "icicle", (x, -7.4, z), (rx, 0, rz), 1.0, h)
    icicles = jaw.add(Part("icicles", (0, 1.6, -1.0), (0, 0, 0)))
    for x, z, h in ((-1.8, 0.4, 2.4), (-1.2, -0.7, 3.2), (-0.4, -1.0, 4.4), (0.4, -0.9, 3.4), (1.1, -0.7, 2.8), (1.8, 0.4, 3.4), (0, 0, 2.2)):
        icicles.box("icicle", x - 0.38, -0.2, z - 0.38, 0.76, h * 0.6, 0.76)
        icicles.box("icicle", x - 0.2, h * 0.5, z - 0.2, 0.4, h * 0.5, 0.4)
    for side, s in A.sides():
        ice = arms[side].add(Part(f"{side}_icicles", (0, 9.0, 0), (0, 0, 0)))
        ice.box("rime", -1.45, -4.2, -1.9, 2.9, 3.6, 3.0, s < 0)
        A.rubble(ice, ["rime", "icicle"], (-1.45, -4.2, -1.9, 2.9, 3.6, 3.0), 8, 12 + s, (0.8, 1.7), 0.8, ("n", "s", "w", "e"))
        for i, (x, z, h) in enumerate(((-1.0, 0.9, 3.0), (0.2, 1.2, 4.2), (1.1, 0.5, 2.6), (1.2, -0.6, 3.4))):
            q = kid(ice, (s * x, -0.9, z), (0.12, 0, s * -0.06))
            q.box("icicle", -0.35, 0, -0.35, 0.7, h * 0.6, 0.7, s < 0)
            q.box("icicle", -0.18, h * 0.5, -0.18, 0.36, h * 0.5, 0.36, s < 0)
        lg = legs[side]
        A.rubble(lg, ["rime"], (-1.4, 7.0, -1.3, 2.8, 4.4, 3.0), 9, 31 + s, (0.9, 1.9), 0.9, ("n", "s", "w", "e"))
        A.shard(lg, "icicle", (s * 1.2, 5.4, -0.8), (0.3, 0, s * 0.9), 0.9, 2.2)
    return root


def salt_walker() -> Part:
    root, body, head, arms, legs, hand = biped(12.0, 12.0, 8.0, 12.0, 0.15)
    husk_body(root, body, arms, legs, "dried_skin", "dried_dark", 12.0, 8.0, "dead_rag")
    corpse_head(head, "dried_skin", "dried_dark", "eye_salt", 6.8)
    salt = ["salt_crust", "salt_shade", "salt_crust"]
    crusts = [   # lumps of salt that break off one by one; the names are what the game hides
        (body, "crust_chest", (0, -11.5, 0), [(-4.5, -0.6, -2.7, 9.0, 3.4, 3.4), (-3.9, 2.6, -2.8, 7.8, 2.4, 2.0), (-2.2, 4.8, -2.5, 4.4, 2.6, 1.4)], 20),
        (body, "crust_back", (0, -12.0, 2.2), [(-4.2, -0.6, -1.2, 8.4, 5.0, 2.4), (-3.2, 4.2, -0.8, 6.4, 3.8, 1.8), (-2.0, -1.8, -0.2, 4.6, 3.0, 2.2)], 18),
        (head, "crust_head", (0, -6.8, 0), [(-3.2, -0.9, -2.9, 6.4, 1.9, 6.2), (-2.2, -1.8, -2.0, 4.8, 1.2, 4.6), (0.4, -2.8, -0.9, 2.2, 1.6, 2.2)], 12),
        (arms["left"], "crust_left_arm", (0, 2.0, 0), [(-1.7, -3.0, -1.7, 3.4, 4.2, 3.4)], 8),
        (arms["right"], "crust_right_arm", (0, 2.0, 0), [(-1.7, -3.0, -1.7, 3.4, 4.2, 3.4)], 8),
        (arms["left"], "crust_left_fist", (0, 9.5, 0), [(-1.8, -1.6, -2.3, 3.6, 3.8, 3.8)], 10),
        (arms["right"], "crust_right_fist", (0, 9.5, 0), [(-1.8, -1.6, -2.3, 3.6, 3.8, 3.8)], 10),
        (legs["left"], "crust_left_leg", (0, 3.0, 0), [(-2.0, -0.6, -2.4, 4.0, 4.4, 4.0)], 9),
        (legs["right"], "crust_right_leg", (0, 3.0, 0), [(-2.0, -0.6, -2.4, 4.0, 4.4, 4.0)], 9),
    ]
    for k, (parent, name, pivot, boxes, n) in enumerate(crusts):
        p = parent.add(Part(name, pivot, (0, 0, 0)))
        for bx in boxes:
            p.box("salt_crust", *bx, "right" in name)
        A.rubble(p, salt, boxes[0], n, 40 + k, (0.9, 2.2), 1.1)
        cube = kid(p, (boxes[0][0] * 0.4, boxes[0][1] + 0.3, boxes[0][2] * 0.4), (0.4, 0.6, 0.5))   # square salt crystals
        cube.box("salt_crust", -0.8, -1.4, -0.8, 1.6, 1.6, 1.6)
        cube.box("salt_shade", 0.2, -2.1, 0.1, 1.1, 1.1, 1.1)
    for i, (x, h, rx, rz) in enumerate(((-3.4, 3.2, -0.6, -0.6), (-1.2, 4.6, -0.8, -0.2), (1.4, 3.8, -0.8, 0.25), (3.4, 3.0, -0.5, 0.65))):
        A.shard(body.children[[c.name for c in body.children].index("crust_back")], "salt_crust", (x, -0.4, 0.6), (rx, 0, rz), 1.4, h, "salt_shade")
    return root


MOBS = [
    # id, Java model class, builder, texture size, preview scale/center y
    ("scalekin_warrior", "ScalekinWarriorModel", scalekin_warrior, (128, 128), 11.0, 12),
    ("scalekin_spitter", "ScalekinSpitterModel", scalekin_spitter, (128, 128), 11.0, 11),
    ("scalekin_brood_priest", "ScalekinBroodPriestModel", scalekin_priest, (128, 128), 10.0, 9),
    ("vowless_sworn", "VowlessSwornModel", lambda: knight("sworn"), (128, 128), 8.0, 6),
    ("vowless_lancer", "VowlessLancerModel", lambda: knight("lancer"), (128, 128), 6.0, 2),
    ("vowless_banneret", "VowlessBanneretModel", lambda: knight("banneret"), (128, 128), 7.0, 2),
    ("rime_husk", "RimeHuskModel", rime_husk, (128, 128), 9.0, 6),
    ("salt_walker", "SaltWalkerModel", salt_walker, (128, 128), 9.0, 6),
]


def write_java(cls: str, root: Part, tw: int, th: int):
    path = JAVA_DIR / f"{cls}.java"
    src = path.read_text(encoding="utf-8")
    a = src.index("// GENERATED-START")
    b = src.index("// GENERATED-END")
    src = src[:a] + "// GENERATED-START (tools/mobs/round2.py)\n" + java_layer(root, tw, th) + "\n        " + src[b:]
    path.write_text(src, encoding="utf-8")


def egg_block():
    """16x16 leathery egg: cream shell, salt flecks, darker speckle bands."""
    rng = random.Random(7)
    img = Image.new("RGBA", (16, 16))
    base, hi, lo = MATS["egg_leather"][:3]
    for y in range(16):
        for x in range(16):
            t = y / 15
            c = tuple(int(base[i] + (hi[i] - base[i]) * (1 - t) * 0.6 - (base[i] - lo[i]) * t * 0.4) for i in range(3))
            r = rng.random()
            if r < 0.1:
                c = tuple(int(v * 0.72) for v in c)
            elif r > 0.93:
                c = (246, 244, 236)
            if y in (5, 11) and x % 3 != 0:
                c = tuple(int(v * 0.85) for v in c)
            img.putpixel((x, y), (*c, 255))
    img.save(BLOCK_DIR / "scalekin_egg.png")


def main():
    preview = None
    if "--preview" in sys.argv:
        preview = Path(sys.argv[sys.argv.index("--preview") + 1])
        preview.mkdir(parents=True, exist_ok=True)
    egg_block()
    for i, (mid, cls, build, (tw, th), scale, cy) in enumerate(MOBS):
        root = build()
        while True:   # grow the texture until every box's UVs fit
            try:
                used = pack(root, tw, th)
                break
            except SystemExit:
                tw, th = (tw * 2, th) if tw <= th else (tw, th * 2)
        tex, glow = paint(root, tw, th, 200 + i)
        tex.save(TEX_DIR / f"{mid}.png")
        glow.save(TEX_DIR / f"{mid}_glow.png")
        if (JAVA_DIR / f"{cls}.java").exists():
            write_java(cls, root, tw, th)
        print(f"{mid}: uv rows {used}/{th}")
        if preview:
            for name, view in (("front", (35, 15)), ("side", (90, 5)), ("back", (215, 20))):
                render(root, tex, {}, view=view, size=(700, 700), scale=scale,
                       center=np.array([0, cy, 0], float)).save(preview / f"{mid}_{name}.png")


if __name__ == "__main__":
    main()
