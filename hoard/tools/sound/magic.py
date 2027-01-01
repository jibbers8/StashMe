"""Spells, each of its own stuff: fire, frost, lightning, rock, chain, glass, stars, and a joke."""
import numpy as np
from synth import *
from voice import say, hiss
from book import sound
from blows import knock, crunch, blade, OUT, HALL
from ground import flame, splashing
from folk import ice, grind, clank


def spell(name, takes=3, level=-14, ears='both'):
    def put(f):
        sound(name, takes, level, ears, note=f.__doc__)(f)
        return f
    return put


# fire
@spell('spell.lance', 4, -13)
def lance(r, i):
    """A breath drawn in, a crack, and a bar of fire going away: the roar slides down as it leaves."""
    s = .75
    u = np.linspace(0, 1, n(s))
    a = np.minimum(1, u / .03) * (1 - u) ** 1.6
    roar = whoosh(r, s, 900 * (1 - .65 * u), a, .8, .5) * (.6 + .4 * wander(r, s, 38))
    return hall(pan(mix((whoosh(r, .09, np.linspace(300, 1600, n(.09)), np.linspace(0, 1, n(.09)) ** 2, .4), -4), (knock(r, 1.6, 2600), 5, .085), (thump(240, 52, .28, .03, 2.6), 6, .085), (roar, 3, .085), (flame(r, s, 1., 24, 60) * a, -2, .085)), 0), -13, **OUT)


@spell('spell.lance.hit', 3, -12, 'world')
def _(r, i):
    """Fire arriving: a soft heavy slap, and it takes hold."""
    e = env((0, 1), (.15, .5), (.8, 0)) ** 1.5
    return hall(mix((knock(r, 2.2, 1500), 3), (thump(170, 46, .32, .035, 2.6), 6), (whoosh(r, .5, np.linspace(900, 200, n(.5)), decay(.5, .45, .004), .9, .5), 4), (flame(r, .8, 1.4, 14, 70) * e, 2)), -14, **OUT)


@spell('burning', 3, -20, 'world')
def _(r, i):
    """Alight: a small gulp of flame."""
    return hall(mix((whoosh(r, .5, np.linspace(180, 620, n(.5)), env((0, 0), (.1, 1), (.5, 0)) ** 1.4, .8, .4), 0), (flame(r, .7, 1., 13, 40) * env((0, 0), (.1, 1), (.7, 0)), 0)), -16, **OUT)


@spell('erupt', 3, -8.5, 'world')
def erupt(r, i):
    """The primed one goes up: a lit cellar full of spirits. Hard front, a fat ball of low fire, a hail of sparks."""
    e = env((0, 1), (.2, .7), (1.3, 0)) ** 1.6
    return hall(mix((knock(r, 3, 1800), 12), (knock(r, 1.5, 4200), 9, .009), (thump(260, 34, .75, .045, 3.2), 5, .002), (whoosh(r, 1.0, np.linspace(1300, 110, n(1.)), decay(1., .8, .003), 1., .8), 7), (flame(r, 1.3, 2.4, 11, 130) * e, 8, .02)), -11, sec=1.9, bright=3400, dark=200, seed=21)


# two of us
@spell('together', 3, -9, 'world')
def together(r, i):
    """What a friend has left on them and we set off: a stroke, and out of it two bells a fifth apart that lean on each other and go up."""
    f = 392 * 2 ** (r.uniform(-.15, .15) / 12)
    low_, high_ = (ring(1.5, [q, q * 2.003, q * 2.76, q * 5.41], [1.2, .8, .45, .2], [1, .5, .35, .18], r, .001) for q in (f, f * 1.5))
    return hall(mix((knock(r, 2.4, 2400), 7), (thump(190, 42, .6, .04, 2.8), 6), (pan(low_, -.35), 1, .004), (pan(high_, .35), 1, .09), (whoosh(r, .8, np.linspace(500, 3200, n(.8)), decay(.8, .6, .05), .7, .4), -5, .02)), -9, sec=1.9, bright=6500, dark=250, seed=23)


