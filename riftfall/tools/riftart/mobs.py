"""The eighteen enemies, the marks elites wear, and the things they arrive in. sculpt.py says how to read this.

The game moves parts by name, in client/render/Act1Mobs and its neighbours. Rename a part here and there together.
"""
import math

import numpy as np
from PIL import Image

from . import common, sculpt
from .common import BONE, BRASS, BRIGHT, BRONZE, CLAY, FIRE, INK, IRON, OAK, VERD, ramp
from .stuff import (ASHLAR, CASSOCK, COLD, DROWNED, GAS, HEMP, HIDE, LEAD, LINEN, LOAM, OXHIDE, PALE, SKIN, SKYCLOTH, SLAG, SOAKED, TALLOWLIT, WEATHERED,
                    WEED, WET, art, both, bronze, clay, cloth, coals, dark, flesh, iron, leather, lit, paper, pool, rope, sally, slag, stone,
                    strands, text, wood)

PI = math.pi
SIDES = ((-1, "R"), (1, "L"))
MODELS = {}


def model(f):
    MODELS[f.__name__] = lambda: build(f)
    return f


def build(f):
    m = sculpt.Model(f.__name__)
    f(m)
    return m


# ---------------------------------------------------------------- Act 1, the Undercroft

@model
def husk(m):
    """Drowned Parishioner: Sunday best, a long time under. Bent double, arms to the floor, face behind its own hair."""
    m.fire = (190, 200, 160)
    linen, coat, skin = cloth(LINEN, damp=.4), cloth(WET, fold=.6), flesh(DROWNED)
    body = m.part("body", (0, 12, 2), (.62, 0, 0))
    body.box(linen, (0, 5.5, -.6), (9, 11, 6), top=(1.12, 1))
    body.box(linen, (0, 3, -3), (7.4, 7, 3), rot=(-.12, 0, 0), top=(.8, .7))
    # Waistcoat, straining at its one button.
    for s, _ in SIDES:
        body.box(coat, (s * 3.7, 5.6, -1.2), (3.2, 11.6, 7), rot=(0, 0, s * .05), top=(1.15, 1))
    body.box(coat, (0, 6, 2.6), (10.2, 12, 1.4), top=(1.12, 1))
    body.box(bronze(.5), (.2, 5.4, -4.9), (1.2, 1.2, .8))
    body.box(cloth(CASSOCK), (0, 11, -1), (5, 2, 5.4))
    body.sheet(strands(WEED), (3.8, 6, -4.9), (4, 10), (.1, .1, .1))
    body.sheet(strands(WEED), (-3, 6.5, 3.6), (5, 13), (.05, PI, -.1))
    tail = body.part("tail", (0, .5, 2.6), (-.5, 0, 0))
    for s, _ in SIDES:
        tail.box(cloth(WET, fold=.6, ragged=3), (s * 2.6, -5, 0), (4.8, 11, 1), rot=(.06, 0, s * .07), top=(.9, 1))
    neck = body.part("neck", (0, 11.5, -1.5), (.1, 0, 0))
    neck.box(skin, (0, .5, -.5), (3.6, 3, 3.6))
    head = neck.part("head", (0, 1.5, -1), (-.85, 0, 0))
    head.box(skin, (0, 2.4, -1.4), (6.4, 6.4, 6.4), foot=(.8, .85), ink=art(
        ["..kkk...kkk..", ".kkykk.kkykk.", ".kyYyk.kyYyk.", ".kkykk.kkykk.", "..kkk...kkk..", "......d......", ".............", "...kkkkkkk...", "..kkkkkkkkk..", "...kkkkkkk..."],
        {"k": "#141d1a", "y": "#d8c878", "Y": "#fff6cf", "d": "#526a5c"}, at=(0, 2), glow="yY"))
    hair = head.part("hair", (0, 4.6, -4.8))
    hair.sheet(strands(WET, .5), (-2.6, -5.4, -.2), (2.6, 11), (.25, .1, .05))
    hair.sheet(strands(WET, .4), (1.9, -4.8, -.35), (3, 10), (.25, -.1, -.06))
    hair.sheet(strands(WET, .5), (-.1, -7, -.1), (3, 7), (.3, 0, 0))
    for s, _ in SIDES:
        head.sheet(strands(WET, .8), (s * 3.45, -.6, -1.2), (6.6, 11), (0, s * -PI / 2, 0))
    head.sheet(strands(WET, .8), (0, -.8, 2), (7, 12), (0, PI, 0))
    # The hat stayed on. It holds water.
    hat = head.part("hat", (0, 5.6, -1.2), (-.10, .12, .08))
    felt = cloth(WET, fold=.25, wear=.8)
    hat.box(felt, (0, .3, 0), (12.6, .9, 11.6), top=(.9, .9))
    for s, _ in SIDES:
        hat.box(felt, (s * 6.4, -.7, 0), (2.4, .8, 10.6), rot=(0, 0, s * .55))
    hat.box(felt, (0, 2.4, .2), (6.8, 3.8, 6.4), top=(.86, .86))
    hat.box(cloth(CASSOCK), (0, 1.3, .2), (7.1, 1.2, 6.7))
    hat.box(paper(False), (3.7, 2.4, -.8), (.3, 1.8, 2.6), rot=(.2, 0, 0))
    for s, n in SIDES:
        arm = body.part("arm" + n, (s * 5.8, 10, -.8), (-.95, 0, s * -.08))
        arm.box(linen, (s * .3, -3.6, 0), (3.8, 9.4, 4), foot=(.9, .9))
        fore = arm.part("fore" + n, (s * .3, -7.6, 0), (-.18, 0, 0))
        fore.box(cloth(LINEN, damp=.4, ragged=2.4), (0, -2.4, 0), (4.4, 5.4, 4.4), top=(.75, .75))
        fore.box(skin, (0, -5, 0), (2.2, 6, 2.4))
        hand = fore.part("hand" + n, (0, -8, 0), (-.1, 0, 0))
        hand.box(skin, (0, -.8, 0), (2.8, 2, 3))
        for i in range(3):
            hand.box(flesh(DROWNED, veins=0), (s * .1 + (i - 1) * 1., -3.1, -.9 + abs(i - 1) * .3), (.7, 3.4, .8), rot=(-.12, 0, (i - 1) * .12), foot=(.6, .6))
    m_ = cloth(WET, fold=.5, damp=.1)
    for s, n in SIDES:
        leg = m.part("leg" + n, (s * 2.4, 12.6, 2.4))
        leg.box(m_, (0, -3, 0), (4.2, 7.4, 4.6), foot=(.85, .85))
        shin = leg.part("shin" + n, (0, -6.2, 0))
        shin.box(cloth(LINEN, damp=.5), (0, -2.4, 0), (2.8, 5.4, 3))
        shin.box(leather(WET, False), (0, -5.3, -1), (3.6, 2.2, 6), top=(.9, .7))
        shin.box(bronze(.7), (0, -4.7, -3.2), (2, .6, 1.4), rot=(.2, 0, 0))
    m.part("pool", (0, .3, 0)).box(pool(WET, False), (0, 0, 0), (26, 0, 26), skip="nswed")
    m.anchor("crown", hat, (0, 4, 0), 7)
    m.anchor("back", body, (0, 8, 3.4), 9)
    m.anchor("side", body, (6, 11, 0), 6)
    m.anchor("side", body, (-6, 11, 0), 6)


@model
def bone_archer(m):
    """Churchyard Watch: a watch-box, the sort put up against body-snatchers, with whoever was in it still in it."""
    m.fire = (230, 190, 110)
    plank, post, slate = wood(WEATHERED, 2.2, True, moss=.34), wood(OAK, moss=.2), stone(LEAD, lichen=.3)
    box = m.part("box", (0, 5, 0))
    w, h, d = 12.6, 23, 11.4
    box.box(plank, (0, 5, -d / 2), (w - 1, 10, 1), axis=1, ink=art(
        ["wwwwwwwww", "wkkwkkkkw", "wwwwwwwww", "wkkkwkkww", "wwwwwwwww", "wkkkkkwww", "wwwwrwwww", "wwwrrrwww", "wwwwwwwww"],
        {"w": "#d8cba4", "k": "#6b6350", "r": "#7a2c26"}, at=(11, 3)))
    box.box(plank, (0, h - 2.2, -d / 2), (w - 1, 4.4, 1), axis=1)
    for s, _ in SIDES:
        box.box(plank, (s * (w / 2 - 1.6), 14.4, -d / 2), (2.4, 9, 1), axis=1)
        box.box(plank, (s * w / 2, h / 2, 0), (1, h, d - 1), axis=1)
        for z in (-1, 1):
            box.box(post, (s * w / 2, h / 2, z * d / 2), (1.8, h + .6, 1.8))
        box.box(iron(.5), (s * (w / 2 + .3), 4, 0), (.8, 1.4, d + 1.4))
        box.box(iron(.5), (s * (w / 2 + .3), 18.6, 0), (.8, 1.4, d + 1.4))
    box.box(iron(.5), (0, 1.6, -d / 2 - .3), (w + 1.6, 1.4, .8))
    box.box(plank, (0, h / 2, d / 2), (w - 1, h, 1), axis=1)
    box.box(post, (0, .4, 0), (w + 1, 1, d + 1))
    box.box(dark(), (0, 14.5, 2), (w - 1, 9, 1), skip="s")
    box.box(dark(), (0, 9.6, -1), (w - 1, .4, d - 2))
    # A handle on the inside only.
    box.box(iron(.3), (4.3, 9, -d / 2 - .8), (1, 2.6, .8))
    watch = box.part("watch", (0, 15.8, -2.2))
    watch.box(cloth(WET), (0, -3.4, 1), (8, 4, 5), top=(.7, .8))
    watch.box(flesh(DROWNED), (0, 0, 0), (5.4, 5, 5), ink=art(
        ["...........", ".kkkk.kkkk.", ".kyyk.kyyk.", ".kYYk.kYYk.", ".kkkk.kkkk."], {"k": "#141d1a", "y": "#d8a848", "Y": "#fff0b8"}, at=(0, 1), glow="yY"))
    watch.box(cloth(SKYCLOTH), (0, 2.7, 0), (6, 1.6, 5.6))
    watch.box(cloth(SKYCLOTH), (0, -2, 0), (6.4, 2.2, 6))
    gun = box.part("gun", (0, 11, -3))
    gun.lathe(iron(.35), (0, 0, -8), [(6, 1.3), (-2, 1.2), (-3.4, 1.5), (-6, 2.9), (-6.6, 2.9)], n=8, rot=(-PI / 2, 0, 0), inside=dark())
    gun.lathe(iron(.35), (0, 0, -5), [(1, 1.7), (-1, 1.7)], n=8, caps="ud", rot=(-PI / 2, 0, 0))
    gun.box(wood(OAK), (0, -1.6, -3.4), (2, 1.6, 9))
    gun.box(iron(.2), (1.6, 1, -1.6), (.8, 2.4, 1.6), rot=(.4, 0, 0))
    shutter = box.part("shutter", (0, 19.3, -d / 2 - .8), (-1.45, 0, 0))
    shutter.box(plank, (0, -4.7, 0), (w - 2.6, 9.4, .9), axis=0)
    for s, _ in SIDES:
        shutter.box(iron(.5), (s * 3.4, -4.6, -.6), (1.2, 9, .5))
    roof = box.part("roof", (0, h, 0))
    for s, _ in SIDES:
        roof.box(slate, (s * 4, 3, 0), (10.6, 1.2, d + 5), rot=(0, 0, s * .62), axis=0)
        roof.box(slate, (s * 5.6, 1.3, 0), (6, 1.2, d + 5.6), rot=(0, 0, s * .62), axis=0)
    for z in (-1, 1):
        roof.box(plank, (0, 2.6, z * (d / 2 - .4)), (w, 5.6, .8), top=(.08, 1), axis=1, ink=None if z > 0 else art(
            [".kkk.", "kkkkk", "kkkkk", ".kkk."], {"k": "#0b0c0b"}, at=(10, 5)))
    roof.box(iron(.4), (0, 6.2, 0), (1.8, 1.2, d + 5.8))
    roof.sheet(strands(WEED), (-5.4, -3, -d / 2 - 2.6), (6, 9), (.05, 0, 0))
    for s, n in SIDES:
        leg = m.part("leg" + n, (s * 3, 5.6, 0))
        leg.box(cloth(WET), (0, -1.4, .4), (3.2, 4, 3.4))
        leg.box(leather(HIDE), (0, -4, -.8), (4.2, 3.2, 7.6), top=(.88, .72))
        leg.box(iron(.6), (0, -5.2, -.8), (4.4, .8, 7.8))
    m.anchor("crown", roof, (0, 6.4, 0), 9)
    m.anchor("back", box, (0, 13, 6.4), 11)
    m.anchor("side", box, (6.8, 20, 0), 8)
    m.anchor("side", box, (-6.8, 20, 0), 8)


