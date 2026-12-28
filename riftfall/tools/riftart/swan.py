"""The Swan. A solar pedal boat in the shape of a swan, let out by the hour, whose last two passengers never brought it back. It has
hatched: the white moulding is only the egg, the seam down the middle of it is where it opens, and what has been sitting inside is
black. Its feathers are the panels it ran on, and its feet are what the paddles have become.

Drawn like the bosses in bosses.py: twice the size of an enemy, so a texel is a pixel of a block. One unit is an eighth of a block.
The game moves parts by name, in client/render/Swan.java and SwanProps.java. Rename a part here and there together.
"""
import math

import numpy as np

from . import sculpt
from .bosses import CAST, COPPER, FIRE, GULLET, LEAF, RUST, STEEL, WHITE, enamel, flesh, glow, hide, metal, picture
from .common import ramp, rgb
from .mobs import SIDES, build
from .sculpt import Face, noise, ramp_pick
from .stuff import art, dark, draw, lay, text

PI = math.pi
MODELS = {}
GEL = ramp("#38433f", "#68776f", "#9daaa0", "#c9d1c5", "#e7eadc", "#fafaf0")
FIBRE = ramp("#241f12", "#453d22", "#6c6238", "#95894f", "#bdb173")
SLIME = ramp("#0f1c12", "#1d3320", "#2f4f2b", "#4b713a", "#75944f")
CELL = ramp("#060a16", "#0c152c", "#142447", "#1e3868", "#305c96", "#6a9bc8")
NIGHT = ramp("#050508", "#0b0b12", "#14141e", "#20202e", "#323246", "#4c4c68")
ORANGE = ramp("#3d0c05", "#7a1c08", "#bf3a0e", "#ea6a1c", "#fb9c3c", "#ffd08a")
SCARLET = ramp("#2a0306", "#5c0810", "#9a1218", "#d32a22", "#f4553a", "#ffa080")
AMBER = ramp("#6a3204", "#b8660c", "#f0a424", "#ffd766", "#fff6c8")
WATER = ramp("#061212", "#0b211f", "#113430", "#1c5047", "#3a7d6e", "#8cc4ae", "#e0f2e2")
SPRAY = ramp("#17433c", "#2a6a5c", "#4c9684", "#7fbfab", "#bfe6d6", "#f2fcf6")
JACKET = ramp("#3a0a06", "#6e180c", "#ab2c14", "#dc4c20", "#f57a3c", "#ffb67e")
REED = ramp("#15200f", "#283a18", "#435c24", "#688236", "#97a956", "#c9cd86")
MACE = ramp("#1a0e08", "#321b0e", "#523017", "#774a24", "#a06c3a")


def model(f):
    def make():
        m = build(f)
        apart(m, top if f.__name__.endswith("_props") else coat)
        return m
    MODELS[f.__name__] = make
    return f


def apart(m, group):
    """Things that take each other's place and are never seen together are each shaded as if the others were not there. group gives the
    name of the one a part belongs to, or None for what is always there, which is shaded by the first of them."""
    whose, queue, first = {}, [], None
    for f in m.faces:
        g = group(f.part)
        first = first or g
        whose.setdefault((f.p @ f.part.r.T + f.part.t).tobytes(), set()).add(g)
        if not f.mat.flat:
            queue.append(g)
    queue, known = iter(queue), {}

    def of(corners):
        k = id(corners)
        if k not in known:
            known[k] = whose[corners.tobytes()]
        return known[k]

    def trace(model, pts, nrm, quads):
        # Asked once for each face, in order.
        mine = {next(queue) or first, None}
        return sculpt.trace_all(model, pts, nrm, [q for q in quads if mine & of(q[0])])
    m.trace = trace


def coat(p):
    """The moulding, or what is under it."""
    while p is not None:
        if p.name.startswith(("shell", "mask")) or p.name.endswith("w"):
            return "white"
        if p.name.startswith(("ruff", "skull")) or p.name.endswith("b"):
            return "black"
        p = p.parent
    return None


def top(p):
    while p.parent is not None:
        p = p.parent
    return p.name


# ---------------------------------------------------------------- shapes

def loft(p, mat, rings, name="side", axis=2, caps="", skip=None, ink=None):
    """A skin stretched over rings of points, each a list of (x, y, z) with y up. skip(band, side) leaves a hole. A cap is the letter a
    for the first ring and b for the last."""
    rings = [np.array([(x, -y, z) for x, y, z in r], float) for r in rings]
    n = len(rings[0])
    for band, (a, b) in enumerate(zip(rings, rings[1:])):
        mid = (a.mean(0) + b.mean(0)) / 2
        for i in range(n):
            if skip and skip(band, i):
                continue
            j = (i + 1) % n
            _out(p, mat, [a[i], a[j], b[j], b[i]], mid, name, axis, ink)
    for which, ring, inner in (("a", rings[0], rings[1]), ("b", rings[-1], rings[-2])):
        if which in caps:
            c = ring.mean(0)
            for i in range(0, n, 2):
                _out(p, mat, [c, ring[i], ring[(i + 1) % n], ring[(i + 2) % n]], inner.mean(0), "cap", axis, ink)
    return p


def _out(p, mat, pts, inside, name, axis, ink=None):
    """Turned to face away from a point within."""
    q = np.array(pts)
    n = np.cross(q[1] - q[0], q[2] - q[0])
    if np.linalg.norm(n) < 1e-9:
        n = np.cross(q[2] - q[0], q[3] - q[0])
    if np.linalg.norm(n) < 1e-9:
        return
    if n @ (inside - q.mean(0)) < 0:
        pts = [pts[1], pts[0], pts[3], pts[2]]
    p.model.faces.append(Face(p, mat, pts, name, axis, ink))


