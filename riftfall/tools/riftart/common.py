"""Palette and drawing helpers shared by every sheet. All noise is seeded, so output is byte-stable."""
import json
import math
import os
import random

from PIL import Image

RES = os.path.join(os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__)))), "src", "main", "resources")
ASSETS = os.path.join(RES, "assets", "riftfall")
WRITTEN = []


def rgb(c):
    if isinstance(c, tuple):
        return c[:3]
    c = c.lstrip("#")
    return tuple(int(c[i:i + 2], 16) for i in (0, 2, 4))


def ramp(*cols):
    return [rgb(c) for c in cols]


def mix(a, b, t):
    a, b = rgb(a), rgb(b)
    return tuple(int(round(a[i] + (b[i] - a[i]) * t)) for i in range(3))


def clamp(v, lo=0.0, hi=1.0):
    return max(lo, min(hi, v))


def pick(r, v):
    """Tone of ramp r for brightness v in 0..1, hard steps so it stays pixel art."""
    return r[int(clamp(v, 0, .9999) * len(r))]


def smooth(t):
    return t * t * (3 - 2 * t)


# The palette in docs/ART.md, plus the in-between steps a ramp needs. Darkest first.
INK = rgb("#0b0c0b")
SOOT, SLATE, STONE = rgb("#0e1110"), rgb("#1a1f1d"), rgb("#2b322f")
TALLOW, ASH, DANGER = rgb("#e9e1cc"), rgb("#9a9c8e"), rgb("#d8432f")
BRASS = rgb("#f0cf8a")
BRONZE = ramp("#1f150e", "#33231a", "#4a3320", "#6a4a2a", "#8a6236", "#a87a48", "#c4935a")
BRIGHT = ramp("#33231a", "#6a4a2a", "#8a6236", "#c4935a", "#dcb06e", "#f0cf8a", "#fdeec2")
VERD = ramp("#16302b", "#234840", "#2f5a50", "#3e7365", "#4e8c7b", "#6fa794", "#8fc2ae")
IRON = ramp("#0f1212", "#1b1f1f", "#2a2f2e", "#3d4442", "#565e5a", "#7a827b", "#a5aa9e")
OAK = ramp("#1a120c", "#2a1d13", "#3c2a1b", "#523a25", "#6b4e32", "#866645")
ROCK = ramp("#171b1a", "#242a28", "#343b38", "#474f4a", "#5d655e", "#777e74", "#96998b")
BONE = ramp("#3c372c", "#6b6350", "#958b70", "#bdb295", "#ddd3b8", "#f3ecd8")
CLAY = ramp("#26160f", "#432619", "#643a26", "#85513a", "#a56c4d", "#c08a68")
FIRE = ramp("#3a0f08", "#7a1f0c", "#c2400f", "#e8743b", "#f7a63c", "#fbd873", "#fff6cf")
PATRON = {"ember": "#e8743b", "frost": "#9ccbd9", "storm": "#e9cf5b", "blood": "#c23b3b", "void": "#8a7bb0", "stone": "#b39b74"}


class Noise:
    """Value noise that wraps every `size` pixels."""

    def __init__(self, seed, size, cell):
        self.size, self.cell, self.n = size, cell, size // cell
        r = random.Random("riftfall-%s" % seed)
        self.g = [[r.random() for _ in range(self.n)] for _ in range(self.n)]

    def __call__(self, x, y):
        x, y = (x % self.size) / self.cell, (y % self.size) / self.cell
        xi, yi = int(x), int(y)
        fx, fy = smooth(x - xi), smooth(y - yi)
        g, n = self.g, self.n
        a = g[yi % n][xi % n] * (1 - fx) + g[yi % n][(xi + 1) % n] * fx
        b = g[(yi + 1) % n][xi % n] * (1 - fx) + g[(yi + 1) % n][(xi + 1) % n] * fx
        return a * (1 - fy) + b * fy


