"""What is heard off the road: the beds of the twelve asides, the Lodger, and one call each for the beasts. Each is meant to be the only thing sounding, so each says who it is in its first second."""
import numpy as np
from synth import *
from voice import say, hiss
from book import sound
from blows import OUT, knock, crunch
from ground import creak, flame, bubble, splashing
from folk import gob, chatter, ice, grind, many
from magic import creakice
from air import round_, rms
from arms import canvas, norm, wax, NEAR

DEEP = dict(sec=2.6, bright=1500, dark=200, early=.05, seed=17)
FAR = dict(sec=2.4, bright=2600, dark=260, early=.05, seed=33)


def loop(name, level):
    """Goes round where it stands."""
    def put(f):
        sound(name, 1, level, 'world', 'ambient', loop=True, note=f.__doc__)(f)
        return f
    return put


def one(name, takes=1, level=-20, kind='ambient', ears='world'):
    def put(f):
        sound(name, takes, level, ears, kind, note=f.__doc__)(f)
        return f
    return put


def wrap(x, sec):
    """What rings on past the end is laid over the beginning, where it would have been the time before."""
    m = n(sec)
    x = np.concatenate([x, np.zeros(max(0, m - len(x)))])
    y = x[:m].copy()
    rest = x[m:]
    while len(rest):
        k = min(m, len(rest))
        y[:k] += rest[:k]
        rest = rest[k:]
    return y


def hz(p):
    return 440 * 2 ** ((p - 69) / 12)


# ---------------------------------------------------------------- 4 choir

def sung(r, tune, beat, up, flat=0., wild=.3, late=0., loud_=0., hold=.92, vow='oaAe', **k):
    """tune: (beat, long, note). flat and wild in semitones: how far below, and how far anyhow."""
    y = []
    for i, (at, long, p) in enumerate(tune):
        s = max(.12, long * beat * hold * r.uniform(.94, 1.04))
        f = hz(p + up - flat + r.normal(0, wild))
        v = vow[i % len(vow)]
        w = 1 + .013 * np.sin(np.linspace(0, 2 * np.pi * 5.2 * s, 9)) * np.linspace(0, 1, 9)
        pts = [(0, f * 2 ** (-r.uniform(1, 2.6) / 12))] + [(.12 + .8 * j / 8, f * w[j]) for j in range(9)] + [(1, f * .96)]
        y.append((say(r, s, pts, [(0, 'n'), (.1, v), (1, v)], [(0, 0), (.09, 1), (.7, .85), (1, 0)], **k), loud_ + r.uniform(-1.5, 1), at * beat + late + r.normal(0, .018)))
    return y


SONG = [(0, 2, 62), (2, 1, 60), (3, 2, 57), (5, 1, 53), (6, 3, 52), (9, 2, 52), (11, 1, 57), (12, 2, 62), (14, 1, 64), (15, 2, 65), (17, 1, 64), (18, 3, 60), (21, 2, 60), (23, 1, 57)]
GOB = dict(size=.66, rough=.28, sub=.12, breath=.12, press=.5, jitter=.02, flutter=.2, push=1.8, bright=2, tear=.1)


def drumskin(r, f=95):
    return mix((norm(ring(.4, np.array([1, 1.59, 2.14, 2.65]) * f, [.26, .16, .12, .08], [1, .6, .4, .3], r, .002)), 0), (knock(r, 2.5, 700), 0))


@loop('aside.choir', -17)
def choir(r, i):
    """Four goblins and the tune everybody knows. The first has the voice and knows it. The second comes in late and hopes. The third has found one note and is staying there.
    The fourth has the drum, and says 'hup' where he thinks the bar begins."""
    beat, sec = 60 / 88., 24 * 60 / 88.
    y = sung(r, SONG, beat, 0, .25, .16, 0, 0, **dict(GOB, size=.72))
    y += sung(r, SONG, beat, 12, .5, .45, .17, -5, .8, 'aeAa', **dict(GOB, size=.5, breath=.25))
    y += sung(r, [(a, l, 57) for a, l, _ in SONG if a != 18], beat, 0, .1, .1, .03, -4, .7, 'uoOu', **dict(GOB, size=.8, rough=.4))
    # his voice goes, at the top, where voices do
    y.append((say(r, .5, [(0, 349), (.3, 360), (.34, 640), (.7, 610), (.74, 340), (1, 300)], [(0, 'a'), (1, 'e')], [(0, 0), (.1, 1), (.8, .8), (1, 0)], **GOB), -2, 15.1 * beat))
    for b in range(8):
        y.append((drumskin(r, 92 * r.uniform(.97, 1.03)), 2, b * 3 * beat + (.12 if b == 5 else r.normal(0, .02))))
        if b not in (3, 5):
            y.append((drumskin(r, 140), -8, (b * 3 + 2) * beat + r.normal(0, .03)))
        if b % 2 == 0 or b == 5:
            y.append((gob(r, .13, [(0, 130), (1, 88)], [(0, 'h'), (.3, 'u'), (1, 'O')], [(0, 0), (.1, 1), (1, 0)], size=.95), -4, b * 3 * beat + .02))
    y.append((mix((hiss(r, .16, 'i', [(0, 0), (.2, 1), (1, 0)], .6), 0), (hiss(r, .3, 'i', [(0, 0), (.2, 1), (1, 0)], .6), 0, .2)), -9, 18.6 * beat))  # shh
    return wrap(hall(mix(*y), -15, **OUT), sec)


