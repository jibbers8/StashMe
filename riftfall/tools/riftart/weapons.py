"""The eleven weapons. Parish iron, bronze, bone and wood; a patron's colour only where the magic sits."""
import math

from PIL import Image

from .common import BONE, BRIGHT, BRONZE, FIRE, IRON, OAK, TALLOW, ramp, rgb, save

STEEL = ramp("#3b433f", "#66706a", "#98a096", "#d3d6c9", "#f4f2e4")
WOOD = ramp("#2a1c12", "#4c3420", "#6f5030", "#94703f")
METAL = ramp("#5a3d22", "#8a6236", "#c4935a", "#f0cf8a")
FROST, STORM, EMBER, VOID = rgb("#9ccbd9"), rgb("#e9cf5b"), rgb("#e8743b"), rgb("#8a7bb0")
DARK = "#120f0c"


class Sprite:
    """16x16 canvas. Coordinates a (along the bottom-left to top-right diagonal, -13..13) and
    b (across it, negative is up-left) make diagonal weapons easy to describe."""

    def __init__(self):
        self.px = {}

    def set(self, x, y, c):
        if 0 <= x < 16 and 0 <= y < 16:
            self.px[(x, y)] = rgb(c)

    def shade(self, fn):
        for y in range(1, 15):
            for x in range(1, 15):
                c = fn(x - y, x + y - 15)
                if c is not None:
                    self.px[(x, y)] = rgb(c)

    def art(self, x0, y0, rows, key):
        for y, row in enumerate(rows):
            for x, ch in enumerate(row):
                if ch in key:
                    self.set(x0 + x, y0 + y, key[ch])

    def outline(self, c=DARK):
        edge = set()
        for (x, y) in self.px:
            for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                p = (x + dx, y + dy)
                if p not in self.px and 0 <= p[0] < 16 and 0 <= p[1] < 16:
                    edge.add(p)
        for p in edge:
            self.px[p] = rgb(c)

    def image(self):
        im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
        for p, c in sorted(self.px.items()):
            im.putpixel(p, c + (255,))
        return im


def haft(b, r=WOOD):
    return r[3] if b < 0 else r[1] if b > 0 else r[2]


def oathblade():
    """Verger's Blade: plain steel, bronze guard, leather grip."""
    s = Sprite()

    def f(a, b):
        if a >= -3 and abs(b) <= (2 if a <= 9 else 1 if a <= 11 else 0):
            if b < 0:
                return STEEL[4] if b == -2 or a > 9 else STEEL[3]
            if b == 0:
                return STEEL[0] if a <= 5 else STEEL[2]
            return STEEL[1]
        if -6 <= a <= -4 and abs(b) <= 5 and (abs(b) < 4 or a > -6):
            return METAL[3] if b < -3 else METAL[2] if b < 1 else METAL[1]
        if -11 <= a <= -7 and abs(b) <= 1:
            return "#33241a" if a % 4 < 2 else "#5c4229"
        if a <= -12 and abs(b) <= 1:
            return METAL[2] if b <= 0 else METAL[0]
    s.shade(f)
    s.outline()
    return s


def worldsplitter():
    """Rood Axe: two iron bits, ground bright, on a bronze socket."""
    s = Sprite()
    bit = ramp("#262c2a", "#3d4541", "#59625c", "#7c857c")

    def f(a, b):
        u = abs(b)
        lo, hi = 3 - .85 * u, 5 + .55 * u
        if 2 <= u <= 8 and lo <= a <= min(hi, 13 - u):
            if u == 8:
                return STEEL[4] if b < 0 else STEEL[3]
            if u == 7:
                return STEEL[3] if b < 0 else STEEL[2]
            t = 2 if b < 0 else 1
            if a >= hi - 1.5:
                t += 1
            if a <= lo + 1.5:
                t -= 1
            return bit[t]
        if 1 <= a <= 8 and u <= 1:
            return METAL[1] if a % 3 else METAL[3]
        if 9 <= a <= 11 and u <= (1 if a < 11 else 0):
            return METAL[1] if a < 11 else METAL[2]
        if a < 1 and u <= 1:
            if a <= -12 or a in (-3, -4):
                return "#7a2a22" if b <= 0 else "#4d1a16"
            return haft(b)
    s.shade(f)
    s.outline()
    return s


