"""What the enemies are made of. Each function makes a sculpt.Mat, worked out from where the texel is on the body."""
import numpy as np

from .common import BONE, BRIGHT, BRONZE, CLAY, FIRE, INK, IRON, OAK, VERD, mix, ramp, rgb
from .sculpt import Mat, _hash, noise, ramp_pick, speck

LINEN = ramp("#2a2a24", "#48463b", "#6d6957", "#938d76", "#b8b096", "#d8cfb4", "#ece4cc")
WET = ramp("#0f1517", "#192224", "#263335", "#374645", "#4d5e59", "#6b7d74")
DROWNED = ramp("#1d2925", "#33463d", "#526a5c", "#7a917c", "#a3b699", "#c9d3b4", "#e2e6cc")
SOAKED = ramp("#20251d", "#383e2f", "#565c46", "#7b7f63", "#a3a483", "#c6c4a1", "#dddabb")
ASHLAR = ramp("#1c211f", "#323936", "#4b534e", "#69716a", "#8a9187", "#abb0a2", "#ccd0c0")
PALE = ramp("#23282b", "#3d4447", "#5b6264", "#7e8584", "#a1a6a0", "#c3c5ba", "#dfdfd2")
WEATHERED = ramp("#1a1a15", "#2d2d25", "#444338", "#605d4d", "#7d7864", "#9b957d", "#b8b197")
HEMP = ramp("#231b12", "#43351f", "#6b573c", "#978059", "#c4ab7c", "#dcc79a")
HIDE = ramp("#1a110b", "#2c1d13", "#45301f", "#5f4630", "#7c6044", "#9a7c5a")
SKIN = ramp("#22120c", "#3c2217", "#5c3726", "#7f4f37", "#a26b4b", "#c08a64")
LOAM = ramp("#2c1d14", "#4a3223", "#6e4e36", "#94714f", "#b7936c", "#d2b48c", "#e6d0ac")
OXHIDE = ramp("#180b0a", "#2b1311", "#451f1a", "#643026", "#854637", "#a5644e")
LEAD = ramp("#16191b", "#262b2e", "#3b4246", "#566064", "#758084", "#97a2a3", "#bcc5c2")
WEED = ramp("#101a12", "#1c2d1d", "#2b4429", "#416038", "#5f7f4a", "#86a062")
CASSOCK = ramp("#230d0d", "#3b1413", "#5a1e1b", "#7a2c26", "#9b4235")
SKYCLOTH = ramp("#171c24", "#262e39", "#3a4552", "#54616c", "#738089", "#96a1a5", "#b9c0be")
GAS = ramp("#2a4a34", "#4f8055", "#86b96f", "#c4e08f", "#f2f7c4")
COLD = ramp("#2d4a56", "#54808f", "#9ccbd9", "#d6eef2", "#ffffff")
TALLOWLIT = ramp("#7a4a1a", "#c4853a", "#f0c070", "#fbe6b0", "#fffbe8")


def draw(fn, **k):
    def f(s):
        r = fn(s)
        if not isinstance(r, tuple):
            r = (r, None, None)
        c, a, e = r
        return np.array(c, float), np.ones((s.w_, s.h_)[::-1], bool) if a is None else a, e

    def g(s):
        s.h_, s.w_ = s.x.shape
        return f(s)
    return Mat(g, **k)


def lay(c, mask, colour):
    c[mask] = colour if np.ndim(colour) == 1 else np.asarray(colour)[mask]
    return c


def cloth(r, fold=.45, long=14, broad=2.4, damp=0., ragged=0., patch=0., weave=.10, wear=.35, solid=True):
    """Folds run down it. damp darkens it towards the floor, ragged eats its lower edge, patch sews others on."""
    def f(s):
        v = s.shade(wear) + (s.grain(long, broad) - .5) * fold + (s.noise(6, 5) - .5) * .16 + (s.speck(.5, 3) - .5) * weave
        if damp:
            v = v - damp * np.clip((s.world[..., 1] - 12) / 12, 0, 1)
        c = ramp_pick(r, v)
        if patch:
            on = s.noise(5, 23) > 1 - patch
            c = lay(c, on, ramp_pick(r, v - .16))
            c = lay(c, on & (np.abs(s.noise(5, 23) - (1 - patch)) < .03) & (s.speck(1, 4) > .4), rgb(r[-1]))
        a = None
        if ragged and s.name not in "ud":
            q = s.p.copy()
            q[..., 1] = 0
            cut = ragged * (.65 * noise(q, 1.7, s.seed + 9) + .5 * speck(q, .7, s.seed + 11))
            a = s.y < s.h - cut
            c = lay(c, a & (s.y > s.h - cut - .6), rgb(r[1]))
        return c, a, None
    return draw(f, solid=solid)


