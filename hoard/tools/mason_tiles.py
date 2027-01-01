#!/usr/bin/env python3
"""Draws every tile that people's buildings, furniture and lamps are made of: python3 tools/mason_tiles.py [sheet.png]
16 x 16, five to eight colours each, dark end of every palette towards blue, light end towards yellow. Always comes out the same."""
import os, random, sys
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.join(HERE, '..', 'src', 'main', 'resources', 'assets', 'hoard', 'tiles')
made = []


def rgb(h, a=255):
    return int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16), a


def pal(s):
    return [rgb(h) for h in s.split()]


class Tile:
    """Tones are numbers into a palette, dark to light; None is a hole. Everything wraps, so tiles meet."""
    def __init__(self, name, palette, tone=0):
        self.name, self.p = name, pal(palette) if isinstance(palette, str) else palette
        self.t = [[tone] * 16 for _ in range(16)]
        self.r = random.Random(name)

    def put(self, x, y, t):
        self.t[int(y) % 16][int(x) % 16] = t

    def get(self, x, y):
        return self.t[y % 16][x % 16]

    def add(self, x, y, d, low=0):
        t = self.get(x, y)
        if t is not None:
            self.put(x, y, max(low, min(len(self.p) - 1, t + d)))

    def rect(self, x, y, w, h, t):
        for j in range(h):
            for i in range(w):
                self.put(x + i, y + j, t)

    def art(self, x, y, rows, key='0123456789'):
        for j, row in enumerate(rows):
            for i, ch in enumerate(row):
                if ch == '.':
                    self.put(x + i, y + j, None)
                elif ch != ' ':
                    self.put(x + i, y + j, key.index(ch))

    def dash(self, n, d, w=(1, 3), low=1, area=(0, 0, 16, 16)):
        """Short flat marks, the way wear looks in stone and wood."""
        for _ in range(n):
            x, y, l = area[0] + self.r.randrange(area[2]), area[1] + self.r.randrange(area[3]), self.r.randint(*w)
            for i in range(l):
                self.add(x + i, y, d, low)

    def stones(self, rects, base=3, spread=1, mark=1):
        """Dressed or rough stones: lit along the top and left, dark along the bottom, a few marks each. What is between is the mortar."""
        for x, y, w, h in rects:
            b = base + (self.r.choice([-spread, 0, 0, spread]) if spread else 0)
            self.rect(x, y, w, h, b)
            for i in range(w):
                if self.r.random() < .85: self.add(x + i, y, 1)
                if self.r.random() < .9: self.add(x + i, y + h - 1, -1, 1)
            for j in range(1, h - 1):
                if self.r.random() < .6: self.add(x, y + j, 1)
                if self.r.random() < .6: self.add(x + w - 1, y + j, -1, 1)
            for _ in range(mark):
                i, j, d = self.r.randrange(max(1, w - 2)), self.r.randrange(1, max(2, h - 1)), self.r.choice([-1, 1])
                for k in range(self.r.randint(1, 3)):
                    if i + k < w - 1: self.add(x + i + k, y + j, d, 1)

    def crack(self, x, y, n, t=0):
        for _ in range(n):
            self.put(x, y, t)
            self.add(x + 1, y, 1)
            y += 1
            x += self.r.choice([-1, 0, 0, 1])

    def moss(self, colours, much, where='bottom'):
        """Laid over the rest in its own colours: gathers at the foot, or in tufts anywhere."""
        at = len(self.p)
        self.p = self.p + pal(colours)
        if where == 'bottom':
            for x in range(16):
                top = 16 - much + self.r.choice([-3, -1, 0, 0, 1, 2])
                for y in range(top, 16):
                    if self.r.random() < .9: self.put(x, y, at + (self.r.choice([2, 3]) if y == top else self.r.choice([0, 1, 1, 2])))
        else:
            for _ in range(much):
                x, y = self.r.randrange(16), self.r.randrange(16)
                for i, j, v in ((0, 0, 2), (1, 0, 3), (2, 0, 2), (0, 1, 1), (1, 1, 1), (2, 1, 0), (3, 1, 0), (-1, 1, 1)):
                    if self.r.random() < .85: self.put(x + i, y + j, at + v)
        return self

    def copy(self, name):
        o = Tile(name, list(self.p))
        o.t = [r[:] for r in self.t]
        return o

    def turned(self, name):
        o = self.copy(name)
        o.t = [[self.t[x][y] for x in range(16)] for y in range(16)]
        return o

    def save(self):
        im = Image.new('RGBA', (16, 16))
        for y in range(16):
            for x in range(16):
                t = self.t[y][x]
                im.putpixel((x, y), (0, 0, 0, 0) if t is None else self.p[t])
        im.save(os.path.join(OUT, self.name + '.png'))
        made.append(self.name)
        return self


MOSS = '3c4a2c 55632f 6f7a36 8d9142'

# ---- dressed stone: two courses of big blocks, joints broken. Four of each, mixed as the wall goes up
HEW = '46424c 57525b 696367 7a736f 8c8478 9f9784 b3aa95'
FULL = [(1, 0, 15, 7), (0, 8, 7, 7), (8, 8, 8, 7)]
OTHER = [(0, 0, 9, 7), (10, 0, 6, 7), (4, 8, 15, 7)]


def ashlar(stem, p, courses=(FULL, OTHER), moss=MOSS, base=3):
    a = Tile(stem, p); a.stones(courses[0], base); a.save()
    b = Tile(stem + '_b', p); b.stones(courses[1], base); b.save()
    c = Tile(stem + '_crack', p); c.stones(courses[0], base, mark=2); c.crack(11, 1, 6); c.crack(3, 9, 5); c.put(8, 7, 1); c.put(1, 0, 0); c.put(2, 0, 1); c.put(15, 14, 0); c.save()
    m = Tile(stem + '_moss', p); m.stones(courses[1], base); m.moss(moss, 6).save()


ashlar('hew', HEW)
PALE = '4a4a52 6d6a68 8c867c a59d8c bbb29b cec6ac ded8c2'
ashlar('pale', PALE)
# Ash has settled on all of it, which is as well: in there anything darker cannot be made out
FORGE = '1f1d25 3a3740 524d55 6a646a 80787b 988f8d b3a9a0'
ashlar('forge', FORGE, moss='3a3236 54474a 6b5a55 82705f')


