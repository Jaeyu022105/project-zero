"""Glasswing, the Crystal Dragon: the Crystal Tundra world boss (DESIGN-DOCUMENT.md §22e, §17d).

Run from the repo root:  python tools/mobs/glasswing.py [--preview DIR]

Writes the createBodyLayer() body into client/mob/GlasswingModel.java (between the GENERATED markers) and, in
textures/entity/: glasswing.png and glasswing_glow.png (fins, eyes, crest and the veins in the throat). The drop's
icon goes to textures/item/glasswing_fin.png.

Our own design (AGENTS.md §3): a long, low dragon the blue-black of deep ice, frost-white below, carried on four
short strong legs with the neck held high. It has no wing membrane at all. Each wing is an arm with eight long
blades of mana crystal laid over one another like a hand of cards, aqua at the root and rose at the tip. They fan
open to fly and stack shut to walk, and every one can be broken off. The same blades make its crest and the fan at
the end of its tail.
Drawn at 4x in GlasswingRenderer: about 12 blocks to the crest, 36 from wingtip to wingtip.
"""
from __future__ import annotations

import random
import sys
from pathlib import Path

import numpy as np
from PIL import Image

sys.path.insert(0, str(Path(__file__).parent))
import beasts  # noqa: E402  (reuses the beast painter)
import anatomy as A  # noqa: E402
from mobmodel import Part, pack, java_layer, render, face_regions, world_transforms  # noqa: E402

ROOT = Path(__file__).resolve().parents[2]
JAVA = ROOT / "src/main/java/com/projectzero/client/mob/GlasswingModel.java"
TEX = ROOT / "src/main/resources/assets/projectzero/textures"
FINS = 8

beasts.MATS.update({
    "gw_hide": ((46, 66, 108), (84, 116, 162), (26, 36, 68), "skin", False),
    "gw_hide_dark": ((26, 36, 68), (52, 72, 112), (14, 18, 40), "skin", False),
    "gw_plate": ((52, 78, 120), (112, 152, 190), (24, 36, 70), "plate", False),
    "gw_belly": ((196, 216, 230), (236, 246, 252), (134, 160, 188), "bands", False),
    "gw_claw": ((206, 226, 236), (246, 252, 255), (128, 160, 190), "smooth", False),
    "gw_teeth": ((230, 240, 246), (255, 255, 255), (160, 184, 204), "teeth", False),
    "gw_mouth": ((86, 40, 88), (130, 66, 124), (48, 22, 56), "skin", False),
    "gw_eye": ((255, 176, 200), (255, 240, 246), (226, 96, 150), "eye", True),
    "gw_vein": ((92, 220, 240), (214, 252, 255), (40, 150, 200), "rift", True),
    "gw_fin_root": ((70, 176, 214), (164, 236, 250), (30, 104, 164), "fin", True),
    "gw_fin_mid": ((116, 208, 230), (206, 250, 255), (58, 140, 196), "fin", True),
    "gw_fin_tip": ((226, 160, 206), (255, 224, 242), (150, 110, 190), "fin", True),
})


def blade(part: Part, x: float, y: float, z: float, w: float, length: float, m=False, axis="z", thick=0.9):
    """One crystal blade in three steps, wide at the root, tapering along +z (or up, -y)."""
    runs = ((0.0, 0.42, 1.0, "gw_fin_root"), (0.40, 0.78, 0.82, "gw_fin_mid"), (0.76, 1.0, 0.5, "gw_fin_tip"))
    for i, (a, b, k, mat) in enumerate(runs):
        ww, t = w * k, thick * (1 - i * 0.22)
        if axis == "z":
            part.box(mat, x - ww / 2, y - t / 2, z + a * length, ww, t, (b - a) * length, m)
        else:
            part.box(mat, x - ww / 2, y - b * length, z - t / 2, ww, (b - a) * length, t, m)


