#!/usr/bin/env python3
"""Synthesises the Residents' Association: six people talking at once with their mouths full of horsehair, and the furniture. Nothing is recorded.

Usage: python3 make_residents_voices.py src/main/resources/assets/riftfall/sounds/boss   (needs numpy and ffmpeg)
"""
import sys

import numpy as np

import make_voices as v
from make_boss_voices import boom, creak, rand, save, splash, throat
from make_voices import IRON, R, WOOD, add, band, debris, struck, swell, time

SPRING = (1, 2.02, 3.07, 4.21, 5.4)


def boing(r, seconds, pitch, bend):
    """A coil let go: the note runs up as it shortens, and wobbles while it makes up its mind."""
    t = time(seconds)
    f = pitch * (1 + bend * np.exp(-t / .05)) * (1 + .16 * np.sin(2 * np.pi * 17 * t) * np.exp(-t / .22))
    p = 2 * np.pi * np.cumsum(f) / R
    x = sum(np.sin(p * k) / (1 + i) * np.exp(-t / (.30 / (1 + .6 * i))) for i, k in enumerate(SPRING))
    return x * np.minimum(1, t / .002) + .3 * splash(r, seconds, 1200, 5000, .012)


def cloth(r, seconds, low, high):
    t = time(seconds)
    return band(r.randn(len(t)), low, high) * swell(t, seconds * .55, seconds * .3) * (.6 + .4 * np.sin(2 * np.pi * 21 * t))


def crowd(r, seconds, mouths, vowel, late, long):
    """Everybody says it, and nobody quite together. mouths are pitches."""
    x = np.zeros(int(seconds * R))
    for i, f in enumerate(mouths):
        n = long * (.85 + .3 * r.rand())
        k = 1 + .12 * r.randn()
        add(x, late * r.rand(), throat(r, n, lambda u: f * (1.06 - .16 * u), lambda u: tuple(k * p for p in vowel(u)), .3, .18) * swell(time(n), .03, n * .45))
    return x


def main():
    r = rand(81)
    people = (74, 96, 112, 146, 178, 205)
    for i in (1, 2, 3):
        # Under the chair's voice, five others going on with their own conversation.
        q = rand(90 + i)
        x = np.zeros(int(1.5 * R))
        for m, f in enumerate((82, 118, 158, 196)):
            at = .12 * q.rand()
            while at < 1.15:
                n = .10 + .12 * q.rand()
                a, b, g = 320 + 420 * q.rand(), 900 + 1100 * q.rand(), f * (.9 + .25 * q.rand())
                add(x, at, (1.2 if m == 0 else .55) * throat(q, n, lambda u: g * (1 - .12 * u), lambda u: (a, b), .3, .12) * swell(time(n), .02, .05))
                at += n + (.02 if q.rand() < .7 else .12)
        save("res_say%d" % i, x)
    # Aye.
    save("res_aye", crowd(r, 1.5, people, lambda u: (760 - 430 * u, 1150 + 950 * u), .09, 1.0) + .3 * np.pad(boom(.6, 120, 60, .15), (0, int(1.5 * R) - int(.6 * R))))
    save("res_hurt", crowd(r, .9, (110, 150, 210), lambda u: (640 - 200 * u, 1050 - 200 * u), .06, .5) + .5 * np.pad(cloth(r, .3, 300, 2500), (0, int(.9 * R) - int(.3 * R))))
    for i in (1, 2):
        # Sleeves.
        x = np.zeros(int(.7 * R))
        for k in range(4):
            add(x, .05 * k, .7 * cloth(r, .22, 500 + 200 * k, 4200))
        add(x, .24, .8 * struck(r, 520 + 60 * i, WOOD, .02, .2, .8, .003))
        save("res_hand%d" % i, x)
    x = np.zeros(int(1.0 * R))
    for at, k in ((0, 1.), (.13, .5)):
        add(x, at, k * struck(r, 310, WOOD, .055, .4, 1.2, .004))
        add(x, at, k * .9 * boom(.35, 230, 95, .05))
    save("res_gavel", x)
    for i in (1, 2):
        q = rand(100 + i)
        x = np.zeros(int(1.3 * R))
        for k in range(9):
            add(x, .10 * q.rand(), (.5 + .5 * q.rand()) * boing(q, .9, 105 + 150 * q.rand(), -.45))
        add(x, 0, 1.2 * boom(.4, 170, 60, .07))
        add(x, .01, .8 * splash(q, .4, 200, 1700, .05))
        save("res_spring%d" % i, x)
    x = np.zeros(int(.7 * R))
    s = time(.12)
    add(x, 0, .5 * band(r.randn(len(s)), 250, 1600) * (s / .12) ** 2)
    add(x, .11, struck(r, 165, WOOD, .05, .4, 1.4, .008) + .7 * boom(.4, 180, 70, .05))
    add(x, .13, .35 * debris(r, WOOD, 700, 7, .4, np.zeros(10)))
    save("res_wall", x)
    # Under the rug, then all at once.
    x = np.zeros(int(.9 * R))
    add(x, 0, 1.3 * cloth(r, .16, 200, 2400))
    add(x, .12, struck(r, 210, WOOD, .03, .4, 1.6, .008) + .9 * boom(.4, 220, 70, .07))
    add(x, .13, .6 * splash(r, .3, 500, 3200, .03))
    save("res_grab", x)
    x = np.zeros(int(.6 * R))
    add(x, 0, .8 * cloth(r, .14, 300, 2200))
    add(x, .11, 1.1 * boom(.3, 210, 85, .05) + .7 * splash(r, .3, 300, 1500, .03))
    save("res_kick", x)
    x = np.zeros(int(1.6 * R))
    add(x, 0, 1.7 * boom(.8, 130, 38, .16))
    add(x, 0, .9 * splash(r, .7, 90, 900, .13))
    for k in range(7):
        add(x, .02 + .12 * r.rand(), .5 * boing(r, .9, 70 + 90 * r.rand(), .5))
    add(x, .05, .4 * creak(r, .5, 240, 170))
    save("res_sit", x)
    x = np.zeros(int(1.1 * R))
    add(x, 0, .9 * creak(r, .42, 300, 560))
    add(x, .34, struck(r, 190, IRON, .10, .6, 1.3, .005) + boom(.6, 200, 65, .08))
    add(x, .36, .7 * boing(r, .7, 150, -.4))
    save("res_bed", x)
    x = np.zeros(int(1.3 * R))
    add(x, 0, .8 * creak(r, 1.1, 180, 330))
    for k in range(5):
        add(x, .1 + .17 * k, .45 * boing(r, .6, 120 + 34 * k, -.3))
    add(x, .1, .5 * cloth(r, .9, 200, 1500))
    save("res_rise", x)
    x = np.zeros(int(.5 * R))
    add(x, 0, .7 * struck(r, 1750, IRON, .010, .12, .9, .002))
    add(x, .05, .5 * struck(r, 1250, IRON, .012, .15, .7, .002))
    s = time(.4)
    add(x, .06, .25 * np.sin(2 * np.pi * 100 * s) * np.exp(-s / .12))
    save("res_lamp", x)


if __name__ == "__main__":
    v.OUT = sys.argv[1]
    main()
