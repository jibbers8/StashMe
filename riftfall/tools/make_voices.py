#!/usr/bin/env python3
"""Synthesises what the enemies sound like: stone, clay, iron, wood, breath and water. Nothing is recorded.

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
STONE = (1, 1.7, 2.9)
WOOD = (1, 2.1, 3.6)
CLAY = (1, 1.46, 2.2, 3.1)


def wheeze(r, seconds, reed):
    # In through a leather valve, then out past something loose.
    t = time(seconds)
    x = band(r.randn(len(t)), 500, 2600) * swell(t, seconds * .55, seconds * .35)
    flap = np.sign(np.sin(2 * np.pi * (reed + 9 * np.sin(t * 13)) * t))
    x += .30 * band(flap, reed, reed * 7) * swell(t, seconds * .4, seconds * .3) * (.6 + .4 * np.sin(2 * np.pi * 7 * t))
    return x


def grind(r, seconds):
    t = time(seconds)
    rough = np.repeat(r.rand(len(t) // 700 + 1), 700)[:len(t)]
    x = band(r.randn(len(t)) * (rough ** 2 + .1), 70, 750) * swell(t, .06, seconds * .4)
    for _ in range(int(seconds * 22)):
        add(x, r.rand() * seconds * .8, .10 * struck(r, 300 + r.rand() * 700, STONE, .012, .06))
    return x


def debris(r, kind, base, count, seconds, first):
    x = np.zeros(int(seconds * R))
    add(x, 0, first)
    for i in range(count):
        at = .02 + seconds * .75 * r.rand() ** 1.8
        add(x, at, (.5 - .4 * at / seconds) * struck(r, base * (1 + r.rand() * 2.4), kind, .016 + .02 * r.rand(), .14, .5))
    return x


def main():
    r = np.random.RandomState
    for i in (1, 2):
        save("wheeze%d" % i, wheeze(r(i), .8 + .25 * i, 95 + 22 * i))
        save("grind%d" % i, grind(r(10 + i), .7 + .2 * i))
    # One stopped organ pipe with a slow mouth.
    q, t = r(3), time(1.5)
    x = sum(a * np.sin(2 * np.pi * 294 * k * t + .02 * np.sin(2 * np.pi * 5 * t) * k) for k, a in ((1, 1), (2, .10), (3, .38), (5, .12), (7, .05)))
    x = x * np.minimum(1, t / .07) * np.minimum(1, (1.5 - t) / .7) + .5 * band(q.randn(len(t)), 700, 4000) * (np.exp(-t / .06) + .10 * np.minimum(1, (1.5 - t) / .7))
    save("pipe", x)
    for i in (1, 2, 3):
        save("clink%d" % i, struck(r(20 + i), 1250 + 330 * i, IRON, .045, .3, .5))
    q = r(30)
    x = np.zeros(int(1.1 * R))
    add(x, 0, struck(q, 210, IRON, .30, 1.0, .8, .006))
    add(x, .05, .5 * struck(q, 334, IRON, .16, .6, .5))
    add(x, .13, .3 * struck(q, 290, IRON, .12, .5, .5))
    save("clank", x)
    # An iron wheel over flags: the joints go by underneath.
    q, t = r(31), time(1.1)
    x = band(q.randn(len(t)), 45, 380) * swell(t, .1, .4)
    for k in range(9):
        add(x, .04 + k * .11, .32 * struck(q, 160 + q.rand() * 60, IRON, .03, .15, .6, .004))
    save("rumble", x)
    q, t = r(32), time(.7)
    save("gust", band(q.randn(len(t)), 160, 1700) * np.minimum(1, t / .025) * np.exp(-t / .17))
    q = r(33)
    save("shatter", debris(q, CLAY, 420, 26, 1.0, struck(q, 130, STONE, .06, .4, 1.2, .02)))
    q = r(34)
    first = struck(q, 190, WOOD, .04, .3, 1.4, .012)
    save("splinter", debris(q, WOOD, 520, 14, .7, first))
    save("knock", struck(r(35), 205, WOOD, .035, .22, .8, .003))
    for i in (1, 2):
        q = r(40 + i)
        x = np.zeros(int(.9 * R))
        for k in range(9):
            t = time(.05 + .07 * q.rand())
            low = 150 + 260 * q.rand()
            add(x, .07 * k + .04 * q.rand(), np.sin(2 * np.pi * (low * t + low * 5 * t * t)) * np.sin(np.pi * t / t[-1]) * (.5 + .5 * q.rand()))
        save("gurgle%d" % i, x + .06 * band(q.randn(len(x)), 200, 900) * swell(time(.9), .2, .3))
    for i in (1, 2):
        q = r(50 + i)
        x = np.zeros(int(.8 * R))
        for k in range(13):
            add(x, .55 * q.rand() ** 1.2, (.4 + .6 * q.rand()) * struck(q, 700 + q.rand() * 900, IRON, .03, .2, .4))
        save("chain%d" % i, x)


if __name__ == "__main__":
    OUT = sys.argv[1]
    main()
