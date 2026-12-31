"""Players, and a hall for them to play in.

Bowed, blown and sung parts are played by FluidSynth from the FluidR3 soundfont (MIT, see assets/hoard/sounds/NOTICE.txt), one stream to a player, every note
on its own channel so that it can swell, be a hair out of tune and early or late by itself. Lute, harp, dulcimer, drums, bells and anvils are made here. Then
everybody is put somewhere in one room.

Written music:  "A4 | D5:2 C5 | A4:2 F4 | E4:3 |"     a note and how many units it lasts, 1 if not said; r is a rest; + stacks; bars are checked.
    after a note:  ' short   > leaned on   ~ with a turn on it   ^ from a step above   , breath after
"""
import json, os, re, struct, subprocess, tempfile, zlib
import numpy as np
from synth import *
import soundfile

SF = '/usr/share/sounds/sf2/FluidR3_GM.sf2'
NAMES = dict(C=0, D=2, E=4, F=5, G=7, A=9, B=11)


def pitch(s):
    m = re.match(r'^([A-G])([#b]?)(-?\d)$', s)
    if not m:
        raise ValueError('not a note: ' + s)
    return NAMES[m[1]] + {'#': 1, 'b': -1, '': 0}[m[2]] + 12 * (int(m[3]) + 1)


def hz(p):
    return 440 * 2 ** ((p - 69) / 12)


class Note:
    __slots__ = 'at', 'long', 'p', 'how', 'vel'

    def __init__(self, at, long, p, how='', vel=1.):
        self.at, self.long, self.p, self.how, self.vel = at, long, p, how, vel


def seq(text, unit=1., at=0., bar=None, up=0, name=''):
    """Text into notes. unit: beats in one unit. bar: beats in a bar, checked at every | (the first may be a pick-up, which then starts before `at`)."""
    out, x, start, first, k = [], 0., 0., True, 0
    shift = 0.
    for i, w in enumerate(text.split()):
        if w == '|':
            got = x - start
            if bar and abs(got / bar - round(got / bar)) > 1e-6:
                if first and got < bar:
                    shift = -x
                else:
                    raise ValueError('%s: bar %d has %.3g beats, not %.3g, before: %s' % (name, k, got, bar, ' '.join(text.split()[max(0, i - 6):i])))
            if got > 1e-6:
                first = False
                k += 1
            start = x
            continue
        m = re.match(r"^([A-Gr][^:'>~^,]*)(?::([\d.]+))?(?::([\d.]+))?(['>~^,]*)$", re.sub(r"^([^:]*?)(['>~^,]+)(:.*)$", r'\1\3\2', w))
        if not m:
            raise ValueError('%s: cannot read %s' % (name, w))
        d = float(m[2] or 1) * unit
        if m[1] != 'r':
            for q in m[1].split('+'):
                out.append(Note(x, d, pitch(q) + up, m[4]))
        x += d
    for o in out:
        o.at += at + shift
    seq.end = at + shift + x
    return out


CHORDS = {'': (0, 4, 7), 'm': (0, 3, 7), '5': (0, 7), 'sus': (0, 5, 7), 'sus2': (0, 2, 7), '7': (0, 4, 7, 10), 'm7': (0, 3, 7, 10), 'maj7': (0, 4, 7, 11), 'x': (4, 7, 11), 'add9': (0, 2, 4, 7), 'madd9': (0, 2, 3, 7), 'dim': (0, 3, 6), 'm6': (0, 3, 7, 9), '6': (0, 4, 7, 9)}


def chords(text):
    """'Dm F Am:2 C/E' -> [(bars, root class, classes, bass class)]"""
    out = []
    for w in text.replace('|', ' ').split():
        m = re.match(r'^([A-G][#b]?)([a-z0-9]*)(?:/([A-G][#b]?))?(?::([\d.]+))?$', w)
        r = pitch(m[1] + '4') % 12
        out.append((float(m[4] or 1), r, [(r + i) % 12 for i in CHORDS[m[2]]], pitch(m[3] + '4') % 12 if m[3] else r))
    return out


