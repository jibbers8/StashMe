"""The three who keep the tower, and the cracked bells. Made the same way as the enemies in mobs.py.

The game moves parts by name, in client/render/Bosses.java. Rename a part here and there together.
"""
import math

import numpy as np

from . import sculpt
from .common import BRIGHT, BRONZE, CLAY, FIRE, IRON, OAK, ramp
from .mobs import SIDES, build
from .sculpt import ramp_pick
from .stuff import (HEMP, HIDE, LEAD, LOAM, TALLOWLIT, WEED, bronze, clay, coals, dark, draw, iron, lay, leather, lit, pool, rope, sally, slag, text,
                    wood)

PI = math.pi
MODELS = {}
EARTH = ramp("#150f0a", "#241a11", "#37281a", "#4d3a26", "#665037", "#83694a")
GRASS = ramp("#121a10", "#1f2e19", "#304523", "#466030", "#627d3f", "#88a057", "#b0c078")


def model(f):
    MODELS[f.__name__] = lambda: build(f)
    return f


def turf(deep=.45):
    """A spadeful: grass where the light was, roots and loam below it."""
    def f(s):
        v = s.shade(.5) + (s.noise(3) - .5) * .34 + (s.speck(.5, 3) - .5) * .2
        c = ramp_pick(EARTH, v)
        c = lay(c, s.speck(1, 9) > .93, ramp_pick(LEAD, v))
        c = lay(c, (s.grain(5, .5, 17) > .84) & (s.speck(1, 18) > .4), ramp_pick(HEMP, v - .12))
        blade = s.grain(4, .5, 21)
        if s.name == "u" or s.name == "s" and deep > .9:
            return lay(c, blade > .12, ramp_pick(GRASS, v + .12 + (blade - .5) * .5))
        if s.name == "d":
            return c
        # It hangs over the edge, further in some places than others.
        reach = s.h * deep * (.5 + s.noise((2.2, 40, 2.2), 25))
        return lay(c, s.y < reach + (blade - .5) * 2.4, ramp_pick(GRASS, v + .04 + (blade - .5) * .5 - .25 * s.y / max(1, s.h)))
    return draw(f)


def soil():
    def f(s):
        v = s.shade(.4) + (s.noise(4) - .5) * .4 + (s.speck(.5, 3) - .5) * .24 - .06
        c = ramp_pick(EARTH, v)
        c = lay(c, (s.grain(8, .5, 17) > .80) & (s.speck(1, 18) > .4), ramp_pick(HEMP, v - .1))
        return lay(c, s.speck(1, 9) > .95, ramp_pick(LEAD, v))
    return draw(f)


def around(part, mat, n, rx, rz, y, w, h, thick, tilt, jitter=.12, seed=1, start=0):
    """Slabs leaning outwards all round, no two quite alike."""
    r = np.random.RandomState(seed)
    for i in range(start, n):
        a = i * 2 * PI / n
        k = 1 + (r.rand() - .5) * jitter * 2
        part.box(mat, (-math.sin(a) * rx, y + (r.rand() - .5) * h * jitter, -math.cos(a) * rz), (w * k, h * (1 + (r.rand() - .5) * jitter * 2), thick),
                 rot=(tilt + (r.rand() - .5) * jitter, a + (r.rand() - .5) * jitter, (r.rand() - .5) * jitter), axis=1)


