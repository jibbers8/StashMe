"""The eight things in a room that you can use. Each began as a public service, and each has the colour its room has on the map.

What stands still is a block model. What moves (heads, jaws, cuttings, a locker door) is a `part_` model, which client/Keeper turns
about its joint. A sheet with frames is a strip with an .mcmeta beside it: sap goes round about every five seconds.
"""
import math
import random

from .common import ASSETS, INK, Canvas, Noise, clamp, fractal, mix, pick, ramp, rgb, save, voronoi, write_json
from .model import Model

NAMES = ("altar", "shrine", "shop", "font", "mystery", "forge", "portal", "cache")

CONCRETE = ramp("#1b1d1a", "#30332d", "#4b4f46", "#696d60", "#888b7a", "#a7a893", "#c6c5ad")
ROOT = ramp("#17110d", "#2b1e16", "#443022", "#614530", "#80603f", "#a07d54", "#c09c6e")
COPPER = ramp("#24140c", "#4c2a18", "#7a4626", "#a8683a", "#d09458", "#f0c48a")
VERDIGRIS = ramp("#12322c", "#22584c", "#3d8271", "#6aac96")
STEEL = ramp("#141819", "#252b2d", "#3b4446", "#566164", "#788487", "#a0abab", "#cbd2ce")
GREEN = ramp("#14200f", "#253a1a", "#3d5a2a", "#5a7d3c", "#8fb26a", "#b9d391", "#dcecba")
SKYBLUE = ramp("#1b333b", "#34565f", "#5a8894", "#83b2be", "#aad3dc", "#cfeaee", "#f0fafa")
LILAC = ramp("#1d1828", "#332b46", "#4d4268", "#6d608c", "#9282b0", "#b7a6c9", "#dfd4ea")
OCHRE = ramp("#22140a", "#432813", "#6b4420", "#94622f", "#c4935a", "#deb680", "#f4dcb0")
CREAM = ramp("#2f2410", "#5e4a24", "#94783f", "#c4a35c", "#e6c680", "#f6dfa6", "#fdf2d0")
TEAL = ramp("#0d2420", "#1a4238", "#2f6654", "#508c76", "#8fc2ae", "#bfe2d3", "#ecfaf3")
LEAFY = ramp("#12221a", "#1b3826", "#285230", "#3b6e3a", "#588f45", "#7fb052", "#b0cc68")
FLESH = ramp("#26090d", "#4c1519", "#7e2626", "#b04038", "#d46a56", "#efa184")
PINK = ramp("#4a1834", "#8a3460", "#cc5f90", "#ee8bb0", "#ffd0e0")
SAP = ramp("#4a0f12", "#8a1e20", "#d03a3a", "#ff8a68")
NAVY = ramp("#0d1420", "#182338", "#263550", "#384a6a", "#536888")
WATER = ramp("#16404c", "#2a6a7a", "#4f9fb0", "#8fd0e0", "#d2f2f6", "#ffffff")
LOAM = ramp("#120e0a", "#221a13", "#362a1e", "#4d3d2b", "#665239")
TOOTH = ramp("#6b6048", "#a89b78", "#d8cda6", "#f5efd2")


# ---------------------------------------------------------------- surfaces

def concrete(moss=.3):
    """Poured, cracked, and greener lower down."""
    n, m, v = fractal("svc-con", 16, (8, 4, 2), (2, 2, 1)), fractal("svc-conm", 16, (8, 4), (2, 1)), voronoi("svc-con", 16, 5)

    def f(x, y):
        if v(x, y)[1] < .7:
            return LEAFY[2] if m(x, y) > .5 else CONCRETE[1]
        if m(x, y) > 1 - moss * y / 11.0:
            return pick(LEAFY[1:6], .3 + (n(x * 3, y * 3) - .5) * .9 + (.2 if m(x, y - 1) <= 1 - moss * y / 11.0 else 0))
        return pick(CONCRETE[2:7], .55 + (n(x, y) - .5) * .9 - y * .012)
    return Canvas(16).each(f)


def soil():
    n, r = Noise("svc-soil", 16, 2), random.Random("riftfall-svc-soil")
    c = Canvas(16).each(lambda x, y: pick(LOAM, .2 + n(x, y) * .7))
    for _ in range(9):
        c.set(r.randrange(16), r.randrange(16), LEAFY[r.choice((4, 5, 6))])
    return c


def enamel(seed, r, chips=.2, rivets=True):
    """Municipal paint: a hard lit edge, and rust wherever something has knocked it."""
    n, k = fractal("svc-e" + seed, 16, (16, 4), (1, 1)), fractal("svc-k" + seed, 16, (4, 2), (2, 1))

    def f(x, y):
        if k(x, y) > 1 - chips * (.55 + y / 18.0):
            return COPPER[1] if k(x, y - 1) <= 1 - chips * (.55 + (y - 1) / 18.0) else COPPER[2 if (x + y) % 3 else 3]
        return pick(r[2:6], .56 + (n(x, y) - .5) * .55 - (x - 7) * .012 - (y - 7) * .018)
    c = Canvas(16).each(f).frame(0, 0, 15, 15, r[6], r[1])
    if rivets:
        for x, y in ((2, 2), (13, 2), (2, 13), (13, 13)):
            c.set(x, y, r[6]).set(x, y + 1, r[1])
    return c


def steel():
    n = fractal("svc-st", 16, (8, 2), (1, 1))
    c = Canvas(16).each(lambda x, y: pick(STEEL[2:6], .5 + (n(x, y * 4) - .5) * .7 - (x - 7) * .02))
    return c.rect(0, 0, 0, 15, STEEL[6]).rect(15, 0, 15, 15, STEEL[1]).rect(0, 0, 15, 0, STEEL[6])


