"""The 8:15, floor 4. A tram that has been running the same line for so long that it has stopped being a machine: three cars that bend like
one animal, wheels on the ends of legs, solar leaves for a crest and a lifeguard for a jaw. Nobody has been let off since it was last on time,
and the seats have grown round them.

Drawn like the other bosses, at two texels to the unit and eight units to the block. A car stands on the floor with its middle over its own
origin and its front to -z. The three are far apart here, so as not to stand in one another's shade; the game puts them on the rails. It moves
parts by name, in client/render/Tram.java and TramProps.java, so rename a part here and there together.
"""
import math

import numpy as np

from . import bosses, sculpt
from .bosses import BARK, CAST, COPPER, FIRE, LEAF, PITH, RUST, STEEL, WHITE, enamel, flesh, glow, hide, metal
from .common import OAK, ramp, rgb
from .residents import MUSTARD, TWEED, WALNUT, check, frond, knit, velvet
from .stuff import dark, draw, lay, text, wood

PI = math.pi
MODELS = {}
COBALT = ramp("#081030", "#0f225c", "#173a92", "#2456c0", "#4080e0", "#7cb0f2", "#c0dcfa")
IVORY = ramp("#2e2a20", "#5a5340", "#8e8465", "#c2b78c", "#e6dcb0", "#fbf5d8")
GOLD = ramp("#2c1606", "#5f340a", "#9a5e12", "#d08e22", "#f0bb48", "#ffe28c")
CELL = ramp("#070916", "#0f1430", "#1a2350", "#2a3a78", "#4a62a8", "#8aa8dc")
MAW = ramp("#1c040e", "#430a1c", "#7a1428", "#b32636", "#dc4c4a", "#f48468", "#ffc4a0")
SKIN = ramp("#1d2b2a", "#38504a", "#5f7d6e", "#8ea890", "#bccdae", "#e4ecd0")
INSIDE = ramp("#5a2a08", "#a85a10", "#e09428", "#f8c458", "#ffe490", "#fff8d0")
SIGN = ramp("#7a2a02", "#d05a06", "#ff9a1c", "#ffd060", "#fff4c0")
STOP = ramp("#3a0408", "#8c0a10", "#e0241c", "#ff6040", "#ffc0a0")
MOQUETTE = velvet(ramp("#101f38", "#1c3a5c", "#2f5c80", "#4c86a0", "#80b4b8"), ramp("#6a1a1a", "#b03424", "#e8643c", "#ffa060"), GOLD, 3.4, .9)


def model(f):
    bosses.model(f)
    MODELS[f.__name__] = bosses.MODELS.pop(f.__name__)
    return f


def ramp_pick(r, v):
    return sculpt.ramp_pick(r, np.asarray(v, float))


def cells(r=CELL, vein=LEAF):
    """A solar panel that is a leaf: cells between the veins, silver threads across them, and a green edge that is still growing."""
    def f(s):
        u, t = np.abs(s.x - s.w / 2), s.y
        slant = t + u * .7
        v = .42 + (s.noise(4, 4) - .5) * .3 + .14 * ((np.floor(slant / 2.5) + np.floor(u / 2.5)) % 2) - (1 - s.ao) * .25
        c = ramp_pick(r, v)
        c = lay(c, (slant % 2.5) < .5, ramp_pick(r, v + .30))
        c = lay(c, (u % 2.5) < .5, ramp_pick(r, v - .24))
        c = lay(c, (u < .6) | ((slant % 5) < .5), ramp_pick(vein, .66 + (s.noise(3, 6) - .5) * .3))
        return lay(c, s.edge < 1, ramp_pick(vein, .5 + (s.speck(.5, 3) - .5) * .4))
    return draw(f)


def bellows(r=MAW):
    """What the concertina between two cars is made of now."""
    def f(s):
        v = s.shade(.3) + .08 + (s.noise(3, 5) - .5) * .3 + (s.grain(8, 1) - .5) * .25
        c = ramp_pick(r, v)
        k = s.cracks(5, 4)
        c = lay(c, k < .07, ramp_pick(r, v - .2))
        return lay(c, s.speck(.5, 8) > .965, ramp_pick(r, v + .4))
    return draw(f)


def livery(r=COBALT, chip=.45):
    """Paint, with rows of rivets, and here and there it has healed instead of being mended."""
    base = enamel(r, chip)

    def f(s):
        c, a, e = base.draw(s)
        scar = s.cracks(9, 12)
        on = (scar < .05) & (s.noise(8, 13) > .56)
        c = lay(c, on, ramp_pick(MAW, .55 + (s.speck(.5, 5) - .5) * .4))
        c = lay(c, (s.edge > 1) & (s.edge < 1.6) & ((s.x % 3) < .5), ramp_pick(r, .78))
        return c, a, e
    return draw(f)


