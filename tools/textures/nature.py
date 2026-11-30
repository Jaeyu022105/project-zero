"""Generate nature block textures from the repo root: python tools/textures/nature.py."""
import random
from pathlib import Path
from PIL import Image, ImageDraw
import shaped as shaped_art
import system_blocks as system_art
import backpacks as backpack_art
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
    # A fleshy, asymmetric mushroom cap with its own side art on every face.
    side_pal=(87,42,119,255)
    def side_texture(name, variant):
        im=Image.new("RGBA",(16,16),side_pal); d=ImageDraw.Draw(im)
        d.rectangle((0,0,15,3),fill=(157,91,166,255))
        d.line((0,3,15,3),fill=(218,164,196,255)); d.line((0,4,15,4),fill=(113,63,139,255))
        d.polygon(((0,5),(4,4),(7,6),(11,5),(15,7),(15,13),(11,14),(7,12),(3,15),(0,13)),fill=(105,55,143,255))
        if variant==0:
            d.polygon(((1,7),(5,5),(8,8),(6,12),(2,13)),fill=(137,74,169,255)); d.line((9,6,13,8),fill=(196,125,190,255))
            for p in ((3,8),(5,10),(11,7),(13,11)): d.point(p,fill=(237,194,214,255))
        elif variant==1:
            d.polygon(((0,6),(4,5),(6,9),(3,12),(0,11)),fill=(126,68,161,255)); d.line((8,5,8,12),fill=(193,133,195,255))
            d.ellipse((10,7,13,10),fill=(173,101,178,255)); d.point((11,8),fill=(244,212,219,255))
        elif variant==2:
            d.polygon(((2,5),(6,6),(8,10),(5,14),(2,12)),fill=(122,62,155,255)); d.polygon(((9,6),(14,5),(15,10),(11,12)),fill=(146,77,163,255))
            d.line((3,8,6,7),fill=(216,165,202,255)); d.point((12,9),fill=(245,219,225,255))
        else:
            d.polygon(((0,7),(4,5),(7,8),(5,12),(1,14)),fill=(130,67,157,255)); d.line((9,6,13,9,10,12),fill=(199,139,190,255))
            for p in ((2,9),(4,11),(12,7),(14,11)): d.point(p,fill=(231,184,212,255))
        d.line((0,14,3,15),fill=(67,38,103,255)); d.point((14,14),fill=(79,43,111,255))
        save_png(_close_texture_edges(im),OUT+f"violet_cap_{name}.png")
    side_texture("north",0); side_texture("east",1); side_texture("south",2); side_texture("west",3)
    top=Image.new("RGBA",(16,16),(105,58,141,255)); d=ImageDraw.Draw(top)
    d.polygon(((0,2),(4,0),(10,1),(14,0),(15,4),(12,7),(15,11),(11,15),(5,14),(1,15),(0,10),(3,7)),fill=(133,76,165,255))
    d.polygon(((1,2),(5,1),(8,3),(6,6),(2,7)),fill=(170,103,184,255)); d.polygon(((9,1),(13,2),(14,5),(11,7),(8,5)),fill=(151,87,177,255))
    d.polygon(((1,9),(4,7),(8,9),(7,13),(3,14)),fill=(115,66,151,255)); d.polygon(((9,8),(13,6),(15,10),(12,14),(8,13)),fill=(160,91,174,255))
    for p,c in (((4,3),(239,200,222,255)),((11,3),(220,172,213,255)),((5,10),(199,143,201,255)),((12,11),(244,216,226,255)),((8,7),(232,190,219,255))): d.point(p,fill=c)
    save_png(_close_texture_edges(top),OUT+"violet_cap_top.png")
    bottom=Image.new("RGBA",(16,16),(65,37,94,255)); d=ImageDraw.Draw(bottom)
    # Gill ribs converge off-center like a real underside, rather than repeated rings.
    for end in ((0,1),(3,0),(6,0),(10,0),(14,1),(15,5),(15,10),(14,15),(10,15),(6,15),(2,14),(0,10),(0,6)):
        d.line((7,7,*end),fill=(143,95,164,255))
    d.ellipse((5,5,9,9),fill=(106,60,130,255)); d.point((7,6),fill=(184,133,182,255))
    for p in ((2,4),(12,5),(4,12),(11,12)): d.point(p,fill=(177,128,177,255))
    save_png(_close_texture_edges(bottom),OUT+"violet_cap_bottom.png")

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

def _draw_species_door(prefix, kind):
    palettes={"sky":((188,211,226,255),(102,137,165,255),(231,239,241,255),(107,169,199,255)),"baobab":((178,139,96,255),(96,69,53,255),(218,179,124,255),(139,105,70,255)),"bamboo":((182,198,137,255),(93,119,71,255),(226,225,164,255),(136,163,98,255)),"thorn":((124,44,53,255),(55,30,39,255),(207,78,72,255),(91,34,44,255))}
    base,shade,light,panel=palettes[kind]
    for half in ("bottom","top"):
        im=Image.new("RGBA",(16,16),base); d=ImageDraw.Draw(im); d.rectangle((1,0,14,15),fill=shade); d.rectangle((2,0,13,15),fill=base)
        if kind=="sky":
            d.rectangle((4,1,11,14),fill=(78,115,149,255)); d.rectangle((5,1,10,14),fill=panel); d.line((7,1,7,14),fill=(211,243,248,255)); d.line((9,1,9,14),fill=(126,205,224,255))
            for y in (3,7,11,14): d.line((5,y,10,y),fill=(187,223,234,255))
        elif kind=="baobab":
            d.rectangle((4,1,11,14),fill=panel); d.ellipse((5,1,10,6),outline=light); d.ellipse((5,8,10,13),outline=light); d.ellipse((6,2,9,5),outline=shade); d.ellipse((6,9,9,12),outline=shade); d.line((3,0,3,15),fill=(206,158,101,255)); d.line((12,0,12,15),fill=(206,158,101,255))
        elif kind=="bamboo":
            d.rectangle((3,0,12,15),fill=(143,169,101,255))
            for y in (3,7,11,15): d.rectangle((4,y-2,11,min(15,y)),fill=panel); d.line((4,y-2,11,y-2),fill=light)
            for x in (6,9): d.line((x,0,x,15),fill=(182,198,137,255))
        else:
            d.rectangle((4,1,11,14),fill=(72,31,41,255)); d.line((4,2,11,6,5,10,11,14),fill=light,width=2); d.line((11,1,5,5,11,9,4,14),fill=(154,49,58,255),width=2)
            for x,y in ((5,3),(10,5),(6,9),(10,12)): d.polygon(((x,y),(x-2,y-2),(x+1,y-1)),fill=(238,105,79,255))
        d.point((12,8 if half=="bottom" else 15),fill=(246,210,130,255))
        save_png(im,OUT+f"{prefix}_{half}.png")

