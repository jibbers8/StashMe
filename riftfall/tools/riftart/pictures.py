"""What each icon shows. One function a picture, drawn with the easel in icons.py on a 32 unit square."""
from .icons import *  # noqa: F401,F403
from .icons import icon


# ---------------------------------------------------------------- skills: bone and bronze, and the class's colour

def arrow(i, x0, y0, x1, y1, fletch, shaft=OAK, head=IRON, w=1.6):
    """Tip at (x1, y1)."""
    d = math.hypot(x1 - x0, y1 - y0)
    ux, uy = (x1 - x0) / d, (y1 - y0) / d
    i.line(shaft, w, (x0, y0), (x1 - ux * 3, y1 - uy * 3), lit=.15)
    i.poly(head, (x1, y1), (x1 - ux * 5 - uy * 2.5, y1 - uy * 5 + ux * 2.5), (x1 - ux * 3.8, y1 - uy * 3.8), (x1 - ux * 5 + uy * 2.5, y1 - uy * 5 - ux * 2.5), lit=.2)
    for s in (1, -1):
        i.poly(fletch, (x0 + ux * 5.5, y0 + uy * 5.5), (x0 + ux * 3.4 - uy * 2.5 * s, y0 + uy * 3.4 + ux * 2.5 * s), (x0 - ux * .6 - uy * 2.5 * s, y0 - uy * .6 + ux * 2.5 * s), (x0 + ux * 1.4, y0 + uy * 1.4), lit=.05 * s, cut=False)


def big_arrow(i, x0, y0, x1, y1, fletch):
    """The same with a head that still reads at 16 pixels."""
    d = math.hypot(x1 - x0, y1 - y0)
    ux, uy = (x1 - x0) / d, (y1 - y0) / d
    i.line(BONE, 2.2, (x0, y0), (x1 - ux * 4, y1 - uy * 4), lit=.1)
    i.poly(fletch, (x1, y1), (x1 - ux * 7 - uy * 3.6, y1 - uy * 7 + ux * 3.6), (x1 - ux * 5, y1 - uy * 5), (x1 - ux * 7 + uy * 3.6, y1 - uy * 7 - ux * 3.6), lit=.1)


@icon("ability/shield_rush")
def _(i):
    # A verge, the rod a verger clears the way with, going through at speed.
    for x, l in ((1.4, -.14), (8.6, .06)):
        i.poly(VERGER, (x, 4), (x + 6, 4), (x + 15, 16), (x + 6, 28), (x, 28), (x + 8.4, 16), lit=l)
    i.move(turn=90).line(OAK, 3.4, (16, 11), (16, 30.5), lit=.2)
    i.rect(BRIGHT, 11.6, 9.6, 20.4, 12.6, lit=.05).poly(BRIGHT, (14, 3.6), (16, .8), (18, 3.6)).oval(BRIGHT, 16, 6, 4.8, 4.4)


@icon("ability/bulwark")
def _(i):
    # The ring on a sanctuary door. Whoever has hold of it cannot be touched.
    i.poly(VERGER, (4.5, 30), (4.5, 14), *([(16 - 11.5 * math.cos(math.radians(a)), 14 - 12 * math.sin(math.radians(a))) for a in range(0, 181, 15)] + [(27.5, 14), (27.5, 30)]), lit=-.12)
    i.line(VERGER, 1, (11, 5), (11, 30), lit=-.35, cut=False, clip=True).line(VERGER, 1, (21, 5), (21, 30), lit=-.35, cut=False, clip=True)
    i.ring(BRIGHT, 16, 19.5, 7, 3.2).oval(BRIGHT, 16, 11.6, 4.2, 3.8).oval(BRONZE, 16, 11.8, 1.9, 1.7, lit=-.2)


@icon("ability/judgement")
def _(i):
    for x, y in ((9, 2), (16, 1.6), (23, 2)):
        i.line(VERGER, (1.2, 2.4), (x, y), (x, y + 8), lit=.2)
    i.poly(VERGER, (1.6, 29.6), (6.4, 21.5), (9.2, 26), (16, 23), (22.8, 26), (25.6, 21.5), (30.4, 29.6), lit=.1)
    i.bell(BRONZE, 16, 4.4, 20, 21.5, lit=.1).line(IRON, 2, (16, 25), (16, 26)).oval(IRON, 16, 27.4, 2.6)


@icon("ability/whirlwind")
def _(i):
    for a in (205, 25):
        n = 24
        out = [(16 + 14 * math.cos(math.radians(a + 150 * k / n)), 16 + 14 * math.sin(math.radians(a + 150 * k / n))) for k in range(n + 1)]
        inn = [(16 + (14 - 5.4 * math.sin(math.pi * min(1, k / float(n) * 1.0) * .5 + .0)) * math.cos(math.radians(a + 150 * k / n)), 16 + (14 - 5.4 * (k / float(n)) ** .6) * math.sin(math.radians(a + 150 * k / n))) for k in range(n, -1, -1)]
        i.poly(BREAKER, *(out + inn), lit=.05)
    i.move(turn=40).line(OAK, 2.8, (16, 6), (16, 26), lit=.1)
    i.poly(IRON, (16.5, 6.4), (20, 5), (25, 3.8), (26, 9), (25, 14.2), (20, 13), (16.5, 11.6), lit=.12).rect(IRON, 14, 6.6, 17.4, 11.4, lit=.2)


@icon("ability/blood_rage")
def _(i):
    # The palm after an hour on the rope.
    for x0, y0, x1, y1 in ((10.8, 17, 9, 6.2), (15, 16, 14.8, 3.6), (19.2, 16, 20.2, 4.8), (22.8, 18, 25.2, 8.6)):
        i.line(BONE, 4.1, (x0, y0), (x1, y1))
    i.line(BONE, 4.4, (11, 24), (4.6, 16.4))
    i.blob(BONE, (9, 15), (16, 13.6), (24, 15.6), (24.6, 22), (21, 28.4), (13, 28.8), (9, 23.6), cut=False)
    for x, y, r in ((11.6, 16.6, 2), (16.2, 15.6, 2.2), (21, 17, 2)):
        i.oval(BREAKER, x, y, r, lit=.05)
    i.drop(BREAKER, 17, 18.6, 9.6)


@icon("ability/cataclysm")
def _(i):
    i.poly(ROCK, (7, 4), (24, 3), (30, 11), (29, 23), (21, 29.4), (8, 28.4), (2, 20), (2.6, 9), lit=.05)
    for a, l in ((-88, 14), (-30, 15), (28, 14.6), (86, 14), (150, 14.6), (208, 14.6)):
        c, s = math.cos(math.radians(a)), math.sin(math.radians(a))
        i.bolt(BREAKER, (16, 16), (16 + c * l * .4 - s * 1.8, 16 + s * l * .4 + c * 1.8), (16 + c * l * .7 + s * 1.4, 16 + s * l * .7 - c * 1.4), (16 + c * l, 16 + s * l), w=4.6, lit=.08)
    i.oval(FIRE, 16, 16, 3.6, lit=.35, cut=False)


@icon("ability/volley")
def _(i):
    for a, l in ((-52, 18.4), (52, 18.4), (-27, 27.6), (27, 27.6), (0, 30.4)):
        r = math.radians(a)
        big_arrow(i, 16 + 7 * math.sin(r), 32 - 7 * math.cos(r), 16 + l * math.sin(r), 32 - l * math.cos(r), FOWLER)


@icon("ability/vault")
def _(i):
    # A limed twig, and what was left of the last thing to sit on it.
    lime = ramp("#22301c", "#4a6138", "#7f9c5c", "#b3cb8c", "#dbe8bd", "#f8fbe8")
    i.line(OAK, (3.4, 2.6, 2), (3, 25), (15, 19.5), (29.4, 12), lit=.1).line(OAK, 1.8, (19, 17.4), (22.4, 23), lit=.1)
    i.blob(lime, (3.4, 22), (9, 18.4), (16, 15.6), (24, 11.4), (27.6, 12.4), (25, 16), (24, 21.4), (22, 17.6), (18.6, 20), (17.6, 28.8), (15.4, 21.6), (11, 23), (9, 29), (7.4, 24.4))
    i.blob(BONE, (14.6, 17), (11.4, 10), (14, 3), (18.6, 2.6), (20, 8.4), (17.6, 14.6)).line(BONE, 1.1, (15.4, 17.4), (16.6, 4.6), lit=-.4, cut=False)
    i.line(BONE, 1, (12.6, 8.4), (16.2, 10.6), lit=-.35, cut=False)


@icon("ability/arrow_storm")
def _(i):
    for x, y in ((6, 28.4), (16, 31), (26, 28.4)):
        arrow(i, x, y - 14.4, x, y, FOWLER, w=1.8)
    # A pigeon, from below.
    i.poly(LINEN, (16, 8), (8, 2.4), (1.8, 3), (3, 7.4), (6, 10.4), (12, 13), (16, 13))
    i.poly(LINEN, (16, 8), (24, 2.4), (30.2, 3), (29, 7.4), (26, 10.4), (20, 13), (16, 13), lit=-.12, cut=False)
    i.poly(FOWLER, (13.6, 12), (18.4, 12), (20, 18), (16, 16.6), (12, 18), lit=.1)
    i.oval(LINEN, 16, 9, 3.2, 5.4, lit=.1).oval(FOWLER, 16, 5, 2.6, 2.6, lit=.05)


@icon("ability/shadowstep")
def _(i):
    # Somebody behind you, in the cheap seats.
    i.poly(MOURNER, (11.4, 22), (11.4, 9), (16, 1.4), (20.6, 9), (20.6, 22), lit=.2).line(MOURNER, 1.6, (16, 5), (16, 17), lit=-.34, cut=False)
    i.rect(OAK, 4, 18, 28, 25, lit=.1).line(OAK, 1, (4, 21.6), (28, 21.6), lit=-.35, cut=False, clip=True)
    for x in (4.8, 27.2):
        i.rect(OAK, x - 2.6, 14.4, x + 2.6, 30, lit=.2).oval(BRONZE, x, 12.4, 3.2, 3.4, lit=.12)


@icon("ability/smoke_veil")
def _(i):
    i.blob(MOURNER, (5, 5), (16, 3.6), (27, 5), (26.4, 14), (29, 26), (26, 29.6), (22, 27), (18.6, 30), (14, 27.4), (9.6, 30.2), (6, 27.4), (2.8, 28.4), (5.4, 16))
    for x0, x1, w in ((9.6, 8, 1.6), (14, 13, 1.8), (18.6, 19.6, 1.8), (22.8, 24.4, 1.6)):
        i.line(MOURNER, (w * .7, w), (x0, 7), (x1, 26), lit=-.36, cut=False, clip=True)
    for x0, x1 in ((11.8, 10.8), (21, 22.4)):
        i.line(MOURNER, 1.1, (x0, 8), (x1, 24), lit=.36, cut=False, clip=True)
    i.line(BRIGHT, 2.6, (3, 4.6), (29, 4.6)).oval(BRIGHT, 3.2, 4.6, 1.9).oval(BRIGHT, 28.8, 4.6, 1.9)


@icon("ability/death_blossom")
def _(i):
    for k in range(14):
        a = math.radians(k * 360 / 14.0)
        x, y = 16 + 9.6 * math.cos(a), 14.6 + 9.6 * math.sin(a)
        i.move(turn=math.degrees(a) + 35, cx=x, cy=y).blob(GRASS, (x, y - 5), (x + 2.8, y), (x, y + 5), (x - 2.8, y), lit=.1 - .1 * (k % 2))
    i.home()
    for a in (200, 250, 300, 345):
        x, y = 16 + 9.6 * math.cos(math.radians(a)), 14.6 + 9.6 * math.sin(math.radians(a))
        i.oval(MOURNER, x, y, 3.1).oval(MOURNER, x, y, 1.2, lit=.4, cut=False)
    i.poly(MOURNER, (16, 23), (12.4, 31), (9.2, 29.4), (13.6, 22.6), lit=.12).poly(MOURNER, (16, 23), (19.6, 31), (22.8, 29.4), (18.4, 22.6))
    i.oval(MOURNER, 16, 23.6, 3.6, 2.6, lit=.2)


@icon("ability/fireball")
def _(i):
    i.blob(CHANDLER, (3, 4), (10, 8), (13, 3), (18, 9), (24, 8), (28, 15), (24, 22), (14, 23), (7, 17), (8, 12), lit=-.05)
    i.blob(CHANDLER, (9, 9), (15, 11), (20, 11), (24, 15), (20, 20), (13, 18), lit=.32, cut=False)
    i.move(turn=-28, cx=19, cy=20).blob(IRON, (11, 16), (27, 16), (28, 22), (24.6, 28), (19, 29.6), (13.4, 28), (10, 22), lit=.08)
    i.oval(WAX, 19, 15.6, 8.2, 2.6, lit=.12).oval(IRON, 11.4, 17.4, 1.6, 2, cut=True).oval(IRON, 26.6, 17.4, 1.6, 2)


@icon("ability/flash_step")
def _(i):
    i.move(turn=45).rect(WAX, 13.2, 7.4, 18.8, 24.6).line(WAX, 1.2, (14.6, 9), (14.6, 14), lit=.3, cut=False)
    i.blob(WAX, (13, 8), (12, 12), (13.6, 14), (14.8, 11), (14.8, 8), lit=.1, cut=False)
    for y, up in ((7.4, 1), (24.6, -1)):
        i.poly(CHANDLER, *[(16 + x, y - up * v) for x, v in ((0, 10.4), (2.4, 6.4), (3.7, 3), (2.2, .2), (-2.2, .2), (-3.7, 3), (-2.4, 5.4))], lit=.02)
        i.poly(CHANDLER, *[(16 + x, y - up * v) for x, v in ((0, 6.4), (1.5, 3), (0, .8), (-1.5, 3))], lit=.42, cut=False)


@icon("ability/meteor")
def _(i):
    i.rope([(16, 1.4), (16, 8)], 2.6, smooth=False)
    for x in (4.4, 27.6):
        i.line(IRON, 1.4, (16, 8), (x, 20), lit=.1)
    i.oval(BRONZE, 16, 21, 13.4, 5, lit=.05).oval(DARK, 16, 20, 9.6, 2.4, lit=-.1)
    for x, y in ((9, 18), (23, 18), (4.6, 20.4), (27.4, 20.4), (16, 23)):
        i.rect(WAX, x - 1.6, y - 4, x + 1.6, y + 1).flame(x, y - 4, 8.4, CHANDLER)
    i.line(CHANDLER, (2.6, .8), (8, 27), (7, 31), lit=.1).line(CHANDLER, (2.6, .8), (24, 27), (25, 31), lit=.1).line(CHANDLER, (3, .8), (16, 27.6), (16, 31.4), lit=.2)


