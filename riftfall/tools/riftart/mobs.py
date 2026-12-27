"""The eighteen enemies and the marks elites wear. sculpt.py says how to read this, grown.py what they are made of.

Each was a public service, or something of a citizen's, before it grew. The first six are met on the Sun Terraces, in the
Residences and in the Food Hall, the next six on the Line, in the Park and in the Hive, the last six in the Nursery, the
Works and the Core. The game moves parts by name, in client/render/Act1Mobs and its neighbours. Rename a part here and
there together.
"""
import math

import numpy as np
from PIL import Image

from . import common, sculpt
from .common import mix, ramp, rgb
from .grown import (ACID, AUTUMN, BARK, BLOOD, COPPER, CREAM, FUR, HAZARD, LEAF, LILAC, MEAT, MINT, ORANGE, PAPER, PITCH, POWDER, ROSE, SAP, SAPWOOD,
                    SIGNAL, SKIN, SLIME, SPORE, STEEL, TUB, WATER, WAX, banded, blade, comb, enamel, fur, hollow, hose, leafy, limb, meat, membrane,
                    metal, printed, tuft, wing)
from .stuff import lit

PI = math.pi
SIDES = ((-1, "R"), (1, "L"))
MODELS = {}


def build(f, density=sculpt.DENSITY):
    m = sculpt.Model(f.__name__, density)
    f(m)
    return m


def model(f):
    """One texel to the unit, as the rooms are."""
    MODELS[f.__name__] = lambda: build(f, 1)
    return f


def bend(l1, l2, z, y, knee):
    """Turns of the two halves of a leg that put its end z behind and y below the hip. knee 1 bends it forward, -1 back.
    MobModel.Leg does the same sum in the game."""
    d = min(math.hypot(z, y), l1 + l2 - .01)
    up = math.atan2(z, y) - knee * math.acos(max(-1, min(1, (l1 * l1 + d * d - l2 * l2) / (2 * l1 * d))))
    return up, math.atan2(z - l1 * math.sin(up), y - l1 * math.cos(up)) - up


def leg(m, n, hip, l1, l2, z, ankle, knee=1, yaw=0.):
    """Two halves and a foot, called up, low and foot with n after. With a yaw, z is how far out it reaches, as a minus."""
    a, b = bend(l1, l2, z, hip[1] - ankle, knee)
    up = m.part("up" + n, hip, (a, yaw, 0))
    low = up.part("low" + n, (0, -l1, 0), (b, 0, 0))
    return up, low, low.part("foot" + n, (0, -l2, 0), (-a - b, 0, 0))


def toes(p, mat, reach, n=3, r=.9, spread=.55, drop=1.2, back=False):
    """A root's idea of a foot."""
    for i in range(n):
        a = (i - (n - 1) / 2) * spread + (PI if back else 0)
        x, z = math.sin(a), -math.cos(a)
        p.rope(mat, [(x * .4, .4, z * .4), (x * reach * .55, .5, z * reach * .55), (x * reach, .5 - drop, z * reach)], r, .55)


# ---------------------------------------------------------------- the first six

@model
def husk(m):
    """Expired Meter: a parking meter on one root, with half a wheel clamp in each hand."""
    m.fire = (250, 120, 70)
    root, post = limb(), enamel(CREAM, .25)
    up, low, foot = leg(m, "", (0, 12, 1), 6.5, 6.5, .5, 1.4)
    up.box(root, (0, -3, 0), (4, 8, 4), foot=(.8, .8))
    up.box(meat(), (0, -6.4, -.4), (3.4, 3, 3.6))
    low.box(root, (0, -3, 0), (3, 7, 3), foot=(.7, .7))
    toes(foot, root, 5, 3, 1.1)
    toes(foot, root, 4, 2, 1., .9, back=True)
    body = m.part("body", (0, 12, 1))
    # The root has hold of the post, and where it holds the post is not steel any more.
    body.box(root, (0, .6, 0), (5, 3, 5), top=(.8, .8), foot=(.9, .9))
    for i, (x, z, h) in enumerate(((-1.9, -1.2, 5), (1.9, .6, 6), (.2, 1.9, 4))):
        body.rope(root, [(x, .6, z), (x * .95, h * .6, z * .95), (x * .5, h, z * .9)], .8, .5)
    body.box(post, (0, 5.4, 0), (3, 8, 3))
    body.box(meat(rib=2), (0, 6.6, 0), (3.6, 2.4, 3.6))
    neck = body.part("neck", (0, 9, 0))
    neck.box(metal(), (0, .4, 0), (5, 1.4, 4.4))
    head = neck.part("head", (0, 1, 0))
    case, w = enamel(POWDER, .28), "wwwww"
    head.box(case, (0, 4, 0), (9, 8, 6), ink=printed(
        [".kkkkkkk.", "kbbbbbbbk", "k" + w.center(7, "w") + "k", "k" + w.center(7, "w") + "k", "k" + w.center(7, "w") + "k", ".kkkkkkk.", "...ccc...", "..ckkkc.."],
        {"k": "#141a1e", "w": "#fbe9b0", "b": "#d89a4a", "c": "#e0a06a"}, glow="wb"))
    head.box(case, (0, 9, 0), (9, 2, 6), top=(.62, .8), foot=(1, 1))
    head.box(metal(), (0, .2, 0), (9.6, 1, 6.6))
    head.box(metal(), (5, 3.4, 0), (1, 3, 3))
    iris = head.part("iris", (0, 4.5, -3.2))
    iris.box(lit(BLOOD, .04, .35), (0, 0, 0), (3, 3, .6), ink=printed(["rrr", "rkr", "rrr"], {"k": "#1a0408", "r": "#d6322f"}, glow="r"))
    # Comes up when your time does.
    flag = head.part("flag", (0, 6, 1))
    flag.box(metal(STEEL), (0, 1, 0), (1, 6, 1))
    flag.box(enamel(SIGNAL, .1), (0, 5.6, 0), (7, 4, 1), ink=printed(["rrwwwrr", "rrwrwrr", "rrwrwrr", "rrwwwrr"], {"r": "#f0452e", "w": "#fff0d8"}, glow="rw"))
    clamp = banded(HAZARD, PITCH, 3, "y", .8, .15)
    for s, n in SIDES:
        arm = body.part("arm" + n, (s * 2, 6.6, 0), (-.5, 0, s * -.75))
        arm.rope(root, [(0, .4, 0), (0, -3, 0), (0, -6.4, 0)], 1.1, .8)
        fore = arm.part("fore" + n, (0, -6, 0), (-1.0, 0, s * .5))
        fore.rope(root, [(0, .4, 0), (0, -3, .3), (0, -5.4, 0)], 1., .8)
        jaw = fore.part("jaw" + n, (0, -5.2, 0), (0, 0, 0))
        jaw.box(metal(STEEL), (0, -.4, 0), (3, 2, 3))
        jaw.box(clamp, (s * 1.4, -2.6, 0), (2, 5, 5))
        jaw.box(clamp, (s * .4, -6, 0), (2, 4, 5), rot=(0, 0, s * -.55))
        jaw.box(metal(STEEL), (s * -1.3, -7.8, 0), (1, 2, 3), foot=(.5, .6))
    m.anchor("crown", head, (0, 9.6, 0), 6)
    m.anchor("back", head, (0, 4, 3), 7)
    m.anchor("side", head, (4.6, 5, 0), 5)
    m.anchor("side", head, (-4.6, 5, 0), 5)


@model
def bone_archer(m):
    """Last Collection: a pillar box. The door has become a jaw, and it does not only take letters in."""
    m.fire = (255, 190, 90)
    red, black, root = enamel(SIGNAL, .26), enamel(PITCH, .2), limb()
    for s, n in SIDES:
        up, low, foot = leg(m, n, (s * 3.2, 7, 0), 3.4, 3.4, 0, 1.4)
        up.box(root, (0, -1.4, 0), (4, 5, 4), foot=(.85, .85))
        low.box(root, (0, -1.4, 0), (3.4, 4, 3.4))
        toes(foot, root, 4.4, 3, 1.1)
        toes(foot, root, 2.6, 1, 1., back=True)
    box = m.part("box", (0, 6, 0))
    front = (0, 6, 7)
    door = lambda b, i: i in front
    box.lathe(black, (0, 0, 0), [(3, 6.6), (0, 6.6)], caps="ud")
    box.lathe(red, (0, 0, 0), [(16, 6), (3, 6)], gap=door, inside=hollow())
    box.lathe(red, (0, 0, 0), [(21, 6), (19, 6)])
    box.lathe(red, (0, 0, 0), [(19, 6), (16, 6)], gap=door, inside=hollow())
    box.box(hollow(), (0, 11, 2.6), (10, 17, 1), skip="sud")
    # A throat, all the way down.
    box.box(meat(rib=3), (0, 8, 1), (8, 12, 4), top=(1, 1))
    box.box(lit(SAP, .05, .4), (0, 8, -1.2), (4, 6, 1))
    for s, _ in SIDES:
        box.box(meat(), (s * 3.6, 9, -1.4), (2, 13, 4))
        for k in range(4):
            box.box(enamel(PAPER, 0), (s * 3, 4.4 + k * 3, -3.8), (2.6, 1, 2.4), rot=(0, 0, s * (.2 - .1 * k)))
    eyes = box.part("eyes", (0, 17.5, -4))
    for s, n in SIDES:
        eye = eyes.part("eye" + n, (s * 2.4, 0, 0))
        eye.box(lit(SAP, .03, .55), (0, 0, 0), (2, 2, 1))
    jaw = box.part("jaw", (0, 3, 0))
    jaw.lathe(red, (0, 0, 0), [(12.6, 6.3), (.2, 6.3)], gap=lambda b, i: i not in front, inside=meat())
    jaw.box(enamel(PAPER, .1), (0, 7, -6.4), (5, 6, .6), ink=printed(["kkkkk", "wwwww", "krkrk", "wwwww", "kwkwk", "wwwww"], {"k": "#3a3f43", "w": "#f1ead2", "r": "#c93526"}))
    jaw.box(metal(), (4.4, 6, -5), (1, 3, 1))
    for x in (-3, -1, 1, 3):
        jaw.box(enamel(PAPER, 0), (x, 13.2, -5.4 + abs(x) * .35), (1.6, 2.4, 1), top=(.5, 1))
    tongue = jaw.part("tongue", (0, 9.4, -3.6), (-1.2, 0, 0))
    tongue.rope(meat(wet=.4), [(0, 0, 0), (0, 3, -.4), (0, 6, .6), (0, 8, 2.2)], 1.3, .7)
    cap = box.part("cap", (0, 21, 0))
    cap.lathe(red, (0, 0, 0), [(4, 1.2), (3.4, 4), (2, 6.4), (1, 7.4)], caps="u")
    cap.lathe(black, (0, 0, 0), [(1, 7.4), (0, 7.4)], caps="d")
    cap.lathe(metal(), (0, 0, 0), [(5.4, .8), (4, 1.4)], n=4, caps="u")
    m.anchor("crown", cap, (0, 4, 0), 8)
    m.anchor("back", box, (0, 11, 6), 9)
    m.anchor("side", box, (6, 14, 0), 7)
    m.anchor("side", box, (-6, 14, 0), 7)


