"""Dragons. Each is its own instrument, built round one throat two metres long: Hawthorn has timber and stag in it, Dirge a drowned choir, Kiln a furnace and a gong, Vesper a whale and a brass band the size of the sun."""
import numpy as np
from synth import *
from voice import *
from book import sound
from blows import knock, crunch, OUT, HALL
from folk import many, grind, clank, tread, bowl, out
from ground import flame, creak, bubble, splashing

CAVE = dict(sec=3.2, bright=3200, dark=160, early=.035, seed=21)
LV = dict(wail=-10, shed=-15, inhale=-17, pant=-17, roar=-8.5, breath=-10, wing=-15, step=-15, hurt=-11, die=-8.5, land=-8.5)


def wyrm(name, what, takes=2, more=0.):
    def put(f):
        sound(name + '.' + what, takes, LV[what] + more, 'world', 'hostile', note=f.__doc__)(f)
        return f
    return put


def throat(r, s, pitch, vowels, loud_, size=5., layers=3, **k):
    """A chest full of voice: the throat itself; the same an octave down for the size of it; the same torn, high, for the teeth."""
    o = dict(rough=.6, sub=.4, breath=.18, press=.55, jitter=.02, flutter=.45, push=2.6, tear=.4)
    o.update(k)
    y = [(say(r, s, pitch, vowels, loud_, size=size, **o), 0)]
    if layers > 1:
        y.append((say(r, s, [(a, b * .5) for a, b in pitch], vowels, loud_, size=size * 1.3, **dict(o, sub=.2)), -1))
    if layers > 2:
        y.append((high(say(r, s, [(a, b * 2.02) for a, b in pitch], vowels, loud_, size=size * .38, **dict(o, rough=.9, flutter=.7, breath=.35, push=4)), 500), -4))
    x = mix(*y)
    e = np.interp(np.linspace(0, 1, n(s)), *zip(*loud_))
    wind = whoosh(r, s, 420, e ** 1.5, 1.1, .4) * (.6 + .4 * wander(r, s, 26))
    return mix((x / np.abs(x).max(), 0), (band(drive(x / np.abs(x).max(), 4), 380, 3200, 1), -1), (wind / np.abs(wind).max(), -8))


def wings(r, s, f, w, cloth=0.):
    """One beat: the air scooped, then the sail cracking full."""
    u = np.linspace(0, 1, n(s))
    a = np.sin(np.pi * u ** .8) ** 2
    y = mix((whoosh(r, s, f * (.5 + a), a, .7, .7), 0), (low(tilt(r, s, -6), 90) * a, 4))
    k = s * .55
    c = mix((low(knock(r, 5, 900), 3000), 1), (band(white(r, .16), 200, 1600, 1) * decay(.16, .12, .004) * (1 + cloth * wander(r, .16, 90, -1, 1)), 0), (thump(90, 34, .3 * w, .04, 2.4), 3))
    return mix((y, 0), (c, -3, k))


# ---------------------------------------------------------------- Hawthorn: timber, stag, a hill of moss

def timber(r, s, rate0=14, rate1=46, f=130):
    return mix((creak(r, s, f, rate0, rate1), 0), (creak(r, s, f * 1.63, rate0 * 1.4, rate1 * .8), -3))


def rustle(r, s, much=260):
    return grains(r, s, much, lambda: high(white(r, .005), r.uniform(1500, 6000), 1) * decay(.005, .004, .0001) * r.uniform(.03, 1) ** 2.2)


@wyrm('hawthorn', 'roar', 3)
def _(r, i):
    """A stag's call in a bull's chest: it climbs in three heaves, and the whole tree of her horns groans with it."""
    s = [2.6, 2.3, 2.9][i]
    l = [(0, 0), (.08, .7), (.2, .5), (.28, .9), (.42, .65), (.52, 1), (.85, .8), (1, 0)]
    a = throat(r, s, [(0, 58), (.1, 84), (.2, 70), (.3, 108), (.42, 88), (.55, 132), (.8, 112), (1, 54)], [(0, 'O'), (.3, 'o'), (.55, 'a'), (1, 'O')], l, 4.2)
    e = np.interp(np.linspace(0, 1, n(s)), *zip(*l))
    tm = timber(r, s)
    return hall(mix((a, 2), (tm / np.abs(tm).max() * e, -5), (rustle(r, s) * e, -7)), -9, **CAVE)


@wyrm('hawthorn', 'breath', 2)
def _(r, i):
    """Not fire. A gale out of a wood: leaves, twigs, thorn, a smell of turned earth."""
    s = 2.4
    e = env((0, 0), (.25, 1), (1.8, .85), (s, 0))
    return hall(mix((whoosh(r, s, 520 * (.7 + .5 * wander(r, s, 3)), e, 1., .5), 3), (rustle(r, s, 520) * e, 3), (crunch(r, s, 900, 4000, 60, 6) + 0, -2), (throat(r, s, [(0, 60), (.5, 72), (1, 55)], [(0, 'h'), (1, 'O')], [(0, 0), (.15, 1), (.8, .8), (1, 0)], 4.2, 2, breath=.6), -7)), -12, **CAVE)


@wyrm('hawthorn', 'wing', 3)
def _(r, i):
    """Leather and torn leaf."""
    return out(mix((wings(r, .8, 210, 1., .5), 0), (rustle(r, .6, 200), -9, .15)))


@wyrm('hawthorn', 'step', 4)
def _(r, i):
    """A root the size of a cart, put down."""
    return out(mix((tread(r, 3.4, 4), 3), (creak(r, .3, 170, 20, 40), 0, .06), (rustle(r, .25, 160), -1, .04)), -13, sec=1.3)


@wyrm('hawthorn', 'hurt', 4)
def _(r, i):
    """A bough going."""
    s = r.uniform(.6, .8)
    a = throat(r, s, [(0, 120), (.25, 165), (1, 70)], [(0, 'A'), (.5, 'a'), (1, 'O')], [(0, 0), (.08, 1), (.6, .7), (1, 0)], 4.2)
    return hall(mix((a, 0), (knock(r, 3, 1200), 0), (crunch(r, .35, 500, 3500, 140, 6), -4), (timber(r, .5, 60, 20), -8)), -11, **CAVE)


