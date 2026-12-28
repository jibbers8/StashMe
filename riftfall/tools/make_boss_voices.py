#!/usr/bin/env python3
"""Synthesises the Head Chef, the Queen, the Caretaker, the loudspeakers and the flytraps. Nothing is recorded.

Usage: python3 make_boss_voices.py src/main/resources/assets/riftfall/sounds/boss   (needs numpy and ffmpeg)
"""
import sys

import numpy as np

import make_voices as v
from make_voices import CLAY, CONCRETE as STONE, IRON, R, WOOD, add, band, debris, grind, struck, swell, time

rand = np.random.RandomState
STEEL = (1, 2.76, 5.4, 8.93)
PAN = (1, 1.73, 2.61, 3.9, 5.1)


def save(name, x, q=3):
    # Most of what is big about these is low, and a laptop cannot play it. A little grit puts it where it can be heard.
    x = x / np.max(np.abs(x))
    v.save(name, np.tanh(x * 2.2), q)


def throat(r, seconds, pitch, vowel, rough=.35, breath=.25):
    """Something large with a mouth. pitch and vowel are curves over 0..1: the buzz it starts as, and where the mouth shapes it."""
    t = time(seconds)
    u = t / seconds
    f = pitch(u) * (1 + .03 * np.sin(2 * np.pi * 5.3 * t) + rough * .10 * np.interp(t, time(seconds)[::900], r.randn(len(t[::900]))))
    ph = np.cumsum(f) / R
    buzz = 2 * (ph % 1) - 1 + .6 * np.sign(np.sin(2 * np.pi * ph * .5)) * rough
    buzz += breath * r.randn(len(t))
    # Four windows, each with the mouth in one position, laid over one another.
    n = 10
    out = np.zeros_like(t)
    for i in range(n):
        c = (i + .5) / n
        w = np.maximum(0, 1 - np.abs(u - c) * n)
        w[u < .5 / n] = 1 if i == 0 else w[u < .5 / n]
        w[u > 1 - .5 / n] = 1 if i == n - 1 else w[u > 1 - .5 / n]
        a, b = vowel(c)
        out += w * (band(buzz, a * .8, a * 1.25, .25) + .6 * band(buzz, b * .85, b * 1.18, .2) + .25 * band(buzz, 40, 200))
    return out


def splash(r, seconds, low, high, fall):
    t = time(seconds)
    return band(r.randn(len(t)), low, high) * np.minimum(1, t / .004) * np.exp(-t / fall)


def boom(seconds, high, low, fall):
    t = time(seconds)
    f = low + (high - low) * np.exp(-t / .05)
    return np.sin(2 * np.pi * np.cumsum(f) / R) * np.exp(-t / fall) * np.minimum(1, t / .002)


def creak(r, seconds, start, stop):
    """A dry hinge: it sticks and lets go, faster as it turns faster."""
    x, at = np.zeros(int(seconds * R)), 0.
    while at < seconds * .92:
        u = at / seconds
        add(x, at, (.4 + .6 * r.rand()) * struck(r, start + (stop - start) * u + 40 * r.rand(), WOOD, .010, .05, .3, .001))
        at += .006 + .030 * abs(np.cos(u * 3.1)) * (.7 + .6 * r.rand())
    return x


def snap(r, big):
    # Wet leather, a rush of air, and the teeth meeting.
    x = np.zeros(int(.8 * R))
    t = time(.10)
    add(x, 0, .5 * band(r.randn(len(t)), 300, 2200) * (t / .10) ** 3)
    add(x, .095, 1.5 * boom(.4, 260 / big, 62 / big, .07))
    add(x, .095, 1.2 * splash(r, .25, 700, 5200, .012))
    for i in range(7):
        add(x, .097 + .012 * r.rand(), .5 * struck(r, (1500 + 900 * r.rand()) / big, WOOD, .012, .06, .5))
    add(x, .13, .28 * splash(r, .5, 250, 1300, .10))
    return x


