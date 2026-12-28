"""The living city, drawn the way the old floors were: sixteen pixels to a block, a few hard tones to a material, and light from
the upper left. `terraces.png` holds surfaces four blocks across, `flora.png` the swatches that models are cut from.
Alpha below full means a pixel gives light: 128 is as bright as it gets."""
import math
import random

from .common import BRONZE, FIRE, INK, IRON, OAK, VERD, Canvas, Noise, clamp, fractal, mix, pick, ramp, rgb, save, voronoi
from .stone import N, courses, flags, lay, over, rubble, runs

CERAMIC = ramp("#262c2b", "#3c4441", "#565e58", "#717769", "#8c8f7d", "#a6a791", "#c0bea6")
SHADE = ramp("#0f1a1a", "#172625", "#213432", "#2d4440", "#3b5650", "#4c6961", "#617d73")
BARK = ramp("#15130f", "#231f18", "#352e23", "#493f30", "#5f5340", "#776a52", "#908267")
LOAM = ramp("#12140f", "#1e211a", "#2c2f25", "#3b3e30", "#4c4f3c", "#5f614a")
LEAFY = ramp("#12221a", "#1b3826", "#285230", "#3b6e3a", "#588f45", "#7fb052", "#b0cc68")
FLESH = ramp("#1b0b0d", "#351316", "#541c1d", "#7a2a27", "#a03c32", "#c25a44", "#dc8462")
COPPER = BRONZE
JOINT = "#141d1b"


def leaves(c, seed, level, cols=LEAFY, light=True):
    """Moss and small leaves over whatever is there, in clumps with a lit side."""
    n, f = fractal("lv" + seed, N, (16, 8, 4), (3, 2, 1)), Noise("lvf" + seed, N, 2)
    on = lambda x, y: n(x, y) + (f(x, y) - .5) * .3 > 1 - level

    def g(x, y, old):
        if not on(x, y):
            return mix(old, SHADE[0], .35) if light and on(x - 1, y - 1) else None
        return pick(cols, clamp(.36 + (f(x * 3, y * 5) - .5) * .45 + (.2 if not on(x - 1, y - 1) else 0) - (.16 if not on(x + 1, y + 1) else 0), .02, .98))
    return over(c, g)


def glowing(c, pts, col, a=128):
    for x, y in pts:
        c.px[(x % N, y % N)] = rgb(col) + (a,)
    return c


def wander(r, x, y, n, dx, dy):
    out = []
    for _ in range(n):
        out.append((x % N, y % N))
        if r.random() < .7:
            y += dy or r.choice((-1, 0, 1))
        else:
            x += dx or r.choice((-1, 1))
    return out


# ---------------------------------------------------------------- surfaces

def panels(seed, tone=.55, ramp_=CERAMIC, clips=True):
    """Fired panels hung on copper clips, each a block high."""
    cells = courses(seed, (16, 16, 16, 16), 20, 32, 4)
    c = lay(seed, cells, ramp_, JOINT, tone, .09, .22, .15, .4, .3, runs(seed, .22, 7))
    if clips:
        for x, y, w, h in cells:
            for a in (3, w - 5):
                for i in range(2):
                    c.set((x + a + i) % N, (y + 1) % N, COPPER[5 - i]).set((x + a + i) % N, (y + 2) % N, COPPER[3 - i])
    return c


def wall(level=.20):
    return leaves(panels("tw"), "tw", level)


def canopy():
    """Leaves the size of a hand, hanging over each other, with the dark showing between them."""
    r = random.Random("riftfall-canopy")
    c = Canvas(N).each(lambda x, y: LEAFY[0] if (x + y) % 3 else SHADE[0])
    count = 92
    for k in range(count):
        x, y, a, l = r.randrange(N), r.randrange(N), r.gauss(math.pi / 2, .6), r.uniform(11, 18)
        t, ca, sa, warm = .10 + k * .62 / count + r.uniform(-.10, .10), math.cos(a), math.sin(a), r.random() < .12
        for dy in range(-19, 20):
            for dx in range(-19, 20):
                u, v = dx * ca + dy * sa, dy * ca - dx * sa
                if not 0 <= u < l:
                    continue
                w = math.sin(math.pi * (u / l) ** .75) * l * .27 + .4
                if abs(v) > w:
                    # What it keeps the light off.
                    if -w - 1.2 < v < 0 or w < v < w + 1.2:
                        p = ((x + dx) % N, (y + dy + 1) % N)
                        c.set(p[0], p[1], mix(c.get(*p), LEAFY[0], .35))
                    continue
                q = t + (.16 if abs(v) < .55 else .07 if v > 0 else -.08) + (.06 if u > l * .7 else 0)
                c.set((x + dx) % N, (y + dy) % N, mix(pick(LEAFY, clamp(q, .02, .98)), "#b09a48", .30 if warm else 0))
    return c


def trunk():
    """Bark in long ropes."""
    return leaves(fibre("ttk", BARK, 16, 0, 3, 1.1), "ttk", .24)


def low():
    c = panels("tl", .46)
    n = fractal("tld", N, (16, 8), (2, 1))
    return leaves(over(c, lambda x, y, o: mix(o, LOAM[1], .5) if n(x, y) > .60 else None), "tl", .40)


def plain():
    return lay("tpl", courses("tpl", (32, 32), 28, 36, 4), CERAMIC, JOINT, .5, .06, .2, .1, .4, .3)


def plinth():
    c = lay("tp", [(x, y, 32, 16) for y in (0, 16, 32, 48) for x in ((0, 32) if y % 32 == 0 else (16, 48))], CERAMIC, JOINT, .48, .08, .24, 0, .4)

    def f(x, y, o):
        k = y % 16
        return mix(o, CERAMIC[6], .5) if k == 0 else mix(o, CERAMIC[5], .4) if k < 4 else CERAMIC[1] if k == 4 else COPPER[4] if k == 5 else COPPER[2] if k == 6 else mix(o, SHADE[0], (k - 9) * .1) if k > 9 else None
    return leaves(over(c, f), "tp", .40)


