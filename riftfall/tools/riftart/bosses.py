"""Boss sheets: a 4x4 grid of 64px materials on 256x256.

The renderer gives every box face the four CORNERS of its tile, cut to size. So each material is worked out from its
edges inwards: whatever is drawn along the edge lands on the edge of every box, and the middle stays plain enough to
hide the join. The exception is the head, an ordinary 40x20 box unwrap at the top left of tile 8.
"""
import math
import random

from PIL import Image

from .common import (BRIGHT, BRONZE, CLAY, FIRE, INK, IRON, ROCK, VERD, Canvas, Noise, clamp,
                     fractal, mix, pick, ramp, rgb, save, voronoi)
from .gui import CAST

T = 64
ORDER = ["metal", "darkmetal", "bone", "cloth", "glow", "crystal", "gold", "leather", None, "stone", "trim", "blade"]
STEEL = ramp("#1a2023", "#39434a", "#67747b", "#9cabb1", "#cfdcde", "#f3fbfb")
HEMP = ramp("#231b12", "#43351f", "#6b573c", "#978059", "#c4ab7c")
HIDE = ramp("#1a110b", "#2c1d13", "#45301f", "#5f4630", "#7c6044")
EARTH = ramp("#130e0a", "#1f1710", "#2e2218", "#403022", "#57432f")
TURF = ramp("#141b12", "#222d1a", "#334224", "#475a30", "#62753f", "#86955a")


def edge(x, y):
    """(steps in from the nearest edge, True if that edge is the lit one)."""
    d = min(x, y, 63 - x, 63 - y)
    return d, x == d or y == d and x != 63 - d


def corner(x, y):
    """Distance from the nearest corner's two edges, and which quadrant this is."""
    return min(x, 63 - x), min(y, 63 - y), x > 31, y > 31


def light(x, y):
    """A soft facet per quadrant: top left bright, bottom right dark, stepping where the light would turn."""
    dx, dy, right, low = corner(x, y)
    v = .56 - .07 * right - .09 * low
    band = (dx + dy) % 15
    return v + (.10 if band < 4 and not (right and low) else -.04 if band > 11 else 0)


def material(field, rim, depth):
    """rim(d, lit, x, y) for the first `depth` steps in from the edge, field(x, y) for the rest."""
    def f(x, y):
        d, lit = edge(x, y)
        c = rim(d, lit, x, y) if d < depth else None
        return c if c is not None else field(x, y)
    return Canvas(T).each(f)


def moulded(r, field, line):
    """Light rim, then a dark inner line under it. Two pixels only: most boxes are under a dozen wide."""
    def rim(d, lit, x, y):
        return (r[-1] if lit else r[1]) if d == 0 else line if lit else r[2]
    return material(field, rim, 2)


# ---------------------------------------------------------------- materials

