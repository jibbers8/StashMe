package com.riftfall.core;

/** cooldown is in ticks; ultimates (slot 2) ignore it and spend ultimate charge instead. */
public enum Ability {
    SHIELD_RUSH("Clear the Aisle", 0, 140, "Charge 8 blocks, hitting everything in the way for 180% weapon damage and stunning it."),
    BULWARK("Sanctuary", 1, 320, "You and allies within 8 blocks gain an 8 health shield."),
    JUDGEMENT("Drop the Tenor", 2, 0, "Leap where you are looking and land for 550% weapon damage within 6 blocks."),

    WHIRLWIND("Full Circle", 0, 180, "Swing all the way round for 3 seconds, hitting everything close for 70% weapon damage ten times."),
    BLOOD_RAGE("Burst Blisters", 1, 300, "Pay 15% of your max health for 40% more damage and 25% speed for 7 seconds."),
    CATACLYSM("Break the Footings", 2, 0, "Split the ground in six directions, 13 blocks each, for 360% weapon damage."),

    VOLLEY("Flush the Loft", 0, 110, "Loose seven arrows in a fan, each for 80% weapon damage."),
    VAULT("Birdlime", 1, 180, "Spring backwards. For 4 seconds the ground you left Chills, and deals 25% weapon damage, twice a second."),
    ARROW_STORM("Pigeon Weather", 2, 0, "Arrows come down on your target for 4 seconds: 42% weapon damage, five times a second."),

    SHADOWSTEP("Back Pew", 0, 120, "Appear behind your target. Your next hit is sure to crit."),
    SMOKE_VEIL("Draw the Veil", 1, 340, "Nothing can see you for 4 seconds. Your first hit out of it deals triple damage."),
    DEATH_BLOSSOM("Lay the Wreath", 2, 0, "Strike everything within 6.5 blocks five times for 150% weapon damage, and Hex it."),

    FIREBALL("Hot Tallow", 0, 90, "Throw a pot of burning tallow: 260% weapon damage where it lands, and it Burns."),
    FLASH_STEP("Both Ends", 1, 180, "Blink 8 blocks. Flame goes up at both ends for 130% weapon damage, and the floor burns."),
    METEOR("Cut the Chandelier", 2, 0, "Bring it down where you are looking: 650% weapon damage within 6.5 blocks, and the floor burns."),

    CHAIN_LIGHTNING("Call the Changes", 0, 110, "Lightning passes through six enemies for 150% weapon damage each. The first takes another 60%."),
    HEALING_TOTEM("Sacring Bell", 1, 420, "Set down a bell. For 8 seconds it heals everyone within 5 blocks by 1, plus 2.5% of their max health, each second."),
    TEMPEST("Full Peal", 2, 0, "For 7 seconds a storm over you strikes two enemies within 9 blocks, five times every 2 seconds, for 110% weapon damage.");

    public final String label;
    public final int slot;
    public final int cooldown;
    public final String text;

    Ability(String label, int slot, int cooldown, String text) {
        this.label = label;
        this.slot = slot;
        this.cooldown = cooldown;
        this.text = text;
    }
}
