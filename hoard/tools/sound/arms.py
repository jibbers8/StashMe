"""The twenty-two weapons, each to be known with the eyes shut. All of this goes on top of what is struck (blows.py has flesh, bone, armour, stone and wood) and says only what struck it.

swing and heavy are quickest at the middle of the weapon's own blow (rpg/Moves), counted from a twentieth of a second before it begins to cut."""
import numpy as np
from synth import *
from book import sound
from blows import OUT, knock, crunch, blade
from ground import creak, flame, bubble, splashing
from folk import ice
from magic import creakice, links, spark, buzz
from menus import coin
from air import round_, rms

NEAR = dict(sec=.45, bright=5200, dark=300, early=.012, seed=5)
CHURCH = dict(sec=4.2, bright=2600, dark=130, early=.06, seed=17)
LV = {'swing': -21, 'heavy': -17, 'hit': -15.5, 'hit.heavy': -12, 'draw': -21, 'idle': -33}
D5, D6 = 587.3, 1174.7


def arm(who, what, takes=2, level=None, **k):
    def put(f):
        sound('arm.%s.%s' % (who, what), takes, LV[what] if level is None else level, 'world', 'player', note=(f.__doc__ or '').strip(), **k)(f)
        return f
    return put


def dry(x, much=-21):
    return hall(x, much, **NEAR)


def norm(x):
    return x / (np.abs(x).max() + 1e-9)


def past(pk, after, sharp=2.2):
    """How fast it goes, for a blow at its quickest at pk seconds."""
    s = pk + after
    return s, swingspeed(s, min(.8, max(.2, pk / s)), sharp)


def cut(r, pk, after, tone, low_, width=.3, sharp=2.3, under=-5, edge=-22):
    s, v = past(pk, after, sharp)
    y = mix((whoosh(r, s, tone * r.uniform(.93, 1.08) * (.25 + .9 * v), v ** 2.6, width), 0), (whoosh(r, s, low_ * (.4 + .8 * v), v ** 1.8, .5), under))
    return mix((y, 0), (high(white(r, s), 5200) * v ** 6, edge)) if edge else y


def hump(s, k=1., p=2.):
    return np.sin(np.pi * np.linspace(0, 1, n(s)) ** k) ** p


# ---------------------------------------------------------------- The Squire's Sword: plain steel, nothing the matter with it

@arm('squire', 'swing', 3)
def _(r, i):
    """A yard of blade."""
    return cut(r, .10, .16, 1050, 330)


@arm('squire', 'heavy')
def _(r, i):
    """The same, meant."""
    return mix((cut(r, .115, .24, 760, 220, sharp=2.), 0), (blade(r, 36, (6, 18), .5, .3) * np.linspace(0, 1, n(.3)), -20))


@arm('squire', 'hit', 3)
def _(r, i):
    """An edge going in: steel's own short bright bite."""
    return dry(mix((knock(r, .8, 5200), 8), (blade(r, r.uniform(38, 44), (7, 22), .28, .32), 3), (band(white(r, .07), 2200, 7500, 1) * decay(.07, .04, .001), 0)))


@arm('squire', 'hit.heavy')
def _(r, i):
    """And the spine of it behind."""
    return dry(mix((knock(r, 1.2, 4200), 9), (blade(r, r.uniform(30, 34), (6, 22), .3, .4), 1), (band(white(r, .1), 1500, 6500, 1) * decay(.1, .07, .001), 1), (thump(190, 60, .2, .02, 2.2), 2)))


@arm('squire', 'draw', 1)
def _(r, i):
    """Out of the scabbard: leather, brass lip, air."""
    s = .34
    e = env((0, 0), (.05, .6), (.26, 1), (s, 0))[:n(s)]
    e = fit(e, s)
    return dry(mix((band(white(r, s), 1800, 7000, 1) * e * (.7 + .3 * wander(r, s, 60)), -5), (blade(r, 40, (6, 24), 1.0, 1.0), -2, .27), (knock(r, .7, 4500), -4, .27)), -17)


@arm('squire', 'idle')
def _(r, i):
    """A strap."""
    return mix((creak(r, .22, r.uniform(330, 420), 24, 12), 0), (tick(r, 2600, 6), -9, .24))


# ---------------------------------------------------------------- Candlewright: wax and flame

def wax(r, s, many=20):
    """Fat spitting in a flame."""
    return grains(r, s, many, lambda: band(white(r, .012), 1500, 6000, 1) * decay(.012, r.uniform(.003, .01), .0004) * r.uniform(.05, 1) ** 2)


def fwoom(r, s, lo, hi, e):
    return mix((whoosh(r, s, np.interp(np.linspace(0, 1, n(s)), [0, .35, 1], [lo, hi, lo]), e, 1., .7), 0), (flame(r, s, 1.6, 15, 10) * e, 3))


@arm('candlewright', 'swing', 3)
def _(r, i):
    """Not a cut in the air but a flame dragged through it: it gulps, and spits wax. The pitch goes up as the flame grows."""
    s, v = past(.09, .24, 1.6)
    return mix((fwoom(r, s, 150, 520, v), 0), (wax(r, s, 60) * v, -6))


@arm('candlewright', 'heavy')
def _(r, i):
    """All of it at once."""
    s, v = past(.125, .55, 1.3)
    return dry(mix((fwoom(r, s, 110, 680, v), 0), (thump(120, 44, .35, .04, 2.2), 2, .09), (wax(r, s, 90) * v, -6)))


@arm('candlewright', 'flare', 2, -13)
def _(r, i):
    """The flame lets go of the blade and goes on without it, roaring as it leaves."""
    s = .9
    u = np.linspace(0, 1, n(s))
    e = fit(env((0, 0), (.05, 1), (.3, .6), (s, 0)), s) ** 1.3
    return hall(mix((thump(140, 42, .36, .04, 2.4), 5), (whoosh(r, s, 620 * (1 - u) ** 1.2 + 130, e, 1., .8), 2), (flame(r, s, 2., 17, 60) * e, 6), (wax(r, s, 120) * e, 0)), -15, **OUT)


@arm('candlewright', 'hit', 3)
def _(r, i):
    """A soft whump, and hot wax."""
    s = .3
    e = decay(s, .24, .006)
    return dry(mix((thump(135, 62, .16, .03, 1.8), 4), (fwoom(r, s, 170, 480, e), 1), (wax(r, s, 90) * e, 1, .03)))


@arm('candlewright', 'hit.heavy')
def _(r, i):
    """A bigger one."""
    s = .6
    e = decay(s, .5, .008)
    return dry(mix((thump(120, 42, .3, .04, 2.2), 6), (fwoom(r, s, 120, 560, e), 3), (wax(r, s, 120) * e, 1, .03)))


@arm('candlewright', 'out', 1, -20)
def _(r, i):
    """Blown out. A puff, a wick, and the dark."""
    s = .7
    return dry(mix((whoosh(r, .14, np.linspace(900, 300, n(.14)), hump(.14, 1, 1.5), .7), 0), (thump(150, 60, .1, .02, 1.5), -3), (band(white(r, s), 2500, 7000, 1) * decay(s, .6, .03), -20, .08)))


@arm('candlewright', 'draw', 1)
def _(r, i):
    """It lights."""
    return dry(mix((band(white(r, .1), 2500, 8000, 1) * decay(.1, .08, .02), -8), (fwoom(r, .5, 140, 560, hump(.5, .5, 1.4)), 0, .06), (wax(r, .4, 26), -6, .15)))


@arm('candlewright', 'idle')
def _(r, i):
    """A flame turning over, and a drip."""
    s = .7
    return mix((flame(r, s, .8, 11, 4) * np.hanning(n(s)), 0), (bubble(r, r.uniform(700, 900), .03), -16, r.uniform(.3, .6)))


# ---------------------------------------------------------------- The Gatekeeper: iron and chain

def gate(r, f, s, long=1.):
    """Four hundredweight of bars."""
    p = plate(f, 40, r)
    return norm(ring(s, p, long / (1 + p / 700) + .05, 1 / (1 + p / 1400), r, .0006, .002))


@arm('gatekeeper', 'swing', 3)
def _(r, i):
    """It has to be pushed: a groan of hinge, chain dragging after."""
    s, v = past(.13, .3, 1.5)
    return mix((whoosh(r, s, 210 * (.4 + v), v ** 1.6, .7), 2), (creak(r, s, r.uniform(420, 500), 40, 90), -6), (links(r, s, lambda u: 60 * u + 10, 1500) * v, 0))


