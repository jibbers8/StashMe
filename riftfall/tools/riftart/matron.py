"""Matron. The nursery had one nurse to every cot, and then one nurse to every ward, and then it had her: a round cot that wears its bars
for a skirt, an incubator where a lap would be, a mobile for a halo, and as many arms as there were children. What is growing in
the incubator is whoever has come to see her. The game puts them in there, and on her screen, out of their own skins.

Drawn like the bosses in bosses.py: twice the size of an enemy, so a texel is a pixel of a block. One unit is an eighth of a block.
The game moves parts by name, in client/render/Matron.java and MatronProps.java. Rename a part here and there together.
"""
import math

import numpy as np

from . import sculpt
from .bosses import enamel, glow, hide, metal
from .common import ramp
from .mobs import SIDES, build
from .sculpt import ramp_pick
from .stuff import art, dark, draw, lay, text
from .swan import apart, loft, oval, top

PI = math.pi
MODELS = {}
ENAMEL = ramp("#5c5a56", "#98958a", "#c6c2b2", "#e2dece", "#f4f1e4", "#fffef6")
UNDER = ramp("#1b2022", "#2e3638", "#465052", "#647072")
MINT = ramp("#12312d", "#1f4d46", "#32705f", "#56977f", "#8fc2a4", "#c9e6cc")
CHROME = ramp("#1a1e22", "#363d44", "#5d666e", "#8f999f", "#c3cbcc", "#f3f7f2")
GLOVE = ramp("#5e1826", "#a02c3c", "#d84c58", "#f4767a", "#ffaaa2", "#ffdccf")
HAIR = ramp("#1c0f12", "#35191d", "#55272a", "#7b3b38", "#a2584c")
SCREEN = ramp("#040a0a", "#0a1614", "#11231f", "#1b362f")
LIVE = ramp("#1f6e58", "#46b48c", "#8df0bc", "#e2ffe8")
WARM = ramp("#6e1a10", "#b23c18", "#ea7830", "#ffb45a", "#ffe6a4", "#fffbe0")
GOLD = ramp("#5e3606", "#a5690c", "#e6a51c", "#ffd84e", "#fff5b0")
WOOL = ramp("#7d766c", "#a9a296", "#cfc9ba", "#ece7d8", "#fffcf0")
TRAM = ramp("#3a0a0c", "#701418", "#ae2424", "#dc4836", "#f58a66")
SKY = ramp("#101a38", "#1c2d5c", "#304a8a", "#5478b8", "#8fb2dc")


def model(f):
    def make():
        m = build(f)
        apart(m, top if f.__name__.endswith("_props") else lambda p: None)
        return m
    MODELS[f.__name__] = make
    return f


# ---------------------------------------------------------------- what she is made of

def china(chip=.1):
    """Boiled every night since the place opened. Whiter than anything else down here, and worn only where hands go."""
    def f(s):
        v = s.shade(.7) + .24 + (s.noise(7) - .5) * .12 + (s.speck(.5, 3) - .5) * .04
        c = ramp_pick(ENAMEL, v)
        off = s.noise(3.4, 21) * .75 + s.noise(1.2, 22) * .25 + np.clip(.8 - s.edge, 0, 1) * .3
        return lay(c, off > 1.08 - chip * .5, ramp_pick(UNDER, v))
    return draw(f)


SHELL, WORN = china(), china(.3)
RAIL = metal(CHROME, 0, 1.2, .22)
RUBBER = hide(ramp("#0c0e10", "#1a1f22", "#2c3337", "#434d52"), 0)


def cloth(r=MINT, pleat=2.4, hem=0.):
    """Starched. It was cut out of the same sheet as the walls, and it is as hard."""
    def f(s):
        u = s.x % pleat / pleat
        v = s.shade(.4) + .06 + np.where(u < .28, -.16, np.where(u > .8, .12, 0)) + (s.noise(5) - .5) * .14 + (s.speck(.5, 3) - .5) * .05
        c = ramp_pick(r, v)
        if hem:
            c = lay(c, (s.h - s.y < hem) & (s.h - s.y > hem - .6), ramp_pick(ENAMEL, v + .2))
        return c
    return draw(f)


