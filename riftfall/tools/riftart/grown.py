"""What the city's creatures are made of: municipal paint, what is under the paint, and what has grown out of it.

Made for models at one texel to the unit, the size of the pixels in the rooms. Ramps run dark to light, and the fourth
or so is the colour a thing is seen to be. They are paler and stronger than anything in the walls on purpose: a creature
has to be found at a glance against a dark hedge.
"""
import numpy as np

from .common import ramp, rgb
from .sculpt import ramp_pick
from .stuff import draw, lay

CREAM = ramp("#332c22", "#6b604a", "#a3977a", "#d2c7a4", "#ede5c8", "#fbf7e4")
SIGNAL = ramp("#2c080b", "#5c1014", "#94201d", "#c93526", "#e65a3c", "#f79a6c")
HAZARD = ramp("#3a2208", "#74480c", "#b57d14", "#e6ad24", "#f7cf4c", "#fdec9c")
POWDER = ramp("#142430", "#27485e", "#447590", "#74a9bd", "#a9d0d6", "#def0ee")
TUB = ramp("#3f4a50", "#76868a", "#a8b7b6", "#d2dcd6", "#edf2ea", "#ffffff")
MINT = ramp("#14302c", "#28584f", "#47887a", "#7cb8a2", "#b2dcc4", "#e4f6e4")
ORANGE = ramp("#32100a", "#6c2410", "#a83f14", "#dd6620", "#f59442", "#fcc988")
LILAC = ramp("#2a2036", "#4f3f63", "#7f6b92", "#b39fc0", "#d8cadd", "#f4edf4")
PITCH = ramp("#0b0c0e", "#17191c", "#26292d", "#3a3f43", "#575d60", "#82898a")
STEEL = ramp("#1a2024", "#343e44", "#566268", "#7f8c90", "#abb6b6", "#d8dfdb")
COPPER = ramp("#2a120a", "#5a2a16", "#8e4a26", "#bf7040", "#e0a06a", "#f6d0a0")
# Under the copper.
MEAT = ramp("#23060c", "#4c0f1a", "#7e1c28", "#b2353a", "#d8625a", "#f2a08a")
SKIN = ramp("#3c2a28", "#735049", "#ab8174", "#d6b09c", "#efd3bd", "#fcefe0")
# Roots with the bark off.
SAPWOOD = ramp("#2c1c13", "#573a26", "#87603f", "#b58a5c", "#d8b483", "#f2dcb2")
BARK = ramp("#1a1310", "#33251c", "#523d2c", "#745a40", "#967a58", "#b89e78")
AUTUMN = ramp("#2c0a08", "#66190c", "#a23410", "#d9601a", "#f09232", "#f9ca62")
LEAF = ramp("#13200f", "#28431a", "#467026", "#74a033", "#a8cb4c", "#dcee8e")
ROSE = ramp("#3a0a26", "#701746", "#ae2c68", "#e0528c", "#f48cb0", "#fdd0da")
FUR = ramp("#2e1a08", "#69400f", "#a8701a", "#dca032", "#f4c95e", "#fdeba8")
WAX = ramp("#3c1c06", "#7a3f0a", "#bb7012", "#e8a024", "#f9cc50", "#fdf0a8")
PAPER = ramp("#4a4438", "#8a806a", "#bdb294", "#ddd4b8", "#f1ead2", "#ffffff")
SLIME = ramp("#33181c", "#6c333a", "#a45a5e", "#cf8a86", "#ecbcae", "#fbe6da")
# Light, for stuff.lit.
SAP = ramp("#6e2407", "#b9500c", "#ec8d22", "#fbc451", "#fdeca6", "#fffbe6")
BLOOD = ramp("#4a0810", "#93151d", "#d6322f", "#f8704c", "#fdb98a", "#fff0d8")
WATER = ramp("#123a4c", "#23708a", "#4cb4c8", "#94e0e0", "#d8fbf2", "#ffffff")
SPORE = ramp("#2c1c44", "#5c3f86", "#9a7bc8", "#c8aee8", "#ecdcfa", "#ffffff")
ACID = ramp("#2c3c06", "#5e8010", "#a4cc24", "#d8f060", "#f4fcb4", "#ffffff")


def _wound(s, c, m, deep):
    """Paint gone: a bright lip of copper, and past that something that is not metal."""
    c = lay(c, m > 0, ramp_pick(COPPER, s.shade(.4) + .12))
    return lay(c, m > deep, ramp_pick(MEAT, s.shade(.2) + (s.speck(1, 77) - .5) * .3 + .05))


