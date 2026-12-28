"""Builds, unwraps and paints the enemy models. A model is written down once, in mobs.py, and this turns it into the
two sheets (colour, and what glows) and the mesh file the game reads.

Every surface is painted where it stands. Each texel knows its place on the body, how deep in a corner it sits and how
near a coal it is, so grime gathers under arms, edges are rubbed and fire lights what is beside it. Nothing has to line
up by hand. Texels are half a model unit: twice as fine as a block, which leaves room for stitches and letters.

Lengths are model units, sixteen to a block. x is the model's left, y is up from the floor and the front is -z.
Rotations are the game's own (radians, positive x bows forward, applied z then y then x).
"""
import hashlib
import json
import math

import numpy as np
from PIL import Image

from . import common

DENSITY = 2
# How far away another part can be and still shade this one.
REACH = 11.
SKY = np.array([.25, -.9, -.35]) / math.sqrt(.25 ** 2 + .81 + .35 ** 2)


# ---------------------------------------------------------------- noise

def seed_of(*words):
    return int.from_bytes(hashlib.md5(("riftfall-" + "-".join(map(str, words))).encode()).digest()[:4], "little")


def _hash(ix, iy, iz, seed):
    h = (ix * 374761393 + iy * 668265263 + iz * 1440662683 + seed * 1274126177) & 0xFFFFFFFF
    h = ((h ^ (h >> 13)) * 1274126177) & 0xFFFFFFFF
    h = ((h ^ (h >> 16)) * 2246822519) & 0xFFFFFFFF
    return ((h ^ (h >> 15)) & 0xFFFFFF) / float(0x1000000)


def noise(p, cell, seed):
    """Value noise in three dimensions, 0..1. cell may be a triple to stretch the grain."""
    q = p / np.asarray(cell, float)
    i = np.floor(q).astype(np.int64)
    f = q - i
    f = f * f * (3 - 2 * f)
    out = 0
    for c in range(8):
        d = np.array([c & 1, c >> 1 & 1, c >> 2 & 1])
        w = np.prod(np.where(d == 1, f, 1 - f), axis=-1)
        j = i + d
        out = out + w * _hash(j[..., 0], j[..., 1], j[..., 2], seed)
    return out


def speck(p, cell, seed):
    """One random number per cell, no blending."""
    i = np.floor(p / np.asarray(cell, float)).astype(np.int64)
    return _hash(i[..., 0], i[..., 1], i[..., 2], seed)


def cracks(p, cell, seed):
    """Distance to the nearest border between two cells of a cracked solid: 0 on the crack, about 1 in the middle."""
    q = p / float(cell)
    i = np.floor(q).astype(np.int64)
    best = np.full(q.shape[:-1], 9.)
    second = np.full(q.shape[:-1], 9.)
    for dx in (-1, 0, 1):
        for dy in (-1, 0, 1):
            for dz in (-1, 0, 1):
                j = i + np.array([dx, dy, dz])
                at = np.stack([j[..., k] + _hash(j[..., 0], j[..., 1], j[..., 2], seed + 17 * k + 1) for k in range(3)], -1)
                d = np.sqrt(((q - at) ** 2).sum(-1))
                near = d < best
                second = np.where(near, best, np.minimum(second, d))
                best = np.where(near, d, best)
    return second - best


# ---------------------------------------------------------------- the model

def rotation(r):
    (sx, sy, sz), (cx, cy, cz) = np.sin(r), np.cos(r)
    x = np.array([[1, 0, 0], [0, cx, -sx], [0, sx, cx]])
    y = np.array([[cy, 0, sy], [0, 1, 0], [-sy, 0, cy]])
    z = np.array([[cz, -sz, 0], [sz, cz, 0], [0, 0, 1]])
    return z @ y @ x


class Mat:
    """How a surface is painted: draw(spot) gives colour, what is solid, and what glows (or None)."""

    def __init__(self, draw, solid=True, lamp=0, flat=False):
        self.draw, self.solid, self.lamp, self.flat = draw, solid, lamp, flat


