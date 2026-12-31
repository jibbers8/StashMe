"""What we walk on, and the things of the world that make a noise when touched."""
import numpy as np
from synth import *
from book import sound
from blows import knock, crunch, OUT, HALL


def two(r, heel, toe, gap=.075, soft=-4):
    """A step is two things: the heel, and then the rest of the foot."""
    return mix((heel, 0), (toe, soft + r.uniform(-1.5, 1), gap * r.uniform(.75, 1.2)))


def step(name, takes=5, level=-31):
    def put(f):
        sound('step.' + name, takes, level, 'world', 'player', note=f.__doc__)(f)
        return f
    return put


@step('grass')
def grass(r, i):
    """Turf gives under a heel, and blades brush the leather."""
    b = lambda s, g: mix((thump(105, 58, .07), 2), (low(white(r, .06), 500) * decay(.06, .05, .003), 0), (grains(r, s, 420, lambda: band(white(r, .006), 2200, 7500, 1) * np.hanning(n(.006)) * r.uniform(.1, 1), lambda u: np.sin(np.pi * u ** .6)), g))
    return two(r, b(.09, -5), b(.13, 0), .085)


@step('leaf', level=-29)
def leaf(r, i):
    """Dry oak leaves a hand deep: hundreds of little breakings, more under the toe than the heel."""
    def b(s, m):
        c = grains(r, s, lambda u: m * np.sin(np.pi * min(1, u * 1.1 + .05)) + 20, lambda: high(white(r, .005), r.uniform(1300, 5200), 1) * decay(.005, r.uniform(.002, .006), .0001) * r.uniform(.05, 1) ** 2.2)
        return mix((c, 0), (band(white(r, s), 900, 4200, 1) * np.hanning(n(s)) * wander(r, s, 90), -12), (thump(95, 55, .06), -5))
    return two(r, b(.12, 420), b(.19, 620), .09, -1)


@step('stone')
def stony(r, i):
    """A nailed boot on a flag: a hard small click with the slab under it, and a scuff of grit."""
    f = r.uniform(820, 1150)
    h = mix((knock(r, 1.1, 2600), 0), (ring(.05, [f, f * 1.7, f * 2.9], [.022, .015, .008], [1, .7, .4], r, .0003), 1), (thump(190, 95, .05, .01), 1))
    toe = mix((knock(r, 1.6, 1700), -3), (ring(.04, [f * .8, f * 1.5], [.016, .01], [1, .6], r, .0005), -2), (band(white(r, .07), 1500, 7000, 1) * np.hanning(n(.07)) * wander(r, .07, 130), -13))
    return hall(two(r, h, toe, .07), -20, **HALL)


@step('wood')
def boards(r, i):
    """A plank with nothing beneath it: two or three low notes, dead in a tenth of a second. Sometimes it answers with a creak."""
    f = r.uniform(118, 160)
    m = np.array([1, 1.9, 2.7, 4.1, 5.8]) * f
    b = lambda g: mix((ring(.16, m, [.11, .09, .07, .05, .03], [.6, 1, .9, .7, .5], r, .0008), 3 + g), (knock(r, 1.4, 1500), 4 + g), (thump(120, 70, .08), -4 + g))
    y = two(r, b(0), b(-2), .08)
    if i % 5 in (2, 4):
        g = r.uniform(300, 420)
        y = mix(y, (grains(r, .13, lambda u: 55 + 60 * u, lambda: ring(.02, [g, g * 2.3, g * 3.9], [.012, .008, .005], [1, .6, .4], r, .0004)), -13, .07))
    return hall(y, -18, sec=.5, bright=3000, seed=4)


@step('sand')
def sand(r, i):
    """No knock at all: a soft push and grains running back."""
    b = lambda s: mix((band(white(r, s), 500, 3600, 1) * np.sin(np.pi * np.linspace(0, 1, n(s)) ** .6) ** 1.5 * (.6 + .4 * wander(r, s, 120)), 0), (low(white(r, s), 220) * np.hanning(n(s)), 2))
    return two(r, b(.1), b(.16), .09, 0)


