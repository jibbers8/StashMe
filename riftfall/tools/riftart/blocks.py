"""Block textures and models left over from the old rooms, and the item models and blockstates of everything with a type.

The eight things in a room you can use are drawn in fixtures.py. The rest goes when the last of the old rooms does.
"""
import math
import os
import random

from .common import (ASSETS, BONE, BRIGHT, BRONZE, CLAY, FIRE, INK, IRON, OAK, ROCK, SOOT, TALLOW, VERD, Canvas, Noise,
                     clamp, fractal, mix, pick, ramp, rgb, save, voronoi, write_json)
from . import fixtures
from .model import Model

PROPS = ("candles", "rope", "bell", "great_bell", "coffin", "mould", "crack", "handbells", "shards")
SCATTER = ("coffin", "handbells", "shards")
WET = ramp("#0c1a1c", "#14292b", "#1f3d3e", "#2f5a58", "#5b8f8a", "#a9d0c6")


# ---------------------------------------------------------------- textures

def bronze():
    """Cast plate: broad light from the top left, one bevel, faint pour lines."""
    n = fractal("bronze", 16, (8, 4), (2, 1))
    c = Canvas(16).each(lambda x, y: pick(BRONZE[2:7], .60 - (x + y - 15) / 60.0 + (n(x, y) - .5) * .3))
    c.frame(0, 0, 15, 15, BRONZE[6], BRONZE[1]).frame(1, 1, 14, 14, BRONZE[5], BRONZE[2])
    return c.set(15, 0, BRONZE[3]).set(0, 15, BRONZE[3])


def bronze_green():
    """The same plate after a few hundred wet years. Metal shows only where the edge still catches something."""
    n, m = fractal("bronze-g", 16, (8, 4, 2), (3, 2, 1)), Noise("bronze-g2", 16, 4)
    run = [0, 3, 1, 0, 5, 2, 0, 0, 4, 1, 0, 6, 2, 0, 1, 0]

    def f(x, y):
        v = .52 - (x + y - 15) / 70.0 + (n(x, y) - .5) * .8 + (.14 if y < run[x] + 2 else 0)
        return pick(BRONZE[1:5], v) if m(x, y) > .80 else pick(VERD[1:6], v)
    c = Canvas(16).each(f).frame(0, 0, 15, 15, VERD[5], VERD[0]).frame(1, 1, 14, 14, VERD[4], VERD[1])
    for x, y in ((0, 0), (1, 0), (2, 0), (0, 1), (7, 0), (8, 0), (0, 9), (0, 10)):
        c.set(x, y, BRONZE[6 if y == 0 else 5])
    return c.set(15, 0, VERD[2]).set(0, 15, VERD[2])


def bronze_band():
    """Cable course: moulding wires above and below a rope cast in the metal, green where the strands sink. Tiles sideways."""
    c = Canvas(16)
    rows = [INK, BRONZE[6], BRONZE[4], BRONZE[2], VERD[1], VERD[2], VERD[2], VERD[2], VERD[2], VERD[2], VERD[2], VERD[1], BRONZE[6], BRONZE[4], BRONZE[2], INK]
    for y, col in enumerate(rows):
        c.rect(0, y, 15, y, col)
    for y in range(5, 11):
        for x in range(16):
            # Strands lean one block in eight, so the twist carries on across the seam.
            k = (x + y) % 8
            if k < 5 and not (y in (5, 10) and k in (0, 4)):
                c.set(x, y, BRONZE[(6, 5, 5, 4, 3)[k] - (1 if y > 8 else 0)])
    return c


BELL_ROWS = [BRONZE[6], BRONZE[5], VERD[3], BRONZE[6], VERD[2], VERD[1], VERD[2], BRONZE[6], VERD[3], BRONZE[5], BRONZE[4], BRONZE[4],
             BRONZE[6], VERD[2], BRONZE[6], BRONZE[3]]


def bell(rows=BELL_ROWS, letters=True, crack=False):
    """Unrolled bell, read top to bottom: shoulder, wire, inscription, wire, waist, wire, recess, lip."""
    n = fractal("bell-tex", 16, (4, 2), (2, 1))
    c = Canvas(16)

    def f(x, y):
        base = rgb(rows[y])
        v = n(x, y)
        if y in (8, 9, 10, 11) and v > .62 and rows is BELL_ROWS:
            return VERD[3 if v < .72 else 4]
        return mix(base, "#000000", .16) if v < .34 else base
    c.each(f)
    if letters:
        for x in range(16):
            if x % 5 in (0, 2, 3) and not (x % 5 == 2 and x % 2):
                c.set(x, 5, rows[3])
                if x % 5 != 3:
                    c.set(x, 4, rows[3]), c.set(x, 6, rows[1])
    if crack:
        # A struck bell splits from the lip upwards; the break is dark with one pale fresh edge.
        for y, x in ((15, 8), (14, 8), (13, 7), (12, 7), (11, 8), (10, 8), (9, 9), (8, 8), (7, 8), (6, 7), (5, 7)):
            c.set(x, y, INK).set(x + 1, y, BRIGHT[6])
            if y > 10:
                c.set(x - 1, y, INK)
    return c


