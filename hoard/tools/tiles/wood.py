"""Bark and cut wood."""
from pix import *
from ground import DIRT

MOSS = ramp('28331f 3b4a27 52652f 6d803b 8a9a4b')


def ridged(name, pal, seed, ridges=5, wander=2.2, broken=.5, big=32, warm=None):
    """Bark in upright ridges that part and join, with black between them. Runs up without a join."""
    Y, X = np.mgrid[0:big, 0:big]
    w = (layers(big, big, 3, 2, seed, 2) - .5) * wander * 4
    u = (X + w) * ridges / big
    f = u - np.floor(u)
    which = np.floor(u).astype(int) % ridges
    r = np.random.RandomState(seed)
    tone = r.randint(0, 2, ridges)[which]
    # Each ridge is broken into plates at heights of its own
    off = r.randint(0, big, ridges)[which]
    n = layers(big, big, 8, 5, seed + 3, 2)
    plate = ((Y + off + (f * 3).astype(int)) % (big // 2 if ridges < 6 else big // 2)) < 1
    idx = np.select([f < .16, f < .4, f < .74, f < .9], [0, 3, 2, 1], 0) + tone * (f >= .16) * (f < .9)
    idx = idx + (n > .64) * (f >= .16) - (n < .33) * (f > .2)
    idx[plate & (layers(big, big, 5, 5, seed + 4, 1) > broken)] = 0
    idx = tidy(np.clip(idx, 0, len(pal) - 1))
    img = paint(idx, pal)
    save(name, img)
    return img


def overgrown(name, body, seed, much, top=False):
    img = body.copy()
    big = img.shape[0]
    n = layers(big, big, 4, 4, seed, 3)
    idx = steps(layers(big, big, 12, 12, seed + 2, 2), [.3, .5, .66]) + 1
    on = n > much
    m = paint(tidy(idx), MOSS)
    img[on] = m[on]
    under = np.roll(on, 1, 0) & ~on
    img[under, :3] = (img[under, :3] * .6).astype(np.uint8)
    save(name, img)


def smooth_bark(name, pal, seed, eyes=5, bands=0, big=32):
    """Beech: grey and close, with faint rings and old eyes. Birch: white, with black dashes and patches."""
    r = np.random.RandomState(seed)
    n = layers(big, big, 4, 8, seed, 3)
    idx = tidy(steps(n, [.3, .5, .72])) + 2
    img = paint(np.clip(idx, 0, 5), pal)
    for k in range(bands):
        x, y, l = r.randint(big), r.randint(big), r.randint(3, 10)
        for a in range(l):
            dot(img, x + a, y, pal[0 if 0 < a < l - 1 else 1])
            if l > 6 and 1 < a < l - 2:
                dot(img, x + a, y + 1, pal[1])
    for k in range(eyes):
        x, y = r.randint(big), r.randint(big)
        for a, b, c in [(1, 0, 1), (2, 0, 1), (3, 0, 1), (0, 1, 1), (1, 1, 0), (2, 1, 0), (3, 1, 0), (4, 1, 1), (1, 2, 5), (2, 2, 5), (3, 2, 4)]:
            dot(img, x + a, y + b, pal[c])
    for k in range(14 if not bands else 5):
        x, y, l = r.randint(big), r.randint(big), r.randint(3, 7)
        for a in range(l):
            dot(img, x + a, y, pal[2])
    save(name, img)


def scaly(name, pal, seed, big=32):
    """Pine: plates like scales, red at the edges."""
    e, i, ox, oy = cells(big, big, 26, seed, .6)
    r = np.random.RandomState(seed)
    v = r.randint(2, 4, i.max() + 1)[i] + (ox < -1) * 1 - (oy > 3) * 1 + (layers(big, big, 9, 9, seed, 2) > .62)
    v[e < 1.1] = 0
    v[(e >= 1.1) & (e < 1.9) & (oy < 0)] += 1
    save(name, paint(tidy(np.clip(v, 0, 5)), pal))


def rings(name, pal, bark, seed):
    img = rgba()
    r = np.random.RandomState(seed)
    for y in range(16):
        for x in range(16):
            d = max(abs(x - 7.5), abs(y - 7.5)) * .55 + np.hypot(x - 7, y - 8) * .5
            edge = min(x, y, 15 - x, 15 - y)
            k = int(d * 1.05 + noise(16, 16, 3, 3, seed)[y, x] * 1.5)
            dot(img, x, y, bark[1 if (x + y) % 3 else 2] if edge == 0 else pal[4 if d < 1 else 1 if k % 3 == 0 else 3 if k % 3 == 1 else 2])
    for t in range(6):
        dot(img, 8 + t, 8 + (t + 1) // 3, pal[0])
    save(name, img)


OAK = ramp('1f1716 35271f 4d392b 684f3a 84684c a08361')
if __name__ == '__main__':
    o = ridged('oak_bark', OAK, 3, 5)
    overgrown('oak_moss', o, 5, .47)
    overgrown('oak_moss_top', o, 6, .3)
    lying = np.rot90(o).copy()
    save('fallen_side', lying)
    overgrown('fallen_x_top', lying, 7, .42)
    overgrown('fallen_z_top', o, 8, .42)
    smooth_bark('beech_bark', ramp('38343a 544f52 716b69 8d8781 a8a199 c1baae'), 8, 5)
    smooth_bark('birch_bark', ramp('28232a 544c50 a39a96 cbc3b8 e4ddd0 f5f1e7'), 9, 2, 15)
    scaly('pine_bark', ramp('231818 41281f 603c2b 80523a 9c6c4b b98a62'), 11)
    ridged('willow_bark', ramp('1d1b19 322e29 4a443b 645d4f 7e7664 9a917c'), 13, 6, 3.2)
    scaly('apple_bark', ramp('251d1d 3e3130 574745 73605a 8e7a70 aa968a'), 15)
    ridged('dead_wood', ramp('4a433f 6e655e 8f867c aba298 c3bbaf d8d1c5'), 17, 8, 1.2, .8)
    ridged('sorrow_bark', ramp('241a20 3f2d30 5e443e 7f5f4e 9f7d64 bf9d80'), 19, 4, 4.5, .6)
    H = ramp('6a3f24 8d5a33 ad7746 c69560 dcb381')
    rings('oak_top', H, OAK, 21)
    ridged('heart_side', ramp('3d2118 5a3423 784a30 946342 b18059 c89a70'), 23, 3, 5.5, .35)
    rings('heartwood', ramp('3d2118 5a3423 784a30 946342 b18059'), OAK, 22)