def glove():
    """Pink rubber, puffed, with a shine on it."""
    def f(s):
        v = s.shade(.55) + .36 + (s.noise(3.5) - .5) * .16
        c = ramp_pick(GLOVE, v)
        return lay(c, (s.noise(2.4, 5) > .70) & (s.edge > .5), ramp_pick(GLOVE, v + .28))
    return draw(f)


def jelly():
    """Lit from behind, and never quite clear. There are veins in it, which go somewhere."""
    def f(s):
        v = .50 + (s.noise(6, 3) - .5) * .5 + (s.noise(2, 4) - .5) * .16
        k = s.cracks(5, 7)
        c = ramp_pick(WARM, v)
        c = lay(c, k < .06, ramp_pick(WARM, v - .24))
        return c, None, np.ones(v.shape, bool)
    return draw(f, flat=True, lamp=.006)


def pane():
    """Glass, which is only the light on it."""
    def f(s):
        slant = (s.x * .9 + s.y * .7) % 13
        a = (slant < 1.6) & (s.noise(5, 2) > .34) | (slant > 3) & (slant < 3.6) & (s.noise(4, 5) > .5)
        return ramp_pick(ENAMEL, .85 + s.speck(.5, 3) * .14), a, None
    return draw(f, solid=False, flat=True)


def nothing():
    """For things that are only the picture drawn on them."""
    def f(s):
        return ramp_pick(SCREEN, s.noise(3)), np.zeros(s.x.shape, bool), None
    return draw(f, solid=False, flat=True)


def tube():
    """The picture tube, before there is anything on it: rows, and a paler patch where the last face has burnt in."""
    def f(s):
        d = np.hypot(s.x / s.w - .5, s.y / s.h - .5)
        v = .26 + (np.floor(s.y * 1).astype(int) % 2) * .16 + np.clip(.45 - d, 0, 1) * .9 + (s.speck(.5, 3) - .5) * .12
        return ramp_pick(SCREEN, v), None, None
    return draw(f, flat=True)


def quilt():
    """Squares of everybody's old things."""
    kinds = [MINT, GLOVE, ENAMEL, GOLD, SKY, WOOL]

    def f(s):
        q = 3.
        i, j = np.floor(s.x / q).astype(int), np.floor(s.y / q).astype(int)
        u, w = s.x % q, s.y % q
        pick = (sculpt._hash(i, j, i * 0 + s.seed % 31, 3) * len(kinds)).astype(int) % len(kinds)
        v = s.shade(.4) + .02 + .2 * np.minimum(np.minimum(u, q - u), np.minimum(w, q - w)) / q + (s.speck(.5, 3) - .5) * .12
        c = ramp_pick(kinds[0], v)
        for k in range(1, len(kinds)):
            c = lay(c, pick == k, ramp_pick(kinds[k], v))
        spot = (pick % 2 == 0) & ((np.floor(s.x * 2) + np.floor(s.y * 2)) % 3 == 0)
        c = lay(c, spot, ramp_pick(ENAMEL, v + .1))
        return lay(c, (u < .5) | (w < .5), ramp_pick(ENAMEL, v - .12))
    return draw(f)


GLOVED, JELLY, PANE, QUILT = glove(), jelly(), pane(), quilt()


# ---------------------------------------------------------------- the cot

def round_(a, r):
    return math.sin(a) * r, math.cos(a) * r


BAR, FLARE, RAILS = 15, .16, 11.6