@arm('gatekeeper', 'heavy')
def _(r, i):
    """Walking in behind it."""
    s, v = past(.25, .4, 1.2)
    return mix((whoosh(r, s, 150 * (.4 + v), v ** 1.5, .8, .5), 3), (creak(r, s, 330, 24, 110), -5), (links(r, s, 60, 1300) * v, 0))


@arm('gatekeeper', 'hit', 3)
def _(r, i):
    """Bars, flat, and the chain catching up."""
    return dry(mix((knock(r, 2., 2100), 9), (gate(r, r.uniform(135, 165), .5, .4), 3), (thump(140, 52, .18, .02, 2.4), 2), (links(r, .24, lambda u: 90 * (1 - u) + 5, 1700), -3, .04)))


@arm('gatekeeper', 'hit.heavy')
def _(r, i):
    """Shut."""
    return dry(mix((knock(r, 3, 1500), 11), (gate(r, r.uniform(88, 100), .8, .7), 4), (thump(120, 38, .32, .03, 2.8), 5), (links(r, .5, lambda u: 90 * (1 - u) + 5, 1500), -2, .05)), -17)


@arm('gatekeeper', 'slam', 2, -11)
def _(r, i):
    """Into the ground, for everybody to hear."""
    return hall(mix((knock(r, 3.5, 1300), 12), (gate(r, r.uniform(72, 82), 1., .9), 4), (thump(110, 32, .5, .04, 3.), 7), (crunch(r, .4, 400, 3000, 150, 5), 0, .02), (links(r, .7, lambda u: 90 * (1 - u) + 5, 1400), -2, .07)), -15, **OUT)


@arm('gatekeeper', 'draw', 1)
def _(r, i):
    """Off its hinges."""
    return dry(mix((creak(r, .4, 380, 16, 44), 0), (links(r, .4, 34, 1500), 0, .1), (gate(r, 190, .4, .3), -6, .42), (knock(r, 1.5, 1800), 2, .42)))


@arm('gatekeeper', 'idle')
def _(r, i):
    """Two links."""
    return links(r, .35, 9, 1600)


# ---------------------------------------------------------------- Heron: a wire

def wire(r, s, f0, f1, e, thin=.03):
    """The air split by something too narrow to push it: nearly a note."""
    return whoosh(r, s, np.linspace(f0, f1, n(s)), e, thin)


@arm('heron', 'swing', 3)
def _(r, i):
    """Out and back, a thin wire of a sound."""
    s, v = past(.08, .13, 2.6)
    f = r.uniform(3100, 3500)
    return mix((wire(r, s, f * .7, f * 1.25, v ** 1.6), 0), (ring(s, [f, f * 1.5], [.12, .07], [1, .4], r, .003) * v, -16))


@arm('heron', 'heavy')
def _(r, i):
    """The long one: it sings all the way."""
    s, v = past(.125, .3, 1.8)
    return mix((wire(r, s, 1900, 4700, v ** 1.4), 0), (ring(.5, [2349.3, 3520], [.4, .3], [1, .7], r, .002, .001), -9, .08))


@arm('heron', 'hit', 3)
def _(r, i):
    """Tsk, and the wire shivering."""
    f = r.uniform(2850, 3050)
    return dry(mix((knock(r, .5, 6500), 5), (ring(.2, f * np.array([1, 2.02, 3.1]), [.12, .06, .03], [1, .5, .2], r, .0001, .002), -2), (band(white(r, .03), 4500, 11000, 1) * decay(.03, .02, .001), 3), (tick(r, 1900, 3), 2)))


@arm('heron', 'hit.heavy')
def _(r, i):
    """All of its length: gone through."""
    return dry(mix((knock(r, .7, 6000), 8), (ring(.4, [2349.3, 4698, 6280], [.3, .16, .08], [1, .4, .2], r, .0001, .0012), 0), (whoosh(r, .2, np.linspace(5200, 2400, n(.2)), decay(.2, .16, .004), .15), 0), (thump(260, 90, .1, .012, 2.), 1)), -17)


@arm('heron', 'tip', 2, -13)
def _(r, i):
    """The last inch of it, where it wants to be used: one clear thin note, the high A, and its octave after it."""
    return hall(mix((knock(r, .6, 6500), 6), (ring(.8, [3520, 3527], [.7, .6], [1, .7], r, .00008), 2), (ring(.5, [7040], [.3], [1], r, .00008), -5, .03), (thump(280, 90, .09, .012, 2.), 0)), -16, **OUT)


@arm('heron', 'draw', 1)
def _(r, i):
    """A finger along it."""
    s = .4
    e = fit(env((0, 0), (.25, 1), (s, 0)), s)
    return dry(mix((wire(r, s, 2200, 3600, e ** 1.5, .02), 0), (ring(.6, [3520, 5280], [.5, .3], [1, .3], r, .0002, .001), -5, .3)), -15)


@arm('heron', 'idle')
def _(r, i):
    """It is never quite still."""
    s = .6
    f = r.uniform(2900, 3100)
    return np.sin(2 * np.pi * f * t(s)) * np.hanning(n(s)) * (.6 + .4 * np.sin(2 * np.pi * 9 * t(s))) + .3 * wire(r, s, f, f, np.hanning(n(s)), .01)


# ---------------------------------------------------------------- Fetch: a wooden clonk that travels

def clonk(r, f, s=.3, long=1.):
    m = np.array([1, 2.42, 3.9, 5.3]) * f
    return mix((knock(r, 1.1, 2400), -1), (norm(ring(s, m, np.array([.16, .08, .05, .03]) * long, [1, .55, .3, .15], r, .0007)), 2), (norm(ring(s, m * .47, .12 * long, [.7, .3, .1, .05], r, .001)), -3))


def spin(r, s, v, hz=13.):
    """A round thing turning as it goes: it breathes so many times a second."""
    turn = .5 + .5 * np.sin(2 * np.pi * hz * t(s) * (1 + .15 * t(s))) ** 2
    return whoosh(r, s, 460 * (.8 + .4 * turn), v * turn, .22) + .5 * whoosh(r, s, 190, v * turn, .4)


@arm('fetch', 'swing', 3)
def _(r, i):
    """Let go, turning."""
    s = .55
    return mix((clonk(r, 360, .12, .5), -12), (spin(r, s, fit(env((0, 0), (.07, 1), (s, 0)), s) ** 1.2), 0))


@arm('fetch', 'heavy')
def _(r, i):
    """Harder, lower, and it hums."""
    s = .7
    e = fit(env((0, 0), (.07, 1), (s, 0)), s) ** 1.1
    return mix((clonk(r, 300, .16, .6), -9), (spin(r, s, e, 17.), 0), (np.sin(2 * np.pi * 220 * t(s)) * e * (.5 + .5 * np.sin(2 * np.pi * 17 * t(s))), -15))


@arm('fetch', 'hit', 3)
def _(r, i):
    """Clonk."""
    return dry(mix((clonk(r, (392, 440, 349)[i] * r.uniform(.99, 1.01)), 4), (thump(210, 110, .08, .012, 1.6), 0)))


@arm('fetch', 'hit.heavy')
def _(r, i):
    """A bigger clonk."""
    return dry(mix((clonk(r, (262, 294)[i], .45, 1.5), 5), (thump(170, 60, .18, .02, 2.2), 3)))


@arm('fetch', 'bounce', 3, -15)
def _(r, i):
    """On to the next one."""
    return dry(mix((clonk(r, (440, 494, 587)[i]), 4), (spin(r, .25, decay(.25, .24, .01), 15), -8, .02)))


@arm('fetch', 'back', 2, -17)
def _(r, i):
    """Home: the hum comes up, then the palm, the strap, the arm behind it."""
    s = .1
    u = np.linspace(0, 1, n(s))
    return dry(mix((whoosh(r, s, 420 + 200 * u, u ** 2.5, .25), -4), (clonk(r, 294, .25, .8), 3, s), (band(white(r, .06), 500, 2600, 1) * decay(.06, .04, .001), 3, s), (thump(130, 64, .12, .02, 1.8), 2, s)))


@arm('fetch', 'draw', 1)
def _(r, i):
    """Knuckles on it, twice."""
    return dry(mix((clonk(r, 349, .2, .7), 0), (clonk(r, 440, .25, .8), 1, .13), (creak(r, .16, 260, 34, 16), -12, .3)))


@arm('fetch', 'idle')
def _(r, i):
    """A rim tapped by a thumb."""
    return clonk(r, r.uniform(380, 420), .18, .5)


