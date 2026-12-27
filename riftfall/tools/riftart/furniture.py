"""Furniture and small things, one model for each entry of core/Furniture.java. Fronts look north; backs are at z = 16."""
import math
import os
import random
import re

from .common import (ASSETS, BONE, BRIGHT, BRONZE, CLAY, FIRE, INK, IRON, OAK, ROCK, SOOT, TALLOW, VERD, Canvas, Noise, clamp, fractal, mix, pick, ramp, rgb,
                     save, voronoi, write_json)
from .model import Model
from .stone import BOARD, BRICK, DAMP, FONT, PALE, PLATE, SILT, SLAG, WET, text, width

SRC = os.path.join(os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__)))), "src", "main", "java", "com", "riftfall")
SIDE = ("north", "south", "west", "east")
WOOL = ramp("#0d0f10", "#15191a", "#1f2526", "#2a3233", "#384142")
LEAF = ramp("#141b12", "#222d1a", "#334226", "#475a33", "#5f7343")
HIDE = ramp("#130d09", "#22170f", "#342318", "#483222", "#5f4430")
PAPER = ramp("#6d6148", "#958565", "#b8a882", "#d3c49d", "#e6dab6")
DEAL = ramp("#2b1f15", "#453222", "#614832", "#7c5e42", "#957553", "#ab8a65")


# ---------------------------------------------------------------- textures

def cloth():
    n = Noise("cloth", 16, 4)
    return Canvas(16).each(lambda x, y: pick(WOOL, .42 + (n(x, y) - .5) * .5 + (.18 if x % 5 == 0 else -.16 if x % 5 == 3 else 0) + ((x + y) % 2) * .05))


def leather():
    n = Noise("hide", 16, 4)
    return Canvas(16).each(lambda x, y: pick(HIDE, .5 + (n(x, y) - .5) * .7 + (.2 if y == 0 else -.25 if y > 13 else 0)))


