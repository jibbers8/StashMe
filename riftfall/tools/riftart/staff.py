"""The Staff Room, `staff.png`: the same order of surfaces as the Sun Terraces and none of the same materials. Glazed tile the colour of
tea, bottle green up to the elbow, oxblood lino, and soot over all of it from the shoulder up. The city is behind the tiles and
only shows where they have come down."""
import math
import random

from .common import Canvas, Noise, clamp, fractal, mix, pick, ramp, rgb, save
from .stone import N, over, rubble

CREAM = ramp("#2c261b", "#544a35", "#7d7152", "#a2966f", "#c0b58b", "#d9d0a8", "#f4ecca")
BOTTLE = ramp("#081612", "#0d2720", "#123a2f", "#195041", "#266a55", "#4a9476", "#97caa4")
BLOOD = ramp("#170808", "#2c0f0d", "#461813", "#60231a", "#7c3325", "#9a4833", "#bd6d4a")
SOOT = ramp("#0b0a0a", "#141211", "#1f1b18", "#2b2520", "#393029", "#4a3f34", "#5f5243")
IRONY = ramp("#0a0c0d", "#13181a", "#1e2628", "#2b3638", "#3c4a4b", "#566867", "#7f9390")
EARTH = ramp("#0d0906", "#1a120b", "#2a1d12", "#3b2a19", "#4e3922", "#654b2e", "#80643f")
ROOTY = ramp("#120d0a", "#241a12", "#3a2b1c", "#54402a", "#70583a", "#8f744f", "#b0946a")
GROUT = "#3a3122"