@one('aside.choir.oops', 1, -16)
def _(r, i):
    """Somebody has seen you. One after the other they stop; the one with the note is last, and has it to himself for a moment."""
    b = lambda s, f, d, at, g: (say(r, d, [(0, f), (.7, f), (1, f * .8)], [(0, 'o'), (1, 'O')], [(0, 1), (.8, .9), (1, 0)], **dict(GOB, size=s)), g, at)
    return hall(mix(b(.72, 262, .3, 0, 0), b(.5, 520, .55, 0, -5), b(.8, 220, 1.5, 0, -3), (drumskin(r), -3, .42), (chatter(r, 2, 260, .07, size=.6), -9, 1.75)), -15, **OUT)


@one('aside.choir.clap', 1, -16)
def _(r, i):
    """Eight small hard hands and one who whistles. It is for themselves."""
    s = 2.9
    y = []
    for who in range(4):
        at, f, q = r.uniform(0, .2), r.uniform(900, 1700), r.uniform(.15, .21)
        while at < s - .4 - .3 * (who == 1):
            y.append((band(white(r, .05), f * .6, f * 2.2, 1) * decay(.05, .03, .0004), r.uniform(-4, 0) + 6, at))
            at += q * r.uniform(.85, 1.15)
    u = np.linspace(0, 1, n(.6))
    y.append((np.sin(2 * np.pi * np.cumsum(np.interp(u, [0, .3, .5, 1], [1500, 2700, 1900, 3100])) / SR) * np.sin(np.pi * u) ** .5 * .16, 0, .9))
    y += [(gob(r, r.uniform(.4, .6), [(0, 260), (.4, 420), (1, 300)], [(0, 'e'), (1, 'a')], [(0, 0), (.1, 1), (1, 0)]), -1, at) for at in (.25, .6, 1.5)]
    y.append((mix(*[(gob(r, .09, [(0, 330 * .95 ** k), (1, 240 * .95 ** k)], [(0, 'e'), (1, 'a')], [(0, 0), (.2, 1), (1, 0)]), -k, .13 * k) for k in range(5)]), -5, 2.2))
    return hall(mix(*y), -15, **OUT)


# ---------------------------------------------------------------- 7 supper

@loop('aside.supper', -21)
def supper(r, i):
    """A village at table, under eleven years of water. Knives, spoons, a bench, two who have always disagreed, a laugh at something that was said when the roof was dry."""
    sec = 19.
    y = []
    talk = dict(size=1.05, rough=.08, sub=0., breath=.2, press=.65, flutter=.05, push=1., bright=0, tear=0.)
    at = 0.
    for k in range(9):
        z = chatter(r, r.integers(4, 9), r.choice([105, 122, 190, 215]), r.uniform(.12, .17), **talk)
        y.append((low(z, 900, 2), r.uniform(-6, 0), at))
        at += r.uniform(1.5, 2.5)
    laugh = lambda f, m: mix(*[(say(r, .13, [(0, f * .96 ** k), (1, f * .85 * .96 ** k)], [(0, 'a'), (1, 'A')], [(0, 0), (.2, 1), (1, 0)], breath=.3, push=1.1), -k, .19 * k) for k in range(m)])
    y += [(low(laugh(150, 7), 1000, 2), 0, 6.2), (low(laugh(235, 5), 1000, 2), -3, 6.7), (low(laugh(120, 4), 900, 2), -4, 15.4)]
    plates = grains(r, sec, 3.4, lambda: low(ring(.16, np.array([1, 2.3, 3.6]) * r.uniform(900, 2300), [.1, .05, .03], [1, .5, .25], r, .0006), 2600, 1) * r.uniform(.1, 1) ** 1.4)
    scrape = band(white(r, .5), 180, 700, 1) * np.hanning(n(.5)) * (1 + wander(r, .5, 40, -1, 1))
    bub = grains(r, sec, 5, lambda: bubble(r, r.uniform(160, 520), r.uniform(.05, .12), .5) * r.uniform(.1, 1) ** 2)
    # and once in the evening somebody begins it, and they all hum four notes with their mouths full
    toast = many(r, 3.6, [(0, 108), (.24, 110), (.27, 147), (.52, 147), (.55, 131), (.72, 131), (.75, 110), (1, 109)], [(0, 'n'), (.5, 'u'), (1, 'n')], [(0, 0), (.08, 1), (.85, .8), (1, 0)], voices=6, wide=.012, rough=.04)
    y.append((low(toast, 800, 2), -2.5, 12.6))
    x = mix(*[(a, g, b) for a, g, b in y], (plates, 7), (low(scrape, 1100, 2) * .3, 4, 11.3), (bub, -9))
    return wrap(mix((hall(x, -5, **DEEP), 0), (.09 * rms(low(tilt(r, sec, -5), 240)) * .4, -10)), sec)


