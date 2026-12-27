"""The living city: the skins its rooms are wrapped in, its veins, and the sheet its plants and machines are cut from.

Skins repeat every 8 blocks at 64 pixels to the block. Everything is laid out in units of 32 to the block. Alpha is how far a pixel stands out, which decides which of two
skins wins where they meet. Run: python3 -I tools/city_textures.py [name ...]
"""
import os
import numpy as np
from PIL import Image

N = 256      # units across a sheet
Q = 2        # pixels to a unit
P = N * Q
OUT = os.path.join(os.path.dirname(__file__), '..', '..', 'src', 'main', 'resources', 'assets', 'riftfall', 'textures', 'living')
Y, X = np.mgrid[0:P, 0:P] / Q


def hexc(s):
    return np.array([int(s[i:i + 2], 16) for i in (0, 2, 4)], float)


def smooth(a, b, x):
    t = np.clip((x - a) / (b - a), 0, 1)
    return t * t * (3 - 2 * t)


def grid(r, nx, ny, x, y, w=N, h=N):
    """Value noise that wraps."""
    g = r.random((ny, nx))
    fx, fy = x / w * nx, y / h * ny
    ix, iy = np.floor(fx).astype(int), np.floor(fy).astype(int)
    tx, ty = fx - ix, fy - iy
    tx, ty = tx * tx * (3 - 2 * tx), ty * ty * (3 - 2 * ty)
    a = g[iy % ny, ix % nx] * (1 - tx) + g[iy % ny, (ix + 1) % nx] * tx
    b = g[(iy + 1) % ny, ix % nx] * (1 - tx) + g[(iy + 1) % ny, (ix + 1) % nx] * tx
    return a * (1 - ty) + b * ty


def fbm(r, nx, ny, x=None, y=None, octaves=4, fall=.5):
    x = X if x is None else x
    y = Y if y is None else y
    out, amp, total = 0, 1, 0
    for o in range(octaves):
        out = out + grid(r, nx << o, ny << o, x, y) * amp
        total += amp
        amp *= fall
    return out / total


def cells(r, pts, x=None, y=None, sx=1, sy=1):
    """Distance to the nearest and second nearest of some points, which one it was, and the offset from it. Wraps."""
    x = X if x is None else x
    y = Y if y is None else y
    d1 = np.full((P, P), 1e9)
    d2 = d1.copy()
    who = np.zeros((P, P), int)
    ox, oy = np.zeros((P, P)), np.zeros((P, P))
    for i, (px, py) in enumerate(pts):
        dx = (x - px + N / 2) % N - N / 2
        dy = (y - py + N / 2) % N - N / 2
        d = np.sqrt((dx * sx) ** 2 + (dy * sy) ** 2)
        near = d < d1
        d2 = np.where(near, d1, np.minimum(d2, d))
        who = np.where(near, i, who)
        ox, oy = np.where(near, dx, ox), np.where(near, dy, oy)
        d1 = np.where(near, d, d1)
    return d1, d2, who, ox, oy


def spread(r, n, sx=1, sy=1, tries=30):
    """Points that keep their distance."""
    pts = [r.random(2) * N]
    while len(pts) < n:
        best, far = None, -1
        for _ in range(tries):
            c = r.random(2) * N
            d = min(np.hypot(((c[0] - p[0] + N / 2) % N - N / 2) * sx, ((c[1] - p[1] + N / 2) % N - N / 2) * sy) for p in pts)
            if d > far:
                best, far = c, d
        pts.append(best)
    return pts


def lit(h, k=1.0):
    """Light from the upper left on a height field that wraps."""
    return ((h - np.roll(h, 1, 0)) * -1 + (h - np.roll(h, 1, 1)) * -.55) * -k * Q


def ramp(v, colours, steps=11, noise=None):
    """Tone to colour through a short ramp, in flat steps the way a painter would do it."""
    v = np.clip(v, 0, .9999)
    if noise is not None:
        v = np.clip(v + (noise - .5) / steps * .9, 0, .9999)
    v = np.floor(v * steps) / (steps - 1)
    c = np.array([hexc(s) for s in colours])
    f = v * (len(c) - 1)
    i = np.minimum(f.astype(int), len(c) - 2)
    t = (f - i)[..., None]
    return c[i] * (1 - t) + c[i + 1] * t