def wing(body: Part, side: str, s: int):
    m = s < 0
    arm = body.add(Part(f"{side}_wing", (s * 5.5, -4.5, -7.0), (0, 0, 0)))
    def along(p, mat, x0, w, y, h, z, d):
        p.box(mat, x0 if s > 0 else -x0 - w, y, z, w, h, d, m)
    along(arm, "gw_hide", -1.5, 7, -3.0, 6, -3.2, 6.4)          # the shoulder muscle
    along(arm, "gw_hide", 4, 16, -2.0, 4, -2.2, 4.4)
    along(arm, "gw_plate", 3, 12, -2.8, 1.8, -2.6, 3.4)
    fore = arm.add(Part(f"{side}_wing_fore", (s * 19.0, 0, 0), (0, 0, 0)))
    along(fore, "gw_hide_dark", -1.6, 5, -2.2, 4.4, -2.4, 4.8)  # the elbow
    along(fore, "gw_hide_dark", 2, 20, -1.5, 3, -1.6, 3.2)
    along(fore, "gw_plate", 1, 14, -2.1, 1.4, -2.0, 2.6)
    for i, (dx, tilt) in enumerate(((0, 0.5), (0, -0.1), (0, -0.7))):   # a small hand on the leading edge
        c = fore.add(Part(f"{side}_wing_claw{i}", (s * (20.5 - i * 1.6), 0.4, -1.4), (0.5 + i * 0.1, s * tilt, 0)))
        c.box("gw_claw", -0.6, -0.6, -4.0, 1.2, 1.4, 4.4, m)
    # eight blades; the renderer fans them. The first three hang from the upper arm, the rest from the fore.
    for i in range(FINS):
        on_fore = i >= 3
        host = fore if on_fore else arm
        x = s * ((i - 3) * 4.6 + 1.5 if on_fore else 4.5 + i * 5.4)
        length = (22, 27, 31, 35, 38, 40, 40, 36)[i]
        f = host.add(Part(f"{side}_fin{i}", (x, 0.5 + (i % 2) * 0.55, 1.0), (0, 0, 0)))
        blade(f, 0, 0, 0, 7.6 - i * 0.2, length, m)
        f.box("gw_hide_dark", -1.5, -1.0, -1.4, 3.0, 2.0, 3.6, m)       # the socket it grows from


def leg(body: Part, side: str, s: int, name: str, z: float, y: float, thick: float, hind: bool):
    m = s < 0
    up = body.add(Part(f"{side}_{name}", (s * (6.6 if not hind else 5.6), y, z), (-0.42 if hind else 0.34, 0, s * -0.10)))
    up.box("gw_hide", -thick / 2, -2.5, -thick / 2 - 0.6, thick, 11.0, thick + 1.2, m)
    up.box("gw_plate", 0.2 if s > 0 else -thick / 2 - 0.6, -3.2, -thick / 2 - 1.0, thick / 2 + 0.4, 6.2, thick + 1.6, m)
    lo = up.add(Part(f"{side}_{name}_lower", (0, 7.6, 0.8 if hind else 0.2), (0.86 if hind else -0.52, 0, s * 0.10)))
    t = thick - 1.6
    lo.box("gw_hide_dark", -t / 2, -0.5, -t / 2, t, 8.6, t, m)
    f = lo.add(Part(f"{side}_{name}_spur", (0, 1.0, t / 2 - 0.4), (0.7, 0, 0)))    # a crystal spur off the elbow
    blade(f, 0, 0, 0, 2.2, 8.0, m, thick=0.8)
    foot = lo.add(Part(f"{side}_{name}_foot", (0, 7.4, 0), (-0.44 if hind else 0.18, 0, 0)))
    foot.box("gw_hide_dark", -3.0, 0, -4.2, 6.0, 2.4, 6.6, m)
    for x in (-2.7, -0.7, 1.3):
        foot.box("gw_claw", x, 0.7, -6.4, 1.4, 1.7, 2.8, m)


