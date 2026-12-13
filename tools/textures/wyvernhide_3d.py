"""Wyvernhide armour as a real 3D model: the jointed armour boxes plus horns, plates and spurs.

Run from the repo root (after tools/textures/wyvernhide_armor.py, whose 64x32 layers it builds on):
    python tools/textures/wyvernhide_3d.py [--preview out.png]

Owner 2026-12-13: "armor should also be 3D". Writes
  textures/models/armor/wyvernhide_3d_outer.png   128x64: helm, cuirass, boots (layer 1 + extras)
  textures/models/armor/wyvernhide_3d_inner.png   128x64: greaves (layer 2 + extras)
  src/main/java/com/projectzero/client/armor/WyvernhideArmorModel.java   (generated, do not hand edit)

Our own design, taken from our young wyvern: swept-back horns and a crown ridge on the helm, a jutting brow,
two-tier scale pauldrons with a horn spur, a belly-plate breastplate and spine spikes on the cuirass, finned
bracers on the forearms, hinged tassets and knee guards on the greaves, shin plates, a toe claw and a heel
spur on the boots. Extras hang off the same jointed limbs as the armour, so they bend at elbows and knees.
"""
from __future__ import annotations

import math
import random
import sys
from pathlib import Path

from PIL import Image

sys.path.insert(0, str(Path(__file__).parent))
import wyvernhide_armor as wa  # noqa: E402

ARMOR = Path("src/main/resources/assets/projectzero/textures/models/armor")
JAVA = Path("src/main/java/com/projectzero/client/armor/WyvernhideArmorModel.java")
TW, TH = 128, 64

# extras: (parent, name, slot, pivot, rot, [(mat, x, y, z, w, h, d, mirror)], children)
# parent is a vanilla part name or "<limb>.lower"; slot is the armour piece that shows it.


def E(parent, name, slot, pivot, rot, boxes, children=()):
    return dict(parent=parent, name=name, slot=slot, pivot=pivot, rot=rot, boxes=boxes, children=list(children))


def horn(side):
    s = 1 if side == "left" else -1
    tip = E(None, f"horn_{side}_tip", "HEAD", (0, 0, 3.6), (0.55, 0, 0), [("horn", -0.5, -0.5, 0, 1, 1, 3.2, False)])
    mid = E(None, f"horn_{side}_mid", "HEAD", (0, 0, 3.8), (0.45, 0, 0), [("horn", -0.75, -0.75, 0, 1.5, 1.5, 4, False)], [tip])
    return E("head", f"horn_{side}", "HEAD", (s * 4.6, -7.2, -0.5), (0.35, s * 0.35, 0),
             [("horn", -1, -1, 0, 2, 2, 4, False)], [mid])


def pauldron(side):
    s = 1 if side == "left" else -1
    x0 = -0.9 if s > 0 else -4.6
    spur = E(None, f"spur_{side}", "CHEST", (x0 + 2.75 + s * 0.8, -3.6, 0), (0, 0, s * 0.45),
             [("horn", -0.5, -2.6, -0.5, 1, 2.6, 1, False)])
    return E(f"{side}_arm", f"pauldron_{side}", "CHEST", (0, 0, 0), (0, 0, 0),
             [("scale", x0, -3.8, -3.3, 5.5, 2.2, 6.6, s > 0),
              ("scale", (3.4 if s > 0 else -4.8), -1.7, -3.0, 1.4, 3.2, 6.0, s > 0),
              ("leather", x0 + 0.2, -1.7, -3.1, 5.1, 0.6, 6.2, s > 0)], [spur])


def bracer(side):
    s = 1 if side == "left" else -1
    x = 3.2 if s > 0 else -4.4
    return E(f"{side}_arm.lower", f"bracer_{side}", "CHEST", (0, 0, 0), (0, 0, 0),
             [("scale", -3.3, 1.5, -3.3, 6.6, 3.4, 6.6, s > 0),
              ("horn", x, 0.6, -0.6, 1.2, 4.6, 1.2, False)])


def tasset(side):
    s = 1 if side == "left" else -1
    return E("body", f"tasset_{side}", "LEGS", (s * 2.0, 10.6, -2.7), (0, 0, 0),
             [("scale", -1.8, 0, -0.4, 3.6, 4.2, 0.8, s > 0), ("leather", -1.9, 0, -0.5, 3.8, 0.7, 1.0, s > 0)])