def fractal(seed, size, cells, weights):
    ns = [Noise("%s-%d" % (seed, c), size, c) for c in cells]
    total = float(sum(weights))
    return lambda x, y: sum(n(x, y) * w for n, w in zip(ns, weights)) / total


def voronoi(seed, size, count):
    """Returns f(x, y) -> (cell index, distance to nearest edge), wrapping every `size` pixels."""
    r = random.Random("riftfall-v-%s" % seed)
    pts = [(r.random() * size, r.random() * size) for _ in range(count)]

    def f(x, y):
        ds = []
        for i, (px, py) in enumerate(pts):
            dx, dy = abs(x - px), abs(y - py)
            dx, dy = min(dx, size - dx), min(dy, size - dy)
            ds.append((math.hypot(dx, dy), i))
        ds.sort()
        return ds[0][1], ds[1][0] - ds[0][0]
    return f


class Canvas:
    """Sparse RGBA pixels: easier to outline and query than an image."""

    def __init__(self, w, h=None):
        self.w, self.h, self.px = w, h or w, {}

    def inside(self, x, y):
        return 0 <= x < self.w and 0 <= y < self.h

    def set(self, x, y, c, a=255):
        if c is not None and self.inside(x, y):
            self.px[(x, y)] = rgb(c) + (a,)
        return self

    def get(self, x, y):
        p = self.px.get((x, y))
        return p[:3] if p else None

    def each(self, fn, only=False):
        """fn(x, y) -> colour or None. With only=True, touches just the pixels already drawn."""
        out = {}
        for y in range(self.h):
            for x in range(self.w):
                if only and (x, y) not in self.px:
                    continue
                c = fn(x, y)
                if c is not None:
                    out[(x, y)] = rgb(c) + (255,)
        self.px.update(out)
        return self

    def rect(self, x0, y0, x1, y1, c):
        for y in range(y0, y1 + 1):
            for x in range(x0, x1 + 1):
                self.set(x, y, c)
        return self

    def frame(self, x0, y0, x1, y1, light, dark):
        """One pixel box edge, lit from the top left."""
        self.rect(x1, y0, x1, y1, dark).rect(x0, y1, x1, y1, dark)
        return self.rect(x0, y0, x1 - 1, y0, light).rect(x0, y0, x0, y1 - 1, light)

    def art(self, x0, y0, rows, key):
        for y, row in enumerate(rows):
            for x, ch in enumerate(row):
                if ch in key:
                    self.set(x0 + x, y0 + y, key[ch])
        return self

    def outline(self, c, diagonal=False):
        near = [(1, 0), (-1, 0), (0, 1), (0, -1)] + ([(1, 1), (1, -1), (-1, 1), (-1, -1)] if diagonal else [])
        for x, y in list(self.px):
            for dx, dy in near:
                p = (x + dx, y + dy)
                if p not in self.px and self.inside(*p):
                    self.px[p] = rgb(c) + (254,)
        for p, v in self.px.items():
            if v[3] == 254:
                self.px[p] = v[:3] + (255,)
        return self

    def paste(self, other, x0=0, y0=0):
        for (x, y), c in other.px.items():
            if self.inside(x + x0, y + y0):
                self.px[(x + x0, y + y0)] = c
        return self

    def image(self):
        im = Image.new("RGBA", (self.w, self.h), (0, 0, 0, 0))
        for p, c in self.px.items():
            im.putpixel(p, c)
        return im

    def tile(self):
        """For block faces: every pixel must be opaque."""
        assert len(self.px) == self.w * self.h, "hole in an opaque tile"
        return self.image().convert("RGB")


def path(*p):
    f = os.path.join(*p)
    if not os.path.isdir(os.path.dirname(f)):
        os.makedirs(os.path.dirname(f))
    return f


def save(img, *p):
    f = path(ASSETS, "textures", *p)
    img.save(f)
    WRITTEN.append(f)


def write_json(obj, *p):
    f = path(*p)
    with open(f, "w", encoding="utf-8", newline="\n") as out:
        out.write(json.dumps(obj, indent=2) + "\n")
    WRITTEN.append(f)
