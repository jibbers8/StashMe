"""What the city holds out when it offers something: a bloom for each of its six systems, drawn shut, half open and wide. The middle of each is
an empty seat, twenty pixels across, where the game puts the picture of the graft itself. Also the leaf that every sign grows."""
import math
import random

from PIL import Image

from . import pods
from .common import INK, Canvas, Noise, clamp, mix, pick, ramp, save

N = 64
C = 31.5
SEAT = 10.5
BARK = ramp("#17120e", "#2a2119", "#403225", "#594634", "#735c45", "#8f765a", "#ad9474")
LEAF = ramp("#0f2017", "#1c3a26", "#2c5832", "#43793a", "#68a045", "#9cc75a", "#cfe88c")
SOLAR = ramp("#3d1c08", "#73360c", "#ab5a14", "#d9861f", "#f0a030", "#fbc864", "#ffeeb4")
PANEL = ramp("#0e1a26", "#16304a", "#22507a", "#3a7cae")
COOL = ramp("#12282f", "#214a56", "#377483", "#5ba3b1", "#8fd0e0", "#c0ebf2", "#f2ffff")
CURRENT = ramp("#33290c", "#665216", "#9c8422", "#cdb435", "#e9e05b", "#f6f29a", "#fffee0")
SAPC = ramp("#25070b", "#4d1014", "#821c1e", "#b02a2a", "#d03a3a", "#ea6a58", "#ffb59a")
SPORE = ramp("#1a1328", "#33264c", "#503d74", "#76599c", "#9a7bc8", "#bfa4e2", "#e8d8fa")
WOOD = ramp("#1f170f", "#3b2c1c", "#5a452c", "#7d633f", "#a98a5c", "#c8ac7c", "#e8d5a8")


def leaf(c, x, y, deg, length):
    """One leaf from (x, y), pointing `deg` clockwise from the right, with an ink edge."""
    a = math.radians(deg)
    ux, uy = math.cos(a), math.sin(a)
    on = {}
    for yy in range(int(y - length - 2), int(y + length + 3)):
        for xx in range(int(x - length - 2), int(x + length + 3)):
            u = (xx - x) * ux + (yy - y) * uy
            v = -(xx - x) * uy + (yy - y) * ux
            if 0 <= u <= length:
                w = length * .34 * math.sin(math.pi * (u / length) ** .8) + .35
                if abs(v) <= w:
                    side = v * (1 if ux > 0 else -1)
                    on[(xx, yy)] = LEAF[2] if abs(v) < .5 and u < length * .8 else LEAF[5] if side < 0 and u > length * .35 else LEAF[4] if side < 0 else LEAF[3]
    for xx, yy in on:
        for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            p = (xx + dx, yy + dy)
            if p not in on and c.inside(*p):
                c.set(p[0], p[1], INK)
    for (xx, yy), col in on.items():
        if c.inside(xx, yy):
            c.set(xx, yy, col)


def petal(c, deg, r0, r1, width, tone, tip=1.0, edge=INK, at=(0, 0)):
    """One petal lying along an angle, from the middle or from somewhere else. `width(k)` is half its breadth at k along it, `tone(k, v, lit)` its colour."""
    a = math.radians(deg)
    ux, uy = math.cos(a), math.sin(a)
    lo, hi = min(r0, r1), max(r0, r1)
    for y in range(N):
        for x in range(N):
            dx, dy = x - C - at[0], y - C - at[1]
            u, v = dx * ux + dy * uy, -dx * uy + dy * ux
            if not lo <= u <= hi:
                continue
            k = (u - r0) / (r1 - r0)
            w = width(k)
            if abs(v) > w:
                continue
            if abs(v) > w - 1 or u > hi - tip and r1 > r0:
                c.set(x, y, edge)
            else:
                # Lit from the top left, the way every sign is.
                side = (v * -uy * -1 - v * ux) / max(1.0, w)
                c.set(x, y, tone(k, v, clamp(.5 + side * .35 - (ux + uy) * .12)))


def ring(c, r, cols, wob=0, seed="r"):
    q = random.Random(seed)
    lump = [q.uniform(-wob, wob) for _ in range(12)]
    for y in range(N):
        for x in range(N):
            dx, dy = x - C, y - C
            d = math.hypot(dx, dy)
            a = (math.atan2(dy, dx) / (2 * math.pi) + 1) % 1 * 12
            e = r + lump[int(a) % 12] * (1 - a % 1) + lump[(int(a) + 1) % 12] * (a % 1)
            if SEAT < d <= e:
                f = (d - SEAT) / max(1, e - SEAT)
                c.set(x, y, INK if f > .8 or d < SEAT + .9 else pick(cols, .6 - (dx + dy) / (3.2 * r)))


