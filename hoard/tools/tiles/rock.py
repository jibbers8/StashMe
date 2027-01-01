"""Rock, in drawings four blocks across so that cracks and faces run from one block to the next."""
from pix import *

STONE = ramp('34302f 4b4543 645d58 7d756d 978e83 b3a99b')
CLIFF = ramp('241f29 352e3a 48404b 5d535d 756972 91838a')
GRANITE = ramp('2f3444 434a5c 5a6275 747c8d 929aa8 b5bcc6')
SLATE = ramp('1f2433 2e3547 3f485d 546076 6f7b91 919cae')
BASALT = ramp('17151d 24212b 34303c 47424f 5f5966 7d7681')
CHALK = ramp('8f8778 aca491 c5bda9 d8d2c0 e9e4d6 f6f3ea')
MOSS = ramp('28331f 3b4a27 52652f 6d803b 8a9a4b')


def light(h, k):
    """How a surface this high at each pixel looks with the light coming from up and to the left."""
    return (h - np.roll(h, 1, 0)) * k + (h - np.roll(h, 1, 1)) * k * .5


def crag(name, pal, seed, many=22, squash=1.5, rough=.55, crack=1.1, big=64, lines=0., out=True, split=.5, lean=0):
    """Broken faces: slabs of different tone, each lit along its top and dark where it goes under the next."""
    warp = (layers(big, big, 6, 6, seed + 1, 2) - .5) * 9
    e, i, ox, oy = cells(big, big, many, seed, squash)
    Y, X = np.mgrid[0:big, 0:big]
    sx, sy = (X + warp.astype(int) + lean * Y) % big, (Y + np.roll(warp, 13, 1).astype(int)) % big
    e, i, ox, oy = e[sy, sx], i[sy, sx], ox[sy, sx], oy[sy, sx]
    r = np.random.RandomState(seed)
    tone, tilt = r.rand(i.max() + 1)[i], (r.rand(i.max() + 1) - .5)[i]
    size = np.sqrt(big * big / many)
    v = .5 + (tone - .5) * .5 - (oy + ox * tilt * 1.4) / size * .5 + (layers(big, big, 10, 10, seed + 5, 2) - .5) * rough
    if lines:
        v += lines * (noise(big, big, 3, 24, seed + 8) - .5)
    idx = steps(v, [.12, .32, .55, .76]) + 1
    idx = tidy(idx, 1)
    # Only some of the joins have opened; along the rest one face just stands a little proud of the next
    gap = e < crack * 1.25 * (layers(big, big, 7, 7, seed + 12, 2) > split)
    idx[gap] = 0
    join = (e < 1) & ~gap
    idx[join & (oy > 0)] = np.maximum(idx[join & (oy > 0)] - 1, 1)
    lit = np.roll(gap, 1, 0) & ~gap | join & (oy < 0)
    idx[lit] = np.minimum(idx[lit] + 1, 5)
    # Chips
    for k in range(big // 3):
        x, y = r.randint(big), r.randint(big)
        l = r.randint(2, 5)
        for a in range(l):
            idx[y, (x + a) % big] = min(5, idx[y, (x + a) % big] + 1)
            idx[(y + 1) % big, (x + a) % big] = max(0, idx[(y + 1) % big, (x + a) % big] - 1)
    img = paint(idx, pal)
    if out:
        save(name, img)
    return img


def columns(name, pal, seed, wide=9, big=64):
    """Rock that cooled in posts: tall faces side by side, broken across here and there."""
    r = np.random.RandomState(seed)
    xs, x = [], 0
    while x < big - 4:
        w = r.randint(wide - 3, wide + 3)
        if big - x - w < 5:
            w = big - x
        xs.append((x, w))
        x += w
    idx = np.zeros((big, big), int)
    grain = layers(big, big, 16, 5, seed, 2)
    wave = ((noise(1, big, 1, 4, seed + 2)[:, 0] - .5) * 3).astype(int)
    for (x, w) in xs:
        base = r.randint(1, 4)
        cuts = sorted(r.choice(np.arange(0, big, 2), r.randint(2, 5), replace=False))
        for y in range(big):
            b = base + (sum(y >= c for c in cuts) * 7 + x) % 2
            for a in range(w):
                f = a / (w - 1)
                c = b + (1 if f < .25 else 0) - (1 if f > .7 else 0) + (1 if grain[y, (x + a) % big] > .63 else -1 if grain[y, (x + a) % big] < .33 else 0)
                # They crack aslant and not right through, or they would look like boards.
                if a == w - 1:
                    c = 0 if grain[y, x % big] > .4 else 1
                if y + a // 3 in cuts and grain[y, (x + a) % big] > .42:
                    c = 0
                elif y - 1 + a // 3 in cuts and a < w - 1 and grain[y, (x + a) % big] > .5:
                    c = min(5, b + 1)
                idx[y, (x + a + wave[y]) % big] = max(0, min(5, c))
    save(name, paint(tidy(idx), pal))


def heads(name, pal, seed, many=14, big=32):
    """The same posts from above: worn ends that fit together."""
    e, i, ox, oy = cells(big, big, many, seed, 1, .2)
    r = np.random.RandomState(seed)
    v = r.randint(2, 4, i.max() + 1)[i] + (layers(big, big, 8, 8, seed, 2) > .62) - (layers(big, big, 8, 8, seed + 3, 2) < .36)
    v[e < 1.5] += (oy < 0)[e < 1.5]
    v[e < .9] = 0
    save(name, paint(tidy(v), pal))


def beds(name, pal, seed, big=64):
    """Thin beds, split along their length."""
    r = np.random.RandomState(seed)
    bend = ((layers(big, big, 2, 2, seed, 2) - .5) * 8).astype(int)
    rows, y = [], 0
    while y < big:
        h = min(r.choice([2, 3, 3, 4, 5, 7]), big - y)
        rows.append((y, h, r.randint(1, 4)))
        y += h
    line = np.zeros((big, 3), int)
    for y, h, t in rows:
        for k in range(h):
            line[y + k] = (k, h, t)
    Y, X = np.mgrid[0:big, 0:big]
    q = line[(Y + bend) % big]
    grain = noise(big, big, 6, 32, seed + 4)
    idx = q[..., 2] + (q[..., 0] == 0) + (grain > .66) - (grain < .33)
    idx[q[..., 0] == q[..., 1] - 1] = 0
    breaks = noise(big, big, 20, 7, seed + 6) > .8
    idx[breaks & (q[..., 1] > 2)] = 0
    save(name, paint(tidy(np.clip(idx, 0, 5)), pal))


def mossy(name, body, seed, much):
    img = body.copy()
    big = img.shape[0]
    n = layers(big, big, 5, 5, seed, 3)
    e = layers(big, big, 14, 14, seed + 2, 2)
    on = n > much
    idx = steps(e, [.3, .48, .66]) + 1
    m = paint(tidy(idx), MOSS)
    img[on] = m[on]
    under = np.roll(on, 1, 0) & ~on
    img[under, :3] = (img[under, :3] * .55).astype(np.uint8)
    save(name, img)


if __name__ == '__main__':
    s = crag('stone', STONE, 3, 15, 1.7, .75, 1.1, split=.5, lines=.3)
    mossy('mosstone', s, 41, .52)
    mossy('mosstone_top', s, 42, .4)
    crag('cliff', CLIFF, 11, 15, .6, .8, 1.1, split=.48, lean=1)
    g = crag('granite', GRANITE, 17, 11, 1.2, .7, 1.0, split=.52, lean=-1, lines=.15)
    beds('slate', SLATE, 23)
    crag('slate_top', SLATE, 24, 10, 1., .5, .7, 32)
    columns('basalt', BASALT, 31)
    heads('basalt_top', BASALT, 32)
    crag('chalk', CHALK, 37, 12, 2.0, .45, .8, 64, .35, split=.55)
    from ground import snow_over
    snow_over('snowrock_side', g, 133)
