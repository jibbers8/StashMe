"""What the weapons and the props of the skills are made of, and how they are built: painted street metal, bark, flesh, glass and sap. Shapes come from
sculpt.py, which says how a model is written down. Here the hand is at y = 0, the haft runs up, and the edge faces the front (-z).

Tones are few and hard, so that a thing in the hand is made of the same pixels as the room behind it.
"""
import math

import numpy as np

from . import common, sculpt
from .common import ramp, rgb
from .sculpt import Mat, ramp_pick, rotation
from .stuff import draw, lay

PI = math.pi

RED = ramp("#240a0b", "#4e1412", "#80201a", "#b03226", "#d4523a", "#ec8562")
CREAM = ramp("#3b3a31", "#6c6a5b", "#9c9983", "#c9c5aa", "#ebe6cd")
COUNCIL = ramp("#0d1f1a", "#17352a", "#254f3e", "#386d54", "#558d6d", "#7fb08c")
HAZARD = ramp("#3d2a0c", "#7a5614", "#b8841e", "#e2b23a", "#f6d978")
ORANGE = ramp("#2c1008", "#632410", "#9a3e1a", "#cc5f28", "#e98a48", "#f7b87c")
BLUE = ramp("#101c26", "#1c3140", "#2e4c5f", "#466c80", "#6b929f", "#9dbbbd")
STEEL = ramp("#15191a", "#2a3132", "#465050", "#6b7671", "#98a197", "#c8ccbc", "#f1efdc")
IRON = ramp("#0e1011", "#1b1f20", "#2d3334", "#454d4b", "#666f69", "#8f978b")
COPPER = ramp("#25110a", "#4f2614", "#823f20", "#b46433", "#db9253", "#f5c688")
BRASS = ramp("#2a1a0a", "#5a3b14", "#906423", "#c4943a", "#e8c263", "#fbe9a6")
RUST = ramp("#1d0d08", "#3c1c10", "#643018", "#8c4a26", "#b06c3c")
BARK = ramp("#14100c", "#271f17", "#3f3326", "#5a4936", "#78634a", "#99825f")
WOOD = ramp("#4a2c18", "#744826", "#a06a3a", "#c89558", "#e6c088", "#f6dfb4")
FLESH = ramp("#250b0f", "#50171a", "#842a2a", "#b2463c", "#d5735c", "#eca48a")
LEAF = ramp("#10241a", "#1b3f26", "#2d602f", "#48853a", "#78ad48", "#b5d467")
RUBBER = ramp("#0b0c0c", "#161819", "#242728", "#383c3c", "#535856")
WAX = ramp("#4a240a", "#8a4c12", "#c67d20", "#e8ab42", "#f9d684", "#fff3c4")
BONE = ramp("#453c2e", "#766a52", "#a99b7a", "#d3c7a3", "#f0e8cc")
CLOTH = ramp("#45433c", "#73705f", "#a19c86", "#cbc5ab", "#ebe5cc")
GLASS = ramp("#0f2a24", "#1d4a3c", "#33745a", "#5ba37c", "#9ad3a0", "#dcf7cd")
CERAMIC = ramp("#1f0f0b", "#40201a", "#6a382a", "#955440", "#c07e60", "#e5b594")

SAP = ramp("#6a1016", "#b3242a", "#ea4d3e", "#ff8f62", "#ffd9a0")
AMBER = ramp("#6e3206", "#b8660f", "#ee9a26", "#ffc95e", "#fff2bd")
COLD = ramp("#245468", "#4a94ac", "#86cfe0", "#c4f0f6", "#ffffff")
VOLT = ramp("#5c5210", "#a89a1c", "#e4da4a", "#f8f49a", "#ffffff")
SPORE = ramp("#35264e", "#62488a", "#9572c6", "#c3a6ea", "#f0e2ff")
LIME = ramp("#2e4a0e", "#5a8a1a", "#94c834", "#cdee6e", "#f6ffc6")
GO = ramp("#0a4a30", "#168a50", "#3cd07a", "#9af7a8", "#eaffdc")
EMBER = ramp("#5c1206", "#aa2f0c", "#ec6a1e", "#ffae48", "#fff0b4")


# ---------------------------------------------------------------- surfaces