def cot(m):
    c = m.part("cage", (0, 19, 0))
    for k in range(16):
        a = (k + .5) * PI / 8
        x, z = round_(a, RAILS)
        c.box(SHELL if k % 2 else enamel(MINT, .2, ENAMEL), (x, 0, z), (4.9, 1.9, 1.9), rot=(0, a, 0), axis=0)
    # Over the rail and up to the waist: what would be a skirt, if it covered anything.
    ring = lambda y, r, n=16: [(x, y, z) for x, z in (round_((i + .5) * 2 * PI / n, r + (.5 if i % 2 else -.3)) for i in range(n))]
    loft(c, cloth(MINT, 1.6, 1.6), [ring(5.6, 5), ring(4.2, 7.8), ring(1, 12.4), ring(-1.6, 13)], axis=1)
    loft(c, dark(), [ring(-.4, 11), ring(-.5, 4)])
    # The apron, in front.
    apron = lambda y, r: [(x, y, -z) for x, z in (round_(a, r) for a in (-.62, -.31, 0, .31, .62))]
    pts = [apron(5.8, 5.9), apron(4.2, 8.8), apron(1, 13.5), apron(-1.2, 13.9)]
    for a, b in zip(pts, pts[1:]):
        for i in range(4):
            c.face(enamel(ENAMEL, .06, UNDER), [(x, -y, z) for x, y, z in (a[i], a[i + 1], b[i + 1], b[i])], "n", 1)
    for i in range(4):
        # Scalloped along the bottom.
        x, z = round_(-.465 + i * .31, 13.9)
        c.box(SHELL, (x, -1.8, -z), (4.1, 1.8, .5), rot=(0, .465 - i * .31, 0), foot=(.55, 1), axis=0)
    for k in range(8):
        a = (k + .5) * PI / 4
        x, z = round_(a, RAILS)
        leg = c.part("leg%d" % k, (x, 0, z), (FLARE, a, 0))
        leg.lathe(RAIL, (0, 0, 0), [(1.6, 1.5), (-1.6, 1.5)], n=6, caps="ud", rot=(0, 0, PI / 2))
        for s in (-1, 1):
            leg.box(SHELL, (s * 3.1, -BAR / 2., 0), (1.2, BAR, 1.2), axis=1)
        # The middle bar of each is hollow, and has two more inside it.
        leg.lathe(SHELL, (0, 0, 0), [(-1, 1.5), (-BAR + 1.4, 1.5)], n=6)
        leg.box(enamel(MINT, .2, ENAMEL), (0, -BAR * .45, 0), (3.6, 2.2, 3.6))
        leg.box(SHELL, (0, -BAR, 0), (9.6, 1.8, 1.8), axis=0)
        shin = leg.part("shin%d" % k, (0, -BAR, 0))
        s0 = shin.part("stilt%d" % k, (0, 0, 0))
        s0.box(RAIL, (0, BAR / 2. - .8, 0), (2.4, BAR - 1.6, 2.4), axis=1)
        s0.box(enamel(MINT, .2, ENAMEL), (0, .6, 0), (2.9, 1.6, 2.9))
        s1 = s0.part("stile%d" % k, (0, 0, 0))
        s1.box(RAIL, (0, BAR / 2. - .8, 0), (1.7, BAR - 1.6, 1.7), axis=1)
        f = s1.part("castor%d" % k, (0, -.4, 0))
        f.box(RAIL, (0, -.9, 0), (2, 1.6, 1.6), foot=(1, .6))
        f.lathe(RUBBER, (0, -2.3, .5), [(.7, 1.5), (-.7, 1.5)], n=8, caps="ud", rot=(0, 0, PI / 2))
        f.box(enamel(MINT, 0, ENAMEL), (0, -2.3, .5), (1.8, 1, 1))
    return c


EGG = [(8.4, 3), (6.8, 6.2), (3, 8.8), (-1.4, 9.2), (-5.2, 7.6), (-7.6, 4)]


def incubator(c):
    """Where a lap would be. The back of it is a warm wall, and the front is five panes."""
    e = c.part("egg", (0, -7.6, 0))
    n = 10
    behind = lambda band, i: 2 <= i <= 6
    # turn puts a corner of it dead behind, and side i is from there round by her right.
    front = lambda band, i: not in_front(i, n)
    e.lathe(WORN, (0, 0, 0), EGG, n=n, turn=0, gap=lambda b, i: in_front(i, n))
    e.lathe(JELLY, (0, 0, 0), [(y * .93, r * .90) for y, r in EGG], n=n, turn=0, gap=lambda b, i: in_front(i, n))
    e.lathe(PANE, (0, 0, 0), EGG, n=n, turn=0, gap=lambda b, i: not in_front(i, n))
    for i in range(n):
        if not in_front(i, n) and not in_front(i - 1, n):
            continue
        a = 2 * PI * i / n
        k = 1.03 / math.cos(PI / n)
        # Same corners as the lathe.
        e.rope(SHELL, [(-math.sin(a) * r * k, y, -math.cos(a) * r * k) for y, r in EGG], .5)
    e.lathe(SHELL, (0, 0, 0), [(-4.6, 8.4), (-5.8, 7.7)], n=n, turn=0, caps="")
    e.lathe(enamel(MINT, .2, ENAMEL), (0, 0, 0), [(10, 3.6), (8, 3.6), (7.4, 4.6)], n=8, caps="ud")
    e.lathe(enamel(MINT, .2, ENAMEL), (0, 0, 0), [(-7, 4.8), (-8.6, 3.4), (-9.4, 1.4)], n=8, caps="d")
    e.lathe(glow(WARM, .02, .5), (0, 0, 0), [(-7, 3.4), (-6.6, 3.4)], n=8, caps="u")
    # A latch, and how it is getting on.
    e.box(RAIL, (0, -5.2, -8.4), (3, 2.2, 1))
    e.box(glow(LIVE, .02, .5), (0, -5.2, -9), (1.6, .8, .3), skip="s")
    for s in (-1, 1):
        e.rope(hide(HAIR, 0), [(s * 3, 9, 3), (s * 7, 8, 4), (s * 9, 2, 3.4), (s * 6.4, -5.6, 3)], .9, .8)
        e.rope(hide(GLOVE, 0), [(s * 2, 9.4, 3.8), (s * 5, 9, 6.6), (s * 5.4, 1, 8), (s * 3, -7, 5)], .8, .8)
    c.model.anchor("you", e, (0, -.6, -.6), 1)


