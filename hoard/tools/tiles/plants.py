"""What grows out of the ground: one 16 x 16 card each, or two for what is taller than a block. The foot is at the bottom edge."""
from pix import *
import math


class Card:
    def __init__(self, seed, h=16):
        self.i, self.r, self.h = rgba(16, h), np.random.RandomState(seed), h

    def dot(self, x, y, c):
        dot(self.i, int(round(x)), int(round(y)), c, False)

    def blade(self, x, tall, lean, pal, thick=1, foot=None, dark=1):
        """A blade from the foot up, bending more towards its tip, light at the top."""
        foot = self.h - 1 if foot is None else foot
        for t in range(int(tall)):
            f = t / max(1, tall - 1)
            px, c = x + lean * f * f, pal[min(len(pal) - 1, dark + int(f * (len(pal) - dark) * .999))]
            self.dot(px, foot - t, c)
            if thick > 1 and f < .6:
                self.dot(px + 1, foot - t, pal[max(0, min(len(pal) - 1, dark - 1 + int(f * (len(pal) - dark))))])
        return x + lean, foot - tall + 1

    def stem(self, x, tall, lean, c, foot=None):
        foot = self.h - 1 if foot is None else foot
        for t in range(int(tall)):
            self.dot(x + lean * (t / tall) ** 1.6, foot - t, c)
        return int(round(x + lean)), foot - int(tall)

    def put(self, x, y, rows, pal):
        for b, row in enumerate(rows):
            for a, c in enumerate(row):
                if c != '.':
                    self.dot(x + a, y + b, pal[int(c)])


def cut(name, img):
    """A tall one is two tiles: _high and _low."""
    save(name + '_high', img[:16]); save(name + '_low', img[16:])


def tuft(name, pal, seed, many, low, high, lean=3, variants=3, tip=None, thick=.35):
    for v in range(variants):
        c = Card(seed * 10 + v)
        order = sorted(range(many), key=lambda k: c.r.rand())
        for k in order:
            x = 1.5 + 13 * (k + c.r.rand() * .8) / many
            tall = c.r.uniform(low, high) * (1 - .35 * abs(x - 8) / 8)
            px, py = c.blade(x, tall, c.r.uniform(-1, 1) * lean + (x - 8) * .22, pal, 2 if c.r.rand() < thick else 1, dark=c.r.randint(0, 2))
            if tip is not None and c.r.rand() < .55:
                c.dot(px, py, tip); c.dot(px, py - 1, tip)
        save(name + ('' if v == 0 else '_%d' % v), c.i)


def seeded(name, pal, head, seed):
    for v in range(2):
        c = Card(seed + v, 32)
        for k in range(9):
            x = 1.5 + 13 * (k + c.r.rand() * .8) / 9
            c.blade(x, c.r.uniform(8, 17), c.r.uniform(-3, 3), pal, 2)
        for k in range(6):
            x = 2.5 + 11 * (k + c.r.rand() * .7) / 6
            t = c.r.uniform(18, 27)
            px, py = c.stem(x, t, c.r.uniform(-2.5, 2.5), pal[3])
            for s in range(5):
                c.dot(px + (s % 2) * (1 if k % 2 else -1), py + s, head[2 if s < 2 else 1]); c.dot(px, py + s, head[1 if s < 3 else 0])
        s = '' if v == 0 else '_1'
        save(name[0] + s, c.i[16:]); save(name[1] + s, c.i[:16])


# Drawn by hand: a frond is a line with a leaflet on every other pixel, and what makes it a fern is the gaps
FERNS = ['''
.......3........
......234.......
.3.....3....3...
234...234..234..
.23....2....32..
..23..123..23...
4..2...2..12..4.
.3..2.122.2..34.
2323.2.1.1..23.2
.1.2321.1.12323.
.....12.1121.1..
..2...1111.....2
.232322112232323
2.1.1.1111.1.1..
......0110......
.......00.......''', '''
................
....3......3....
...234....34....
....23...232....
.3...2...23.....
234..12..2...33.
.23...2.12..3432
..23.121.1.232..
...2..1.12.2.1..
.3.12..11.12....
34321.1.112..33.
.2.1221.11.23232
2.1..211111221.2
.....1.111.1.1..
.......101......
.......00.......''']