def build() -> Part:
    root = Part("root")
    body = root.add(Part("body", (0, 4.9, -2), (0, 0, 0)))
    body.box("gw_hide", -6.5, -6.5, -13, 13, 13, 15)                    # a deep, keeled chest
    body.box("gw_belly", -5.4, 5.4, -12.4, 10.8, 2.2, 14)
    body.box("gw_plate", -5.0, -7.8, -12, 10, 2.0, 13)
    for s in (-1, 1):
        body.box("gw_vein", s * 6.55 - 0.15, -1.0, -10, 0.3, 0.8, 9, s < 0)
        body.box("gw_vein", s * 6.55 - 0.15, 1.6, -8, 0.3, 0.7, 7, s < 0)
    hips = body.add(Part("hips", (0, 0, 1.5), (0, 0, 0)))
    hips.box("gw_hide", -5.0, -5.4, 0, 10, 11, 12)                       # a long waist
    hips.box("gw_belly", -4.2, 4.6, 0, 8.4, 1.8, 12)
    hips.box("gw_hide", -5.8, -5.8, 11, 11.6, 11.6, 10)
    hips.box("gw_plate", -4.0, -6.6, 0.5, 8, 1.8, 19)
    # a row of blades down the spine, leaning back
    for i, (z, h, w) in enumerate(((-9.5, 8, 4.0), (-4.5, 9.5, 4.4), (0.5, 8.5, 4.2))):
        c = body.add(Part(f"back_fin{i}", (0, -7.0, z), (-0.85, 0, 0)))
        blade(c, 0, 0, 0, w, h, axis="y", thick=1.3)
    for i, (z, h, w) in enumerate(((5.0, 7.5, 3.8), (10.0, 6.5, 3.4), (15.0, 6.0, 3.0))):
        c = hips.add(Part(f"hip_fin{i}", (0, -5.8, z), (-0.95, 0, 0)))
        blade(c, 0, 0, 0, w, h, axis="y", thick=1.2)

    # ---- the neck, in four, and the head
    host, pivot = body, (0, -2.5, -11.5)
    rots = (-0.62, -0.30, 0.10, 0.34)
    for i, (w, h, d) in enumerate(((9.0, 9.6, 9), (7.8, 8.2, 9), (6.8, 7.2, 9), (6.2, 6.6, 8))):
        n = host.add(Part(f"neck{i}", pivot, (rots[i], 0, 0)))
        n.box("gw_hide", -w / 2, -h / 2, -d, w, h, d + 1.5)
        n.box("gw_belly", -w / 2 + 1.0, h / 2 - 1.0, -d + 0.4, w - 2.0, 1.7, d)
        n.box("gw_vein", -w / 2 - 0.12, h / 2 - 3.0, -d + 1.5, 0.3, 0.8, d - 2.5)
        n.box("gw_vein", w / 2 - 0.18, h / 2 - 3.0, -d + 1.5, 0.3, 0.8, d - 2.5, True)
        c = n.add(Part(f"neck_fin{i}", (0, -h / 2 + 0.6, -d * 0.45), (-1.0, 0, 0)))
        blade(c, 0, 0, 0, 3.2, 5.8 + i * 0.4, axis="y", thick=1.1)
        host, pivot = n, (0, 0, -d + 0.8)
    head = host.add(Part("head", (0, 0.0, -6.8), (0.46, 0, 0)))
    head.box("gw_hide", -4.4, -3.8, -7.5, 8.8, 6.6, 8.0)
    head.box("gw_plate", -3.8, -4.7, -6.8, 7.6, 1.6, 7.0)
    head.box("gw_hide", -2.9, -2.4, -14.5, 5.8, 4.2, 7.6)                # a long wedge of a muzzle
    head.box("gw_plate", -2.1, -3.2, -13.6, 4.2, 1.2, 7.0)
    head.box("gw_hide_dark", -1.7, -3.0, -15.2, 3.4, 2.4, 1.6)
    for s in (-1, 1):
        m = s < 0
        head.box("gw_teeth", s * 2.6 - 0.25, 1.6, -14.0, 0.5, 1.7, 6.6, m)
        head.box("gw_claw", s * 2.2 - 0.55, 1.4, -14.4, 1.1, 2.6, 1.1, m)
        head.box("gw_eye", s * 4.35 - 0.2, -1.8, -6.4, 0.4, 1.3, 2.6, m)
        head.box("gw_eye", s * 3.35 - 0.8, -1.7, -7.65, 1.6, 1.0, 0.3, m)
        A.eyelid(head, head.boxes[0].mat, (s * 4.35 - 0.2, -1.8, -6.4, 0.4, 1.3, 2.6))
        A.eyelid(head, head.boxes[0].mat, (s * 3.35 - 0.8, -1.7, -7.65, 1.6, 1.0, 0.3))
        b = head.add(Part(f"{'left' if s > 0 else 'right'}_brow", (s * 3.9, -2.6, -6.9), (0.25, s * 0.14, s * -0.30)))
        b.box("gw_plate", -1.1, -1.2, -1.2, 2.2, 1.5, 6.2, m)
        # the crest: three blades a side, swept back from behind the eye like a hand of cards
        for i, (y, rx, ry, w, l) in enumerate(((-3.8, 0.50, 0.16, 3.6, 17), (-2.0, 0.22, 0.42, 3.4, 15), (0.2, -0.08, 0.66, 3.0, 11))):
            c = head.add(Part(f"{'left' if s > 0 else 'right'}_crest{i}", (s * (2.6 + i * 0.7), y, -0.8), (rx, s * ry, s * (0.55 + i * 0.35))))
            blade(c, 0, 0, 0, w, l, m, thick=1.1)
    jaw = head.add(Part("jaw", (0, 2.2, -5.2), (0.05, 0, 0)))
    jaw.box("gw_hide_dark", -2.6, 0, -9.0, 5.2, 1.9, 9.6)
    jaw.box("gw_mouth", -2.1, -0.25, -8.4, 4.2, 0.4, 8.0)
    for s in (-1, 1):
        jaw.box("gw_claw", s * 1.9 - 0.45, -1.6, -8.8, 0.9, 1.9, 0.9, s < 0)
    ch = jaw.add(Part("chin_fin", (0, 1.4, -4.5), (0.5, 0, 0)))
    blade(ch, 0, 0, 0, 2.4, 7.5, thick=0.9)

    for side, s in (("left", 1), ("right", -1)):
        leg(body, side, s, "arm", -8.5, 3.0, 6.0, False)
        leg(hips, side, s, "leg", 15.5, 3.0, 6.6, True)
        wing(body, side, s)

    # ---- the tail, in six, ending in a fan
    host, pivot = hips, (0, -1.0, 19.5)
    for i, (w, d) in enumerate(((8.4, 11), (7.0, 11), (5.8, 11), (4.6, 11), (3.6, 10), (2.8, 9))):
        t = host.add(Part(f"tail{i}", pivot, ((-0.24, -0.02, 0.08, 0.10, 0.06, 0.02)[i], 0, 0)))
        t.box("gw_hide", -w / 2, -w / 2, -1.0, w, w, d + 1.0)
        t.box("gw_belly", -w / 2 + 0.7, w / 2 - 0.8, 0, w - 1.4, 1.3, d)
        c = t.add(Part(f"tail_fin{i}", (0, -w / 2 + 0.5, d * 0.5), (-1.05, 0, 0)))
        blade(c, 0, 0, 0, max(1.8, w * 0.42), 6.6 - i * 0.5, axis="y", thick=1.0)
        host, pivot = t, (0, 0, d - 0.6)
    for i in range(5):
        a = (i - 2) * 0.42
        c = host.add(Part(f"fan{i}", (0, (i % 2) * 0.5, 8.0), (0, a, 0)))
        blade(c, 0, 0, 0, 5.2, 19 - abs(i - 2) * 2.5, thick=1.0)
    return root