@model
def gravewarden(m):
    """The Sexton: a tall stooped man in cut turf, with a handbell where his head should be."""
    earth, sod, long_, bark = soil(), turf(.5), turf(1.), wood(OAK)
    body = m.part("body", (0, 28, 4))
    body.box(earth, (0, 0, 0), (9, 7, 6))
    body.rope(rope(), [(-5, 1.6, -3.4), (0, .8, -4), (5, 1.6, -3.4), (5, 2, 3.4), (-5, 2, 3.4), (-5, 1.6, -3.4)], .8)
    torso = body.part("torso", (0, 2, 0))
    torso.box(earth, (0, 7, 0), (8, 16, 6))
    around(torso, sod, 7, 5.4, 4.2, 2.6, 6.4, 8.4, 1.6, -.24, seed=3)
    around(torso, sod, 7, 5.6, 4.3, 8.4, 6.6, 8.4, 1.6, -.24, seed=4)
    chest = torso.part("chest", (0, 14, 0))
    chest.box(earth, (0, 5.4, 0), (10, 13, 7), top=(1.14, 1))
    around(chest, sod, 7, 6.4, 4.8, 1, 7, 8.6, 1.6, -.26, seed=5)
    around(chest, sod, 7, 6.2, 4.4, 7, 7, 8.6, 1.6, -.3, seed=6)
    # What he slept under, still on his shoulders.
    for x, y, z, w, d, r in ((-7, 11.6, 0, 8.4, 9, (0, .1, .34)), (6.4, 12.2, .4, 8, 8.4, (-.1, -.2, -.26)), (0, 11.4, 3.6, 9, 7, (.5, 0, .05))):
        chest.box(long_, (x, y, z), (w, 2.6, d), rot=r, axis=0)
    r = np.random.RandomState(8)
    for i in range(26):
        x, z = (r.rand() - .5) * 19, (r.rand() - .4) * 8
        chest.sheet(cloth_grass(), (x, 14.2 - abs(abs(x) - 5) * .16 + r.rand(), z), (1.6, 3.4 + r.rand() * 2.4), rot=(r.rand() * .5 - .25, r.rand() * 3, r.rand() * .5 - .25))
    # A marker went in with the first spadeful and nobody took it out.
    chest.box(bark, (7.6, 15.6, 2.6), (1.4, 9, 1.2), rot=(-.2, .3, -.24))
    chest.box(bark, (8.2, 17.4, 2.2), (5.4, 1.4, 1), rot=(-.2, .3, -.16))
    for i in range(7):
        a = i * 2 * PI / 7
        hinge = body.part("hinge%d" % i, (-math.sin(a) * 5.4, 1, -math.cos(a) * 4.1), (0, a, 0))
        flap = hinge.part("flap%d" % i, (0, 0, 0))
        flap.box(sod, (0, -3.8, 0), (6.4, 9, 1.8))
        hem = flap.part("hem%d" % i, (.4 if i % 2 else -.4, -7, .6))
        hem.box(sod, (0, -(3 + i * 5 % 4 * .5), 0), (6.4, 6 + i * 5 % 4, 1.6), foot=(.8, .8))
        for k in (-1.6, 1.4):
            hem.rope(rope(HEMP), [(k, -5 - i * 5 % 4, 0), (k + .5, -7 - i * 5 % 4, .4), (k - .2, -9.4 - i * 3 % 4, 0)], .35, .4)

    neck = chest.part("neck", (0, 11, -1))
    neck.box(bark, (0, 3.6, 0), (3.2, 10, 3.2), foot=(1.4, 1.4))
    for s in (-1, 1):
        neck.rope(bark, [(s * 3.4, -2, 0), (s * 2.2, 2, -.6), (s * 1.3, 6.4, 0)], .8, .7)
    head = neck.part("head", (0, 8, 0))
    head.box(iron(.4), (0, -.4, -.6), (2.4, 3, 6.4))
    metal = bronze(.5, wear=1)
    bell = (0, 0, -6.6)
    head.lathe(metal, bell, [(7.6, 1.6), (7.2, 3.6), (5.4, 5), (1, 5.4), (-3.6, 6), (-6, 7.2), (-8.6, 8.6)], n=12, caps="u", inside=dark("#17110a"))
    head.lathe(bronze(.1, BRIGHT), bell, [(-7.6, 8.5), (-9, 9.1)], n=12)
    for y, w in ((5.2, 5.35), (4.2, 5.5), (-3.2, 6.25)):
        head.lathe(bronze(.2, BRIGHT), bell, [(y, w), (y - .7, w + .05)], n=12, caps="ud")
    # Two mouths were cut for the sound. He has found another use for them.
    for s in (-1, 1):
        head.box(dark(), (s * 2.5, 1.4, -12), (2.3, 3.4, .5), rot=(.06, s * -.42, 0), top=(.7, 1))
        head.box(lit(TALLOWLIT, .05, .5), (s * 2.5, 1, -12.25), (1.3, 1.5, .4), rot=(.06, s * -.42, 0))
    head.rope(leather(HIDE), [(-2, 6.8, -6.6), (-3.2, 11, -6.6), (-2.6, 15.4, -6.6), (0, 16.8, -6.6), (2.6, 15.4, -6.6), (3.2, 11, -6.6), (2, 6.8, -6.6)], 1.15)
    clapper = head.part("clapper", (0, 5, -6.6))
    clapper.box(iron(.3), (0, -7.6, 0), (1.5, 15, 1.5))
    clapper.lathe(bronze(.05, BRIGHT), (0, -14.4, 0), [(1.8, 1.6), (.6, 3), (-1.4, 3), (-3, 1.2)], n=8, caps="ud")

    def hand(f, y):
        f.box(bark, (0, -y - .6, 0), (4.4, 3.4, 4.6), foot=(.84, .84))
        for k in range(3):
            f.rope(bark, [(-1.6 + k * 1.6, -y - 1.6, -2), (-1.8 + k * 1.8, -y - 3.4, -2.8), (-1.6 + k * 1.6, -y - 5, -1.8)], .65, .6)

    for s, n, up, low in ((-1, "R", 17, 17), (1, "L", 9.6, 9)):
        arm = chest.part("arm" + n, (s * 7.8, 10, 0))
        arm.box(earth, (0, -up / 2 + .6, 0), (4, up + 2, 4), foot=(.8, .8))
        arm.box(sod, (s * .9, -2, 0), (6.6, 8, 7), rot=(-.08, .1, s * -.16), foot=(1.08, 1.08))
        if s < 0:
            arm.box(sod, (s * .5, -9, 0), (6, 7.6, 6.2), rot=(.06, -.15, s * -.08), foot=(1.08, 1.08))
        fore = arm.part("fore" + n, (0, -up, 0))
        fore.box(bark, (0, -low / 2, 0), (3, low + 1.6, 3), foot=(.8, .8))
        for k in (0, 1):
            fore.rope(bark, [(1.4 - k * 2.6, 1, -.6), (1.2 - k * 2.8, -low * .5, .9), (.8 - k * 1.6, -low + .4, -.4)], .55, .7)
        fore.box(sod, (0, -2.6, 0), (5, 6.4, 5.2), rot=(-.1, .1, 0), foot=(1.1, 1.1))
        hand(fore, low)
        if s < 0:
            spade = fore.part("spade", (0, -low - 1.5, 0))
            spade.box(bark, (0, 4, 0), (1.9, 27, 1.9))
            spade.box(bark, (0, 18, 0), (7.6, 2, 2.2))
            for k in (-1, 1):
                spade.box(bark, (k * 2.6, 15.6, 0), (1.2, 5, 1.6), rot=(0, 0, k * .5))
            blade = iron(.35, wear=1.3)
            spade.lathe(blade, (0, -4, 0), [(0, 1.5), (-5.4, 1.9)], n=8)
            spade.box(blade, (0, -9.6, 0), (7.4, 1.6, 2.4))
            spade.box(blade, (0, -15.6, 0), (7, 12, 1.2), foot=(.86, .7))
            spade.box(iron(0, wear=2), (0, -22.6, 0), (6, 2.6, .8), foot=(.5, .3))
            spade.box(earth, (.8, -17, -.8), (4, 6, .8), top=(.6, .4))
    # Bell rope, worn as a coil from one shoulder to the other hip.
    for c in range(3):
        pts = []
        for i in range(13):
            a = i * 2 * PI / 12
            x, z = math.sin(a) * (10.4 + c * .6), -math.cos(a) * (7.4 + c * .5)
            pts.append((x * .74 + .5, 3.4 - x * .72 + c * 1.6 - 2, z))
        chest.rope(rope(), pts, 1.05)
    tail = chest.part("tail", (-7, -6, 5))
    tail.box(rope(), (0, -5, 0), (2, 12, 2))
    tail.box(sally(), (0, -13, 0), (3, 8, 3), top=(.7, .7))
    tail.box(rope(), (0, -18.4, 0), (3.4, 3, 3.4), rot=(.4, .4, 0))
    for s, n in SIDES:
        leg = m.part("leg" + n, (s * 3.2, 27, 4))
        leg.box(earth, (0, -6.6, 0), (4.2, 15, 4.2))
        shin = leg.part("shin" + n, (0, -13, 0))
        shin.box(earth, (0, -5.6, 0), (3.6, 13, 3.6))
        shin.box(sod, (0, -4.6, 0), (4.8, 6, 5), rot=(0, .2, .05), foot=(1.1, 1.1))
        shin.box(leather(HIDE), (0, -12.3, -1.2), (5, 3.8, 9), top=(.84, .7))
        shin.box(iron(.5), (0, -13.7, -1.2), (5.4, .8, 9.4))


