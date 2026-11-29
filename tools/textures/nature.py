"""Generate nature block textures from the repo root: python tools/textures/nature.py."""
import random
from PIL import Image, ImageDraw
import shaped as shaped_art
import system_blocks as system_art
from pz_art import save as save_png

OUT = "src/main/resources/assets/projectzero/textures/block/"

def clamp(v): return max(0, min(255, int(v)))

def _close_texture_edges(im):
    """Join perimeter pixels so a full-block texture has no hard tile seam."""
    for i in range(16):
        im.putpixel((15,i),im.getpixel((0,i)))
        im.putpixel((i,15),im.getpixel((i,0)))
    return im

def glowcap_gills():
    im=Image.new("RGBA",(16,16),(25,75,99,255)); d=ImageDraw.Draw(im)
    for x in range(16):
        ridge=x%4 in (1,2)
        col=(87,198,203,255) if ridge else (37,115,139,255)
        d.line((x,0,x,15),fill=col)
        if ridge: d.line((x,2,x,5),fill=(177,239,222,255))
    d.rectangle((2,7,4,8),fill=(48,142,161,255)); d.rectangle((10,11,12,12),fill=(38,124,149,255))
    for p in ((3,4),(8,2),(12,6),(5,12)): d.point(p,fill=(230,255,229,255))
    save_png(_close_texture_edges(im), OUT + "glowcap_gills.png")

def violet_cap():
    im=Image.new("RGBA",(16,16),(89,48,129,255)); d=ImageDraw.Draw(im)
    d.polygon(((0,5),(2,2),(5,1),(8,3),(11,1),(14,3),(15,6),(13,9),(3,9)),fill=(132,72,168,255))
    d.polygon(((2,4),(5,2),(8,4),(11,2),(14,4),(14,6),(3,7)),fill=(188,112,202,255))
    d.line((1,7,13,7),fill=(92,51,135,255)); d.line((3,3,5,2),fill=(229,184,226,255))
    for p in ((4,4),(9,4),(12,5),(6,6)): d.point(p,fill=(248,219,223,255))
    save_png(_close_texture_edges(im), OUT + "violet_cap.png")

def _draw_log_side(base, shadow, highlight, grain, name):
    im = Image.new("RGBA", (16, 16), base)
    d = ImageDraw.Draw(im)
    for x in range(16):
        band = x % 8
        color = shadow if band in (0, 1, 7) else highlight if band in (3, 4) else base
        d.line((x, 0, x, 15), fill=color)
    for x in (2, 6, 10, 14):
        d.line((x, 2, x, 6), fill=grain)
        d.line((x + 1, 8, x + 1, 12), fill=grain)
    save_png(im, OUT + name)

def _draw_log_top(base, outer, inner, center, name):
    im = Image.new("RGBA", (16, 16), base); d = ImageDraw.Draw(im)
    d.rectangle((1, 1, 14, 14), outline=outer)
    d.rectangle((3, 3, 12, 12), outline=inner)
    d.rectangle((5, 5, 10, 10), outline=inner)
    d.rectangle((6, 6, 9, 9), fill=center)
    d.point((3, 2), fill=base); d.point((11, 13), fill=outer)
    save_png(im, OUT + name)

def _draw_planks(base, shade, light, seam, name):
    im = Image.new("RGBA", (16, 16), base); d = ImageDraw.Draw(im)
    for y in (3, 7, 11, 15): d.line((0, y, 15, y), fill=seam)
    for y, start in ((0, 0), (4, 6), (8, 2), (12, 9)):
        d.line((start, y, start, y + 2), fill=shade)
        d.line((start + 1, y, start + 1, y + 2), fill=light)
    d.line((2, 1, 5, 1), fill=light); d.line((10, 9, 13, 9), fill=shade)
    save_png(_close_texture_edges(im), OUT + name)

def _draw_door_pair(prefix, base, shade, light, panel, latch):
    for half in ("bottom", "top"):
        im = Image.new("RGBA", (16,16), base); d = ImageDraw.Draw(im)
        d.rectangle((1,0,14,15), fill=shade)
        d.rectangle((2,0,13,15), fill=base)
        d.rectangle((3,2,12,7), fill=panel)
        d.rectangle((3,9,12,14), fill=panel)
        d.rectangle((4,3,11,6), fill=base)
        d.rectangle((4,10,11,13), fill=base)
        d.line((2,0,13,0), fill=light); d.line((3,1,3,14), fill=light)
        d.line((4,4,11,4), fill=light); d.line((4,11,11,11), fill=light)
        y=8 if half=="bottom" else 15
        if y<16: d.point((11,y), fill=latch)
        save_png(im, OUT + f"{prefix}_{half}.png")

