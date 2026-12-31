"""sheet.py out.png scale name...: tiles side by side, each repeated so that its joins show."""
import sys
from pix import *
o, k, names = sys.argv[1], int(sys.argv[2]), sys.argv[3:]
ims = []
for n in names:
    i = Image.open(OUT + n + '.png').convert('RGBA')
    b = Image.new('RGBA', (64, 64), (70, 90, 120, 255))
    if i.width == 16 and i.height > 16: i = i.crop((0, 0, 16, 16))
    for y in range(0, 64, i.height):
        for x in range(0, 64, i.width): b.alpha_composite(i, (x, y))
    ims.append(b.resize((64 * k, 64 * k), 0))
c = min(len(ims), 1900 // (64 * k + 6)); s = Image.new('RGB', (c * (64 * k + 6), -(-len(ims) // c) * (64 * k + 6)))
for i, m in enumerate(ims): s.paste(m.convert('RGB'), (i % c * (64 * k + 6), i // c * (64 * k + 6)))
s.save(o)
