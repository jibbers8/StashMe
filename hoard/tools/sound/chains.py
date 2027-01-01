"""What one hears of a chain with a dragon on the other end of it, and of a hammer that goes round on one."""
import numpy as np
from synth import *
from book import sound
from blows import knock

HALL = dict(sec=2.2, bright=2600, dark=220, early=.03, seed=41)


def link(r, size=1., hard=1.):
    """Two links as thick as a wrist, one against the other: not a ring so much as a short word in iron."""
    f = np.array([1, 1.47, 2.09, 2.83, 3.91, 5.2]) * r.uniform(330, 470) / size
    return mix((ring(.34 * size, f, np.array([.24, .2, .15, .1, .07, .05]) * size, [.7, 1, .8, .7, .5, .35], r, .0003, .004), 0), (knock(r, 1.6 * size, 1900 / size), 1 + 3 * hard))


def run(r, s, rate, size=1., up=None):
    """A length of it let go, or taken up: one link after another and never two alike."""
    return grains(r, s, rate, lambda: link(r, size * r.uniform(.8, 1.25), r.uniform(0, 1)) * r.uniform(.15, 1) ** 1.6, up or (lambda u: 1.))


@sound('chain.rattle', 3, -14, 'world', 'hostile')
def _(r, i):
    """A length of chain runs out over stone: quick, quicker, and a few links after."""
    s = 1.05
    x = run(r, s, lambda u: 16 + 40 * np.sin(np.pi * min(1, u * 1.25)) ** 1.5, 1, lambda u: .3 + .7 * np.sin(np.pi * u ** .7))
    drag = band(tilt(r, s, -3), 180, 900) * curve(s, (0, 0), (.3, 1), (.8, .5), (1, 0))
    return hall(mix((x, 0), (drag, -13)), -14, **HALL)


@sound('chain.taut', 3, -10, 'world', 'hostile')
def _(r, i):
    """All the slack gone out of it at once: a run of links that ends in one blow, and then the whole length hums."""
    a = .2
    lead = run(r, a, lambda u: 30 + 60 * u, 1, lambda u: u ** 1.4)
    j = (1, 1.06, .95)[i]
    blow = mix((knock(r, 4, 800), 5), (thump(120, 41, .4, .03, 2.2), 4), (link(r, 2.2, 1), 3), (link(r, 1.3, 1), 0, .012))
    hum = ring(1.7, np.array([1, 2.02, 3.05, 4.13, 5.3]) * 92 * j, [1.3, .9, .6, .4, .3], [1, .7, .5, .35, .2], r, .002, .003)
    after = run(r, .7, lambda u: 14 * (1 - u), .9, lambda u: 1 - u)
    return hall(struck(mix((lead, -7), (blow, 0, a), (hum, -7, a), (after, -12, a + .16)), 5, .05, a), -12, **HALL)


@sound('chain.snap', 2, -8, 'world', 'hostile')
def _(r, i):
    """A link that has held for eleven years does not any more: it groans, it goes like a gun, and both ends come down."""
    g = .5
    groan = sweep(tilt(r, g, -2.5), 300 * 2.4 ** np.linspace(0, 1, n(g)) ** 2, 9, 'band') * curve(g, (0, 0), (.8, 1), (1, .7))
    shot = mix((knock(r, 3, 2600), 8), (knock(r, 6, 700), 6), (thump(210, 36, .7, .05, 2.8), 6), (ring(1.5, np.array([1, 1.51, 2.4, 3.3, 4.9]) * 610, [1, .8, .5, .3, .2], [.7, 1, .6, .4, .3], r, .0002, .002), 0))
    fall = run(r, 1.1, lambda u: 44 * (1 - u) ** 1.3 + 3, 1.25, lambda u: (1 - u) ** .6)
    down = mix((thump(100, 44, .3, .03, 2), 0), (link(r, 2, 1), 0))
    return hall(struck(mix((groan, -7), (shot, 0, g), (fall, -5, g + .22), (down, -5, g + .55)), 6, .06, g), -11, **HALL)


@sound('chain.drag', 3, -20, 'world', 'hostile')
def _(r, i):
    """Something heavy goes a step further, and what is made fast to it goes after."""
    s = .8
    return hall(mix((run(r, s, lambda u: 11 + 12 * np.sin(np.pi * u), 1.15, lambda u: np.sin(np.pi * u) ** .7), 0), (band(tilt(r, s, -3), 120, 700) * curve(s, (0, 0), (.3, 1), (1, 0)), -9)), -13, **HALL)


@sound('chain.round', 3, -12, 'world', 'hostile')
def _(r, i):
    """Two hundredweight of bone goes by on the end of ten yards of chain. It is below the ribs that one hears it."""
    s = .62
    u = np.linspace(0, 1, n(s))
    f = 170 * (1 + 1.5 * np.exp(-((u - .46) / .17) ** 2)) * (1.1 - .45 * u)
    w = whoosh(r, s, f, np.exp(-((u - .48) / .2) ** 2), .5, .5)
    low_ = np.sin(2 * np.pi * np.cumsum(58 - 16 * u) / SR) * np.exp(-((u - .5) / .16) ** 2)
    return hall(mix((w, 3), (low_, -4), (run(r, s, 20, .8, lambda v: np.sin(np.pi * v)), -15)), -16, **HALL)
