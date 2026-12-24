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
import anatomy as A
from anatomy import kid, sb, lock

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


# Full detail (owner 2026-12-24, "it shouldve been full detail for all mobs and bosses"): bent legs, faces with eyes in
# sockets, coats and feathers in layers, hands and feet with fingers and claws. The skeletons are wave.py's.
def _part(parent, name):
    for c in parent.children:
        if c.name == name:
            return c
    raise KeyError(name)


def ring(p, mat, r, n, size, y=0.0, z=0.0, axis="z", tilt=0.0, alt=None, squash=1.0):
    """n blocks set round a circle: collars, chains, coils of rope. size = (along, thick, deep)."""
    for i in range(n):
        a = i * 2 * math.pi / n
        m = alt if alt and i % 2 else mat
        if axis == "z":
            q = kid(p, (math.sin(a) * r, y - math.cos(a) * r * squash, z), (tilt, 0, a))
        else:
            q = kid(p, (math.sin(a) * r, y, z - math.cos(a) * r * squash), (0, -a, tilt))
        q.box(m, -size[0] / 2, -size[1] / 2, -size[2] / 2, size[0], size[1], size[2])


def chain(p, mat, at, rot, n, k=1.0, curl=0.0):
    """Hanging chain links, every second one turned."""
    q = kid(p, at, rot)
    for i in range(n):
        w, d = (1.5, 0.5) if i % 2 else (0.5, 1.5)
        q.box(mat, -w * k / 2, -0.2 * k, -d * k / 2, w * k, 2.0 * k, d * k)
        q = kid(q, (0, 1.5 * k, 0), (curl, 0, 0))
    return q


def tarnmare():
    """A black-green horse that looks tame in the shallows: a wet weed mane, gill slits at the throat, hooves of
    river stone, pale glassy eyes, and too many teeth. Form 2 (the lure) wears a saddle of woven reeds."""
    hide, dark, weed = "tm_hide", W.dk("tm_hide"), "tm_weed"
    root, body = W.beast(9.6, 10, 22, 12, 3.0, hide, dark, dark, "tm_stone", "solid", coat=None, thigh=1.05)
    wd = W.dk(weed)
    for s in (1, -1):                                                         # muscle, ribs, and weed caught along the flanks
        q = kid(body, (s * 4.3, -8.6, -7.0), (0.2, 0, s * -0.06))
        q.box(hide, -1.0, 0, -2.6, 2.0, 7.4, 5.2, s < 0)
        q = kid(body, (s * 4.0, -8.8, 7.0), (-0.25, 0, s * -0.05))
        q.box(hide, -1.0, 0, -3.0, 2.0, 7.6, 6.0, s < 0)
        for i in range(4):
            sb(kid(body, (s * 4.4, -7.2, -2.6 + i * 1.7), (0.18, 0, 0)), dark, s, -0.4, 0, 0, 0.6, 5.4, 0.7)
        for i in range(6):
            lock(body, weed if i % 2 else wd, (s * 4.9, -8.2 + (i * 3 % 5) * 0.8, -7.6 + i * 3.0), (0.3, 0, s * -0.12), 1.0, 5.4 + (i % 3) * 1.4, 0.5)
    for lg in root.children:                                                  # wet feathering over the hooves
        if lg.name.startswith("leg_"):
            f = lg
            while f.children and f.children[-1].children:
                f = f.children[-1]
            for i in range(4):
                a = i * math.pi / 2 + 0.78
                lock(f, weed if i % 2 else wd, (math.sin(a) * 1.0, -0.4, math.cos(a) * 1.0), (math.cos(a) * 0.4, 0, -math.sin(a) * 0.4), 1.2, 3.0, 0.5)
    neck = body.add(Part("neck", (0, -8, -9), (0.75, 0, 0)))
    neck.box(hide, -2.7, -5, -3.2, 5.4, 6.4, 6.6)
    neck.box(hide, -2.2, -10, -2.5, 4.4, 6.0, 5.2)
    neck.box(dark, -1.4, -9.4, -3.3, 2.8, 9.0, 1.2)
    for s in (1, -1):
        for i in range(4):                                                    # gills: open slits with red lips
            q = kid(neck, (s * 2.6, -7.0 + i * 1.7, -0.8), (0.35, s * 0.2, 0))
            sb(q, "socket", s, -0.5, -0.5, -1.9, 0.7, 0.8, 3.0)
            sb(q, "tm_gill", s, -0.3, -0.75, -1.9, 0.8, 0.35, 3.0)
            sb(q, "tm_gill", s, -0.3, 0.25, -1.7, 0.7, 0.3, 2.6)
    for i in range(7):                                                        # soaked mane, falling to both sides
        for s in (1, -1):
            lock(neck, weed if (i + (s > 0)) % 2 else wd, (s * 0.5, -10.4 + i * 1.6, 2.4), (0.55, 0, s * -0.55), 1.6, 5.6 + (i % 3) * 1.0, 0.7)
        lock(neck, weed, (0, -10.4 + i * 1.6, 2.2), (1.2, 0, 0.15 * (-1) ** i), 1.5, 3.4, 0.8)
    head = neck.add(Part("head", (0, -10, -1), (-0.65, 0, 0)))
    head.box(hide, -2.5, -3.4, -4, 5.0, 5.2, 6)
    head.box(hide, -2.8, -1.4, -3.6, 5.6, 3.2, 4.4)
    head.box(hide, -2.0, -3.9, -3.4, 4.0, 0.9, 4.6)
    kid(head, (0, -3.6, -3.6), (0.22, 0, 0)).box(hide, -1.5, 0, -4.2, 3.0, 2.0, 4.6)
    A.muzzle(head, W.face(hide, dark), -3.6, 6.6, 3.8, 3.4, 3.2, 3.0, -1.7, nose=0.01, tooth_n=5, fang_h=1.0, snarl=1)
    for i in range(4):                                                        # forelock over the brow
        lock(head, weed if i % 2 else wd, ((i - 1.5) * 0.7, -3.8, -2.2), (-0.62, 0, (1.5 - i) * 0.12), 1.0, 3.6 + (i % 2), 0.5)
    for side, s in (("l", 1), ("r", -1)):
        A.eye(head, s, (2.0, -2.3, -3.6), 1.5, 1.1, ("socket", "tm_eye"), yaw=0.75, tilt=0.12, brow=dark)
        sb(kid(head, (s * 1.0, -0.4, -9.9), (0, s * -0.3, s * 0.3)), "socket", s, -0.45, -0.5, -0.3, 0.9, 0.9, 0.5)
        lock(head, wd, (s * 1.6, 1.0, -6.4), (0.1, 0, s * -0.1), 0.6, 3.0, 0.3)
        e = head.add(Part(f"ear_{side}", (s * 1.8, -3, -0.5), (0.15, 0, s * 0.25)))
        A.ear(e, s, hide, "tm_gill", 1.5, 3.4, 0.8, tip=dark)
    jaw = head.add(Part("jaw", (0, 1.1, -3.4)))
    A.lower_jaw(jaw, W.face(hide, dark), 6.0, 3.2, 2.6, h=1.4, tooth_n=4, fang_h=0.8)
    A.beard(jaw, weed, (0, 1.2, -4.6), 3, 3.0, 0.7, 0.8, 0.5, 0.2)
    seg = W.fur_tail(body, weed, wd, 3, 4.5, 2.4, (0, -8, 11), (-0.9, -0.15, -0.1), n=6)
    for i in range(4):
        lock(seg, weed if i % 2 else wd, ((i - 1.5) * 0.5, 0, 3.6), (1.4, 0, 0), 0.8, 4.0, 0.5)
    f2 = body.add(Part("f2_saddle", (0, -10, -2)))
    f2.box("tm_reed", -4.6, -0.6, -4, 9.2, 1.0, 9)
    rd = W.dk("tm_reed")
    for i in range(6):                                                        # woven rows, pommel, flaps, girth, stirrup loops
        kid(f2, (0, -0.7, -3.4 + i * 1.5), (0.12 * (-1) ** i, 0, 0)).box("tm_reed" if i % 2 else rd, -4.8, -0.35, -0.7, 9.6, 0.6, 1.4)
    for z, h in ((-3.8, 2.4), (4.6, 1.8)):
        for i in range(5):
            o = i - 2
            kid(f2, (o * 1.2, -0.6, z), (0.1 if z > 0 else -0.1, 0, o * 0.14)).box(rd if i % 2 else "tm_reed", -0.6, -h + abs(o) * 0.4, -0.5, 1.2, h, 1.0)
    for s in (1, -1):
        for i in range(4):
            q = kid(f2, (s * 5.0, -0.4, -2.6 + i * 1.9), (0, 0, s * -0.05))
            sb(q, "tm_reed" if i % 2 else rd, s, 0, 0, -0.9, 0.6, 6.4 + (i % 2) * 0.8, 1.8)
        sb(f2, rd, s, 4.6, 5.6, 0, 0.9, 4.6, 1.0)
        ring(kid(f2, (s * 5.7, 8.0, 0.6), (0, math.pi / 2, 0)), rd, 1.1, 6, (1.3, 0.45, 0.6))
    f2.box(rd, -4.8, 9.6, 0, 9.6, 0.6, 1.0)
    return root


def paper(p, s, w, l, torn=False):
    """A talisman of yellow paper: border, the System's sigil in lit ink, characters below, a torn or curled foot."""
    p.box("sw_talisman", -w / 2, 0, -0.15, w, l * 0.62, 0.25)
    q = kid(p, (0, l * 0.60, 0), (-0.16, 0, 0))
    if torn:
        for i in range(3):
            q.box("sw_talisman", -w / 2 + i * w / 3, 0, -0.15, w / 3, l * (0.12 + 0.13 * ((i * 2) % 3)), 0.25)
    else:
        q.box("sw_talisman", -w / 2, 0, -0.15, w, l * 0.38, 0.25)
    ink = W.dk("sw_talisman")
    for s_ in (1, -1):
        sb(p, ink, s_, w * 0.36, l * 0.04, -0.22, w * 0.07, l * 0.55, 0.1)
    d = kid(p, (0, l * 0.2, -0.2), (0, 0, 0.78))
    d.box("sw_sigil", -w * 0.2, -w * 0.2, -0.08, w * 0.4, w * 0.4, 0.14)
    p.box("sw_sigil", -w * 0.05, l * 0.34, -0.26, w * 0.1, l * 0.26, 0.12)
    for i in range(2):
        p.box("sw_sigil", -w * 0.22, l * (0.38 + i * 0.11), -0.26, w * 0.44, l * 0.035, 0.12)


