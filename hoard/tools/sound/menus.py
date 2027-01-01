"""Paper, wax, coin and plucked wire. Everything with a note is in D, as the music is, so that a click never argues with it."""
import numpy as np
from synth import *
from book import sound
from blows import knock, crunch, OUT, HALL
from ground import creak, bubble


def ui(name, takes=1, level=-26):
    def put(f):
        sound('ui.' + name, takes, level, 'near', 'master', ceil=-2, note=f.__doc__)(f)
        return f
    return put


def paper(r, s, lo=1800, hi=8500):
    """A sheet moved: thousands of tiny creases."""
    e = np.sin(np.pi * np.linspace(0, 1, n(s)) ** .7)
    return mix((grains(r, s, 900, lambda: high(white(r, .003), r.uniform(lo, hi * .7), 1) * decay(.003, .002, .0001) * r.uniform(.02, 1) ** 2.5, lambda u: np.sin(np.pi * u ** .7)), 0), (band(white(r, s), lo, hi, 1) * e * wander(r, s, 45), -13))


@ui('hover', 3, -39)
def hover(r, i):
    """A fingertip on vellum, hardly there."""
    return pan(mix((tick(r, 2300, 5), 0), (band(white(r, .02), 2500, 7000, 1) * np.hanning(n(.02)), -10)), 0)


@ui('click', 3, -29)
def click(r, i):
    """A wooden peg pushed home."""
    f = [680, 700, 665][i]
    return hall(pan(mix((ring(.06, [f, f * 2.4, f * 4.1], [.035, .018, .009], [1, .5, .3], r, .0004), 0), (knock(r, .8, 3200), -6), (thump(190, 110, .04), -4)), 0), -20, sec=.35, seed=4)


@ui('open', 2, -26)
def open_(r, i):
    """A strap, a cover laid back."""
    return hall(pan(mix((paper(r, .22), -2), (thump(130, 80, .1), 0, .16), (tick(r, 1500, 7), -6), (band(white(r, .12), 400, 1800, 1) * np.hanning(n(.12)), -6, .02)), np.linspace(-.3, .3, 1)[0]), -18, sec=.5, seed=4)


@ui('close', 2, -26)
def close(r, i):
    """The cover shut again: softer paper, a firmer thud."""
    return hall(pan(mix((paper(r, .11), -6), (thump(150, 68, .13, .015), -4, .08), (knock(r, 1.8, 1100), 5, .08)), 0), -18, sec=.5, seed=4)


def coin(r, f, sec=.5):
    """A small silver coin. Discs divide at 1, 1.73, 2.33, 3.91, 4.11, 6.30."""
    m = np.array([1, 1.73, 2.33, 3.91, 4.11]) * f
    return ring(sec, m, np.array([.42, .3, .26, .13, .11]), [1, .55, .5, .3, .2], r, .00008, .0012)


@ui('coin', 5, -25)
def coins(r, i):
    """Three or four silver pieces landing in a palm, each struck high: A, D, F sharp, A. They sit with the music whatever it is playing."""
    p = [[1760, 2349.3, 2960], [1760, 2960, 2349.3], [2349.3, 1760, 3520], [1760, 2349.3, 2960, 3520], [2960, 2349.3, 1760]][i]
    y, at = [], 0
    for k, f in enumerate(p):
        y += [(pan(coin(r, f * r.uniform(.995, 1.005) * 1.0), r.uniform(-.35, .35)), -2 * k, at), (pan(tick(r, 6500, 2), 0), -10 - 2 * k, at)]
        at += r.uniform(.038, .075)
    return hall(mix(*y), -15, sec=.7, bright=8000, seed=4)


@sound('coin.spill', 2, -19)
def spill(r, i):
    """A purse gone over: forty pieces, bouncing, quicker and quicker, one rolling away."""
    y = []
    for _ in range(26):
        f, at, gap, g = r.choice([1760, 1975, 2349.3, 2640, 2960, 3520]) * r.uniform(.99, 1.01), r.uniform(0, .28), r.uniform(.07, .13), 0
        for b in range(5):
            y.append((coin(r, f, .22) * r.uniform(.4, 1), g, at))
            at += gap
            gap *= .62
            g -= 3.5
    s = 1.0
    u = np.linspace(0, 1, n(s))
    roll = ring(.1, [2349, 4070, 5480], [.06, .04, .03], [1, .6, .5], r, .0001)
    hits = np.diff(np.floor(np.cumsum(9 + 38 * u ** 2.2) / SR), prepend=0) > 0
    y.append((np.convolve(hits * (1 - u * .5), roll)[:n(s)], -7, .5))
    return hall(mix(*y), -16, sec=.6, bright=7000, seed=4)


@ui('take', 3, -24)
def take(r, i):
    """Something into the bag: cloth, a pat, and a small rising pair."""
    y = [(pan(band(white(r, .12), 500, 3200, 1) * np.hanning(n(.12)), 0), -5), (pan(thump(150, 85, .09), 0), 0, .06)]
    for f, at in ((880, .07), (1174.7, .13)):
        y.append((pan(ring(.6, [f, f * 2, f * 3], [.45, .25, .1], [1, .25, .1], r, .0008), .15), -8, at))
    return hall(mix(*y), -15, sec=.8, seed=4)