# ---------------------------------------------------------------- Woodsplitter

def split(r, s, many=420):
    """Along the grain: a tearing of fibres, dry, each a little plank of its own."""
    return grains(r, s, lambda u: many * (1 - u) ** 1.6 + 6, lambda: ring(.03, np.array([1, 1.9, 3.2]) * r.uniform(380, 2100), [.018, .01, .006], [1, .8, .5], r, .0003) * r.uniform(.05, 1) ** 1.4, lambda u: (1 - u) ** 1.1)


def log(r, f, s=.2, long=.1):
    return norm(ring(s, np.array([1, 1.7, 2.6, 3.8]) * f, long, [1, .8, .5, .3], r, .0007))


@arm('woodsplitter', 'swing', 3)
def _(r, i):
    """Overhead, all head and no edge."""
    return cut(r, .10, .22, 380, 115, .5, 1.9, 2, None)


@arm('woodsplitter', 'heavy')
def _(r, i):
    """The second chop."""
    return mix((cut(r, .11, .32, 300, 90, .5, 1.7, 3, None), 0), (creak(r, .11, 200, 40, 90), -14))


@arm('woodsplitter', 'hit', 3)
def _(r, i):
    """A log that has been waiting for it: crack, and the halves part."""
    return dry(mix((knock(r, 1.5, 2300), 10), (split(r, .26), 4, .004), (log(r, r.uniform(190, 250)), 1), (thump(170, 66, .15, .016, 2.2), 1)))


@arm('woodsplitter', 'hit.heavy')
def _(r, i):
    """Clean through, and both halves land."""
    fall = [(log(r, r.uniform(260, 420), .16, .09), -8 - 3 * k, at) for k, at in enumerate((.26, .33, .41))]
    return dry(mix((knock(r, 2.2, 1900), 12), (split(r, .42, 620), 6, .004), (log(r, r.uniform(140, 170), .3, .16), 2), (thump(140, 44, .28, .025, 2.6), 5), *fall), -18)


@arm('woodsplitter', 'split', 1, -11)
def _(r, i):
    """The ground goes the way of the log, and keeps going, away from you."""
    s = 1.0
    run = [(mix((knock(r, 2, 1500), 6), (split(r, .2, 300), 3), (thump(120, 46, .2, .03, 2.4), 2)), -2.2 * k, .085 * k) for k in range(8)]
    return hall(mix(*run, (low(tilt(r, s, -5), 160) * decay(s, .9, .02), 3)), -15, **OUT)


@arm('woodsplitter', 'draw', 1)
def _(r, i):
    """Worked out of the block."""
    return dry(mix((creak(r, .22, 300, 60, 24), 0), (log(r, 230, .2, .11), 4, .24), (split(r, .1, 160), -4, .24)))


@arm('woodsplitter', 'idle')
def _(r, i):
    """Seasoned wood, ticking."""
    return mix((clonk(r, r.uniform(500, 640), .06, .3), 0), (tick(r, 1500, 4), -4, r.uniform(.12, .3)))


# ---------------------------------------------------------------- The Miller's Arm: canvas and creaking

def canvas(r, s, e, hz=24.):
    """A sail that is not quite full: it flogs."""
    f = np.cumsum(hz * (.7 + .6 * e)) / SR + .15 * wander(r, s, 8)
    slap = np.maximum(0, np.sin(2 * np.pi * f)) ** 3
    return band(white(r, s), 170, 1500, 1) * e * (.25 + slap) + .4 * band(white(r, s), 1500, 4200, 1) * e * slap ** 2


@arm('miller', 'swing', 4)
def _(r, i):
    """One time round. Played quicker and quicker, so there is nothing in it that minds."""
    s, v = past(.14, .34, 1.3)
    return mix((canvas(r, s, v ** 1.2), 0), (whoosh(r, s, 170 * (.5 + v), v ** 1.6, .6, .3), 3), (creak(r, s, r.uniform(240, 290), 18, 40) * (.4 + v), -4))


@arm('miller', 'heavy')
def _(r, i):
    """The last, with the whole mill behind it."""
    s, v = past(.14, .5, 1.1)
    return mix((canvas(r, s, v, 18), 0), (whoosh(r, s, 120 * (.5 + v), v ** 1.4, .7, .5), 4), (creak(r, s, 180, 14, 30), -2))


@arm('miller', 'hit', 3)
def _(r, i):
    """A wet sheet and the spar it is on."""
    s = .16
    return dry(mix((band(white(r, s), 260, 2600, 1) * decay(s, .11, .0012), 7), (norm(ring(.18, np.array([1, 1.6, 2.7]) * r.uniform(170, 215), .1, [1, .6, .3], r, .0009)), 2), (thump(160, 74, .13, .018, 2.), 2), (canvas(r, .25, decay(.25, .2, .01), 30), -4, .03)))


@arm('miller', 'hit.heavy')
def _(r, i):
    """And something in it gives."""
    s = .24
    return dry(mix((band(white(r, s), 200, 2200, 1) * decay(s, .17, .0012), 8), (norm(ring(.3, np.array([1, 1.6, 2.7]) * r.uniform(120, 140), .18, [1, .6, .3], r, .0009)), 3), (thump(130, 46, .26, .026, 2.4), 5), (creak(r, .4, 210, 50, 14), -4, .08), (canvas(r, .4, decay(.4, .35, .01), 22), -3, .04)))


@arm('miller', 'draw', 1)
def _(r, i):
    """Let out."""
    s = .55
    e = fit(env((0, 0), (.12, 1), (.35, .4), (s, 0)), s)
    return dry(mix((canvas(r, s, e, 15), 0), (creak(r, .5, 230, 10, 30), -3, .05), (thump(120, 60, .14, .02, 1.8), -2, .1)))


@arm('miller', 'idle')
def _(r, i):
    """No wind to speak of."""
    s = .8
    return mix((creak(r, s, r.uniform(230, 270), 5, 11), 0), (canvas(r, .3, np.hanning(n(.3)), 9), -12, .4))


# ---------------------------------------------------------------- Patience: nearly nothing, and then the door of a cathedral

@arm('patience', 'swing', 2, -30)
def _(r, i):
    """You could miss it."""
    s, v = past(.12, .3, 1.4)
    return whoosh(r, s, 85 * (.6 + .5 * v), v ** 1.5, .9, .5)


@arm('patience', 'heavy', 1, -29)
def _(r, i):
    """You could miss it."""
    s, v = past(.12, .3, 1.4)
    return whoosh(r, s, 75 * (.6 + .5 * v), v ** 1.5, .9, .6)


@arm('patience', 'raise', 2, -29)
def _(r, i):
    """On its way up. A hinge the size of a man, very slowly, and everything else getting out of its way."""
    s = .92
    u = np.linspace(0, 1, n(s))
    e = u ** 1.6
    e[-n(.05):] *= np.linspace(1, 0, n(.05))
    return mix((creak(r, s, 92, 7, 26, .1) * (.3 + u) * (e > 0), 0), (sum(np.sin(2 * np.pi * f * t(s) + r.uniform(0, 6)) for f in (73.4, 110.3)) * e * .5, -4), (low(white(r, s), 260) * e, -4))


def door(r, f=58., big=1.):
    """Twenty feet of oak and iron, shut on a stone jamb, and the nave hearing about it."""
    latch = mix((knock(r, 1.2, 2600), 0), (norm(ring(.2, np.array([1, 1.6, 2.3, 3.7]) * 520, .1, [1, .7, .5, .3], r, .0004, .002)), -3))
    return mix((knock(r, 4, 700), 12), (knock(r, 2, 1600), 6, .006), (thump(f * 2.4, f * .62, .8 * big, .05, 2.8), 7), (norm(ring(.7, np.array([1, 1.52, 2.21, 3.1, 4.3]) * f * 1.6, [.6, .45, .3, .2, .12], [1, .9, .7, .4, .2], r, .0012)), 2), (latch, -10, .07))


@arm('patience', 'hit', 2, -11)
def _(r, i):
    """The door."""
    return hall(struck(door(r, 62), 5, .09), -9, **CHURCH)


@arm('patience', 'hit.heavy', 1, -9)
def _(r, i):
    """The door, by somebody who was waiting for you on the other side of it."""
    return hall(struck(door(r, 54, 1.3), 5, .1), -7, **CHURCH)


@arm('patience', 'toll', 1, -10)
def _(r, i):
    """It lands, on nobody: stone on stone, and the same nave."""
    return hall(mix((struck(door(r, 50, 1.2), 5, .1), 0), (crunch(r, .4, 300, 2600, 160, 6), 0, .02)), -8, **CHURCH)


