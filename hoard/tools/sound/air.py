"""Air. For each region a bed that has no seam and nothing in it one could count, and `life.<region>`: single small things (a rook, a frog, a stone falling) which the game
puts somewhere round us now and then, so that no two minutes are the same. And the three things that make a noise where they stand: fire, river, fall."""
import numpy as np
from synth import *
from voice import say, hiss
from book import sound
from blows import knock, crunch
from ground import bubble, flame, creak, splashing

L = 22.


def round_(make, sec, over=4.):
    """Made longer than it need be and its end laid over its beginning: the join is a place where one gust gives way to another."""
    x = make(sec + over)
    m, k = n(sec), n(over)
    a = np.sin(np.linspace(0, np.pi / 2, k))
    a = a[:, None] if x.ndim == 2 else a
    y = x[:m].copy()
    y[:k] = y[:k] * a + x[m:m + k] * np.sqrt(1 - a ** 2)
    return y


def two(f, r, s):
    """Two ears that hear the same weather and not the same noise."""
    return np.stack([f(r, s), f(r, s)], 1)


def gusts(r, s, rate=.22, depth=.75, over=4.):
    """Goes round in a ring as long as the loop will be, so the join falls in the middle of one and the same gust."""
    turn = s - over
    x = t(s) / turn * 2 * np.pi
    g = sum(np.sin(k * x + r.uniform(0, 7)) * r.uniform(.5, 1) / (1 + (k / (rate * turn)) ** 2) ** .5 for k in range(1, int(rate * turn * 3.5) + 2))
    g = (g - g.min()) / (g.max() - g.min() + 1e-9)
    return (1 - depth) + depth * g


def wind(r, s, g, lo=90, hi=900, whistle=()):
    """Wind has no sound but what it goes round. lo..hi: the size of what is in its way. whistle: (pitch, how much) of anything thin."""
    def ear(r_, s_):
        b = sweep(tilt(r_, s_, -4), lo + (hi - lo) * g ** 1.6, .6, 'low') * g ** 1.3
        b = high(b, 85, 2)
        return b + .25 * band(tilt(r_, s_, -3), 900, 4000, 1) * g ** 3
    y = two(ear, r, s)
    for f, a in whistle:
        w = whoosh(r, s, f * (.85 + .4 * g), g ** 4, .06)
        y += pan(w * a, r.uniform(-.6, .6))
    return y


def leaves(r, s, g, f0=1800, f1=9000, much=1.):
    def ear(r_, s_):
        return band(r_.standard_normal(n(s_)), f0, f1, 1) * (g ** 2.2) * (.55 + .45 * wander(r_, s_, 14)) * much
    return two(ear, r, s)


def crickets(r, s, f=4300, many=3):
    y = np.zeros((n(s), 2))
    for _ in range(many):
        g, rate = f * r.uniform(.9, 1.15), r.uniform(2.1, 3.1)
        x = t(s)
        ch = (np.sin(2 * np.pi * 28 * x) > 0) * (((x * rate + r.uniform()) % 1) < .42)
        ch = np.convolve(ch.astype(float), np.hanning(90) / 45, 'same')
        y += pan(np.sin(2 * np.pi * g * x) * ch * wander(r, s, .3, .2, 1), r.uniform(-.8, .8)) * r.uniform(.4, 1)
    return y


def lapping(r, s, rate=.7, lo=300, hi=1500, froth=-4.):
    def one():
        d = r.uniform(.4, 1.1)
        u = np.linspace(0, 1, n(d))
        return mix((band(white(r, d), lo, hi, 1) * np.sin(np.pi * u ** .8) ** 2, froth), (grains(r, d, 24, lambda: bubble(r, r.uniform(350, 1200), .04) * r.uniform(.1, .8)) * np.sin(np.pi * u), -3)) * r.uniform(.3, 1)
    return np.stack([grains(r, s, rate, one), grains(r, s, rate, one)], 1)


def bed(name, level, sec=L):
    def put(f):
        sound('air.' + name, 1, level, 'two', 'ambient', loop=True, stream=True, note=f.__doc__)(lambda r, i: round_(lambda s: f(r, s), sec))
        return f
    return put