@wyrm('hawthorn', 'die', 1)
def _(r, i):
    """The oldest tree in the wood, felled, and at the end, birds."""
    s = 3.6
    a = throat(r, s, [(0, 130), (.12, 150), (.4, 88), (.7, 60), (1, 32)], [(0, 'a'), (.4, 'o'), (1, 'u')], [(0, 0), (.04, 1), (.4, .8), (.75, .5), (1, 0)], 4.6)
    y = [(a, 1), (timber(r, 2.4, 8, 70), -2, 1.2)]
    y += [(mix((knock(r, 3, 800), 0), (thump(120, 40, .5, .04, 2.4), 0)), -3, 1.98)]
    y += [(mix((knock(r, 4, 900), 9), (thump(100, 27, 1.3, .08, 3., .8), 4), (crunch(r, 1.1, 500, 4500, 160, 8), 6), (rustle(r, 1.6, 700) * np.linspace(1, 0, n(1.6)) ** 1.5, 6)), 1, 3.55), (mix((knock(r, 3, 1100), 3), (thump(110, 40, .6, .05, 2.6), 0), (rustle(r, .9, 900) * np.linspace(1, 0, n(.9)) ** 1.5, 0)), -4, 6.5)]
    for k in range(14):
        y.append((chirrup(r, r.uniform(2600, 4600)), -11 + r.uniform(-4, 2), 7.05 + 2.4 * r.uniform() ** 1.4))
    return hall(mix(*y), -9, **CAVE)


def chirrup(r, f):
    """One small bird, one remark."""
    y, at = [], 0
    for _ in range(r.integers(2, 6)):
        s = r.uniform(.03, .09)
        u = np.linspace(0, 1, n(s))
        g = f * r.uniform(.8, 1.25)
        y.append((np.sin(2 * np.pi * np.cumsum(g * (1 + r.uniform(-.3, .3) * u + .1 * np.sin(np.pi * u))) / SR) * np.sin(np.pi * u) ** 1.3, 0, at))
        at += s + r.uniform(.01, .05)
    return mix(*y)


@wyrm('hawthorn', 'land', 2)
def _(r, i):
    """She comes down on all four and the hollow rings."""
    return out(mix((knock(r, 4, 900), 14), (struck(mix((tread(r, 6, 6), 6), (thump(80, 26, 1.1, .07, 3., .8), 5), (band(white(r, .5), 150, 1600, 1) * decay(.5, .4, .004), 5)), 6, .08), 0), (tread(r, 4, 4), 0, .13), (rustle(r, .9, 520) * np.linspace(1, 0, n(.9)), 6, .05), (timber(r, .6, 40, 12), 2, .1)), -10, sec=2.)


# ---------------------------------------------------------------- Dirge: a drowned choir

NAVE = dict(sec=4.6, bright=3600, dark=260, early=.05, seed=17)


def choir(r, s, notes, vowels, loud_, each=3, **k):
    o = dict(size=1.15, breath=.22, press=.8, rough=.06, push=1.1, jitter=.009)
    o.update(k)
    y = [(many(r, s, [(a, b * f) for a, b in ((0, .985), (.12, 1), (.8, 1), (1, .97))], vowels, loud_, each, .006, **o), g) for f, g in notes]
    y = mix(*y)
    return y / np.abs(y).max()


@wyrm('dirge', 'roar', 3)
def _(r, i):
    """Thin and terrible: a wail an octave over a man, with a choir under the water singing the same note late, D and E flat, and a rattle of ribs."""
    s = [2.8, 2.4, 3.1][i]
    a = say(r, s, [(0, 220), (.18, 587), (.3, 622), (.65, 560), (1, 196)], [(0, 'u'), (.2, 'a'), (.7, 'e'), (1, 'u')], [(0, 0), (.15, .9), (.3, 1), (.7, .8), (1, 0)], size=1.9, rough=.45, sub=.35, breath=.25, press=.55, flutter=.4, push=2.6, wide=1.4, tear=.3)
    b = throat(r, s, [(0, 73), (.3, 98), (1, 62)], [(0, 'u'), (.3, 'O'), (1, 'u')], [(0, 0), (.25, 1), (.7, .8), (1, 0)], 4.6, 2, rough=.4)
    c = choir(r, s, ((146.8, 0), (155.6, -3), (293.7, -4)), [(0, 'u'), (.4, 'a'), (1, 'u')], [(0, 0), (.4, 1), (.75, .8), (1, 0)])
    return hall(mix((a, 0), (b, 0), (c, -5, .12)), -5, **NAVE)


@wyrm('dirge', 'breath', 2)
def _(r, i):
    """Black water and grave-cold, poured: a long hush with voices in it."""
    s = 2.4
    e = env((0, 0), (.3, 1), (1.8, .8), (s, 0))
    b = grains(r, s, 90, lambda: bubble(r, 10 ** r.uniform(2.2, 3.2), r.uniform(.02, .08), .5) * r.uniform(.05, 1))
    return hall(mix((whoosh(r, s, 900 * (.8 + .3 * wander(r, s, 2)), e, .9, .3), 1), (b * e, 0), (choir(r, s, ((110, 0), (116.5, -2)), [(0, 'h'), (1, 'u')], [(0, 0), (.2, 1), (.8, .8), (1, 0)], breath=.7), -5)), -7, **NAVE)


@wyrm('dirge', 'wing', 3)
def _(r, i):
    """Wet sailcloth with holes in it."""
    s = .62
    w = np.sin(np.pi * np.linspace(0, 1, n(s))) ** 2
    return hall(mix((wings(r, s, 330, .7, .9), 0), (np.sin(2 * np.pi * np.cumsum(620 + 300 * w) / SR) * w ** 3, -21), (splashing(r, .3), -15, .3)), -12, **NAVE)


@wyrm('dirge', 'step', 4, -3)
def _(r, i):
    """A wing-knuckle in shallow water, and the ribs over it."""
    from folk import rattle
    return hall(mix((splashing(r, .4, 1.6), 0), (thump(100, 42, .25, .03, 2.2), 4), (rattle(r, .2, 50, 400, 1400), -9, .05)), -11, **NAVE)


