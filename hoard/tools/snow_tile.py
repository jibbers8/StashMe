# The snow: blown into low ridges, and not so white that the sun on it leaves nothing. What lies on the edges of other tiles goes the same way.
# Run once on the tiles as they were: python3 tools/snow_tile.py src/main/resources/assets/hoard/tiles
import sys
import numpy as np
from PIL import Image

TONES = [(150, 165, 202), (171, 186, 219), (190, 203, 230), (205, 216, 237), (219, 228, 244)]


def noise(r, n, fx, fy):
    """Waves that close on themselves: n x n, about fx and fy of them each way."""
    y, x = np.mgrid[0:n, 0:n] / n * 2 * np.pi
    a = np.zeros((n, n))
    for _ in range(9):
        kx, ky = int(round(r.normal(0, fx))), int(round(r.normal(0, fy)))
        a += np.cos(kx * x + ky * y + r.uniform(0, 6.28)) / (1 + .25 * (abs(kx) + abs(ky)))
    return a / a.std()


def snow(n=32, seed=11):
    r = np.random.RandomState(seed)
    y, x = np.mgrid[0:n, 0:n] / n * 2 * np.pi
    bend, broad, fine = noise(r, n, 1.3, 1.3), noise(r, n, 2, 2), noise(r, n, 2, 7)
    # Ridges across the wind, steep on the lee side, and here and there one that has run out.
    phase = (4 * y + x + .6 * bend) % (2 * np.pi) / (2 * np.pi)
    ridge = np.where(phase < .78, phase / .78, 1 - (phase - .78) / .22 * 1.3)
    v = (ridge - .5) * (.55 + .5 * np.tanh(broad * .8 + .3)) + .15 * fine + .09 * broad
    level = np.digitize(v, [-.72, -.36, .02, .4])
    return np.array(TONES, np.uint8)[level]


def calm(a):
    """Snow on the edge of something else: only what is nearly white and not warm."""
    f = a.astype(float)
    it = (f[..., :3].min(-1) > 185) & (f[..., 2] >= f[..., 0])
    f[it, :3] *= (.885, .91, .955)
    return f.round().astype(np.uint8)


if __name__ == '__main__':
    d = sys.argv[1] + '/'
    Image.fromarray(snow()).save(d + 'snow.png')
    for n in ('snowy_side', 'snowrock_side', 'snow_grass', 'snow_grass_1', 'snow_grass_2', 'leaf_pine_snow'):
        Image.fromarray(calm(np.asarray(Image.open(d + n + '.png').convert('RGBA')))).save(d + n + '.png')
