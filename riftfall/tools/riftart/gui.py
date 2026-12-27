"""Interface art: the city's enamel signs, the eyes that open in them, glass, crests and room marks. Blooms are in cuttings.py."""
import math
import random

from PIL import Image

from . import cuttings, glyphs
from .common import INK, IRON, Canvas, Noise, clamp, mix, pick, ramp, rgb, save

ENAMEL = ramp("#060a0a", "#0c1312", "#111b19", "#172522", "#20332f", "#2f4a44", "#4a6b62")
COPPER = ramp("#1c100c", "#3a2016", "#5f3522", "#8a4d2f", "#b06c40", "#d29058", "#f2bd86")
CREAM = ramp("#4b483c", "#878270", "#bdb59b", "#e6dcc0", "#fbf4de")
SAP = ramp("#5a240a", "#a9500f", "#ea8a1f", "#fbb03a", "#ffe08a", "#fff6d2")
LEAF = cuttings.LEAF
FLESH = ramp("#24090c", "#4c1518", "#7c2222", "#ad342c", "#d65540", "#f08a68")
RUST = ramp("#24120b", "#4a2413", "#77391a", "#a35a28")
WHITE = rgb("#ffffff")


# ---------------------------------------------------------------- signs

def _lip(c, a, b, n, light, dark):
    """One line of a rounded square, from a to b, lit from the top left."""
    for i in range(a + n, b - n + 1):
        c.set(i, a, light).set(a, i, light).set(i, b, dark).set(b, i, dark)
    for k in range(1, n):
        c.set(a + k, a + n - k, light).set(b - k, b - n + k, dark)
        c.set(b - k, a + n - k, mix(light, dark, .4)).set(a + k, b - n + k, mix(light, dark, .6))


def _chip(c, cx, cy, r, seed):
    """Where the enamel has come off: a dark break, bare iron, and rust creeping out from under."""
    q = random.Random("chip-%s" % seed)
    lump = [q.uniform(.55, 1.25) for _ in range(9)]
    for y in range(int(cy - r - 3), int(cy + r + 4)):
        for x in range(int(cx - r - 3), int(cx + r + 4)):
            if (x, y) not in c.px:
                continue
            a = (math.atan2(y - cy, x - cx) / (2 * math.pi) + 1) % 1 * 9
            e = r * (lump[int(a) % 9] * (1 - a % 1) + lump[(int(a) + 1) % 9] * (a % 1))
            d = math.hypot(x - cx, y - cy)
            if d < e - .9:
                c.set(x, y, RUST[2] if q.random() < .35 else IRON[3] if x + y > cx + cy else IRON[2])
            elif d < e:
                c.set(x, y, ENAMEL[0] if x + y < cx + cy else ENAMEL[5])
            elif d < e + 1.2 and y > cy and q.random() < .6:
                c.set(x, y, mix(c.get(x, y), RUST[2], .5))


def _screw(c, x, y, tilt):
    for dy in range(-1, 2):
        for dx in range(-1, 2):
            c.set(x + dx, y + dy, COPPER[5] if dx + dy < 0 else COPPER[2] if dx + dy > 0 else COPPER[3])
    for a, b in (((-1, -1), (1, 1)), ((-1, 1), (1, -1)), ((0, -1), (0, 1)))[tilt]:
        c.set(x + a, y + b, COPPER[0])
    c.set(x, y, COPPER[0])
    for k in (-1, 0, 1):
        c.set(x + k, y - 2, ENAMEL[0]).set(x + k, y + 2, ENAMEL[0]).set(x - 2, y + k, ENAMEL[0]).set(x + 2, y + k, ENAMEL[0])


def _ground(c, a, b, seed, tone):
    """Fired enamel. Very nearly flat, so that words sit on it: one pixel in thirty catches light."""
    f = Noise("en" + seed, 16, 1)
    for y in range(a, b + 1):
        for x in range(a, b + 1):
            v = f(x % 16, y % 16)
            c.set(x, y, mix(ENAMEL[tone], ENAMEL[tone + 1], .55) if v > .965 else mix(ENAMEL[tone], ENAMEL[tone - 1], .45) if v < .03 else ENAMEL[tone])