@model
def blastling(m):
    """Free Balloon: a gift from the city, and a fruit, and nearly ripe."""
    m.fire = (255, 230, 120)
    skin = enamel(HAZARD, 0, dirt=.2)

    def face(s, c, a, e):
        """The smile it was printed with, bent round it, and the veins it has grown since."""
        x, y, z = s.p[..., 0], -s.p[..., 1], s.p[..., 2]
        low = np.clip((2 - y) / 9, 0, 1)
        vein = (s.cracks(5, 3) < .10) & (s.noise(5, 6) < .35 + low * .5)
        c[vein] = sculpt.ramp_pick(ORANGE, s.shade(.2) + .1)[vein]
        front = z < -1
        smile = front & (np.abs(np.hypot(x, y - 2.6) - 4.9) < .75) & (y < 1.4)
        c[smile] = rgb("#33180c")
        return c, a, e

    sack = m.part("sack", (0, 18, 0))
    rings = [(8.4, 2), (7.6, 4.4), (5.4, 6.4), (2.4, 7.4), (-1, 7.4), (-4, 6.2), (-6.4, 4.2), (-8.4, 1.8)]
    n = len(m.faces)
    sack.lathe(skin, (0, 0, 0), rings, n=8, caps="u")
    for f in m.faces[n:]:
        f.ink = face
    for s, k in SIDES:
        eye = sack.part("eye" + k, (s * 2.6, 3.4, -6.7), (-.22, s * -.38, 0))
        eye.box(hollow("#1c0d08"), (0, 0, 0), (2, 4, 1))
        eye.box(lit(SAP, .02, .8), (0, 1.1, -.5), (1, 1, .4))
    # Wider than was printed. Only seen when it means it.
    grin = sack.part("grin", (0, -1.4, -7.1), (.1, 0, 0))
    grin.box(lit(BLOOD, .06, .3), (0, 0, 0), (8, 5, 1), foot=(.6, 1), ink=printed(
        ["wwwwwwww", ".w.ww.w.", "........", "w.w..w.w", "wwwwwwww"], {"w": "#fbf7e4"}))
    knot = sack.part("knot", (0, -8, 0))
    leaf = blade(LEAF, LEAF[1:], 1)
    for i in range(6):
        a = i * PI / 3 + .3
        petal = knot.part("sepal%d" % i, (math.sin(a) * 1.4, -.6, -math.cos(a) * 1.4), (.98, -a, 0))
        petal.sheet(leaf, (0, 4, 0), (4, 8))
    knot.box(limb(LEAF), (0, -.6, 0), (3, 2, 3), foot=(.7, .7))
    at, k = knot, (0, -1.4, 0)
    for i in range(4):
        at = at.part("cord%d" % i, k, (.06, 0, 0))
        at.rope(limb(), [(0, .2, 0), (.3 * (-1) ** i, -1.4, 0), (0, -2.8, 0)], .6)
        k = (0, -2.6, 0)
    tag = at.part("tag", k)
    tag.box(enamel(ROSE, .1), (0, -1.6, 0), (5, 4, 2), foot=(.4, .8), top=(1, 1))
    for s, _ in SIDES:
        tag.box(enamel(ROSE, .1), (s * 1.3, .8, 0), (2, 1.4, 2), top=(.7, .8))
    m.anchor("crown", sack, (0, 8.2, 0), 7)
    m.anchor("back", sack, (0, 1, 7.2), 9)
    m.anchor("side", sack, (7, 2, 0), 7)
    m.anchor("side", sack, (-7, 2, 0), 7)


@model
def weaver(m):
    """Table for One: a cafe parasol that has learnt to walk on its ribs. Shut it is a spear, open it is a lid."""
    m.fire = (255, 180, 90)
    root, red, white = limb(), enamel(SIGNAL, .08, dirt=.25, gloss=False), enamel(CREAM, .08, dirt=.25, gloss=False)
    body = m.part("body", (0, 14.6, 0))
    body.lathe(metal(), (0, 0, 0), [(3.4, .6), (1.6, 1.4), (.6, 2.2), (-.6, 2.2)], n=8, caps="ud")
    body.rope(enamel(CREAM), [(0, -.4, 0), (0, -5.6, 0)], 1.)
    # What was a pole, and a table.
    bulb = body.part("bulb", (0, -5, 0))
    bulb.lathe(meat(rib=3), (0, 0, 0), [(1, 1.4), (-.6, 3.6), (-3, 4), (-5, 2.4), (-6, .8)], n=6, caps="d")
    head = bulb.part("head", (0, -2.6, -3), (.1, 0, 0))
    head.box(limb(), (0, 1, -.6), (6, 2, 4), top=(.8, .8))
    for i, (x, y, s) in enumerate(((-1.8, .4, 2), (1.8, .4, 2), (0, 1.6, 1), (-3, 1.4, 1), (3, 1.4, 1))):
        head.box(lit(SAP, .03, .6), (x, y, -2.8 + abs(x) * .2), (s, s, 1))
    for s, n in SIDES:
        # Dessert forks.
        fang = head.part("fang" + n, (s * 1.7, -1, -2.4), (.2, 0, s * .12))
        fang.box(metal(STEEL), (0, -1.2, 0), (2, 1.6, 1))
        for k in (-1, 1):
            fang.box(metal(STEEL), (k * .7, -3, 0), (.8, 2.6, .8), foot=(.6, .6))
    for i in range(8):
        a = (i + .5) * PI / 4
        up, low, foot = leg(body, str(i), (math.sin(-a) * 1.6, .4, -math.cos(a) * 1.6), 10.4, 9.8, -9, -13.4, 1, a)
        up.rope(root, [(0, .4, 0), (0, -5.2, .1), (0, -10.6, 0)], .8)
        # Each rib carries its own eighth of the awning, so it can shut.
        cloth, w = red if i % 2 else white, 10.6 * math.tan(PI / 8) + .3
        over = -1.0
        q = [(-.7, .4, over), (.7, .4, over), (w, 10.6, over), (-w, 10.6, over)]
        up.face(cloth, q, "n", 1)
        up.face(enamel(CREAM, 0, dirt=.5, gloss=False), [(x, y, over + .3) for x, y, z in (q[1], q[0], q[3], q[2])], "s", 1)
        hem = up.part("hem%d" % i, (0, -10.4, -1.0), (1.17, 0, 0))
        hem.sheet(blade(SIGNAL if i % 2 else CREAM, None, 0, "d"), (0, -1.4, 0), (2 * w, 4))
        low.box(metal(), (0, 0, 0), (2, 2, 2))
        low.rope(root, [(0, 0, 0), (0, -4.6, .5), (0, -9.8, 0)], .9, .45)
        foot.box(metal(STEEL), (0, -.6, 0), (.8, 2.4, .8), foot=(.4, .4))
    m.anchor("crown", body, (0, 2, 0), 7)
    m.anchor("back", body, (0, -1, 6), 7)
    m.anchor("side", body, (7, -1, 0), 6)
    m.anchor("side", body, (-7, -1, 0), 6)


@model
def graveknight(m):
    """Out of Order: a vending machine that gets about on two arms, dragging the rest, and falls on people on purpose."""
    m.fire = (255, 214, 130)
    paint, root = enamel(MINT, .30), limb()
    box = m.part("box", (0, 1.5, 0))
    w, h, d = 14, 30, 9
    # A frame round the glass, so that what is behind it is behind it.
    box.box(paint, (0, h / 2, 1), (w, h, d - 2))
    box.box(paint, (5, 14, -4), (4, 22, 2), ink=printed(
        [], {}, base=printed(["kkkk", "krrk", "kkkk", ".cc.", "wwww", "wkwk", "wwww", "kwkw", "wwww", ".cc.", ".kk.", ".cc."],
                             {"k": "#1b2226", "r": "#f0452e", "c": "#bf7040", "w": "#ede5c8"}, at=(0, 2), glow="r")))
    box.box(paint, (-6.5, 14, -4), (1, 22, 2))
    box.box(paint, (0, 27.5, -4), (w, 5, 2), ink=printed(
        ["..www.www.www.", "..w...w.w..w..", "..ww..www..w..", "..w...w.w..w..", "..www.w.w..w.."], {"w": "#fff6d0"}, glow="w"))
    box.box(paint, (-1.5, 1.5, -4), (9, 3, 2))
    shelf = box.part("shelf", (-1.5, 14.6, -3.2))
    fruit = {"r": "#e65a3c", "y": "#f7cf4c", "p": "#e0528c", "g": "#a8cb4c", "o": "#f59442", "s": "#8e4a26", "l": "#ffe9ae", "m": "#f6d58c"}
    row = ["lllllllll", "lrlylplrl", "mrmympmrm", "sssssssss"]
    alt = ["lllllllll", "lplolglyl", "mpmomgmym", "sssssssss"]
    shelf.box(lit(SAP, .035, .7), (0, 0, 0), (9, 21, 1), ink=printed(row + alt + row + alt + row, fruit, glow="rypgolm"))
    # Some of the stock looks back.
    eyes = box.part("eyes", (-1.5, 14.6, -3.8))
    for x, y in ((-2.5, 7.6), (1.5, 7.6), (-.5, -.6), (3.4, 3.6), (-3.4, -4.6), (1.6, -4.6)):
        eyes.box(hollow("#1c0d08"), (x, y, 0), (2, 2, .4), ink=printed([".r", "rr"], {"r": "#d6322f"}, glow="r"))
    flap = box.part("flap", (-1.5, 6.4, -4.8), (.1, 0, 0))
    flap.box(metal(STEEL), (0, -1.8, 0), (9, 4, 1))
    for x in (-3, -1, 1, 3):
        flap.box(enamel(PAPER, 0), (x, -4.2, 0), (1.4, 1.6, 1), foot=(.4, 1))
    box.box(hollow(), (-1.5, 4.2, -4.2), (9, 5, 1))
    # It has split down the back and been held together from inside.
    box.box(meat(rib=3), (0, 14, 4.8), (5, 24, 1.4), top=(.4, 1), foot=(.7, 1))
    for k in range(4):
        y = 5 + k * 6
        box.rope(root, [(-5.4, y, 4.8), (-1.6, y + 1.6, 6), (2, y - .4, 6), (5.4, y + 1.4, 4.8)], 1., .7)
    for s, n in SIDES:
        box.rope(root, [(s * 4, 30.4, 3.4), (s * 7.4, 28.4, 2), (s * 7.6, 23, .6)], 2., .8)
        arm, fore, hand = leg(m, n, (s * 9.4, 28, 0), 13, 14, -5, 3, -1)
        arm.rope(root, [(s * -1, 1, 0), (0, -5, .4), (0, -13, 0)], 2.5, .75)
        arm.box(meat(), (s * .4, -4.6, .6), (5, 6, 5), top=(.7, .7), foot=(.7, .7))
        fore.box(metal(), (0, 0, 0), (4, 2.4, 4))
        fore.rope(root, [(0, 0, 0), (0, -6, -.6), (0, -13, 0)], 1.9, 1.35)
        fore.box(enamel(MINT, .3), (0, -8, 0), (6, 6, 6), top=(.8, .8))
        for k in (-1, 0, 1):
            hand.rope(root, [(k * 1.8, 1, .6), (k * 2.2, 0, -2.4), (k * 2.3, -2.4, -3.4)], 1.2, .8)
        hand.box(root, (0, 0, 0), (6, 4, 5))
    m.anchor("crown", box, (0, 30, 1), 10)
    m.anchor("back", box, (0, 18, 5), 11)
    m.anchor("side", box, (7, 24, 1), 8)
    m.anchor("side", box, (-7, 24, 1), 8)


