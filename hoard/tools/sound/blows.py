"""Blows: swings, what they strike, shields, breaking, bows. Each is laid in layers: the knock, the body, what the stuff itself does, a little weight below, and the air it happens in."""
import numpy as np
from synth import *
from book import sound

OUT = dict(sec=.9, bright=4200, dark=300, early=.016, seed=5)  # outdoors among trees and walls: short, dull
HALL = dict(sec=1.9, bright=5200, dark=260, early=.02, seed=8)


# ---------------------------------------------------------------- swings

def swing(r, sec, tone, low_, peak, sharp, air, cut=0., width=.3, turn=0.):
    v = swingspeed(sec, peak + r.uniform(-.03, .03), sharp)
    # The note of the wind goes with the speed, its loudness with the speed cubed: this is what makes it a swing and not a gust.
    x = whoosh(r, sec, tone * (.25 + .9 * v), v ** 2.6, width)
    y = mix((x, 0), (whoosh(r, sec, low_ * (.4 + .8 * v), v ** 1.8, .5), air))
    if cut:  # the edge itself, a thin hiss at the fastest part
        y = mix(y, (high(white(r, sec), 5200) * v ** 6, cut))
    p = turn * np.linspace(-1, 1, len(y)) * .75
    return pan(y, p) if turn else mix(pan(y, 0), (np.stack([low(white(r, sec), 900) * v ** 3, low(white(r, sec), 900) * v ** 3], 1), -16))


@sound('swing.light', 4, -21, 'world')
def _(r, i):
    """A yard of sword blade, 25 m/s at the tip."""
    return swing(r, .3 + r.uniform(-.02, .03), 1050 * r.uniform(.9, 1.15), 330, .56, 2.4, -5, -20)

@sound('swing.heavy', 4, -16.5, 'world')
def _(r, i):
    """A broad heavy blade: low, long, with a flutter in it as it goes over."""
    s = .52 + r.uniform(-.03, .03)
    x = swing(r, s, 430 * r.uniform(.92, 1.1), 130, .6, 2.0, 1, -26, .4)
    f = 1 + .35 * np.sin(2 * np.pi * np.cumsum(swingspeed(s, .6) * 26 + 6) / SR)
    return x * f[:, None]

@sound('swing.knife', 4, -24, 'world')
def _(r, i):
    """A hand's length of thin steel, gone before it is heard."""
    return swing(r, .17 + r.uniform(-.01, .02), 2300 * r.uniform(.9, 1.2), 800, .5, 2.6, -7, -12, .25)

@sound('swing.staff', 4, -20, 'world')
def _(r, i):
    """A round pole whistles: a thick rod sheds air at one clear note."""
    return swing(r, .36 + r.uniform(-.02, .03), 620 * r.uniform(.93, 1.08), 210, .55, 2.0, -3, -30, .12)


# ---------------------------------------------------------------- struck stuff

def knock(r, ms, colour, bright=1.):
    """The first two thousandths of a second, which say how hard."""
    x = white(r, ms / 1000 * 4) * decay(ms / 1000 * 4, ms / 1000 * 2.4, .00015)
    return band(x, colour * .5, min(18000, colour * 3.5), 1) * bright


def wet(r, sec, lo, hi, many):
    """Meat: many little closings of something wet, each sliding upwards."""
    def one():
        s = r.uniform(.006, .02)
        f = r.uniform(lo, hi)
        return np.sin(2 * np.pi * np.cumsum(f * (1 + .8 * np.linspace(0, 1, n(s)))) / SR) * np.hanning(n(s)) * r.uniform(.2, 1)
    return grains(r, sec, lambda u: many * (1 - u) ** 1.5, one, lambda u: (1 - u) ** 1.2)


def crunch(r, sec, lo, hi, many, ms=4):
    return grains(r, sec, lambda u: many * (1 - u) ** 2 + 8, lambda: tick(r, r.uniform(lo, hi), r.uniform(ms * .4, ms)) * r.uniform(.15, 1), lambda u: (1 - u) ** 1.3)


def flesh(r, i, w=0):
    """Leather and what is under it: a hard slap at 2 kHz, a chest at 150 Hz going down to 55, wet after."""
    s = .16 + .08 * w
    body = thump(190 - 25 * w, 62 - 12 * w, s + .06, .022, 2.2)
    return hall(mix(
        (knock(r, 1.6, 2300), 9),
        (band(white(r, .09), 380, 1500) * decay(.09, .06 + .03 * w, .0006), 9 + w),
        (body, -2 + 2.5 * w, .001), (felt(body), -5 + w, .001),
        (wet(r, .1 + .07 * w, 350, 1700, 330), -2 + 2 * w, .012),
        (low(white(r, .13), 260) * decay(.13, .1), -3 + 3 * w)), -17 + w, **OUT)