def frame():
    """A whole sign: copper edge, enamel, and the painted line that steps in to go round each screw."""
    n = 48
    c = Canvas(n)
    _ground(c, 1, n - 2, "frame", 2)
    for x, y in list(c.px):
        if min(x, n - 1 - x) + min(y, n - 1 - y) < 5:
            del c.px[(x, y)]
    _lip(c, 0, n - 1, 4, INK, INK)
    _lip(c, 1, n - 2, 4, COPPER[6], COPPER[2])
    _lip(c, 2, n - 3, 4, COPPER[4], COPPER[3])
    _lip(c, 3, n - 4, 4, COPPER[1], ENAMEL[0])
    _lip(c, 4, n - 5, 4, ENAMEL[0], ENAMEL[4])
    for x, y in ((1, 4), (2, 4), (3, 4), (4, 1), (4, 2), (4, 3), (2, 3), (3, 2), (3, 3)):
        for u in (x, n - 1 - x):
            for v in (y, n - 1 - y):
                if (u, v) not in c.px:
                    c.set(u, v, COPPER[3])
    line = CREAM[1]
    for i in range(14, n - 14):
        c.set(i, 7, line).set(i, n - 8, line).set(7, i, line).set(n - 8, i, line)
    for sx in (0, 1):
        for sy in (0, 1):
            for x, y in ((13, 7), (13, 8), (13, 9), (12, 10), (12, 11), (11, 12), (10, 12), (9, 13), (8, 13), (7, 13)):
                c.set(n - 1 - x if sx else x, n - 1 - y if sy else y, line)
            _screw(c, n - 9 if sx else 8, n - 9 if sy else 8, (sx * 2 + sy) % 3)
    # Worn through here and there. Only at the corners, which are drawn once, however long the sides are.
    _chip(c, 13, 2.5, 2.6, "a")
    _chip(c, 3, 35, 2.4, "b")
    _chip(c, 44, 44, 3.6, "c")
    _chip(c, 35, 46, 1.8, "d")
    return c.image()


def plate(kind):
    """Small signs: buttons, slots, inscriptions. Lit, the copper has split along its length and the sap shows."""
    n = 24
    c = Canvas(n)
    if kind == "off":
        c.rect(1, 1, n - 2, n - 2, "#121615")
        _lip(c, 0, n - 1, 2, INK, INK)
        _lip(c, 1, n - 2, 2, IRON[4], IRON[2])
        _lip(c, 2, n - 3, 1, INK, IRON[1])
        for x, y in ((5, 19), (6, 18), (6, 19), (7, 18), (18, 5), (19, 5), (19, 6)):
            c.set(x, y, RUST[1])
    elif kind == "lit":
        c.rect(1, 1, n - 2, n - 2, ENAMEL[4])
        for i, t in ((3, .34), (4, .2), (5, .1), (6, .04)):
            c.frame(i, i, n - 1 - i, n - 1 - i, mix(ENAMEL[4], SAP[2], t), mix(ENAMEL[4], SAP[2], t))
        _lip(c, 0, n - 1, 2, INK, INK)
        _lip(c, 1, n - 2, 2, COPPER[6], COPPER[4])
        _lip(c, 2, n - 3, 1, SAP[4], SAP[3])
        for k in (6, 7, 15):
            c.set(k, 2, SAP[5]).set(2, k + 1, SAP[5]).set(k + 1, n - 3, SAP[4]).set(n - 3, k, SAP[4])
    else:
        _ground(c, 1, n - 2, "plate", 3)
        _lip(c, 0, n - 1, 2, INK, INK)
        _lip(c, 1, n - 2, 2, COPPER[5], COPPER[2])
        _lip(c, 2, n - 3, 1, COPPER[2], COPPER[1])
        _lip(c, 3, n - 4, 1, ENAMEL[1], ENAMEL[4])
        _chip(c, 4, 19.5, 1.9, "p")
        _chip(c, 19.5, 3, 1.4, "q")
    for x, y in ((0, 0), (1, 0), (0, 1)):
        for u in (x, n - 1 - x):
            for v in (y, n - 1 - y):
                c.px.pop((u, v), None)
    for x, y in ((1, 1), (n - 2, 1), (1, n - 2), (n - 2, n - 2)):
        c.set(x, y, INK)
    return c.image()


