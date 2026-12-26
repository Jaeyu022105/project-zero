"""The slanting beam of light (block/light_shaft) and its icon: pale gold, faint streaks along the beam, a few motes."""
from pathlib import Path

from PIL import Image

OUT = Path(__file__).resolve().parents[2] / "src/main/resources/assets/projectzero/textures"
STREAKS = (0, 5, 7, 6, 8, 10, 8, 7, 9, 11, 9, 7, 8, 6, 5, 4)      # strength of each row across the beam
MOTES = ((3, 4), (11, 2), (7, 9), (13, 12), (2, 13))


def main():
    beam = Image.new("RGBA", (16, 16))
    for x in range(16):
        for z in range(16):
            beam.putpixel((x, z), (255, 232, 184, 30 + STREAKS[z] * 2))
    for x, z in MOTES:
        beam.putpixel((x, z), (255, 246, 220, 84))
    beam.save(OUT / "block/light_shaft.png")
    icon = Image.new("RGBA", (16, 16))
    for k in range(13):
        for w, alpha in enumerate((90, 170, 230, 170, 90)):
            x, y = 1 + k + w // 2, 3 + k - w
            if 0 <= x < 16 and 0 <= y < 16:
                icon.putpixel((x, y), (255, 236, 190, alpha))
    icon.save(OUT / "item/light_shaft.png")


if __name__ == "__main__":
    main()
