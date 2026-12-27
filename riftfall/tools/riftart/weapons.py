"""The eleven weapons, as solid models. Parish iron, bronze, bone and wood; a patron's colour only where the bell's own
voice sits. Every face is painted to size, so a pixel is about the same size on a wand as on a maul.

Model space: the haft runs up +y through x = z = 8, and the edge faces north (-z). `client/weapon/Look.java` holds the
matching grip heights and scales, so change both together."""
import math
import random

from PIL import Image

from .common import ASSETS, BONE, BRIGHT, BRONZE, FIRE, IRON, OAK, ROCK, TALLOW, VERD, clamp, fractal, mix, pick, ramp, rgb, save, write_json
from .model import Model, r3

STEEL = ramp("#2c3330", "#4a534e", "#6d7770", "#98a096", "#c3c7ba", "#e6e7da", "#fbfaf0")
WOOD = ramp("#21160e", "#38261a", "#543a24", "#6f5030", "#8b6a40", "#a88655")
YEW = ramp("#3a1f14", "#5e3420", "#874f2c", "#b27a45", "#d9b577", "#ecd6a2")
HIDE = ramp("#17100c", "#281a13", "#3b281c", "#523928", "#6a4c36")
CLOTH = ramp("#3b3936", "#5d5a55", "#837e74", "#aaa396", "#cbc4b4", "#e2dccd")
RIME = ramp("#3f5a63", "#6f929c", "#9ccbd9", "#c9e4ea", "#f0fbfb")
SOOTY = ramp("#0c0b0b", "#171514", "#262322", "#3a3533", "#5a5350")
GLASS = ramp("#cf8a2a", "#f0cf8a", "#fff1c4", "#ffffff")

# How well made a casting is shows in the metal: plain, then enamelled in verdigris, then gilt, then rubbed bright all over
# with a lit edge. FINISH is the one being painted.
FINISHES = 4
FINISH = 0
INLAY = (None, VERD, BRIGHT, BRIGHT)

GRAIN = fractal("weapon-grain", 64, (4, 8, 16), (1, 2, 1))
FINE = fractal("weapon-fine", 64, (2, 4), (1, 1))


# ---- materials: fn(p, e, s) -> colour, with p the point in model space, e the light from the face's edges (-1..1)
# and s a per-box seed

def metal(r, base=.5, rough=.22, green=0.0):
    def f(p, e, s):
        n = FINE(p[2] * 3 + p[0] * 5 + s * 7, p[1] * 3 + s * 13)
        v = base + e * .24 + (n - .5) * rough
        c = pick(r, v)
        g = GRAIN(p[1] * 2 + s * 5, (p[0] + p[2]) * 3)
        if FINISH == 3 and e > .5 and r is not SOOTY:
            return pick(BRIGHT, 1)
        if green and e < .5 and g < green - .12 * FINISH:
            c = pick(VERD, .25 + n * .5)
        return c
    return f


BRONZED = metal(BRONZE, .62, .3, .42)
_worn = metal(BRIGHT, .55, .25)


def WORN(p, e, s):
    """Bands and collars: brass where hands rub it, or the finish of a better casting."""
    if not FINISH:
        return _worn(p, e, s)
    n = FINE(p[2] * 3 + p[0] * 5 + s * 7, p[1] * 3 + s * 13)
    return pick(INLAY[FINISH], (.62, .8, .94)[FINISH - 1] + e * .2 + (n - .5) * .2)


FERRIC = metal(IRON, .5, .4)
BLACK = metal(SOOTY, .45, .4)


def blade(edge_z, back_z, r=STEEL, dull=.36):
    """Ground steel: dark and pitted at the back, bright at the edge."""
    def f(p, e, s):
        t = clamp((p[2] - back_z) / float(edge_z - back_z))
        n = FINE(p[2] * 2 + 3, p[1] * .9 + s)
        v = dull + .16 * t + (n - .5) * .16 + e * .05
        if t > .74:
            v = .8 + (n - .5) * .1
        if t > .9:
            v = .97
            if FINISH == 3:
                return pick(BRIGHT, 1)
        # A vine let into the flat of the blade, twice over on the best.
        if FINISH:
            w = abs(t - .36 - .15 * math.sin(p[1] * 1.15))
            if FINISH == 3:
                w = min(w, abs(t - .36 + .15 * math.sin(p[1] * 1.15)))
            if w < .085:
                return pick(INLAY[FINISH], .8 + e * .1)
        return pick(r, v)
    return f


def grain(r, base=.52, along=1):
    def f(p, e, s):
        a = p[along]
        b = p[0] * 2.3 + p[2] * 3.1 if along == 1 else p[1] * 3.1 + p[0] * 2.3
        n = GRAIN(b * 4 + s * 11, a * .55 + s * 3)
        k = FINE(b * 7, a * .3 + s)
        return pick(r, base + (n - .5) * .7 + (k - .5) * .2 + e * .16)
    return f


ASHEN = grain(WOOD, .6)
DARKWOOD = grain(OAK, .5)


def wrap(r, pitch=2.0, lean=.9, base=.55):
    """Cord or hide wound round a haft."""
    def f(p, e, s):
        t = ((p[1] + (p[0] + p[2]) * lean * .5) / pitch) % 1.0
        v = base + .32 * math.sin(t * math.pi) - (.4 if t < .16 else 0) + e * .1
        if FINISH == 3 and r is HIDE:
            return pick(CLOTH, v)
        return pick(r, v)
    return f