@wyrm('dirge', 'hurt', 4)
def _(r, i):
    """The wail, struck out of her."""
    s = r.uniform(.55, .7)
    a = say(r, s, [(0, 620), (.2, 760), (1, 300)], [(0, 'e'), (1, 'O')], [(0, 0), (.07, 1), (.5, .7), (1, 0)], size=1.9, rough=.6, sub=.4, breath=.25, flutter=.4, push=3.)
    return hall(mix((a, 0), (throat(r, s, [(0, 98), (1, 62)], [(0, 'O'), (1, 'u')], [(0, 0), (.08, 1), (1, 0)], 4.6, 2), -2)), -7, **NAVE)


@wyrm('dirge', 'die', 1)
def _(r, i):
    """The wail comes down and down until it is a choir, and the choir, for once, reaches the end of the line: D."""
    a = say(r, 2.6, [(0, 640), (.15, 700), (.6, 392), (1, 293.7)], [(0, 'a'), (.6, 'O'), (1, 'u')], [(0, 0), (.05, 1), (.6, .7), (1, 0)], size=1.7, rough=.35, sub=.25, breath=.25, flutter=.3, push=2.2)
    y = [(a, 1)]
    for k, (ns, at, s) in enumerate((((174.6, 220, 349.2), 1.6, 1.6), ((164.8, 220, 329.6), 2.8, 1.7), ((146.8, 220, 293.7, 440), 4.0, 3.2))):
        y.append((choir(r, s, [(f, -2 * j) for j, f in enumerate(ns)], [(0, 'u'), (.3, 'a'), (1, 'u')], [(0, 0), (.25, 1), (.7, .8), (1, 0)]), -4 + k, at))
    return hall(mix(*y, (splashing(r, 1.6, 4), 1, 2.45), (thump(80, 30, 1., .07, 2.8), 7, 2.45), (splashing(r, 1.2, 2.5), -5, 5.95), (thump(90, 38, .6, .05, 2.6), -1, 5.95)), -4, **NAVE)


@wyrm('dirge', 'land', 2)
def _(r, i):
    """Into the nave: water thrown up to the windows, and falling back."""
    return hall(mix((knock(r, 4, 1000), 13), (splashing(r, 1.7, 5), 3), (struck(thump(95, 30, .9, .06, 2.8), 6, .08), 9), (splashing(r, 1.6, 2), -3, .5)), -8, **NAVE)


# ---------------------------------------------------------------- Kiln: a furnace with a gong in it

FORGE = dict(sec=3., bright=4200, dark=170, early=.04, seed=21)


def furnace(r, s, e, big_=3.):
    return mix((flame(r, s, big_, 13, 50) * e, 0), (whoosh(r, s, 160, e, 1.2, .8), 2))


def iron(r, x, f=62):
    """x said inside a boiler."""
    p = plate(f, 26, np.random.default_rng(11), .85)
    ir = ring(.9, p, .8 / (1 + p / 500) + .03, 1 / (1 + p / 500), r, .0004)
    y = signal.fftconvolve(x, ir / np.sqrt((ir ** 2).sum()))[:len(x) + n(.5)]
    return y / np.abs(y).max()


@wyrm('kiln', 'roar', 3)
def _(r, i):
    """Bellows drawn, then the doors thrown open: a voice inside a boiler, the plates of him ringing with it."""
    s = [2.2, 1.9, 2.5][i]
    d = .4
    l = [(0, 0), (.03, 1), (.14, .7), (.24, .42), (.4, .95), (.52, .8), (.72, .4), (.86, .16), (1, 0)]
    v = throat(r, s, [(0, 62), (.08, 98), (.24, 72), (.42, 104), (.7, 74), (1, 42)], [(0, 'O'), (.15, 'a'), (.7, 'A'), (1, 'O')], l, 4.8, rough=.7)
    e = np.interp(np.linspace(0, 1, n(s)), *zip(*l)) ** 1.25 * (.62 + .38 * wander(r, s, 17))  # it catches, chokes, and catches again
    v, boiler = v * (.35 + .65 * e), iron(r, v * (.3 + .7 * e))
    draw = whoosh(r, d, np.linspace(250, 700, n(d)), np.linspace(0, 1, n(d)) ** 1.5, .5)
    return hall(mix((draw, -9), (boiler, 2, d), (v, -2, d), (furnace(r, s, e), -1, d), (clank(r, 120, 1.2, 26), -5, d), (struck(thump(110, 32, .7, .06, 3.), 5, .08), 6, d), (knock(r, 4, 1300), 6, d)), -11, **FORGE)


@wyrm('kiln', 'breath', 2, 1)
def _(r, i):
    """The furnace itself. A river of it, tearing, with slag spitting out."""
    s = 2.6
    e = env((0, 0), (.12, 1), (2.0, .9), (s, 0))
    f = whoosh(r, s, 480 * (.8 + .4 * wander(r, s, 5)), e, 1.1, .7) * (.55 + .45 * wander(r, s, 31))
    return hall(mix((f, 4), (furnace(r, s, e, 2.), 4), (band(white(r, s), 1800, 9000, 1) * e * wander(r, s, 24) ** 1.5, -10), (thump(150, 36, .6, .05, 3.), 6)), -11, **FORGE)


@wyrm('kiln', 'wing', 3)
def _(r, i):
    """Doors, more than wings."""
    return hall(mix((wings(r, .85, 150, 1.2), 0), (clank(r, 260, .3), -13, .45), (creak(r, .4, 300, 30, 60), -14)), -12, **FORGE)


@wyrm('kiln', 'step', 4, 1)
def _(r, i):
    """An anvil that walks."""
    return hall(mix((tread(r, 4, 3), 3), (clank(r, 210, .5, 24), 3), (knock(r, 3, 1100), 6), (grind(r, .25), -5, .08)), -12, **FORGE)


