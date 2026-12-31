"""Everything that lies flat underfoot, and what its edge looks like from the side."""
from pix import *

DIRT = ramp('35231f 4a3027 5e3f2e 71503a 866349 9d7b5c')
MUD = ramp('231c1f 30282a 3f3532 50433a 635547')
PEAT = ramp('1b1518 281f20 362a28 463630 5a463a')


def quiet(pal, much=.5, about=2.4):
    """The same colours drawn in towards one of them. Ground is a mass: what changes in it changes from place to place, and hardly from pixel to pixel."""
    p = pal.astype(float)
    i = int(about)
    mid = p[i] + (p[min(i + 1, len(p) - 1)] - p[i]) * (about - i)
    return np.clip(mid + (p - mid) * much, 0, 255).astype(np.uint8)


def dirt(seed=1, pal=DIRT, stones=5, name=None):
    """32 x 32. Clods with a lit top and a dark underside, a few small stones."""
    e, i, ox, oy = cells(32, 32, 30, seed, 1.25)
    r = np.random.RandomState(seed)
    tone = r.rand(i.max() + 1)[i]
    v = .5 + (tone - .5) * .5 - oy * .055 + (layers(32, 32, 5, 5, seed + 3) - .5) * .7
    v[e < .9] -= .28
    idx = tidy(steps(v, [.14, .34, .58, .82]), 1)
    img = paint(idx, quiet(pal, .62, 2.3))
    pal = quiet(pal, .8, 2.3)
    for k in range(stones):
        x, y = r.randint(32), r.randint(32)
        big = r.rand() < .5
        for (a, b, c) in ([(0, 0, 5), (1, 0, 5), (0, 1, 4), (1, 1, 3), (2, 1, 3), (0, 2, 0), (1, 2, 0), (2, 2, 0)] if big else [(0, 0, 5), (1, 0, 4), (0, 1, 0), (1, 1, 0)]):
            dot(img, x + a, y + b, pal[min(c, len(pal) - 1)])
    if name:
        save(name, img)
    return img


def turf(name, pal, seed, tufts=26, flecks=(), many=0, bare=0., under=None, blades=3, fringe=(3, 6)):
    """Grass from above, 32 x 32: matted shadow, then tufts that all lean a little one way, lit at the tip; and its edge over whatever is under it."""
    r = np.random.RandomState(seed)
    bright, pal = pal, quiet(pal)
    idx = tidy(steps(layers(32, 32, 4, 4, seed, 2), [.34, .52, .68]), 3) + 1
    img = paint(idx, pal)
    soil = dirt(3, DIRT if under is None else under, 4)
    if bare:
        b = layers(32, 32, 4, 4, seed + 31, 2)
        img[b < bare] = soil[b < bare]
    top = len(pal) - 1
    for k in range(tufts):
        x, y = r.randint(32), r.randint(32)
        lean = r.choice([-1, 0, 1, 1])
        for j in range(r.randint(2, blades + 1)):
            bx = x + j * 2 - 2
            tall = r.randint(2, 4)
            dot(img, bx, y, pal[1])
            for t in range(1, tall + 1):
                dot(img, bx + (lean if t == tall else 0), y - t, pal[min(top, 2 + t)])
    for k in range(many):
        c = flecks[r.randint(len(flecks))]
        x, y = r.randint(32), r.randint(32)
        c = (np.array(c, float) * .6 + bright[3] * .4).astype(np.uint8)
        dot(img, x, y, c)
        if r.rand() < .7:
            dot(img, x + 1, y, shift(np.array([c]), much=.8)[0])
    save(name + '_top', img)
    side = soil.copy()
    for row in range(2):
        long = [fringe[0] + int((fringe[1] - fringe[0] + 1) * q) for q in noise(32, 1, 8, 1, seed + 40 + row)[0]]
        for x in range(32):
            l = long[x] + (1 if r.rand() < .3 else 0) - (1 if r.rand() < .3 else 0)
            for y in range(16):
                p = row * 16 + y
                if y < l:
                    edge = l - y
                    c = top - (y > 0) if y < 2 and r.rand() < .55 else 3 if y < 2 else 2 if edge > 1 else 1
                    dot(side, x, p, pal[min(top, c)])
                elif y < l + 1:
                    dot(side, x, p, pal[0] if under is None else (np.array(pal[0]) * .8))
    save(name + '_side', side)