def thornwood_door_textures(): _draw_species_door("thornwood_door","thorn")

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
    im=Image.new("RGBA",(16,16),(190,207,220,255)); d=ImageDraw.Draw(im)
    for x in (0,6,12): d.line((x,0,x,15),fill=(132,157,181,255)); d.line((x+1,0,x+1,15),fill=(223,231,235,255))
    d.line((3,0,2,3,3,6,2,9,3,12,2,15),fill=(119,177,211,255)); d.line((9,0,10,4,9,7,10,11,9,15),fill=(149,195,222,255))
    d.point((4,4),fill=(237,244,241,255)); d.point((14,10),fill=(237,244,241,255)); save_png(im,OUT+"skywood_log.png")

def skywood_log_top():
    im=Image.new("RGBA",(16,16),(197,215,228,255)); d=ImageDraw.Draw(im)
    d.polygon(((0,0),(9,0),(13,3),(11,7),(15,10),(11,15),(4,15),(1,11),(4,7),(0,4)),fill=(144,173,199,255))
    d.polygon(((3,2),(9,1),(12,4),(9,7),(12,10),(9,13),(5,13),(3,10),(6,7),(3,5)),fill=(209,225,234,255))
    d.line((2,3,5,2),fill=(238,247,245,255)); d.point((8,8),fill=(122,191,222,255)); save_png(im,OUT+"skywood_log_top.png")

def skywood_planks():
    _draw_planks((176,203,224,255),(109,139,170,255),(215,229,239,255),(96,123,151,255),"skywood_planks.png")

def skywood_leaves():
    """Dense, cloud-like blue-green canopy with silver leaf clusters and a few gaps."""
    im=Image.new("RGBA",(16,16),(0,0,0,0)); d=ImageDraw.Draw(im)
    d.polygon(((3,0),(6,1),(8,0),(11,1),(14,0),(16,3),(15,6),(16,9),(13,11),(15,14),(11,16),(8,14),(5,16),(2,14),(0,11),(2,8),(0,5)),fill=(35,83,91,255))
    for pts,c in ((((1,3),(5,1),(7,3),(6,6),(2,7)),(54,121,125,255)),(((8,1),(12,2),(14,4),(12,7),(8,6)),(70,141,145,255)),(((2,8),(6,6),(9,8),(8,12),(4,13)),(43,102,111,255)),(((9,8),(13,6),(15,9),(13,13),(9,14)),(58,122,129,255)),(((5,11),(8,9),(11,12),(10,15),(6,15)),(79,145,145,255))): d.polygon(pts,fill=c)
    d.line((2,5,4,3,6,3),fill=(117,178,174,255)); d.line((9,4,11,3,13,4),fill=(126,190,183,255)); d.line((4,11,6,9,8,10),fill=(112,170,163,255))
    for p,c in (((3,4),(177,219,204,255)),((10,3),(193,228,213,255)),((6,8),(155,203,195,255)),((12,9),(178,215,198,255)),((8,13),(205,230,205,255)),((1,9),(116,173,172,255))): d.point(p,fill=c)
    for p in ((7,5),(14,7),(3,13),(11,11)): d.point(p,fill=(0,0,0,0))
    for box in ((3,2,4,3),(11,2,12,3),(2,9,3,10),(10,10,11,11),(6,12,7,13),(13,5,14,6),(5,6,5,7),(4,4,5,5),(9,5,10,6),(6,9,7,10),(12,11,13,12),(2,11,3,12),(9,1,10,2)):
        d.rectangle(box,fill=(0,0,0,0))
    save_png(im,OUT+"skywood_leaves.png")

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
    im=Image.new("RGBA",(16,16),(157,132,106,255)); d=ImageDraw.Draw(im)
    d.polygon(((0,0),(4,0),(6,3),(4,6),(6,10),(3,15),(0,15)),fill=(114,99,88,255))
    d.polygon(((6,0),(9,0),(11,4),(9,7),(11,11),(9,15),(5,15),(7,11),(5,7),(7,3)),fill=(190,161,124,255))
    d.polygon(((13,0),(16,0),(16,15),(12,15),(14,12),(12,8),(14,4)),fill=(126,108,91,255))
    d.line((2,1,3,4,2,7,4,10,3,14),fill=(221,189,145,255)); d.line((10,2,9,5,11,8,9,12,10,14),fill=(218,177,124,255))
    d.point((5,12),fill=(84,78,73,255)); d.point((14,6),fill=(231,197,151,255)); save_png(im,OUT+"baobab_log.png")

def baobab_log_top():
    im=Image.new("RGBA",(16,16),(158,131,102,255)); d=ImageDraw.Draw(im)
    d.ellipse((1,1,14,14),fill=(119,102,87,255)); d.ellipse((3,3,12,12),fill=(184,153,113,255))
    d.ellipse((5,4,10,11),fill=(137,113,86,255)); d.ellipse((6,5,9,10),fill=(211,178,132,255))
    d.line((2,3,4,2),fill=(226,194,151,255)); d.point((11,12),fill=(93,82,74,255)); save_png(im,OUT+"baobab_log_top.png")

