"""The music of an evening that does not end.

One tune: up a fourth, then down, down, down, and stopped one step short.   A | D . C | A . F | E . .
It wants the D below and never gets it: not in the vale, not in the inn, not when a dragon dies. No tune in the game comes to rest on D until `dawn`.

    python3 pieces.py [-c] [-s part,part] [name ...]      -c only checks the notes; -s plays only those parts; -e writes the oggs again from $WAVS
"""
import os, sys
os.environ.setdefault('OPENBLAS_NUM_THREADS', '1')
import numpy as np
from score import *

THEME = 'A4 | D5:2 C5 | A4:2 F4 | E4:3 | E4:2 A4 | D5:2 E5 | F5:2 E5 | C5:3 | C5:2 A4 | D5:2 C5 | A4:2 F4 | G4:2 A4 | C5:3 | Bb4:2 A4 | G4:2 F4 | E4:3 | E4:3 |'
UNDER = 'Dm F Am Am/G Bb F/A C C/E Dm Dm/F C Am Gm Bb Asus Am'
HORN = 'D4:3 | C4:3 | A3:3 | C4:3 | D4:3 | C4:3 | E4:2 G4 | E4:3 | F4:3 | D4:3 | E4:2 D4 | C4:3 | D4:3 | D4:3 | D4:3 | C4:3 |'
PIECES = {}


def piece(f):
    PIECES[f.__name__.rstrip('_').replace('_', '.')] = f
    return f


@piece
def title():
    """Harp, one viol, and the whole country at sunset. Loops."""
    p = Piece('title', 78, 3, 60, loop=True, level=-20)
    intro = 'Dm Am/C Bb Asus Dm Am/C Bb Am '
    mid = 'Bb C Dm F/A Bb C Am Dm Gm F/A Bb Asus '
    end = 'Dm Am/C Bb F/A Gm Dm/F Asus Am'
    cs = chords(intro + UNDER + ' ' + mid + UNDER + ' ' + end)
    p.part('harp', picked(cs, 3, '0 2 3 4 3 2', .5, 45), -1, -.25, .35, 62, [(0, .8), (8, .85), (24, 1), (36, 1.1), (52, 1.05), (60, .8)])
    p.part('viol', seq(THEME, at=24, bar=3), 3, .12, .25, 74, [(8, .85), (14, 1), (24, .85)])
    p.part('bassviol', basses(cs, 3, '3', 36), -4, .3, .5, 62, [(0, 0), (7, 0), (8, .7), (24, 1), (52, 1), (60, .6)])
    p.part('slow', pads(cs, 3, (50, 57, 62, 65)), -7, 0, .75, 58, [(0, .0), (7.9, .0), (8, .55), (24, .9), (36, 1.05), (52, 1), (56, .7), (60, .5)], wide=.8)
    p.part('strings', seq('D5:2 F5 | E5:2 C5 | D5:3 | C5:2 A4 | D5:2 F5 | G5:2 E5 | E5:2 C5 | D5:3 | Bb4:2 D5 | C5:2 F5 | D5:2 Bb4 | A4:3 |', at=72, bar=3), -1, -.2, .5, 70, [(24, .7), (30, 1.1), (36, .8)], wide=.7)
    p.part('strings', seq(THEME, at=108, bar=3), 0, -.2, .5, 78, [(36, .9), (42, 1.12), (52, .85)], wide=.7)
    p.part('whistle', seq(THEME, at=108, bar=3, up=12), -9, .35, .55, 60)
    p.part('horn', seq(HORN, at=108, bar=3), -4, .4, .7, 66, [(36, .8), (42, 1.1), (52, .8)])
    p.part('ooh', pads(cs, 3, (57, 62, 65, 69)), -9, 0, .9, 62, [(0, 0), (23.9, 0), (24, .6), (36, 1), (44, 1.1), (54, .6), (60, 0)], wide=.8)
    p.part('viola', seq('r:3 | r:2 A4 | D4:3 | C4:3 | Bb3:3 | A3:3 | A3:3 | E4:3 |', at=156, bar=3), -2, .1, .3, 62)
    p.drums({'D': 'big'}, 'D.....' + '......' * 3, -13, 0, .9, bars=16, at=36)
    return p


@piece
def vale():
    """Walking weather. A whistle, a lute, somebody's old viola; it knows the tune and is in no hurry about it."""
    A = 'A4 | D5:1.5 E5:.5 D5 C5 | A4:1.5 G4:.5 F4 A4 | G4 E4 E4:2 | r A4 C5 D5 | F5:1.5 E5:.5 D5 C5 | D5:1.5 C5:.5 A4:2 | G4 A4:.5 G4:.5 F4 D4 | E4:3 A4 |'
    A2 = 'r | D5:1.5 E5:.5 D5 C5 | A4~ G4 F4 A4 | G4 E4 E4:2 | r A4 C5 D5 | F5:1.5 E5:.5 D5 C5 | D5:1.5 C5:.5 A4:2 | G4 A4:.5 G4:.5 F4 D4 | E4:4 |'
    B = 'C5 | F5:2 E5 D5 | C5:2 A4 C5 | Bb4:1.5 C5:.5 D5 Bb4 | C5:3 C5 | F5:2 E5 D5 | C5:1.5 D5:.5 C5 A4 | G4:1.5 A4:.5 Bb4 G4 | A4:3 A4 |'
    LOW = 'F4 | F4:2 A4:2 | F4:2 C4:2 | E4:2 C4:2 | r:2 E4:2 | D4:2 F4:2 | F4:2 C4:2 | D4:2 Bb3:2 | A3:3 r |'
    a, b = 'Dm F C Am Bb F Gm Asus ', 'F F/A Bb C F F/A Gm Am '
    p = Piece('vale', [(0, 98), (52, 98), (57, 80)], 4, 57, level=-20.5)
    cs = chords('Dm Am/C ' + a + a + b + a + 'Bb F/A Gm Am ' + b + a + 'Dm Am/C Asus')
    p.part('lute', picked(cs, 4, '0 2 3 2 4 2 3 2', .5, 45), 1, -.35, .2, 66, [(0, .8), (2, 1), (18, 1.05), (34, .85), (38, 1.05), (54, .9), (57, .6)])
    p.part('whistle', seq(A, at=8, bar=4), 1, .25, .4, 70)
    p.part('whistle', seq(A2, at=136 - 32, bar=4), 1, .25, .4, 72)
    p.part('whistle', seq(A2, at=184, bar=4), 1, .25, .4, 72)
    p.part('viola', seq(A, at=40, bar=4, up=-12), 0, -.1, .3, 70)
    p.part('fiddle', seq(B, at=72, bar=4), -4, .1, .35, 66)
    p.part('fiddle', seq(B, at=152, bar=4), -4, .1, .35, 72)
    p.part('recorder', seq(LOW, at=40, bar=4, up=12), -9, .4, .5, 58)
    p.part('recorder', seq(LOW, at=184, bar=4, up=12), -8, .4, .5, 62)
    p.part('low', basses(cs, 4, '2 2', 38), -3, .15, .3, 62, [(0, 0), (9.9, 0), (10, .8), (18, 1), (54, 1), (57, .6)])
    p.part('slow', pads(cs, 4, (53, 57, 60, 65)), -11, 0, .8, 55, [(0, 0), (17.9, 0), (18, .7), (26, .8), (34, .5), (38, .9), (46, 1), (57, .4)], wide=.8)
    p.drums({'D': 'dum', 'T': 'tak'}, 'D..t.t.. D..t.tt.', -12, .1, .4, bars=36, at=18)
    p.part('viola', seq('D4:4 | C4:4 | r:4 |', at=136, bar=4), -4, -.1, .4, 60)
    p.part('viol', seq('r:4 | r:2 A3:2 | E3:4 |', at=216, bar=4), -2, .1, .3, 62)
    return p


@piece
def town():
    """The Second Candle, late, as always: a jig that somebody made out of the tune by standing on it. Loops."""
    A = 'A4 | D5:2 E5 D5 C5 A4 | F4:2 A4 G4 F4 E4 | E4 F4 G4 A4 G4 E4 | C5 D5 C5 A4:2 A4 | D5:2 E5 F5 E5 D5 | E5 D5 C5 A4 G4 F4 | G4 A4 Bb4 A4 G4 F4 | E4:3 E4:2 A4 |'
    A2 = A[:-len('E4:3 E4:2 A4 |')] + 'E4:3 E4:2 C5 |'
    B = 'F5:2 F5 F5 E5 D5 | C5 D5 C5 A4:2 C5 | Bb4 C5 D5 G5 F5 D5 | E5:3 C5:2 E5 | F5 G5 F5 E5 D5 C5 | D5 C5 A4 F4:2 A4 | G4 Bb4 D5 C5 Bb4 G4 | A4:3 A4:2 %s |'
    a, b = 'Dm F C Am Bb F Gm Am ', 'F F/A Bb C F F/A Gm Am '
    slow = 'Dm F Am Am/G Bb F/A C C/E '
    p = Piece('town', 330, 6, 88, loop=True, tail=3, level=-19, room_=dict(sec=1.1, bright=4200, early=.012, seed=5))
    cs = chords((a + a + b + b) * 2 + slow + a + b)
    at = lambda k: k * 48
    lead = [(A, 0, 'fiddle'), (A2, 1, 'fiddle'), (B % 'C5', 2, 'fiddle'), (B % 'A4', 3, 'fiddle'), (A, 4, 'fiddle'), (A2, 5, 'fiddle'), (B % 'C5', 6, 'fiddle'), (B % 'r', 7, 'fiddle'), (A2, 9, 'fiddle'), (B % 'A4', 10, 'fiddle')]
    for t_, k, who in lead:
        p.part(who, seq(t_, at=at(k), bar=6), 0, -.15, .15, 84 if k != 9 else 90)
    for t_, k in ((A2, 1), (B % 'A4', 3), (A, 4), (A2, 5), (B % 'C5', 6), (B % 'r', 7), (A2, 9), (B % 'A4', 10)):
        if k in (3, 5, 7, 10):
            p.part('whistle', seq(t_, at=at(k), bar=6, up=12), -6, .35, .3, 66)
    p.part('viola', seq('A4:2 | D5:4 C5:2 | A4:4 F4:2 | E4:6 | E4:4 A4:2 | D5:4 E5:2 | F5:4 E5:2 | C5:6 | C5:4 r:2 |', at=at(8), bar=6), 1, .1, .25, 78)
    p.part('dulcimer', picked(cs, 6, '. . 3 . . 3', 1, 50, vel=(1, 1)), -3, .4, .3, 62)
    p.part('dulcimer', picked(cs, 6, '. . 2 . . 4', 1, 50, vel=(1, 1)), -5, .4, .3, 60)
    p.part('lute', picked(cs, 6, '0 . 2 0 3 2', 1, 45), -3, -.45, .25, 70)
    p.part('pizz', basses(cs, 6, '3 3', 38, long=.5), 0, .15, .25, 84)
    p.part('squeeze', pads(cs, 6, (57, 60, 65, 69), long=.96), -9, .25, .3, 60, [(0, 0), (15.9, 0), (16, .9), (32, .6), (48, .9), (64, .5), (72, 1), (88, .9)])
    p.drums({'D': 'dum', 'T': 'tak'}, 'D.tD.t D.tDtt', -7, 0, .25, unit=1, bars=64)
    p.drums({'D': 'dum', 'T': 'tak'}, 'D.tD.t D.tDtt', -5, 0, .25, unit=1, bars=16, at=72)
    p.drums({'D': 'dum'}, 'D.....', -9, 0, .3, unit=1, bars=8, at=64)
    p.drums({'S': 'stick'}, '...S..', -16, -.3, .35, unit=1, bars=16, at=48)
    return p


