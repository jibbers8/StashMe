"""The Pump: what keeps the city's pressure up. Half of it was cast and half of it has grown, and it has forgotten which half was
first. Made as in bosses.py: one unit is an eighth of a block, and the front is -z.

The game moves parts by name, in client/render/Pump.java. Rename a part here and there together.
"""
import math

import numpy as np

from . import sculpt
from .bosses import BARK, CAST, COPPER, CREAM, GULLET, HONEY, LEAF, PI, PITH, STEEL, WHITE, enamel, glow, hide, metal, picture
from .common import ramp
from .mobs import SIDES, build
from .sculpt import ramp_pick
from .stuff import dark, draw, lay

MODELS = {}
PAINT = ramp("#071a1d", "#0d2c30", "#15474b", "#226a69", "#3f9188", "#79bba8", "#bfe2cc")
MEAT = ramp("#1a0609", "#380b10", "#611417", "#8e2622", "#b8402f", "#d9704c", "#f4ae82")
RUBBER = ramp("#08080a", "#111114", "#1c1c20", "#2b2a2e", "#444146", "#666068")
SAP = ramp("#a4480a", "#e08a14", "#ffc23c", "#ffe58c", "#fffbe0")
SORE = ramp("#7c0f0c", "#c42a16", "#ff6a2c", "#ffb35c", "#fff0c0")


def model(f):
    def make():
        m = build(f)
        m.trace = sculpt.trace_all
        return m
    MODELS[f.__name__] = make
    return f


# ---------------------------------------------------------------- what it is made of

def muscle(r=MEAT, fat=.12, bright=0., long=13):
    """Long strands wound round it, a skin over them, pale fat along the top of every ridge and sap in the veins."""
    def f(s):
        strand = s.grain(long, 1.1)
        v = s.shade(.35) + bright + (strand - .5) * .52 + (s.noise(6, 5) - .5) * .24
        c = ramp_pick(r, v)
        c = lay(c, (s.noise(3.6, 11) * .8 + strand * .35 > 1.02 - fat * .5), ramp_pick(ramp("#6b3a26", "#a96c42", "#d9a56a", "#f0d49a"), v + .12))
        k = s.cracks(7, 3)
        c = lay(c, k < .035, ramp_pick(ramp("#220810", "#3f101c", "#6a2230"), v + .1))
        return lay(c, s.speck(.5, 8) > .982, ramp_pick(r, v + .40))
    return draw(f)


def casting(r=PAINT, chip=.45, meat=0.):
    """Works paint, forty coats of it, over iron. Where it has come away there is no iron any more."""
    def f(s):
        v = s.shade(.75) + .05 + (s.noise(7) - .5) * .20 + (s.speck(.5, 3) - .5) * .05
        c = ramp_pick(r, v)
        off = s.noise(3.8, 21) * .75 + s.noise(1.2, 22) * .25 + np.clip(.9 - s.edge, 0, 1) * .30 + (1 - s.ao) * .14
        c = lay(c, off > 1.02 - chip * .5, ramp_pick(ramp("#1a0d08", "#341a0f", "#5a2e18", "#824a25"), v + .05))
        c = lay(c, off > 1.10 - chip * .5, ramp_pick(CAST, v))
        if meat:
            q = s.noise(5, 41) * .8 + s.noise(1.6, 42) * .2
            c = lay(c, q > 1 - meat, ramp_pick(MEAT, v + (s.grain(9, 1) - .5) * .5))
            c = lay(c, (q > .965 - meat) & (q <= 1 - meat), ramp_pick(r, v + .34))
        return c
    return draw(f)


def rubber():
    def f(s):
        v = s.shade(.5) + (s.noise(5) - .5) * .16 + (s.speck(.5, 3) - .5) * .05
        c = ramp_pick(RUBBER, v)
        # Perished, and mended from the inside.
        k = s.cracks(5, 3)
        return lay(c, (k < .05) & (s.noise(5, 6) > .55), ramp_pick(MEAT, v + .25))
    return draw(f)