BRIGHT_ROWS = [BRIGHT[5], BRIGHT[4], BRIGHT[3], BRIGHT[6], BRIGHT[2], BRIGHT[1], BRIGHT[2], BRIGHT[6], BRIGHT[3], BRIGHT[5], BRIGHT[4],
               BRIGHT[4], BRIGHT[6], BRIGHT[2], BRIGHT[6], BRIGHT[3]]


def bell_ledge():
    """Tops of the steps in a bell model. Darker than the sides, so sunlit steps do not turn it into a beehive."""
    n = Noise("ledge", 16, 4)
    return Canvas(16).each(lambda x, y: BRONZE[4] if n(x, y) > .3 else BRONZE[3])


def bell_mouth():
    """Looking up into a bell: worn lip, then nothing."""
    def f(x, y):
        d = math.hypot(x - 7.5, y - 7.5)
        return BRONZE[1] if d > 8.2 else BRONZE[6] if d > 7 else BRONZE[3] if d > 6 else VERD[0] if d > 4.8 else SOOT if d > 3 else INK
    return Canvas(16).each(f)


def bronze_break():
    """The inside of the metal where it snapped: bright, coarse, never seen the weather."""
    n, r = Noise("break", 16, 2), random.Random("riftfall-break")
    return Canvas(16).each(lambda x, y: BRIGHT[6] if r.random() < .06 else BRIGHT[5 if n(x, y) > .62 else 4 if n(x, y) > .25 else 3])


