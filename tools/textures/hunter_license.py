"""Draw the Hunter License item: a laminated ID card in the System palette.

Run from the repo root:  python tools/textures/hunter_license.py
"""
from pathlib import Path

from PIL import Image

from pz_art import save

OUT = Path("src/main/resources/assets/projectzero/textures/item/hunter_license.png")

NAVY = [(10, 18, 32, 255), (18, 32, 52, 255), (28, 48, 74, 255), (44, 70, 102, 255)]
CYAN = [(30, 120, 160, 255), (63, 208, 255, 255), (190, 245, 255, 255)]
GOLD = [(150, 104, 40, 255), (226, 176, 72, 255)]
TEXT = [(120, 150, 176, 255), (196, 214, 228, 255)]


def main():
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = im.load()
    x0, y0, x1, y1 = 1, 3, 14, 12  # landscape card
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            corner = (x in (x0, x1)) and (y in (y0, y1))
            if corner:
                continue
            if x in (x0, x1) or y in (y0, y1):
                px[x, y] = CYAN[1] if (x == x0 or y == y0) else CYAN[0]   # laminated edge, lit top-left
            else:
                px[x, y] = NAVY[2] if y < 6 else NAVY[1]
    for x in range(x0 + 1, x1):                                            # header band
        px[x, y0 + 1] = NAVY[3]
    px[x0 + 2, y0 + 1] = CYAN[2]
    px[x0 + 3, y0 + 1] = CYAN[1]
    for y in range(6, 11):                                                 # portrait
        for x in range(3, 7):
            px[x, y] = NAVY[3] if y < 8 else NAVY[2]
    px[4, 7] = TEXT[1]; px[5, 7] = TEXT[1]                                  # head
    for x in range(4, 6):
        px[x, 9] = TEXT[0]; px[x, 10] = TEXT[0]                             # shoulders
    px[3, 10] = TEXT[0]; px[6, 10] = TEXT[0]
    for y, length in ((6, 5), (8, 4), (10, 3)):                             # name and number lines
        for x in range(8, 8 + length):
            px[x, y] = TEXT[1] if y == 6 else TEXT[0]
    px[12, 9] = GOLD[1]; px[12, 10] = GOLD[0]; px[11, 10] = GOLD[1]         # rank seal
    save(im, OUT)


if __name__ == "__main__":
    main()