@model
def cultist(m):
    """Please Wait: a crossing signal. Its three lamps have opened into flowers, and it counts you down with them."""
    m.fire = (255, 160, 90)
    root, pole = limb(), enamel(CREAM, .28)
    for i in range(8):
        a = i * PI / 4 + .2
        r = m.part("root%d" % i, (math.sin(a) * 1.8, 6, -math.cos(a) * 1.8), (0, -a, 0))
        r.rope(root, [(0, 1, .6), (0, .6, -1.6), (0, -2.6, -3.6)], 1.2, .8)
        r.part("tip%d" % i, (0, -2.4, -3.4)).rope(root, [(0, 0, 0), (0, -2.6, -1.6), (0, -3.2, -4.2)], .9, .5)
    stem = m.part("stem", (0, 6, 0))
    stem.box(root, (0, 1, 0), (6, 4, 6), top=(.7, .7))
    stem.box(meat(), (0, 3.4, 0), (4, 2, 4))
    stem.box(pole, (0, 6.4, 0), (3, 6, 3))
    # The button. People do press it.
    knob = stem.part("knob", (0, 6.6, -2.2))
    knob.box(enamel(HAZARD, .2), (0, 0, 0), (4, 5, 2), ink=printed(["....", ".kk.", ".kk.", "....", ".rr."], {"k": "#26292d", "r": "#f0452e"}, glow="r"))
    mid = stem.part("mid", (0, 9, 0))
    mid.box(meat(rib=2), (0, .2, 0), (3.4, 2, 3.4))
    mid.box(pole, (0, 4, 0), (3, 6, 3))
    mid.rope(root, [(1.4, -1, 1), (1.9, 2, .4), (.6, 5, 1.8), (-1, 7, 1.6)], .8, .6)
    head = mid.part("head", (0, 6.6, 0))
    head.box(meat(), (0, .4, 0), (3.6, 2, 3.6))
    # The board behind the lamps keeps its white edge, so it can be seen across a street or a hedge.
    board = enamel(PITCH, .1)
    edge = lambda s, c, a, e: (np.where((s.edge < 1)[..., None] & (s.name in "ns"), np.array(rgb("#ede5c8"), float) * np.clip(s.shade(.4) + .4, .4, 1.1)[..., None], c), a, e)
    head.box(board, (0, 11, .4), (13, 19, 1), ink=edge, axis=1)
    head.box(board, (0, 11, 2), (6, 17, 3))
    for s, _ in SIDES:
        head.rope(root, [(s * 1, 0, 1.6), (s * 4, 3, 1.8), (s * 5.4, 8, 1.6), (s * 3.8, 13, 2)], 1., .5)
    glass = (("0", 17, BLOOD, SIGNAL), ("1", 11, SAP, HAZARD), ("2", 5, ACID, LEAF))
    for n, y, light, colour in glass:
        lamp = head.part("lamp" + n, (0, y, -.4))
        lamp.box(lit(light, .03, .5), (0, 0, -.2), (4, 4, 1))
        lamp.box(hollow("#14060a"), (0, 0, -.9), (2, 2, .4))
        for k in range(5):
            # A visor is a petal that points up.
            a = (k - 2) * .72
            hood = lamp.part("hood%s%d" % (n, k), (math.sin(a) * 2.2, math.cos(a) * 2.2, -.4), (0, 0, 0))
            q = hood.part("petal%s%d" % (n, k), (0, 0, 0), (0, 0, a))
            q.part("fold%s%d" % (n, k), (0, 0, 0), (1.2, 0, 0)).sheet(blade(colour, None), (0, 2.6, 0), (4, 6))
    m.anchor("crown", head, (0, 20.4, .4), 8)
    m.anchor("back", head, (0, 11, 3.6), 9)
    m.anchor("side", head, (6.4, 14, .4), 6)
    m.anchor("side", head, (-6.4, 14, .4), 6)


# ---------------------------------------------------------------- the second six

@model
def emberling(m):
    """Same-Day Delivery: a courier drone that bees have made improvements to."""
    m.fire = (255, 90, 60)
    stripe, black, root = fur(FUR), fur(PITCH), limb()
    body = m.part("body", (0, 9, 0))
    body.box(stripe, (0, 0, 0), (6, 5, 5), top=(.8, .8), foot=(.8, .9))
    body.box(enamel(CREAM, .2), (0, 2.8, 0), (4, 1, 5))
    head = body.part("head", (0, -.2, -2.6))
    head.box(enamel(PITCH, .1), (0, 0, -1.2), (5, 4, 3), top=(.8, 1))
    head.box(metal(), (0, 0, -2.8), (4, 4, 1))
    head.part("iris", (0, 0, -3.3)).box(lit(BLOOD, .05, .4), (0, 0, 0), (2, 2, .6))
    for s, n in SIDES:
        feeler = head.part("feeler" + n, (s * 1.4, 1.8, -2))
        feeler.rope(metal(), [(0, 0, 0), (s * .8, 2.4, -1), (s * 1.2, 3, -3)], .45)
    tail = body.part("abd0", (0, -.2, 2.2), (-.25, 0, 0))
    tail.box(black, (0, 0, 1), (5, 5, 2.4))
    tail = tail.part("abd1", (0, 0, 2), (-.3, 0, 0))
    tail.box(stripe, (0, 0, 1.2), (6, 6, 2.6))
    tail = tail.part("abd2", (0, 0, 2.4), (-.3, 0, 0))
    tail.box(black, (0, 0, 1), (5, 5, 2.4))
    tail = tail.part("abd3", (0, 0, 2), (-.3, 0, 0))
    tail.box(stripe, (0, 0, .8), (3.6, 3.6, 2.2))
    tail.part("sting", (0, 0, 1.8)).box(lit(SAP, .03, .7), (0, 0, 1.2), (1, 1, 3), top=(1, .4))
    for i, (x, z) in enumerate(((-1, -1), (1, -1), (-1, 1), (1, 1))):
        body.rope(root, [(x * 1.6, 1.4, z * 1), (x * 4, 2.6, z * 2.6), (x * 6, 2.4, z * 4)], .8, .8)
        duct = body.part("duct%d" % i, (x * 6.4, 3, z * 4.4), (0, 0, x * .12))
        duct.lathe(enamel(HAZARD, .15), (0, 0, 0), [(1.1, 3.6), (-.9, 3.6)], n=8, inside=enamel(PITCH, 0))
        blur = duct.part("rotor%d" % i, (0, .4, 0))
        for k in (0, 1):
            blur.sheet(wing(), (0, 0, (k - .5) * 5), (4, 5), rot=(PI / 2, k * PI, 0))
        blur.box(metal(), (0, 0, 0), (1.4, 1.4, 1.4))
        shank = body.part("leg%d" % i, (x * 2, -2, z * 1.4), (z * .3, 0, x * -.35))
        shank.rope(root, [(0, .4, 0), (0, -2.4, 0), (0, -4.6, z * 1.2)], .5)
    m.anchor("crown", body, (0, 3, 0), 5)
    m.anchor("back", body, (0, .6, 3.4), 5)
    m.anchor("side", body, (5, 1.4, 0), 4)
    m.anchor("side", body, (-5, 1.4, 0), 4)


@model
def ashen_guard(m):
    """Overdue: a hire bicycle nobody brought back. It has put on a good deal of muscle and it resents you."""
    m.fire = (255, 170, 80)
    paint, white, root, steel = enamel(ORANGE, .22), enamel(CREAM, .22), limb(), metal(STEEL)

    def wheel(p):
        tyre, rim, hub = enamel(PITCH, .08, gloss=False), white, metal()
        flat = (0, 0, PI / 2)
        p.lathe(tyre, (0, 0, 0), [(1.2, 6.8), (-1.2, 6.8)], n=10, rot=flat)
        for s in (-1, 1):
            p.lathe(tyre, (0, 0, 0), [(s * 1.2, 6.8), (s * 1.1, 5.4)], n=10, rot=flat)
            p.lathe(rim, (0, 0, 0), [(s * 1.1, 5.4), (s * .8, 4.4)], n=10, rot=flat)
        p.lathe(rim, (0, 0, 0), [(1, 4.5), (-1, 4.5)], n=10, rot=flat)
        for k in range(4):
            a = k * PI / 4 + .2
            c, s = math.cos(a), math.sin(a)
            p.rope(root if k % 2 else steel, [(0, c * 4.8, s * 4.8), (0, 0, 0), (0, -c * 4.8, -s * 4.8)], .7 if k % 2 else .4)
        p.box(hub, (0, 0, 0), (4, 2, 2))

    frame = m.part("frame", (0, 6.8, 9))
    wheel(frame.part("wheelB", (0, 0, 0)))
    head, seat, low = (0, 12.6, -14), (0, 11.6, -3), (0, 0, -8)
    for s, _ in SIDES:
        frame.rope(paint, [(s * 2, 0, 0), (s * 1.8, 0, -4), (0, 0, -8)], .8)
        frame.rope(root, [(s * 2, 0, 0), (s * 2.4, 5, -.6), (0, 10, -3)], 1.1, .9)
    # A chest where there was a triangle of tube.
    frame.rope(paint, [low, (0, 6, -11), head], 1.5)
    frame.rope(paint, [low, (0, 6, -5), (0, 14, -2.4)], 1.3)
    frame.rope(root, [(0, 10.4, -2.4), (0, 12.6, -7), (0, 13.4, -12), head], 2.2, 1.2)
    frame.box(meat(rib=3, axis="z"), (0, 7.4, -8), (4, 9, 7), foot=(.7, .4), top=(1, 1.1))
    for k in range(3):
        for s, _ in SIDES:
            frame.rope(root, [(s * .6, 12.4, -5.4 - k * 2.6), (s * 2.8, 8.6, -6 - k * 2.2), (s * 1.2, 3.6, -7.2 - k * .9)], .6, .7)
    frame.box(enamel(PITCH, .1), (0, 15.4, -2), (6, 2, 7), top=(.9, .9), foot=(.5, .8))
    # The battery on the carrier, well past its date.
    pack = frame.part("pack", (0, 11, 3))
    pack.box(white, (0, 0, 0), (6, 5, 6))
    pack.box(lit(SAP, .04, .5), (0, .4, .2), (6.6, 2, 6.2), top=(1, 1))
    frame.rope(paint, [(0, 8, -.6), (0, 8.4, 3), (0, 6.6, 6.4)], 1.2)
    crank = frame.part("crank", (0, 0, -8))
    crank.box(metal(), (0, 0, 0), (5, 3, 3))
    for s, _ in SIDES:
        crank.rope(root, [(s * 2.6, 0, 0), (s * 3, s * 3.4, 0)], .7)
        crank.box(enamel(PITCH, 0), (s * 4.4, s * 3.8, 0), (3, 1.2, 3))
    fork = frame.part("fork", head)
    for s, _ in SIDES:
        fork.rope(root, [(s * 1.4, 1, -.6), (s * 2.4, -5, -1.6), (s * 2, -12.6, -5)], 1.3, .7)
    wheel(fork.part("wheelF", (0, -12.6, -5)))
    fork.box(white, (0, 2, -.4), (4, 5, 4))
    fork.box(meat(), (0, -.8, -.6), (4.4, 2, 4))
    for s, n in SIDES:
        # Handlebars first, antlers since.
        fork.rope(steel, [(s * 1, 4.6, -.4), (s * 5, 5.6, -1.4), (s * 7.4, 5, .8)], .8)
        fork.box(enamel(PITCH, 0), (s * 8, 4.9, 1.6), (2.4, 2.2, 4), rot=(0, s * .5, 0))
        horn = [(s * 4.6, 5.6, -1.4), (s * 6.4, 10, -2.4), (s * 6, 14, -.6), (s * 8.4, 18, -1.6)]
        fork.rope(root, horn, 1.1, .35)
        fork.rope(root, [horn[1], (s * 9.6, 11.6, -4.2), (s * 11, 15, -5.4)], .8, .4)
        fork.rope(root, [horn[2], (s * 3.6, 16.4, -2.4)], .7, .4)
    lamp = fork.part("lamp", (0, 3, -3))
    lamp.lathe(metal(), (0, 0, 0), [(1.4, 2), (-1, 3)], n=8, caps="u", rot=(-PI / 2, 0, 0))
    lamp.box(lit(SAP, .10, .6), (0, 0, -1.4), (4, 4, 1))
    lamp.part("iris", (0, 0, -2)).box(hollow("#1c0d08"), (0, 0, 0), (1, 2, .4))
    # The shopping basket is a mouth, and it carries its own coals.
    basket = fork.part("basket", (0, -3.4, -3.4), (.12, 0, 0))
    basket.box(steel, (0, -.4, -3), (9, 1, 6))
    for x in (-4, -2, 0, 2, 4):
        basket.box(steel, (x, 1.6, -6), (1, 5, .8))
        basket.box(enamel(PAPER, 0), (x, 5, -6.2), (1.2, 2, 1), top=(.4, 1))
    for s, _ in SIDES:
        for z in (-4.4, -2.4):
            basket.box(steel, (s * 4.4, 1.6, z), (.8, 5, 1))
        basket.box(steel, (s * 4.4, 3.4, -3), (1, 1, 6))
    basket.part("coals", (0, 1.4, -3)).box(lit(SAP, .06, .25), (0, 0, 0), (7.6, 3, 5), top=(.8, .8))
    m.anchor("crown", fork, (0, 5, 0), 7)
    m.anchor("back", pack, (0, 0, 3), 7)
    m.anchor("side", frame, (2.4, 9, -7), 6)
    m.anchor("side", frame, (-2.4, 9, -7), 6)