def cloth_grass():
    from .stuff import strands
    return strands(GRASS, keep=.6, long=8, thin=.6)


@model
def forgemaster(m):
    """The Founder: a clay bell mould on three iron legs, with a crane for an arm. He is still inside it, and still hot."""
    shell, bands, frame, brass = clay(LOAM, cell=9, soot=.42, heat=.10, wide=.04), iron(.45), iron(.25), bronze(.25, wear=1)
    mould = m.part("mould", (0, 16, 0))
    core = mould.part("core", (0, 0, 0))
    core.lathe(coals(.006, .5), (0, 0, 0), [(33, 6.4), (26, 9), (12, 10.6), (3, 12.2), (-1, 13)], n=8, caps="ud")
    rows = [(32, 10, 9.4, 10.3, 8.8, .12), (23, 13, 11.2, 12, 10.6, .16), (11, 12.6, 14, 14.4, 12.2, .32)]
    for c, (top, tall, wide, radius, _, tilt) in enumerate(rows):
        for i in range(1, 8):
            a = i * 2 * PI / 8
            k = ((i * 7 + c * 3) % 5 - 2) * .012
            mould.box(shell, (-math.sin(a) * radius, top - tall / 2, -math.cos(a) * radius), (wide, tall + .4, 3.2), rot=(-tilt + k, a, k), top=(.9, 1), axis=1)
            # Slabs were patched in where it bulged.
            if (i + c) % 3 == 1:
                mould.box(clay(CLAY, cell=6, soot=.2), (-math.sin(a) * (radius + 1.5), top - tall * .55, -math.cos(a) * (radius + 1.5)), (wide * .5, tall * .5, 1.4), rot=(-tilt, a, .2), top=(.8, .6), foot=(.8, .6))
        cut = (-1.5, 1.2, -.6)[c]
        for s, n in SIDES:
            w = wide / 2 + (cut if s < 0 else -cut)
            half = mould.part("half%d%s" % (c, n), (0, top, -radius))
            half.box(shell, (s * wide / 2 - s * w / 2, -tall / 2, 0), (w, tall + .4, 3.2), rot=(-tilt, 0, 0), top=(.94, 1), axis=1)
            # Broken edge.
            for k in range(3):
                half.box(shell, (cut * 1 + s * .2, -tall * (.2 + .3 * k), -tall * math.sin(tilt) * (.2 + .3 * k) + .1), (1.5, tall * .2, 2.6), rot=(-tilt, 0, s * .3 + k * .2), top=(.5, .9))
    for y, r_, h in ((23.4, 12.8, 3), (10.2, 15.2, 3.6)):
        mould.lathe(bands, (0, y, 0), [(h / 2, r_ - .3), (-h / 2, r_ + .6)], n=8, caps="ud")
        for i in range(8):
            a = (i + .5) * 2 * PI / 8
            mould.box(bands, (-math.sin(a) * (r_ + 1.6), y, -math.cos(a) * (r_ + 1.6)), (2.4, h + 1.4, 1.8), rot=(0, a, 0))
        mould.box(bands, (0, y, -r_ - 1.4), (4.4, h + 2, 2))
        mould.box(brass, (0, y, -r_ - 2.5), (1.6, h + 3.6, 1.4))
    # The pouring cup, and the two risers they forgot to stop.
    mould.lathe(shell, (0, 32, 0), [(6.6, 8.2), (0, 6.2)], n=8, inside=clay(LOAM, soot=.6, heat=.5))
    mould.lathe(lit(FIRE, .03, .45), (0, 32, 0), [(3.4, 6.6), (3.3, 6.6)], n=8, caps="u")
    for x, z, h in ((-8, 5, 5.4), (-6.6, 7.4, 3.4)):
        mould.lathe(shell, (x, 30, z), [(h, 1.7), (-2, 2)], n=6, inside=lit(FIRE, .02, .3))
    # His hands, as far as they got.
    for s in (-1, 1):
        for k in range(4):
            mould.rope(brass, [(s * (3 + k * 1.3), 35, -5.6 - (k % 2) * .5), (s * (3.1 + k * 1.4), 38.2, -7.4), (s * (3.2 + k * 1.4), 36.6, -9.4 + k * .3), (s * (3.2 + k * 1.4), 33.4, -9.6 + k * .3)], .8, .7)
    mould.box(brass, (0, 38.4, 2), (8, 8.4, 7.6), top=(.8, .8), rot=(.12, 0, 0))
    for s in (-1, 1):
        mould.box(dark(), (s * 1.9, 39.4, -1.7), (2.1, 1.6, .5), rot=(.12, 0, s * -.12))
        mould.box(lit(FIRE, .04, .6), (s * 1.9, 39.3, -1.95), (1.1, .8, .4), rot=(.12, 0, 0))
    mould.box(brass, (0, 38, -2), (1.7, 2.6, 1.6), rot=(.3, 0, 0), top=(.6, .5))
    mould.box(brass, (0, 41, -1.7), (6.4, 1.3, 1.3), rot=(.2, 0, .04))
    mould.box(dark(), (0, 35.9, -1.9), (3, 1.7, .5), rot=(.12, 0, .06), top=(.8, 1))
    mould.box(slag(.3), (0, 42.6, 2.4), (6, 2.6, 6), rot=(0, .3, .1), top=(.6, .6))
    for s in (-1, 1):
        mould.box(frame, (s * 15.4, 20, 0), (3, 8, 3.4), rot=(0, 0, s * .15))
        mould.box(frame, (s * 17.4, 20, 0), (2.2, 3.2, 8), rot=(0, 0, s * .15))
    crane = mould.part("crane", (7, 30, 8))
    crane.box(frame, (0, 1.4, 0), (8, 5.4, 8), foot=(1.1, 1.1))
    crane.box(frame, (0, 9, 0), (4.2, 13, 4.2))
    for s in (-1, 1):
        crane.box(frame, (s * 2.8, 5, 0), (1.4, 8, 3), rot=(0, 0, s * .4))
    crane.lathe(brass, (0, 15, 0), [(2.4, 3.6), (-2, 3.6)], n=8, caps="ud")
    jib = crane.part("jib", (0, 15, 0))
    for s in (-1, 1):
        jib.box(frame, (s * 1.9, 0, -6), (1.4, 3.2, 28), axis=2)
        for k in range(4):
            jib.box(frame, (0, 0, -17 + k * 6), (3.6, 1.3, 1.3))
    jib.box(slag(.12), (0, -.4, 10), (9, 9, 8), top=(.86, .9), foot=(.9, .9))
    jib.box(bands, (0, 0, 10), (9.8, 3, 4.4))
    jib.rope(iron(.3), [(0, 1.6, 8), (0, 4.4, -4), (0, 1.6, -18)], .5)
    boom = jib.part("boom", (0, 0, -20))
    boom.lathe(brass, (0, 0, 0), [(2.8, 2.8), (-2.8, 2.8)], n=8, caps="ud", rot=(0, 0, PI / 2))
    boom.box(frame, (0, 0, -7.4), (2.6, 2.8, 15.4), foot=(1, 1), axis=2)
    boom.lathe(brass, (0, 0, -14.6), [(1.7, 1.9), (-1.7, 1.9)], n=8, caps="ud", rot=(0, 0, PI / 2))
    ladle = boom.part("ladle", (0, 0, -14.5))
    ladle.box(bands, (0, -3.6, 0), (1.5, 7.6, 1.5))
    ladle.box(bands, (0, -7.4, 0), (13, 1.8, 2.2))
    for s in (-1, 1):
        ladle.box(bands, (s * 6.2, -11.4, 0), (1.5, 9, 2.4))
        ladle.lathe(brass, (s * 6.4, -14.6, 0), [(1.4, 1.5), (-1.4, 1.5)], n=8, caps="ud", rot=(0, 0, PI / 2))
    ladle.lathe(iron(.5), (0, -14, 0), [(3.4, 6), (-3, 5.3), (-5.4, 4)], n=8, caps="d", inside=clay(LOAM, soot=.6, heat=.4))
    ladle.lathe(bands, (0, -14, 0), [(3.8, 6.5), (2.2, 6.4)], n=8)
    ladle.box(iron(.5), (0, -10.8, -6.8), (4.2, 1.2, 3.4), rot=(.3, 0, 0), top=(1, 1))
    melt = ladle.part("melt", (0, -12, 0))
    melt.lathe(lit(FIRE, .05, .5), (0, 0, 0), [(.1, 5.8), (0, 5.8)], n=8, caps="u")
    spill = ladle.part("spill", (0, -11, -8))
    spill.box(lit(FIRE, .02, .6), (0, -12, 0), (2.6, 24, 2.2), top=(1.3, 1.3))
    for i, a in enumerate((1.05, -1.05, PI)):
        leg = m.part("leg%d" % i, (-math.sin(a) * 10, 17, -math.cos(a) * 10), (0, a, 0))
        leg.lathe(brass, (0, 0, 0), [(4.4, 3.6), (-4.4, 3.6)], n=8, caps="ud", rot=(0, 0, PI / 2))
        thigh = leg.part("thigh%d" % i, (0, 0, 0))
        for s in (-1, 1):
            thigh.box(frame, (s * 2.2, 0, -6), (1.6, 5, 14), axis=2)
        thigh.box(bands, (0, 0, -6.4), (5.4, 2, 3))
        thigh.lathe(brass, (0, 0, -12), [(3.6, 3), (-3.6, 3)], n=8, caps="ud", rot=(0, 0, PI / 2))
        shin = thigh.part("shin%d" % i, (0, 0, -12))
        shin.box(frame, (0, -7, 0), (4, 15, 4.4), foot=(.74, .74))
        shin.box(bands, (0, -11.4, 0), (4.2, 2, 4.6))
        foot = shin.part("foot%d" % i, (0, -12, 0), (.5, 0, 0))
        foot.box(frame, (0, -4.6, 0), (3, 10, 3))
        foot.box(bands, (0, -9.4, -.4), (7.4, 2.4, 8), top=(.7, .7))
        for k in (-1, 0, 1):
            foot.box(frame, (k * 2.4, -10, -4.6), (1.6, 1.6, 4), rot=(.1, k * -.25, 0), top=(.8, 1))
    m.part("pool", (0, .3, 0)).box(pool(FIRE, True), (0, 0, 0), (52, 0, 52), skip="nswed")


