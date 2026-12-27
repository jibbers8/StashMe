"""What each icon shows. One function a picture, drawn with the easel in icons.py on a 32 unit square."""
from .icons import *  # noqa: F401,F403
from .icons import graft, icon


def daisy(i, x, y, r, petals=PAPER, heart=GOLD, n=8, turn=0):
    for k in range(n):
        a = math.radians(turn + k * 360.0 / n)
        i.line(petals, r * .56, (x + math.cos(a) * r * .35, y + math.sin(a) * r * .35), (x + math.cos(a) * r * .78, y + math.sin(a) * r * .78), lit=.12 if k % 2 else -.04, cut=k == 0)
    return i.oval(heart, x, y, r * .4)


def bee(i, x, y, k=1.0, turn=0):
    """Flying up and to the right unless turned."""
    old = i.at
    i.move(turn=turn, cx=x, cy=y)
    for s in (-1, 1):
        i.oval(FROST, x + s * 5.2 * k, y - 2.4 * k, 4.6 * k, 3 * k, lit=.25)
    i.oval(GOLD, x, y + 1.6 * k, 4 * k, 7 * k, lit=.12)
    for d in (0, 4.2):
        i.rect(DARK, x - 4 * k, y + (d + .2) * k, x + 4 * k, y + (d + 2.1) * k, cut=False, clip=True, lit=-.2)
    i.oval(DARK, x, y - 5.4 * k, 3 * k, 2.6 * k, lit=.1)
    i.at = old
    return i




# ---------------------------------------------------------------- skills: a public servant's kit, in the uniform's colour

@icon("ability/shield_rush")
def _(i):
    # A tram that is not going to stop. Its headlamps are looking at you.
    for y, x in ((7, 1), (14, 0), (21, 2)):
        i.line(CONDUCTOR, (.8, 2.6), (x, y), (11, y), lit=.1)
    i.poly(CONDUCTOR, (9.6, 4), (13, 1.6), (27, 1.6), (30.4, 4), (31, 26.4), (9, 26.4))
    i.poly(FROST, (12.4, 5), (27.6, 5), (28.2, 13.4), (11.8, 13.4), lit=.18)
    i.rect(GOLD, 9, 21.6, 31, 24, lit=.1).rect(DARK, 11, 26.4, 29, 30.4, lit=.05)
    for x in (13.8, 26.2):
        i.oval(PAPER, x, 17.8, 3, lit=.2).oval(BLACK, x - .6, 18, 1.3, flat=True, cut=False)


@icon("ability/bulwark")
def _(i):
    for s, x in ((-1, 9), (1, 23)):
        i.rect(CONDUCTOR, x - 6.4, 2, x + 6.4, 30, lit=-.05 if s > 0 else .06)
        i.rect(FROST, x - 3.4, 5, x + 3.4, 15.4, lit=.15)
        i.rect(GOLD, x - s * 6.4 - (0 if s > 0 else 2.6), 2, x - s * 6.4 + (2.6 if s > 0 else 0), 30, lit=.1)
    for s, x in ((1, 12.6), (-1, 19.4)):
        i.arrowhead(PAPER, x, 22, 6.4, 90 * s, lit=.2)


@icon("ability/judgement")
def _(i):
    # The sign from the last stop, brought down on somebody.
    i.poly(CONDUCTOR, (1, 30.4), (4.4, 22), (8.6, 26), (11, 19), (16, 24), (21, 19), (23.4, 26), (27.6, 22), (31, 30.4), lit=.22)
    i.oval(CONDUCTOR, 16, 13.4, 11.6, lit=-.06).oval(DARK, 16, 13.4, 6.4, cut=False)
    i.rect(PAPER, 1.4, 10, 30.6, 16.8, lit=.15)
    for x in (6, 12.7, 19.3, 26):
        i.rect(RED, x - 1.7, 11.8, x + 1.7, 15, cut=False)


@icon("ability/whirlwind")
def _(i):
    for a in (200, 20):
        out = [(16 + 15 * math.cos(math.radians(a + 6 * k)), 16 + 15 * math.sin(math.radians(a + 6 * k))) for k in range(25)]
        inn = [(16 + (15 - 6 * (k / 24.0) ** .6) * math.cos(math.radians(a + 6 * k)), 16 + (15 - 6 * (k / 24.0) ** .6) * math.sin(math.radians(a + 6 * k))) for k in range(24, -1, -1)]
        i.poly(SURGEON, *(out + inn), lit=.08)
    # A pruning saw across the middle of it.
    i.move(turn=45).rect(CARD, 13.6, 18, 18.4, 27, lit=.1)
    i.poly(STEEL, (13, 18), (12.6, 6), (16, 3), (19.4, 8), (21.6, 10), (19.4, 11), (21.6, 13), (19.4, 14), (21.6, 16), (19, 18), lit=.2)


@icon("ability/blood_rage")
def _(i):
    for s in (-1, 1):
        i.line(SURGEON, (3.6, 4.4, 4.6), (16, 14), (16 + s * 5.4, 21), (16 + s * 8, 30), smooth=True, lit=.05 if s < 0 else -.05)
    i.poly(STEEL, (15, 16), (7, 10), (5.6, 2), (11, 2.6), (17.6, 11), lit=.2).poly(STEEL, (17, 16), (21, 11.6), (25.4, 3.4), (26, 9.6), (20.4, 15), lit=.05)
    i.oval(STEEL, 16, 14.4, 2.4, lit=.3).drop(BLOOD, 16, 20, 11)


@icon("ability/cataclysm")
def _(i):
    # Roots coming up through the paving, six ways at once.
    i.poly(LEAD, (6, 4), (25, 3), (30.4, 12), (29, 24), (21, 30), (8, 29), (1.6, 20), (2, 9), lit=.1)
    for a in (-90, -30, 30, 90, 150, 210):
        c, s = math.cos(math.radians(a)), math.sin(math.radians(a))
        i.line(SURGEON, (5.4, 3.6, .9), (16, 16), (16 + c * 7.4 - s * 1.8, 16 + s * 7.4 + c * 1.8), (16 + c * 16, 16 + s * 16), lit=.08)
    i.oval(SURGEON, 16, 16, 4.6, lit=.3)


@icon("ability/volley")
def _(i):
    for a in (-50, 50, -25, 25, 0):
        r = math.radians(a)
        c, s = math.sin(r), -math.cos(r)
        i.line(PAPER, 1.9, (16 + c * 8, 33 + s * 8), (16 + c * 23, 33 + s * 23), lit=.1)
        i.arrowhead(CLEANER, 16 + c * 31.4, 33 + s * 31.4, 8.4, a, lit=.12)


@icon("ability/vault")
def _(i):
    # The yellow board. Everybody knows the yellow board.
    i.poly(GOLD, (20, 4), (26, 4), (31, 30), (25, 30), lit=-.25)
    i.poly(GOLD, (9, 2), (22, 2), (26, 30), (4, 30), lit=.1).rect(DARK, 13, 4, 18, 6, cut=False)
    i.oval(DARK, 18.4, 10.4, 2.4, cut=False, flat=True)
    i.line(BLACK, 2.5, (16.6, 13), (13, 18), (18.4, 19.6), (21, 24.6), flat=True, cut=False).line(BLACK, 2, (13, 18), (9.6, 23.6), flat=True, cut=False).line(BLACK, 1.8, (16, 14), (11, 13), flat=True, cut=False)


@icon("ability/arrow_storm")
def _(i):
    # A bucket off a window cleaner's cradle, and everything that was in it.
    for x, y in ((6, 30.6), (16, 31.6), (26, 30.6)):
        i.line(PAPER, 2, (x, y - 14), (x, y - 5), lit=.1).arrowhead(CLEANER, x, y, 7.6, 180, lit=.12)
    i.ring(STEEL, 16, 5.6, 7.4, 1.6, 180, 360)
    i.poly(CLEANER, (6.4, 5), (25.6, 5), (23, 17), (9, 17), lit=.05).oval(FROST, 16, 5.4, 9, 2.4, lit=.15)


@icon("ability/shadowstep")
def _(i):
    for y, x in ((14, 0), (20, 2), (26, 0)):
        i.line(MEDIC, (.6, 2.2), (x, y), (9, y), lit=.15)
    i.ring(MEDIC, 19, 9, 5.4, 2.8, 180, 360, lit=.1)
    i.poly(MEDIC, (9, 9), (29, 9), (31.4, 28.4), (6.6, 28.4)).rect(MEDIC, 7.4, 12.4, 30.6, 14, lit=-.35, cut=False, clip=True)
    i.rect(PAPER, 16.8, 15.4, 21.2, 27, lit=.18).rect(PAPER, 13.2, 19, 24.8, 23.4, lit=.18, cut=False)


@icon("ability/smoke_veil")
def _(i):
    # The curtain round the bed, and whoever is behind it.
    for x in (12, 20):
        i.poly(SKIN, (x - 2, 27), (x + 2, 27), (x + 2.6, 31.4), (x - 3, 31.4))
    i.poly(MEDIC, (4, 5), (28, 5), (29.4, 26.4), (25, 28.4), (21, 26.4), (16, 28.6), (11, 26.4), (7, 28.4), (2.6, 26.4), lit=.02)
    for x0, x1 in ((9, 7.6), (14.4, 13.6), (19.4, 20), (24, 25.4)):
        i.line(MEDIC, 1.6, (x0, 7), (x1, 26), lit=-.38, cut=False, clip=True).line(MEDIC, 1.2, (x0 + 2, 7), (x1 + 2.2, 26), lit=.34, cut=False, clip=True)
    i.line(STEEL, 2.6, (1.6, 4), (30.4, 4), lit=.1)
    for x in (6, 13, 19, 26):
        i.oval(STEEL, x, 5, 1.6, lit=.25, cut=False)


@icon("ability/death_blossom")
def _(i):
    for k in range(8):
        a = k * 45 + 22.5
        c, s = math.sin(math.radians(a)), -math.cos(math.radians(a))
        i.line(MEDIC, 3, (16 + c * 3, 16 + s * 3), (16 + c * 8.4, 16 + s * 8.4), lit=.06)
        i.poly(STEEL, (16 + c * 16.4, 16 + s * 16.4), (16 + c * 9 - s * 2.7, 16 + s * 9 + c * 2.7), (16 + c * 7.4, 16 + s * 7.4), (16 + c * 9 + s * 2.7, 16 + s * 9 - c * 2.7), lit=.25 if k % 2 else .1)
    i.oval(MEDIC, 16, 16, 4.6, lit=.2).oval(RED, 16, 16, 2)


@icon("ability/fireball")
def _(i):
    i.flame(16, 15, 15, lean=1.6)
    i.rect(CARD, 7.4, 10.8, 24.6, 15.4, lit=.12)
    i.blob(KEEPER, (8, 14.6), (24, 14.6), (28, 19), (27.6, 27), (23, 31), (9, 31), (4.4, 27), (4, 19), lit=.06)
    i.rect(PAPER, 9, 19.4, 23, 27, lit=.1)
    i.poly(KEEPER, (16, 20.2), (19, 21.8), (19, 24.8), (16, 26.4), (13, 24.8), (13, 21.8), lit=-.1, cut=False)


@icon("ability/flash_step")
def _(i):
    for a, b in (((1, 31), (4.4, 27.6)), ((7, 25), (10.4, 21.6))):
        i.line(PAPER, 2.8, a, b, lit=.1)
    bee(i, 20, 12, 1.55, 45)


@icon("ability/meteor")
def _(i):
    i.flame(20, 15, 15, lean=6).flame(12, 13, 12, lean=6)
    # An old straw skep. There are a great many bees in it and they have been told.
    for y, w in ((11.4, 5), (15.4, 9), (19.8, 11), (24.4, 11.4), (28.4, 10)):
        i.line(KEEPER, 5.4, (15 - w + 2, y), (15 + w - 2, y), lit=.06)
    i.oval(BLACK, 15, 25, 3.8, 3.4, flat=True)
    for x, y in ((28.6, 20), (27.4, 28.4), (3, 9)):
        i.oval(GOLD, x, y, 2, 1.6, lit=.25)


@icon("ability/chain_lightning")
def _(i):
    i.bolt(SPARKS, (6, 7), (15.4, 9.4), (11.4, 14.6), (24, 15), w=4, lit=.2).bolt(SPARKS, (25.4, 15), (17, 19.4), (20, 23), (8, 27), w=4, lit=.2)
    for x, y, r in ((7, 7, 7), (25, 14.4, 6.6), (8, 25, 6.4)):
        daisy(i, x, y, r, heart=SPARKS)


@icon("ability/healing_totem")
def _(i):
    i.cord(DARK, ((22, 24), (28.6, 25), (28.4, 15), (24, 11)), 2.4, lit=.35)
    i.rect(DARK, 5, 28, 25, 31, lit=.3).rect(SPARKS, 7, 2, 23, 29)
    i.rect(DARK, 9.4, 4.6, 20.6, 15.8, lit=-.1).heart(BLOOD, 15, 10.4, .34, lit=.25)
    i.zap(PAPER, 14.8, 17.6, 9.6, lit=.2)


@icon("ability/tempest")
def _(i):
    i.poly(DARK, (16, 0), (32, 30.4), (0, 30.4), lit=.25).poly(GOLD, (16, 4.4), (28.4, 28.4), (3.6, 28.4), lit=.12, cut=False)
    # The man on the sign, and what is happening to him.
    i.zap(BLACK, 17, 9.4, 18, flat=True, cut=False)
    for x in (2.4, 29.6):
        i.bolt(SPARKS, (x, 1), (x + (2.6 if x < 16 else -2.6), 6), (x, 9), (x + (2 if x < 16 else -2), 14), w=3.4, lit=.25)


# ---------------------------------------------------------------- Solar grafts: heat, light and things left out in the sun

