"""The Continent 1 land and sky myth beasts (DESIGN-DOCUMENT §33e "Land and sky additions").

Not run on its own: tools/mobs/wave.py imports this and appends MOBS to its own list, so these models land in
WaveLayers.java and are animated by WaveModel like every other wave mob (part names: body, neck, head, jaw,
leg_*, arm_*, wing_*, tailN, mane, ear_*). Synced states show through waveForm(): an f2_ part is visible at
form 2 and up, f3_ at form 3 (each entity's waveForm() says which state maps to which form).

Each takes the seed's idea and changes a few details (owner rule 2026-12-21); what changed is written in §33e.
"""
from __future__ import annotations

import math

import wave as W
from mobmodel import Part

W.MATS.update({
    # Tarnmare: black-green wet horse, weed mane, gills, river-stone hooves, reed saddle
    "tm_hide": ((30, 46, 40), (56, 78, 66), (14, 22, 18), "smooth", False),
    "tm_weed": ((46, 84, 50), (80, 124, 70), (22, 44, 24), "leaf", False),
    "tm_gill": ((150, 50, 56), (200, 90, 90), (90, 24, 30), "bands", False),
    "tm_stone": ((118, 122, 116), (156, 160, 152), (80, 84, 80), "rock", False),
    "tm_reed": ((150, 150, 80), (190, 186, 110), (100, 100, 50), "grain", False),
    "tm_eye": ((170, 230, 200), (230, 255, 240), (100, 170, 140), "eye", True),
    # Stiffwalkers: grey-blue funeral wraps, paper talismans with the System's sigil, ashen skin
    "sw_wrap": ((92, 104, 120), (126, 138, 152), (60, 68, 82), "bands", False),
    "sw_wrap_dark": ((58, 64, 78), (84, 92, 106), (34, 38, 48), "bands", False),
    "sw_skin": ((150, 160, 150), (184, 192, 182), (104, 114, 104), "skin", False),
    "sw_talisman": ((226, 204, 120), (248, 232, 170), (180, 150, 70), "paper", False),
    "sw_sigil": ((80, 210, 255), (190, 245, 255), (30, 140, 210), "ink", True),
    "sw_chain": ((96, 96, 100), (140, 140, 146), (60, 60, 64), "chain", False),
    "sw_eye": ((120, 230, 255), (220, 250, 255), (60, 160, 220), "eye", True),
    # Shrikeflock: heron-sized, ash-teal with bronze-tipped feathers, spoon beak
    "sf_feather": ((86, 104, 104), (120, 140, 138), (52, 66, 66), "feather", False),
    "sf_bronze": ((176, 116, 56), (226, 170, 96), (120, 74, 30), "metal", False),
    "sf_beak": ((60, 56, 50), (96, 90, 80), (34, 30, 26), "smooth", False),
    "sf_leg": ((150, 130, 90), (186, 166, 120), (100, 84, 56), "smooth", False),
    # Snatchwings: gaunt slate-grey harpies, long black hair over the face
    "sn_wing": ((84, 90, 100), (118, 124, 134), (50, 54, 62), "feather", False),
    "sn_skin": ((150, 136, 126), (182, 168, 156), (106, 92, 84), "skin", False),
    "sn_hair": ((26, 24, 28), (56, 52, 58), (10, 10, 12), "fur", False),
    "sn_talon": ((60, 54, 44), (100, 92, 76), (30, 26, 20), "smooth", False),
    "sn_loot": ((130, 96, 60), (170, 130, 86), (84, 60, 34), "plank", False),
    "sn_eye": ((240, 200, 90), (255, 240, 180), (190, 140, 40), "eye", True),
    # Onestilt: blue-black crane with red spots, one jointed leg, white bone beak
    "os_feather": ((34, 40, 66), (64, 72, 104), (16, 20, 34), "spots", False),
    "os_red": ((190, 44, 40), (236, 90, 70), (130, 20, 20), "feather", False),
    "os_bone": ((230, 224, 208), (250, 248, 238), (176, 168, 150), "bone", False),
    "os_leg": ((70, 40, 40), (110, 70, 64), (40, 20, 20), "smooth", False),
    "os_flame": ((255, 120, 40), (255, 210, 120), (210, 60, 20), "flame", True),
    # Hookwing: eagle front, lynx back; grey-brown with storm-blue wing bands
    "hw_feather": ((112, 96, 78), (150, 134, 112), (72, 60, 46), "feather", False),
    "hw_band": ((60, 92, 140), (100, 136, 186), (34, 56, 96), "bands", False),
    "hw_fur": ((150, 128, 100), (186, 166, 136), (100, 82, 60), "fur", False),
    "hw_beak": ((212, 176, 70), (244, 214, 120), (160, 120, 30), "smooth", False),
    "hw_talon": ((210, 180, 80), (240, 214, 130), (150, 120, 40), "smooth", False),
    "hw_crest": ((70, 62, 54), (104, 94, 82), (40, 34, 28), "feather", False),
    # Hoardmaw: jade lion-dog with coin scales, one curled horn
    "hm_jade": ((60, 150, 110), (100, 196, 150), (30, 96, 66), "scale", False),
    "hm_coin": ((230, 186, 70), (255, 228, 140), (170, 128, 30), "speck", False),
    "hm_horn": ((240, 230, 200), (255, 252, 236), (190, 176, 140), "smooth", False),
    "hm_wing": ((86, 170, 130), (130, 210, 170), (50, 120, 86), "feather", False),
    "hm_eye": ((250, 220, 80), (255, 250, 180), (200, 160, 30), "eye", True),
    # Lumenhoof: moss-jade scaled deer-dragon, one soft white-wood antler, light mane
    "lh_scale": ((92, 150, 110), (136, 190, 150), (54, 100, 70), "scale", False),
    "lh_belly": ((210, 220, 190), (236, 242, 220), (160, 172, 140), "bands", False),
    "lh_antler": ((236, 230, 214), (252, 250, 240), (190, 182, 160), "bark", False),
    "lh_mane": ((200, 255, 220), (250, 255, 250), (130, 220, 170), "glass", True),
    "lh_hoof": ((60, 70, 54), (96, 108, 86), (34, 40, 30), "smooth", False),
    "lh_eye": ((150, 255, 200), (230, 255, 240), (80, 200, 140), "eye", True),
    # Lorehorn: pale goat-lion, six eyes (two open), mist beard, curled horns
    "lo_fur": ((222, 214, 196), (244, 238, 224), (176, 166, 146), "wool", False),
    "lo_mane": ((236, 230, 220), (252, 250, 246), (190, 184, 172), "fur", False),
    "lo_mist": ((220, 236, 245), (250, 254, 255), (170, 196, 214), "glass", True),
    "lo_horn": ((160, 140, 110), (196, 178, 146), (110, 94, 70), "bark", False),
    "lo_eye": ((250, 200, 90), (255, 244, 190), (200, 140, 40), "eye", True),
    "lo_lid": ((150, 140, 124), (180, 172, 156), (110, 100, 86), "skin", False),
    "lo_hoof": ((80, 70, 60), (116, 104, 90), (50, 42, 36), "smooth", False),
    # Marblewidow: pale veined marble, stone snake hair, cracked porcelain mask
    "mw_marble": ((214, 210, 200), (240, 238, 232), (160, 154, 144), "rock", False),
    "mw_vein": ((120, 116, 130), (160, 156, 170), (80, 76, 90), "bands", False),
    "mw_snake": ((150, 146, 132), (190, 186, 172), (100, 96, 84), "scale", False),
    "mw_mask": ((246, 242, 232), (255, 255, 250), (200, 194, 180), "smooth", False),
    "mw_crack": ((60, 56, 60), (100, 96, 100), (30, 28, 30), "smooth", False),
    "mw_gaze": ((120, 255, 170), (230, 255, 240), (50, 200, 110), "eye", True),
    "mw_cloth": ((120, 70, 90), (160, 104, 124), (80, 40, 58), "bands", False),
    # Mismane: lion with a ram head on the shoulder and a serpent tail
    "mm_fur": ((170, 120, 70), (206, 160, 104), (120, 80, 40), "fur", False),
    "mm_mane": ((130, 46, 36), (176, 80, 60), (80, 22, 18), "fur", False),
    "mm_ram": ((34, 30, 30), (64, 58, 56), (16, 14, 14), "wool", False),
    "mm_ramhorn": ((150, 130, 100), (190, 170, 136), (100, 84, 60), "bark", False),
    "mm_gold": ((255, 200, 60), (255, 240, 160), (210, 150, 20), "eye", True),
    "mm_snake": ((70, 90, 50), (104, 128, 76), (40, 54, 26), "scale", False),
    "mm_claw": ((220, 210, 190), (244, 238, 226), (170, 160, 140), "bone", False),
    "mm_mouth": ((120, 40, 44), (160, 70, 70), (70, 20, 24), "slime", False),
    # Thricemaw: grey-black hound, three heads (cinder, rime, rot), chain-link mane
    "tm3_hide": ((52, 52, 56), (84, 84, 90), (26, 26, 30), "fur", False),
    "tm3_chain": ((110, 108, 112), (156, 154, 160), (70, 68, 72), "chain", False),
    "tm3_cinder": ((255, 110, 30), (255, 200, 110), (200, 50, 10), "flame", True),
    "tm3_rime": ((180, 230, 255), (240, 252, 255), (120, 180, 220), "glass", True),
    "tm3_rot": ((140, 210, 60), (200, 250, 130), (80, 150, 30), "slime", True),
    "tm3_tooth": ((230, 224, 206), (250, 248, 236), (180, 170, 150), "bone", False),
    "tm3_gum": ((80, 30, 34), (120, 56, 60), (44, 14, 16), "slime", False),
})


