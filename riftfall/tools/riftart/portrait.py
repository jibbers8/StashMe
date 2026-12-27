"""Draws a model from sculpt.py as a flat picture, for its icon. A plain rasteriser: every face, nearest texel, one depth buffer."""
import numpy as np
from PIL import Image

from . import growth, sculpt


def moved(model, poses):
    """Where each part stands once poses, {name: (turn, slide, size)}, are laid over how it was built. Turns are radians."""
    out = []
    for p in model.parts:
        turn, slide, size = poses.get(p.name, ((0, 0, 0), (0, 0, 0), (1, 1, 1)))
        r = sculpt.rotation(np.add(p.rot, turn)) @ np.diag(np.array(size, float))
        t = np.array(p.at) + slide
        if p.parent is not None:
            pr, pt = out[p.parent.index]
            r, t = pr @ r, pr @ t + pt
        out.append((r, t))
    return out


def render(model, colour, light, place, view, scale, size, centre=None, dim=(), poses=None, over=1):
    """view turns the model, with y up and the front towards the viewer's left. dim names parts whose light is out. Returns an RGBA array and the depths."""
    w, h = size[0] * over, size[1] * over
    out, deep = np.zeros((h, w, 4)), np.full((h, w), -1e9)
    c, g = np.array(colour).astype(float), np.array(light).astype(float)
    at = moved(model, poses or {})
    quads, up = [], np.diag([-1., -1., 1.])
    for i, f in enumerate(model.faces):
        r, t = at[f.part.index]
        p = (f.p @ r.T + t - np.array([0, 24, 0])) @ up.T @ view.T
        n = view @ up @ r @ f.n
        quads.append((i, f, p, n / max(1e-9, np.linalg.norm(n))))
    allp = np.concatenate([q[2] for q in quads])
    lo, hi = allp.min(0), allp.max(0)
    if centre is None:
        centre = (lo + hi) / 2
    k = scale * over
    suns = [np.array([.2, 1, .7]), np.array([-.5, .8, .5])]
    for i, f, p, n in quads:
        shade = 1. if f.mat.flat else min(1, .45 + sum(.5 * max(0, n @ (s / np.linalg.norm(s))) for s in suns))
        x, y, z = w / 2. + (p[:, 0] - centre[0]) * k, h / 2. - (p[:, 1] - centre[1]) * k, p[:, 2]
        for tri in ((0, 1, 2), (0, 2, 3)):
            ax, ay, bx, by, cx, cy = x[tri[0]], y[tri[0]], x[tri[1]], y[tri[1]], x[tri[2]], y[tri[2]]
            d = (bx - ax) * (cy - ay) - (cx - ax) * (by - ay)
            if abs(d) < 1e-6:
                continue
            x0, x1 = int(max(0, np.floor(min(ax, bx, cx)))), int(min(w, np.ceil(max(ax, bx, cx)) + 1))
            y0, y1 = int(max(0, np.floor(min(ay, by, cy)))), int(min(h, np.ceil(max(ay, by, cy)) + 1))
            if x0 >= x1 or y0 >= y1:
                continue
            xx, yy = np.meshgrid(np.arange(x0, x1) + .5, np.arange(y0, y1) + .5)
            u = ((xx - ax) * (cy - ay) - (cx - ax) * (yy - ay)) / d
            v = ((bx - ax) * (yy - ay) - (xx - ax) * (by - ay)) / d
            zz = z[tri[0]] + u * (z[tri[1]] - z[tri[0]]) + v * (z[tri[2]] - z[tri[0]])
            q = f.q[tri[0]] + u[..., None] * (f.q[tri[1]] - f.q[tri[0]]) + v[..., None] * (f.q[tri[2]] - f.q[tri[0]])
            tx = place[i][0] + np.clip((q[..., 0] * growth.FINE).astype(int), 0, f.w - 1)
            ty = place[i][1] + np.clip((q[..., 1] * growth.FINE).astype(int), 0, f.h - 1)
            px, gl = c[ty, tx], g[ty, tx]
            on = (u >= -1e-6) & (v >= -1e-6) & (u + v <= 1 + 1e-6) & (px[..., 3] > 127) & (zz > deep[y0:y1, x0:x1])
            col = px[..., :3] * shade
            if not f.part.name.startswith(tuple(dim) or ("\0",)):
                col = np.where(gl[..., 3:] > 127, gl[..., :3], col)
            out[y0:y1, x0:x1][on] = np.concatenate([col, np.full(col.shape[:2] + (1,), 255.)], -1)[on]
            deep[y0:y1, x0:x1][on] = zz[on]
    return out, deep


def image(a):
    return Image.fromarray(np.clip(a, 0, 255).astype(np.uint8), "RGBA")
