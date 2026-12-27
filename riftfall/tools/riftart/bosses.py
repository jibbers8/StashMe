"""The three who run the city, what they throw, and the loudspeakers. Made the same way as the enemies in mobs.py.

The bosses are drawn at twice the size of everything else (see client/render/BossModel), so a texel here is as big as a pixel of a
block. That is what makes something eight blocks tall look as though it was built, and not blown up. One unit is an eighth of a block.

The game moves parts by name, in client/render/Bosses.java and BossProps.java. Rename a part here and there together.
"""
import math

import numpy as np

from . import sculpt
from .common import IRON, OAK, ramp, rgb
from .mobs import SIDES, build
from .sculpt import _hash, noise, ramp_pick
from .stuff import dark, draw, lay, lit, wood

PI = math.pi
MODELS = {}
STEEL = ramp("#0e1214", "#1e2629", "#354044", "#52605f", "#77857f", "#a3aea3", "#d3d9c9")
CAST = ramp("#0a0b0c", "#141617", "#212526", "#32393a", "#4a5351", "#687370")
RUST = ramp("#1a0d08", "#341a0f", "#5a2e18", "#824a25", "#a86d3b")
CREAM = ramp("#2b2a20", "#4f4b3a", "#7c7459", "#a99f7c", "#d0c69f", "#ece4c2")
LEAF = ramp("#0e1d18", "#17321f", "#265027", "#3f7431", "#669c3e", "#97c250", "#cfe37c")
PITH = ramp("#24321b", "#46592a", "#74883c", "#a5b45a", "#d2d88a", "#f1f0c0")
GULLET = ramp("#22060f", "#450c1a", "#741626", "#a82432", "#d64546", "#f07d68", "#ffb99a")
WHITE = ramp("#3b4038", "#666b5c", "#959784", "#c0c0aa", "#e2e0cb", "#f8f5e4")
COPPER = ramp("#1f100b", "#421f12", "#74381c", "#a85a2c", "#d3874a", "#f0b87a")
FIRE = ramp("#5a1206", "#a82c0a", "#e8641a", "#f9a632", "#ffe07a", "#fffbe0")
BARK = ramp("#15130f", "#231f18", "#352e23", "#4b4030", "#655741", "#83735a")


def model(f):
    def make():
        m = build(f)
        m.trace = sculpt.trace_all
        return m
    MODELS[f.__name__] = make
    return f


# ---------------------------------------------------------------- what they are made of

def enamel(r, chip=.4, under=RUST, stripes=None, wear=.8):
    """Paint on iron. It comes off along the edges first. stripes is a second colour, laid on slantwise."""
    def f(s):
        v = s.shade(wear) + .08 + (s.noise(7) - .5) * .20 + (s.speck(.5, 3) - .5) * .05
        c = ramp_pick(r, v)
        if stripes is not None:
            c = lay(c, np.floor((s.x + s.y) / 3).astype(int) % 2 == 0, ramp_pick(stripes, v))
        off = s.noise(3.4, 21) * .75 + s.noise(1.2, 22) * .25 + np.clip(.9 - s.edge, 0, 1) * .34 + (1 - s.ao) * .12
        c = lay(c, off > 1.06 - chip * .5, ramp_pick(under, v + .05))
        return lay(c, off > 1.16 - chip * .5, ramp_pick(CAST, v))
    return draw(f)


def metal(r=STEEL, rust=.2, wear=.9, shine=0.):
    """Bare. shine lays one hard bright line down it, the way a polished rod has one."""
    def f(s):
        v = s.shade(wear) + (s.noise(4) - .5) * .20 + (s.speck(.5, 3) - .5) * .07
        if shine:
            u = s.x / max(.01, s.w)
            v = v + shine * (np.abs(u - .3) < .14) - shine * .5 * (u > .78)
        c = ramp_pick(r, v)
        m = s.noise(3, 21) * .75 + s.speck(.5, 22) * .2 + (1 - s.ao) * .3
        return lay(c, m > 1.04 - rust, ramp_pick(RUST, v + .05))
    return draw(f)


def hide(r=LEAF, vein=.5, spots=None, ribs=0., long=9, bright=0.):
    """The outside of something green: fibres down it, a few veins, and blotches of another colour if there are any."""
    def f(s):
        v = s.shade(.35) + bright + (s.grain(long, .9) - .5) * .34 + (s.noise(4, 5) - .5) * .22
        if ribs:
            along = s.x if s.axis == 1 or abs(s.n[1]) > .7 and s.axis == 2 else s.y
            v = v + np.where(along % ribs < .5, -.16, np.where(along % ribs < 1, .08, 0))
        c = ramp_pick(r, v)
        k = s.cracks(6, 3)
        c = lay(c, (k < .05) & (s.noise(6, 6) > 1 - vein), ramp_pick(r, v + .20))
        if spots is not None:
            c = lay(c, s.noise(3, 31) > .70, ramp_pick(spots, v))
        return c
    return draw(f)


def flesh(r=GULLET, wet=.10, bright=.04):
    """The inside. Ridged across, and wet where the light catches it."""
    def f(s):
        q = (s.p[..., 2] if abs(s.n[1]) > .5 else s.p[..., 1]) + (s.noise(3, 9) - .5) * 1.6
        v = s.shade(.2) + bright + np.where(q % 2.5 < .7, -.15, .04) + (s.noise(4, 5) - .5) * .26
        c = ramp_pick(r, v)
        return lay(c, s.speck(.5, 8) > 1 - wet * .5, ramp_pick(r, v + .34))
    return draw(f)


def glow(r=FIRE, power=.02, low=.45, solid=False):
    return lit(r, power, low, solid)


def picture(rows, key, face="n", at=(0, 0), shine=""):
    """Pixels placed by hand on one face, one to a texel. What is in shine is lit."""
    def ink(s, c, a, e):
        if s.name != face:
            return c, a, e
        e = np.zeros(a.shape, bool) if e is None else e.copy()
        a = a.copy()
        for y, row in enumerate(rows):
            for x, ch in enumerate(row):
                yy, xx = at[1] + y, at[0] + x
                if ch in key and 0 <= yy < c.shape[0] and 0 <= xx < c.shape[1]:
                    c[yy, xx] = rgb(key[ch])
                    a[yy, xx] = True
                    e[yy, xx] = ch in shine
        return c, a, e
    return ink


def spiral(turns, r0, r1, n, plane="xy", at=(0, 0, 0), start=0., way=1):
    pts = []
    for i in range(n + 1):
        t = i / float(n)
        a, r = start + way * turns * 2 * PI * t, r0 + (r1 - r0) * t
        u, v = math.cos(a) * r, math.sin(a) * r
        pts.append((at[0] + u, at[1] + v, at[2]) if plane == "xy" else (at[0], at[1] + v, at[2] + u))
    return pts


# ---------------------------------------------------------------- the Head Chef

GREEN, INSIDE = hide(LEAF, spots=None), flesh()
RIM = hide(ramp("#3a0c14", "#6e1a22", "#a3323a", "#c9604a", "#e39a62", "#f4cf8c"), vein=0, long=2)
BLADE, HANDLE = metal(STEEL, .08, 1.2), wood(OAK, wear=.8)


def knife(p, at, rot, k=1., broad=1.):
    """Point up."""
    q = p.part(p.name + "_k%d" % len(p.model.parts), at, rot)
    q.box(BLADE, (0, 3.6 * k, 0), (1.5 * k * broad, 5.4 * k, .5), top=(.25, 1), lean=(-.4 * k, 0))
    q.box(HANDLE, (0, .2 * k, 0), (1.1 * k, 2 * k, .9))
    return q


def fork(p, at, rot, k=1.):
    q = p.part(p.name + "_k%d" % len(p.model.parts), at, rot)
    q.box(BLADE, (0, 1.2 * k, 0), (.7 * k, 3.4 * k, .6))
    q.box(BLADE, (0, 3 * k, 0), (2.5 * k, .8 * k, .6))
    for i in (-1, 0, 1):
        q.box(BLADE, (i * .95 * k, 4.8 * k, 0), (.55 * k, 3.4 * k, .55))
    return q


def lobe(p, s, k=1., cutlery=True, long=1.):
    """Half a flytrap, hinged at the origin and reaching along -z. s is 1 for the upper half and -1 for the lower.
    What it has for teeth began as the hairs a flytrap has and has ended as whatever was in the drawer."""
    rows = [(1, -3, 13), (-3, -7, 20), (-7, -17, 24), (-17, -21, 20), (-21, -24, 13)]
    for z0, z1, w in rows:
        z0, z1, w = z0 * k * long, z1 * k * long, w * k
        p.box(GREEN, (0, s * 2.2 * k, (z0 + z1) / 2), (w, 3 * k, abs(z1 - z0) + .02), axis=2)
        p.box(INSIDE, (0, s * .55 * k, (z0 + z1) / 2), (w - 2 * k, .6 * k, abs(z1 - z0) + .01), axis=2)
    # The swell of its back, in steps.
    p.box(GREEN, (0, s * 4.5 * k, -10.6 * k * long), (17 * k, 2.4 * k, 17 * k * long), axis=2)
    p.box(GREEN, (0, s * 6.2 * k, -10 * k * long), (10 * k, 1.8 * k, 11 * k * long), axis=2)
    # Ribs of copper, riveted on, that the leaf has grown over at the ends.
    for x in (-5.4, 5.4):
        p.box(metal(COPPER, .2), (x * k, s * 5.4 * k, -10 * k * long), (1.4 * k, 1.6 * k, 16 * k * long), axis=2)
    # A thick lip all the way round.
    edge = [(6.5, 0), (10, -4), (12, -8), (12, -12), (12, -16), (10, -20), (6.5, -23), (2.2, -24)]
    for x, z in edge:
        for d in (-1, 1):
            across = z < -21
            p.box(RIM, (d * x * k, s * .9 * k, z * k * long), ((4.6 if across else 1.8) * k, 2.4 * k, (1.8 if across else 4.4) * k), rot=(0, 0 if across else d * (.5 if x == 10 and z > -8 else -.5 if x == 10 else 0), 0), axis=0 if across else 2)
    n = 0
    for d in (-1, 1):
        for i, (x, z) in enumerate([(11.6, -6.5), (12.2, -10), (12.2, -13.6), (11.4, -17.4), (8.6, -21), (4.8, -24), (1.6, -24.6)]):
            n += 1
            out = (d * .42 if i < 4 else d * .22 if i == 4 else 0)
            fwd = .42 if i >= 4 else 0
            # Upper teeth point down, lower ones up: turned over about z, so that both lean outwards.
            rot = (-fwd if s < 0 else PI + fwd, 0, -out if s < 0 else out)
            at = (d * x * k, -s * .4 * k, z * k * long)
            if cutlery and (n + (s > 0)) % 3 != 0:
                (fork if n % 2 else knife)(p, at, rot, .95 * k)
            else:
                q = p.part(p.name + "_t%d" % len(p.model.parts), at, rot)
                q.box(hide(PITH, 0, bright=.12), (0, 3 * k, 0), (1.3 * k, 6.4 * k, 1.1 * k), top=(.3, .3))
    for i, (x, z) in enumerate(((-3.4, -8), (3, -10), (-.6, -14.4))):
        p.box(hide(PITH, 0, bright=.2), (x * k, -s * 1.1 * k, z * k * long), (.7 * k, 3 * k, .7 * k), top=(.5, .5), rot=(0, 0, x * .05))