@arm('patience', 'draw', 1, -25)
def _(r, i):
    """Something large is stood up."""
    return hall(mix((low(tilt(r, .5, -4), 300) * hump(.5, 1.3, 1.), 0), (thump(80, 38, .4, .05, 1.8), 3, .4)), -12, **CHURCH)


@arm('patience', 'idle', 1, -37)
def _(r, i):
    """A building with nobody in it."""
    s = 1.6
    return hall(sum(np.sin(2 * np.pi * f * t(s)) for f in (73.4, 110.2, 146.4)) * np.hanning(n(s)), -8, **CHURCH)


# ---------------------------------------------------------------- Floe: ice

def skate(r, s, e, f=2600):
    """A runner on good ice: a hiss with the ice's own low note under it."""
    return whoosh(r, s, f * (.7 + .5 * e), e, .35) + .5 * whoosh(r, s, 340 * (.8 + .3 * e), e, .12) + .25 * high(white(r, s), 6000) * e ** 2 * (.5 + .5 * wander(r, s, 40))


@arm('floe', 'swing', 3)
def _(r, i):
    """Low and long, laid along the ice."""
    s, v = past(.13, .42, 1.2)
    return mix((skate(r, s, v), 0), (creakice(r, .12, 6500, 1300), -10, .11))


@arm('floe', 'heavy')
def _(r, i):
    """The third."""
    s, v = past(.15, .5, 1.1)
    return mix((skate(r, s, v, 2100), 0), (whoosh(r, s, 160 * (.6 + v), v ** 1.4, .6), 2), (creakice(r, .2, 8000, 700), -5, .13))


@arm('floe', 'hit', 3)
def _(r, i):
    """A pond in the first week of it: it chirps where it cracks."""
    return dry(mix((knock(r, .9, 4800), 6), (creakice(r, .16, r.uniform(7000, 9500), r.uniform(500, 800)), 4), (creakice(r, .1, 6000, 1100), -2, r.uniform(.02, .05)), (ice(r, .3, lambda u: 90 * (1 - u) + 4), -1, .02), (thump(240, 90, .1, .014, 2.), -1)))


@arm('floe', 'hit.heavy')
def _(r, i):
    """The whole lake says it."""
    return dry(mix((knock(r, 1.4, 3800), 9), (creakice(r, .5, 9500, 240, 11), 4), (creakice(r, .3, 7000, 420), 0, .06), (ice(r, .5, lambda u: 160 * (1 - u) + 4), 1, .02), (thump(190, 50, .26, .024, 2.4), 3)), -15)


@arm('floe', 'freeze', 2, -14)
def _(r, i):
    """It closes over them, from the feet up, and shuts."""
    s = .5
    return hall(mix((ice(r, s, lambda u: 30 + 260 * u ** 2, 2500, 9500), 0), (creak(r, s, 1500, 40, 150), -9), (creakice(r, .3, 9000, 500), 4, s - .02), (knock(r, 1.2, 3600), 6, s - .02), (thump(200, 70, .16, .02, 2.), 0, s - .02)), -14, **OUT)


@arm('floe', 'slide', 2, -25)
def _(r, i):
    """Feet that have decided to go."""
    s = .7
    return skate(r, s, fit(env((0, 0), (.1, 1), (s, 0)), s) ** 1.2, 1900)


@arm('floe', 'draw', 1)
def _(r, i):
    """Broken out of a trough."""
    return dry(mix((creakice(r, .2, 7500, 900), 2), (creakice(r, .3, 9000, 500), 2, .16), (ice(r, .5, lambda u: 60 * (1 - u) + 6), 0, .16)), -15)


@arm('floe', 'idle')
def _(r, i):
    """A lake at night: one long falling chirp from the other side."""
    return hall(creakice(r, .5, r.uniform(2400, 3400), r.uniform(300, 420), 9), -7, sec=1.6, bright=5000, dark=400, seed=17)


# ---------------------------------------------------------------- The Long Drop: a deep hammer

def iron(r, f, many, long, s):
    p = plate(f, many, r)
    return norm(ring(s, p, long / (1 + p / 900) + .04, .5, r, .001, .002))


@arm('longdrop', 'swing', 2, -18)
def _(r, i):
    """Round it comes, and it does not want to stop."""
    return cut(r, .13, .4, 300, 95, .5, 1.5, 3, None)


@arm('longdrop', 'up', 2, -17)
def _(r, i):
    """Up after it: a rope's groan and a great deal of air."""
    s, v = past(.16, .55, 1.1)
    return mix((whoosh(r, s, np.linspace(110, 460, n(s)), v, .5, .4), 2), (creak(r, .3, 190, 60, 20), -8), (thump(100, 50, .2, .03, 2.), 0))


@arm('longdrop', 'heavy', 2, -18)
def _(r, i):
    """Over the top."""
    return cut(r, .11, .36, 260, 80, .5, 1.6, 3, None)


@arm('longdrop', 'fall', 1, -19, loop=True)
def _(r, i):
    """The way down: air leaning on a flat iron face. Goes round until it arrives."""
    return round_(lambda s: rms(whoosh(r, s, 210, np.ones(n(s)) * (.7 + .3 * wander(r, s, 14)), .5, .6)) + .35 * rms(whoosh(r, s, 640, .5 + .5 * wander(r, s, 9), .12)), 2., .5)


@arm('longdrop', 'hit', 2, -13)
def _(r, i):
    """A pile driver, going in a foot."""
    return dry(mix((knock(r, 3, 1100), 11), (thump(135, 34, .42, .035, 2.8), 8), (iron(r, 230, 18, .3, .4), -4)), -18)


@arm('longdrop', 'hit.heavy', 2, -10)
def _(r, i):
    """The same from higher."""
    return hall(mix((knock(r, 4, 900), 12), (struck(thump(125, 27, .85, .045, 3.), 4, .1), 9), (iron(r, 180, 22, .4, .6), -4), (crunch(r, .3, 300, 2200, 120, 6), 0, .01)), -15, **OUT)


@arm('longdrop', 'slam', 2, -8.5)
def _(r, i):
    """Arrived. Everything within three yards leaves the ground."""
    return hall(mix((knock(r, 4, 900), 13), (struck(thump(120, 25, 1.2, .055, 3.2, .8), 4, .12), 9), (iron(r, 150, 24, .5, .8), -4), (crunch(r, .6, 300, 2600, 200, 6), 2, .015)), -13, **OUT)


@arm('longdrop', 'draw', 1)
def _(r, i):
    """Set down on its head."""
    return dry(mix((creak(r, .2, 190, 34, 20), -6), (thump(110, 40, .3, .03, 2.4), 5, .2), (knock(r, 2.5, 1000), 6, .2)))


@arm('longdrop', 'idle')
def _(r, i):
    """A long handle, a heavy end."""
    return creak(r, .4, r.uniform(150, 180), 7, 14)


# ---------------------------------------------------------------- The Cutpurses: little coins

PURSE = [1760, 1975, 2349.3, 2640, 2960, 3520]


def chink(r, many, over):
    return mix(*[(coin(r, r.choice(PURSE) * r.uniform(.985, 1.015), .22) * decay(.22, .2), r.uniform(-7, 0), r.uniform(0, over)) for _ in range(many)])


@arm('cutpurses', 'swing', 4, -24)
def _(r, i):
    """Quick as fingers, with somebody else's money in the sleeve."""
    return mix((cut(r, .0625, .08, 2700, 900, .25, 2.6, -8, -12), 0), (chink(r, 2, .06), -12, .04))


@arm('cutpurses', 'heavy', 2, -20)
def _(r, i):
    """Both, and the whole sleeve."""
    return mix((cut(r, .09, .16, 2000, 600, .3, 2.2, -5, -14), 0), (chink(r, 5, .12), -9, .05))


@arm('cutpurses', 'hit', 4, -17)
def _(r, i):
    """Snip."""
    return dry(mix((knock(r, .6, 6000), 6), (band(white(r, .03), 3000, 9000, 1) * decay(.03, .02, .0005), 4, .012), (tick(r, 2400, 4), 2), (chink(r, 2, .05), -3, .02)))


@arm('cutpurses', 'hit.heavy', 2, -13.5)
def _(r, i):
    """Snip, and something falls out."""
    return dry(mix((knock(r, .9, 5000), 8), (band(white(r, .05), 2200, 8000, 1) * decay(.05, .035, .0005), 5, .015), (thump(230, 90, .1, .014, 2.), 2), (chink(r, 7, .22), 0, .03)))


