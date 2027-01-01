"""Everybody who would like us dead, and their feet."""
import numpy as np
from synth import *
from voice import *
from book import sound
from blows import knock, crunch, wet, OUT, HALL
from ground import bubble, splashing, creak

LV = dict(alert=-17, attack=-15, hurt=-17, die=-15, step=-30, idle=-25)


def foe(name, what, takes=3, more=0., level=None):
    def put(f):
        sound(name + '.' + what, takes, (LV[what] if level is None else level) + more, 'world', 'hostile', note=f.__doc__)(f)
        return f
    return put


def out(x, wet=-15, **k):
    return hall(x, wet, **dict(OUT, **k))


# ---------------------------------------------------------------- goblins: two thirds of a man, all nose

def gob(r, sec, pitch, vowels, loud_, **k):
    o = dict(size=.64, rough=.45, sub=.25, breath=.12, press=.5, jitter=.03, flutter=.4, push=2., bright=2, tear=.22)
    o.update(k)
    p = r.uniform(.9, 1.15)
    return say(r, sec, [(a, b * p) for a, b in pitch], vowels, loud_, **o)


def stop(r, kind='k'):
    """A consonant with no voice: k, t or p."""
    f, w, s = dict(k=(1900, .8, .022), t=(5200, .8, .014), p=(800, 1.2, .012))[kind]
    return band(white(r, s * 2), f * (1 - w / 2), f * (1 + w), 1) * decay(s * 2, s, .0004)


def chatter(r, many, base, quick=.12, **k):
    """Goblin talk: made of no words, but plainly rude."""
    y, at = [], .01
    for j in range(many):
        s = quick * r.uniform(.7, 1.5)
        f = base * r.uniform(.8, 1.3)
        v = r.choice(list('aAeiour'), 2)
        y.append((stop(r, r.choice(list('ktpk'))), -9 + r.uniform(-3, 2), max(0, at - .018)))
        y.append((gob(r, s, [(0, f), (.4, f * r.uniform(.95, 1.35)), (1, f * r.uniform(.7, 1.1))], [(0, v[0]), (1, v[1])], [(0, 0), (.12, 1), (.7, .8), (1, 0)], **k), r.uniform(-4, 0), at))
        at += s + r.uniform(.005, .05) + (r.uniform(.08, .2) if r.random() < .2 else 0)
    return mix(*y)


@foe('goblin', 'alert', 4)
def _(r, i):
    """'Oi!' and then something about our mother."""
    a = gob(r, .3, [(0, 230), (.35, 420), (1, 330)], [(0, 'O'), (.45, 'a'), (1, 'i')], [(0, 0), (.1, 1), (.75, .9), (1, 0)], push=2.2)
    return out(mix((a, 0), (chatter(r, 3 + i % 2, 300, .09), -5, .36)))


@foe('goblin', 'attack', 5)
def _(r, i):
    """A shriek with the arm coming over: up, held through the teeth, bitten off."""
    s = r.uniform(.34, .46)
    return out(mix((gob(r, s, [(0, 280), (.3, 560), (.7, 610), (1, 400)], [(0, 'e'), (.3, 'A'), (1, r.choice(list('aAe')))], [(0, 0), (.12, .7), (.4, 1), (.85, .9), (1, 0)], rough=.55, sub=.25, flutter=.4, push=2.6), 0), (stop(r), -8, s - .01)))


@foe('goblin', 'hurt', 5)
def _(r, i):
    """'Ak!' Short, high, more offended than hurt."""
    s = r.uniform(.13, .2)
    return out(mix((gob(r, s, [(0, 640), (.25, 700), (1, 330)], [(0, 'A'), (1, 'e')], [(0, 0), (.06, 1), (.6, .7), (1, 0)], rough=.4, push=2.4), 0), (stop(r), -7, s)))


@foe('goblin', 'die', 4)
def _(r, i):
    """A yell that finds the bottom of the stairs."""
    s = r.uniform(.6, .85)
    a = gob(r, s, [(0, 620), (.15, 690), (.6, 330), (1, 120)], [(0, 'A'), (.4, 'a'), (1, 'u')], [(0, 0), (.05, 1), (.5, .7), (1, 0)], rough=.4, flutter=.35, push=2.2)
    g = grains(r, .3, 40, lambda: bubble(r, r.uniform(250, 700), .03) * r.uniform(.2, 1), lambda u: 1 - u)
    return out(mix((a, 0), (g, -9, s * .75), (hiss(r, .35, 'h', [(0, 0), (.2, 1), (1, 0)], .64), -16, s * .9)))


@foe('goblin', 'idle', 5)
def _(r, i):
    """Muttering, a sniff, a scratch, a snore: camps are alive before they see us."""
    if i == 3:
        a = gob(r, .75, [(0, 95), (.5, 120), (1, 88)], [(0, 'n'), (1, 'r')], [(0, 0), (.5, 1), (1, 0)], rough=.8, sub=.5, flutter=.9, breath=.5)
        return out(mix((a, 0), (hiss(r, .8, 'u', [(0, 0), (.3, 1), (1, 0)], .64), -10, 1.0)))
    if i == 4:
        sn = lambda s: band(white(r, s), 900, 4500, 1) * np.linspace(0, 1, n(s)) ** 1.5
        return out(mix((sn(.12), 0), (sn(.1), 0, .2), (sn(.17), 1, .36), (chatter(r, 1, 210, .2, push=1.2), 0, .7)))
    return out(chatter(r, 5 + i, 210, .11, push=1.1, rough=.45))


@foe('goblin', 'laugh', 3, level=-18)
def _(r, i):
    """'Heh heh heh', on the way down, with a snort."""
    y, at = [], 0.
    for k in range(5 + i):
        s = .075
        f = 430 * .93 ** k
        y += [(hiss(r, .05, 'h', [(0, 0), (.5, 1), (1, 0)], .64), -12, at), (gob(r, s, [(0, f), (.3, f * 1.12), (1, f * .85)], [(0, 'e'), (1, 'A')], [(0, 0), (.2, 1), (1, 0)]), -k * .7, at + .03)]
        at += .125 * r.uniform(.9, 1.1)
    return out(mix(*y))


@foe('goblin', 'flee', 3, level=-17)
def _(r, i):
    """'No no no no no', going away."""
    y, at = [], 0.
    for k in range(6):
        f = 520 * r.uniform(.9, 1.2)
        y.append((gob(r, .1, [(0, f * .8), (.4, f * 1.2), (1, f)], [(0, 'n'), (.3, 'o'), (1, 'O')], [(0, .2), (.3, 1), (1, 0)], breath=.25), -abs(k - 2) * .8, at))
        at += .135 * r.uniform(.85, 1.15)
    return out(mix(*y, (gob(r, .3, [(0, 500), (.5, 800), (1, 620)], [(0, 'a'), (1, 'i')], [(0, 0), (.2, 1), (1, 0)]), 0, at)))


