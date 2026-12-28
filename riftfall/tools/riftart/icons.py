"""Every small picture in the interface: skills, grafts, lost property, habits, complaints, choices, statuses and HUD marks.

Pictures are described as shapes on a 32 unit square and cast at 16, 32 and 48 pixels, so each size has its own clean
pixels instead of a stretched copy. Shapes are lit from the top left in hard steps; where one overlaps another it cuts
a dark line, and the whole gets an ink edge, which keeps the silhouette on any plate.

Each of the six systems has a sign of its own shape, and every graft stands on its system's sign, so that the outline alone
says whose it is: Solar a petalled disc, Coolant a hexagon, Current a diamond, Sap a drop, Spore a mushroom, Bark a sawn block.
A hybrid is half of each. Nothing else has a sign behind it: lost property is an object somebody dropped, habits grow on a
green stem, and a complaint is written in a speech bubble.
"""
import math
import os
import re

from PIL import Image, ImageDraw

from . import common
from .common import INK, clamp, mix, ramp, rgb, save

SIZES = (16, 32, 48)
UNIT = 24
COLUMNS = 16


def tones(base, dark="#120f0d", light="#fff8e6"):
    """Six steps through a colour."""
    return [mix(base, dark, .78), mix(base, dark, .52), mix(base, dark, .24), rgb(base), mix(base, light, .34), mix(base, light, .7)]


EMBER = ramp("#3a1405", "#7c2f08", "#c45f10", "#f0a030", "#f9cb58", "#fff2b8")
FROST = ramp("#122a33", "#275260", "#4c8a9c", "#8fd0e0", "#bfe8f0", "#f0fcfe")
STORM = ramp("#282609", "#5c5610", "#aca428", "#e9e05b", "#f6f08e", "#fffdd8")
BLOOD = ramp("#2a0709", "#5f0f13", "#97201f", "#d03a3a", "#e8705c", "#fbbca0")
VOID = ramp("#1c1428", "#3a2a52", "#654b8a", "#9a7bc8", "#c0a6e4", "#eadcf8")
EARTH = ramp("#21180f", "#463420", "#775b39", "#a98a5c", "#ceb284", "#f0dfba")
OF = {"ember": EMBER, "frost": FROST, "storm": STORM, "blood": BLOOD, "void": VOID, "stone": EARTH}
LEAD = ramp("#101416", "#262d31", "#424c51", "#626f74", "#8a979a", "#b9c4c4")
STEEL = ramp("#171b1e", "#343c40", "#5b666a", "#8c979a", "#bcc5c4", "#eef2ee")
PAPER = ramp("#4a4436", "#8b826a", "#bdb293", "#e0d7ba", "#f3eed8", "#fffdf2")
CARD = ramp("#33200f", "#66441f", "#94683a", "#c29459", "#e0bd84", "#f6e2b4")
RED = ramp("#2a0b08", "#5c170f", "#93291b", "#d8432f", "#ee7a5c", "#fbc0a4")
FLESH = ramp("#2e0c14", "#642030", "#a03c4a", "#d3646c", "#ec9a94", "#fcd2c2")
COPPER = ramp("#2c150c", "#5e2f1a", "#93502c", "#c97a45", "#e9a970", "#fbdcae")
LEAF = ramp("#12200c", "#26431a", "#43702a", "#6da63e", "#9bce5e", "#d8f09c")
STEM = ramp("#141d10", "#2b3f1f", "#4a6430", "#718c45", "#9db466", "#cfdc9c")
PINK = ramp("#3a1226", "#7a2a50", "#b84f7c", "#ee8bb0", "#f8b6cc", "#ffe4ec")
BLUE = ramp("#0e1a30", "#1c3560", "#305894", "#4f86cc", "#86b4e6", "#cfe4fa")
SKIN = ramp("#38241a", "#6c4a34", "#9c7252", "#c99a74", "#e6c29c", "#f9e2c6")
SOIL = ramp("#14100c", "#2a2018", "#443426", "#614b36", "#7e6549", "#9c8264")
GOLD = ramp("#3a2a10", "#75551f", "#b08434", "#dcae52", "#f3d382", "#fff3c4")
DARK = ramp("#08090a", "#101416", "#1b2124", "#2a3236", "#3d474a", "#566161")
BLACK = "#0d1011"