def bone(r, i, w=0):
    """Dry bone: a handful of hollow clacks between 700 and 3400, then bits."""
    y = [(knock(r, 1, 4200), 6)]
    for k in range(4 + 3 * w):
        f = r.uniform(620, 1500) * (1 - .12 * w)
        y.append((ring(.09, [f, f * 2.32, f * 3.9, f * 5.6], [.045, .028, .018, .01], [1, .8, .5, .3], r, .00025), 3 - 1.6 * k, 0 if not k else r.uniform(.004, .055)))
    y += [(thump(230, 95 - 15 * w, .09 + .05 * w, .015, 1.8), -6 + 4 * w), (crunch(r, .16 + .1 * w, 900, 5000, 110), 1 + 2 * w, .01)]
    return hall(mix(*y), -16, **OUT)


def armour(r, i, w=0):
    """A breastplate over a man: a short dull clank, crowded parts from 380 up, mail shaking after it, the weight of him under it."""
    f = r.uniform(360, 470) * (1 - .2 * w)
    p = plate(f, 26, r)
    clank = ring(.45 + .15 * w, p, .34 / (1 + (p / 1500)) + .035, 1 / (1 + (np.abs(np.log2(p / 1700))) ** 2), r, .0002, .002)
    mail = grains(r, .3, lambda u: 260 * (1 - u) ** 2.2, lambda: tick(r, r.uniform(3300, 8800), r.uniform(4, 13), .7) * r.uniform(.1, 1) ** 2, lambda u: (1 - u) ** 1.4)
    return hall(mix((knock(r, .9, 5200), 5), (drive(clank / np.abs(clank).max(), 2.2), 6), (mail, -4, .006), (thump(170, 66 - 10 * w, .15 + .07 * w, .02, 2.), -3 + 3.5 * w, .001),
                    (band(white(r, .07), 500, 2200) * decay(.07, .045), 5 + w)), -14, **OUT)


def stone(r, i, w=0):
    """Steel on rock: a crack with no note, a spark of ring, grit."""
    c = high(white(r, .06), 900) * decay(.06, .03, .0001)
    f = r.uniform(2300, 3600)
    return hall(mix((c, 3), (band(white(r, .1), 700, 2600) * decay(.1, .06), 2), (ring(.25, bar(f / 6.3, (3, 9), r), .16, .5, r, .0001), -13), (thump(260, 90, .08 + .07 * w, .012), -2 + 5 * w),
                    (grains(r, .4 + .2 * w, lambda u: 150 * (1 - u) ** 2 + 12, lambda: high(white(r, .007), r.uniform(1200, 5000)) * decay(.007, .005) * r.uniform(.05, 1) ** 2, lambda u: (1 - u)), -7 + 3 * w, .02)), -13, **OUT)


def wood(r, i, w=0):
    """A blade biting timber: a few low woody notes, very short, and splinters."""
    f = r.uniform(210, 290) * (1 - .18 * w)
    m = np.array([1, 1.68, 2.51, 3.62, 4.9, 6.7]) * f * (1 + r.normal(0, .04, 6))
    return hall(mix((knock(r, 1.3, 1900), 8), (band(white(r, .07), 300, 1400) * decay(.07, .045), 5 + w), (ring(.2, m, np.array([.11, .085, .06, .045, .03, .02]) * (1 + .5 * w), [.6, .8, 1, .9, .7, .5], r, .0004), 5), (thump(170, 80, .1 + .06 * w, .015), -4 + 4 * w),
                    (crunch(r, .13 + .1 * w, 1100, 4200, 160, 2.5), 0 + 3 * w, .003)), -15, **OUT)


for what, make, lv in (('flesh', flesh, -13), ('bone', bone, -14), ('armour', armour, -13.5), ('stone', stone, -16), ('wood', wood, -16)):
    sound('hit.' + what, 5, lv, note=make.__doc__)(lambda r, i, m=make: m(r, i, 0))
    sound('hit.' + what + '.heavy', 4, lv + 3.5, note='The same with twice the weight under it.')(lambda r, i, m=make: m(r, i, 1))