def finish(tex: Image.Image, glow: Image.Image, root: Part):
    """Second pass: scales on the hide, teeth cut into a row, and the blades' facets, lit from inside."""
    a, g = np.asarray(tex).copy(), np.zeros_like(np.asarray(glow))
    src = np.asarray(glow)
    rng = random.Random(91)
    for part in root.walk():
        for b in part.boxes:
            base, hi, lo, pat, glows = beasts.MATS[b.mat]
            base, hi, lo = (np.array(c, float) for c in (base, hi, lo))
            for fname, (u0, v0, u1, v1) in face_regions(b).items():
                iu0, iv0, iu1, iv1 = int(u0), int(v0), int(np.ceil(u1)), int(np.ceil(v1))
                fw, fh = max(1, iu1 - iu0), max(1, iv1 - iv0)
                skew = rng.randrange(6)
                for y in range(iv0, min(iv1, a.shape[0])):
                    for x in range(iu0, min(iu1, a.shape[1])):
                        fx, fy = (x - iu0) / max(1, fw - 1), (y - iv0) / max(1, fh - 1)
                        if pat == "teeth":
                            if x % 3 == 2 or (y - iv0 > 0 and x % 3 == 1):
                                a[y, x, 3] = 0
                        elif pat == "fin":
                            # a bright spine, a keen pale edge, and slanting facets between
                            c = base.copy()
                            facet = ((x - iu0) * 2 + (y - iv0) + skew) // 4 % 3
                            c = c * 0.6 + (hi if facet == 0 else lo if facet == 1 else base) * 0.4
                            if fw > 3 and abs(fx - 0.5) < 0.5 / fw + 0.02:
                                c = c * 0.35 + hi * 0.65
                            if fw > 3 and (fx < 0.02 or fx > 0.98):
                                c = c * 0.2 + np.array([240, 252, 255]) * 0.8
                            if rng.random() < 0.03:
                                c = np.array([255, 255, 255.0])
                            a[y, x, :3] = np.clip(c, 0, 255)
                            k = 0.42 if facet != 1 else 0.24       # the glow is part of the light, not all of it
                            g[y, x] = (*np.clip(c * k, 0, 255).astype(int), 255)
                        elif b.mat in ("gw_hide", "gw_hide_dark"):
                            row = (y - iv0) // 2
                            cx = (x + row % 2) % 3
                            c = a[y, x, :3].astype(float)
                            c = c * 0.72 + (hi if cx == 0 and (y - iv0) % 2 == 0 else lo if (y - iv0) % 2 else base) * 0.28
                            if rng.random() < 0.006:
                                c = c * 0.55 + np.array([170, 226, 244]) * 0.45          # a fleck of frost
                            a[y, x, :3] = np.clip(c, 0, 255)
                        elif glows:
                            g[y, x] = src[y, x]
    return Image.fromarray(a, "RGBA"), Image.fromarray(g, "RGBA")