BLUE, CREAMY, TRIM, IRON_, STEELY = livery(), enamel(IVORY, .5), metal(GOLD, .12, 1.2, .1), metal(CAST, .3), metal(STEEL, .15, 1.2, .14)
MEAT, WET, FACE = bellows(), flesh(MAW, .14, .06), hide(SKIN, .2, long=4, bright=.12)
SHINE, EYE, TEETH = glow(INSIDE, .012, .5), glow(ramp("#d8f4c0", "#f8ffe8"), 0, .5), metal(STEEL, .1, 1.3)
GREEN = hide(LEAF, .5, bright=.05)

# How a car is laid out: half the width, where the body begins and ends, where the windows are.
HALF, LOW, SILL, HEAD, ROOF = 14., 6.5, 15.5, 26.5, 30.
REAR = 22.


# ---------------------------------------------------------------- those on board

def coat(i):
    return (check(TWEED, WALNUT), knit(ramp("#3a1420", "#6c2436", "#a43e50", "#d46c70", "#f0a898"), IVORY), velvet(ramp("#10231c", "#1c4434", "#30684c", "#54946c", "#94c49c")), check(MUSTARD, RUST),
            knit(ramp("#222a40", "#3a4a6c", "#5a7098", "#8aa0c0", "#c4d0e0")), velvet(ramp("#141018", "#2a2230", "#443a4c", "#66586c")))[i % 6]


def passenger(p, n, kind):
    """From the waist up, facing -z, and as wide as a window. Each has been given time to settle."""
    b = p.part("pax" + n, (0, 0, 0))
    b.box(coat(kind), (0, 1.6, 0), (6.4, 5.4, 3.6), top=(.86, .9))
    # The seat comes some of the way up with them.
    for s in (-1, 1):
        b.rope(MEAT, [(s * 3.2, -1.6, -1.2), (s * 2.6, 1.4, -2), (s * 1, 3.4, -1.9)], .55, .6)
    h = b.part("nod" + n, (0, 4.2, -.2))
    h.box(FACE, (0, 2.4, -.4), (4.2, 4.8, 4), top=(.92, .92))
    k = kind % 6
    if k != 3:
        for s in (-1, 1):
            h.box(dark("#0c1412"), (s * 1.05, 2.9, -2.5), (1.5, 1.5, .3), skip="s")
            h.box(EYE, (s * 1.05, 2.9, -2.7), (.6, .6, .2), skip="s")
        h.box(dark("#1c060a"), (0, .9, -2.5), (1.6, (.5, 1.4, .5, 1, 2, .8)[k], .3), skip="s")
    if k == 0:
        # A bowler, brushed every morning.
        h.box(velvet(ramp("#0c0b0e", "#1c1a20", "#322e38", "#544e5c")), (0, 6, -.2), (4.2, 2.6, 4), top=(.8, .8))
        h.box(velvet(ramp("#0c0b0e", "#1c1a20", "#322e38", "#544e5c")), (0, 4.8, -.3), (6.2, .6, 6))
        h.box(hide(WHITE, 0, long=2), (0, 1.6, -2.7), (3, .7, .6))
    elif k == 1:
        # Had her hair done for it, and it took.
        for i in range(5):
            h.box(frond(LEAF, PITH, False), ((i - 2) * 1.2, 5.6 - abs(i - 2) * .7, -.6 + (i % 2) * 1.2), (2.6, 5.6, 0), rot=(.12, i, (i - 2) * -.42), skip="sweud", axis=1)
        h.box(GREEN, (0, 5, .2), (4.6, 1.8, 4.4))
    elif k == 2:
        # Asleep on their feet, which is allowed.
        h.box(hide(BARK, .2), (0, 5, .2), (4.6, 1.6, 4.4), top=(.8, .8))
        h.box(FACE, (0, 3, -2.75), (3.6, .9, .4), skip="s")
    elif k == 3:
        # Is only reading this until there is something better.
        news = h.part("news" + n, (0, 1.6, -3.2), (-.10, 0, 0))
        news.box(draw(lambda s: ramp_pick(IVORY, .74 - .4 * (((s.y % 1.5) < .5) & (s.speck((1, 1, 1), 4) > .25)) + (s.noise(3) - .5) * .1)), (0, .6, 0), (6.4, 5.6, .3), ink=text("LATE", (2, 1), "n", "#201a14"))
        for s in (-1, 1):
            news.box(EYE, (s * 1, 1.4, -.25), (.9, .7, .2), skip="s")
            news.box(FACE, (s * 3.2, -.8, -.2), (1, 1.6, .8))
        h.box(hide(TWEED, 0), (0, 5.2, 0), (4.8, 1.4, 5), top=(.8, .8))
    elif k == 4:
        # Six and three quarters, travelling alone, pressed to the glass.
        h.box(knit(ramp("#5a1410", "#a42c1c", "#e05830", "#ffa060"), IVORY, 1.6), (0, 5.2, 0), (4.6, 2, 4.4), top=(.8, .8))
        h.box(hide(WHITE, 0, long=1, bright=.2), (0, 6.6, 0), (1.6, 1.4, 1.6))
    else:
        # It is not certain that this one got on as a person.
        h.box(GREEN, (0, 3.4, .1), (4.7, 3.4, 4.3), top=(.8, .8))
        for i in range(3):
            h.box(hide(ramp("#6a1c10", "#c04420", "#f08030", "#ffd070"), 0, bright=.1), ((i - 1) * 1.5, 5.8 + i % 2, i % 2 - .4), (1.8, .8, 1.8), top=(.6, .6))
            h.box(hide(PITH, 0), ((i - 1) * 1.5, 4.9 + i % 2, i % 2 - .4), (.5, 1.4, .5))
    # Arms, folded away until there is something to hold them up for.
    a = b.part("wave" + n, (0, 3.2, .2))
    for s in (-1, 1):
        a.box(coat(kind), (s * 3.3, 2.2, 0), (1.5, 5.4, 1.7), rot=(0, 0, s * -.16))
        a.box(FACE, (s * 4, 5.8, 0), (1.5, 2.2, 1.1), rot=(0, 0, s * -.16), top=(1.2, 1))
    return b


