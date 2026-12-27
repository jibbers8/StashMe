"""The eleven weapons. Each was something the city had for looking after people, and something has grown into it.

A better one is not a cleaner one: it has gone further. Common is a tool with a guest, rare has put out shoots, epic has flowered, and by
legendary it is hard to say which of the two is holding the other. So every rarity has its own mesh, `models/weapon/<id>_<rarity>.json`, and its own
picture for the slot.

The hand is at y = 0, the haft runs up +y and the edge faces the front, -z, all in sixteenths of a block at true size. `client/weapon/Look` has the
matching heights and `client/weapon/Habits` moves the parts by name, so change them together. Names it knows: `eye*` with lids, `vein0`.. which fill,
and whatever else each weapon says of itself below.
"""
import math
import multiprocessing
import random

import numpy as np
from PIL import Image

from . import portrait, sculpt
from .common import ASSETS, WRITTEN, rgb, save, write_json
from .growth import (AMBER, BARK, BLUE, BONE, BRASS, CERAMIC, CLOTH, COLD, COPPER, COUNCIL, CREAM, EMBER, FLESH, GLASS, GO, HAZARD, IRON, LEAF, LIME,
                     ORANGE, RED, RUBBER, RUST, SAP, SPORE, STEEL, VOLT, WAX, WOOD, bark, comb, dark, disc, eye, flesh, frond, glass, glow, grain,
                     ground, iris, leaf, metal, paint, petal, plate, ring, rubber, seam, sheets, solid, spike, vein, wrap, write as mesh)

PI = math.pi


def bent(pts, n=5):
    """A smooth line through a few points."""
    p = [np.array(q, float) for q in pts]
    p = [2 * p[0] - p[1]] + p + [2 * p[-1] - p[-2]]
    out = []
    for i in range(1, len(p) - 2):
        for k in range(n):
            t = k / float(n)
            out.append(.5 * (2 * p[i] + (p[i + 1] - p[i - 1]) * t + (2 * p[i - 1] - 5 * p[i] + 4 * p[i + 1] - p[i + 2]) * t ** 2 + (3 * p[i] - p[i - 1] - 3 * p[i + 1] + p[i + 2]) * t ** 3))
    return out + [p[-2]]


def wound(y0, y1, r, turns, start=0., n=6, grow=1.):
    """Something climbing a pole."""
    k = int(turns * n) + 1
    return [(math.cos(start + 2 * PI * turns * i / (k - 1)) * r * (1 + (grow - 1) * i / (k - 1.)), y0 + (y1 - y0) * i / (k - 1.),
             math.sin(start + 2 * PI * turns * i / (k - 1)) * r * (1 + (grow - 1) * i / (k - 1.))) for i in range(k)]


# ---------------------------------------------------------------- what they carry

def oathblade(m, t):
    """Signal Arm. The arm off a tram signal, lenses and all. Red means stop. The lenses are eyes, and one of them is for other people."""
    m.fire = (230, 70, 40)
    haft = m.part("haft", (0, 0, 0))
    haft.rope(bark(), wound(-5.4, 4, .62, 1.6, 0), .62).rope(bark(moss=.2), wound(-5.4, 4, .62, 1.6, PI), .56)
    haft.box(metal(IRON), (0, -5.6, 0), (2.4, 1, 2.4))
    disc(haft, metal(IRON, rust=.3), (0, -7.2, 0), 1.9, 1.7)
    # The casting that holds the glasses. The arm turns on it.
    cast = metal(IRON, .06, rust=.35)
    haft.box(cast, (0, 4.6, 0), (2.2, 2.2, 7.4)).box(metal(COPPER), (0, 5.9, 0), (2.7, .9, 3))
    for z, y, name, col in ((-4.7, 4.9, "stop", SAP), (4.4, 4.2, "go", GO)):
        g = haft.part(name, (0, y, z))
        ring(g, cast, (0, 0, 0), 1.7, .95, 1.9)
        k = g.part("glow_" + name, (0, 0, 0))
        k.box(iris(col, white=col, slit=True, ring=col), (0, 0, 0), (1.2, 3.4, 3.4), skip="nsud", axis=1)
        for s, n in ((1, "u"), (-1, "d")):
            l = g.part(name + "_" + n, (0, s * 1.75, 0))
            l.box(flesh() if t else cast, (0, -s * .9, 0), (1.5, 1.8, 3.4))
    # The arm: enamelled board, wider towards its end, with a notch cut out of the end and the front ground to an edge.
    arm = m.part("arm", (0, 6, 0))
    tall = 19.5

    def stripe(s):
        y = 24 - s.world[..., 1] - 6 - np.abs(s.world[..., 2] - .3) * .55
        return [((y > 12) & (y < 15), CREAM)]
    enamel = paint(RED, (.42, .3, .2, .16)[t], mark=stripe)
    sharp = ground(edge=lambda p: p[..., 2] + 2.8 + .03 * (24 - p[..., 1] - 6), lit=(None, None, None, AMBER)[t])
    rear = metal(IRON, .1, rust=.3)
    split = (0, 0, .35, .55)[t]
    for s, (a, b, mat) in enumerate(((-1.7, -.2 - split, enamel), (.2 + split, 1.9, enamel))):
        z0, z1 = a, b
        plate(arm, mat, [(0, z0, .55), (tall, z0 * 1.28, .5), (tall - (1.9 if s else -1.6), z1 * 1.3 if s else z1, .5), (0, z1, .55)])
    plate(arm, sharp, [(.4, -1.6, .5), (tall + 1.7, -2.1, .42), (tall + 3.4, -3.2, .06), (1.2, -2.7, .08)])
    plate(arm, rear, [(.4, 1.8, .5), (tall - .5, 2.4, .45), (tall + 1.4, 3.4, .1), (2.2, 2.4, .3)])
    spine = flesh(veins=.7) if t else metal(IRON, rust=.4)
    arm.box(spine, (0, tall / 2 - 1, 0), (.8, tall - 1.4, .9 + split * 2))
    vein(arm, bent([(0, .2, .1), (0, 5, -.2), (0, 10, .2), (0, 17.5, -.1)]), .52 if t < 3 else .62, n=6)
    if t >= 1:
        for k, (p, r) in enumerate((([(.9, -2, 1.5), (1, 1.5, 2.2), (.7, 4.6, 1.6), (.55, 8, 2)], .55), ([(-.9, -2, -1.4), (-1, 1.4, -1.6), (-.7, 5, -1), (-.55, 7.4, -1.6)], .5),
                                    ([(.8, -1, -1.2), (.9, 2.6, -.4), (.6, 6, .4), (.6, 10.2, 1.4)], .42))[:1 + t]):
            arm.rope(bark(moss=.25), bent(p, 3), r, .35)
        frond(arm, leaf(), (.7, 7.4, 2), 4.4, 2.6, (.75, .3, 0))
    if t >= 2:
        # Briar down the back, like the teeth of a saw.
        for i in range(5 + t):
            y = 3 + i * (2.3 if t == 2 else 2)
            spike(arm, bark(), (0, y, 2.2 + i * .05), (0, y + 1.9, 4.3 + .3 * (i % 2)), .62)
        frond(arm, leaf(), (-.7, 9.6, 1.6), 4.6, 2.6, (.6, -.4, .2))
        frond(arm, leaf(), (.6, 5, -1.4), 3.6, 2.2, (-.7, -.3, 0))
    if t == 3:
        # The second arm, the small yellow one that says what the next signal will be.
        far = m.part("arm2", (0, 5.4, 2.6), (-.62, 0, 0))

        def chevron(s):
            y = 24 - s.world[..., 1] + np.abs(s.world[..., 2] - 6) * .3
            return [((y > 12.2) & (y < 14), IRON)]
        plate(far, paint(HAZARD, .18, mark=chevron), [(0, -1.2, .45), (11.4, -1.7, .4), (9.6, 0, .4), (0, 0, .45)])
        plate(far, paint(HAZARD, .18, mark=chevron), [(0, 0, .45), (9.6, 0, .4), (11.4, 1.7, .4), (0, 1.2, .45)])
        plate(far, ground(edge=lambda p: p[..., 1] * 0 + .5, lit=AMBER), [(1, 1.2, .4), (11.2, 1.7, .36), (12.4, 2.5, .05), (2, 1.9, .06)])
        far.rope(bark(), bent([(.5, -1, 0), (.6, 3, .5), (.5, 7, -.3)], 3), .45, .4)
        for i, y in enumerate((14.2, 16.4)):
            frond(arm, petal(RED, AMBER, True), (0, y - 4 * i, 2.6), 3.6, 2.4, (1.1 - .3 * i, PI / 2, .3))


