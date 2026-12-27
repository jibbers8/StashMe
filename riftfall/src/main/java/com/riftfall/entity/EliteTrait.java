package com.riftfall.entity;

public enum EliteTrait {
    VAMPIRIC("Vampiric", 0xE0304A),
    MOLTEN("Molten", 0xFF6B2C),
    SWIFT("Swift", 0xFFE74A),
    SHIELDED("Shielded", 0x5AA9FF),
    SPLITTING("Splitting", 0x57D04A),
    FRIGID("Frigid", 0x7FE3FF),
    PHASING("Phasing", 0x8A7BB0),
    BRUTAL("Brutal", 0xFF9A2E);

    public final String label;
    public final int color;

    EliteTrait(String label, int color) {
        this.label = label;
        this.color = color;
    }
}
