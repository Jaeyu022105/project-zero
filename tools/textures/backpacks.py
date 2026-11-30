"""TODO(claude-art): replace original 16x16 placeholder backpack art. Run with: python tools/textures/backpacks.py"""
from pathlib import Path
from PIL import Image, ImageDraw

ROOT = Path("src/main/resources/assets/projectzero/textures")


def draw_pack(name, leather, shadow, trim, emblem):
    image = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    draw = ImageDraw.Draw(image)
    # Straps arch over the square pack body.
    draw.rectangle((4, 1, 5, 4), fill=shadow)
    draw.rectangle((10, 1, 11, 4), fill=shadow)
    draw.rectangle((5, 3, 10, 4), fill=trim)
    draw.rectangle((3, 4, 12, 14), fill=shadow)
    draw.rectangle((4, 5, 11, 13), fill=leather)
    draw.rectangle((5, 6, 10, 9), fill=trim)
    draw.rectangle((6, 7, 9, 8), fill=emblem)
    draw.rectangle((5, 10, 10, 12), fill=shadow)
    draw.rectangle((7, 10, 8, 11), fill=trim)
    draw.point((5, 5), fill=(255, 231, 170, 255))
    draw.point((10, 5), fill=(255, 231, 170, 255))
    image.save(ROOT / "item" / f"{name}.png")


def slot_icon():
    image = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    draw = ImageDraw.Draw(image)
    draw.rectangle((5, 2, 6, 5), fill=(58, 88, 108, 255))
    draw.rectangle((9, 2, 10, 5), fill=(58, 88, 108, 255))
    draw.rectangle((4, 4, 11, 13), fill=(65, 112, 143, 255))
    draw.rectangle((5, 5, 10, 11), fill=(91, 174, 199, 255))
    draw.rectangle((6, 7, 9, 9), fill=(28, 60, 82, 255))
    draw.point((7, 8), fill=(125, 231, 248, 255))
    image.save(ROOT / "gui" / "slots" / "backpack.png")


def worn_pack(name, base, dark, trim, highlight, accent, style):
    """Paint the full 64x32 atlas used by BackpackLayer's custom cube UVs."""
    image = Image.new("RGBA", (64, 32), (0, 0, 0, 0))
    draw = ImageDraw.Draw(image)
    # Bag mesh texOffs(0,0), 9x9x3.5: fill front, sides, top and bottom UVs.
    draw.rectangle((0, 0, 24, 11), fill=dark, outline=trim)
    draw.rectangle((2, 1, 19, 9), fill=base, outline=trim)
    draw.rectangle((4, 2, 17, 8), fill=base)
    if style == "satchel":
        draw.rectangle((3, 1, 18, 3), fill=highlight)
        draw.rectangle((7, 5, 14, 8), fill=dark, outline=trim)
        draw.rectangle((9, 6, 12, 7), fill=accent)
        draw.line((1, 4, 1, 8), fill=highlight)
    elif style == "hunter":
        draw.polygon(((4, 2), (10, 0), (17, 2), (16, 8), (10, 10), (4, 8)), fill=base, outline=trim)
        draw.rectangle((6, 4, 15, 8), fill=dark, outline=trim)
        draw.rectangle((8, 5, 13, 7), fill=base)
        draw.line((3, 1, 6, 3), fill=accent, width=2)
        draw.line((18, 1, 15, 3), fill=accent, width=2)
    else:
        draw.rectangle((4, 1, 17, 9), fill=dark, outline=accent)
        draw.polygon(((10, 1), (14, 4), (12, 8), (8, 8), (6, 4)), fill=highlight)
        draw.line((10, 2, 10, 8), fill=accent, width=2)
        draw.point((10, 5), fill=(238, 255, 255, 255))
    # Shoulder straps, closure, roll, pelt and crystal use separate model UV islands.
    draw.rectangle((24, 0, 31, 10), fill=dark, outline=trim)
    for x in (25, 28, 30): draw.line((x, 1, x, 9), fill=accent if style == "rank" else trim)
    draw.rectangle((32, 0, 39, 3), fill=base, outline=trim)
    draw.rectangle((34, 1, 37, 2), fill=accent)
    if style == "hunter":
        draw.rectangle((40, 0, 59, 4), fill=dark, outline=trim)
        for x in (41, 44, 47, 50, 53, 56, 58): draw.line((x, 1, x, 3), fill=highlight)
    draw.rectangle((40, 5, 58, 14), fill=dark, outline=trim)
    if style == "rank":
        draw.polygon(((44, 6), (47, 9), (44, 13), (41, 9)), fill=dark, outline=accent)
        draw.line((44, 7, 44, 12), fill=highlight)
        draw.polygon(((49, 0), (52, 0), (55, 3), (52, 7), (49, 4)), fill=accent, outline=highlight)
        draw.line((52, 1, 52, 6), fill=(235, 255, 255, 255))
    else:
        for y in (6, 8, 10, 12): draw.line((41, y, 57, y), fill=highlight)
        for x in (42, 46, 50, 54, 57): draw.point((x, 9), fill=accent)
    draw.rectangle((0, 12, 21, 15), fill=dark, outline=trim)
    for x in (4, 9, 14, 19): draw.line((x, 13, x, 14), fill=accent)
    path = ROOT / "entity" / "backpacks" / f"{name}.png"
    path.parent.mkdir(parents=True, exist_ok=True)
    image.save(path)


def generate():
    """Regenerate only the worn-gear atlases from the shared asset pipeline."""
    worn_pack("leather_satchel", (132,82,48,255), (77,43,29,255), (186,132,68,255), (218,181,103,255), (235,207,136,255), "satchel")
    worn_pack("hunters_pack", (66,111,88,255), (34,62,51,255), (181,143,75,255), (221,207,151,255), (236,222,168,255), "hunter")
    worn_pack("rank_pack", (67,82,130,255), (35,43,77,255), (106,201,221,255), (212,248,255,255), (123,232,255,255), "rank")


if __name__ == "__main__":
    (ROOT / "item").mkdir(parents=True, exist_ok=True)
    (ROOT / "gui" / "slots").mkdir(parents=True, exist_ok=True)
    draw_pack("leather_satchel", (132, 82, 48, 255), (77, 43, 29, 255), (186, 132, 68, 255), (218, 181, 103, 255))
    draw_pack("hunters_pack", (66, 111, 88, 255), (34, 62, 51, 255), (181, 143, 75, 255), (221, 207, 151, 255))
    draw_pack("rank_pack", (67, 82, 130, 255), (35, 43, 77, 255), (106, 201, 221, 255), (212, 248, 255, 255))
    worn_pack("leather_satchel", (132, 82, 48, 255), (77, 43, 29, 255), (186, 132, 68, 255), (218, 181, 103, 255), (235, 207, 136, 255), "satchel")
    worn_pack("hunters_pack", (66, 111, 88, 255), (34, 62, 51, 255), (181, 143, 75, 255), (221, 207, 151, 255), (236, 222, 168, 255), "hunter")
    worn_pack("rank_pack", (67, 82, 130, 255), (35, 43, 77, 255), (106, 201, 221, 255), (212, 248, 255, 255), (123, 232, 255, 255), "rank")
    slot_icon()