def in_front(i, n):
    # The lathe starts its sides at the front, so the ones nearest nothing are it.
    return min(i, n - 1 - i) < 2 or i in (2, n - 3)


# ---------------------------------------------------------------- herself

UPPER, LOWER = 12, 12
SHOULDERS = [(7.6, 14, -.6), (8.6, 10.6, -1.4), (7.8, 7, -1.2), (6.4, 15, 3), (7.2, 9.4, 3.4)]


def arm(p, s, n, i):
    """Shoulder, elbow, and a forearm with three more forearms in it. Built hanging straight down."""
    x, y, z = SHOULDERS[i]
    big = 1 if i < 3 else .86
    a = p.part("arm%s%d" % (n, i), (s * x, y, z))
    a.lathe(cloth(MINT, 1.5), (0, 0, 0), [(3.2, 1.4), (2.4, 3.2), (0, 4.1), (-2.4, 3.7), (-3.8, 2.4)], n=8, caps="u", sx=big, sz=big)
    a.lathe(SHELL, (0, 0, 0), [(-3.4, 2.7 * big), (-4.6, 2.7 * big)], n=8, caps="ud")
    a.lathe(SHELL, (0, 0, 0), [(-4.4, 1.7 * big), (-UPPER + 1.6, 1.4 * big)], n=8)
    a.box(glow(LIVE, .003, .45), (0, -7.4, -1.55 * big), (.8, 3, .5), axis=1)
    f = a.part("fore%s%d" % (n, i), (0, -UPPER, 0))
    f.lathe(enamel(MINT, .2, ENAMEL), (0, 0, 0), [(1.7, 1.9 * big), (-1.7, 1.9 * big)], n=8, caps="ud", rot=(0, 0, PI / 2))
    f.lathe(SHELL, (0, 0, 0), [(-1.2, 1.2 * big), (-3, 1.9 * big), (-LOWER + .8, 1.6 * big)], n=8, caps="d")
    f.lathe(enamel(MINT, .2, ENAMEL), (0, 0, 0), [(-LOWER + 2.2, 1.95 * big), (-LOWER + .6, 1.95 * big)], n=8, caps="ud")
    g = f.part("slide%s%d" % (n, i), (0, 0, 0))
    g.box(RAIL, (0, -LOWER / 2. - .2, 0), (1.8, LOWER - 1, 1.8), axis=1)
    m = g.part("mid%s%d" % (n, i), (0, 0, 0))
    m.box(RAIL, (0, -LOWER / 2. - .3, 0), (1.4, LOWER - .9, 1.4), axis=1)
    h = m.part("reach%s%d" % (n, i), (0, 0, 0))
    h.box(RAIL, (0, -LOWER / 2. - .4, 0), (1.1, LOWER - .8, 1.1), axis=1)
    hand(h, s, "%s%d" % (n, i), big)
    return a