@arm('cutpurses', 'purse', 3, -16)
def _(r, i):
    """From behind: a whole handful, up the scale."""
    return dry(mix((knock(r, .7, 5200), 4), *[(coin(r, f * r.uniform(.995, 1.005), .4), -k * .7, .02 + .035 * k * r.uniform(.8, 1.2)) for k, f in enumerate(sorted(r.choice(PURSE, 4, replace=False)))]), -16)


@arm('cutpurses', 'draw', 1)
def _(r, i):
    """Two blades out of two sleeves, and a coin spun."""
    return dry(mix((blade(r, 70, (5, 14), .3, .3), -4), (blade(r, 78, (5, 14), .3, .3), -4, .08), (coin(r, 2349.3, .5), 0, .2), (coin(r, 2349.3, .3), -7, .33)))


@arm('cutpurses', 'idle')
def _(r, i):
    """One walked over the knuckles."""
    return mix(*[(coin(r, 2349.3 * r.uniform(.99, 1.01), .14) * decay(.14, .1), -3 * k, .11 * k) for k in range(3)])


# ---------------------------------------------------------------- The Wasps: bees

def bees(r, s, f, e, many=3):
    """Wings at so many beats a second: a saw with the corners off, several, none in tune."""
    f = np.broadcast_to(f, n(s))
    y = np.zeros(n(s))
    for k in range(many):
        ph = np.cumsum(f * (1 + .05 * (k - many / 2) / many) * (1 + .03 * wander(r, s, 14, -1, 1))) / SR + r.uniform()
        w = ph % 1
        y += (np.minimum(w / .7, (1 - w) / .3) * 2 - 1) * (.6 + .4 * wander(r, s, 24))
    return bell(high(low(drive(y / many, 2.), 4200, 1), 160, 1), 1100, 5) * e


def off(s, up=.05, p=1.3):
    return fit(env((0, 0), (up, 1), (s, 0)), s) ** p


@arm('wasps', 'swing', 4)
def _(r, i):
    """Bzzt: out of the hand, and its voice goes down as it goes away."""
    s = .34
    u = np.linspace(0, 1, n(s))
    return mix((bees(r, s, 262 * (1.12 - .3 * u) * r.uniform(.95, 1.06), off(s)), 0), (whoosh(r, .16, 2600, hump(.16), .3), -6))


@arm('wasps', 'throw', 2, -17)
def _(r, i):
    """Both, angry."""
    s = .55
    u = np.linspace(0, 1, n(s))
    return mix((bees(r, s, 294 * (1.2 - .35 * u), off(s, .06, 1), 5), 0), (whoosh(r, .22, 1800, hump(.22), .35), -3))


@arm('wasps', 'heavy', 2)
def _(r, i):
    """Held, and let go."""
    s = .45
    u = np.linspace(0, 1, n(s))
    return mix((bees(r, s, 278 * (1.2 - .35 * u), off(s, .06, 1), 5), 0), (whoosh(r, .2, 2000, hump(.2), .35), -4))


@arm('wasps', 'hit', 4)
def _(r, i):
    """Stung."""
    s = .2
    return dry(mix((knock(r, .6, 5600), 3), (bees(r, s, 390 * r.uniform(.95, 1.06) * (1 - .2 * t(s) / s), decay(s, .2, .002), 2), 5), (tick(r, 2100, 4), 1)))


@arm('wasps', 'hit.heavy', 2)
def _(r, i):
    """And it stays in, and is not pleased."""
    s = .4
    return dry(mix((knock(r, 1., 4600), 8), (thump(220, 84, .1, .014, 2.), 2), (bees(r, s, np.linspace(420, 300, n(s)), decay(s, .34, .002) * (.5 + .5 * np.sin(2 * np.pi * 21 * t(s)) ** 2), 3), 2)))


@arm('wasps', 'back', 3, -20)
def _(r, i):
    """Home by itself: rising as it comes, and quiet in the palm."""
    s = .2
    u = np.linspace(0, 1, n(s))
    return dry(mix((bees(r, s, 230 * (.9 + .35 * u), u ** 2.2, 2), 0), (tick(r, 1700, 5), 4, s), (band(white(r, .04), 600, 3000, 1) * decay(.04, .025, .001), 2, s)))


@arm('wasps', 'draw', 1)
def _(r, i):
    """The nest wakes."""
    s = .7
    u = np.linspace(0, 1, n(s))
    return dry(bees(r, s, 150 + 110 * u, hump(s, 1.4, 1.2), 7))


@arm('wasps', 'idle')
def _(r, i):
    """One of them turns over."""
    s = r.uniform(.4, .7)
    return bees(r, s, 190 + 25 * np.sin(2 * np.pi * 1.7 * t(s)), np.hanning(n(s)) ** 1.5, 1)


# ---------------------------------------------------------------- Briar and Bramble: leather and tearing

def tear(r, s, up=1.):
    """Cloth, hide: thread after thread, faster and higher as it goes."""
    return grains(r, s, lambda u: 160 + 600 * u, lambda: band(white(r, .008), 700, 5200, 1) * decay(.008, .005, .0003) * r.uniform(.1, 1), lambda u: np.sin(np.pi * min(1, u * .9 + .1)) ** .6) + .25 * band(white(r, s), 500, 3000, 1) * hump(s, 1, 1) * (1 + up * wander(r, s, 60, -1, 1))


@arm('briar', 'swing', 3)
def _(r, i):
    """Leather running out, and the end of it going faster than sound."""
    s, v = past(.095, .2, 1.8)
    return dry(mix((whoosh(r, s, 500 + 1500 * np.clip(t(s) / .095, 0, 1) ** 2, v, .35), 0), (creak(r, .08, 300, 60, 120), -10), (knock(r, .5, 5200), 5, .095), (band(white(r, .03), 1200, 8000, 1) * decay(.03, .02, .0002), 5, .095)))


@arm('briar', 'heavy')
def _(r, i):
    """Both, crossed: two cracks."""
    s, v = past(.105, .3, 1.5)
    c = mix((knock(r, .7, 4600), 6), (band(white(r, .04), 900, 7500, 1) * decay(.04, .03, .0002), 6))
    return dry(mix((whoosh(r, s, 380 + 1400 * np.clip(t(s) / .105, 0, 1) ** 2, v, .4), 0), (creak(r, .1, 240, 50, 110), -9), (c, 0, .105), (c, -3, .14)))


@arm('briar', 'hit', 3)
def _(r, i):
    """Thorns, going in one way and coming out the other."""
    return dry(mix((knock(r, .8, 3600), 5), (tear(r, .14), 5, .006), (band(white(r, .05), 400, 2200, 1) * decay(.05, .035, .0008), 4)))


@arm('briar', 'hit.heavy')
def _(r, i):
    """Longer."""
    return dry(mix((knock(r, 1.1, 3000), 8), (tear(r, .28), 6, .008), (band(white(r, .08), 300, 2000, 1) * decay(.08, .06, .0008), 5), (thump(190, 66, .16, .02, 2.2), 2)))


@arm('briar', 'nine', 2, -10)
def _(r, i):
    """All of them at once, open."""
    y = [(tear(r, r.uniform(.2, .4)), -r.uniform(0, 5), .02 + .03 * k) for k in range(7)]
    return hall(mix((knock(r, 1.8, 2600), 11), (thump(170, 46, .3, .028, 2.6), 5), *y, (creak(r, .3, 260, 120, 30), -4, .05)), -15, **OUT)


@arm('briar', 'draw', 1)
def _(r, i):
    """Uncoiled on the floor."""
    s = .5
    return dry(mix((creak(r, .3, 280, 34, 70), -2), (grains(r, s, 60, lambda: tick(r, r.uniform(900, 3000), 5) * r.uniform(.1, 1)), 0), (band(white(r, s), 600, 2600, 1) * np.hanning(n(s)) * wander(r, s, 20), -7)))


@arm('briar', 'idle')
def _(r, i):
    """Wrapped tighter."""
    return creak(r, .35, r.uniform(280, 340), 16, 34)


# ---------------------------------------------------------------- Flint and Steel: click, click, SPARK

def flint(r, f):
    """Stone, no longer than a letter of the alphabet."""
    return mix((knock(r, .5, f * 1.6), 7), (ring(.06, np.array([1, 2.3, 3.9]) * f, [.03, .016, .01], [1, .6, .3], r, .0001), 3))


