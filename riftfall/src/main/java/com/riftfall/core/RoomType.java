package com.riftfall.core;

public enum RoomType {
    START("Landing", 0xE9E1CC, false),
    COMBAT("Fight", 0xC9705A, true),
    ELITE("Hard fight", 0xE08A3C, true),
    TREASURE("Offertory", 0xF0CF8A, false),
    SHOP("Tallyman", 0x8FB26A, false),
    REST("Font", 0x9CCBD9, false),
    EVENT("Oddity", 0xB7A6C9, false),
    FORGE("Crucible", 0xC4935A, false),
    SECRET("Walled up", 0xE0B7A0, false),
    EXIT("Way down", 0x8FC2AE, true),
    BOSS("Boss", 0xD8432F, true);

    public final String label;
    public final int color;
    public final boolean fight;

    RoomType(String label, int color, boolean fight) {
        this.label = label;
        this.color = color;
        this.fight = fight;
    }
}
