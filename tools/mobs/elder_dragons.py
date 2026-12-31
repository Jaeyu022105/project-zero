"""The four ancient dragons (DESIGN-DOCUMENT §24g) and, in a dark skin, the dragons a Monarch raises (§13).

Run from the repo root:  python3 tools/mobs/elder_dragons.py [--preview DIR]

Built on the drake rig of wyrms.py, so WyrmModel animates them, with far more armour: stacked shoulder and chest
plates, cheek spikes, chin barbs, wing spurs, side spikes down the neck and tail, four wing fingers. Writes
client/mob/ElderRigs.java, textures/entity/wyrm/<kind>.png, <kind>_glow.png and the raised <kind>_raised*.png.

  Ashkarron   the banked fire: obsidian hide with molten seams, ram horns, a jaw like a furnace door, a slag club tail.
  Merrowgast  the drowned marsh: bronze-green, low and broad, frills, a moss beard, a paddle tail.
  Caelthrax   the storm peak: indigo slate and brass, long neck, swept crown, a lightning line down the back.
  Isvarth     the glacier: snow and steel, a crest of ice, icicle beard and a crystal tail fan.
"""
from __future__ import annotations

import sys
from concurrent.futures import ProcessPoolExecutor
from pathlib import Path

import numpy as np
from PIL import Image

sys.path.insert(0, str(Path(__file__).parent))
import wyrms as W  # noqa: E402
from mobmodel import Part, pack, java_layer, render, world_transforms, point  # noqa: E402

JAVA = W.ROOT / "src/main/java/com/projectzero/client/mob/ElderRigs.java"
HITBOX_H = 2.4
W.TEX_W, W.TEX_H = 512, 512

KINDS = {
    "ashkarron": dict(
        plan="drake", body=(18, 15, 27), neck=4, neck_w=9.2, head=(9.4, 7.4, 9), snout=9.0, tail=7, tail_w=10.0,
        arm=(17, 22), fingers=((34, 9), (32, 10), (27, 10), (20, 9)), reach=0.0, legs=1.12, spines="blades", horns="ram",
        extras=("seams", "diggers"), barb="horn", club="slag",
        pal=dict(hide=((46, 40, 44), (74, 64, 66), (22, 18, 22)), belly=((126, 52, 26), (176, 84, 40), (78, 28, 14)),
                 plate=((34, 30, 34), (70, 60, 60), (14, 12, 14)), membrane=((104, 34, 18), (156, 62, 30), (56, 16, 10)),
                 horn=((92, 78, 66), (140, 122, 102), (44, 36, 32)), claw=((34, 30, 30), (78, 68, 62), (14, 12, 12)),
                 eye=((255, 170, 40), (255, 240, 160), (90, 14, 0)), seam=((255, 130, 30), (255, 214, 110), (210, 60, 10))),
        pattern="cinder", tears=0.03),
    "merrowgast": dict(
        plan="drake", body=(21, 13, 29), neck=3, neck_w=9.6, head=(10.4, 6.4, 9), snout=9.6, tail=7, tail_w=11.0,
        arm=(16, 20), fingers=((32, 9), (30, 11), (25, 11), (19, 9)), reach=0.0, legs=0.98, spines="ridge", horns="stubs",
        extras=("frills", "paddle", "webs", "diggers"), barb="moss", club=None,
        pal=dict(hide=((86, 84, 48), (122, 116, 66), (46, 46, 26)), belly=((176, 158, 108), (206, 190, 140), (126, 108, 70)),
                 plate=((112, 82, 40), (158, 122, 62), (66, 46, 22)), membrane=((70, 92, 68), (102, 128, 92), (38, 54, 40)),
                 horn=((136, 118, 84), (178, 158, 116), (82, 68, 46)), claw=((70, 62, 44), (112, 100, 72), (36, 32, 22)),
                 eye=((190, 240, 70), (240, 255, 170), (40, 60, 4)), frill=((60, 128, 92), (104, 180, 128), (30, 76, 54)),
                 moss=((70, 104, 40), (104, 140, 58), (40, 62, 22))),
        pattern="mottle", tears=0.05),
    "caelthrax": dict(
        plan="drake", body=(16, 14, 27), neck=4, neck_w=8.0, head=(8.0, 6.2, 9), snout=9.4, tail=8, tail_w=8.6,
        arm=(18, 24), fingers=((38, 8), (35, 9), (30, 9), (22, 8)), reach=0.0, legs=1.16, spines="blades", horns="crown",
        extras=(), barb="horn", club=None,
        pal=dict(hide=((62, 66, 96), (92, 98, 134), (34, 36, 58)), belly=((150, 144, 150), (186, 180, 184), (104, 98, 108)),
                 plate=((146, 112, 56), (194, 156, 86), (92, 66, 30)), membrane=((58, 74, 124), (92, 114, 170), (32, 40, 76)),
                 horn=((184, 152, 90), (228, 200, 138), (120, 92, 48)), claw=((150, 122, 68), (200, 172, 110), (92, 70, 36)),
                 eye=((150, 230, 255), (235, 255, 255), (10, 50, 100)), arc=((110, 220, 255), (210, 248, 255), (50, 130, 220))),
        pattern="scale", tears=0.02),
    "isvarth": dict(
        plan="drake", body=(18, 14, 27), neck=4, neck_w=8.8, head=(8.8, 6.8, 9), snout=9.0, tail=7, tail_w=9.4,
        arm=(17, 22), fingers=((35, 9), (32, 10), (27, 10), (20, 9)), reach=0.0, legs=1.12, spines="crystal", horns="crystal",
        extras=("tailfan",), barb="crystal", club=None,
        pal=dict(hide=((198, 208, 220), (234, 240, 248), (138, 152, 174)), belly=((112, 136, 164), (146, 170, 194), (74, 94, 122)),
                 plate=((92, 114, 146), (130, 154, 184), (54, 70, 98)), membrane=((110, 140, 176), (156, 186, 214), (68, 92, 124)),
                 horn=((150, 216, 240), (216, 248, 255), (84, 150, 190)), claw=((64, 80, 100), (104, 122, 144), (32, 42, 56)),
                 eye=((130, 236, 255), (230, 255, 255), (6, 50, 90))),
        pattern="frost", tears=0.0),
}