@icon("ability/chain_lightning")
def _(i):
    # The line a ringer follows through a method, with a bell at every turn.
    i.line(RINGER, 3.4, (24.6, 1.8), (6.6, 10), (25.4, 18.4), (6, 28), lit=.14)
    for x, y, s in ((8, 3.4, 12.6), (23.6, 11, 13), (9.6, 18.6, 12.6)):
        i.bell(BRIGHT, x, y, s, s, wire=False)


@icon("ability/healing_totem")
def _(i):
    for r, l in ((13, -.05), (8.8, .1)):
        i.ring(RINGER, 16, 19, r, 2.4, 146, 206, lit=l).ring(RINGER, 16, 19, r, 2.4, -26, 34, lit=l)
    i.line(OAK, (3.4, 4.2, 3), (16, 2.8), (16, 6), (16, 11), lit=.15).oval(BRIGHT, 16, 11.6, 3, 1.8)
    i.bell(BRIGHT, 16, 9.6, 15.4, 17.4, crown=False).oval(IRON, 16, 28, 2.4)


@icon("ability/tempest")
def _(i):
    i.bolt(STORM, (8, 12), (4.4, 20), (8, 20.6), (3.4, 30), w=4.4).bolt(STORM, (24, 12), (27.6, 20), (24, 20.6), (28.6, 30), w=4.4)
    i.bell(BRONZE, 16, 10, 15, 18, lit=.12).oval(IRON, 16, 28.8, 2.2)
    for x, y, r in ((7, 9, 5.4), (25, 9, 5.4), (12.4, 6.4, 5.4), (20, 6.6, 5.2)):
        i.oval(RINGER, x, y, r, lit=.04, cut=False)
    i.rect(RINGER, 7, 9, 25, 14, lit=-.14, cut=False)


# ---------------------------------------------------------------- Kate, the Curfew Bell

@icon("boon/ember_touch")
def _(i):
    i.poly(OAK, (6, 25), (22, 25), (24, 30), (4, 30), lit=.1).line(IRON, 2.6, (13, 25), (13, 17), lit=.1)
    i.line(BONE, 2.6, (6.4, 20.6), (22.6, 11.6), lit=.1)
    i.line(IRON, 2.8, (10.4, 15), (15.4, 19.8), lit=.2)
    i.flame(24, 12, 11.4, lean=1)


@icon("boon/kindling")
def _(i):
    i.line(OAK, 3, (2.6, 5), (29.4, 5), lit=.15)
    for x, l in ((7.6, 19), (16, 22.4), (24.4, 19)):
        i.line(LINEN, 1.4, (x, 5), (x, 11), lit=.1)
        i.blob(EMBER, (x - 1, 9), (x + 1, 9), (x + 3, 14), (x + 3.3, 6 + l), (x, 8.4 + l), (x - 3.3, 6 + l), (x - 3, 14), lit=.12)


@icon("boon/fever_pitch")
def _(i):
    for x, h, l in ((6, 9, -2), (26, 9, 2), (11, 11, -1), (21, 11, 1), (16, 9, 0)):
        i.flame(x, 30.4, h, lean=l)
    i.poly(BRONZE, (3.4, 22), *([(16 - 12.6 * math.cos(math.radians(a)), 21 - 14 * math.sin(math.radians(a))) for a in range(0, 181, 15)] + [(28.6, 22)]), lit=.12)
    i.rect(BRONZE, 2.4, 20.4, 29.6, 24, lit=.2).ring(BRIGHT, 16, 7, 3.4, 2, 180, 360)
    i.line(BRONZE, 1.4, (9, 13), (9, 18), lit=-.3, cut=False).line(BRONZE, 1.4, (16, 12), (16, 18), lit=-.3, cut=False).line(BRONZE, 1.4, (23, 13), (23, 18), lit=-.3, cut=False)


@icon("boon/scorched_earth")
def _(i):
    for x, y, r in ((5, 27, 2.6), (11, 28.4, 2.4), (17.6, 28, 2.6), (24, 28.4, 2.2)):
        i.oval(EMBER, x, y, r, r * .85, lit=.08)
    i.line(OAK, 2.6, (28, 2.6), (13.6, 18.4), lit=.15)
    i.line(IRON, 3, (6.4, 13.6), (19, 24.4), lit=.12)
    for x, y in ((6.6, 14), (10.6, 17.4), (14.8, 21), (18.8, 24.2)):
        i.line(IRON, (2.2, 1.2), (x, y), (x - 3.4, y + 5), lit=.15)
    i.flame(4, 12, 7).flame(27, 25.6, 7)


@icon("boon/combustion")
def _(i):
    i.flame(16, 24, 21.6).flame(8.4, 22, 11, lean=-2).flame(23.6, 22, 11, lean=2)
    i.poly(OAK, (3, 22), (9, 18.6), (23, 18.6), (29, 22), (26.4, 30), (5.6, 30), lit=.06)
    i.line(BRONZE, 1.8, (16, 20.6), (16, 28), lit=.25, cut=False).line(BRONZE, 1.8, (12, 23.4), (20, 23.4), lit=.25, cut=False)


@icon("boon/pyre_heart")
def _(i):
    for t, x in ((-24, 0), (24, 0), (0, 0)):
        i.move(turn=t, cx=16, cy=29).rect(WAX, 13.2, 14, 18.8, 29).flame(16, 14, 12)
    i.home().line(EMBER, 3.6, (10, 25.4), (22, 25.4), lit=-.05)


@icon("boon/wildfire")
def _(i):
    # One candle lit from the next.
    i.rect(WAX, 4, 14, 11, 30).line(DARK, 1.4, (7.5, 14), (7.5, 11.6)).flame(7.5, 13.4, 12.4, lean=3)
    i.home().move(turn=-52, cx=26, cy=20).rect(WAX, 22.6, 9, 29.4, 26).line(DARK, 1.4, (26, 9), (26, 6.6))
    i.home().flame(16.4, 14.4, 11.4, lean=-2)


@icon("boon/phoenix_down")
def _(i):
    for a in range(-80, 81, 32):
        r = math.radians(a)
        i.line(EMBER, (2.4, .8), (16 + 9 * math.sin(r), 17 - 9 * math.cos(r)), (16 + 15 * math.sin(r), 17 - 15 * math.cos(r)), lit=.28)
    i.flame(16, 24, 19.6)
    i.poly(IRON, (5, 21), (27, 21), (23, 27), (9, 27), lit=.12).line(IRON, 2.2, (11, 27), (8, 30.4)).line(IRON, 2.2, (21, 27), (24, 30.4)).line(IRON, 2.6, (4.6, 21), (27.4, 21), lit=.2)


# ---------------------------------------------------------------- Old Wen, the Passing Bell

@icon("boon/rime_edge")
def _(i):
    i.blob(FROST, (2, 30), (3, 24.6), (9, 21.6), (16, 23), (23, 21.4), (29, 25), (30, 30), lit=.02)
    i.move(turn=16, cy=20).line(OAK, 2.8, (16, 2), (16, 15), lit=.15).line(OAK, 2.8, (12, 1.6), (20, 1.6), lit=.2)
    i.poly(IRON, (10.6, 13), (21.4, 13), (21.4, 21), (18, 24), (16.6, 21), (14.4, 25), (12.6, 21.6), (10.6, 22.4), lit=.15)
    i.home().line(FROST, 1.4, (15, 25), (11, 27), (13, 30), lit=-.4, cut=False).line(FROST, 1.4, (15, 25), (20, 27.6), lit=-.4, cut=False)


@icon("boon/brittle")
def _(i):
    for x in (6, 12, 18, 24):
        i.line(FROST, 3.4, (x + .6, 4.6), (x - .4, 27.4), lit=.05)
    i.line(FROST, 3.6, (2.8, 24), (29.2, 8.4), lit=.25)


@icon("boon/permafrost")
def _(i):
    i.rect(ROCK, 4, 24, 28, 29.6, lit=.1).rect(ROCK, 2.4, 21, 29.6, 25, lit=.22)
    i.blob(FROST, (3, 21.6), (3.4, 14), (7, 10.4), (10.6, 13), (15, 13.4), (21, 15.4), (25, 11.6), (28, 14), (29, 21.6), lit=.1)
    for x0, y0, x1, y1 in ((9.6, 14, 8.4, 20), (14.6, 15, 15, 20.4), (20.4, 16.6, 20.8, 20.6)):
        i.line(FROST, 1.2, (x0, y0), (x1, y1), lit=-.3, cut=False)
    i.poly(FROST, (6, 21), (8.6, 21), (7.4, 27.4)).poly(FROST, (13, 21), (16, 21), (14.6, 29.4)).poly(FROST, (21, 21), (24.6, 21), (22.8, 28.4))


@icon("boon/glacial_shell")
def _(i):
    i.rect(ROCK, 12.6, 18, 19.4, 27).rect(ROCK, 8, 26, 24, 30, lit=.15)
    i.poly(ROCK, (4, 12.6), (28, 12.6), (25, 19), (20, 21), (12, 21), (7, 19), lit=.12)
    i.poly(FROST, (5, 13), (6, 7), (10, 8.4), (13, 2.4), (17, 6), (21, 1.8), (23, 7.6), (26.4, 6), (27, 13), lit=.15)
    for x, l in ((6.4, 6), (11, 9), (16, 6), (21, 9.6), (25.6, 6)):
        i.poly(FROST, (x - 1.7, 12.6), (x + 1.7, 12.6), (x, 12.6 + l), lit=.12)


@icon("boon/hoarfrost_step")
def _(i):
    for x, y, t in ((10, 21.6, -12), (22, 10.6, -12)):
        i.home().move(turn=t, cx=x, cy=y)
        i.blob(FROST, (x, y - 8.6), (x + 4, y - 6), (x + 3.4, y), (x + 2.2, y + 2), (x - 2.2, y + 2), (x - 3.8, y - 1), (x - 3.4, y - 6.6), lit=.08)
        i.blob(FROST, (x - 2.4, y + 4), (x + 2.6, y + 4), (x + 2.6, y + 7.4), (x, y + 8.8), (x - 2.6, y + 7.4), lit=.08)
        for k in (-5.4, -2.6):
            i.line(FROST, 1.1, (x - 2.2, y + k), (x + 2.2, y + k), lit=-.35, cut=False)
    i.home()
    for x, y in ((25, 24.6), (6, 6.6)):
        for a in (0, 60, 120):
            c, q = math.cos(math.radians(a)) * 3.6, math.sin(math.radians(a)) * 3.6
            i.line(FROST, 1.3, (x - c, y - q), (x + c, y + q), lit=.25, cut=False)


@icon("boon/shatter")
def _(i):
    i.bell(FROST, 16, 2.4, 25, 26, lit=.06)
    i.hole((17, 11), (13.6, 17), (17.4, 20), (12.4, 31), (20, 31), (21.4, 20.6), (17.8, 17.6), (19.6, 12.6))
    i.poly(FROST, (15.4, 24.4), (18.8, 22.6), (18, 28.6), lit=.2).poly(FROST, (25.6, 5), (30, 7), (26.6, 10), lit=.2).poly(FROST, (4, 7), (7.4, 4.4), (7.4, 9.4), lit=.2)


@icon("boon/cold_snap")
def _(i):
    i.bell(FROST, 16, 1.8, 27, 27, wire=False).oval(IRON, 16, 29, 2)
    d = "#1d3640"
    i.line(d, 2.2, (11, 12), (11, 22), flat=True, cut=False).line(d, 2.2, (14.8, 12), (20.6, 22), flat=True, cut=False).line(d, 2.2, (20.6, 12), (14.8, 22), flat=True, cut=False)


@icon("boon/absolute_zero")
def _(i):
    i.oval(BRONZE, 16, 14, 13, lit=.08).oval(FROST, 16, 14, 10.2, lit=.2)
    for a in range(0, 360, 90):
        c, q = math.cos(math.radians(a)), math.sin(math.radians(a))
        i.line(FROST, 1.6, (16 + c * 8.4, 14 + q * 8.4), (16 + c * 6.6, 14 + q * 6.6), lit=-.4, cut=False)
    i.line("#14242b", 2.2, (16, 14), (16, 7), flat=True, cut=False).line("#14242b", 2.2, (16, 14), (11.8, 10.6), flat=True, cut=False)
    for x, l in ((7, 6.4), (11.6, 8), (16, 5), (20.6, 8.6), (25, 6)):
        t = 14 + math.sqrt(max(0, 13 * 13 - (x - 16) ** 2)) - 1.4
        i.poly(FROST, (x - 2, t), (x + 2, t - (.4 if x > 16 else 0)), (x, min(31, t + l)), lit=.18)


# ---------------------------------------------------------------- Fulgar, the Storm Bell

@icon("boon/static_charge")
def _(i):
    i.line(IRON, 2.2, (16, 20), (16, 30.4), lit=.1).line(IRON, 2, (4, 24), (28, 24), lit=.15).poly(IRON, (31, 24), (26, 21), (26, 27), lit=.2)
    i.blob(STORM, (3, 8), (5, 3), (9, 4.4), (11, 10), (15, 12.6), (18.4, 9), (19.6, 4), (23.4, 3.2), (25, 7), (24, 13), (20.6, 19), (15, 21), (9, 19), (6, 13.6), lit=.04)
    i.poly(STORM, (25, 5.6), (29.6, 7.4), (25, 8.6), lit=.25).blob(RED, (20, 3.6), (21, .9), (22.6, 2.4), (24.4, 1), (24.8, 4)).blob(RED, (23.4, 9), (25.4, 9.4), (24.4, 12.6))
    i.oval("#1a1408", 22.6, 6, .9, flat=True, cut=False).line(STORM, 1.3, (10, 14), (14, 16.4), (18, 14), lit=-.36, cut=False)


