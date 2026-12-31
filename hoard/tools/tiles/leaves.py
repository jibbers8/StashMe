"""Leaves: a block of them is a dark inside, seen through holes, with leaves of the right shape for the tree lying over it, brighter towards the front."""
from pix import *

# Each shape is rows of digits: how light that pixel is compared with the leaf it is part of
OAK = ['.21.', '3221', '.321', '32.1', '.1..'], ['.31', '321', '2.1', '.1.'], ['32.', '221', '.21', '..1'], ['.32.', '2211', '.1.1']
BEECH = ['.2.', '321', '321', '.1.'], ['.32', '321', '21.'], ['32.', '321', '.21']
BIRCH = ['.3', '21'], ['3.', '21', '.1'], ['.2.', '321', '.1.'], ['32', '21']
WILLOW = ['3', '2', '2', '1'], ['.3', '.2', '2.', '1.'], ['3.', '2.', '.2', '.1', '.1']
NEEDLE = ['3...3', '.2.2.', '..1..'], ['.3.', '2.2', '.1.'], ['3.3.', '.2.2', '..1.'], ['..3', '.2.', '3..', '.2.', '..1']
HEART = ['3.2', '221', '.1.'], ['.3.', '321', '1.1'], ['32.', '.21', '.1.']
FLOWER = ['.4.', '434', '.4.'], ['44', '43'], ['.3', '21']


def block(name, pal, shapes, seed, many=58, holes=.2, variants=3, extra=None):
    """pal: two for the inside, then the leaves from shade to light."""
    for v in range(variants):
        r = np.random.RandomState(seed * 100 + v)
        n = layers(16, 16, 4, 4, seed * 100 + v, 2)
        idx = np.where(n > .5, 1, 0)
        idx[n < np.quantile(n, holes)] = -1
        img = paint(idx, pal)
        img[idx < 0] = 0
        cover = np.zeros((16, 16), bool)
        for k in range(many):
            s = shapes[r.randint(len(shapes))]
            if r.rand() < .5:
                s = [row[::-1] for row in s]
            x, y = r.randint(16), r.randint(16)
            near = k / many
            # Holes stay open: a leaf hangs beside one, not over it
            if n[(y + 1) % 16, (x + 1) % 16] < np.quantile(n, holes) and r.rand() < .75:
                continue
            up = int(near * (len(pal) - 5) + r.rand() * .9)
            for b, row in enumerate(s):
                for a, c in enumerate(row):
                    if c != '.':
                        dot(img, x + a, y + b, pal[min(len(pal) - 1, 1 + int(c) + up)])
        if extra:
            extra(img, r)
        save(name + ('' if v == 0 else '_%d' % v), img)


def apples(img, r):
    for k in range(2):
        x, y = r.randint(16), r.randint(16)
        for a, b, c in [(0, 0, (196, 58, 40)), (1, 0, (226, 110, 62)), (0, 1, (150, 34, 36)), (1, 1, (186, 48, 38))]:
            dot(img, x + a, y + b, c)


def snowy(img, r):
    n = noise(16, 16, 3, 3, r.randint(9999))
    for y in range(16):
        for x in range(16):
            if img[y, x, 3] and (img[y - 1, x, 3] == 0 or n[y, x] > .56):
                dot(img, x, y, (240, 246, 255) if n[y, x] > .5 else (190, 206, 232))


if __name__ == '__main__':
    green = ramp('16301f 234522 37652b 4f8a34 72ab43 9acb5c c2e282')
    block('leaf_rust', ramp('3a1a14 54241a 7e3518 a84a1c cc6a26 e58f3a f4b85c'), OAK, 1)
    block('leaf_gold', ramp('46260f 633a14 94601a c08826 deab3a f0cb5e fae491'), OAK, 2)
    block('leaf_copper', ramp('381c18 532a1e 7c4126 a25c33 c47d45 dc9f60 efc48a'), BEECH, 3)
    block('leaf_birch', ramp('4a3012 6c4a18 a07722 cda233 e8c44e f5dd7a fcf0ae'), BIRCH, 4, 74, .3)
    block('leaf_red', ramp('30101a 4a1520 761f24 a22d28 c8452e e06a40 f29a68'), HEART, 5)
    block('leaf_vale', ramp('2a2a14 3f3d1a 615a24 877a30 aa9a42 c7b95c e2d98a'), OAK, 6)
    block('leaf_apple', ramp('26301a 38451f 566429 788537 9ba34a babd68 d9d992'), BEECH, 7, extra=apples)
    block('leaf_sorrow', ramp('2c1014 45161a 70231a 9c381c c4562 '.replace('c4562 ', 'c45624') + ' e27f34 f5b158'), OAK, 8, 62)
    block('leaf_pine', ramp('101c20 172a2c 21403c 2e5a4c 447560 639179 8fb295'), NEEDLE, 9, 60)
    block('leaf_pine_snow', ramp('101c20 1a2e32 27464a 375f5c 4f7a70 86a7a4 c3d6da'), NEEDLE, 10, 60, extra=snowy)
    block('leaf_coast', ramp('151f1a 202f22 324a2c 486538 637f48 82995c a9b97e'), NEEDLE, 11, 64)
    block('leaf_willow', ramp('24261c 34372a 4d513a 6a6c4c 888a62 a8a77e c8c5a0'), WILLOW, 12, 80, .34)
    block('leaf_bush', ramp('1f2417 303620 4a4f2a 68683a 86804c a59c64 c6bd86'), HEART, 13)
    block('leaf_spring', green, OAK, 1)
    block('leaf_beech_spring', ramp('1b3a1e 2a5423 437a2d 62a139 89c24c b2dc6b d8f09a'), BEECH, 3)
    block('leaf_birch_spring', ramp('234021 35602a 55893a 7bb14c a4cf66 c9e58a e8f6b8'), BIRCH, 4, 74, .3)
    block('leaf_blossom', ramp('4a2c3a 6c4252 a0627a cc8ba4 e8b4c6 f7d6df fff2f2'), FLOWER, 5, 66)
    block('leaf_sorrow_spring', ramp('14301c 1f4a20 357029 509637 78b848 a6d766 f4f0c8'), OAK, 8, 62)