@foe('goblin', 'step', 4)
def _(r, i):
    """Bare feet, too big for him."""
    return mix((band(white(r, .03), 400, 2600, 1) * decay(.03, .02), 6), (thump(170, 95, .05), -3), (tick(r, 3000, 3), -14, .02))


@sound('foe.call', 2, -13, kind='hostile')
def call(r, i):
    """A whistle through two fingers, up and over. It means: everybody."""
    s = .62
    f = curve(s, (0, 1500), (.16, 2300), (.42, 2050), (.5, 1750), (.62, 2700), (1, 2350)) * [1, 1.06][i] * (1 + .012 * np.sin(2 * np.pi * 31 * t(s)))
    e = np.interp(np.linspace(0, 1, n(s)), [0, .05, .4, .47, .53, .9, 1], [0, 1, .9, .15, 1, .8, 0])
    ph = 2 * np.pi * np.cumsum(f) / SR
    y = (np.sin(ph) + .13 * np.sin(2 * ph) + .05 * np.sin(3 * ph)) * e
    return hall(mix((y, 0), (whoosh(r, s, f, e, .3), -13)), -9, sec=1.5, bright=5000, seed=8)


# ---------------------------------------------------------------- the ogre: twice our height, half our wits

def big(r, sec, pitch, vowels, loud_, **k):
    o = dict(size=1.75, rough=.45, sub=.35, breath=.12, press=.55, jitter=.02, flutter=.35, push=2.4, bright=5, tear=.35)
    o.update(k)
    a = say(r, sec, pitch, vowels, loud_, **o)
    # a chest that size is heard as well as the throat
    return mix((a, 0), (low(drive(a, 3), 170), -6), (band(drive(a, 5), 350, 2600, 1), -3), (hiss(r, sec, vowels[0][1], loud_, o['size'] * .8), -14))


@foe('ogre', 'alert', 3, 2)
def _(r, i):
    """'Hhrrm?' It has noticed. It has taken its time."""
    return out(mix((big(r, .35, [(0, 70), (.6, 82), (1, 78)], [(0, 'n'), (1, 'O')], [(0, 0), (.3, .7), (1, 0)]), -4), (big(r, .8, [(0, 78), (.3, 112), (1, 74)], [(0, 'O'), (.4, 'a'), (1, 'O')], [(0, 0), (.15, 1), (.7, .9), (1, 0)], rough=.6), 0, .42)))


@foe('ogre', 'attack', 4, 2)
def _(r, i):
    """All its breath behind a tree trunk."""
    s = r.uniform(.7, .9)
    return out(big(r, s, [(0, 66), (.35, 128), (.6, 135), (1, 72)], [(0, 'O'), (.4, 'a'), (1, 'A')], [(0, 0), (.3, .6), (.5, 1), (.8, .8), (1, 0)], rough=.7, sub=.5, push=3.2))


@foe('ogre', 'hurt', 4, 1)
def _(r, i):
    """'Urgh.' It will remember that, but not for long."""
    s = r.uniform(.28, .4)
    return out(big(r, s, [(0, 120), (.2, 126), (1, 70)], [(0, 'r'), (1, 'O')], [(0, 0), (.08, 1), (.6, .6), (1, 0)]))


@foe('ogre', 'die', 2, 3)
def _(r, i):
    """A long way down: the groan, then the rest of it arriving."""
    a = big(r, 1.5, [(0, 125), (.2, 118), (.7, 62), (1, 38)], [(0, 'a'), (.5, 'O'), (1, 'u')], [(0, 0), (.06, 1), (.6, .7), (1, 0)], rough=.6, sub=.5)
    f = mix((thump(90, 30, .7, .06, 2.6), 8), (low(white(r, .3), 700) * decay(.3, .2), 2), (crunch(r, .4, 500, 3000, 90, 8), -8, .02))
    return out(mix((a, 0), (f, 2, 1.32)), -13)


@foe('ogre', 'idle', 3, 1)
def _(r, i):
    """Asleep, a cave with a cold."""
    a = big(r, 1.3, [(0, 44), (.5, 56), (1, 42)], [(0, 'n'), (1, 'r')], [(0, 0), (.6, 1), (1, 0)], rough=.9, sub=.6, flutter=.8, breath=.35)
    return out(mix((a, 0), (hiss(r, 1.3, 'O', [(0, 0), (.25, 1), (1, 0)], 1.75), -8, 1.5)))


def tread(r, w, hard=0.):
    return mix((thump(95 / w ** .3, 38 / w ** .15, .28 * w ** .3, .03, 2.4, .7), 3), (band(white(r, .14), 160, 1300, 1) * decay(.14, .1, .002), 3), (knock(r, 3, 900), 3), (crunch(r, .2, 500, 3600, 150, 6), 1 + hard, .01))


@foe('ogre', 'step', 4, 9)
def _(r, i):
    """The ground minds."""
    return out(tread(r, 1.6), -17)


# ---------------------------------------------------------------- beasts

@foe('wolf', 'alert', 3)
def _(r, i):
    """Lips off the teeth: a growl at 85 a second, rising."""
    s = r.uniform(.9, 1.2)
    return out(say(r, s, [(0, 74), (.6, 96), (1, 108)], [(0, 'n'), (.4, 'r'), (1, 'e')], [(0, 0), (.25, .7), (.8, 1), (1, 0)], size=.95, rough=.75, sub=.4, breath=.3, flutter=.6, push=2.2, bright=5, tear=.3))


@foe('wolf', 'attack', 4)
def _(r, i):
    """A bark with a snap on the end of it."""
    s = r.uniform(.2, .27)
    a = say(r, s, [(0, 190), (.25, 420), (1, 170)], [(0, 'O'), (.35, 'A'), (1, 'e')], [(0, 0), (.12, 1), (.5, .7), (1, 0)], size=.9, rough=.75, sub=.4, breath=.25, flutter=.5, push=3., bright=4, tear=.35)
    return out(mix((a, 0), (tick(r, 2400, 6), 0, s * .8), (knock(r, .8, 3400), -4, s * .8)))


@foe('wolf', 'hurt', 4)
def _(r, i):
    """A yelp."""
    s = r.uniform(.16, .26)
    return out(say(r, s, [(0, 700), (.25, 1180), (1, 560)], [(0, 'A'), (1, 'e')], [(0, 0), (.1, 1), (.5, .7), (1, 0)], size=.9, rough=.15, breath=.12, push=1.6))