def seat(c, col):
    """Dark inside, with a rim that has picked up the colour of whatever flows here."""
    for y in range(N):
        for x in range(N):
            d = math.hypot(x - C, y - C)
            if d <= SEAT:
                c.set(x, y, INK if d > SEAT - 1 else mix("#0b1312", col, .34 if d > SEAT - 2 else .16 if d > SEAT - 3.4 else .07))


def solar(c, f):
    long, wide = (0, 8, 18)[f], (4.4, 4.4, 5.6)[f]

    def tone(k, v, lit):
        u = k * long
        if f and k < .82 and abs(v) < wide - 2:
            # Each petal is a panel: blue glass under a gold grid.
            return PANEL[0] if int(u + 20) % 4 == 0 or abs(v) < .5 else PANEL[1 + int(lit * 2.4)]
        return pick(SOLAR[1:], lit * .8 + .2)
    if f:
        for i in range(8):
            petal(c, i * 45 + 22.5, SEAT - 2, SEAT + long * .86, lambda k: wide * (.62 + .38 * math.sin(k * 2.6)), lambda k, v, l: pick(SOLAR[:5], l * .7 + .1))
        for i in range(8):
            petal(c, i * 45, SEAT - 2, SEAT + long, lambda k: wide * (.62 + .45 * math.sin(k * 2.7)), tone)
        ring(c, SEAT + 2.6, SOLAR[1:])
        seat(c, SOLAR[4])
    else:
        ring(c, SEAT + 3.4, LEAF[1:], .8, "so")
        for i in range(8):
            petal(c, i * 45 + 10, SEAT + 2.4, 0, lambda k: 5.4 * (1 - k * .86), lambda k, v, l: pick(SOLAR[1:], l * .7 + k * .3), 0)


def cool(c, f):
    long = (0, 7, 17)[f]

    def tone(k, v, lit):
        if abs(v) < .55:
            return COOL[2]
        if k > .72 and (int(abs(v) * 1.7) + int(k * 20)) % 2 == 0:
            return COOL[6]
        return pick(COOL[1:], lit * .62 + k * .34)
    if f:
        for i in range(6):
            petal(c, i * 60 + 30, SEAT - 2, SEAT + long * .7, lambda k: 6.2 * (1 - k * .35), lambda k, v, l: pick(COOL[:4], l * .7 + .1))
        for i in range(6):
            petal(c, i * 60, SEAT - 2, SEAT + long, lambda k: 8.2 * (1 - k * .2) if k < .72 else 8.2 * .856 * max(0, 1 - (k - .72) / .42), tone)
        ring(c, SEAT + 2.4, COOL[2:])
        seat(c, COOL[4])
        if f == 2:
            for a, r in ((30, 21), (150, 20), (270, 22), (92, 22)):
                x, y = int(C + math.cos(math.radians(a)) * r), int(C + math.sin(math.radians(a)) * r)
                c.set(x, y, COOL[6]).set(x, y + 1, COOL[4]).set(x + 1, y + 1, COOL[5]).set(x, y + 2, INK).set(x + 1, y + 2, INK)
    else:
        ring(c, SEAT + 3.2, LEAF[1:], .7, "co")
        for i in range(6):
            petal(c, i * 60 + 6, SEAT + 2.2, 0, lambda k: 6.6 * (1 - k * .9), lambda k, v, l: pick(COOL[1:], l * .6 + k * .4), 0)


def current(c, f):
    long = (0, 9, 20)[f]

    def tone(k, v, lit):
        if abs(v - 1.3 * (1 if int(k * long / 3) % 2 else -1)) < .8 and k < .9:
            return CURRENT[6]
        return pick(CURRENT[1:6], lit * .8 + .12)
    if f:
        for i in range(12):
            # Bare filaments, each with a spark on the end of it.
            if i % 3:
                a = math.radians(i * 30)
                r = SEAT + long * (.62 if i % 3 == 1 else .56)
                for s in range(int(SEAT), int(r)):
                    j = .9 if s // 3 % 2 else -.9
                    x, y = C + math.cos(a) * s - math.sin(a) * j, C + math.sin(a) * s + math.cos(a) * j
                    c.set(int(round(x)), int(round(y)), CURRENT[4]).set(int(round(x)) + 1, int(round(y)) + 1, INK)
                x, y = int(round(C + math.cos(a) * r)), int(round(C + math.sin(a) * r))
                c.rect(x - 1, y - 1, x + 2, y + 2, INK).rect(x, y, x + 1, y + 1, CURRENT[6])
        for i in range(4):
            petal(c, i * 90, SEAT - 3, SEAT + long, lambda k: 7.4 * max(0, 1 - k) ** .8 + .4, tone, 0)
        ring(c, SEAT + 2.4, ramp("#3a2016", "#8a4d2f", "#d29058", "#f2bd86"))
        for i in range(16):
            a = i * math.pi / 8
            c.set(int(round(C + math.cos(a) * (SEAT + 1.4))), int(round(C + math.sin(a) * (SEAT + 1.4))), "#2a1710")
        seat(c, CURRENT[4])
    else:
        ring(c, SEAT + 3, LEAF[1:], .5, "cu")
        for i in range(4):
            petal(c, i * 90 + 45, SEAT + 2, 0, lambda k: 9.4 * (1 - k), lambda k, v, l: CURRENT[6] if abs(v) < .6 else pick(CURRENT[1:], l * .75 + .1), 0)


