"""How each kind of weapon is carried and held ready between attacks (DESIGN-DOCUMENT.md §26a "stances").

Jaime 2026-12-23: "maybe implement better combat mod and epic fight mod for fighting animations and mastery
unlocks". The idea taken from there is only that a weapon should already look like itself before it swings; every
pose here is our own. One key per pose, same conventions and solvers as mastery_poses.py. *_REST is the easy carry
while nothing is going on (main arm only, the other arm keeps swinging as you walk); *_READY is the guard for a few
seconds around a fight.

Writes the whole of client/anim/StancePoses.java.

Run:  python3 tools/anim/stance_poses.py [sheet_dir]
"""
from __future__ import annotations

import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import mastery_poses as mp  # noqa: E402
import souls_poses as sp  # noqa: E402
from mastery_poses import P  # noqa: E402
from weapon_poses import FENCE, FWD, GUARD  # noqa: E402

HANG = (-0.05, 0.0, -0.05)
NONE = (0, 0, 0, 0, 0, 0)


def S(r, l, body=0.0, pitch=0.0, legs=(0.0, 0.0), j=(0.3, 0.15, 0.0), **k):
    return [P(0.5, r, l, body, 0.0, pitch, legs, NONE, j, **k)]


POSES = {
    # One-handed swords: point low and a little out; then a middle guard with the free hand up.
    "SWORD_REST": S((0.05, 0.05, 0.12), HANG, 0.08, j=(0.18, 0.15, 0.0), wrist=0.75),
    "SWORD_READY": S((-0.75, 0.10, 0.10), (-0.75, -0.40, -0.10), 0.38, 0.06, (0.30, -0.30), (0.80, 1.10, 0.32), aim=(-0.15, 0.60, 0.80)),
    # Katana: trailed low behind the hip; then both hands on the hilt, point at the throat.
    "KATANA_REST": S((0.32, 0.10, 0.16), HANG, 0.12, j=(0.10, 0.15, 0.0), wrist=0.80),
    "KATANA_READY": S((-0.75, -0.30, 0.0), (-0.8, 0.2, 0.0), 0.22, 0.05, (0.32, -0.32), (0.55, 0.9, 0.30), aim=(-0.05, 0.42, 0.90)),
    # Rapier: point to the ground beside the boot; then side-on, arm out along the line, off hand raised.
    "RAPIER_REST": S((-0.12, 0.05, 0.16), HANG, 0.15, j=(0.12, 0.15, 0.0), wrist=0.85),
    "RAPIER_READY": S((-1.05, 0.10, 0.05), (FENCE[0] + 0.35, FENCE[1], FENCE[2]), 0.72, 0.02, (0.34, -0.42), (0.45, 1.25, 0.35), wrist=1.0, aim=(-0.05, 0.18, 0.98)),
    # Dagger: loose at the thigh; then low and crouched, blade by the cheek, free hand feeling for the opening.
    "DAGGER_REST": S((0.05, 0.05, 0.14), HANG, 0.06, j=(0.25, 0.15, 0.0), wrist=0.45),
    "DAGGER_READY": S((-0.60, 0.45, 0.20), (-1.20, -0.10, 0.0), 0.48, 0.16, (0.34, -0.36), (1.35, 0.75, 0.40), aim=(-0.20, 0.40, 0.90)),
    # Double daggers: one at each thigh; then both up, one leading.
    "TWIN_REST": S((0.08, 0.08, 0.18), (0.08, -0.08, -0.18), 0.0, j=(0.25, 0.25, 0.0), wrist=0.45),
    "TWIN_READY": S((-0.50, 0.35, 0.15), (-0.95, -0.25, -0.10), 0.42, 0.16, (0.34, -0.36), (1.25, 0.90, 0.40), aim=(-0.20, 0.40, 0.90), aimL=(0.25, 0.30, 0.92)),
    # Spear: stood upright beside you like a gate guard's; then levelled from the hip in both hands.
    "SPEAR_REST": S((-0.55, 0.10, 0.18), HANG, 0.04, j=(0.95, 0.15, 0.0), aim=(0.05, 0.99, 0.08)),
    "SPEAR_READY": S((0.30, 0.10, 0.18), (-0.7, 0.4, 0.0), 0.55, 0.10, (0.34, -0.36), (1.10, 0.7, 0.35), aim=(-0.10, 0.12, 0.98)),
    # Staff: a walking staff; then across the body, both ends ready.
    "STAFF_REST": S((-0.60, 0.05, 0.16), HANG, 0.0, j=(0.90, 0.15, 0.0), aim=(0.0, 0.99, 0.10)),
    "STAFF_READY": S((-0.60, -0.10, 0.10), (-0.8, 0.3, 0.0), 0.35, 0.08, (0.36, -0.36), (0.95, 0.8, 0.40), aim=(-0.60, 0.65, 0.45)),
    # Axe and mace: over the shoulder; then cocked beside the head.
    "AXE_REST": S((-1.10, -0.15, 0.10), HANG, 0.10, j=(1.75, 0.15, 0.0), aim=(0.20, 0.62, -0.75)),
    "AXE_READY": S((-1.35, 0.25, 0.25), GUARD, 0.48, 0.08, (0.36, -0.34), (1.15, 1.10, 0.42), aim=(0.25, 0.93, -0.25)),
    # Whip: hand low so the coils hang; then drawn back at the side, ready to throw.
    "WHIP_REST": S((0.0, 0.08, 0.22), HANG, 0.06, j=(0.35, 0.15, 0.0)),
    "WHIP_READY": S((-0.45, 0.75, 0.50), (-0.80, -0.35, -0.12), 0.55, 0.06, (0.36, -0.32), (0.75, 1.00, 0.38)),
    # Heavy blades, axes, hammers, scythes: hilt before the chest, the weight lying back over the shoulder; then hilt
    # by the right shoulder, the weight standing straight up.
    "HEAVY_REST": S((-0.75, 0.05, 0.08), HANG, 0.06, j=(1.60, 0.15, 0.0), aim=(0.22, 0.60, -0.77)),
    "HEAVY_READY": S((-1.10, -0.25, 0.10), (-1.0, 0.2, 0.0), 0.42, 0.05, (0.34, -0.36), (1.10, 1.1, 0.35), aim=(0.28, 0.90, -0.30)),
    # The same weapons at a sprint: let go behind you, the end just off the ground.
    "HEAVY_DRAG": S((0.60, 0.10, 0.22), HANG, 0.20, j=(0.10, 0.45, 0.0), wrist=2.0),
}
TWO_HANDED = {"KATANA_READY", "SPEAR_READY", "STAFF_READY", "HEAVY_READY"}
LENGTHS = {"SWORD": 17, "KATANA": 22, "RAPIER": 24, "DAGGER": 8, "TWIN": 8, "SPEAR": 30, "STAFF": 28, "AXE": 14, "WHIP": 6, "HEAVY": 26}
GRIP = {"SPEAR_READY": 6.0, "STAFF_READY": 6.0}