def baobab_planks():
    im=Image.new("RGBA",(16,16),(190,157,118,255)); d=ImageDraw.Draw(im)
    for y in (0,5,10,15): d.line((0,y,15,y),fill=(103,82,69,255))
    d.rectangle((2,1,7,3),fill=(213,181,139,255)); d.rectangle((10,1,14,3),fill=(173,139,104,255))
    d.rectangle((0,6,4,8),fill=(165,132,100,255)); d.rectangle((7,6,13,8),fill=(219,184,138,255))
    d.rectangle((3,11,9,13),fill=(207,172,129,255)); d.rectangle((12,11,15,13),fill=(160,126,96,255))
    d.ellipse((5,6,6,8),fill=(113,88,69,255)); d.line((1,2,3,2),fill=(239,211,163,255)); save_png(_close_texture_edges(im),OUT+"baobab_planks.png")

def salt_crust():
    """Dry, chalky salt crust over dark cracked earth with jagged white deposits."""
    im=Image.new("RGBA",(16,16),(119,111,119,255)); d=ImageDraw.Draw(im)
    d.polygon(((0,0),(6,0),(8,2),(5,4),(2,3)),fill=(196,187,183,255))
    d.polygon(((8,0),(13,1),(15,0),(15,5),(12,6),(9,4)),fill=(218,210,197,255))
    d.polygon(((0,7),(3,5),(7,7),(6,10),(2,11),(0,10)),fill=(164,151,155,255))
    d.polygon(((7,6),(11,5),(15,7),(14,10),(10,11),(8,9)),fill=(202,193,190,255))
    d.polygon(((0,13),(3,11),(7,12),(8,15),(0,15)),fill=(190,180,179,255))
    d.polygon(((8,12),(11,10),(15,12),(15,15),(10,15)),fill=(222,216,200,255))
    # Hairline desiccation cracks, with broken crystal bloom along the ridges.
    d.line((2,0,3,3,1,6,3,8,2,11,4,14),fill=(95,88,102,255))
    d.line((10,1,9,4,11,6,9,9,11,12),fill=(130,118,132,255))
    d.line((4,3,7,4),fill=(250,244,224,255),width=2); d.line((11,8,14,8),fill=(250,246,226,255),width=2)
    for p in ((5,2),(6,3),(12,2),(13,3),(4,7),(12,7),(5,13),(13,13)): d.point(p,fill=(255,250,228,255))
    save_png(_close_texture_edges(im),OUT+"salt_crust.png")

def mana_crystal_block():
    """Raw mana ore: dark host rock split by a few large, embedded cyan crystal seams."""
    im=Image.new("RGBA",(16,16),(31,48,72,255)); d=ImageDraw.Draw(im)
    d.polygon(((0,0),(5,0),(8,3),(5,6),(1,5)),fill=(46,68,91,255))
    d.polygon(((8,0),(13,1),(15,4),(12,7),(8,5)),fill=(25,42,68,255))
    d.polygon(((0,8),(4,6),(7,9),(5,14),(1,15)),fill=(24,39,65,255))
    d.polygon(((8,9),(12,7),(15,9),(15,15),(10,14),(7,12)),fill=(40,52,80,255))
    # One broad crystal vein with uneven, connected facets rather than a repeating shard tile.
    d.polygon(((0,5),(4,4),(7,6),(8,9),(5,11),(2,9)),fill=(47,132,176,255))
    d.polygon(((2,5),(4,4),(6,6),(5,8),(3,8)),fill=(105,206,225,255))
    d.polygon(((5,8),(8,7),(10,9),(9,12),(6,12),(4,10)),fill=(37,98,153,255))
    d.polygon(((8,10),(11,8),(14,10),(13,13),(10,14)),fill=(67,160,194,255))
    d.line((0,6,3,5,5,7,7,7),fill=(159,235,239,255)); d.line((6,10,8,9,10,11,13,10),fill=(129,224,235,255))
    d.point((4,6),fill=(230,255,246,255)); d.point((11,11),fill=(205,251,244,255))
    for p in ((0,2),(7,1),(12,4),(1,12),(14,6),(4,14)): d.point(p,fill=(74,83,102,255))
    save_png(_close_texture_edges(im),OUT+"mana_crystal_block.png")

def skywood_stripped_log():
    _draw_log_side((204,213,217,255),(141,164,181,255),(232,231,214,255),(158,198,220,255),"stripped_skywood_log.png")

def skywood_stripped_log_top():
    _draw_log_top((201,211,214,255),(118,151,175,255),(153,183,202,255),(228,230,217,255),"stripped_skywood_log_top.png")

def skywood_door_textures(): _draw_species_door("skywood_door","sky")

def skywood_trapdoor():
    _draw_trapdoor("skywood_trapdoor.png",(175,202,221,255),(92,130,160,255),(224,234,239,255),(110,160,194,255))

def skywood_sapling():
    im=Image.new("RGBA",(16,16),(0,0,0,0)); d=ImageDraw.Draw(im)
    d.line((8,15,8,5),fill=(118,150,158,255),width=2); d.line((8,8,4,4,2,1),fill=(53,126,159,255),width=2)
    d.line((8,7,11,3,14,1),fill=(81,163,190,255),width=2); d.line((8,11,5,9,2,8),fill=(54,132,158,255),width=2)
    for p in ((2,1),(14,1),(2,8),(12,3),(4,4)): d.point(p,fill=(214,241,236,255))
    save_png(im,OUT+"skywood_sapling.png")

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

def baobab_door_textures(): _draw_species_door("baobab_door","baobab")

def baobab_trapdoor():
    _draw_trapdoor("baobab_trapdoor.png",(190,156,114,255),(109,80,64,255),(225,193,148,255),(126,113,76,255))

