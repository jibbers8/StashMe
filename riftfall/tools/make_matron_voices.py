#!/usr/bin/env python3
"""Synthesises Matron, her mobile and her hands. Nothing is recorded.

Usage: python3 make_matron_voices.py src/main/resources/assets/riftfall/sounds/boss   (needs numpy and ffmpeg)
"""
import sys

import numpy as np

import make_voices as v
from make_boss_voices import STEEL, boom, creak, save, splash, throat
from make_voices import R, TIN, WOOD, add, band, buzz, formant, glide, struck, swell, time, tone

rand = np.random.RandomState
TINE = (1, 2.76, 5.4, 8.9)


def speaker(x, low=260, high=4200):
    """She has a very good loudspeaker, for its age."""
    x = x / max(1e-6, np.abs(x).max())
    return .8 * np.tanh(2.4 * band(x, low, high, .2)) + .3 * x


def hummed(r, seconds, pitch, vowel, breath=.12):
    """Three of them at not quite the same moment, which is meant to be soothing."""
    x = np.zeros(int((seconds + .1) * R))
    for k in range(3):
        y = throat(r, seconds, lambda u, k=k: pitch(u) * (1, 1.006, .5)[k], vowel, .10, breath) * swell(time(seconds), .12, .35)
        add(x, .018 * k, (1, .7, .45)[k] * y)
    return x


def tines(r, notes, gap, base, slack=0.):
    """A comb and a drum with pins in it. slack is how much of its spring it has lost."""
    x = np.zeros(int((len(notes) * gap * (1 + slack) + 1.6) * R))
    at = 0
    for i, n in enumerate(notes):
        if n is not None:
            f = base * 2 ** (n / 12.) * (1 + .006 * r.randn())
            add(x, at, struck(r, f, TINE, .55, 1.5, .10, .002))
            add(x, at, .3 * struck(r, f * 1.006, (1, 2), .7, 1.5, 0))
        # The drum, going round under it.
        add(x, at, .05 * struck(r, 2400, TIN, .01, .05, 1))
        at += gap * (1 + slack * i / len(notes))
    return x


def servo(r, seconds, f0, f1, load=.3):
    t = time(seconds)
    u = t / seconds
    f = f0 + (f1 - f0) * np.sin(np.pi * u ** .8)
    x = buzz(tone(t, f, .01, 23), .82, 12) + .5 * buzz(tone(t, f * 2.51), .7, 8)
    x += load * r.randn(len(t)) * (.6 + .4 * np.sin(2 * np.pi * np.cumsum(f * .12) / R))
    return band(x, 200, 5200) * swell(t, .03, .08)