@wyrm('kiln', 'hurt', 4, 1)
def _(r, i):
    """A plate struck off him, hot."""
    s = .55
    v = throat(r, s, [(0, 110), (.2, 130), (1, 66)], [(0, 'A'), (1, 'O')], [(0, 0), (.08, 1), (1, 0)], 4.8, rough=.7)
    return hall(mix((iron(r, v), 0), (clank(r, 170, .9, 26), 4), (knock(r, 2, 2600), 10), (grains(r, .5, lambda u: 120 * (1 - u), lambda: high(white(r, .012), 4000, 1) * decay(.012, .01) * r.uniform(.05, 1)), -8)), -11, **FORGE)


@wyrm('kiln', 'die', 1)
def _(r, i):
    """The fire goes out of him all at once and into every hearth in the country: he cools, ticking, and one great plate of him cracks."""
    s = 2.8
    l = [(0, 0), (.04, 1), (.5, .8), (1, 0)]
    v = throat(r, s, [(0, 110), (.1, 125), (.6, 62), (1, 30)], [(0, 'a'), (.5, 'O'), (1, 'u')], l, 5., rough=.7)
    e = np.interp(np.linspace(0, 1, n(s)), *zip(*l))
    y = [(iron(r, v), 1), (v, -3), (furnace(r, s, e), 0), (thump(110, 25, 1.5, .1, 3.2, .8), 4, 2.6), (clank(r, 85, 2.4, 30), 4, 2.6), (knock(r, 4, 1300), 11, 2.6)]
    y += [(whoosh(r, 1.6, np.linspace(200, 1100, n(1.6)), env((0, 0), (.5, 1), (1.6, 0)) ** 1.5, .8, .4), 1, 2.7)]
    # what is left in him comes out in two more bursts; he is down at 5.45, and cracks, cooling, at 6.2 and 7
    for k, at in enumerate((3.2, 3.8)):
        y.append((mix((thump(130, 34, .7, .05, 3.), 3), (knock(r, 3, 1500), 5), (furnace(r, .9, np.linspace(1, 0, n(.9)) ** 1.5), 0)), -2 - 2 * k, at))
    y.append((mix((thump(100, 26, 1.2, .08, 3.2, .8), 4), (clank(r, 70, 2., 26), 3), (knock(r, 4, 1000), 8), (crunch(r, .9, 500, 4500, 140, 8), 2)), 0, 5.45))
    for k, at in enumerate((6.2, 7.)):
        y.append((mix((ring(1.4, plate(150 - 20 * k, 14, r), 1., 1, r, .0004), 0), (knock(r, 1.6, 2600), 5)), -5 - 2 * k, at))
    at = 5.9
    for k in range(13):
        y.append((ring(.2, [r.uniform(1300, 3200), r.uniform(3000, 5200)], [.12, .06], [1, .5], r, .0002), -13 - .8 * k, at))
        at += .1 * 1.2 ** k
    return hall(mix(*y), -9, **FORGE)


@wyrm('kiln', 'land', 2)
def _(r, i):
    """Forty tons of slag arriving."""
    return hall(mix((struck(mix((tread(r, 7, 5), 6), (thump(85, 24, 1.3, .08, 3.2, .8), 5), (clank(r, 110, 1.4, 30), 5)), 6, .08), 0), (grind(r, .8), 0, .1), (knock(r, 4, 1100), 15)), -13, **FORGE)


# ---------------------------------------------------------------- Vesper: the sun has a voice

SKY = dict(sec=5.5, bright=4500, dark=140, early=.07, seed=33)


def sing(r, s, pitch, loud_, bright=9, beats=.004):
    """Not a throat so much as a horn a mile long: every overtone in order, leaning on one another, opening as it swells."""
    f = curve(s, *pitch)
    a = np.interp(np.linspace(0, 1, n(s)), *zip(*loud_))
    y = np.zeros(n(s))
    for d in (-1, .35, 1):
        ph = 2 * np.pi * np.cumsum(f * (1 + d * beats) * (1 + .003 * wander(r, s, 5, -1, 1))) / SR
        for h in range(1, 34):
            if f.max() * h > 12000:
                break
            y += np.sin(ph * h + h * d) * np.minimum(1, a * 1.02) ** (1 + h / bright) / h ** .75
    return drive(y / np.abs(y).max(), 1.8)


@wyrm('vesper', 'roar', 3, 1)
def _(r, i):
    """A whale's glide and a wall of horns: up from the bottom of hearing through D and A to the high D, and it does not hurry. Under everything, the sun."""
    s = [4., 3.4, 4.4][i]
    l = [(0, 0), (.12, .3), (.3, .5), (.36, .42), (.5, 1), (.62, .8), (.72, .85), (.86, .35), (1, 0)]
    a = sing(r, s, [(0, 36.7), (.18, 73.4), (.3, 76), (.48, 110), (.55, 146.8), (.8, 143), (1, 73.4)], l)
    b = throat(r, s, [(0, 40), (.5, 78), (.8, 74), (1, 38)], [(0, 'u'), (.45, 'a'), (.8, 'o'), (1, 'u')], l, 6.5, rough=.5)
    c = say(r, s, [(0, 293), (.45, 587), (.6, 880), (.8, 830), (1, 440)], [(0, 'u'), (.5, 'i'), (1, 'u')], [(0, 0), (.4, .3), (.6, 1), (.8, .7), (1, 0)], size=2.2, breath=.1, press=.75, rough=.1, push=1.2)
    return hall(mix((a, 1), (b, 0), (c, -11), (low(tilt(r, s, -6), 70) * np.interp(np.linspace(0, 1, n(s)), *zip(*l)), -5)), -6, **SKY)


@wyrm('vesper', 'breath', 2, 1)
def _(r, i):
    """Daylight, too much of it: a white roar with a chord burning inside."""
    s = 3.
    e = env((0, 0), (.4, 1), (2.3, .9), (s, 0))
    ch = sum(sing(r, s, [(0, f), (.5, f * 1.01), (1, f)], [(0, 0), (.15, 1), (.8, .9), (1, 0)], 14) for f in (73.4, 110, 146.8, 185))
    return hall(mix((ch / np.abs(ch).max(), -4), (whoosh(r, s, 1100 * (.85 + .3 * wander(r, s, 4)), e, 1.2, .8) * (.7 + .3 * wander(r, s, 22)), 2), (low(tilt(r, s, -6), 80) * e, 4)), -8, **SKY)