# ---------------------------------------------------------------- the car

def leg(p, n, s, z, low):
    """Hip, shin and wheel. The wheel is the only part that was ever oiled."""
    a = p.part("hip" + n, (s * 8.6, 6.8, z))
    a.box(WET, (0, -.4, 0), (4.4, 4.4, 5.2), top=(1.1, 1.2), foot=(.8, .8))
    a.box(IRON_, (s * 1.8, -.8, 0), (1.2, 2.4, 3.4))
    for k in (-1, 1):
        a.rope(MEAT, [(s * 1.4, 1.6, k * 2.2), (s * 2.4, -1, k * 2), (s * 1.8, -3.6, k * .8)], .6, .8)
    w = a.part("wheel" + n, (s * .6, -3.6, 0))
    w.lathe(STEELY, (0, 0, 0), [(1.1, 3.1), (-1.1, 3.1)], n=10, caps="ud", rot=(0, 0, PI / 2))
    w.lathe(IRON_, (-s * 1.3, 0, 0), [(.3, 3.7), (-.3, 3.7)], n=10, caps="ud", rot=(0, 0, PI / 2))
    for k in range(3):
        w.box(TRIM, (s * 1.3, 0, 0), (.5, 5, .9), rot=(k * PI / 3, 0, 0))
    w.box(MEAT, (s * 1.5, 0, 0), (.8, 1.6, 1.6))


def side(p, c, s, z0, plan):
    """One wall, from front to back. plan is the widths of what is in it, windows as W, the door as D and post between."""
    n, z, k, x = "R" if s < 0 else "L", z0, 0, s * (HALF - .7)
    end = z0 + sum(w for _, w in plan)
    mid, long = (z0 + end) / 2, end - z0
    for what, w in plan:
        at = z + w / 2
        if what == "P":
            p.box(CREAMY, (x, (SILL + HEAD) / 2, at), (1.5, HEAD - SILL, w))
            p.box(TRIM, (x + s * .85, (SILL + HEAD) / 2, at), (.4, HEAD - SILL, .8))
        elif what == "D":
            d = p.part("door%d%s" % (c, n), (x, LOW - 1.4, at))
            d.box(BLUE, (0, 4.6, 0), (1.2, 9.2, w - .2))
            d.box(TRIM, (0, 9.6, 0), (1.5, .8, w - .2))
            d.box(SHINE, (0, 14.6, 0), (.5, 9, w - 1))
            for e in (-1, 0, 1):
                d.box(TRIM, (0, 14.6, e * (w / 2 - .5)), (1.3, 9.6, .8 if e else 1.2))
            d.box(CREAMY, (0, 20.2, 0), (1.3, 2.4, w - .2))
            # Behind it, what the doors are being minded for.
            p.box(WET, (x - s * 3, (LOW + HEAD) / 2, at), (.6, HEAD - LOW, w), skip="ew"[s > 0])
            for i in range(4):
                p.box(TEETH, (x - s * 1.6, LOW - .4 + 2, at - w / 2 + w * (i + .5) / 4), (1.1, 3.4 - i % 2, 1.3), top=(.3, .3))
                p.box(TEETH, (x - s * 1.6, HEAD - 1.4, at - w / 2 + w * (i + .5) / 4), (1.1, 3.4 - i % 2, 1.3), foot=(.3, .3))
        else:
            # Lit from behind whoever is in it.
            p.box(SHINE, (x - s * 5.6, (SILL + HEAD) / 2, at), (.4, HEAD - SILL, w), skip="ew"[s > 0] + "nsud")
            p.box(MOQUETTE, (x - s * 3.6, SILL - .6, at), (4, 1.6, w))
            seat = p.part("sit%d%s%d" % (c, n, k), (x - s * 3.0, SILL + .6, at), (0, s * -PI / 2, 0))
            passenger(seat, "%d%s%d" % (c, n, k), c * 5 + k + (3 if s > 0 else 0))
            k += 1
        if what != "D":
            p.box(BLUE, (x, (LOW + SILL) / 2 - .3, at), (1.8, SILL - LOW - .6, w + .02), axis=2)
        z += w
    # Waist rail and letterboard run the whole way over the door as well.
    p.box(CREAMY, (x, (HEAD + ROOF) / 2, mid), (1.9, ROOF - HEAD, long), axis=2, ink=text(("THE LINE", "PLEASE HOLD ON", "NO STANDING")[c], (int(long) - (18, 30, 24)[c], 1), "we"[s > 0], "#14285e"))
    p.box(TRIM, (x + s * .3, HEAD, mid), (2, .7, long), axis=2)
    for what, w in plan:
        if what != "D":
            p.box(TRIM, (x + s * .3, SILL - .4, z0 + w / 2), (2, .9, w), axis=2)
            p.box(TRIM, (x + s * .3, LOW + 2, z0 + w / 2), (1.7, .6, w), axis=2)
        z0 += w


