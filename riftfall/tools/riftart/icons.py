"""Every small picture in the interface: skills, boons, relics, upgrades, weights, choices, statuses and HUD marks.

Pictures are described as shapes on a 32 unit square and cast at 16, 32 and 48 pixels, so each size has its own clean
pixels instead of a stretched copy. Shapes are lit from the top left in hard steps; where one overlaps another it cuts
a dark line, and the whole gets an ink edge, which keeps the silhouette on any plate.

A family shares a palette, not a frame: skills are bone and bronze with their class's colour, boons are cast in their
bell's colour, relics are things you could pick up, upgrades are bright bell metal and weights are lead.
"""
import math
import os
import re

from PIL import Image, ImageDraw

from . import common
from .common import ASH, BONE, BRIGHT, BRONZE, CLAY, FIRE, INK, IRON, OAK, ROCK, SLATE, SOOT, TALLOW, VERD, clamp, mix, ramp, rgb, save

SIZES = (16, 32, 48)
UNIT = 24
COLUMNS = 16


def tones(base, dark="#120f0d", light="#fff8e6"):
    """Six steps through a colour."""
    return [mix(base, dark, .78), mix(base, dark, .52), mix(base, dark, .24), rgb(base), mix(base, light, .34), mix(base, light, .7)]


EMBER = ramp("#3a0f08", "#7a1f0c", "#b83e12", "#e8743b", "#f7a63c", "#fbd873", "#fff6cf")
FROST = ramp("#14242b", "#2c4a56", "#54808f", "#86b3c2", "#b4dbe4", "#e8f8fa")
STORM = ramp("#352708", "#6e5414", "#ab8a28", "#e0c044", "#f6e07a", "#fffbd6")
BLOOD = ramp("#26080a", "#560f13", "#8e1f22", "#c23b3b", "#e06a58", "#f7b49a")
VOID = ramp("#1a1526", "#352c4c", "#584a7a", "#8a7bb0", "#b5a8d2", "#e4dcf2")
EARTH = ramp("#231c12", "#4a3c28", "#7d6845", "#b39b74", "#d3c09a", "#f0e4c6")
OF = {"ember": EMBER, "frost": FROST, "storm": STORM, "blood": BLOOD, "void": VOID, "stone": EARTH}
WAX = ramp("#4a4232", "#8c7f62", "#bfb18e", "#e0d4b4", "#f3ecd4", "#fffaea")
LEAD = ramp("#0f1213", "#23292b", "#3c4547", "#5a6668", "#7e8b8c", "#aab5b3")
LINEN = ramp("#38352f", "#6e685a", "#a09886", "#c9c1ac", "#e6dfcb", "#fbf7ea")
RED = ramp("#2a0b08", "#5c170f", "#93291b", "#d8432f", "#ee7a5c", "#fbc0a4")
WOOL = ramp("#2a1210", "#5a211c", "#93382d", "#c25a45", "#de8a70", "#f3c4ac")
GRASS = ramp("#121a0f", "#26371d", "#41592d", "#64823f", "#8fa95e", "#bccf8e")
SOIL = ramp("#14100c", "#2a2018", "#443426", "#614b36", "#7e6549", "#9c8264")
GOLD = ramp("#3a2a10", "#75551f", "#b08434", "#dcae52", "#f3d382", "#fff3c4")
DARK = ramp("#0b0c0b", "#14181a", "#1f2527", "#2d3537", "#3f4a4b", "#566161")

