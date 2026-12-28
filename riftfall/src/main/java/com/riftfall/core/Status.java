package com.riftfall.core;

/** Everything that can be on somebody for a while. The first six land on enemies, the rest on players. */
public enum Status {
    BURN("Burn", 0xF0A030, "5.5% of weapon damage per stack, twice a second for 4 seconds. Stacks to 8."),
    CHILL("Chill", 0x8FD0E0, "10% slower for each one. The fifth Freezes."),
    FROZEN("Frozen", 0xD5EEF2, "Cannot move or act for 2.25 seconds. A boss only staggers."),
    BLEED("Bleed", 0xD03A3A, "11% of weapon damage per stack, every 3/4 second for 4.5 seconds. Stacks to 5."),
    HEX("Hex", 0x9A7BC8, "Takes 25% more damage from everyone."),
    STUN("Stunned", 0xE9E1CC, "Cannot move or act."),

    SHIELD("Shield", 0x8FB9C4, "Taken before your health."),
    RAGE("Hard Prune", 0xD0392E, "40% more damage, 25% faster."),
    VEIL("Quiet Ward", 0x9A8FB8, "Nothing can see you. Strike, and hits deal triple for half a second."),
    UNDYING("Bed not ready", 0xD03A3A, "You cannot die."),
    FRENZY("Sugar Rush", 0xD03A3A, "Attack speed from kills."),
    PEAL("Accident Board", 0xF0CF8A, "3% attack speed for each hit. Do not get hit."),
    RINGING("Dynamo", 0xE9E05B, "Attack speed for as long as you keep hitting."),
    BALANCE("Slow Release", 0x9A7BC8, "Waiting for the next crit."),
    POISED("Sure crit", 0xF0CF8A, "Your next hit crits."),
    SALLY("Bus Pass", 0xD8735A, "Your next hit deals 75% more."),
    STAND("Planted", 0xA98A5C, "Less damage taken, more dealt, until you have been moving for a second."),
    TELLERS("Service Interval", 0x8FD0E0, "The ninth hit Freezes."),
    BOOTS("Running Shoes", 0xC4935A, "20% faster.");

    public final String label;
    public final int color;
    public final String text;

    Status(String label, int color, String text) {
        this.label = label;
        this.color = color;
        this.text = text;
    }
}