def find(root, name):
    return next((p for p in root.walk() if p.name == name), None)


def spike(parent, tag, pivot, rot, length, w, mat, m=False):
    p = parent.add(Part(tag, pivot, rot))
    p.box(mat, -w / 2, -w / 2, 0, w, w, length * 0.6, m)
    p.box("horntip" if mat == "horn" else mat, -w * 0.3, -w * 0.3, length * 0.58, w * 0.6, w * 0.6, length * 0.42, m)
    return p


def armour(root, c):
    """What eight hundred years do to a drake."""
    bw, bh, bd = c["body"]
    body, hips, head = find(root, "body"), find(root, "hips"), find(root, "head")
    hw, hh, hd = c["head"]
    sl, top, front, barb = c["snout"], -bh / 2 - 1, -bd + 6, c["barb"]
    # chest: overlapping plates from the throat to the belly
    for k in range(4):
        body.box("belly", -bw * 0.3 + k * 0.5, bh / 2 - 5.2 + k * 1.7, front - 0.7 + k * 1.5, bw * 0.6 - k, 2.6, 1.5)
    for side, s in (("left", 1), ("right", -1)):
        m = side == "right"
        # shoulder plates stacked like roof tiles, each with a studded rim
        for k in range(3):
            p = body.add(Part(f"{side}_pauldron_{k}", (s * (bw / 2 - 0.6 + k * 0.5), top + 3.0 + k * 2.6, front + 4.2 + k * 0.5), (0, 0, s * (0.35 - k * 0.12))))
            p.box("plate", -1.2, -0.8, -3.8, 2.4, 3.4, 7.6, m)
            p.box("horn", (0.6 if s > 0 else -1.6), 1.6, -3.0, 1.0, 1.0, 1.4, m)
            p.box("horn", (0.6 if s > 0 else -1.6), 1.6, 1.4, 1.0, 1.0, 1.4, m)
        # ribs showing under the hide
        for k in range(4):
            body.box("hide", s * (bw / 2 + 0.2) - 0.45, top + 5.0, front + 10 + k * 3.0, 0.9, bh - 7.5, 1.3, m)
        # thigh and hip plates
        th = find(root, f"{side}_thigh")
        for k in range(2):
            th.box("plate", (2.6 if s > 0 else -3.8), -1.6 + k * 3.4, -2.4, 1.2, 3.0, 4.8 - k, m)
        spike(find(root, f"{side}_shin"), f"{side}_heel_spur", (0, 0.2, 1.8), (-0.5, 0, 0), 4.0, 1.5, "horn", m)
        spike(find(root, f"{side}_front_shin"), f"{side}_elbow_spur", (0, 0.2, 1.8), (0.5, 0, 0), 5.0, 1.7, "horn", m)
        # a spur on each wing elbow and wrist
        spike(find(root, f"{side}_wing_forearm"), f"{side}_wing_spur", (0, -0.6, -1.0), (2.6, s * 0.3, 0), 5.5, 1.7, "horn", m)
        # cheeks: a fan of three spikes pointing back, and a row of teeth that never fit in the mouth
        for k in range(3):
            spike(head, f"{side}_cheek_{k}", (s * (hw / 2), -hh * 0.2 + k * hh * 0.26, -1.4), (0.1 - k * 0.22, s * (0.5 + 0.1 * k), 0), 5.2 - k, 1.4, "horn", m)
        spike(head, f"{side}_brow", (s * hw * 0.36, -hh * 0.6 - 0.6, -hd + 1.6), (0.75, s * 0.2, 0), 3.6, 1.3, "horn", m)
        for k in range(3):
            head.box("tooth", s * hw * 0.33 - 0.5 + (0.1 if s > 0 else -0.1), hh * 0.22, -hd - sl + 0.6 + k * 2.6, 1.0, 2.5 - k * 0.5, 1.0, m)
        # side spikes down the neck and the tail
        for i in range(1, c["neck"] + 1):
            nk = find(root, f"neck{i}")
            spike(nk, f"{side}_neck{i}_side", (s * (c["neck_w"] / 2 - i * 0.3), 0.2, -4.0), (0.1, s * 0.8, 0), 4.0 - i * 0.3, 1.3, "horn" if barb != "crystal" else "crystal", m)
        for i in range(1, c["tail"] - 1):
            tl = find(root, f"tail{i}")
            w = max(1.6, c["tail_w"] * (1 - (i - 1) / c["tail"]))
            spike(tl, f"{side}_tail{i}_side", (s * w / 2 * 0.9, 0, 2.0), (0, s * 0.75, 0), 4.6 - i * 0.45, 1.5 - i * 0.12, "horn" if barb != "crystal" else "crystal", m)
    # neck: a crest of plates between the dorsal spikes
    for i in range(1, c["neck"] + 1):
        w = c["neck_w"] - (i - 1) * 0.6
        find(root, f"neck{i}").box("plate", -w * 0.3, -w / 2 - 0.9, -5.8, w * 0.6, 1.2, 3.4)
        for k in range(2):
            find(root, f"neck{i}").box("belly", -w * 0.36, w / 2 - 0.2, -6.4 + k * 3.4, w * 0.72, 1.3, 2.6)
    # the beard
    jaw = find(root, "jaw")
    for k, (x, z, ln) in enumerate(((0, -sl * 0.7, 4.2), (-1.8, -sl * 0.35, 3.4), (1.8, -sl * 0.35, 3.4), (0, -1.0, 3.0))):
        b = jaw.add(Part(f"beard_{k}", (x, 1.6, z), (0.45, 0, 0)))
        b.box(barb, -0.6, 0, -0.6, 1.2, ln * 0.6, 1.2)
        b.box("horntip" if barb == "horn" else barb, -0.35, ln * 0.55, -0.35, 0.7, ln * 0.45, 0.7)
    # nostril horn
    spike(head, "nose_horn", (0, -hh * 0.42, -hd - sl + 0.6), (1.0, 0, 0), 3.4, 1.5, "horn" if barb != "crystal" else "crystal")
    if c["club"] == "slag":
        end = find(root, "tail_tip")
        end.box("plate", -3.0, -2.4, 3.0, 6.0, 4.8, 5.4)
        end.box("plate", -3.8, -1.4, 4.0, 7.6, 2.8, 3.4)
        end.box("belly", -1.8, -3.0, 4.2, 3.6, 6.0, 3.0)


