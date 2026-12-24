"""Skyridge Colossus: 3D model and textures (DESIGN-DOCUMENT §25b).

Run from repo root: python tools/mobs/skyridge_colossus.py

Original ~19.5-block mountain titan (not a scaled human golem): ridge-backed basalt and granite body
crowned with terraced alpine moss plateaus and jagged back crags, overhanging cliff-brow shielding
three vertical glowing ice-cyan rune slits, pillar-trunk legs with stepped knee buttresses, and
colossal slab-hands carrying glowing fracture sigils.
Texture polished by Claude 2026-12-12 (kin.paint).
"""
from __future__ import annotations

import math
import random
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent))
import anatomy as A  # noqa: E402
from anatomy import kid, lock, rock  # noqa: E402
from mobmodel import Part, pack, java_layer  # noqa: E402

TEX_W, TEX_H = 512, 512
ROOT = Path(__file__).resolve().parents[2]
JAVA = ROOT / "src/main/java/com/projectzero/client/mob/SkyridgeColossusModel.java"
TEX = ROOT / "src/main/resources/assets/projectzero/textures/entity/skyridge_colossus.png"
GLOW = ROOT / "src/main/resources/assets/projectzero/textures/entity/skyridge_colossus_glow.png"


def pine(p, at, h, lean=(0.0, 0.0)):
    """A wind-bent mountain pine: trunk and four skirts of needles, snow on the upper two."""
    q = kid(p, at, (lean[0], h, lean[1]))
    q.box("wood", -0.35, -h * 0.4, -0.35, 0.7, h * 0.45, 0.7)
    for i in range(4):
        w, y = h * (0.52 - 0.115 * i), -h * (0.28 + 0.19 * i)
        t = kid(q, (0, y, 0), (0, 0.5 * i, 0))
        for a, c in ((1, 0.5), (0.5, 1), (0.78, 0.78)):
            t.box("pine_dark" if i % 2 else "pine", -w * a / 2, -h * 0.17, -w * c / 2, w * a, h * 0.17, w * c)
        if i > 1:
            t.box("snow", -w * 0.3, -h * 0.2, -w * 0.3, w * 0.6, h * 0.05, w * 0.6)
    q.box("snow", -0.3, -h * 1.05, -0.3, 0.6, h * 0.16, 0.6)


def terrace(p, x, y, z, w, d, n=3, seed=1, step=1.3, snow=False):
    """Cliff ledges stacked like steps, turf on each, tufts hanging over the lip. y is the foot of the lowest."""
    rng = random.Random(seed)
    for i in range(n):
        k = i * 0.13
        dx, dz = rng.uniform(-0.5, 0.5), rng.uniform(-0.3, 0.6)
        ww, dd = w * (1 - k), d * (1 - k)
        x0, z0, y0 = x - ww / 2 + dx, z - dd / 2 + dz, y - (i + 1) * step
        rock(p, "basalt" if i % 2 else "granite", x0, y0, z0, ww, step + 0.4, dd, 0.09)
        top = "snow" if snow and i == n - 1 else "moss"
        p.box(top, x0 + ww * 0.06, y0 - 0.35, z0 + dd * 0.06, ww * 0.88, 0.5, dd * 0.88)
        A.moss_fall(p, ("moss", "moss_dark"), x0 + 0.5, x0 + ww - 0.5, y0 - 0.1, z0 - 0.1, max(3, round(ww / 2.4)), step * 1.7, seed + i, w=1.5)
    return y - n * step


