"""Flag textures that share a drawing with a texture of a different nature.

Owner rule (DESIGN-DOCUMENT §17, 2026-11-30): every block and item has its own texture. A recolor of
another block's pattern does not count as its own texture. Only tiers or ranks of the same thing
(E to S portals, shard tiers, copper/silver/gold rings) and the parts of one block may share a pattern.

Two textures "share a drawing" when their light/dark layout and transparency match pixel for pixel,
whatever their colors. Run from the repo root:

    python tools/textures/check_unique.py          # list clashes, exit 1 if any
"""
import os
import re
import sys
from collections import defaultdict

from PIL import Image

ROOT = os.path.join("src", "main", "resources", "assets", "projectzero", "textures")

# Families allowed to share one drawing: tiers, ranks, or parts of a single thing.
SAME_NATURE = [
    r"gate_portal_(?:[a-es]|exit)",          # one portal, recolored per rank
    r"awakening_shard(?:_t\d)?",             # shard tiers
    r"shard_vessel(?:_t\d)?",                # vessel fill tiers
    r"(?:copper|silver|gold)_ring",          # one ring, metal tiers
    r"reed_basket(?:_inside|_rim)?",         # parts of one block
    r"association_desk(?:_side|_top|_inner|_props)?",  # parts of one block
    r"buckler(?:_back)?",                   # front and back of one shield
    r"round_shield(?:_back)?",              # front and back of one shield
    r"kite_shield(?:_back)?",               # front and back of one shield
    r"tower_shield(?:_back)?",              # front and back of one shield
    r"(?:red|green|blue)_awning",            # one awning, three dyes
    r"(?:(?:red|green|blue)_awning_valance|(?:green|ochre)_parasol_fringe)",  # one scalloped hem, by dye
    r"(?:green|ochre)_parasol",              # one parasol, two dyes
    r"emu_front_(?:azure|ember)(?:_dust)?",  # one train front, two line liveries
    r"rift_key_[a-es]",                      # one key, by rank
    r"monster_crystal_[a-es]",               # one crystal, recolored per rank
    r"(?:kohaku|sanke|showa|tancho|bekko|utsuri|asagi|ogon|platinum|chagoi|karasu|manakoi)_[0-2]",  # one fish, its colour kinds
]
# A GUI slot icon is the ghost of the item that goes in it.
SLOT_GHOSTS = {"gui/slots/charm.png": "item/hunter_charm.png", "gui/slots/amulet.png": "item/bone_amulet.png"}


def signature(path):
    im = Image.open(path).convert("RGBA")
    w, h = im.size
    im = im.crop((0, 0, w, min(h, w)))  # first frame of an animation strip
    px = list(im.getdata())
    lum = [(r * 299 + g * 587 + b * 114) // 1000 for r, g, b, _ in px]
    mean = sum(lum) / len(lum)
    return im.size, tuple((l > mean, a > 0) for l, (_, _, _, a) in zip(lum, px))


def nature(rel):
    name = os.path.splitext(os.path.basename(rel))[0]
    for pattern in SAME_NATURE:
        if re.fullmatch(pattern, name):
            return pattern
    # Halves of one door (top/bottom) are one thing.
    return re.sub(r"_(?:top|bottom)$", "", name)


def main():
    groups = defaultdict(list)
    for folder, _, files in os.walk(ROOT):
        for f in files:
            if f.endswith(".png"):
                path = os.path.join(folder, f)
                # Material sheets for 3D items (items_3d.py). The item is told apart by its shape.
                if os.path.relpath(folder, ROOT).replace(os.sep, "/") == "item/detail":
                    continue
                groups[signature(path)].append(os.path.relpath(path, ROOT).replace(os.sep, "/"))

    clashes = []
    for paths in groups.values():
        if len(paths) < 2:
            continue
        rest = [p for p in paths if SLOT_GHOSTS.get(p) not in paths]
        if len({nature(p) for p in rest}) > 1:
            clashes.append(sorted(rest))

    for c in sorted(clashes):
        print("same drawing, different nature: " + ", ".join(c))
    print(f"{len(clashes)} clash group(s)")
    return 1 if clashes else 0


if __name__ == "__main__":
    sys.exit(main())