def oak(level=0):
    """Upright grain. One wide plank with a split and a knot."""
    n, m = Noise("oak", 16, 4), Noise("oak-f", 16, 2)

    def f(x, y):
        v = n(x * 3, y // 2) * .6 + m(x * 5, y // 3) * .4
        t = 3 + level + (1 if v > .66 else -1 if v < .36 else 0)
        if x in (0, 8):
            t = 4 + level
        if x in (7, 15):
            t = 1
        return OAK[int(clamp(t, 0, 5))]
    c = Canvas(16).each(f)
    for x, y in ((3, 5), (12, 11)):
        c.art(x - 1, y - 2, [".1.", "101", "1.1", "101", ".1."], {"0": OAK[0], "1": OAK[1 + max(0, level)]})
    return c


def oak_beam():
    """The same oak lying down."""
    src = oak()
    c = Canvas(16)
    for (x, y), v in src.px.items():
        c.px[(y, x)] = v
    return c


def iron():
    """Wrought iron: hammer flats, a lit top edge, a little rust."""
    v = voronoi("iron", 16, 9)
    flat = mix(IRON[3], IRON[4], .5)
    c = Canvas(16).each(lambda x, y: mix(IRON[2], IRON[3], .5) if v(x, y)[1] < .9 else flat if v(x, y)[0] % 3 == 0 else IRON[3])
    c.rect(0, 0, 15, 0, IRON[5]).rect(0, 15, 15, 15, IRON[1])
    for x, y in ((3, 9), (4, 9), (11, 4), (12, 13)):
        c.set(x, y, "#4d3524")
    return c


def ashlar(seed="ashlar", course=True):
    """Dressed stone with tooling marks, one bed joint, and moss in the joint."""
    n, m = fractal(seed, 16, (8, 2), (2, 1)), Noise(seed + "m", 16, 4)

    def f(x, y):
        v = .56 + (n(x, y) - .5) * .8
        if course and (y in (7, 15) or y < 7 and x == 10 or 7 < y < 15 and x == 3):
            return VERD[1] if m(x, y) > .62 else ROCK[1]
        if course and (y in (0, 8) or y < 7 and x == 11 or 7 < y < 15 and x == 4):
            v += .22
        return pick(ROCK[2:7], v)
    return Canvas(16).each(f)


def ashlar_top():
    n = fractal("ashlar-top", 16, (8, 2), (2, 1))
    c = Canvas(16).each(lambda x, y: pick(ROCK[3:7], .5 + (n(x, y) - .5) * .8))
    return c.frame(0, 0, 15, 15, ROCK[6], ROCK[2])


def carved():
    """Font bowl: a worn arcade of round arches between two rolls. Four bays, so it repeats round the bowl."""
    c = ashlar("carved", False)
    c.rect(0, 0, 15, 0, ROCK[6]).rect(0, 1, 15, 1, ROCK[5]).rect(0, 2, 15, 2, ROCK[1])
    c.rect(0, 13, 15, 13, ROCK[6]).rect(0, 14, 15, 14, ROCK[4]).rect(0, 15, 15, 15, ROCK[1])
    for x0 in (0, 8):
        c.art(x0, 3, ["66666666", "6..11..6", "6.1221.6", "61222216", "61222216", "61222216", "61222216", "61222216", "61222216", "65555556"],
              {"1": ROCK[1], "2": ROCK[2], "5": ROCK[5], "6": ROCK[6]})
    for x, y in ((1, 12), (2, 12), (2, 11), (9, 12), (13, 12), (14, 12), (14, 11), (5, 2), (6, 2), (11, 2)):
        c.set(x, y, VERD[3])
    return c


def water():
    """Still water: one ring, one glint."""
    def f(x, y):
        d = math.hypot(x - 8.2, y - 7.4)
        if 3.6 < d < 4.5:
            return WET[4] if x + y < 15 else WET[3]
        return WET[1] if d > 6.4 else WET[2] if (x * 3 + y * 5) % 13 else WET[3]
    c = Canvas(16).each(f)
    return c.set(5, 4, WET[5]).set(6, 4, WET[5]).set(5, 5, WET[4])


def coals():
    n, v = fractal("coals", 16, (4, 2), (1, 2)), voronoi("coals", 16, 15)

    def f(x, y):
        i, e = v(x, y)
        if e < .9:
            return FIRE[4] if n(x, y) < .55 else FIRE[5]
        return pick(ramp("#17110f", "#2a1a15", "#3f1d13"), n(x + 5, y)) if i % 3 else FIRE[2 if n(x, y) < .5 else 1]
    return Canvas(16).each(f)


def molten():
    """Bronze at pouring heat: a skin with bright splits."""
    n = fractal("molten", 16, (8, 4), (2, 1))

    def f(x, y):
        e = abs(n(x, y) - .5)
        return FIRE[6] if e < .035 else FIRE[5] if e < .12 else FIRE[4] if e < .20 else FIRE[3]
    return Canvas(16).each(f)


def brick():
    n = Noise("brick", 16, 2)

    def f(x, y):
        row = y // 4
        px = (x + (4 if row % 2 else 0)) % 8
        if y % 4 == 3 or px == 7:
            return ramp("#15100e", "#1d1613")[n(x, y) > .5]
        t = 2 + (row * 5 + (x + (4 if row % 2 else 0)) // 8 * 3) % 3 - 1
        if y % 4 == 0:
            t += 1
        c = CLAY[int(clamp(t, 0, 4))]
        return mix(c, SOOT, .45 if y < 4 else .15 if n(x, y) > .7 else 0)
    return Canvas(16).each(f)


def mould():
    """Loam mould: clay with chopped straw, bound in iron hoops, one of them slipping."""
    n = fractal("mould", 16, (8, 4, 2), (2, 2, 1))
    c = Canvas(16).each(lambda x, y: pick(CLAY[1:5], .50 + (n(x, y) - .5) * .9 - (y - 8) * .012))
    for x, y, d in ((2, 1, 1), (9, 2, -1), (13, 5, 1), (4, 7, -1), (10, 9, 1), (1, 10, 1), (6, 13, -1), (12, 14, 1)):
        for i in range(3):
            c.set((x + i) % 16, y + (i * d + 1) // 2, "#b99a62" if i < 2 else "#8e7346")
    for y in (4, 11):
        c.rect(0, y - 1, 15, y - 1, CLAY[0]).rect(0, y, 15, y, IRON[5]).rect(0, y + 1, 15, y + 1, IRON[2])
        for x in (3, 11):
            c.set(x, y, IRON[6]).set(x + 1, y, IRON[1]).set(x, y + 1, IRON[3])
    for x, y in ((7, 6), (8, 7), (8, 8), (7, 9)):
        c.set(x, y, CLAY[0])
    return c


def mould_top():
    """The pouring gate, still hot at the bottom."""
    n = Noise("mould-top", 16, 4)

    def f(x, y):
        d = math.hypot(x - 7.5, y - 7.5)
        if d < 1.6:
            return FIRE[4]
        if d < 2.7:
            return FIRE[2]
        if d < 3.8:
            return CLAY[0] if x + y < 15 else CLAY[1]
        return CLAY[5] if d < 4.8 else pick(CLAY[1:5], .35 + n(x, y) * .6)
    return Canvas(16).each(f)


def crucible():
    """Fired clay, glazed black where the metal has run."""
    n = fractal("crucible", 16, (4, 2), (2, 1))
    c = Canvas(16).each(lambda x, y: pick([SOOT, CLAY[0], CLAY[1], CLAY[2], CLAY[3]], .30 + y * .035 + (n(x, y) - .5) * .5))
    c.rect(0, 0, 15, 0, CLAY[4]).rect(0, 1, 15, 1, CLAY[2])
    for x, d in ((2, 7), (3, 4), (9, 9), (10, 5), (14, 3)):
        for y in range(d):
            c.set(x, y, FIRE[5] if y < 2 else FIRE[3] if y < d - 1 else FIRE[2])
    return c


def candles():
    """Atlas for three candles: left half tallow with runs, right half flame, wick and the pool they stand in."""
    c = Canvas(16).rect(0, 0, 15, 15, BONE[4])
    for x in range(8):
        for y in range(16):
            v = {0: 5, 3: 3, 4: 5, 7: 3}.get(x, 4)
            c.set(x, y, BONE[max(1, v - (1 if y > 10 else 0) - (1 if y > 14 else 0))])
    for x, d in ((1, 5), (2, 3), (5, 7), (6, 4)):
        c.set(x, d, BONE[5]).set(x, d + 1, BONE[2])
    c.rect(0, 0, 7, 0, FIRE[5]).rect(0, 1, 7, 1, mix(BONE[5], FIRE[5], .4))
    c.rect(8, 0, 11, 7, FIRE[4]).rect(8, 4, 11, 5, FIRE[5]).rect(8, 6, 11, 7, FIRE[6]).rect(12, 0, 15, 7, "#1a1410")
    n = Noise("pool", 16, 4)
    for y in range(8, 16):
        for x in range(8, 16):
            c.set(x, y, BONE[3 if n(x, y) > .45 else 2])
    return c


def rope():
    """Three-strand bell rope. Repeats every four pixels, so lengths join without a seam."""
    hemp = ramp("#3a2e20", "#6b573c", "#978059", "#c4ab7c")
    return Canvas(16).each(lambda x, y: hemp[[3, 2, 2, 0][(x + y) % 4]] if x % 4 != 3 else hemp[[2, 1, 1, 0][(x + y) % 4]])


def chain():
    """One run of links along the middle rows, alternately face on and edge on. The gaps are clear, but keep a dark
    colour under the zero alpha so the chain still reads if it is ever drawn without cutout."""
    c = Canvas(16)
    for x0 in (0, 8):
        c.art(x0, 0, [".6555...", "65..53..", "5....366", "5....355", "43..32..", ".3222..."], {"6": IRON[6], "5": IRON[5], "4": IRON[4], "3": IRON[3], "2": IRON[2]})
    for y in range(16):
        for x in range(16):
            if (x, y) not in c.px:
                # The same run turned upright, for chains that hang.
                src = c.px.get((y, x)) if y < 16 and x < 6 and y >= 6 else None
                c.px[(x, y)] = src if src and src[3] else SOOT + (0,)
    up = Canvas(16)
    for x0 in (0, 8):
        up.art(x0, 0, [".6555...", "65..53..", "5....366", "5....355", "43..32..", ".3222..."], {"6": IRON[6], "5": IRON[5], "4": IRON[4], "3": IRON[3], "2": IRON[2]})
    for x in range(16):
        for y in range(6, 16):
            c.px[(x, y)] = SOOT + (0,)
    for (x, y), v in up.px.items():
        if x < 10:
            c.px[(y + 8, x + 6)] = v
    return c


def dark():
    return Canvas(16).rect(0, 0, 15, 15, "#030404")


def coffin_side():
    """Elm boards on edge, tarred at the joints."""
    n = Noise("coffin", 16, 4)
    c = Canvas(16).each(lambda x, y: OAK[0] if x % 8 == 7 else OAK[2 if n(x * 3, y // 3) > .55 else 1])
    return c.rect(0, 0, 15, 0, OAK[3]).rect(0, 15, 15, 15, OAK[0])


def coffin_top():
    """The lid: pale boards with a lit edge that follows the coffin's shape, and a name plate nobody filled in."""
    n = Noise("coffin-lid", 16, 4)

    def f(x, y):
        w = lid_half(16 - y - .5)
        d = w - abs(x - 7.5)
        if d < 1:
            return OAK[5] if x < 8 else OAK[2]
        if d < 2:
            return OAK[1]
        return OAK[2] if x == 8 else OAK[4 if n(x * 3, y // 3) > .5 else 3]
    c = Canvas(16).each(f)
    c.rect(5, 5, 10, 8, BRONZE[4]).frame(5, 5, 10, 8, BRONZE[6], BRONZE[1]).rect(7, 6, 9, 6, BRONZE[2])
    for x, y in ((4, 3), (11, 3), (4, 12), (11, 12), (3, 7), (12, 7)):
        c.set(x, y, IRON[6]).set(x, y + 1, OAK[1])
    return c


def lid_half(h):
    """Half width of a coffin at height h of 16: narrow foot, shoulders three quarters up, narrow head."""
    return 3.4 + (6.2 - 3.4) * h / 11.5 if h < 11.5 else 6.2 - (6.2 - 4) * (h - 11.5) / 4.5


CRACKS = (
    # Each break is (points, width at the thick end). They leave the tile thin, at the middle of an edge.
    ([[(7, 0), (9, 5), (6, 9), (8, 15)], [(6, 9), (0, 13)]], ((8, 6, 6), (6, 10, 5), (7, 12, 4))),
    ([[(0, 7), (6, 10), (9, 6), (15, 8)], [(9, 6), (11, 0)]], ((6, 9, 5), (10, 7, 6))),
    ([[(8, 0), (6, 6), (10, 10), (15, 8)], [(6, 6), (1, 9)], [(10, 10), (9, 15)]], ((7, 7, 6), (9, 10, 5), (4, 8, 4))),
)


def crack(which):
    """The floor where the bell hit: a few straight, hard breaks, widest near the middle, with filings in them."""
    runs, filings = CRACKS[which]
    c = Canvas(16)
    for k, run in enumerate(runs):
        for (x0, y0), (x1, y1) in zip(run, run[1:]):
            n = max(abs(x1 - x0), abs(y1 - y0))
            steep = abs(y1 - y0) >= abs(x1 - x0)
            for i in range(n + 1):
                x, y = int(round(x0 + (x1 - x0) * i / float(n))), int(round(y0 + (y1 - y0) * i / float(n)))
                c.set(x, y, INK)
                near = max(abs(x - 7.5), abs(y - 7.5))
                if k == 0 and near < 5:
                    c.set(x + steep, y + (not steep), INK)
                if k == 0 and near < 2:
                    c.set(x - steep, y - (not steep), INK)
    # The lower right lip of a break catches the light.
    for x, y in sorted(c.px):
        if (x + 1, y) not in c.px and (x + 1, y + 1) not in c.px and max(abs(x - 7), abs(y - 7)) < 6:
            c.set(x + 1, y, "#59635c", 255)
    for x, y, t in filings:
        c.set(x, y, BRONZE[min(6, t + 1)])
    return c


TEXTURES = {
    "bronze": bronze, "bronze_green": bronze_green, "bronze_band": bronze_band, "bronze_break": bronze_break, "bell": bell,
    "bell_bright": lambda: bell(BRIGHT_ROWS), "bell_mouth": bell_mouth, "bell_ledge": bell_ledge, "oak": oak, "oak_beam": oak_beam,
    "iron": iron, "ashlar": ashlar, "ashlar_top": ashlar_top, "carved": carved, "water": water, "coals": coals, "molten": molten,
    "brick": brick, "mould": mould, "mould_top": mould_top, "crucible": crucible, "candles": candles, "rope": rope, "chain": chain,
    "dark": dark, "coffin_side": coffin_side, "coffin_top": coffin_top, "crack": lambda: crack(0), "crack_1": lambda: crack(1),
    "crack_2": lambda: crack(2),
}


# ---------------------------------------------------------------- models

def _bell(m, top, k, tex="bell", front=None, crown=True, cx=8, cz=8, clap=True):
    """A hanging bell, `k` units of model per design unit; the design is 13 tall with a 7 lip. Rows follow the texture."""
    y = lambda d: top - d * k
    if crown:
        m.box((cx - 1.9 * k, y(2.4), cz - .55 * k), (cx + 1.9 * k, y(0), cz + .55 * k), "bronze")
        m.box((cx - .55 * k, y(2.41), cz - 1.9 * k), (cx + .55 * k, y(.3), cz + 1.9 * k), "bronze")
    rings = [(2.4, 3.2, 3.0, (0, 1)), (3.2, 4.2, 4.0, (1, 3)), (4.2, 7.2, 4.5, (3, 8)), (7.2, 9.6, 4.9, (8, 12)), (9.6, 11.2, 5.8, (12, 14)), (11.2, 12.6, 7.0, (14, 16))]
    for i, (a, b, r, v) in enumerate(rings):
        m.octagon(y(b), y(a), r * k, tex, v, cap="ledge" if "ledge" in m.tex else tex, floor="mouth" if i == 5 else None, cx=cx, cz=cz, front=front)
    if "mouth" in m.tex:
        for e in m.elements[-4:]:
            f = e["faces"].get("down")
            if f:
                r, t = 8, 8 * .41421356
                wide = "west" in e["faces"]
                f["uv"] = [0, round(8 - t, 3), 16, round(8 + t, 3)] if wide else [round(8 - t, 3), 0, round(8 + t, 3), 16]
    if clap:
        m.box((cx - 1.3 * k, y(14), cz - 1.3 * k), (cx + 1.3 * k, y(12), cz + 1.3 * k), "iron")
    return m


def prop_candles():
    m = Model("candles", c="candles", bronze="bronze")
    m.box((3, 0, 3.4), (13, .4, 12.4), "c", uv={"up": [8, 8, 16, 16], "north": [8, 8, 16, 9], "south": [8, 8, 16, 9], "west": [8, 8, 16, 9], "east": [8, 8, 16, 9], "down": [8, 8, 16, 16]})
    for i, (x, z, h) in enumerate(((4.2, 7.4, 5), (7.4, 4.6, 8), (9, 8.6, 3.2))):
        u = (i % 2) * 4
        s = 3 if i != 1 else 2.6
        uv = {f: [u, 0, u + 4, h * 1.4] for f in ("north", "south", "west", "east")}
        uv["up"] = [1, 5, 3, 7]
        m.box((x, .4, z), (x + s, h, z + s), "c", uv=uv)
        m.box((x - .4, .4, z + .8), (x + .1, h * .55, z + 1.6), "c", uv={f: [0, 1, 1, 4] for f in ("north", "south", "west", "east", "up")})
        cx, cz = x + s / 2, z + s / 2
        m.box((cx - .2, h, cz - .2), (cx + .2, h + .8, cz + .2), "c", uv={f: [12, 0, 13, 2] for f in ("north", "south", "west", "east")})
        for w, a, b, v in ((.65, .6, 1.8, (4, 8)), (.4, 1.8, 3, (0, 4))):
            uv = {f: [8, v[0], 10, v[1]] for f in ("north", "south", "west", "east")}
            uv["up"] = [8, v[0], 9, v[0] + 1]
            m.box((cx - w, h + a, cz - w), (cx + w, h + b, cz + w), "c", ("y", 45, (cx, h, cz)), uv, only=("up", "north", "south", "west", "east"), shade=False)
    return m


def prop_rope():
    m = Model("rope", r="rope")
    m.box((7, 0, 7), (9, 16, 9), "r", only=("north", "south", "west", "east"), uv={f: [0, 0, 4, 16] for f in ("north", "south", "west", "east")})
    return m.box((7.15, 0, 7.15), (8.85, 16, 8.85), "r", ("y", 45, (8, 8, 8)), {f: [4, 0, 8, 16] for f in ("north", "south", "west", "east")}, only=("north", "south", "west", "east"))


def prop_bell():
    m = Model("bell", bell="bell", bronze="bronze", mouth="bell_mouth", iron="iron", ledge="bell_ledge")
    return _bell(m, 16, 1.0)


def prop_great_bell():
    """Three blocks tall and three wide at the lip. Open underneath: walk in and look up."""
    m = Model("bronze_green", bronze="bronze", green="bronze_green", band="bronze_band", bell="bell", iron="iron", dark="dark", brk="bronze_break", beam="oak_beam")
    # Canons.
    m.box((2, 26, 6), (14, 32, 10), "bronze", uv={"north": [2, 4, 14, 10], "south": [2, 4, 14, 10]}).box((6, 26.02, 1), (10, 31, 15), "green")
    m.octagon(24, 26.2, 7.5, "bronze", (4, 7), cap="bronze").octagon(21, 24, 13, "green", (2, 6), cap="green", capr=13).octagon(18, 21, 15.5, "bronze", (0, 4), cap="bronze", capr=15.5)
    m.octagon(17, 18, 16.5, "bronze", (0, 2), cap="bronze", floor="bronze", capr=16.5)
    # Inscription, one letter to every four units, all the way round.
    m.octagon(9, 17, 16, "band", (0, 16), floor="dark", capr=16, full=True)
    m.tube(8, 9.2, 16.7, 2, "bronze", "dark", (0, 2), top="bronze", bottom="bronze")
    m.tube(0, 8, 16.2, 2, "green", "dark", (2, 10)).tube(-5, 0, 17, 2.4, "green", "dark", (6, 12), top="green", bottom="green")
    m.tube(-6, -4.8, 18.4, 3, "bronze", "dark", (0, 2), top="bronze", bottom="bronze").tube(-10, -6, 19.4, 3, "green", "dark", (4, 9), top="green")
    m.tube(-13.4, -10, 21.4, 3.4, "bronze", "dark", (3, 7), top="bronze", bottom="bronze").tube(-16, -13.4, 23.6, 4, "bronze", "bronze", (0, 3), top="bronze", bottom="bronze")
    # Tongue.
    m.box((7, -10, 7), (9, 9, 9), "iron")
    return m.octagon(-15, -9, 3.6, "iron", (2, 8), cap="iron", floor="iron")


def prop_coffin():
    """On its foot, leaning back. Every board shares one tilt."""
    m = Model("coffin_side", side="coffin_side", lid="coffin_top")
    tilt = ("x", -22.5, (8, 0, 11))
    n = 11
    for i in range(n):
        y0, y1 = i * 16.6 / n, (i + 1) * 16.6 / n
        v0, v1 = 16 - (i + 1) * 16.0 / n, 16 - i * 16.0 / n
        w = lid_half((y0 + y1) / 2 * 16 / 16.6)
        ends = ("up",) if i >= n * .7 else ("down",)
        m.box((8 - w + .5, y0, 6.8), (8 + w - .5, y1, 11), "side", tilt, {"south": [8 - w, v0, 8 + w, v1]}, only=("south", "west", "east") + ends)
        m.box((8 - w, y0, 5.6), (8 + w, y1, 6.8), {"north": "lid", "*": "side", "side": "side"}, tilt, {"north": [8 - w, v0, 8 + w, v1]})
    return m


def prop_mould():
    m = Model("mould", clay="mould", gate="mould_top", iron="iron", ash="ashlar_top")
    m.octagon(0, 1.6, 7, "clay", (13, 16), cap="clay").octagon(1.6, 10.4, 6.4, "clay", (1, 13), cap="clay").octagon(10.4, 12.6, 5.2, "clay", (6, 9), cap="clay")
    m.octagon(12.6, 14.4, 3.6, "clay", (6, 8), cap="clay")
    m.octagon(14.4, 16, 2.6, "clay", (0, 2), cap="gate")
    for x in (2, 13):
        m.box((x, 5, 7), (x + 1, 7.6, 9), "iron")
    return m


def prop_crack(which=""):
    m = Model("crack", c="crack" + which)
    return m.box((0, .1, 0), (16, .1, 16), "c", uv={"up": [0, 0, 16, 16]}, only=("up",))


def _handbell(m, at, axis, k=1.0):
    """`axis` is where the handle points: "up", "x" or "z". Eight-sided, so one lying down still looks round."""
    c = list(at)
    i = {"x": 0, "up": 1, "z": 2}[axis]
    p, q = [j for j in range(3) if j != i]
    faces = {0: ("west", "east"), 1: ("down", "up"), 2: ("north", "south")}

    def drum(a, b, r, tex, end=None):
        t = r * .41421356
        for n in range(4):
            wide, thin = (p, q) if n % 2 == 0 else (q, p)
            lo, hi = [0.0] * 3, [0.0] * 3
            lo[i], hi[i] = c[i] + (a + n * .01) * k, c[i] + (b - n * .01) * k
            lo[wide], hi[wide], lo[thin], hi[thin] = c[wide] - r * k, c[wide] + r * k, c[thin] - t * k, c[thin] + t * k
            name = {faces[wide][0]: tex, faces[wide][1]: tex, faces[i][1]: tex, faces[i][0]: end or tex}
            uv = {}
            if end:
                u, v = (8, 8 * .41421356)
                # Which way the slab lies across the mouth picture depends on the face it is seen through.
                flat = (wide == {0: 2, 1: 0, 2: 0}[i])
                uv[faces[i][0]] = [8 - u, 8 - v, 8 + u, 8 + v] if flat else [8 - v, 8 - u, 8 + v, 8 + u]
            m.box(lo, hi, name, ({0: "x", 1: "y", 2: "z"}[i], 45, c) if n > 1 else None, uv, only=tuple(name))
    drum(0, .9, 2.7, "bright", "mouth"), drum(.9, 1.8, 2.2, "green"), drum(1.8, 3.9, 1.7, "bronze"), drum(3.9, 4.5, 1.1, "green")
    drum(4.5, 5, .5, "bronze"), drum(5, 7.2, .8, "oak")


def prop_handbells():
    m = Model("bell", green="bronze_green", bronze="bronze", oak="oak", mouth="bell_mouth", bright="bronze_break")
    _handbell(m, (4.4, 0, 4.6), "up")
    _handbell(m, (7.6, 2.72, 11.8), "x")
    _handbell(m, (12, 2.3, 1.6), "z", .84)
    return m


def prop_shards():
    """Pieces of wall, not flat plates: each is three staves stepped into a curve, with the snapped edge left bright."""
    m = Model("bronze_green", green="bronze_green", band="bronze_band", bronze="bronze", brk="bronze_break", dark="bell_mouth")

    def shard(cx, cz, rot, staves, outer, face, thick, bow, v0):
        mid = (len(staves) - 1) / 2.0
        for i, (x, w, h) in enumerate(staves):
            z = cz + (abs(i - mid) / mid) ** 2 * bow * (1 if face == "north" else -1)
            back = "south" if face == "north" else "north"
            u = min(16 - w, max(0, 8 + (x if face == "south" else -x - w)))
            m.box((cx + x, -1.5, z), (cx + x + w, h, z + thick), {face: outer, back: "bronze", "west": "brk", "east": "brk", "up": "brk"}, rot,
                  {face: [u, v0, u + w, min(16, v0 + h + 1.5)]}, only=("north", "south", "west", "east", "up"))
    shard(7, 9.6, ("x", 22.5, (7, 0, 9.6)), ((-5.6, 1.6, 7.4), (-4, 2.2, 11.6), (-1.8, 2.2, 14.6), (.4, 2.2, 13.8), (2.6, 2.2, 12.2), (4.8, 1.6, 8.6)), "band", "south", 1.6, 2.2, 1)
    shard(10.4, 4.4, ("z", -22.5, (10, 0, 4)), ((-3, 1.6, 6.6), (-1.4, 2, 9.4), (.6, 2, 8.6), (2.6, 1.4, 4.8)), "green", "north", 1.6, 1.3, 2)
    shard(12.6, 12.8, ("y", 45, (12.6, 0, 12.8)), ((-2, 1.4, 2.2), (-.6, 1.6, 4.4), (1, 1.2, 3)), "green", "south", 1.3, .7, 6)
    return m


HELD = {"rotation": [10, -45, 170], "translation": [0, 1.5, -2.75], "scale": [.375, .375, .375]}
SMALL = {"great_bell": .125}


def write():
    for name, fn in TEXTURES.items():
        c = fn()
        save(c.image() if name == "chain" or name.startswith("crack") else c.tile(), "blocks", name + ".png")

    def item(name, scale=.375, gui=None):
        d = {"thirdperson": dict(HELD, scale=[scale] * 3)}
        if gui:
            d["gui"] = gui
            d["firstperson"] = {"scale": gui["scale"]}
        parent = "riftfall:block/" + ("swing_" + name[10:] if name in ("rift_prop_rope", "rift_prop_bell") else name)
        write_json({"parent": parent, "display": d}, ASSETS, "models", "item", {"rift_" + n: "rift_block_" + n for n in fixtures.NAMES}.get(name, name) + ".json")

    fixtures.write()
    for n in fixtures.NAMES:
        item("rift_" + n)
    for n in PROPS:
        moves = n in ("rope", "bell")
        write_json(globals()["prop_" + n]().json(), ASSETS, "models", "block", "swing_%s.json" % n if moves else "rift_prop_%s.json" % n)
        if moves:
            # The client draws these as it swings them, so the block itself is empty.
            write_json(Model(n, **{n: n}).box((8, 8, 8), (8.01, 8, 8.01), n, only=("up",)).json(), ASSETS, "models", "block", "rift_prop_%s.json" % n)
        item("rift_prop_" + n, .375 if n != "great_bell" else .125, {"scale": [.34, .34, .34]} if n == "great_bell" else None)

    for w in ("_1", "_2"):
        write_json(prop_crack(w).json(), ASSETS, "models", "block", "rift_prop_crack%s.json" % w)

    def variants(names, prefix):
        out = {}
        for n in names:
            model = "riftfall:" + prefix + n
            if n == "crack":
                out["type=" + n] = [dict({"model": model + w}, **({"y": y} if y else {})) for w in ("", "_1", "_2") for y in (0, 90, 180, 270)]
                continue
            out["type=" + n] = [dict({"model": model}, **({"y": y} if y else {})) for y in (0, 90, 180, 270)] if n in SCATTER else {"model": model}
        return {"variants": out}
    write_json(variants(fixtures.NAMES, "rift_"), ASSETS, "blockstates", "rift_block.json")
    write_json(variants(PROPS, "rift_prop_"), ASSETS, "blockstates", "rift_prop.json")