def copper():
    n, m = fractal("svc-cu", 16, (8, 4), (2, 1)), fractal("svc-cug", 16, (8, 4), (1, 1))
    c = Canvas(16).each(lambda x, y: pick(VERDIGRIS, .2 + n(x, y) * .7) if m(x, y) > .56 else pick(COPPER[1:6], .5 + (n(x, y) - .5) * .9))
    return c.rect(0, 0, 15, 0, COPPER[5]).rect(0, 15, 15, 15, COPPER[0])


def frames_root():
    """Bark over a vein. The red spot is the pulse, on its way."""
    n = fractal("svc-root", 16, (2, 8), (2, 1))
    vein = [(7 + int(round(1.6 * math.sin(y * .7))), y) for y in range(16)] + [(x, 5 + x % 2) for x in range(9, 14)] + [(x, 11 - x % 2) for x in range(2, 6)]
    out = []
    for k in range(10):
        c = Canvas(16).each(lambda x, y: ROOT[1] if (x + int(2 * math.sin(y * .5))) % 5 == 0 else pick(ROOT[2:7], .5 + (n(x * 2, y) - .5) * .9))
        for x, y in vein:
            d = abs((y - k * 1.6 + 8) % 16 - 8)
            c.set(x, y, SAP[3] if d < 1 else SAP[2] if d < 2.4 else SAP[1] if d < 4 else SAP[0])
        out.append(c)
    return out


def frames_water():
    """Falling: runs that go down four pixels a frame and come round again."""
    out = []
    for k in range(4):
        out.append(Canvas(16).each(lambda x, y: WATER[5] if (y - k * 4 + x * 5) % 16 < 2 else WATER[4] if (y - k * 4 + x * 5) % 16 < 5 else WATER[3] if (x + y) % 5 else WATER[2]))
    return out


def frames_pool():
    """Rings going out from where the water lands."""
    out = []
    for k in range(6):
        def f(x, y):
            d = math.hypot(x - 7.5, y - 7.5)
            q = (d - k * .84) % 5.04
            return WATER[4] if q < .9 else WATER[3] if q < 1.8 else WATER[1] if d > 6.5 else WATER[2]
        out.append(Canvas(16).each(f))
    return out


def tag(rows, r, seed, plate=None):
    """Enamel with something stencilled on it."""
    c = enamel(seed, r, .12)
    if plate:
        c.rect(2, 2, 13, 13, plate).frame(2, 2, 13, 13, r[6], r[0])
    return c.art(3, 3, rows, {"#": r[0], "o": "#ffffff", "x": SAP[2]})


def seal():
    """The city's own mark: a leaf with a street plan for veins."""
    c = concrete(.1)
    c.rect(3, 2, 12, 12, COPPER[3]).frame(3, 2, 12, 12, COPPER[5], COPPER[1])
    return c.art(4, 3, ["...##...", "..#oo#..", ".#o#oo#.", ".#o#o##.", ".#oo#o#.", "..####..", "...#....", "...#...."], {"#": COPPER[0], "o": LEAFY[5]})


def sprig():
    """Cut-outs: top left a leaf, top right a petal, bottom left a frond, bottom right a red flower from the front."""
    c = Canvas(16)
    c.art(0, 0, ["..3445..", ".344556.", "34455566", "11111111", "33444555", ".334445.", "..3344..", "........"], {str(k): LEAFY[k] for k in range(1, 7)})
    c.art(8, 0, ["..344...", ".34444..", "3444443.", "34444443", "3444443.", ".34443..", "..333...", "........"], {"3": PINK[2], "4": PINK[3]})
    c.art(0, 8, ["5.4..5.4", ".5.4.5.4", ".55.45.4", "..5545.4", "...55554", "....5555", "11111111", "....4444"], {"1": LEAFY[2], "4": LEAFY[4], "5": LEAFY[5]})
    c.art(8, 8, ["..33.33.", ".3443443", ".3444443", "..34y43.", ".344y443", ".3443443", "..33.33.", "........"], {"3": SAP[1], "4": SAP[2], "y": "#ffd84a"})
    return c


def glass():
    """A jar: only its edges and one glint are there. What it holds is water, and roots looking for more."""
    c = Canvas(16)
    c.rect(0, 0, 15, 0, WATER[4]).rect(0, 0, 0, 15, WATER[3]).rect(5, 0, 5, 15, WATER[2]).rect(0, 15, 15, 15, WATER[2])
    for y in range(9, 15):
        for x in range(1, 5):
            c.set(x, y, TOOTH[2] if (x, y) in ((2, 9), (2, 10), (1, 11), (3, 11), (3, 12), (4, 13), (1, 13)) else WATER[2 if y > 9 else 4])
    return c.set(1, 2, WATER[5]).set(1, 3, WATER[5])


def frames_bud():
    """The Seedling's bud, side on. Now and then it checks whether anybody is there."""
    out = []
    for k in range(3):
        c = Canvas(16).each(lambda x, y: pick(LEAFY[2:7], .55 - (x % 8 - 3) * .06 - (y % 8 - 3) * .05))
        for x in (0, 7, 8, 15):
            c.rect(x, 0, x, 15, LEAFY[2])
        c.art(1, 1, [["......", ".####.", "#oooo#", "......", "......"], [".####.", "#oiio#", "#oiio#", ".####.", "......"], [".####.", "#oiio#", "#o##o#", "#oiio#", ".####."]][k],
              {"#": LEAFY[0], "o": TOOTH[3], "i": "#f0a030"})
        out.append(c)
    return out


# ---------------------------------------------------------------- faces

