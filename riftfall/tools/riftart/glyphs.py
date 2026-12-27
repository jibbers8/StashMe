"""The city's lettering: street-sign capitals made of cut stems. Every bitmap is drawn by hand.

Thirteen rows tall. A stroke is three pixels wide and hollow: `#` is the wall, `o` the channel down the middle and `l` a leaf that has come out
of it. Two sheets are made from the same drawing. `title.png` is the letter asleep, white to grey so it can be tinted, and `title_sap.png` is
only what lights up when the sap comes through, to be laid over the first: once in its own colours and once in white.
"""
from PIL import Image

from .common import Noise, mix, ramp, rgb

GLYPHS = {
    "A": """
...####...
.##oooo##.
##oo##oo##
#oo#..#oo#
#o##..##o#
#o#....#o#
#o######o#
#oooooooo#
#o######o#
#o#....#o#
#o#....#o#
#o#....#o#
###....###""",
    "B": """
########..
#oooooo##.
#o####oo#.
#o#..##o#.
#o#..##o#.
#o####oo#.
#oooooo##.
#o####oo##
#o#..##oo#
#o#...##o#
#o#####oo#
#ooooooo##
#########.""",
    "C": """
..#######.
.##ooooo##
##oo####o#
#oo#..####
#o##......
#o#.......
#o#.......
#o#.......
#o##......
#oo#..####
##oo####o#
.##ooooo##
..#######.""",
    "D": """
########..
#oooooo##.
#o####oo##
#o#..##oo#
#o#...##o#
#o#....#o#
#o#....#o#
#o#....#o#
#o#...##o#
#o#..##oo#
#o####oo##
#oooooo##.
########..""",
    "E": """
#########
#ooooooo#
#o#######
#o#......
#o#....ll
#o#####ll
#ooooo#l.
#o#####..
#o#......
#o#......
#o#######
#ooooooo#
#########""",
    "F": """
#########
#ooooooo#
#o#######
#o#......
#o#....ll
#o#####ll
#ooooo#l.
#o#####..
#o#......
#o#......
#o#......
#o#......
###......""",
    "G": """
..#######.
.##ooooo##
##oo####o#
#oo#..####
#o##......
#o#..#####
#o#..#ooo#
#o#..###o#
#o##..##o#
#oo#..##o#
##oo####o#
.##oooooo#
..########""",
    "H": """
###....###
#o#....#o#
#o#....#o#
#o#....#o#
#o#....#o#
#o######o#
#oooooooo#
#o######o#
#o#....#o#
#o#....#o#
#o#....#o#
#o#....#o#
###....###""",
    "I": """
#####
#ooo#
##o##
.#o#.
.#o#.
.#o#.
.#o#.
.#o#.
.#o#.
.#o#.
##o##
#ooo#
#####""",
    "J": """
.....###
.....#o#
.....#o#
.....#o#
.....#o#
.....#o#
.....#o#
.....#o#
###..#o#
#o#..#o#
#o####o#
##oooo##
.######.""",
    "K": """
###...####
#o#..##oo#
#o#.##oo##
#o#.#oo##.
#o###o##..
#o##oo#...
#oooo##...
#o##oo##..
#o###oo#..
#o#.##o##.
#o#..#oo##
#o#..##oo#
###...####""",
    "L": """
###......
#o#......
#o#......
#o#......
#o#......
#o#......
#o#....l.
#o#...ll.
#o#...ll.
#o#...l..
#o######.
#oooooo#.
########.""",
    "M": """
####.....####
#oo##...##oo#
#ooo##.##ooo#
#oooo###oooo#
#o##oo#oo##o#
#o###ooo###o#
#o#.##o##.#o#
#o#..###..#o#
#o#.......#o#
#o#.......#o#
#o#.......#o#
#o#.......#o#
###.......###""",
    "N": """
####....###
#oo##...#o#
#ooo#...#o#
#oooo#..#o#
#o#oo##.#o#
#o##oo#.#o#
#o#.#oo##o#
#o#.##oo#o#
#o#..#oooo#
#o#...#ooo#
#o#...##oo#
#o#....#oo#
###....####""",
    "O": """
..######..
.##oooo##.
##oo##oo##
#oo#..#oo#
#o##..##o#
#o#....#o#
#o#....#o#
#o#....#o#
#o##..##o#
#oo#..#oo#
##oo##oo##
.##oooo##.
..######..""",
    "P": """
########..
#oooooo##.
#o####oo##
#o#..##oo#
#o#...##o#
#o#..##oo#
#o####oo##
#oooooo##.
#o#####...
#o#.......
#o#.......
#o#.......
###.......""",
    "Q": """
..######..
.##oooo##.
##oo##oo##
#oo#..#oo#
#o##..##o#
#o#....#o#
#o#....#o#
#o#.####o#
#o###oo#o#
#oo##oooo#
##oo##oo##
.##oooooo#
..########""",
    "R": """
########..
#oooooo##.
#o####oo##
#o#..##oo#
#o#...##o#
#o#..##oo#
#o####oo##
#oooooo##.
#o###oo#..
#o#.##oo#.
#o#..##oo#
#o#...##o#
###....###""",
    "S": """
..#######.
.##ooooo##
##oo####o#
#oo#..####
#oo###....
##oooo##..
.###oooo#.
...###oo##
.....##oo#
####..#oo#
#o####oo##
##ooooo##.
.#######..""",
    "T": """
###########
#ooooooooo#
####ooo####
l..##o##...
ll..#o#....
ll..#o#....
.l..#o#....
....#o#....
....#o#....
....#o#....
....#o#....
....#o#....
....###....""",
    "U": """
###....###
#o#....#o#
#o#....#o#
#o#....#o#
#o#....#o#
#o#....#o#
#o#....#o#
#o#....#o#
#o##..##o#
#oo#..#oo#
##oo##oo##
.##oooo##.
..######..""",
    "V": """
###....###
#o#....#o#
#o#....#o#
#o##..##o#
#oo#..#oo#
##o#..#o##
.#o#..#o#.
.#o####o#.
.#oo##oo#.
.##o##o##.
..#oooo#..
..##oo##..
...####...""",
    "W": """
###.......###
#o#.......#o#
#o#.......#o#
#o#.......#o#
#o#..###..#o#
#o#.##o##.#o#
#o###ooo###o#
#o##oo#oo##o#
#oooo###oooo#
#ooo##.##ooo#
#oo##...##oo#
#o##.....##o#
###.......###""",
    "X": """
###....###
#o##..##o#
#oo#..#oo#
##oo##oo##
.##oooo##.
..##oo##..
...#oo#...
..##oo##..
.##oooo##.
##oo##oo##
#oo#..#oo#
#o##..##o#
###....###""",
    "Y": """
###....###
#o##..##o#
#oo#..#oo#
##oo##oo##
.##oooo##.
..##oo##..
...#oo#..l
...#oo#.ll
...#oo#ll.
...#oo#l..
...#oo#...
...#oo#...
...####...""",
    "Z": """
##########
#oooooooo#
#######oo#
.....##o##
....##oo#.
...##oo##.
..##oo##..
.##oo##...
.#oo##....
##o##.....
#oo#######
#oooooooo#
##########""",
    "0": """
.#######.
##ooooo##
#oo###oo#
#o##.##o#
#o#...#o#
#o#...#o#
#o#...#o#
#o#...#o#
#o#...#o#
#o##.##o#
#oo###oo#
##ooooo##
.#######.""",
    "1": """
..###..
.##o#..
##oo#..
#ooo#..
###o#..
..#o#..
..#o#..
..#o#..
..#o#..
..#o#..
###o###
#ooooo#
#######""",
    "2": """
.#######.
##ooooo##
#oo###oo#
####.##o#
.....##o#
....##oo#
...##oo##
..##oo##.
.##oo##..
##oo##...
#ooo#####
#ooooooo#
#########""",
    "3": """
.#######.
##ooooo##
#oo###oo#
####.##o#
.....##o#
..####oo#
..#oooo##
..####oo#
.....##o#
####.##o#
#oo###oo#
##ooooo##
.#######.""",
    "4": """
###......
#o#..###.
#o#..#o#.
#o#..#o#.
#o#..#o#.
#o#..#o#.
#o####o##
#ooooooo#
######o##
.....#o#.
.....#o#.
.....#o#.
.....###.""",
    "5": """
#########
#ooooooo#
#o#######
#o#......
#o######.
#oooooo##
######oo#
.....##o#
......#o#
####.##o#
#oo###oo#
##ooooo##
.#######.""",
    "6": """
..######.
.##oooo#.
##oo####.
#oo##....
#o######.
#oooooo##
#oo###oo#
#o##.##o#
#o#...#o#
#o##.##o#
#oo###oo#
##ooooo##
.#######.""",
    "7": """
#########
#ooooooo#
#######o#
.....#oo#
....##o##
....#oo#.
...##o##.
...#oo#..
...#o##..
...#o#...
...#o#...
...#o#...
...###...""",
    "8": """
.#######.
##ooooo##
#oo###oo#
#o##.##o#
#o##.##o#
##o###o##
.#ooooo#.
##o###o##
#o##.##o#
#o##.##o#
#oo###oo#
##ooooo##
.#######.""",
    "9": """
.#######.
##ooooo##
#oo###oo#
#o##.##o#
#o#...#o#
#o##.##o#
#oo###oo#
##oooooo#
.######o#
....##oo#
.####oo##
.#oooo##.
.######..""",
    "'": """
###
#o#
#o#
###
.#.
...
...
...
...
...
...
...
...""",
    "-": """
......
......
......
......
......
######
#oooo#
######
......
......
......
......
......""",
    ":": """
...
...
...
###
#o#
###
...
...
###
#o#
###
...
...""",
    "!": """
.l.
lll
lll
#o#
#o#
#o#
#o#
###
...
###
#o#
#o#
###""",
    ".": """
...
...
...
...
...
...
...
...
...
...
###
#o#
###""",
    ",": """
....
....
....
....
....
....
....
....
....
.###
.#o#
.#o#
###.""",
    "?": """
.######.
##oooo##
#oo##oo#
####.#o#
....##o#
...##oo#
..##oo##
..#oo##.
..####..
........
..###...
..#o#...
..###...""",
    "&": """
..#####...
.##ooo##..
.#oo#oo#..
.#o###o#..
.#oo#oo#..
.##ooo##..
##oooo#ll.
#oo##oo#ll
#o##.#ooo#
#o##.##oo#
#oo####oo#
##ooooo#o#
.########.""",
}
ORDER = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789'-:!.,?&"
SAP = ramp("#c25a12", "#ea8a1f", "#fbb03a", "#ffe08a")
LEAF = ramp("#3f8a3c", "#74b84a", "#b9e070")


