"""One sheet for everything small and soft in the air: a haze, a ring on water, a fish from above, a moth's wing and a shaft of light."""
import math

from PIL import Image

from .common import clamp, save


def write():
    im = Image.new("RGBA", (64, 64), (255, 255, 255, 0))
    for y in range(32):
        for x in range(32):
            d = math.hypot(x - 15.5, y - 15.5) / 15.5
            im.putpixel((x, y), (255, 255, 255, int(255 * clamp(1 - d) ** 1.8)))
            # Soft at the sides and even along its length.
            im.putpixel((x, y + 32), (255, 255, 255, int(255 * math.sin(math.pi * (x + .5) / 32) ** 1.7)))
    for y in range(16):
        for x in range(16):
            d = math.hypot(x - 7.5, y - 7.5)
            im.putpixel((x + 32, y), (255, 255, 255, int(255 * clamp(1 - abs(d - 6.6) / 1.1))))
            im.putpixel((x + 48, y), (255, 255, 255, int(255 * clamp(1 - d / 7.5))))
    for x in range(16):
        w = (1.2, 2, 2.6, 3, 3.1, 3, 2.8, 2.5, 2.1, 1.7, 1.3, .9, .7, 1.2, 2, 2.6)[x]
        for y in range(8):
            if abs(y - 3.5) < w:
                im.putpixel((x + 32, y + 16), (9, 16, 15, 255))
    for y, row in enumerate(("22222000", "32333220", "32311332", "02331132", "02333332", "02322330", "00222200", "00000000")):
        for x, c in enumerate(row):
            if c != "0":
                im.putpixel((x + 48, y + 16), {"1": (70, 54, 38, 255), "2": (138, 118, 88, 255), "3": (194, 174, 134, 255)}[c])
            im.putpixel((x + 56, y + 16), (255, 255, 255, 255))
    save(im, "environment", "life.png")