@model
def cindermage(m):
    """Feed Me: one of those litter bins in the shape of a frog. It took the invitation seriously."""
    m.fire = (255, 150, 70)
    skin, belly, root = enamel(POWDER, .26), enamel(CREAM, .2), limb(SAPWOOD)
    body = m.part("body", (0, 5, 1))
    body.box(skin, (0, 3, 1), (13, 9, 12), top=(1.08, 1.05), foot=(.8, .8))
    body.box(belly, (0, 2.4, -5), (10, 8, 2), foot=(.8, 1), ink=printed(
        ["..........", "...g..g...", "..gg..gg..", ".ggg..ggg.", "..g....g..", "..gggggg..", "...gggg..."], {"g": "#47887a"}))
    body.box(metal(), (0, 7.8, 0), (15, 1.4, 14.4))
    body.box(meat(rib=2), (0, 8.4, .4), (11, 1, 10), skip="d")
    body.box(lit(SAP, .10, .25), (0, 9, 1.6), (8, 1, 6), top=(.8, .8))
    sac = body.part("sac", (0, 4.4, -5))
    sac.lathe(membrane(ORANGE), (0, 0, 0), [(4.6, 1.4), (3.6, 3.2), (2, 4), (0, 3.4)], n=8, caps="u", rot=(PI / 2, 0, 0), sx=1.25, sz=.95)
    tongue = body.part("tongue", (0, 9, 2))
    tongue.box(meat(wet=.4), (0, .2, -3), (5, 1.4, 7))
    tongue.box(meat(wet=.4), (0, .6, -7), (6, 2, 3))
    head = body.part("head", (0, 8.6, 6), (-.42, 0, 0))
    head.box(skin, (0, 3, -6.4), (15, 5, 14), top=(.8, .84))
    head.box(metal(), (0, .4, -6.6), (15.4, 1.2, 14.6))
    head.box(meat(rib=2, axis="z"), (0, -.3, -6), (12, .8, 12), skip="u")
    for s, n in SIDES:
        head.box(root, (s * 4.6, 5.8, -8), (6, 3, 6), top=(.8, .8))
        eye = head.part("eye" + n, (s * 4.6, 7.4, -8))
        eye.box(belly, (0, .6, 0), (5, 5, 5), top=(.7, .7))
        eye.box(lit(SAP, .04, .5), (0, .6, -2.4), (4, 3, 1))
        eye.box(hollow("#1c0d08"), (0, .6, -3), (3, 1, .4))
        lid = eye.part("lid" + n, (0, 2.6, 1))
        lid.box(skin, (0, 0, -1), (5.4, 1.4, 5.4))
        for x in (1.4, 4.2):
            head.box(enamel(PAPER, 0), (s * x, -.8, -13), (1.6, 2, 1), foot=(.4, 1))
        thigh, shin, foot = leg(m, "H" + n, (s * 6.6, 8, 5), 8, 8, 1.4, 1, 1, s * -.25)
        thigh.box(root, (s * .8, -3.6, 0), (5, 10, 6), top=(.8, .9), foot=(.7, .7))
        thigh.box(skin, (s * 1.6, -3, .6), (5, 7, 5), top=(.8, .8), foot=(.8, .8))
        shin.rope(root, [(s * .6, 0, 0), (s * .4, -4, .4), (0, -8, 0)], 1.8, .7)
        toes(foot, root, 6, 3, 1.2, .5)
        up, low, hand = leg(m, "F" + n, (s * 5.6, 6.4, -4), 4, 4, -2, 1, -1, s * -.3)
        up.box(root, (0, -1.6, 0), (3.6, 5, 3.6))
        low.box(root, (0, -1.8, 0), (3, 5, 3))
        toes(hand, root, 3.6, 3, .9)
    m.anchor("crown", head, (0, 5.4, -7), 8)
    m.anchor("back", body, (0, 4, 7), 9)
    m.anchor("side", body, (7, 4, 1), 6)
    m.anchor("side", body, (-7, 4, 1), 6)


@model
def slagbomb(m):
    """Do Not Puncture: a battery put out with the bins. Something soft moved in, and it has been charging ever since."""
    m.fire = (255, 160, 60)
    slug, case, top = meat(SLIME, .3), enamel(TUB, .2), enamel(PITCH, .2)
    for i, (z, w, h) in enumerate(((-7, 8, 4), (-1.6, 11, 4), (4, 10, 4), (9, 6, 3))):
        s = m.part("slug%d" % i, (0, 0, z))
        s.box(slug, (0, h / 2, 0), (w, h, 6.4), top=(.75, 1), foot=(1.1, 1))
        for x in range(-1, 2):
            s.box(meat(), (x * w * .4, .5, 0), (w * .22, 1, 7), axis=2)
    head = m.part("head", (0, 3, -9), (-.2, 0, 0))
    head.box(slug, (0, 1, -1.6), (7, 5, 6), top=(.8, .8))
    head.box(hollow(), (0, -.4, -4.7), (4, 1, .4))
    for s, n in SIDES:
        stalk = head.part("stalk" + n, (s * 2, 3, -3), (.35, 0, s * .25))
        stalk.rope(slug, [(0, 0, 0), (0, 3, 0), (0, 6, -.6)], .9, .8)
        term = stalk.part("term" + n, (0, 6.6, -.6))
        term.box(metal(), (0, 0, 0), (3, 3, 3))
        key = {"w": "#fff0d8"}
        term.box(lit(BLOOD if s < 0 else WATER, .04, .4), (0, 0, -1.4), (3, 3, 1), ink=printed([".w.", "www", ".w."] if s < 0 else ["...", "www", "..."], key, glow="w"))
    cell = m.part("cell", (0, 3, 2.4), (-.10, 0, 0))
    rows = ["r.........r", "rr.wwwww.rr", "rr.w.w.w.rr", "rr.wwwww.rr", "r.........r"]
    cell.box(case, (0, 1.4, 0), (11, 3, 10), foot=(.9, .9))
    cell.box(enamel(ORANGE, .2), (0, 6, 0), (13, 7, 11.6), top=(.96, .96))
    cell.box(case, (0, 6, -6), (9, 5, 1), ink=printed(["....k....", "...kk....", "..kkkkk..", "....kk...", "....k...."], {"k": "#c93526"}))
    cell.box(case, (0, 10.6, 0), (11, 3, 10), top=(.9, .9))
    cell.box(top, (0, 12.4, 0), (10, 1.4, 9))
    for s, _ in SIDES:
        cell.box(metal(), (s * 3, 14, 0), (3, 2, 3))
        cell.box(case, (s * 6.6, 6, 0), (1, 5, 9), ink=printed([], {}))
    # What it has been keeping in.
    split = cell.part("split", (0, 6, 0))
    for x, y, z, w, h, d in ((0, 2.9, 0, 13.6, 1, 12), (0, -3.6, 0, 12.6, 1, 11.4), (-3.4, 0, -.2, 1, 9, 12.8), (4, 0, .2, 1, 9, 12.6), (0, 0, 2.4, 13.8, 9, 1)):
        split.box(lit(SAP, .03, .4), (x, y, z), (w, h, d))
    m.part("pool", (0, .3, 0)).box(lit(SAP, 0, .1), (0, 0, 0), (22, 0, 22), skip="nswed", ink=lambda s, c, a, e: (
        c, (np.hypot(s.x - 11, s.y - 11) < 7 + 5 * s.speck(4, 3)), (np.hypot(s.x - 11, s.y - 11) < 7 + 5 * s.speck(4, 3))))
    m.anchor("crown", cell, (0, 13, 0), 7)
    m.anchor("back", cell, (0, 6, 6), 8)
    m.anchor("side", cell, (6.6, 6, 0), 7)
    m.anchor("side", cell, (-6.6, 6, 0), 7)