def mix(a, b, t):
    return a * (1 - t[..., None]) + b * t[..., None]


def save(name, rgb, alpha=None):
    a = np.full(rgb.shape[:2], 255.) if alpha is None else np.clip(alpha, 0, 1) * 255
    img = np.dstack([np.clip(rgb, 0, 255), a]).round().astype(np.uint8)
    os.makedirs(OUT, exist_ok=True)
    Image.fromarray(img, 'RGBA').save(os.path.join(OUT, name + '.png'), optimize=True)


# ---- skins

def shell(name, seed, tones, seam, metal, stain, glaze, clay):
    """Glazed panels in long courses, fitted close by something that likes curves. They have had a hundred years of weather since."""
    r = np.random.default_rng(seed)
    x = X + np.sin(Y / N * 2 * np.pi) * 4
    y = Y + np.sin(X / N * 2 * np.pi) * 5
    edge = np.zeros((P, P))
    who = np.zeros((P, P), int)
    px, py = np.zeros((P, P)), np.zeros((P, P))
    size = np.zeros((P, P, 2))
    rows, k, y0 = [100, 28, 84, 44], 0, 0
    for j, high in enumerate(rows):
        cuts = [[0, 72, 160], [24, 56, 120, 184, 224], [40, 136, 200], [0, 88, 128, 216]][j]
        for i, x0 in enumerate(cuts):
            wide = ((cuts[(i + 1) % len(cuts)] - x0) % N) or N
            dx, dy = (x - x0) % N, (y - y0) % N
            m = (dx < wide) & (dy < high)
            qx, qy = np.abs(dx - wide / 2) - (wide / 2 - 9), np.abs(dy - high / 2) - (high / 2 - 9)
            d = 9 - np.hypot(np.maximum(qx, 0), np.maximum(qy, 0)) - np.minimum(np.maximum(qx, qy), 0)
            edge[m], who[m], px[m], py[m] = d[m], k, dx[m], dy[m]
            size[m] = wide, high
            k += 1
        y0 += high
    grain, cloud = fbm(r, 48, 48, octaves=3), fbm(r, 4, 5, octaves=5)
    h = smooth(.6, 5, edge)
    tone = .70 + (r.random(k)[who] - .5) * .16 + (cloud - .5) * .34 + (grain - .5) * .07 - (py / np.maximum(size[..., 1], 1) - .5) * .14
    # A pressed line inside each panel, and fittings on some of them.
    line = np.exp(-((edge - 8.5) / .7) ** 2)
    tone -= line * .10
    style = r.integers(0, 5, k)[who]
    cx, cy = px - size[..., 0] / 2, py - size[..., 1] / 2
    slot = (style == 1) & (np.abs(cx) < 17) & (np.abs(cy) < 10)
    cut = slot & (cy % 4 < 1.7)
    ring = np.hypot(cx, cy)
    dial = (style == 2) & (ring < 11)
    tone = np.where(dial & (np.abs(ring - 9.5) < 1), .25, np.where(dial & (ring < 5) & (ring > 3.6), .3, tone))
    port = np.hypot((cx + 24) % 12 - 6, cy - size[..., 1] / 2 + 17)
    row = (style == 3) & (np.abs(cx) < 24)
    cut |= row & (port < 1.9)
    tone = np.where(cut, .10, tone)
    # Crazing, and a few cracks that went all the way.
    e1, e2, _, _, _ = cells(r, spread(r, 26), X + (fbm(r, 14, 14) - .5) * 26, Y + (fbm(r, 14, 14) - .5) * 26)
    crack = smooth(1.1, .3, e2 - e1) * smooth(.42, .54, fbm(r, 5, 5)) * (edge > 3)
    f1, f2, _, _, _ = cells(r, spread(r, 420, tries=4), X + (grain - .5) * 6, Y)
    craze = smooth(.9, .3, f2 - f1) * smooth(.52, .70, cloud)
    tone = tone - crack * .55 - craze * .12
    rgb = ramp(tone, tones, 26, r.random((P, P)))
    own = np.array([hexc(t) / 255 for t in glaze])[r.integers(0, len(glaze), k)[who]]
    rgb = rgb * own
    # Rain has run down from every joint and taken something with it.
    run = smooth(.46, .80, fbm(r, 40, 3)) * smooth(60, 0, py) * .75 + smooth(.52, .70, fbm(r, 9, 9)) * smooth(16, 1, edge) * .9
    rgb = mix(rgb, ramp(.25 + grain * .5 + (cloud - .5) * .4, stain, 12), np.clip(run, 0, .85))
    # The glaze has let go in sheets, and what it was put on is only clay.
    peel = fbm(r, 6, 6, octaves=5) + smooth(12, 0, edge) * .07
    bare = smooth(.635, .65, peel) * (edge > 1.2)
    rim = np.exp(-((peel - .635) / .008) ** 2) * (edge > 1.2)
    rgb = mix(rgb, ramp(.45 + (grain - .5) * .9 + (cloud - .5) * .8, clay, 14), bare)
    rgb = rgb * (1 - rim[..., None] * .5)
    rgb = mix(rgb, ramp(.35 + grain * .5, metal, 9), (edge < 1.5) * 1.)
    rgb = mix(rgb, np.zeros((P, P, 3)) + hexc(seam), smooth(.9, .4, edge))
    save(name, rgb, - bare * .13 + .34 + h * .50 + (grain - .5) * .05 - crack * .30 - cut * .34 - line * .06 - (dial & (np.abs(ring - 9.5) < 1)) * .1)