def stone(p, e, s):
    n = GRAIN(p[2] * 2.3 + p[0] * 3 + s, p[1] * 2.6)
    k = FINE(p[2] * 5 + p[0] * 2, p[1] * 5 + s)
    v = .52 + (n - .5) * .55 + (k - .5) * .3 + e * .26
    c = pick(ROCK, v)
    if n < .34 and e < .4:
        c = mix(c, "#4c5a36", .55)
    return c


def cloth(p, e, s):
    a = p[1] + (p[2] - 8) * .35 + math.sin((p[0] + p[2]) * .5 + s) * .5
    t = (a / 2.6) % 1.0
    v = .5 + .36 * math.sin(t * math.pi) - (.34 if t < .14 else 0) + e * .08 + (GRAIN(p[2] * 3 + p[0] * 3, p[1]) - .5) * .12
    return pick(CLOTH, v)


def ice(p, e, s):
    return pick(RIME, .55 + e * .3 + (FINE(p[1] * 2 + s, p[2] * 5 + p[0]) - .5) * .5)


def bone(p, e, s):
    v = .7 + e * .16 + (FINE(p[1] * 1.5 + s, p[2] * 3 + p[0]) - .5) * .35
    if (p[1] * .5 + s * .3) % 3 < .28:
        v -= .3
    return pick(BONE, v)


def wax(p, e, s):
    return pick(BONE, .82 + e * .14 + (FINE(p[1] * 3, p[2] * 6 + p[0] * 6) - .5) * .2)


def flat(c):
    return lambda p, e, s: rgb(c)


class Solid(Model):
    """Boxes whose faces are each painted into their own patch of one texture."""

    def __init__(self, name, density, size=128):
        Model.__init__(self, name)
        self.tex = {"t": "riftfall:items/" + name, "particle": "riftfall:items/" + name}
        self.name, self.d, self.size = name, density, size
        self.im = Image.new("RGBA", (size, size), (0, 0, 0, 0))
        self.jobs = []

    def add(self, a, b, mat, rot=None, only=None, shade=True, density=None):
        """mat is one material or a dict of face -> material with "*" as the rest."""
        self.jobs.append((a, b, mat, rot if rot and rot[1] else None, only, shade, density or self.d))
        return self

    def rod(self, y0, y1, w, mat, cx=8.0, cz=8.0, only=None, rot=None):
        h = w / 2.0
        return self.add((cx - h, y0, cz - h), (cx + h, y1, cz + h), mat, rot, only)

    def round(self, y0, y1, r, mat, cx=8.0, cz=8.0):
        """An eight-sided drum out of four crossed boxes; the caps are nudged apart so they never fight."""
        t = r * .41421356
        for i in range(4):
            n = i * .012
            a = (cx - r, y0 + n, cz - t) if i % 2 == 0 else (cx - t, y0 + n, cz - r)
            b = (cx + r, y1 - n, cz + t) if i % 2 == 0 else (cx + t, y1 - n, cz + r)
            only = ("west", "east", "up", "down") if i % 2 == 0 else ("north", "south", "up", "down")
            self.add(a, b, mat, ("y", 45, (cx, 8, cz)) if i > 1 else None, only)
        return self

    def build(self):
        # Tallest faces first onto shelves.
        faces = []
        for i, (a, b, mat, rot, only, shade, d) in enumerate(self.jobs):
            for f in ("down", "up", "north", "south", "west", "east"):
                if only and f not in only:
                    continue
                m = mat if callable(mat) else mat.get(f, mat.get("*"))
                if m is None:
                    continue
                w, h = {"down": (b[0] - a[0], b[2] - a[2]), "up": (b[0] - a[0], b[2] - a[2]), "north": (b[0] - a[0], b[1] - a[1]),
                        "south": (b[0] - a[0], b[1] - a[1]), "west": (b[2] - a[2], b[1] - a[1]), "east": (b[2] - a[2], b[1] - a[1])}[f]
                if w <= 0 or h <= 0:
                    continue
                faces.append((max(1, int(round(h * d))), max(1, int(round(w * d))), i, f, m))
        faces.sort(key=lambda q: (-q[0], -q[1], q[2], q[3]))
        x = y = shelf = 0
        uv = {}
        for h, w, i, f, m in faces:
            if x + w > self.size:
                x, y, shelf = 0, y + shelf, 0
            shelf = max(shelf, h)
            assert y + h <= self.size, "%s does not fit its texture" % self.name
            self.paint(x, y, w, h, i, f, m)
            uv.setdefault(i, {})[f] = [16.0 * v / self.size for v in (x, y, x + w, y + h)]
            x += w
        for i, (a, b, mat, rot, only, shade, d) in enumerate(self.jobs):
            if i in uv:
                self.box(a, b, "t", rot, uv[i], only=tuple(uv[i]), shade=shade)
        return self

    def paint(self, x0, y0, w, h, i, f, m):
        a, b = self.jobs[i][0], self.jobs[i][1]
        for y in range(h):
            for x in range(w):
                u, v = (x + .5) / w, (y + .5) / h
                px, py, pz = {
                    "down": (a[0] + u * (b[0] - a[0]), a[1], b[2] - v * (b[2] - a[2])),
                    "up": (a[0] + u * (b[0] - a[0]), b[1], a[2] + v * (b[2] - a[2])),
                    "north": (b[0] - u * (b[0] - a[0]), b[1] - v * (b[1] - a[1]), a[2]),
                    "south": (a[0] + u * (b[0] - a[0]), b[1] - v * (b[1] - a[1]), b[2]),
                    "west": (a[0], b[1] - v * (b[1] - a[1]), a[2] + u * (b[2] - a[2])),
                    "east": (b[0], b[1] - v * (b[1] - a[1]), b[2] - u * (b[2] - a[2]))}[f]
                e = 0.0
                if h > 2:
                    e += 1 if y == 0 else -1 if y == h - 1 else 0
                if w > 2:
                    e += .7 if x == 0 else -.7 if x == w - 1 else 0
                c = m((px, py, pz), clamp(e, -1, 1), i)
                if c is not None:
                    self.im.putpixel((x0 + x, y0 + y), rgb(c) + (255,))