@step('snow', level=-29)
def snow(r, i):
    """Cold snow: it squeaks as it packs. Slips at 60 to 160 a second, coming closer together as the weight goes on."""
    def b(s, m):
        g = r.uniform(420, 640)
        c = grains(r, s, lambda u: m * (.4 + u), lambda: ring(.012, [g * r.uniform(.8, 1.3), g * r.uniform(2, 3.4), g * r.uniform(5, 9)], [.007, .005, .003], [1, .8, .7], r, .0002) * r.uniform(.2, 1), lambda u: np.sin(np.pi * u ** .7))
        return mix((c, 0), (band(white(r, s), 1200, 6500, 1) * np.sin(np.pi * np.linspace(0, 1, n(s)) ** .7) * wander(r, s, 160), -7), (thump(90, 60, .06), -3))
    return two(r, b(.12, 170), b(.17, 260), .11, -1)


def bubble(r, f, sec, rise=.35):
    """One bubble: a small pure note that dies fast and slides up a little."""
    x = t(sec)
    return np.sin(2 * np.pi * np.cumsum(f * (1 + rise * x / sec)) / SR) * np.exp(-6.9 * x / sec) * np.minimum(1, x / .0008)


def splashing(r, sec, big=1.):
    b = grains(r, sec, lambda u: 260 * (1 - u) ** 1.4 + 20, lambda: bubble(r, 10 ** r.uniform(2.65, 3.55) / big ** .5, r.uniform(.012, .05) * big ** .4) * r.uniform(.05, 1) ** 2, lambda u: (1 - u) ** .8)
    h = band(white(r, sec), 700 / big ** .3, 7500, 1) * env((0, 0), (.012, 1), (sec * .35, .35), (sec, 0)) ** 1.5 * (.5 + .5 * wander(r, sec, 60))
    return mix((b, 0), (h, -5), (thump(130 / big ** .5, 60 / big ** .3, .12 * big ** .5, .02), -3))


@step('water', level=-28)
def wade(r, i):
    """Shin deep: a plunge, a slosh, drops after."""
    return hall(two(r, splashing(r, .22), splashing(r, .32, 1.3), .12, -2), -18, **OUT)


@step('gravel', level=-29)
def gravel(r, i):
    """Pebbles against pebbles, each one a tick between 1500 and 6000."""
    b = lambda s, m: mix((grains(r, s, lambda u: m * (1 - u) + 30, lambda: ring(.01, [r.uniform(1300, 3600), r.uniform(3600, 7500)], [.005, .003], [1, .7], r, .0001) * r.uniform(.05, 1) ** 1.6), 0), (band(white(r, s), 900, 5000, 1) * np.hanning(n(s)), -14), (thump(110, 60, .06), -4))
    return two(r, b(.11, 330), b(.17, 420), .08, -1)


@sound('splash', 4, -15)
def splash(r, i):
    """All of us, into the lake."""
    y = mix((splashing(r, .9, 3.2), 0), (thump(120, 38, .3, .04, 2.2), 3), (splashing(r, .7, 1.4), -6, .22), (grains(r, 1.2, lambda u: 40 * (1 - u), lambda: bubble(r, r.uniform(700, 2600), .025) * r.uniform(.05, .5)), -4, .35))
    return hall(y, -16, **OUT)


# ---------------------------------------------------------------- doors, chests, the places that matter

def creak(r, sec, f, u0=22, u1=60, warp=.25):
    """Wood dragged on iron: stick, slip, stick, slip, with the pitch of the slipping wandering."""
    w = wander(r, sec, 5, 1 - warp, 1 + warp)
    rate = np.linspace(u0, u1, n(sec)) * w
    ph = np.cumsum(rate) / SR
    hits = np.diff(np.floor(ph), prepend=0) > 0
    x = hits * r.uniform(.3, 1, len(hits))
    b = ring(.05, [f, f * 2.1, f * 3.3, f * 4.7, f * 7.1], [.035, .026, .018, .012, .008], [1, .9, .8, .5, .4], r, .0003)
    return np.convolve(x, b)[:n(sec)] * env((0, 0), (sec * .15, 1), (sec * .8, .8), (sec, 0))