def strands(r, keep=.72, solid=False, long=20, thin=.8):
    """Hair, weed or fringe: a sheet with gaps between the strands, thinning out towards the ends."""
    def f(s):
        q = s.p.copy()
        q[..., s.axis] *= .06
        n = noise(q, thin, s.seed + 2)
        t = s.y / max(.01, s.h)
        v = s.shade(.1) + (n - .5) * .8 - .1 * t
        a = n < keep + .25 - .75 * t ** 2 - (s.speck(.5, 8) > .93) * .3
        a &= s.y < s.h * (.62 + .55 * noise(q, thin * 1.4, s.seed + 5))
        return ramp_pick(r, v), a, None
    return draw(f, solid=solid)


def flesh(r, blotch=.3, veins=.5):
    def f(s):
        v = s.shade(.2) + .06 + (s.noise(3.5) - .5) * blotch + (s.speck(.5, 3) - .5) * .06
        c = ramp_pick(r, v)
        if veins:
            k = s.cracks(5, 3)
            c = lay(c, (k < .07) & (s.noise(5, 6) > 1 - veins), ramp_pick(r, v - .17))
        return c
    return draw(f)


def wood(r, board=0., nails=False, moss=0., wear=.6):
    """Long grain with knots. board splits it into planks that wide."""
    def f(s):
        g = s.grain(18, .9)
        v = s.shade(wear) + (g - .5) * .5 + (s.grain(9, .5, 4) - .5) * .16
        across = s.x if s.axis == 1 or abs(s.n[1]) > .7 and s.axis == 2 else s.y
        c = None
        if board:
            k = np.floor(across / board)
            v = v + (_hash(k.astype(int), k.astype(int) * 0 + s.seed % 97, k.astype(int) * 0, 5) - .5) * .20
            gap = across % board < .5
            gap &= k > 0
            v = np.where(gap, v - .42, np.where((across % board < 1) & (k > 0), v + .08, v))
        c = ramp_pick(r, v)
        if nails and board:
            along = s.y if s.axis == 1 else s.x
            end = s.h if s.axis == 1 else s.w
            head = (np.abs(across % board - board / 2) < .3) & ((np.abs(along - 1.2) < .3) | (np.abs(end - along - 1.2) < .3))
            c = lay(c, head, IRON[5])
        if moss:
            m = s.noise(4, 31) + (1 - s.ao) * .25 + np.clip((s.world[..., 1] - 6) / 60, 0, .3)
            c = lay(c, m > 1.05 - moss, ramp_pick(WEED, v + .1))
        return c
    return draw(f)


def stone(r, lichen=.0, pits=.10, streak=0., wear=.8, soft=.34):
    def f(s):
        v = s.shade(wear) + (s.noise(6) - .5) * soft + (s.noise(2, 2) - .5) * .20 + (s.speck(.5, 3) - .5) * .10
        v = np.where(s.speck(1, 12) > 1 - pits * .5, v - .18, v)
        k = s.cracks(11, 7)
        v = np.where((k < .035) & (s.noise(9, 8) > .55), v - .3, v)
        if streak:
            v = v - streak * (s.grain(26, 1.3, 9) > .62)
        c = ramp_pick(r, v)
        if lichen:
            m = s.noise(3.2, 14) * .8 + s.speck(.5, 15) * .2 + max(0, s.up) * .14
            c = lay(c, m > 1 - lichen, ramp_pick(VERD, v + .02))
            c = lay(c, m > 1.12 - lichen, ramp_pick(WEED, v + .28))
        return c
    return draw(f)


def bronze(green=.4, r=BRONZE, wear=.9, gloss=.12):
    """Rubbed on the edges, green where nothing touches it."""
    def f(s):
        v = s.shade(wear) + (s.noise(5) - .5) * .22 + (s.speck(.5, 3) - .5) * .05
        v = v + gloss * (np.abs(s.x - s.w * .28) < .6) * (s.w > 3)
        c = ramp_pick(r, v)
        m = s.noise(4, 21) * .7 + s.noise(1.5, 22) * .22 + (1 - s.ao) * .5 - (s.edge < .6) * .2
        c = lay(c, m > 1.02 - green * .8, ramp_pick(VERD, v + .06))
        return c
    return draw(f)