@icon("boon/conductor")
def _(i):
    for x, k in ((5.4, .52), (13, .76), (24, 1.02)):
        i.poly(STORM, *[(x + (a - 5) * k, 30 + (b - 28) * k) for a, b in ((7, 0), (0, 15.6), (4.4, 15.6), (2, 28), (10.6, 11.4), (6, 11.4), (11, 0))], lit=.04)


@icon("boon/tailwind")
def _(i):
    i.line(OAK, 2.6, (6, 30.4), (13, 2), lit=.1).line(OAK, 2.6, (18, 30.4), (25, 2), lit=.1)
    for k in range(5):
        x, y = 7 + k * 1.55, 26.4 - k * 5.8
        i.line(OAK, 2.2, (x, y), (x + 12, y), lit=.15)
    i.blob(STORM, (17, 3), (25, 3), (25.4, 11), (25, 14.4), (30, 17), (30, 21), (16, 21), (15.6, 16), lit=.08).line(BRONZE, 2, (16, 21.6), (29.8, 21.6), lit=-.1)
    i.line(STORM, 1.4, (17.4, 7), (25, 7), lit=-.34, cut=False)


@icon("boon/quickened")
def _(i):
    i.ring(STORM, 16, 14, 13.2, 2.8, 160, 385, lit=.1).poly(STORM, (22.6, 19.6), (31, 17), (28.8, 25.4), lit=.2)
    i.move(turn=128, cx=16, cy=14, scale=.86).bell(BRONZE, 16, 3, 18, 20, lit=.12).oval(IRON, 16, 24, 2.4)


@icon("boon/arc_reach")
def _(i):
    i.rope([(9, 1.4), (13, 8), (8, 15), (12.4, 23), (9.4, 30.6)], 4.4)
    i.bolt(STORM, (22, 2), (16.4, 10), (22, 11.6), (15.6, 20), (22.4, 21), (17, 30.4), w=4.4, lit=.05)
    for x, y in ((27, 9), (27.4, 21), (3.4, 23)):
        i.drop(FROST, x, y - 3, 6, lit=.1)


@icon("boon/thunderstep")
def _(i):
    i.poly(ROCK, (16, 2), (22, 16), (24, 16), (24, 30), (8, 30), (8, 16), (10, 16), lit=.1).poly(DARK, (13.6, 30), (13.6, 24), (16, 21.4), (18.4, 24), (18.4, 30), lit=-.2)
    i.bolt(STORM, (25, 1.4), (17, 9), (21.6, 11), (12.6, 18), (17.4, 19.6), (8, 29), w=5, lit=.08)


@icon("boon/overload")
def _(i):
    for k in range(8):
        a = math.radians(k * 45 - 90)
        x, y = 16 + 12 * math.cos(a), 16 + 12 * math.sin(a)
        i.bell(BRIGHT if k == 0 else BRONZE, x, y - 4, 7.4, 7.6, wire=False, lit=.1)
    i.poly(STORM, (18.6, 7.4), (11, 17.4), (15.4, 17.4), (13, 25), (21.4, 14.4), (16.8, 14.4), lit=.1)


@icon("boon/stormlord")
def _(i):
    i.poly(STORM, (12, 1.6), (4, 11.6), (8.6, 12.4), (6.6, 17.4), (15, 9), (10.6, 8.4), (16.4, 1.6), lit=.08)
    i.poly(STORM, (26, 2.4), (17.6, 10.6), (22.4, 11.4), (18, 18.4), (28.4, 9), (24, 8.2), (30, 2.8), lit=.02)
    i.bell(BRIGHT, 16, 12.6, 20, 17, lit=-.04).oval(IRON, 16, 30, 1.8)


# ---------------------------------------------------------------- Tocsin, the Alarm Bell

@icon("boon/leech")
def _(i):
    i.drop(BLOOD, 16, 1.6, 12, lit=.08)
    i.poly(IRON, (2.6, 16), (29.4, 16), (27, 24), (21, 29.4), (11, 29.4), (5, 24), lit=.18)
    i.oval(IRON, 16, 16.4, 13.6, 4, lit=.25).oval(BLOOD, 16, 16.8, 10.8, 2.6, lit=.05, cut=True)


@icon("boon/open_wounds")
def _(i):
    i.rect(LINEN, 12, 5, 20, 27, lit=.1)
    for y in (4, 11.6, 19.2, 26.8):
        i.poly(BLOOD, (11, y + 5.4), (21, y), (21, y + 4), (11, y + 9.4), cut=False, clip=True, lit=.05)
    i.oval(BRONZE, 16, 4, 5.2, 3.4, lit=.2).rect(BRONZE, 10.4, 26, 21.6, 30, lit=.12)
    i.drop(BLOOD, 26, 15, 8, lit=.08).drop(BLOOD, 6, 9, 7, lit=.08)


@icon("boon/transfusion")
def _(i):
    i.ring(LINEN, 16, 6, 4, 1.6, 180, 360).rect(OAK, 4, 6.4, 28, 30, lit=.08).rect(DARK, 7, 9.4, 25, 27, lit=.02)
    for y, r in ((13, LINEN), (18.4, LINEN), (23.8, LINEN)):
        i.line(r, 1.4, (15.4, y), (22.6, y), lit=.05, cut=False)
        i.line(BLOOD, 2, (8.8, y - .4), (10.4, y + 1.6), (13.4, y - 2.6), lit=.14, cut=False)


@icon("boon/frenzy")
def _(i):
    i.blob(BLOOD, (3, 24), (8, 25), (15, 21.6), (21, 13.6), (18, 3), (28.6, 13), (24, 22), (16, 28.4), (7, 30), (3.4, 28), lit=.05)
    i.line(BRIGHT, 3, (17.4, 3.4), (29, 13.6), lit=.05)
    i.line(BRIGHT, 2.6, (12.4, 22), (15.6, 28.4), lit=.05)
    for a in (-72, -45, -18):
        c, q = math.cos(math.radians(a)), math.sin(math.radians(a))
        i.line(BLOOD, 2, (24 + c * 4, 7.6 + q * 4), (24 + c * 7.6, 7.6 + q * 7.6), lit=.25, cut=False)


@icon("boon/crimson_pact")
def _(i):
    i.move(turn=180, cx=16, cy=13).bell(BLOOD, 16, 1.4, 25, 23.4)
    i.home().oval(BLOOD, 16, 2.8, 12.4, 2.4, lit=-.3).oval(IRON, 16, 3.4, 2.6, 2.2, lit=.2)
    i.drop(BLOOD, 5, 6.6, 8, lit=.16).drop(BLOOD, 27, 6, 10, lit=.16).drop(BLOOD, 16, 22.4, 8.6, lit=.16)


@icon("boon/last_stand")
def _(i):
    i.rope([(16, 1.4), (16, 10)], 4.4, smooth=False).line(WOOL, 1.6, (16, 9), (16, 20), lit=.2)
    for x, y in ((12.4, 13), (19.6, 13.4), (13.8, 15)):
        i.line(ramp("#5e4a30", "#8a7048", "#b3976a", "#d3bb8c"), 1.4, (16 + (x - 16) * .4, 9), (x, y), cut=False)
    i.blob(BLOOD, (13.6, 18), (18.4, 18), (20.6, 21), (20.6, 27), (18.6, 30.4), (13.4, 30.4), (11.4, 27), (11.4, 21), lit=.08)
    for y in (22, 26):
        i.line(LINEN, 1.8, (10.6, y + 1), (21.4, y - 1), lit=.05, cut=False, clip=True)


@icon("boon/hemorrhage")
def _(i):
    for a in (-90, -18, 54, 126, 198):
        i.home().move(turn=a + 90 + 180, cx=16, cy=16.6).drop(BLOOD, 16, 20.8, 10, lit=.1)
    i.home().oval(BLOOD, 16, 16.6, 6.4, lit=.12).oval(BRIGHT, 16, 16.6, 2.6, lit=.1)


def fist(i, r, x, y, k=1.0):
    """Closed round something upright."""
    for n in range(4):
        i.line(r, 3.5 * k, (x - 4 * k, y + n * 3.3 * k), (x + 4 * k, y + (n * 3.3 - .4) * k), lit=.08)
    i.line(r, 3.6 * k, (x + 4.4 * k, y + 9 * k), (x + 1 * k, y - 2.4 * k), lit=.16)


@icon("boon/undying_rage")
def _(i):
    i.rope([(16, 1.4), (16, 30.6)], 3.6, smooth=False)
    i.blob(BLOOD, (13, 3), (19, 3), (20.4, 7), (20.4, 25), (19, 29), (13, 29), (11.6, 25), (11.6, 7), lit=.05)
    for y in (6, 27):
        i.line(LINEN, 2, (11, y + 1), (21, y - 1), cut=False, clip=True)
    fist(i, BONE, 15.4, 11.4, 1.25)


# ---------------------------------------------------------------- Dumb Mary, the Muffled Bell

@icon("boon/hex")
def _(i):
    i.poly(VOID, (15, 13), (5, 28), (9, 28), (11.4, 30.4), (18, 15), lit=-.08).poly(VOID, (17, 13), (27, 28), (23, 28), (20.6, 30.4), (14, 15), lit=-.14)
    i.blob(VOID, (15.4, 12), (8, 4), (2.4, 5), (2.6, 13), (7, 16.4), lit=.06).blob(VOID, (16.6, 12), (24, 4), (29.6, 5), (29.4, 13), (25, 16.4))
    i.blob(VOID, (12, 11.4), (7, 8.4), (5.4, 11), (8, 13), lit=-.34, cut=False).blob(VOID, (20, 11.4), (25, 8.4), (26.6, 11), (24, 13), lit=-.38, cut=False)
    i.blob(VOID, (13, 9), (19, 9), (19.6, 12.6), (18.6, 16), (13.4, 16), (12.4, 12.6), lit=.2)


@icon("boon/assassinate")
def _(i):
    # A clapper with a rag round it.
    i.move(turn=38).line(IRON, 3, (16, 1.4), (16, 20), lit=.15).ring(IRON, 16, 1.8, 2.4, 1.8, lit=.15)
    i.blob(VOID, (16, 14.4), (22, 17), (24, 23), (21, 28.6), (16, 30.4), (11, 28.6), (8, 23), (10, 17), lit=.08)
    for y in (19, 23, 27):
        i.line(VOID, 1.3, (8.4, y + 1.4), (23.6, y - 1.4), lit=-.38, cut=False, clip=True)
    i.poly(VOID, (13, 15.4), (19, 15.4), (18.4, 12.4), (23.4, 9.4), (21, 7.6), (16, 11), (11, 7.6), (8.6, 9.4), (13.6, 12.4), lit=.2)


@icon("boon/entropy")
def _(i):
    i.poly(ROCK, (16, 22), (23, 30.4), (9, 30.4), lit=.1)
    i.move(turn=192, cx=16, cy=12).bell(VOID, 16, 1, 23, 20.6)
    i.home().move(turn=12, cx=16, cy=12).oval(VOID, 16, 2.8, 11.2, 2.2, lit=-.3).oval(IRON, 17.4, 3.4, 2.4, 2, lit=.25)
    i.home().ring(VOID, 16, 14, 14.6, 1.8, -28, 12, lit=.3).ring(VOID, 16, 14, 14.6, 1.8, 168, 208, lit=.3)


@icon("boon/phase")
def _(i):
    # Two bells changing places and back again.
    i.line(LINEN, 3.6, (25, 30.4), (25, 25), (7, 16), (25, 7), (25, 1.6), lit=-.12)
    i.line(VOID, 5, (7, 30.4), (7, 25), (25, 16), (9.6, 8.4), lit=.1)
    i.poly(VOID, (1.6, 10.6), (7, .8), (14.6, 7), lit=.25)


@icon("boon/reaper")
def _(i):
    # Two pennies on a covered face.
    i.blob(VOID, (16, 1.6), (25, 4.6), (28.4, 13), (27, 22), (22, 29), (16, 30.6), (10, 29), (5, 22), (3.6, 13), (7, 4.6), lit=.02)
    i.line(VOID, 1.4, (16, 15), (15, 20), (17, 21), lit=-.36, cut=False).line(VOID, 1.4, (12, 25), (20, 25), lit=-.36, cut=False)
    for x in (9.8, 22.2):
        i.oval(BRIGHT, x, 13.4, 5, lit=-.02).ring(BRONZE, x, 13.4, 2.6, 1, lit=-.05, cut=False)


@icon("boon/null_field")
def _(i):
    i.line(OAK, 2, (30, 2), (20, 11), lit=.1).poly(RED, (30.6, 1), (30.6, 6), (27, 8), (24.4, 5.4), (26, 1.4))
    i.oval(VOID, 14, 18, 12, lit=.05)
    for x0, y0, x1, y1, x2, y2 in ((3.6, 14, 11, 9.4, 21, 9.4), (2.6, 19, 12, 13, 24.4, 13.4), (4, 24, 13, 18, 25.6, 18), (8, 27.6, 15, 23, 24, 23.4)):
        i.line(VOID, 1.3, (x0, y0), (x1, y1), (x2, y2), smooth=True, lit=-.36, cut=False, clip=True)
    i.line(VOID, 1.8, (22, 27), (26, 29.4), (30, 27.6), smooth=True, lit=.2)


@icon("boon/singularity")
def _(i):
    # Lychgate, both leaves open, dark inside.
    i.rect(DARK, 7, 12, 25, 28, lit=-.35).oval(VOID, 16, 19, 6.4, lit=-.08, cut=False).oval(VOID, 16, 19, 3.6, lit=.25, cut=False).oval(VOID, 16, 19, 1.6, lit=.45, cut=False)
    i.poly(OAK, (4, 11), (9.6, 13.4), (9.6, 26), (4, 30.4), lit=.12).poly(OAK, (28, 11), (22.4, 13.4), (22.4, 26), (28, 30.4), lit=.02)
    i.poly(VOID, (16, 1.4), (31, 11), (28.6, 14), (16, 6.4), (3.4, 14), (1, 11), lit=.12)


@icon("boon/echoes")
def _(i):
    i.move(dx=7, dy=-1.4).bell(VOID, 16, 2.4, 17, 19.6, lit=-.2, wire=False)
    i.home().move(dx=3, dy=1).bell(VOID, 16, 3, 18.6, 21, lit=-.02, wire=False)
    i.home().bell(VOID, 12.4, 5, 21, 23, lit=.12).oval(LINEN, 12.4, 28.6, 2.6, lit=.1)


# ---------------------------------------------------------------- Harrow, the Tenor