@sound('hit.critical', 4, -9)
def critical(r, i):
    """Laid over the hit itself: a bright split like an axe through a green log, a ring of steel above it and a drop below."""
    f = r.uniform(.97, 1.03)
    body = thump(230, 41, .34, .035, 2.6)
    r1 = ring(.7, np.array([1174.7, 1760, 2349, 3520, 4699]) * f, [.5, .42, .34, .26, .2], [.5, 1, .7, .5, .35], r, .0002, .0015)
    return hall(mix((knock(r, 1.2, 5000), 11), (high(white(r, .1), 1800) * decay(.1, .06, .0001), 4), (band(white(r, .12), 350, 1700) * decay(.12, .09), 9), (r1, -4), (struck(body, 4, .05), 0, .001), (struck(felt(body), 4, .05), -2, .001), (crunch(r, .16, 1500, 6500, 220, 3), 5, .004)), -15, **HALL)


@sound('true', 3, -15, 'near')
def true_(r, i):
    """A blow begun exactly in time: the edge sings. One thin clean note (A, and its octave and twelfth) that swells for a blink and is gone, with a breath of air on it. Played a tone and a fourth higher for the next two."""
    f = 880 * [1, 1.002, .998][i]
    note = ring(.42, np.array([1, 2, 3.01, 4.98]) * f, [.24, .19, .13, .07], [1, .8, .45, .3], r, .004, .002)
    air = high(white(r, .09), 3500) * decay(.09, .04, .004)
    return hall(mix((note, 0), (air, -9)), -17, **HALL)


@sound('ambush', 3, -11, 'world')
def ambush(r, i):
    """Nobody heard it coming: a breath drawn in, cut off short by one dull deep blow, and a thin low note of steel left standing in the quiet."""
    f = 220 * [1, 1.01, .99][i]
    breath = band(white(r, .11), 900, 5200) * env((0, 0), (.1, 1), (.11, 0)) ** 2
    note = ring(.7, np.array([1, 1.5, 2.76, 5.4]) * f, [.4, .33, .16, .07], [1, .6, .35, .15], r, .003, .002)
    return hall(mix((breath, -6), (thump(150, 44, .3, .03, 2.4), 7, .1), (knock(r, 1.1, 2200), 5, .1), (note, -3, .104)), -18, **HALL)


# ---------------------------------------------------------------- guard, parry, break

def blade(r, f1, k, long, sec):
    f = bar(f1, k, r, .006)
    return ring(sec, f, long / (1 + (f / 5200) ** 1.3), 1 / (1 + np.abs(np.log2(f / 3400)) ** 1.6), r, .00012, .0016)


@sound('parry', 4, -12, 'both')
def parry(r, i):
    """Two notes of bright steel, a fifth apart (D and A), the second a blink after the first: turned, and thrown off. A scrape between them."""
    p = [1, 1.0, 1.005, .995][i]
    a = ring(1.0, np.array([1174.7, 1174.7 * 2.756, 1174.7 * 5.404]) * p, [.75, .34, .16], [1, .55, .3], r, .0002, .0012)
    b = ring(1.3, np.array([1760, 1760 * 2.756, 1760 * 5.404]) * p, [1.0, .4, .16], [1, .5, .25], r, .00015, .0012)
    sl = band(white(r, .1), 3800, 11000) * env((0, 1), (.03, .35), (.1, 0))
    d = .052 + r.uniform(-.004, .006)
    x = mix((knock(r, .8, 6000), 5), (blade(r, 37 * p, (7, 26), .5, .8), -6), (a, -8), (sl, -9, .002), (knock(r, .6, 7500), 2, d), (b, -5, d), (blade(r, 49 * p, (7, 22), .6, .9), -9, d), (thump(260, 95, .09, .012), 1))
    y = hall(pan(x, 0), -13, **HALL)
    return mix(y, (pan(b, .5), -13, d + .011), (pan(a, -.5), -14, .009))