# ----------------------------------------------------------------- shared detail (owner 2026-12-22: "add more
# details 3d"). Stick legs become shaped legs, barrels get shoulders, haunches and a belly line.
def _part(parent, name):
    for c in parent.children:
        if c.name == name:
            return c
    raise KeyError(name)


def mx(s, x, w):
    """x of a box that runs outward from the centre line: as given on the left (s > 0), mirrored on the right."""
    return x if s > 0 else -x - w


def shaped_legs(root, mat, leg, lw, joint=None, fetlock=None, paw=None, back_thick=1.0):
    """Every quad leg_*: a thick upper leg that runs up into the body (heavier at the back), a knee or hock knob
    halfway down, a fetlock above the foot, and optionally a paw or hoof cap."""
    for lg in root.children:
        if not lg.name.startswith("leg_") or len(lg.name) != 6:
            continue
        back, m = lg.name[4] == "b", lg.name[5] == "r"
        t = (1.0 + 0.6 * back_thick) if back else 0.7
        lg.box(mat, -lw / 2 - t * 0.8, -3, -lw / 2 - t * (1.1 if back else 0.6), lw + t * 1.6, leg * 0.42 + 3,
               lw + t * (1.7 if back else 1.2), m)
        lg.box(joint or mat, -lw / 2 - 0.3, leg * 0.5, -lw / 2 - 0.3 + (0.5 if back else -0.2), lw + 0.6, 1.4,
               lw + 0.6, m)
        lg.box(fetlock or mat, -lw / 2 - 0.25, leg - 2.8, -lw / 2 - 0.25, lw + 0.5, 1.3, lw + 0.6, m)
        if paw:
            lg.box(paw, -lw / 2 - 0.4, leg - 1.6, -lw / 2 - 1.4, lw + 0.8, 1.6, lw + 1.6, m)


def body_mass(body, mat, w, h, l, belly=None, front=True, back=True):
    """Shoulders and haunches that stand a little proud of the barrel, and a belly that hangs below it."""
    if front:
        body.box(mat, -w / 2 - 0.6, -h + 0.5, -l / 2 + 0.6, w + 1.2, h - 1.6, l * 0.28)
    if back:
        body.box(mat, -w / 2 - 0.5, -h + 0.3, l / 2 - l * 0.3 - 0.4, w + 1.0, h - 1.2, l * 0.3)
    body.box(belly or mat, -w / 2 + 1.2, -1.4, -l * 0.3, w - 2.4, 2.2, l * 0.58)


def spine_ridge(body, mat, h, z0, z1, n, size=1.0, y_off=0.0):
    for k in range(n):
        z = z0 + (z1 - z0) * k / max(1, n - 1)
        hh = size * (1.2 - 0.4 * abs(k / max(1, n - 1) - 0.4))
        body.box(mat, -size * 0.35, -h - hh + 0.3 + y_off, z - size * 0.4, size * 0.7, hh, size * 0.8)


def tarnmare():
    """A black-green horse that looks tame in the shallows: a wet weed mane, gill slits at the throat, hooves of
    river stone, pale glassy eyes. Form 2 (the lure) wears a saddle of woven reeds."""
    root, body = W.quad(10, 10, 22, 12, 3.2, "tm_hide", "tm_hide", "tm_stone")
    neck = body.add(Part("neck", (0, -8, -9), (0.75, 0, 0)))
    neck.box("tm_hide", -2.5, -10, -3, 5, 11, 6)
    neck.box("tm_weed", -1, -11, 1.5, 2, 12, 3)                         # weed mane down the neck
    for k in range(4):
        neck.box("tm_weed", -1.6 + (k % 2) * 1.6, -9 + k * 2.6, 3.8, 1.2, 3.6, 0.8)
    neck.box("tm_gill", -2.6, -4, -3.1, 5.2, 3, 0.2)                     # gills at the throat
    head = neck.add(Part("head", (0, -10, -1), (-0.65, 0, 0)))
    head.box("tm_hide", -2.6, -3, -4, 5.2, 5, 6)
    head.box("tm_hide", -2, -2.4, -10, 4, 4, 6)
    head.box("tm_weed", -1.2, -4.6, -2, 2.4, 2, 4)                       # forelock
    W.eyes(head, 2.65, -2, -2.4, "tm_eye", 1.0)
    jaw = head.add(Part("jaw", (0, 1.5, -4)))
    jaw.box("tm_hide", -1.8, 0, -6, 3.6, 1.4, 6)
    for side, s in (("l", 1), ("r", -1)):
        e = head.add(Part(f"ear_{side}", (s * 1.8, -3, -0.5), (0.15, 0, s * 0.25)))
        e.box("tm_hide", -0.6, -2.6, -0.5, 1.2, 2.6, 1, s < 0)
    W.tail_chain(body, "tm_weed", 3, 4.5, 2.4, (0, -8, 11), -1.0)
    f2 = body.add(Part("f2_saddle", (0, -10, -2)))
    f2.box("tm_reed", -5.4, -0.6, -4, 10.8, 1.2, 9)
    f2.box("tm_reed", -5.6, 0.6, -3, 0.6, 6, 7)
    f2.box("tm_reed", 5.0, 0.6, -3, 0.6, 6, 7)
    # detail: shaped legs with weed at the fetlocks, shoulders and haunches, face and throat
    shaped_legs(root, "tm_hide", 12, 3.2, fetlock="tm_weed")
    body_mass(body, "tm_hide", 10, 10, 22)
    for s in (1, -1):
        for k in range(3):                                                 # weed caught along the flanks
            body.box("tm_weed", mx(s, 5.0, 0.5), -4.5 + k * 0.6, -6 + k * 5, 0.5, 3.4, 1.6, s < 0)
    neck.box("tm_hide", -2.2, -9.5, -3.6, 4.4, 9, 1.2)                     # throat
    neck.box("tm_gill", -2.7, -6.2, -2.4, 5.4, 0.6, 3)
    neck.box("tm_gill", -2.7, -7.6, -2.0, 5.4, 0.6, 2.6)
    head.box("tm_hide", -2.9, -3.5, -4.6, 5.8, 1.1, 2.6)                   # brow
    head.box("tm_hide", -2.9, -1.2, -3.8, 5.8, 2.8, 3.6)                   # cheeks
    head.box("tm_hide", -2.2, -2.7, -10.6, 4.4, 3.2, 1.4)                  # soft muzzle
    head.box("eye_black", -1.7, -2.2, -10.7, 1.0, 0.8, 0.2)                # nostrils
    head.box("eye_black", 0.7, -2.2, -10.7, 1.0, 0.8, 0.2, True)
    return root