@one('aside.supper.sit', 1, -16)
def _(r, i):
    """The blade goes home, and down there twenty people pull out their benches."""
    b = lambda s, f: band(white(r, s), f, f * 4, 1) * np.hanning(n(s)) * (.4 + wander(r, s, 45))
    x = mix((b(.7, 170), 6), (b(.5, 220), 4, .35), (b(.6, 150), 5, .7), (creak(r, .5, 210, 20, 44), -4, .5), *[(low(knock(r, 5, 500), 900), 6 - k, 1.05 + .13 * k * r.uniform(.8, 1.2)) for k in range(4)],
            (grains(r, 1.6, 12, lambda: bubble(r, r.uniform(140, 480), .08, .5) * r.uniform(.1, 1)), -4))
    return hall(low(x, 1500, 1), -5, **DEEP)


@one('aside.supper.up', 1, -18)
def _(r, i):
    """All the knives are put down together."""
    return hall(mix(*[(low(ring(.3, np.array([1, 2.3, 3.6]) * r.uniform(900, 1900), [.16, .08, .04], [1, .5, .25], r, .0006), 2600, 1), -r.uniform(0, 7), r.uniform(0, .09)) for _ in range(9)], (low(knock(r, 5, 420), 800), 4, .03)), -3, **DEEP)


# ---------------------------------------------------------------- the others, by number

@loop('aside.oak', -27)
def _(r, i):
    """1. Inside a tree. It leans on itself, slowly; the wind is only something the leaves are told about, a long way up; behind the wood something small is eating."""
    sec = 15.
    y = [(np.tanh(1.5 * low(creak(r, r.uniform(1.2, 2.2), r.uniform(75, 130), 4, r.uniform(9, 16), .1), 900, 1)), g, at) for g, at in ((0, .8), (-4, 5.2), (-1, 9.6), (-6, 12.4))]
    up_ = round_(lambda s: low(whoosh(r, s, 900, .5 + .5 * wander(r, s, .35), .9), 1400, 1), sec, 3.)
    gnaw = mix(*[(tick(r, r.uniform(1500, 2100), 7), -14 + r.uniform(-3, 0), at + .085 * k * r.uniform(.85, 1.15)) for at in (3.4, 4.1, 8.3, 13.6) for k in range(r.integers(4, 8))])
    return wrap(mix((hall(mix(*y), -12, sec=.8, bright=1800, dark=160, seed=5), 0), (.035 * rms(up_), 0), (gnaw, 0)), sec)


@one('aside.scarecrow', 3, -21)
def _(r, i):
    """2. Behind you: a post turns in its hole, straw settles. Nothing else."""
    s = .55
    straw = grains(r, s, 130, lambda: band(white(r, .012), 2500, 9000, 1) * decay(.012, .008) * r.uniform(.05, 1) ** 2, lambda u: np.sin(np.pi * u))
    return hall(mix((creak(r, .42, r.uniform(260, 330), 16, 38), 0), (straw, 2, .1), (low(knock(r, 3, 700), 1500), -3, .44)), -18, **OUT)


@loop('aside.door', -27)
def _(r, i):
    """3. A keyhole with a wind in it, although there is none on this side."""
    def make(s):
        f = 640 * 2 ** (wander(r, s, .8, -.5, .45))
        e = .15 + .85 * wander(r, s, .6) ** 1.5
        return whoosh(r, s, f, e, .012) + .35 * whoosh(r, s, f * 1.51, e ** 1.6, .015) + .22 * band(tilt(r, s, -3), 250, 2600, 1) / 3 * e
    return round_(make, 10., 2.)


@one('aside.door.key', 1, -20)
def _(r, i):
    """In, a think, and round."""
    k = lambda f: ring(.08, np.array([1, 1.7, 2.9]) * f, [.04, .025, .015], [1, .7, .4], r, .0003)
    return hall(mix((k(1900), -6), (k(1500), -4, .09), (creak(r, .12, 700, 40, 60), -10, .5), (k(760), 3, .62), (low(knock(r, 2.4, 1100), 3000), 6, .62)), -18, **NEAR)