@model
def blastling(m):
    """Bloat: a burial sack, sewn shut in a wet summer. It floats knot upward and glows through its stitches."""
    m.fire = (170, 200, 110)
    skin = cloth(SOAKED, fold=.42, long=16, broad=3.2, patch=.16, wear=.2)

    def seam(s, c, a, e):
        if s.name not in ("side", "n") or s.h < 2:
            return c, a, e
        import numpy as np
        from .common import rgb
        e = np.zeros(a.shape, bool)
        d = np.abs(s.p[..., 0] + 1.2 * np.sin(s.p[..., 1] * .5))
        front = (s.p[..., 2] < -1)
        gap = front & (d < .55)
        c[gap] = sculpt.ramp_pick(GAS, .35 + .6 * (1 - d / .55))[gap]
        e |= gap
        lace = front & (d < 1.9) & (np.floor(s.p[..., 1] * 2) % 4 == 0)
        c[lace] = rgb(HEMP[1])
        e &= ~lace
        lip = front & (d >= .55) & (d < 1.1) & ~lace
        c[lip] = c[lip] * .55
        return c, a, e
    sack = m.part("sack", (0, 17, 0))
    rings = [(8.6, 2), (7.6, 4.6), (5, 7), (1.6, 8.3), (-2, 8.4), (-5, 7.2), (-7.4, 4.8), (-8.4, 2.4)]
    for (y0, r0), (y1, r1) in zip(rings, rings[1:]):
        n = len(m.faces)
        sack.lathe(skin, (0, 0, 0), [(y0, r0), (y1, r1)], n=8)
        for f in m.faces[n:]:
            f.ink = seam
    sack.lathe(skin, (0, 0, 0), [(-8.4, 2.4), (-8.5, 0)], n=8)
    knot = sack.part("knot", (0, 8.4, 0))
    knot.lathe(rope(), (0, 0, 0), [(.9, 2.3), (-1, 2.5)], n=8, caps="u")
    knot.lathe(cloth(SOAKED, fold=.7, broad=1.2, ragged=1.4), (0, 0, 0), [(4.6, 4), (.6, 1.8)], n=8)
    knot.rope(rope(), [(1.8, 0, -1.6), (3.4, -1.6, -3), (3.7, -5.6, -5), (3.4, -8.4, -7.2)], .6)
    # What is inside has shifted.
    fist = sack.part("fist", (-5.4, 1.6, -5.6), (0, .72, 0))
    fist.box(skin, (0, 0, 0), (3.6, 4, 2.8), top=(.8, .7), foot=(.8, .7))
    for i in range(3):
        fist.box(skin, (-1.2 + i * 1.2, .9, -1.6), (.9, 2.2, .8))
    for s, n in SIDES:
        leg = sack.part("leg" + n, (s * 2, -7.6, -.4), (.1, 0, s * -.08))
        leg.box(cloth(SOAKED, ragged=1.4), (0, -1, 0), (3.6, 3.4, 3.6), top=(1.2, 1.2))
        leg.box(flesh(DROWNED), (0, -3.2, 0), (2, 3.6, 2.2))
        leg.box(flesh(DROWNED), (0, -5.2, -1), (2.4, 1.6, 4.2), top=(.9, .8))
    tag = sack.part("tag", (2.6, -13.2, -1.6))
    tag.sheet(paper(), (0, -1.2, 0), (2.4, 3.4), (0, 0, .2), ink=art(["r.r.r", "r.r.r"], {"r": "#7a2c26"}, at=(0, 2)))
    m.anchor("crown", knot, (0, 3, 0), 8)
    m.anchor("back", sack, (0, 1, 8.4), 11)
    m.anchor("side", sack, (8.2, 2, 0), 9)
    m.anchor("side", sack, (-8.2, 2, 0), 9)


@model
def weaver(m):
    """Vault Spider: ribs, boss and web of a vaulted ceiling, gone for a walk."""
    m.fire = (200, 210, 160)
    rib, web, chitin = stone(PALE, lichen=.2), stone(WEATHERED, lichen=.34, soft=.5), stone(LEAD, lichen=.1)
    body = m.part("body", (0, 9.4, 0))
    body.box(chitin, (0, 0, -1.6), (7, 4.4, 8), top=(.8, .8), foot=(.7, .8))
    head = body.part("head", (0, .2, -5.4))
    head.box(chitin, (0, 0, -1.4), (6, 4, 4), top=(.8, .7), foot=(.8, .8), ink=art(
        ["............", "...y....y...", "..yYy..yYy..", ".y.y.yy.y.y.", ".....yy.....", "............"],
        {"y": "#d8a848", "Y": "#fff6cf"}, at=(0, 1), glow="yY"))
    for s, n in SIDES:
        fang = head.part("fang" + n, (s * 1.5, -1.4, -3), (.1, 0, 0))
        fang.box(chitin, (0, -.8, 0), (1.9, 2.6, 1.9))
        fang.box(bronze(.1, BRIGHT), (0, -2.9, .2), (1, 2.6, 1.1), foot=(.3, .3))
    vault = body.part("vault", (0, 1, 3.4), (.28, 0, 0))
    dome = [(8.6, .8), (8, 3.4), (6, 5.6), (3, 6.9), (-.4, 7.2), (-2.8, 5.6)]
    vault.lathe(web, (0, 0, 4), dome, n=8, sz=1.12)
    vault.lathe(cloth(LINEN, fold=.3), (0, 0, 4), [(-2.6, 5.4), (-4.6, 3), (-5, 0)], n=8, sz=1.12)
    for i in range(8):
        a = (i + .5) * PI / 4
        pts = [(-math.sin(a) * r * 1.07, y + .3, 4 - math.cos(a) * r * 1.07 * 1.12) for y, r in dome]
        vault.rope(rib, pts, .75)
    vault.lathe(rib, (0, 0, 4), [(9.9, 1.4), (9.4, 2.4), (8.3, 2.4)], n=8, caps="u")
    vault.lathe(rib, (0, 0, 4), [(.3, 7.9), (-1, 7.9)], n=8, sz=1.1, caps="ud")
    for i in range(8):
        s = -1 if i < 4 else 1
        k = i % 4
        leg = body.part("leg%d" % i, (s * 3, .6, -4 + k * 2.1), (0, s * (.72 - k * .48), 0))
        up = leg.part("up%d" % i, (0, 0, 0), (0, 0, s * -.78))
        up.box(rib, (s * 5.2, 0, 0), (11, 1.9, 1.9))
        up.box(chitin, (s * .8, 0, 0), (2.8, 2.7, 2.7))
        low = up.part("low%d" % i, (s * 10.6, 0, 0), (0, 0, s * 1.95))
        low.box(chitin, (0, 0, 0), (2.7, 2.7, 2.7))
        low.box(rib, (s * 6, 0, 0), (11, 1.5, 1.6))
        low.box(bronze(.3), (s * 13, 0, 0), (4.4, 1, 1), rot=(0, 0, 0))
    m.part("thread", (0, 12, 4)).box(cloth(LINEN), (0, 90, 0), (.4, 180, .4), skip="ud")
    m.anchor("crown", vault, (0, 10, 4), 6)
    m.anchor("back", vault, (0, 2, 11), 8)
    m.anchor("side", vault, (7.4, 4, 4), 6)
    m.anchor("side", vault, (-7.4, 4, 4), 6)


@model
def graveknight(m):
    """Walking Effigy: a lady off her own tomb, slab, cushion, little dog and all. She cannot bend. She can fall over."""
    m.fire = (200, 200, 160)
    pale, base = stone(ASHLAR, lichen=.16, streak=.05), stone(LEAD, lichen=.30, soft=.4, streak=.10)
    slab = m.part("slab", (0, 0, 3.4))
    lower = slab.part("lower", (0, 0, 0))
    lower.box(base, (0, 9.4, 1.4), (15, 19, 3.6), ink=both(text("REST", (7, 4), "s", "#2b322f", scale=1), text("ILL", (9, 11), "s", "#2b322f")))
    lower.box(base, (0, 1.4, -2.2), (15.8, 2.8, 11), top=(.94, .94))
    for s, _ in SIDES:
        lower.box(pale, (s * 7.1, 10.4, -.8), (1.8, 16, 1.8))
    cloth_stone = stone(BONE, lichen=.12, soft=.2)
    lower.box(cloth_stone, (0, 7.4, -2.6), (9.6, 10.4, 5.4), top=(.86, .9))
    for i in range(5):
        lower.box(cloth_stone, (-3.6 + i * 1.8, 7.2, -5.3 + abs(i - 2) * .25), (1, 9.8, 1), rot=(.05, 0, (2 - i) * .035), top=(.7, .8))
    lower.box(cloth_stone, (0, 15.4, -2.4), (8.4, 6.6, 4.8), top=(.92, .94))
    # The dog has not moved either.
    dog = lower.part("dog", (0, 2.8, -5.6), (0, .16, 0))
    dog.box(pale, (0, 1.3, .2), (6.6, 2.6, 3.4), top=(.86, .8))
    dog.box(pale, (-3.4, 2.4, -.8), (2.8, 2.6, 2.8), ink=art([".k.k.", ".....", "..k.."], {"k": "#1c211f"}, at=(0, 1)))
    dog.box(pale, (-4.6, 1.8, -1.8), (1.6, 1.4, 1.6))
    for s in (-1, 1):
        dog.box(pale, (-3.4 + s * 1.2, 3.5, -.2), (.9, 1.8, .8), rot=(.3, 0, s * -.3))
    upper = slab.part("upper", (0, 18.9, 0))
    upper.box(base, (0, 7.4, 1.4), (15, 14.8, 3.6), ink=text("HERE", (7, 8), "s", "#2b322f"))
    upper.box(base, (0, 17.4, 1.4), (15, 5.4, 3.6), top=(.24, 1))
    for s, _ in SIDES:
        upper.box(pale, (s * 7.1, 6.6, -.8), (1.8, 15, 1.8))
        upper.box(pale, (s * 4, 17.4, -.7), (10, 1.7, 1.9), rot=(0, 0, s * .60))
        upper.box(pale, (s * 7.2, 15, -.7), (2.6, 2.6, 2.6), rot=(0, 0, PI / 4))
    upper.box(pale, (0, 20.8, -.4), (2.6, 2.6, 2.4), rot=(0, 0, PI / 4))
    upper.box(cloth_stone, (0, 2.6, -2.6), (8.8, 5.4, 5), top=(1.06, .9))
    upper.box(pale, (0, 9.6, -.9), (11.4, 6.6, 2.4), top=(.92, 1), foot=(.92, 1))
    for s, n in SIDES:
        for y in (6.4, 12.8):
            upper.box(pale, (s * 5.4, y, -1), (1.7, 1.7, 1.7), rot=(0, 0, PI / 4))
        upper.box(cloth_stone, (s * 4.3, 1.4, -3.4), (3, 7.4, 4.6), rot=(-.4, 0, s * .16))
        arm = upper.part("arm" + n, (s * 2.6, -.6, -5.2), (-.10, 0, s * .52))
        arm.box(cloth_stone, (0, 1.4, 0), (2.8, 5, 2.8), foot=(1.2, 1.1))
        arm.box(pale, (s * -.5, 5, -.2), (1.4, 4, 2.4), rot=(0, 0, s * -.5), top=(.8, .7))
    head = upper.part("head", (0, 5.4, -2.6))
    head.box(pale, (0, .4, 0), (3.4, 2.4, 3.2))
    # Worn smooth by five hundred years of being kissed for luck.
    head.box(stone(BONE, soft=.14, wear=.5), (0, 3.6, -.6), (5, 5.8, 4.6), foot=(.74, .8), ink=art(
        ["..........", ".kkk..kkk.", "..g....g..", "..........", "....kk....", "..........", "...kkkk..."], {"k": "#5b635b", "g": "#fff0b8"}, at=(0, 3), glow="g"))
    head.box(cloth_stone, (0, 4.4, .6), (6.8, 7.2, 4.4), top=(.95, 1))
    for s, _ in SIDES:
        head.box(cloth_stone, (s * 2.9, 7.6, 0), (4.2, 3, 4.2), rot=(0, 0, s * .5), top=(.8, .8))
    m.anchor("crown", upper, (0, 20, 1), 9)
    m.anchor("back", upper, (0, 5, 3.4), 13)
    m.anchor("side", upper, (7.8, 12, 1), 9)
    m.anchor("side", upper, (-7.8, 12, 1), 9)