class Face:
    """A flat four-cornered face. Points are in its part's space, y down."""

    def __init__(self, part, mat, pts, name, axis, ink):
        self.part, self.mat, self.name, self.axis, self.ink = part, mat, name, axis, ink
        self.p = np.array(pts, float)
        a = self.p[1] - self.p[0]
        n = np.cross(self.p[1] - self.p[0], self.p[2] - self.p[0])
        if np.linalg.norm(n) < 1e-9:
            n = np.cross(self.p[2] - self.p[0], self.p[3] - self.p[0])
            a = self.p[2] - self.p[3]
        # Points run clockwise as seen from outside, which with y down makes this the inward side.
        self.into = n / np.linalg.norm(n)
        self.n = -self.into
        self.a = a / np.linalg.norm(a)
        self.b = np.cross(self.into, self.a)
        q = np.stack([(self.p - self.p[0]) @ self.a, (self.p - self.p[0]) @ self.b], -1)
        self.low = q.min(0)
        self.q = q - self.low
        self.size = self.q.max(0)
        self.fine = part.model.density
        self.w = max(1, int(math.ceil(self.size[0] * self.fine - .01)))
        self.h = max(1, int(math.ceil(self.size[1] * self.fine - .01)))


class Part:
    def __init__(self, model, name, parent, at, rot):
        self.model, self.name, self.parent, self.rot = model, name, parent, tuple(float(r) for r in rot)
        x, y, z = at
        self.at = (float(x), float(24 - y if parent is None else -y), float(z))
        self.index = len(model.parts)
        model.parts.append(self)
        r, t = rotation(self.rot), np.array(self.at)
        if parent is not None:
            t = parent.r @ t + parent.t
            r = parent.r @ r
        self.r, self.t = r, t

    def part(self, name, at, rot=(0, 0, 0)):
        return Part(self.model, name, self, at, rot)

    def face(self, mat, pts, name, axis=1, ink=None):
        self.model.faces.append(Face(self, mat, pts, name, axis, ink))
        return self

    def box(self, mat, at, size, rot=None, top=(1, 1), foot=(1, 1), lean=(0, 0), skip="", axis=None, ink=None):
        """A box about its centre. top and foot scale its ends, lean slides the top. skip leaves faces out:
        u d n s w e, where n is the front and w the model's right. axis is the way its grain runs."""
        w, h, d = size
        if axis is None:
            axis = int(np.argmax(size))
        x, y, z = w / 2., h / 2., d / 2.
        c = []
        for dy, (sx, sz), (lx, lz) in ((-y, top, lean), (y, foot, (0, 0))):
            c += [(-x * sx + lx, dy, -z * sz + lz), (x * sx + lx, dy, -z * sz + lz), (x * sx + lx, dy, z * sz + lz), (-x * sx + lx, dy, z * sz + lz)]
        c = np.array(c, float)
        if rot:
            c = c @ rotation(rot).T
        c = c + np.array([at[0], -at[1], at[2]])
        for name, i in (("n", (0, 1, 5, 4)), ("s", (2, 3, 7, 6)), ("w", (3, 0, 4, 7)), ("e", (1, 2, 6, 5)), ("u", (3, 2, 1, 0)), ("d", (4, 5, 6, 7))):
            if name in skip or name in "ns" and w * h < .01 or name in "we" and d * h < .01 or name in "ud" and w * d < .01:
                continue
            self.face(mat, c[list(i)], name, axis, ink)
        return self

    def sheet(self, mat, at, size, rot=None, ink=None, foot=1):
        """A flat piece of cloth or hair hanging in the x/y plane, seen from both sides."""
        return self.box(mat, at, (size[0], size[1], 0), rot, skip="sweud", axis=1, ink=ink, foot=(foot, 1))

    def lathe(self, mat, at, rings, n=8, caps="", sx=1, sz=1, rot=None, turn=.5, inside=None, gap=None):
        """A turned shape: rings of (height, radius) from the top down. inside is the material seen up its mouth. gap says
        which (band, side) are missing."""
        def ring(y, r):
            a = [2 * math.pi * (i + turn) / n for i in range(n)]
            c = np.array([(-math.sin(t) * r * sx / math.cos(math.pi / n), -y, -math.cos(t) * r * sz / math.cos(math.pi / n)) for t in a])
            if rot:
                c = c @ rotation(rot).T
            return c + np.array([at[0], -at[1], at[2]])
        for band, ((y0, r0), (y1, r1)) in enumerate(zip(rings, rings[1:])):
            a, b = ring(y0, r0), ring(y1, r1)
            for i in range(n):
                if gap and gap(band, i):
                    continue
                j = (i + 1) % n
                pts = [a[j], a[i], b[i], b[j]]
                self.face(mat, pts, "side", 1)
                if inside:
                    # Set in a little: the game draws both sides of a face, and two in one place would flicker.
                    k, l = ring(y0, max(.1, r0 - .3)), ring(y1, max(.1, r1 - .3))
                    self.face(inside, [k[i], k[j], l[j], l[i]], "in", 1)
        for where, (y, r), order in (("u", rings[0], 1), ("d", rings[-1], -1)):
            if where in caps:
                c = ring(y, r)
                mid = c.mean(0)
                for i in range(0, n, 2):
                    pts = [mid, c[i], c[(i + 1) % n], c[(i + 2) % n]]
                    self.face(mat, pts[::order], where, 1)
        return self

    def rope(self, mat, points, r=1., taper=1.):
        """Square lengths laid end to end through the points."""
        pts = [np.array([p[0], -p[1], p[2]], float) for p in points]
        for i, (a, b) in enumerate(zip(pts, pts[1:])):
            d = b - a
            l = np.linalg.norm(d)
            d /= l
            side = np.cross(d, [0, 0, 1.]) if abs(d[2]) < .9 else np.cross(d, [1., 0, 0])
            side /= np.linalg.norm(side)
            up = np.cross(side, d)
            t = i / max(1., len(pts) - 1.)
            r0, r1 = r * (1 + (taper - 1) * t), r * (1 + (taper - 1) * (t + 1. / (len(pts) - 1)))
            over = d * r * .35
            c = [a - over + (side * s + up * u) * r0 for s, u in ((-1, -1), (1, -1), (1, 1), (-1, 1))]
            e = [b + over + (side * s + up * u) * r1 for s, u in ((-1, -1), (1, -1), (1, 1), (-1, 1))]
            along = int(np.argmax(np.abs(d)))
            for k in range(4):
                m = (k + 1) % 4
                self.face(mat, [c[k], c[m], e[m], e[k]], "side", along)
            self.face(mat, [c[3], c[2], c[1], c[0]], "end", along)
            self.face(mat, [e[0], e[1], e[2], e[3]], "end", along)
        return self