@model
def sovereign(m):
    """The Tongue: a bell's clapper swinging on a rope that goes up out of sight."""
    metal, worn, brass, strap = iron(.22, wear=1.1), iron(0, ramp("#3a4042", "#687072", "#98a0a0", "#c8cdc8", "#f0f0e6"), 1.4), bronze(.3, BRIGHT), leather(HIDE)
    line = m.part("line", (0, 76, 0))
    for i in range(11):
        line.box(rope(wide=2.2), (0, 12 + i * 23, 0), (3, 24, 3), rot=(0, i * .5, 0))
    for x, y, z, s, r in ((0, 2, 0, 5.4, (.4, .3, .5)), (.6, 5.4, 0, 4.6, (-.3, .8, .2)), (-.4, 8, .3, 4, (.2, .4, -.4))):
        line.box(rope(), (x, y, z), (s, s, s), rot=r)
    swing = m.part("swing", (0, 76, 0))
    swing.box(strap, (0, .8, 0), (7, 2, 7.4))
    for s in (-1, 1):
        swing.box(strap, (0, -2.4, s * 3.4), (7, 8, 1.4), rot=(s * .1, 0, 0))
        swing.box(brass, (0, -4, s * 4.2), (4.6, 3.6, .8), rot=(s * .1, 0, 0))
        swing.box(iron(.2), (s * 4.4, -5.4, 0), (1.6, 7, 4))
    # The eye it hung by. It still looks out of it.
    pts = [(math.sin(a) * 5.4, -9 - math.cos(a) * -5.4, 0) for a in [k * 2 * PI / 10 for k in range(11)]]
    swing.rope(metal, pts, 1.8)
    swing.lathe(dark(), (0, -9, 0), [(1.2, 4), (-1.2, 4)], n=8, caps="ud", rot=(PI / 2, 0, 0))
    eye = swing.part("eye", (0, -9, -1.3))
    eye.lathe(lit(TALLOWLIT, .06, .5), (0, 0, 0), [(.4, 1.7), (-.2, 1.9)], n=8, caps="ud", rot=(PI / 2, 0, 0))
    lids = swing.part("lids", (0, -9, -2))
    for s in (-1, 1):
        lids.box(metal, (0, s * 2.9, 0), (6, 2.4, 1), foot=(1, 1) if s > 0 else (.7, 1), top=(1, 1) if s < 0 else (.7, 1))
    thick = [5.4, 4.8, 5.2, 5.6, 6.4, 7.8]
    for i, t in enumerate(thick):
        # Drawn out under the hammer, so no two lengths are quite in line.
        swing.lathe(metal, (.2 if i % 2 == 0 else -.25, -16.4 - i * 5.8, 0), [(3.4, t * .5), (-3.4, t * .53)], n=8, rot=(.03 if i % 2 else -.03, i * .42, .05 if i % 3 else -.03))
    for y, r_, h in ((-15, 4, 2), (-32, 4, 2.4), (-46.4, 5.8, 2.8)):
        swing.lathe(brass, (0, y, 0), [(h / 2, r_), (-h / 2, r_ + .3)], n=8, caps="ud")
    around(swing, bronze(.4), 8, 4.2, 4.2, -39, 2.6, 6, .9, -.05, .02)
    ball = swing.part("ball", (0, -57, 0))
    ball.lathe(metal, (0, 0, 0), [(11, 4.6), (9.4, 7), (5.4, 10), (0, 11), (-5.4, 10), (-8.6, 7.4), (-11, 4)], n=12, caps="u")
    ball.lathe(brass, (0, 0, 0), [(1.5, 11.3), (-1.5, 11.3)], n=12, caps="ud")
    ball.lathe(metal, (0, 0, 0), [(-11, 4), (-12.4, 2.4), (-14, 2.8), (-16.4, 1)], n=8, caps="d")
    for s in (-1, 1):
        # Where it has met the bell, three hundred years at a time.
        ball.lathe(worn, (0, 0, s * 9.4), [(1.9, 4.2), (.6, 5.8), (-1.4, 6.2)], n=12, caps="u", rot=(s * PI / 2, 0, 0))
        glow = ball.part("struck" + ("N" if s < 0 else "S"), (0, 0, s * 11.5))
        for a, l in ((.3, 5.4), (1.5, 4), (2.4, 4.8), (3.9, 3.6), (5.2, 5)):
            glow.box(lit(TALLOWLIT, .03, .4), (math.sin(a) * l * .5, math.cos(a) * l * .5, 0), (.6, l, .5), rot=(0, 0, a), top=(.4, 1))
    for s, n, long_, t in ((-1, "R", 7, 3.2), (1, "L", 5, 2.8)):
        swing.box(rope(), (s * 2.6, -20, 0), (5, 5, 6.4), rot=(0, 0, s * .2))
        at = swing
        for i in range(long_):
            at = at.part("arm%s%d" % (n, i), (s * 4.5 if i == 0 else 0, -20 if i == 0 else -6, 0))
            k = t - i * .12
            at.box(rope(wide=2), (0, -3, 0), (k, 7.4, k))
            if i == 1:
                at.box(sally(), (0, -3, 0), (k + 1.3, 6.4, k + 1.3))
            if i % 2:
                at.rope(rope(), [(k * .4, -1, 0), (k * .9, -3.4, .4), (k * .8, -6, 1)], .35, .4)
        h = at.part("hand" + n, (0, -8, 0))
        for sz, r_ in (((6.4, 4.4, 5), (.3, .2, .5)), ((4.8, 6.4, 4.4), (-.3, .5, -.4)), ((4.4, 4.8, 6.4), (.5, -.4, .2))):
            h.box(rope(), (0, 0, 0), sz, rot=r_)
        for i in range(5):
            x = (i - 2) * 1.3
            h.rope(rope(), [(x * .6, -2.4, -.6), (x * 1.3, -5.6, -1.6 + i % 2), (x * 1.5, -8.4 - i * 3 % 4, -3 + i % 2)], .55, .5)