def build() -> Part:
    BA, GR, LI, MO, RU = "basalt", "granite", "limestone", "moss", "rune_cyan"
    MS = (MO, "moss_dark")
    root = Part("root")

    # Ground y = 24. Base model ~64 px tall (~4.0 blocks), scaled x4.88 in renderer -> ~19.5 blocks.
    hips = root.add(Part("hips", (0.0, 2.0, 1.0), (0.0, 0.0, 0.0)))
    rock(hips, BA, -9.0, -5.0, -6.5, 18.0, 9.0, 13.0, 0.12, lay=GR, seed=1)
    A.rubble(hips, (BA, GR), (-9.0, -4.0, -6.5, 18.0, 7.0, 13.0), 22, 2, (1.8, 3.8), 1.1, ("n", "s", "w", "e"))
    for i in range(14):                                                        # a belt of pale strata, broken and shifted
        a = i * math.pi / 7
        q = kid(hips, (math.sin(a) * 9.0, -0.8 + 0.3 * (i % 3), math.cos(a) * 6.8), (0, a, 0.05 * (-1) ** i))
        rock(q, LI if i % 3 else "lime_dark", -2.0, -1.3, -0.7, 4.0, 2.4, 1.4, 0.1)
    for i, (x, l) in enumerate(((-6.0, 4.4), (-3.0, 6.0), (0.0, 7.6), (3.0, 5.6), (6.0, 4.8))):   # scree slabs hanging before the thighs
        q = kid(hips, (x, 1.8, -6.6), (0.10, 0, -x * 0.012))
        rock(q, GR if i % 2 else BA, -1.5, -0.4, -0.7, 3.0, l * 0.62, 1.3)
        rock(q, BA if i % 2 else GR, -1.1, l * 0.55, -0.55, 2.2, l * 0.45, 1.0)
        if i == 2:
            q.box(RU, -0.35, 1.0, -0.95, 0.7, 2.6, 0.5)
    A.moss_fall(hips, MS, -8.0, 8.0, -4.6, 6.6, 9, 5.6, 3, rx=-0.06, w=2.0)

    # Pillar-trunk legs with stepped knee buttresses
    for side, s in (("left", 1), ("right", -1)):
        thigh = hips.add(Part(f"{side}_thigh", (s * 6.2, 3.0, 0.0), (-0.12, 0.0, s * -0.04)))
        rock(thigh, BA, -4.2, -1.0, -4.4, 8.4, 11.0, 8.8, lay=GR, seed=10 + s)
        for i in range(9):                                                      # basalt columns round the thigh
            a = i * 0.698 + 0.2
            q = kid(thigh, (math.sin(a) * 4.1, 0.4 + (i * 5 % 3) * 0.7, math.cos(a) * 4.3), (0, a, 0))
            q.box(BA if i % 3 else GR, -1.2, 0, -0.7, 2.4, 6.6 + (i % 3) * 0.8, 1.3)
        for i in range(3):                                                      # knee buttress in three steps
            rock(thigh, GR if i % 2 == 0 else LI, -4.6 + i * 0.7, 3.6 + i * 0.9, -5.4 - i * 0.8, 9.2 - i * 1.4, 4.6 - i * 0.9, 3.0, 0.1)
        for i in range(3):
            kid(thigh, (-2.4 + i * 2.4, 3.4, -5.6), (0.1, i, 0)).box(MS[i % 2], -1.2, -0.5, -1.0, 2.4, 0.8, 2.0)
        shin = thigh.add(Part(f"{side}_shin", (0.0, 9.5, 0.4), (0.18, 0.0, 0.0)))
        rock(shin, GR, -4.4, 0.0, -4.6, 8.8, 9.0, 9.2, lay=BA, seed=14 + s)
        A.rubble(shin, (GR, BA, LI), (-4.4, 0.5, -4.6, 8.8, 6.0, 9.2), 14, 16 + s, (1.6, 3.2), 1.0, ("n", "s", "w", "e"))
        q = kid(shin, (0, 3.2, -4.9), (-0.05, 0, 0.1))                            # a glowing crack down the shin
        q.box(RU, -0.3, -2.0, -0.4, 0.6, 2.4, 0.5)
        kid(q, (0.1, 0.3, 0), (0, 0, -0.5)).box(RU, -0.28, 0, -0.4, 0.56, 2.0, 0.5)
        rock(shin, BA, -5.0, 7.4, -4.6, 10.0, 3.4, 10.0)                           # foundation foot with squared toes
        for i in range(4):
            q = kid(shin, (-3.6 + i * 2.4, 8.4, -4.2), (0.04, (i - 1.5) * -0.08, 0))
            rock(q, GR if i % 2 else BA, -1.15, -0.6 - 0.3 * (i % 2), -3.0, 2.3, 3.0 + 0.3 * (i % 2), 3.6, 0.12)
            q.box(LI, -0.7, 0.6, -3.3, 1.4, 1.2, 0.8)
            q.box(MS[i % 2], -0.9, -1.1, -1.6, 1.8, 0.7, 2.0)
        for i in range(12):
            a = i * math.pi / 6
            q = kid(shin, (math.sin(a) * 4.7, 7.2, math.cos(a) * 4.6), (0.15, a, 0))
            q.box(MS[i % 2], -1.3, -0.6, -0.6, 2.6, 1.0, 1.2)
            lock(q, MS[(i + 1) % 2], (0, 0.2, 0.5), (0.05, 0, 0), 1.3, 1.8 + i % 3 * 0.4, 0.6)

    # Ridge-backed mountain torso + terraced crag shelves + cyan heart-stone fracture
    torso = hips.add(Part("torso", (0.0, -4.5, 0.0), (0.20, 0.0, 0.0)))
    rock(torso, BA, -10.0, -11.0, -7.0, 20.0, 11.5, 14.0, 0.12, lay=GR, seed=20)
    A.rubble(torso, (BA, GR), (-10.0, -10.0, -7.0, 20.0, 9.5, 14.0), 22, 21, (2.0, 4.2), 1.2, ("w", "e", "s"))
    for r in range(3):                                                           # abdomen courses parting round the fissure
        for s in (1, -1):
            for c in range(2):
                q = kid(torso, (s * (3.6 + c * 3.7), -8.0 + r * 3.1, -7.1 + c * 0.4), (0, s * -0.12 * c, s * 0.05 * (r - 1)))
                rock(q, LI if (r + c) % 2 else GR, -1.75, -1.4, -0.9, 3.5, 2.8, 1.6, 0.1)
    for i, (x, y, w, h, rz) in enumerate(((0.0, -8.6, 1.6, 3.4, 0.15), (0.3, -5.6, 2.2, 3.4, -0.2), (-0.4, -2.6, 1.3, 3.0, 0.2), (1.1, -6.6, 0.7, 2.6, -0.8), (-1.1, -4.6, 0.7, 2.6, 0.9))):
        kid(torso, (x, y, -7.2), (0, 0, rz)).box(RU, -w / 2, -h / 2, -0.4, w, h, 0.7)         # the core fissure
    for nm, s in (("back_chain_l", 1), ("back_chain_r", -1)):                              # hanging stone tails: vertebrae on roots
        ch = torso.add(Part(nm, (s * 6.0, -2.0, 7.0), (0.15, 0.0, 0.0)))
        ch.box("wood", -0.4, 0, -0.3, 0.8, 9.0, 0.8)
        for i in range(4):
            rock(ch, BA if i % 2 else GR, -1.8 + 0.2 * i, 0.2 + i * 2.3, -1.1, 3.6 - 0.4 * i, 1.8, 2.2)
            lock(ch, MS[i % 2], (s * 1.2, 1.2 + i * 2.2, 0.6), (0.1, 0, s * -0.1), 1.0, 2.4, 0.5)

    chest = torso.add(Part("chest", (0.0, -10.5, -0.5), (0.06, 0.0, 0.0)))
    rock(chest, GR, -14.0, -14.5, -8.0, 28.0, 15.0, 16.0, 0.1, lay=BA, seed=30)
    A.rubble(chest, (GR, BA, GR, LI), (-14.0, -13.5, -8.0, 28.0, 13.5, 16.0), 34, 31, (2.4, 5.0), 1.4, ("w", "e", "s"))
    for s in (1, -1):                                                             # breastplates of layered cliff, a fault between them
        for i in range(4):
            q = kid(chest, (s * (7.2 - 0.3 * i), -11.6 + i * 2.9, -8.4), (0.08 - 0.04 * i, s * -0.08, s * (0.10 - 0.02 * i)))
            rock(q, (LI, GR, BA, "lime_dark")[i], -5.6 + 0.4 * i, -1.5, -1.3 + 0.2 * i, 11.2 - 0.8 * i, 2.8, 2.2, 0.08)
            q.box(BA if i != 2 else GR, -4.4, 0.9, -1.6 + 0.2 * i, 8.4 - i, 0.6, 1.0)
        for i in range(4):                                                        # rune marks climbing out from the heart
            q = kid(chest, (s * (3.4 + i * 1.9), -6.4 - i * 1.7, -9.6), (0, 0, s * 0.6))
            q.box(RU, -0.9, -0.25, -0.25, 1.8, 0.5, 0.5)
            q.box(RU, -0.25, -0.9, -0.25, 0.5, 1.2, 0.5)
    q = kid(chest, (0, -7.6, -8.8), (0, 0, 0.785))                                 # the heart-stone in its setting
    q.box("lime_dark", -2.8, -2.8, -0.8, 5.6, 5.6, 1.4)
    q.box(RU, -1.9, -1.9, -1.3, 3.8, 3.8, 1.2)
    q.box("rune_core", -1.0, -1.0, -1.6, 2.0, 2.0, 0.8)
    for y, l, rz in ((-12.0, 2.6, 0.1), (-3.2, 3.4, -0.12), (-0.8, 2.4, 0.2)):
        kid(chest, (0, y, -8.5), (0, 0, rz)).box(RU, -0.45, -l / 2, -0.5, 0.9, l, 0.8)
    # Terraced mountain ridge & jagged crag spires across the hunched back
    top = terrace(chest, 0.0, -14.0, 2.4, 25.0, 12.0, 3, 41, 1.7)
    for nm, x, z, rx, rz, w, h in (("ridge_spire_c", 0.0, 2.5, -0.18, 0.0, 6.4, 12.0), ("ridge_spire_l", 8.5, 1.5, -0.12, 0.28, 5.4, 9.5), ("ridge_spire_r", -8.5, 1.5, -0.12, -0.28, 5.4, 9.0)):
        sp = chest.add(Part(nm, (x, -18.0, z), (rx, 0.0, rz)))
        for i in range(4):                                                         # each peak in shrinking crags, snow on the summit
            k = 1 - 0.23 * i
            c = kid(sp, (0.4 * (-1) ** i, -h * 0.25 * i, 0), (0.05 * (-1) ** i, 0.45 * i, 0))
            rock(c, BA if i % 2 else GR, -w * k / 2, -h * 0.29, -w * k / 2, w * k, h * 0.32, w * k, 0.14)
            if i >= 2:
                c.box("snow", -w * k * 0.36, -h * 0.29 - 0.35, -w * k * 0.36, w * k * 0.72, 0.6, w * k * 0.72)
                for j in range(3):
                    lock(c, "snow", (w * k * (-0.3 + 0.3 * j), -h * 0.29, -w * k * 0.42), (0, 0, 0), 0.9, 1.4 + 0.6 * (j % 2), 0.5)
        A.shard(sp, GR, (w * 0.42, 0.5, -w * 0.3), (0.25, 0.3, 0.35), w * 0.42, h * 0.45, LI)
        A.shard(sp, BA, (-w * 0.42, 0.5, w * 0.2), (-0.2, 0.6, -0.35), w * 0.4, h * 0.5, LI)
    for x, z, h, lx, lz in ((4.4, -1.2, 5.0, 0.0, 0.05), (-4.2, -0.6, 5.8, 0.02, -0.06), (4.8, 5.6, 4.6, -0.12, 0.02), (-5.0, 5.4, 5.2, -0.1, -0.04), (-11.4, 3.8, 3.8, 0, -0.1), (11.4, 4.4, 4.2, 0, 0.1)):
        pine(chest, (x, top + 0.6 if abs(x) < 6 else -15.2, z), h, (lx, lz))
    q = kid(chest, (3.2, -17.0, 8.2), (-0.05, 0, 0))                                # a meltwater fall down the back
    for i, (w, y, l) in enumerate(((2.2, 0.0, 5.0), (1.8, 4.6, 5.0), (2.4, 9.2, 4.4))):
        q.box("water", -w / 2 + 0.3 * (i % 2), y, 0.5 - 0.1 * i, w, l, 0.6)
        q.box("snow", -w * 0.25, y + 0.4, 0.75 - 0.1 * i, w * 0.3, l * 0.6, 0.5)
    rock(chest, BA, 1.0, -17.6, 7.4, 4.6, 1.2, 2.4)

    # Overhanging cliff-brow head with split monolith crown & 3 vertical glowing cyan rune slits
    head = chest.add(Part("head", (0.0, -14.0, -7.2), (-0.24, 0.0, 0.0)))
    rock(head, BA, -5.8, -9.5, -5.2, 11.6, 10.0, 10.0, 0.12, lay=GR, seed=50)
    A.rubble(head, (BA, GR), (-5.8, -9.0, -5.2, 11.6, 8.5, 10.0), 14, 51, (1.6, 3.2), 1.0, ("w", "e", "s"))
    head.box("hollow", -4.2, -8.0, -5.7, 8.4, 6.0, 1.0)                               # the dark behind the visor
    for x, y, h in ((-2.6, -7.4, 4.4), (0.0, -7.8, 5.4), (2.6, -7.4, 4.4)):            # three vertical ice-cyan slits, no human face
        head.box(RU, x - 0.6, y, -6.0, 1.2, h, 0.7)
        head.box("rune_core", x - 0.25, y + 0.6, -6.2, 0.5, h - 1.2, 0.5)
    for x in (-4.0, -1.3, 1.3, 4.0):                                                  # stone bars between them
        q = kid(head, (x, -8.0, -5.8), (-0.06, 0, x * 0.02))
        rock(q, GR if abs(x) < 2 else BA, -0.65, 0, -0.9, 1.3, 6.4, 1.5, 0.15)
    for s in (1, -1):
        q = kid(head, (s * 3.2, -8.8, -5.2), (0.10, s * -0.14, s * -0.16))              # cliff brow in two slabs, turf on top
        rock(q, GR, -3.9, -1.6, -2.4, 7.8, 2.8, 4.6)
        rock(q, LI, -3.0, -2.5, -1.6, 6.0, 1.2, 3.6)
        q.box(MO, -2.8, -2.9, -1.2, 5.6, 0.6, 3.4)
        for i in range(4):
            lock(q, MS[i % 2], (-2.6 + i * 1.7, -2.4, -1.8), (0.05, 0, 0), 1.2, 2.0 + (i * 3 % 4) * 0.5, 0.5)
        q = kid(head, (s * 5.0, -3.4, -4.6), (0.05, s * -0.3, s * 0.10))                 # cheek pillars and a jaw of split blocks
        rock(q, GR, -1.5, -3.6, -1.5, 3.0, 6.8, 2.8)
        q.box(LI, -1.0, 1.2, -1.8, 2.0, 1.2, 0.8)
        q = kid(head, (s * 2.4, -0.4, -5.2), (-0.10, s * -0.14, s * -0.10))
        rock(q, BA, -2.4, -1.2, -1.6, 4.8, 3.2, 3.0)
        for i in range(3):
            q.box(LI, -1.9 + i * 1.4, -1.9, -1.5, 1.1, 1.1 - 0.2 * (i % 2), 1.0)          # teeth of limestone
        for i in range(2):                                                             # crown horns of rock either side
            A.shard(head, GR if i else BA, (s * (4.0 + i * 1.5), -8.8, -1.4 + i * 2.6), (-0.15 - 0.2 * i, 0.4, s * (0.22 + 0.2 * i)), 2.8 - 0.5 * i, 6.4 - i * 1.6, LI)
        for i in range(4):                                                             # ivy down the sides of the head
            lock(head, MS[i % 2], (s * 5.8, -8.4, -2.8 + i * 2.0), (0, 0, s * -0.06), 1.6, 5.0 - (i * 5 % 3), 0.8)
    terrace(head, 0.0, -9.2, 0.8, 11.0, 8.0, 2, 61, 1.1)
    A.shard(head, LI, (0, -10.4, -1.6), (-0.05, 0, 0), 3.2, 7.4, "snow")                    # central crown monolith with its own rune
    head.box(RU, -0.4, -14.4, -3.4, 0.8, 2.4, 0.5)
    pine(head, (3.0, -11.2, 2.6), 4.0, (-0.08, 0.05))
    for i in range(9):                                                                  # a beard of hanging roots and moss
        x = -4.0 + i
        lock(head, ("moss", "wood", "moss_dark")[i % 3], (x, 1.8, -4.6 + 0.35 * abs(i - 4)), (0.16, 0, -x * 0.02), 1.2, 3.4 + 2.6 * (1 - abs(i - 4) / 4) + (i % 2) * 0.8, 0.8)

    # Colossal slab-arms and glowing-palm boulder hands
    for side, s in (("left", 1), ("right", -1)):
        arm = chest.add(Part(f"{side}_arm", (s * 15.2, -11.5, -0.5), (-0.18, 0.0, s * -0.10)))
        rock(arm, BA, -4.4, -2.5, -4.6, 8.8, 15.5, 9.2, lay=GR, seed=70 + s)
        y = terrace(arm, 0, -1.6, 0, 9.8, 10.0, 3, 72 + s, 1.3)                            # shoulder ledges with a pine
        pine(arm, (s * 1.6, y + 0.5, 1.4), 4.6, (0, s * 0.06))
        for i in range(3):                                                             # hanging shoulder plates
            q = kid(arm, (s * 4.2, 0.2 + i * 2.8, 0), (0, 0, s * -0.14))
            rock(q, GR if i % 2 == 0 else LI, -1.1, -1.5, -4.6 + 0.4 * i, 2.2, 3.4, 9.2 - 0.8 * i, 0.1)
        A.rubble(arm, (BA, GR), (-4.4, 1.0, -4.6, 8.8, 10.0, 9.2), 16, 74 + s, (1.8, 3.6), 1.1, ("n", "s", "w", "e"))
        fore = arm.add(Part(f"{side}_forearm", (0.0, 13.0, 0.0), (-0.28, 0.0, 0.0)))
        A.blob(fore, BA, 0, 0.2, 0.8, 4.6)                                                # elbow
        rock(fore, GR, -4.8, 0.0, -4.8, 9.6, 15.5, 9.6, lay=BA, seed=76 + s)
        for i in range(12):                                                            # a bracer of standing limestone blocks
            a = i * math.pi / 6
            q = kid(fore, (math.sin(a) * 4.9, 7.2, math.cos(a) * 4.9), (-0.08, a, 0))
            rock(q, LI if i % 2 else "lime_dark", -1.25, -2.2 - 0.4 * (i % 3), -0.6, 2.5, 4.2 + 0.4 * (i % 3), 1.5, 0.1)
        for i in range(4):                                                             # runes round it
            a = i * math.pi / 2
            q = kid(fore, (math.sin(a) * 5.5, 7.0, math.cos(a) * 5.5), (0, a, 0.785))
            q.box(RU, -0.8, -0.8, -0.1, 1.6, 1.6, 0.5)
        A.rubble(fore, (GR, BA), (-4.8, 1.0, -4.8, 9.6, 13.0, 9.6), 14, 78 + s, (1.6, 3.4), 1.0, ("n", "s", "w", "e"))
        A.moss_fall(fore, MS, -4.0, 4.0, 10.2, 5.0, 5, 3.6, 80 + s, rx=-0.05)
        hand = fore.add(Part(f"{side}_hand", (0.0, 15.0, 0.0), (0.15, 0.0, 0.0)))
        rock(hand, BA, -5.2, -0.4, -4.6, 10.4, 5.2, 9.2)
        q = kid(hand, (0, 2.4, -4.9), (0, 0, 0.785))                                        # glowing knuckle weak-point sigil
        q.box("lime_dark", -2.4, -2.4, -0.5, 4.8, 4.8, 0.9)
        q.box(RU, -1.7, -1.7, -0.8, 3.4, 3.4, 0.7)
        q.box("rune_core", -0.8, -0.8, -1.0, 1.6, 1.6, 0.5)
        for i in range(4):
            q = kid(hand, (-3.8 + i * 2.5, 3.6, -2.6), (-0.30, 0, (i - 1.5) * -0.04))
            A.stone_finger(q, GR if i % 2 else BA, (0, 0, 0), (0, 0, 0), ((3.2, 2.4), (2.6, 2.1), (1.9, 1.8)), 0.6, LI)
        A.stone_finger(hand, GR, (s * -4.8, 1.2, -1.6), (-0.4, 0, s * 0.5), ((3.0, 2.4), (2.4, 2.0)), 0.5, LI)

    return root