def paint(r, chips=.3, under=RUST, tone=.12, mark=None, wear=.8):
    """Street enamel: flat, a few hard tones, broken along its edges down to the metal. mark(s) gives (mask, ramp) pairs painted on it."""
    def f(s):
        v = s.shade(.15) + tone + (s.noise(5) - .5) * .22
        c = ramp_pick(r, v)
        for on, other in (mark(s) if mark else ()):
            c = lay(c, on, ramp_pick(other, v + .04))
        gone = s.noise(2.6, 21) * .62 + s.speck(1, 22) * .26 + np.where(s.edge < 1, .16, 0) + (1 - s.ao) * .12
        off = gone > 1.04 - chips * .6
        near = (gone > .98 - chips * .6) & ~off
        c = lay(c, near, ramp_pick(r, v + .24))
        return lay(c, off, ramp_pick(under, v + .02))
    return draw(f)


def metal(r=STEEL, base=.0, rough=.3, rust=0., wear=.9):
    def f(s):
        v = s.shade(wear) + base + (s.noise(3.4) - .5) * rough + (s.speck(1, 3) - .5) * .1
        c = ramp_pick(r, v)
        if rust:
            c = lay(c, s.noise(3, 21) * .75 + s.speck(1, 22) * .22 + (1 - s.ao) * .25 > 1.03 - rust, ramp_pick(RUST, v + .1))
        return c
    return draw(f)


def ground(r=STEEL, edge=None, back=None, lit=None, line=1.):
    """A blade: dark at the back and bright at the edge. edge(p) is how far a point is from the edge, in units."""
    def f(s):
        d = edge(s.world)
        v = .34 + (s.noise(4) - .5) * .28 + (s.speck(1, 3) - .5) * .1 + np.where(s.edge < .5, .08, 0)
        v = np.where(d < 2.6 * line, .62 + (s.speck(1, 5) - .5) * .12, v)
        v = np.where(d < 1.1 * line, .98, v)
        c = ramp_pick(r, v)
        if back:
            c = lay(c, (d > 2.6 * line) & (s.noise(3, 21) * .8 + s.speck(1, 22) * .2 > .62), ramp_pick(back, v + .1))
        e = None
        if lit:
            e = d < 1.1 * line
            c = lay(c, e, ramp_pick(lit, .62 + s.noise(2, 9) * .4))
        return c, None, e
    return draw(f)


def bark(r=BARK, moss=0., rings=True):
    """Ropes of bark along the limb. Where one has been cut across, its rings."""
    def f(s):
        g = s.grain(12, 1.2)
        v = s.shade(.4) + (g - .5) * .62 + (s.speck(1, 4) - .5) * .12
        c = ramp_pick(r, v)
        if rings and s.name in "ud" and min(s.w, s.h) > 2:
            d = np.hypot(s.x - s.w * .46, s.y - s.h * .52)
            c = ramp_pick(WOOD, np.where(np.floor(d + s.noise(2, 8) * .6) % 2 < 1, .62, .4))
            c = lay(c, s.edge < .5, rgb(r[1]))
        if moss:
            c = lay(c, s.noise(3.4, 31) * .8 + s.speck(1, 32) * .2 + s.up * .1 > 1 - moss, ramp_pick(LEAF, v + .1))
        return c
    return draw(f)


def grain(r=WOOD, polish=.0):
    def f(s):
        v = s.shade(.5) + polish + (s.grain(9, 1) - .5) * .42 + (s.speck(1, 3) - .5) * .08
        return ramp_pick(r, v)
    return draw(f)


def flesh(r=FLESH, veins=.5, wet=.0):
    def f(s):
        v = s.shade(.25) + .06 + (s.noise(2.6) - .5) * .34 + (s.speck(1, 3) - .5) * .1
        c = ramp_pick(r, v)
        k = s.cracks(3.4, 3)
        c = lay(c, (k < .12) & (s.noise(5, 6) > 1 - veins), ramp_pick(r, v - .26))
        if wet:
            c = lay(c, s.speck(1, 44) > 1 - wet, rgb(r[-1]))
        return c
    return draw(f)


def rubber(r=RUBBER, ribs=0.):
    def f(s):
        v = s.shade(.5) + .1 + (s.noise(3) - .5) * .2
        if ribs:
            v = np.where((s.y if s.axis == 1 else s.x) % ribs < ribs * .4, v - .3, v + .08)
        return ramp_pick(r, v)
    return draw(f)