def _draw_trapdoor(name, base, shade, light, accent):
    im = Image.new("RGBA", (16,16), base); d = ImageDraw.Draw(im)
    d.rectangle((0,0,15,15), outline=shade)
    d.rectangle((1,1,14,14), outline=light)
    d.line((4,1,4,14), fill=shade); d.line((11,1,11,14), fill=shade)
    d.line((1,4,14,4), fill=light); d.line((1,11,14,11), fill=shade)
    d.rectangle((6,6,9,9), fill=accent)
    d.point((6,6), fill=light); d.point((9,9), fill=shade)
    save_png(im, OUT + name)

def _draw_sapling(name, stem, leaves, light):
    im=Image.new("RGBA",(16,16),(0,0,0,0)); d=ImageDraw.Draw(im)
    d.line((7,15,8,9,8,4),fill=stem,width=2)
    for box,color in zip(((2,3,7,8),(7,1,13,6),(5,6,11,10)),leaves): d.ellipse(box,fill=color)
    for point in ((4,4),(10,3),(7,7)): d.point(point,fill=light)
    save_png(im, OUT + name)

def skywood_log():
    """Pale silver bark with clustered sky-blue streaks."""
    _draw_log_side((188,205,220,255),(119,144,170,255),(225,232,238,255),(139,185,223,255),"skywood_log.png")

def skywood_log_top():
    _draw_log_top((206,219,230,255),(124,152,179,255),(147,181,211,255),(179,211,233,255),"skywood_log_top.png")

def skywood_planks():
    _draw_planks((176,203,224,255),(109,139,170,255),(215,229,239,255),(96,123,151,255),"skywood_planks.png")

def skywood_leaves():
    """Cutout blue-green foliage in clustered crown shapes."""
    im=Image.new("RGBA",(16,16),(0,0,0,0)); d=ImageDraw.Draw(im)
    for box,color in (((1,2,6,7),(50,111,145,255)),((5,1,12,6),(104,161,187,255)),
                      ((9,5,15,11),(64,130,159,255)),((2,9,8,14),(119,173,189,255)),
                      ((7,10,13,15),(72,139,165,255))): d.ellipse(box,fill=color)
    for x,y in ((4,3),(10,3),(12,7),(5,11),(9,13)):
        d.point((x,y),fill=(205,226,230,255)); d.point((x+1,y),fill=(238,242,227,255))
    save_png(im, OUT + "skywood_leaves.png")

def limestone():
    """Warm limestone cut by broad sediment bands and two quiet fossil chips."""
    im=Image.new("RGBA",(16,16),(192,184,166,255)); d=ImageDraw.Draw(im)
    d.rectangle((0,2,15,4),fill=(213,204,181,255)); d.line((0,5,15,5),fill=(150,143,136,255))
    d.rectangle((0,9,15,11),fill=(177,170,157,255)); d.line((0,12,15,12),fill=(224,211,185,255))
    d.polygon(((3,7),(4,6),(6,6),(7,7),(6,8),(4,8)),fill=(139,139,131,255))
    d.polygon(((10,14),(11,13),(13,13),(14,14),(13,15),(11,15)),fill=(156,150,138,255))
    save_png(_close_texture_edges(im), OUT + "limestone.png")

def baobab_log():
    """Broad grey-ochre folds with a sun-warmed highlight side."""
    _draw_log_side((157,132,106,255),(104,91,82,255),(194,165,128,255),(177,133,82,255),"baobab_log.png")

def baobab_log_top():
    _draw_log_top((183,153,118,255),(115,94,79,255),(136,107,82,255),(213,181,139,255),"baobab_log_top.png")

def baobab_planks():
    _draw_planks((190,157,118,255),(126,99,75,255),(220,190,148,255),(108,83,66,255),"baobab_planks.png")