@model
def anchor(m):
    """A cracked bell in a small oak frame."""
    oak, strap, cast, tell = wood(OAK, 1.7), iron(.35), bronze(.6, wear=1), lit(TALLOWLIT, .06, .5)
    frame = m.part("frame", (0, 0, 0))
    for s in (-1, 1):
        frame.box(oak, (s * 9.5, 1.8, 0), (3.6, 3.6, 19), axis=2)
        frame.box(oak, (s * 9.5, 17, 0), (3, 29, 3.2), rot=(0, 0, s * -.03))
        for z in (-1, 1):
            frame.box(oak, (s * 9.5, 10, z * 4.6), (2, 16, 2.2), rot=(z * .5, 0, 0))
            frame.box(strap, (s * 9.5, 2, z * 8), (4.2, 4.2, 1.4))
        frame.box(strap, (s * 9.5, 29.6, 0), (4, 2.2, 5.6))
    frame.box(oak, (0, 2.4, 6), (17, 2.5, 2.5), rot=(-.1, 0, -.02))
    bell = m.part("bell", (0, 31, 0))
    bell.box(oak, (0, 0, 0), (24, 4.6, 5), axis=0)
    for x in (-2.7, 2.7):
        bell.box(strap, (x, 0, 0), (1.6, 5.6, 5.8))
    bell.box(cast, (0, -3.4, 0), (3.2, 3.2, 3.2))
    gone = lambda band, side: band >= 3 and side in (9, 10) or band == 4 and side == 8
    bell.lathe(cast, (0, -4.4, 0), [(0, 2.6), (-.8, 4.2), (-3, 4.9), (-9.4, 5.6), (-12.6, 6.8), (-15.6, 8.6)], n=12, caps="u", inside=dark("#17110a"), gap=gone)
    for y, r_ in ((-3.4, 5.1), (-9, 5.75)):
        bell.lathe(bronze(.2, BRIGHT), (0, -4.4, 0), [(y, r_), (y - 1, r_ + .1)], n=12, caps="ud")
    crack = bell.part("crack", (0, 0, 0))
    for x, y, z, l, a in ((.6, -17.4, -6.3, 4.6, -.3), (.7, -14, -5.6, 3.8, .45), (-.3, -11.2, -5.3, 3.4, -.35), (.4, -8.6, -5, 2.4, .3), (2, -14.6, -5.3, 2.8, -.9)):
        crack.box(tell, (x, y, z), (.8, l, .9), rot=(-.12, 0, a), top=(.6, 1))
    clapper = bell.part("clapper", (0, -8, 0))
    clapper.box(iron(.4), (0, -5.4, 0), (1.4, 11, 1.4))
    clapper.lathe(iron(.3), (0, -11.6, 0), [(1.6, 1.2), (0, 2.2), (-2, 1.6)], n=8, caps="ud")
    chip = m.part("chip", (7, .6, -6), (0, .7, .1))
    chip.box(cast, (0, 0, 0), (4.6, 1.2, 4), top=(.7, .8))


def write():
    for name in MODELS:
        sculpt.export(MODELS[name]())