def wrap(r=CLOTH, pitch=2., stain=None):
    """Tape or gauze wound on by somebody in a hurry."""
    def f(s):
        k = (s.world[..., 1] + s.x * .55) % pitch / pitch
        v = s.shade(.1) + .08 + np.where(k < .26, -.34, np.where(k > .74, .1, 0)) + (s.speck(1, 3) - .5) * .14
        c = ramp_pick(r, v)
        if stain:
            c = lay(c, s.noise(3, 14) > .6, ramp_pick(stain, v))
        return c
    return draw(f)


def rope(r=CLOTH, wide=1.5, fleck=None):
    def f(s):
        k = (s.y + s.x) % wide / wide
        v = s.shade(.1) + np.where(k < .4, -.26, .1)
        c = ramp_pick(r, v)
        return lay(c, (k > .6) & (np.floor((s.y + s.x) / wide) % 3 == 0), rgb(fleck)) if fleck else c
    return draw(f)


def leaf(r=LEAF, vein=None, lit=False, bite=.12, tone=0.):
    """One leaf to a sheet, its stalk at the foot. Drawn on a flat piece with s.w across and s.h along."""
    def f(s):
        t = 1 - s.y / s.h
        u = np.abs(s.x / s.w - .5) * 2
        wide = np.sin(PI * np.clip(t * .94 + .06, 0, 1) ** .72) ** .8
        a = (u < wide - bite * (s.speck(1, 7) > .72)) | (u * s.w < .7) & (t < .96)
        side = np.abs(t * s.h * .8 - u * s.w * .55) % 2.2 < .55
        v = .46 + tone + np.where(s.x < s.w / 2, .12, -.08) + (s.noise(3) - .5) * .3 - np.where(side, .14, 0) + np.where(u > wide - .24, .1, 0)
        c = ramp_pick(r, v)
        rib = u * s.w < .55
        c = lay(c, rib, ramp_pick(vein or r, v + .3))
        return c, a, (rib | side & (u < wide - .3)) & a if lit else None
    return draw(f, solid=False)


def petal(r=RED, throat=None, lit=False):
    def f(s):
        t = 1 - s.y / s.h
        u = np.abs(s.x / s.w - .5) * 2
        a = u < np.sin(PI * np.clip(t * .8 + .2, 0, 1)) ** .5 - .1 * (s.speck(1, 7) > .8)
        v = .36 + .34 * t + np.where(np.floor(s.x * 2) % 3 == 0, -.12, 0) + (s.noise(3) - .5) * .2
        c = ramp_pick(r, v)
        e = None
        if throat:
            deep = t < .3 + .2 * s.speck(1, 5)
            c = lay(c, deep, ramp_pick(throat, .9 - t))
            e = deep & a if lit else None
        return c, a, e
    return draw(f, solid=False)


def glow(r=AMBER, low=.45, power=.012, solid=True):
    """All light. Hottest in the middle, in steps."""
    def f(s):
        d = np.minimum(1, s.edge / max(.6, min(s.w, s.h) * .5))
        v = low + d * (1 - low) * .8 + (s.speck(1, 3) - .5) * .24
        return ramp_pick(r, v), None, np.ones(s.x.shape, bool)
    return draw(f, lamp=power, flat=True, solid=solid)


def seam(r=AMBER, under=None, cell=4, wide=.1, much=.6):
    """Something else, cracked, with light in the cracks."""
    def f(s):
        c, a, e = under.draw(s)
        k = s.cracks(cell, 53)
        hot = (k < wide) & (s.noise(6, 54) > 1 - much)
        c = lay(c, (k < wide + .08) & (s.noise(6, 54) > 1 - much), c * .45)
        c = lay(c, hot, ramp_pick(r, .5 + s.speck(1, 55) * .45))
        return c, a, hot if e is None else e | hot
    return draw(f, solid=under.solid)


def glass(r=GLASS, lit=0., holes=0.):
    """Thick old glass: dark in the middle, light at the rim, one hard glint."""
    def f(s):
        v = .26 + np.where(s.edge < .6, .4, 0) + (s.noise(3) - .5) * .2 + s.light * .2
        v = np.where((np.abs(s.x - s.w * .28) < .5) & (s.y > s.h * .15) & (s.y < s.h * .6), .95, v)
        c = ramp_pick(r, v)
        a = None
        if holes:
            # See-through without blending: every other pixel is left out.
            a = (s.edge < 1) | ((np.floor(s.x * 2) + np.floor(s.y * 2)) % 2 == 0) | (v > .9)
        e = s.noise(2.5, 8) > 1 - lit if lit else None
        return c, a, e
    return draw(f, solid=not holes, lamp=.004 if lit else 0)


