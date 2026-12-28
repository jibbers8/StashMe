"""The Residents' Association, floor 2. Six neighbours sat down on a round settee to settle one item and the settee has settled it: they are
one animal now, with a lampshade over it that lights whatever is under discussion. They sit facing outwards, a sixth of the room each, and
what a member raises a hand for is done to that sixth. At half health they all stand up.

Drawn like the other bosses, at two texels to the unit and eight units to the block. The game moves parts by name, in
client/render/Residents.java and BossProps.java, so rename a part here and there together.
"""
import math

import numpy as np

from . import bosses, sculpt
from .bosses import BARK, BRICK, CAST, COPPER, CREAM, FIRE, GULLET, HONEY, LAMPLIGHT, LEAF, PITH, RUST, STEEL, WHITE, enamel, flesh, glow, hide, metal, picture
from .common import OAK, ramp, rgb
from .sculpt import _hash
from .stuff import dark, draw, lay, wood

PI = math.pi
MODELS = {}
RASP = ramp("#1f0610", "#430c20", "#741533", "#a82349", "#d3405f", "#ee7880", "#ffb9a8")
GOLD = ramp("#2c1606", "#5f340a", "#9a5e12", "#d08e22", "#f0bb48", "#ffe28c")
SKIN = ramp("#3a1c1c", "#6d3a34", "#a3645a", "#d0957f", "#efc2a2", "#ffe6c8")
OXBLOOD = ramp("#180606", "#360d0d", "#5c1814", "#86281e", "#ae4430", "#d57350")
MUSTARD = ramp("#2a1a05", "#5a3a08", "#93640e", "#c78f1c", "#ebb93e", "#fbe08a")
TEAL = ramp("#06201f", "#0c3a3a", "#14595a", "#25807c", "#4bac9e", "#93dac4")
LILAC = ramp("#221a30", "#43345c", "#6c568c", "#9880b6", "#c2afd6", "#e8dcf0")
TWEED = ramp("#1a140d", "#362a1b", "#59462e", "#7f6747", "#a68d66", "#cdb68f")
TERRA = ramp("#2a0f08", "#562214", "#8a3c22", "#b95c36", "#da8456", "#f4b68a")
WALNUT = ramp("#140a06", "#2c170d", "#4a2816", "#6d3f23", "#925b35", "#b97f50")
SCREEN = ramp("#0a2a3a", "#0f5a78", "#1c98b8", "#58d4e0", "#b4f6f0", "#ffffff")
SHADE = ramp("#7a2606", "#b84a0c", "#e67a1a", "#f8a838", "#ffd068", "#fff0b0")
ANGRY = ramp("#4a060a", "#8c0f12", "#c8241c", "#f0502c", "#ff8c54", "#ffd8a8")


def model(f):
    """As the other bosses are made, but kept here."""
    MODELS[f.__name__] = bosses.model(f) and bosses.MODELS.pop(f.__name__)
    return f


def ramp_pick(r, v):
    return sculpt.ramp_pick(r, np.asarray(v, float))


# ---------------------------------------------------------------- upholstery

def velvet(r, print_=None, second=None, size=7., much=.75, tuft=0., pile=.22):
    """Velvet that has been sat on for forty years. print_ is the big flowers on it, in another ramp, with middles in second. tuft is how far
    apart the buttons are."""
    def f(s):
        v = s.shade(.35) + .05 + (s.noise(5, 4) - .5) * pile + (s.speck(.5, 3) - .5) * .06 + (s.grain(6, 1, 9) - .5) * .12
        a, b = s.p[..., 0] + s.p[..., 2] * .7, s.p[..., 1] + s.p[..., 2] * .7
        if tuft:
            u, w = (s.x - s.w / 2 + s.y) / tuft, (s.x - s.w / 2 - s.y) / tuft
            du, dw = np.abs(u - np.round(u)), np.abs(w - np.round(w))
            v = v - .26 * (np.minimum(du, dw) < .09) + .10 * (np.minimum(np.abs(du - .5), np.abs(dw - .5)) < .14)
        c = ramp_pick(r, v)
        if print_ is not None:
            i, j = np.floor(a / size), np.floor(b / size)
            k = _hash(i.astype(int), j.astype(int), i.astype(int) * 0 + int(s.seed % 89), 5)
            k2 = _hash(i.astype(int), j.astype(int), i.astype(int) * 0 + int(s.seed % 89), 6)
            x, y = a - (i + .5 + (k - .5) * .3) * size, b - (j + .5 + (k2 - .5) * .3) * size
            d, t = np.hypot(x, y) / (size * .5), np.arctan2(y, x)
            petal = d < .62 + .28 * np.cos(5 * t + k * 6)
            on = k2 < much
            c = lay(c, petal & on, ramp_pick(print_, v + .06 + .10 * np.cos(5 * t + k * 6)))
            c = lay(c, (d < .28) & on, ramp_pick(second if second is not None else r, v + .16))
        if tuft:
            c = lay(c, (du < .13) & (dw < .13), ramp_pick(GOLD, .72))
        return c
    return draw(f)


def fringe(r=GOLD, long=.35):
    """Bullion fringe: twisted cords with a braid along the top."""
    def f(s):
        k = np.floor(s.x)
        ends = _hash(k.astype(int), k.astype(int) * 0 + int(s.seed % 97), k.astype(int) * 0, 3)
        v = .50 - (1 - s.ao) * .5 + .22 * ((s.x % 1) < .5) - .22 * (((s.y + s.x) % 2) < .5)
        v = np.where(s.y < 1.2, .62 + .2 * (((s.x * 2 + s.y * 2) % 3) < 1), v)
        return ramp_pick(r, v), s.y < s.h * (1 - long * ends), None
    return draw(f, solid=False)