def oval(z, cy, w, up, down, n=12, flat=.86, turn=.5):
    """One slice of a hull, square to the way it goes. flat above 1 squares it off, below 1 sharpens it."""
    out = []
    for i in range(n):
        a = 2 * PI * (i + turn) / n
        s, c = math.sin(a), math.cos(a)
        x, y = math.copysign(abs(s) ** flat, s) * w, math.copysign(abs(c) ** flat, c)
        out.append((x, cy + y * (up if y > 0 else down), z))
    return out


# ---------------------------------------------------------------- what it is made of

def gel(tide=0., wear=.9, crack=.2, chip=.1, base=GEL):
    """White gelcoat over glass fibre: hairline crazing, brown runs under every edge, and a green line where the water comes to."""
    def f(s):
        v = s.shade(wear) + .13 + (s.noise(8) - .5) * .12 + (s.speck(.5, 3) - .5) * .04
        c = ramp_pick(base, v)
        run = s.grain(16, 1., 9)
        c = lay(c, (run > .74) & (s.noise(7, 11) > .56), ramp_pick(ramp("#4a4a3a", "#77765c", "#a5a282", "#c9c5a2", "#dcd8b8"), v - .06))
        k = s.cracks(7, 5)
        c = lay(c, (k < .045) & (s.noise(9, 6) > 1 - crack), ramp_pick(FIBRE, v - .2))
        off = s.noise(3.6, 21) * .72 + s.noise(1.1, 22) * .28 + np.clip(.8 - s.edge, 0, 1) * .30
        c = lay(c, off > 1.05 - chip * .5, ramp_pick(FIBRE, v + .02))
        if tide:
            high = 24 - s.world[..., 1]
            line = tide + (s.noise(3, 41) - .5) * 5
            c = lay(c, high < line, ramp_pick(SLIME, v - .12 + (s.speck(.5, 43) - .5) * .2))
            c = lay(c, (high >= line) & (high < line + 1), ramp_pick(FIBRE, v - .1))
        return c
    return draw(f)


def panel(r=CELL, lines=ramp("#2a3038", "#66717a", "#b9c2c4"), live=0., cell=2.5, rail=COPPER):
    """A strip of solar cells with a copper rail down it for a quill. live is how much of it is lit from inside."""
    def f(s):
        v = s.shade(.3) + (s.noise(5) - .5) * .24
        across, along = s.x, s.y
        n = np.floor(along / cell)
        v = v + (sculpt._hash(n.astype(int), n.astype(int) * 0 + s.seed % 89, n.astype(int) * 0, 5) - .5) * .22
        slant = (across + along) % 5 < 1
        c = ramp_pick(r, v + .10 * slant)
        grid = along % cell < .5
        c = lay(c, grid, ramp_pick(lines, .3 + s.noise(3, 7) * .4))
        mid = (across - s.w / 2 >= -.25) & (across - s.w / 2 < .25)
        c = lay(c, mid, ramp_pick(rail, .45 + s.noise(4, 8) * .4))
        e = None
        if live:
            e = mid | grid & (s.noise(3, 9) > 1 - live)
            c = lay(c, e, ramp_pick(AMBER, np.where(mid, .62, .10) + (s.noise(4, 10) - .5) * .5 - .25 * along / s.h))
        rim = s.edge < .5
        c = lay(c, rim & ~mid, rgb(lines[1 if not live else 0]))
        return c, None, e
    return draw(f, lamp=.002 if live else 0)


def plume(r=NIGHT, scale=2.4, shine=.12):
    """Wet black feathers, laid like slates."""
    def f(s):
        row = np.floor(s.y / scale)
        x = s.x + (row % 2) * scale * .6
        u, w = (x % (scale * 1.2)) / (scale * 1.2) - .5, s.y % scale / scale
        edge = w > .92 - 1.5 * u * u * 1.6
        v = s.shade(.3) + .10 + (.5 - w) * -.18 + (s.noise(4) - .5) * .2
        c = ramp_pick(r, v)
        c = lay(c, edge, ramp_pick(r, v - .2))
        return lay(c, (np.abs(u) < .12) & ~edge & (s.noise(5, 9) > .5), ramp_pick(ramp("#16202c", "#24384a", "#3a5a70"), v + shine))
    return draw(f)


def water(foam=.2):
    """In the air, with the light in it."""
    def f(s):
        v = .30 + s.shade(.1) * .45 + (s.noise(3) - .5) * .5 + (s.speck(.5, 3) - .5) * .12
        c = ramp_pick(SPRAY, v)
        return lay(c, s.noise(2.2, 7) > .8 - foam * .7, ramp_pick(SPRAY, .82 + s.speck(.5, 8) * .17))
    return draw(f)