def sap(c, f):
    big = (13, 17, 23)[f]

    def edge(dx, dy):
        """A drop: round below, drawn up to a point."""
        if dy > 0:
            return math.hypot(dx, dy) - big * .82
        k = -dy / (big * 1.28)
        return 99 if k > 1 else abs(dx) - big * .82 * (1 - k) ** .8 * (1 + .55 * k)
    vein = Noise("sap-v", 64, 8)
    if f:
        for i, a in enumerate((200, 340, 160, 20, 125, 55)):
            petal(c, a, SEAT - 2, big + (3, 5, 8)[f] - (i > 3) * 2, lambda k: 5.2 * math.sin(math.pi * min(1, k * .8 + .2)) + .4, lambda k, v, l: LEAF[2] if abs(v) < .6 else pick(LEAF[1:], l * .8))
    for y in range(N):
        for x in range(N):
            dx, dy = x - C, y - C - 1
            e = edge(dx, dy)
            if e <= 0:
                if e > -1.1:
                    c.set(x, y, INK)
                    continue
                v = .66 - (dx + dy) / (2.6 * big)
                if abs(vein(x, y) - .5) < .045 and f:
                    v += .28
                c.set(x, y, SAPC[1] if -2.3 < e and dx + dy > 0 else pick(SAPC[1:6], v))
    for x, y in ((-6, -9), (-7, -8), (-8, -7), (-8, -6), (-5, -10)):
        c.set(int(C + x * big / 17.0), int(C + y * big / 17.0 - 1), SAPC[6])
    if f:
        ring(c, SEAT + 2, SAPC[1:])
        seat(c, SAPC[4])
    else:
        for i, a in enumerate((90, 30, 150)):
            petal(c, a, 15, -3, lambda k: 6 * (1 - k * .8), lambda k, v, l: LEAF[2] if abs(v) < .6 else pick(LEAF[1:], l * .8), 0)


def spore(c, f):
    wide, high = ((14, 11), (19, 14), (27, 19))[f]
    skin = Noise("spore-s", 64, 4)
    base = 5
    for y in range(N):
        for x in range(N):
            dx, dy = x - C, y - C
            # The gills hang below the lip and the stem below them.
            if f and abs(dx) < 5 + max(0, dy - 16) * .3 and base < dy < (15, 18, 22)[f]:
                c.set(x, y, INK if abs(dx) > 3.6 + max(0, dy - 16) * .3 or dy > (13, 16, 20)[f] else pick(SPORE[3:], .8 - (dx + 5) / 10))
            g = (dx / (wide - 1.5)) ** 2 + ((dy - base) / (high * .42)) ** 2
            if dy >= base - 1 and g <= 1:
                c.set(x, y, INK if g > .72 else SPORE[1] if int(abs(dx) * (1.0 + dy * .02) + 40) % 3 == 0 else SPORE[3 if dx < 0 else 2])
    for y in range(N):
        for x in range(N):
            dx, dy = x - C, y - C
            e = (dx / wide) ** 2 + ((dy - base) / float(base + high)) ** 2
            if dy <= base + 1.4 - 1.6 * math.cos(dx / wide * 1.5) and e <= 1:
                k = math.sqrt(e)
                spot = skin(x, y) > .72 and .35 < k < .9
                c.set(x, y, INK if k > 1 - 1.3 / wide or dy > base - .6 else SPORE[6] if spot else pick(SPORE[2:6], .62 - (dx * .7 + dy + 6) / (1.7 * wide)))
    if f:
        ring(c, SEAT + 2, SPORE[1:])
        seat(c, SPORE[4])
        q = random.Random("spore-drift")
        for i in range((0, 5, 16)[f]):
            x, y = int(C + q.uniform(-28, 28)), int(C + q.uniform(9, 28))
            if (x, y) not in c.px and c.inside(x + 1, y + 1):
                c.set(x, y, SPORE[6 if i % 3 else 5]).set(x + 1, y, SPORE[4])


