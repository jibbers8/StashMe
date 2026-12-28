"""The Groundskeeper: a ride-on mower, whoever was driving it, and the hedge they were both left under. Made as in bosses.py, and
twice the size of everything else in the same way: one unit is an eighth of a block, and the front is -z.

The game moves parts by name, in client/render/Groundskeeper.java. Rename a part here and there together.
"""
import math

import numpy as np

from . import sculpt
from .bosses import BARK, CAST, COPPER, CREAM, GULLET, HONEY, LAMPLIGHT, LEAF, PI, PITH, STEEL, WHITE, enamel, flesh, glow, hide, metal, picture
from .common import OAK, ramp
from .mobs import SIDES, build
from .sculpt import ramp_pick
from .stuff import dark, draw, lay, wood

MODELS = {}
BOX = ramp("#07150f", "#0e2617", "#17391f", "#245428", "#3a7532", "#5f9c40", "#9cc75c")
RED = ramp("#26080a", "#4c1012", "#7c1c18", "#ab3020", "#cf5330", "#ea8a55")
CLUB = ramp("#0c1f1a", "#15382c", "#1f5540", "#317a58", "#5ba57c")
STRAW = ramp("#4a3516", "#7a5a26", "#ab8439", "#d3ae58", "#ecd283", "#fbefb8")
CANVAS = ramp("#26241a", "#454130", "#6b654b", "#928a68", "#b8ae88", "#d8d0ac")


def model(f):
    def make():
        m = build(f)
        m.trace = sculpt.trace_all
        return m
    MODELS[f.__name__] = make
    return f


# ---------------------------------------------------------------- what it is made of

def clipped(r=BOX, bright=0., pale=.22):
    """Box hedge that has been cut every day for a hundred years. Small tight leaves, and along every edge the pale of this morning's cut."""
    def f(s):
        leaf = s.speck(1, 3)
        v = s.shade(.2) + bright + (leaf - .5) * .34 + (s.speck(.5, 4) - .5) * .16 + (s.noise(5, 5) - .5) * .14
        v = np.where(s.speck(1, 9) > .87, v - .24, v)
        v = np.where((s.edge < .55) & (s.speck(.5, 7) > .3), v + pale, v)
        return ramp_pick(r, v)
    return draw(f)


def coach(r=RED, chip=.45, line=CREAM, inset=1.2):
    """Paint with a line round it, put on by hand by somebody proud of it."""
    def f(s):
        v = s.shade(.8) + .06 + (s.noise(7) - .5) * .20 + (s.speck(.5, 3) - .5) * .05
        c = ramp_pick(r, v)
        if min(s.w, s.h) > 4:
            c = lay(c, (s.edge > inset) & (s.edge < inset + .5), ramp_pick(line, v + .10))
        off = s.noise(3.4, 21) * .75 + s.noise(1.2, 22) * .25 + np.clip(.9 - s.edge, 0, 1) * .30 + (1 - s.ao) * .14
        c = lay(c, off > 1.06 - chip * .5, ramp_pick(ramp("#1a0d08", "#341a0f", "#5a2e18", "#824a25"), v + .05))
        return lay(c, off > 1.17 - chip * .5, ramp_pick(BOX, v + .15))
    return draw(f)


def blazer():
    """Club colours. The seams went long ago, and what is inside shows through them."""
    def f(s):
        v = s.shade(.4) + .04 + (s.noise(5, 5) - .5) * .20 + (s.speck(.5, 3) - .5) * .10
        stripe = np.floor(s.x / 1.5).astype(int) % 2 == 0
        c = np.where(stripe[..., None], ramp_pick(CREAM, v + .10), ramp_pick(CLUB, v + .06))
        torn = s.noise(3.2, 31) * .8 + s.noise(1.2, 32) * .2 + (s.edge < 1) * .08
        c = lay(c, torn > .68, ramp_pick(BOX, v + (s.speck(1, 6) - .5) * .4))
        return lay(c, (torn > .655) & (torn <= .68), ramp_pick(CREAM, v - .3))
    return draw(f)