@graft("ember_touch", "ember")
def _(i):
    i.oval(EMBER, 16, 16, 6.4, lit=.22)
    for k in range(8):
        a = math.radians(k * 45)
        i.line(EMBER, 2.8, (16 + 9 * math.cos(a), 16 + 9 * math.sin(a)), (16 + 11.6 * math.cos(a), 16 + 11.6 * math.sin(a)), lit=.3)


@graft("kindling", "ember")
def _(i):
    # A window box doing far too well.
    i.line(LEAF, 2.4, (16, 22), (16, 10), lit=.1).leaf(LEAF, 16, 17, 10, -62, lit=.15).leaf(LEAF, 16, 17, 10, 62, lit=.05)
    daisy(i, 16, 8.4, 6.4, EMBER, SOIL)
    i.poly(COPPER, (5.6, 20.4), (26.4, 20.4), (24, 28), (8, 28), lit=.12)


@graft("fever_pitch", "ember")
def _(i):
    # Bulb, blown.
    i.oval(PAPER, 16, 12.6, 8, lit=.12).poly(PAPER, (10.6, 17), (21.4, 17), (19.4, 22), (12.6, 22), cut=False)
    i.line(DARK, 1.6, (12.4, 13), (15, 9), (17, 14.6), (19.8, 10), cut=False)
    i.rect(STEEL, 12, 22, 20, 28, lit=.05).line(STEEL, 1, (12, 25), (20, 25), lit=-.35, cut=False)
    i.poly(EMBER, (24, 4), (25.6, 8), (30, 9), (26, 11), (25.4, 15), (23, 11.6), (19, 11), (22.4, 8.4), lit=.3)


@graft("scorched_earth", "ember")
def _(i):
    # A footprint that is still alight.
    i.move(turn=12, cx=15, cy=18).oval(EMBER, 15, 17, 5.4, 7, lit=.28).oval(EMBER, 15, 27.4, 4, 3.4, lit=.2).home()
    i.flame(19.4, 10.4, 10, lit=.1).flame(11, 11.4, 6, lit=.1)


@graft("combustion", "ember")
def _(i):
    # The heap goes up.
    i.flame(11, 19, 13, lean=-2).flame(21, 19, 13, lean=2).flame(16, 20, 18)
    i.blob(SOIL, (4, 27), (9, 20), (16, 17.6), (23, 20), (28, 27), (16, 29), lit=.14)
    i.leaf(LEAF, 10, 25, 7, 60, lit=.15).oval(RED, 21, 24, 2.4, lit=.1)


@graft("pyre_heart", "ember")
def _(i):
    i.poly(STEEL, (6, 10.4), (16, 3), (26, 10.4), lit=.2)
    i.rect(STEEL, 14.4, 17, 17.6, 28, lit=.08).poly(STEEL, (9.6, 30), (12, 26), (20, 26), (22.4, 30))
    i.rect(EMBER, 9.4, 10.4, 22.6, 18, lit=.24)
    for x in (12.4, 16, 19.6):
        i.line(EMBER, 1.2, (x, 11.4), (x, 17), lit=-.3, cut=False)


@graft("wildfire", "ember")
def _(i):
    # A clipped hedge, well alight at one end and curious about the other.
    i.flame(23.6, 17, 14, lean=-1.4).flame(17, 16.4, 9)
    i.rect(LEAF, 4, 15.4, 28, 27.4, lit=.04)
    for x, y in ((8, 19), (14, 23), (11, 25), (19, 19.4), (7, 24)):
        i.oval(LEAF, x, y, 1.4, lit=.35, cut=False)
    i.poly(EMBER, (21, 15.4), (28, 15.4), (28, 25), (25.4, 20.4), (23.6, 22), lit=.15)


@graft("phoenix_down", "ember")
def _(i):
    # Cut down to a stump. It has come up again.
    i.poly(SOIL, (3.6, 29), (6, 24.4), (26, 24.4), (28.4, 29), lit=.15)
    i.rect(CARD, 9.4, 18, 22.6, 26, lit=-.05).oval(CARD, 16, 18, 6.6, 2.4, lit=.25)
    i.line(LEAF, 2.6, (16, 18), (16, 9), lit=.2).leaf(LEAF, 16, 14, 10, -58, lit=.2).leaf(LEAF, 16, 14, 10, 58, lit=.1)
    i.flame(16, 10.6, 10.6)


# ---------------------------------------------------------------- Coolant grafts: cold air, ice and appliances

@graft("rime_edge", "frost")
def _(i):
    # A draught, under a door.
    i.cord(FROST, ((5, 11.6), (18, 11.6), (22.4, 8), (18.6, 5.4), (16, 8)), 2.8, lit=.24)
    i.cord(FROST, ((4, 17), (24, 17), (28, 13.4), (24.6, 11)), 2.8, lit=.3)
    i.cord(FROST, ((6, 22.4), (17, 22.4), (21, 25.6), (17.6, 28), (15, 26)), 2.8, lit=.2)


@graft("brittle", "frost")
def _(i):
    # A leaf, snapped clean through.
    i.move(dx=-1.4, dy=1.8, turn=-10).poly(FROST, (16, 30), (9, 25), (7, 18), (12, 20), (16, 16.6), (21, 19.6), (25, 17), (23, 25), lit=.24).line(FROST, 1.6, (16, 29), (16, 18), lit=-.25, cut=False).home()
    i.move(dx=2.4, dy=-1.4, turn=14).poly(FROST, (7, 15.4), (12, 17.4), (16, 14), (21, 17), (25, 14), (22.4, 7), (16, 1.6), (9.6, 7), lit=.32).line(FROST, 1.6, (16, 14.4), (16, 4), lit=-.2, cut=False).home()


@graft("permafrost", "frost")
def _(i):
    # A fridge. The magnet says somebody loves it.
    i.rect(FROST, 8, 2.6, 24, 29, lit=.24).line(FROST, 1.4, (8, 11.6), (24, 11.6), lit=-.42, cut=False)
    i.line(STEEL, 1.8, (21, 5.4), (21, 9.4), lit=-.15, cut=False).line(STEEL, 1.8, (21, 14), (21, 20.4), lit=-.15, cut=False)
    i.heart(RED, 13, 17.4, .26).flake(FROST, 13, 7, 3, 1.2, barbs=False, lit=-.3)


@graft("glacial_shell", "frost")
def _(i):
    # A padded coat with nobody in it.
    i.poly(BLUE, (12, 7), (2, 18), (6.6, 23), (13, 16), lit=.2).poly(BLUE, (20, 7), (30, 18), (25.4, 23), (19, 16), lit=.05)
    i.poly(BLUE, (10.4, 7), (21.6, 7), (23.4, 28.6), (8.6, 28.6), lit=.12)
    i.line(PAPER, 2.6, (9.4, 28), (22.6, 28), lit=.15).line(PAPER, 2.2, (16, 9), (16, 27), lit=.1, cut=False)
    i.blob(PAPER, (8.4, 6), (16, 1.6), (23.6, 6), (21, 10.6), (16, 12.4), (11, 10.6), lit=.16).oval(BLACK, 16, 6.6, 3.2, 2.4, flat=True, cut=False)


@graft("hoarfrost_step", "frost")
def _(i):
    # Where somebody's feet went from under them.
    i.cord(FROST, ((3, 29), (11, 24), (9, 19), (17, 14.6)), (4.4, 4, 3.4, 2.6), lit=.34)
    i.move(turn=38, cx=20, cy=11).blob(RED, (15, 2), (20.4, 2), (21, 8.4), (28, 10), (28.6, 14.4), (15, 14.4), lit=.12).rect(PAPER, 14.4, 13.6, 28.8, 16.8, lit=.15)


@graft("shatter", "frost")
def _(i):
    i.rect(COPPER, 1.6, 12, 12, 20, lit=.1).rect(COPPER, 20, 12, 30.4, 20)
    i.rect(COPPER, 10, 10.4, 13, 21.6, lit=.2).rect(COPPER, 19, 10.4, 22, 21.6, lit=.1)
    for a, l in ((-90, 13), (-58, 11), (-122, 11), (90, 13), (58, 11), (122, 11)):
        c, s = math.cos(math.radians(a)), math.sin(math.radians(a))
        i.poly(FROST, (16 + c * l, 16 + s * l), (16 - s * 2.8 + c * 3, 16 + c * 2.8 + s * 3), (16 + s * 2.8 + c * 3, 16 - c * 2.8 + s * 3), lit=.32)
    i.oval(FROST, 16, 16, 3.6, lit=.4)