@piece
def wood():
    """The Rustwood: everything comes down, slowly, for eleven years. Halfway, small feet."""
    a = 'Am Fx Em Em/D F Am/C C/E Esus '
    g = 'Am:2 Em:2 Am:2 F E5 '
    p = Piece('wood', [(0, 68), (12, 68), (13, 76), (20, 76), (21, 66), (33, 66), (36, 54)], 4, 36, level=-21)
    cs = chords('Am F Am Fx ' + a + g + a + 'F Am/C F Esus Am C/G Fx Esus')
    leaf = chords('Am F Am F ' + a), chords(a + 'F Am/C F Esus Am C/G F Esus')
    p.part('harp', picked(leaf[0], 4, '6 5 4 3 5 4 3 2', .5, 45, vel=(.8, .8)), -1, -.3, .35, 64)
    p.part('harp', picked(leaf[1], 4, '6 5 4 3 5 4 3 2', .5, 45, at=80, vel=(.8, .8)), -1, -.3, .35, 64, [(20, 1), (28, 1), (36, .55)])
    M = 'E4 | A4:3 G4 | E4:3 C4 | B3:4 | r:3 E4 | A4:2 B4:2 | C5:3 B4 | G4:4 | r:4 |'
    p.part('reed', seq(M, at=16, bar=4), 1, .15, .35, 72)
    p.part('viola', seq(M, at=80, bar=4), 1, .1, .3, 72)
    p.part('clarinet', seq('r:4 | r:2 A4:2 | G4:4 | G4:2 F#4:2 | F4:4 | E4:4 | E4:3 D4 | B3:4 |', at=80, bar=4), -5, .4, .45, 60)
    p.part('reed', seq('A4:2 C5 A4 | E4:4 | A4:2 G4 F4 | E4:4 | r:4 | r:3 E4 | A4:2 G4 E4 | B3:4 |', at=112, bar=4), -1, .15, .4, 64)
    p.part('slow', pads(cs, 4, (52, 57, 60, 64)), -8, 0, .8, 56, [(0, .5), (4, .8), (12, .55), (13, .4), (19, .4), (20, .8), (28, 1), (36, .4)], wide=.8)
    p.part('bassviol', basses(cs, 4, '4', 36), -5, .3, .5, 58, [(0, 0), (3.9, 0), (4, .9), (12, .6), (12.1, 0), (19.9, 0), (20, 1), (36, .6)])
    # goblins, behind something
    p.part('pizz', seq("A2 r C3 r | r B2 r A2 | G2 r B2 r | r E3 r:2 | A2 r C3 r | r D#3 r E3 | F3 r C3 r | r E3 r:2 |", at=48, bar=4), -2, -.35, .4, 72)
    p.part('bassoon', seq("r:4 | r:2.5 E3:.5' F3:.5' E3:.5' | r:4 | r:2 B3:.5' A3:.5' G3:.5' F#3:.5' | r:4 | r:2 D#4:.5' E4:.5' C4' | r:4 | r:4 |", at=48, bar=4), -2, .35, .4, 74)
    p.part('clarinet', seq("r:4 | r:4 | r:3 G4:.25' F#4:.25' G4:.5' | r:4 | r:4 | r:4 | r A4:.5' G#4:.5' A4' r | r:4 |", at=48, bar=4), -4, .5, .5, 70)
    p.drums({'S': 'stick', 'L': 'log'}, 'l.....s. ..s...ls', -17, -.2, .45, bars=8, at=12)
    p.part('harp', seq('E6:.5 D6:.5 C6:.5 A5:.5 r:2 | r:4 | r:2 C6:.5 B5:.5 G5:.5 E5:.5 | r:4 |', at=0, bar=4), -12, .5, .7, 50)
    return p


@piece
def marsh():
    """The Sallows. Low D, held by something that does not breathe; a woman singing on the far side of the water; the lowest pipe of a drowned organ, that nobody is playing."""
    p = Piece('marsh', 54, 4, 27, tail=7, level=-22, room_=dict(sec=5.2, bright=3400, dark=220, early=.05, seed=17))
    D = lambda a, b, s: [Note(a * 4, (b - a) * 4, pitch(x)) for x in s.split()]
    p.part('box', D(0, 27, 'D2 A2'), -9, 0, .5, 50, [(0, 1)])
    p.part('bassviol', seq('D2:8 | D2:8 | D2:8 | Eb2:8 | D2:8 | Bb1:8 | D2:8 | Eb2:4 D2:4 | D2:8 | Bb1:4 A1:4 | D2:8 | Eb2:4 D2:4 | D2:12 |'), -2, .25, .5, 56)
    p.part('trem', seq('r:32 | A4+Bb4:8 | r:8 | F4+A4:8 | r:8 | D4+Eb4:8 | r:8 | A4+Bb4:8 | r:20 |'), -16, -.5, .9, 44, wide=.8)
    V = ('r:4 | r:3 A4 | D5:3 C5 | A4:3 F4 | E4:4 | r:4 | r:2 A4 Bb4 | A4:4 | r:3 A4 | D5:2 Eb5:2 | D5:3 C5 | A4:4 | r:4 | r:2 F4 G4 | A4:3 F4 | E4:4 | r:4 | r:3 A4 | Bb4:2 A4 G4 | F4:3 D4 | E4:4 | r:4 | r:3 E4 | F4:2 E4:2 | E4:4 | r:8 |')
    p.part('ooh', seq(V), 3, .3, .75, 66, [(0, 1), (9, 1.12), (18, .9), (27, .7)])
    p.part('viola', seq('r:16 | r:4 | A3:4 | Bb3:4 | A3:4 | r:12 | A3:4 | G3:4 | F3:4 | A3:4 | r:4 | r:4 | D3:4 | D3:4 | A3:8 | r:16 |'), -6, -.3, .6, 52)
    for b, g in ((1, 1), (8, .8), (12, .6), (17, .9), (24, .7)):
        p.part('kit', [Note(b * 4, 4, 0, 'pipe', g)], -6, -.55, .95, 80)
    p.part('harp', seq('r:14 E6:.5 F6:.5 A5 | r:24 | r:2 D6:.5 C6:.5 A5:.5 E5:.5 | r:28 | r:3 Bb5:.5 A5:.5 | r:28 |'), -13, .6, .85, 44)
    p.part('low', seq('D2:4 | r:28 | Eb2:4 | r:12 | Bb1:4 | r:12 | D2:4 | r:28 | Eb2:4 | D2:4 |'), -5, 0, .5, 56)
    return p


@piece
def mountain():
    """The Cold Hearths. One horn, and a mountain answering a bar later. It is a big tune up here and there is nobody to sing it to."""
    M = 'r:3 A3 | D4:3 C4 | A3:3 F3 | E3:4 | r:3 A3 | D4:2 E4:2 | F4:3 E4 | C4:4 | r:3 A3 | D4:3 C4 | A3:3 F3 | G3:3 A3 | C4:4 | Bb3:3 A3 | G3:2 F3:2 | E3:4 | r:4 |'
    p = Piece('mountain', [(0, 66), (18, 66), (24, 70), (28, 64), (32, 54)], 4, 32, tail=6, level=-21, room_=dict(sec=4.6, bright=4200, dark=200, early=.06, seed=33))
    cs = chords('D5 D5 Dm Dm/F Am Am/G Bb F/A C C/E Dm F C Am Gm Bb Asus | Bb F/A Gm Dm Bb C Dm Dm | Dm Dm Dm/F Asus Am D5 D5')
    p.part('horn', seq(M, at=4, bar=4), 4, .2, .55, 74, [(1, .85), (9, 1), (18, .85)])
    p.part('horn', move(seq(M, at=4, bar=4), 2.02, 0, .42), -8, -.65, 1., 60)
    p.part('slow', pads(cs, 4, (38, 45, 50, 57)), -4, 0, .7, 54, [(0, .55), (8, .75), (17, .9), (22, 1.2), (26, .8), (32, .5)], wide=.8)
    p.part('trem', seq('A5+E6:12 | r:4 | A5+D6:8 | r:8 | A5+E6:8 | r:4 | G5+D6:8 | r:12 |', at=0), -19, -.3, .9, 42, [(0, .8), (16, 1)], wide=.9)
    p.part('strings', seq('D5:3 F5 | E5:3 C5 | D5:2 Bb4 G4 | A4:4 | D5:3 F5 | G5:2 E5 C5 | A4:4 | r:4 |', at=68, bar=4), 1, -.2, .55, 76, [(17, .8), (22, 1.2), (25, .8)], wide=.7)
    p.part('ooh', pads(chords('Bb F/A Gm Dm Bb C Dm Dm'), 4, (57, 62, 65, 70), at=68), -7, 0, .9, 64, [(17, .6), (22, 1.1), (25, .4)], wide=.8)
    p.drums({'B': 'big', 'b': 'big'}, 'B' + '.' * 15, -10, 0, .95, bars=17, at=1)
    p.drums({'B': 'big'}, 'B.....B.', -9, 0, .9, bars=6, at=17, dyn=[(17, .7), (22, 1.1)])
    p.part('whistle', seq('r:3 A4 | D5:3 C5 | A4:3 F4 | E4:8 | r:8 |', at=100), -4, .3, .7, 56)
    p.part('timpani', seq('D2:12 | r:4 | D2:4 |', at=0), -8, .2, .9, 46)
    return p


@piece
def coast():
    """The Westering. Six in a bar and long in the leg: a squeezebox on a sea wall, a fiddle that has been away."""
    T = 'A4:2 | D5:4 C5:2 | A4:4 F4:2 | E4:6 | E4:4 A4:2 | D5:4 E5:2 | F5:4 E5:2 | C5:6 | C5:4 A4:2 | D5:4 C5:2 | A4:4 F4:2 | G4:4 A4:2 | C5:6 | Bb4:4 A4:2 | G4:4 F4:2 | E4:6 | E4:6 |'
    B = 'F4:3 A4:3 | C5:4 D5:2 | C5:3 A4:3 | G4:6 | Bb4:3 D5:3 | F5:4 E5:2 | D5:3 C5:3 | A4:6 | F4:3 A4:3 | C5:4 F5:2 | E5:3 C5:3 | D5:6 | Bb4:4 D5:2 | C5:4 A4:2 | G4:3 F4:3 | E4:6 |'
    u = UNDER + ' '
    b = 'F F/A F C Bb Bb Gm Am F F/A C Dm Gm F/A Bb Asus '
    p = Piece('coast', [(0, 168), (50, 168), (54, 130)], 6, 54, level=-20.5)
    cs = chords('Dm Am/C ' + u + b + u + 'Dm Am/C Bb Asus')
    roll = [(0, .8), (1, 1), (2, .85), (3, 1)]
    p.part('harp', picked(cs, 6, '0 2 3 4 3 2', 1, 45), -1, -.35, .35, 62, [(0, .8), (18, 1), (34, 1.05), (50, .9), (54, .6)])
    p.part('squeeze', seq(T, at=12, bar=6), -4, .2, .3, 66, [(2, .85), (8, 1.05), (18, .8)])
    p.part('fiddle', seq(B, at=108, bar=6), -2, -.05, .3, 72, [(18, .85), (28, 1.1), (34, .9)])
    p.part('fiddle', seq(T, at=204, bar=6), -2, -.05, .3, 78, [(34, .9), (40, 1.1), (50, .8)])
    p.part('squeeze', pads(chords(b + u), 6, (57, 60, 65, 69), at=108, long=.97), -11, .25, .35, 56)
    p.part('viola', seq(HORN.replace(':3', ':6').replace(':2', ':4').replace('G4 |', 'G4:2 |').replace('D4 |', 'D4:2 |'), at=204, bar=6), -5, .4, .4, 62)
    p.part('bassviol', basses(cs, 6, '6', 36), -4, .1, .4, 60, [(0, .5), (18, 1), (54, .6)])
    p.part('slow', pads(cs, 6, (53, 57, 62, 65)), -10, 0, .8, 54, [(0, 0), (1.9, 0), (2, .4), (18, .8), (34, 1), (54, .4)], wide=.9)
    p.drums({'B': 'big'}, 'B.....' + '......', -16, 0, .8, unit=1, bars=32, at=18)
    p.drums({'K': 'shake'}, '..k..k', -24, .5, .4, unit=1, bars=16, at=34)
    p.part('squeeze', seq('r:6 | r:4 A4:2 | D5:4 C5:2 | A4:6 |', at=300, bar=6), -6, .2, .4, 56)
    return p


