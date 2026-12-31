"""What every tile painter here uses: palettes, noise that joins up at the edges, and ways of putting pixels down in clumps rather than one by one."""
import os, random
import numpy as np
from PIL import Image

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '../../src/main/resources/assets/hoard/tiles/')


def ramp(text):
    """Colours from dark to light: 'rrggbb rrggbb ...'."""
    return np.array([[int(h[i:i + 2], 16) for i in (0, 2, 4)] for h in text.split()], np.uint8)


def noise(w, h, cells_x, cells_y, seed):
    """Smooth and seamless, about 0 to 1: this many bumps across and down."""
    r = np.random.RandomState(seed)
    a = r.rand(cells_y, cells_x) * 2 * np.pi
    gx, gy = np.cos(a), np.sin(a)
    X, Y = np.meshgrid((np.arange(w) + .5) * cells_x / w, (np.arange(h) + .5) * cells_y / h)
    x0, y0 = X.astype(int), Y.astype(int)
    fx, fy = X - x0, Y - y0
    f = lambda t: t * t * t * (t * (t * 6 - 15) + 10)
    def lean(ix, iy, dx, dy):
        ix, iy = ix % cells_x, iy % cells_y
        return gx[iy, ix] * dx + gy[iy, ix] * dy
    u, v = f(fx), f(fy)
    n = (lean(x0, y0, fx, fy) * (1 - u) + lean(x0 + 1, y0, fx - 1, fy) * u) * (1 - v) + (lean(x0, y0 + 1, fx, fy - 1) * (1 - u) + lean(x0 + 1, y0 + 1, fx - 1, fy - 1) * u) * v
    return np.clip(.5 + n * .85, 0, 1)


def layers(w, h, cx, cy, seed, many=3, less=.5):
    s, t, k = 0, 0, 1.
    for i in range(many):
        s = s + noise(w, h, cx << i, cy << i, seed + i * 17) * k
        t += k
        k *= less
    return s / t


def cells(w, h, many, seed, squash=1., even=.0):
    """Cracked into pieces: for each pixel the distance to the nearest edge between two, which piece it is in, and where it is within it."""
    r = np.random.RandomState(seed)
    pts = []
    tries = 0
    gap = np.sqrt(w * h / many) * (.55 + even)
    while len(pts) < many and tries < 20000:
        tries += 1
        p = r.rand(2) * (w, h)
        if all(np.hypot(min(abs(p[0] - q[0]), w - abs(p[0] - q[0])), min(abs(p[1] - q[1]), h - abs(p[1] - q[1])) * squash) > gap * (1 if tries < 8000 else .6) for q in pts):
            pts.append(p)
    P = np.array(pts)
    X, Y = np.meshgrid(np.arange(w) + .5, np.arange(h) + .5)
    dx = X[..., None] - P[:, 0]
    dy = Y[..., None] - P[:, 1]
    dx -= np.round(dx / w) * w
    dy -= np.round(dy / h) * h
    d = np.sqrt(dx ** 2 + (dy * squash) ** 2)
    o = np.argsort(d, -1)
    a, b = np.take_along_axis(d, o[..., :1], -1)[..., 0], np.take_along_axis(d, o[..., 1:2], -1)[..., 0]
    i = o[..., 0]
    ox = np.take_along_axis(dx, o[..., :1], -1)[..., 0]
    oy = np.take_along_axis(dy, o[..., :1], -1)[..., 0]
    return b - a, i, ox, oy


def tidy(idx, times=1):
    """Lone pixels join their neighbours: a pixel none of whose four neighbours is like it takes the commonest near it."""
    for _ in range(times):
        n = [np.roll(idx, s, a) for s, a in ((1, 0), (-1, 0), (1, 1), (-1, 1))]
        alone = ~np.any([m == idx for m in n], 0)
        med = np.sort(np.stack(n), 0)[1]
        idx = np.where(alone, med, idx)
    return idx


def steps(v, cuts):
    """Turns a value into a number of a colour."""
    return np.digitize(v, cuts)


def paint(idx, pal):
    out = np.zeros(idx.shape + (4,), np.uint8)
    out[..., :3] = pal[np.clip(idx, 0, len(pal) - 1)]
    out[..., 3] = np.where(idx < 0, 0, 255)
    return out


def rgba(w=16, h=16):
    return np.zeros((h, w, 4), np.uint8)


def dot(img, x, y, c, wrap=True):
    h, w = img.shape[:2]
    if wrap:
        x, y = x % w, y % h
    if 0 <= x < w and 0 <= y < h:
        img[y, x] = (*map(int, c), 255)


def save(name, img):
    Image.fromarray(img, 'RGBA').save(OUT + name + '.png')


def shift(pal, hue=(0, 0, 0), much=1.):
    return np.clip(pal.astype(float) * much + np.array(hue), 0, 255).astype(np.uint8)