@model
def forge_golem(m):
    """Supervised Play: a climbing frame in the shape of a great ape, and the hedge that grew up inside it and took the hint."""
    m.fire = (255, 120, 60)
    hedge, dark_, root = leafy(AUTUMN, .86), leafy(AUTUMN[:5], .9), limb()
    bars = [enamel(c, .22) for c in (SIGNAL, POWDER, HAZARD)]
    knob = metal(STEEL)

    def rail(p, k, pts, r=.9):
        p.rope(bars[k % 3], pts, r)
        for q in (pts[0], pts[-1]):
            p.box(knob, q, (2.4, 2.4, 2.4))

    for s, n in SIDES:
        thigh, shin, foot = leg(m, "L" + n, (s * 5.4, 15, 6), 7, 7, 0, 2, 1, s * -.2)
        thigh.box(hedge, (0, -3, 0), (8, 9, 8), foot=(.75, .75))
        shin.box(root, (0, -3, 0), (4, 8, 4), foot=(.8, .8))
        shin.box(dark_, (0, -1.6, 0), (6, 5, 6), foot=(.7, .7))
        toes(foot, root, 6, 3, 1.4, .5, 2)
    torso = m.part("torso", (0, 14, 6))
    torso.box(dark_, (0, 4, -1), (13, 11, 11), foot=(.8, .9))
    chest = torso.part("chest", (0, 9, -2), (.5, 0, 0))
    chest.box(hedge, (0, 6.4, 0), (20, 13, 14), top=(.84, .84), foot=(.72, .8))
    chest.box(meat(), (0, 3.4, -7), (6, 7, 1))
    for k in range(3):
        chest.rope(root, [(-5.6, 7.4 - k * 2.6, -6.6), (0, 6 - k * 2.6, -8), (5.6, 7.4 - k * 2.6, -6.6)], .8)
    for x, y, z, r in ((-6, 13, 3, .3), (5, 13.4, 1, -.2), (0, 13.6, 5, 0), (-9.6, 8, 5, 1.2), (9.8, 7, 4, -1.2)):
        chest.sheet(tuft(AUTUMN), (x, y, z), (9, 7), rot=(0, x * .2, r))
    bloom = chest.part("bloom", (0, 6, 0))
    for x, y, z in ((-8, 5, -5), (7, 6, -4), (-4, 7.4, 2), (5, 7, 5), (9.4, 1, 0), (-9.6, 0, 1), (3, 2, -7.4)):
        bloom.box(lit(BLOOD, .04, .4), (x, y, z), (3, 3, 3), rot=(x, y, 0))
        bloom.rope(root, [(x, y, z), (x * 1.24, y * 1.3 + 2, z * 1.3)], .6, .3)
    head = chest.part("head", (0, 11, -6.4), (-.42, 0, 0))
    head.box(hedge, (0, 2.6, -2), (10, 10, 9), top=(.7, .8))
    head.box(root, (0, 4.6, -6.6), (9, 2.4, 2.8), foot=(1, .8))
    head.box(root, (0, -.6, -6.6), (7, 5, 3), foot=(.9, .8))
    head.box(hollow(), (0, 2, -6.4), (7, 2.6, 1))
    for s, n in SIDES:
        head.part("eye" + n, (s * 2, 2, -7.4)).box(lit(BLOOD, .05, .6), (0, 0, 0), (2, 2, .8))
        for x in (1, 2.6):
            head.box(enamel(PAPER, 0), (s * x, -2, -8), (1.2, 2.2, 1), top=(.4, 1))
    jaw = head.part("jaw", (0, -2, -4))
    jaw.box(root, (0, -1.4, -2.2), (7.6, 2, 5), foot=(.8, .8))
    for s, n in SIDES:
        arm, fore, fist = leg(m, "A" + n, (s * 12, 31, -5), 14, 14, -2, 4, -1, s * -.12)
        arm.box(hedge, (0, -3, 0), (9, 14, 9), foot=(.7, .7), top=(.85, .85))
        arm.sheet(tuft(AUTUMN), (s * 3.4, 1, 0), (9, 9), rot=(0, PI / 2, .3))
        arm.rope(root, [(0, -6, 0), (0, -13.6, 0)], 2.2, .8)
        fore.box(root, (0, -4.4, 0), (5, 11, 5), foot=(1.1, 1.1), top=(.8, .8))
        fore.box(hedge, (0, -5, .6), (8, 9, 8), foot=(.9, .9), top=(.7, .7))
        fist.box(root, (0, -.6, 0), (8, 6, 8), top=(.8, .8))
        for k in range(-1, 2):
            fist.box(limb(knots=.3), (k * 2.6, -2, -4), (2.2, 3.6, 2.4))
        cuff = arm.part("cuff" + n, (0, 0, 0))
        for k, y in enumerate((-1.4, -6.4)):
            r = 5.4 - k * .8
            rail(cuff, k, [(-r, y, -r), (r, y, -r), (r, y, r), (-r, y, r), (-r, y, -r)], .7)
        for x, z in ((-1, -1), (1, -1), (1, 1), (-1, 1)):
            rail(cuff, 2, [(x * 5.6, 1, z * 5.6), (x * 4.6, -8, z * 4.6)], .7)
        band = fore.part("band" + n, (0, 0, 0))
        for k, y in enumerate((-2, -8)):
            rail(band, k + 1, [(-4.8, y, -4.8), (4.8, y, -4.8), (4.8, y, 4.8), (-4.8, y, 4.8), (-4.8, y, -4.8)], .7)
    cage = chest.part("cageF", (0, 0, 0))
    for k, x in enumerate((-9.4, -3.2, 3.2, 9.4)):
        rail(cage, k, [(x * .8, -1, -7.4), (x * 1.04, 6, -8.6), (x * .9, 13.6, -7.4)])
    rail(cage, 0, [(-10.2, 5, -8.4), (10.2, 5, -8.4)])
    rail(cage, 1, [(-9.4, 11.4, -7.8), (9.4, 11.4, -7.8)])
    cage = chest.part("cageB", (0, 0, 0))
    for k, x in enumerate((-9.4, 0, 9.4)):
        rail(cage, k + 1, [(x * .8, -2, 7), (x * 1.04, 6, 8.4), (x * .9, 13.6, 7.2)])
    rail(cage, 2, [(-10.2, 4, 8.2), (10.2, 4, 8.2)])
    rail(cage, 0, [(-9.4, 10.4, 7.8), (9.4, 10.4, 7.8)])
    cage = chest.part("cageT", (0, 0, 0))
    for s, _ in SIDES:
        rail(cage, 2, [(s * 8.4, 13.8, -7.4), (s * 8.4, 15, 0), (s * 8.4, 13.8, 7.2)])
        rail(cage, 1, [(s * 10.6, 5, -8.4), (s * 11, 5, 0), (s * 10.6, 5, 8.2)])
    rail(cage, 0, [(-8.4, 15, 1), (8.4, 15, 1)])
    m.anchor("crown", head, (0, 7.4, -2), 9)
    m.anchor("back", chest, (0, 7, 7), 12)
    m.anchor("side", chest, (9.6, 8, 0), 9)
    m.anchor("side", chest, (-9.6, 8, 0), 9)


@model
def flamecaller(m):
    """Your Call Is Important: the filing cabinet and screen of a help desk. All three drawers are comb now."""
    m.fire = (255, 190, 70)
    paint, dark_, root = enamel(CREAM, .24), enamel(PITCH, .1), limb()
    box = m.part("box", (0, 11, 0))
    box.box(paint, (0, 8, 1), (12, 16, 9))
    box.box(hollow(), (0, 8, -3.6), (11, 15, .4), skip="s")
    box.box(paint, (0, .3, -4), (12, 1, 1))
    box.box(paint, (0, 15.7, -4), (12, 1, 1))
    for s, _ in SIDES:
        box.box(paint, (s * 5.6, 8, -4), (1, 16, 1))
    # Wax has come through the seams at the back.
    box.box(comb(.4), (0, 8, 5.7), (8, 12, 1), top=(.6, 1), foot=(.8, 1))
    for i in range(3):
        d = box.part("drawer%d" % i, (0, 3.1 + i * 5, -4))
        d.box(paint, (0, 0, -.4), (10, 4.4, 1), ink=printed(["..........", "...wwww...", "...wkkw...", ".........."], {"w": "#ffffff", "k": "#447590"}))
        d.box(metal(), (0, -1.4, -1.4), (4, 1, 1))
        d.box(comb(.8), (0, -.2, 3.4), (9, 3.4, 7), skip="n")
        d.box(lit(WAX, .05, .3), (0, 1.2, 3.4), (7, 1, 5), top=(.8, .8))
        drip = d.part("drip%d" % i, (-3 + i * 3, -2, -.6))
        drip.box(lit(WAX, .02, .3), (0, -1.4, 0), (1.4, 3, 1), foot=(.5, .5))
    screen = box.part("screen", (0, 16, 0))
    screen.box(meat(rib=2), (0, .8, 1), (4, 2, 4))
    screen.box(paint, (0, 5, 1), (11, 7, 7), top=(.92, .9))
    screen.box(dark_, (0, 5, -2.8), (9, 6, 1))
    g = {"g": "#b8f0a0", "G": "#f4fcb4", "k": "#12201a"}
    face = screen.part("face", (0, 5, -3.4))
    face.box(dark_, (0, 0, 0), (8, 5, .4), ink=printed(["kkkkkkkk", "kGgkkgGk", "kGgkkgGk", "kkkkkkkk", "kggggggk"], g, glow="gG"))
    for s, n in SIDES:
        feeler = screen.part("feeler" + n, (s * 3, 8, 1))
        feeler.rope(root, [(0, 0, 0), (s * 2, 3, -1.4), (s * 3, 4, -5)], .6, .7)
        feeler.box(lit(SAP, .03, .5), (s * 3, 4, -5.4), (1.4, 1.4, 1.4))
        for z, k in ((-1, "F"), (1, "B")):
            up, low, foot = leg(m, k + n, (s * 5, 12, z * 3), 9, 16, -11.5, .6, 1, -math.atan2(s * 1.1, -z))
            up.rope(root, [(0, .6, 0), (0, -4, .6), (0, -9, 0)], 1.4, .8)
            low.box(metal(), (0, 0, 0), (2.6, 2.6, 2.6))
            low.rope(root, [(0, 0, 0), (0, -7, .8), (0, -16, 0)], 1.2, .4)
            low.box(fur(FUR), (0, -3, .3), (3, 4, 3), foot=(.7, .7))
    m.anchor("crown", screen, (0, 8.6, 1), 7)
    m.anchor("back", box, (0, 9, 6), 9)
    m.anchor("side", box, (6, 9, 1), 7)
    m.anchor("side", box, (-6, 9, 1), 7)


# ---------------------------------------------------------------- the last six

@model
def voidling(m):
    """Loose Cover: something that lives under a manhole cover, and goes out in it."""
    m.fire = (120, 220, 230)
    pale, iron = meat(SKIN, .3), metal(STEEL)
    ring = banded(HAZARD, PITCH, 5.5, "u", 0, .1)

    def cast(s, c, a, e):
        """Ribs cast in it for grip, and four slots with a light under them."""
        x, z = s.p[..., 0], s.p[..., 2]
        d = np.hypot(x, z)
        rib_ = (np.floor(x + 30) + np.floor(z + 30)).astype(int) % 2 == 0
        c[rib_ & (d < 5)] = sculpt.ramp_pick(STEEL, s.shade(.4) - .02)[rib_ & (d < 5)]
        slot = (np.abs(np.abs(x) - 2.4) < .5) & (np.abs(z) < 2.4)
        c[slot] = rgb("#94e0e0")
        return c, a, slot

    lid = m.part("lid", (0, 6.4, 0))
    n = len(m.faces)
    lid.lathe(iron, (0, 0, 0), [(1.6, 6), (1.7, 0)], n=8)
    for f in m.faces[n:]:
        f.ink = cast
    lid.lathe(ring, (0, 0, 0), [(1.6, 6), (1, 7.6), (0, 7.6)], n=8)
    lid.lathe(hollow(), (0, 0, 0), [(0, 7.6), (.2, 0)], n=8)
    lid.box(metal(), (0, 2, 4.4), (3, 1, 1))
    body = m.part("body", (0, 4.4, 0))
    body.box(pale, (0, 0, 0), (8, 4, 8), top=(1, 1), foot=(.7, .7))
    body.box(meat(), (0, -1.4, .4), (5, 2, 6), foot=(.7, .7))
    body.box(meat(rib=2), (0, 1.8, 0), (7, 1, 7))
    for x, z in ((-2.4, -2), (2.2, -2.4), (0, .4), (-2, 2.4), (2.6, 2)):
        body.box(lit(WATER, .05, .3), (x, 2.3, z), (1.6, 1, 1.6))
    for s, n in SIDES:
        stalk = body.part("stalk" + n, (s * 1.8, -.4, -3.6), (.5, 0, s * .2))
        stalk.rope(pale, [(0, 0, 0), (0, 2, 0)], .7)
        stalk.box(lit(WATER, .04, .6), (0, 2.8, 0), (2, 2, 2))
        claw = body.part("claw" + n, (s * 3.2, -1.4, -3.4), (0, s * -.3, 0))
        claw.rope(pale, [(0, 0, 0), (s * 1.6, -.6, -2), (s * .8, -.8, -4)], .9, .9)
        nip = claw.part("nip" + n, (s * .8, -.8, -4))
        nip.box(enamel(HAZARD, .2), (s * .4, .8, -1.6), (2, 1.6, 4), top=(.7, .8))
        nip.box(enamel(HAZARD, .2), (s * .4, -.8, -1.4), (1.6, 1.2, 3.4))
        for k in range(3):
            a = -s * (PI / 2 + (k - 1) * .75)
            up, low, foot = leg(body, "%d%s" % (k, n), (s * 3.4, -.6, (k - 1) * 2.4), 4.6, 5.6, -5.6, -3.8, 1, a)
            up.rope(pale, [(0, .4, 0), (0, -4.6, 0)], .9)
            low.rope(pale, [(0, 0, 0), (0, -5.6, 0)], .8, .4)
    m.anchor("crown", lid, (0, 1.6, 0), 6)
    m.anchor("back", lid, (0, .4, 7), 5)
    m.anchor("side", lid, (7, .6, 0), 4)
    m.anchor("side", lid, (-7, .6, 0), 4)