def trim(name, p, tone=4):
    t = Tile(name, p, tone)
    for i in range(16):
        t.put(i, 0, tone + 1); t.put(i, 15, tone - 2); t.put(i, 14, tone - 1)
        t.put(0, i, tone + 1 if i < 14 else tone - 1); t.put(15, i, tone - 1)
    t.put(15, 0, tone); t.put(0, 15, tone - 2)
    t.dash(5, -1, (2, 4), 2, (2, 2, 10, 11)); t.dash(4, 1, (1, 3), 2, (2, 2, 10, 11))
    return t.save()


trim('hew_trim', HEW); trim('pale_trim', PALE); trim('forge_trim', FORGE, 3)


def rubble(name, p, other=False, moss=0, base=3):
    t = Tile(name, p)
    rects = [(0, 0, 5, 4), (6, 0, 6, 5), (13, 0, 3, 4), (0, 5, 3, 5), (4, 6, 5, 4), (10, 6, 6, 3), (1, 11, 6, 4), (8, 11, 4, 4), (13, 10, 3, 5)]
    if other: rects = [(2, 0, 6, 4), (9, 0, 3, 6), (13, 0, 4, 4), (0, 5, 4, 4), (5, 5, 3, 5), (9, 7, 6, 3), (1, 10, 3, 5), (5, 11, 7, 4), (13, 11, 3, 4)]
    t.stones(rects, base, 1, 1)
    if moss: t.moss(MOSS, moss)
    return t.save()


RUB = '322f36 4c474b 615a58 766e66 8b8274 a19683 b7ab94'
rubble('rubble', RUB); rubble('rubble_b', RUB, True); rubble('rubble_moss', RUB, True, 7)

# ---- floors and streets
t = Tile('cobble', '37333a 514b4e 665f5d 7a726b 8e8579 a2988a')
t.stones([(0, 0, 4, 3), (5, 0, 5, 3), (11, 0, 4, 3), (2, 4, 5, 3), (8, 4, 4, 3), (13, 4, 4, 3), (0, 8, 5, 3), (6, 8, 4, 3), (11, 8, 4, 3), (1, 12, 4, 3), (6, 12, 5, 3), (12, 12, 4, 3)], 3, 1, 0); t.save()
FLAG = '3a363c 5a5455 70695f 827a6d 968d7c aba18c'
FLAGS = [(0, 0, 9, 9), (10, 0, 6, 5), (10, 6, 6, 9), (0, 10, 4, 5), (5, 10, 4, 5)]
t = Tile('flag', FLAG); t.stones(FLAGS, 3, 1, 2); t.save()
t = Tile('flag_b', FLAG); t.stones([(0, 0, 6, 7), (7, 0, 9, 7), (0, 8, 10, 7), (11, 8, 5, 7)], 3, 1, 2); t.crack(9, 1, 5); t.put(6, 7, 1); t.save()
t = Tile('checker', '2f2b33 3f3a42 4d4750 8b8272 a3997f b9ae92')
for y in range(16):
    for x in range(16): t.put(x, y, 1 if (x < 8) == (y < 8) else 4)
for x in range(8): t.put(x, 0, 2); t.put(x + 8, 8, 2); t.put(x + 8, 0, 5); t.put(x, 8, 5); t.put(x, 7, 0); t.put(x + 8, 15, 0); t.put(x + 8, 7, 3); t.put(x, 15, 3)
t.dash(6, 1, (1, 2), 1); t.save()

TOMB = '25262e 383a42 4b4d52 5f605f 74736b 8b8878'
t = Tile('tomb', TOMB); t.stones([(0, 0, 16, 15)], 3, 0, 5); t.dash(9, -1, (2, 5)); t.dash(5, 1, (1, 3)); t.save()
t = Tile('tomb_mark', TOMB); t.stones([(0, 0, 16, 15)], 3, 0, 2)
t.art(4, 3, ['  1111  ', ' 1    1 ', '1  11  1', '1 1  1 1', '1 1   1 ', '1  1    ', ' 1  111 ', '  11   1', '      1 ']); t.save()
MEN = '2d2f38 44464c 5a5a5a 706e67 878373 9d9880 8f8a4a b5a24f'
for n in ('menhir', 'menhir_b'):
    t = Tile(n, MEN, 3)
    t.dash(14, -1, (2, 5)); t.dash(9, 1, (1, 4))
    for _ in range(3):
        x, y = t.r.randrange(16), t.r.randrange(16)
        for i, j in ((0, 0), (1, 0), (0, 1), (1, 1), (2, 1)): t.put(x + i, y + j, t.r.choice([6, 6, 7]))
    t.save()
t = Tile('rune', '2d2f38 44464c 5a5a5a 706e67 878373 9d9880 4b86a8 8fd6e6 dffcff', 3); t.dash(12, -1, (2, 5)); t.dash(6, 1, (1, 3))
t.art(4, 1, ['   7   ', '  787  ', ' 7 8 7 ', '7  8  7', '   8   ', ' 77877 ', '   8   ', '7  8  7', ' 7 8 7 ', '  787  ', '   7   ', '   7   ', '  7 7  ']); t.save()

# ---- brick, plaster
t = Tile('brick', '403538 5f433e 745047 8a6153 9f7562 b58d76', 1)
for j in range(4):
    for i in range(2): t.stones([(i * 8 + (4 if j % 2 else 0), j * 4, 7, 3)], 3, 1, 0)
for x in range(16):
    for y in (3, 7, 11, 15): t.put(x, y, 0)
t.save()


