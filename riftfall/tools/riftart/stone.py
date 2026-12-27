"""What the places are built of. Each surface is drawn 64 pixels wide, four blocks across, so that stones, bricks and
castings run over the edges of blocks and nothing repeats at every step. `rift_stone_*` picks its part by position."""
import math
import random

from .common import (ASSETS, BONE, BRIGHT, BRONZE, CLAY, FIRE, INK, IRON, OAK, SOOT, TALLOW, VERD, Canvas, Noise, clamp, fractal, mix, pick,
                     ramp, rgb, save, voronoi, write_json)

N = 64
# In the order of BlockStone.Kind.
KINDS = ("wall", "low", "plinth", "cornice", "carved", "pillar", "vault", "rib", "floor", "path", "tile", "base", "rock", "grave", "dirt", "panel")
ACTS = ("undercroft", "casting", "belfry")
METALS = ("plain", "green", "band", "letters", "lip", "clay", "hoop", "skin")

WET = ramp("#20261f", "#2f372d", "#434b3e", "#58604f", "#6d7562", "#848b75", "#9da28a")
DAMP = ramp("#141c19", "#1f2a25", "#2d3a32", "#3e4c40", "#50604f", "#677560", "#808b73")
EARTH = ramp("#15130f", "#231f18", "#342d22", "#463c2d", "#5a4e3b", "#6f624c")
SILT = ramp("#1a1d18", "#282b22", "#3a3c2f", "#4c4d3c", "#5f5e4a", "#76735b")
BRICK = ramp("#1a0f0c", "#2c1812", "#44241a", "#5c3022", "#753e2b", "#8d4e36", "#a56347")
FIREBRICK = ramp("#2a1f18", "#433225", "#5d4634", "#765a42", "#8d6e52", "#a48465")
SOOTY = ramp("#0f0c0b", "#191411", "#251c18", "#33261f", "#433128", "#553d31")
PLATE = ramp("#121313", "#1e2020", "#2c2e2d", "#3c3f3d", "#4f524e", "#686b64", "#868980")
SLAG = ramp("#0e0d0d", "#1a1817", "#282422", "#38322e", "#4a423c", "#615750")
PALE = ramp("#2e302f", "#474a47", "#62655f", "#7d7f76", "#96978b", "#aeada0", "#c5c3b3")
CRUST = ramp("#1f2222", "#313535", "#474b49", "#5f625d", "#787a72", "#92938a", "#aaa99c")
LEADC = ramp("#1c2124", "#2b3236", "#3c454a", "#505a5f", "#667075", "#818a8d", "#a0a8a8")
BOARD = ramp("#1b1510", "#2b2119", "#3f3023", "#54412f", "#6a543d", "#806a4f", "#97805f")

FONT = {
    "A": "01110 10001 10001 11111 10001 10001 10001", "B": "11110 10001 11110 10001 10001 10001 11110", "C": "01111 10000 10000 10000 10000 10000 01111",
    "D": "11110 10001 10001 10001 10001 10001 11110", "E": "11111 10000 11110 10000 10000 10000 11111", "F": "11111 10000 11110 10000 10000 10000 10000",
    "G": "01111 10000 10000 10011 10001 10001 01111", "H": "10001 10001 11111 10001 10001 10001 10001", "I": "111 010 010 010 010 010 111",
    "K": "10001 10010 11100 10010 10001 10001 10001", "L": "10000 10000 10000 10000 10000 10000 11111", "M": "10001 11011 10101 10101 10001 10001 10001",
    "N": "10001 11001 10101 10011 10001 10001 10001", "O": "01110 10001 10001 10001 10001 10001 01110", "P": "11110 10001 10001 11110 10000 10000 10000",
    "R": "11110 10001 10001 11110 10010 10001 10001", "S": "01111 10000 01110 00001 00001 10001 01110", "T": "11111 00100 00100 00100 00100 00100 00100",
    "U": "10001 10001 10001 10001 10001 10001 01110", "V": "10001 10001 10001 10001 01010 01010 00100", "W": "10001 10001 10001 10101 10101 11011 10001",
    "X": "10001 01010 00100 00100 01010 10001 10001", "Y": "10001 10001 01010 00100 00100 00100 00100", " ": "00 00 00 00 00 00 00", ".": "0 0 0 1 0 0 0",
    "J": "00111 00001 00001 00001 00001 10001 01110", "Q": "01110 10001 10001 10001 10101 10010 01101", "Z": "11111 00001 00010 00100 01000 10000 11111",
}


def text(s, x0=0):
    """Pixels of a line of seven-high capitals."""
    out = []
    for ch in s:
        rows = FONT[ch].split()
        out += [(x0 + x, y) for y, r in enumerate(rows) for x, b in enumerate(r) if b == "1"]
        x0 += len(rows[0]) + 1
    return out, x0


def width(s):
    return text(s)[1] - 1


# ---------------------------------------------------------------- bonds

def courses(seed, heights, lo, hi, step=1):
    """Courses of stones of random length whose upright joints never line up with those below. Wraps both ways."""
    r = random.Random("riftfall-c-%s" % seed)
    out, y, last = [], 0, []
    for h in heights:
        for _ in range(60):
            xs, x = [], r.randrange(0, hi, step)
            first = x
            while x < first + N:
                xs.append(x)
                x += r.randrange(lo, hi + 1, step)
            if first + N - xs[-1] < lo:
                xs.pop()
            if all(min(abs((a - b) % N), abs((b - a) % N)) > 2 for a in xs for b in last):
                break
        last = xs
        for i, a in enumerate(xs):
            out.append((a % N, y, (xs[i + 1] if i + 1 < len(xs) else first + N) - a, h))
        y += h
    assert y == N, y
    return out