class Model:
    def __init__(self, name, density=DENSITY):
        self.name, self.parts, self.faces, self.anchors = name, [], [], []
        # Texels to a unit. One is the size of the pixels in the rooms.
        self.density = density
        self.fire = (240, 120, 50)

    def part(self, name, at, rot=(0, 0, 0)):
        return Part(self, name, None, at, rot)

    def anchor(self, kind, part, at, size, rot=(0, 0, 0)):
        """A place an elite's mark may be fixed: crown, back, side or hem."""
        self.anchors.append((kind, part.index, (float(at[0]), float(-at[1]), float(at[2])), float(size), rot))


# ---------------------------------------------------------------- painting

class Spot:
    """What a material is told about the texels of one face. Every array is (h, w)."""

    def __init__(self, f, model):
        h, w = f.h, f.w
        jj, ii = np.meshgrid((np.arange(w) + .5) / f.fine, (np.arange(h) + .5) / f.fine)
        self.x, self.y, self.w, self.h = jj, ii, f.size[0], f.size[1]
        self.p = f.p[0] + (jj + f.low[0])[..., None] * f.a + (ii + f.low[1])[..., None] * f.b
        self.world = self.p @ f.part.r.T + f.part.t
        self.n = f.part.r @ f.n
        self.name, self.axis, self.seed = f.name, f.axis, seed_of(model.name, f.part.name.rstrip("0123456789"))
        self.q = self.p + np.array([31.7, 7.3, 19.1]) * (f.part.index % 7)
        # Distance to the outline, measured on the real edges so a tapered face is rimmed along its slope.
        edge = np.full((h, w), 1e3)
        self.rim = np.zeros((h, w), bool)
        area = f.q.mean(0)
        for k in range(4):
            a, b = f.q[k], f.q[(k + 1) % 4]
            d = b - a
            l = math.hypot(*d)
            if l < 1e-6:
                continue
            nrm = np.array([-d[1], d[0]]) / l
            if (area - a) @ nrm < 0:
                nrm = -nrm
            e = (jj - a[0]) * nrm[0] + (ii - a[1]) * nrm[1]
            up = f.part.r @ -(nrm[0] * f.a + nrm[1] * f.b)
            self.rim |= (e < edge) & (e < .6) & (up[1] + .3 * up[2] < .1)
            edge = np.minimum(edge, e)
        self.edge = edge
        self.ao = np.ones((h, w))
        self.warm = np.zeros((h, w))
        self.light = np.full((h, w), .5 - .10 * float(self.n[1]) - .02 * float(self.n[2]))
        self.up = -float(self.n[1])
        self.ink = f.ink

    def noise(self, cell, k=0):
        return noise(self.q, cell, self.seed + k)

    def speck(self, cell, k=0):
        return speck(self.q, cell, self.seed + k)

    def cracks(self, cell, k=0):
        return cracks(self.q, cell, self.seed + k)

    def grain(self, long, short, k=0):
        """Noise drawn out along the face's grain."""
        c = [short] * 3
        c[self.axis] = long
        return noise(self.q, c, self.seed + k)

    def shade(self, wear=.5):
        """The brightness everything starts from: sky above, dark in corners, edges rubbed on the lit side."""
        v = self.light - (1 - self.ao) * .62
        chip = self.noise(3, 91)
        on = (self.edge < .5) & (chip > .62 - wear * .5)
        v = v + np.where(on, np.where(self.rim, .20, -.10) * min(1, wear * 1.6), 0)
        return v