def tube(p, z, dead=False):
    """An open end, where the next one used to be joined on."""
    s = 1 if z > 0 else -1
    for x in (-1, 1):
        p.box(BLUE, (x * 10, (LOW + ROOF) / 2 - .6, z), (8, ROOF - LOW, 1.6), axis=1)
        p.box(TRIM, (x * 6.2, 17, z + s * .6), (1, 19, 1.4))
        for i in range(4):
            p.rope(MEAT, [(x * 6, 9 + i * 5, z), (x * (4.6 + i % 2), 9.6 + i * 5, z + s * 1.4), (x * (2.6 + i % 2), 8 + i * 5.4, z + s * 1.8)], 1, .5)
    p.box(BLUE, (0, ROOF - 2, z), (13, 4.4, 1.6))
    p.box(BLUE, (0, LOW + .4, z), (13, 2.6, 1.6))
    p.box(WET, (0, 17, z - s * 1.4), (12.6, 19, .6), skip="n" if s > 0 else "s")
    p.box(SHINE, (0, 17, z - s * .9), (5, 8, .3), skip="n" if s > 0 else "s", top=(.5, 1), foot=(.6, 1))


def crest(p, c, z):
    """Pairs of leaves along its back that turn to the light, and up when it is upset."""
    for j, at in enumerate(z):
        for s, n in ((-1, "R"), (1, "L")):
            q = p.part("fin%d%d%s" % (c, j, n), (s * 1.6, ROOF + 3.2, at + 4), (0, 0, 0))
            big = 1 - .1 * (j % 2)
            # Lying along the roof, towards the back: hinged at its front edge.
            q.box(cells(), (s * 5.2, .3, 5.4 * big), (10.4, .7, 11 * big), top=(.98, .98), axis=2)
            q.box(cells(), (s * 5.2, .3, 12.4 * big), (8, .6, 4), axis=2)
            q.box(GREEN, (s * 5.2, -.3, 6 * big), (1.1, .9, 14 * big), axis=2)
            q.box(IRON_, (s * 5.2, -.2, .2), (8, 1.4, 1.2))


def car(m, c):
    front = c == 0
    p = m.part("car%d" % c, (c * 100, 0, 0))
    z0 = -13.5 if front else -REAR
    long = REAR - z0
    mid = (REAR + z0) / 2
    # Floor, belly, roof.
    p.box(IRON_, (0, LOW, mid), (25, 1.4, long), axis=2)
    p.box(WET, (0, LOW - 1.4, mid), (17, 2.2, long - 2), axis=2, foot=(.8, .94))
    for i in range(int(long / 6)):
        p.box(MEAT, (0, LOW - 2.4, z0 + 4 + i * 6), (15.4, 2, 3), foot=(.7, .6), axis=0)
    for s in (-1, 1):
        p.rope(hide(LEAF, 0, bright=.05), [(s * 3.6, LOW - 3, z0 + 2), (s * 5.4, LOW - 4, mid - 6), (s * 3, LOW - 3.6, mid + 6), (s * 4.4, LOW - 3, REAR - 2)], .8)
    p.box(CREAMY, (0, ROOF + .6, mid), (26.4, 1.6, long), top=(.9, 1), axis=2)
    p.box(BLUE, (0, ROOF + 2, mid), (20, 1.6, long - 1), top=(.86, 1), axis=2)
    p.box(SHINE, (0, HEAD - .2, mid), (6, .4, long - 4), skip="unswe")
    W, D, P = ("W", 7.1), ("D", 8.2), ("P", 1.2)
    plan = [("P", 1.3), W, P, D, P, W, P, W, ("P", 1.1)] if front else [("P", 1.3), W, P, W, P, D, P, W, P, W, ("P", 1.3)]
    for s in (-1, 1):
        side(p, c, s, z0, plan)
        for i, z in enumerate((-9, 3, 15) if front else (-15, 0, 15)):
            leg(p, "%d%d%s" % (c, i, "R" if s < 0 else "L"), s, z, LOW)
    crest(p, c, (-8, 6) if front else (-20, -7, 6))
    tube(p, REAR)
    if not front:
        tube(p, -REAR)
    if c == 2:
        for s in (-1, 1):
            p.lathe(TRIM, (s * 9.6, 12, REAR + 1), [(.8, 2.8), (-.6, 2.8)], n=8, caps="u", rot=(PI / 2, 0, 0))
            p.lathe(glow(STOP, .04, .5), (s * 9.6, 12, REAR + 1.6), [(.8, 2), (-.6, 2)], n=8, caps="u", rot=(PI / 2, 0, 0))
        # The rope that used to work the other pole.
        t = p.part("tail", (0, 13, REAR + 1))
        t.rope(MEAT, [(0, 0, 0), (0, 1, 5), (0, -1, 10), (0, .4, 15), (0, 3, 19)], 2, .4)
        t.box(IRON_, (0, 4, 20), (3, 5, 2.4), top=(.6, .6))
    return p