def frames_help():
    """The Help Point. Sixteen pixels of eye, in a hurry to be of use."""
    out = []
    for shut in (0, 2, 5, 7):
        def f(x, y):
            d, e = math.hypot(x - 7.5, y - 7.5), abs(y - 7.5)
            if d > 7.7:
                return LILAC[4 if x + y < 15 else 2]
            if d > 6.7:
                return LILAC[1]
            if e > 7 - shut:
                return LILAC[5 if y < 8 else 3] if e > 7.6 - shut else LILAC[0]
            if d < 1.8:
                return INK
            if d < 3.9:
                return pick(ramp("#c86a1c", "#f0a030", "#ffe08a"), .5 + math.cos(math.atan2(y - 7.5, x - 7.5) * 6) * .4)
            return TOOTH[2] if d > 5.7 else SAP[1] if (x * 5 + y * 3) % 17 == 0 else TOOTH[3]
        c = Canvas(16).each(f)
        out.append(c.set(5, 5, "#ffffff").set(6, 5, "#ffffff").set(5, 6, "#ffffff") if shut < 5 else c)
    return out


def frames_beacon():
    return [Canvas(16).each(lambda x, y, k=k: pick(LILAC[3:7], k + (.2 if x + y < 14 else 0))) for k in (.95, .7, .15, .1, .15, .7)]


def button():
    c = enamel("btn", LILAC, .1)
    c.rect(4, 3, 11, 10, STEEL[4]).frame(4, 3, 11, 10, STEEL[6], STEEL[1]).rect(5, 4, 10, 9, SAP[2]).frame(5, 4, 10, 9, SAP[3], SAP[0])
    return c.art(3, 12, ["#.#.#.#.##"], {"#": LILAC[0]})


def meter_face():
    """The Meter, twelve wide. The dial is an eye, the slot is a mouth, and it is owed."""
    c = enamel("mtr", GREEN, .1, False)

    def dial(x, y, old):
        dx, dy = x - 5.5, y - 4.5
        d = math.hypot(dx, dy)
        if d > 4.6:
            return None
        if d > 3.7:
            return STEEL[1]
        if d < 1.1:
            return INK
        return SAP[2] if dx > 0 and dy < 0 and abs(dx + dy) < 1.4 else "#ffd84a" if d < 2.3 else TOOTH[3]
    for (x, y), old in list(c.px.items()):
        v = dial(x, y, old)
        if v:
            c.set(x, y, v)
    c.rect(3, 10, 8, 10, INK).rect(3, 9, 8, 9, GREEN[6]).rect(3, 11, 8, 11, GREEN[1]).set(4, 10, TOOTH[3]).set(7, 10, TOOTH[3])
    return c


def jacket():
    """Council issue. The bands still shine; the cloth has gone to moss at the hem."""
    n = fractal("svc-jk", 16, (4, 2), (1, 1))
    c = Canvas(16).each(lambda x, y: LEAFY[3 if n(x, y) > .7 else 2] if y > 12 and n(x + 3, y) > .5 else pick(NAVY, .45 + (n(x, y) - .5) * .6))
    c.rect(0, 5, 15, 6, "#d8dccb").rect(0, 7, 15, 7, "#8c9184").rect(0, 11, 15, 11, "#d8dccb").rect(7, 0, 7, 15, NAVY[0]).rect(8, 0, 8, 15, NAVY[4])
    return c


def ticket():
    c = Canvas(16).each(lambda x, y: TOOTH[3] if y % 5 != 4 else TOOTH[1])
    for y in range(16):
        if y % 5 in (1, 2):
            c.rect(1, y, 5 if y % 2 else 3, y, "#77705c")
    return c.rect(0, 0, 0, 15, SAP[2])


def teeth():
    """Cut-out: a row across the top half pointing down, and one across the bottom half pointing up."""
    c = Canvas(16)
    for x0, h in ((0, 5), (4, 7), (8, 6), (12, 7)):
        for y in range(h):
            for x in range(4):
                if y < h - 2 or x in (1, 2):
                    if y < h - 1 or x == 1:
                        c.set(x0 + x, y, TOOTH[3 if x == 0 else 2 if x < 3 else 1]).set(x0 + x, 15 - y, TOOTH[3 if x == 0 else 2 if x < 3 else 1])
    return c


def gum():
    n = fractal("svc-gum", 16, (4, 2), (1, 1))
    return Canvas(16).each(lambda x, y: FLESH[0] if x in (0, 15) else pick(FLESH[1:5], .5 + (n(x, y) - .5) * .9 - (y - 7) * .02))


def tongue():
    n = Noise("svc-tng", 16, 2)
    return Canvas(16).each(lambda x, y: FLESH[2] if x in (7, 8) else FLESH[5] if n(x, y) > .8 else FLESH[4 if n(x, y) > .3 else 3])


def lamp():
    return Canvas(16).each(lambda x, y: "#fff6d0" if math.hypot(x % 8 - 3, y % 8 - 3) < 2.2 else "#ffd070" if math.hypot(x % 8 - 3.5, y % 8 - 3.5) < 3.8 else OCHRE[1])


def stairwell():
    """Looking down it, thirty-two pixels across: a square stair, a lamp on every flight, and then a throat."""
    def f(x, y):
        dx, dy = abs(x - 15.5), abs(y - 15.5)
        q = max(dx, dy)
        if math.hypot(dx, dy) < 4.6:
            return "#020303" if math.hypot(dx, dy) < 3.4 else FLESH[1]
        k = int((15.5 - q) / 2)
        if min(dx, dy) < .8 and k % 2 == 0:
            return pick(TEAL[3:7], .95 - k * .16)
        if q % 2 < 1:
            return mix("#040606", STEEL[1], .5 - k * .07)
        return mix(STEEL[4], FLESH[1], clamp(k * .2)) if k < 6 else FLESH[0]
    return Canvas(32).each(f)