def ram(p, r, high, green=True, rod=0., hose=1):
    """One length of a neck: a jack, painted once, in a sleeve of something that has grown up it. rod is how much of the bright part shows above."""
    p.lathe(metal(STEEL, 0, .6, shine=.3), (0, 0, 0), [(high + rod + 1, r * .56), (0, r * .56)], n=8)
    p.lathe(enamel(ramp("#241705", "#5a3c0a", "#9a6c12", "#d49c22", "#f2c64a", "#ffe894"), .55), (0, 0, 0), [(high, r * .86), (1, r * .86)], n=8, caps="u")
    for y in (high - .6, high * .5):
        p.lathe(metal(CAST, .3), (0, y, 0), [(.9, r * 1.02), (-.9, r * 1.02)], n=8, caps="ud")
    if green:
        # The sleeve has split where the jack has pushed through it.
        for i in range(5):
            a = i * 2 * PI / 5 + .3
            t = high * (.42 + .30 * (i * 7 % 5) / 5.)
            p.box(GREEN, (-math.sin(a) * r * .92, t / 2, -math.cos(a) * r * .92), (r * 1.12, t, r * .44), rot=(-.10, a, 0), top=(.25, .5), foot=(1.12, 1), axis=1)
        p.lathe(hide(LEAF, .2, bright=.05), (0, 0, 0), [(1.6, r * .9), (.6, r * 1.22), (-1.2, r * 1.22), (-2, r * .8)], n=8, caps="ud")
    for i in range(hose):
        d = 1 if i % 2 == 0 else -1
        p.rope(metal(ramp("#0c0b0c", "#1b181a", "#2f2a2b", "#4b4442"), 0, .3) if i % 2 == 0 else hide(LEAF, 0, bright=.1), [(d * r * .7, .4, r * .8), (d * r * 1.25, high * .4, r * 1.1), (d * r * 1.1, high * .8, r * .9), (d * r * .5, high + .4, r * .7)], .62)


@model
def gravewarden(m):
    """The Head Chef: a range that has been left on, and what has come up through the hob to run it. The heads are only his hands.
    The oven is him, and it does not open until somebody has upset him."""
    m.fire = (255, 120, 40)
    iron, trim, cream = metal(CAST, .25), metal(STEEL, .15, 1.2, .16), enamel(CREAM, .5)
    # He is served first.
    lid = m.part("cloche", (0, 0, 0))
    lid.lathe(metal(STEEL, .05, 1.1, .2), (0, 0, 0), [(39, 5), (37, 13), (32, 20), (24, 24.5), (12, 26), (0, 26)], n=12, caps="u", inside=metal(CAST, .1))
    lid.lathe(metal(HONEY, 0, 1.2), (0, 0, 0), [(3, 27.4), (0, 27.4)], n=12, caps="ud")
    lid.lathe(metal(HONEY, 0, 1.2), (0, 39, 0), [(6, 1.4), (5, 3.4), (2, 3.4), (1, 1.4), (0, 1.8)], n=8, caps="u")
    stove = m.part("stove", (0, 0, 1))
    # Carcass, left open in front.
    stove.box(iron, (0, 5, 1.6), (27, 3, 17))
    stove.box(iron, (0, 19, 0), (29, 2.4, 20))
    stove.box(iron, (0, 16.6, .6), (27, 3, 17.4))
    for s, _ in SIDES:
        stove.box(cream, (s * 12.4, 11, .8), (3, 11, 17.6))
        stove.box(trim, (s * 13.6, 10.6, -7.8), (1.6, 13, 1.6))
        stove.box(trim, (s * 14.8, 17, -10.4), (1.4, 1.4, 4))
    stove.box(iron, (0, 11, 8.2), (24, 11, 3))
    stove.box(trim, (0, 17, -12), (31, 1.4, 1.4))
    stove.box(cream, (0, 16.7, -8.6), (24, 2.8, .8))
    # The oven: a throat with shelves in it.
    maw = stove.part("maw", (0, 6, 0))
    maw.box(flesh(bright=-.02), (0, 5, 6), (22, 11, 1.4), skip="s")
    maw.box(flesh(), (0, -.2, -.6), (22, 1, 14), skip="d")
    maw.box(flesh(bright=.05), (0, 9.4, -.6), (22, 1, 14), skip="u")
    for s, _ in SIDES:
        maw.box(flesh(), (s * 10.8, 5, -.6), (1, 10, 14))
    maw.box(glow(FIRE, .05, .35), (0, 4.6, 5), (11, 6.4, .8), top=(.8, 1), foot=(.7, 1))
    for i in range(7):
        maw.box(BLADE, ((i - 3) * 3.1, 7.4, -6.4), (1.2, 4.4 - abs(i - 3) % 2 * 1.4, .9), foot=(.35, .5), rot=(-.1, 0, 0))
    for y in (3.4, 6.2):
        for i in range(8):
            maw.box(metal(CAST, .5), ((i - 3.5) * 2.7, y, 0), (.5, .5, 11))
    door = stove.part("door", (0, 5.6, -7.6))
    door.box(cream, (0, 5, -.7), (22.4, 10.8, 1.6), skip="s")
    door.box(flesh(bright=.08), (0, 5, .4), (21.4, 10, .8), skip="n")
    door.box(trim, (0, 5, -1.7), (16, 5, .6))
    door.box(glow(FIRE, .03, .15), (0, 5, -2.1), (14, 3.2, .3), skip="s")
    for x in (-4.6, 0, 4.6):
        door.box(iron, (x, 5, -2.3), (.8, 3.4, .6))
    door.box(trim, (0, 9.4, -3.2), (19, 1.2, 1.2))
    for s, _ in SIDES:
        door.box(trim, (s * 8.4, 9.4, -2.2), (1.2, 1.2, 2))
    for i in range(6):
        t = door.part("doort%d" % i, ((i - 2.5) * 3.6, 9.6, .8), (0, 0, 0))
        t.box(BLADE, (0, 2, 0), (1.4, 4.6 - i % 2 * 1.2, .9), top=(.3, .5))
    # Five knobs. On the back of each is what has been reading the orders.
    eye = picture(["..kkkk..", ".kyyyyk.", "kyyooyyk", "kyokkoyk", "kyokkoyk", "kyyooyyk", ".kyyyyk.", "..kkkk.."], {"k": "#160b0a", "y": "#ffe07a", "o": "#e8641a"}, "s", shine="yo")
    for i in range(5):
        k = stove.part("knob%d" % i, ((i - 2) * 4.9, 16.8, -9.2))
        k.box(metal(CAST, .1), (0, 0, 0), (3.4, 3.4, 1.2))
        k.box(trim, (0, 0, -.9), (.9, 3, .9))
        k.box(flesh(), (0, 0, .7), (4, 4, .4), ink=eye)
    # Rings, and what is still coming out of them.
    for i, (x, z) in enumerate(((-10, -4.6), (10, -4.6), (-10, 5), (10, 5))):
        stove.lathe(iron, (x, 20.6, z), [(.5, 3.6), (-.5, 4)], n=8, caps="u")
        f = stove.part("flame%d" % i, (x, 21, z))
        for j in range(6):
            a = j * PI / 3
            f.box(glow(FIRE, .01, .3), (math.sin(a) * 2.6, 1.6, math.cos(a) * 2.6), (1.4, 3.4 + j % 2, 1.4), top=(.2, .2))
    flue = stove.part("flue", (9.5, 20, 7.6), (-.12, 0, -.16))
    flue.lathe(metal(COPPER, .3), (0, 0, 0), [(13, 2.2), (0, 2.6)], n=8, caps="u")
    flue.lathe(metal(CAST, .3), (0, 0, 0), [(16, 3.4), (13.6, 3.4), (12.6, 2)], n=8, caps="ud")
    # What came up through the hob.
    bulb = stove.part("bulb", (0, 19, 1.6))
    bulb.lathe(hide(LEAF, .8, ribs=3.2), (0, 0, 0), [(9, 3.4), (7.4, 5.6), (4, 7.8), (1, 8.4), (-1, 8)], n=10, caps="u")
    for i in range(9):
        a = i * 2 * PI / 9 + .2
        big = 1 + (i * 5 % 3) * .16
        h = bulb.part("leaf%d" % i, (-math.sin(a) * 6.6, 1.6, -math.cos(a) * 6.6), (0, a, 0))
        h.box(hide(LEAF, .3, ribs=2.6, bright=.03), (0, .9, -3.4 * big), (5.4, 1, 7.4 * big), rot=(-.30, 0, 0), top=(.94, 1), axis=2)
        h.box(hide(LEAF, .3, ribs=2.6, bright=.03), (0, .4, -9 * big), (4.4, .9, 6 * big), rot=(.42, 0, 0), axis=2)
        h.box(hide(LEAF, .3, spots=GULLET, bright=.05), (0, -2.4 * big, -12.4 * big), (3, .8, 4.4), rot=(.95, 0, 0), axis=2)
    # Eight roots, which do the walking.
    for i in range(8):
        side = -1 if i < 4 else 1
        z = (i % 4 - 1.5) * 5
        a = side * (PI / 2 + (i % 4 - 1.5) * -.42)
        r = stove.part("root%d" % i, (side * 12.6, 6.4, z + .6), (0, -a, 0))
        bark = hide(BARK, .4, long=7) if i % 2 else hide(ramp("#121a12", "#22301c", "#3a4a28", "#5a6a38", "#80904e"), .4)
        r.rope(bark, [(0, -1, 3), (0, 3.4, -2), (0, 4.4, -6), (0, 2.6, -10)], 2.3, .74)
        t = r.part("toe%d" % i, (0, 2.6, -9.6))
        t.rope(bark, [(0, 0, 0), (0, -4.4, -3), (0, -8, -3.4)], 1.8, .7)
        for k in (-1, 0, 1):
            t.rope(bark, [(k * .4, -7.4, -3), (k * 1.8, -8.6, -5.4), (k * 2.8, -8.7, -8.4)], .8, .5)
    # The neck, and the head everyone looks at.
    at = bulb.part("neck0", (0, 7, 0))
    for i in range(4):
        r = 4.4 - i * .35
        ram(at, r, 8, rod=5, hose=2)
        if i < 3:
            at = at.part("neck%d" % (i + 1), (0, 9.4, 0))
    head = at.part("head", (0, 9.6, 0))
    head.lathe(metal(CAST, .2), (0, 0, 0), [(4.4, 3), (-4.4, 3)], n=8, caps="ud", rot=(0, 0, PI / 2))
    head.box(GREEN, (0, 0, 1.6), (12, 7, 6), top=(.8, .8), foot=(.8, .8))
    for s, _ in SIDES:
        head.lathe(enamel(ramp("#241705", "#5a3c0a", "#9a6c12", "#d49c22", "#f2c64a", "#ffe894"), .5), (s * 7.4, 0, 0), [(1.4, 3.6), (-1.4, 3.6)], n=8, caps="ud", rot=(0, 0, PI / 2))
        head.box(trim, (s * 9, 0, 0), (1.2, 2, 2))
    up, low = head.part("jawU", (0, 1, -1)), head.part("jawL", (0, -1, -1))
    lobe(up, 1)
    lobe(low, -1)
    tongue = low.part("tongue", (0, .6, -3))
    tongue.box(flesh(bright=.14), (0, .8, -5), (7, 1.6, 11), axis=2)
    tongue.box(flesh(bright=.18), (0, 1, -12.4), (5.6, 1.4, 5), top=(.8, .8), axis=2)
    # Waxed.
    wax = hide(ramp("#0d120e", "#18241a", "#283a26", "#40593a"), 0, long=3)
    for s, n in SIDES:
        w = up.part("whisk" + n, (s * 1.4, 2.4, -25.4))
        w.rope(wax, [(0, 0, 0), (s * 4, -1.8, -.6), (s * 8, -1.4, -.8), (s * 11, 1, -.6)] + spiral(.9, 3.2, 1.2, 6, at=(s * 10.4, 4, -.4), start=-PI / 2 + .3 * s, way=s), 1.25, .5)
    # He picked it before it had opened.
    hat = up.part("hat", (0, 6.6, -9), (.06, 0, 0))
    hat.lathe(enamel(WHITE, .1, WHITE), (0, 0, 0), [(4.6, 6), (0, 6)], n=10, caps="")
    hat.lathe(metal(COPPER, .1), (0, 1, 0), [(.8, 6.3), (-.8, 6.3)], n=10, caps="ud")
    puff = hat.part("puff", (0, 4.4, 0))
    petal = hide(WHITE, .0, long=8, ribs=1.9, bright=.12)
    puff.lathe(petal, (0, 0, 0), [(11, 3), (10, 6.4), (7, 8.4), (4, 8.6), (1.4, 7), (0, 6)], n=10, caps="u")
    for i in range(6):
        a = i * PI / 3 + .2
        puff.box(petal, (-math.sin(a) * 7.8, 5.4 + i % 2, -math.cos(a) * 7.8), (6.4, 9, 1.4), rot=(-.10, a, .06 * (i % 3 - 1)), top=(.7, 1), foot=(.6, 1), axis=1)
    puff.box(hide(PITH, .3), (0, 11.4, 0), (2.4, 2.4, 2.4), rot=(.2, .4, .1))
    # Two more, to hold things.
    for s, n in SIDES:
        a = stove.part("arm%s0" % n, (s * 9.6, 20, 1), (0, 0, 0))
        a.lathe(hide(LEAF, .5), (0, 0, 0), [(3, 2.4), (0, 4), (-1.4, 3.6)], n=8, caps="u")
        for i in range(3):
            ram(a, 2.5 - i * .2, 7, rod=3.4, hose=1)
            a = a.part("arm%s%d" % (n, i + 1), (0, 8, 0))
        a.box(GREEN, (0, 0, .6), (5, 4.4, 4), top=(.8, .8), foot=(.8, .8))
        a.lathe(metal(CAST, .2), (0, 0, 0), [(3.4, 1.7), (-3.4, 1.7)], n=8, caps="ud", rot=(0, 0, PI / 2))
        lobe(a.part("grip%sU" % n, (0, .6, -.6)), 1, .46, False)
        lobe(a.part("grip%sL" % n, (0, -.6, -.6)), -1, .46, False)
        if s < 0:
            c = a.part("cleaver", (0, 0, -8))
            c.box(HANDLE, (0, 0, 1), (1.8, 2, 10), axis=2)
            c.box(trim, (0, 0, -4.4), (2.2, 2.6, 1.6))
            c.box(metal(STEEL, .16, 1.4), (0, -2.4, -13), (1.2, 11, 16), axis=2)
            c.box(metal(ramp("#77857f", "#a3aea3", "#c4ccbd", "#e4e8d8", "#fbfbee"), 0, 1.4), (0, -8.2, -13), (.6, 1.6, 16), axis=2)
            c.box(dark(), (0, .8, -18.6), (1.4, 1.8, 1.8))
        else:
            c = a.part("pan", (0, 0, -8))
            c.box(metal(CAST, .1), (0, 0, 0), (1.8, 1.2, 12), axis=2)
            c.lathe(metal(CAST, .2), (0, .6, -13), [(1.8, 7.6), (-1.2, 6.6)], n=10, caps="d", inside=metal(CAST, .1))
            f = c.part("fry", (0, .4, -13))
            f.lathe(glow(FIRE, .03, .3), (0, 0, 0), [(.1, 6.4), (0, 6.4)], n=8, caps="u")
            for j, (x, z, h) in enumerate(((0, 0, 7), (3, 1.4, 5), (-2.8, 1.6, 4.6), (.6, -3.2, 4.4), (-1.4, 3.4, 3.6))):
                f.box(glow(FIRE, .02, .3), (x, h / 2, z), (2.4, h, 2.4), top=(.2, .2))