def stiffwalker(kind=0):
    """Stiff, arms-forward corpses in our own funeral wraps: grey-blue cloth bands, paper talismans marked with the
    System's sigil, ashen skin. kind 1 (Gravewrapped) is wrapped thicker and dragging grave chains; kind 2
    (Talisman-Torn) is taller, its talismans torn half off and its eyes lit. Form 2 (frozen by a Binding
    Talisman) shows a glowing seal on the forehead."""
    big = [1.0, 1.06, 1.12][kind]
    root, body, head, la, ra = W.biped(12, 12 * big, 8 * big, 4.4, 11, 3, "sw_wrap", "sw_wrap_dark", "sw_wrap_dark")
    head.box("sw_skin", -3.2, -7, -3.4, 6.4, 7, 6.4)
    head.box("sw_wrap_dark", -3.5, -8, -3.6, 7, 2, 7)                    # a wrap round the crown
    head.box("sw_wrap", -3.6, -1.6, -3.7, 7.2, 1.6, 7.2)                 # chin wrap
    W.eyes(head, 1.4, -4.2, -3.4, "sw_eye" if kind == 2 else "eye_black", 0.9)
    tal = head.add(Part("talisman", (0, -6.6, -3.5), (0.12 if kind < 2 else 0.6, 0, 0)))
    tal.box("sw_talisman", -1.4, 0, -0.3, 2.8, 6.4 if kind < 2 else 3.6, 0.3)
    tal.box("sw_sigil", -0.8, 1.2, -0.4, 1.6, 1.6, 0.1)
    for arm in (la, ra):                                                 # arms straight out in front
        arm.rot = (-1.45, 0, 0)
        arm.box("sw_skin", -1.4, 9.6, -1.4, 2.8, 2.2, 2.8)               # hands out of the sleeves
    body.box("sw_wrap_dark", -4 * big - 0.3, -12 * big + 3, -2.5, 8 * big + 0.6, 1.4, 5)   # sash
    body.box("sw_talisman", -1.2, -9, -2.6, 2.4, 5, 0.2)                 # chest talisman
    if kind == 1:
        body.box("sw_wrap", -4.6, -12 * big, -2.8, 9.2, 12 * big, 0.6)
        for k in range(3):
            ch = body.add(Part(f"chain{k}", (-3 + k * 3, -4, -2.4), (0.2, 0, 0)))
            ch.box("sw_chain", -0.5, 0, -0.5, 1, 10, 1)
    if kind == 2:
        for k in range(4):                                               # torn talismans fluttering
            t = body.add(Part(f"scrap{k}", (-3 + k * 2, -11 * big + k, -2.4), (0.4, 0, 0.3 - k * 0.2)))
            t.box("sw_talisman", -0.8, 0, -0.1, 1.6, 4, 0.2)
    f2 = head.add(Part("f2_seal", (0, -5, -3.9)))
    f2.box("sw_sigil", -2, -2, -0.2, 4, 4, 0.2)
    # detail: robe hem, collar, shoulder caps, cuffs, long nails, face
    body.box("sw_wrap_dark", -4 * big - 0.6, -1.6, -2.9, 8 * big + 1.2, 3.2, 5.8)       # robe hem
    body.box("sw_wrap", -2.8, -12 * big - 0.4, -2.8, 5.6, 1.4, 5.6)                      # high collar
    body.box("sw_wrap", -0.4, -12 * big + 1, -2.75, 0.8, 12 * big - 2, 0.3)              # robe seam
    for arm in (la, ra):
        arm.box("sw_wrap_dark", -1.9, -1.6, -1.9, 3.8, 3.2, 3.8)                         # shoulder caps
        arm.box("sw_wrap_dark", -1.8, 7.4, -1.8, 3.6, 1.8, 3.6)                          # cuffs
        for f in range(3):                                                               # long grey nails
            arm.box("sn_talon", -1.2 + f * 0.95, 11.6, -1.1, 0.5, 2.2, 0.5)
    for side in ("leg_l", "leg_r"):
        _part(root, side).box("sw_wrap_dark", -2.2, 9.4, -2.6, 4.4, 1.4, 4.6)            # bound ankles
    head.box("sw_skin", -0.5, -3.6, -3.9, 1, 1.6, 0.6)                                   # nose
    head.box("sw_wrap_dark", -2.8, -5.0, -3.55, 5.6, 0.5, 0.3)                           # heavy brow
    head.box("sw_skin", -3.4, -5.2, -1.6, 0.4, 2.0, 1.8)                                 # ears
    head.box("sw_skin", 3.0, -5.2, -1.6, 0.4, 2.0, 1.8, True)
    return root


def shrikeflock():
    """A heron-sized bird of ash-teal plumage whose flight feathers end in bronze points (they shoot them),
    a spoon-shaped dark beak and a short crest."""
    root, body = W.bird(6, 7, 11, 10, "sf_feather", "sf_feather", "sf_leg")
    for side, s in (("l", 1), ("r", -1)):
        wg = body.children[[c.name for c in body.children].index(f"wing_{side}")]
        for k in range(5):
            wg.box("sf_bronze", (0 if s > 0 else -0.8) + s * 0.1, 4.5, 1 + k * 1.8, 0.8, 1.6, 1.2)
    neck = body.add(Part("neck", (0, -6, -4.5), (0.4, 0, 0)))
    neck.box("sf_feather", -1.2, -7, -1.2, 2.4, 7.5, 2.4)
    head = neck.add(Part("head", (0, -7, 0), (-0.4, 0, 0)))
    head.box("sf_feather", -1.6, -2.8, -2.4, 3.2, 3, 3.6)
    head.box("sf_beak", -0.6, -1.6, -8, 1.2, 0.8, 5.8)
    head.box("sf_beak", -1.2, -1.8, -9.6, 2.4, 1.2, 2.0)                 # the spoon
    head.box("sf_bronze", -0.4, -4.4, -0.6, 0.8, 1.8, 2.4)               # crest
    W.eyes(head, 1.65, -2, -1.6, "eye_black", 0.7)
    W.tail_chain(body, "sf_feather", 1, 4, 3, (0, -4, 5.4), 0.3)
    body.children[-1].box("sf_bronze", -1.5, -0.4, 3.2, 3, 0.8, 1.2)
    # detail: coverts and primaries, a puffed breast, feathered thighs, toes, a brow
    for side, s in (("l", 1), ("r", -1)):
        wg = _part(body, f"wing_{side}")
        wg.box("sf_feather", mx(s, 0.6, 0.8), 0.2, 0.4, 0.8, 2.6, 6.4, s < 0)          # coverts
        for k in range(3):                                                             # long primaries
            wg.box("sf_feather", mx(s, 0.1, 0.6), 2.4 + k * 0.9, 9.4, 0.6, 0.8, 2.6 + k)
        lg = _part(root, f"leg_{side}")
        lg.box("sf_feather", -1.3, -1.6, -1.5, 2.6, 3.6, 3)                            # feathered thigh
        lg.box("sf_leg", -0.7, 5.0, -0.7, 1.4, 1.2, 1.4)                               # knee
        for k in range(3):
            lg.box("sf_leg", -1.1 + k * 0.8, 9.6, -3.4, 0.5, 0.4, 1.6)                 # toes
        lg.box("sf_leg", -0.25, 9.6, 1.0, 0.5, 0.4, 1.4)
    body.box("sf_feather", -2.7, -6.2, -6.4, 5.4, 4.8, 1.4)                            # puffed breast
    body.box("sf_feather", -3.3, -7.4, -2.5, 6.6, 1.0, 7)                              # back mantle
    neck.box("sf_feather", -1.5, -3.2, -1.9, 3.0, 3.2, 1.0)                            # throat plumes
    head.box("sf_feather", -1.8, -3.1, -2.4, 3.6, 0.8, 1.8)                            # brow
    head.box("sf_beak", -0.8, -1.9, -4.4, 1.6, 1.2, 2.2)                               # beak base
    return root


