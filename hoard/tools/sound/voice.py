"""Throats. Folds that open and shut (unevenly, if roughened), wind through them, and a tube in front whose length is the size of the beast.

A man's tube is .17 m and size 1; its own notes lie at 500, 1500, 2500... A dragon's is two metres."""
import numpy as np
from synth import *

VOWELS = {'a': (730, 1090, 2440, 3400), 'o': (570, 840, 2410, 3300), 'u': (310, 870, 2240, 3200), 'i': (280, 2290, 3010, 3700), 'e': (530, 1840, 2480, 3500), 'A': (660, 1720, 2410, 3500),
          'r': (490, 1350, 1690, 3300), 'n': (280, 1300, 2500, 3300), 'O': (450, 700, 2300, 3200), 'h': (600, 1300, 2400, 3400)}


def folds(r, f, jitter=.01, shimmer=.06, rough=0., sub=0., press=.6):
    """The sound at the throat itself. rough: how unlike each beat is to the last. sub: every second beat weaker, which is what a growl is. press: small is hard and bright, large soft."""
    m = len(f)
    drift = np.interp(np.arange(m), np.arange(0, m + 400, 200), r.normal(0, 1, len(np.arange(0, m + 400, 200))))
    ph = np.cumsum(f * (1 + jitter * drift)) / SR
    k = ph.astype(int)
    p = ph - k
    c = k.max() + 3
    beat = 1 + r.normal(0, shimmer, c) + rough * r.uniform(-1, .6, c)
    beat[1::2] *= 1 - sub
    if rough > .4:
        beat[2::3] *= 1 - (rough - .4)
    te = press
    tp = te * .72
    al = 3.2
    open_ = np.exp(al * (p / te - 1)) * np.sin(np.pi * p / tp)
    at_te = np.sin(np.pi * te / tp)
    y = np.where(p < te, open_, at_te * np.exp(-(p - te) / .025))
    gate = np.where(p < te, np.sin(np.pi * np.minimum(1, p / te)), 0)
    return y * np.maximum(0, beat[k]), gate


def tube(x, vowels, size, wide=1., step=96):
    """The tube: four or five of its own notes, moving from one shape to the next."""
    fs = np.array([VOWELS[v] for _, v in vowels], float) / size
    at = [u for u, _ in vowels]
    m = len(x)
    y = x
    for j in range(4):
        c = np.interp(np.linspace(0, 1, m // step + 1), at, fs[:, j])
        bw = (60 + .055 * fs[0, j]) * wide / size ** .35
        out, z = np.empty(m), np.zeros(2)
        for i in range(0, m, step):
            f = min(c[i // step], SR * .42)
            p = np.exp(-np.pi * bw * (1 + j * .35) / SR)
            a1, a2 = -2 * p * np.cos(2 * np.pi * f / SR), p * p
            out[i:i + step], z = signal.lfilter([1 + a1 + a2], [1, a1, a2], y[i:i + step], zi=z)
        y = out
    return y


def say(r, sec, pitch, vowels, loudness, size=1., rough=0., sub=0., breath=.1, press=.6, jitter=.012, wide=1., flutter=0., push=1.4, bright=0., tear=0.):
    """A voice. pitch and loudness are (fraction, value) points; vowels (fraction, letter)."""
    f = curve(sec, *pitch) if len(pitch) > 2 else np.linspace(pitch[0][1], pitch[-1][1], n(sec))
    a = np.interp(np.linspace(0, 1, n(sec)), *zip(*loudness))
    if flutter:  # the upper folds, slapping at 20 to 40 a second
        a = a * (1 - flutter * wander(r, sec, 34 / size ** .3))
    g, open_ = folds(r, f, jitter, .05, rough, sub, press)
    g = g / (g.std() + 1e-9)
    w = high(white(r, sec), 300 / size, 1) * (.35 + .65 * open_)
    y = tube((g * (1 - breath) + w * breath * 1.2) * a, vowels if len(vowels) > 1 else [(0, vowels[0][1]), (1, vowels[0][1])], size, wide)
    y = np.diff(y, prepend=0)  # lips
    y /= np.abs(y).max() + 1e-9
    if bright:
        y = shelf(y, 2500, bright)
    y = drive(y, push)
    if tear:  # wind torn by the folds: noise let out only while the voice is loud, beat for beat, which is the rasp in a roar
        z = band(white(r, sec), 1300 / size ** .35, 9000, 1) * np.abs(y) ** .7 * (.4 + .6 * wander(r, sec, 60))
        y = y + tear * 1.6 * z / (z.std() + 1e-9) * y.std()
    return y


def hiss(r, sec, vowel, loudness, size=1., wide=1.6):
    """Breath with no voice in it."""
    a = np.interp(np.linspace(0, 1, n(sec)), *zip(*loudness))
    y = tube(white(r, sec) * a, [(0, vowel), (1, vowel)], size, wide)
    y = np.diff(y, prepend=0)
    return y / (np.abs(y).max() + 1e-9)
