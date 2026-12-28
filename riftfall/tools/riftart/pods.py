"""What hangs on the Seedling: a case for each kind of thing that can be grown, with a dark window in it where the game puts
pictures of what is inside. Across, in the order
of CASES in com.riftfall.client.Draw, the first of which is also for any kind that has none of its own; down, how far along: a dry husk, one that is alive
but shut, one that is ripe, and one that has opened.
"""
import math

from PIL import Image

from .common import INK, Canvas, clamp, mix, pick, ramp

W, H = 44, 34
CX, CY = 21.5, 16.5
HUSK = ramp("#171411", "#26211b", "#373026", "#4a4133", "#5d5342", "#726753")
GREEN = ramp("#12241a", "#1c3a26", "#2c5832", "#43793a", "#68a045", "#9cc75a", "#cfe88c")
SAP = ramp("#4a240a", "#8a440c", "#c9720f", "#f09a22", "#fbb03a", "#ffd87c", "#fff6d2")
RED = ramp("#3a0f10", "#651a1a", "#982a26", "#c94a38", "#e8745a", "#ffab86", "#ffd9bd")
KRAFT = ramp("#33231a", "#5a4129", "#8a6538", "#b48a50", "#d2ab6c", "#ead09a", "#fff0cc")
BULB = ramp("#2b1a2a", "#4d2d45", "#7c4766", "#a96a86", "#cf96a6", "#efc6c4", "#fff0e6")
COPPER = ramp("#33180f", "#5f3522", "#8a4d2f", "#b06c40", "#d29058", "#f2bd86", "#ffe2bc")
# What is behind the window: nothing, something growing, and somebody home.
WELLS = ramp("#0b0a08", "#100f0c", "#161410", "#1d1a15"), ramp("#080d0b", "#0c1512", "#111d19", "#182822"), ramp("#0a120e", "#10201a", "#182f26", "#214034"), ramp("#3a240c", "#5c3b14", "#83561d", "#a87428")


def lit(x, y):
    return clamp(.62 - (x - CX) / 60 - (y - CY) / 34)


def case(c, f, outer, inner, cols, edge=None):
    """A shell with a window cut in it, lit from the top left on the outside and from the bottom right on the inside of the cut."""
    for y in range(H):
        for x in range(W):
            if not outer(x, y):
                continue
            if inner(x, y):
                top = not inner(x, y - 1) or not inner(x - 1, y)
                c.set(x, y, INK if top else pick(WELLS[f], .1 + (y - CY + 11) / 28))
                continue
            rim = not (outer(x - 1, y) and outer(x, y - 1))
            low = not (outer(x + 1, y) and outer(x, y + 1))
            lip = inner(x - 1, y) or inner(x, y - 1)
            t = lit(x, y) + (.16 if rim else 0) - (.24 if low else 0) - (.1 if lip else 0)
            c.set(x, y, edge if edge and (inner(x + 1, y) or inner(x, y + 1) or lip) else pick(cols, clamp(t)))


def leaf(c, x, y, deg, length, cols, fat=.34):
    a = math.radians(deg)
    ux, uy = math.cos(a), math.sin(a)
    for yy in range(H):
        for xx in range(W):
            u, v = (xx - x) * ux + (yy - y) * uy, -(xx - x) * uy + (yy - y) * ux
            if 0 <= u <= length and abs(v) <= length * fat * math.sin(math.pi * (u / length) ** .8) + .35:
                side = v * (1 if ux > 0 else -1)
                c.set(xx, yy, cols[2] if abs(v) < .5 and u < length * .8 else cols[-2] if side < 0 and u > length * .35 else cols[-3] if side < 0 else cols[3])


def box(x0, y0, x1, y1, r):
    """A rectangle with its corners taken off."""
    return lambda x, y: x0 <= x <= x1 and y0 <= y <= y1 and min(x - x0, x1 - x) + min(y - y0, y1 - y) >= r


def egg(cx, cy, rx, ry, p=2.0):
    return lambda x, y: abs((x - cx) / rx) ** p + abs((y - cy) / ry) ** p <= 1


def tool(c, f):
    """A bean pod, long enough for a handle."""
    cols = (HUSK, GREEN, GREEN, GREEN)[f]
    grow = 0 if f < 2 else 1
    if f == 3:
        leaf(c, 10, 5, 205, 10, GREEN)
        leaf(c, 33, 28, 25, 10, GREEN)
    body = lambda x, y: abs(y - CY + (x - CX) * .12) <= (13.4 + grow) * max(0, 1 - abs((x - CX) / 21.6) ** 3.1) ** .62
    well = lambda x, y: abs(y - CY + (x - CX) * .12) <= 10.4 * max(0, 1 - abs((x - CX) / 18.2) ** 3.2) ** .62
    case(c, f, body, well, cols, (None, None, SAP[4], GREEN[6])[f])
    # The bumps down its back where the beans would be.
    for i in range(5):
        x = 9 + i * 6
        for d in range(3):
            y = next((v for v in range(H) if body(x + d, v)), None)
            if y is not None:
                c.set(x + d, y - 1, cols[-1 if d == 0 else -2])