def lake():
    """Standing water seen from above, ragged at the edge, with duckweed on it."""
    def f(s):
        dx, dy = s.x / s.w - .5, s.y / s.h - .5
        d = np.hypot(dx, dy) * 2
        q = np.stack([s.x, s.y, s.x * 0], -1)
        wob = noise(q, 6, s.seed)
        a = d < .74 + .26 * wob
        ring = np.floor((d * 9 - wob * 1.4) * 2).astype(int) % 5 == 0
        c = ramp_pick(WATER, .10 + .24 * noise(q, (9, 3, 9), s.seed + 1) + .12 * ring)
        weed = (noise(q, 3.4, s.seed + 2) > .62) & (d > .5)
        c = lay(c, weed, ramp_pick(LEAF, .35 + sculpt.speck(q, 1, s.seed + 3) * .4))
        c = lay(c, a & (d > .70 + .26 * wob), ramp_pick(WATER, .55 + .3 * sculpt.speck(q, .5, s.seed + 4)))
        return c, a, None
    return draw(f, solid=False, flat=True)


def ripple():
    """One ring of it."""
    def f(s):
        dx, dy = s.x / s.w - .5, s.y / s.h - .5
        d, t = np.hypot(dx, dy) * 2, np.arctan2(dx, dy)
        q = np.stack([np.sin(t) * 6, np.cos(t) * 6, t * 0], -1)
        a = (np.abs(d - .92) < .035) & (noise(q, 2, s.seed) > .36)
        return ramp_pick(WATER, .72 + .2 * noise(q, 1, s.seed + 1)), a, None
    return draw(f, solid=False, flat=True)


def vane():
    """Moulded to look like a feather, by somebody who had looked at one: barbs off a rib, and nicks where they have parted."""
    def f(s):
        off = s.x - s.w / 2
        v = s.shade(.5) + .14 + (s.noise(7) - .5) * .16
        slant = (np.abs(off) * 1.4 + s.y) % 3
        c = ramp_pick(GEL, v + .06 - .16 * (slant < 1))
        c = lay(c, (slant < 1) & (np.abs(off) > s.w * .30) & (s.noise(3, 5) > .45), ramp_pick(GEL, v - .42))
        c = lay(c, np.abs(off) < .5, ramp_pick(GEL, v + .22))
        c = lay(c, s.noise(4, 21) > .82, ramp_pick(FIBRE, v))
        return lay(c, (s.noise(9, 31) > .74) & (np.abs(off) > .5), ramp_pick(ramp("#5a5a48", "#87866c", "#b2b092", "#cfcbaa"), v))
    return draw(f)


WHITEFEATHER, UNDER, BLACKFEATHER, SOOTY = panel(), vane(), panel(NIGHT, NIGHT, .3, 3), plume()


# ---------------------------------------------------------------- its limbs

def feather(p, name, at, long, wide, s, drop=0., cover=0):
    """Hinged at its root and pointing behind it. As it was sold: a slat of moulding with a strip of panel let into it. As it is: black,
    and the current runs down the quill. The game shows one or the other."""
    q = p.part(name, at)
    lie = (PI / 2 - drop, 0, 0)
    w = q.part(name + "w", (0, 0, 0))
    w.box(UNDER, (0, 0, long * .42), (wide, long * .84, 1.1), rot=lie, top=(.8, 1), foot=(1, .9), axis=1)
    w.box(WHITEFEATHER, (0, .62, long * .46), (wide * .62, long * .70, .4), rot=lie, foot=(1, 1), skip="nud", axis=1)
    w.box(UNDER, (0, 0, long * .895), (wide, long * .12, 1), rot=lie, foot=(.78, .9), skip="u", axis=1)
    w.box(UNDER, (0, 0, long * .985), (wide * .78, long * .07, .9), rot=lie, foot=(.35, .7), skip="u", axis=1)
    b = q.part(name + "b", (0, 0, 0))
    n = long * 1.16
    b.box(BLACKFEATHER, (0, 0, n * .40), (wide * .94, n * .80, .9), rot=lie, top=(.7, 1), skip="", axis=1)
    b.box(SOOTY, (s * .3, 0, n * .89), (wide * .94, n * .22, .8), rot=lie, foot=(.2, .6), skip="u", axis=1)
    # Barbs, where something has caught it.
    b.box(SOOTY, (s * wide * .5, 0, n * .62), (1.6, n * .20, .6), rot=(lie[0], 0, 0), lean=(-s * .8, 0), foot=(.3, 1), axis=1)
    if cover:
        w.box(UNDER, (0, .9, cover * .5), (wide * 1.1, cover, 1.2), rot=(lie[0] + .06, 0, 0), foot=(.55, .7), axis=1)
        b.box(SOOTY, (0, .9, cover * .5), (wide * 1.1, cover * 1.1, 1.1), rot=(lie[0] + .10, 0, 0), foot=(.4, .6), axis=1)
    return q


def limb(p, long, r0, r1, s):
    """A length of wing, going out sideways. The moulding is over the front of it only, and what is behind is wet."""
    def ring(x, r, k=1.):
        return [(s * x, math.cos(a) * r * k, -math.sin(a) * r * 1.25 * k) for a in [2 * PI * (i + .5) / 8 for i in range(8)]]
    p.lathe(flesh(ramp("#12080a", "#2a0d12", "#4a151b", "#752429", "#a03c3a"), .2, 0), (0, 0, 0), [(r0 * .6, r0 * .62), (-r0 * .6, r0 * .62)], n=8, caps="ud")
    loft(p, SOOTY, [ring(0, r0, .82), ring(long * .5, (r0 + r1) / 2, .9), ring(long, r1, .82)], axis=0)
    w = p.part(p.name + "w", (0, 0, 0))
    loft(w, gel(0, 1, .3, .12), [ring(-r0 * .3, r0), ring(long * .5, (r0 + r1) / 2 * 1.12), ring(long + r1 * .2, r1)], axis=0, skip=lambda band, i: i in (4, 5, 6) or band == 1 and i == 3)
    return p