@model
def cultist(m):
    """Chorister: surplice, ruff and hymnal, and organ pipes where the boy should be."""
    m.fire = (240, 200, 120)
    white, red = cloth(LINEN, fold=.7, long=22, broad=1.5, damp=.25), cloth(CASSOCK, fold=.6, long=22, broad=1.6, damp=.2, ragged=1.6)
    gown = m.part("gown", (0, 14, 0))
    gown.lathe(red, (0, 0, 0), [(4, 3.6), (-4, 5), (-13.2, 7.4)], n=8, sz=.9)
    skirt = gown.part("skirt", (0, 3, 0))
    skirt.lathe(cloth(LINEN, fold=.7, long=22, broad=1.5, damp=.25, ragged=1.4), (0, 0, 0), [(0, 4.2), (-6, 6), (-10.6, 7.9)], n=8, sz=.92)
    chest = gown.part("chest", (0, 2, 0))
    chest.box(white, (0, 5, 0), (8.6, 9.6, 6), top=(.92, .8), foot=(1, 1.15))
    chest.box(red, (0, 10, 0), (4.6, 1.6, 4.6))
    ruff = chest.part("ruff", (0, 10.8, 0))
    ruff.lathe(cloth(BONE, fold=1.1, broad=.9, long=6, wear=.7), (0, 0, 0), [(.9, 3), (.5, 6.4), (-1, 6.6), (-1.2, 3)], n=12)
    ruff.lathe(cloth(BONE, fold=1.1, broad=.9, long=6, wear=.7), (0, 1.5, 0), [(.8, 2.4), (.4, 5), (-.9, 5.2), (-1, 2.4)], n=12)
    pipes = ruff.part("pipes", (0, 1.6, 0))
    tin = iron(.06, LEAD, wear=1)
    for i, (x, z, h, w) in enumerate([(-6.2, .5, 7.4, 2.2), (-3.2, -.4, 10.4, 2.5), (0, -.9, 14.6, 2.9), (3.2, -.4, 11.6, 2.5), (6.2, .5, 6.6, 2.2)]):
        p = pipes.part("pipe%d" % i, (x * .5, 0, z), (-.06, 0, x * .035))
        r = w / 2
        p.lathe(tin, (x * .45, 0, 0), [(h, r), (5.2, r)], n=6, inside=dark())
        p.lathe(tin, (x * .45, 0, 0), [(3.4, r), (2.6, r), (0, r * .55)], n=6)
        p.lathe(dark("#1a0d06"), (x * .45, 0, 0), [(5.3, r * .8), (3.2, r * .8)], n=6)
        p.box(lit(TALLOWLIT, .03), (x * .45, 4.2, -r * .82), (w * .8, 1.3, .3))
        p.box(tin, (x * .45, 5.2, -r - .15), (w * 1.02, .7, .7), rot=(.5, 0, 0))
        p.box(tin, (x * .45, 3.3, -r - .15), (w * 1.02, .7, .7), rot=(-.5, 0, 0))
        p.lathe(bronze(.3), (x * .45, 0, 0), [(h - 1, r + .25), (h - 2, r + .25)], n=6)
    for s, n in SIDES:
        arm = chest.part("arm" + n, (s * 4.2, 8.4, 0), (-.8, s * .16, s * .16))
        arm.box(white, (s * .4, -3.8, 0), (3.2, 9.4, 3.6), foot=(1.2, 1.7))
        fore = arm.part("fore" + n, (s * .4, -7.6, 0), (-.7, s * .45, 0))
        fore.box(cloth(LINEN, fold=.7, ragged=2), (0, -1.6, 1.4), (4, 5, 6.6), top=(.8, .5))
        fore.box(red, (0, -3.4, 0), (2.2, 3, 2.2))
        fore.box(cloth(BONE, fold=.1), (0, -5.4, 0), (2, 2.6, 2.4))
    book = chest.part("book", (0, 2.6, -9.6), (-.55, 0, 0))
    for s, n in SIDES:
        leaf = book.part("leaf" + n, (0, 0, 0), (0, 0, s * -.22))
        leaf.box(leather(CASSOCK), (s * 2.7, -.5, 0), (5.4, .5, 7.4))
        leaf.box(paper(), (s * 2.6, .1, 0), (4.8, .8, 6.6))
    book.box(cloth(CASSOCK, ragged=.8), (0, -.9, -4.6), (.9, 3, .3))
    m.anchor("crown", ruff, (0, 13, 0), 6)
    m.anchor("back", chest, (0, 5, 3.2), 10)
    m.anchor("side", chest, (5, 9, 0), 7)
    m.anchor("side", chest, (-5, 9, 0), 7)


# ---------------------------------------------------------------- Act 2, the Casting Floor

@model
def emberling(m):
    """Clinker: what is raked out of a cold grate. It rolls, and it opens."""
    rock, hot = slag(.42, 4.4), coals(.02)
    lump = m.part("lump", (0, 6, 0))
    base = lump.part("base", (0, 0, 4))
    base.box(rock, (0, -2.6, -4), (10.4, 5, 10), rot=(0, .2, 0), top=(1.02, 1), foot=(.6, .66))
    base.box(rock, (3.6, -2.2, -7.4), (4.6, 4.4, 4.4), rot=(.3, .5, .2))
    base.box(rock, (-4.2, -2.4, -2), (4, 4.6, 5.4), rot=(-.2, .3, -.3))
    base.box(rock, (.6, -3.4, -.4), (6, 4, 3.6), rot=(.5, 0, .1))
    base.box(hot, (0, -.5, -4), (8.6, 1.4, 8.4))
    lid = lump.part("lid", (0, 0, 4))
    lid.box(rock, (0, 2.6, -4), (10, 5.2, 9.6), rot=(0, -.24, 0), top=(.56, .6))
    lid.box(rock, (-3, 3.2, -6.8), (4.6, 4.2, 4.6), rot=(.4, .3, .5))
    lid.box(rock, (3.6, 2.8, -2.6), (4.4, 4.8, 5), rot=(-.3, .7, -.2))
    lid.box(rock, (.4, 5, -3.4), (4, 3, 4), rot=(.5, .5, .3))
    lid.box(hot, (0, .5, -4), (8.4, 1.4, 8.2))
    for i, (x, l) in enumerate([(-3, 2.2), (-1, 3), (1.2, 2.4), (3, 2.8)]):
        lid.box(rock, (x, -.2, -8.2), (1.5, l, 1.6), foot=(.3, .4))
        base.box(rock, (x + .9, .2, -8.4), (1.4, l * .8, 1.5), top=(.3, .4))
    for s, _ in SIDES:
        lid.box(lit(FIRE, .02, .62), (s * 2.5, 2.7, -9.05), (1.9, 1.3, .5), rot=(.25, 0, s * -.35))
    m.anchor("crown", lid, (0, 5, -4), 6)
    m.anchor("back", lump, (0, 0, 5), 7)
    m.anchor("side", lump, (5.6, 1, 0), 6)
    m.anchor("side", lump, (-5.6, 1, 0), 6)


@model
def ashen_guard(m):
    """Stoker: a man worn to the shape of his barrow, a bed of live coal in front and a scuttle for a hat."""
    skin, hide, sack = flesh(SKIN, .4, .3), leather(HIDE, soot=.3), cloth(WEATHERED, fold=.4, patch=.2)
    tub, oak = iron(.45), wood(OAK)
    body = m.part("body", (0, 12, 6.4), (.42, 0, 0))
    body.box(hide, (0, 1, 0), (9, 4, 6.4))
    body.box(skin, (0, 7, 0), (11, 9.6, 7.4), top=(1.25, 1.05), foot=(.86, .9))
    body.box(hide, (0, 5, -3.6), (8.6, 11.4, 1.2), top=(.72, 1))
    for s, _ in SIDES:
        body.box(hide, (s * 3, 11.8, -.6), (1.5, 1.2, 8.4), rot=(.1, 0, 0))
    body.box(iron(.3), (0, 1.6, -3.6), (2.4, 2.2, 1.2))
    # The sack he never puts down, and the shovel through its neck.
    load = body.part("load", (0, 9.4, 4), (.2, 0, .1))
    load.box(sack, (0, 1.4, 2.6), (11, 9.6, 7), top=(.62, .7), foot=(.86, .8))
    load.box(sack, (.6, 7.4, 2.2), (5, 3, 4), top=(1.3, 1.3), rot=(0, .3, .1))
    for x, z, r in ((-1, 1.2, .2), (1.2, 2.8, .7), (2, 1, 1.1)):
        load.box(slag(.3, 3), (x, 9, z), (2.6, 2.4, 2.6), rot=(r, r, 0))
    load.rope(rope(), [(-3, 6.2, 0), (0, 6, -.8), (3.4, 6.2, 0), (3.4, 6.2, 4), (0, 6, 5), (-3, 6.2, 4), (-3, 6.2, 0)], .6)
    load.box(oak, (-3.6, 6, 6.4), (1.2, 24, 1.2), rot=(0, 0, .5))
    load.box(iron(.35), (4, 19.8, 6.4), (6.2, 7.6, .8), rot=(0, 0, .5), top=(.8, 1))
    head = body.part("head", (0, 12.4, -2.4), (-.42, 0, 0))
    head.box(skin, (0, .6, 0), (4.6, 3, 4.6))
    head.box(tub, (0, 4, -.4), (7, 6, 7), top=(.78, .74), foot=(1.06, 1.1), ink=art(
        ["................", "................", "..kkkkkkkkkkkk..", ".kyyYYkkkkYYyyk.", "..kkkkkkkkkkkk..", "................", "....k..k..k....."],
        {"k": "#0f0a08", "y": "#e8743b", "Y": "#fbd873"}, glow="yY"))
    head.box(tub, (0, 7.2, -.4), (3.6, 1, 3.6))
    head.box(iron(.2), (0, 8.4, -.4), (.9, 2.4, 5.4), top=(1, .5))
    for s, n in SIDES:
        arm = body.part("arm" + n, (s * 7.4, 10, -.6), (-.62, 0, s * -.10))
        arm.box(skin, (0, -3.4, 0), (4.4, 9.4, 4.8), foot=(.85, .85))
        arm.box(cloth(WEATHERED, ragged=1.2), (0, -.4, 0), (5.2, 5, 5.6))
        fore = arm.part("fore" + n, (0, -7.4, 0), (-.5, 0, 0))
        fore.box(skin, (0, -2.6, 0), (3.6, 6.6, 3.8))
        fore.box(hide, (0, -5.6, 0), (4.6, 4.4, 4.6))
        leg = m.part("leg" + n, (s * 3.2, 12, 7))
        leg.box(cloth(WET, fold=.4), (0, -2.8, 0), (4.6, 7, 5))
        shin = leg.part("shin" + n, (0, -6, 0))
        shin.box(cloth(WET, fold=.4), (0, -1.6, 0), (3.8, 4, 4.2))
        shin.box(leather(HIDE, soot=.4), (0, -4.4, -.8), (4.6, 3.4, 7), top=(.88, .7))
    barrow = m.part("barrow", (0, 5, -11))
    wheel = barrow.part("wheel", (0, -.6, -3))
    wheel.lathe(iron(.4), (0, 0, 0), [(1, 4.4), (-1, 4.4)], n=10, rot=(0, 0, PI / 2))
    for i in range(3):
        wheel.box(oak, (0, 0, 0), (1.4, 8.2, 1.4), rot=(i * PI / 3, 0, 0))
    wheel.box(iron(.2), (0, 0, 0), (4.6, 1.8, 1.8))
    tray = barrow.part("tray", (0, 0, 0))
    for s, n in SIDES:
        tray.box(oak, (s * 5.2, 3.4, 7), (1.6, 1.6, 27), rot=(-.16, s * .06, 0))
        tray.box(tub, (s * 5.9, 8.2, 2.6), (1, 7, 13), rot=(0, 0, s * -.26))
        tray.box(iron(.3), (s * 5, -1, 10), (1.2, 8, 1.4), rot=(.2, 0, 0))
    tray.box(tub, (0, 8.2, -4.2), (11.6, 7, 1), rot=(-.34, 0, 0), top=(1.2, 1))
    tray.box(tub, (0, 8.2, 9.2), (11.4, 7, 1), rot=(.24, 0, 0), top=(1.16, 1))
    tray.box(tub, (0, 5, 2.6), (10.4, 1, 12.6))
    bed = tray.part("bed", (0, 9, 2.6))
    bed.box(coals(.03, .3), (0, .4, 0), (11.4, 3, 12.4), top=(.7, .6))
    for x, z, r in ((-3, -3, .4), (2.6, -1.6, .9), (0, 2.2, .2), (-2.6, 3.4, 1.2), (3.2, 3, .6), (.4, -4, 1)):
        bed.box(slag(.7, 3, .08), (x, 1.9, z), (3.4, 3, 3.4), rot=(r, r * 2, 0))
    m.anchor("crown", head, (0, 7.6, 0), 7)
    m.anchor("back", body, (0, 8, 11.4), 12)
    m.anchor("side", body, (8.4, 11, 0), 8)
    m.anchor("side", body, (-8.4, 11, 0), 8)