def salt_crust():
    im=Image.new("RGBA",(16,16),(230,216,218,255)); d=ImageDraw.Draw(im)
    d.polygon(((0,1),(4,0),(7,2),(5,4),(1,5)),fill=(243,232,228,255))
    d.polygon(((8,0),(12,1),(15,0),(15,4),(11,5),(8,3)),fill=(217,204,211,255))
    d.polygon(((0,9),(4,7),(7,9),(6,13),(2,15),(0,14)),fill=(241,228,225,255))
    d.polygon(((9,8),(13,7),(15,9),(14,13),(11,15),(8,13)),fill=(211,198,207,255))
    d.line((0,6,4,5),fill=(180,162,181,255)); d.line((12,5,15,6),fill=(177,160,178,255))
    for p in ((3,2),(10,2),(5,10),(12,11)): d.point(p,fill=(255,247,229,255))
    save_png(_close_texture_edges(im), OUT + "salt_crust.png")

def mana_crystal_block():
    """Cold tuff-blue facets with a compact cyan-white inner seam."""
    im=Image.new("RGBA",(16,16),(64,111,158,255)); d=ImageDraw.Draw(im)
    d.polygon(((0,0),(6,0),(9,5),(5,9),(0,7)),fill=(100,163,201,255))
    d.polygon(((6,0),(12,0),(15,5),(10,8),(9,5)),fill=(160,208,229,255))
    d.polygon(((0,7),(5,9),(7,15),(1,15)),fill=(54,93,148,255))
    d.polygon(((5,9),(10,8),(15,12),(12,15),(7,15)),fill=(91,140,190,255))
    d.line((2,3,5,1),fill=(216,241,243,255)); d.line((7,10,9,9),fill=(78,222,239,255))
    d.point((8,9),fill=(237,255,251,255)); d.point((10,11),fill=(160,232,239,255))
    save_png(_close_texture_edges(im), OUT + "mana_crystal_block.png")

def skywood_stripped_log():
    _draw_log_side((204,213,217,255),(141,164,181,255),(232,231,214,255),(158,198,220,255),"stripped_skywood_log.png")

def skywood_stripped_log_top():
    _draw_log_top((201,211,214,255),(118,151,175,255),(153,183,202,255),(228,230,217,255),"stripped_skywood_log_top.png")

def skywood_door_textures():
    _draw_door_pair("skywood_door",(176,205,224,255),(97,132,164,255),(224,233,239,255),(121,166,196,255),(244,212,133,255))

def skywood_trapdoor():
    _draw_trapdoor("skywood_trapdoor.png",(175,202,221,255),(92,130,160,255),(224,234,239,255),(110,160,194,255))

def skywood_sapling():
    _draw_sapling("skywood_sapling.png",(112,141,151,255),((48,116,151,255),(83,151,177,255),(63,132,164,255)),(225,239,231,255))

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
    save_png(im, item_out + "skywood_door.png")

def baobab_stripped_log():
    _draw_log_side((197,168,128,255),(127,103,84,255),(224,195,151,255),(180,136,89,255),"stripped_baobab_log.png")

def baobab_stripped_log_top():
    _draw_log_top((191,162,128,255),(112,91,76,255),(151,118,88,255),(224,194,154,255),"stripped_baobab_log_top.png")

def baobab_door_textures():
    _draw_door_pair("baobab_door",(190,155,113,255),(109,80,64,255),(225,193,148,255),(142,112,81,255),(229,193,122,255))

def baobab_trapdoor():
    _draw_trapdoor("baobab_trapdoor.png",(190,156,114,255),(109,80,64,255),(225,193,148,255),(126,113,76,255))

def baobab_sapling():
    _draw_sapling("baobab_sapling.png",(119,91,65,255),((110,139,74,255),(151,166,89,255),(133,152,73,255)),(204,199,125,255))

def baobab_door_item():
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    d.rectangle((4, 1, 11, 14), fill=(179, 148, 116, 255), outline=(103, 77, 60, 255))
    d.rectangle((6, 3, 9, 6), fill=(133, 157, 98, 255), outline=(121, 94, 72, 255))
    d.rectangle((6, 9, 9, 12), fill=(133, 157, 98, 255), outline=(121, 94, 72, 255))
    d.point((10, 8), fill=(228, 194, 126, 255))
    save_png(im, "src/main/resources/assets/projectzero/textures/item/baobab_door.png")