def pleats(r, lit=True, wide=1.5, motif=None):
    """The shade, with whatever is behind it showing through."""
    def f(s):
        t = s.y / max(.01, s.h)
        k = (s.x + .25) % wide
        v = .46 + .34 * t - .24 * (k < .5) + .10 * (k > wide - .6) + (s.noise(6, 4) - .5) * .20
        c = ramp_pick(r, v)
        if motif is not None:
            m = s.cracks(5.5, 7)
            c = lay(c, m < .10, ramp_pick(motif, .35 + v * .3))
        band_ = (s.y < 1) | (s.y > s.h - 1)
        c = lay(c, band_, ramp_pick(GOLD, .62 - .2 * (((s.x) % 1) < .5)))
        return c, None, ~band_ if lit else None
    return draw(f, lamp=.004)


def knit(r, stripe=None, every=4.):
    """A cardigan, or what a cardigan becomes."""
    def f(s):
        v = s.shade(.3) + (s.noise(5, 4) - .5) * .20 + .12 * (((s.x + np.floor(s.y) % 2 * .5) % 1) < .5) - .10 * ((s.y % 1) < .5)
        c = ramp_pick(r, v)
        if stripe is not None:
            c = lay(c, (s.y % every) < 1, ramp_pick(stripe, v + .05))
        return c
    return draw(f)


def check(r, line):
    def f(s):
        v = s.shade(.3) + (s.speck(.5, 3) - .5) * .20
        c = ramp_pick(r, v)
        return lay(c, ((s.x % 3) < .5) | ((s.y % 3) < .5), ramp_pick(line, v + .1))
    return draw(f)


def skin():
    def f(s):
        v = s.shade(.35) + .12 + (s.noise(4, 4) - .5) * .20 + (s.speck(.5, 3) - .5) * .05
        c = ramp_pick(SKIN, v)
        k = s.cracks(5, 5)
        return lay(c, (k < .06) & (s.noise(6, 6) > .5), ramp_pick(ramp("#3b2a44", "#6b4a66", "#976a80"), v))
    return draw(f)


def net():
    def f(s):
        fold = .5 + .5 * np.sin(s.x * 2.4 + 1)
        v = .5 + .4 * fold - .1 * s.y / max(.1, s.h)
        hole = (((s.x * 2).astype(int) + (s.y * 2).astype(int)) % 3 == 0) & (fold < .75)
        edge = s.y > s.h - 1.5 + .7 * ((s.x % 2) < 1)
        return ramp_pick(WHITE, v), ~hole & ~edge, None
    return draw(f, solid=False)


def frond(r=LEAF, vein=PITH, slits=True):
    """One big glossy leaf, with the slits a leaf that size gets."""
    def f(s):
        t, u = s.y / max(.1, s.h), (s.x - s.w / 2) / max(.1, s.w / 2)
        out = np.sqrt(np.clip(1 - (np.abs(t - .55) / .55) ** 2.2, 0, 1))
        a = np.abs(u) < out
        if slits:
            a &= ~((np.abs(u) > .42) & (((s.y - np.abs(u) * 2) % 3) < .6))
        v = .48 + (s.noise(4, 4) - .5) * .3 + .16 * (u < 0)
        c = ramp_pick(r, v)
        c = lay(c, np.abs(u) < .9 / max(1, s.w), ramp_pick(vein, .66))
        return c, a, None
    return draw(f, solid=False)


def coil(p, mat, at, r, high, turns=3, thick=.45, lean=0.):
    """A sofa spring: square, and not in the best of health."""
    n = int(turns * 4)
    pts = [(at[0] + math.cos(i * PI / 2 + .4) * r * (1 - .25 * abs(i / float(n) - .5)), at[1] + high * i / n, at[2] + math.sin(i * PI / 2 + .4) * r + lean * i / n) for i in range(n + 1)]
    return p.rope(mat, pts, thick)


def flower(p, at, rot, k=1., petal=GOLD, heart=RASP):
    """The pattern on the settee has come up."""
    q = p.part(p.name + "_f%d" % len(p.model.parts), at, rot)
    for i in range(5):
        a = i * 2 * PI / 5
        q.box(hide(petal, 0, long=3, bright=.1), (math.sin(a) * 1.7 * k, .5 * k, math.cos(a) * 1.7 * k), (1.7 * k, .6 * k, 2.4 * k), rot=(-.25, a, 0), top=(.8, .8), axis=2)
    q.box(hide(heart, 0, bright=.15), (0, .8 * k, 0), (1.3 * k, 1 * k, 1.3 * k), top=(.6, .6))
    return q


# ---------------------------------------------------------------- the committee

IRON_, BRASS, FLESH, LINING = metal(CAST, .3), metal(HONEY, 0, 1.3), skin(), flesh(ramp("#2e0a14", "#5c1626", "#94303c", "#c45a58", "#e89482", "#ffd0b4"), .06)
SEAT = velvet(RASP, GOLD, TEAL, 7.5, .62)
BACK = velvet(RASP, tuft=4.2)

# What each of them is wearing, which is as much them as the rest is.
COATS = (velvet(OXBLOOD, tuft=3.4), check(MUSTARD, WALNUT), knit(ramp("#1a3438", "#336067", "#5c9296", "#93c2bd", "#c8e4d8", "#f2faf0"), WHITE), knit(TWEED, RUST),
         velvet(ramp("#0c1f12", "#184024", "#2a663a", "#458f50", "#77b86a", "#b8dc92"), TERRA, GOLD, 5., .6), velvet(LILAC, ramp("#7a2a4c", "#b0486c", "#e07a94", "#f8b8bc"), GOLD, 5., .7))


def hand(p, n, s):
    """Big, and used to being put up. The palm is towards -z."""
    p.box(FLESH, (0, -.6, 0), (3.4, 2.4, 2.6))
    p.box(FLESH, (0, -3.4, 0), (5, 5, 2), top=(.8, 1))
    p.box(LINING, (0, -3.6, -1.05), (3.6, 3.4, .3), skip="s")
    f = p.part("fing" + n, (0, -5.6, 0))
    for i in range(4):
        long = (4.2, 5, 4.7, 3.6)[i]
        f.box(FLESH, ((i - 1.5) * 1.3, -long / 2 + .3, 0), (1.05, long, 1.3), foot=(.8, .8), rot=(0, 0, (i - 1.5) * .07))
        f.box(enamel(GULLET, 0, GULLET), ((i - 1.5) * 1.3, -long + .7, .62), (.7, 1, .3), rot=(0, 0, (i - 1.5) * .07))
    t = p.part("thumb" + n, (s * -2.4, -2, 0), (0, 0, s * -.75))
    t.box(FLESH, (0, -1.7, 0), (1.3, 4, 1.5), foot=(.8, .8))


