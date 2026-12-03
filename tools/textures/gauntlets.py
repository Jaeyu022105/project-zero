"""Generate an opaque, atlas-correct iron gauntlet shell for the third- and first-person layer."""
from pathlib import Path
from PIL import Image, ImageDraw

OUT = Path(__file__).resolve().parents[2] / "src/main/resources/assets/projectzero/textures/entity/gauntlets/iron_gauntlets.png"


def face(draw, x0, palette, seam=True):
    """Paint one 4x6 arm face as a fully opaque steel plate."""
    shadow, mid, light, glint = palette
    draw.rectangle((x0, 4, x0 + 3, 9), fill=shadow)
    draw.rectangle((x0 + 1, 4, x0 + 2, 9), fill=mid)
    draw.line((x0 + 1, 4, x0 + 1, 8), fill=light)
    draw.point((x0 + 1, 4), fill=glint)
    if seam:
        draw.point((x0 + 2, 7), fill=shadow)


def main():
    im = Image.new("RGBA", (64, 32), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    steel = ((50, 55, 68, 255), (103, 112, 126, 255), (161, 170, 181, 255), (216, 222, 226, 255))
    dark_steel = ((41, 46, 58, 255), (76, 86, 100, 255), (126, 137, 151, 255), (185, 195, 202, 255))

    # The texture serves both player models: wide arms use atlas strips 0/16;
    # slim arms use 32/48. Paint every right/left UV region to avoid transparent
    # faces that let the player's skin show through the gauntlet.
    regions = (
        (0, (steel, dark_steel, steel, dark_steel)),
        (16, (dark_steel, steel, dark_steel, steel)),
        (32, (dark_steel, steel, dark_steel, steel)),
        (48, (steel, dark_steel, steel, dark_steel)),
    )
    for x0, palettes in regions:
        for index, palette in enumerate(palettes):
            face(d, x0 + index * 4, palette)

        # Knuckle and palm caps use the native arm cap UV cells.
        d.rectangle((x0 + 4, 0, x0 + 7, 3), fill=dark_steel[1])
        d.rectangle((x0 + 5, 0, x0 + 6, 0), fill=steel[3])
        d.line((x0 + 4, 1, x0 + 7, 1), fill=steel[2])
        d.rectangle((x0 + 7, 0, x0 + 11, 3), fill=steel[1])
        d.rectangle((x0 + 8, 1, x0 + 10, 2), fill=steel[2])

    # Decorative, opaque cuff strips used by GauntletLayer's one-pixel cuff overlay.
    for x0, _ in regions:
        d.rectangle((x0, 16, x0 + 15, 17), fill=dark_steel[0])
        d.line((x0 + 1, 16, x0 + 14, 16), fill=steel[2])
        d.line((x0 + 1, 17, x0 + 14, 17), fill=dark_steel[1])

    OUT.parent.mkdir(parents=True, exist_ok=True)
    im.save(OUT)


if __name__ == "__main__":
    main()
