"""The night they come up the causeway: a horn a mile off, something heavy against the gate, ladders, and the bars going up with half a hundredweight of chain. No drum and nothing that rings; what one hears is wood, iron and how far away it still is."""
import numpy as np
from synth import *
from book import sound
from blows import OUT, knock, crunch
from ground import creak

FAR = dict(sec=3.4, bright=1500, dark=180, early=.09, seed=41)
COURT = dict(sec=1.9, bright=2600, dark=170, early=.03, seed=42)


def blown(r, s, f, swell, breath=.05):
    """A long horn of somebody's metal: dull when it is soft, brazen where it is pushed, and never quite steady."""
    x = np.cumsum(f * (1 + .0035 * np.sin(2 * np.pi * 4.6 * t(s)) * np.linspace(0, 1, n(s)) + .002 * (wander(r, s, 9) - .5))) / SR
    y = sum(np.sin(2 * np.pi * k * x + .3 * k) * swell ** (1 + .28 * k) / k ** .55 for k in range(1, 18))
    return y * .3 + band(white(r, s), 300, 1600, 1) * swell * breath


def links(r, sec, rate, big=1.):
    """Chain over a stone edge: every link knocks, no two alike."""
    def one():
        f = r.uniform(420, 980) / big
        return mix((ring(.09, [f, f * 1.73, f * 2.9, f * 4.3], [.035, .03, .02, .012], [1, .9, .6, .3], r, .0004), 0), (knock(r, .6, 1900), -5)) * r.uniform(.3, 1)
    return grains(r, sec, rate, one)


@sound('siege.horn', 2, -15, kind='hostile', note='far off and heard everywhere')
def horn(r, i):
    """Theirs. Up a fourth too slowly and held, and a second one under it that is not together with the first. From the far side of the water."""
    s = 4.6
    def one(f0, late):
        f = curve(s, (0, f0 * .985), (.25, f0), (1.5, f0), (1.72, f0 * 4 / 3), (3.9, f0 * 4 / 3), (s, f0 * 1.3))
        return blown(r, s, f, env((0, 0), (.22, .7), (1.4, .62), (1.7, .5), (2.3, 1), (3.5, .85), (s, 0)))
    y = mix((one(146.8, 0), 0), (one(110 * [1, 1.003][i], 1), -3, .31 + .1 * i))
    return hall(low(y, 2100, 1), -3, **FAR)


@sound('siege.ram', 3, -11, kind='hostile', note='against the gate, once a stride')
def ram(r, i):
    """An oak with an iron nose against two doors and a beam: the blow, the doors jumping in their hinges, dust."""
    y = mix((thump(150, 46, .6, .03, 2.6), 1), (knock(r, 3.2, 900), 10), (crunch(r, .22, 500, 2600, 26), -1, .012) if i else (knock(r, 2., 1500), 0, .008),
            (ring(.5, [88, 143, 219, 341, 530], [.34, .24, .16, .1, .06], [.6, .9, 1, .9, .7], r, .0012), 6),
            (links(r, .3, 60, 1.2) * np.linspace(1, 0, n(.3)), -3, .05), (creak(r, .5, r.uniform(150, 190), 18, 36), 1, .2),
            (grains(r, .9, lambda u: 60 * (1 - u) ** 2, lambda: tick(r, r.uniform(500, 2600), 3)), -12, .1))
    return hall(y, -10, **COURT)


@sound('siege.bars', 2, -14, kind='hostile', note='the gate\'s bars going up or coming down')
def bars(r, i):
    """A grating as heavy as a house on two chains: the catch let go, the winch taking it up tooth by tooth, and iron home in its stone."""
    s = 2.7
    tooth = lambda: mix((knock(r, 1.2, 1300), 0), (ring(.12, [310, 520, 845, 1290], [.05, .04, .03, .02], [1, .8, .6, .4], r, .0006), 2)) * r.uniform(.7, 1)
    y = [(knock(r, 1.6, 900), 3), (links(r, s, 34, 1.1), -1, .1), (creak(r, s - .2, 118, 12, 30), 3, .15), (band(tilt(r, s, -3), 70, 420, 1) * wander(r, s, 11, .35, 1), 3, .1)]
    for k in range(9):
        y.append((tooth(), 3, .2 + k * .285 + r.uniform(-.02, .02)))
    y += [(thump(105, 46, .5, .03, 2.4), 3, s + .1), (ring(.9, [96, 167, 262, 433, 707], [.5, .4, .28, .16, .09], [1, .8, .7, .5, .35], r, .001), 5, s + .1), (knock(r, 2.4, 800), 6, s + .1)]
    return hall(mix(*y), -11, **COURT)


@sound('siege.ladder', 3, -15, kind='hostile', note='a ladder laid against the wall')
def ladder(r, i):
    """Two green poles and twenty rungs come over against the parapet, bounce once, and take a weight."""
    def clap(k):
        return mix((knock(r, 2.2, 1000), 3), (thump(170, 78, .2, .02, 1.8), 0), (ring(.3, [182, 297, 463, 741], [.14, .1, .07, .04], [1, .9, .6, .4], r, .0008), 3)) * k
    y = mix((whoosh(r, .45, curve(.45, (0, 260), (1, 700)), np.linspace(0, 1, n(.45)) ** 2, .5), -13), (clap(1), 0, .42), (clap(.45), 0, .60), (clap(.2), 0, .70), (creak(r, .55, r.uniform(210, 260), 20, 44), 2, .86), (grains(r, .5, 22, lambda: tick(r, r.uniform(900, 2400), 4)), -12, .5))
    return hall(y, -11, **COURT)
