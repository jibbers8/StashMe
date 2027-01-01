package com.hoard.rpg;

/** The powers of the country: what they are called, what hangs over their gates and what they say under it. Whoever needs a name, a colour or an emblem has it from here. */
public enum House {
    CROWN("The Crown", "Highwick", "We keep a light", 0x1F2F5E, 0xE2B04A, 0xF4E3B0,
            "....#....", "...##....", "...###...", "....#....", "...ooo...", "...ooo...", "...ooo...", "..ooooo..", ".ooooooo."),
    MARROW("House Marrow", "Kilnhall", "Kneel and be warm", 0x1C1A1E, 0xE9E4DA, 0xB8432A,
            ".ooooooo.", ".ooooooo.", ".ooooooo.", "....o....", "....o....", "....o....", "....o....", "..##o##..", ".#######."),
    FENN("House Fenn", "the Sallows", "Nobody is turned away", 0x24463B, 0xC3CDD0, 0x6E9A8A,
            "...oooo..", "..oo..o#.", "..oo.....", "...oo....", "....oo...", ".....oo..", ".oo..oo..", ".ooooo...", "..ooo...."),
    GILDED("The Gilded", "the Westering", "It need not end", 0xEDE4D0, 0xD9A02E, 0xB87318,
            ".........", "...ooo...", "..ooooo..", ".ooooooo.", ".ooooooo.", "#########", ".........", "#########", "........."),
    LEAVINGS("The Leavings", "the Rustwood", "What was left", 0x7E3A22, 0xCDB891, 0x3C2A22,
            ".oo...oo.", "oooo.oooo", "ooo###ooo", "o.o###o.o", "o.o###o.o", "..o###o..", "..o###o..", "..oo#oo..", "..o...o..");

    public final String name, seat, words;
    /** The cloth, what is sewn on it, and its second colour. */
    public final int field, charge, trim;
    /** The emblem, nine by nine: o in the colour of the charge, # in the trim. */
    public final String[] arms;

    House(String name, String seat, String words, int field, int charge, int trim, String... arms) {
        this.name = name;
        this.seat = seat;
        this.words = words;
        this.field = field;
        this.charge = charge;
        this.trim = trim;
        this.arms = arms;
    }

    /** Whose a foe is, by its kind, or null. */
    public static House of(String kind) {
        if (kind.equals("sorrel") || kind.startsWith("leaving")) return LEAVINGS;
        if (kind.equals("hald") || kind.equals("kiln") || kind.startsWith("marrow")) return MARROW;
        if (kind.equals("fenn") || kind.equals("dirge") || kind.startsWith("fenn ")) return FENN;
        if (kind.equals("amaranth") || kind.equals("vesper") || kind.startsWith("gilded") || kind.equals("sun cultist")) return GILDED;
        return kind.equals("orla") || kind.startsWith("crown") ? CROWN : null;
    }
}