@wyrm('vesper', 'wing', 3, 1)
def _(r, i):
    """Six of them, one after another down the length of her."""
    return hall(mix(*[(wings(r, 1.1, 130, 1.6, .2), -2 * k, .16 * k) for k in range(3)]), -10, **SKY)


@wyrm('vesper', 'step', 3)
def _(r, i):
    """She hardly ever does."""
    return hall(mix((tread(r, 6, 3), 4), (bowl(r, 146.8, 1.4, 1.), 1)), -10, **SKY)


@wyrm('vesper', 'hurt', 4)
def _(r, i):
    """A crack across the note."""
    s = .9
    a = sing(r, s, [(0, 146.8), (.2, 196), (1, 98)], [(0, 0), (.06, 1), (.5, .7), (1, 0)])
    return hall(mix((a, 0), (throat(r, s, [(0, 90), (.2, 116), (1, 58)], [(0, 'a'), (1, 'o')], [(0, 0), (.06, 1), (1, 0)], 6.5), 0), (knock(r, 2.4, 2200), 1), (bowl(r, 587.3, 1.2, 1.), -9)), -7, **SKY)


@wyrm('vesper', 'die', 1, 1)
def _(r, i):
    """She lets go of the sun. The great note comes down a step at a time, A, F, E, and, at last, D; and then it is only breathing."""
    y = []
    at = 0.
    for k, (f, s) in enumerate(((220, 1.5), (174.6, 1.5), (164.8, 2.0), (146.8, 3.8))):
        y.append((sing(r, s + .35, [(0, f * (1.12 if k == 0 else 1.03)), (.15, f), (.85, f), (1, f * .98)], [(0, 0), (.14, 1), (.75, .85), (1, 0)], 10 - 1.8 * k), -1.5 * k, at))
        y.append((throat(r, s + .2, [(0, f * .5), (1, f * .48)], [(0, 'a'), (1, 'o')], [(0, 0), (.15, 1), (1, 0)], 6.5, 2, rough=.4 - .1 * k), -3 - 3 * k, at))
        at += s
    for k, a in enumerate((1.7, 2.4, 3.1, 3.8, 4.5, 5.1)):
        y.append((mix(*[(ring(1.8, np.array([1, 2.01, 2.98]) * f, [1.5, .8, .4], [1, .4, .2], r, .0006), r.uniform(-7, 0), r.uniform(0, .45)) for f in r.choice([587.3, 698.5, 880, 1174.7, 1318.5, 1760], 5)]), -13 - k, a))
    y += [(ring(5., np.array([73.4, 146.8, 220, 293.7, 370]), 4.5, [1, .8, .6, .5, .4], r, .02, .001), -9, 6.5), (thump(70, 28, 1.6, .1, 2.6), 6, 5.)]
    y += [(hiss(r, 1.8, 'u', [(0, 0), (.4, 1), (1, 0)], 3.), -17 - 4 * k, 7.6 + 2.1 * k) for k in range(2)]
    return hall(mix(*y), -6, **SKY)


@wyrm('vesper', 'land', 2, 1)
def _(r, i):
    """An island, late."""
    return hall(mix((struck(mix((tread(r, 8, 4), 6), (thump(70, 23, 1.8, .1, 3.2, .8), 6)), 6, .09), 0), (sing(r, 1.6, [(0, 55), (.5, 40), (1, 36.7)], [(0, 0), (.15, 1), (1, 0)]), -3, .05), (splashing(r, 1.6, 6), -1, .1), (knock(r, 4, 1100), 14)), -11, **SKY)


# ---------------------------------------------------------------- ours

def pup(name, takes, level):
    def put(f):
        sound('pup.' + name, takes, level, 'world', 'neutral', note=f.__doc__)(f)
        return f
    return put


NEST = dict(sec=.5, bright=6000, seed=4)


def peep(r, s, pts, v=(('i'), ('e')), l=((0, 0), (.15, 1), (.7, .8), (1, 0)), **k):
    o = dict(size=.3, rough=.04, breath=.07, press=.78, jitter=.006, push=1.05)
    o.update(k)
    c = r.uniform(.96, 1.05)
    return say(r, s, [(a, b * c) for a, b in pts], [(j / max(1, len(v) - 1), x) for j, x in enumerate(v)], list(l), **o)


@pup('chirp', 7, -23)
def _(r, i):
    """Seven remarks. 1 hello. 2 what's that? 3 look! 4 again! 5 hm. 6 (delighted) 7 (to itself)."""
    q = [[(.15, [(0, 780), (.5, 1250), (1, 1100)], 0)],
         [(.09, [(0, 820), (1, 900)], 0), (.24, [(0, 760), (.4, 900), (1, 1650)], .13)],
         [(.08, [(0, 1200), (1, 1500)], 0), (.08, [(0, 1250), (1, 1600)], .11), (.16, [(0, 1100), (.4, 1700), (1, 1300)], .22)],
         [(.07, [(0, 1050), (1, 1350)], .1 * k) for k in range(4)],
         [(.3, [(0, 700), (.5, 640), (1, 720)], 0)],
         [(.42, [(0, 900), (.2, 1400), (.45, 1150), (.7, 1700), (1, 1300)], 0)],
         [(.1, [(0, 660), (1, 780)], 0), (.12, [(0, 880), (1, 700)], .16), (.1, [(0, 620), (1, 740)], .36)]][i]
    f = .0 if i != 5 else .5
    return hall(mix(*[(peep(r, s, p, v=('u', 'e') if i in (4, 6) else ('i', 'e', 'i'), flutter=f), 0, at) for s, p, at in q]), -17, **NEST)