def growth(name, seed, tones, deep):
    """Muscle and bark at once: long strands that part round knots, wet in the folds."""
    r = np.random.default_rng(seed)
    x = X + (fbm(r, 3, 3) - .5) * 90 + (fbm(r, 9, 6) - .5) * 22
    y = Y + (fbm(r, 3, 3) - .5) * 40
    a = np.abs(grid(r, 22, 3, x, y) - .5) * 2
    b = np.abs(grid(r, 44, 7, x, y) - .5) * 2
    h = 1 - (a * .68 + b * .32)
    h = 1 - smooth(.35, 1, h) * .95
    fine = grid(r, 90, 14, x, y)
    tone = .10 + h * .62 + lit(h, .9) + (fine - .5) * .17 + (fbm(r, 5, 5) - .5) * .25
    rgb = ramp(tone, tones, 12, r.random((P, P)))
    rgb = mix(rgb, np.zeros((P, P, 3)) + hexc(deep), smooth(.30, .08, h) * .85)
    save(name, rgb, .12 + h * .85)


def paving(name, seed, tones, joint, hues):
    """Old setts, six-sided where nothing has moved them, sunk and split and patched where something has."""
    r = np.random.default_rng(seed)
    pts = [((i + .5 * (j % 2)) * (N / 12) + r.normal() * 1.1, j * (N / 14) + r.normal() * 1.1) for j in range(14) for i in range(12)]
    wob = (fbm(r, 20, 20) - .5) * 3
    d1, d2, who, ox, oy = cells(r, pts, X + wob, Y + (fbm(r, 20, 20) - .5) * 3, 1, .94)
    edge, n = d2 - d1, len(pts)
    split = np.abs(ox * np.cos(who * 2.4) + oy * np.sin(who * 2.4) + (fbm(r, 30, 30) - .5) * 5)
    crack = smooth(.9, .3, split) * (r.random(n)[who] > .80)
    sunk = r.random(n)[who]
    h = smooth(0, 5, edge) * (1 - crack * .6)
    grain, big = fbm(r, 56, 56, octaves=3), fbm(r, 3, 4, octaves=4)
    tone = .50 + (sunk - .5) * .30 + (grain - .5) * .22 + (big - .5) * .42 - crack * .35
    rgb = ramp(tone, tones, 24, r.random((P, P)))
    rgb = rgb * np.array([hexc(t) / 255 for t in hues])[r.integers(0, len(hues), n)[who]]
    dirt = smooth(.50, .68, fbm(r, 7, 7, octaves=5))
    rgb = mix(rgb, rgb * .5 + hexc(joint[0]) * .35, dirt * .8)
    grow = edge + (fbm(r, 16, 16) - .5) * 7
    rgb = mix(rgb, ramp(.10 + grain * .8, joint, 14), smooth(2.6, 1.6, grow))
    save(name, rgb, .16 + h * .42 + sunk * .12 + (grain - .5) * .16)


