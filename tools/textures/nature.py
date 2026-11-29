"""Original 16x16 textures for our nature blocks. Run from the repo root: python tools/textures/nature.py"""
import random
from PIL import Image, ImageDraw

OUT = "src/main/resources/assets/projectzero/textures/block/"

def clamp(v): return max(0, min(255, int(v)))

def glowcap_gills():
    r = random.Random(7)
    im = Image.new("RGBA", (16, 16))
    for x in range(16):
        ridge = x % 3 == 1
        for y in range(16):
            base = (40, 150, 170) if not ridge else (120, 240, 235)
            n = r.randint(-18, 18)
            fade = 1.0 - abs(y - 7.5) / 22
            im.putpixel((x, y), (clamp(base[0] * fade + n), clamp(base[1] * fade + n), clamp(base[2] * fade + n), 255))
    for _ in range(10):
        im.putpixel((r.randrange(16), r.randrange(16)), (210, 255, 250, 255))
    im.save(OUT + "glowcap_gills.png")

def violet_cap():
    r = random.Random(11)
    im = Image.new("RGBA", (16, 16))
    for x in range(16):
        for y in range(16):
            n = r.randint(-14, 14)
            im.putpixel((x, y), (clamp(118 + n), clamp(62 + n // 2), clamp(170 + n), 255))
    spots = [(3, 3), (10, 2), (6, 8), (13, 9), (2, 12), (9, 13)]
    for sx, sy in spots:
        for dx, dy in [(0, 0), (1, 0), (0, 1), (1, 1)]:
            x, y = (sx + dx) % 16, (sy + dy) % 16
            im.putpixel((x, y), (225, 205, 245, 255) if (dx + dy) < 2 else (190, 160, 225, 255))
    im.save(OUT + "violet_cap.png")

def skywood_log():
    """Pale silver bark with soft sky-blue streaks running up it."""
    r = random.Random(21)
    im = Image.new("RGBA", (16, 16))
    streak = [r.random() < 0.3 for _ in range(16)]
    for x in range(16):
        for y in range(16):
            n = r.randint(-10, 10)
            c = (214, 222, 230)
            if streak[x]: c = (150, 190, 228)
            if (x + y * 3) % 11 == 0: c = (176, 186, 200)
            im.putpixel((x, y), (clamp(c[0] + n), clamp(c[1] + n), clamp(c[2] + n), 255))
    for _ in range(4):
        x, y = r.randrange(16), r.randrange(15)
        im.putpixel((x, y), (120, 130, 150, 255)); im.putpixel((x, y + 1), (140, 150, 168, 255))
    im.save(OUT + "skywood_log.png")

def skywood_log_top():
    r = random.Random(22)
    im = Image.new("RGBA", (16, 16))
    for x in range(16):
        for y in range(16):
            d = ((x - 7.5) ** 2 + (y - 7.5) ** 2) ** 0.5
            n = r.randint(-6, 6)
            if d > 7: c = (200, 210, 222)
            elif int(d) % 2 == 0: c = (198, 220, 236)
            else: c = (170, 200, 226)
            im.putpixel((x, y), (clamp(c[0] + n), clamp(c[1] + n), clamp(c[2] + n), 255))
    im.save(OUT + "skywood_log_top.png")

def skywood_planks():
    r = random.Random(23)
    im = Image.new("RGBA", (16, 16))
    for y in range(16):
        row = y // 4
        for x in range(16):
            n = r.randint(-8, 8)
            c = (186, 208, 226) if row % 2 == 0 else (176, 200, 220)
            if y % 4 == 3: c = (138, 160, 184)
            if (x + row * 5) % 16 == 0 and y % 4 != 3: c = (150, 172, 196)
            im.putpixel((x, y), (clamp(c[0] + n), clamp(c[1] + n), clamp(c[2] + n), 255))
    im.save(OUT + "skywood_planks.png")

def skywood_leaves():
    """Pale teal leaves with white-blue blossoms and gaps (cutout)."""
    r = random.Random(24)
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for x in range(16):
        for y in range(16):
            if r.random() < 0.2: continue
            n = r.randint(-16, 16)
            c = (120, 196, 196) if r.random() < 0.6 else (150, 214, 220)
            im.putpixel((x, y), (clamp(c[0] + n), clamp(c[1] + n), clamp(c[2] + n), 255))
    for _ in range(9):
        x, y = r.randrange(16), r.randrange(16)
        im.putpixel((x, y), (236, 246, 255, 255))
    im.save(OUT + "skywood_leaves.png")

def limestone():
    """Pale grey-cream stone with faint vertical dissolution streaks and pits."""
    r = random.Random(31)
    im = Image.new("RGBA", (16, 16))
    for x in range(16):
        streak = r.randint(-12, 4)
        for y in range(16):
            n = r.randint(-9, 9) + streak
            im.putpixel((x, y), (clamp(196 + n), clamp(192 + n), clamp(178 + n), 255))
    for _ in range(7):
        x, y = r.randrange(16), r.randrange(16)
        im.putpixel((x, y), (140, 136, 124, 255))
    im.save(OUT + "limestone.png")

def baobab_log():
    """Smooth grey-brown bark in soft folds."""
    r = random.Random(32)
    im = Image.new("RGBA", (16, 16))
    for x in range(16):
        fold = 1 if x % 5 in (0, 1) else 0
        for y in range(16):
            n = r.randint(-7, 7)
            c = (152, 126, 102) if not fold else (128, 104, 84)
            if (y + x * 2) % 13 == 0: c = (156, 140, 126)
            im.putpixel((x, y), (clamp(c[0] + n), clamp(c[1] + n), clamp(c[2] + n), 255))
    im.save(OUT + "baobab_log.png")

def baobab_log_top():
    r = random.Random(33)
    im = Image.new("RGBA", (16, 16))
    for x in range(16):
        for y in range(16):
            d = ((x - 7.5) ** 2 + (y - 7.5) ** 2) ** 0.5
            n = r.randint(-6, 6)
            if d > 7: c = (126, 110, 100)
            elif int(d * 0.8) % 2 == 0: c = (214, 186, 150)
            else: c = (194, 164, 128)
            im.putpixel((x, y), (clamp(c[0] + n), clamp(c[1] + n), clamp(c[2] + n), 255))
    im.save(OUT + "baobab_log_top.png")

def baobab_planks():
    r = random.Random(34)
    im = Image.new("RGBA", (16, 16))
    for y in range(16):
        row = y // 4
        for x in range(16):
            n = r.randint(-8, 8)
            c = (204, 176, 138) if row % 2 == 0 else (192, 164, 126)
            if y % 4 == 3: c = (146, 120, 92)
            if (x + row * 7) % 16 == 0 and y % 4 != 3: c = (160, 134, 104)
            im.putpixel((x, y), (clamp(c[0] + n), clamp(c[1] + n), clamp(c[2] + n), 255))
    im.save(OUT + "baobab_planks.png")

def salt_crust():
    """Smooth white salt crust: soft crystalline grain, faint irregular cracks that wrap across
    block edges (Voronoi on a torus), so the ground reads as one continuous crust, not tiles."""
    r = random.Random(43)
    seeds = [(r.uniform(0, 16), r.uniform(0, 16)) for _ in range(5)]
    def dist(x, y, s):
        dx = min(abs(x - s[0]), 16 - abs(x - s[0])); dy = min(abs(y - s[1]), 16 - abs(y - s[1]))
        return (dx * dx + dy * dy) ** 0.5
    im = Image.new("RGBA", (16, 16))
    for x in range(16):
        for y in range(16):
            d = sorted(dist(x + 0.5, y + 0.5, s) for s in seeds)
            crack = d[1] - d[0] < 0.7
            n = r.randint(-5, 5)
            c = (232, 232, 228)
            if crack: c = (214, 213, 207)
            if r.random() < 0.08: c = (246, 247, 245)   # glints
            im.putpixel((x, y), (clamp(c[0] + n), clamp(c[1] + n), clamp(c[2] + n), 255))
    im.save(OUT + "salt_crust.png")

def mana_crystal_block():
    """Faceted pale-blue crystal with bright cores."""
    r = random.Random(42)
    im = Image.new("RGBA", (16, 16))
    for x in range(16):
        for y in range(16):
            facet = ((x + y) // 4 + (x - y) // 5) % 3
            c = [(92, 170, 230), (130, 205, 245), (70, 140, 214)][facet]
            n = r.randint(-8, 8)
            im.putpixel((x, y), (clamp(c[0] + n), clamp(c[1] + n), clamp(c[2] + n), 255))
    for _ in range(8):
        im.putpixel((r.randrange(16), r.randrange(16)), (224, 248, 255, 255))
    im.save(OUT + "mana_crystal_block.png")

def skywood_stripped_log():
    """Smooth pale wood, retaining the soft blue grain of Skywood."""
    r = random.Random(71)
    im = Image.new("RGBA", (16, 16))
    for x in range(16):
        grain = -8 if x % 6 == 0 else (5 if x % 5 == 2 else 0)
        for y in range(16):
            n = r.randint(-7, 7) + grain
            c = (211, 207, 190) if (x + y // 5) % 7 else (166, 191, 208)
            im.putpixel((x, y), (clamp(c[0] + n), clamp(c[1] + n), clamp(c[2] + n), 255))
    im.save(OUT + "stripped_skywood_log.png")

def skywood_stripped_log_top():
    r = random.Random(72)
    im = Image.new("RGBA", (16, 16))
    for x in range(16):
        for y in range(16):
            d = ((x - 7.5) ** 2 + (y - 7.5) ** 2) ** 0.5
            n = r.randint(-5, 5)
            c = (187, 185, 171) if d > 7 else ((226, 220, 197) if int(d * 0.8) % 2 == 0 else (207, 204, 185))
            im.putpixel((x, y), (clamp(c[0] + n), clamp(c[1] + n), clamp(c[2] + n), 255))
    im.save(OUT + "stripped_skywood_log_top.png")

def skywood_door_textures():
    for part, seed, seam in (("bottom", 73, 14), ("top", 74, 1)):
        r = random.Random(seed)
        im = Image.new("RGBA", (16, 16))
        d = ImageDraw.Draw(im)
        for y in range(16):
            for x in range(16):
                n = r.randint(-6, 6)
                c = (187, 204, 218) if x in (0, 15) else (202, 216, 226)
                im.putpixel((x, y), (clamp(c[0] + n), clamp(c[1] + n), clamp(c[2] + n), 255))
        d.rectangle((2, 2, 12, 13), outline=(139, 167, 189, 255))
        d.line((7, 3, 7, 12), fill=(164, 188, 205, 255))
        d.rectangle((10, seam, 11, seam + 1), fill=(101, 152, 186, 255))
        im.save(OUT + f"skywood_door_{part}.png")

def skywood_trapdoor():
    r = random.Random(75)
    im = Image.new("RGBA", (16, 16))
    d = ImageDraw.Draw(im)
    for y in range(16):
        for x in range(16):
            n = r.randint(-7, 7)
            c = (189, 208, 222)
            if x in (0, 15) or y in (0, 15): c = (136, 164, 187)
            if x in (6, 9) or y in (6, 9): c = (153, 178, 198)
            im.putpixel((x, y), (clamp(c[0] + n), clamp(c[1] + n), clamp(c[2] + n), 255))
    d.rectangle((6, 6, 9, 9), fill=(72, 126, 159, 255))
    im.save(OUT + "skywood_trapdoor.png")

def skywood_sapling():
    r = random.Random(76)
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    d.line((7, 15, 8, 8, 8, 4), fill=(126, 152, 151, 255), width=2)
    for box in ((2, 2, 8, 7), (7, 0, 13, 5), (5, 5, 11, 9)):
        base = (124, 190, 197)
        d.ellipse(box, fill=(base[0] + r.randint(-12, 12), base[1] + r.randint(-12, 12), base[2] + r.randint(-8, 8), 255))
    d.point((5, 3), fill=(229, 245, 255, 255))
    d.point((11, 2), fill=(229, 245, 255, 255))
    im.save(OUT + "skywood_sapling.png")

def skywood_door_item():
    """Tiny 16x16 inventory pictogram for the tall in-world door texture pair."""
    r = random.Random(77)
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    d.rectangle((4, 1, 11, 14), fill=(194, 211, 224, 255), outline=(103, 137, 165, 255))
    d.rectangle((6, 3, 9, 6), fill=(124, 171, 198, 255), outline=(151, 182, 202, 255))
    d.rectangle((6, 9, 9, 12), fill=(124, 171, 198, 255), outline=(151, 182, 202, 255))
    d.point((10, 8), fill=(242, 216, 145, 255))
    for y in range(2, 14):
        n = r.randint(0, 2)
        if n == 0: d.point((5, y), fill=(180, 203, 219, 255))
    item_out = "src/main/resources/assets/projectzero/textures/item/"
    im.save(item_out + "skywood_door.png")

def baobab_stripped_log():
    """Warm, smooth core wood with subtle bottle-tree grain."""
    r = random.Random(81)
    im = Image.new("RGBA", (16, 16))
    for x in range(16):
        fold = -9 if x % 5 == 0 else (5 if x % 4 == 1 else 0)
        for y in range(16):
            n = r.randint(-7, 7) + fold
            c = (201, 173, 137) if (x + y // 4) % 6 else (177, 146, 116)
            im.putpixel((x, y), (clamp(c[0] + n), clamp(c[1] + n), clamp(c[2] + n), 255))
    im.save(OUT + "stripped_baobab_log.png")

def baobab_stripped_log_top():
    r = random.Random(82)
    im = Image.new("RGBA", (16, 16))
    for x in range(16):
        for y in range(16):
            d = ((x - 7.5) ** 2 + (y - 7.5) ** 2) ** 0.5
            n = r.randint(-5, 5)
            c = (136, 116, 99) if d > 7 else ((223, 195, 160) if int(d * 0.8) % 2 == 0 else (204, 174, 143))
            im.putpixel((x, y), (clamp(c[0] + n), clamp(c[1] + n), clamp(c[2] + n), 255))
    im.save(OUT + "stripped_baobab_log_top.png")

def baobab_door_textures():
    for part, seed, seam in (("bottom", 83, 14), ("top", 84, 1)):
        r = random.Random(seed)
        im = Image.new("RGBA", (16, 16))
        d = ImageDraw.Draw(im)
        for y in range(16):
            for x in range(16):
                n = r.randint(-6, 6)
                c = (175, 145, 115) if x not in (0, 15) else (119, 94, 77)
                im.putpixel((x, y), (clamp(c[0] + n), clamp(c[1] + n), clamp(c[2] + n), 255))
        d.rectangle((2, 2, 12, 13), outline=(108, 83, 66, 255))
        d.line((7, 3, 7, 12), fill=(143, 111, 85, 255))
        d.rectangle((10, seam, 11, seam + 1), fill=(93, 123, 77, 255))
        im.save(OUT + f"baobab_door_{part}.png")

def baobab_trapdoor():
    r = random.Random(85)
    im = Image.new("RGBA", (16, 16))
    d = ImageDraw.Draw(im)
    for y in range(16):
        for x in range(16):
            n = r.randint(-7, 7)
            c = (171, 141, 111)
            if x in (0, 15) or y in (0, 15): c = (107, 82, 64)
            if x in (6, 9) or y in (6, 9): c = (136, 106, 82)
            im.putpixel((x, y), (clamp(c[0] + n), clamp(c[1] + n), clamp(c[2] + n), 255))
    d.rectangle((6, 6, 9, 9), fill=(91, 118, 73, 255))
    im.save(OUT + "baobab_trapdoor.png")

def baobab_sapling():
    r = random.Random(86)
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    d.line((7, 15, 8, 8, 8, 3), fill=(125, 103, 76, 255), width=2)
    for box in ((2, 2, 8, 7), (7, 0, 13, 5), (5, 5, 11, 9)):
        base = (130, 161, 86)
        d.ellipse(box, fill=(base[0] + r.randint(-12, 12), base[1] + r.randint(-12, 12), base[2] + r.randint(-8, 8), 255))
    d.point((4, 4), fill=(188, 205, 126, 255))
    d.point((10, 2), fill=(188, 205, 126, 255))
    im.save(OUT + "baobab_sapling.png")

def baobab_door_item():
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    d.rectangle((4, 1, 11, 14), fill=(179, 148, 116, 255), outline=(103, 77, 60, 255))
    d.rectangle((6, 3, 9, 6), fill=(133, 157, 98, 255), outline=(121, 94, 72, 255))
    d.rectangle((6, 9, 9, 12), fill=(133, 157, 98, 255), outline=(121, 94, 72, 255))
    d.point((10, 8), fill=(228, 194, 126, 255))
    im.save("src/main/resources/assets/projectzero/textures/item/baobab_door.png")

def blood_grass():
    """Cutout crimson blades with dark roots and brighter blood-red edges."""
    r = random.Random(91)
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    for x in range(2, 15, 3):
        top = r.randint(1, 8)
        d.line((8, 15, x, top), fill=(82, 20, 28, 255), width=2)
        d.line((8, 15, x, top), fill=(174 + r.randrange(30), 32, 42, 255))
        d.point((x, top), fill=(242, 73, 76, 255))
    d.line((7, 15, 8, 11), fill=(88, 29, 35, 255), width=2)
    im.save(OUT + "blood_grass.png")

def thornwood_log():
    r = random.Random(92); im = Image.new("RGBA", (16, 16))
    for x in range(16):
        for y in range(16):
            n = r.randint(-12, 12); c = (91, 33, 40) if x % 5 in (0, 1) else (137, 45, 51)
            if (x + y * 2) % 9 == 0: c = (177, 59, 63)
            if (x * 3 + y) % 13 == 0: c = (57, 32, 38)
            im.putpixel((x, y), (clamp(c[0] + n), clamp(c[1] + n // 2), clamp(c[2] + n // 2), 255))
    im.save(OUT + "thornwood_log.png")

def thornwood_log_top():
    r = random.Random(93); im = Image.new("RGBA", (16, 16))
    for x in range(16):
        for y in range(16):
            d = ((x - 7.5) ** 2 + (y - 7.5) ** 2) ** .5; n = r.randint(-8, 8)
            c = (60, 31, 35) if d > 7 else ((173, 62, 65) if int(d) % 2 else (117, 41, 48))
            im.putpixel((x, y), (clamp(c[0] + n), clamp(c[1] + n), clamp(c[2] + n), 255))
    im.save(OUT + "thornwood_log_top.png")

def thornwood_planks():
    r = random.Random(94); im = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            n = r.randint(-7, 7); c = (119, 45, 51) if y // 4 % 2 == 0 else (132, 51, 56)
            if y % 4 == 3: c = (70, 34, 39)
            if (x + 4 * (y // 4)) % 13 == 0: c = (165, 64, 67)
            im.putpixel((x, y), (clamp(c[0] + n), clamp(c[1] + n), clamp(c[2] + n), 255))
    im.save(OUT + "thornwood_planks.png")

def thornwood_stripped():
    r = random.Random(95); im = Image.new("RGBA", (16, 16))
    for x in range(16):
        for y in range(16):
            n = r.randint(-7, 7); c = (174, 85, 83) if x % 4 else (138, 63, 66)
            if (x + y // 3) % 9 == 0: c = (205, 115, 104)
            im.putpixel((x, y), (clamp(c[0] + n), clamp(c[1] + n), clamp(c[2] + n), 255))
    im.save(OUT + "stripped_thornwood_log.png")
    # Reuse the ring pattern, with a lighter exposed heartwood palette.
    r = random.Random(96); top = Image.new("RGBA", (16, 16))
    for x in range(16):
        for y in range(16):
            d = ((x - 7.5) ** 2 + (y - 7.5) ** 2) ** .5; n = r.randint(-5, 5)
            c = (133, 59, 62) if d > 7 else ((215, 133, 118) if int(d * .8) % 2 else (183, 101, 99))
            top.putpixel((x, y), (clamp(c[0] + n), clamp(c[1] + n), clamp(c[2] + n), 255))
    top.save(OUT + "stripped_thornwood_log_top.png")

def thornwood_thorns():
    r = random.Random(97); im = Image.new("RGBA", (16, 16), (0, 0, 0, 0)); d = ImageDraw.Draw(im)
    for _ in range(9):
        x, y = r.randrange(3, 14), r.randrange(2, 14)
        d.line((8, 15, x, y), fill=(79, 33, 39, 255), width=2)
        d.line((8, 14, x, y), fill=(143, 51 + r.randrange(20), 57, 255))
        d.point((x, y), fill=(201, 76, 76, 255))
    im.save(OUT + "thornwood_thorns.png")

def thornwood_sapling():
    r = random.Random(98); im = Image.new("RGBA", (16, 16), (0, 0, 0, 0)); d = ImageDraw.Draw(im)
    d.line((7, 15, 8, 8, 8, 3), fill=(86, 37, 42, 255), width=2)
    for box in ((2, 3, 8, 8), (7, 1, 13, 7), (5, 6, 11, 10)):
        d.ellipse(box, fill=(131 + r.randrange(24), 43, 50, 255))
    for p in ((4, 4), (10, 3), (7, 7)): d.point(p, fill=(223, 76, 78, 255))
    im.save(OUT + "thornwood_sapling.png")

def mana_glass():
    r = random.Random(99); im = Image.new("RGBA", (16, 16))
    for x in range(16):
        for y in range(16):
            edge = x in (0, 15) or y in (0, 15); n = r.randint(-9, 9)
            c = (106, 72, 158) if edge else (156, 119, 204)
            if (x + y * 2) % 11 == 0: c = (207, 177, 244)
            im.putpixel((x, y), (clamp(c[0] + n), clamp(c[1] + n), clamp(c[2] + n), 185 if not edge else 225))
    im.save(OUT + "mana_glass.png")

def crystal_moss():
    r = random.Random(100); im = Image.new("RGBA", (16, 16))
    for x in range(16):
        for y in range(16):
            n = r.randint(-12, 12); c = (105, 82, 151) if (x + y) % 4 else (143, 114, 186)
            im.putpixel((x, y), (clamp(c[0] + n), clamp(c[1] + n), clamp(c[2] + n), 255))
    for p in ((2, 3), (7, 5), (12, 2), (4, 11), (10, 13), (14, 8)):
        im.putpixel(p, (229, 203, 255, 255))
        if p[0] < 15: im.putpixel((p[0] + 1, p[1]), (186, 152, 227, 255))
    im.save(OUT + "crystal_moss.png")

def mana_lamp():
    r = random.Random(101); im = Image.new("RGBA", (16, 16)); d = ImageDraw.Draw(im)
    for x in range(16):
        for y in range(16):
            n = r.randint(-8, 8); c = (65, 48, 94) if x in (0, 15) or y in (0, 15) else (121, 91, 164)
            im.putpixel((x, y), (clamp(c[0] + n), clamp(c[1] + n), clamp(c[2] + n), 255))
    d.rectangle((4, 4, 11, 11), fill=(176, 139, 234, 255))
    d.rectangle((6, 6, 9, 9), fill=(239, 222, 255, 255))
    im.save(OUT + "mana_lamp.png")

def mana_glass_mix_item():
    r = random.Random(103); im = Image.new("RGBA", (16, 16), (0, 0, 0, 0)); d = ImageDraw.Draw(im)
    d.polygon(((3, 5), (8, 2), (13, 5), (12, 12), (7, 14), (3, 11)), fill=(103, 78, 133, 255), outline=(58, 44, 78, 255))
    for x, y in ((5, 6), (8, 4), (10, 7), (6, 10), (9, 11)):
        n = r.randrange(16)
        im.putpixel((x, y), (clamp(173+n), clamp(138+n), clamp(215+n), 255))
    d.point((8, 7), fill=(243, 224, 255, 255))
    im.save("src/main/resources/assets/projectzero/textures/item/mana_glass_mix.png")

def stripped_thornwood_wood():
    # A bark-free version of the stripped log, with end grain on every face.
    r = random.Random(102); im = Image.new("RGBA", (16, 16))
    for x in range(16):
        for y in range(16):
            d = ((x - 7.5) ** 2 + (y - 7.5) ** 2) ** .5; n = r.randint(-5, 5)
            c = (133, 59, 62) if d > 7 else ((215, 133, 118) if int(d * .8) % 2 else (183, 101, 99))
            im.putpixel((x, y), (clamp(c[0] + n), clamp(c[1] + n), clamp(c[2] + n), 255))
    im.save(OUT + "stripped_thornwood_wood.png")

def blood_fibre_item():
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0)); d = ImageDraw.Draw(im)
    d.line((3, 12, 6, 8, 8, 10, 12, 4), fill=(99, 25, 31, 255), width=3)
    d.line((3, 11, 6, 7, 8, 9, 12, 3), fill=(222, 53, 66, 255), width=1)
    d.line((5, 13, 8, 9, 11, 10, 14, 6), fill=(244, 111, 111, 255), width=1)
    im.save("src/main/resources/assets/projectzero/textures/item/blood_fibre.png")

def thornwood_door_item():
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0)); d = ImageDraw.Draw(im)
    d.rectangle((4, 1, 11, 14), fill=(117, 42, 49, 255), outline=(61, 29, 34, 255))
    d.rectangle((6, 3, 9, 6), fill=(154, 57, 64, 255), outline=(76, 33, 38, 255))
    d.rectangle((6, 9, 9, 12), fill=(154, 57, 64, 255), outline=(76, 33, 38, 255))
    d.point((10, 8), fill=(233, 176, 113, 255))
    im.save("src/main/resources/assets/projectzero/textures/item/thornwood_door.png")

def salt_block():
    r = random.Random(104); im = Image.new("RGBA", (16, 16))
    for x in range(16):
        for y in range(16):
            n = r.randint(-11, 11); c = (222, 211, 203) if (x + y) % 4 else (207, 185, 182)
            if (x * 7 + y * 3) % 19 == 0: c = (244, 225, 223)
            im.putpixel((x, y), (clamp(c[0] + n), clamp(c[1] + n), clamp(c[2] + n), 255))
    for p in ((2, 3), (11, 5), (7, 10), (13, 13), (4, 14)):
        im.putpixel(p, (249, 230, 226, 255))
    im.save(OUT + "salt_block.png")

def polished_salt():
    r = random.Random(105); im = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            n = r.randint(-5, 5); c = (225, 214, 211) if (x // 4 + y // 4) % 2 else (213, 202, 202)
            if x in (0, 15) or y in (0, 15): c = (193, 177, 177)
            im.putpixel((x, y), (clamp(c[0] + n), clamp(c[1] + n), clamp(c[2] + n), 255))
    im.save(OUT + "polished_salt.png")

def salt_bricks():
    r = random.Random(106); im = Image.new("RGBA", (16, 16)); d = ImageDraw.Draw(im)
    for row, y in enumerate((0, 5, 10, 15)):
        shift = 0 if row % 2 else 4
        d.line((0, y, 15, y), fill=(104, 87, 91, 255))
        for x in range(shift, 16, 8): d.line((x, y, x, min(15, y + 5)), fill=(111, 93, 97, 255))
    for x in range(16):
        for y in range(16):
            if im.getpixel((x, y))[3] == 0:
                n = r.randint(-7, 7); c = (215, 196, 194)
                im.putpixel((x, y), (clamp(c[0] + n), clamp(c[1] + n), clamp(c[2] + n), 255))
    im.save(OUT + "salt_bricks.png")

def brine_reeds():
    r = random.Random(107); im = Image.new("RGBA", (16, 16), (0, 0, 0, 0)); d = ImageDraw.Draw(im)
    for x in (3, 6, 9, 12):
        top = r.randint(1, 7); color = (133 + r.randrange(20), 151 + r.randrange(18), 100, 255)
        d.line((8, 15, x, top), fill=(72, 94, 73, 255), width=2)
        d.line((8, 15, x, top), fill=color, width=1)
        if x in (6, 12): d.ellipse((x - 1, max(0, top - 3), x + 1, top + 1), fill=(168, 113, 84, 255))
    im.save(OUT + "brine_reeds.png")

def reed_basket():
    r = random.Random(108); im = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            edge = x < 2 or x > 13 or y < 2 or y > 13
            n = r.randint(-8, 8); c = (147, 123, 83) if (x + y) % 2 else (174, 149, 104)
            if edge: c = (116, 94, 65)
            im.putpixel((x, y), (clamp(c[0] + n), clamp(c[1] + n), clamp(c[2] + n), 255))
    im.save(OUT + "reed_basket.png")

def salt_item():
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0)); d = ImageDraw.Draw(im)
    d.polygon(((2, 9), (5, 4), (10, 2), (14, 7), (12, 13), (6, 14)), fill=(222, 210, 211, 255), outline=(139, 119, 126, 255))
    for p in ((5, 7), (9, 5), (10, 10), (7, 12)): d.point(p, fill=(251, 235, 235, 255))
    im.save("src/main/resources/assets/projectzero/textures/item/salt.png")

def salted_meat_item():
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0)); d = ImageDraw.Draw(im)
    d.polygon(((2, 5), (5, 2), (11, 3), (14, 7), (12, 13), (6, 14), (3, 11)), fill=(151, 73, 68, 255), outline=(77, 39, 41, 255))
    d.polygon(((5, 5), (9, 4), (12, 7), (10, 10), (6, 9)), fill=(193, 108, 95, 255))
    for p in ((4, 4), (8, 3), (12, 5), (5, 11), (10, 12)): d.point(p, fill=(242, 228, 218, 255))
    im.save("src/main/resources/assets/projectzero/textures/item/salted_meat.png")

def spirit_bamboo_block():
    r = random.Random(111); im = Image.new("RGBA", (16, 16))
    for y in range(16):
        node = y in (0, 1, 7, 8, 15)
        for x in range(16):
            n = r.randint(-7, 7)
            c = (145, 168, 91) if node else (181, 190, 112)
            im.putpixel((x, y), (clamp(c[0] + n), clamp(c[1] + n), clamp(c[2] + n), 255))
    im.save(OUT + "spirit_bamboo_block.png")

def spirit_bamboo_top():
    im = Image.new("RGBA", (16, 16)); d = ImageDraw.Draw(im)
    d.rectangle((0, 0, 15, 15), fill=(177, 185, 108, 255), outline=(121, 143, 78, 255))
    d.ellipse((2, 2, 13, 13), fill=(201, 198, 134, 255), outline=(142, 155, 90, 255))
    d.point((7, 6), fill=(225, 218, 155, 255)); d.point((10, 9), fill=(158, 169, 99, 255))
    im.save(OUT + "spirit_bamboo_top.png")

def spirit_bamboo_planks():
    r = random.Random(112); im = Image.new("RGBA", (16, 16)); d = ImageDraw.Draw(im)
    for y in (0, 7, 15): d.line((0, y, 15, y), fill=(121, 143, 83, 255))
    for y in range(16):
        for x in range(16):
            if im.getpixel((x, y))[3] == 0:
                n = r.randint(-8, 8); c = (183, 184, 117)
                im.putpixel((x, y), (clamp(c[0] + n), clamp(c[1] + n), clamp(c[2] + n), 255))
    for x in (3, 11): d.line((x, 2, x, 5), fill=(155, 158, 100, 255))
    im.save(OUT + "spirit_bamboo_planks.png")

def lotus_pad():
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0)); d = ImageDraw.Draw(im)
    d.polygon(((8, 15), (2, 12), (1, 7), (4, 3), (10, 2), (14, 5), (14, 11), (11, 14)), fill=(76, 137, 91, 255), outline=(40, 87, 63, 255))
    d.polygon(((8, 15), (7, 9), (10, 4), (14, 5), (14, 11), (11, 14)), fill=(95, 157, 104, 255))
    d.line((8, 15, 8, 7), fill=(143, 181, 112, 255)); d.line((8, 11, 4, 8), fill=(143, 181, 112, 255))
    im.save(OUT + "lotus_pad.png")

def flowering_lotus():
    im = Image.open(OUT + "lotus_pad.png").convert("RGBA"); d = ImageDraw.Draw(im)
    d.polygon(((7, 7), (5, 4), (7, 1), (9, 4), (8, 7)), fill=(242, 163, 191, 255), outline=(173, 92, 134, 255))
    d.polygon(((7, 6), (3, 5), (4, 2), (7, 4)), fill=(255, 202, 216, 255), outline=(184, 109, 147, 255))
    d.polygon(((8, 6), (10, 2), (13, 4), (10, 7)), fill=(248, 180, 204, 255), outline=(184, 109, 147, 255))
    d.point((8, 5), fill=(255, 230, 142, 255))
    im.save(OUT + "flowering_lotus.png")

def spirit_lantern():
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0)); d = ImageDraw.Draw(im)
    d.rectangle((6, 1, 9, 2), fill=(147, 151, 101, 255)); d.rectangle((4, 3, 11, 4), fill=(101, 119, 77, 255))
    d.rectangle((3, 5, 12, 11), fill=(117, 145, 95, 255), outline=(65, 87, 61, 255))
    d.rectangle((5, 6, 10, 10), fill=(239, 218, 148, 255)); d.rectangle((6, 7, 9, 9), fill=(255, 238, 181, 255))
    d.rectangle((4, 12, 11, 13), fill=(101, 119, 77, 255)); d.line((5, 14, 10, 14), fill=(147, 151, 101, 255))
    im.save(OUT + "spirit_lantern.png")

def spirit_bamboo_door_item():
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0)); d = ImageDraw.Draw(im)
    d.rectangle((4, 1, 11, 14), fill=(178, 185, 118, 255), outline=(95, 111, 69, 255))
    for y in (4, 8, 12): d.line((5, y, 10, y), fill=(139, 151, 91, 255))
    d.point((9, 7), fill=(235, 206, 126, 255))
    im.save("src/main/resources/assets/projectzero/textures/item/spirit_bamboo_door.png")