def matron():
    r = rand(7)
    for i, (a, b) in enumerate(((262, 330), (294, 247)), 1):
        # Up, and there. Up, and there.
        x = hummed(r, 1.3, lambda u, a=a, b=b: a + (b - a) * (u > .38) - 40 * np.maximum(0, u - .6), lambda u: (330 + 260 * (u > .38), 900 + 200 * (u > .38)))
        save("matron_coo%d" % i, speaker(x))
    # The same, with something in the way of it.
    x = hummed(r, .7, lambda u: 430 - 230 * u + 60 * (np.floor(u * 9) % 2), lambda u: (640, 1500 - 500 * u), .3)
    cut = int(.07 * R)
    x[cut * 3:cut * 5] = np.tile(x[cut * 2:cut * 3], 2)[:len(x[cut * 3:cut * 5])]
    x += .3 * np.abs(x).max() * splash(r, len(x) / float(R) + .01, 1800, 7000, .05)[:len(x)]
    save("matron_hurt", speaker(x, 200, 5200))
    t = time(1.3)
    x = band(r.randn(len(t)), 2300, 7600) * swell(t, .16, .6) * (1 + .25 * np.sin(2 * np.pi * 3 * t)) + .5 * band(r.randn(len(t)), 1100, 2400) * swell(t, .2, .5)
    save("matron_hush", x)
    # What a kind voice is like when it is all of the children as well.
    x = np.zeros(int(2. * R))
    for k in range(5):
        q = rand(70 + k)
        f = (520, 610, 392, 262, 784)[k]
        add(x, .03 * k, (1, .8, .7, .8, .4)[k] * throat(q, 1.7, lambda u, f=f: f * (.7 + .5 * np.sin(np.pi * np.minimum(1, u * 1.4)) - .25 * u), lambda u: (760, 1700 - 400 * u), .7, .35) * swell(time(1.7), .03, .7))
    add(x, 0, .8 * np.abs(x).max() * boom(.8, 160, 42, .2))
    save("matron_scream", speaker(x, 180, 5600))
    # Nobody has written this one down. It never gets to the end of itself.
    save("matron_tune", tines(r, (0, 7, 4, None, 9, 7, 2, None, 0, 5, 4, None, -3, None), .17, 660, .7))
    x = servo(r, .8, 150, 420)
    add(x, .70, .8 * struck(r, 520, STEEL, .02, .08, .6))
    save("matron_servo", x)
    for i in (1, 2):
        q = rand(80 + i)
        x = np.zeros(int(.5 * R))
        add(x, 0, struck(q, 620 + 160 * i, STEEL, .02, .2, .9, .002))
        add(x, .05, .8 * struck(q, 300 + 40 * i, TIN, .03, .25, .7, .003))
        add(x, .05, .6 * boom(.2, 180, 90, .04))
        save("matron_latch%d" % i, x)
        # A rubber glove with some weight behind it.
        x = np.zeros(int(.6 * R))
        add(x, 0, 1.2 * boom(.4, 170, 52, .07))
        add(x, 0, .9 * splash(q, .2, 500, 2600, .018))
        add(x, .004, .5 * splash(q, .2, 180, 700, .05))
        t = time(.22)
        add(x, .10, .16 * band(buzz(tone(t, 330 + 260 * t / .22 * i), .8, 8), 300, 3000) * swell(t, .03, .10))
        save("matron_pat%d" % i, x)
        # In, all at once, by something that has not done it before.
        t = time(.55)
        y = band(q.randn(len(t)), 900, 5200) * (t / .55) ** 1.3 * (t < .5)
        y += .9 * formant(buzz(tone(t, glide(t, (0, 320 + 60 * i), (.45, 540), (.55, 420))), .85, 18), (620, 1), (1600, .5)) * swell(t, .25, .08) * .5
        save("matron_gasp%d" % i, y)
    x = np.zeros(int(1.3 * R))
    add(x, 0, .8 * v.pop(r)[:int(.4 * R)])
    add(x, .03, 1.2 * boom(.5, 240, 70, .10))
    add(x, .05, .8 * splash(r, 1., 250, 1900, .25))
    add(x, .08, .4 * splash(r, 1.1, 2600, 8000, .35))
    save("matron_pod", x)
    # Two notes everybody knows, though not from here.
    x = np.zeros(int(1.1 * R))
    for at, f in ((0, 784), (.10, 1175)):
        t = time(.8)
        add(x, at, buzz(tone(t, f, .004, 6), .5, 5) * np.exp(-t / .22) * np.minimum(1, t / .004))
    add(x, 0, .8 * servo(r, .14, 300, 900, .5))
    add(x, .02, .7 * boom(.4, 150, 60, .08))
    save("matron_peek", x)
    x = np.zeros(int(.9 * R))
    for at, f in ((0, 233), (.17, 185)):
        t = time(.30)
        add(x, at, np.tanh(3 * buzz(tone(t, f), .9, 16)) * swell(t, .005, .10))
    add(x, 0, .8 * struck(r, 1400, TIN, .06, .3, .6))
    save("matron_found", x)
    t = time(.5)
    x = band(r.randn(len(t)), 260, 2200) * np.sin(np.pi * np.minimum(1, t / .42)) ** 3
    add(x, .16, .30 * struck(r, 1500, WOOD, .015, .08, .5))
    add(x, .21, .22 * struck(r, 1180, WOOD, .015, .08, .5))
    save("matron_swish", x)
    x = np.zeros(int(1. * R))
    t = time(.28)
    add(x, 0, .6 * band(r.randn(len(t)), 200, 1800) * (t / .28) ** 2)
    add(x, .25, 1.3 * boom(.5, 110, 45, .12))
    add(x, .25, .9 * splash(r, .6, 150, 1300, .10))
    save("matron_flump", x)
    x = .5 * servo(r, .5, 60, 90, .6)
    add(x, .06, .5 * creak(r, .3, 1300, 1900))
    save("matron_castor", x)


if __name__ == "__main__":
    v.OUT = sys.argv[1]
    matron()