def canvas(seam=6.):
    def f(s):
        v = s.shade(.4) + .02 + (s.noise(6, 5) - .5) * .22 + ((np.floor(s.x * 2) + np.floor(s.y * 2)) % 2 - .5) * .06
        v = np.where(s.x % seam < .5, v - .20, np.where(s.x % seam < 1, v + .08, v))
        c = ramp_pick(CANVAS, v)
        # Juice.
        return lay(c, s.noise(4, 12) * .7 + (1 - s.ao) * .25 + s.speck(.5, 13) * .12 > .70, ramp_pick(LEAF, v - .10))
    return draw(f)


def section():
    """Where the shears went through more than hedge. Everything that was in there is still working."""
    def f(s):
        q = s.noise(5, 5) * .5 + np.clip(s.edge / 5., 0, 1) * .75
        v = s.shade(.1) + (s.noise(3, 6) - .5) * .20 + (s.speck(.5, 3) - .5) * .06
        c = ramp_pick(PITH, v + .16)
        c = lay(c, q > .42, ramp_pick(GULLET, v + np.where((s.edge + s.noise(3, 9) * 2) % 1.6 < .5, -.14, .10)))
        # Vessels, end on: green ones, and ones of copper.
        gx, gy = np.floor(s.x / 3), np.floor(s.y / 3)
        k = (gx * 7 + gy * 13 + s.seed) % 5
        d = np.hypot(s.x % 3 - 1.5, s.y % 3 - 1.5)
        on = (q > .5) & (k < 2) & (s.edge > 1.4)
        c = lay(c, on & (d < 1.25), ramp_pick(COPPER, v + .30))
        return lay(c, on & (d < .62), ramp_pick(GULLET, v - .42))
    return draw(f)


GREEN, FRESH = clipped(), clipped(ramp("#17391f", "#245428", "#3a7532", "#5f9c40", "#8cbf55", "#c6e37e"), .04, .12)
IRON, BRIGHT, BRASS, PAINT = metal(CAST, .3), metal(STEEL, .06, 1.2, .16), metal(HONEY, 0, 1.1), coach()
STICK = hide(BARK, .3, long=7)
KEEP = ["#..#.###.###.###...##..###.###.", "#.#..#...#...#.#..#..#.#...#...", "##...##..##..###..#..#.##..##..", "#.#..#...#...#....#..#.#...#...", "#..#.###.###.#.....##..#...#..."]


def ball(p, at, r, mat=GREEN, n=8, flat=0.):
    """Clipped round, as near as shears will go: flat faces, and flat on top if it is one that has something standing on it."""
    ys = [1, .86, .52, 0, -.52, -.86, -1]
    rings = [(min(y, 1 - flat) * r, math.sqrt(max(0, 1 - min(y, 1 - flat) ** 2)) * r + (.12 * r if y in (1, -1) else 0)) for y in ys]
    p.lathe(mat, at, rings, n=n, caps="ud")


def shear(p, s):
    """Half of a pair of shears, point up. s says which half: the edge is on the inside."""
    p.box(BRIGHT, (-s * .4, 17, 0), (6.2, 30, 1), top=(.24, .8), lean=(s * 1.6, 0), axis=1)
    p.box(metal(ramp("#4a5a3a", "#7c9460", "#b4c690", "#eef4d4"), 0, 1.2), (-s * 3.4, 16.6, 0), (.9, 28.6, .5), lean=(s * 3.9, 0), top=(.5, 1), axis=1)
    p.box(metal(CAST, .25), (s * .9, 15, 0), (1.4, 25, 1.9), top=(.7, .8), lean=(s * .7, 0), axis=1)
    p.box(IRON, (0, 1.4, 0), (5.6, 3.4, 2.6), top=(.9, .7))
    # Half of the pivot. The other half is on the other arm.
    p.lathe(BRASS, (-s * 1.8, 3, 0), [(1.7, 1.5), (-1.7, 1.5)], n=8, caps="ud", rot=(PI / 2, 0, 0))
    p.lathe(IRON, (-s * 1.8, 3, 0), [(2.1, .7), (-2.1, .7)], n=6, caps="ud", rot=(PI / 2, 0, 0))
    p.lathe(wood(OAK, wear=.8), (0, -4, 0), [(4.4, 1.3), (1, 1.6), (-7, 1.5), (-8.6, 1.9)], n=6, caps="ud")


