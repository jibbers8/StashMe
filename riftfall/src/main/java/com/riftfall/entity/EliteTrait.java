package com.riftfall.entity;

public enum EliteTrait {
    VAMPIRIC("Vampiric", 0xC23B3B),
    MOLTEN("Molten", 0xE8743B),
    SWIFT("Swift", 0xE9CF5B),
    SHIELDED("Shielded", 0x8FC2AE),
    SPLITTING("Splitting", 0x9DB85F),
    FRIGID("Frigid", 0x9CCBD9),
    PHASING("Phasing", 0x8A7BB0),
    BRUTAL("Brutal", 0xD08A3C);

    public final String label;
    public final int color;

    EliteTrait(String label, int color) {
        this.label = label;
        this.color = color;
    }
}
