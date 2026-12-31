"""Looks at sounds, since they are made where nobody can hear them.

    python3 measure.py table a.wav ...            attack, crest, brightness, decay, share of weight below 150 Hz, and `small`: what is lost, in dB, on a laptop's speaker, which has nothing under 250 Hz
    python3 measure.py look out.png a.wav ...     spectrogram and envelope of each, stacked
"""
import sys
import numpy as np
import soundfile
from PIL import Image, ImageDraw
from synth import SR, high, loud, lufs, n


def read(f):
    x, _ = soundfile.read(f)
    return x


def facts(x):
    m = x.mean(1) if x.ndim == 2 else x
    e = np.sqrt(np.convolve(m ** 2, np.ones(88) / 88, 'same')) + 1e-9
    top = int(np.argmax(e))
    a = np.nonzero(e[:top + 1] < e[top] * .1)[0]
    attack = (top - (a[-1] if len(a) else 0)) / SR * 1000
    after = np.nonzero(e[top:] < e[top] * .1)[0]
    fall = (after[0] if len(after) else len(e) - top) / SR * 1000
    p = np.abs(np.fft.rfft(m, max(len(m), 8192))) ** 2
    f = np.fft.rfftfreq(max(len(m), 8192), 1 / SR)
    first = m[max(0, top - 400):top + 2200]
    pf = np.abs(np.fft.rfft(first, 4096)) ** 2
    ff = np.fft.rfftfreq(4096, 1 / SR)
    return dict(sec=len(m) / SR, peak=20 * np.log10(np.abs(x).max() + 1e-9), loud=loud(x), crest=20 * np.log10(np.abs(m).max() / np.sqrt((m[max(0, top - 2000):top + 4000] ** 2).mean())), attack=attack, fall20=fall,
                centroid=(p * f).sum() / p.sum(), bright=(pf * ff).sum() / pf.sum(), sub=100 * p[f < 150].sum() / p.sum(), mid=100 * p[(f > 300) & (f < 5000)].sum() / p.sum(), air=100 * p[f > 5000].sum() / p.sum(), small=loud(high(x, 250, 4)) - loud(x))


def picture(x, w=460, h=150):
    m = x.mean(1) if x.ndim == 2 else x
    N = 1024
    hop = max(32, len(m) // w)
    m = np.concatenate([np.zeros(N // 2), m, np.zeros(N)])
    fr = np.stack([m[i:i + N] * np.hanning(N) for i in range(0, len(m) - N, hop)][:w], 1)
    s = 20 * np.log10(np.abs(np.fft.rfft(fr, 4096, axis=0)) + 1e-7)
    f = np.geomspace(35, 18000, h)
    rows = s[(f / SR * 4096).astype(int)][::-1]
    v = np.clip((rows - rows.max() + 75) / 75, 0, 1)
    im = np.stack([np.clip(v * 2.4 - .2, 0, 1), np.clip(v * 2 - .8, 0, 1), np.clip(np.sin(v * np.pi) * .7 + np.clip(v * 5 - 4, 0, 1), 0, 1)], 2)
    out = np.zeros((h, w, 3))
    out[:, :im.shape[1]] = im
    return (out * 255).astype('uint8')


if __name__ == '__main__':
    if sys.argv[1] == 'table':
        print('%-26s %5s %5s %6s %5s %6s %6s %6s %6s %4s %4s %4s %6s' % ('', 'sec', 'peak', 'loud', 'crest', 'rise', 'fall20', 'centr', 'first', 'sub', 'mid', 'air', 'small'))
        for f in sys.argv[2:]:
            d = facts(read(f))
            print('%-26s %5.2f %5.1f %6.1f %5.1f %6.1f %6.0f %6.0f %6.0f %4.0f %4.0f %4.0f %6.1f' % (f.split('/')[-1][:-4], d['sec'], d['peak'], d['loud'], d['crest'], d['attack'], d['fall20'], d['centroid'], d['bright'], d['sub'], d['mid'], d['air'], d['small']))
    else:
        fs = sys.argv[3:]
        c = 3
        W, H = 470, 215
        im = Image.new('RGB', (c * W, -(-len(fs) // c) * H), (16, 16, 20))
        d = ImageDraw.Draw(im)
        for i, f in enumerate(fs):
            x = read(f)
            X, Y = i % c * W, i // c * H
            im.paste(Image.fromarray(picture(x)), (X, Y + 14))
            d.text((X + 2, Y + 1), '%s  %.2fs' % (f.split('/')[-1][:-4], len(x) / SR), fill=(255, 255, 255))
            m = np.abs(x.mean(1) if x.ndim == 2 else x)
            k = max(1, len(m) // 460)
            for j in range(min(460, len(m) // k)):
                v = m[j * k:j * k + k].max()
                d.line((X + j, Y + 190 - v * 22, X + j, Y + 190 + v * 22), fill=(120, 200, 140))
            for hz in (100, 1000, 10000):
                y = Y + 14 + 150 * (1 - np.log(hz / 35) / np.log(18000 / 35))
                d.line((X, y, X + 6, y), fill=(255, 255, 255))
        im.save(sys.argv[2])