# ---------------------------------------------------------------- the Queen

HONEY = ramp("#2a1203", "#5e2c05", "#a05a0a", "#d88f18", "#f7c03a", "#ffe37e", "#fff7cc")
FUR = ramp("#1e1206", "#4a2c0c", "#7f5214", "#b8801f", "#e2ae3a", "#f8d878")
SHELL = ramp("#0a0709", "#171013", "#291c1e", "#41302c", "#64493c", "#90705a")
PLASTIC = ramp("#26251f", "#47453a", "#6f6b5a", "#97917b", "#bdb69b", "#dbd4b8")
SCREEN = ramp("#08163a", "#0b2f86", "#1450c8", "#3a86f0", "#a8d4ff", "#ffffff")
BOARD = ramp("#0c1f16", "#123324", "#1c4a30", "#2b663e", "#4b8c4c", "#8fbf62")


def fuzz(r=FUR, tips=0.):
    """Short dense hair. tips makes the end of one in so many glow: it is glass fibre, and it is carrying something."""
    def f(s):
        n = s.grain(2.2, .5, 2)
        v = s.shade(.1) + .16 + (n - .5) * .7 + (s.noise(4, 4) - .5) * .2
        c = ramp_pick(r, v)
        e = None
        if tips:
            e = s.speck(.5, 14) > 1 - tips
            c = lay(c, e, ramp_pick(HONEY, .75 + s.speck(.5, 15) * .24))
        return c, None, e
    return draw(f)


def tuft(r=FUR):
    """The ragged edge of it."""
    def f(s):
        col = np.floor(s.x * 2)
        long = _hash(col.astype(int), col.astype(int) * 0 + s.seed % 97, col.astype(int) * 0, 3)
        v = s.shade(.1) + (long - .5) * .5 + .1 + .25 * s.y / max(.1, s.h)
        return ramp_pick(r, v), s.y < s.h * (.45 + .55 * long), None
    return draw(f, solid=False)


def cells(size=3., alive=.3, wall=PLASTIC, inside=HONEY, lamps=True):
    """Comb, or a rack of drives. It is not possible to say any more which cells hold which."""
    def f(s):
        row = np.floor(s.y / size)
        x = s.x + (row % 2) * size / 2
        col = np.floor(x / size)
        u, w = x % size, s.y % size
        rim = np.minimum(np.minimum(u, size - u), np.minimum(w, size - w))
        # Corners off, which is all it takes at this size to read as six sides.
        corner = np.minimum(u, size - u) + np.minimum(w, size - w)
        frame = (rim < .5) | (corner < 1.1)
        k = _hash(col.astype(int), row.astype(int), row.astype(int) * 0 + int(s.seed % 89), 7)
        v = s.shade(.7) + (s.noise(4, 5) - .5) * .2
        c = ramp_pick(wall, v)
        full = k < alive
        c = lay(c, ~frame, ramp_pick(SHELL, .12 + (s.speck(.5, 3)) * .16))
        c = lay(c, ~frame & full, ramp_pick(inside, np.clip(.30 + k * 1.2 + .18 * (w < size * .5), 0, 1)))
        e = ~frame & full
        if lamps:
            led = ~frame & ~full & (np.abs(u - size * .5 + .25) < .3) & (np.abs(w - size * .75 + .25) < .3) & (k < .8)
            c = lay(c, led, np.where((k < .62)[..., None], np.array(rgb("#7dffa0"), float), np.array(rgb("#ff5038"), float)))
            e = e | led
        return c, None, e
    return draw(f, lamp=.004)


def wing():
    """A circuit board that thinks it is a wing: copper runs down it, and most of what was between them has gone."""
    def f(s):
        t, u = s.y / max(.1, s.h), s.x / max(.1, s.w)
        q = s.p.copy()
        k = s.cracks(4.6, 3)
        vein = (k < .16) | (s.edge < 1)
        spine = np.abs(u - .22 - .1 * t) < 1.1 / max(1, s.w)
        v = .45 + (s.noise(5, 4) - .5) * .4
        c = ramp_pick(BOARD, v + .1)
        c = lay(c, vein, ramp_pick(COPPER, v + .2))
        c = lay(c, spine, ramp_pick(HONEY, v + .25))
        amber = (s.noise(3.2, 8) > .56) & ~vein
        c = lay(c, amber, ramp_pick(HONEY, .5 + s.noise(2, 9) * .4))
        hole = (s.noise(3.6, 12) > .62) & ~vein & ~spine & ~amber
        round_ = (u - .5) ** 2 * 4 + np.maximum(0, t - .72) ** 2 * 11 < 1.0
        pad = (s.speck(1.5, 19) > .93) & ~vein
        c = lay(c, pad, rgb("#ffe89a"))
        return c, ~hole & round_, (amber | pad | (spine & (s.speck(1, 20) > .5))) & round_
    return draw(f, solid=False)