def ramp_pick(ramp, v):
    r = np.array([common.rgb(c) for c in ramp], float)
    return r[np.clip((v * len(r)).astype(int), 0, len(r) - 1)]


def trace(model, pts, nrm, quads):
    """Share of the sky each point can see past the rest of the body, looking a short way only."""
    r = np.random.RandomState(7)
    n = 20
    d = r.normal(size=(n, 3))
    d /= np.linalg.norm(d, axis=1)[:, None]
    flip = np.sign((d[None] * nrm[:, None]).sum(-1))
    d = d[None] * np.where(flip == 0, 1, flip)[..., None] + nrm[:, None] * .35
    d /= np.linalg.norm(d, axis=2)[..., None]
    o = pts + nrm * .12
    near = np.full(d.shape[:2], REACH)
    for q in quads:
        a, qn = q[0], q[1]
        den = d @ qn
        t = ((a[0] - o) @ qn)[:, None] / np.where(np.abs(den) < 1e-6, 1e-6, den)
        ok = (t > .02) & (t < near)
        if not ok.any():
            continue
        hit = o[:, None] + d * t[..., None]
        for k in range(4):
            e = a[(k + 1) % 4] - a[k]
            if e @ e < 1e-9:
                continue
            ok &= ((hit - a[k]) @ np.cross(qn, e)) > -1e-6
        near = np.where(ok, t, near)
    return np.clip(near / REACH, 0, 1).mean(1) ** .8