@sound('door', 3, -17, kind='block')
def door(r, i):
    """A latch, a heavy hinge that wants oil, the leaf coming to rest."""
    y = mix((ring(.1, [1450, 2300, 3900], [.05, .04, .02], [1, .7, .4], r, .0003), -7), (knock(r, 1, 3000), -4), (thump(140, 85, .08), -5), (creak(r, .75, r.uniform(260, 330), 26, 52), 8, .08),
            (thump(95, 48, .28, .03, 2.), -1, .84), (knock(r, 2.4, 900), 3, .84), (ring(.2, [130, 236, 372, 610], [.16, .1, .08, .05], [.7, 1, .8, .5], r, .0008), 2, .84))
    return hall(y, -13, sec=1.1, bright=3000, seed=6)


@sound('chest', 2, -15, kind='block')
def chest(r, i):
    """Iron hasp, a long oak lid, and from inside, small and warm, the theme's first two notes."""
    y = [(ring(.16, [980, 1710, 2650, 4100], [.1, .07, .05, .03], [1, .8, .6, .4], r, .0003), -5), (knock(r, 1.2, 2600), -3), (thump(150, 80, .09), -6), (creak(r, .6, 340, 30, 70), 5, .1), (thump(110, 55, .2, .03, 2.), -4, .68), (knock(r, 2, 1000), 1, .68)]
    for f, at in ((880, .74), (1174.7, .88), (1760, 1.0)):
        y.append((ring(1.5, [f, f * 2, f * 3.01], [1.3, .7, .35], [1, .3, .15], r, .0006, .0008), -4, at))
    return hall(mix(*y), -11, sec=1.7, seed=9)


def flame(r, sec, big=1., lick=9, crack=16):
    """Fire: a low breath that flutters some ten times a second, and wood spitting."""
    br = low(tilt(r, sec, -5), 700 / big ** .4) * (.45 + .55 * wander(r, sec, lick)) * (.7 + .3 * wander(r, sec, 2))
    hi = band(white(r, sec), 900, 5200, 1) * wander(r, sec, lick * 1.7) ** 2.5
    def spit():
        f = 10 ** r.uniform(3.05, 3.85)
        return high(ring(.02, [f, f * 1.7], [r.uniform(.003, .012), .004], [1, .7], r, .0001), 500) * r.uniform(.02, 1) ** 2.6
    return mix((br, 2), (hi, -16), (grains(r, sec, crack, spit), 5))


@sound('hearth', 1, -15, 'world')
def hearth(r, i):
    """A cold hearth catching: a breath, a whoomph, warmth; and a slow chord that says sit down."""
    s = 3.2
    w = whoosh(r, 1.0, np.linspace(120, 420, n(1.)), env((0, 0), (.25, 1), (1., 0)) ** 2, .7, .5)
    x = t(s)
    e = np.minimum(1, x / .7) * np.minimum(1, (s - x) / 1.4) ** 1.5
    p = sum(np.sin(2 * np.pi * f * x + k + .4 * np.sin(4.6 * x + k)) * a for k, (f, a) in enumerate(((146.8, 1), (220, .8), (293.7, .7), (370, .5), (440, .35)))) * e
    return hall(mix(pan(w, 0), (pan(thump(100, 45, .5, .06, 2.), 0), 2, .16), (pan(flame(r, s, 1.4, crack=30) * env((0, 0), (.25, .4), (.7, 1), (s, 0)), 0), -4), (pan(p, 0), -12)), -12, sec=2., seed=9)