def enamel(r, chip=.3, deep=.10, dirt=.12, gloss=True):
    """Painted metal, looked after for a long time and then not. It chips at the edges, over copper, over flesh."""
    def f(s):
        v = s.shade(.7) * .8 + .20 + (s.noise(6) - .5) * .10 + (s.speck(1, 3) - .5) * .05
        v = v - dirt * np.clip(s.noise(5, 6) * 1.5 - .5, 0, 1) - .10 * (s.grain(14, 1.2, 9) > .74)
        if gloss and s.name in ("n", "e", "w", "s", "side") and s.w > 4:
            v = v + .12 * ((s.x > 1) & (s.x < 2) & (s.y > 1) & (s.y < s.h * .6))
        c = ramp_pick(r, v)
        if chip:
            near = np.clip(1 - s.edge / 2.5, 0, 1)
            m = s.noise(3, 21) * .7 + s.speck(1, 22) * .22 + near * .18 + (1 - s.ao) * .12 - (1.02 - chip * .75)
            c = _wound(s, c, m, deep)
        return c
    return draw(f)


def banded(r, dark, wide=3, axis="y", slant=0., chip=.2):
    """Two colours of paint in stripes: hazard tape, an awning, a barber's pole."""
    def f(s):
        along = {"y": s.p[..., 1], "x": s.p[..., 0], "z": s.p[..., 2], "u": s.x, "v": s.y}[axis]
        across = s.x if axis != "u" else s.y
        k = np.floor((along + slant * across + 300) / wide).astype(int) % 2 == 0
        v = s.shade(.6) + .08 + (s.noise(5) - .5) * .14 + (s.speck(1, 3) - .5) * .06
        c = ramp_pick(r, v)
        c = lay(c, k, ramp_pick(dark, v))
        if chip:
            m = s.noise(3, 21) * .75 + s.speck(1, 22) * .22 + (1 - s.ao) * .1 - (1.02 - chip * .75)
            c = _wound(s, c, m, .12)
        return c
    return draw(f)


def metal(r=COPPER, tarnish=0., wear=1.):
    def f(s):
        v = s.shade(wear) + (s.noise(3) - .5) * .22 + (s.speck(1, 3) - .5) * .10
        c = ramp_pick(r, v)
        if tarnish:
            m = s.noise(3, 21) * .8 + (1 - s.ao) * .5
            c = lay(c, m > 1.02 - tarnish * .8, ramp_pick(MINT, v - .1))
        return c
    return draw(f)


def limb(r=SAPWOOD, vein=.35, knots=.12, lift=.04):
    """Root and muscle at once: long fibres, dark between, with a sap vein that has come to the surface."""
    def f(s):
        g = s.grain(12, 1.5)
        v = s.shade(.6) + lift + (g - .5) * .55 + (s.speck(1, 3) - .5) * .10
        v = np.where(s.noise(3, 8) > 1 - knots, v - .24, v)
        c = ramp_pick(r, v)
        if vein:
            on = (np.abs(s.grain(9, 2.6, 31) - .5) < .055) & (s.noise(7, 33) > 1 - vein * 1.4)
            c = lay(c, on, ramp_pick(MEAT, v + .1))
        return c
    return draw(f)


def meat(r=MEAT, wet=.2, rib=0, axis="y"):
    """Raw. rib gives it rings, like a throat."""
    def f(s):
        v = s.shade(.3) + (s.noise(3) - .5) * .34 + (s.speck(1, 3) - .5) * .10 + .02
        if rib:
            along = {"y": s.p[..., 1], "z": s.p[..., 2], "x": s.p[..., 0]}[axis]
            v = v + np.where(np.floor(along + 100) % rib == 0, -.22, .06)
        v = np.where(s.speck(1, 9) > 1 - wet * .4, v + .28, v)
        return ramp_pick(r, v)
    return draw(f)


def leafy(r=LEAF, keep=.80, cell=1.6):
    """Clipped hedge: small leaves, dark behind, ragged where it meets the air."""
    def f(s):
        n = s.noise(cell, 2) * .6 + s.speck(1, 3) * .4
        v = s.shade(.3) + (n - .5) * .8 + (s.noise(5, 5) - .5) * .2
        a = (s.edge > .9) | (s.speck(1, 6) < keep)
        return ramp_pick(r, v), a, None
    return draw(f)


def tuft(r=LEAF, keep=.62):
    """A flat spray of leaves, seen from both sides."""
    def f(s):
        t = s.y / max(.01, s.h)
        n = s.noise(1.7, 2) * .55 + s.speck(1, 3) * .45
        out = np.abs(s.x / max(.01, s.w) - .5) * 2
        a = n > .22 + .42 * out ** 2 + .30 * np.abs(t - .5) - (keep - .62)
        return ramp_pick(r, s.shade(.2) + (n - .5) * .7 + .06), a, None
    return draw(f, solid=False)