@foe('wolf', 'die', 3)
def _(r, i):
    """The yelp, a whimper after it, and out."""
    y = [(say(r, .25, [(0, 720), (.3, 1150), (1, 600)], [(0, 'A'), (1, 'e')], [(0, 0), (.1, 1), (1, 0)], size=.9, rough=.2, push=1.6), 0)]
    for k in range(2):
        y.append((say(r, .24, [(0, 800 - 130 * k), (.4, 860 - 150 * k), (1, 520 - 80 * k)], [(0, 'n'), (1, 'i')], [(0, 0), (.3, 1), (1, 0)], size=.9, breath=.25, press=.75, push=1.), -8 - 4 * k, .34 + .3 * k))
    return out(mix(*y, (hiss(r, .5, 'h', [(0, 0), (.2, 1), (1, 0)], .95), -17, .95)))


@foe('wolf', 'idle', 3)
def _(r, i):
    """Panting; a sniff; a small complaint."""
    if i == 1:
        return out(say(r, .5, [(0, 620), (.5, 780), (1, 540)], [(0, 'n'), (1, 'i')], [(0, 0), (.4, 1), (1, 0)], size=.9, breath=.3, press=.8, push=1.))
    y = [(hiss(r, .15, 'he'[k % 2], [(0, 0), (.4, 1), (1, 0)], .95), -(k % 2) * 4, .2 * k) for k in range(6)]
    return out(mix(*y))


@foe('wolf', 'howl', 3, level=-17)
def _(r, i):
    """Up a fifth, held till it is lonely, let fall. From a long way off."""
    s = [3.4, 2.8, 3.8][i]
    f = [294, 262, 330][i]
    a = say(r, s, [(0, f * .75), (.13, f * 1.45), (.2, f * 1.5), (.6, f * 1.53), (.8, f * 1.4), (1, f)], [(0, 'u'), (.3, 'O'), (.8, 'u'), (1, 'u')], [(0, 0), (.15, 1), (.65, .9), (1, 0)], size=.95, rough=.04, breath=.06, press=.8, jitter=.006, push=1.1)
    return hall(low(a, 2600), -3, sec=2.8, bright=2600, dark=300, early=.05, seed=8)


@foe('wolf', 'step', 4, -3)
def _(r, i):
    """Pads, and the nails after."""
    return mix((thump(130, 80, .04), -5), (band(white(r, .03), 500, 2600, 1) * decay(.03, .02), 3), (tick(r, 3300, 2), -10, .012), (tick(r, 3900, 2), -12, .02))


def boar(r, s, f, loud_=((0, 0), (.15, 1), (.7, .8), (1, 0)), **k):
    o = dict(size=1.15, rough=.95, sub=.5, breath=.45, press=.5, flutter=.8, push=2.6, bright=2, tear=.35)
    o.update(k)
    return say(r, s, [(0, f), (.4, f * 1.25), (1, f * .8)], [(0, 'n'), (.4, 'r'), (1, 'O')], loud_, **o)


@foe('boar', 'alert', 3)
def _(r, i):
    """Two grunts and a snort through wet bristles."""
    return out(mix((boar(r, .16, 95), 0), (boar(r, .2, 88), 1, .22), (band(white(r, .22), 600, 3600, 1) * np.hanning(n(.22)) * (1 - .8 * wander(r, .22, 70)), -5, .5)))


@foe('boar', 'attack', 4)
def _(r, i):
    """The squeal it charges on: seven hundred a second and torn down the middle."""
    s = r.uniform(.5, .7)
    a = say(r, s, [(0, 420), (.2, 900), (.7, 980), (1, 600)], [(0, 'A'), (.5, 'i'), (1, 'e')], [(0, 0), (.1, 1), (.85, .9), (1, 0)], size=1., rough=.8, sub=.45, breath=.2, flutter=.45, push=3., bright=2, tear=.3)
    return out(mix((a, 0), (boar(r, s, 110), -3)))


@foe('boar', 'hurt', 4)
def _(r, i):
    """A squeak that turns into a grunt out of pride."""
    return out(mix((say(r, .16, [(0, 900), (.3, 1150), (1, 700)], [(0, 'i'), (1, 'A')], [(0, 0), (.1, 1), (1, 0)], size=1., rough=.6, sub=.3, push=2.4), 0), (boar(r, .18, 100), 0, .11)))


@foe('boar', 'die', 3)
def _(r, i):
    """A squeal running out of breath."""
    s = .95
    a = say(r, s, [(0, 1000), (.2, 1100), (.7, 560), (1, 260)], [(0, 'i'), (.6, 'A'), (1, 'O')], [(0, 0), (.05, 1), (.6, .6), (1, 0)], size=1., rough=.7, sub=.4, breath=.25, flutter=.5, push=2.6)
    return out(mix((a, 0), (boar(r, .4, 70), -5, .85)))


@foe('boar', 'idle', 3)
def _(r, i):
    """Rooting: small grunts, a mouthful of acorns."""
    y = [(boar(r, r.uniform(.07, .13), r.uniform(70, 100), push=1.4), r.uniform(-6, 0), .21 * k + r.uniform(0, .08)) for k in range(4)]
    return out(mix(*y, (crunch(r, .5, 900, 3500, 45, 7), -9, .9)))


@foe('boar', 'step', 4, 2)
def _(r, i):
    """Trotters: small, hard, heavy."""
    return mix((thump(140, 65, .08, .015), -1), (ring(.03, [900, 1500], [.012, .008], [1, .6], r, .0004), 2), (knock(r, 1.4, 1300), 2), (crunch(r, .06, 1200, 4000, 90, 4), -2))


# ---------------------------------------------------------------- the dead

def rattle(r, s, many, lo=700, hi=2400, shape=lambda u: np.sin(np.pi * u) ** .7):
    """Bones on bones: hollow, dry, each with its own note."""
    own = 10 ** r.uniform(np.log10(lo), np.log10(hi), 9)
    def one():
        f = r.choice(own)
        return ring(.05, [f, f * 2.4, f * 4.1], [.028, .016, .009], [1, .7, .45], r, .0002) * r.uniform(.12, 1) ** 1.4
    return grains(r, s, lambda u: many * shape(u) + 2, one)


@foe('bones', 'alert', 3)
def _(r, i):
    """No throat to shout with. It gets up: that is enough. A jaw claps twice."""
    c = lambda: mix((ring(.06, [1050, 2300, 3900], [.03, .02, .01], [1, .8, .5], r, .0002), 0), (knock(r, .8, 3600), -3))
    return out(mix((rattle(r, .7, 60, shape=lambda u: u), 0), (c(), 3, .74), (c(), 1, .84), (hiss(r, .5, 'O', [(0, 0), (.4, 1), (1, 0)], 1.1), -15, .3)))