def java_file():
    out = ["package com.projectzero.client.anim;", "", "import com.projectzero.client.anim.PlayerPoses.Key;",
           "import com.projectzero.combat.WeaponClass;", "import org.jetbrains.annotations.Nullable;", "",
           "import static com.projectzero.client.anim.PlayerPoses.full;",
           "import static com.projectzero.client.anim.PlayerPoses.joints;",
           "import static com.projectzero.client.anim.PlayerPoses.k;",
           "import static com.projectzero.client.anim.PlayerPoses.wrists;", "",
           "/**", " * How each kind of weapon is carried and held ready between attacks (DESIGN-DOCUMENT.md §26a \"stances\").",
           " * Generated by tools/anim/stance_poses.py: change the poses there and run it again.", " */",
           "final class StancePoses {", "    private StancePoses() {}", ""]
    out += [sp.java(n, k).replace("public static", "private static") for n, k in POSES.items()]
    out = [o.replace("private static final Key[] HEAVY_DRAG", "static final Key[] HEAVY_DRAG") for o in out]
    out += ["", "    static {"]
    out += [sp.java_joints(n, k) for n, k in POSES.items()]
    out += [w for w in (sp.java_wrists(n, k) for n, k in POSES.items()) if w]
    out += ["    }", ""]
    kinds = (("SHORT_SWORD, LONGSWORD, CURVED_BLADE", "SWORD"), ("KATANA", "KATANA"), ("RAPIER", "RAPIER"), ("DAGGER", "DAGGER"),
             ("TWIN_DAGGERS", "TWIN"), ("SPEAR", "SPEAR"), ("STAFF", "STAFF"), ("AXE, MACE", "AXE"), ("WHIP", "WHIP"),
             ("GREATSWORD, GREAT_AXE, HAMMER, SCYTHE", "HEAVY"))
    for state in ("REST", "READY"):
        doc = "The easy carry." if state == "REST" else "The guard around a fight."
        out += [f"    /** {doc} */", f"    static Key @Nullable [] {state.lower()}(WeaponClass wc) {{", "        return switch (wc) {"]
        out += [f"            case {c} -> {n}_{state};" for c, n in kinds]
        out += ["            default -> null;", "        };", "    }", ""]
    out += ["    /** Both hands are on the weapon in this pose. */", "    static boolean twoHanded(Key[] pose) {",
            "        return " + " || ".join(f"pose == {n}" for n in sorted(TWO_HANDED)) + ";", "    }", "}"]
    return "\n".join(out) + "\n"


def main():
    mp.POSES, mp.TWO_HANDED = POSES, TWO_HANDED
    mp.solve(GRIP)
    java = Path(__file__).resolve().parents[2] / "src/main/java/com/projectzero/client/anim/StancePoses.java"
    java.write_text(java_file(), encoding="utf-8")
    print("wrote", java)
    if len(sys.argv) > 1:
        from PIL import Image, ImageDraw
        tiles = []
        for n, keys in POSES.items():
            root = sp.build(LENGTHS[n.split("_")[0]], n.startswith("TWIN"))
            tex = sp.paint(root)
            for view in ((200, -12), (120, -12)):
                im = sp.render_frame(root, tex, n, keys, 0.5, view).convert("RGB")
                ImageDraw.Draw(im).text((6, 4), n, fill=(240, 240, 240))
                tiles.append(im)
        w, h = tiles[0].size
        sheet = Image.new("RGB", (w * 8, h * -(-len(tiles) // 8)))
        for i, im in enumerate(tiles):
            sheet.paste(im, (i % 8 * w, i // 8 * h))
        Path(sys.argv[1]).mkdir(parents=True, exist_ok=True)
        sheet.save(Path(sys.argv[1]) / "stances.png")


if __name__ == "__main__":
    main()