def deal():
    n, m = Noise("deal", 16, 4), Noise("deal2", 16, 2)
    return Canvas(16).each(lambda x, y: DEAL[1] if x % 8 == 7 else pick(DEAL, .5 + (n(x * 3, y // 2) - .5) * .5 + (m(x * 5, y // 4) - .5) * .3 + (.1 if x % 8 == 0 else 0)))


def page():
    """An open ledger: columns of strokes, struck through in fives."""
    c = Canvas(16).rect(0, 0, 15, 15, PAPER[3]).rect(7, 0, 8, 15, PAPER[1]).rect(0, 0, 0, 15, PAPER[4]).rect(15, 0, 15, 15, PAPER[1])
    for y in range(2, 14, 3):
        for x in (1, 2, 3, 4, 5, 10, 11, 12, 13):
            if (x * 7 + y * 3) % 5:
                c.set(x, y, "#4b3d2c").set(x, y + 1, "#6b5a42")
    return c


def notice():
    c = Canvas(16)
    for x0, y0, x1, y1, t in ((1, 1, 7, 9, 3), (9, 3, 14, 12, 2), (3, 11, 8, 15, 4)):
        c.rect(x0, y0, x1, y1, PAPER[t]).rect(x0, y1, x1, y1, PAPER[t - 2]).rect(x1, y0, x1, y1, PAPER[t - 1])
        c.set((x0 + x1) // 2, y0, IRON[5])
        for y in range(y0 + 2, y1, 2):
            for x in range(x0 + 1, x1 - (y % 3)):
                c.set(x, y, "#5a4c38")
    c.rect(2, 3, 6, 3, "#3a2e20").rect(10, 5, 13, 5, "#7a2f24")
    c.px.pop((1, 9), None), c.px.pop((14, 12), None), c.px.pop((13, 12), None)
    return c


def hymns():
    """Painted board with slotted numbers. The last service had three hymns and did not reach the third."""
    c = Canvas(16).each(lambda x, y: OAK[2 if (x * 3 + y) % 7 else 1]).frame(0, 0, 15, 15, OAK[4], OAK[0])
    small = {"1": "010110010010111", "2": "110001010100111", "4": "101101111001001", "7": "111001010010010", "3": "110001010001110", "9": "111101111001110", "0": "111101101101111"}
    for y, word in ((2, "214"), (6, "90"), (10, "37")):
        c.rect(2, y - 1, 13, y + 4 - (y == 10), OAK[1])
        for i, ch in enumerate(word):
            for k, b in enumerate(small[ch]):
                c.set(2 + i * 4 + k % 3, y - 1 + k // 3, TALLOW if b == "1" else OAK[0])
    return c


def peal():
    """Gold leaf on black: one ringer to a line."""
    c = Canvas(32, 32).each(lambda x, y: "#14110d" if (x + y * 3) % 9 else "#1c1711")
    c.frame(0, 0, 31, 31, OAK[4], OAK[1]).frame(1, 1, 30, 30, OAK[3], OAK[2]).frame(2, 2, 29, 29, BRIGHT[2], BRIGHT[1])
    for i, y in enumerate((5, 9, 12, 15, 18, 21, 24, 27)):
        if y > 27:
            break
        a, b = (9, 22) if i == 0 else (5, 9)
        for x in range(a, b + 1):
            c.set(x, y, BRIGHT[4 if (x * 5 + y) % 4 else 3])
            if i == 0 and x % 3:
                c.set(x, y + 1, BRIGHT[2])
        if i:
            for x in range(12, 25 - i % 3 * 2):
                if (x + i * 3) % 6 != 5:
                    c.set(x, y, BRIGHT[3 if (x * 3 + y) % 5 else 5])
    return c


def banner():
    """The ringers' guild: six bells in a ring on faded green, rotted from the bottom. 16 wide, 32 long."""
    n, c = Noise("banner", 32, 4), Canvas(32)
    ground = ramp("#18241f", "#21322b", "#2b4138", "#355046")
    ends = [26, 28, 31, 29, 24, 22, 25, 30, 31, 27, 23, 26, 29, 31, 28, 25]
    for x in range(16):
        for y in range(ends[x]):
            c.set(x, y, pick(ground, .5 + (n(x, y) - .5) * .7 + (.15 if x % 6 == 0 else -.12 if x % 6 == 4 else 0) - y * .004))
    for x in range(16):
        for y in (1, 2):
            c.set(x, y, BRIGHT[3 if y == 1 else 2])
        c.set(x, 23, BRIGHT[2]) if ends[x] > 23 else None
    for x in (1, 14):
        for y in range(3, 23):
            c.set(x, y, BRIGHT[2])
    for i in range(6):
        a = math.pi * i / 3 + .5
        x, y = 7.5 + math.cos(a) * 3.9, 12.5 + math.sin(a) * 6
        for dx, dy, t in ((0, -1, 5), (0, 0, 4), (-1, 1, 4), (0, 1, 3), (1, 1, 2), (1, 0, 3), (-1, 0, 5)):
            c.set(int(round(x)) + dx, int(round(y)) + dy, BRIGHT[t])
    return c


def web():
    c = Canvas(16)
    for a in (0, .32, .68, 1.05, 1.4, 1.57):
        for r in range(0, 17):
            c.set(int(round(math.cos(a) * r)), int(round(math.sin(a) * r)), "#a9ada2", 150 if r > 3 else 200)
    for r in (4, 7, 11, 14):
        for i in range(30):
            a = i / 29.0 * 1.57
            k = r - .9 * math.sin((a * 5) % 1 * math.pi)
            c.set(int(round(math.cos(a) * k)), int(round(math.sin(a) * k)), "#8c9188", 110)
    return c


def roots():
    c, r = Canvas(16), random.Random("riftfall-roots2")
    for x0, n in ((1, 9), (3, 15), (5, 11), (7, 16), (8, 7), (10, 13), (12, 16), (14, 8)):
        x = float(x0)
        for y in range(n):
            c.set(int(x), y, ("#6d5a40", "#4f4030", "#3a2e22")[min(2, y // 5)])
            if y < n // 3:
                c.set(int(x) + 1, y, "#33281d")
            x = clamp(x + r.choice((-.6, 0, 0, .6)), 0, 15)
            if r.random() < .18:
                c.set(int(clamp(x + r.choice((-1, 1)), 0, 15)), y, "#4f4030")
    return c


def reeds():
    c = Canvas(16)
    for x, h, lean in ((2, 12, .1), (4, 15, -.05), (6, 10, .15), (8, 16, 0), (10, 13, .12), (12, 15, -.1), (14, 9, .05)):
        for y in range(h):
            c.set(int(x + lean * y), 15 - y, ("#2f3a22", "#48562f", "#66733e", "#87894e")[min(3, y * 4 // h)])
        if h > 12:
            for y in range(h - 5, h - 1):
                c.set(int(x + lean * y), 15 - y, "#4a3222" if y % 2 else "#5d4029")
    return c


def leaves():
    v, r = voronoi("wreath", 16, 26), Noise("wreath", 16, 2)
    def f(x, y):
        i, e = v(x, y)
        return LEAF[0] if e < .7 else "#7f2f2a" if i % 9 == 0 and e > 1.6 else pick(LEAF, .3 + (i % 5) * .14 + (r(x, y) - .5) * .2)
    return Canvas(16).each(f)


def coke():
    v, n = voronoi("coke", 16, 24), Noise("coke", 16, 2)
    return Canvas(16).each(lambda x, y: SLAG[0] if v(x, y)[1] < .6 else pick(ramp("#141212", "#211e1c", "#322d2a", "#494340"), (v(x, y)[0] % 4) / 4.0 + (n(x, y) - .5) * .5))


def silt():
    n = fractal("siltb", 16, (8, 4), (2, 1))
    return Canvas(16).each(lambda x, y: pick(SILT, .45 + (n(x, y) - .5) * .9))


def straw():
    c, r = Canvas(16).rect(0, 0, 15, 15, "#4b3c22"), random.Random("riftfall-straw")
    for _ in range(46):
        x, y, d, k = r.randrange(16), r.randrange(16), r.choice((-1, 0, 1)), r.choice(("#8f7a45", "#a98f54", "#c2a869", "#6f5d33"))
        for i in range(r.randrange(3, 7)):
            c.set((x + i) % 16, (y + i * d // 2) % 16, k)
    return c


def glass(head=False):
    """Leaded quarries, silted from outside. The lit ones are where the water is clear."""
    n = Noise("glass", 16, 4)

    def f(x, y):
        # Stone mullions left, right and in the middle.
        if x in (0, 15) or x == 7 or x == 8:
            return PALE[4] if x in (0, 7) else PALE[2]
        a, b = (x + y) % 5, (x - y) % 5
        if a == 0 or b == 0:
            return "#15191a"
        v = n(x, y) + (.18 if (x // 3 + y // 4) % 3 == 0 else 0)
        return pick(ramp("#1c3335", "#2b4b4b", "#456a66", "#76998d", "#b4cdba"), v)
    c = Canvas(16).each(f)
    if head:
        # Two lancets under a quatrefoil, cut from stone.
        for y in range(16):
            for x in range(16):
                i = x % 8 - 3.5
                arch = y > 7 and (abs(i) < 3.4 and y - 8 >= (abs(i) / 3.4) ** 2 * 6)
                eye = math.hypot(x - 7.5, y - 4) < 2.9
                if not arch and not eye:
                    c.set(x, y, pick(PALE, .56 + (n(x, y) - .5) * .5 - (.2 if y == 15 else 0)))
    return c


def ember():
    n = fractal("ember", 16, (8, 4), (1, 1))
    def f(x, y):
        d = math.hypot((x - 7.5) * .9, (y - 12) * .8)
        return pick(FIRE, clamp(.98 - d * .085 + (n(x, y) - .5) * .5, .05, .98))
    return Canvas(16).each(f)


def sally():
    """Wool worked into the rope where the hand goes: red, white and blue once."""
    c = Canvas(16)
    cols = [ramp("#5a201c", "#7c2f27", "#9a4436"), ramp("#a99e84", "#c9bfa3", "#e4dcc3"), ramp("#24333c", "#33474f", "#476069")]
    return c.each(lambda x, y: cols[((x + y) // 3) % 3][(x * 5 + y * 3) % 3])


def pattern():
    """Strickle boards: the outside of the bell and the inside, cut in deal."""
    c = Canvas(16)
    prof = [1.6, 2, 2.6, 3.1, 3.4, 3.6, 3.8, 4, 4.2, 4.5, 4.8, 5.2, 5.8, 6.6, 7.2, 7]
    n = Noise("pat", 16, 2)
    for y in range(16):
        for x in range(8):
            if 7 - x > prof[y] - 1.6:
                c.set(x, y, DEAL[1] if 7 - x < prof[y] - .4 else pick(DEAL, .5 + (n(x, y) - .5) * .5))
        for x in range(9, 16):
            if x - 9 < prof[y] * .9:
                c.set(x, y, DEAL[1] if x - 9 > prof[y] * .9 - 1.2 else pick(DEAL, .62 + (n(x, y) - .5) * .5))
    return c.set(2, 2, IRON[5]).set(11, 2, IRON[5])


def hour():
    """An hour plate, 32 across: twelve strokes and one hand, stopped."""
    c = Canvas(32)
    for y in range(32):
        for x in range(32):
            d = math.hypot(x - 15.5, y - 15.5)
            if d > 15.6:
                continue
            c.set(x, y, BRONZE[6] if d > 14.6 else BRONZE[2] if d > 13.6 else "#171b1a" if d > 6 else "#202523" if d > 5 else BRONZE[4] if d > 2 else BRIGHT[5])
    for i in range(12):
        a = i * math.pi / 6
        for r in range(8, 13):
            c.set(int(round(15.5 + math.sin(a) * r)), int(round(15.5 - math.cos(a) * r)), BRIGHT[5 if i % 3 == 0 else 3])
            if i % 3 == 0:
                c.set(int(round(15.5 + math.sin(a) * r + math.cos(a))), int(round(15.5 - math.cos(a) * r + math.sin(a))), BRIGHT[3])
    for r in range(-4, 12):
        for k in (-.5, .5):
            c.set(int(round(15.5 + math.sin(5.4) * r + k)), int(round(15.5 - math.cos(5.4) * r)), TALLOW if r > 9 else BRIGHT[6])
    return c


def lettered():
    c = Canvas(16).each(lambda x, y: pick(VERD[:5], Noise("let", 16, 4)(x, y)))
    c.rect(0, 2, 15, 2, BRONZE[6]).rect(0, 3, 15, 3, BRONZE[2]).rect(0, 12, 15, 12, BRONZE[6]).rect(0, 13, 15, 13, BRONZE[2])
    pts, _ = text("DEA", -1)
    for x, y in pts:
        c.set(x + 1, y + 5, VERD[0])
    for x, y in pts:
        c.set(x, y + 4, BRIGHT[4 if y < 4 else 3])
    return c


def head_stone(who):
    """A bell cut at the head of the stone and one word under it."""
    n = fractal("hs" + who, 16, (8, 4), (2, 1))
    c = Canvas(16).each(lambda x, y: pick(WET, clamp(.52 + (n(x, y) - .5) * .7 + (.2 if x == 1 else 0), 0, .98)))
    for x, y in ((7, 2), (8, 2), (6, 3), (9, 3), (6, 4), (9, 4), (5, 5), (10, 5), (5, 6), (6, 6), (7, 6), (8, 6), (9, 6), (10, 6), (7, 7)):
        c.set(x, y, WET[0])
    for y in (9, 11, 13):
        for x in range(3, 13 - (y == 13) * 3):
            if (x * 3 + y) % 5:
                c.set(x, y, WET[1])
    for x, y in ((2, 14), (3, 14), (2, 13), (12, 1), (13, 1), (13, 2), (4, 15), (5, 15)):
        c.set(x, y, "#3c5442")
    return c


TEXTURES = {"cloth": cloth, "leather": leather, "deal": deal, "page": page, "notice": notice, "hymns": hymns, "peal": peal, "banner": banner, "web": web, "roots": roots, "reeds": reeds,
            "leaves": leaves, "coke": coke, "siltheap": silt, "straw": straw, "glass": glass, "glass_head": lambda: glass(True), "ember": ember, "sally": sally, "pattern": pattern,
            "hour": hour, "lettered": lettered, "headstone": lambda: head_stone("a"), "headstone2": lambda: head_stone("b")}
CLEAR = ("notice", "banner", "web", "roots", "reeds", "pattern", "hour")

ALL = dict(oak="oak", beam="oak_beam", iron="iron", bronze="bronze", green="bronze_green", band="bronze_band", bright="bell_bright", brk="bronze_break", bell="bell", mouth="bell_mouth", ledge="bell_ledge",
           ash="ashlar", top="ashlar_top", c="candles", rope="rope", chain="chain", dark="dark", coals="coals", molten="molten", brick="brick", pot="crucible", mould="mould", gate="mould_top",
           cloth="cloth", hide="leather", deal="deal", page="page", notice="notice", hymns="hymns", peal="peal", banner="banner", web="web", roots="roots", reeds="reeds", leaf="leaves", coke="coke",
           silt="siltheap", straw="straw", glass="glass", glasshead="glass_head", ember="ember", sally="sally", pattern="pattern", hour="hour", let="lettered", head="headstone", head2="headstone2", water="water",
           s1="undercroft_step", s2="casting_step", s3="belfry_step", girder="girder")


def M(p="oak"):
    return Model(ALL[p], **ALL)


def flat(m, name, w, h, z, y=0, uv=(0, 0, 16, 16), rot=None, two=True):
    """A picture standing up, facing north. Mirrored behind so it does not read backwards."""
    u0, v0, u1, v1 = uv
    m.box((8 - w / 2.0, y, z), (8 + w / 2.0, y + h, z + .02), name, rot, {"north": [u0, v0, u1, v1], "south": [u1, v0, u0, v1]}, only=("north", "south") if two else ("north",))
    return m


def candle(m, x, z, y, h, s=2.2, u=0):
    side = {f: [u, 0, u + 4, min(16, h * 1.6)] for f in SIDE}
    m.box((x - s / 2, y, z - s / 2), (x + s / 2, y + h, z + s / 2), "c", uv=dict(side, up=[1, 5, 3, 7]), only=("up",) + SIDE)
    m.box((x - .2, y + h, z - .2), (x + .2, y + h + .7, z + .2), "c", uv={f: [12, 0, 13, 2] for f in SIDE}, only=SIDE)
    for w, a, b, v in ((.6, .5, 1.6, (4, 8)), (.35, 1.6, 2.7, (0, 4))):
        uv = {f: [8, v[0], 10, v[1]] for f in SIDE}
        uv["up"] = [8, v[0], 9, v[0] + 1]
        m.box((x - w, y + h + a, z - w), (x + w, y + h + b, z + w), "c", ("y", 45, (x, y, z)), uv, only=("up",) + SIDE, shade=False)
    return m


def little_bell(m, x, z, y, k=1.0, tex="bright"):
    """Three rings and a loop: enough of a bell at shelf size."""
    for r, a, b in ((1.7, 0, .8), (1.25, .8, 2), (.8, 2, 2.7)):
        m.box((x - r * k, y + a * k, z - r * k), (x + r * k, y + b * k, z + r * k), {"side": tex, "up": "ledge", "down": "mouth"}, uv={f: [4, 9, 8, 12] for f in SIDE})
    return m.box((x - .3 * k, y + 2.7 * k, z - .3 * k), (x + .3 * k, y + 3.6 * k, z + .3 * k), "bronze")


def books(m, x0, x1, y, z0, z1, seed):
    r, x = random.Random("riftfall-books-%s" % seed), x0
    while x < x1 - .8:
        w, h = r.choice((.9, 1.2, 1.6)), 3 + r.random() * 1.8
        if r.random() < .12:
            x += 1.2
            continue
        m.box((x, y, z0 + r.random()), (min(x1, x + w), y + h, z1), {"*": r.choice(("hide", "hide", "cloth")), "side": "hide", "up": "page"}, uv={"up": [1, 0, 2, 4]})
        x += w + .08
    return m


# ---------------------------------------------------------------- church

def pew():
    m = M()
    m.box((0, 5, 4), (16, 6, 11), {"side": "beam", "cap": "beam"}).box((0, 3, 10.6), (16, 13, 11.8), {"side": "oak", "cap": "beam"}).box((0, 12.6, 10.2), (16, 13.8, 12.2), "beam")
    for x in (0, 14.6):
        m.box((x, 0, 3.6), (x + 1.4, 9.2, 12), "oak").box((x, 9.2, 8.4), (x + 1.4, 14.6, 12), "oak")
        m.box((x - (.2 if x else 0), 14.6, 8.8), (x + 1.4 + (0 if x else .2), 15.6, 11.6), "beam")
    # A hymn book on the seat and a kneeler under it.
    m.box((9.5, 6, 6), (12, 6.8, 9.4), {"*": "hide", "side": "page"}, ("y", 22.5, (10.6, 6, 7.6)), {f: [1, 1, 4, 2] for f in SIDE})
    return m.box((3.6, 0, 4.4), (8.2, 1.8, 7.6), "cloth")


def pew_fallen():
    m = M()
    r = ("x", 22.5, (8, 0, 8))
    m.box((0, 1, 2), (16, 2.2, 13), {"side": "beam", "cap": "oak"}, r).box((0, 2.2, 11.4), (16, 8, 12.8), {"side": "beam", "cap": "beam"}, r)
    m.box((1.2, .6, 1), (2.8, 6.5, 12), "oak", r)
    m.box((11, 0, 0), (12.6, .9, 9), "beam", ("y", 45, (12, 0, 5)))
    return m.box((3, 0, 1), (4.2, .8, 7), "beam", ("y", -22.5, (4, 0, 4)))


def hymn_board():
    m = M()
    m.box((2, 1, 14.8), (14, 15, 15.8), {"*": "oak", "side": "oak", "north": "hymns"}, uv={"north": [0, 0, 16, 16]})
    m.box((1.4, 14.6, 14.4), (14.6, 15.8, 16), "beam").box((5, 15.8, 15), (11, 17.2, 16), "oak")
    return m.box((1.4, .2, 14.4), (14.6, 1.2, 16), "beam")


def peal_board():
    m = M()
    m.box((-7, -7, 14.7), (23, 23, 15.8), {"*": "oak", "side": "oak", "north": "peal"}, uv={"north": [0, 0, 16, 16]})
    m.box((-8, 23, 14.2), (24, 24.6, 16), "beam").box((0, 24.6, 14.6), (16, 26, 16), "oak")
    return m


def bell_shelf():
    m = M()
    for y in (2, 9):
        m.box((0, y, 10), (16, y + .9, 16), "beam")
        for x in (1, 14):
            m.box((x, y - 2.4, 13), (x + 1, y, 16), "oak").box((x, y - 1, 11), (x + 1, y, 13), "oak")
    for i, (x, k) in enumerate(((2.4, .9), (6.2, 1.1), (10.2, .8), (13.4, 1))):
        little_bell(m, x, 13, 2.9, k, "bright" if i % 2 else "green")
    for i, (x, k) in enumerate(((3, 1.2), (7.6, .9), (12.4, 1.3))):
        little_bell(m, x, 13, 9.9, k, "green" if i % 2 else "bright")
    # Price tags
    for x in (2, 6.6, 12):
        m.box((x, 7.8, 9.9), (x + 1.6, 9.4, 10), "page", uv={"north": [0, 0, 3, 3]}, only=("north",))
    return m


def book_shelf():
    m = M()
    m.box((0, 0, 15), (16, 16, 16), "oak")
    for x in (0, 15):
        m.box((x, 0, 9), (x + 1, 16, 15), "oak")
    for i, y in enumerate((0, 5.2, 10.4)):
        m.box((1, y, 9.4), (15, y + .7, 15), "beam")
        books(m, 1.2, 14.8, y + .7, 9.8, 15, i)
    return m.box((0, 15.3, 8.8), (16, 16, 16), "beam")


def coats():
    m = M()
    m.box((0, 13, 15), (16, 14.6, 16), "beam")
    for x in (2, 8, 14):
        m.box((x - .3, 12.4, 13.4), (x + .3, 13.4, 15), "iron")
    for x, w, h, t in ((3, 4.6, 11, "cloth"), (12.2, 4.4, 9.4, "hide")):
        m.box((x - w / 2, 12.8 - h, 12.2), (x + w / 2, 12.8, 15), t).box((x - w / 2 - 1.1, 5, 12.8), (x - w / 2, 12, 14.8), t).box((x + w / 2, 5, 12.8), (x + w / 2 + 1.1, 12, 14.8), t)
        m.box((x - 1.2, 12.4, 12.8), (x + 1.2, 13.8, 15), t)
    # A hat between them
    return m.box((6, 11.6, 12.4), (10, 12.2, 15.4), "cloth").box((6.9, 12.2, 13), (9.1, 14, 15), "cloth")


def boots():
    m = M("hide")
    for x, a in ((4.4, 0), (9, 22.5)):
        r = ("y", a, (x + 1.5, 0, 8)) if a else None
        m.box((x, 0, 4.4), (x + 3, .7, 11.6), "dark", r).box((x + .1, .7, 4.6), (x + 2.9, 2.8, 11.4), "hide", r).box((x + .2, 2.8, 7.8), (x + 2.8, 8, 11.3), "hide", r)
        m.box((x + .6, 8, 8.3), (x + 2.4, 8.02, 10.8), "dark", r, only=("up",))
    return m


def desk():
    m = M()
    for x in (.6, 13.6):
        for z in (4.6, 13.6):
            m.box((x, 0, z), (x + 1.8, 11, z + 1.8), "oak")
    m.box((0, 11, 4), (16, 12.4, 16), {"side": "beam", "cap": "beam"}).box((1, 8, 5), (15, 11, 15.4), "oak")
    m.box((7, 9, 4.8), (9, 10, 5.1), "bright")
    m.box((3, 12.4, 6.4), (11, 13.3, 12.6), {"*": "hide", "side": "page", "up": "page"}, uv=dict({f: [1, 1, 9, 2] for f in SIDE}, up=[0, 0, 16, 16]))
    m.box((11.8, 12.4, 6), (13.4, 13.8, 7.6), "dark").box((12.4, 13.8, 6.6), (12.8, 18, 7), "page", ("z", -22.5, (12.6, 13.8, 6.8)), {f: [0, 0, 1, 8] for f in SIDE})
    candle(m, 13.4, 13, 12.4, 3.4)
    return m.box((1, 12.4, 12.6), (4, 15.6, 15.4), {"*": "hide", "side": "hide", "up": "page"})


def stool():
    m = M()
    m.box((3.4, 7, 3.4), (12.6, 8.2, 12.6), {"side": "beam", "cap": "oak"})
    for x in (4, 10.6):
        for z in (4, 10.6):
            m.box((x, 0, z), (x + 1.4, 7, z + 1.4), "oak")
    return m.box((4.4, 2.6, 4.6), (5, 3.4, 11), "oak").box((11, 2.6, 4.6), (11.6, 3.4, 11), "oak")


def bench():
    m = M()
    m.box((0, 6.6, 4), (16, 8, 12), {"side": "beam", "cap": "beam"})
    for x in (1.6, 12.8):
        m.box((x, 0, 4.8), (x + 1.6, 6.6, 11.2), "oak")
    return m.box((2, 3, 7.4), (14, 4.2, 8.6), "beam")


def ladder():
    """Two blocks tall and leaning. The foot is out from the wall."""
    m = M()
    r = ("x", 22.5, (8, 0, 6))
    for x in (3, 11.6):
        m.box((x, 0, 5.4), (x + 1.4, 31.5, 6.8), "oak", r, {f: [2, 0, 3.4, 16] for f in SIDE})
    for y in range(2, 31, 4):
        m.box((4.4, y, 5.7), (11.6, y + .9, 6.5), "beam", r)
    return m


def bucket():
    m = M()
    m.octagon(0, 7, 3.6, "oak", (3, 10), cap=None).octagon(5.4, 6.2, 3.4, "oak", (3, 4), cap="water", capr=8)
    m.tube(6, 7.6, 4, .7, "oak", "oak", (3, 5), top="beam")
    for y in (1, 5):
        m.tube(y, y + .8, 3.85, .4, "iron", "iron", (0, 1))
    m.box((3.6, 7, 7.7), (4.2, 11, 8.3), "iron").box((11.8, 7, 7.7), (12.4, 11, 8.3), "iron")
    return m.box((3.6, 10.6, 7.6), (12.4, 11.3, 8.4), "iron")


def spades():
    m = M()
    r = ("x", 22.5, (8, 0, 10))
    m.box((3.4, 7, 9.4), (4.5, 24, 10.4), "oak", r, {f: [2, 0, 3, 16] for f in SIDE}).box((1.6, 0, 9.5), (6.3, 7.6, 10.3), "iron", r).box((2.4, 23.4, 9.3), (5.5, 24.6, 10.5), "beam", r)
    m.box((10.4, 0, 9.4), (11.5, 23, 10.4), "oak", r, {f: [2, 0, 3, 16] for f in SIDE}).box((6.8, 21.6, 9.2), (15.2, 23, 10.6), "iron", r)
    return m


def wreath():
    """Ivy and rowan on a hoop, with a card nobody signed. Hangs, and also lies well enough."""
    m = M("leaf")
    for i in range(8):
        a = i * math.pi / 4
        x, y = 8 + math.cos(a) * 4.6, 8 + math.sin(a) * 4.6
        m.box((x - 1.7, y - 1.7, 13), (x + 1.7, y + 1.7, 15.6 + i % 2 * .3), "leaf", ("z", 45, (x, y, 14)) if i % 2 else None)
    m.box((6.6, 1.2, 12.8), (9.4, 3, 13.2), "cloth").box((6, -1.4, 13), (7.2, 2, 13.3), "cloth").box((8.8, -.8, 13), (10, 2, 13.3), "cloth")
    return m.box((7, 4.4, 12.7), (9.6, 6, 12.8), "page", only=("north",), uv={"north": [1, 0, 6, 3]})


def umbrellas():
    m = M("cloth")
    m.tube(0, 8, 4, .7, "green", "dark", (2, 10), top="bronze")
    for x, z, a, ax in ((7, 7.6, 22.5, "z"), (9, 8.6, -22.5, "z"), (8, 8, 22.5, "x")):
        r = (ax, a, (x, 0, z))
        m.box((x - 1, 1, z - 1), (x + 1, 11, z + 1), "cloth", r).box((x - .3, 11, z - .3), (x + .3, 15.6, z + .3), "oak", r).box((x - .3, 15, z - .3), (x + 1.8, 15.7, z + .3), "oak", r)
    return m


def lettered_shard():
    """A slab off the bell's shoulder, lying where it fell, with part of a word on it."""
    m = M("green")
    r = ("x", 22.5, (8, 0, 9))
    for i, (x, w, h) in enumerate(((-6, 5, 9), (-1, 5, 15), (4, 6, 18), (10, 5, 16), (15, 5, 11), (20, 3, 6))):
        z = 8 + (abs(i - 2.5) / 2.5) ** 2 * 3
        u = (x + 6) % 16
        m.box((x, -1, z), (x + w, h, z + 2.4), {"north": "let", "south": "dark", "west": "brk", "east": "brk", "up": "brk"}, r,
              {"north": [min(16 - w, 16 - u if u > 11 else 11 - u if u < 11 else 0) % (17 - w), max(0, 16 - h), min(16 - w, 16 - u if u > 11 else 11 - u if u < 11 else 0) % (17 - w) + w, 16]}, only=("north", "south", "west", "east", "up"))
    return m.box((2, 0, 1), (6, 1.4, 5), {"*": "brk", "side": "brk", "up": "green"}, ("y", 22.5, (4, 0, 3)))


def banner_():
    m = M("banner")
    m.box((-1, 15, 14), (17, 16, 15), "beam").box((-1.6, 14.7, 13.7), (-.8, 16.3, 15.3), "bright").box((16.8, 14.7, 13.7), (17.6, 16.3, 15.3), "bright")
    return flat(m, "banner", 16, 31, 14.5, -15.6, (0, 0, 8, 16))


def cobweb():
    m = M("web")
    m.box((0, 0, 15.9), (16, 16, 15.92), "web", only=("north", "south"), uv={"north": [0, 0, 16, 16], "south": [16, 0, 0, 16]})
    return m.box((8, 0, 8), (24, 16, 8.02), "web", ("y", 45, (16, 8, 8)), {"north": [16, 0, 0, 16], "south": [0, 0, 16, 16]}, only=("north", "south"))


def roots_():
    m = M("roots")
    for a, k in ((0, 0), (45, 1), (-45, 2)):
        m.box((0, 0 if k else -4, 8), (16, 16, 8.02), "roots", ("y", a, (8, 8, 8)) if a else None, {"north": [0, 0, 16, 16], "south": [16, 0, 0, 16]}, only=("north", "south"))
    return m


def reeds_():
    m = M("reeds")
    for a, z in ((45, 8), (-45, 8), (0, 4)):
        m.box((0, 0, z), (16, 16 + z * .4, z + .02), "reeds", ("y", a, (8, 8, 8)) if a else None, {"north": [0, 0, 16, 16], "south": [16, 0, 0, 16]}, only=("north", "south"))
    return m


def silt_():
    m = M("silt")
    m.box((0, 0, 0), (16, .8, 16), "silt").box((2, .8, 1), (14, 2.4, 13), "silt", ("y", 22.5, (8, 0, 8))).box((4, 2.4, 3.6), (11, 3.8, 10), "silt", ("y", 22.5, (8, 0, 8)))
    return m


def sconce():
    m = M("iron")
    m.box((6.6, 3, 15), (9.4, 11, 16), "iron").box((7.5, 4, 10), (8.5, 5, 15), "iron").box((5.4, 5, 7.6), (10.6, 5.8, 12.8), "bronze")
    candle(m, 8, 10.2, 5.8, 4, 2.4)
    # Tallow down the wall below it.
    m.box((6.8, 2.4, 9), (7.7, 5, 9.8), "c", uv={f: [0, 0, 2, 6] for f in SIDE}).box((8.4, 3.4, 11), (9, 5, 11.6), "c", uv={f: [0, 0, 2, 4] for f in SIDE})
    return m


def hoop():
    """An iron hoop of candles on three chains."""
    m = M("iron")
    m.tube(2, 3.4, 11, .9, "iron", "iron", (0, 2), top="iron", bottom="iron")
    for i in range(8):
        a = i * math.pi / 4 + .39
        x, z = 8 + math.cos(a) * 10.6, 8 + math.sin(a) * 10.6
        m.box((x - 1.4, 3.2, z - 1.4), (x + 1.4, 3.7, z + 1.4), "bronze")
        candle(m, x, z, 3.7, 2.4 + i * 5 % 3, 1.8)
    for a in (0, 45, -45):
        m.box((-2.6, 2.4, 7.7), (18.6, 3, 8.3), "iron", ("y", a, (8, 0, 8)) if a else None)
    m.box((7.4, 2.4, 7.4), (8.6, 16, 8.6), "iron")
    for a in (-22.5, 22.5):
        for ax in ("x", "z"):
            m.box((7.8, 1.2, 7.8), (8.2, 16, 8.2), "iron", (ax, a, (8, 16, 8)))
    return m


def candlestick():
    m = M("bronze")
    m.octagon(0, 1.2, 4, "green", (4, 6), cap="bronze").octagon(1.2, 2, 2.6, "bronze", (4, 5), cap="bronze")
    m.box((7.2, 2, 7.2), (8.8, 17, 8.8), "bronze", uv={f: [4, 0, 6, 15] for f in SIDE})
    for y in (6, 11.4):
        m.octagon(y, y + 1.4, 1.7, "bright", (3, 5), cap="bronze", floor="bronze")
    m.octagon(17, 18, 3.6, "bronze", (3, 4), cap="bronze", floor="bronze")
    return candle(m, 8, 8, 18, 6.4, 3)


def headstone():
    m = M("head")
    f = {"north": "head", "south": "ash", "*": "top", "side": "ash"}
    m.box((1.5, -1, 6.4), (14.5, 11, 9.2), f, uv={"north": [1.5, 4, 14.5, 16]}).box((3, 11, 6.4), (13, 13.4, 9.2), f, uv={"north": [3, 1.6, 13, 4]}).box((5.4, 13.4, 6.4), (10.6, 15, 9.2), f, uv={"north": [5.4, 0, 10.6, 1.6]})
    return m.box((0, 0, 5), (16, 1, 10.6), {"side": "silt", "cap": "silt"})


def headstone_leaning():
    m = M("head2")
    f = {"north": "head2", "south": "ash", "*": "top", "side": "ash"}
    r = ("z", 22.5, (8, 0, 8))
    m.box((3, -3, 6), (13.5, 9, 8.6), f, r, {"north": [2, 4, 12.5, 16]}).box((4.8, 9, 6), (11.6, 11.4, 8.6), f, r, {"north": [4, 1.6, 10.8, 4]})
    return m.box((1, 0, 4.4), (15, 1.2, 11), {"side": "silt", "cap": "silt"})


def tomb():
    m = M("top")
    m.box((0, 0, .6), (16, 1.6, 15.4), {"side": "ash", "cap": "top"}).box((.8, 1.6, 1.8), (15.2, 10.4, 14.2), {"side": "carved", "cap": "top"} if "carved" in m.tex else {"side": "ash", "cap": "top"})
    m.box((0, 10.4, .6), (16, 12, 15.4), {"side": "ash", "cap": "top"}).box((1, 12, 1.8), (15, 12.8, 14.2), {"side": "ash", "cap": "top"})
    # The lid has been moved.
    m.box((2.2, 12.8, 3), (13.8, 13.4, 13), {"side": "ash", "cap": "head2"}, ("y", 22.5, (8, 12, 8)))
    return candle(m, 2.6, 12.6, 12.8, 2)


def barrel():
    m = M()
    m.octagon(0, 3, 5, "oak", (0, 3)).octagon(3, 11, 5.8, "oak", (3, 11), cap="oak", floor="oak").octagon(11, 14.4, 5, "oak", (11, 14), cap="beam")
    for y in (2.4, 10.4):
        m.octagon(y, y + 1.2, 6, "iron", (0, 1), cap="iron", floor="iron")
    m.octagon(14.2, 15, 5.3, "oak", (0, 1), cap="beam")
    return m.box((6, 15, 6.6), (9.6, 15.8, 9), "c", ("y", 22.5, (8, 15, 8)), {f: [0, 2, 4, 3] for f in SIDE + ("up",)})


def rope_coil():
    m = M("rope")
    for i, (r, y) in enumerate(((5.6, 0), (5.2, 1.7), (5.5, 3.4), (4.8, 5))):
        m.tube(y, y + 1.8, r, 1.9, "rope", "rope", (0, 1.8), top="rope", bottom=None, cx=8 + i % 2 * .5, cz=8 - i % 2 * .3)
    return m.box((10, 0, .4), (11.8, 1.7, 5), "rope", ("y", 22.5, (11, 0, 3)))


def bell_wheel():
    """The wheel a bell is rung by, 46 across, flat against whatever is behind it."""
    m = M()
    cx, cy, R = 8, 8, 22
    t = R * .41421356
    for i in range(8):
        d, rot = i % 4, ("z", 45, (cx, cy, 8)) if i > 3 else None
        a, b = {0: ((cx - t, cy + R - 2.4), (cx + t, cy + R)), 1: ((cx - t, cy - R), (cx + t, cy - R + 2.4)), 2: ((cx - R, cy - t), (cx - R + 2.4, cy + t)), 3: ((cx + R - 2.4, cy - t), (cx + R, cy + t))}[d]
        m.box((a[0], a[1], 12 + i // 4 * .1), (b[0], b[1], 14.6 - i // 4 * .1), "beam" if d < 2 else "oak", rot)
    for a in (0, 45):
        m.box((cx - R + 2, cy - .8, 12.8), (cx + R - 2, cy + .8, 14), "beam", ("z", a, (cx, cy, 8)) if a else None).box((cx - .8, cy - R + 2, 12.9), (cx + .8, cy + R - 2, 13.9), "oak", ("z", a, (cx, cy, 8)) if a else None)
    return m.box((cx - 3, cy - 3, 11.6), (cx + 3, cy + 3, 15), "iron").box((cx - 1.4, cy - 1.4, 10.6), (cx + 1.4, cy + 1.4, 16), "bronze")


def clapper():
    """Taller than a child, lying where it was dropped."""
    m = M("iron")
    r = ("y", 22.5, (8, 0, 8))
    m.box((7, 1.4, -6), (9, 3.4, 16), "iron", r).box((5.4, 0, 14), (10.6, 5, 19.6), "iron", r).box((6, .5, 19.6), (10, 4.5, 21), "iron", r)
    return m.box((5.8, 1, -9), (10.2, 3.8, -6), "iron", r).box((7, 1.8, -8.4), (9, 3, -6.6), "dark", r)


# ---------------------------------------------------------------- foundry

def tongs():
    m = M("iron")
    m.box((0, 13, 14.6), (16, 14.4, 16), "beam")
    for x in (2.6, 6.6):
        for a in (-22.5, 22.5):
            m.box((x - .35, 7, 13.4), (x + .35, 13.6, 14.2), "iron", ("z", a, (x, 7.4, 14))).box((x - .35, 1.6, 13.4), (x + .35, 7, 14.2), "iron", ("z", a, (x, 7, 14)))
        m.box((x - .8, 6.4, 13.2), (x + .8, 8, 14.4), "bronze")
    # A long ladle and a rake
    m.box((10.4, 2, 13.4), (11.2, 14, 14.2), "iron").octagon(-.2, 2.4, 2.2, "iron", (2, 5), cap="dark", floor="iron", cx=10.8, cz=12.6)
    return m.box((14, 1, 13.4), (14.7, 14, 14.1), "oak").box((12.6, 0, 13.2), (16, 1.6, 14.4), "iron")


def pattern_():
    m = M("deal")
    m.box((-4, 14, 15), (20, 15, 16), "beam")
    return flat(m, "pattern", 22, 22, 14.8, -8, two=False)


def ingots():
    m = M("bronze")
    for y, n, along in ((0, 3, True), (3.1, 2, False), (6.2, 1, True)):
        for i in range(n):
            o = 2 + i * 4.4 + (3 - n) * 2.1
            a, b = ((o, y, 1.4), (o + 3.6, y + 2.8, 14.6)) if along else ((1.4, y, o), (14.6, y + 2.8, o + 3.6))
            m.box(a, b, "bright" if y > 6 else "bronze", uv={f: [0, 9, 4, 12] for f in SIDE + ("up",)} if y > 6 else None)
    return m


def coke_():
    m = M("coke")
    m.box((-2, 0, -1), (18, 2.4, 17), "coke", ("y", 22.5, (8, 0, 8))).box((1, 2.4, 2), (15, 5.4, 15), "coke", ("y", -22.5, (8, 0, 8))).box((4, 5.4, 5), (11.4, 8, 12), "coke", ("y", 22.5, (8, 0, 8)))
    r = ("x", 22.5, (12, 3, 8))
    return m.box((11.4, 6, 7.6), (12.4, 21, 8.5), "oak", r, {f: [2, 0, 3, 15] for f in SIDE}).box((9.2, 0, 7.7), (14.6, 7, 8.4), "iron", r)


def bellows():
    m = M()
    m.box((2.4, 4, 1), (13.6, 5.2, 15), "beam").box((2.4, 11, 1), (13.6, 12.2, 15), "beam")
    for i in range(5):
        k = i % 2 * .9
        m.box((3 + k, 5.2 + i * 1.16, 1.6 + k), (13 - k, 6.36 + i * 1.16, 14.4 - k), "hide")
    m.box((6.6, 3.8, 15), (9.4, 6.4, 20), "iron").box((7, 12.2, -5), (9, 13.4, 5), "oak").box((6.6, 12, -6.4), (9.4, 13.8, -4.6), "rope")
    for x in (2.8, 11.8):
        m.box((x, 0, 2), (x + 1.4, 4, 3.4), "oak").box((x, 0, 12.6), (x + 1.4, 4, 14), "oak")
    return m


def workbench():
    m = M("deal")
    for x in (.4, 13.4):
        for z in (4, 13.4):
            m.box((x, 0, z), (x + 2.2, 11, z + 2.2), "oak")
    m.box((-.2, 11, 3), (16.2, 13, 16), {"side": "beam", "cap": "deal"}).box((1, 3, 5), (15, 4, 15.4), "deal")
    # Vice, mallet, callipers, a half-finished handbell and shavings.
    m.box((1, 13, 3.4), (4, 15.4, 7), "iron").box((1.6, 13.4, 2), (3.4, 15, 3.4), "iron").box((.6, 14, 1.4), (4.4, 14.6, 2), "iron")
    m.box((9, 13, 5), (13, 15, 7.2), "oak", ("y", 22.5, (11, 13, 6))).box((10.4, 13.4, 7.2), (11.4, 14.4, 12), "oak", ("y", 22.5, (11, 13, 6)))
    little_bell(m, 6.4, 11.6, 13, 1.3, "bronze")
    m.box((10.6, 13, 11), (14.6, 13.5, 14.6), "straw")
    m.octagon(4, 9, 2.6, "mould", (2, 8), cap="gate", cx=5, cz=9)
    return m.box((9, 4, 7), (13.4, 7, 11), "deal")


def furnace():
    """The mouth of a furnace, set in the wall: iron door hanging open, white at the back."""
    m = M("brick")
    m.box((0, 0, 3), (3, 16, 16), "brick").box((13, 0, 3), (16, 16, 16), "brick").box((3, 12, 3), (13, 16, 16), "brick").box((3, 0, 3), (13, 2.4, 16), "brick")
    m.box((3, 2.4, 9), (13, 12, 16), "ember", only=("north",), uv={"north": [0, 0, 16, 16]}, shade=False).box((3, 2.4, 4), (13, 3.8, 9), "coals", only=("up", "north"), shade=False)
    m.box((2, 11.6, 2.2), (14, 13, 3.4), "iron").box((2, 1.4, 2.2), (14, 2.8, 3.4), "iron").box((1.8, 1.4, 2.2), (3.2, 13, 3.4), "iron").box((12.8, 1.4, 2.2), (14.2, 13, 3.4), "iron")
    m.box((13.6, 2, -6), (14.6, 12.4, 2.6), "iron").box((13.4, 6, -3.4), (13.6, 8, -1), "bronze")
    return m.box((6.8, 13.4, 1.8), (9.2, 16, 3.2), "bronze")


def crucible():
    m = M("pot")
    m.octagon(0, 1.4, 4.4, "pot", (12, 14)).octagon(1.4, 9, 5.6, "pot", (3, 11), floor="pot").tube(9, 12.4, 6.2, 1.2, "pot", "pot", (0, 3), top="pot").octagon(9, 11.4, 5.2, "molten", (0, 1), cap="molten")
    for x in (1, 13.4):
        m.box((x, 7, 7), (x + 1.6, 10.6, 9), "iron")
    return m.tube(5, 6.2, 5.9, .5, "iron", "iron", (0, 1), top="iron")


def nest():
    m = M("straw")
    m.tube(0, 3, 5.4, 1.8, "straw", "straw", (0, 4), top="straw").octagon(0, 1.2, 4.6, "straw", (0, 1), cap="straw")
    for x, z in ((6.6, 7), (9, 8.4)):
        m.box((x - .9, 1.2, z - .8), (x + .9, 2.9, z + 1.2), "c", uv={f: [1, 6, 3, 8] for f in SIDE + ("up",)})
    return m.box((1.4, .4, 9), (6, 1, 9.7), "deal", ("y", 45, (4, 0, 9))).box((9, 2.4, 3), (14.6, 2.9, 3.6), "deal", ("y", -22.5, (12, 2, 3)))


def slates():
    m = M()
    m.tex["sl"] = "riftfall:blocks/slate_loose"
    for i in range(7):
        a = (0, 22.5, 0, -22.5, 0, 22.5, -22.5)[i]
        m.box((3 + i % 3 * .4, i * .8, 2.6 + i % 2), (13 + i % 2 * .6, i * .8 + .7, 13.4), "sl", ("y", a, (8, 0, 8)) if a else None)
    return m.box((-1, 0, 6), (6, 7.6, 6.7), "sl", ("x", 22.5, (3, 0, 6)))


def window():
    m = M("glass")
    m.box((0, 0, 11), (16, 16, 13), {"north": "glass", "south": "glass"}, uv={"north": [0, 0, 16, 16], "south": [0, 0, 16, 16]}, only=("north", "south"))
    m.box((7, 0, 9.6), (9, 16, 14), "top").box((-.01, 0, 9.6), (1.2, 16, 14), "top")
    return m.box((14.8, 0, 9.6), (16.01, 16, 14), "top")


def window_head():
    m = M("glasshead")
    return m.box((0, 0, 11), (16, 16, 13), {"north": "glasshead", "south": "glasshead"}, uv={"north": [0, 0, 16, 16], "south": [0, 0, 16, 16]}, only=("north", "south"))


def notice_():
    m = M("deal")
    m.box((0, 1, 15), (16, 15, 16), {"*": "deal", "side": "deal"}).box((-.4, 14.6, 14.4), (16.4, 15.8, 16), "beam")
    return flat(m, "notice", 15, 13, 14.9, 1.6, two=False)


def weights():
    m = M("bronze")
    for x, z, w, h in ((4.4, 5, 5.4, 5), (11, 4.6, 4.2, 3.8), (4.6, 11.6, 3.4, 3), (9.4, 11, 2.6, 2.2), (13, 11.4, 1.9, 1.6)):
        m.box((x - w / 2, 0, z - w / 2), (x + w / 2, h, z + w / 2), {"side": "green" if w > 5 else "bronze", "cap": "bronze"}).box((x - w * .16, h, z - w * .16), (x + w * .16, h + w * .22, z + w * .16), "bright", uv={f: [1, 0, 3, 1] for f in SIDE + ("up",)})
    return m


def sally_():
    """Drawn by the client, which swings it."""
    m = M("sally")
    m.box((7, 0, 7), (9, 16, 9), "rope", only=SIDE, uv={f: [0, 0, 4, 16] for f in SIDE})
    for a, k in ((0, 1.9), (45, 1.85)):
        m.box((8 - k, 1, 8 - k), (8 + k, 14, 8 + k), "sally", ("y", a, (8, 8, 8)) if a else None, uv={f: [0, 1, 4, 14] for f in SIDE})
    return m


def weathercock():
    m = M("bright")
    m.box((7.4, 0, 7.4), (8.6, 20, 8.6), "iron", uv={f: [2, 0, 3, 16] for f in SIDE}).octagon(0, 2, 4.6, "green", (2, 4), cap="green")
    u = {f: [2, 9, 10, 12] for f in SIDE + ("up", "down")}
    m.box((-6, 13.4, 7.6), (22, 14.4, 8.4), "bronze").box((-9, 12.4, 7.5), (-6, 15.4, 8.5), "bright", uv=u).box((18, 12, 7.5), (23, 15.8, 8.5), "bright", uv=u)
    # The bird itself, thin as a tray.
    for x0, y0, x1, y1 in ((3, 20, 13, 24), (1, 22, 5, 27), (-1, 25, 3, 28), (11, 22, 16, 27), (13, 26, 19, 30), (16, 23, 20, 27)):
        m.box((x0, y0, 7.6), (x1, y1, 8.4), "bright", uv=u)
    return m.box((-3, 25.6, 7.7), (-1, 26.6, 8.3), "brk").box((0, 28, 7.7), (3, 29.6, 8.3), "brk")


def shaft(part=0):
    m = M("top")
    if part == 1:
        m.box((0, 0, 0), (16, 3, 16), {"side": "ash", "cap": "top"}).octagon(3, 5.4, 7.4, "ash", (0, 3), cap="top").octagon(5.4, 7, 6.2, "ash", (4, 6), cap="top")
        return m.octagon(7, 16, 5, "ash", (0, 9))
    if part == 2:
        m.octagon(0, 7, 5, "ash", (7, 14)).octagon(7, 8.2, 6, "top", (0, 2), cap="top", floor="top").octagon(8.2, 11.6, 6.6, "carved", (3, 7), floor="top").octagon(11.6, 13, 7.6, "carved", (0, 2), floor="top")
        return m.box((0, 13, 0), (16, 16, 16), {"side": "carved", "cap": "top"}, uv={f: [0, 0, 16, 3] for f in SIDE})
    return m.octagon(0, 16, 5, "ash", (0, 16))


def gear():
    """A bronze wheel from the striking train, 44 across, standing against what is behind it."""
    m = M("bronze")
    cx, cy, R = 8, 6, 18
    t = R * .41421356
    for i in range(8):
        d, rot = i % 4, ("z", 45, (cx, cy, 8)) if i > 3 else None
        a, b = {0: ((cx - t, cy + R - 4), (cx + t, cy + R)), 1: ((cx - t, cy - R), (cx + t, cy - R + 4)), 2: ((cx - R, cy - t), (cx - R + 4, cy + t)), 3: ((cx + R - 4, cy - t), (cx + R, cy + t))}[d]
        m.box((a[0], a[1], 12 + i // 4 * .1), (b[0], b[1], 14.4 - i // 4 * .1), "bronze" if d % 2 else "green", rot)
        tooth = {0: ((cx - 1.6, cy + R), (cx + 1.6, cy + R + 2.6)), 1: ((cx - 1.6, cy - R - 2.6), (cx + 1.6, cy - R)), 2: ((cx - R - 2.6, cy - 1.6), (cx - R, cy + 1.6)), 3: ((cx + R, cy - 1.6), (cx + R + 2.6, cy + 1.6))}[d]
        m.box((tooth[0][0], tooth[0][1], 12.2), (tooth[1][0], tooth[1][1], 14.2), "bright", rot, {f: [2, 9, 6, 12] for f in SIDE + ("up", "down")})
        for a2 in (22.5, -22.5):
            m.box((tooth[0][0], tooth[0][1], 12.3), (tooth[1][0], tooth[1][1], 14.1), "bronze", ("z", a2, (cx, cy, 8))) if i < 4 else None
    for x0, y0, x1, y1 in ((cx - R + 3, cy - 1.4, cx + R - 3, cy + 1.4), (cx - 1.4, cy - R + 3, cx + 1.4, cy + R - 3)):
        m.box((x0, y0, 12.6), (x1, y1, 13.8), "bronze")
    return m.box((cx - 3.4, cy - 3.4, 11.6), (cx + 3.4, cy + 3.4, 15), "green").box((cx - 1.4, cy - 1.4, 10.4), (cx + 1.4, cy + 1.4, 16), "bright", uv={f: [2, 9, 4, 11] for f in SIDE})


def hour_plate():
    m = M("bronze")
    return flat(m, "hour", 44, 44, 14.8, -14, two=False).box((-8, -8, 15), (24, 24, 16), "oak").box((6.8, 6.8, 13.6), (9.2, 9.2, 15), "bright", uv={f: [2, 9, 4, 11] for f in SIDE})


def cot():
    m = M("deal")
    m.box((0, 3, 0), (16, 5, 16), "beam").box((1, 5, .6), (15, 7, 16), "straw").box((.6, 7, 5), (15.4, 7.8, 16), "cloth").box((.4, 4.6, 5), (.8, 7.6, 16), "cloth").box((15.2, 4.6, 5), (15.6, 7.6, 16), "cloth")
    m.box((3, 7, .8), (13, 8.8, 4.6), "c", uv={f: [1, 5, 4, 8] for f in SIDE + ("up",)}).box((0, 3, -.8), (16, 13, 0), "oak")
    for x in (0, 14.6):
        m.box((x, 0, .2), (x + 1.4, 3, 1.6), "oak").box((x, 0, 14), (x + 1.4, 3, 15.4), "oak")
    return m


def lectern():
    """A bell-founder's idea of a lectern: the desk rides on an upturned bell."""
    m = M()
    m.octagon(0, 1.4, 5, "green", (4, 6), cap="bronze").octagon(1.4, 9, 1.6, "oak", (2, 9)).octagon(9, 11, 3, "bright", (10, 12), floor="bronze", cap="bronze")
    r = ("x", 22.5, (8, 12, 8))
    m.box((1.6, 11.6, 2.6), (14.4, 12.8, 13), "beam", r).box((1.6, 12.8, 2.6), (14.4, 13.8, 3.6), "oak", r)
    m.box((2.8, 12.8, 3.8), (13.2, 14, 12), {"*": "hide", "side": "page", "up": "page"}, r, dict({f: [1, 1, 9, 2] for f in SIDE}, up=[0, 0, 16, 16]))
    return candle(m, 14, 13.4, 12.6, 3)


def trolley():
    m = M("iron")
    m.box((2.4, 4, 1), (13.6, 5.4, 15), {"side": "beam", "cap": "deal"})
    for x in (.8, 13.6):
        for a in (0, 45):
            m.box((x, .6, 5), (x + 1.6, 6.6, 11), "iron", ("x", a, (8, 3.6, 8)) if a else None)
    for x in (3, 12):
        m.box((x, 4.4, -7), (x + 1, 5.4, 1), "oak")
    m.octagon(5.4, 11, 4.4, "pot", (4, 10), floor="pot").tube(11, 13, 4.8, 1, "pot", "pot", (0, 2), top="pot").octagon(11, 12, 4, "skin" if "skin" in m.tex else "coals", (0, 1), cap="coals")
    return m


def core_shelf():
    m = M("deal")
    for y in (1, 9):
        m.box((0, y, 7), (16, y + 1, 16), "deal")
        for x in (0, 15):
            m.box((x, y - 1, 7), (x + 1, y, 16), "oak")
    for x in (0, 15):
        m.box((x, 0, 14), (x + 1, 16, 16), "oak")
    for x, y, k in ((3.4, 2, 1.5), (8.4, 2, 1.15), (12.8, 2, 1.4), (4, 10, 1.1), (9.6, 10, 1.6)):
        for r, a, b in ((1.7, 0, .8), (1.3, .8, 2.2), (.8, 2.2, 3)):
            m.box((x - r * k, y + a * k, 11.6 - r * k), (x + r * k, y + b * k, 11.6 + r * k), "mould")
    return m


def tallow():
    """Years of candles lit on the stumps of the last ones."""
    m = M("c")
    pool = {f: [8, 8, 16, 16] for f in ("up",) + SIDE}
    m.box((1, 0, 2), (15, 1, 14.4), "c", uv=pool).box((2.6, 1, 3), (13, 2.6, 12.6), "c", ("y", 22.5, (8, 0, 8)), pool).box((4.6, 2.6, 5), (11.4, 4.4, 11), "c", uv=pool)
    for i, (x, z, y, h, s) in enumerate(((3.2, 4.4, 1, 3, 2.2), (12.6, 5, 1, 5, 2.4), (7.8, 7.8, 4.4, 5.6, 2.8), (4.6, 11, 2, 6, 2.2), (11.6, 11.4, 2, 3.4, 2), (8.8, 3.6, 1.6, 2.4, 1.8))):
        candle(m, x, z, y, h, s, i % 2 * 4)
    return m


def plates():
    m = M("bright")
    u = {f: [0, 10, 8, 12] for f in SIDE}
    for i, (x, z, r) in enumerate(((5, 6, 3.8), (5.2, 6.2, 3.6), (4.8, 5.8, 3.7), (11.4, 10.6, 3.2))):
        y = i * .9 if i < 3 else 0
        m.octagon(y, y + .8, r, "bright", (9, 10), cap="ledge", cx=x, cz=z)
    for x, z, h in ((10.6, 10, 1.6), (12.2, 11.2, 1), (12.6, 4.4, .5), (9.6, 3.4, .5), (13.6, 6, .5)):
        m.box((x - .7, .4, z - .7), (x + .7, .8 + h, z + .7), "brk")
    return m


def scaffold():
    """Poles lashed at the corners with boards on top. Stands on itself."""
    m = M()
    for x in (0, 14.4):
        for z in (0, 14.4):
            m.box((x, 0, z), (x + 1.6, 16, z + 1.6), "oak", uv={f: [2, 0, 4, 16] for f in SIDE}).box((x - .3 if x else 0, 11.6, z - .3 if z else 0), (x + 1.9 if not x else 16, 13.4, z + 1.9 if not z else 16), "rope")
    m.box((0, 13.4, 0), (16, 15, 16), {"side": "beam", "cap": "deal"}, uv={"up": [0, 0, 16, 16], "down": [0, 0, 16, 16]})
    for z in (.4, 14.8):
        m.box((7.4, -2.6, z), (8.4, 17.4, z + .8), "deal", ("z", 45, (8, 7, 8)))
    return m


def tallyman():
    """A placeholder the client draws over: just his stool."""
    return stool()


def corbel():
    m = M("top")
    return m.box((3, 12, 8), (13, 16, 16), {"side": "carved", "cap": "top"}, uv={f: [0, 0, 10, 4] for f in SIDE}).box((4, 9, 10.4), (12, 12, 16), {"side": "ash", "cap": "top"}).box((5, 6, 12.8), (11, 9, 16), {"side": "ash", "cap": "top"})


def chain_(hook=False):
    m = M("chain")
    up = [8, 6, 14, 16]
    m.box((5, 0 if not hook else 7, 8), (11, 16, 8.02), "chain", ("y", 45, (8, 8, 8)), {"north": up, "south": up}, only=("north", "south"))
    m.box((8, 0 if not hook else 7, 5), (8.02, 16, 11), "chain", ("y", 45, (8, 8, 8)), {"west": up, "east": up}, only=("west", "east"))
    if hook:
        m.box((7, 5, 7), (9, 8, 9), "iron").box((7.3, 1, 7.3), (8.7, 5, 8.7), "iron").box((3.4, 0, 7.3), (8.7, 1.4, 8.7), "iron").box((3.4, 1.4, 7.3), (4.8, 5, 8.7), "iron")
    return m


def empty(particle="rope"):
    """A model has to have a face, so this one has a face of no size at all."""
    return Model(particle, **{particle: particle}).box((8, 8, 8), (8.01, 8, 8.01), particle, only=("up",))


FN = {"PEW": pew, "PEW_FALLEN": pew_fallen, "HYMN_BOARD": hymn_board, "PEAL_BOARD": peal_board, "BELL_SHELF": bell_shelf, "BOOK_SHELF": book_shelf, "COATS": coats, "BOOTS": boots, "DESK": desk,
      "STOOL": stool, "BENCH": bench, "LADDER": ladder, "BUCKET": bucket, "SPADES": spades, "WREATH": wreath, "UMBRELLAS": umbrellas, "LETTERED_SHARD": lettered_shard, "BANNER": banner_,
      "COBWEB": cobweb, "ROOTS": roots_, "REEDS": reeds_, "SILT": silt_, "SCONCE": sconce, "CANDLE_HOOP": hoop, "CANDLESTICK": candlestick, "HEADSTONE": headstone,
      "HEADSTONE_LEANING": headstone_leaning, "TOMB": tomb, "BARREL": barrel, "ROPE_COIL": rope_coil, "BELL_WHEEL": bell_wheel, "CLAPPER": clapper, "TONGS": tongs, "PATTERN": pattern_,
      "INGOTS": ingots, "COKE": coke_, "BELLOWS": bellows, "WORKBENCH": workbench, "FURNACE": furnace, "CRUCIBLE": crucible, "CHAIN": chain_, "HOOK": lambda: chain_(True), "NEST": nest,
      "SLATES": slates, "WINDOW": window, "WINDOW_HEAD": window_head, "NOTICE": notice_, "WEIGHTS": weights, "SALLY": sally_, "WEATHERCOCK": weathercock, "SHAFT": shaft, "SHAFT_BASE": lambda: shaft(1),
      "SHAFT_CAP": lambda: shaft(2), "GEAR": gear, "HOUR_PLATE": hour_plate, "COT": cot, "LECTERN": lectern, "TROLLEY": trolley, "CORE_SHELF": core_shelf, "TALLOW": tallow, "PLATES": plates,
      "SCAFFOLD": scaffold, "TALLYMAN": tallyman, "CORBEL": corbel}
# The client draws these itself, moving, from models of the same shape.
HANGING = ("CANDLE_HOOP", "CHAIN", "HOOK", "SALLY")
ALL["carved"] = "carved"


def names():
    with open(os.path.join(SRC, "core", "Furniture.java"), encoding="utf-8") as f:
        body = re.sub(r"/\*.*?\*/|//[^\n]*", "", f.read().split("public enum Furniture {")[1].split(";")[0], flags=re.S)
    return re.findall(r"([A-Z][A-Z_]+)\(", body)


def write():
    write_json({"variants": {"normal": {"model": "riftfall:furniture/nothing"}}}, ASSETS, "blockstates", "rift_casting.json")
    write_json(empty("bronze").json(), ASSETS, "models", "block", "furniture", "nothing.json")
    for n, fn in TEXTURES.items():
        c = fn()
        save(c.image() if n in CLEAR else c.image().convert("RGB"), "blocks", n + ".png")
    order = names()
    assert set(order) == set(FN), set(order) ^ set(FN)
    for n in order:
        write_json(FN[n]().json(), ASSETS, "models", "block", "furniture", ("swing_" if n in HANGING else "") + n.lower() + ".json")
        if n in HANGING:
            write_json(empty().json(), ASSETS, "models", "block", "furniture", n.lower() + ".json")
    for i in range(0, len(order), 4):
        v = {}
        for k in range(4):
            name = order[i + k].lower() if i + k < len(order) else order[-1].lower()
            for f, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270)):
                v["facing=%s,kind=%d" % (f, k)] = dict({"model": "riftfall:furniture/" + name}, **({"y": y} if y else {}))
        write_json({"variants": v}, ASSETS, "blockstates", "rift_furniture_%d.json" % (i // 4))