def skills(c, f):
    """Two leaves off one stalk, cupped, because there are always two."""
    cols = (HUSK, GREEN, GREEN, GREEN)[f]
    for s in (-1, 1):
        cx = CX + s * 10.7

        def body(x, y, cx=cx, s=s):
            # Round at the stalk and drawn out to a point at the top outside corner.
            u, v = (x - cx) * s, y - 17
            return egg(cx, 17, 10.6, 12.4, 2.7)(x, y) or 0 <= u + 1 <= 13 and -17 <= v <= -4 and u * 1.1 - 13.5 <= v + 14.5 and v + 17 >= (12.5 - u) * .9
        case(c, f, body, egg(cx, 16.6, 8.7, 9.2, 4), cols, (None, None, SAP[4], GREEN[6])[f])
        # Veins, where there is enough leaf to have them.
        for k in range(4):
            c.set(int(round(cx + s * (8.4 + k * .7))), 7 - k, cols[1])
            c.set(int(round(cx - s * (k * 1.9 - 1))), 27 + (k < 2), cols[1])
    for y in range(6, 33):
        c.set(21, y, cols[3 if y % 7 else 4]).set(22, y, cols[1])


def grafts(c, f):
    """A flower wide enough to read by. The petals are what tells one that is open from one that is not."""
    red = (HUSK, RED, RED, RED)[f]
    out = (3, 3.5, 4.5, 5)[f]
    n = 14
    for ring in ((1, 0) if f == 3 else (0,)):
        for i in range(n):
            a = 2 * math.pi * (i + .5 * ring) / n
            ex, ey = CX + math.cos(a) * 14.5, CY + math.sin(a) * 9.5
            deg = math.degrees(math.atan2(math.sin(a) * 1.5, math.cos(a)))
            cols = GREEN if f in (1, 2) and i % 2 else red
            leaf(c, ex, ey, deg, out + (1 if ring else 0) + 2, [mix(k, INK, .35) for k in cols] if ring else cols, .5)
    case(c, f, egg(CX, CY, 17.4, 13, 2.8), egg(CX, CY, 16, 11.6, 3.2), (HUSK, GREEN, GREEN, SAP)[f], (None, None, SAP[4], SAP[5])[f])


def property_(c, f):
    """A luggage label on a string."""
    cols = (HUSK, KRAFT, KRAFT, KRAFT)[f]
    body = lambda x, y: box(2, 4, 41, 30, 4)(x, y)
    case(c, f, body, box(4, 7, 39, 28, 3), cols, (None, None, SAP[4], KRAFT[6])[f])
    # The eyelet, and what it is tied up with.
    for x in range(18, 26):
        for y in range(1, 7):
            if egg(21.5, 4, 3.6, 3, 2)(x, y):
                c.set(x, y, cols[4] if y < 4 else cols[2])
    c.rect(21, 3, 22, 4, INK)
    string = HUSK[4] if f == 0 else RED[4]
    for y in range(0, 4):
        c.set(21 - (y == 0), y, string).set(22 + (y == 0), y, mix(string, INK, .3))
    if f == 3:
        # Stamped.
        for x, y in ((36, 26), (37, 25), (38, 24), (35, 27), (38, 26), (36, 24)):
            c.set(x, y, RED[4])
        leaf(c, 5, 27, 150, 7, GREEN)


def help_(c, f):
    """A bulb: small, and keeps."""
    cols = (HUSK, BULB, BULB, BULB)[f]
    if f:
        for deg, n in ((-90, 9), (-60, 8), (-120, 8)) if f == 3 else ((-90, 6),):
            leaf(c, CX, 6, deg, n, GREEN, .22)
    else:
        c.rect(21, 1, 22, 5, HUSK[3])
    body = lambda x, y: egg(CX, 17.5, 14.2, 12.2, 2.3)(x, y) or abs(x - CX) <= 3 + (y - 3) * .9 and 3 <= y < 9
    case(c, f, body, egg(CX, 17.5, 11.4, 10.2, 2.8), cols, (None, None, SAP[4], BULB[6])[f])
    for i, x in enumerate((15, 18, 21, 24, 27)):
        for y in range(29, 31 + (i * 5) % 3):
            c.set(x + (y - 29) * (1 if x > 21 else -1) // 2, y, cols[3])


def places(c, f):
    """A doorway, with something coming through round the edges."""
    cols = (HUSK, COPPER, COPPER, COPPER)[f]
    arch = lambda r, y0, y1: lambda x, y: abs(x - CX) <= r and y <= y1 and (y >= y0 + r * .62 or ((x - CX) / r) ** 2 + ((y - y0 - r * .62) / (r * .62)) ** 2 <= 1)
    case(c, f, arch(15.5, 2, 31), arch(12.4, 5.4, 28), cols, (None, None, SAP[4], SAP[5])[f])
    # The step, and the stones it stands on.
    for x in range(4, 40):
        for y in range(29, 32):
            c.set(x, y, cols[(4, 3, 1)[y - 29] - (x % 9 == 4)])
    if f == 0:
        return
    for x, y, deg, n in ((7, 26, 215, 6), (6, 19, 160, 6), (8, 11, 200, 6), (36, 24, -25, 6), (36, 16, 20, 6)) + (((13, 5, 220, 7), (31, 5, -45, 7), (22, 3, -80, 5)) if f == 3 else ()):
        leaf(c, x, y, deg, n, GREEN, .42)


# By name, and in the order they are in on the sheet.
CASES = {"HELP": help_, "TOOL": tool, "SKILLS": skills, "GRAFTS": grafts, "PROPERTY": property_, "PLACES": places}


def pods():
    im = Image.new("RGBA", (W * len(CASES), H * 4), (0, 0, 0, 0))
    for i, fn in enumerate(CASES.values()):
        for f in range(4):
            c = Canvas(W, H)
            fn(c, f)
            c.outline(INK)
            im.paste(c.image(), (i * W, f * H))
    return im