def snatchwing():
    """A gaunt bird-woman with ragged slate wings, hooked talons and long black hair hanging over her face
    (only the eyes show through). Form 2 carries a stolen bundle in her talons."""
    root = Part("root")
    body = root.add(Part("body", (0, 12, 0), (0.25, 0, 0)))
    body.box("sn_skin", -3, -9, -1.8, 6, 9, 3.6)
    body.box("sn_wing", -3.2, -3, -2, 6.4, 3, 4)                         # feathered hips
    head = body.add(Part("head", (0, -9, 0)))
    head.box("sn_skin", -2.4, -5, -2.6, 4.8, 5, 4.6)
    head.box("sn_hair", -2.8, -5.6, -2.8, 5.6, 1.4, 5.6)
    head.box("sn_hair", -2.8, -4.6, -3.0, 5.6, 9, 0.6)                   # hair over the face
    head.box("sn_hair", -2.9, -4.6, 1.8, 5.8, 10, 1.2)
    head.box("sn_eye", -1.6, -3.2, -3.1, 0.8, 0.6, 0.1)
    head.box("sn_eye", 0.8, -3.2, -3.1, 0.8, 0.6, 0.1)
    for side, s in (("l", 1), ("r", -1)):
        wg = body.add(Part(f"wing_{side}", (s * 3, -8.5, 0), (0, 0, s * -0.3)))
        x0 = 0 if s > 0 else -14
        wg.box("sn_wing", x0, -0.5, -1, 14, 1, 5)
        for k in range(5):                                               # ragged trailing feathers
            wg.box("sn_wing", x0 + k * 2.8 + (0.3 if s > 0 else 0), 0, 3.6, 1.8, 0.8, 3 + (k % 3) * 1.4)
        lg = root.add(Part(f"leg_{side}", (s * 1.6, 12, 0.5)))
        lg.box("sn_wing", -1.2, 0, -1.2, 2.4, 5, 2.4)
        lg.box("sn_talon", -0.6, 5, -0.6, 1.2, 6, 1.2)
        lg.box("sn_talon", -1.4, 11, -2.6, 2.8, 1, 3.4)
    f2 = root.add(Part("f2_loot", (0, 19, -1)))
    f2.box("sn_loot", -2, 0, -2, 4, 3.5, 4)
    # detail: feather mantle, ribs, wrist claws and coverts, feathered thighs and toes, face
    body.box("sn_wing", -3.9, -9.6, -2.3, 7.8, 2.8, 4.6)                               # feather mantle
    for k in range(3):                                                                 # gaunt ribs
        body.box("sn_skin", -2.8, -6.8 + k * 1.2, -2.05, 5.6, 0.5, 0.3)
    body.box("sn_skin", -1, -9.8, -1, 2, 1.2, 2)                                       # neck
    for side, s in (("l", 1), ("r", -1)):
        wg = _part(body, f"wing_{side}")
        wg.box("sn_wing", mx(s, 1, 12), -0.9, 0.4, 12, 0.6, 2.8)                       # coverts
        wg.box("sn_talon", mx(s, 13.6, 0.8), -0.6, -2, 0.8, 0.8, 1.4)                  # wrist claw
        lg = _part(root, f"leg_{side}")
        lg.box("sn_wing", -1.7, -0.6, -1.7, 3.4, 3.4, 3.4)                             # ragged thighs
        for k in range(3):
            lg.box("sn_talon", -1.3 + k * 1.0, 11.0, -4.0, 0.6, 1.0, 1.4)              # hooked toes
        lg.box("sn_talon", -0.3, 11.0, 0.8, 0.6, 1.0, 1.2)
    head.box("sn_skin", -0.4, -2.6, -2.9, 0.8, 1.0, 0.4)                               # beaked nose
    head.box("sn_hair", -3.0, -4.6, -2.5, 0.6, 8, 4.4)                                 # side locks
    head.box("sn_hair", 2.4, -4.6, -2.5, 0.6, 8, 4.4, True)
    return root


def onestilt():
    """A tall crane on one jointed red leg, blue-black feathers spotted red, a white bone beak; embers flicker in
    its throat. Hops."""
    root = Part("root")
    body = root.add(Part("body", (0, 2, 0)))
    body.box("os_feather", -3.5, -7, -6, 7, 7, 13)
    body.box("os_red", -3.6, -6, 6.5, 7.2, 4, 3)                          # red tail plumes
    for side, s in (("l", 1), ("r", -1)):
        wg = body.add(Part(f"wing_{side}", (s * 3.5, -6.4, -5)))
        wg.box("os_feather", 0 if s > 0 else -0.8, 0, 0, 0.8, 5.6, 12, s < 0)
        wg.box("os_red", (0 if s > 0 else -0.8) + s * 0.05, 4.8, 8, 0.8, 1.2, 4)
    neck = body.add(Part("neck", (0, -6, -5), (0.2, 0, 0)))
    neck.box("os_feather", -1.3, -13, -1.3, 2.6, 13.5, 2.6)
    neck.box("os_flame", -0.8, -6, -1.5, 1.6, 2, 0.4)                     # ember glow in the throat
    head = neck.add(Part("head", (0, -13, 0), (-0.2, 0, 0)))
    head.box("os_feather", -1.8, -3, -2.6, 3.6, 3.4, 4)
    head.box("os_red", -1.2, -4, -1.4, 2.4, 1.2, 2.6)                     # red crown
    head.box("os_bone", -0.7, -1.8, -10, 1.4, 1.4, 7.4)
    W.eyes(head, 1.85, -2.2, -1.8, "os_flame", 0.7)
    jaw = head.add(Part("jaw", (0, -0.4, -2.6)))
    jaw.box("os_bone", -0.6, 0, -6.6, 1.2, 0.8, 6.6)
    lg = root.add(Part("leg_l", (0, 2, 0.5)))
    lg.box("os_leg", -0.8, 0, -0.8, 1.6, 11, 1.6)
    knee = lg.add(Part("shin", (0, 11, 0), (0.25, 0, 0)))
    knee.box("os_leg", -0.6, 0, -0.6, 1.2, 11, 1.2)
    knee.box("os_leg", -1.6, 10.4, -3.0, 3.2, 0.6, 4.2)
    # detail: breast, back mantle, coverts and primaries, a feathered thigh, ankle, toes, cheek patches
    body.box("os_feather", -3, -6.2, -7.2, 6, 5, 1.4)
    body.box("os_feather", -3.9, -7.5, -3, 7.8, 1.1, 8.4)
    for side, s in (("l", 1), ("r", -1)):
        wg = _part(body, f"wing_{side}")
        wg.box("os_feather", mx(s, 0.6, 0.8), 0.4, 0.6, 0.8, 3.0, 8, s < 0)
        for k in range(3):
            wg.box("os_feather", mx(s, 0.1, 0.6), 2.2 + k * 1.0, 11.6, 0.6, 0.9, 2.6 + k)
    lg.box("os_feather", -1.7, -1.2, -1.7, 3.4, 4.2, 3.4)                              # feathered thigh
    knee.box("os_leg", -0.9, 9.2, -0.9, 1.8, 1.2, 1.8)                                  # ankle
    for k in range(3):
        knee.box("os_leg", -1.5 + k * 1.2, 10.4, -4.8, 0.6, 0.4, 1.8)                   # toes
    head.box("os_red", -1.95, -1.6, -2.4, 3.9, 1.2, 1.6)                                # red cheeks
    head.box("os_bone", -0.9, -2.1, -4.0, 1.8, 1.8, 1.6)                                # beak base
    return root