def near(pc, about):
    """The pitch of this class nearest to `about`."""
    return about + (pc - about + 6) % 12 - 6


def pads(cs, bar, voices=(50, 57, 62, 65), at=0., long=1.):
    """Held chords, each voice going to the nearest note it can, no two on the same one: what four people would do without being told."""
    out, now, x = [], list(voices), at
    for bars, root, pcs, bass in cs:
        new, taken = [], set()
        for i, v in enumerate(now):
            c = sorted((abs(o + 12 * k - v) + (0 if (o % 12) not in taken else 5) + abs(o + 12 * k - voices[i]) * .35 + (4 if o + 12 * k in new else 0), o + 12 * k) for o in pcs for k in range(2, 8))
            p = c[0][1]
            taken.add(p % 12)
            new.append(p)
        now = new
        for v in now:
            out.append(Note(x, bars * bar * long, v))
        x += bars * bar
    # one breath for notes that stay where they were
    out.sort(key=lambda o: (o.p, o.at))
    m = []
    for o in out:
        if m and m[-1].p == o.p and abs(m[-1].at + m[-1].long - o.at) < 1e-6 and m[-1].long < bar * 1.9 and long == 1:
            m[-1].long += o.long
        else:
            m.append(o)
    return sorted(m, key=lambda o: o.at)


def picked(cs, bar, pattern, unit=.5, low=45, at=0., vel=(1., .72)):
    """A plucked figure over chords. pattern: digits are steps up the chord from its bass, . is nothing, B the bass an octave down. '0 2 4 3 2 1'"""
    out, x = [], at
    pat = pattern.split()
    for bars, root, pcs, bass in cs:
        b = low + (bass - low) % 12
        tones = [b] + sorted(p for p in (b + (c - b) % 12 + 12 * o for c in pcs for o in range(3)) if p > b)
        i, t0 = 0, x
        while t0 + i * unit < x + bars * bar - 1e-6:
            c = pat[i % len(pat)]
            if c != '.':
                p = b - 12 if c == 'B' else tones[min(int(c), len(tones) - 1)]
                out.append(Note(t0 + i * unit, unit * 3.2, p, '', vel[0] if c in 'B0' else vel[1]))
            i += 1
        x += bars * bar
    return out


def basses(cs, bar, rhythm='1', low=36, at=0., long=.95):
    """The bass alone. rhythm: lengths in beats, with a minus for silence: '2 1' or '1 -1 1'."""
    out, x = [], at
    rs = [float(q) for q in rhythm.split()]
    for bars, root, pcs, bass in cs:
        p = low + (bass - low) % 12
        t0, i = x, 0
        while t0 < x + bars * bar - 1e-6:
            d = rs[i % len(rs)]
            if d > 0:
                out.append(Note(t0, min(d, x + bars * bar - t0) * long, p, '', 1 if i % len(rs) == 0 else .8))
            t0 += abs(d)
            i += 1
        x += bars * bar
    return out


def move(notes, by=0., up=0, vel=1., long=1.):
    return [Note(o.at + by, o.long * long, o.p + up, o.how, o.vel * vel) for o in notes]


# ---------------------------------------------------------------- strings that are plucked

_PLUCKED = {}