def moss(name, seed, tones, bloom):
    r = np.random.default_rng(seed)
    d1, d2, who, ox, oy = cells(r, spread(r, 240, tries=8))
    big = fbm(r, 5, 5)
    h = smooth(12, 0, d1)
    e1, _, who2, _, _ = cells(r, spread(r, 700, tries=3))
    tone = .16 + h * .34 + lit(h, .5) + smooth(6, 0, e1) * .22 + (big - .5) * .5
    rgb = ramp(tone, tones, 11, r.random((P, P)))
    f = (r.random(700)[who2] > .975) & (e1 < 1.7)
    rgb[f] = hexc(bloom)
    save(name, rgb, .35 + h * .45 + (big - .5) * .4)


def copper(name, seed, tones, green):
    r = np.random.default_rng(seed)
    row = (Y % 64)
    seam = np.minimum(row, 64 - row)
    col = ((X + (Y // 64) * 47) % 128)
    edge = np.minimum(seam, np.minimum(col, 128 - col))
    h = smooth(0, 5, edge)
    brush = grid(r, 8, 128, X, Y) * .6 + grid(r, 16, 256, X, Y) * .4
    tone = .50 + lit(h, .9) + (brush - .5) * .22 + (fbm(r, 4, 4) - .5) * .3
    rgb = ramp(tone, tones, 12, r.random((P, P)))
    v = fbm(r, 7, 7, octaves=5) + smooth(9, 0, edge) * .16 + smooth(20, 0, row) * .06
    rgb = mix(rgb, ramp(tone * .9 + (fbm(r, 30, 30) - .5) * .3, green, 9), smooth(.60, .72, v) * .8)
    rx, ry = (col % 32) - 16, row - 8
    rv = np.hypot(rx, ry)
    rgb[rv < 3.2] = rgb[rv < 3.2] * .8 + 40
    rgb[(rv < 4.6) & (rv >= 3.2)] *= .55
    save(name, rgb, .5 + h * .3)


def membrane(name, seed, tones, vein):
    """Thin skin with light behind it. Alpha is how much shines through."""
    r = np.random.default_rng(seed)
    x, y = X + (fbm(r, 5, 5) - .5) * 24, Y + (fbm(r, 5, 5) - .5) * 24
    d1, d2, who, _, _ = cells(r, spread(r, 60), x, y)
    e1, e2, _, _, _ = cells(r, spread(r, 420, tries=4), x, y)
    edge, fine = d2 - d1, e2 - e1
    tone = .30 + smooth(0, 22, edge) * .5 + (r.random(60)[who] - .5) * .25 + (fbm(r, 6, 6) - .5) * .3
    rgb = ramp(tone, tones, 12, r.random((P, P)))
    rgb = mix(rgb, np.zeros((P, P, 3)) + hexc(vein), smooth(1.6, .4, fine) * .35)
    rgb = mix(rgb, np.zeros((P, P, 3)) + hexc(vein), smooth(4.5, 1.2, edge) * .85)
    save(name, rgb, .25 + smooth(1, 10, edge) * .7)


# ---- veins

def veins(seed=5):
    """Red: branching veins. Green: capillaries. Blue: printed traces, which only ever turn by eighths."""
    r = np.random.default_rng(seed)
    red, blue = np.zeros((P, P)), np.zeros((P, P))

    def dab(a, x, y, w, v):
        x, y, w = x * Q, y * Q, w * Q * .72
        k = int(np.ceil(w)) + 2
        for j in range(int(y) - k, int(y) + k + 1):
            for i in range(int(x) - k, int(x) + k + 1):
                d = np.hypot(i - x, j - y)
                a[j % P, i % P] = max(a[j % P, i % P], v * np.clip(1.25 - d / max(w, .6), 0, 1))

    def grow(x, y, a, w, life):
        while life > 0 and w > .55:
            a += r.normal() * .20
            x += np.cos(a) * 1.2
            y += np.sin(a) * 1.2
            life -= 1
            dab(red, x, y, w, min(1, .45 + w * .2))
            if r.random() < .030 and w > .9:
                side = r.choice([-1, 1])
                grow(x, y, a + side * (.5 + r.random() * .6), w * .72, life * .7)
                w *= .93
            w *= .9985

    for i in range(4):
        grow(r.random() * N, r.random() * N, r.choice([-1, 1]) * np.pi / 2 + r.normal() * .5, 3.4, 190)
    for i in range(20):
        x, y = r.integers(0, 64, 2) * 4
        d = r.integers(0, 8)
        dab(blue, x, y, 3.2, 1)
        for seg in range(r.integers(2, 6)):
            for s in range(r.integers(3, 14) * 4):
                x += [1, 1, 0, -1, -1, -1, 0, 1][d]
                y += [0, 1, 1, 1, 0, -1, -1, -1][d]
                dab(blue, x, y, .8, .85)
                dab(blue, x + .5 * [1, 1, 0, -1, -1, -1, 0, 1][d], y + .5 * [0, 1, 1, 1, 0, -1, -1, -1][d], .8, .85)
            d = (d + r.choice([-1, 1])) % 8
        dab(blue, x, y, 3.2, 1)
    e1, e2, _, _, _ = cells(r, spread(r, 330, tries=5), X + (fbm(r, 6, 6) - .5) * 20, Y + (fbm(r, 6, 6) - .5) * 20)
    green = smooth(1.7, .4, e2 - e1)
    save('veins', np.dstack([red, green, blue]) * 255)


# ---- the cutting sheet: 8 by 8 swatches of 128 pixels

SWATCHES = ['leaf', 'blade', 'solar', 'petal', 'bark', 'stem', 'flesh', 'ceramic',
            'copper', 'glass', 'glow', 'moss', 'tooth', 'cable', 'eye', 'circuit',
            'wood', 'cloth', 'fern', 'grass', 'ivy', 'gullet', 'paper', 'pod',
            'chitin', 'wing', 'fur', 'wax', 'honey', 'skin', 'rust', 'dark']


def flora(seed=11):
    r = np.random.default_rng(seed)
    S = 64 * Q
    v, u = (np.mgrid[0:S, 0:S] + .5) / S      # v runs from the tip at 0 to the root at 1
    sheet = np.zeros((S * 8, S * 8, 4))

    def n(a, b, o=3):
        gx, gy = X[:S, :S], Y[:S, :S]
        out, amp = 0, 1.
        for k in range(o):
            out = out + grid(r, a << k, b << k, gx, gy, 64, 64) * amp
            amp /= 2
        return out / (2 - 2 ** (1 - o))

    def put(name, rgb, a=None, glow=None):
        i = SWATCHES.index(name)
        y0, x0 = i // 8 * S, i % 8 * S
        sheet[y0:y0 + S, x0:x0 + S, :3] = np.clip(rgb, 0, 255)
        sheet[y0:y0 + S, x0:x0 + S, 3] = 255 if a is None else np.clip(a, 0, 1) * 255

    dith = lambda: r.random((S, S))
    side = np.abs(u - .5) * 2
    rib = lambda k, slope: np.abs(((v + side * slope) * k) % 1 - .5) * 2
    # Greys to be tinted, except where the colour is the point.
    t = .62 + (n(5, 5) - .5) * .25 - smooth(.18, .0, rib(9, -.35)) * .16 + smooth(.5, .2, rib(9, -.35)) * .04
    t = np.where(side < .07, .92, np.where(side < .13, .42, t)) - smooth(.75, 1, side) * .16
    put('leaf', ramp(t, ['2a3020', '8c9c78', 'e8f2cc'], 12, dith()))
    t = .55 + (np.abs((u * 9) % 1 - .5) - .25) * .5 + (n(3, 9) - .5) * .25
    put('blade', ramp(np.where(side < .08, .95, t), ['30382a', '95a684', 'f0f8d8'], 12, dith()))
    # Solar cells laid out along a leaf's own veins.
    cell = np.minimum(np.abs(((v - side * .3) * 8) % 1 - .5), np.abs((side * 3) % 1 - .5) * .7)
    t = .30 + (n(4, 4) - .5) * .3 + smooth(.1, .9, 1 - v) * .28 + ((u * 6 + v * 5) % 1 > .8) * .10
    rgb = ramp(t, ['0a1026', '16305e', '2a63a0', '7cc4dc'], 12, dith())
    rgb = mix(rgb, np.zeros((S, S, 3)) + hexc('d99a5a'), ((side < .06) | (np.abs(((v - side * .3) * 8) % 1 - .5) > .455) | (np.abs((side * 3) % 1 - .5) > .465)) * .85)
    put('solar', rgb)
    t = .72 - smooth(.1, .0, np.abs((u * 11) % 1 - .5) * (1 - v * .3)) * .14 + (n(4, 3) - .5) * .25 - v * .18
    put('petal', ramp(t, ['4a4048', 'b8a8b0', 'fff4f4'], 12, dith()))
    h = np.abs(grid(r, 9, 2, X[:S, :S] + n(3, 3) * 14, Y[:S, :S], 64, 64) - .5) * 2
    put('bark', ramp(.15 + h * .7 + (n(9, 6) - .5) * .3, ['1c1714', '5c4c3e', 'a8957a', 'd8caa8'], 12, dith()))
    t = .55 + np.sin(u * np.pi * 2 * 6 + n(2, 2) * 3) * .16 + (n(8, 8) - .5) * .25
    put('stem', ramp(t, ['262c1e', '84946c', 'e4f0c4'], 11, dith()))
    t = .5 + (n(4, 4) - .5) * .7
    rgb = ramp(t, ['3a0c1c', '8e2440', 'd8566a', 'ffb4a4'], 12, dith())
    put('flesh', mix(rgb, np.zeros((S, S, 3)) + hexc('5a1030'), smooth(.12, .02, np.abs(n(5, 5) - .5)) * .7))
    t = .78 + (n(3, 3) - .5) * .2 - smooth(.90, 1, np.maximum(side, np.abs(v - .5) * 2)) * .4
    put('ceramic', ramp(t, ['7c7468', 'd4ccba', 'fffaee'], 12, dith()))
    t = .5 + (grid(r, 3, 60, X[:S, :S], Y[:S, :S], 64, 64) - .5) * .5 + np.sin(v * np.pi * 8) * .12
    rgb = ramp(t, ['3c1c14', '8c4a2c', 'd08850', 'ffd8a0'], 12, dith())
    put('copper', mix(rgb, ramp(t, ['1c4a44', '4c9884', 'a8dcc0'], 8), smooth(.58, .66, n(5, 5))))
    t = .55 + ((u + v) * 2 % 1 > .75) * .25 + (n(3, 3) - .5) * .2
    put('glass', ramp(t, ['2a5458', '8cc8c0', 'f0fff4'], 10, dith()))
    put('glow', ramp(.80 + (n(4, 4) - .5) * .35, ['a08050', 'ffe8b0', 'ffffff'], 10, dith()))
    put('moss', ramp(.5 + (n(9, 9) - .5) * 1.1, ['1c2a18', '5c7a3c', 'b8cc70'], 11, dith()))
    t = .35 + v * .1 + (1 - side) * .5 + (n(4, 12) - .5) * .2
    put('tooth', ramp(t, ['5c4830', 'c8b080', 'fff8dc'], 12, dith()))
    band = (v * 8) % 1
    put('cable', ramp(.25 + (1 - side) * .22 + (band < .10) * .16 - ((band > .10) & (band < .2)) * .12 + (n(6, 6) - .5) * .16, ['0c0c0e', '2c2c2e', '6c6c68', 'b8b4a8'], 11, dith()))
    # An eye that is also a lens.
    q = np.hypot(u - .5, v - .5) * 2
    ang = np.arctan2(v - .5, u - .5)
    rgb = ramp(.5 + np.sin(ang * 18) * .18 + (.6 - q) * .5, ['5a2408', 'e07818', 'ffd860', 'ffffe0'], 12, dith())
    rgb = mix(rgb, np.zeros((S, S, 3)) + hexc('0a0806'), ((np.abs(u - .5) * 3.2) ** 1.3 + (np.abs(v - .5) * 1.3) ** 1.3 < .26) * 1.)
    rgb = mix(rgb, ramp(.6 + (n(4, 4) - .5) * .3, ['a89888', 'f4ecdc', 'ffffff'], 6), (q > .70) * 1.)
    rgb = mix(rgb, np.zeros((S, S, 3)) + hexc('2a1408'), ((q > .64) & (q < .72)) * 1.)
    rgb[np.hypot(u - .36, v - .34) < .07] = 255
    put('eye', rgb)
    rgb = ramp(.35 + (n(4, 4) - .5) * .3, ['0c2420', '1c4c40', '3c8468'], 8, dith())
    tr = (np.abs((u * 8) % 1 - .5) < .13) & (np.floor(v * 8) % 3 != 1) | (np.abs((v * 8) % 1 - .5) < .13) & (np.floor(u * 8) % 3 == 1)
    put('circuit', mix(rgb, np.zeros((S, S, 3)) + hexc('f0c070'), tr * .9))
    put('wood', ramp(.5 + np.sin((u + (n(2, 2) - .5) * .5) * 40) * .15 + (n(12, 3) - .5) * .4, ['3a2416', '8a5c38', 'd0a068'], 11, dith()))
    put('cloth', ramp(.6 + ((X[:S, :S] + Y[:S, :S]) % 2) * .1 + (n(4, 4) - .5) * .3, ['504c48', 'b4aca0', 'f8f4e8'], 9, dith()))
    # Cut-outs. The rest of the sheet is solid because its shape comes from the model.
    al = np.zeros((S, S))
    for k in range(13):
        y0 = 60 - k * 4.4
        ln = 27 * np.sin(np.clip((k + 1.6) / 14, 0, 1) * np.pi) ** .7
        for s in (-1, 1):
            for i in range(int(ln)):
                x, y = 32 + s * (i + 1), y0 - i * .42
                w = 1.9 * (1 - i / max(ln, 1)) ** .5 + .3
                al[(np.abs(X[:S, :S] + .5 - x) < 1) & (np.abs(Y[:S, :S] + .5 - y) < w)] = 1
    al[(side < .05) & (v > .06)] = 1
    put('fern', ramp(.35 + (1 - v) * .35 + (n(8, 8) - .5) * .4, ['26301c', '84986c', 'e8f4c0'], 11, dith()), al)
    al = np.zeros((S, S))
    tone = np.zeros((S, S))
    for k in range(17):
        x0, lean, ln, w = 5 + r.random() * 54, r.normal() * 9, 34 + r.random() * 28, 1.6 + r.random() * 1.2
        for i in range(int(ln)):
            f = i / ln
            m = (np.abs(X[:S, :S] + .5 - (x0 + lean * f * f)) < w * (1 - f) + .35) & (np.floor(Y[:S, :S]) == 63 - i)
            al[m] = 1
            tone[m] = .25 + f * .55 + (k % 3) * .06
    put('grass', ramp(tone, ['20281a', '7c9060', 'f0f8c0'], 11, dith()), al)
    al = np.zeros((S, S))
    tone = np.zeros((S, S)) + .4
    for k in range(46):
        cx, cy, a, s = r.random() * 56 + 4, r.random() * 56 + 4, r.random() * 6.28, 4.5 + r.random() * 3.5
        px, py = X[:S, :S] + .5 - cx, Y[:S, :S] + .5 - cy
        a0, b0 = px * np.cos(a) + py * np.sin(a), -px * np.sin(a) + py * np.cos(a)
        m = np.abs(b0) < s * .55 * np.clip(1 - (a0 / s) ** 2, 0, 1) ** .7 * (np.abs(a0) < s)
        al[m] = 1
        base = .35 + r.random() * .4
        tone[m] = base
        tone[m & (np.abs(b0) < .7)] = base + .25
    put('ivy', ramp(tone, ['1e2818', '7c9068', 'ecf8c8'], 11, dith()), al)
    t = .55 + np.sin(v * np.pi * 22 + np.sin(u * 9) * .8) * .22 + (n(4, 4) - .5) * .3
    put('gullet', ramp(t * (.55 + side * .5), ['1e0412', '6c1230', 'c83c50', 'ff9c84'], 12, dith()))
    put('paper', ramp(.75 + (n(3, 5) - .5) * .4, ['8c7c60', 'e4d8b8', 'fffcec'], 9, dith()))
    t = .5 + np.sin(u * np.pi * 16) * .14 + smooth(.1, .5, v) * .2 + (n(5, 5) - .5) * .25
    put('pod', ramp(t, ['3c3018', 'a89048', 'fff0a0'], 12, dith()))
    t = .30 + smooth(.4, 0, np.abs(u - .35)) * .35 + (n(4, 4) - .5) * .3 - ((v * 5) % 1 < .1) * .2
    put('chitin', ramp(t, ['100c14', '3c3440', '8c849c', 'f0e8ff'], 12, dith()))
    e1 = np.minimum(np.abs((u * 5 + v * 2) % 1 - .5), np.abs((v * 6 - u * 1.4) % 1 - .5))
    put('wing', ramp(np.where(e1 < .06, .25, .8 + (n(3, 3) - .5) * .3), ['30281c', 'b0b8a8', 'ffffff'], 9, dith()))
    put('fur', ramp(.5 + (n(26, 7) - .5) * 1.1, ['24180c', 'a07838', 'ffe08c'], 11, dith()))
    hx = np.abs((u * 4 + (np.floor(v * 4) % 2) * .5) % 1 - .5), np.abs((v * 4) % 1 - .5)
    hq = np.maximum(hx[0] * .9 + hx[1] * .5, hx[1])
    put('wax', ramp(np.where(hq > .40, .85, .30 + hq * .5) + (n(4, 4) - .5) * .2, ['4c2a08', 'c07c1c', 'ffd468', 'fff4c0'], 12, dith()))
    put('honey', ramp(.6 + (n(3, 3) - .5) * .7, ['7c3400', 'e08808', 'ffcc38', 'fff4a0'], 12, dith()))
    put('skin', ramp(.6 + (n(4, 4) - .5) * .4 + (n(16, 16) - .5) * .15, ['4c4440', 'b0a090', 'f8ecd8'], 11, dith()))
    put('rust', ramp(.5 + (n(6, 6) - .5) * 1., ['2c140c', '8c4420', 'd88c4c'], 10, dith()))
    put('dark', ramp(.4 + (n(5, 5) - .5) * .6, ['06080a', '14181c', '2c343a'], 7, dith()))
    os.makedirs(OUT, exist_ok=True)
    Image.fromarray(sheet.round().astype(np.uint8), 'RGBA').save(os.path.join(OUT, 'flora.png'), optimize=True)


def terraces():
    shell('terraces_shell', 21, ['2e2c29', '6e6a62', 'a49e92', 'd6d0c2'], '14110f', ['2c1c14', '6c4630', 'a07c5c'], ['1e2018', '444634', '7c765a'],
          ['ffffff', 'f2f0e8', 'f8f6f0', 'e0e8e0', 'f0e8dc', 'b8cac4', 'd0b4a4'], ['2a221c', '544a3e', '786a5a', '9a8c78'])
    growth('terraces_growth', 22, ['171d19', '29332b', '3c4635', '56583f', '78745a'], '221a18')
    paving('terraces_ground', 23, ['1e1b19', '4c4640', '7e766a', 'b4aa98'], ['12160e', '2e3a1e', '56642e', '848a4a'], ['ffffff', 'e4d0c0', 'd4b4a4', 'c0beb8', 'e8e0d0', 'b0b4ac'])
    moss('terraces_soft', 24, ['0c140e', '20301c', '42562c', '727c42', 'aaa868'], 'd8d0a0')
    copper('terraces_metal', 25, ['1c1410', '46302a', '74543f', 'a08468', 'd0c0a0'], ['1c2a28', '42584e', '7a8a7a'])
    membrane('terraces_skin', 26, ['3a1c10', '80502a', 'c09050', 'e8d098'], '3a1c14')


ALL = {'terraces': terraces, 'veins': veins, 'flora': flora}
