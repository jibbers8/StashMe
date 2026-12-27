package com.riftfall.core;

/** cooldown is in ticks; ultimates (slot 2) ignore it and spend ultimate charge instead. */
public enum Ability {
    SHIELD_RUSH("Shield Rush", 0, 140, "Charge forward, battering and stunning everything in your path."),
    BULWARK("Bulwark", 1, 320, "Grant yourself and nearby allies an 8 health shield."),
    JUDGEMENT("Judgement", 2, 0, "Leap skyward and crash down for massive damage."),

    WHIRLWIND("Whirlwind", 0, 180, "Spin for 3 seconds, striking all around you."),
    BLOOD_RAGE("Blood Rage", 1, 300, "Pay 15% of your health for 40% damage and 25% speed for 7 seconds."),
    CATACLYSM("Cataclysm", 2, 0, "Split the ground in six directions."),

    VOLLEY("Volley", 0, 110, "Loose a fan of seven arrows."),
    VAULT("Vault", 1, 180, "Spring backwards, scattering frost caltrops."),
    ARROW_STORM("Arrow Storm", 2, 0, "Blot out the sky over your target for 4 seconds."),

    SHADOWSTEP("Shadowstep", 0, 120, "Appear behind your target. Your next hit is a guaranteed crit."),
    SMOKE_VEIL("Smoke Veil", 1, 340, "Vanish for 4 seconds. Your first hit out of the veil deals triple damage."),
    DEATH_BLOSSOM("Death Blossom", 2, 0, "Strike every nearby enemy five times and Hex them."),

    FIREBALL("Fireball", 0, 90, "Hurl a fireball that explodes and Burns."),
    FLASH_STEP("Flash Step", 1, 180, "Blink forward, leaving a pillar of flame at both ends."),
    METEOR("Meteor", 2, 0, "Call down a meteor where you are looking."),

    CHAIN_LIGHTNING("Chain Lightning", 0, 110, "Lightning leaps between up to six enemies."),
    HEALING_TOTEM("Healing Totem", 1, 420, "Plant a totem that heals allies for 8 seconds."),
    TEMPEST("Tempest", 2, 0, "A storm follows you for 7 seconds, striking everything near.");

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