@sound('stones', 1, -14, 'world')
def stones(r, i):
    """The ring wakes: a low hum in the ground, then each stone answering in turn, climbing."""
    s = 4.2
    x = t(s)
    hum = sum(np.sin(2 * np.pi * 73.4 * k * x * (1 + .0007 * k) + k) / k ** .4 for k in range(1, 9)) * np.sin(np.pi * np.minimum(1, x / s) ** .5) ** 2
    y = [(pan(hum, 0), -4), (pan(low(tilt(r, s, -6), 160) * np.sin(np.pi * x / s), 0), 0)]
    for k, (f, at) in enumerate(((293.7, .5), (440, .85), (587.3, 1.2), (698.5, 1.55), (659.3, 1.95), (880, 2.0))):
        b = ring(2.4, np.array([1, 2.03, 3.07, 4.4]) * f, [2., 1.2, .7, .4], [1, .45, .25, .12], r, .002, .0015)
        y += [(pan(b, -.8 + .32 * k), -5, at), (pan(grains(r, .3, lambda u: 90 * (1 - u), lambda: tick(r, r.uniform(1500, 5000), 3) * r.uniform(.1, 1)), -.8 + .32 * k), -13, at)]
    return hall(mix(*y), -8, sec=3., dark=160, seed=11)


@sound('beacon', 1, -10, 'world')
def beacon(r, i):
    """A basket of pitch the size of a cart, eleven years dry, going up all at once."""
    s = 3.6
    g = env((0, 0), (.08, .5), (.4, 1), (1.2, .7), (s, 0)) ** 1.3
    w = whoosh(r, 1.6, np.linspace(70, 330, n(1.6)), env((0, 0), (.3, 1), (1.6, 0)) ** 1.6, .8, .8)
    return hall(mix(pan(w, 0), (pan(thump(110, 32, 1.1, .08, 2.6), 0), 5, .12), (pan(flame(r, s, 3., 7, 45) * g, -.15), 0, .05), (pan(flame(r, s, 2., 9, 45) * g, .2), -2, .08)), -10, sec=2.6, dark=180, seed=21)


@sound('pot.throw', 2, -21, kind='hostile')
def pot(r, i):
    """A clay pot of something nasty, turning over in the air, its rag alight."""
    s = .6
    v = env((0, 1), (s, .3))
    return mix((whoosh(r, s, 300 + 160 * v, v * (1 + .8 * np.sin(2 * np.pi * 7 * t(s))) / 1.8, .5), 0), (flame(r, s, .7, 16, 10) * v, -4))


@sound('pot.break', 3, -11, kind='hostile')
def potbreak(r, i):
    """Earthenware, then fire."""
    sh = [(ring(.12, np.array([1, 1.7, 2.6, 3.9]) * r.uniform(700, 2100), [.06, .05, .03, .02], [1, .8, .6, .4], r, .0002) * r.uniform(.3, 1), -2, r.uniform(0, .09)) for _ in range(9)]
    g = env((0, 0), (.05, 1), (.5, .5), (1.5, 0)) ** 1.4
    return hall(mix((knock(r, 2, 2600), 4), *sh, (thump(150, 42, .45, .05, 2.4), 5, .02), (whoosh(r, .6, np.linspace(500, 150, n(.6)), env((0, 0), (.05, 1), (.6, 0)), .8, .6), 3, .015), (flame(r, 1.5, 2., 11, 40) * g, 3, .02)), -14, **OUT)


@sound('drum.beat', 4, -11, kind='hostile')
def drum(r, i):
    """A goblin war drum: horsehide over a barrel, struck with a bone. One blow."""
    f = r.uniform(66, 70)
    # a tight skin divides at 1, 1.59, 2.14, 2.30, 2.65, 2.92
    m = ring(1.0, np.array([1, 1.59, 2.14, 2.3, 2.65, 2.92, 3.6]) * f, [.8, .45, .33, .28, .22, .18, .12], [1, .75, .5, .4, .35, .3, .2], r, .0014)
    return hall(mix((drive(m / np.abs(m).max(), 2.4), 0), (felt(m, 130, 700, 6), 0), (thump(170, f, .35, .02, 2.), 0), (knock(r, 2.2, 1300), 9), (band(white(r, .07), 250, 1500, 1) * decay(.07, .05), 4), (tick(r, 1900, 9), 0)), -10, sec=1.8, bright=2600, dark=200, seed=14)