CONDUCTOR, SURGEON, CLEANER = tones("#4f8fe0"), tones("#d0392e"), tones("#57b04a")
MEDIC, KEEPER, SPARKS = tones("#8a5cc8"), tones("#f08a24"), tones("#38c6c6")


# ---------------------------------------------------------------- the easel

class Icon:
    """Shapes in drawing order. Every method returns self."""

    def __init__(self):
        self.layers = []
        self.at = (1, 0, 0, 0, 1, 0)

    # Where the next shapes go.

    def move(self, dx=0, dy=0, turn=0, cx=16, cy=16, scale=1, flip=False):
        """Everything after this is scaled and turned (degrees, clockwise) about (cx, cy), then shifted."""
        a = math.radians(turn)
        c, s = math.cos(a) * scale, math.sin(a) * scale
        f = -1 if flip else 1
        self.at = (c * f, -s, cx + dx - c * f * cx + s * cy, s * f, c, cy + dy - s * f * cx - c * cy)
        return self

    def home(self):
        self.at = (1, 0, 0, 0, 1, 0)
        return self

    def _p(self, pts):
        a, b, c, d, e, f = self.at
        return [(a * x + b * y + c, d * x + e * y + f) for x, y in pts]

    def _k(self):
        return math.hypot(self.at[0], self.at[3])

    def _add(self, draw, r, lit, cut, flat, clip):
        self.layers.append((draw, r, lit, cut, flat, clip))
        return self

    # Shapes. r is a ramp, or a colour for something flat. lit lifts or lowers the tone; cut draws the dark parting line;
    # clip keeps the shape inside what is already there.

    def poly(self, r, *pts, **o):
        pts = self._p(pts)
        return self._add(lambda d: d.polygon([(x * UNIT, y * UNIT) for x, y in pts], fill=255), r, o.get("lit", 0), o.get("cut", True), o.get("flat", False), o.get("clip", False))

    def rect(self, r, x0, y0, x1, y1, **o):
        return self.poly(r, (x0, y0), (x1, y0), (x1, y1), (x0, y1), **o)

    def oval(self, r, cx, cy, rx, ry=None, **o):
        ry = rx if ry is None else ry
        a0, a1 = o.pop("arc", (0, 360))
        pts = [(cx + rx * math.cos(math.radians(a0 + (a1 - a0) * i / 48.0)), cy + ry * math.sin(math.radians(a0 + (a1 - a0) * i / 48.0))) for i in range(49)]
        return self.poly(r, *pts, **o)

    def blob(self, r, *pts, **o):
        """Smooth closed curve through the points."""
        return self.poly(r, *_smooth(pts, True), **o)

    def line(self, r, w, *pts, **o):
        """Stroke with round ends. w is a width, or one for each point."""
        smooth = o.pop("smooth", False)
        ws = list(w) if isinstance(w, (tuple, list)) else [w] * len(pts)
        if smooth:
            n = len(pts)
            pts = _smooth(pts, False)
            m = len(pts)
            ws = [ws[min(n - 2, int(i * (n - 1.0) / (m - 1)))] * (1 - (i * (n - 1.0) / (m - 1) - min(n - 2, int(i * (n - 1.0) / (m - 1)))))
                  + ws[min(n - 1, min(n - 2, int(i * (n - 1.0) / (m - 1))) + 1)] * (i * (n - 1.0) / (m - 1) - min(n - 2, int(i * (n - 1.0) / (m - 1)))) for i in range(m)]
        k = self._k()
        p = self._p(pts)
        butt = o.pop("butt", False)

        def draw(d):
            for i in range(len(p) - 1):
                (x0, y0), (x1, y1) = p[i], p[i + 1]
                ln = math.hypot(x1 - x0, y1 - y0) or 1
                nx, ny = -(y1 - y0) / ln, (x1 - x0) / ln
                a, b = ws[i] * k / 2.0, ws[i + 1] * k / 2.0
                d.polygon([(X * UNIT, Y * UNIT) for X, Y in ((x0 + nx * a, y0 + ny * a), (x1 + nx * b, y1 + ny * b), (x1 - nx * b, y1 - ny * b), (x0 - nx * a, y0 - ny * a))], fill=255)
            for i, (x, y) in enumerate(p):
                if butt and i in (0, len(p) - 1):
                    continue
                q = ws[i] * k / 2.0
                d.ellipse([(x - q) * UNIT, (y - q) * UNIT, (x + q) * UNIT, (y + q) * UNIT], fill=255)
        return self._add(draw, r, o.get("lit", 0), o.get("cut", True), o.get("flat", False), o.get("clip", False))

    def ring(self, r, cx, cy, rad, w, a0=0, a1=360, **o):
        """Arc of a circle. Angles run clockwise from the right."""
        ry = o.pop("ry", rad)
        n = max(6, int(abs(a1 - a0) / 7.5))
        return self.line(r, w, *[(cx + rad * math.cos(math.radians(a0 + (a1 - a0) * i / float(n))), cy + ry * math.sin(math.radians(a0 + (a1 - a0) * i / float(n)))) for i in range(n + 1)], **o)

    def hole(self, *pts):
        """Cuts right through to nothing."""
        pts = self._p(pts)
        return self._add(lambda d: d.polygon([(x * UNIT, y * UNIT) for x, y in pts], fill=255), None, 0, False, True, False)

    def ohole(self, cx, cy, rx, ry=None):
        ry = rx if ry is None else ry
        return self.hole(*[(cx + rx * math.cos(i * math.pi / 24), cy + ry * math.sin(i * math.pi / 24)) for i in range(48)])

    # Things that turn up a lot in a city that is growing.

    def flame(self, cx, base, h, r=EMBER, core=True, lean=0, **o):
        w = h * .33
        self.blob(r, (cx + lean, base - h), (cx + w * .55 + lean * .4, base - h * .62), (cx + w, base - h * .28), (cx + w * .55, base - h * .02), (cx, base), (cx - w * .55, base - h * .02), (cx - w, base - h * .3), (cx - w * .45 + lean * .4, base - h * .55), lit=o.get("lit", 0), cut=o.get("cut", True))
        if core:
            self.blob(r, (cx + lean * .4, base - h * .55), (cx + w * .45, base - h * .22), (cx, base - h * .06), (cx - w * .45, base - h * .24), lit=.42, cut=False)
        return self

    def drop(self, r, cx, top, h, **o):
        w = h * .36
        return self.blob(r, (cx, top), (cx + w * .5, top + h * .42), (cx + w, top + h * .72), (cx, top + h), (cx - w, top + h * .72), (cx - w * .5, top + h * .42), **o)

    def bolt(self, r, *pts, **o):
        """Jagged stroke that thins to a point."""
        w = o.pop("w", 3.6)
        n = len(pts)
        return self.line(r, [w * (1 - .72 * i / (n - 1.0)) for i in range(n)], *pts, **o)

    def zap(self, r, x, y, h, **o):
        """The bolt from a warning sign, h tall, its top at (x, y)."""
        k = h / 20.0
        return self.poly(r, *[(x + a * k, y + b * k) for a, b in ((3, 0), (-6, 11), (-1, 11), (-4, 20), (6, 8), (1, 8), (5.4, 0))], **o)

    def leaf(self, r, x, y, size, turn=0, wide=.5, rib=True, **o):
        """From the stalk at (x, y), pointing where turn says: degrees clockwise from straight up."""
        a = math.radians(turn)
        ux, uy, w = math.sin(a), -math.cos(a), size * wide * .5
        at = lambda t, s: (x + ux * size * t - uy * w * s, y + uy * size * t + ux * w * s)
        self.poly(r, at(0, 0), at(.18, .7), at(.42, 1), at(.7, .72), at(1, 0), at(.7, -.72), at(.42, -1), at(.18, -.7), **o)
        if rib and size > 7:
            self.line(r, max(1, size * .07), at(.08, 0), at(.8, 0), lit=o.get("lit", 0) - .3, cut=False, clip=True)
        return self

    def eye(self, cx, cy, r, iris, look=(0, 0), white=PAPER):
        self.oval(white, cx, cy, r, r * .86, lit=.1)
        self.oval(iris, cx + look[0], cy + look[1], r * .58, cut=False).oval(BLACK, cx + look[0], cy + look[1], r * .3, flat=True, cut=False)
        if r > 4:
            self.oval(PAPER, cx + look[0] - r * .24, cy + look[1] - r * .26, r * .14, lit=.4, cut=False)
        return self

    def shroom(self, r, cx, top, w, h, stalk=PAPER, dots=0, **o):
        """A cap w wide on a stalk, h tall altogether."""
        cap = h * .56
        self.rect(stalk, cx - w * .13, top + cap * .8, cx + w * .13, top + h, lit=.02)
        self.poly(r, *([(cx - w / 2.0 * math.cos(math.radians(a)), top + cap - cap * math.sin(math.radians(a))) for a in range(0, 181, 15)] + [(cx + w * .42, top + cap * 1.16), (cx - w * .42, top + cap * 1.16)]), **o)
        for x, y, k in ((-.2, .45, 1), (.14, .3, .8), (.28, .68, .9), (-.02, .78, .7))[:dots]:
            self.oval(r, cx + w * x, top + cap * y, max(1, w * .07 * k), lit=.45, cut=False)
        return self

    def flake(self, r, cx, cy, size, w=2.4, barbs=True, **o):
        lit = o.get("lit", .2)
        for a in (90, 150, 210):
            c, q = math.cos(math.radians(a)), math.sin(math.radians(a))
            self.line(r, w, (cx - c * size, cy - q * size), (cx + c * size, cy + q * size), lit=lit, cut=False)
            for s in (1, -1) if barbs else ():
                for t in (42, -42):
                    b = math.radians(a + t)
                    x, y = cx + s * c * size * .5, cy + s * q * size * .5
                    self.line(r, w * .7, (x, y), (x + s * math.cos(b) * size * .36, y + s * math.sin(b) * size * .36), lit=lit - .05, cut=False)
        return self

    def heart(self, r, cx, cy, k=1.0, **o):
        return self.blob(r, *[(cx + x * k, cy + y * k) for x, y in ((0, -6.6), (4.6, -11.6), (11, -11), (14, -5), (11, 3.6), (0, 14), (-11, 3.6), (-14, -5), (-11, -11), (-4.6, -11.6))], **o)

    def arrowhead(self, r, x, y, size, turn=0, **o):
        """A solid triangle whose point is at (x, y)."""
        a = math.radians(turn)
        ux, uy = math.sin(a), -math.cos(a)
        return self.poly(r, (x, y), (x - ux * size - uy * size * .72, y - uy * size + ux * size * .72), (x - ux * size + uy * size * .72, y - uy * size - ux * size * .72), **o)

    def cord(self, r, pts, w=2.4, **o):
        """A line with no corners in it."""
        return self.line(r, w, *pts, smooth=True, **o)

    # Casting.

    def cast(self, n):
        px = {}
        edge = max(1, int(round(n / 32.0)))
        for draw, r, lit, cut, flat, clip in self.layers:
            big = Image.new("L", (32 * UNIT, 32 * UNIT), 0)
            draw(ImageDraw.Draw(big))
            box = big.getbbox()
            if not box:
                continue
            small = big.resize((n, n), Image.BOX).load()
            least = 100 if n == 16 else 128
            on = set((x, y) for y in range(n) for x in range(n) if small[x, y] >= least)
            if clip:
                on = set(p for p in on if p in px)
            if r is None:
                for p in on:
                    px.pop(p, None)
                continue
            if cut:
                for x, y in on:
                    for q in ((x + 1, y), (x - 1, y), (x, y + 1), (x, y - 1)):
                        if q in px and q not in on:
                            px[q] = mix(px[q], INK, .78)
            if flat or not isinstance(r, list):
                c = rgb(r if not isinstance(r, list) else r[3])
                for p in on:
                    px[p] = c
                continue
            x0, y0, x1, y1 = [v / float(32 * UNIT) * n for v in box]
            w, h = max(1, x1 - x0), max(1, y1 - y0)
            for x, y in on:
                t = .56 + lit - ((x + .5 - x0) / w - .5) * .26 - ((y + .5 - y0) / h - .5) * .30
                for e in range(1, edge + 1):
                    if (x - e, y) not in on or (x, y - e) not in on:
                        t += .24 / edge
                    if (x + e, y) not in on or (x, y + e) not in on:
                        t -= .27 / edge
                px[(x, y)] = r[int(clamp(t, 0, .999) * len(r))]
        c = common.Canvas(n)
        for (x, y), v in px.items():
            c.set(x, y, v)
        return c.outline(INK).image()