def iron(rust=.25, r=IRON, wear=.9):
    def f(s):
        v = s.shade(wear) + (s.noise(4) - .5) * .24 + (s.speck(.5, 3) - .5) * .09
        c = ramp_pick(r, v)
        m = s.noise(3, 21) * .75 + s.speck(.5, 22) * .2 + (1 - s.ao) * .3
        return lay(c, m > 1.02 - rust, ramp_pick(ramp("#1d0f09", "#3a1c10", "#5c2f1a", "#7e4727", "#9d6238"), v))
    return draw(f)


def leather(r=HIDE, stitch=True, soot=0.):
    def f(s):
        v = s.shade(.6) + (s.noise(4) - .5) * .28 + (s.noise(1, 2) - .5) * .14 - soot * .2
        c = ramp_pick(r, v)
        if stitch and min(s.w, s.h) > 3.4:
            c = lay(c, (s.edge > .5) & (s.edge < 1) & (np.floor((s.x + s.y) * 2) % 3 == 0), HEMP[3])
        return c
    return draw(f)


def rope(r=HEMP, wide=1.5):
    def f(s):
        if s.name == "end":
            return ramp_pick(r, s.shade(.2) - .1)
        k = (s.y + s.x * .9) % wide / wide
        round_ = 1 - np.abs(s.x / max(.01, s.w) - .42) * 1.1
        v = s.shade(.1) - .22 + round_ * .28 + np.where(k < .34, -.26, np.where(k > .7, .12, 0)) + (s.speck(.5, 3) - .5) * .1
        return ramp_pick(r, v)
    return draw(f)


def sally():
    """The woolly striped grip on a bell rope: the one bright thing a ringer owns."""
    def f(s):
        k = np.floor((s.world[..., 1] * 1. + s.x * .8) / 2.6).astype(int) % 3
        v = s.shade(.1) + (s.speck(.5, 3) - .5) * .34 + .08
        red, white, blue = ramp("#3b1210", "#6e201c", "#a5352c", "#cf5742"), ramp("#6d6654", "#a39a80", "#cfc5a6", "#ede5ca"), ramp("#16232b", "#27414d", "#416675", "#6b92a0")
        out = ramp_pick(red, v)
        out = lay(out, k == 1, ramp_pick(white, v))
        return lay(out, k == 2, ramp_pick(blue, v))
    return draw(f)


def clay(r=CLAY, cell=7, straw=True, wide=.05, soot=0., heat=0.):
    """Fired loam. heat lets the metal behind show in the cracks."""
    def f(s):
        v = s.shade(.7) + (s.noise(5) - .5) * .30 + (s.noise(1.4, 2) - .5) * .16
        if soot:
            v = v - soot * np.clip(s.noise(9, 41) * 1.6 - .5, 0, 1)
        c = ramp_pick(r, v)
        if straw:
            q = s.grain(3, .6, 17)
            c = lay(c, (q > .86) & (s.speck(1.5, 18) > .5), rgb("#c49a66"))
        k = s.cracks(cell, 3)
        c = lay(c, k < wide + .05, ramp_pick(r, v - .22))
        c = lay(c, k < wide, rgb(r[0]))
        e = None
        if heat:
            e = (k < wide * .9) & (s.noise(8, 44) > 1 - heat)
            c = lay(c, e, ramp_pick(FIRE, .52 + s.noise(3, 45) * .45))
        return c, None, e
    return draw(f)


SLAG = ramp("#0c0b0b", "#171415", "#262021", "#3a3030", "#544543", "#776460", "#9a8780")


def slag(heat=.4, cell=5, wide=.055):
    """Half glass, half iron. The fractures are still lit."""
    def f(s):
        k = s.cracks(cell, 3)
        v = s.shade(1.) + (s.noise(3) - .5) * .4 + (s.speck(.5, 3) - .5) * .12
        c = ramp_pick(SLAG, v)
        c = lay(c, (s.noise(2, 8) > .74), ramp_pick(ramp("#2a1a14", "#4d2c1c", "#74432a"), v))
        hot = s.noise(6, 44) > 1 - heat
        c = lay(c, (k < wide + .06) & hot, rgb("#5a1a0a"))
        e = (k < wide) & hot
        return lay(c, e, ramp_pick(FIRE, .45 + s.noise(2.5, 45) * .5)), None, e
    return draw(f)