def petal():
    """What closes over the stair when nobody is using it. Ribbed, and wet on the inside edge."""
    n = fractal("svc-pt", 16, (2, 8), (2, 1))

    def f(x, y):
        if abs(x - 7.5) > 7.9 - max(0, 6 - y) * .7:
            return None
        if x % 4 == 0:
            return TEAL[1]
        return FLESH[4] if y < 2 else FLESH[3] if y < 4 else pick(TEAL[1:5], .5 + (n(x, y) - .5) * .8)
    return Canvas(16).each(f)


def frames_arrow():
    """DOWN, in case there was any doubt."""
    out = []
    for dy in (0, 1, 2, 3):
        c = Canvas(16).each(lambda x, y: TEAL[2]).frame(0, 0, 15, 15, TEAL[5], TEAL[0]).frame(1, 1, 14, 14, TEAL[3], TEAL[1])
        c.rect(6, 2 + dy, 9, 6 + dy, "#ffffff")
        for j in range(5):
            c.rect(3 + j, 6 + dy + j, 12 - j, 6 + dy + j, "#ffffff")
        out.append(c)
    return out


def calyx():
    return Canvas(16).each(lambda x, y: LEAFY[2] if x % 5 == 0 else LEAFY[5] if x % 5 == 1 else LEAFY[3 + (y % 7 > 4)])


def lily():
    """The flower at the end of the fountain's neck."""
    n = fractal("svc-lily", 16, (2, 8), (1, 1))
    return Canvas(16).each(lambda x, y: PINK[1] if x % 6 == 0 else pick(PINK[1:5], .55 + (n(x, y) - .5) * .6 + (y % 8 - 3) * .05))


