package com.riftfall.core;

/** Everything that can be on somebody for a while. The first six land on enemies, the rest on players. */
public enum Status {
    BURN("Burn", 0xE8743B, "5.5% of weapon damage per stack, twice a second for 4 seconds. Stacks to 8."),
    CHILL("Chill", 0x9CCBD9, "10% slower for each one. The fifth Freezes."),
    FROZEN("Frozen", 0xD5EEF2, "Cannot move or act for 2.25 seconds. A boss only staggers."),
    BLEED("Bleed", 0xC23B3B, "11% of weapon damage per stack, every 3/4 second for 4.5 seconds. Stacks to 5."),
    HEX("Hex", 0x8A7BB0, "Takes 25% more damage from everyone."),
    STUN("Stunned", 0xE9E1CC, "Cannot move or act."),

    SHIELD("Shield", 0x8FB9C4, "Taken before your health."),
    RAGE("Burst Blisters", 0xD0392E, "40% more damage, 25% faster."),
    VEIL("Veiled", 0x9A8FB8, "Nothing can see you. Strike, and hits deal triple for half a second."),
    UNDYING("Still ringing", 0xC23B3B, "You cannot die."),
    FRENZY("Hue and Cry", 0xC23B3B, "Attack speed from kills."),
    PEAL("Peal Board", 0xF0CF8A, "3% attack speed for each hit. Do not get hit."),
    RINGING("Ringing Up", 0xE9CF5B, "Attack speed for as long as you keep hitting."),
    BALANCE("On the Balance", 0x8A7BB0, "Waiting for the next crit."),
    POISED("Sure crit", 0xF0CF8A, "Your next hit crits."),
    SALLY("Red Sally", 0xD8735A, "Your next hit deals 75% more."),
    STAND("Stand", 0xB39B74, "Less damage taken, more dealt, until you move."),
    TELLERS("Nine Tailors", 0x9CCBD9, "The ninth hit Freezes."),
    BOOTS("Bearers' Boots", 0xC4935A, "20% faster.");

    public final String label;
    public final int color;
    public final String text;

    Status(String label, int color, String text) {
        this.label = label;
        this.color = color;
        this.text = text;
    }
}
