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

def biped(leg_len: float, torso_h: float, torso_w: float, torso_d: float, arm_len: float, arm_w: float,
          skin: str, leg_mat: str, foot_mat: str, lean: float = 0.0):
    """root -> body, left_leg, right_leg; body -> head, left_arm, right_arm; right_arm -> right_hand.
    Feet stand on y=24. Returns (root, body, head, left_arm, right_arm, right_hand)."""
    root = Part("root")
    hip_y = 24 - leg_len
    body = root.add(Part("body", (0, hip_y, 0), (lean, 0, 0)))
    body.box(skin, -torso_w / 2, -torso_h, -torso_d / 2, torso_w, torso_h, torso_d)
    head = body.add(Part("head", (0, -torso_h, 0), (0, 0, 0)))
    lw = max(2.0, torso_w / 2 - 0.6)
    for side, s in (("left", 1), ("right", -1)):
        m = side == "right"
        leg = root.add(Part(f"{side}_leg", (s * (torso_w / 4 + 0.2), hip_y, 0), (0, 0, 0)))
        leg.box(leg_mat, -lw / 2, 0, -lw / 2, lw, leg_len - 1, lw, m)
        leg.box(foot_mat, -lw / 2 - 0.2, leg_len - 1, -lw / 2 - 1.0, lw + 0.4, 1, lw + 1.2, m)
    shoulder_y = -torso_h + 1.5
    arms = {}
    for side, s in (("left", 1), ("right", -1)):
        m = side == "right"
        arm = body.add(Part(f"{side}_arm", (s * (torso_w / 2 + arm_w / 2), shoulder_y, 0), (0, 0, 0)))
        arm.box(skin, -arm_w / 2, -1.0, -arm_w / 2, arm_w, arm_len, arm_w, m)
        arms[side] = arm
    hand = arms["right"].add(Part("right_hand", (0, arm_len - 1.5, 0), (0, 0, 0)))
    return root, body, head, arms["left"], arms["right"], hand


def lizard_head(head: Part, skin: str, snout_len: float, w: float):
    head.box(skin, -w / 2, -4.0, -3.0, w, 4.0, 5.0)
    head.box(skin, -w / 2 + 0.8, -3.0, -3.0 - snout_len, w - 1.6, 2.2, snout_len)
    head.box("eye_yellow", -w / 2 - 0.05, -3.2, -2.2, 0.2, 1.0, 1.2)
    head.box("eye_yellow", w / 2 - 0.15, -3.2, -2.2, 0.2, 1.0, 1.2, True)
    jaw = head.add(Part("jaw", (0, -0.8, -2.0), (0, 0, 0)))
    jaw.box("scale_belly", -w / 2 + 1.0, 0, -1.0 - snout_len, w - 2.0, 1.2, snout_len + 1.8)
    for side, s in (("left", 1), ("right", -1)):
        frill = head.add(Part(f"{side}_frill", (s * (w / 2), -3.0, 0.5), (0, 0, s * 0.5)))
        frill.box(skin, -0.2 if s > 0 else -0.6, -2.2, -0.5, 0.8, 2.6, 2.4, side == "right")
    return jaw


def lizard_tail(body: Part, mat: str, segs: int, length: float, w: float):
    seg, pivot = body, (0, -1.0, 2.0)
    for k in range(segs):
        ww = max(0.8, w - k * (w / segs) * 0.8)
        t = seg.add(Part(f"tail{k + 1}", pivot, (0.5 if k == 0 else -0.12, 0, 0)))
        t.box(mat, -ww / 2, -ww / 2, 0, ww, ww, length)
        seg, pivot = t, (0, 0, length - 0.3)