def pipe(r=COPPER, moss=.12):
    """Lagged, and lagged again with bark."""
    def f(s):
        v = s.shade(.7) + (s.noise(5) - .5) * .18 + (s.speck(.5, 3) - .5) * .06
        c = ramp_pick(r, v)
        m = s.noise(4, 21) * .75 + s.speck(.5, 22) * .15 + (1 - s.ao) * .3
        c = lay(c, m > .98 - moss, ramp_pick(ramp("#16302b", "#2f5a50", "#4e8c7b", "#8fc2ae"), v + .05))
        return lay(c, m > 1.08 - moss, ramp_pick(LEAF, v + .1))
    return draw(f)


MUSCLE, SHELL, IRON, BRIGHT, BRASS, PIPE = muscle(), casting(meat=.26), metal(CAST, .3), metal(STEEL, .05, 1.2, .16), metal(HONEY, 0, 1.1), pipe()
LAGGED = casting(CREAM, .5, .10)
BONE = hide(ramp("#2b2618", "#4b432c", "#776a48", "#a39369", "#cbbd90", "#e9dfb8"), .25, long=8)
STICK = hide(BARK, .3, long=7)
DIAL = ["....kkkkkk....", "..kkwwwwwwkk..", ".kwwkwwwwkwwk.", ".kwwwwwwwwwwk.", "kwkwwwwwwwwrrk", "kwwwwwwwwwwwrk", "kwwwwwwwwwwwrk", "kkkwwwwwwwwrrk", "kwwwwwwwwwwwrk", "kwwwwwwwwwwwrk", ".kwkwwwwwwrrk.", ".kwwwgggwwwwk.", "..kkwwwwwwkk..", "....kkkkkk...."]


def collar(p, at, r, rot=None, mat=None, bolts=8, thick=1.):
    """Two flanges and what holds them together."""
    p.lathe(mat or IRON, at, [(thick, r), (-thick, r)], n=10, caps="ud", rot=rot)
    q = np.array(rot or (0, 0, 0), float)
    spin = sculpt.rotation(q)
    for i in range(bolts):
        a = i * 2 * PI / bolts
        d = spin @ np.array([math.sin(a) * r * .86, 0, math.cos(a) * r * .86])
        p.box(BRIGHT, (at[0] + d[0], at[1] - d[1], at[2] + d[2]), (1.1, thick * 2 + 1.2, 1.1), rot=rot)


def rib(p, s, k):
    """Pipe where it leaves the back, bone by the time it gets round to the front."""
    wide, deep, drop = (19, 21.5, 22.5, 21.5, 18.5)[k], (28, 31, 32, 31, 27)[k], (5, 7, 8, 8, 6)[k]
    pts = []
    for i in range(10):
        a = i / 9. * 2.62
        x = math.sin(a) * wide + (1 - i / 9.) * 2
        z = -(1 - math.cos(a)) * .5 * deep * 1.07
        y = 2.4 * math.sin(a * .8) - drop * (i / 9.) ** 1.6
        pts.append((s * x, y, z))
    p.rope(PIPE, pts[:6], 1.9, .92)
    p.rope(BONE, pts[5:], 1.75, .45)
    # The joint between them, which is neither.
    p.rope(STICK, [pts[4], tuple(a + b for a, b in zip(pts[5], (s * .6, .9, 0))), pts[6]], 1.4, .6)
    p.rope(MUSCLE, [tuple(a + b for a, b in zip(pts[i], (0, -1.3 + .3 * i, .4))) for i in (3, 4, 5, 6, 7)], 1., .4)
    for i in (1, 3):
        a, b = np.array(pts[i]), np.array(pts[i + 1])
        yaw = math.atan2((b - a)[0], (b - a)[2])
        p.lathe(IRON, tuple(a), [(.9, 3), (-.9, 3)], n=8, caps="ud", rot=(PI / 2, yaw, 0))
    p.lathe(BRASS, (0, 0, 0), [(3.4, 2.6), (-3.4, 2.6)], n=8, caps="ud")