# ---- shared bits

def ringed(m, y, w, mat=WORN, h=.8):
    m.rod(y, y + h, w, mat)


def tip(m, y, half, x0, x1, mat, cz=8.0):
    """A square on its corner makes the point of a blade."""
    m.add((x0, y - half, cz - half), (x1, y + half, cz + half), mat, ("x", 45, (8, y, cz)))


# ---- the weapons

def oathblade():
    """Verger's Blade: a processional sword. The guard is a bell's headstock and a hand-bell hangs for a pommel."""
    m = Solid("oathblade", 2)
    m.round(-7.2, -6.4, 1.9, WORN).round(-6.4, -5, 1.5, BRONZED).rod(-5, -4, 1.7, WORN)
    m.rod(-7.9, -7.2, .7, FERRIC)
    m.rod(-4, 3, 1.5, wrap(HIDE, 1.6))
    ringed(m, -.9, 1.8)
    m.add((7, 3, 3.6), (9, 5, 12.4), BRONZED).add((6.7, 3.4, 6), (9.3, 5.6, 10), WORN)
    m.add((7.1, 1.6, 2.6), (8.9, 4, 4.4), WORN).add((7.1, 1.6, 11.6), (8.9, 4, 13.4), WORN)
    both = {"*": blade(5.6, 8.2), "south": flat(STEEL[6]), "north": flat(STEEL[6])}
    m.add((7.55, 5, 5.9), (8.45, 21, 8), both).add((7.55, 5, 8), (8.45, 21, 10.1), {"*": blade(10.4, 7.8), "south": flat(STEEL[6]), "north": flat(STEEL[6])})
    m.add((7.4, 5.6, 7.5), (8.6, 15.5, 8.5), BRONZED)
    tip(m, 21, 1.48, 7.56, 8.44, metal(STEEL, .9, .12))
    return m


def worldsplitter():
    """Rood Axe: one great bearded bit on a bronze cross, hafted for two hands."""
    m = Solid("worldsplitter", 1.5)
    m.rod(-15, 11, 1.8, ASHEN)
    m.rod(-15.8, -14.2, 2.6, BRONZED)
    m.rod(-9, -2, 2.1, wrap(HIDE, 2.2)).rod(3, 8, 2.1, wrap(HIDE, 2.2))
    m.rod(10, 25, 2.9, BRONZED).rod(25, 26.4, 3.6, WORN).rod(9.4, 10.4, 3.5, WORN)
    m.add((6.7, 15.6, 9.4), (9.3, 18.6, 15), BRONZED).add((6.4, 15.2, 14.6), (9.6, 19, 16), WORN)
    b = blade(-7.5, 5, IRON[1:] + STEEL[4:], .36)
    m.add((6.9, 14, 3.4), (9.1, 20, 6.6), b).add((7.15, 12.4, .4), (8.85, 21.4, 3.4), b)
    m.add((7.3, 9.6, -2.6), (8.7, 23.2, .4), b).add((7.45, 6.4, -5.4), (8.55, 25, -2.6), b)
    m.add((7.6, 4.6, -7), (8.4, 26, -5.4), flat(STEEL[6]))
    m.add((7.5, 2.6, -5.9), (8.5, 6.6, -3.6), metal(STEEL, .8), ("x", 22.5, (8, 5, -5)))
    m.add((7.5, 24.6, -5.9), (8.5, 27.6, -3.6), metal(STEEL, .8), ("x", -22.5, (8, 26, -5)))
    m.add((6.6, 16.2, 1), (9.4, 17.8, 5), WORN)
    return m