@one('aside.door.open', 1, -18)
def _(r, i):
    """A latch, a dry hinge, and air from a different day."""
    s = 1.5
    return hall(mix((low(knock(r, 2, 1300), 4000), 6), (creak(r, .9, 420, 11, 34), -3, .12), (whoosh(r, s, 380 + 500 * np.sin(np.pi * np.linspace(0, 1, n(s))), np.sin(np.pi * np.linspace(0, 1, n(s)) ** .5) ** 1.5, .7), -1, .15)), -12, **OUT)


@one('aside.notches', 2, -22)
def _(r, i):
    """5. A knife set to wood, leaned on, and through."""
    return hall(mix((creak(r, .22, 640, 50, 90), -8), (band(white(r, .16), 900, 4500, 1) * np.hanning(n(.16)) * (.5 + wander(r, .16, 70)), -4, .12), (knock(r, 1.2, 2200), 5, .27), (norm(ring(.1, np.array([1, 1.8, 3.1]) * 420, .05, [1, .6, .3], r, .0008)), -3, .27), (tick(r, 1900, 4), -6, .52)), -14, sec=.7, bright=3200, dark=300, seed=5)


@loop('aside.boat', -23)
def _(r, i):
    """6. Oars, and nobody. The pins complain, the blades go in, the water runs off them; four strokes, none in a hurry."""
    beat, y = 3.9, []
    for k in range(4):
        at = k * beat + .2 + r.uniform(-.06, .06)
        for side in (0, .05 + r.uniform(0, .05)):
            y += [(creak(r, .5, r.uniform(330, 420), 12, 34), -9, at + side), (splashing(r, .5, 1.1), -6, at + .55 + side), (whoosh(r, 1., 420, np.hanning(n(1.)) ** 1.3, .6), -9, at + .6 + side), (low(knock(r, 3, 800), 2000), -4, at + 1.5 + side)]
        y.append((grains(r, 1.6, lambda u: 26 * (1 - u) ** 1.5 + 1, lambda: bubble(r, r.uniform(700, 2300), .03, .5) * r.uniform(.1, 1)), -9, at + 1.7))
    lap = grains(r, 4 * beat, 5, lambda: bubble(r, r.uniform(220, 560), r.uniform(.05, .1), .4) * r.uniform(.1, 1) ** 1.5)
    return wrap(hall(mix(*y, (lap, -8)), -18, **OUT), 4 * beat)


@loop('aside.grave', -26)
def _(r, i):
    """8. Somebody is cutting letters in stone, three taps to a stroke, and blows the dust away. He is not in a hurry; he has until tomorrow."""
    y, at = [], .1
    for k in range(6):
        for j in range((3, 3, 4, 3, 3, 2)[k]):
            f = r.uniform(2050, 2250)
            y.append((mix((knock(r, .8, 3600), 2), (ring(.09, np.array([1, 2.4, 4.1]) * f, [.05, .02, .01], [1, .5, .2], r, .0002), -2), (crunch(r, .1, 1500, 6000, 90, 3), -7, .01), (thump(260, 140, .05), -4)), -j * .7 + r.uniform(-1.5, 0), at))
            at += .3 * r.uniform(.94, 1.08)
        at += r.uniform(.5, 1.)
        if k == 3:
            y.append((hiss(r, .7, 'u', [(0, 0), (.15, 1), (1, 0)], 1.) * .5, -8, at))
            at += 1.2
    return wrap(hall(mix(*y), -13, **FAR), at + .3)


@one('aside.grave.stop', 1, -24)
def _(r, i):
    """The tools are laid down."""
    c = lambda f: mix((knock(r, 1.2, 2400), 0), (ring(.12, np.array([1, 2.6]) * f, [.06, .03], [1, .4], r, .0003), -4))
    return hall(mix((c(1500), 0), (c(900), -2, .28)), -11, **FAR)


@one('aside.lanterns', 1, -24)
def _(r, i):
    """9. One of them lights: a small gulp, and the glass ticks as it warms."""
    return hall(mix((whoosh(r, .3, np.interp(np.linspace(0, 1, n(.3)), [0, .3, 1], [220, 640, 300]), np.sin(np.pi * np.linspace(0, 1, n(.3)) ** .5) ** 1.4, .8), 0), (ring(.2, np.array([1, 2.32]) * 1174.7, [.12, .06], [1, .4], r, .0004), -12, .12), (tick(r, 3800, 3), -8, .33)), -14, **OUT)