def worldsplitter(m, t):
    """Felling Axe. The tree it was last left in has closed over the head and is still adding rings."""
    m.fire = (240, 160, 60)
    haft = m.part("haft", (0, 0, 0))
    haft.rope(bark(moss=.12 * t), bent([(0, -13, 2.6), (0, -9, .9), (0, -4, .1), (0, 2, .2), (0, 8, -.4), (0, 13, .1)], 3), 1.02, 1.05)
    # Where hands go, the bark has been worn off it.
    haft.box(grain(WOOD), (0, 0, .1), (2.3, 5.6, 2.3)).box(grain(WOOD), (0, 8.4, -.35), (2.3, 4, 2.3))
    for a, l in ((.2, 3.2), (2.3, 2.8), (4.2, 3.4)):
        haft.rope(bark(), [(0, -12.4, 2.4), (math.cos(a) * 1.4, -13.8, 2.4 + math.sin(a) * 1.4), (math.cos(a) * l * .8, -14.2 - l * .4, 2.4 + math.sin(a) * l * .8)], .7, .3)
    head = m.part("head", (0, 15.4, 0))
    burl = bark(moss=.10 + .08 * t)
    head.box(burl, (0, 0, .4), (4.4, 6.8, 5.2), top=(.7, .75), foot=(.72, .7))
    head.box(burl, (0, -.4, 2), (3.6, 5, 4.4), rot=(.5, 0, 0), top=(.8, .8), foot=(.8, .8))
    head.box(burl, (0, 1.6, -1.2), (3.8, 4.6, 3.6), rot=(-.4, 0, 0), top=(.8, .7), foot=(.9, .9))
    head.rope(burl, bent([(1.3, -4.6, 1), (2.1, -1.4, -1.4), (1.7, 2.4, -2.2), (.4, 4.2, .4)], 3), .8, .8)
    head.rope(burl, bent([(-1.3, -4.6, .6), (-2.1, -1, -1.8), (-1.7, 2.6, -1.6), (-.4, 4.4, .8)], 3), .8, .8)
    eye(head, (0, .2, 1.7), 1.7, AMBER, 5, bark())
    # What shows of the axe: council orange, and an edge nobody has let go dull.
    cheek = paint(ORANGE, .42 - .06 * t)
    old = metal(STEEL, -.04, rust=.4 - .1 * t)
    if t == 3:
        old = seam(AMBER, old, 3.4, .12, .75)
    plate(head, cheek, [(3, -1.4, 1.25), (3.3, -5.4, .95), (-3.4, -5.4, .95), (-2.6, -1.4, 1.25)])
    plate(head, old, [(3.3, -5.4, .95), (5.4, -8.2, .7), (-6, -8.4, .7), (-3.4, -5.4, .95)])

    def far(p):
        y = 24 - p[..., 1] - 15.4
        return (p[..., 2] + 11 - .035 * (y + .6) ** 2)
    edge = ground(edge=far, lit=AMBER if t == 3 else None)
    for a, b in (((7.4, -9.2, 5.4, -8.2), (3.2, -10.6, 2, -8.3)), ((3.2, -10.6, 2, -8.3), (-2.4, -10.9, -2, -8.35)), ((-2.4, -10.9, -2, -8.35), (-6.4, -10, -6, -8.4)), ((-6.4, -10, -6, -8.4), (-9.2, -8.2, -6, -7.4))):
        plate(head, edge, [(a[2], a[3], .7), (a[0], a[1], .06), (b[0], b[1], .06), (b[2], b[3], .7)])
    plate(head, old, [(-6, -8.4, .7), (-6, -7.4, .7), (-3.4, -5.4, .95), (-3.4, -5.5, .95)])
    vein(head, bent([(0, -4.4, 2.6), (0, -5, -1), (0, -3.2, -3.8), (0, .5, -5.2), (0, 3, -6.6)]), .55 if t < 3 else .7, glow(AMBER), 6)
    if t >= 1:
        for i, (y, z, w) in enumerate(((2.2, 3.8, 4.4), (-1.6, 4.2, 5.2), (.4, 4.6, 3.4))[:1 + t]):
            head.box(paint(ORANGE, .1, FLESH), (0, y, z), (w, .8, 3), rot=(.12, 0, 0), top=(.8, .8)).box(paint(CREAM, .1), (0, y - .6, z), (w * .8, .6, 2.4), rot=(.12, 0, 0))
        head.rope(bark(), bent([(0, 3, 1), (.4, 6, 2), (-.2, 8.6, 1.4)], 3), .6, .5)
        frond(head, leaf(), (-.1, 8, 1.4), 4.4, 2.8, (-.3, .3, .2), "leaf_a")
        frond(head, leaf(), (.3, 6, 2), 3.8, 2.6, (.7, .5, 0), "leaf_b")
    if t >= 2:
        # Antlers.
        head.rope(bark(), bent([(0, 2, 2.5), (.3, 5, 5.4), (0, 9, 6.6), (.2, 11.4, 5.6)], 3), .85, .4)
        head.rope(bark(), bent([(.1, 6.4, 6), (-.2, 7.6, 8.4), (0, 10, 9.4)], 3), .5, .5)
        for i, (p, r) in enumerate((((.2, 11.2, 5.6), (-.4, 1.1, .2)), ((0, 9.8, 9.4), (.5, 1.4, -.2)), ((0, 8.8, 6.7), (.9, .4, 0)))):
            frond(head, leaf(), p, 4.2, 2.8, r, "leaf_" + "cde"[i])
    if t == 3:
        # The poll has grown an edge of its own.
        steel = metal(STEEL, .05, rust=.1)
        plate(head, seam(AMBER, steel, 3, .12, .8), [(1.6, 4.4, .8), (2.4, 8, .6), (-3.8, 7.6, .6), (-2.6, 4, .8)])
        for a, b in (((4.8, 9.6, 2.4, 8), (-.6, 10.4, -.7, 7.8)), ((-.6, 10.4, -.7, 7.8), (-6, 8.8, -3.8, 7.6))):
            plate(head, ground(edge=lambda p: p[..., 1] * 0 + .4, lit=AMBER), [(a[2], a[3], .6), (a[0], a[1], .05), (b[0], b[1], .05), (b[2], b[3], .6)])
        for i, (y, a) in enumerate(((-9, .4), (4.8, 2.6), (-7, 3.6))):
            frond(haft, leaf(), (0, y, .4), 3, 2, (.9 * (1 if i % 2 else -1), a, 0), "leaf_h%d" % i)


STRING, NOCK = 6., 15.


def galebow(m, t):
    """The cradle's own davits, sprung. Each limb is a squeegee: brass channel, black blade. The rope runs over a pulley at either end and has
    begun to feel things."""
    m.fire = (200, 220, 160)
    mid = m.part("riser", (0, 0, 0))
    mid.box(rubber(ribs=1), (0, 0, .2), (2.2, 5.4, 2.4)).box(paint(BLUE, .35), (0, 3.6, 0), (2.8, 2, 3)).box(paint(BLUE, .35), (0, -3.6, 0), (2.8, 2, 3))
    mid.box(paint(HAZARD, .25), (0, 0, -1.6), (1.4, 8, .9))
    # The rail of the cradle, kept as a guard for the knuckles.
    mid.rope(metal(STEEL, .05), bent([(0, 4, -1.4), (0, 3.6, -3.4), (0, 0, -4), (0, -3.6, -3.4), (0, -4, -1.4)], 3), .42)
    eye(mid, (0, 3.6, -.1), 1.25, COLD, 3.4, flesh(), name="eye")
    for s, n in ((1, "U"), (-1, "D")):
        limb = m.part("limb" + n, (0, s * 4.4, 0), (s * -.40, 0, 0))
        P = lambda y, z: (y * s, z)
        limb.box(metal(BRASS, .02, rust=.1), (0, s * 3, .3), (1.8, 6.6, 1.7), top=(1, 1), foot=(1, 1))
        # The squeegee itself: clamp, screws, a hand's depth of black rubber and the wet edge it leaves.
        limb.box(metal(BRASS, .22), (0, s * 3.2, -1.1), (2.5, 7.2, 1.3)).box(rubber(), (0, s * 3.2, -3.2), (1.1, 7.6, 3)).box(paint(COLD, 0, tone=.35), (0, s * 3.2, -4.9), (.8, 7.6, .5))
        for k in (.9, 5.4):
            limb.box(metal(STEEL, .2), (0, s * k, -1.1), (3.1, .9, .9))
        limb.box(metal(BRASS, .1), (0, s * .2, .2), (2.3, 1, 2.3))
        tip = limb.part("tip" + n, (0, s * 6.1, .3), (s * .55, 0, 0))
        tip.rope(bark(moss=.3 + .1 * t), bent([(0, -s * .6, 0), (0, s * 2.4, -.2), (0, s * 4.6, .4), (0, s * 5.6, 1.4)], 3), .82, .7)
        w = tip.part("wheel" + n, (0, s * 5.2, 1.6))
        ring(w, metal(BRASS, .05), (0, 0, 0), 1, .7, 1.2)
        for k in range(4):
            a = k * PI / 2
            w.box(bark(), (0, math.cos(a) * .6, math.sin(a) * .6), (.7, .8 if k % 2 == 0 else .5, .5 if k % 2 == 0 else .8))
        vein(limb, [(-.75, s * -.4, .8), (-1.05, s * 2.6, .9), (-.75, s * 5.6, .8)], .4, glow(COLD), 3, "vein" + n)
        if t >= 1:
            limb.rope(bark(moss=.4), [(x, s * (y - 1), z + .3) for x, y, z in wound(0, 7, 1.35, 1.3, 1 + s, grow=.8)], .42, .7)
            frond(tip, leaf(), (0, s * 3, .8), 4, 2.4, (-.9 * s + (PI if s < 0 else 0), .4, 0), "leaf_t" + n)
        if t >= 2:
            # Panes of glass, growing where leaves would.
            for i in range(1 if t == 2 else 3):
                y, l = 1.6 + i * 3.1, (6.2, 7.6, 6)[i] if t == 3 else 6
                p = limb.part("pane%s%d" % (n, i), (0, s * y, .9), ((.95 - i * .16) * (1 if s > 0 else -1) + (PI if s < 0 else 0), 0, 0))
                p.sheet(leaf_pane(l), (0, l / 2, 0), (3.4, l), (0, PI / 2, 0))
    if t >= 1:
        sp = mid.part("sponge", (0, -3.8, -1.8))
        sp.box(paint(HAZARD, .55, ORANGE), (0, 0, 0), (3, 2.6, 2.2))
        sp.box(paint(HAZARD, .55, ORANGE), (0, -1.4, .2), (2.2, 1.6, 1.8))
    if t == 3:
        for i in range(6):
            a = i * PI / 3
            frond(mid, petal(COLD, AMBER, True), (0, 0, -2), 3.4, 2, (-PI / 2 + math.cos(a) * .75, 0, 0) if i % 3 == 0 else (-PI / 2 + math.cos(a) * .7, 0, math.sin(a) * .9), "bloom%d" % i)