def glaze(seed, cols, w, h, tone, spread=.10, gone=0.0, grout=GROUT, shine=.2, stain=.0, under=None):
    """Tiles laid as bricks are, each with a lit edge, a shaded one and one hard glint, and most of them crazed."""
    r = random.Random("staff-" + seed)
    n, f = fractal("st" + seed, N, (16, 8), (2, 1)), Noise("stf" + seed, N, 2)
    of = {(a, b): (r.random(), r.random()) for a in range(N // w + 1) for b in range(N // h)}

    def at(x, y):
        b = (y % N) // h
        k = (x + (b % 2) * (w // 2)) % N
        return k // w, b, k % w, y % h

    def g(x, y):
        a, b, i, j = at(x, y)
        t, q = of[(a, b)]
        if q < gone:
            if under:
                u = under.get(x, y)
                return mix(u, "#000000", .45) if j == 0 or i == 0 else u
            return mix(EARTH[1], EARTH[2], n(x, y))
        if j == h - 1 or i == w - 1:
            return grout
        v = tone + (t - .5) * spread * 2 + (n(x, y) - .5) * .12
        if j == 0 or i == 0:
            v += .15
        if j == h - 2 or i == w - 2:
            v -= .13
        if stain and n(x * 1, y // 4) > .60:
            v -= stain * (n(x, y // 4) - .5) * 2
        c = pick(cols, clamp(v, .02, .97))
        if j == 1 and 2 <= i <= 3 and t > .45:
            c = mix(c, cols[6], .75)
        # Crackle: one hard thin line that wanders across, and gives up.
        if t < .32 and abs((i - 1) - (w * .3 + j * (q - .3) * 1.6) - (f(x, y) > .6)) < .6 and 0 < j < h - 2:
            c = mix(c, grout, .55)
        return c
    return Canvas(N).each(g)


def brick(seed, cols, tone=.42, soot=.5):
    r = random.Random("brick-" + seed)
    n = fractal("sb" + seed, N, (32, 16, 8), (3, 2, 1))
    f = Noise("sbf" + seed, N, 2)
    of = {(a, b): r.random() for a in range(9) for b in range(16)}

    def g(x, y):
        b = y // 4
        k = (x + (b % 2) * 4) % N
        i, j, t = k % 8, y % 4, of[(k // 8, b)]
        if j == 3 or i == 7:
            return pick(SOOT, .22 + (f(x, y) - .5) * .2)
        v = tone + (t - .5) * .42 + (f(x, y) - .5) * .18 + (.12 if j == 0 else 0) - (.08 if i == 6 else 0)
        c = pick(cols, clamp(v, .02, .95))
        return mix(c, SOOT[1], clamp((n(x, y) - .42) * 2.4, 0, .8) * soot * 1.5)
    return Canvas(N).each(g)


def tendrils(c, seed, count, wide=2):
    """Roots over whatever is there, coming down and dividing."""
    r = random.Random("tend-" + seed)
    for k in range(count):
        x, y, w = r.randrange(N), r.randrange(N), wide if k % 3 else wide + 1
        for i in range(r.randrange(26, 62)):
            for a in range(w):
                v = .62 if a == 0 else .40 if a < w - 1 else .22
                c.set(int(x + a) % N, (y + i) % N, pick(ROOTY, clamp(v + ((i * 7 + k) % 5 == 0) * .1, .02, .95)))
            c.set(int(x + w) % N, (y + i) % N, mix(c.get(int(x + w) % N, (y + i) % N), "#000000", .5))
            if r.random() < .30:
                x += r.choice((-1, 1))
            if i > 22 and w > 1 and r.random() < .05:
                w -= 1
    return c


def sprigs(c, seed, count):
    r = random.Random("sprig-" + seed)
    for _ in range(count):
        x, y = r.randrange(N), r.randrange(N)
        for a, b, v in ((0, 0, 5), (1, 0, 4), (0, 1, 3), (1, 1, 2), (2, 1, 2)):
            c.set((x + a) % N, (y + b) % N, LEAF[v])
    return c


LEAF = ramp("#0d1a10", "#17301a", "#244a24", "#38682e", "#568b3b", "#84b052", "#c2d67c")


def wall():
    return glaze("wall", CREAM, 16, 8, .58, .045, .012, stain=.30, under=brick("w", BLOOD))


def low():
    return glaze("low", CREAM, 16, 8, .50, .06, .03, stain=.6, under=brick("w", BLOOD))


def plain():
    n, f = fractal("spl", N, (32, 16, 8), (3, 2, 1)), Noise("splf", N, 2)
    return Canvas(N).each(lambda x, y: pick(SOOT, clamp(.36 + (n(x, y) - .5) * .7 + (f(x, y) - .5) * .12, .02, .9)))


def plinth():
    """Bottle green, and a black skirting that has been kicked."""
    c = glaze("plinth", BOTTLE, 8, 8, .50, .12)
    f = Noise("spk", N, 4)

    def g(x, y, o):
        k = y % 16
        if k < 11:
            return o
        return SOOT[5] if k == 11 else mix(SOOT[2], CREAM[1], .5 if f(x, y) > .72 else 0) if k < 15 else SOOT[0]
    return over(c, g)


def cornice():
    """A rail to stop chairs, in oxblood, with a row of small tiles set on their points under it."""
    n = Noise("scn", N, 4)

    def g(x, y):
        k, i = y % 16, x % 8
        if k == 0:
            return SOOT[1]
        if k < 5:
            return BLOOD[(0, 6, 5, 4, 2)[k] - (n(x, y) > .7)]
        if k == 5:
            return GROUT
        if k < 13:
            d = abs(i - 3.5) + abs(k - 9)
            return (BOTTLE[5 if i < 3 and k < 9 else 4] if d < 2.6 else GROUT if d < 3.3 else CREAM[4 if (i + k) % 3 else 5] if n(x + 5, y) > .3 else CREAM[3])
        return GROUT if k == 13 else CREAM[5] if k == 14 else CREAM[3]
    return Canvas(N).each(g)


def carved():
    return cornice()


def pillar(grown=False):
    """Glazed brick, green all the way up, and strapped where it has thought about leaning."""
    c = glaze("pil", BOTTLE, 8, 4, .46, .17, .012, "#06100d", under=brick("p", BLOOD))

    def g(x, y, o):
        k = y % 32
        if k > 2:
            return mix(o, "#000000", .4) if k == 3 else None
        return IRONY[(5, 3, 1)[k]] if x % 16 not in (4, 5) or k == 2 else IRONY[6]
    over(c, g)
    return sprigs(tendrils(c, "pil", 9), "pil", 26) if grown else c


def vault():
    """Matchboard that was cream once. Sixty years of kettles, and one man who smoked a pipe."""
    n, f = fractal("svn", N, (32, 16, 8), (3, 2, 1)), Noise("svf", N, 2)
    r = random.Random("staff-vault")
    t = [r.random() for _ in range(16)]

    def g(x, y):
        b, i = x // 8, x % 8
        if i == 7:
            return SOOT[0]
        v = .52 + t[b] * .20 + (n(x, y // 2) - .5) * .8 + (.10 if i == 0 else -.06 if i == 6 else 0) + (f(x, y // 5) - .5) * .10
        if (y + int(t[b] * 64)) % 64 == 0:
            return SOOT[1]
        return pick(SOOT, clamp(v, .06, .97))
    return Canvas(N).each(g)


def growth():
    return brick("growth", BLOOD, .46, .55)


def rib():
    """Pipes, side by side, lagged and unlagged."""
    n = fractal("srb", N, (16, 4), (2, 1))

    def g(x, y):
        b, i = x // 16, x % 16
        lag = b % 2
        cols, w = (CREAM, 12) if lag else (IRONY, 7)
        if i >= w:
            return SOOT[0]
        s = math.sin((i + 1) / (w + 1) * math.pi) * .8 - (i / w) * .34 + .06
        if lag and y % 10 == 0 or not lag and y % 32 in (0, 1, 2):
            s -= .22
        return pick(cols, clamp(s * .8 + (n(x, y) - .5) * .25, .02, .9))
    return Canvas(N).each(g)


def split():
    """Tiles in the act of coming down, and the brick, and what is pushing."""
    under = tendrils(brick("sp", BLOOD, .40, .6), "sp", 9, 2)
    n = fractal("sspl", N, (32, 16), (2, 1))
    of = lambda x, y: n((x + (y // 8 % 2) * 8) // 16 * 16 - (y // 8 % 2) * 8 + 8, y // 8 * 8 + 4) > .455

    def g(x, y, o):
        if not of(x, y):
            return None
        u = under.get(x, y)
        return mix(u, "#000000", .55) if not of(x, y - 1) or not of(x - 1, y) or not of(x, y - 2) else u
    return over(glaze("wall", CREAM, 16, 8, .56, .05, 0, stain=.4), g)


def lino(tone, rub):
    """Squares, two to a block. The pattern has gone where people have."""
    n, f = fractal("sl", N, (32, 16, 8), (3, 2, 1)), Noise("slf", N, 2)
    r = random.Random("staff-lino")
    t = {(a, b): r.random() for a in range(8) for b in range(8)}

    def g(x, y):
        a, b, i, j = x // 8, y // 8, x % 8, y % 8
        dark = (a + b) % 2
        cols = BLOOD if dark else CREAM
        v = (.50 if dark else .42) * tone + (t[(a, b)] - .5) * .16 + (f(x, y) - .5) * .10
        if i == 0 or j == 0:
            v -= .10
        c = pick(cols, clamp(v, .02, .92))
        m = clamp((n(x, y) - .5 + rub) * 1.9, 0, .85)
        c = mix(c, EARTH[4] if rub > .1 else SOOT[2], m)
        if t[(a, b)] > .93 and i + j < 5:
            c = SOOT[1]
        return c
    return Canvas(N).each(g)


def floor():
    return lino(1.0, .06)


def path_():
    return lino(1.12, .20)


def mosaic():
    """Small six-sided tiles round the drain, white once."""
    n, r = fractal("smo", N, (16, 8), (2, 1)), random.Random("staff-mosaic")
    t = {(a, b): r.random() for a in range(17) for b in range(16)}

    def g(x, y):
        b = y // 4
        k = (x + (b % 2) * 2) % N
        i, j, q = k % 4, y % 4, t[(k // 4, b)]
        if i == 3 or j == 3 or q < .03:
            return SOOT[1]
        cols = BOTTLE if (k // 4 + b * 2) % 5 == 0 else CREAM
        v = (.55 if cols is BOTTLE else .42) + (q - .5) * .26 + (n(x, y) - .5) * .5 + (.10 if i + j == 0 else 0)
        return pick(cols, clamp(v, .02, .92))
    return Canvas(N).each(g)


def soil():
    n, f = fractal("sso", N, (16, 8, 4), (3, 2, 1)), Noise("ssof", N, 2)
    c = Canvas(N).each(lambda x, y: pick(EARTH, clamp(.42 + (n(x, y) - .5) * .9 + (f(x, y) - .5) * .35, .02, .9)))
    r = random.Random("staff-soil")
    for _ in range(30):
        x, y = r.randrange(N), r.randrange(N)
        c.set(x, y, CREAM[4]).set((x + 1) % N, y, CREAM[2])
    return c


def deck():
    from .city import deck as old
    return old()


def metal():
    """Riveted plate, painted green by somebody who was paid by the pot, and bare where it is trodden."""
    n = fractal("sme", N, (16, 8, 4), (3, 2, 1))

    def g(x, y):
        i, j = x % 32, y % 16
        if i == 31 or j == 15:
            return IRONY[0]
        if i in (3, 27) and j in (3, 11):
            return IRONY[6]
        if i in (3, 4, 27, 28) and j in (3, 4, 11, 12):
            return IRONY[1]
        v = .42 + (n(x, y) - .5) * .6 + (.16 if j == 0 or i == 0 else 0) - (.1 if j > 12 else 0)
        return pick(BLOOD, clamp(v - .06, .05, .7)) if n(x + 20, y + 7) + (j > 11) * .08 > .64 else pick(IRONY, clamp(v, .05, .7))
    return Canvas(N).each(g)


def lights():
    """Glass brick with the street on the other side of it, some time after dark."""
    n = fractal("sli", N, (32, 16), (2, 1))

    def g(x, y):
        i, j = x % 8, y % 8
        if i == 7 or j == 7:
            return IRONY[0]
        edge = i == 0 or j == 0
        v = n(x // 8 * 8 + 4, y // 8 * 8 + 4)
        c = mix("#16302f", "#4f8a78", clamp((v - .3) * 2, 0, 1))
        c = mix(c, "#b9e0c0", .45) if edge else mix(c, "#08201c", .35) if i == 6 or j == 6 else c
        return c
    c = Canvas(N).each(g)
    for p, v in list(c.px.items()):
        if p[0] % 8 < 7 and p[1] % 8 < 7:
            c.px[p] = tuple(v[:3]) + (196,)
    return c


def roots():
    return tendrils(rubble("srf", EARTH, SOOT, 26, 2.6), "rf", 8, 3)


def rot():
    return rubble("srt", CREAM, EARTH, 44, 2.0)


def slab():
    return glaze("slab", CREAM, 16, 16, .50, .10, 0, stain=.3)


def trunk():
    return tendrils(brick("tr", BLOOD), "tr", 26, 3)


def canopy():
    from .city import canopy as old
    return old()


def greener(k):
    under = brick("w", BLOOD)
    c = glaze("wall", CREAM, 16, 8, .55, .06, .05 * k, stain=.5, under=under)
    return sprigs(tendrils(c, "gr", 5 * k), "gr", 8 * k)


SURFACES = (wall, low, plain, plinth, cornice, carved, pillar, vault, growth, rib, split, floor, path_, mosaic, soil, deck, metal, lights, roots, rot, slab,
            trunk, canopy, lambda: greener(1), lambda: greener(2), lambda: pillar(True))


def staff():
    sheet = Canvas(N * 8, N * 4)
    for k, fn in enumerate(SURFACES):
        c = fn()
        assert len(c.px) == N * N, k
        sheet.paste(c, k % 8 * N, k // 8 * N)
    save(sheet.image(), "living", "staff.png")