def sparks(r, s=.4, many=420):
    """What comes off."""
    return grains(r, s, lambda u: many * (1 - u) ** 2 + 10, lambda: high(ring(.03, [10 ** r.uniform(3.4, 4.05)], [r.uniform(.004, .02)], [1], r, .0001), 2500) * r.uniform(.03, 1) ** 1.8, lambda u: 1 - u)


@arm('flintsteel', 'one', 2, -16)
def _(r, i):
    """Click."""
    return mix((flint(r, 1760), 0), (cut(r, .03, .08, 1900, 700, .3, 2.2, -6, None), -10))


@arm('flintsteel', 'two', 2, -16)
def _(r, i):
    """Click, a fourth up."""
    return mix((flint(r, 2349.3), 0), (cut(r, .03, .08, 2300, 800, .3, 2.2, -6, None), -10))


@arm('flintsteel', 'tick', 1, -26)
def _(r, i):
    """Now. No more than a fingernail, high, where nothing else in a fight is."""
    return ring(.03, [4698.6, 7040], [.014, .008], [1, .4], r, .0002)


@arm('flintsteel', 'spark', 3, -12)
def _(r, i):
    """SPARK. The two of them drawn down one another, a sheet of fire off the edge. Quick, or the beat after it is lost."""
    s = .012
    return dry(mix((band(white(r, s), 2200, 9500, 1) * np.linspace(.2, 1, n(s)), 4), (flint(r, 2960), 6, s), (sparks(r, .32), 6, s), (ring(.35, [1174.7, 1760, 2349.3, 3520], [.28, .24, .18, .1], [.7, 1, .8, .4], r, .0002, .001), -1, s), (thump(210, 58, .18, .02, 2.4), 3, s), (whoosh(r, .25, 700, decay(.25, .2, .01), .8), -1, s)), -18)


@arm('flintsteel', 'miss', 2, -20)
def _(r, i):
    """Two pieces of metal, dull."""
    return dry(mix((knock(r, 1.2, 1400), 2), (norm(ring(.1, np.array([1, 1.47, 2.09]) * r.uniform(480, 560), .05, [1, .8, .6], r, .0006)), 0)))


@arm('flintsteel', 'swing', 3)
def _(r, i):
    """Short, and a little grit in it."""
    return mix((cut(r, .085, .12, 1900, 640, .3, 2.3, -6, -16), 0), (sparks(r, .1, 60), -14, .07))


@arm('flintsteel', 'heavy')
def _(r, i):
    """Both."""
    return mix((cut(r, .095, .18, 1500, 480, .35, 2., -3, -16), 0), (sparks(r, .16, 160), -8, .07))


@arm('flintsteel', 'hit', 3)
def _(r, i):
    """Stone chipped on somebody."""
    return dry(mix((flint(r, r.uniform(1500, 1900)), 1), (sparks(r, .24, 260), 4, .01), (tick(r, 900, 6), 0)))


@arm('flintsteel', 'hit.heavy')
def _(r, i):
    """Both, and it shows."""
    return dry(mix((flint(r, r.uniform(1300, 1500)), 4), (sparks(r, .3, 420), 4), (thump(210, 70, .15, .02, 2.2), 2)))


@arm('flintsteel', 'draw', 1)
def _(r, i):
    """Click, click, and a small one, a third of a second apart: here is the beat."""
    return dry(mix((flint(r, 1760), 0), (flint(r, 2349.3), 0, .34), (sparks(r, .25, 120), 0, .68), (flint(r, 2960), 0, .68)))


@arm('flintsteel', 'idle')
def _(r, i):
    """Tk. Tk. Always at the beat."""
    return mix((flint(r, 1760), 0), (flint(r, 1760), -3, .34))


# ---------------------------------------------------------------- strings

def string(r, f, s=.4, long=.3, bright=1., stiff=.0006, slack=.0):
    """Gut or sinew let go: every overtone, the high ones gone at once. slack: how much sharper it starts than it ends."""
    h = np.arange(1, int(22 * bright) + 4)
    y = ring(s, f * h * np.sqrt(1 + stiff * h ** 2), long / h ** (.75 / bright), 1 / h ** (.7 / bright), r, .0005)
    if slack:
        x = np.arange(n(s)) / SR
        y = np.interp(x + slack * .02 * (1 - np.exp(-x / .02)), x, y)
    return norm(y)


def shaft(r, s=.3, f=1500, k=.07):
    v = np.exp(-t(s) / k)
    return whoosh(r, s, f * (.4 + v), v * np.minimum(1, t(s) / .008), .4)


@arm('poacher', 'loose', 3, -17)
def _(r, i):
    """Yew, and one good string: low, plain, and the arrow gone."""
    return dry(mix((knock(r, 1.3, 2300), 3), (string(r, r.uniform(84, 90), .35, .25), 3), (norm(ring(.14, [262, 430, 720], [.09, .06, .03], [1, .7, .4], r, .001)), 0), (thump(190, 70, .1, .012), 1), (shaft(r), -4, .004)))


@arm('poacher', 'perfect', 2, -12)
def _(r, i):
    """At the glint: the same, and it sings D and A all the way there."""
    return hall(mix((knock(r, 1.3, 3000), 5), (string(r, 73.4, .5, .4, 1.4), 4), (thump(170, 44, .26, .03, 2.4), 4), (ring(.8, [1174.7, 1760], [.5, .6], [.6, 1], r, .002, .001), -8), (whoosh(r, .45, np.linspace(5200, 1300, n(.45)), decay(.45, .4, .004), .2), -5)), -15, **OUT)


@arm('poacher', 'hit', 3)
def _(r, i):
    """In to the feathers, and quivering."""
    x = t(.22)
    q = np.sin(2 * np.pi * r.uniform(170, 210) * x) * np.abs(np.sin(2 * np.pi * 24 * x)) * np.exp(-x * 16)
    return dry(mix((knock(r, .9, 3400), 6), (tick(r, 700, 7), 5), (q, -3, .008)))


@arm('poacher', 'hit.heavy')
def _(r, i):
    """In, and out of the other side."""
    return dry(mix((knock(r, 1.2, 3000), 8), (tick(r, 520, 9), 6), (thump(210, 70, .15, .018, 2.2), 3), (whoosh(r, .2, np.linspace(2600, 1500, n(.2)), decay(.2, .18, .01), .3), -4, .03)))


@arm('poacher', 'draw', 1)
def _(r, i):
    """Strung, and tried with a thumb."""
    return dry(mix((creak(r, .28, 330, 16, 50), -6), (string(r, 146.8, .5, .4, .8), 0, .3)))


@arm('poacher', 'idle')
def _(r, i):
    """The thumb again."""
    return string(r, 146.8 * r.uniform(.99, 1.01), .3, .22, .6)


@arm('threestring', 'loose', 3, -12)
def _(r, i):
    """Three plucks, D and A and D, so close that they are nearly a chord, and a kick like a mule."""
    y = [(mix((string(r, f, .5, .34, 1.7, slack=.12), 0), (knock(r, 1., 3400), 2)), -k, at) for k, (f, at) in enumerate(((146.8, 0), (220, .032), (293.7, .064)))]
    return dry(mix(*y, (thump(150, 44, .24, .025, 2.6), 5, .02), *[(shaft(r, .25, r.uniform(1300, 2100)), -8, .02 + .012 * k) for k in range(5)]), -17)


@arm('threestring', 'hit', 4, -17)
def _(r, i):
    """One of five."""
    return dry(mix((knock(r, .8, 3000), 5), (tick(r, r.uniform(500, 800), 7), 5), (string(r, r.choice([293.7, 440, 587.3]), .22, .16), -1)))


@arm('threestring', 'draw', 1)
def _(r, i):
    """Tuned, more or less: one, two, three."""
    return dry(mix(*[(string(r, f * r.uniform(.993, 1.007), .7, .5, 1.1), -k, .14 * k) for k, f in enumerate((146.8, 220, 293.7))]), -16)


@arm('threestring', 'idle')
def _(r, i):
    """A sleeve across them."""
    return mix(*[(string(r, f, .35, .25, .7), -2 * k, .035 * k) for k, f in enumerate(r.permutation([146.8, 220, 293.7]))])


@arm('kitestring', 'loose', 6, -21)
def _(r, i):
    """A dart off a wire: a spit of blue. Ten a second, so there is next to nothing of it."""
    s = .07
    return mix((knock(r, .5, 6000), 2), (spark(r, s, lambda u: 500 * (1 - u) + 20, 2400), 3), (np.sin(2 * np.pi * np.cumsum(np.linspace(3400, 1200, n(s)) * r.uniform(.93, 1.07)) / SR) * decay(s, .05, .001), -10))