def spirit_bamboo_door_textures():
    for half, ys in (("bottom", (0, 5, 10, 15)), ("top", (0, 6, 12, 15))):
        im = Image.new("RGBA", (16, 16)); d = ImageDraw.Draw(im)
        d.rectangle((0, 0, 15, 15), fill=(177, 184, 115, 255))
        for y in ys: d.line((0, y, 15, y), fill=(112, 130, 78, 255))
        d.line((2, 1, 2, 14), fill=(194, 196, 135, 255)); d.line((13, 1, 13, 14), fill=(146, 158, 93, 255))
        if half == "bottom": d.point((11, 8), fill=(230, 197, 120, 255))
        im.save(OUT + f"spirit_bamboo_door_{half}.png")

def spirit_bamboo_trapdoor():
    im = Image.new("RGBA", (16, 16)); d = ImageDraw.Draw(im)
    d.rectangle((0, 0, 15, 15), fill=(173, 181, 111, 255), outline=(92, 109, 68, 255))
    for y in (3, 7, 11): d.line((1, y, 14, y), fill=(119, 137, 83, 255))
    d.rectangle((6, 6, 9, 9), fill=(214, 202, 137, 255), outline=(102, 122, 74, 255))
    im.save(OUT + "spirit_bamboo_trapdoor.png")