def stiffwalker(kind=0):
    """Stiff, arms-forward corpses in our own funeral wraps: grey-blue cloth bands, paper talismans marked with the
    System's sigil, ashen skin. kind 1 (Gravewrapped) is wrapped thicker and dragging grave chains; kind 2
    (Talisman-Torn) is taller, its talismans torn half off and its eyes lit. Form 2 (frozen by a Binding
    Talisman) shows a glowing seal on the forehead."""
    big = [1.0, 1.06, 1.12][kind]
    wrap, dark, skin, sdk = "sw_wrap", "sw_wrap_dark", "sw_skin", W.dk("sw_skin")
    th, tw = 12 * big, 8 * big
    root, body, head, e = W.person(12, th, tw, 4.4, 11, 3, wrap, dark, stoop=(-0.03, 0.05))
    for i in range(7):                                                        # bandages wound round the trunk, never quite level
        q = kid(body, (0, -th + 1.4 + i * th * 0.125, 0), (0.05 * (-1) ** i, 0, 0.12 * (-1) ** i + 0.03 * i))
        k = 0.96 if i > 2 else 1.03
        q.box(wrap if i % 2 else dark, -tw * k / 2 - 0.25, -0.75, -2.6, tw * k + 0.5, 1.3, 5.2)
        if i % 3 == 1:                                                        # a loose end
            lock(q, wrap, (tw * 0.4 * (-1) ** i, 0.2, 2.6), (0.3, 0, 0.1), 1.2, 4.4, 0.3)
    for s in (1, -1):                                                         # crossed robe collar and shoulder capes
        kid(body, (s * 1.5, -th + 0.2, -2.5), (0.05, 0, s * 0.42)).box(dark, -0.8, -0.6, -0.4, 1.6, 6.4, 0.8, s < 0)
        kid(body, (s * 1.7, -th - 0.2, 0), (0, 0, s * 0.22)).box(wrap, -2.0, -0.7, -2.3, 4.0, 1.3, 4.6, s < 0)
    A.skirt(body, dark, tw * 0.94, 4.4, -1.4, 7.2, 4, rag=0.35, lean=-0.07, alt=wrap)
    A.drape(body, wrap, 3.0, 8.4, 2, at=(0, -1.4, -2.6), rx=-0.06, alt=dark, rag=0.4, hem=None)
    body.box(dark, -tw / 2 - 0.4, -2.4, -2.7, tw + 0.8, 1.5, 5.4)               # sash and knot
    kid(body, (tw * 0.28, -1.6, -2.9), (0, 0, 0.5)).box(wrap, -0.9, -0.9, -0.5, 1.8, 1.8, 1.0)
    lock(body, wrap, (tw * 0.28, -1.2, -3.0), (-0.05, 0, -0.1), 1.0, 5.6, 0.4)
    head.box(skin, -1.4, -0.9, -1.3, 2.8, 1.6, 2.8)
    head.box(skin, -3.0, -7.0, -3.0, 6.0, 5.4, 6.0)
    head.box(skin, -2.3, -1.8, -2.9, 4.6, 1.6, 4.6)
    A.human_face(head, {"skin": skin, "dark": sdk, "socket": "socket", "eye": "sw_eye" if kind == 2 else "glint", "lip": "sw_wrap_dark", "tooth": "tooth"},
                 6.0, 7.0, 6.0, gaunt=True, eye_w=1.4, eye_h=0.85, tilt=0.18, nose=0.8, ears=1.0)
    head.box("socket", -1.4, -1.25, -3.25, 2.8, 0.75, 0.4)                       # mouth fallen open, long teeth
    for i in range(4):
        head.box("tooth", -1.2 + i * 0.65, -1.35, -3.4, 0.4, 0.8 if i in (0, 3) else 0.45, 0.3)
    for i in range(3):                                                        # wraps round crown and jaw
        q = kid(head, (0, -6.9 + i * 0.75, 0), (0.05 * i - 0.05, 0, 0.09 * (-1) ** i))
        q.box(dark if i % 2 else wrap, -3.3 + i * 0.05, -0.6, -3.3, 6.6 - i * 0.1, 0.95, 6.6)
    kid(head, (0, -7.5, 0.2)).box(dark, -2.6, -0.5, -2.6, 5.2, 0.8, 5.2)
    kid(head, (0, -0.5, 0.2), (0.1, 0, -0.04)).box(wrap, -2.7, -0.35, -2.9, 5.4, 0.9, 5.2)
    for s in (1, -1):
        lock(head, "sn_hair", (s * 2.9, -5.4, 0.2), (0.05, 0, s * -0.08), 0.8, 6.4, 1.8)
    for i in range(4):
        lock(head, "sn_hair", ((i - 1.5) * 1.4, -5.8, 3.0), (0.12, 0, (1.5 - i) * 0.06), 1.5, 8.6 - (i % 2) * 1.6, 0.6)
    tal = head.add(Part("talisman", (0, -6.6, -3.5), (0.12 if kind < 2 else 0.6, 0, 0)))
    paper(tal, 1, 2.6, 6.4 if kind < 2 else 4.4, kind == 2)
    for side, s in (("l", 1), ("r", -1)):
        arm = _part(body, f"arm_{side}")
        arm.rot = (-1.45, 0, 0)                                               # arms straight out in front
        fore = e[f"fore_{side}"]
        fore.rot = (-0.06, 0, 0)
        for i in range(3):
            kid(arm, (0, 0.2 + i * 1.6, 0), (0.1 * (-1) ** i, 0, 0.16 * (-1) ** i)).box(dark if i % 2 else wrap, -1.75, -0.7, -1.8, 3.5, 1.2, 3.6)
            kid(fore, (0, 0.6 + i * 1.4, 0), (0.1 * (-1) ** i, 0, -0.14 * (-1) ** i)).box(wrap if i % 2 else dark, -1.45, -0.6, -1.5, 2.9, 1.0, 3.0)
        A.drape(fore, dark, 2.8, 3.8, 2, at=(0, 2.4, 1.2), rx=1.2, alt=wrap, rag=0.5)     # torn sleeve hanging under the arm
        w = e[f"arm_{side}"]
        w.rot = (0.12, 0, 0)
        A.hand(w, s, 2.4, skin, "sn_talon", fingers=4, fl=2.6, curl=0.3, palm=1.6, claw=1.6, y=-0.4)
        shin = e[f"shin_{side}"]
        for i in range(3):
            kid(shin, (0, 1.0 + i * 1.5, 0), (0.08 * (-1) ** i, 0, 0.14 * (-1) ** i)).box(wrap if i % 2 else dark, -1.5, -0.6, -1.55, 3.0, 1.0, 3.1)
        f = e[f"leg_{side}"]
        A.boot(f, s, 2.8, 4.4, dark, wrap, h=1.8)
    if kind == 0:
        paper(kid(body, (0, -th + 3.0, -3.1), (0.0, 0, 0.04)), 1, 2.4, 5.6)
    if kind == 1:                                                             # grave plates, more wraps, chains that drag
        for i in range(4):
            q = kid(body, (0, -th + 1.0 + i * 2.6, -0.2), (0.03, 0, 0.16 * (-1) ** i))
            q.box(wrap, -tw / 2 - 0.7, -0.9, -3.0, tw + 1.4, 1.7, 5.9)
        ring(kid(body, (0, -th * 0.62, -0.1), (0, 0, 0.3)), "sw_chain", 4.9, 16, (1.7, 0.9, 0.7), axis="y", squash=0.75, alt=W.dk("sw_chain"))
        for k in range(3):
            ch = body.add(Part(f"chain{k}", (-3 + k * 3, -4, -2.9), (-0.05, 0, 0)))
            chain(ch, "sw_chain", (0, 0, -0.3), (0, 0, (k - 1) * 0.06), 6, 0.95)
        for s in (1, -1):                                                     # an iron cuff on each wrist
            f = e["fore_l" if s > 0 else "fore_r"]
            ring(f, "sw_chain", 1.7, 8, (1.4, 0.8, 1.0), y=4.2, axis="y")
            chain(f, "sw_chain", (0, 4.6, 1.8), (1.4, 0, 0), 3, 0.8)
        paper(kid(body, (1.6, -th + 2.0, -3.5), (0, 0, 0.12)), 1, 2.2, 4.8)
    if kind == 2:
        for k in range(4):                                                    # torn talismans fluttering
            t = body.add(Part(f"scrap{k}", (-3 + k * 2, -11 * big + k, -2.9), (-0.25, 0, 0.3 - k * 0.2)))
            paper(t, 1, 2.0, 4.6, True)
        A.straps(body, "sw_talisman", "sw_sigil", tw + 0.4, 5.4, -th + 0.4, -2.0)
        for s in (1, -1):
            paper(kid(e["fore_l" if s > 0 else "fore_r"], (0, 0.8, -1.7), (0.1, 0, s * 0.2)), 1, 1.6, 3.4, True)
    f2 = head.add(Part("f2_seal", (0, -5, -3.95)))                             # the seal: a ring, a diamond, four rays
    ring(f2, "sw_sigil", 1.7, 8, (1.4, 0.4, 0.25))
    kid(f2, (0, 0, 0), (0, 0, 0.78)).box("sw_sigil", -0.7, -0.7, -0.15, 1.4, 1.4, 0.3)
    for i in range(4):
        kid(f2, (0, 0, 0), (0, 0, i * math.pi / 2)).box("sw_sigil", -0.18, -2.7, -0.12, 0.36, 0.9, 0.24)
    return root