def hookwing():
    """Front half an eagle (hooked, crested beak, golden talons), back half a lynx (tufted ears, short tail);
    grey-brown with storm-blue bands across the wings."""
    root, body = W.quad(10, 9, 22, 10, 3, "hw_fur", "hw_fur", "hw_fur")
    body.box("hw_feather", -5.2, -9.2, -11.2, 10.4, 9.4, 10)             # feathered chest and shoulders
    for name in ("fl", "fr"):                                             # eagle forelegs with talons
        lg = root.children[[c.name for c in root.children].index(f"leg_{name}")]
        lg.boxes.clear()
        lg.box("hw_feather", -1.6, 0, -1.6, 3.2, 5, 3.2)
        lg.box("hw_talon", -1, 5, -1, 2, 4, 2)
        lg.box("hw_talon", -1.8, 9, -3.4, 3.6, 1, 4.4)
    neck = body.add(Part("neck", (0, -7, -10), (0.5, 0, 0)))
    neck.box("hw_feather", -2.6, -7, -2.6, 5.2, 8, 5.2)
    head = neck.add(Part("head", (0, -7, 0), (-0.5, 0, 0)))
    head.box("hw_feather", -2.8, -4.6, -4, 5.6, 5, 6)
    head.box("hw_beak", -1.2, -3.6, -7.4, 2.4, 2.6, 3.6)
    head.box("hw_beak", -0.9, -1.4, -8.2, 1.8, 1.8, 1.4)                  # the hook
    W.eyes(head, 2.85, -3.4, -2.6, "eye_black", 0.9)
    for k in range(3):                                                    # swept crest
        c = head.add(Part(f"crest{k}", (-1 + k, -4.6, -1 + k * 1.2), (-0.9, 0, 0)))
        c.box("hw_crest", -0.5, -4 - k, -0.5, 1, 4 + k, 1)
    for side, s in (("l", 1), ("r", -1)):
        e = head.add(Part(f"ear_{side}", (s * 2.4, -4.6, 1), (-0.2, 0, s * 0.2)))
        e.box("hw_fur", -0.7, -2.4, -0.4, 1.4, 2.4, 0.8, s < 0)
        e.box("hw_crest", -0.3, -4, -0.2, 0.6, 1.8, 0.4, s < 0)           # lynx ear tuft
        wg = body.add(Part(f"wing_{side}", (s * 5, -8.6, -7), (0, s * -0.25, 0)))
        x0 = 0 if s > 0 else -16
        wg.box("hw_feather", x0, -0.6, 0, 16, 1.2, 10)
        wg.box("hw_band", x0 + (1 if s > 0 else 0), -0.7, 5, 15, 1.4, 1.6)
        wg.box("hw_feather", x0 + (4 if s > 0 else 0), -0.4, 10, 12, 0.8, 4)
    W.tail_chain(body, "hw_fur", 1, 4, 2.6, (0, -7, 11), -0.3)
    # detail: lynx haunches and paws, eagle "trousers" and toes, neck ruff, brow, layered wings
    body_mass(body, "hw_fur", 10, 9, 22, front=False)
    for name in ("bl", "br"):
        lg = _part(root, f"leg_{name}")
        m = name[1] == "r"
        lg.box("hw_fur", -2.6, -3, -3, 5.2, 7.2, 5.6, m)                              # thigh
        lg.box("hw_fur", -1.8, 4.8, -1.2, 3.6, 1.4, 3.6, m)                           # hock
        lg.box("hw_fur", -2.0, 8.2, -2.8, 4.0, 1.8, 4.4, m)                           # paw
    for name in ("fl", "fr"):
        lg = _part(root, f"leg_{name}")
        lg.box("hw_feather", -2.1, -1, -2.1, 4.2, 4, 4.2)                             # feathered top
        for k in range(3):
            lg.box("hw_talon", -1.6 + k * 1.2, 9.2, -4.8, 0.8, 0.8, 1.6)              # talons
        lg.box("hw_talon", -0.4, 9.2, 1.0, 0.8, 0.8, 1.2)
    neck.box("hw_feather", -3.3, -3.4, -3.3, 6.6, 3.8, 6.6)                           # ruff
    head.box("hw_crest", -3.0, -4.9, -4.5, 6.0, 1.0, 2.4)                             # brow over the eyes
    head.box("hw_beak", -1.4, -3.9, -5.0, 2.8, 1.4, 1.2)                              # cere
    for side, s in (("l", 1), ("r", -1)):
        wg = _part(body, f"wing_{side}")
        wg.box("hw_feather", mx(s, 1, 13), -1.0, 0.4, 13, 0.6, 4.2)                    # coverts
        for k in range(4):                                                             # fingered primaries
            wg.box("hw_crest", mx(s, 12 + k * 1.1, 0.9), -0.5, 9.0, 0.9, 0.7, 6 + k)
    return root


def hoardmaw():
    """A small, round-bellied winged lion-dog of jade with a chest of coin scales and one curled horn.
    Form 2 bulges with what it ate; form 3 spills coins."""
    root, body = W.quad(9, 8, 12, 6, 2.6, "hm_jade", "hm_jade", "hm_jade")
    body.box("hm_coin", -3.6, -6, -6.2, 7.2, 5.4, 0.6)                    # coin-scale chest
    body.box("hm_jade", -5, -5.5, -4, 10, 5.5, 8)                         # round belly
    head = body.add(Part("head", (0, -6, -6)))
    head.box("hm_jade", -3.6, -6, -5, 7.2, 6.4, 6)
    head.box("hm_jade", -2.4, -3.2, -7.4, 4.8, 3, 2.6)
    W.eyes(head, 1.8, -4.6, -5, "hm_eye", 1.2)
    horn = head.add(Part("horn", (0, -6, -2), (-0.6, 0, 0)))
    horn.box("hm_horn", -0.8, -3.6, -0.8, 1.6, 3.6, 1.6)
    horn.box("hm_horn", -0.6, -4.6, 0.6, 1.2, 1.4, 1.8)
    jaw = head.add(Part("jaw", (0, 0, -4)))
    jaw.box("hm_jade", -2.2, 0, -3.4, 4.4, 1.2, 3.4)
    body.add(Part("mane", (0, -7.5, -4))).box("hm_coin", -4.2, -2, -1, 8.4, 2.4, 3)
    for side, s in (("l", 1), ("r", -1)):
        wg = body.add(Part(f"wing_{side}", (s * 4.4, -7.6, -1), (0, 0, s * -0.4)))
        wg.box("hm_wing", 0 if s > 0 else -6, -0.4, 0, 6, 0.8, 5)
    W.tail_chain(body, "hm_jade", 2, 2.4, 2, (0, -6, 6), 0.4)
    f2 = body.add(Part("f2_belly", (0, -2, 0)))
    f2.box("hm_jade", -5.6, -3, -4.6, 11.2, 4.6, 9.2)
    f3 = body.add(Part("f3_coins", (0, -1, -6)))
    for k in range(4):
        f3.box("hm_coin", -2 + k * 1.3, 0, -0.6 - k * 0.4, 1, 1, 0.3)
    # detail: paws with claws, brows, tusks, cheek curls, coin ridge, layered wings
    shaped_legs(root, "hm_jade", 6, 2.6, paw="hm_jade", back_thick=0.6)
    for lg in root.children:
        if lg.name.startswith("leg_"):
            for k in range(3):
                lg.box("hm_horn", -1.2 + k * 0.9, 5.2, -3.0, 0.5, 0.6, 0.7)
    head.box("hm_jade", -3.9, -6.2, -5.4, 7.8, 1.4, 2.6)                              # heavy brows
    head.box("hm_horn", -2.0, 0.0, -7.2, 0.6, 1.6, 0.6)                               # tusks
    head.box("hm_horn", 1.4, 0.0, -7.2, 0.6, 1.6, 0.6, True)
    head.box("hm_coin", -4.2, -3.6, -4.0, 0.8, 3.2, 3.2)                              # cheek curls
    head.box("hm_coin", 3.4, -3.6, -4.0, 0.8, 3.2, 3.2, True)
    head.box("eye_black", -1.4, -3.0, -7.5, 0.8, 0.6, 0.2)                            # nostrils
    head.box("eye_black", 0.6, -3.0, -7.5, 0.8, 0.6, 0.2, True)
    spine_ridge(body, "hm_coin", 8, -3, 5, 4, 1.0)
    for side, s in (("l", 1), ("r", -1)):
        wg = _part(body, f"wing_{side}")
        wg.box("hm_wing", mx(s, 0.5, 5), -0.7, 4.6, 5, 0.6, 2.4)
        wg.box("hm_coin", mx(s, 0, 2), -0.6, -0.4, 2, 1.2, 1.6)
    return root


