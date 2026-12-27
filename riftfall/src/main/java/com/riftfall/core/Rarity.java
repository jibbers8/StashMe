package com.riftfall.core;

/** Their colours keep clear of the six systems', so that a colour never means two things. */
public enum Rarity {
    COMMON("Common", 0xC4BEAB, 100f, 0f),
    RARE("Rare", 0x8CCB6E, 42f, 1f),
    EPIC("Epic", 0xEE8BB0, 15f, 2.2f),
    LEGENDARY("Legendary", 0xFFF4C8, 4f, 3.5f),
    DUO("Hybrid", 0x5FD6B4, 14f, 1.5f);

    public final String label;
    public final int color;
    private final float weight;
    private final float luckScale;

    Rarity(String label, int color, float weight, float luckScale) {
        this.label = label;
        this.color = color;
        this.weight = weight;
        this.luckScale = luckScale;
    }

    /** Luck never lowers the odds of commons directly; it inflates the rarer weights instead. */
    public float weight(float luck) {
        return weight * (1f + Math.max(0f, luck) * luckScale);
    }
}