TICK = ["............", "............", ".........ww.", "........www.", ".......www..", "......www...", ".ww..www....", ".wwwwww.....", "..wwww......", "...ww.......", "............", "............"]


def card(p, n):
    """What a vote looks like from the other end of the room: the button they have pressed so often that it has come away with them."""
    c = p.part("card" + n, (0, -4.4, -1.5))
    c.lathe(BRASS, (0, 0, 0), [(.7, 4.6), (-.7, 5)], n=8, caps="u", rot=(-PI / 2, 0, 0))
    c.box(glow(ANGRY, .05, .4), (0, 0, -.9), (6.6, 6.6, .4), skip="s", ink=picture(TICK, {"w": "#fff4d8"}, shine="w"))
    for i in range(4):
        a = i * PI / 2 + PI / 4
        c.rope(LINING, [(math.sin(a) * 4.4, math.cos(a) * 4.4, -.6), (math.sin(a) * 5.4, math.cos(a) * 5.4, .4), (math.sin(a) * 2.6, math.cos(a) * 2.6, 1.6)], .5)


def arm(body, n, s, coat, y, wide, up=11., low=10.5):
    """Shoulder, sleeve, sleeve, hand, all hanging straight down."""
    a = body.part("arm" + n, (s * wide, y, 0))
    a.box(coat, (0, .4, 0), (5, 4.6, 5.4), top=(.7, .7))
    a.box(coat, (0, -up / 2, 0), (3.8, up, 4), top=(1.1, 1.1))
    b = a.part("fore" + n, (0, -up, 0))
    b.box(coat, (0, 0, 0), (3.9, 3.4, 4.1))
    b.box(coat, (0, -low / 2 + .8, 0), (3.6, low - 1.6, 3.7), foot=(1.15, 1.15))
    # The stuffing is coming out at the cuff.
    for i in range(4):
        b.box(hide(PITH, 0, bright=.2), (math.sin(i * PI / 2 + .6) * 1.5, -low + .3, math.cos(i * PI / 2 + .6) * 1.5), (1.5, 1.8, 1.5), rot=(.3 * i, i, 0), foot=(.6, .6))
    p = b.part("hand" + n, (0, -low, 0))
    hand(p, n, s)
    card(p, n)
    return a


def the_chair(h):
    """Has been in the chair so long."""
    hidef, stud = velvet(OXBLOOD, tuft=3.2), metal(GOLD, 0, 1.3)
    h.box(hidef, (0, 6.4, 1.6), (10.4, 13, 3), top=(.92, 1))
    h.box(hidef, (0, 13.4, 1.4), (7.6, 2.4, 3.4), top=(.6, .9))
    for s in (-1, 1):
        # Wings, which are its ears, and rolled arms, which are its cheeks.
        h.box(hidef, (s * 5.6, 8.4, -1.4), (1.8, 9, 6), rot=(0, s * -.22, s * -.06), top=(1, .6))
        h.box(hidef, (s * 5.4, 1.8, -2.4), (2.6, 4, 8.4), axis=2)
        h.lathe(stud, (s * 5.4, 2.4, -6.7), [(.3, 1.2), (-.2, 1.4)], n=8, caps="u", rot=(-PI / 2, 0, 0))
        for i in range(5):
            h.box(stud, (s * 5.8, 4.8 + i * 1.7, -4.4 + i * .28), (.7, .7, .7))
        h.box(wood(WALNUT), (s * 4.4, -1.6, -5), (1.5, 2.4, 1.5), foot=(.6, .6))
    # The mouth: what gets lost down the side of the cushion.
    h.box(dark("#12050a"), (0, 2.4, -.4), (8.6, 3.6, .6), skip="s")
    h.box(hidef, (0, -.4, -2.2), (9, 1.8, 7.6), axis=0)
    for i in range(5):
        h.box(metal(STEEL, .1, 1.2), ((i - 2) * 1.6, 3.6, -1.2), (1.1, 1.6 + i % 2 * .5, .6), foot=(.6, 1))
    j = h.part("tongue", (0, .8, -.6))
    j.box(velvet(RASP, tuft=2.6), (0, .6, -3.2), (7.4, 1.6, 7), axis=0)
    for s in (-1, 1):
        # Half-moon spectacles.
        h.box(glow(LAMPLIGHT, .03, .55), (s * 2.3, 8, -.2), (2.6, 2.4, .5), skip="s")
        h.box(dark(), (s * 2.0, 7.7, -.6), (1, 1.4, .4), skip="s")
        h.box(BRASS, (s * 2.3, 6.4, -1), (3.6, .6, .6))
        h.box(BRASS, (s * 4, 7, -.9), (.6, 1.6, .6))
        # And the eyebrows of somebody with a point of order.
        h.box(hide(WHITE, 0, long=3, bright=.05), (s * 2.6, 10.2, -.6), (4.2, 1.3, 1.6), rot=(0, 0, s * .28), top=(.9, .5))
    h.box(BRASS, (0, 6.6, -1), (1.2, .5, .5))


