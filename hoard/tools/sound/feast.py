"""Lord Fenn's table. His hall is full of water, one breathes it, and only one of those who sit there makes any noise about it."""
import numpy as np
from synth import *
from book import sound
from air import bed, rms, two
from ground import bubble, splashing
from blows import knock

UNDER = dict(sec=1.3, bright=1500, dark=120, early=.02, seed=71)


def up(r, sec, rate, lo, hi):
    """A string of them, and each a little higher than the one below it."""
    return grains(r, sec, rate, lambda: bubble(r, r.uniform(lo, hi), r.uniform(.03, .08), .5) * r.uniform(.15, 1))


@sound('feast.breath', 5, -27, note='the one who has any, letting it go')
def breath(r, i):
    """Air out of a nose, slowly, by somebody who is trying to be quiet about it."""
    s = 1.1 + .15 * i
    b = up(r, s, lambda u: 26 * np.sin(np.pi * min(1, u * 1.15)) ** .7 + 2, 330, 760)
    return low(hall(mix((b, 0), (low(tilt(r, s, -4), 260) * np.hanning(n(s)), -9)), -12, **UNDER), 1900)


@sound('feast.gasp', 3, -19, note='and when it will not be held any longer')
def gasp(r, i):
    """All of it at once, out of a mouth, and then the next one in through the teeth."""
    b = up(r, .9, lambda u: 190 * (1 - u) ** 1.6 + 8, 210, 900)
    blurt = low(tilt(r, .45, -3), 420) * env((0, 0), (.02, 1), (.16, .6), (.45, 0))
    return low(hall(mix((b, 0), (blurt, -2)), -10, **UNDER), 2600)


@sound('feast.lid', 4, -27, kind='ambient', note='the eel, which has not been told')
def lid(r, i):
    """A silver cover that something under it is trying on."""
    parts = []
    at = 0.
    for k in range(5 + i % 3):
        parts.append((ring(.32, [1180, 2130, 3320, 4710], [.2, .14, .08, .05], [1, .6, .4, .2], r, .0006), -3 * r.uniform(0, 2), at))
        parts.append((knock(r, .5, 1800), -9, at))
        at += r.uniform(.07, .17)
    parts.append((up(r, 1., 9, 420, 900), -8, .1))
    return low(hall(mix(*parts), -9, **UNDER), 2400)


@sound('feast.turn', 1, -20, kind='ambient', note='seven heads, and no spoon is put down')
def turn(r, i):
    """Everybody at a table stops at the same time."""
    s = 2.6
    hum = sum(np.sin(2 * np.pi * f * t(s) + 2 * wander(r, s, 1.2)) * a for f, a in ((49, 1), (73.5, .6), (98.3, .5), (147.6, .2)))
    return low(hall(mix((hum * env((0, 0), (.5, 1), (1.3, .7), (s, 0)), 0), (ring(.9, [640, 1510, 2230], [.7, .4, .2], [1, .5, .3], r, .0008), -8)), -8, **UNDER), 1500)


@sound('feast.drain', 1, -11, 'near', note='forty feet of it, through a floor')
def drain(r, i):
    """First it lets go, under everything, and then it all passes one's ears on its way down; at the end it is heard in the pipes."""
    s = 5.2
    u = np.linspace(0, 1, n(s))

    def ear(a, b):
        body = sweep(tilt(a, b, -2.5), 240 + 3600 * np.clip((u - .12) / .4, 0, 1) ** 2 * (1 - u) ** .5, .7, 'low') * env((0, 0), (.35, .55), (1.5, 1), (2.6, .9), (4, .25), (s, 0))
        return body + .5 * splashing(a, b, 2.4) * env((0, .2), (1.4, 1), (3, .6), (s, 0))
    gulp = grains(r, s, lambda v: 1 + 13 * v ** 2, lambda: bubble(r, r.uniform(90, 260), r.uniform(.09, .2), .8) * r.uniform(.3, 1)) * env((0, 0), (2, .3), (3.8, 1), (s, 0))
    return mix((rms(two(ear, r, s)), 0), (two(lambda a, b: gulp, r, s), -3), (two(lambda a, b: low(tilt(a, b, -6), 90) * env((0, 0), (.3, 1), (2.6, .7), (s, 0)), r, s), -1))


@bed('feast', -33, 26.)
def _(r, s):
    """A room with a lake on its roof and the lake in it: one's own ears, a beam taking the weight, and now and then something that lets go and goes up."""
    def ear(a, b):
        return low(tilt(a, b, -6), 240) * (.6 + .4 * wander(a, b, .25)) + .2 * band(tilt(a, b, -3), 200, 620, 1) * wander(a, b, .3) ** 2
    some = np.stack([grains(r, s, .5, lambda: up(r, .7, 14, 260, 620)) for _ in (0, 1)], 1)
    groan = np.zeros((n(s), 2))
    for f in (58, 87, 131):
        groan += pan(whoosh(r, s, np.full(n(s), f), wander(r, s, .22) ** 2, .03), r.uniform(-.6, .6))
    return rms(two(ear, r, s)) + .3 * rms(low(some, 900)) + .45 * rms(groan)