def cable(p, pts, r, col=SHELL, taper=1.):
    p.rope(metal(ramp(*["#%02x%02x%02x" % c for c in col]), 0, .3), pts, r, taper)


@model
def forgemaster(m):
    """The Queen: somebody left the hive running and she has been promoted ever since. What she drags behind her is the data centre,
    and she lays into it. She stings with a mains plug."""
    m.fire = (250, 190, 70)
    shell, rail, box = metal(SHELL, 0, 1.3), metal(STEEL, .1, 1.1), enamel(PLASTIC, .25, SHELL)
    comb, pale = cells(3.), flesh(ramp("#3a1c10", "#6e3a1a", "#a8662c", "#d99a4a", "#f2c878", "#ffeab8"), .05)
    # Reared up over it, so that she looks down on people.
    body = m.part("body", (0, 39, -2), (-.72, 0, 0))
    # Chest: all fur, over a drum of windings.
    body.box(fuzz(tips=.02), (0, 0, 0), (19, 16, 15), top=(.8, .8), foot=(.76, .8))
    body.box(fuzz(tips=.02), (0, .6, -7), (16, 14, 6), top=(.8, .8), foot=(.8, .8))
    body.box(fuzz(), (0, .4, 7), (14, 13, 5), top=(.8, .8), foot=(.8, .8))
    # A collar of it, in three rows that all point away from the face.
    for row in range(3):
        for i in range(12):
            a = (i + row * .5) * PI / 6
            body.box(fuzz(tips=.03), (math.sin(a) * (8.4 + row * .9), .4 + math.cos(a) * (7.2 + row * .8), -9 + row * 4.4), (4.6, 5.4, 2.6), rot=(.62, 0, a), top=(.55, .4), axis=1)
    body.box(shell, (0, 7.2, 2), (7, 2.4, 10), top=(.7, .8))
    for i in range(3):
        body.box(metal(COPPER, 0, 1.2), (0, 8.6, -1 + i * 3), (5.6, 1.6, 1), top=(.8, 1))
    # What she is wired in by. It goes up out of sight.
    for i, (x, z, dx, dz) in enumerate(((-3.4, 3, -9, 4), (3.4, 3, 10, 3), (-1.6, 6, -3, 9), (2, 6, 5, 11), (0, 1, 1, -4))):
        c = body.part("cable%d" % i, (x, 7.4, z))
        c.box(metal(STEEL, 0, 1), (0, .6, 0), (2.6, 3, 2.6))
        pts = [(0, 1, 0), (dx * .05, 6, dz * .1), (dx * .2, 14, dz * .3), (dx * .5, 26, dz * .6), (dx * .8, 42, dz * .85), (dx, 62, dz), (dx * 1.05, 84, dz)]
        cable(c, pts, .9 + i % 3 * .3, (SHELL, HONEY, COPPER)[i % 3])
        for k in (1, 2, 3):
            c.box(enamel(HONEY, .2), pts[k], (2.6, 1.2, 2.6))
    # Head.
    neck = body.part("neck", (0, 1, -9.4), (.62, 0, 0))
    neck.lathe(rail, (0, 0, 0), [(3, 3.4), (-4, 3.4)], n=8, rot=(PI / 2, 0, 0))
    head = neck.part("head", (0, .6, -4.6))
    head.box(shell, (0, 0, -2.4), (13, 11, 7), top=(.86, .9), foot=(.55, .7))
    head.box(fuzz(), (0, 5.6, -1.4), (10, 2.6, 6), top=(.8, .8))
    head.box(box, (0, -3.4, -5.6), (5, 5, 2), foot=(.7, 1))
    head.box(dark(), (0, -3.6, -6.7), (3, .6, .3))
    head.box(dark(), (0, -2.2, -6.7), (3, .6, .3))
    for s, n in SIDES:
        # Each eye is one monitor in the middle and six round it.
        e = head.part("eye" + n, (s * 5.2, 1.4, -5.4), (0, s * -.42, s * .12))
        e.lathe(shell, (0, 0, .8), [(1, 5.3), (-1, 5.9)], n=6, caps="u", rot=(-PI / 2, 0, 0), turn=.5)
        look = picture(["......aaaa......", "....aabbbbaa....", "...abbccccbba...", "..abccddddccba..", "..abcdkkkkdcba..", ".abcddkkkkddcba.", ".abcddkkkkddcba.", ".abcddkkkkddcba.",
                        ".abcddkkkkddcba.", ".abcddkkkkddcba.", "..abcdkkkkdcba..", "..abccddddccba..", "...abbccccbba...", "....aabbbbaa....", "......aaaa......"],
                       {"a": "#a05a0a", "b": "#d88f18", "c": "#f7c03a", "d": "#ffe37e", "k": "#1a0a04"}, shine="abcd")
        on = e.part("on" + n, (0, 0, -.5))
        on.box(dark(), (0, 0, 0), (8, 8, .5), skip="s", ink=look)
        for k in range(6):
            a = k * PI / 3 + PI / 6
            on.box(glow(HONEY, .006, .35), (math.sin(a) * 4.8, math.cos(a) * 4.8, .3), (2.4, 2.4, .5), rot=(0, 0, a), skip="s")
        colon = ["." * 16] * 4 + ["....wwww........"] * 3 + ["." * 16] * 3 + ["....wwww........"] * 3 + ["." * 16] * 3
        mouth = ["." * 16] * 2 + ["......www.......", ".....www........", "....www.........", "....ww..........", "...www..........", "...www..........", "...www..........", "...www..........", "....ww..........", "....www.........", ".....www........", "......www......."] + ["." * 16] * 2
        # The viewer reads it left to right, and her right eye is on the viewer's left.
        text = colon if s < 0 else mouth
        off = e.part("off" + n, (0, 0, -.7))
        off.box(glow(SCREEN[1:4], .02, .45), (0, 0, 0), (8, 8, .5), skip="s", ink=picture(text, {"w": "#ffffff"}, shine="w"))
        for k in range(6):
            a = k * PI / 3 + PI / 6
            off.box(glow(SCREEN[0:3], .006, .35), (math.sin(a) * 4.8, math.cos(a) * 4.8, .3), (2.4, 2.4, .5), rot=(0, 0, a), skip="s")
        # Waiting: a ring of dots.
        for k in range(4):
            a = k * PI / 4
            w = e.part("wait%s%d" % (n, k), (math.sin(a) * 2.8, math.cos(a) * 2.8, -1.2))
            w.box(glow(SCREEN[3:], .004, .6), (0, 0, 0), (1.4, 1.4, .5))
        j = head.part("mand" + n, (s * 2.8, -5.2, -4.6), (.2, 0, 0))
        j.box(enamel(ramp("#3a0a08", "#701410", "#aa241a", "#d8432f", "#f07a58"), .3), (s * 1, -1.6, -.4), (2.4, 4.4, 2.6), rot=(0, 0, s * .25))
        j.box(rail, (s * .6, -5.4, -1.4), (1.6, 5, 2), rot=(.2, 0, s * -.35), foot=(.4, .8))
        t = head.part("ant" + n, (s * 3, 5.6, -4.4), (.35, 0, s * -.4))
        t.lathe(rail, (0, .4, 0), [(.9, 1.2), (-.9, 1.2)], n=6, caps="ud", rot=(0, 0, PI / 2))
        t.box(metal(CAST, 0, .8), (0, 5.4, 0), (1.5, 10, 1.1), top=(.8, 1))
        t2 = t.part("ant2" + n, (0, 10, 0), (.7, 0, 0))
        t2.box(metal(CAST, 0, .8), (0, 4, 0), (1.3, 8.4, 1), top=(.7, 1))
        t2.box(glow(ramp("#2a8a50", "#7dffa0", "#e8ffe8"), .02, .6), (0, 8.6, 0), (1.3, 1.3, 1.3))
    # Heat sink, or crown.
    crown = head.part("crown", (0, 6.4, -2.4))
    for i in range(7):
        k = i - 3
        crown.box(metal(HONEY, 0, 1.4), (k * 1.8, 2.6 - abs(k) * .3, .2 * abs(k)), (.8, 6.4 - abs(k) * 1.1 + (i % 2) * 1.6, 3.6), rot=(0, 0, k * -.09), top=(1, .4))
    crown.box(metal(HONEY, 0, 1.2), (0, .2, .2), (13, 1.4, 4.4))
    # Legs: conduit, strut and knuckle. Four of them carry her, and the front two are for work.
    hips = body.part("hips", (0, -4, 3), (.72, 0, 0))
    for i in range(6):
        s = -1 if i < 3 else 1
        j = i % 3
        n = str(i)
        long, down = (15, 17, 18)[j], (15, 26, 26)[j]
        a = s * (PI / 2 + (-1.05, -.45, .62)[j])
        at = body.part("leg" + n, (s * 8, 1, -7), (.5, -a, 0)) if j == 0 else hips.part("leg" + n, (s * 6, -1, (-1, 4)[j - 1]), (0, -a, 0))
        at.lathe(rail, (0, 0, 0), [(2.4, 3), (-2.4, 3)], n=8, caps="ud", rot=(0, 0, PI / 2))
        th = at.part("thigh" + n, (0, 0, 0), (-.15 if j == 0 else -.62, 0, 0))
        th.box(shell, (0, 0, -long / 2), (3.8, 4.8, long), top=(.8, .96), axis=2)
        cable(th, [(1.8, 1.6, -1), (2.6, 2.2, -long * .5), (1.4, .8, -long)], .8, COPPER)
        cable(th, [(-1.8, -1, -1), (-2.8, -1.8, -long * .5), (-1.2, 0, -long)], .9, HONEY)
        for z in (-3.6, -long + 2.6):
            th.box(enamel(HONEY, .4, SHELL), (0, 0, z), (4.6, 5.4, 1.8))
        for k in range(3):
            th.box(fuzz(), (0, 2.8, -5.4 - k * 3), (3, 2.6, 2.4), rot=(.5, 0, 0), top=(.6, .4), axis=1)
        sh = th.part("shin" + n, (0, 0, -long), (.9 if j == 0 else .30, 0, 0))
        sh.lathe(metal(COPPER, 0, 1.2), (0, 0, 0), [(2.6, 2.6), (-2.6, 2.6)], n=8, caps="ud", rot=(0, 0, PI / 2))
        sh.box(shell, (0, -down / 2, 0), (3.2, down, 3.6), foot=(.6, .6))
        cable(sh, [(0, 0, 2.2), (0, -down * .3, 3.2), (0, -down * .7, 2.4), (0, -down + 1, 1)], .8, HONEY)
        sh.box(enamel(HONEY, .4, SHELL), (0, -down * .34, 0), (3.8, 2, 4.2))
        ft = sh.part("foot" + n, (0, -down, 0), (.2, 0, 0))
        ft.box(rail, (0, -2.6, 0), (2.4, 6.6, 2.4), foot=(.6, .6))
        for k in (-1, 1):
            ft.box(metal(COPPER, 0, 1.3), (k * 1.1, -7.4, -.4), (1, 5, 1), foot=(.5, .5), rot=(0, 0, k * -.12))
    # The hive: four racks of it, coupled like carriages, and the plug at the end.
    at, sizes = body, ((17, 15, 9), (22, 20, 11), (22, 20, 11), (17, 15, 9), (10, 9, 6))
    z = 8.6
    for i, (w, h, d) in enumerate(sizes):
        ab = at.part("ab%d" % i, (0, -1.4 if i == 0 else 0, z), ((-.45, .42, .48, .22, .05)[i], 0, 0))
        ab.lathe(pale, (0, 0, 1), [(3, min(w, h) * .40), (0, min(w, h) * .46), (-3, min(w, h) * .40)], n=8, rot=(PI / 2, 0, 0))
        mid = 1.6 + d / 2
        ab.box(shell, (0, 0, mid), (w - 2, h - 2, d))
        # Drives on the outside, in a frame.
        for s, _ in SIDES:
            ab.box(comb, (s * (w / 2 - .6), 0, mid), (1.2, h - 4, d - 1), skip="nsud")
            ab.box(rail, (s * (w / 2 - .6), h / 2 - .8, mid), (1.8, 1.8, d + .8), axis=2)
            ab.box(rail, (s * (w / 2 - .6), -h / 2 + .8, mid), (1.8, 1.8, d + .8), axis=2)
        ab.box(comb, (0, h / 2 - .4, mid), (w - 4, 1.2, d - 1), skip="nsew")
        ab.box(cells(3., .5, SHELL), (0, -h / 2 + .4, mid), (w - 4, 1.2, d - 1), skip="nsew")
        for z1 in (mid - d / 2, mid + d / 2):
            ab.box(enamel(HONEY if i % 2 == 0 else SHELL, .4, SHELL), (0, 0, z1), (w - .6, h - .6, 1.4))
        # Brood, behind glass that somebody has cleaned.
        if 0 < i < 3:
            for s, _ in SIDES:
                ab.box(glow(HONEY, .02, .35), (s * (w / 2 + .1), 1, mid), (.4, 7, 5), skip="nsud")
                ab.box(pale, (s * (w / 2 + .5), .4, mid), (1, 4, 3), top=(1, .6), rot=(.4, 0, 0))
            ab.box(tuft(), (0, h / 2 + 1, mid), (w - 3, 3, 0), skip="weud")
        at, z = ab, d + 2.6
    plug = at.part("plug", (0, 0, z - 1))
    plug.box(box, (0, 0, 2), (8, 7, 5), top=(.9, .9))
    plug.box(enamel(ramp("#1c1c1a", "#33332e", "#4f4e45", "#726f60"), .1), (0, 0, 5), (9.4, 8.4, 2))
    for x, y, w, h in ((0, 2.2, 1.4, 3), (-2.6, -1.8, 2.8, 1.4), (2.6, -1.8, 2.8, 1.4)):
        plug.box(metal(HONEY, 0, 1.4), (x, y, 9.4), (w, h, 8), axis=2)
    arc = plug.part("arc", (0, 0, 13))
    for i in range(5):
        a = i * 1.3
        arc.box(glow(ramp("#5a7ad0", "#a8d4ff", "#ffffff"), .02, .5), (math.sin(a) * 2, math.cos(a) * 2, i * .5), (.7, .7, 5), rot=(math.cos(a) * .6, math.sin(a) * .6, 0))
    # Four wings.
    for s, n in SIDES:
        for i in range(2):
            w = body.part("wing%s%d" % (n, i), (s * 6, 6.8, 1 + i * 5), (.45, s * (.30 - .1 * i), 0))
            w.lathe(rail, (0, 0, 0), [(1, 1.6), (-1, 1.6)], n=6, caps="ud", rot=(0, 0, PI / 2))
            long, wide = (44, 17) if i == 0 else (32, 13)
            v = w.part("vane%s%d" % (n, i), (s * 1, 0, 0), (0, 0, s * (PI / 2 + (.62, .02)[i])))
            # Hanging from the shoulder, and held out like a fan behind her.
            v.box(wing(), (0, -long / 2, 0), (wide, long, 0), skip="sweud", axis=1)
    # How she comes: one more cabinet, the same as all the others.
    cab = m.part("cab", (0, 0, 0))
    door = enamel(PLASTIC, .12, SHELL)
    for s, n in SIDES:
        c = cab.part("cab" + n, (s * 13, 0, 8))
        c.box(door, (0, 25, -8), (2, 50, 20))
        c.box(cells(3., .0, PLASTIC, lamps=False), (s * -6.4, 25, -17.4), (12.4, 49, 1.4), skip="s")
        c.box(door, (s * -6.4, 25, 1.4), (13, 50, 2))
        c.box(rail, (s * -12, 26, -18.6), (.9, 10, 1))
        c.box(door, (s * -6.4, 50.6, -8), (13.6, 1.6, 21))
    for i in range(8):
        r = cab.part("row%d" % i, (0, 4 + i * 6, -10.6))
        for k in range(8):
            if (i * 5 + k * 3) % 4:
                r.box(glow(ramp("#2a8a50", "#7dffa0", "#e8ffe8") if (i + k) % 5 else ramp("#8a4a08", "#f7c03a", "#fff7cc"), .006, .5), ((k - 3.5) * 2.7, 0, 0), (1.2, 1, .6))