@foe('bones', 'attack', 4)
def _(r, i):
    """A shake of the whole frame, and old mail with it."""
    m = grains(r, .3, 150, lambda: tick(r, r.uniform(3000, 7500), r.uniform(3, 9), .7) * r.uniform(.1, 1) ** 2, lambda u: np.sin(np.pi * u))
    return out(mix((rattle(r, .32, 110), 2), (m, -7), (hiss(r, .3, 'a', [(0, 0), (.5, 1), (1, 0)], 1.1), -9)))


@foe('bones', 'hurt', 4)
def _(r, i):
    """Knocked, and everything moves up one."""
    return out(rattle(r, .24, 170, shape=lambda u: (1 - u) ** 1.5))


@foe('bones', 'die', 3)
def _(r, i):
    """Nobody is holding this up any more. The skull is last, and rolls."""
    y = [(rattle(r, .7, 190, 500, 2600, lambda u: (1 - u) ** .8), 0)]
    at, g = .55, .16
    for k in range(6):
        y.append((ring(.08, [640, 1480, 2600], [.05, .03, .015], [1, .7, .4], r, .0004), 1 - 3 * k, at))
        at += g
        g *= .68
    return out(mix(*y, (thump(150, 80, .1), 0, .12), (band(white(r, .5), 1500, 7000, 1) * decay(.5, .5, .02), -20, .3)))


@foe('bones', 'idle', 3)
def _(r, i):
    """A finger, a rib, a tooth."""
    return out(rattle(r, 1.3, 7, shape=lambda u: 1))


@foe('bones', 'step', 4, 1)
def _(r, i):
    """A heel with nothing on it, and the knee above."""
    return out(mix((ring(.05, [820, 1900, 3300], [.025, .015, .008], [1, .7, .4], r, .0003), 0), (thump(160, 90, .05), -3), (rattle(r, .12, 40), -6, .03)), -22)


# ---------------------------------------------------------------- people who mean us harm: hedge-mages, sun-cultists. Grown men, and none of them young

def man(r, sec, pitch, vowels, loud_, **k):
    o = dict(size=1.08, rough=.3, sub=.12, breath=.14, press=.55, jitter=.02, flutter=.15, push=2., bright=2, tear=.14)
    o.update(k)
    p = r.uniform(.9, 1.12)
    return say(r, sec, [(a, b * p) for a, b in pitch], vowels, loud_, **o)


@foe('human', 'alert', 4)
def _(r, i):
    """One shout across a field: 'Hoy!', and whoever is with him looks up."""
    s = r.uniform(.42, .54)
    a = man(r, s, [(0, 135), (.3, 235), (.7, 215), (1, 150)], [(0, 'O'), (.45, 'a'), (1, 'i')], [(0, 0), (.1, 1), (.7, .85), (1, 0)])
    return out(mix((hiss(r, .08, 'O', [(0, 0), (.5, 1), (1, 0)], 1.08), -9), (a, 0, .05)))


@foe('human', 'attack', 4)
def _(r, i):
    """The breath that goes out with the arm."""
    s = r.uniform(.26, .34)
    return out(mix((man(r, s, [(0, 125), (.3, 190), (1, 110)], [(0, 'A'), (1, 'a')], [(0, 0), (.12, 1), (.5, .7), (1, 0)], breath=.3, push=2.3), 0), (hiss(r, s * 1.3, 'a', [(0, 0), (.3, 1), (1, 0)], 1.08), -8)))


@foe('human', 'hurt', 5)
def _(r, i):
    """Through the teeth. It is not the first time."""
    s = r.uniform(.18, .26)
    return out(mix((man(r, s, [(0, 190), (.2, 215), (1, 120)], [(0, 'A'), (1, 'e')], [(0, 0), (.06, 1), (.5, .6), (1, 0)], rough=.4, push=2.2), 0), (stop(r, 'p'), -9, s)))


@foe('human', 'die', 3)
def _(r, i):
    """It comes as a surprise to him, and then there is only the breath."""
    s = r.uniform(.6, .75)
    a = man(r, s, [(0, 210), (.15, 225), (.6, 130), (1, 72)], [(0, 'A'), (.4, 'a'), (1, 'u')], [(0, 0), (.05, 1), (.5, .65), (1, 0)], rough=.4, flutter=.3)
    return out(mix((a, 0), (hiss(r, .6, 'O', [(0, 0), (.25, 1), (1, 0)], 1.1), -11, s * .8)))


@foe('human', 'idle', 4)
def _(r, i):
    """Going over the words again under his breath."""
    y, at = [], 0
    for j in range(4 + i % 2):
        s, v = r.uniform(.09, .16), r.choice(list('aAeOur'), 2)
        y.append((man(r, s, [(0, 108 * r.uniform(.95, 1.15)), (1, 98)], [(0, v[0]), (1, v[1])], [(0, 0), (.2, 1), (.7, .8), (1, 0)], rough=.1, tear=0, breath=.3, push=1.), r.uniform(-5, 0), at))
        at += s + r.uniform(.02, .09)
    return out(low(mix(*y), 2600, 1))


def drownt(r, s, f, loud_, vow=((0, 'O'), (1, 'u')), **k):
    """A voice that has to come up through water to be heard: bubbles let it out in lumps."""
    o = dict(size=1.15, rough=.5, sub=.3, breath=.25, press=.65, flutter=.4, push=1.6)
    o.update(k)
    a = say(r, s, f, list(vow), loud_, **o)
    lumps = np.minimum(1, grains(r, s, 21, lambda: np.hanning(n(r.uniform(.03, .09)))))
    b = grains(r, s, 55, lambda: bubble(r, 10 ** r.uniform(2.3, 3.1), r.uniform(.02, .07), .5) * r.uniform(.1, 1))
    return mix((low(a, 1500, 1) * (.15 + .85 * lumps), 0), (b * np.interp(np.linspace(0, 1, n(s)), *zip(*loud_)), -5))


@foe('drowned', 'alert', 3)
def _(r, i):
    """It breathes in. It has not done that for a while."""
    s = 1.
    return out(mix((drownt(r, s, [(0, 70), (.6, 95), (1, 88)], [(0, 0), (.4, .8), (.8, 1), (1, 0)]), 0), (hiss(r, .8, 'O', [(0, 0), (.9, 1), (1, 0)], 1.2), -11)))


@foe('drowned', 'attack', 4)
def _(r, i):
    """The lungs emptied at us."""
    s = r.uniform(.55, .7)
    return out(mix((drownt(r, s, [(0, 90), (.4, 165), (1, 80)], [(0, 0), (.3, 1), (.7, .9), (1, 0)], ((0, 'O'), (.4, 'a'), (1, 'O')), rough=.7, push=2.6), 0), (splashing(r, .4, 1.2), -9, .15)))