RAISED = dict(hide=((30, 27, 44), (52, 46, 74), (14, 12, 22)), belly=((56, 44, 92), (84, 68, 130), (30, 24, 54)), plate=((22, 20, 34), (46, 40, 66), (10, 9, 16)),
              membrane=((44, 32, 82), (74, 56, 126), (22, 16, 44)), horn=((70, 62, 96), (112, 102, 146), (34, 30, 50)), claw=((40, 36, 58), (80, 72, 108), (18, 16, 28)),
              eye=((176, 130, 255), (240, 220, 255), (50, 20, 110)), seam=((130, 80, 255), (200, 166, 255), (70, 36, 170)), arc=((150, 104, 255), (214, 190, 255), (80, 44, 190)),
              frill=((66, 48, 120), (104, 80, 170), (34, 24, 64)), moss=((50, 40, 84), (78, 64, 122), (26, 20, 46)), crystal=((120, 90, 220), (200, 176, 255), (66, 46, 140)))

HEADER = '''package com.projectzero.client.mob;

import com.projectzero.ProjectZero;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** GENERATED by tools/mobs/elder_dragons.py: do not edit by hand. The ancient dragons (DESIGN-DOCUMENT §24g) on {@link WyrmModel}'s drake rig. */
public final class ElderRigs {
    private ElderRigs() {}

'''