@model
def pump(m):
    """It is in a cage because of what it did to the last floor, and the cage has grown to fit."""
    m.fire = (255, 170, 60)
    bed = m.part("bed", (0, 0, 0))
    bed.lathe(casting(), (0, 0, 0), [(4.6, 13.4), (3.4, 15.6), (1.6, 16.4), (0, 18)], n=16, caps="u")
    for i in range(16):
        a = (i + .5) * PI / 8
        bed.box(BRIGHT, (math.sin(a) * 16, 2.6, math.cos(a) * 16), (1.6, 2, 1.6), rot=(0, a, 0))
    # Eight mains, one for each eighth of the floor. client/render/PumpProps takes them on from here.
    for i in range(8):
        a = i * PI / 4 + PI / 8
        c, d = math.sin(a), math.cos(a)
        bed.rope(PIPE, [(c * 13, 5, d * 13), (c * 18, 4.2, d * 18), (c * 21, 1.6, d * 21), (c * 25, .6, d * 25)], 2.2, .8)
        bed.lathe(IRON, (c * 18.4, 4, d * 18.4), [(.8, 3.6), (-.8, 3.6)], n=8, caps="ud", rot=(PI / 2 + .3, a, 0))
        for t in (-1, 1):
            e = a + t * .16
            bed.rope(STICK, [(math.sin(a) * 15, 6.4, math.cos(a) * 15), (math.sin(e) * 19, 4.6, math.cos(e) * 19), (math.sin(e * 1.0 + t * .06) * 23, .6, math.cos(e + t * .06) * 23), (math.sin(e + t * .16) * 28, -.3, math.cos(e + t * .16) * 28)], 1.3, .4)
    # The ring that turns, and the three mouths on it.
    turret = m.part("turret", (0, 6.6, 0))
    turret.lathe(IRON, (0, 0, 0), [(2.4, 12.6), (1.6, 14), (-1.6, 14), (-2.4, 13)], n=18, caps="u")
    for i in range(18):
        a = i * PI / 9
        turret.box(BRIGHT, (math.sin(a) * 14, 0, math.cos(a) * 14), (1.4, 2, 1.2), rot=(0, a, 0))
    for i in range(3):
        a = i * 2 * PI / 3
        q = turret.part("mouth%d" % i, (-math.sin(a) * 12, .6, -math.cos(a) * 12), (0, a, 0))
        q.lathe(SHELL, (0, 0, -3), [(5, 3.4), (-1, 3.2), (-4, 4.4)], n=10, caps="d", rot=(-PI / 2, 0, 0))
        q.lathe(BRASS, (0, 0, -8), [(1.4, 5), (-.6, 5)], n=10, rot=(-PI / 2, 0, 0), caps="d")
        q.lathe(glow(SAP, .02, .5), (0, 0, -9.0), [(.3, 3.4), (-.3, 3.4)], n=10, caps="u", rot=(-PI / 2, 0, 0))
        for t in (-1, 1):
            # Lips. It has only two, and they do not quite meet.
            l = q.part("lip%d%s" % (i, "D" if t < 0 else "U"), (0, t * 4.2, -9.2))
            l.box(muscle(bright=.06), (0, -t * 1.7, -.6), (7.6, 3.6, 1.8), foot=(.7, 1) if t > 0 else (1, 1), top=(.7, 1) if t < 0 else (1, 1))

    # ---- what it stands on: three ways in, all of them open
    legs = m.part("legs", (0, 7, 0))
    for i in range(3):
        a = i * 2 * PI / 3 + .5
        c, d = math.sin(a), math.cos(a)
        legs.rope(MUSCLE if i else PIPE, [(c * 9, 0, d * 9), (c * 8.4, 4, d * 8.4), (c * 5, 9, d * 5), (c * 3.4, 14, d * 3.4)], 3.6, 1.1)
        legs.lathe(IRON, (c * 9, 1.6, d * 9), [(1, 5), (-1, 5)], n=10, caps="ud")
    legs.rope(glow(SAP, .02, .5), [(2, 1, -3), (-1, 6, -4), (1.4, 12, -3)], 1.1)

    heart = m.part("heart", (0, 18, -1), (0, 0, -.10))
    # ---- the half that grew
    left = heart.part("ventL", (2, 0, 0))
    left.lathe(MUSCLE, (3.6, 8, 0), [(16, 5), (13, 9.4), (7, 12), (0, 12.6), (-7, 10), (-12, 6), (-15.4, 1.6)], n=12, caps="ud", sx=.92)
    left.lathe(muscle(bright=.05), (7.6, 12, -4), [(8, 3), (4, 6.6), (-3, 7.4), (-9, 4), (-13, 1)], n=9, caps="ud", rot=(.1, 0, .25))
    left.lathe(muscle(bright=-.03), (6, 9, 6), [(9, 3), (4, 7), (-4, 7), (-10, 2)], n=9, caps="ud", rot=(-.2, 0, .2))
    for j, pts in enumerate(([(1, 21, -8), (4, 16, -11.6), (3, 9, -13), (6, 3, -11.4), (5, -3, -8)], [(4, 16, -11.6), (10, 13, -10), (14, 8, -6), (13, 1, -4)], [(3, 9, -13), (9, 6, -11), (13, 2, -7)], [(12, 18, 4), (15, 11, 3), (14, 4, 4), (10, -2, 3)])):
        left.rope(PIPE if j % 2 == 0 else glow(SAP, .01, .5), pts, 1.15 if j % 2 == 0 else .7, .5)
    # ---- the half that was cast
    right = heart.part("ventR", (-2, 0, 0))
    right.lathe(SHELL, (-3.4, 8, 0), [(15, 5.4), (12, 9.6), (6, 11.6), (-1, 11.6), (-8, 9), (-12, 5.4)], n=12, caps="ud", sx=.9)
    # The scroll of it, going round and out.
    pts = [(-3.4 - math.cos(a) * (12.4 + a * .5), 7 + math.sin(a) * (11.4 + a * .8), -3.4) for a in [i * PI / 6 - .5 for i in range(8)]]
    right.rope(casting(meat=.12), pts, 4.4, 1.05)
    for i in range(5):
        right.box(casting(meat=.1), (-12.6 + abs(i - 2) * .8, 2 + i * 3.4, 3 + (i % 2)), (3, 1.2, 12), top=(1, 1))
    # And the flange down the middle, with the bolts still in it and the other half coming through.
    for i in range(18):
        a = i * PI / 9
        c, d = math.cos(a), math.sin(a)
        heart.box(IRON, (.2, 8 + c * 14, d * 12.4), (2.4, 3.2, 5.1), rot=(a, 0, 0))
        if i % 2 == 0:
            heart.box(BRIGHT, (.2, 8 + c * 15.4, d * 13.8), (4.4, 1.7, 1.7), rot=(a, 0, 0))
        else:
            heart.box(muscle(bright=.10), (1.2 - (i % 4), 8 + c * 14.8, d * 13.2), (3.4 + i % 3, 2.6, 4), rot=(a, .3 * (i % 5 - 2), 0))
    heart.lathe(glow(SAP, .02, .5), (.2, 8, 0), [(1.6, 12.2), (-1.6, 12.2)], n=18, rot=(0, 0, PI / 2), sx=1.12)
    # ---- a plate that has been holding something in. What it was holding.
    plate = right.part("plate", (-9.4, 9.6, -9.6), (0, .74, 0))
    plate.box(casting(ramp("#3a2808", "#6e4a0c", "#a97614", "#d9a52a", "#f2cf62"), .5), (0, 0, -1), (12, 13, 1.6), top=(.86, 1), foot=(.8, 1))
    for x in (-1, 1):
        for y in (-1, 0, 1):
            plate.box(BRIGHT, (x * 4.7, y * 4.8, -2.2), (1.5, 1.5, 1))
    plate.box(IRON, (0, 0, -2.2), (5, 1.2, 1.4), rot=(0, 0, .12))
    raw = right.part("raw", (-9.4, 9.6, -9.6), (0, .74, 0))
    # Swollen out through the hole, with the light behind it, and held in by three straps of itself.
    raw.lathe(glow(SORE, .05, .4), (0, 0, 0), [(3.6, 1.6), (2.8, 3.8), (.8, 5.6), (-2, 6.2)], n=9, caps="u", rot=(-PI / 2, 0, 0))
    for i in range(9):
        a = i * 2 * PI / 9 + .2
        raw.box(muscle(bright=.12, fat=.1) if i % 3 else IRON, (math.sin(a) * 6.2, math.cos(a) * 6.6, -.6 - i % 2), (4.4, 2.6 + i % 2, 3.4), rot=(.2, 0, a))
    for x, w in ((-2.6, 1.5), (.6, 1.9), (3.6, 1.1)):
        raw.rope(muscle(bright=.08), [(x * 1.2, 7, 0), (x + .5, 3, -3.4), (x - .3, -1, -4.2), (x + .4, -4, -2.9), (x, -7, 0)], w, .8)

    # ---- the valve. It is the nearest thing it has to a face, and it knows where you are.
    valve = heart.part("valve", (.4, 8, -13))
    valve.lathe(BRASS, (0, 0, 0), [(1.8, 8.4), (-2.6, 9)], n=12, rot=(-PI / 2, 0, 0), caps="u")
    valve.lathe(IRON, (0, 0, 0), [(2.4, 7.4), (1.4, 8.8), (-1, 8.8)], n=12, rot=(-PI / 2, 0, 0), caps="")
    valve.lathe(glow(SAP, .03, .55), (0, 0, -2.2), [(.3, 6.6), (-.3, 6.6)], n=12, caps="u", rot=(-PI / 2, 0, 0))
    for i in range(6):
        a = i * PI / 3 + PI / 6
        valve.box(BRIGHT, (math.sin(a) * 7.9, math.cos(a) * 7.9, -2.6), (1.5, 1.5, 1.4), rot=(0, 0, a))
    for i in range(3):
        a = i * 2 * PI / 3
        # A leaf each, hung from the rim.
        q = valve.part("hinge%d" % i, (0, 0, -2.8), (0, 0, a)).part("leaf%d" % i, (0, 6.6, 0))
        skin = muscle(ramp("#4a0f14", "#7c1f22", "#b23a32", "#dc6c4c", "#f4a574", "#ffd9ac"), .06, .04, 7)
        for j in (-1, 0, 1):
            # Cut like a sail, and full of wind like one. Shut, there is only a line of light between it and the next.
            w = j * .60
            q.box(skin, (math.sin(w) * 3.5, -6.6 + math.cos(w) * 3.5, -.5 - .9 * (j == 0)), (4.5, 6.5, 1.3), rot=(.10, 0, w), foot=(.05, .7), axis=1)
        q.box(BONE, (0, -.3, -1.2), (6, 1.3, 1.4))
    gauge = heart.part("gauge", (-7, 22.6, -8.4), (-.22, .30, 0))
    gauge.lathe(BRASS, (0, 0, 0), [(1, 5), (-1, 5)], n=12, caps="u", rot=(-PI / 2, 0, 0))
    ink = picture(DIAL, {".": "#a8741c", "k": "#1a1712", "w": "#efe6c8", "r": "#d23a1e", "g": "#5a8a3a"}, "n", (0, 0))
    gauge.box(enamel(WHITE, 0), (0, 0, -1.1), (7, 7, .3), ink=ink)
    gauge.lathe(PIPE, (0, -5.4, .6), [(3, 1.2), (-3, 1.2)], n=6)
    needle = gauge.part("needle", (0, 0, -1.5))
    needle.box(enamel(GULLET, 0), (0, 1.4, 0), (.7, 4, .4), top=(.4, 1))
    needle.box(BRASS, (0, 0, 0), (1.3, 1.3, .6))

    # ---- the small chambers, on top, which go first
    for s, n in SIDES:
        q = heart.part("atr" + n, (s * 7.6, 20, 1))
        mat = MUSCLE if s > 0 else casting(meat=.44)
        q.lathe(mat, (0, 3, 0), [(6, 3), (3.4, 6.4), (-1.4, 7.2), (-5, 4.6)], n=10, caps="ud", rot=(0, 0, -s * .35))
        q.lathe(muscle(bright=.06), (s * 5, 2, -4), [(4, 1.6), (2, 3.8), (-2, 3.6), (-4, 1.4)], n=8, caps="ud", rot=(.3, 0, -s * .6))
        q.rope(MUSCLE if s < 0 else PIPE, [(s * 3, 7, 2), (s * 7, 11, 4), (s * 9, 10, 9), (s * 6, 5, 13)], 2.6, .8)
        q.lathe(IRON, (s * 7.4, 11, 5), [(.9, 4), (-.9, 4)], n=8, caps="ud", rot=(1.1, -s * .9, 0))
    heart.lathe(IRON, (0, 23, 0), [(1.2, 8), (-2.6, 9)], n=12, caps="u")
    heart.lathe(BRASS, (0, 24.8, 0), [(.7, 7.4), (-.7, 7.4)], n=12, caps="u")

    # ---- the bellows, and what comes down on them
    b = m.part("bellows", (0, 44, 0))
    rings = []
    for i in range(6):
        rings += [(11.2 - i * 2, 5.2), (10.2 - i * 2, 7.6)]
    b.lathe(rubber(), (0, 0, 0), rings + [(0, 5.4)], n=12, caps="u")
    head = m.part("head", (0, 55.4, 0))
    head.box(casting(), (0, 3, 0), (32, 5.4, 9), foot=(1, .9))
    head.box(casting(chip=.6), (0, 7.4, 0), (17, 4, 10), foot=(1.2, 1))
    head.box(casting(chip=.6), (0, 10.4, 0), (11, 2.4, 8))
    head.box(muscle(bright=.03), (3, 6, -.4), (9, 4, 10.8), rot=(0, 0, .2))
    head.rope(MUSCLE, [(7, 8, -4.6), (11, 6, -5.2), (14, 2, -4.4), (13.6, -1, -2)], 1.5, .5)
    head.lathe(BRASS, (0, .2, 0), [(.8, 7), (-.8, 7)], n=12, caps="d")
    head.box(glow(SAP, .02, .5), (-4, 3.2, -4.7), (7, 1.4, .4))
    for i in range(3):
        head.box(IRON, (-4 + (i - 1) * 2.4, 3.2, -4.9), (.6, 2.2, .6))
    for s, n in SIDES:
        head.lathe(IRON, (s * 15.4, 3, 0), [(4.4, 3.6), (3, 4.2), (-3, 4.2), (-4.4, 3.6)], n=10, caps="ud")
        head.box(BRIGHT, (s * 15.4, 3, -4.2), (2.2, 5, 1))
        mast = m.part("mast" + n, (s * 15.4, 4, 0))
        mast.lathe(BRIGHT, (0, 0, 0), [(60 - (s > 0) * 3, 2.1), (22, 2.1)], n=8, caps="u")
        mast.lathe(casting(), (0, 0, 0), [(24, 3), (20, 3.6), (2, 4), (0, 5.4)], n=8, caps="u")
        mast.lathe(BRASS, (0, 60 - (s > 0) * 3, 0), [(1.6, 1.6), (.4, 3), (-1, 3)], n=8, caps="ud")
        # Something has been climbing it, and stops where the head comes down to.
        mast.rope(STICK, [(math.sin(i * .9) * 4, i * 4.2, math.cos(i * .9) * 4) for i in range(8)], 1.5, .4)
        for i in range(4):
            mast.box(hide(LEAF, .4, bright=.08), (math.sin(i * 1.8 + 1) * 5.6, 8 + i * 6, math.cos(i * 1.8 + 1) * 5.6), (3.2, .5, 4.4), rot=(.5, i * 1.8 + 1, 0), top=(1, 1))

    # ---- the back of it
    spine = m.part("spine", (0, 0, 17))
    spine.rope(STICK, [(0, 0, 3), (1.4, 14, 2), (-1, 28, 1.4), (.6, 42, .6), (0, 50, -1)], 3.4, .7)
    for i in range(7):
        y = 9 + i * 6.6
        spine.lathe(BONE if i % 2 else casting(chip=.6), (0, y, .4), [(2.4, 3.6), (1.4, 5), (-1.4, 5), (-2.4, 3.6)], n=8, caps="ud", rot=(-.06, 0, 0))
        spine.box(BONE if i % 2 else IRON, (0, y - 1, 6), (2, 2.4, 6), rot=(.35, 0, 0), top=(.6, 1))
    for k in range(5):
        for s, n in SIDES:
            rib(m.part("rib%s%d" % (n, k), (s * 2, 16 + k * 7.6, 16)), s, k)
    # The great one, up over the top and down the back.
    arch = m.part("arch", (0, 40, 5))
    arch.rope(MUSCLE, [(4, 0, 0), (6, 9, 2), (6.4, 19, 5), (4, 26, 9)], 4, .95)
    arch.rope(LAGGED, [(4, 25, 8.6), (0, 27.4, 13), (-5, 24, 17.6), (-7, 14, 19), (-7.4, 0, 18.6), (-7, -20, 18), (-7, -39, 18)], 3.3)
    collar(arch, (4.4, 25, 8.4), 5.6, rot=(.75, -.3, 0))
    for y in (12, -6, -24):
        collar(arch, (-7.2, y, 18.5), 4.8)
    arch.rope(muscle(bright=.05), [(2, 14, 1), (6.6, 20, 4), (8.4, 25, 8), (4, 30, 11), (-1, 30.6, 14)], 1.2, .4)
    for i, (x, h) in enumerate(((-6, 14), (-10, 9))):
        arch.rope(PIPE, [(x * .6, -2, 4), (x, 6, 5), (x, h + 6, 6)], 2, 1)
        collar(arch, (x, h + 6, 6), 3.2, bolts=6)
        arch.lathe(dark(), (x, h + 7.6, 6), [(.4, 1.9), (-.4, 1.9)], n=8, caps="u")