@model
def cindermage(m):
    """Bellows-Wight: a forge bellows that got up on its own fire-tongs. It has to breathe in first."""
    board, hide, irons = wood(OAK, 3.4, True), leather(OXHIDE, False), iron(.3)
    body = m.part("body", (0, 14.6, 1), (.16, 0, 0))
    back = body.part("under", (0, 0, -6))
    back.box(board, (0, -.6, 7.4), (14.4, 1.5, 15), top=(1, 1), axis=2)
    back.box(board, (0, -.6, -1.4), (9, 1.5, 4), axis=2)
    back.box(board, (0, -.4, 17.6), (3, 1.4, 6.4), axis=2)
    back.box(irons, (0, -1.5, 7), (10, .8, 1.8))
    lid = body.part("lid", (0, 0, -6), (.30, 0, 0))
    lid.box(board, (0, 1, 7.4), (14.4, 1.5, 15), axis=2)
    lid.box(board, (0, 1, -1), (9, 1.5, 3), axis=2)
    lid.box(board, (0, 1, 17.6), (3, 1.4, 6.4), axis=2)
    lid.box(irons, (0, 2, 4.4), (12.6, .8, 1.8))
    lid.box(irons, (0, 2, 12), (13.6, .8, 1.8))
    # The valve in the lid is a leather flap over a round hole. It watches through it.
    lid.lathe(bronze(.3), (0, 1.6, 7.9), [(.9, 3.3), (0, 3.6)], n=8, caps="u")
    lid.lathe(lit(FIRE, .02, .3), (0, 1.75, 7.9), [(1, 2.2), (.9, 2.2)], n=8, caps="u")
    flap = lid.part("flap", (0, 2.7, 10.4), (.35, 0, 0))
    flap.box(hide, (0, .2, -2.4), (4.8, .5, 5))
    for i in range(3):
        fold = body.part("fold%d" % i, (0, 0, -6), (.06 + i * .09, 0, 0))
        fold.box(leather(OXHIDE, False), (0, .3, 7.6), (13.2, 1.7, 14.4), top=(1.06, 1.03), foot=(.84, .9))
    throat = body.part("throat", (0, .3, -8))
    throat.box(irons, (0, 0, .6), (6.4, 4, 3.4), top=(.9, 1))
    throat.lathe(irons, (0, 0, 0), [(3, 2.3), (-6, 1.4), (-6.6, 2), (-7.6, 2)], n=8, rot=(-PI / 2, 0, 0), inside=dark())
    for s, _ in SIDES:
        throat.box(lit(FIRE, .02, .66), (s * 3.25, .9, -.2), (.3, 1.5, 1.7), rot=(.2, 0, 0))
        throat.box(lit(FIRE, .02, .66), (s * 1.9, 1.2, -1.2), (1.5, 1.2, .3), rot=(0, 0, s * -.3))
    glow = throat.part("mouth", (0, 0, -7.7))
    glow.box(lit(FIRE, .05, .5), (0, 0, 0), (2.4, 2.4, .3), rot=(0, 0, PI / 4))
    for s, n in SIDES:
        leg = m.part("leg" + n, (s * 4.6, 14.6, 2.4), (.55, 0, s * -.06))
        leg.box(irons, (0, -3.6, 0), (1.7, 8.4, 1.9))
        leg.lathe(irons, (0, 0, 0), [(1.2, 2), (-1.2, 2)], n=6, caps="ud", rot=(0, 0, PI / 2))
        shin = leg.part("shin" + n, (0, -7.6, 0), (-1.05, 0, 0))
        shin.box(irons, (0, -3.6, 0), (1.4, 8, 1.6))
        shin.lathe(irons, (0, 0, 0), [(1, 1.5), (-1, 1.5)], n=6, caps="ud", rot=(0, 0, PI / 2))
        foot = shin.part("foot" + n, (0, -7.4, 0), (.5, 0, 0))
        for k in (-1, 1):
            foot.box(irons, (k * 1.2, -.2, -2), (1.1, 1.3, 5.6), rot=(.08, k * -.28, 0), top=(.8, 1))
        foot.box(irons, (0, -.2, 1.4), (1.2, 1.2, 3))
    m.anchor("crown", lid, (0, 2, 4), 7)
    m.anchor("back", lid, (0, 0, 15), 10)
    m.anchor("side", body, (7, 1, 2), 8)
    m.anchor("side", body, (-7, 1, 2), 8)


@model
def slagbomb(m):
    """Bad Pour: a bell that would not set. The shoulder came out well enough; the rest is still deciding."""
    good, crust, hot = bronze(.10, wear=1), slag(.5, 5, .06), coals(.02, .3)
    skirt = m.part("skirt", (0, 0, 0))
    skirt.lathe(crust, (0, 0, 1), [(5.4, 6.4), (2.6, 8.6), (.4, 10.4), (0, 10.4)], n=8, sz=1.1)
    skirt.lathe(hot, (0, 0, 1), [(.9, 10.4), (.05, 11.6)], n=8, sz=1.1)
    for i, (a, r, w, h) in enumerate([(.3, 9.4, 6, 3.6), (1.3, 10, 5, 2.8), (2.2, 9, 6.6, 4.4), (3.3, 10.4, 5.4, 3), (4.2, 9.2, 6, 4), (5.3, 9.8, 5, 3)]):
        drip = m.part("toe%d" % i, (-math.sin(a) * r, 0, 1 - math.cos(a) * r), (0, a, 0))
        drip.box(crust, (0, h * .4, .8), (w, h, 5.4), top=(.6, .55))
        drip.box(hot, (0, .5, -1.4), (w * .7, 1, 2.6), top=(.8, .8))
    bell = m.part("bell", (0, 4.2, 1), (.10, 0, .34))
    bell.lathe(good, (0, 0, 0), [(11.6, 1.6), (11.2, 3.4), (9.4, 5), (5, 5.7), (1.4, 6.7)], n=8, caps="u")
    bell.lathe(slag(.5, 5, .07), (0, 0, 0), [(1.4, 6.7), (-1.4, 8), (-3, 8.8)], n=8)
    bell.lathe(bronze(.05, BRIGHT), (0, 0, 0), [(8.4, 5.6), (7.4, 5.8)], n=8, caps="ud")
    bell.rope(bronze(.1), [(-1.6, 11.4, 0), (-1.8, 13.6, 0), (0, 14.4, 0), (1.8, 13.6, 0), (1.6, 11.4, 0)], .8)
    # Two blowholes and a split, which is as much of a face as it managed.
    for x, y, z, w in ((-2.4, 5.8, -5.5, 2.3), (2.5, 4.6, -6, 1.7)):
        bell.box(iron(.3), (x, y, z), (w + 1.1, w + .9, .8), rot=(0, x * -.14, .3))
        bell.box(lit(FIRE, .03, .5), (x, y, z - .35), (w, w - .2, .4), rot=(0, x * -.14, .3))
    split = bell.part("split", (.2, 1.2, -6.9), (-.2, 0, 0))
    split.box(lit(FIRE, .05, .4), (-1.4, .4, 0), (3.4, 1, .6), rot=(0, 0, .3))
    split.box(lit(FIRE, .05, .4), (1.6, .3, 0), (3.6, .9, .6), rot=(0, 0, -.4))
    split.box(lit(FIRE, .05, .3), (-2.4, -1, -.1), (.9, 2.6, .5))
    split.box(lit(FIRE, .05, .3), (1.9, -1.5, -.1), (.8, 3.4, .5))
    blister = bell.part("blister", (4.4, 7, 2.4))
    # Skinned over, and thin where it is about to go.
    blister.lathe(slag(1.1, 2.6, .09), (0, 0, 0), [(2.2, .5), (1.6, 1.7), (0, 2.4), (-1.6, 1.7), (-2.2, .5)], n=8, caps="ud")
    blister.box(hot, (.9, .5, -.9), (2.4, 2, 2.4), rot=(.3, .7, .2), top=(.6, .6), foot=(.6, .6))
    m.part("pool", (0, .25, 0)).box(pool(FIRE, True), (0, 0, 0), (34, 0, 34), skip="nswed")
    m.anchor("crown", bell, (0, 13, 0), 7)
    m.anchor("back", bell, (0, 5, 6), 9)
    m.anchor("side", bell, (6, 6, 0), 8)
    m.anchor("side", bell, (-6, 6, 0), 8)


@model
def forge_golem(m):
    """Mould-Man: a casting flask in the shape of a man, strapped shut. The man inside has set, and is knocking."""
    shell, strap, cast = clay(LOAM, cell=8, soot=.4, heat=.22), iron(.4), bronze(.06, BRONZE, 1, .16)
    fin = bronze(0, BRIGHT)

    def girdle(p, y, w, d, t=1.6):
        for z in (-1, 1):
            p.box(strap, (0, y, z * (d / 2 + .25)), (w + 1.4, t, .9))
        for x in (-1, 1):
            p.box(strap, (x * (w / 2 + .25), y, 0), (.9, t, d + .6))
    hips = m.part("hips", (0, 13, 1))
    hips.box(shell, (0, 1, 0), (15, 5.6, 10.4), foot=(.86, .9))
    girdle(hips, 1.4, 15, 10.4)
    body = hips.part("body", (0, 3.4, 0), (.10, 0, 0))
    # The casting.
    body.box(cast, (0, 8.6, -.6), (15, 17, 7.4), top=(1.1, 1), foot=(.8, .9))
    body.box(fin, (0, 9, -4.6), (.6, 16, 1))
    for y in (5, 9.4, 13.8):
        body.box(cast, (0, y, -4.5), (10.6, 2.4, 1.1), top=(.9, 1))
    # The back half of the flask, which it wears like a door.
    body.box(shell, (0, 9.4, 4.4), (21.4, 20, 5.6), top=(.94, 1), foot=(.9, 1))
    for y in (3.4, 15):
        body.box(strap, (0, y, 7.4), (22, 1.7, .9))
        for s in (-1, 1):
            body.box(strap, (s * 11, y, 4.6), (.9, 1.7, 6.2))
            body.box(strap, (s * 11.7, y, 1.4), (1.8, 3, 1.8))
    cope = body.part("cope", (-10.4, 0, 1.6))
    # A corner went the last time it hit something.
    cope.box(shell, (6.2, 9.4, -3.6), (12.8, 20, 5.6), top=(.96, .96), foot=(.9, .9))
    cope.box(shell, (16.6, 4.4, -3.6), (8.8, 9.6, 5.6), top=(.9, .96), foot=(.8, .9))
    cope.box(shell, (13.8, 10.8, -3.6), (4.4, 5.6, 5.4), top=(.5, .96), lean=(-1, 0))
    cope.box(shell, (18.8, 18, -3.4), (4.4, 3, 5.4), foot=(.6, .9), lean=(0, 0))
    cope.box(shell, (6.4, 9.6, -6.8), (9, 13.4, 1.4), top=(.86, .7), foot=(.9, .7))
    for y in (3.4, 15):
        cope.box(strap, (10.4, y, -6.8), (22, 1.7, 1.1))
        for s in (0, 1):
            cope.box(strap, (s * 21.2 - .2, y, -3.6), (.9, 1.7, 6))
    for y in (3.4, 15):
        cope.box(wood(OAK), (21.4, y, -.4), (2, 1.4, 4.4), foot=(1, .5))
    cope.box(lit(FIRE, .03, .25), (5.2, 11.4, -7.5), (.8, 5.4, .4), rot=(0, 0, .3))
    cope.box(lit(FIRE, .03, .25), (6.6, 7.4, -7.5), (.7, 3.8, .4), rot=(0, 0, -.5))
    head = body.part("head", (0, 18.6, -1.6), (-.06, 0, 0))
    head.box(cast, (0, 2.4, 0), (7, 6.6, 6.6), top=(.86, .86), ink=art(
        ["..............", "..............", "..............", ".kkkkk..kkkkk.", ".kyYyk..kyYyk.", ".kkkkk..kkkkk.", "..............", "..............", "....kkkkkk...."],
        {"k": "#1f150e", "y": "#e8743b", "Y": "#fff6cf"}, glow="yY"))
    head.box(fin, (0, 6, -.2), (.6, 1, 6))
    head.box(cast, (0, 1.6, -3.7), (1.5, 2.2, 1.2), top=(.6, .5))
    mask = head.part("mask", (0, 0, 0))
    mask.box(shell, (0, 2.6, .4), (9.4, 8, 8.2), top=(.82, .82), ink=art(
        [".kkkkkk....kkkkkk.", ".kyyYYk....kYYyyk.", ".kkkkkk....kkkkkk."], {"k": "#1a0d08", "y": "#e8743b", "Y": "#fbd873"}, at=(0, 5), glow="yY"))
    mask.box(strap, (0, .4, .4), (10, 1.5, 9.4))
    # Pouring cup and riser. This is where they filled it.
    mask.lathe(shell, (-1, 6, .6), [(4.4, 3.8), (0, 2)], n=8, inside=lit(FIRE, .02, .2))
    mask.lathe(shell, (3, 5.6, 1.6), [(2.6, 1.3), (0, 1.3)], n=6, inside=lit(FIRE, .02, .2))
    for s, n in SIDES:
        arm = body.part("arm" + n, (s * 12, 15.6, 0), (0, 0, s * -.10))
        arm.box(cast, (s * 1.6, -6.4, 0), (5.4, 15.4, 5.4))
        arm.box(cast, (s * 1.6, -16.8, -.4), (7.6, 8, 7.4), top=(.86, .86))
        for k in range(3):
            arm.box(fin, (s * 1.6 + (k - 1) * 2.4, -19, -4.2), (.5, 3, .7))
        cuff = arm.part("cuff" + n, (s * 1.6, 0, 0))
        fist = arm.part("fist" + n, (s * 1.6, -10, 0))
        if s < 0:
            cuff.box(shell, (0, -3, 0), (9.4, 13, 10), top=(.9, .9))
            girdle(cuff, .8, 9, 9.4)
            girdle(cuff, -7, 9.2, 9.8)
            fist.box(shell, (0, -5, -.2), (11, 11.4, 11.6), top=(.86, .86))
            girdle(fist, -4.6, 10.6, 11, 2)
            fist.box(lit(FIRE, .02, .2), (1.4, -7.4, -6.1), (.7, 4, .4), rot=(0, 0, .4))
        else:
            # This arm is nearly out already.
            cuff.box(shell, (0, .8, 0), (9.4, 6.4, 10), top=(.9, .9), foot=(1, .96))
            cuff.box(shell, (1.6, -4, 1.4), (6, 5, 6.6), foot=(.5, .6))
            girdle(cuff, .8, 9, 9.4)
            fist.box(shell, (.6, -8.4, 1), (9.6, 4, 9), top=(1, .8))
        leg = m.part("leg" + n, (s * 4.4, 13.2, 1.4))
        leg.box(cast, (0, -4, 0), (4.6, 8, 5))
        leg.box(shell, (0, -8.4, -.4), (7.8, 9.6, 9.4), top=(.86, .8))
        girdle(leg, -8.4, 7.2, 8.6)
    m.anchor("crown", head, (0, 7, 0), 10)
    m.anchor("back", body, (0, 10, 7.4), 18)
    m.anchor("side", body, (13, 18, 0), 11)
    m.anchor("side", body, (-13, 18, 0), 11)


