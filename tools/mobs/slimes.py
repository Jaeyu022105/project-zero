"""Core slimes: jelly, decoration and core for the five kinds (DESIGN-DOCUMENT §22f, §23e).

Run from the repo root:  python tools/mobs/slimes.py [--preview DIR]

Writes one createXxxLayer() body per kind into client/mob/CoreSlimeModel.java (between the
GENERATED-START/END markers named after the kind) and textures/entity/<kind>.png.

Every slime is built one block wide; the renderer scales it to its split tier (1.40 / 0.95 / 0.55 blocks),
which is right for a blob. Each layer has three parts the renderer draws differently:
  jelly  the rounded see-through body (a stepped dome with a bulging skirt), drawn translucent
  deco   what is caught in or grows on the jelly, drawn solid
  core   the moving heart that Blunt hits must strike, drawn full-bright at the entity's core offset

  mana_slime    deep-blue jelly, violet crystal shards growing out of it, a faceted cyan crystal core
  brine_slime   cloudy white brine with salt crusts on the top and round the base, a salt-cube core
  sulfur_slime  amber jelly with a sulfur crust, a little smoking vent and rising bubbles, a molten core
  bog_slime     murky olive jelly with a lily pad, reeds and duckweed on top and an old bone inside
  rime_slime    pale ice-blue jelly with icicle spikes on its crown and a frost rim, a white ice-star core
"""
from __future__ import annotations

import math
import random
import sys
from pathlib import Path

import numpy as np
from PIL import Image

sys.path.insert(0, str(Path(__file__).parent))
from mobmodel import Part, pack, face_regions, java_layer, render  # noqa: E402

ROOT = Path(__file__).resolve().parents[2]
JAVA = ROOT / "src/main/java/com/projectzero/client/mob/CoreSlimeModel.java"
TEXDIR = ROOT / "src/main/resources/assets/projectzero/textures/entity"
TEX_W, TEX_H = 128, 128

# kind -> jelly (base, highlight, shadow), jelly alpha, core colours
KINDS = {
    "mana_slime": dict(jelly=((52, 110, 210), (120, 180, 250), (24, 54, 130)), alpha=150,
                       core=((120, 230, 255), (220, 250, 255), (40, 130, 200))),
    "brine_slime": dict(jelly=((200, 214, 220), (240, 248, 250), (140, 160, 170)), alpha=140,
                        core=((250, 250, 244), (255, 255, 255), (200, 200, 190))),
    "sulfur_slime": dict(jelly=((214, 170, 50), (250, 214, 110), (140, 100, 20)), alpha=165,
                         core=((255, 110, 30), (255, 210, 90), (190, 40, 10))),
    "bog_slime": dict(jelly=((78, 104, 52), (122, 150, 80), (40, 58, 28)), alpha=205,
                      core=((160, 200, 90), (220, 250, 150), (80, 120, 40))),
    "rime_slime": dict(jelly=((126, 196, 226), (210, 240, 252), (70, 130, 170)), alpha=150,
                       core=((236, 250, 255), (255, 255, 255), (170, 220, 240))),
}
DECO_PAL = {
    "crystal": ((150, 110, 230), (210, 180, 255), (90, 60, 160)),
    "salt": ((236, 234, 226), (252, 252, 248), (190, 186, 174)),
    "sulfur": ((236, 206, 60), (255, 240, 130), (170, 130, 20)),
    "vent": ((96, 80, 50), (130, 110, 70), (60, 48, 28)),
    "bubble": ((255, 200, 90), (255, 240, 180), (220, 140, 40)),
    "pad": ((70, 130, 60), (110, 170, 80), (40, 86, 36)),
    "reed": ((140, 150, 70), (180, 190, 100), (90, 100, 40)),
    "cattail": ((110, 70, 40), (140, 96, 60), (70, 44, 24)),
    "bone": ((214, 204, 176), (236, 230, 206), (160, 150, 120)),
    "ice": ((200, 236, 250), (245, 252, 255), (140, 196, 226)),
}


def jelly(root: Part):
    # Stacked slabs that touch but never overlap, bottom to top. The jelly is drawn see-through with no face
    # culling, so overlapping boxes showed every inner wall and read as a stack of glass panes (owner
    # 2026-12-12: "slimes have no texture"); paint() also clears the faces that sit inside the body.
    j = root.add(Part("jelly", (0, 24, 0), (0, 0, 0)))
    j.box("jelly", -8.6, -1.6, -8.6, 17.2, 1.6, 17.2)    # bulging skirt where it sags onto the ground
    j.box("jelly", -8.0, -6.0, -8.0, 16, 4.4, 16)        # wide base
    j.box("jelly", -7.5, -11.0, -7.5, 15, 5, 15)
    j.box("jelly", -6.0, -14.0, -6.0, 12, 3, 12)
    j.box("jelly", -4.0, -16.0, -4.0, 8, 2, 8)           # crown
    return j