@loop('aside.duel', -25)
def _(r, i):
    """10. Two who have been about to for eleven years. The ice has them; it ticks, and now and then all of it leans."""
    sec = 13.
    ping = grains(r, sec, 1.1, lambda: creakice(r, r.uniform(.1, .4), r.uniform(3500, 8000), r.uniform(400, 1300)) * r.uniform(.05, .8) ** 1.3)
    lean = mix(*[(creakice(r, 1.5, r.uniform(700, 1000), r.uniform(75, 110), 7), g, at) for g, at in ((-1, 2.2), (-4, 8.1))], *[(creak(r, .9, r.uniform(900, 1300), 24, 60), -15, at) for at in (2.4, 8.4, 11.)])
    cold = round_(lambda s: whoosh(r, s, 2300 * 2 ** wander(r, s, .5, -.2, .2), .3 + .7 * wander(r, s, .5), .06), sec, 2.)
    return wrap(mix((hall(mix((ping, 0), (lean, 0)), -9, sec=2.4, bright=7000, dark=300, early=.03, seed=33), 0), (.03 * rms(cold), 0)), sec)


@one('aside.chalk.light', 1, -17)
def _(r, i):
    """11. A lamp the size of a cart takes, somewhere over your head."""
    s = 1.6
    u = np.linspace(0, 1, n(s))
    e = np.interp(u, [0, .12, .4, 1], [0, 1, .45, 0]) ** 1.2
    return hall(mix((whoosh(r, s, np.interp(u, [0, .15, 1], [110, 460, 190]), e, 1., .8), 0), (flame(r, s, 2., 12, 20) * e, 4), (thump(110, 46, .4, .06, 2.), 2, .06)), -12, **FAR)


@one('aside.chalk.turn', 1, -15)
def _(r, i):
    """In the night a hill lies down on its other side, and sighs."""
    s = 4.6
    e = np.interp(np.linspace(0, 1, n(s)), [0, .15, .45, .7, 1], [0, .5, 1, .5, 0])
    g = grind(r, s, 2.4, 90)
    sigh = say(r, 2.2, [(0, 74), (.25, 82), (1, 46)], [(0, 'h'), (.2, 'O'), (.6, 'o'), (1, 'u')], [(0, 0), (.2, 1), (.6, .6), (1, 0)], size=4.2, rough=.2, breath=.55, press=.85, push=1.1)
    return hall(mix((norm(g) * e, 0), (norm(low(tilt(r, s, -6), 90)) * e, 3), (thump(70, 30, 1.1, .1, 2.4), 3, 2.5), (sigh, -1, 2.7), (crunch(r, 1.4, 400, 3000, 40, 7), -6, 2.6)), -9, **FAR)


@loop('aside.table', -28)
def _(r, i):
    """12. Laid for the sun. The evening wind goes round the rims of the glasses, and finds D, and A, and an E that worries it."""
    sec = 14.
    def rim(f, rate):
        return round_(lambda s: np.sin(2 * np.pi * np.cumsum(f * (1 + .0015 * wander(r, s, 3, -1, 1))) / SR) * wander(r, s, rate) ** 2.2 * (.85 + .15 * np.sin(2 * np.pi * 5.6 * t(s))), sec, 2.)
    x = rim(587.3, .5) + .8 * rim(880, .45) + .55 * rim(1318.5, .4) + .2 * rim(1174.7, .5)
    cloth = round_(lambda s: band(white(r, s), 250, 1700, 1) * wander(r, s, .7) ** 3 * (.4 + .6 * wander(r, s, 14)), sec, 2.)
    fork = mix((ring(.25, np.array([1, 2.7, 5.1]) * 1500, [.14, .06, .03], [1, .4, .2], r, .0003), 0, 4.7), (ring(.25, np.array([1, 2.7]) * 1900, [.1, .05], [1, .4], r, .0003), -5, 4.86))
    return wrap(mix((hall(x, -8, **FAR), 0), (.1 * rms(cloth), 0), (norm(fork) * .16, 0)), sec)


# ---------------------------------------------------------------- the Lodger

@one('lodger.step', 4, -14)
def _(r, i):
    """One leg of a crab with a windmill on. It is put down like a post, and the crockery inside hears about it."""
    pots = grains(r, .7, lambda u: 26 * (1 - u), lambda: ring(.08, np.array([1, 2.2, 3.7]) * r.uniform(500, 1500), [.04, .02, .01], [1, .5, .3], r, .0006) * r.uniform(.1, 1))
    return hall(low(mix((thump(95, 33, .5, .05, 2.6), 3), (knock(r, 5, 500), 12), (crunch(r, .3, 300, 2200, 90, 7), 5, .02), (creak(r, .4, r.uniform(120, 170), 16, 40), -5, .08), (pots, -9, .06)), 3800, 1), -10, **FAR)


@one('lodger.creak', 3, -21)
def _(r, i):
    """A house that is being carried."""
    return hall(low(mix((creak(r, 1.3, r.uniform(110, 150), 8, 22), 0), (creak(r, .7, r.uniform(240, 300), 14, 30), -6, .5), (low(knock(r, 4, 500), 1200), -3, 1.2)), 3200, 1), -9, **FAR)