def chef():
    r = rand(1)
    # Says everything through a full mouth.
    for i in (1, 2):
        q = rand(10 + i)
        x = np.zeros(int(1.2 * R))
        at = 0
        for k in range(3 + i):
            long = .16 + .14 * q.rand()
            f, a, b = 62 + 26 * q.rand(), 280 + 420 * q.rand(), 850 + 700 * q.rand()
            add(x, at, throat(q, long, lambda u: f * (1 - .25 * u), lambda u: (a * (1 + .5 * np.sin(u * 3)), b), .8) * swell(time(long), .02, .06))
            at += long + .03
        for k in range(5):
            add(x, q.rand() * .9, .25 * splash(q, .12, 300, 1600, .03))
        save("chef_say%d" % i, x)
    t = time(.7)
    save("chef_hurt", throat(r, .7, lambda u: 150 - 70 * u, lambda u: (700 - 250 * u, 1500 - 400 * u), .9) * swell(t, .01, .4) + .3 * splash(r, .7, 300, 2400, .08))
    t = time(1.9)
    x = throat(r, 1.9, lambda u: 48 + 46 * np.sin(np.pi * u ** .7), lambda u: (320 + 460 * np.sin(np.pi * u), 1000 + 500 * np.sin(np.pi * u)), 1., .5) * swell(t, .10, .7)
    x += .5 * band(r.randn(len(t)), 60, 420) * swell(t, .12, .9)
    save("chef_roar", x)
    x = np.zeros(int(.9 * R))
    add(x, 0, 1.2 * boom(.4, 210, 70, .06))
    add(x, 0, .8 * struck(r, 620, STEEL, .10, .8, 1.2, .004))
    add(x, .004, struck(r, 170, WOOD, .05, .3, 1, .008))
    save("chef_chop", x)
    for i in (1, 2):
        q = rand(20 + i)
        x = np.zeros(int(1.1 * R))
        add(x, 0, struck(q, 330 + 60 * i, PAN, .26, 1.1, .9, .003))
        add(x, 0, .6 * boom(.3, 260, 110, .04))
        save("chef_pan%d" % i, x)
    x = np.zeros(int(1.5 * R))
    # A steel cover coming off: rings, and goes on ringing as it turns away.
    t = time(1.5)
    wob = 1 + .5 * np.sin(2 * np.pi * (3 + 6 * t) * t)
    add(x, 0, struck(r, 520, STEEL, .55, 1.5, .3) * wob)
    add(x, 0, .5 * struck(r, 785, STEEL, .40, 1.5, .1))
    save("chef_lid", x)
    x = np.zeros(int(1.4 * R))
    add(x, 0, .6 * creak(r, .32, 260, 420))
    add(x, .30, 1.4 * boom(.6, 150, 45, .12))
    add(x, .30, struck(r, 128, IRON, .24, 1.0, 1.4, .010))
    add(x, .30, .9 * debris(r, IRON, 420, 12, .8, np.zeros(10)))
    add(x, .34, .5 * splash(r, 1., 80, 700, .30))
    save("chef_door", x)
    x = np.zeros(int(1.0 * R))
    for i in range(26):
        add(x, .62 * r.rand() ** .8, (.3 + .7 * r.rand()) * struck(r, 1300 + 2100 * r.rand(), STEEL, .025, .12, .3))
    add(x, .60, struck(r, 240, WOOD, .06, .3, 1, .01))
    save("chef_drawer", x)
    x = np.zeros(int(1.0 * R))
    for i in range(18):
        add(x, .16 * i / 18., .8 * struck(r, 900 + i * 95, STEEL, .07, .5, .5, .002))
        add(x, .16 * i / 18., .4 * splash(r, .2, 200, 1500, .02))
    save("chef_cutlery", x)
    x = np.zeros(int(1.1 * R))
    add(x, 0, .9 * splash(r, .4, 150, 1500, .10))
    add(x, .06, debris(r, STONE, 210, 22, .9, boom(.6, 140, 42, .13)))
    save("chef_dive", x)
    x = np.zeros(int(1.4 * R))
    add(x, 0, .8 * debris(r, STONE, 190, 20, .9, boom(.5, 120, 45, .10)))
    add(x, .06, 1.3 * snap(r, 1.7))
    save("chef_bite", x)