# ---------------------------------------------------------------- the six signs

def _arc(cx, cy, rx, ry, a0, a1, step=10):
    n = max(2, int(abs(a1 - a0) / float(step)))
    return [(cx + rx * math.cos(math.radians(a0 + (a1 - a0) * k / n)), cy + ry * math.sin(math.radians(a0 + (a1 - a0) * k / n))) for k in range(n + 1)]


def _petals():
    out = []
    for k in range(8):
        a = k * 45 - 90
        out += [(16 + d * math.cos(math.radians(a + t)), 16 + d * math.sin(math.radians(a + t))) for t, d in ((-22, 11.6), (-15, 15.4), (0, 16.4), (15, 15.4), (22, 11.6))]
    return out


SIGN = {
    "ember": _petals(),
    "frost": [(16, -.4), (30, 7.6), (30, 24.4), (16, 32.4), (2, 24.4), (2, 7.6)],
    "storm": [(16, -1), (33, 16), (16, 33), (-1, 16)],
    "blood": [(16, -1), (21, 6)] + _arc(16, 18.6, 13.4, 13, -44, 224) + [(11, 6)],
    "void": _arc(16, 17, 16, 16.4, 180, 360) + [(30.4, 21.4), (22.4, 22.4), (23, 31.8), (9, 31.8), (9.6, 22.4), (1.6, 21.4)],
    "stone": [(1.4, 3), (8, 1.2), (12, 3), (19, 1), (24, 2.8), (30.6, 1.6), (29.4, 9), (31, 15), (29.6, 21), (31, 30), (24, 30.8), (18, 29.4), (11, 31), (6, 29.6), (.8, 30.6), (2.4, 23), (.8, 16), (2.2, 10)],
}


