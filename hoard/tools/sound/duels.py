"""Two things Captain Sorrel does with what is to hand: two fingers in his mouth, and the floor."""
import numpy as np
from synth import *
from book import sound
from blows import knock, crunch

YARD = dict(sec=1.1, bright=3800, dark=260, early=.05, seed=44)


@sound('whistle', 2, -12, kind='hostile', note='his friends on the roofs hear it, and so does everybody else')
def whistle(r, i):
    """Two fingers in the mouth, short and then long, and up at the end: by somebody who has called sixty others with it. Loud, a little flat, and with more breath in it than tune."""
    s = 1.15
    f = curve(s, (0, 1750), (.05, 2380), (.17, 2420), (.24, 1900), (.30, 1880), (.40, 2560 + 60 * i), (.78, 2480), (1.02, 3050), (s, 2900))
    a = env((0, 0), (.025, .9), (.17, .8), (.21, .05), (.28, .06), (.33, 1), (.8, .85), (1, 1), (1.07, .0), (s, 0))
    x = np.cumsum(f * (1 + .006 * np.sin(2 * np.pi * 27 * t(s)) + .008 * (wander(r, s, 40) - .5))) / SR
    y = np.sin(2 * np.pi * x) + .16 * np.sin(4 * np.pi * x) + .07 * np.sin(6 * np.pi * x)
    air = band(white(r, s), 1700, 5200, 1) * .22
    return hall((y * (.85 + .15 * wander(r, s, 70)) + air) * a, -9, **YARD)


@sound('sand', 3, -14, kind='hostile', note='a boot through the floor, and what was on it landing')
def sand(r, i):
    """The side of a boot goes through grit, and then a handful of it comes down on wool, on leather, on a blade."""
    kick = crunch(r, .2, 700, 5200, 60)
    throw = whoosh(r, .34, curve(.34, (0, 900), (.12, 2600), (.34, 1500)), env((0, 0), (.08, 1), (.34, 0)), .9)
    rain = grains(r, .75, lambda u: 340 * (1 - u) ** 2.2, lambda: tick(r, r.uniform(1800, 7200), 2.2) * r.uniform(.2, 1))
    return hall(mix((kick, 2), (knock(r, .7, 900), -6, .01), (throw, -7, .05), (rain, -6, .16)), -16, **YARD)