def leaf_pane(l):
    """A leaf with glass in it: a sash for a midrib and somebody else's sky in the panes."""
    from .sculpt import ramp_pick
    from .stuff import draw, lay

    def f(s):
        t, u = 1 - s.y / s.h, np.abs(s.x / s.w - .5) * 2
        wide = np.sin(PI * np.clip(t * .9 + .1, 0, 1) ** .8) ** .6
        a = u < wide
        rim = (u > wide - .34) | (u * s.w < .55) | (s.y % 2.6 < .5)
        sky = ramp_pick(COLD, .22 + .5 * t + np.where((s.x + s.y) % 4 < 1, .22, 0))
        c = lay(sky, rim, ramp_pick(BRASS, .5 + np.where(s.x < s.w / 2, .15, -.1) + s.speck(1, 3) * .1))
        return c, a, a & ~rim
    return draw(f, solid=False)


def arrow(m, t=0):
    """What the bow throws: a glazier's blade on a long handle."""
    b = m.part("shaft", (0, 0, 0))
    b.box(grain(WOOD), (0, 8, 0), (.8, 17, .8)).box(metal(BRASS), (0, 16, 0), (1.2, 1.6, 1.2))
    plate(b, metal(BRASS, .1), [(16.6, -2, .5), (18, -2.2, .5), (18, 2.2, .5), (16.6, 2, .5)])
    plate(b, ground(edge=lambda p: p[..., 1] - 2.2 - np.abs(p[..., 2]) * .9), [(18, -2.4, .4), (18, 2.4, .4), (22, 0, .05), (22, 0, .05)])
    for a in (0, PI / 2):
        b.sheet(leaf(LEAF), (0, 2, 0), (1.9, 5), (0, a, 0))
    b.box(rubber(), (0, -.4, 0), (1.1, 1, 1.1))


def twin_fangs(m, t):
    """Half a pair of surgical shears for each hand. The screw that joined them is still looking for the other one."""
    m.fire = (220, 60, 50)
    steel = metal(STEEL, .1, .2, rust=.05)
    haft = m.part("haft", (0, 0, 0))
    ring(haft, steel, (0, -4.6, .5), 1.5, .85, 1.3)
    haft.box(steel, (0, -.2, .1), (1.3, 6.6, 1.5)).box(wrap(CLOTH, 1.8, SAP), (0, .1, .1), (1.9, 4.4, 2.1))
    haft.box(steel, (0, 3.6, 0), (1.5, 1.6, 2.6))
    eye(haft, (0, 5.2, .1), 1.5, SAP, 1.9, steel if t == 0 else flesh())
    blade = m.part("blade", (0, 6.2, 0))
    lit = SAP if t == 3 else None
    back = lambda p: 9 + 0 * p[..., 0]
    whet = ground(edge=lambda p: p[..., 1] * 0 + .4, lit=lit)
    body = ground(edge=back, back=(None, None, SAP, SAP)[t])
    spans = [(0, -1.5, 1.5), (3, -1.5, 1.5), (6, -1.9, .7), (8.6, -2.8, -.7), (10.6, -4.3, -3.9)]
    for (y0, a0, b0), (y1, a1, b1) in zip(spans, spans[1:]):
        k0, k1 = a0 + (b0 - a0) * .38, a1 + (b1 - a1) * .38
        plate(blade, body, [(y0, k0, .55), (y1, k1, .5), (y1, b1, .4), (y0, b0, .55)])
        plate(blade, whet, [(y0, a0 - .3, .06), (y1, a1 - .1, .05), (y1, k1, .5), (y0, k0, .55)])
    # The hook on the back that lifts a bandage off without asking.
    plate(blade, steel, [(4.4, 1.2, .4), (6.6, .6, .35), (7.4, 2.6, .1), (5.6, 2.4, .3)])
    vein(blade, [(0, -.2, .9), (0, 2.6, .7), (0, 5.6, .1), (0, 8, -1.4)], .5 if t < 3 else .6, glow(SAP), 5)
    tube = glow(SAP) if t > 1 else rubber(FLESH)
    haft.rope(tube, bent([(.9, -4.6, 2.2), (1.5, -1, 3), (1.3, 2.6, 2.4), (.6, 4.8, 1.6)], 3), .4)
    if t >= 1:
        for i in range(3 + t):
            spike(blade, metal(STEEL, .3), (0, .6 + i * 1.3, -1.4), (0, 1.3 + i * 1.3, -2.7), .5)
        haft.rope(flesh(), bent([(-.8, 2, 1.2), (-1.1, 4.6, 1.9), (-.7, 7.6, 1.4), (-.5, 10, .6)], 3), .5, .4)
    if t >= 2:
        # Whatever it has been drinking.
        sac = haft.part("sac", (0, -5.6, 3.4), (.5, 0, 0))
        sac.lathe(glass(SAP, .5), (0, 0, 0), [(1.6, .6), (.8, 1.5), (-1.2, 1.7), (-2.4, .5)], n=6, caps="ud")
        ring(sac, steel, (0, 1.5, 0), .5, .5, .8, axis="y", n=6)
    if t == 3:
        for i, a in enumerate((.34, .66)):
            f = blade.part("fan%d" % i, (0, .4, .9), (a, 0, 0))
            plate(f, body, [(0, -.5, .35), (7.8 - i * 1.6, -.5, .3), (6.4 - i * 1.5, .7, .3), (0, .6, .35)])
            plate(f, whet, [(6.4 - i * 1.5, .7, .3), (7.8 - i * 1.6, -.5, .3), (9.6 - i * 1.8, -.4, .04), (9.4 - i * 1.8, -.2, .04)])
            plate(f, whet, [(.6, .6, .32), (6.4 - i * 1.5, .7, .3), (7.6 - i * 1.6, 1.2, .05), (1, 1.4, .05)])
        for i in range(4):
            frond(haft, petal(RED), (0, 3.4, .4), 3.4, 2.2, (.9 + .35 * i, PI / 2 if i % 2 else -PI / 2, .7 * (1 if i % 2 else -1)), "bloom%d" % i)


