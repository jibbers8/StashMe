package com.riftfall.core;

public enum RewardType {
    BOON("Boon", 0xC77DFF),
    GOLD("Gold", 0xFFD84A),
    VITALITY("Vitality", 0xFF5A6E),
    TEMPER("Weapon Upgrade", 0xB0B0B0),
    RELIC("Relic", 0xFFB627),
    NONE("", 0xFFFFFF);

    public final String label;
    public final int color;

    RewardType(String label, int color) {
        this.label = label;
        this.color = color;
    }
}