@one('lodger.sails', 3, -22)
def _(r, i):
    """One sail comes over the top, fills, and goes down the other side."""
    s = 2.4
    e = np.sin(np.pi * np.linspace(0, 1, n(s)) ** .8) ** 1.6
    return hall(low(mix((canvas(r, s, e, 9), 0), (whoosh(r, s, 210 * (.6 + .5 * e), e, .7, .4), 1), (creak(r, 1.5, r.uniform(180, 230), 6, 15), -4, .5)), 3600, 1), -10, **FAR)


@one('lodger.settle', 1, -15)
def _(r, i):
    """Down it goes, a leg at a time; the shell grates on its rock, the door shuts by itself, and it has always been a mill."""
    y = []
    for k, at in enumerate((0, .5, .85, 1.35)):
        y += [(thump(95 - 6 * k, 34, .5, .05, 2.6), 4 - k, at), (knock(r, 5, 500), 7 - k, at), (creak(r, .4, 140, 12, 30), -6, at + .05)]
    g = grind(r, 1.6, 1.8, 120)
    y += [(norm(g) * np.hanning(n(1.6)), 2, 1.3), (thump(80, 28, 1., .08, 3.), 7, 2.8), (knock(r, 6, 420), 9, 2.8), (low(knock(r, 3, 900), 2400), 5, 3.7), (creak(r, .6, 260, 10, 4), -7, 3.05)]
    return hall(low(mix(*y), 3600, 1), -10, **FAR)


@one('lodger.wake', 1, -17)
def _(r, i):
    """It remembers that it has legs."""
    g = grind(r, 1.5, 1.6, 130)
    return hall(low(mix((creak(r, 1.6, 95, 5, 24), 0), (norm(g) * np.linspace(0, 1, n(1.5)) ** 1.5, 2, .5), (crunch(r, .8, 400, 2600, 60, 7), -2, 1.2), (creak(r, .5, 520, 30, 90), -9, 1.9), (creak(r, .4, 600, 36, 100), -9, 2.2), (thump(90, 40, .4, .05, 2.2), 3, 2.1)), 3800, 1), -10, **FAR)


# ---------------------------------------------------------------- a long way off

@one('far.axe', 3, -21)
def _(r, i):
    """Somebody is cutting wood, over there; what comes back off the hill comes a third of a second late."""
    k = mix((low(knock(r, 5, 620), 1700), 0), (ring(.12, np.array([1, 1.63, 2.4]) * r.uniform(300, 330), [.05, .03, .02], [1, .6, .3], r, .001), -3), (crunch(r, .05, 900, 2600, 60, 3), -12))
    return hall(low(mix((k, 0), (low(k, 700), -13, .34)), 2400, 1), -8, **FAR)


@one('far.tree', 1, -19)
def _(r, i):
    """It leans, it thinks about it, it comes down through its neighbours; and then the wood is a little quieter than before."""
    s = 5.4
    c = [(creak(r, .5, r.uniform(300, 420), 20, 60), -8, .1), (creak(r, .9, 230, 14, 70), -4, .8), (low(knock(r, 6, 700), 2200), 4, 1.6), (creak(r, .7, 170, 24, 90), -1, 1.7)]
    u = np.linspace(0, 1, n(1.9))
    rush = band(white(r, 1.9), 500, 3600, 1) * u ** 2.2 * (.6 + .4 * wander(r, 1.9, 24))
    twigs = grains(r, 2.6, lambda q: 60 * (1 - q) ** 1.5 + 2, lambda: band(white(r, .02), 700, 3000, 1) * decay(.02, .01) * r.uniform(.05, 1) ** 2)
    return hall(low(mix(*c, (norm(rush), -3, 1.7), (thump(80, 30, .7, .05, 2.8), 9, 3.5), (crunch(r, .7, 200, 2400, 60, 9), 3, 3.5), (twigs, -3, 3.55), (np.zeros(n(s)), 0)), 2800, 1), -8, **FAR)


# ---------------------------------------------------------------- the beasts

def beast(name, takes, level):
    return one('life.' + name, takes, level)


def out(x, much=-17):
    return hall(x, much, **OUT)


@beast('hare', 2, -24)
def _(r, i):
    """One hind foot, twice, on turf: everybody underground is told about you."""
    k = lambda: mix((thump(150, 74, .1, .02, 1.8), 2), (low(knock(r, 3, 600), 1600), 3), (crunch(r, .06, 900, 3000, 60, 3), -9))
    return out(mix((k(), 0), (k(), -2, r.uniform(.13, .19))))


@beast('fox', 2, -21)
def _(r, i):
    """Not a bark and not a scream, and always further off than it seems."""
    s = .55
    y = lambda f: say(r, s, [(0, f * .7), (.15, f), (.6, f * 1.06), (1, f * .72)], [(0, 'a'), (.5, 'e'), (1, 'a')], [(0, 0), (.08, 1), (.7, .8), (1, 0)], size=.55, rough=.9, sub=.6, breath=.3, press=.45, flutter=.35, push=2.8, tear=.5)
    return hall(low(mix(*[(y(r.uniform(600, 690)), -k, 1.1 * k) for k in range((1, 2)[i])]), 5000, 1), -9, **FAR)


