"""Cinematic original textures for Project Zero's animated System blocks."""
from math import cos, sin, pi
from pathlib import Path

from PIL import Image, ImageDraw
from pz_art import save as save_png

OUT = Path("src/main/resources/assets/projectzero/textures/block")

RANKS = {
    "e": ((54, 190, 194), (109, 237, 215), (231, 255, 238)),
    "d": ((80, 173, 111), (150, 227, 140), (239, 255, 220)),
    "c": ((65, 125, 216), (120, 184, 250), (230, 248, 255)),
    "b": ((138, 77, 207), (198, 128, 247), (248, 228, 255)),
    "a": ((213, 108, 39), (255, 176, 69), (255, 240, 190)),
    "s": ((203, 48, 70), (255, 105, 119), (255, 231, 208)),
    "exit": ((56, 161, 191), (119, 231, 242), (244, 255, 255)),
}


def portal_frame(colors, frame):
    shadow, mid, core = colors
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    p = im.load()
    phase = frame * (2 * pi / 16)
    for y in range(16):
        for x in range(16):
            dx, dy = x - 7.5, y - 7.5
            radius = (dx * dx + dy * dy) ** 0.5
            angle = __import__("math").atan2(dy, dx)
            spiral = (angle + radius * 0.82 - phase) % (2 * pi)
            band = abs(spiral - pi) < (0.4 + 0.12 * sin(radius - phase))
            if radius > 7.5:
                continue
            if radius > 6.1:
                c, alpha = core, 250
            elif radius > 4.7:
                c, alpha = mid, 220
            elif band:
                c, alpha = core, 210
            elif radius > 2.0:
                c, alpha = shadow, 190
            else:
                c, alpha = (8, 9, 20), 228
            glint = (x + y + frame) % 11 == 0 and 2.4 < radius < 6.3
            if glint:
                c, alpha = (255, 255, 248), 255
            p[x, y] = (*c, alpha)
    return im


def awakening_frame(frame):
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0)); d = ImageDraw.Draw(im)
    pulse = (frame % 8) / 7
    glow = (int(46 + 50 * pulse), int(139 + 72 * pulse), int(199 + 48 * pulse))
    d.polygon(((8,0),(13,5),(12,11),(8,15),(3,11),(2,5)), fill=(43,79,148,255))
    d.polygon(((8,1),(8,12),(3,10),(3,5)), fill=(91,160,224,255))
    d.polygon(((8,1),(13,5),(12,10),(8,12)), fill=(*glow,255))
    d.polygon(((3,10),(8,12),(8,14),(5,12)), fill=(34,62,126,255))
    d.line((4,5,7,2), fill=(224,250,255,255)); d.line((9,3,11,5), fill=(219,250,255,255))
    d.point((8,7),fill=(255,255,248,255)); d.point((7,8),fill=(136,242,255,255))
    return im