def leaves_on_ground(name, leaf, seed, under=DIRT, many=38):
    """Fallen leaves, 32 x 32: a mat of them in soft patches, and a few on top whose shape one can see."""
    r = np.random.RandomState(seed)
    deep = leaf[0]
    leaf = quiet(leaf, .55, 2.3)
    img = paint(tidy(steps(layers(32, 32, 4, 4, seed, 2), [.32, .5, .68]), 3) + 1, leaf)
    S = [[(0, 0, 2), (1, 0, 3), (2, 0, 2), (0, 1, 1), (1, 1, 2), (1, 2, 1)], [(0, 0, 3), (1, 0, 2), (0, 1, 2), (1, 1, 1), (2, 1, 1)], [(1, 0, 3), (0, 1, 3), (1, 1, 2), (2, 1, 1), (1, 2, 1)], [(0, 0, 2), (1, 0, 3), (2, 0, 3), (3, 0, 1), (1, 1, 1), (2, 1, 2)], [(0, 0, 3), (0, 1, 2), (1, 1, 2), (0, 2, 1)]]
    for k in range(many):
        x, y = r.randint(32), r.randint(32)
        up = r.randint(0, len(leaf) - 2)
        for a, b, c in S[r.randint(len(S))]:
            dot(img, x + a, y + b, leaf[min(len(leaf) - 1, c + up)])
        dot(img, x + 1, y + 3, leaf[1])
    save(name + '_top', img)
    side = dirt(3, under, 4).copy()
    for row in range(2):
        long = [2 + int(4 * q) for q in noise(32, 1, 9, 1, seed + 40 + row)[0]]
        for x in range(32):
            for y in range(long[x]):
                side[row * 16 + y, x] = img[y + 5, x]
            dot(side, x, row * 16 + long[x], deep)
        for k in range(5):
            x, y = r.randint(32), row * 16 + r.randint(6, 12)
            dot(side, x, y, leaf[3]); dot(side, x + 1, y, leaf[2])
    save(name + '_side', side)


def small_stones(name, pal, many, seed, squash=1.25, dark=.8):
    """Gravel, shingle, cobbles worn round: each stone lit from the upper left."""
    e, i, ox, oy = cells(32, 32, many, seed, squash, .1)
    r = np.random.RandomState(seed)
    tone = r.rand(i.max() + 1)[i]
    size = np.sqrt(32 * 32 / many)
    v = .5 + (tone - .5) * .55 - (ox * .5 + oy) / size * .55
    idx = steps(v, [.2, .42, .66, .9]) + 1
    idx[e < dark] = 0
    img = paint(tidy(idx), pal)
    save(name, img)


def sand():
    P = ramp('a07850 b58e60 c6a272 d5b584 e3c99b')
    n = layers(32, 32, 2, 8, 5, 2)
    idx = tidy(steps(n + .06 * np.sin((np.arange(32)[:, None] * 2 * np.pi / 8) + 3 * noise(32, 32, 2, 2, 8) * 2), [.33, .46, .68]), 1) + 1
    img = paint(idx, P)
    r = np.random.RandomState(4)
    for k in range(16):
        x, y = r.randint(32), r.randint(32)
        dot(img, x, y, P[0]) if k % 3 else [dot(img, x, y, P[4]), dot(img, x + 1, y, P[4])]
    save('sand', img)


SNOW = ramp('9fb0d4 bccbe6 d6e1f2 e8eff9 f7faff')


