#!/usr/bin/env python3
"""Synthesises the Groundskeeper. Nothing is recorded.

Usage: python3 make_keeper_voices.py src/main/resources/assets/riftfall/sounds/boss   (needs numpy and ffmpeg)
"""
import sys

import numpy as np

import make_voices as v
from make_boss_voices import STEEL, boom, creak, save, splash
from make_voices import CLAY, CONCRETE as STONE, IRON, R, WOOD, add, band, debris, leaves, struck, swell, time

rand = np.random.RandomState


def engine(r, seconds, revs, load=.5):
    """One cylinder, not well. revs is a curve over 0..1, in bangs a second."""
    t = time(seconds)
    f = revs(t / seconds) * (1 + .05 * np.interp(t, t[::2400], r.randn(len(t[::2400]))))
    ph = np.cumsum(f) / R
    k = ph % 1
    bang = np.exp(-k * 7) * np.sin(2 * np.pi * k * 3.2) + .5 * np.exp(-((k + .5) % 1) * 11) * np.sin(2 * np.pi * k * 5.1)
    # Every so often it misses.
    miss = (r.rand(int(ph[-1]) + 2) > .10)[ph.astype(int)]
    x = bang * (.25 + .75 * miss) + load * .55 * r.randn(len(t)) * np.exp(-k * 5)
    return band(x, 45, 900, .5) + .35 * band(np.tanh(x * 3), 900, 3200) + .10 * np.sin(2 * np.pi * ph * 11.7)


def reel(r, seconds, rate):
    """Six long blades going past one that keeps still."""
    t = time(seconds)
    ph = np.cumsum(rate(t / seconds)) / R
    return band(r.randn(len(t)), 1800, 8200) * (.18 + np.exp(-(ph % 1) * 5)) + .25 * np.sin(2 * np.pi * 2350 * t) * np.exp(-(ph % 1) * 9)


def comb(r, notes, each, rough=1.):
    """It hums, through the teeth it was sold with. A tune once, on a comb and a bit of paper."""
    x = np.zeros(int((len(notes) * each + .25) * R))
    for i, n in enumerate(notes):
        long = each * (1.25 if i < len(notes) - 1 else 1.7)
        t = time(long)
        f = 131 * 2 ** (n / 12.) * (1 + .012 * np.sin(2 * np.pi * 6 * t) - .05 * np.exp(-t / .03))
        ph = np.cumsum(f) / R
        y = np.tanh(6 * np.sin(2 * np.pi * ph)) + rough * .7 * np.sign(np.sin(2 * np.pi * ph * 2 + 2 * np.sin(2 * np.pi * ph))) * (r.rand(len(t)) > .25)
        add(x, i * each, (band(y, 500, 1100, .2) + .8 * band(y, 1900, 3800, .25) + .25 * band(y, 90, 400)) * swell(t, .015, .07))
    return x


def snip(r, big):
    x = np.zeros(int(.7 * R))
    t = time(.12)
    add(x, 0, .6 * band(r.randn(len(t)), 2400, 9000) * (t / .12) ** 1.5)
    add(x, .11, .9 * struck(r, 1900 / big, STEEL, .05, .5, .6, .002))
    add(x, .118, .6 * struck(r, 780 / big, STEEL, .03, .3, .9, .002))
    return x