def mirror(p, n, s):
    """A long bent arm with a mirror on it, and an eye in the mirror. There is nothing in front of the mirror."""
    a = p.part("horn" + n, (s * 11, 27.6, -17.4))
    a.rope(IRON_, [(0, 0, 0), (s * 3.6, 4.6, -1.6), (s * 7, 5.4, -5), (s * 8.4, 3.6, -8.6)], .8, .7)
    a.rope(MEAT, [(0, -1.4, 0), (s * 2.6, 2.4, -.6), (s * 3.6, 4.4, -1.8)], .9, .5)
    g = a.part("glass" + n, (s * 8.4, 3.2, -8.8))
    g.box(TRIM, (0, -3.6, 0), (6.4, 8.6, 1.4), top=(.9, 1), foot=(.7, 1))
    g.box(dark("#0b1420"), (0, -3.6, -.8), (5.2, 7.2, .3), skip="s", top=(.9, 1), foot=(.7, 1))
    e = g.part("look" + n, (0, -3.4, -1.1))
    e.box(glow(ramp("#d8ccb0", "#fff8e0"), .01, .5), (0, 0, 0), (4.2, 2.8, .3), skip="s", top=(.6, 1), foot=(.6, 1))
    e.box(glow(ramp("#a81c10", "#f05028"), 0, .5), (0, 0, -.25), (1.8, 2.4, .2), skip="s")
    e.box(dark("#050308"), (0, 0, -.4), (.8, 1.6, .2), skip="s")