@model
def stalker(m):
    """Just Inspecting: a drain camera on its hose. It was sent down to look for blockages and it has started making them."""
    m.fire = (160, 230, 235)
    pipe, root = hose(ORANGE, 3), limb()
    base = m.part("base", (0, 0, 0))
    for i in range(7):
        a = i * 2 * PI / 7
        clod = base.part("clod%d" % i, (math.sin(a) * 6, .4, -math.cos(a) * 6), (0, -a, 0))
        clod.box(limb(BARK) if i % 2 else enamel(TUB, .3, dirt=.5), (0, .6, 0), (4.6, 2.4, 3), rot=(.5, 0, .2 * (-1) ** i))
    base.part("hole", (0, .25, 0)).lathe(hollow("#050406"), (0, 0, 0), [(0, 5.6), (.01, 0)], n=8)
    at, k = m, (0, -5, 0)
    curve = (0, -.10, -.22, -.30, -.22, .10, .42, .50, .42, .2)
    for i, a in enumerate(curve):
        r = 3 - .09 * i
        at = at.part("seg%d" % i, k, (a, 0, 0))
        at.lathe(pipe, (0, 0, 0), [(4.8, r * .97), (-.4, r)], n=6)
        at.lathe(metal(COPPER if i % 2 else STEEL), (0, 0, 0), [(.9, r + .5), (-.7, r + .5)], n=6, caps="ud")
        if i in (3, 5, 7):
            # It is splitting along the outside of every bend.
            at.box(meat(rib=2), (0, 2.6, r * .82 * (1 if i < 6 else -1) * (1 if i < 5 else -1)), (2, 3, 1))
        k = (0, 4.6, 0)
    head = at.part("head", k, (.75, 0, 0))
    head.lathe(metal(), (0, 0, 0), [(0, 3), (2, 4.4), (4, 4.4)][::-1], n=8, caps="d")
    ring = head.part("ring", (0, 4, 0))
    ring.lathe(enamel(TUB, .15), (0, 0, 0), [(2, 4.8), (-.6, 4.8)], n=8)
    ring.lathe(hollow(), (0, 0, 0), [(1.4, 4.6), (1.2, 0)], n=8)
    for i in range(8):
        a = i * PI / 4
        ring.box(lit(WATER, .02, .7), (math.sin(a) * 3.8, 1.6, math.cos(a) * 3.8), (1.4, 1, 1.4))
    ring.part("iris", (0, 1.8, 0)).box(lit(BLOOD, .04, .35), (0, 0, 0), (3, 1, 3), ink=printed(["...", ".k.", "..."], {"k": "#1a0408"}, "u"))
    for i in range(4):
        a = i * PI / 2 + PI / 4
        flap = ring.part("flap%d" % i, (math.sin(a) * 4.4, 1, -math.cos(a) * 4.4), (-.5, -a, 0))
        flap.box(meat(), (0, 2.6, .3), (5, 6, 1), top=(.5, 1))
        flap.box(enamel(ORANGE, .3), (0, 2.6, -.5), (5.4, 6.2, 1), top=(.5, 1))
        for t in (-1, 1):
            flap.box(enamel(PAPER, 0), (t * 1.4, 4.6, 1), (.8, 1.2, 1.6))
    m.anchor("crown", at, (0, 3, 2.6), 6)
    m.anchor("back", m.parts[[p.name for p in m.parts].index("seg4")], (0, 2, 3), 7)
    m.anchor("side", m.parts[[p.name for p in m.parts].index("seg5")], (3, 2, 0), 5)
    m.anchor("side", m.parts[[p.name for p in m.parts].index("seg5")], (-3, 2, 0), 5)


@model
def null_seer(m):
    """Your Replacement: the next citizen, still on the tube, brought out before the face was done."""
    m.fire = (200, 160, 240)
    skin, suit, bare = meat(SKIN, .08), enamel(TUB, .10, gloss=False), metal()
    hang = m.part("hang", (0, 29, 1))
    # The tube it is fed through, and that carries it about.
    line = hang.part("line", (0, 0, 2))
    pts = [(0, -4, -.6), (0, -.4, 1.6), (0, 4, 2), (.6, 12, 1), (-.8, 24, .4), (.6, 40, 0), (-.4, 70, 0), (0, 110, 0), (0, 160, 0)]
    line.rope(meat(rib=3), pts, 1.7)
    for y in (6, 17, 32, 55):
        line.box(metal(), (0, y, 1.4 if y < 10 else .4), (4.4, 1.6, 4.4))
    body = hang.part("body", (0, 0, 0), (.16, 0, 0))
    body.box(suit, (0, -4, 0), (9, 8, 5), top=(1, 1), foot=(.8, .9), ink=printed(
        [".........", "..wwwww..", "..kkkkk..", "..wwwww..", "........."], {"w": "#ffffff", "k": "#c93526"}, at=(2, 1)))
    body.box(meat(), (0, -2.4, 2.8), (4, 6, 2))
    waist = body.part("waist", (0, -8, 0), (-.05, 0, 0))
    waist.box(suit, (0, -2, 0), (7, 5, 4.6), foot=(1.05, 1))
    neck = body.part("neck", (0, .4, -.4), (.35, 0, 0))
    neck.box(skin, (0, .4, 0), (3, 2, 3))
    head = neck.part("head", (0, 1.2, 0))
    # One eye and a bar code. The rest was to follow.
    head.box(skin, (0, 3.4, -.4), (7, 7, 7), foot=(.9, .9), ink=printed(
        [".......", ".......", ".k.k...", ".k.k.o.", ".k.k...", ".......", "......."], {"k": "#4a3a48", "o": "#1a0d14"}))
    head.box(meat(rib=2), (0, 4, 3), (5, 6, 2.4))
    head.part("eyeL", (1.4, 3.6, -4)).box(lit(SPORE, .05, .6), (0, 0, 0), (2, 2, .6))
    mouth = head.part("mouth", (0, .8, -3.9))
    mouth.box(lit(SPORE, .06, .3), (0, 0, 0), (3, 1.6, .6))
    # The incubator it came in: a seed pod with a hinge, a window and a serial number.
    shell, lining = enamel(LILAC, .22), meat(rib=3)
    rings = [(9, 1.6), (6, 6), (0, 9), (-9, 10), (-18, 7.4), (-25, 2.4)]
    hang.lathe(shell, (0, 0, 2), rings, n=8, sx=.95, gap=lambda b, i: i != 3, inside=lining)
    for s, n in SIDES:
        pod = hang.part("pod" + n, (s * 3.4, 0, 10))
        half = (1, 2) if s < 0 else (4, 5)
        pod.lathe(shell, (s * -3.4, 0, -8), rings, n=8, sx=.95, gap=lambda b, i, half=half: i not in half, inside=lining)
        pod.box(metal(), (s * -.4, -8, .6), (2, 3, 2))
        for k, y in enumerate((-3.4, -8, -12.6)):
            pod.box(lit(SPORE, .02, .35), (s * (5.7 + (k == 1) * .3), y, -8), (1, 3, 4))
    for s, n in SIDES:
        arm = body.part("arm" + n, (s * 5.4, -1, 0), (0, 0, s * -.10))
        fore = arm.part("fore" + n, (0, -7, 0), (-.25, 0, 0))
        hand = fore.part("hand" + n, (0, -7, 0), (-.1, 0, 0))
        if s < 0:
            arm.box(suit, (0, -3, 0), (3.4, 8, 3.6))
            fore.box(skin, (0, -3.4, 0), (2.8, 7.4, 3))
            hand.box(skin, (0, -1, 0), (2.6, 3, 3))
        else:
            # This one was only started.
            arm.box(meat(), (0, -1.6, 0), (3.4, 5, 3.6), foot=(.7, .7))
            arm.rope(bare, [(0, 0, 0), (0, -7, 0)], .8)
            for x in (-.8, .8):
                fore.rope(bare, [(x, 0, 0), (x, -7, 0)], .5)
            fore.rope(meat(), [(-.4, .4, .8), (.6, -3, .8), (0, -5, .4)], .8, .4)
            hand.box(bare, (0, -.6, 0), (2.6, 1.6, 2.4))
        for k in (-1, 0, 1):
            hand.rope(skin if s < 0 else bare, [(k * .9, -1.6, -.4), (k * 1.1, -4.4 + abs(k) * .5, -.8)], .5)
        thigh = waist.part("thigh" + n, (s * 2, -4, 0), (-.12 - .1 * s, 0, 0))
        thigh.box(suit, (0, -3.6, 0), (3.6, 8, 4), foot=(.85, .85))
        shin = thigh.part("shin" + n, (0, -7, 0), (.35 + .15 * s, 0, 0))
        shin.box(suit if s > 0 else skin, (0, -3, 0), (3, 7, 3))
        foot = shin.part("foot" + n, (0, -6.4, .4), (.55, 0, 0))
        foot.box(skin, (0, -.8, -1.2), (3, 2, 5), top=(.9, .7))
    m.anchor("crown", head, (0, 7, 0), 6)
    m.anchor("back", body, (0, -4, 2.6), 7)
    m.anchor("side", body, (4.6, -2, 0), 5)
    m.anchor("side", body, (-4.6, -2, 0), 5)


@model
def herald(m):
    """Night Light: a street lamp in flower. Nothing it shines on comes to harm, and you are not what it is shining on."""
    m.fire = (255, 226, 150)
    root, pole, petal = limb(), enamel(CREAM, .24), None
    for i in range(3):
        a = i * 2 * PI / 3 + PI
        up, low, foot = leg(m, str(i), (math.sin(-a) * 1.6, 13, -math.cos(a) * 1.6), 9, 16, -10, 1, 1, a)
        up.rope(root, [(0, 1, 0), (0, -4.6, .6), (0, -9, 0)], 1.8, .8)
        low.rope(root, [(0, .4, 0), (0, -7, .8), (0, -16, 0)], 1.5, .55)
        low.box(enamel(CREAM, .3), (0, -4, .4), (4, 7, 4), top=(.8, .8), foot=(.7, .7))
        toes(foot, root, 3.6, 3, .8)
    at = m.part("stem", (0, 14, 0))
    at.box(root, (0, .4, 0), (6, 5, 6), top=(.7, .7), foot=(.8, .8))
    at.box(enamel(PITCH, .2), (0, 3, -2.4), (4, 5, 2), ink=printed(["....", ".yy.", ".yk.", "....", "...."], {"y": "#fbc451", "k": "#1a0d08"}, glow="y"))
    at.box(pole, (0, 6, 0), (4, 8, 4))
    k = (0, 9, 0)
    for i, a in enumerate((-.16, -.10, .30, .62, .78, .50)):
        at = at.part("neck%d" % i, k, (a, 0, 0))
        at.box(meat(rib=2), (0, .2, 0), (3.6 - i * .2, 1.6, 3.6 - i * .2))
        at.box(pole if i < 2 else limb(CREAM, .5), (0, 3, 0), (3.2 - i * .2, 5.4, 3.2 - i * .2))
        if i in (0, 2):
            for s in (-1, 1):
                fan = at.part("leaf%d%s" % (i, "R" if s < 0 else "L"), (s * 1.4, 2, .6), (-.4, 0, s * -1.0))
                fan.sheet(blade(LEAF, HAZARD, 1), (0, 5, 0), (5, 10))
        k = (0, 5.4, 0)
    lamp = at.part("lamp", k, (.45, 0, 0))
    lamp.box(metal(), (0, .8, 0), (6, 2, 6), top=(.8, .8))
    lamp.box(enamel(LILAC, .1), (0, 3, 0), (9, 3, 9), foot=(.7, .7))
    bulb = lamp.part("bulb", (0, 4.4, 0))
    bulb.box(lit(SAP, .14, .65), (0, 2, 0), (6, 6, 6), top=(.7, .7))
    bulb.part("iris", (0, 4.9, 0)).box(hollow("#1c0d08"), (0, .4, 0), (2, .8, 3))
    for i in range(6):
        a = i * PI / 3
        p = lamp.part("petal%d" % i, (math.sin(a) * 4.2, 3.6, -math.cos(a) * 4.2), (.34, -a, 0))
        p.sheet(blade(LILAC, ROSE, 0), (0, 5, 0), (7, 11))
    m.anchor("crown", m.parts[[p.name for p in m.parts].index("neck3")], (0, 3, 2), 8)
    m.anchor("back", m.parts[[p.name for p in m.parts].index("stem")], (0, 6, 2), 8)
    m.anchor("side", m.parts[[p.name for p in m.parts].index("neck1")], (2, 3, 0), 7)
    m.anchor("side", m.parts[[p.name for p in m.parts].index("neck1")], (-2, 3, 0), 7)


