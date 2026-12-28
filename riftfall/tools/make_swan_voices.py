#!/usr/bin/env python3
"""Synthesises the Swan and everything she brings with her. Nothing is recorded.

Usage: python3 make_swan_voices.py src/main/resources/assets/riftfall/sounds/boss   (needs numpy and ffmpeg)
"""
import sys

import numpy as np

import make_voices as v
from make_boss_voices import STEEL, boom, creak, save, snap, splash, throat
from make_voices import IRON, R, WOOD, add, band, debris, drops, struck, swell, time

rand = np.random.RandomState
SHELL = (1, 1.58, 2.24, 2.92, 3.6)


def reed(r, seconds, pitch, open_, rough=.3):
    """A long pipe with something split at the bottom of it, which is all the voice a swan has. pitch is a curve over 0..1."""
    t = time(seconds)
    u = t / seconds
    f = pitch(u) * (1 + .012 * np.sin(2 * np.pi * 7.1 * t)) * (1 + rough * .05 * np.interp(t, t[::700], r.randn(len(t[::700]))))
    ph = 2 * np.pi * np.cumsum(f) / R
    x = np.tanh(3.2 * np.sin(ph)) + .5 * np.tanh(5 * np.sin(ph * 2 + .7)) + rough * .8 * np.tanh(4 * np.sin(ph * .5))
    x += .25 * r.randn(len(t))
    # Down two pipes at once: the neck, and the fibreglass one round it.
    return band(x, 380 * open_, 900 * open_) + .7 * band(x, 1300 * open_, 2300 * open_) + .35 * band(x, 80, 300)


def wash(r, seconds, low, high, up, down):
    t = time(seconds)
    slow = 1 + .5 * np.interp(t, t[::1800], r.randn(len(t[::1800])))
    return band(r.randn(len(t)), low, high) * swell(t, up, down) * slow


def swan():
    r = rand(5)
    t = time(1.7)
    # Up, a break in it, and down. There are two of them and they do not agree.
    x = reed(r, 1.7, lambda u: 210 + 190 * np.sin(np.pi * u ** .6) - 60 * (u > .46), 1., .5) * swell(t, .05, .6)
    x += .6 * reed(r, 1.7, lambda u: 158 + 128 * np.sin(np.pi * u ** .7), .8, .8) * swell(t, .16, .6)
    x += .25 * wash(r, 1.7, 1800, 5200, .1, .8)
    save("swan_cry", x)
    t = time(.6)
    save("swan_hurt", reed(r, .6, lambda u: 380 - 190 * u, 1.15, .7) * swell(t, .008, .3) + .5 * struck(r, 310, SHELL, .05, .6, .8, .003)[:len(t)])
    for i in (1, 2):
        q = rand(30 + i)
        long = 1.2 + .3 * i
        t = time(long)
        # Air out of something very long, with a catch in it.
        x = band(q.randn(len(t)), 1500, 7000) * swell(t, .10, .5) * (1 + .5 * np.sin(2 * np.pi * (11 + 5 * i) * t) * (t > .3))
        x += .5 * throat(q, long, lambda u: 74 + 20 * u, lambda u: (500, 1500 + 300 * u), .9, 1.) * swell(t, .14, .5)
        save("swan_hiss%d" % i, x)
    # A wing the size of a tent, going past and then landing.
    x = np.zeros(int(1.3 * R))
    t = time(.34)
    add(x, 0, .9 * band(r.randn(len(t)), 90, 900) * (t / .34) ** 2.2)
    add(x, .30, 1.4 * boom(.6, 150, 38, .13))
    add(x, .30, 1.0 * splash(r, .8, 200, 3200, .11))
    for i in range(16):
        add(x, .29 + .006 * i, .30 * struck(r, 420 + i * 55, WOOD, .02, .10, .7))
    save("swan_wing", x)
    x = np.zeros(int(1.5 * R))
    add(x, 0, 1.2 * boom(.5, 130, 40, .12))
    add(x, 0, splash(r, 1.2, 180, 2600, .22))
    add(x, .05, .8 * splash(r, 1.2, 900, 6500, .30))
    add(x, .30, .5 * drops(r, 1.1, 24, 500, 1700))
    save("swan_splash", x)
    x = wash(r, 2.4, 90, 900, .6, 1.2) + .5 * wash(r, 2.4, 700, 3000, .9, 1.)
    add(x, .2, .6 * drops(r, 2., 30, 240, 900))
    add(x, 0, .5 * boom(1.4, 70, 34, .6))
    save("swan_water", x)
    x = np.zeros(int(1.1 * R))
    add(x, 0, .9 * creak(r, .9, 190, 560))
    add(x, .1, .5 * creak(r, .7, 640, 980))
    save("swan_creak", x)
    for i in (1, 2, 3):
        q = rand(40 + i)
        x = np.zeros(int(.8 * R))
        # Gelcoat letting go, and the glass in it a moment later.
        add(x, 0, 1.2 * splash(q, .1, 1200, 8000, .006))
        add(x, .002, struck(q, 240 + 70 * i, SHELL, .05, .5, 1, .004))
        for k in range(12):
            add(x, .01 + .30 * q.rand() ** 2, .35 * struck(q, 900 + 1500 * q.rand(), SHELL, .012, .06, .6))
        save("swan_crack%d" % i, x)
    for i in (1, 2):
        q = rand(50 + i)
        x = np.zeros(int(.7 * R))
        for k in range(3):
            add(x, k * .13, (.6 + .2 * k) * splash(q, .3, 220, 1900, .045))
            add(x, k * .13, .3 * struck(q, 150 + 20 * k, WOOD, .03, .1, .5))
        add(x, .06, .22 * creak(q, .3, 420, 520))
        save("swan_paddle%d" % i, x)
    x = np.zeros(int(1. * R))
    t = time(.12)
    add(x, 0, .5 * band(r.randn(len(t)), 500, 3600) * (t / .12) ** 2)
    add(x, .10, 1.2 * snap(r, 1.2))
    add(x, .20, .7 * struck(r, 210, SHELL, .05, .4, 1, .005))
    save("swan_snap", x)
    for i in (1, 2, 3):
        q = rand(60 + i)
        x = np.zeros(int(.7 * R))
        at = 0
        for k in range(2 + i % 2):
            f = 1150 + 500 * q.rand()
            tt = time(.10)
            add(x, at, np.tanh(2 * np.sin(2 * np.pi * np.cumsum(f * (1 + .7 * np.sin(np.pi * tt / .10))) / R)) * swell(tt, .01, .05))
            at += .13 + .05 * q.rand()
        # A squeak in the axle.
        add(x, .02, .2 * creak(q, .4, 1500, 1900))
        save("swan_peep%d" % i, x)
    # A toggle, a cylinder, and a great deal of rubberised cotton.
    x = np.zeros(int(1.2 * R))
    add(x, 0, .8 * struck(r, 1900, STEEL, .02, .1, .6))
    t = time(.8)
    add(x, .03, band(r.randn(len(t)), 1400, 7000) * np.exp(-t / .22))
    add(x, .05, .8 * v.inflate(r)[:int(.9 * R)])
    add(x, .30, .8 * boom(.4, 190, 80, .07))
    save("swan_jacket", x)


if __name__ == "__main__":
    v.OUT = sys.argv[1]
    swan()