def baobab_sapling():
    im=Image.new("RGBA",(16,16),(0,0,0,0)); d=ImageDraw.Draw(im)
    d.rectangle((6,8,9,15),fill=(119,88,62,255)); d.rectangle((5,11,10,13),fill=(157,117,77,255))
    d.ellipse((1,1,14,9),fill=(94,119,55,255)); d.ellipse((3,0,12,7),fill=(139,151,66,255)); d.rectangle((2,5,13,8),fill=(116,137,60,255))
    for p in ((4,3),(8,2),(11,5),(6,7),(12,3)): d.point(p,fill=(204,194,105,255))
    save_png(im,OUT+"baobab_sapling.png")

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
    """Deep red-brown bark with long ridges and narrow growth fissures."""
    im=Image.new("RGBA",(16,16),(78,38,42,255)); d=ImageDraw.Draw(im)
    for x,c in ((0,(53,32,38,255)),(2,(112,47,50,255)),(4,(69,35,41,255)),(7,(132,53,53,255)),(10,(72,34,40,255)),(13,(112,43,48,255)),(15,(55,31,37,255))):
        d.line((x,0,x,15),fill=c,width=2 if x in (2,7,13) else 1)
    d.line((1,0,2,3,1,6,2,10,1,15),fill=(172,64,60,255))
    d.line((5,0,5,4,6,6,5,11,6,15),fill=(43,29,36,255))
    d.line((9,0,8,4,9,7,8,11,9,15),fill=(155,53,56,255))
    d.line((12,1,11,4,12,8,11,12,12,15),fill=(43,29,36,255))
    d.polygon(((3,5),(5,4),(6,6),(5,8),(3,7)),fill=(87,38,43,255)); d.line((3,6,5,5),fill=(188,72,62,255))
    d.point((10,3),fill=(219,91,70,255)); d.point((14,11),fill=(160,52,54,255))
    save_png(_close_texture_edges(im),OUT+"thornwood_log.png")

def thornwood_log_top():
    """Cut end grain with irregular concentric rings and a dark heartwood knot."""
    im=Image.new("RGBA",(16,16),(95,43,47,255)); d=ImageDraw.Draw(im)
    d.ellipse((0,0,15,15),fill=(67,34,40,255)); d.ellipse((1,1,14,14),fill=(139,52,54,255))
    d.ellipse((3,2,12,13),fill=(78,37,43,255)); d.ellipse((4,3,11,12),fill=(163,64,60,255))
    d.ellipse((6,5,10,11),fill=(89,39,44,255)); d.ellipse((7,6,9,10),fill=(55,31,38,255))
    d.arc((1,1,14,14),205,330,fill=(218,95,74,255)); d.arc((3,2,12,13),20,145,fill=(202,76,65,255))
    d.line((0,7,2,6),fill=(43,30,36,255)); d.line((13,10,15,9),fill=(47,30,37,255))
    d.point((8,8),fill=(194,74,63,255)); d.point((9,7),fill=(230,119,84,255))
    save_png(_close_texture_edges(im),OUT+"thornwood_log_top.png")

def thornwood_planks():
    im=Image.new("RGBA",(16,16),(95,39,49,255)); d=ImageDraw.Draw(im)
    for y in (0,5,10,15): d.line((0,y,15,y),fill=(48,28,37,255))
    d.polygon(((1,1),(7,1),(5,4),(2,4)),fill=(139,48,57,255)); d.polygon(((9,1),(14,1),(13,4),(8,4)),fill=(77,33,43,255))
    d.polygon(((0,6),(5,6),(4,9),(1,9)),fill=(72,31,42,255)); d.polygon(((7,6),(14,6),(15,9),(9,9)),fill=(145,52,58,255))
    d.polygon(((2,11),(9,11),(7,14),(3,14)),fill=(126,45,54,255)); d.polygon(((12,11),(15,11),(14,14),(11,14)),fill=(70,31,42,255))
    d.line((2,1,4,1),fill=(226,94,81,255)); d.line((10,7,13,7),fill=(208,73,70,255)); save_png(_close_texture_edges(im),OUT+"thornwood_planks.png")

def thornwood_stripped():
    _draw_log_side((172,92,85,255),(99,53,57,255),(209,136,116,255),(191,94,87,255),"stripped_thornwood_log.png")
    _draw_log_top((162,79,74,255),(83,43,49,255),(130,62,63,255),(215,139,119,255),"stripped_thornwood_log_top.png")


def thornwood_sapling():
    im=Image.new("RGBA",(16,16),(0,0,0,0)); d=ImageDraw.Draw(im)
    d.line((8,15,8,7,4,3),fill=(83,34,43,255),width=2); d.line((8,10,12,6,14,2),fill=(92,36,43,255),width=2); d.line((8,8,6,5,6,1),fill=(124,39,48,255),width=2)
    d.polygon(((3,3),(1,1),(5,2)),fill=(217,64,67,255)); d.polygon(((13,5),(15,3),(14,7)),fill=(224,69,65,255))
    d.polygon(((5,4),(4,1),(7,3)),fill=(185,51,56,255)); d.polygon(((9,9),(12,7),(11,11)),fill=(183,47,53,255))
    d.point((6,2),fill=(250,133,91,255)); d.point((14,4),fill=(249,117,84,255)); save_png(im,OUT+"thornwood_sapling.png")

def mana_glass_pane():
    im=Image.new("RGBA",(16,16),(0,0,0,0)); d=ImageDraw.Draw(im)
    d.rectangle((3,1,12,14),fill=(91,53,145,210),outline=(216,190,247,245))
    d.rectangle((5,2,10,13),fill=(131,91,188,146))
    d.line((4,2,4,13),fill=(238,226,255,255)); d.line((11,2,11,13),fill=(179,146,222,240))
    d.line((6,4,9,3),fill=(222,244,255,235)); d.line((6,10,9,8),fill=(116,213,232,235))
    d.point((8,6),fill=(255,255,255,255)); d.point((8,12),fill=(196,245,251,245))
    save_png(im,"src/main/resources/assets/projectzero/textures/item/mana_glass_pane.png")
    pane=Image.new("RGBA",(16,16),(93,63,140,232)); d=ImageDraw.Draw(pane)
    d.rectangle((0,0,15,15),outline=(191,165,228,250))
    d.polygon(((0,1),(5,0),(8,2),(5,5),(1,6)),fill=(146,112,193,238))
    d.polygon(((8,8),(12,5),(15,6),(15,12),(11,15),(7,13)),fill=(109,79,166,235))
    d.line((1,2,4,1),fill=(231,220,251,255)); d.line((7,3,10,5),fill=(185,233,246,244))
    d.point((12,10),fill=(234,249,255,255)); d.line((2,14,5,13),fill=(135,222,235,220))
    save_png(pane,OUT+"mana_glass_pane.png")

