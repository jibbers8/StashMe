"""The sheet behind the title, the class page, the way down and the workers' clothes, on 512x512.

Two rows of 64px surfaces, most of them the city's own from city.py, then rows of 32px materials. Rooms use sixteen pixels to a block; a
costume uses two to a sixteenth, as the mobs do. Cloth, hide, leaf and petal are grey and take their dye from the vertex colour. The order
of SURFACES and then TILES is the order of com.riftfall.client.stage.Tile.
"""
import math
import random

from PIL import Image

from . import city
from .city import BARK, CERAMIC, COPPER, FLESH, JOINT, LEAFY, SHADE
from .common import FIRE, INK, IRON, OAK, VERD, Canvas, Noise, clamp, fractal, mix, pick, ramp, rgb, save, voronoi

T, BIG = 32, 64
GREY = ramp("#4d4d4d", "#6e6e6e", "#8c8c8c", "#a6a6a6", "#bebebe", "#d6d6d6", "#efefef")
AMBER = ramp("#3a1c0c", "#7c3c14", "#c06c20", "#eca040", "#ffd880", "#fff4cc")
SURFACES, TILES = [], []


def surface(fn):
    SURFACES.append(fn)
    return fn


def tile(fn):
    TILES.append(fn)
    return fn


def rnd(seed):
    return random.Random("riftfall-menus-" + seed)


def grain(seed, cells=(8, 4, 2), weights=(3, 2, 1)):
    return fractal("m" + seed, T, cells, weights)


def edge(x, y):
    d = min(x, y, T - 1 - x, T - 1 - y)
    return d, x == d or y == d and x != T - 1 - d


# ---------------------------------------------------------------- surfaces, 64px

for _fn in (city.wall, lambda: city.wall(.66), city.plain, city.pillar, city.trunk, city.canopy, city.floor, city.overgrown, city.deck, city.metal,
            city.skin, city.growth, city.vault, city.cornice):
    SURFACES.append(_fn)