# frost
def creakice(r, s, f0, f1, sharp=8):
    """What a frozen lake says: the high part of a crack arrives before the low, so it chirps down."""
    x = np.maximum(t(s), 1e-4)
    f = f1 + (f0 - f1) * np.exp(-x * sharp / s)
    return np.sin(2 * np.pi * np.cumsum(f) / SR) * np.exp(-5 * x / s) * np.minimum(1, x / .0005)


@spell('spell.rime', 3, -15)
def rime(r, i):
    """A cone of cold: hiss like snow blown over ice, and under it the ice itself cracking outward, each crack a chirp falling."""
    s = 1.0
    e = env((0, 0), (.04, 1), (.45, .8), (s, 0)) ** 1.3
    c = grains(r, s * .8, lambda u: 34 * (1 - u) + 6, lambda: creakice(r, r.uniform(.04, .13), r.uniform(5000, 9500), r.uniform(700, 1900)) * r.uniform(.1, 1))
    return hall(mix((pan(band(white(r, s), 3000, 13000, 1) * e * (.6 + .4 * wander(r, s, 30)), -.2), -9), (pan(whoosh(r, s, 1400 - 500 * t(s), e, .5), .2), -5), (pan(c, 0), 1), (pan(ice(r, s, lambda u: 90 * (1 - u) + 5), .15), -4, .05)), -11, sec=1.7, bright=8000, dark=500, seed=17)


@spell('chilled', 3, -21, 'world')
def _(r, i):
    """Rime closing over somebody: small glass, tightening."""
    return hall(mix((ice(r, .5, lambda u: 30 + 160 * u ** 2, 3000, 9000), 0), (creakice(r, .16, 7000, 1500), -4, .3), (creak_(r, .3), -9, .1)), -12, sec=1.2, bright=8000, dark=500, seed=17)


def creak_(r, s):
    from ground import creak
    return creak(r, s, 1500, 40, 130)


@spell('shatter', 3, -9, 'world')
def shatter(r, i):
    """Struck while frozen: a window as tall as a man. The bang, the sheet, and then all of it landing."""
    f = 10 ** r.uniform(3.1, 3.95, 40)
    pane = ring(.7, f, r.uniform(.06, .4, 40), r.uniform(.2, 1, 40), r, .0001)
    fall = grains(r, 1.1, lambda u: 330 * np.exp(-3.2 * u) + 4, lambda: ring(.22, [r.uniform(2300, 9500), r.uniform(4000, 13000)], [r.uniform(.03, .2), .05], [1, .5], r, .0001) * r.uniform(.03, 1) ** 1.7)
    return hall(mix((knock(r, 1.8, 4200), 7), (thump(280, 56, .3, .025, 2.6), 6), (pane / np.abs(pane).max(), 1), (creakice(r, .2, 9000, 600), 0), (fall, 2, .03), (band(white(r, .18), 2500, 14000, 1) * decay(.18, .12), -1)), -12, sec=1.8, bright=8000, dark=400, seed=17)


# lightning
def spark(r, s, rate, lo=1500):
    """Electricity: snaps, never evenly, each as wide as the world and a hundredth of a blink long."""
    return grains(r, s, rate, lambda: high(white(r, .006), r.uniform(lo * .4, lo * 2), 1) * decay(.006, r.uniform(.0008, .004), .00005) * r.uniform(.08, 1) ** 1.5)


def buzz(r, s, f=100):
    """An arc held open: it dies and strikes again twice in every turn."""
    ph = np.cumsum(f * (1 + .03 * r.normal(0, 1, n(s)).cumsum() / np.sqrt(n(s)))) / SR
    p = ph % 1
    return high((np.exp(-p * 14) - .07) * (1 + .5 * white(r, s) * np.exp(-p * 5)), 250) * (.5 + .5 * wander(r, s, 25))