def blade(r, vein=None, notch=0, tip="u", lift=0.):
    """A leaf or petal cut out of a flat sheet: a point at the tip, a foot at the other end. notch makes the edge ragged."""
    def f(s):
        t = 1 - s.y / max(.01, s.h) if tip == "u" else s.y / max(.01, s.h)
        half = s.w / 2
        wide = half * np.where(t < .45, .55 + 1.0 * t, 1.0 - (np.maximum(0, t - .45) / .55) ** 1.7 * .92)
        mid = np.abs(s.x - half)
        a = mid <= np.maximum(.51, wide - notch * (np.floor(s.y) % 2))
        v = .52 + lift + (s.grain(6, 1, 4) - .5) * .34 + .16 * t
        c = ramp_pick(r, v)
        c = lay(c, a & (mid > wide - 1.05) & (mid > 1), ramp_pick(r, v - .16))
        c = lay(c, mid < .6, ramp_pick(vein, v) if vein is not None else ramp_pick(r, v + .16))
        return c, a, None
    return draw(f, solid=False)


def hose(r=ORANGE, pitch=3, axis="y"):
    """Corrugated: a light ridge and a dark groove."""
    def f(s):
        along = {"y": s.y, "x": s.x}[axis] if s.name not in ("u", "d", "end") else s.y * 0
        k = np.floor(along) % pitch
        v = s.shade(.3) * .6 + .28 + (s.speck(1, 3) - .5) * .08 + np.where(k == 0, -.28, np.where(k == 1, .14, .02))
        return ramp_pick(r, v)
    return draw(f)


def fur(r=FUR, long=3.):
    def f(s):
        g = s.grain(long, .8)
        return ramp_pick(r, s.shade(.3) + (g - .5) * .7 + (s.speck(1, 3) - .5) * .2 + .04)
    return draw(f)


def comb(level=.55, light=True):
    """Wax cells, some of them full."""
    def f(s):
        row = np.floor(s.y / 2)
        x = s.x + (row % 2) * 1.5
        wall = x % 3 < 1
        full = s.speck(3, 5) < level
        v = s.shade(.3) + .02
        c = ramp_pick(WAX, np.where(wall, v + .16, v - .30))
        e = ~wall & full
        c = lay(c, e, ramp_pick(SAP, .45 + .4 * s.speck(1, 9)))
        return c, None, e if light else None
    return draw(f, lamp=.004)


def membrane(r, vein=MEAT, holes=0.):
    """Thin and stretched, with something behind it. Drawn whole; the veins do the work."""
    def f(s):
        k = s.cracks(5, 3)
        v = s.shade(.2) + .10 + (s.noise(4) - .5) * .2
        c = ramp_pick(r, v)
        c = lay(c, k < .10, ramp_pick(vein, v + .08))
        a = None if not holes else s.noise(3, 14) < 1 - holes
        return c, a, None
    return draw(f, solid=False)


def wing(r=PAPER):
    """Bee's wing: veins, and mostly air between them."""
    def f(s):
        t = 1 - s.y / max(.01, s.h)
        wide = s.w / 2 * np.where(t < .7, .42 + .8 * t, 1 - (np.maximum(0, t - .7) / .3) ** 2 * .6)
        mid = np.abs(s.x - s.w / 2)
        a = mid <= wide
        rim = a & (mid > wide - 1)
        vein = (mid < .6) | (np.abs((s.y + mid) % 4 - 2) < .5)
        a &= rim | vein | (s.speck(1, 3) > .55)
        c = ramp_pick(r, np.where(rim, .5, np.where(vein, .7, .85)) + (s.speck(1, 5) - .5) * .1)
        return c, a, None
    return draw(f, solid=False, flat=True)


def hollow(c="#0a0708"):
    """The inside of something."""
    def f(s):
        return ramp_pick([rgb(c), rgb(c), rgb("#1d0d10")], s.speck(1, 3) * .99)
    return draw(f, solid=False, flat=True)


def printed(rows, key, face="n", at=(0, 0), glow="", base=None):
    """Pixels placed by hand on one face, a letter a texel. A space or a dot leaves what is there."""
    def ink(s, c, a, e):
        if base:
            c, a, e = base(s, c, a, e)
        if s.name != face:
            return c, a, e
        e = np.zeros(a.shape, bool) if e is None else e.copy()
        a = a.copy()
        dim = np.clip(s.shade(.3) + .45, .35, 1.1)
        for y, row in enumerate(rows):
            for x, ch in enumerate(row):
                yy, xx = at[1] + y, at[0] + x
                if ch in key and 0 <= yy < c.shape[0] and 0 <= xx < c.shape[1]:
                    bright = ch in glow
                    c[yy, xx] = np.array(rgb(key[ch]), float) * (1 if bright else dim[yy, xx])
                    a[yy, xx] = True
                    e[yy, xx] = bright
        return c, a, e
    return ink