@icon("boon/ironhide")
def _(i):
    i.poly(EARTH, (9, 3), (29, 7), (23, 26), (3, 22), lit=.12).poly(EARTH, (3, 22), (23, 26), (23, 30), (3, 26), lit=-.2).poly(EARTH, (23, 26), (29, 7), (29, 11), (23, 30), lit=-.32)
    i.poly(EARTH, (11.4, 6), (25.8, 9), (21.4, 23), (6.8, 20), lit=-.12).poly(EARTH, (12.6, 7.6), (24, 10), (20.4, 21.4), (8.8, 19), lit=.16, cut=False)
    i.line(EARTH, 1.6, (17.8, 10), (14.8, 19.4), lit=-.3, cut=False).line(EARTH, 1.6, (13.6, 11.8), (20.6, 13.4), lit=-.3, cut=False)


@icon("boon/bramble")
def _(i):
    for x, t, y in ((6.6, 7.4, 21), (25.4, 7.4, 21), (16, 1.4, 21)):
        i.poly(IRON, (x - 2, y), (x, t), (x + 2, y), lit=.22)
        i.oval(EARTH, x, y, 4.6, 2, lit=.2)
    i.line(EARTH, 3, (6.6, 22), (9, 26), (16, 26), smooth=False).line(EARTH, 3, (25.4, 22), (23, 26), (16, 26)).line(EARTH, 3.4, (16, 22), (16, 28), lit=.1)
    i.poly(EARTH, (9, 30.6), (12, 27), (20, 27), (23, 30.6), lit=.12)


@icon("boon/vitality")
def _(i):
    i.ring(IRON, 16, 7, 4.8, 2.8, 180, 360, lit=.12)
    i.poly(EARTH, (9.4, 8), (22.6, 8), (25, 13), (29, 28), (27, 30.4), (5, 30.4), (3, 28), (7, 13), lit=.08)
    i.line(EARTH, 1.6, (8, 13), (24, 13), lit=-.25, cut=False)
    i.ring("#231c12", 16.6, 21.4, 4.2, 2, 50, 310, flat=True, cut=False)


@icon("boon/aftershock")
def _(i):
    i.poly(EARTH, (1.8, 30.4), (4, 24.6), (9, 26.4), (12, 23.6), (20, 23.6), (23, 26.4), (28, 24.6), (30.2, 30.4), lit=-.08)
    i.bell(EARTH, 16, 1.6, 24, 23.4, lit=.12)
    i.line(EARTH, 1.4, (12, 26.6), (10, 30), lit=-.4, cut=False).line(EARTH, 1.4, (19, 26), (22, 30), lit=-.4, cut=False)
    i.ring(EARTH, 16, 15, 14.2, 2, 150, 200, lit=.2).ring(EARTH, 16, 15, 14.2, 2, -20, 30, lit=.2)


@icon("boon/bastion")
def _(i):
    i.rect(ROCK, 2, 25.4, 30, 30.4, lit=.05)
    for x, f in ((10, False), (22, True)):
        i.home().move(flip=f, cx=x, cy=16)
        i.blob(EARTH, (x - 3.6, 3.4), (x + 3.4, 3.4), (x + 3.4, 12), (x + 3.6, 17), (x + 3.6, 25.6), (x - 7.4, 25.6), (x - 7.4, 21.6), (x - 3.4, 18.4), (x - 3.4, 11), lit=.1)
        i.line(EARTH, 1.8, (x - 7, 24.8), (x + 3.4, 24.8), lit=-.35, cut=False).line(EARTH, 1.6, (x - 3.4, 7), (x + 3.4, 7), lit=-.25, cut=False)


@icon("boon/avalanche")
def _(i):
    for x, y in ((7, 4), (10.4, 8.6), (13.6, 13)):
        i.ring(IRON, x, y, 2.6, 2, lit=.15)
    i.oval(EARTH, 20, 20.6, 10.4, lit=.05).ring(IRON, 15.6, 14.2, 2.4, 1.8, lit=.2)
    i.line(EARTH, 1.6, (19, 12), (22, 18), (18, 22), (21, 29), lit=-.36, cut=False)


@icon("boon/retaliate")
def _(i):
    i.bell(EARTH, 12.6, 6, 21, 23.4, lit=.1)
    i.move(turn=-32, cx=26, cy=12).line(OAK, 2.6, (26, 8), (26, 27), lit=.15).rect(IRON, 19.8, 4.6, 31, 10.6, lit=.2).home()
    for a in (-122, -90, -58):
        c, q = math.cos(math.radians(a)), math.sin(math.radians(a))
        i.line(BRIGHT, 1.8, (17 + c * 3.4, 8.4 + q * 3.4), (17 + c * 7, 8.4 + q * 7), lit=.25)


@icon("boon/colossus")
def _(i):
    i.bell(EARTH, 16, 5, 28, 25, crown=False, lit=.08)
    i.rect(OAK, 1.6, 2, 30.4, 8.4, lit=.1)
    for x in (9, 23):
        i.rect(IRON, x - 2, 1.4, x + 2, 13.4, lit=.18).oval(IRON, x, 11, 1, lit=.4, cut=False).oval(IRON, x, 5, 1, lit=.4, cut=False)


# ---------------------------------------------------------------- chords: two bells at once

@icon("boon/thermal_shock")
def _(i):
    # Hot iron into the slack tub.
    i.flame(22, 14, 12, lean=2).move(turn=32, cx=18, cy=16).rect(EMBER, 15.6, 1.4, 21, 19, lit=.18).home()
    i.poly(OAK, (3, 17), (29, 17), (26.4, 30.4), (5.6, 30.4), lit=.05).line(IRON, 1.6, (4, 26), (28, 26), lit=.15, cut=False, clip=True)
    i.oval(FROST, 16, 17.4, 13, 3.4, lit=.14)
    i.blob(FROST, (4, 14), (3, 9), (7, 6), (9, 10), (12, 12.6), (9, 16), lit=.3)


@icon("boon/plasma")
def _(i):
    i.flame(16, 31, 29).poly(STORM, (18.4, 5), (9.4, 18.6), (14.8, 18.6), (11.6, 29.6), (22.8, 15.4), (17, 15.4), (21.4, 5), lit=.15)


@icon("boon/superconductor")
def _(i):
    i.line(FROST, 5, (9, 1.4), (9, 30.4), lit=.02)
    for y in (4, 8.4, 12.8, 17.2, 21.6, 26):
        i.line(FROST, 1.1, (6.8, y + 2.6), (11.2, y), lit=-.36, cut=False)
    i.poly(FROST, (11.4, 7), (17, 8), (11.4, 11)).poly(FROST, (6.6, 18), (1.4, 21), (6.6, 22)).poly(FROST, (11.4, 23), (15.4, 27), (11.4, 27.4))
    i.poly(STORM, (27, 1.6), (15.4, 15.4), (21, 15.8), (16.6, 30.2), (29.4, 12.6), (23.4, 12), (30, 1.6), lit=.08)


@icon("boon/boiling_blood")
def _(i):
    i.flame(7, 31, 9).flame(16, 31, 10).flame(25, 31, 9)
    i.poly(IRON, (4, 11), (28, 11), (29, 18), (25, 25), (7, 25), (3, 18), lit=.1).oval(BLOOD, 16, 11, 12.4, 3.6, lit=.1)
    for x, y, r in ((10.6, 9, 2.4), (17, 6.4, 2.8), (22.4, 9.4, 2), (13, 3.4, 1.6)):
        i.oval(BLOOD, x, y, r, lit=.22)


@icon("boon/grave_pact")
def _(i):
    # Bread and beer, handed across the coffin.
    i.poly(OAK, (1.6, 21), (30.4, 21), (28, 30.4), (4, 30.4), lit=.02).line(VOID, 2, (2, 22), (30, 22), lit=.05)
    i.blob(CLAY, (3, 20.6), (4, 13.6), (10, 11), (16, 13.6), (17, 20.6), lit=.2)
    for x in (7, 10.4, 13.6):
        i.line(WAX, 1.2, (x, 13.4), (x - 1, 17), lit=.05, cut=False)
    i.rect(VOID, 18.6, 9, 26, 20.6, lit=.05).ring(VOID, 26.4, 14.6, 3, 1.8, -90, 90).oval(BLOOD, 22.3, 9, 3.7, 1.6, lit=.15)


@icon("boon/event_horizon")
def _(i):
    i.blob(VOID, (16, 1.6), (27, 6), (30.4, 16), (26, 27), (15, 30.4), (5, 26), (1.6, 15), (6, 5), lit=-.18)
    i.oval("#0b0912", 16, 16, 7, flat=True)
    for a in (20, 110, 200, 290):
        c, q = math.cos(math.radians(a)), math.sin(math.radians(a))
        i.bolt(STORM, (16 + c * 14, 16 + q * 14), (16 + c * 10 - q * 3, 16 + q * 10 + c * 3), (16 + c * 8 + q * 1, 16 + q * 8 - c * 1), (16 + c * 3 - q * 2, 16 + q * 3 + c * 2), w=3.4, lit=.12)


@icon("boon/obsidian_skin")
def _(i):
    # The clay mould a bell is cast in, still hot at the lip.
    i.poly(EMBER, (4, 30.4), (6, 25), (26, 25), (28, 30.4), lit=.22)
    i.poly(EARTH, (12, 2), (20, 2), (24, 8), (25.6, 18), (30, 27), (2, 27), (6.4, 18), (8, 8), lit=-.02)
    for p in (((12, 2.6), (13.4, 9), (11, 14), (13, 19)), ((21, 9), (19, 15), (22, 20), (20.4, 26)), ((8.4, 17), (10, 22), (7.4, 26))):
        i.line(EMBER, 1.5, *p, lit=.22, cut=False)


@icon("boon/glacier")
def _(i):
    i.poly(FROST, (1.6, 30.4), (3, 24), (10, 21), (22, 21), (29, 24), (30.4, 30.4), lit=.12)
    i.poly(EARTH, (8, 26), (8, 10), (12, 4), (16, 2), (20, 4), (24, 10), (24, 26), lit=.05)
    i.line(EARTH, 1.8, (16, 9), (16, 19), lit=-.36, cut=False).line(EARTH, 1.8, (12.4, 12.4), (19.6, 12.4), lit=-.36, cut=False)
    i.blob(FROST, (6.6, 11), (11, 3.4), (16, .8), (21, 3.4), (25.4, 11), (21.6, 8.6), (19, 6.4), (15, 7), (12, 7), (9.6, 10), lit=.22)
    i.blob(FROST, (4, 27), (10, 23.4), (15, 25.6), (21, 23.4), (28, 27), (27, 30.4), (5, 30.4), lit=.25)


@icon("boon/blood_moon")
def _(i):
    # A corpse on the bier bleeds when its killer comes near.
    i.line(EARTH, 2.6, (2, 19), (30, 19), lit=.1).line(EARTH, 2.6, (7, 19), (5, 30)).line(EARTH, 2.6, (25, 19), (27, 30)).line(EARTH, 1.8, (6, 25.4), (26, 25.4), lit=-.1)
    i.blob(LINEN, (3, 18), (4, 12), (8, 9.6), (12, 12), (20, 12.4), (26, 10.4), (29, 13), (29, 18), lit=.08)
    i.oval(BLOOD, 16.4, 13.4, 3.6, 2.4, lit=.05, cut=False).drop(BLOOD, 16, 17, 8.4, lit=.1).drop(BLOOD, 11, 20.6, 5.4, lit=.1)
    i.oval(BLOOD, 24, 5, 3.8, lit=.12)


@icon("boon/rolling_thunder")
def _(i):
    i.oval(EARTH, 13, 19, 11.4, lit=.05).ring(EARTH, 13, 19, 7.4, 1.4, lit=-.3, cut=False).oval(EARTH, 13, 19, 2.6, lit=.25)
    i.line(EARTH, 2, (2, 30), (23, 30), lit=-.1)
    i.poly(STORM, (27, 1.6), (17.4, 12.4), (22.6, 13), (18.4, 24), (30, 10), (24.4, 9.4), (30, 1.6), lit=.08)


@icon("boon/tenebrae")
def _(i):
    # The hearse: candles put out one at a time until one is left.
    i.poly(VOID, (16, 11), (29.4, 24), (26.6, 26), (16, 16), (5.4, 26), (2.6, 24), lit=.05).line(VOID, 3, (16, 14), (16, 30), lit=.08).line(VOID, 3, (9, 30), (23, 30), lit=.12)
    for x, y in ((4.4, 23), (10, 17.6), (22, 17.6), (27.6, 23)):
        i.rect(DARK, x - 1.4, y - 7, x + 1.4, y, lit=.25)
    i.rect(WAX, 14.2, 9, 17.8, 14).flame(16, 9, 8.6)


@icon("boon/night_watch")
def _(i):
    i.coffin(FROST, 11, 17, 16, 27, lit=-.02).coffin(FROST, 11, 17, 10.6, 21, lit=.2, cut=False)
    i.line(FROST, 1.6, (11, 10), (11, 22), lit=-.4, cut=False).line(FROST, 1.6, (8, 13.4), (14, 13.4), lit=-.4, cut=False)
    i.rect(VOID, 21.4, 14, 27, 27, lit=.18).flame(24.2, 13.6, 11, VOID).oval(VOID, 24.2, 28, 5.4, 2.4, lit=.05)


@icon("boon/struck_rope")
def _(i):
    i.rope([(18, 1.4), (17, 9), (20, 16), (16, 24), (17, 30.6)], 3.4)
    i.blob(BLOOD, (15, 17), (20.4, 16), (21.6, 21), (19, 28), (14, 27.6), (13.6, 22), lit=.08)
    i.poly(STORM, (6, 1.4), (1.6, 14), (6.8, 13.4), (4, 25.4), (14.4, 9.6), (9, 9.8), (13, 1.4), lit=.1)
    i.drop(BLOOD, 26, 20, 9, lit=.1)


