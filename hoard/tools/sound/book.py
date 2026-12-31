"""The list of every sound: who makes it, how many takes, how loud, for which ears."""
import zlib
import numpy as np

SOUNDS = {}


class Sound:
    def __init__(self, name, make, takes, level, ears, kind, ceil, loop, stream, note):
        self.name, self.make, self.takes, self.level, self.ears, self.kind, self.ceil, self.loop, self.stream, self.note = name, make, takes, level, ears, kind, ceil, loop, stream, note

    def take(self, i):
        return self.make(np.random.default_rng(zlib.crc32(('%s %d' % (self.name, i)).encode())), i)


def sound(name, takes=1, level=-18., ears='world', kind='player', ceil=-1., loop=False, stream=False, note=None):
    """ears: 'world' is one channel, placed by the game; 'near' two channels in our own head; 'both' makes each of them."""
    def put(make):
        SOUNDS[name] = Sound(name, make, takes, level, ears, kind, ceil, loop, stream, note or (make.__doc__ or '').strip())
        return make
    return put