ARM, FORE, HAND = 13, 17, 9


def wing(hull, s, n):
    a = hull.part("arm" + n, (s * 11.6, 8.4, -8))
    limb(a, ARM, 4.4, 3.8, s)
    for i in range(3):
        feather(a, "tert%s%d" % (n, i), (s * (3.4 + i * 3.6), -.4 - i * .3, 1.6), 17 + i * 2, 4.6, s, cover=8)
    f = a.part("fore" + n, (s * ARM, 0, 0))
    limb(f, FORE, 3.8, 2.8, s)
    for i in range(6):
        feather(f, "sec%s%d" % (n, i), (s * (1.4 + i * 2.8), -.2 - i * .34, 1.4), 23 + i * .8, 4.8, s, cover=10)
    h = f.part("hand" + n, (s * FORE, 0, 0))
    limb(h, HAND, 2.9, 1.8, s)
    for i in range(7):
        feather(h, "prim%s%d" % (n, i), (s * (.8 + i * 1.35), .1 + i * .30, .8 - i * .2), 30 - abs(i - 3) * 1.6, 5, s, cover=8 if i < 5 else 0)
    # The spur a swan has on its wrist, which on this one is a boathook.
    h.box(metal(STEEL, .3, 1.2, .1), (s * 1, .4, -3.4), (2, 2, 5), foot=(1, 1), axis=2)
    h.box(metal(STEEL, .2, 1.3, .1), (s * 1, .4, -6.6), (1.2, 3.4, 1.4), top=(.3, .3), lean=(0, -1.4))
    return a


NECK, LEN = 8, 5.8
REST = (.70, -.20, -.52, -.48, -.12, .34, .55, .50)


def neck(p):
    at = p
    for i in range(NECK):
        q = at.part("neck%d" % i, (0, 12, -15.4) if i == 0 else (0, LEN, 0), (REST[i], 0, 0))
        r0, r1 = 6.2 - i * .36, 6.2 - (i + 1) * .36
        # What is inside: it was never told how long a neck has to be.
        q.lathe(SOOTY, (0, 0, 0), [(LEN + 1, r1 * .74), (LEN * .4, (r0 + r1) * .39), (-1, r0 * .74)], n=8)
        for k in range(3):
            q.lathe(flesh(ramp("#12080a", "#2a0d12", "#4a151b", "#752429", "#a03c3a"), .2, 0), (0, .2 + k * 2, 0), [(.5, r0 * .77), (-.5, r0 * .77)], n=8, caps="ud")
        # Ruffled up. Shown once there is nothing over it.
        u = q.part("ruff%d" % i, (0, 0, 0))
        for j in range(7):
            a = j * 2 * PI / 7 + i * .45
            u.box(SOOTY, (-math.sin(a) * r0 * .84, 1.8, -math.cos(a) * r0 * .84), (r0 * .82, 6.4, 1), rot=(.34, a, 0), top=(1, 1), foot=(.3, .4), axis=1)
        if i % 2 == 0:
            u.box(glow(AMBER, .006, .3), (0, 2.6, r0 * .86), (1, 4.6, .6), axis=1)
        # The two halves of the moulding, which meet down the front and the back.
        for s, n in SIDES:
            h = q.part("shell%s%d" % (n, i), (0, 0, r0 * .7))
            side = (lambda band, k, s=s: (k < 4) != (s < 0))
            h.lathe(gel(0, .7, .25, .10), (0, 0, -r0 * .7), [(LEN * 1.02, r1 * .99), (LEN * .5, (r0 + r1) * .51), (-.3, r0 * 1.02)], n=8, turn=0, gap=side, inside=enamel(FIBRE, .2, SLIME))
            # Flanges, with a bolt here and there that is still in.
            for z in (-1, 1):
                h.box(gel(0, .4, 0, .3), (s * .42, LEN * .5, -r0 * .7 + z * (r0 + r1) * .52), (.8, LEN * .96, 1.1), rot=(z * .06, 0, 0), axis=1)
                if (i + (z > 0)) % 3 == 0:
                    h.box(metal(COPPER, .5), (s * .9, LEN * .5, -r0 * .7 + z * (r0 + r1) * .55), (.9, .9, .9))
        at = q
    return at