def bow_parts(m):
    y0 = grain(YEW, .55)
    m.rod(5, 11, 1.9, wrap(HIDE, 1.5)).rod(4.4, 5.2, 2.3, WORN).rod(10.8, 11.6, 2.3, WORN)
    for s in (1, -1):
        def yy(a, b):
            return (a, b) if s > 0 else (16 - b, 16 - a)
        a, b = yy(11, 16.4)
        m.add((7.1, a, 7), (8.9, b, 8.8), y0)
        a, b = yy(16, 22)
        c = 16.2 if s > 0 else -.2
        m.add((7.2, a, 7.1), (8.8, b, 8.7), y0, ("x", 22.5 * s, (8, c, 7.9)))
        # Outer limb leans further back; the nock is horn.
        dz, dy = 5.8 * math.sin(math.radians(22.5)), 5.8 * math.cos(math.radians(22.5))
        cy, cz = 8 + s * (8.2 + dy), 7.9 + dz
        a, b = (cy - .4, cy + 5.6) if s > 0 else (cy - 5.6, cy + .4)
        m.add((7.3, a, cz - .7), (8.7, b, cz + .7), y0, ("x", 45 * s, (8, cy, cz)))
        ty, tz = cy + s * 5.4 * .7071, cz + 5.4 * .7071
        a, b = (ty - .5, ty + 2.6) if s > 0 else (ty - 2.6, ty + .5)
        m.add((7.45, a, tz - .55), (8.55, b, tz + .55), bone, ("x", 22.5 * s, (8, ty, tz)))
        a, b = yy(15.6, 16.9)
        m.add((6.9, a, 6.9), (9.1, b, 8.9), wrap(CLOTH, .8))
    return m


def galebow():
    """Fowling Bow: yew, sapwood outward, horn nocks, a jackdaw feather tied at the grip."""
    m = bow_parts(Solid("galebow", 2))
    m.add((7.85, -7.6, 14), (8.15, 23.6, 14.3), flat(TALLOW))
    return m


def galebow_stave():
    return bow_parts(Solid("galebow_stave", 2))


def fowling_arrow():
    """A blunt for birds: a wooden stopper instead of a point."""
    m = Solid("fowling_arrow", 2, 64)
    m.rod(-6, 13, .7, grain(YEW, .75)).rod(13, 14, 1.3, WORN).rod(14, 16.4, 1.9, BLACK)
    f = metal(BONE, .7, .3)
    m.add((7.9, -5.6, 6.2), (8.1, -1, 9.8), f).add((6.2, -5.6, 7.9), (9.8, -1, 8.1), f)
    return m


def snuffer(m, cx=8.0, s=1, dy=0.0):
    """Finger ring, bone grip, then the snuffer's cap with the spike that trims the wick. Everything past the cap is black."""
    def y(v):
        return v + dy
    m.add((cx - .4, y(-6.6), 6.6), (cx + .4, y(-5.8), 9.4), WORN).add((cx - .4, y(-5.8), 6.6), (cx + .4, y(-3.8), 7.3), WORN)
    m.add((cx - .4, y(-5.8), 8.7), (cx + .4, y(-3.8), 9.4), WORN)
    m.rod(y(-4), y(2), 1.5, bone, cx).rod(y(1.8), y(2.6), 1.9, WORN, cx)
    m.round(y(2.6), y(3.6), 1.3, BRONZED, cx).round(y(3.6), y(4.8), 1.9, BRONZED, cx).round(y(4.8), y(6), 2.5, BRONZED, cx).round(y(6), y(6.6), 2.9, WORN, cx)
    m.add((cx - .55, y(5.4), 6.9), (cx + .55, y(12), 9.1), {"*": blade(6.6, 9.4, SOOTY, .5), "north": flat(STEEL[5])})
    m.add((cx - .5, y(11.2), 7.2), (cx + .5, y(13.2), 9.2), BLACK, ("x", 45, (cx, y(12), 8.1)))
    m.add((cx - .45, y(9.6), 5.3), (cx + .45, y(10.6), 7), metal(STEEL, .7), ("x", -22.5, (cx, y(10), 7)))


def twin_fangs():
    m = Solid("twin_fangs", 2)
    snuffer(m, 8.0)
    return m


def cinder_staff():
    """Long Taper: the pole a verger lights the high candles with. Wax and wick on one prong, a bronze snuffer on the other."""
    m = Solid("cinder_staff", 1.5)
    m.rod(-15, 21, 1.3, ASHEN).rod(-16, -13.8, 1.9, WORN).rod(-3, 4, 1.7, wrap(HIDE, 1.8))
    m.rod(12, 13, 2, WORN).rod(17, 18, 2, WORN).rod(20.4, 22.4, 2.4, BRONZED)
    m.add((7.4, 21.8, 4.4), (8.6, 22.8, 8), BRONZED).add((7.4, 22, 4.2), (8.6, 24.4, 5.2), BRONZED)
    m.round(24.2, 25, 1.8, WORN, 8, 4.7).rod(25, 28.4, 1.7, wax, 8, 4.7)
    m.add((7.2, 26.2, 3.6), (7.8, 27.7, 4.2), wax).add((8.4, 25.2, 5.2), (9, 27.2, 5.8), wax)
    m.rod(28.4, 29, .5, BLACK, 8, 4.7)
    m.add((7.4, 21.8, 8), (8.6, 22.8, 12.4), BRONZED).add((7.4, 22.6, 11.6), (8.6, 25.8, 12.6), BRONZED)
    m.add((7.4, 25, 11.8), (8.6, 26, 14.6), BRONZED)
    m.round(24.4, 25.6, 1, BRONZED, 8, 14).round(23, 24.4, 1.6, BRONZED, 8, 14).round(21.8, 23, 2.1, WORN, 8, 14)
    return m