def rim():
    """Only the edge of a plate, for laying over something that runs up to it."""
    im = plate("")
    for y in range(3, 21):
        for x in range(3, 21):
            im.putpixel((x, y), (0, 0, 0, 0))
    return im


def key():
    """A white tile with a letter on it. Dark letters go on top."""
    n = 12
    c = Canvas(n).rect(0, 0, n - 1, n - 1, INK)
    c.rect(1, 1, n - 2, n - 3, CREAM[3]).rect(1, 1, n - 2, 1, CREAM[4]).rect(1, n - 3, n - 2, n - 3, CREAM[2]).rect(1, n - 2, n - 2, n - 2, CREAM[0])
    for x, y in ((0, 0), (n - 1, 0), (0, n - 1), (n - 1, n - 1)):
        c.px.pop((x, y))
    return c.image()


# ---------------------------------------------------------------- glass

def vessel():
    """A glass tube held at both ends by copper that has grown round it. The middle is hollow and nearly black."""
    c = Canvas(24, 12)
    for x in range(24):
        for y in range(12):
            c.set(x, y, INK if y in (0, 11) else "#58736c" if y == 1 else "#26352f" if y == 10 else ENAMEL[0])
    for x0, s in ((0, 1), (23, -1)):
        for i in range(4):
            x = x0 + s * i
            for y in range(12):
                k = (None, 6, 5, 4, 4, 3, 3, 3, 2, 2, 1, None)[y]
                c.set(x, y, INK if k is None or i == 0 else COPPER[max(0, k - (1 if i == 3 else 0))])
        for y in (0, 11):
            c.px.pop((x0, y))
        c.set(x0 + s * 3, 3, LEAF[3]).set(x0 + s * 3, 8, LEAF[2]).set(x0 + s * 2, 9, LEAF[3])
    return c.image()


def shine():
    """What the glass does to the light: laid over whatever the tube holds."""
    im = Image.new("RGBA", (24, 12), (0, 0, 0, 0))
    for x in range(4, 20):
        im.putpixel((x, 2), (255, 255, 255, 70))
        im.putpixel((x, 3), (255, 255, 255, 34))
        im.putpixel((x, 9), (0, 0, 0, 60))
    for x, y in ((5, 4), (6, 4), (5, 5), (17, 8), (18, 8), (18, 7)):
        im.putpixel((x, y), (255, 255, 255, 60))
    return im


def cracked():
    """The same tube when there is nearly nothing left in it."""
    im = Image.new("RGBA", (64, 12), (0, 0, 0, 0))
    q = random.Random("cracked")
    for x0 in (9, 31, 50):
        for a in range(5):
            x, y, dx = float(x0), 5.0, math.cos(a * 1.257 + q.random()) * .9
            dy = math.sin(a * 1.257 + q.random()) * .7
            for i in range(q.randrange(5, 12)):
                if 0 <= int(x) < 64 and 2 <= int(y) <= 9:
                    im.putpixel((int(x), int(y)), (236, 250, 246, 220 if i < 3 else 150))
                    if int(y) < 9 and im.getpixel((int(x), int(y) + 1))[3] == 0:
                        im.putpixel((int(x), int(y) + 1), (10, 16, 16, 120))
                x += dx + q.uniform(-.4, .4)
                y += dy + q.uniform(-.4, .4)
    return im


# ---------------------------------------------------------------- what is alive in it