def groundskeeper():
    r = rand(71)
    tunes = ((0, 4, 7, 4), (7, 5, 4, 2, 0))
    for i in (1, 2):
        save("keep_say%d" % i, comb(rand(80 + i), tunes[i - 1], .17))
    x = comb(r, (9, 3), .11, 1.6)
    add(x, .02, .5 * leaves(r, .4, 24))
    save("keep_hurt", x)
    t = time(1.9)
    x = 1.1 * engine(r, 1.9, lambda u: 16 + 34 * np.sin(np.pi * np.minimum(1, u * 1.2)) ** .7, .9) * swell(t, .05, .7)
    for n, k in ((-5, .5), (1, .45), (6, .35)):
        add(x, .06, k * comb(r, (n, n + 3), .75, 2.))
    save("keep_roar", x)
    t = time(1.5)
    save("keep_engine", engine(r, 1.5, lambda u: 11 + 30 * u ** 1.6, .7) * swell(t, .03, .25) + .10 * reel(r, 1.5, lambda u: 6 + 40 * u * u) * swell(t, .5, .2))
    t = time(1.25)
    u = t / 1.25
    save("keep_mow", (engine(r, 1.25, lambda u: 40 - 12 * u, .9) + .55 * reel(r, 1.25, lambda u: 46 - 14 * u)) * np.interp(u, (0, .25, .6, 1), (.35, 1, .9, 0)) + .5 * leaves(r, 1.25, 90)[:len(t)] * swell(t, .1, .5))
    t = time(.9)
    save("keep_turn", engine(r, .9, lambda u: 26 - 14 * u, .4) * swell(t, .02, .3) + .8 * band(r.randn(len(t)), 250, 1700) * np.exp(-t / .16) * (.6 + .4 * np.sin(2 * np.pi * 27 * t)))
    t = time(.42)
    save("keep_idle", engine(r, .42, lambda u: 12 + 0 * u, .4) * swell(t, .01, .1))
    save("keep_snip", snip(r, 1))
    x = np.zeros(int(1.0 * R))
    t = time(.7)
    # Drawn open along the whole length of them.
    ph = np.cumsum(900 + 1500 * (t / .7)) / R
    add(x, 0, (.5 * band(r.randn(len(t)), 2200, 8000) + .35 * np.sin(2 * np.pi * ph) * (.6 + .4 * np.sin(2 * np.pi * 90 * t))) * swell(t, .25, .06))
    add(x, .68, .5 * struck(r, 1240, STEEL, .20, .3, .3))
    save("keep_blade", x)
    x = np.zeros(int(1.3 * R))
    add(x, 0, 1.1 * snip(r, 1.9))
    add(x, .11, 1.3 * boom(.6, 170, 48, .11))
    add(x, .11, .8 * debris(r, STONE, 180, 14, .8, np.zeros(10)))
    add(x, .13, .6 * leaves(r, .9, 40))
    save("keep_chop", x)
    x = np.zeros(int(.9 * R))
    for at, k in ((0, .6), (.45, 1), (.62, .5), (.72, .25)):
        add(x, at, k * struck(r, 1650 + 200 * k, CLAY, .02, .2, .4))
    save("keep_jack", x)
    x = np.zeros(int(1.1 * R))
    add(x, 0, .8 * struck(r, 420, WOOD, .03, .2, 1, .004))
    t = time(1.05)
    add(x, .02, 1.2 * band(r.randn(len(t)), 60, 420) * (.55 + .45 * np.sin(2 * np.pi * np.cumsum(9 + 7 * t) / R)) * (t / 1.05) ** .8 * swell(t, .05, .06))
    add(x, .02, .2 * band(r.randn(len(t)), 900, 3000) * (t / 1.05))
    save("keep_bowl", x)
    x = np.zeros(int(1.0 * R))
    add(x, 0, .9 * boom(.4, 200, 70, .06))
    for i in range(7):
        add(x, .045 * i * (1 + .5 * r.rand()) if i else 0, (1 if i < 3 else .45) * struck(r, 560 + 380 * r.rand(), WOOD, .028, .25, .8, .002))
    save("keep_crack", x)
    x = np.zeros(int(1.2 * R))
    t = time(.9)
    # All of it at once, and very sharp.
    add(x, 0, 1.2 * band(r.randn(len(t)), 700, 6500) * np.minimum(1, t / .02) * np.exp(-t / .12))
    add(x, 0, boom(.6, 130, 52, .12))
    for i in range(34):
        add(x, .10 * r.rand() ** 2, (.2 + .3 * r.rand()) * struck(r, 900 + 2600 * r.rand(), WOOD, .010, .06, .5))
    add(x, .30, .5 * leaves(r, .8, 50))
    save("keep_grow", x)
    x = np.zeros(int(1.0 * R))
    for i in range(22):
        add(x, .42 * (i / 22.) ** .8, .45 * struck(r, 1100 + 30 * i, IRON, .008, .05, .6))
    t = time(.5)
    add(x, .30, 1.1 * engine(r, .5, lambda u: 13 - 7 * u, .9) * swell(t, .01, .3))
    save("keep_pull", x)
    t = time(1.7)
    x = engine(r, 1.7, lambda u: 24 * (1 - u) ** .8 + 3, .8) * np.interp(t, (0, .05, 1.1, 1.7), (0, 1, .7, 0))
    add(x, 1.15, .6 * creak(r, .45, 300, 180))
    add(x, 1.2, .5 * splash(r, .4, 300, 2600, .12))
    save("keep_stall", x)
    x = np.zeros(int(.5 * R))
    t = time(.12)
    add(x, 0, .9 * np.sin(2 * np.pi * np.cumsum(260 + 900 * (t / .12) ** 2) / R) * swell(t, .004, .01))
    add(x, .11, .5 * splash(r, .2, 900, 5000, .02))
    add(x, .12, .4 * leaves(r, .3, 10))
    save("keep_pop", x)
    # Turf coming up, thirteen stairs going down, and somebody downstairs putting the lights on.
    x = np.zeros(int(3.4 * R))
    t = time(1.9)
    add(x, .1, 1.3 * band(r.randn(len(t)), 90, 700) * (.5 + .5 * np.sin(2 * np.pi * np.cumsum(5 + 5 * t) / R) ** 2) * swell(t, .25, .5))
    add(x, .1, .5 * band(r.randn(len(t)), 1200, 5000) * swell(t, .3, .6) * (.4 + .6 * r.rand(len(t))))
    add(x, 0, .5 * splash(r, .5, 300, 3000, .06))
    for i in range(13):
        add(x, .70 + i * .13, .5 * struck(r, 760 - 26 * i, WOOD, .03, .3, .8, .003))
        add(x, .70 + i * .13, .22 * struck(r, 1500 - 40 * i, CLAY, .02, .25, .6))
    for i, f in enumerate((196, 246.9, 293.7, 392)):
        t = time(1.7)
        add(x, 1.5 + i * .09, .20 * np.sin(2 * np.pi * f * t + .4 * np.sin(2 * np.pi * f * 2 * t)) * swell(t, .25, 1.0))
    save("keep_turf", x)


if __name__ == "__main__":
    v.OUT = sys.argv[1]
    groundskeeper()