def queen():
    r = rand(2)

    def swarm(seconds, f, n, spread, wide=.9):
        t, x = time(seconds), 0
        for i in range(n):
            g = f * (1 + spread * r.randn()) * (1 + .03 * np.sin(2 * np.pi * (3 + 6 * r.rand()) * t + r.rand() * 6))
            x = x + (2 * ((np.cumsum(g) / R + r.rand()) % 1) - 1) * (.6 + .4 * np.sin(2 * np.pi * (1 + 5 * r.rand()) * t + r.rand() * 6))
        return band(x, f * .8, f * 9, .4)

    for i in (1, 2):
        t = time(1.1)
        # Vowels, in bees.
        x = swarm(1.1, 128 + 22 * i, 7, .012)
        w = .5 + .5 * np.sign(np.sin(2 * np.pi * (4.5 + i) * t + 1)) * .7
        y = band(x, 380, 900, .2) * w + band(x, 1200, 2300, .2) * (1.1 - w)
        save("queen_say%d" % i, (y + .25 * x) * swell(t, .05, .3))
    t = time(.5)
    save("queen_hurt", (swarm(.5, 210, 5, .03) + .5 * band(r.randn(len(t)), 1500, 6000)) * swell(t, .005, .35))
    t = time(1.8)
    x = swarm(1.8, 96, 10, .02) * swell(t, .15, .8)
    f = 380 + 820 * np.sin(np.pi * np.minimum(1, t / 1.5)) ** .6
    x = x + .55 * np.sin(2 * np.pi * np.cumsum(f * (1 + .02 * np.sign(np.sin(2 * np.pi * 31 * t)))) / R) * swell(t, .08, .8) * x.std() * 2
    save("queen_scream", x)
    t = time(1.3)
    save("queen_swarm", swarm(1.3, 215, 11, .05) * np.minimum(1, t / .03) * np.exp(-t / .42))
    # Everything going round in her stops going round.
    t = time(2.4)
    f = 210 * np.exp(-t / .75) + 14
    ph = np.cumsum(f) / R
    x = (2 * (ph % 1) - 1) * swell(t, .01, .8) + .5 * np.sin(2 * np.pi * ph * 3.02)
    x = band(x, 60, 1600) * np.exp(-t / 1.4)
    add(x, 0, .9 * np.sign(np.sin(2 * np.pi * 1000 * time(.16))) * swell(time(.16), .002, .01) * .3)
    add(x, 0, .8 * struck(r, 95, IRON, .10, .5, 1.6, .012))
    for k in range(4):
        add(x, 1.0 + k * .21, .35 * struck(r, 1500 - k * 90, IRON, .02, .1, .4))
    save("queen_crash", x)
    # And off it goes again.
    x = np.zeros(int(1.5 * R))
    for i, k in enumerate((1, 1.5, 1.25, 2, 1.5, 3)):
        s = time(.11)
        add(x, .02 + i * .10, .45 * np.sign(np.sin(2 * np.pi * 330 * k * s)) * swell(s, .003, .05))
    s = time(1.3)
    ph = np.cumsum(30 + 190 * (s / 1.3) ** 1.6) / R
    add(x, .15, .9 * band(2 * (ph % 1) - 1, 60, 1800) * swell(s, .5, .25))
    save("queen_boot", x)
    s = time(.22)
    save("queen_blip", np.sign(np.sin(2 * np.pi * 880 * s)) * np.exp(-s / .05) + .5 * struck(r, 1900, IRON, .012, .22, .5))
    x = np.zeros(int(.9 * R))
    s = time(.7)
    gate = (r.rand(len(s) // 260 + 1) > .45).repeat(260)[:len(s)]
    add(x, 0, (np.sign(np.sin(2 * np.pi * 100 * s)) * .5 + r.randn(len(s))) * gate * np.exp(-s / .20))
    add(x, 0, 1.6 * boom(.5, 190, 50, .10))
    save("queen_zap", x)
    x = np.zeros(int(1.0 * R))
    s = time(1.)
    add(x, 0, band(r.randn(len(s)), 60, 500) * swell(s, .3, .3) * (.6 + .4 * np.sin(2 * np.pi * 13 * s)))
    for i in range(12):
        add(x, .08 * i, .22 * struck(r, 260 + 200 * r.rand(), CLAY, .02, .1, .6))
    save("queen_cable", x)
    x = np.zeros(int(.6 * R))
    add(x, 0, .7 * struck(r, 480, STEEL, .05, .4, .8, .003))
    add(x, 0, boom(.4, 230, 70, .05))
    add(x, .01, .6 * debris(r, STONE, 480, 8, .4, np.zeros(10)))
    save("queen_stab", x)


def care():
    r = rand(3)
    x = np.zeros(int(1.3 * R))
    # Three times, on a good solid door, with the brass.
    for i in range(3):
        add(x, i * .23, struck(r, 118, WOOD, .060, .5, 1.2, .006) + .35 * struck(r, 760, IRON, .035, .5, .5) + .8 * boom(.5, 150, 62, .06))
    save("care_knock", x)
    x = np.zeros(int(1.7 * R))
    add(x, 0, .4 * struck(r, 900, IRON, .02, .2, .6))
    add(x, .12, creak(r, 1.35, 340, 640))
    save("care_door", x)
    for i in (1, 2):
        # A sash coming down.
        x = np.zeros(int(.7 * R))
        s = time(.16)
        add(x, 0, .5 * band(r.randn(len(s)), 400, 2600) * (s / .16) ** 1.4)
        add(x, .15, struck(r, 200 + 40 * i, WOOD, .04, .3, 1.2, .006))
        add(x, .152, .4 * debris(r, IRON, 900, 5, .3, np.zeros(10)))
        save("care_shut%d" % i, x)
    x = np.zeros(int(.8 * R))
    add(x, 0, struck(r, 520, IRON, .05, .4, .7))
    s = time(.7)
    add(x, .02, .5 * (np.sin(2 * np.pi * 100 * s) + .5 * np.sin(2 * np.pi * 200 * s) + .3 * np.sin(2 * np.pi * 700 * s)) * np.exp(-s / .22) * (.7 + .3 * np.sign(np.sin(2 * np.pi * 19 * s))))
    save("care_lamp", x)
    for i in (1, 2):
        # Its joists. There is very nearly a voice in it.
        q, long = rand(30 + i), 1.9 + .3 * i
        s = time(long)
        x = throat(q, long, lambda u: 41 + 17 * np.sin(np.pi * u) - 4 * i, lambda u: (230 + 160 * np.sin(2.6 * u + i), 620 + 260 * np.sin(3.4 * u)), .5, .3) * swell(s, .4, .9)
        x = x / np.abs(x).max() + .5 * creak(q, long, 150, 230) / 1.5
        save("care_groan%d" % i, x)
    x = np.zeros(int(1.5 * R))
    add(x, 0, 1.6 * boom(.9, 130, 34, .20))
    add(x, 0, struck(r, 88, STONE, .09, .5, 1.6, .02))
    add(x, .02, .9 * debris(r, STONE, 230, 30, 1.2, np.zeros(10)))
    save("care_slam", x)
    x = np.zeros(int(.6 * R))
    add(x, 0, .5 * struck(r, 1500, IRON, .02, .2, .4))
    add(x, .05, struck(r, 640, IRON, .03, .3, .7, .004))
    s = time(.3)
    add(x, .01, .5 * band(r.randn(len(s)), 1500, 7000) * swell(s, .03, .2))
    save("care_flap", x)


def rest():
    r = rand(4)
    t = time(2.6)
    x = band(r.randn(len(t)), 25, 130) * swell(t, .5, 1.) * (.7 + .3 * np.sin(2 * np.pi * 9 * t))
    x = x / np.abs(x).max() + .6 * grind(r, 2.6)[:len(t)] * swell(t, .4, .9)
    save("rumble", x)
    for i in (1, 2):
        q = rand(40 + i)
        x = np.zeros(int(1.0 * R))
        add(x, 0, 1.2 * boom(.5, 170, 60, .08))
        add(x, 0, .8 * debris(q, WOOD if i == 1 else IRON, 320, 14, .9, struck(q, 170, WOOD if i == 1 else IRON, .07, .4, 1.1, .008)))
        save("drop%d" % i, x)
    for i in (1, 2):
        save("snap%d" % i, snap(rand(50 + i), .95 + .2 * i))
    # Hinges it did not have when it was planted, opening.
    t = time(.9)
    x = .8 * creak(r, .8, 210, 300)
    y = np.zeros(int(.9 * R))
    add(y, 0, x)
    add(y, .1, .7 * throat(r, .7, lambda u: 52 + 18 * u, lambda u: (300 + 300 * u, 900 + 200 * u), .9, .6) * swell(time(.7), .2, .3))
    save("gape", y)
    # An announcement, with the words worn off it.
    for i in (1, 2, 3):
        q = rand(60 + i)
        x = np.zeros(int(2.0 * R))
        at = .05
        while at < 1.6:
            long = .10 + .13 * q.rand()
            f, a, b = 190 + 55 * q.rand(), 350 + 500 * q.rand(), 1100 + 1300 * q.rand()
            add(x, at, throat(q, long, lambda u: f * (1.04 - .1 * u), lambda u: (a, b * (1 + .2 * u)), .15, .06) * swell(time(long), .015, .04))
            at += long + (.02 if q.rand() < .75 else .14)
        x = band(np.tanh(x / np.abs(x).max() * 5), 480, 2900, .2)
        s = time(2.0)
        save("tannoy%d" % i, x + .03 * band(q.randn(len(s)), 500, 3000) * swell(s, .02, .1))
    x = np.zeros(int(1.4 * R))
    s = time(.9)
    add(x, 0, .8 * np.sin(2 * np.pi * np.cumsum(2100 + 500 * np.exp(-s / .2)) / R) * swell(s, .02, .3) * (r.rand(len(s) // 900 + 1) > .3).repeat(900)[:len(s)])
    add(x, 0, debris(r, IRON, 380, 18, 1.2, struck(r, 170, IRON, .14, .8, 1.4, .01)))
    save("tannoy_break", x)


if __name__ == "__main__":
    v.OUT = sys.argv[1]
    chef()
    queen()
    care()
    rest()