def weed(p, k, high, flower):
    """What was never allowed. Long, soft, leaning every way."""
    blade = hide(ramp("#1f4a22", "#357030", "#5a9c3c", "#8cc850", "#c8ec7c"), 0, long=8, bright=.10)
    for i in range(5):
        a = i * 1.257 + k
        q = p.part("%s_b%d" % (p.name, i), (0, 0, 0), (0, a, 0))
        h = high * (.6 + .4 * ((i * 7 + k * 3) % 5) / 4.)
        q.box(blade, (0, h * .28, -.8), (1.5, h * .58, .5), rot=(-.22, 0, 0), axis=1)
        q.box(blade, (0, h * .74, -h * .28), (1.1, h * .46, .5), rot=(-.75, 0, 0), top=(.2, 1), axis=1)
    if flower:
        daisy(p, (0, high * 1.05, 0), 1. + .25 * (k % 3), high)


def daisy(p, at, k, stalk):
    q = p.part("face" + p.name, at, (-.5, p.model.parts.index(p) * .9 % 1.2 - .6, 0))
    p.box(hide(LEAF, 0, bright=.14), (0, stalk * .5, 0), (.8, stalk * 1.05, .8), axis=1)
    petal = glow(ramp("#8f8c80", "#b4b0a2", "#d6d2c2", "#efeada"), .01, .40)
    for i in range(10):
        q.box(petal, (math.sin(i * PI / 5) * 2.5 * k, math.cos(i * PI / 5) * 2.5 * k, 0), (1.25 * k, 3 * k, .5), rot=(0, 0, i * PI / 5), axis=1)
    q.lathe(glow(ramp("#a05a0a", "#e8a01c", "#ffd850", "#fff2a8"), .01, .5), (0, 0, -.3), [(.7, 1.35 * k), (-.7, 1.5 * k)], n=8, caps="ud", rot=(-PI / 2, 0, 0))
    return q