@model
def flamecaller(m):
    """Tapster: a pot-bellied furnace with a spigot, on its rounds. What it has on tap is Clinkers."""
    lag, hoop, pipe = clay(cell=6, soot=.3, heat=.2), iron(.35), iron(.5)
    belly = m.part("belly", (0, 14, 0))
    belly.lathe(lag, (0, 0, 0), [(11.6, 3.4), (10, 6.6), (5, 8.7), (-1, 9), (-5, 7.6), (-7, 5)], n=8, caps="d")
    for y, r in ((8.6, 7.6), (2, 9.1), (-4.4, 8)):
        belly.lathe(hoop, (0, 0, 0), [(y + .8, r), (y - .8, r + .15)], n=8, caps="ud")
    belly.box(hoop, (0, 4.6, -8.3), (8.6, 8, 1.6))
    door = belly.part("door", (-3.4, 4.6, -9.2))
    door.box(iron(.2), (3.4, 0, -.2), (6.8, 6.2, 1), ink=art(
        ["..............", ".kkkk....kkkk.", ".kyYk....kYyk.", ".kkkk....kkkk.", "..............", "..............", ".k.k.k.k.k.k..", ".y.y.y.y.y.y..", ".y.y.y.y.y.y..", ".k.k.k.k.k.k.."],
        {"k": "#140c08", "y": "#e8743b", "Y": "#fbd873"}, glow="yY"))
    door.box(iron(.2), (.2, 0, -.4), (1, 5.4, 1.2))
    belly.box(lit(FIRE, .05, .35), (0, 4.6, -8.6), (6.6, 6, 1.1))
    tap = belly.part("tap", (0, -2.4, -8.6))
    tap.lathe(bronze(.1, BRIGHT), (0, 0, 0), [(1, 1.9), (0, 1.5), (-5, 1.2)], n=6, rot=(-PI / 2, 0, 0), caps="ud")
    tap.box(bronze(.1, BRIGHT), (0, -1.6, -4.6), (2, 3, 2))
    key = tap.part("key", (0, 1, -3))
    key.box(bronze(.1, BRIGHT), (0, 1, 0), (.9, 2.4, .9))
    key.box(bronze(.1, BRIGHT), (0, 2.4, 0), (4.6, 1.1, 1.1))
    pour = tap.part("pour", (0, -3, -4.6))
    pour.box(lit(FIRE, .05, .5), (0, -4, 0), (1.5, 8.4, 1.5), foot=(1.5, 1.5))
    neck = belly.part("neck", (0, 11, 0))
    neck.lathe(pipe, (0, 0, 0), [(8, 2.5), (0, 3)], n=6)
    neck.lathe(hoop, (0, 0, 0), [(5, 2.9), (3.8, 2.9)], n=6, caps="ud")
    cap = neck.part("cap", (0, 9.6, 0))
    cap.lathe(pipe, (0, 0, 0), [(3, .8), (0, 5), (-.7, 5)], n=8, caps="u")
    for i in range(3):
        a = i * 2 * PI / 3
        cap.box(hoop, (math.sin(a) * 2.4, -1.4, math.cos(a) * 2.4), (.7, 2.8, .7))
    neck.lathe(lit(FIRE, .02, .3), (0, 7.4, 0), [(.1, 2.2), (0, 2.2)], n=6, caps="u")
    for s, n in SIDES:
        arm = belly.part("arm" + n, (s * 8.2, 7, 0), (-.5, 0, s * -.28))
        arm.lathe(hoop, (0, 0, 0), [(2, 2.6), (-2, 2.6)], n=6, caps="ud", rot=(0, 0, PI / 2))
        arm.box(pipe, (s * .6, -4, 0), (2.8, 8.4, 2.8))
        fore = arm.part("fore" + n, (s * .6, -8, 0), (-.8, 0, 0))
        fore.box(pipe, (0, -3, 0), (2.4, 7, 2.4))
        fore.box(leather(HIDE, soot=.2), (0, -6.4, 0), (4.4, 4.6, 4.6))
        if s < 0:
            rod = fore.part("rod", (0, -6.6, 0), (1.3, 0, 0))
            rod.box(iron(.2), (0, 4, 0), (1.1, 34, 1.1))
            rod.box(iron(.2), (0, -13, -1.6), (1, 1.1, 4.4), rot=(.4, 0, 0))
            rod.box(lit(FIRE, .02, .4), (0, -13.4, -3.4), (1.2, 1.3, 1.6), rot=(.4, 0, 0))
        else:
            jug = fore.part("jug", (0, -6.8, -1), (1.3, 0, 0))
            jug.lathe(bronze(.2), (0, -4.6, -2), [(5, 2.2), (4, 1.8), (1, 3), (-1.6, 2.8)], n=6, caps="d", inside=lit(FIRE, .03, .3))
            jug.box(bronze(.2), (0, -2.4, 1.2), (.9, 4, 1.6))
        leg = m.part("leg" + n, (s * 4, 8.4, .6))
        leg.box(pipe, (0, -3, 0), (3.2, 6.4, 3.2))
        leg.box(iron(.4), (0, -7, -1), (5.4, 2.8, 7.6), top=(.8, .64))
    m.anchor("crown", cap, (0, 3, 0), 7)
    m.anchor("back", belly, (0, 3, 9), 14)
    m.anchor("side", belly, (8.4, 8, 0), 9)
    m.anchor("side", belly, (-8.4, 8, 0), 9)


# ---------------------------------------------------------------- Act 3, the Belfry, Inverted

@model
def voidling(m):
    """Deathwatch Beetle: the size of a dog, and fed on bell frames. It knocks before it comes in."""
    m.fire = (230, 180, 100)
    shell, hide = wood(ramp("#140d0a", "#241711", "#38251a", "#523726", "#6e4d35", "#8d6a4b"), wear=1), leather(OXHIDE, False)
    body = m.part("body", (0, 4.6, 0))
    body.box(hide, (0, -.4, 2), (9.4, 3.6, 13), top=(.9, .9), foot=(.7, .8))
    body.box(cloth(LINEN, fold=.2), (0, .9, 3), (8, 1, 11), axis=2)

    def bored(s, c, a, e):
        import numpy as np
        if s.name in "ue":
            for i, (x, y) in enumerate(((3, 5), (7, 12), (4, 17), (8, 21), (2, 11))):
                if y + 1 < c.shape[0] and x + 1 < c.shape[1]:
                    c[y:y + 2, x:x + 2] = (11, 9, 8)
                    c[y + 1, x + 1] = (122, 92, 64)
        return c, a, e
    for s, n in SIDES:
        wing = body.part("wing" + n, (s * .4, 2, -3.4))
        wing.box(shell, (s * 2.8, 3.4, 6), (4.6, 2.4, 10.4), top=(.6, .78), lean=(s * -.8, -.2), foot=(1.04, 1.04), axis=2)
        wing.box(shell, (s * 2.9, .9, 6.4), (6, 3, 13.4), top=(.84, .86), lean=(s * -.4, -.2), foot=(1, .96), axis=2, ink=bored)
        wing.box(bronze(.4), (s * .2, 4.6, 5.6), (.5, .5, 8.6))
        fly = body.part("fly" + n, (s * 1, 1.6, -2))
        fly.box(strands(BONE, .95), (s * 5, .1, 5), (9, 0, 12), skip="nswed", axis=2)
        for k in range(3):
            leg = body.part("leg%s%d" % (n, k), (s * 3.6, -1.4, -2.4 + k * 4), (0, s * (.6 - k * .6), s * -.35))
            leg.box(hide, (s * 2.4, 0, 0), (5.4, 1.3, 1.3))
            low = leg.part("low%s%d" % (n, k), (s * 4.8, 0, 0), (0, 0, s * 1.15))
            low.box(hide, (s * 2.2, 0, 0), (5, 1, 1))
            low.box(bronze(.2), (s * 4.8, 0, 0), (1.4, .7, 1.8))
    hood = body.part("hood", (0, .6, -4))
    hood.box(shell, (0, 1, -2.4), (11.2, 5, 6.4), top=(.76, .76), lean=(0, .5), axis=0)
    hood.box(shell, (0, 4.4, -1.8), (7.4, 2.4, 4.6), top=(.6, .7), lean=(0, .3), axis=0)
    hood.box(shell, (0, 1.6, -5.4), (9, 2, 2.4), top=(.8, .4), lean=(0, .5), axis=0)
    head = hood.part("head", (0, -.4, -4.6))
    head.box(hide, (0, -.4, -1.4), (6, 3.6, 3.4), foot=(.8, .8))
    for s, n in SIDES:
        head.box(lit(TALLOWLIT[:3], .03, .3), (s * 2.5, .5, -2.4), (1.2, 1.2, 1.2))
        head.box(shell, (s * 1, -2, -3), (1.1, 1.4, 1.8), foot=(.6, .6))
        horn = head.part("horn" + n, (s * 1.8, 1.2, -2.8), (-.5, s * -.5, 0))
        horn.box(hide, (0, 0, -2), (.8, .8, 4.4))
        horn.box(hide, (0, .2, -5), (1.5, 1.1, 2.4))
    m.anchor("crown", hood, (0, 5.4, -1.6), 5)
    m.anchor("back", body, (0, 3.4, 8), 7)
    m.anchor("side", body, (4.6, 2, 2), 5)
    m.anchor("side", body, (-4.6, 2, 2), 5)