def storm_mace():
    """Clapper: the tongue out of a bell. A leather baldrick at the eye, a ball struck bright on two sides, a flight below it."""
    m = Solid("storm_mace", 2)
    m.add((7.2, -8.4, 6.2), (8.8, -7.4, 9.8), wrap(HIDE, 1)).add((7.2, -8, 5.8), (8.8, -5, 6.8), wrap(HIDE, 1)).add((7.2, -8, 9.2), (8.8, -5, 10.2), wrap(HIDE, 1))
    m.rod(-5.4, -4, 2.8, BRONZED).rod(-4, 3, 1.8, wrap(HIDE, 1.7)).rod(3, 3.9, 2.5, WORN)
    m.rod(3.9, 8.5, 1.5, FERRIC).rod(8.5, 13, 2, FERRIC)
    struck = {"*": FERRIC, "north": metal(STEEL, .82, .2), "south": metal(STEEL, .82, .2), "up": FERRIC}
    m.round(12.6, 14, 2.6, FERRIC).round(14, 15.6, 3.9, FERRIC)
    m.round(15.6, 19.6, 4.7, FERRIC).add((6.1, 15.8, 3), (9.9, 19.4, 13), struck)
    m.round(17, 18.2, 5, BRONZED)
    m.round(19.6, 21.2, 3.9, FERRIC).round(21.2, 22.4, 2.5, FERRIC).rod(22.4, 25, 1.7, WORN).rod(25, 25.8, 2.4, BRONZED)
    return m


def frostbrand():
    """Cold Iron: a coffin nail as long as the coffin. The rose head is the guard and rime grows on the shank."""
    m = Solid("frostbrand", 2)
    m.rod(-9.4, -8, 2.5, FERRIC).rod(-8, 0, 1.6, wrap(HIDE, 1.6))
    m.round(0, 1.2, 4.3, FERRIC).round(1.2, 2.2, 3, FERRIC)
    m.add((5.6, -.6, 5.6), (10.4, .2, 10.4), FERRIC, ("y", 45, (8, 0, 8)))
    n = [(2, 9, 2.9), (9, 15, 2.45), (15, 21, 1.95), (21, 26, 1.45), (26, 29.4, .95), (29.4, 31.6, .5)]
    for i, (a, b, w) in enumerate(n):
        m.rod(a, b, w, metal(IRON, .42 + i * .06, .5) if i < 4 else metal(STEEL, .85, .2))
    r = random.Random("rime")
    for i in range(11):
        y = 4 + i * 2.1
        w = 1.5 - i * .075
        side = i % 4
        cx, cz = 8 + (w if side == 0 else -w if side == 2 else 0), 8 + (w if side == 1 else -w if side == 3 else 0)
        h, k = 1.7 + r.random() * 1.9, .38 + r.random() * .22
        ang = 22.5 if side in (0, 3) else -22.5
        m.add((cx - k, y, cz - k), (cx + k, y + h, cz + k), ice, ("z" if side % 2 == 0 else "x", ang if side % 2 else -ang, (cx, y, cz)))
    return m


def soul_scythe():
    """Churchyard Scythe: a bent ash snath, two nibs to hold, and a blade whetted down to a ribbon."""
    m = Solid("soul_scythe", 1.5)
    m.rod(-15, 14, 1.7, ASHEN).rod(-15.8, -14, 2.3, BRONZED)
    m.add((7.15, 13.4, 7.15), (8.85, 24, 8.85), ASHEN, ("x", 22.5, (8, 14, 8)))
    m.rod(12.6, 15, 2.3, WORN)
    for y in (-5, 4):
        m.add((7.4, y, 8.6), (8.6, y + 1.2, 12), bone).add((7.2, y - .2, 11.4), (8.8, y + 1.4, 12.6), WORN)
    # The snath leans back, so its head is behind the hands.
    hy, hz = 14 + 10 * math.cos(math.radians(22.5)), 8 + 10 * math.sin(math.radians(22.5))
    m.add((6.7, hy - 2.2, hz - 1.7), (9.3, hy + 1.2, hz + 1.7), BRONZED, ("x", 22.5, (8, hy, hz)))
    m.add((7.2, hy - .4, hz - 2.6), (8.8, hy + 1.4, hz + .4), WORN)
    # Blade: five lengths, each turned another step towards the ground.
    y, z = hy + .4, hz - 1.4
    a = 22.5
    spans = ((22.5, 6.2, 2.9), (0, 6.6, 2.8), (-22.5, 6.2, 2.4), (-45, 5.2, 1.9), (-45, 4.0, 1.1))
    for i, (a, ln, w) in enumerate(spans):
        ca, sa = math.cos(math.radians(a)), math.sin(math.radians(a))

        def steel(p, e, s, y0=y, w0=w):
            t = clamp((y0 - p[1]) / w0)
            return pick(STEEL, (.98 if t > .8 else .82 if t > .62 else .34 + t * .3) + (FINE(p[2] * 2, p[1] * 3) - .5) * .12)
        m.add((7.6 + i * .01, y - w, z - ln - .35), (8.4 - i * .01, y, z + .35), steel, ("x", a, (8, y, z)))
        if i < 4:
            m.add((7.4, y - .15, z - ln), (8.6, y + .45, z), metal(IRON, .55, .3), ("x", a, (8, y, z)))
        z -= ln * ca
        y += ln * sa
    return m