@model
def groundskeeper(m):
    """It was never told to stop, so it has not. The reel is its mouth, the roller its haunches, and the shears were too long to put down."""
    m.fire = (255, 190, 90)
    body = m.part("body", (0, 0, 0))
    frame = body.part("frame", (0, 9, 0))
    # ---- the mower
    frame.box(IRON, (0, 1, 1), (22, 3, 26))
    frame.box(PAINT, (0, 5, 2), (25, 6, 21))
    frame.box(IRON, (0, 8.6, 2), (26.4, 1.2, 22.4))
    for s, _ in SIDES:
        frame.box(PAINT, (s * 14.4, 2.6, -4), (4.4, 6.4, 14), top=(.9, .8))
        frame.box(BRASS, (s * 13.2, 6.2, -10.6), (1.6, 1.6, 3))
        # What it breathes through.
        for i in range(4):
            frame.box(dark(), (s * 12.7, 5.4, 4.4 + i * 2), (.3, 3.6, .9))
        frame.box(metal(STEEL, .2), (s * 15.4, 1.6, -9), (1.4, 9, 13), top=(1, .7), foot=(1, .8))
        # And what it steers with now, going down through the paint.
        frame.rope(STICK, [(s * 12, 9, 6), (s * 14.6, 7, 4), (s * 14.4, 2, 7), (s * 12.6, -2.4, 10)], 1.6, .8)
        frame.rope(STICK, [(s * 9, 9, -7), (s * 10.6, 7.6, -10), (s * 13.4, 3.4, -11.4), (s * 14.6, -1, -12.4)], 1.3, .6)
    for i in range(3):
        frame.rope(metal(ramp("#0c0b0c", "#1b181a", "#2f2a2b", "#4b4442"), 0, .3), [(-9 + i * 1.6, 3, 12.6), (-10 + i, -.6, 14), (-6 + i * 3, -2, 12.6), (-3 + i * 3, 2, 12.4)], .7)
    pipe = frame.part("pipe", (13.6, 9, 9), (-.10, 0, -.22))
    pipe.lathe(metal(COPPER, .3), (0, 0, 0), [(10, 1.5), (0, 1.8)], n=8, caps="u")
    pipe.lathe(IRON, (0, 0, 0), [(8, 2.5), (2, 2.5)], n=8, caps="ud")
    flap = pipe.part("flap", (0, 10.2, 1.4))
    flap.box(BRASS, (0, .2, -1.4), (3.4, .5, 3.4))
    # The mouth: gullet behind, reel in front, and a lip under it that everything is cut against.
    maw = frame.part("maw", (0, -1, -11))
    maw.box(flesh(bright=.02), (0, 2.4, 1), (27, 11, 1.4), skip="s")
    maw.box(flesh(bright=-.02), (0, -3.4, -2), (27, 1, 6))
    for i in range(3):
        maw.box(glow(ramp("#5a1206", "#a82c0a", "#e8641a", "#ffd070"), .03, .5), (i * 7 - 7, 3.2, .2), (4.4, 1.6, .5))
    lip = maw.part("lip", (0, -4.4, -2))
    lip.box(BRIGHT, (0, 0, -4), (30, 1, 6))
    for i in range(12):
        lip.box(BRIGHT, ((i - 5.5) * 2.5, .1, -8.2), (2.2, .8, 3.4), foot=(1, 1), rot=(PI / 2, 0, 0), top=(.15, 1))
    reel = maw.part("reel", (0, 1.4, -6.6))
    reel.lathe(IRON, (0, 0, 0), [(15.4, 1.3), (-15.4, 1.3)], n=8, rot=(0, 0, PI / 2))
    for x in (-14.4, -5, 5, 14.4):
        reel.lathe(metal(CAST, .1), (x, 0, 0), [(.5, 4.6), (-.5, 4.6)], n=10, caps="ud", rot=(0, 0, PI / 2))
    for k in range(6):
        for j in range(6):
            a = k * PI / 3 + (j - 2.5) * .24
            x = (j - 2.5) * 4.9
            reel.box(BRIGHT, (x, math.cos(a) * 4.7, math.sin(a) * 4.7), (5.1, 2.4, .7), rot=(a, 0, 0), axis=0)
    cowl = frame.part("cowl", (0, 7, -10.4))
    for i in range(4):
        a = i * .42
        cowl.box(PAINT, (0, 1.2 - i * .1 - (1 - math.cos(a)) * 9, -2 - math.sin(a) * 9.6), (33, 1.4, 4.6), rot=(-a, 0, 0), axis=0)
    cowl.box(BRASS, (0, -6.6, -11.6), (34, 1.2, 1.2))
    for s, _ in SIDES:
        cowl.box(PAINT, (s * 16.6, -2.6, -5.6), (1.4, 8, 12), top=(1, .5), axis=2)
    ink = picture([r.replace("#", "k") for r in KEEP], {"k": "#f0e6c0"}, "u", (5, 2))
    cowl.box(metal(ramp("#0f0d0c", "#1c1a18", "#2c2826", "#3f3a36"), 0, 1), (0, .1, -11.7), (21, .8, 4.6), rot=(.84, 0, 0), ink=ink)
    # The roller. All the weight is on it, and it leaves the stripe.
    roll = frame.part("roller", (0, -1.2, 15.4))
    drum = metal(STEEL, .12, 1., 0)
    roll.lathe(drum, (0, 0, 0), [(13, 7.4), (6.4, 7.8), (0, 7.8), (-6.4, 7.8), (-13, 7.4)], n=12, caps="ud", rot=(0, 0, PI / 2))
    for i in range(12):
        a = i * PI / 6
        for x in (-6.6, 6.6):
            roll.box(wood(OAK, wear=1), (x, math.cos(a) * 7.7, math.sin(a) * 7.7), (12, .8, 1.5), rot=(a, 0, 0), axis=0)
    for x in (-13.4, 0, 13.4):
        roll.lathe(metal(CAST, .2), (x, 0, 0), [(.7, 8.4), (-.7, 8.4)], n=12, caps="ud", rot=(0, 0, PI / 2))
    for s, _ in SIDES:
        frame.box(IRON, (s * 15, 1.4, 13), (1.6, 3, 12), rot=(.18, 0, 0))
        frame.lathe(BRASS, (s * 16, -1.2, 15.4), [(1, 2.2), (-1, 2.2)], n=8, caps="ud", rot=(0, 0, PI / 2))

    # ---- the hedge. It has been cut to the shape of something, and nobody remembers what.
    hedge = body.part("hedge", (0, 17.4, 4))
    hedge.box(GREEN, (0, 3, 1), (28, 7, 24), foot=(.84, .9))
    hedge.box(GREEN, (0, 9.6, 2), (30, 6.4, 27))
    hedge.box(GREEN, (0, 14.8, 3), (24, 4.4, 20), foot=(1.12, 1.1))
    hedge.box(FRESH, (0, 17.2, 3), (22.6, .7, 18.6))
    for s, _ in SIDES:
        # Haunches over the roller, and withers over the wheels, higher in front as a bull has them.
        hedge.box(GREEN, (s * 13.6, 8.6, 12), (9, 13, 12), foot=(.8, .8))
        hedge.box(FRESH, (s * 13.6, 15.4, 12), (8, .8, 10.8))
        hedge.box(GREEN, (s * 12.2, 9.4, -10.4), (10, 13, 10), foot=(.75, .8), lean=(-s * 1, 1.5))
        hedge.box(GREEN, (s * 11, 17.4, -8.4), (8, 3.4, 8.6), foot=(1.15, 1.15), lean=(-s * .8, .8))
        hedge.box(FRESH, (s * 10.4, 19.3, -7.6), (6.6, .7, 7.4))
        # There was a competition.
        for y, r in ((19, 3.6), (23.4, 2.9), (27, 2.2)):
            hedge.lathe(GREEN, (s * 13.6, y, 12.4), [(1.5, r * .7), (.9, r), (-.9, r), (-1.5, r * .7)], n=8, caps="ud")
        hedge.lathe(STICK, (s * 13.6, 21, 12.4), [(9, .7), (-6, .8)], n=6, caps="u")
        ball(hedge, (s * 13.6, 30.6, 12.4), 2)
        # The side came out too far, so it was brought in. What was in there has not stopped.
        hedge.box(section(), (s * 14.9, 8, .4), (1.4, 10, 13.4), skip="e" if s < 0 else "w")
        for y, z in ((10.4, -2.4), (6.6, 3)):
            hedge.box(glow(ramp("#a05a0a", "#e8901c", "#ffc84a"), .01, .4), (s * 15.8, y - 2, z), (.6, 4.6, .8), foot=(1, 1.5), axis=1)
        hedge.rope(metal(COPPER, .2), [(s * 14.8, 11, 3.4), (s * 17.4, 10.6, 3.8), (s * 17.6, 5, 5.4), (s * 14.4, .4, 6)], .8)
    hedge.box(GREEN, (0, 6, -10.8), (15, 10, 8), foot=(.75, .8))
    hedge.box(flesh(bright=-.02), (0, 1.6, -12.4), (9, 4, 4), foot=(.8, .8))
    # Checked every morning.
    level = hedge.part("level", (-6, 17.4, 9.6), (0, .16, 0))
    level.box(coach(HONEY, .1, CAST), (0, .9, 0), (11, 1.8, 1.9))
    level.box(glow(ramp("#5a9c1c", "#a8e03c", "#dcff8c"), .01, .5), (0, 1.6, 0), (3.6, .9, 1.3))
    level.part("bubble", (0, 2.1, 0)).box(glow(WHITE, 0, .8), (0, 0, 0), (1, .5, .9))
    # What it has cut. It has nowhere to put it, and does not like to waste it.
    bag = hedge.part("bag", (0, 8, 14.6))
    bag.box(canvas(), (0, 1, 5), (21, 15, 10), top=(.86, .7), axis=1)
    bag.box(canvas(), (0, -.6, 11.4), (17, 12, 5), top=(.8, .5), foot=(.8, .7), axis=1)
    bag.box(FRESH, (0, 8.9, 4.6), (16, 2.2, 6.4), top=(.7, .6))
    for y in (4.6, -3):
        bag.box(metal(COPPER, .2), (0, y, 5.4), (21.8, .9, 10.8))
    for s, _ in SIDES:
        bag.box(BRASS, (s * 6, 8.4, 1), (1.2, 3.4, 1.2))
        bag.rope(metal(CAST, .1), [(s * 6, 9.8, 1), (s * 6, 11.4, -2), (s * 7, 9.4, -5)], .6)
    for i in range(6):
        c = bag.part("crop%d" % i, ((i - 2.5) * 2.7, 9.6, 4 + i % 2 * 2), (0, i * 1.1, (i - 2.5) * -.14))
        c.box(hide(ramp("#245428", "#4a8a38", "#86bc50", "#c6e37e"), 0, long=6, bright=.05), (0, 2.2, 0), (.9, 5 + i % 3, .5), top=(.3, 1), rot=(.2, 0, 0), axis=1)

    # ---- whoever it was
    seat = hedge.part("seat", (0, 17.6, 1))
    seat.box(IRON, (0, 1.4, 1.4), (13, 1.6, 11), foot=(.8, .8))
    seat.box(PAINT, (0, 5.4, 6.4), (12, 7, 1.4), rot=(.14, 0, 0), top=(.8, 1))
    for s, _ in SIDES:
        # Levers. They used to do something.
        l = seat.part("lever" + _, (s * 8.6, .6, -7), (-.25, 0, 0))
        l.box(metal(STEEL, .1, 1, .2), (0, 3.6, 0), (.8, 7.6, .8))
        l.lathe(enamel(ramp("#1b0a0a", "#5c1714", "#a82c22", "#e86a4c"), .1), (0, 7.8, 0), [(1.2, .7), (.4, 1.3), (-1, .9)], n=8, caps="ud")
    torso = seat.part("torso", (0, 2, 0), (.42, 0, 0))
    torso.box(blazer(), (0, 5, 0), (12.4, 10, 9), top=(1.18, 1.05), axis=1)
    torso.box(blazer(), (0, 11.6, 0), (17, 4, 9.6), top=(.72, .8), axis=1)
    torso.box(GREEN, (0, 6.4, -4.5), (4.4, 11, 1.8), top=(1.5, 1), foot=(.7, 1), axis=1)
    for s, _ in SIDES:
        torso.box(enamel(CLUB, .1, CLUB), (s * 3.2, 9, -5.3), (2.2, 8, .8), rot=(0, 0, s * .22), axis=1)
        torso.box(blazer(), (s * 4.4, .4, -1), (6.4, 5, 10), foot=(1.2, 1.1), axis=1)
    for i in range(3):
        torso.box(BRASS, (1.4, 2.4 + i * 2.6, -5.6), (1, 1, .7))
    torso.box(enamel(ramp("#1b0a0a", "#5c1714", "#a82c22", "#e86a4c"), .1), (-5.6, 9.4, -5.2), (3, 1.7, .6))
    # Best Kept, some year or other.
    torso.lathe(BRASS, (-5.6, 7, -5.4), [(.3, 1.3), (-.3, 1.3)], n=8, caps="ud", rot=(PI / 2, 0, 0))
    # It has been bent over the wheel so long that it has come through at the back.
    for i in range(5):
        torso.box(hide(PITH, .2, bright=.02) if i % 2 else metal(STEEL, .2), (0, 2.2 + i * 2.6, 4.7 + math.sin(i * .8) * .8), (3.4 - i * .3, 1.7, 2.6), rot=(.2, 0, 0))
    neck = torso.part("neck", (0, 13, -1.6), (.30, 0, 0))
    for i in range(4):
        a = i * PI / 2 + .5
        neck.rope(STICK if i % 2 else metal(COPPER, .3), [(math.sin(a) * 2.6, -1.6, math.cos(a) * 2.6), (math.sin(a + .5) * 1.7, 2, math.cos(a + .5) * 1.7), (math.sin(a + 1) * 2, 5, math.cos(a + 1) * 2)], 1.2)
    head = neck.part("head", (0, 4.4, 0), (-.66, 0, 0))
    head.box(GREEN, (0, 6.2, .6), (14.6, 9, 13), top=(.92, .92), foot=(.96, .9))
    head.box(GREEN, (0, .8, 1.4), (12, 3.4, 9.4), foot=(.7, .7))
    # Cut out for it to see and speak by.
    head.box(dark(), (0, 6.6, -6), (12.6, 4.4, 1.2))
    head.box(GREEN, (0, 9.6, -6.6), (14, 2, 3.4), foot=(1, .7))
    head.box(flesh(bright=-.04), (0, 2.6, -4.6), (13, 4.6, 3.4))
    for s, n in SIDES:
        e = head.part("eye" + n, (s * 3.5, 6.5, -6.6))
        e.lathe(BRASS, (0, 0, 0), [(1.1, 2.9), (-1, 2.4)], n=8, caps="d", rot=(-PI / 2, 0, 0))
        e.lathe(dark(), (0, 0, -.6), [(.7, 2.3), (0, 2.3)], n=8, caps="u", rot=(-PI / 2, 0, 0))
        w = e.part("lamp" + n, (0, 0, -1.4))
        w.lathe(glow(LAMPLIGHT, .06, .55), (0, 0, 0), [(.3, 2), (-.3, 2)], n=8, caps="u", rot=(-PI / 2, 0, 0))
        w.box(dark(), (0, 0, -.4), (.8, 2.4, .5))
        r = e.part("red" + n, (0, 0, -1.45))
        r.lathe(glow(ramp("#5a0a06", "#c8200e", "#ff5a30", "#ffc890"), .06, .5), (0, 0, 0), [(.3, 2), (-.3, 2)], n=8, caps="u", rot=(-PI / 2, 0, 0))
        r.box(dark(), (0, 0, -.4), (2.4, .8, .5))
        lid = e.part("lid" + n, (0, 2.6, -1))
        lid.box(GREEN, (0, -.2, -.6), (6, 1.8, 2.4))
    # Two rows of the blades it was sold with, that slide across each other when it talks.
    jaw = head.part("jaw", (0, 2.4, 1))
    for name, d in (("combU", -1), ("combL", 1)):
        c = (head if name == "combU" else jaw).part(name, (0, 3.6 if name == "combU" else -1.6, -7 if name == "combU" else -7.6))
        c.box(BRIGHT, (0, d * -.9, .5), (14.4, .9, 1.6))
        for i in range(8):
            c.box(BRIGHT, ((i - 3.5) * 1.8, d * .5, 0), (1.75, 3, .8), top=(.1, 1) if d > 0 else (1, 1), foot=(1, 1) if d > 0 else (.1, 1), axis=1)
    jaw.box(GREEN, (0, -3.6, -3.8), (14.6, 2.8, 8), foot=(.8, .85))
    jaw.box(flesh(bright=.06), (0, -1.9, -3.6), (13, .8, 7))
    for s, _ in SIDES:
        # Bolted on when it began to drop.
        head.lathe(BRASS, (s * 7.4, 2.6, .8), [(.8, 1.9), (-.8, 1.9)], n=8, caps="ud", rot=(0, 0, PI / 2))
        jaw.box(metal(CAST, .3), (s * 7.5, -1.6, -2), (.9, 5, 1.8), rot=(-.7, 0, 0))
    hat = head.part("hat", (0, 10.7, -.2), (.13, 0, .07))
    straw = hide(STRAW, 0, ribs=1.1, long=6, bright=.10)
    hat.lathe(straw, (0, 0, 0), [(.9, 12), (0, 12)], n=12, caps="ud")
    hat.lathe(straw, (0, 0, 0), [(5.4, 7), (.9, 7.2)], n=12, caps="u")
    hat.lathe(enamel(CLUB, 0, CLUB), (0, 0, 0), [(3.4, 7.4), (.9, 7.5)], n=12, caps="u")
    hat.lathe(enamel(ramp("#5c1714", "#a82c22", "#d8503a"), 0, CREAM), (0, 0, 0), [(2.6, 7.65), (1.8, 7.7)], n=12, caps="ud")
    up = hat.part("shootH", (0, 5, 0))
    daisy(up, (0, 7, -.4), 1.7, 7)

    # ---- the arms, each as long as it needed to be
    for s, n in SIDES:
        a = torso.part("arm%s0" % n, (s * 9.6, 11.6, 0), (-.60, 0, -s * .86))
        a.box(GREEN, (s * .8, 1, 0), (10, 7.4, 11), top=(.86, .86), foot=(.8, .8))
        a.box(FRESH, (s * .8, 5, 0), (8, .7, 9))
        a.rope(STICK, [(0, 0, 0), (s * 1.6, -5, .8), (s * 1.2, -11, .4), (0, -16, 0)], 3.3, .80)
        a.rope(metal(COPPER, .25), [(s * 2.4, -2, -2.4), (s * 3.8, -7, -2), (s * 1.8, -13, -2.6), (0, -16, -1.4)], .9)
        a.lathe(metal(STEEL, 0, .6, shine=.3), (-s * 2.6, -9, .4), [(6, 1), (-6, 1)], n=8)
        a.lathe(PAINT, (-s * 2.6, -5.4, .4), [(3.4, 1.7), (-3.4, 1.7)], n=8, caps="ud")
        a.box(GREEN, (s * 1.3, -8.4, .6), (7.4, 4, 7.4), top=(.85, .85), foot=(.7, .7))
        b = a.part("arm%s1" % n, (0, -16, 0), (-1.10, 0, s * .55))
        b.lathe(metal(CAST, .2), (0, 0, 0), [(2.9, 3), (-2.9, 3)], n=8, caps="ud", rot=(0, 0, PI / 2))
        b.lathe(BRASS, (0, 0, 0), [(3.5, 1.4), (-3.5, 1.4)], n=8, caps="ud", rot=(0, 0, PI / 2))
        b.rope(STICK, [(0, 0, 0), (s * .8, -5, .4), (0, -14, 0)], 2.8, .85)
        b.rope(hide(LEAF, .2, bright=.05), [(math.sin(i * 1.1) * 2.3, -i * 2.1, math.cos(i * 1.1) * 2.3) for i in range(7)], .9, .7)
        b.lathe(blazer(), (0, -9.6, 0), [(3, 3.2), (-1.6, 4)], n=8, caps="ud")
        h = b.part("arm%s2" % n, (0, -14.6, 0))
        for k in range(4):
            # It has not been able to let go.
            h.rope(STICK, [(s * 1.9, .6, k * 1.6 - 2.5), (-s * .6, -1.7 - k * .2, k * 1.7 - 2.6), (-s * 2.5, .2, k * 1.5 - 2.3), (-s * .2, 2.1, k * 1.4 - 2.2)], .95, .7)
        shear(h.part("blade" + n, (0, 0, -1), (1.95, 0, -s * 1.0)), s)

    # ---- everything it has kept down, and how it comes out
    spots = [(-12, 16.6, -4), (10, 17, -5), (-6, 17.6, 9), (8, 17.4, 8), (-16.6, 11, -11), (16.6, 9, 9), (-12, 19, -9), (10, 19, -8), (-17.6, 10, 11), (14, 15, 15), (0, 10, -13), (-12, 15, 9)]
    for i, (x, y, z) in enumerate(spots):
        side = abs(x) > 16
        q = hedge.part("shoot%d" % i, (x, y, z), (0, 0, -.9 * (1 if x > 0 else -1)) if side else (-.3 if z < -10 else 0, 0, 0))
        weed(q, i, 7 + i * 5 % 4 * 1.6, i % 3 != 1)
    for s, n in SIDES:
        q = torso.part("shoot" + n, (s * 7, 13, 2), (0, 0, -s * .4))
        weed(q, 4 + s, 8, s > 0)


