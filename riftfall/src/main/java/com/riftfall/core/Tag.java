package com.riftfall.core;

/** What a boon, relic, class or weapon does or depends on. Used to tell a player what goes with what. */
public enum Tag {
    BURN("Burn"), CHILL("Chill"), LIGHTNING("lightning"), BLEED("Bleed"), HEX("Hex"), CRIT("crits"), DASH("dashing"), SKILL("skills"),
    ULTIMATE("your ultimate"), SHIELD("shield"), HEAL("healing"), ARMOR("armor"), HEALTH("max health"), HURT("being hit"), LOW("low health"),
    KILL("kills"), STILL("standing still"), HITS("fast hits"), EXECUTE("executions"), GOLD("credit");

    public final String label;

    Tag(String label) {
        this.label = label;
    }
}
