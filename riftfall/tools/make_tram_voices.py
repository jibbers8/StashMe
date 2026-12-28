#!/usr/bin/env python3
"""Synthesises the 8:15: iron on iron, a great many legs, and a chime that has forgotten how it goes. Nothing is recorded.

Usage: python3 make_tram_voices.py src/main/resources/assets/riftfall/sounds/boss   (needs numpy and ffmpeg)
"""
import sys

import numpy as np

import make_voices as v
from make_boss_voices import boom, creak, rand, save, splash, throat
from make_voices import IRON, R, WOOD, add, band, debris, struck, swell, time


def layer(*parts):
    """Things that start together and do not last as long as one another."""
    x = np.zeros(max(map(len, parts)))
    for p in parts:
        x[:len(p)] += p
    return x


def squeal(r, seconds, start, stop, rough=.2):
    """A flange against a bend: it sings, and never one note."""
    t = time(seconds)
    u = t / seconds
    f = start + (stop - start) * u + 26 * np.sin(2 * np.pi * 6.1 * t) + 14 * np.sin(2 * np.pi * 13.7 * t)
    p = 2 * np.pi * np.cumsum(f) / R
    x = np.sin(p + rough * 4 * np.sin(p * .5)) + .5 * np.sin(2.76 * p) + .3 * np.sin(4.1 * p + 1)
    return x * (.55 + .45 * np.sin(2 * np.pi * 31 * t)) * swell(t, seconds * .2, seconds * .4)


def rolling(r, seconds, beat, low, high):
    """Wheels over joints, in twos, with the weight of it underneath."""
    t = time(seconds)
    x = .7 * band(r.randn(len(t)), 40, 220) + .35 * band(r.randn(len(t)), low, high) * (.6 + .4 * np.sin(2 * np.pi * 19 * t))
    at = 0.
    while at < seconds - .2:
        for d, k in ((0, 1.), (.055, .7)):
            add(x, at + d, k * 1.2 * struck(r, 150 + 20 * r.rand(), IRON, .03, .18, .9, .003))
            add(x, at + d, k * .9 * boom(.16, 160, 60, .04))
        at += beat
    return x


def horn(r, seconds, pitches, rough=.5):
    """Air through reeds that have grown damp."""
    t = time(seconds)
    x = np.zeros_like(t)
    for f in pitches:
        w = f * (1 + .012 * np.sin(2 * np.pi * 4.7 * t + f) - .05 * np.exp(-t / .07) - .06 * np.clip((t - seconds * .7) / (seconds * .3), 0, 1) ** 2)
        ph = np.cumsum(w) / R
        x += np.tanh(3 * np.sin(2 * np.pi * ph) + rough * np.sin(np.pi * ph))
    return band(x + .15 * r.randn(len(t)), 90, 3200) * swell(t, .04, seconds * .3)