# ---------------------------------------------------------------- the Caretaker

SLAB = ramp("#1d1d1b", "#35342f", "#545249", "#767366", "#9a9684", "#bfbaa5", "#dedac6")
BRICK = ramp("#1c0f0c", "#371b14", "#5a2b1e", "#7f4230", "#a35c43", "#c37e60")
HOUSE = ramp("#0a1c1e", "#103034", "#184a4e", "#24696a", "#3b8c86", "#6cb4a6", "#a8dcc6")
LAMPLIGHT = ramp("#6e3610", "#c07222", "#f0ae4a", "#ffdc88", "#fff8dc")
TENDON = ramp("#1c0a0c", "#3a1418", "#612428", "#8a3a3a", "#b05a50", "#d08a76")


def slab(moss=.12, panel=0, stain=.3, r=SLAB):
    """Council concrete. It is damp at the top of every wall and it has been damp there for a long time."""
    def f(s):
        v = s.shade(.8) + (s.noise(8) - .5) * .26 + (s.speck(.5, 3) - .5) * .10
        run = s.grain(30, .9, 9) if s.name in "nswe" else s.noise(5, 9)
        v = v - stain * np.clip(run * 1.7 - .8, 0, 1) * np.clip(1 - s.y / max(1, s.h), .15, 1)
        if panel:
            v = v - .22 * (((s.x % panel) < .5) & (s.x > .5))
        c = ramp_pick(r, v)
        g = s.noise(3.4, 31) + (1 - s.ao) * .3 + max(0, s.up) * .16
        return lay(c, g > 1.05 - moss, ramp_pick(LEAF, v - .04))
    return draw(f)


def bricks(r=BRICK, moss=.1):
    def f(s):
        row = np.floor(s.y / 1.5)
        x = s.x + (row % 2) * 1.5
        joint = (s.y % 1.5 < .5) | (x % 3 < .5)
        k = _hash(np.floor(x / 3).astype(int), row.astype(int), row.astype(int) * 0 + int(s.seed % 97), 3)
        v = s.shade(.6) + (k - .5) * .26 + (s.speck(.5, 3) - .5) * .06
        c = ramp_pick(r, v)
        c = lay(c, joint, ramp_pick(SLAB, v - .22))
        return lay(c, s.noise(3, 31) + (1 - s.ao) * .3 > 1.04 - moss, ramp_pick(LEAF, v - .04))
    return draw(f)


def tiles(r=ramp("#150c0c", "#2c1614", "#4a241e", "#6d3529", "#914c39", "#b06a50")):
    def f(s):
        row = np.floor(s.y / 2)
        x = s.x + (row % 2)
        v = s.shade(.6) + .10 * (s.y % 2 > 1.4) - .24 * (s.y % 2 < .5) - .12 * (x % 2 < .5) + (_hash(np.floor(x / 2).astype(int), row.astype(int), row.astype(int) * 0, 5) - .5) * .26
        return ramp_pick(r, v)
    return draw(f)


def panes(on=.5, w=3., h=4., wall=SLAB):
    """A side of the building: windows, some with somebody still up."""
    def f(s):
        c, a, _ = slab(.10).draw(s)
        cx, cy = s.x - s.w / 2, s.y - s.h / 2
        col, row = np.floor(cx / (w + 2) + .5), np.floor(cy / (h + 2.4) + .5)
        u, v = np.abs(cx - col * (w + 2)), np.abs(cy - row * (h + 2.4))
        room = (np.abs(col) * (w + 2) + w / 2 + .5 < s.w / 2) & (np.abs(row) * (h + 2.4) + h / 2 + .5 < s.h / 2)
        glass = (u < w / 2) & (v < h / 2) & room
        sill = (u < w / 2 + .5) & (v < h / 2 + .5) & room & ~glass
        k = _hash(col.astype(int) + 9, row.astype(int) + 9, col.astype(int) * 0 + int(s.seed % 83), 5)
        c = lay(c, sill, ramp_pick(SLAB, s.shade(0) + .22))
        lit_ = glass & (k < on) & (u > .25)
        c = lay(c, glass, ramp_pick(ramp("#0b0f12", "#141c20", "#20303a", "#34505c"), .25 + .5 * (cy - cx > row * (h + 2.4) - col * (w + 2))))
        c = lay(c, lit_, ramp_pick(LAMPLIGHT, .35 + k * .8 + .15 * (v < 1)))
        return c, a, lit_
    return draw(f, lamp=.003)


WATCH = ["...kkkkkkk...", ".kkyyyyyyykk.", "kyyyooooyyyyk"[:13], "kyyooooooyyyk"[:13], "kyyookkooyyyk"[:13], "kyyookkooyyyk"[:13], "kyyooooooyyyk"[:13], "kyyyooooyyyyk"[:13], ".kkyyyyyyykk.", "...kkkkkkk..."]