def leg_parts(side):
    s = 1 if side == "left" else -1
    out = [
        E(f"{side}_leg", f"thigh_{side}", "LEGS", (0, 0, 0), (0, 0, 0), [("belly", -2.0, 0.8, -3.1, 4.0, 4.0, 0.7, s > 0)]),
        E(f"{side}_leg.lower", f"knee_{side}", "LEGS", (0, 0, 0), (0, 0, 0),
          [("scale", -2.3, -1.4, -3.3, 4.6, 2.6, 1.1, s > 0), ("horn", -0.5, -0.8, -3.9, 1, 1, 0.7, False)]),
        E(f"{side}_leg.lower", f"shin_{side}", "FEET", (0, 0, 0), (0, 0, 0),
          [("belly", -1.8, 1.4, -3.4, 3.6, 3.2, 0.7, s > 0), ("horn", -0.6, 5.8, -4.6, 1.2, 0.9, 1.5, False)]),
        E(f"{side}_leg.lower", f"heel_{side}", "FEET", (0, 4.4, 3.1), (-0.6, 0, 0),
          [("horn", -0.5, -0.5, 0, 1, 1, 2.0, False)]),
    ]
    return out


EXTRAS = [
    horn("left"), horn("right"),
    E("head", "crest", "HEAD", (0, -9.2, 0), (0, 0, 0),
      [("horn", -0.5, -1.6, -2.5, 1, 1.6, 1, False), ("horn", -0.5, -2.2, -0.5, 1, 2.2, 1, False),
       ("horn", -0.5, -1.4, 1.5, 1, 1.4, 1, False)]),
    E("head", "brow", "HEAD", (0, 0, 0), (0, 0, 0),
      [("scale", -4.6, -7.4, -5.7, 9.2, 1.3, 1.4, False), ("ember", -1, -7.0, -5.9, 2, 0.6, 0.3, False)]),
    E("body", "breastplate", "CHEST", (0, 0, 0), (0, 0, 0),
      [("belly", -3.4, 1.0, -3.4, 6.8, 6.6, 0.8, False), ("ember", -0.5, 2.0, -3.6, 1, 1, 0.3, False)]),
    E("body", "collar", "CHEST", (0, 0, 0), (0, 0, 0), [("scale", -5.3, -1.5, -3.5, 10.6, 1.8, 7.0, False)]),
    E("body", "spine", "CHEST", (0, 0, 0), (0, 0, 0),
      [("horn", -0.5, 1.2, 3.0, 1, 1.4, 1.6, False), ("horn", -0.5, 4.2, 3.0, 1, 1.4, 1.4, False),
       ("horn", -0.5, 7.2, 3.0, 1, 1.2, 1.1, False)]),
    pauldron("left"), pauldron("right"), bracer("left"), bracer("right"),
    tasset("left"), tasset("right"),
    *leg_parts("left"), *leg_parts("right"),
]


# ---------------------------------------------------------------- UV packing and painting

def walk(parts):
    for p in parts:
        yield p
        yield from walk(p["children"])


def uv_size(b):
    w, h, d = (math.ceil(v - 1e-6) for v in b[4:7])
    return 2 * (w + d), d + h


def pack():
    """Shelves in the free space: x 64-128 over the whole height, then x 0-64 below row 32."""
    regions = [(64, 0, 128, 64), (0, 32, 64, 64)]
    ri, x, y, shelf = 0, 64, 0, 0
    placed = {}
    boxes = [(p["name"], i, b) for p in walk(EXTRAS) for i, b in enumerate(p["boxes"])]
    boxes.sort(key=lambda t: -uv_size(t[2])[1])
    for name, i, b in boxes:
        bw, bh = uv_size(b)
        while True:
            x0, y0, x1, y1 = regions[ri]
            if x + bw > x1:
                x, y, shelf = x0, y + shelf + 1, 0
            if y + bh <= y1:
                break
            ri += 1
            if ri >= len(regions):
                raise SystemExit("extras do not fit on the sheet")
            x, y, shelf = regions[ri][0], regions[ri][1], 0
        placed[(name, i)] = (x, y)
        x += bw + 1
        shelf = max(shelf, bh)
    return placed