@model
def stalker(m):
    """Steeplejack: all arm, his own ladder on his back. He does not use the stairs."""
    m.fire = (170, 210, 230)
    coat, bind, irons, oak = cloth(SKYCLOTH, fold=.6, patch=.22), cloth(LINEN, fold=.3, patch=.1), iron(.3), wood(OAK)
    body = m.part("body", (0, 19, 3), (.72, 0, 0))
    body.box(coat, (0, 5.4, 0), (7.6, 11.4, 5.2), top=(1.2, 1.1))
    body.box(leather(HIDE), (0, .6, 0), (7.4, 2, 5.6))
    for x, h in ((-3, 3.4), (-1, 4), (2.6, 3)):
        body.box(irons, (x, -1.6, 2.8), (.9, h, .9))
    # Rope over the shoulder, in a coil he has never needed to finish.
    for k in range(2):
        pts = [(math.sin(a) * (6 + k * .5), 6 + math.cos(a) * (7.4 + k * .5), -math.sin(a) * .6 + (3.6 if abs(a - PI) < 9 else 0) * math.sin(a * .5) - 3.1 + k) for a in [i * PI / 5 for i in range(11)]]
        body.rope(rope(), pts, .75)
    ladder = body.part("ladder", (0, 6, 4), (-.42, 0, .08))
    for s, _ in SIDES:
        ladder.box(oak, (s * 3, 5, 0), (1.2, 34, 1.2))
        ladder.box(irons, (s * 3, 22, -.8), (1.3, 1.3, 3))
        ladder.box(irons, (s * 3, 21, -2), (1.3, 3, 1.1))
    for i in range(7):
        ladder.box(oak, (0, -9 + i * 4.6, 0), (6, 1, 1))
    head = body.part("head", (0, 11.4, -2.4), (-.80, 0, 0))
    head.box(bind, (0, 1.8, -1.4), (5.4, 6, 5.8), top=(.95, .95), foot=(.7, .7))
    head.box(leather(HIDE), (0, 2.6, -1.4), (5.8, 1, 6.2))
    head.lathe(bronze(.1, BRIGHT), (-1, 2.6, -4.2), [(3.4, 1.4), (1.6, 1.4), (1.6, 1.8), (0, 1.8)], n=8, rot=(PI / 2, 0, 0))
    head.lathe(lit(COLD, .03, .5), (-1, 2.6, -4.2), [(3.1, 1.3), (3, 1.3)], n=8, caps="u", rot=(PI / 2, 0, 0))
    head.box(cloth(CASSOCK, fold=.3), (0, 5.2, -.6), (6.6, 2, 7), rot=(-.16, 0, 0), top=(.86, .86))
    head.box(cloth(CASSOCK, fold=.3), (0, 5, -5), (5, .7, 2.2), rot=(-.1, 0, 0))
    scarf = head.part("scarf", (1.6, -.6, 1.4), (.3, .2, 0))
    scarf.box(cloth(CASSOCK, ragged=2), (0, -3.6, .4), (2.4, 8, .5))
    for s, n in SIDES:
        arm = body.part("arm" + n, (s * 5.2, 10, 0), (-1.15, 0, s * -.24))
        arm.box(coat, (0, -5.4, 0), (3, 12.4, 3.2), foot=(.8, .8))
        arm.box(coat, (0, -.2, 0), (4, 3.4, 4.2))
        fore = arm.part("fore" + n, (0, -11.4, 0), (.30, 0, s * .12))
        fore.box(bind, (0, -6, 0), (2.2, 13, 2.4))
        for k in range(3):
            fore.box(leather(HIDE), (0, -3 - k * 3.4, 0), (2.7, .9, 2.9))
        hook = fore.part("hook" + n, (0, -12.6, 0))
        hook.box(bind, (0, -.8, 0), (3, 3, 3.2))
        hook.box(irons, (0, -3.6, -.4), (1.1, 4.6, 1.3))
        hook.box(irons, (0, -5.6, -1.8), (1, 1.2, 3.6), rot=(.25, 0, 0))
        hook.box(irons, (0, -4.6, -3.6), (.9, 2.8, 1), rot=(-.4, 0, 0), top=(.4, .4))
        leg = m.part("leg" + n, (s * 2.8, 19, 3.6), (-.75, s * -.3, s * -.10))
        leg.box(coat, (0, -4.4, 0), (3.4, 10.4, 3.8), foot=(.8, .8))
        shin = leg.part("shin" + n, (0, -9.2, 0), (1.25, 0, 0))
        shin.box(bind, (0, -4.6, 0), (2.3, 10, 2.5))
        shin.box(leather(HIDE), (0, -1, -.4), (2.9, 2.8, 2.9))
        foot = shin.part("foot" + n, (0, -9.6, 0), (-.5, 0, 0))
        foot.box(leather(HIDE, soot=.3), (0, -1, -1.4), (3.2, 2.2, 6), top=(.85, .7))
        foot.box(irons, (0, -2.1, -3.4), (2.6, 1, 1.2))
    m.part("rope", (0, 24, 0)).box(rope(), (0, 90, 0), (1.3, 180, 1.3), skip="ud")
    m.anchor("crown", head, (0, 6, -1.2), 6)
    m.anchor("back", body, (0, 6, 5), 9)
    m.anchor("side", body, (5.6, 11, 0), 7)
    m.anchor("side", body, (-5.6, 11, 0), 7)


@model
def null_seer(m):
    """Dead Ringer: he took hold of the rope in some other century, and it has had him up and down ever since."""
    m.fire = (170, 210, 230)
    shirt, coat, skin = cloth(LINEN, fold=.6, patch=.12), cloth(SKYCLOTH, fold=.6), flesh(SOAKED, .3, .2)
    line = m.part("line", (0, 46, -4))
    line.box(rope(), (0, 90, 0), (1.5, 182, 1.5), skip="ud")
    hang = m.part("hang", (0, 46, -4))
    grip = hang.part("grip", (0, 0, 0))
    grip.lathe(sally(), (0, 0, 0), [(5.4, .8), (4.4, 1.9), (-6.6, 2.1), (-8, .8)], n=8)
    grip.box(rope(), (0, -14, 0), (1.3, 14, 1.3))
    tail = grip.part("tail", (0, -20, 0))
    tail.box(rope(), (0, -5.6, 0), (1.3, 12, 1.3))
    tail.rope(rope(), [(0, -10.6, 0), (1.8, -12.4, .4), (0, -14.4, 0), (-1.6, -12.4, -.4), (0, -10.4, 0)], .65)
    body = hang.part("body", (-3, -13.6, 3.4), (.05, 0, 0))
    body.box(shirt, (0, -4.6, 0), (8.6, 10.4, 5), top=(1.1, 1), foot=(.84, .9))
    for s, _ in SIDES:
        body.box(coat, (s * 3.2, -5.4, .2), (3.2, 12, 6), top=(1.1, 1), rot=(0, 0, s * -.05))
    body.box(coat, (0, -5, 2.6), (9.4, 12, 1.2), top=(1.1, 1))
    body.box(leather(HIDE), (0, -9.4, 0), (8, 1.8, 5.6))
    skirts = body.part("skirts", (0, -10, 2.8), (.25, 0, 0))
    for s, _ in SIDES:
        skirts.box(cloth(SKYCLOTH, fold=.6, ragged=3.4), (s * 2.5, -5.6, 0), (4.8, 12, .9), rot=(0, 0, s * .08), top=(.9, 1))
    # Wadding over both ears. He went deaf first, and still did not stop.
    head = body.part("head", (0, 1, -.6), (-.12, .1, -.12))
    head.box(skin, (0, 2.6, 0), (6, 7, 6), foot=(.72, .8), ink=art(
        ["............", "............", ".ssss..ssss.", "s.kk.ss.kk.s", ".ssss..ssss.", "............", "....kkkk....", "...kyYYyk...", "...kYYYYk...", "...kyYYyk...", "....kkkk...."],
        {"k": "#171c24", "s": "#565c46", "y": "#54808f", "Y": "#d6eef2"}, at=(0, 1), glow="yY"))
    head.sheet(strands(LEAD, .55), (0, 3.4, 3.2), (7, 9), (.1, PI, 0))
    head.box(leather(HIDE), (0, 5.9, .2), (6.6, 1, 1.8))
    for s, _ in SIDES:
        head.lathe(sally(), (s * 3.4, 2.8, .2), [(1, 2), (.4, 2.8), (-.8, 2.8)], n=8, caps="ud", rot=(0, 0, s * PI / 2))
    for s, n in SIDES:
        arm = body.part("arm" + n, (s * 5, -.6, 0), (.11, -.24, .14) if s < 0 else (-.02, -.99, .64))
        arm.box(shirt, (0, 4.4, 0), (3.4, 10.4, 3.6), foot=(1.2, 1.2))
        arm.box(coat, (0, .4, 0), (4.4, 4.6, 4.6))
        fore = arm.part("fore" + n, (0, 9, 0), (.66, -1.07, .14) if s < 0 else (-.67, -.62, -1.56))
        fore.box(shirt, (0, 1.6, 0), (3, 4.4, 3.2))
        fore.box(skin, (0, 4.4, 0), (2.2, 4, 2.3))
        fore.box(skin, (0, 7, 0), (3, 3, 3.2))
        leg = body.part("leg" + n, (s * 2.3, -10, .4), (-1.05, 0, s * -.06))
        leg.box(cloth(WET, fold=.4), (0, -3.4, 0), (3.6, 8.4, 4), foot=(.88, .88))
        shin = leg.part("shin" + n, (0, -7, 0), (1.7, 0, 0))
        shin.box(cloth(LINEN, damp=.2), (0, -3, 0), (2.6, 6.4, 2.8))
        shin.box(leather(HIDE), (0, -6.8, -1), (3.4, 2.4, 5.8), top=(.86, .7))
        shin.box(bronze(.5), (0, -6, -3.4), (1.8, .6, 1), rot=(.2, 0, 0))
    m.anchor("crown", head, (0, 6, 0), 6)
    m.anchor("back", body, (0, -3, 3.4), 9)
    m.anchor("side", body, (5.4, 0, 0), 7)
    m.anchor("side", body, (-5.4, 0, 0), 7)


@model
def herald(m):
    """Deacon: the processional banner of a parish with nobody left to carry it, and a censer to keep it company."""
    m.fire = (150, 210, 180)
    robe, green, metal = cloth(LINEN, fold=.7, long=22, broad=1.6, damp=.2, ragged=1.4), cloth(ramp("#10211e", "#1b3530", "#294c44", "#3a675b", "#528574", "#76a592"), fold=.5, long=26, broad=2.6), bronze(.24)
    pole = m.part("pole", (0, 0, 1))
    pole.lathe(robe, (0, 0, 1), [(27, 2.8), (16, 4.2), (3, 6.2)], n=8, sz=.85)
    pole.lathe(cloth(CASSOCK, fold=.6, broad=1.6), (0, 0, 1), [(6, 5.2), (1.6, 6)], n=8, sz=.82)
    for s, n in SIDES:
        foot = m.part("foot" + n, (s * 2.4, 2.4, 1.6))
        foot.box(leather(HIDE, soot=.3), (0, -1.2, -1.6), (3.6, 2.4, 6.6), top=(.84, .66))
    mast = pole.part("mast", (0, 22, 0))
    mast.box(wood(OAK), (0, 6, 0), (1.7, 30, 1.7))
    mast.box(wood(OAK), (0, 17, -.6), (21, 1.8, 1.8), axis=0)
    mast.box(metal, (0, 17, -.6), (3.6, 3.2, 2.8))
    for s, _ in SIDES:
        mast.lathe(metal, (s * 11, 17, -.6), [(1.6, .6), (.6, 1.5), (-.8, 1.5), (-1.6, .6)], n=6, rot=(0, 0, s * PI / 2), caps="ud")
        mast.box(rope(), (s * 5, 16.6, -.6), (1.2, 2.6, 2.4))
    # Where a head would be: the cap that puts the candles out.
    snuff = mast.part("snuff", (0, 20.4, 0))
    snuff.lathe(metal, (0, 0, 0), [(9, .5), (7.6, 1.2), (1, 3.6), (0, 4.2), (-.8, 4.2)], n=8, caps="u", inside=dark())
    snuff.lathe(bronze(0, BRIGHT), (0, 0, 0), [(4.6, 2.5), (3.6, 2.85)], n=8, caps="ud")
    snuff.lathe(lit(COLD, .02, .3), (0, -.6, 0), [(.1, 3.4), (0, 3.4)], n=8, caps="d")
    snuff.box(metal, (0, 9.6, 0), (1.2, 1.6, 1.2))

    def bell(s, c, a, e):
        import numpy as np
        from .common import rgb
        if s.name not in "ns":
            return c, a, e
        x, y = np.abs(s.x - s.w / 2), s.y - 6.2
        half = np.where(y < 2, 1.4 + y * .7, np.where(y < 8, 2.8 + (y - 2) * .32, 4.8 + (y - 8) * 1.1))
        on = (y > 0) & (y < 10) & (x < half)
        on |= (y > -1.8) & (y < .4) & (x < 1.4) & ~((y > -1.1) & (x < .6))
        on |= (y >= 10.4) & (y < 12.6) & (x < 1.3)
        crack = (np.abs((s.x - s.w / 2) - np.abs(y % 4 - 2) * .6 - .6) < .3) & (y > 3.6) & (y < 10)
        gold = sculpt.ramp_pick(BRIGHT[1:], s.shade(.2) + .06 + (s.speck(.5, 6) - .5) * .3)
        c[on & ~crack] = gold[on & ~crack]
        trim = ((s.x < 1.6) | (s.x > s.w - 1.6)) & (s.x > .5) & (s.x < s.w - .5)
        c[trim] = gold[trim]
        return c, a, e
    cloth_ = mast.part("banner", (0, 16, -1.6))
    cloth_.box(green, (0, -5.4, 0), (17, 11, .5))
    low = cloth_.part("low", (0, -10.8, 0))
    low.box(cloth(ramp("#10211e", "#1b3530", "#294c44", "#3a675b", "#528574", "#76a592"), fold=.5, long=26, broad=2.6, ragged=3.6), (0, -6.6, 0), (17, 13.4, .5))
    cloth_.box(green, (0, -7.4, -.35), (14.4, 14.4, .3), ink=bell)
    for i in range(5):
        cloth_.box(rope(HEMP), (-7 + i * 3.5, .4, 0), (1, 1.6, 1.4))
    arm = mast.part("arm", (-9.6, 16, -.6))
    chain = arm.part("chain", (0, 0, 0))
    for i in range(5):
        chain.box(metal, (0, -1.6 - i * 2.4, 0), (1.5 if i % 2 else .6, 2.6, .6 if i % 2 else 1.5))
    cens = chain.part("censer", (0, -13, 0))
    cens.lathe(metal, (0, 0, 0), [(2.4, .5), (1, 2.4), (-.4, 2.8)], n=8)
    cens.lathe(lit(VERD[3:] + ramp("#d6f0dc"), .05, .35), (0, 0, 0), [(-.3, 2.5), (-1.7, 2.5)], n=8)
    for i in range(4):
        a = (i + .5) * PI / 2
        cens.box(metal, (math.sin(a) * 2.6, -1, math.cos(a) * 2.6), (.8, 1.8, .8), rot=(0, a, 0))
    cens.lathe(metal, (0, 0, 0), [(-1.6, 2.9), (-3.4, 2.6), (-5, 1.2), (-5.4, .4)], n=8, caps="d")
    tass = mast.part("tassel", (9.6, 16, -.6))
    tass.box(rope(), (0, -4, 0), (.8, 8, .8))
    tass.lathe(sally(), (0, -8, 0), [(.4, .6), (-.6, 1.6), (-4.6, 1.9)], n=6)
    m.anchor("crown", snuff, (0, 9, 0), 7)
    m.anchor("back", mast, (0, 6, 1.6), 12)
    m.anchor("side", mast, (11, 17, 0), 8)
    m.anchor("side", mast, (-11, 17, 0), 8)