@model
def sentinel(m):
    """Hot and Cold: a claw-foot bath. The claws were always there."""
    m.fire = (150, 225, 235)
    white, brass, root = enamel(TUB, .16), metal(COPPER, .1), limb()
    tub = m.part("tub", (0, 11, 1))
    rings = [(12, 10.4), (11, 10.8), (10, 9.8), (5, 9), (1, 6.6), (-1, 3)]
    tub.lathe(white, (0, 0, 0), rings, n=10, caps="d", sx=1, sz=1.62)
    tub.lathe(white, (0, 0, 0), [(12, 10.4), (11.6, 8.8), (7, 8.4)], n=10, sx=1, sz=1.62)
    water = tub.part("water", (0, 9.4, 0))
    water.lathe(lit(WATER, .01, .15), (0, 0, 0), [(0, 8.7), (.3, 5), (0, .1)], n=10, sx=1, sz=1.62)
    for x, z, k in ((-3, 4, 0), (4, 8, 1), (2, -6, 2)):
        pad = water.part("pad%d" % k, (x, .5, z))
        pad.box(leafy(LEAF, .9), (0, 0, 0), (5, .6, 5))
        if k == 1:
            for j in range(5):
                pad.part("lily%d" % j, (0, .4, 0), (.5, j * 1.26, 0)).sheet(blade(ROSE, None), (0, 2.4, 0), (3, 5))
    # What moves the legs is under the enamel, and pushing.
    for s, n in SIDES:
        for z, k, name in ((-9.4, -1, "F"), (9.6, 1, "B")):
            tub.box(meat(), (s * 7.4, 3.4, z), (4, 7, 7), top=(.7, .7), foot=(.9, .8))
            up, low, foot = leg(m, name + n, (s * 8, 14, z + 1), 7, 7, 0, 3, k, s * -.15)
            up.box(root, (0, -2.6, 0), (5.6, 8, 6), foot=(.7, .7))
            low.box(brass, (0, -3, 0), (3.6, 7, 3.6), top=(1.2, 1.2), foot=(.8, .8))
            foot.box(brass, (0, -.6, 0), (5, 4, 5), top=(.7, .7))
            for t in (-1, 0, 1):
                foot.rope(brass, [(t * 1.6, 0, -1.6), (t * 2.2, .4, -4), (t * 2.4, -2.6, -5.4)], .9, .5)
    tub.box(brass, (0, 10.6, -17), (12, 3, 3))
    neck = tub.part("neck", (0, 11, -16.6))
    neck.rope(brass, [(0, -1, 0), (0, 5, .4)], 2.)
    neck.box(meat(rib=2), (0, 1, 0), (5, 2, 5))
    for s, n in SIDES:
        # Hot on one side and cold on the other. It looks at you with both.
        neck.rope(brass, [(0, 3, 0), (s * 4.4, 3.4, -.6)], 1.2)
        tap = neck.part("tap" + n, (s * 5.4, 4.4, -1))
        for a in (0, PI / 2):
            tap.box(brass, (0, 0, .6), (7, 1.6, 1.6), rot=(0, 0, a + .6), axis=0)
        tap.box(enamel(TUB, 0), (0, 0, -.4), (4, 4, 2))
        tap.box(lit(BLOOD if s < 0 else WATER, .06, .45), (0, 0, -1.6), (3, 3, 1), ink=printed(["...", ".k.", "..."], {"k": "#0c1014"}))
    crane = neck.part("crane", (0, 5, .4), (.35, 0, 0))
    crane.rope(brass, [(0, -.6, 0), (0, 4, 0), (0, 7, -1.8), (0, 7.4, -5)], 1.7)
    rose = crane.part("rose", (0, 7.4, -5.4), (.55, 0, 0))
    rose.lathe(brass, (0, 0, 0), [(3, 1.8), (1, 2.4), (-.6, 5), (-1.6, 5)], n=8, caps="u")
    rose.lathe(hollow(), (0, 0, 0), [(-1.3, 4.8), (-1.2, 0)], n=8)
    for i in range(6):
        a = i * PI / 3
        rose.box(lit(WATER, .03, .5), (math.sin(a) * 3, -1.5, math.cos(a) * 3), (1.4, .8, 1.4))
        rose.box(enamel(PAPER, 0), (math.sin(a + .5) * 4.4, -2.6, math.cos(a + .5) * 4.4), (1.2, 2, 1.2), foot=(.4, .4))
    # The plug is still on its chain.
    at, k = tub, (0, 11, 17.4)
    for i in range(5):
        at = at.part("tail%d" % i, k, (-.9 if i == 0 else .35, 0, 0))
        at.box(brass if i % 2 else metal(STEEL), (0, 1.8, 0), (2 if i % 2 else 1, 4, 1 if i % 2 else 2))
        k = (0, 3.6, 0)
    plug = at.part("plug", k)
    plug.lathe(enamel(PITCH, 0), (0, 0, 0), [(3, 2), (0, 3)], n=8, caps="ud")
    m.anchor("crown", tub, (0, 12.4, 2), 11)
    m.anchor("back", tub, (0, 6, 14), 11)
    m.anchor("side", tub, (9.4, 7, 0), 10)
    m.anchor("side", tub, (-9.4, 7, 0), 10)


@model
def dreadnought(m):
    """Hanging Basket: best in show, some years ago. It has grown very heavy and found out that it can swing."""
    m.fire = (255, 130, 160)
    wire, root, soil = metal(COPPER, .35), limb(), limb(BARK, .5)
    # Turns about a hook a long way up.
    hang = m.part("hang", (0, 130, 0))
    chain = hang.part("chain", (0, -96, 0))
    link = metal(STEEL)
    for i in range(16):
        a, b = (1, 0) if i % 2 else (0, 1)
        for s in (-1, 1):
            chain.box(link, (a * s * 1.7, i * 6 + 2.6, b * s * 1.7), (1.2, 7.4, 1.2), axis=1)
            chain.box(link, (0, i * 6 + 2.6 + s * 3.6, 0), (1.2 + a * 3, 1.2, 1.2 + b * 3))
    chain.box(wire, (0, -1.8, 0), (4, 2.6, 4))
    for i in range(3):
        a = i * 2 * PI / 3 + PI
        chain.rope(wire, [(0, -1.6, 0), (math.sin(a) * 5, -10, -math.cos(a) * 5), (math.sin(a) * 9, -17.4, -math.cos(a) * 9)], .7)
    ball = hang.part("ball", (0, -114, 0))
    ball.lathe(soil, (0, 0, 0), [(4, 6), (2, 8), (-2, 7.6), (-6, 5.6), (-9, 2.4)], n=8, caps="ud")
    for i in range(8):
        a = i * PI / 4
        p = [(math.sin(a) * r, y, -math.cos(a) * r) for y, r in ((2.4, 9), (-2, 8.6), (-6, 6.6), (-9.6, 2.4))]
        ball.rope(wire, p, .6)
    ball.lathe(wire, (0, 0, 0), [(3.4, 9.6), (1.8, 9.6)], n=8, inside=wire)
    ball.lathe(wire, (0, 0, 0), [(-3.6, 8.4), (-4.6, 8)], n=8)
    # Under the flowers something is awake.
    for s, n in SIDES:
        eye = ball.part("eye" + n, (s * 3, -1, -7.6), (0, s * -.3, 0))
        eye.box(hollow("#14060a"), (0, 0, .2), (4, 4, 1))
        eye.box(lit(BLOOD, .06, .5), (0, 0, -.3), (3, 2, 1), ink=printed(["...", ".k."], {"k": "#1a0408"}))
    maw = ball.part("maw", (0, -4.6, -6.4), (.35, 0, 0))
    maw.box(meat(), (0, 0, 0), (7, 2.4, 2))
    for x in (-2.6, -.9, .9, 2.6):
        maw.box(enamel(PAPER, 0), (x, -.4, -1.2), (1, 2.4, .8), foot=(.4, 1))
    tones = (ROSE, CREAM, SIGNAL, ROSE, CREAM, ROSE, SIGNAL)
    for i, tone in enumerate(tones):
        a = i * 2 * PI / 7 + .45
        f = ball.part("bloom%d" % i, (math.sin(a) * 7.4, 4.4 + (i % 2) * 1.6, -math.cos(a) * 7.4), (.75, -a, 0))
        f.box(lit(SAP, .02, .4), (0, 1, 0), (2, 1.6, 2))
        for k in range(5):
            f.part("p%d%d" % (i, k), (0, .4, 0), (1.05, k * 2 * PI / 5, 0)).sheet(blade(tone, SAP, lift=.38), (0, 3.6, 0), (5, 7))
    ball.box(leafy(LEAF, .8), (0, 5, 0), (13, 4, 13), top=(.8, .8))
    for i in range(3):
        ball.sheet(tuft(LEAF), (0, 8.4, 0), (17, 9), rot=(0, i * PI / 3 + .3, 0))
    for i in range(6):
        a = i * PI / 3 + .3
        v = ball.part("vine%d" % i, (math.sin(a) * 6.4, -5, -math.cos(a) * 6.4), (.45, -a, 0))
        v.rope(root, [(0, .6, 0), (0, -3, -.6), (0, -6, 0)], 1.1, .8)
        w = v.part("tip%d" % i, (0, -6, 0), (-.5, 0, 0))
        w.rope(root, [(0, 0, 0), (0, -3, .4), (0, -5.6, 0)], .9, .5)
    # Comes away as it is hurt.
    for i, (a, y) in enumerate(((.9, -4), (2.4, -1), (3.9, -5), (5.4, -2))):
        c = ball.part("clod%d" % i, (math.sin(a) * 8, y, -math.cos(a) * 8), (.2, -a, .3))
        c.box(soil, (0, 0, 0), (6, 6, 5), top=(.8, .8), foot=(.8, .8))
        c.box(leafy(LEAF, .85), (0, 2.8, -.4), (6, 2, 5.4))
    m.anchor("crown", chain, (0, -2, 0), 7)
    m.anchor("back", ball, (0, 0, 8.4), 10)
    m.anchor("side", ball, (8.6, 0, 0), 8)
    m.anchor("side", ball, (-8.6, 0, 0), 8)


# ---------------------------------------------------------------- what elites wear

# Each has up to three pieces, all made to the same size and fixed wherever a body has room for them: a crown that points
# up, a back that points +z, and a side that points -x. EliteMarks.java hangs them.
MARKS = {}


def mark(f):
    MARKS["mark_" + f.__name__] = lambda: built_mark(f)
    return f


def built_mark(f):
    m = sculpt.Model("mark_" + f.__name__, 1)
    f(m, *[m.part(n, (0, 24, 0)) for n in ("crown", "back", "side")])
    return m


