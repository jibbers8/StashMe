package com.hoard.rpg;

/**
 * The powers of the country: what they are called, what hangs over their gates and what they say under it. Whoever needs a name, a colour or an
 * emblem has it from here. Small things (a shield, a chest, a page) wear {@link #arms}; whatever is cloth and hangs is cut by {@link #cloth}, each to
 * a shape of its own, so that one knows it by its outline before one can see what is on it.
 */
public enum House {
    CROWN("The Crown", "Highwick", "We keep a light", 0x1F2F5E, 0xE2B04A, 0xF4E3B0, new String[]{
            "....#....", "...##....", "...###...", "....#....", "...ooo...", "...ooo...", "...ooo...", "..ooooo..", ".ooooooo."},
            ".......#.......",
            "......##.......",
            "......###......",
            ".....####......",
            ".....#####.....",
            "....##o###.....",
            "....##oo##.....",
            "....##oo##.....",
            ".....#oo#......",
            "......kk.......",
            ".....OOooc.....",
            ".....Oooocc....",
            "....OOooocc....",
            "....OOooc......",
            ".....Ooooc.....",
            ".....Ooooc.....",
            ".....Ooooc.....",
            "...OOOooooccc..",
            "..Ooooooooooc..",
            "...ccccccccc..."),
    MARROW("House Marrow", "Kilnhall", "Kneel and be warm", 0x1C1A1E, 0xE9E4DA, 0xB8432A, new String[]{
            ".ooooooo.", ".ooooooo.", ".ooooooo.", "....o....", "....o....", "....o....", "....o....", "....o....", "...ooo..."},
            "..OOOOOOOOOOO..",
            ".OOoooooooooco.",
            ".Ooooooooooocc.",
            ".Ooooooooooocc.",
            ".Ooooooooooocc.",
            ".Ooooooooooocc.",
            ".ooooooooooccc.",
            "..ccccccccccc..",
            "......OoC......",
            "......ttt......",
            "......OoC......",
            "......OoC......",
            "......ttt......",
            "......OoC......",
            "......OoC......",
            "......OoC......",
            ".....OOooC.....",
            ".....OoooC....."),
    FENN("House Fenn", "the Sallows", "Nobody is turned away", 0x24463B, 0xC3CDD0, 0x6E9A8A, new String[]{
            ".oooo....", "oooooo...", "ooo.ooo..", "....ooo..", "..oooo...", ".ooo.....", ".oooo....", "...oooo..", "....oo..."},
            "....OOOO.......",
            "..OOOooooO.....",
            ".OOokooooooc...",
            ".OOoooccoooc...",
            "..ccc...Ooooc..",
            ".........Oooc..",
            "........OOooc..",
            "......OOoooc#..",
            "....OOoooocc#..",
            "...OOooooc.##..",
            "...Ooooc.##....",
            "...Ooooc.#.....",
            "...OOooooc.....",
            "....OOooooc....",
            "......OOoooc...",
            "........OOooc..",
            ".........Oooc..",
            "........OOoc...",
            "......OOoc.....",
            ".....Ooc......."),
    GILDED("The Gilded", "the Westering", "It need not end", 0xEDE4D0, 0xD9A02E, 0xB87318, new String[]{
            ".........", "...ooo...", "..ooooo..", ".ooooooo.", ".ooooooo.", "#########", ".........", ".#######.", "........."},
            ".....OOOOO.....",
            "...OOOooooOo...",
            "..OOooooooooo..",
            "..Ooooooooooo..",
            ".OOooooooooooo.",
            ".Ooooooooooooo.",
            ".Ooooooooooooo.",
            ".ooooooooooooo.",
            "...............",
            ".#############.",
            "...............",
            "...#########...",
            "...............",
            ".....#####....."),
    LEAVINGS("The Leavings", "the Rustwood", "What was left", 0x7E3A22, 0xCDB891, 0x3C2A22, new String[]{
            "..oo#oo..", "oooo#oooo", "ooooooooo", "oo.ooo.oo", "oo.ooo.oo", "...o#o...", "..oo#oo..", "..oo.oo..", "..o...o.."},
            "....OO...Oo....",
            "...OOO###ooo...",
            "..OOooo#oooooc.",
            ".OOOooo#oooooc.",
            ".OOoooo#ooooocc",
            ".OOooootoooo.oc",
            ".Oo.Ooototoo.oc",
            ".Oo.Oooo.ooo.oc",
            ".Oo.Ottt.tto.oc",
            ".Oo.Oooo.ooo.oc",
            ".tt.Oooo.ooo.tt",
            ".kk.Oooo.ooo.kk",
            "....Otttoooo...",
            "....Oooo.ooc...",
            "...OOooo.oooc..",
            "...Ooooo.oooc..",
            "...OOoo...ooc..",
            "...O.oc...o.c.."),
    /** Nobody's, until somebody takes the high seat whom a dragon has woken for. Not one of the five. */
    OURS("The Evening's Heir", "wherever we are", "Somebody had to", 0xA8362C, 0xE8C070, 0x5E1A1C, new String[]{
            "o...o...o", "oo.oo..oo", "ooooooooo", "oo.ooo.oo", "o..ooo..o", "...ooo...", "....oo...", "..o..oo..", "..ooooo.."},
            "O......O......c",
            "OO....OOo....cc",
            "OoO...Oko...ocO",
            "OooO.OOoo..oocc",
            "OoooOOooooooocc",
            "Ooo.OOooooo.occ",
            "Oo...Ooooo...oc",
            "Oo...Ooooo...oc",
            "O....Ooooc....c",
            ".....OoooC.....",
            "......Oooc.....",
            "......Ooocc....",
            ".......Ooooc...",
            "....c...cooc...",
            "....cc.ccoc....",
            ".....cccc......");