@foe('drowned', 'hurt', 4)
def _(r, i):
    """A wet sack struck."""
    return out(mix((drownt(r, .3, [(0, 130), (1, 85)], [(0, 0), (.1, 1), (1, 0)]), 0), (wet(r, .2, 300, 1300, 200), -3), (splashing(r, .25), -9)))


@foe('drowned', 'die', 3)
def _(r, i):
    """All of it lets go at once, and drains."""
    b = grains(r, 1.4, lambda u: 70 * (1 - u) ** 1.5 + 3, lambda: bubble(r, 10 ** r.uniform(2.35, 3.2), r.uniform(.02, .08), .5) * r.uniform(.1, 1))
    return out(mix((drownt(r, 1.1, [(0, 130), (.4, 95), (1, 48)], [(0, 0), (.08, 1), (.6, .6), (1, 0)]), 0), (b, -3, .2), (splashing(r, .7, 2.2), -2, .75), (thump(110, 50, .2), 0, .75)))


@foe('drowned', 'idle', 3)
def _(r, i):
    """Dripping. Now and then a bubble it had been saving."""
    d = grains(r, 1.6, 5, lambda: bubble(r, r.uniform(900, 2200), .04, .6) * r.uniform(.2, 1))
    return out(mix((d, 0), (drownt(r, .7, [(0, 62), (1, 55)], [(0, 0), (.5, 1), (1, 0)], push=1.), -5, .5)))


@foe('drowned', 'step', 4, 1)
def _(r, i):
    """A boot full of lake."""
    return mix((splashing(r, .16), 0), (thump(110, 60, .07), 0), (wet(r, .12, 250, 900, 120), -4, .05))


def many(r, s, f, vowels, loud_, voices=5, wide=.02, **k):
    """More than one of him."""
    o = dict(size=1.05, rough=.08, sub=0., breath=.35, press=.8, push=1.)
    o.update(k)
    y = []
    for j in range(voices):
        c = 1 + r.normal(0, wide)
        y.append((say(r, s, [(a, b * c) for a, b in f], vowels, loud_, **o), r.uniform(-4, 0), r.uniform(0, .04)))
    y = mix(*y)
    return y / np.abs(y).max()


COLD = dict(sec=2.6, bright=5200, dark=300, early=.03, seed=17)


@foe('wight', 'alert', 3)
def _(r, i):
    """Whispering, all round, and the candles lean over."""
    w = sum(hiss(r, 1.1, v, [(0, 0), (.2 + .1 * k, .6), (.5 + .1 * k, 1), (1, 0)], 1.) * (.5 + .5 * wander(r, 1.1, 9)) for k, v in enumerate('iaeO'))
    return hall(mix((w, -8), (many(r, 1.1, [(0, 110), (.5, 147), (1, 139)], [(0, 'u'), (1, 'O')], [(0, 0), (.5, 1), (1, 0)]), 0)), -6, **COLD)


@foe('wight', 'attack', 4)
def _(r, i):
    """A word that was a name once, spoken by several of him."""
    s = r.uniform(.5, .65)
    return hall(mix((many(r, s, [(0, 147), (.3, 208), (1, 139)], [(0, 'a'), (.5, 'O'), (1, 'u')], [(0, 0), (.2, 1), (.7, .8), (1, 0)], breath=.45, rough=.3, press=.6, push=2.), 0), (hiss(r, s, 'i', [(0, 0), (.3, 1), (1, 0)], .9), -6)), -8, **COLD)


@foe('wight', 'hurt', 4)
def _(r, i):
    """A gasp the wrong way round, and wax cracking."""
    a = many(r, .35, [(0, 280), (.3, 330), (1, 220)], [(0, 'e'), (1, 'O')], [(0, 0), (.7, 1), (1, 0)], breath=.5)
    return hall(mix((a, 0), (crunch(r, .15, 2000, 6000, 120, 3), -8, .02)), -8, **COLD)


@foe('wight', 'die', 2)
def _(r, i):
    """Relief, going up; and each candle put out."""
    y = [(many(r, 1.8, [(0, 220), (.3, 208), (1, 294)], [(0, 'O'), (.5, 'a'), (1, 'u')], [(0, 0), (.1, 1), (.5, .7), (1, 0)], 6), 0)]
    for k in range(6):
        y.append((band(white(r, .16), 700, 5000, 1) * decay(.16, .13, .01), -9, .5 + .17 * k))
    return hall(mix(*y), -5, **COLD)


@foe('wight', 'idle', 3)
def _(r, i):
    """Prayers, or accounts."""
    y = [(hiss(r, r.uniform(.12, .3), v, [(0, 0), (.4, 1), (1, 0)], 1.), r.uniform(-7, 0), .2 * k + r.uniform(0, .08)) for k, v in enumerate(r.choice(list('iaeOur'), 8))]
    return hall(mix(*y), -7, **COLD)


@foe('wight', 'wail', 2, level=-13)
def _(r, i):
    """Three of him a semitone apart and not getting closer."""
    s = 2.2
    f = [(0, 330), (.2, 622), (.6, 587), (1, 311)]
    y = [(many(r, s, [(a, b * m) for a, b in f], [(0, 'u'), (.25, 'a'), (.8, 'O'), (1, 'u')], [(0, 0), (.22, 1), (.7, .8), (1, 0)], 2, .008, breath=.2, press=.65, rough=.15, push=1.7), g) for m, g in ((1, 0), (1.06, -2), (.5, -4))]
    return hall(mix(*y), -5, **COLD)


@foe('wight', 'step', 3, -4)
def _(r, i):
    """A hem dragged over flagstones."""
    s = .34
    return mix((band(white(r, s), 700, 4200, 1) * np.hanning(n(s)) * wander(r, s, 40), 0), (grains(r, s, 30, lambda: tick(r, r.uniform(1500, 4000), 2) * r.uniform(.1, 1)), -8))


# ---------------------------------------------------------------- cold, iron, stone, gold

def ice(r, s, many_, lo=2200, hi=8500):
    return grains(r, s, many_, lambda: ring(.08, [r.uniform(lo, hi), r.uniform(lo, hi) * 1.5], [r.uniform(.01, .07), .02], [1, .5], r, .0001) * r.uniform(.05, 1) ** 1.8)


def chitter(r, s, f, **k):
    o = dict(size=.36, rough=.25, breath=.12, press=.5, flutter=.7, push=1.8)
    o.update(k)
    return say(r, s, [(0, f), (.3, f * 1.4), (1, f * .8)], [(0, 'i'), (.5, 'A'), (1, 'e')], [(0, 0), (.1, 1), (.8, .7), (1, 0)], **o)