@icon("boon/anchorite")
def _(i):
    # Walled in, with a window to the altar.
    for r, y in enumerate((2, 9.2, 16.4, 23.6)):
        for x in (range(-1, 4) if r % 2 else range(0, 4)):
            x0 = x * 9.4 + (4.7 if r % 2 else 0) - 2
            i.rect(EARTH, max(2, x0), y, min(30, x0 + 9.4), y + 7.2, lit=-.05 + .12 * ((x + r) % 2)) if min(30, x0 + 9.4) - max(2, x0) > 1 else None
    i.poly(DARK, (9.6, 24.6), (9.6, 13), (16, 6), (22.4, 13), (22.4, 24.6), lit=-.35)
    for x in (12.6, 19.4):
        i.oval(VOID, x, 17, 2.1, 1.5, lit=.3, cut=False)
    i.line(IRON, 1.6, (16, 7), (16, 24.4), lit=.2)


@icon("boon/blood_mortar")
def _(i):
    # Raw mortar between the stones, on the trowel.
    i.poly(EARTH, (2, 20.6), (13, 20.6), (13, 30), (2, 30), lit=.05).poly(EARTH, (16, 20.6), (30, 20.6), (30, 30), (16, 30), lit=.12)
    i.blob(BLOOD, (2, 21), (2, 17.4), (9, 16), (18, 17), (27, 15.6), (30, 18), (30, 21), (16.6, 21.4), (16, 30.4), (13, 30.4), (12.6, 21.4), lit=.08)
    i.move(turn=-24, cx=16, cy=10).poly(IRON, (3, 11), (17, 5), (19, 14), lit=.25).line(IRON, 2, (18, 9.6), (22, 9.6)).line(OAK, 3.4, (23, 9.6), (30, 9.6), lit=.15)


# ---------------------------------------------------------------- relics: things somebody left in a parish

@icon("relic/whetstone")
def _(i):
    for x, y, s in ((8, 24, 1.1), (16.4, 26, 1.2), (24, 23.6, 1), (12, 19.4, .9), (20.6, 18.6, .9)):
        i.ring(BRIGHT, x, y, 4.2 * s, 2.2 * s, 100, 400, lit=.05).ring(BRONZE, x, y, 1.7 * s, 1.4 * s, 0, 270, lit=.1)
    i.move(turn=40, cx=18, cy=10).line(OAK, 3.6, (18, -1), (18, 6), lit=.12).poly(IRON, (16, 6.6), (20, 6.6), (20, 16), (18, 18.4), (16, 16), lit=.25)


@icon("relic/lucky_coin")
def _(i):
    i.move(turn=-18).blob(BRIGHT, (3, 15), (7, 6.4), (15, 3.4), (18, 8), (26, 9.4), (29, 17), (25, 25.6), (16, 28.6), (7, 25), lit=-.02)
    i.blob(BRONZE, (7.6, 15.4), (10.4, 9.4), (14.6, 8), (17, 12), (23, 13), (25, 17.6), (22, 23), (15.6, 24.6), (10, 22), lit=.05, cut=False)
    i.line(BRIGHT, 1.8, (16, 13.6), (16, 22.4), lit=.18, cut=False).line(BRIGHT, 1.8, (11.8, 17), (20.4, 17.8), lit=.18, cut=False)
    i.line(BRONZE, 1.8, (15.4, 3.6), (18.6, 13), lit=-.4, cut=False)


@icon("relic/old_boots")
def _(i):
    for x, y, r in ((13, 2, DARK), (6, 6, DARK)):
        i.home().move(dx=x - 6, dy=y - 6)
        i.blob(CLAY, (5, 5), (14, 5), (14, 13), (15, 17), (21, 19.6), (21.4, 24), (4.4, 24), (4.4, 18), lit=-.1).rect(r, 3.8, 23, 22, 25.4, lit=.1)
        i.line(LINEN, 1.3, (10, 8), (14, 9.4), lit=-.05, cut=False).line(LINEN, 1.3, (10, 11.4), (14, 12.8), lit=-.05, cut=False).line(LINEN, 1.3, (11, 15), (15, 16), lit=-.05, cut=False)


@icon("relic/rabbit_foot")
def _(i):
    i.ring(BRONZE, 16, 4.6, 3, 1.8).rect(BRONZE, 12.4, 7, 19.6, 10.4, lit=.15)
    i.blob(DARK, (12, 10), (20, 10), (22.4, 15), (24, 20), (16, 23.4), (8, 20), (9.6, 15), lit=.12)
    for k, x in enumerate((7, 11.6, 16.2, 20.8, 25.2)):
        i.poly(WOOL, (x - 2.2, 18.6), (x + 2.2, 18.6), (x + 1.4, 24.6), (x - 1.4, 24.6), lit=.12)
        i.poly(BONE, (x - 1.4, 23.6), (x + 1.4, 23.6), (x + (x - 16) * .14, 30.6), lit=.12)


@icon("relic/hearty_stew")
def _(i):
    # Wrapped in paper with black wax, a pair to each mourner.
    i.oval(CLAY, 16, 8.6, 10, 5.4, lit=.22).oval(CLAY, 16, 13.4, 11, 5.6, lit=.12)
    i.poly(LINEN, (2.4, 15), (29.6, 15), (27.6, 30), (4.4, 30), lit=.08).poly(LINEN, (2.4, 15), (16, 23.4), (29.6, 15), (27, 14), (16, 20), (5, 14), lit=-.14)
    i.oval(DARK, 16, 22.6, 4, lit=.12).line(DARK, 1.2, (16, 20.6), (16, 24.6), lit=.5, cut=False).line(DARK, 1.2, (14.2, 22), (17.8, 22), lit=.5, cut=False)


@icon("relic/hunters_lens")
def _(i):
    # A slot cut slantwise through a wall so the back row can see.
    i.poly(ROCK, (3, 3), (29, 3), (29, 29), (3, 29), lit=.05)
    i.line(ROCK, 1.2, (3, 11), (12, 11), lit=-.34, cut=False).line(ROCK, 1.2, (21, 21), (29, 21), lit=-.34, cut=False).line(ROCK, 1.2, (3, 20), (9, 20), lit=-.34, cut=False).line(ROCK, 1.2, (23, 12), (29, 12), lit=-.34, cut=False)
    i.poly(DARK, (11, 6), (22, 6), (22, 26), (11, 26), lit=-.3).poly(ROCK, (11, 6), (15.4, 9), (15.4, 23), (11, 26), lit=.3)
    i.rect(EMBER, 16.4, 9, 20.4, 23, lit=-.05, cut=False).flame(18.4, 21, 10, cut=False).rect(WAX, 17.2, 20, 19.6, 23, cut=False)


@icon("relic/spiked_collar")
def _(i):
    # Tongs for getting dogs out of church.
    i.line(IRON, 2, (9, 30), (13, 23), (19, 19), (13, 15), (19, 11), lit=.12).line(IRON, 2, (23, 30), (19, 23), (13, 19), (19, 15), (13, 11), lit=.18)
    i.line(IRON, 2.6, (13, 11), (6.4, 7), (8, 1.8), (13.6, 3.4), lit=.2).line(IRON, 2.6, (19, 11), (25.6, 7), (24, 1.8), (18.4, 3.4), lit=.12)
    for x, y in ((9, 5.6), (23, 5.6)):
        i.poly(BONE, (x - 1.6, y), (x + 1.6, y), (x + (1.6 if x < 16 else -1.6), y + 3.4), lit=.2)
    i.oval(BRONZE, 16, 13, 1.7, lit=.2).oval(BRONZE, 16, 21, 1.7, lit=.2).ring(IRON, 8, 29, 2, 1.8).ring(IRON, 24, 29, 2, 1.8)


@icon("relic/sand_glass")
def _(i):
    i.poly(FROST, (8, 5.6), (24, 5.6), (23, 11), (17.6, 16), (23, 21), (24, 26.4), (8, 26.4), (9, 21), (14.4, 16), (9, 11), lit=.18)
    i.poly(GOLD, (10.6, 9.4), (21.4, 9.4), (16, 15), cut=False, lit=.05).poly(GOLD, (9.4, 26), (22.6, 26), (16, 20), cut=False, lit=.08).line(GOLD, 1, (16, 14), (16, 22), cut=False, lit=.2)
    i.rect(OAK, 5.6, 2, 26.4, 6, lit=.15).rect(OAK, 5.6, 26, 26.4, 30, lit=.15).line(OAK, 1.8, (7, 6), (7, 26), lit=.1).line(OAK, 1.8, (25, 6), (25, 26), lit=.02)


@icon("relic/bandage")
def _(i):
    i.poly(LINEN, (4, 9), (23, 4), (28, 9), (28, 16), (9, 21), (4, 16), lit=.05).oval(LINEN, 6.6, 13.6, 4, 6.4, lit=.2).ring(LINEN, 6.6, 13.6, 1.8, 1.2, lit=-.35, cut=False)
    i.poly(LINEN, (9, 19), (28, 14), (29.4, 22), (24, 30), (19, 26), (13, 29.4), lit=.16).line(LINEN, 1.2, (12, 23), (27, 19), lit=-.28, cut=False)
    i.line(RED, 1.8, (16, 5.6), (17.6, 18), lit=.02)


@icon("relic/field_rations")
def _(i):
    i.blob(CLAY, (3, 20), (4.6, 12), (10, 7), (18, 5.4), (26, 9), (29, 16), (28, 23), (20, 27), (10, 27), lit=.1)
    i.line(WAX, 1.8, (16, 8.6), (16, 23), lit=0, cut=False).line(WAX, 1.8, (7, 16), (25.4, 15), lit=0, cut=False)
    i.oval(GOLD, 25, 26.4, 3.8, lit=.05).oval(GOLD, 19, 28.4, 3.2, 2.6, lit=.12)


@icon("relic/giant_slayer")
def _(i):
    i.move(turn=36).line(DARK, 3, (16, 8), (16, 33), lit=.18).rect(BRIGHT, 13.4, 9, 18.6, 13, lit=.1)
    i.oval(BRIGHT, 16, 3.4, 5, 5.4).line(BRONZE, 1.4, (11.4, 4.4), (20.6, 4.4), lit=-.1, cut=False).oval(BRIGHT, 16, -2.6, 2, lit=.2).rect(BRIGHT, 14, 28, 18, 34, lit=.05)


@icon("relic/winged_sandals")
def _(i):
    i.line(CLAY, 4.4, (8, 3.4), (8, 23), lit=.08).line(CLAY, 4.4, (24, 3.4), (24, 23), lit=.02)
    i.rect(OAK, 3, 21, 29, 26.4, lit=.18).line(OAK, 1, (4, 24), (28, 24), lit=-.3, cut=False)
    for x in (8, 24):
        i.ring(BRIGHT, x, 10, 3.4, 1.8, lit=.05).line(BRIGHT, 1.4, (x, 10), (x + 2.4, 10), lit=.2)
    i.ring(IRON, 16, 6, 4.6, 2, 150, 390, lit=.2).line(CLAY, 2, (8, 3.4), (13, 6)).line(CLAY, 2, (24, 3.4), (19, 6))


@icon("relic/wide_prism")
def _(i):
    for y, w in ((25, 13), (20, 11.6), (15.4, 10)):
        i.oval(ramp("#33281a", "#5e4a30", "#8a7048", "#b3976a", "#d3bb8c", "#ece0ba"), 16, y, w, 5.2, lit=.02)
        for k in range(-3, 4):
            i.line("#5e4a30", 1, (16 + k * w * .27, y + 4.2 - abs(k) * .7), (16 + k * w * .27 + 2, y + 1.2 - abs(k) * .4), flat=True, cut=False)
    i.oval(DARK, 16, 14, 5.4, 2.4, lit=-.2)
    i.rope([(17, 13.6), (21, 9), (17, 5), (20, 1.6)], 3)


@icon("relic/war_drum")
def _(i):
    # The ringers' beer jug.
    i.ring(CLAY, 25, 17, 5, 3, -95, 95, lit=.08)
    i.blob(CLAY, (9, 6), (21, 6), (20.4, 10.6), (25, 17), (24, 25), (20, 30), (9, 30), (5, 25), (4, 17), (9.6, 10.6), lit=.06)
    i.blob(WAX, (6.6, 7), (7, 2.6), (12, 2), (16, 1.4), (22, 2.4), (23.4, 7), (21, 9.4), (18, 7.4), (14, 10.6), (10, 8), lit=.18)
    i.bell(WAX, 14.6, 13, 9, 10.4, wire=False, lit=-.02)


@icon("relic/opening_gambit")
def _(i):
    i.move(turn=42).line(OAK, 2.6, (16, -1), (16, 16), lit=.15).line(OAK, 2.8, (12, -2), (20, -2), lit=.2)
    i.poly(IRON, (16, 33), (6.6, 20), (10, 15.4), (22, 15.4), (25.4, 20), lit=.18).line(IRON, 1.2, (16, 18), (16, 27), lit=-.25, cut=False).home()
    i.blob(SOIL, (17, 26), (24, 23), (30, 25), (30, 30.4), (17, 30.4), lit=.1).blob(GRASS, (16.4, 26), (20, 22), (25, 21.4), (30.4, 24), (30, 26.6), (24, 25), lit=.12)


@icon("relic/momentum_core")
def _(i):
    # The woollen grip that flies up when the bell swings.
    i.rope([(16, 1.2), (16, 6)], 3, smooth=False).rope([(16, 26), (16, 30.8)], 3, smooth=False)
    i.blob(RED, (14, 4.6), (18, 4.6), (21.4, 9), (21.8, 23), (18.6, 27.6), (13.4, 27.6), (10.2, 23), (10.6, 9), lit=.02)
    for y in (8.6, 14.6, 20.6):
        i.poly(LINEN, (9.6, y + 3.4), (22.4, y - 1), (22.4, y + 1.4), (9.6, y + 5.8), cut=False, clip=True, lit=.05)
    for x, y in ((8, 12), (24, 10), (8.4, 21), (24, 19)):
        i.line(RED, 1.4, (x, y), (x + (2.6 if x < 16 else -2.6), y + .6), lit=.1)


@icon("relic/soul_jar")
def _(i):
    # A save-all: spikes the candle end so none of it is wasted.
    i.oval(BRONZE, 16, 26, 13, 4.4, lit=.12).ring(BRONZE, 28, 22, 3, 2).line(BRONZE, 3.4, (16, 16), (16, 25), lit=.15).oval(BRONZE, 16, 16.6, 7.4, 2.8, lit=.22)
    i.poly(WAX, (12, 9.4), (20, 9.4), (21, 16), (11, 16), lit=.1).blob(WAX, (18.4, 9.6), (21, 13), (22, 19), (20.4, 19.6), (19, 14), lit=.2)
    i.flame(16, 9.6, 8.6)