def galebow():
    """Fowling Bow: yew with the pale sapwood outside, horn tips, waxed string."""
    s = Sprite()
    # String first so the limbs sit on top of it.
    for i in range(2, 14):
        s.set(i, 15 - i, TALLOW)
    s.art(0, 0, [
        "................",
        "...........BB...",
        ".......33332.BB.",
        ".....3322211.b1.",
        "....3221.....1..",
        "...R21..........",
        "...rK...........",
        "..RrR...........",
        "..321...........",
        "..321...........",
        "..321...........",
        "..321...........",
        "...1............",
        ".BB21...........",
        "..bb............",
        "................",
    ], {"1": "#5a3520", "2": "#94613a", "3": "#d6b27a", "B": BONE[5], "b": BONE[3], "R": METAL[2], "r": METAL[1], "K": "#33241a"})
    s.outline()
    return s


def twin_fangs():
    """Snuffers: a pair, bone handled, black at the tips from putting out candles."""
    s = Sprite()

    def f(a, b):
        c = b + 5 if b < 0 else b - 5
        if 0 <= a <= 8 and abs(c) <= (1 if a < 7 else 0):
            if a >= 7:
                return "#2a2624"
            return STEEL[4] if c < 0 else STEEL[2] if c == 0 else STEEL[1]
        if -2 <= a <= -1 and abs(c) <= 2:
            return METAL[3] if c < 0 else METAL[1]
        if -6 <= a <= -3 and abs(c) <= 1:
            return BONE[3] if a % 2 else BONE[5] if c < 0 else BONE[4]
        if -8 <= a <= -7 and abs(c) <= 1:
            return METAL[1]
    s.shade(f)
    s.outline()
    return s


def cinder_staff():
    """Long Taper: a lighting pole. Two bronze prongs, a stub of tallow, one live flame."""
    s = Sprite()

    def f(a, b):
        if a <= 3 and abs(b) <= 1:
            if a in (-1, 0, -8, -9):
                return METAL[3] if b < 0 else METAL[1]
            return haft(b)
    s.shade(f)
    s.art(7, 0, [
        ".....o..",
        "..2.oo..",
        ".32.oyo.",
        ".3.oyyo.",
        ".3.oyWyo",
        ".2.oWWyo",
        ".21.tWo.",
        ".122tT.1",
        "..12222.",
    ], {"o": FIRE[3], "y": FIRE[4], "W": FIRE[6], "t": BONE[5], "T": BONE[3], "1": METAL[0], "2": METAL[1], "3": METAL[2]})
    s.outline()
    return s


def storm_mace():
    """Clapper: the ball out of a bell, bronze lugs riveted round it. Bright where it strikes, a spark in the lugs."""
    s = Sprite()

    def shaft(a, b):
        if a <= 0 and abs(b) <= 1:
            if a <= -12 or a in (-6, -5):
                return METAL[2] if b <= 0 else METAL[0]
            return IRON[5] if b < 0 else IRON[2] if b > 0 else IRON[3]
    s.shade(shaft)
    s.art(5, 1, [
        "....3Y....",
        ".32.32.22.",
        ".2WWWSSs2.",
        "..WWSSSs..",
        "Y3WS4YSs22",
        "32SS32ss11",
        "..SSssdd..",
        ".1ssssdd1.",
        ".11.2Y.11.",
        "....11....",
    ], {"1": METAL[0], "2": METAL[1], "3": METAL[2], "Y": STORM, "4": "#fff6cf", "W": IRON[6], "S": IRON[5], "s": IRON[4], "d": IRON[2]})
    s.outline()
    return s