def eyes():
    """Seven cells of 16: the lid shut, parted, half open and wide, then the ball, the iris, and the iris of something angry."""
    im = Image.new("RGBA", (112, 16), (0, 0, 0, 0))
    cx, cy = 7.5, 7.5
    for f, t in enumerate((0, .34, .72, 1)):
        gap = lambda x: t * 3.9 * math.sqrt(max(0, 1 - ((x - cx) / 5.6) ** 2)) if t else 0
        c = Canvas(16)
        for y in range(1, 15):
            for x in range(16):
                u, v = (x - cx) / 6.4, (y - cy) / (3.4 + 1.6 * t)
                # Two leaves for lids, meeting in a point at either end.
                if u * u + v * v > 1 and not (abs(y - cy) < 1 and abs(x - cx) < 7):
                    continue
                g = gap(x)
                if abs(y - cy) < g:
                    c.set(x, y, WHITE)
                elif t and abs(y - cy) < g + 1:
                    c.set(x, y, FLESH[4] if y < cy else FLESH[2])
                elif not t and y == 8 and abs(x - cx) < 6:
                    c.set(x, y, FLESH[1])
                else:
                    c.set(x, y, pick(LEAF[1:6], .74 - (y - cy) / 11 - abs(u) * .22 - (.16 if (x + (y > cy)) % 3 == 0 else 0)))
        c.outline(INK)
        for p, col in list(c.px.items()):
            if col[:3] == (255, 255, 255):
                del c.px[p]
        im.paste(c.image(), (f * 16, 0))
    ball = Canvas(16)
    for y in range(16):
        for x in range(16):
            if ((x - cx) / 5.9) ** 2 + ((y - cy) / 4.3) ** 2 <= 1:
                ball.set(x, y, CREAM[1] if y < 6 else CREAM[4] if x < 9 and y < 10 else CREAM[3])
    for x, y in ((3, 9), (4, 9), (11, 9), (12, 8)):
        ball.set(x, y, FLESH[5])
    im.paste(ball.image(), (64, 0))
    for k, cols in enumerate(((SAP[1], SAP[2], SAP[3], SAP[4]), (FLESH[1], FLESH[2], FLESH[3], FLESH[5]))):
        i = Canvas(16)
        for y in range(16):
            for x in range(16):
                d = math.hypot(x - cx, y - cy)
                if d <= 3:
                    i.set(x, y, INK if d < 1.3 else cols[0] if d > 2.5 else cols[3] if y > cy else cols[2])
        i.set(6, 6, WHITE)
        im.paste(i.image(), (80 + 16 * k, 0))
    return im


def growth():
    """Where the copper edge of a sign turns back into root, and gets away. The corner of the sign goes at (28, 20)."""
    n = 48
    c = Canvas(n)

    def limb(pts, w0, w1, metal=0):
        """A thick curve through the points. The first `metal` of it is still copper."""
        steps = 90
        for i in range(steps + 1):
            t = i / float(steps)
            k = t * (len(pts) - 1)
            j = min(len(pts) - 2, int(k))
            f = k - j
            p = [pts[max(0, min(len(pts) - 1, j + o))] for o in (-1, 0, 1, 2)]
            x, y = [.5 * (2 * p[1][a] + (p[2][a] - p[0][a]) * f + (2 * p[0][a] - 5 * p[1][a] + 4 * p[2][a] - p[3][a]) * f * f
                          + (3 * p[1][a] - p[0][a] - 3 * p[2][a] + p[3][a]) * f ** 3) for a in (0, 1)]
            w = w0 + (w1 - w0) * t
            for yy in range(int(y - w - 1), int(y + w + 2)):
                for xx in range(int(x - w - 1), int(x + w + 2)):
                    if math.hypot(xx - x, yy - y) > w:
                        continue
                    s = clamp(.62 - (xx - x + yy - y) / (3.2 * w + .1))
                    copper = t < metal + (.05 if (xx * 3 + yy) % 4 < 2 else 0)
                    c.set(xx, yy, pick(COPPER[1:] if copper else cuttings.BARK[1:6], s))
    limb([(2, 21), (12, 20), (20, 19), (26, 21), (28, 28), (27, 37), (30, 45)], 1.6, .7, .42)
    limb([(20, 19), (26, 14), (33, 13), (38, 9)], 1.5, .6, .1)
    limb([(27, 24), (33, 24), (38, 28)], 1.1, .5)
    limb([(28, 33), (23, 37), (23, 42)], .9, .4)
    c.outline(INK)
    for x, y in ((22, 19), (23, 19), (25, 20), (26, 21), (28, 25), (28, 26), (28, 29), (28, 30), (27, 34), (27, 35)):
        c.set(x, y, SAP[3])
    for args in ((38, 9, -40, 8), (33, 13, 12, 8), (38, 28, 30, 8), (23, 42, 110, 5), (27, 14, -115, 7)):
        cuttings.leaf(c, *args)
    return c.image()