def paint_box(img, mat, u, v, b, rng):
    w, h, d = (math.ceil(t - 1e-6) for t in b[4:7])
    F = wa.faces(u, v, w, h, d)
    for fname, (x0, y0, fw, fh) in F.items():
        if fw <= 0 or fh <= 0:
            continue
        if mat == "scale":
            wa.scales(img, x0, y0, fw, fh, rng, fname != "bottom")
            if fname in ("front", "left", "right", "back") and fh >= 2:
                wa.hline(img, x0, x0 + fw, y0 + fh - 1, wa.LEATHER, 1)
        elif mat == "belly":
            wa.plates(img, x0, y0, fw, fh)
        elif mat == "leather":
            for yy in range(y0, y0 + fh):
                for xx in range(x0, x0 + fw):
                    k = 2 if (xx + yy) % 4 else 3
                    img.putpixel((xx, yy), wa.LEATHER[k] + (255,))
        elif mat == "horn":
            for yy in range(y0, y0 + fh):
                for xx in range(x0, x0 + fw):
                    t = (xx - x0) / max(1, fw - 1) if fname in ("top", "bottom") else (yy - y0) / max(1, fh - 1)
                    k = 3 - int(t * 2.9) if fname != "bottom" else 1
                    k += -1 if rng.random() < 0.12 else 0
                    img.putpixel((xx, yy), wa.HORN[max(0, min(4, k))] + (255,))
        elif mat == "ember":
            for yy in range(y0, y0 + fh):
                for xx in range(x0, x0 + fw):
                    img.putpixel((xx, yy), (wa.EMBER if (xx + yy) % 3 else (255, 176, 80)) + (255,))


def sheets(placed):
    out = {}
    for which, src in (("outer", "wyvernhide_layer_1.png"), ("inner", "wyvernhide_layer_2.png")):
        img = Image.new("RGBA", (TW, TH), (0, 0, 0, 0))
        img.alpha_composite(Image.open(ARMOR / src).convert("RGBA"), (0, 0))
        rng = random.Random(23)
        for p in walk(EXTRAS):
            for i, b in enumerate(p["boxes"]):
                u, v = placed[(p["name"], i)]
                paint_box(img, b[0], u, v, b, rng)
        out[which] = img
    return out


# ---------------------------------------------------------------- Java

def f(v):
    s = f"{v:.3f}".rstrip("0").rstrip(".")
    return ("0" if s in ("-0", "") else s) + "F"


def java(placed):
    lines = []

    def emit(p, parent_var, depth):
        var = "e_" + p["name"]
        cubes = "CubeListBuilder.create()"
        for i, b in enumerate(p["boxes"]):
            u, v = placed[(p["name"], i)]
            cubes += (f"\n                .texOffs({u}, {v}).mirror({'true' if b[7] else 'false'})"
                      f".addBox({f(b[1])}, {f(b[2])}, {f(b[3])}, {f(b[4])}, {f(b[5])}, {f(b[6])})")
        px, py, pz = p["pivot"]
        rx, ry, rz = p["rot"]
        decl = f"PartDefinition {var} = " if p["children"] else ""
        lines.append(f"        {decl}{parent_var}.addOrReplaceChild(\"{p['name']}\", {cubes},\n"
                     f"                PartPose.offsetAndRotation({f(px)}, {f(py)}, {f(pz)}, {f(rx)}, {f(ry)}, {f(rz)}));")
        for c in p["children"]:
            emit(c, var, depth + 1)

    for p in EXTRAS:
        parent = p["parent"]
        if parent.endswith(".lower"):
            pv = f"root.getChild(\"{parent[:-6]}\").getChild(\"lower\")"
        else:
            pv = f"root.getChild(\"{parent}\")"
        emit(p, pv, 0)
    return "\n".join(lines)


def tops():
    """name -> (java path to the part, slot) for each top-level extra."""
    out = []
    for p in EXTRAS:
        parent = p["parent"]
        if parent.endswith(".lower"):
            path = f"Joints.lower({camel(parent[:-6])}).getChild(\"{p['name']}\")"
        else:
            path = f"{camel(parent)}.getChild(\"{p['name']}\")"
        out.append((p["name"], path, p["slot"]))
    return out