def blood_grass():
    """Cutout crimson blades with dark roots and brighter blood-red edges."""
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    for points in (((1,15),(4,7),(5,2)),((4,15),(6,9),(3,5)),((7,15),(8,8),(9,1)),((10,15),(11,8),(14,4)),((13,15),(12,10),(15,7))):
        d.line(points, fill=(83,25,34,255), width=2)
        d.line(points, fill=(173,38,47,255), width=1)
        d.point(points[-1],fill=(244,83,83,255))
    d.polygon(((5,15),(7,11),(8,15)),fill=(106,27,34,255)); d.point((8,11),fill=(211,61,62,255))
    save_png(im, OUT + "blood_grass.png")

def thornwood_log():
    _draw_log_side((116,43,52,255),(57,31,41,255),(169,63,65,255),(205,94,82,255),"thornwood_log.png")

def thornwood_log_top():
    _draw_log_top((136,48,55,255),(65,33,40,255),(100,39,47,255),(188,78,75,255),"thornwood_log_top.png")

def thornwood_planks():
    _draw_planks((124,48,56,255),(65,33,42,255),(165,70,72,255),(58,32,40,255),"thornwood_planks.png")

def thornwood_stripped():
    _draw_log_side((172,92,85,255),(99,53,57,255),(209,136,116,255),(191,94,87,255),"stripped_thornwood_log.png")
    _draw_log_top((162,79,74,255),(83,43,49,255),(130,62,63,255),(215,139,119,255),"stripped_thornwood_log_top.png")


def thornwood_sapling():
    _draw_sapling("thornwood_sapling.png",(76,37,43,255),((113,39,49,255),(158,54,58,255),(132,44,50,255)),(231,116,92,255))

def mana_glass():
    im=Image.new("RGBA",(16,16),(129,93,181,164)); d=ImageDraw.Draw(im)
    d.polygon(((0,0),(3,0),(1,4),(0,8)),fill=(212,191,244,220))
    d.polygon(((15,2),(11,6),(9,11),(15,8)),fill=(98,70,155,192))
    d.polygon(((3,4),(7,2),(10,5),(7,9),(4,8)),fill=(160,126,211,174))
    d.line((2,1,5,0),fill=(244,232,255,245)); d.line((4,11,7,13),fill=(110,211,225,215))
    d.point((8,7),fill=(228,244,255,235)); d.line((0,15,3,14),fill=(194,163,229,210))
    save_png(_close_texture_edges(im), OUT + "mana_glass.png")

def crystal_moss():
    im=Image.new("RGBA",(16,16),(76,67,117,255)); d=ImageDraw.Draw(im)
    for box,color in (((0,0,6,5),(110,84,155,255)),((5,1,11,6),(133,95,177,255)),((10,5,15,10),(91,74,145,255)),((1,9,7,15),(124,91,162,255)),((7,10,13,15),(81,74,132,255))): d.ellipse(box,fill=color)
    for x,y in ((3,2),(8,4),(12,7),(5,11),(10,12)):
        d.point((x,y),fill=(93,222,237,255)); d.point((x+1,y),fill=(220,239,255,255))
    save_png(_close_texture_edges(im), OUT + "crystal_moss.png")


def mana_glass_mix_item():
    r = random.Random(103); im = Image.new("RGBA", (16, 16), (0, 0, 0, 0)); d = ImageDraw.Draw(im)
    d.polygon(((3, 5), (8, 2), (13, 5), (12, 12), (7, 14), (3, 11)), fill=(103, 78, 133, 255), outline=(58, 44, 78, 255))
    for x, y in ((5, 6), (8, 4), (10, 7), (6, 10), (9, 11)):
        n = r.randrange(16)
        im.putpixel((x, y), (clamp(173+n), clamp(138+n), clamp(215+n), 255))
    d.point((8, 7), fill=(243, 224, 255, 255))
    save_png(im, "src/main/resources/assets/projectzero/textures/item/mana_glass_mix.png")

def stripped_thornwood_wood():
    im = Image.new("RGBA", (16, 16), (162,79,74,255)); d=ImageDraw.Draw(im)
    d.rectangle((1,1,14,14),outline=(83,43,49,255)); d.rectangle((3,3,12,12),outline=(130,62,63,255))
    d.rectangle((5,5,10,10),outline=(215,139,119,255)); d.rectangle((6,6,9,9),fill=(185,105,93,255))
    save_png(im, OUT + "stripped_thornwood_wood.png")