def scalekin_warrior() -> Part:
    root, body, head, la, ra, hand = biped(8.0, 10.0, 10.0, 6.0, 9.0, 3.6, "scale_moss", "scale_moss", "claw", 0.18)
    body.box("scale_belly", -3.5, -9.0, -3.2, 7.0, 8.0, 0.4)
    shell = body.add(Part("shell", (0, -9.5, 3.0), (0.1, 0, 0)))
    shell.box("salt_shell", -5.5, 0, 0, 11, 9.0, 2.4)
    shell.box("salt_shell", -4.0, 1.0, 2.4, 8, 6.5, 1.0)
    lizard_head(head, "scale_moss", 3.0, 6.0)
    buckler = la.add(Part("buckler", (1.6, 4.0, 0), (0, 0, 0)))
    buckler.box("salt_shell", 0, -3.5, -3.5, 1.4, 7.0, 7.0)
    hand.box("club_wood", -0.7, -0.7, -0.7, 1.4, 1.4, 1.4)
    club = hand.add(Part("weapon", (0, 0.5, -0.5), (1.4, 0, 0)))
    club.box("club_wood", -0.7, -1.0, -0.7, 1.4, 9.0, 1.4)
    club.box("club_stone", -2.0, 6.5, -2.0, 4.0, 4.0, 4.0)
    lizard_tail(body, "scale_moss", 3, 4.5, 3.4)
    return root


def scalekin_spitter() -> Part:
    root, body, head, la, ra, hand = biped(9.0, 9.0, 7.0, 4.6, 8.5, 2.6, "scale_lean", "scale_lean", "claw", 0.25)
    body.box("scale_belly", -2.5, -8.5, -2.5, 5.0, 7.5, 0.4)
    neck = body.add(Part("neck", (0, -9.0, -0.5), (-0.5, 0, 0)))
    neck.box("scale_lean", -1.6, -4.5, -1.6, 3.2, 5.0, 3.2)
    head.pivot = (0, -9.0, 0)
    body.children.remove(head)
    neck.add(head)
    head.pivot = (0, -4.5, 0)
    head.rot = (0.5, 0, 0)
    jaw = lizard_head(head, "scale_lean", 4.0, 5.0)
    sac = head.add(Part("sac", (0, 0.4, -1.5), (0, 0, 0)))
    sac.box("sac", -1.8, 0, -1.8, 3.6, 2.8, 3.4)
    for i in range(3):
        sp = body.add(Part(f"spine{i}", (0, -8.0 + i * 2.6, 2.3), (-0.4, 0, 0)))
        sp.box("salt_shell", -0.4, -1.8, 0, 0.8, 1.8, 1.4)
    hand.box("claw", -1.0, 0, -1.2, 2.0, 1.4, 1.4)
    lizard_tail(body, "scale_lean", 5, 3.8, 2.6)
    return root


def scalekin_priest() -> Part:
    root, body, head, la, ra, hand = biped(9.0, 11.0, 8.0, 5.0, 10.0, 2.8, "scale_old", "scale_old", "claw", 0.35)
    cloak = body.add(Part("cloak", (0, -11.0, 0), (0, 0, 0)))
    cloak.box("shed_skin", -4.6, 0, -3.0, 9.2, 13.0, 6.0)
    cloak.box("shed_skin", -5.0, -0.5, -3.2, 10.0, 2.0, 6.4)
    hood = head.add(Part("hood", (0, 0, 0), (0, 0, 0)))
    hood.box("shed_skin", -3.6, -5.0, -2.4, 7.2, 5.2, 5.8)
    lizard_head(head, "scale_old", 3.4, 5.4)
    staff = hand.add(Part("weapon", (0, 0.5, 0), (0, 0, 0)))
    staff.box("club_wood", -0.6, -14.0, -0.6, 1.2, 22.0, 1.2)
    for i, (y, x) in enumerate(((-13.0, 1.2), (-11.5, -1.4), (-10.0, 1.0))):
        staff.box("egg_charm", x - 0.7, y, -0.7, 1.4, 1.8, 1.4, x < 0)
    staff.box("egg_charm", -1.2, -16.5, -1.2, 2.4, 2.6, 2.4)
    lizard_tail(body, "scale_old", 3, 4.0, 2.8)
    return root