def telly(h):
    case, trim = wood(WALNUT, wear=1), metal(GOLD, .1, 1.2)
    h.box(case, (0, 5, 1.4), (15, 11, 8), skip="")
    h.box(case, (0, 5, 6.4), (10, 8, 3), foot=(.8, 1))
    h.box(trim, (-1.4, 5.2, -2.8), (12, 9.6, .8))
    h.box(dark(), (-1.4, 5.2, -3.1), (10.8, 8.4, .3), skip="s")
    a = {"k": "#06222c", "b": "#1c98b8", "c": "#58d4e0", "w": "#e8fff8"}
    eye = ["......bbbbbb......", "....bbccccccbb....", "...bccwwwwwwccb...", "..bcwwwwwwwwwwcb..", ".bcwwwwkkkkwwwwcb.", ".bcwwwkkkkkkwwwcb.", ".bcwwwkkkkkkwwwcb.", ".bcwwwkkkkkkwwwcb.",
           ".bcwwwwkkkkwwwwcb.", "..bcwwwwwwwwwwcb..", "...bccwwwwwwccb...", "....bbccccccbb....", "......bbbbbb......"]
    aye = ["..................", "..................", "..................", ".wwww.w...w.wwwww.", ".w..w.w...w.w.....", ".w..w..w.w..w.....", ".wwww...w...wwww..", ".w..w...w...w.....", ".w..w...w...w.....", ".w..w...w...wwwww.",
           "..................", "..................", ".................."]
    no = ["..................", "..................", "..................", "..w...w...wwww....", "..ww..w..w....w...", "..w.w.w..w....w...", "..w..ww..w....w...", "..w...w..w....w...", "..w...w..w....w...", "..w...w...wwww....",
          "..................", "..................", ".................."]
    for name, art in (("tvEye", eye), ("tvAye", aye), ("tvNo", no)):
        q = h.part(name, (-1.4, 5.2, -3.3))
        q.box(glow(SCREEN[:3] if name != "tvEye" else SCREEN[:2], .02, .3), (0, 0, 0), (10.4, 8, .4), skip="s", ink=picture(art, a, at=(1, 1), shine="bcwk"))
    # Knobs down one side, and the grille it breathes through.
    for y in (8, 5.6):
        h.lathe(trim, (6, y, -2.9), [(.8, .7), (0, .9)], n=6, caps="u", rot=(-PI / 2, 0, 0))
    for i in range(3):
        h.box(dark(), (6, 3.4 - i * .9, -2.8), (1.6, .4, .3), skip="s")
    for s, n in ((-1, "R"), (1, "L")):
        e = h.part("aerial" + n, (s * 1.2, 10.6, 1), (-.1, 0, s * -.55))
        e.box(IRON_, (0, .4, 0), (1.4, 1.4, 1.4))
        e.box(metal(STEEL, 0, 1.2), (0, 6, 0), (.55, 11, .55))
        e.box(glow(SCREEN, .01, .6), (0, 11.8, 0), (1.2, 1.2, 1.2))
    # A doily, and what it was put there to hide.
    h.box(enamel(WHITE, 0, WHITE), (0, 10.7, 1), (8, .3, 7))
    h.box(LINING, (0, .2, 2), (9, 1.6, 6), foot=(.6, .6))


def washer(h):
    white, chrome = enamel(WHITE, .22, RUST), metal(STEEL, 0, 1.3, .2)
    h.box(white, (0, 6, 1), (12, 13, 9))
    h.box(enamel(ramp("#1a3438", "#336067", "#5c9296", "#93c2bd", "#c8e4d8"), .1), (0, 11, -3.7), (11.4, 2.8, .6))
    h.lathe(chrome, (0, 4.8, -3.4), [(1.4, 3.6), (.6, 4.6), (-.4, 4.8)], n=10, caps="", rot=(-PI / 2, 0, 0))
    d = h.part("drum", (0, 4.8, -3.7))
    d.box(glow(ramp("#0c3444", "#17708a", "#3cb4c4", "#9ceae4", "#e8fffa"), .03, .35), (0, 0, 0), (6.4, 6.4, .5), skip="s")
    for i, (x, y, c) in enumerate(((1.6, -1, GULLET), (-1.4, .8, GOLD), (.4, 1.8, LILAC), (-1, -1.8, RASP))):
        d.box(knit(c), (x, y, -.4), (2.6, 1.8, .6), rot=(0, 0, i * 1.1))
    # Teeth of limescale, round the seal.
    for i in range(10):
        a = i * PI / 5
        h.box(hide(PITH, 0, bright=.2), (math.sin(a) * 3.2, 4.8 + math.cos(a) * 3.2, -4.6), (1, 1.7, .9), rot=(0, 0, -a), foot=(.3, .6))
    for s in (-1, 1):
        q = h.part("dial" + ("R" if s < 0 else "L"), (s * 2.8, 11, -4.2))
        q.lathe(chrome, (0, 0, 0), [(.6, 1.2), (0, 1.5)], n=8, caps="u", rot=(-PI / 2, 0, 0))
        q.box(glow(LAMPLIGHT, .02, .6), (0, 0, -.7), (1.5, 1.5, .3), skip="s")
        q.box(dark(), (0, .3, -.9), (.5, 1, .3), skip="s")
    # It has been over-filled.
    foam = hide(ramp("#6d8f94", "#9cc0c0", "#cce6e0", "#f0fcf6", "#ffffff"), 0, long=2, bright=.2)
    for i, (x, y, k) in enumerate(((-2, .8, 2.6), (.6, -.2, 3), (2.6, 1, 2.2), (-.6, -2.2, 2.2), (.2, -4, 1.6))):
        h.box(foam, (x, y, -5 - i % 2 * .5), (k, k, k), rot=(.4 * i, .5, .2), top=(.8, .8))