def comb(r=WAX, lit=None, full=.6):
    """Honeycomb. Cells are two and a half units across; some are full."""
    def f(s):
        x, y = s.x * 1., s.y * 1.
        best, second, who = np.full(x.shape, 9.), np.full(x.shape, 9.), np.zeros(x.shape)
        for row in range(-1, int(s.h / 2.2) + 3):
            for col in range(-1, int(s.w / 2.5) + 3):
                cx, cy = (col + .5 * (row % 2)) * 2.5, row * 2.2
                d = np.maximum(np.abs(x - cx), np.abs(x - cx) * .5 + np.abs(y - cy) * .9)
                near = d < best
                second = np.where(near, best, np.minimum(second, d))
                best = np.where(near, d, best)
                who = np.where(near, (row * 7 + col * 13) % 10 / 10., who)
        wall = second - best < .5
        v = s.shade(.1) + .12 + (s.noise(3) - .5) * .2
        c = np.where(wall[..., None], ramp_pick(r, v + .2), ramp_pick(r, v - .34))
        e = None
        if lit:
            e = ~wall & (who < full)
            c = lay(c, e, ramp_pick(lit, .4 + s.speck(1, 9) * .3 + (1.2 - best) * .25))
        return c, None, e
    return draw(f, lamp=.006 if lit else 0)


def dark(c="#070808"):
    return draw(lambda s: ramp_pick([rgb(c)], s.x * 0), solid=False, flat=True)


def iris(r=AMBER, white=CREAM, slit=True, ring=None):
    """An eye, seen from either side: it only shows where the lids let it."""
    def f(s):
        x, y = s.x - s.w / 2, s.y - s.h / 2
        d, big = np.hypot(x, y), min(s.w, s.h) / 2
        c = ramp_pick(white, .72 + (s.speck(1, 3) - .5) * .3 - d / big * .25)
        ir = d < big * .74
        c = lay(c, ir, ramp_pick(ring or r, .42 + (np.floor(np.arctan2(y, x) * 4) % 2) * .16 + d / big * .3))
        c = lay(c, ir & (d > big * .56), rgb((ring or r)[0]))
        c = lay(c, (np.abs(x) < (.5 if slit else big * .3)) & (np.abs(y) < big * (.56 if slit else .3)), rgb("#0a0706"))
        c = lay(c, (np.abs(x + big * .3) < .3) & (np.abs(y + big * .34) < .3), rgb("#fffbe8"))
        return c, None, ir | (d < big)
    return draw(f, lamp=.01, flat=True)


# ---------------------------------------------------------------- shapes

def solid(part, mat, a, b, skip=(), ink=None):
    """A solid between two four-cornered ends. Corners are (x, y, z) in the part's space, y up, in the same order round both."""
    a, b = [np.array((p[0], -p[1], p[2]), float) for p in a], [np.array((p[0], -p[1], p[2]), float) for p in b]
    mid = (sum(a) + sum(b)) / 8.
    faces = [("a", a), ("b", b)] + [("side%d" % i, [a[i], a[(i + 1) % 4], b[(i + 1) % 4], b[i]]) for i in range(4)]
    for name, q in faces:
        if name in skip:
            continue
        q = [p for p in q]
        n = np.cross(q[1] - q[0], q[2] - q[0])
        if np.linalg.norm(n) < 1e-6:
            n = np.cross(q[2] - q[0], q[3] - q[0])
        if np.linalg.norm(n) < 1e-6:
            continue
        # Corners run clockwise from outside, which with y down points n inwards.
        if n @ (sum(q) / 4. - mid) > 0:
            q = q[::-1]
        long = int(np.argmax(np.abs(sum(b) - sum(a))))
        part.face(mat, q, "s", long, ink)
    return part


def plate(part, mat, pts, skip=()):
    """A flat piece with its broad sides to left and right: four (y, z, half thickness), in order round it."""
    l = [(t, y, z) for y, z, t in pts]
    r = [(-t, y, z) for y, z, t in pts]
    return solid(part, mat, l, r, skip)