def shrikeflock():
    """A heron-sized bird of ash-teal plumage whose flight feathers end in bronze points (they shoot them),
    a spoon-shaped dark beak and a short crest."""
    fe, dark, br = "sf_feather", W.dk("sf_feather"), "sf_bronze"
    root, body = W.fowl(6, 7, 11, 10, fe, dark, fe, "sf_leg", "sf_beak", flight=dark, tips=br, lw=1.0)
    for side, s in (("l", 1), ("r", -1)):                                       # bronze darts along the folded wing
        wg = _part(body, f"wing_{side}")
        for k in range(6):
            q = kid(wg, (s * 0.75, 3.4 + (k % 2) * 0.5, 0.6 + k * 1.35), (0.35, 0, s * -0.1))
            sb(q, dark, s, -0.2, -1.4, -0.45, 0.35, 2.4, 0.9)
            sb(q, br, s, -0.15, 0.8, -0.35, 0.35, 1.3, 0.7)
            sb(q, br, s, -0.1, 2.0, -0.18, 0.25, 0.8, 0.36)
    neck = body.add(Part("neck", (0, -6, -4.5), (0.4, 0, 0)))
    neck.box(fe, -1.5, -2.6, -1.5, 3.0, 3.8, 3.2)
    neck.box(fe, -1.1, -7, -1.1, 2.2, 5.0, 2.2)
    for i in range(4):
        for o in (-0.7, 0.7):
            lock(neck, fe if i % 2 else dark, (o, -6.0 + i * 1.7, -1.0 - i * 0.12), (-0.35, 0, -o * 0.15), 1.2, 2.6, 0.5)
            lock(neck, dark if i % 2 else fe, (o, -6.2 + i * 1.7, 0.9), (0.4, 0, -o * 0.1), 1.2, 2.6, 0.5)
    head = neck.add(Part("head", (0, -7, 0), (-0.4, 0, 0)))
    head.box(fe, -1.6, -2.9, -2.0, 3.2, 3.0, 3.6)
    head.box(fe, -1.2, -3.4, -1.6, 2.4, 0.8, 2.8)
    bk, bd = "sf_beak", W.dk("sf_beak")
    head.box(bk, -0.9, -1.9, -3.8, 1.8, 1.0, 2.2)
    head.box(bk, -0.6, -1.7, -7.4, 1.2, 0.7, 4.0)
    head.box(bd, -0.25, -1.95, -7.6, 0.5, 0.4, 4.4)
    for i, (w, z) in enumerate(((1.8, -8.2), (2.6, -9.2), (2.2, -10.1))):         # the spoon, broad and rounded
        head.box(bk, -w / 2, -1.7 + i * 0.05, z, w, 0.6, 1.05)
    head.box(br, -0.4, -1.8, -10.3, 0.8, 0.5, 0.6)
    jaw = head.add(Part("jaw", (0, -0.95, -1.8)))
    jaw.box(bk, -0.7, 0, -5.6, 1.4, 0.5, 5.8)
    for w, z in ((1.6, -6.4), (2.2, -7.4), (1.7, -8.1)):
        jaw.box(bk, -w / 2, 0.02, z, w, 0.45, 1.0)
    jaw.box("tongue_pink", -0.3, -0.1, -5.0, 0.6, 0.15, 4.4)
    for s in (1, -1):
        A.eye(head, s, (0.95, -2.1, -2.0), 0.95, 0.75, ("socket", "sn_eye"), yaw=0.75, tilt=0.25, brow=dark)
        sb(head, "socket", s, 0.55, -1.75, -3.6, 0.45, 0.35, 0.7)
        for i in range(2):
            lock(head, dark if i else fe, (s * 1.4, -2.2 + i, 0.2), (0.9, 0, s * -0.3), 1.0, 2.2, 0.5)
    for i in range(6):                                                        # crest: bronze-tipped quills
        q = kid(head, ((i % 3 - 1) * 0.55, -3.1, -0.9 + (i // 3) * 1.2), (-0.75 - (i // 3) * 0.4, 0, (i % 3 - 1) * 0.2))
        q.box(dark, -0.3, -2.4, -0.18, 0.6, 2.6, 0.36)
        q.box(br, -0.22, -3.3, -0.14, 0.44, 1.0, 0.28)
    W.feather_tail(body, (0, -4.6, 4.8), (0.2, 0, 0), (dark, br), 6, 5.4, 1.5, 0.13)
    return root


def snatchwing():
    """A gaunt bird-woman with ragged slate wings, hooked talons and long black hair hanging over her face
    (only the eyes show through). Form 2 carries a stolen bundle in her talons."""
    fe, dark, skin, hair = "sn_wing", W.dk("sn_wing"), "sn_skin", "sn_hair"
    sdk = W.dk(skin)
    root = Part("root")
    body = root.add(Part("body", (0, 12, 0), (0.25, 0, 0)))
    body.box(skin, -2.0, -4.4, -1.3, 4.0, 4.6, 2.8)
    body.box(skin, -2.8, -9, -1.7, 5.6, 4.9, 3.4)
    for i in range(4):                                                        # ribs under the skin
        for s in (1, -1):
            sb(kid(body, (0, -6.0 + i * 0.8, -1.6), (0, s * -0.12, s * 0.24)), sdk, s, 0.4, -0.2, -0.3, 2.2 - i * 0.2, 0.4, 0.5)
    for i in range(5):                                                        # mantle of feathers and a feathered hip
        o = i - 2
        for r in range(2):
            lock(body, fe if (i + r) % 2 else dark, (o * 1.3, -9.3 + r * 1.2, -1.8 + abs(o) * 0.15), (-0.2 + r * 0.1, 0, -o * 0.14), 1.6, 2.6, 0.5)
            lock(body, dark if (i + r) % 2 else fe, (o * 1.3, -9.3 + r * 2.2, 1.7), (0.24, 0, -o * 0.1), 1.6, 3.8, 0.5)
    A.skirt(body, fe, 4.8, 3.2, -1.6, 4.4, 4, rag=0.5, lean=-0.18, alt=dark)
    body.box(skin, -0.9, -10.2, -0.9, 1.8, 1.6, 1.8)
    head = body.add(Part("head", (0, -9, 0)))
    head.box(skin, -2.2, -5.2, -2.3, 4.4, 4.0, 4.4)
    head.box(skin, -1.7, -1.5, -2.2, 3.4, 1.3, 3.2)
    A.human_face(head, {"skin": skin, "dark": sdk, "socket": "socket", "eye": "sn_eye", "lip": sdk, "tooth": "tooth"}, 4.4, 5.2, 4.4, gaunt=True,
                 eye_w=1.2, eye_h=0.75, tilt=0.28, nose=0.7, slit="socket", mouth=False)
    head.box("socket", -1.0, -1.35, -2.45, 2.0, 0.6, 0.4)
    for i in range(4):
        head.box("tooth", -0.9 + i * 0.5, -1.4, -2.55, 0.28, 0.5, 0.25)
    head.box(hair, -2.4, -5.9, -2.4, 4.8, 1.0, 5.0)
    for i in range(6):                                                        # strands over the face: the eyes look out between them
        x = (-2.1, -1.35, -0.2, 0.25, 1.5, 2.1)[i]
        lock(head, hair, (x, -5.6, -2.7), (-0.05 - 0.03 * (i % 2), 0, -x * 0.02), 0.55 if i in (1, 4) else 0.7, 7.6 + (i * 5 % 3), 0.4)
    for s in (1, -1):
        for i in range(3):
            lock(head, hair, (s * 2.3, -5.4, -1.6 + i * 1.5), (0.02, 0, s * -0.12), 0.7, 8.6 + (i % 2) * 1.4, 1.5)
    for i in range(5):
        o = i - 2
        lock(head, hair, (o * 1.0, -5.5, 2.3), (0.2, 0, -o * 0.05), 1.2, 10.4 - abs(o) * 0.8, 0.7)
        lock(head, hair, (o * 0.9, -4.8, 2.8), (0.32, 0, -o * 0.09), 1.0, 8.6 - (i % 2) * 2, 0.5)
    for side, s in (("l", 1), ("r", -1)):
        w = body.add(Part(f"wing_{side}", (s * 3, -8.5, 0), (0, 0, s * -0.3)))
        sb(w, skin, s, -0.6, -0.6, -0.8, 5.2, 1.3, 1.5)
        sb(w, skin, s, 4.4, -0.5, -0.6, 5.4, 1.0, 1.2)
        for i in range(9):                                                    # ragged secondaries and primaries, trailing back and down
            f = kid(w, (s * (0.4 + i * 1.18), 0, 0.3), (-0.22, s * (0.05 + i * 0.075), 0))
            l = 5.6 + (i * 7 % 4) * 0.9 + (i > 5) * 1.6
            f.box(fe if i % 2 else dark, -0.75, -0.18, 0, 1.5, 0.36, l * 0.7)
            f.box(dark, -0.45, -0.15, l * 0.68, 0.9, 0.3, l * 0.32)
            if i % 3 != 1:
                f.box(dark, -0.7, -0.12, l * 0.7, 0.35, 0.24, l * 0.18)
        for i in range(5):
            f = kid(w, (s * (0.2 + i * 1.9), -0.5, 0), (-0.12, 0, 0))
            f.box(fe if i % 2 else dark, -1.0, -0.2, -0.4, 2.0, 0.4, 3.2)
        t = kid(w, (s * 9.7, 0, 0))
        for i in range(5):
            f = kid(t, (0, -0.05 * i, 0), (-0.18, s * (1.35 - i * 0.18), 0))
            f.box(fe if i % 2 else dark, -0.6, -0.15, 0, 1.2, 0.3, 4.8 - i * 0.2)
            f.box(dark, -0.35, -0.12, 4.6 - i * 0.2, 0.7, 0.24, 2.0)
        for i in range(3):                                                    # hooked fingers at the wrist
            f = kid(t, (s * (i * 0.5 - 0.6), -0.1, -0.5), (1.1 + i * 0.12, s * (0.2 - i * 0.25), 0))
            f.box(skin, -0.22, -1.7, -0.22, 0.44, 1.8, 0.44)
            kid(f, (0, -1.6, 0), (0.7, 0, 0)).box("sn_talon", -0.18, -1.3, -0.18, 0.36, 1.4, 0.36)
        p = A.named_leg(root, (f"leg_{side}",), (s * 1.6, 11.4, 0.5), s, 12.6, [(-0.5, 0.38, 2.6, 1.7, 3.0, 1.9, fe), (0.75, 0.30, 1.2, 0.9, 1.3, 1.0, "sn_talon"), (-0.30, 0.32, 0.9, 0.9, 1.0, 0.9, "sn_talon")])
        for i in range(4):
            lock(p[0], dark if i % 2 else fe, (s * (i - 1.5) * 0.7, 0.6 + (i % 2), 1.0), (0.5, 0, 0), 1.1, 3.8, 0.5)
        A.bird_foot(p[-1], s, 3.0, "sn_talon", "tooth", w=1.0)
    f2 = root.add(Part("f2_loot", (0, 19, -1)))                                # a stolen bundle: tied sack, a cup and a loaf sticking out
    ld = W.dk("sn_loot")
    f2.box("sn_loot", -2.2, 0.4, -2.0, 4.4, 3.4, 4.0)
    f2.box("sn_loot", -1.8, 0.0, -2.4, 3.6, 3.8, 4.8)
    f2.box("sn_loot", -2.5, 1.0, -1.6, 5.0, 2.4, 3.2)
    for i in range(6):
        a = i * math.pi / 3
        kid(f2, (0, 0.1, 0), (math.cos(a) * 0.5, 0, math.sin(a) * 0.5)).box("sn_loot" if i % 2 else ld, -0.6, -1.8, -0.35, 1.2, 1.9, 0.7)
    ring(f2, ld, 1.0, 6, (1.2, 0.6, 0.5), y=-0.4, axis="y")
    kid(f2, (0.8, -0.6, 0.6), (0.3, 0, 0.5)).box("sf_bronze", -0.7, -1.6, -0.7, 1.4, 1.6, 1.4)
    kid(f2, (-0.9, 0.4, -0.5), (0.2, 0, -0.6)).box("tm_reed", -0.5, -2.2, -0.5, 1.0, 2.4, 1.0)
    return root


def onestilt():
    """A tall crane on one jointed red leg, blue-black feathers spotted red, a white bone beak; embers flicker in
    its throat. Hops."""
    fe, dark, red, bone = "os_feather", W.dk("os_feather"), "os_red", "os_bone"
    root, body = W.fowl(7, 7, 13, 22, fe, dark, fe, "os_leg", "os_bone", flight=dark, tips=red)
    root.children[:] = [c for c in root.children if not c.name.startswith("leg_")]
    for i in range(7):                                                        # plumes of red and black over the rump
        o = i - 3
        q = kid(body, (o * 0.8, -5.4 + abs(o) * 0.3, 4.6), (0.05 - (i % 2) * 0.3, o * 0.14, 0))
        q.box(red if i % 2 else fe, -0.8, -0.2, 0, 1.6, 0.4, 4.6)
        q = kid(q, (0, 0, 4.4), (-0.5, 0, 0))
        q.box(red if i % 2 else dark, -0.55, -0.16, 0, 1.1, 0.32, 3.4 - abs(o) * 0.3)
    neck = body.add(Part("neck", (0, -6, -5), (0.2, 0, 0)))
    neck.box(fe, -1.7, -3.4, -1.7, 3.4, 4.4, 3.6)
    neck.box(fe, -1.25, -8.4, -1.25, 2.5, 5.4, 2.5)
    neck.box(fe, -1.05, -13, -1.05, 2.1, 5.0, 2.1)
    for i in range(6):                                                        # feathers down the neck, longer at the base
        for o in (-0.65, 0.65):
            lock(neck, dark if (i + (o > 0)) % 2 else fe, (o, -12.2 + i * 2.0, 0.8 + i * 0.12), (0.35, 0, -o * 0.1), 1.2, 2.8 + i * 0.2, 0.4)
            if i != 3:
                lock(neck, fe if i % 2 else dark, (o, -11.6 + i * 2.0, -1.0 - i * 0.12), (-0.3, 0, -o * 0.1), 1.2, 2.6 + i * 0.2, 0.4)
    neck.box("os_flame", -0.8, -6.6, -1.55, 1.6, 2.6, 0.6)                      # embers behind a split in the throat
    for s in (1, -1):
        kid(neck, (s * 0.85, -6.8, -1.5), (0, 0, s * 0.12)).box(dark, -0.3, 0, -0.3, 0.6, 3.0, 0.6, s < 0)
    for i in range(3):
        kid(neck, (0.4 * (i - 1), -7.0 - i * 1.0, -1.4), (0, 0, 0.7)).box("os_flame", -0.22, -0.22, -0.2, 0.44, 0.44, 0.4)
    head = neck.add(Part("head", (0, -13, 0), (-0.2, 0, 0)))
    W.bird_head(head, fe, fe, bone, 3.8, 7.6, "os_flame", bw=1.5, bh=1.5, scowl=True)
    for s in (1, -1):
        kid(head, (s * 1.5, -1.6, -1.4), (0, s * 0.3, 0)).box(red, -0.6, -0.8, -0.9, 1.2, 1.4, 1.6, s < 0)     # red cheeks
    for i in range(7):                                                        # flame-shaped red crown
        o = i % 3 - 1
        lock(head, red, (o * 0.7, -3.7, -1.4 + (i // 3) * 1.1), (-0.35 - (i // 3) * 0.4, 0, o * 0.2), 0.9, 2.6 + (i // 3) * 0.9 - abs(o) * 0.4, 0.6, up=True)
    lg = root.add(Part("leg_l", (0, 2, 0.5)))
    lg.box(fe, -1.9, -1.6, -1.9, 3.8, 3.8, 4.0)
    for i in range(8):
        a = i * math.pi / 4
        lock(lg, dark if i % 2 else fe, (math.sin(a) * 1.4, 0.8, math.cos(a) * 1.5), (math.cos(a) * 0.12, 0, -math.sin(a) * 0.12), 1.3, 3.8 + (i % 3) * 0.6, 0.5)
    lg.box("os_leg", -0.75, 0, -0.75, 1.5, 11, 1.5)
    ld = W.dk("os_leg")
    for i in range(4):                                                        # scutes down the shank, a knobbed knee
        lg.box(ld, -0.85, 5.0 + i * 1.4, -0.95, 1.7, 0.9, 0.7)
    knee = lg.add(Part("shin", (0, 11, 0), (0.25, 0, 0)))
    knee.box("os_leg", -1.0, -1.0, -1.0, 2.0, 2.0, 2.0)
    knee.box(ld, -0.7, -0.7, -1.25, 1.4, 1.4, 0.6)
    knee.box("os_leg", -0.6, 0, -0.6, 1.2, 10.8, 1.2)
    for i in range(5):
        knee.box(ld, -0.7, 1.6 + i * 1.7, -0.8, 1.4, 1.0, 0.6)
    ft = kid(knee, (0, 10.6, 0), (-0.25, 0, 0))
    A.bird_foot(ft, 1, 3.6, "os_leg", bone, w=1.0, y=0.9)
    return root


def hookwing():
    """Front half an eagle (hooked, crested beak, golden talons), back half a lynx (tufted ears, short tail);
    grey-brown with storm-blue bands across the wings."""
    fe, dark, fur, crest = "hw_feather", W.dk("hw_feather"), "hw_fur", "hw_crest"
    fdk = W.dk(fur)
    root, body = W.beast(9.4, 9, 22, 10, 2.9, fur, fdk, fur, fur, "paw", coat=(3, 6, 3.4), claw=crest, thigh=1.1)
    root.children[:] = [c for c in root.children if c.name not in ("leg_fl", "leg_fr")]
    for r in range(4):                                                        # the eagle half: rows of feathers over chest and shoulders
        for s in (1, -1):
            for i in range(4):
                lock(body, fe if (i + r) % 2 else dark, (s * (4.6 + 0.12 * r), -8.8 + r * 2.1, -10.0 + i * 2.7), (0.5, 0, s * -0.16), 2.4, 3.8, 0.8)
        for i in range(4):
            o = i - 1.5
            lock(body, dark if (i + r) % 2 else fe, (o * 2.1, -8.8 + r * 2.0, -11.2 + r * 0.1), (-0.22 + r * 0.06, 0, -o * 0.06), 2.3, 3.4, 0.9)
    for name, s in (("fl", 1), ("fr", -1)):                                     # eagle forelegs with talons
        p = A.named_leg(root, (f"leg_{name}",), (s * 3.1, 11.4, -8.6), s, 12.6, [(0.30, 0.44, 3.8, 2.4, 4.4, 2.6, fe), (-0.34, 0.36, 1.9, 1.5, 2.0, 1.6, "hw_talon"), (0.06, 0.20, 1.5, 1.6, 1.6, 1.7, "hw_talon")])
        for i in range(5):
            a = i * 2 * math.pi / 5
            lock(p[0], dark if i % 2 else fe, (math.sin(a) * 1.3, 2.6, math.cos(a) * 1.4), (math.cos(a) * 0.15, 0, -math.sin(a) * 0.15), 1.7, 3.8, 0.6)
        for i in range(3):
            p[1].box(W.dk("hw_talon"), -0.8, 0.6 + i * 1.2, -1.15, 1.6, 0.8, 0.6)
        A.bird_foot(p[-1], s, 3.4, "hw_talon", crest, w=1.3)
    neck = body.add(Part("neck", (0, -7, -10), (0.5, 0, 0)))
    neck.box(fe, -2.8, -3.6, -2.9, 5.6, 5.0, 5.8)
    neck.box(fe, -2.3, -7, -2.3, 4.6, 4.0, 4.6)
    for r in range(3):
        for i in range(8):
            a = i * math.pi / 4 + r * 0.4
            lock(neck, dark if (i + r) % 2 else fe, (math.sin(a) * (2.0 + r * 0.35), -6.6 + r * 2.0, math.cos(a) * (2.0 + r * 0.35)), (math.cos(a) * 0.3, 0, -math.sin(a) * 0.3), 1.9, 3.2 + r * 0.3, 0.6)
    head = neck.add(Part("head", (0, -7, 0), (-0.5, 0, 0)))
    head.box(fe, -2.6, -4.6, -3.0, 5.2, 4.8, 5.2)
    head.box(fe, -2.0, -5.2, -2.4, 4.0, 1.0, 4.2)
    head.box(fe, -1.9, -3.6, -4.0, 3.8, 3.2, 1.6)
    bk, bd = "hw_beak", W.dk("hw_beak")
    head.box(bd, -1.35, -3.7, -4.9, 2.7, 2.2, 1.4)                              # cere, then the hook in four steps
    head.box(bk, -1.15, -3.6, -6.6, 2.3, 2.1, 2.2)
    head.box(bk, -0.95, -3.3, -7.7, 1.9, 2.1, 1.4)
    head.box(bk, -0.7, -2.7, -8.4, 1.4, 2.2, 1.0)
    head.box(bk, -0.45, -1.2, -8.6, 0.9, 1.4, 0.8)
    jaw = head.add(Part("jaw", (0, -1.4, -3.6)))
    jaw.box(bk, -1.05, 0, -2.4, 2.1, 0.9, 2.8)
    jaw.box(bk, -0.75, 0.05, -3.8, 1.5, 0.7, 1.6)
    jaw.box("tongue_pink", -0.45, -0.12, -3.0, 0.9, 0.2, 2.8)
    for side, s in (("l", 1), ("r", -1)):
        sb(head, "socket", s, 0.7, -3.3, -5.0, 0.7, 0.6, 0.6)
        A.eye(head, s, (1.6, -3.0, -3.5), 1.5, 1.05, ("socket", "sn_eye"), yaw=0.55, tilt=0.35, brow=crest)
        for i in range(3):
            lock(head, dark if i % 2 else fe, (s * 2.3, -3.4 + i * 1.2, -0.8), (0.9, 0, s * -0.35), 1.4, 3.0, 0.6)
        e = head.add(Part(f"ear_{side}", (s * 2.1, -4.6, 1), (-0.2, 0, s * 0.25)))
        A.ear(e, s, fur, "kit_white", 1.9, 3.0, 0.8, tip=crest)
        for i in range(2):
            lock(e, crest, (0, -2.6, 0), (-0.1 - i * 0.2, 0, s * 0.05), 0.5, 2.4, 0.3, up=True)
    for k in range(3):                                                        # swept crest
        c = head.add(Part(f"crest{k}", (-1 + k, -4.6, -1 + k * 1.2), (-0.9, 0, 0)))
        lock(c, crest, (0, 0.3, 0), (0, 0, (k - 1) * 0.12), 1.2, 4.6 + k, 0.6, up=True)
        lock(c, dark, (0.3 * (-1) ** k, 0.3, 0.7), (-0.3, 0, (k - 1) * 0.25), 1.0, 3.8 + k, 0.5, up=True)
    for side, s in (("l", 1), ("r", -1)):
        wg = body.add(Part(f"wing_{side}", (s * 4.6, -8.6, -7), (0, s * -0.25, 0)))
        sb(wg, fe, s, -0.6, -1.0, -0.6, 7.4, 1.9, 2.2)
        sb(wg, fe, s, 6.4, -0.8, -0.4, 6.8, 1.5, 1.8)
        for r, (z, l, y) in enumerate(((0.6, 3.4, -0.9), (2.8, 3.6, -0.5))):       # coverts in two rows
            for i in range(7):
                f = kid(wg, (s * (0.6 + i * 1.9), y, z), (-0.10, s * i * 0.03, 0))
                f.box((fe if i % 2 else dark), -1.05, -0.25, 0, 2.1, 0.5, l)
        for i in range(8):                                                    # secondaries, each with the storm-blue band
            f = kid(wg, (s * (0.7 + i * 1.55), 0, 4.4), (-0.03, s * i * 0.045, 0))
            l = 7.4 + (i % 2) * 0.6
            f.box(fe if i % 2 else dark, -0.85, -0.2, 0, 1.7, 0.4, l)
            f.box("hw_band", -0.87, -0.26, 1.8, 1.74, 0.5, 1.5)
            f.box(crest, -0.6, -0.18, l - 0.2, 1.2, 0.34, 1.4)
        for i in range(6):                                                    # fingered primaries
            f = kid(wg, (s * (12.6 + i * 0.12), -0.1 - i * 0.05, 0.8 + (5 - i) * 0.35), (-0.03, s * (0.25 + i * 0.22), 0))
            l = 11.0 - abs(i - 2.5) * 0.7
            f.box(crest if i % 2 else dark, -0.75, -0.18, 0, 1.5, 0.36, l * 0.6)
            f.box("hw_band", -0.77, -0.23, l * 0.30, 1.54, 0.46, 1.3)
            f.box(crest, -0.45, -0.14, l * 0.58, 0.9, 0.28, l * 0.42)
        t = kid(wg, (s * 13.0, -0.2, -0.2), (0, s * 0.5, 0))
        for i in range(2):
            t.box(crest, -0.4 + i * 0.5, -0.3, -1.2, 0.4, 0.5, 1.6)
    W.fur_tail(body, fur, fdk, 1, 4.4, 3.0, (0, -7, 10.6), (0.5,), tip=crest, n=6)
    for s in (1, -1):
        for i in range(3):
            lock(body, fdk, (s * 2.6, -8.8, 1 + i * 3.0), (0.9, 0, s * -0.3), 1.6, 3.2, 0.7)
    return root


def curl(p, s, mat, at, rot, k=1.0, n=4, w=1.0, turn=-0.95):
    """A spiral curl of stone hair: each block turned further round than the one before."""
    q = kid(p, at, rot)
    for i in range(n):
        l = (1.5 - i * 0.22) * k
        ww = (w - i * 0.1) * k
        q.box(mat, -ww / 2, -l, -ww * 0.55, ww, l + 0.25, ww * 1.1)
        q = kid(q, (0, -l + 0.1, 0), (0, 0, s * turn))
    return q


def hoardmaw():
    """A small, round-bellied winged lion-dog of jade with a chest of coin scales and one curled horn.
    Form 2 bulges with what it ate; form 3 spills coins."""
    jade, dark, coin = "hm_jade", W.dk("hm_jade"), "hm_coin"
    root, body = W.beast(8.6, 8, 12, 6, 2.5, jade, dark, coin, jade, "paw", coat=None, claw="hm_horn", deep=1.4, thigh=1.1, rump=1.0)
    body.box(jade, -4.8, -6.6, -4, 9.6, 6.4, 8)
    A.scale_side(body, dark, 4.75, (-6.0, -4.4, -2.8, -1.2), (-3.4, 4.4, 5), 1.7, 0.4, 0.2)
    A.scutes(body, dark, -8.0, (-3.0, 5.4, 6), 2.0, 0.8, spike=1.4, tipmat=coin)
    for r in range(4):                                                        # coin-scale chest: overlapping discs
        for i in range(4 - r % 2):
            q = kid(body, ((i - (3 - r % 2) / 2) * 1.75, -6.2 + r * 1.5, -6.2 - (0.5 if r in (1, 2) else 0.1)), (-0.2 + r * 0.12, 0, 0))
            q.box(coin, -0.85, -0.6, -0.3, 1.7, 1.2, 0.6)
            q.box(coin, -0.55, -0.9, -0.3, 1.1, 1.8, 0.6)
            q.box(W.dk(coin), -0.25, -0.25, -0.4, 0.5, 0.5, 0.2)
    for lg in root.children:
        if lg.name.startswith("leg_"):
            s = 1 if lg.name.endswith("l") else -1
            curl(lg, s, coin, (s * 1.5, 2.6, 0.4), (-0.2, 0, s * 0.5), 0.8, 4, 1.0)
    head = body.add(Part("head", (0, -6, -6)))
    head.box(jade, -3.4, -5.6, -4.4, 6.8, 5.4, 5.6)
    head.box(jade, -2.8, -6.2, -3.6, 5.6, 0.9, 4.4)
    head.box(jade, -3.8, -3.2, -3.8, 7.6, 2.6, 3.6)
    A.muzzle(head, W.face(jade, dark, tooth="hm_horn"), -4.0, 3.2, 5.2, 4.8, 2.8, 2.6, -2.7, nose=0.01, steps=2, tooth_n=3, fang_h=1.8, snarl=2)
    for s in (1, -1):                                                         # broad lion nose, brow curls, cheek curls, whisker curls
        kid(head, (s * 0.75, -2.9, -7.4), (0, s * 0.2, 0)).box(jade, -0.85, -0.6, -0.5, 1.7, 1.4, 1.2, s < 0)
        kid(head, (s * 0.8, -2.5, -7.95), (0, 0, 0)).box("socket", -0.4, -0.1, -0.15, 0.8, 0.5, 0.3, s < 0)
        A.eye(head, s, (1.7, -3.9, -4.5), 1.7, 1.35, ("socket", "hm_eye"), yaw=0.28, tilt=0.18, brow=dark, slit="socket")
        curl(head, s, coin, (s * 1.3, -4.9, -4.8), (0.1, 0, s * 0.9), 0.7, 4, 1.0)
        for i in range(3):
            curl(head, s, coin if i % 2 else dark, (s * 3.6, -4.6 + i * 1.7, -2.6 + i * 0.2), (-0.1, s * -0.4, s * 0.9), 0.95, 4, 1.2)
        curl(head, s, coin, (s * 2.2, -0.8, -6.2), (0.2, 0, s * 1.6), 0.6, 4, 0.7)
        e = kid(head, (s * 3.0, -5.6, -0.6), (-0.3, s * -0.3, s * 0.7))
        A.ear(e, s, jade, coin, 1.8, 2.4, 0.8)
    horn = head.add(Part("horn", (0, -6, -2), (-0.6, 0, 0)))
    q = horn
    hd = W.dk("hm_horn")
    for i in range(5):
        w = 1.9 - i * 0.3
        q.box("hm_horn", -w / 2, -1.5, -w / 2, w, 1.9, w)
        q.box(hd, -w / 2 - 0.1, -0.3, -w / 2 - 0.1, w + 0.2, 0.35, w + 0.2)
        q = kid(q, (0, -1.4, 0), (-0.42, 0, 0))
    jaw = head.add(Part("jaw", (0, -0.5, -3.4)))
    A.lower_jaw(jaw, W.face(jade, dark, tooth="hm_horn"), 3.6, 4.8, 4.0, h=1.4, tooth_n=2, fang_h=1.6)
    for i in range(3):
        curl(jaw, (-1) ** i, coin, ((i - 1) * 1.3, 1.4, -2.6), (0, 0, math.pi), 0.7, 3, 0.9)
    mane = body.add(Part("mane", (0, -7.5, -4)))
    for i in range(9):                                                        # mane of stone curls round the neck
        a = -2.0 + i * 0.5
        s = 1 if a >= 0 else -1
        for r in range(2):
            curl(mane, s, coin if (i + r) % 2 else dark, (math.sin(a) * 4.0, 2.8 - math.cos(a) * 3.8, -1.0 + r * 1.6), (-0.3, 0, a), 1.1 - r * 0.1, 4, 1.4)
    for side, s in (("l", 1), ("r", -1)):
        wg = body.add(Part(f"wing_{side}", (s * 4.4, -7.6, -1), (0, 0, s * -0.4)))
        sb(wg, jade, s, -0.6, -0.6, -0.5, 4.4, 1.2, 1.3)
        curl(wg, s, coin, (s * 3.8, -0.2, 0), (0, 0, s * 0.9), 0.7, 4, 0.9)
        for i in range(5):
            f = kid(wg, (s * (0.4 + i * 0.95), 0, 0.4), (-0.05, s * (0.1 + i * 0.2), 0))
            f.box("hm_wing" if i % 2 else W.dk("hm_wing"), -0.65, -0.2, 0, 1.3, 0.4, 4.6 - abs(i - 2) * 0.3)
            f.box(coin, -0.4, -0.16, 4.4 - abs(i - 2) * 0.3, 0.8, 0.32, 1.0)
            f.box("hm_wing", -0.75, -0.42, 0, 1.5, 0.4, 2.0)
    t = W.fur_tail(body, jade, dark, 2, 2.4, 1.8, (0, -6, 6), (0.7, 0.4), n=4)
    for i in range(5):
        a = i * 2 * math.pi / 5
        curl(t, (-1) ** i, coin if i % 2 else dark, (math.sin(a) * 0.6, math.cos(a) * 0.6, 2.0), (-1.2 + math.cos(a) * 0.5, 0, math.sin(a) * 0.8), 1.0, 4, 1.2)
    f2 = body.add(Part("f2_belly", (0, -2, 0)))
    f2.box(jade, -5.5, -3.4, -4.2, 11.0, 5.0, 8.4)
    f2.box(coin, -4.6, 1.0, -3.6, 9.2, 1.2, 7.2)
    A.scale_side(f2, dark, 5.45, (-2.8, -1.2, 0.4), (-3.4, 3.6, 5), 1.7, 0.4, 0.2)
    for s in (1, -1):                                                         # a coin and a cup pressing through the skin
        kid(f2, (s * 5.4, -0.6, -1.4), (0, 0, s * 0.1)).box(coin, -0.4, -1.1, -1.1, 0.9, 2.2, 2.2, s < 0)
    f3 = body.add(Part("f3_coins", (0, -1, -6)))
    for k in range(9):
        q = kid(f3, (-2.6 + (k * 5 % 7) * 0.85, (k * 3 % 5) * 1.1, -0.8 - (k % 3) * 0.7), (0.5 * (k % 3), 0.4 * k, 0.6 * (k % 4)))
        q.box(coin, -0.7, -0.5, -0.12, 1.4, 1.0, 0.24)
        q.box(coin, -0.5, -0.7, -0.12, 1.0, 1.4, 0.24)
    return root


def lumenhoof():
    """A deer-dragon of moss-jade scales on slender legs, one soft antler of white wood, whiskers, a mane that
    trails light and a tufted tail."""
    sc, dark, light, wood, belly = "lh_scale", W.dk("lh_scale"), "lh_mane", "lh_antler", "lh_belly"
    root, body = W.beast(7.4, 8.6, 18, 15, 2.1, sc, dark, belly, "lh_hoof", "hoof", coat=None, thigh=1.1, deep=1.0)
    A.scale_side(body, dark, 3.65, (-7.4, -5.9, -4.4, -2.9, -1.4), (-7.4, 7.4, 9), 1.8, 0.4, 0.2)
    A.scutes(body, wood, -8.6, (-6.4, 7.6, 9), 1.3, 0.6, spike=1.3, tipmat=wood)
    for i in range(5):
        body.box(belly, -2.5, 0.2, -7.6 + i * 2.6, 5.0, 0.9, 2.2)
    for lg in root.children:                                                  # fetlocks and elbows that trail light
        if lg.name.startswith("leg_"):
            s = 1 if lg.name.endswith("l") else -1
            for i in range(3):
                lock(lg, light, (s * 0.8, 1.6 + i * 0.9, 1.4), (1.0, 0, s * -0.2), 0.8, 3.6 - i * 0.5, 0.4)
            f = lg
            while f.children and f.children[-1].children:
                f = f.children[-1]
            for i in range(4):
                a = (i - 1.5) * 0.6
                lock(f, light, (math.sin(a) * 0.7, -0.6, math.cos(a) * 0.7), (0.7, a, 0), 0.7, 2.8, 0.4)
    neck = body.add(Part("neck", (0, -7.6, -7.6), (0.7, 0, 0)))
    neck.box(sc, -2.2, -4.4, -2.4, 4.4, 5.8, 5.0)
    neck.box(sc, -1.7, -10, -1.7, 3.4, 6.0, 3.7)
    for i in range(6):
        w = 2.4 + i * 0.22
        kid(neck, (0, -9.4 + i * 1.6, -1.6 - i * 0.12), (-0.12, 0, 0)).box(belly, -w / 2, 0, -0.5, w, 1.5, 0.8)
    A.scale_side(neck, dark, 1.65, (-8.8, -7.2, -5.6), (-1.0, 1.4, 2), 1.4, 0.4, 0.2)
    A.scale_side(neck, dark, 2.15, (-3.6, -1.8), (-1.4, 1.8, 2), 1.7, 0.4, 0.2)
    for i in range(8):                                                        # the mane of light, streaming back
        for o in (-0.5, 0.5):
            lock(neck, light, (o, -10.4 + i * 1.45, 1.6), (0.95 + 0.15 * (i % 2), 0, -o * (0.4 + 0.2 * (i % 3))), 0.9, 4.6 + (i % 3) * 1.2, 0.5)
    head = neck.add(Part("head", (0, -10, 0), (-0.65, 0, 0)))
    head.box(sc, -2.2, -3.4, -3.2, 4.4, 3.8, 5.0)
    head.box(sc, -1.7, -3.9, -2.4, 3.4, 0.8, 3.6)
    head.box(sc, -2.4, -1.7, -2.8, 4.8, 2.0, 3.0)
    kid(head, (0, -3.4, -2.8), (0.24, 0, 0)).box(dark, -1.1, 0, -3.4, 2.2, 1.4, 3.8)
    A.muzzle(head, W.face(sc, dark), -3.0, 5.6, 3.2, 2.4, 2.6, 2.1, -2.0, nose=0.6, tooth_n=2, fang_h=0.9, snarl=0)
    for side, s in (("l", 1), ("r", -1)):
        W.soft_eye(head, s, (1.8, -2.0, -3.0), 1.5, 1.2, "lh_eye", dark, yaw=0.7)
        kid(head, (s * 1.7, -3.1, -3.2), (0.1, s * 0.6, s * -0.12)).box(dark, -1.0, -0.4, -0.5, 2.0, 0.7, 1.2, s < 0)
        e = kid(head, (s * 2.0, -2.8, 0.4), (-0.5, s * -0.3, s * 0.95))
        A.ear(e, s, sc, belly, 1.6, 3.2, 0.7, tuft=light)
        wh = head.add(Part(f"whisker_{side}", (s * 1.2, -1.2, -7.8), (0.3, s * 0.6, 0)))
        q = wh
        for i in range(4):
            q.box(light, -0.2 + i * 0.03, -0.2, -0.1, 0.4 - i * 0.06, 0.4 - i * 0.06, 2.0)
            q = kid(q, (0, 0.05, 1.85), (-0.3 if i < 2 else 0.35, s * 0.18, 0))
        for i in range(3):
            lock(head, light, (s * 2.1, -1.8 + i * 0.9, -0.6), (1.1, 0, s * -0.4), 0.7, 2.6, 0.4)
    ant = head.add(Part("antler", (0.4, -3.4, -1.4), (-0.25, 0, -0.15)))        # a single soft antler, branching
    q = ant
    for i, (l, rx, rz) in enumerate(((2.8, -0.12, 0.25), (2.8, -0.2, 0.2), (2.6, 0.2, -0.3), (2.2, 0.25, -0.35), (1.8, 0.2, -0.3))):
        w = 1.4 - i * 0.2
        q.box(wood, -w / 2, -l, -w / 2, w, l + 0.3, w)
        if i < 4:
            t = kid(q, (0, -l * 0.7, 0), (0.75 if i % 2 == 0 else -0.6, 0, 0.35 * (-1) ** i))
            t.box(wood, -0.35, -2.6 + i * 0.3, -0.35, 0.7, 2.8 - i * 0.3, 0.7)
            t = kid(t, (0, -2.4 + i * 0.3, 0), (-0.5, 0, 0))
            t.box(wood, -0.25, -1.6, -0.25, 0.5, 1.8, 0.5)
            t.box(light, -0.3, -2.0, -0.3, 0.6, 0.6, 0.6)
        q = kid(q, (0, -l + 0.1, 0), (rx, 0, rz))
    q.box(light, -0.35, -0.8, -0.35, 0.7, 0.8, 0.7)
    jaw = head.add(Part("jaw", (0, 0.1, -2.6)))
    A.lower_jaw(jaw, W.face(sc, dark), 4.8, 2.4, 1.8, h=1.0, tooth_n=2, fang_h=0.6)
    A.beard(jaw, light, (0, 0.8, -3.6), 4, 3.0, 0.8, 0.7, 0.4, 0.3)
    seg = W.scale_tail(body, sc, dark, belly, 3, 4, 2.0, (0, -7, 8.6), (-0.6, 0.1, 0.25), spike=0.3)
    for i in range(9):                                                        # tuft of light
        a = i * 2 * math.pi / 9
        k = kid(seg, (0, 0, 2.8), (math.cos(a) * 0.4, math.sin(a) * 0.4, 0))
        k.box(light, -0.5, -0.5, 0, 1.0, 1.0, 2.8)
        k.box(light, -0.3, -0.3, 2.6, 0.6, 0.6, 1.8 + (i % 3) * 0.6)
    return root


def lorehorn():
    """A pale goat-lion with a mane, curled horns, six eyes of which only two are open, and a beard of white mist."""
    fur, dark, mn, mist, hn = "lo_fur", W.dk("lo_fur"), "lo_mane", "lo_mist", "lo_horn"
    root, body = W.beast(9.6, 11, 18, 12, 2.9, fur, dark, fur, "lo_hoof", "hoof", coat=(4, 6, 4.0), thigh=1.1)
    for lg in root.children:
        if lg.name.startswith("leg_"):
            f = lg
            while f.children and f.children[-1].children:
                f = f.children[-1]
            for i in range(5):
                a = i * 2 * math.pi / 5
                lock(f, mn, (math.sin(a) * 0.9, -0.8, math.cos(a) * 0.9), (math.cos(a) * 0.3, 0, -math.sin(a) * 0.3), 1.4, 3.0, 0.6)
    A.ridge(body, mn, -11.0, (-2.0, 8.0, 6), 3.0, 1.8, 1.1, lean=-1.05, fan=0.4, cols=3)
    mdk = W.dk(mn)
    mane = body.add(Part("mane", (0, -9, -7)))
    mane.box(mn, -4.6, -3.0, -2.4, 9.2, 8.6, 5.4)
    for r in range(3):                                                        # three wreaths of locks, the lower ones longer
        for i in range(12):
            a = i * 2 * math.pi / 12 + r * 0.25
            c, sn_ = math.cos(a), math.sin(a)
            lock(mane, mn if (i + r) % 2 else mdk, (sn_ * 4.2, 1.2 - c * 3.6, -2.8 + r * 2.2), (0.8 if c > 0.3 else 0.35, 0, -a * 0.35 if c < 0.3 and abs(a - math.pi) > 0.1 else (0.6 if sn_ < 0 else -0.6)) if c <= 0.3 else (0.95, 0, -sn_ * 0.9), 2.2, 4.4 + (c < 0) * 1.6, 1.1)
    neck = body.add(Part("neck", (0, -8, -9), (0.3, 0, 0)))
    neck.box(mn, -2.8, -6, -2.8, 5.6, 7.2, 5.8)
    for r in range(3):
        for i in range(7):
            a = -2.4 + i * 0.8
            lock(neck, mdk if (i + r) % 2 else mn, (math.sin(a) * 2.6, -5.4 + r * 1.9, math.cos(a) * 2.6), (math.cos(a) * 0.35, 0, -math.sin(a) * 0.35), 1.9, 4.0, 0.9)
    head = neck.add(Part("head", (0, -6, -1), (-0.3, 0, 0)))
    head.box(fur, -3.0, -4.6, -4.8, 6.0, 5.2, 6.0)
    head.box(fur, -2.4, -5.2, -4.0, 4.8, 0.9, 4.8)
    head.box(fur, -3.3, -2.2, -4.2, 6.6, 2.6, 4.0)
    kid(head, (0, -4.6, -4.6), (0.42, 0, 0)).box(fur, -1.4, 0, -2.8, 2.8, 1.8, 3.4)
    A.muzzle(head, W.face(fur, dark, nose="lo_lid"), -4.6, 4.0, 4.2, 3.2, 3.0, 2.6, -2.3, nose=1.0, steps=3, tooth_n=2, fang_h=0.8, snarl=0)
    for side, s in (("l", 1), ("r", -1)):
        A.eye(head, s, (1.75, -2.9, -4.9), 1.6, 1.1, ("socket", "lo_eye"), yaw=0.35, tilt=0.12, brow=dark)     # the two open eyes
        for x, y, z, yaw in ((1.1, -4.5, -5.0, 0.2), (2.9, -3.9, -4.4, 0.7)):      # and four closed ones, each with a lid and lashes
            q = kid(head, (s * x, y, z), (0, s * -yaw, s * -0.15))
            q.box("lo_lid", -0.75, -0.4, -0.25, 1.5, 0.9, 0.6, s < 0)
            q.box(W.dk("lo_lid"), -0.8, 0.2, -0.35, 1.6, 0.25, 0.5, s < 0)
            for i in range(3):
                kid(q, (s * (i - 1) * 0.5, 0.35, -0.3), (-0.4, 0, 0)).box("lo_horn", -0.08, 0, -0.08, 0.16, 0.5, 0.16)
        for i in range(3):
            lock(head, mn, (s * 3.0, -2.6 + i * 1.2, -1.6), (0.9, 0, s * -0.4), 1.5, 3.4, 0.8)
        h1 = head.add(Part(f"horn_{side}", (s * 2.2, -4.6, -1), (-0.4, 0, s * 0.5)))    # ram's horns curling round the ears
        rb = W.dk(hn)

        def seg(p, w0, w1, l):
            p.box(hn, -w0 / 2, -l, -w0 / 2, w0, l + 0.4, w0)
            for i in range(max(2, int(l / 1.3))):
                w = w0 + 0.25
                p.box(rb, -w / 2, -l + 0.4 + i * 1.3, -w / 2, w, 0.5, w)
        seg(h1, 2.1, 2.0, 4.0)
        h2 = h1.add(Part(f"horn_{side}2", (0, -4, 0), (-1.0, 0, 0)))
        seg(h2, 1.9, 1.7, 3.6)
        h3 = h2.add(Part(f"horn_{side}3", (0, -3.6, 0), (-1.1, 0, 0)))
        seg(h3, 1.6, 1.3, 3.2)
        q = kid(h3, (0, -3.0, 0), (-1.0, 0, s * 0.2))
        q.box(hn, -0.6, -2.2, -0.6, 1.2, 2.4, 1.2)
        q = kid(q, (0, -2.0, 0), (-0.8, 0, s * 0.25))
        q.box(hn, -0.35, -1.7, -0.35, 0.7, 1.9, 0.7)
        e = head.add(Part(f"ear_{side}", (s * 3.0, -3, -1.6), (0, 0, s * 1.25)))
        A.ear(e, s, fur, "pink", 1.7, 3.6, 0.8, tip=dark)
    for r in range(2):                                                        # the beard is mist: long glowing wisps
        for i in range(5):
            o = i - 2
            lock(head, mist, (o * 0.75, 0.2, -7.2 + r * 1.8 + abs(o) * 0.4), (-0.08 + r * 0.14, 0, -o * 0.06), 1.0, 8.4 - abs(o) * 1.2 - r * 1.6, 0.8)
    for s in (1, -1):
        lock(head, mist, (s * 1.8, -0.9, -7.6), (0.2, 0, s * -0.5), 0.6, 4.4, 0.4)
    jaw = head.add(Part("jaw", (0, 0.2, -4.4)))
    A.lower_jaw(jaw, W.face(fur, dark), 3.4, 3.2, 2.4, h=1.1, tooth_n=2, fang_h=0.5)
    seg_ = W.fur_tail(body, fur, dark, 2, 5, 1.9, (0, -9, 9), (-0.5, 0.2), n=4)
    for i in range(8):
        a = i * math.pi / 4
        k = kid(seg_, (0, 0, 3.6), (math.cos(a) * 0.42, math.sin(a) * 0.42, 0))
        k.box(mn if i % 2 else mdk, -0.7, -0.7, 0, 1.4, 1.4, 2.8)
        k.box(mn, -0.4, -0.4, 2.6, 0.8, 0.8, 1.6)
    return root


def marblewidow():
    """A serpent-tailed woman of pale veined marble, her hair a crown of slow stone snakes. A cracked porcelain
    mask hides her eyes (form 2); with it off (form 1) the gaze shows: two green-white eyes."""
    st, vein, sn, cl = "mw_marble", "mw_vein", "mw_snake", "mw_cloth"
    sdk, ndk = W.dk(st), W.dk(sn)
    root = Part("root")
    body = root.add(Part("body", (0, 14, 0), (0.12, 0, 0)))
    body.box(st, -3.0, -8.0, -1.9, 6.0, 6.0, 4.0)
    body.box(st, -4.1, -14, -2.3, 8.2, 6.4, 4.6)
    body.box(st, -4.4, -2.8, -2.6, 8.8, 4.0, 5.4)
    for i in range(6):                                                        # veins running through the stone
        kid(body, ((i * 7 % 5 - 2) * 1.2, -12.6 + i * 1.9, -2.1 + (i > 2) * 0.15), (0, 0, 0.7 * (-1) ** i)).box(vein, -0.12, -1.3, -0.35, 0.24, 2.6, 0.5)
        kid(body, ((i * 3 % 5 - 2) * 1.3, -12.6 + i * 1.9, 2.1), (0, 0, -0.6 * (-1) ** i)).box(vein, -0.12, -1.3, -0.15, 0.24, 2.6, 0.5)
    for s in (1, -1):                                                         # a carved torso and a draped bodice
        kid(body, (s * 1.9, -11.2, -2.3), (0.16, s * -0.2, 0)).box(cl, -1.8, -1.6, -1.0, 3.6, 3.0, 1.6, s < 0)
        kid(body, (s * 1.6, -13.6, -2.4), (0.06, 0, s * 0.45)).box(cl, -0.9, -0.8, -0.35, 1.8, 3.6, 0.7, s < 0)
        kid(body, (s * 1.5, -14.1, -2.0), (0, 0, s * 0.18)).box(st, -1.5, -0.3, -0.5, 3.0, 0.6, 0.8, s < 0)
        kid(body, (s * 2.2, -14.0, 0), (0, 0, s * 0.3)).box(st, -1.9, -0.7, -1.7, 3.8, 1.3, 3.4, s < 0)
    for i in range(4):
        kid(body, (0, -9.4 + i * 0.9, 0), (0, 0, 0.10 * (-1) ** i)).box(cl if i % 2 else W.dk(cl), -3.6 + i * 0.12, -0.45, -2.5, 7.2 - i * 0.24, 0.9, 5.0)
    A.belt(body, vein, "mw_gaze", 9.2, 5.8, -2.6, 1.0)
    A.skirt(body, cl, 8.6, 5.2, -2.0, 8.0, 5, rag=0.25, lean=-0.1, alt=W.dk(cl), flare=0.06)
    ring(body, vein, 3.0, 12, (1.4, 0.6, 0.6), y=-13.5, axis="y", squash=0.85, alt="mw_mask")
    kid(body, (0, -12.6, -2.9), (0, 0, 0.78)).box("mw_gaze", -0.5, -0.5, -0.3, 1.0, 1.0, 0.6)
    head = body.add(Part("head", (0, -14, 0)))
    head.box(st, -1.2, -1.2, -1.2, 2.4, 2.0, 2.4)
    head.box(st, -2.7, -6.4, -2.7, 5.4, 4.8, 5.4)
    head.box(st, -2.1, -1.9, -2.6, 4.2, 1.5, 4.0)
    A.human_face(head, {"skin": st, "dark": sdk, "socket": "socket", "eye": "mw_gaze", "lip": cl, "tooth": "tooth"}, 5.4, 6.4, 5.4,
                 eye_w=1.4, eye_h=0.85, tilt=0.22, nose=0.7, ears=0.8, slit="socket")
    kid(head, (0.9, -3.0, -2.95), (0, 0, 0.3)).box("mw_crack", -0.08, 0, -0.1, 0.16, 2.0, 0.25)
    for k in range(8):                                                        # stone snake hair: two joints, a head with jaw, tongue and eyes
        a = k * 2 * math.pi / 8
        snk = head.add(Part(f"snake{k}", (math.sin(a) * 2.2, -6, math.cos(a) * 2.2), (-0.5 * math.cos(a), 0, 0.5 * math.sin(a))))
        snk.box(sn, -0.65, -2.2, -0.65, 1.3, 2.8, 1.3)
        m = kid(snk, (0, -2.0, 0), (0.35 * math.cos(a), 0.3, -0.35 * math.sin(a)))
        m.box(sn, -0.55, -2.2, -0.55, 1.1, 2.4, 1.1)
        for i in range(2):
            m.box(ndk, -0.62, -1.8 + i * 1.0, -0.62, 1.24, 0.4, 1.24)
        tip = snk.add(Part(f"snake{k}_h", (0, -4, 0), (0.9 * math.cos(a), 0, -0.9 * math.sin(a))))
        h = kid(tip, (0, 0, 0), (0, a + math.pi, 0))
        h.box(sn, -0.6, -1.3, -0.7, 1.2, 1.5, 1.3)
        h.box(sn, -0.85, -1.5, -1.6, 1.7, 0.9, 1.5)
        h.box(sn, -0.6, -1.35, -2.5, 1.2, 0.6, 1.1)
        kid(h, (0, -0.55, -0.6), (0.3, 0, 0)).box(ndk, -0.55, -0.1, -1.7, 1.1, 0.35, 1.8)
        for s in (1, -1):
            sb(h, "mw_gaze", s, 0.6, -1.4, -1.6, 0.35, 0.35, 0.45)
            sb(h, "tooth", s, 0.25, -0.75, -2.4, 0.2, 0.6, 0.2)
        h.box("tm_gill", -0.1, -0.65, -3.2, 0.2, 0.12, 1.2)
    for i in range(10):                                                       # smaller coils between them
        a = i * 2 * math.pi / 10 + 0.3
        q = kid(head, (math.sin(a) * 2.5, -5.6, math.cos(a) * 2.5), (-1.5 * math.cos(a), 0, 1.5 * math.sin(a)))
        if math.cos(a) < -0.6:
            continue
        q.box(ndk if i % 2 else sn, -0.5, -1.8, -0.5, 1.0, 2.0, 1.0)
        q = kid(q, (0, -1.6, 0), (-0.9 * math.cos(a), 0, 0.9 * math.sin(a)))
        q.box(sn, -0.42, -2.6, -0.42, 0.84, 2.8, 0.84)
        q = kid(q, (0, -2.5, 0), (0.7 * math.cos(a), 0, -0.7 * math.sin(a)))
        q.box(sn, -0.55, -1.5, -0.6, 1.1, 1.6, 1.2)
    head.box(ndk, -2.4, -6.8, -2.4, 4.8, 0.8, 4.8)
    mask = head.add(Part("f2_mask", (0, -3.6, -3.3)))                          # porcelain: brow, cheeks, nose, blind lids, cracks, a lost corner
    m = "mw_mask"
    mask.box(m, -2.9, -2.0, -0.9, 5.8, 1.4, 0.8)
    mask.box(m, -2.9, -0.7, -0.8, 5.8, 1.6, 0.7)
    mask.box(m, -2.4, 0.8, -0.8, 4.2, 1.2, 0.7)
    mask.box(m, -1.6, 1.8, -0.75, 2.6, 0.9, 0.7)
    mask.box(m, -0.45, -0.8, -1.4, 0.9, 1.6, 0.8)
    for s in (1, -1):
        kid(mask, (s * 1.4, -0.6, -0.9), (0, 0, s * -0.12)).box("mw_crack", -0.9, 0, -0.12, 1.8, 0.25, 0.25, s < 0)
        kid(mask, (s * 1.4, -1.2, -1.0), (0.2, 0, s * -0.18)).box(m, -1.1, -0.3, -0.25, 2.2, 0.6, 0.5, s < 0)
        kid(mask, (s * 2.7, -0.6, -0.4), (0, s * -0.7, 0)).box(m, -0.4, -1.3, -0.3, 1.2, 2.8, 0.6, s < 0)
    mask.box(cl, -0.7, 1.45, -0.95, 1.4, 0.35, 0.3)
    for x, y, rz, l in ((0.5, -2.0, -0.35, 1.6), (0.95, -0.7, 0.5, 1.5), (0.5, 0.6, -0.5, 1.4), (1.4, 0.3, -1.2, 1.2), (-1.8, -1.9, 0.4, 1.3)):
        kid(mask, (x, y, -0.95), (0, 0, rz)).box("mw_crack", -0.1, 0, -0.1, 0.2, l, 0.3)
    for side, s in (("l", 1), ("r", -1)):
        p = A.named_leg(body, (f"arm_{side}",), (s * 5.1, -12.9, 0), s, 11.6, [(-0.30, 0.48, 2.7, 1.9, 2.8, 2.0, st), (-0.45, 0.52, 2.0, 1.4, 2.1, 1.5, st)], base=0.12)
        arm = p[0]
        arm.box(st, -1.5, -1.3, -1.6, 3.0, 2.2, 3.2, s < 0)
        A.shard(arm, st, (s * 1.0, -0.6, 0), (0, 0, s * 0.7), 1.2, 2.4)
        A.skirt(arm, cl, 3.0, 3.0, 0.2, 3.0, 2, lean=-0.16, alt=W.dk(cl), rag=0.2)
        for y in (1.0, 3.6):
            ring(p[1], vein, 1.15, 8, (0.95, 0.6, 0.5), y=y, axis="y")
        kid(p[1], (0, 1.4, -1.0), (0, 0, 0.6)).box(vein, -0.1, 0, -0.1, 0.2, 2.6, 0.3)
        A.hand(p[2], s, 2.1, st, sdk, fingers=4, fl=2.8, palm=1.6, curl=0.22, claw=1.5, splay=0.12)
    seg, pv = body, (0, 0, 1)                                                  # the serpent tail coils back along the ground
    for k in range(6):
        w = 8 - k * 1.1
        t = seg.add(Part(f"tail{k + 1}", pv, ((-1.1 if k == 0 else 0.85 if k == 1 else 0.06), 0, 0)))
        t.box(sn, -w * 0.42, -w / 2, -0.4, w * 0.84, w * 0.9, 7.4)
        t.box(sn, -w / 2, -w * 0.36, 0, w, w * 0.6, 7)
        for i in range(3):                                                    # belly plates and rows of scales
            t.box(st, -w * 0.36, w * 0.36, 0.2 + i * 2.3, w * 0.72, w * 0.08 + 0.2, 1.9)
        A.scale_side(t, ndk, w * 0.5, (-w * 0.30, -w * 0.08, w * 0.12), (0.8, 6.2, 4), max(1.0, w * 0.26), 0.4, 0.15)
        A.scutes(t, vein, -w * 0.5, (0.8, 6.2, 3), w * 0.3, 0.8, spike=w * 0.14, tipmat=vein)
        kid(t, (0, -w * 0.46, 3.0), (0, 0.6 * (-1) ** k, 0)).box(st, -w * 0.3, -0.12, -0.3, w * 0.6, 0.3, 0.6)
        seg, pv = t, (0, 0, 6.8)
    seg.box(vein, -0.8, -0.8, 6.8, 1.6, 1.6, 1.6)
    seg.box(vein, -0.5, -0.5, 8.2, 1.0, 1.0, 1.8)
    return root


def mismane():
    """A dusk-red-maned lion with a black ram's head growing from its shoulder (gold eyes, curled horns) and a
    live serpent for a tail. The serpent tail is form 2: it is gone once cut (form 1)."""
    fur, dark, mn, mdk = "mm_fur", W.dk("mm_fur"), "mm_mane", W.dk("mm_mane")
    root, body = W.beast(11.4, 12, 26, 12, 4.0, fur, dark, fur, fur, "paw", coat=None, claw="mm_claw", thigh=1.1, deep=1.3)
    for s in (1, -1):                                                         # muscle, ribs, belly fringe
        q = kid(body, (s * 5.0, -10.4, -8.0), (0.25, 0, s * -0.08))
        q.box(fur, -1.4, 0, -3.2, 2.8, 9.4, 6.4, s < 0)
        q = kid(body, (s * 4.9, -10.6, 8.4), (-0.3, 0, s * -0.06))
        q.box(fur, -1.4, 0, -3.6, 2.8, 9.4, 7.2, s < 0)
        for i in range(4):
            sb(kid(body, (s * 5.1, -8.6, -2.6 + i * 1.9), (0.2, 0, 0)), dark, s, -0.4, 0, 0, 0.6, 6.0, 0.8)
        for i in range(7):
            lock(body, mdk if i % 2 else mn, (s * 3.2, -0.6, -8 + i * 2.6), (0.35, 0, s * -0.06), 1.6, 3.0 + (i % 3), 0.8)
        for i in range(3):
            lock(body, dark, (s * 5.2, -5.0 + i * 1.6, 10.4), (0.8, 0, s * -0.1), 1.6, 3.4, 0.6)
    A.ridge(body, mn, -12, (-4, 9, 7), 3.6, 1.9, 1.2, lean=-1.0, fan=0.35, cols=2, grow=lambda f: 1.2 - 0.6 * f)
    mane = body.add(Part("mane", (0, -10, -11)))
    mane.box(mn, -5.6, -3.4, -1.6, 11.2, 12.0, 6.6)
    for r in range(4):                                                        # rings of long locks, front to back
        n = 13
        for i in range(n):
            a = i * 2 * math.pi / n + (r % 2) * 0.24
            c, sn_ = math.cos(a), math.sin(a)
            up = c > 0.25
            lock(mane, mn if (i + r) % 2 else mdk, (sn_ * 5.6, 2.4 - c * 5.8, -2.4 + r * 2.3), (1.0 if up else 0.4, 0, -sn_ * (0.9 if up else 0.3)), 2.7, 5.6 + (c < -0.3) * 2.6 - r * 0.3, 1.3)
    neck = body.add(Part("neck", (0, -8, -13), (0.2, 0, 0)))
    neck.box(mn, -3.8, -5.4, -3.6, 7.6, 8.2, 6)
    for r in range(2):
        for i in range(11):                                                   # the wreath framing the face
            a = i * 2 * math.pi / 11
            c, sn_ = math.cos(a), math.sin(a)
            lock(neck, mdk if (i + r) % 2 else mn, (sn_ * 3.8, -2.0 - c * 4.0, -3.2 + r * 2.0), (0.9 if c > 0.3 else 0.35, 0, -sn_ * (1.1 if c > 0.3 else 0.45)), 2.3, 4.4 + r * 0.8 + (c < 0) * 1.2, 1.0)
    head = neck.add(Part("head", (0, -4, -3), (-0.2, 0, 0)))
    head.box(fur, -3.6, -5, -5.4, 7.2, 6.4, 6.4)
    head.box(fur, -2.9, -5.7, -4.6, 5.8, 1.0, 5.2)
    head.box(fur, -4.1, -1.8, -4.6, 8.2, 3.2, 4.0)
    kid(head, (0, -4.6, -5.0), (0.45, 0, 0)).box(fur, -1.7, 0, -3.4, 3.4, 2.0, 4.0)
    A.muzzle(head, W.face(fur, dark, nose="mm_mouth", tooth="mm_claw", mouth="mm_mouth"), -5.0, 4.8, 5.4, 4.6, 3.6, 3.2, -2.3, nose=1.3, steps=3, tooth_n=3, fang_h=2.6, snarl=3, whisk="mm_claw")
    for side, s in (("l", 1), ("r", -1)):
        A.eye(head, s, (2.1, -3.0, -5.5), 1.8, 1.2, ("socket", "mm_gold"), yaw=0.3, tilt=0.3, brow=dark, slit="socket")
        for i in range(3):
            lock(head, mn if i % 2 else mdk, (s * 3.7, -3.4 + i * 1.7, -2.6), (0.85, 0, s * -0.5), 1.9, 4.0, 0.9)
        e = head.add(Part(f"ear_{side}", (s * 2.9, -5, -2), (0, 0, s * 0.3)))
        A.ear(e, s, fur, "pink", 2.4, 2.6, 1.0, tip=dark, tuft=mn)
    for i in range(5):
        o = i - 2
        lock(head, mn if i % 2 else mdk, (o * 1.1, -5.4, -1.8), (2.0, 0, -o * 0.2), 1.6, 4.0, 0.9)
    jaw = head.add(Part("jaw", (0, 1.0, -4.4)))
    A.lower_jaw(jaw, W.face(fur, dark, tooth="mm_claw", mouth="mm_mouth"), 4.8, 4.6, 3.6, h=1.8, tooth_n=3, fang_h=2.0)
    A.beard(jaw, mn, (0, 1.6, -3.4), 5, 4.0, 1.4, 1.3, 0.9, 0.25, tip=mdk)

    ram = body.add(Part("ram_head", (4.6, -12, -6), (-0.35, -0.3, 0.25)))
    rm, rdk = "mm_ram", W.dk("mm_ram")
    ram.box(rm, -2.2, -5, -2.2, 4.4, 7, 4.4)
    for r in range(3):                                                        # tight black wool on its neck
        for i in range(8):
            a = i * math.pi / 4 + r * 0.4
            q = kid(ram, (math.sin(a) * 2.3, -3.8 + r * 1.9, math.cos(a) * 2.3), (0.3 * (-1) ** i, a, 0.5 * (-1) ** (i + r)))
            q.box(rm if (i + r) % 2 else rdk, -0.95, -0.95, -0.7, 1.9, 1.9, 1.4)
    rh = ram.add(Part("ram_skull", (0, -5, 0), (0.6, 0, 0)))
    rh.box(rm, -2.2, -3.6, -3.8, 4.4, 4.2, 4.8)
    rh.box(rm, -1.7, -4.1, -3.2, 3.4, 0.8, 3.6)
    kid(rh, (0, -3.6, -3.6), (0.35, 0, 0)).box(rm, -1.3, 0, -3.0, 2.6, 1.8, 3.4)
    A.muzzle(rh, W.face(rm, rdk, nose=rdk), -3.6, 3.8, 3.0, 2.2, 2.6, 2.2, -1.9, nose=0.7, tooth_n=0, fang_h=0.6, snarl=0)
    rj = kid(rh, (0, 0.2, -3.0), (0.12, 0, 0))
    A.lower_jaw(rj, W.face(rm, rdk), 3.6, 2.4, 1.8, h=1.0, tooth_n=0, fang_h=0.3)
    A.beard(rj, rm, (0, 0.9, -2.4), 3, 2.6, 0.8, 0.8, 0.6, 0.2)
    for side, s in (("l", 1), ("r", -1)):
        A.eye(rh, s, (1.6, -2.5, -3.8), 1.4, 0.95, ("socket", "mm_gold"), yaw=0.6, tilt=0.1, brow=rdk)
        A.ear(kid(rh, (s * 2.1, -2.4, -0.6), (0, s * -0.3, s * 1.35)), s, rm, "pink", 1.3, 2.8, 0.7)
        h, hb = "mm_ramhorn", W.dk("mm_ramhorn")
        h1 = rh.add(Part(f"ramhorn_{side}", (s * 1.8, -3.4, -1), (-0.4, 0, s * 0.7)))
        q = h1
        for j, (w, l, rx) in enumerate(((2.1, 3.0, -1.0), (1.9, 3.0, -1.1), (1.6, 2.6, -1.0), (1.2, 2.2, -0.9), (0.8, 1.6, 0))):
            q.box(h, -w / 2, -l, -w / 2, w, l + 0.4, w)
            for i in range(2):
                q.box(hb, -w / 2 - 0.12, -l + 0.5 + i * 1.3, -w / 2 - 0.12, w + 0.24, 0.5, w + 0.24)
            if j < 2:
                q = q.add(Part(f"ramhorn_{side}{j + 2}", (0, -l, 0), (rx, 0, s * 0.12)))
            elif j < 4:
                q = kid(q, (0, -l + 0.1, 0), (rx, 0, s * 0.2))
    tailroot = body.add(Part("f2_tail", (0, -9, 13)))
    end = W.scale_tail(tailroot, "mm_snake", W.dk("mm_snake"), "mm_claw", 5, 4.4, 3.2, (0, 0, 0), (0.5, -0.08), spike=0.3, taper=0.45)
    k = 0
    seg = tailroot
    while any(c.name.startswith("tail") for c in seg.children):
        seg = next(c for c in seg.children if c.name.startswith("tail"))
        A.scale_side(seg, W.dk("mm_snake"), 1.5 - k * 0.12, (-0.6, 0.4), (0.8, 3.8, 3), 1.0, 0.3, 0.12)
        k += 1
    sh = end.add(Part("snake_head", (0, 0, 4.2), (-0.9, 0, 0)))
    s_, sd = "mm_snake", W.dk("mm_snake")
    sh.box(s_, -1.3, -1.0, -0.3, 2.6, 2.2, 1.6)
    sh.box(s_, -1.9, -1.3, 0.8, 3.8, 1.5, 2.6)
    sh.box(s_, -1.4, -1.1, 3.2, 2.8, 1.2, 1.8)
    sh.box(s_, -0.9, -0.9, 4.8, 1.8, 0.9, 0.9)
    lj = kid(sh, (0, 0.5, 0.6), (-0.35, 0, 0))
    lj.box(s_, -1.5, 0, 0, 3.0, 0.7, 2.6)
    lj.box(s_, -1.0, 0.05, 2.4, 2.0, 0.6, 2.2)
    lj.box("mm_mouth", -0.9, -0.12, 0.4, 1.8, 0.2, 3.8)
    lj.box("tm_gill", -0.12, -0.35, 3.6, 0.24, 0.12, 2.6)
    for s in (1, -1):
        kid(sh, (s * 1.35, -1.1, 2.7), (0, s * 0.35, s * 0.1)).box("mm_gold", -0.35, -0.35, -0.5, 0.7, 0.7, 1.0, s < 0)
        kid(sh, (s * 1.2, -1.45, 2.6), (0, s * 0.35, s * 0.2)).box(sd, -0.6, -0.25, -0.9, 1.3, 0.45, 1.8, s < 0)
        f = kid(sh, (s * 0.7, 0.0, 4.6), (-0.15, 0, 0))
        f.box("mm_claw", -0.18, 0, -0.18, 0.36, 1.5, 0.36)
        for i in range(2):
            lock(sh, sd, (s * 1.2, -1.0, 0.6 + i * 0.9), (-1.2, 0, s * -0.5), 0.6, 1.6, 0.4)
    return root


def thricemaw():
    """A lean grey-black hound with three heads on one thick neck: a cinder head drooling embers, a rime head with
    a frosted muzzle and a rot head with blight-green gums, under a mane of chain links."""
    fur, dark, ch = "tm3_hide", W.dk("tm3_hide"), "tm3_chain"
    root, body = W.beast(10.4, 11, 26, 13, 3.7, fur, dark, dark, fur, "paw", coat=(3, 8, 4.6), claw="tm3_tooth", thigh=1.1, deep=1.4, rump=0.88)
    body.box(fur, -4.8, -12.6, -13, 9.6, 3, 11)                                # hunched shoulders
    for s in (1, -1):
        for i in range(5):                                                    # starved ribs
            sb(kid(body, (s * 4.8, -7.6, -3.4 + i * 1.8), (0.22, 0, 0)), W.dk("tm3_tooth"), s, -0.35, 0, 0, 0.7, 5.6, 0.7)
    for i in range(7):                                                        # vertebrae breaking through the coat
        z = -9 + i * 3.0
        y = -12.6 if z < -3 else -11.2
        A.shard(body, "tm3_tooth", (0, y + 0.4, z), (-0.55, 0, 0), 1.3, 3.4 - i * 0.22)
        for s in (1, -1):
            lock(body, dark if i % 2 else fur, (s * 1.0, y, z), (1.1, 0, s * -0.4), 1.8, 4.2, 0.9)
    neck = body.add(Part("neck", (0, -9, -12), (0.35, 0, 0)))
    neck.box(fur, -5.2, -5.6, -4.6, 10.4, 7.6, 7.6)
    neck.box(fur, -3.8, -6.6, -3.4, 7.6, 1.4, 5.8)
    for i in range(8):                                                        # throat fur
        o = i - 3.5
        lock(neck, dark if i % 2 else fur, (o * 1.3, -1.6 + (i % 2), -4.6), (-0.25, 0, -o * 0.07), 1.9, 4.8, 0.9)
    mane = neck.add(Part("mane", (0, -5, 0)))
    for r in range(4):                                                        # rows of links lying over the neck, loose ends swinging
        n = 11
        for i in range(n):
            a = -1.75 + i * 3.5 / (n - 1)
            q = kid(mane, (math.sin(a) * (6.0 - r * 0.1), 3.6 - math.cos(a) * 5.4, -3.6 + r * 2.2 + (i % 2) * 0.3), (0.2, 0, a + (0.35 if i % 2 else -0.2)))
            q.box(ch if (i + r) % 2 else W.dk(ch), -1.0, -0.45, -0.9, 2.0, 0.9, 1.8)
            if (i + r * 2) % 5 == 0:
                A.shard(q, "tm3_tooth", (0, -0.3, 0), (-0.4, 0, 0), 0.7, 2.2)
    for i in range(4):
        s = (-1) ** i
        chain(mane, ch, (s * 5.8, 4.4, -2.6 + i * 1.6), (0.25, 0, s * -0.15), 4 + i % 2, 1.05)

    def hound_head(parent, name, x, yaw, mat, tongue_mat, gum_mat):
        h = parent.add(Part(name, (x, -5, -4), (-0.35, yaw, 0)))
        h.box(fur, -1.9, -2.6, -0.6, 3.8, 4.4, 3.4)
        h.box(fur, -2.6, -3.8, -4.6, 5.2, 4.6, 5.0)
        h.box(fur, -2.0, -4.4, -3.8, 4.0, 0.9, 4.0)
        h.box(fur, -3.0, -1.8, -4.0, 6.0, 2.4, 3.2)
        kid(h, (0, -4.0, -4.2), (0.5, 0, 0)).box(fur, -1.3, 0, -2.8, 2.6, 1.6, 3.2)
        A.muzzle(h, W.face(fur, dark, tooth="tm3_tooth", mouth=gum_mat, lip=gum_mat if name == "head_rot" else "lip"), -4.2, 5.8, 3.8, 2.8, 2.9, 2.3, -2.2, nose=1.0, steps=3, tooth_n=4, fang_h=2.2, snarl=3)
        if name == "head":                                                    # cinder: cracks of ember along the snout and brow, a burning crest
            for i in range(4):
                kid(h, (0.5 * (-1) ** i, -2.6 + i * 0.12, -5.4 - i * 1.1), (0.1, 0.5 * (-1) ** i, 0)).box(mat, -0.2, -0.3, -0.7, 0.4, 0.5, 1.4)
            for i in range(6):
                lock(h, mat, ((i % 2 - 0.5) * 1.2, -4.2, -2.8 + i * 0.8), (-0.8, 0, (i % 2 - 0.5) * 0.4), 1.0, 2.8 + (i % 3) * 0.5, 0.6, up=True)
        elif name == "head_rime":                                             # rime: ice crusted on the snout, icicles from lips and brow
            for i in range(6):
                kid(h, ((i % 3 - 1) * 0.9, -2.7 + (i // 3) * 0.2, -5.4 - (i // 3) * 2.0), (0.2 * (i % 3 - 1), 0.3 * i, 0.4 * (i % 3 - 1))).box(mat, -0.6, -0.4, -0.8, 1.2, 0.7, 1.6)
            for s in (1, -1):
                for i in range(4):
                    A.shard(h, mat, (s * 1.6, -0.4, -5.2 - i * 1.1), (math.pi, 0, 0), 0.4, 1.6 + (i % 2))
            for i in range(5):
                A.shard(h, mat, ((i - 2) * 0.8, -4.2, -1.8), (-0.6, 0, (i - 2) * 0.25), 0.8, 2.8 - abs(i - 2) * 0.4)
        else:                                                                 # rot: boils, a cheek torn open to the teeth, slime
            for i in range(7):
                x_, y_, z_ = (i % 3 - 1) * 1.6, -3.6 + (i * 5 % 4) * 0.4, -4.0 + i * 0.6
                kid(h, (x_, y_ - 0.4, z_), (0, 0.5 * i, 0)).box(mat, -0.55, -0.5, -0.55, 1.1, 1.0, 1.1)
            for i in range(4):
                sb(h, "tm3_tooth", -1, 1.75, -0.6, -4.4 - i * 0.7, 0.5, 1.2, 0.4)
            sb(h, mat, -1, 1.7, -1.0, -6.8, 0.45, 0.5, 2.8)
            for s in (1, -1):
                lock(h, mat, (s * 1.4, -0.2, -6.4), (0, 0, 0), 0.6, 3.0, 0.4)
        for side, s in (("l", 1), ("r", -1)):
            A.eye(h, s, (1.5, -2.7, -4.7), 1.4, 0.95, ("socket", mat), yaw=0.3, tilt=0.34, brow=dark)
            for i in range(3):
                lock(h, dark if i % 2 else fur, (s * 2.5, -2.8 + i * 1.3, -1.8), (1.0, 0, s * -0.45), 1.5, 3.2, 0.8)
            e = h.add(Part(f"{name}_ear_{side}", (s * 1.8, -3.9, -1.5), (0.1, 0, s * 0.3)))
            A.ear(e, s, fur, gum_mat, 1.8, 3.4, 0.9, tip=dark, notch=name == "head_rot")
        j = h.add(Part("jaw" if name == "head" else f"{name}_jaw", (0, 0.2, -3.8), (0.25, 0, 0)))
        A.lower_jaw(j, W.face(fur, dark, tooth="tm3_tooth", mouth=gum_mat, tongue=tongue_mat), 5.4, 3.2, 2.3, h=1.3, tooth_n=4, fang_h=1.7)
        for i in range(3):                                                    # drool
            lock(j, tongue_mat, ((i - 1) * 0.9, 1.0, -4.4 + (i % 2) * 1.4), (-0.1, 0, 0), 0.5, 2.4 + (i % 2) * 1.2, 0.4)
        return h

    hound_head(neck, "head", 0, 0, "tm3_cinder", "tm3_cinder", "tm3_gum")
    hound_head(neck, "head_rime", 4.8, -0.45, "tm3_rime", "tm3_rime", "tm3_gum")
    hound_head(neck, "head_rot", -4.8, 0.45, "tm3_rot", "tm3_rot", "tm3_rot")
    seg = W.fur_tail(body, fur, dark, 3, 4.4, 2.4, (0, -9, 12.6), (-0.5, 0.15, 0.2), n=5)
    A.shard(seg, "tm3_tooth", (0, 0, 4.0), (-1.57, 0, 0), 0.9, 2.6)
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