def core(root: Part, kind: str):
    c = root.add(Part("core", (0, 0, 0), (0, 0, 0)))
    if kind == "mana_slime":
        c.box("core", -1.5, -3.0, -1.5, 3, 6, 3)
        c.add(Part("core_facet", (0, 0, 0), (0, 0.785, 0))).box("core", -2.0, -2.0, -2.0, 4, 4, 4)
    elif kind == "brine_slime":
        c.box("core", -2.0, -2.0, -2.0, 4, 4, 4)
        c.add(Part("core_facet", (0, 0, 0), (0.6, 0.785, 0))).box("core", -1.6, -1.6, -1.6, 3.2, 3.2, 3.2)
    elif kind == "sulfur_slime":
        c.box("core", -2.0, -2.0, -2.0, 4, 4, 4)
        c.box("core", -1.4, -2.8, -1.4, 2.8, 5.6, 2.8)
        c.box("core", -2.8, -1.4, -1.4, 5.6, 2.8, 2.8)
    elif kind == "bog_slime":
        c.box("core", -2.2, -1.8, -2.2, 4.4, 3.6, 4.4)
        c.add(Part("core_facet", (0, 0, 0), (0, 0.785, 0))).box("core", -1.6, -2.4, -1.6, 3.2, 4.8, 3.2)
    else:   # rime: a six-pointed ice star
        c.box("core", -0.8, -3.2, -0.8, 1.6, 6.4, 1.6)
        for k in range(3):
            c.add(Part(f"core_ray_{k}", (0, 0, 0), (0, 0, 1.047 * (k + 0.5)))).box("core", -0.7, -3.0, -0.7, 1.4, 6.0, 1.4)
        c.box("core", -1.4, -1.4, -1.4, 2.8, 2.8, 2.8)
    return c