def trace_all(model, pts, nrm, quads):
    """The same sum as trace, with every face looked at together. Bodies of a thousand faces and more would take minutes otherwise."""
    if not quads:
        return np.ones(len(pts))
    r = np.random.RandomState(7)
    n = 14
    d = r.normal(size=(n, 3))
    d /= np.linalg.norm(d, axis=1)[:, None]
    flip = np.sign((d[None] * nrm[:, None]).sum(-1))
    d = d[None] * np.where(flip == 0, 1, flip)[..., None] + nrm[:, None] * .35
    d /= np.linalg.norm(d, axis=2)[..., None]
    m = len(pts)
    d = d.reshape(-1, 3).astype(np.float32)
    o = np.repeat(pts + nrm * .12, n, 0).astype(np.float32)
    a = np.stack([q[0] for q in quads]).astype(np.float32)
    qn = np.stack([q[1] for q in quads]).astype(np.float32)
    # Nothing behind the face can shade it.
    ahead = ((a - pts[0].astype(np.float32)) @ nrm[0].astype(np.float32)).max(1) > .02
    a, qn = a[ahead], qn[ahead]
    if not len(a):
        return np.ones(m)
    den = d @ qn.T
    t = ((a[:, 0] * qn).sum(1)[None] - o @ qn.T) / np.where(np.abs(den) < 1e-6, 1e-6, den)
    ray, quad = np.nonzero((t > .02) & (t < REACH))
    if not len(ray):
        return np.ones(m)
    t = t[ray, quad]
    hit = o[ray] + d[ray] * t[:, None]
    ok = np.ones(len(ray), bool)
    for k in range(4):
        e = a[:, (k + 1) % 4] - a[:, k]
        side = np.cross(qn, e)
        ok &= (((hit - a[quad, k]) * side[quad]).sum(1) > -1e-6) | ((e * e).sum(1) < 1e-9)[quad]
    near = np.full(m * n, REACH, np.float32)
    np.minimum.at(near, ray[ok], t[ok])
    return np.clip(near.reshape(m, n) / REACH, 0, 1).mean(1) ** .8


def paint(model):
    """Returns the colour sheet, the glow sheet and each face's place on them."""
    order = sorted(range(len(model.faces)), key=lambda i: (-model.faces[i].h, -model.faces[i].w, i))
    for tw, th in ((64, 64), (128, 64), (128, 128), (256, 128), (256, 256), (256, 512), (512, 512), (512, 1024), (1024, 1024)):
        x = y = row = 0
        place, fits = {}, True
        for i in order:
            f = model.faces[i]
            if x + f.w > tw:
                x, y, row = 0, y + row, 0
            if y + f.h > th or f.w > tw:
                fits = False
                break
            place[i] = (x, y)
            x, row = x + f.w, max(row, f.h)
        if fits:
            break
    assert fits, model.name + " does not fit its sheet"

    spots = [Spot(f, model) for f in model.faces]
    quads = []
    for f in model.faces:
        if f.mat.solid:
            q = f.p @ f.part.r.T + f.part.t
            quads.append((q, f.part.r @ f.into, q.mean(0), np.linalg.norm(q - q.mean(0), axis=1).max()))
    lamps = []
    for f, s in zip(model.faces, spots):
        if f.mat.lamp:
            lamps.append((s.world.reshape(-1, 3).mean(0), f.part.r @ f.n, f.size[0] * f.size[1] * f.mat.lamp))
    # All of them at once, or a boss would take ten minutes to look through.
    mids, reach = np.array([q[2] for q in quads]).reshape(-1, 3), np.array([q[3] for q in quads])
    at, ln, power = (np.array([l[i] for l in lamps], float).reshape((len(lamps),) + n) for i, n in ((0, (3,)), (1, (3,)), (2, ())))
    for f, s in zip(model.faces, spots):
        # Shadow is soft, so every fourth texel is enough.
        ys, xs = np.unique(np.r_[np.arange(0, f.h, 4), f.h - 1]), np.unique(np.r_[np.arange(0, f.w, 4), f.w - 1])
        pts = s.world[np.ix_(ys, xs)].reshape(-1, 3)
        nrm = np.repeat(s.n[None], len(pts), 0)
        if f.mat.flat:
            ao = np.ones(len(pts))
        else:
            mid = pts.mean(0)
            wide = np.linalg.norm(pts - mid, axis=1).max() + REACH + .5
            ao = getattr(model, "trace", trace)(model, pts, nrm, [quads[i] for i in np.nonzero(np.linalg.norm(mids - mid, axis=1) < wide + reach)[0]])
        warm = np.zeros(len(pts))
        if len(lamps):
            to = at[:, None] - pts[None]
            d2 = (to ** 2).sum(2) + 3
            to = to / np.sqrt(d2)[..., None]
            warm = (power[:, None] * np.clip((to * nrm[None]).sum(2) * .8 + .2, 0, 1) * np.clip(-(to * ln[:, None]).sum(2) + .35, 0, 1) / d2).sum(0)
        for name, v in (("ao", ao), ("warm", warm)):
            g = v.reshape(len(ys), len(xs))
            g = np.stack([np.interp(np.arange(f.w), xs, g[k]) for k in range(len(ys))])
            setattr(s, name, np.stack([np.interp(np.arange(f.h), ys, g[:, k]) for k in range(f.w)], 1))

    colour, glow = np.zeros((th, tw, 4), np.uint8), np.zeros((th, tw, 4), np.uint8)
    lit = set()
    for i, (f, s) in enumerate(zip(model.faces, spots)):
        c, a, e = f.mat.draw(s)
        if f.ink:
            c, a, e = f.ink(s, c, a, e)
        if not f.mat.flat:
            # Light thrown by coals nearby.
            w = np.clip(s.warm, 0, 1)[..., None]
            w = np.floor(w * 6) / 6
            c = c + (np.array(model.fire) - c * .35) * w * .62
        c = np.clip(c, 0, 255)
        x, y = place[i]
        colour[y:y + f.h, x:x + f.w, :3] = c
        colour[y:y + f.h, x:x + f.w, 3] = a * 255
        if e is not None and e.any():
            lit.add(i)
            glow[y:y + f.h, x:x + f.w, :3] = c
            glow[y:y + f.h, x:x + f.w, 3] = (e & a) * 255
    # Colour under holes, so nothing dark bleeds in where the game filters.
    return Image.fromarray(colour, "RGBA"), Image.fromarray(glow, "RGBA"), place, lit


