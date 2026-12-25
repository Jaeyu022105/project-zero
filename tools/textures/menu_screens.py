"""Art for the opening screens: the menu plates and logo are copied in by hand (see plates()), the rest is drawn here.

    python tools/textures/menu_screens.py [folder with sunset.png night.png day.png logo.png]

Writes textures/gui/menu/* and our versions of the vanilla menu widgets (assets/minecraft/textures/gui/...).
"""
import json, os, sys
from PIL import Image, ImageDraw, ImageFilter, ImageEnhance

ROOT = os.path.join(os.path.dirname(__file__), '..', '..', 'src', 'main', 'resources', 'assets')
MENU = os.path.join(ROOT, 'projectzero', 'textures', 'gui', 'menu')
GUI = os.path.join(ROOT, 'minecraft', 'textures', 'gui')
SPR = os.path.join(GUI, 'sprites', 'widget')
CYAN, DIM, ROW, HOVER, OFF, DEEP, WHITE = (63, 208, 255), (31, 90, 120), (14, 28, 44), (22, 50, 74), (10, 17, 26), (6, 12, 22), (255, 255, 255)
LABEL, MUTED = (127, 232, 255), (128, 144, 160)


def save(im, folder, name, meta=None):
    os.makedirs(folder, exist_ok=True)
    path = os.path.join(folder, name + '.png')
    im.save(path)
    if meta:
        with open(path + '.mcmeta', 'w', newline='\n') as f:
            json.dump(meta, f, indent=2)
            f.write('\n')


def nine(w, h, border):
    return {'gui': {'scaling': {'type': 'nine_slice', 'width': w, 'height': h, 'border': border}}}


def box(w, h, fill, edge, ticks=0, bar=False):
    """A System button face: soft top-lit fill, one pixel edge, optional white corner ticks and cyan left bar."""
    im = Image.new('RGBA', (w, h))
    p = im.load()
    for y in range(h):
        k = 1.18 - .36 * y / max(1, h - 1)
        c = tuple(min(255, int(v * k)) for v in fill)
        for x in range(w):
            p[x, y] = c + (238,)
    d = ImageDraw.Draw(im)
    d.rectangle((0, 0, w - 1, h - 1), outline=edge + (255,))
    if bar:
        d.rectangle((1, 1, 2, h - 2), fill=CYAN + (255,))
    for i in range(ticks):
        for x, y in ((i, 0), (0, i), (w - 1 - i, 0), (w - 1, i), (i, h - 1), (0, h - 1 - i), (w - 1 - i, h - 1), (w - 1, h - 1 - i)):
            p[x, y] = WHITE + (255,)
    return im