def icon() -> Image.Image:
    """One broken blade, tip up to the right."""
    im = np.zeros((16, 16, 4), np.uint8)
    root, mid, tip = (np.array(beasts.MATS[k][0], float) for k in ("gw_fin_root", "gw_fin_mid", "gw_fin_tip"))
    for y in range(16):
        for x in range(16):
            along, off = (x + 15 - y) / 30.0, (x - (15 - y))
            w = 3.4 * min(1.0, (1.0 - along) * 2.6) if along > 0.12 else 0
            if along > 0.97 or abs(off) > w or (along < 0.2 and (x + y) % 3 == 0):
                continue
            c = root + (mid - root) * min(1, along / 0.5) if along < 0.5 else mid + (tip - mid) * (along - 0.5) / 0.5
            c = c + (60 if off in (0, -1) else -34 if off > 1 else 8)
            if abs(off) > w - 1:
                c = c * 0.55 if off > 0 else c * 0.5 + 120
            im[y, x] = (*np.clip(c, 0, 255).astype(int), 255)
    return Image.fromarray(im, "RGBA")


def spread(open_: float, lift: float = 0.0) -> dict:
    """The wing pose for previews; GlasswingModel.wing() does the same in Java."""
    pose, f = {}, 1.0 - open_
    for side, s in (("left", 1), ("right", -1)):
        pose[f"{side}_wing"] = (0.0, s * (-1.02 * f + 0.10 * open_), s * (-0.62 * f - (0.22 + lift) * open_))
        pose[f"{side}_wing_fore"] = (0.0, s * (-0.42 * f + 0.10 * open_), s * (0.50 * f + 0.10 * open_))
        for i in range(FINS):
            pose[f"{side}_fin{i}"] = (0.0, s * (open_ * (-0.12 + i * 0.185) + f * (1.18 + (i - 3) * 0.035 if i >= 3 else 0.92 + i * 0.06)), 0.0)
    return pose


def main():
    preview = None
    if "--preview" in sys.argv:
        preview = Path(sys.argv[sys.argv.index("--preview") + 1])
        preview.mkdir(parents=True, exist_ok=True)
    root = build()
    tw, th = 512, 256
    used = pack(root, tw, th)
    tex, glow = beasts.paint(root, tw, th, 5023)
    tex, glow = finish(tex, glow, root)
    tex.save(TEX / "entity/glasswing.png")
    glow.save(TEX / "entity/glasswing_glow.png")
    icon().save(TEX / "item/glasswing_fin.png")
    if JAVA.exists():
        src = JAVA.read_text(encoding="utf-8")
        a, b = src.index("// GENERATED-START"), src.index("// GENERATED-END")
        JAVA.write_text(src[:a] + "// GENERATED-START (tools/mobs/glasswing.py)\n" + java_layer(root, tw, th) + "\n        " + src[b:], encoding="utf-8")
    tr = world_transforms(root, spread(1.0))
    pts = {p.name: np.array([R @ np.array([x, y, z]) + t for b in p.boxes for x in (b.x, b.x + b.w) for y in (b.y, b.y + b.h) for z in (b.z, b.z + b.d)])
           for p in root.walk() if p.boxes for R, t in [tr[p.name]]}
    every = np.concatenate(list(pts.values()))
    print(f"glasswing: uv rows {used}/{th}, parts {len(pts)}")
    print(f"  lowest y={every[:, 1].max():.2f} (ground is 24), top {(24 - every[:, 1].min()) / 4:.1f} blocks,"
          f" span {np.ptp(every[:, 0]) / 4:.1f}, length {np.ptp(every[:, 2]) / 4:.1f}")
    for n in ("head", "neck1", "hips", "tail2", "tail5", "left_wing_fore"):
        c = pts[n].mean(0)
        print(f"  {n}: forward {-c[2] / 4:.2f}, left {c[0] / 4:.2f}, up {(24 - c[1]) / 4:.2f}")
    if preview:
        for name, view, pose in (("fold", (40, 12), spread(0.0)), ("side", (90, 4), spread(0.0)), ("open", (30, 18), spread(1.0, 0.25)),
                                 ("top", (0, 80), spread(1.0)), ("face", (20, 2), spread(0.3))):
            render(root, tex, pose, view=view, size=(1000, 640), scale=9.0 if name == "face" else 5.4 if name != "side" else 6.0,
                   center=np.array([0, -14, -34] if name == "face" else [0, -4, 6], float)).save(preview / f"glasswing_{name}.png")


if __name__ == "__main__":
    main()