def pink_lotus_item():
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0)); d = ImageDraw.Draw(im)
    d.polygon(((8, 14), (5, 11), (3, 8), (5, 4), (8, 2), (11, 4), (13, 8), (11, 11)), fill=(244, 169, 197, 255), outline=(167, 82, 120, 255))
    d.polygon(((8, 12), (6, 8), (8, 4), (10, 8)), fill=(255, 211, 221, 255)); d.point((8, 8), fill=(255, 226, 139, 255))
    im.save("src/main/resources/assets/projectzero/textures/item/pink_lotus.png")

if __name__ == "__main__":
    glowcap_gills(); violet_cap()
    skywood_log(); skywood_log_top(); skywood_planks(); skywood_leaves()
    limestone(); baobab_log(); baobab_log_top(); baobab_planks()
    salt_crust(); mana_crystal_block()
    skywood_stripped_log(); skywood_stripped_log_top(); skywood_door_textures()
    skywood_trapdoor(); skywood_sapling(); skywood_door_item()
    baobab_stripped_log(); baobab_stripped_log_top(); baobab_door_textures()
    baobab_trapdoor(); baobab_sapling(); baobab_door_item()
    blood_grass(); thornwood_log(); thornwood_log_top(); thornwood_planks(); thornwood_stripped()
    stripped_thornwood_wood(); blood_fibre_item(); thornwood_door_item()
    salt_block(); polished_salt(); salt_bricks(); brine_reeds(); reed_basket(); salt_item(); salted_meat_item()
    spirit_bamboo_block(); spirit_bamboo_top(); spirit_bamboo_planks(); lotus_pad(); flowering_lotus(); spirit_lantern()
    spirit_bamboo_door_item(); spirit_bamboo_door_textures(); spirit_bamboo_trapdoor(); pink_lotus_item()
    thornwood_thorns(); thornwood_sapling(); mana_glass(); crystal_moss(); mana_lamp(); mana_glass_mix_item()