def gravehammer():
    """Sexton's Maul: a kerbstone off a grave, still lettered, strapped to a post as tall as the man who swings it."""
    m = Solid("gravehammer", 1.25)
    m.rod(-16, 16, 2.2, ASHEN).rod(-16, -14, 3, FERRIC)
    m.rod(-10, -3, 2.6, wrap(HIDE, 2.4)).rod(2, 9, 2.6, wrap(HIDE, 2.4))
    m.rod(14.4, 16.2, 4.2, FERRIC)
    # Letters cut into both long faces, too worn to say whose grave it was.
    r = random.Random("epitaph")
    cells = [[r.choice(("101111101", "111100111", "110101110", "111010010", "100100111", "111110100")) for _ in range(4)] for _ in range(3)]

    def cut(p, e, s):
        col, row = (p[2] - 4.8) / 1.64, (27 - p[1]) / 3.1
        if 0 <= col < 4 and 0 <= row < 3:
            u, v = int(col % 1 * 1.64 * 1.25 * 2), int(row % 1 * 3.1 * 1.25)
            if u < 3 and v < 3 and cells[int(row)][int(col)][v * 3 + u] == "1":
                return ROCK[1]
        return stone(p, e, s)
    face = {"*": stone, "west": cut, "east": cut}
    m.add((3.4, 16.4, 0), (12.6, 28, 16), face, density=2)
    worn = metal(ROCK, .8, .4)
    m.add((4.2, 17.2, -1.4), (11.8, 27.2, 0), {"*": stone, "north": worn}).add((4.2, 17.2, 16), (11.8, 27.2, 17.4), {"*": stone, "south": worn})
    for z in (1.6, 12.6):
        m.add((3, 16, z), (13, 28.4, z + 1.8), FERRIC)
        for x in (2.6, 12.6):
            m.add((x, 21.4, z + .4), (x + .8, 22.8, z + 1.4), WORN)
    m.rod(28, 29.6, 2.6, ASHEN).add((7.6, 28, 6), (8.4, 30.2, 10), FERRIC)
    m.add((4.4, 28, 4.2), (6.6, 28.7, 7), metal(ramp("#2c3a22", "#445632", "#5f7344"), .5, .6)).add((8.8, 28, 9), (12, 28.6, 12), metal(ramp("#2c3a22", "#445632", "#5f7344"), .5, .6))
    return m


def void_repeater():
    """Muffled Rod: the ringing rod with its head tied up in cloth, as bells are for a funeral."""
    m = Solid("void_repeater", 2)
    m.rod(-9, 14, 1.4, FERRIC).rod(-10, -8.4, 2.1, WORN).rod(-3, 4, 1.8, wrap(CLOTH, 1.5, base=.35))
    m.rod(6, 7, 2, WORN).rod(9, 10, 2, WORN)
    m.round(13, 14.4, 1.8, cloth).round(14.4, 16.4, 3, cloth).round(16.4, 21, 3.7, cloth).round(21, 22.8, 2.8, cloth).round(22.8, 24, 1.5, cloth)
    cord = wrap(OAK, .8)
    m.round(14, 14.8, 2.3, cord).round(18.2, 19, 3.9, cord)
    m.add((7.6, 14, 4.05), (8.4, 22.4, 4.5), cord).add((7.6, 14, 11.5), (8.4, 22.4, 11.95), cord)
    for x, z, a, ax in ((10.4, 8, 22.5, "z"), (5.6, 8, -22.5, "z"), (8, 10.4, -22.5, "x")):
        m.add((x - .8, 7.2, z - .3), (x + .8, 14.4, z + .3) if ax == "z" else (x + .8, 14.4, z + .3), cloth, (ax, a, (8 if ax == "z" else x, 14.4, 8 if ax == "x" else z)))
    return m


def starwand():
    """Vesper Wand: the first star out, cast in brass and rubbed for luck, on a bone handle."""
    m = Solid("starwand", 2, 64)
    m.rod(-6.6, -5.4, 1.9, WORN).rod(-5.4, 3, 1.3, bone).rod(-1.6, -.8, 1.8, WORN).rod(3, 4, 2, WORN).rod(4, 6.4, 1.1, BRONZED)
    s = metal(BRIGHT, .72, .2)
    c = 12.0
    for w, l in ((2.6, 2.6), (1.6, 4.4), (.8, 6.2)):
        d = 1.3 - w * .16
        m.add((8 - d / 2, c - l, 8 - w / 2), (8 + d / 2, c + l, 8 + w / 2), s).add((8 - d / 2 + .01, c - w / 2, 8 - l), (8 + d / 2 - .01, c + w / 2, 8 + l), s)
    for w, l in ((1.8, 2.8), (.8, 4.0)):
        m.add((7.6, c - l, 8 - w / 2), (8.4, c + l, 8 + w / 2), s, ("x", 45, (8, c, 8))).add((7.61, c - w / 2, 8 - l), (8.39, c + w / 2, 8 + l), s, ("x", 45, (8, c, 8)))
    m.add((7.1, c - .9, 7.1), (8.9, c + .9, 8.9), flat(GLASS[2]), ("x", 45, (8, c, 8)))
    return m