def _half(pts, left):
    """The part of a sign on one side of the middle."""
    out, keep = [], (lambda x: x <= 16) if left else (lambda x: x >= 16)
    for i in range(len(pts)):
        (x0, y0), (x1, y1) = pts[i - 1], pts[i]
        if keep(x0) != keep(x1):
            out.append((16, y0 + (y1 - y0) * (16 - x0) / (x1 - x0)))
        if keep(x1):
            out.append((x1, y1))
    return out


def sign(i, a, b=None):
    """A system's sign, or half each of two. Dark, with a lit rim, so that what stands on it is the brightest thing."""
    for who, left in ((a, True), (b, False)) if b else ((a, None),):
        whole = SIGN[who]
        small = [(16 + (x - 16) * .83, 16 + (y - 16) * .83) for x, y in whole]
        i.poly(OF[who], *(whole if left is None else _half(whole, left)), lit=-.1, cut=False)
        i.poly(OF[who], *(small if left is None else _half(small, left)), lit=-.46, cut=False)
    return i


def _smooth(pts, closed):
    n, out = len(pts), []
    for i in range(n if closed else n - 1):
        if closed:
            p0, p1, p2, p3 = pts[i - 1], pts[i], pts[(i + 1) % n], pts[(i + 2) % n]
        else:
            p0, p1, p2, p3 = pts[max(0, i - 1)], pts[i], pts[i + 1], pts[min(n - 1, i + 2)]
        for s in range(10):
            t = s / 10.0
            out.append(tuple(.5 * (2 * p1[k] + (p2[k] - p0[k]) * t + (2 * p0[k] - 5 * p1[k] + 4 * p2[k] - p3[k]) * t * t
                                   + (3 * p1[k] - p0[k] - 3 * p2[k] + p3[k]) * t ** 3) for k in (0, 1)))
    return out if closed else out + [pts[-1]]