def rms(x):
    return x / (np.sqrt((x ** 2).mean()) + 1e-12)


@bed('vale', -37)
def _(r, s):
    """An evening breeze over long grass, and three crickets who think it is later than it is."""
    g = gusts(r, s, .18)
    return rms(wind(r, s, g, 80, 520)) + .3 * rms(leaves(r, s, g, 2600, 9000)) + .06 * rms(crickets(r, s))


@bed('town', -37)
def _(r, s):
    """Ten thousand candles; a street two streets away; the inn with its door shut."""
    from folk import chatter
    g = gusts(r, s, .15, .5)
    y = np.zeros(n(s))
    for _ in range(26):
        f = r.uniform(95, 230)
        c = chatter(r, r.integers(3, 8), f, .13, size=1.05 if f < 160 else .88, rough=.1, sub=0., breath=.2, press=.65, flutter=.05, push=1., bright=0, tear=0.)
        i = r.integers(0, max(1, n(s) - len(c)))
        y[i:i + len(c)] += c[:n(s) - i] * r.uniform(.2, 1)
    talk = hall(pan(low(band(y, 180, 1500), 900, 2), 0), 2, sec=1.4, bright=1500, seed=4)[:n(s)]
    fl = np.stack([band(white(r, s), 250, 1600, 1) * wander(r, s, 11) ** 2 for _ in (0, 1)], 1)
    return .7 * rms(wind(r, s, g, 70, 360)) + .55 * rms(talk) + .35 * rms(fl)


@bed('wood', -35)
def _(r, s):
    """Dry leaves, all of them, still on the tree and still letting go: each gust begins on one side and is over us before it is gone."""
    g = gusts(r, s, .2, .85)
    late = np.roll(g, n(.7))
    l = leaves(r, s, g, 1500, 8500)
    l[:, 1] = leaves(r, s, late, 1500, 8500)[:, 1]
    fall = np.stack([grains(r, s, 7, lambda: high(white(r, .006), r.uniform(1800, 5000), 1) * decay(.006, .005, .0001) * r.uniform(.05, 1) ** 2) for _ in (0, 1)], 1)
    return .8 * rms(wind(r, s, g, 70, 480)) + .75 * rms(l) + .25 * rms(fall)


@bed('marsh', -38)
def _(r, s):
    """Nearly nothing: reeds touching, water finding its level, something ticking in the sedge. The quiet is the point."""
    g = gusts(r, s, .12, .8)
    reeds = np.stack([grains(r, s, lambda u: 4 + 55 * g[min(len(g) - 1, int(u * len(g)))] ** 3, lambda: ring(.02, [r.uniform(900, 2400), r.uniform(2500, 5200)], [.012, .006], [1, .6], r, .0003) * r.uniform(.03, 1) ** 1.6) for _ in (0, 1)], 1)
    return rms(wind(r, s, g, 55, 260)) + .35 * rms(leaves(r, s, g, 3200, 9500)) + .3 * rms(reeds) + .3 * rms(lapping(r, s, .35)) + .07 * rms(crickets(r, s, 5600, 2))


@bed('mountain', -32)
def _(r, s):
    """Wind in a pass. It has come a long way and it finds every edge."""
    g = gusts(r, s, .17, .9)
    snow = np.stack([band(white(r, s), 4000, 12000, 1) * g ** 4 * wander(r, s, 22) for _ in (0, 1)], 1)
    return rms(wind(r, s, g, 90, 900, ((520, .5), (780, .35), (1240, .16)))) + .18 * rms(snow)