FIGHT = 'Dm:8 Dm F Am:2 Bb F C:2 Dm:4 Gm:2 Bb:2 F:2 C:2 Bb:2 C:2 Dm:2 Am:2 Bb:2 Am:2 '


@piece
def fight():
    """Something is after us. Low strings gnawing at the first five notes, skins under them. Quick, dry, not grand: grand is the other layer. Loops with fight.high."""
    p = Piece('fight', 152, 4, 40, loop=True, tail=3, level=-18.5, room_=dict(sec=1.6, bright=4200, dark=260, early=.018, seed=12))
    cs = chords(FIGHT)
    gnaw = {2: "D3' D3' F3' D3' E3' D3' C3' D3'", 10: "Bb2' Bb2' D3' Bb2' F3' Bb2' D3' C3'", 0: "C3' C3' E3' C3' G3' C3' E3' D3'", 9: "A2' A2' C3' A2' E3' A2' C3' B2'", 7: "G2' G2' Bb2' G2' D3' G2' Bb2' A2'", 5: "F2' F2' A2' F2' C3' F2' A2' G2'"}
    gn, x = [], 0
    for bars, root, pcs, bass in cs:
        for b in range(int(bars)):
            for o in seq(gnaw[root], .5, at=(x + b) * 4):
                if round(o.at * 2) % 8 in (0, 3, 6):
                    o.how += '>'
                gn.append(o)
        x += int(bars)
    p.part('viol', gn, 2, -.35, .2, 88, loose=.7)
    p.part('viola', move(gn, 0, 12, .8), -4, .3, .25, 78, [(0, 0), (3.9, 0), (4, .85), (8, .9), (15.9, 1), (16, 0), (19.9, 0), (20, 1), (40, 1)], loose=.7)
    p.part('bassviol', basses(cs, 4, '1.5 1.5 1', 36, long=.6), 0, .1, .3, 88)
    H = 'r:16 | r:12 | r:3 A3 | D4:3 C4 | A3:3 F3 | E3:4 | r:3 A3 | D4:2 E4:2 | F4:3 E4 | C4:3 A3 | E4:4 | r:16 | r:3 D4 | G4:2 F4:2 | D4:3 Bb3 | D4:4 | C4:3 A3 | C4:2 F4:2 | E4:4 | C4:4 | r:4 | D4:4 | E4:4 | E4:4 | r:12 |'
    p.part('horn', seq(H), -2, .35, .45, 86)
    p.part('trem', pads(cs, 4, (62, 65, 69, 74)), -13, 0, .55, 60, [(0, 0), (15.9, 0), (16, .7), (20, 1), (32, 1.2), (36, .8), (40, .3)], wide=.8)
    p.drums({'D': 'tom', 'T': 'tak'}, 'D.tD.tDt D.tDt.DD', -2, -.05, .3)
    p.drums({'B': 'big'}, 'B......B ........', -4, 0, .5)
    p.drums({'S': 'stick', 'L': 'log'}, 's.ss.ss. s.ssl.sl', -8, .4, .3)
    return p


@piece
def fight_high():
    """The same forty bars with everybody in them: choir, brass, plate. Runs beside `fight`, unheard, and takes over from it when it is going badly, or very well."""
    p = Piece('fight.high', 152, 4, 40, loop=True, tail=3, level=-17.5, room_=dict(sec=2., bright=4500, dark=240, early=.022, seed=12))
    p.parts = [w[:2] + (w[2] - (6 if w[0] in ('trem', 'horn') else 1),) + w[3:] for w in fight().parts]
    cs = chords(FIGHT)
    p.part('aah', pads(cs, 4, (57, 62, 65, 69)), -1, 0, .7, 84, [(0, .8), (8, 1), (16, .8), (24, 1), (32, 1.15), (40, .85)], wide=.8)
    st = []
    x = 0
    for bars, root, pcs, bass in cs:
        for b in range(int(bars)):
            for k, d in ((0, .5), (1.5, .5), (3, .75)) if (x + b) % 2 == 0 else ((0, .5), (1.5, 2.),):
                for v in (50, 57, 62):
                    q = min((near(c, v) for c in pcs), key=lambda q: abs(q - v))
                    st.append(Note((x + b) * 4 + k, d, q, '>' if k == 0 else ''))
        x += int(bars)
    p.part('trombone', st, -4, .3, .5, 92, wide=.5)
    p.part('trumpet', seq('r:28 | r:3 A4 | D5:3 C5 | A4:3 F4 | E4:4 | r:3 A4 | D5:2 E5:2 | F5:3 E5 | C5:4 | r:20 | D5:2 G5:2 | F5:2 D5:2 | Bb4:4 | C5:2 A4:2 | F4:2 A4:2 | G4:4 | C5:4 | D5:4 | F5:4 | E5:4 | G5:4 | A5:4 | F5:4 | E5:4 | E5:4 | D5:2 F5:2 | D5:4 | C5:4 | A4:4 |'), -6, -.3, .55, 84)
    p.part('tuba', basses(cs, 4, '4', 26), -4, .1, .5, 84)
    p.part('strings', seq('r:112 | ' + ' '.join('D5:.5 F5:.5 Bb5:.5 F5:.5' for _ in range(4)) + ' ' + ' '.join('E5:.5 G5:.5 C6:.5 G5:.5' for _ in range(4)) + ' | r:32 |'), -8, -.2, .5, 78, wide=.7)
    p.drums({'B': 'big'}, 'B..B..B. B..B.BBB', -2, 0, .5)
    p.drums({'A': 'anvil'}, '....A... ....A.a.', -15, .5, .55)
    p.drums({'C': 'crash'}, 'C' + '.' * 63, -13, -.3, .6)
    return p


@piece
def dragon_hawthorn():
    """Heavy six-eight in C: something with four feet and a tree on its head. Hunting horns, on whose side is not clear. Loops."""
    R = "C2:2 C2 Eb2:2 C2 | F2:2 Eb2 C2:3 | C2:2 C2 Eb2:2 C2 | G2:2 F2 Eb2:3 |"
    p = Piece('dragon.hawthorn', 192, 6, 56, loop=True, level=-17.5, room_=dict(sec=2.6, bright=4000, dark=200, early=.025, seed=21))
    cs = chords('Cm:8 | Cm Eb Gm Gm/F Ab Eb/G Bb Bb/D | Cm Eb Bb Gm Fm Ab Gsus G5 | Cm:8 | Ab Bb Cm Cm Ab Bb Gm Gm Fm Eb/G Ab Bb Gsus Gsus G5 G5 | Cm:8'.replace('|', ' '))
    rf = seq(R, bar=6)
    for who, g, up, b in (('tuba', 0, 0, range(14)), ('bassoon', -4, 12, range(14)), ('bassviol', 0, 0, range(14)), ('viol', -2, 12, (0, 1, 8, 9, 10, 11, 12, 13))):
        ns = [o for k in b if not (2 <= k < 6 or 8 <= k < 12) for o in move(rf, k * 24, up)]
        p.part(who, ns, g, .1 if who != 'viol' else -.3, .35, 92)
    low_ = chords('Cm Eb Gm Gm/F Ab Eb/G Bb Bb/D Cm Eb Bb Gm Fm Ab Gsus G5'), chords('Ab Bb Cm Cm Ab Bb Gm Gm Fm Eb/G Ab Bb Gsus Gsus G5 G5')
    for who, g in (('tuba', -1), ('bassviol', 0)):
        p.part(who, basses(low_[0], 6, '2 1 2 1', 24 if who == 'tuba' else 36, 48, .8), g, .1, .35, 88)
        p.part(who, basses(low_[1], 6, '3 3', 24 if who == 'tuba' else 36, 192, .8), g, .1, .35, 90)
    T = 'G3:2 | C4:4 Bb3:2 | G3:4 Eb3:2 | D3:6 | D3:4 G3:2 | C4:4 D4:2 | Eb4:4 D4:2 | Bb3:6 | Bb3:4 G3:2 | C4:4 Bb3:2 | G3:4 Eb3:2 | F3:4 G3:2 | Bb3:6 | Ab3:4 G3:2 | F3:4 Eb3:2 | D3:6 | D3:6 |'
    p.part('horn', seq(T, at=48, bar=6), 3, .3, .45, 94)
    p.part('trombone', seq(T, at=48, bar=6, up=-12), -3, -.2, .45, 84, [(8, 0), (15.9, 0), (16, .9), (24, 1)])
    p.part('horn', seq('r:6 | r:6 | r:3 G3+C4:2 G3+C4 | G3+C4:3 r:3 | r:6 | r:6 | r:3 G3+C4:2 G3+C4 | Bb3+Eb4:3 G3+C4:3 |', at=0, bar=6), -1, .4, .6, 90)
    p.part('horn', seq('r:3 G3+C4:2 G3+C4 | G3+C4:3 r:3 | r:3 G3+C4:2 G3+C4 | Bb3+Eb4:3 G3+C4:3 | r:3 G3+C4:2 G3+C4 | C4+G4:6 | C4+G4:3 Bb3+F4:3 | G3+D4:6 |', at=144, bar=6), 0, .4, .55, 94)
    # she rears
    p.part('strings', seq('C5 D5 Eb5 F5 G5 Ab5 | Bb5 Ab5 G5 F5 Eb5 D5 | Eb5:6 | r:6 | C5 D5 Eb5 F5 G5 Ab5 | Bb5 Ab5 G5 F5 D5 Bb4 | D5:6 | r:6 | F5:4 G5:2 | Eb5:4 F5:2 | Ab5:4 G5:2 | F5:4 D5:2 | G5:6 | F5:6 | D5:6 | G4:6 |', at=192, bar=6), 0, -.25, .45, 86, wide=.7)
    p.part('aah', pads(low_[1], 6, (55, 60, 63, 67), at=192), -3, 0, .75, 82, [(32, .6), (40, 1), (45, 1.15), (48, .8)], wide=.8)
    p.part('slow', pads(low_[0], 6, (55, 60, 63, 67), at=48), -8, 0, .7, 64, wide=.8)
    p.part('trem', seq('G4+Ab4:24 | C5+Db5:24 |', at=0), -16, -.4, .8, 52, wide=.8)
    p.drums({'B': 'big'}, 'B....B B..B..', 1, 0, .45, unit=1)
    p.drums({'L': 'log', 'D': 'tom'}, 'L.lL.l D.lLll', -8, -.35, .35, unit=1)
    p.drums({'C': 'crash'}, 'C' + '.' * 47, -14, .3, .6, unit=1)
    p.drums({'S': 'stick'}, '..s..s', -18, .45, .4, unit=1, bars=32, at=16)
    return p


