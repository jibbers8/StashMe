"""What every sound here is made with: noise, things that ring, air that moves, rooms, and the scales they are weighed on.

Sounds are float arrays at 44100, (n,) for one ear or (n, 2) for two. Nothing here is a sample of anything.
"""
import numpy as np
from scipy import signal

SR = 44100


def n(sec):
    return max(1, int(round(sec * SR)))


def t(sec):
    return np.arange(n(sec)) / SR


def db(x):
    return 10 ** (x / 20)


# ---------------------------------------------------------------- putting together

def mix(*parts):
    """Lays parts over one another. A part is a sound, (sound, gain in dB) or (sound, gain in dB, when)."""
    out, two = [], False
    for p in parts:
        if not isinstance(p, tuple):
            p = (p, 0, 0)
        x, g, at = (p + (0,))[:3]
        x = np.asarray(x, float)
        two |= x.ndim == 2
        if len(x) > 400 and np.abs(x[-1]).max() > .004 * np.abs(x).max():
            x = fade(x, 0, .003)  # nothing may simply stop: that is a click
        out.append((x * db(g), n(at) if at > 0 else 0))
    y = np.zeros((max(len(x) + a for x, a in out),) + ((2,) if two else ()))
    for x, a in out:
        y[a:a + len(x)] += x[:, None] if two and x.ndim == 1 else x
    return y


def pan(x, p):
    """p from -1 left to 1 right, a number or one for every sample."""
    a = (np.clip(p, -1, 1) + 1) * np.pi / 4
    return np.stack([x * np.cos(a), x * np.sin(a)], 1) * np.sqrt(2)


def fit(x, sec):
    m = n(sec)
    if len(x) >= m:
        return x[:m]
    return np.concatenate([x, np.zeros((m - len(x),) + x.shape[1:])])


def fade(x, i=0.0, o=0.01):
    x = np.array(x, float)
    a, b = min(len(x), n(i) if i else 0), min(len(x), n(o) if o else 0)
    s = (lambda r: r[:, None]) if x.ndim == 2 else (lambda r: r)
    if a > 1:
        x[:a] *= s(.5 - .5 * np.cos(np.linspace(0, np.pi, a)))
    if b > 1:
        x[-b:] *= s(.5 + .5 * np.cos(np.linspace(0, np.pi, b)))
    return x


# ---------------------------------------------------------------- shapes in time

def env(*points):
    """Straight lines between (time, value)."""
    ts, vs = zip(*points)
    return np.interp(t(ts[-1]), ts, vs)


def curve(sec, *points):
    """Smooth line through (fraction, value): for pitch and speed, where corners can be heard."""
    from scipy.interpolate import PchipInterpolator
    xs, ys = zip(*points)
    return PchipInterpolator(xs, ys)(np.linspace(0, 1, n(sec)))


def decay(sec, t60, attack=0.0005):
    """Rises at once and dies away, 60 dB down after t60."""
    x = t(sec)
    return np.exp(-6.9 * x / t60) * np.minimum(1, x / attack if attack else 1)