def mana_glass():
    im=Image.new("RGBA",(16,16),(129,93,181,164)); d=ImageDraw.Draw(im)
    d.polygon(((0,0),(3,0),(1,4),(0,8)),fill=(212,191,244,220))
    d.polygon(((15,2),(11,6),(9,11),(15,8)),fill=(98,70,155,192))
    d.polygon(((3,4),(7,2),(10,5),(7,9),(4,8)),fill=(160,126,211,174))
    d.line((2,1,5,0),fill=(244,232,255,245)); d.line((4,11,7,13),fill=(110,211,225,215))
    d.point((8,7),fill=(228,244,255,235)); d.line((0,15,3,14),fill=(194,163,229,210))
    save_png(_close_texture_edges(im), OUT + "mana_glass.png")

def crystal_moss():
    im=Image.new("RGBA",(16,16),(45,67,54,255)); d=ImageDraw.Draw(im)
    for pts,c in ((((0,1),(4,0),(6,3),(4,6),(0,5)),(70,103,64,255)),(((7,0),(12,1),(13,5),(9,6),(6,4)),(58,89,55,255)),(((12,7),(15,6),(15,12),(11,13),(9,10)),(75,107,64,255)),(((1,9),(5,7),(8,10),(7,15),(2,15)),(61,95,57,255)),(((8,12),(10,10),(14,12),(13,15),(8,15)),(51,82,54,255))): d.polygon(pts,fill=c)
    for pts in (((1,6),(3,5),(5,7),(4,9)),((7,6),(9,5),(11,7),(10,9)),((4,12),(6,10),(8,12),(7,14)),((11,3),(13,2),(14,4),(12,5))): d.line(pts,fill=(99,139,75,255),width=1)
    for x,y in ((3,7),(9,7),(6,12),(12,4)): d.point((x,y),fill=(70,205,190,255)); d.point((x+1,y),fill=(181,255,224,255))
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
    im = Image.new("RGBA", (16, 16), (102,43,52,255)); d=ImageDraw.Draw(im)
    d.polygon(((1,2),(5,1),(8,3),(12,1),(14,4),(12,7),(15,10),(12,14),(8,13),(4,15),(1,12),(3,8)),fill=(154,61,65,255))
    d.polygon(((4,4),(8,5),(11,3),(12,6),(9,8),(12,11),(9,13),(6,11),(3,12),(5,8)),fill=(77,36,46,255))
    d.line((2,3,5,4,6,7),fill=(229,106,87,255)); d.line((10,9,13,11),fill=(210,77,75,255))
    d.point((8,8),fill=(242,137,103,255)); d.point((5,10),fill=(50,30,39,255))
    save_png(im, OUT + "stripped_thornwood_wood.png")

def thornwood_trapdoor():
    im=Image.new("RGBA",(16,16),(76,31,42,255)); d=ImageDraw.Draw(im)
    d.rectangle((0,0,15,15),outline=(42,27,36,255)); d.rectangle((1,1,14,14),fill=(112,39,49,255),outline=(197,69,66,255))
    for x in (3,7,11):
        d.rectangle((x,3,x+1,12),fill=(70,32,43,255))
        d.line((x+1,3,x+1,12),fill=(171,55,59,255))
    d.line((2,2,13,13),fill=(218,86,73,255)); d.line((13,2,2,13),fill=(55,30,40,255))
    d.polygon(((6,6),(8,4),(10,6),(9,8),(11,10),(8,12),(6,10),(7,8)),fill=(236,116,88,255))
    d.point((8,8),fill=(255,211,139,255)); save_png(im,OUT+"thornwood_trapdoor.png")

def write_wood_repair_models():
    import json
    assets=Path("src/main/resources/assets/projectzero")
    def write(rel,obj): (assets/rel).write_text(json.dumps(obj,indent=2)+"\n",encoding="utf-8")
    write(Path("blockstates/stripped_thornwood_wood.json"),{"variants":{"":{"model":"projectzero:block/stripped_thornwood_wood"}}})
    write(Path("models/block/stripped_thornwood_wood.json"),{"parent":"minecraft:block/cube_all","textures":{"all":"projectzero:block/stripped_thornwood_wood"}})
    write(Path("models/item/stripped_thornwood_wood.json"),{"parent":"projectzero:block/stripped_thornwood_wood"})
    write(Path("models/item/thornwood_fence.json"),{"parent":"projectzero:block/thornwood_fence_inventory"})
    write(Path("models/item/thornwood_trapdoor.json"),{"parent":"projectzero:block/thornwood_trapdoor_bottom"})
    write(Path("models/item/mana_glass_pane.json"),{"parent":"minecraft:item/generated","textures":{"layer0":"projectzero:item/mana_glass_pane"}})
    write(Path("models/item/spirit_bamboo_trapdoor.json"),{"parent":"projectzero:block/spirit_bamboo_trapdoor_bottom"})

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
    im=Image.new("RGBA",(16,16),(222,218,204,255)); d=ImageDraw.Draw(im)
    for y in (2,8,13): d.line((0,y,15,y-1),fill=(193,189,181,255))
    d.polygon(((0,0),(4,0),(6,2),(4,4),(1,3)),fill=(249,246,226,255)); d.polygon(((9,1),(13,0),(15,2),(13,4),(10,4)),fill=(239,239,221,255))
    d.polygon(((3,6),(6,5),(8,7),(7,10),(4,10),(2,8)),fill=(244,240,221,255)); d.polygon(((10,9),(14,7),(15,11),(13,13),(10,12)),fill=(235,233,217,255))
    d.point((2,5),fill=(171,177,175,255)); d.point((8,13),fill=(178,181,174,255)); d.point((6,1),fill=(255,251,233,255)); d.point((12,10),fill=(255,250,228,255))
    for p in ((0,10),(5,14),(9,5),(15,6)): d.point(p,fill=(204,200,190,255))
    save_png(_close_texture_edges(im), OUT + "salt_block.png")