@bed('coast', -32, 30.)
def _(r, s):
    """Four waves of a slow sea against black rock: the thud, the long white hush, and shingle dragged back down after it."""
    m = n(s)
    y = np.zeros((m, 2))
    at = -2.
    while at < s:
        d = r.uniform(6.2, 8.4)
        x = t(d + 2)
        rise, p = r.uniform(1.6, 2.2), r.uniform(-.5, .5)
        e = np.where(x < rise, (x / rise) ** 3, np.exp(-(x - rise) / 1.5))
        hush = np.stack([sweep(white(r, d + 2), 400 + 5200 * e ** .7, .6, 'low') * e for _ in (0, 1)], 1)
        thud = np.concatenate([np.zeros(n(rise - .15)), low(tilt(r, 1.6, -5), 170) * decay(1.6, 1.3, .12)])
        back = np.where((x > rise + .8) & (x < rise + 4.2), np.sin(np.pi * np.clip((x - rise - .8) / 3.4, 0, 1)) ** 1.5, 0)
        drag = grains(r, d + 2, 420, lambda: ring(.01, [r.uniform(1300, 3000), r.uniform(3200, 7000)], [.005, .003], [1, .7], r, .0001) * r.uniform(.05, 1) ** 1.6) * back
        w = mix((rms(hush) , 0), (pan(rms(thud), p), 1), (pan(rms(drag), p * .6), -9)) * r.uniform(.7, 1)
        i = n(at) if at > 0 else 0
        w = w[n(-at):] if at < 0 else w
        w = w[:m - i]
        y[i:i + len(w)] += w
        at += d
    g = gusts(r, s, .18, .6)
    # and all the other waves, along the rest of the shore
    far = np.stack([band(tilt(r, s, -3), 130, 2600, 1) * (.6 + .4 * wander(r, s, .5)) for _ in (0, 1)], 1)
    return rms(y) + .4 * rms(far) + .35 * rms(wind(r, s, g, 80, 600))


@bed('cave', -40)
def _(r, s):
    """A room breathing: 40 Hz and up of nothing at all."""
    def ear(r_, s_):
        return low(tilt(r_, s_, -6), 190) + .25 * band(tilt(r_, s_, -3), 180, 700, 1) * wander(r_, s_, .4)
    x = two(ear, r, s)
    for f in (61, 97, 143, 214):
        x += pan(whoosh(r, s, np.full(n(s), f), wander(r, s, .3), .05), r.uniform(-.7, .7)) * .5
    return rms(x)


@bed('cathedral', -37)
def _(r, s):
    """Black water in a stone ship: small laps with four seconds of echo on them, and an air the pipes of the organ still take."""
    w = hall(lapping(r, s, .5, 250, 900, -13.), 6, sec=4.6, bright=3000, dark=240, early=.05, seed=17)[:n(s)]
    o = np.zeros((n(s), 2))
    for f, p in ((73.4, -.3), (110, .3), (155.6, 0), (220, -.5)):
        o += pan(sum(np.sin(2 * np.pi * f * k * t(s) + k + 1.5 * wander(r, s, .6)) / k ** 1.6 for k in (1, 2, 3)) * wander(r, s, .2) ** 2, p)
    return rms(w) + .5 * rms(two(lambda a, b: low(tilt(a, b, -5), 320), r, s)) + .4 * rms(o)


# ---------------------------------------------------------------- things that stand where they are

def spot(name, level, sec, **k):
    def put(f):
        sound(name, 1, level, 'world', 'ambient', loop=True, note=f.__doc__)(lambda r, i: round_(lambda s: f(r, s), sec, 1.5))
        return f
    return put


@spot('fire', -26, 9.)
def _(r, s):
    """A hearth: breath, tongues, and oak spitting."""
    return high(flame(r, s, 1.3, 9, 13), 90, 1)  # by itself the breath of it lies under everything else in the room and hides it


@spot('river', -27, 8.)
def _(r, s):
    """Water over stones is bubbles, thousands, most of them between 400 and 2500."""
    b = grains(r, s, 420, lambda: bubble(r, 10 ** r.uniform(2.55, 3.45), r.uniform(.008, .045), .25) * r.uniform(.05, 1) ** 2)
    return rms(b) + .4 * rms(band(tilt(r, s, -3), 250, 5000, 1) * (.7 + .3 * wander(r, s, 5))) + .3 * rms(low(tilt(r, s, -5), 220) * wander(r, s, 3))


@spot('fall', -23, 9.)
def _(r, s):
    """The same dropped forty feet: no bubbles to be told apart, only weight."""
    return rms(band(tilt(r, s, -2.5), 120, 9000, 1) * (.8 + .2 * wander(r, s, 6))) + .8 * rms(low(tilt(r, s, -5), 150) * (.6 + .4 * wander(r, s, 4))) + .25 * rms(grains(r, s, 200, lambda: bubble(r, 10 ** r.uniform(2.4, 3.1), .03) * r.uniform(.1, 1) ** 2))