VERGER, BREAKER, FOWLER = tones("#5b8fcf"), tones("#c8452f"), tones("#6fa552")
MOURNER, CHANDLER, RINGER = tones("#8468b4"), tones("#ee8b2e"), tones("#45b5b0")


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

    # Things that turn up a lot in a belfry.

    def bell(self, r, cx, top, w, h, **o):
        """Front view. w is the width of the lip, h the height including the crown."""
        s = w / 20.0
        t, b = top + h * .16, top + h
        bh = b - t
        if o.pop("crown", True):
            self.ring(r, cx, t, h * .13, max(1.7, 2.4 * s), 180, 360, lit=-.05, cut=False)
        half = [(0, .30), (.05, .40), (.14, .50), (.30, .55), (.52, .60), (.70, .68), (.84, .82), (.94, .97), (1, 1)]
        pts = [(cx - w / 2 * x, t + bh * y) for y, x in half] + [(cx + w / 2 * x, t + bh * y) for y, x in reversed(half)]
        self.poly(r, *pts, **o)
        if o.get("wire", True) and w > 9:
            self.line(r, max(1, 1.2 * s), (cx - w * .33, t + bh * .70), (cx + w * .33, t + bh * .70), lit=.3, cut=False, clip=True)
            self.line(r, max(1, 1.1 * s), (cx - w * .5, t + bh * .92), (cx + w * .5, t + bh * .92), lit=-.3, cut=False, clip=True)
        return self

    def flame(self, cx, base, h, r=EMBER, core=True, lean=0, **o):
        w = h * .33
        self.blob(r, (cx + lean, base - h), (cx + w * .55 + lean * .4, base - h * .62), (cx + w, base - h * .28), (cx + w * .55, base - h * .02), (cx, base), (cx - w * .55, base - h * .02), (cx - w, base - h * .3), (cx - w * .45 + lean * .4, base - h * .55), lit=o.get("lit", 0), cut=o.get("cut", True))
        if core:
            self.blob(r, (cx + lean * .4, base - h * .55), (cx + w * .45, base - h * .22), (cx, base - h * .06), (cx - w * .45, base - h * .24), lit=.42, cut=False)
        return self

    def drop(self, r, cx, top, h, **o):
        w = h * .36
        return self.blob(r, (cx, top), (cx + w * .5, top + h * .42), (cx + w, top + h * .72), (cx, top + h), (cx - w, top + h * .72), (cx - w * .5, top + h * .42), **o)

    def candle(self, cx, top, bottom, w, r=WAX, lit=True, **o):
        self.rect(r, cx - w / 2.0, top, cx + w / 2.0, bottom, **o)
        if lit:
            self.flame(cx, top - .3, max(5, w * 2), o.get("fire", EMBER))
        return self

    def bolt(self, r, *pts, **o):
        """Jagged stroke that thins to a point."""
        w = o.pop("w", 3.6)
        n = len(pts)
        return self.line(r, [w * (1 - .72 * i / (n - 1.0)) for i in range(n)], *pts, **o)

    def nail(self, r, x, y, length, turn=0):
        old = self.at
        a, s = math.radians(turn), length
        tip = (x + math.sin(a) * -s, y + math.cos(a) * s)
        self.line(r, (2.4, .7), (x, y), tip)
        nx, ny = math.cos(a), math.sin(a)
        self.line(r, 2.2, (x - nx * 1.9, y - ny * 1.9), (x + nx * 1.9, y + ny * 1.9), lit=.15)
        self.at = old
        return self

    def coffin(self, r, cx, cy, w, h, **o):
        """The six-sided lid."""
        return self.poly(r, (cx - w * .3, cy - h / 2.0), (cx + w * .3, cy - h / 2.0), (cx + w / 2.0, cy - h * .2), (cx + w * .26, cy + h / 2.0), (cx - w * .26, cy + h / 2.0), (cx - w / 2.0, cy - h * .2), **o)

    def spade(self, handle=OAK, blade=IRON):
        """Upright, blade down."""
        self.line(handle, 2.4, (16, 5), (16, 19)).line(handle, 2.6, (12.4, 3.6), (19.6, 3.6), lit=.1)
        self.poly(blade, (10.6, 17.5), (21.4, 17.5), (21.4, 25), (19, 28.4), (16, 30), (13, 28.4), (10.6, 25))
        return self.line(blade, 1.2, (16, 19.5), (16, 25), lit=-.3, cut=False)

    def rope(self, pts, w=2.8, r=None, smooth=True):
        """Laid hemp with its strands showing."""
        r = r or ramp("#33281a", "#5e4a30", "#8a7048", "#b3976a", "#d3bb8c", "#ece0ba")
        self.line(r, w, *pts, smooth=smooth)
        p = _smooth(pts, False) if smooth else _dense(pts)
        run = 0
        for i in range(1, len(p)):
            run += math.hypot(p[i][0] - p[i - 1][0], p[i][1] - p[i - 1][1])
            if run > 2.7:
                run = 0
                dx, dy = p[i][0] - p[i - 1][0], p[i][1] - p[i - 1][1]
                ln = math.hypot(dx, dy) or 1
                dx, dy = dx / ln, dy / ln
                x, y = p[i]
                h = w * .42
                self.line(r[1], .8, (x - dy * h - dx * .7, y + dx * h - dy * .7), (x + dy * h + dx * .7, y - dx * h + dy * .7), flat=True, cut=False, clip=True)
        return self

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


def _dense(pts):
    out = []
    for i in range(len(pts) - 1):
        for s in range(12):
            t = s / 12.0
            out.append((pts[i][0] + (pts[i + 1][0] - pts[i][0]) * t, pts[i][1] + (pts[i + 1][1] - pts[i][1]) * t))
    return out + [pts[-1]]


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
    for family, name in (("ability", "Ability"), ("upgrade", "MetaUpgrade"), ("pact", "Pact"), ("status", "Status")):
        need += [family + "/" + k for k in ids(core, name + ".java", r'^    ([A-Z][A-Z_]+)\("')]
    missing = [k for k in need if k not in ALL]
    extra = [k for k in ORDER if k.split("/")[0] in ("ability", "boon", "relic", "upgrade", "pact", "status") and k not in need]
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
