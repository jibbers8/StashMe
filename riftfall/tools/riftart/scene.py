"""Everything that is not a block, an item or a boss: the soft light sprite and the sky over the pit."""
import math
import random

from PIL import Image

from .common import clamp, fractal, mix, rgb, save, smooth


def glow():
    im = Image.new("RGBA", (64, 64))
    for y in range(64):
        for x in range(64):
            t = clamp(1 - math.hypot(x - 31.5, y - 31.5) / 31.0)
            im.putpixel((x, y), (255, 255, 255, int(round(255 * smooth(t) * (.35 + .65 * t)))))
    return im


def sky():
    """Looking up the shaft: wet dark with the faintest drift in it, and a few stars that do not match."""
    size = 128
    drift, grain = fractal("sky", size, (64, 32, 16), (4, 2, 1)), fractal("sky-g", size, (32, 8), (2, 1))
    steps = [mix("#040707", "#0c1719", i / 4.0) for i in range(5)]
    im = Image.new("RGB", (size, size))
    for y in range(size):
        for x in range(size):
            v = clamp((drift(x, y) - .34) * 2.4) + (grain(x, y) - .5) * .18
            # A sparse checker between steps keeps the bands from showing as contour lines.
            v += .06 * ((x + y) % 2)
            im.putpixel((x, y), steps[int(clamp(v, 0, .999) * 5)])
    r = random.Random("riftfall-stars")
    # Uneven on purpose: most of them crowd one side, as if something blocks the rest.
    for i in range(26):
        x, y = int(r.gauss(44, 26)) % size, int(r.gauss(70, 30)) % size
        im.putpixel((x, y), rgb(r.choice(["#24383a", "#2f4a4b", "#2f4a4b", "#4d6d6c"])))
    for x, y, c in ((37, 58, "#a9c4c1"), (61, 91, "#7f9f9d"), (22, 84, "#6d8b8a"), (98, 21, "#7f9f9d"), (49, 40, "#dfeae4")):
        im.putpixel((x, y), rgb(c))
    for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
        im.putpixel((49 + dx, 40 + dy), rgb("#2f4a4b"))
    return im


def write():
    save(glow(), "entity", "glow.png")
    save(sky(), "environment", "rift_sky.png")
