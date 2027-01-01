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


def block(name, pal, shapes, seed, many=26, holes=.15, variants=3, extra=None, calm=.8):
    """pal: two for the inside, then the leaves from shade to light. Tone goes in clumps a third of a block across, and the leaves only
    edge them, because from far off a tile of single bright pixels is nothing but noise. calm: how much of the contrast is kept."""
    mid = pal[3].astype(float)
    pal = np.clip(mid + (pal - mid) * np.linspace(1, calm, len(pal))[:, None], 0, 255).astype(np.uint8)
    for v in range(variants):
        r = np.random.RandomState(seed * 100 + v)
        n = layers(16, 16, 4, 4, seed * 100 + v, 2, .75)
        cut = np.quantile(n, holes)
        tone = steps(n, [np.quantile(n, q) for q in (holes + .14, .48, .86)]) + 1
        idx = tidy(tone)
        for k in range(many):
            s = shapes[r.randint(len(shapes))]
            if r.rand() < .5:
                s = [row[::-1] for row in s]
            x, y = r.randint(16), r.randint(16)
            if n[(y + 1) % 16, (x + 1) % 16] < cut:
                continue
            up = tone[(y + 1) % 16, (x + 1) % 16]
            for b, row in enumerate(s):
                for a, c in enumerate(row):
                    if c != '.':
                        idx[(y + b) % 16, (x + a) % 16] = np.clip(up + int(c) - 2, 1, len(pal) - 1)
        gone = tidy((n < cut).astype(int)) == 1
        # The rim of a hole is the dark inside
        rim = ~gone & (np.roll(gone, 1, 0) | np.roll(gone, 1, 1))
        idx[rim] = np.minimum(idx[rim], 1)
        img = paint(idx, pal)
        img[gone] = 0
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
    block('leaf_rust', ramp('32181a 4c221c 74331c 9a4822 bb6229 d58238 eaa85a'), OAK, 1)
    block('leaf_gold', ramp('3c2614 5a3a18 85601f ad8229 cba03a e2bf5c f2dd8c'), OAK, 2)
    block('leaf_copper', ramp('2e1c22 45282a 663c35 865244 a36c56 be8a70 d9ae94'), BEECH, 3)
    block('leaf_birch', ramp('4c3c1c 6e5826 a38a38 c9b14e e2cd6c f2e393 fbf4c0'), BIRCH, 4, 30, .24)
    block('leaf_red', ramp('2a121e 421a26 672430 8a2f34 a9443c c26450 dc9076'), HEART, 5)
    block('leaf_vale', ramp('2a2a14 3f3d1a 615a24 877a30 aa9a42 c7b95c e2d98a'), OAK, 6)
    block('leaf_apple', ramp('26301a 38451f 566429 788537 9ba34a babd68 d9d992'), BEECH, 7, extra=apples)
    block('leaf_sorrow', ramp('2c1014 45161a 70231a 9c381c c4562 '.replace('c4562 ', 'c45624') + ' e27f34 f5b158'), OAK, 8)
    block('leaf_pine', ramp('101c20 172a2c 21403c 2e5a4c 447560 639179 8fb295'), NEEDLE, 9, 34)
    block('leaf_pine_snow', ramp('101c20 1a2e32 27464a 375f5c 4f7a70 86a7a4 c3d6da'), NEEDLE, 10, 34, extra=snowy)
    block('leaf_yew', ramp('0f1a1c 15262a 1d3837 28493f 385c49 53765a 7b987a'), NEEDLE, 14, 30, .1)
    block('leaf_coast', ramp('151f1a 202f22 324a2c 486538 637f48 82995c a9b97e'), NEEDLE, 11, 34)
    block('leaf_willow', ramp('24261c 34372a 4d513a 6a6c4c 888a62 a8a77e c8c5a0'), WILLOW, 12, 40, .3)
    block('leaf_bush', ramp('1f2417 303620 4a4f2a 68683a 86804c a59c64 c6bd86'), HEART, 13)
    block('leaf_spring', green, OAK, 1)
    block('leaf_beech_spring', ramp('1b3a1e 2a5423 437a2d 62a139 89c24c b2dc6b d8f09a'), BEECH, 3)
    block('leaf_birch_spring', ramp('234021 35602a 55893a 7bb14c a4cf66 c9e58a e8f6b8'), BIRCH, 4, 30, .24)
    block('leaf_blossom', ramp('4a2c3a 6c4252 a0627a cc8ba4 e8b4c6 f7d6df fff2f2'), FLOWER, 5, 30)
    block('leaf_sorrow_spring', ramp('14301c 1f4a20 357029 509637 78b848 a6d766 f4f0c8'), OAK, 8)