def ring(part, mat, at, r, thick, wide, n=8, axis="x", gap=()):
    """A hoop out of n blocks, its hole along the axis."""
    for i in range(n):
        if i in gap:
            continue
        a0, a1 = 2 * PI * (i - .5) / n, 2 * PI * (i + .5) / n
        c = []
        for a in (a0, a1):
            e = []
            for q, w in ((r, -1), (r, 1), (r + thick, 1), (r + thick, -1)):
                u, v = math.cos(a) * q / math.cos(PI / n), math.sin(a) * q / math.cos(PI / n)
                p = {"x": (w * wide / 2., u, v), "y": (u, w * wide / 2., v), "z": (u, v, w * wide / 2.)}[axis]
                e.append([p[k] + at[k] for k in range(3)])
            c.append(e)
        solid(part, mat, c[0], c[1], ("a", "b"))
    return part


def disc(part, mat, at, r, wide, n=8, axis="x"):
    """A drum on its side."""
    rot = {"x": (0, 0, PI / 2), "y": None, "z": (PI / 2, 0, 0)}[axis]
    return part.lathe(mat, at, [(wide / 2., r), (-wide / 2., r)], n=n, caps="ud", rot=rot)


def eye(part, at, r, colours=AMBER, wide=1.6, skin=None, slit=True, name="eye", turn=0.):
    """An eye that can be seen from both sides, with two lids the game pulls back."""
    skin = skin or flesh()
    e = part.part(name, at, (turn, 0, 0))
    e.box(iris(colours, slit=slit), (0, 0, 0), (wide, r * 1.9, r * 1.9), skip="nsud", axis=1)
    ring(e, skin, (0, 0, 0), r * .92, r * .42, wide + .7, n=8)
    for s, n in ((1, "u"), (-1, "d")):
        l = e.part(name + "_" + n, (0, s * r * 1.02, 0))
        l.box(skin, (0, -s * r * .52, 0), (wide + .5, r * 1.06, r * 1.9), foot=(1, .9 if s > 0 else 1), top=(1, 1 if s > 0 else .9))
    return e


def vein(part, points, r=.45, mat=None, n=6, name="vein", taper=.7):
    """A tube in n lengths, each its own piece, so that it can be seen to fill."""
    pts = [np.array(p, float) for p in points]
    ls = [np.linalg.norm(b - a) for a, b in zip(pts, pts[1:])]
    total = sum(ls)

    def at(t):
        t *= total
        for a, b, l in zip(pts, pts[1:], ls):
            if t <= l:
                return a + (b - a) * (t / l)
            t -= l
        return pts[-1]
    for i in range(n):
        q = part.part("%s%d" % (name, i), (0, 0, 0))
        a, m, b = at(i / float(n)), at((i + .5) / n), at((i + 1.) / n)
        q.rope(mat or glow(SAP), [a, m, b], r * (1 + (taper - 1) * i / n), 1)
    return part


def frond(part, mat, at, length, wide, rot=(0, 0, 0), name=None):
    """A leaf standing on its stalk, broad sides to left and right. rot leans it forwards or back, turns it and tips it sideways, in that order."""
    p = part.part(name or "leaf%d" % len(part.model.parts), at, rot)
    p.sheet(mat, (0, length / 2., 0), (wide, length), (0, PI / 2, 0))
    return p


def spike(part, mat, a, b, r, sides=4, tip=.12):
    """A thorn, tooth or splinter from a to b."""
    a, b = np.array(a, float), np.array(b, float)
    d = b - a
    d /= np.linalg.norm(d)
    side = np.cross(d, [0, 0, 1.]) if abs(d[2]) < .9 else np.cross(d, [1., 0, 0])
    side /= np.linalg.norm(side)
    up = np.cross(side, d)
    f = lambda c, q: [c + side * q * math.cos(k * PI / 2 + .3) + up * q * math.sin(k * PI / 2 + .3) for k in range(4)]
    return solid(part, mat, f(a, r), f(b, tip), ("a",))


# ---------------------------------------------------------------- out

def number(v):
    s = ("%.2f" % v).rstrip("0").rstrip(".")
    return "0" if s in ("-0", "") else s