def lumenhoof():
    """A deer-dragon of moss-jade scales on slender legs, one soft antler of white wood, whiskers, a mane that
    trails light and a tufted tail."""
    root, body = W.quad(8, 9, 18, 15, 2.2, "lh_scale", "lh_scale", "lh_hoof")
    body.box("lh_belly", -3.6, -1.2, -8, 7.2, 1.4, 16)
    neck = body.add(Part("neck", (0, -8, -8), (0.7, 0, 0)))
    neck.box("lh_scale", -2, -10, -2, 4, 11, 4.4)
    neck.box("lh_mane", -0.8, -11, 2.2, 1.6, 12, 2.4)                     # light mane
    head = neck.add(Part("head", (0, -10, 0), (-0.65, 0, 0)))
    head.box("lh_scale", -2.4, -3.4, -3.6, 4.8, 4.2, 5.6)
    head.box("lh_scale", -1.6, -2.4, -8.6, 3.2, 3, 5.2)
    W.eyes(head, 2.45, -2.4, -2.4, "lh_eye", 0.9)
    for side, s in (("l", 1), ("r", -1)):                                 # whiskers
        wh = head.add(Part(f"whisker_{side}", (s * 1.4, -1, -8), (0.3, s * 0.6, 0)))
        wh.box("lh_mane", -0.2, 0, -0.2, 0.4, 0.4, 4)
    ant = head.add(Part("antler", (0.4, -3.4, -1.4), (-0.25, 0, -0.15)))   # a single soft antler
    ant.box("lh_antler", -0.6, -6, -0.6, 1.2, 6, 1.2)
    ant.box("lh_antler", -0.4, -4.6, -2.8, 0.8, 0.8, 2.4)
    ant.box("lh_antler", -0.4, -8.2, -0.4, 0.8, 2.4, 0.8)
    ant.box("lh_antler", 0.4, -7.4, -0.3, 2.2, 0.8, 0.8)
    jaw = head.add(Part("jaw", (0, 0.6, -3.4)))
    jaw.box("lh_scale", -1.4, 0, -5, 2.8, 1, 5)
    tl = W.tail_chain(body, "lh_scale", 3, 4, 1.8, (0, -7, 9), -0.6)
    tl.box("lh_mane", -1.4, -1.4, 3, 2.8, 2.8, 3.4)                       # light tuft
    # detail: slender shaped legs with light at the fetlocks, scale ridge, chest, face
    shaped_legs(root, "lh_scale", 15, 2.2, joint="lh_scale", fetlock="lh_mane", back_thick=0.8)
    body_mass(body, "lh_scale", 8, 9, 18, belly="lh_belly")
    spine_ridge(body, "lh_antler", 9, -6, 7, 6, 0.9)
    neck.box("lh_belly", -1.6, -9.5, -2.4, 3.2, 9, 0.8)                               # throat plates
    head.box("lh_scale", -2.6, -3.7, -3.9, 5.2, 1.0, 2.4)                             # brow
    head.box("lh_scale", -2.6, -1.6, -3.4, 5.2, 2.4, 3.0)                             # cheeks
    head.box("eye_black", -1.3, -2.1, -8.7, 0.8, 0.6, 0.2)                            # nostrils
    head.box("eye_black", 0.5, -2.1, -8.7, 0.8, 0.6, 0.2, True)
    head.box("lh_mane", -0.6, -0.2, -8.2, 1.2, 2.6, 1.0)                              # chin tuft
    return root


def lorehorn():
    """A pale goat-lion with a mane, curled horns, six eyes of which only two are open, and a beard of white mist."""
    root, body = W.quad(10, 11, 18, 12, 3, "lo_fur", "lo_fur", "lo_hoof")
    body.add(Part("mane", (0, -9, -7))).box("lo_mane", -6, -4, -3, 12, 9, 7)
    neck = body.add(Part("neck", (0, -8, -9), (0.3, 0, 0)))
    neck.box("lo_mane", -3, -6, -3, 6, 7, 6)
    head = neck.add(Part("head", (0, -6, -1), (-0.3, 0, 0)))
    head.box("lo_fur", -3.2, -4.6, -5.4, 6.4, 5.6, 7)
    head.box("lo_fur", -2.2, -3, -8.2, 4.4, 3.6, 3)
    head.box("lo_eye", -2.4, -3.6, -5.5, 1.2, 0.8, 0.1)                   # the two open eyes
    head.box("lo_eye", 1.2, -3.6, -5.5, 1.2, 0.8, 0.1)
    for x, y in ((-2.6, -2.2), (1.4, -2.2), (-1.4, -4.4), (0.2, -4.4)):   # four closed ones
        head.box("lo_lid", x, y, -5.5, 1.2, 0.4, 0.1)
    head.box("lo_mist", -1.6, 0.4, -7.6, 3.2, 6, 2.4)                    # mist beard
    head.box("lo_mist", -1, 5.8, -7.2, 2, 2.6, 1.6)
    for side, s in (("l", 1), ("r", -1)):
        h1 = head.add(Part(f"horn_{side}", (s * 2.6, -4.6, -1), (-0.4, 0, s * 0.5)))
        h1.box("lo_horn", -0.9, -4, -0.9, 1.8, 4, 1.8)
        h2 = h1.add(Part(f"horn_{side}2", (0, -4, 0), (1.3, 0, 0)))
        h2.box("lo_horn", -0.8, -3.6, -0.8, 1.6, 3.6, 1.6)
        h3 = h2.add(Part(f"horn_{side}3", (0, -3.6, 0), (1.3, 0, 0)))
        h3.box("lo_horn", -0.6, -2.6, -0.6, 1.2, 2.6, 1.2)
        e = head.add(Part(f"ear_{side}", (s * 3.2, -3, -1.6), (0, 0, s * 0.9)))
        e.box("lo_fur", -0.6, -2.8, -0.4, 1.2, 2.8, 1, s < 0)
    jaw = head.add(Part("jaw", (0, 0.6, -5)))
    jaw.box("lo_fur", -1.8, 0, -3, 3.6, 1, 3)
    tl = W.tail_chain(body, "lo_fur", 2, 5, 2, (0, -9, 9), -0.5)
    tl.box("lo_mane", -1.6, -1.6, 3.4, 3.2, 3.2, 3)
    # detail: shaped legs with wool at the fetlocks, wool along the back, chest beard, face
    shaped_legs(root, "lo_fur", 12, 3, fetlock="lo_mane", paw="lo_hoof", back_thick=0.8)
    body_mass(body, "lo_fur", 10, 11, 18)
    for k in range(4):                                                                 # wool tufts on the back
        body.box("lo_mane", -3 + (k % 2) * 2, -11.8, -3 + k * 3, 4, 1.2, 2.6)
    body.box("lo_mane", -3, -7, -10.0, 6, 6, 1.6)                                      # chest beard
    head.box("lo_fur", -3.4, -4.9, -5.8, 6.8, 1.0, 2.6)                                # brow
    head.box("lo_lid", -1.0, -2.4, -8.4, 2.0, 1.2, 0.4)                                # nose
    return root