def cells(ch):
    rows = GLYPHS[ch].split("\n")[1:]
    assert len(rows) == 13 and all(len(r) == len(rows[0]) for r in rows), (ch, [len(r) for r in rows])
    return {(x, y): c for y, r in enumerate(rows) for x, c in enumerate(r) if c != "."}


def asleep(on):
    """Raised strokes lit from the top left, a shaded channel down the middle, a dark edge all round. Shifted by one so the edge fits."""
    px = {}
    for (x, y), c in on.items():
        if c == "o":
            # Shallow enough that a small letter still reads as one stroke and not as two lines.
            v = 138 if on.get((x, y - 1)) == "o" or on.get((x - 1, y)) == "o" else 112
        elif c == "l":
            v = 186 if on.get((x - 1, y)) != "l" else 150
        else:
            up, left = (x, y - 1) not in on, (x - 1, y) not in on
            v = 255 if up or left else 234 if (x + 1, y) in on and (x, y + 1) in on else 196
            v -= y * 2
        px[(x + 1, y + 1)] = (v, v, v, 255)
    edge = {}
    for x, y in px:
        for dx in (-1, 0, 1):
            for dy in (-1, 0, 1):
                p = (x + dx, y + dy)
                if p not in px:
                    edge[p] = (18, 20, 20, 255)
    # A second dark row below, so the letter stands off whatever is behind it.
    for x, y in list(edge):
        p = (x, y + 1)
        if p not in px and p not in edge and y < 15:
            edge[p] = (18, 20, 20, 150)
    px.update(edge)
    return px