ALL = {}
ORDER = []


def icon(key):
    """Registers a drawing. It is handed an empty Icon and may return another."""
    def deco(fn):
        assert key not in ALL, key
        ALL[key] = fn
        ORDER.append(key)
        return fn
    return deco


def graft(key, *systems):
    """The same, for something that stands on the sign of its system, or of two."""
    def deco(fn):
        icon("boon/" + key)(lambda i: fn(sign(i, *systems)))
        return fn
    return deco


def draw(key):
    i = Icon()
    return ALL[key](i) or i


def ids(src, name, pattern):
    """What the game itself says exists, so nothing can be added there and forgotten here."""
    with open(os.path.join(src, name), encoding="utf-8") as f:
        text = f.read()
    return [m.lower() for m in re.findall(pattern, text, re.M)]


def write():
    from . import pictures  # noqa: F401  registers everything
    core = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "src", "main", "java", "com", "riftfall", "core")
    need = ["boon/" + k for k in ids(core, "Boons.java", r'^        (?:add|duo)\("(\w+)"')] + ["relic/" + k for k in ids(core, "Relics.java", r'\badd\("(\w+)"')]
    for family, name in (("ability", "Ability"), ("pact", "Pact"), ("status", "Status")):
        need += [family + "/" + k for k in ids(core, name + ".java", r'^    ([A-Z][A-Z_]+)\("')]
    need += ["help/" + k for k in ids(core, "Unlocks.java", r'Kind\.HELP, "(\w+)"')]
    missing = [k for k in need if k not in ALL]
    extra = [k for k in ORDER if k.split("/")[0] in ("ability", "boon", "relic", "help", "pact", "status") and k not in need]
    assert not missing and not extra, "icons missing for %s, or left over: %s" % (missing, extra)
    drawn = [draw(k) for k in ORDER]
    rows = -(-len(ORDER) // COLUMNS)
    for n in SIZES:
        sheet = Image.new("RGBA", (COLUMNS * (n + 2), rows * (n + 2)), (0, 0, 0, 0))
        for i, d in enumerate(drawn):
            sheet.paste(d.cast(n), (i % COLUMNS * (n + 2) + 1, i // COLUMNS * (n + 2) + 1))
        save(sheet, "gui", "icons_%d.png" % n)
    f = common.path(common.ASSETS, "textures", "gui", "icons.txt")
    with open(f, "w", encoding="utf-8", newline="\n") as out:
        out.write("\n".join(ORDER) + "\n")
    common.WRITTEN.append(f)