@icon("relic/merchants_seal")
def _(i):
    i.poly(LINEN, (4, 2), (25, 4), (27, 24), (6, 27), lit=.12)
    for y, w in ((8, 15), (12, 13), (16, 14)):
        i.line(LINEN, 1.3, (8, y), (8 + w, y + .6), lit=-.36, cut=False)
    i.line(RED, 2.4, (19, 21), (17, 30), lit=-.1).line(RED, 2.4, (22, 22), (25, 30.4), lit=-.1).oval(RED, 20.6, 21, 5.2, lit=.05).bell(RED, 20.6, 17.6, 6, 6.4, wire=False, lit=.25, crown=False, cut=False)


@icon("relic/mirror_shard")
def _(i):
    i.oval(BRIGHT, 16, 16, 14.4, lit=-.05).oval(BRIGHT, 16, 16, 9.6, lit=-.22).oval(RED, 16, 16, 7.4, lit=-.02)
    i.oval(GOLD, 13, 14, 2.6, lit=.12).oval(GOLD, 18.4, 17, 2.8, lit=.08)
    i.line(BRIGHT, 2, (6, 9), (9.4, 5.4), lit=.45, cut=False)


@icon("relic/adrenal_gland")
def _(i):
    # For the back pews: a knob at one end for men, a fox's brush at the other for women.
    i.move(turn=45).line(OAK, 2.4, (16, 0), (16, 30), lit=.18).oval(BRONZE, 16, -2, 4, lit=.18)
    i.blob(EMBER, (14, 19), (18, 19), (21, 25), (19.6, 31), (16, 37), (12.4, 31), (11, 25), lit=-.05).poly(WAX, (13.4, 32), (18.6, 32), (16, 37), cut=False, lit=.05)


@icon("relic/vampire_fang")
def _(i):
    i.poly(FROST, (8, 8), (24, 8), (26, 13), (26, 27), (23.6, 30.4), (8.4, 30.4), (6, 27), (6, 13), lit=.12)
    i.rect(FROST, 7.4, 17, 24.6, 29, lit=-.1, cut=False)
    i.line(BLOOD, (2, 4.2, 4.4, 2.4), (10.4, 13.4), (13, 19), (19, 20.4), (21.6, 25.6), smooth=True, lit=.02).line(BLOOD, (1.6, 3, 1.8), (20, 11.6), (21.4, 15.4), (19.4, 17), smooth=True, lit=.1)
    i.rect(LINEN, 7, 3, 25, 8.4, lit=.1).line(CLAY, 1.6, (7, 8.4), (25, 8.4), lit=.1).line(FROST, 1.4, (8.6, 13), (8.6, 24), lit=.45, cut=False)


@icon("relic/executioners_hood")
def _(i):
    i.nail(IRON, 8, 5, 23, -14).nail(IRON, 24, 5, 23, 14).nail(IRON, 16, 3, 26, 0)


@icon("relic/twin_souls")
def _(i):
    for t, x in ((-16, 8.6), (16, 23.4)):
        i.home().move(turn=t, cx=x, cy=16)
        i.line(CLAY, 3, (x, 3), (x, 11), lit=.1).ring(CLAY, x, 4, 2.6, 2, lit=.15).bell(BRIGHT, x, 9, 13, 16, crown=False).oval(IRON, x, 26, 2)


@icon("relic/golden_idol")
def _(i):
    i.blob(CLAY, (12, 9), (20, 9), (26, 16), (28.6, 24), (25, 30), (7, 30), (3.4, 24), (6, 16), lit=.04)
    i.blob(CLAY, (9, 2.4), (13, 4.4), (16, 2), (19, 4.4), (23, 2.4), (20.6, 9), (11.4, 9), lit=.16).line(GOLD, 2, (10.6, 9.4), (21.4, 9.4), lit=.1)
    i.oval(GOLD, 16, 20.4, 5.4, lit=.05).line(GOLD, 1.4, (16, 17.4), (16, 23.4), lit=-.36, cut=False).line(GOLD, 1.4, (13.4, 19.6), (18.6, 19.6), lit=-.36, cut=False)


@icon("relic/second_heart")
def _(i):
    # Lead case, for a heart buried somewhere other than the rest of him.
    i.blob(LEAD, (16, 8.4), (20.6, 3.4), (27, 4), (30, 10), (27, 18.6), (16, 30), (5, 18.6), (2, 10), (5, 4), (11.4, 3.4), lit=.14)
    i.blob(LEAD, (16, 11.6), (20.4, 7.4), (25, 8), (26.4, 12), (23.6, 18), (16, 25.6), (8.4, 18), (5.6, 12), (7, 8), (11.6, 7.4), lit=-.16)
    i.blob(RED, (16, 13.6), (19.4, 10.4), (22.8, 11), (23.2, 14), (16, 22.4), (8.8, 14), (9.2, 11), (12.6, 10.4), lit=.02)


@icon("relic/storm_bottle")
def _(i):
    # A stone axe, which everyone knew fell out of the sky.
    i.move(turn=30).blob(ROCK, (13, 2), (19, 2), (22.4, 12), (25, 24), (16, 30.6), (7, 24), (9.6, 12), lit=.12)
    i.line(ROCK, 1.2, (8.6, 22), (16, 26.6), (23.4, 22), lit=.32, cut=False).home()
    i.bolt(STORM, (20, 3), (13.4, 11.4), (18, 13.4), (11, 26), w=3.2, lit=.1, cut=False)


@icon("relic/hoarders_ring")
def _(i):
    i.line(BONE, 2.8, (9, 14), (5, 2.6), lit=.1).oval(BONE, 4.4, 2.8, 2.2).line(GOLD, 2.2, (23, 13), (27, 3), lit=.05).oval(RED, 27.4, 3.4, 2.4, lit=.1).line(LINEN, 3.6, (16, 14), (17, 4), lit=.05).ring(BRIGHT, 12.4, 8, 3.2, 1.6)
    i.poly(GOLD, (3, 17), (6, 11.6), (26, 11.6), (29, 17), lit=.15).rect(GOLD, 4, 16.4, 28, 28.4, lit=-.02)
    for x in (9.4, 16, 22.6):
        i.poly(DARK, (x - 2.2, 26), (x - 2.2, 21), (x, 18.6), (x + 2.2, 21), (x + 2.2, 26), lit=-.2, cut=False)
    i.rect(GOLD, 2.6, 27.6, 29.4, 30.6, lit=.12)


@icon("relic/glass_heart")
def _(i):
    i.poly(EMBER, (9, 10), (23, 10), (25, 24), (7, 24), lit=.3).bell(BRIGHT, 16, 1.6, 27, 28, lit=.02)
    for p in (((13, 10), (10.4, 15), (13.6, 19), (9.4, 27)), ((13.6, 19), (18, 21.4)), ((21, 9), (22.4, 15), (19.4, 20), (23.4, 28))):
        i.line(EMBER, 1.7, *p, lit=.3, cut=False)


@icon("relic/rift_crown")
def _(i):
    # Somebody will want it back.
    i.poly(GOLD, (17, 25), (22, 25), (24, 30.8), (19.6, 30.8), lit=-.05).poly(GOLD, (10, 25), (15, 25), (12.4, 30.8), (8, 30.8), lit=.05)
    i.blob(LINEN, (16, 1.4), (22, 6.4), (27, 14.4), (25.4, 24), (16, 26), (6.6, 24), (5, 14.4), (10, 6.4), lit=.08)
    i.poly(GOLD, (14.4, 3.4), (17.6, 3.4), (18, 21), (14, 21), lit=.08, cut=False, clip=True).line(GOLD, 2.6, (5, 13.6), (27, 13.6), lit=0, cut=False, clip=True)
    i.poly(GOLD, (6, 20), (26, 20), (25.6, 25.6), (6.4, 25.6), lit=.14).oval(RED, 16, 22.8, 1.9, cut=True).oval(RED, 10.4, 22.8, 1.4).oval(RED, 21.6, 22.8, 1.4)


@icon("relic/phylactery")
def _(i):
    # A string from the coffin to a bell above ground.
    i.line(IRON, 2.2, (24, 24), (24, 3.4), (11, 3.4), lit=.18).line(LINEN, 1.3, (9, 12), (5, 17), (8, 25), smooth=True, lit=.1)
    i.bell(BRIGHT, 12, 4, 13.4, 13.4).oval(IRON, 12, 18, 1.7)
    i.blob(GRASS, (1.6, 25), (8, 21), (18, 20.4), (27, 21.6), (30.6, 25.6), (30, 30.4), (2, 30.4), lit=.1).rect(SOIL, 2, 26.4, 30, 30.6, lit=.12, cut=False, clip=True)


@icon("relic/time_shard")
def _(i):
    # An ash stay, snapped through. It should have stopped the bell.
    i.move(turn=-14).poly(OAK, (12, 17), (14, 20), (16, 16.6), (18, 21), (20.4, 18), (20.4, 32), (12, 32), lit=.22).home()
    i.move(turn=20, dx=3, dy=-1).poly(OAK, (12, 0), (20.4, 0), (20.4, 12), (18.4, 15.6), (16.4, 11.6), (14.4, 14.6), (12, 11), lit=.28).rect(IRON, 11, 2.6, 21.4, 5.6, lit=.15).home()
    for x0, y0, x1, y1 in ((6, 13, 10, 15), (25, 19, 21.6, 17.6), (5, 19, 9, 18.6)):
        i.line(WAX, 1.4, (x0, y0), (x1, y1), lit=.1)


@icon("relic/berserk_mask")
def _(i):
    # Painted record of a peal rung without a mistake.
    i.poly(OAK, (3, 6), (16, 1.4), (29, 6), (29, 30), (3, 30), lit=.12).rect(DARK, 6, 9, 26, 27.4, lit=-.1)
    for y, w in ((12, 14), (15.6, 10), (19.2, 14), (22.8, 8)):
        i.line(GOLD, 1.5, (16 - w / 2.0, y), (16 + w / 2.0, y), lit=.1, cut=False)
    i.bell(GOLD, 16, 2.4, 5.4, 5.4, wire=False, crown=False)


# ---------------------------------------------------------------- upgrades: bell metal, freshly cast

@icon("upgrade/hardened")
def _(i):
    # The sound bow is the thick part of the lip, where the clapper strikes.
    i.bell(VERD, 16, 2, 27, 27, lit=-.05, wire=False).poly(BRIGHT, (2.6, 29), (3, 25.4), (6, 22.6), (26, 22.6), (29, 25.4), (29.4, 29), lit=.12)


@icon("upgrade/sharpened")
def _(i):
    i.ring(BRIGHT, 16, 4.6, 3, 2.4).line(BRIGHT, (2.6, 3.6), (16, 7.6), (16, 20), lit=.02).oval(BRIGHT, 16, 22.4, 7.4, 6.6, lit=.06).rect(VERD, 14, 28, 18, 31, lit=.05)


@icon("upgrade/fleet")
def _(i):
    # The iron pin a bell's whole weight turns on, and a drop of grease.
    i.rect(VERD, 2, 17, 30, 30, lit=-.05).oval(BRIGHT, 16, 17, 10, lit=.05).oval(VERD, 16, 17, 6.4, lit=-.2).oval(BRIGHT, 16, 17, 3.4, lit=.2)
    i.drop(GOLD, 25, 1.6, 9.4, lit=.18)


@icon("upgrade/guarded")
def _(i):
    # A stay stops the bell going over. Ash, because ash breaks before the bell does.
    i.rect(BRIGHT, 2, 21, 30, 27, lit=.05).rect(OAK, 12.4, 2, 19.6, 29, lit=.25).line(OAK, 1, (14.8, 4), (14.8, 28), lit=-.1, cut=False)
    i.rect(VERD, 10.6, 20, 21.4, 23, lit=.12).rect(VERD, 10.6, 25, 21.4, 28, lit=.12)


@icon("upgrade/prospector")
def _(i):
    i.rect(VERD, 3.4, 13, 28.6, 30, lit=.02).poly(VERD, (3.4, 13), (7, 8), (25, 8), (28.6, 13), lit=.2).rect(DARK, 11, 9.6, 21, 11.6, lit=-.2)
    i.oval(GOLD, 16, 5.6, 4.6, lit=.1).rect(BRIGHT, 13, 17, 19, 24, lit=.12).line(DARK, 1.6, (16, 19.4), (16, 22), cut=False, lit=-.2)


@icon("upgrade/fortunate")
def _(i):
    # Tuning fork.
    i.line(BRIGHT, 3.4, (9, 2.6), (9, 13), (12, 17.6), (16, 19), (20, 17.6), (23, 13), (23, 2.6), smooth=True, lit=.08).line(BRIGHT, 3.4, (16, 19), (16, 29.6), lit=.04)
    i.ring(VERD, 9, 6, 6, 1.8, 140, 220, lit=.15).ring(VERD, 23, 6, 6, 1.8, -40, 40, lit=.15)


@icon("upgrade/clockwork")
def _(i):
    i.rope([(3, 28), (10, 21), (17, 14), (29, 3)], 4.2).rope([(3, 20), (11, 19), (20, 12), (24, 9)], 3).rope([(29, 11), (21, 13), (13, 20), (8, 24)], 3)
    for x, y in ((9, 21.6), (22.6, 10)):
        i.line(BRIGHT, 2.4, (x - 2.6, y - 3), (x + 2.6, y + 3), lit=.1)


@icon("upgrade/mender")
def _(i):
    # "Vivos voco": I call the living. It is written round the shoulder.
    i.bell(VERD, 16, 1.6, 27, 28, wire=False, lit=.05).line(BRIGHT, 5, (6.4, 17.4), (25.6, 17.4), lit=.02, clip=True)
    for x0, x1 in ((9.8, 11), (11, 12.2), (20, 21.2), (21.2, 22.4)):
        i.line(BRONZE, 1, (x0, 15.8 if x0 in (9.8, 20) else 19), (x1, 19 if x0 in (9.8, 20) else 15.8), lit=-.35, cut=False)
    i.blob(RED, (16, 15.6), (18, 13.6), (20, 15), (19, 18), (16, 21), (13, 18), (12, 15), (14, 13.6), lit=.05)