def frostbrand():
    """Cold Iron: a rasped black blade, rimed along the teeth."""
    s = Sprite()
    # Teeth raked towards the tip, staggered between the two sides.
    teeth = (1, 1, 2, 3, 4, 3)

    def f(a, b):
        w = min(teeth[(a + (3 if b < 0 else 0)) % 6], max(0, (13 - a) // 2))
        w = max(w, 1 if a < 11 else 0)
        if a >= -2 and abs(b) <= w:
            if abs(b) == w and w > 1 or a >= 11:
                return "#dcecee" if b < 0 or a >= 11 else FROST
            if b == 0:
                return IRON[2] if a < 9 else FROST
            return IRON[5] if b < 0 else IRON[3]
        if -5 <= a <= -3 and abs(b) <= 5:
            return IRON[5] if b < 0 else IRON[2]
        if -11 <= a <= -5 and abs(b) <= 1:
            return "#2b221c" if a % 4 < 2 else "#4a3b2e"
        if a <= -12 and abs(b) <= 1:
            return FROST if b <= 0 else IRON[4]
    s.shade(f)
    s.outline()
    return s


def soul_scythe():
    """Churchyard Scythe: worn ash snath, blade whetted thin."""
    s = Sprite()

    def shaft(a, b):
        if a <= 11 and abs(b) <= 1 and not (b == 1 and a > 9):
            if a in (-5, -6, 3, 4):
                return BONE[4] if b <= 0 else BONE[2]
            return haft(b)
    s.shade(shaft)
    s.art(0, 0, [
        "................",
        ".....2444444....",
        "...443333333KK..",
        "..44331111112KK.",
        ".4431.......KK..",
        ".431............",
        ".43.............",
        ".4..............",
        ".4..............",
    ], {"1": STEEL[0], "2": STEEL[1], "3": STEEL[2], "4": STEEL[4], "K": METAL[1]})
    s.set(13, 3, METAL[3])
    s.outline()
    return s


def gravehammer():
    """Sexton's Maul: a block of kerb stone in iron bands, still muddy."""
    s = Sprite()
    g = ramp("#474f4a", "#6a7269", "#8d9186", "#b9baaa")

    def f(a, b):
        u = abs(b)
        if -1 <= a <= 7 and u <= 6:
            if 3 <= u <= 4:
                return IRON[4] if b < 0 else IRON[1]
            if u >= 5:
                return g[3] if b < 0 else g[1]
            return g[3] if a >= 7 else g[0] if a <= 0 else g[2] if b < 1 else g[1]
        if a < -1 and u <= 1:
            if a <= -12 or a in (-3, -2):
                return METAL[1] if b <= 0 else METAL[0]
            return haft(b)
    s.shade(f)
    for x, y, c in ((13, 8, "#4e5c3a"), (12, 9, "#3d4a2e"), (11, 9, "#4a3524"), (13, 9, "#4a3524")):
        s.set(x, y, c)
    s.outline()
    return s


def void_repeater():
    """Muffled Rod: a crossbow of iron and dark wood with its bolt tied up in cloth so nobody hears it."""
    s = Sprite()
    cloth = ramp("#5d5a58", "#8f897f", "#c4bcab")

    def f(a, b):
        u = abs(b)
        if 9 <= a <= 13 and u <= (2 if a < 11 else 1 if a < 13 else 0):
            return VOID if a == 10 else cloth[2] if b < 0 else cloth[1] if b == 0 else cloth[0]
        if a <= 8 and u <= 1:
            if a in (1, 2, 3):
                return cloth[2] if b < 0 else cloth[1] if b == 0 else cloth[0]
            return OAK[4] if b < 0 else OAK[1] if b > 0 else OAK[3]
        limb = 7 - .5 * (u - 2)
        if 2 <= u <= 8 and abs(a - limb) <= 1.1:
            if u >= 8:
                return VOID
            return IRON[5 if a > limb else 4] if b < 0 else IRON[4 if a > limb else 2]
        if -13 <= a <= -9 and 2 <= b <= 3:
            return OAK[2]
    s.shade(f)
    s.outline()
    # The string goes on after the outline so the gap behind it stays open.
    for i in range(4, 9):
        for p in ((6, i), (4 + i, 9)):
            if p not in s.px:
                s.set(p[0], p[1], "#a89d83")
    return s


def starwand():
    """Vesper Wand: the first star out, cast in brass, on a bone handle."""
    s = Sprite()

    def shaft(a, b):
        if a <= 2 and abs(b) <= 1:
            if a in (-13, -12, -6, -5, 0, 1):
                return METAL[3] if b < 0 else METAL[1]
            return BONE[5] if b < 0 else BONE[2] if b > 0 else BONE[4]
    s.shade(shaft)
    s.art(5, 1, [
        "....4....",
        "....3....",
        "...432...",
        "443322211",
        ".4332221.",
        "..43221..",
        "..32211..",
        ".32..110.",
        ".2.....0.",
    ], {"0": BRONZE[3], "1": BRONZE[5], "2": BRIGHT[4], "3": BRIGHT[5], "4": BRIGHT[6]})
    s.set(9, 5, "#ffffff")
    s.set(8, 5, BRIGHT[6])
    s.outline()
    return s


WEAPONS = (oathblade, worldsplitter, galebow, twin_fangs, cinder_staff, storm_mace, frostbrand, soul_scythe, gravehammer, void_repeater, starwand)


def write():
    for w in WEAPONS:
        save(w().image(), "items", w.__name__ + ".png")