def deco(root: Part, kind: str):
    d = root.add(Part("deco", (0, 24, 0), (0, 0, 0)))
    if kind == "mana_slime":
        for i, (x, y, z, rx, rz, h) in enumerate(((2.0, -14.0, -1.0, -0.3, -0.4, 6), (-4.5, -10.0, 2.0, 0.2, 0.7, 5),
                                                   (5.0, -8.0, 4.0, 0.5, -0.9, 4), (-1.0, -15.0, 2.5, 0.4, 0.2, 4))):
            s = d.add(Part(f"shard_{i}", (x, y, z), (rx, 0.4 * i, rz)))
            s.box("crystal", -1.0, -h, -1.0, 2.0, h, 2.0)
            s.box("crystal", -0.6, -h - 1.2, -0.6, 1.2, 1.2, 1.2)
        d.box("crystal", -4.0, -6.0, -3.0, 1.6, 1.6, 1.6)                     # little shards adrift inside
        d.box("crystal", 3.0, -9.0, 1.5, 1.2, 1.2, 1.2)
    elif kind == "brine_slime":
        d.box("salt", -6.4, -14.4, -5.0, 6.0, 0.8, 5.0)                      # crusts on the crown
        d.box("salt", 0.5, -14.3, -2.0, 5.0, 0.6, 6.0)
        d.box("salt", -3.0, -16.4, -3.0, 5.0, 0.6, 4.0)
        for i, (x, z, w, dd) in enumerate(((-8.8, -6.0, 1.0, 9.0), (7.8, -2.0, 1.0, 8.0), (-5.0, 7.8, 8.0, 1.0), (-2.0, -8.8, 9.0, 1.0))):
            d.box("salt", x, -2.6, z, w, 2.2, dd)                            # salt ring round the base
        d.box("salt", -2.0, -7.0, 2.0, 1.5, 1.5, 1.5)
        d.box("salt", 3.0, -4.0, -3.0, 1.2, 1.2, 1.2)
    elif kind == "sulfur_slime":
        d.box("sulfur", -5.8, -14.4, -4.0, 7.0, 0.8, 6.0)
        d.box("sulfur", 1.0, -11.4, 2.0, 6.0, 0.8, 4.5)
        v = d.add(Part("vent", (2.0, -15.4, -1.0), (0.1, 0, -0.15)))
        v.box("vent", -1.6, -2.4, -1.6, 3.2, 2.4, 3.2)
        v.box("sulfur", -1.9, -0.6, -1.9, 3.8, 0.8, 3.8)
        for i, (x, y, z, s) in enumerate(((-3.0, -5.0, 2.0, 1.6), (2.5, -8.0, -2.5, 1.2), (-1.0, -11.0, -3.0, 1.0),
                                          (4.0, -3.0, 3.0, 1.4))):
            d.add(Part(f"bubble_{i}", (x, y, z), (0, 0, 0))).box("bubble", -s / 2, -s / 2, -s / 2, s, s, s)
    elif kind == "bog_slime":
        pad = d.add(Part("lily_pad", (-1.5, -16.2, 1.0), (0.05, 0.4, -0.05)))
        pad.box("pad", -4.0, -0.4, -4.0, 8.0, 0.4, 8.0)
        pad.box("pad", -2.5, -0.4, 4.0, 5.0, 0.4, 1.4)
        for i, (x, z, h, rz) in enumerate(((4.0, -2.0, 9, -0.2), (5.0, 0.5, 7, -0.35), (-5.0, -3.0, 8, 0.25))):
            r = d.add(Part(f"reed_{i}", (x, -13.5 + abs(x) * 0.3, z), (0.1 * i, 0, rz)))
            r.box("reed", -0.4, -h, -0.4, 0.8, h, 0.8)
            if i != 1:
                r.box("cattail", -0.7, -h - 0.2, -0.7, 1.4, 2.6, 1.4)
        for i, (x, z) in enumerate(((-6.0, 3.0), (3.0, 4.5), (5.5, -4.0), (-3.0, -5.5))):
            d.box("pad", x, -11.2, z, 1.4, 0.3, 1.4)                        # duckweed
        bone = d.add(Part("bone", (1.0, -5.0, -1.0), (0.3, 0.6, 0.9)))
        bone.box("bone", -0.6, -3.0, -0.6, 1.2, 6.0, 1.2)
        bone.box("bone", -1.0, -3.6, -1.0, 2.0, 1.2, 2.0)
        bone.box("bone", -1.0, 2.4, -1.0, 2.0, 1.2, 2.0)
    else:   # rime
        for i, (x, z, h, rx, rz) in enumerate(((0.0, 0.0, 6, 0, 0), (-3.5, 1.5, 4, 0.2, 0.35), (3.0, -2.0, 5, -0.3, -0.3),
                                                (2.0, 3.0, 3, 0.4, -0.2), (-2.5, -3.0, 3.5, -0.4, 0.3))):
            sp = d.add(Part(f"spike_{i}", (x, -15.0 if i == 0 else -13.5, z), (rx, 0, rz)))
            sp.box("ice", -1.0, -h * 0.6, -1.0, 2.0, h * 0.6, 2.0)
            sp.box("ice", -0.5, -h, -0.5, 1.0, h * 0.4, 1.0)
        for i, (x, z, w, dd) in enumerate(((-8.9, -7.0, 0.8, 14.0), (8.1, -7.0, 0.8, 14.0), (-7.0, 8.1, 14.0, 0.8), (-7.0, -8.9, 14.0, 0.8))):
            d.box("ice", x, -1.4, z, w, 1.4, dd)                             # frost rim
    return d


def build(kind: str) -> Part:
    root = Part("root")
    jelly(root)
    deco(root, kind)
    core(root, kind)
    return root