@ui('equip', 3, -21)
def equip(r, i):
    """A buckle, leather drawn tight, a short clean draw of steel."""
    s = .24
    f = np.linspace(2600, 4300, n(s))
    sl = whoosh(r, s, f, env((0, 0), (.03, .6), (.2, 1), (s, 0)), .12)
    return hall(mix((pan(mix((tick(r, 2600, 11), 0), (tick(r, 3500, 8), -3, .03), (creak(r, .12, 420, 70, 120), -10, .03)), -.15), 0), (pan(sl, np.linspace(-.3, .3, n(s))), -5, .12), (pan(ring(.8, bar(40, (7, 18), r), .5, .5, r, .0002, .001), .25), -12, .32), (pan(thump(160, 80, .1), 0), -1, .05)), -14, sec=1., seed=9)


@ui('page', 4, -26)
def page(r, i):
    """One leaf of a big book turned over and let fall."""
    s = r.uniform(.26, .34)
    return hall(mix((pan(paper(r, s, 1400, 7500), np.linspace(.5, -.5, n(s))), 0), (pan(band(white(r, .07), 300, 1600, 1) * decay(.07, .05, .004), -.4), 0, s * .85)), -20, sec=.4, seed=4)


def wire(r, notes, gain=-4, long=1.7):
    """Thin wire strings, plucked: whole overtones, the high ones gone first."""
    h = np.arange(1, 9)
    y = []
    for k, (f, at) in enumerate(notes):
        y.append((pan(ring(long, f * h * np.sqrt(1 + .0004 * h ** 2), long * .75 / h ** .9, np.abs(np.sin(h * np.pi * .19)) / h ** 1.1, r, .0009, .0005), -.4 + .8 * k / max(1, len(notes) - 1)), gain, at))
    return y


@ui('quest', 1, -19)
def quest(r, i):
    """Somebody wants something: a pen stroke, and the theme's first four notes left hanging."""
    return hall(mix((pan(paper(r, .16), 0), -8), *wire(r, ((440, .08), (587.3, .24), (523.3, .52), (440, .66))), (pan(thump(110, 73.4, .5, .04), 0), -4, .08)), -9, sec=2., seed=9)


@ui('quest.done', 1, -16)
def done(r, i):
    """And has got it: the same notes, and this time the way home, in the major."""
    y = wire(r, ((440, 0), (587.3, .13), (740, .26), (880, .39), (1174.7, .56)), -4, 2.1) + wire(r, ((293.7, .56), (440, .56), (740, .56)), -9, 2.)
    return hall(mix(*y, (pan(thump(120, 73.4, .6, .04), 0), 0, .56), (pan(coin(r, 2349.3), .3), -16, .56)), -9, sec=2.4, seed=9)


@ui('deny', 2, -26)
def deny(r, i):
    """A bolt that does not draw: twice, low, not unkind."""
    k = lambda: mix((ring(.08, [210, 390, 640], [.05, .03, .02], [1, .6, .3], r, .001), 0), (knock(r, 1.4, 1100), -6))
    return hall(pan(mix((k(), 0), (k(), -2, .095)), 0), -20, sec=.4, seed=4)


@ui('buy', 2, -20)
def buy(r, i):
    """Coins counted down on a counter, one, two, and a hand laid flat over them."""
    y = [(pan(coin(r, f), p), 0, at) for f, p, at in ((1760, -.2, 0), (2349.3, .1, .1), (2960, .2, .19), (2349.3, 0, .24))]
    y += [(pan(mix((ring(.07, [240, 420], [.05, .03], [1, .5], r, .0007), 0), (knock(r, 1, 1500), -8)), 0), -4 - k, at) for k, at in enumerate((0, .1, .19, .24))]
    return hall(mix(*y, (pan(thump(140, 80, .1), 0), 0, .36), (pan(band(white(r, .06), 400, 2000, 1) * decay(.06, .05, .003), 0), -4, .36)), -16, sec=.6, seed=4)


@ui('verdict.hold', 1, -30)
def weighing(r, i):
    """A fuse, and under it one low string drawn so slowly that it is hardly a note. As long as the holding lasts, and quieter than one's own breath."""
    s = 1.55
    u = np.linspace(0, 1, n(s))
    x = t(s)
    fuse = mix((band(white(r, s), 2200, 7500, 1) * (.25 + .75 * u ** 1.5) * wander(r, s, 30, .5, 1), -12), (grains(r, s, lambda k: 30 + 90 * k, lambda: tick(r, r.uniform(1800, 5200), 2)), -8))
    f = 146.8 * (1 + .002 * np.sin(2 * np.pi * 4.1 * x))
    bow = sum(np.sin(2 * np.pi * np.cumsum(f * k) / SR + k) / k ** .55 * (1 if k < 9 else .5) for k in range(1, 14)) * (.15 + .85 * u ** 2)
    return hall(mix((pan(fade(fuse, .05, .03), .1), -4), (pan(fade(low(bow, 1500, 1), .2, .03), 0), 0)), -14, sec=1.2, seed=9)


@ui('verdict', 1, -17)
def verdict(r, i):
    """Said. A seal pressed into wax on a heavy table, and the room taking it in: nothing that rings, and nothing to be proud of."""
    table = mix((thump(120, 52, .5, .03, 2.), 2), (knock(r, 2.2, 1100), 9), (ring(.3, [246, 391, 688], [.2, .12, .06], [1, .5, .25], r, .001), 1))
    wax = band(white(r, .16), 250, 1500, 1) * env((0, 0), (.05, 1), (.16, 0))
    strings = sum(ring(2.6, np.arange(1, 7) * f0, 2.2 / np.arange(1, 7) ** .6, 1 / np.arange(1, 7) ** .8, r, .0018, .0006) * g for f0, g in ((73.4, .6), (146.8, 1), (220, .8)))
    return hall(mix((pan(wax, 0), -7), (pan(table, 0), 0, .09), (pan(strings, 0), -5, .1)), -10, sec=2.6, dark=180, seed=9)