def blood_fibre_item():
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0)); d = ImageDraw.Draw(im)
    d.line((3, 12, 6, 8, 8, 10, 12, 4), fill=(99, 25, 31, 255), width=3)
    d.line((3, 11, 6, 7, 8, 9, 12, 3), fill=(222, 53, 66, 255), width=1)
    d.line((5, 13, 8, 9, 11, 10, 14, 6), fill=(244, 111, 111, 255), width=1)
    save_png(im, "src/main/resources/assets/projectzero/textures/item/blood_fibre.png")

def thornwood_door_item():
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0)); d = ImageDraw.Draw(im)
    d.rectangle((4, 1, 11, 14), fill=(117, 42, 49, 255), outline=(61, 29, 34, 255))
    d.rectangle((6, 3, 9, 6), fill=(154, 57, 64, 255), outline=(76, 33, 38, 255))
    d.rectangle((6, 9, 9, 12), fill=(154, 57, 64, 255), outline=(76, 33, 38, 255))
    d.point((10, 8), fill=(233, 176, 113, 255))
    save_png(im, "src/main/resources/assets/projectzero/textures/item/thornwood_door.png")

def salt_block():
    im=Image.new("RGBA",(16,16),(221,203,205,255)); d=ImageDraw.Draw(im)
    d.polygon(((0,1),(5,0),(9,2),(6,5),(1,5)),fill=(241,222,217,255))
    d.polygon(((8,0),(14,1),(15,4),(12,6),(9,4)),fill=(209,187,195,255))
    d.polygon(((1,9),(5,7),(8,9),(6,13),(2,14)),fill=(234,216,213,255))
    d.polygon(((9,8),(13,7),(15,9),(14,14),(10,15),(8,12)),fill=(198,179,192,255))
    d.line((2,2,4,1),fill=(255,242,226,255)); d.line((11,10,13,9),fill=(225,208,222,255))
    save_png(_close_texture_edges(im), OUT + "salt_block.png")

def polished_salt():
    im=Image.new("RGBA",(16,16),(218,207,211,255)); d=ImageDraw.Draw(im)
    d.polygon(((0,0),(8,0),(4,4),(0,5)),fill=(241,231,224,255))
    d.polygon(((8,0),(15,0),(15,7),(11,6)),fill=(205,190,207,255))
    d.polygon(((0,5),(4,4),(9,8),(5,11),(0,9)),fill=(223,211,218,255))
    d.polygon(((9,7),(15,7),(15,15),(10,14),(7,11)),fill=(193,180,202,255))
    d.line((2,1,6,1),fill=(255,247,229,255)); d.point((11,9),fill=(143,202,224,255))
    save_png(_close_texture_edges(im), OUT + "polished_salt.png")

def salt_bricks():
    im=Image.new("RGBA",(16,16),(193,173,185,255)); d=ImageDraw.Draw(im)
    d.rectangle((0,1,7,4),fill=(228,211,209,255)); d.rectangle((9,1,15,4),fill=(216,198,204,255))
    d.rectangle((0,6,3,9),fill=(217,199,202,255)); d.rectangle((5,6,15,9),fill=(235,219,211,255))
    d.rectangle((0,11,7,14),fill=(222,203,205,255)); d.rectangle((9,11,15,14),fill=(206,188,198,255))
    for y in (0,5,10,15): d.line((0,y,15,y),fill=(127,110,127,255))
    d.line((8,0,8,5),fill=(127,110,127,255)); d.line((4,5,4,10),fill=(127,110,127,255)); d.line((8,10,8,15),fill=(127,110,127,255))
    save_png(_close_texture_edges(im), OUT + "salt_bricks.png")



def salt_item():
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0)); d = ImageDraw.Draw(im)
    d.polygon(((2, 9), (5, 4), (10, 2), (14, 7), (12, 13), (6, 14)), fill=(222, 210, 211, 255), outline=(139, 119, 126, 255))
    for p in ((5, 7), (9, 5), (10, 10), (7, 12)): d.point(p, fill=(251, 235, 235, 255))
    save_png(im, "src/main/resources/assets/projectzero/textures/item/salt.png")