@graft("cold_snap", "frost")
def _(i):
    # The ninth tick on the engineer's sheet.
    i.rect(PAPER, 7, 5, 25, 29, lit=.1).rect(STEEL, 12, 2.6, 20, 7, lit=.15)
    for k in range(8):
        x, y = 10.4 + (k % 4) * 3.8, 10.6 + (k // 4) * 5
        i.rect(STEEL, x - 1.1, y - 1.1, x + 1.1, y + 1.1, lit=-.25, cut=False)
    i.line(FROST, 3.4, (11, 22), (15, 26.4), (28, 13), lit=.12)


@graft("absolute_zero", "frost")
def _(i):
    # A sign on a string, iced over.
    i.line(STEEL, 1.4, (16, 3), (7, 11)).line(STEEL, 1.4, (16, 3), (25, 11))
    i.rect(FROST, 3, 10.4, 29, 22, lit=.26)
    for x, h in ((5, 5), (9, 8), (13.4, 4.4), (18, 9), (22.4, 5), (26.6, 7)):
        i.poly(FROST, (x - 2, 21.6), (x + 2, 21.6), (x, 21.6 + h), lit=.3, cut=False)
    i.line(FROST, 2.2, (10.6, 13), (21.4, 19.6), lit=-.45, cut=False).line(FROST, 2.2, (21.4, 13), (10.6, 19.6), lit=-.45, cut=False)


# ---------------------------------------------------------------- Current grafts: wiring nobody has signed off

@graft("static_charge", "storm")
def _(i):
    # The plug is not quite in.
    i.cord(DARK, ((3, 29), (9, 28), (9, 23)), 3, lit=.45)
    i.move(turn=45, cx=14, cy=18).rect(PAPER, 7.6, 16, 20.4, 25, lit=.14).rect(STEEL, 9.2, 9.4, 12.2, 16, lit=.25).rect(STEEL, 15.8, 9.4, 18.8, 16, lit=.2).home()
    i.zap(STORM, 25.4, 1, 13.4, lit=.35)


@graft("conductor", "storm")
def _(i):
    # The bill, rising.
    for x, h in ((7.4, 5), (13.2, 9), (19, 14)):
        i.rect(STORM, x - 2.2, 26 - h, x + 2.2, 26, lit=.12)
    i.zap(STORM, 25, 3, 21, lit=.32)


@graft("tailwind", "storm")
def _(i):
    # A moving walkway, with the arrows it runs on.
    i.poly(DARK, (6, 26), (12, 9), (20, 9), (26, 26), lit=.12)
    for x0, x1 in ((3.6, 11), (28.4, 21)):
        i.line(STEEL, (3.2, 2), (x0, 26), (x1, 8), lit=.15)
    for y, w in ((23.6, 6.4), (17.4, 5), (12, 3.6)):
        i.line(STORM, w * .52, (16 - w, y + w * .5), (16, y - w * .4), (16 + w, y + w * .5), lit=.28)


@graft("quickened", "storm")
def _(i):
    # A bicycle lamp's dynamo: a wheel, and what comes off it.
    i.ring(STEEL, 14, 18, 8.4, 3.2, lit=.12)
    for a in (0, 60, 120):
        c, s = math.cos(math.radians(a)) * 7, math.sin(math.radians(a)) * 7
        i.line(STEEL, 1, (14 - c, 18 - s), (14 + c, 18 + s), lit=.1, cut=False)
    i.oval(STEEL, 14, 18, 2, lit=.3)
    i.zap(STORM, 24, 2.6, 15, lit=.35)


@graft("arc_reach", "storm")
def _(i):
    # Sockets on a lead, and what comes out of them.
    i.cord(DARK, ((1.4, 25), (6, 31), (10, 25)), 3, lit=.45)
    i.move(turn=-45).rect(PAPER, 5.4, 9.4, 26.6, 22.6, lit=.16)
    for x in (11, 21):
        i.rect(DARK, x - 2.8, 12.6, x + 2.8, 19.4, cut=False, lit=-.2)
    i.home().bolt(STORM, (20, 7), (24.4, 6.4), (23, 2), w=3.8, lit=.35).bolt(STORM, (24.6, 12), (28, 9), (31, 11), w=3.8, lit=.35)


@graft("thunderstep", "storm")
def _(i):
    # Two boot prints in a box marked on the floor, and the reason for the box.
    i.poly(GOLD, (4, 27.6), (9, 19), (23, 19), (28, 27.6)).poly(DARK, (7.6, 26), (10.6, 20.6), (21.4, 20.6), (24.4, 26), cut=False, lit=.1)
    i.oval(PAPER, 13, 23.4, 1.9, 2.2, lit=.1).oval(PAPER, 19, 23.4, 1.9, 2.2, lit=.1)
    i.zap(STORM, 17, .8, 21, lit=.35)


@graft("overload", "storm")
def _(i):
    # A glass fuse, burnt through.
    i.rect(FROST, 8, 11.4, 24, 20.6, lit=.18).rect(STEEL, 3, 10, 9, 22, lit=.2).rect(STEEL, 23, 10, 29, 22, lit=.1)
    i.line(DARK, 1.6, (9, 16), (13, 16), (14, 18), cut=False).line(DARK, 1.6, (23, 16), (19, 16), (18, 14), cut=False)
    i.poly(STORM, (16, 5), (17.6, 12.6), (22.6, 9), (19.4, 15.4), (25, 17.4), (18.8, 18.4), (19.6, 25.6), (15.6, 19.8), (11, 24), (12.8, 17.6), (7, 15.4), (13.2, 13.4), (11, 7.4), (15, 11.6), lit=.3)


@graft("stormlord", "storm")
def _(i):
    # A pylon that has put its arms out.
    i.poly(STEEL, (13.6, 3), (18.4, 3), (23.4, 29), (19.4, 29), (16, 20), (12.6, 29), (8.6, 29), lit=.12)
    i.line(STEEL, 2.4, (4, 9.6), (28, 9.6), lit=.2).line(STEEL, 2.2, (7, 15.4), (25, 15.4), lit=.1)
    for x, y in ((4.6, 11), (27.4, 11)):
        s = -1 if x < 16 else 1
        i.bolt(STORM, (x, y), (x + s * 1.6, y + 5), (x - s * 2, y + 7), (x + s * 1, y + 14), w=3.6, lit=.35)
    i.oval(STORM, 16, 5, 3.2, lit=.35).oval(BLACK, 16, 5, 1.2, flat=True, cut=False)


# ---------------------------------------------------------------- Sap grafts: given freely, by somebody

@graft("leech", "blood")
def _(i):
    # A drip stand.
    i.rect(FROST, 9.4, 4, 22.6, 17.4, lit=.18).poly(BLOOD, (9.4, 9.4), (22.6, 8.4), (22.6, 17.4), (9.4, 17.4), lit=.18, cut=False)
    i.rect(STEEL, 14, 1.4, 18, 4.4, lit=.2).line(STEEL, 1.8, (16, 17.6), (16, 21.4), lit=.2).drop(BLOOD, 16, 21, 9, lit=.24)


@graft("open_wounds", "blood")
def _(i):
    # A tap in a trunk.
    i.rect(CARD, 3.4, 3, 12.6, 30, lit=.02)
    for x in (6, 9.4):
        i.line(CARD, 1, (x, 4), (x - .4, 29), lit=-.3, cut=False)
    i.line(STEEL, 4, (12, 12), (22, 12), (23, 17), lit=.15).line(STEEL, 2.2, (18, 11), (18, 6.4), lit=.1).line(STEEL, 2.6, (14.6, 6), (21.4, 6), lit=.25)
    i.drop(BLOOD, 23, 18.4, 11.6, lit=.24)


@graft("transfusion", "blood")
def _(i):
    i.ring(PAPER, 23, 18, 4.4, 2.6, -80, 80, lit=.1)
    i.poly(PAPER, (5.4, 12.4), (22.6, 12.4), (21.4, 25), (18, 28), (10, 28), (6.6, 25), lit=.12).oval(BLOOD, 14, 12.6, 8, 2.4, lit=.05)
    for x in (10.6, 16.6):
        i.cord(PAPER, ((x, 9), (x + 1.8, 7), (x - 1, 4.6), (x + .6, 2)), 1.8, lit=.1)
    i.oval(CARD, 24.4, 26, 5.4, 3.6, lit=.18)
    for x in (22.6, 26):
        i.oval(CARD, x, 25.6, .8, lit=-.4, cut=False)


@graft("frenzy", "blood")
def _(i):
    # A lolly somebody has bitten.
    i.line(PAPER, 2.8, (16, 19), (16, 30.4), lit=.12).oval(PINK, 16, 12.6, 9.4, lit=.14)
    i.cord(PAPER, ((16, 12.6), (18.4, 10.6), (15.4, 8.4), (11.4, 11.4), (13.4, 17.4), (20.6, 17.6), (23, 11)), 2, lit=.2, cut=False)
    i.poly(BLOOD, (26.6, 5), (25, 10), (28, 10.4), (24, 17), (22.6, 11.6), (20, 11.4), lit=-.4, cut=False)


@graft("crimson_pact", "blood")
def _(i):
    i.move(turn=-10).rect(PAPER, 2.8, 8, 29.2, 25, lit=.14).rect(BLOOD, 2.8, 8, 29.2, 12, lit=.1, cut=False)
    i.heart(BLOOD, 10, 18.6, .42, lit=.05)
    for y, x in ((15.6, 26), (18.6, 24.4), (21.6, 22)):
        i.line(PAPER, 1.4, (17, y), (x, y), lit=-.5, cut=False)


@graft("last_stand", "blood")
def _(i):
    # One flower left on a plant that is otherwise dead.
    i.cord(CARD, ((16, 31), (15.4, 24), (16, 15)), 3.4, lit=.05).leaf(CARD, 15.6, 25, 9, 236, lit=.18).leaf(CARD, 15.8, 23, 9, 122, lit=.08)
    for k in range(5):
        i.move(turn=k * 72, cx=16, cy=11).oval(RED, 16, 5.4, 4.6, 5.4, lit=.2 if k in (0, 4, 1) else .04).home()
    i.oval(GOLD, 16, 11, 3.6, lit=.25)


@graft("hemorrhage", "blood")
def _(i):
    # One pipe, three taps.
    i.line(COPPER, 4.4, (4, 9), (28, 9), lit=.1).rect(COPPER, 13.4, 5.4, 18.6, 12.6, lit=.2)
    for x in (7, 16, 25):
        i.line(COPPER, 3.6, (x, 10), (x, 15.4), lit=.05).drop(BLOOD, x, 15.6, 11 if x != 16 else 14, lit=.24)


@graft("undying_rage", "blood")
def _(i):
    # A hospital bed with the covers thrown off.
    i.line(STEEL, 2.8, (4, 6), (4, 28), lit=.15).line(STEEL, 2.8, (28, 14), (28, 28), lit=.05)
    i.rect(PAPER, 4.6, 17, 27.6, 22.6, lit=.08).blob(PAPER, (5.4, 17), (6, 12.6), (11, 12), (13, 16.6), lit=.25)
    i.poly(BLOOD, (14, 17), (18, 12), (22, 15), (27, 9.4), (29.4, 17), (29.4, 25.4), (24, 23), (19, 26), (14.6, 22), lit=.14)
    i.line(STEEL, 1.8, (4, 25), (28, 25))


# ---------------------------------------------------------------- Spore grafts: it is already in the vents

@graft("hex", "void")
def _(i):
    # A hand with the first few coming through.
    for x0, y0, x1, y1 in ((10.6, 18, 9, 8.4), (14.8, 17, 14.4, 5.4), (19, 17, 19.6, 6.4), (22.6, 19, 24.6, 10.6)):
        i.line(SKIN, 3.8, (x0, y0), (x1, y1), lit=.08)
    i.line(SKIN, 4, (11, 24), (5.4, 18.4), lit=.1).blob(SKIN, (9, 17), (16, 15), (24, 17), (24, 24), (20, 29.4), (13, 29.4), (9, 24), cut=False, lit=.04)
    i.oval(VOID, 13.4, 21, 2.6, lit=.2).oval(VOID, 19.6, 24.4, 3.2, lit=.2).oval(VOID, 19.6, 11, 2, lit=.2)


@graft("assassinate", "void")
def _(i):
    # A bruised pear, and a finger's worth of dent.
    i.line(CARD, 2, (16.4, 8), (18, 3), lit=-.1).leaf(LEAF, 17, 6, 8, 70, lit=.15)
    i.blob(LEAF, (16, 7), (20, 11), (23.6, 19), (23, 26), (16, 29.4), (9, 26), (8.4, 19), (12, 11), lit=.24)
    i.oval(VOID, 18.4, 21, 4.6, lit=.02).oval(VOID, 18.4, 21, 2.2, lit=-.4, cut=False)


@graft("entropy", "void")
def _(i):
    # A capsule. The other half is spores.
    for x, y, r in ((8, 25, 2.4), (13, 28.6, 1.7), (5.4, 19.6, 1.5), (12, 22.6, 1.7)):
        i.oval(VOID, x, y, r, lit=.3)
    i.move(turn=45).line(PINK, 9.4, (16, 6), (16, 14), lit=.14).rect(PINK, 11.3, 13, 20.7, 16, cut=False, lit=.05).home()
    i.move(turn=45).poly(PAPER, (11.3, 16), (20.7, 16), (20.7, 21), (18, 19.4), (16, 22), (13.6, 19.6), (11.3, 21.6), lit=.15)


@graft("phase", "void")
def _(i):
    # A coat hanging in the air.
    i.ring(STEEL, 16, 4.4, 2.2, 1.6, 180, 400, lit=.2).line(STEEL, 1.8, (16, 6.6), (16, 9)).poly(VOID, (16, 7.4), (25, 12), (28, 23.6), (23.6, 24.4), (22.4, 18), (22.6, 29.6), (9.4, 29.6), (9.6, 18), (8.4, 24.4), (4, 23.6), (7, 12), lit=.22)
    i.poly(BLACK, (12.6, 10.4), (19.4, 10.4), (16, 17), flat=True, cut=False)
    for y in (20.4, 24.6):
        i.oval(PAPER, 16, y, 1.1, lit=.2, cut=False)


@graft("reaper", "void")
def _(i):
    # The clock they give you.
    i.poly(GOLD, (6, 30), (8.4, 11), (16, 4), (23.6, 11), (26, 30), lit=.08).ring(GOLD, 16, 5, 3, 2, 180, 360, lit=.2)
    i.oval(PAPER, 16, 18, 7, lit=.16).line(DARK, 1.9, (16, 18), (16, 13.4), cut=False).line(DARK, 1.9, (16, 18), (19.6, 20), cut=False)


@graft("null_field", "void")
def _(i):
    # A mask with a full filter.
    i.poly(DARK, (7, 8), (16, 5), (25, 8), (26, 19), (21, 26), (11, 26), (6, 19), lit=.34)
    for x in (11.4, 20.6):
        i.oval(VOID, x, 13, 3.8, 3.4, lit=.35)
    i.oval(STEEL, 16, 23, 5.6, lit=.12)
    for y in (20.6, 23, 25.4):
        i.line(DARK, 1.2, (12.4, y), (19.6, y), cut=False)


@graft("singularity", "void")
def _(i):
    # Everybody has come.
    for a in (0, 60, 120, 180, 240, 300):
        c, s = math.cos(math.radians(a)), math.sin(math.radians(a))
        i.shroom(VOID, 16 + c * 9.6, 11 + s * 8.6, 7.4, 8, lit=.28)
    i.shroom(PINK, 16, 9, 10.4, 12, dots=2, lit=.15)


@graft("echoes", "void")
def _(i):
    # Somebody at the letterbox, twice.
    i.rect(COPPER, 3.4, 9, 28.6, 23, lit=.14).rect(BLACK, 6.4, 12, 25.6, 20, flat=True, cut=False)
    for x in (11.6, 20.4):
        i.oval(PAPER, x, 16, 4, 3.4, lit=.25, cut=False).oval(VOID, x + .6, 16, 2.4, 2.6, cut=False).oval(BLACK, x + .6, 16, 1.2, flat=True, cut=False)


# ---------------------------------------------------------------- Bark grafts: the building, and those who joined it

@graft("ironhide", "stone")
def _(i):
    # A wall somebody has been built into. He looks well.
    for y in (8, 14.6, 21.2):
        for x in (0, 1, 2):
            o = 0 if y != 14.6 else 4
            i.rect(COPPER, 4 + x * 8.2 - o + 1, y - 2.4, 4 + x * 8.2 - o + 7.6, y + 3, lit=-.06, cut=False) if 3 < 4 + x * 8.2 - o + 1 else None
    i.rect(COPPER, 25.6, 12.2, 28.4, 17.6, lit=-.06, cut=False)
    i.blob(SKIN, (16, 7), (21, 10), (21.6, 17), (18.4, 23), (13.6, 23), (10.4, 17), (11, 10), lit=.14)
    for x in (13.4, 18.6):
        i.oval(BLACK, x, 14.4, 1.3, flat=True, cut=False)
    i.line(BLACK, 1.2, (13.8, 19.4), (18.2, 19.4), flat=True, cut=False)


@graft("bramble", "stone")
def _(i):
    i.cord(LEAF, ((3, 25), (10, 12), (17, 21), (22, 9), (29, 14)), 4, lit=.1)
    for x, y, a in ((7, 16.6, -50), (12.4, 14.4, 40), (16.6, 21.4, 170), (19.6, 14.4, -70), (24, 8.6, 20), (6, 23.6, 130), (22.4, 14, 120)):
        i.leaf(PAPER, x, y, 7, a, wide=.62, rib=False, lit=.16)


@graft("vitality", "stone")
def _(i):
    # The pencil marks were on the wrong side of the door.
    i.rect(CARD, 5.4, 3, 11.4, 29.4, lit=.2)
    for k, y in enumerate((8, 12, 16, 20, 24)):
        i.line(DARK, 1.3, (5.6, y), (9.6 if k % 2 else 8, y), cut=False)
    i.line(LEAF, 3, (20, 29.6), (20, 12), lit=.12).leaf(LEAF, 20, 24, 8.6, 62, lit=.12).leaf(LEAF, 20, 19, 8.6, -58, lit=.2)
    i.arrowhead(LEAF, 20, 2, 11, 0, lit=.25)


@graft("aftershock", "stone")
def _(i):
    # A house going down on one side.
    i.poly(SOIL, (2, 25), (13, 25), (16, 22), (19, 29), (30, 27), (30, 30.6), (2, 30.6), lit=.15)
    i.move(turn=17, cx=16, cy=18).rect(PAPER, 9, 13.4, 23, 25.6, lit=.12).poly(RED, (6.4, 14.4), (16, 4.4), (25.6, 14.4), lit=.1)
    i.rect(DARK, 14, 18.4, 18, 25.6, cut=False).home()


@graft("bastion", "stone")
def _(i):
    # Two boots that have taken root.
    for x, l in ((10.2, .16), (21.8, .04)):
        i.poly(LEAF, (x - 4, 4), (x + 3, 4), (x + 3, 13.6), (x + 7, 16), (x + 7, 20), (x - 4, 20), lit=l) if x > 16 else i.poly(LEAF, (x - 3, 4), (x + 4, 4), (x + 4, 20), (x - 7, 20), (x - 7, 16), (x - 3, 13.6), lit=l)
        for a, b in ((-4, -6.4), (0, .6), (4, 6)):
            i.line(PAPER, (2.6, .8), (x + a * .9, 20), (x + b, 29.4), lit=.02)


@graft("avalanche", "stone")
def _(i):
    # A log, end on. The rings go all the way in to something.
    i.oval(CARD, 16, 16, 12, lit=-.12).oval(CARD, 16, 16, 9.8, lit=.24, cut=False)
    i.ring(CARD, 16, 16, 7, 1.4, lit=-.15, cut=False)
    i.heart(RED, 16, 16, .42, lit=.15)


@graft("retaliate", "stone")
def _(i):
    # A door. It knocks back.
    i.rect(CARD, 6, 3, 21, 30, lit=.1).rect(CARD, 9, 6, 18, 14, lit=-.25, cut=False).rect(CARD, 9, 18.6, 18, 27, lit=-.25, cut=False)
    i.line(CARD, 4.4, (13.4, 16), (20, 16), lit=.25)
    i.blob(CARD, (19, 11.4), (24.6, 10.4), (29.4, 12.4), (29.4, 20), (24.6, 21.8), (19, 20.6), lit=.32)
    for y in (13.4, 16, 18.6):
        i.line(CARD, 1.1, (24.6, y), (29.6, y), lit=-.2, cut=False)


@graft("colossus", "stone")
def _(i):
    # Protected. It has a plaque, and it has noticed you reading it.
    i.poly(STEEL, (2.4, 11), (16, 2.6), (29.6, 11), lit=.24)
    for x in (6.4, 12.8, 19.2, 25.6):
        i.rect(STEEL, x - 2, 12, x + 2, 25, lit=.12)
    i.rect(STEEL, 2.4, 25, 29.6, 29.4, lit=.18)
    i.oval(PAPER, 16, 8, 3.4, 2.6, lit=.3).oval(BLACK, 16, 8, 1.3, flat=True, cut=False)


# ---------------------------------------------------------------- hybrids

@graft("thermal_shock", "ember", "frost")
def _(i):
    # Both on at once.
    i.line(STEEL, 5.6, (16, 9), (16, 18), lit=.14).line(STEEL, 4, (7, 11), (25, 11), lit=.2)
    i.oval(RED, 6.6, 9, 4.8, lit=.14).oval(BLUE, 25.4, 9, 4.8, lit=.14)
    i.drop(EMBER, 12.6, 18.6, 11, lit=.24).drop(FROST, 20, 19.4, 11, lit=.3)


@graft("plasma", "ember", "storm")
def _(i):
    # A wall socket, well alight.
    i.flame(16, 14, 13)
    i.rect(PAPER, 6, 11, 26, 28.4, lit=.14)
    for x in (12, 20):
        i.rect(DARK, x - 1.5, 15, x + 1.5, 20, cut=False, lit=-.2)
    i.oval(DARK, 16, 24, 1.9, cut=False, lit=-.2).poly(DARK, (6, 11), (13, 11), (10, 14.6), (6, 17), lit=-.1, cut=False)


@graft("superconductor", "frost", "storm")
def _(i):
    i.rect(PAPER, 6, 10.4, 26, 26, lit=.12)
    for x in (12, 20):
        i.rect(DARK, x - 1.5, 13.4, x + 1.5, 18, cut=False, lit=-.2)
    i.drop(FROST, 10, 16, 14, lit=.3).drop(FROST, 18.6, 21, 10, lit=.24).zap(STORM, 23, 1.4, 14, lit=.35)


@graft("boiling_blood", "ember", "blood")
def _(i):
    # A leaf in the sun, with a pulse.
    i.oval(EMBER, 8.4, 8, 5.4, lit=.3)
    i.leaf(LEAF, 7, 29, 26, 45, wide=.62, rib=False, lit=.12)
    i.line(BLOOD, (2.6, 1.2), (7, 29), (22, 13.6), lit=.1, cut=False).line(BLOOD, 1.4, (12, 23.6), (11.4, 16.6), lit=.1, cut=False).line(BLOOD, 1.4, (15.6, 20), (22.6, 20.4), lit=.1, cut=False)


@graft("grave_pact", "void", "blood")
def _(i):
    # The food waste bin. Something has been scraped into it.
    i.poly(LEAF, (7, 11), (25, 11), (23, 29.6), (9, 29.6), lit=.02).move(turn=-14, cx=8, cy=9).rect(LEAF, 5.4, 6, 27, 10, lit=.2).home()
    i.heart(BLOOD, 16, 20, .56, lit=.2)
    i.line(BLOOD, 2, (17.4, 14), (19.6, 11), lit=.1)


@graft("event_horizon", "void", "storm")
def _(i):
    # It has excellent reception.
    i.shroom(VOID, 16, 10.6, 17, 20, dots=3, lit=.24)
    for r in (6, 10.4):
        i.ring(STORM, 16, 11, r, 2.2, 222, 318, lit=.32)


@graft("obsidian_skin", "ember", "stone")
def _(i):
    i.flame(7.4, 28, 17, lean=-1).flame(25, 28, 14, lean=1)
    i.rect(STEEL, 8.6, 3.4, 23.4, 29.6, lit=.08).rect(FROST, 12, 7, 20, 13, lit=.2)
    i.rect(RED, 8.6, 17, 23.4, 20.6, lit=.15)


@graft("glacier", "frost", "stone")
def _(i):
    # A roof with a good thick roll of something under it.
    i.poly(CARD, (.6, 17), (16, 3), (31.4, 17), (28, 19.4), (16, 8.4), (4, 19.4), lit=.18)
    i.poly(PINK, (6.4, 20.4), (16, 11.6), (25.6, 20.4), (25.6, 28), (6.4, 28), lit=.16)
    for x in (10, 14, 18, 22):
        i.line(PINK, 1.4, (x, 18.4), (x + .6, 27.4), lit=-.24, cut=False, clip=True)


@graft("blood_moon", "blood", "frost")
def _(i):
    # Held against it. It is not helping.
    i.blob(FROST, (7, 11), (13, 7), (24, 8), (27, 16), (24, 25.4), (13, 26.4), (5.4, 20), lit=.26)
    i.rect(PAPER, 14.4, 12.6, 19.6, 21.6, lit=.12, cut=False).line(FROST, 1.2, (8, 13), (12, 10), lit=.42, cut=False)
    i.rect(RED, 15.4, 10.6, 18.6, 23.4, cut=False, lit=.1).rect(RED, 10.6, 15.4, 23.4, 18.6, cut=False, lit=.1).rect(STEEL, 14, 3.6, 19, 8, lit=.15)


@graft("rolling_thunder", "storm", "stone")
def _(i):
    # Somebody has found it with a spade.
    i.poly(SOIL, (2, 17), (30, 15), (30, 30), (2, 30), lit=.08)
    i.cord(STORM, ((3, 25), (11, 22), (17, 26.4), (29, 23)), 3.6, lit=.2)
    i.move(turn=14, cx=17, cy=22).line(CARD, 2.8, (17, 1.6), (17, 13), lit=.15).line(CARD, 2.8, (13.4, 1.4), (20.6, 1.4), lit=.2).poly(STEEL, (12, 12), (22, 12), (22, 20), (17, 25), (12, 20), lit=.18).home()
    i.poly(STORM, (15, 20), (18, 24), (23.4, 21), (20.4, 25.6), (24, 29), (18, 28), (15, 31.4), (13.6, 27), (9, 27.4), (12.4, 24), lit=.35)


@graft("tenebrae", "ember", "void")
def _(i):
    # A thermometer that would like you to lie down.
    i.move(turn=32).line(PAPER, 7.4, (16, 3.4), (16, 22), lit=.15).oval(PAPER, 16, 25, 6, lit=.1, cut=False)
    i.line(RED, 3, (16, 6), (16, 23), lit=.1, cut=False).oval(RED, 16, 25, 4, lit=.12, cut=False).home()
    for x, y in ((24, 21), (27, 26), (21, 27)):
        i.oval(VOID, x, y, 2.2, lit=.3)


@graft("night_watch", "frost", "void")
def _(i):
    # Whatever is behind the milk.
    i.rect(FROST, 4, 3, 28, 29, lit=.2).rect(BLACK, 7, 6, 25, 26, flat=True, cut=False)
    i.rect(FROST, 7, 20.4, 25, 22, lit=.1, cut=False)
    for x, y in ((12, 13), (20, 13)):
        i.oval(VOID, x, y, 3.2, 3.6, lit=.35, cut=False).oval(BLACK, x, y, 1.2, 2.6, flat=True, cut=False)
    i.rect(PAPER, 8.4, 15.4, 12.6, 20.4, lit=.18)


@graft("struck_rope", "storm", "blood")
def _(i):
    # A line on a family tree.
    i.line(STORM, 2.8, (16, 9), (16, 18), lit=.3).line(STORM, 2.8, (8, 24), (8, 17), (24, 17), (24, 24), lit=.3)
    for x, y, r in ((16, 7, SKIN), (8, 25, SKIN), (24, 25, RED)):
        i.oval(r, x, y, 5, lit=.14)
        for d in (-1.8, 1.8):
            i.oval(BLACK, x + d, y - .4, .9, flat=True, cut=False)


@graft("anchorite", "void", "stone")
def _(i):
    # An armchair that has finished with whoever was in it.
    i.blob(RED, (9, 14), (9, 5.4), (16, 3.4), (23, 5.4), (23, 14), (23, 22), (9, 22), lit=.05)
    i.rect(RED, 9, 18, 23, 26, lit=.18).rect(RED, 4.4, 14, 10, 28.4, lit=.1).rect(RED, 22, 14, 27.6, 28.4, lit=-.02)
    i.shroom(VOID, 13.4, 10.4, 6.4, 8, lit=.32).shroom(VOID, 18.6, 12, 6, 7, lit=.28)


@graft("blood_mortar", "blood", "stone")
def _(i):
    # A plaster on a crack.
    i.line(BLACK, (1.6, 2.6, 2.6, 1.4), (22, 3), (16, 10), (19, 19), (11, 30), flat=True)
    i.move(turn=-38).line(CARD, 10, (6, 16), (26, 16), lit=.22).rect(PAPER, 11.4, 11.6, 20.6, 20.4, lit=.12, cut=False)
    for x, y in ((6.4, 14), (6.4, 18), (25.6, 14), (25.6, 18)):
        i.oval(CARD, x, y, .9, lit=-.35, cut=False)


# ---------------------------------------------------------------- lost property: what people had with them. Some of it has gone on without them

@icon("relic/whetstone")
def _(i):
    i.poly(CARD, (3, 1.4), (12, 1.4), (12, 31), (3, 31), lit=.12).poly(CARD, (12, 1.4), (15.4, 3), (15.4, 31), (12, 31), lit=-.25)
    for k, y in enumerate((26, 21.6, 17.4, 12, 5)):
        i.line(DARK, 1.6, (3.4, y), (9 if k != 4 else 11, y), cut=False)
    i.line(RED, 2.6, (18, 5), (27, 5), lit=.1).arrowhead(RED, 16, 5, 6, 270, lit=.1)
    for y in (12, 17.4, 21.6, 26):
        i.line(PAPER, 2.2, (19, y), (26 if y != 17.4 else 23, y), lit=.05)


@icon("relic/lucky_coin")
def _(i):
    i.move(turn=-12).poly(PINK, (2, 7), (30, 7), (30, 13), (28, 16), (30, 19), (30, 25), (2, 25), (2, 19), (4, 16), (2, 13), lit=.12)
    for x, y in ((9, 13), (16, 13), (23, 13), (12.4, 20), (19.6, 20)):
        i.oval(PAPER, x, y, 2.8, lit=.2, cut=False).oval(RED, x, y, 1.3, cut=False)


@icon("relic/old_boots")
def _(i):
    for dx, dy, l in ((-1, -8, -.12), (0, 5, .08)):
        i.move(dx=dx, dy=dy)
        i.blob(BLUE, (4, 12), (9, 9.6), (13, 13.4), (19, 14), (28, 18), (29.6, 22), (4, 22.4), lit=l)
        i.rect(PAPER, 3.4, 21, 30, 24.4, lit=l + .1)
        i.line(PAPER, 1.4, (13.6, 15), (12.4, 18.6), lit=.2, cut=False).line(PAPER, 1.4, (17, 15.6), (15.8, 19), lit=.2, cut=False).line(PAPER, 1.6, (22, 18), (27, 20.4), lit=.1, cut=False)
    i.home()


@icon("relic/rabbit_foot")
def _(i):
    i.ring(RED, 16, 12, 12.4, 4, ry=9, lit=.05).rect(STEEL, 12.6, 1, 19.4, 6.4, lit=.25)
    i.oval(GOLD, 16, 24.4, 6.6, lit=.14).oval(BLACK, 14, 23.6, 1.3, flat=True, cut=False).oval(BLACK, 18, 23.6, 1.3, flat=True, cut=False)
    i.poly(GOLD, (10.4, 21), (10.4, 15.6), (15, 18.6), lit=.1).poly(GOLD, (21.6, 21), (21.6, 15.6), (17, 18.6), lit=.02)


@icon("relic/hearty_stew")
def _(i):
    i.ring(STEEL, 16, 9, 5.4, 2.4, 180, 360)
    i.rect(RED, 2.4, 9, 29.6, 29, lit=.06).rect(RED, 2.4, 15, 29.6, 16.4, lit=-.4, cut=False)
    i.rect(STEEL, 13, 13.4, 19, 18.6, lit=.2)
    i.leaf(LEAF, 24, 9.4, 9, 24, lit=.12).leaf(LEAF, 22, 10, 7, -30, lit=.2)
    i.heart(PAPER, 9, 23.4, .3, lit=.14)


@icon("relic/hunters_lens")
def _(i):
    for x in (9, 23):
        i.poly(DARK, (x - 4, 3), (x + 4, 3), (x + 7, 20), (x - 7, 20), lit=.3)
    i.rect(DARK, 12.4, 8, 19.6, 16, lit=.42)
    for x in (9, 23):
        i.oval(DARK, x, 22, 8, lit=.38).oval(LEAF, x, 22, 5.4, lit=.12, cut=False).oval(BLACK, x, 22, 1.9, 4, flat=True, cut=False)


@icon("relic/spiked_collar")
def _(i):
    # Inside out, and all points.
    i.line(DARK, 2.4, (16, 14), (16, 28), lit=.3).ring(CARD, 13, 27.4, 3, 2.6, 0, 180, lit=.1)
    i.poly(BLUE, (1, 5), (8, 9), (11, 2), (16, 8), (21, 2), (24, 9), (31, 5), (25, 16.4), (20, 14.4), (16, 18), (12, 14.4), (7, 16.4), lit=.08)
    for x, y in ((1, 5), (11, 2), (21, 2), (31, 5)):
        i.line(STEEL, (.8, 1.8), (x, y), (16, 16), lit=.2, cut=False)


@icon("relic/sand_glass")
def _(i):
    # A white egg with a dial round its middle, cracked from the inside.
    i.blob(PAPER, (16, 1.6), (24, 8), (27, 18), (23, 27.4), (16, 30.4), (9, 27.4), (5, 18), (8, 8), lit=.12)
    i.poly(RED, (5, 17), (27, 17), (26, 23.4), (6, 23.4), lit=.1, cut=False)
    for x in (9, 12.6, 16, 19.6, 23):
        i.line(PAPER, 1.2, (x, 18.6), (x, 21.6), lit=.25, cut=False)
    i.line(BLACK, 1.8, (12, 3.6), (14.6, 8), (18.4, 6.4), (20, 11.4), (23.6, 10.4), flat=True, cut=False).oval(LEAF, 17, 9.6, 1.6, lit=.3, cut=False)


@icon("relic/bandage")
def _(i):
    i.move(turn=-40).line(LEAF, 11, (6.4, 16), (25.6, 16), lit=.16).rect(PAPER, 11, 11, 21, 21, lit=.12, cut=False)
    # One dinosaur.
    i.poly(LEAF, (12, 20), (12.4, 16), (15.6, 15), (17, 12), (20, 12), (20, 14.4), (18.4, 14.8), (18, 20), lit=-.12, cut=False)


@icon("relic/field_rations")
def _(i):
    i.move(turn=8).poly(PAPER, (2, 7), (30, 7), (30, 25), (2, 25), lit=.14).rect(LEAF, 2, 7, 30, 11.4, lit=-.02, cut=False)
    for x in (9.4, 11.4, 13.4):
        i.line(STEEL, 1.2, (x, 13), (x, 16.6), lit=-.2, cut=False)
    i.line(STEEL, 2, (11.4, 16.4), (11.4, 23), lit=-.2, cut=False).oval(STEEL, 20.6, 15.4, 2.6, 3, lit=-.2, cut=False).line(STEEL, 2, (20.6, 17), (20.6, 23), lit=-.2, cut=False)


@icon("relic/giant_slayer")
def _(i):
    # The pen went through the paper in several places.
    i.rect(PAPER, 2, 6, 30, 27, lit=.12).poly(PAPER, (2, 6), (30, 6), (16, 18.6), lit=.24)
    i.oval(RED, 16, 18, 5.4, lit=.05)
    i.line(PAPER, 2.2, (16, 14.6), (16, 18.4), lit=.3, cut=False).oval(PAPER, 16, 21, 1.3, lit=.3, cut=False)


@icon("relic/winged_sandals")
def _(i):
    i.blob(PINK, (6, 3), (14, 3), (15.4, 11), (25, 13.4), (28.4, 20), (5, 20.4), lit=.12)
    i.line(PAPER, 1.6, (14, 8), (18, 7), lit=.2).line(PAPER, 1.6, (15.4, 11.4), (19.4, 9.8), lit=.2)
    i.rect(STEEL, 4, 19.6, 29.4, 23, lit=.12)
    for x in (9, 24.4):
        i.oval(BLUE, x, 26.4, 4.6, lit=.12).oval(PAPER, x, 26.4, 1.6, cut=False)


@icon("relic/wide_prism")
def _(i):
    i.poly(PAPER, (5, 11.4), (22, 3), (22, 26), (5, 19), lit=.12).rect(RED, 2.4, 10.4, 8, 20, lit=.08)
    i.line(RED, 3.4, (11, 21), (13, 29), lit=.05).oval(RED, 22, 14.6, 4, 12, lit=.02).oval(BLACK, 22.4, 14.6, 2, 9, flat=True, cut=False)
    for y0, y1 in ((8, 5), (15, 15), (21, 24)):
        i.line(GOLD, 2.2, (28, y0), (31, y1), lit=.2)


@icon("relic/war_drum")
def _(i):
    i.rect(RED, 8, 2, 20, 8, lit=.12)
    i.poly(STEEL, (9, 8), (19, 8), (22, 12), (22, 30.4), (6, 30.4), (6, 12), lit=.12)
    i.rect(RED, 6, 15, 22, 25, lit=-.02, cut=False).line(PAPER, 2, (6, 18), (22, 18), cut=False, clip=True).line(PAPER, 2, (6, 22), (22, 22), cut=False, clip=True)
    i.cord(PAPER, ((26, 14), (28.6, 11), (25, 7.4), (28, 3)), 2.4, lit=.1)


@icon("relic/opening_gambit")
def _(i):
    i.move(turn=-8).rect(PAPER, 2, 7, 30, 26, lit=.16).rect(DARK, 5, 10, 14, 19.4, lit=.05, cut=False)
    i.leaf(LEAF, 9.4, 19, 8.6, -28, lit=.2, cut=False).leaf(LEAF, 9.4, 19, 8.6, 30, lit=.05, cut=False)
    for y, x in ((11.6, 27), (15.4, 24), (22.6, 27)):
        i.line(PAPER, 1.6, (17 if y < 20 else 5.4, y), (x, y), lit=-.45, cut=False)


@icon("relic/momentum_core")
def _(i):
    i.rect(BLUE, 3, 2, 29, 30, lit=-.02).rect(PAPER, 6, 5, 26, 21, lit=.14, cut=False)
    # The number 9, or something like it.
    i.rect(RED, 8, 8, 24, 16.4, lit=.05, cut=False).rect(FROST, 9.6, 9.4, 14.4, 12.6, lit=.2, cut=False).rect(FROST, 17.6, 9.4, 22.4, 12.6, lit=.2, cut=False)
    for x in (11.6, 20.4):
        i.oval(DARK, x, 17, 2.2, cut=False)
    i.line(PAPER, 2, (7, 25.4), (25, 25.4), lit=.1, cut=False)


@icon("relic/soul_jar")
def _(i):
    i.rect(CARD, 2, 5, 30, 27, lit=.22)
    for k in range(10):
        x, y = 5.8 + (k % 5) * 5.1, 12 + (k // 5) * 8.4
        i.oval(LEAF if k < 9 else CARD, x, y, 2.3, lit=-.05 if k < 9 else -.18, cut=False)
    i.oval(PAPER, 26.2, 20.4, 1.2, lit=.1, cut=False)


@icon("relic/merchants_seal")
def _(i):
    i.line(BLUE, 2.4, (9, 0), (15, 8), lit=.05).line(BLUE, 2.4, (23, 0), (17, 8), lit=-.05).rect(STEEL, 13, 6, 19, 10, lit=.25)
    i.rect(PAPER, 5, 9.4, 27, 31, lit=.16).rect(FROST, 9.4, 12.6, 22.6, 23.4, lit=-.1, cut=False)
    i.poly(SKIN, (11, 23.4), (13, 19.6), (19, 19.6), (21, 23.4), lit=.05, cut=False).oval(SKIN, 16, 17.4, 3.4, 3.8, lit=.12, cut=False)
    i.oval(BLACK, 14.6, 17, .9, flat=True, cut=False).line(BLACK, 1.2, (16.8, 17), (18.4, 17), flat=True, cut=False)
    i.line(RED, 2.4, (9, 27.4), (23, 27.4), cut=False)


@icon("relic/mirror_shard")
def _(i):
    i.move(turn=40).line(CARD, 4.4, (16, 20), (16, 32), lit=.05).oval(RED, 16, 10, 9.4, 11, lit=.08).oval(PAPER, 16, 10, 6.6, 8.2, lit=.2, cut=False)
    for d in (-3.2, 0, 3.2):
        i.line(DARK, .9, (16 + d, 2), (16 + d, 18), lit=.3, cut=False, clip=True).line(DARK, .9, (9.6, 10 + d * 1.3), (22.4, 10 + d * 1.3), lit=.3, cut=False, clip=True)
    i.home().oval(LEAF, 7, 9, 4.4, lit=.32)


@icon("relic/adrenal_gland")
def _(i):
    # The last colour they send them in.
    i.poly(RED, (5, 1.6), (27, 1.6), (27, 30), (23.4, 27.4), (19.6, 30.4), (16, 27.4), (12.4, 30.4), (8.6, 27.4), (5, 30), lit=.08)
    i.rect(PAPER, 8.4, 5, 23.6, 14, lit=.16, cut=False).oval(EMBER, 16, 13, 4, 4, lit=.1, cut=False).rect(PAPER, 8.4, 13.6, 23.6, 15, lit=-.3, cut=False).rect(RED, 8.4, 15, 23.6, 18, lit=.05, cut=False)
    i.line(PAPER, 1.8, (9, 20), (23, 20), lit=.1, cut=False).line(PAPER, 1.8, (9, 24), (18, 24), lit=.1, cut=False)


@icon("relic/vampire_fang")
def _(i):
    i.poly(PINK, (2, 24), (8, 18.6), (24, 18.6), (30, 24), (25, 30.6), (7, 30.6), lit=.05)
    i.blob(PAPER, (7.4, 7), (12, 3), (16, 5), (20, 3), (24.6, 7), (23.4, 15), (21.4, 25), (18.4, 24), (16, 17.4), (13.6, 24), (10.6, 25), (8.6, 15), lit=.16)
    i.oval(BLOOD, 11.2, 23.6, 1.6, 2, lit=.1, cut=False).oval(BLOOD, 20.8, 23.6, 1.6, 2, lit=.1, cut=False)


@icon("relic/executioners_hood")
def _(i):
    i.line(RED, 3, (4, 26), (12, 29), (28, 25), lit=.1)
    i.move(turn=48).rect(RED, 12.4, 2, 19.6, 23, lit=.1).rect(STEEL, 12.4, 5.4, 19.6, 8, lit=.25, cut=False).poly(PAPER, (12.4, 23), (19.6, 23), (16, 31), lit=.12).poly(DARK, (14.6, 28), (17.4, 28), (16, 31), cut=False)


@icon("relic/twin_souls")
def _(i):
    i.move(turn=6).rect(PAPER, 9.6, .6, 22.4, 31.4, lit=.18)
    for k in range(4):
        y = 2.2 + k * 7.2
        i.rect(BLUE, 11.4, y, 20.6, y + 6, lit=-.1, cut=False)
        if k != 2:
            i.oval(SKIN, 16, y + 2.8, 2.1, 2.3, lit=.15, cut=False).rect(SKIN, 13, y + 4.8, 19, y + 6, cut=False, lit=.02)


@icon("relic/golden_idol")
def _(i):
    for x in (9.4, 20.6):
        i.rect(PINK, x - 2.2, 23, x + 2.2, 30, lit=-.1)
    i.blob(PINK, (4, 17), (8, 10), (16, 8), (24, 10), (28, 17), (24, 25), (8, 25), lit=.08).poly(PINK, (19, 11), (24.6, 5), (25.4, 12), lit=.05)
    i.rect(PINK, 26, 15, 31, 21, lit=.18).oval(BLACK, 23, 14.6, 1.4, flat=True, cut=False)
    i.rect(BLACK, 11, 9, 18, 10.8, flat=True, cut=False).oval(GOLD, 14.4, 5, 4, lit=.2)


@icon("relic/second_heart")
def _(i):
    i.cord(DARK, ((14, 14), (10, 3), (3, 6), (4, 16)), 2.2, lit=.45).cord(DARK, ((19, 14), (22, 4), (29, 6), (28, 13)), 2.2, lit=.45)
    i.oval(STEEL, 16, 20.6, 10.4, 9.8, lit=.14).rect(STEEL, 10, 11, 22, 15, lit=.3)
    i.line(RED, 2, (8, 22), (13, 22), (15, 17.6), (18, 26), (20, 22), (24, 22), lit=.1, cut=False)


@icon("relic/storm_bottle")
def _(i):
    i.cord(PAPER, ((10, 20), (5, 24), (10, 27), (6, 31)), 1.8, lit=.1)
    i.poly(RED, (27, 2), (28.4, 13), (10, 21), lit=.12).poly(GOLD, (27, 2), (16, 4), (10, 21), lit=.12, cut=False).poly(BLUE, (28.4, 13), (10, 21), (21, 19.6), lit=.05, cut=False)
    i.line(DARK, 1.2, (27, 2), (10, 21), cut=False).poly(PINK, (4, 21), (4, 26), (7.4, 24)).poly(PINK, (11, 21.6), (12, 26.6), (7.4, 24.4))
    i.eye(21.4, 9.4, 3, BLUE)


@icon("relic/hoarders_ring")
def _(i):
    i.ring(CARD, 16, 11, 7, 2.8, 180, 360, lit=-.05)
    i.poly(CARD, (5, 11), (27, 11), (30.6, 29.6), (1.4, 29.6), lit=.02).poly(CARD, (5, 11), (27, 11), (28, 17), (16, 20.4), (4, 17), lit=.16)
    i.oval(GOLD, 16, 19.4, 2.8, lit=.25)
    i.line(STEEL, 2, (24, 12), (24.6, 5), lit=.3).ring(STEEL, 24.8, 4, 2.4, 1.6, lit=.3)


@icon("relic/glass_heart")
def _(i):
    i.oval(FROST, 16, 13, 12, lit=-.12)
    i.rect(LEAD, 8, 12, 12.4, 23, lit=.05, cut=False).rect(LEAD, 13, 7, 18, 23, lit=.15, cut=False).rect(LEAD, 18.6, 14, 23, 23, cut=False, lit=.05)
    for x, y in ((10, 6), (21, 7), (23.6, 12), (6.6, 12), (15, 4)):
        i.oval(PAPER, x, y, 1.1, lit=.4, cut=False)
    i.rect(GOLD, 14.6, 10, 16.4, 12, lit=.2, cut=False).poly(RED, (6, 22), (26, 22), (29, 30), (3, 30), lit=.08)


@icon("relic/rift_crown")
def _(i):
    # From a cracker.
    i.poly(PINK, (3, 28), (1.4, 8), (8, 16), (12, 4), (16.4, 15), (21.6, 4), (25, 16), (30.6, 8), (29, 28), lit=.12)
    i.line(PINK, 1.2, (12, 7), (12.4, 27), lit=-.3, cut=False).line(PINK, 1.2, (21.6, 7), (21, 27), lit=-.3, cut=False)
    i.rect(GOLD, 3, 22.6, 29, 28.4, lit=.14)
    i.poly(LEAF, (5, 23.4), (10, 21), (9, 27), lit=.2).poly(LEAF, (27, 23.4), (22, 21), (23, 27), lit=.1)


@icon("relic/phylactery")
def _(i):
    i.poly(CARD, (2, 12), (30, 12), (30, 29), (2, 29), lit=-.02).rect(DARK, 5, 15, 20, 21.4, cut=False, lit=.05)
    for x in (8.6, 16.4):
        i.oval(PAPER, x, 18.2, 2.4, lit=.05, cut=False)
    i.oval(RED, 25, 18.4, 3.2, lit=.25)
    for x in (7, 11.4, 15.8):
        i.rect(PAPER, x - 1.6, 24, x + 1.6, 26.6, cut=False, lit=.12)
    i.line(DARK, 4, (6, 7), (26, 7), lit=.35).oval(DARK, 5.6, 9, 4, 4, lit=.3).oval(DARK, 26.4, 9, 4, 4, lit=.25)


@icon("relic/time_shard")
def _(i):
    i.poly(CARD, (11, 0), (21, 0), (22, 32), (10, 32), lit=-.12)
    i.rect(GOLD, 25.4, 14, 29, 18, lit=.05).oval(GOLD, 16, 16, 11.4, lit=.08).oval(PAPER, 16, 16, 8.2, lit=.16)
    # Five to five.
    i.line(BLACK, 2.2, (16, 16), (12.6, 10.4), flat=True, cut=False).line(BLACK, 2.6, (16, 16), (18.4, 20), flat=True, cut=False)


@icon("relic/berserk_mask")
def _(i):
    i.line(STEEL, 1.6, (6, 1), (6, 5)).line(STEEL, 1.6, (26, 1), (26, 5))
    i.rect(LEAF, 1.4, 4, 30.6, 28, lit=-.14).rect(PAPER, 4, 6.4, 28, 10, lit=.1, cut=False)
    i.rect(PAPER, 9, 12, 23, 26, lit=.2)
    i.oval(BLACK, 16, 19, 4.4, 5.6, flat=True, cut=False).oval(PAPER, 16, 19, 1.8, 3, lit=.2, cut=False)
    for x, y in ((10.6, 13.6), (21.4, 13.6), (10.6, 24.4), (21.4, 24.4)):
        i.oval(STEEL, x, y, .9, lit=-.1, cut=False)


# ---------------------------------------------------------------- upgrades: each one grows on the Seedling's green stem

def sprig(i, top=14, a=9, b=9, w=3.4):
    """The stem and its first two leaves."""
    i.line(LEAF, (w + .8, w), (16, 31), (16, top), lit=.05)
    if a:
        i.leaf(LEAF, 15.6, 29, a, -64, lit=.14)
    if b:
        i.leaf(LEAF, 16.4, 27.4, b, 60, lit=.04)
    return i


@icon("upgrade/hardened")
def _(i):
    i.line(LEAF, (13, 9.4, 8.4), (16, 31), (16, 20), (16, 9), lit=.06, butt=True)
    for x in (13, 16.6, 19.6):
        i.line(LEAF, 1.2, (x, 11), (x + (x - 16) * .4, 30), lit=-.25, cut=False, clip=True)
    i.leaf(LEAF, 15, 10, 13, -52, lit=.2).leaf(LEAF, 17, 10, 13, 52, lit=.1)


@icon("upgrade/sharpened")
def _(i):
    i.cord(LEAF, ((10, 31), (11, 20), (9, 9), (12, 1.4)), 5.4, lit=.05)
    i.poly(RED, (10.4, 9), (30.6, 6.4), (11, 20.4), lit=.14).leaf(LEAF, 11, 27, 11, 66, lit=.14)


@icon("upgrade/fleet")
def _(i):
    # The sort a strawberry sends out.
    i.ring(LEAF, 16, 26, 10.4, 3, 182, 358, lit=.1)
    for x, k in ((5.6, 1), (26.4, .84)):
        i.line(LEAF, 2.6, (x, 30.4), (x, 23)).leaf(LEAF, x, 25, 11 * k, -48, lit=.15).leaf(LEAF, x, 25, 11 * k, 48, lit=.05).leaf(LEAF, x, 25, 13 * k, 0, lit=.2)
    i.arrowhead(LEAF, 21.4, 8.4, 8, 90, lit=.24)


@icon("upgrade/guarded")
def _(i):
    # A seed, buttoned up.
    i.line(LEAF, 3, (16, 8), (16, 3), lit=.15).leaf(LEAF, 16, 6, 9, -60, lit=.2).leaf(LEAF, 16, 6, 9, 60, lit=.1)
    i.blob(CARD, (16, 5.4), (24, 11), (26.6, 20), (22, 28.4), (16, 31), (10, 28.4), (5.4, 20), (8, 11), lit=.08)
    i.poly(BLUE, (6, 16.4), (26, 16.4), (25.6, 23), (22, 28.4), (16, 31), (10, 28.4), (6.4, 23), lit=.1, cut=False).poly(PAPER, (8, 13.6), (24, 13.6), (25.6, 18), (16, 21), (6.4, 18), lit=.12)
    i.oval(GOLD, 16, 23.6, 1.6, lit=.25, cut=False).oval(GOLD, 16, 27.4, 1.4, lit=.25, cut=False)


@icon("upgrade/prospector")
def _(i):
    sprig(i, 12, 11, 11)
    i.oval(GOLD, 16, 9.6, 8.6, lit=.1).oval(GOLD, 16, 9.6, 5.6, lit=-.2, cut=False).rect(GOLD, 14.6, 5.8, 17.4, 13.4, lit=.32, cut=False)


@icon("upgrade/fortunate")
def _(i):
    i.cord(LEAF, ((16, 14), (18, 24), (23, 31)), 3, lit=-.05)
    for a in (45, 135, 225, 315):
        i.move(turn=a, cx=16, cy=13).heart(LEAF, 16, 5, .46, lit=.18 if a in (315, 45) else .04).home()
    i.oval(LEAF, 16, 13, 2, lit=.35, cut=False)


@icon("upgrade/clockwork")
def _(i):
    i.line(LEAF, 3.4, (16, 31), (16, 20), lit=.05).leaf(LEAF, 16.4, 30, 10, 62, lit=.08).leaf(LEAF, 15.6, 30, 10, -62, lit=.14)
    daisy(i, 16, 12.4, 13, PINK, PAPER, n=12)
    i.oval(PAPER, 16, 12.4, 6.6, lit=.18).line(BLACK, 1.9, (16, 12.4), (16, 8), flat=True, cut=False).line(BLACK, 1.9, (16, 12.4), (19.6, 14), flat=True, cut=False)


@icon("upgrade/mender")
def _(i):
    for a, l in ((-68, 15), (68, 15), (-40, 20), (40, 20), (-14, 24), (16, 23)):
        i.leaf(LEAF, 16, 26.6, l, a, wide=.32, rib=False, lit=.14 if a < 0 else .02)
    i.poly(COPPER, (8.4, 24), (23.6, 24), (21.6, 31), (10.4, 31), lit=.12)
    i.drop(FROST, 25.4, 12.6, 8, lit=.25)


@icon("upgrade/second_wind")
def _(i):
    # A bulb, with a light on in it.
    i.leaf(LEAF, 16, 11, 11, -20, wide=.36, rib=False, lit=.2).leaf(LEAF, 16, 11, 10, 24, wide=.36, rib=False, lit=.06)
    for x0, x1 in ((12.6, 9), (16, 16), (19.4, 23)):
        i.line(PAPER, (2, .8), (x0, 26), (x1, 31.4), lit=.05)
    i.blob(CARD, (16, 7), (19.4, 12), (25.6, 18), (22.6, 26), (16, 28), (9.4, 26), (6.4, 18), (12.6, 12), lit=.1)
    i.blob(GOLD, (16, 13), (20.4, 18.4), (19, 24), (16, 25), (13, 24), (11.6, 18.4), lit=.3, cut=False)


@icon("upgrade/head_start")
def _(i):
    i.oval(GOLD, 16, 25.6, 12.6, 5.6, lit=-.06).oval(GOLD, 16, 22.6, 12.6, 5.4, lit=.1).oval(GOLD, 16, 22.4, 8.6, 3, lit=-.2, cut=False)
    i.line(LEAF, 3.2, (16, 22.4), (16, 10), lit=.1).leaf(LEAF, 16, 14, 14, -46, lit=.2).leaf(LEAF, 16, 14, 14, 46, lit=.06)


@icon("upgrade/reroll")
def _(i):
    i.line(LEAF, 3, (16, 31), (10, 22), (9, 14), lit=.05).line(LEAF, 3, (16, 31), (22, 22), (23, 14), lit=-.02)
    daisy(i, 8.6, 15, 7.6, PINK, GOLD).ring(GOLD, 16, 10, 7.4, 2.4, 208, 318, lit=.25)
    daisy(i, 23.4, 15, 7.6, BLUE, GOLD).arrowhead(GOLD, 23.2, 9.4, 6, 140, lit=.25)


@icon("upgrade/heirloom")
def _(i):
    # A tomato, of the old kind, which is to say the wrong shape.
    i.blob(RED, (9, 11), (14, 13), (18, 11), (24, 11), (30, 18), (27.4, 27), (20, 28.4), (15, 30.4), (8, 28), (2, 22), (3, 14.4), lit=.1)
    i.cord(RED, ((14, 14), (12, 21), (14.6, 29)), 1.4, lit=-.25, cut=False).cord(RED, ((19, 14), (22, 21), (20.4, 27)), 1.4, lit=-.25, cut=False)
    i.line(LEAF, 2.8, (16, 13), (18, 4), lit=.1)
    for a in (-100, -50, 52, 104, 175):
        i.leaf(LEAF, 16, 12, 9, a, wide=.4, rib=False, lit=.16)


@icon("upgrade/arsenal")
def _(i):
    i.rect(CARD, 6, 13, 26, 30, lit=.06).poly(LEAF, (2, 15), (16, 3), (30, 15), (27, 18), (16, 9), (5, 18), lit=.12)
    i.rect(BLACK, 11.4, 17, 20.6, 30, flat=True)
    i.line(CARD, 1.8, (14, 20), (14, 29.4), lit=.25, cut=False).poly(STEEL, (12.4, 18), (15.6, 18), (15.6, 22), (12.4, 22), lit=.25, cut=False).line(STEEL, 1.8, (18.2, 18.6), (18.2, 29.4), lit=.2, cut=False)
    i.leaf(LEAF, 24, 9, 8, 20, lit=.24)


# ---------------------------------------------------------------- complaints: said once, by a customer, and taken to heart

def bubble(i, r=PAPER):
    return i.poly(r, (4, 2), (28, 2), (31, 5), (31, 21), (28, 24), (15, 24), (7, 31), (8.6, 24), (4, 24), (1, 21), (1, 5), lit=.12)


@icon("pact/ferocity")
def _(i):
    # A fist.
    bubble(i).rect(RED, 7.6, 11, 24, 20.4, lit=.02, cut=False)
    for x in (9.6, 13.7, 17.8, 22):
        i.rect(RED, x - 1.9, 6, x + 1.9, 13, lit=.12)
    i.rect(RED, 7, 13.6, 17, 17.2, lit=.2)


@icon("pact/endurance")
def _(i):
    # A mug in two pieces.
    bubble(i).move(turn=-14, cx=12, cy=13).poly(RED, (7, 7), (13, 7), (11.4, 11), (14, 13.6), (12, 19.6), (7, 19.6), lit=.12).home()
    i.move(turn=14, cx=20, cy=13).poly(RED, (17, 7), (22, 7), (22, 19.6), (16, 19.6), (18.4, 13.6), (15.8, 11), lit=.05).ring(RED, 22.6, 13, 3.2, 2, -80, 80).home()


@icon("pact/haste")
def _(i):
    # A snail.
    bubble(i).blob(RED, (5.4, 20.4), (8, 17.6), (20, 17.6), (23, 11), (26.6, 11), (26, 18), (23, 20.8), lit=.15)
    i.line(RED, 1.6, (24.4, 11), (23.4, 6.4), lit=.1).oval(RED, 14, 13.4, 6.6, lit=-.05).ring(RED, 14, 13.4, 3.2, 1.6, 0, 300, lit=.35, cut=False)


@icon("pact/swarm")
def _(i):
    bubble(i)
    for x, y in ((9, 9.6), (23, 9.6), (16, 12)):
        i.poly(RED, (x - 5, y + 9.6), (x - 4, y + 4.4), (x + 4, y + 4.4), (x + 5, y + 9.6), lit=-.02).oval(RED, x, y, 3.5, lit=.14)


@icon("pact/nobility")
def _(i):
    # A tie.
    bubble(i).poly(RED, (12.6, 4.4), (19.4, 4.4), (18.2, 8.6), (13.8, 8.6), lit=.2).poly(RED, (13.8, 8.6), (18.2, 8.6), (21, 18), (16, 22.4), (11, 18), lit=.06)
    i.line(RED, 1.6, (12.4, 16), (18.6, 11.4), lit=.35, cut=False, clip=True).line(RED, 1.6, (13.6, 20), (20, 15.4), lit=.35, cut=False, clip=True)


@icon("pact/austerity")
def _(i):
    # First aid, crossed out.
    bubble(i).rect(LEAF, 13.4, 5.4, 18.6, 20.6, lit=-.1, cut=False).rect(LEAF, 8.4, 10.4, 23.6, 15.6, lit=-.1, cut=False)
    i.line(RED, 3.6, (7, 20.6), (25, 5.4), lit=.1)


@icon("pact/usury")
def _(i):
    bubble(i).oval(GOLD, 11.4, 13.4, 6.4, lit=.02).rect(GOLD, 10.2, 10, 12.6, 16.8, lit=-.4, cut=False)
    i.line(RED, 3.6, (23, 20), (23, 11), lit=.05, butt=True).arrowhead(RED, 23, 4.4, 8.4, 0, lit=.12)


@icon("pact/extremity")
def _(i):
    # Straight to the end of the tape.
    bubble(i)
    for x in (13.4, 21.4):
        i.arrowhead(RED, x, 13, 8.4, 90, lit=.1)
    i.rect(RED, 22.4, 6.4, 25.6, 19.6, lit=.05)


# ---------------------------------------------------------------- statuses: one mass, one colour, readable at a glance

@icon("status/burn")
def _(i):
    i.flame(8, 29, 17, core=False, lean=-2, lit=-.12).flame(24.4, 29, 19, core=False, lean=2, lit=-.12).flame(16, 31.4, 30.6, lean=2)


@icon("status/chill")
def _(i):
    i.flake(FROST, 16, 16, 14.4, 3.6, lit=.18)


@icon("status/frozen")
def _(i):
    i.poly(FROST, (16, 1.4), (30, 8.4), (30, 23.6), (16, 30.6), (2, 23.6), (2, 8.4), lit=-.02).poly(FROST, (16, 1.4), (30, 8.4), (16, 15.4), (2, 8.4), lit=.32, cut=False).poly(FROST, (16, 15.4), (30, 8.4), (30, 23.6), (16, 30.6), lit=-.22, cut=False)
    i.line(FROST, 1.8, (6, 13), (6, 19), lit=.42, cut=False)


@icon("status/bleed")
def _(i):
    i.drop(BLOOD, 16, .6, 30.8, lit=.06).ring(BLOOD, 14, 20.4, 5, 2.4, 110, 190, lit=.4, cut=False)


@icon("status/hex")
def _(i):
    i.shroom(VOID, 16, 2, 29, 28.6, stalk=VOID, dots=4, lit=.05)


@icon("status/stun")
def _(i):
    # Going round and round.
    i.line(PAPER, [1.4 + 3.2 * k / 40.0 for k in range(41)], *[(16 + (1 + 12.4 * k / 40.0) * math.cos(k * math.pi / 8), 16 + (1 + 12.4 * k / 40.0) * math.sin(k * math.pi / 8)) for k in range(41)], lit=.12)


@icon("status/shield")
def _(i):
    i.poly(STEEL, (16, 1), (29, 5), (28, 18), (23, 26), (16, 31), (9, 26), (4, 18), (3, 5), lit=.02).poly(STEEL, (16, 5), (25, 8), (24.4, 17), (20.6, 23), (16, 26.4), lit=-.2, cut=False).poly(STEEL, (16, 5), (7, 8), (7.6, 17), (11.4, 23), (16, 26.4), lit=.25, cut=False)


@icon("status/rage")
def _(i):
    for s in (-1, 1):
        i.line(SURGEON, (4.4, 5.4, 5.4), (16, 14), (16 + s * 6, 21), (16 + s * 9, 30), smooth=True, lit=.08 if s < 0 else -.05)
    i.poly(STEEL, (15, 17), (6, 11), (4, 1.4), (11, 1.4), (19, 11), lit=.2).poly(STEEL, (17, 17), (21.4, 11.4), (26, 2), (28, 9.4), (21.4, 16), lit=.04).oval(STEEL, 16, 14.6, 2.8, lit=.3)


@icon("status/veil")
def _(i):
    i.poly(MEDIC, (3, 6), (29, 6), (30, 27), (25.4, 30), (21, 27), (16, 30.4), (11, 27), (6.6, 30), (2, 27), lit=.04)
    for x0, x1 in ((9, 7.6), (16, 16), (23, 24.4)):
        i.line(MEDIC, 2.4, (x0, 8), (x1, 27), lit=-.36, cut=False, clip=True)
    i.line(STEEL, 3.4, (2, 4.4), (30, 4.4), lit=.12)


@icon("status/undying")
def _(i):
    i.line(BLOOD, 3.6, (3.4, 6), (3.4, 28), lit=.1).line(BLOOD, 3.6, (28.6, 15), (28.6, 28), lit=-.05)
    i.rect(BLOOD, 3.4, 18, 28.6, 24.6, lit=.02).blob(PAPER, (6, 17.6), (6.6, 11.6), (13, 11.6), (14.6, 17.6), lit=.2)


@icon("status/frenzy")
def _(i):
    i.line(PAPER, 3.6, (16, 20), (16, 30.4), lit=.12).oval(PINK, 16, 12, 11.4, lit=.1)
    i.cord(RED, ((16, 12.6), (18.6, 9.6), (14, 6.8), (9.6, 12), (13.4, 18.4), (22, 17.4), (24, 9)), 2.8, lit=.15, cut=False)


@icon("status/peal")
def _(i):
    i.rect(LEAF, 1.4, 3, 30.6, 29, lit=-.12).rect(PAPER, 8, 6.4, 24, 25.6, lit=.2)
    i.oval(BLACK, 16, 16, 5.6, 7.4, flat=True, cut=False).oval(PAPER, 16, 16, 2.4, 4, lit=.2, cut=False)


@icon("status/ringing")
def _(i):
    i.ring(STEEL, 13.4, 18.6, 10, 4, lit=.1).oval(STEEL, 13.4, 18.6, 3, lit=.2).zap(STORM, 23.4, .6, 20, lit=.3)


@icon("status/balance")
def _(i):
    i.move(turn=45).line(VOID, 13, (16, 6.4), (16, 16), lit=.1).line(PAPER, 13, (16, 16), (16, 25.6), lit=.12).rect(VOID, 9.5, 13, 22.5, 16.4, cut=False, lit=-.05)


@icon("status/poised")
def _(i):
    # Slipped past. The next one is certain.
    i.ring(VOID, 16, 16, 12, 3.4, lit=.12)
    for x0, y0, x1, y1 in ((16, 0, 16, 9), (16, 23, 16, 32), (0, 16, 9, 16), (23, 16, 32, 16)):
        i.line(VOID, 3, (x0, y0), (x1, y1), lit=.25, butt=True)
    i.oval(RED, 16, 16, 3.4, lit=.15)


@icon("status/sally")
def _(i):
    # The bus, from in front.
    i.poly(RED, (4, 5), (7, 2), (25, 2), (28, 5), (28.6, 26), (3.4, 26), lit=.06).rect(FROST, 6.4, 7, 25.6, 17, lit=.18)
    i.rect(DARK, 5, 26, 10.4, 30.6, lit=.2).rect(DARK, 21.6, 26, 27, 30.6, lit=.1)
    for x in (8.4, 23.6):
        i.oval(GOLD, x, 21.6, 2.6, lit=.25)


@icon("status/stand")
def _(i):
    i.poly(EARTH, (8, 2), (20, 2), (20, 12), (28, 15.4), (28, 21), (8, 21), lit=.1)
    for a, b in ((10, 5), (15, 14), (20, 21), (25, 29)):
        i.line(EARTH, (4, 1.4), (a, 20), (b, 30), lit=.02)


@icon("status/tellers")
def _(i):
    i.rect(FROST, 5, 4, 27, 30, lit=-.12).rect(STEEL, 11, 1.4, 21, 7, lit=.2)
    i.line(PAPER, 4.4, (9.6, 18), (14.6, 23.4), (23, 11.6), lit=.2)


@icon("status/boots")
def _(i):
    i.blob(BLUE, (3, 8), (10, 5), (14, 10.4), (21, 12), (29.6, 17), (31, 22), (3, 22.4), lit=.1).rect(PAPER, 2.4, 21, 31, 26.4, lit=.14)
    i.line(PAPER, 2, (15.6, 12), (13.6, 17), lit=.25, cut=False).line(PAPER, 2, (20, 13.4), (18, 18.4), lit=.25, cut=False)


# ---------------------------------------------------------------- choices

@icon("choice/wash")
def _(i):
    # The arc of water, and somewhere for it to go.
    i.ring(FROST, 15, 17, 8.6, 4.4, 190, 350, ry=11, lit=.22)
    i.line(STEEL, 4.4, (6.4, 22), (6.4, 15.4), lit=.2).poly(STEEL, (1.6, 20), (30.4, 20), (26, 27), (6, 27), lit=.1).rect(STEEL, 12, 26, 20, 31, lit=-.05)


@icon("choice/listen")
def _(i):
    i.ring(LEAF, 12, 11, 7, 3, 180, 360, lit=.05).line(LEAF, (5, 3), (18, 22), (28, 11), lit=.05).oval(LEAF, 28, 10.4, 3.4, lit=.22)
    i.poly(LEAF, (3, 12), (20, 12), (21.4, 29), (1.6, 29), lit=.1)
    for x, y in ((29.6, 15), (25, 17), (29, 21.4)):
        i.drop(FROST, x, y, 6, lit=.3)


@icon("choice/kneel")
def _(i):
    for x in (11, 21):
        i.poly(SKIN, (x - 3, 1), (x + 3, 1), (x + 3.6, 20), (x - 4.4, 20), lit=.12)
    i.poly(BLUE, (1.4, 15), (30.6, 15), (26.6, 30.4), (5.4, 30.4), lit=-.02).oval(FROST, 16, 15.4, 13.4, 4, lit=.2)
    for x in (11, 21):
        i.rect(SKIN, x - 3, 8, x + 3, 15, lit=.1, cut=False)


@icon("choice/harden")
def _(i):
    # The repair stand, being gentle.
    i.poly(STEEL, (2, 3), (30, 3), (30, 13), (2, 13), lit=.1)
    i.blob(FLESH, (9, 10), (23, 10), (24.4, 20), (22, 28.4), (16, 31), (10, 28.4), (7.6, 20), lit=.12).line(FLESH, 1.8, (16, 13), (16, 26), lit=-.3, cut=False)
    for x in (7, 25):
        i.poly(PAPER, (x - 2.6, 11), (x + 2.6, 11), (x, 17), lit=.15)


@icon("choice/melt")
def _(i):
    i.oval(FLESH, 16, 16, 15.4, 13, lit=-.05).oval(BLACK, 16, 16, 12, 9, flat=True, cut=False)
    for k in range(4):
        x, d = 7.6 + k * 5.6, 1.6 if k in (0, 3) else 0
        i.blob(PAPER, (x - 2.4, 5.4 + d), (x + 2.4, 5.4 + d), (x + 2.2, 13), (x, 15), (x - 2.2, 13), lit=.16).blob(PAPER, (x - 2.4, 26.6 - d), (x + 2.4, 26.6 - d), (x + 2.2, 19), (x, 17), (x - 2.2, 19), lit=.06)


@icon("choice/recast")
def _(i):
    i.oval(STEEL, 16, 16, 15, lit=.05).oval(FLESH, 16, 16, 11.4, lit=-.15)
    for k in range(8):
        a = math.radians(k * 45)
        c, s = math.cos(a), math.sin(a)
        i.poly(PAPER, (16 + c * 12 - s * 2.6, 16 + s * 12 + c * 2.6), (16 + c * 12 + s * 2.6, 16 + s * 12 - c * 2.6), (16 + c * 6.6, 16 + s * 6.6), lit=.14)
    i.oval(BLACK, 16, 16, 5.4, flat=True, cut=False).oval(GOLD, 16, 16, 2.6, lit=.3, cut=False)


@icon("choice/feed")
def _(i):
    i.rect(LEAF, 12, 1.4, 20, 7, lit=-.15).poly(PAPER, (11, 7), (21, 7), (25, 12), (25, 30.6), (7, 30.6), (7, 12), lit=.12)
    i.leaf(LEAF, 16, 27, 13, -26, lit=.14, cut=False).leaf(LEAF, 16, 27, 13, 28, lit=.02, cut=False)


@icon("choice/change")
def _(i):
    for x, y, r in ((20.6, 9, 7.4), (9.6, 13, 7), (18, 22, 8.4)):
        i.oval(GOLD, x, y, r, lit=.1).oval(GOLD, x, y, r * .62, lit=-.2, cut=False).rect(GOLD, x - 1.2, y - r * .4, x + 1.2, y + r * .4, lit=.3, cut=False)


@icon("choice/lamp")
def _(i):
    i.poly(EMBER, (8, 11), (24, 11), (30, 31), (2, 31), lit=-.12, cut=False)
    i.line(DARK, 2, (16, 0), (16, 4), lit=.4).poly(STEEL, (12, 2.6), (20, 2.6), (27, 11.4), (5, 11.4), lit=.14).rect(EMBER, 8, 11, 24, 13.4, lit=.35)
    i.line(LEAF, 2.8, (16, 31), (16, 20), lit=.1).leaf(LEAF, 16, 25, 10.4, -50, lit=.2).leaf(LEAF, 16, 25, 10.4, 50, lit=.1)


@icon("choice/wine")
def _(i):
    i.line(RED, 2.6, (17, 8), (19, 1.6), (25, 1.6), lit=.1)
    i.poly(PAPER, (8, 5.4), (20, 5.4), (24, 10), (24, 30.6), (6, 30.6), (6, 10), lit=.14).rect(EMBER, 6, 12, 24, 26, lit=-.02, cut=False)
    i.oval(EMBER, 15, 19, 5, lit=.32, cut=False).leaf(LEAF, 15.6, 15, 6, 56, lit=.12, cut=False)


@icon("choice/descend")
def _(i):
    i.poly(STEEL, (1.4, 5), (9, 5), (9, 12), (16, 12), (16, 19), (23, 19), (23, 26), (30.6, 26), (30.6, 31), (1.4, 31), lit=.02)
    i.line(RED, 4, (18, 3), (25, 10), lit=.1, butt=True).arrowhead(RED, 29.4, 14.4, 10, 135, lit=.12)


@icon("choice/climb")
def _(i):
    # Out by the front door, into the day.
    i.rect(STEEL, 11, 1.4, 30.6, 30.6, lit=-.05).rect(EMBER, 14, 4.4, 27.6, 30.6, lit=.3, cut=False).oval(PAPER, 20.8, 12, 3.6, lit=.3, cut=False)
    i.line(LEAF, 5, (1.6, 20), (12, 20), lit=.12, butt=True).arrowhead(LEAF, 21.6, 20, 11, 90, lit=.15)


@icon("choice/vigour")
def _(i):
    i.heart(BLOOD, 16, 19.6, .92, lit=.05).poly(BLOOD, (3, 13), (8, 8), (16, 11), (24, 8), (29, 13), (26, 14.4), (16, 14.6), (6, 14.4), lit=.25)
    i.line(STEEL, 3, (31, 2), (4, 15), lit=.2).line(STEEL, 3, (31, 13.6), (14, 9.6), lit=.05).ring(RED, 28.4, 3, 2.6, 1.8, lit=.1)


@icon("choice/blood")
def _(i):
    i.ring(PAPER, 23, 16.6, 6, 3.6, -85, 85, lit=.05)
    i.poly(FROST, (4, 3), (23, 3), (22, 30.4), (5, 30.4), lit=.1).poly(BLOOD, (6.4, 10), (20.6, 10), (20, 28), (7, 28), lit=.1, cut=False).rect(PINK, 6, 7, 21, 11, lit=.25, cut=False)


@icon("choice/bet")
def _(i):
    # The drum the tickets are drawn from.
    i.line(STEEL, 2.8, (5, 31), (9, 16), lit=.1).line(STEEL, 2.8, (27, 31), (23, 16)).line(STEEL, 2.6, (24, 15), (30, 15), (30, 9), lit=.2)
    i.oval(FROST, 16, 15, 11.6, lit=-.12)
    for x, y, a, r in ((12, 17, 20, PINK), (19, 19.4, -30, GOLD), (17, 11, -12, PINK), (11, 10.6, 40, GOLD)):
        i.move(turn=a, cx=x, cy=y).rect(r, x - 3.4, y - 2, x + 3.4, y + 2, lit=.14).home()


@icon("choice/coffin")
def _(i):
    i.poly(CARD, (3, 9), (29, 9), (29, 30.6), (3, 30.6), lit=.05).poly(CARD, (3, 9), (7, 3), (25, 3), (29, 9), lit=.28)
    i.rect(LEAF, 13.6, 3, 18.4, 30.6, lit=-.08, cut=False).oval(BLACK, 9, 20, 4, 3, flat=True, cut=False).oval(GOLD, 9, 20, 2.2, lit=.2, cut=False).oval(BLACK, 9, 20, .9, 2, flat=True, cut=False)
    i.line(LEAF, 2.8, (16, 5), (10, 1), lit=.15).line(LEAF, 2.8, (16, 5), (22, 1), lit=.1)


@icon("choice/take")
def _(i):
    # A hand on a handle.
    i.line(CARD, 5, (16, 31), (16, 1.6), lit=.1)
    i.rect(SKIN, 8, 9, 24, 24, lit=-.05)
    for y in (10.6, 14.6, 18.6, 22.4):
        i.line(SKIN, 4, (11, y), (24, y), lit=.12)
    i.line(SKIN, 4.6, (9, 22), (12, 8), (20, 6.6), lit=.2)


@icon("choice/bury")
def _(i):
    i.blob(SOIL, (1, 30), (5, 23), (13, 20), (21, 23), (25, 30), lit=.18).line(LEAF, 3, (12, 22), (12, 11), lit=.1).leaf(LEAF, 12, 15, 11, -52, lit=.2).leaf(LEAF, 12, 15, 11, 46, lit=.08)
    i.move(turn=-14, cx=25, cy=20).line(RED, 4, (25, 3), (25, 11), lit=.1).line(STEEL, 2, (25, 11), (25, 16)).poly(STEEL, (21, 15), (29, 15), (28.4, 25), (25, 30), (21.6, 25), lit=.2)


@icon("choice/trade")
def _(i):
    i.line(LEAF, 5, (3, 10), (20, 10), lit=.1, butt=True).arrowhead(LEAF, 30.4, 10, 11.4, 90, lit=.14)
    i.line(RED, 5, (12, 22), (29, 22), lit=.05, butt=True).arrowhead(RED, 1.6, 22, 11.4, 270, lit=.12)


@icon("choice/dive")
def _(i):
    i.oval(FROST, 16, 22, 15, 9, lit=-.12)
    for x, y in ((8, 23), (14, 27), (24, 25)):
        i.oval(GOLD, x, y, 2.6, 1.9, lit=.2, cut=False)
    i.line(SKIN, (8, 6), (24, -1), (18.4, 13), lit=.1)
    for x0, y0, x1, y1 in ((16, 13, 12.6, 20), (18.4, 14, 17, 21.4), (20.6, 14, 21, 20.4)):
        i.line(SKIN, 2.9, (x0, y0), (x1, y1), lit=.12)
    i.ring(FROST, 17, 21, 7.4, 1.6, 10, 170, ry=3, lit=.3, cut=False)


@icon("choice/leave")
def _(i):
    i.oval(FROST, 16, 24.6, 15, 6.6, lit=-.12).ring(FROST, 16, 24.6, 8, 1.8, ry=3.2, lit=.28, cut=False)
    i.oval(GOLD, 16, 11.4, 8, lit=.12).oval(GOLD, 16, 11.4, 5, lit=-.2, cut=False).rect(GOLD, 14.6, 8, 17.4, 14.8, lit=.32, cut=False)
    for x, y in ((4.6, 7), (27.6, 5)):
        i.poly(PAPER, (x, y - 4), (x + 1.2, y - 1.2), (x + 4, y), (x + 1.2, y + 1.2), (x, y + 4), (x - 1.2, y + 1.2), (x - 4, y), (x - 1.2, y - 1.2), lit=.25)


@icon("choice/footwork")
def _(i):
    i.poly(DARK, (3, 22), (25, 27), (25, 31), (1, 27), lit=.3).line(STEEL, 3, (25, 28), (29, 8), (21, 7), lit=.15)
    i.oval(LEAF, 13.6, 4.4, 3.4, lit=.15).line(LEAF, 4.2, (13, 9), (10.4, 16), lit=.1).line(LEAF, 3, (10.4, 16), (16, 18.4), (15, 24), lit=.05).line(LEAF, 3, (10, 16), (6.4, 20), (1.6, 18), lit=.15).line(LEAF, 2.6, (13, 9.4), (18, 13), (21, 10.4), lit=.12)


@icon("choice/precision")
def _(i):
    i.rect(PAPER, 5, 1.4, 27, 30.6, lit=.18)
    i.line(BLACK, 2.6, (16, 5), (13, 11.6), flat=True, cut=False).line(BLACK, 2.6, (16, 5), (19, 11.6), flat=True, cut=False)
    for y, w, n in ((17, 2.2, 3), (22.4, 1.7, 4), (27, 1.2, 5)):
        for k in range(n):
            x = 16 + (k - (n - 1) / 2.0) * (w * 2.8)
            i.rect(BLACK, x - w * .8, y - w * .9, x + w * .8, y + w * .9, flat=True, cut=False)


@icon("choice/endurance")
def _(i):
    i.line(STEEL, 3.4, (3, 29), (29, 5), lit=.15).line(STEEL, 3.4, (29, 29), (3, 5), lit=.05)
    for x, y, t in ((4.4, 5.4, -47), (27.6, 5.4, 47)):
        i.move(turn=t, cx=x, cy=y).rect(LEAF, x - 3.6, y - 6, x + 3.6, y + 8, lit=.12).home()


@icon("choice/patron")
def _(i):
    # A cutting: a clean slant at one end, tape round the middle, a bud that is nearly awake.
    i.line(LEAF, 5.4, (9, 27), (18, 13), lit=.04).poly(PAPER, (4, 31), (6.4, 24), (12, 27.4), lit=.16)
    i.line(PAPER, 6.8, (11.6, 23), (14.4, 18.6), lit=.12, butt=True)
    i.leaf(LEAF, 16, 16, 12, -58, lit=.18).leaf(LEAF, 17, 17, 12, 96, lit=.05)
    i.blob(PINK, (18, 13), (17, 6), (23, 1), (28, 5), (26.4, 11.6), (22, 14.6), lit=.12).line(PINK, 1.6, (20, 12), (24, 4), lit=-.3, cut=False)


# ---------------------------------------------------------------- HUD marks

@icon("hud/gold")
def _(i):
    i.oval(GOLD, 16, 16, 14.4, lit=.12).oval(GOLD, 16, 16, 10.6, lit=-.2, cut=False).leaf(GOLD, 11.4, 23.4, 17, 34, wide=.6, rib=False, lit=.32, cut=False)


@icon("hud/bronze")
def _(i):
    for x, y, a in ((10, 11, -20), (22, 12, 24), (16, 22, 0)):
        i.move(turn=a, cx=x, cy=y).blob(CARD, (x, y - 9), (x + 5.4, y + 1), (x + 3.4, y + 7), (x, y + 8.4), (x - 3.4, y + 7), (x - 5.4, y + 1), lit=.14).line(CARD, 1.6, (x - .6, y - 4), (x - .6, y + 5), lit=-.28, cut=False).home()


@icon("hud/time")
def _(i):
    i.oval(PAPER, 16, 16, 14.4, lit=-.25).oval(PAPER, 16, 16, 11, lit=.16, cut=False).line(BLACK, 3, (16, 16), (16, 8.4), flat=True, cut=False).line(BLACK, 3, (16, 16), (21.4, 18.6), flat=True, cut=False)


@icon("hud/kills")
def _(i):
    # A wilted flower, face down.
    i.cord(STEM, ((21, 31), (22, 18), (17, 7), (9, 9)), 3.6, lit=.1).leaf(STEM, 22, 24, 9, 64, lit=.1)
    for a in (120, 160, 200, 240):
        i.leaf(RED, 9.4, 10, 13, a, wide=.6, rib=False, lit=.12 if a > 180 else 0)
    i.oval(GOLD, 9.4, 10.4, 4, lit=.05)


@icon("hud/weight")
def _(i):
    bubble(i, RED).rect(PAPER, 13.6, 5, 18.4, 14.4, lit=.25, cut=False).oval(PAPER, 16, 19, 2.6, lit=.25, cut=False)


@icon("hud/room")
def _(i):
    i.rect(STEEL, 4, 1.4, 28, 30.6, lit=-.05).rect(LEAF, 8, 5.4, 24, 30.6, lit=.02).rect(FROST, 11, 9, 21, 15, lit=.25).oval(GOLD, 20.4, 20.6, 1.9, lit=.25, cut=False)


@icon("hud/damage")
def _(i):
    i.poly(RED, (28, 2), (30, 9), (13, 24), (8, 19), lit=.14).line(LEAF, 4.6, (5, 14), (18, 27), lit=.1).line(LEAF, 5, (3.4, 28.6), (10, 22), lit=.02)


@icon("hud/speed")
def _(i):
    for x in (3, 14.4):
        i.poly(STORM, (x, 4), (x + 6, 4), (x + 15, 16), (x + 6, 28), (x, 28), (x + 8.4, 16), lit=.1)


@icon("hud/heart")
def _(i):
    i.heart(BLOOD, 16, 17.4, 1.08, lit=.05).oval(BLOOD, 9.4, 11.4, 2.6, lit=.4, cut=False)


@icon("hud/lock")
def _(i):
    i.ring(STEEL, 16, 12, 7, 4, 180, 360, lit=.1).rect(STEEL, 7, 11, 11, 17, lit=.02, cut=False).rect(STEEL, 21, 11, 25, 17, lit=-.05, cut=False)
    i.rect(GOLD, 4, 15, 28, 30.6, lit=.05).oval(BLACK, 16, 21, 2.6, flat=True, cut=False).rect(BLACK, 14.8, 21, 17.2, 27, flat=True, cut=False)