@spell('spell.chain', 4, -12)
def chainl(r, i):
    """Lightning at arm's length: a tearing crack, not a boom, a buzz where it hung, and a small thunder after."""
    s = .5
    tear = spark(r, .12, lambda u: 700 * (1 - u) ** .7 + 60, 1100)
    return hall(pan(mix((knock(r, 1.4, 5200), 7), (tear, 5), (spark(r, s, lambda u: 160 * (1 - u) ** 2 + 4, 2200), 0, .06), (buzz(r, s) * env((0, 0), (.01, 1), (s, 0)) ** 1.5, -5, .01), (thump(300, 60, .2, .015, 2.6), 3), (low(tilt(r, .8, -5), 420) * decay(.8, .7, .03) * wander(r, .8, 14, .3, 1), 2, .03)), 0), -12, sec=1.8, bright=5000, dark=250, seed=12)


@spell('charged', 3, -21, 'world')
def _(r, i):
    """Hair standing up: a thin buzz and a few snaps."""
    s = .55
    return hall(mix((buzz(r, s, 120) * np.hanning(n(s)), -4), (spark(r, s, 45, 3000), 2)), -18, **OUT)


@spell('arc', 4, -10, 'world')
def arc(r, i):
    """Struck while charged: it leaps to everybody near. Three cracks, each quicker after the last."""
    y = []
    for k, at in enumerate((0, .07 + r.uniform(-.01, .02), .125 + r.uniform(-.01, .02))):
        y += [(knock(r, 1.3, 5500), 12 - 2 * k, at), (spark(r, .1, lambda u: 800 * (1 - u) + 40, 1300), 11 - 2 * k, at), (buzz(r, .14, 100 + 40 * k) * decay(.14, .12), 5 - 2 * k, at)]
    return hall(mix(*y, (thump(260, 44, .34, .025, 3.), 1), (low(tilt(r, .9, -4), 700) * decay(.9, .8, .02) * wander(r, .9, 12, .3, 1), -1, .02)), -11, sec=1.9, bright=5000, dark=220, seed=12)


# rock
@spell('spell.upthrust', 3, -11)
def upthrust(r, i):
    """The ground decides otherwise. A knock from below, a pillar grinding up, and what was on top of it coming down."""
    s = .55
    g = grind(r, s, .9, 200)
    e = env((0, .3), (.05, 1), (.35, .8), (s, 0))
    return hall(mix((thump(120, 30, .6, .05, 3.), 3), (knock(r, 3, 1100), 11), (g / np.abs(g).max() * e, 8, .015), (knock(r, 2.5, 1600), 9, .3), (thump(150, 48, .25, .02, 2.4), 0, .3),
                    (grains(r, .9, lambda u: 100 * (1 - u) ** 1.3 + 4, lambda: ring(.03, np.array([1, 1.7, 2.6]) * r.uniform(600, 2600), [.018, .012, .007], [1, .7, .4], r, .0002) * r.uniform(.05, 1) ** 1.6), 7, .28)), -13, **OUT)


# chain
def links(r, s, rate, f=2100):
    own = f * r.uniform(.75, 1.4, 7)
    def one():
        g = r.choice(own)
        return ring(.12, [g, g * 1.58, g * 2.41, g * 3.3], [.08, .06, .04, .02], [1, .8, .6, .4], r, .0002, .002) * r.uniform(.15, 1)
    return grains(r, s, rate, one)


@spell('spell.hook', 3, -16)
def hook(r, i):
    """Thrown iron: a flick of the wrist, links running out faster and faster."""
    s = .34
    u = np.linspace(0, 1, n(s))
    return hall(pan(mix((whoosh(r, s, 700 + 900 * u, np.sin(np.pi * u ** .6) ** 1.5, .3), 1), (links(r, s, lambda v: 40 + 80 * v), 0), (clank(r, 800, .14, 10), -6), (thump(170, 90, .07), -1)), 0), -15, **OUT)


