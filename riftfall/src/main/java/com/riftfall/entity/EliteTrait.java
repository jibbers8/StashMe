package com.riftfall.entity;

public enum EliteTrait {
    VAMPIRIC("Parasitic", 0xE0504A),
    MOLTEN("Overheated", 0xF0A030),
    SWIFT("Express", 0xE9E05B),
    SHIELDED("Insulated", 0xB2DCC4),
    SPLITTING("Budding", 0xA4CC24),
    FRIGID("Refrigerated", 0x8FD0E0),
    PHASING("Drifting", 0xB48FE0),
    BRUTAL("Overgrown", 0xC09A62);

    public final String label;
    public final int color;

    EliteTrait(String label, int color) {
        this.label = label;
        this.color = color;
    }
}