@pup('purr', 2, -26)
def _(r, i):
    """Twenty-six knocks a second, in and out, through a nose that is slightly blocked."""
    y, at = [], 0.
    for k in range(4):
        s = [.75, .6][k % 2]
        c = say(r, s, [(0, 25), (.5, [27, 23][k % 2]), (1, 25)], [(0, 'n'), (.5, 'O'), (1, 'n')], [(0, 0), (.2, 1), (.8, .9), (1, 0)], size=.55, rough=.35, breath=.3, press=.35, push=2.2)
        y += [(c, -3 * (k % 2), at), (hiss(r, s, 'n', [(0, 0), (.4, 1), (1, 0)], .4), -19, at)]
        at += s + .04
    y.append((peep(r, .12, [(0, 720), (1, 860)], ('n', 'u')), -9, at - .5))
    return mix(*y)


@pup('spark', 4, -20)
def _(r, i):
    """'Ptchoo'. A sneeze with a match in it."""
    sn = band(white(r, .09), 1800, 9000, 1) * decay(.09, .08, .004)
    return hall(mix((peep(r, .08, [(0, 900), (1, 1500)], ('n', 'i')), -5), (stop_(r), 0, .08), (sn, 0, .085), (whoosh(r, .22, np.linspace(1600, 700, n(.22)), decay(.22, .18, .004), .6), -1, .09), (flame(r, .35, .5, 25, 110) * np.linspace(1, 0, n(.35)) ** 2, 2, .09)), -16, **NEST)


def stop_(r):
    from folk import stop
    return stop(r, 't')


@pup('growl', 3, -22)
def _(r, i):
    """As fierce as a kettle. It believes it completely."""
    s = r.uniform(.6, .8)
    return hall(mix((peep(r, s, [(0, 150), (.6, 210), (1, 240)], ('n', 'r', 'e'), size=.42, rough=.6, sub=.4, flutter=.5, breath=.15, press=.5, push=2.), 0), (peep(r, .07, [(0, 900), (1, 1200)]), -6, s - .03)), -17, **NEST)


@pup('roar', 3, -18)
def _(r, i):
    """The first roar: a great breath in, a small brave 'raaa', it cracks an octave up in the middle, and a hiccup."""
    s = [.75, .6, .9][i]
    a = peep(r, s, [(0, 330), (.2, 470), (.52, 450), (.56, 1010), (.68, 960), (.72, 480), (1, 330)], ('r', 'A', 'a', 'e'), size=.42, rough=.5, sub=.3, flutter=.3, breath=.12, press=.55, push=2.2, l=((0, 0), (.1, 1), (.8, .9), (1, 0)))
    return hall(mix((hiss(r, .35, 'h', [(0, 0), (.85, 1), (1, 0)], .4), -15), (a, 0, .37), (peep(r, .055, [(0, 700), (1, 1500)], ('u', 'i')), -3, .37 + s + .13)), -15, **NEST)


@pup('fetch', 3, -21)
def _(r, i):
    """Trotting back with it in its mouth: 'mrf, mrf, mrf', and set down with a chirp."""
    y = [(peep(r, .1, [(0, 420), (.5, 560), (1, 470)], ('n', 'n'), size=.45, breath=.1), -k, .15 * k) for k in range(3)]
    return hall(mix(*y, (peep(r, .16, [(0, 900), (.6, 1500), (1, 1300)], ('i', 'e')), 0, .56)), -17, **NEST)


@pup('sleep', 2, -30)
def _(r, i):
    """A very small snore, with a whistle on the way out."""
    a = peep(r, .7, [(0, 60), (1, 72)], ('n', 'r'), size=.4, rough=.8, flutter=.8, breath=.5, l=((0, 0), (.6, 1), (1, 0)))
    u = np.linspace(0, 1, n(.7))
    return mix((a, 0), (np.sin(2 * np.pi * np.cumsum(1300 - 350 * u) / SR) * np.sin(np.pi * u) ** 2, -14, .95), (hiss(r, .7, 'u', [(0, 0), (.3, 1), (1, 0)], .4), -10, .95))


# ---------------------------------------------------------------- the breath before: what tells you

def drawn(r, s, size, f0, f1, wet=0.):
    """Air going in: it climbs, and stops as if a door were shut on it."""
    e = np.interp(np.linspace(0, 1, n(s)), [0, .75, .93, 1], [0, .7, 1, 0]) ** 1.6
    return mix((whoosh(r, s, np.linspace(f0, f1, n(s)), e, .5, .5), 0), (hiss(r, s, 'O', [(0, 0), (.9, 1), (1, 0)], size), -3), (high(white(r, s), 2500, 1) * e ** 2, -17 + wet))


@wyrm('hawthorn', 'inhale', 2)
def _(r, i):
    """Every leaf in the wood goes a yard towards her."""
    s = [.85, .75][i]
    return hall(mix((drawn(r, s, 3.4, 160, 620), 0), (rustle(r, s, 1100) * np.linspace(.1, 1, n(s)) ** 2, 1), (timber(r, s, 10, 40), -7)), -13, **CAVE)


@wyrm('dirge', 'inhale', 2)
def _(r, i):
    """Through water, and through his ribs, which are open."""
    s = [.75, .65][i]
    return hall(mix((drawn(r, s, 1.9, 240, 1250), 0), (grains(r, s, 60, lambda: bubble(r, r.uniform(180, 600), .06, .5) * r.uniform(.2, 1)), 0)), -8, **NAVE)


@wyrm('kiln', 'inhale', 2)
def _(r, i):
    """One pull of the bellows, leather and all, and the coals answering."""
    s = [.6, .55][i]
    e = np.linspace(0, 1, n(s)) ** 1.5
    return hall(mix((drawn(r, s, 4., 130, 520), 0), (creak(r, s, 210, 14, 34, .5), -6), (furnace(r, s, e), -5)), -10, **FORGE)


@wyrm('vesper', 'inhale', 2)
def _(r, i):
    """The light goes out of the air for a moment."""
    s = [.95, .85][i]
    e = np.linspace(0, 1, n(s)) ** 2.2
    e[-n(.03):] *= np.linspace(1, 0, n(.03))
    glow = sum(np.sin(2 * np.pi * f * t(s) * (1 + .03 * np.linspace(0, 1, n(s)))) * a for f, a in ((293.7, 1), (440, .7), (587.3, .6), (880, .4), (1174.7, .25))) * e
    return hall(mix((drawn(r, s, 4.6, 120, 760), 0), (glow * .3, -4)), -9, **SKY)