@spell('spell.hook.hit', 3, -13, 'world')
def _(r, i):
    """It bites, the chain snaps straight, and somebody is leaving."""
    s = .4
    u = np.linspace(0, 1, n(s))
    return hall(mix((knock(r, 1.2, 3600), 4), (clank(r, 620, .3), 0), (thump(200, 62, .16, .015, 2.4), 4), (links(r, .25, lambda v: 170 * (1 - v), 2600), 0, .01), (whoosh(r, s, 400 + 700 * u, u * (1 - u) * 4, .5), -2, .08)), -14, **OUT)


# glass
@spell('spell.ward', 2, -15)
def ward(r, i):
    """A bowl of light set down over us: wet finger on the rim, D A D E, opening outwards."""
    s = 1.7
    x = t(s)
    y = []
    for k, (f, g) in enumerate(((293.7, -2), (440, -3), (587.3, -4), (659.3, -8), (1174.7, -10), (1762, -14))):
        e = np.minimum(1, np.maximum(0, x - .03 * k) / .09) * np.exp(-x * 2.4)
        v = sum(np.sin(2 * np.pi * f * m * x + .5 * np.sin(2 * np.pi * (4.5 + .3 * k) * x)) * a for m, a in ((1, 1), (2.003, .25), (3.01, .1)))
        y.append((pan(v * e, (-1) ** k * .15 * k), g))
    return hall(mix(*y, (pan(thump(140, 60, .3, .04, 2.), 0), 4), (pan(whoosh(r, .5, np.linspace(300, 2400, n(.5)), env((0, 0), (.12, 1), (.5, 0)) ** 1.5, .4), 0), -2)), -8, sec=2.2, seed=9)


@spell('spell.ward.hit', 4, -19, 'world')
def _(r, i):
    """Something small stopped by it: one drop on a glass roof."""
    f = r.choice([1174.7, 1318.5, 1760, 880])
    return hall(mix((ring(.6, np.array([1, 2.0, 3.01, 5.1]) * f, [.45, .25, .15, .06], [1, .3, .2, .1], r, .0004, .001), 0), (knock(r, .7, 4200), -3), (thump(210, 110, .06), -1)), -10, sec=1.4, seed=9)


@spell('spell.ward.burst', 2, -9.5, 'world')
def _(r, i):
    """The bowl lets go, outwards: a chord, and a shove."""
    y = [(ring(1.4, np.array([1, 2.0, 3.01]) * f, [1.1, .6, .3], [1, .35, .15], r, .0006, .001), -4) for f in (293.7, 440, 587.3, 880)]
    return hall(mix(*y, (thump(200, 38, .5, .04, 2.8), 9), (whoosh(r, .6, np.linspace(1600, 180, n(.6)), decay(.6, .5, .006), .8, .5), 5), (knock(r, 2, 2400), 3)), -10, sec=2., seed=9)


# stars
@spell('spell.starfall', 2, -11)
def starfall(r, i):
    """The long one. 1.6 s of the sky leaning in: a chord rising under a thin falling whistle. What lands is .hit."""
    s = 1.7
    u = np.linspace(0, 1, n(s))
    ch = sum(np.sin(2 * np.pi * np.cumsum(f * (1 + .5 * u ** 2)) / SR + k) * (.6 + .4 * np.sin(2 * np.pi * (3 + 5 * u) * u * s + k)) for k, f in enumerate((73.4, 146.8, 220, 293.7, 440))) * u ** 1.5
    wh = np.sin(2 * np.pi * np.cumsum(3200 - 1500 * u ** 1.5) / SR) * u ** 2
    wh2 = np.sin(2 * np.pi * np.cumsum(2700 - 1150 * u ** 1.5) / SR) * u ** 2.4
    st = grains(r, s, lambda v: 10 + 50 * v, lambda: ring(.3, [r.choice([1760, 2349.3, 2640, 3520, 4699])], [.25], [1], r, .0003) * r.uniform(.05, 1) ** 2)
    return hall(mix((pan(ch, 0), -9), (pan(wh, np.linspace(-.7, .1, n(s))), -17), (pan(wh2, np.linspace(.7, 0, n(s))), -19), (pan(low(tilt(r, s, -6), 130) * u ** 1.6, 0), 2), (pan(st, .2), -11)), -8, sec=2.4, seed=9)