def marblewidow():
    """A serpent-tailed woman of pale veined marble, her hair a crown of slow stone snakes. A cracked porcelain
    mask hides her eyes (form 2); with it off (form 1) the gaze shows: two green-white eyes."""
    root = Part("root")
    body = root.add(Part("body", (0, 14, 0), (0.12, 0, 0)))
    body.box("mw_marble", -4.5, -14, -2.6, 9, 14, 5.2)
    body.box("mw_vein", -4.6, -9, -2.7, 9.2, 0.6, 5.4)
    body.box("mw_cloth", -5, -3, -3, 10, 4, 6)                           # a wrap where the tail starts
    body.box("mw_cloth", -2, -14.4, -2.8, 4, 6, 0.4)
    head = body.add(Part("head", (0, -14, 0)))
    head.box("mw_marble", -3, -6.4, -3, 6, 6.4, 6)
    head.box("mw_gaze", -2.2, -4, -3.1, 1.4, 0.8, 0.1)
    head.box("mw_gaze", 0.8, -4, -3.1, 1.4, 0.8, 0.1)
    for k in range(8):                                                    # stone snake hair
        a = k * 2 * math.pi / 8
        sn = head.add(Part(f"snake{k}", (math.sin(a) * 2.4, -6, math.cos(a) * 2.4), (-0.5 * math.cos(a), 0, 0.5 * math.sin(a))))
        sn.box("mw_snake", -0.6, -4, -0.6, 1.2, 4, 1.2)
        tip = sn.add(Part(f"snake{k}_h", (0, -4, 0), (0.9 * math.cos(a), 0, -0.9 * math.sin(a))))
        tip.box("mw_snake", -0.7, -2, -1.2, 1.4, 2, 2)
        tip.box("mw_gaze", -0.5, -1.8, -1.3, 0.3, 0.3, 0.1)
    mask = head.add(Part("f2_mask", (0, -3.6, -3.3)))
    mask.box("mw_mask", -3.2, -1.8, -0.4, 6.4, 3.4, 0.6)
    mask.box("mw_crack", -0.4, -1.8, -0.5, 0.5, 2.6, 0.1)
    mask.box("mw_crack", 1.2, -0.6, -0.5, 1.6, 0.4, 0.1)
    for side, s in (("l", 1), ("r", -1)):
        a = body.add(Part(f"arm_{side}", (s * 5.6, -13, 0), (-0.2, 0, s * -0.15)))
        a.box("mw_marble", -1.3, -1, -1.3, 2.6, 13, 2.6, s < 0)
        for f in range(3):                                                # long stone fingers
            a.box("mw_marble", -1.2 + f * 0.9, 12, -1, 0.6, 3.4, 0.6)
    # the serpent tail coils back along the ground
    seg, pv = body, (0, 0, 1)
    for k in range(6):
        w = 8 - k * 1.1
        t = seg.add(Part(f"tail{k + 1}", pv, ((-1.1 if k == 0 else 0.85 if k == 1 else 0.06), 0, 0)))
        t.box("mw_snake", -w / 2, -w / 2, 0, w, w * 0.9, 7)
        t.box("mw_marble", -w / 2 + 0.8, w * 0.4 - 0.2, 0.3, w - 1.6, 0.4, 6.4)
        seg, pv = t, (0, 0, 6.8)
    # detail: drapery, pauldrons, bracelets, necklace, a face, a dorsal ridge down the tail
    body.box("mw_cloth", -4.8, -12, -2.9, 9.6, 1.0, 5.8)                               # breast band
    body.box("mw_cloth", -0.9, -11, -3.0, 1.8, 9, 0.3)                                 # hanging panel
    body.box("mw_marble", -4.0, -14.6, -2.2, 8.0, 1.0, 4.4)                            # collarbones
    body.box("mw_vein", -3.2, -13.4, -2.8, 6.4, 0.6, 0.3)                              # stone necklace
    for side, s in (("l", 1), ("r", -1)):
        a = _part(body, f"arm_{side}")
        a.box("mw_marble", -1.9, -1.8, -1.9, 3.8, 3.0, 3.8, s < 0)                     # pauldrons
        a.box("mw_vein", -1.6, 8.6, -1.6, 3.2, 1.0, 3.2, s < 0)                        # bracelets
        a.box("mw_vein", -1.5, 4.6, -1.5, 3.0, 0.6, 3.0, s < 0)
    head.box("mw_marble", -0.5, -3.2, -3.5, 1.0, 1.6, 0.5)                             # nose
    head.box("mw_marble", -2.4, -0.9, -3.3, 4.8, 0.9, 0.4)                             # chin and lips
    head.box("mw_marble", -3.3, -4.2, -1.4, 0.4, 2.0, 1.6)                             # ears
    head.box("mw_marble", 2.9, -4.2, -1.4, 0.4, 2.0, 1.6, True)
    for k in range(6):                                                                 # tail ridge
        t = _part(body, "tail1")
        for _ in range(k):
            t = t.children[0]
        w = 8 - k * 1.1
        t.box("mw_vein", -0.5, -w / 2 - 0.8, 1.0, 1.0, 0.9, 4.8)
    return root


def mismane():
    """A dusk-red-maned lion with a black ram's head growing from its shoulder (gold eyes, curled horns) and a
    live serpent for a tail. The serpent tail is form 2: it is gone once cut (form 1)."""
    root, body = W.quad(12, 12, 26, 12, 4.2, "mm_fur", "mm_fur", "mm_fur")
    for name in ("fl", "fr", "bl", "br"):
        lg = root.children[[c.name for c in root.children].index(f"leg_{name}")]
        lg.box("mm_claw", -1.8, 10.6, -2.8, 3.6, 0.6, 1)
    body.add(Part("mane", (0, -10, -11))).box("mm_mane", -7.5, -5, -3, 15, 15, 8)
    neck = body.add(Part("neck", (0, -8, -13), (0.2, 0, 0)))
    neck.box("mm_mane", -4.5, -6, -4, 9, 9, 6)
    head = neck.add(Part("head", (0, -4, -3), (-0.2, 0, 0)))
    head.box("mm_fur", -4, -5, -6, 8, 7.4, 7)
    head.box("mm_fur", -2.6, -2.4, -9.4, 5.2, 4, 3.6)
    W.eyes(head, 2.2, -3.6, -6, "mm_gold", 1.0)
    jaw = head.add(Part("jaw", (0, 2, -5)))
    jaw.box("mm_fur", -2.6, 0, -4.4, 5.2, 1.8, 4.6)
    jaw.box("mm_mouth", -2.2, -0.3, -4.2, 4.4, 0.4, 4)
    for side, s in (("l", 1), ("r", -1)):
        e = head.add(Part(f"ear_{side}", (s * 3.2, -5, -2), (0, 0, s * 0.3)))
        e.box("mm_fur", -1, -2.2, -0.6, 2, 2.2, 1.2, s < 0)
    ram = body.add(Part("ram_head", (4.6, -12, -6), (-0.35, -0.3, 0.25)))
    ram.box("mm_ram", -2.2, -5, -2.2, 4.4, 6, 4.4)                        # its own short neck
    rh = ram.add(Part("ram_skull", (0, -5, 0), (0.6, 0, 0)))
    rh.box("mm_ram", -2.4, -3.6, -4.6, 4.8, 4.4, 5.6)
    rh.box("mm_ram", -1.6, -2.4, -7, 3.2, 3, 2.6)
    W.eyes(rh, 2.45, -2.8, -3.2, "mm_gold", 0.9)
    for side, s in (("l", 1), ("r", -1)):
        h1 = rh.add(Part(f"ramhorn_{side}", (s * 2.4, -3.2, -1), (0, 0, s * 1.2)))
        h1.box("mm_ramhorn", -1, -3, -1, 2, 3, 2)
        h2 = h1.add(Part(f"ramhorn_{side}2", (0, -3, 0), (1.4, 0, 0)))
        h2.box("mm_ramhorn", -0.9, -3, -0.9, 1.8, 3, 1.8)
        h3 = h2.add(Part(f"ramhorn_{side}3", (0, -3, 0), (1.4, 0, 0)))
        h3.box("mm_ramhorn", -0.7, -2.4, -0.7, 1.4, 2.4, 1.4)
    tailroot = body.add(Part("f2_tail", (0, -9, 13)))
    end = W.tail_chain(tailroot, "mm_snake", 5, 4.4, 3.2, (0, 0, 0), 0.5)
    sh = end.add(Part("snake_head", (0, 0, 4.2), (-0.9, 0, 0)))
    sh.box("mm_snake", -1.8, -1.4, 0, 3.6, 2.6, 4.4)
    sh.box("mm_gold", 1.4, -1.2, 2.6, 0.5, 0.6, 0.6)
    sh.box("mm_gold", -1.9, -1.2, 2.6, 0.5, 0.6, 0.6)
    # detail: shaped legs with paws, haunches, belly, a layered mane, brow, nose, fangs, snake ridge
    shaped_legs(root, "mm_fur", 12, 4.2, paw="mm_fur")
    body_mass(body, "mm_fur", 12, 12, 26, front=False)
    mane = _part(body, "mane")
    mane.box("mm_mane", -6.5, -6.4, -1.5, 13, 3, 7)                                    # crest of the mane
    mane.box("mm_mane", -6.0, 9.5, -2.6, 12, 4, 6)                                     # mane under the chest
    for s in (1, -1):
        mane.box("mm_mane", mx(s, 7.4, 1.4), -3, -2, 1.4, 12, 6, s < 0)                # shaggy sides
    head.box("mm_fur", -4.2, -5.4, -6.5, 8.4, 1.4, 3)                                  # heavy brow
    head.box("mm_mouth", -1.2, -2.6, -9.6, 2.4, 1.2, 0.4)                              # nose
    head.box("mm_fur", -4.3, -1.4, -5.6, 8.6, 3.0, 3.6)                                # cheek ruff
    head.box("mm_claw", -2.2, 1.6, -9.2, 0.6, 1.8, 0.6)                                # fangs
    head.box("mm_claw", 1.6, 1.6, -9.2, 0.6, 1.8, 0.6, True)
    ram.box("mm_ram", -2.6, -3, -2.6, 5.2, 3, 5.2)                                     # wool at the ram's neck
    rh.box("mm_ram", -2.6, -3.9, -4.9, 5.2, 1.0, 2.0)                                  # ram brow
    seg = tailroot
    while seg.children:
        seg = seg.children[0]
        if seg.name.startswith("tail"):
            seg.box("mm_fur", -0.4, -2.2, 0.4, 0.8, 0.8, 3.4)                          # snake ridge
    sh.box("mm_claw", -1.2, 1.0, 3.8, 0.5, 1.2, 0.5)                                   # snake fangs
    sh.box("mm_claw", 0.7, 1.0, 3.8, 0.5, 1.2, 0.5, True)
    return root