def string(kind, p, hard, take=0):
    """One string let go. A loop of the string's length, filled with the shape a finger leaves in it and dulled a little every time round."""
    key = (kind, p, round(hard, 1), take)
    if key in _PLUCKED:
        return _PLUCKED[key]
    hard = round(hard, 1)
    r = np.random.default_rng(zlib.crc32(repr(key).encode()))
    #        seconds to die at A4, how much duller each turn, where it is plucked, how bright the finger is, strings, body
    long, dull, where, bright, pair, body = dict(lute=(2.2, .28, .17, 3000, 2, 'lute'), harp=(4.2, .16, .35, 2100, 1, 'harp'), dulcimer=(3.4, .1, .12, 6500, 2, 'box'), low=(4.5, .3, .22, 1300, 1, 'lute'))[kind]
    f0 = hz(p)
    sec = min(5.5, long * (440 / f0) ** .45 * 1.15)
    y = np.zeros(n(sec))
    for k in range(pair):
        f = f0 * 2 ** ((r.normal(0, 1.2) + (0, 3.2)[k]) / 1200)
        N = SR / f - 1.0
        i = int(N)
        fr = N - i
        g = 10 ** (-3 / (long * (440 / f0) ** .45 * f))
        b = dull * (.7 + .3 * min(1, 440 / f0))
        lp = np.array([b / 2, 1 - b, b / 2])
        loop = np.convolve(lp, [1 - fr, fr]) * g
        a = np.zeros(i + 4)
        a[0] = 1
        a[i:i + 4] -= loop
        m = int(SR / f)
        e = r.standard_normal(m) * .5 + np.interp(np.arange(m), [0, m * where, m], [0, 1.6, 0])
        e = np.concatenate([e - e.mean(), np.zeros(int(m * where) + 1)])
        e = e - np.concatenate([np.zeros(int(m * where)), e])[:len(e)]
        e = low(np.concatenate([e, np.zeros(400)]), min(15000, bright * (.45 + hard) * (f0 / 300) ** .35), 1)
        x = np.zeros(n(sec))
        x[k * int(r.uniform(20, 160)):][:len(e)] += e[:len(x) - k * 160]
        y += signal.lfilter([1.], a, x)
    y /= np.abs(y).max()
    res = dict(lute=((112, 7, 2), (218, 5, 2.5), (410, 3, 3), (3200, -4, 1)), harp=((95, 3, 1.5), (190, 4, 1.8), (420, 2, 2)), box=((240, 4, 2), (520, 4, 2), (1100, 3, 2)))[body]
    for f, g, q in res:
        y = bell(y, f, g, q)
    nail = band(white(r, .012), 1500, 6000, 1) * decay(.012, .008)
    y[:len(nail)] += nail * (.05 + .16 * hard) * (1 if kind != 'harp' else .4)
    y = fade(high(y, 45), 0, .12)
    _PLUCKED[key] = y / np.abs(y).max()
    return _PLUCKED[key]


# ---------------------------------------------------------------- things that are struck

_KIT = {}