def head(p):
    h = p.part("head", (0, LEN, 0), (-sum(REST), 0, 0))
    h.lathe(SOOTY, (0, 0, 0), [(3.4, 2.4), (0, 3.2), (-2.4, 3)], n=8, caps="u")
    # What is really looking.
    k = h.part("skull", (0, 2.4, 0))
    loft(k, SOOTY, [oval(4.6, .4, 2.4, 2, 2.4, 8), oval(1.6, .8, 4.2, 3.6, 3.4, 8), oval(-3, .8, 4.4, 3.4, 3.2, 8), oval(-7, 0, 3.1, 2.4, 2.4, 8)], caps="ab")
    for j in range(5):
        k.box(SOOTY, ((j - 2) * 1.5, 4 + (j % 2) * .6, 2.2), (1.5, 5.6 - abs(j - 2), .8), rot=(-.75, 0, (j - 2) * -.16), top=(.3, .5), axis=1)
    bone = hide(SCARLET, .2, long=7, bright=.05)
    for s, n in SIDES:
        e = k.part("eye" + n, (s * 4.2, 1.7, -3.4), (0, -s * .22, 0))
        e.box(glow(AMBER, .03, .45), (0, 0, 0), (1, 3, 3.4), skip="e" if s < 0 else "w", ink=picture(["yyyyyyy", "yyookyy", "yookkky", "yookkky", "yyookyy", "yyyyyyy"], {"y": "#ffd766", "o": "#e0701a", "k": "#160302"}, "w" if s < 0 else "e", shine="yo"))
        e.box(bone, (s * .1, 1.9, -.2), (1.4, 1.2, 4.6), rot=(.34, 0, 0), axis=2)
    up = k.part("billU", (0, .4, -6))
    loft(up, bone, [oval(0, .5, 3.1, 2.6, 1, 8), oval(-4, .1, 2.8, 1.6, .9, 8), oval(-10, -.7, 2.9, 1.1, .7, 8), oval(-13.4, -1.3, 2, .7, .7, 8)], caps="b")
    up.box(enamel(WHITE, .1, WHITE), (0, -.35, -11), (6, 1.5, 1.3), axis=0)
    up.box(hide(SCARLET, 0, bright=-.12), (0, 2.4, -.6), (3, 2.4, 3.4), top=(.6, .6))
    up.box(metal(CAST, 0), (0, -1.6, -13.6), (1.8, 1.8, 1.4), foot=(.5, .6))
    low = k.part("billL", (0, -1.2, -5.4))
    loft(low, bone, [oval(0, -.4, 2.7, 1, 1.2, 8), oval(-5, -.4, 2.5, .8, 1, 8), oval(-11.6, -.3, 1.9, .6, .7, 8)], caps="b")
    low.box(flesh(bright=.1), (0, .5, -5.4), (3.4, .6, 9.6), axis=2)
    # A swan has a comb along the edge of its bill, for straining weed. This one has let it grow.
    for s in (-1, 1):
        for i in range(8):
            for q, d, y in ((up, 1, -.9), (low, -1, .8)):
                w = 2.6 - i * .07
                q.box(hide(ramp("#4a3a2a", "#8c7a58", "#c9b88c", "#f0e6c4"), 0, bright=.1), (s * w, y - d * .9, -1.6 - i * 1.35), (.7, 2.2 if i % 2 else 1.5, .9), top=(1, 1) if d > 0 else (.3, .3), foot=(.3, .3) if d > 0 else (1, 1))
    t = low.part("tongue", (0, .8, -2))
    t.box(flesh(bright=.16), (0, .3, -4), (2.6, 1, 8), foot=(.8, 1), axis=2)
    t.box(flesh(bright=.2), (0, .5, -8.6), (1.8, .9, 2), axis=2)
    k.box(glow(FIRE, .04, .3), (0, -.4, -5.6), (3.4, 1.8, 1), skip="s")
    # What it was sold with: a face, with its eyes shut and a small smile, in two halves.
    lash = [".kkkkkkkkk..", "kk.......kk.", "k.........kk", "..........k.", "............"]
    lash = ["............", "k..........k", "kk........kk", ".kkk....kkk.", "..kkkkkkkk..", ".k..k..k..k.", "k...k..k...k"]
    skin = gel(0, 1, .7, .22)
    for s, n in SIDES:
        q = h.part("mask" + n, (0, 2.6, 5.6))
        half = lambda z, cy, w, up_, down: [v for v in oval(z - 5.6, cy, w, up_, down, 12, .9, 0) if v[0] * s >= -.01]
        rings = [half(5.4, .4, 2.6, 2.4, 3), half(2, 1, 5.2, 4.8, 4.8), half(-3.4, 1, 5.5, 4.6, 4.6), half(-7.6, .2, 4.2, 3.4, 3.6)]
        rings = [sorted(r, key=lambda v: -v[1]) for r in rings]
        loft(q, skin, rings, skip=lambda band, i: i == 6)
        # Eye, brow, cheek.
        q.box(gel(0, 1, .1, 0), (s * 5.45, 1.5, -6.6), (.7, 3.6, 6), skip="n", rot=(0, -s * .10, 0), ink=picture(lash, {"k": "#1a1512"}, "w" if s < 0 else "e"))
        q.box(enamel(ramp("#5c1c14", "#a03a2a", "#d8705a", "#eb9c86"), .3, GEL), (s * 5.2, -1.6, -8.4), (.7, 1.7, 2.2))
        lore = enamel(NIGHT, .15, CAST)
        q.box(lore, (s * 2.3, 1, -13.4), (4.4, 5.4, 1.6))
        beak = enamel(ORANGE, .30, GEL)
        q.box(beak, (s * 1.8, .8, -17.6), (3.6, 4.4, 8), top=(.55, 1), axis=2)
        q.box(beak, (s * 1.7, -.2, -23.2), (3.4, 2.8, 4), top=(.6, .9), axis=2)
        q.box(lore, (s * 1, .5, -25.6), (2, 1.8, 1.2), top=(.6, .8))
        q.box(lore, (s * 1.3, 3.8, -14.6), (2.6, 2, 3), top=(.5, .6))
        # The smile, painted on.
        q.box(lore, (s * 3.75, -.6, -17.4), (.3, .5, 7), rot=(.10, 0, 0), axis=2)
        for i in range(6):
            q.box(hide(ramp("#4a3a2a", "#8c7a58", "#c9b88c", "#f0e6c4"), 0, bright=.1), (s * .5, .4 - i % 2 * 1.2, -15 - i * 1.6), (1, 1.1, .8), axis=0)
    return h


