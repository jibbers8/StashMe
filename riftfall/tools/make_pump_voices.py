#!/usr/bin/env python3
"""Synthesises the Pump. Nothing is recorded.

Usage: python3 make_pump_voices.py src/main/resources/assets/riftfall/sounds/boss   (needs numpy and ffmpeg)
"""
import sys

import numpy as np

import make_voices as v
from make_boss_voices import STEEL, boom, creak, save, splash
from make_voices import CLAY, IRON, R, add, band, struck, swell, time

rand = np.random.RandomState


def chamber(r, high, low, fall, wet=.4):
    """One chamber shutting: a blow you feel, a slap of something wet on something flat, and the pipes it goes off down."""
    x = np.zeros(int(1.1 * R))
    add(x, 0, 1.5 * boom(.9, high, low, fall))
    # Loud enough higher up to be heard out of something small.
    t = time(.30)
    add(x, 0, .9 * np.sin(2 * np.pi * np.cumsum(low * 3 + high * np.exp(-t / .03)) / R) * np.exp(-t / .07))
    add(x, .004, wet * splash(r, .3, 180, 1500, .035))
    add(x, .01, .20 * struck(r, 210, IRON, .16, .8, .3, .004))
    return x


def steam(r, seconds, low, high, up, down):
    t = time(seconds)
    return band(r.randn(len(t)), low, high) * swell(t, up, down) * (.8 + .2 * np.sin(2 * np.pi * 31 * t))


def groan(r, seconds, start, stop, wide=.05):
    """A column of something thick, moving in a pipe it is too big for."""
    t = time(seconds)
    f = start * (stop / start) ** (t / seconds) * (1 + wide * np.interp(t, t[::3000], r.randn(len(t[::3000]))))
    ph = np.cumsum(f) / R
    x = np.tanh(3 * np.sin(2 * np.pi * ph) + 1.5 * np.sin(2 * np.pi * ph * 2.01))
    return band(x, 60, 700, .3) + .5 * band(x, 900, 2200, .3) * (.5 + .5 * np.sin(2 * np.pi * 13 * t))