@sound('wind', 1, -17, 'near', 'ambient', loop=True)
def _(r, i):
    """The air going past two ears at a gallop's three times the pace: a low roar that is not quite the same on either side, a flutter of collar, a thin edge over the top.
    The game turns it up and pitches it by how fast we go."""
    def make(s):
        g = gusts(r, s, .5, .45)
        ears = []
        for _ in (0, 1):
            own = gusts(r, s, 1.3, .5)
            y = 1.0 * rms(low(tilt(r, s, -5), 260) * g) + .8 * rms(band(tilt(r, s, -3), 180, 1500, 1) * g * own) + .22 * rms(band(white(r, s), 1500, 7000, 1) * (g * own) ** 2)
            ears.append(y + .3 * rms(band(white(r, s), 160, 900, 1) * wander(r, s, 27) ** 3 * own))
        x = np.stack(ears, 1)
        both = x.mean(1, keepdims=True)
        return x * .75 + both * .4
    return round_(make, 8.)


# ---------------------------------------------------------------- lives

FAR = dict(sec=1.8, bright=2600, dark=300, early=.05, seed=8)


def life(name, level=-30, far=-7, dull=4500):
    """name: life.<region>.<who>. Each is heard from thirty paces, over whatever is between."""
    def put(fs):
        makers = fs() if callable(fs) and fs.__code__.co_argcount == 0 else [fs]
        sound('life.' + name, len(makers), level, 'world', 'ambient', note=fs.__doc__)(lambda r, i: hall(low(makers[i](r), dull, 1), far, **FAR))
        return fs
    return put


def caw(r, f=520):
    s = r.uniform(.26, .4)
    return say(r, s, [(0, f * .85), (.25, f * 1.08), (1, f * .8)], [(0, 'a'), (.4, 'A'), (1, 'r')], [(0, 0), (.1, 1), (.75, .8), (1, 0)], size=.52, rough=.85, sub=.5, breath=.35, press=.5, flutter=.35, push=2.6, tear=.4)


def rooks(r, many=3, f=520):
    f *= r.uniform(.88, 1.12)
    y, at = [], 0.
    for _ in range(many):
        y.append((caw(r, f * r.uniform(.95, 1.05)), r.uniform(-3, 0), at))
        at += r.uniform(.42, .7)
    return mix(*y)


def flute_(r, notes):
    """A bird that means it: pure notes with a slide into each."""
    y, at = [], 0.
    for f, d, gap in notes:
        u = np.linspace(0, 1, n(d))
        g = f * (1 + .05 * np.exp(-u * 9) - .015 * u) * (1 + .006 * np.sin(2 * np.pi * 24 * u * d))
        ph = 2 * np.pi * np.cumsum(g) / SR
        y.append(((np.sin(ph) + .08 * np.sin(2 * ph)) * np.sin(np.pi * u ** .7) ** .8, 0, at))
        at += d + gap
    return mix(*y)


def blackbird(r):
    """Evening is his hour, so he has had eleven years of practice: five or six round low notes and a scribble he throws away."""
    sc = [1568, 1760, 1976, 2093, 2349, 2637]
    y = flute_(r, [(r.choice(sc), r.uniform(.09, .26), r.uniform(.02, .07)) for _ in range(r.integers(4, 7))])
    z = flute_(r, [(r.uniform(4200, 7000), r.uniform(.02, .05), r.uniform(.005, .02)) for _ in range(r.integers(5, 10))])
    return mix((y, 0), (z, -11, len(y) / SR + .04))