@foe('imp', 'alert', 4)
def _(r, i):
    """A cat made of icicles, startled."""
    return out(mix((chitter(r, .12, 900), 0), (chitter(r, .16, 1100), 0, .15), (ice(r, .35, 70), -3)))


@foe('imp', 'attack', 4)
def _(r, i):
    """Spite, very small, very cold."""
    s = r.uniform(.26, .34)
    return out(mix((chitter(r, s, 1050, rough=.6, sub=.3, push=2.8), 0), (ice(r, s, lambda u: 200 * u), -2)))


@foe('imp', 'hurt', 4)
def _(r, i):
    """A chip out of a glass."""
    return out(mix((chitter(r, .11, 1500), -2), (ice(r, .2, lambda u: 260 * (1 - u) ** 2), 0), (knock(r, .7, 6500), -2)))


@foe('imp', 'die', 3)
def _(r, i):
    """Dropped on a stone floor."""
    return out(mix((chitter(r, .22, 1300), -4), (knock(r, 1.2, 5000), 2, .12), (ice(r, .8, lambda u: 420 * (1 - u) ** 2.5 + 5, 1500), 2, .12), (thump(260, 130, .06), -3, .12)))


@foe('imp', 'idle', 3)
def _(r, i):
    """Ticking as it cools."""
    return out(mix((ice(r, 1.1, 9), 0), (chitter(r, .08, 800, push=1.), -5, .3), (chitter(r, .07, 950, push=1.), -6, .45)))


@foe('imp', 'step', 4, -4)
def _(r, i):
    """Needles on a window."""
    return mix((tick(r, 4200, 5), 0), (tick(r, 5300, 5), -3, .018))


def hollow(r, x, f=190):
    """x said inside an empty breastplate."""
    p = plate(f, 14, np.random.default_rng(4), .9)
    ir = ring(.35, p, .22 / (1 + p / 1800) + .02, 1 / (1 + p / 900), r, .0003)
    y = signal.fftconvolve(x, ir / np.sqrt((ir ** 2).sum()))
    return y / np.abs(y).max()


def clank(r, f=420, long=.3, many_=20):
    p = plate(f * r.uniform(.9, 1.1), many_, r)
    y = ring(long * 1.4, p, long / (1 + p / 1500) + .03, 1 / (1 + np.abs(np.log2(p / 1600)) ** 2), r, .0003, .002)
    return y / np.abs(y).max()


@foe('armour', 'alert', 3)
def _(r, i):
    """A visor goes down on nobody."""
    v = hollow(r, say(r, .7, [(0, 82), (.5, 98), (1, 78)], [(0, 'u'), (1, 'O')], [(0, 0), (.4, 1), (1, 0)], size=1.2, rough=.3, breath=.4, press=.75))
    return hall(mix((creak(r, .14, 900, 90, 160), -8), (clank(r, 640, .22), -2, .13), (knock(r, 1, 3500), -2, .13), (v, 0, .22)), -12, **HALL)


@foe('armour', 'attack', 4)
def _(r, i):
    """Plates sliding over one another, and a shout with no mouth."""
    s = r.uniform(.42, .55)
    v = hollow(r, say(r, s, [(0, 98), (.4, 156), (1, 92)], [(0, 'O'), (.5, 'a'), (1, 'O')], [(0, 0), (.3, 1), (.8, .8), (1, 0)], size=1.2, rough=.5, sub=.2, breath=.3, push=2.4))
    return hall(mix((v, 0), (clank(r, 520, .16), -9, .05), (clank(r, 700, .12), -11, .17), (creak(r, .25, 1200, 80, 140), -15, .05)), -13, **HALL)


@foe('armour', 'hurt', 4)
def _(r, i):
    """An empty bucket, and it knows it."""
    return hall(mix((clank(r, 300, .5), 0), (hollow(r, hiss(r, .25, 'O', [(0, 0), (.2, 1), (1, 0)], 1.2)), -7)), -13, **HALL)


@foe('armour', 'die', 3)
def _(r, i):
    """The whole suit on the floor, a piece at a time. The helmet goes on for longer than is decent."""
    y = [(clank(r, f, .35), -abs(k - 1) * 1.5, at) for k, (f, at) in enumerate(((330, 0), (250, .09), (480, .2), (620, .27), (400, .37)))]
    at, g = .62, .2
    for k in range(9):
        y.append((clank(r, 700, .2, 9), -5 - 1.9 * k, at))
        at += g
        g *= .76
    return hall(mix(*y, (thump(120, 55, .2), 3, .09), (hollow(r, hiss(r, .9, 'u', [(0, 0), (.2, 1), (1, 0)], 1.2)), -8)), -12, **HALL)


@foe('armour', 'idle', 3)
def _(r, i):
    """One plate settles against another. It is only standing there."""
    return hall(mix((creak(r, .3, 1000, 30, 50), -6), (clank(r, 760, .14, 8), -4, .33)), -9, **HALL)


@foe('armour', 'step', 4, 5)
def _(r, i):
    """Iron shoes, and all that hangs from them."""
    return hall(mix((thump(120, 58, .12), -3), (clank(r, 560, .1), 1), (knock(r, 1.2, 2200), 3), (clank(r, 900, .08, 9), -4, .07)), -18, **HALL)


def grind(r, s, big_=1., f=170):
    """Rock on rock: slips at chance times, each ringing a boulder, with the powder between them."""
    a = grains(r, s, 85, lambda: ring(.08, np.array([1, 1.7, 2.9, 4.6]) * f * r.uniform(.6, 1.7) / big_, [.05, .035, .02, .01], [1, .8, .6, .4], r, .0008) * r.uniform(.1, 1) ** 1.5)
    return mix((a, 0), (band(white(r, s), 300, 2600, 1) * wander(r, s, 28) ** 2, -4), (low(tilt(r, s, -6), 110) * wander(r, s, 9), -7))


def rock(r, s, pitch, loud_, **k):
    v = big(r, s, pitch, [(0, 'u'), (.4, 'O'), (1, 'u')], loud_, size=2.5, rough=.75, sub=.5, flutter=.7, push=3., bright=8, **k)
    e = np.interp(np.linspace(0, 1, n(s)), *zip(*loud_))
    g = grind(r, s, 1.2)
    return mix((v, 0), (g / np.abs(g).max() * e, 1))


@foe('troll', 'alert', 3, 3)
def _(r, i):
    """A hillside clearing its throat."""
    return out(rock(r, 1.5, [(0, 36), (.5, 58), (1, 44)], [(0, 0), (.4, 1), (.8, .8), (1, 0)]), -11, sec=1.6)