def coals(power=.012, dull=.35):
    """A bed of live coal."""
    def f(s):
        k = s.cracks(3.2, 3)
        n = s.noise(5, 4) * .6 + s.noise(1.5, 5) * .5
        v = .28 + n * .62 + np.where(k < .18, .22, 0)
        c = ramp_pick(FIRE, v)
        ash = (n < dull) & (k > .18)
        return lay(c, ash, ramp_pick(ramp("#1a1210", "#3a201a", "#5e3428"), s.noise(1, 7))), None, ~ash
    return draw(f, lamp=power, flat=True)


def lit(r=FIRE, power=.02, low=.45, solid=False):
    """Something that is all light: hottest in the middle."""
    def f(s):
        d = np.minimum(1, s.edge / max(.6, min(s.w, s.h) * .5))
        v = low + d * (1 - low) * .9 + (s.noise(1.5, 3) - .5) * .18
        return ramp_pick(r, v), None, np.ones(s.x.shape, bool)
    return draw(f, lamp=power, flat=True, solid=solid)


def dark(c="#090a0a"):
    def f(s):
        return ramp_pick([c, mix(c, "#000000", .3), mix(c, "#2b322f", .25)], s.speck(1, 3) * .9)
    return draw(f, solid=False, flat=True)


def paper(lines=True):
    def f(s):
        c = ramp_pick(BONE, s.shade(.3) + .22 + (s.noise(3) - .5) * .2)
        if lines and s.name in "nu" and min(s.w, s.h) > 2:
            row = np.floor(s.y * 2).astype(int) % 3 == 1
            c = lay(c, row & (s.edge > .6) & (s.speck(1, 5) > .25), BONE[1])
        return c
    return draw(f)


def pool(r, shine):
    """Standing water or metal: a ragged round patch on the floor."""
    def f(s):
        d = np.hypot(s.x / s.w - .5, s.y / s.h - .5) * 2
        q = np.stack([s.x, s.y, s.x * 0], -1)
        a = d < .72 + .3 * noise(q, 4, s.seed)
        v = .25 + .5 * noise(q, 3, s.seed + 1) + np.where(d > .72, .15, 0)
        return ramp_pick(r, v), a, a if shine else None
    return draw(f, solid=False, flat=True, lamp=.004 if shine else 0)


# ---------------------------------------------------------------- things drawn on one face

GLYPHS = {
    "A": "010101111101101", "B": "110101110101110", "C": "011100100100011", "D": "110101101101110", "E": "111100110100111",
    "G": "011100101101011", "H": "101101111101101", "I": "111010010010111", "L": "100100100100111", "N": "101111111101101",
    "O": "010101101101010", "R": "110101110101101", "S": "011100010001110", "T": "111010010010010", "V": "101101101101010",
    "W": "101101111111101", "X": "101101010101101", "Y": "101101010010010", "M": "101111111101101", "U": "101101101101111",
    "P": "110101110100100", " ": "000000000000000", "1": "010110010010111", "9": "011101011001110", "4": "101101111001001",
}


def text(word, at, face, tone, glow=False, scale=1):
    """Cuts three-by-five letters into one face, at texels from its top left."""
    def ink(s, c, a, e):
        if s.name != face:
            return c, a, e
        for i, ch in enumerate(word):
            g = GLYPHS[ch]
            for k, on in enumerate(g):
                if on == "1":
                    y, x = (at[1] + k // 3 * scale), (at[0] + (i * 4 + k % 3) * scale)
                    c[y:y + scale, x:x + scale] = rgb(tone)
                    if y + scale < c.shape[0]:
                        c[y + scale, x:x + scale] = c[y + scale, x:x + scale] * .5 + np.array(rgb(tone)) * .5
        return c, a, e
    return ink


def art(rows, key, face="n", at=(0, 0), glow=""):
    """Pixels placed by hand on one face."""
    def ink(s, c, a, e):
        if s.name != face:
            return c, a, e
        e = np.zeros(a.shape, bool) if e is None else e.copy()
        a = a.copy()
        for y, row in enumerate(rows):
            for x, ch in enumerate(row):
                yy, xx = at[1] + y, at[0] + x
                if ch in key and yy < c.shape[0] and xx < c.shape[1]:
                    c[yy, xx] = rgb(key[ch])
                    a[yy, xx] = True
                    e[yy, xx] = ch in glow
        return c, a, e
    return ink


def both(*inks):
    def ink(s, c, a, e):
        for i in inks:
            c, a, e = i(s, c, a, e)
        return c, a, e
    return ink