def cornice():
    """A gutter, with a row of leaf-shaped drips under it."""
    n = Noise("tc", N, 4)
    drip = ("......##........", ".....####.......", "....######......", "....######......", ".....####.......", "......##........")

    def f(x, y):
        k, i = y % 16, x % 8
        if k < 2:
            return COPPER[int(clamp(5 - k + (n(x, y) > .7) - (n(x, y) < .3), 0, 6))]
        if k == 2:
            return COPPER[1]
        if k < 5:
            return VERD[int(clamp(3 - (k - 3) + (n(x + 9, 3) > .6), 0, 6))] if n(x, 4) > .45 else COPPER[3]
        if k == 5:
            return SHADE[0]
        j = k - 6
        w = (3, 4, 4, 3, 2, 1, 0)[j] if j < 7 else 0
        if j < 7 and abs(i - 3.5) < w:
            return CERAMIC[5 if i < 3 else 4 if i < 5 else 2]
        return SHADE[1] if j < 7 else CERAMIC[4] if k == 13 else CERAMIC[2] if k == 14 else SHADE[0]
    return Canvas(N).each(f)


VINE = ("................", "......##........", ".....####...##..", "....##.##..####.", "....#...#..#.###", ".........##..##.", "#.......##......", "##.....##....###",
        ".##...##......##", "..#####.........", "....#....##.....", "...###..####....", "..####..##.##...", "..###...#...#...", "...#............", "................")


def carved():
    """A stem with its leaves, running along the wall in relief."""
    n = fractal("tv", N, (8, 4), (2, 1))

    def f(x, y):
        i, j = x % 16, y % 16
        if j in (0, 15):
            return COPPER[4 if j == 0 else 2]
        on = lambda a, b: 0 <= b < 16 and VINE[b][a % 16] == "#"
        if on(i, j):
            return CERAMIC[int(clamp(4 + (not on(i - 1, j - 1)) - (not on(i + 1, j + 1)) - (n(x, y) > .65), 0, 6))]
        return SHADE[0] if on(i - 1, j - 1) else SHADE[2 if n(x, y) > .5 else 1]
    return leaves(Canvas(N).each(f), "tv", .16)


def pillar(level=.24):
    """Half column, half trunk: flutes that lean and divide the way bark does."""
    n, b = fractal("tps", N, (8, 4), (2, 1)), Noise("tpb", N, 16)

    def f(x, y):
        k = (x + int(math.sin(y * math.pi / 32) * 1.6 + (b(x, y) - .5) * 2)) % 8
        if y % 32 == 31:
            return JOINT
        if y % 32 in (0, 1):
            return COPPER[4 - y % 32]
        return CERAMIC[int(clamp((1, 3, 5, 5, 4, 4, 3, 2)[k] - (n(x, y) > .62) + (n(x, y) < .34), 0, 6))]
    return leaves(Canvas(N).each(f), "tps", level)


def vault():
    """Small glazed scales overlapping, dark with age. A few have gone."""
    n, r = fractal("tvn", N, (16, 8), (2, 1)), random.Random("riftfall-tvault")
    tone = {(a, b): r.random() for a in range(9) for b in range(17)}

    def f(x, y):
        b = y // 8
        k, j = (x + (b % 2) * 4) % N, y % 8
        i, t = k % 8, tone[(k // 8, b)]
        if t < .05:
            return SHADE[0]
        if j == 7 or (j == 6 and i in (0, 7)) or i == 7:
            return SHADE[0]
        v = .36 + t * .26 + (n(x, y) - .5) * .5 + (.16 if j == 0 or i == 0 else 0) - (.14 if j > 4 else 0)
        return pick(SHADE, clamp(v, .02, .98))
    return Canvas(N).each(f)


def fibre(seed, cols, period, lean=0.0, knots=5, contrast=1.0):
    n, b, r = fractal(seed, N, (8, 4), (2, 1)), Noise(seed + "b", N, 16), random.Random("riftfall-" + seed)
    ks = [(r.randrange(N), r.randrange(N), r.randrange(3, 6)) for _ in range(knots)]

    def f(x, y):
        push = 0
        for kx, ky, kr in ks:
            dx, dy = (x - kx + 32) % N - 32, (y - ky + 32) % N - 32
            d = math.hypot(dx, dy * .6)
            if d < 1.3:
                return cols[0]
            if d < kr:
                return cols[int(clamp(4 - d + (dx < 0), 0, 6))] if d < 3 else cols[4 if dx < 0 else 2]
            push += (1 if dx > 0 else -1) * max(0, kr * 2 - d) * .4
        k = (x - push + y * lean + (b(x, y) - .5) * 9) % period / period
        v = .62 - abs(k - .4) * 1.05 * contrast + (n(x, y) - .5) * .42
        return pick(cols, clamp(v if k > .1 else .03, .02, .98))
    return Canvas(N).each(f)


def growth():
    return leaves(fibre("tg", BARK, 9.142857, 0, 5), "tg", .32)


def rib():
    """Where the big vessels run: roots plaited together, with sap showing in the seams."""
    c = fibre("tr", BARK, 16, .5, 0, 1.15)
    r = random.Random("riftfall-tr")
    for k in range(4):
        x, y = k * 16 + 6, r.randrange(N)
        for i, p in enumerate(wander(r, x, y, 17, -1, 1)):
            glowing(c, [p], FIRE[4] if i % 5 else FIRE[5], 190 if i % 5 else 150)
    return c


def split():
    """A panel come away in shards, and what it was put up to cover."""
    c, g = panels("tw"), fibre("tsg", BARK, 8, .2, 2)
    n = fractal("tsn", N, (16, 8, 4), (3, 2, 1))
    on = lambda x, y: n(x, y) > .49

    def f(x, y, o):
        if on(x, y):
            return mix(g.get(x, y), SHADE[0], .55 if not on(x - 1, y - 1) or not on(x, y - 2) else .1)
        return CERAMIC[6] if on(x + 1, y) or on(x, y + 1) else CERAMIC[1] if on(x - 1, y) else None
    return leaves(over(c, f), "tsp", .14)


def worn(c, seed, much):
    """What years of feet, water and roots do to paving: stains, chips out of the edges, and cracks that go somewhere."""
    r, n, f = random.Random("riftfall-worn-" + seed), fractal(seed + "w", N, (32, 16, 8), (3, 2, 1)), fractal(seed + "c", N, (4, 2), (2, 1))
    old = dict(c.px)

    def g(x, y, o):
        t = n(x, y)
        near = any(old[((x + a) % N, (y + b) % N)][:3] == rgb(FLOOR_JOINT)[:3] for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1), (2, 0), (0, 2)))
        if near and f(x, y) > .62:
            return LOAM[2]
        return mix(o, LOAM[2], .50) if t > .62 else mix(o, SHADE[2], .34) if t > .54 else mix(o, "#6a4a30", .22) if t < .33 else None
    over(c, g)
    for _ in range(much):
        x, y, a = r.randrange(N), r.randrange(N), r.uniform(0, 6.3)
        for i in range(r.randrange(14, 34)):
            p = (int(x) % N, int(y) % N)
            c.set(p[0], p[1], SHADE[0]).set((p[0] + 1) % N, (p[1] + 1) % N, mix(old[((p[0] + 1) % N, (p[1] + 1) % N)], CERAMIC[6], .35))
            a += r.uniform(-.55, .55)
            x, y = x + math.cos(a), y + math.sin(a)
    return c