def knight(gear: str) -> Part:
    root, body, head, la, ra, hand = biped(13.0, 13.0, 9.0, 5.0, 12.0, 3.4, "steel", "steel", "steel_dark", 0.0)
    body.box("chain", -4.0, -2.0, -2.6, 8.0, 3.0, 5.2)          # mail skirt over the hips
    body.box("steel_trim", -4.7, -13.0, -2.7, 9.4, 1.0, 5.4)     # gorget
    for side, s in (("left", 1), ("right", -1)):
        pd = body.add(Part(f"{side}_pauldron", (s * 6.2, -12.8, 0), (0, 0, s * -0.25)))
        pd.box("steel_dark", -2.4, -1.4, -2.6, 4.8, 3.0, 5.2, side == "right")
    head.box("steel", -3.0, -7.0, -3.0, 6.0, 7.0, 6.0)
    head.box("steel_dark", -2.4, -4.8, -3.15, 4.8, 1.0, 0.2)     # eye slit
    head.box("steel_trim", -0.5, -8.6, -2.6, 1.0, 1.8, 5.2)      # crest
    flame = head.add(Part("flame", (0, -4.3, -1.0), (0, 0, 0)))
    flame.box("soul_flame", -2.0, -2.2, -2.0, 4.0, 3.6, 4.0)
    plume = head.add(Part("plume", (0, -7.5, 1.0), (0, 0, 0)))
    plume.box("soul_flame", -0.6, -3.5, -0.6, 1.2, 3.5, 1.2)
    if gear == "sworn":
        sword = hand.add(Part("weapon", (0, 0.5, -0.5), (1.5708, 0, 0)))
        sword.box("steel_trim", -1.8, -0.6, -0.6, 3.6, 1.2, 1.2)
        sword.box("leather", -0.5, -0.5, -0.5, 1.0, 3.0, 1.0)
        sword.box("steel", -0.8, -15.0, -0.3, 1.6, 14.4, 0.6)
        shield = la.add(Part("shield", (2.0, 5.0, 0), (0, 0, 0)))
        shield.box("banner_blue", 0, -5.0, -4.0, 1.0, 11.0, 8.0)
        shield.box("steel_trim", 1.0, -5.2, -0.6, 0.4, 11.4, 1.2)
        shield.box("steel_trim", 1.0, -1.0, -4.2, 0.4, 1.2, 8.4)
    elif gear == "lancer":
        lance = hand.add(Part("weapon", (0, 0.5, 0), (1.5708, 0, 0)))
        lance.box("lance_wood", -0.7, -30.0, -0.7, 1.4, 34.0, 1.4)
        lance.box("steel", -2.0, -2.0, -2.0, 4.0, 3.0, 4.0)       # vamplate
        lance.box("steel", -0.6, -34.0, -0.6, 1.2, 4.0, 1.2)
        pennon = lance.add(Part("pennon", (0.7, -27.0, 0), (0, 0, 0)))
        pennon.box("pennon_red", 0, 0, -0.1, 5.0, 3.0, 0.2)
    else:  # banneret
        pole = hand.add(Part("weapon", (0, 0.5, 0), (0, 0, 0)))
        pole.box("lance_wood", -0.7, -26.0, -0.7, 1.4, 34.0, 1.4)
        pole.box("steel_trim", -1.2, -27.5, -1.2, 2.4, 1.6, 2.4)
        flag = pole.add(Part("banner", (0.7, -25.5, 0), (0, 0, 0)))
        flag.box("banner_gold", 0, 0, -0.15, 8.0, 12.0, 0.3)
        flag.box("banner_blue", 2.5, 3.0, -0.25, 3.0, 5.0, 0.5)
        cape = body.add(Part("cape", (0, -12.5, 2.6), (0.08, 0, 0)))
        cape.box("banner_blue", -4.0, 0, 0, 8.0, 14.0, 0.4)
    return root