GRAIN = Noise("sap-letters", 64, 4)


def awake(on, k, white):
    """What shows once the sap is through. In white, it can be any other colour the city needs to say something in."""
    px = {}
    flow = ramp("#8c8c8c", "#b8b8b8", "#dcdcdc", "#ffffff") if white else SAP
    for (x, y), c in on.items():
        if c == "o":
            v = GRAIN(x + k * 11, y * 2 + k * 5)
            px[(x + 1, y + 1)] = flow[3 if v > .80 else 2 if v > .42 else 1] + (255,)
        elif c == "l":
            px[(x + 1, y + 1)] = (flow if white else LEAF)[2 if on.get((x - 1, y)) != "l" and on.get((x, y - 1)) != "l" else 1] + (255,)
        elif any(on.get((x + a, y + b)) == "o" for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1))):
            # The wall round a full channel is lit from inside.
            px[(x + 1, y + 1)] = (rgb("#ffffff") if white else mix("#ffb84a", "#fff2c8", .75)) + (70 if on.get((x, y + 1)) == "o" or on.get((x + 1, y)) == "o" else 35,)
    return px


def paint(im, top, draw):
    for i, ch in enumerate(ORDER):
        for (x, y), c in draw(cells(ch), i).items():
            assert 0 <= x < 16 and 0 <= y < 16, "glyph %s leaves its cell" % ch
            im.putpixel((i % 16 * 16 + x, top + i // 16 * 16 + y), c)


def sheet(lit):
    """Asleep, one sheet. Awake, two under each other: sap, and white."""
    im = Image.new("RGBA", (256, 128 if lit else 64), (0, 0, 0, 0))
    if lit:
        paint(im, 0, lambda on, i: awake(on, i, False))
        paint(im, 64, lambda on, i: awake(on, i, True))
    else:
        paint(im, 0, lambda on, i: asleep(on))
    return im