def polished_salt():
    """Polished rose halite: broad translucent bands and clean, large mineral planes."""
    im=Image.new("RGBA",(16,16),(218,204,207,255)); d=ImageDraw.Draw(im)
    d.polygon(((0,0),(6,0),(9,3),(7,6),(2,5)),fill=(239,225,218,255))
    d.polygon(((6,0),(13,0),(15,4),(11,7),(8,5)),fill=(200,185,201,255))
    d.polygon(((0,6),(4,5),(8,8),(6,12),(1,13)),fill=(231,216,211,255))
    d.polygon(((8,6),(12,5),(15,8),(14,14),(10,15),(7,11)),fill=(187,174,194,255))
    d.polygon(((0,13),(5,11),(8,13),(7,15),(0,15)),fill=(207,192,203,255))
    d.line((1,2,4,1),fill=(255,248,230,255)); d.line((9,8,12,7),fill=(238,225,234,255))
    d.line((3,9,5,8),fill=(176,158,183,255)); d.point((12,11),fill=(151,207,224,255)); d.point((13,3),fill=(255,247,226,255))
    save_png(_close_texture_edges(im),OUT+"halite_polished.png")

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
    im=Image.new("RGBA",(16,16),(184,192,130,255)); d=ImageDraw.Draw(im)
    for y in (0,5,10,15): d.line((0,y,15,y),fill=(89,123,75,255)); d.line((0,y+1,15,y+1),fill=(211,214,152,255))
    for x in (2,7,12): d.line((x,1,x,3),fill=(132,162,101,255)); d.line((x+1,1,x+1,3),fill=(225,224,165,255))
    for x in (4,10,15): d.line((x,6,x,8),fill=(133,160,96,255)); d.point((x+1 if x<15 else x,7),fill=(230,222,159,255))
    d.line((3,11,3,13),fill=(121,150,91,255)); d.line((4,11,4,13),fill=(228,219,155,255)); d.line((12,11,12,13),fill=(121,150,91,255)); save_png(_close_texture_edges(im),OUT+"spirit_bamboo_planks.png")

def baobab_leaves():
    """Heavy umbrella canopy: broad, dense olive foliage with sunlit leaf bunches."""
    im=Image.new("RGBA",(16,16),(0,0,0,0)); d=ImageDraw.Draw(im)
    d.polygon(((1,2),(4,0),(12,0),(15,2),(16,5),(14,8),(12,9),(11,13),(8,15),(5,14),(4,11),(1,10),(0,7)),fill=(74,91,42,255))
    for pts,c in ((((2,3),(5,1),(8,2),(9,5),(6,7),(2,6)),(112,127,53,255)),(((8,1),(12,1),(14,3),(13,6),(10,7),(7,5)),(143,146,59,255)),(((1,7),(5,5),(8,7),(7,11),(4,12),(1,10)),(94,111,47,255)),(((8,6),(12,5),(15,7),(13,10),(10,12),(7,10)),(119,129,50,255)),(((5,10),(8,9),(11,11),(10,14),(7,15),(5,13)),(134,137,54,255))): d.polygon(pts,fill=c)
    for pts in (((2,4),(4,3),(6,4)),((9,3),(11,2),(13,4)),((3,9),(5,7),(7,8)),((9,8),(11,7),(13,8)),((6,12),(8,11),(9,13))): d.line(pts,fill=(174,169,74,255))
    for p in ((4,3),(11,3),(3,8),(12,8),(8,12),(14,5)): d.point(p,fill=(205,190,100,255))
    for p in ((0,4),(15,11),(5,0),(10,15)): d.point(p,fill=(0,0,0,0))
    for box in ((3,3,4,4),(8,4,9,5),(11,8,12,9),(5,11,6,12),(13,4,14,5),(7,1,8,1),(2,9,3,9),(9,11,10,12)):
        d.rectangle(box,fill=(0,0,0,0))
    save_png(im,OUT+"baobab_leaves.png")

def thornwood_leaves():
    """Interlocked pointed burgundy leaves with ember-red tips and dark gaps."""
    im=Image.new("RGBA",(16,16),(0,0,0,0)); d=ImageDraw.Draw(im)
    d.polygon(((2,0),(5,1),(7,3),(9,0),(12,1),(13,4),(16,5),(14,8),(16,11),(12,12),(11,16),(8,14),(5,16),(4,12),(0,11),(2,8),(0,4)),fill=(63,31,42,255))
    for pts,c in ((((1,2),(5,1),(7,4),(5,7),(2,6)),(103,39,50,255)),(((8,1),(12,2),(14,5),(11,8),(8,6)),(125,42,51,255)),(((1,8),(5,6),(8,9),(6,13),(2,12)),(93,34,46,255)),(((8,7),(12,6),(15,9),(13,13),(9,14),(7,11)),(111,37,48,255)),(((5,11),(8,9),(11,12),(9,15),(6,15)),(133,42,49,255))): d.polygon(pts,fill=c)
    for pts in (((3,4),(5,3),(6,4)),((9,4),(11,3),(12,5)),((3,10),(5,8),(6,9)),((10,10),(12,8),(13,9)),((7,13),(8,11),(9,12))): d.line(pts,fill=(180,54,58,255))
    for p in ((4,2),(12,4),(2,9),(11,8),(7,13)): d.point(p,fill=(239,82,74,255))
    for p in ((0,0),(15,0),(0,15),(15,15)): d.point(p,fill=(0,0,0,0))
    for box in ((3,3,4,4),(10,2,11,3),(1,7,2,8),(7,7,8,8),(12,10,13,11),(5,13,6,14),(14,3,14,4)):
        d.rectangle(box,fill=(0,0,0,0))
    save_png(im,OUT+"thornwood_leaves.png")