def cinder_staff(m, t):
    """Bee Smoker. A tin of coals and a pair of bellows, which are a lung. The bees moved in where it was warm."""
    m.fire = (255, 140, 40)
    grip = m.part("grip", (0, 0, 0))
    grip.box(grain(WOOD), (0, 0, .4), (2, 9.4, 1.4)).box(grain(WOOD), (0, 4.2, -.3), (4.6, 1.2, 1.6)).box(grain(WOOD), (0, -4.2, -.3), (4.6, 1.2, 1.6))
    lung = m.part("lung", (0, 0, -.4))
    # Ribs and what is stretched between them. It folds towards the hand.
    for i in range(4):
        z = -.7 - i * 1.15
        w = 4 + .7 * math.sin(PI * (i + .5) / 4)
        lung.box(flesh(veins=.8), (0, 0, z), (w, 7 + .6 * math.sin(PI * (i + .5) / 4), 1.2))
        if i:
            lung.box(metal(BONE, .1), (0, 0, z + .58), (w + .9, 7.8, .42))
    can = m.part("can", (0, 0, -5.4))
    tin = (metal(STEEL, .02, rust=.42), metal(COPPER, .02), metal(COPPER, .06), metal(BRASS, .04))[t]
    grate = seam(EMBER, tin, 2.6, .13, .9)
    can.lathe(tin, (0, 0, -3), [(6.4, 3), (4.4, 3.3)], n=8).lathe(grate, (0, 0, -3), [(4.4, 3.3), (-1.4, 3.3)], n=8).lathe(tin, (0, 0, -3), [(-1.4, 3.3), (-5, 3.1)], n=8, caps="d")
    for y in (4.5, -1.5, -4.7):
        ring(can, metal(IRON, .1) if t < 2 else metal(BRASS, .15), (0, y, -3), 3.1, .55, .9, axis="y")
    can.lathe(glow(EMBER), (0, 0, -3), [(6, 2.6), (5.8, 2.6)], n=8, caps="u")
    lid = can.part("lid", (0, 6.4, -.2))
    lid.lathe(tin, (0, 0, -2.8), [(3.4, 1.3), (.2, 3.2)], n=8, inside=dark())
    # The spout leans out over the front, and has a lip.
    lid.rope(tin, bent([(0, 2.6, -2.9), (0, 4.6, -3.8), (0, 5.2, -5.8), (0, 5, -7.4)], 2), 1.35, .95)
    ring(lid, tin, (0, 4.95, -7.5), .9, .7, .9, axis="z", n=6)
    lid.box(glow(EMBER), (0, 4.95, -7.75), (1.7, 1.7, .4))
    lid.box(metal(IRON), (0, .4, .4), (1.4, 1.2, 1))
    eye(can, (0, 2, -6.2 + 3.1), 1.3, AMBER, 7.4, tin)
    # The comb: six cells that light one after the other as it gets hot.
    for i in range(6):
        c = can.part("vein%d" % i, (0, 0, 0))
        for s in (1, -1):
            c.lathe(glow(AMBER), (s * 3.45, -3.6 + (i // 3) * 1.6 - (0 if t else .2), -4.7 + (i % 3) * 1.75 + (i // 3) * .85), [(.3, .72), (-.3, .72)], n=6, caps="ud", rot=(0, 0, PI / 2))
    if t >= 1:
        wax = comb(WAX, AMBER if t > 1 else None, .3 * t)
        for x, z, l in ((2.6, -5, 3.4), (-2.8, -2, 4.2), (1.2, .2, 3), (-1.4, -6.1, 3.8)):
            can.box(paint(WAX, .05), (x, 4.6 - l / 2, z), (1.4, l, 1.2), foot=(.5, .5))
        can.box(wax, (3.3, 1.4, -.5), (1.2, 5.4, 2.6), rot=(0, .3, 0))
    if t >= 2:
        for i, (x, y, z, w, h) in enumerate(((-3.4, 1.2, -.5, 2.8, 5.8), (3.9, 4.6, -1, 3.6, 3.4), (-3.9, 4.4, -1, 3.8, 3.8))):
            can.box(comb(WAX, AMBER, .4), (x, y, z), (1, h, w), rot=(.1 * i, 0, .1 * (1 if x < 0 else -1)))
    if t == 3:
        # Built out behind the lid like the rays off a saint.
        for i, a in enumerate((-1.15, -.6, 0, .6, 1.15)):
            c = can.part("ray%d" % i, (0, 5, 0), (.25, 0, a))
            l = (7.5, 9.5, 11, 9.5, 7.5)[i]
            c.box(comb(WAX, AMBER, .55), (0, l / 2, 0), (3.6, l, 1), top=(.55, .8))
            c.box(glow(AMBER), (0, l + .3, 0), (1.4, 1.2, .8))


def storm_mace(m, t):
    """Insulator. It kept the pole and the current apart for a hundred years, and then it stopped minding which was which."""
    m.fire = (230, 220, 90)
    glaze = (paint(CERAMIC, .16, CREAM, .1), paint(CREAM, .16, CERAMIC, .04), paint(BLUE, .1, CREAM, .1), glass(GLASS, .3))[t]
    under = (paint(CREAM, .05, tone=-.1), paint(FLESH, 0), paint(FLESH, 0), glow(VOLT, .2))[t]
    haft = m.part("haft", (0, 0, 0))
    haft.box(bark(moss=.1 * t), (0, -.2, 0), (1.9, 12.4, 1.9)).box(rubber(ribs=1), (0, -.4, 0), (2.4, 5.6, 2.4))
    for a, l in ((.6, 2.6), (2.8, 3.2), (4.9, 2.4)):
        haft.rope(bark(), [(math.cos(a) * .4, -5.8, math.sin(a) * .4), (math.cos(a) * 1.4, -7.2, math.sin(a) * 1.4), (math.cos(a) * 1.7, -7.2 - l * .7, math.sin(a) * 1.7)], .6, .35)
    haft.box(paint(HAZARD, .2), (0, 4, -1.1), (1.8, 1.7, .5)).box(paint(HAZARD, .2), (0, 4, 1.1), (1.8, 1.7, .5))
    haft.rope(metal(COPPER, .1), wound(4.8, 6.6, 1.35, 2.2), .34)
    ring(haft, metal(IRON), (0, 6.4, 0), .6, 1.3, 1, axis="y")
    n = (3, 4, 4, 5)[t]
    head = m.part("head", (0, 7, 0))
    head.lathe(metal(IRON, .05), (0, 0, 0), [(n * 2.7 + .6, .9), (0, 1.2)], n=6)
    for i in range(5):
        if i >= n:
            break
        r = (4.3, 5, 4.5, 3.9, 3.2)[i] * (1.06 if t == 3 else 1)
        s = head.part("shed%d" % i, (0, .6 + i * 2.7, 0))
        s.lathe(glaze, (0, 0, 0), [(2.1, 1.7), (1.3, 2.3), (.1, r), (-.5, r * .98)], n=8, caps="u")
        s.lathe(under, (0, 0, 0), [(-.5, r * .97), (.3, 1.4)], n=8)
        g = head.part("vein%d" % i, (0, .6 + i * 2.7, 0))
        ring(g, glow(VOLT), (0, 1.75, 0), 1.75, .55, .7, axis="y")
    top = .6 + n * 2.7
    cap = head.part("cap", (0, top, 0))
    cap.lathe(metal(COPPER, .06), (0, 0, 0), [(3, .7), (2.2, 1.9), (.2, 2.1), (-.4, 1.5)], n=8, caps="u")
    # Arcing horns: let the lightning jump here, where nobody is standing.
    horns = ([(0, .6, 1.6), (0, 1.4, 4.2), (0, 4.4, 5.6), (0, 7.4, 4.6)], [(0, .6, -1.6), (0, 1.4, -4.2), (0, 4.4, -5.6), (0, 7.4, -4.6)])
    for i, h in enumerate(horns):
        cap.rope(metal(COPPER, .1), bent(h, 3), .62, .55)
        if t >= 2:
            s = 1 if i == 0 else -1
            cap.rope(metal(COPPER, .1), bent([(0, 3.4, 5.3 * s), (.6, 5, 7.4 * s), (0, 8, 8.2 * s)], 3), .48, .5)
            cap.rope(metal(COPPER, .1), bent([(0, 1.3, 3.6 * s), (0, .4, 6.2 * s), (.4, -1.6, 7 * s)], 3), .42, .5)
    eye(cap, (0, 1.2, 0), 1.15, VOLT, 4.4, metal(COPPER, .06))
    if t >= 1:
        for a, l in ((.9, 5), (3.4, 6.4), (5.2, 4.4))[:t + 1]:
            p = [(math.cos(a) * 1.4, 6.2, math.sin(a) * 1.4), (math.cos(a) * 3, 5.4, math.sin(a) * 3), (math.cos(a) * 3.4, 6 - l * .6, math.sin(a) * 3.4), (math.cos(a) * 2.6, 5.6 - l, math.sin(a) * 2.6)]
            haft.rope(rubber(FLESH), bent(p, 3), .42, .6)
            frond(haft, leaf(), p[-1], 2.8, 1.8, (PI - .4, a, 0), "leaf%d" % int(a * 10))
    if t == 3:
        c = cap.part("spark", (0, 5.6, 0))
        c.lathe(glow(VOLT, .6), (0, 0, 0), [(1.5, .2), (0, 1.4), (-1.5, .2)], n=6)


def frostbrand(m, t):
    """Coolant Main. The pipe burst, and what came out of it froze there, pointing at whoever came to look."""
    m.fire = (150, 220, 240)
    pipe = paint(BLUE, (.5, .38, .28, .2)[t])
    if t == 3:
        pipe = seam(COLD, pipe, 4, .09, .6)
    haft = m.part("haft", (0, 0, 0))
    haft.lathe(pipe, (0, 0, 0), [(15, 1.35), (-9.6, 1.35)], n=6)
    haft.lathe(wrap(CLOTH, 2.2), (0, 0, 0), [(2.6, 1.65), (-2.8, 1.65)], n=6)
    for y, r in ((-8.6, 2.2), (6.6, 2.4), (12.4, 2.3)):
        haft.lathe(metal(IRON, .08, rust=.3), (0, y, 0), [(.6, r), (-.6, r)], n=8, caps="ud")
        for k in range(4):
            a = k * PI / 2 + .4
            haft.box(metal(BRASS, .1), (math.cos(a) * r * .8, y + .8, math.sin(a) * r * .8), (.7, .6, .7))
    # It ends in roots, or began in them.
    for a in (0, 1.6, 3.1, 4.7):
        haft.rope(bark(), [(0, -9, 0), (math.cos(a) * 1.3, -10.8, math.sin(a) * 1.3), (math.cos(a + .5) * 1.6, -12.8, math.sin(a + .5) * 1.6)], .6, .3)
    wheel = m.part("wheel", (0, 4.4, 0))
    red = paint(RED, .35 - .05 * t)
    ring(wheel, red, (0, 0, 0), 3.7, .95, 1.1, axis="y")
    for k in range(4):
        a = k * PI / 2 + PI / 4
        wheel.rope(red, [(0, 0, 0), (math.cos(a) * 3.8, 0, math.sin(a) * 3.8)], .42)
    wheel.box(metal(BRASS), (0, .1, 0), (3.4, 1.4, 3.4))
    vein(haft, [(p[0], p[1], p[2]) for p in wound(5.8, 14.6, 1.55, 1.1, .6)], .42, glow(COLD), 6)
    eye(haft, (0, 9.4, 0), 1.35, COLD, 3.7, paint(BLUE, .2))
    # The burst. Steel peels like this when what is behind it is in enough of a hurry.
    for k in range(6):
        a = k * PI / 3 + .2
        l = (4.6, 3.4, 5.2, 3.8, 4.4, 3.2)[k]
        c, s = math.cos(a), math.sin(a)
        q = lambda r, y, w: [(c * r - s * w, y, s * r + c * w), (c * r + s * w, y, s * r - c * w)]
        inner, outer = q(1.3, 14.6, .85) + q(1.0, 14.6, .8)[::-1], q(3.4, 14.6 + l * .75, .62) + q(3.1, 14.9 + l * .75, .5)[::-1]
        solid(haft, pipe, inner, outer)
        solid(haft, pipe, outer, q(4.8, 14 + l * .7, .12) + q(4.7, 14.3 + l * .7, .1)[::-1])
    ice = m.part("ice", (0, 14.4, 0))
    clear, core = glass(COLD, .35), glow(COLD, .55)
    spike(ice, clear, (0, -1, 0), (.2, 16.8, -.3), 1.75)
    for x, z, y1, dx, dz, r in ((1, .5, 9.5, 2, 1.2, 1), (-.9, .8, 7.6, -2, 1.6, .95), (.2, -1, 8.6, .6, -2.8, .95), (-.6, -.4, 11.5, -.9, -1.4, .9)):
        spike(ice, clear, (x, -.6, z), (x + dx, y1, z + dz), r)
    if t >= 1:
        r = random.Random("rime")
        for i in range(3 + 3 * t):
            a, y = r.random() * 6.28, 6 + r.random() * 7.6
            spike(haft, clear, (math.cos(a) * 1, y, math.sin(a) * 1), (math.cos(a) * (2.8 + .4 * t), y + 1.6 + r.random() * 1.4, math.sin(a) * (2.8 + .4 * t)), .6)
    if t >= 2:
        for k in range(5):
            a = k * 1.256
            spike(wheel, clear, (math.cos(a) * 4, -.4, math.sin(a) * 4), (math.cos(a) * 4.2, -3 - (k % 2) * 1.4, math.sin(a) * 4.2), .55)
        for a in (.4, 2.6, 4.6):
            spike(ice, clear, (math.cos(a) * .8, 5, math.sin(a) * .8), (math.cos(a) * 3.2, 8.4, math.sin(a) * 3.2), .7)
    if t == 3:
        # In flower, all of it cold.
        for ringed, (count, l, lean) in enumerate(((6, 9, .75), (5, 7, .42))):
            for k in range(count):
                a = 2 * PI * (k + .5 * ringed) / count
                p = ice.part("bloom%d" % (ringed * 6 + k), (math.cos(a) * 1.4, .4, math.sin(a) * 1.4), (0, PI / 2 - a, 0))
                q = p.part("blade%d" % (ringed * 6 + k), (0, 0, 0), (-lean, 0, 0))
                q.sheet(petal(COLD, (COLD[2], COLD[3], COLD[4]), True), (0, l / 2., 0), (3.4 - ringed * .6, l), (0, 0, 0))
        spike(ice, core, (0, 2, 0), (.2, 18.4, -.3), 1.2)


def soul_scythe(m, t):
    """Verge Cutter. Kept the edges tidy for so long that it has become one of them."""
    m.fire = (190, 230, 90)
    haft = m.part("haft", (0, 0, 0))
    haft.rope(paint(COUNCIL, .32 - .04 * t), bent([(0, -13, -1.6), (0, -7, .2), (0, 0, 0), (0, 7, -.9), (0, 13.6, .4), (0, 18, 2.6)], 3), .92, 1.0)
    haft.box(rubber(ribs=1), (0, 0, 0), (2.4, 4.6, 2.4)).box(paint(HAZARD, .2), (0, 4.2, -.4), (2.2, 1.6, 2.2)).box(paint(IRON, .2), (0, 5.4, -.6), (2.2, .8, 2.2))
    for y, z in ((9.4, -.9),):
        haft.rope(metal(IRON), [(0, y, z), (0, y + .4, z + 3.4)], .5).rope(rubber(ribs=1), [(0, y + .3, z + 2.4), (0, y + .6, z + 5.4)], .85)
    # The motor hangs off the far end for balance. It is asleep, and breathing.
    pod = m.part("pod", (0, -13.6, -1.8), (.25, 0, 0))
    pod.lathe(bark(LEAF[:2] + BARK[2:]), (0, 0, 0), [(2, 1.1), (.8, 2.3), (-2, 2.5), (-3.8, 1.2)], n=6, caps="ud")
    for k in range(3):
        ring(pod, metal(IRON, .1), (0, -.2 - k * .95, 0), 2.3, .5, .42, axis="y", n=6)
    pod.rope(rubber(), bent([(1.6, .6, 1), (2.8, 3.6, 1.4), (1.2, 7, 1)], 3), .32)
    head = m.part("head", (0, 18.4, 2.8))
    head.box(paint(COUNCIL, .3), (0, 0, 0), (3.4, 4, 3.8), top=(.8, .8)).box(metal(IRON, .1), (0, -.4, -1.9), (4, 2.6, 1.4))
    disc(head, metal(BRASS), (0, .4, .4), 1.5, 4.2)
    eye(head, (0, .4, .4), 1.25, LIME, 4.6, metal(BRASS, .05))
    green = ground(LEAF, edge=lambda p: p[..., 1] * 0 + 6, back=None)
    saw = ground(edge=lambda p: p[..., 1] * 0 + .3, lit=LIME if t == 3 else None)

    def cutter(part, k, up, teeth, veins):
        """A sword leaf with a mower's teeth."""
        pts = [(0, -1.6, 3.4), (1.6, -6, 3.3), (1.7, -11, 3), (.2, -15.6, 2.4), (-2.9, -19.4, 1.5), (-6.8, -21.6, .2)]
        pts = [(y * k + up, -1.6 + (z + 1.6) * k, w * k) for y, z, w in pts]
        for (y0, z0, w0), (y1, z1, w1) in zip(pts, pts[1:]):
            plate(part, green, [(y0, z0, .62), (y1, z1, .55), (y1 - w1 * .55, z1 + w1 * .12, .5), (y0 - w0 * .55, z0 + w0 * .06, .55)])
            plate(part, saw, [(y0 - w0 * .55, z0 + w0 * .06, .45), (y1 - w1 * .55, z1 + w1 * .12, .42), (y1 - w1, z1 + w1 * .3, .05), (y0 - w0, z0 + w0 * .1, .05)])
        for i in range(teeth):
            f = (i + .6) / teeth * (len(pts) - 1.2)
            j = int(f)
            y, z, w = [pts[j][q] + (pts[j + 1][q] - pts[j][q]) * (f - j) for q in range(3)]
            plate(part, metal(STEEL, .34, .1), [(y - w * .8, z + 1 * k, .3), (y - w * .8, z - 1 * k, .3), (y - w * .9 - 2.1 * k, z - .9 * k, .04), (y - w * .9 - 2.1 * k, z - .7 * k, .04)])
        if veins:
            vein(part, [(0, y - w * .25, z) for y, z, w in pts], .62, glow(LIME), 7)
        return pts
    blade = head.part("blade", (0, 0, 0))
    cutter(blade, 1., 0, 7, True)
    if t >= 1:
        for i, (x, a, l) in enumerate(((.8, -.5, 6), (-.7, -.2, 7), (0, .35, 5.4), (.5, .7, 6.4))[:2 + t]):
            frond(head, leaf(LEAF, tone=.05), (x, 1.6, .6), l, 1.5, (a, .6 * x, 0), "blade_g%d" % i)
        haft.rope(bark(moss=.6), [(x, y, z - .3) for x, y, z in wound(6.4, 16.6, 1.25, 1.7)], .4, .8)
    if t >= 2:
        # A clock of seeds, which it lets go of when it is pleased.
        c = head.part("clock", (0, 2.6, 2.4), (.6, 0, 0))
        c.rope(bark(LEAF), [(0, 0, 0), (0, 3.2, 0)], .4)
        for k in range(9 if t == 2 else 14):
            a, b = k * 2.4, math.acos(1 - 1.7 * (k + .5) / (9 if t == 2 else 14))
            d = np.array([math.cos(a) * math.sin(b), math.cos(b), math.sin(a) * math.sin(b)])
            p = np.array([0, 4, 0]) + d * .6
            q = np.array([0, 4, 0]) + d * 2.8
            c.rope(paint(CREAM, 0), [p, q], .16).box(paint(CREAM, 0, tone=.3), tuple(q), (.9, .9, .9))
        c.box(bark(), (0, 4, 0), (1.3, 1.3, 1.3))
    if t == 3:
        second = head.part("blade2", (0, 2.8, .6), (-.42, 0, 0))
        cutter(second, .66, 0, 5, False)


def gravehammer(m, t):
    """Hydrant Maul. Came up with the pipe still on it, and the pipe came up with the roots still on that."""
    m.fire = (255, 150, 60)
    red = paint(RED, (.42, .34, .26, .2)[t])
    if t == 3:
        red = seam(AMBER, red, 5, .1, .75)
    iron = metal(IRON, .06, rust=.35)
    haft = m.part("haft", (0, 0, 0))
    haft.lathe(iron, (0, 0, 0), [(11, 1.25), (-13, 1.2)], n=6)
    haft.lathe(rubber(ribs=1.2), (0, 0, 0), [(2.4, 1.6), (-2.4, 1.6)], n=6).lathe(rubber(ribs=1.2), (0, 8, 0), [(2, 1.6), (-2, 1.6)], n=6)
    for a, l in ((.3, 4), (1.7, 3), (3, 4.4), (4.4, 3.4), (5.5, 2.6)):
        haft.rope(bark(), bent([(math.cos(a) * .8, -10.6, math.sin(a) * .8), (math.cos(a) * 1.8, -12.6, math.sin(a) * 1.8), (math.cos(a + .4) * 2.2, -12.8 - l, math.sin(a + .4) * 2.2)], 3), .72, .3)
    body = m.part("body", (0, 11, 0))
    body.lathe(iron, (0, .4, 0), [(.8, 4.7), (-.6, 4.7)], n=8, caps="ud")
    for k in range(6):
        a = k * PI / 3 + .26
        body.box(metal(BRASS, .1), (math.cos(a) * 4, 1.7, math.sin(a) * 4), (1, 1, 1))
    body.lathe(red, (0, 1, 0), [(11.4, 3.5), (0, 3.8)], n=8)
    body.lathe(red, (0, 5.8, 0), [(1, 4.1), (-1, 4.1)], n=8, caps="ud")
    body.lathe(iron, (0, 12.2, 0), [(.7, 4.5), (-.6, 4.5)], n=8, caps="ud")
    hood = (paint(CREAM, .3), paint(CREAM, .2), paint(HAZARD, .2), paint(HAZARD, .14))[t]
    dome = body.part("dome", (0, 12.8, 0))
    if t < 3:
        dome.lathe(hood, (0, 0, 0), [(3.6, 1.2), (2.6, 2.8), (0, 3.9)], n=8, caps="u").lathe(metal(BRASS, .1), (0, 4.2, 0), [(1, 1), (-.8, 1.2)], n=5, caps="u")
    else:
        # Off its bolts and open, with the pressure standing up in it.
        for k in range(6):
            a = k * PI / 3
            p = dome.part("bloom%d" % k, (math.cos(a) * 3, 0, math.sin(a) * 3), (0, PI / 2 - a, 0)).part("sepal%d" % k, (0, 0, 0), (-.62, 0, 0))
            p.box(hood, (0, 2.6, 0), (3.2, 5.4, .8), top=(.35, .7)).box(flesh(), (0, 2.4, .5), (2.4, 4.4, .4), top=(.35, 1))
        dome.lathe(glow(AMBER, .5), (0, 0, 0), [(5.4, .3), (2.6, 1.7), (0, 2.6)], n=6)
    # The outlets, fore and aft, are what does the hitting.
    for s, n in ((-1, "F"), (1, "B")):
        nose = body.part("nose" + n, (0, 7.4, s * 3.2))
        nose.lathe(red, (0, 0, s * 1.4), [(1.6, 2.6), (-1.8, 2.9)][::1], n=8, rot=(PI / 2 * s, 0, 0))
        cap = nose.part("cap" + n, (0, 0, s * 3))
        disc(cap, hood, (0, 0, s * .9), 3.6, 2.4, axis="z")
        disc(cap, iron, (0, 0, s * 2.4), 2.9, .8, axis="z")
        disc(cap, metal(BRASS, .1), (0, 0, s * 3.2), 1.2, 1.2, n=5, axis="z")
        for k in range(4):
            a = k * PI / 2 + PI / 4
            cap.box(iron, (math.cos(a) * 3.4, math.sin(a) * 3.4, s * .9), (1.1, 1.1, 1.8))
        body.rope(iron, bent([(2.6, 9.8, s * 2.4), (3.4, 7.6, s * 4), (2.8, 5, s * 5.4)], 3), .34)
    # A pressure gauge. It has an iris, and a needle for a pupil.
    gauge = body.part("eye", (0, 7.4, 0))
    ring(gauge, metal(BRASS, .08), (0, 0, 0), 2, .7, 8.8)
    gauge.box(iris(AMBER, slit=False), (0, 0, 0), (8.2, 4.2, 4.2), skip="nsud", axis=1)
    needle = gauge.part("needle", (0, 0, 0), (2.2, 0, 0))
    needle.box(dark("#1a0806"), (0, .8, 0), (8.6, 2.4, .5))
    for s, n in ((1, "u"), (-1, "d")):
        l = gauge.part("eye_" + n, (0, s * 2.1, 0))
        l.box(red if t < 2 else flesh(), (0, -s * 1.1, 0), (8.7, 2.2, 4.2))
    vein(body, [(p[0], p[1], p[2]) for p in wound(1.2, 11, 4, .8, 2.2)], .55, glow(AMBER), 7)
    if t >= 1:
        for k in range(2 + t):
            body.rope(bark(moss=.3), [(x, y, z) for x, y, z in wound(-1, 5 + 2 * k, 4.2, .5 + .1 * k, k * 1.9, grow=.96)], .75, .4)
        frond(body, leaf(), (3, 6, 2.6), 4, 2.6, (.4, .8, -.8), "leaf_a")
    if t >= 2:
        for s in (-1, 1):
            for k in range(3):
                spike(body, metal(STEEL, .2) if t < 3 else glow(AMBER, .4), (0, 3.4 + k * 4, s * 3.4), (0, 5 + k * 4.4, s * 5.6), .8)
        frond(body, leaf(), (-3, 10, -2), 4.4, 2.8, (-.5, -.7, .7), "leaf_b")
        frond(body, leaf(), (-2.6, 4, 3), 4, 2.6, (.7, -.5, .6), "leaf_c")


def toadstool(part, name, at, r, stem, rot=(0, 0, 0), skin=SPORE, spots=5, lit=True):
    """A cap on a stalk, standing on at. Big plain shapes: one colour on top, a few pale warts, light underneath."""
    p = part.part(name, at, rot)
    p.lathe(paint(CREAM, 0), (0, 0, 0), [(stem, r * .26), (0, r * .34)], n=6)
    p.lathe(glow(SPORE, .5) if lit else paint(CREAM, 0), (0, stem, 0), [(r * .1, r * .9), (-r * .14, r * .3)], n=8, caps="d")
    p.lathe(paint(skin, 0, tone=.04), (0, stem, 0), [(r * .74, r * .34), (r * .56, r * .74), (r * .16, r), (0, r * .97)], n=8, caps="u")
    for i in range(spots):
        a = i * 2.4 + .6
        k, y = (.86, .34) if i % 2 else (.52, .66)
        p.box(paint(CREAM, 0, tone=.25), (math.cos(a) * r * k, stem + r * y, math.sin(a) * r * k), (r * .34, r * .24, r * .34), rot=(0, -a, 0))
    return p


def void_repeater(m, t):
    """Spore Sprayer: a pressure tank, a pump and a lance, as carried round the beds every spring. For use against weeds. It has been one for years."""
    m.fire = (170, 130, 220)
    brass = metal(BRASS, .0, rust=.12)
    haft = m.part("haft", (0, 0, 0))
    haft.lathe(brass, (0, 0, 0), [(16, .9), (-4, .95)], n=6)
    haft.box(rubber(ribs=1), (0, 0, 0), (2.3, 4.6, 2.4)).box(metal(IRON), (0, 3, 0), (2.4, 1.2, 2.4))
    pump = m.part("pump", (0, -4, 0))
    pump.box(brass, (0, -1.8, 0), (.8, 4, .8)).box(grain(WOOD), (0, -4, 0), (1.5, 1.5, 5.4))
    trigger = haft.part("trigger", (0, 2.6, -1.2), (.35, 0, 0))
    trigger.box(paint(RED, .2), (0, -1.6, -.4), (.9, 3.4, .7))
    # The tank: enamel between two brass hoops, and a sight glass down each side to show how much of it is left. Or how much more.
    r, y, z = 3.3 + .15 * t, 7, -5
    j = haft.part("jar0", (0, y, z))
    j.lathe(paint(CREAM, .1 + .05 * t, tone=.3), (0, 0, 0), [(3.4, r), (-3.6, r)], n=8)
    j.lathe(brass, (0, 0, 0), [(5, r * .3), (4.4, r * .72), (3.3, r * .98)], n=8, caps="u").lathe(brass, (0, 0, 0), [(-3.4, r * .98), (-4.6, r * .7)], n=8, caps="d")
    for h in (3.2, -3.2):
        j.lathe(brass, (0, h, 0), [(.5, r + .3), (-.5, r + .3)], n=8, caps="ud")
    for x in (-1, 1):
        j.box(brass, (x * r, -.1, 0), (.5, 5.2, 2)).box(glow(SPORE, .5), (x * (r + .2), -.1, 0), (.4, 4.4, 1.2))
    j.box(brass, (0, 5.4, 0), (1.5, 1.2, 1.5))
    haft.box(metal(IRON), (0, y + 2.4, z * .4), (1, 1, 3.4)).box(metal(IRON), (0, y - 2.4, z * .4), (1, 1, 3.4))
    # The hose is its own.
    haft.rope(flesh(), bent([(0, y + 2, z + r), (.8, y + 4.4, z + r + .4), (.6, y + 6, -.4), (.2, y + 7, -.2)], 3), .8, .85)
    vein(haft, [(.3, y, .95) for y in (4, 5.6, 7.2, 8.8, 10.4, 12)], .4, glow(SPORE), 5)
    eye(haft, (0, 13.4, .1), 1.45, SPORE, 2.8, flesh())
    # The rose at the end of the lance: a brass bell with an earthstar in it.
    head = m.part("head", (0, 15.6, 0))
    head.lathe(brass, (0, 0, 0), [(2.6, 2.5), (1.6, 2.3), (-.6, 1)], n=8)
    head.lathe(glow(SPORE, .4), (0, 0, 0), [(2.8, 1), (1.8, 2.1)], n=8, caps="u")
    for k in range(5):
        a = k * 2 * PI / 5
        q = head.part("star%d" % k, (math.cos(a) * 1.9, 2, math.sin(a) * 1.9), (0, PI / 2 - a, 0)).part("petal%d" % k, (0, 0, 0))
        l = 4 + .6 * t
        q.box(paint(FLESH, 0) if t else bark(), (0, l / 2, 0), (2.8, l, .9), top=(.3, .8)).box(paint(SPORE, 0, tone=.2), (0, l / 2 - .1, .5), (1.9, l * .8, .3), top=(.3, 1))
    # What it was mixed to get rid of has moved in, and taken the best rooms.
    toadstool(j, "cap0", (r * .55, 3.4, r * .5), (1.6, 2.5, 2.9, 2.1)[t], (1, 1.6, 1.9, 1.2)[t], (-.35, 0, .8), spots=(3, 5, 5, 5)[t], lit=t > 0)
    if t in (1, 2):
        toadstool(j, "cap1", (r * .55, -2.8, r * .75), 1.5 + .25 * t, 1, (-.7, 0, .9), spots=4)
    if t == 2:
        toadstool(j, "cap2", (r * .5, 3.8, -r * .6), 2.1, 2, (.5, 0, .6), spots=4)
        toadstool(j, "cap3", (r * .8, -2.8, -r * .5), 1.7, 1, (.4, 0, 1.1), spots=3)
    if t == 3:
        toadstool(j, "cap3", (r * .8, -3, -r * .5), 1.8, 1, (.4, 0, 1.1), spots=3)
        # One of them has come up through the lance and opened, with the rose for its crown.
        v = head.part("veil", (0, -.4, 0))
        v.lathe(glow(SPORE, .55), (0, 0, 0), [(-1.6, 5.7), (-.4, 1.2)], n=10)
        v.lathe(paint(SPORE, 0, tone=.08), (0, 0, 0), [(1.5, 1.8), (.7, 4.2), (-1, 6), (-2.2, 6.2)], n=10)
        for i in range(8):
            a = i * 2.4
            k, h = ((5.2, .2), (3.2, 1.2))[i % 2]
            v.box(paint(CREAM, 0, tone=.25), (math.cos(a) * k, h, math.sin(a) * k), (1.7, .8, 1.7), rot=(0, -a, 0))


def starwand(m, t):
    """Lamplighter's Pole. The lamps went out. Something else has been doing the round, and it rides in the husk at the top."""
    m.fire = (220, 230, 120)
    haft = m.part("haft", (0, 0, 0))
    haft.lathe(grain(BARK[1:] + WOOD[1:2]), (0, 0, 0), [(16.6, .75), (-15, .85)], n=6)
    haft.lathe(wrap(CLOTH, 2), (0, 0, 0), [(2.4, 1.15), (-2.4, 1.15)], n=6)
    for y in (-14.6, -7, 7.4, 14):
        haft.lathe(metal(BRASS, .08), (0, y, 0), [(.8, 1.2), (-.8, 1.2)], n=6, caps="ud")
    spike(haft, metal(IRON), (0, -15.2, 0), (0, -18.4, 0), .9)
    # The brass key for the gas tap, and the crook the lamp hangs from.
    key = haft.part("key", (0, 16.4, 0))
    key.box(metal(BRASS, .1), (0, 1.6, 0), (1.2, 3.4, 1.2)).box(metal(BRASS, .1), (0, 3.2, .1), (1.1, 1.2, 4)).box(metal(BRASS, .1), (0, 4.4, 1.6), (1.1, 1.8, 1)).box(metal(BRASS, .1), (0, 4.4, -1.4), (1.1, 1.8, 1))
    haft.rope(bark(), bent([(.5, 9, .4), (.6, 13, .9), (0, 18.6, 1.4), (0, 22.4, -1.6), (0, 21.6, -5), (0, 19.2, -5.8)], 3), .7, .55)
    vein(haft, [(p[0], p[1], p[2]) for p in wound(3, 13.4, .95, 1.6)], .36, glow(LIME), 5)
    husk = (leaf(BARK[2:] + WOOD[1:3], bite=.3), petal(ORANGE), petal(ORANGE, AMBER, True), petal(ORANGE, AMBER, True))[t]
    lamps = [(0, 18.8, -5.8, 1.)] + ([(0, 14.4, 4.4, .72)] if t >= 2 else []) + ([(0, 23.4, 4.2, .85)] if t == 3 else [])
    if t >= 2:
        haft.rope(bark(), bent([(0, 12.4, .8), (.3, 15.6, 2), (0, 16.4, 3.8), (0, 14.6, 4.4)], 3), .5, .6)
    if t == 3:
        haft.rope(bark(), bent([(0, 18.6, 1.4), (.2, 23, 1.6), (0, 25.6, 3), (0, 23.8, 4.2)], 3), .5, .6)
    for i, (x, y, z, k) in enumerate(lamps):
        l = m.part("lamp%d" % i, (x, y, z))
        l.rope(bark(LEAF), [(0, 0, 0), (0, -1.2 * k, 0)], .4)
        l.box(glow(LIME, .6), (0, -4.2 * k, 0), (2 * k, 2.6 * k, 2 * k))
        for q in range(5):
            a = q * 2 * PI / 5
            c, s = math.cos(a), math.sin(a)
            l.rope(bark(ORANGE if t else BARK), [(c * .4, -1.2 * k, s * .4), (c * 2.6 * k, -2.8 * k, s * 2.6 * k), (c * 2.8 * k, -5 * k, s * 2.8 * k), (c * 1 * k, -7.4 * k, s * 1 * k), (0, -8.4 * k, 0)], .34, .8)
            if t or q % 2 == 0:
                r = l.part("husk%d%d" % (i, q), (c * .5, -1.1 * k, s * .5), (0, -PI / 2 - a, 0)).part("sepal%d%d" % (i, q), (0, 0, 0), (.35 + PI, 0, 0))
                r.sheet(husk, (0, 3.5 * k, 0), (3.1 * k, 7 * k))
    eye(haft, (0, 15.2, 0), 1.1, LIME, 2.8, metal(BRASS, .08))
    if t >= 1:
        frond(haft, leaf(), (0, 12, 1), 4, 2.4, (.8, .4, 0), "leaf_a")
        frond(haft, leaf(), (0, 21.6, .4), 4.4, 2.6, (.3, -.5, 0), "leaf_b")
    if t == 3:
        frond(haft, leaf(), (0, 25.6, 2.8), 4.4, 2.6, (-.2, .9, 0), "leaf_c")
        frond(haft, leaf(), (.4, 8, -.4), 3.6, 2.2, (-.9, .2, 0), "leaf_d")


WEAPONS = (oathblade, worldsplitter, galebow, twin_fangs, cinder_staff, storm_mace, frostbrand, soul_scythe, gravehammer, void_repeater, starwand)


def build(f, t=0, name=None):
    m = sculpt.Model(name or "%s_%d" % (f.__name__, t))
    f(m, t)
    return m


# ---------------------------------------------------------------- pictures for the slot

# Where to look: the height at the middle of the picture, or None for the middle of the whole thing, how many units it takes in, how far the weapon leans over, and which way round it is turned.
POSED = {
    "oathblade": (9, 32, 42, 1.2), "worldsplitter": (13, 28, 34, 1.25), "galebow": (None, 31, 40, 1.45), "twin_fangs": (None, 22, 42, 1.3),
    "cinder_staff": (None, 23, 4, 1.25), "storm_mace": (11, 30, 34, .9), "frostbrand": (15, 38, 42, .9), "soul_scythe": (13, 34, 26, 1.3),
    "gravehammer": (17, 27, 30, 1.05), "void_repeater": (8, 29, 32, 1.15), "starwand": (15, 30, 24, 1.3)}
INK = np.array(rgb("#0d0c0b"), float)


def slot(m, colour, light, place, t, name, n=32):
    """The weapon at n pixels, in few colours, with a dark line round it."""
    mid, span, lean, turn = POSED[name]
    view = sculpt.rotation((.12, 0, 0)) @ sculpt.rotation((0, 0, -lean * PI / 180)) @ sculpt.rotation((0, turn, 0))
    open_ = {p.name: ((0, 0, 0), (0, 0, 0), (1, .1, 1)) for p in m.parts if p.name.endswith(("_u", "_d"))} if t > 1 else {}
    if name == "galebow":
        # Strung in code in the hand, so for this it needs a string of its own.
        m.part("string", (0, 0, 0)).rope(paint(CREAM, 0, tone=.4), [(0, 15.4, 5), (0, -15.4, 5)], .5)
        colour, light, place, _ = sheets(m)
    over = 6
    im, _ = portrait.render(m, colour, light, place, view, (n - 2.) / span, (n, n), centre=None if mid is None else view @ np.array([0, mid, 0.]), poses=open_, over=over)
    a = im.reshape(n, over, n, over, 4).transpose(0, 2, 1, 3, 4).reshape(n, n, over * over, 4)
    on = a[..., 3] > 127
    solid_ = on.sum(2) > over * over * .42
    c = (a[..., :3] * on[..., None]).sum(2) / np.maximum(1, on.sum(2))[..., None]
    # A small picture has to shout: more light, more colour, fewer of each.
    grey = c.mean(-1, keepdims=True)
    c = np.clip((grey + (c - grey) * 1.25) * 1.28 + 8, 0, 255)
    out = np.zeros((n, n, 4), np.uint8)
    q = Image.fromarray(np.where(solid_[..., None], c, 0).astype(np.uint8), "RGB").quantize(20, dither=0).convert("RGB")
    out[solid_, :3], out[solid_, 3] = np.array(q)[solid_], 255
    pad = np.pad(solid_, 1)
    rim = (pad[:-2, 1:-1] | pad[2:, 1:-1] | pad[1:-1, :-2] | pad[1:-1, 2:]) & ~solid_
    out[rim, :3], out[rim, 3] = INK, 255
    return Image.fromarray(out, "RGBA")


HELD = {"thirdperson": {"rotation": [0, 90, -35], "translation": [0, 2.25, -4.5], "scale": [1.3, 1.3, 1.3]},
        "firstperson": {"rotation": [0, -135, 25], "translation": [0, 4, 2], "scale": [1.7, 1.7, 1.7]}}


# ---------------------------------------------------------------- what flies off them

CELLS = {
    # Sixteen by sixteen, one figure to a tone, 9 brightest. Drawn twice the size, and white, so that the game can tint them.
    1: ["................", "................", "......99........", "....99997.......", "...9999777......", "...99977775.....", "..999777755.....", "..997777555.....",
        "..977775555.....", "...7777555......", "....775555......", ".....555........", "................", "................", "................", "................"],
    2: ["................", ".......6........", ".......6........", "......66...6....", "......676..6....", ".....6776.66....", "....66776.66....", "....67877666....",
        "...6678877766...", "...6788987776...", "..66789998776...", "..67899999876...", "..67899999876...", "...6789998766...", "....67888766....", "......6666......"],
    3: ["................", ".......9........", ".......9........", ".......9........", "......999.......", "..5...999...5...", "....5.999.5.....", ".....59995......",
        ".9999999999999..", ".....59995......", "....5.999.5.....", "..5...999...5...", "......999.......", ".......9........", ".......9........", ".......9........"],
    4: ["................", ".....7777.......", "...777997777....", "..77999977977...", "..799977779997..", ".7799777777997..", ".779777777777775", ".777777755777775",
        "5777755777777755", "557775777777755.", ".55777777775555.", "..5555777755555.", "...55555555555..", ".....5555.555...", "................", "................"],
    5: ["............99..", "..........9997..", "........999977..", "......9999777...", ".....99997777...", "....999977775...", "...9999777775...", "...999777775....",
        "..9999777755....", "..999777755.....", "..99777755......", "..9777755.......", "..777555........", ".7755...........", ".75.............", "7..............."],
    6: ["........9.......", "........9.......", ".......997......", ".......997......", "......9997......", "......99977.....", ".....999777.....", ".....999777.....",
        "....99997775....", "....99977775....", ".....9977755....", ".....997775.....", "......97755.....", "......9775......", ".......75.......", ".......7........"],
    7: ["................", ".......9........", ".......9........", ".......9........", ".......9........", "......999.......", "......999.......", "......999.......",
        "......999.......", "......999.......", "......999.......", ".......9........", ".......9........", ".......9........", ".......9........", "................"],
    8: ["......9999......", "....99....99....", "...9........9...", "..9..........9..", ".9............9.", ".9............9.", "9..............9", "9..............9",
        "9..............9", "9..............9", ".9............9.", ".9............9.", "..9..........9..", "...9........9...", "....99....99....", "......9999......"],
    9: ["................", "................", "................", "................", "................", "......999.......", "...999999999....", ".9999977799999..",
        "999777....777999", "97..........7799", "7.............79", "...............7", "................", "................", "................", "................"],
    10: ["................", ".......9........", ".......9........", "......997.......", "......997.......", ".....99977......", ".....99977......", "....9997777.....",
         "...999777777....", "...999777777....", "...997777775....", "...977777755....", "....7777755.....", ".....77555......", "................", "................"],
    11: ["................", "................", "................", "................", "......99........", ".....9999.......", "....999977......", "....997777......",
         ".....7777.......", "......77........", "................", "................", "................", "................", "................", "................"],
    12: ["................", ".....999........", "...9999997......", "..999999977.....", "..9999977777....", ".99997777775....", ".99977777755....", ".9977777755.....",
         "..977777755.....", "..77777755......", "...7777755......", "....77755.......", ".....755........", "......5.........", "................", "................"],
    13: ["................", "...99...99......", "..9779.9779.....", "..97779777 9....", "...977977 9.....", "....99999.......", "...9119119......", "..991191199.....",
         "..991191199.....", "...9119119......", "....99999.......", "......1.........", "................", "................", "................", "................"],
    14: ["......99........", ".....9999..99...", "..99.9999.9999..", ".9999.99.99999..", ".99999..999999..", "..999955559 99..", "....95666659....", ".99995666659999.",
         ".99995666659999.", "....95666659....", "..99995555999...", ".99999..999999..", ".9999.99.99999..", "..99.9999.999...", ".....9999.......", "......99........"],
    15: ["......9999......", "....99777799....", "..997777777799..", "997777777777 799", "97777777777777 9", "9777777777777779", "9777777777777779", "9777777777777779",
         "9777777777777779", "9777777777777779", "97777777777777 9", "997777777777 799", "..997777777799..", "....99777799....", "......9999......", "................"]}


def fx():
    """Small sprites for client/weapon/WeaponFx, in the order it names them."""
    a = np.zeros((128, 128, 4), np.uint8)
    for i, rows in CELLS.items():
        g = np.zeros((16, 16, 4), np.uint8)
        for y, row in enumerate(rows):
            assert len(row) == 16, (i, y)
            for x, ch in enumerate(row):
                if ch not in ". ":
                    v = int(int(ch) * 255 / 9)
                    g[y, x] = (v, v, v, 255)
        a[i // 4 * 32:i // 4 * 32 + 32, i % 4 * 32:i % 4 * 32 + 32] = g.repeat(2, 0).repeat(2, 1)
    # Light, in rings of a few steps rather than a fade.
    yy, xx = np.mgrid[0:16, 0:16] - 7.5
    d = np.hypot(xx, yy) / 8
    v = np.where(d < 1, np.floor(np.maximum(0, 1 - d) ** 1.6 * 7 + .5) / 7, 0)
    g = np.zeros((16, 16, 4), np.uint8)
    g[..., :3], g[..., 3] = 255, v * 255
    a[:32, :32] = g.repeat(2, 0).repeat(2, 1)
    save(Image.fromarray(a, "RGBA"), "entity", "fx.png")


def crack():
    """Broken paving, and on a sheet of its own the roots that come up through it, so that the game can light one without the other."""
    n, r = 64, random.Random("crack")
    a = np.zeros((n, n, 4), np.uint8)

    def put(x, y, c, k):
        x, y = int(x), int(y)
        q = math.hypot(x - 31.5, y - 31.5) / 31.5
        if 0 <= x < n and 0 <= y < n and q < 1 and (q < .82 or r.random() > (q - .82) * 4):
            if c or not a[y, x, 3]:
                a[y, x] = (k, k, k, 255)

    def run(x, y, ang, length, w, c):
        while length > 0:
            for i in range(-1, 2):
                for j in range(-1, 2):
                    if abs(i) + abs(j) <= w:
                        put(x + i, y + j, c, (26 if abs(i) + abs(j) < w or w < 1 else 60) if not c else (255 if i + j <= 0 else 170))
            x, y = x + math.cos(ang), y + math.sin(ang)
            ang += r.uniform(-.34, .34)
            length, w = length - 1, w - .035
            if length > 6 and r.random() < .1:
                run(x, y, ang + r.choice((-1, 1)) * r.uniform(.6, 1.1), length * .6, w * .8, c)
    for i in range(9):
        a0 = i * 6.283 / 9 + r.uniform(-.25, .25)
        run(31.5 + math.cos(a0) * 3, 31.5 + math.sin(a0) * 3, a0, r.randint(20, 32), 1.25, 0)
    save(Image.fromarray(a, "RGBA"), "entity", "crack.png")
    a[:] = 0
    for i in range(6):
        run(31.5 + r.uniform(-4, 4), 31.5 + r.uniform(-4, 4), i * 6.283 / 6 + r.uniform(-.4, .4), r.randint(18, 28), 2, 1)
    save(Image.fromarray(a, "RGBA"), "entity", "roots.png")


def speckle():
    """What everything built in code out of blocks is made of: tones and scratches for a colour to be laid over, sixteen to the block."""
    n, r = 64, random.Random("grain")
    a = np.array([[r.choice((226, 236, 236, 244, 244, 252)) for _ in range(n)] for _ in range(n)], int)
    for _ in range(150):
        x, y, w, h, d = r.randrange(n), r.randrange(n), r.randint(1, 6), r.randint(1, 3), r.choice((-46, -30, -18, 10))
        for i in range(w):
            for j in range(h):
                if r.random() < .85:
                    a[(y + j) % n, (x + i) % n] += d
    a[0, 0] = 255
    im = np.zeros((n, n, 4), np.uint8)
    im[..., :3], im[..., 3] = np.clip(a, 0, 255)[..., None], 255
    save(Image.fromarray(im, "RGBA"), "entity", "grain.png")


def one(job):
    """One weapon at one rarity. Paints alone, so it can be sent to a core of its own."""
    i, t = job
    f = WEAPONS[i]
    m = build(f, t)
    colour, light, place = mesh(m, m.name)
    icon = f.__name__ + ("_%d" % t if t else "")
    save(slot(m, colour, light, place, t, f.__name__), "items", icon + ".png")
    write_json({"parent": "builtin/generated", "textures": {"layer0": "riftfall:items/" + icon}, "display": HELD}, ASSETS, "models", "item", icon + ".json")
    return [p for p in WRITTEN]


def write():
    jobs = [(i, t) for i in range(len(WEAPONS)) for t in range(4)]
    with multiprocessing.Pool() as pool:
        for files in pool.map(one, jobs, 1):
            WRITTEN.extend(f for f in files if f not in WRITTEN)
    mesh(build(arrow, name="arrow"), "arrow")
    fx()
    crack()
    speckle()
