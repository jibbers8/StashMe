"""Listens to every note of every player we use and writes down how far out it is and how much louder or softer than its fellows (tuned.json: player, note: cents, dB). The soundfont's solo strings and its choir have
single notes as much as forty cents flat, and one of those held against the others is most of what people mean when they say a thing sounds like a computer.

    python3 tuning.py
"""
import json, os, types
from score import *

RANGE = dict(viol=(36, 66), viola=(48, 74), fiddle=(57, 88), violin=(57, 92), bassviol=(26, 52), strings=(52, 90), slow=(36, 78), trem=(55, 90), pizz=(34, 62), whistle=(70, 92), recorder=(60, 88), reed=(54, 78), clarinet=(52, 82), bassoon=(36, 64),
             horn=(38, 74), trombone=(36, 64), trumpet=(56, 84), tuba=(24, 48), aah=(44, 84), ooh=(46, 82), timpani=(36, 50), celesta=(72, 96), oboe=(60, 84), flute=(60, 90), squeeze=(48, 80), organ=(33, 76), box=(33, 60))


def heard(who):
    lo, hi = RANGE[who]
    ps = list(range(lo, hi + 1))
    x = soundfont(SOUND[who][0], [(k * 1.5 + .3, k * 1.5 + 1.5, p, 84) for k, p in enumerate(ps)], len(ps) * 1.5 + 1, None, types.SimpleNamespace(normal=lambda *a: 0.), 0, plain=True).mean(1)
    out, level = {}, []
    for k, p in enumerate(ps):
        s = x[n(k * 1.5 + .65):n(k * 1.5 + 1.45)] if who not in ('timpani', 'pizz', 'celesta') else x[n(k * 1.5 + .33):n(k * 1.5 + 1.1)]
        m = 1 << 18
        F, f, h = np.abs(np.fft.rfft(s * np.hanning(len(s)), m)) ** 2, np.fft.rfftfreq(m, 1 / SR), hz(p)
        c, g = [], []
        for j in range(1, 9):
            i = (f > h * j * 2 ** (-60 / 1200)) & (f < h * j * 2 ** (60 / 1200))
            if j * h < 9000:
                e = F[i]
                e = np.where(e > e.max() * .1, e, 0)
                c.append(float((1200 * np.log2(f[i] / h / j) * e).sum() / e.sum()))
                g.append(float(e.sum()) ** .5)
        out[p] = round(float(np.average(c, weights=g)), 1)
        level.append(round(float(loud(s)), 1))
    return out, level


if __name__ == '__main__':
    j = {}
    for who in RANGE:
        j[who], l = heard(who)
        v = list(j[who].values())
        m = np.median(l)
        j[who] = {p: (c, round(a - m, 1)) for (p, c), a in zip(j[who].items(), l)}
        print('%-9s out by %4.1f at most %4.1f   levels %s' % (who, np.mean(np.abs(v)), np.max(np.abs(v)), ' '.join('%.0f' % (a - np.median(l)) for a in l)), flush=True)
    with open(os.path.join(os.path.dirname(os.path.abspath(__file__)), 'tuned.json'), 'w') as f:
        json.dump(j, f)