def thricemaw():
    """A lean grey-black hound with three heads on one thick neck: a cinder head drooling embers, a rime head with
    a frosted muzzle and a rot head with blight-green gums, under a mane of chain links."""
    root, body = W.quad(11, 11, 26, 13, 3.8, "tm3_hide", "tm3_hide", "tm3_hide")
    for name in ("fl", "fr", "bl", "br"):
        lg = root.children[[c.name for c in root.children].index(f"leg_{name}")]
        lg.box("tm3_tooth", -1.8, 11.6, -2.6, 3.6, 0.6, 0.8)
    body.box("tm3_hide", -5, -12.6, -13, 10, 3, 12)                       # hunched shoulders
    neck = body.add(Part("neck", (0, -9, -12), (0.35, 0, 0)))
    neck.box("tm3_hide", -5.5, -6, -5, 11, 8, 8)
    neck.add(Part("mane", (0, -5, 0))).box("tm3_chain", -6.5, -3, -4, 13, 6, 9)

    def hound_head(parent, name, x, yaw, mat, tongue_mat, gum_mat):
        h = parent.add(Part(name, (x, -5, -4), (-0.35, yaw, 0)))
        h.box("tm3_hide", -2.8, -3.6, -5, 5.6, 5, 5.6)
        h.box("tm3_hide", -1.8, -2.2, -10, 3.6, 3, 5.2)
        h.box(mat, -1.9, -3.8, -9.6, 3.8, 1.2, 4.6)                       # the element across the muzzle
        h.box(mat, -2.4, -3.4, -5.1, 1, 0.8, 0.1)                         # eyes
        h.box(mat, 1.4, -3.4, -5.1, 1, 0.8, 0.1)
        h.box("tm3_hide", -3.0, -4.0, -5.4, 6.0, 1.0, 2.4)                # brow ridge
        h.box("tm3_hide", -3.0, -1.6, -4.6, 6.0, 2.4, 3.2)                # cheeks
        h.box("eye_black", -1.0, -2.4, -10.1, 2.0, 1.0, 0.2)              # nose
        h.box("tm3_tooth", -1.6, 0.6, -9.6, 0.5, 1.2, 0.5)                # upper fangs
        h.box("tm3_tooth", 1.1, 0.6, -9.6, 0.5, 1.2, 0.5, True)
        for side, s in (("l", 1), ("r", -1)):
            e = h.add(Part(f"{name}_ear_{side}", (s * 2, -3.6, -1.5), (0.3, 0, s * 0.25)))
            e.box("tm3_hide", -0.8, -2.6, -0.5, 1.6, 2.6, 1.1, s < 0)
        j = h.add(Part("jaw" if name == "head" else f"{name}_jaw", (0, 0.8, -4.6), (0.25, 0, 0)))
        j.box("tm3_hide", -1.6, 0, -5.4, 3.2, 1.2, 5.4)
        j.box(gum_mat, -1.4, -0.3, -5.2, 2.8, 0.4, 5)
        for k in range(3):
            j.box("tm3_tooth", -1.4 + k * 1.2, -1, -5.2 + k * 0.2, 0.5, 1, 0.5)
        j.box(tongue_mat, -0.4, 1.0, -4.8, 0.8, 2.4, 0.8)                 # drool
        return h

    hound_head(neck, "head", 0, 0, "tm3_cinder", "tm3_cinder", "tm3_gum")
    hound_head(neck, "head_rime", 4.6, -0.45, "tm3_rime", "tm3_rime", "tm3_gum")
    hound_head(neck, "head_rot", -4.6, 0.45, "tm3_rot", "tm3_rot", "tm3_rot")
    W.tail_chain(body, "tm3_hide", 3, 4.4, 2.8, (0, -9, 13), -0.35)
    # detail: shaped legs with paws, a deep chest, ribs, spine spikes, studded collar
    shaped_legs(root, "tm3_hide", 13, 3.8, paw="tm3_hide")
    body_mass(body, "tm3_hide", 11, 11, 26, front=False)
    body.box("tm3_hide", -4.8, -2, -12, 9.6, 3.6, 9)                                    # deep chest
    for k in range(4):
        body.box("tm3_hide", -5.8, -8 + k * 1.6, -3 + k * 0.4, 11.6, 0.6, 1.0)          # ribs
    spine_ridge(body, "tm3_tooth", 12.6, -8, 9, 6, 1.1)
    neck.box("tm3_chain", -6.0, -1.2, -5.4, 12, 1.6, 8.8)                               # collar
    for k in range(5):
        neck.box("tm3_tooth", -5 + k * 2.4, -1.0, -5.8, 0.6, 1.2, 0.6)                  # collar studs
    return root


# id, builder, texture size, rift variant, preview scale, preview centre y
MOBS = [
    ("tarnmare", tarnmare, (128, 64), False, 8, 8),
    ("stiffwalker", lambda: stiffwalker(0), (64, 64), False, 8, 6),
    ("gravewrapped", lambda: stiffwalker(1), (64, 64), False, 8, 6),
    ("talisman_torn", lambda: stiffwalker(2), (64, 64), False, 8, 6),
    ("shrikeflock", shrikeflock, (64, 64), False, 11, 10),
    ("snatchwing", snatchwing, (64, 64), False, 9, 8),
    ("onestilt", onestilt, (64, 64), False, 7, 4),
    ("hookwing", hookwing, (128, 64), False, 7, 8),
    ("hoardmaw", hoardmaw, (64, 64), False, 11, 14),
    ("lumenhoof", lumenhoof, (64, 64), False, 8, 6),
    ("lorehorn", lorehorn, (128, 64), False, 8, 6),
    ("marblewidow", marblewidow, (128, 64), False, 7, 6),
    ("mismane", mismane, (128, 128), False, 6, 6),
    ("thricemaw", thricemaw, (128, 128), False, 6, 6),
]