def spirit_bamboo_leaves():
    """Dense fan of narrow overlapping bamboo blades around visible node veins."""
    im=Image.new("RGBA",(16,16),(0,0,0,0)); d=ImageDraw.Draw(im)
    d.polygon(((6,15),(3,12),(1,8),(0,4),(2,2),(5,5),(8,8),(9,2),(11,0),(12,5),(11,9),(15,4),(16,6),(14,10),(11,13),(10,16)),fill=(43,79,49,255))
    blades=[(((7,10),(1,2),(4,4),(8,9)),(82,129,69,255)),(((8,10),(5,0),(8,3),(9,9)),(113,151,77,255)),(((9,10),(13,0),(14,3),(10,10)),(95,139,68,255)),(((8,11),(0,7),(4,7),(9,10)),(73,118,61,255)),(((9,11),(15,7),(13,10),(10,12)),(119,153,74,255)),(((8,11),(4,15),(6,12),(9,10)),(83,132,66,255)),(((10,11),(13,15),(11,13),(9,10)),(105,145,70,255))]
    for pts,c in blades: d.polygon(pts,fill=c)
    for pts in (((2,3),(6,7),(8,10)),((6,1),(8,6),(9,9)),((13,2),(11,6),(10,9)),((2,8),(6,9),(9,11)),((14,8),(11,10))): d.line(pts,fill=(163,191,105,255))
    for p in ((3,4),(7,4),(12,3),(4,8),(13,9),(6,13),(11,13)): d.point(p,fill=(207,218,133,255))
    for p in ((0,1),(15,1),(0,14),(15,14)): d.point(p,fill=(0,0,0,0))
    for box in ((3,4,4,5),(10,4,11,5),(5,8,6,9),(12,8,13,9),(7,12,8,13),(2,10,3,11),(10,1,10,2)):
        d.rectangle(box,fill=(0,0,0,0))
    save_png(im,OUT+"spirit_bamboo_leaves.png")