def foot(p, name, angle):
    """One blade of the paddle: a webbed foot, sole to the water."""
    q = p.part(name, (0, 0, 0), (angle, 0, 0))
    q.box(hide(ramp("#0c0a0a", "#1c1716", "#332926", "#53423a", "#7a6250"), .4, ribs=1.6), (0, -4.4, 0), (1.9, 6, 1.9), foot=(.8, .8), axis=1)
    q.box(flesh(ramp("#1d0a06", "#4a180c", "#8a3414", "#c85f22", "#ee9444"), 0, .02), (0, -7.4, 0), (2.6, 1.8, 2.6))
    q.box(hide(ORANGE, .5, bright=-.05), (0, -9.8, .5), (3, 4.6, .8), rot=(.18, 0, 0), foot=(2.3, .7), axis=1)
    for x in (-1, 0, 1):
        q.box(hide(ORANGE, .1, ribs=1.2, bright=.04), (x * 1.6, -9.8, .1), (1, 5.4, 1.3), rot=(.18, 0, x * .32), foot=(.8, .7), axis=1)
        q.box(metal(CAST, 0), (x * 2.7, -12.4, .9), (.8, 1.3, .9), foot=(.4, .4))
    return q


@model
def swan(m):
    m.fire = (255, 180, 70)
    tide = gel(5.4)
    pond = m.part("pond", (0, .14, 0))
    pond.box(lake(), (0, 0, 2), (56, 0, 60), skip="nsewd")
    for i in range(3):
        m.part("ripple%d" % i, (0, .2 + i * .02, 0)).box(ripple(), (0, 0, 0), (52, 0, 52), skip="nsewd")
    hull = m.part("hull", (0, 9, 0))
    rings = [oval(-22, 7, 3.6, 4, 5), oval(-19.4, 5.6, 8.4, 6.4, 9.4), oval(-14, 3.6, 12, 8.6, 11), oval(-6, 2.8, 13.4, 8, 11), oval(6, 2.8, 13, 7.6, 11),
             oval(14, 4, 11, 7.4, 10), oval(20, 6.6, 7.4, 6.4, 8.4), oval(25.6, 11, 3.2, 3.6, 4)]
    # Open on top between the shoulders and the tail.
    loft(hull, tide, rings, caps="ab", skip=lambda band, i: band in (3, 4) and i in (0, 10, 11))
    deck, trim = gel(0, .8, .3, .5), metal(STEEL, .2, 1.2, .18)
    hull.box(dark("#0b100e"), (0, 1.4, 4), (19, 1, 19), skip="d")
    for s, n in SIDES:
        hull.box(deck, (s * 9.2, 6, 4), (1, 9, 20))
        hull.box(enamel(JACKET, .35, GEL), (s * 9.6, 10.9, 4), (2.6, 1.4, 21), axis=2)
    hull.box(deck, (0, 6, 14), (18, 9, 1))
    hull.box(deck, (0, 6, -6), (18, 9, 1))
    hull.box(enamel(JACKET, .35, GEL), (0, 10.9, -6.2), (18, 1.6, 2.2), axis=0)
    # The dashboard: a wheel nobody is holding, and a clock that ran out.
    hull.box(enamel(ramp("#0d1f24", "#173840", "#245560", "#3a7a82", "#6aa8a8"), .4), (0, 12, -7), (12, 3.4, 2.4), top=(.9, .6))
    hull.box(glow(ramp("#5a0a06", "#c42010", "#ff5a30", "#ffc0a0"), .02, .3), (0, 12, -5.7), (7.4, 2.6, .3), skip="n", ink=picture(["kkkkkkkkkkkkkkk", "krrkrrkkkrrkrrk", "krkrkrkrkrkrkrk", "krkrkrkkkrkrkrk", "krrkrrkrkrrkrrk"], {"k": "#1a0504", "r": "#ff5a30"}, "s", shine="r"))
    # Two seats, and whoever is still in them. The jackets did not float. Something has filled them since.
    for i, (s, n) in enumerate(SIDES):
        hull.box(enamel(ramp("#0d1f24", "#173840", "#245560", "#3a7a82", "#6aa8a8"), .5, GEL), (s * 4.5, 4.2, 6), (7.4, 3.6, 8))
        hull.box(enamel(ramp("#0d1f24", "#173840", "#245560", "#3a7a82", "#6aa8a8"), .5, GEL), (s * 4.5, 9.4, 11), (7.4, 9, 2), rot=(-.16, 0, 0), top=(.85, 1))
        r = hull.part("rider" + n, (s * 4.5, 6, 6.6), (.10 * i, 0, s * .06))
        vest = enamel(JACKET, .22, ramp("#4a1a10", "#7a3018"))
        web = enamel(ramp("#0c0c0e", "#1c1c20", "#303036", "#4a4a52"), 0, CAST)
        r.box(vest, (0, 4.6, 0), (7, 8.4, 4.6), top=(.95, .9), foot=(.85, .9))
        r.box(vest, (0, 9.2, 1.2), (6.4, 2.6, 2.6))
        for x in (-1, 1):
            r.box(vest, (x * 2.1, 5, -2.5), (2.6, 7.4, 1.4))
        for y in (3.2, 6.4):
            r.box(web, (0, y, 0), (7.4, .9, 6.4), axis=0)
            r.box(trim, (0, y, -3.3), (1.6, 1.5, .6))
        r.box(enamel(ramp("#6a5a10", "#b89c1c", "#f0d83a", "#fff6a0"), .1), (0, 8.9, -2.4), (5, .9, .5))
        r.box(dark(), (0, 9.2, -.4), (3, 1.2, 2.4))
        reed = r.part("reed" + n, (0, 8.6, 0))
        for j, (x, z, h, lean) in enumerate(((0, 0, 11 - i * 2, .1), (1.6, .6, 8, .3), (-1.5, .4, 9, -.28), (.6, -1, 6.4, .16), (-.8, -.8, 5, -.4))):
            reed.rope(hide(REED, .1, bright=.04), [(x * .5, 0, z * .5), (x * .8, h * .5, z), (x + lean * h * .5, h, z - lean)], .55, .7)
            if j < 3:
                top = (x + lean * h * .5, h, z - lean)
                reed.lathe(hide(MACE, .1, long=1.4), top, [(5.4, .7), (5, 1.35), (.6, 1.35), (0, .6)], n=6, caps="ud", rot=(0, 0, lean * .8))
                reed.box(hide(REED, 0), (top[0] + lean * 3.2, top[1] + 6.2, top[2]), (.5, 2.4, .5))
        for x in (-1, 1):
            # Sleeves of sedge, reaching for the wheel and the rail.
            r.rope(hide(REED, .2), [(x * 3.2, 7.4, 0), (x * 4.2, 5, -3), (x * 2.6, 5.4, -7.4), (x * 2.2, 6.4, -9.6)], .95, .5)
            r.rope(hide(REED, .3), [(x * 1.6, .6, -1), (x * 1.8, .4, -6), (x * 1.6, -2, -8)], 1.2, .7)
    crank = hull.part("crank", (0, 3, -2.6))
    crank.box(trim, (0, 0, 0), (17, .9, .9))
    for i, x in enumerate((-6.4, -2.6, 2.6, 6.4)):
        k = 1 if i % 2 else -1
        crank.box(trim, (x, k * 1.2, 0), (.8, 2.8, .8))
        crank.box(enamel(ramp("#0c0b0c", "#1f1c1c", "#383232", "#554c48"), 0, CAST), (x, k * 2.6, 0), (2.4, .8, 2))
    bar = hull.part("bar", (0, 11, 13))
    for s in (-1, 1):
        bar.rope(trim, [(s * 9.4, 0, 0), (s * 9.4, 2.6, -8), (s * 9, 2, -13)], .6)
    bar.box(trim, (0, 2, -13), (18, 1.2, 1.2))
    bar.box(enamel(ramp("#0c0b0c", "#1f1c1c", "#383232", "#554c48"), 0, CAST), (0, 2, -13), (8, 1.9, 1.9))
    # A lifebelt, which it wears.
    belt = hull.part("belt", (0, 12.4, -15.2), (REST[0] * .8, 0, 0))
    for i in range(12):
        a, b = i * PI / 6, (i + 1) * PI / 6
        r = 8.4
        red = i % 3 == 0
        mat = enamel(SCARLET, .3, WHITE) if red else enamel(WHITE, .3, ramp("#6a5a3a", "#94835a", "#b8a878"))
        belt.box(mat, (math.sin((a + b) / 2) * r, 0, math.cos((a + b) / 2) * r), (4.9, 3.4, 3.6), rot=(0, (a + b) / 2, 0), axis=0)
        if red:
            belt.box(hide(ramp("#8a7a50", "#b8a878", "#d8cca0"), 0), (math.sin(a) * (r + 1.9), -.2, math.cos(a) * (r + 1.9)), (.7, 1, 5), rot=(0, a + PI / 2, .3), axis=2)
    # Number nine, on the bow.
    plate = enamel(SCARLET, .25, GEL)
    nine = ["..wwwwww..", ".wwwwwwww.", "ww......ww", "ww......ww", ".wwwwwwwww", "..wwwwwwww", "........ww", ".......ww.", ".wwwwwww..", ".wwwww...."]
    hull.lathe(plate, (0, 3.6, -21.6), [(.9, 5), (-.9, 5.4)], n=10, caps="u", rot=(PI / 2 + .16, 0, 0))
    hull.box(enamel(SCARLET, .1, GEL), (0, 3.8, -22.7), (6, 6.4, .5), rot=(.16, 0, 0), ink=art(nine, {"w": "#f8f3e2"}, at=(1, 2)))
    for s, n in SIDES:
        # Where the paddles were.
        x = s * 15.4
        w = hull.part("wheel" + n, (x, 3.4, 4))
        w.lathe(metal(COPPER, .4, 1.1, .1), (0, 0, 0), [(3.4, 2.6), (-3.4, 2.6)], n=8, caps="ud", rot=(0, 0, PI / 2))
        w.lathe(flesh(ramp("#1d0a06", "#4a180c", "#8a3414", "#c85f22", "#ee9444"), .2, 0), (0, 0, 0), [(1.6, 4), (-1.6, 4)], n=8, caps="ud", rot=(0, 0, PI / 2))
        for i in range(7):
            foot(w, "foot%s%d" % (n, i), i * 2 * PI / 7)
        wing(hull, s, n)
    tail = hull.part("tail", (0, 14, 21), (.55, 0, 0))
    for i in range(5):
        feather(tail, "tail%d" % i, ((i - 2) * 1.9, -abs(i - 2) * .5, 0), 17 - abs(i - 2) * 2, 4.2, 1 if i > 1 else -1, cover=8)
    # What it has picked up: weed over the bow, moss along the tide line, a branch that has struck.
    weed = hide(LEAF, .2, long=3)
    for i in range(9):
        s = 1 if i % 2 else -1
        z = -17 + i * 4.4
        hull.rope(weed, [(s * (8 + 5 * math.sin((z + 22) / 44 * PI)), 1, z), (s * (9.4 + 5 * math.sin((z + 22) / 44 * PI)), -3, z + .8), (s * (8.6 + 5 * math.sin((z + 22) / 44 * PI)), -7.4 + i % 3, z + 1.6)], 1.1, .5)
    head(neck(hull))