def clock(h):
    case, trim = wood(TWEED, wear=1), wood(WALNUT, wear=1)
    h.box(case, (0, 6, 1), (10.6, 12, 7))
    for s in (-1, 1):
        h.box(trim, (s * 3.8, 14, .4), (10.4, 1.4, 9.4), rot=(0, 0, s * .72), axis=0)
        h.box(trim, (s * 5.2, 6, -2.4), (1.2, 12, 1.2))
        # Carved leaves that have remembered.
        h.box(hide(LEAF, .2), (s * 5.8, 10, -2.6), (2.4, 5, .8), rot=(0, 0, s * -.4), top=(.3, 1))
    h.box(case, (0, 13.2, 1), (7, 4, 6), top=(.15, 1))
    h.lathe(trim, (0, 5.2, -2.6), [(.8, 4.6), (0, 5)], n=10, caps="u", rot=(-PI / 2, 0, 0))
    face = ["....kkkkkk....", "..kkwwkkwwkk..", ".kwwwwwwwwwwk.", ".kwwwwwwwwwwk.", "kwwwwwwwwwwwwk", "kwwwwwwwwwwwwk", "kkwwwwwwwwwwkk", "kkwwwwwwwwwwkk", "kwwwwwwwwwwwwk", "kwwwwwwwwwwwwk", ".kwwwwwwwwwwk.", ".kwwwwwwwwwwk.", "..kkwwkkwwkk..", "....kkkkkk...."]
    h.box(glow(LAMPLIGHT, .02, .5), (0, 5.2, -3.6), (7, 7, .4), skip="s", ink=picture(face, {"k": "#6e3610", "w": "#fff0c0"}, shine="kw"))
    for n, w, l in (("big", .7, 3.2), ("small", .9, 2.2)):
        q = h.part(n, (0, 5.2, -4.1))
        q.box(dark(), (0, l / 2 - .3, 0), (w, l, .3), skip="")
    # The door over it, and who lives there.
    h.box(dark("#12080a"), (0, 12, -2.55), (3.6, 3.6, .3), skip="s")
    for s, n in ((-1, "R"), (1, "L")):
        q = h.part("shut" + n, (s * 1.9, 12, -2.8))
        q.box(trim, (-s * .95, 0, 0), (1.9, 3.6, .5))
    c = h.part("cuckoo", (0, 11.4, 1))
    c.box(hide(TEAL, 0, long=2, bright=.1), (0, .8, 0), (2.6, 2.8, 4), top=(.8, .8))
    c.box(BRASS, (0, .2, -2.8), (1.2, .9, 2), top=(.6, 1))
    c.box(BRASS, (0, -.6, -2.6), (1, .7, 1.6))
    for s in (-1, 1):
        c.box(glow(FIRE[2:], .01, .6), (s * 1.3, 1.3, -1.2), (.4, .9, .9))
    w = h.part("weights", (0, 0, -1))
    for s in (-1, 0, 1):
        long = 5 + s * 1.6
        w.box(metal(GOLD, 0), (s * 2.4, -long / 2, 0), (.4, long, .4))
        w.box(hide(BARK, .2, long=2) if s else BRASS, (s * 2.4, -long - 1.6, 0), (1.8, 3.6, 1.8), foot=(.5, .5))


def plant(h):
    pot, soil = enamel(TERRA, .16, TERRA), hide(BARK, .3, long=3)
    h.lathe(pot, (0, 0, 1), [(9, 6), (6.4, 5.8), (0, 4)], n=8)
    h.lathe(pot, (0, 8.6, 1), [(2.2, 7), (0, 7)], n=8, caps="ud")
    h.lathe(soil, (0, 9.6, 1), [(1.8, 3), (.9, 5.6)], n=8, caps="u")
    # It cracked, and the crack has teeth, and there is somebody in there.
    h.box(dark("#140608"), (0, 2.6, -4.5), (7, 2.4, .5), skip="s", rot=(.2, 0, 0))
    for i in range(6):
        h.box(pot, ((i - 2.5) * 1.15, 3.6 if i % 2 else 1.7, -4.7), (1.1, 1.5, .7), top=(1, 1) if i % 2 else (.2, 1), foot=(.2, 1) if i % 2 else (1, 1), rot=(.2, 0, 0))
    for s in (-1, 1):
        h.box(dark("#140608"), (s * 2.3, 6, -4.9), (2.8, 2.4, .5), skip="s")
        h.box(glow(ramp("#4a6a10", "#94b820", "#dcf060", "#fbffd0"), .02, .5), (s * 2.3, 5.9, -5.1), (1.5, 1.5, .4), skip="s")
    for i in range(9):
        a, big = i * 2 * PI / 9 + .35, (1, .8, 1.15)[i % 3]
        q = h.part("leafy%d" % i, (-math.sin(a) * 1.4, 10.6, 1 - math.cos(a) * 1.4), (-.35 - .22 * (i % 3), a, 0))
        q.box(hide(LEAF, 0, bright=.1), (0, 3.4 * big, 0), (.7, 7 * big, .7))
        q.box(frond(), (0, 9.8 * big, -1.8), (7.6 * big, 9.4 * big, 0), rot=(-.75, 0, 0), skip="sweud", axis=1)
        q.box(frond(ramp("#1a2c16", "#2c4a20", "#466c2c", "#6c9440")), (0, 9.8 * big, -1.74), (7.6 * big, 9.4 * big, 0), rot=(-.75, 0, 0), skip="nweud", axis=1)
    up = h.part("shoot", (0, 11, 1))
    up.box(hide(LEAF, 0, bright=.12), (0, 5, 0), (1, 10, 1), top=(.6, .6))
    up.box(hide(GULLET, 0, long=4, bright=.12), (0, 11.4, 0), (2, 4.4, 2), top=(.2, .2))