def draw_static():
    deep = Image.new("RGBA", (16,16), (18,19,47,255)); d=ImageDraw.Draw(deep)
    d.polygon(((0,2),(4,0),(8,3),(5,7),(1,6)),fill=(53,58,119,255))
    d.polygon(((8,0),(14,1),(15,7),(11,9),(7,5)),fill=(43,48,111,255))
    d.polygon(((1,9),(6,7),(9,11),(7,15),(2,14)),fill=(27,32,78,255))
    d.polygon(((10,10),(14,8),(15,13),(12,15),(8,14)),fill=(76,67,157,255))
    d.line((3,3,5,2),fill=(121,174,255,255)); d.point((11,12),fill=(226,220,255,255))
    save_png(deep,OUT/"awakening_crystal_deep.png")

    core = Image.new("RGBA", (16,16), (24,45,88,255)); d=ImageDraw.Draw(core)
    d.line((1,11,5,8,7,9,11,3,15,1),fill=(39,171,215,255),width=3)
    d.line((1,10,5,7,7,8,11,2,15,0),fill=(160,246,255,255),width=1)
    d.point((11,2),fill=(255,255,245,255)); d.point((5,7),fill=(110,224,250,255))
    save_png(core,OUT/"awakening_core.png")

    mote=Image.new("RGBA",(16,16),(0,0,0,0)); d=ImageDraw.Draw(mote)
    d.ellipse((3,3,12,12),fill=(15,34,72,90)); d.ellipse((5,5,10,10),fill=(80,178,241,190))
    d.polygon(((7,1),(9,6),(14,7),(9,9),(8,14),(6,9),(1,8),(6,6)),fill=(221,250,255,255))
    d.point((8,8),fill=(255,255,255,255)); save_png(mote,OUT/"void_mote.png")

    runes=Image.new("RGBA",(16,16),(16,18,29,255)); d=ImageDraw.Draw(runes)
    d.line((2,4,5,2,8,4,11,2,14,4),fill=(77,88,111,255),width=2)
    d.line((3,12,6,10,8,12,11,9,13,12),fill=(55,68,92,255),width=2)
    for p in ((5,2),(8,4),(11,2),(6,10),(11,9)): d.point(p,fill=(141,180,205,255))
    d.line((7,5,7,8),fill=(63,200,220,255)); d.point((7,6),fill=(208,255,247,255))
    save_png(runes,OUT/"ancient_runes.png")

    seal=Image.new("RGBA",(16,16),(38,37,48,255)); d=ImageDraw.Draw(seal)
    d.polygon(((8,1),(13,4),(13,11),(8,15),(3,11),(3,4)),fill=(94,77,80,255))
    d.polygon(((8,3),(11,5),(11,10),(8,13),(5,10),(5,5)),fill=(152,91,77,255))
    d.line((5,7,8,5,11,7),fill=(239,187,116,255),width=2)
    d.line((8,5,8,11),fill=(239,187,116,255)); d.point((8,7),fill=(255,243,190,255))
    save_png(seal,OUT/"ancient_seal.png")

    sigil=Image.new("RGBA",(16,16),(23,25,39,255)); d=ImageDraw.Draw(sigil)
    d.polygon(((8,1),(10,6),(15,8),(10,10),(8,15),(6,10),(1,8),(6,6)),outline=(54,166,188,255))
    d.line((8,3,8,6),fill=(96,228,238,255)); d.line((8,10,8,13),fill=(96,228,238,255))
    d.line((3,8,6,8),fill=(96,228,238,255)); d.line((10,8,13,8),fill=(96,228,238,255))
    d.point((8,8),fill=(239,255,245,255)); save_png(sigil,OUT/"ancient_sigil.png")


def generate():
    OUT.mkdir(parents=True,exist_ok=True)
    for rank, colors in RANKS.items():
        frames=[portal_frame(colors,i) for i in range(16)]
        strip=Image.new("RGBA",(16,16*len(frames)))
        for i,frame in enumerate(frames): strip.alpha_composite(frame,(0,i*16))
        save_png(strip,OUT/f"gate_portal_{rank}.png")

    frames=[awakening_frame(i) for i in range(16)]
    strip=Image.new("RGBA",(16,256))
    for i,frame in enumerate(frames): strip.alpha_composite(frame,(0,i*16))
    save_png(strip,OUT/"awakening_crystal.png")

    # Preserve the existing 12-frame void-sea contract and interpolation timing.
    sea=[]
    for frame in range(12):
        im=Image.new("RGBA",(16,16),(7,9,22,255)); d=ImageDraw.Draw(im)
        for y in range(16):
            phase=(frame+y*2)%12
            x=(phase+3)%16
            d.line((0,y,15,y),fill=(12,17,36,255))
            d.line((x,y,min(15,x+2),y),fill=(23,47,86,255))
            d.point(((x+1)%16,y),fill=(44,105,147,255))
        for x,y in ((3,(frame+2)%16),(11,(frame+9)%16)):
            d.point((x,y),fill=(70,183,206,255))
        sea.append(im)
    strip=Image.new("RGBA",(16,16*len(sea)))
    for i,frame in enumerate(sea): strip.alpha_composite(frame,(0,i*16))
    save_png(strip,OUT/"void_sea.png")
    draw_static()
    print("Wrote seven 16-frame rank portals, awakening crystal, void sea, and six System textures.")


def main():
    generate()


if __name__ == "__main__":
    main()