# ---------------------------------------------------------------- the small ones, and what it leaves about

@model
def swan_props(m):
    """Every piece stands on the floor at the origin and is drawn by itself, by client/render/SwanProps."""
    m.fire = (255, 180, 70)
    at = (0, 0, 0)
    down = hide(ramp("#4c4844", "#75706a", "#a09a90", "#c4bdb0", "#e0dacb", "#f6f1e4"), 0, long=1.6, bright=.08)
    for name, dusk in (("cygnet", False), ("cygnet2", True)):
        c = m.part(name, at)
        fluff = hide(NIGHT, 0, long=1.6, bright=.1) if dusk else down
        tub = enamel(SCARLET, .3, FIBRE) if dusk else gel(1.6, 1, .4, .3)
        loft(c, tub, [oval(-6, 3.6, 2.4, 1.4, 2.4, 8), oval(-3.6, 3, 4, 1.8, 2.8, 8), oval(2.4, 3, 4, 1.8, 2.8, 8), oval(6, 4.4, 1.8, 1.4, 2, 8)], caps="ab")
        c.box(fluff, (0, 5.4, .6), (6.2, 4.4, 8), top=(.75, .8), foot=(.95, .95))
        c.box(fluff, (0, 5.6, 5.2), (2.6, 2.4, 2.6), rot=(-.5, 0, 0), top=(.4, .4))
        c.box(fluff, (0, 8.6, -3), (2.6, 6, 2.6), rot=(.14, 0, 0))
        h = c.part(name + "_head", (0, 11.4, -3.6))
        h.box(fluff, (0, .6, -.2), (4, 3.8, 4.4), top=(.8, .8))
        h.box(fluff, (0, 3, .6), (1.6, 1.8, 1.2), rot=(-.4, 0, 0), top=(.3, .3))
        h.box(enamel(SCARLET if dusk else ramp("#17171b", "#2b2a2e", "#454347", "#666268"), 0, CAST), (0, -.2, -3.8), (2.2, 1.3, 3.2), top=(.7, .9))
        for s in (-1, 1):
            h.box(glow(AMBER, .01, .6) if dusk else metal(CAST, 0), (s * 1.95, .9, -1.2), (.5, 1.2, 1.2))
            w = c.part(name + "_foot" + ("R" if s < 0 else "L"), (s * 4.1, 2.8, .4))
            for i in range(5):
                a = i * 2 * PI / 5
                w.box(hide(ORANGE, .1), (0, -math.cos(a) * 1.9, math.sin(a) * 1.9), (1.2, 2.6, .6), rot=(a, 0, 0), foot=(1.8, .8))
    # Water, thrown up.
    for name, big in (("splash", 1.), ("spray", .55)):
        q = m.part(name, at)
        for i in range(9):
            a = i * 2.4
            r = (1.4 + i % 3 * 1.7) * big
            tall = (13 - i % 3 * 3.4 - i % 2 * 2) * big
            q.box(water(.25), (math.sin(a) * r, tall / 2, math.cos(a) * r), (3 * big, tall, 3 * big), top=(.35, .35), rot=(math.cos(a) * .16, 0, -math.sin(a) * .16), axis=1)
            q.box(water(.6), (math.sin(a) * r * 1.7, tall + 1.4 * big, math.cos(a) * r * 1.7), (1.5 * big, 1.5 * big, 1.5 * big), rot=(a, a, 0))
    # A length of its wake: a low curl with foam on it.
    c = m.part("curl", at)
    for i, (z, h) in enumerate(((-4, 2.4), (0, 4), (4, 3))):
        c.box(water(.2), (0, h / 2, z), (3.6, h, 4.2), top=(.5, 1), lean=(.8, 0), axis=2)
        c.box(water(.8), (.9, h + .3, z), (1.9, 1, 4.3), rot=(0, 0, .3), axis=2)
    # Moulted.
    for name, mat, tip in (("quill", WHITEFEATHER, UNDER), ("quill2", BLACKFEATHER, SOOTY)):
        q = m.part(name, at)
        q.box(mat, (0, 7, 0), (4.4, 14, 1), foot=(.9, 1), axis=1)
        q.box(tip, (0, 15.6, 0), (4.4, 3.4, .9), top=(.4, .6), axis=1)
        q.box(metal(COPPER, .1, 1.1), (0, .4, 0), (.8, 3, .8), foot=(.3, .3))
    # The moulding, coming off.
    for i in range(3):
        q = m.part("shard%d" % i, at)
        q.box(gel(0, .8, .5, .1), (0, 2, 0), (7 - i, 5, 1.2), top=(.6, 1), lean=(1.4 - i, .8), foot=(.8, 1))
        q.box(enamel(FIBRE, .1, GEL), (.4, 1.8, .8), (5.6 - i, 4, .5), top=(.6, 1), lean=(1.4 - i, .6), foot=(.8, 1))


def write():
    for name in MODELS:
        sculpt.export(MODELS[name]())