@surface
def glazed():
    """White tiles, as a depot has, crazed and a little green at the joints. A few have come off, and what is behind is not wall."""
    n, f, r = fractal("glz", BIG, (16, 8, 4), (3, 2, 1)), Noise("glzf", BIG, 2), rnd("glazed")
    gone = {(r.randrange(4), r.randrange(8)) for _ in range(4)}
    tone = {}

    def g(x, y):
        row = y // 8
        xx = (x + (8 if row % 2 else 0)) % BIG
        k = (xx // 16, row)
        a, b = xx % 16, y % 8
        if a == 0 or b == 0:
            return mix(CERAMIC[1], LEAFY[2], .6) if n(x, y) > .58 else CERAMIC[1]
        if k in gone:
            return pick(FLESH, clamp(.42 + (f(x, y // 3) - .5) * .5 - (.25 if b == 1 or a == 1 else 0), .02, .8))
        t = tone.setdefault(k, r.random() * .16 - .08)
        v = .74 + t + (n(x, y) - .5) * .34 + (.16 if a == 1 or b == 1 else -.16 if a == 15 or b == 7 else 0)
        return pick(CERAMIC, clamp(v, .05, .98))
    return Canvas(BIG).each(g)


@surface
def setts():
    """The avenue: small square stones laid in fans by somebody who cared, with moss keeping the lines."""
    n, f = fractal("set", BIG, (16, 8, 4), (3, 2, 1)), Noise("setf", BIG, 2)

    def g(x, y):
        yy = (y + int(3 * math.sin(x * math.pi / 16))) % BIG
        row = yy // 8
        a, b = (x + (4 if row % 2 else 0)) % 8, yy % 8
        if a == 0 or b == 0:
            return pick(LEAFY, clamp(.12 + n(x, y) * .5, 0, .9))
        t = ((x + (4 if row % 2 else 0)) // 8 * 7 + row * 5) % 9 / 9. * .22 - .11
        return pick(CERAMIC, clamp(.42 + t + (n(x, y) - .5) * .4 + (f(x, y) - .5) * .2 + (.14 if a == 1 or b == 1 else -.12 if a == 7 or b == 7 else 0), .05, .9))
    return Canvas(BIG).each(g)


# ---------------------------------------------------------------- the city's materials, 32px

SWATCH = dict(LEAF=0, BLADE=1, SOLAR=2, PETAL=3, STEM=5, FLESH=6, CERAMIC=7, COPPER=8, GLASS=9, MOSS=11, TOOTH=12, CABLE=13, WOOD=16, FERN=18, GRASS=19,
              IVY=20, GULLET=21, POD=23, HIVE=27, HONEY=28, RUST=30, DARK=31, PANE=32, PANE_DARK=33, SIGN=34, VERDIGRIS=36, SLATE=37, BARK=38, SAP=40, SHELF=41)
CITY = sorted(SWATCH, key=SWATCH.get)
for _k in CITY:
    TILES.append(city.SWATCHES[SWATCH[_k]])


@tile
def iron():
    n = grain("iron")

    def f(x, y):
        d, lit = edge(x, y)
        return pick(IRON, .42 + (n(x, y) - .5) * .55 + (.3 if d == 0 and lit else -.22 if d == 0 else 0))
    return Canvas(T).each(f)


@tile
def rings():
    """A limb, cut across. The middle is not wood any more."""
    n = grain("rings")
    w = ramp("#5a3a1e", "#80582e", "#a87c46", "#cba264", "#e2c48a")

    def f(x, y):
        dx, dy = x - 15.5, y - 16.5
        d = math.hypot(dx, dy) * (1 + .06 * math.sin(math.atan2(dy, dx) * 3)) + n(x, y) * 1.6
        if d > 15.2:
            return pick(BARK, .3 + n(x, y) * .6)
        if d < 2.6:
            return "#c03a2c" if d > 1.2 else "#ff9a5a"
        if abs(math.atan2(dy, dx) - .5) < .07 and d > 6:
            return w[0]
        return w[int(clamp(4.4 - (d % 2.6) * 1.05 - (.8 if d < 5 else 0), 0, 4))]
    return Canvas(T).each(f)


@tile
def foliage():
    """Small leaves, packed. Nothing behind them shows."""
    r = rnd("foliage")
    c = Canvas(T).each(lambda x, y: LEAFY[0])
    for k in range(90):
        x, y, t = r.randrange(T), r.randrange(T), .2 + k / 90. * .55 + r.uniform(-.12, .12)
        for i, row in enumerate((".ab.", "aabb", "aabc", ".bc.")):
            for j, ch in enumerate(row):
                if ch != ".":
                    c.set((x + j) % T, (y + i) % T, pick(LEAFY, clamp(t + {"a": .14, "b": 0, "c": -.16}[ch], .02, .98)))
    return c


@tile
def comb():
    """Open comb, cells eight wide, some of them full."""
    r = rnd("comb")
    full = {(i, j): r.random() for i in range(4) for j in range(6)}
    wax = ramp("#6a3c12", "#98601e", "#c88a30", "#e8b44e")

    def f(x, y):
        j = y // 6 % 6
        xx = (x + (4 if j % 2 else 0)) % T
        a, b, k = xx % 8, y % 6, full[(xx // 8, j)]
        if a in (0, 7) and b in (0, 5) or b == 0:
            return wax[3 if b == 0 else 2]
        if a == 0 or a == 7:
            return wax[2 if a else 3]
        if k > .55:
            return pick(AMBER[1:], clamp(.35 + k * .4 + (.2 if b == 1 else -.1 if b == 5 else 0) + (.2 if a == 2 and b == 2 else 0), 0, .95))
        return "#2a1406" if b > 1 else "#3e200a"
    return Canvas(T).each(f)


@tile
def porcelain():
    """Insulator glaze, in ribs: brown where it is thin."""
    def f(x, y):
        k = y % 5
        v = (.95, .8, .62, .4, .14)[k] - (.16 if x in (0, 31) else 0) + (.06 if x < 8 else 0)
        return pick(ramp("#4a3a30", "#7e776a", "#a9a797", "#c9cabb", "#e6e8da", "#fbfcf0"), clamp(v, 0, .98))
    return Canvas(T).each(f)


@tile
def iris():
    """The city looking. Twenty eight across, for something the size of a house."""
    n = grain("iris")

    def f(x, y):
        dx, dy = x - 15.5, y - 15.5
        d, a = math.hypot(dx, dy), math.atan2(dy, dx)
        if d < 4.6:
            return "#0a0806"
        if d < 5.8:
            return "#5a200c"
        if d < 14.2:
            ray = (math.floor(a / math.pi * 17) % 2) * .13 + (n(x, y) - .5) * .3
            return pick(AMBER, clamp(.86 - (d - 5.8) * .052 + ray, .1, .98))
        return "#2a120a" if d < 15.6 else None
    return Canvas(T).each(f).rect(9, 8, 12, 11, "#fff8dc").rect(20, 21, 21, 22, "#ffe2a0")


@tile
def seeds():
    """The disc of a flower: seeds in their two spirals, the way a flower counts."""
    c = Canvas(T).each(lambda x, y: "#2a1509" if (x + y) % 3 else "#381d0c")
    for k in range(150):
        r, a = 1.32 * math.sqrt(k), k * 2.39996
        x, y = int(round(15.5 + r * math.cos(a))), int(round(15.5 + r * math.sin(a)))
        c.set(x, y, AMBER[2 if k % 5 else 3]).set(x + 1, y, AMBER[1])
    return c


@tile
def lens():
    """A lamp's glass, lit, in panes."""
    def f(x, y):
        a, b = x % 8, y % 8
        d = max(abs(x - 15.5), abs(y - 15.5)) / 16
        if a == 0 or b == 0:
            return AMBER[2]
        return pick(AMBER[3:], clamp(1 - d * .8 + (.2 if a == 1 or b == 1 else 0), 0, .98))
    return Canvas(T).each(f)


@tile
def signal():
    """Signal red with one white bar, enamel, chipped to the iron."""
    n = grain("signal")

    def f(x, y):
        d, lit = edge(x, y)
        if n(x, y) > .77:
            return pick(IRON[1:5], n(y, x))
        v = .55 + (n(x, y) - .5) * .4 + (.25 if d == 0 and lit else -.25 if d == 0 else 0)
        return pick(CERAMIC[3:], v) if 13 <= y <= 18 else pick(ramp("#5a1712", "#8a261b", "#b83a28", "#d6563c"), v)
    return Canvas(T).each(f)


@tile
def notice():
    """An enamel plate with writing on it: a heading and three lines, and a shoot out of one corner."""
    r = rnd("notice")
    c = Canvas(T).each(lambda x, y: pick(ramp("#142420", "#1a2e29", "#213a33"), grain("notice")(x, y)))
    c.frame(0, 0, 31, 31, COPPER[5], COPPER[2]).rect(5, 5, 26, 8, CERAMIC[5])
    for x in range(8, 26, 4):
        c.rect(x, 5, x, 7, SHADE[2])
    for y in range(13, 27, 4):
        x = 5
        while x < 25 - (6 if y > 22 else 0):
            w = r.randrange(2, 6)
            c.rect(x, y, min(26, x + w - 1), y + 1, CERAMIC[4])
            x += w + 1
    for x, y in ((29, 30), (28, 29), (27, 28), (27, 27), (25, 28), (26, 26), (29, 27), (30, 26), (24, 27)):
        c.set(x, y, LEAFY[4 + (x + y) % 3])
    return c


@tile
def dial():
    """The time clock. Twelve marks, two hands, and the middle of it is awake."""
    n = grain("dial")

    def f(x, y):
        dx, dy = x - 15.5, y - 15.5
        d, a = math.hypot(dx, dy), math.atan2(dy, dx)
        if d > 15.8:
            return None
        if d > 13.6:
            return COPPER[5 if dx + dy < 0 else 3]
        if 10.4 < d < 13 and abs((a / math.pi * 6 + .5) % 1 - .5) < .16:
            return "#241c14"
        if d < 1.4:
            return INK
        if d < 4.8:
            return pick(AMBER[1:5], clamp(1 - d * .16 + (n(x, y) - .5) * .3, 0, .98))
        if d < 5.8:
            return "#4a2412"
        return pick(CERAMIC[4:], .75 + (n(x, y) - .5) * .7)
    return Canvas(T).each(f)


@tile
def ticket():
    """Tickets, six to a strip, printed on what the machine has: leaf. One half fits a pocket, the other is still growing."""
    c = Canvas(T)
    for k in range(4):
        y = k * 8
        for i in range(7):
            w = (3, 5, 6, 6, 6, 5, 4)[i]
            for x in range(8 - w, 8 + w):
                c.set(x, y + i, pick(LEAFY, .62 + (.2 if x < 6 else 0) - i * .03))
        c.rect(7, y, 7, y + 6, LEAFY[6]).rect(3, y + 2, 5, y + 2, LEAFY[1]).rect(9, y + 2, 12, y + 2, LEAFY[1]).rect(3, y + 4, 5, y + 4, LEAFY[1])
        c.set(10, y + 4, None).set(8, y + 7, LEAFY[4]).set(7, y + 7, LEAFY[4])
        c.px.pop((10, y + 4), None)
    return c


@tile
def digits():
    """0 to 9 in lamps, three by five, two pixels each, five to a row, with SHIFT along the bottom."""
    c = Canvas(T)
    for k in range(10):
        rows = {0: (7, 5, 5, 5, 7), 1: (2, 6, 2, 2, 7), 2: (7, 1, 7, 4, 7), 3: (7, 1, 3, 1, 7), 4: (5, 5, 7, 1, 1), 5: (7, 4, 7, 1, 7), 6: (7, 4, 7, 5, 7), 7: (7, 1, 1, 2, 2),
                8: (7, 5, 7, 5, 7), 9: (7, 5, 7, 1, 7)}[k]
        ox, oy = k % 5 * 6, k // 5 * 12
        for y, row in enumerate(rows):
            for x in range(3):
                on = row >> 2 - x & 1
                c.rect(ox + x * 2, oy + y * 2, ox + x * 2, oy + y * 2, AMBER[4] if on else "#1a120c").rect(ox + x * 2 + 1, oy + y * 2, ox + x * 2 + 1, oy + y * 2 + 1, AMBER[3] if on else "#140e0a")
                c.set(ox + x * 2, oy + y * 2 + 1, AMBER[3] if on else "#140e0a")
    # And what they are counting.
    for k, rows in enumerate(((7, 4, 7, 1, 7), (5, 5, 7, 5, 5), (7, 2, 2, 2, 7), (7, 4, 6, 4, 4), (7, 2, 2, 2, 2))):
        for y, row in enumerate(rows):
            for x in range(3):
                if row >> 2 - x & 1:
                    c.set(k * 4 + x, 25 + y, AMBER[4])
    return c


# ---------------------------------------------------------------- stuffs, dyed by the vertex colour

def stuff(seed, weave, lo=.5, soft=.35):
    """Hem along the edge (light on the lit sides), then whatever the weave says."""
    n = grain(seed)

    def f(x, y):
        d, lit = edge(x, y)
        v = lo + (n(x, y) - .5) * soft + weave(x, y)
        if d == 0:
            v += .22 if lit else -.26
        elif d == 1:
            v -= .1
        return pick(GREY, v)
    return Canvas(T).each(f)


@tile
def cloth():
    return stuff("cloth", lambda x, y: .06 if (x + y) % 2 else -.03, .56, .4)


@tile
def wool():
    n = Noise("mwool", T, 2)
    return stuff("wool", lambda x, y: (.16 if (x // 2 + y) % 3 == 0 else -.05) + (n(x * 3, y * 3) - .5) * .2, .52)


@tile
def hide():
    s = rnd("hide")
    c = stuff("hide", lambda x, y: 0, .5, .75)
    for _ in range(16):
        x, y, w = s.randrange(3, 26), s.randrange(3, 28), s.randrange(2, 5)
        c.rect(x, y, x + w, y, GREY[1]).rect(x, y + 1, x + w, y + 1, GREY[4])
    for i in range(3, 29, 3):
        for x, y in ((i, 2), (i, 29), (2, i), (29, i)):
            c.set(x, y, GREY[5])
    return c


@tile
def linen():
    n = Noise("mlin", T, 4)
    return stuff("linen", lambda x, y: .12 * math.sin((x + 3 * n(x, y)) * math.pi / 5), .72, .3)


@tile
def folds():
    """Heavy cloth hanging."""
    n = Noise("mfold", T, 4)
    return stuff("fold", lambda x, y: (.16, .08, -.04, -.2, -.3)[(x + (1 if n(x, y) > .6 else 0)) % 5], .6, .2)


@tile
def rubber():
    """Thick gloves and boots: flat, with a seam and a worn shine at the top."""
    return stuff("rubber", lambda x, y: -.25 if x == 16 else .14 if y in (3, 4) else 0, .5, .16)


@tile
def gauze():
    """Bandage, going round and round."""
    n = Noise("mgauze", T, 2)
    return stuff("gauze", lambda x, y: (-.3 if (y + x // 8) % 6 == 0 else .1 if (y + x // 8) % 6 == 1 else 0) + (n(x, y) - .5) * .2, .78, .2)


@tile
def webbing():
    """Harness strap, stitched down both sides."""
    return stuff("web", lambda x, y: (.12 if y % 2 else -.06) + (.2 if x in (4, 27) and y % 4 < 2 else 0), .5, .2)


@tile
def sponge():
    v, n = voronoi("msponge", T, 34), grain("sponge")

    def f(x, y):
        d, lit = edge(x, y)
        i, e = v(x, y)
        k = .72 + (n(x, y) - .5) * .4 + (.15 if d == 0 and lit else -.2 if d == 0 else 0)
        return pick(GREY, k if e < 1.7 or i % 2 or d < 2 else .06 if e > 2.6 else .3)
    return Canvas(T).each(f)


@tile
def pad():
    """The underside of a toe pad: rings, and a wet middle."""
    def f(x, y):
        d = max(abs(x - 15.5), abs(y - 15.5)) + min(abs(x - 15.5), abs(y - 15.5)) * .4
        return pick(GREY, clamp(.95 - (d % 5) * .1 - d * .018, 0, .98))
    return Canvas(T).each(f)


@tile
def skin():
    n = grain("skin")

    def f(x, y):
        d, lit = edge(x, y)
        return pick(GREY[2:], .72 + (n(x, y) - .5) * .25 - (.3 if d == 0 and not lit else .08 if d == 0 else 0))
    return Canvas(T).each(f)


@tile
def hair():
    n = Noise("mhair", T, 2)

    def f(x, y):
        d, lit = edge(x, y)
        return pick(GREY, .5 + (n(x * 5, y // 4) - .5) * .9 + (.12 if d == 0 and lit else -.2 if d == 0 else 0))
    return Canvas(T).each(f)


@tile
def plume():
    """Overlapping feathers, tips downward."""
    def f(x, y):
        row = y // 5
        xx, yy = (x + (3 if row % 2 else 0)) % 6, y % 5
        tip = abs(xx - 2.5) + yy * .75 > 5.2
        return GREY[1] if tip else GREY[5 if yy < 2 else 4 if xx != 2 else 6]
    return Canvas(T).each(f)


@tile
def plated():
    return stuff("gm", lambda x, y: .12 if (x + y) % 11 < 2 else 0, .6, .35)


@tile
def white():
    """Plain, for anything that is only its colour."""
    n = grain("white")
    return Canvas(T).each(lambda x, y: pick(GREY[4:], .55 + (n(x, y) - .5) * .8))


@tile
def veil():
    """Bee net: a grid of holes, with somebody in there."""
    c = Canvas(T)
    for y in range(T):
        for x in range(T):
            if y < 3 or y > 28:
                c.set(x, y, GREY[1 if y in (2, 29) else 3])
            elif x % 4 == 0 or y % 4 == 0:
                c.set(x, y, "#23241f" if (x + y) % 8 else "#3a3b33")
    return c


# ---------------------------------------------------------------- faces: awake, blinking, pleased, and looking aside

def face(tone, dark, light, eye, brow, lip, extra=None):
    """Four of 16x16, two across and two down. Plain and a little tired, like anybody at the end of a long shift."""
    sheet = Canvas(T)
    n = grain("face" + tone)
    base = ramp(dark, mix(dark, tone, .5), tone, light)
    for k in range(4):
        c = Canvas(16)
        for y in range(16):
            for x in range(16):
                c.set(x, y, pick(base, .66 + (n(x, y) - .5) * .25 - (.24 if y > 13 else 0) - (.16 if x in (0, 15) else 0)))
        for x in (3, 10):
            if k == 0 or k == 3:
                o = 2 if k == 3 else 1
                c.rect(x, 6, x + 2, 6, mix(dark, tone, .35)).rect(x, 7, x + 2, 8, "#e6e0d2").rect(x + o, 7, x + o, 8, eye).set(x + o, 7, mix(eye, "#000000", .4))
                c.rect(x, 9, x + 2, 9, mix(dark, tone, .6))
            elif k == 1:
                c.rect(x, 8, x + 2, 8, mix(dark, tone, .2))
            else:
                # Pleased: the eyes go to arches.
                c.rect(x, 7, x + 2, 7, mix(dark, "#000000", .3)).set(x, 8, mix(dark, "#000000", .3)).set(x + 2, 8, mix(dark, "#000000", .3))
            c.rect(x - 1 + (x > 8), 4 - (k == 2), x + 2 + (x > 8), 4 - (k == 2), brow)
        c.rect(7, 8, 8, 10, light).rect(7, 11, 8, 11, dark).set(9, 10, mix(dark, tone, .5))
        if k == 2:
            c.rect(5, 12, 10, 12, lip).rect(6, 13, 9, 13, "#efe6d4").rect(6, 14, 9, 14, lip)
        else:
            c.rect(6, 13, 9, 13, lip)
        if extra:
            extra(c, k, lambda t: mix(dark, tone, t), light)
        sheet.paste(c, k % 2 * 16, k // 2 * 16)
    return sheet


@tile
def face_conductor():
    def more(c, k, shade, light):
        c.rect(2, 10, 3, 12, shade(.7)).rect(12, 10, 13, 12, shade(.7)).rect(4, 2, 11, 2, shade(.7))
    return face("#c99e80", "#7a5142", "#e2c0a2", "#3a4a58", "#8c8578", "#8c5548", more)


@tile
def face_surgeon():
    def more(c, k, shade, light):
        for x, y in ((2, 9), (4, 10), (12, 10), (13, 9), (11, 11), (5, 11)):
            c.set(x, y, mix(shade(1), "#a04a34", .55))
        c.rect(12, 3, 12, 4, light).rect(13, 5, 13, 8, mix(light, "#ffffff", .2))
    return face("#c98d6c", "#754433", "#e0ab88", "#4a6a3a", "#7a3218", "#8a4234", more)


@tile
def face_cleaner():
    def more(c, k, shade, light):
        c.rect(6, 14, 9, 14, shade(.4))
        if k == 2:
            c.set(7, 13, "#3a1a14")
    return face("#7d5238", "#3f2519", "#9a6b4a", "#1d1410", "#1c1310", "#5a2e22", more)


@tile
def face_medic():
    def more(c, k, shade, light):
        # The mask: three pleats, and red where the drip goes in.
        c.rect(1, 10, 14, 15, "#a9beb0").rect(1, 10, 14, 10, "#c6d6c8").rect(3, 12, 12, 12, "#84998c").rect(3, 14, 12, 14, "#84998c").rect(0, 9, 0, 10, "#c6d6c8").rect(15, 9, 15, 10, "#c6d6c8")
        c.rect(7, 9, 8, 9, "#c6d6c8")
        for x in (3, 10):
            if k != 2:
                c.rect(x, 9, x + 2, 9, mix(shade(.5), "#5a4a6a", .5))
    return face("#caa894", "#6f5148", "#e0c4b0", "#5a4668", "#2c2224", "#7a6460", more)


@tile
def face_keeper():
    def more(c, k, shade, light):
        for x in (2, 3, 12, 13):
            c.rect(x, 9, x, 11, mix(shade(1), "#c4523c", .4))
        for y in range(11, 16):
            for x in range(1, 15):
                if not (y in (12, 13) and 5 < x < 10) and (y > 11 or x < 5 or x > 10):
                    c.set(x, y, GREY[5 if (x * 3 + y) % 4 else 4])
    return face("#b98462", "#6d4130", "#d6a583", "#3a2c1c", "#e6e2d6", "#8a4a3c", more)


@tile
def face_sparks():
    def more(c, k, shade, light):
        # One eyebrow has not grown back.
        c.rect(11, 3, 13, 4, shade(1)).set(3, 11, shade(.35)).set(4, 12, shade(.35)).set(12, 11, shade(.35)).rect(2, 12, 2, 13, shade(.5))
    return face("#a87350", "#5b3525", "#c79068", "#22303a", "#241712", "#8f4a45", more)


# ---------------------------------------------------------------- light

@tile
def soft_glow():
    """Falloff in steps, for light that comes from somewhere."""
    c = Canvas(T)
    for y in range(T):
        for x in range(T):
            d = math.hypot(x - 15.5, y - 15.5) / 15.5
            if d < 1:
                c.set(x, y, "#ffffff", int(255 * (1 - d) ** 2))
    return c


@tile
def beam():
    """A beam of light seen side on: soft at both edges, dying downward."""
    c = Canvas(T)
    for y in range(T):
        for x in range(T):
            v = math.sin(math.pi * (x + .5) / T) ** 1.6 * (1 - y / 31.0) ** .8 * (.8 + .2 * math.sin(x * 1.7) * math.sin(x * .6))
            c.set(x, y, "#ffffff", int(255 * clamp(v)))
    return c


@tile
def fog():
    """Breath on glass, thinner at the rim, in square drops."""
    n = grain("fog", (4, 2), (2, 1))
    c = Canvas(T)
    for y in range(T):
        for x in range(T):
            d = math.hypot((x - 15.5) / 15.5, (y - 15.5) / 15.5)
            v = clamp((1 - d) * 1.7) * (.55 + .6 * n(x, y))
            if v > .06:
                c.set(x, y, "#ffffff", int(255 * clamp(round(v * 6) / 6.)))
    return c


@tile
def spark():
    """A jagged arc, end to end."""
    r, c = rnd("spark"), Canvas(T)
    y = 15
    for x in range(T):
        c.rect(x, y, x, y + 1, "#ffffff")
        ny = int(clamp(y + r.randrange(-5, 6) + (15 - y) * .35, 5, 26))
        for k in range(min(y, ny), max(y, ny) + 1):
            c.set(x, k, "#ffffff")
        y = ny if x < 28 else 15
    for (x, y) in list(c.px):
        for d in (-1, 1):
            if (x, y + d) not in c.px:
                c.set(x, y + d, "#ffffff", 110)
    return c


def write():
    sheet = Image.new("RGBA", (512, 512), (0, 0, 0, 0))
    assert len(SURFACES) == 16
    for i, fn in enumerate(SURFACES + TILES):
        c = fn()
        # city.py says how much a pixel shines with its alpha. Nothing here reads it that way.
        im = c.image() if fn in (soft_glow, beam, fog, spark) else opaque(c)
        sheet.paste(im, (i % 8 * BIG, i // 8 * BIG) if i < 16 else ((i - 16) % 16 * T, 2 * BIG + (i - 16) // 16 * T))
    save(sheet, "entity", "cast.png")


def opaque(c):
    for p, v in c.px.items():
        c.px[p] = v[:3] + (255,)
    return c.image()


def names():
    """What Tile.java should say, for whoever adds one: python3 -c 'from riftart import menus; print(menus.names())'."""
    return ", ".join(CITY + [f.__name__.upper() for f in TILES[len(CITY):]])