def plaster(stem, p):
    for n, worn in ((stem, 0), (stem + '_worn', 1)):
        t = Tile(n, p + ' 6b4a35 8a6345 4b3329', 3)
        t.dash(7, -1, (2, 5), 1); t.dash(6, 1, (2, 4), 1)
        for _ in range(3):
            x, y = t.r.randrange(16), t.r.randrange(16)
            for i in range(3): t.add(x, y + i, -1, 1)
        for y in range(16):
            for x in range(16): t.put(x, y, min(5, t.get(x, y)))
        if worn:    # cracked, streaked with damp, and a chip gone where the crack turns
            for x in (2, 3, 6, 11, 12, 14):
                for y in range(t.r.randint(5, 13)): t.add(x, y, -1, 1)
            x = 9
            for y in range(16):
                t.put(x, y, 0); t.add(x + 1, y, 1)
                if y % 3 == 1: x += t.r.choice([-1, 1]); t.put(x, y, 0)
                if y == 6: hole = x
            for i, j, k in ((0, 6, 7), (1, 6, 6), (-1, 7, 7), (0, 7, 7), (1, 7, 6), (0, 8, 8), (1, 8, 8), (-1, 8, 8), (0, 9, 6), (2, 7, 1), (-2, 7, 1), (-1, 9, 1), (1, 9, 4)): t.put(hole + i, j, k)
        t.save()


plaster('lime', '8f8072 b5a58c cbbca0 d9ccb0 e6dabf f1e8d0')
plaster('ochre', '85603a a97c44 bd9050 cba05c d8b06c e4c285')
plaster('rose', '7d4a42 a0665a b37a6b c08979 cd9a88 d9ab98')
plaster('sage', '56604f 727c66 838d74 929b81 a2aa90 b3b99f')

# ---- wood
OAK = '33221f 4c3329 664633 7f5a3e 966e4a ae855a c49c6e'
OLD = '34353e 4c4d55 5f6066 717174 838280 97958f aba79d'
DARK = '1e1a1f 2f2829 403735 514541 63554d 776658 8c7967'