def fern(name, pal, seed):
    for v, rows in enumerate(FERNS):
        img = rgba()
        for y, row in enumerate(rows.strip('\n').split('\n')):
            for x, c in enumerate(row):
                if c != '.': dot(img, x, y, pal[int(c)])
        save(name + ('' if v == 0 else '_1'), img)


def flower(name, stem, leaf, head, pal, seed, many=3, low=5, high=11, variants=2):
    for v in range(variants):
        c = Card(seed + v)
        for k in range(5):
            c.blade(3 + c.r.rand() * 10, c.r.uniform(3, 6), c.r.uniform(-2, 2), leaf)
        for k in range(many):
            x = 2.5 + 11 * (k + c.r.rand() * .8) / many
            px, py = c.stem(x, c.r.uniform(low, high), c.r.uniform(-1.6, 1.6), stem)
            h = head[c.r.randint(len(head))]
            c.put(px - len(h[0]) // 2, py - len(h) + 2, h, pal)
        save(name + ('' if v == 0 else '_%d' % v), c.i)


def reeds():
    P = ramp('34362b 4b4c39 686850 88866a a8a486')
    # old plumes are the brown of hay: with any more red in them this sun makes them pink
    H = ramp('38302a 54483a 74654e 988a6c')
    for v in range(2):
        c = Card(300 + v, 32)
        for k in range(11):
            x = 1 + 14 * (k + c.r.rand() * .7) / 11
            t = c.r.uniform(17, 27)
            px, py = c.stem(x, t, c.r.uniform(-2, 2.5), P[c.r.randint(1, 4)])
            for j in range(3):
                yy, d = 31 - c.r.randint(4, 20), c.r.choice([-1, 1])
                for s in range(c.r.randint(2, 5)):
                    c.dot(x + d * (s + 1), yy - s, P[min(4, 2 + s)])
            if k % 2 == 0:
                for s in range(6):
                    c.dot(px + (s > 1), py + s - 1, H[3 - s // 2]); c.dot(px + 1, py + s, H[max(0, 2 - s // 2)]); c.dot(px - (s > 2), py + s, H[1])
        s = '' if v == 0 else '_1'
        save('reed_low' + s, c.i[16:]); save('reed_high' + s, c.i[:16])
    for v in range(2):
        c = Card(320 + v)
        for k in range(8):
            c.blade(1.5 + 13 * (k + c.r.rand() * .8) / 8, c.r.uniform(7, 14), c.r.uniform(-3, 3), ramp('2c3528 41503a 5e6c4c 7f8a64'), 2)
        for k in range(3):
            x = 3 + k * 4.5 + c.r.rand()
            px, py = c.stem(x, c.r.uniform(10, 12.5), c.r.uniform(-1, 1), P[1])
            c.put(px - 1, max(1, py - 2), ['.3.', '21.', '21.', '21.', '10.', '.0.'], ramp('38231b 573627 7b5039 b3a45e'))
        save('cattail' + ('' if v == 0 else '_1'), c.i)


def shrub(name, wood, leaf, seed, bloom=None, many=40, dense=.5):
    """Low and woody: heather, gorse, bramble."""
    for v in range(2):
        c = Card(seed + v)
        for k in range(7):
            x0 = 5 + c.r.rand() * 6
            c.stem(x0, c.r.uniform(6, 11), (x0 - 8) * c.r.uniform(.6, 1.7), wood)
        for k in range(many):
            a = c.r.uniform(0, math.pi)
            d = c.r.uniform(2, 7.6)
            x, y = 7.5 + d * math.cos(a), 15 - d * math.sin(a) * 1.35 - c.r.uniform(0, 2)
            q = min(len(leaf) - 1, int((15 - y) / 13 * len(leaf)))
            c.dot(x, y, leaf[q]); c.dot(x + 1, y, leaf[max(0, q - 1)]); c.dot(x, y + 1, leaf[max(0, q - 1)])
            if bloom is not None and c.r.rand() < dense:
                c.dot(x, y - 1, bloom[min(len(bloom) - 1, c.r.randint(len(bloom)))]); c.dot(x, y - 2, bloom[-1] if c.r.rand() < .4 else bloom[0])
        save(name + ('' if v == 0 else '_1'), c.i)


def mushrooms(name, cap, stalk, seed, spots=False, many=3):
    c = Card(seed)
    for k in range(many):
        x, t, w = [(6, 5, 2), (11, 3, 1), (2, 2, 1)][k % 3]
        x += c.r.randint(0, 2)
        for y in range(t):
            c.dot(x, 15 - y, stalk[1])
            if w > 1: c.dot(x + 1, 15 - y, stalk[0])
        # A cap with a round top, light on the left, its rim dark
        rows = {3: ['..2221..', '.222211.', '22111110', '0......0'], 2: ['.221.', '22110', '0...0'], 1: ['.2.', '211']}[w]
        for b, row in enumerate(rows):
            for a, q in enumerate(row):
                if q != '.': c.dot(x - len(row) // 2 + 1 + a - (w == 1), 15 - t - len(rows) + 2 + b, cap[int(q)])
        if spots and w > 1:
            c.dot(x - 1, 15 - t - w + 3, (245, 240, 225)); c.dot(x + 2, 15 - t - w + 3, (245, 240, 225)) if w == 3 else None
    save(name, c.i)


def floor(name, shapes, pal, seed, many, variants=3, sprigs=False):
    """Seen from above, lying about."""
    for v in range(variants):
        r = np.random.RandomState(seed * 10 + v)
        img = rgba()
        for k in range(many):
            s = shapes[r.randint(len(shapes))]
            if r.rand() < .5: s = [q[::-1] for q in s]
            x, y, up = r.randint(0, 14), r.randint(0, 14), r.randint(0, max(1, len(pal) - 3))
            for b, row in enumerate(s):
                for a, c in enumerate(row):
                    if c != '.': dot(img, x + a, y + b, pal[min(len(pal) - 1, int(c) + up)], False)
        save(name + ('' if v == 0 else '_%d' % v), img)


def hanging(name, pal, seed, down=True, many=9, dots=None):
    for v in range(2):
        c = Card(seed + v)
        for k in range(many):
            x, y = 1 + 14 * (k + c.r.rand() * .7) / many, 0
            for t in range(c.r.randint(6, 16)):
                c.dot(x, y, pal[min(len(pal) - 1, 1 + t // 5)])
                if t % 2: c.dot(x + (1 if (t // 2 + k) % 2 else -1), y, pal[min(len(pal) - 1, 2 + (t + k) % 2)])
                y += 1
                if c.r.rand() < .12: x += c.r.choice([-1, 1])
        save(name + ('' if v == 0 else '_1'), c.i)


def ivy(name, pal, seed):
    L = [['.3.', '321', '.1.'], ['32', '21'], ['3.2', '221', '.1.']]
    for v in range(3):
        r = np.random.RandomState(seed + v)
        img = rgba()
        n = layers(16, 16, 3, 3, seed + v, 2)
        for k in range(46):
            x, y = r.randint(16), r.randint(16)
            if n[y, x] < .46: continue
            s = L[r.randint(3)]
            for b, row in enumerate(s):
                for a, c in enumerate(row):
                    if c != '.': dot(img, x + a, y + b, pal[int(c) + (k > 24)])
        save(name + ('' if v == 0 else '_%d' % v), img)


def frost():
    for v in range(2):
        r = np.random.RandomState(700 + v); img = rgba(); n = noise(16, 1, 4, 1, 700 + v)[0]
        for x in range(16):
            for y in range(int(2 + 9 * n[x] * r.rand() ** .5)):
                dot(img, x, y, [(150, 178, 220), (192, 214, 240), (228, 240, 252)][r.randint(3)])
        save('frost' + ('' if v == 0 else '_1'), img)


def icicles():
    for v in range(2):
        c = Card(720 + v)
        for k in range(5):
            x, l = 1 + k * 3 + c.r.randint(0, 2), c.r.randint(5, 15)
            for y in range(l):
                c.dot(x, y, (228, 242, 255)); 
                if y < l * .6: c.dot(x + 1, y, (150, 188, 226))
                if y < l * .25: c.dot(x - 1, y, (188, 214, 242))
        save('icicle' + ('' if v == 0 else '_1'), c.i)


if __name__ == '__main__':
    rust, green = ramp('3c3a24 575230 756a3a 968248 b59a5c'), ramp('24481f 356b28 4f9234 77b548 a5d468')
    gold, mead = ramp('34401f 4a5729 667038 88894a aaa062'), ramp('275223 3a7a2c 57a139 82c44e b3e076')
    tuft('tall_grass', rust, 1, 10, 5, 12); tuft('tall_grass_spring', green, 1, 10, 5, 12)
    tuft('short_grass', rust, 2, 9, 2, 5, 2, thick=.1); tuft('short_grass_spring', green, 2, 9, 2, 5, 2, thick=.1)
    tuft('meadow_tall', gold, 3, 10, 6, 12); tuft('meadow_tall_spring', mead, 3, 10, 6, 12)
    tuft('meadow_short', gold, 4, 9, 2, 5, 2, thick=.1); tuft('meadow_short_spring', mead, 4, 9, 2, 5, 2, thick=.1)
    seeded(('seed_low', 'seed_high'), gold, ramp('6e5a38 988050 c4ab76'), 50); seeded(('seed_low_spring', 'seed_high_spring'), mead, ramp('6d8a3c a5bd62 dfe8a4'), 50)
    fern('fern', ramp('343a1c 4f5526 757431 9b933f c0b45a'), 60); fern('fern_spring', ramp('1c3f1f 2c6127 418a33 66b045 98d066'), 60)
    fern('bracken', ramp('43211a 6b3519 98501e c2742f e2a052'), 70)
    shrub('bramble', (70, 44, 46), ramp('2c2a1c 47412a 6d5a34 8f5a34 a8482f'), 80, ramp('2a1830 47223f'), 44, .16)
    shrub('bramble_spring', (70, 50, 46), ramp('1c3a1f 2f5a28 4b8234 72a848'), 80, ramp('f0d8e0 ffffff'), 44, .16)
    shrub('heather', (74, 52, 48), ramp('3a3a2c 555038 6f6444'), 90, ramp('8c3f74 b05c93 d283b0 eab0cc'), 46, .75)
    shrub('gorse', (70, 58, 40), ramp('2a3620 415029 5e6d34'), 95, ramp('d79a22 f0bf35 ffe27a'), 46, .5)
    shrub('sapling', (88, 64, 46), ramp('7e3518 a84a1c cc6a26 e58f3a'), 100, None, 24)
    shrub('sapling_spring', (88, 64, 46), ramp('37652b 4f8a34 72ab43 9acb5c'), 100, None, 24)
    flower('thrift', (110, 112, 70), ramp('4a5230 6c7440 8f9455'), [['.3.', '323', '.1.'], ['32', '21']], ramp('7a3a5a a85580 d582a6 f2b3c8'), 110, 4, 4, 8)
    tuft('marram', ramp('5f5a38 867e4c b0a566 d3c88a ece2ac'), 12, 12, 8, 15, 5)
    reeds()
    tuft('sedge_tuft', ramp('262e29 3a4637 56634c 767f60 989c7a'), 13, 13, 6, 13, 5, tip=(112, 104, 78))
    mushrooms('glowcap', ramp('2f7f86 5fd0cc c4fff0'), ramp('7fb0ac c0e6dc'), 140)
    mushrooms('mushroom', ramp('6b4632 9a6b48 c79a6c'), ramp('b8a288 e0cfb4'), 141)
    mushrooms('toadstool', ramp('8a1f22 c23a2c e8694a'), ramp('c0b49e ece4d0'), 142, True)
    flower('daisy', (96, 104, 54), gold, [['.3.', '313', '.3.'], ['3.3', '.1.', '3.3']], ramp('000000 f0c040 d8d4c8 fbf8ee'), 150, 4, 4, 9)
    flower('poppy', (90, 100, 50), gold, [['.32.', '3221', '.11.'], ['32', '21']], ramp('4a1418 9c2822 cc4030 ee7050'), 160, 3, 6, 11)
    flower('bellflower', (84, 100, 66), ramp('3a4a2c 566a3a 788a50'), [['12.', '223', '1.2'], ['.2', '23', '.1']], ramp('3a3a80 5a5cb4 8088dc b4bcf4'), 170, 4, 6, 11)
    flower('thistle', (92, 104, 80), ramp('4a5a44 6a7c5c 8e9e78'), [['3.3', '232', '121', '.0.']], ramp('4a5a44 7a4a90 a86cc0 d6a0e4'), 180, 2, 7, 11)
    for v in range(2):
        c = Card(190 + v, 32)
        L = ramp('304a2a 4a6c38 6e904c 97b468')
        for k in range(9): c.blade(8 + (k - 4) * .8, c.r.uniform(6, 12), (k - 4) * 1.6, L, 2)
        c.stem(8, 28, 0, L[1])
        F = ramp('5c2a58 8e4684 c070ae e8a8d2')
        for t in range(9):
            y = 4 + t * 2; w = 1 + t // 3
            for s in (-1, 1):
                for a in range(1, w + 1): c.dot(8 + s * a, y + (s > 0), F[3 if a == 1 and s < 0 else 2 if s < 0 else 1])
                c.dot(8 + s * w, y + 1 + (s > 0), F[0])
        s = '' if v == 0 else '_1'
        save('foxglove_low' + s, c.i[16:])
        if v == 0: save('foxglove_high', c.i[:16])  # the bells are the same on both
    tuft('snow_grass', ramp('6a6a5c 8f8c78 b4ae98 dcd8cc f6f8fc'), 14, 9, 3, 9, 3, tip=(250, 252, 255))
    hanging('willow_hang', ramp('3a3d2a 565a3c 7a7c54 a09e72 c4c096'), 200)
    icicles(); frost()
    ivy('ivy', ramp('1c2a18 2c4422 45652e 6a8a40 94ac5c'), 210)
    hanging('moss_hang', ramp('34402a 4a5a34 677844 8a9858 adb878'), 220, many=12)
    LEAF = [['.2.', '321', '.1.'], ['32', '.1'], ['23.', '.21'], ['3', '2', '1']]
    floor('leaves', LEAF, ramp('54241a 8a3b19 b8561f d9822f efae4c'), 23, 15)
    floor('petals', [['32', '.2'], ['3'], ['23']], ramp('b87a94 dba0b6 f3c8d6 fff0f3'), 24, 16)
    floor('pebbles', [['.32.', '3221', '0110'], ['32', '10'], ['321', '110']], ramp('4a4440 7a726a 9d948a c0b7aa'), 25, 6)
    floor('twigs', [['3......', '.22....', '..121..', '....122'], ['..3', '.2.', '21.', '1..'], ['33221']], ramp('30211c 4a352a 6b4f3b 8e6e52'), 26, 4)
    floor('clover', [['.3.', '323', '.2.'], ['32', '23']], ramp('2c3a1c 45562a 677a38 8e9c50 b4bc74'), 27, 13)
    P = ramp('24421f 336027 4b8038 74a550')
    for v in range(3):
        r = np.random.RandomState(270 + v); img = rgba()
        for (cx, cy, q) in [[(5, 5, 4.2), (11, 11, 3.4)], [(8, 8, 5.4)], [(4, 11, 3.2), (11, 5, 3.8), (12, 13, 2)]][v]:
            cutat = r.uniform(0, 6.28)
            for y in range(16):
                for x in range(16):
                    d, a = math.hypot(x - cx, y - cy), (math.atan2(y - cy, x - cx) - cutat) % 6.283
                    if d < q and not (a < .5 and d > .8): dot(img, x, y, P[3 if y < cy - q * .45 else 1 if d > q - 1 and y > cy else 2], False)
        if v == 1:
            for x, y, c in [(7, 7, (250, 220, 230)), (8, 7, (255, 245, 245)), (7, 8, (235, 180, 200)), (8, 8, (250, 210, 90)), (6, 8, (250, 220, 230)), (9, 8, (235, 180, 200)), (8, 6, (250, 230, 235))]: dot(img, x, y, c)
        save('lily' + ('' if v == 0 else '_%d' % v), img)