@model
def lawn_props(m):
    """What it does to the lawn, for client/render/LawnProps: grass that has been told to stand up, and a set of woods."""
    blade = hide(ramp("#17391f", "#2a6a2c", "#4f9a38", "#86c24a", "#c8ec7c", "#f0fbc0"), 0, long=10, bright=.10)
    for v in range(4):
        r = np.random.RandomState(40 + v)
        t = m.part("tuft%d" % v, (0, 0, 0))
        for i in range(7):
            a, d, h = i * .9 + v, 1.2 + r.rand() * 2.6, 9 + r.rand() * 7
            q = t.part("tuft%d_%d" % (v, i), (math.sin(a) * d, 0, math.cos(a) * d), (0, a, 0))
            q.box(blade, (0, h * .32, 0), (1.7, h * .64, .6), rot=(-.05, 0, 0), axis=1)
            q.box(blade, (0, h * .80, -h * .06), (1.3, h * .42, .5), rot=(-.22, 0, 0), top=(.1, 1), axis=1)
        if v == 3:
            daisy(t, (0, 14, 0), 1, 13)
    w = m.part("wood", (0, 0, 0))
    ball(w, (0, 4, 0), 4.2, enamel(ramp("#0c0708", "#1c0f0e", "#331a14", "#54291b", "#86472a", "#d08a58"), .08, BARK), n=10)
    for s, _ in SIDES:
        w.lathe(enamel(CREAM, .1), (s * 3.9, 4, 0), [(.4, 2.2), (-.4, 2.2)], n=10, caps="ud", rot=(0, 0, PI / 2))
        w.lathe(enamel(CLUB, 0, CLUB), (s * 4.2, 4, 0), [(.35, 1.1), (-.35, 1.1)], n=8, caps="ud", rot=(0, 0, PI / 2))
    j = m.part("jack", (0, 0, 0))
    ball(j, (0, 2, 0), 2, enamel(WHITE, .1, CREAM))
    j.box(glow(ramp("#e8901c", "#ffd070", "#fff2c0"), .05, .6), (0, 4.1, 0), (1.4, .4, 1.4))


def write():
    for name in MODELS:
        sculpt.export(MODELS[name]())
