package com.riftfall.core;

/** cooldown is in ticks; ultimates (slot 2) ignore it and spend ultimate charge instead. */
public enum Ability {
    SHIELD_RUSH("Move Down, Please", 0, 140, "Charge 8 blocks, hitting everything in the way for 180% weapon damage and stunning it."),
    BULWARK("Doors Closing", 1, 320, "You and allies within 8 blocks gain an 8 health shield."),
    JUDGEMENT("End of the Line", 2, 0, "Leap where you are looking and land for 550% weapon damage within 6 blocks."),

    WHIRLWIND("Crown Thinning", 0, 180, "Swing all the way round for 3 seconds, hitting everything close for 70% weapon damage ten times."),
    BLOOD_RAGE("Hard Prune", 1, 300, "Pay 15% of your max health for 40% more damage and 25% speed for 7 seconds."),
    CATACLYSM("Root and Branch", 2, 0, "Roots split the ground in six directions, 13 blocks each, for 360% weapon damage."),

    VOLLEY("Clean Sweep", 0, 110, "Loose seven arrows in a fan, each for 80% weapon damage."),
    VAULT("Wet Floor", 1, 180, "Spring backwards. For 4 seconds the ground you left Chills, and deals 25% weapon damage, twice a second."),
    ARROW_STORM("Look Out Below", 2, 0, "Arrows come down on your target for 4 seconds: 42% weapon damage, five times a second."),

    SHADOWSTEP("House Call", 0, 120, "Appear behind your target. Your next hit is sure to crit."),
    SMOKE_VEIL("Quiet Ward", 1, 340, "Nothing can see you for 4 seconds. Strike out of it and your hits deal triple damage for half a second."),
    DEATH_BLOSSOM("Exploratory Surgery", 2, 0, "Strike everything within 6.5 blocks five times for 150% weapon damage, and Hex it."),

    FIREBALL("Hot Honey", 0, 90, "Throw a jar of burning honey: 260% weapon damage where it lands, and it Burns."),
    FLASH_STEP("Beeline", 1, 180, "Blink 8 blocks. Flame goes up at both ends for 130% weapon damage, and the floor burns."),
    METEOR("Drop the Hive", 2, 0, "Bring a burning hive down where you are looking: 650% weapon damage within 6.5 blocks, and the floor burns."),

    CHAIN_LIGHTNING("Daisy Chain", 0, 110, "Lightning hits six enemies: 210%, then 150% weapon damage."),
    HEALING_TOTEM("Charging Point", 1, 420, "For 8 seconds, heals everyone within 5 blocks by 1 plus 2.5% of max health a second. Only in a fight."),
    TEMPEST("Danger of Death", 2, 0, "For 7 seconds, strikes two enemies within 9 blocks every 0.4 seconds for 110% weapon damage.");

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