    public final String name, seat, words;
    /** The cloth, what is sewn on it, and its second colour. */
    public final int field, charge, trim;
    /** The emblem, nine by nine: o in the colour of the charge, # in the trim. */
    public final String[] arms;
    /** The same as somebody sewed it who had room: fifteen across. O and c are the light and the dark side of the charge, t the trim's dark one, k the dark of the cloth. */
    public final String[] device;

    House(String name, String seat, String words, int field, int charge, int trim, String[] arms, String... device) {
        this.name = name;
        this.seat = seat;
        this.words = words;
        this.field = field;
        this.charge = charge;
        this.trim = trim;
        this.arms = arms;
        this.device = device;
    }

    /** Whose a foe is, by its kind, or null. */
    public static House of(String kind) {
        if (kind.equals("sorrel") || kind.startsWith("leaving")) return LEAVINGS;
        if (kind.equals("hald") || kind.equals("kiln") || kind.startsWith("marrow")) return MARROW;
        if (kind.equals("fenn") || kind.equals("dirge") || kind.startsWith("fenn ")) return FENN;
        if (kind.equals("amaranth") || kind.equals("vesper") || kind.startsWith("gilded") || kind.equals("sun cultist")) return GILDED;
        return kind.equals("orla") || kind.startsWith("crown") ? CROWN : null;
    }

    // ---- cut and sewn

    private static int tone(int c, double k) {
        int r = 0;
        for (int s = 0; s < 24; s += 8) r |= Math.max(0, Math.min(255, (int) Math.round((c >> s & 255) * k))) << s;
        return 0xFF000000 | r;
    }

    /** What one letter of an emblem stands for, or 0 for bare cloth. */
    public int ink(char m) {
        switch (m) {
            case 'o': return tone(charge, 1);
            case 'O': return tone(charge, this == MARROW || this == GILDED ? 1.08 : 1.16);
            case 'c': case 'C': return tone(charge, .74);
            case '#': return tone(trim, 1);
            case 't': return tone(trim, this == MARROW ? 1 : .8);
            case 'k': return tone(field, .5);
            default: return 0;
        }
    }

    /** How many pixels of a cloth so high hang below this column: each house cuts its foot its own way. */
    private int foot(int x, int wide, int high) {
        double m = (wide - 1) / 2., off = Math.abs(x - m) / Math.max(1, m);
        switch (this) {
            case CROWN: case OURS: return (int) Math.round((1 - off) * high * .2); // two tails
            case FENN: return (int) Math.round(off * off * high * .3); // runs down to a drop
            case LEAVINGS: return (x * 7919 >> 3 & 3) * Math.max(1, high / 34) + (x % 5 == 3 ? high / 10 : 0) + (x > wide * .7 ? high / 12 : 0); // torn
            default: return 0;
        }
    }