@mark
def vampiric(m, crown, back, side):
    # Mistletoe, which lives off what it sits on, and the ticks that live off the mistletoe.
    twig, leaf, tick = limb(LEAF, .5), blade(ACID, LEAF), enamel(SIGNAL, .1)
    berry = lit(BLOOD, .04, .4)
    for a, h in ((.3, 6), (2.4, 7), (4.4, 5)):
        x, z = math.sin(a), math.cos(a)
        crown.rope(twig, [(x * .6, -.6, z * .6), (x * 2.2, h * .55, z * 2.2), (x * 2.6, h, z * 2.6)], .7, .5)
        for b, c, d in ((-1, -.2, .4), (1, .3, .2), (.1, -1.4, -.8)):
            crown.box(berry, (x * 2.6 + b, h + c, z * 2.6 + d), (1.6, 1.6, 1.6), rot=(b, a, d))
        for t in (-.7, .7):
            crown.sheet(leaf, (x * 3.2 + t * 3 * z, h + 1.6, z * 3.2 - t * 3 * x), (3, 6), rot=(.7, a + PI + t, 0))
    for p, at in ((back, ((-2.2, 2.2, .6, 4.4), (2, -2.2, .6, 3.4))), (side, ((-.6, 0, 0, 4),))):
        for x, y, z, w in at:
            turned = p is side
            p.box(tick, (x - turned * 1.2, y, z + (not turned) * 1.2), (3.4, w, w) if turned else (w, w, 3.4), rot=(0, 0, .4) if not turned else (.4, 0, 0))
            p.box(berry, (x - turned * 3, y, z + (not turned) * 3), (1, w - 1.6, w - 1.6) if turned else (w - 1.6, w - 1.6, 1), rot=(0, 0, .4) if not turned else (.4, 0, 0))
            for k in (-1, 1):
                for j in (-1, 0, 1):
                    q = [(0, k * w * .4, j * 1.2), (-.6, k * w * .85, j * 2), (.6, k * w * 1.05, j * 2.6)] if turned else [(k * w * .4, j * 1.2, 0), (k * w * .85, j * 2, .6), (k * w * 1.05, j * 2.6, -.6)]
                    p.rope(metal(PITCH), [(x + a, y + b, z + c) for a, b, c in q], .4)


@mark
def molten(m, crown, back, side):
    # Solar cells that never learnt to stop.
    cell, frame, hot = enamel(PITCH, .1), metal(), lit(SAP, .05, .4)
    for i, (x, h) in enumerate(((-2.6, 5), (0, 8), (2.6, 6))):
        crown.box(frame, (x, .4, 0), (2, 2, 2))
        for k in range(h // 2):
            crown.box(hot, (x + (k % 2 - .5) * .9, 1.8 + k * 2, 0), (2.2, 1.2, 1.4))
    back.box(frame, (0, 0, .6), (10, 10, 1))
    for x in (-1, 1):
        for y in (-1, 1):
            back.box(cell, (x * 2.4, y * 2.4, 1.3), (4, 4, 1), rot=(x * y * .10, x * .12, 0))
    back.box(hot, (0, 0, 1.4), (.9, 9, .9))
    back.box(hot, (0, 0, 1.4), (9, .9, .9))
    back.box(hot, (2.2, 2.6, 2), (3, 2.6, 2), top=(.7, .7))
    side.box(frame, (-.8, 0, 0), (2, 7, 5))
    for k in range(3):
        side.box(hot, (-1.8, 2.2 - k * 2.2, 0), (1, 1, 4))


@mark
def swift(m, crown, back, side):
    # Priority tape, wound on by somebody who was already running.
    tape, white = banded(HAZARD, PITCH, 3, "y", 1), banded(HAZARD, SIGNAL, 3, "y", 1)
    for p, at in ((crown, [(0, .6, 0)]), (back, [(-2, 3, .4), (2, 3, .4)]), (side, [(-.4, 2.6, 0)])):
        for i, (x, y, z) in enumerate(at):
            p.box(tape, (x, y, z), (4, 3, 3), rot=(0, 0, .3))
            for k, (dx, ln) in enumerate(((-1.4, 15), (1.2, 11))):
                p.sheet(tape if k == 0 else white, (x + dx, y - ln / 2, z + .5 + k * .8), (3, ln), rot=(.10, 0, dx * .10))
    # And the flags off a cycle courier, which show from the front.
    for s, n in SIDES:
        crown.rope(enamel(CREAM), [(s * 1.4, 1, 0), (s * 2.4, 7, 0), (s * 4, 12.4, .6)], .5)
        crown.box(lit(HAZARD, .02, .55), (s * 5.4, 10.6, .5), (5, 4, 1), rot=(0, 0, -s * .3), foot=(.55, 1))


@mark
def shielded(m, crown, back, side):
    # A cold frame over the soft parts, and glass insulators.
    frame, glass, cap = enamel(CREAM, .2), lit(MINT, .02, .25), enamel(TUB, .05)

    def pane(p, at, w, h, turned):
        r = (0, PI / 2, 0) if turned else (0, 0, 0)
        x, y, z = at
        for a, b, s, t in ((0, h / 2, w + 1, 1), (0, -h / 2, w + 1, 1), (w / 2, 0, 1, h), (-w / 2, 0, 1, h), (0, 0, 1, h)):
            p.box(frame, (x, y + b, z + a) if turned else (x + a, y + b, z), (s, t, 1.2), rot=r)

        def see(s, c, a, e):
            shine = (s.x + s.y) % 7 < 2
            keep = shine | (s.edge < 1) | ((s.x + s.y * 2).astype(int) % 5 == 0)
            return c, keep, keep & shine

        n = len(m.faces)
        p.sheet(glass, at, (w, h), rot=r)
        for f in m.faces[n:]:
            f.ink = see

    pane(back, (0, .6, 3), 9, 10, False)
    pane(side, (-2.8, .4, 0), 7, 8, True)
    for s in (-1, 1):
        back.box(metal(), (s * 3, 2, 1.4), (1, 1, 3.4))
        crown.box(cap, (s * 2.6, 1, 0), (4, 1.4, 4))
        crown.box(cap, (s * 2.6, 2.6, 0), (3, 1.6, 3))
        crown.box(cap, (s * 2.6, 4.2, 0), (4, 1.4, 4))
        crown.box(lit(MINT, .04, .5), (s * 2.6, 5.6, 0), (2, 2, 2))
    side.box(metal(), (-1.4, 0, 0), (2.8, 1, 1))


@mark
def splitting(m, crown, back, side):
    # Another one is on the way.
    bud, seam, green = limb(LEAF, .5), lit(ACID, .05, .4), blade(LEAF, ACID)

    def grow(p, at, s, way):
        # Fat at the foot, drawn to a point, and coming open down one side.
        d = {"u": (0, 1, 0), "s": (0, .5, .87), "w": (-.87, .5, 0)}[way]
        at = np.array(at, float)
        pts = [at + np.array(d) * s * k for k in (0, .55, 1.1, 1.7)]
        for a, b, r in ((0, 1, .62), (1, 2, .50), (2, 3, .24)):
            p.rope(bud, [pts[a], pts[b]], s * r, .8)
        off = np.array({"u": (0, 0, .34), "s": (0, .30, .1), "w": (-.1, .30, 0)}[way]) * s
        p.rope(seam, [pts[0] + off * 1.5, pts[1] + off * 1.35, pts[2] + off * .9], s * .20, .7)

    grow(crown, (-1.8, -.6, 0), 5, "u")
    grow(crown, (2.6, -.4, .6), 3.4, "u")
    grow(back, (-1.6, 2, -.2), 5.4, "s")
    grow(back, (2.4, -2.6, -.2), 4, "s")
    grow(side, (.4, 0, 0), 4.6, "w")
    for a in (0, 2.1, 4.2):
        crown.sheet(green, (math.sin(a) * 4.2, .8, math.cos(a) * 4.2), (3, 6), rot=(1.0, a + PI, 0))


@mark
def frigid(m, crown, back, side):
    # The cold end of a pump.
    ice, fin, pipe = lit(WATER, .02, .2), metal(STEEL), metal()
    for i, (x, z, h) in enumerate(((-2.8, 0, 4), (-.6, .8, 8), (1.4, -.8, 6), (3.2, .6, 4))):
        crown.box(ice, (x, h / 2 - .8, z), (2.2, h, 2.2), rot=(0, .6 + i, x * -.07), top=(.3, .3))
    for k in range(5):
        back.box(fin, (0, 4 - k * 1.9, 1), (9, 1, 2.6))
    for s in (-1, 1):
        back.box(pipe, (s * 3, .2, 1.8), (1.2, 10, 1.2))
    for i, (x, ln) in enumerate(((-3.8, 5), (-1.4, 8), (1.2, 6), (3.6, 7))):
        back.box(ice, (x, -3 - ln / 2, 1.4), (2, ln, 2), rot=(-.10, i, 0), foot=(.3, .3))
    side.box(fin, (-.8, 2.6, 0), (2, 1.4, 6))
    for i, (z, ln) in enumerate(((-2.2, 5), (.1, 8), (2.2, 4))):
        side.box(ice, (-1, 2.4 - ln / 2, z), (2, ln, 2), rot=(0, i, .1), foot=(.3, .3))


@mark
def phasing(m, crown, back, side):
    # Spores that have not decided where it is either.
    puff, stalk = lit(SPORE, .03, .35), limb(LILAC, 0)
    for x, z, h, s in ((-2.4, 0, 5, 3.4), (1.4, -.6, 8, 4.4), (3, 1.4, 4, 2.4)):
        crown.rope(stalk, [(x * .4, -.6, z * .4), (x * .7, h * .5, z), (x, h - s * .4, z)], .5)
        crown.box(puff, (x, h, z), (s, s, s), rot=(.5, h, .3), top=(.8, .8), foot=(.7, .7))
    for p, at in ((crown, ((-4, 9, 1, 1), (4.4, 10, -1, 1.4))), (back, ((-3, 3, 4, 3), (2.4, -1, 6, 2.2), (0, -4, 4, 1.4), (3.6, 4, 7, 1))), (side, ((-3.4, 2.4, 0, 2.6), (-5.4, -1, 1.4, 1.8), (-3.4, -3.4, -1, 1.2)))):
        for i, (x, y, z, s) in enumerate(at):
            p.box(puff, (x, y, z), (s, s, s), rot=(.6 + i, .8 * i, .4))


@mark
def brutal(m, crown, back, side):
    # Thorns, of the size it thinks it deserves.
    wood, point = limb(BARK, .5), enamel(PAPER, 0)

    def thorn(p, at, d, ln, w):
        a = [b + c * ln * .30 for b, c in zip(at, d)]
        z = [b + c * ln * .74 for b, c in zip(at, d)]
        p.rope(wood, [at, a, z], w, .6)
        p.rope(point, [z, [b + c * ln for b, c in zip(at, d)]], w * .55, .25)

    for x, z, h in ((-3, 0, 7), (0, -.6, 11), (3, .6, 6)):
        thorn(crown, (x * .7, -.8, z), (x * .10, 1, .25), h, 1.6)
    for x, y, h in ((-2.8, 3.4, 8), (2.6, 1.4, 10), (-1.2, -3.4, 7)):
        thorn(back, (x, y, -.6), (x * .06, .35, .9), h, 1.7)
    for y, z, h in ((2.2, -1.2, 8), (-2, 1.2, 6)):
        thorn(side, (.6, y, z), (-.9, .4, z * .12), h, 1.6)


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
    y, x = np.mgrid[0:256, 0:256]
    skin("vampiric", BLOOD[:5], 1 - crack / 3, (crack < 1.4) * .95 * (broad > .38))
    skin("molten", SAP[:5], 1 - crack / 2.4, (crack < 1.6) * (broad > .32))
    # Two threads of tape, going the same way.
    skin("swift", HAZARD, np.where((x + y) // 4 % 2, .05, .75), (((x + y * 2) % 48 < 4) & (broad > .3)) * .95)
    skin("shielded", MINT, .5 + grit * .4, ((x % 8 < 1) | (y % 8 < 1)) * .75)
    skin("splitting", ACID[:5], 1 - crack / 2.2, (crack < 1.1) * (broad > .42))
    rime = broad * .6 + fine * .3 + grit * .25
    skin("frigid", TUB, .35 + rime * .6, np.where(rime > .61, .85, np.where(grit > .82, .5, 0)))
    skin("phasing", SPORE, fine, np.where(broad * .7 + fine * .3 > .5, .7, .08))
    skin("brutal", BARK, .1 + grit * .7, np.where(broad * .6 + fine * .4 > .56, .85, 0))
    # Light through leaves.
    shade = wrapped(16, 7) * .6 + fine * .4
    skin("ward", SAP, .35 + shade * .5, np.where(shade > .55, .55, np.where(shade > .5, .25, 0)))


def write():
    for made in (MODELS, MARKS):
        for name in made:
            sculpt.export(made[name]())
    skins()
