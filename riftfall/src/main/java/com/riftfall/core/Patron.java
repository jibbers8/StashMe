package com.riftfall.core;

/** The six bells. Their notes are pentatonic, so any set of them sounds in tune together. */
public enum Patron {
    EMBER("Kate", "the Curfew Bell", 0xE8743B, 1.0f, "Cover your fires, I said. Nobody covered their fires."),
    FROST("Old Wen", "the Passing Bell", 0x9CCBD9, 1.1225f, "Nine strokes for a man. Hold still while I count."),
    STORM("Fulgar", "the Storm Bell", 0xE9CF5B, 1.2599f, "They hung me highest so it would hit me first."),
    BLOOD("Tocsin", "the Alarm Bell", 0xC23B3B, 1.4983f, "No one has ever rung me for good news."),
    VOID("Dumb Mary", "the Muffled Bell", 0x8A7BB0, 1.6818f, "They wrapped my tongue for the funeral. They never came back."),
    STONE("Harrow", "the Tenor", 0xB39B74, .5f, "I am the lowest note there is. Stand on me.");

    public final String godName;
    public final String epithet;
    public final int color;
    /** Playback rate of the bell sample that gives this bell's note. */
    public final float pitch;
    public final String quote;

    Patron(String godName, String epithet, int color, float pitch, String quote) {
        this.godName = godName;
        this.epithet = epithet;
        this.color = color;
        this.pitch = pitch;
        this.quote = quote;
    }
}