    /** The cloth of this house, so many pixels wide and high, from its pole down: whole colours, row by row, and 0 where there is none. For a banner at least sixteen wide. */
    public int[] cloth(int wide, int high) {
        int[] p = new int[wide * high];
        int edge = Math.max(1, wide / 14);
        for (int y = 0; y < high; y++) for (int x = 0; x < wide; x++) {
            int left = high - foot(x, wide, high) - y;
            if (left <= 0) continue;
            int in = Math.min(x, wide - 1 - x);
            // Woven: every other thread a shade off, and darker to the foot, where the weather gets at it.
            double weave = ((x + y & 1) == 0 ? 1 : .955) * (1.04 - .14 * y / high);
            int c = tone(field, weave);
            switch (this) {
                case CROWN: case OURS:
                    if (in < edge || left <= edge) c = tone(charge, weave * .95);
                    else if (in == edge || left == edge + 1) c = tone(field, .62);
                    break;
                case MARROW: {
                    // Embers under the black, with teeth of fire between the two.
                    int per = Math.max(4, wide / 4), tooth = Math.abs(x % per - per / 2) * 2, line = (int) (high * .7) + tooth;
                    if (y > line) c = tone(trim, weave * (y > line + high / 14 ? 1 : 1.35));
                    if (left <= Math.max(1, edge - 1)) c = tone(0x0F0D10, 1);
                    break;
                }
                case FENN: {
                    double w = Math.sin(x * 6.283 / Math.max(6, wide / 2.)) * edge * .9;
                    for (double k = .76; k < .95; k += .09) if (Math.abs(y - high * k - w) < edge * .5) c = tone(trim, weave * .9);
                    if (y > high * .8) c = tone(c, .84);
                    if (in < Math.max(1, edge / 2)) c = tone(trim, weave * .8);
                    break;
                }
                case GILDED:
                    if (in < edge || left <= edge * 2 && left > edge) c = tone(charge, weave);
                    else if (left <= edge) c = x / edge % 2 == 0 ? tone(trim, 1) : 0;
                    break;
                default:
                    // Patched with what there was.
                    if (x > wide * .62 && x < wide * .95 && y > high * .68 && y < high * .82) c = tone(0x5A4636, weave);
                    if (x > wide * .04 && x < wide * .24 && y > high * .08 && y < high * .2) c = tone(0x93502C, weave);
                    // The corner is turned over, and that is the inside of it.
                    if (x + (high - y) * .5 < wide * .34 && y < high * .96) c = tone(charge, weave * .82);
            }
            p[y * wide + x] = c;
        }
        // What is sewn on it: as large as whole pixels let it be.
        boolean small = wide < 16;
        String[] a = small ? arms : device;
        int n = small ? 9 : 15, k = Math.max(1, (wide - (small ? 2 : 1)) / n), x0 = (wide - n * k + 1) / 2, y0 = Math.max(edge + 1, (int) ((high * (this == GILDED ? .78 : .72) - a.length * k) / 2) + edge);
        for (int j = 0; j < a.length * k; j++) for (int i = 0; i < n * k; i++) {
            int c = ink(a[j / k].charAt(i / k)), at = (y0 + j) * wide + x0 + i;
            if (c != 0 && y0 + j < high && p[at] != 0) p[at] = tone(c, (i + j & 1) == 0 ? 1 : .97);
            // A dark thread round it on the lower side, which is what makes it lie on the cloth.
            else if (c == 0 && !small && k > 1 && j >= 1 && i >= 1 && y0 + j < high && p[at] != 0 && ink(a[(j - 1) / k].charAt((i - 1) / k)) != 0) p[at] = tone(p[at], .6);
        }
        return p;
    }

    /** The same flying from a mast: its left side is the mast, and it is half as high as it is wide, or less. */
    public int[] flag(int wide, int high) {
        int[] p = new int[wide * high];
        for (int y = 0; y < high; y++) for (int x = 0; x < wide; x++) {
            double out = x / (double) wide, m = Math.abs(y - (high - 1) / 2.) / (high / 2.);
            // Narrower to the end, and cut each in its own way.
            double edge = this == FENN ? 1 - out * out * .9 : this == GILDED ? 1 : 1 - out * .35;
            if (m > edge) continue;
            if ((this == CROWN || this == OURS) && out > .78 + .2 * m) continue;
            if (this == LEAVINGS && out > .8 + (y * 7919 >> 4 & 3) * .06) continue;
            double weave = ((x + y & 1) == 0 ? 1 : .955) * (1.02 - .1 * out);
            int c = tone(field, weave);
            if (this == MARROW && out > .58 + Math.abs(y % 6 - 3) * .03) c = tone(trim, weave);
            if (this == FENN && Math.abs(y - high / 2. - Math.sin(x * .55) * 1.6) < .8 && out > .5) c = tone(trim, weave);
            if ((this == CROWN || this == OURS || this == GILDED) && m > edge - 2.2 / high * 2) c = tone(charge, weave);
            if (this == LEAVINGS && out > .5 && out < .66 && y > high * .5) c = tone(charge, weave * .8);
            p[y * wide + x] = c;
        }
        for (int j = 0; j < 9; j++) for (int i = 0; i < 9; i++) {
            int c = ink(arms[j].charAt(i)), k = Math.max(1, (high - 3) / 9), x0 = 2 + wide / 16, y0 = (high - 9 * k) / 2;
            if (c != 0) for (int a = 0; a < k * k; a++) p[(y0 + j * k + a / k) * wide + x0 + i * k + a % k] = c;
        }
        return p;
    }
}
