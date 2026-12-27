"""Interface art: cast frames, inscription plates, the headstock, the bells, crests and room marks."""
import math
import random

from PIL import Image

from . import glyphs
from .common import (BRASS, BRIGHT, BRONZE, INK, IRON, OAK, SLATE, SOOT, STONE, TALLOW, VERD, Canvas, Noise, clamp,
                     fractal, mix, pick, ramp, rgb, save)


# ---------------------------------------------------------------- frames and plates

def _rivet(c, cx, cy, r, tones, edge):
    """A cast dome: lit from the top left, sitting in its own dark ring."""
    for y in range(cy - r - 2, cy + r + 3):
        for x in range(cx - r - 2, cx + r + 3):
            d = math.hypot(x - cx, y - cy)
            if d <= r + .35:
                c.set(x, y, pick(tones, .56 - (x - cx + y - cy) / (2.6 * r)))
            elif d <= r + 1.3:
                c.set(x, y, edge)
    c.set(cx - 1, cy - 1, tones[-1])


# Tones across the moulding from the outside in: outline, bead, cove, bead, outline.
FRAME_OLD = [INK, BRONZE[6], BRONZE[4], BRONZE[2], VERD[2], VERD[4], VERD[1], BRONZE[5], BRONZE[3], INK]
FRAME_OLD_R = [INK, BRONZE[2], BRONZE[3], BRONZE[4], VERD[4], VERD[2], VERD[1], BRONZE[3], BRONZE[5], INK]
FRAME_LIT = [INK, BRIGHT[6], BRIGHT[4], BRIGHT[2], BRIGHT[1], BRIGHT[3], BRIGHT[1], BRIGHT[5], BRIGHT[3], INK]
FRAME_LIT_R = [INK, BRIGHT[2], BRIGHT[3], BRIGHT[4], BRIGHT[3], BRIGHT[1], BRIGHT[1], BRIGHT[3], BRIGHT[5], INK]


def frame(lit):
    n = 48
    c = Canvas(n).rect(1, 1, n - 2, n - 2, SLATE)
    tl, br = (FRAME_LIT, FRAME_LIT_R) if lit else (FRAME_OLD, FRAME_OLD_R)
    for i in range(len(tl)):
        a, b = i + 1, n - 2 - i
        c.frame(a, a, b, b, tl[i], br[i])
    c.frame(11, 11, n - 12, n - 12, SOOT, mix(SLATE, STONE, .5))
    c.frame(12, 12, n - 13, n - 13, mix(SOOT, SLATE, .5), SLATE)
    # Corner bosses stand proud of the moulding, so the silhouette is not a plain rectangle.
    tone = BRIGHT if lit else BRONZE
    for x0 in (0, n - 15):
        for y0 in (0, n - 15):
            c.rect(x0, y0, x0 + 14, y0 + 14, INK)
            for k in ((0, 0), (14, 0), (0, 14), (14, 14)):
                c.px.pop((x0 + k[0], y0 + k[1]), None)
            c.rect(x0 + 1, y0 + 1, x0 + 13, y0 + 13, tone[4])
            c.frame(x0 + 1, y0 + 1, x0 + 13, y0 + 13, tone[6], tone[2])
            c.frame(x0 + 2, y0 + 2, x0 + 12, y0 + 12, tone[5], tone[3])
            c.frame(x0 + 3, y0 + 3, x0 + 11, y0 + 11, tone[1] if lit else VERD[1], tone[5] if lit else VERD[4])
            c.rect(x0 + 4, y0 + 4, x0 + 10, y0 + 10, tone[2] if lit else VERD[2])
            _rivet(c, x0 + 7, y0 + 7, 3, tone[2:], INK)
            for k in ((1, 1), (13, 1), (1, 13), (13, 13)):
                c.set(x0 + k[0], y0 + k[1], INK)
    return c.image()