@model
def sovereign(m):
    """The Caretaker: a block of flats that got up. There is a lodge at the top with a front door in it, and somebody is always in.
    Every window is an eye, and its fingers are street lamps, so that it can see what it is picking up."""
    m.fire = (255, 196, 110)
    wall, trim, grown, bark = slab(.12, 6), slab(.2, 0, .1, ramp("#2c2b27", "#4a4840", "#6e6b5e", "#949080", "#b8b29c", "#d6d0ba")), hide(LEAF, .3), hide(BARK, .4, long=7)
    iron, brass, sinew = metal(CAST, .3), metal(HONEY, 0, 1.3), flesh(TENDON, .05)
    # The ground it stood on has come with it: a front step, a mat, and roots where there were drains.
    base = m.part("base", (0, 0, 0))
    base.box(slab(.3), (0, 2.6, 0), (30, 5, 24), top=(.92, .92))
    base.box(trim, (0, 1.4, -13), (17, 2.8, 6))
    base.box(trim, (0, .7, -16.6), (17, 1.4, 4))
    base.box(slab(.4), (0, 5.4, 0), (26, 1.4, 20))
    for i in range(10):
        a = i * PI / 5 + .3
        if abs(math.sin(a)) < .35 and math.cos(a) > 0:
            continue
        r = base.part("root%d" % i, (-math.sin(a) * 13, 4, -math.cos(a) * 10), (0, a, 0))
        k = 1 + (i * 3 % 4) * .12
        r.rope(bark if i % 2 else metal(COPPER, .4), [(0, -1, 3), (0, 1.6, -1), (.6, 1, -5 * k), (-.8, -2.4, -8.6 * k), (.4, -3.6, -13 * k)], 2 if i % 2 else 1.5, .5)
    for x, z in ((-12, -9), (12.6, -7)):
        base.box(iron, (x, 5, z), (2.2, 6, 2.2))
        base.box(metal(ramp("#3a0a08", "#701410", "#aa241a", "#d8432f", "#f07a58"), .3), (x, 8.4, z), (3, 2, 3), top=(.7, .7))
    at = base.part("low", (0, 5, 0))
    n = 0
    for i in range(5):
        w, d, h = (25, 26, 26, 27, 28)[i], (16, 17, 17, 17, 18)[i], 9
        st = at.part("st%d" % i, (0, 0 if i == 0 else 11, 0))
        # What holds one floor on to the next.
        for k in range(8):
            a = k * PI / 4 + .4
            st.box(sinew, (-math.sin(a) * w * .36, .4, -math.cos(a) * d * .34), (3.4, 4.4, 3), rot=(0, a, .2 * (k % 3 - 1)), axis=1)
        st.box(trim, (0, 1.6, 0), (w + 2.4, 1.6, d + 2.4))
        st.box(wall, (0, 6.4, 1.2), (w, h - 1, d - 2.4), skip="ns" if i else "s")
        st.box(panes(.45), (0, 6.4, d / 2 - .2), (w, h - 1, .4), skip="nweud")
        for s, _ in SIDES:
            st.box(panes(.35), (s * (w / 2 + .1), 6.4, 1), (.3, h - 1, d - 4), skip="nsud" + ("w" if s > 0 else "e"))
        if i == 0:
            # A lock-up on the ground floor.
            st.box(enamel(HOUSE, .5), (0, 5.6, -d / 2 + 1.2), (12, 7, .8))
            for y in range(4):
                st.box(iron, (0, 3 + y * 1.8, -d / 2 + .6), (12, .5, .6))
            st.box(enamel(ramp("#4a1a14", "#8a3324", "#c8553a", "#f08a5c"), .4, stripes=ramp("#5c5546", "#9a907a", "#cfc5a6", "#ede5ca")), (0, 10, -d / 2 - .6), (15, .8, 4.6), rot=(.35, 0, 0))
        else:
            for k in range(3):
                x = (k - 1) * 8
                # The opening, the eye in it, and the blind.
                st.box(trim, (x, 10, -d / 2 + 1.4), (7.4, 1.2, 1.6))
                st.box(trim, (x, 2.9, -d / 2 + 1.2), (7.6, 1, 2.2))
                for s in (-1, 1):
                    st.box(trim, (x + s * 3.6, 6.4, -d / 2 + 1.4), (1, 6.4, 1.4))
                st.box(dark("#120c0a"), (x, 6.4, -d / 2 + 2.6), (6.6, 6.6, .4), skip="s")
                e = st.part("eye%d" % n, (x, 6.4, -d / 2 + 1.9))
                e.box(glow(LAMPLIGHT, .02, .55), (0, 0, 0), (6.4, 5, .6), skip="s", ink=picture(WATCH, {"k": "#2a1408", "y": "#fff0c0", "o": "#e07a20"}, shine="yo"))
                pupil = e.part("iris%d" % n, (0, 0, -.5))
                pupil.box(dark("#0c0705"), (0, 0, 0), (2, 3, .5))
                lid = st.part("lid%d" % n, (x, 9.4, -d / 2 + 1.1))
                lid.box(enamel(HOUSE if n % 4 else CREAM, .45), (0, -3.2, 0), (6.6, 6.6, .8))
                for y in range(3):
                    lid.box(iron, (0, -1.4 - y * 2, -.5), (6.6, .5, .4))
                n += 1
            if i in (1, 3):
                s = 1 if i == 1 else -1
                st.box(trim, (s * (w / 2 + 3), 2, 0), (7, 1.2, 11))
                for z in range(5):
                    st.box(iron, (s * (w / 2 + 6), 4.6, (z - 2) * 2.4), (.6, 4.4, .6))
                st.box(iron, (s * (w / 2 + 6), 6.8, 0), (.9, .9, 11))
                for z in range(4):
                    st.box(grown, (s * (w / 2 + 5 + z % 2), 5, (z - 1.5) * 2.8), (3.4, 4, 3), rot=(.3, z, .2), top=(.5, .5))
                    st.box(hide(LEAF, 0, spots=GULLET), (s * (w / 2 + 6.8), 1 - z % 2, (z - 1.5) * 2.8), (1, 6, 2), rot=(0, z * .3, 0), foot=(.4, .4))
        # Down the corner: a drainpipe, and then not a drainpipe.
        st.rope(metal(COPPER, .4) if i > 1 else sinew, [(-w / 2 - .8, 1, -d / 2 + 2), (-w / 2 - 1.4, 5, -d / 2 + 1.4), (-w / 2 - .8, 12, -d / 2 + 2)], 1.1)
        at = st
    # The roof is its shoulders.
    roof = at.part("roof", (0, 11, 0))
    roof.box(trim, (0, 1, 0), (36, 2.4, 19))
    roof.box(slab(.5), (0, 2.6, 1), (33, 1.6, 15))
    for s, _ in SIDES:
        roof.box(trim, (s * 17, 3.4, 0), (2, 3, 19))
        roof.box(sinew, (s * 15, -1.4, 0), (6, 4, 10), foot=(.6, .7))
    tank = roof.part("tank", (-10.6, 3, 4.4))
    for x, z in ((-3, -3), (3, -3), (-3, 3), (3, 3)):
        tank.box(iron, (x, 2, z), (1, 5, 1))
    tank.lathe(wood(OAK, 1.6), (0, 4, 0), [(9, 4.6), (0, 5)], n=10, caps="d")
    tank.lathe(tiles(), (0, 4, 0), [(13, .6), (8.6, 5.6)], n=10, caps="d")
    for y in (5.4, 10.6):
        tank.lathe(iron, (0, y, 0), [(.5, 5.2), (-.5, 5.3)], n=10)
    for i in range(3):
        r = roof.part("sun%d" % i, (9 + i * 3.4, 3, 5 - i * 3), (-.2, i * .7 - .5, -.25 - i * .12))
        r.box(bark, (0, 4 + i, 0), (1.4, 9 + i * 2, 1.4))
        r.box(enamel(ramp("#07121c", "#0e2236", "#173a5c", "#285a86", "#4a8cb8", "#9cd0e8"), 0), (0, 10 + i * 2, -1.4), (7, 11, .7), rot=(-.7, 0, 0), top=(.35, 1), foot=(.6, 1))
        r.box(metal(COPPER, .1, 1.2), (0, 10 + i * 2, -1.9), (.8, 11, .6), rot=(-.7, 0, 0))
    for x, h in ((3, 9), (5, 6)):
        roof.box(bricks(), (x - 9.6 + 8, 5, 7), (2.6, h, 2.6))
    # The lodge.
    neck = roof.part("neck", (0, 3, -4), (.1, 0, 0))
    neck.box(sinew, (0, 1.6, 0), (9, 7, 9), top=(.8, .8))
    for s in (-1, 1):
        neck.rope(bark, [(s * 6, -2, 2), (s * 5, 2, 0), (s * 4, 6, -1)], 1.4, .8)
    head = neck.part("head", (0, 5, -2.4))
    head.box(bricks(), (0, 10, 2.4), (17, 20, 11), skip="n")
    for s in (-1, 1):
        head.box(bricks(), (s * 7, 10, -3.6), (3.4, 20, 1.6))
        head.box(trim, (s * 5.2, 9, -4.6), (1, 17, 1))
    head.box(bricks(), (0, 18.8, -3.6), (17, 2.6, 1.6))
    head.box(trim, (0, 17.8, -4.6), (11.4, 1.2, 1.2))
    head.box(trim, (0, .2, -5.4), (13, 1.6, 5))
    for s, n_ in SIDES:
        head.box(panes(.9, 4, 5), (s * 8.6, 11, 2.6), (.3, 12, 8), skip="nsud" + ("w" if s > 0 else "e"))
        # A pitched roof with the ridge running back.
        head.box(tiles(), (s * 5.2, 23.6, 1), (13, 1.6, 17), rot=(0, 0, s * .62), axis=0)
    head.box(bricks(), (0, 22, 2.4), (14, 6, 10), top=(.1, 1))
    head.box(metal(COPPER, .5), (0, 27.4, 1), (1.6, 1.4, 17))
    head.box(bricks(), (5, 27, 5), (3.6, 8, 3.6))
    head.box(trim, (5, 31, 5), (4.4, 1, 4.4))
    # In there it is dark, and then it is not.
    hall = head.part("hall", (0, 9, 0))
    hall.box(dark("#0a0605"), (0, 0, 5), (12, 17, .5), skip="s")
    for s in (-1, 1):
        hall.box(flesh(TENDON, .05, -.1), (s * 5.4, 0, 1), (.6, 17, 9), skip="ns")
    hall.box(flesh(TENDON, .05, -.12), (0, -8.4, 1), (11, .6, 9))
    # Where the client puts the face of whoever is looking.
    m.anchor("face", hall, (0, -1.6, 1.4), 1)
    door = head.part("door", (4.8, 9, -4.4))
    paint = enamel(ramp("#2a0a08", "#541410", "#86221a", "#b43a28", "#d8603e", "#f09a6c"), .25)
    door.box(paint, (-4.8, 0, 0), (9.6, 17, 1.2))
    for x, y, w, h in ((-7, -4.8, 3.2, 5), (-2.6, -4.8, 3.2, 5), (-7, 1.8, 3.2, 3), (-2.6, 1.8, 3.2, 3)):
        door.box(paint, (x, y, -.7), (w, h, .5))
    door.box(brass, (-4.8, -1, -.9), (5.6, 1.8, .6))
    flap = door.part("flap", (-4.8, -.2, -1.3))
    flap.box(brass, (0, -.8, 0), (4.8, 1.4, .5))
    knock = door.part("knock", (-4.8, 4.4, -1))
    knock.box(brass, (0, .2, -.2), (1.6, 1.6, 1))
    knock.box(brass, (0, -1.4, -.5), (2.6, .7, .7))
    for s in (-1, 1):
        knock.box(brass, (s * 1.1, -.4, -.5), (.6, 2, .6))
    door.box(brass, (-8.6, -1.2, -1.2), (1.2, 1.2, 1.4))
    # The spyhole.
    door.lathe(brass, (-4.8, 6.4, -.8), [(.6, 2), (-.3, 2.2)], n=8, caps="u", rot=(-PI / 2, 0, 0))
    spy = door.part("spy", (-4.8, 6.4, -1.5))
    spy.box(glow(LAMPLIGHT, .01, .6), (0, 0, 0), (2.4, 2.4, .4), skip="s")
    spy.box(dark("#0c0705"), (0, 0, -.3), (1, 1.4, .3), skip="s")
    porch = head.part("porch", (0, 17.6, -5))
    porch.box(tiles(), (0, 2, -3), (15, 1.2, 7.4), rot=(.32, 0, 0), axis=0)
    for s in (-1, 1):
        porch.box(wood(OAK), (s * 6.4, -.6, -2), (1, 1, 6), rot=(-.6, 0, 0))
    lamp = head.part("lamp", (-7.4, 14, -5))
    lamp.box(iron, (0, 1.6, -1), (.8, .8, 3))
    lamp.lathe(iron, (0, 0, -2.6), [(2.2, .6), (1.2, 1.9)], n=6, caps="u")
    lamp.box(glow(LAMPLIGHT, .06, .6), (0, -.4, -2.6), (2.2, 3, 2.2), foot=(.7, .7))
    # Post it has not been in to collect, and what has grown out of the step.
    beard = head.part("beard", (0, -.4, -6.4))
    for i in range(11):
        x = (i - 5) * 1.25
        b = beard.part("hair%d" % i, (x, 0, .3 * (i % 3)))
        b.rope(bark if i % 3 else grown, [(0, 0, 0), (.3 * (i % 2 * 2 - 1), -3, -.5), (-.2, -6 - i * 5 % 4, 0), (.4, -9 - i * 7 % 6 + abs(i - 5) * .8, .5)], .8, .4)
    # Arms, and hands made of lamps.
    for s, n_ in SIDES:
        a = roof.part("arm" + n_, (s * 18, 0, 0))
        a.lathe(metal(COPPER, .4), (0, 0, 0), [(3.4, 4.2), (-3.4, 4.2)], n=8, caps="ud", rot=(0, 0, PI / 2))
        # Pylon.
        for x in (-1, 1):
            for z in (-1, 1):
                a.box(iron, (x * 2.2, -9, z * 2.2), (1, 19, 1))
        for k in range(5):
            for z in (-1, 1):
                a.box(iron, (0, -3 - k * 3.4, z * 2.2), (.8, 5.6, .6), rot=(0, 0, (1 if k % 2 else -1) * .9))
                a.box(iron, (z * 2.2, -3 - k * 3.4, 0), (.6, 5.6, .8), rot=((1 if k % 2 else -1) * .9, 0, 0))
        a.rope(sinew, [(0, 0, 0), (s * .8, -6, .6), (-s * .6, -12, -.4), (0, -19, 0)], 1.7, .8)
        a.rope(bark, [(s * 2.4, 1, 1), (s * 3.2, -7, -1.6), (s * 1.4, -13, -3), (-s * 2.6, -18, -2)], 1.2, .6)
        f = a.part("fore" + n_, (0, -19, 0))
        f.lathe(metal(COPPER, .4), (0, 0, 0), [(3.2, 3.8), (-3.2, 3.8)], n=8, caps="ud", rot=(0, 0, PI / 2))
        # A terrace, end on.
        f.box(bricks(), (0, -9.4, 0), (8, 14, 8))
        f.box(panes(.6, 2.4, 3.4), (0, -9.4, -4.1), (7, 13, .3), skip="sweud")
        f.box(panes(.4, 2.4, 3.4), (s * 4.1, -9.4, 0), (.3, 13, 7), skip="nsud" + ("w" if s > 0 else "e"))
        f.box(trim, (0, -2.4, 0), (9.4, 1.4, 9.4))
        f.box(trim, (0, -16.6, 0), (9, 1.6, 9))
        f.box(grown, (-s * 4.4, -13, 1), (1.6, 7, 5), top=(.6, .6))
        h = f.part("hand" + n_, (0, -18, 0))
        h.box(sinew, (0, -.6, 0), (6, 3, 6))
        h.box(slab(.2), (0, -3.6, 0), (10, 5, 5.4), top=(.7, .9))
        h.lathe(iron, (0, -3.6, 2.8), [(.6, 3.4), (-.3, 3.6)], n=8, caps="u", rot=(PI / 2, 0, 0))
        for i in range(5):
            thumb = i == 4
            j = h.part("fin%s%d" % (n_, i), (-s * 4.6, -2.6, -1) if thumb else ((i - 1.5) * 2.8, -6, 0), (-.35, 0, -s * 1.0) if thumb else (-.12, 0, (i - 1.5) * .13))
            j.box(sinew, (0, 0, 0), (2.2, 2, 2.2))
            long = 6 if thumb else 8.4 - abs(i - 1.5)
            j.box(iron, (0, -long / 2, 0), (1.3, long, 1.3))
            j.lathe(iron, (0, -1.8, 0), [(.5, 1.1), (-.5, 1.1)], n=6, caps="ud")
            t = j.part("tip%s%d" % (n_, i), (0, -long, 0), (-.5, 0, 0))
            t.lathe(iron, (0, 0, 0), [(.8, 1.1), (-.8, 1.1)], n=6, caps="ud", rot=(0, 0, PI / 2))
            t.box(iron, (0, -2.6, 0), (1, 5, 1))
            t.lathe(metal(CAST, .3), (0, -5, 0), [(.8, .9), (-.6, 2.2)], n=6, caps="ud")
            t.box(glow(LAMPLIGHT, .03, .6), (0, -7, 0), (2.4, 3, 2.4), foot=(.6, .6))