FLOOR_JOINT = "#202b27"


def floor():
    return leaves(worn(lay("tf", flags("tf"), CERAMIC, FLOOR_JOINT, .34, .13, .26, .10, .5, .4), "tf", 5), "tf", .15)


def path_():
    """Where people walked, with a line of copper let into it to show them the way."""
    c = lay("tpth", flags("tpth", 16, ((2, 2), (2, 1), (1, 2), (2, 2), (1, 1))), CERAMIC, FLOOR_JOINT, .47, .11, .24, .10, .4, .5)

    return leaves(worn(c, "tpth", 4), "tpth", .10)


def overgrown():
    return leaves(floor(), "to", .60)


def mossy():
    n, f = fractal("tm", N, (16, 8, 4), (3, 2, 1)), Noise("tmf", N, 2)
    c = Canvas(N).each(lambda x, y: pick(LEAFY, clamp(.34 + (n(x, y) - .5) * .9 + (f(x, y) - .5) * .35 + (.1 if f(x, y) > f(x - 1, y - 1) + .2 else 0), .02, .86)))
    r = random.Random("riftfall-tm")
    for _ in range(20):
        c.set(r.randrange(N), r.randrange(N), CERAMIC[5])
    return c


def deck():
    """Slats, laid tight and gone grey."""
    n = fractal("td", N, (8, 4), (2, 1))
    r = random.Random("riftfall-td")
    t = [r.random() for _ in range(8)]
    cut = [r.randrange(N) for _ in range(8)]

    def f(x, y):
        b, i = x // 8, x % 8
        if i == 7 or (y - cut[b]) % 32 == 0:
            return JOINT
        return pick(BARK, clamp(.45 + t[b] * .28 + (n(x * 2, y // 3) - .5) * .5 + (.1 if i == 0 else 0), .05, .98))
    return Canvas(N).each(f)


def metal():
    n = fractal("tmt", N, (16, 8, 4), (3, 2, 1))

    def f(x, y):
        i, j = x % 32, y % 16
        if i == 31 or j == 15:
            return COPPER[0]
        if (i in (2, 28) and j in (2, 12)):
            return COPPER[5]
        if (i in (3, 29) and j in (3, 13)) or (i in (2, 28) and j in (3, 13)) or (i in (3, 29) and j in (2, 12)):
            return COPPER[2]
        v = .5 + (n(x, y) - .5) * .7 + (.14 if j == 0 or i == 0 else 0) - (.1 if j > 12 else 0)
        return pick(VERD, clamp(v - .28, .05, .5)) if n(x + 20, y + 7) + (j > 11) * .08 > .60 else pick(COPPER, clamp(v - .20, .1, .55))
    return Canvas(N).each(f)


def skin():
    """What lies in the pool: something thick and dark, with veins in it. The one thing in the room that is this colour."""
    v, n = voronoi("tsk", N, 17), fractal("tskn", N, (16, 8, 4), (3, 2, 1))

    def f(x, y):
        x, y = x + (n(x, y) - .5) * 9, y + (n(y + 11, x) - .5) * 9
        i, e = v(x, y)
        t = n(x + 30, y)
        if e < 1.1:
            return FLESH[4 if t > .52 else 3]
        return pick(FLESH, clamp(.20 + (t - .5) * .5 + (.12 if e < 2.4 else 0), .02, .5))
    c = Canvas(N).each(f)
    r = random.Random("riftfall-tsk")
    for _ in range(9):
        x, y = r.randrange(N), r.randrange(N)
        glowing(c, [(x, y), (x + 1, y)], FIRE[4], 170)
    return c


def roots():
    c = rubble("trf", BARK, LOAM, 26, 2.6)
    return leaves(c, "trf", .34)


def rot():
    return leaves(rubble("trt", CERAMIC, LOAM, 40, 2.2), "trt", .3)


def stone_top():
    return lay("tst", [(x, y, 16, 16) for y in range(0, N, 16) for x in range(0, N, 16)], CERAMIC, JOINT, .58, .08, .2, .12, .4, .3)


# The order of Tile in Skin.java.
SURFACES = (wall, low, plain, plinth, cornice, carved, pillar, vault, growth, rib, split, floor, path_, overgrown, mossy, deck, metal, skin, roots, rot, stone_top,
            trunk, canopy, lambda: wall(.44), lambda: wall(.66), lambda: pillar(.50))


def terraces():
    sheet = Canvas(N * 8, N * 4)
    for k, fn in enumerate(SURFACES):
        c = fn()
        assert len(c.px) == N * N, fn.__name__
        sheet.paste(c, k % 8 * N, k // 8 * N)
    save(sheet.image(), "living", "terraces.png")


# ---------------------------------------------------------------- swatches

S = 32
GREY = ramp("#2a2c29", "#454843", "#63675f", "#85897d", "#a8ab9b", "#c9cab7", "#e6e5d2")


def grain(seed, cols, tone=.5, amount=.5, along=0, bands=None):
    """Plain stuff. `along` 1 has its grain running up the swatch, -1 across it."""
    n, f = fractal("g" + seed, S, (8, 4), (2, 1)), Noise("gf" + seed, S, 2)

    def g(x, y):
        a, b = (x, y // 4) if along > 0 else (x // 4, y) if along < 0 else (x, y)
        v = tone + (n(a * (2 if along > 0 else 1), b * (2 if along < 0 else 1)) - .5) * amount + (f(x, y) - .5) * amount * .3
        return pick(cols, clamp(v + (bands(x, y) if bands else 0), .02, .98))
    return Canvas(S).each(g)


def blade(seed, cols, tone=.5, rib_=None, side=3):
    """A leaf's own colours: a midrib up the middle, veins off it, darker to one side."""
    n = fractal("b" + seed, S, (8, 4), (2, 1))

    def f(x, y):
        d = x - 16
        if d in (-1, 0):
            return rib_ or cols[6 if d else 5]
        k = (y - abs(d + .5)) % 6
        return pick(cols, clamp(tone + (n(x, y) - .5) * .4 + (.08 if d < 0 else -.10) - (.2 if int(k) == 0 else 0), .02, .98))
    return Canvas(S).each(f)


def solar():
    """A leaf that somebody designed: dark glass in panes, and copper where the veins would be."""
    n = fractal("sol", S, (8, 4), (2, 1))
    glass = ramp("#10222a", "#17303a", "#1f404a", "#2b535c")

    def f(x, y):
        d = x - 16
        k = int(y - abs(d + .5) * .5) % 11
        if d in (-1, 0):
            return COPPER[4 if d else 3]
        if k == 0:
            return COPPER[2]
        return pick(glass, clamp(.42 + (n(x, y) - .5) * .7 + (.10 if d < 0 else -.08) + (.22 if k == 1 else 0), .02, .98))
    return Canvas(S).each(f)


def bush():
    """Small leaves, close together, each with a lit side and a gap under it."""
    r = random.Random("riftfall-bush")
    c = Canvas(S).each(lambda x, y: LEAFY[0])
    for k in range(190):
        x, y, t = r.randrange(S), r.randrange(S), clamp(.25 + k / 190. * .55 + (r.random() - .5) * .3, 0, .95)
        for a, b, d in ((0, 0, .12), (1, 0, .05), (0, 1, 0), (1, 1, -.12), (2, 1, -.2)):
            c.set((x + a) % S, (y + b) % S, pick(LEAFY, t + d))
    return c


def sap():
    """All of it lit, and how much is up to the pulse."""
    n = fractal("sap", S, (8, 4), (2, 1))
    c = Canvas(S)
    for x in range(S):
        for y in range(S):
            c.px[(x, y)] = rgb(pick(ramp("#6e3a12", "#a8621a", "#dc9a2e", "#ffe08a"), clamp(n(x, y) * 1.4 - .25, .02, .98)))[:3] + (190,)
    return c


def shelf():
    """Bracket fungus: rings, and a pale rim that is still growing."""
    n = fractal("shf", S, (8, 4), (2, 1))
    cols = ramp("#4a2a1c", "#74442a", "#9c6a40", "#c09a66", "#e0c898")
    return Canvas(S).each(lambda x, y: pick(cols, clamp(.42 + (n(x, y) - .5) * .5 + (.26 if y % 7 == 0 else -.12 if y % 7 == 3 else 0), .02, .98)))


def frond_():
    """A leaf to stand under: few veins, bold ones, and quiet in between."""
    n = fractal("frd", S, (16, 8), (2, 1))

    def f(x, y):
        d = x - 15.5
        k = (y - abs(d) * .7) % 9
        if abs(d) < 1:
            return GREY[6]
        if k < 1:
            return GREY[5]
        return pick(GREY, clamp(.44 + (n(x, y) - .5) * .25 + (.06 if d < 0 else -.08) - (.10 if k < 2 else 0), .02, .98))
    return Canvas(S).each(f)


def quarters(fn):
    """Four sixteen by sixteen cut-outs."""
    c = Canvas(S)
    for k in range(4):
        c.paste(fn(random.Random("riftfall-q-%s-%d" % (fn.__name__, k))), k % 2 * 16, k // 2 * 16)
    return c


def q_grass(r):
    c = Canvas(16)
    for _ in range(9):
        x, h, lean = r.randrange(1, 15), r.randrange(4, 13), r.choice((-1, 0, 1))
        t = r.randrange(1, 4)
        for i in range(h):
            c.set(x + (lean if i > h * .55 else 0) + (lean if i > h * .85 else 0), 15 - i, GREY[min(6, t + i * 3 // h)])
    return c


def q_ivy(r):
    c = Canvas(16)
    for x0 in (2, 6, 10, 13):
        x = x0
        for y in range(16):
            c.set(x, y, GREY[1])
            if r.random() < .3:
                x = max(1, min(14, x + r.choice((-1, 1))))
            if r.random() < .55:
                s, t = r.choice((-1, 1)), r.randrange(2, 5)
                for a, b, k in ((0, 0, 1), (1, 0, 1), (2, 0, 0), (0, 1, 0), (1, 1, 0), (1, -1, 1)):
                    c.set(x + s * (a + 1), y + b, GREY[t + k])
    return c


def frond():
    """One frond, tip at the top and its rib up the middle."""
    c = Canvas(S)
    for y in range(S):
        c.set(15, y, GREY[3]).set(16, y, GREY[2])
        w = int(min(5, 1 + y * .45)) if y < 24 else max(1, 5 - (y - 24) // 2)
        if y % 3 != 2:
            for j in range(1, w + 1):
                k = y + j // 2 - (y % 3)
                if 0 <= k < S:
                    c.set(15 - j, k, GREY[5 if y % 3 == 0 else 3]).set(16 + j, k, GREY[4 if y % 3 == 0 else 2])
    return c


def q_flower(r):
    c = Canvas(16)
    for _ in range(3):
        x, h = r.randrange(3, 13), r.randrange(5, 12)
        for i in range(h):
            c.set(x, 15 - i, GREY[2])
        for a, b in ((-1, 0), (1, 0), (0, -1), (0, 1), (-1, -1), (1, -1)):
            c.set(x + a, 15 - h + b, GREY[6 if b < 0 else 5])
        c.set(x, 15 - h, FIRE[5])
        c.set(x + 1, 13, GREY[3]).set(x - 1, 12, GREY[3])
    return c


def q_litter(r):
    c = Canvas(16)
    for _ in range(8):
        x, y, t = r.randrange(1, 14), r.randrange(1, 14), r.randrange(2, 5)
        for a, b in r.choice((((0, 0), (1, 0), (2, 0), (1, 1)), ((0, 0), (0, 1), (1, 1)), ((0, 0), (1, 1), (1, 0), (2, 1)))):
            c.set(x + a, y + b, GREY[t + (b == 0)])
    return c


def eye(red=False):
    """Seen front on, thirteen pixels across the ring."""
    ringc = ramp("#3a1c0c", "#7c3c14", "#c06c20", "#eca040", "#ffd880")

    def f(x, y):
        dx, dy = x - 15.5, y - 15.5
        d = math.hypot(dx, dy)
        if abs(dx) < 1.6 and abs(dy) < 6:
            return INK
        if d < 7.6:
            a = int((math.atan2(dy, dx) + math.pi) / math.pi * 9)
            return ringc[int(clamp(4 - d * .42 + a % 2 * .8, 0, 4))]
        if d < 8.6:
            return "#2a1410"
        return "#d8cfae" if (x * 7 + y * 13) % 11 else "#b8806a"
    c = Canvas(S).each(f)
    return c.rect(11, 10, 13, 12, "#fff6dc")


def eyelet():
    """The same, twelve pixels across."""
    ringc = ramp("#7c3c14", "#c06c20", "#eca040", "#ffd880")

    def f(x, y):
        if x > 11 or y > 11:
            return "#d8cfae"
        dx, dy = x - 5.5, y - 5.5
        d = math.hypot(dx, dy)
        if d > 5.9:
            return "#b8806a"
        if abs(dx) < 1 and abs(dy) < 3.6:
            return INK
        return ringc[int(clamp(3.6 - d * .6 + (x + y) % 2 * .5, 0, 3))] if d < 4.7 else "#2a1410"
    return Canvas(S).each(f).set(3, 3, "#fff6dc")


def circuit():
    c = grain("ci", SHADE, .35, .3)
    r = random.Random("riftfall-circuit")
    for _ in range(7):
        x, y = r.randrange(0, S, 4) + 1, r.randrange(0, S, 4) + 1
        for _ in range(3):
            dx, dy = r.choice(((1, 0), (-1, 0), (0, 1), (0, -1)))
            for _ in range(r.randrange(4, 11)):
                c.set(x % S, y % S, COPPER[4])
                x, y = x + dx, y + dy
        c.set(x % S, y % S, COPPER[6])
    return c


def pane(lit):
    """What can be seen through a window: shelves, and what is on them, against whatever light there is."""
    r = random.Random("riftfall-pane-%s" % lit)
    warm = ramp("#3a2412", "#6a4420", "#9c6a30", "#cc9446", "#ecc070")
    cold = ramp("#0e1818", "#142222", "#1b2e2d", "#25403c", "#38564f")
    cols, dark = (warm, "#20140c") if lit else (cold, "#0a1010")
    n = fractal("pane", S, (8, 4), (2, 1))
    c = Canvas(S).each(lambda x, y: pick(cols, clamp(.25 + y / 31. * .5 + (n(x, y) - .5) * .35, .02, .98)))
    for y in (10, 21, 31):
        c.rect(0, y, 31, y, dark)
        x = 1
        while x < 30:
            w, h = r.randrange(2, 5), r.randrange(3, 8)
            kind = r.randrange(4)
            for i in range(w):
                for j in range(h):
                    if kind == 0 or (kind == 1 and (j < 2 or abs(i - w / 2.) < 1)) or (kind == 2 and (i + j) % 2):
                        c.set(x + i, y - 1 - j, dark)
            x += w + r.randrange(1, 4)
    if lit:
        for p, v in c.px.items():
            c.px[p] = v[:3] + (150 if v[:3] != rgb(dark) else 255,)
    else:
        x = 9
        for y in range(3, 25):
            c.set(x, y, cold[4])
            x += r.choice((-1, 0, 1, 1))
    return c


def sign():
    """An enamel sign in letters nobody has been able to read since they started to grow."""
    c = Canvas(S).each(lambda x, y: SHADE[3] if y % 16 not in (0, 15) else COPPER[4 if y % 16 == 0 else 2])
    r = random.Random("riftfall-sign")
    for row in (0, 16):
        x = 3
        while x < 27:
            w = r.randrange(2, 5)
            for j in range(4, 12):
                c.set(x, row + j, CERAMIC[6])
            for j in r.sample(range(4, 12), 2):
                for i in range(w):
                    c.set(x + i, row + j, CERAMIC[5])
            if r.random() < .4:
                c.set(x + w, row + 3, LEAFY[5]).set(x + w + 1, row + 2, LEAFY[6])
            x += w + 2
    return c


def hive():
    def f(x, y):
        b = y // 6
        i, j = (x + (b % 2) * 4) % 8, y % 6
        edge = i == 7 or j == 5 or (j in (0, 4) and i in (0, 6))
        return "#c8923c" if edge else "#5c3410" if j > 1 else "#3a1e0a"
    return Canvas(S).each(f)


# The order of the swatches in Geo.java.
SWATCHES = (
    lambda: blade("leaf", GREY, .52), lambda: blade("blade", GREY, .6), solar, lambda: blade("petal", GREY, .62, GREY[4]),
    lambda: grain("bark", GREY, .46, .7, 1, lambda x, y: -.22 if (x + (y // 11)) % 5 == 0 else 0), lambda: grain("stem", GREY, .5, .35, 1, lambda x, y: .14 if x % 8 in (1, 2) else 0),
    lambda: grain("flesh", FLESH, .56, .5, 1, lambda x, y: -.16 if (x + y // 9) % 6 == 0 else 0), lambda: grain("cer", CERAMIC, .62, .36, 0, lambda x, y: -.3 if (x * 5 + y * 11) % 97 == 0 else 0),
    lambda: grain("cop", COPPER, .62, .4, 0), lambda: grain("gls", SHADE, .55, .4, 0, lambda x, y: .25 if (x + y) % 16 in (0, 1, 4) else 0), lambda: grain("glo", FIRE[3:], .62, .3), bush,
    lambda: grain("too", ramp("#6b5c40", "#9c8a62", "#c8b888", "#e8dcb4"), .62, .5, 1), lambda: grain("cab", IRON, .32, .3, 1, lambda x, y: .22 if y % 6 == 0 else 0), eye, circuit,
    lambda: grain("woo", OAK, .6, .5, 1), lambda: grain("clo", GREY, .55, .3, 0, lambda x, y: .08 if (x + y) % 2 else 0), frond, lambda: quarters(q_grass),
    lambda: quarters(q_ivy), lambda: grain("gul", FLESH, .58, .4, -1, lambda x, y: -.2 if y % 4 == 0 else .12 if y % 4 == 1 else 0), lambda: quarters(q_flower), lambda: grain("pod", GREY, .55, .3, 1, lambda x, y: -.2 if x % 4 == 0 else 0),
    lambda: grain("chi", ramp("#121016", "#201d27", "#332f3d", "#4b4558", "#6c6480", "#9a92ac"), .5, .4), lambda: blade("wing", GREY, .75), lambda: grain("fur", ramp("#2a1a0c", "#4c3012", "#7a5020", "#aa7a34", "#d4a650"), .5, .9), hive,
    lambda: grain("hon", FIRE[2:6], .5, .7), lambda: grain("ski", GREY, .6, .3), lambda: grain("rus", ramp("#22110b", "#3c2014", "#5c3320", "#7e4a2e", "#9c6644"), .5, .7), lambda: grain("dar", ramp("#090c0c", "#0f1414", "#182020", "#232d2b"), .4, .6),
    lambda: pane(True), lambda: pane(False), sign, lambda: quarters(q_litter), lambda: grain("ver", VERD, .45, .7), lambda: grain("sha", SHADE, .45, .5), lambda: grain("brk", BARK, .50, .7, 1, lambda x, y: -.2 if (x + (y // 11)) % 5 == 0 else 0),
    eyelet, sap, shelf, frond_,
)


def below():
    """Light that has come up through water: green, and in a net."""
    n, v = fractal("blw", S, (8, 4), (2, 1)), voronoi("blw", S, 9)
    cols = ramp("#1c6a5a", "#39a184", "#74d4a8", "#c8f4cc")
    c = Canvas(S).each(lambda x, y: pick(cols, clamp(.30 + (n(x, y) - .5) * .5 + (.45 if v(x, y)[1] < 1.2 else 0), .02, .98)))
    for p, a in c.px.items():
        c.px[p] = a[:3] + (138,)
    return c


def frosted(shade):
    """Glass that only light gets through whole. What leans on the other side of it is a shape."""
    n, f = fractal("frg", S, (4, 8), (2, 1)), fractal("frs" + str(shade), S, (3, 6), (3, 2))
    cols, dim = ramp("#8fae94", "#a9c4a4", "#c2d6b4", "#dbe6c6", "#eef0d8"), ramp("#2c4a38", "#3f6248", "#58805a", "#769c72")
    c = Canvas(S)
    for y in range(S):
        for x in range(S):
            v = f(x, y) + (math.sin((x + y * .6) * .55) * .06 if shade else 0)
            dark = shade and v > .52
            t = clamp((n(x, y) - .5) * 1.1 + (.78 - y / S * .35 if not dark else .5), .02, .98)
            c.px[(x, y)] = pick(dim if dark else cols, t)[:3] + (222 if dark else 170,)
    return c


def blurred():
    """An eye, close to the other side of the same glass."""
    c, n = Canvas(S), Noise("blr", S, 8)
    for y in range(S):
        for x in range(S):
            bx, by = x // 2 * 2 + 1 - S / 2, y // 2 * 2 + 1 - S / 2
            d = math.hypot(bx, by) + (n(x // 2 * 2, y // 2 * 2) - .5) * 2.2
            if d > 15:
                continue
            slit = math.hypot(bx * 2.6, by) + (n(x // 2 * 2, y // 2 * 2) - .5) * 2
            col = "#1d2a1f" if slit < 9.5 else "#8a7434" if d < 8 else "#b0913f" if d < 10.5 else "#5b5f34" if d < 12.5 else "#7d9470"
            c.px[(x, y)] = rgb(col)[:3] + (205,)
    return c


def cob():
    """An ear of something. The rows are straight, and every one of them has been looked after."""
    enamel = ramp("#7a6a4a", "#a8946a", "#d0be92", "#ece0bc", "#fbf6e2")
    r = random.Random("riftfall-cob")
    c = Canvas(S).each(lambda x, y: FLESH[2 if (x + y) % 3 else 1])
    for j in range(8):
        for i in range(8):
            x, y, k = i * 4 + 1, j * 4, r.random()
            if k < .06:
                continue
            for a in range(3):
                for b in range(3):
                    c.set(x + a, y + b, enamel[max(0, (4 if a == 0 and b < 2 else 3 if b < 2 else 1) - (1 if k > .8 else 0))])
            c.set(x, y + 2, FLESH[3])
    return c


def loam():
    """Dug over, and fed with whatever was to hand."""
    c = grain("loam", LOAM[:5], .36, .8)
    r = random.Random("riftfall-loam")
    for _ in range(16):
        x, y, col = r.randrange(S), r.randrange(S), r.choice((CERAMIC[3], CERAMIC[4], COPPER[3], BARK[4]))
        c.set(x, y, col).set((x + 1) % S, y, col)
    return c


def grime():
    """Glass that nobody has washed. What can be seen through is left out altogether."""
    n, f = fractal("grm", S, (16, 8, 4), (3, 2, 1)), Noise("grmf", S, 2)

    def g(x, y):
        edge = min(x % 16, 15 - x % 16)
        v = n(x, y) + (f(x, y) - .5) * .4 + (.22 if edge < 2 else 0) + y / 31. * .22
        if v > .80:
            return LEAFY[2 if (x + y) % 2 else 1]
        if v > .66:
            return SHADE[4 if (x * 3 + y) % 4 else 5]
        return SHADE[6] if (x - y) % 16 in (3, 4) and y % 32 < 20 else None
    return Canvas(S).each(g)


def pegs():
    """A board with the shape of every tool painted where it hangs."""
    c = grain("pegs", OAK, .46, .3, 1)
    for y in range(3, S, 5):
        for x in range(3, S, 5):
            c.set(x, y, OAK[0])
    pale = "#c9b98a"
    spots = []
    # A spanner, a hammer, a pair of shears and a trowel.
    spots += [(x, y) for y in range(5, 15) for x in (4, 5)] + [(x, y) for x, y in ((2, 2), (3, 2), (6, 2), (7, 2), (2, 3), (3, 3), (6, 3), (7, 3), (3, 4), (4, 4), (5, 4), (6, 4), (3, 15), (6, 15), (4, 15), (5, 15))]
    spots += [(x, y) for y in range(6, 16) for x in (13, 14)] + [(x, y) for y in range(2, 6) for x in range(10, 18)]
    spots += [(21 + i // 2, 2 + i) for i in range(9)] + [(22 + i // 2, 2 + i) for i in range(9)] + [(29 - i // 2, 2 + i) for i in range(9)] + [(28 - i // 2, 2 + i) for i in range(9)] + [(x, y) for y in range(11, 16) for x in (22, 23, 27, 28)] + [(24, 11), (26, 11), (24, 15), (26, 15)]
    spots += [(x, y) for y in range(24, 30) for x in (6, 7)] + [(x, y) for y in range(18, 25) for x in range(7 - (24 - y) // 2 - 1, 8 + (24 - y) // 2)]
    spots += [(x, 20 + i) for i in range(2) for x in range(14, 30)] + [(x, y) for y in range(22, 27) for x in range(14, 27)]
    for x, y in spots:
        c.set(x, y, pale if (x * 5 + y * 3) % 11 else OAK[4])
    return c


def tally():
    """Days, in fives, until whoever it was stopped counting them."""
    c = grain("tally", CERAMIC, .5, .3)
    r = random.Random("riftfall-tally")
    k = 0
    for y in range(3, 28, 8):
        for x in range(2, 26, 9):
            k += 1
            if k > 10:
                break
            for i in range(4 if k < 10 else 2):
                for j in range(5 + r.randrange(2)):
                    c.set(x + i * 2, y + j, CERAMIC[0])
            if k < 10:
                for i in range(8):
                    c.set(x - 1 + i, y + 4 - i // 3, FLESH[4])
    return c


def patchwork():
    """A blanket made of whatever could be spared."""
    r = random.Random("riftfall-patchwork")
    cols = [ramp("#33443f", "#4c625a", "#6d8478"), ramp("#5a4a2c", "#84703f", "#ab965a"), ramp("#4a2a26", "#6e4038", "#8f5a4c"), ramp("#6a6654", "#8f8a74", "#b3ad94"), ramp("#2c3a4a", "#445668", "#647a8c")]
    pick_ = {(i, j): r.randrange(5) for i in range(4) for j in range(4)}
    n = Noise("patchwork", S, 2)

    def g(x, y):
        k = cols[pick_[(x // 8, y // 8)]]
        if x % 8 == 7 or y % 8 == 7:
            return "#d8cfae" if (x + y) % 3 == 0 else k[0]
        return k[1 + (n(x, y) > .55) - (1 if (x // 2 + y // 2) % 5 == 0 else 0)]
    return Canvas(S).each(g)


# Swatches with a number of their own, counted from the end of the sheet.
LATER = {54: below, 55: lambda: frosted(False), 56: lambda: frosted(True), 57: blurred,
         58: cob, 59: loam, 60: grime, 61: pegs, 62: tally, 63: patchwork}


# ---------------------------------------------------------------- swatches for the street, from the seventh row down

DIGITS = ("111101101101111", "010110010010111", "111001111100111", "111001011001111", "101101111001001", "111100111001111", "111100111101111", "111001010010010", "111101111101111", "111101111001111")
PAPER = ramp("#5a5140", "#8c8066", "#b8ab88", "#d6caa4", "#ece2c0")
PAINT = ramp("#4a3a20", "#6e5a34", "#97804e", "#b89f68", "#d0bb84", "#e2d2a2")


def digits(c, x, y, r, n, col):
    for k in range(n):
        d = r.choice(DIGITS)
        for i in range(15):
            if d[i] == "1":
                c.set(x + k * 4 + i % 3, y + i // 3, col)
    return c


def q_ticket(r):
    """What it costs, on a string. The string is at the top."""
    c, n = Canvas(16), Noise("tick%d" % r.randrange(99), 16, 4)
    for y in range(0, 4):
        c.set(8 + (y == 1), y, PAPER[1])
    for y in range(3, 16):
        for x in range(2, 14):
            if y - 3 < abs(x - 7.5) - 4.5 or (y == 15 and r.random() < .35):
                continue
            c.set(x, y, pick(PAPER, clamp(.66 + (n(x, y) - .5) * .6 + (.12 if x == 2 or y == 3 else -.2 if x == 13 or y == 15 else 0), .02, .98)))
    c.set(7, 5, INK).set(8, 5, INK)
    digits(c, 4, 8, r, 2, "#7c2a22" if r.random() < .5 else INK)
    for x in range(3, 13):
        if r.random() < .8:
            c.set(x, 14, PAPER[1])
    return c


ENAMEL = [ramp("#1c2a28", "#28403c", "#365a52", "#4c786a", "#6c9882", "#94b89c"), ramp("#2c1210", "#481c18", "#6c2a20", "#8e3c2a", "#b0583c", "#c88058")]


def q_locker(r, paint=None):
    """A door to something of yours: enamel, a number, three slots to breathe through and a lock."""
    paint = paint or PAINT
    n, f = fractal("lk%d" % r.randrange(999), 16, (8, 4), (2, 1)), Noise("lkf%d" % r.randrange(999), 16, 2)

    def g(x, y):
        if x in (0, 15) or y in (0, 15):
            return paint[0] if x == 15 or y == 15 else paint[1]
        v = .62 + (n(x, y) - .5) * .5 + (.16 if x == 1 or y == 1 else -.18 if x == 14 or y == 14 else 0)
        if n(y, x) + (y > 11) * .10 > .74:
            return "#7e4a2e" if f(x, y) > .45 else "#5c3320"
        return pick(paint, clamp(v, .02, .98))
    c = Canvas(16).each(g)
    for y in (9, 11, 13):
        c.rect(7, y, 13, y, "#2c2216").rect(7, y + 1, 13, y + 1, paint[5])
    c.rect(2, 2, 10, 8, PAPER[4])
    digits(c, 3, 3, r, 2, INK)
    return c.rect(3, 10, 4, 12, COPPER[2]).set(3, 10, COPPER[5]).set(4, 11, INK)


def cells():
    """Dark glass, cut up by veins that somebody once drew with a ruler."""
    n, r = fractal("cel", S, (8, 4), (2, 1)), random.Random("riftfall-cells")
    glass = ramp("#0b1a26", "#12283a", "#1a3a50", "#275066", "#3f6f80")
    tone = {(a, b): r.random() for a in range(4) for b in range(4)}

    def f(x, y):
        x = x + int(round(math.sin(y * math.pi / 16) * 1.3))
        i, j = x % 8, (y + (x // 8 % 2)) % 8
        if i == 0 or j == 0:
            return COPPER[4 if i == 0 else 3] if n(x, y) > .36 else COPPER[2]
        t = tone[(x // 8 % 4, y // 8 % 4)]
        return pick(glass, clamp(.22 + t * .30 + (n(x, y) - .5) * .4 + (.34 if i + j in (4, 5) and t > .3 else 0) + (.12 if i == 1 or j == 1 else 0), .02, .98))
    c = Canvas(S).each(f)
    # Every other vein carries something. This is the alpha the shader knows sap by.
    for y in range(S):
        for x in range(S):
            if (x + int(round(math.sin(y * math.pi / 16) * 1.3))) % 16 == 0:
                c.px[(x, y)] = rgb("#ffd070" if n(y, x) > .5 else "#dc9a2e")[:3] + (190,)
    return c


def iris():
    """An eye two blocks across: folds of colour drawn in round a slot."""
    ringc, n = ramp("#2a140c", "#5c2a10", "#a0541a", "#dc8c30", "#f4c060", "#ffe6a0"), Noise("iris", S, 3)

    def f(x, y):
        dx, dy = x - 15.5, y - 15.5
        d, a = math.hypot(dx, dy), math.atan2(dy, dx)
        if d > 15.7:
            return None
        if abs(dx) < 3.2 - abs(dy) * .26:
            return INK
        if d > 13.6:
            return "#2a1410"
        fold = math.sin(a * 13 + d * .35) * .16 + math.sin(a * 29) * .10
        return pick(ringc, clamp(.92 - d * .052 + fold + (n(x, y) - .5) * .25, .02, .98))
    c = Canvas(S)
    for x in range(S):
        for y in range(S):
            v = f(x, y)
            if v:
                c.set(x, y, v)
    return c.rect(8, 7, 11, 10, "#fff6dc").rect(20, 21, 21, 22, "#e8d8b0")


def glaze():
    """Bricks a quarter of a block high with a shine on them, for shops that wanted to look clean. Takes any colour."""
    n, r = fractal("glz", S, (8, 4), (2, 1)), random.Random("riftfall-glaze")
    tone = {(a, b): r.random() for a in range(5) for b in range(8)}

    def f(x, y):
        b, j = y // 4, y % 4
        k = (x + (b % 2) * 4) % S
        i, t = k % 8, tone[(k // 8, b)]
        if j == 3 or i == 7:
            return GREY[0]
        if t < .06:
            return GREY[1]
        return pick(GREY, clamp(.46 + t * .22 + (n(x, y) - .5) * .4 + (.22 if j == 0 else 0) - (.12 if j == 2 else 0), .02, .98))
    return Canvas(S).each(f)


STREET = {43: lambda: mown(0), 44: lambda: mown(1), 45: lambda: cut_end(), 46: lambda: rolled(), 48: lambda: quarters(q_ticket), 49: lambda: quarters(q_locker), 50: cells, 51: iris, 52: glaze,
          53: lambda: quarters(lambda r: q_locker(r, r.choice(ENAMEL)))}


def mown(away):
    """A lawn that has been cut every day for a hundred years: every blade the same, and all of them leaning one way or the other."""
    n, r = fractal("mwn%d" % away, S, (16, 8), (2, 1)), random.Random("riftfall-mown%d" % away)
    cols = ramp("#1f5226", "#2a6a2c", "#387f32", "#479239") if away else ramp("#4c9238", "#62a840", "#7cbc4a", "#9ace5a")
    lean = [r.random() for _ in range(S)]

    def f(x, y):
        k = (y + int(lean[x] * 5)) % 5
        return pick(cols, clamp(.44 + (n(x, y) - .5) * .42 + (.26 if k == 0 else -.20 if k == 4 else 0) + (lean[x] - .5) * .16, .02, .98))
    return Canvas(S).each(f)


def cut_end():
    """A limb that was in the way. Wood from the outside in, then what it had been using for a middle."""
    n = Noise("cute", S, 3)
    wood = ramp("#8a5a34", "#b07c48", "#cc9c62", "#e2bc82", "#f0d4a0")

    def f(x, y):
        dx, dy = x - 15.5 + (n(x, y) - .5) * 1.6, y - 15.5 + (n(y, x) - .5) * 1.6
        d, a = math.hypot(dx * 1.04, dy), math.atan2(dy, dx)
        if d < 1.6:
            return "#ffcf6a"
        if d < 3.2:
            return COPPER[4] if int((a + math.pi) * 2.6) % 2 else COPPER[1]
        if abs(a - .9) < .7 / d or abs(a + 2.0) < .5 / d and d > 6:
            return "#5a3620"
        return pick(wood, clamp(.60 + (n(x * 2, y) - .5) * .30 - (.30 if int(d * .92) % 3 == 0 else 0) + (.10 if a > 0 else 0) - d * .006, .02, .98))
    return Canvas(S).each(f)


def rolled():
    """The end of a roll of turf: grass, soil, roots, and round again."""
    n = Noise("rold", S, 3)
    soil = ramp("#2a1a12", "#3e281a", "#553826", "#6e4c32")

    def f(x, y):
        dx, dy = x - 15.5, y - 15.5
        d, a = math.hypot(dx, dy), (math.atan2(dy, dx) / (2 * math.pi)) % 1
        if d > 15.8:
            return None
        k = (d / 4.0 - a) % 1
        if k > .74:
            return "#7cbc4a" if n(x, y) > .5 else "#479239"
        if k < .14:
            return "#120c08"
        if n(x * 3, y * 3) > .70:
            return COPPER[4] if n(y, x) > .55 else "#c8b48a"
        return pick(soil, clamp(.5 + (n(x, y) - .5) * .8, .02, .98))
    c = Canvas(S)
    for x in range(S):
        for y in range(S):
            v = f(x, y)
            if v:
                c.set(x, y, v)
    return c


def flora():
    sheet = Canvas(S * 8, S * 8)
    for k, fn in list(enumerate(SWATCHES)) + sorted(LATER.items()):
        sheet.paste(fn(), k % 8 * S, k // 8 * S)
    for k, fn in STREET.items():
        sheet.paste(fn(), k % 8 * S, k // 8 * S)
    save(sheet.image(), "living", "flora.png")


ALL = {'terraces': terraces, 'flora': flora}
