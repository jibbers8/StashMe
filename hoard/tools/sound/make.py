"""Makes every sound into assets/hoard/sounds and writes sounds.json.

    python3 make.py [-j n] [-w folder] [name ...]     a name can end in * ; none means all; -w also leaves wavs there
"""
import fnmatch, json, os, shutil, subprocess, sys, tempfile
os.environ.setdefault('OPENBLAS_NUM_THREADS', '1')
from concurrent.futures import ProcessPoolExecutor
import numpy as np
import soundfile
import synth
from book import SOUNDS

HERE = os.path.dirname(os.path.abspath(__file__))
for m in ('blows', 'folk', 'wyrms', 'magic', 'ground', 'menus', 'air', 'arms', 'wonders', 'siege', 'chains', 'duels', 'feast'):
    if os.path.exists(os.path.join(HERE, m + '.py')):
        __import__(m)

ASSETS = os.path.normpath(os.path.join(HERE, '../../src/main/resources/assets/hoard'))
OUT = os.path.join(ASSETS, 'sounds')


def slim(x, q, to, rate=32000):
    """Music and air have nothing in them over 15 kHz and are most of the weight: they go at 32 kHz or less. Turned over in one piece, as if it went round for ever,
    so that what looped still loops."""
    from scipy import signal
    m = int(round(len(x) * rate / synth.SR))
    y = signal.resample(x, m)
    ogg(y, to, q, rate)


def ogg(x, to, q, rate=synth.SR):
    os.makedirs(os.path.dirname(to), exist_ok=True)
    with tempfile.NamedTemporaryFile(suffix='.wav', dir=os.environ.get('TMPDIR')) as f:
        soundfile.write(f.name, np.clip(x, -1, 1), rate, subtype='FLOAT', format='WAV')
        subprocess.run(['ffmpeg', '-y', '-loglevel', 'error', '-i', f.name, '-map_metadata', '-1', '-fflags', '+bitexact', '-flags:a', '+bitexact', '-c:a', 'libvorbis', '-q:a', str(q), '-f', 'ogg', f.name + '.new'], check=True)
        # All at once, never half: the game's decoder goes round for ever, and the game with it, on a file that has lost its end.
        shutil.move(f.name + '.new', to)


def files(s):
    """(name in sounds.json, file, two ears) for each thing a sound is written as."""
    p = s.name.replace('.', '/')
    if s.ears != 'near':
        yield s.name, p, s.ears == 'two'
    if s.ears in ('near', 'both'):
        yield 'near.' + s.name, 'near/' + p, True


def one(job):
    name, i, wavs = job
    s = SOUNDS[name]
    x = s.take(i)
    lines = []
    for as_, p, two in files(s):
        y = x
        if two and x.ndim == 1:
            y = np.stack([x, x], 1)
        if not two and x.ndim == 2:
            y = x.mean(1)
        if s.loop:
            y = y * synth.db(s.level - synth.lufs(y))
            y = np.clip(y, -.98, .98)
        else:
            y = synth.finish(y, s.level, s.ceil)
        take = '_%d' % (i + 1) if s.takes > 1 else ''
        to = os.path.join(OUT, p + take + '.ogg')
        if s.stream or s.loop and s.name.startswith('aside.'):  # beds of a dozen seconds and nothing bright in them
            slim(y, .3, to)
        else:
            ogg(y, to, 1.5)
        if wavs:
            os.makedirs(wavs, exist_ok=True)
            soundfile.write(os.path.join(wavs, as_ + take + '.wav'), y, synth.SR)
        lines.append((as_, i, len(y) / synth.SR, 20 * np.log10(np.abs(y).max() + 1e-9), synth.loud(y), os.path.getsize(to)))
    return lines


# What has no sound of its own and is lent somebody else's.
LENT = {'hit.cloth': 'hit.flesh', 'hit.cloth.heavy': 'hit.flesh.heavy', 'human.step': 'step.grass'}


def listing():
    j = {}
    for s in SOUNDS.values():
        for as_, p, two in files(s):
            each = ['hoard:' + p + ('_%d' % (i + 1) if s.takes > 1 else '') for i in range(s.takes)]
            each = [e for e in each if os.path.exists(os.path.join(OUT, e[6:] + '.ogg'))]
            if each:
                j[as_] = {'category': s.kind, 'sounds': [{'name': e, 'stream': True} if s.stream else e for e in each]}
    m = os.path.join(OUT, 'music')
    if os.path.isdir(m):
        for f in sorted(os.listdir(m)):
            if f.endswith('.ogg'):
                j['music.' + f[:-4]] = {'category': 'music', 'sounds': [{'name': 'hoard:music/' + f[:-4], 'stream': True}]}
    for a, b in LENT.items():
        j[a] = dict(j[b], category=SOUNDS[b].kind if a.startswith('hit') else 'hostile')
    with open(os.path.join(ASSETS, 'sounds.json'), 'w') as f:
        f.write('{\n' + ',\n'.join('  %s: %s' % (json.dumps(k), json.dumps(v)) for k, v in sorted(j.items())) + '\n}\n')
    return j


if __name__ == '__main__':
    a, n_, wavs = sys.argv[1:], 2, None
    if '-j' in a:
        i = a.index('-j'); n_ = int(a[i + 1]); del a[i:i + 2]
    if '-w' in a:
        i = a.index('-w'); wavs = a[i + 1]; del a[i:i + 2]
    jobs = [(s.name, i, wavs) for s in SOUNDS.values() if not a or any(fnmatch.fnmatch(s.name, p) for p in a) for i in range(s.takes)]
    with ProcessPoolExecutor(n_) as pool:
        for lines in pool.map(one, jobs, chunksize=2):
            for as_, i, sec, peak, loud, size in lines:
                print('%-28s %d  %.2fs  peak %5.1f  loud %5.1f  %3dk' % (as_, i + 1, sec, peak, loud, size // 1024))
    print(len(listing()), 'names')