WEAPONS = (oathblade, worldsplitter, galebow, twin_fangs, cinder_staff, storm_mace, frostbrand, soul_scythe, gravehammer, void_repeater, starwand)

# name -> (below this height the haft is shortened, how much, how much thicker it gets, turn about the haft). The inventory
# gets its own squat casting: a two-block pole drawn true in a sixteen pixel slot would be a hair.
SQUAT = {"oathblade": (3, .8, 1.15, 28), "worldsplitter": (9, .42, 1.7, 30), "galebow": (-99, 1, 1.35, 30), "twin_fangs": (-99, 1, 1.1, 24),
         "cinder_staff": (20, .36, 1.8, 30), "storm_mace": (12, .7, 1.4, 24), "frostbrand": (0, .8, 1.3, 24), "soul_scythe": (12.6, .52, 1.6, 20),
         "gravehammer": (14.4, .4, 1.6, 34), "void_repeater": (13, .55, 1.6, 24), "starwand": (6, .75, 1.35, 24)}


def rot(axis, deg):
    c, s = math.cos(math.radians(deg)), math.sin(math.radians(deg))
    return {"x": ((1, 0, 0), (0, c, -s), (0, s, c)), "y": ((c, 0, s), (0, 1, 0), (-s, 0, c)), "z": ((c, -s, 0), (s, c, 0), (0, 0, 1))}[axis]


def mul(a, b):
    return tuple(tuple(sum(a[i][k] * b[k][j] for k in range(3)) for j in range(3)) for i in range(3))


def act(m, v):
    return tuple(sum(m[i][k] * v[k] for k in range(3)) for i in range(3))


def corners(m):
    out = []
    for e in m.elements:
        a, b = e["from"], e["to"]
        for i in range(8):
            v = [(a if i >> k & 1 else b)[k] for k in range(3)]
            if "rotation" in e:
                o = e["rotation"]["origin"]
                q = act(rot(e["rotation"]["axis"], e["rotation"]["angle"]), [v[k] - o[k] for k in range(3)])
                v = [q[k] + o[k] for k in range(3)]
            out.append(v)
    return out


def gui_transform(m, turn, fill=16.6):
    """The slot is drawn from a corner of the block, so undo that first, then lay the weapon along the diagonal and fit it."""
    s = math.sqrt(.5)
    want = mul(((0, s, s), (0, -s, s), (1, 0, 0)), rot("y", turn))
    base = mul(rot("x", 210), rot("y", -135))
    q = mul(tuple(zip(*base)), want)
    x = math.asin(clamp(-q[1][2], -1, 1))
    y, z = math.atan2(q[0][2], q[2][2]), math.atan2(q[1][0], q[1][1])
    pts = [act(want, [v[k] - 8 for k in range(3)]) for v in corners(m)]
    lo, hi = [min(p[k] for p in pts) for k in range(3)], [max(p[k] for p in pts) for k in range(3)]
    k = min(4.0, fill * 1.6 / max(hi[0] - lo[0], hi[1] - lo[1]))
    mid = [-(lo[i] + hi[i]) / 2 * k for i in range(3)]
    t = act(tuple(zip(*base)), mid)
    assert max(abs(v) for v in t) <= 24, "the slot transform is out of range"
    return {"rotation": [r3(math.degrees(v)) for v in (x, y, z)], "translation": [r3(v) for v in t], "scale": [r3(k)] * 3}


def squat(m, k, f, thick):
    def yy(v):
        return v if v >= k else k - (k - v) * f

    def zz(v):
        return 8 + (v - 8) * thick
    jobs = []
    for a, b, mat, r, only, shade, d in m.jobs:
        low = b[1] <= k + 3 or k == -99
        x = [zz(v) if low else v for v in (a[0], b[0])]
        z = [zz(v) if low and r is None and k != -99 else v for v in (a[2], b[2])]
        jobs.append(((x[0], yy(a[1]), z[0]), (x[1], max(yy(b[1]), yy(a[1]) + .1), z[1]), mat, r, only, shade, d))
    m.jobs = jobs


def finished(name, tier):
    """Matches Look.finish."""
    return name if tier == 0 else "%s_%d" % (name, tier)


def cast(make, name, display=None, shape=None):
    """One model and a texture for each finish. The better finishes borrow the plain one's shape."""
    global FINISH
    for FINISH in range(FINISHES):
        m = make()
        if shape:
            shape(m)
        m.build()
        n = finished(name, FINISH)
        save(m.im, "items", n + ".png")
        if FINISH == 0:
            m.tex = {"t": "riftfall:items/" + n, "particle": "riftfall:items/" + n}
            j = m.json()
            if display:
                j["display"] = display(m)
        else:
            j = {"parent": "riftfall:item/" + name, "textures": {"t": "riftfall:items/" + n, "particle": "riftfall:items/" + n}}
        write_json(j, ASSETS, "models", "item", n + ".json")
    FINISH = 0


