"""Makes the game's own surface structures rarer (DESIGN-DOCUMENT §47): writes data/minecraft/worldgen/structure_set.

    python3 tools/worldgen/vanilla_sets.py <the game's jar with its data in it>

Only the size of the squares changes; which structures a set holds stays the game's own.
"""
import json
import pathlib
import sys
import zipfile

OUT = pathlib.Path(__file__).resolve().parents[2] / "src/main/resources/data/minecraft/worldgen/structure_set"
SETS = {   # spacing and separation in chunks; the game's own in the comment
    "villages": (64, 32),            # 34, 8
    "pillager_outposts": (56, 24),   # 32, 8
    "desert_pyramids": (64, 28),     # 32, 8
    "jungle_temples": (64, 28),      # 32, 8
    "swamp_huts": (56, 24),          # 32, 8
    "igloos": (72, 32),              # 32, 8
    "ruined_portals": (88, 40),      # 40, 15
    "ocean_ruins": (44, 18),         # 20, 8
    "shipwrecks": (56, 24),          # 24, 4
    "ocean_monuments": (64, 28),     # 32, 5
}


def main():
    OUT.mkdir(parents=True, exist_ok=True)
    with zipfile.ZipFile(sys.argv[1]) as jar:
        for name, (spacing, separation) in SETS.items():
            s = json.loads(jar.read(f"data/minecraft/worldgen/structure_set/{name}.json"))
            s["placement"].update(spacing=spacing, separation=separation)
            (OUT / f"{name}.json").write_text(json.dumps(s, indent=2) + "\n")


if __name__ == "__main__":
    main()
