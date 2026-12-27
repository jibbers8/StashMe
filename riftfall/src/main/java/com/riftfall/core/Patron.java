package com.riftfall.core;

/**
 * The six systems that keep the city alive, each run by a department that has been left alone with it too long.
 * Their notes are pentatonic, so any set of them sounds in tune together.
 */
public enum Patron {
    EMBER("Solar", "Daylight Services", 0xF0A030, 1.0f, "Burns: stack them high, spend them, or let them spread.",
            "You asked for somewhere sunny. Please hold still."),
    FROST("Coolant", "Climate Comfort", 0x8FD0E0, 1.1225f, "Chills and Freezes: hold them still, then break them.",
            "Everyone in this building is now a pleasant four degrees."),
    STORM("Current", "Power and Lighting", 0xE9E05B, 1.2599f, "Lightning: more of it, further, from faster hits.",
            "If your hair is standing up, you are connected."),
    BLOOD("Sap", "Public Health", 0xD03A3A, 1.4983f, "Bleeds and healing: take it out of them, or out of yourself.",
            "Thank you for donating. You were asleep."),
    VOID("Spore", "Community Outreach", 0x9A7BC8, 1.6818f, "Crits and Hexes: one large blow, well prepared.",
            "We have already been in touch. Breathe normally."),
    STONE("Bark", "Structural Repairs", 0xA98A5C, .5f, "Armor and shields: stand still and be hit by it.",
            "The last man to lean on this wall is holding it up.");

    /** The system's name. */
    public final String godName;
    /** The department that answers for it. */
    public final String epithet;
    public final int color;
    /** What it deals in, in one line. */
    public final String trade;
    /** Playback rate that gives this system its own note. */
    public final float pitch;
    public final String quote;

    Patron(String godName, String epithet, int color, float pitch, String trade, String quote) {
        this.godName = godName;
        this.epithet = epithet;
        this.color = color;
        this.pitch = pitch;
        this.trade = trade;
        this.quote = quote;
    }
}