@life('vale', -31)
def _():
    """Rooks going home and never getting there; a blackbird; a pigeon; a lamb who has lost sight of somebody."""
    dove = lambda r: mix(*[(say(r, d, [(0, f * .95), (.4, f * 1.05), (1, f)], [(0, 'u'), (1, 'u')], [(0, 0), (.3, 1), (1, 0)], size=.7, breath=.25, press=.85, push=1.), g, at) for f, d, g, at in ((410, .2, -3, 0), (430, .42, 0, .26), (420, .36, -1, .74), (400, .17, -4, 1.2), (400, .17, -4, 1.45))])
    lamb = lambda r: mix(*[(say(r, d, [(0, f * .97), (.2, f), (1, f * .86)], [(0, 'e'), (.3, 'a'), (1, 'e')], [(0, 0), (.1, 1), (.7, .7), (1, 0)], size=.62, rough=.12, breath=.2, flutter=2.2, push=1.3), g, at) for d, f, g, at in ((.55, 430, 0, 0), (.42, 415, -3, 1.1))])
    return [rooks, lambda r: rooks(r, 5, 480), lambda r: mix((rooks(r, 4, 540), 0), (rooks(r, 4, 470), -5, .5)), blackbird, blackbird, blackbird, dove, lamb]


@life('town', -33, -6, 3500)
def _():
    """Somebody's hammer; a dog who has thought of something; a shutter; a laugh; a pail."""
    from folk import chatter
    ham = lambda r: mix(*[(ring(.5, np.array([1, 2.4, 3.1, 4.6]) * 1300, [.35, .22, .14, .08], [.8, 1, .5, .4], r, .0003), -7 * (k % 2), .52 * (k // 2) + .15 * (k % 2)) for k in range(8)])
    dog = lambda r: mix(*[(say(r, .16, [(0, 260), (.3, 430), (1, 220)], [(0, 'O'), (.4, 'a'), (1, 'O')], [(0, 0), (.12, 1), (1, 0)], size=.95, rough=.5, sub=.2, breath=.2, push=2.4, tear=.2), 0, at) for at in (0, .3, .95)])
    shut = lambda r: mix((creak(r, .5, 420, 20, 45), -2), (knock(r, 2.4, 900), 6, .6), (thump(130, 70, .15), 0, .6))
    laugh = lambda r: mix(*[(say(r, .11, [(0, 210 * .95 ** k), (1, 180 * .95 ** k)], [(0, 'a'), (1, 'A')], [(0, 0), (.2, 1), (1, 0)], breath=.3, push=1.2), -k, .17 * k) for k in range(6)])
    pail = lambda r: mix((ring(.4, [620, 1010, 1730], [.25, .18, .1], [1, .7, .4], r, .0006), 0), (splashing(r, .5, 1.4), 0, .5))
    talk = lambda r: chatter(r, 7, 130, .14, size=1.05, rough=.08, sub=0., breath=.2, press=.65, flutter=.05, push=1., bright=0, tear=0.)
    return [ham, dog, shut, laugh, pail, talk]


@life('wood', -32)
def _():
    """An old bough complaining; an acorn; a jay; a woodpecker on something hollow; an owl who is early, or late; a twig, which is nothing, probably."""
    groan = lambda r: mix((creak(r, 1.5, r.uniform(150, 210), 9, 24, .5), 0), (creak(r, 1.2, 330, 7, 15, .5), -6, .3))
    acorn = lambda r: mix((ring(.07, [900, 1700, 2900], [.04, .02, .01], [1, .6, .3], r, .0004), 0), (crunch(r, .1, 1500, 6000, 200, 3), -4, .28), (ring(.07, [760, 1500], [.03, .02], [1, .5], r, .0005), -8, .27))
    jay = lambda r: mix(*[(say(r, .3, [(0, 900), (.2, 1080), (1, 850)], [(0, 'A'), (1, 'e')], [(0, 0), (.05, 1), (.9, .8), (1, 0)], size=.42, rough=.95, sub=.4, breath=.5, flutter=.6, push=3., tear=.6), 0, at) for at in (0, .42)])
    peck = lambda r: mix(*[(ring(.06, np.array([1, 1.9, 3.1]) * 720, [.035, .02, .01], [1, .6, .3], r, .0004), -abs(k - 6) * .8, .052 * k) for k in range(16)])
    hoot = lambda f, d: (lambda r: say(r, d, [(0, f * .94), (.3, f), (1, f * .96)], [(0, 'u'), (1, 'u')], [(0, 0), (.25, 1), (.8, .8), (1, 0)], size=.9, breath=.12, press=.88, push=1., flutter=.0))
    owl = lambda r: mix((hoot(390, .55)(r), 0), (hoot(380, .13)(r), -5, 1.6), (hoot(395, .9)(r) * (1 - .35 * wander(r, .9, 11)), 0, 1.85))
    twig = lambda r: mix((knock(r, 1.4, 2400), 0), (ring(.05, [1300, 2700], [.02, .01], [1, .6], r, .0002), 0))
    return [groan, groan, acorn, jay, peck, owl, twig]


def bird(r):
    from wyrms import chirrup
    return chirrup(r, r.uniform(2600, 4800))


@life('spring', -31)
def _():
    """Afterwards: everybody who had been waiting to sing."""
    choir = lambda r: mix(*[(bird(r), r.uniform(-10, 0), r.uniform(0, 1.6)) for _ in range(6)])
    cuckoo = lambda r: mix(*[(flute_(r, [(784, .2, .12), (622, .32, 0)]), -k, 1.25 * k) for k in range(2)])
    return [blackbird, choir, choir, cuckoo, bird, blackbird]


@life('marsh', -33)
def _():
    """A frog, and another disagreeing; a bittern blowing across a bottle; a curlew going over; one bubble, from something large."""
    def frog(r, f=95, k=5):
        return mix(*[(say(r, .09, [(0, f), (1, f * 1.25)], [(0, 'O'), (1, 'a')], [(0, 0), (.2, 1), (1, 0)], size=.5, rough=.35, press=.35, push=2.), -abs(j - 1), at) for j, at in enumerate(np.cumsum(r.uniform(.16, .4, k)))])
    bittern = lambda r: mix(*[(np.sin(2 * np.pi * np.cumsum(132 + 14 * np.hanning(n(.5))) / SR) * np.hanning(n(.5)) + .25 * band(white(r, .5), 120, 500) * np.hanning(n(.5)), 0, at) for at in (0, 1.25)])
    curlew = lambda r: flute_(r, [(1180 * 1.03 ** k, .3 * .86 ** k, .05) for k in range(3)] + [(1900 + 120 * (k % 2), .06, .01) for k in range(9)])
    blub = lambda r: mix(*[(bubble(r, f, .22, .6), 0, at) for f, at in ((190, 0), (260, .2), (230, .33), (340, .5))])
    return [frog, lambda r: frog(r, 130, 4), lambda r: mix((frog(r, 90, 4), 0), (frog(r, 150, 3), -3, .9)), bittern, curlew, blub]


@life('mountain', -31, -4)
def _():
    """A stone let go by the frost and a long way to the bottom; ice taking its weight off one foot; an eagle."""
    rockfall = lambda r: mix(*[(mix((ring(.06, np.array([1, 1.8, 2.7]) * r.uniform(500, 1500), [.03, .02, .01], [1, .7, .4], r, .0005), 0), (knock(r, 2, 1500), 0)), -1.1 * k, at) for k, at in enumerate(np.cumsum(r.uniform(.09, .55, 11)))])
    def crack(r):
        from magic import creakice
        return mix((creakice(r, .7, 5200, 170, 7), 0), (creakice(r, .5, 4000, 240, 9), -6, .12), (thump(120, 50, .4), -4))
    def groan(r):
        # The same foot, put down again a long way off: lower, and it takes its time.
        from magic import creakice
        return mix((creakice(r, 1.1, 3100, 110, 5), 0), (creakice(r, .6, 2300, 170, 7), -5, .45), (thump(90, 38, .6), -3, .1))
    eagle = lambda r: mix(*[(say(r, d, [(0, 2300), (.25, 2750), (1, 1900)], [(0, 'i'), (1, 'e')], [(0, 0), (.1, 1), (1, 0)], size=.35, rough=.3, breath=.2, press=.6, push=1.6), g, at) for d, g, at in ((.3, -2, 0), (.6, 0, .4), (.4, -3, 1.2))])
    return [rockfall, rockfall, crack, groan, eagle]


@life('coast', -29, -9)
def _():
    """Gulls, being gulls; a seal; a rope against a mast."""
    def gull(r, k=4):
        return mix(*[(say(r, .34, [(0, 900), (.18, 1500), (1, 1050)], [(0, 'i'), (.4, 'A'), (1, 'a')], [(0, 0), (.08, 1), (.7, .7), (1, 0)], size=.42, rough=.35, sub=.1, breath=.15, press=.5, push=2., tear=.15), -1.3 * j, .43 * j) for j in range(k)])
    long = lambda r: mix((say(r, .9, [(0, 1000), (.2, 1700), (.6, 1500), (1, 1150)], [(0, 'i'), (1, 'A')], [(0, 0), (.1, 1), (.8, .7), (1, 0)], size=.42, rough=.3, breath=.15, press=.5, push=1.8), 0), (gull(r, 5), -3, 1.05))
    seal = lambda r: mix(*[(say(r, .4, [(0, 170), (.4, 230), (1, 150)], [(0, 'O'), (.5, 'a'), (1, 'u')], [(0, 0), (.2, 1), (1, 0)], size=1.2, rough=.7, sub=.4, breath=.25, push=2.), 0, at) for at in (0, .7)])
    rope = lambda r: mix(*[(ring(.12, [640, 1500, 2500], [.06, .03, .02], [1, .5, .3], r, .0006), r.uniform(-6, 0), at) for at in np.cumsum(r.uniform(.2, .9, 5))])
    return [gull, lambda r: gull(r, 2), long, seal, rope]


@life('cave', -30, 1, 6000)
def _():
    """A drop, a smaller drop, a pebble; a very long way down, something settling."""
    drip = lambda r: mix((bubble(r, r.uniform(1100, 1900), .06, .5), 0), (knock(r, .7, 3500), -10), (bubble(r, 2300, .03, .5), -9, .13))
    peb = lambda r: mix(*[(ring(.03, [r.uniform(1500, 3000), 4100], [.014, .008], [1, .5], r, .0002), -3 * k, .34 * (1 - .68 ** k)) for k in range(5)])
    deep = lambda r: low(mix((thump(70, 34, 1.2, .1), 0), (tilt(r, 2., -6) * np.hanning(n(2.)), -6)), 260)
    return [drip, drip, drip, peb, deep]


@life('cathedral', -30, 3, 5000)
def _():
    """A drop from the vault; a chain; stone shifting on its bed; half a word."""
    drip = lambda r: mix((bubble(r, r.uniform(800, 1500), .08, .5), 0), (knock(r, .7, 3000), -10))
    chain = lambda r: grains(r, .7, 14, lambda: ring(.12, np.array([1, 1.58, 2.4]) * r.uniform(1300, 2100), [.08, .05, .03], [1, .7, .4], r, .0003) * r.uniform(.2, 1))
    stone = lambda r: creak(r, 1.3, 92, 12, 26, .4)
    word = lambda r: mix((hiss(r, .3, 'O', [(0, 0), (.4, 1), (1, 0)]), 0), (hiss(r, .4, 'e', [(0, 0), (.3, 1), (1, 0)]), -2, .34))
    return [drip, drip, chain, stone, word]


@sound('bird', 1, -21, 'near', 'ambient')
def _(r, i):
    """The first morning in eleven years. One bird asks; the theme's first three notes, near enough, as a bird would have them. From across the water another says them back, and goes on, down to where they never went."""
    up = lambda f, d, g: (f * 4, d, g)
    one = flute_(r, [up(440, .16, .05), up(587.3, .3, .06), up(554.4, .14, .03), up(440, .26, .0)])
    two_ = flute_(r, [up(440, .13, .04), up(587.3, .22, .05), up(554.4, .1, .03), up(440, .16, .05), up(370, .13, .04), up(329.6, .13, .05), up(293.7, .42, 0)])
    tail = flute_(r, [(r.uniform(3800, 5200), .03, .02) for _ in range(5)])
    return mix((hall(pan(mix((one, 0), (tail, -14, .95)), -.35), -9, sec=1.6, bright=5200, dark=300, early=.04, seed=33), 0), (hall(pan(two_, .5), -2, sec=2.2, bright=3600, dark=300, early=.07, seed=33), -5, 1.75))