@sound('drum.stop', 1, -13, kind='hostile')
def drumstop(r, i):
    """The drummer has been interrupted: one bad blow, the stick rattling round the rim, and a hand on the skin."""
    b = drum(r, 0)[:n(.16)]
    k = [(tick(r, 1500, 14), -4 - 1.2 * j, .12 + .55 * (1 - .78 ** j)) for j in range(9)]
    return hall(mix((fade(b, 0, .05), 0), *k, (thump(90, 60, .1), -5, .5)), -14, **OUT)


@sound('foe.glint', 1, -14, kind='hostile')
def glint(r, i):
    """This one cannot be parried. Not steel: a cold wet-finger note a tritone wide (G sharp over D), swelling out of nothing and cut short. Nothing else in the game is allowed a tritone."""
    s = .62
    x = t(s)
    e = env((0, 0), (.02, .75), (.09, 1), (.3, .6), (s, 0)) ** 1.4
    y = sum(a * np.sin(2 * np.pi * f * x * (1 + .012 * x)) for f, a in ((1174.7, .8), (1661.2, 1), (1669, .7), (2349.3, .5), (3322.4, .55), (3340, .4), (4983, .2))) * e
    return hall(mix((drive(y / 3, 1.6), 0), (knock(r, .7, 7500), -3), (high(white(r, s), 6500) * e ** 2, -20)), -11, sec=1.3, bright=8000, seed=9)


@sound('anvil', 3, -11, 'world', 'player')
def _(r, i):
    """The hammer comes down on your own blade: the blow, the anvil's low answer, the blade's high one a fifth over it and in tune, both hanging; the hammer hopping once; sparks."""
    j = (1, 1.004, .997)[i]
    blow = mix((knock(r, 2.2, 2600), 4), (knock(r, 5, 700), 4), (thump(190, 78, .16, .012, 2.6), 2))
    deep = ring(3.2, np.array([1, 1.51, 2.41, 3.02, 4.57, 5.93]) * 587.3 * j, [2.6, 1.6, 1.4, .8, .5, .3], [.8, .35, .7, .4, .35, .25], r, .0003, .0011)
    blade = ring(3.4, np.array([1, 2., 2.76, 5.4]) * 1760 * j, [2.9, 1.8, 1., .4], [.6, .35, .3, .2], r, .0002, .0009)
    hop = mix((knock(r, 1.2, 3000), -4), (ring(1., np.array([1, 2.41, 3.02]) * 587.3 * j, [.8, .5, .3], [.5, .6, .4], r, .0003), -7))
    s = 1.1
    sparks = grains(r, s, lambda u: 130 * (1 - u) ** 2.2, lambda: ring(.012, [r.uniform(4200, 9500), r.uniform(9000, 14000)], [.006, .003], [1, .5], r, .0001) * r.uniform(.05, 1) ** 1.7)
    sizz = high(white(r, .7), 5200, 1) * decay(.7, .5, .012)
    side = lambda x, p: pan(x, p)
    return hall(mix((side(blow, 0), 0), (side(deep, -.15), 3), (side(blade, .2), 2), (side(sizz, 0), -19, .01), (side(sparks, -.35), -9, .02), (side(np.roll(sparks, 700), .4), -11, .03), (side(hop, .1), -9, .19 + .01 * i)), -15, sec=1.3, bright=5200, early=.012, seed=4)