def fx():
    """Small sprites for WeaponFx, white so they can be tinted, and the broken floor."""
    im = Image.new("RGBA", (128, 128), (0, 0, 0, 0))
    r = random.Random("fx")

    def cell(i, f):
        for y in range(32):
            for x in range(32):
                c = f((x - 15.5) / 15.5, (y - 15.5) / 15.5, x, y)
                if c:
                    v, a = c
                    v, a = int(clamp(v) * 255), int(clamp(a) * 255)
                    im.putpixel((i % 4 * 32 + x, i // 4 * 32 + y), (v, v, v, a))

    def d(u, v):
        return math.hypot(u, v)
    puff = fractal("fx-puff", 64, (4, 8, 16), (2, 1, .5))
    cell(0, lambda u, v, x, y: (1, (1 - d(u, v)) ** 2) if d(u, v) < 1 else None)
    # A chip of stone.
    cell(1, lambda u, v, x, y: (.95 if u + v * .6 < -.1 else .62 if u - v < .2 else .4, 1) if abs(u) + abs(v * 1.3 + u * .4) < .72 else None)

    # A lick of flame: hot at the root, three steps, no smooth fade.
    def lick(u, v, x, y):
        t = (1 - v) / 2
        w = .62 * math.sin(math.pi * min(1, (1 - t) * 1.15 + .02)) * (1 - t * .45)
        q = abs(u + .22 * math.sin(t * 5)) / max(.02, w)
        return None if q > 1 or t > .97 else ((1, 1) if q < .4 and t < .6 else (.86, .95) if q < .72 else (.66, .75))
    cell(2, lick)
    cell(3, lambda u, v, x, y: (1, 1) if abs(u) ** .55 + abs(v) ** .55 < .93 else (1, .45) if abs(u + v) ** .6 + abs(u - v) ** .6 < .86 else None)
    cell(4, lambda u, v, x, y: (.6 + .4 * puff(x, y) - v * .15, clamp((1 - d(u, v)) * 2.2 - puff(x + 9, y) * .75)) if d(u, v) < 1 else None)
    # A feather.
    cell(5, lambda u, v, x, y: (1 if abs(u) < .06 else .8, 1) if abs(u) < .06 or -.85 < v < .55 and abs(u) < .34 * math.sqrt(max(0, 1 - ((v + .15) / .72) ** 2)) and (x + y) % 7 else None)
    # A splinter of ice, a spark standing on end, a ring.
    cell(6, lambda u, v, x, y: (1 if u < -.04 else .72 if u < .1 else .5, .95) if abs(u) * 2.6 + abs(v) < .95 else None)
    cell(7, lambda u, v, x, y: (1, (1 - abs(v)) ** .8) if abs(u) < .11 * (1 - abs(v)) + .03 else (1, .4 * (1 - abs(v))) if abs(u) < .24 * (1 - abs(v)) else None)
    cell(8, lambda u, v, x, y: (1, clamp(1 - abs(d(u, v) - .82) * 9)) if d(u, v) < 1 else None)
    # A cut: a long crescent.
    cell(9, lambda u, v, x, y: (1, clamp(1.3 - abs(u) * 1.2)) if -.12 * (1 - u * u) < v - .1 * u * u < .1 * (1 - u * u) else None)
    # A drop of metal, and a fleck of soot.
    cell(10, lambda u, v, x, y: (1 if d(u + .2, v + .2) < .35 else .8, 1) if d(u, v) < .6 else None)
    cell(11, lambda u, v, x, y: (.8, 1) if abs(u) < .4 and abs(v) < .3 and (x // 4 + y // 4) % 3 else None)
    save(im, "entity", "fx.png")

    # The crack: dark joints running out from the middle of a blow.
    n = 64
    im = Image.new("RGBA", (n, n), (0, 0, 0, 0))

    def line(x, y, a, length, w):
        while length > 0 and w > .3:
            for k in range(-int(w), int(w) + 1):
                px, py = int(x - math.sin(a) * k), int(y + math.cos(a) * k)
                if 0 <= px < n and 0 <= py < n:
                    q = math.hypot(px - 31.5, py - 31.5) / 31.5
                    if q < 1:
                        im.putpixel((px, py), (255, 255, 255, int(255 * clamp((1.05 - q) * 2.2))))
            x, y, a = x + math.cos(a), y + math.sin(a), a + r.uniform(-.3, .3)
            length -= 1
            w -= .03
            if length > 6 and r.random() < .07:
                line(x, y, a + r.choice((-1, 1)) * r.uniform(.6, 1.1), length * .6, w * .7)
    for i in range(9):
        line(31.5, 31.5, i * 6.283 / 9 + r.uniform(-.25, .25), r.randint(24, 34), 1.35)
    save(im, "entity", "crack.png")


def write():
    for w in WEAPONS:
        name = w.__name__
        if w is not galebow:
            def held(w=w):
                m = w()
                m.name += "_held"
                return m
            cast(held, name + "_held")
        k, f, thick, turn = SQUAT[name]
        cast(w, name, lambda m, turn=turn: {"gui": gui_transform(m, turn), "thirdperson": {"rotation": [0, 180, 0], "translation": [0, 3, .5], "scale": [.55] * 3},
                                            "firstperson": {"rotation": [0, 0, 0], "translation": [0, 4, 2], "scale": [1, 1, 1]}},
             lambda m, a=(k, f, thick): squat(m, *a))
    cast(galebow_stave, "galebow_stave")
    p = fowling_arrow().build()
    save(p.im, "items", p.name + ".png")
    write_json(p.json(), ASSETS, "models", "item", p.name + ".json")
    fx()