def hand(p, s, n, b):
    """Rubber gloves with too much in them. Fingers down, palm to the front."""
    h = p.part("hand" + n, (0, -LOWER, 0))
    h.lathe(SHELL, (0, 0, 0), [(1, 1.8 * b), (-.6, 2.3 * b)], n=8, caps="ud")
    h.lathe(GLOVED, (0, 0, 0), [(-.4, 1.7 * b), (-1.4, 2 * b)], n=8)
    h.box(GLOVED, (0, -3.4 * b, 0), (5 * b, 4.4 * b, 2.8 * b), top=(.75, .8), foot=(1, .85), axis=1)
    # A pad to be patted with.
    h.box(glow(WARM, .006, .4), (0, -3.6 * b, -1.5 * b), (2.4 * b, 2.2 * b, .4), skip="s")
    f = h.part("fingers" + n, (0, -5.4 * b, 0))
    for i in range(3):
        long = (4.2, 5, 4.4)[i] * b
        f.box(GLOVED, ((i - 1) * 1.75 * b, -long * .3, 0), (1.6 * b, long * .6, 2 * b), axis=1)
        f.box(GLOVED, ((i - 1) * 1.8 * b, -long * .8, -.5 * b), (1.5 * b, long * .5, 1.8 * b), rot=(-.3, 0, 0), foot=(.6, .6), axis=1)
    t = h.part("thumb" + n, (-s * 2.4 * b, -2.8 * b, 0), (0, 0, s * .55))
    t.box(GLOVED, (0, -1.8 * b, -.2), (1.7 * b, 3.8 * b, 1.9 * b), foot=(.7, .7), axis=1)
    return h


FACES = {
    # How she looks at a child, which is the same however the child looks.
    "calm": ["................", "................", "...gg......gg...", "..gwwg....gwwg..", "..gwwg....gwwg..", "..gwwg....gwwg..", "...gg......gg...", ".pp..........pp.", ".pp..g....g..pp.", "......gggg......", "................", "................"],
    "shut": ["................", "................", "................", "................", "..g..g....g..g..", "..gggg....gggg..", "...gg......gg...", ".pp..........pp.", ".pp..g....g..pp.", "......gggg......", "................", "................"],
    "look": ["................", "..gggg....gggg..", ".gwwwwg..gwwwwg.", ".gwkkwg..gwkkwg.", ".gwkkwg..gwkkwg.", ".gwwwwg..gwwwwg.", "..gggg....gggg..", ".pp..........pp.", "......gggg......", "......gkkg......", "......gggg......", "................"],
    "cross": ["................", ".gg..........gg.", "..ggg......ggg..", "....gg....gg....", "...gwg....gwg...", "...gwwg..gwwg...", "...ggg....ggg...", "................", ".....gggggg.....", "....g......g....", "................", "................"],
    "lost": ["................", "..g..g....g..g..", "...gg......gg...", "...gg......gg...", "..g..g....g..g..", "................", "................", "................", "....gg...gg.....", "...g..g.g..g....", ".......g....g...", "................"],
}


def double(rows):
    """Four pixels to each dot, less the empty margin."""
    return ["".join(ch * 2 for ch in row[1:15]) for row in rows[:11] for _ in range(2)]