def nose(p):
    """The front of the front."""
    # Drawn in a little at the sides, as they are, and most of it is mouth.
    for s in (-1, 1):
        p.box(BLUE, (s * 11.6, 11, -17), (4, 9, 8), rot=(0, s * .16, 0), axis=1)
        p.box(TRIM, (s * 12.2, SILL - .3, -17), (4, 1, 8.4), rot=(0, s * .16, 0))
        p.box(CREAMY, (s * 12, 21, -14.2), (3, 11, 1.8))
        p.box(CREAMY, (s * 10.6, 21, -20.4), (1.8, 11, 1.8), rot=(0, s * .3, 0))
        p.box(glow(INSIDE, .008, .25), (s * 11.4, 21, -17.4), (.4, 10, 5), rot=(0, s * .16, 0))
    p.box(BLUE, (0, 13.8, -20.4), (21, 4.4, 2.4))
    p.box(TRIM, (0, 11.4, -21), (23.4, 1.6, 2.4))
    p.box(TRIM, (0, 16.2, -21), (22, .9, 2))
    p.box(CREAMY, (0, 26.9, -20.6), (21.6, 1.2, 2.2))
    p.box(CREAMY, (0, 21, -20.8), (1.4, 10, 1.6))
    # Somebody is still driving, in the sense of being in the seat.
    p.box(glow(INSIDE, .01, .15), (0, 21, -14.6), (21, 11, .4), skip="s")
    d = p.part("driver", (-4.4, 15, -17.4))
    d.box(coat(5), (0, 2, 0), (8, 5, 3.6), top=(.8, .9))
    d.box(GREEN, (0, 6.4, -.2), (4.8, 5, 4.2), top=(.9, .9))
    for s in (-1, 1):
        d.box(EYE, (s * 1.1, 6.4, -2.4), (.9, .9, .3), skip="s")
        d.box(TRIM, (s * 3, 4.4, -.4), (1.6, .8, 2.6))
        d.rope(hide(LEAF, 0, bright=.1), [(s * 1.6, 4.8, -1.8), (s * 3.4, 2, -2.6), (s * 2.6, -.4, -2.8)], .5, .6)
    d.box(coat(5), (0, 9.4, -.2), (6, 1.8, 5.4), top=(1.15, 1.1))
    d.box(dark("#101014"), (0, 8.4, -3.2), (4.6, .5, 1.8))
    d.box(TRIM, (0, 9.4, -3), (1.6, 1.4, .4))
    # Where it says it is going.
    p.box(BLUE, (0, 31, -18.4), (22, 7, 6), top=(.92, .8), axis=0)
    p.box(TRIM, (0, 31, -21.4), (20.6, 6, .5))
    p.box(dark("#0a0806"), (0, 31, -21.7), (19.4, 4.8, .3), skip="s")
    for word in ("8:15", "LATE", "SORRY", "YOU", "ALL CHANGE"):
        q = p.part("sign" + word[0], (0, 31, -21.95))
        q.box(glow(ramp("#0a0806", "#0a0806"), 0, .5), (0, 0, 0), (19.4, 4.8, .1), skip="swe", ink=signal(word))
    # The lamp, and the lids it has grown for it.
    e = p.part("lamp", (0, 15, -21.6))
    e.lathe(TRIM, (0, 0, 0), [(1.6, 4.6), (.8, 5.6), (-1.2, 5.6)], n=12, caps="", rot=(-PI / 2, 0, 0))
    for word, r in (("calm", ramp("#f8c050", "#ffe898", "#fffbe0")), ("cross", ramp("#c01810", "#ff4a24", "#ffb080"))):
        g = e.part(word, (0, 0, 0))
        g.lathe(glow(r, .12, .5), (0, 0, 0), [(2.6, 1.6), (1.8, 4), (.8, 4.7)], n=12, caps="u", rot=(-PI / 2, 0, 0))
    out = e.part("out", (0, 0, 0))
    out.lathe(dark("#23262a"), (0, 0, 0), [(2.6, 1.6), (1.8, 4), (.8, 4.7)], n=12, caps="u", rot=(-PI / 2, 0, 0))
    for n, s in (("U", 1), ("D", -1)):
        l = e.part("lid" + n, (0, 0, -.6))
        l.box(MEAT, (0, s * 3.4, -1.4), (10.4, 5, 2.4), top=(.7, 1) if s > 0 else (1, 1), foot=(1, 1) if s > 0 else (.7, 1), axis=0)
        for i in range(5):
            l.box(TRIM, ((i - 2) * 1.9, s * 1, -2.8), (.6, 2, .5), rot=(0, 0, s * (i - 2) * -.1))
    for s in (-1, 1):
        p.lathe(TRIM, (s * 8.2, 13.8, -21.6), [(1, 1.9), (-1, 1.9)], n=8, caps="", rot=(-PI / 2, 0, 0))
        p.lathe(glow(INSIDE, .03, .6), (s * 8.2, 13.8, -21.8), [(.7, 1.5), (-1, 1.5)], n=8, caps="u", rot=(-PI / 2, 0, 0))
    # The mouth, which the lifeguard shuts.
    p.box(WET, (0, 7.4, -13.8), (20, 9, .8), skip="s")
    p.box(glow(FIRE, .03, .2), (0, 7.6, -14.4), (7, 5, .4), skip="s", top=(.7, 1), foot=(.6, 1))
    p.box(WET, (0, 11, -17.6), (20, 1, 7), skip="u")
    for s in (-1, 1):
        p.box(WET, (s * 9.4, 7.2, -17.4), (1, 8, 7), axis=1)
    for i in range(8):
        # Ticket punches.
        p.box(TEETH, ((i - 3.5) * 2.7, 9.6 - i % 2 * .5, -21.4), (1.9, 4 + i % 2, 1.6), foot=(.35, .5))
    for i in range(4):
        # Hold on.
        t = p.part("strap%d" % i, ((i - 1.5) * 4, 10.6, -17.6 + i % 2 * 1.4))
        t.box(hide(BARK, 0), (0, -1.6, 0), (.9, 3.4, .5))
        t.lathe(metal(IVORY, 0, 1.2), (0, -4, 0), [(.4, 1.6), (-.4, 1.6)], n=6, caps="ud", rot=(PI / 2, 0, 0))
    j = p.part("jaw", (0, 5.4, -14))
    j.box(WET, (0, -.6, -5.4), (20.6, 2, 11), axis=2)
    j.box(MEAT, (0, .9, -5), (10, 1.8, 10), top=(.6, .9), axis=2)
    for i in range(9):
        j.box(TRIM if i % 2 else STEELY, ((i - 4) * 2.7, -1.6, -8.4), (1.2, 1.2, 15), rot=(.05, 0, 0), axis=2)
    j.box(IRON_, (0, -1.6, -11), (25.4, 1.6, 2))
    j.box(enamel(ramp("#4a0a08", "#8c1810", "#cc3420", "#f06a44"), .5), (0, -.9, -15.6), (26, 3.2, 1.8), axis=0)
    for i in range(9):
        j.box(TEETH, ((i - 4) * 2.7, 1.8 + i % 2 * .5, -15.8), (1.7, 4.4 + i % 2, 1.4), top=(.3, .5), rot=(-.12, 0, 0))
    for s in (-1, 1):
        j.rope(IRON_, [(s * 12, -1, -14), (s * 12.6, 3, -9), (s * 12, 6.4, -4)], .6)