def leaf_face_textures():
    """Generate dense, species-specific leafy surfaces for each face of each leaf voxel."""
    face_names=("north","east","south","west","up","down")
    palettes={
        "skywood_leaves":{"dark":(24,65,70,218),"mid":(39,99,102,218),"light":(69,137,136,216),"glint":(145,193,179,230)},
        "baobab_leaves":{"dark":(53,70,35,222),"mid":(91,111,43,222),"light":(132,139,54,220),"glint":(195,181,91,232)},
        "thornwood_leaves":{"dark":(48,24,35,225),"mid":(91,31,43,225),"light":(139,42,49,222),"glint":(220,76,68,235)},
        "spirit_bamboo_leaves":{"dark":(27,57,38,218),"mid":(60,100,51,218),"light":(101,139,64,216),"glint":(190,209,120,232)},
    }
    for name,pal in palettes.items():
        for face_index,face in enumerate(face_names):
            rng=random.Random(4401+face_index*137+sum(ord(c) for c in name))
            im=Image.new("RGBA",(16,16),(0,0,0,0)); d=ImageDraw.Draw(im)
            # A low-contrast canopy underlayer gives the voxel a leafy silhouette
            # from every side while its partial alpha still lets the trunk/core read.
            d.rectangle((0,0,15,15),fill=pal["dark"])
            for _ in range(14):
                x=rng.randrange(16); y=rng.randrange(16)
                c=pal["mid"] if rng.random()<0.72 else pal["light"]
                d.ellipse((x-2,y-2,x+2,y+2),fill=c)
            if name=="skywood_leaves":
                # Skywood has tiny, rounded, drooping leaflets arranged in airy blue clusters.
                nodes=[(rng.randint(3,12),rng.randint(3,12)) for _ in range(4)]
                for x,y in nodes:
                    bx=max(0,min(15,x+rng.randint(-2,2))); by=max(0,min(15,y+rng.randint(1,3)))
                    d.line((x,y,bx,by),fill=pal["dark"],width=1)
                    for _ in range(5):
                        lx=max(0,min(15,bx+rng.randint(-3,3))); ly=max(0,min(15,by+rng.randint(-3,2)))
                        c=pal["mid"] if rng.random()<0.65 else pal["light"]
                        d.ellipse((lx-1,ly-1,lx+1,ly+1),fill=c)
                        d.point((lx,ly-1),fill=pal["glint"] if rng.random()<0.42 else c)
            elif name=="baobab_leaves":
                # Baobab leaflets are broad ovals in flat umbrella-like sprays.
                for _ in range(4):
                    x=rng.randint(3,12); y=rng.randint(3,11); dx=rng.choice((-1,1))
                    d.line((x,y,x+dx,y+2),fill=pal["dark"])
                    for j in range(5):
                        lx=max(0,min(15,x+dx*j//2+rng.randint(-1,1))); ly=max(0,min(15,y+j//2+rng.randint(-1,1)))
                        c=pal["mid"] if j%2 else pal["light"]
                        d.ellipse((lx-1,ly-1,lx+1,ly+1),fill=c)
                        if rng.random()<0.65: d.point((lx,ly),fill=pal["glint"])
            elif name=="thornwood_leaves":
                # Thornwood grows narrow, pointed leaflets and protective crimson spines.
                for _ in range(4):
                    x=rng.randint(2,12); y=rng.randint(3,12); dx=rng.choice((-1,1))
                    ex=max(0,min(15,x+dx*rng.randint(2,4))); ey=max(0,min(15,y-rng.randint(2,4)))
                    d.line((x,y,ex,ey),fill=pal["dark"])
                    for j in range(4):
                        bx=max(0,min(15,x+dx*j)); by=max(0,min(15,y-j))
                        tip=max(0,min(15,bx+dx*rng.randint(1,2)))
                        d.polygon(((bx,by),(tip,max(0,by-1)),(max(0,bx-1),max(0,by-2))),fill=pal["mid"] if j%2 else pal["light"])
                    d.polygon(((ex,ey),(max(0,ex-1),max(0,ey-2)),(min(15,ex+1),max(0,ey-1))),fill=pal["glint"])
            else:
                # Spirit Bamboo has long, lance-shaped blades radiating from visible nodes.
                cx=rng.randint(6,9); cy=rng.randint(7,10)
                for _ in range(8):
                    tx=rng.randint(0,15); ty=rng.randint(0,5) if rng.random()<0.72 else rng.randint(11,15)
                    mx=(cx+tx)//2+rng.randint(-1,1); my=(cy+ty)//2
                    d.polygon(((cx,cy),(mx-1,my),(tx,ty),(mx+1,my)),fill=pal["mid"] if rng.random()<0.55 else pal["light"])
                    d.line((cx,cy,mx,my),fill=pal["glint"] if rng.random()<0.6 else pal["dark"])
                d.ellipse((cx-1,cy-1,cx+1,cy+1),fill=pal["glint"])
            # Small, irregular gaps like vanilla leaf blocks reveal branches
            # and the canopy behind them without breaking the leafy silhouette.
            for _ in range(10):
                x=rng.randrange(16); y=rng.randrange(16)
                radius=rng.choice((0,1))
                d.ellipse((x-radius,y-radius,x+radius,y+radius),fill=(0,0,0,0))
            path=OUT+f"{name}_{face}.png"
            save_png(im,path)

def write_custom_leaves():
    import json
    assets=Path("src/main/resources/assets/projectzero")
    data=Path("src/main/resources/data/projectzero/loot_table/blocks")
    names=("skywood_leaves","baobab_leaves","thornwood_leaves","spirit_bamboo_leaves")
    face_names=("north","south","east","west","up","down")
    for name in names:
        (assets/"blockstates"/f"{name}.json").write_text(json.dumps({"variants":{"":{"model":f"projectzero:block/{name}"}}},indent=2)+"\n",encoding="utf-8")
        textures={face:f"projectzero:block/{name}_{face}" for face in face_names}
        textures["particle"]=textures["north"]
        faces={face:{"texture":f"#{face}","cullface":face} for face in face_names}
        model={"parent":"minecraft:block/block","render_type":"minecraft:translucent","textures":textures,
               "elements":[{"from":[0,0,0],"to":[16,16,16],"faces":faces}]}
        (assets/"models/block"/f"{name}.json").write_text(json.dumps(model,indent=2)+"\n",encoding="utf-8")
        (assets/"models/item"/f"{name}.json").write_text(json.dumps({"parent":f"projectzero:block/{name}"},indent=2)+"\n",encoding="utf-8")
        if name=="skywood_leaves": continue  # preserve the established Skywood drops
        if name=="spirit_bamboo_leaves":
            loot={"type":"minecraft:block","pools":[{"rolls":1,"entries":[{"type":"minecraft:alternatives","children":[
                {"type":"minecraft:item","name":f"projectzero:{name}","conditions":[{"condition":"minecraft:any_of","terms":[{"condition":"minecraft:match_tool","predicate":{"items":"minecraft:shears"}},{"condition":"minecraft:match_tool","predicate":{"predicates":{"minecraft:enchantments":[{"enchantments":"minecraft:silk_touch","levels":{"min":1}}]}}}]}]},
                {"type":"minecraft:item","name":"minecraft:stick","conditions":[{"condition":"minecraft:survives_explosion"},{"condition":"minecraft:table_bonus","enchantment":"minecraft:fortune","chances":[0.02,0.022222223,0.025,0.033333335,0.1]}],"functions":[{"function":"minecraft:set_count","count":{"type":"minecraft:uniform","min":1.0,"max":2.0}}]}]}]}]}
        else:
            sapling="baobab_sapling" if name=="baobab_leaves" else "thornwood_sapling"
            loot=json.loads((data/"skywood_leaves.json").read_text(encoding="utf-8").replace("skywood_leaves",name).replace("skywood_sapling",sapling))
        (data/f"{name}.json").write_text(json.dumps(loot,indent=2)+"\n",encoding="utf-8")



def spirit_bamboo_door_item():
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0)); d = ImageDraw.Draw(im)
    d.rectangle((4, 1, 11, 14), fill=(178, 185, 118, 255), outline=(95, 111, 69, 255))
    for y in (4, 8, 12): d.line((5, y, 10, y), fill=(139, 151, 91, 255))
    d.point((9, 7), fill=(235, 206, 126, 255))
    save_png(im, "src/main/resources/assets/projectzero/textures/item/spirit_bamboo_door.png")

def spirit_bamboo_door_textures(): _draw_species_door("spirit_bamboo_door","bamboo")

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
    stripped_thornwood_wood(); thornwood_trapdoor(); thornwood_door_textures(); write_wood_repair_models(); blood_fibre_item(); thornwood_door_item()
    salt_block(); polished_salt(); salt_bricks(); salt_item(); salted_meat_item()
    spirit_bamboo_block(); spirit_bamboo_top(); spirit_bamboo_planks()
    spirit_bamboo_door_item(); spirit_bamboo_door_textures(); spirit_bamboo_trapdoor(); pink_lotus_item()
    baobab_leaves(); thornwood_leaves(); spirit_bamboo_leaves(); leaf_face_textures(); write_custom_leaves()
    thornwood_sapling(); mana_glass(); mana_glass_pane(); crystal_moss(); mana_glass_mix_item()
    shaped_art.generate()
    system_art.generate()
    backpack_art.generate()