@sound('cloth', 3, -21, 'world')
def _(r, i):
    """Up into the saddle, or down out of it: a cloak thrown over, leather taking the weight, a buckle."""
    s = .45
    c = band(white(r, s), 350, 3200, 1) * env((0, 0), (.07, 1), (.16, .35), (.24, .8), (s, 0)) ** 1.4 * (1 + .6 * wander(r, s, 45, -1, 1))
    b = ring(.12, np.array([2100, 3350, 5200]) * r.uniform(.95, 1.05), [.05, .035, .02], [1, .7, .4], r, .0003)
    return mix((c, 0), (creak(r, .3, r.uniform(210, 260), 40, 16), -9, .12), (thump(120, 58, .16, .02, 2.), -1, .2), (low(white(r, .1), 600) * decay(.1, .07, .003), 0, .2), (b, -17, .27))


@sound('jump', 3, -15, 'world')
def _(r, i):
    """Something the weight of a cart-horse leaving the ground: the earth shoved away, harness, its breath knocked out through its nose, and air under it at once."""
    s = .5
    huff = band(white(r, .26), 260, 1500, 2) * env((0, 0), (.03, 1), (.26, 0)) ** 1.5
    return mix((thump(125, 42, .26, .025, 2.6), 5), (crunch(r, .2, 300, 2600, 170, 4), 1), (creak(r, .22, 240, 50, 20), -9, .02), (huff, 1, .05), (whoosh(r, s, 260 * (.5 + np.linspace(0, 1, n(s))), np.sin(np.pi * np.linspace(0, 1, n(s)) ** .7) ** 1.6, .8), 1, .04))


# ---------------------------------------------------------------- Saint Orrin's organ

def pipe(r, s, f=36.7, wet=1.):
    """The lowest pipe there is, as long as a barn door is high five times over. The wind arrives, finds water in the foot of it and coughs; the pipe tries its octave
    first, as they do, and then settles on its own note, which is less a note than the floor. Its upper parts are what a small loudspeaker will have of it."""
    m, x = n(s), t(s)
    on = np.clip((x - .42) / .5, 0, 1) ** 1.5              # the note itself
    oct_ = np.interp(x, [0, .34, .5, .95, s], [0, 0, 1, .12, .1])   # its octave, too early
    out_ = np.interp(x, [0, s - 1.1, s - .06, s], [1, 1, 0, 0]) ** 1.4  # the wind failing
    push = 1 + .035 * wander(r, s, 3.2, -1, 1)
    g = f * (1 + .004 * (push - 1) / .035) * np.interp(x, [0, .4, .9, s - 1.1, s], [1.03, 1.03, 1, 1, .965])
    ph = 2 * np.pi * np.cumsum(g) / SR
    y = np.zeros(m)
    for k in range(1, 25):
        a = 1 / k ** .95 * (1.25 if k % 2 else .8) * np.exp(-(k / 17.) ** 2)
        thin = out_ ** (1 + .16 * k)                         # the top goes first when the wind does
        w = (on if k % 2 else np.maximum(on, oct_)) * thin * push ** (1 + .5 * k)
        y += a * w * np.sin(k * ph + r.uniform(0, 6))
    breath = band(tilt(r, s, -2), 160, 3200, 1) * np.interp(x, [0, .1, .4, .8, s - .5, s], [0, .8, 1, .34, .3, 0]) * (1 + .5 * np.sin(ph) * on)
    foot = np.interp(x, [.1, .22, .5, .9], [0, 1, .8, 0])
    cough = grains(r, s, lambda u: 70 * np.interp(u * s, [0, .12, .2, .55, 1.], [0, 0, 1, .7, .02]) + .5, lambda: bubble(r, r.uniform(110, 520), r.uniform(.03, .09), .4) * r.uniform(.2, 1)) * foot
    return mix((drive(y / np.abs(y).max(), 1.4), 0), (breath, -15), (cough, -7 + 3 * wet), (thump(90, 40, .3, .05, 1.8), -8, .16))


@sound('organ.note', 1, -13, 'both')
def _(r, i):
    """One key, pressed and held, until the wind runs out."""
    return hall(pan(pipe(r, 3.9), 0), -8, sec=4.6, bright=2600, dark=300, early=.05, seed=17)