# ---------------------------------------------------------------- what they throw, and what they put on the floor

@model
def boss_props(m):
    """Every piece stands on the floor at the origin and is drawn by itself, by client/render/BossProps."""
    m.fire = (255, 190, 100)
    at = (0, 0, 0)
    iron, trim, red = metal(CAST, .3), metal(STEEL, .1, 1.2, .14), enamel(ramp("#3a0a08", "#701410", "#aa241a", "#d8432f", "#f07a58"), .35)
    # The Head Chef: the drawer, and the top shelf.
    k = m.part("knife", at)
    k.box(metal(ramp("#354044", "#52605f", "#77857f", "#a3aea3", "#d3d9c9", "#f4f6ea"), .05, 1.2, .12), (0, 6.6, 0), (3.6, 14, 1), top=(.2, 1), lean=(-1.2, 0))
    k.box(trim, (0, -.6, 0), (4, 1.4, 1.8))
    k.box(HANDLE, (0, -4, 0), (2.4, 7, 2))
    f = m.part("fork", at)
    f.box(BLADE, (0, 1, 0), (1.6, 8, 1.2))
    f.box(BLADE, (0, 5.6, 0), (6, 1.8, 1.2))
    for i in (-1, 0, 1):
        f.box(BLADE, (i * 2.3, 10, 0), (1.3, 8, 1.1), top=(.6, .6))
    t = m.part("tooth", at)
    t.box(RIM, (0, 0, 0), (5.4, 4, 4.4), top=(.9, .8))
    t.box(INSIDE, (0, .6, 1.8), (4.8, 3.6, 1.4))
    t.box(hide(PITH, 0, bright=.12), (0, 7, 0), (2.6, 11, 2.2), top=(.2, .2), lean=(0, 1.6))
    p = m.part("pan", at)
    p.lathe(metal(CAST, .1), (0, 1.4, 0), [(1.6, 6), (-1.4, 5)], n=10, caps="d", inside=metal(CAST, .1))
    p.box(iron, (0, 2, -10), (1.6, 1.2, 9))
    p = m.part("pot", at)
    p.lathe(metal(COPPER, .1, 1.1, .2), (0, 0, 0), [(8, 5), (0, 4.6)], n=10, caps="d", inside=metal(CAST, .1))
    p.lathe(metal(COPPER, 0, 1.2), (0, 0, 0), [(8.6, 5.4), (7.6, 5.4)], n=10, caps="ud")
    for s in (-1, 1):
        p.box(iron, (s * 5.8, 6, 0), (1.4, 1.2, 4))
    p.box(flesh(), (0, 7.4, 0), (6.6, .6, 6.6))
    p.box(hide(LEAF, 0, bright=.1), (1.4, 8.6, 1), (1.2, 4, 1.2), rot=(.3, 0, -.4))
    p = m.part("plates", at)
    for i in range(5):
        p.lathe(enamel(WHITE, .05, WHITE) if i % 2 else enamel(CREAM, .05, CREAM), (.4 * (i % 3 - 1), i * 1.5, .3 * (i % 2)), [(1.2, 5), (0, 3)], n=10, caps="ud")
    j = m.part("jet", at)
    for i, (x, z, h) in enumerate(((0, 0, 13), (2.4, 1, 8), (-2.4, -.8, 9), (.6, -2.4, 7), (-.8, 2.4, 6))):
        j.box(glow(FIRE, .02, .3), (x, h / 2 - 1, z), (3.4, h, 3.4), top=(.15, .15), rot=(0, i * .7, 0))
    # The Queen: her post, her staff, and her wiring.
    b = m.part("bee", at)
    b.box(fuzz(tips=.04), (0, 0, -1.4), (3.4, 3.2, 3), top=(.8, .8), foot=(.8, .8))
    b.box(enamel(SHELL, 0, SHELL), (0, 0, -3.4), (2.6, 2.4, 1.6))
    for s in (-1, 1):
        b.box(glow(HONEY[3:], .01, .4), (s * 1, .3, -4.3), (1, 1.2, .4))
        w = b.part("beewing" + ("R" if s < 0 else "L"), (s * .8, 1.6, -.8))
        w.sheet(wing(), (s * 3, .2, 1), (5.6, 3.4), rot=(PI / 2, 0, 0))
    for i in range(3):
        b.box(glow(HONEY[2:], .01, .3) if i % 2 == 0 else metal(SHELL, 0), (0, -.2, .8 + i * 1.4), (3.4 - i * .5, 3.2 - i * .5, 1.42))
    b.box(metal(STEEL, 0, 1.3), (0, -.2, 5.2), (.6, .6, 2), axis=2)
    p = m.part("parcel", at)
    card, tape = enamel(ramp("#3a2412", "#5c3c20", "#805a32", "#a57a48", "#c49a62", "#dcb980"), .1, OAK), enamel(HONEY, 0, HONEY)
    p.box(card, (0, 4, 0), (9, 8, 8))
    p.box(tape, (0, 4, 0), (2, 8.3, 8.3))
    p.box(enamel(WHITE, 0, WHITE), (2.6, 5.6, -4.1), (3, 2.4, .3))
    p.box(glow(ramp("#2a8a50", "#7dffa0", "#e8ffe8"), .01, .6), (-3, 2, -4.1), (.9, .9, .4))
    c = m.part("coil", at)
    black = metal(ramp("#0c0b0c", "#1b181a", "#2f2a2b", "#4b4442"), 0, .4)
    c.rope(black, [(-1.4, .8, -5.4), (1.4, 1.6, -2.4), (-1, .9, .6), (1.2, 2, 3), (-1.4, .8, 5.6)], 1.5)
    c.rope(metal(COPPER, 0, 1), [(1.6, .6, -5.4), (-1, 1.4, -2), (1.4, .8, 1.4), (-.8, 1.6, 4), (1.6, .6, 5.6)], .9)
    s_ = m.part("spark", at)
    for i in range(6):
        a = i * 1.05
        s_.box(glow(ramp("#5a7ad0", "#a8d4ff", "#ffffff"), .02, .5), (math.sin(a) * 2, 3 + i % 3 * 2, math.cos(a) * 2), (.8, 7, .8), rot=(math.cos(a * 2) * .8, a, math.sin(a * 3) * .8))
    # The Caretaker: street furniture, post, and somewhere to stand.
    b = m.part("bench", at)
    for s in (-1, 1):
        b.box(iron, (s * 6, 2, 0), (1.2, 4, 5))
        b.box(iron, (s * 6, 6, 2), (1.2, 6, 1.2), rot=(-.2, 0, 0))
    for i in range(3):
        b.box(wood(OAK, 1.2), (0, 4.4, -1.8 + i * 1.8), (15, .9, 1.4))
        b.box(wood(OAK, 1.2), (0, 5.8 + i * 1.6, 2.4 + i * .3), (15, 1.3, .8))
    b = m.part("bin", at)
    b.lathe(enamel(HOUSE, .5), (0, 0, 0), [(9, 3.6), (0, 3.2)], n=8, caps="d", inside=dark())
    b.lathe(enamel(HOUSE, .4), (0, 9.4, 0), [(2.4, 1), (0, 4)], n=8, caps="ud")
    b = m.part("postbox", at)
    b.lathe(red, (0, 0, 0), [(12, 3.6), (0, 3.6)], n=8)
    b.lathe(red, (0, 12, 0), [(2, 1), (.6, 4), (-.4, 4)], n=8, caps="ud")
    b.lathe(iron, (0, 0, 0), [(1.4, 4), (0, 4)], n=8, caps="ud")
    b.box(dark(), (0, 9.6, -3.4), (4, .9, .6))
    b.box(enamel(WHITE, 0, WHITE), (0, 6.6, -3.4), (3, 3, .5))
    b = m.part("letter", at)
    paper = enamel(ramp("#7c7459", "#a99f7c", "#cfc5a6", "#e6ddc0", "#f7f0d8"), 0, CREAM)
    b.box(paper, (0, 0, 0), (7.4, 5, .8))
    for s in (-1, 1):
        b.box(enamel(CREAM, 0, CREAM), (s * 1.8, .9, -.5), (4, .5, .3), rot=(0, 0, s * .52))
    b.box(glow(ramp("#a01812", "#ff4a30", "#ffc0a0"), .01, .5), (0, -.2, -.6), (1.6, 1.6, .5))
    l = m.part("lamp", at)
    bark = hide(BARK, .4, long=7)
    for i in range(6):
        a = i * PI / 3 + .3
        l.rope(bark, [(0, 2, 0), (math.sin(a) * 3, 1, math.cos(a) * 3), (math.sin(a + .3) * 7, -.6, math.cos(a + .3) * 7)], 1.4, .5)
    l.lathe(iron, (0, 0, 0), [(24, .8), (6, 1), (5, 2), (0, 2.4)], n=8)
    l.rope(iron, [(0, 24, 0), (0, 27, -1), (0, 28, -4), (0, 26.6, -6.4)], .9)
    l.lathe(metal(CAST, .2), (0, 25, -6.6), [(1.8, .9), (0, 3.4)], n=8, caps="u")
    l.box(glow(LAMPLIGHT, .05, .6), (0, 23.4, -6.6), (3.4, 3.4, 3.4), foot=(.6, .6))