def struck(name, take):
    if (name, take) in _KIT:
        return _KIT[name, take]
    r = np.random.default_rng(zlib.crc32(('%s%d' % (name, take)).encode()))
    j = r.uniform(.985, 1.015)
    kn = lambda ms, f, g=1.: band(white(r, ms / 250), f * .5, min(17000, f * 3), 1) * decay(ms / 250, ms / 420, .0002) * g
    skin = lambda f, long, s, hit=.0012: ring(s, np.array([1, 1.59, 2.14, 2.3, 2.65, 2.92, 3.5]) * f * j, np.array([1, .55, .42, .36, .3, .24, .16]) * long, [1, .7, .5, .4, .35, .25, .2], r, hit)
    if name == 'dum':  # frame drum, the flat of the thumb
        y = mix((skin(82, .5, .7), 0), (thump(130, 80, .2, .015, 1.6), -5), (kn(2, 700), -4))
    elif name == 'tak':  # its edge
        y = mix((skin(190, .13, .25, .0004), 0), (kn(1.2, 2400), 2))
    elif name == 'brush':
        y = band(white(r, .12), 1200, 7000, 1) * env((0, 0), (.02, 1), (.12, 0)) ** 1.5
    elif name == 'big':  # a drum as wide as a man is tall
        y = mix((skin(46, 1.5, 2.2, .003), 2), (thump(110, 44, .7, .03, 2.2), 0), (kn(4, 500), 2), (kn(2, 1500), -5))
    elif name == 'tom':
        y = mix((skin(74, .8, 1.2, .002), 2), (thump(150, 72, .35, .02, 2.), -1), (kn(3, 800), 1))
    elif name == 'log':  # a hollow log
        f = 210 * j
        y = mix((ring(.4, np.array([1, 1.48, 2.7, 4.1]) * f, [.22, .16, .07, .04], [1, .7, .4, .2], r, .0009), 0), (kn(1.6, 1500), -6))
    elif name == 'stick':
        y = mix((ring(.12, np.array([1, 2.6, 4.7]) * 830 * j, [.05, .03, .015], [1, .6, .3], r, .0003), 0), (kn(.8, 3500), -4))
    elif name == 'anvil':
        y = mix((ring(1.6, np.array([1, 2.41, 3.02, 4.57, 5.93, 8.2]) * 880 * r.uniform(.998, 1.002), [1.2, .9, .6, .45, .3, .15], [.7, 1, .5, .6, .4, .3], r, .0002, .0012), 0), (kn(1.4, 4200), 3), (thump(260, 120, .07), -4))
    elif name == 'hammer':  # the big one, on something the size of a house
        y = mix((ring(2.6, plate(97, 24, np.random.default_rng(5)), 2.2 / (1 + plate(97, 24, np.random.default_rng(5)) / 400) + .05, 1 / (1 + plate(97, 24, np.random.default_rng(5)) / 900), r, .0006, .0015), 0), (thump(140, 45, .5, .03, 2.6), 3), (kn(3.5, 1400), 9))
    elif name == 'toll':  # a church bell: hum, prime, tierce, quint, nominal
        y = ring(6.5, np.array([.5, 1, 1.19, 1.5, 2, 2.66, 3.01, 4.1]) * 146.8, [6, 4.6, 3.6, 2.6, 2.2, 1.3, .9, .5], [.7, 1, .8, .4, .8, .4, .35, .2], r, .0012, .0012)
    elif name == 'cym':  # a big thin plate, swelling
        s = 2.2
        y = band(white(r, s), 2500, 14000, 1) * env((0, 0), (1.35, 1), (s, 0)) ** 2.5
    elif name == 'crash':
        y = band(white(r, 2.6), 900, 14000, 1) * decay(2.6, 2.3, .002)
        y = mix((y, 0), (ring(2.6, 10 ** r.uniform(2.7, 3.9, 60), r.uniform(.5, 2.2, 60), r.uniform(.1, 1, 60), r, .0003), -4))
    elif name == 'shake':
        y = band(white(r, .07), 4500, 13000, 1) * env((0, 0), (.025, 1), (.07, 0)) ** 1.6
    else:
        raise KeyError(name)
    _KIT[name, take] = y / np.abs(y).max()
    return _KIT[name, take]


# ---------------------------------------------------------------- players from the soundfont

#   program, how late it speaks (s), how it holds a note: (at the start, at its fullest, where that is, at the end), dullness Hz, soften around 2.5 kHz
SOUND = dict(
    viol=(42, 0.12, (.6, 1, .45, .62), 6500, -3), viola=(41, 0.06, (.6, 1, .45, .6), 7000, -3), fiddle=(110, 0.055, (.8, 1, .25, .6), 7500, -4), violin=(40, 0.11, (.6, 1, .45, .6), 7500, -4), bassviol=(43, .06, (.65, 1, .4, .6), 4000, 0),
    strings=(48, 0.06, (.55, 1, .5, .6), 9500, -2), slow=(49, 0.13, (.5, 1, .5, .55), 5500, -2), trem=(44, 0.06, (.6, 1, .6, .6), 7000, 0), pizz=(45, .0, None, 7000, 0), whistle=(78, .03, (.7, 1, .4, .6), 7000, -3), recorder=(74, .03, (.7, 1, .4, .6), 6500, -2),
    flute=(73, .04, (.6, 1, .45, .6), 7000, -2), reed=(69, 0.17, (.6, 1, .45, .6), 6500, -3), oboe=(68, 0.08, (.65, 1, .4, .6), 6500, -3), clarinet=(71, .04, (.6, 1, .45, .6), 6000, -2), bassoon=(70, .03, (.7, 1, .4, .6), 5000, 0),
    horn=(60, .065, (.6, 1, .4, .6), 7000, -1), trombone=(57, .03, (.7, 1, .4, .65), 7500, -1), trumpet=(56, .03, (.7, 1, .4, .65), 9500, -2), brass=(61, 0.05, (.7, 1, .3, .7), 6000, -2), tuba=(58, .03, (.75, 1, .4, .65), 3000, 0),
    aah=(52, 0.1, (.5, 1, .5, .55), 8500, -2), ooh=(53, .06, (.55, 1, .5, .55), 5000, -1), organ=(19, .01, (.95, 1, .5, .95), 6000, -2), box=(20, .02, (.8, 1, .4, .8), 4500, -2), squeeze=(21, .02, (.65, 1, .4, .65), 5500, -4),
    timpani=(47, .0, None, 5000, 0), glock=(9, 0., None, 9000, 0), celesta=(8, 0., None, 8000, 0))