def shadow(model, pts, nrm, quads):
    """What sculpt.trace does, for all the faces at once: there are fifty weapons to paint."""
    if not quads:
        return np.ones(len(pts))
    d = np.random.RandomState(7).normal(size=(16, 3))
    d /= np.linalg.norm(d, axis=1)[:, None]
    flip = np.sign((d[None] * nrm[:, None]).sum(-1))
    d = d[None] * np.where(flip == 0, 1, flip)[..., None] + nrm[:, None] * .35
    d = (d / np.linalg.norm(d, axis=2)[..., None]).reshape(-1, 3)
    o = np.repeat(pts + nrm * .12, 16, 0)
    a, qn = np.array([q[0] for q in quads]), np.array([q[1] for q in quads])
    den = d @ qn.T
    t = ((a[:, 0] * qn).sum(1)[None] - o @ qn.T) / np.where(np.abs(den) < 1e-6, 1e-6, den)
    ok = (t > .02) & (t < sculpt.REACH)
    e = np.roll(a, -1, 1) - a
    e = np.cross(np.repeat(qn[:, None], 4, 1), e)
    r, q = np.nonzero(ok)
    hit = o[r] + d[r] * t[r, q][:, None]
    ok[r, q] = ((np.einsum("ijk,ijk->ij", e[q], hit[:, None] - a[q]) > -1e-6) | (np.abs(e[q]).sum(2) < 1e-9)).all(1)
    near = np.where(ok, t, sculpt.REACH).min(1).reshape(len(pts), 16)
    return np.clip(near / sculpt.REACH, 0, 1).mean(1) ** .8


# Texels to a unit: one is the grain of a block. Mobs are finer, but nobody holds one of those up to their face.
FINE = 1.5


def sheets(model, asleep=("vein",)):
    """Paints a model. Pieces whose names begin with one of these are dark until the game lights them."""
    keep = sculpt.trace, sculpt.DENSITY
    sculpt.trace, sculpt.DENSITY = shadow, FINE
    try:
        for f in model.faces:
            f.w, f.h = [max(1, int(math.ceil(v * FINE - .01))) for v in f.size]
        colour, light, place, lit = sculpt.paint(model)
    finally:
        sculpt.trace, sculpt.DENSITY = keep
    c = np.array(colour)
    for i, f in enumerate(model.faces):
        if i in lit and f.part.name.startswith(asleep):
            x, y = place[i]
            block = c[y:y + f.h, x:x + f.w, :3]
            c[y:y + f.h, x:x + f.w, :3] = (block * .30 + np.array([14, 8, 8])).astype(np.uint8)
    return common.Image.fromarray(c, "RGBA"), light, place, lit


def write(model, name, asleep=("vein",)):
    """The mesh and its two sheets, for client/weapon/Mesh. Returns what portrait.py needs."""
    colour, light, place, lit = sheets(model, asleep)
    parts = []
    for p in model.parts:
        lists = {"q": [], "g": []}
        for i, f in enumerate(model.faces):
            if f.part is not p:
                continue
            x, y = place[i]
            row = [number(v) for v in f.n]
            for k in range(4):
                # A hair inside the texel, so a neighbour never shows along an edge.
                u = x + f.q[k][0] * FINE + (.03 if f.q[k][0] < f.size[0] / 2 else -.03)
                v = y + f.q[k][1] * FINE + (.03 if f.q[k][1] < f.size[1] / 2 else -.03)
                row += [number(c) for c in f.p[k]] + [number(u), number(v)]
            lists["q"].append(",".join(row))
            if i in lit:
                lists["g"].append(",".join(row))
        parts.append('{"n":"%s","p":%d,"a":[%s],"r":[%s],"q":[%s],"g":[%s]}' % (
            p.name, -1 if p.parent is None else p.parent.index, ",".join(map(number, p.at)), ",".join(map(number, [v * 180 / PI for v in p.rot])),
            ",".join(lists["q"]), ",".join(lists["g"])))
    common.save(colour, "entity", "weapon", name + ".png")
    common.save(light, "entity", "weapon", name + "_glow.png")
    f = common.path(common.ASSETS, "models", "weapon", name + ".json")
    with open(f, "w", encoding="utf-8", newline="\n") as out:
        out.write('{"w":%d,"h":%d,"parts":[\n%s\n]}\n' % (colour.size[0], colour.size[1], ",\n".join(parts)))
    common.WRITTEN.append(f)
    return colour, light, place