def bricks(h=4, w=8, header=True):
    """English bond: a course of stretchers, then a course of headers."""
    out = []
    for i in range(N // h):
        k = w // 2 if header and i % 2 else w
        off = k // 2 if i % 2 else 0
        out += [((x + off) % N, i * h, k, h) for x in range(0, N, k)]
    return out


def flags(seed, unit=8, sizes=((2, 2), (3, 2), (2, 1), (2, 3), (1, 2), (2, 2), (1, 1))):
    """Paving of mixed sizes, fitted at random until the floor is full."""
    r = random.Random("riftfall-f-%s" % seed)
    n = N // unit
    grid, out = {}, []
    for y in range(n):
        for x in range(n):
            if (x, y) in grid:
                continue
            opts = [s for s in sizes if all(((x + a) % n, (y + b) % n) not in grid for a in range(s[0]) for b in range(s[1]))]
            w, h = r.choice(opts[:max(1, len(opts) - 1)])
            for a in range(w):
                for b in range(h):
                    grid[((x + a) % n, (y + b) % n)] = 1
            out.append((x * unit, y * unit, w * unit, h * unit))
    return out


def lay(seed, cells, stone, joint, tone=.5, vary=.22, grain=.34, edge=.16, chips=.35, soft=0, stain=None, cut=True):
    """Draws stones: each has its own tone, a lit upper left arris, a worn lower one and sometimes a broken corner."""
    r = random.Random("riftfall-l-%s" % seed)
    big, fine = fractal(seed, N, (16, 8), (2, 1)), Noise("%s-f" % seed, N, 2)
    c = Canvas(N)
    for (x0, y0, w, h) in cells:
        t = tone + (r.random() - .5) * vary * 2
        lean = (r.random() - .5) * .1
        broken = {k: r.randrange(1, 3) for k in ((0, 0), (1, 0), (0, 1), (1, 1)) if r.random() < chips * .5}
        for j in range(h):
            for i in range(w):
                x, y = (x0 + i) % N, (y0 + j) % N
                right, low = w - 1 - i, h - 1 - j
                if cut and (right == 0 or low == 0):
                    c.set(x, y, joint(x, y) if callable(joint) else joint)
                    continue
                gone = False
                for (a, b), k in broken.items():
                    gone |= (right - 1 if a else i) + (low - 1 if b else j) < k
                if gone:
                    c.set(x, y, mix(joint(x, y) if callable(joint) else joint, pick(stone, .2), .55))
                    continue
                v = t + lean * (i - w / 2.0) / max(1, w / 2) + (big(x, y) - .5) * grain + (fine(x, y) - .5) * grain * .45
                if edge:
                    if j == 0 or i == 0:
                        v += edge * (1 if j == 0 else .6) * (1 if fine(x + 9, y) > soft else 0)
                    if low == 1 or right == 1:
                        v -= edge * .7 * (1 if fine(x, y + 9) > soft else 0)
                if stain:
                    v += stain(x, y)
                c.set(x, y, pick(stone, clamp(v, .02, .98)))
    return c


def runs(seed, amount=.2, every=5):
    """Damp or soot that has run down from above. Fades with depth and wraps sideways."""
    r = random.Random("riftfall-r-%s" % seed)
    cols = [0.0] * N
    for _ in range(N // every):
        a, w, k = r.randrange(N), r.randrange(1, 4), .4 + r.random() * .6
        for i in range(-w, w + 1):
            cols[(a + i) % N] = max(cols[(a + i) % N], k * (1 - abs(i) / (w + 1.0)))
    n = Noise("%s-r" % seed, N, 8)
    return lambda x, y: -amount * cols[x] * (.4 + n(x, y))


def over(c, fn):
    """Recolours pixels in place: fn(x, y, old) -> new or None."""
    for (x, y), v in list(c.px.items()):
        n = fn(x, y, v[:3])
        if n is not None:
            c.px[(x, y)] = rgb(n) + (255,)
    return c


def band(rows):
    """One block-high moulding, repeated so that it looks the same wherever it is set. rows: 16 functions of x or colours."""
    c = Canvas(N)
    for y in range(N):
        f = rows[y % 16]
        for x in range(N):
            c.set(x, y, f(x) if callable(f) else f)
    return c


def moss(c, seed, level, cols=("#24392f", "#33503f", "#476651")):
    n, f = fractal("moss" + seed, N, (16, 8, 4), (3, 2, 1)), Noise("mossf" + seed, N, 2)

    def g(x, y, old):
        v = n(x, y) + (f(x, y) - .5) * .25
        if v > 1 - level:
            return mix(old, cols[2 if v > 1 - level * .55 else 1 if v > 1 - level * .8 else 0], .75)
    return over(c, g)


def inscribe(c, words, y0, light, dark, x0=2):
    """Letters sunk in stone or raised in metal: a dark side and a lit side."""
    pts, _ = text(words, x0)
    s = set(pts)
    for x, y in s:
        for k in range(0, N, 16):
            if (y0 % 16) + y < 16:
                c.set(x % N, (y0 + y + k) % N, dark)
                if (x + 1, y + 1) not in s:
                    c.set((x + 1) % N, (y0 + y + 1 + k) % N, light)
    return c


# ---------------------------------------------------------------- the undercroft: ashlar, clay tile and wet

def u_wall():
    return moss(lay("uw", courses("uw", (12, 10, 14, 9, 11, 8), 11, 23), WET, lambda x, y: WET[0], .55, .16, .3, .15, .5, .2, runs("uw", .18)), "uw", .23)


def u_low():
    c = lay("ul", courses("ul", (13, 11, 14, 12, 14), 13, 24), DAMP, lambda x, y: DAMP[0], .46, .16, .34, .12, .6, .3, runs("ul", .15, 4))
    return moss(c, "ul", .42)


def u_plinth():
    c = lay("up", [(x, y, 32, 16) for y in (0, 16, 32, 48) for x in ((0, 32) if y % 32 == 0 else (16, 48))], WET, WET[0], .5, .12, .3, 0, .4)

    def f(x, y, old):
        k = y % 16
        # A chamfer along the top that catches the light, and dirt gathered at the foot.
        return mix(old, WET[6], .55) if k == 0 else mix(old, WET[5], .5) if k < 4 else WET[1] if k == 4 else mix(old, DAMP[0], (k - 9) * .1) if k > 9 else None
    return moss(over(c, f), "up", .28)


def u_cornice():
    n = Noise("uc", N, 4)
    def tone(i):
        return lambda x: WET[int(clamp(i + (n(x, i * 3) > .66) - (n(x + 7, i * 5) < .3), 0, 6))]
    def billet(i):
        return lambda x: WET[1] if x % 8 > 4 else WET[int(clamp(i + (x % 8 == 0), 0, 6))]
    return band([tone(5), tone(4), tone(3), WET[1], billet(5), billet(4), billet(3), WET[0], tone(5), tone(5), tone(4), tone(3), tone(2), WET[1], tone(3), WET[0]])


def u_carved():
    """A rope laid along the wall in stone."""
    n = fractal("uvr", N, (8, 4), (2, 1))

    def strand(y):
        def f(x):
            k = (x + y) % 8
            return WET[max(0, (6, 5, 5, 4, 3, 2, 0, 1)[k] - (1 if y > 9 else 0) - (1 if y in (4, 11) else 0) - (1 if n(x, y) > .62 else 0))]
        return f
    return moss(band([WET[1], WET[5], WET[4], WET[0]] + [strand(y) for y in range(4, 12)] + [WET[0], WET[5], WET[3], WET[1]]), "uv", .2)


def u_pillar():
    n = fractal("ups", N, (8, 4), (2, 1))
    def f(x, y):
        k, j = x % 16, y % 32
        if j == 31:
            return WET[0]
        # Shafts cut in the round: light left of the middle, dark at each side.
        v = .74 - abs(k - 5) * .058 - (.18 if k > 13 or k == 0 else 0) + (n(x, y) - .5) * .28 + (.1 if j == 0 else 0)
        return pick(WET, clamp(v, 0, .98))
    return moss(Canvas(N).each(f), "ups", .18)


def u_vault():
    c = lay("uva", courses("uva", (6, 5, 6, 5, 5, 6, 5, 5, 6, 5, 5, 5), 7, 14), DAMP, DAMP[0], .4, .18, .36, .06, .4, .5, None)
    lime = fractal("lime", N, (16, 8), (2, 1))
    return moss(over(c, lambda x, y, o: mix(o, WET[5], .5) if lime(x, y) > .7 else None), "uva", .16)


def u_rib():
    n = Noise("urib", N, 4)
    return Canvas(N).each(lambda x, y: WET[0] if y % 32 == 31 or x % 32 == 31 else WET[int(clamp({0: 5, 1: 5, 2: 4, 13: 2, 14: 1, 15: 1}.get(x % 16, 3) + (n(x, y) > .68) - (n(x, y) < .25), 0, 6))])


def u_floor():
    c = lay("uf", flags("uf"), WET, WET[0], .47, .13, .28, .09, .6, .45)
    n = fractal("ufd", N, (16, 8), (2, 1))
    return moss(over(c, lambda x, y, o: mix(o, SILT[1], .5) if n(x, y) > .66 else None), "uf", .16)


def u_path():
    """Four hundred years of feet: the middles have dished and gone pale, and the joints have filled."""
    cells = flags("upth", 8, ((4, 2), (2, 4), (3, 2), (2, 2), (2, 1), (1, 2), (1, 1)))
    c = lay("upth", cells, WET, WET[1], .62, .08, .2, .05, .3, .6)
    for x0, y0, w, h in cells:
        for j in range(1, h - 2):
            for i in range(1, w - 2):
                d = math.hypot((i - w / 2.0) / (w / 2.0), (j - h / 2.0) / (h / 2.0))
                if d < .72:
                    p = ((x0 + i) % N, (y0 + j) % N)
                    c.px[p] = mix(c.px[p][:3], WET[6], .34 * (1 - d)) + (255,)
    return c


TILE_ART = [
    # A bell, a knot of rope, a pair of keys to nothing, a ringing hand. Buff slip pressed into red clay.
    ["................", "................", "......####......", ".....##..##.....", ".....######.....", "....########....", "....########....", "....########....", "...##########...", "...##########...", "..############..", "..############..", ".......##.......", ".......##.......", "................", "................"],
    ["................", ".##..........##.", "..##........##..", "...###....###...", ".....######.....", "......####......", "....##....##....", "...##..##..##...", "...##..##..##...", "....##....##....", "......####......", ".....######.....", "...###....###...", "..##........##..", ".##..........##.", "................"],
    ["................", "...##......##...", "..#..#....#..#..", "...##......##...", "....##....##....", ".....##..##.....", "......####......", ".......##.......", "......####......", ".....##..##.....", "....##....##....", "...##......##...", "..#..#....#..#..", "...##......##...", "................", "................"],
    ["................", "..############..", "..#..........#..", "..#.########.#..", "..#.#......#.#..", "..#.#.####.#.#..", "..#.#.#..#.#.#..", "..#.#.#..#.#.#..", "..#.#.####.#.#..", "..#.#......#.#..", "..#.########.#..", "..#..........#..", "..############..", "................", "................", "................"],
]


def u_tile():
    n, r = fractal("utile", N, (8, 4), (2, 1)), random.Random("riftfall-utile")
    red, buff = ramp("#2b201a", "#3e2c23", "#503a2d", "#624838"), ramp("#5f553f", "#776a4e", "#8d7f5f")
    worn = {(a, b): r.random() for a in range(4) for b in range(4)}

    def f(x, y):
        i, j, a, b = x % 16, y % 16, x // 16, y // 16
        if i == 15 or j == 15:
            return DAMP[0]
        w = worn[(a, b)]
        v = n(x, y)
        on = TILE_ART[(a + b * 2 + (b // 2)) % 4][j][i] == "#"
        base = pick(red, .3 + w * .3 + (v - .5) * .7 + (.12 if i == 0 or j == 0 else 0))
        return pick(buff, v * .8 + w * .15) if on and v > .3 + w * .3 else base
    return moss(Canvas(N).each(f), "utile", .2)


def rubble(seed, stone, dirt, count=62, gap=1.5):
    v, n = voronoi(seed, N, count), fractal(seed, N, (8, 4), (2, 1))

    def f(x, y):
        i, e = v(x, y)
        if e < gap:
            return pick(dirt, n(x, y) * .7)
        t = .28 + (i * 37 % 11) / 11.0 * .4 + (n(x, y) - .5) * .4
        # Lit where the next stone up and to the left is a different one.
        t += .18 if v(x - 1.6, y - 1.6)[0] != i else -.16 if v(x + 1.6, y + 1.6)[0] != i else 0
        return pick(stone, clamp(t, 0, .98))
    return Canvas(N).each(f)


def u_base():
    return moss(rubble("ubase", DAMP, EARTH), "ubase", .34)


def u_rock():
    c = rubble("urock", ramp("#1f211c", "#2d2f27", "#3e4035", "#515244", "#666554"), EARTH, 22, 3.4)
    r = random.Random("riftfall-urock")
    for _ in range(9):
        # Root ends in the cut earth.
        x, y = r.randrange(N), r.randrange(N)
        for _ in range(r.randrange(5, 13)):
            c.set(x % N, y % N, "#6b5a40")
            x, y = x + r.choice((-1, 0, 0, 1)), y + 1
    return c


def u_grave():
    """Ledger stones, each two blocks by four, with a border, a name and a date nobody can read."""
    c = lay("ug", [(0, 0, 32, 64), (32, 32, 32, 64)], DAMP, DAMP[0], .5, .1, .3, .12, .8, .3)
    n, r = Noise("ugw", N, 4), random.Random("riftfall-ug")
    names = (("JOHN", "WARE", "RANG"), ("ANN", "PELL", "DUG"))
    for k, (x0, y0) in enumerate(((0, 0), (32, 32))):
        for i in range(3, 28):
            for j in (3, 59):
                if n(x0 + i, y0 + j) > .25:
                    c.set(x0 + i, (y0 + j) % N, DAMP[1])
        for j in range(3, 60):
            for i in (3, 27):
                if n(x0 + i, y0 + j) > .25:
                    c.set(x0 + i, (y0 + j) % N, DAMP[1])
        # A bell at the head, cut in outline.
        for i, j in ((15, 7), (16, 7), (14, 8), (17, 8), (13, 9), (18, 9), (13, 10), (18, 10), (13, 11), (18, 11), (12, 12), (19, 12), (11, 13), (12, 13), (13, 13), (14, 13), (15, 13), (16, 13), (17, 13), (18, 13), (19, 13), (20, 13), (15, 15), (16, 15)):
            c.set(x0 + i, (y0 + j) % N, DAMP[0])
        for q, word in enumerate(names[k]):
            a = x0 + 16 - width(word) // 2
            for x, y in text(word, a)[0]:
                if n(x * 2, y0 + y) > .2:
                    c.set(x, (y0 + 20 + q * 10 + y) % N, DAMP[0])
    return moss(c, "ug", .26)


def u_dirt():
    n, f = fractal("usilt", N, (16, 8, 4), (3, 2, 1)), Noise("usf", N, 2)
    c = Canvas(N).each(lambda x, y: pick(SILT, .42 + (n(x, y) - .5) * 1.1 + (f(x, y) - .5) * .2 + (.1 if (y + int(n(x, 3) * 12)) % 9 == 0 else 0)))
    r = random.Random("riftfall-usilt")
    for _ in range(26):
        x, y = r.randrange(N), r.randrange(N)
        c.set(x, y, SILT[5]).set((x + 1) % N, y, SILT[4]).set(x, (y + 1) % N, SILT[0])
    return c


def boards(seed, wood, w=8, length=(26, 44), joint=None, tone=.5, nails=True, across=False):
    """Boards, upright unless `across`. Ends are staggered and nailed."""
    r, g, h = random.Random("riftfall-b-%s" % seed), Noise(seed + "g", N, 2), Noise(seed + "h", N, 8)
    c = Canvas(N)
    for b in range(N // w):
        t, y = tone + (r.random() - .5) * .3, r.randrange(N)
        ends = [y % N]
        while sum(length) and len(ends) < 2:
            ends.append((ends[-1] + r.randrange(*length)) % N)
        knots = [(r.randrange(2, w - 2), r.randrange(N)) for _ in range(r.randrange(0, 2))]
        for y in range(N):
            for i in range(w):
                x = b * w + i
                v = t + (g(x * 3, y // 5) - .5) * .5 + (h(x, y) - .5) * .25 + (.13 if i == 0 else -.1 if i == w - 2 else 0)
                col = pick(wood, clamp(v, .05, .98))
                if i == w - 1 or y in ends:
                    col = joint or wood[0]
                for kx, ky in knots:
                    d = abs(i - kx) + min((y - ky) % N, (ky - y) % N) * .6
                    col = wood[0] if d < 1 else wood[1] if d < 2 else col
                if nails and i in (1, w - 3) and any((y - e) % N in (2, N - 2) for e in ends):
                    col = IRON[4]
                c.set(*((y, x) if across else (x, y)), c=col)
    return c


def u_panel():
    """Oak panelling: stiles, rails and a sunk field, eight pixels off square to look hand cut."""
    c = boards("upan", OAK, 16, (90, 91), OAK[0], .5, False)

    def f(x, y, o):
        i, j = x % 32, y % 32
        if i in (0, 31) or j in (0, 31):
            return OAK[0]
        if 5 <= i <= 26 and 5 <= j <= 26:
            e = min(i - 5, 26 - i, j - 5, 26 - j)
            if e == 0:
                return OAK[0] if i == 5 or j == 5 else OAK[5]
            if e < 3:
                return mix(o, OAK[1], .45)
            # The folds of the carved cloth
            return OAK[(4, 5, 3, 2, 3, 4, 2, 1)[(i - 8) % 8]] if 7 < j < 24 or (i - 8) % 8 in (1, 2, 5) else None
        return OAK[5] if i == 1 or j == 1 else None
    return over(c, f)


# ---------------------------------------------------------------- the casting floor: brick, iron and heat

def c_wall():
    c = lay("cw", bricks(), BRICK, lambda x, y: SOOTY[4], .72, .2, .2, .1, .12, .2, runs("cw", .22, 4))
    n = fractal("cwp", N, (16, 8), (2, 1))
    return over(c, lambda x, y, o: mix(o, SOOT, .4) if n(x, y) > .74 else mix(o, SOOT, .2) if n(x, y) > .62 else None)


def c_low():
    c = lay("cl", bricks(), BRICK, SOOTY[2], .6, .2, .2, .08, .2, .3)
    n = fractal("clp", N, (16, 8, 4), (3, 2, 1))
    # Glazed where metal has spat on it.
    return over(c, lambda x, y, o: mix(o, SOOT, .5) if n(x, y) > .6 else mix(o, SOOT, .25) if n(x, y) > .45 else BRONZE[3] if n(x + 31, y + 9) > .76 else None)


def c_plinth():
    n = fractal("cpl", N, (8, 4), (2, 1))

    def f(x, y):
        i, j = x % 32, y % 16
        if j == 15 or i == 31:
            return PLATE[0]
        if i in (3, 27) and j in (4, 11):
            return PLATE[6]
        if i in (4, 28) and j in (5, 12) or i in (3, 27) and j in (5, 12):
            return PLATE[1]
        return pick(PLATE, .46 + (n(x, y) - .5) * .5 + (.24 if j == 0 else .12 if i == 0 else 0) - (.1 if j > 12 else 0))
    c = Canvas(N).each(f)
    rust = fractal("cplr", N, (8, 4), (2, 1))
    return over(c, lambda x, y, o: mix(o, "#6a3a1f", .5) if rust(x, y) > .68 else None)


def c_cornice():
    n = Noise("cc", N, 2)
    def b(t):
        return lambda x: SOOTY[0] if x % 8 == 7 else BRICK[int(clamp(t + (n(x // 8 * 8, t) > .6) - (n(x, t) < .2), 0, 6))]
    def d(t):
        return lambda x: SOOTY[0] if x % 8 > 3 else BRICK[t + (x % 8 == 0)]
    return band([b(4), b(3), b(3), SOOTY[0], d(5), d(4), d(4), d(3), SOOTY[0], b(5), b(4), b(3), SOOTY[0], b(3), b(2), SOOTY[0]])


def c_carved():
    """A riveted strap with a raised zigzag down the middle of it."""
    n, m = fractal("ccv", N, (8, 4), (2, 1)), fractal("ccvr", N, (16, 8), (2, 1))

    def f(x, y):
        i = y % 16
        z = abs(x % 8 - 4) + 6
        if i in (0, 15):
            return PLATE[0]
        if i in (z, z + 1):
            return BRONZE[5] if i == z else BRONZE[3]
        if i == z + 2:
            return PLATE[0]
        if x % 16 == 8 and i in (3, 13):
            return PLATE[6]
        v = pick(PLATE, clamp(.4 + (n(x, y) - .5) * .4 + (.3 if i == 1 else -.25 if i == 14 else 0), 0, .98))
        return mix(v, "#5e3620", .5) if m(x, y) > .66 else v
    return Canvas(N).each(f)


def c_pillar():
    n = fractal("cpi", N, (8, 4), (2, 1))

    def f(x, y):
        i, j = x % 16, y % 32
        if i in (0, 15):
            return PLATE[1]
        if i in (2, 13) and j % 8 == 3:
            return PLATE[6]
        if i in (2, 13) and j % 8 == 4:
            return PLATE[0]
        if i in (4, 11):
            return PLATE[1 if i == 4 else 5]
        v = .44 + (n(x, y) - .5) * .5 + (.14 if i in (1, 12) else 0) - (.12 if 4 < i < 11 else 0)
        return PLATE[0] if j == 31 else pick(PLATE, v)
    c, rust = Canvas(N).each(f), fractal("cpir", N, (16, 4), (2, 1))
    return over(c, lambda x, y, o: mix(o, "#6a3a1f", .55) if rust(x, y) > .64 else None)


def c_vault():
    return over(lay("cv", bricks(), SOOTY, SOOTY[0], .56, .22, .3, .1, .2, .3), lambda x, y, o: mix(o, BRICK[2], .35) if (x // 8 * 5 + y // 4 * 3) % 7 < 2 else None)


def c_rib():
    n = Noise("crib", N, 4)
    return Canvas(N).each(lambda x, y: PLATE[6] if x % 16 in (3, 12) and y % 16 == 7 else PLATE[1] if x % 16 in (3, 12) and y % 16 == 8 else PLATE[int(clamp({0: 5, 1: 4, 14: 1, 15: 0}.get(x % 16, 2) + (n(x, y) > .7), 0, 6))])


def herringbone(seed, stone, joint):
    """Pairs of bricks set at right angles. The pattern closes on itself every 32 pixels."""
    n, r = fractal(seed, N, (16, 4), (2, 1)), random.Random("riftfall-h-%s" % seed)
    tones = {}

    def f(x, y):
        k = (x // 8 - y // 8) % 4
        u, v = x // 8, y // 8
        if k == 0 or k == 1:
            cell, i, j, w, h = ("h", (u - k) % 8, v), x % 8 + k * 8, y % 8, 16, 8
        else:
            # Uprights: the pair above or below completes the brick.
            top = (u - (v - 1)) % 4 in (2, 3) and k == 2
            cell, i, j, w, h = ("v", u, (v - (1 if k == 2 else 0)) % 8), x % 8, y % 8 + (8 if k == 2 else 0), 8, 16
        t = tones.setdefault(cell, r.random())
        if i == w - 1 or j == h - 1:
            return joint
        q = .34 + t * .34 + (n(x, y) - .5) * .4 + (.12 if i == 0 or j == 0 else 0)
        return pick(stone, clamp(q, .02, .98))
    return Canvas(N).each(f)


def c_floor():
    c = herringbone("cf", FIREBRICK, SOOTY[2])
    n = fractal("cfs", N, (16, 8, 4), (3, 2, 1))
    return over(c, lambda x, y, o: mix(o, SOOT, .45) if n(x, y) > .66 else mix(o, SOOT, .2) if n(x, y) > .54 else None)


def c_path():
    """Iron floor plates with a raised pattern, bright where boots have been over them."""
    n = fractal("cpa", N, (16, 8), (2, 1))

    def f(x, y):
        i, j = x % 32, y % 32
        if i == 31 or j == 31:
            return PLATE[0]
        if (i, j) in ((2, 2), (28, 2), (2, 28), (28, 28)):
            return PLATE[6]
        a, b = x % 8, y % 8
        odd = (x // 8 + y // 8) % 2
        on = abs(a - b) < 1 and 1 <= a <= 5 if odd else a + b == 6 and 1 <= a <= 5
        near = (abs(a - b - 1) < 1 and 1 <= b <= 5) if odd else (a + b == 7 and 2 <= a <= 6)
        v = .36 + (n(x, y) - .5) * .55 + (.1 if i == 0 or j == 0 else 0)
        return pick(PLATE, clamp(v + (.32 if on else -.16 if near else 0), 0, .98))
    c = Canvas(N).each(f)
    rust = fractal("cpar", N, (16, 4), (2, 1))
    return over(c, lambda x, y, o: mix(o, "#5e3620", .5) if rust(x, y) > .68 else None)


def c_tile():
    """The sand bed, raked, with drips of bronze that missed."""
    n, f = fractal("cs", N, (16, 8), (2, 1)), Noise("csf", N, 2)
    sand = ramp("#2b1f17", "#453426", "#5f4835", "#785d45", "#907257")
    c = Canvas(N).each(lambda x, y: pick(sand, clamp(.45 + (n(x, y) - .5) * .5 + (f(x, y) - .5) * .25 + (.2 if (y + int(3 * math.sin(x * math.pi / 32))) % 8 == 0 else -.14 if (y + int(3 * math.sin(x * math.pi / 32))) % 8 == 1 else 0), 0, .98)))
    r = random.Random("riftfall-cs")
    for _ in range(7):
        x, y = r.randrange(N), r.randrange(N)
        for a, b, k in ((0, 0, 6), (1, 0, 5), (0, 1, 4), (1, 1, 3), (2, 1, 2)):
            c.set((x + a) % N, (y + b) % N, BRONZE[k])
    return c


def c_base():
    return rubble("cbase", ramp("#17100d", "#261914", "#38241b", "#4c3024", "#60402f"), SOOTY, 70, 1.4)


def c_rock():
    c = rubble("crock", SLAG, SOOTY, 40, 1.8)
    r = random.Random("riftfall-crockb")
    for _ in range(9):
        # Beads of bronze that ran in with the slag.
        x, y = r.randrange(N), r.randrange(N)
        for a, b, k in ((0, 0, 4), (1, 0, 3), (0, 1, 3), (1, 1, 2), (2, 1, 2))[:r.randrange(2, 6)]:
            c.set((x + a) % N, (y + b) % N, BRONZE[k])
    return c


def c_grave():
    """Setting-out floor: the profile of the bell chalked full size, with the founder's sums beside it."""
    c = lay("cg", [(x, y, 32, 32) for x in (0, 32) for y in (0, 32)], SLAG, SOOTY[0], .42, .06, .24, .08, .4, .3)
    chalk, n = rgb("#a9a08c"), Noise("chalk", N, 2)

    def dot(x, y, k=.8):
        if n(x, y) > .18:
            c.px[(x % N, y % N)] = mix(c.px[(x % N, y % N)][:3], chalk, k) + (255,)
    prof = lambda t: 1 - t * 1.4 if t < .12 else .83 - (t - .12) * .55 if t < .45 else .65 - (t - .45) * .25 if t < .8 else .56 - (t - .8) * 1.6
    for i in range(160):
        t = i / 160.0
        y = 58 - t * 50
        for s in (-1, 1):
            dot(int(round(32 + s * prof(t) * 26)), int(round(y)))
            if t < .95:
                dot(int(round(32 + s * (prof(t) * 26 - 3))), int(round(y)), .4)
    for y in range(4, 62):
        if y % 6 < 4:
            dot(32, y, .5)
    for x in range(8, 57):
        dot(x, 58, .7)
    for x in range(20, 45):
        if x % 4 < 2:
            dot(x, 33, .6)
    for word, x, y in (("XII", 2, 3), ("IX", 52, 5)):
        for a, b in text(word, x)[0]:
            dot(a, b + y, .7)
    return c


def c_dirt():
    n, f = fractal("cash", N, (16, 8, 4), (2, 2, 1)), Noise("cashf", N, 2)
    ash = ramp("#151311", "#23201d", "#35302b", "#48423b", "#5d564c", "#746c60")
    c = Canvas(N).each(lambda x, y: pick(ash, .4 + (n(x, y) - .5) * 1.1 + (f(x, y) - .5) * .4))
    r = random.Random("riftfall-cash")
    for _ in range(30):
        x, y = r.randrange(N), r.randrange(N)
        c.set(x, y, SLAG[0]).set((x + 1) % N, y, SLAG[1]).set(x, (y - 1) % N, ash[5])
    for _ in range(7):
        c.set(r.randrange(N), r.randrange(N), FIRE[2])
    return c


def c_panel():
    c = boards("cpan", ramp("#1a110c", "#281a12", "#3b271a", "#503624", "#66472f", "#7a583b"), 16, (20, 40), None, .46)
    n = fractal("cpans", N, (16, 8), (2, 1))
    return over(c, lambda x, y, o: mix(o, SOOT, .5) if n(x, y) > .6 else None)


# ---------------------------------------------------------------- the belfry: pale stone, lead and oak

def b_wall():
    c = lay("bw", courses("bw", (16, 11, 13, 10, 14), 13, 26), PALE, PALE[1], .6, .11, .26, .1, .5, .3, runs("bw", .24, 3))
    n = fractal("bwc", N, (16, 8), (2, 1))
    return over(c, lambda x, y, o: mix(o, CRUST[1], .5) if n(x, y) > .72 else None)


def b_low():
    c = lay("bl", courses("bl", (16, 16, 16, 16), 16, 30), CRUST, CRUST[0], .56, .11, .3, .1, .6, .3, runs("bl", .2, 3))
    return moss(c, "bl", .2, ("#4b4a34", "#6b6741", "#8d8751"))


def b_plinth():
    c = lay("bp", [(x, y, 32, 16) for y in (0, 16, 32, 48) for x in ((0, 32) if y % 32 == 0 else (16, 48))], PALE, PALE[0], .56, .08, .24, 0, .4)
    return over(c, lambda x, y, o: mix(o, PALE[6], .6) if y % 16 == 0 else mix(o, PALE[5], .4) if y % 16 < 4 else PALE[1] if y % 16 == 4 else mix(o, CRUST[1], (y % 16 - 9) * .09) if y % 16 > 9 else None)


def b_cornice():
    n = Noise("bc", N, 4)
    def t(i):
        return lambda x: PALE[int(clamp(i + (n(x, i * 3) > .68) - (n(x + 5, i * 5) < .3), 0, 6))]
    def leaf(rows):
        return lambda x: PALE[int(rows[x % 8])]
    return band([t(5), t(4), t(4), PALE[1], leaf("25666521"), leaf("24565421"), leaf("12454211"), leaf("11242111"), PALE[0], t(5), t(4), t(3), PALE[1], t(3), t(2), PALE[0]])


def b_carved():
    """Strokes in fives, the way ringers count."""
    c = lay("bcv", [(0, y, 64, 16) for y in range(0, 64, 16)], PALE, PALE[1], .6, .02, .22, .1, 0, cut=False)

    def f(x, y, o):
        i, j = x % 16, y % 16
        if j in (1, 13):
            return PALE[6 if j == 1 else 5]
        if j in (0, 2, 14, 15):
            return PALE[1]
        slash = abs(i - 13.5 + (j - 4) * 12 / 7.0) < 1 if 4 <= j <= 11 else False
        if slash or 4 <= j <= 11 and i in (3, 6, 9, 12):
            return PALE[0]
    return over(c, f)


LINES = (("HERE I LIE.", "MIND THE DEEP", "RUNG FOR ALL", "HUSH NOW.", "NINE FOR A MAN", "SHE CAME DOWN"),
         ("POUR SLOW.", "KEEP IT DRY", "TIN GOES LAST", "WEIGH TWICE", "LET IT COOL", "NO WHISTLING"),
         ("I CALL. COME.", "HANDS OFF", "MIND THE EDGE", "SIX TO A PEAL", "LOCK UP AFTER", "RING ME DOWN"))


def mottoes(act):
    """The six lines one act has to say, each on a slab five blocks long with its own border."""
    n, m = fractal("motto%d" % act, 128, (16, 8, 4), (3, 2, 1)), fractal("mottom%d" % act, 128, (16, 8), (2, 1))
    r = (WET, PLATE, PALE)[act]
    c = Canvas(128)
    for y in range(96):
        for x in range(80):
            j, edge = y % 16, min(x, 79 - x)
            v = pick(r, clamp(.56 - .16 * (act == 1) + (n(x, y) - .5) * .45, 0, .98))
            c.set(x, y, r[0] if j in (0, 15) or edge == 0 else r[6] if j == 1 else r[5] if edge == 1 and act != 1 else r[1] if j in (2, 14) else r[5] if j == 13 else v)
            if act == 0 and m(x, y) > .68:
                c.set(x, y, mix(c.px[(x, y)], "#33503f", .7))
    for k, words in enumerate(LINES[act]):
        w = width(words)
        assert w <= 76, words
        pts = [(x, y + k * 16 + 4) for x, y in text(words, (80 - w) // 2)[0]]
        s = set(pts)
        for x, y in pts:
            if (x + 1, y + 1) not in s:
                c.set(x + 1, y + 1, r[0] if act == 1 else r[6])
        for x, y in pts:
            c.set(x, y, BRONZE[6 if y % 16 < 6 else 5] if act == 1 else r[0])
    return c


def lettering():
    for act, name in enumerate(ACTS):
        im = mottoes(act)
        save(im.image().convert("RGB"), "blocks", name + "_mottoes.png")
        for half in range(2):
            v = {}
            for i in range(16):
                k, at = divmod(min(i, 14), 5)
                x, y = at * 2, (k + half * 3) * 2
                n = "%s_%d_%d" % (name, half, i)
                faces = {f: {"uv": [x, y, x + 2, y + 2], "texture": "#s", "cullface": f} for f in ("north", "south", "west", "east")}
                faces.update({f: {"texture": "#cap", "cullface": f} for f in ("up", "down")})
                write_json({"textures": {"s": "riftfall:blocks/%s_mottoes" % name, "cap": "riftfall:blocks/%s_step" % name, "particle": "riftfall:blocks/%s_step" % name}, "elements": [{"from": [0, 0, 0], "to": [16, 16, 16], "faces": faces}]},
                           ASSETS, "models", "block", "motto", n + ".json")
                v["piece=%d" % i] = {"model": "riftfall:motto/" + n}
            write_json({"variants": v}, ASSETS, "blockstates", "rift_motto_%d.json" % (act * 2 + half))


def b_pillar():
    n = fractal("bps", N, (8, 4), (2, 1))
    return Canvas(N).each(lambda x, y: PALE[1] if y % 32 == 31 else pick(PALE, clamp(.86 - abs(x % 16 - 5) * .055 - (.2 if x % 16 in (0, 14, 15) else 0) + (n(x, y) - .5) * .24, 0, .98)))


def b_vault():
    return boards("bv", BOARD, 8, (28, 40), None, .4, True, True)


def b_rib():
    c = boards("bri", OAK, 16, (90, 91), OAK[0], .55, False)
    return over(c, lambda x, y, o: OAK[5] if x % 16 == 0 else OAK[0] if x % 16 == 15 else IRON[3] if y % 32 in (4, 5, 6) else IRON[5] if y % 32 == 3 else IRON[1] if y % 32 == 7 else None)


def b_floor():
    c = lay("bf", flags("bf", 16, ((2, 1), (1, 2), (2, 2), (1, 1))), PALE, CRUST[0], .52, .1, .24, .08, .5, .4)
    n = fractal("bfc", N, (16, 8), (2, 1))
    return over(c, lambda x, y, o: mix(o, CRUST[2], .55) if n(x, y) > .62 else None)


def b_path():
    cells = [(x, y, 32, 32) for x in (0, 32) for y in (0, 32)]
    c = lay("bpa", cells, PALE, CRUST[1], .7, .06, .18, .07, .4, .4)
    # Cramps of bronze across the joints, rubbed by everyone who came to wind the clock.
    for x, y, up in ((31, 15, 0), (31, 47, 0), (63, 15, 0), (63, 47, 0), (15, 31, 1), (47, 31, 1), (15, 63, 1), (47, 63, 1)):
        for i in range(-3, 4):
            a, b = (x, y + i) if up else (x + i, y)
            c.set(a % N, b % N, BRONZE[6 if i < 0 else 5])
            a, b = (x + 1, y + i) if up else (x + i, y + 1)
            c.set(a % N, b % N, BRONZE[3])
    return c


def b_tile():
    """Sheets of lead, each lapped over a wooden roll."""
    n, r = fractal("lead", N, (16, 8), (2, 1)), random.Random("riftfall-lead")

    def f(x, y):
        i = x % 16
        j = (y + (16 if x // 16 % 2 else 0)) % 32
        if j == 31:
            return LEADC[0]
        v = .5 + (n(x, y) - .5) * .6 + {0: -.2, 1: .1, 2: .34, 3: .2, 4: -.12, 5: -.22}.get(i, 0) + (.16 if j == 0 else 0)
        return pick(LEADC, clamp(v, 0, .98))
    c = Canvas(N).each(f)
    for x, y in text("T W", 24)[0]:
        # Plumbers scratch their initials; this one was here in the dry.
        c.set(x, y + 40, LEADC[1])
    return c


def b_base():
    return lay("bb", courses("bb", (9, 8, 10, 9, 8, 10, 10), 9, 18), CRUST, CRUST[0], .46, .16, .34, .12, .7, .3)


def b_rock():
    return rubble("brock", CRUST, ramp("#1c1e1d", "#2a2d2b", "#3b3e3b"), 30, 2)


def b_grave():
    """Slates in courses, each tail cut round, a few slipped."""
    n, r = fractal("slate", N, (8, 4), (2, 1)), random.Random("riftfall-slate")
    tone = {(a, b): r.random() for a in range(8) for b in range(8)}
    sl = ramp("#14181a", "#212729", "#30383a", "#414a4b", "#545e5e", "#6b7573")

    def f(x, y):
        row = y // 8
        xx = x + (4 if row % 2 else 0)
        i, j, k = xx % 8, y % 8, (xx // 8 % 8, row)
        if j > 5 and (i < 1 or i > 6) or i == 7 or j == 7:
            return sl[0]
        t = tone[k]
        return pick(sl, clamp(.34 + t * .3 + (n(x, y) - .5) * .4 + (.16 if i == 0 else 0) + (.1 if j == 6 else -.18 if j == 0 else 0), 0, .98))
    return moss(Canvas(N).each(f), "slate", .14, ("#4b4a34", "#6b6741", "#8d8751"))


def b_dirt():
    """Boards under two hundred years of pigeons."""
    c = boards("bg", BOARD, 8, (26, 40), None, .42, True)
    n, r = fractal("guano", N, (16, 8, 4), (2, 2, 1)), random.Random("riftfall-guano")
    over(c, lambda x, y, o: mix(o, "#b9b6a6", .75) if n(x, y) > .68 else mix(o, "#8b8876", .5) if n(x, y) > .6 else None)
    for _ in range(8):
        # Straws
        x, y, d = r.randrange(N), r.randrange(N), r.choice((-1, 1))
        for i in range(5):
            c.set((x + i) % N, (y + i * d // 2) % N, "#a08d5c")
    return c


def b_panel():
    """Belfry louvres: broad sloping slats that let the sound out and most of the rain."""
    n = Noise("louvre", N, 4)

    def f(x, y):
        j = y % 16
        if x % 32 in (0, 31):
            return BOARD[1]
        if j > 11:
            return ramp("#050707", "#0a0e0f")[j < 14]
        v = {0: 6, 1: 5, 2: 5, 9: 3, 10: 2, 11: 1}.get(j, 4) + (1 if n(x // 3, y * 3) > .7 else -1 if n(x // 3, y * 3) < .3 else 0)
        return BOARD[int(clamp(v, 0, 6))]
    return Canvas(N).each(f)


# ---------------------------------------------------------------- metal and clay, for bells too big to be one block

def m_plain():
    n, f = fractal("mp", N, (32, 16, 8), (3, 2, 1)), Noise("mpf", N, 2)
    c = Canvas(N).each(lambda x, y: pick(BRONZE[2:7], clamp(.5 + (n(x, y) - .5) * .9 + (f(x, y) - .5) * .14, 0, .98)))
    run = runs("mp", 1, 5)
    return over(c, lambda x, y, o: mix(o, VERD[3], .55) if run(x, y) < -.62 else mix(o, BRONZE[1], .3) if run(x, y) < -.45 else None)


def m_green():
    n, f, m = fractal("mg", N, (32, 16, 8, 4), (3, 3, 2, 1)), Noise("mgf", N, 2), fractal("mgm", N, (16, 8), (2, 1))
    c = Canvas(N).each(lambda x, y: pick(BRONZE[1:5], n(x, y)) if m(x, y) > .64 else mix(pick(VERD, clamp(.36 + (n(x, y) - .5) * 1.0 + (f(x, y) - .5) * .16, 0, .98)), "#4a4a3c", .38 if m(x, y) > .5 else .24))
    run = runs("mg", 1, 4)
    return over(c, lambda x, y, o: mix(o, VERD[6], .4) if run(x, y) < -.6 else mix(o, VERD[0], .35) if run(x, y) < -.42 else None)


def m_band():
    def strand(y):
        def f(x):
            k = (x + y) % 8
            return BRONZE[(6, 5, 5, 4, 3)[k] - (1 if y > 8 else 0)] if k < 5 and not (y in (5, 10) and k in (0, 4)) else VERD[2]
        return f
    return band([BRONZE[1], BRONZE[6], BRONZE[4], BRONZE[2], VERD[1]] + [strand(y) for y in range(5, 11)] + [VERD[1], BRONZE[6], BRONZE[4], BRONZE[2], BRONZE[1]])


def m_letters():
    """One block of inscription is four letters; the whole line is on every bell of the ring."""
    c = band([BRONZE[1], BRONZE[6], BRONZE[3], VERD[1]] + [VERD[2]] * 8 + [VERD[1], BRONZE[6], BRONZE[3], BRONZE[1]])
    n = Noise("ml", N, 4)
    over(c, lambda x, y, o: VERD[3] if 3 < y % 16 < 12 and n(x, y) > .6 else None)
    pts, _ = text("I MOURN ALL.", 1)
    for x, y in pts:
        for k in range(0, 64, 16):
            c.set((x + 1) % N, y + 5 + k, VERD[0])
    for x, y in pts:
        for k in range(0, 64, 16):
            c.set(x % N, y + 4 + k, BRIGHT[4] if y < 5 else BRIGHT[3])
    return c


def m_lip():
    n = fractal("mlip", N, (16, 8, 4), (2, 2, 1))
    return Canvas(N).each(lambda x, y: pick(BRIGHT[1:6], clamp(.5 + (n(x, y) - .5) * .9 + (.2 if y % 16 < 2 else -.2 if y % 16 > 13 else 0), 0, .98)))


def m_clay():
    n, f = fractal("mc", N, (16, 8, 4), (3, 2, 1)), Noise("mcf", N, 2)
    c = Canvas(N).each(lambda x, y: mix(pick(CLAY[1:5], clamp(.5 + (n(x, y) - .5) * .8 + (f(x, y) - .5) * .2 + (.07 if y % 7 == 0 else 0), 0, .98)), "#6b5a45", .36))
    r = random.Random("riftfall-mc")
    for _ in range(22):
        x, y, d = r.randrange(N), r.randrange(N), r.choice((-1, 0, 1))
        for i in range(4):
            c.set((x + i) % N, (y + i * d // 2) % N, "#97805a" if i < 3 else "#786142")
    for _ in range(5):
        # Drying cracks
        x, y = r.randrange(N), r.randrange(N)
        for _ in range(r.randrange(8, 16)):
            c.set(x % N, y % N, CLAY[0])
            x, y = x + r.choice((-1, 0, 1)), y + r.choice((0, 1, 1))
    return c


def m_hoop():
    c = m_clay()
    return over(c, lambda x, y, o: {4: IRON[1], 5: IRON[5], 6: IRON[4], 7: IRON[3], 8: IRON[2], 9: CLAY[0]}.get(y % 16) if x % 32 not in (6, 7) or y % 16 not in (5, 6, 7) else IRON[6])


def m_skin():
    """Bronze an hour after the pour: black skin, and what is still under it."""
    n = fractal("mskin", N, (16, 8), (2, 1))

    def f(x, y):
        e = abs(n(x, y) - .5)
        return FIRE[4] if e < .012 else FIRE[2] if e < .035 else FIRE[1] if e < .06 else pick(SLAG[:4], n(x + 13, y + 5))
    return Canvas(N).each(f)


# ---------------------------------------------------------------- files

def sheets():
    for act, k in zip(ACTS, "ucb"):
        for kind in KINDS:
            yield act + "_" + kind, globals()["%s_%s" % (k, kind)]
    for m in METALS:
        yield "metal_" + m, globals()["m_" + m]


def tiles():
    """Sixty-four cubes, one for every place in a four-block grid. Each shows its own sixteenth of the sheet on each face."""
    for i in range(64):
        x, y, z = i & 3, i >> 2 & 3, i >> 4 & 3
        faces = {}
        for f, (u, v) in (("down", (x, 3 - z)), ("up", (x, z)), ("north", (3 - x, 3 - y)), ("south", (x, 3 - y)), ("west", (z, 3 - y)), ("east", (3 - z, 3 - y))):
            faces[f] = {"uv": [u * 4, v * 4, u * 4 + 4, v * 4 + 4], "texture": "#cap" if f in ("up", "down") else "#side", "cullface": f}
        write_json({"textures": {"particle": "#side"}, "elements": [{"from": [0, 0, 0], "to": [16, 16, 16], "faces": faces}]},
                   ASSETS, "models", "block", "tile", "t%d.json" % i)


def state(name, prefix, kinds, caps):
    k = {}
    for n in kinds:
        # A tile is laid on a slab, and the slab is what shows from the side.
        side = "riftfall:blocks/%s_%s" % (prefix, "plinth" if n == "tile" else n)
        k[n] = {"textures": {"side": side, "cap": "riftfall:blocks/%s_%s" % (prefix, caps[n]) if n in caps else side}}
    write_json({"forge_marker": 1, "defaults": {"model": "riftfall:tile/t0"}, "variants": {"tile": {str(i): {"model": "riftfall:tile/t%d" % i} for i in range(64)}, "type": k}},
               ASSETS, "blockstates", name + ".json")


def step(stone, seed, nosing):
    """One tread: the front edge worn down in the middle and polished by it."""
    n = fractal("step" + seed, 16, (8, 4), (2, 1))
    return Canvas(16).each(lambda x, y: stone[0] if y == 15 else mix(pick(stone, clamp(.5 + (n(x, y) - .5) * .6 + (.24 if y == 0 else .1 if y == 1 else -.12 if y > 12 else 0), 0, .98)), nosing, .3 if y < 2 and 3 < x < 13 else 0))


def girder():
    n = Noise("girder", 16, 4)
    return Canvas(16).each(lambda x, y: PLATE[6] if (x, y) in ((3, 4), (11, 4), (3, 11), (11, 11)) else PLATE[0] if (x, y - 1) in ((3, 4), (11, 4), (3, 11), (11, 11)) else
                           mix(PLATE[{0: 6, 1: 5, 2: 1, 13: 4, 14: 2, 15: 0}.get(y, 3)], "#6a3a1f", .5 if n(x, y) > .68 else 0))


def slate_loose():
    n = Noise("slate-l", 16, 4)
    return Canvas(16).each(lambda x, y: pick(ramp("#212729", "#30383a", "#414a4b", "#545e5e"), .5 + (n(x, y) - .5) * .8 + (.2 if y < 2 else 0)))


def moving(frames, fn):
    """Frames stacked downwards, as the game wants them."""
    from PIL import Image
    im = Image.new("RGBA", (N, N * frames))
    for k in range(frames):
        for y in range(N):
            for x in range(N):
                im.putpixel((x, y + N * k), fn(x, y, k / float(frames)))
    return im


def waves(seed, n=5):
    """Sines with whole numbers of waves across the sheet and through the loop, so it joins up in space and time."""
    r = random.Random("riftfall-w-%s" % seed)
    ws = []
    while len(ws) < n:
        a, b = r.randrange(-3, 4), r.randrange(-3, 4)
        if a or b:
            ws.append((a, b, r.choice((-2, -1, 1, 2)), r.random() * 6.28))
    return lambda x, y, t: sum(math.sin(2 * math.pi * ((a * x + b * y) / float(N) + c * t) + p) for a, b, c, p in ws) / n


def black_water():
    """Still, deep and a little green. Only the crests show."""
    w, v, n = waves("deep"), waves("deep2", 4), fractal("deep", N, (16, 8), (2, 1))

    def f(x, y, t):
        e = abs(w(x + 3 * v(y, x, t), y + 3 * v(x, y, t), t))
        k = w(x, y, t) * .3 + (n(x, y) - .5) * .5 + .5
        if e < .022:
            return rgb("#7fa79a") + (215,)
        if e < .055:
            return rgb("#47695f") + (205,)
        return rgb(pick(ramp("#0f201d", "#142926", "#1a3430", "#22413a"), clamp(k, 0, .98))) + (200,)
    return moving(16, f)


def film():
    """A hand's depth over a floor: nearly clear, with thin moving lines of light."""
    w, v = waves("film", 6), waves("film2", 4)

    def f(x, y, t):
        e = abs(w(x + 4 * v(y, x, t), y + 4 * v(x, y, t), t))
        return rgb("#a9c8b8") + (120,) if e < .016 else rgb("#5f8377") + (110,) if e < .04 else rgb("#233f39") + (112,)
    return moving(16, f)


def pouring():
    """Bronze on the move: a bright skin that tears and closes."""
    w, v, n = waves("pour"), waves("pour2", 4), fractal("pour", N, (16, 8), (2, 1))

    def f(x, y, t):
        e = abs(w(x + 5 * v(y, x, t), y + 5 * v(x, y, t), t))
        k = clamp(1.05 - e * 2.1 + (n(x, y) - .5) * .35, 0, .98)
        return rgb(pick(ramp("#5c1808", "#a8330c", "#e05a14", "#f28a2a", "#fbbb4c", "#ffe58c", "#fff6cf"), k)) + (255,)
    return moving(16, f)


def surface(name, y, sheet):
    """Only the top of a pool is ever seen, so that is all there is. One model for each place on the sheet."""
    v = {}
    for i in range(64):
        x, z = i & 3, i >> 4 & 3
        if i < 64 and not i >> 2 & 3:
            u = [x * 4, z * 4, x * 4 + 4, z * 4 + 4]
            write_json({"ambientocclusion": False, "textures": {"particle": "riftfall:blocks/" + sheet, "s": "riftfall:blocks/" + sheet}, "elements": [
                {"from": [0, y - .01, 0], "to": [16, y, 16], "shade": False, "faces": {"up": {"uv": u, "texture": "#s"}, "down": {"uv": u, "texture": "#s"}}}]},
                ASSETS, "models", "block", "pool", "%s_%d.json" % (sheet, x | z << 2))
        v["tile=%d" % i] = {"model": "riftfall:pool/%s_%d" % (sheet, x | z << 2)}
    write_json({"variants": v}, ASSETS, "blockstates", name + ".json")


def stairs(name, side, top):
    for kind in ("stairs", "outer_stairs", "inner_stairs"):
        write_json({"parent": "block/" + kind, "textures": {"bottom": "riftfall:blocks/" + side, "top": "riftfall:blocks/" + top, "side": "riftfall:blocks/" + side}},
                   ASSETS, "models", "block", "steps", "%s_%s.json" % (name, kind))
    v = {}
    for i, f in enumerate(("east", "south", "west", "north")):
        for half in ("bottom", "top"):
            for shape in ("straight", "outer_right", "outer_left", "inner_right", "inner_left"):
                y = i * 90
                if half == "bottom" and shape.endswith("left"):
                    y -= 90
                if half == "top" and shape.endswith("right"):
                    y += 90
                m = {"model": "riftfall:steps/%s_%s" % (name, {"s": "stairs", "o": "outer_stairs", "i": "inner_stairs"}[shape[0]])}
                if half == "top":
                    m["x"] = 180
                if y % 360:
                    m["y"] = y % 360
                if "x" in m or "y" in m:
                    m["uvlock"] = True
                v["facing=%s,half=%s,shape=%s" % (f, half, shape)] = m
    write_json({"variants": v}, ASSETS, "blockstates", "rift_steps_%s.json" % name)


def trim():
    from .model import Model
    def put(name, m):
        write_json(m.json(), ASSETS, "models", "block", "trim", name + ".json")
    mats = (("undercroft", "undercroft_step", "undercroft_step"), ("casting", "casting_step", "casting_step"), ("belfry", "belfry_step", "belfry_step"), ("oak", "oak_beam", "oak_beam"))
    for n, side, top in mats:
        for pre, y in (("slab_", 0), ("top_", 8)):
            put(pre + n, Model(side, s=side, t=top).box((0, y, 0), (16, y + 8, 16), {"side": "s", "cap": "t"}))
    for pre, tex, r, y0 in (("beam", "oak", 6, 2), ("girder", "girder", 5, 2)):
        side = "oak_beam" if tex == "oak" else tex
        a, b = 8 - r, 8 + r
        full = [0, 0, 16, 16]
        m = Model(tex, s=side, e=tex)
        if tex == "oak":
            m.box((0, y0, a), (16, 16, b), {"side": "s", "cap": "s", "west": "e", "east": "e"})
        else:
            m.box((0, 13.4, a), (16, 16, b), "s", uv={f: [0, 0, 16, 3] for f in ("north", "south", "west", "east")}).box((0, y0, a), (16, 4.6, b), "s", uv={f: [0, 0, 16, 3] for f in ("north", "south", "west", "east")}).box((0, 4.6, 7), (16, 13.4, 9), "s")
        put(pre + "_x", m)
        up = Model(tex, s=tex)
        up.box((a, 0, a), (b, 16, b), "s") if tex == "oak" else up.box((3, 0, 3), (13, 16, 5), "s", uv={"north": [0, 0, 16, 16], "south": full}).box((3, 0, 11), (13, 16, 13), "s", uv={"north": full, "south": full}).box((7, 0, 5), (9, 16, 11), "s")
        put("post" if tex == "oak" else "stanchion", up)
    put("pole", Model("oak", s="oak").box((6.4, 0, 6.4), (9.6, 16, 9.6), "s", uv={f: [2, 0, 5, 16] for f in ("north", "south", "west", "east")}))
    put("deck", Model("deal", s="oak_beam", t="deal").box((0, 13, 0), (16, 16, 16), {"side": "s", "cap": "t"}).box((0, 11, 3), (16, 13, 5), "s").box((0, 11, 11), (16, 13, 13), "s"))
    v = {}
    for n, _, _ in mats:
        v["type=slab_" + n], v["type=top_" + n] = {"model": "riftfall:trim/slab_" + n}, {"model": "riftfall:trim/top_" + n}
    for pre in ("beam", "girder"):
        v["type=%s_x" % pre], v["type=%s_z" % pre] = {"model": "riftfall:trim/%s_x" % pre}, {"model": "riftfall:trim/%s_x" % pre, "y": 90}
    for n in ("post", "stanchion", "pole", "deck"):
        v["type=" + n] = {"model": "riftfall:trim/" + n}
    write_json({"variants": v}, ASSETS, "blockstates", "rift_trim.json")


def write():
    for name, fn in sheets():
        c = fn()
        assert len(c.px) == N * N, name
        save(c.image().convert("RGB"), "blocks", name + ".png")
    tiles()
    for act in ACTS:
        state("rift_stone_" + act, act, KINDS, {"plinth": "floor", "cornice": "wall", "carved": "wall", "pillar": "wall", "tile": "tile"})
    state("rift_bronze", "metal", METALS, {"band": "plain", "letters": "plain"})
    for name, c in (("undercroft_step", step(WET, "u", WET[6])), ("casting_step", step(PLATE, "c", PLATE[6])), ("belfry_step", step(PALE, "b", PALE[6])), ("girder", girder()), ("slate_loose", slate_loose())):
        save(c.image().convert("RGB"), "blocks", name + ".png")
    for name, side in (("undercroft", "undercroft_step"), ("casting", "casting_step"), ("belfry", "belfry_step"), ("oak", "oak_beam"), ("slate", "slate_loose")):
        stairs(name, side, side)
    trim()
    lettering()
    for name, y, sheet, im, slow in (("rift_deep", 14, "deep", black_water(), 4), ("rift_shallow", 2, "shallow", film(), 4), ("rift_molten", 14, "pouring", pouring(), 3)):
        save(im, "blocks", sheet + ".png")
        write_json({"animation": {"frametime": slow, "interpolate": True}}, ASSETS, "textures", "blocks", sheet + ".png.mcmeta")
        surface(name, y, sheet)