@foe('troll', 'attack', 4, 3)
def _(r, i):
    """The quarry comes too."""
    s = r.uniform(.8, 1.)
    return out(rock(r, s, [(0, 42), (.4, 82), (1, 46)], [(0, 0), (.35, .8), (.55, 1), (1, 0)]), -11, sec=1.4)


@foe('troll', 'hurt', 4, 1)
def _(r, i):
    """A crack running somewhere inside."""
    return out(mix((rock(r, .4, [(0, 70), (1, 44)], [(0, 0), (.1, 1), (1, 0)]), 0), (knock(r, 2.4, 1500), 0), (crunch(r, .3, 600, 3500, 120, 6), -4)), -13)


@foe('troll', 'die', 2, 4)
def _(r, i):
    """It stops being one rock and becomes several."""
    y = [(rock(r, 1.6, [(0, 72), (.5, 50), (1, 24)], [(0, 0), (.06, 1), (.6, .7), (1, 0)]), 0)]
    for k in range(8):
        at = 1.0 + r.uniform(0, .9) * k / 5
        y.append((mix((thump(r.uniform(80, 140), r.uniform(32, 55), .4, .03, 2.4), 3), (ring(.12, np.array([1, 1.8, 2.7, 4]) * r.uniform(150, 380), .06, [1, .7, .5, .3], r, .001), 2), (knock(r, 2.5, 1200), 0)), -k * .9, at))
    return out(mix(*y, (grains(r, 1.6, lambda u: 90 * (1 - u), lambda: ring(.02, [r.uniform(700, 3500)], [.012], [1], r, .0002) * r.uniform(.05, 1)), -3, 1.3)), -10, sec=1.8)


@foe('troll', 'idle', 3, 2)
def _(r, i):
    """Settling. One pebble."""
    return out(mix((fade(grind(r, 1.4, 1.6) , .3, .6), 0), (ring(.04, [1500, 2600], [.02, .01], [1, .5], r, .0002), -9, 1.1), (ring(.04, [1700, 2900], [.02, .01], [1, .5], r, .0002), -13, 1.25)))


@foe('troll', 'step', 4, 13)
def _(r, i):
    """Four hundredweight a foot."""
    return out(mix((tread(r, 2.6, 5), 3), (fade(grind(r, .3), .02, .2), -7, .05)), -14)


def bowl(r, f, s, long=1.6):
    """Gilded: a man of soft gold, who hums as the rim of a cup does under a wet finger. It swells, and it beats; nothing strikes it."""
    x = ring(s, np.array([1, 2, 3.01, 4.02]) * f, np.array([1, .5, .3, .2]) * long, [1, .3, .12, .05], r, .0025, .0022)
    return x * np.minimum(1, t(s) / .07) ** 1.5


@foe('gilded', 'alert', 3)
def _(r, i):
    """He turns his head, and hums. D and A, perfectly calm."""
    s = 1.8
    e = np.sin(np.pi * np.linspace(0, 1, n(s)) ** .6)
    y = mix((bowl(r, 293.7, s), -4), (bowl(r, 440, s), -6, .12))
    c = many(r, s, [(0, 220), (1, 220)], [(0, 'n'), (.5, 'u'), (1, 'n')], [(0, 0), (.4, 1), (1, 0)], 4, .004, breath=.12, press=.9)
    return hall(mix((y, 0), (c, -9)), -7, sec=2.6, seed=9)


@foe('gilded', 'attack', 4)
def _(r, i):
    """No shout. The hum goes up a step and the air with it."""
    s = r.uniform(.5, .6)
    f = [587.3, 659.3, 587.3, 698.5][i]
    e = np.linspace(0, 1, n(s)) ** 2
    sw = sum(np.sin(2 * np.pi * np.cumsum(f * k * (1 + .06 * e)) / SR + k) / k ** 1.3 for k in (1, 1.004, 2.71, 5.1)) * e
    return hall(mix((sw, -4), (whoosh(r, s, 800 + 1600 * e, e, .3), -8), (bowl(r, f * 1.06, .9, .8), -4, s * .97)), -9, sec=1.8, seed=9)


@foe('gilded', 'hurt', 4)
def _(r, i):
    """Struck like a gong by somebody who meant it."""
    return hall(mix((knock(r, 1.4, 2600), 2), (bowl(r, r.choice([392, 440, 466.2]), 1.1, .9), 0), (clank(r, 700, .3), -8), (thump(180, 80, .12), 0)), -11, sec=1.6, seed=9)


@foe('gilded', 'die', 2)
def _(r, i):
    """The note bends, cracks, and rains down as coin."""
    s = 1.1
    x = np.linspace(0, 1, n(s))
    b = sum(np.sin(2 * np.pi * np.cumsum(440 * k * (1 - .35 * x ** 2)) / SR + k) / k ** 1.2 for k in (1, 1.005, 2.71, 5.1)) * np.minimum(1, x * 30) * (1 - x) ** .5
    c = grains(r, 1.3, lambda u: 60 * (1 - u) ** 1.2, lambda: ring(.3, np.array([1, 1.73, 2.33, 3.91]) * r.choice([1760, 2349.3, 2640, 2960, 3520]), [.25, .18, .14, .08], [1, .55, .5, .3], r, .0001) * r.uniform(.1, 1) ** 1.4)
    return hall(mix((b, -4), (knock(r, 2, 3000), 2, .7), (clank(r, 380, .5), -2, .7), (c, 0, .74), (thump(140, 60, .2), 2, .7)), -9, sec=2.2, seed=9)


@foe('gilded', 'idle', 3)
def _(r, i):
    """Somebody's finger round a goblet, in another room."""
    s = 2.
    f = [293.7, 440, 349.2][i]
    e = np.sin(np.pi * np.linspace(0, 1, n(s))) ** 2
    return hall(sum(np.sin(2 * np.pi * f * k * t(s) + k) / k ** 1.5 for k in (1, 1.004, 2, 2.71)) * e, -4, sec=2.6, seed=9)


@foe('gilded', 'step', 4, 5)
def _(r, i):
    """Gold is soft and very heavy: a dull foot, and a hum left behind it."""
    return hall(mix((thump(115, 50, .16), 0), (bowl(r, r.uniform(280, 310), .5, .4), 0), (knock(r, 1.6, 1500), 4)), -16, **HALL)


