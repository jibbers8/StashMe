"""The sheet behind the title, the class page and the costumes: a 16x16 grid of 32px materials on 512x512.

Two texels to a sixteenth of a block, twice as fine as a skin. Boxes are cut from the four corners of a tile, as on the
boss sheets, so whatever is drawn along the edge of a tile lands on the edge of every box. Cloth and hide are grey and get
their dye from the vertex colour. The order of TILES is the order of com.riftfall.client.Tile.
"""
import math
import random

from PIL import Image

from .common import (BONE, BRIGHT, BRONZE, CLAY, FIRE, INK, IRON, OAK, ROCK, VERD, Canvas, Noise, clamp, fractal, mix, pick,
                     ramp, rgb, save, voronoi)

T = 32
GREY = ramp("#4d4d4d", "#6e6e6e", "#8c8c8c", "#a6a6a6", "#bebebe", "#d6d6d6", "#efefef")
HEMP = ramp("#231b12", "#43351f", "#6b573c", "#978059", "#c4ab7c")
TILES = []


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


# ---------------------------------------------------------------- places

@tile
def flag():
    n, m = grain("flag"), Noise("mflag2", T, 2)
    r = ROCK

    def f(x, y):
        # Two worn slabs and a half, the joints a little crooked.
        j = int(2 * n(x, 5))
        row = y < 17 + j
        cut = 20 + int(2 * n(3, y)) if row else 9 + int(2 * n(9, y))
        if y in (0, 17 + j) or x == cut:
            return r[0]
        v = .46 + (n(x, y) - .5) * .8 + (m(x, y) - .5) * .18
        if y in (1, 18 + j) or x == cut + 1:
            v += .16
        if y in (31, 16 + j) or x == cut - 1:
            v -= .16
        return pick(r[1:], v)
    return Canvas(T).each(f)