@sound('parry.perfect', 3, -8.5, 'both')
def perfect(r, i):
    """The parry, grown up: D, A and the high D, steel from end to end with a hammer under it, and the room still full of it after the fight has stopped to listen."""
    y = [(knock(r, 1.2, 5200), 6), (thump(200, 36.7, .55, .04, 2.6), -2), (band(white(r, .12), 3500, 12000) * env((0, 1), (.03, .3), (.12, 0)), -7)]
    for f, at, g, d in ((1174.7, 0, -7, .8), (1760, .05, -5, 1.), (2349.3, .1, -6, 1.1), (587.3, 0, -11, .7)):
        y.append((ring(2.6, np.array([1, 2.0, 2.756, 5.404]) * f * r.uniform(.998, 1.002), np.array([1, .6, .4, .15]) * d, [1, .22, .4, .22], r, .00015, .0009), g, at))
        y.append((knock(r, .6, 7000), 0 if at else -40, at))
    y.append((blade(r, 41, (6, 26), .9, 1.4), -7))
    x = mix(*y)
    air = high(white(r, 1.4), 7000) * env((0, 0), (.1, .5), (1.4, 0)) ** 2
    back = high(white(r, 1.4), 6000) * env((0, 1), (1.4, 0)) ** 2
    return hall(mix(pan(x, 0), (pan(air, .7), -24, .02), (pan(back, -.7), -28, .02)), -9, sec=2.6, bright=6500, dark=260, early=.024, seed=9)


@sound('guard', 5, -14, 'world')
def guard(r, i):
    """An oak shield with an iron rim: the wood says how hard, the iron says you were ready."""
    f = r.uniform(150, 185)
    m = np.array([1, 1.59, 2.14, 2.92, 3.6, 5.1]) * f
    p = plate(r.uniform(620, 760), 16, r)
    return hall(mix((knock(r, 1.6, 1500), 10), (band(white(r, .08), 280, 1300) * decay(.08, .06), 7), (ring(.25, m, [.15, .13, .1, .08, .06, .04], [.6, .8, 1, .9, .8, .6], r, .0005), 4), (ring(.4, p, .26 / (1 + p / 2500), .5, r, .0002, .002), -5), (thump(150, 58, .2, .02, 2.2), -1),
                    (crunch(r, .1, 2500, 7000, 120, 5), -7, .008)), -14, **OUT)


@sound('break', 3, -8.5, 'both')
def broken(r, i):
    """Something gives. A crack like river ice, a low D knocked out from under it, then everything he was held together by coming loose; one clear high note says: now."""
    crack = mix((knock(r, 2.5, 3000), 6), (knock(r, 1.5, 4500), 3, .018), (knock(r, 1.2, 6000), 2, .031))
    bits = grains(r, .7, lambda u: 190 * (1 - u) ** 2, lambda: tick(r, 10 ** r.uniform(3.1, 3.95), r.uniform(5, 30)) * r.uniform(.1, 1) ** 1.6, lambda u: (1 - u) ** 1.3)
    f = plate(210, 30, r)
    clang = ring(.9, f, .7 / (1 + f / 900) + .03, 1 / (1 + (f / 1200)), r, .0003, .002)
    s = .9
    dive = np.sin(2 * np.pi * np.cumsum(36.7 + 180 * np.exp(-t(s) / .05)) / SR) * decay(s, .85, .001)
    note = ring(1.8, [1174.7, 1174.7 * 2, 1174.7 * 2.756, 1760], [1.5, 1., .5, 1.2], [1, .3, .3, .45], r, .0004, .001)
    x = mix((crack, 8), (drive(dive, 3), -1, .001), (felt(dive), -3, .001), (drive(clang / np.abs(clang).max(), 2.5), 3, .002), (bits, 6, .02), (note, -4, .06), (band(white(r, .35), 300, 1800) * decay(.35, .28), 7))
    return hall(pan(struck(x, 7, .05), 0), -13, sec=2.1, bright=5000, dark=220, early=.02, seed=12)


@sound('reckoning.start', 2, -11, 'near')
def reckon(r, i):
    """The world breathes in: everything is drawn backwards into one point, then nothing. The blow comes out of the nothing."""
    s = .62
    u = np.linspace(0, 1, n(s))
    up = whoosh(r, s, 180 * 14 ** u, u ** 3.2, .5)
    steel = ring(1.4, [587.3, 880, 1174.7, 2349.3], [1.2, 1.1, .9, .5], [1, .8, .7, .4], r, .0005, .002)[:n(s)][::-1] * u ** 1.5
    sub = np.sin(2 * np.pi * np.cumsum(32 + 40 * u ** 2) / SR) * u ** 2
    x = mix(pan(up, np.sin(u * 9) * .6 * (1 - u)), (pan(steel, 0), -8), (sub, 0), (pan(tilt(r, s, -3) * u ** 5, -.2), -5))
    x = hall(x, -14, sec=.8, seed=3)[:n(s)]
    k = n(.012)
    x[-k:] *= np.linspace(1, 0, k)[:, None]  # cut dead: the silence after it is the point
    return mix((thump(300, 60, .1, .01), -4), x)