# program: how many samples of its beginning may be left out, and the fade in its place
LAZY = {42: (8100, 5500), 40: (8000, 5500), 110: (6800, 5000), 41: (3000, 5000), 48: (4500, 5500), 69: (8100, 5500), 52: (5000, 5500), 44: (3500, 5000), 61: (2200, 4500), 73: (1800, 4500), 60: (2400, 4500), 68: (2400, 4500), 43: (1600, 5000),
        57: (1200, 4000), 49: (2500, -3500)}


# program: (cents, Hz) of what the hand or the breath adds to a long note, for those that were recorded standing still
LIVES = {53: (17, 5.1), 41: (13, 5.5), 69: (9, 5.), 68: (9, 5.2), 73: (9, 5.), 78: (6, 5.2), 74: (6, 4.8), 56: (9, 5.4), 60: (4, 4.6), 71: (3, 4.7), 42: (0, 5), 40: (0, 5), 110: (0, 5)}


def _tuned():
    try:
        with open(os.path.join(os.path.dirname(os.path.abspath(__file__)), 'tuned.json')) as f:
            return {SOUND[w][0]: {int(p): c for p, c in d.items()} for w, d in json.load(f).items()}
    except IOError:
        return {}


TUNED = _tuned()


def _var(v):
    b = [v & 127]
    while v > 127:
        v >>= 7
        b.append(v & 127 | 128)
    return bytes(reversed(b))