@icon("upgrade/second_wind")
def _(i):
    # Back in the furnace, and poured again.
    i.move(turn=-38, cx=10, cy=9).poly(IRON, (3, 2), (17, 2), (15.4, 14), (4.6, 14), lit=.12).home()
    i.line(EMBER, (3.4, 2.6), (15.6, 9.4), (17, 21), lit=.3)
    i.poly(EMBER, (9, 20), (25, 20), (27.6, 30), (6.4, 30), lit=.15).poly(VERD, (4, 30.4), (4, 19), (9, 19), (7.4, 30.4), lit=.1).poly(VERD, (30, 30.4), (30, 19), (25, 19), (26.6, 30.4), lit=0)


@icon("upgrade/head_start")
def _(i):
    # A penny a week, against the day.
    i.coffin(VERD, 16, 16, 21, 29, lit=.05).coffin(VERD, 16, 16, 16, 23.6, lit=-.14, cut=False)
    i.oval(GOLD, 16, 13.6, 5.6, lit=.1).line(GOLD, 1.4, (16, 10.6), (16, 16.6), lit=-.36, cut=False).line(BRIGHT, 1.8, (12.6, 23.4), (19.4, 23.4), lit=.1)


@icon("upgrade/reroll")
def _(i):
    # A bob changes the order of the bells.
    i.line(VERD, 4, (4, 5), (9, 7), (22, 24), (28, 26.4), smooth=True, lit=.05).line(BRIGHT, 4, (4, 26), (9, 24), (22, 7), (25, 5.8), smooth=True, lit=.06)
    i.poly(BRIGHT, (31, 5), (23.4, .8), (23.4, 10.4), lit=.15).poly(VERD, (31, 26.6), (23.4, 21.6), (23.4, 31), lit=.15)


@icon("upgrade/heirloom")
def _(i):
    i.poly(LINEN, (3, 6), (26, 3), (29, 25), (6, 29), lit=.08).poly(LINEN, (3, 6), (15.4, 17), (26, 3), lit=.2)
    i.ring(BRIGHT, 21.4, 20, 4.4, 2.2, lit=.08).line(BRIGHT, 2.4, (18, 23), (9.4, 30), lit=.1).line(BRIGHT, 2, (12, 28), (14, 30.4), lit=.1).oval(VERD, 15.4, 17, 2.8, lit=.1)


@icon("upgrade/arsenal")
def _(i):
    i.rect(OAK, 3, 3, 29, 30, lit=.1).rect(DARK, 6.4, 6, 25.6, 27.4, lit=-.2)
    i.line(BRIGHT, 2.6, (11, 8), (11, 20), lit=.2).line(VERD, 2, (8.4, 20.4), (13.6, 20.4), lit=.15).line(OAK, 2, (11, 21), (11, 25), lit=.2)
    i.line(OAK, 2, (20.6, 10), (20.6, 25.4), lit=.2).poly(BRIGHT, (16.8, 8), (24.4, 8), (24.4, 13.6), (16.8, 13.6), lit=.15)


# ---------------------------------------------------------------- weights: lead, and a red that means it

@icon("pact/ferocity")
def _(i):
    # Leather muffle, unbuckled and hanging off the clapper.
    i.line(LEAD, 3.4, (13, 1.6), (13, 16), lit=.12).oval(LEAD, 13, 20.4, 7, 7, lit=.12)
    i.blob(RED, (19, 17), (25, 14), (29.4, 19), (28, 27), (22, 30.4), (19.6, 27), (22.6, 23), lit=.02).line(LEAD, 1.8, (21, 17), (15, 14.6), lit=.3).line(RED, 1.6, (22, 30), (17, 31), lit=.1)


@icon("pact/endurance")
def _(i):
    i.coffin(LEAD, 16, 16, 23, 30, lit=.12).coffin(LEAD, 16, 16, 17, 24, lit=-.12)
    for y in (10, 22):
        i.line(RED, 2.4, (5, y), (27, y), lit=.05, clip=True)
    i.oval(LEAD, 16, 16, 2.4, lit=.35)


@icon("pact/haste")
def _(i):
    i.oval(LEAD, 16, 16, 14, lit=.1).oval(LINEN, 16, 16, 10.8, lit=-.02)
    i.poly(RED, (16, 16), (16, 5.6), *([(16 + 10.4 * math.cos(math.radians(a)), 16 + 10.4 * math.sin(math.radians(a))) for a in range(-90, -19, 10)]), lit=.02, cut=False)
    i.line(DARK, 2, (16, 16), (16, 7), lit=-.2, cut=False).line(DARK, 2, (16, 16), (23, 13.4), lit=-.2, cut=False).oval(DARK, 16, 16, 1.6, lit=0, cut=False)


@icon("pact/swarm")
def _(i):
    for x, y, r in ((7, 5, LEAD), (16, 2.6, LEAD), (25, 5, LEAD), (10.6, 12.6, LEAD), (21.6, 12.6, RED)):
        i.poly(r, (x - 4.6, y + 16), (x - 4.6, y + 4), (x - 2.6, y), (x + 2.6, y), (x + 4.6, y + 4), (x + 4.6, y + 16), lit=.15)
        i.line(r, 1.3, (x, y + 3.4), (x, y + 9.4), lit=-.32, cut=False).line(r, 1.3, (x - 2, y + 5.4), (x + 2, y + 5.4), lit=-.32, cut=False)
    i.rect(SOIL, 1.6, 27, 30.4, 30.4, lit=.15)


@icon("pact/nobility")
def _(i):
    i.poly(LEAD, (2, 11), (16, 2), (30, 11), lit=.2).rect(LEAD, 4, 11, 28, 28, lit=.05).rect(LEAD, 2, 27, 30, 30.6, lit=.2)
    i.poly(RED, (11, 27), (11, 17), (16, 13), (21, 17), (21, 27), lit=.02)
    for x in (13.4, 16, 18.6):
        i.line(DARK, 1.2, (x, 15.4), (x, 27), lit=-.2, cut=False, clip=True)
    i.line(LEAD, 2.4, (7, 12.6), (7, 27), lit=.25).line(LEAD, 2.4, (25, 12.6), (25, 27), lit=.18)


@icon("pact/austerity")
def _(i):
    # An empty plate.
    i.oval(LEAD, 16, 17, 14, 13, lit=.12).oval(LEAD, 16, 17, 9.4, 8.6, lit=-.12).ring(LEAD, 16, 17, 6.4, 1, lit=.2, cut=False)
    i.line(RED, 3.6, (5, 28), (27, 5.6), lit=.02)


@icon("pact/usury")
def _(i):
    for y in (27, 23, 19):
        i.oval(LEAD, 11, y, 9, 3.6, lit=.12)
    i.oval(LEAD, 11, 15, 9, 3.6, lit=.28)
    i.line(RED, 3.4, (25, 30), (25, 12), lit=.05).poly(RED, (18.4, 13), (25, 2.4), (31, 13), lit=.12)


@icon("pact/extremity")
def _(i):
    # Mouth upward, balanced, and ready to come down.
    i.move(turn=180, cx=16, cy=15.4).bell(LEAD, 16, 1.4, 24, 24, lit=.12).home()
    i.oval(DARK, 16, 5.4, 11.4, 2.6, lit=-.2).oval(RED, 16, 5.6, 3.4, 2.8, lit=.1)
    i.ring(RED, 16, 17, 14, 2, 20, 62, lit=.1).ring(RED, 16, 17, 14, 2, 118, 160, lit=.1)


# ---------------------------------------------------------------- statuses: one mass, one colour, read in a blink

@icon("status/burn")
def _(i):
    i.flame(16, 30.4, 28.4)


@icon("status/chill")
def _(i):
    for a in (0, 60, 120):
        c, q = math.cos(math.radians(a + 90)), math.sin(math.radians(a + 90))
        i.line(FROST, 3.6, (16 - c * 13.4, 16 - q * 13.4), (16 + c * 13.4, 16 + q * 13.4), lit=.15, cut=False)
        for s in (1, -1):
            for t in (38, -38):
                b = math.radians(a + 90 + t)
                i.line(FROST, 2.4, (16 + s * c * 6.4, 16 + s * q * 6.4), (16 + s * (c * 6.4 + math.cos(b) * 5), 16 + s * (q * 6.4 + math.sin(b) * 5)), lit=.1, cut=False)


@icon("status/frozen")
def _(i):
    i.poly(FROST, (16, 1.4), (28.4, 8.6), (28.4, 23), (16, 30.6), (3.6, 23), (3.6, 8.6), lit=-.05).poly(FROST, (16, 1.4), (28.4, 8.6), (16, 16), (3.6, 8.6), lit=.4, cut=False).poly(FROST, (3.6, 8.6), (16, 16), (16, 30.6), (3.6, 23), lit=.12, cut=False)


@icon("status/bleed")
def _(i):
    i.drop(BLOOD, 16, 1.4, 29, lit=.05).blob(BLOOD, (10.6, 19), (12.4, 18), (13, 23), (15, 26), (12, 25.4), lit=.45, cut=False)


@icon("status/hex")
def _(i):
    # Black armband.
    i.poly(VOID, (4, 7), (28, 4), (28, 18), (4, 21), lit=.02).poly(VOID, (18, 18), (25, 17), (27, 30), (22.6, 27), (19, 30.6), lit=.16)
    i.line(VOID, 1.8, (4, 11), (28, 8), lit=.36, cut=False, clip=True).line(VOID, 1.8, (4, 17), (28, 14), lit=-.36, cut=False, clip=True)


@icon("status/stun")
def _(i):
    i.bell(WAX, 16, 8, 19, 20, wire=False)
    for a in (-150, -110, -70, -30):
        c, q = math.cos(math.radians(a)), math.sin(math.radians(a))
        i.line(STORM, 2.6, (16 + c * 10, 15 + q * 9), (16 + c * 15, 15 + q * 13.4), lit=.2)


@icon("status/shield")
def _(i):
    i.poly(FROST, (16, 1.6), (28, 5), (28, 16), (24, 24), (16, 30.6), (8, 24), (4, 16), (4, 5), lit=.02).poly(FROST, (16, 6), (24, 8.4), (24, 15.6), (21, 21.4), (16, 25.6), lit=-.2, cut=False).poly(FROST, (16, 6), (8, 8.4), (8, 15.6), (11, 21.4), (16, 25.6), lit=.28, cut=False)


@icon("status/rage")
def _(i):
    for k, x in enumerate((8, 14, 20, 26)):
        i.line(BREAKER, 5.4, (x - 1, 8.4 + (k == 0) - (k == 1)), (x - 1.4, 16), lit=.15)
    i.blob(BREAKER, (3.6, 14), (15, 12.4), (28, 13), (28.4, 22), (24, 29), (9, 29), (4, 22), lit=.05).line(BREAKER, 5, (4.6, 17), (15, 20.6), lit=.2)


@icon("status/veil")
def _(i):
    i.poly(VOID, (3, 16), (9, 8.6), (16, 6.4), (23, 8.6), (29, 16), (23, 23.4), (16, 25.6), (9, 23.4), lit=.05).oval(VOID, 16, 16, 6, lit=.4, cut=False).oval(DARK, 16, 16, 3, lit=-.3, cut=False)
    i.line(VOID, 4, (5, 28), (27, 4), lit=.25)


@icon("status/undying")
def _(i):
    i.rope([(16, 1.4), (16, 30.6)], 3.4, smooth=False).blob(BLOOD, (12.4, 5), (19.6, 5), (21.6, 9), (21.6, 23), (19.6, 27), (12.4, 27), (10.4, 23), (10.4, 9), lit=.1)
    for y in (11, 17, 23):
        i.line(LINEN, 2.6, (9, y + 1.6), (23, y - 1.6), lit=.05, cut=False, clip=True)


@icon("status/frenzy")
def _(i):
    for x in (3, 11.4, 19.8):
        i.poly(BLOOD, (x, 5), (x + 4.4, 5), (x + 11, 16), (x + 4.4, 27), (x, 27), (x + 5.4, 16), lit=.02 + x * .008)


@icon("status/peal")
def _(i):
    i.bell(GOLD, 16, 1.6, 27, 27, lit=.05).oval(IRON, 16, 29, 2.2)


@icon("status/ringing")
def _(i):
    i.ring(STORM, 16, 16, 12, 4, 130, 385, lit=.08).poly(STORM, (21, 18.4), (31.4, 15.6), (28.4, 26.4), lit=.2).oval(STORM, 16, 16, 4, lit=.2)


@icon("status/balance")
def _(i):
    i.move(turn=180, cx=16, cy=13).bell(VOID, 16, 2, 25, 22, lit=.05, wire=False).home().oval(VOID, 16, 3.6, 12, 2.6, lit=-.3).poly(IRON, (16, 24), (22, 30.6), (10, 30.6), lit=.12)


@icon("status/poised")
def _(i):
    i.poly(GOLD, (16, 1), (19.4, 12.6), (31, 16), (19.4, 19.4), (16, 31), (12.6, 19.4), (1, 16), (12.6, 12.6), lit=.12).oval(GOLD, 16, 16, 3, lit=.45, cut=False)


@icon("status/sally")
def _(i):
    i.blob(RED, (13, 2), (19, 2), (23, 7), (23.6, 24), (19.6, 30), (12.4, 30), (8.4, 24), (9, 7), lit=.04)
    for y in (6, 14, 22):
        i.poly(LINEN, (7, y + 4.4), (25, y - 1.6), (25, y + 1.8), (7, y + 7.8), cut=False, clip=True, lit=.08)


@icon("status/stand")
def _(i):
    i.blob(EARTH, (10, 2), (19, 2), (19.6, 13), (28, 20), (28.6, 26), (9, 26), (9.6, 15), lit=.1).rect(EARTH, 7.6, 25.4, 29.6, 30, lit=-.12).line(EARTH, 1.8, (10, 7), (19, 7), lit=-.3, cut=False)


@icon("status/tellers")
def _(i):
    ALL["boon/cold_snap"](i)


@icon("status/boots")
def _(i):
    i.blob(CLAY, (10, 3), (20, 3), (20, 13), (21.6, 17), (29, 20), (29.6, 26), (9, 26), (9.6, 16), lit=.1).rect(DARK, 8.4, 25, 30.2, 29, lit=.12)
    for y, l in ((8, 5), (14, 6.4), (20, 5)):
        i.line(GOLD, 2.2, (2, y), (2 + l, y), lit=.12)


# ---------------------------------------------------------------- choices: the thing you would be doing