@sound('reckoning.end', 3, -6.5, 'both')
def reckoned(r, i):
    """The blow itself. The heaviest thing in the game: four knocks inside a twentieth of a second, a drum the size of a barn at the low D, and a long dark hall."""
    s = 1.3
    sub = np.sin(2 * np.pi * np.cumsum(36.7 + 210 * np.exp(-t(s) / .032)) / SR) * decay(s, 1.15, .0008)
    y = [(knock(r, 2.4, 2200), 13), (knock(r, 1.8, 3800), 10, .011), (knock(r, 1.6, 5200), 8, .024), (knock(r, 1.4, 3000), 6, .043)]
    y += [(band(white(r, .3), 260, 1500) * decay(.3, .22, .001), 11), (wet(r, .3, 220, 1500, 420), 1, .02), (crunch(r, .4, 800, 5200, 260, 5), 6, .012)]
    y += [(blade(r, 33, (5, 24), 1.0, 1.4), -3, .004), (ring(1.6, [146.8, 293.7, 440, 587.3], [1.3, 1.1, .9, .7], [.7, .8, .7, .5], r, .002, .002), -4)]
    return hall(pan(mix(struck(drive(mix(*y) * .22, 1.5), 7, .06), (drive(sub, 3.2), -9, .002), (felt(sub), -9, .002)), 0), -13, sec=2.8, bright=3800, dark=180, early=.03, seed=21)


@sound('kill', 4, -11, 'near')
def kill(r, i):
    """Over the last hit: a soft low drum and an open fifth breathed out, so that an ending sounds like one."""
    x = t(1.1)
    e = np.minimum(1, x / .02) * np.exp(-x * 4.2)
    f = [146.83, 220, 293.66, 440]
    y = sum(np.sin(2 * np.pi * g * x * (1 + .001 * k) + k) * a for k, (g, a) in enumerate(zip(f, [1, .8, .6, .3]))) * e
    b = band(white(r, 1.1), 500, 3000) * e ** 1.5
    return hall(mix((thump(160, 44, .42, .03, 2.4), 0), (felt(thump(160, 44, .42, .03, 2.4), 110, 500), -7), (pan(y, 0), -6), (pan(b, 0), -9), (knock(r, 2, 1800), 5)), -9, **HALL)


# ---------------------------------------------------------------- ourselves

@sound('dodge', 4, -20, 'near')
def dodge(r, i):
    """Cloth and leather going sideways in a hurry, a boot scuffed at the end."""
    s = .3
    v = swingspeed(s, .36, 1.6)
    c = band(white(r, s), 500, 3800, 1) * v * (1 + .7 * wander(r, s, 55, -1, 1))
    d = r.choice([-1, 1]) * .5
    return mix(pan(whoosh(r, s, 420 * (.4 + v), v ** 2, .6), np.linspace(-d, d, n(s))), (pan(c, np.linspace(-d, d, n(s))), -4), (pan(low(white(r, .08), 700) * decay(.08, .06, .003), 0), 2, .2), (pan(thump(110, 60, .1), 0), -5, .2))


@sound('land', 4, -20, 'world')
def land(r, i):
    """Two boots and a pack."""
    return mix((thump(120, 52, .16, .02), 0), (band(white(r, .09), 180, 1500, 1) * decay(.09, .06), 5), (thump(100, 50, .13, .02), -3, .028), (band(white(r, .08), 200, 1900, 1) * decay(.08, .05), 2, .03), (crunch(r, .12, 2000, 6000, 80, 6), -8, .02))


@sound('heartbeat', 2, -17, 'near')
def heart(r, i):
    """Two valves shutting, heard from inside: 48 and 58 Hz, and as much above that as a small speaker needs."""
    a, b = thump(75, 48, .2, .02, 2.5, .8), thump(88, 58, .15, .02, 2.5, .8)
    return low(mix((a, 0), (b, -4, .27), (low(white(r, .05), 160) * decay(.05, .04), -5), (low(white(r, .05), 200) * decay(.05, .03), -9, .27)), 480, 2)