@beast('heron', 2, -20)
def _(r, i):
    """Frank! He has been disturbed at his work. Then four slow wings."""
    s = .3
    v = say(r, s, [(0, 330), (.2, 410), (1, 260)], [(0, 'A'), (.4, 'a'), (1, 'r')], [(0, 0), (.06, 1), (.7, .8), (1, 0)], size=.72, rough=1., sub=.7, breath=.4, press=.45, flutter=.5, push=3., tear=.6)
    w = lambda: whoosh(r, .34, 420, np.hanning(n(.34)) ** 1.5, .8, .3)
    return out(mix((v, 0), *[(w(), -7 - 2 * k, .4 + .46 * k) for k in range(4)]))


@beast('owl', 3, -22)
def _(r, i):
    """Hoo. A pause to see how that went. Hu, hu-hoooo."""
    f = r.uniform(355, 395)
    def h(d, g=1., wob=0.):
        u = np.linspace(0, 1, n(d))
        e = np.sin(np.pi * u ** .6) ** 1.2 * (1 - wob * (.5 + .5 * np.sin(2 * np.pi * 11 * u * d)))
        p = 2 * np.pi * np.cumsum(f * g * (1 + .03 * np.sin(np.pi * u) - .02 * u)) / SR
        return (np.sin(p) + .12 * np.sin(2 * p) + .05 * np.sin(3 * p) + .05 * low(white(r, d), 900)) * e
    y = {0: ((h(.55), 0, 0), (h(.1), -7, 1.9), (h(.9, 1, .35), -1, 2.15)), 1: ((h(.7), 0, 0),), 2: ((h(.1), -6, 0), (h(1.0, .98, .35), 0, .24))}[i]
    return hall(mix(*y), -8, **FAR)


@beast('frog', 3, -25)
def _(r, i):
    """Rrrp. With great seriousness."""
    s = r.uniform(.22, .34)
    f = np.interp(np.linspace(0, 1, n(s)), [0, 1], [r.uniform(24, 30), r.uniform(38, 48)])
    p = np.cumsum(f) / SR
    g = r.uniform(620, 860)
    x = np.exp(-(p % 1) * 5) * (np.sin(2 * np.pi * g * t(s)) + .6 * np.sin(2 * np.pi * g * 2.1 * t(s)) + .3 * np.sin(2 * np.pi * g * .5 * t(s)))
    return out(x * np.interp(np.linspace(0, 1, n(s)), [0, .15, .85, 1], [0, .7, 1, 0]))


def chirps(r, notes):
    y, at = [], 0.
    for f0, f1, d, gap in notes:
        u = np.linspace(0, 1, n(d))
        p = 2 * np.pi * np.cumsum(f0 * (f1 / f0) ** u) / SR
        y.append(((np.sin(p) + .15 * np.sin(2 * p)) * np.sin(np.pi * u) ** .8, r.uniform(-3, 0), at))
        at += d + gap
    return mix(*y)


@beast('swallow', 3, -29)
def _(r, i):
    """Gossip at sixty miles an hour, with a wind-up rattle at the end of it."""
    a = [(r.uniform(3000, 5200), r.uniform(3000, 6000), r.uniform(.025, .06), r.uniform(.008, .03)) for _ in range(r.integers(6, 11))]
    return out(mix((chirps(r, a), 0), (chirps(r, [(3900, 3300, .012, .012)] * 12), -7, .55)))


@beast('duck', 3, -23)
def _(r, i):
    """Three quacks, each less convinced."""
    y = [(say(r, .16, [(0, 250), (.2, 290), (1, 215)], [(0, 'A'), (.4, 'a'), (1, 'O')], [(0, 0), (.08, 1), (.7, .8), (1, 0)], size=.7, rough=.35, sub=.3, breath=.2, press=.38, push=2.6, bright=3), -2.5 * k, .24 * k + r.uniform(0, .02)) for k in range((3, 1, 5)[i])]
    return out(mix(*y))


@beast('ducklings', 2, -27)
def _(r, i):
    """Wait, wait, wait, wait."""
    y = []
    for who in range(4):
        at, f = r.uniform(0, .3), r.uniform(2900, 3700)
        while at < 1.5:
            y.append((chirps(r, [(f * .85, f * 1.12, .05, 0), (f * 1.12, f * .95, .03, 0)]), r.uniform(-6, 0), at))
            at += r.uniform(.2, .36)
    return out(mix(*y))