@model
def sentinel(m):
    """Gargoyle: four hundred years with rain in its mouth. A piece of the parapet came down with it."""
    m.fire = (170, 210, 230)
    rock, block, lead = stone(PALE, lichen=.18, streak=.16), stone(ASHLAR, lichen=.24, soft=.2), iron(.1, LEAD)
    body = m.part("body", (0, 16, 2), (-.20, 0, 0))
    body.box(rock, (0, 0, 2), (13.6, 11.6, 17), top=(.82, .92), foot=(.8, .9), axis=2)
    body.box(rock, (0, 1.6, -5), (15.6, 12, 9), top=(.8, .8), foot=(.7, .8))
    for i in range(4):
        body.box(rock, (0, 6.6 - i * .3, -3 + i * 3.6), (2.6, 3, 2.6), rot=(.5, 0, 0), top=(.4, .5))
    for i in range(3):
        for s, _ in SIDES:
            body.box(rock, (s * 6.4, -.6, 2 + i * 2.8), (1, 7.4, 1.4), rot=(0, 0, s * -.12))
    # Still mortared to its corner of the tower.
    keep = body.part("keep", (0, 0, 9.6))
    keep.box(block, (0, .4, 2.8), (17.4, 8, 7.4), axis=0)
    keep.box(block, (-2, 7, 3), (12, 5.4, 6.8), axis=0, rot=(0, .06, 0))
    keep.box(block, (3.4, -5.8, 2.4), (8, 4.4, 5.6), axis=0, rot=(0, -.1, .06))
    keep.box(lead, (0, 11, 3), (12.6, 1, 8), rot=(0, .06, 0))
    for s, n in SIDES:
        wing = body.part("wing" + n, (s * 6, 5.6, -2), (.5, s * .34, s * .40))
        wing.box(rock, (0, 5.4, 1), (1.7, 13, 3), top=(.8, .7), lean=(0, 1))
        for k in range(3):
            wing.box(rock, (0, 7.6 - k * 3.6, 4.6 + k * .4), (1.1, 3.4, 8 - k * 1.2), rot=(-.35 - k * .16, 0, 0), top=(1, .9))
        wing.box(rock, (0, 12, 1.6), (1.4, 3, 1.6), top=(.3, .3))
        arm = m.part("arm" + n, (s * 6.4, 17.4, -4.6), (0, 0, s * -.04))
        arm.box(rock, (s * .4, -3.4, 0), (5.4, 9.6, 6.4), top=(1, 1.1), foot=(.8, .7))
        fore = arm.part("fore" + n, (s * .4, -7.6, .4), (-.12, 0, 0))
        fore.box(rock, (0, -4, 0), (4, 8.6, 4.4), foot=(1.1, 1.1))
        paw = fore.part("paw" + n, (0, -8.4, 0), (.12, 0, 0))
        paw.box(rock, (0, -.4, -1.6), (6, 2.6, 6.6), top=(.84, .8))
        for k in (-1, 0, 1):
            paw.box(lead, (k * 2, -.8, -5.4), (1.2, 1.8, 2.6), rot=(.3, k * -.14, 0), foot=(.6, .5))
        leg = m.part("leg" + n, (s * 5.8, 13.4, 8.4), (0, 0, s * -.05))
        leg.box(rock, (s * .6, -1.6, -1), (5, 9.4, 9.4), top=(.84, .7), foot=(.9, .7))
        shin = leg.part("shin" + n, (s * .6, -6, 1.6))
        shin.box(rock, (0, -2.8, 0), (3.6, 6, 4), foot=(1.1, 1))
        shin.box(rock, (0, -6.4, -1.4), (5.4, 2.4, 7), top=(.84, .8))
        for k in (-1, 0, 1):
            shin.box(lead, (k * 1.8, -6.8, -5.2), (1.1, 1.5, 2), rot=(.3, 0, 0), foot=(.6, .5))
    neck = body.part("neck", (0, 4.4, -8), (.28, 0, 0))
    neck.box(rock, (0, 1, -4), (7.4, 7.4, 10.4), axis=2, rot=(-.34, 0, 0), top=(.8, 1))
    head = neck.part("head", (0, 3.8, -8.6), (.10, 0, 0))
    head.box(rock, (0, 1.4, -1), (8.4, 7, 7.4), top=(.84, .8))
    head.box(rock, (0, .6, -6.4), (6, 4, 6), top=(.8, .9), foot=(.9, 1))
    for s, n in SIDES:
        head.box(rock, (s * 2.8, 4.2, -4.2), (3.4, 1.6, 3.4), rot=(.2, 0, s * .4))
        head.box(lit(COLD, .03, .5), (s * 2.7, 2.7, -5), (2.6, 1.5, 1.2), rot=(0, s * -.3, s * .25))
        head.box(rock, (s * 3.2, 5, 3), (2.4, 2.6, 7.4), rot=(.28, s * .3, 0), axis=2, top=(.8, .8))
        head.box(rock, (s * 4.4, 6.9, 7.4), (1.7, 1.9, 4.4), rot=(-.25, s * .4, 0), axis=2)
        ear = head.part("ear" + n, (s * 4, 2.6, .6), (0, s * .6, s * .3))
        ear.box(rock, (s * 1.8, .6, .4), (4.4, 3.4, 1), top=(.5, 1), lean=(s * 1.4, 0))
        for k in range(2):
            head.box(lead, (s * (1.4 + k * 1.1), -1.6, -8.6 + k * 1.6), (.8, 1.7, .8), foot=(.3, .3))
    jaw = head.part("jaw", (0, -1.4, -1.6), (.42, 0, 0))
    jaw.box(rock, (0, -1, -3.6), (6.2, 1.8, 7.6), top=(.9, 1), foot=(.7, .8), axis=2)
    head.box(dark(), (0, -.9, -3), (5, 2.4, 5))
    # The spout itself.
    head.lathe(lead, (0, -1.1, -3), [(7, 1.7), (6.4, 1.3), (0, 1.3)], n=8, rot=(PI / 2, 0, 0), inside=dark())
    drip = head.part("jet", (0, -1.1, -10))
    drip.box(lit(COLD, 0, .4), (0, 0, -20), (1.8, 1.8, 40))
    tail = body.part("tail", (4, -3, 8), (.5, .5, 0))
    tail.box(rock, (0, 0, 4), (2.4, 2.4, 9), axis=2)
    tail.box(rock, (0, 1, 8.8), (3.6, 3.6, 3), rot=(.5, 0, .7), top=(.5, .5))
    m.anchor("crown", head, (0, 5, -1), 9)
    m.anchor("back", body, (0, 8, 4), 14)
    m.anchor("side", body, (8, 5, -4), 10)
    m.anchor("side", body, (-8, 5, -4), 10)


@model
def dreadnought(m):
    """Counterweight: what went down whenever the great bell went up. It is still waiting for its turn to rise."""
    m.fire = (230, 200, 120)
    metal, link, frame = iron(.30), iron(.4), bronze(.4)
    line = m.part("line", (0, 47, 0))
    for i in range(34):
        line.box(link, (0, 2 + i * 5, 0), (3.2 if i % 2 else 1, 6, 1 if i % 2 else 3.2), skip="ud" if i > 3 else "")
    hang = m.part("hang", (0, 47, 0))
    # Shackle and yoke.
    for s, _ in SIDES:
        hang.box(frame, (s * 2.4, -2, 0), (1.4, 5, 2.2))
        hang.box(frame, (s * 6, -7.2, 0), (1.7, 9.4, 3), rot=(0, 0, s * -.95))
    hang.box(frame, (0, .8, 0), (6.2, 1.8, 2.4))
    hang.box(frame, (0, -4.6, 0), (7, 2.2, 3.4))
    hang.box(metal, (0, -21, 0), (2.8, 34, 2.8))
    for s, _ in SIDES:
        hang.box(frame, (s * 9.6, -23, 0), (1.5, 28, 3))
    words = ["VII", "TON", "V CWT", "III", "I CWT"]
    y = -13.6
    for i, (w, h, d) in enumerate([(13, 4, 11), (15.4, 4.6, 12.6), (16.4, 5.2, 13.2), (15.8, 4.8, 13), (17, 5.8, 13.8)]):
        slab = hang.part("slab%d" % i, (0, y, 0), (0, (i * 7 % 5 - 2) * .05, 0))
        mat = stone(ASHLAR, soft=.24) if i == 1 else bronze(.5, wear=1) if i == 3 else metal
        t = words[i]
        slab.box(mat, (0, -h / 2, 0), (w, h - .3, d), axis=0, top=(.97, .97), ink=text(t, (int(w) - len(t) * 2 + 1, int(h) - 2), "n", "#c4ab7c" if i != 1 else "#2b322f"))
        slab.box(dark(), (0, -h / 2, d / 2 - .5), (1.6, h - .2, 1.2))
        for s, _ in SIDES:
            slab.box(link, (s * (w / 2 - 2), -h / 2, -d / 2 - .3), (1.4, 1.4, .8), rot=(0, 0, PI / 4))
        y -= h
    foot = hang.part("foot", (0, y, 0))
    foot.box(frame, (0, -1, 0), (19.6, 2.2, 15), top=(1, 1), foot=(.9, .9))
    foot.lathe(metal, (0, -2, 0), [(0, 5.4), (-1.6, 4.4), (-4.6, .8)], n=8, caps="d")
    for s in (-1, 1):
        foot.box(lit(TALLOWLIT, .04, .4), (s * 4.4, -.9, -7.4), (3, .9, .4))
    foot.box(lit(TALLOWLIT, .04, .4), (0, -.9, -7.4), (2.4, .9, .4))
    for s, n in SIDES:
        arm = hang.part("arm" + n, (s * 10.4, -10.6, 0), (0, 0, s * -.08))
        for k in range(6):
            arm.box(link, (0, -1.4 - k * 2.8, 0), (1.7 if k % 2 else .7, 3.4, .7 if k % 2 else 1.7))
        hook = arm.part("hook" + n, (0, -18, 0))
        hook.rope(iron(.2), [(0, 1, 0), (0, -2, 0), (0, -4.4, -1.2), (0, -5.6, -3.6), (0, -4.6, -5.8), (0, -2.6, -6.4)], .9, .6)
    m.anchor("crown", hang, (0, 2, 0), 8)
    m.anchor("back", hang, (0, -20, 7), 15)
    m.anchor("side", hang, (10, -12, 0), 9)
    m.anchor("side", hang, (-10, -12, 0), 9)


# ---------------------------------------------------------------- what elites wear

# Each has up to three pieces, all made to the same size and fixed wherever a body has room for them: a crown that points
# up, a back that points +z, and a side that points -x. EliteMarks.java hangs them.
MARKS = {}