def curtains(h):
    frame, rail = enamel(CREAM, .22), metal(GOLD, 0, 1.2)
    h.box(velvet(LILAC, tuft=3.2), (0, 6, 3), (12.6, 13, 3))
    for s in (-1, 1):
        h.box(frame, (s * 5.8, 6, 0), (1.6, 13, 4))
    h.box(frame, (0, 12.6, 0), (13.6, 1.8, 4.4))
    h.box(frame, (0, -.4, -.6), (14.4, 1.6, 6))
    h.box(glow(LAMPLIGHT, .03, .5), (0, 6, 1.2), (10.4, 12, .4), skip="s")
    # Somebody in a dressing gown, against the light.
    w = h.part("nosy", (0, 6, .4))
    w.box(dark("#1a0e14"), (0, 1, 0), (5.6, 6, .5), top=(.7, 1))
    w.box(dark("#1a0e14"), (0, -3.6, 0), (8.6, 4.4, .5), top=(.7, 1))
    for i in range(4):
        w.box(dark("#1a0e14"), ((i - 1.5) * 1.6, 4 + (i % 3 > 0) * .4, 0), (1.5, 1.7, .6))
    for s in (-1, 1):
        w.box(glow(WHITE[3:], .01, .8), (s * 1.3, 1.4, -.4), (1.5, 1.7, .3), skip="s")
        w.box(dark(), (s * 1.3, 1.2, -.6), (.6, .9, .3), skip="s")
    h.box(rail, (0, 11.6, -2.2), (12.6, .7, .7))
    for s, n in ((-1, "R"), (1, "L")):
        q = h.part("net" + n, (s * 5.4, 11.4, -1.6))
        q.box(net(), (-s * 2.7, -5.4, 0), (5.5, 11, 0), skip="sweud", axis=1)
        d = h.part("drape" + n, (s * 6, 11.6, -2.2))
        d.box(velvet(LILAC, ramp("#7a2a4c", "#b0486c", "#e07a94", "#f8b8bc"), GOLD, 4.6, .8), (-s * .4, -5.2, 0), (3, 10.6, 1.4), foot=(.8, 1))
        d.box(metal(GOLD, 0), (-s * .4, -7, 0), (2.8, .8, 1.8))
    # A window box, by way of a mouth.
    b = h.part("sill", (0, -1.4, -3))
    b.box(enamel(TEAL, .2), (0, -1, 0), (11.4, 2.8, 3))
    for i in range(5):
        flower(b, ((i - 2) * 2.2, .3, -.4 + i % 2 * .6), (-.5, i, 0), .62, (GULLET, GOLD, WHITE)[i % 3], GOLD if i % 3 != 1 else RASP)


HEADS = (the_chair, telly, washer, clock, plant, curtains)