def bark(c, f):
    half = (12, 15, 19)[f]
    gap = (.4, .9, 2.6)[f]
    grain = Noise("bark-g", 64, 4)
    q = random.Random("bark-edge")
    bump = [[q.uniform(-1.4, 1.1) for _ in range(9)] for _ in range(4)]
    for y in range(N):
        for x in range(N):
            dx, dy = x - C, y - C
            m = max(abs(dx), abs(dy))
            side = 0 if m == -dy else 1 if m == dx else 2 if m == dy else 3
            along = dx if side in (0, 2) else dy
            t = clamp((along / half + 1) / 2) * 7.99
            e = half + (3 if f == 2 else 0) + bump[side][int(t)] * (1 - t % 1) + bump[side][int(t) + 1] * (t % 1) - max(0, min(abs(dx), abs(dy)) - half + 4) * .9
            if m > e:
                continue
            # The slab has split along both diagonals, and the split is full of sap.
            split = abs(abs(dx) - abs(dy)) * .7
            if split < gap and m > SEAT * .7 and m < e - 1:
                c.set(x, y, SOLAR[6] if split < gap * .4 and f == 2 else SOLAR[4] if f else WOOD[0])
                continue
            if m > e - 1.1 or split < gap + .8 and m > SEAT * .7:
                c.set(x, y, INK)
                continue
            r = m + (grain(x, y) - .5) * 1.6
            v = .62 - (dx + dy) / (3.6 * half) - (.24 if int(r) % 3 == 0 else 0)
            c.set(x, y, pick(WOOD[1:], v))
    if f:
        ring(c, SEAT + 2, WOOD[1:], .5, "ba")
        seat(c, WOOD[4])
        for a in ((-20, half + 3), (160, half + 2)) if f == 2 else ():
            leaf(c, C + math.cos(math.radians(a[0])) * (a[1] - 1), C + math.sin(math.radians(a[0])) * (a[1] - 1), a[0] - 25, 9)
    else:
        for r in (3, 6, 9):
            for i in range(-r, r + 1):
                for p in ((i, -r), (i, r), (-r, i), (r, i)):
                    c.set(int(C + p[0] + .5), int(C + p[1] + .5), WOOD[1])


SYSTEMS = (solar, cool, current, sap, spore, bark)


def blooms():
    """Patron order across; shut, half open and wide down."""
    im = Image.new("RGBA", (N * 6, N * 3), (0, 0, 0, 0))
    for i, fn in enumerate(SYSTEMS):
        for f in range(3):
            c = Canvas(N)
            fn(c, f)
            im.paste(c.image(), (i * N, f * N))
    return im


def corolla():
    """Petals for the outside of a square slot, in three stages. The slot covers the middle 40, so they are rooted along its sides."""
    red = ramp("#24090c", "#4c1518", "#7c2222", "#ad342c", "#d65540", "#f08a68")
    im = Image.new("RGBA", (N * 3, N), (0, 0, 0, 0))
    for f, reach in enumerate((5, 10, 14)):
        c = Canvas(N)
        back = lambda k, v, l: pick(red[:4], l * .7 + k * .25)
        front = lambda k, v, l: red[2] if abs(v) < .6 and k < .8 else pick(red[2:], l * .75 + k * .3)
        for side in range(4):
            a = math.radians(side * 90)
            for along in (-13, 0, 13):
                at = (math.cos(a) * 17 - math.sin(a) * along, math.sin(a) * 17 + math.cos(a) * along)
                petal(c, side * 90 + along * 1.2, 0, reach, lambda k: 7.5 * (1 - max(0, k - .45) ** 2 * 2.6), back, 1, at=at)
        for side in range(4):
            a = math.radians(side * 90)
            for along in (-7, 7):
                at = (math.cos(a) * 16 - math.sin(a) * along, math.sin(a) * 16 + math.cos(a) * along)
                petal(c, side * 90 + along * 1.6, 0, reach - 1, lambda k: 6.5 * (1 - max(0, k - .4) ** 2 * 2.4), front, 1, at=at)
        im.paste(c.image(), (f * N, 0))
    return im


def write():
    save(blooms(), "gui", "blooms.png")
    save(corolla(), "gui", "corolla.png")
    save(pods.pods(), "gui", "pods.png")