def coursed(seed, r, courses, moss=0.0, wide=16):
    n, m, s = grain(seed), Noise("mg" + seed, T, 4), rnd(seed)
    tones = [[s.random() * .24 - .12 for _ in range(4)] for _ in range(courses)]
    h = T // courses

    def f(x, y):
        c, yy = y // h, y % h
        xx = (x + (wide // 2 if c % 2 else 0) + 3 * c) % T
        k, xx = xx // wide, xx % wide
        if yy == 0 or xx == 0:
            return r[0]
        v = .44 + tones[c][k] + (n(x, y) - .5) * .7
        if yy == 1 or xx == 1:
            v += .15
        if yy == h - 1 or xx == wide - 1:
            v -= .14
        if moss and n(x + 7, y) + .25 * (yy / float(h)) > 1 - moss and m(x, y) > .35:
            return pick(VERD[:5], v)
        return pick(r[1:], v)
    return Canvas(T).each(f)


@tile
def wall():
    return coursed("wall", ROCK, 4)


@tile
def wall_wet():
    return coursed("wallw", ROCK, 4, .46)


@tile
def brick():
    return coursed("brick", ramp("#120c0a", "#2a1712", "#40231a", "#573124", "#6d4030", "#82513d"), 4)


@tile
def oak():
    n, m = Noise("moak", T, 4), Noise("moak2", T, 2)

    def f(x, y):
        b, xx = x // 8, x % 8
        if xx == 0:
            return OAK[0]
        v = .42 + (b * 7 % 5 - 2) * .05 + (n(x * 3, y // 3 + b * 9) - .5) * .6 + (m(x * 5, y // 2) - .5) * .25
        return pick(OAK[1:], v + (.14 if xx == 1 else -.12 if xx == 7 else 0))
    c = Canvas(T).each(f)
    for x, y in ((3, 3), (12, 28), (20, 4), (28, 27)):
        c.set(x, y, IRON[1]).set(x + 1, y, IRON[4])
    return c


@tile
def timber():
    n, m = Noise("mtim", T, 4), Noise("mtim2", T, 2)

    def f(x, y):
        d, lit = edge(x, y)
        v = .4 + (n(x // 3, y * 3) - .5) * .6 + (m(x // 2, y * 5) - .5) * .3
        return pick(OAK, v + (.2 if d == 0 and lit else -.2 if d == 0 else 0))
    c = Canvas(T).each(f)
    for x in range(6, 25):
        if (x * 7) % 11 < 8:
            c.set(x, 13 + (x // 9), OAK[0])
    return c


@tile
def iron():
    n = grain("iron")

    def f(x, y):
        d, lit = edge(x, y)
        return pick(IRON, .42 + (n(x, y) - .5) * .55 + (.3 if d == 0 and lit else -.22 if d == 0 else 0))
    return Canvas(T).each(f)


def bronze_tile(seed, metal, stain, amount):
    n = grain(seed)

    def f(x, y):
        d, lit = edge(x, y)
        v = n(x, y)
        t = .52 + (v - .5) * .6 + (.3 if d == 0 and lit else -.25 if d == 0 else 0)
        return pick(stain, t) if v < amount + (.12 if d in (1, 2) else 0) else pick(metal, t)
    return Canvas(T).each(f)


@tile
def bronze():
    return bronze_tile("bz", BRONZE, VERD, .3)


@tile
def green():
    return bronze_tile("gr", BRONZE, VERD, .62)


@tile
def brass():
    return bronze_tile("br", BRIGHT, BRONZE, .2)


@tile
def band():
    """A cast inscription: one row of letters between two beads. Reads as writing, says nothing."""
    s = rnd("band")
    c = bronze_tile("bd", BRONZE, VERD, .42)
    c.rect(0, 0, 31, 1, BRIGHT[3]).rect(0, 2, 31, 2, BRONZE[0]).rect(0, 29, 31, 30, BRIGHT[3]).rect(0, 31, 31, 31, BRONZE[0])
    c.rect(0, 9, 31, 23, BRONZE[1])
    for i in range(4):
        x0 = i * 8 + 1
        rows = [[1 if s.random() < .62 else 0 for _ in range(3)] for _ in range(6)]
        for y, row in enumerate(rows):
            for x, on in enumerate(row + [row[0]]):
                if on or x == 0:
                    c.rect(x0 + x, 10 + y * 2, x0 + x, 11 + y * 2, BRIGHT[4 if y < 3 else 3])
        c.rect(x0 + 5, 16, x0 + 5, 17, BRIGHT[2])
    return c


@tile
def fracture():
    """Fresh break in bell metal: bright, crystalline, no weather on it yet."""
    n, m = Noise("mfr", T, 2), grain("mfr2")
    return Canvas(T).each(lambda x, y: pick(BRIGHT[1:], .3 + n(x, y) * .5 + (m(x, y) - .5) * .6))


@tile
def wax():
    n = grain("wax")

    def f(x, y):
        run = (x * 5 + int(3 * n(x, 0))) % 9
        v = .72 + (n(x, y) - .5) * .4 - (.18 if run == 0 else 0) + (.12 if run == 1 else 0) - .012 * y
        return pick(BONE[1:], v)
    return Canvas(T).each(f)


@tile
def rope():
    def f(x, y):
        xx, yy = x % 4, y % 32
        v = 1 if (yy + xx * 2) % 6 < 1 else 4 if (yy + xx * 2) % 6 < 3 else 3
        return HEMP[max(0, v - (1 if xx == 3 else 0))]
    return Canvas(T).each(f)


@tile
def sally():
    """The woollen grip on a bell rope: red, tallow and blue-green, wound on the slant."""
    n = Noise("msal", T, 2)
    cols = [ramp("#5c1c18", "#8f2f27", "#b0453a"), BONE[3:6], ramp("#1d3b3a", "#2f5a58", "#4a7c77")]

    def f(x, y):
        k = ((y + x // 2) // 6) % 3
        return pick(cols[k], .2 + n(x * 3, y * 3) * .8)
    return Canvas(T).each(f)


@tile
def dark():
    n = grain("dark")
    return Canvas(T).each(lambda x, y: pick(ramp("#050606", "#070908", "#0a0c0b"), n(x, y)))


@tile
def soil():
    n, s = grain("soil"), rnd("soil")
    e = ramp("#120d09", "#1f1710", "#2f2318", "#413021", "#58432e")
    c = Canvas(T).each(lambda x, y: pick(e, .1 + n(x, y) * .85))
    for _ in range(14):
        x, y = s.randrange(1, 29), s.randrange(1, 29)
        c.rect(x, y, x + s.randrange(1, 3), y + 1, ROCK[4]).rect(x, y + 1, x + 1, y + 1, ROCK[2])
    return c


@tile
def wicker():
    w = ramp("#2a1c0f", "#4b3520", "#73553a", "#997552", "#bf9a6e")

    def f(x, y):
        a, b = (x // 4 + y // 4) % 2, (x % 4, y % 4)
        if a:
            return w[0] if b[1] == 3 else w[4 if b[1] == 0 else 3 if b[1] == 1 else 2]
        return w[0] if b[0] == 3 else w[3 if b[0] == 0 else 2 if b[0] == 1 else 1]
    return Canvas(T).each(f)


@tile
def netting():
    c = Canvas(T)
    for y in range(T):
        for x in range(T):
            if (x + y) % 8 == 0 or (x - y) % 8 == 0:
                c.set(x, y, HEMP[3 if (x + y) % 8 else 4])
            if (x + y) % 8 == 0 and (x - y) % 8 == 0:
                for dx, dy in ((0, 0), (1, 0), (0, 1)):
                    c.set((x + dx) % T, (y + dy) % T, HEMP[4])
    return c


@tile
def crape():
    """Funeral drape: heavy vertical folds with a ragged grey border."""
    n = Noise("mcr", T, 2)
    r = ramp("#070809", "#0e1012", "#171a1d", "#23272b", "#32383c")

    def f(x, y):
        fold = .5 + .5 * math.sin((x + 1.5 * math.sin(y / 9.0)) * math.pi / 4)
        return pick(r, fold * .8 + (n(x, y) - .5) * .3)
    return Canvas(T).each(f)


@tile
def board():
    """A peal board: who rang what, and for how long, in gilt nobody has touched up."""
    s, n = rnd("board"), grain("board")
    c = Canvas(T).each(lambda x, y: pick(ramp("#0c100f", "#131a17", "#1a2420"), n(x, y)))
    c.frame(0, 0, 31, 31, OAK[5], OAK[2]).frame(1, 1, 30, 30, OAK[4], OAK[1])
    for y in range(5, 28, 3):
        x, end = (9, 22) if y == 5 else (4, 27 - s.randrange(0, 7))
        while x < end:
            w = s.randrange(1, 5)
            c.rect(x, y, min(end, x + w - 1), y, BRONZE[6 if y == 5 else 5 if s.random() < .7 else 3])
            x += w + 1
    return c


@tile
def cobweb():
    c = Canvas(T)
    for i in range(6):
        a = i * math.pi / 10
        for d in range(0, 31):
            c.set(int(d * math.cos(a)), int(d * math.sin(a)), "#8b918b", 110)
    for d in range(6, 31, 6):
        for i in range(50):
            a = i * math.pi / 100
            k = d * (1 - .12 * abs(math.sin(a * 10)))
            c.set(int(k * math.cos(a)), int(k * math.sin(a)), "#8b918b", 90)
    return c


def flame(k):
    """One of four frames of a candle flame, two across and two down in one tile."""
    c = Canvas(16)
    lean = (0, 1, 0, -1)[k]
    top = (3, 2, 4, 3)[k]
    for y in range(top, 15):
        t = (y - top) / float(14 - top)
        w = 3.1 * math.sin(math.pi * clamp(t * .8 + .12)) + .2
        cx = 7.5 + lean * (1 - t) * 1.5
        for x in range(16):
            d = abs(x - cx)
            if d <= w:
                v = 1 - d / (w + .01)
                c.set(x, y, pick(FIRE[3:], .25 + v * .75 - (1 - t) * .15) if t < .88 else "#4a5f8a", 255)
    return c


@tile
def flames():
    c = Canvas(T)
    for k in range(4):
        c.paste(flame(k), k % 2 * 16, k // 2 * 16)
    return c


@tile
def coal():
    v, n = voronoi("mcoal", T, 22), grain("coal")

    def f(x, y):
        i, e = v(x, y)
        if e < 1.6:
            return pick(FIRE[1:5], .3 + n(x, y) * .7)
        return pick(ramp("#0b0908", "#17110f", "#251b18", "#3a2620"), .3 + n(x, y) * .6 - e * .02 + (i % 3) * .08)
    return Canvas(T).each(f)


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
def felt():
    n = Noise("mfelt", T, 2)
    return stuff("felt", lambda x, y: (n(x, y) - .5) * .28, .52, .45)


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

    def folds(x, y):
        return .12 * math.sin((x + 3 * n(x, y)) * math.pi / 5)
    return stuff("linen", folds, .72, .3)


@tile
def folds():
    """Gown cloth hanging in pleats."""
    n = Noise("mfold", T, 4)

    def f(x, y):
        k = (x + (1 if n(x, y) > .6 else 0)) % 5
        return (.16, .08, -.04, -.2, -.3)[k]
    return stuff("fold", f, .6, .2)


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
def grey_metal():
    return stuff("gm", lambda x, y: .12 if (x + y) % 11 < 2 else 0, .6, .35)


@tile
def veil():
    """Black net, thin enough to see that somebody is in there."""
    c = Canvas(T)
    for y in range(T):
        for x in range(T):
            fold = math.sin(x * math.pi / 4)
            a = 205 + int(30 * fold) - (60 if (x % 2 == 0 and y % 2 == 0) else 0)
            c.set(x, y, mix("#0b0c0f", "#22262c", .5 + .5 * fold), a)
    return c


# ---------------------------------------------------------------- painted pieces, at the top left of their tiles

def face(tone, dark, light, eye, brow, lip, extra=None, wide=False):
    """16x16: the front of a head. Plain and a little tired, like everybody in the parish."""
    c = Canvas(T)
    n = grain("face" + tone)
    base = ramp(dark, mix(dark, tone, .5), tone, light)
    for y in range(16):
        for x in range(16):
            v = .66 + (n(x, y) - .5) * .25 - (.24 if y > 13 else 0) - (.16 if x in (0, 15) else 0)
            c.set(x, y, pick(base, v))
    for x in (4, 11):
        o = 1 if x == 11 else 0
        c.rect(x - 1 + o - (1 if o else 0), 6, x + 1 + o - (0 if o else 0), 6, mix(dark, tone, .35))
        c.rect(x - 1, 7, x + 1, 8, "#e6e0d2")
        c.rect(x, 7, x, 8, eye)
        c.set(x, 7, mix(eye, "#000000", .4))
        c.rect(x - 2 + o, 4, x + 1 + o, 4, brow)
        c.rect(x - 1, 9, x + 1, 9, mix(dark, tone, .6))
    c.rect(7, 8, 8, 10, light).rect(7, 11, 8, 11, dark).set(9, 10, mix(dark, tone, .5))
    c.rect(6, 13, 9, 13, lip)
    if extra:
        extra(c, tone, dark, light)
    return c


@tile
def face_verger():
    def more(c, tone, dark, light):
        c.rect(2, 10, 3, 12, mix(dark, tone, .7)).rect(12, 10, 13, 12, mix(dark, tone, .7))
        c.rect(4, 2, 11, 2, mix(dark, tone, .7))
    return face("#c9a184", "#7d5646", "#e2c2a6", "#3c4a5a", "#c9c5b8", "#8c5548", more)


@tile
def face_breaker():
    def more(c, tone, dark, light):
        for x, y in ((2, 9), (4, 10), (12, 10), (13, 9), (11, 11), (5, 11)):
            c.set(x, y, mix(tone, "#a04a34", .55))
        c.rect(11, 3, 12, 3, light).rect(12, 4, 12, 6, mix(light, "#ffffff", .2))
        c.rect(5, 13, 10, 13, "#7a3a30")
    return face("#c98d6c", "#754433", "#e0ab88", "#3f5a3a", "#6b2f1c", "#7a3a30", more)


@tile
def face_fowler():
    def more(c, tone, dark, light):
        c.rect(3, 9, 5, 9, mix(dark, "#000000", .2)).rect(10, 9, 13, 9, mix(dark, "#000000", .2))
    return face("#7d5238", "#3f2519", "#9a6b4a", "#1d1410", "#1c1310", "#4b2a20", more)


@tile
def face_mourner():
    return face("#bfb3a6", "#6b6360", "#d8cfc3", "#4a4f63", "#3a3536", "#7a6460")


@tile
def face_chandler():
    def more(c, tone, dark, light):
        for x in (2, 3, 12, 13):
            c.rect(x, 9, x, 11, mix(tone, "#c4523c", .5))
        c.rect(5, 12, 10, 12, light).rect(5, 13, 10, 13, "#8a3f34").rect(4, 12, 4, 12, dark).rect(11, 12, 11, 12, dark)
    return face("#d6a583", "#865041", "#efcbaa", "#4a3520", "#7a5a38", "#8a3f34", more)


@tile
def face_ringer():
    def more(c, tone, dark, light):
        c.rect(6, 13, 8, 13, "#8f4a45").set(9, 12, "#8f4a45")
    return face("#a87350", "#5b3525", "#c79068", "#22303a", "#241712", "#8f4a45", more)


@tile
def keys():
    """A ring of church keys, cut out."""
    c = Canvas(T)
    for i in range(40):
        a = i * math.pi / 20
        c.set(int(round(8 + 5 * math.cos(a))), int(round(5 + 5 * math.sin(a))), IRON[4])
    for k, x in enumerate((3, 8, 12)):
        y0, y1 = 9 + (k == 1) * 1, 24 + k * 2 % 5
        c.rect(x, y0, x + 1, y1, IRON[5]).rect(x + 1, y0, x + 1, y1, IRON[3])
        c.rect(x + 2, y1 - 3, x + 3, y1 - 2, IRON[4]).rect(x + 2, y1, x + 3, y1, IRON[4])
    return c


@tile
def stains():
    """Tallow down the front of an apron. Clear where there is none."""
    s = rnd("stain")
    c = Canvas(T)
    for _ in range(9):
        x, y, h = s.randrange(1, 28), s.randrange(0, 14), s.randrange(4, 16)
        c.rect(x, y, x + 1, y + h, BONE[4]).rect(x, y + h, x + 2, y + h + 1, BONE[5]).set(x, y + 1, BONE[6 - 1])
    return c


@tile
def buttons():
    """Placket with six buttons, clear at the sides."""
    c = Canvas(T)
    c.rect(7, 0, 7, 23, GREY[1]).rect(8, 0, 8, 23, GREY[5])
    for y in range(2, 24, 4):
        c.rect(9, y, 10, y + 1, BRIGHT[4]).set(10, y + 1, BRONZE[2])
    return c


@tile
def soft_glow():
    """Round falloff in alpha, for light that comes from somewhere."""
    c = Canvas(T)
    for y in range(T):
        for x in range(T):
            d = math.hypot(x - 15.5, y - 15.5) / 15.5
            if d < 1:
                c.set(x, y, "#ffffff", int(255 * (1 - d) ** 2))
    return c


@tile
def shaft():
    """A beam of light seen side on: soft at both edges, dying downward."""
    c = Canvas(T)
    for y in range(T):
        for x in range(T):
            v = math.sin(math.pi * (x + .5) / T) ** 1.6 * (1 - y / 31.0) ** .8 * (.8 + .2 * math.sin(x * 1.7) * math.sin(x * .6))
            c.set(x, y, "#ffffff", int(255 * clamp(v)))
    return c


def write():
    sheet = Image.new("RGBA", (512, 512), (0, 0, 0, 0))
    for i, fn in enumerate(TILES):
        sheet.paste(fn().image(), (i % 16 * T, i // 16 * T))
    save(sheet, "entity", "parish.png")