@model
def residents(m):
    m.fire = (255, 170, 80)
    sofa = m.part("sofa", (0, 10, 0))
    # What they are all sitting on.
    sofa.lathe(SEAT, (0, 0, 0), [(1.4, 14.4), (.6, 16), (-2.4, 16.2), (-3, 15.6)], n=12, caps="")
    sofa.lathe(wood(WALNUT), (0, -3, 0), [(0, 15.4), (-1.2, 15)], n=12, caps="d")
    for i in range(12):
        a = i * PI / 6 + PI / 12
        sofa.box(fringe(), (-math.sin(a) * 15.3, -5, -math.cos(a) * 15.3), (8.3, 5, 0), rot=(0, a, 0), skip="sweud", axis=1)
    # Under it: springs, and what has been keeping warm among them.
    un = sofa.part("under", (0, -4, 0))
    un.lathe(flesh(bright=.05), (0, 0, 0), [(.2, 13), (-2.4, 8), (-3.4, 3)], n=8, caps="d")
    un.box(glow(FIRE, .05, .35), (0, -3, 0), (5, 2, 5), foot=(.6, .6))
    for i in range(6):
        a = i * PI / 3
        coil(un, metal(STEEL, .4, 1.1), (math.sin(a) * 8.4, -6.4, math.cos(a) * 8.4), 1.7, 5.4, 2, .4)
    # The back they share.
    sofa.lathe(BACK, (0, 0, 0), [(17, 6.8), (15.6, 8.4), (13.4, 8.4), (11, 7), (1, 9.4)], n=12, caps="")
    sofa.lathe(LINING, (0, 16.6, 0), [(1.4, 3), (0, 6.8)], n=12, caps="")
    for i in range(6):
        a = i * PI / 3
        g = sofa.part("seat%d" % i, (0, 0, 0), (0, a, 0))
        # A cushion each. Somebody has been getting up through the pattern.
        g.box(SEAT, (0, 1.9, -11.4), (15.6, 9.6, 3), rot=(PI / 2, 0, 0), top=(1, 1), foot=(.56, 1), axis=0)
        g.box(velvet(GOLD), (0, 1.9, -16.2), (15.4, 1, 1))
        for s in (-1, 1):
            if (i + s) % 3:
                flower(g, (s * (5.6 + i % 2), 3.4, -13.6 + s), (-.1, i + s, 0), 1.05, GOLD if i % 2 else ramp("#7a2a4c", "#b0486c", "#e07a94", "#f8b8bc", "#ffe4dc"), TEAL)
    # Twelve legs, six pairs of slippers.
    for i in range(6):
        for s in (-1, 1):
            n, a = "%d%s" % (i, "R" if s < 0 else "L"), i * PI / 3
            x, z = s * 3.4, -8.
            hx, hz = x * math.cos(a) + z * math.sin(a), -x * math.sin(a) + z * math.cos(a)
            # Knees out past the edge of the seat, feet under them.
            up = sofa.part("up" + n, (hx, -.6, hz), (-1.40, a, 0))
            cloth = COATS[i] if i not in (0, 5) else (check(TWEED, WALNUT) if i == 0 else FLESH)
            up.box(cloth, (0, -4.4, 0), (4, 9.6, 3.8), foot=(.9, .9))
            low = up.part("low" + n, (0, -9.4, 0), (1.40, 0, 0))
            low.box(cloth, (0, 0, 0), (3.8, 3.6, 3.8))
            low.box(cloth, (0, -2.6, 0), (3.2, 5, 3.2), foot=(.85, .85))
            low.box(FLESH, (0, -5.8, 0), (2.4, 2.4, 2.4))
            ft = low.part("foot" + n, (0, -7.2, 0))
            slip = (velvet(RASP), check(MUSTARD, WALNUT), knit(TEAL), check(TWEED, RUST), velvet(TERRA), hide(ramp("#7a2a4c", "#b0486c", "#e07a94", "#f8b8bc", "#ffe4dc"), 0, long=2))[i]
            ft.box(slip, (0, .2, -1.4), (3.8, 2, 6), top=(.84, .8))
            ft.box(wood(WALNUT), (0, -.9, -1.4), (4, .5, 6.4))
            ft.box(slip, (0, 1.4, -3.2), (2, 1.6, 1.6), rot=(.4, .4, 0))
    # And them.
    for i in range(6):
        a, odd = i * PI / 3, i % 2
        coat = COATS[i]
        g = sofa.part("who%d" % i, (0, 1, 0), (0, a, 0))
        # Sewn in at the waist.
        for s in (-1, 0, 1):
            g.rope(LINING, [(s * 3.6, -.6, -13 + abs(s)), (s * 3.2, 2.4, -11.4 + abs(s)), (s * 2, 6, -9.6)], .9, .7)
        b = g.part("body%d" % i, (0, 2, -8.4 - odd * 1.4), (.14 + odd * .24, 0, 0))
        high = 11.5 if odd else 15.
        b.box(coat, (0, 3, 0), (8.6, 6.6, 6.4), top=(.94, .9))
        b.box(coat, (0, 6 + (high - 6) / 2, .2), (8.4, high - 6, 5.8), top=(.8, .8))
        b.box(BRASS if i in (0, 3) else velvet(GOLD), (-1.8, high - 3, -2.8), (1.4, 1.4, .8))
        for k in range(3):
            b.box(metal(GOLD, 0, 1.3), (0, 2 + k * 2.8, -3.2), (.9, .9, .6))
        nk = b.part("neck%d" % i, (0, high, 0), (-.06 - odd * .16, 0, 0))
        nk.box(FLESH, (0, 1, 0), (3.8, 4, 3.6), foot=(1.2, 1.2))
        for s in (-1, 1):
            nk.rope(LINING, [(s * 2.4, -1, -1), (s * 1.6, 1.4, -1.6), (s * 1.8, 3.4, -.6)], .5)
        hd = nk.part("head%d" % i, (0, 3, -.8))
        HEADS[i](hd)
        arm(b, "%dR" % i, -1, coat, high - 2.4, 5.2)
        arm(b, "%dL" % i, 1, coat, high - 2.4, 5.2)
        # The buzzer for their flat. It lights when they vote.
        plate = sofa.part("plate%d" % i, (-math.sin(a) * 16.6, -.6, -math.cos(a) * 16.6), (0, a, 0))
        plate.box(BRASS, (0, 0, 0), (6, 3, .8))
        for on in (0, 1):
            q = plate.part(("buzz%d" if on else "mute%d") % i, (0, 0, -.6))
            q.box(glow(ANGRY, .05, .5) if on else enamel(ramp("#1c1210", "#35201c", "#523230", "#6e4640"), 0), (0, 0, 0), (3.6, 1.6, .5), skip="s")
    # The gavel.
    gv = [p for p in m.parts if p.name == "hand0R"][0].part("gavel", (0, -4.6, -1))
    gv.box(wood(WALNUT, wear=1), (0, 0, -3), (1.2, 1.2, 11), axis=2)
    gv.lathe(wood(WALNUT, wear=1), (0, 0, -9), [(4, 2.4), (2.6, 2.8), (-2.6, 2.8), (-4, 2.4)], n=8, caps="ud")
    for s in (-1, 1):
        gv.lathe(BRASS, (0, s * 2.4, -9), [(.5, 3), (-.5, 3)], n=8, caps="ud")
    # The pole they grew up. It has a back in it.
    pole = sofa.part("pole", (0, 17, 0))
    for i in range(8):
        r = 2.4 - i * .08
        pole.box(metal(GOLD, .1, 1.2) if i % 2 else hide(PITH, .2, bright=.04), (0, 1.6 + i * 2.7, 0), (r * 1.7, 2, r * 1.7), top=(.8, .8))
        pole.box(hide(PITH, .2), (0, 1.8 + i * 2.7, 1.8), (1, 1.4, 2.2), rot=(.4, i * .24, 0), foot=(1, .6))
    pole.box(BRASS, (0, 11, 0), (1.6, 23, 1.6))
    for i in range(3):
        a = i * 2 * PI / 3
        pole.rope((LINING, SEAT, hide(LEAF, .2))[i], [(math.sin(a + k * .7) * (4.2 - k * .35), -1 + k * 4.2, math.cos(a + k * .7) * (4.2 - k * .35)) for k in range(6)], 1.2, .5)
    sh = pole.part("shade", (0, 21.5, 0))
    off = ramp("#1c0f08", "#38200e", "#5a3818", "#7e5626", "#a07a3c")
    for name, r, gl in (("calm", SHADE, SHADE), ("cross", ANGRY, ANGRY), ("off", off, None)):
        q = sh.part(name, (0, 0, 0))
        q.lathe(pleats(r, lit=gl is not None, motif=RASP if name == "calm" else CAST), (0, 0, 0), [(13.5, 8), (9, 11.4), (3, 16.4), (0, 17.2)], n=12)
        if gl is None:
            continue
        # Its gills.
        for i in range(12):
            a = i * PI / 6
            q.box(glow(gl, .02, .4), (-math.sin(a) * 7.4, 3.6, -math.cos(a) * 7.4), (.7, 6, 11), rot=(0, a, 0), foot=(1, .8), axis=1)
        q.box(glow(gl, .10, .6), (0, 3, 0), (6, 8, 6), top=(.7, .7), foot=(.7, .7))
    sh.lathe(velvet(RASP, tuft=3), (0, 13.4, 0), [(2.4, 3), (1, 8.4), (0, 8.6)], n=12, caps="u")
    sh.lathe(BRASS, (0, 15.6, 0), [(4, .8), (3, 2), (1.6, 2), (0, 1.2)], n=8, caps="u")
    for i in range(12):
        a = i * PI / 6 + PI / 12
        sh.box(fringe(), (-math.sin(a) * 17, -1.4, -math.cos(a) * 17), (9.2, 3.4, 0), rot=(0, a, 0), skip="sweud", axis=1)
    for i in range(6):
        a = i * PI / 3 + PI / 6
        c = sh.part("cord%d" % i, (-math.sin(a) * 15.4, 0, -math.cos(a) * 15.4), (0, a, 0))
        c.box(metal(GOLD, 0), (0, -3.6 - i % 3, 0), (.4, 7 + i % 3 * 2, .4))
        c.box(velvet(GOLD), (0, -8 - i % 3 * 2, 0), (1.9, 3, 1.9), top=(.6, .6))
        c.box(fringe(), (0, -10.4 - i % 3 * 2, 0), (2, 2.4, 1.6), skip="ud")