def plate(kind):
    n = 24
    tones, field = {
        "": ([BRONZE[6], BRONZE[4], BRONZE[2], VERD[2]], [rgb("#231d17"), rgb("#2e261d")]),
        "lit": ([BRIGHT[6], BRIGHT[4], BRIGHT[3], BRIGHT[2]], [rgb("#3f2d1c"), rgb("#553d24")]),
        "off": ([IRON[4], IRON[3], IRON[2], IRON[1]], [rgb("#161a19"), rgb("#1e2321")]),
    }[kind]
    c = Canvas(n).rect(0, 0, n - 1, n - 1, INK)
    c.frame(1, 1, n - 2, n - 2, tones[0], tones[2])
    c.frame(2, 2, n - 3, n - 3, tones[1], tones[1])
    c.frame(3, 3, n - 4, n - 4, tones[3], tones[1])
    c.rect(4, 4, n - 5, n - 5, field[0])
    c.frame(4, 4, n - 5, n - 5, mix(field[0], "#000000", .4), field[1])
    # Stepped corners with a pin through each.
    for fx in (0, 1):
        for fy in (0, 1):
            def p(x, y, col, fx=fx, fy=fy):
                q = (n - 1 - x if fx else x, n - 1 - y if fy else y)
                if col is None:
                    c.px.pop(q, None)
                else:
                    c.set(q[0], q[1], col)
            up, side = tones[2 if fy else 0], tones[2 if fx else 0]
            for x, y in ((0, 0), (1, 0), (0, 1)):
                p(x, y, None)
            for x, y in ((1, 1), (2, 0), (0, 2)):
                p(x, y, INK)
            p(2, 1, up), p(1, 2, side)
            for x, y in ((2, 2), (3, 2), (2, 3), (4, 3), (3, 4)):
                p(x, y, tones[1])
            p(3, 3, tones[0]), p(4, 4, tones[2])
            p(5, 4, tones[3]), p(4, 5, tones[3]), p(5, 5, mix(field[0], "#000000", .4))
    return c.image()


def trough():
    c = Canvas(24, 12).rect(0, 0, 23, 11, INK)
    c.frame(1, 1, 22, 10, BRONZE[6], BRONZE[2])
    c.frame(2, 2, 21, 9, BRONZE[4], BRONZE[4])
    c.rect(3, 3, 20, 8, SOOT)
    c.frame(3, 3, 20, 8, "#050606", STONE)
    for x, y in ((0, 0), (23, 0), (0, 11), (23, 11)):
        c.px.pop((x, y))
    for x, y in ((1, 1), (22, 1), (1, 10), (22, 10)):
        c.set(x, y, INK)
    for x, y in ((2, 2), (21, 2), (2, 9), (21, 9)):
        c.set(x, y, VERD[3])
    return c.image()


def sheet(rim):
    """Black rubbing paper with a deckled edge. `rim` is only the edge, fading inwards, to lay over whatever is drawn on it."""
    n = 64
    c = Canvas(n)
    mid, fine, tear = Noise("sheet", n, 4), Noise("sheet-f", n, 1), Noise("sheet-t", n, 4)
    paper = ramp("#0f0f0d", "#11110f", "#141311", "#181613")

    def px(x, y):
        d = min(x, y, n - 1 - x, n - 1 - y) - tear(x, y) * 2.6
        if d < 0:
            return None
        if d < 1:
            return "#4a4132"
        if d < 2:
            return "#2a251d"
        return pick(paper, mid(x % 32, y % 32) * .4 + fine(x % 32, y % 32) * .6)
    for y in range(n):
        for x in range(n):
            col = px(x, y)
            if col is None:
                continue
            d = min(x, y, n - 1 - x, n - 1 - y)
            a = 255 if not rim or d < 4 else int(255 * clamp(1 - (d - 3) / 9.0) ** 1.4)
            if a > 0:
                c.set(x, y, col, a)
    return c.image()


def nail():
    """A bronze nail seen from the front, for pinning paper up."""
    c = Canvas(9)
    _rivet(c, 4, 4, 2, BRONZE[2:], INK)
    return c.image()