@model
def pump_props(m):
    """What comes up through the floor, for client/render/PumpProps. Everything here is one block or less across."""
    r = np.random.RandomState(9)
    for v in range(3):
        # Sap at pressure: a hard bright core and rags of it round the outside.
        p = m.part("jet%d" % v, (0, 0, 0))
        hot = glow(SAP, .02, .5)
        p.box(hot, (0, 5, 0), (2.4, 10, 2.4), top=(.5, .5), rot=(0, .4 + v, 0), axis=1)
        for i in range(4):
            a, h = i * 1.6 + v, 4 + r.rand() * 5
            p.box(glow(SAP if i % 2 else HONEY[1:], .01, .45), (math.sin(a) * 1.7, h * .5, math.cos(a) * 1.7), (1.2, h, 1.2), rot=(math.cos(a) * .22, 0, -math.sin(a) * .22), top=(.4, .4), axis=1)
        for i in range(4):
            a, d = i * 1.7 + v * 2, 2 + r.rand() * 2.4
            p.box(hot, (math.sin(a) * d, 7 + r.rand() * 6, math.cos(a) * d), (1, 1, 1), rot=(r.rand(), r.rand(), 0))
    w = m.part("weep", (0, 0, 0))
    w.box(glow(SAP, .01, .5), (0, .14, 0), (3, .28, .7), rot=(0, .3, 0))
    w.box(glow(SAP, .01, .5), (.8, .14, .4), (.7, .28, 2.6), rot=(0, -.4, 0))
    # A length of main, half in the floor, as long as a block. The bark has got to it.
    for v in range(3):
        p = m.part("main%d" % v, (0, 0, 0))
        k = (1.7, 1.5, 1.25)[v]
        p.lathe(PIPE if v < 2 else STICK, (0, .3, 0), [(4.1, k), (-4.1, k * .94)], n=8, rot=(PI / 2, 0, 0))
        if v == 0:
            p.lathe(IRON, (0, .3, 3.4), [(.7, 2.5), (-.7, 2.5)], n=8, caps="ud", rot=(PI / 2, 0, 0))
        p.rope(STICK, [(1.6, 0, -4), (1.2, 1.5, -1.4), (-1, 1.8, 1.6), (-1.7, .2, 4)], .7, .8)
        if v:
            p.rope(MUSCLE, [(-1.5, .2, -4), (-1.0, 1.5, 0), (-1.5, .2, 4)], .6, .9)
    # What goes along inside it, and shows.
    b = m.part("bulge", (0, 0, 0))
    b.lathe(glow(SAP, .02, .5), (0, .5, 0), [(4.4, 1), (2, 2.3), (-2, 2.3), (-4.4, 1)], n=8, caps="ud", rot=(PI / 2, 0, 0))
    e = m.part("end", (0, 0, 0))
    for i in range(5):
        a = (i - 2) * .45
        e.rope(STICK, [(0, .4, -1), (math.sin(a) * 4, .8, math.cos(a) * 4), (math.sin(a * 1.3) * 9, -.2, math.cos(a * 1.3) * 9)], .9, .3)


def write():
    for name in MODELS:
        sculpt.export(MODELS[name]())