def paint(root: Part, kind: str, seed: int):
    rng = random.Random(seed)
    img = np.zeros((TEX_H, TEX_W, 4), np.uint8)
    k = KINDS[kind]
    pal = {**DECO_PAL, "jelly": k["jelly"], "core": k["core"]}

    def lerp(a, b, t):
        t = max(0.0, min(1.0, t))
        return tuple(a[i] + (b[i] - a[i]) * t for i in range(3))

    jelly_boxes = [b for p in root.walk() if p.name == "jelly" for b in p.boxes]

    def covered(b, fname, fx, fy):
        """True where a jelly face lies inside the body: under the next slab up, or any slab's underside."""
        if fname == "bottom":
            return True
        if fname != "top":
            return False
        above = [o for o in jelly_boxes if abs(o.y + o.h - b.y) < 0.01]
        lx, lz = b.x + fx * b.w, b.z + fy * b.d
        return any(o.x <= lx <= o.x + o.w and o.z <= lz <= o.z + o.d for o in above)

    hl = (255, 255, 255)
    for part in root.walk():
        for b in part.boxes:
            base, hi, lo = pal[b.mat]
            for fname, (u0, v0, u1, v1) in face_regions(b).items():
                iu0, iv0 = int(math.floor(u0)), int(math.floor(v0))
                iu1, iv1 = max(iu0 + 1, int(math.ceil(u1))), max(iv0 + 1, int(math.ceil(v1)))
                fw, fh = iu1 - iu0, iv1 - iv0
                side = fname in ("west", "east", "north", "south")
                for y in range(iv0, iv1):
                    for x in range(iu0, iu1):
                        fx, fy = (x - iu0) / max(1, fw - 1), (y - iv0) / max(1, fh - 1)
                        a = 255
                        if b.mat == "jelly":
                            if covered(b, fname, (x - iu0 + 0.5) / fw, (y - iv0 + 0.5) / fh):
                                img[y, x] = (0, 0, 0, 0)                                    # inside the body
                                continue
                            if side:
                                # light from above, deeper colour low down; the rims catch light and are
                                # thicker (fresnel) while the middle is clearer, so it reads as a volume
                                rim = max(0.0, abs(fx - 0.5) * 2 - 0.55) / 0.45
                                c = lerp(hi, base, fy * 1.5)
                                c = lerp(c, lo, max(0.0, fy - 0.6) * 1.6)
                                c = lerp(c, hi, rim * 0.55)
                                a = k["alpha"] - 25 + int(fy * 35) + int(rim * 60)
                                if fy < 0.12:
                                    c, a = lerp(c, hl, 0.35), a + 30                        # lit top edge
                                if fname in ("north", "west") and 0.14 < fx < 0.26 and fy < 0.55:
                                    c, a = lerp(c, hl, 0.65 - fy * 0.8), a + 45             # glossy streak
                            else:
                                # the exposed ring of each step and the crown: bright, with a wet highlight
                                c = lerp(base, hi, 0.75)
                                a = k["alpha"] + 20
                                edge = min(fx, 1 - fx, fy, 1 - fy)
                                if edge < 0.08:
                                    c = lerp(c, hl, 0.3)
                                if b is jelly_boxes[-1]:
                                    dx, dz = fx - 0.32, fy - 0.3
                                    sp = max(0.0, 1 - math.hypot(dx, dz * 1.3) / 0.28)
                                    c, a = lerp(c, hl, sp * 0.85), a + int(sp * 70)          # specular blob
                            if rng.random() < 0.035:
                                c, a = lerp(c, hl, 0.55), a + 35                            # bubbles
                            elif rng.random() < 0.05:
                                c = lerp(c, lo, 0.25)                                       # murk
                            if kind == "bog_slime" and rng.random() < 0.12:
                                c = lerp(c, (50, 40, 24), 0.5)                              # silt
                            a = max(60, min(235, a))
                        elif b.mat == "core":
                            r = abs(fx - 0.5) + abs(fy - 0.5)
                            c = lerp(hi, base, r * 1.6)
                            if r > 0.85:
                                c = lo
                        else:
                            c = lerp(hi, base, fy * 1.2) if side else hi if fname == "top" else lo
                            if rng.random() < 0.1:
                                c = lerp(c, lo, 0.4)
                        c = tuple(q + rng.uniform(-3, 3) for q in c)
                        if 0 <= x < TEX_W and 0 <= y < TEX_H:
                            img[y, x] = (*[int(max(0, min(255, q))) for q in c], a)
    return Image.fromarray(img, "RGBA")


def write_java(kind: str, root: Part):
    layer = java_layer(root, TEX_W, TEX_H)
    src = JAVA.read_text()
    tag_a, tag_b = f"// GENERATED-START {kind}", f"// GENERATED-END {kind}"
    a, b = src.index(tag_a), src.index(tag_b)
    JAVA.write_text(src[:a] + f"{tag_a} (tools/mobs/slimes.py)\n" + layer + "\n        " + src[b:])


def main():
    out = None
    if "--preview" in sys.argv:
        out = Path(sys.argv[sys.argv.index("--preview") + 1])
        out.mkdir(parents=True, exist_ok=True)
    tiles = []
    for i, kind in enumerate(KINDS):
        root = build(kind)
        rows = pack(root, TEX_W, TEX_H)
        tex = paint(root, kind, 40 + i)
        tex.save(TEXDIR / f"{kind}.png")
        write_java(kind, root)
        print(f"{kind}: uv rows {rows}/{TEX_H}")
        if out:
            # preview: the core sits at the middle of the body
            core_part = next(p for p in root.children if p.name == "core")
            core_part.pivot = (2.0, 16.0, -1.0)
            tiles.append(render(root, tex, {}, view=(35, 22), size=(360, 320), scale=11.0,
                                center=np.array([0, 15, 0], float)))
            core_part.pivot = (0, 0, 0)
    if out:
        sheet = Image.new("RGB", (360 * len(tiles), 320))
        for i, t in enumerate(tiles):
            sheet.paste(t, (i * 360, 0))
        sheet.save(out / "slimes.png")


if __name__ == "__main__":
    main()
