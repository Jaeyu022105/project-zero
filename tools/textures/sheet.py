"""Create 8x block-texture contact sheets and 3x3 tiling previews."""
from pathlib import Path
import argparse
import io
import subprocess

from PIL import Image, ImageDraw

ROOT = Path("src/main/resources/assets/projectzero/textures")
OUT = Path("tools/textures/preview")


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--before", help="Git ref to compare against")
    args = parser.parse_args()
    OUT.mkdir(parents=True, exist_ok=True)
    files = sorted((ROOT / "block").glob("*.png"))
    files = [p for p in files if not p.name.endswith(".mcmeta")]

    def first_frame(path):
        im = Image.open(path).convert("RGBA")
        if im.width == 16 and im.height > 16:
            return im.crop((0, 0, 16, 16))
        return im

    cols, cell, label = 6, 152, 18
    rows = (len(files) + cols - 1) // cols
    sheet = Image.new("RGBA", (cols * cell, rows * (cell + label)), (31, 29, 37, 255))
    draw = ImageDraw.Draw(sheet)
    for index, path in enumerate(files):
        im = first_frame(path)
        x, y = (index % cols) * cell, (index // cols) * (cell + label)
        sheet.alpha_composite(im.resize((128, 128), Image.Resampling.NEAREST), (x + 12, y + 8))
        draw.text((x + 4, y + 138), path.stem, fill=(239, 232, 213, 255))
    sheet.save(OUT / "blocks.png", optimize=True)

    if args.before:
        compare = Image.new("RGBA", (cols * 260, rows * (128 + label)), (31, 29, 37, 255))
        compare_draw = ImageDraw.Draw(compare)
        for index, path in enumerate(files):
            rel = path.as_posix()
            try:
                raw = subprocess.check_output(["git", "show", f"{args.before}:{rel}"], stderr=subprocess.DEVNULL)
                old = Image.open(io.BytesIO(raw)).convert("RGBA")
            except (subprocess.CalledProcessError, OSError):
                old = Image.new("RGBA", (16, 16), (72, 48, 57, 255))
            new = first_frame(path)
            x, y = (index % cols) * 260, (index // cols) * (128 + label)
            compare.alpha_composite(old.resize((112, 112), Image.Resampling.NEAREST), (x + 8, y + 4))
            compare.alpha_composite(new.resize((112, 112), Image.Resampling.NEAREST), (x + 132, y + 4))
            compare_draw.text((x + 8, y + 116), f"{path.stem} | old -> new", fill=(239, 232, 213, 255))
        compare.save(OUT / "blocks-before.png", optimize=True)

    full = [p for p in files if p.name not in {
        "skywood_leaves.png", "blood_grass.png", "tall_blood_grass.png", "brine_reeds.png",
        "brine_reeds_seed.png", "brine_reeds_stem.png", "lotus_pad.png", "flowering_lotus.png",
        "spirit_lantern.png", "spirit_lantern_frame.png", "spirit_lantern_paper.png",
        "reed_basket.png", "reed_basket_rim.png", "reed_basket_inside.png", "mana_lamp.png",
        "mana_lamp_base.png", "mana_lamp_frame.png", "mana_lamp_crystal.png", "mana_crystal.png",
        "firefly_bush.png", "firefly_bush_foliage.png", "thornwood_thorns.png", "thornwood_thorns_bark.png",
        "glowcap_gills.png", "void_mote.png", "gate_portal_e.png", "gate_portal_d.png", "gate_portal_c.png",
        "gate_portal_b.png", "gate_portal_a.png", "gate_portal_s.png", "gate_portal_exit.png",
        "awakening_crystal.png", "awakening_crystal_deep.png", "awakening_core.png", "void_sea.png",
        "ancient_runes.png", "ancient_seal.png", "ancient_sigil.png", "ancient_paving.png"
    }]
    tcell, cols = 52, 10
    rows = (len(full) + cols - 1) // cols
    tiling = Image.new("RGBA", (cols * tcell, rows * (tcell + 16)), (31, 29, 37, 255))
    d = ImageDraw.Draw(tiling)
    for index, path in enumerate(full):
        im = Image.open(path).convert("RGBA")
        x, y = (index % cols) * tcell, (index // cols) * (tcell + 16)
        tile = Image.new("RGBA", (48, 48))
        for yy in range(0, 48, 16):
            for xx in range(0, 48, 16): tile.alpha_composite(im, (xx, yy))
        tiling.alpha_composite(tile, (x + 2, y + 2))
        d.text((x + 1, y + 51), path.stem[:9], fill=(239, 232, 213, 255))
    tiling.save(OUT / "blocks-tiling.png", optimize=True)

    animated = [p for p in files if Image.open(p).width == 16 and Image.open(p).height > 16]
    if animated:
        frame_cell, frame_label, frame_cols = 48, 16, 16
        height = len(animated) * (frame_cell + frame_label)
        frames_sheet = Image.new("RGBA", (frame_cols * frame_cell, height), (31, 29, 37, 255))
        fd = ImageDraw.Draw(frames_sheet)
        for row, path in enumerate(animated):
            strip = Image.open(path).convert("RGBA")
            count = strip.height // 16
            y = row * (frame_cell + frame_label)
            fd.text((2, y + frame_cell), path.stem, fill=(239, 232, 213, 255))
            for frame in range(min(count, frame_cols)):
                tile = strip.crop((0, frame * 16, 16, frame * 16 + 16)).resize((frame_cell, frame_cell), Image.Resampling.NEAREST)
                frames_sheet.alpha_composite(tile, (frame * frame_cell, y))
        frames_sheet.save(OUT / "blocks-animation.png", optimize=True)
    print(f"Wrote {len(files)} block textures and {len(full)} tiling samples to {OUT}")


if __name__ == "__main__":
    main()