def widgets():
    b = nine(200, 20, 4)
    save(box(200, 20, ROW, DIM), SPR, 'button', b)
    save(box(200, 20, HOVER, CYAN, 3, True), SPR, 'button_highlighted', b)
    save(box(200, 20, OFF, (20, 32, 44)), SPR, 'button_disabled', b)
    save(box(200, 20, DEEP, DIM), SPR, 'text_field', nine(200, 20, 1))
    save(box(200, 20, DEEP, CYAN), SPR, 'text_field_highlighted', nine(200, 20, 1))
    save(box(200, 20, DEEP, DIM), SPR, 'slider', nine(200, 20, 1))
    save(box(200, 20, DEEP, CYAN), SPR, 'slider_highlighted', nine(200, 20, 1))
    save(box(8, 20, (30, 92, 124), LABEL), SPR, 'slider_handle', nine(8, 20, 2))
    save(box(8, 20, (52, 148, 190), WHITE), SPR, 'slider_handle_highlighted', nine(8, 20, 2))
    for on in (0, 1):
        for hot in (0, 1):
            im = box(17, 17, HOVER if hot else ROW, CYAN if hot else DIM, 3 if hot else 0)
            if on:
                d = ImageDraw.Draw(im)
                d.rectangle((4, 4, 12, 12), fill=CYAN + (255,))
                d.rectangle((6, 6, 10, 10), fill=WHITE + (255,))
            save(im, SPR, 'checkbox' + ('_selected' if on else '') + ('_highlighted' if hot else ''))
    save(box(6, 32, (40, 130, 168), CYAN), SPR, 'scroller', nine(6, 32, 1))
    save(Image.new('RGBA', (6, 32), DEEP + (210,)), SPR, 'scroller_background', nine(6, 32, 1))
    for name, fill, edge, sel in (('tab', ROW, DIM, 0), ('tab_highlighted', HOVER, CYAN, 0), ('tab_selected', HOVER, CYAN, 1), ('tab_selected_highlighted', HOVER, CYAN, 1)):
        im = box(130, 24, fill, edge)
        d = ImageDraw.Draw(im)
        if sel:
            d.rectangle((1, 1, 128, 2), fill=CYAN + (255,))
            d.rectangle((1, 23, 128, 23), fill=HOVER + (238,))
        else:
            im.paste((0, 0, 0, 0), (0, 0, 130, 2))
            d.line((0, 2, 129, 2), fill=edge + (255,))
        save(im, SPR, name, nine(130, 24, {'left': 2, 'top': 3, 'right': 2, 'bottom': 1}))
    line = Image.new('RGBA', (32, 2))
    for x in range(32):
        line.putpixel((x, 0), CYAN + (128,))
        line.putpixel((x, 1), DEEP + (150,))
    for n in ('header_separator', 'inworld_header_separator'):
        save(line, GUI, n)
    for n in ('footer_separator', 'inworld_footer_separator'):
        save(line.transpose(Image.FLIP_TOP_BOTTOM), GUI, n)
    save(Image.new('RGBA', (32, 32), DEEP + (96,)), GUI, 'menu_list_background')
    save(Image.new('RGBA', (16, 16), DEEP + (110,)), GUI, 'tab_header_background')


HORIZON, GATE = 487, (1152.5, 466.5, 174.5, 168.5)     # in a 1600x900 plate; the gate: centre, half width, half height