@icon("choice/wash")
def _(i):
    i.rect(ROCK, 12.6, 19, 19.4, 27).rect(ROCK, 8, 26.4, 24, 30.4, lit=.15).poly(ROCK, (3, 13), (29, 13), (26, 20), (20, 22), (12, 22), (6, 20), lit=.12)
    i.oval(FROST, 16, 13, 13, 3.4, lit=.05).drop(FROST, 10, 3, 7, lit=.15).drop(FROST, 17, .8, 8.6, lit=.15).drop(FROST, 23, 3.4, 6.4, lit=.15)


@icon("choice/listen")
def _(i):
    i.blob(CLAY, (11, 5), (17, 2), (23.4, 5), (25, 12), (22, 18), (18, 21), (17, 27), (12.6, 30), (9.6, 27), (10.4, 20), (8.6, 13), lit=.28)
    i.line(CLAY, 1.8, (13, 13), (14, 8), (18.4, 6.6), (21, 11), (18.6, 15), (15.6, 16.6), (16, 20), smooth=True, lit=-.2, cut=False)
    i.ring(BRIGHT, 7, 13, 5, 1.8, 130, 230, lit=.1).ring(BRIGHT, 7, 13, 9, 1.8, 140, 220, lit=.05)


@icon("choice/kneel")
def _(i):
    i.poly(OAK, (4, 2.6), (13, 4.6), (13, 20), (4, 20), lit=.05).rect(OAK, 3, 19, 8, 30, lit=.1).rect(OAK, 3, 27, 29.6, 30.6, lit=.18)
    i.blob(RED, (9, 21), (12, 18.6), (24, 18.6), (28.6, 21), (28, 26), (10, 26.4), lit=.05).line(RED, 1.2, (11, 22.6), (27, 22.6), lit=-.28, cut=False)
    i.poly(LINEN, (9, 3), (20, .8), (22, 10), (11, 12.6), lit=.2)


@icon("choice/harden")
def _(i):
    i.poly(IRON, (2, 15), (9, 14), (26, 14), (30, 16), (26, 20), (20, 21), (20, 25), (25, 30), (9, 30), (13, 25), (13, 21), (8, 19), lit=.12)
    i.rect(EMBER, 13, 10.6, 28, 14, lit=.25).move(turn=-30, cx=12, cy=6).line(OAK, 2.6, (12, 6), (-3, 6), lit=.15).rect(IRON, 10, 0, 16, 11, lit=.25)


@icon("choice/melt")
def _(i):
    i.move(turn=30, cx=14, cy=10).poly(IRON, (4, 3), (24, 3), (22, 17), (6, 17), lit=.1).oval(EMBER, 14, 3.4, 9.4, 2.4, lit=.3).home()
    i.line(EMBER, (3.6, 3), (24.4, 12.6), (24, 25), lit=.3).blob(EMBER, (13, 28), (18, 25), (24, 24), (30, 26), (30, 30.4), (14, 30.4), lit=.18)


@icon("choice/recast")
def _(i):
    for a in range(-80, 81, 40):
        r = math.radians(a)
        i.line(GOLD, 2, (16 + 12 * math.sin(r), 17 - 12 * math.cos(r)), (16 + 15.6 * math.sin(r), 17 - 15.6 * math.cos(r)), lit=.2)
    i.poly(CLAY, (4, 30.4), (6, 15), (12, 13), (10, 30.4), lit=.1).poly(CLAY, (28, 30.4), (26, 15), (20, 13), (22, 30.4), lit=0)
    i.bell(GOLD, 16, 6, 17, 22, lit=.15)


@icon("choice/wine")
def _(i):
    i.poly(GOLD, (6, 3), (26, 3), (24.6, 12), (19, 17), (18, 24), (22.6, 27), (23, 30), (9, 30), (9.4, 27), (14, 24), (13, 17), (7.4, 12), lit=.05).oval(BLOOD, 16, 4.4, 9, 2.6, lit=.02).oval(GOLD, 16, 20, 3.4, 2, lit=.2)


@icon("choice/descend")
def _(i):
    i.oval(ROCK, 16, 20, 14.4, 10.4, lit=.12).oval(DARK, 16, 20, 10.4, 7, lit=-.42)
    i.rope([(16, 1.4), (16, 11), (16, 22)], 3.4, smooth=False).poly(RED, (10, 18), (22, 18), (16, 27), lit=.1)


@icon("choice/climb")
def _(i):
    # The mouth of the shaft, from underneath, with day in it.
    i.oval(ROCK, 16, 11, 14.4, 10, lit=.1).oval(STORM, 16, 11, 10.6, 6.8, lit=.4)
    i.rope([(16, 6), (16, 30.6)], 3.4, smooth=False).poly(GRASS, (9.6, 21), (22.4, 21), (16, 11.6), lit=.18)


@icon("choice/vigour")
def _(i):
    i.rect(OAK, 5, 14, 27, 30, lit=.08).rect(IRON, 3.6, 12, 28.4, 16.4, lit=.18).rect(DARK, 11.6, 13.4, 20.4, 15, lit=-.35).rect(IRON, 13, 20, 19, 26, lit=.15)
    i.blob(RED, (16, 5), (19, 1.6), (23, 3), (22, 8), (16, 12.6), (10, 8), (9, 3), (13, 1.6), lit=.08)


@icon("choice/blood")
def _(i):
    i.rect(OAK, 5, 16, 27, 30.4, lit=.08).rect(IRON, 3.6, 14, 28.4, 18.4, lit=.18).rect(BLOOD, 11.6, 15.4, 20.4, 17, lit=0).line(BLOOD, 2, (18, 17), (18, 23), lit=.05)
    i.drop(BLOOD, 16, .8, 12.4, lit=.1)


@icon("choice/bet")
def _(i):
    i.move(turn=-14, cx=11, cy=19).rect(BONE, 3, 11, 19, 27, lit=.12)
    for x, y in ((7, 15), (15, 15), (11, 19), (7, 23), (15, 23)):
        i.oval("#241812", x, y, 1.6, flat=True, cut=False)
    i.home().move(turn=20, cx=23, cy=9).rect(BONE, 16.6, 2.6, 29.4, 15.4, lit=.18)
    for x, y in ((20, 6), (26, 12)):
        i.oval("#93291b", x, y, 1.6, flat=True, cut=False)


@icon("choice/coffin")
def _(i):
    i.coffin(OAK, 13, 17, 18, 28, lit=-.05).coffin(DARK, 13, 17, 13, 22, lit=-.38)
    i.move(turn=20, cx=20, cy=16).coffin(OAK, 21, 15, 17, 28, lit=.16)
    for x, y in ((17, 4), (25, 4), (14.6, 10), (27.4, 10), (18, 27), (24, 27)):
        i.oval(IRON, x, y, 1.2, lit=.35)


@icon("choice/take")
def _(i):
    i.move(turn=45).poly(IRON, (13.4, 2), (16, -4), (18.6, 2), (18.6, 20), (13.4, 20), lit=.2).line(IRON, 1.2, (16, 0), (16, 18), lit=-.22, cut=False).line(BRONZE, 3.4, (9.4, 21), (22.6, 21), lit=.15).line(OAK, 3.4, (16, 23), (16, 31), lit=.1).oval(BRONZE, 16, 33, 2.8, lit=.15)


@icon("choice/bury")
def _(i):
    i.blob(SOIL, (1.6, 30.4), (4, 25), (10, 21.4), (20, 21), (28, 25), (30.4, 30.4), lit=.12).rect(OAK, 14.4, 3, 17.8, 23, lit=.2).rect(OAK, 9, 7.6, 23.2, 11, lit=.15)
    for x, y in ((8, 23), (12, 25), (22, 24)):
        i.oval(LINEN, x, y, 2.4, lit=.18).oval(GOLD, x, y, .9, lit=.1, cut=False)


@icon("choice/trade")
def _(i):
    i.oval(ROCK, 16, 17, 14.4, 12, lit=.1).oval(DARK, 16, 17, 11, 8.8, lit=-.3)
    i.bell(BRIGHT, 16, 4, 10, 11, wire=False).move(turn=180, cx=16, cy=16.6).bell(FROST, 16, 4.6, 10, 11, wire=False, lit=-.1).home().line(FROST, 1.4, (7, 16.6), (25, 16.6), lit=.3, cut=False)


@icon("choice/dive")
def _(i):
    i.oval(GOLD, 9, 27, 4, 2.6, lit=.05).oval(GOLD, 17, 28, 4.4, 2.6, lit=.12).oval(GOLD, 24.4, 26.6, 4, 2.6, lit=.05).oval(GOLD, 14, 24.6, 4, 2.4, lit=.16)
    for y, l in ((4, .1), (10.6, -.05), (17, -.18)):
        i.line(FROST, 3.4, (2.4, y + 1.4), (7, y - 1), (12, y + 1.4), (17, y - 1), (22, y + 1.4), (26, y - 1), (29.6, y + 1), smooth=True, lit=l)


@icon("choice/leave")
def _(i):
    for y, l in ((7, .2), (15.6, .05), (24.2, -.1)):
        i.line(FROST, 3.8, (2.8, y), (12, y - .6), (20, y + .6), (29.2, y), smooth=True, lit=l)


@icon("choice/footwork")
def _(i):
    for x, y, t in ((9.4, 21, -16), (22, 10.6, 14)):
        i.home().move(turn=t, cx=x, cy=y)
        i.blob(CLAY, (x, y - 9), (x + 4.4, y - 6), (x + 3.6, y + 1.4), (x - 3.4, y + 1.4), (x - 4.2, y - 6), lit=.22).blob(CLAY, (x - 2.8, y + 3.6), (x + 2.8, y + 3.6), (x + 2.6, y + 8.4), (x - 2.6, y + 8.4), lit=.18)


@icon("choice/precision")
def _(i):
    i.oval(LINEN, 16, 16, 14, lit=.05).oval(RED, 16, 16, 10.6, cut=False).oval(LINEN, 16, 16, 7.2, cut=False, lit=.05).oval(RED, 16, 16, 3.6, cut=False, lit=.05)
    arrow(i, 30, 2, 17, 15, FOWLER, w=2)


@icon("choice/endurance")
def _(i):
    i.blob(RED, (16, 9.4), (20.6, 4.4), (27, 5), (30, 11), (27, 19.6), (16, 30.6), (5, 19.6), (2, 11), (5, 5), (11.4, 4.4), lit=.04)
    i.rope([(2.6, 14), (11, 18.6), (21, 15), (29.6, 9.6)], 3.2).rope([(16, 1.4), (15, 9), (16, 17)], 3)


@icon("choice/patron")
def _(i):
    i.bell(BRIGHT, 16, 1.6, 27, 27).oval(IRON, 16, 29, 2.2)


# ---------------------------------------------------------------- HUD marks

@icon("hud/gold")
def _(i):
    i.oval(GOLD, 20, 22, 9.6, 8.6, lit=-.08).oval(GOLD, 13, 13, 11.4, lit=.08).ring(GOLD, 13, 13, 8, 1.4, lit=-.24, cut=False).bell(GOLD, 13, 7.4, 9, 10.4, wire=False, lit=.22, cut=False)


@icon("hud/bronze")
def _(i):
    # Broken off the great bell.
    i.poly(BRIGHT, (3, 12), (12, 2.4), (22, 5), (30, 16), (22, 22), (18, 30), (9, 27), (7, 19), lit=-.02).poly(BRIGHT, (12, 2.4), (22, 5), (16, 15), (7, 19), (3, 12), lit=.25, cut=False).line(VERD, 2, (22, 8), (19, 17), (13, 25), lit=.12, cut=False)


@icon("hud/time")
def _(i):
    i.oval(BRONZE, 16, 16, 14, lit=.12).oval(LINEN, 16, 16, 10.6, lit=.05).line(DARK, 2.6, (16, 16), (16, 8.4), lit=-.2, cut=False).line(DARK, 2.6, (16, 16), (21.6, 18.6), lit=-.2, cut=False)


@icon("hud/kills")
def _(i):
    i.coffin(OAK, 16, 16, 22, 29.4, lit=.12).line(BRONZE, 3, (16, 7), (16, 24), lit=.2, cut=False).line(BRONZE, 3, (10.6, 12.4), (21.4, 12.4), lit=.2, cut=False)


@icon("hud/weight")
def _(i):
    i.ring(LEAD, 16, 7, 5, 3.4, 180, 360, lit=.15).poly(LEAD, (8, 8.6), (24, 8.6), (29.4, 27), (27.4, 30), (4.6, 30), (2.6, 27), lit=.12).line(RED, 3, (9.4, 19), (22.6, 19), lit=.05)


@icon("hud/room")
def _(i):
    i.poly(ROCK, (3, 30.4), (3, 13), *([(16 - 13 * math.cos(math.radians(a)), 13 - 11.4 * math.sin(math.radians(a))) for a in range(0, 181, 15)] + [(29, 13), (29, 30.4)]), lit=.12)
    i.poly(OAK, (8, 30.4), (8, 14), *([(16 - 8 * math.cos(math.radians(a)), 14 - 7 * math.sin(math.radians(a))) for a in range(0, 181, 15)] + [(24, 14), (24, 30.4)]), lit=.12).line(OAK, 1.6, (16, 8), (16, 30), lit=-.34, cut=False).oval(BRIGHT, 19.6, 20, 1.8, lit=.2)


@icon("hud/damage")
def _(i):
    ALL["choice/take"](i)


@icon("hud/speed")
def _(i):
    ALL["status/boots"](i)


@icon("hud/heart")
def _(i):
    i.blob(RED, (16, 8.4), (20.6, 3.4), (27, 4), (30, 10), (27, 18.6), (16, 30), (5, 18.6), (2, 10), (5, 4), (11.4, 3.4), lit=.06).blob(RED, (7, 8), (10.6, 6.6), (9.4, 11), (6.6, 13), lit=.45, cut=False)


@icon("hud/lock")
def _(i):
    i.ring(IRON, 16, 12, 7, 3.6, 180, 360, lit=.18).line(IRON, 3.6, (9, 12), (9, 17)).line(IRON, 3.6, (23, 12), (23, 17)).rect(BRONZE, 5, 15, 27, 30, lit=.12).oval(DARK, 16, 21, 2.4, lit=-.2, cut=False).line(DARK, 2.4, (16, 21), (16, 26), lit=-.2, cut=False)