def head(p):
    n = p.part("neck", (0, 17.4, 0))
    for i in range(3):
        n.lathe(SHELL if i % 2 else enamel(MINT, .1, ENAMEL), (0, i * 1.3, 0), [(1, 2.4), (-.1, 2.8)], n=8, caps="ud")
    h = n.part("head", (0, 3.6, 0))
    # A set, of the sort there was one of in every room.
    loft(h, SHELL, [oval(-7, 6.4, 7.9, 6.4, 6.4, 12, .5), oval(-5.4, 6.4, 8.6, 7, 7, 12, .5), oval(1.6, 6.6, 8, 6.6, 6.4, 12, .6), oval(6.6, 6.8, 4.8, 4.2, 4, 12, .8)], caps="b")
    loft(h, enamel(MINT, .1, ENAMEL), [oval(-7, 6.4, 7.9, 6.4, 6.4, 12, .5), oval(-6.7, 6.4, 7, 5.5, 5.5, 12, .5)])
    h.box(tube(), (0, 6.4, -6.6), (14.2, 11.2, .6), skip="s")
    p.model.anchor("screen", h, (0, 6.4, -7.15), 1)
    for name, rows in FACES.items():
        q = h.part("face_" + name, (0, 6.4, -7.05))
        q.box(nothing(), (0, 0, 0), (14, 11, 0), skip="s", ink=art(double(rows), {"g": "#8df0bc", "w": "#eafff0", "k": "#0a1614", "p": "#ff8f8a"}, glow="gwp"))
    # Her hair is every wire she ever pulled out, and it is pinned up.
    lock = hide(HAIR, 0, long=5, bright=.08)
    for s in (-1, 1):
        h.lathe(lock, (s * 8.4, 6.4, 1), [(1.4, 1.6), (1.4, 4), (-1.2, 4.2), (-1.2, 1.6)], n=8, caps="ud", rot=(0, 0, s * PI / 2))
        h.lathe(glow(LIVE, .01, .5), (s * 9.9, 6.4, 1), [(.3, 1.4), (-.3, 1.4)], n=6, caps="ud", rot=(0, 0, s * PI / 2))
        for i in range(3):
            h.rope(lock if i % 2 else hide(GLOVE, 0), [(s * 7.8, 3 - i * .4, 2 + i), (s * (8 - i), -1.4, 4 + i * .7), (s * (5 - i), -5 - i, 6 + i)], .8, .7)
    h.lathe(lock, (0, 8, 8), [(2.6, 1.6), (1.6, 3.6), (-1.6, 3.8), (-3, 1.4)], n=8, caps="ud", rot=(PI / 2 - .3, 0, 0))
    h.box(lock, (0, 12.8, -1.6), (13.6, 2, 8), top=(.8, .8))
    # The cap, folded the way they all were.
    k = h.part("cap", (0, 13, -2.8), (-.12, 0, 0))
    k.box(SHELL, (0, 1.2, 0), (11.4, 2.8, 5), top=(1.06, 1))
    for s in (-1, 1):
        k.box(SHELL, (s * 4, 4.4, .6), (6.2, 5, 1.6), rot=(-.10, s * .24, s * -.42), top=(.42, .8), lean=(s * 1.4, 0), axis=0)
    k.box(SHELL, (0, 4, -1.2), (6, 4.4, 1.4), top=(.55, .8), axis=0)
    k.box(enamel(MINT, 0, ENAMEL), (0, 1, -2.7), (11.6, .9, .4), axis=0)
    k.box(glow(LIVE, .012, .55), (0, 4, -2.1), (1.2, 3, .4), skip="s", axis=1)
    k.box(glow(LIVE, .012, .55), (.0, 4.2, -2.1), (3, 1.2, .4), skip="s", axis=0)
    return h


def herself(c):
    w = c.part("waist", (0, 5.2, 0))
    ring = [(18, 2.6), (17, 5), (15, 7.4), (11.6, 8.4), (8, 7.8), (4, 6), (1, 5), (-.6, 5.2)]
    w.lathe(cloth(MINT, 2.2), (0, 0, 0), ring, n=12, sz=.78, caps="u")
    # Collar, belt, bib.
    w.lathe(SHELL, (0, 0, 0), [(18.6, 3), (17.4, 5.2), (16.2, 6)], n=12, sz=.86)
    w.lathe(SHELL, (0, 0, 0), [(2.2, 5.8), (.4, 5.7)], n=12, sz=.84, caps="ud")
    w.box(metal(GOLD, 0, 1.2, .2), (0, 1.3, -5), (2.8, 2.4, .8))
    for y, wide, z, tip in ((13, 9, -6.5, .06), (9.2, 8.4, -6.7, -.08), (5.4, 6.8, -5.8, -.26)):
        w.box(SHELL, (0, y, z), (wide, 4.1, 1), rot=(tip, 0, 0), foot=(.92, 1))
    for i in range(3):
        w.box(metal(GOLD, 0, 1.2, .2), (0, 13.6 - i * 3.6, -7.3), (.9, .9, .5))
    # A watch, upside down so that she can read it, and her name, or as much of it as she needs.
    w.box(metal(CHROME, 0, 1.2, .2), (-2.9, 11.6, -7.5), (.5, 2, .4))
    w.lathe(glow(ramp("#a8b8a4", "#dfead2", "#ffffff"), .004, .4), (-2.9, 9.6, -7.5), [(.4, 1.3), (-.3, 1.4)], n=8, caps="u", rot=(PI / 2, 0, 0))
    w.box(enamel(ENAMEL, 0, UNDER), (2.6, 11.4, -7.4), (3.6, 1.8, .4), ink=text("M", (2, 0), "n", "#1f4d46"))
    # The bow, behind, and what goes from there down into the cot.
    for s in (-1, 1):
        w.box(SHELL, (s * 4, 2.4, 6.6), (6.4, 4.6, 1.4), rot=(0, s * -.3, s * .22), top=(1, 1), foot=(1, .8), axis=0)
        w.box(SHELL, (s * 2.4, -3.6, 7), (2.8, 9, .8), rot=(.12, 0, s * .16), axis=1)
        w.rope(hide(GLOVE, 0), [(s * 1.6, 13, 6), (s * 3, 10, 8.4), (s * 2, 5, 8.6), (s * 1.2, -1, 6)], 1, .8)
        w.rope(hide(HAIR, 0), [(s * 3.4, 14, 5.4), (s * 5.6, 9, 7.6), (s * 4.6, 3, 7), (s * 3, -2, 5)], .8, .8)
    w.box(SHELL, (0, 2.4, 7), (3, 3.2, 2.4))
    for s, n in SIDES:
        for i in range(5):
            arm(w, s, n, i)
    head(w)
    mobile(w)
    return w