def wander(r, sec, rate, lo=0., hi=1.):
    """A smooth random line, moving about `rate` times a second."""
    k = max(4, int(sec * rate) + 4)
    y = np.interp(np.linspace(0, k - 1, n(sec)), np.arange(k), r.uniform(0, 1, k))
    w = max(1, int(SR / rate / 2))
    if w > 1:
        c = np.cumsum(np.concatenate([[0], np.pad(y, (w // 2, w - w // 2 - 1), mode='edge')]))
        y = (c[w:] - c[:-w]) / w
    return lo + (hi - lo) * y[:n(sec)]


# ---------------------------------------------------------------- noise and filters

def white(r, sec):
    return r.standard_normal(n(sec))


def tilt(r, sec, slope):
    """Noise that falls by `slope` dB an octave: 0 white, -3 pink, -6 brown. Level 1 rms."""
    m = n(sec)
    f = np.fft.rfftfreq(m, 1 / SR)
    a = np.zeros(len(f))
    a[1:] = np.maximum(f[1:], 20) ** (slope / 6.02)
    y = np.fft.irfft(a * (r.standard_normal(len(f)) + 1j * r.standard_normal(len(f))), m)
    return y / (y.std() + 1e-12)


def _sos(x, *a, **k):
    return signal.sosfilt(signal.butter(*a, output='sos', fs=SR, **k), x, axis=0)


def low(x, f, o=2):
    return _sos(x, o, min(f, SR * .49))


def high(x, f, o=2):
    return _sos(x, o, f, btype='high')


def band(x, lo, hi, o=2):
    return _sos(x, o, [lo, min(hi, SR * .49)], btype='band')


def bell(x, f, gain, q=1.):
    """Raises or lowers what lies about f."""
    A, w = 10 ** (gain / 40), 2 * np.pi * f / SR
    al = np.sin(w) / (2 * q)
    b = np.array([1 + al * A, -2 * np.cos(w), 1 - al * A])
    a = np.array([1 + al / A, -2 * np.cos(w), 1 - al / A])
    return signal.lfilter(b / a[0], a / a[0], x, axis=0)


def shelf(x, f, gain, top=True):
    A, w = 10 ** (gain / 40), 2 * np.pi * f / SR
    c, al, s = np.cos(w), np.sin(w) / np.sqrt(2), 2 * np.sqrt(10 ** (gain / 40)) * np.sin(w) / np.sqrt(2)
    k = 1 if top else -1
    b = [A * ((A + 1) + k * (A - 1) * c + s), -2 * k * A * ((A - 1) + k * (A + 1) * c), A * ((A + 1) + k * (A - 1) * c - s)]
    a = [(A + 1) - k * (A - 1) * c + s, 2 * k * ((A - 1) - k * (A + 1) * c), (A + 1) - k * (A - 1) * c - s]
    return signal.lfilter(np.array(b) / a[0], np.array(a) / a[0], x, axis=0)


def sweep(x, f, q=1., kind='low', step=64):
    """A filter whose corner moves: f is one number for every sample."""
    y, z = np.empty_like(x), None
    for i in range(0, len(x), step):
        w = 2 * np.pi * min(max(20, f[min(i, len(f) - 1)]), SR * .45) / SR
        al, c = np.sin(w) / (2 * q), np.cos(w)
        a = np.array([1 + al, -2 * c, 1 - al])
        b = {'low': [(1 - c) / 2, 1 - c, (1 - c) / 2], 'high': [(1 + c) / 2, -1 - c, (1 + c) / 2], 'band': [al, 0, -al]}[kind]
        if z is None:
            z = np.zeros((2,) + x.shape[1:])
        y[i:i + step], z = signal.lfilter(np.array(b) / a[0], a / a[0], x[i:i + step], axis=0, zi=z)
    return y


def drive(x, much):
    """Pushed into softness: rounder tops, more to hear at the same peak."""
    return np.tanh(x * much) / np.tanh(much)


# ---------------------------------------------------------------- things that ring

def ring(sec, freqs, t60s, amps, r=None, hit=0.0004, spread=0.0):
    """Struck and left to ring: a sum of dying waves, each struck by a knock `hit` long (longer is duller). `spread` splits each into a pair that beats."""
    m = n(sec)
    x = np.zeros(m)
    x[0] = 1
    y = np.zeros(m)
    for f, d, a in zip(np.atleast_1d(freqs), np.broadcast_to(t60s, np.shape(freqs)), np.broadcast_to(amps, np.shape(freqs))):
        for k in ((-1, 1) if spread else (0,)):
            g = f * (1 + k * spread * (r.uniform(.3, 1) if r is not None else 1))
            if g > SR * .46:
                continue
            p = np.exp(-6.9 / (d * SR))
            w = 2 * np.pi * g / SR
            ph = r.uniform(-.6, .6) if r is not None else 0
            # sin(w i + ph) p^i as a two pole filter struck once
            y += a * (.6 if spread else 1) * signal.lfilter([np.sin(ph), p * np.sin(w - ph)], [1, -2 * p * np.cos(w), p * p], x)
    h = max(2, n(hit))
    k = np.sin(np.linspace(0, np.pi, h + 2))[1:-1]
    return np.convolve(y, k / k.sum())[:m]


def bar(f1, k, r=None, off=0.004):
    """How a bar of steel divides, from the k-th up: 1, 2.76, 5.40, 8.93 ... A blade is one of these."""
    i = np.arange(k[0], k[1])
    f = f1 * ((2 * i + 1) / 3.0112) ** 2
    return f * (1 + (r.normal(0, off, len(i)) if r is not None else 0))


def plate(f1, count, r, thick=1.):
    """How a small bent plate divides: thick with parts, no order to the ear."""
    a, b = np.meshgrid(np.arange(1, 14), np.arange(1, 14))
    f = np.sort((a ** 2 + (b * r.uniform(1.1, 1.7)) ** 2).ravel() * 1.0) ** thick
    f = f / f[0] * f1
    return f[:count] * (1 + r.normal(0, .02, count))


def grains(r, sec, rate, one, level=lambda u: 1.):
    """Many small sounds at chance times. rate is a number or a function of the time gone (0..1), `one` makes one of them."""
    m, y = n(sec), np.zeros(n(sec))
    at = 0.
    while True:
        u = at / sec
        k = rate(u) if callable(rate) else rate
        at += r.exponential(1 / max(k, .5))
        if at >= sec:
            return y
        g = np.asarray(one()) * level(at / sec)
        i = n(at) - 1
        g = g[:m - i]
        y[i:i + len(g)] += g


def tick(r, f, ms, sharp=1.):
    """A very small click of one colour."""
    s = ms / 1000
    return ring(s * 3, [f * r.uniform(.9, 1.1), f * r.uniform(1.5, 2.2)], [s * 2, s], [1, .5 * sharp], r, hit=.0001)


def thump(f0, f1, sec, drop=.03, hard=1.6, skin=.4):
    """The body of a blow: a low note that falls as it dies. skin: how much of it there is for small speakers."""
    x = t(sec)
    f = f1 + (f0 - f1) * np.exp(-x / drop)
    y = np.sin(2 * np.pi * np.cumsum(f) / SR) * decay(sec, sec * 1.05, .0012)
    y = drive(y, hard)
    return fade(y * (1 - skin * .3) + skin * felt(y, 140, 900, 5) if skin else y, 0, sec * .2)


def struck(x, much=7., sec=.045, at=0.):
    """Lets the blow stand clear of its own body: what comes after the first moment steps back by so many dB. A big sound that is all body is a wall, not a hit."""
    k = np.maximum(0, np.arange(len(x)) / SR - at)
    g = db(-much) + (1 - db(-much)) * np.exp(-(k / sec) ** 1.3)
    return x * (g[:, None] if x.ndim == 2 else g)


def felt(x, lo=130, hi=1100, much=9):
    """The overtones a low blow would have on something small: a laptop has no 40 Hz, but the ear puts it back if it is given 120, 160, 200."""
    y = x / (np.abs(x).max() + 1e-9)
    y = band(np.tanh(y * much + .5), lo, hi, 2)
    return y / (np.abs(y).max() + 1e-9)


def whoosh(r, sec, f, amp, width=.35, body=0.):
    """Air torn by something passing: noise gathered about a moving pitch f, as loud as amp. Width as a share of the pitch."""
    m = n(sec)
    f, amp = np.broadcast_to(f, m), np.broadcast_to(amp, m)
    y = np.zeros(m)
    for k, g, w in ((1, 1, width), (1.9, .5, width * 1.3), (3.4, .22, width * 1.6)):
        bw = max(30, float(f.mean()) * w)
        z = low(r.standard_normal(m) + 1j * r.standard_normal(m), bw, 2)
        y += g * np.real(z / z.std() * np.exp(2j * np.pi * np.cumsum(np.minimum(f * k, 18000)) / SR + 1j * r.uniform(0, 6)))
    if body:
        y += body * tilt(r, sec, -6)[:m]
    return y * amp


def swingspeed(sec, peak=.55, sharp=2.2):
    """How fast the tip of a swung thing goes, 0..1..0: gathers, whips through, is stopped."""
    x = np.linspace(0, 1, n(sec))
    k = np.log(.5) / np.log(peak)
    return np.sin(np.pi * x ** k) ** sharp


# ---------------------------------------------------------------- rooms

_ROOMS = {}


def room(sec, bright=6000, dark=250, early=.012, seed=1, dense=1.):
    """Two ears of a room, made of noise that dies: the top sooner than the bottom, with a few plain echoes first."""
    key = (sec, bright, dark, early, seed, dense)
    if key in _ROOMS:
        return _ROOMS[key]
    r = np.random.default_rng(seed)
    out = []
    x = t(sec * 1.15)
    for ear in range(2):
        y = np.zeros(len(x))
        edges = [dark * .5, dark, dark * 2, dark * 4, dark * 8, dark * 16, 16000]
        for lo, hi in zip(edges, edges[1:]):
            if lo >= hi or lo > 15000:
                break
            mid = np.sqrt(lo * hi)
            d = sec * (1 / (1 + (mid / bright) ** 1.2)) * (1 if mid > dark * .8 else .8)
            z = band(r.standard_normal(len(x)), lo, min(hi, 16000), 1)
            y += z * np.exp(-6.9 * x / max(.05, d)) * (1 / (1 + (mid / bright)))
        y *= np.minimum(1, x / (early * 1.5)) ** .7
        for _ in range(int(9 * dense)):
            i = n(early * r.uniform(.4, 4.5))
            if i < len(y):
                y[i] += r.choice([-1, 1]) * r.uniform(1.5, 4) * np.exp(-i / n(early * 3))
        out.append(y / np.sqrt((y ** 2).sum()))
    _ROOMS[key] = np.stack(out, 1)
    return _ROOMS[key]


def hall(x, wet=-12, sec=1.2, before=.0, two=None, **k):
    """x standing in a room. wet in dB against x itself."""
    ir = room(sec, **k)
    two = x.ndim == 2 if two is None else two
    X = x if x.ndim == 2 else np.stack([x, x], 1)
    w = np.stack([signal.fftconvolve(X[:, i], ir[:, i]) for i in (0, 1)], 1)
    w = high(w, 150, 2)  # a room that booms makes every blow the same blow
    if before:
        w = np.concatenate([np.zeros((n(before), 2)), w])
    y = mix(X, (w, wet))
    return y if two else y.mean(1)


# ---------------------------------------------------------------- scales to weigh on

_K = np.array([[1.53512485958697, -2.69169618940638, 1.19839281085285, 1., -1.69065929318241, .73248077421585], [1., -2., 1., 1., -1.99004745483398, .99007225036621]])


def _k(x):
    # The two filters of BS.1770, made for 48000; at 44100 they sit a hair lower, which does not matter here.
    return signal.sosfilt(_K, x, axis=0)


def loud(x, win=.1):
    """How loud the loudest `win` seconds are, in dB, as the ear weighs it."""
    y = _k(np.concatenate([x, np.zeros((n(win),) + x.shape[1:])])) ** 2
    y = y.mean(1) * 2 if y.ndim == 2 else y * 2  # one ear's sound comes out of both speakers
    c = np.concatenate([[0], np.cumsum(y)])
    w = n(win)
    return 10 * np.log10(max(1e-12, ((c[w:] - c[:-w]) / w).max())) - .69


def lufs(x):
    """Loudness of a long piece, with the quiet parts left out as the standard has it."""
    y = _k(x) ** 2
    y = y.sum(1) if y.ndim == 2 else y * 2
    w, h = n(.4), n(.1)
    c = np.concatenate([[0], np.cumsum(y)])
    b = (c[w::h] - c[:-w:h][:len(c[w::h])]) / w
    l = -.69 + 10 * np.log10(b + 1e-12)
    b = b[l > -70]
    if not len(b):
        return -99.
    g = -.69 + 10 * np.log10(b.mean()) - 10
    return -.69 + 10 * np.log10(b[(-.69 + 10 * np.log10(b)) > g].mean())


def limit(x, ceil=-1., look=.0015, back=.06):
    """Holds peaks under the ceiling without squashing what comes after them."""
    c = db(ceil)
    p = np.abs(x).max(1) if x.ndim == 2 else np.abs(x)
    if p.max() <= c:
        return x
    from scipy.ndimage import maximum_filter1d, uniform_filter1d
    w = n(look) * 2 + 1
    need = np.minimum(1, c / np.maximum(maximum_filter1d(p, w), 1e-9))
    # let go slowly
    g, k = -np.log(need), np.exp(-1 / (back * SR))
    from numpy.lib.stride_tricks import sliding_window_view  # noqa: F401  (kept simple: a running decay in blocks)
    out, b, last = np.empty_like(g), 32, 0.
    for i in range(0, len(g), b):
        s = g[i:i + b]
        d = last * k ** np.arange(1, len(s) + 1)
        out[i:i + b] = np.maximum(s, d)
        last = out[min(i + b, len(g)) - 1]
    g = np.exp(-uniform_filter1d(out, n(look), mode='nearest'))
    y = x * (g[:, None] if x.ndim == 2 else g)
    return np.clip(y, -c, c)


def finish(x, level, ceil=-1., lowest=28, tail=None, punch=0.):
    """Ready to leave: no rumble below hearing, nothing before the start, a clean end, as loud as it should be."""
    x = np.asarray(x, float)
    x = high(x, lowest, 2)
    p = np.abs(x).max(1) if x.ndim == 2 else np.abs(x)
    top = p.max()
    if top <= 0:
        return x
    i = max(0, int(np.argmax(p > top * .004)) - 8)
    rest = np.nonzero(p > top * db(-54))[0]
    x = x[i:rest[-1] + 1]
    if tail:
        x = fit(x, min(len(x) / SR, tail))
    x = fade(x, .0004, min(.15, len(x) / SR * .3))
    if punch:
        x = drive(x / np.abs(x).max(), punch)
    for _ in range(3):
        x = x * db(level - loud(x))
        x = limit(x, ceil)
    # A knock can be all peak and no loudness: then its very top is rounded off, a little at a time, as tape would.
    for k in (1.3, 1.8, 2.4, 3.):
        if loud(x) > level - .7:
            break
        x = drive(x / np.abs(x).max(), k)
        for _ in range(2):
            x = limit(x * db(level - loud(x)), ceil)
    return x