def rime_husk() -> Part:
    root, body, head, la, ra, hand = biped(12.0, 12.0, 8.0, 4.2, 12.0, 2.6, "dead_skin", "dead_skin", "rime", 0.22)
    rime = body.add(Part("rime", (0, -12.0, 0), (0, 0, 0)))
    rime.box("rime", -4.6, 0.5, -2.8, 9.2, 7.0, 5.6)
    rime.box("rime", -3.0, 7.5, 2.0, 6.0, 3.0, 1.2)
    head.box("dead_skin", -3.0, -6.5, -3.0, 6.0, 6.5, 6.0)
    head.box("rime", -3.4, -7.2, -3.4, 6.8, 3.0, 6.8)
    head.box("rime_glow", -2.2, -4.6, -3.1, 1.2, 0.8, 0.2)
    head.box("rime_glow", 1.0, -4.6, -3.1, 1.2, 0.8, 0.2, True)
    jaw = head.add(Part("jaw", (0, -1.6, -1.0), (0.2, 0, 0)))
    jaw.box("dead_skin", -2.4, 0, -2.0, 4.8, 1.6, 3.6)
    icicles = jaw.add(Part("icicles", (0, 1.6, -1.0), (0, 0, 0)))
    for x, h in ((-1.6, 3.0), (-0.4, 4.2), (0.8, 2.6), (1.8, 3.4)):
        icicles.box("icicle", x - 0.4, 0, -0.4, 0.8, h, 0.8)
    for arm, side in ((la, "left"), (ra, "right")):
        ice = arm.add(Part(f"{side}_icicles", (0, 9.0, 0), (0, 0, 0)))
        ice.box("rime", -1.7, -3.0, -1.7, 3.4, 3.4, 3.4, side == "right")
        for dx in (-0.8, 0.8):
            ice.box("icicle", dx - 0.35, 0.4, -0.35, 0.7, 3.4, 0.7, side == "right")
    return root


def salt_walker() -> Part:
    root, body, head, la, ra, hand = biped(12.0, 12.0, 8.0, 4.4, 12.0, 3.0, "dried_skin", "dried_skin", "salt_crust", 0.15)
    head.box("dried_skin", -3.0, -6.8, -3.0, 6.0, 6.8, 6.0)
    head.box("eye_salt", -2.2, -4.5, -3.1, 1.0, 0.8, 0.2)
    head.box("eye_salt", 1.2, -4.5, -3.1, 1.0, 0.8, 0.2, True)
    jaw = head.add(Part("jaw", (0, -1.4, -1.0), (0.15, 0, 0)))
    jaw.box("dried_skin", -2.4, 0, -2.0, 4.8, 1.4, 3.6)
    crusts = [
        (body, "crust_chest", (0, -11.5, 0), [(-4.8, 0, -3.0, 9.6, 6.5, 6.0), (-2.5, 6.5, -2.9, 5.0, 3.0, 1.0)]),
        (body, "crust_back", (0, -12.0, 2.2), [(-4.4, -1.0, 0, 8.8, 9.0, 2.0), (-1.5, -2.6, 0.5, 3.0, 2.0, 1.4)]),
        (head, "crust_head", (0, -6.8, 0), [(-3.6, -1.6, -3.4, 7.2, 2.6, 7.0), (0.8, -3.2, -1.0, 2.0, 1.8, 2.0)]),
        (la, "crust_left_arm", (0, 2.0, 0), [(-2.0, -2.6, -2.0, 4.0, 5.0, 4.0)]),
        (ra, "crust_right_arm", (0, 2.0, 0), [(-2.0, -2.6, -2.0, 4.0, 5.0, 4.0)]),
        (la, "crust_left_fist", (0, 9.5, 0), [(-2.1, -1.0, -2.1, 4.2, 3.6, 4.2)]),
        (ra, "crust_right_fist", (0, 9.5, 0), [(-2.1, -1.0, -2.1, 4.2, 3.6, 4.2)]),
    ]
    for parent, name, pivot, boxes in crusts:
        p = parent.add(Part(name, pivot, (0, 0, 0)))
        for bx in boxes:
            p.box("salt_crust", *bx, "right" in name)
    for side, s in (("left", 1), ("right", -1)):
        leg = next(c for c in root.children if c.name == f"{side}_leg")
        lc = leg.add(Part(f"crust_{side}_leg", (0, 3.0, 0), (0, 0, 0)))
        lc.box("salt_crust", -2.3, -1.0, -2.3, 4.6, 5.0, 4.6, side == "right")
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
        used = pack(root, tw, th)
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