def floats(xs):
    return "new float[]{" + ", ".join(f"{x}F" for x in xs) + "}"


def strings(xs):
    return "new String[]{" + ", ".join(f'"{x}"' for x in xs) + "}"


def build(i, kid, prev):
    """One dragon: writes its textures and gives back its Java."""
    c = KINDS[kid]
    root, panels = W.build_winged(c)
    W.ground_shift(root, c)
    armour(root, c)
    rows = pack(root, W.TEX_W, W.TEX_H)
    top = point(world_transforms(root, {}), "body", (0, -c["body"][1] / 2 - 1, 0))[1]
    scale = round(HITBOX_H * 16 * 0.85 / (W.GROUND - top), 3)
    fold, ffold, err = W.fit_fold(root, c)
    print(kid, "uv rows", rows, "boxes", sum(len(p.boxes) for p in root.walk()), "scale", scale, "fold err", round(err, 2), flush=True)
    for skin, pal, pattern in (("", c["pal"], c["pattern"]), ("_raised", RAISED, "cinder")):
        tex, glow = W.paint(root, pal, pattern, 300 + i, c["tears"])
        tex.save(W.TEXDIR / f"{kid}{skin}.png")
        glow.save(W.TEXDIR / f"{kid}{skin}_glow.png")
        if prev:
            prev.mkdir(parents=True, exist_ok=True)
            fp = W.fold_pose(fold, len(c["fingers"]), ffold)
            for side in ("left", "right"):
                for pn, _, _ in panels:
                    fp[f"{side}_{pn}"] = {"scale": (1, 1, 1 - W.FOLDED_SHRINK)}
            sheet = Image.new("RGB", (1400, 640))
            for k, (pose, view, zoom) in enumerate(((fp, (35, 14), 7.4), ({}, (28, 36), 4.4))):
                sheet.paste(render(root, tex, pose, view=view, size=(700, 640), scale=zoom, ground=k == 0, center=np.array([0, 6, 0], float)), (k * 700, 0))
            sheet.save(prev / f"{kid}{skin}.png")
    return (f'    public static final WyrmRigs.Rig {kid.upper()} = new WyrmRigs.Rig("{kid}", new ModelLayerLocation(ProjectZero.id("{kid}"), "main"), {scale}F, true, {c["neck"]}, {c["tail"]}, {len(c["fingers"])},\n'
            f'            {floats(fold)},\n            {floats(ffold)},\n            {strings(p for p, _, _ in panels)},\n            {floats(o for _, o, _ in panels)},\n'
            f'            {strings(w for _, _, w in panels)}, new float[0], new float[0]);\n\n'
            f"    public static LayerDefinition create{kid.capitalize()}() {{\n{java_layer(root, W.TEX_W, W.TEX_H)}\n    }}\n\n")


def main():
    prev = Path(sys.argv[sys.argv.index("--preview") + 1]) if "--preview" in sys.argv else None
    with ProcessPoolExecutor() as pool:
        parts = list(pool.map(build, range(len(KINDS)), KINDS, [prev] * len(KINDS)))
    JAVA.write_text(HEADER + "".join(parts) + "}\n", encoding="utf-8")
    print("wrote", JAVA)


if __name__ == "__main__":
    main()