@piece
def dragon_dirge():
    """A plainchant with pieces missing. The monks get as far as they got; each silence is a breath too long; underneath, a heart that is not theirs. Loops."""
    p = Piece('dragon.dirge', 66, 4, 34, loop=True, tail=6, level=-18.5, room_=dict(sec=5., bright=3600, dark=240, early=.05, seed=17))
    C1 = 'A3 C4 D4 C4 | A3:1.5 G3:.5 A3:2 | r:4 | A3 Bb3 A3 G3 | F3 G3 E3:2 | r:4 | r:4 |'
    C2 = 'D4 D4 Eb4 D4 | C4 A3 C4:2 | r:2 A3 C4 | A3 F3 E3:2 | r:4 | E3 F3 E3 Eb3 | E3:4 | r:4 | r:4 |'
    p.part('aah', seq(C1, at=8, bar=4), 3, .15, .6, 78, long=1.02)
    p.part('aah', move(seq(C1, at=8, bar=4), 0, -12, .9), 0, -.2, .6, 74)
    p.part('aah', seq(C2, at=36, bar=4), 3, .15, .6, 84)
    p.part('aah', move(seq(C2, at=36, bar=4), 0, -12, .9), 0, -.2, .6, 80)
    p.part('aah', move(seq(C2, at=36, bar=4), 0, -5, .8), -5, -.4, .7, 70)
    # then it is everybody, and she is among them
    T = 'r:3 A3 | D4:3 C4 | A3:3 F3 | E3:4 | r:3 A3 | D4:2 Eb4:2 | F4:3 Eb4 | D4:2 C4:2 | A3:3 A3 | D4:3 C4 | A3:3 F3 | E3:4 | r:4 | r:4 |'
    p.part('aah', seq(T, at=76, bar=4, up=12), 0, .1, .6, 92)
    p.part('aah', seq(T, at=76, bar=4), 1, -.15, .6, 90)
    p.part('trombone', seq(T, at=76, bar=4), -5, .3, .55, 76)
    low_ = 'D2:8 | D2:8 | D2:8 | Bb1:8 | D2:4 Eb2:4 | D2:8 | A1:8 | A1:8 | Eb2:4 | D2:4 | D2:4 | D2:4 | D2:4 | D2:4 | A1:4 | A1:4 | Bb1:4 | Eb2:4 | D2:4 | D2:4 | Bb1:4 | D2:4 | A1:4 | A1:4 | A1:4 | Eb2:4 |'
    p.part('organ', seq(low_), -5, 0, .7, 62)
    p.part('organ', seq('r:76 | D4+F4+A4:8 | A3+D4+F4:4 | A3+C4+E4:8 | Bb3+F4:4 | Bb3+Eb4+G4:4 | A3+D4+F4:8 | Bb3+D4+F4:4 | A3+D4+F4:4 | A3+C4+E4:8 | r:8 |'), -8, 0, .8, 64, wide=.8)
    p.part('bassviol', seq(low_), -1, .2, .5, 72)
    p.part('trem', seq('r:8 | A4+Bb4:12 | r:8 | D5+Eb5:12 | r:12 | E5+F5:12 | r:12 | A5+Bb5:16 | D5+Eb5:24 | r:16 | E5+F5:4 |'), -13, -.4, .85, 58, [(0, .7), (19, 1), (30, 1.2), (34, .8)], wide=.9)
    p.drums({'B': 'big'}, 'Bb...... ........', -4, 0, .7, bars=9)
    p.drums({'B': 'big'}, 'Bb....Bb ........', -3, 0, .65, bars=9, at=9)
    p.drums({'B': 'big'}, 'B..bB..b B..bB.bb', -1, 0, .55, bars=13, at=19, dyn=[(19, .85), (30, 1.1)])
    p.part('viol', [o for k in range(13) for o in seq("D3:.5' D3:.5' Eb3:.5' D3:.5' F3:.5' Eb3:.5' D3:.5' C3:.5'", at=76 + k * 4)], -2, -.3, .35, 78, [(19, .7), (30, 1.05)])
    for b, g in ((0, 1), (6, .8), (15, .9), (18, 1), (26, .8), (32, 1)):
        p.part('kit', [Note(b * 4, 4, 0, 'pipe', g)], -3, -.4, .85, 90)
    return p


