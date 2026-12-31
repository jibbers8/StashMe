"""A first set of little pictures for effects: assets/hoard/motes. White and grey, so that whoever uses one gives it its colour."""
import math, os, random
from PIL import Image
OUT = os.path.join(os.path.dirname(__file__), '../src/main/resources/assets/hoard/motes')
os.makedirs(OUT, exist_ok=True)


def save(name, size, f, high=None):
    i = Image.new('RGBA', (size, high or size))
    for y in range(high or size):
        for x in range(size):
            v = f(x, y)
            if v is None: continue
            if not isinstance(v, tuple): v = (255, v)
            i.putpixel((x, y), (v[0], v[0], v[0], max(0, min(255, int(v[1])))))
    i.save(os.path.join(OUT, name + '.png'))


def art(name, *rows):
    """. nothing, 1-9 how solid, letters a-e how dark"""
    shade = dict(a=230, b=195, c=160, d=120, e=80)
    save(name, len(rows[0]), lambda x, y: None if rows[y][x] == '.' else (shade[rows[y][x]], 255) if rows[y][x] in shade else (255, int(rows[y][x]) * 28 + 3), len(rows))


def round_(size, steps, hole=0.0):
    c = (size - 1) / 2
    def f(x, y):
        d = math.hypot(x - c, y - c) / (size / 2)
        for r, a in steps:
            if d <= r and d >= hole: return a
        return None
    return f


art('spark', '.1.', '191', '.1.')
art('dot', '9')
art('ember', '.33.', '3993', '3993', '.33.')
art('star', '...3...', '...6...', '...9...', '3699963', '...9...', '...6...', '...3...')
art('flake', '3.3.3', '.363.', '36963', '.363.', '3.3.3')
art('leaf', '...ab..', '..aabb.', '.aaabbc', 'baabbc.', '.bbbc..', '..cc...', '.d.....')
art('petal', '.ab.', 'aaab', 'aabb', '.bc.')
art('feather', '.....ab', '...aabb', '..aaabc', '.aabbc.', 'aabbc..', 'abc....', 'd......')
art('drop', '.9.', '999', '999', '696')
art('shard', '..9..', '.996.', '.996.', '9966.', '.966.', '..6..', '..3..')
art('bone', 'a.a...', 'aab...', '..ab..', '...ab.', '...abb', '....b.')
art('flame', '....3...', '...36...', '...663..', '..3966..', '..69963.', '.3699963', '.6999996', '.3699963', '..36663.')
art('bubble', '.363.', '37..3', '6...6', '3...3', '.363.')
art('note', '..99', '..9.', '..9.', '999.', '999.')
save('glow', 16, round_(16, [(.2, 255), (.36, 170), (.52, 105), (.7, 58), (.86, 28), (1.0, 11)]))
save('ring', 32, round_(32, [(.86, 120), (.94, 255), (1.0, 120)], .8))
save('ripple', 32, round_(32, [(.62, 60), (.68, 150), (.86, 40), (.92, 230), (1.0, 90)], .56))
rnd = random.Random(4)
for n in range(3):
    lumps = [(rnd.uniform(4.5, 11.5), rnd.uniform(5, 11), rnd.uniform(2.6, 4.6)) for _ in range(6)]
    def puff(x, y):
        d = max(1 - math.hypot(x - a, y - b) / r for a, b, r in lumps)
        if d <= 0: return None
        return (255 - 14 * max(0, y - 6), 225 if d > .34 else 150 if d > .14 else 70)
    save('smoke_%d' % n if n else 'smoke', 16, puff)
    spots = {(rnd.randrange(16), rnd.randrange(16)) for _ in range(26)}
    core = [(rnd.uniform(5, 11), rnd.uniform(5, 11), rnd.uniform(1.6, 3.4)) for _ in range(5)]
    save('splat_%d' % n if n else 'splat', 16, lambda x, y: (205 + 50 * ((x * 7 + y * 3) % 5 > 2), 235) if any(math.hypot(x - a, y - b) < r for a, b, r in core) or ((x, y) in spots and math.hypot(x - 7.5, y - 7.5) < 8) else None)
def crack():
    i = {}
    for k in range(7):
        a = k * math.tau / 7 + rnd.uniform(-.3, .3); x = y = 16.0; long = rnd.uniform(9, 15.5)
        for s in range(int(long * 2)):
            a += rnd.uniform(-.38, .38); x += math.cos(a) * .5; y += math.sin(a) * .5
            i[int(x), int(y)] = 255 if s < long * 1.3 else 150
            if s < long * .6: i[int(x) + 1, int(y)] = 200
    return i
lines = crack()
save('crack', 32, lambda x, y: lines.get((x, y)))
save('scorch', 32, lambda x, y: (lambda d: None if d > 1 else int(245 * (1 - d) ** .6 * (.72 + .28 * rnd.random())) // 32 * 32)(math.hypot(x - 15.5, y - 15.5) / (13 + 3 * math.sin(math.atan2(y - 15.5, x - 15.5) * 7))))
def circle(x, y):
    dx, dy = x - 31.5, y - 31.5; d = math.hypot(dx, dy); a = math.atan2(dy, dx)
    if 30 < d < 31.6 or 23.2 < d < 24.4: return 255
    if 25.6 < d < 29 and (int((a + math.pi) / math.tau * 48) * 7919 >> 2) % 3 and int(d) % 3 != 2: return 235
    for k in range(5):
        p, q = [(23.6 * math.cos(math.tau * j / 5 - math.pi / 2), 23.6 * math.sin(math.tau * j / 5 - math.pi / 2)) for j in (k, k + 2)]
        n = abs((q[1] - p[1]) * dx - (q[0] - p[0]) * dy + q[0] * p[1] - q[1] * p[0]) / math.hypot(q[0] - p[0], q[1] - p[1])
        if n < .62 and d < 23.6: return 220
    return None
save('circle', 64, circle)
runes = ['1.1111.1.1', '11.1.1.111', '.1.111.1.1', '1.1.11..11', '111..1.1.1', '1..111.1..']
for n in range(4):
    r2 = random.Random(n * 5 + 3); bits = {(3, y) for y in range(1, 8)} if n % 2 else {(2, y) for y in range(1, 8)}
    x, y = 3, 1 + n
    for _ in range(7):
        bits.add((x, y)); x = min(6, max(1, x + r2.choice([-1, 1]))); y = min(7, max(1, y + r2.choice([0, 1])))
    save('rune_%d' % n if n else 'rune', 8, lambda x, y: 255 if (x, y) in bits else None, 9)
save('slash', 32, lambda x, y: (lambda e: None if e <= 0 else int(255 * min(1, e)) // 28 * 28)((1 - abs(y - 3.5) / 4) * (x / 31) ** .8 * 1.3), 8)
save('bolt', 32, lambda x, y: 255 if abs(y - 3.5 - 2.2 * math.sin(x * .9) * math.cos(x * .37)) < .8 else 90 if abs(y - 3.5 - 2.2 * math.sin(x * .9) * math.cos(x * .37)) < 1.9 else None, 8)