def soundfont(program, notes, sec, shape, r, late, plain=False):
    """notes: (start s, end s, pitch, velocity 1..127). Gives (n, 2)."""
    ev = []
    busy = [0.] * 16
    for c in range(16):
        if c != 9:
            ev.append((0, 0, bytes([0xC0 | c, program])))
            ev.append((0, 0, bytes([0xB0 | c, 91, 0])))
            ev.append((0, 0, bytes([0xB0 | c, 93, 0])))
    before = None
    for a, b, p, v in sorted(notes):
        a = max(.01, a - late * np.interp(b - a, [.2, .7], [.4, 1]))
        c = min((c for c in range(16) if c != 9), key=lambda c: busy[c])
        busy[c] = b + .6
        # They were recorded taking their time to speak, up to a third of a second, which is a slow movement and never a jig: the shorter the note, the further
        # into the stroke we come in (generator 0, in samples), with a fade of a fortieth of a second instead of the edge (generator 34, in timecents).
        skip, fade_ = LAZY.get(program, (0, 0))
        for gen, v_ in ((0, int(skip * np.interp(b - a, [.2, .5, 1.2], [1, .75, .4]))), (34, fade_ / 2)):
            q = 8192 + int(v_)
            ev += [(a - .004, 0, bytes([0xB0 | c, 99, 120])), (a - .004, 0, bytes([0xB0 | c, 98, gen])), (a - .004, 0, bytes([0xB0 | c, 38, q & 127])), (a - .004, 0, bytes([0xB0 | c, 6, q >> 7]))]
        tuned = (0, 0) if plain else TUNED.get(program, {}).get(p, (0, 0))
        ev.append((a - .004, 0, bytes([0xB0 | c, 7, int(np.clip(90 * 10 ** (-np.clip(tuned[1], -5, 7) * .75 / 40), 20, 127))])))
        k = int(8192 + (r.normal(0, 3.5) - tuned[0]) / 200 * 8192)  # cents out, of two semitones
        ev.append((a, 1, bytes([0xE0 | c, k & 127, k >> 7])))
        if program in LIVES and not plain:
            # A finger slides the last little way from the note before; a breath starts under the note. The vibrato is not there at first: it comes when the note has settled, and is never twice the same.
            deep, rate = LIVES[program]
            d = b - a
            slur = before and abs(before[1] - a) < .09 and 0 < abs(before[0] - p) <= 5
            bend = np.sign(before[0] - p) * r.uniform(26, 44) if slur else -r.uniform(4, 12)
            deep, rate, comes = deep * r.uniform(.75, 1.2), rate * r.uniform(.94, 1.07), r.uniform(.22, .38)
            w = r.uniform(0, 6)
            for q in np.arange(0, d if d > .45 and deep else min(d, .12), .012):
                e = np.interp(q, [comes, comes + .55, max(comes + .56, d - .15), max(comes + .57, d)], [0, 1, 1, .4])
                cents = bend * np.exp(-q / .028) + deep * e * np.sin(2 * np.pi * rate * (q - comes + .024 * (np.cos(w) - np.cos(q * 2.1 + w))))
                j = int(np.clip(k + cents / 200 * 8192, 0, 16383))
                ev.append((a + q, 1, bytes([0xE0 | c, j & 127, j >> 7])))
            before = (p, b)
        if shape:
            s0, s1, w, s2 = shape
            d = b - a
            u = np.arange(0, 1.001, max(.02, .035 / max(d, .05)))
            pts = np.interp(u, [0, min(w, .55 / max(d, .1)), max(w, 1 - .4 / max(d, .4)), 1], [s0 if d > .3 else (s0 + s1) / 2, s1, (s1 * 2 + s2) / 3, s2])
            for q, e in zip(u, pts):
                ev.append((a + q * d, 1, bytes([0xB0 | c, 11, int(e * 127)])))
        ev.append((a, 2, bytes([0x90 | c, p, int(np.clip(v, 1, 127))])))
        ev.append((b, 0, bytes([0x80 | c, p, 40])))
    ev.sort(key=lambda e: (round(e[0] * 1000), e[1]))
    out, now = b'', 0
    for t_, _, m in ev:
        k = int(round(t_ * 1000))
        out += _var(k - now) + m
        now = k
    out = b'\x00\xff\x51\x03' + (500000).to_bytes(3, 'big') + out + _var(max(0, int(sec * 1000) - now)) + b'\xff\x2f\x00'
    with tempfile.TemporaryDirectory(dir=os.environ.get('TMPDIR')) as d:
        with open(d + '/a.mid', 'wb') as f:
            f.write(b'MThd' + struct.pack('>IHHH', 6, 0, 1, 500) + b'MTrk' + struct.pack('>I', len(out)) + out)
        subprocess.run(['fluidsynth', '-ni', '-q', '-g', '.6', '-R', '0', '-C', '0', '-r', str(SR), '-o', 'synth.polyphony=512', '-O', 'float', '-T', 'wav', '-F', d + '/a.wav', SF, d + '/a.mid'], check=True, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
        x, _ = soundfile.read(d + '/a.wav')
    return fit(x, sec)


# ---------------------------------------------------------------- a piece

class Piece:
    def __init__(self, name, bpm, bar, bars, loop=False, tail=4., level=-20., room_=None, seed=1, hold=0.):
        """bpm: a number, or [(bar, bpm), ...] with straight lines between. hold: seconds of quiet kept at the end."""
        self.name, self.bar, self.bars, self.loop, self.tail, self.level = name, bar, bars, loop, tail, level
        self.r = np.random.default_rng(zlib.crc32(name.encode()) + seed)
        q = [(0, bpm), (bars, bpm)] if np.isscalar(bpm) else bpm
        g = np.arange(-bar, bars * bar + bar * 4, 1 / 32)
        v = np.interp(g / bar, *zip(*q))
        s = np.concatenate([[0], np.cumsum(60 / v[:-1] / 32)])
        self.lead = 0 if loop else s[np.searchsorted(g, 0)]  # room for a pick-up
        s = s - s[np.searchsorted(g, 0)]
        self.time = lambda b: np.interp(b, g, s) + self.lead * self._pick
        self._pick = 0
        self.parts = []
        self.room = dict(sec=3.1, bright=4800, dark=240, early=.028, seed=77)
        self.room.update(room_ or {})

    def pick(self):
        """The piece begins with notes before its first bar."""
        self._pick = 1
        return self

    def part(self, who, notes, gain=0., pan=0., far=.4, vel=80, dyn=None, loose=1., wide=.35, eq=(), late=0., long=1.):
        """far: 0 at our elbow, 1 at the back of the hall. dyn: [(bar, share), ...]. loose: how human."""
        self.parts.append((who, notes, gain, pan, far, vel, dyn, loose, wide, eq, late, long))
        return self

    def drums(self, what, pattern, gain=0., pan=0., far=.4, unit=.5, bars=None, at=0, dyn=None, loose=1.):
        """pattern: one letter a unit: capitals are hard. what: {'D': 'dum', 't': 'tak'}"""
        pat = pattern.replace(' ', '').replace('|', '')
        until = self.bars if bars is None else at + bars
        ns = []
        i = 0
        while at * self.bar + i * unit < until * self.bar - 1e-6:
            c = pat[i % len(pat)]
            if c != '.':
                k = what.get(c) or what.get(c.upper()) or what.get(c.lower())
                ns.append(Note(at * self.bar + i * unit, unit, 0, k, 1. if c.isupper() or c.isdigit() else .55))
            i += 1
        self.parts.append(('kit', ns, gain, pan, far, 100, dyn, loose * .7, .2, (), 0., 1.))
        return self

    def play(self, part):
        who, notes, gain, pan_, far, vel, dyn, loose, wide, eq, late, long = part
        r = np.random.default_rng(zlib.crc32(('%s %s %d' % (self.name, who, len(notes))).encode()))
        if not notes:
            return None
        end = float(self.time(self.bars * self.bar)) + self.tail
        beats = np.array([o.at for o in notes])
        order = np.argsort(beats, kind='stable')
        notes = [notes[i] for i in order]
        ps = np.array([o.p for o in notes], float)
        mean, wide_ = ps.mean(), ps.std() + 3
        # Nobody keeps time: each player wanders a little about the beat and comes back to it.
        drift, ev, last = 0., [], None
        for o in notes:
            if last != o.at:
                drift = drift * .8 + r.normal(0, .0045 * loose)
                last = o.at
            b = o.at
            on = abs(o.at % self.bar) < .01
            t0 = float(self.time(b)) + drift * (.5 if on else 1) + r.normal(0, .003 * loose) + late
            d = float(self.time(o.at + o.long * long)) - float(self.time(o.at))
            v = vel * o.vel * (1.06 if on else .97) * (1 + .05 * (o.p - mean) / wide_) * (1 + r.normal(0, .035 * loose))
            if dyn:
                v *= np.interp(o.at / self.bar, *zip(*dyn))
            if "'" in o.how:
                d *= .42
            if ',' in o.how:
                d = max(d * .6, d - .18)
            if '>' in o.how:
                v *= 1.18
            ev.append([t0, d, int(round(o.p)), v, o.how])
        if who == 'kit':
            y = np.zeros((n(end), 1))
            c = {}
            for t0, d, p, v, name in ev:
                c[name] = c.get(name, -1) + 1
                x = struck(name, c[name] % 4) * (v / 100) ** 1.6
                i = max(0, n(t0) if t0 > 0 else 0)
                x = x[:len(y) - i]
                y[i:i + len(x), 0] += low(x, 2500 + 14000 * min(1, v / 100), 1) if v < 90 else x
            y = y[:, 0]
        elif who in ('lute', 'harp', 'dulcimer', 'low'):
            y = np.zeros(n(end))
            c = 0
            grouped = {}
            for e in ev:
                grouped.setdefault(round(e[0], 2), []).append(e)
            for t0, d, p, v, how in ev:
                g = [e[2] for e in grouped.get(round(t0, 2), [])]
                k = sorted(g).index(p) if p in g else 0
                t1 = max(0, t0 + k * (.014 if who == 'lute' else .02) * loose)  # a hand rolls a chord
                c += 1
                x = string(who, p, float(np.clip(v / 127, .1, 1)), c % 2) * (v / 100) ** 1.5
                if "'" in how:
                    x = fade(fit(x, min(len(x) / SR, d + .08)), 0, .07)
                elif who == 'lute' and d < 3:
                    x = fade(fit(x, min(len(x) / SR, d + .5)), 0, .4)
                if '~' in how or '^' in how:
                    q = string(who, p + 2, .4, 0)[:n(.07)] * (v / 100) ** 1.5 * .7
                    j = max(0, n(t1) - n(.065))
                    y[j:j + len(q)] += fade(q, 0, .02)
                i = n(t1) if t1 > 0 else 0
                x = x[:len(y) - i]
                y[i:i + len(x)] += x
        else:
            prog, speaks, shape, dull, soft = SOUND[who]
            q = []
            for t0, d, p, v, how in ev:
                v = float(np.clip(v, 8, 124))
                if '^' in how:
                    q.append((t0 - .07, t0 + .015, p + (2 if p % 12 not in (4, 9, 11, 2) else 1), v * .75))
                if '~' in how and d > .3:  # a turn: up and back before it settles
                    g = .075
                    q += [(t0, t0 + g, p, v * .9), (t0 + g, t0 + 2 * g, p + (1 if p % 12 in (4, 9, 11) else 2), v * .8)]
                    t0, d = t0 + 2 * g, d - 2 * g
                q.append((t0, t0 + max(.06, d + (.03 if shape and "'" not in how else 0)), p, v))
            y = soundfont(prog, q, end, shape, r, speaks)
            m = y.mean(1)
            y = m[:, None] * (1 - wide) + y * wide if wide else m
            y = low(y, dull, 1)
            y = bell(y, 2600, soft, .8)
        for f, g, q in eq:
            y = shelf(y, -f, g, False) if f < 0 else bell(y, f, g, q)
        y = low(y, 14000 - 8500 * far, 1)
        y = high(y, 38, 1)
        if y.ndim == 1:
            y = pan(y, pan_)
        else:
            a = (np.clip(pan_, -1, 1) + 1) * np.pi / 4
            y = y * np.sqrt(2) * np.array([np.cos(a), np.sin(a)])
        return y, gain, far

    def mixdown(self, solo=None):
        end = float(self.time(self.bars * self.bar))
        N = n(end + self.tail)
        dry, wet = np.zeros((N, 2)), np.zeros((N, 2))
        weigh = {}
        for q in self.parts:
            if solo and q[0] not in solo:
                continue
            got = self.play(q)
            if got is None:
                continue
            y, g, far = got
            y = fit(y, N / SR)
            # A player's gain is said against the others and not against how loud somebody once recorded a trombone:
            # everybody is first brought to one loudness, and how hard they were asked to play is given back to them.
            l = lufs(y)
            g += 14 * np.log10(q[5] / 80) + (4 if q[0] == "trem" else 0) - 24 - l
            weigh.setdefault(q[0], []).append(round(l + g, 1))
            y = y * db(g)
            dry += y * (1 - .55 * far)
            wet += y * (.18 + .72 * far)
        ir = room(**self.room)
        w = np.stack([signal.fftconvolve(high(wet[:, i], 140, 1), ir[:, i])[:N] for i in (0, 1)], 1)
        x = dry + w * .85
        # Everybody through the same old machine: a little round at the top, a little less in the mud.
        x = bell(x, 320, -1.5, .8)
        x = shelf(x, 3000, 3.5)
        x = high(x, 32, 2)
        x = x / (np.percentile(np.abs(x), 99.9) + 1e-9) * .7
        x = np.tanh(x * 1.1) / 1.1
        if self.loop:
            # What still rings at the end rings on over the beginning, so there is no end.
            m = n(end)
            y = x[:m].copy()
            t_ = x[m:]
            y[:len(t_)] += t_[:m]
            x = y
        else:
            x = fade(x, 0, min(2.5, self.tail * .6))
            i = int(np.argmax(np.abs(x).max(1) > .004)) - n(.02)  # the moment it is for will not wait for an empty bar
            x = fade(x[max(0, i):], .01, 0)
        for _ in range(2):
            x = limit(x * db(self.level - lufs(x)), -1.5)
        self.weigh = weigh
        return x