def grain(name, p, base=3, joints=((3, 5), (11, 12)), marks=14):
    """Boards lying flat, four to a tile. Few of them end within it, and the gaps are only a little darker than the wood, or it looks like brick."""
    t = Tile(name, p, base)
    tones = [base + d for d in t.r.choice([(0, 1, 0, -1), (0, -1, 1, 0), (1, 0, -1, 0)])]
    for j in range(4):
        t.rect(0, j * 4, 16, 4, tones[j])
        t.dash(3, -1, (4, 9), 1, (0, j * 4, 16, 3)); t.dash(2, 1, (3, 7), 1, (0, j * 4, 16, 3))
        for x in range(16): t.put(x, j * 4 + 3, max(0, tones[j] - 2) if t.r.random() < .8 else tones[j] - 1)
    for y, x in joints:
        for k in range(3): t.put(x, y - 1 - k, tones[y // 4] - 1)
        t.put(x + 1, y - 2, max(0, tones[y // 4] - 2)); t.put(x - 1, y - 2, max(0, tones[y // 4] - 2))
    return t


grain('plank', OAK).save()
t = grain('plank_old', OLD); t.crack(6, 4, 3); t.put(10, 9, 0); t.put(11, 9, 0); t.save()
grain('plank_dark', DARK).save()
grain('board', OAK).turned('board').save()
grain('board_old', OLD).turned('board_old').save()


def beam(name, p):
    """Upright; the lying one is the same turned over."""
    t = Tile(name, p, 3)
    for x in range(1, 15):
        b = t.r.choice([2, 3, 3, 3, 4])
        for y in range(16): t.put(x, y, b)
    for y in range(16):
        t.put(0, y, 1); t.put(1, y, 4); t.put(14, y, 2); t.put(15, y, 1)
    u = t.turned(name)
    u.dash(9, -1, (3, 6), 1, (0, 2, 16, 12)); u.dash(5, 1, (3, 6), 1, (0, 2, 16, 12))
    u.put(4, 7, 0); u.put(5, 7, 1); u.put(4, 8, 1)
    return u


b = beam('timber_lie', DARK); b.save(); b.turned('timber').save()
# Notches cut in the lying one: four and a stroke through, two rows of them. The last piece stops in the middle
def tally(name, groups):
    t = b.copy(name)
    for n, many in enumerate(groups):
        x0, y0 = n % 2 * 8, 2 + n // 2 * 6
        for k in range(min(many, 4)):
            for y in range(5): t.put(x0 + 1 + k * 2, y0 + y, 0); t.put(x0 + 2 + k * 2, y0 + y, 5 if y < 4 else 4)
        if many == 5:
            for i in range(8): t.put(x0 + i, y0 + 4 - (i + 1) // 2, 0)
    t.save()


tally('tally', (5, 5, 5, 5))
tally('tally_end', (5, 2))
t = Tile('timber_top', DARK, 4)
for r, v in ((8, 1), (7, 4), (5, 3), (4, 5), (2, 3), (1, 4)):
    for y in range(16):
        for x in range(16):
            if max(abs(x - 7.5), abs(y - 7.5)) < r: t.put(x, y, v)
t.crack(8, 1, 6, 1); t.save()


# ---- roofs: rows that overlap, lit at the lip, shadow under it
def tiled(name, p, wide, tall, base=3, round_=False, moss=0):
    t = Tile(name, p); top = len(t.p) - 1
    for j in range(16 // tall):
        for i in range(-1, 16 // wide + 1):
            x, y, b = i * wide + (wide // 2 if j % 2 else 0), j * tall, base + t.r.choice([-1, 0, 0, 0, 1])
            for a in range(wide):
                for c in range(tall):
                    v = b - 1 if c == 0 else b + 1 if c == tall - 1 else b
                    if a == wide - 1: v = 1
                    if a == 0 and c: v = min(top, v + 1)
                    if round_ and c == tall - 1 and a in (0, wide - 2, wide - 1): v = 0
                    t.put(x + a, y + c, v)
    if moss: t.moss(MOSS, moss, 'some')
    return t.save()


CLAY = '3e2226 5e2d2b 7a3a30 944a37 ab5e42 c07852 d2946a'
tiled('roof', CLAY, 4, 4, round_=True); tiled('roof_b', CLAY, 4, 4, round_=True); tiled('roof_moss', CLAY, 4, 4, round_=True, moss=5)
SLATE = '1f2230 2f3444 3e4557 4e5668 5f687a 737c8c 8a929e'
tiled('slates', SLATE, 4, 4); tiled('slates_b', SLATE, 4, 4); tiled('slates_moss', SLATE, 4, 4, moss=4)
SHIN = '2b2526 423834 574a41 6d5d4e 83715d 99866d ad9a80'
tiled('shake', SHIN, 4, 8); tiled('shake_b', SHIN, 4, 8)
STRAW = '423a33 5e5446 766a55 8c7f64 a19475 b7ab88 cbc09c'
for n, m in (('thatch', 0), ('thatch_moss', 5)):
    t = Tile(n, STRAW, 3)
    for x in range(16):
        y, k = t.r.randrange(16), 0
        while k < 16:
            v, l = t.r.choice([2, 3, 3, 4, 5]), t.r.randint(4, 7)
            for i in range(l): t.put(x, y + k + i, v)
            t.put(x, y + k + l, 1); k += l + 1
    if m: t.moss(MOSS, m, 'some')
    t.save()
t = Tile('thatch_end', STRAW, 1)
for y in range(16):
    for x in range(16): t.put(x, y, t.r.choice([1, 2, 3, 4, 5]) if (x + y * 3) % 4 else 0)
t.save()


# ---- glass, leaded in lozenges
def panes(name, glass, lead):
    t = Tile(name, glass + ' ' + lead); n = len(glass.split())
    for y in range(16):
        for x in range(16):
            t.put(x, y, n if (x + y) % 8 == 0 or (x - y) % 8 == 0 else 1 + random.Random((x + y) % 16 // 8 * 7 + (x - y) % 16 // 8 * 3 + len(name)).randrange(n - 1))
    for x, y in ((3, 7), (4, 6), (11, 7), (7, 13), (12, 14), (8, 3)): t.put(x, y, n - 1)
    return t.save()


panes('pane_lit', 'c06a24 dc8c34 f0ac48 fbcb6a ffe7a0', '3a2620')
panes('pane_dark', '1d2532 2a3446 35435a 45566e', '15151c')
panes('stain_red', '6b1420 96202a c43a34 e8664a', '17121a'); panes('stain_blue', '1a2a68 26409a 3c66c4 6ea0e4', '17121a')
panes('stain_gold', 'a4601c d08a2a f0b444 ffe08a', '17121a'); panes('stain_green', '1c4a38 2c7050 4a9a68 8acc8c', '17121a')

# ---- iron and other metal
IRON = '16161c 24252d 34363f 484a53 5e606a 787a82 979aa0'
t = Tile('iron', IRON, 2)
for i in range(16): t.put(i, 0, 4); t.put(0, i, 3); t.put(i, 15, 0); t.put(15, i, 1)
for x, y in ((2, 2), (13, 2), (2, 13), (13, 13)): t.put(x, y, 5); t.put(x, y + 1, 1)
t.dash(6, 1, (1, 4), 1, (3, 3, 9, 9)); t.dash(4, -1, (1, 3), 1, (3, 3, 9, 9)); t.save()
t = Tile('iron_cold', '17151b 28242a 3a3336 4e4342 63534d 7a665a 93402a', 2)
t.dash(16, 1, (2, 6)); t.dash(12, -1, (2, 5)); t.crack(4, 2, 5); t.crack(12, 8, 6); t.save()
t = Tile('brass', '4a2f1a 744b21 9c6c2a c08f3a dcb352 f3d781', 3)
for i in range(16): t.put(i, 0, 5); t.put(0, i, 4); t.put(i, 15, 1); t.put(15, i, 2)
t.dash(5, 1, (2, 4), 2); t.dash(4, -1, (1, 3), 2); t.save()
# Organ pipes: tin gone dull. Shaded from the middle outwards, so that a pipe of any width is round
TIN = '1d1f2a 343843 545a5e 7b7f78 a5a48f d3cda9 24372c 3f5a3a 66803f'
def pipe(name):
    t = Tile(name, TIN)
    for x in range(16):
        d = abs(x - 6.5)
        for y in range(16): t.put(x, y, 5 if d < 1 else 4 if d < 2 else 3 if d < 4 else 2 if d < 6 else 1)
    t.dash(9, -1, (1, 2)); t.dash(4, 1, (1, 2))
    return t
t = pipe('pipe')
for x in range(16): t.add(x, 0, -1); t.add(x, 1, 1)
t.save()
# where it speaks: a slot with a lip over it, narrow enough for the thinnest and wide enough for the widest
t = pipe('pipe_mouth')
for x in range(3, 13): t.put(x, 9, 0); t.put(x, 10, 0); t.put(x, 11, 5 if x < 9 else 4); t.put(x, 12, 1)
for y in range(3, 9):
    k = (y - 1) // 2
    t.put(7 - k, y, 1); t.put(8 + k, y, 2); t.rect(8 - k, y, 2 * k, 1, 4)
t.save()
t = pipe('pipe_weed')
for x in range(16):
    n = t.r.randint(3, 13)
    for y in range(n): t.put(x, 15 - y, 8 if y == n - 1 else 7 if (x + y) % 3 else 6)
t.save()
# Four white keys to a block, their near ends to the east. The black ones lie over the gaps, two and then one
t = Tile('keys', '15121a 3a3038 7d6c57 b9a583 d9c9a2 efe4c4', 4)
for y in range(16):
    if y % 4 == 3: t.rect(0, y, 16, 1, 2)
    elif y % 4 == 0: t.rect(0, y, 16, 1, 5)
    t.put(15, y, 3 if y % 4 < 3 else 2)
for y in (3, 7, 15): t.rect(0, y - 1, 10, 3, 0); t.rect(0, y, 9, 1, 1)
t.save()
# A shelf of fungus: rings of growth from above, a pale lip from the side
t = Tile('bracket', '3b2418 6b3d22 9a5a2c c4833d dfae63 f3dca0', 2)
for y in range(16):
    for x in range(16): t.put(x, y, (1, 2, 3, 2, 4, 3, 2)[int(((x - 7.5) ** 2 + (y + 5) ** 2) ** .5 + t.r.random() * .7) % 7])
t.dash(6, -1); t.save()
t = Tile('bracket_side', '3b2418 6b3d22 9a5a2c c4833d dfae63 f3dca0', 1)
for x in range(16):
    for y in range(8): t.put(x, y, (3, 2, 4, 5, 5, 4, 1, 0)[y])
    if x % 3 == 0: t.put(x, 5, 3)
t.save()
# Geraniums in a clay pot
t = Tile('potted', '4a2018 7c3a26 a8583a c97a52 1f3a22 35602c 5a8a38 7a1420 c22a2c ee6a4a', None)
t.art(2, 0, ['     89     ', '  8 88  87  ', ' 8987  899  ', '  78 5 878  ', '  5 6589 6  ', '  56 5 5665 ', ' 5665655 5  ', '  45655565  ', '   455654   ', '  32222221  ', '  32222211  ', '   211110   ', '   322211   ', '   322211   ', '   322210   ', '    2110    '])
t.save()
t = Tile('bars', IRON, None)
for x in (2, 7, 12):
    for y in range(16): t.put(x, y, 4); t.put(x + 1, y, 1 if y % 5 else 2)
for y in (3, 11):
    for x in range(16): t.put(x, y, 5 if x % 5 else 3); t.put(x, y + 1, 1)
t.save()
t = Tile('slag', '141217 231e23 332b2e 463a3a 5b4a45 74594b'); t.stones([(0, 0, 7, 6), (8, 1, 7, 4), (2, 7, 5, 4), (8, 6, 8, 6), (0, 12, 6, 3), (7, 13, 7, 3)], 3, 1, 2); t.save()
t = Tile('coal', '0d0d12 18181f 25262e 363843 50535f'); t.stones([(0, 0, 5, 4), (6, 0, 4, 5), (11, 0, 5, 3), (1, 5, 4, 4), (6, 6, 5, 3), (12, 4, 4, 5), (0, 10, 6, 5), (7, 10, 4, 5), (12, 10, 4, 5)], 2, 1, 1); t.save()
t = Tile('embers', '1c1216 3a1c1a 7d2616 c4461a ee7c28 ffbb4c ffeaa0')
t.stones([(0, 0, 4, 4), (5, 0, 5, 3), (11, 0, 4, 4), (1, 5, 5, 4), (7, 4, 4, 5), (12, 5, 4, 4), (0, 10, 4, 5), (5, 10, 6, 4), (12, 10, 4, 5)], 1, 0, 0)
for y in range(16):
    for x in range(16):
        if t.get(x, y) in (0, 1) and t.r.random() < .45: t.put(x, y, t.r.choice([2, 3, 3, 4, 5]))
for x, y in ((4, 4), (10, 3), (6, 9), (11, 9), (4, 14)): t.put(x, y, 6); t.put(x + 1, y, 5); t.put(x, y + 1, 4)
t.save()

# ---- lamps. Where each candle is on its tile follows the boxes of Form.CANDLES
t = Tile('lantern', '17161c 2c2b33 45434c d87c2a f2a740 ffd878 fff4c4', 4)
for y in range(16):
    for x in range(16):
        d = abs(x - 7.5) + abs(y - 9) * .8; t.put(x, y, 6 if d < 3 else 5 if d < 5 else 4 if d < 7.5 else 3)
for i in range(16):
    for k in (0, 1, 2, 13, 14, 15): t.put(k, i, 1 if k != 2 else 2); t.put(i, k, 1 if k != 2 else 2)
    t.put(7, i, 1); t.put(8, i, 1)
t.save()
t = Tile('lantern_top', '17161c 2c2b33 45434c 5e5c66', 1)
for i in range(3, 13): t.put(i, 3, 3); t.put(3, i, 2); t.put(i, 12, 0)
t.rect(6, 6, 4, 4, 2); t.save()
WAX = '9a7650 c7a878 e2cb9c f2e4bd fff6da'
# The shader makes whatever is bright in a lamp's tile shine by itself: so the wax is dim, but for the part the flame shows through
t = Tile('candle', '4e4038 6a5847 847058 9c8768 d09a58 e8641c ffa832 ffe27a fffbe0', 2)
for x in range(16):
    kind = {1: 1, 6: 1, 3: 2, 4: 2, 2: 3, 5: 3}.get(x // 2, 0)
    top, left = {0: 16, 1: 10, 2: 2, 3: 6}[kind], x % 2 == 0
    for y in range(16): t.put(x, y, 4 if y < top + 4 and left else 3 if y < top + 5 or left and y < top + 8 else 2 if left or y < top + 7 else 1)
    if kind:
        t.put(x, top, 7 if left else 6); t.put(x, top + 1, 8 if left else 7); t.put(x, top + 2, 5 if left else 6)
t.put(6, 8, 3); t.put(6, 9, 3); t.put(9, 11, 3); t.put(2, 14, 3)
t.save()
t = Tile('candle_top', 'ffa832 ffe27a fffbe0', 1); t.rect(4, 4, 8, 8, 2); t.save()
t = Tile('wax', WAX, 3); t.dash(9, -1, (1, 2), 1)
for x in range(16):
    l = t.r.choice([1, 2, 3, 5, 8])
    for y in range(l): t.put(x, y, 4)
    t.put(x, l, 1)
t.save()
t = Tile('torch', DARK + ' d8541c ff9a2c ffd060 fff3b8', 3)
for y in range(16):
    for x in range(16):
        t.put(x, y, (10 if 6 < x < 9 and y > 2 else 9 if y > 2 else 8 if y > 0 else 7) if y < 6 else 0 if y < 8 else 4 if x < 8 else 2)
t.save()

# ---- things
t = Tile('barrel', OAK + ' 5b5a62 8a8a90', 3)
for x in range(16):
    for y in range(16): t.put(x, y, 1 if x % 5 == 0 else 4 if x % 5 == 1 else 3)
t.dash(8, -1, (1, 2), 1)
for y in (2, 12):
    for x in range(16): t.put(x, y, 8 if x % 7 == 3 else 7); t.put(x, y + 1, 0)
t.save()
t = grain('barrel_top', OAK); t.p = t.p + pal('5b5a62')
for i in range(16):
    for k in (0, 15): t.put(i, k, 7); t.put(k, i, 7)
t.save()
t = grain('crate', OAK, 4)
for i in range(2, 14): t.put(i, i, 5); t.put(i, i + 1, 2)
for i in range(16):
    for k in (0, 1, 14, 15): t.put(i, k, 3 if k in (1, 14) else 2); t.put(k, i, 3 if k in (1, 14) else 2)
for x, y in ((1, 1), (14, 1), (1, 14), (14, 14)): t.put(x, y, 0)
t.save()
t = Tile('sack', '4c3a2a 6e583e 8a7150 a58b64 bda37a d2bb94', 3)
for y in range(16):
    for x in range(16):
        if (x + y) % 4 == 0: t.add(x, y, -1)
        if (x - y) % 4 == 0: t.add(x, y, 1)
for x in range(16): t.put(x, 3, 1); t.put(x, 2, 5)
t.save()
t = Tile('books', '2a1a18 7a2f2a 2f4a5e 4d5f38 a5792f 6b4a7a d8c49a 46301f')
x = 0
for w, c, h in ((3, 0, 6), (2, 1, 5), (3, 2, 6), (2, 3, 6), (3, 4, 5), (3, 0, 6)):
    for y0, dc in ((1, 0), (9, 2)):
        t.rect(x, y0 + 6 - h, w - 1, h, 1 + (c + dc) % 5); t.put(x, y0 + 7 - h, 6); t.put(x + w - 2, y0 + 7 - h, 6)
    x += w
for i in range(16): t.put(i, 7, 7); t.put(i, 15, 7); t.put(i, 0, 7 if i % 3 else 0)
t.save()
t = Tile('hay', STRAW, 3)
for y in range(16):
    x = 0
    while x < 16:
        l, v = t.r.randint(2, 6), t.r.choice([2, 3, 4, 4, 5])
        for i in range(l): t.put(x + i, y, v)
        x += l
for x in range(16): t.put(x, 4, 1); t.put(x, 11, 1)
t.save()
t = Tile('soil', '2a1c1c 3d2925 50372d 634638 775845', 2)
for y in range(16):
    for x in range(16): t.put(x, y, [3, 4, 3, 1][y % 4] if t.r.random() < .8 else 2)
t.save()


def cloth(name, p, stripe=None, border=False):
    t = Tile(name, p, 3)
    for y in range(16):
        for x in range(16): t.put(x, y, 3 if (x + y) % 2 else 2)
    for x in (3, 4, 9, 10, 14):
        for y in range(16): t.add(x, y, 1 if x in (4, 10) else -1)
    n = len(t.p)
    if stripe:
        t.p = t.p + pal(stripe)
        for y in range(16):
            for x in range(16):
                if x // 4 % 2: t.put(x, y, n + (x + y) % 2)
    if border:
        t.p = t.p + pal('9c6c2a dcb352')
        for i in range(16):
            for k in (1, 14): t.put(i, k, n + i % 2); t.put(k, i, n + i % 2)
    return t.save()


RED = '3a0f1a 5c1620 7e2027 9d2f30 b9463c'
BLUE = '141d38 1e2c50 2b3f69 3c5583 53709c'
GREEN = '16281f 22402e 31573b 456f49 5f895b'
CREAM = '8b7a68 b09c80 cab795 dfcfad efe3c6'
cloth('cloth_red', RED); cloth('cloth_blue', BLUE); cloth('cloth_green', GREEN); cloth('cloth_cream', CREAM)
cloth('awning_red', RED, 'cab795 e6d8b6'); cloth('awning_blue', BLUE, 'cab795 e6d8b6'); cloth('rug', RED, None, True); cloth('rug_blue', BLUE, None, True)
# hides: odd pieces sewn together with big stitches
t = Tile('leather', '4a372c 6a5040 7d6350 8f7460 9f8570 b09780', 3)
for x, y, w, h, v in ((0, 0, 9, 7, 3), (9, 0, 7, 10, 2), (0, 7, 9, 9, 4), (9, 10, 7, 6, 3)):
    t.rect(x, y, w, h, v)
    for i in range(w): t.put(x + i, y, 2 if (x + i) % 4 else 1)
    for j in range(1, h): t.put(x, y + j, 2 if (y + j) % 4 else 1)
for _ in range(16):    # blotches, as on a cow, not lines, as on a board
    x, y = t.r.randrange(16), t.r.randrange(16); d = t.r.choice([-1, 1])
    for i, j in ((0, 0), (1, 0), (0, 1), (1, 1)):
        if 1 < t.get(x + i, y + j) < 5: t.add(x + i, y + j, d, 2)
t.save()
t = Tile('skull', '2a2228 6b5d58 9a8877 bba98f d3c5a8 e6dcc2', 4)
t.dash(9, -1, (1, 3), 2)
# the same face to every side, in the middle eight, where Form.POT shows it
t.rect(4, 6, 8, 10, 4); t.rect(4, 6, 8, 1, 5)
t.rect(5, 9, 2, 3, 0); t.rect(9, 9, 2, 3, 0); t.put(7, 12, 1); t.put(8, 12, 1)
for x in range(4, 12): t.put(x, 13, 2); t.put(x, 14, 0 if x % 2 else 5); t.put(x, 15, 1)
t.save()

# A banner is three tiles, top, middle and end: a lit candle on red, which is what is left of the king's arms
for part in ('top', 'mid', 'end'):
    t = Tile('banner_' + part, RED + ' 9c6c2a dcb352 fff0b0', 3)
    for y in range(16):
        for x in range(16): t.put(x, y, [3, 3, 2, 3, 3, 4, 3, 2][(x + y // 6) % 8])
        for k in (1, 14): t.put(k, y, 5 if y % 2 else 6)
        t.put(0, y, None); t.put(15, y, None)
    if part == 'top':
        for x in range(16): t.put(x, 0, 1); t.put(x, 1, 6 if x % 2 else 5)
        t.art(5, 9, ['  66  ', ' 6776 ', '667766', '667766', ' 6776 ', '  66  ', '  55  '])
    if part == 'mid':
        t.art(5, 0, ['  77  ', '  77  ', '  76  ', '  77  ', '  76  ', '  77  ', '  76  ', '556655', '566665', ' 5555 ', '  55  ', '  55  ', ' 5665 '])
    if part == 'end':
        for x in range(1, 15):
            cut = 6 + int(abs(x - 7.5) * 1.3)
            for y in range(16):
                if y > cut: t.put(x, y, None)
                elif y >= cut - 1: t.put(x, y, 6 if x % 2 else 5)
    t.save()


def linen(name, p):
    t = Tile(name, p, 3)
    for x in range(16):
        for y in range(16): t.put(x, y, None if x in (0, 15) or y > 12 + (x // 4) % 2 else [2, 3, 4, 3][(x // 2) % 4])
        t.put(x, 0, 0)
    return t.save()


linen('linen', CREAM); linen('linen_blue', '2b3f69 3c5583 53709c 7590b4 98aec8'); linen('linen_red', '7e2027 9d2f30 b9463c cc6a54 dc8f74')
t = Tile('ladder', OAK, None)
for y in range(16):
    for x, v in ((2, 4), (3, 2), (12, 4), (13, 2)): t.put(x, y, v)
for y in (2, 6, 10, 14):
    for x in range(1, 15): t.put(x, y, 5 if x % 4 else 3); t.put(x, y + 1, 1)
t.save()
t = Tile('net', '5e4a36 8a7150 b89c70', None)
for y in range(16):
    for x in range(16):
        if (x + y) % 4 == 0 or (x - y) % 4 == 0: t.put(x, y, 1 if (x + y) % 4 else 2)
t.save()
t = Tile('rope', '4a3826 6e553a 947650 b8976a', 2)
for y in range(16):
    for x in range(16): t.put(x, y, [3, 2, 1, 0][(x + y) % 4])
t.save()
t = Tile('chain', IRON, None)
for y in range(16):
    for x in ((6, 9) if 0 < y % 8 < 5 else (7, 8)): t.put(x, y, 5 if x < 8 else 2)
t.save()

# ---- bones, blossom, things to eat, paper
t = Tile('bone', '6b5d58 9a8877 bba98f d3c5a8 e6dcc2 f3eddb', 4)
t.dash(10, -1, (2, 5), 2); t.dash(4, -2, (1, 3), 1); t.dash(5, 1, (2, 5)); t.save()
t = Tile('bone_heap', '3f363c 6b5d58 9a8877 bba98f d3c5a8 e6dcc2')
for _ in range(15):
    x, y, l, v, h = t.r.randrange(16), t.r.randrange(16), t.r.randint(4, 8), t.r.choice([3, 4, 5]), t.r.random() < .5
    for i in range(l): t.put(x + (i if h else 0), y + (0 if h else i), v); t.put(x + (i if h else 1), y + (1 if h else i), v - 2)
t.save()
t = Tile('blossom', 'a8586c c97e8e e2a0a6 f3bfbd fcdcd4 fff3ea', 2)
for _ in range(24):
    x, y, v = t.r.randrange(16), t.r.randrange(16), t.r.choice([3, 3, 4, 4, 5])
    for i, j in ((0, 0), (1, 0), (0, 1), (1, 1)): t.put(x + i, y + j, v if i + j < 2 else v - 1)
    t.put(x + 1, y + 2, 1)
t.save()
t = Tile('chart', '6e5a40 a08a60 c4ae80 dccb9e ece0ba 3c5583 9d2f30', 4)
for i in range(16): t.put(i, 0, 2); t.put(0, i, 2); t.put(i, 15, 1); t.put(15, i, 1)
for x, y in ((3, 3), (4, 3), (5, 4), (6, 4), (6, 5), (7, 6), (6, 7), (5, 8), (5, 9), (6, 10), (8, 11), (9, 11), (7, 11)): t.put(x, y, 0)
t.rect(10, 4, 3, 3, 5)
for x, y in ((11, 9), (12, 10), (12, 8), (10, 10), (10, 8)): t.put(x, y, 6)
t.dash(4, -1, (2, 4), 2); t.save()
t = Tile('sigil', FLAG[:34] + ' d8e6e2'); t.stones(FLAGS, 2, 1, 1)
for i in range(16): t.put(i, 7 + (i % 5 == 0), 5); t.put(7 + (i % 6 == 0), i, 5)
t.save()

t = Tile('cabbage', '23342a 35503a 4d6f46 6f9156 98b46c c4d490', None)
t.art(2, 7, ['    22 33   ', '  12333442  ', ' 1233344321 ', ' 2334454332 ', '123344544321', ' 1233444321 ', '  11222211  ', '   000000   ', '    0  0    ']); t.save()
t = Tile('wheat', '5a4526 7a6032 98793c b8974a d3b45e ecd486', None)
for x in (1, 4, 6, 9, 11, 14):
    h = t.r.randint(9, 14)
    for y in range(16 - h, 16): t.put(x, y, 2 if y > 9 else 3)
    for k in range(4): t.put(x + k % 2, 16 - h + k, 5); t.put(x - 1 + k % 2 * 2, 17 - h + k, 4)
t.save()
t = Tile('herbs', '24382c 36543a 527548 74955a a05a8c d487b4', None)
for x in range(1, 15, 2):
    h = t.r.randint(5, 10)
    for y in range(16 - h, 16): t.put(x, y, 1 + (y % 3 == 0))
    t.put(x, 16 - h, 5); t.put(x + 1, 17 - h, 3); t.put(x - 1, 18 - h, 3)
t.save()
t = Tile('loaves', DARK + ' b8742f d8984a efc37c')
for y in range(16):
    for x in range(16): t.put(x, y, 5 if y % 8 == 7 else 4 if y % 8 == 6 and x % 5 else 1)
for x, y in ((1, 3), (7, 3), (12, 4), (3, 11), (9, 10)):
    t.rect(x, y, 4, 7 - y % 8, 7); t.rect(x, y, 4, 1, 8); t.put(x + 1, y, 9); t.put(x + 3, y + 1, 6)
t.save()
t = Tile('jars', DARK + ' 5a7a8a 8ab0b0 9a4a4a c8963c 6a8a4a e8e0c8')
for y in range(16):
    for x in range(16): t.put(x, y, 5 if y % 8 == 7 else 1)
for x, y, c in ((1, 2, 7), (5, 1, 9), (9, 3, 11), (12, 2, 8), (2, 10, 10), (6, 11, 7), (10, 9, 9), (13, 10, 10)):
    t.rect(x, y, 3, 7 - y % 8, c); t.put(x, y, 12); t.put(x + 1, y, 5); t.put(x + 2, y, 5); t.put(x, y + 1, 12)
t.save()

t = Tile('wheel', OAK, None)
for y in range(16):
    for x in range(16):
        d = ((x - 7.5) ** 2 + (y - 7.5) ** 2) ** .5
        if d < 8 and d > 6.2: t.put(x, y, 5 if y < 8 else 3)
        elif d <= 6.2 and d > 5.4: t.put(x, y, 1)
        elif d < 2.2: t.put(x, y, 4 if d < 1.2 else 2)
        elif d < 6 and (abs(x - 7.5) < 1 or abs(y - 7.5) < 1 or abs(abs(x - 7.5) - abs(y - 7.5)) < .6): t.put(x, y, 4)
t.save()

# ---- doors from five houses, each an upper and a lower half: three boards, two iron straps, a ring; what paint there was has been knocked about
def door(name, p, light=False):
    for part in ('top', 'low'):
        t = Tile('door_' + name + '_' + part, p + ' 1b1a20 3b3a42 6a6a72 f2c470', 3); iron = 6
        for x in range(16):
            b = [3, 4, 3, 2, 1, 3, 4, 3, 3, 2, 1, 4, 3, 3, 2, 3][x]
            for y in range(16): t.put(x, y, b)
        t.dash(9, -1, (1, 2), 1); t.dash(5, 1, (1, 1), 1)
        for _ in range(5):    # bare wood where it has been kicked
            x, y = t.r.randrange(2, 14), t.r.randrange(16) if part == 'top' else t.r.randrange(8, 16)
            for k in range(t.r.randint(1, 3)): t.put(x, y + k, 0 if k else 5)
        for y in range(16): t.put(0, y, 0); t.put(15, y, 0)
        y = 3 if part == 'top' else 11
        for x in range(1, 13): t.put(x, y, iron + 2 if x % 4 == 1 else iron + 1); t.put(x, y + 1, iron)
        if part == 'top':
            for x in range(16): t.put(x, 0, 0)
            if light:
                t.rect(5, 6, 6, 6, iron); t.rect(6, 7, 4, 4, iron + 3)
                for k in range(4): t.put(7, 7 + k, iron + 1); t.put(6 + k, 9, iron + 1)
        else:
            for a, b in ((12, 1), (13, 2), (13, 3), (12, 4), (11, 3), (11, 2)): t.put(a, b, iron + 2)
            t.put(12, 0, iron + 1)
            for x in range(16): t.put(x, 15, 0)
        t.save()


door('red', '2a1418 4f1f20 7a2c28 953a30 ad5140 b89a78')
door('blue', '171c2a 24364a 35516a 47687f 628599 b89a78', True)
door('green', '16211b 274034 3a5c46 4f7456 6c8f69 b89a78')
door('ochre', '33241a 6b4a26 96692f b3853c c9a154 7a6048')
door('bare', '2a2124 4c3a33 68503f 7f664d 98805f b9a27c', True)

# sailcloth that has been rained on for a year: seams, a patch, and darker towards the foot
for name, low in (('canvas', 0), ('canvas_wet', 1)):
    t = Tile(name, '4e4a46 6d665c 877e6e a09581 b6aa92 c8bda4', 4 - low)
    for y in range(16):
        for x in range(16): t.put(x, y, 4 - low if (x + y) % 2 else 3 - low)
    for x in range(16): t.put(x, 7, 1 if x % 3 else 2); t.put(x, 8, 5 - low * 2)
    t.dash(8, -1, (2, 5), 0); t.dash(5, 1, (1, 3), 0)
    if not low:
        t.rect(9, 10, 5, 4, 2)
        for i in range(5): t.put(9 + i, 10, 1 if i % 2 else 5); t.put(9 + i, 13, 1 if i % 2 else 5)
    t.save()

# ---- signs over doors: a board in a frame, and what is sold
def sign(name, rows, colours):
    t = grain(name, DARK); at = len(t.p); t.p = t.p + pal(colours)
    for i in range(16):
        for a, b in ((i, 0), (i, 15), (0, i), (15, i)): t.put(a, b, 5 if a == 0 or b == 0 else 1)
    for j, row in enumerate(rows):
        for i, ch in enumerate(row):
            if ch != ' ': t.put(2 + i, 2 + j, at + int(ch))
    t.save()


sign('sign_inn', ['  3     3   ', '  4     4   ', '  3     3   ', '  1     1   ', '  2     2   ', '  22    2   ', '  2     22  ', '  2     2   ', ' 222    2   ', '55555  555  ', ' 555  55555 ', '            '], '8a7050 cfc09a f0e4c0 e88a2c ffe28a b8862e')
sign('sign_smith', ['            ', '     222    ', '     111    ', '      3     ', ' 2222222222 ', '  111111111 ', '    1111    ', '     11     ', '     11     ', '   222222   ', '   111111   ', '            '], '16161c 484a53 979aa0 8a5a34')
sign('sign_wax', ['     4      ', '    343     ', '     3      ', '     1      ', '    2221    ', '    2221    ', '    2221    ', '    2221    ', ' 5  2221  5 ', ' 55555555555', '   555555   ', '            '], '8a7050 cfc09a f0e4c0 e88a2c ffe28a b8862e')

if __name__ == '__main__' and len(sys.argv) > 1:
    n, k = 14, 5
    s = Image.new('RGB', (n * (16 * k + 4), -(-len(made) // n) * (16 * k + 4)), (60, 90, 60))
    for i, m in enumerate(made):
        im = Image.open(os.path.join(OUT, m + '.png')).resize((16 * k, 16 * k), Image.NEAREST)
        s.paste(im, (i % n * (16 * k + 4), i // n * (16 * k + 4)), im)
    s.save(sys.argv[1]); print(len(made), 'tiles')