# ---------------------------------------------------------------- what they do to things

@sound('jaws', 3, -10, 'world', 'hostile')
def _(r, i):
    """Two rows of teeth, each as long as a knife, meeting where you were: ivory on ivory, a wet clap of cheek, and the air shut out between them."""
    teeth = [(ring(.09, np.array([1, 2.3, 4.1]) * r.uniform(700, 1700), [.05, .025, .012], [1, .7, .4], r, .0002), r.uniform(-7, 0), abs(r.normal(0, .009))) for _ in range(9)]
    return hall(mix((mix(*teeth), 3), (knock(r, 2.5, 1500), 3), (thump(170, 58, .2, .015, 2.6), 5), (band(white(r, .09), 500, 3800, 1) * decay(.09, .06, .002), -3), (whoosh(r, .16, np.linspace(300, 900, n(.16)), np.linspace(0, 1, n(.16)) ** 2, .6), -8)), -13, **CAVE)


@sound('clang', 4, -10, 'world', 'hostile')
def _(r, i):
    """Kiln, hammering on himself: a plate the size of a door, struck with another."""
    f = (118, 104, 131, 97)[i]
    return hall(mix((struck(ring(2., plate(f, 70, r), 1.7 / (1 + plate(f, 70, np.random.default_rng(3)) / 1100) + .06, 1 / (1 + np.arange(70) / 16) ** .7, r, .0005, .0012), 7, .06), 0), (knock(r, 4, 1700), 13), (thump(150, 52, .35, .02, 2.8), 4)), -10, **FORGE)


@sound('tree.creak', 3, -17, 'world', 'block')
def _(r, i):
    """Something a hundred years old has begun to lean."""
    s = [1.3, 1.6, 1.1][i]
    snap = [(knock(r, 1.2, r.uniform(1400, 2600)), r.uniform(-19, -11), r.uniform(.3, s)) for _ in range(5)]
    return hall(mix((timber(r, s, 9, 34, r.uniform(105, 150)), 2), *snap), -12, **CAVE)


@sound('tree.fall', 3, -9, 'world', 'block')
def _(r, i):
    """The crack, the long rush of its own leaves, the ground, and bits of it coming down after."""
    at = [.75, .65, .85][i]
    crack = mix((knock(r, 3, 2200), 8), (crunch(r, .3, 900, 6000, 260, 5), 4), (thump(210, 90, .12, .01, 2.6), 0))
    rush = rustle(r, at + .5, 900) * np.interp(np.linspace(0, 1, n(at + .5)), [0, .6, 1], [.05, 1, 0]) ** 1.5
    hit = mix((thump(105, 32, .8, .05, 3., .7), 6), (knock(r, 4, 900), 9), (crunch(r, .7, 500, 4500, 170, 7), 5))
    bits = grains(r, 1.2, lambda u: 22 * (1 - u) ** 2, lambda: ring(.06, np.array([1, 1.9, 3.1]) * r.uniform(500, 1500), [.03, .02, .01], [1, .6, .4], r, .0004) * r.uniform(.1, 1))
    return hall(mix((crack, -3), (timber(r, at, 18, 60, 130), -3, .05), (rush, 1, .05), (hit, 0, at), (bits, -9, at + .12)), -11, **CAVE)


@sound('thorn.stir', 3, -20, 'world', 'hostile')
def _(r, i):
    """Roots moving under your feet: the warning. Earth lifting, a tight wooden twist that gets tighter."""
    s = [.7, .62, .78][i]
    return hall(mix((creak(r, s, r.uniform(300, 380), 14, 70, .15), 0), (crunch(r, s, 180, 1500, 90, 3) * np.linspace(.2, 1, n(s)), 2), (low(tilt(r, s, -5), 130) * np.linspace(0, 1, n(s)) ** 2 * 2, 0)), -16, **CAVE)


@sound('thorn.rise', 4, -11, 'world', 'hostile')
def _(r, i):
    """And up: the ground splits, green wood thrusts through it, a whip of thorns."""
    return hall(mix((thump(140, 48, .3, .02, 2.8), 4), (crunch(r, .3, 400, 4500, 260, 5), 4), (knock(r, 2.4, 1400), 5), (whoosh(r, .28, np.linspace(500, 1900, n(.28)), env((0, 0), (.06, 1), (.28, 0)) ** 1.3, .3), 1), (creak(r, .3, 420, 60, 120), -1, .04),
                    (rustle(r, .45, 240) * np.linspace(1, 0, n(.45)), -5, .06)), -13, **CAVE)


@sound('spring', 1, -12, 'both', 'player')
def _(r, i):
    """Eleven years of it, let go at once: a warm chord opening from low to high, a wind with petals in it, water starting to run, and every bird there is."""
    y = [(pan(sum(ring(5., np.array([1, 2, 3.01]) * f * c, [4.2, 2.4, 1.2], [1, .35, .12], r, .05) for c in (1, 1.003)), p), g, a) for f, p, g, a in ((146.8, 0, -4, 0), (220, -.3, -6, .1), (293.7, .3, -7, .2), (370, -.5, -8, .32), (440, .5, -9, .45), (587.3, -.2, -11, .6), (740, .35, -13, .78), (880, 0, -15, .98), (1174.7, .6, -18, 1.2))]
    y.append((pan(thump(98, 36.7, 1.4, .1, 2.2, .6), 0), 0))
    e = env((0, 0), (.25, 1), (3.2, 0)) ** 1.6
    y.append((np.stack([whoosh(r, 3.2, 300 + 900 * e, e, .8, .4) for _ in (0, 1)], 1), -5))
    y.append((np.stack([rustle(r, 3.2, 500) * e for _ in (0, 1)], 1), -6))
    y.append((np.stack([grains(r, 3.4, 60, lambda: bubble(r, 10 ** r.uniform(2.7, 3.4), .03) * r.uniform(.05, 1) ** 2) * np.interp(np.linspace(0, 1, n(3.4)), [0, .4, 1], [0, 1, 0]) for _ in (0, 1)], 1), -14, .9))
    for k in range(22):
        y.append((pan(chirrup(r, r.uniform(2500, 5200)), r.uniform(-.9, .9)), -15 + r.uniform(-5, 2), .8 + 3.6 * r.uniform() ** 1.3))
    return hall(mix(*y), -8, sec=3., bright=5600, dark=240, early=.035, seed=33)