def locker(number, shut=True):
    """Nine wide and ten high. The rest of the sheet is the same paint."""
    c = enamel("lk%d" % number, CREAM, .14, False)
    c.frame(0, 0, 8, 9, CREAM[6], CREAM[1])
    for y in (2, 4):
        c.rect(4, y, 7, y, CREAM[0]).rect(4, y + 1, 7, y + 1, CREAM[6])
    c.rect(1, 1, 3, 3, STEEL[1]).set(2, 2, "#ffffff").set(1 + number % 3, 1 + number // 3, "#ffffff")
    return c.rect(1, 6, 2, 7, STEEL[5]).set(1, 7, INK)


def frames_inside():
    """What is in locker five."""
    out = []
    for k in range(3):
        c = Canvas(16).each(lambda x, y: "#0b0906" if (x + y) % 5 else "#15110b")
        for x in (2, 6):
            if k == 0:
                c.rect(x - 1, 4, x, 5, "#ffb23c").set(x, 4, INK).set(x, 5, INK)
            elif k == 1:
                c.rect(x - 1, 5, x, 5, "#a8641c")
        for x, y in ((0, 9), (1, 8), (1, 9), (3, 9), (4, 8), (4, 9), (6, 9), (7, 8), (7, 9), (8, 9), (0, 0), (8, 1), (8, 0)):
            c.set(x, y, LEAFY[4 if (x + y) % 2 else 3])
        out.append(c)
    return out


def case():
    """A suitcase, strapped."""
    c = Canvas(16).each(lambda x, y: SAP[1 if (x + y * 3) % 7 else 0]).frame(0, 0, 15, 15, SAP[2], "#2c0809")
    for x in (3, 11):
        c.rect(x, 0, x + 1, 15, OCHRE[4]).rect(x + 1, 0, x + 1, 15, OCHRE[2])
    return c.rect(6, 5, 9, 7, TOOTH[2])


STILL = {
    "svc_concrete": concrete, "svc_soil": soil, "svc_steel": steel, "svc_copper": copper, "svc_seal": seal, "svc_glass": glass, "svc_sprig": sprig,
    "svc_blue": lambda: enamel("blue", SKYBLUE, .16), "svc_green": lambda: enamel("green", GREEN, .2), "svc_lilac": lambda: enamel("lilac", LILAC, .16),
    "svc_ochre": lambda: enamel("ochre", OCHRE, .24), "svc_cream": lambda: enamel("cream", CREAM, .2), "svc_teal": lambda: enamel("teal", TEAL, .18),
    "svc_help_sign": lambda: tag(["..oooooo..", ".oo....oo.", ".oo....oo.", "......oo..", "....ooo...", "....oo....", "..........", "....oo....", "....oo....", ".........."], LILAC, "hs", LILAC[2]),
    "svc_button": button, "svc_meter": meter_face, "svc_jacket": jacket, "svc_ticket": ticket, "svc_teeth": teeth, "svc_gum": gum, "svc_tongue": tongue,
    "svc_lamp": lamp, "svc_lily": lily, "svc_calyx": calyx, "svc_stairwell": stairwell, "svc_petal": petal, "svc_case": case,
    "svc_growlamp": lambda: Canvas(16).each(lambda x, y: "#ffe8f4" if y % 5 in (1, 2) else PINK[3]),
}
STILL.update({"svc_locker_%d" % k: (lambda k=k: locker(k)) for k in range(1, 7)})
# name: (frames, ticks for each, blend, order)
MOVING = {
    "svc_root": (frames_root, 10, True, None),
    "svc_water": (frames_water, 2, False, None),
    "svc_pool": (frames_pool, 4, False, None),
    "svc_bud": (frames_bud, 3, False, [(0, 110), (1, 3), (2, 34), (1, 3), (0, 60), (1, 3), (2, 12), (1, 3)]),
    "svc_help": (frames_help, 2, False, [(0, 60), (1, 2), (2, 2), (3, 3), (2, 2), (1, 2), (0, 9), (2, 2), (3, 2), (2, 2), (0, 90), (1, 40), (2, 2), (3, 3), (1, 2)]),
    "svc_beacon": (frames_beacon, 7, True, None),
    "svc_arrow": (frames_arrow, 7, False, None),
    "svc_inside": (frames_inside, 3, False, [(0, 70), (1, 3), (2, 4), (1, 3), (0, 25), (1, 3), (2, 50), (1, 3)]),
}


# ---------------------------------------------------------------- models

def _m(particle, *names):
    return Model("svc_" + particle, **{n: "svc_" + n for n in set(names) | {particle}})


# The eye is on the four sides, and the other half of the sheet is only sepals.
BUD = dict({f: (0, 0, 8, 8) for f in ("north", "south", "west", "east")}, up=(8, 0, 16, 8), down=(8, 0, 16, 8))
LEAF, PETAL, FROND, BLOOM = (0, 0, 8, 8), (8, 0, 16, 8), (0, 8, 8, 16), (8, 8, 16, 16)


def flat(m, a, b, what, rot, tex="sprig"):
    """A sheet with no thickness, seen from both sides. what is where on the sheet it is cut from."""
    axis = [i for i in range(3) if a[i] == b[i]][0]
    f, g = (("west", "east"), ("up", "down"), ("north", "south"))[axis]
    u0, v0, u1, v1 = what
    return m.box(a, b, {f: tex, g: tex}, rot, {f: [u1, v0, u0, v1] if axis != 1 else [u0, v0, u1, v1], g: [u0, v0, u1, v1]}, only=(f, g))


def feet(m, r=5, low=0, size=3, long=6):
    """Four roots out of the bottom corners, feeling for a drain."""
    for k, (sx, sz) in enumerate(((1, 1), (-1, 1), (-1, -1), (1, -1))):
        x, z = 8 + sx * r, 8 + sz * r
        m.box((x - size / 2.0, low, z - size / 2.0), (x + size / 2.0, low + long, z + size / 2.0), "root", ("z" if k % 2 else "x", 22.5 * (sx if k % 2 else -sz) , (x, low + long, z)))
        m.box((min(x, x + sx * 5), low, z - 1), (max(x, x + sx * 5), low + 1.6, z + 1), "root")
    return m


def altar():
    """The City Planter, which is what you make in a survival world: a public tub, and the first graft of the Seedling."""
    m = _m("concrete", "root", "copper", "soil", "seal", "sprig", "bud")
    m.octagon(1.5, 10, 6.6, "concrete", (3, 11.5), front="seal", full=False)
    m.octagon(9.6, 12, 7.4, "copper", (0, 2.4), cap="copper")
    m.octagon(11.4, 12.2, 6, "soil", (0, 1), cap="soil", capr=8)
    feet(m, 5, 0, 2.6, 5)
    m.box((7, 11, 7), (9, 22, 9), "root")
    for a, b, rot in (((9, 17, 4), (17, 17, 12), ("z", 22.5, (8, 17, 8))), ((-1, 15, 4), (7, 15, 12), ("z", -22.5, (8, 15, 8)))):
        flat(m, a, b, LEAF, rot)
    flat(m, (4, 19, 9), (12, 19, 17), PETAL, ("x", -22.5, (8, 19, 8)))
    flat(m, (4, 14, -1), (12, 14, 7), FROND, ("x", 22.5, (8, 14, 8)))
    m.box((4, 20, 4), (12, 28, 12), "bud", uv=BUD)
    for x, z, axis, s in ((8, 4, "x", 1), (8, 12, "x", -1), (4, 8, "z", -1), (12, 8, "z", 1)):
        a, b = ((4.5, 20, z), (11.5, 24, z)) if axis == "x" else ((x, 20, 4.5), (x, 24, 11.5))
        flat(m, a, b, (0, 0, 7, 4), (axis, -22.5 * s, (x, 20, z)))
    return m


def shrine():
    """Cuttings: a potting bench under a grow lamp, with three jars. client/Keeper puts what is in them."""
    m = _m("copper", "root", "steel", "soil", "glass", "growlamp", "concrete")
    for x in (-7, 21):
        m.box((x, 0, 6), (x + 2, 30, 10), "root").box((x - 1, 0, 1), (x + 3, 2, 15), "concrete")
        m.box((x, 7, 3), (x + 2, 9, 13), "copper")
    m.box((-8, 9, 1), (24, 11, 15), {"up": "soil", "*": "copper"})
    m.box((-5, 3, 4), (21, 4.4, 12), "copper")
    m.box((-9, 30, 4), (25, 32, 12), {"down": "growlamp", "*": "steel"}, shade=False)
    m.box((-7, 28.4, 6), (23, 30, 10), "growlamp", shade=False)
    for x in (-1, 8, 17):
        m.box((x - 3, 11, 5), (x + 3, 19, 11), "glass", uv={f: (0, 8, 6, 16) for f in ("north", "south", "west", "east")}, only=("north", "south", "west", "east"))
        m.box((x - 2.4, 11.1, 5.6), (x + 2.4, 11.6, 10.4), "glass", uv={"up": (1, 12, 5, 15)}, only=("up",))
    return m


def shop():
    """The Meter's pitch: a piece of kerb it has not left in years. The rest of it moves."""
    m = _m("concrete", "root", "steel", "soil", "copper")
    m.box((-3, 0, -3), (19, 2, 19), "concrete").box((-1, 2, -1), (17, 4, 17), {"up": "soil", "*": "concrete"})
    m.octagon(4, 14, 2, "steel", (0, 10))
    for x0, z0, x1, z1, a in ((8, 7, 20, 10, 0), (-5, 6, 8, 9, 0), (6, 8, 9, 21, 0), (7, -5, 10, 8, 0)):
        m.box((x0, 1.5, z0), (x1, 4.6, z1), "root")
    for x, z, s in ((8, 3, 1), (8, 13, -1)):
        m.box((x - 1.5, 3, z - 1.5), (x + 1.5, 12, z + 1.5), "root", ("x", 22.5 * s, (x, 3, z)))
    for x, z, s in ((3, 8, -1), (13, 8, 1)):
        m.box((x - 1.5, 3, z - 1.5), (x + 1.5, 12, z + 1.5), "root", ("z", 22.5 * s, (x, 3, z)))
    for x, y, z in ((1, 4, 2), (14, 4, 3), (2.4, 4, 14), (13, 4, 13.6)):
        m.box((x, y, z), (x + 2, y + .6, z + 2), "copper")
    return m


def font():
    """The Drinking Fountain. The spout grew. It is as pleased with it as you are."""
    m = _m("blue", "root", "concrete", "copper", "water", "pool", "sprig", "steel", "lily", "calyx")
    m.octagon(0, 2, 8, "concrete", (0, 2), cap="concrete")
    m.octagon(2, 11, 4, "blue", (3, 12))
    m.tube(10.4, 16, 10.4, 1.6, "blue", "blue", (0, 5.6), top="blue")
    m.octagon(10, 14, 9.4, "blue", (8, 12), cap="pool", floor="blue", capr=9.4)
    for x, z, s in ((4.5, 10, 1), (11.5, 6, -1)):
        m.box((x - 1.2, 0, z - 1.2), (x + 1.2, 14, z + 1.2), "root", ("z", 22.5 * s, (x, 0, z)))
    # Neck, bend, and the flower at the end of it.
    m.box((6.4, 12, 15), (9.6, 30, 18.2), "root").box((6.4, 28, 8), (9.6, 31, 17), "root")
    m.box((6, 25.4, 6), (10, 28.4, 10), "calyx").box((3, 23, 3), (13, 25.4, 13), {"down": "lily", "*": "lily"})
    for a, b, rot in (((3, 24, -7), (13, 24, 3), ("x", 22.5, (8, 24, 3))), ((3, 24, 13), (13, 24, 23), ("x", -22.5, (8, 24, 13))),
                      ((13, 24, 3), (23, 24, 13), ("z", 22.5, (13, 24, 8))), ((-7, 24, 3), (3, 24, 13), ("z", -22.5, (3, 24, 8)))):
        flat(m, a, b, PETAL, rot)
    flat(m, (9.6, 24, 12), (17.6, 24, 20), LEAF, ("z", 22.5, (9.6, 24, 16)))
    m.box((6.4, 14, 6.4), (9.6, 23, 9.6), "water", shade=False)
    flat(m, (13, 16.2, 9), (21, 16.2, 17), LEAF, ("z", -22.5, (13, 16.2, 13)))
    return m


def mystery():
    """The Help Point's post. Its head is a part, because it follows you."""
    m = _m("lilac", "root", "concrete", "help_sign", "button", "sprig")
    m.octagon(0, 3, 7, "concrete", (0, 3), cap="concrete")
    m.box((4, 3, 4), (12, 22, 12), "lilac")
    for z, f in ((3.5, "north"), (12.5, "south")):
        m.box((3, 7, min(z, 8)), (13, 17, max(z, 8)), {f: "button", "side": "lilac", "cap": "lilac"}, uv={f: (3, 2, 13, 12)})
    for x, f in ((3.5, "west"), (12.5, "east")):
        m.box((min(x, 8), 6, 3), (max(x, 8), 18, 13), {f: "help_sign", "side": "lilac", "cap": "lilac"}, uv={f: (3, 2, 13, 14)})
    for x, z, s in ((3, 3, -1), (13, 13, 1), (3, 13, -1)):
        m.box((x - 1.3, 0, z - 1.3), (x + 1.3, 17, z + 1.3), "root", ("z", 22.5 * s, (x, 16, z)))
    flat(m, (12, 20, 4), (20, 20, 12), LEAF, ("z", 22.5, (12, 20, 8)))
    return m


def forge():
    """The Repair Stand: a cast bench, bolted down for good reason."""
    m = _m("ochre", "root", "steel", "concrete", "copper")
    m.box((-2, 0, 0), (18, 3, 16), "concrete").box((2, 3, 3), (14, 10, 13), "ochre")
    m.box((-5, 10, -1), (21, 13, 17), {"up": "steel", "*": "ochre"})
    for x in (-4, 17):
        for z in (0, 13):
            m.box((x, 0, z), (x + 3, 10, z + 3), "root")
    # A spanner and a mallet, hung up where they can be reached. It has not needed either for some time.
    m.box((21, 3, 4), (22, 12, 6), "steel").box((21, 1, 3), (22, 4, 7), "steel").box((-6, 3, 9), (-5, 12, 11), "root").box((-7, 1, 7), (-4, 5, 13), "steel")
    return m


def portal():
    """The Way Down: a stair in a ring, and two signs nobody could miss."""
    m = _m("teal", "stairwell", "steel", "arrow", "root", "concrete")
    m.tube(0, 4, 21, 3.4, "teal", "steel", (0, 4), top="teal")
    m.octagon(0, .6, 18.4, "steel", (0, 1), cap="stairwell", capr=18.4)
    for x, z in ((-13, -13), (29, 29)):
        m.box((x - 1.5, 0, z - 1.5), (x + 1.5, 19, z + 1.5), "steel").box((x - 3, 0, z - 3), (x + 3, 2.4, z + 3), "concrete")
        cx, cz = clamp(x, -10, 26), clamp(z, -10, 26)
        m.box((cx - 6, 18, cz - 6), (cx + 6, 32, cz + 6), {"side": "arrow", "cap": "teal"}, uv={f: (0, 0, 16, 16) for f in ("north", "south", "west", "east")}, shade=False)
    for x, z in ((29, -13), (-13, 29)):
        m.box((x - 2, 0, z - 2), (x + 2, 7, z + 2), "root").box((x - 1, 7, z - 1), (x + 1, 11, z + 1), "arrow", uv={f: (6, 5, 8, 9) for f in ("north", "south", "west", "east")}, shade=False)
    return m


def cache():
    """Lockers, three by two on each side. Number five on this side does not shut any more."""
    m = _m("cream", "root", "steel", "inside", "case", "sprig", "concrete", *["locker_%d" % k for k in range(1, 7)])
    m.box((-7, 0, 1), (23, 2, 15), "concrete")
    m.box((-6, 2, 2), (22, 24, 14), {"up": "cream", "west": "cream", "east": "cream"})
    for side, z0, z1 in (("north", 2, 2.6), ("south", 13.4, 14)):
        for k in range(6):
            col, row = k % 3, k // 3
            x, y = -5.6 + col * 9.4, 13 - row * 10.4
            what = "inside" if side == "north" and k == 4 else "locker_%d" % (k + 1)
            a, b = ((x, y, 1.6), (x + 9, y + 10, 2.6)) if side == "north" else ((x, y, 13.4), (x + 9, y + 10, 14.4))
            if what == "inside":
                a = (x, y, 2.2)
            m.box(a, b, {side: what, "side": "cream", "cap": "cream"}, uv={side: (0, 0, 9, 10)})
    m.box((-6, 2, 2.4), (22, 24, 13.6), {"north": "steel", "south": "steel"}, only=("north", "south"))
    m.box((-4, 24, 4), (9, 31, 11), "case").box((1, 31, 7), (4, 32, 8), "steel")
    for x, z in ((-7, 4), (22, 10)):
        m.box((x - 1, 0, z), (x + 2, 20, z + 3), "root")
    flat(m, (13, 24.4, 3), (21, 24.4, 11), LEAF, ("z", 22.5, (13, 24.4, 7))).box((16, 23, 6), (18, 27, 8), "root")
    flat(m, (16, 27, 3), (24, 27, 11), FROND, ("z", 22.5, (17, 27, 7)))
    return m


# ---------------------------------------------------------------- what moves

def cutting_a():
    """A leafy one. It has had its hair done."""
    m = _m("root", "sprig")
    m.box((7.2, 0, 7.2), (8.8, 9, 8.8), "root")
    for y, s in ((4, 1), (7, -1)):
        flat(m, (8, y, 4) if s > 0 else (0, y, 4), (16, y, 12) if s > 0 else (8, y, 12), LEAF, ("z", 22.5 * s, (8, y, 8)))
    return flat(flat(m, (4, 8.6, 8), (12, 8.6, 16), LEAF, ("x", -45, (8, 8.6, 8))), (4, 9, 0), (12, 9, 8), FROND, ("x", 45, (8, 9, 8)))


def cutting_b():
    """One with an eye."""
    m = _m("root", "bud", "sprig")
    m.box((7.2, 0, 7.2), (8.8, 7, 8.8), "root").box((4, 6, 4), (12, 14, 12), "bud", uv=BUD)
    for x, s in ((4, 1), (12, -1)):
        flat(m, (x - 8, 7, 4) if s > 0 else (x, 7, 4), (x, 7, 12) if s > 0 else (x + 8, 7, 12), LEAF, ("z", -22.5 * s, (x, 7, 8)))
    return m


def cutting_c():
    """And the red flower, which is on every floor."""
    m = _m("root", "sprig")
    m.box((7.2, 0, 7.2), (8.8, 9, 8.8), "root").box((6, 8, 6), (10, 11, 10), "root")
    for axis, s in (("z", 1), ("z", -1), ("x", 1), ("x", -1)):
        a, b = (((8, 10, 4), (16, 10, 12)) if s > 0 else ((0, 10, 4), (8, 10, 12))) if axis == "z" else (((4, 10, 0), (12, 10, 8)) if s > 0 else ((4, 10, 8), (12, 10, 16)))
        flat(m, a, b, BLOOM, (axis, 22.5 * s, (8, 10, 8)))
    return flat(m, (4, 4, 8), (12, 4, 16), LEAF, ("x", -22.5, (8, 4, 8)))


def meter_body():
    m = _m("jacket", "root", "green", "copper")
    side = {f: (2, 0, 14, 14) for f in ("north", "south")}
    m.box((2, 10, 4.4), (14, 24, 11.6), {"side": "jacket", "cap": "jacket"}, uv=side)
    m.box((1, 8.6, 3.6), (15, 13, 12.4), {"side": "jacket", "cap": "root"}, uv={"north": (1, 10, 15, 14.4), "south": (1, 10, 15, 14.4)})
    m.box((0, 22, 4), (16, 26, 12), {"side": "jacket", "cap": "jacket"}, uv={f: (0, 0, 16, 4) for f in ("north", "south")})
    return m.box((6.4, 26, 6.4), (9.6, 28, 9.6), "root").box((3, 18, 3.8), (6, 21, 4.4), "copper")


def meter_arm():
    """Joint at the top. It holds the last three things you bought."""
    m = _m("jacket", "root", "ticket")
    m.box((6, 5, 6), (10, 16, 10), "jacket").box((6.8, 2, 6.8), (9.2, 6, 9.2), "root")
    for k, (x, z) in enumerate(((6.4, 6.4), (8.6, 6.4), (7.5, 9))):
        m.box((x, -3, z), (x + 1.1, 2.4, z + 1.1), "root")
    return m


def meter_ticket():
    m = _m("ticket")
    return m.box((6, -14, 7.9), (10, 0, 8.1), "ticket", uv={f: (0, 1, 4, 15) for f in ("north", "south")}, only=("north", "south"))


def meter_head():
    m = _m("green", "meter", "steel", "copper", "sprig", "root")
    front = {"north": (0, 1, 12, 9)}
    m.box((2, 0, 4), (14, 9, 12), {"north": "meter", "side": "green", "cap": "steel"}, uv={"north": (0, 3, 12, 12)})
    m.box((3, 9, 4), (13, 11, 12), {"north": "meter", "side": "green", "cap": "green"}, uv={"north": (1, 1, 11, 3)})
    m.box((5, 11, 4.6), (11, 12.6, 11.4), {"side": "green", "cap": "green"}, uv={"north": (5, 0, 11, 1.6)})
    m.box((1, -.6, 3.4), (15, .4, 12.6), "steel").box((14, 4, 7), (16, 6, 9), "steel")
    m.box((16, 2.6, 7.4), (17, 7.4, 8.6), "copper")
    m.box((7.4, 12.6, 7.4), (8.6, 17, 8.6), "root")
    flat(m, (8, 16, 4), (16, 16, 12), LEAF, ("z", 22.5, (8, 16, 8)))
    return flat(m, (0, 15, 4), (8, 15, 12), LEAF, ("z", -22.5, (8, 15, 8)))


def help_head():
    """A flower that was a loudspeaker that was a lamp. Its middle is at eight."""
    m = _m("lilac", "help", "beacon", "root", "steel")
    for k in range(8):
        a, b = ((5.4, 13.4, 5.6), (10.6, 21, 7)) if k % 4 == 0 else ((5.4, -5, 5.6), (10.6, 2.6, 7)) if k % 4 == 2 else ((13.4, 5.4, 5.6), (21, 10.6, 7)) if k % 4 == 1 else ((-5, 5.4, 5.6), (2.6, 10.6, 7))
        m.box(a, b, "lilac", ("z", 45, (8, 8, 6)) if k > 3 else None)
    m.box((1, 0, 4), (15, 16, 11), {"side": "lilac", "cap": "lilac", "south": "steel"}, uv={"north": (1, 0, 15, 16)})
    m.box((0, 1, 4.4), (16, 15, 10.6), {"side": "lilac", "cap": "lilac", "south": "steel"})
    m.box((0, 0, 3.4), (16, 16, 4), {"north": "help"}, uv={"north": (0, 0, 16, 16)}, only=("north",), shade=False)
    return m.box((6, 16, 6.4), (10, 23, 10.4), "beacon", shade=False).box((6.4, -6, 6.4), (9.6, 0, 9.6), "root")


def vice_low():
    m = _m("ochre", "teeth", "gum", "tongue", "steel")
    m.box((-1, 0, 0), (17, 5, 15), {"up": "gum", "*": "ochre"})
    flat(m, (0, 5, .6), (16, 10, .6), (0, 11, 16, 16), None, "teeth")
    for x in (-.4, 16.4):
        flat(m, (x, 5, 1), (x, 10, 13), (0, 11, 12, 16), None, "teeth")
    m.box((4, 5, -2), (12, 6.4, 13), "tongue").box((4, 0, -3.4), (12, 6.4, -2), "tongue", uv={"north": (4, 0, 12, 6.4)})
    # The screw it was shut with.
    return m.box((6.5, 1, 15), (9.5, 4, 24), "steel").box((2, 1.7, 23), (14, 3.3, 24.6), "steel").box((0, 5, 12), (16, 9, 15), "gum")


def vice_top():
    """Hinged at the back, at (8, 0, 14)."""
    m = _m("ochre", "teeth", "gum", "lamp", "steel", "root")
    m.box((-1, 0, 0), (17, 7, 15), {"down": "gum", "*": "ochre"}).box((1, 7, 3), (15, 9, 14), "ochre")
    flat(m, (0, -5, .4), (16, 0, .4), (0, 0, 16, 5), None, "teeth")
    for x in (-.6, 16.6):
        flat(m, (x, -5, 1), (x, 0, 13), (0, 0, 12, 5), None, "teeth")
    for x in (1, 10):
        m.box((x, 5, -1), (x + 5, 10, 4), {"north": "lamp", "*": "steel"}, uv={"north": (0, 0, 8, 8)}, shade=False)
    return m.box((7, 9, 6), (9, 14, 8), "root").box((5, 13, 6.2), (11, 14.4, 7.8), "root")


def iris():
    """One of eight. The hinge is at the bottom."""
    m = _m("petal")
    return m.box((0, 0, 7.6), (16, 14, 8.4), "petal", uv={f: (0, 0, 16, 14) for f in ("north", "south")}, only=("north", "south"))


def door():
    """Locker five's, hinged on its left."""
    m = _m("cream", "locker_5")
    return m.box((0, 0, 0), (9, 10, 1), {"north": "locker_5", "*": "cream"}, uv={"north": (0, 0, 9, 10)})


PARTS = {"cutting_a": cutting_a, "cutting_b": cutting_b, "cutting_c": cutting_c, "meter_body": meter_body, "meter_arm": meter_arm, "meter_ticket": meter_ticket,
         "meter_head": meter_head, "help_head": help_head, "vice_low": vice_low, "vice_top": vice_top, "iris": iris, "door": door}
CUTOUT = ("svc_sprig", "svc_glass", "svc_teeth", "svc_petal")


def write():
    for name, fn in STILL.items():
        c = fn()
        save(c.image() if name in CUTOUT else c.tile(), "blocks", name + ".png")
    for name, (fn, ticks, blend, order) in MOVING.items():
        cells = fn()
        strip = Canvas(16, 16 * len(cells))
        for k, c in enumerate(cells):
            strip.paste(c, 0, 16 * k)
        save(strip.tile(), "blocks", name + ".png")
        a = {"frametime": ticks}
        if blend:
            a["interpolate"] = True
        if order:
            a["frames"] = [{"index": k, "time": t} for k, t in order]
        write_json({"animation": a}, ASSETS, "textures", "blocks", name + ".png.mcmeta")
    for n in NAMES:
        write_json(globals()[n]().json(), ASSETS, "models", "block", "rift_%s.json" % n)
    for n, fn in PARTS.items():
        write_json(fn().json(), ASSETS, "models", "block", "part_%s.json" % n)
