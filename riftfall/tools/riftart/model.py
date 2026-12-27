"""Builds Minecraft 1.8.9 block models: axis-aligned boxes, one rotation each, every uv written out."""

T8 = 0.41421356  # half the side of an octagon whose inner radius is 1
SIDES = ("north", "south", "west", "east")


def r3(v):
    v = round(v, 3)
    return int(v) if v == int(v) else v


class Model:
    def __init__(self, particle, **textures):
        """textures: short name -> file under textures/blocks. ao is off for everything that is not a plain cube."""
        self.tex = {k: "riftfall:blocks/" + v for k, v in textures.items()}
        self.tex["particle"] = "riftfall:blocks/" + particle
        self.elements = []

    def box(self, a, b, tex, rot=None, uv=None, only=None, shade=True):
        """tex: one name, or a dict of face -> name (None skips; "*" is the default; "side" covers the four sides).
        uv: dict face -> [u0, v0, u1, v1]; faces left out get the vanilla position-based uv, kept inside 0..16."""
        a, b = [float(v) for v in a], [float(v) for v in b]
        assert all(p <= q for p, q in zip(a, b)) and sum(p == q for p, q in zip(a, b)) < 2, (a, b)
        assert min(a) >= -16 and max(b) <= 32, "outside the 1.8 limit: %s %s" % (a, b)
        faces = {}
        for f in ("down", "up") + SIDES:
            if only and f not in only:
                continue
            t = tex if isinstance(tex, str) else tex.get(f, tex.get("side" if f in SIDES else "cap", tex.get("*")))
            if t is None:
                continue
            q = (uv or {}).get(f) or self.fit(*self.vanilla(f, a, b))
            assert all(-.001 <= v <= 16.001 for v in q), (f, q)
            faces[f] = {"uv": [r3(v) for v in q], "texture": "#" + t}
        e = {"from": [r3(v) for v in a], "to": [r3(v) for v in b]}
        if rot:
            axis, angle, origin = rot
            assert angle in (-45, -22.5, 22.5, 45)
            e["rotation"] = {"origin": [r3(v) for v in origin], "axis": axis, "angle": angle}
        if not shade:
            e["shade"] = False
        e["faces"] = faces
        self.elements.append(e)
        return self

    @staticmethod
    def vanilla(f, a, b):
        (x0, y0, z0), (x1, y1, z1) = a, b
        return {"down": (x0, 16 - z1, x1, 16 - z0), "up": (x0, z0, x1, z1), "north": (16 - x1, 16 - y1, 16 - x0, 16 - y0),
                "south": (x0, 16 - y1, x1, 16 - y0), "west": (z0, 16 - y1, z1, 16 - y0), "east": (16 - z1, 16 - y1, 16 - z0, 16 - y0)}[f]

    @staticmethod
    def fit(u0, v0, u1, v1):
        """Slides a uv window back inside the tile; windows larger than the tile use all of it."""
        def f(p, q):
            if q - p >= 16:
                return 0, 16
            if p < 0:
                return 0, q - p
            if q > 16:
                return 16 - (q - p), 16
            return p, q
        (u0, u1), (v0, v1) = f(u0, u1), f(v0, v1)
        return u0, v0, u1, v1

    def octagon(self, y0, y1, r, side, v, cap=None, floor=None, cx=8, cz=8, capr=8.0, front=None, full=False):
        """A solid eight-sided drum: four crossed boxes, each showing only its two outer faces.
        v: (top, bottom) rows of the side texture. Caps are nudged apart so they never fight for the same depth."""
        t = r * T8
        half = 8.0 if full else min(8.0, t)
        for i in range(4):
            along_x = i % 2 == 0
            a = (cx - r, y0 + i * .01, cz - t) if along_x else (cx - t, y0 + i * .01, cz - r)
            b = (cx + r, y1 - i * .01, cz + t) if along_x else (cx + t, y1 - i * .01, cz + r)
            sides = ("west", "east") if along_x else ("north", "south")
            tex, uv = {}, {}
            for j, f in enumerate(sides):
                shift = ((i * 2 + j) * 3 % 7 - 3) / 3.0 * (8 - half)
                tex[f] = side
                uv[f] = (8 - half + shift, v[0], 8 + half + shift, v[1])
                if front and i == 1:
                    tex[f], uv[f] = front, (8 - half, v[0], 8 + half, v[1])
            for f, name in (("up", cap), ("down", floor)):
                if name:
                    k = 8.0 / r if capr is None else 8.0 / capr
                    tex[f] = name
                    uv[f] = ((8 - r * k, 8 - t * k, 8 + r * k, 8 + t * k) if along_x else (8 - t * k, 8 - r * k, 8 + t * k, 8 + r * k))
            self.box(a, b, tex, ("y", 45, (cx, 8, cz)) if i > 1 else None, uv, only=tuple(tex))
        return self

    def tube(self, y0, y1, r, wall, outer, inner, v, vi=None, top=None, bottom=None, cx=8, cz=8):
        """An eight-sided wall, open at both ends: eight slabs with an outside and an inside face."""
        t, ti = r * T8, (r - wall) * T8
        half, hin = min(8.0, t), min(8.0, ti)
        vi = vi or v
        for i in range(8):
            d = i % 4
            lo, hi = r - wall, r
            y = i // 4 * .01
            if d == 0:
                a, b, out, inn = (cx - t, y0 + y, cz - hi), (cx + t, y1 - y, cz - lo), "north", "south"
            elif d == 1:
                a, b, out, inn = (cx - t, y0 + y, cz + lo), (cx + t, y1 - y, cz + hi), "south", "north"
            elif d == 2:
                a, b, out, inn = (cx - hi, y0 + y, cz - t), (cx - lo, y1 - y, cz + t), "west", "east"
            else:
                a, b, out, inn = (cx + lo, y0 + y, cz - t), (cx + hi, y1 - y, cz + t), "east", "west"
            shift = (i * 3 % 7 - 3) / 3.0 * (8 - half)
            tex = {out: outer, inn: inner}
            uv = {out: (8 - half + shift, v[0], 8 + half + shift, v[1]), inn: (8 - half, vi[0], 8 + half, vi[1])}
            for f, name in (("up", top), ("down", bottom)):
                if name:
                    tex[f] = name
                    uv[f] = (0, 0, 2 * half, min(16, wall)) if d < 2 else (0, 0, min(16, wall), 2 * half)
            self.box(a, b, {k: n for k, n in tex.items() if n}, ("y", 45, (cx, 8, cz)) if i > 3 else None, uv,
                     only=tuple(k for k, n in tex.items() if n))
        return self

    def json(self, cube=False):
        used = {f["texture"][1:] for e in self.elements for f in e["faces"].values()}
        assert used <= set(self.tex), used - set(self.tex)
        return {"ambientocclusion": cube, "textures": {k: v for k, v in sorted(self.tex.items()) if k in used or k == "particle"},
                "elements": self.elements}