# ---------------------------------------------------------------- what they do to the room

@model
def residents_props(m):
    """Each is drawn by itself, by client/render/ResidentsProps. They stand well apart here so as not to shade one another."""
    m.fire = (255, 180, 90)
    # Out of the floor, all over a sixth of the room.
    s = m.part("spring", (70, 0, 0))
    coil(s, metal(STEEL, .35, 1.2), (0, -1, 0), 2.6, 13, 4, .7)
    s.box(velvet(RASP, tuft=2.6), (0, 13, 0), (6.4, 2.2, 6.4), top=(.8, .8))
    for i in range(4):
        s.box(hide(PITH, 0, long=2, bright=.2), (math.sin(i * 1.6) * 2.4, 11.4, math.cos(i * 1.6) * 2.4), (2, 1.8, 2), rot=(i, i, 0))
    # A sleeve that goes on for as long as it has to, and the hand on the end of it.
    v = m.part("sleeve", (140, 0, 0))
    v.box(velvet(RASP, GOLD, TEAL, 5., .6), (0, 2.6, 0), (6.4, 5, 8.6), top=(.8, 1), axis=2)
    v.box(velvet(GOLD), (0, 2.6, 3.6), (7, 5.6, 1.2), top=(.8, 1))
    h = m.part("grab", (210, 0, 0))
    h.box(hide(PITH, 0, long=2, bright=.2), (0, 3, 4), (6, 5, 3))
    h.box(FLESH, (0, 3.4, 0), (8, 4, 7), axis=2)
    for i in range(4):
        q = h.part("grab%d" % i, ((i - 1.5) * 2.3, 4.6, -3))
        q.box(FLESH, (0, 0, -2.6), (1.9, 2, 6), axis=2)
        q = q.part("tip%d" % i, (0, 0, -5.4))
        q.box(FLESH, (0, -.2, -2.2), (1.7, 1.8, 5), top=(1, 1), axis=2)
        q.box(enamel(GULLET, 0, GULLET), (0, .8, -3.8), (1.3, .5, 1.8))
    t = h.part("grabT", (-4, 3, 0), (0, .7, 0))
    t.box(FLESH, (-.6, 0, -2.6), (2, 2.2, 6), axis=2)
    # One wall of a flat: skirting, paper, picture rail, on a stud frame. Folds flat.
    PAPER = ramp("#2c3a34", "#4c6456", "#7a9480", "#acbf9c", "#d8dcb6", "#f4f0d4")
    for k in range(3):
        w = m.part("wall%d" % k, (k * 70 + 280, 0, 0))
        paper = velvet((PAPER, ramp("#4a2c1c", "#80502c", "#b88044", "#e0b068", "#f6d898"), ramp("#33203a", "#5c3c60", "#90648a", "#c094ac", "#e6c4c4"))[k], (TERRA, RASP, GOLD)[k], GOLD, 4., .8)
        w.box(paper, (0, 9, -.3), (8, 14.4, .8), skip="s")
        w.box(enamel(WHITE, .2), (0, 1, -.6), (8, 2, 1.2))
        w.box(enamel(WHITE, .1), (0, 15.6, -.6), (8, 1, 1))
        for x in (-3.4, 3.4):
            w.box(wood(OAK), (x, 8, .8), (1.2, 16, 1.2))
        for y in (2, 9, 15.4):
            w.box(wood(OAK), (0, y, .8), (8, 1.1, 1.2))
        if k == 1:
            w.box(metal(GOLD), (0, 10, -1), (5, 5, .6))
            w.box(dark("#2a1820"), (0, 10, -1.4), (3.8, 3.8, .3), skip="s")
            w.box(FLESH, (0, 10, -1.7), (1.8, 2.4, .3), skip="s")
        if k == 2:
            w.box(enamel(CREAM, 0), (0, 7, -1), (1.8, 2.4, .5))
            w.box(BRASS, (0, 7.2, -1.4), (.6, 1.1, .5))
    # Made up for you.
    b = m.part("bed", (520, 0, 0))
    b.box(velvet(ramp("#4a4a56", "#7c7c86", "#aeb0b0", "#d8d8cc", "#f6f2e2"), LILAC, GOLD, 5., .7), (0, 3.6, 0), (34, 4, 29), axis=2)
    for x in (-17.4, 17.4):
        b.box(IRON_, (x, 1.8, 0), (1.4, 1.4, 30), axis=2)
        for z in (-12, 12):
            b.box(IRON_, (x, .6, z), (1.6, 3, 1.6))
    for z in (-14.6, 14.6):
        b.box(IRON_, (0, 1.8, z), (35, 1.4, 1.4))
    b.box(velvet(RASP, GOLD, TEAL, 6., .7), (0, 5.8, 0), (30, .8, 24), axis=2)
    for i in range(4):
        coil(b, metal(STEEL, .5, 1.1), ((i - 1.5) * 8, -2, (i % 2 * 2 - 1) * 9), 1.8, 4, 2, .5)
    q = b.part("pillow", (0, 5.4, -10))
    q.box(velvet(WHITE, LILAC, GOLD, 4., .5), (0, 1.6, 0), (22, 3.6, 7), top=(.9, .8), axis=0)
    # Teeth, where the spring clips are.
    for i in range(9):
        q.box(hide(PITH, 0, bright=.15), ((i - 4) * 3.4, 1, -5.4), (1.8, 5, 1.4), top=(.3, .5), rot=(.5, 0, 0))


def write():
    for name in MODELS:
        sculpt.export(MODELS[name]())