@sound('drink', 3, -20, 'near')
def drink(r, i):
    """A cork, then three swallows: bubbles rising in pitch in a leather neck."""
    y = [(ring(.05, [620, 1400], [.03, .015], [1, .4], r, .001), 4), (knock(r, 2, 1600), -4)]
    at = .16
    for k in range(3):
        s = .11
        u = np.linspace(0, 1, n(s))
        f = (240 + 40 * k) * (1 + .9 * u ** 1.5) * r.uniform(.94, 1.06)
        y.append((np.sin(2 * np.pi * np.cumsum(f) / SR) * np.sin(np.pi * u) ** 1.2, 0, at))
        y.append((band(white(r, s), 300, 1400) * np.sin(np.pi * u) ** 2, -10, at + .01))
        y.append((thump(140, 90, .05), -8, at + .1))
        at += .19 + r.uniform(-.01, .02)
    return hall(mix(*y), -20, sec=.3, seed=2)


@sound('level', 1, -13, 'near')
def level(r, i):
    """The theme's first notes on struck glass and strings, over a warm low D."""
    y = []
    for k, (f, at) in enumerate(((440, 0), (587.3, .13), (740, .26), (880, .39), (1174.7, .52))):
        y.append((pan(ring(2.4, [f, f * 2, f * 3.01, f * 4.2], [2.0, 1.2, .6, .3], [1, .4, .2, .12], r, .0008, .0008), -.5 + .25 * k), -4 + k * .6, at))
    x = t(2.6)
    p = sum(np.sin(2 * np.pi * f * x + k) * (1 + .1 * np.sin(5 * x + k)) for k, f in enumerate((146.8, 220, 293.7, 370))) * np.minimum(1, x / .35) * np.exp(-x * 1.5)
    return hall(mix(*y, (pan(p, 0), -14), (thump(110, 73.4, .5, .05), -2)), -9, sec=2.8, seed=9)


@sound('focus.full', 2, -21, 'near')
def full(r, i):
    """A finger round the rim of a glass, found and let go: the spell is there when you want it."""
    x = t(.9)
    e = np.minimum(1, x / .06) * np.exp(-x * 5)
    y = sum(np.sin(2 * np.pi * f * x + .6 * np.sin(5.5 * x)) * a for f, a in ((880, 1), (1320, .6), (1761, .35), (2643, .12))) * e
    return hall(mix((pan(y, 0), 0), (pan(tick(r, 5200, 18), .3), -14), (pan(tick(r, 6100, 18), -.3), -16, .05)), -8, sec=1.6, seed=9)


# ---------------------------------------------------------------- the bow

@sound('bow.draw', 3, -27, 'near')
def draw(r, i):
    """Yew and gut taking the strain: creaks that come quicker and higher as it bends. .9 s."""
    s = .9
    k = grains(r, s, lambda v: 24 + 70 * v, lambda: ring(.03, [r.uniform(420, 560), r.uniform(900, 1300), r.uniform(2100, 2900)], [.018, .012, .006], [1, .6, .4], r, .0004) * r.uniform(.2, 1), lambda v: .4 + .6 * v)
    c = band(white(r, s), 900, 4200, 1) * env((0, .4), (.1, 1), (s, .3)) * wander(r, s, 40)
    return hall(pan(mix(k, (c, -16)), .2), -20, sec=.3, seed=2)


@sound('bow.ready', 1, -25, 'near')
def ready(r, i):
    """The last instant: string on lip, one small sweet ping. Loose now."""
    return hall(pan(mix(ring(.5, [1760, 2640, 4400], [.4, .25, .1], [1, .4, .2], r, .0004, .001), (tick(r, 3000, 5), -4)), .1), -12, sec=.9, seed=9)


def loose(r, i, good=False):
    """A string let go: the slap, a note of about 95 Hz with its overtones dying at once, the shaft leaving."""
    f = r.uniform(88, 100)
    h = np.arange(1, 14)
    st = ring(.35, f * h * (1 + .0006 * h ** 2), .22 / h ** .6, 1 / h ** .5, r, .0006)
    v = np.exp(-t(.3) / .07)
    a = whoosh(r, .3, 1500 * (.4 + v), v * np.minimum(1, t(.3) / .008), .4)
    y = [(knock(r, 1.2, 2600), 3), (drive(st / np.abs(st).max(), 1.8), 2), (thump(210, 75, .1, .012), 2), (a, -5, .004), (ring(.12, [310, 520, 880], [.07, .05, .03], [1, .7, .4], r, .0008), 0)]
    if good:
        y += [(ring(1.0, [1174.7, 1760, 2349.3], [.7, .8, .5], [.6, 1, .5], r, .0002, .001), -8), (knock(r, .8, 6500), 2), (thump(160, 45, .28, .03, 2.4), 4), (whoosh(r, .45, np.linspace(5200, 1300, n(.45)), decay(.45, .4, .004), .2), -8)]
    return hall(pan(mix(*y), 0), -14, **OUT)


