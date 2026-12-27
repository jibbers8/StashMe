#!/usr/bin/env python3
"""Synthesises what the enemies sound like: small motors, tin, rubber, wet roots,
and things that were never meant to breathe. Nothing is recorded.

Usage: python3 make_voices.py src/main/resources/assets/riftfall/sounds/mob   (needs numpy and ffmpeg)
"""
import os
import subprocess
import sys
import tempfile
import wave

import numpy as np

R = 44100


def save(name, x, q=3):
    x = x - np.mean(x)
    x = x / np.max(np.abs(x)) * .85
    f = int(.03 * R)
    x[-f:] *= np.linspace(1, 0, f)
    p = os.path.join(tempfile.gettempdir(), "riftfall_%s.wav" % name)
    with wave.open(p, "wb") as w:
        w.setnchannels(1)
        w.setsampwidth(2)
        w.setframerate(R)
        w.writeframes((x * 32767).astype("<i2").tobytes())
    subprocess.check_call(["ffmpeg", "-y", "-loglevel", "error", "-i", p, "-map_metadata", "-1", "-fflags", "+bitexact", "-flags:a", "+bitexact",
                           "-c:a", "libvorbis", "-q:a", str(q), "%s/%s.ogg" % (OUT, name)])


def time(seconds):
    return np.arange(int(seconds * R)) / R


def band(x, low, high, soft=.35):
    """Keeps what lies between two pitches, falling away gently on either side."""
    f = np.fft.rfft(x)
    hz = np.maximum(1, np.fft.rfftfreq(len(x), 1 / R))
    k = 1 / (1 + (low / hz) ** (2 / soft)) / (1 + (hz / high) ** (2 / soft))
    return np.fft.irfft(f * k, len(x))


def swell(t, up, down):
    return np.minimum(1, t / up) * np.minimum(1, np.maximum(0, (t[-1] - t) / down))


def add(x, at, y):
    i = int(at * R)
    n = min(len(y), len(x) - i)
    if n > 0:
        x[i:i + n] += y[:n]


def struck(r, base, ratios, ring, seconds, noise=.3, click=.002):
    """Something hard hit once. The ratios decide what it is made of."""
    t = time(seconds)
    x = np.zeros_like(t)
    for i, k in enumerate(ratios):
        x += np.sin(2 * np.pi * base * k * t + r.rand() * 6) * np.exp(-t * (1 + i * .55) / ring) / (1 + i * .5)
    x += noise * r.randn(len(t)) * np.exp(-t / click)
    return x * np.minimum(1, t / .0008)


IRON = (1, 1.52, 2.41, 3.33, 4.17, 5.86)
TIN = (1, 1.34, 1.91, 2.63, 3.4, 4.9)
CONCRETE = (1, 1.7, 2.9)
WOOD = (1, 2.1, 3.6)
CLAY = (1, 1.46, 2.2, 3.1)


def tone(t, hz, wobble=0., rate=5.):
    """A pitch that may move: hz is a number or one for every moment."""
    f = np.broadcast_to(np.asarray(hz, float), t.shape) * (1 + wobble * np.sin(2 * np.pi * rate * t))
    return 2 * np.pi * np.cumsum(f) / R


def buzz(phase, bright=.8, n=14):
    """Something with a reed or a small engine in it."""
    return sum(np.sin(phase * k) * bright ** k / k ** .6 for k in range(1, n + 1))


def glide(t, *points):
    """Straight lines between (moment, value) pairs."""
    return np.interp(t, [p[0] for p in points], [p[1] for p in points])


def formant(x, *peaks):
    """Shapes a buzz into something with a mouth."""
    return sum(a * band(x, f * .86, f * 1.16, .12) for f, a in peaks)


def scatter(r, seconds, count, one, lean=1.):
    """Many small things, more of them early on if lean is above 1. one(r, 0 to 1) makes each."""
    x = np.zeros(len(time(seconds + .3)))
    for k in range(count):
        at = r.rand() ** lean
        add(x, at * seconds, one(r, at))
    return x


def hiss(r, t, low, high):
    return band(r.randn(len(t)), low, high)


