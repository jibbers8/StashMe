package com.riftfall.core;

public enum RewardType {
    BOON("Graft", 0x8CCB6E),
    GOLD("Credit", 0xFFD84A),
    VITALITY("Vitamins", 0xFF5A6E),
    TEMPER("Weapon Upgrade", 0xB0B0B0),
    RELIC("Lost Property", 0xE8C48C),
    NONE("", 0xFFFFFF);

    public final String label;
    public final int color;

    RewardType(String label, int color) {
        this.label = label;
        this.color = color;
    }
}