# ---------------------------------------------------------------- the loudspeaker

HAZARD = ramp("#4a340a", "#8a640e", "#c99618", "#f2c33a", "#ffe58a")


@model
def anchor(m):
    """What the city makes its announcements with. The horns have come into flower and it will not be told. It is a thing to be
    broken and has to say so: striped like plant that nobody should touch, lit red on top, and nothing about it that could walk."""
    m.fire = (255, 90, 60)
    iron, stripe, petal = metal(CAST, .35), enamel(HAZARD, .35, stripes=ramp("#0c0b0b", "#171515", "#262322", "#3a3532")), hide(ramp("#3a0610", "#7a0f1c", "#b81f28", "#e2432f", "#f78550", "#ffc58a"), .2, long=4, bright=.08)
    base = m.part("base", (0, 0, 0))
    base.box(stripe, (0, 1.8, 0), (9, 3.6, 9))
    base.box(slab(.4), (0, .5, 0), (11.4, 1, 11.4))
    bark = hide(BARK, .4, long=7)
    for i in range(7):
        a = i * .9 + .2
        base.rope(bark if i % 2 else hide(LEAF, .3), [(math.sin(a) * 2, 4.4, math.cos(a) * 2), (math.sin(a) * 5.4, 3.4, math.cos(a) * 5.4), (math.sin(a + .2) * 7.4, .4, math.cos(a + .2) * 7.4), (math.sin(a + .5) * 9, .3, math.cos(a + .5) * 9)], 1, .5)
    pole = base.part("pole", (0, 3.6, 0))
    pole.box(iron, (0, 6, 0), (2.4, 12, 2.4))
    for y in (2.4, 7.6):
        pole.box(stripe, (0, y, 0), (3, 1.8, 3))
    pole.rope(hide(LEAF, .3), [(math.sin(i * 1.0) * 1.9, i * 1.35, math.cos(i * 1.0) * 1.9) for i in range(9)], .8, .7)
    head = pole.part("top", (0, 12, 0))
    head.box(stripe, (0, 0, 0), (4.6, 3.4, 4.6))
    for i in range(4):
        a = i * PI / 2 + PI / 4
        y = 1.2 if i % 2 else -1.6
        h = head.part("horn%d" % i, (-math.sin(a) * 2, y, -math.cos(a) * 2), (.12 if i % 2 else .02, a, 0))
        h.lathe(metal(STEEL, .15, 1.1), (0, 0, 0), [(6, 3.5), (4.6, 2.4), (2.4, 1.5), (0, 1.2)], n=8, rot=(PI / 2, 0, 0), inside=flesh(bright=.02))
        h.box(flesh(bright=-.06), (0, 0, -2.8), (2.4, 2.4, .5))
        v = h.part("voice%d" % i, (0, 0, -3.4))
        v.box(glow(ramp("#a01812", "#ff4a30", "#ffc0a0"), .02, .5), (0, 0, 0), (1.6, 1.6, .8))
        for k in range(8):
            b = k * PI / 4
            q = h.part("petal%d_%d" % (i, k), (math.sin(b) * 2.8, math.cos(b) * 2.8, -5.6), (0, 0, b))
            q.box(petal, (0, 1.9, -.5), (2.7, 4, .7), rot=(.5, 0, 0), top=(.7, 1), axis=1)
            q.box(petal, (0, 4.5, -1.3), (1.9, 2.2, .6), rot=(-.25, 0, 0), top=(.4, 1), axis=1)
    lamp = head.part("lamp", (0, 2, 0))
    lamp.box(iron, (0, .3, 0), (3.6, .8, 3.6))
    lamp.box(glow(ramp("#a01812", "#ff4a30", "#ffc0a0"), .05, .5), (0, 2, 0), (2.4, 2.8, 2.4), top=(.7, .7))
    for x in (-1, 1):
        lamp.box(iron, (x * 1.5, 2, 0), (.5, 3.2, .5))
        lamp.box(iron, (0, 2, x * 1.5), (.5, 3.2, .5))
    lamp.box(iron, (0, 3.8, 0), (3.4, .6, 3.4))
    # Where it has been broken open. Shown as it comes to that.
    for i in range(3):
        w = head.part("wire%d" % i, ((i - 1) * 1.6, 1, (i % 2) * 1.6 - .8), (.2 * i, 2.1 * i, 0))
        w.rope(metal((COPPER, SHELL, HONEY)[i], 0, .8), [(0, 0, 0), (1.6, 2.4, .4), (3.4, 1.4, 0), (4.2, -2, .4)], .5)
        w.box(glow(ramp("#5a7ad0", "#a8d4ff", "#ffffff"), .02, .5), (4.2, -2.6, .4), (.9, 1.6, .9))


def write():
    for name in MODELS:
        sculpt.export(MODELS[name]())