# ---------------------------------------------------------------- spent: now is the time

def spent(r, s, size, f, lo, hi):
    """A great breath let go: wide open at first, then only what is left, with a groan in the bottom of it that nobody meant to make."""
    e = env((0, 0), (.07, 1), (.2, .6), (s, 0)) ** 1.4
    w = whoosh(r, s, np.interp(np.linspace(0, 1, n(s)), [0, .15, 1], [lo, hi, lo * .8]), e, .8, .4)
    g = say(r, s, [(0, f * 1.12), (.25, f), (1, f * .72)], [(0, 'a'), (1, 'u')], [(0, 0), (.15, 1), (.5, .5), (1, 0)], size=size, breath=.6, press=.35, rough=.35, sub=.3)
    return mix((w / np.abs(w).max(), 0), (g / np.abs(g).max(), -7))


@wyrm('hawthorn', 'pant', 3)
def _(r, i):
    """Warm, and leaves in it."""
    s = [.62, .56, .66][i]
    return hall(mix((spent(r, s, 3.4, 62, 240, 620), 0), (rustle(r, s, 420) * np.linspace(1, .1, n(s)), -6), (timber(r, s, 26, 9), -13)), -14, **CAVE)


@wyrm('dirge', 'pant', 3)
def _(r, i):
    """Half of it goes out between his ribs, through water."""
    s = [.6, .54, .64][i]
    return hall(mix((spent(r, s, 2., 98, 420, 1300), 0), (grains(r, s, 90, lambda: bubble(r, r.uniform(160, 520), .06, .5) * r.uniform(.2, 1)), -4, .04)), -9, **NAVE)


@wyrm('kiln', 'pant', 3)
def _(r, i):
    """The bellows sagging, and cinders shaken down."""
    s = [.62, .56, .66][i]
    e = env((0, 0), (.06, 1), (s, 0)) ** 1.5
    return hall(mix((spent(r, s, 4., 52, 190, 520), 0), (furnace(r, s, e), -6), (grains(r, s, 34, lambda: tick(r, 10 ** r.uniform(3., 3.6), r.uniform(8, 22)) * r.uniform(.1, 1) ** 2), -13, .1), (creak(r, s, 190, 30, 10, .4), -13)), -12, **FORGE)


@wyrm('dirge', 'wail', 2)
def _(r, i):
    """He calls, and they get up. One long falling cry, a minor third and then a tritone, answered from under the floor by men who have been there for some time."""
    s = [3.0, 2.7][i]
    a = say(r, s, [(0, 330), (.12, 698), (.45, 659), (.55, 554), (.8, 494), (1, 311)], [(0, 'u'), (.15, 'a'), (.6, 'o'), (1, 'u')], [(0, 0), (.1, 1), (.5, .9), (.8, .6), (1, 0)], size=1.7, rough=.3, sub=.25, breath=.3, press=.5, flutter=.3, push=2., wide=1.3, tear=.2)
    b = choir(r, s * .9, ((146.8, 0), (174.6, -2), (207.7, -4)), [(0, 'u'), (.5, 'o'), (1, 'u')], [(0, 0), (.4, .8), (.7, 1), (1, 0)])
    return hall(mix((a, 0), (b, -4, .7), (grains(r, s, 40, lambda: bubble(r, r.uniform(150, 480), .07, .5) * r.uniform(.2, 1)), -8, .5)), -4, **NAVE)


@wyrm('vesper', 'shed', 4)
def _(r, i):
    """A plate of daylight coming away and going out: gold leaf, struck once, and a small roar where it was."""
    f = np.array([587.3, 880, 1174.7, 1318.5, 1760, 2349.3])
    y = [(ring(1.8, np.array([1, 2.01, 2.98, 5.1]) * q, [1.4, .8, .4, .2], [1, .4, .25, .12], r, .0005), -2 * k, .045 * k * r.uniform(.6, 1.4)) for k, q in enumerate(r.permutation(f)[:4])]
    return hall(mix(*y, (flame(r, .8, 2., 13, 50) * env((0, 0), (.03, 1), (.8, 0)) ** 1.5, 0), (knock(r, 1.5, 2600), 0), (thump(130, 50, .3, .03, 2.4), 0)), -9, **SKY)


@sound('organ.answer', 1, -14, 'both')
def _(r, i):
    """The same low D, from under the water and a long way off, by something with a throat. It feels for the note from below, finds it, and holds it a moment longer than a pipe would."""
    s = 3.1
    l = [(0, 0), (.22, .7), (.45, 1), (.8, .85), (1, 0)]
    v = [(0, 'u'), (.4, 'O'), (.7, 'o'), (1, 'u')]
    a = throat(r, s, [(0, 58), (.16, 66), (.3, 73.4), (.82, 73.4), (1, 65)], v, l, 5.2, 2, rough=.25, breath=.12, flutter=.25, tear=.1, push=1.6)
    c = choir(r, s, ((146.8, 0), (155.6, -9), (73.4, 0)), v, [(0, 0), (.4, .4), (.65, 1), (1, 0)])
    under = low(low(mix((a, 0), (c, -5, .1)), 620, 2), 900, 1)       # what a yard of black water lets through
    under = bell(bell(under, 210, 5, 2.), 430, 6, 2.5)               # and what the hull of the church does to it
    e = np.interp(np.linspace(0, 1, n(s)), [0, .5, 1], [.2, 1, .1])
    air_ = grains(r, s, 26, lambda: bubble(r, r.uniform(90, 330), r.uniform(.06, .14), .45) * r.uniform(.15, 1)) * e
    return hall(mix((under / np.abs(under).max(), 0), (air_, -13), (low(tilt(r, s, -6), 90) * e, -10)), -2, sec=5.2, bright=1500, dark=300, early=.09, seed=17)