def turf(seed):
    """A cut sod seen from the grass side: crumbling earth round the edge, blades leaning over it."""
    n, m = fractal(seed, T, (8, 4, 2), (3, 2, 1)), Noise(seed + "m", T, 2)

    def rim(d, lit, x, y):
        cut = .3 + 1.5 * m(x * 3, y * 3)
        if d < cut:
            return EARTH[4 if lit and d == 0 else 3 if lit else 1 if d == 0 else 2]
        if d < cut + 1:
            return TURF[1]

    def field(x, y):
        dx, dy, right, low = corner(x, y)
        blade = (x * 7 + (y // 3) * 5) % 11
        v = light(x, y) + (n(x, y) - .5) * .7 + (.16 if blade == 0 else -.14 if blade == 1 else 0)
        return pick(TURF, v)
    return material(field, rim, 3)


def earth(seed, wet=True):
    """Dug clay: spade slices, small stones, a root here and there."""
    n, s = fractal(seed, T, (8, 4, 2), (3, 2, 1)), random.Random("riftfall-" + seed)

    def field(x, y):
        slice_ = (y + x // 6) % 9
        return pick(EARTH, light(x, y) - .08 + (n(x, y) - .5) * .6 + (.18 if slice_ == 0 else -.14 if slice_ == 8 else 0))
    c = material(field, lambda d, lit, x, y: EARTH[4 if lit else 1] if d == 0 else EARTH[0] if not lit else None, 2)
    for _ in range(34):
        x, y = s.randrange(4, 59), s.randrange(4, 59)
        c.set(x, y, ROCK[6]).set(x + 1, y, ROCK[5]).set(x, y + 1, ROCK[4]).set(x + 1, y + 1, ROCK[2])
    for _ in range(9):
        x, y = s.randrange(4, 56), s.randrange(4, 56)
        for i in range(s.randrange(4, 9)):
            c.set(x + i, y + (i * 2) // 3, HEMP[3 if i % 3 else 4])
    return c


def boards(seed, r):
    """Pale worn wood: rounded arrises, long grain, one peg near each corner."""
    n, m = Noise(seed, T, 4), Noise(seed + "f", T, 2)

    def field(x, y):
        dx, dy, right, low = corner(x, y)
        v = light(x, y) + (n(x * 3, y // 4) - .5) * .55 + (m(x * 5, y // 3) - .5) * .25
        if dx == 5 and dy > 3 or dx == 13:
            return r[1]
        return pick(r[1:], v)

    def rim(d, lit, x, y):
        return (r[-1] if lit else r[1]) if d == 0 else (r[-2] if lit else r[2])
    c = material(field, rim, 2)
    for x in (3, 59):
        for y in (4, 58):
            c.set(x, y, r[0]).set(x + 1, y, r[1]).set(x, y + 1, r[1])
    return c


def ropework(seed, r, frayed=False):
    """Rope laid side by side, four pixels to a strand, bound at the top and loose at the bottom."""
    n = Noise(seed, T, 2)

    def f(x, y):
        dx, dy, right, low = corner(x, y)
        strand, t = dx // 4, dx % 4
        if low and dy < 5 + int(5 * n(strand * 7, 3)) and frayed:
            # The end has come unlaid: single yarns, dark gaps between.
            return r[4 - min(2, dy // 3)] if (dx + y // 3) % 2 == 0 else r[0]
        if not low and dy in (1, 2):
            return r[3] if dy == 1 else r[1]
        if t == 3:
            return r[0]
        # One diagonal per strand, the way a laid rope shows its yarns.
        v = 1 if (y + t + strand) % 4 == 0 else 4 if t == 0 and not right else 3 if t < 2 else 2
        return r[int(clamp(v - (1 if right and low else 0), 1, 4))]
    return Canvas(T).each(f)


def cast(seed, metal, stain, amount):
    """Cast bronze: moulded edge with verdigris lying in the cove."""
    n = fractal(seed, T, (16, 8, 4), (3, 2, 1))

    def rim(d, lit, x, y):
        v = n(x, y)
        if d == 0:
            return metal[-1 if lit else 1]
        if d == 1:
            return stain[1] if lit else metal[2]
        return stain[3 if lit else 2] if v < amount + .12 else None

    def field(x, y):
        v = n(x, y)
        if v < amount:
            return pick(stain[1:6], light(x, y) + (v - .4) * .5)
        return pick(metal[1:], light(x, y) + (v - .5) * .35)
    return material(field, rim, 3)


def polished(seed, r):
    """Rubbed bright: the brightest thing on the boss, so it is almost plain. One hard reflection."""
    n = Noise(seed, T, 8)

    def field(x, y):
        dx, dy, right, low = corner(x, y)
        d = dx + dy
        v = .62 + (n(x, y) - .5) * .2 - .10 * (right and low)
        return r[-1] if 6 <= d <= 8 and not (right and low) else pick(r[1:], v + (.14 if d < 6 else 0))
    return material(field, lambda d, lit, x, y: r[-2 if lit else 1] if d == 0 else None, 1)


def lettered(seed, metal, stain, word):
    """A narrow inscribed band every 16 rows, so even a two-pixel strip shows bead and shadow."""
    def f(x, y):
        p = y % 16
        if p in (0, 12):
            return metal[-1]
        if p in (1, 13):
            return metal[-3]
        if p in (2, 11):
            return stain[0]
        if p == 14:
            return stain[2]
        if p == 15:
            return stain[1]
        return stain[2]
    c = Canvas(T).each(f)
    for y0 in range(4, T, 16):
        for k in range(4):
            for i, ch in enumerate(word):
                for y, row in enumerate(CAST[ch]):
                    for x, on in enumerate(row):
                        if on == "#":
                            c.set(k * 16 + i * 4 + x, y0 + y, metal[-2])
    return c


def clay(seed):
    """Loam: fired, cracked from the edges in, chopped straw all through it."""
    n, s, v = fractal(seed, T, (8, 4, 2), (3, 2, 1)), random.Random("riftfall-" + seed), voronoi(seed, T, 26)

    def field(x, y):
        i, e = v(x, y)
        if e < .55 and n(x + 9, y) > .52:
            return CLAY[0]
        return pick(CLAY[1:], light(x, y) - .06 + (n(x, y) - .5) * .5)
    c = moulded(CLAY, field, CLAY[1])
    for _ in range(110):
        x, y, k = s.randrange(3, 57), s.randrange(3, 60), s.choice(((1, 0), (1, 1), (1, -1), (0, 1)))
        for i in range(s.randrange(2, 5)):
            c.set(x + i * k[0], y + i * k[1], "#c2a368" if i < 2 else "#8e7346")
    return c


def hooped(seed):
    """Iron hoops on black clay: bead, flat, rivet, shadow, every eight rows."""
    def f(x, y):
        p, dx = y % 8, min(x, 63 - x)
        if p == 7:
            return INK
        if p in (2, 3, 4) and dx in (2, 3, 4):
            return IRON[[6, 5, 4, 5, 4, 3, 4, 3, 1][(p - 2) * 3 + dx - 2]]
        return [IRON[6], IRON[4], IRON[4], IRON[3], IRON[3], IRON[2], IRON[1]][p]
    return Canvas(T).each(f)


def sooty(seed, r):
    n = fractal(seed, T, (16, 8, 2), (3, 2, 1))
    return moulded(r, lambda x, y: pick(r, light(x, y) - .10 + (n(x, y) - .5) * .5), r[0])


def molten(seed, r):
    """Dull skin at the edge, white in the middle: light comes from inside the box."""
    n = fractal(seed, T, (8, 4), (2, 1))

    def f(x, y):
        d = edge(x, y)[0]
        v = clamp(d / 6.0) * .75 + (n(x, y) - .5) * .7
        return pick(r, .12 + v * .9)
    return Canvas(T).each(f)


def seamed(seed, r, hot):
    """Slag: dark lumps with metal still running between them."""
    n, v = fractal(seed, T, (16, 4), (2, 1)), voronoi(seed, T, 22)

    def f(x, y):
        i, e = v(x, y)
        if e < 1.0:
            return hot[4] if n(x, y) > .5 else hot[3]
        if e < 2.0:
            return hot[1]
        return pick(r, light(x, y) - .1 + (i % 4) * .07 + (n(x, y) - .5) * .4)
    return Canvas(T).each(f)


def hide(seed, stitched=True):
    """Leather strap: burnished edge, one row of stitches set in from it, creases across."""
    n = fractal(seed, T, (8, 4, 2), (3, 2, 1))

    def rim(d, lit, x, y):
        if d == 0:
            return HIDE[4 if lit else 0]
        if d == 1 and stitched:
            k = (x if y == edge(x, y)[0] or y == 63 - edge(x, y)[0] else y) % 4
            return HEMP[3] if k < 2 else HIDE[1]
        return HIDE[2 if stitched else 3]

    def field(x, y):
        crease = (y + int(2 * n(x, 5))) % 13
        return pick(HIDE, light(x, y) + (n(x, y) - .5) * .4 + (-.2 if crease == 0 else .12 if crease == 1 else 0))
    return material(field, rim, 3 if stitched else 2)


def forged(seed, r):
    """Hammered iron: overlapping round flats, each with its own lit side. No seams, no rivets: one lump of metal."""
    s = random.Random("riftfall-" + seed)
    dents = [(s.uniform(0, T), s.uniform(0, T), s.uniform(4.0, 6.5)) for _ in range(74)]
    height = {}
    for y in range(T):
        for x in range(T):
            best, tone = 9, 0
            for cx, cy, rad in dents:
                dx, dy = (x - cx + 32) % T - 32, (y - cy + 32) % T - 32
                d = math.hypot(dx, dy) / rad
                if d < best:
                    best, tone = d, (dx + dy) / rad
            height[(x, y)] = (best, tone)

    def field(x, y):
        d, tone = height[(x, y)]
        # The near side of a dent is in shadow and the far side catches the light.
        return pick(r, light(x, y) - .08 + tone * .19 + (.16 if d > .85 and tone > .2 else 0))
    return moulded(r, field, r[0])


def struck(seed):
    """The face that hits: mirror bright in the middle, scored, dulling to iron at the edge."""
    n, s = Noise(seed, T, 8), random.Random("riftfall-" + seed)

    def f(x, y):
        d = edge(x, y)[0]
        if d == 0:
            return IRON[4] if edge(x, y)[1] else IRON[1]
        return pick(STEEL[1:], .34 + min(d, 7) * .07 + (n(x, y) - .5) * .22 + (.12 if (x + y) % 17 < 3 else 0))
    c = Canvas(T).each(f)
    for _ in range(26):
        x, y = s.randrange(2, 58), s.randrange(2, 58)
        for i in range(s.randrange(3, 7)):
            c.set(x + i, y + i // 3, STEEL[2] if i else STEEL[1])
    return c


def keen(seed, r, bright):
    """Iron running lengthwise with a ground edge down both sides."""
    n = Noise(seed, T, 4)

    def f(x, y):
        dx = min(x, 63 - x)
        if dx == 0:
            return bright[-1]
        if dx == 1:
            return bright[-2]
        if dx == 2:
            return r[1]
        return pick(r, light(x, y) + (n(x * 2, y // 3) - .5) * .4)
    return Canvas(T).each(f)


def split(seed, metal, stain, pale):
    """Green bell metal with the crack running corner to corner: dark lips, pale light in the gap."""
    c = cast(seed, metal, stain, .62)
    s = random.Random("riftfall-" + seed)
    # The break runs corner to corner, wandering by the same amount at the same distance from either end, so it meets
    # itself in the middle of a face of any size.
    off, wander = [], 0
    for t in range(32):
        if t % 2 == 0:
            wander = int(clamp(wander + s.choice((-1, 0, 1, 1)), -1, 3))
        off.append(wander)
    line = []
    for t in range(32):
        prev = off[max(0, t - 1)]
        for y in range(min(t + prev, t + off[t]), max(t + prev, t + off[t]) + 1):
            line += [(t, y), (63 - t, 63 - t + (y - t))]
        if t in (4, 13, 22):
            line += [(t + i, t + off[t] - 1 - i // 2) for i in range(1, 6)]
    line = [(x, y) for x, y in line if 0 <= y < T]
    for x, y in line:
        c.set(x, y + 1, stain[0]).set(x - 1, y, stain[0])
    for x, y in line:
        c.set(x, y, pale)
    return c


# ---------------------------------------------------------------- heads: 10x10 faces, no faces

def head(front, side, top, back, bottom, key):
    """Assembles the 40x20 unwrap for a 10x10x10 box."""
    c = Canvas(40, 20)
    for (x0, y0), rows in (((10, 0), top), ((20, 0), bottom), ((0, 10), side), ((10, 10), front), ((20, 10), [r[::-1] for r in side]), ((30, 10), back)):
        assert len(rows) == 10 and all(len(r) == 10 for r in rows), rows
        c.art(x0, y0, rows, key)
    return c


def compose(name, mats, face, head_mat):
    im = Image.new("RGBA", (256, 256))
    tiles = {k: c.image() for k, c in mats.items()}
    for i in range(16):
        k = ORDER[i] if i < 12 else "darkmetal"
        im.paste(tiles[k or head_mat], (i % 4 * T, i // 4 * T))
    im.paste(face.image(), (0, 128))
    save(im, "entity", name + ".png")


def sexton():
    old = ramp("#1f150e", "#3a2a1c", "#59412a", "#7a5b38", "#9a764a", "#bd9560")
    mats = {
        "metal": turf("sx-turf"),
        "darkmetal": earth("sx-earth"),
        "bone": boards("sx-wood", ramp("#241c13", "#4d4030", "#7a6a50", "#a19070", "#c3b28f", "#ddd0ae")),
        "cloth": ropework("sx-rope", HEMP, True),
        "glow": polished("sx-brass", BRIGHT),
        "crystal": polished("sx-brass2", BRIGHT),
        "gold": cast("sx-bell", old, VERD, .52),
        "leather": ropework("sx-grip", HEMP[:4] + [mix(HEMP[3], HEMP[4], .4)]),
        "stone": earth("sx-stones"),
        "trim": lettered("sx-band", old, VERD, "TOLL"),
        "blade": keen("sx-spade", IRON[1:6], ramp("#7a827b", "#c9cabb")),
    }
    # A small bell, mouth down: wires, an inscription going round, a green waist, a lip rubbed bright by one thumb.
    k = {"I": INK, "a": old[5], "b": old[4], "c": old[3], "d": old[2], "e": old[1], "1": VERD[1], "2": VERD[2], "3": VERD[3], "4": VERD[4],
         "B": BRIGHT[5], "W": BRIGHT[6], "M": BRIGHT[3]}
    front = ["aabbbbbccd", "2322123211", "abbbbbbccd", "b1bb1b1bb1", "b1b11b1b11", "b1bb1b1bb1", "abbbbbbccd", "3bb4bbcc21", "MBWWBBBMMd", "MMMMMMMMee"]
    side = ["aabbbbbccd", "2321122321", "abbbbbbccd", "bb1b1b1bb1", "b11b1b1b11", "bb1b1b1bb1", "abbbbbbccd", "4bbb3bcc21", "abbbbbbccd", "ccccccddee"]
    back = ["aabbbbbccd", "1223221211", "abbbbbbccd", "1b1bb1b1b1", "1b1b11b1b1", "1b1bb1b1b1", "abbbbbbccd", "34bbb4cc21", "abbbbbbccd", "ccccccddee"]
    top = ["dcccccccce", "cbbbbbbbbd", "cb322223bd", "cb2eeee2bd", "cb2eIIe2bd", "cb2eIIe2bd", "cb2eeee2bd", "cb322223bd", "cbbbbbbbbd", "eddddddddd"]
    bottom = ["MMMMMMMMMM", "MIIIIIIIIM", "MIIIIIIIIM", "MIIIddIIIM", "MIIdbcdIIM", "MIIdcddIIM", "MIIIddIIIM", "MIIIIIIIIM", "MIIIIIIIIM", "MMMMMMMMMM"]
    compose("gravewarden", mats, head(front, side, top, back, bottom, k), "gold")


def founder():
    black = ramp("#0d0b0a", "#191412", "#261e1a", "#352a24", "#4a3b32")
    fresh = ramp("#33231a", "#5e3d22", "#8a5a2e", "#b87c42", "#dca35c", "#f5cc84")
    pale = ramp("#4a3a2c", "#6e5a44", "#927a5c", "#b49a76", "#cfb890", "#e2d0aa")
    mats = {
        "metal": clay("fd-clay"),
        "darkmetal": sooty("fd-soot", black),
        "bone": boards("fd-ash", pale),
        "cloth": hide("fd-apron", False),
        "glow": molten("fd-pour", FIRE[2:]),
        "crystal": seamed("fd-crust", black, FIRE),
        "gold": cast("fd-cast", fresh, black + [black[-1]] * 2, .30),
        "leather": hide("fd-strap"),
        "stone": seamed("fd-slag", ramp("#1a1412", "#2a201c", "#3a2d26", "#4e3e34"), FIRE),
        "trim": hooped("fd-hoop"),
        "blade": keen("fd-tripod", IRON[1:6], ramp("#8a5a2e", "#dca35c")),
    }
    # The gate of a mould. Every side is clay and hoop; only the top is open, and there is bronze in it.
    k = {"0": CLAY[0], "1": CLAY[1], "2": CLAY[2], "3": CLAY[3], "4": CLAY[4], "5": CLAY[5], "s": "#c2a368", "I": IRON[6], "i": IRON[4], "j": IRON[2],
         "R": FIRE[1], "o": FIRE[3], "y": FIRE[4], "Y": FIRE[5], "W": FIRE[6], "K": black[0]}
    front = ["544y444332", "433oy33321", "IIIoyIIIii", "iiiRoiiijj", "0000R00000", "43s33o3321", "433s333211", "IIIIIIIIii", "iiiiiiiijj", "3322s22110"]
    side = ["5444444332", "433s333321", "IIIIIIIIii", "iiiiiiiijj", "0000000000", "4333s33321", "4s33333211", "IIIIIIIIii", "iiiiiiiijj", "3322222110"]
    back = ["5444444332", "4333333s21", "IIIIIIIIii", "iiiiiiiijj", "0000000000", "43s3333321", "4333333211", "IIIIIIIIii", "iiiiiiiijj", "33s2222110"]
    top = ["5444444443", "4333003332", "430KKKK032", "43KRooRK32", "40KoYyoK02", "40KoWYoK02", "43KRoyRK32", "430KKoK032", "4333oy3332", "3222yo2221"]
    compose("forgemaster", mats, head(front, side, top, back, ["1111111111"] + ["1222222221"] * 8 + ["1111111111"], k), "metal")


def tongue():
    dull = ramp("#0d1112", "#1a2123", "#283133", "#384345", "#4d5a5b", "#6d7a77")
    mats = {
        "metal": forged("tg-iron", dull),
        "darkmetal": forged("tg-dark", ramp("#07090a", "#0e1213", "#161c1e", "#1f2729", "#2b3536")),
        "bone": struck("tg-face"),
        "cloth": ropework("tg-rope", ramp("#16140f", "#2c2820", "#4b4436", "#70664f", "#968a6c"), True),
        "glow": polished("tg-bright", STEEL),
        "crystal": struck("tg-face2"),
        "gold": cast("tg-bronze", ramp("#1c1712", "#33291f", "#4e3f2e", "#6b573e", "#8a7250", "#ab9168"), VERD, .34),
        "leather": hide("tg-strap"),
        "stone": forged("tg-scale", ramp("#120f0d", "#1f1a17", "#2e2622", "#3f342c", "#524337")),
        "trim": hide("tg-tie"),
        "blade": keen("tg-edge", dull, STEEL),
    }
    # The buckle that hangs him: strap up the front and over the top, iron frame, one bright pin.
    k = {"0": HIDE[0], "1": HIDE[1], "2": HIDE[2], "3": HIDE[3], "4": HIDE[4], "t": HEMP[4], "f": dull[5], "F": IRON[6], "g": dull[3], "h": dull[1],
         "S": STEEL[4], "W": STEEL[5], "s": STEEL[3], "K": INK, "a": dull[4], "b": dull[3], "c": dull[2], "d": dull[1]}
    front = ["ac4t33t1cd", "ac4333t1bd", "FFFFFFFFFg", "Fh43s321hg", "FK4tS3t1Kg", "FK43S321Kg", "Fh4tW3t1hg", "fgggSggggh", "ac4tKKt1cd", "bc433321dd"]
    side = ["abbbbbbbcd", "abcbbbcbcd", "Fgggabbbcd", "Fhbbbcbbcd", "Fhbabbbbcd", "Fhbbbbcbcd", "Fhcbbabbcd", "fhhhbbbbcd", "abbbbcbbcd", "bccccccccd"]
    back = ["ac4t33t1cd", "bc4333t1cd", "ac4t33t1cd", "ac433321bd", "bc4t33t1cd", "ac4333t1cd", "ac4t33t1cd", "bc433321cd", "ac4t33t1bd", "bc433321dd"]
    top = ["bc4t33t1cd", "ac433321cd", "ac4t33t1cd", "ac2222t1cd", "bc0KKK01cd", "ac0KKK01cd", "ac3333t1cd", "ac4t33t1cd", "bc433321cd", "ac4t33t1cd"]
    compose("sovereign", mats, head(front, side, top, back, ["bccccccccd"] + ["cddddddddd"] * 8 + ["dddddddddd"], k), "metal")


def anchor():
    pale = rgb("#e8f2df")
    old = ramp("#1f150e", "#33271b", "#4f3b27", "#6d5235", "#8d6d45", "#b08c5a")
    mats = {
        "metal": cast("an-m", old, VERD, .60),
        "darkmetal": sooty("an-d", ramp("#0c1210", "#131d1a", "#1b2a26", "#253a34", "#335048")),
        "bone": polished("an-b", ramp("#5d6e62", "#8fa394", "#bccbb8", "#d8e4d0", "#f4fbee")),
        "cloth": ropework("an-r", HEMP, True),
        "glow": molten("an-g", ramp("#6fa794", "#a3cbb4", "#cfe5cd", "#eef7e4", "#ffffff")),
        "crystal": split("an-c", old, VERD, pale),
        "gold": cast("an-o", BRIGHT[1:], VERD, .26),
        "leather": hide("an-l"),
        "stone": moulded(ROCK, _rough("an-s"), ROCK[1]),
        "trim": lettered("an-t", old, VERD, "TOLL"),
        "blade": keen("an-w", old, BRIGHT),
    }
    k = {"0": VERD[0], "1": VERD[1], "2": VERD[2], "3": VERD[3], "4": VERD[4], "b": old[4], "a": old[5], "c": old[2], "P": pale, "p": rgb("#a9c4ac")}
    front = ["aaaabbbbbc", "2323012321", "3b4b0P3b21", "3b4b0p0b21", "34430P0321", "4430Pp0321", "3430P03221", "aab0pPbbbc", "2210P01210", "ccc0Pccccc"]
    side = ["aaabbbbbbc", "2322123221", "3bb4b3bb21", "3b44b3b321", "3bb4b3bb21", "4433433221", "3443332211", "aabbbbbbbc", "2211221110", "cccccccccc"]
    top = ["2222222221", "2333333321", "23bbbbbb21", "23b4444b21", "23b4PP4b21", "23b40P4b21", "23b4444b21", "23bbbPbb21", "22222P2221", "11111P1110"]
    compose("anchor", mats, head(front, side, top, side, top, k), "crystal")


def _rough(seed):
    n = fractal(seed, T, (8, 4, 2), (3, 2, 1))
    return lambda x, y: pick(ROCK[1:6], light(x, y) + (n(x, y) - .5) * .6)


def write():
    sexton()
    founder()
    tongue()
    anchor()