def beam():
    """Oak headstock. Grain wraps every 64 pixels; one bolted iron strap to a length."""
    c = Canvas(64, 16)
    grain, fine = Noise("beam", 64, 8), Noise("beam-f", 64, 2)
    level = [0, 4, 3, 3, 2, 3, 3, 2, 3, 2, 2, 1, 2, 1, 1, 0]

    def wood(x, y):
        if y in (0, 15):
            return INK
        if y == 1:
            return OAK[5]
        # Long streaks: the noise is sampled much taller than it is wide.
        v = grain(x, y * 7) + (fine(x // 3 * 2, y * 9) - .5) * .5
        return OAK[max(0, min(5, level[y] + (1 if v > .72 else -1 if v < .30 else 0)))]
    c.each(wood)
    for kx, ky in ((29, 6), (52, 10)):
        c.art(kx - 3, ky - 2, [".11111.", "1033301", "1030301", "1033301", ".11111."], {"0": OAK[0], "1": OAK[1], "3": OAK[3]})
    for x in (8,):
        c.rect(x - 1, 0, x + 8, 15, INK).rect(x, 1, x + 7, 14, IRON[3])
        c.rect(x, 1, x, 14, IRON[5]).rect(x + 7, 1, x + 7, 14, IRON[1])
        c.rect(x, 1, x + 6, 1, IRON[6]).rect(x, 14, x + 7, 14, IRON[1])
        for y in (3, 9):
            c.art(x + 2, y, [".00.", "0540", "0420", ".00."], {"0": IRON[0], "5": IRON[6], "4": IRON[4], "2": IRON[2]})
        for px, py in ((x + 5, 8), (x + 1, 12), (x + 6, 2)):
            c.set(px, py, "#5a3a26")
    return c.image()


def rule():
    """Bell rope lying flat with the woollen sally in the middle, thinning to nothing at both ends."""
    c = Canvas(128, 8)
    hemp = ramp("#3a2e20", "#6b573c", "#978059", "#c4ab7c")
    dark, green, white = ramp("#101917", "#1b2c28", "#2a443d"), VERD[1:4], ramp("#7d745f", "#a89d83", "#d3c9b0")
    stripes = [dark] * 6 + [white] * 2 + [green] * 6 + [white] * 2
    for x in range(128):
        d = abs(x - 63.5)
        if d <= 24:
            h = 3 if d <= 22 else 2
            for y in range(4 - h, 4 + h):
                t = 2 if y < 6 - h else 1 if y < 2 + h else 0
                # Tufts: broken by a pixel here and there so it reads as wool, not paint.
                if (x * 7 + y * 3) % 11 == 0:
                    t = max(0, t - 1)
                c.set(x, y, stripes[(x + y // 2) % 16][t])
            c.set(x, 3 - h, INK), c.set(x, 4 + h, INK)
        else:
            a = 255 if d < 44 else 190 if d < 52 else 120 if d < 58 else 60
            k = x % 4
            c.set(x, 3, hemp[[3, 3, 2, 1][k]], a), c.set(x, 4, hemp[[2, 1, 0, 1][k]], a)
            c.set(x, 2, INK, a), c.set(x, 5, INK, a)
    return c.image()


# ---------------------------------------------------------------- bells

def _curve(knots, y):
    """Smooth curve through (y, half width) knots."""
    if y <= knots[0][0]:
        return knots[0][1]
    for i in range(len(knots) - 1):
        (y0, w0), (y1, w1) = knots[i], knots[i + 1]
        if y <= y1:
            m0 = (w1 - knots[i - 1][1]) / (y1 - knots[i - 1][0]) if i else (w1 - w0) / (y1 - y0)
            m1 = (knots[i + 2][1] - w0) / (knots[i + 2][0] - y0) if i + 2 < len(knots) else (w1 - w0) / (y1 - y0)
            h = float(y1 - y0)
            t = (y - y0) / h
            return ((2 * t ** 3 - 3 * t ** 2 + 1) * w0 + (t ** 3 - 2 * t ** 2 + t) * h * m0
                    + (-2 * t ** 3 + 3 * t ** 2) * w1 + (t ** 3 - t ** 2) * h * m1)
    return knots[-1][1]


class Bell:
    """Front elevation of a bell. Rows are heights on the flat profile; `sag` bows them as rings on a round body."""

    def __init__(self, n, cx, top, shoulder, lip, knots, wires, band, sag):
        self.n, self.cx, self.top, self.shoulder, self.lip = n, cx, top, shoulder, lip
        self.knots, self.wires, self.band, self.sag = knots, wires, band, sag

    def half(self, y):
        return _curve(self.knots, y)

    def dip(self, x, y):
        k = clamp((y - self.shoulder) / float(self.lip - self.shoulder))
        u = (x - self.cx) / max(self.half(y), 1)
        return k * self.sag * max(0, 1 - u * u)

    def body(self, x, y):
        """None outside, else (u across -1..1, flat height)."""
        v = y - self.dip(x, min(y, self.lip))
        if v < self.shoulder or v > self.lip:
            return None
        u = (x - self.cx) / (self.half(v) + .5)
        return (u, v) if abs(u) <= 1 else None

    def tone(self, u, v):
        """Cylinder shading in hard bands: bright left of centre, dark right side with a thin bounce light."""
        for edge, t in ((-.88, .42), (-.66, .66), (-.40, .92), (-.02, .74), (.34, .58), (.64, .42), (.90, .26), (9, .36)):
            if u < edge:
                break
        k = (v - self.shoulder) / float(self.lip - self.shoulder)
        return t + (.12 if k < .10 else 0) + (.10 * (1 - abs(u)) if k > .80 else 0)


SMALL = Bell(64, 32, 3, 13, 54, [(13, 6), (15, 11), (19, 14.5), (25, 15.7), (36, 16.6), (42, 18.2), (48, 21.5), (52, 25), (54, 25.6)],
             (16, 23, 43, 46), (19, 21), 2.2)
LARGE = Bell(96, 48, 3, 17, 88, [(17, 9), (20, 18), (26, 23.5), (35, 25.5), (54, 27.2), (67, 30), (78, 35.5), (85, 42), (88, 43)],
             (22, 34, 68, 72, 82), (25, 31), 3.4)


def _crown(bell, tones, green):
    """Canons: a middle loop flanked by two leaning ones, all rooted in the argent above the shoulder."""
    c = Canvas(bell.n)
    cx, top, base = bell.cx, bell.top, bell.shoulder + 1
    k = (base - top) / 11.0

    def strap(points, width, shift):
        """A thick stroke along a polyline, lit on its upper left."""
        for i in range(len(points) - 1):
            (x0, y0), (x1, y1) = points[i], points[i + 1]
            for s in range(41):
                x, y = cx + (x0 + (x1 - x0) * s / 40.0) * k, top + (y0 + (y1 - y0) * s / 40.0) * k
                for dy in range(-3, 4):
                    for dx in range(-3, 4):
                        if math.hypot(dx, dy) <= width * k * .5 + .2:
                            col = pick(tones[1:], .62 - (dx + dy) * .16 / k + shift)
                            p = (int(round(x)) + dx, int(round(y)) + dy)
                            old = c.px.get(p)
                            if old is None or sum(col) > sum(old[:3]):
                                c.set(p[0], p[1], col)
    strap([(-3.2, 11), (-7.6, 7.2), (-7.2, 3.6), (-4.6, 3.0), (-2.8, 5.4)], 1.9, -.12)
    strap([(3.2, 11), (7.6, 7.2), (7.2, 3.6), (4.6, 3.0), (2.8, 5.4)], 1.9, -.26)
    strap([(-2.7, 11), (-2.7, 2.6), (-1.2, .9), (1.2, .9), (2.7, 2.6), (2.7, 11)], 2.3, 0)
    for x, y in list(c.px):
        if (x + 1, y) not in c.px and (x, y - 1) in c.px and (x * 5 + y * 3) % 5 == 0:
            c.set(x, y, green)
    return c


CAST = {
    "C": ["###", "#..", "#..", "#..", "#..", "###"], "O": ["###", "#.#", "#.#", "#.#", "#.#", "###"],
    "M": ["##.##", "#.#.#", "#.#.#", "#.#.#", "#...#", "#...#"], "E": ["###", "#..", "##.", "#..", "#..", "###"],
    "D": ["##.", "#.#", "#.#", "#.#", "#.#", "##."], "W": ["#...#", "#...#", "#.#.#", "#.#.#", "#.#.#", ".#.#."],
    "T": ["###", ".#.", ".#.", ".#.", ".#.", ".#."], "L": ["#..", "#..", "#..", "#..", "#..", "###"],
    "N": ["#..#", "##.#", "##.#", "#.##", "#.##", "#..#"], " ": ["."] * 6,
}


CAST_SMALL = {"T": ["###", ".#.", ".#."], "O": ["###", "#.#", "###"], "L": ["#.", "#.", "##"], "+": ["...", ".#.", "..."]}


def _lettering(bell):
    """The great bell says COME DOWN. The small ones have room for one word, between stops."""
    y0, y1 = bell.band
    glyphs_ = [CAST[ch] for ch in "COME DOWN"] if y1 - y0 >= 5 else [CAST_SMALL[ch] for ch in "+TOLL+"]
    x = int(round(bell.cx - (sum(len(g[0]) + 1 for g in glyphs_) - 1) / 2.0))
    out = {}
    for g in glyphs_:
        dip = int(round(bell.dip(x + len(g[0]) / 2.0, y0)))
        for y, row in enumerate(g):
            for i, ch in enumerate(row):
                if ch == "#":
                    out[(x + i, y0 + y + dip)] = 1
        x += len(g[0]) + 1
    return out


def draw_bell(bell, tones=BRONZE, green=VERD, patina=1.0, seed="bell", medal=0):
    c = Canvas(bell.n)
    stain = fractal(seed + "-p", 128, (16, 8, 4), (3, 2, 1))
    letters = _lettering(bell)
    for y in range(bell.n):
        for x in range(bell.n):
            b = bell.body(x, y)
            if not b:
                continue
            u, v = b
            t, row, s = bell.tone(u, v), int(round(v)), stain(x, y)
            col = pick(tones[1:], t)
            if row in bell.wires:
                col = pick(tones[1:], t + .26)
            elif row - 1 in bell.wires:
                # The recess under each wire holds shadow, and green where nobody rubs it.
                col = pick(green[1:6], t * .8) if s > .62 - .28 * patina else pick(tones, t * .45)
            elif row - 2 in bell.wires and s > .74 - .28 * patina:
                col = pick(green[1:6], t)
            elif bell.band[0] - 1 <= row <= bell.band[1] + 1:
                col = pick(tones[1:], t + .22) if (x, y) in letters else pick(green[:5], t * .8) if patina > .3 else pick(tones, t * .5)
            elif s > .84 - .16 * patina + (.10 if abs(u) < .55 else 0):
                col = pick(green[1:6], t)
            c.set(x, y, col)
    if medal:
        # The founder's medallion: a sunk disc, dark enough that a patron's crest reads on it.
        for y in range(34 - medal - 1, 34 + medal + 2):
            for x in range(32 - medal - 1, 32 + medal + 2):
                d, lit = math.hypot(x - 32, y - 34), x + y < 66
                if d <= medal - 1.2:
                    c.set(x, y, tones[2] if d > medal - 2.4 and lit else mix(tones[2], tones[3], .45))
                elif d <= medal - .2:
                    c.set(x, y, tones[0] if lit else tones[5])
                elif d <= medal + .8:
                    c.set(x, y, tones[6] if lit else tones[2])
    # Lip: a worn bright edge where the metal is thickest, then the shadow under it.
    for x in range(bell.n):
        ys = [y for y in range(bell.n) if (x, y) in c.px]
        if ys and bell.body(x, ys[-1])[1] > bell.lip - 2:
            t = bell.tone((x - bell.cx) / bell.half(bell.lip), bell.lip)
            c.set(x, ys[-1], tones[1])
            c.set(x, ys[-1] - 1, pick(tones[2:], t - .15))
            c.set(x, ys[-1] - 2, pick(tones[2:], t + .3))
    return _crown(bell, tones, green[4]).paste(c)


def clapper():
    c = Canvas(64)
    # Shank runs up behind the bell so a swing never shows its end.
    c.rect(31, 36, 33, 56, IRON[3]).rect(31, 36, 31, 56, IRON[4]).rect(33, 36, 33, 56, IRON[1])
    for y in range(52, 64):
        for x in range(24, 41):
            if math.hypot(x - 32, y - 57) <= 4.4:
                c.set(x, y, pick(IRON[1:], .62 - (x - 32 + y - 57) / 11.0))
    # The ball is worn bright on the side that strikes.
    for x, y in ((29, 55), (30, 54), (29, 56), (30, 55)):
        c.set(x, y, BRASS if (x, y) == (30, 54) else BRONZE[6])
    c.rect(31, 61, 33, 62, IRON[2]).set(31, 61, IRON[4])
    return c.outline(INK)


def _castings():
    """Which casting (0..4) each part of the great bell belongs to. Breaks are jagged, like struck bronze."""
    r = random.Random("riftfall-breaks")

    def jag(amount, step):
        pts = [r.uniform(-amount, amount) for _ in range(40)]
        return lambda t: pts[int(t // step) % 40] + (pts[(int(t // step) + 1) % 40] - pts[int(t // step) % 40]) * (t % step / step)
    a, b, d, e, f = jag(3.5, 5), jag(3.5, 6), jag(4, 6), jag(3, 5), jag(2.5, 4)

    def piece(x, y):
        if y < 38 - (x - 48) * .36 + a(x) and x < 62 + b(y):
            return 0
        if y < 50 + a(x + 20) + (x - 48) * .12:
            return 1
        if x < 45 + d(y) + (y - 50) * .15:
            return 2
        if x < 70 + e(y) - (y - 50) * .35 or y < 62 + f(x):
            return 3
        return 4
    return piece


def great_bell(done):
    """`done` castings are in place. Missing metal is only the founder's chalk line on the wall."""
    piece = _castings()
    old = draw_bell(LARGE, BRONZE, VERD, 1.5, "great")
    mid = draw_bell(LARGE, BRONZE, VERD, .45, "great")
    new = draw_bell(LARGE, BRIGHT, VERD, 0, "great")
    rung = draw_bell(LARGE, ramp("#2b1d13", "#54391f", "#7a5530", "#a87a48", "#c99a5c", "#e2ba78", "#f0cf8a"), VERD, .2, "great")
    whole = set(old.px)
    c = Canvas(96)
    for p in sorted(whole):
        s = piece(*p)
        if s <= done:
            src = rung if done == 4 else new if s == done and s else old if s == 0 else mid
            c.px[p] = src.px.get(p, old.px[p])
    for x, y in list(c.px):
        # Where castings meet, the join shows as a poured seam.
        if any((x + dx, y + dy) in c.px and piece(x + dx, y + dy) != piece(x, y) for dx, dy in ((1, 0), (0, 1))):
            c.set(x, y, BRONZE[2] if done < 4 else BRIGHT[6])
    solid = set(c.px)
    for x, y in sorted(solid):
        # Broken edges have thickness: a pale fresh fracture facing down and right.
        for dx, dy in ((-1, 0), (0, -1), (1, 0), (0, 1)):
            q = (x + dx, y + dy)
            if q in whole and q not in solid:
                c.set(x, y, BRONZE[1] if dx + dy < 0 else BRIGHT[4])
    c.outline(INK)
    for x, y in sorted(whole):
        if (x, y) not in c.px and (x + y) % 5 < 3 and any((x + dx, y + dy) not in whole for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))):
            c.set(x, y, "#6d7a72", 200)
    return c


# ---------------------------------------------------------------- crests and room marks: white to grey so they tint

CRESTS = [
    # EMBER, the Curfew: a domed fire-cover with a flame under it.
    """
......####......
....########....
...###-----==...
..###-------==..
..##---------=..
.##----------==.
.##############.
.===========.==.
................
.......#........
.......##...#...
...#..###..##...
...##.####.##...
...#####-####...
....###--###....
.....######.....""",
    # FROST, the Passing Bell: nine strokes, the ninth longer. Eight fit in two rows; nine in one row would touch.
    """
................
##.##.##.##..###
#=.#=.#=.#=..##=
#=.#=.#=.#=..##=
#=.#=.#=.#=..##=
#=.#=.#=.#=..##=
==.==.==.==..##=
.............##=
.............##=
##.##.##.##..##=
#=.#=.#=.#=..##=
#=.#=.#=.#=..##=
#=.#=.#=.#=..##=
#=.#=.#=.#=..##=
==.==.==.==..===
................""",
    # STORM: a bolt broken in half.
    """
.......######...
......#####=....
.....#####=.....
....#####=......
...########.....
...==####=......
....###=........
...##=.....##...
...=.....###=...
........####....
.......######...
.......==##=....
.........#=.....
........#=......
........=.......
................""",
    # BLOOD, the Alarm: a bell seen from below, mouth open, dripping.
    """
.....######.....
...##########...
..###------###..
.##----------##.
.##---####---##.
##---##..##---##
##---#.##.#---##
##---#.##.#---##
##---##..##---##
.##---####---##.
.##----------##.
..###------###..
...==######==...
.....#=..=#.....
.....#....=.....
.....=..........""",
    # VOID, the Muffled Bell: a clapper wrapped in cloth and tied.
    """
.......##.......
.......#=.......
.......#=.......
.......#=.......
....##.#=.##....
.....######=....
......####=.....
......====......
.....######.....
...####--###=...
..###--###--#=..
..#--###--##==..
..###---###-#=..
..=#--###--#==..
...==#####===...
.....======.....""",
    # STONE, the Tenor: a squat, wide bell.
    """
................
.....######.....
.....#=..#=.....
...##########...
..###-------==..
..##---------=..
..============..
..##---------=..
..##---------=..
.###---------==.
.##-----------=.
###------------=
###############=
===============.
......####......
.......==.......""",
]

ROOMS = [
    # START: a doorway with a stair going down
    """
...######...
..##====##..
.##......##.
.#=......#=.
.#=##....#=.
.#=##....#=.
.#=####..#=.
.#=####..#=.
.#=######.=.
.#=######.=.
.##########.
.==========.""",
    # COMBAT: crossed blades
    """
##........##
###......##=
.###....##=.
..###..##=..
...#####=...
....###=....
....####....
#..##=###..#
.###=..###=.
..##....##..
.####..####.
##..#..#..##""",
    # ELITE: a maul, the heavy sort of trouble
    """
.##########.
############
##--------#=
##--------#=
###########=
.==========.
....###=....
....###=....
....###=....
....###=....
....###=....
....====....""",
    # TREASURE: an ironbound chest
    """
..########..
.##------##.
##--------#=
##--------#=
############
====#..#====
##--#..#--#=
##--####--#=
##---==---#=
##--------#=
###########=
.==========.""",
    # SHOP: a pair of scales
    """
.....##.....
.....#=.....
.##########.
.#=..#=..#=.
#.#..#=.#.#.
#.#..#=.#.#.
####.#=.####
.==..#=..==.
.....#=.....
.....#=.....
...######...
..========..""",
    # REST: a font
    """
............
.##########.
#..........#
############
#----------=
.#--------=.
..#######=..
....###=....
....###=....
....###=....
..########..
.##########=""",
    # EVENT: a rope hook with nothing on it, which is also a question
    """
...######...
..########..
.###==.###=.
.##=....##=.
.==.....##=.
.......###=.
.....####=..
.....##==...
.....##=....
......==....
.....##=....
.....##=....""",
    # FORGE: a crucible over coals
    """
..########..
.#-------#=.
.##########.
..#######=..
..#######=..
...#####=...
....===.....
............
..#..#...#..
.##.###.##..
############
.==========.""",
    # SECRET: a wall with one stone pulled out
    """
####.#######
####.######=
====.=======
###......###
###......##=
===......===
#######.####
#######.###=
=======.====
###.########
###.#######=
===.========""",
    # EXIT: down, into the hole
    """
.....##.....
.....##=....
.....##=....
..#..##=.#..
..##.##=##=.
...######=..
....####=...
.....##=....
##....=...##
###......###
.##########=
..=========.""",
    # BOSS: the bell
    """
....####....
....#=.#....
...######...
..#######=..
..#######=..
..#######=..
..#######=..
.#########=.
.#########=.
###########=
===========.
.....##.....""",
]


def marks(rows, n):
    im = Image.new("RGBA", (len(rows) * n, n), (0, 0, 0, 0))
    key = {"#": "#ffffff", "-": "#b9b9b9", "=": "#858585"}
    for i, art in enumerate(rows):
        lines = art.split("\n")[1:]
        assert len(lines) == n and all(len(r) == n for r in lines), (i, len(lines), [len(r) for r in lines])
        im.paste(Canvas(n).art(0, 0, lines, key).image(), (i * n, 0))
    return im


def write():
    save(frame(False), "gui", "frame.png")
    save(frame(True), "gui", "frame_lit.png")
    for k in ("", "lit", "off"):
        save(plate(k), "gui", "plate%s.png" % ("_" + k if k else ""))
    save(trough(), "gui", "trough.png")
    save(beam(), "gui", "beam.png")
    save(sheet(False), "gui", "sheet.png")
    save(sheet(True), "gui", "sheet_rim.png")
    save(nail(), "gui", "nail.png")
    save(rule(), "gui", "rule.png")
    save(draw_bell(SMALL, patina=.7, medal=11).outline(INK).image(), "gui", "bell.png")
    save(clapper().image(), "gui", "clapper.png")
    for i in range(5):
        save(great_bell(i).image(), "gui", "great_bell_%d.png" % i)
    save(marks(CRESTS, 16), "gui", "crests.png")
    save(marks(ROOMS, 12), "gui", "rooms.png")
    save(glyphs.sheet(), "gui", "title.png")