def grind(r, seconds):
    # Concrete being moved from below.
    t = time(seconds)
    rough = np.repeat(r.rand(len(t) // 700 + 1), 700)[:len(t)]
    x = band(r.randn(len(t)) * (rough ** 2 + .1), 70, 750) * swell(t, .06, seconds * .4)
    for _ in range(int(seconds * 22)):
        add(x, r.rand() * seconds * .8, .10 * struck(r, 300 + r.rand() * 700, CONCRETE, .012, .06))
    return x


def debris(r, kind, base, count, seconds, first):
    x = np.zeros(int(seconds * R))
    add(x, 0, first)
    for i in range(count):
        at = .02 + seconds * .75 * r.rand() ** 1.8
        add(x, at, (.5 - .4 * at / seconds) * struck(r, base * (1 + r.rand() * 2.4), kind, .016 + .02 * r.rand(), .14, .5))
    return x


def rubber(r, seconds, low, high):
    # A hand on a balloon: it catches, lets go, and catches a little higher.
    t = time(seconds)
    f = glide(t, (0, low), (seconds * .5, high), (seconds, low * 1.2)) * (1 + .10 * np.sign(np.sin(2 * np.pi * 17 * t)) * r.rand())
    grip = .35 + .65 * (np.sin(2 * np.pi * (11 + 8 * r.rand()) * t) > -.3)
    return band(buzz(tone(t, f, .04, 31), .75, 9), 250, 4200) * grip * swell(t, .03, .08)


def croak(r, seconds, pitch):
    # A wide wet throat opening and shutting forty times a second, inside a tin box.
    t = time(seconds)
    f = glide(t, (0, pitch * .8), (seconds * .3, pitch * 1.25), (seconds, pitch * .7))
    pulse = np.maximum(0, np.sin(tone(t, f * .22))) ** 3
    x = formant(buzz(tone(t, f * 2), .85) + .4 * r.randn(len(t)), (330, 1), (820, .7), (1900, .22)) * pulse
    return (x + .10 * hiss(r, t, 90, 500) * pulse) * swell(t, .03, .12)


def rotors(r, seconds, pitch, effort):
    # Four small motors that do not agree, and one bee that does not care.
    t = time(seconds)
    f = pitch * glide(t, (0, 1), (seconds * .4, 1 + effort), (seconds, 1 - effort * .2))
    x = sum(buzz(tone(t, f * k, .012, 7 + 3 * r.rand()), .72, 8) for k in (1, 1.013, 1.49, 1.507)) / 4
    return (band(x, 140, 3600) + .10 * hiss(r, t, 1500, 7000) * (.6 + .4 * np.sin(tone(t, f * .5)))) * swell(t, seconds * .15, seconds * .3)


def leaves(r, seconds, count):
    def leaf(q, at):
        t = time(.03 + .05 * q.rand())
        return (.4 + .6 * q.rand()) * hiss(q, t, 1800 + 2600 * q.rand(), 9000) * np.exp(-t / .018)
    t = time(seconds + .3)
    x = scatter(r, seconds, count, leaf, 1.2)[:len(t)]
    return x + .12 * hiss(r, t[:len(x)], 700, 5000) * swell(t[:len(x)], .1, .4)


def growl(r, seconds, pitch):
    # The hedge has a chest now.
    t = time(seconds)
    f = pitch * glide(t, (0, .85), (seconds * .35, 1.2), (seconds, .7)) * (1 + .05 * np.repeat(r.randn(len(t) // 500 + 1), 500)[:len(t)])
    x = formant(buzz(tone(t, f), .9, 18) * (.55 + .45 * np.sin(tone(t, f * .5))), (190, 1), (480, .7), (1150, .3))
    return (x * 1.4 + .35 * hiss(r, t, 120, 900) * (.5 + .5 * np.sin(tone(t, f)))) * swell(t, .08, seconds * .4)


def drops(r, seconds, count, low, high):
    def drop(q, at):
        t = time(.03 + .06 * q.rand())
        f = low + (high - low) * q.rand()
        return (.3 + .7 * q.rand()) * np.sin(2 * np.pi * (f * t + f * 4 * t * t)) * np.sin(np.pi * t / t[-1])
    return scatter(r, seconds, count, drop, 1.3)


def voice(r, seconds, pitch, syllables):
    """Somebody on the end of a line: vowels, no words, a narrow speaker."""
    t = time(seconds)
    x = np.zeros(len(t))
    vowels = ((700, 1150), (430, 1900), (320, 2250), (500, 900), (560, 1700))
    step = seconds / syllables
    for k in range(syllables):
        u = time(step * (.7 + .25 * r.rand()))
        a, b = vowels[r.randint(5)]
        f = pitch * (1.18 - .32 * k / syllables + .12 * r.rand())
        y = formant(buzz(tone(u, f, .02), .88, 24), (a, 1), (b, .6), (2700, .2)) * swell(u, .02, .05)
        add(x, k * step, y / max(1e-6, np.abs(y).max()))
    return np.tanh(2.2 * band(x, 380, 3000, .2)) + .02 * hiss(r, t, 500, 3000)


# ---- what is met on the way in

def tick(r):
    x = np.zeros(int(.5 * R))
    for k in range(5):
        add(x, k * .085, (.7 + .3 * (k % 2)) * struck(r, 1900 + 500 * (k % 2), TIN, .012, .06, .8, .0015))
    return x


def coins(r):
    return scatter(r, .7, 22, lambda q, at: (1 - .7 * at) * struck(q, 2600 + 2600 * q.rand(), TIN, .05 + .05 * q.rand(), .25, .3), 1.7)


def clamp(r):
    x = np.zeros(int(.5 * R))
    add(x, 0, .5 * struck(r, 900, TIN, .02, .1, 1))
    add(x, .045, struck(r, 330, IRON, .07, .4, 1.2, .005))
    add(x, .06, .5 * struck(r, 1250, TIN, .04, .3, .3))
    return x


def slot(r):
    # The flap of a letterbox: open, and shut twice.
    x = np.zeros(int(.6 * R))
    t = time(.1)
    add(x, 0, .3 * hiss(r, t, 900, 5000) * np.sin(np.pi * t / .1))
    for at, k in ((.10, 1), (.19, .5), (.24, .25)):
        add(x, at, k * struck(r, 520, TIN, .035, .25, 1.1, .004))
    return x


def paper(r):
    t = time(.5)
    return hiss(r, t, 1500, 9000) * np.exp(-t / .16) * (.4 + r.rand(len(t) // 900 + 1).repeat(900)[:len(t)]) + .5 * leaves(r, .2, 16)[:len(t)]


def inflate(r):
    # Three breaths, each higher than the last.
    x = np.zeros(int(1.5 * R))
    for k in range(3):
        t = time(.42)
        add(x, k * .46, (hiss(r, t, 500 + 300 * k, 2600 + 700 * k) + .5 * rubber(r, .42, 330 + 160 * k, 520 + 220 * k)) * swell(t, .1, .15))
    return x


def letgo(r):
    t = time(1.5)
    f = glide(t, (0, 210), (.5, 330), (1.5, 90)) * (1 + .22 * np.sin(2 * np.pi * 6 * t))
    lips = np.sign(np.sin(tone(t, f))) * (.6 + .4 * np.sin(tone(t, f * .5)))
    return (band(lips, 260, 3200) + .5 * hiss(r, t, 1200, 6000)) * swell(t, .02, .6)


def pop(r):
    t = time(.35)
    return r.randn(len(t)) * np.exp(-t / .006) * 2 + hiss(r, t, 90, 700) * np.exp(-t / .05) * 2 + rubber(r, .35, 700, 300) * np.exp(-t / .07)


def canopy(r):
    # An umbrella going up: cloth, then the ribs.
    x = np.zeros(int(.6 * R))
    t = time(.35)
    add(x, 0, 2.2 * hiss(r, t, 90, 900) * np.minimum(1, t / .03) * np.exp(-t / .06))
    add(x, .05, struck(r, 640, TIN, .02, .12, .8))
    add(x, .07, .8 * hiss(r, t, 1200, 6000) * np.exp(-t / .03))
    return x


def skitter(r):
    return scatter(r, .28, 9, lambda q, at: (.5 + .5 * q.rand()) * struck(q, 700 + 900 * q.rand(), WOOD, .010, .05, .7, .002))


def hum(r):
    t = time(1.3)
    x = sum(a * np.sin(tone(t, 50 * k, .002)) for k, a in ((1, .8), (2, 1), (3, .4), (4, .5), (6, .3), (9, .15)))
    x = x * (1 + .5 * (np.sin(tone(t, 12.5)) > .2)) * swell(t, .15, .5) + .15 * hiss(r, t, 200, 2000) * swell(t, .1, .4)
    add(x, .02, .9 * struck(r, 150, TIN, .05, .3, 1))
    return x


def drop(r):
    # Your purchase.
    x = np.zeros(int(.9 * R))
    for at, k, f in ((0, .4, 900), (.16, 1, 260), (.27, .6, 330), (.40, .35, 420), (.49, .2, 460)):
        add(x, at, k * struck(r, f, TIN, .05, .3, .9, .006))
    return x


def beep(r):
    # One pulse of a crossing, and the paper cone it comes out of.
    x = np.zeros(int(.5 * R))
    for k in range(2):
        t = time(.13)
        add(x, k * .16, band(np.sign(np.sin(tone(t, 880))) + .4 * np.sin(tone(t, 1760)), 600, 3600) * swell(t, .004, .02))
    return x


def roots(r):
    return scatter(r, .5, 18, lambda q, at: struck(q, 130 + 260 * q.rand(), WOOD, .02, .09, 1.4, .006) * (.3 + .7 * q.rand())) + .4 * leaves(r, .5, 20)


# ---- on the line and in the park

def freewheel(r):
    x, at, gap = np.zeros(int(1.2 * R)), 0, .022
    while at < 1.1:
        add(x, at, (1 - .6 * at) * struck(r, 3100 + 300 * r.rand(), TIN, .006, .03, .7, .001))
        at += gap
        gap *= 1.045
    return x


def brake(r):
    t = time(.7)
    f = glide(t, (0, 1750), (.2, 2100), (.7, 1500))
    return band(buzz(tone(t, f, .015, 38), .5, 4), 900, 7000) * swell(t, .05, .3) + .5 * hiss(r, t, 300, 2500) * swell(t, .02, .5)


def crash(r):
    x = np.zeros(int(1.1 * R))
    for at, k, f in ((0, 1, 190), (.05, .6, 520), (.11, .5, 740), (.22, .4, 330), (.31, .2, 610)):
        add(x, at, k * struck(r, f, IRON, .10, .5, 1, .006))
    add(x, .3, .3 * freewheel(r))
    return x


def spit(r):
    t = time(.35)
    return hiss(r, t, 200, 1500) * np.exp(-t / .05) * 1.5 + np.sin(tone(t, glide(t, (0, 520), (.12, 150), (.35, 90)))) * np.exp(-t / .07)


def charge(r):
    # A whine that ought to have stopped.
    t = time(1.6)
    f = glide(t, (0, 260), (1.5, 1900), (1.6, 2100))
    crackle = hiss(r, t, 2000, 9000) * (r.rand(len(t) // 400 + 1).repeat(400)[:len(t)] > .7)
    return band(buzz(tone(t, f, .01, 23), .55, 5), 200, 7000) * glide(t, (0, .15), (1.4, 1), (1.6, 0)) + .5 * crackle * glide(t, (0, 0), (1.5, 1), (1.6, 0))


def zap(r):
    u, t = time(.03), time(.8)
    x = scatter(r, .5, 26, lambda q, at: (1 - at) * hiss(q, u, 900, 11000) * np.exp(-u / .004) * 2.5, 1.8)
    return x[:len(t)] + .8 * band(np.sign(np.sin(tone(t, 100))), 90, 2400)[:len(x)] * np.exp(-t / .16)


def ooze(r):
    return drops(r, .6, 16, 110, 340) + .10 * hiss(r, time(.6 + .3), 150, 700) * swell(time(.6 + .3), .2, .4)


def drawer(r):
    x = np.zeros(int(.65 * R))
    t = time(.32)
    add(x, 0, hiss(r, t, 180, 1600) * (.6 + .4 * np.sign(np.sin(2 * np.pi * 44 * t))) * swell(t, .03, .05))
    add(x, .31, 1.3 * struck(r, 270, TIN, .05, .3, 1.2, .005))
    return x


# ---- below

def lid(r):
    # Thirty kilos of iron, let fall an inch.
    x = np.zeros(int(.8 * R))
    add(x, 0, struck(r, 168, IRON, .13, .7, 1.4, .006))
    add(x, .035, .6 * struck(r, 251, IRON, .08, .5, .6))
    return x


def settle(r):
    x, at, gap = np.zeros(int(1.6 * R)), 0, .19
    while gap > .012:
        add(x, at, (.35 + 3 * gap) * struck(r, 215 + 30 * r.rand(), IRON, .06, .3, .7, .004))
        at += gap
        gap *= .87
    return x


def claws(r):
    return scatter(r, .22, 7, lambda q, at: struck(q, 1500 + 1400 * q.rand(), CLAY, .010, .05, .6, .002))


def rush(r):
    # Water, coming, inside a pipe.
    t = time(1.1)
    x = hiss(r, t, 120, 1300) * glide(t, (0, 0), (.75, 1), (1.1, 0)) + .5 * hiss(r, t, 1500, 8000) * glide(t, (0, 0), (.8, 1), (1.1, 0))
    return x + .4 * np.sin(tone(t, glide(t, (0, 90), (.8, 210), (1.1, 160)), .03, 9)) * swell(t, .2, .3)


def flex(r):
    # Corrugated hose, bent.
    n = 26 + r.randint(10)
    x = np.zeros(int(.6 * R))
    for k in range(n):
        add(x, .45 * (k / n) ** (1 + .5 * r.rand()), (.4 + .6 * np.sin(np.pi * k / n)) * struck(r, 420 + 12 * k, CLAY, .008, .04, 1, .002))
    return x


def heart(r):
    # The monitor, and what it is attached to.
    x = np.zeros(int(.9 * R))
    for at, k in ((0, 1), (.21, .7)):
        t = time(.2)
        add(x, at, 1.6 * k * np.sin(tone(t, glide(t, (0, 78), (.2, 42)))) * np.exp(-t / .06) * np.minimum(1, t / .006))
    t = time(.11)
    add(x, .02, .22 * np.sin(tone(t, 988)) * swell(t, .004, .03))
    return x


def breath(r):
    t = time(1.2)
    x = formant(r.randn(len(t)), (520, 1), (1250, .7), (2600, .3)) * glide(t, (0, 0), (.4, 1), (.55, .1), (.75, .7), (1.2, 0))
    return x + .5 * formant(buzz(tone(t, 142, .03), .8, 16), (450, 1), (1000, .5)) * glide(t, (0, 0), (.6, 0), (.8, 1), (1.2, 0))


def flatline(r):
    t = time(1.4)
    return .5 * np.sin(tone(t, 988)) * swell(t, .01, .5) + .8 * hiss(r, t, 200, 1100) * np.exp(-t / .2)


def lamp(r):
    # A tube catching.
    x = np.zeros(int(1.2 * R))
    for at in (0, .10, .26, .31):
        add(x, at, .5 * struck(r, 2100, CLAY, .012, .06, 1, .002))
    t = time(.8)
    add(x, .32, band(np.sign(np.sin(tone(t, 100))) + .5 * np.sin(tone(t, 200)), 180, 3000) * swell(t, .02, .5))
    return x


def sweep(r):
    t = time(.6)
    return hiss(r, t, 140, 1300) * np.exp(-((t - .24) / .10) ** 2) * 2 + .3 * band(np.sign(np.sin(tone(t, 100))), 180, 2200) * np.exp(-((t - .24) / .13) ** 2)


def pipes(r):
    # Old plumbing, about to do something.
    t = time(1.3)
    f = glide(t, (0, 96), (.5, 128), (1.3, 88)) * (1 + .02 * r.rand())
    x = formant(buzz(tone(t, f, .05, 11), .9, 16), (260, 1), (610, .6), (1400, .25)) * swell(t, .15, .5)
    for k in range(5):
        add(x, .1 + .2 * k + .06 * r.rand(), .7 * struck(r, 300 + 90 * r.rand(), IRON, .03, .2, .8))
    return x


def splash(r):
    t = time(1.1)
    return hiss(r, t, 250, 5000) * np.minimum(1, t / .015) * np.exp(-t / .20) * 1.4 + .8 * drops(r, .8, 26, 260, 900)[:len(t)]


def tub(r):
    x = np.zeros(int(.9 * R))
    add(x, 0, struck(r, 118, IRON, .22, .85, 1, .007))
    add(x, .02, .4 * struck(r, 410, TIN, .06, .4, .6))
    return x


def clank(r):
    x = np.zeros(int(1.1 * R))
    add(x, 0, struck(r, 210, IRON, .30, 1.0, .8, .006))
    add(x, .05, .5 * struck(r, 334, IRON, .16, .6, .5))
    add(x, .13, .3 * struck(r, 290, IRON, .12, .5, .5))
    return x


def gust(r):
    t = time(.7)
    return hiss(r, t, 160, 1700) * np.minimum(1, t / .025) * np.exp(-t / .17)


# How many takes of each, so that a room full of one thing does not sound like one thing.
TAKES = [(tick, 2), (coins, 1), (clamp, 2), (slot, 2), (paper, 1), (inflate, 1), (letgo, 1), (pop, 1), (canopy, 2), (skitter, 2), (hum, 1), (drop, 2), (beep, 1),
         (roots, 2), (freewheel, 1), (brake, 1), (crash, 1), (spit, 2), (charge, 1), (zap, 2), (ooze, 2), (drawer, 2), (lid, 2), (settle, 1), (claws, 2), (rush, 1),
         (flex, 2), (heart, 1), (breath, 2), (flatline, 1), (lamp, 2), (sweep, 1), (pipes, 2), (splash, 1), (tub, 1), (clank, 1), (gust, 1),
         ("rubber", lambda r: rubber(r, .5, 420 + 200 * r.rand(), 900 + 300 * r.rand()), 2),
         ("buzz", lambda r: rotors(r, .7 + .3 * r.rand(), 190 + 30 * r.rand(), .12), 3),
         ("dive", lambda r: rotors(r, .55, 230, .9), 1),
         ("croak", lambda r: croak(r, .42 + .3 * r.rand(), 150 + 50 * r.rand()), 3),
         ("leaves", lambda r: leaves(r, .6, 60), 2),
         ("growl", lambda r: growl(r, 1 + .3 * r.rand(), 62 + 8 * r.rand()), 2),
         ("bars", lambda r: debris(r, IRON, 380, 16, 1.1, struck(r, 240, IRON, .14, .7, .8, .005)), 1),
         ("line", lambda r: voice(r, .75 + .3 * r.rand(), 185 + 20 * r.rand(), 4 + r.randint(3)), 3),
         ("grind", lambda r: grind(r, .8 + .3 * r.rand()), 2),
         ("shatter", lambda r: debris(r, CLAY, 420, 26, 1.0, struck(r, 130, CONCRETE, .06, .4, 1.2, .02)), 1),
         ("chain", lambda r: scatter(r, .55, 13, lambda q, at: (.4 + .6 * q.rand()) * struck(q, 700 + q.rand() * 900, IRON, .03, .2, .4), 1.2), 2)]


def main():
    for k, take in enumerate(TAKES):
        name, make, n = take if len(take) == 3 else (take[0].__name__, take[0], take[1])
        for i in range(1, n + 1):
            save("%s%d" % (name, i) if n > 1 else name, make(np.random.RandomState(k * 10 + i)))


if __name__ == "__main__":
    OUT = sys.argv[1]
    main()