def snow():
    n = layers(32, 32, 3, 3, 7, 2)
    idx = tidy(steps(n, [.12, .3, .62]), 2) + 1
    img = paint(idx, SNOW)
    r = np.random.RandomState(6)
    for k in range(9):
        dot(img, r.randint(32), r.randint(32), SNOW[4])
    for k in range(3):
        x, y = r.randint(32), r.randint(32)
        dot(img, x, y, SNOW[1]); dot(img, x + 1, y, SNOW[1])
    save('snow', img)
    return img


def snow_over(name, body, seed):
    """Snow lying on top of something, with a ragged lip and blue under it."""
    top = np.array(Image.open(OUT + 'snow.png'))
    side = body.copy()
    h, w = side.shape[:2]
    r = np.random.RandomState(seed)
    for row in range(h // 16):
        long = [4 + int(5 * q) for q in noise(w, 1, w // 4, 1, seed + row)[0]]
        for x in range(w):
            for y in range(long[x]):
                side[row * 16 + y, x] = paint(np.array([[4 if y < 2 else 3 if y < long[x] - 2 else 2 if y < long[x] - 1 else 1]]), SNOW)[0, 0]
            side[row * 16 + long[x], x, :3] = (side[row * 16 + long[x], x, :3] * .6 + np.array([20, 26, 50]) * .4).astype(np.uint8)
    save(name, side)


def path():
    """Trodden earth, paler than what is beside it, with a few flat stones pressed into it."""
    P = quiet(ramp('5a4232 755841 8d6d50 a38262 b89876 cbb08e'), .5, 2.8)
    n = layers(32, 32, 3, 3, 11, 2)
    img = paint(tidy(steps(n, [.32, .5, .68]), 3) + 1, P)
    r = np.random.RandomState(12)
    G = quiet(ramp('75675a 8b7b69 9c8b76 ab9a83'), .8, 1.5)
    for k in range(6):
        x, y, w, h = r.randint(32), r.randint(32), r.randint(2, 5), r.randint(2, 4)
        for b in range(h):
            for a in range(w):
                if (a in (0, w - 1)) and (b in (0, h - 1)) and w > 2:
                    continue
                dot(img, x + a, y + b, G[3 if b == 0 else 2 if b < h - 1 else 1] if k % 3 else P[5 if b == 0 else 4])
        for a in range(w):
            dot(img, x + a, y + h, P[0] if k % 3 else P[1])
    save('path_top', img)
    P = ramp('5a4232 755841 8d6d50 a38262 b89876 cbb08e')
    side = dirt(3)
    r = np.random.RandomState(3)
    for row in range(2):
        for x in range(32):
            l = 2 + (r.rand() < .4)
            for y in range(l):
                dot(side, x, row * 16 + y, P[4 if y == 0 else 3])
            dot(side, x, row * 16 + l, P[1])
    save('path_side', side)
    M = ramp('3b2b26 4e3a30 644b3b 7b5f49 92765b')
    n = layers(32, 32, 3, 3, 15, 3)
    img = paint(tidy(steps(n, [.38, .52, .66]), 2), M)
    for x in range(0, 32):
        for k in (5, 13, 22, 29):
            if noise(32, 32, 4, 4, 16)[k, x] > .42:
                dot(img, x, k, M[0]); dot(img, x, k + 1, M[4])
    save('rut_top', img)


def moss():
    P = quiet(ramp('28331f 384726 4b5d2e 617439 7b8c47 99a45c'), .6, 2.6)
    e, i, ox, oy = cells(32, 32, 34, 21, 1.1)
    v = .55 - oy * .075 - ox * .03 + (layers(32, 32, 8, 8, 22, 2) - .5) * .9
    v[e < .8] -= .3
    save('moss', paint(tidy(steps(v, [.12, .32, .55, .75, .93])), P))


def roots():
    img = dirt(3)
    P = ramp('2c1f1c 4d3a2f 6d5543 8c7158')
    r = np.random.RandomState(9)
    for k in range(9):
        x, y = r.randint(32), r.randint(0, 32)
        for s in range(r.randint(9, 26)):
            dot(img, x, y, P[2 if s % 5 else 3]); dot(img, x + 1, y, P[1]); dot(img, x + 2, y, P[0])
            y += 1
            if r.rand() < .42:
                x += r.choice([-1, 1])
    save('roots_side', img)


def ice():
    P = ramp('5f87ad 7da6c8 9bc1dc b9d8ea dcedf6')
    n = layers(32, 32, 2, 3, 31, 2)
    img = paint(tidy(steps(n, [.36, .55, .72]), 2), P)
    r = np.random.RandomState(8)
    for k in range(6):
        x, y, dx = r.randint(32), r.randint(32), r.choice([-1, 1])
        for s in range(r.randint(6, 15)):
            dot(img, x, y, P[4]); dot(img, x, y + 1, P[0])
            x += dx
            y += r.rand() < .5
    save('ice', img)


if __name__ == '__main__':
    dirt(3, name='dirt')
    dirt(5, MUD, 2, 'mud')
    dirt(7, PEAT, 1, 'peat')
    turf('grass', ramp('3c3422 554a29 726133 8f783d ab904b c4a962'), 101, 13, [(178, 84, 34), (205, 122, 40), (150, 60, 30)], 8)
    turf('grass_spring', ramp('24421f 336027 48812f 639f3a 86bb4c acd46c'), 101, 14, [(240, 235, 215), (245, 205, 90), (235, 170, 200)], 8)
    turf('meadow', ramp('333a20 49512a 636935 7f8142 9b9752 b8ae6c'), 102, 14, [(205, 170, 80), (225, 215, 160)], 4)
    turf('meadow_spring', ramp('1f4422 2d6429 408632 5ca63d 80c04e a8d86e'), 102, 16, [(250, 250, 235), (250, 215, 80), (170, 140, 230)], 9)
    turf('sedge', ramp('20261f 2e362a 434c37 5a6344 717852 8c8f69'), 103, 13, [(120, 90, 60)], 3, under=MUD, fringe=(4, 8))
    turf('heath', ramp('2c2028 44303a 5d4349 75594f 8d6f58 a2546f'), 104, 12, [(168, 84, 128), (196, 112, 154), (140, 62, 110)], 26, under=PEAT)
    turf('alp', ramp('3b3a2c 545239 706c48 8b865a a5a071 beb98c'), 105, 12, [(150, 148, 145), (120, 118, 118)], 5, bare=.3)
    turf('down', ramp('3f4a24 56632f 707b3d 8b924d a5a65f c0bc7c'), 106, 10, [(235, 230, 210), (190, 90, 120)], 5, under=ramp('9c9483 b4ad9a cbc5b2 ddd8c8 ebe8dc f5f3ea'), fringe=(3, 5))
    leaves_on_ground('litter', ramp('4a2618 6d3719 924b1c b4641f d08530 e6a94e'), 111)
    leaves_on_ground('copper', ramp('482a22 653a28 854e2e a4663a c0824c d8a36a'), 112)
    leaves_on_ground('litter_spring', ramp('2c3a20 3f5428 577033 71893f 93a350 b8bd72'), 113)
    leaves_on_ground('needles', ramp('33211c 472e22 5f3f2b 785337 906a48 a88560'), 114, many=16)
    small_stones('gravel', quiet(ramp('5b4d42 746556 8b7a68 a08e79 b5a38c'), .62, 2.3), 46, 121)
    small_stones('shingle', quiet(ramp('3a3b45 575a66 747884 9295a0 b4b7be'), .7), 42, 122)
    sand(); s = snow(); path(); moss(); roots(); ice()
    snow_over('snowy_side', dirt(3), 131)