def camel(part):
    return {"head": "head", "body": "body", "left_arm": "leftArm", "right_arm": "rightArm",
            "left_leg": "leftLeg", "right_leg": "rightLeg"}[part]


TEMPLATE = '''package com.projectzero.client.armor;

import com.projectzero.ProjectZero;
import com.projectzero.client.anim.Joints;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;

/**
 * GENERATED by tools/textures/wyvernhide_3d.py: edit the tool, not this file.
 *
 * Wyvernhide armour in 3D (owner 2026-12-13: "armor should also be 3D"): the jointed armour boxes of
 * {@link Joints#armorMesh} with horns, scale pauldrons, a breastplate, spine spikes, finned bracers, hinged
 * tassets, knee guards, shin plates, a toe claw and heel spurs hung off the same limbs, so everything bends
 * at the elbows and knees. One model per armour layer (outer: helm, cuirass, boots; inner: greaves), each on
 * a 128x64 sheet whose top-left 64x32 is the flat Wyvernhide layer.
 */
public class WyvernhideArmorModel extends HumanoidModel<LivingEntity> {
    public static final ModelLayerLocation OUTER = new ModelLayerLocation(ProjectZero.id("wyvernhide_3d"), "outer");
    public static final ModelLayerLocation INNER = new ModelLayerLocation(ProjectZero.id("wyvernhide_3d"), "inner");

    private final ModelPart[] extras;
    private final EquipmentSlot[] extraSlots;
    private final ModelPart tassetLeft, tassetRight;

    public WyvernhideArmorModel(ModelPart root) {
        super(root);
        extras = new ModelPart[] {
%PARTS%
        };
        extraSlots = new EquipmentSlot[] {
%SLOTS%
        };
        tassetLeft = body.getChild("tasset_left");
        tassetRight = body.getChild("tasset_right");
    }

    public static LayerDefinition create(boolean inner) {
        MeshDefinition mesh = Joints.armorMesh(inner ? Joints.INNER : Joints.OUTER, inner);
        PartDefinition root = mesh.getRoot();
%EXTRAS%
        return LayerDefinition.create(mesh, 128, 64);
    }

    /** Shows the parts the piece in {@code slot} covers, like the vanilla armour layer, plus its extras. */
    public void prepare(EquipmentSlot slot) {
        setAllVisible(false);
        switch (slot) {
            case HEAD -> head.visible = true;
            case CHEST -> body.visible = rightArm.visible = leftArm.visible = true;
            case LEGS -> body.visible = rightLeg.visible = leftLeg.visible = true;
            case FEET -> rightLeg.visible = leftLeg.visible = true;
            default -> {}
        }
        hat.visible = false;
        for (int i = 0; i < extras.length; i++) extras[i].visible = extraSlots[i] == slot;
        // Tassets hang from the belt and swing forward with the leg that steps under them.
        tassetLeft.xRot = Math.min(0F, leftLeg.xRot) * 0.9F;
        tassetRight.xRot = Math.min(0F, rightLeg.xRot) * 0.9F;
        if (crouching) tassetLeft.xRot = tassetRight.xRot = -0.35F;
    }
}
'''


def write_java(placed):
    parts = ",\n".join(f"                {path}" for _, path, _ in tops())
    slots = ",\n".join(f"                EquipmentSlot.{slot}" for _, _, slot in tops())
    src = TEMPLATE.replace("%PARTS%", parts).replace("%SLOTS%", slots).replace("%EXTRAS%", java(placed))
    JAVA.parent.mkdir(parents=True, exist_ok=True)
    JAVA.write_text(src, encoding="utf-8", newline="\n")


def main():
    placed = pack()
    sh = sheets(placed)
    sh["outer"].save(ARMOR / "wyvernhide_3d_outer.png")
    sh["inner"].save(ARMOR / "wyvernhide_3d_inner.png")
    write_java(placed)
    print(f"wrote wyvernhide_3d_outer/inner.png and {JAVA.name} ({sum(len(p['boxes']) for p in walk(EXTRAS))} extra boxes)")


if __name__ == "__main__":
    main()