@beast('bat', 2, -31)
def _(r, i):
    """As much of it as we get: a stitch of ticks and leather."""
    y = [(tick(r, r.uniform(6500, 8500), 2.5), -k * .4, .055 * k * r.uniform(.8, 1.1)) for k in range(9)]
    return out(mix(*y, *[(band(white(r, .03), 500, 2200, 1) * np.hanning(n(.03)), -3, .07 * k) for k in range(7)]))


@beast('bee', 2, -30)
def _(r, i):
    """Past, with an errand."""
    from arms import bees
    s = 1.5
    u = np.linspace(0, 1, n(s))
    return out(bees(r, s, 215 * (1.08 - .14 / (1 + np.exp(-(u - .5) * 14))), np.exp(-((u - .5) / .2) ** 2), 1))


@beast('dragonfly', 2, -31)
def _(r, i):
    """Dry paper wings, and a stop in the air."""
    s = .8
    u = np.linspace(0, 1, n(s))
    g = (.5 + .5 * np.sign(np.sin(2 * np.pi * 34 * t(s)))) * np.interp(u, [0, .1, .4, .5, .6, .9, 1], [0, 1, .8, .1, .9, .7, 0])
    return out(band(white(r, s), 2600, 9000, 1) * low(g, 300, 1))


@beast('deer', 2, -20)
def _(r, i):
    """One hard cough of a bark, and hooves."""
    v = say(r, .24, [(0, 300), (.2, 420), (1, 210)], [(0, 'A'), (.5, 'a'), (1, 'O')], [(0, 0), (.05, 1), (.6, .7), (1, 0)], size=.9, rough=.7, sub=.4, breath=.35, press=.45, flutter=.2, push=2.6, tear=.4)
    h = lambda: mix((thump(140, 80, .07, .014, 1.6), 0), (low(knock(r, 2, 900), 2500), 0))
    return out(mix((v, 0), *[(h(), -9 - k, .5 + .13 * k + .1 * (k // 2)) for k in range(6 * i + 2)]), -13)


@beast('geese', 2, -23)
def _(r, i):
    """A long line of them, very high, all talking and none listening."""
    y, at = [], 0.
    while at < 4.2:
        f = r.choice([370, 415, 466, 494]) * r.uniform(.97, 1.03)
        y.append((say(r, r.uniform(.14, .24), [(0, f * .8), (.25, f * 1.25), (.5, f * 1.2), (1, f * .9)], [(0, 'O'), (.4, 'a'), (1, 'A')], [(0, 0), (.1, 1), (.7, .8), (1, 0)], size=.72, rough=.25, sub=.15, breath=.2, press=.45, push=2.), -10 * abs(at / 4.2 - .5) * 2 + r.uniform(-4, 0), at))
        at += r.uniform(.1, .42)
    return hall(low(mix(*y), 3200, 1), -7, **FAR)


@one('ogre.snore', 2, -17, 'hostile')
def _(r, i):
    """In, like a cart over a bridge. Out, through the lips, with a small high note at the end that he would be ashamed of."""
    a, b = r.uniform(1.4, 1.7), 1.6
    in_ = say(r, a, [(0, 46), (.6, 58), (1, 50)], [(0, 'n'), (.5, 'A'), (1, 'n')], [(0, 0), (.3, .7), (.8, 1), (1, 0)], size=2., rough=.9, sub=.7, breath=.5, press=.6, flutter=.9, push=2.)
    lips = hiss(r, b, 'u', [(0, 0), (.1, 1), (1, 0)], 2.) * (.35 + .65 * np.maximum(0, np.sin(2 * np.pi * np.cumsum(np.linspace(26, 15, n(b))) / SR)))
    u = np.linspace(0, 1, n(.8))
    pipe_ = np.sin(2 * np.pi * np.cumsum(np.interp(u, [0, .5, 1], [820, 1010, 700])) / SR) * np.sin(np.pi * u) ** 1.5
    return out(mix((in_, 0), (lips, 0, a + .25), (pipe_, -17, a + .8)), -14)


@one('gust', 2, -22, ears='near')
def _(r, i):
    """One gust, from over there, through everything, and gone over there."""
    s = 4.4
    u = np.linspace(0, 1, n(s))
    e = np.sin(np.pi * u ** .75) ** 2.4
    leaf = grains(r, s, lambda q: 30 + 650 * np.sin(np.pi * q ** .75) ** 2, lambda: band(white(r, .012), 2200, 8000, 1) * decay(.012, .008) * r.uniform(.03, 1) ** 2)
    x = mix((whoosh(r, s, 330 + 420 * e, e, .9, .5), 0), (whoosh(r, s, 1500 + 900 * e, e ** 1.6, .8), -9), (norm(leaf) * e, -7))
    p = np.interp(u, [0, .35, .65, 1], [-.8, -.35, .35, .8]) * (1 if i else -1)
    return pan(x, p)