sound('bow.loose', 4, -17, 'world', note=loose.__doc__)(lambda r, i: loose(r, i))
sound('bow.perfect', 3, -12, 'world', note='The same, and the arrow sings: D and A above it, and a drum under.')(lambda r, i: loose(r, i, True))


@sound('arrow.hit', 4, -16)
def arrow(r, i):
    """In to the feathers: a knock, then the shaft shaking itself still at 40 to 50 Hz."""
    x = t(.35)
    f = r.uniform(170, 240)
    q = ring(.35, [f, f * 2.76, f * 5.4], [.2, .1, .05], [1, .7, .35], r, .0008) * (1 + .8 * np.sin(2 * np.pi * r.uniform(38, 52) * x)) / 1.8
    return hall(mix((knock(r, 1.1, 2700), 10), (band(white(r, .05), 400, 2000, 1) * decay(.05, .035), 6), (thump(220, 80, .09, .012), -3), (q, 2, .002), (crunch(r, .06, 1500, 5000, 200, 2), 0)), -17, **OUT)


@sound('arrow.whoosh', 4, -18)
def past(r, i):
    """An arrow going by the ear: a hiss that drops a third as it passes."""
    s = .34
    x = t(s) - .16
    f = 2600 * (1 - .22 * np.tanh(x / .018)) * r.uniform(.92, 1.08)
    a = 1 / (1 + (x / .022) ** 2) + .06 * np.exp(-np.abs(x) / .08)
    return mix((whoosh(r, s, f, a, .25), 0), (whoosh(r, s, f * .23, a, .5), -5), (np.sin(2 * np.pi * np.cumsum(f * .5) / SR) * a * (1 + np.sin(2 * np.pi * 70 * x)), -14))


@sound('hurt', 5, -14, 'near')
def hurt(r, i):
    """Us. The blow as it is from inside: mostly low, a jar in the teeth, and the breath knocked out, 'hff'. Not a cry: this happens often."""
    from voice import say, hiss
    v = say(r, .16, [(0, 175), (.3, 190), (1, 120)], [(0, 'r'), (1, 'O')], [(0, 0), (.1, 1), (.5, .6), (1, 0)], breath=.45, rough=.2, press=.7, push=1.4)
    b = hiss(r, .24, 'h', [(0, 0), (.15, 1), (1, 0)])
    return hall(mix((pan(thump(170, 50, .24, .025, 2.6), 0), 1), (pan(knock(r, 2.2, 1300), 0), 8), (pan(band(white(r, .1), 300, 1300) * decay(.1, .07), 0), 6), (pan(v, .05), -4, .02), (pan(b, -.05), -5, .04), (pan(ring(.3, [2350, 3140], [.2, .15], [1, .6], r, .0006), 0), -17)), -18, sec=.4, seed=2)


@sound('die', 1, -10, 'near')
def die(r, i):
    """The last one. The blow, the world going under water, two slow hearts, and the theme's falling notes, low, that do not get home."""
    from voice import hiss
    y = [(pan(thump(150, 34, .8, .05, 3.), 0), 3), (pan(felt(thump(150, 34, .8, .05, 3.)), 0), 0), (pan(knock(r, 3, 1200), 0), 7), (pan(low(tilt(r, 2.6, -5), 300) * decay(2.6, 2.4, .02), 0), 0)]
    y += [(pan(heart(r, 0), 0), 3 - 5 * k, .75 + .95 * k) for k in range(2)]
    y += [(pan(hiss(r, 1.1, 'h', [(0, 0), (.2, 1), (1, 0)], 1.05), 0), -15, .5)]
    for f, at in ((220, .5), (174.6, 1.0), (164.8, 1.55)):
        y.append((pan(ring(2.6, np.array([1, 2.0, 3.01]) * f, [2.4, 1.2, .6], [1, .35, .12], r, .004, .001), 0), -4, at))
    return hall(mix(*y), -8, sec=3., bright=2400, dark=160, seed=21)
