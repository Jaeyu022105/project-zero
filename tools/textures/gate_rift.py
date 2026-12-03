"""Paint the ancient gate's carved-stone overlays and inward-pulling rift textures."""
from pathlib import Path
from PIL import Image, ImageDraw
import math

ROOT = Path(__file__).resolve().parents[2] / "src/main/resources/assets/projectzero/textures"


def transparent_canvas(size=16):
    return Image.new("RGBA", (size, size), (0, 0, 0, 0))


def save_runes():
    # Etched cracks run between stone chips; rank tinting is supplied by the block color handler.
    im = transparent_canvas()
    d = ImageDraw.Draw(im)
    glow = (255, 255, 255, 255)
    dark = (110, 110, 110, 255)
    d.line([(1, 2), (4, 2), (5, 4), (8, 4)], fill=glow)
    d.line([(8, 4), (9, 6), (12, 6), (13, 8), (15, 8)], fill=glow)
    d.line([(1, 13), (4, 13), (5, 11), (8, 11), (9, 9)], fill=glow)
    d.line([(9, 9), (11, 10), (13, 10), (14, 12)], fill=glow)
    d.line([(2, 1), (2, 3)], fill=dark)
    d.line([(13, 6), (13, 8)], fill=dark)
    d.point((5, 3), fill=(255, 255, 255, 255))
    d.point((8, 10), fill=(255, 255, 255, 255))
    d.point((14, 11), fill=(170, 170, 170, 255))
    im.save(ROOT / "block/ancient_runes.png")


def save_sigil():
    im = transparent_canvas()
    d = ImageDraw.Draw(im)
    white = (255, 255, 255, 255)
    shade = (125, 125, 125, 255)
    # A narrow eye-shaped keystone mark with cracked branches reaching the stone edges.
    d.line([(1, 8), (4, 5), (7, 5), (9, 7), (12, 7), (15, 4)], fill=shade)
    d.line([(1, 9), (4, 12), (7, 12), (9, 10), (12, 10), (15, 13)], fill=white)
    d.line([(6, 6), (7, 7), (9, 7), (10, 8), (9, 9), (7, 9), (6, 10)], fill=white)
    d.point((8, 8), fill=shade)
    d.line([(3, 5), (2, 4)], fill=white)
    d.line([(12, 10), (13, 9)], fill=white)
    d.point((4, 12), fill=shade)
    im.save(ROOT / "block/ancient_sigil.png")


def save_seal():
    im = transparent_canvas()
    d = ImageDraw.Draw(im)
    white = (255, 255, 255, 255)
    shade = (130, 130, 130, 255)
    # Floor seal: a broken square compass around a bright, diamond-shaped throat.
    d.line([(5, 2), (10, 2), (13, 5), (13, 10), (10, 13), (5, 13), (2, 10), (2, 5), (5, 2)], fill=shade)
    d.line([(6, 5), (8, 3), (10, 5), (11, 8), (8, 11), (5, 8), (6, 5)], fill=white)
    d.line([(1, 8), (4, 8)], fill=white)
    d.line([(12, 8), (15, 8)], fill=white)
    d.line([(8, 1), (8, 4)], fill=white)
    d.line([(8, 12), (8, 15)], fill=white)
    d.point((3, 4), fill=white)
    d.point((12, 12), fill=white)
    im.save(ROOT / "block/ancient_seal.png")


def save_paving():
    im = transparent_canvas()
    d = ImageDraw.Draw(im)
    white = (255, 255, 255, 255)
    shade = (120, 120, 120, 255)
    # Worn cuts follow the plate edges and gather into a small inward-pointing rune.
    d.line([(1, 2), (4, 2), (5, 4), (7, 4)], fill=shade)
    d.line([(15, 13), (12, 13), (11, 11), (9, 11)], fill=shade)
    d.line([(3, 8), (6, 8), (8, 6), (10, 8), (13, 8)], fill=white)
    d.line([(7, 9), (8, 11), (9, 9)], fill=white)
    d.point((2, 3), fill=white)
    d.point((13, 12), fill=white)
    im.save(ROOT / "block/ancient_paving.png")


def save_core():
    size = 128
    im = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    px = im.load()
    cx = cy = (size - 1) / 2
    for y in range(size):
        for x in range(size):
            dx, dy = x - cx, y - cy
            radius = math.hypot(dx, dy) / (size * 0.5)
            if radius > 1.0:
                continue
            angle = math.atan2(dy, dx)
            # Facets stay on radial spokes; a radius/angle spiral would reintroduce the old swirl.
            facets = math.sin(angle * 12) * (0.45 + 0.55 * math.sin(radius * 23))
            # A deep, faceted throat with fixed-angle fissures; no spiral pattern.
            fissure = max(0, math.cos(angle * 9)) ** 18 * max(0, 1 - radius) * 0.5
            ripple = math.sin(radius * 36) * 2
            lum = max(0, min(36, int(5 + (1 - radius) * 12 + facets * 3 + fissure * 16 + ripple)))
            # The renderer maps this texture onto a circular mesh. Keep every pixel
            # inside that circle fully opaque so filtering cannot open pinholes.
            px[x, y] = (lum // 2, lum // 2 + 1, lum + 8, 255)
    d = ImageDraw.Draw(im)
    # Subtle near-black flecks add texture without competing with the separate mana particles.
    for x, y, col in [(21, 47, (9, 8, 17, 255)), (104, 36, (8, 9, 18, 255)),
                      (92, 103, (13, 9, 20, 255)), (31, 91, (8, 12, 18, 255)),
                      (59, 17, (10, 11, 19, 255))]:
        d.rectangle((x, y, x + 1, y + 2), fill=col)
    im.save(ROOT / "entity/gate/rift_core.png")


def save_void_block():
    # Opaque, low-value facets read as solid chunks of dark stone/void in the portal.
    im = Image.new("RGBA", (16, 16), (37, 34, 52, 255))
    d = ImageDraw.Draw(im)
    d.rectangle((0, 0, 7, 7), fill=(59, 53, 77, 255))
    d.rectangle((8, 0, 15, 7), fill=(40, 37, 58, 255))
    d.rectangle((0, 8, 7, 15), fill=(31, 29, 47, 255))
    d.rectangle((8, 8, 15, 15), fill=(48, 42, 66, 255))
    d.line([(1, 7), (5, 7), (7, 9), (7, 13)], fill=(73, 61, 95, 255))
    d.line([(10, 1), (10, 4), (13, 6)], fill=(67, 56, 88, 255))
    im.save(ROOT / "entity/gate/rift_block.png")


def save_stream():
    im = transparent_canvas()
    d = ImageDraw.Draw(im)
    # Vertical feathered mana streak. Renderer rotates its geometry toward the throat.
    d.line([(8, 0), (8, 3), (7, 5), (8, 8), (8, 12), (8, 15)], fill=(255, 255, 255, 255))
    d.line([(7, 2), (7, 5), (8, 8), (9, 11), (9, 14)], fill=(210, 245, 255, 220))
    for y in (1, 6, 10, 14):
        d.point((6, y), fill=(165, 220, 255, 150))
        d.point((9, y), fill=(165, 220, 255, 150))
    im.save(ROOT / "entity/gate/rift_stream.png")


if __name__ == "__main__":
    save_runes()
    save_sigil()
    save_seal()
    save_paving()
    save_core()
    save_stream()