def rule():
    """A live wire lying flat: bark in the middle, copper towards the ends, one red bud."""
    c = Canvas(128, 8)
    for x in range(128):
        d = abs(x - 63.5)
        a = 255 if d < 44 else 190 if d < 52 else 120 if d < 58 else 60
        bark = d < 26 + (x * 7 % 5)
        tones = cuttings.BARK if bark else COPPER
        c.set(x, 2, INK, a).set(x, 3, SAP[3] if bark and x % 11 in (3, 4, 5) else COPPER[6] if x % 9 == 4 and not bark else tones[5], a).set(x, 4, tones[2], a).set(x, 5, INK, a)
    for s in (-1, 1):
        for at, size in ((9, 5), (20, 4)):
            x = 63 + (at if s > 0 else 1 - at)
            for i in range(size):
                c.set(x + s * i, 2 - i // 2, LEAF[5]).set(x + s * i, 5 + i // 2, LEAF[3]).set(x + s * i, max(0, 1 - i // 2), LEAF[4])
    for y, row in enumerate(("..343..", ".24542.", ".34543.", "..243..")):
        for x, t in enumerate(row):
            if t != ".":
                c.set(60 + x, 1 + y, FLESH[int(t)])
    return c.image()


def conduit():
    """The pipe that offers come down from. Copper for a while, then something that remembers being copper. Repeats every 64 pixels."""
    c = Canvas(64, 16)
    fine, lines = Noise("cd-f", 64, 2), Noise("cd-l", 64, 8)

    def tone(x, y):
        # Where the metal stops: an uneven line, with bark coming through it in tongues.
        a = 28 + 5 * math.sin(y * 1.1) + (fine(3, y * 5) - .5) * 9
        b = 58 + 3 * math.sin(y * .9 + 2) + (fine(9, y * 7) - .5) * 5
        wood = a < x < b
        swell = 1.6 * math.sin((x - 28) / 30.0 * math.pi) if 28 < x < 58 else 0
        top, bot = 2.4 - swell, 12.6 + swell
        if y < top or y > bot:
            return None
        v = clamp(1.02 - (y - top) / (bot - top) * 1.05)
        if not wood:
            return pick(COPPER[1:6], v * .92 + (.12 if x == 21 else 0))
        if abs(y - 8 - 1.4 * math.sin(x * .23)) < .9 and lines(x, 3) > .3:
            return SAP[3 if fine(x, y) > .4 else 2]
        return pick(cuttings.BARK[1:], (v + (lines(x, y * 6) - .5) * .5) * .85)
    c.each(tone)
    c.rect(7, 1, 12, 14, COPPER[3]).rect(7, 1, 12, 1, COPPER[6]).rect(7, 1, 7, 14, COPPER[5]).rect(12, 2, 12, 14, COPPER[1]).rect(8, 14, 12, 14, COPPER[1])
    for y in (4, 10):
        c.rect(9, y, 10, y + 1, COPPER[5]).set(10, y + 1, COPPER[1])
    return c.outline(INK).image()


def lid():
    """Half of what closes over the screen while the city moves you: the edge of an upper lid, with teeth. Repeats every 64 pixels."""
    im = Image.new("RGBA", (64, 40), (0, 0, 0, 0))
    v = Noise("lid", 64, 8)
    c = Canvas(64, 40)
    for y in range(40):
        for x in range(64):
            k = x % 16
            edge = 17 + 1.5 * math.sin(x * math.pi / 16)
            if y < edge:
                c.set(x, y, pick(LEAF[:4], .05 + y / 30.0 + (v(x, y * 3) - .5) * .35 + (.14 if k in (7, 8) else 0)))
            elif y < edge + 3:
                c.set(x, y, FLESH[2 if y < edge + 1.5 else 4])
            elif abs(k - 7.5) < 3 * max(0, 1 - (y - edge - 3) / 16.0) ** .7:
                c.set(x, y, CREAM[3] if k < 8 else CREAM[1])
    im.paste(c.outline(INK).image(), (0, 0))
    return im


# ---------------------------------------------------------------- crests and room marks: white to grey so they tint

# The shape says which system it is before the colour does: petals, hexagon, diamond, drop, cap, rough square. The icons use the same six.
CRESTS = [
    # EMBER, Solar: a disc whose petals are panels.
    """
......####......
..##.######.##..
.####=####=####.
.#####=##=#####.
..###=####=###..
.#=##########=#.
###=###--###=###
######----######
######----######
###=###--###=###
.#=##########=#.
..###=####=###..
.#####=##=#####.
.####=####=####.
..##.######.##..
......####......""",
    # FROST, Coolant: six sides, and a crystal that branches inside them.
    """
......####......
....########....
..#####==#####..
####=##==##=####
####==#==#==####
#####======#####
##=###====###=##
##=====--=====##
##=====--=====##
##=###====###=##
#####======#####
####==#==#==####
####=##==##=####
..#####==#####..
....########....
......####......""",
    # STORM, Current: a diamond with the current down the middle of it.
    """
.......##.......
......####......
.....######.....
....######=#....
...######==##...
..######==####..
.######==######.
#####=======####
####=======#####
.######==######.
..####==######..
...##==######...
....#=######....
.....######.....
......####......
.......##.......""",
    # BLOOD, Sap: a drop with the veins of a leaf in it.
    """
.......##.......
.......##.......
......####......
......####......
.....##=###.....
.....##=###.....
....###=####....
...##=#=##=##...
...###==#=###...
..#####==#####..
..##=##=###=##..
..###=#=#=####..
..####==#=####..
...####=#####...
....###=####....
.....######.....""",
    # VOID, Spore: a cap, its gills, and what it lets go of.
    """
.....######.....
...####--####...
..###--####--#..
.####--#####-##.
.######--######.
####--#--####--#
####--#######--#
################
=.=.=.=..=.=.=.=
.=.=.=####=.=.=.
......####......
..-...####...-..
......####......
.....######..-..
...-.######.....
.....####=#.....""",
    # STONE, Bark: a slab somebody squared off by hand, with its rings.
    """
.####.########..
################
##============##
##=##########=##
.#=##======##=##
##=##=####=##=#.
##=##=#--#=##=##
##=##=#--#=##=##
##=##=#--#=##=##
##=##=####=##=##
.#=##======##=##
##=##########=#.
##============##
################
.#######.######.
..####....####..""",
]

ROOMS = [
    # START: the lift that brought you, doors ajar.
    """
.##########.
##========##
#=##=..=##=#
#=##=..=##=#
#=##=..=##=#
#=##=..=##=#
#=##=..=##=#
#=##=..=##=#
#=##=..=##=#
#=##=..=##=#
############
.==========.""",
    # COMBAT: a trap with its mouth open.
    """
##........##
###......###
.###....###.
.##.#..#.##.
.###....###.
.##.#..#.##.
.###....###.
..###..###..
...######...
....####....
.....##.....
.....=#=....""",
    # ELITE: the same, crowned with thorns.
    """
#..#.##.#..#
##.######.##
.#########=.
##..=##=..##
###......###
.##.#..#.##.
.###....###.
.##.#..#.##.
..###..###..
...######...
.....##.....
.....=#=....""",
    # TREASURE: a suitcase somebody left, with its label on.
    """
....####....
....#..#....
.##########.
############
##-##--##-##
##-##--##-##
############
#===#..#===#
##-##..##-##
##-######-##
############
.==========.""",
    # SHOP: a machine that sells things, with one drawer.
    """
.##########.
############
#=.#=.#=.#-#
#=.#=.#=.###
########=#-#
#=.#=.#=.###
#=.#=.#=.#-#
############
##......####
##.====.##-#
############
.##......##.""",
    # REST: a tap, and what is left in it.
    """
....#####...
......#.....
.#########..
###########.
##=.....###.
..........##
..........##
...........=
.........#..
........###.
........##=.
.........=..""",
    # EVENT: a shoot that has not decided, which is also a question.
    """
...#####....
..##==###...
.##....##=..
.#=....##=..
......###...
....###=....
...##=......
...##..##...
...##.###...
....###=....
....##......
....##......""",
    # FORGE: a grafting knife across a cut stem.
    """
.........##.
........###=
.......###=.
......###=..
.#...###=...
.##.###=....
..####=.....
..####......
.##=.##.....
##=...##....
##.....##...
=.......#=..""",
    # SECRET: a wall with an eye in it.
    """
#####.######
#####.#####=
====..======
...#####....
.##=...=##..
##..###..##.
#=..###..=#.
.##=...=##..
...#####....
##.########=
##.########=
==.========.""",
    # EXIT: moving stairs, going down.
    """
####........
####........
.=.###......
...###......
...=.###....
.....###....
.....=.###..
.......###.#
.......=.###
#.........##
####.....###
=####..####=""",
    # BOSS: a flower with an eye in the middle of it.
    """
....####....
.##.####.##.
.####==####.
.###=..=###.
###=.##.=###
##=.####.=##
##=.####.=##
###=.##.=###
.###=..=###.
.####==####.
.##.####.##.
....####....""",
]


def marks(rows, n):
    im = Image.new("RGBA", (len(rows) * n, n), (0, 0, 0, 0))
    tone = {"#": "#ffffff", "-": "#b9b9b9", "=": "#858585"}
    for i, art in enumerate(rows):
        lines = art.split("\n")[1:]
        assert len(lines) == n and all(len(r) == n for r in lines), (i, len(lines), [len(r) for r in lines])
        im.paste(Canvas(n).art(0, 0, lines, tone).image(), (i * n, 0))
    return im


def pips():
    """Levels, as leaves. Three cells of 7x8: a scar where one could be, one that is out, and one on its way."""
    im = Image.new("RGBA", (21, 8), (0, 0, 0, 0))
    out = ["....##.", "..##56#", ".#4565#", ".#4565#", "#34543#", "#2343#.", ".####..", "......."]
    none = [".......", "....#..", "...#2#.", "..#212#", "..#12#.", "...##..", ".......", "......."]
    for i, (rows, cols, up) in enumerate(((none, IRON, 1), (out, LEAF, 0), (out, SAP, -1))):
        k = {"#": INK}
        for d in range(7):
            k[str(d)] = cols[max(0, min(len(cols) - 1, d + up))]
        im.paste(Canvas(7, 8).art(0, 0, rows, k).image(), (i * 7, 0))
    return im


def write():
    save(frame(), "gui", "frame.png")
    for k in ("", "lit", "off"):
        save(plate(k), "gui", "plate%s.png" % ("_" + k if k else ""))
    for name, art in (("plate_rim", rim), ("key", key), ("vessel", vessel), ("vessel_shine", shine), ("vessel_cracked", cracked), ("eye", eyes),
                      ("growth", growth), ("rule", rule), ("conduit", conduit), ("lid", lid), ("pips", pips)):
        save(art(), "gui", name + ".png")
    save(marks(CRESTS, 16), "gui", "crests.png")
    save(marks(ROOMS, 12), "gui", "rooms.png")
    save(glyphs.sheet(False), "gui", "title.png")
    save(glyphs.sheet(True), "gui", "title_sap.png")
    cuttings.write()