def mark(f):
    MARKS["mark_" + f.__name__] = lambda: built_mark(f)
    return f


def built_mark(f):
    m = sculpt.Model("mark_" + f.__name__)
    f(m, *[m.part(n, (0, 24, 0)) for n in ("crown", "back", "side")])
    return m


@mark
def vampiric(m, crown, back, side):
    # Leeches, well fed.
    skin, wet = leather(OXHIDE, False), leather(ramp("#2a0808", "#4a1010", "#74201c", "#a03a30", "#c8594a"), False)
    for p, at in ((back, [(-2.4, 2.6, 0, .3), (1.8, -.8, 0, -.4), (-.8, -4, 0, .9)]), (side, [(0, 1.6, -1.4, .2), (0, -2.4, 1.2, -.5)])):
        for x, y, z, a in at:
            pts = []
            for k in range(6):
                t = k / 5
                bow = 1.5 * math.sin(t * PI)
                u, w = math.sin(a) * (t - .5) * 5.6, (t - .5) * -5.6 * math.cos(a)
                pts.append((x + u, y + w, .4 + bow) if p is back else (x - .4 - bow, y + w, z + u))
            p.rope(wet, pts[:4], 1.0, 1.35)
            p.rope(skin, pts[3:], 1.3, .5)
    for k in range(3):
        a = k * 2.1
        crown.rope(wet, [(math.cos(a) * 1.6, -.6, math.sin(a) * 1.6), (math.cos(a) * 2, 1.4, math.sin(a) * 2), (math.cos(a) * 1.2, 3 + k * .5, math.sin(a) * 1.6)], .9, .5)


@mark
def molten(m, crown, back, side):
    hot = lit(FIRE, .05, .5)
    for p, at in ((back, [(-2.4, 2.4, 0, 3.4), (1.7, -.6, 0, 4), (-1.2, -3.6, 0, 2.8)]), (side, [(0, 1.8, -1.2, 3), (0, -2, 1, 3.6)])):
        for i, (x, y, z, s) in enumerate(at):
            c = (x, y, .8) if p is back else (-.8, y, z)
            p.box(slag(.7, 3), c, (s, s * .9, s * .8), rot=(i * .7, .5 + i, i * .4))
            p.box(hot, (c[0] + .3, c[1] + s * .1, c[2] + (.5 if p is back else -.2)), (s * .7, s * .7, s * .7), rot=(.5 + i, .9, i))
    for i, (x, z, h) in enumerate([(-2, .4, 3.4), (.4, -1, 5.4), (2.2, .8, 2.8)]):
        crown.box(slag(.8, 3), (x, h / 2 - .8, z), (2, h, 1.8), rot=(0, i, (i - 1) * -.18), top=(.4, .4))
        crown.box(hot, (x + (i - 1) * .3, h - .6, z), (1, 1, 1), rot=(.4, i, .4))


@mark
def swift(m, crown, back, side):
    # Bell ringers' ribbons, tied on tight.
    gold, pale = cloth(ramp("#4a3a10", "#7d6420", "#b39536", "#e0c25a", "#f4e6a0"), long=8), cloth(LINEN, long=8)
    for p, at in ((crown, [(0, .6, 0)]), (back, [(-1.6, 3, .4), (1.6, 3, .4)]), (side, [(-.4, 2.6, 0)])):
        for i, (x, y, z) in enumerate(at):
            p.box(gold, (x, y, z), (2, 1.5, 1.5), rot=(0, 0, .3))
            for k, (dx, ln) in enumerate(((-.7, 11), (.7, 8.4))):
                p.sheet(gold if k == 0 else pale, (x + dx, y - ln / 2, z + .5 + k * .5), (1.5, ln), rot=(.10, 0, dx * .12))


@mark
def shielded(m, crown, back, side):
    # Panes out of a church window, held off the body on their own leads.
    lead = iron(.1, LEAD)
    tones = [ramp("#234a42", "#3f7a6b", "#6fae9a", "#a8dac8", "#e4f7ee"), ramp("#2d4a56", "#54808f", "#9ccbd9", "#d6eef2", "#ffffff"), TALLOWLIT]

    def pane(p, at, w, h, turned, tone):
        r = (0, PI / 2, 0) if turned else (0, 0, 0)
        x, y, z = at
        for a, b, s, t in ((0, h / 2, w + .8, .8), (0, -h / 2, w + .8, .8), (w / 2, 0, .8, h), (-w / 2, 0, .8, h), (0, 0, w, .5), (0, 0, .5, h)):
            p.box(lead, (x, y + b, z + a) if turned else (x + a, y + b, z), (s, t, .9), rot=r)
        p.sheet(lit(tones[tone], .02, .3), at, (w, h), rot=r)

    pane(back, (0, .6, 2.6), 7, 9, False, 0)
    pane(side, (-2.4, .4, 0), 5, 7.4, True, 1)
    for s in (-1, 1):
        back.box(lead, (s * 2.6, 2, 1.2), (.7, .7, 2.8))
    side.box(lead, (-1.2, 0, 0), (2.6, .7, .7))


@mark
def splitting(m, crown, back, side):
    # Held together with staples, not well.
    staple, seam = iron(.35), lit(ramp("#39481c", "#5f7a2e", "#9db85f", "#d2e39a", "#f6ffd8"), .05, .5)
    back.box(seam, (0, 0, .1), (.8, 11, .6))
    side.box(seam, (-.1, 0, 0), (.6, 7, .8))
    for k in range(4):
        y = 4 - k * 2.7
        back.box(staple, (0, y, .8), (4.2, .8, .7), rot=(0, 0, (k % 2 - .5) * .3))
        for s in (-1, 1):
            back.box(staple, (s * 1.8, y + s * (k % 2 - .5) * .5, .2), (.7, .8, 1.4))
    for k in range(2):
        side.box(staple, (-.8, 1.8 - k * 3, 0), (.7, .8, 3.8), rot=((k - .5) * .3, 0, 0))
    crown.box(seam, (0, .1, 0), (.8, .9, 4.6))
    crown.box(staple, (0, .9, 0), (3.8, .7, .8), rot=(0, .3, 0))


@mark
def frigid(m, crown, back, side):
    ice = lit(COLD, .02, .25)
    for i, (x, z, h) in enumerate([(-2.6, 0, 3.6), (-.9, .8, 6), (1, -.6, 5), (2.7, .4, 3)]):
        crown.box(ice, (x, h / 2 - .8, z), (1.5, h, 1.5), rot=(0, .6 + i, x * -.07), top=(.12, .12))
    for i, (x, y, ln) in enumerate([(-3, 3.4, 4.4), (-1, 4, 7), (1.2, 3.6, 5), (3, 4, 6)]):
        back.box(ice, (x, y - ln / 2, 1), (1.4, ln, 1.4), rot=(-.12, i, 0), foot=(.12, .12))
    for i, (z, ln) in enumerate([(-1.7, 4), (.1, 6.2), (1.8, 3.4)]):
        side.box(ice, (-.8, 2.4 - ln / 2, z), (1.4, ln, 1.4), rot=(0, i, .1), foot=(.12, .12))


@mark
def phasing(m, crown, back, side):
    # Pieces of it that have not caught up.
    bit = lit(ramp("#2c2840", "#4a4468", "#8a7bb0", "#c0b8d8", "#f0ecff"), .02, .3)
    for p, at in ((crown, [(-1.6, 3, 0, 1.6), (1.4, 5, .6, 1.1), (.2, 7, -.4, .7)]), (back, [(-2.6, 2, 3, 1.8), (2, -.6, 4, 1.4), (0, -3.6, 3, 1)]), (side, [(-2.6, 2, 0, 1.6), (-3.8, -.8, 1, 1.1), (-2.8, -3, -.8, .8)])):
        for i, (x, y, z, s) in enumerate(at):
            p.box(bit, (x, y, z), (s, s, s), rot=(.6 + i, .8 * i, .4))


@mark
def brutal(m, crown, back, side):
    # Somebody has driven nails through it.
    nail, head = iron(.4, wear=1.2), iron(.15, wear=1.2)

    def drive(p, at, d, ln):
        for k in range(3):
            t = ln * (k + .5) / 3
            w = 1.7 - k * .5
            size = (ln / 3 + .05, w, w) if d[0] else (w, ln / 3 + .05, w) if d[1] else (w, w, ln / 3 + .05)
            p.box(head if k == 0 else nail, tuple(a + b * t for a, b in zip(at, d)), size)

    for x, z, h in ((-2.4, 0, 4.6), (0, -.6, 7), (2.4, .4, 4)):
        drive(crown, (x, -.6, z), (0, 1, 0), h)
    for x, y, h in ((-2.4, 3, 5), (2.2, 1.2, 6), (-1, -3, 4.6)):
        drive(back, (x, y, -.4), (0, 0, 1), h)
    for y, z, h in ((2, -1, 5.4), (-1.8, 1, 4.4)):
        drive(side, (.4, y, z), (-1, 0, 0), h)


def wrapped(cell, seed, n=256):
    """Noise that meets itself at the edges, 0 to 1."""
    r = np.random.RandomState(seed)
    k = n // cell
    g = r.rand(k, k)
    t = np.arange(n) / cell
    i = np.floor(t).astype(int)
    f = t - i
    f = f * f * (3 - 2 * f)
    a, b = g[i % k], g[(i + 1) % k]
    rows = a * (1 - f[:, None]) + b * f[:, None]
    return rows[:, i % k] * (1 - f) + rows[:, (i + 1) % k] * f


def veined(cell, seed, n=256):
    """Distance to the nearest crack between scattered cells, in texels, meeting itself at the edges."""
    r = np.random.RandomState(seed)
    k = n // cell
    pts = r.rand(k, k, 2) * .8 + .1
    y, x = np.mgrid[0:n, 0:n] / float(cell)
    best, second = np.full((n, n), 9.), np.full((n, n), 9.)
    for dy in (-1, 0, 1):
        for dx in (-1, 0, 1):
            iy, ix = np.floor(y).astype(int) + dy, np.floor(x).astype(int) + dx
            p = pts[iy % k, ix % k]
            d = np.hypot(iy + p[..., 0] - y, ix + p[..., 1] - x)
            second = np.where(d < best, best, np.minimum(second, d))
            best = np.minimum(best, d)
    return (second - best) * cell


def skin(name, tones, value, alpha):
    """Laid over the whole body, see EliteMarks. value picks the colour and alpha how much of it there is."""
    c = sculpt.ramp_pick(tones, value)
    out = np.dstack([c, np.clip(alpha, 0, 1) * 255]).astype(np.uint8)
    common.save(Image.fromarray(out, "RGBA"), "entity", "skin_" + name + ".png")


def skins():
    broad, fine, grit = wrapped(32, 1), wrapped(8, 2), wrapped(2, 3)
    crack, small = veined(16, 4) + (fine - .5) * 2, veined(8, 5)
    blood = ramp("#3a0a0a", "#7a1a18", "#c23b3b", "#e8786a")
    skin("vampiric", blood, 1 - crack / 3, (crack < 1.5) * .95 * (broad > .35))
    skin("molten", ramp("#5a1a08", "#b8431a", "#e8743b", "#f7b25a", "#ffe9b0"), 1 - crack / 2.4, (crack < 1.9) * (broad > .28))
    skin("swift", ramp("#6a5418", "#b39536", "#e9cf5b", "#fff2b0"), fine, ((np.mgrid[0:256, 0:256].sum(0) % 16 < 2) & (broad > .5)) * .7)
    skin("shielded", LEAD, .5 + grit * .3, (small < 1) * .85)
    skin("splitting", ramp("#39481c", "#5f7a2e", "#9db85f", "#e6f2b8"), 1 - crack / 2.2, (crack < 1.1) * (broad > .45))
    rime = broad * .6 + fine * .3 + grit * .25
    skin("frigid", COLD, .25 + rime * .6, np.where(rime > .56, .8, np.where(grit > .8, .45, 0)))
    skin("phasing", ramp("#2c2840", "#5a5280", "#8a7bb0", "#c9c0e4"), fine, np.where(broad * .7 + fine * .3 > .5, .75, .1))
    skin("brutal", ramp("#140c08", "#2c1810", "#5c2f1a", "#9d6238"), grit, np.where(broad * .6 + fine * .4 > .54, .75, 0))
    smoke = wrapped(64, 7) * .5 + broad * .3 + fine * .2
    skin("ward", ramp("#1e4038", "#2f5a50", "#4e8c7b", "#8fc2ae", "#d6efe4"), 1 - np.abs(smoke - .5) * 6, np.clip(1 - np.abs(smoke - .5) * 9, 0, 1) * .8)


def write():
    for made in (MODELS, MARKS):
        for name in made:
            sculpt.export(made[name]())
    skins()