@piece
def dragon_kiln():
    """Seven in a bar, three and two and two, because that is how the hammers fall. The tune beaten flat: D C A, F E. Loops."""
    p = Piece('dragon.kiln', 276, 7, 72, loop=True, level=-17.5, room_=dict(sec=2.8, bright=4400, dark=180, early=.035, seed=21))
    R = 'D3:3 C3:2 A2:2 | F2:3 E2:4 |'
    R2 = 'D3:3 F3:2 E3:2 | C3:3 A2:4 |'
    def lay(who, g, up, bars, pan_=0., v=92, txt=(R, R, R2, R)):
        ns = []
        for b in bars:
            ns += seq(txt[(b // 2) % 4], at=b * 7, bar=7, up=up)
        p.part(who, ns, g, pan_, .35, v)
    main = [b for b in range(0, 72, 2) if not (32 <= b < 48)]
    lay('trombone', 0, 0, main, .25)
    lay('tuba', 0, -12, main, 0)
    lay('bassviol', -1, 0, main, .1)
    lay('bassoon', -5, 0, main, -.2)
    lay('viol', -2, 12, [b for b in range(16, 72, 2) if not 32 <= b < 48], -.35, 84)
    p.drums({'H': 'hammer'}, 'H......' + '.......', -4, 0, .5, unit=1)
    p.drums({'A': 'anvil'}, 'A..a.a. A..a.aa', -10, .35, .4, unit=1, bars=32)
    p.drums({'A': 'anvil'}, 'A..a.a. A..a.aa', -9, .35, .4, unit=1, bars=24, at=48)
    p.drums({'A': 'anvil'}, 'A...... .......', -12, .35, .7, unit=1, bars=16, at=32)
    p.drums({'B': 'big', 'D': 'tom'}, 'B..D.D. B.dD.Dd', -3, 0, .4, unit=1, bars=32)
    p.drums({'B': 'big', 'D': 'tom'}, 'B..D.D. B.dDdDD', -2, 0, .4, unit=1, bars=24, at=48)
    # over it, from bar 16
    H = 'D4:5 C4:2 | A3:7 | D4:5 C4:2 | F4:3 E4:4 | D4:3 F4:2 G4:2 | A4:3 E4:4 | D4:5 C4:2 | F4:3 E4:4 | A3:3 D4:4 | C4:7 | D4:5 E4:2 | F4:3 E4:4 | A4:3 F4:2 E4:2 | E4:3 C4:4 | D4:5 C4:2 | A3:3 E4:4 |'
    p.part('horn', seq(H, at=16 * 7, bar=7), 1, .35, .5, 92)
    p.part('aah', seq(H, at=56 * 7, bar=7, up=12), 0, 0, .65, 90, wide=.7)
    p.part('aah', seq(H, at=56 * 7, bar=7), 0, 0, .65, 90, wide=.7)
    p.part('trumpet', seq(H, at=56 * 7, bar=7, up=12), -6, -.3, .55, 80)
    # the fire is low: he is heating
    q = chords('Dm Dm F Am Am/G Bb F/A C Dm:2 Bb:2 C:2 Asus:2')
    p.part('bassviol', basses(q, 7, '3 2 2', 36, 32 * 7, .5), -3, .1, .4, 80)
    p.part('trem', pads(q, 7, (57, 62, 65, 69), at=32 * 7), -5, 0, .6, 66, [(32, .5), (47, 1.35), (48, 1)], wide=.8)
    p.part('ooh', pads(q, 7, (50, 57, 62, 65), at=32 * 7), -7, 0, .8, 62, [(32, .5), (47, 1.3)], wide=.8)
    p.part('reed', seq('r:5 A4:2 | D5:5 C5:2 | A4:5 F4:2 | E4:7 | r:5 A4:2 | D5:5 E5:2 | F5:5 E5:2 | E5:7 | r:35 | r:21 |', at=32 * 7), -3, .2, .45, 72)
    p.drums({'B': 'big'}, 'B...... .......', -7, 0, .7, unit=1, bars=8, at=32)
    p.drums({'B': 'big'}, 'B..b.b. b..b.b.', -5, 0, .6, unit=1, bars=8, at=40, dyn=[(40, .7), (47, 1.2)])
    p.part('strings', [o for k in range(8) for o in seq('D5 E5 F5 E5 F5 G5 F5 | E5 D5 C5 D5 E5 D5 C5 |', at=(56 + k * 2) * 7)], -9, -.3, .5, 78, wide=.7)
    p.drums({'C': 'crash'}, 'C......' + '.......' * 7, -15, -.3, .6, unit=1)
    return p


@piece
def dragon_vesper():
    """The tune itself, at last the size it always was. Three in a bar and it does not stop for breath; except once, when somebody small whistles it. Loops."""
    p = Piece('dragon.vesper', 150, 3, 80, loop=True, level=-17, room_=dict(sec=3.8, bright=4600, dark=200, early=.035, seed=33))
    intro = 'Dm:2 Am/C:2 Bb:2 Asus:2 '
    mid = 'Bb C Dm F/A Bb C Am Dm Gm F/A Bb C Dm Bb Gm Asus '
    small = 'Dm F Am Am/G Bb F/A C C/E Dm:2 Bb:2 Gm:2 Asus:2 '
    turn = 'Bb C Dm F/A Gm Bb Asus A5'
    cs = chords(intro + UNDER + ' ' + mid + small + UNDER + ' ' + turn)
    a, b = cs[:4 + 16 + 16], chords(UNDER + ' ' + turn)
    run = picked(a, 3, '0 1 2 3 2 1', .5, 50)
    p.part('viola', [Note(o.at, .45, o.p, "'", o.vel) for o in run], -1, -.35, .3, 84)
    p.part('viola', [Note(o.at, .45, o.p, "'", o.vel) for o in picked(b, 3, '0 1 2 3 2 1', .5, 50, at=56 * 3)], 0, -.35, .3, 90)
    p.part('violin', [Note(o.at, .45, o.p + 12, "'", o.vel) for o in picked(b, 3, '3 2 1 2 3 4', .5, 50, at=56 * 3)], -6, -.45, .35, 82)
    p.part('bassviol', basses(a, 3, '2 1', 36, 0, .8), 0, .15, .35, 90)
    p.part('bassviol', basses(b, 3, '2 1', 36, 168, .8), 1, .15, .35, 94)
    p.part('tuba', basses(a, 3, '3', 24, 0, .95), -3, .1, .5, 84)
    p.part('tuba', basses(b, 3, '3', 24, 168, .95), -2, .1, .5, 92)
    p.part('horn', seq(THEME, at=24, bar=3, up=-12), 4, .3, .45, 98)
    p.part('horn', seq(THEME, at=24, bar=3), -3, .4, .5, 88)
    p.part('strings', seq('D5:2 F5 | G5:2 E5 | F5:2 D5 | C5:2 F5 | F5:2 Bb5 | G5:2 C6 | A5:2 E5 | F5:3 | Bb5:2 A5 | A5:2 F5 | F5:2 D5 | E5:2 G5 | F5:2 A5 | Bb5:2 F5 | D5:2 Bb4 | A4:3 |', at=72, bar=3), 1, -.2, .45, 90, wide=.7)
    p.part('horn', seq('D4:3 | E4:3 | F4:3 | C4:3 | D4:3 | E4:3 | C4:3 | D4:3 | G4:3 | F4:3 | F4:3 | E4:3 | D4:3 | D4:3 | Bb3:3 | D4:3 |', at=72, bar=3), -3, .3, .5, 84)
    p.part('aah', pads(a, 3, (57, 62, 65, 69)), -3, 0, .75, 84, [(0, 0), (7.9, 0), (8, .8), (24, 1), (36, 1.15), (40, .8)], wide=.8)
    # somebody small
    p.part('whistle', seq('A4 | D5:2 C5 | A4:2 F4 | E4:3 | E4:2 A4 | D5:2 E5 | F5:2 E5 | C5:3 | C5:3 | A4:3 | F4:3 | D4:3 | F4:3 | G4:3 | Bb4:3 | A4:3 | r:3 |', at=120, bar=3, up=12), 0, .15, .35, 74)
    s = chords(small)
    p.part('harp', picked(s, 3, '0 2 3 4 3 2', .5, 45, at=120), -3, -.2, .35, 66)
    p.part('slow', pads(s, 3, (50, 57, 62, 65), at=120), -7, 0, .75, 58, [(40, .5), (50, .7), (55.9, 1.5)], wide=.8)
    p.drums({'B': 'big'}, 'b..b..', -8, 0, .7, bars=4, at=52, dyn=[(52, .7), (56, 1.4)])
    p.drums({'C': 'cym'}, '.' * 20 + 'C...', -10, 0, .6, bars=4, at=52)
    # everybody
    p.part('trumpet', seq(THEME, at=168, bar=3), -1, -.25, .5, 94)
    p.part('horn', seq(THEME, at=168, bar=3, up=-12), 3, .3, .45, 100)
    p.part('trombone', seq(HORN, at=168, bar=3, up=-12), -1, .2, .5, 90)
    p.part('strings', seq(THEME, at=168, bar=3, up=12), -1, -.2, .45, 92, wide=.7)
    p.part('aah', pads(b, 3, (60, 65, 69, 74), at=168), 0, 0, .7, 94, wide=.8)
    p.part('organ', pads(b, 3, (45, 50, 57, 62), at=168), -9, 0, .75, 74, wide=.8)
    p.part('trumpet', seq('D5:2 F5 | E5:2 G5 | F5:3 | A5:2 F5 | G5:2 D5 | F5:2 D5 | E5:3 | E5:3 |', at=216, bar=3), -2, -.25, .5, 92)
    for at, bars in ((0, 8), (8, 32), (56, 24)):
        p.drums({'B': 'big', 'D': 'tom'}, 'B..... d.D.dd' if at == 0 else 'B...D. B.d.Dd', -4 if at == 0 else -1, 0, .45, bars=bars, at=at)
    p.drums({'C': 'crash'}, 'C' + '.' * 47, -12, .3, .6, bars=32, at=8)
    p.drums({'C': 'crash'}, 'C' + '.' * 23, -10, .3, .6, bars=24, at=56)
    p.part('timpani', [o for o in basses(b, 3, '2 1', 36, 168) if o.p % 12 in (2, 9)], 0, .15, .6, 88)
    return p


@piece
def freed():
    """What was hoarded goes home. The tune in the major for the first time, let out of a small room into a large one; and still it stops a step short, because she is still out there."""
    p = Piece('freed', [(0, 60), (3, 66), (12, 66), (15, 52)], 4, 15, tail=7, level=-17.5, room_=dict(sec=4.2, bright=5200, early=.04, seed=33))
    cs = chords('D5:2 G/D D D/F# A A/G D/F# Bm G Em Asus Asus A D5')
    p.part('slow', pads(cs, 4, (50, 57, 62, 66)), 0, 0, .7, 72, [(0, .35), (3, .9), (4, 1.1), (9, 1.15), (12, .8), (15, .4)], wide=.8)
    p.part('harp', [Note(8 + k * .19, 4, p_, '', .6 + .02 * k) for k, p_ in enumerate((50, 52, 54, 57, 59, 62, 64, 66, 69, 71, 74, 76, 78, 81, 83, 86, 88, 90))], -1, -.3, .4, 74)
    p.part('harp', picked(cs[2:], 4, '0 2 3 4 5 4 3 2', .5, 45, at=12), -2, -.3, .4, 72, [(3, 1), (12, .8), (15, .5)])
    M = 'A4:2 | D5:3 C#5 | A4:3 F#4 | E4:4 | r:3 A4 | D5:2 E5:2 | F#5:3 E5 | D5:2 B4:2 | E5:8 | r:4 |'
    p.part('strings', seq(M, at=12, bar=4), 2, -.15, .5, 88, [(3, 1), (9, 1.1), (12, .8)], wide=.7)
    p.part('horn', seq(M, at=12, bar=4, up=-12), 1, .3, .5, 86)
    p.part('whistle', seq(M, at=12, bar=4, up=12), -7, .3, .55, 70)
    p.part('aah', pads(cs, 4, (57, 62, 66, 69)), -3, 0, .8, 80, [(0, .0), (2, .4), (3, 1), (10, 1), (13, .5), (15, 0)], wide=.8)
    p.part('bassviol', [Note(0, 12.1, 38)] + basses(cs[2:], 4, '4', 36, at=12), -1, .15, .5, 78, [(0, .5), (3, 1), (12, .9), (15, .5)])  # one bow, growing, until the drum
    p.drums({'B': 'big'}, 'B.......', -5, 0, .7, bars=9, at=3)
    p.drums({'C': 'cym'}, '...C............', -9, 0, .6, bars=2, at=1)
    p.part('harp', seq('r:44 | A5:.5 B5:.5 D6:.5 E6:.5 r:2 | r:2 E6:.5 D6:.5 B5:.5 A5:.5 | E6:4 |'), -10, .4, .7, 54)
    return p


@piece
def dead():
    """One viol, the first five notes, and the fire you will wake beside."""
    p = Piece('dead', [(0, 62), (3, 60), (6, 44)], 3, 7, tail=6, level=-20, room_=dict(sec=3.6, seed=17)).pick()
    p.part('viol', seq('A3 | D4:2 C4 | A3:2 F3 | E3:6 | r:9 |', bar=3), 2, .05, .25, 74)
    p.part('slow', pads(chords('Dm F/A Asus Am Am:3'), 3, (38, 45, 50, 57)), -5, 0, .8, 56, [(0, .6), (3, .8), (7, .2)], wide=.8)
    p.part('harp', seq('r:12 | A2 E3 A3 | C4 E4 r | r:3 |', bar=3), -3, -.2, .4, 54)
    return p


@piece
def dawn():
    """The end. A lute, by itself, starts the tune as it has always been; the third time round it is in the major, and the sun comes up on the D."""
    maj = 'A4 | D5:2 C#5 | A4:2 F#4 | E4:3 | E4:2 A4 | D5:2 E5 | F#5:2 E5 | D5:2 C#5 | B4:2 A4 | D5:2 C#5 | A4:2 F#4 | G4:2 A4 | B4:3 | D5:2 B4 | A4:2 F#4 | E4:3 | E4:3 |'
    last = 'A4 | D5:2 C#5 | A4:2 F#4 | E4:3 | E4:2 A4 | D5:2 E5 | F#5:2 A5 | G5:2 E5 | F#5:3 | B4:2 A4 | G4:2 F#4 | E4:3 | E4:3 | D4:12 |'
    up = 'D D/F# A A/G G D/F# Bm G D Bm Em G Bm D/A Asus A '
    fin = 'D D/F# A A/G G D/F# Em Bm G Em Asus A D:4 D:5'
    p = Piece('dawn', [(0, 72), (15, 78), (17, 84), (33, 84), (43, 80), (45, 62), (53, 60)], 3, 53, tail=7, level=-18.5, room_=dict(sec=3.8, bright=5200, early=.035, seed=33)).pick()
    cs = chords(UNDER + ' ' + up + fin)
    p.part('lute', seq(THEME, bar=3), 3, 0, .15, 70, [(0, .85), (8, 1), (16, .7)])
    p.part('lute', picked(chords(UNDER), 3, '0 . 2 . 3 .', .5, 45), -1, -.05, .15, 52, [(0, .5), (6, .9), (15, 1), (16, .6)])
    p.part('slow', pads(cs, 3, (50, 57, 62, 66)), -4, 0, .7, 62, [(0, 0), (7.9, 0), (8, .35), (16, .7), (24, 1), (32, 1.2), (44, 1.25), (53, .5)], wide=.8)
    p.part('harp', picked(chords(up + fin), 3, '0 2 3 4 3 2', .5, 45, at=48), -2, -.3, .4, 66, [(16, .8), (32, 1.1), (44, 1), (53, .5)])
    p.part('viol', seq(maj, at=48, bar=3), 2, .15, .3, 80)
    p.part('whistle', [o for o in seq(maj, at=48, bar=3, up=12) if o.at >= 72], -8, .35, .5, 64)
    p.part('strings', seq(last, at=96, bar=3, up=0), 2, -.2, .5, 92, [(32, 1), (39, 1.15), (45, .9), (49, .5)], wide=.7)
    p.part('strings', seq(last, at=96, bar=3, up=12), -5, -.2, .5, 80, [(32, 1), (39, 1.15), (45, .8), (49, .4)], wide=.7)
    p.part('horn', seq(last, at=96, bar=3, up=-12), 1, .3, .5, 90)
    p.part('trumpet', [o for o in seq(last, at=96, bar=3) if 111 <= o.at < 132], -7, -.25, .6, 74)
    p.part('aah', pads(chords(fin), 3, (57, 62, 66, 69), at=96), -3, 0, .8, 84, [(32, .7), (39, 1.1), (45, 1), (53, .3)], wide=.8)
    p.part('bassviol', basses(cs, 3, '3', 36), -1, .15, .45, 74, [(0, 0), (15.9, 0), (16, .8), (32, 1.1), (53, .6)])
    p.part('timpani', seq('r:33 | A2:3 | D2:12 |', at=96), -3, .15, .7, 74)
    p.drums({'B': 'big'}, 'B.....', -7, 0, .7, bars=12, at=32)
    p.drums({'C': 'cym'}, '...C..', -10, 0, .6, bars=1, at=31)
    p.drums({'C': 'cym'}, '...C..', -8, 0, .6, bars=1, at=43)
    p.part('lute', seq('r:2 A4 | D5:2 C#5 | A4:2 F#4 | E4:3 | D4:6 |', at=141, bar=3), 1, 0, .15, 60)
    return p


# ---------------------------------------------------------------- is it right?

# ---------------------------------------------------------------- a few bars at the right moment, and then nothing

FIRE = dict(sec=1.6, bright=4000, dark=260, early=.014, seed=5)


@piece
def cue_home():
    """The gate is in sight. One lute, and by the fifth bar somebody else in the house has picked it up too."""
    p = Piece('cue.home', [(0, 84), (6, 82), (9, 60)], 3, 9, tail=4, level=-21, room_=FIRE).pick()
    cs = chords('Dm F Am Am/G Bb F/A C F F')
    p.part('lute', picked(cs, 3, '0 2 3 4 3 2', .5, 45), -3, -.3, .2, 60, [(0, .9), (7, .8), (9, .4)])
    p.part('viola', seq('A4 | D5:2 C5 | A4:2 F4 | E4:3 | E4:2 A4 | D5:2 E5 | F5:2 E5 | C5:3 | A4:3 | r:3 |', bar=3, up=-12), 2, .1, .2, 72)
    p.part('viol', seq('r:3 | r:3 | r:3 | r:3 | F3:3 | A3:3 | G3:3 | F3:6 |', bar=3), -3, -.1, .35, 58)
    p.part('recorder', seq('r:12 | r:2 A5 | D5:2 E5 | C5:3 | A4:3 | r:3 |', bar=3), -9, .4, .5, 54)
    return p


@piece
def cue_rest():
    """Sat down, boots off. A squeezebox that cannot be bothered to breathe in all the way, and whoever is humming does not know that he is."""
    p = Piece('cue.rest', [(0, 66), (6, 64), (8, 50)], 3, 8, tail=4, level=-22, room_=FIRE)
    cs = chords('Bb F/A Gm Am Bb C Fx F')
    p.part('lute', picked(cs, 3, '0 . 2 3 . 2', .5, 45), -2, -.3, .2, 56, [(0, .9), (8, .5)])
    p.part('squeeze', pads(cs, 3, (53, 57, 62, 65), long=.95), -9, .25, .3, 52, [(0, .3), (2, 1), (7, .8), (8, .2)])
    p.part('ooh', seq('Bb4:2 A4 | A4:3 | G4:2 F4 | E4:3 | F4:2 G4 | E4:3 | A4:3 | A4:3 |', bar=3, up=-12), 0, .15, .3, 60)
    return p


@piece
def cue_wonder():
    """What one hears instead of saying anything. It goes up, looks round, and does not come down again."""
    p = Piece('cue.wonder', [(0, 72), (3, 60)], 4, 3, tail=5, level=-22, room_=dict(sec=5.5, bright=5200, dark=300, early=.05, seed=17))
    run = (46, 53, 57, 60, 62, 65, 69, 72, 74, 76, 81, 84)
    p.part('harp', [Note(k * .3, 5, x, '', .55 + .03 * k) for k, x in enumerate(run)] + [Note(4 + k * .34, 4, x, '', .6) for k, x in enumerate((48, 55, 62, 64, 67, 71, 74, 79, 86))], -2, -.25, .5, 60)
    p.part('aah', seq('r:1 D5+A4:3 | E5+G4:4 | E5+B4:4 |', bar=4), -3, .1, .9, 60, [(0, .2), (1, 1), (2, 1.1), (3, .2)], wide=.9)
    p.part('trem', seq('A5+D6:4 | B5+E6:8 |', bar=4), -17, -.3, .9, 40, [(0, .2), (1, 1), (3, .3)], wide=.9)
    p.part('whistle', seq('r:4 | r:1 A5:3 | E5:4 |', bar=4), -8, .35, .8, 50)
    p.part('bassviol', seq('Bb1:4 | C2:8 |', bar=4), -6, 0, .6, 50)
    return p


@piece
def cue_odd():
    """Somebody has a plan. It is not a good one, and the last note knows it."""
    p = Piece('cue.odd', 104, 4, 3, tail=1.6, level=-22, room_=dict(sec=.9, bright=4200, early=.012, seed=5))
    p.part('pizz', seq("A2 r E3 r | A2 r E3 r | B2 r r:2 |", bar=4), -1, -.2, .25, 72)
    p.part('bassoon', seq("r:.5 A3:.5' C4:.5' B3:.5' A3:.5' G#3:.5' A3' | r:.5 E3:.5' A3:.5' C4:.5' E4:.5' D#4:.5' E4' | r:2 G#3:.5' r:1.5 |", bar=4), 1, .2, .2, 78)
    p.part('clarinet', seq("r:4 | r:3 A4:.25' G#4:.25' A4:.5' | r:1 D#5:.5 r:2.5 |", bar=4), -5, .45, .3, 62)
    p.drums({'S': 'stick', 'L': 'log'}, 'l..s.s.. l..ss.s. ....L...', -13, -.3, .3, bars=3)
    return p


@piece
def cue_shadow():
    """The light goes, everything lies down. A fourth going the wrong way, underneath."""
    p = Piece('cue.shadow', 60, 4, 2, tail=4, level=-18, room_=dict(sec=5., bright=2600, dark=140, early=.06, seed=33))
    p.part('tuba', seq('D2:3 Eb2:5 |'), 0, .2, .7, 80, [(0, .1), (.8, 1), (1.3, 1.1), (2, 0)])
    p.part('trombone', seq('r:.5 A2:2.5 Bb2:5 |'), -3, -.25, .8, 74, [(0, .1), (.9, 1), (2, 0)])
    p.part('bassviol', seq('D2:8 |'), 0, 0, .6, 70, [(0, .1), (1, 1), (2, .1)])
    p.part('trem', seq('A4+Bb4:8 |'), -12, -.4, .9, 60, [(0, .1), (1, 1), (2, 0)], wide=.9)
    p.part('aah', seq('r:1 D4+Eb4:6 |'), -8, .1, 1., 60, [(0, .1), (1, 1), (2, 0)], wide=.9)
    p.part('kit', [Note(.4, 2, 0, 'big', .5), Note(3.2, 2, 0, 'big', .9)], -4, 0, .8, 84)
    return p


@piece
def cue_after():
    """It is over. One bar of the tune, low, by whoever is left; and then listen."""
    p = Piece('cue.after', [(0, 60), (2, 48)], 3, 2, tail=4, level=-23, room_=dict(sec=3.4, seed=17)).pick()
    p.part('viol', seq('A3 | D4:2 C4 | A3:3 |', bar=3), 1, .1, .35, 62)
    p.part('bassviol', seq('F2:6 |', bar=3), -3, -.1, .5, 52, [(0, .3), (1, 1), (2, .3)])
    return p


# ---------------------------------------------------------------- the five who sit, and the night they come for us
# Each has something of the tune in him, because each of them was the Queen's once.

@piece
def lord_sorrel():
    """A jig that has gone without pay. Fiddle, skins and a stolen lute; in the middle the Queen's tune, in the wrong key, by men who used to march to it; then somebody whistles. Loops."""
    p = Piece('lord.sorrel', 312, 6, 72, loop=True, level=-18, room_=dict(sec=1.5, bright=4200, dark=260, early=.016, seed=41))
    A = 'A4:2 C5 B4 A4 G4 | E4:2 G4 A4:3 | C5:2 D5 E5 D5 C5 | B4:2 G4 E4:3 | A4:2 C5 B4 A4 G4 | E4:2 G4 A4 B4 C5 | D5 C5 B4 C5 B4 G4 | A4:3 A4:3 |'
    A2 = 'E5:2 E5 D5 C5 D5 | E5:2 C5 A4:3 | D5:2 D5 C5 B4 C5 | D5:2 B4 G4:3 | E5:2 E5 G5 E5 D5 | C5:2 D5 E5 D5 C5 | B4 C5 D5 C5 B4 G4 | A4:3 A4:3 |'
    one, two = 'Am Em C Em Am Am G Am ', 'Am Am G G Am C G Am '
    under = 'Am C Em Em/D F C/E G G/B Am Am/C G Em Dm F Esus Em '
    cs = chords('Am:8 ' + one + two + under + 'Am:2 Dm:2 Am:2 E5:2 ' + one + two + 'Am:4 F:2 Esus:2')
    riff = "A2' A2' E3' A2' G2' A2' | A2' C3' A2' G2' E2' G2' |"
    p.part('viol', [o for k in range(4) for o in seq(riff, at=k * 12, bar=6)], 1, -.3, .25, 86, [(0, .7), (8, 1)], loose=.8)
    for at in (8, 48):
        p.part('fiddle', seq(A, at=at * 6, bar=6) + seq(A2, at=(at + 8) * 6, bar=6), 3, -.15, .2, 92, loose=1.2)
    p.part('viola', move(seq(A, at=48 * 6, bar=6) + seq(A2, at=56 * 6, bar=6), 0, -12), -3, .25, .3, 82)
    p.part('fiddle', seq('A4:3 E4:3 | A4:3 G4:3 | A4:6 | E4:6 | F4:6 | A4:6 | G4:3 E4:3 | E4:6 |', at=64 * 6, bar=6), 1, -.15, .25, 86)
    p.part('lute', picked(cs, 6, '0 . 2 3 . 1', 1, 45), -3, .35, .25, 74, [(0, 0), (3.9, 0), (4, .8), (8, 1), (39.9, 1), (40, .5), (48, 1.05)])
    p.part('bassviol', basses(cs, 6, '2 1 3', 33, long=.55), 0, .1, .3, 88, [(0, 0), (7.9, 0), (8, .9), (40, .9), (40.1, .45), (47, .5), (48, 1)])
    # what they marched to
    p.part('horn', seq(THEME, 2, at=24 * 6, bar=6, up=-17), 1, .35, .45, 88)
    p.part('trombone', seq(THEME, 2, at=24 * 6, bar=6, up=-17), -7, -.3, .5, 78, [(32, .6), (40, 1)])
    p.part('trem', pads(chords(under), 6, (57, 60, 64, 69), at=24 * 6), -11, 0, .55, 60, [(24, .6), (39, 1.2), (40, 0)], wide=.8)
    # and now he does not hurry at all
    p.part('whistle', seq('r:3 E5:3 | A5:5 G5 | E5:6 | r:6 | r:3 E5:3 | G5:3 A5:2 E5 | B4:6 | r:6 |', at=40 * 6, bar=6), 0, .1, .4, 66)
    p.drums({'D': 'dum', 'T': 'tak'}, 'D.tT.t D.tTtt', -1, .05, .25, unit=1, bars=40)
    p.drums({'D': 'dum', 'T': 'tak'}, 'D..... ...t..', -5, .05, .3, unit=1, bars=8, at=40)
    p.drums({'D': 'dum', 'T': 'tak'}, 'D.tT.t DdtTtt', 0, .05, .25, unit=1, bars=24, at=48)
    p.drums({'S': 'stick', 'L': 'log'}, 'S..s.l s..S.l', -10, -.4, .3, unit=1, bars=32, at=8)
    p.drums({'S': 'stick', 'L': 'log'}, 'S.ss.l s.sS.l', -9, -.4, .3, unit=1, bars=24, at=48)
    p.drums({'B': 'big'}, 'B..... ......', -6, 0, .5, unit=1, bars=16, at=24)
    p.drums({'B': 'big'}, 'B..... ...B..', -6, 0, .5, unit=1, bars=24, at=48)
    return p


@piece
def lord_hald():
    """Five in a bar, for somebody who carries half a smithy on his shoulder and sets a foot down under it. Men who hum because they have no breath to sing. In E, which is nowhere near home. Loops."""
    p = Piece('lord.hald', 152, 5, 48, loop=True, level=-17.5, room_=dict(sec=2.6, bright=3900, dark=180, early=.032, seed=42))
    R = 'E2:2 F2 E2:2 | G2:2 F2 D2:2 | E2:2 F2 E2:2 | Bb2 A2 G2 F2:2 |'
    main = [0, 4, 8, 12, 16, 20, 32, 36, 40, 44]
    r_ = lambda up, at=main: [o for b in at for o in seq(R, at=b * 5, bar=5, up=up)]
    p.part('tuba', r_(0), 0, 0, .35, 94)
    p.part('bassoon', r_(12), -4, -.2, .3, 88)
    p.part('bassviol', r_(12), 0, .1, .3, 92, long=.7)
    p.part('trombone', r_(12, [32, 36, 40, 44]), -2, .3, .4, 92)
    M = 'E3:5 | D3:3 G3:2 | G3:5 | D4:3 C4:2 | B3:5 | D4:3 B3:2 | G3:5 | D4:3 C4:2 | E4:5 | D4:3 B3:2 | B3:5 | D4:3 A3:2 | G3:5 | G3:3 D3:2 | E3:5 | F3:5 |'
    p.part('ooh', seq(M, at=40, bar=5), 3, -.2, .5, 90, wide=.6)
    p.part('aah', seq(M, at=160, bar=5), 2, 0, .55, 96, wide=.7)
    p.part('aah', seq(M, at=160, bar=5, up=12), -3, .15, .65, 88, wide=.7)
    p.part('horn', seq(M, at=160, bar=5), 0, .35, .45, 94)
    # the iron is in the fire
    q = chords('Em:2 C:2 Am:2 B5:2')
    p.part('trem', pads(q, 5, (52, 59, 64, 67), at=120), -7, 0, .6, 64, [(24, .5), (31.5, 1.4), (32, 0)], wide=.8)
    p.part('bassviol', basses(q, 5, '5', 28, 120), -4, .1, .45, 70)
    p.part('reed', seq('B4:3 C5:2 | B4:5 | G4:3 A4:2 | G4:5 | E4:3 G4:2 | A4:5 | F#4:5 | B4:5 |', at=120, bar=5), 0, .2, .45, 72)
    p.drums({'B': 'big'}, 'B.... .....', -7, 0, .6, unit=1, bars=8, at=24, dyn=[(24, .6), (31.5, 1.3)])
    for at, bars, g in ((0, 24, 0), (32, 16, 2)):
        p.drums({'B': 'big', 'D': 'tom'}, 'B..D. B.dDd', -2 + g, 0, .4, unit=1, bars=bars, at=at)
        p.drums({'L': 'log'}, '.l.l. l.l.l', -12 + g, -.4, .35, unit=1, bars=bars, at=at)
    p.drums({'H': 'hammer'}, 'H....' + '.....' * 3, -6, 0, .5, unit=1)
    p.drums({'A': 'anvil'}, 'a..A. a..A.', -14, .4, .45, unit=1, bars=8, at=16)
    p.drums({'A': 'anvil'}, 'a..A. a.aA.', -12, .4, .4, unit=1, bars=16, at=32)
    p.drums({'C': 'crash'}, 'C' + '.' * 39, -15, -.3, .6, unit=1, bars=16, at=32)
    return p


@piece
def lord_fenn():
    """A dance from a table nobody has got up from in nine years. Three in a bar; a squeezed box with water in it, a reed, and somebody under the floor who keeps time. Loops."""
    p = Piece('lord.fenn', [(0, 118), (8, 122), (40, 122), (44, 112), (54, 112), (56, 126), (72, 118)], 3, 72, loop=True, tail=5, level=-18.5, room_=dict(sec=4.2, bright=3200, dark=240, early=.045, seed=43))
    T = 'D5:2 C#5 | D5:2 Bb4 | A4:2 F#4 | G4:3 | G4:2 A4 | Bb4:2 C5 | D5:2 Eb5 | D5:3 | F5:2 Eb5 | D5:2 C5 | Bb4:2 A4 | Bb4:3 | A4:2 G4 | F#4:2 A4 | G4:3 | G4:3 |'
    under = 'Gm Gm D5 Gm Gm Eb Bb Bb Bb Gm Gm Eb Cm6 D5 Gm Gm '
    low_ = 'Gm:2 Eb:2 Cm:2 D5:2 Gm:2 Eb:2 A5:2 D5:2 '
    cs = chords('Gm:8 ' + under + under + low_ + under)
    p.part('squeeze', picked(cs, 3, '. 2 3', 1, 43), -2, -.3, .4, 72, [(0, 0), (3.9, 0), (4, .7), (8, 1), (40, 1), (40.1, 0), (55.9, 0), (56, 1)], long=.18)
    p.part('bassviol', basses(cs, 3, '1 -2', 31, long=.9), 1, .1, .35, 86)
    p.part('reed', seq(T, at=24, bar=3), 3, .15, .35, 84)
    p.part('viol', seq(T, at=72, bar=3, up=-12), 3, -.2, .35, 90)
    p.part('ooh', pads(chords(under), 3, (55, 58, 62, 67), at=72), -3, 0, .7, 76, wide=.8)
    p.part('harp', picked(chords(under + under), 3, '0 1 2 3 2 1', .5, 43, at=24), -5, .35, .45, 60)
    # they have all stopped eating
    p.part('organ', seq('G2:6 | Eb2:6 | C2:6 | D2:6 | G2:6 | Eb2:6 | A2:6 | D2:6 |', at=120), -4, 0, .7, 66)
    p.part('aah', seq('r:3 | G3:2 A3 | Bb3:3 | G3:3 | C4:2 Bb3 | G3:3 | A3:3 | A3:3 | r:3 | Bb3:2 C4 | D4:3 | Bb3:3 | C#4:3 | E4:2 C#4 | D4:3 | A3:3 |', at=120, bar=3), 2, -.1, .6, 80, [(40, .7), (55, 1.2)])
    p.part('trem', pads(chords(low_), 3, (62, 67, 70, 74), at=120), -12, .3, .8, 56, [(40, .5), (55.8, 1.5), (56, 0)], wide=.9)
    for b in (0, 20, 40, 48, 56):
        p.part('kit', [Note(b * 3, 3, 0, 'pipe', .8)], -5, -.4, .85, 90)
    # and then all of them dance
    p.part('reed', seq(T, at=168, bar=3), 1, .2, .35, 90)
    p.part('strings', seq(T, at=168, bar=3), 2, -.2, .45, 92, wide=.7)
    p.part('viol', seq(T, at=168, bar=3, up=-12), 0, -.35, .35, 90)
    p.part('aah', pads(chords(under), 3, (55, 58, 62, 67), at=168), -1, 0, .65, 88, wide=.8)
    p.part('trombone', basses(chords(under), 3, '3', 43, at=168), -3, .3, .5, 82)
    p.drums({'B': 'big'}, 'Bb. ...', -5, 0, .65, unit=1, bars=40)
    p.drums({'B': 'big'}, 'Bb. Bb.', -4, 0, .65, unit=1, bars=16, at=40, dyn=[(40, .6), (55, 1.2)])
    p.drums({'B': 'big', 'D': 'tom'}, 'B.d B.d', 0, 0, .5, unit=1, bars=16, at=56)
    p.drums({'D': 'dum', 'T': 'tak'}, '.tt .tt', -9, .35, .4, unit=1, bars=32, at=8)
    p.drums({'D': 'dum', 'T': 'tak'}, '.Tt .Tt', -7, .35, .4, unit=1, bars=16, at=56)
    return p


@piece
def lord_orla():
    """The Queen's own tune, played as it was written, by the best of them, on the other side. One violin and a march that keeps its distance; she would not have it any louder. Loops."""
    p = Piece('lord.orla', 132, 4, 48, loop=True, tail=4, level=-18, room_=dict(sec=2.8, bright=4800, dark=230, early=.03, seed=44))
    # three in a bar becomes four: the long note is held a beat longer
    T = 'A4:4 | D5:3 C5 | A4:3 F4 | E4:4 | E4:3 A4 | D5:3 E5 | F5:3 E5 | C5:4 | C5:3 A4 | D5:3 C5 | A4:3 F4 | G4:3 A4 | C5:4 | Bb4:3 A4 | G4:3 F4 | E4:4 |'
    under = 'Dm Dm F Am Am/G Bb F C Am Dm/F F C/G C Gm/Bb Gm Am '
    mid = 'Dm F/C Bb Asus Gm Dm/F Asus A5 '
    cs = chords('Dm:8 ' + under + mid + under)
    st = []
    x = 0
    for bars, root, pcs, bass in cs:
        for b in range(int(bars)):
            for k in (0, 1, 1.5, 2, 3, 3.5):
                for v in (50, 57):
                    st.append(Note((x + b) * 4 + k, .5, min((near(c, v) for c in pcs), key=lambda q: abs(q - v)), "'" + ('>' if k in (0, 2) else '')))
        x += int(bars)
    p.part('viol', st, 0, -.3, .3, 84, [(0, .7), (8, .9), (24, 1), (32, 1.1), (48, .9)], loose=.7)
    p.part('bassviol', basses(cs, 4, '2 2', 36, long=.6), 1, .1, .35, 86)
    p.part('violin', seq(T, at=32, bar=4), 4, .1, .2, 92)
    p.part('horn', seq('D4:4 | A3:4 | A3:4 | C4:4 | C4:4 | D4:4 | C4:4 | E4:4 | E4:4 | D4:4 | C4:4 | D4:4 | E4:4 | D4:4 | Bb3:4 | C4:4 |', at=32, bar=4), -4, .35, .5, 74)
    # they both stand still and look
    p.part('violin', seq('A5:2 F5:2 | E5:2 C5:2 | D5:3 F5 | E5:4 | D5:2 Bb4:2 | A4:2 F4:2 | D5:4 | E5:4 |', at=96, bar=4), 3, .1, .25, 86)
    p.part('clarinet', seq('r:4 | r:4 | r:2 D4:2 | D4:4 | r:4 | r:2 D4:2 | A4:4 | A4:4 |', at=96, bar=4), -4, -.2, .4, 70)
    # and go
    p.part('violin', seq(T, at=128, bar=4, up=12), 2, .1, .25, 96)
    p.part('strings', seq(T, at=128, bar=4), 2, -.2, .45, 94, wide=.7)
    p.part('horn', seq(T, at=128, bar=4, up=-12), 2, .35, .45, 96)
    p.part('trombone', basses(chords(under), 4, '4', 38, at=128), -4, .25, .5, 82)
    p.part('aah', pads(chords(under), 4, (57, 62, 65, 69), at=128), -4, 0, .7, 82, wide=.8)
    p.drums({'S': 'stick', 'T': 'tak'}, 'S..s s.S. S..s ssS.', -7, .3, .4)
    p.drums({'B': 'big'}, 'B....... ........', -5, 0, .55, bars=32)
    p.drums({'B': 'big', 'D': 'tom'}, 'B...d.D. B..dd.D.', -2, 0, .45, bars=16, at=32)
    p.part('timpani', [o for o in basses(chords(under), 4, '4', 36, at=128) if o.p % 12 in (2, 9)], -2, .15, .6, 86)
    return p


@piece
def lord_amaranth():
    """The tune upside down: everything in it that fell now climbs, and it is beautiful, and that is what is wrong with it. In F, where the sun is; for eight bars he remembers how it went. Loops."""
    p = Piece('lord.amaranth', [(0, 112), (40, 116), (48, 104), (50, 120), (72, 114)], 3, 72, loop=True, tail=6, level=-17.5, room_=dict(sec=4., bright=5200, dark=210, early=.038, seed=45))
    T = 'F4 | C4:2 D4 | F4:2 A4 | Bb4:3 | Bb4:2 F4 | C4:2 Bb3 | A3:2 C4 | F4:3 | F4:2 A4 | E4:2 G4 | A4:2 C5 | B4:2 A4 | F4:3 | G4:2 A4 | C5:2 D5 | E5:3 | E5:3 |'
    under = 'C5 F Bb Bb C5 F F F C F G F C F C C '
    cs = chords('F:4 G/F:2 F:2 ' + under + under)
    st = chords('Dm F Am Am/G Bb F/A C5 C5 ')
    p.part('harp', picked(cs, 3, '0 2 3 4 3 2', .5, 41), 0, -.3, .3, 72)
    p.part('slow', pads(cs, 3, (53, 57, 60, 65)), -5, 0, .7, 66, [(0, .4), (8, .8), (40, 1)], wide=.8)
    p.part('bassviol', basses(cs, 3, '1 2', 29, long=.95), 0, .1, .4, 84)
    p.part('violin', seq(T, at=24, bar=3, up=12), 2, .15, .3, 82)
    p.part('aah', seq(T, at=72, bar=3, up=12), 2, 0, .6, 90, wide=.7)
    p.part('horn', seq(T, at=72, bar=3), 1, .35, .45, 90)
    # Alder, who is still in there, and cannot find the end of it either
    p.part('whistle', seq('A4 | D5:2 C5 | A4:2 F4 | E4:3 | E4:2 A4 | D5:2 F5 | E5:2 C5 | C5:3 | r:3 |', at=120, bar=3, up=12), 0, .1, .4, 66)
    p.part('bassviol', basses(st, 3, '3', 36, at=120), -3, .1, .5, 66)
    p.part('trem', pads(st, 3, (57, 60, 65, 69), at=120), -11, 0, .7, 56, [(40, .5), (47.9, 1.5), (48, 0)], wide=.9)
    # noon
    full = chords(under + 'F G/F Bb/F F ' + 'Bb C Dm C ')
    p.part('trumpet', seq(T, at=144, bar=3, up=12), 0, -.25, .5, 94)
    p.part('horn', seq(T, at=144, bar=3), 2, .35, .45, 98)
    p.part('aah', pads(full, 3, (60, 65, 69, 72), at=144), 1, 0, .65, 94, wide=.8)
    p.part('strings', [Note(o.at, .5, o.p + 24, '', o.vel) for o in picked(full, 3, '0 1 2 3 2 1', .5, 41, at=144)], -3, -.25, .45, 84, wide=.7)
    p.part('organ', pads(full, 3, (41, 48, 53, 60), at=144), -7, 0, .7, 74, wide=.8)
    p.part('tuba', basses(full, 3, '3', 29, at=144), -3, .1, .5, 86)
    p.part('bassviol', basses(full, 3, '1 2', 29, at=144), 1, .1, .4, 90)
    p.part('trombone', seq('F3:3 | G3:3 | Bb3:3 | A3:3 | Bb3:3 | C4:3 | D4:3 | C4:3 |', at=192, bar=3), 0, .3, .5, 90)
    p.part('trumpet', seq('C5:3 | D5:3 | F5:3 | F5:3 | D5:3 | E5:3 | F5:3 | G5:3 |', at=192, bar=3), -1, -.25, .5, 92)
    p.drums({'B': 'big'}, '..B...', -4, 0, .5, bars=16, at=8)
    p.drums({'B': 'big', 'D': 'tom'}, '..B..d ..B.dD', -2, 0, .45, bars=16, at=24)
    p.drums({'B': 'big', 'D': 'tom'}, 'B.B..d D.B.dD', 1, 0, .45, bars=24, at=48)
    p.drums({'C': 'cym'}, '.' * 20 + 'C...', -12, 0, .6, bars=4, at=44)
    p.drums({'C': 'crash'}, 'C' + '.' * 47, -12, .3, .6, bars=24, at=48)
    return p


@piece
def siege():
    """Two musics that do not know of each other: theirs, gold, in straight fours, from outside the wall; and under it ours, slow, in the low strings. The drums are everybody's. Loops."""
    p = Piece('siege', 116, 4, 48, loop=True, tail=4, level=-18, room_=dict(sec=3., bright=3800, dark=210, early=.034, seed=46))
    a, b, c = 'Dm:4 Bb:2 C:2 ', 'Dm Bb F C Am Bb Gm Am Bb F/A Gm Dm/F Bb C Asus Am ', 'Dm:2 Bb:2 C:2 Am:2 '
    cs = chords(a + b + c + b)
    low_, x = [], 0
    for bars, root, pcs, bass in cs:
        for k in range(int(bars)):
            for at, d in ((0, .4), (.5, .4), (1.5, .4), (2.5, .4), (3, .9)):
                low_.append(Note((x + k) * 4 + at, d, 36 + bass % 12 if bass % 12 < 9 else 24 + bass % 12, '>' if at in (0, 2.5) else ''))
        x += int(bars)
    p.part('bassviol', low_, 0, .1, .35, 90)
    p.part('viol', move(low_, 0, 12), 0, -.3, .3, 86)
    p.part('tuba', basses(cs, 4, '4', 24), -4, 0, .5, 80, [(8, .7), (24, 1), (32, 1.1)])
    # out there
    call = 'r:4 | r:4 | A4:1.5 A4:.5 D5:2 | E5:1.5 E5:.5 A5:2 | r:4 | r:4 | F5:1.5 F5:.5 D5:2 | E5:3 r |'
    p.part('trumpet', seq(call, at=0, bar=4), -7, .6, .95, 84)
    p.part('trumpet', seq(call, at=24 * 4, bar=4), -4, .5, .85, 90)
    # in here
    T = 'A3:4 | D4:3 C4 | A3:3 F3 | E3:4 | E3:2 A3:2 | D4:2 F4:2 | G4:2 D4:2 | E4:4 | D4:3 F4 | C4:3 A3 | D4:2 Bb3:2 | A3:3 F3 | Bb3:2 D4:2 | E4:2 G4:2 | E4:2 D4:2 | C4:4 |'
    p.part('horn', seq(T, at=32, bar=4), 2, .3, .45, 90)
    p.part('ooh', pads(chords(b), 4, (50, 57, 62, 65), at=32), -7, 0, .7, 70, wide=.8)
    p.part('horn', seq(T, at=128, bar=4), 2, .3, .45, 96)
    p.part('strings', seq(T, at=128, bar=4, up=12), 2, -.2, .45, 94, wide=.7)
    p.part('trombone', seq(T, at=128, bar=4), -2, .2, .5, 86)
    p.part('aah', pads(chords(b), 4, (57, 62, 65, 69), at=128), -2, 0, .7, 88, wide=.8)
    p.part('trem', pads(chords(c), 4, (57, 62, 65, 69), at=96), -9, 0, .6, 62, [(24, .5), (31.9, 1.5), (32, 0)], wide=.8)
    p.drums({'B': 'big', 'D': 'tom'}, 'B..b..B. ..b.D.d.', 1, 0, .5)
    p.drums({'B': 'big'}, '....B... B...B.B.', -4, -.4, .8, bars=16, at=32)
    p.drums({'S': 'stick', 'L': 'log'}, 's.ss.s.s l.ss.s.s', -12, .35, .4, bars=40, at=8)
    p.drums({'A': 'anvil'}, 'A.......' * 3 + 'A..a....', -18, .5, .7, bars=16, at=32)
    p.drums({'C': 'crash'}, 'C' + '.' * 63, -14, -.3, .6, bars=40, at=8)
    return p


# ---------------------------------------------------------------- whose cloth is that: a few seconds for each house, as its people would announce it

@piece
def herald_crown():
    """Two horns on a wall, and the tune stopped where it always stops."""
    p = Piece('herald.crown', 84, 3, 3, tail=4, level=-19, room_=dict(sec=3.4, dark=210, seed=51)).pick()
    p.part('horn', seq('A3 | D4:2 C4 | A3:2 F3 | E3:3 |', bar=3), 2, .25, .45, 92)
    p.part('horn', seq('A3 | F4:2 E4 | C4:2 A3 | A3:3 |', bar=3), 0, -.25, .45, 88)
    p.part('bassviol', seq('D2:3 | F2:3 | A2:3 |', bar=3), -2, 0, .5, 80)
    p.part('strings', seq('D4+A4:3 | C4+A4:3 | A3+E4:3 |', bar=3), -6, 0, .6, 70, [(0, .6), (3, 1)], wide=.8)
    p.drums({'B': 'big'}, 'B.. ..b B..', -3, 0, .5, unit=1)
    return p


@piece
def herald_marrow():
    """The hammer comes down, twice, and men hum."""
    p = Piece('herald.marrow', 76, 5, 2, tail=4, level=-18.5, room_=dict(sec=3.2, dark=180, bright=3600, seed=52))
    p.drums({'H': 'hammer'}, 'H.... H....', 0, 0, .45, unit=1)
    p.drums({'B': 'big', 'D': 'tom'}, 'B..dD B....', 0, 0, .45, unit=1)
    p.part('tuba', seq('E2:2 F2 E2:2 | E2:5 |', bar=5), 0, 0, .4, 92)
    p.part('ooh', seq('E3:2 F3 E3:2 | E3:5 |', bar=5), 3, 0, .5, 92, wide=.7)
    p.part('trombone', seq('B2:5 | B2:5 |', bar=5), -4, .2, .5, 84)
    return p


@piece
def herald_fenn():
    """A reed over black water, and one pipe of the organ, from below."""
    p = Piece('herald.fenn', 72, 3, 3, tail=5, level=-20.5, room_=dict(sec=4.6, dark=240, bright=3000, early=.05, seed=53))
    p.part('reed', seq('D4:2 C#4 | D4:2 Bb3 | G3:3 |', bar=3), 3, .15, .4, 82)
    p.part('organ', seq('G2:9 |', bar=3), -4, 0, .7, 66)
    p.part('kit', [Note(0, 3, 0, 'pipe', .7)], -7, -.4, .85, 84)
    p.part('harp', seq('G3 Bb3 D4 | G4:3 | r:3 |', bar=3), -5, -.3, .5, 56)
    p.drums({'B': 'big'}, 'Bb. Bb. B..', -6, 0, .7, unit=1)
    return p


@piece
def herald_gilded():
    """Four trumpets, all of them perfect, nobody breathing."""
    p = Piece('herald.gilded', 104, 4, 3, tail=4, level=-18.5, room_=dict(sec=3.6, dark=220, bright=5600, seed=54))
    p.part('trumpet', seq('F4:1.5 F4:.5 C5:2 | D5:1.5 D5:.5 G5:2 | A5:4 |', bar=4), 1, -.25, .4, 94)
    p.part('trumpet', seq('C4:1.5 C4:.5 F4:2 | G4:1.5 G4:.5 D5:2 | C5:4 |', bar=4), 0, .25, .4, 90)
    p.part('aah', seq('r:8 | F4+A4+C5:4 |', bar=4), -3, 0, .7, 84, wide=.8)
    p.part('trombone', seq('F3:4 | G3:4 | F3:4 |', bar=4), -3, .1, .5, 84)
    p.part('harp', seq('r:8 | F4:.25 A4:.25 C5:.25 F5:.25 A5:3 |', bar=4), -4, 0, .5, 70)
    p.drums({'B': 'big', 'C': 'cym'}, 'B....... ........ B.......', -4, 0, .5)
    return p


@piece
def herald_leavings():
    """Somebody whistles in the wood, and from the other side somebody puts a hand on a drum."""
    p = Piece('herald.leavings', 108, 4, 3, tail=3.5, level=-20, room_=dict(sec=1.8, dark=260, seed=55))
    p.part('whistle', seq('E5:.5 A5:2 G5:.5 E5:1 | r:4 | r:4 |', bar=4), 0, -.5, .5, 70)
    p.part('fiddle', seq('r:4 | A4:.5 C5:.5 B4:.5 G4:.5 A4:2 | E4:4 |', bar=4), 2, .25, .25, 86)
    p.part('viol', seq('r:4 | A2:4 | A2+E3:4 |', bar=4), 0, -.1, .3, 80)
    p.part('lute', seq('r:4 | r:2 A3+E4:2 | A2+E3+A3:4 |', bar=4), -2, .35, .3, 76)
    p.drums({'D': 'dum', 'T': 'tak'}, '........ D.tT.tDt D.......', 0, 0, .25)
    return p


def check(p):
    """Finds notes a semitone apart that sound together for long enough to be a mistake."""
    ns = [(o.at, o.at + o.long * (.42 if "'" in o.how else 1), o.p, w[0]) for w in p.parts for o in w[1] if w[0] not in ('kit', 'trem', 'lute', 'harp', 'low', 'dulcimer') and o.p]
    ns.sort()
    seen = {}
    for i, a in enumerate(ns):
        for b in ns[i + 1:]:
            if b[0] >= a[1]:
                break
            over = min(a[1], b[1]) - b[0]
            if over > .55 and abs(a[2] - b[2]) in (1, 13, 11) and not (abs(a[2] - b[2]) == 11):
                seen.setdefault((int(b[0] // p.bar) + 1, tuple(sorted((a[3], b[3])))), []).append((round(b[0] % p.bar, 2), a[2], b[2], round(over, 2)))
    end = max(o.at + o.long for w in p.parts for o in w[1])
    print('%-16s %3d bars %6.1f s   last note ends at bar %.2f' % (p.name, p.bars, float(p.time(p.bars * p.bar)) + (0 if p.loop else p.tail), end / p.bar))
    for (b, who), l in sorted(seen.items()):
        print('    bar %d %s: %s' % (b, '/'.join(who), l[:3]))


Q = 0
# Hardly any of them has anything over eleven thousand; the two that are all morning light keep what they have.
RATE = dict(dawn=32000, freed=32000)


def again(name, wavs):
    """Only written out again, from the wav."""
    from make import OUT, slim
    x, _ = soundfile.read(os.path.join(wavs, 'music.' + name + '.wav'))
    slim(x, Q, os.path.join(OUT, 'music', name + '.ogg'), RATE.get(name, 24000))
    return '%-16s %.1f s %d kB' % (name, len(x) / SR, os.path.getsize(os.path.join(OUT, 'music', name + '.ogg')) // 1024)


def make(name, solo=None, wavs=None):
    p = PIECES[name]()
    x = p.mixdown(solo)
    from make import OUT, slim
    if wavs:
        soundfile.write(os.path.join(wavs, 'music.' + name + '.wav'), x, SR)
    if not solo:
        slim(x, Q, os.path.join(OUT, 'music', name + '.ogg'), RATE.get(name, 24000))
    return '%-16s %.1f s  %.1f LUFS  peak %.1f  %s kB   ' % (name, len(x) / SR, lufs(x), 20 * np.log10(np.abs(x).max()), os.path.getsize(os.path.join(OUT, 'music', name + '.ogg')) // 1024 if not solo else '-') + '  '.join('%s %s' % (k, ','.join('%.0f' % v for v in w)) for k, w in p.weigh.items())


if __name__ == '__main__':
    from concurrent.futures import ProcessPoolExecutor
    a = sys.argv[1:]
    only, twice = '-c' in a, '-e' in a
    if twice:
        a.remove('-e')
    if only:
        a.remove('-c')
    solo = None
    if '-s' in a:
        i = a.index('-s'); solo = a[i + 1].split(','); del a[i:i + 2]
    wavs = os.environ.get('WAVS')
    names = a or list(PIECES)
    if only:
        for k in names:
            check(PIECES[k]())
    elif twice:
        for k in names:
            print(again(k, wavs), flush=True)
    else:
        with ProcessPoolExecutor(int(os.environ.get('J', 2))) as pool:
            for l in pool.map(make, names, [solo] * len(names), [wavs] * len(names)):
                print(l, flush=True)
        from make import listing
        listing()