def mend(sunset, night):
    """The game's clouds cover the light round the gate above the horizon and leave a hard line across the sky.
    Fades that line out and carries the ring of light all the way round. Takes and returns 1600x900 pictures."""
    import numpy as np
    s, n = (np.asarray(im.convert('RGB')).astype(np.float32) for im in (sunset, night))
    h, w = s.shape[:2]
    yy, xx = np.mgrid[0:h, 0:w]
    cx, cy, r0, ry = GATE
    r = np.hypot(xx - cx, (yy - cy) * r0 / ry)
    sky = (s[..., 0] > 1.45 * s[..., 2]) & (s[..., 0] > 95)      # both plates share one camera
    rng = np.random.default_rng(3)
    out = []
    for im, warm in ((s, True), (n, False)):
        im = im.copy()
        clear = sky & (r > r0 * 1.5)
        for c in range(3):
            up = [im[HORIZON - 14:HORIZON - 4, x, c][clear[HORIZON - 14:HORIZON - 4, x]] for x in range(w)]
            dn = [im[HORIZON + 4:HORIZON + 14, x, c][clear[HORIZON + 4:HORIZON + 14, x]] for x in range(w)]
            ok = np.array([len(a) > 5 and len(b) > 5 for a, b in zip(up, dn)])
            step = np.interp(np.arange(w), np.nonzero(ok)[0], [dn[x].mean() - up[x].mean() for x in np.nonzero(ok)[0]])
            step = np.convolve(np.pad(step, 40, 'edge'), np.ones(81) / 81, 'valid')
            d = (yy - HORIZON + .5) / 150.0
            fall = np.clip(1 - np.abs(d), 0, 1) ** 2 * .5
            im[..., c] += np.where(sky, np.where(d < 0, 1, -1) * fall * step[None, :], 0)
        for y in range(HORIZON - 4, HORIZON + 5):      # the seam itself
            k = (y - HORIZON + 5) / 10
            line = sky[HORIZON - 5] & sky[HORIZON + 5]
            im[y][line] = (im[HORIZON - 5] * (1 - k) + im[HORIZON + 5] * k)[line]
        # the light, measured where nothing hides it (lower left) and smoothed, then drawn afresh all the way round,
        # so that no half of the ring looks different from the other
        ang = np.degrees(np.arctan2(yy - cy, xx - cx))
        seen = (ang > 125) & (ang < 165)
        far = im[seen & (r > r0 * 1.42) & (r < r0 * 1.5)].mean(0)
        radii = np.arange(int(r0) - 1, int(r0 * 1.5))
        glow = np.array([np.clip(im[seen & (np.abs(r - k) < 1)].mean(0) - far, 0, None) for k in radii])
        shell = np.stack([np.interp(r, radii, glow[:, c], right=0) for c in range(3)], -1)      # the game's own, in steps
        core = np.argmax(glow.sum(1))
        glow[:core] = glow[core]                        # the light starts right at the gate's edge
        soft = np.stack([np.convolve(np.pad(g, 12, 'edge'), np.hanning(27)[1:-1] / np.hanning(27).sum(), 'valid') for g in glow.T], -1)
        k = np.clip((radii - r0 * 1.06) / (r0 * .08), 0, 1)[:, None]
        glow = (glow * (1 - k) + soft * k) * np.clip((radii[-1] - radii) / 30, 0, 1)[:, None]
        add = np.stack([np.interp(r, radii, glow[:, c], right=0) for c in range(3)], -1)
        sun = (warm & (im.min(-1) > 215) & (r > r0 * 1.02) & (yy > cy + r0 * .75))[..., None]
        near = np.clip((r0 * 1.5 - r) / (r0 * .1), 0, 1)[..., None]
        flat = np.stack([np.minimum(im[..., c], far[c]) for c in range(3)], -1)
        halo = np.where(sun, im, im * (1 - near) + flat * near + add)
        rock = ~sky & (xx > cx + r0 * .9) & (r > r0 * 1.14)       # the islands in front catch a little of it
        halo = np.where(rock[..., None], np.clip(im - shell * .8, im * .35, None) + add * .5, halo)
        reach = 1.24 + (0 if warm else .19) * np.clip((HORIZON + 45 - yy) / 40, 0, 1)      # further up lie scraps of cloud and halo
        fresh = (np.clip((r0 * reach - r) / (r0 * .1), 0, 1))[..., None] * ~sun
        halo = halo * (1 - fresh) + np.clip(far + add, 0, 255) * fresh
        # a round, clean edge: light outside, the gate's dark inside
        dark = im[(r > r0 * .9) & (r < r0 * .95)].mean(0)
        inner = np.where((r > r0 * .965)[..., None], dark, im)
        edge = np.clip(r - r0 + 1, 0, 1)[..., None]
        im = inner * (1 - edge) + halo * edge
        im += rng.uniform(-.5, .5, im.shape)      # no bands in the long fades
        out.append(Image.fromarray(np.clip(im + .5, 0, 255).astype(np.uint8)))
    return out


def plates(src):
    """Plates are shots of our own world taken in the real game (HUD off); logo.png comes from the logo tool."""
    blur = {'texture': {'blur': True, 'clamp': True}}
    sunset, night, day = (Image.open(os.path.join(src, n + '.png')).convert('RGB').resize((1600, 900), Image.LANCZOS)
                          for n in ('sunset', 'night', 'day'))
    sunset, night = mend(sunset, night)
    for n, im in (('sunset', sunset), ('night', night), ('day', day)):
        save(im, MENU, n, blur)
    soft = night.resize((320, 180), Image.BOX).filter(ImageFilter.GaussianBlur(3))
    save(ImageEnhance.Brightness(soft).enhance(1.25), MENU, 'soft', blur)
    save(Image.open(os.path.join(src, 'logo.png')).convert('RGBA'), MENU, 'logo', blur)


if __name__ == '__main__':
    widgets()
    if len(sys.argv) > 1:
        plates(sys.argv[1])