def main():
    r = rand(121)
    # A line being laid: joints driving home one after another, further and further off.
    x = np.zeros(int(1.2 * R))
    for i in range(9):
        k = .95 ** i
        add(x, .03 + .085 * i, k * layer(struck(r, 330 + 16 * i, IRON, .05, .3, .9, .003), .6 * boom(.2, 170, 80, .04)))
    add(x, 0, .22 * squeal(r, 1.1, 900, 1700))
    save("tram_rails", x)
    # Past you.
    x = np.zeros(int(2.0 * R))
    t = time(1.9)
    near = np.exp(-((t - .75) / .42) ** 2)
    add(x, 0, rolling(r, 1.9, .16, 500, 2600) * near * 1.4)
    add(x, 0, .5 * horn(r, 1.9, (196, 233)) * np.exp(-((t - .5) / .3) ** 2))
    add(x, .5, .35 * squeal(r, 1.2, 1500, 1050))
    save("tram_pass", x)
    # What used to be three notes going up.
    x = np.zeros(int(1.9 * R))
    for i, f in enumerate((392, 494, 370)):
        s = time(.9)
        add(x, .26 * i, (np.sin(2 * np.pi * f * s * (1 - .02 * s)) + .4 * np.sin(2 * np.pi * f * 2.01 * s) + .3 * np.sign(np.sin(2 * np.pi * f * .5 * s))) * np.minimum(1, s / .02) * np.exp(-s / .34))
    add(x, 0, .10 * band(r.randn(len(x)), 500, 3000))
    save("tram_chime", x)
    x = np.zeros(int(1.0 * R))
    add(x, 0, .5 * squeal(r, .7, 1300, 420))
    add(x, .1, .9 * rolling(r, .7, .09, 300, 1500))
    add(x, .55, layer(1.2 * boom(.4, 120, 40, .12), .5 * splash(r, .4, 100, 900, .1)))
    save("tram_down", x)
    x = np.zeros(int(1.6 * R))
    add(x, 0, layer(1.5 * boom(.7, 140, 36, .18), 1.1 * splash(r, .8, 90, 1500, .16)))
    add(x, .02, .8 * debris(r, IRON, 420, 12, .8, np.zeros(10)))
    add(x, .10, .8 * creak(r, .9, 210, 420))
    add(x, .30, .6 * throat(r, .9, lambda u: 62 + 30 * u, lambda u: (420 + 200 * u, 900), .6, .5) * swell(time(.9), .1, .5))
    save("tram_up", x)
    x = np.zeros(int(1.4 * R))
    add(x, 0, layer(1.9 * boom(.8, 170, 34, .17), 1.2 * splash(r, .6, 120, 2400, .09)))
    for i in range(6):
        add(x, .02 + .05 * i, .8 * struck(r, 120 + 70 * r.rand(), IRON, .09, .5, 1.1, .004))
    save("tram_land", x)
    x = np.zeros(int(.7 * R))
    add(x, 0, layer(1.4 * boom(.35, 230, 70, .06), struck(r, 210, IRON, .09, .5, 1.2, .003), .7 * splash(r, .2, 400, 4000, .02)))
    save("tram_hit", x)
    x = np.zeros(int(.8 * R))
    add(x, 0, layer(boom(.3, 210, 80, .05), struck(r, 260, WOOD, .04, .3, 1.4, .006)))
    add(x, .07, .7 * struck(r, 1400, IRON, .02, .2, .8, .002))
    add(x, .13, .5 * debris(r, WOOD, 600, 8, .4, np.zeros(10)))
    save("tram_case", x)
    # Couplings letting go, wetly.
    x = np.zeros(int(1.5 * R))
    for i in range(3):
        add(x, .24 * i, layer(struck(r, 170 - 18 * i, IRON, .12, .6, 1.2, .004), .9 * boom(.3, 200, 60, .06)))
        add(x, .05 + .24 * i, .9 * splash(r, .3, 250, 1700, .05))
    add(x, .5, .5 * creak(r, .8, 260, 150))
    save("tram_split", x)
    # The lifeguard shuts.
    x = np.zeros(int(.8 * R))
    s = time(.09)
    add(x, 0, .4 * band(r.randn(len(s)), 300, 2400) * (s / .09) ** 2)
    add(x, .085, layer(1.5 * boom(.35, 240, 62, .07), 1.1 * splash(r, .2, 500, 4600, .015)))
    for i in range(9):
        add(x, .087 + .02 * r.rand(), .5 * struck(r, 900 + 1500 * r.rand(), IRON, .03, .18, .6, .002))
    save("tram_bite", x)
    x = np.zeros(int(.9 * R))
    s = time(.8)
    add(x, 0, np.sin(2 * np.pi * (100 * s)) * np.exp(-s / .25) + .6 * np.sign(np.sin(2 * np.pi * 200 * s)) * np.exp(-s / .1))
    add(x, 0, layer(.9 * splash(r, .5, 1800, 7000, .05), .7 * struck(r, 1900, IRON, .02, .2, .7, .002)))
    save("tram_lamp", x)
    # Everybody on board, and the horn.
    x = np.zeros(int(2.2 * R))
    add(x, 0, 1.2 * horn(r, 1.9, (116, 147, 174), .9))
    for f in (150, 190, 240, 310):
        add(x, .1 * r.rand(), .45 * throat(r, 1.7, lambda u: f * (1.1 - .25 * u + .1 * np.sin(9 * u)), lambda u: (700, 1200 - 200 * u), .5, .3) * swell(time(1.7), .1, .8))
    save("tram_horn", x)
    x = np.zeros(int(1.2 * R))
    add(x, 0, .8 * squeal(r, .8, 1700, 700, .6))
    for f in (140, 210, 280):
        add(x, .03, .6 * throat(r, .8, lambda u: f * (1.3 - .5 * u), lambda u: (760 - 200 * u, 1300 - 300 * u), .6, .4) * swell(time(.8), .02, .4))
    add(x, 0, .9 * struck(r, 180, IRON, .10, .5, 1.1, .004))
    save("tram_hurt", x)
    x = np.zeros(int(2.0 * R))
    add(x, 0, .9 * squeal(r, 1.8, 1900, 380, .5))
    add(x, 0, .5 * rolling(r, 1.4, .22, 300, 1800))
    save("tram_brake", x)
    # Doors, all of them, with a long breath out.
    x = np.zeros(int(1.6 * R))
    s = time(1.2)
    add(x, 0, .8 * band(r.randn(len(s)), 900, 6000) * np.minimum(1, s / .05) * np.exp(-s / .35))
    for i in range(3):
        add(x, .30 + .12 * i, layer(.8 * struck(r, 240, WOOD, .04, .3, 1.2, .005), .6 * boom(.25, 150, 70, .05)))
    save("tram_doors", x)


if __name__ == "__main__":
    v.OUT = sys.argv[1]
    main()