KIN_PAL = {   # Claude polish 2026-12-12: kin.paint (layered basalt, granite, moss terraces) instead of flat bands
    "basalt": ("stone", (56, 60, 70), (80, 84, 96), (32, 34, 42)),
    "granite": ("stone", (110, 108, 104), (138, 136, 130), (72, 72, 70)),
    "limestone": ("marble", (182, 178, 166), (210, 206, 194), (134, 130, 120)),
    "moss": ("moss", (66, 100, 54), (96, 132, 74), (40, 62, 34)),
    "rune_cyan": ("glow", (90, 220, 255), (200, 250, 255), (40, 140, 190)),
    "rune_core": ("glow", (206, 250, 255), (255, 255, 255), (130, 226, 250)),
    "lime_dark": ("marble", (146, 142, 130), (174, 170, 158), (104, 100, 92)),
    "moss_dark": ("moss", (48, 78, 42), (72, 106, 58), (28, 48, 26)),
    "hollow": ("stone", (16, 20, 28), (28, 34, 44), (6, 8, 14)),
    "wood": ("leather", (92, 72, 52), (120, 96, 70), (58, 44, 32)),
    "pine": ("moss", (46, 84, 58), (70, 112, 78), (26, 52, 38)),
    "pine_dark": ("moss", (36, 68, 50), (56, 92, 68), (20, 42, 32)),
    "snow": ("cloth", (232, 240, 248), (252, 254, 255), (186, 204, 224)),
    "water": ("cloth", (120, 190, 226), (190, 230, 248), (70, 136, 184)),
}


def write_java(root: Part):
    layer = java_layer(root, TEX_W, TEX_H)
    src = JAVA.read_text(encoding="utf-8")
    a = src.index("// GENERATED-START")
    b = src.index("// GENERATED-END")
    src = src[:a] + "// GENERATED-START (tools/mobs/skyridge_colossus.py)\n" + layer + "\n        " + src[b:]
    JAVA.write_text(src, encoding="utf-8")


def main():
    root = build()
    used = pack(root, TEX_W, TEX_H)
    print(f"skyridge_colossus uv rows used: {used}/{TEX_H}")
    import kin
    tex, glow = kin.paint(root, KIN_PAL, TEX_W, TEX_H, 1902)
    TEX.parent.mkdir(parents=True, exist_ok=True)
    tex.save(TEX)
    glow.save(GLOW)
    write_java(root)


if __name__ == "__main__":
    main()