FONT = {"8": ["###", "#.#", "###", "#.#", "###"], "1": [".#.", "##.", ".#.", ".#.", "###"], "5": ["###", "#..", "###", "..#", "###"], ":": [".", "#", ".", "#", "."],
        "L": ["#..", "#..", "#..", "#..", "###"], "A": ["###", "#.#", "###", "#.#", "#.#"], "T": ["###", ".#.", ".#.", ".#.", ".#."], "E": ["###", "#..", "##.", "#..", "###"],
        "S": ["###", "#..", "###", "..#", "###"], "O": ["###", "#.#", "#.#", "#.#", "###"], "R": ["##.", "#.#", "##.", "#.#", "#.#"], "Y": ["#.#", "#.#", ".#.", ".#.", ".#."],
        "U": ["#.#", "#.#", "#.#", "#.#", "###"], "C": ["###", "#..", "#..", "#..", "###"], "H": ["#.#", "#.#", "###", "#.#", "#.#"], "N": ["#..#", "##.#", "#.##", "#..#", "#..#"],
        "G": ["###", "#..", "#.#", "#.#", "###"], " ": [".", ".", ".", ".", "."]}


def signal(word):
    """Lamps behind holes in a tin plate. Everything between them is unlit."""
    def ink(s, c, a, e):
        if s.name != "n":
            return c, a, np.zeros(a.shape, bool)
        c[:] = rgb("#0a0806")
        on = np.zeros(a.shape, bool)
        # Short words are set twice the size.
        k = 1 if len(word) > 5 else 2 if len(word) > 4 else 2
        wide = sum(len(FONT[ch][0]) + 1 for ch in word) - 1
        if wide * k > a.shape[1]:
            k = 1
        x, y = (a.shape[1] - wide * k) // 2, (a.shape[0] - 5 * k) // 2
        for ch in word:
            g = FONT[ch]
            for j in range(5):
                for i in range(len(g[0])):
                    if g[j][i] == "#":
                        on[max(0, y + j * k):y + (j + 1) * k, x + i * k:x + (i + 1) * k] = True
            x += (len(g[0]) + 1) * k
        c[on] = rgb("#ffb428")
        return c, a, on
    return ink


@model
def tram(m):
    m.fire = (255, 180, 80)
    for c in range(3):
        p = car(m, c)
        if c == 0:
            nose(p)
            mirror(p, "R", -1)
            mirror(p, "L", 1)
            # What it drinks from the wire with. It folds like the front leg of something patient.
            a = p.part("poleA", (0, ROOF + 3, 18), (0, 0, 0))
            a.box(IRON_, (0, .4, 0), (9, 2, 4))
            for s in (-1, 1):
                a.rope(metal(COPPER, .1, 1.2), [(s * 3.4, .6, 0), (s * 2.6, 13, 0)], .8, .8)
            a.rope(MEAT, [(0, 0, .8), (0, 5, 1.6), (0, 10, .6)], 1.3, .4)
            b = a.part("poleB", (0, 13, 0))
            for s in (-1, 1):
                b.rope(metal(COPPER, .1, 1.2), [(s * 2.6, 0, 0), (s * 1, 13, 0)], .7, .8)
            b.box(IRON_, (0, 0, 0), (7, 1.6, 1.6))
            h = b.part("bow", (0, 13, 0))
            h.box(TRIM, (0, .4, 0), (15, 1.2, 1.4))
            for s in (-1, 1):
                h.box(TRIM, (s * 8, -.4, 0), (2.6, 1, 1.2), rot=(0, 0, s * -.6))
            h.part("spark", (0, 1.6, 0)).box(glow(ramp("#5aa0ff", "#c8ecff", "#ffffff"), .05, .5), (0, 0, 0), (3, 2.4, 2), top=(.3, .3))
    # Ribs of the concertina: the game strings them between one car and the next.
    for i in range(10):
        r = m.part("rib%d" % i, (300, 30 + i * 60, 0))
        k = 1 - .07 * (i % 2)
        r.lathe(MEAT, (0, 17, 0), [(1.4, 10.4 * k), (0, 12.8 * k), (-1.4, 10.4 * k)], n=8, caps="ud", rot=(PI / 2, 0, 0), sz=1)
        if i % 2 == 0:
            r.lathe(TRIM, (0, 17, 0), [(.5, 13.2), (-.5, 13.2)], n=8, caps="ud", rot=(PI / 2, 0, 0))
        r.box(GREEN, (0, 28, 0), (4, 3, 2.6), top=(.6, .6))


# ---------------------------------------------------------------- the line