# ---------------------------------------------------------------- the mobile

BOOM = 26


def toy(p, kind):
    """Everything hangs from its own top, at the origin."""
    fluff = hide(WOOL, 0, long=1.4, bright=.12)
    if kind == "moon":
        lit = glow(GOLD, .02, .5)
        for i in range(7):
            a = -1.9 + i * 3.8 / 6
            r = (1.1, 1.9, 2.5, 2.8, 2.5, 1.9, 1.1)[i]
            p.box(lit, (-math.cos(a) * 3.2 + 1, -4 - math.sin(a) * 3.4, 0), (r, 2.4, 1.6), rot=(0, 0, a), axis=1)
    elif kind == "star":
        for i in range(5):
            a = i * 2 * PI / 5
            p.box(glow(GOLD, .02, .55), (math.sin(a) * 1.9, -3.8 + math.cos(a) * 1.9, 0), (2.5, 3.6, 1.7), rot=(0, 0, a), top=(.2, .6), axis=1)
    elif kind == "lamb":
        for i, (x, y, z, r) in enumerate(((0, -3.2, 0, 4.4), (0, -3, 2, 3.8), (0, -2.8, -1.8, 3.8))):
            p.box(fluff, (x, y, z), (r, r, r * .8), rot=(0, 0, .3 * i))
        p.box(hide(HAIR, 0), (0, -2.6, -4.4), (2, 2.6, 2.2), foot=(.7, .7))
        p.box(fluff, (0, -1.2, -4), (2.4, 1.2, 2.2))
        for x in (-1, 1):
            p.box(hide(HAIR, 0), (x * 1.6, -1.9, -4), (1.6, .8, 1), rot=(0, 0, x * -.4))
            for z in (-1.8, 1.8):
                p.box(hide(HAIR, 0), (x * 1.1, -6, z), (1, 2.6, 1))
    elif kind == "tram":
        p.box(enamel(TRAM, .15, ENAMEL), (0, -4.2, 0), (4, 3, 8.4), axis=2)
        p.box(SHELL, (0, -2, 0), (4.2, 1, 8.6), top=(.8, .9), axis=2)
        for x in (-1, 1):
            p.box(glow(WARM, .01, .5), (x * 2, -3.4, 0), (.4, 1.4, 6.8), axis=2)
        for z in (-2.6, 2.6):
            p.box(RUBBER, (0, -6, z), (4.2, 1.6, 1.6))
        p.box(glow(WARM, .01, .6), (0, -4.6, -4.3), (1, 1, .3))
    elif kind == "swan":
        loft(p, SHELL, [oval(-3.4, -4.4, 1.2, 1, 1.4, 8), oval(0, -4.6, 2.4, 1.6, 1.8, 8), oval(4.4, -3.6, .7, .8, .6, 8)], caps="ab")
        p.rope(SHELL, [(0, -4, -2.8), (0, -2, -4), (0, -.4, -3.2), (0, -.2, -4.6)], .8, .8)
        p.box(enamel(ramp("#7a1c08", "#bf3a0e", "#ea6a1c", "#fb9c3c"), 0), (0, -.5, -5.8), (.9, .9, 1.6))
    else:
        for s in (-1, 1):
            p.box(glow(GLOVE, .012, .45), (s * 1.3, -3.4, 0), (2.9, 4.6, 1.9), rot=(0, 0, s * .72), top=(.8, .7), axis=1)
        p.box(glow(GLOVE, .012, .45), (0, -4.2, 0), (2.4, 2.4, 1.8), rot=(0, 0, PI / 4))