@arm('kitestring', 'hit', 4, -20)
def _(r, i):
    """Snap."""
    return mix((knock(r, .5, 5200), 5), (spark(r, .05, lambda u: 400 * (1 - u) + 20, 2000), 2), (tick(r, 1500, 3), 0))


@arm('kitestring', 'sew', 3, -14)
def _(r, i):
    """In at one, out at the next, and pulled tight."""
    s = .42
    y = []
    for k in range(4):
        y += [(knock(r, .9, 5600), 5 - k, .07 * k), (spark(r, .09, lambda u: 600 * (1 - u) + 40, 1700), 5 - k, .07 * k)]
    return dry(mix(*y, (buzz(r, s, 147) * fit(env((0, 0), (.02, 1), (.28, .8), (s, 0)), s), -4), (np.sin(2 * np.pi * np.cumsum(np.linspace(900, 3600, n(.3))) / SR) * np.linspace(0, 1, n(.3)) ** 2, -17), (thump(260, 80, .12, .015, 2.2), 1)), -17)


@arm('kitestring', 'draw', 1)
def _(r, i):
    """Weather coming."""
    s = .6
    u = np.linspace(0, 1, n(s))
    return mix((buzz(r, s, 110 + 60 * u) * u ** 1.5, -5), (spark(r, s, lambda v: 20 + 260 * v ** 2, 2600), 2))


@arm('kitestring', 'idle')
def _(r, i):
    """Tick, in dry air; paper."""
    return mix((spark(r, .3, 14, 2600), 0), (band(white(r, .3), 900, 3600, 1) * np.hanning(n(.3)) * wander(r, .3, 40) ** 2, -14))


# ---------------------------------------------------------------- The Long Wait: a winch

def ratchet(r, s, a, b, f0, f1):
    """Pawl after pawl. a, b: how many a second, first and last."""
    y, at = [], 0.
    while at < s:
        u = at / s
        f = f0 + (f1 - f0) * u
        y.append((mix((knock(r, .9, 2600 + 900 * u), 2), (norm(ring(.07, np.array([1, 1.53, 2.4, 3.6]) * f, [.04, .03, .02, .01], [1, .8, .5, .3], r, .0003, .002)), 0)), -4 + 4 * u, at))
        at += 1 / (a + (b - a) * u) * r.uniform(.94, 1.06)
    return mix(*y)


@arm('longwait', 'wind', 1, -21)
def _(r, i):
    """Two and a half seconds of somebody making up his mind: teeth, slower as it fights back, and the rope going up under them."""
    s = 2.35
    u = np.linspace(0, 1, n(s))
    return dry(mix((ratchet(r, s, 15, 6.5, 620, 940), 0), (creak(r, s, 180, 30, 95, .12) * (.2 + u), -4), (np.sin(2 * np.pi * np.cumsum(55 + 40 * u ** 1.5) / SR) * u ** 2, -11)))


@arm('longwait', 'ready', 1, -16)
def _(r, i):
    """It locks, and the whole of it hums."""
    s = .9
    return dry(mix((knock(r, 1.8, 1700), 5), (norm(ring(.2, np.array([1, 1.53, 2.4]) * 410, .14, [1, .8, .5], r, .0005, .002)), 2), (sum(np.sin(2 * np.pi * f * t(s)) * a for f, a in ((146.8, 1), (293.7, .5), (440.2, .3))) * decay(s, .8, .01) * (.8 + .2 * np.sin(2 * np.pi * 6 * t(s))), -10)))


@arm('longwait', 'loose', 2, -8.5)
def _(r, i):
    """Everything it was holding. A beam lets go, a rope as thick as a wrist cracks straight, and the air is torn from here to there."""
    return hall(mix((knock(r, 3, 1700), 12), (knock(r, 1.2, 4800), 7, .008), (struck(thump(150, 30, .7, .04, 3.), 4, .09), 8), (string(r, 55, .8, .6, 1.6, slack=.3), 4), (norm(ring(.3, [190, 312, 540, 900], [.2, .14, .08, .05], [1, .8, .6, .3], r, .001)), 2), (whoosh(r, .9, np.linspace(3600, 500, n(.9)), decay(.9, .8, .006), .3), 0, .01), (ratchet(r, .3, 40, 14, 700, 500), -8, .12)), -13, **OUT)


@arm('longwait', 'hit', 2, -11)
def _(r, i):
    """A fence post, arriving."""
    return dry(mix((knock(r, 2.2, 2200), 11), (thump(165, 44, .3, .024, 2.6), 6), (crunch(r, .14, 700, 4000, 260, 4), 4), (whoosh(r, .3, np.linspace(1800, 700, n(.3)), decay(.3, .28, .01), .4), 0, .03)), -17)


@arm('longwait', 'draw', 1)
def _(r, i):
    """Three teeth and a stock against a shoulder."""
    return dry(mix((ratchet(r, .3, 12, 9, 620, 700), 0), (thump(130, 60, .14, .02, 1.8), 2, .36), (tick(r, 900, 8), 2, .36)))


@arm('longwait', 'idle')
def _(r, i):
    """One tooth."""
    return ratchet(r, .05, 10, 10, 640, 640)


# ---------------------------------------------------------------- The Crook: warm wood, humming

def hum(r, s, notes, e, warm=700):
    """A grown stick with a tune in it: round low tones, a little breath, no edges."""
    y = np.zeros(n(s))
    for f, a in notes:
        w = f * (1 + .004 * np.sin(2 * np.pi * 4.6 * t(s) + r.uniform(0, 6)))
        ph = 2 * np.pi * np.cumsum(np.broadcast_to(w, n(s))) / SR
        y += a * (np.sin(ph) + .35 * np.sin(2 * ph + 1) + .12 * np.sin(3 * ph))
    return (y + .12 * low(white(r, s), warm)) * e


def tock(r, f, s=.4, long=.3):
    return norm(ring(s, np.array([1, 3.93, 9.2]) * f, [long, long * .35, long * .12], [1, .35, .1], r, .0018))


@arm('crook', 'bolt', 4, -18)
def _(r, i):
    """A soft knock on a hollow log and a warm thing leaving it."""
    f = (220, 247, 293.7, 196)[i]
    s = .4
    return dry(mix((tock(r, f), 2), (tock(r, f * 1.5, .3, .2), -7, .012), (hum(r, s, ((f, 1), (f * 1.5, .5)), off(s, .03, 1.4)), -6), (whoosh(r, .25, 520, hump(.25, .6, 1.5), .5), -4)), -17)


@arm('crook', 'fetch', 2, -16)
def _(r, i):
    """Come along: the hum bends up, and it has them."""
    s = .55
    u = np.linspace(0, 1, n(s))
    e = fit(env((0, 0), (.08, 1), (.45, .8), (s, 0)), s)
    return dry(mix((hum(r, s, ((146.8 * 2 ** (u * .58), 1), (220 * 2 ** (u * .58), .6)), e), 0), (whoosh(r, s, 300 + 700 * u, u * (1 - u) * 4, .5), -3), (tock(r, 293.7), 3, .42), (knock(r, 1.5, 1500), 0, .42)), -16)


@arm('crook', 'hit', 3)
def _(r, i):
    """Tock."""
    return dry(mix((tock(r, (293.7, 330, 262)[i], .3, .2), 3), (knock(r, 1.8, 1000), 0), (hum(r, .45, (((293.7, 330, 262)[i] / 2, 1), ((293.7, 330, 262)[i] * .75, .6)), off(.45, .05, 1.2)), -2, .01), (thump(170, 80, .1, .016, 1.7), 0)))


@arm('crook', 'hit.heavy')
def _(r, i):
    """Two of them, a fifth."""
    return dry(mix((tock(r, 146.8, .5, .35), 4), (tock(r, 220, .4, .3), 1, .01), (knock(r, 2.2, 1200), 4), (thump(140, 52, .22, .024, 2.), 3)), -17)


@arm('crook', 'draw', 1)
def _(r, i):
    """Its end on the ground, and it wakes."""
    s = .9
    return dry(mix((tock(r, 220), 2), (hum(r, s, ((146.8, 1), (220, .7), (293.7, .4)), np.hanning(n(s)) ** 1.2), -3, .06)), -16)