def tunnel():
    """Looking down a hole that is lit a long way in."""
    def f(s):
        x, y = s.x - s.w / 2, s.y - s.h / 2
        d = np.maximum(np.maximum(np.abs(x), np.abs(y)), (np.abs(x) + np.abs(y)) * .72) / (s.w / 2)
        ring = np.floor(d * 7)
        c = ramp_pick(ramp("#000000", "#040406", "#0a0a10", "#15131a", "#241d22", "#3a2c2a"), d * .95 + .06 * (ring % 2) + (s.speck(.5, 3) - .5) * .08)
        t = np.arctan2(y, x)
        lamp = (np.abs((t / (PI / 4) + .5) % 1 - .5) < .10) & (ring % 2 == 1) & (d > .2) & (d < .95)
        c = lay(c, lamp, ramp_pick(INSIDE, .35 + .5 * d))
        c = lay(c, d < .10, rgb("#ffe490"))
        return c, d < 1, lamp | (d < .10)
    return draw(f, flat=True)


@model
def tram_props(m):
    # A length of track, coming up through whatever was there before.
    r = m.part("rail", (0, 0, 0))
    for s in (-1, 1):
        r.box(metal(STEEL, .05, 1.3, .3), (s * 8.4, 1.5, 0), (1.5, 1.4, 13), axis=2)
        r.box(IRON_, (s * 8.4, .5, 0), (3, 1, 13), axis=2)
        for z in (-3, 3):
            r.box(metal(CAST, .5), (s * 6.8, .9, z), (1, 1.2, 1.4))
    for z in (-3.2, 3.2):
        r.box(hide(ramp("#2c2618", "#574c34", "#8a7b56", "#bcae80", "#e4dab0"), .4, long=6), (0, 0, z), (24, 1.6, 2.6), top=(.94, .7), axis=0)
    # The edge of the hole. Please stand behind it.
    e = m.part("edge", (70, 0, 0))
    e.box(enamel(ramp("#3a2a04", "#7a5a08", "#c09010", "#f0c020", "#ffe468"), .6), (0, 1, 0), (10, 2, 3.4), axis=0)
    e.box(metal(CAST, .3), (0, .4, 3), (10.6, 2.4, 2.6), axis=0)
    for x in (-3, 0, 3):
        e.box(enamel(IVORY, .5), (x, .8, -2.6), (2.6, 1.6, 2), axis=1)
    e.rope(MEAT, [(-4, 1, 3), (-1, 2.6, 4), (2, 1.4, 5), (4, -1, 4.4)], .9, .5)
    # Down there.
    h = m.part("hole", (140, 0, 0))
    h.box(tunnel(), (0, 0, 0), (50, .1, 50), skip="dnswe")
    # Property that has been left on the seats, and is being returned.
    b = m.part("case0", (210, 0, 0))
    b.box(velvet(ramp("#2a0f0c", "#5a2018", "#8c3a26", "#bc6440")), (0, 7, 0), (20, 14, 8))
    for x in (-6, 6):
        b.box(hide(BARK, 0, bright=.1), (x, 7, 0), (2, 14.6, 8.6))
        b.box(TRIM, (x, 11, -4.4), (2.6, 2, .8))
    b.rope(hide(BARK, 0), [(-3, 14, 0), (-2, 16.4, 0), (2, 16.4, 0), (3, 14, 0)], .8)
    b.box(enamel(IVORY, 0), (0, 6, -4.2), (5, 4, .4), ink=text("YOU", (1, 1), "n", "#a01c14"))
    # Its teeth are in the middle, where it opens.
    for i in range(6):
        b.box(TEETH, ((i - 2.5) * 3, 13.6, -4), (1.6, 3, 1.2), foot=(.3, .5))
    k = m.part("case1", (280, 0, 0))
    k.lathe(velvet(ramp("#1c2440", "#2f3e68", "#4c6090", "#7c92b8"), GOLD, IVORY, 4., .5), (0, 0, 0), [(10, 11), (0, 11)], n=10, caps="ud")
    k.lathe(TRIM, (0, 9, 0), [(.7, 11.4), (-.7, 11.4)], n=10, caps="ud")
    for i in range(5):
        a = i * 2 * PI / 5
        k.rope(hide(LEAF, .2, bright=.05), [(0, 10, 0), (math.sin(a) * 3, 14, math.cos(a) * 3), (math.sin(a) * 7, 15.4, math.cos(a) * 7)], .8, .4)
    u = m.part("case2", (350, 0, 0))
    u.lathe(velvet(ramp("#0c0b0e", "#1c1a20", "#322e38", "#544e5c")), (0, 6, 0), [(9, 1), (7, 7), (3, 12), (1, 14)], n=8, caps="", inside=MEAT)
    u.rope(wood(OAK), [(0, 15, 0), (0, -2, 0), (0, -4, 1.6), (0, -2.6, 3)], .8)


def write():
    for name in MODELS:
        sculpt.export(MODELS[name]())