TOYS = (("star", "lamb", "moon"), ("tram", "star", "heart"), ("moon", "swan", "star"), ("lamb", "heart", "tram"))


def mobile(w):
    # Up her back and over, like a drip stand.
    w.rope(RAIL, [(0, 8, 7), (0, 22, 10.6), (0, 34, 10), (0, 42.4, 6), (0, 44, 0)], .9)
    m = w.part("mobile", (0, 44, 0))
    m.lathe(SHELL, (0, 0, 0), [(2.6, .8), (1.8, 2.6), (-.8, 3.4), (-1.8, 2.2)], n=8, caps="ud")
    m.lathe(glow(WARM, .03, .55), (0, 0, 0), [(-1.8, 2), (-3, 1.4)], n=8, caps="d")
    for k in range(4):
        a = k * PI / 2 + PI / 4
        b = m.part("boom%d" % k, (0, .2, 0), (0, a, 0))
        rods = [b, b.part("booma%d" % k, (0, 0, 0))]
        rods.append(rods[1].part("boomb%d" % k, (0, 0, 0)))
        for i, r in enumerate(rods):
            t = (1.6, 1.1, .7)[i]
            mat = (enamel(MINT, .15, ENAMEL), SHELL, RAIL)[i]
            r.box(mat, (0, 0, 2 + BOOM / 2.), (t, t, BOOM), axis=2)
            at = 2 + (BOOM - .6, 17, 9)[i]
            r.box(enamel(GLOVE, 0, ENAMEL), (0, 0, at), (2.2, 2.2, 2.2))
            s = r.part("swing%d%d" % (k, i), (0, -.8, at))
            s.part("cord%d%d" % (k, i), (0, 0, 0)).box(hide(ENAMEL, 0), (0, -4, 0), (.5, 8, .5), axis=1)
            toy(s.part("toy%d%d" % (k, i), (0, -8, 0), (0, PI + .3 * i, 0)), TOYS[k][i])
    return m


@model
def matron(m):
    m.fire = (255, 190, 120)
    c = cot(m)
    incubator(c)
    herself(c)


# ---------------------------------------------------------------- what she puts on the floor

@model
def matron_props(m):
    """Every piece stands on the floor at the origin and is drawn by itself, by client/render/MatronProps."""
    m.fire = (255, 190, 120)
    at = (0, 0, 0)
    # For being good. It is stuck down.
    s = m.part("star", at)
    for i in range(5):
        a = i * 2 * PI / 5
        s.box(glow(GOLD, .02, .5), (math.sin(a) * 3.4, .5, math.cos(a) * 3.4), (4.4, 6.4, 1), rot=(PI / 2, a, 0), top=(.12, .6), axis=1)
    s.lathe(glow(GOLD, .02, .7), at, [(1.3, 2.4), (.2, 2.6)], n=5, caps="u")
    # One turn of the blanket, hinged along its near edge, with whatever she uses for wadding.
    q = m.part("fold", at)
    for z in range(2):
        q.box(QUILT, (0, 1, 3 + z * 6), (12.2, 2.2, 6.2), top=(.96, .86), axis=0)
    q.box(SHELL, (0, 1.3, 12.6), (12.2, 2.4, 1.4), axis=0)
    # Where another one comes out of the floor.
    p = m.part("pod", at)
    for i in range(8):
        a = i * PI / 4
        p.box(SHELL if i % 2 else enamel(MINT, .1, ENAMEL), (math.sin(a) * 5.4, .9, math.cos(a) * 5.4), (4.8, 1.8, 1.6), rot=(0, a, 0), axis=0)
    p.lathe(JELLY, at, [(1.2, 5), (.2, 5)], n=8, caps="u")
    # A label, for its wrist.
    t = m.part("tag", at)
    t.box(enamel(ENAMEL, 0), (0, 2, 0), (4, 2.6, .4), ink=art(["........", ".gg.g.g.", "........", ".g.ggg.."], {"g": "#1f4d46"}))


def write():
    for name in MODELS:
        sculpt.export(MODELS[name]())