for who, f in (('goblin', 100), ('ogre', 46)):
    @sound(who + '.snore', 2, -24 if who == 'goblin' else -21, 'world', 'hostile')
    def _(r, i, who=who, f=f):
        """In through the nose with everything loose; out through the lips with a small flutter."""
        v = gob if who == 'goblin' else big
        k = 1. if who == 'goblin' else 1.5
        a = v(r, .8 * k, [(0, f * .9), (.5, f * 1.15), (1, f * .85)], [(0, 'n'), (1, 'r')], [(0, 0), (.6, 1), (1, 0)], rough=.85, sub=.5, flutter=.9, breath=.45)
        s = .8 * k
        o = hiss(r, s, 'u', [(0, 0), (.25, 1), (1, 0)], .64 if who == 'goblin' else 1.75) * (1 - .7 * (np.sin(2 * np.pi * 17 * t(s)) > .3))
        return out(mix((a, 0), (o, -9, .8 * k + .15)))


@sound('snuff', 3, -20, 'world', 'hostile')
def _(r, i):
    """A cold flame put out against a wall: a breath, a last small word."""
    return hall(mix((band(white(r, .22), 600, 5000, 1) * decay(.22, .16, .004), 0), (whoosh(r, .3, np.linspace(1400, 300, n(.3)), decay(.3, .25, .004), .5), 0), (hiss(r, .3, 'O', [(0, 0), (.3, 1), (1, 0)]), -8, .08)), -9, **COLD)


# ---------------------------------------------------------------- talk: a murmur under the letters, two hundred of them to a conversation

def syllable(r, i, f, size, **k):
    """One vowel turning into its neighbour and shut off by the lips. Six ways, none of them a word; soft at the front so that they do not tap."""
    a, b = (('a', 'O'), ('e', 'r'), ('O', 'u'), ('A', 'e'), ('o', 'a'), ('r', 'A'))[i]
    s = .068 + .004 * i
    o = dict(rough=.05, sub=0., breath=.16, press=.7, jitter=.01, push=1.)
    o.update(k)
    return low(say(r, s, [(0, f * r.uniform(1., 1.06)), (1, f * r.uniform(.9, .98))], [(0, a), (1, b)], [(0, 0), (.22, 1), (.6, .8), (1, 0)], size=size, **o), 3400, 1)


ROOMLET = dict(sec=.35, bright=2600, early=.008, seed=4)


@sound('talk.low', 6, -26, 'world', 'hostile')
def _(r, i):
    """From the chest."""
    return hall(syllable(r, i, 112, 1.1), -20, **ROOMLET)


@sound('talk.high', 6, -26, 'world', 'hostile')
def _(r, i):
    """Nearer the nose, and warm."""
    return hall(syllable(r, i, 205, .9, press=.75), -20, **ROOMLET)


@sound('talk.ghost', 6, -27, 'world', 'hostile')
def _(r, i):
    """Most of it breath, and a room behind it that is not the room you are in."""
    v = 'aOeuoA'[i]
    s = .085
    return hall(mix((syllable(r, i, 150, 1., breath=.55, press=.9), -5), (low(hiss(r, s, v, [(0, 0), (.3, 1), (1, 0)], 1.05), 3800, 1), 0)), -7, sec=1.1, bright=2400, dark=300, early=.03, seed=17)


@sound('talk.goblin', 6, -25, 'world', 'hostile')
def _(r, i):
    """Grit in it."""
    return hall(syllable(r, i, 165, .72, rough=.75, sub=.4, press=.45, flutter=.4, tear=.25), -20, **ROOMLET)


# ---------------------------------------------------------------- the animals of the place, near to

def beast(name, takes, level):
    def put(f):
        sound('life.' + name, takes, level, 'world', 'ambient', note=f.__doc__)(lambda r, i: hall(f(r, i), -19, **OUT))
        return f
    return put


@beast('bleat', 3, -23)
def _(r, i):
    """A sheep, chewing. The voice shakes nine times a second because the chest does."""
    s = r.uniform(.5, .75)
    f = r.uniform(205, 250)
    v = say(r, s, [(0, f * .96), (.12, f * 1.04), (.8, f), (1, f * .84)], [(0, 'n'), (.12, 'e'), (.6, 'a'), (1, 'e')], [(0, 0), (.1, .9), (.7, .8), (1, 0)], size=.85, rough=.2, breath=.18, press=.45, push=2.)
    return v * (.62 + .38 * np.sin(2 * np.pi * np.cumsum(r.uniform(8.5, 10) * (1 + .1 * wander(r, s, 3, -1, 1))) / SR))


@beast('caw', 3, -22)
def _(r, i):
    """A crow with a point to make: two or three, evenly, the last one longest."""
    k = (2, 3, 1)[i]
    f = r.uniform(430, 500)
    return mix(*[(say(r, .3 + .1 * (j == k - 1), [(0, f * .82), (.2, f * 1.1), (1, f * .78)], [(0, 'O'), (.25, 'a'), (1, 'A')], [(0, 0), (.08, 1), (.75, .75), (1, 0)], size=.56, rough=.8, sub=.45, breath=.35, press=.5, flutter=.3, push=2.6, tear=.4), 0, .46 * j) for j in range(k)])


@beast('cluck', 3, -24)
def _(r, i):
    """A hen who had been thinking about something else: buk, buk, buk-AWK."""
    y, at = [], 0.
    for j in range((3, 2, 4)[i]):
        f = r.uniform(430, 520)
        y.append((say(r, .07, [(0, f * 1.2), (1, f * .8)], [(0, 'u'), (1, 'O')], [(0, 0), (.15, 1), (1, 0)], size=.42, rough=.3, breath=.2, press=.4, push=2.), -5, at))
        at += r.uniform(.12, .19)
    y.append((say(r, .3, [(0, 520), (.25, 940), (.6, 880), (1, 600)], [(0, 'O'), (.3, 'a'), (1, 'A')], [(0, 0), (.2, 1), (.6, .8), (1, 0)], size=.42, rough=.6, breath=.25, press=.45, flutter=.3, push=2.6, tear=.3), 0, at))
    return mix(*y)


@beast('mew', 3, -27)
def _(r, i):
    """A cat, once, to nobody in particular."""
    s = (.42, .3, .55)[i]
    f = r.uniform(520, 640)
    return say(r, s, [(0, f * .9), (.3, f * 1.22), (1, f * .8)], [(0, 'n'), (.12, 'i'), (.45, 'a'), (1, 'u')], [(0, 0), (.15, .7), (.45, 1), (1, 0)], size=.46, rough=.04, breath=.14, press=.55, push=1.3)


@beast('splash', 3, -25)
def _(r, i):
    """A fish the length of a hand, out and in again."""
    return mix((bubble(r, r.uniform(420, 620), .05, .6), 0, .02), (band(white(r, .09), 1400, 8000, 1) * decay(.09, .07, .003), -4), (grains(r, .3, lambda u: 50 * (1 - u), lambda: bubble(r, r.uniform(900, 2600), .02, .5) * r.uniform(.1, 1)), -3, .05))