@arm('crook', 'idle', 2, -35)
def _(r, i):
    """To itself."""
    s = 1.1
    f = (146.8, 164.8)[i]
    return hum(r, s, ((f, 1), (f * 1.5, .4)), np.hanning(n(s)) ** 1.4)


# ---------------------------------------------------------------- Chandelier: glass and candle

def glass(r, f, s=.4, long=.3):
    """A drop of cut glass, touched by another: a tink, dry, soon over."""
    return norm(ring(s, np.array([1, 2.32, 4.25, 6.63]) * f, np.array([1, .6, .35, .2]) * long, [1, .5, .28, .14], r, .00012, .0012))


SEVEN = [D5, 659.3, 698.5, 880, 987.8, 1046.5, D6]


def lit(k):
    @arm('chandelier', 'light.%d' % k, 1, -20 + .5 * k)
    def _(r, i):
        """One more, and one step up."""
        return dry(mix((glass(r, SEVEN[k] * 2), 0), (whoosh(r, .22, np.linspace(260, 620, n(.22)), hump(.22, .5, 1.4), .8), -1), (wax(r, .2, 40), -8, .04)), -17)


for k_ in range(7):
    lit(k_)


@arm('chandelier', 'all', 2, -12)
def _(r, i):
    """All seven leave, top to bottom, quicker than they came, and take their fire with them."""
    s = .7
    y = [(glass(r, f * 2), -1.0 * k, .045 * k) for k, f in enumerate(reversed(SEVEN))]
    return hall(mix(*y, (fwoom(r, s, 180, 760, off(s, .08)), 4), (thump(170, 60, .2, .025, 2.2), 1)), -15, **OUT)


@arm('chandelier', 'hit', 4, -17)
def _(r, i):
    """A crystal broken on somebody, and hot wax."""
    return dry(mix((knock(r, .6, 5600), 5), (glass(r, r.choice([1174.7, 1396.9, 1760, 2093]) * r.uniform(.99, 1.01), .2, .12), 1), (ice(r, .16, lambda u: 90 * (1 - u) + 5, 3500, 9000), -4), (wax(r, .2, 90), 0), (thump(170, 90, .08, .014, 1.7), 0)))


@arm('chandelier', 'draw', 1)
def _(r, i):
    """Lifted, and every drop of it swings."""
    return dry(grains(r, .8, lambda u: 26 * (1 - u) + 3, lambda: glass(r, r.choice([1174.7, 1396.9, 1760, 2093, 2349.3]), .3, .2) * r.uniform(.1, 1)), -15)


@arm('chandelier', 'idle')
def _(r, i):
    """Two drops touch."""
    return mix((glass(r, r.choice([1760, 2093]), .3, .2), 0), (glass(r, 2349.3, .3, .2), -4, r.uniform(.06, .18)))


# ---------------------------------------------------------------- Dowser: water

@arm('dowser', 'beam', 1, -21, loop=True)
def _(r, i):
    """One thin stream under pressure, singing in the stick it comes out of. Goes round while it is held."""
    def make(s):
        b = grains(r, s, 240, lambda: bubble(r, 10 ** r.uniform(2.7, 3.5), r.uniform(.006, .03), .3) * r.uniform(.05, 1) ** 2)
        sing = whoosh(r, s, 587.3 * (1 + .012 * wander(r, s, 5, -1, 1)), .6 + .4 * wander(r, s, 7), .012) + .6 * whoosh(r, s, 880 * (1 + .012 * wander(r, s, 5, -1, 1)), .5 + .5 * wander(r, s, 6), .012)
        return rms(b) * .8 + .8 * rms(band(tilt(r, s, -2), 700, 6500, 1) * (.75 + .25 * wander(r, s, 18))) + .7 * rms(sing)
    return round_(make, 3., .6)


@arm('dowser', 'swing', 2)
def _(r, i):
    """It finds it: a gulp, and a stream."""
    return mix((bubble(r, 260, .12, .8), 2), (whoosh(r, .3, np.linspace(500, 2400, n(.3)), off(.3, .1, 1), .5), 0, .03), (grains(r, .25, 90, lambda: bubble(r, 10 ** r.uniform(2.7, 3.4), .02) * r.uniform(.1, 1)), 0, .04))


@arm('dowser', 'hit', 5, -21)
def _(r, i):
    """Drops, on whoever it is."""
    return mix((band(white(r, .03), 1200, 7000, 1) * decay(.03, .018, .0005), 1), *[(bubble(r, r.uniform(600, 2200), r.uniform(.02, .05), .5), -4, r.uniform(0, .06)) for _ in range(3)])


@arm('dowser', 'hit.heavy', 2)
def _(r, i):
    """A bucket."""
    return dry(mix((splashing(r, .5, 1.4), 3), (thump(170, 70, .14, .02, 2.), 3), (band(white(r, .08), 700, 5000, 1) * decay(.08, .05, .0006), 4)))


@arm('dowser', 'draw', 1)
def _(r, i):
    """It dips, and there are three drops."""
    return hall(mix((hum(r, .4, ((196, 1),), np.hanning(n(.4))), -9), *[(bubble(r, f, .06, .5), -2 * k, .16 + .15 * k) for k, f in enumerate((880, 1174.7, 1046.5))]), -10, **NEAR)


@arm('dowser', 'idle')
def _(r, i):
    """Drip."""
    return hall(bubble(r, r.uniform(850, 1250), .05, .5), -8, sec=.9, bright=5000, dark=400, seed=17)


# ---------------------------------------------------------------- The Snuffer: in, and the clap

@arm('snuffer', 'breath', 2, -17)
def _(r, i):
    """In. Every small flame in the place leans over, and then there is no sound at all."""
    s = .30
    u = np.linspace(0, 1, n(s))
    e = u ** 1.8
    e[-n(.012):] *= np.linspace(1, 0, n(.012))
    return mix((whoosh(r, s, 260 + 1500 * u ** 2, e, .6), 0), (low(tilt(r, s, -5), 300) * e, 4), (flame(r, s, .8, 20, 6) * (1 - u) ** 1.2, -6))


@arm('snuffer', 'clap', 3, -9)
def _(r, i):
    """Out. Two hands the size of doors."""
    return hall(mix((knock(r, 2.2, 1900), 13), (knock(r, 1.6, 3300), 9, .007), (band(white(r, .1), 350, 3200, 1) * decay(.1, .05, .0004), 10), (struck(thump(190, 36, .5, .03, 3.), 4, .08), 6), (whoosh(r, .7, np.linspace(900, 140, n(.7)), decay(.7, .6, .01), 1., .6), 0, .02)), -12, sec=1.8, bright=3600, dark=180, early=.03, seed=21)


def suck(r, s):
    """Air going the wrong way: it grows, and is cut off."""
    u = np.linspace(0, 1, n(s))
    e = u ** 2.2
    e[-n(.008):] *= np.linspace(1, 0, n(.008))
    return whoosh(r, s, 350 + 1700 * u ** 2, e, .6)


def lid(r, f, s=.14):
    """Thick brass, put down on something: it knocks, and has no time to ring."""
    return norm(ring(s, f * np.array([1, 1.9, 2.74, 4.1, 5.1]), [.08, .06, .05, .03, .02], [1, .7, .6, .4, .2], r, .0006, .003))


@arm('snuffer', 'hit', 2)
def _(r, i):
    """The dark, arriving: a cushion with a brass edge, and a breath taken back out of whoever it was."""
    return dry(mix((knock(r, 1.6, 1900), 4), (lid(r, r.uniform(520, 580)), -5), (thump(170, 60, .12, .02, 2.2), 2), (band(white(r, .06), 250, 1500, 1) * decay(.06, .04, .001), 4), (suck(r, .2), 5, .05)))


@arm('snuffer', 'hit.heavy')
def _(r, i):
    """More of it."""
    return dry(mix((knock(r, 2., 1600), 8), (lid(r, r.uniform(360, 400), .2), -4), (thump(150, 44, .24, .028, 2.6), 5), (band(white(r, .12), 200, 1300, 1) * decay(.12, .09, .001), 5), (suck(r, .34), 6, .09)), -17)


@arm('snuffer', 'draw', 1)
def _(r, i):
    """The lid lifted; what was under it catches."""
    return dry(mix((lid(r, 760), -3), (fwoom(r, .3, 200, 520, np.hanning(n(.3))), 0, .1)), -16)


@arm('snuffer', 'idle')
def _(r, i):
    """A lid, settling."""
    return mix((lid(r, r.uniform(760, 840)), 0), (lid(r, r.uniform(760, 840)), -5, .07))