def salted_meat_item():
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0)); d = ImageDraw.Draw(im)
    d.polygon(((2, 5), (5, 2), (11, 3), (14, 7), (12, 13), (6, 14), (3, 11)), fill=(151, 73, 68, 255), outline=(77, 39, 41, 255))
    d.polygon(((5, 5), (9, 4), (12, 7), (10, 10), (6, 9)), fill=(193, 108, 95, 255))
    for p in ((4, 4), (8, 3), (12, 5), (5, 11), (10, 12)): d.point(p, fill=(242, 228, 218, 255))
    save_png(im, "src/main/resources/assets/projectzero/textures/item/salted_meat.png")

def spirit_bamboo_block():
    im = Image.new("RGBA", (16, 16), (176,193,136,255)); d = ImageDraw.Draw(im)
    d.rectangle((0,0,15,1),fill=(98,132,83,255)); d.rectangle((0,2,15,2),fill=(211,214,157,255))
    d.rectangle((0,7,15,8),fill=(111,143,85,255)); d.line((0,6,15,6),fill=(217,220,165,255))
    d.line((0,9,15,9),fill=(205,210,151,255)); d.rectangle((0,14,15,15),fill=(104,137,81,255))
    d.line((3,3,3,5),fill=(145,174,112,255)); d.line((11,10,11,13),fill=(142,169,105,255))
    save_png(_close_texture_edges(im), OUT + "spirit_bamboo_block.png")

def spirit_bamboo_top():
    im = Image.new("RGBA", (16, 16), (163,184,125,255)); d = ImageDraw.Draw(im)
    d.rectangle((1,1,14,14),outline=(83,124,78,255)); d.rectangle((3,3,12,12),outline=(205,205,145,255))
    d.rectangle((5,5,10,10),outline=(129,161,100,255)); d.rectangle((7,7,8,8),fill=(224,217,157,255))
    d.line((2,2,5,2),fill=(224,223,166,255)); d.point((11,12),fill=(105,143,86,255))
    save_png(im, OUT + "spirit_bamboo_top.png")

def spirit_bamboo_planks():
    _draw_planks((184,192,130,255),(116,143,88,255),(221,219,153,255),(98,129,79,255),"spirit_bamboo_planks.png")




def spirit_bamboo_door_item():
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0)); d = ImageDraw.Draw(im)
    d.rectangle((4, 1, 11, 14), fill=(178, 185, 118, 255), outline=(95, 111, 69, 255))
    for y in (4, 8, 12): d.line((5, y, 10, y), fill=(139, 151, 91, 255))
    d.point((9, 7), fill=(235, 206, 126, 255))
    save_png(im, "src/main/resources/assets/projectzero/textures/item/spirit_bamboo_door.png")

def spirit_bamboo_door_textures():
    _draw_door_pair("spirit_bamboo_door",(181,196,139,255),(103,132,84,255),(224,223,168,255),(143,170,111,255),(239,204,123,255))

def spirit_bamboo_trapdoor():
    _draw_trapdoor("spirit_bamboo_trapdoor.png",(181,196,139,255),(98,129,78,255),(225,222,164,255),(213,192,121,255))

def pink_lotus_item():
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0)); d = ImageDraw.Draw(im)
    d.polygon(((8, 14), (5, 11), (3, 8), (5, 4), (8, 2), (11, 4), (13, 8), (11, 11)), fill=(244, 169, 197, 255), outline=(167, 82, 120, 255))
    d.polygon(((8, 12), (6, 8), (8, 4), (10, 8)), fill=(255, 211, 221, 255)); d.point((8, 8), fill=(255, 226, 139, 255))
    save_png(im, "src/main/resources/assets/projectzero/textures/item/pink_lotus.png")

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
    salt_block(); polished_salt(); salt_bricks(); salt_item(); salted_meat_item()
    spirit_bamboo_block(); spirit_bamboo_top(); spirit_bamboo_planks()
    spirit_bamboo_door_item(); spirit_bamboo_door_textures(); spirit_bamboo_trapdoor(); pink_lotus_item()
    thornwood_sapling(); mana_glass(); crystal_moss(); mana_glass_mix_item()
    shaped_art.generate()
    system_art.generate()
