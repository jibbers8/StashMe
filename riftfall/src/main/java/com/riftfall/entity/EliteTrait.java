package com.riftfall.entity;

public enum EliteTrait {
    VAMPIRIC("Parasitic", 0xE0504A, "heals when it hits you"),
    MOLTEN("Overheated", 0xF0A030, "leaves fire behind it"),
    SWIFT("Express", 0xE9E05B, "much faster"),
    SHIELDED("Insulated", 0xB2DCC4, "has a shield to break first"),
    SPLITTING("Budding", 0xA4CC24, "splits in two when it dies"),
    FRIGID("Refrigerated", 0x8FD0E0, "slows you down when it is near"),
    PHASING("Drifting", 0xB48FE0, "vanishes, and turns up beside you"),
    BRUTAL("Overgrown", 0xC09A62, "hits much harder");

    public final String label;
    public final int color;
    /** What it means for whoever has to fight it, to follow its name and a colon. */
    public final String rule;

    EliteTrait(String label, int color, String rule) {
        this.label = label;
        this.color = color;
        this.rule = rule;
    }
}