def number(v):
    s = "%.3f" % v
    s = s.rstrip("0").rstrip(".") if "." in s else s
    return "0" if s in ("-0", "") else s


def export(model):
    colour, glow, place, lit = paint(model)
    tw, th = colour.size
    parts = []
    for p in model.parts:
        lists = {"q": [], "g": []}
        for i, f in enumerate(model.faces):
            if f.part is not p:
                continue
            x, y = place[i]
            row = [number(v) for v in f.n]
            for k in range(4):
                u, v = x + f.q[k][0] * f.fine, y + f.q[k][1] * f.fine
                # A hair inside the texel, so a neighbour never shows along an edge.
                u += .02 if f.q[k][0] < f.size[0] / 2 else -.02
                v += .02 if f.q[k][1] < f.size[1] / 2 else -.02
                row += [number(c) for c in f.p[k]] + [number(u), number(v)]
            lists["q"].append(row)
            if i in lit:
                lists["g"].append(row)
        parts.append('{"n":%s,"p":%d,"a":[%s],"r":[%s],"q":[%s],"g":[%s]}' % (
            json.dumps(p.name), -1 if p.parent is None else p.parent.index, ",".join(map(number, p.at)), ",".join(map(number, p.rot)),
            ",".join(",".join(r) for r in lists["q"]), ",".join(",".join(r) for r in lists["g"])))
    anchors = ['{"k":%s,"p":%d,"a":[%s],"s":%s,"r":[%s]}' % (json.dumps(k), p, ",".join(map(number, at)), number(s), ",".join(map(number, r)))
               for k, p, at, s, r in model.anchors]
    common.save(colour, "entity", model.name + ".png")
    if lit:
        common.save(glow, "entity", model.name + "_glow.png")
    f = common.path(common.ASSETS, "models", "entity", model.name + ".json")
    with open(f, "w", encoding="utf-8", newline="\n") as out:
        out.write('{"w":%d,"h":%d,"glow":%s,"parts":[\n%s\n],"anchors":[%s]}\n' % (tw, th, "true" if lit else "false", ",\n".join(parts), ",".join(anchors)))
    common.WRITTEN.append(f)
    return colour, glow