def pump():
    r = rand(171)
    x = np.zeros(int(1.5 * R))
    add(x, 0, chamber(r, 150, 41, .16))
    add(x, .27, .62 * chamber(r, 190, 56, .10, .6))
    add(x, .05, .10 * steam(r, .5, 1500, 6000, .05, .4))
    save("pump_beat", x)
    x = np.zeros(int(1.4 * R))
    add(x, 0, 1.05 * chamber(r, 180, 47, .11, .7))
    add(x, .17, .8 * chamber(r, 230, 64, .08, .8))
    add(x, .02, .22 * struck(r, 620, STEEL, .05, .3, .6))
    save("pump_double", x)
    for i in (1, 2):
        x = np.zeros(int(1.5 * R))
        add(x, 0, .8 * groan(rand(180 + i), 1.2, (70, 104)[i - 1], (96, 66)[i - 1]) * swell(time(1.2), .2, .5))
        for k in range(9):
            t = time(.09)
            at = .1 + .11 * k * (1 + .2 * r.rand())
            add(x, at, .4 * np.sin(2 * np.pi * np.cumsum(170 + 260 * r.rand() + 700 * t / .09 * r.rand()) / R) * swell(t, .01, .05))
        save("pump_say%d" % i, x)
    x = np.zeros(int(.8 * R))
    add(x, 0, 1.1 * splash(r, .3, 200, 2400, .04))
    add(x, 0, .8 * struck(r, 330, IRON, .10, .5, .6, .002))
    add(x, .02, .5 * groan(r, .4, 190, 110) * swell(time(.4), .01, .3))
    save("pump_hurt", x)
    x = np.zeros(int(2.2 * R))
    for k, f in enumerate((62, 93, 131, 139)):
        add(x, .02 * k, .5 * groan(rand(190 + k), 1.8, f * 1.35, f * .8, .08) * swell(time(1.8), .05, .9))
    add(x, 0, .8 * steam(r, 2., 700, 7000, .03, 1.4))
    save("pump_roar", x)
    # Up out of the floor, all over the room.
    x = np.zeros(int(1.0 * R))
    t = time(.8)
    add(x, 0, 1.2 * band(r.randn(len(t)), 300, 5200) * np.minimum(1, t / .012) * np.exp(-t / .16))
    add(x, 0, .9 * boom(.4, 140, 60, .08))
    for k in range(16):
        t = time(.05)
        add(x, .12 + .5 * r.rand() ** 1.5, .22 * np.sin(2 * np.pi * np.cumsum(500 + 1500 * r.rand() + 900 * t / .05) / R) * swell(t, .004, .03))
    save("pump_jet", x)
    x = np.zeros(int(.7 * R))
    for k in range(5):
        add(x, .03 * k, (.35 + .13 * k) * struck(r, 480 + 20 * k, IRON, .03, .16, .8, .001))
    add(x, .17, 1.0 * struck(r, 190, STEEL, .09, .4, .7, .003))
    add(x, .17, .6 * boom(.3, 160, 70, .06))
    save("pump_turn", x)
    x = np.zeros(int(1.3 * R))
    t = time(1.1)
    u = t / 1.1
    # A breath the wrong way: it gets louder and higher, and stops.
    ph = np.cumsum(70 + 160 * u * u) / R
    add(x, 0, (band(r.randn(len(t)), 260, 1900) * u ** 1.5 + .35 * np.sin(2 * np.pi * ph) * u) * swell(t, .1, .03))
    add(x, 1.08, .5 * struck(r, 260, CLAY, .03, .2, .9))
    save("pump_pull", x)
    x = np.zeros(int(1.9 * R))
    add(x, 0, 1.7 * boom(1.4, 170, 34, .28))
    add(x, 0, 1.0 * struck(r, 118, STEEL, .5, 1.6, .8, .003))
    add(x, .012, .7 * struck(r, 243, IRON, .22, .9, .6, .003))
    add(x, .02, .7 * steam(r, 1.1, 900, 7000, .01, .9))
    save("pump_slam", x)
    x = np.zeros(int(2.6 * R))
    t = time(2.4)
    # Everything it has, against a door that is shut.
    add(x, 0, (.6 * groan(r, 2.4, 88, 176, .02) + .18 * np.sin(2 * np.pi * np.cumsum(880 + 260 * t) / R) * (.6 + .4 * np.sin(2 * np.pi * (8 + 6 * t) * t))) * swell(t, .5, .08) * (.4 + .6 * t / 2.4))
    for k in range(7):
        add(x, .5 + .27 * k, .25 * struck(r, 300 + 40 * k, IRON, .04, .2, .7))
    save("pump_hold", x)
    x = np.zeros(int(1.0 * R))
    add(x, 0, .9 * creak(r, .7, 190, 95))
    add(x, .5, .8 * struck(r, 270, IRON, .12, .4, .6))
    save("pump_creak", x)
    x = np.zeros(int(2.4 * R))
    add(x, 0, 1.5 * boom(1., 230, 38, .2))
    add(x, 0, 1.2 * splash(r, .7, 200, 4000, .11))
    for k in range(9):
        add(x, .02 + .9 * r.rand() ** 1.6, .5 * struck(r, 500 + 1600 * r.rand(), STEEL, .08, .4, .3))
    add(x, .95, .9 * struck(r, 155, STEEL, .35, 1.2, .7))
    add(x, 0, .8 * steam(r, 1.6, 1200, 8000, .01, 1.3))
    save("pump_burst", x)
    x = np.zeros(int(3.6 * R))
    t = time(3.2)
    # Filling up, from a long way down.
    add(x, 0, (1.0 * band(r.randn(len(t)), 50, 320) + .5 * groan(r, 3.2, 38, 104, .04)) * swell(t, 1.2, .5))
    for k in range(26):
        t = time(.10)
        add(x, .3 + 2.6 * (k / 26.), .26 * np.sin(2 * np.pi * np.cumsum(120 + 9 * k + 260 * t / .10) / R) * swell(t, .01, .05))
    for k in range(6):
        add(x, .5 + .42 * k, .4 * struck(r, 180 + 30 * r.rand(), IRON, .2, .7, .5))
    save("pump_rise", x)
    x = np.zeros(int(4.2 * R))
    # And letting it all go.
    t = time(3.9)
    add(x, 0, .9 * band(r.randn(len(t)), 900, 6000) * np.exp(-t / 1.1) * np.minimum(1, t / .05))
    add(x, 0, .6 * groan(r, 3.9, 120, 32, .03) * swell(t, .05, 2.6))
    save("pump_stop", x)


if __name__ == "__main__":
    v.OUT = sys.argv[1]
    pump()