@spell('spell.starfall.hit', 4, -6.5, 'world')
def _(r, i):
    """One star. A whistle cut off by the ground."""
    s = .2
    u = np.linspace(0, 1, n(s))
    w = np.sin(2 * np.pi * np.cumsum(3000 - 1900 * u ** 1.4) / SR) * u ** 2
    return hall(mix((w, -8), (knock(r, 3, 2000), 13, s), (knock(r, 1.6, 4600), 9, s + .008), (thump(280, 31, .9, .045, 3.2), 5, s), (whoosh(r, .8, np.linspace(1700, 120, n(.8)), decay(.8, .6, .003), 1., .7), 6, s), (ring(1.2, [587.3, 880, 1174.7, 1760], [1., .9, .7, .5], [1, .8, .6, .4], r, .0004, .001), -8, s),
                    (grains(r, .8, lambda v: 120 * (1 - v) ** 2, lambda: ring(.03, np.array([1, 1.7]) * r.uniform(700, 3500), [.018, .01], [1, .6], r, .0002) * r.uniform(.05, 1)), 0, s + .06)), -10, sec=2.2, bright=3800, dark=190, seed=21)


# a joke
@spell('spell.double', 2, -15)
def double(r, i):
    """Second Self: a cork drawn, backwards then forwards, and somebody who sounds like us saying 'hm'."""
    p = mix((ring(.12, [420, 880, 1500], [.07, .04, .02], [1, .5, .3], r, .001), 0), (thump(260, 120, .08), 0), (knock(r, 1.4, 1500), -3))
    sw = whoosh(r, .3, np.linspace(500, 2200, n(.3)), np.linspace(0, 1, n(.3)) ** 2, .35)
    v = say(r, .22, [(0, 118), (.5, 140), (1, 112)], [(0, 'n'), (1, 'n')], [(0, 0), (.3, 1), (1, 0)], breath=.2, push=1.)
    return hall(mix((pan(p[::-1], -.5), -5), (pan(sw, np.linspace(-.6, .6, n(.3))), -2), (pan(p, .5), 0, .3), (pan(v, .5), -9, .42)), -13, sec=.9, seed=8)


@spell('spell.double.hit', 2, -12, 'world')
def _(r, i):
    """He pops. He was mostly air and feathers."""
    return hall(mix((knock(r, 2, 1900), 10), (thump(300, 85, .16, .015, 2.4), 1), (ring(.1, [520, 1150], [.05, .03], [1, .5], r, .001), 1), (band(white(r, .6), 1200, 7000, 1) * decay(.6, .5, .01) * wander(r, .6, 30), -13, .02)), -14, **OUT)


# the staff
@spell('staff.bolt', 4, -18)
def bolt(r, i):
    """A plucked thread of light, a note from the scale each time, with a little push of air."""
    f = [587.3, 659.3, 698.5, 880][i]
    s = .3
    u = np.linspace(0, 1, n(s))
    y = sum(np.sin(2 * np.pi * np.cumsum(f * m * (1 + .5 * np.exp(-u * 18))) / SR) * a for m, a in ((1, 1), (2, .4), (3.01, .25))) * np.exp(-u * 7) * np.minimum(1, u * 300)
    return hall(pan(mix((y, 0), (whoosh(r, s, 1700 - 900 * u, np.exp(-u * 6) * np.minimum(1, u * 60), .4), 0), (thump(230, 100, .07), 0), (knock(r, .7, 4800), -4)), 0), -12, sec=1.1, seed=9)


@spell('staff.hit', 4, -17, 'world')
def _(r, i):
    """The thread snaps."""
    f = [587.3, 659.3, 698.5, 880][i]
    return hall(mix((knock(r, 1.1, 3800), 8), (ring(.35, np.array([1, 2.01, 3.4]) * f, [.25, .15, .08], [1, .5, .3], r, .0003, .002), 1), (thump(210, 75, .12, .015, 2.2), 0), (spark(r, .12, lambda u: 200 * (1 - u), 2500), -5)), -14, **OUT)
