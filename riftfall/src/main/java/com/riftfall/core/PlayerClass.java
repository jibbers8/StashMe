package com.riftfall.core;

import java.util.EnumMap;
import java.util.Map;

public enum PlayerClass {
    VANGUARD("Tram Conductor", 0x4F8FE0, 0, WeaponType.OATHBLADE, "Has never been late. There has been nobody to tell.",
            "Every 4th hit cleaves everyone in front of you.",
            Ability.SHIELD_RUSH, Ability.BULWARK, Ability.JUDGEMENT),
    BERSERKER("Tree Surgeon", 0xD0392E, 0, WeaponType.WORLDSPLITTER, "Lost an arm to an oak. Grew one back.",
            "Gain up to 30% attack speed as your health falls.",
            Ability.WHIRLWIND, Ability.BLOOD_RAGE, Ability.CATACLYSM),
    RANGER("Window Cleaner", 0x57B04A, 0, WeaponType.GALEBOW, "Does the outsides. Has seen the insides.",
            "Deal up to 30% more damage the farther away your target is.",
            Ability.VOLLEY, Ability.VAULT, Ability.ARROW_STORM),
    SHADE("Medic", 0x7A4FB5, 40, WeaponType.TWIN_FANGS, "On nights since the day staff took root.",
            "Hits from behind always crit.",
            Ability.SHADOWSTEP, Ability.SMOKE_VEIL, Ability.DEATH_BLOSSOM),
    PYROMANCER("Beekeeper", 0xF08A24, 60, WeaponType.CINDER_STAFF, "Forty thousand of them in one coat.",
            "Every hit Burns.",
            Ability.FIREBALL, Ability.FLASH_STEP, Ability.METEOR),
    STORMCALLER("Electrician", 0x38C6C6, 95, WeaponType.STORM_MACE, "Keeps one hand in a pocket. It is rule one.",
            "Healing you do also heals the most wounded ally for half. Alone, it strikes the nearest enemy instead.",
            Ability.CHAIN_LIGHTNING, Ability.HEALING_TOTEM, Ability.TEMPEST);

    public final String label;
    public final int color;
    public final int unlockCost;
    public final WeaponType weapon;
    public final String tagline;
    public final String passive;
    public final Ability[] abilities;
    /** 1 to 3, how much there is to get wrong. */
    public int difficulty = 1;
    /** What playing one is like, and each skill in a few words. */
    public String plays = "";
    public String[] briefs = {"", "", ""};
    private final Map<Stat, Float> stats = new EnumMap<Stat, Float>(Stat.class);

    PlayerClass(String label, int color, int unlockCost, WeaponType weapon, String tagline, String passive, Ability... abilities) {
        this.label = label;
        this.color = color;
        this.unlockCost = unlockCost;
        this.weapon = weapon;
        this.tagline = tagline;
        this.passive = passive;
        this.abilities = abilities;
    }

    static {
        VANGUARD.stat(Stat.MAX_HEALTH, 10).stat(Stat.ARMOR, .12);
        BERSERKER.stat(Stat.MAX_HEALTH, 10).stat(Stat.ARMOR, .08).stat(Stat.LIFESTEAL, .03);
        RANGER.stat(Stat.MAX_HEALTH, 5).stat(Stat.MOVE_SPEED, .06).stat(Stat.CRIT_CHANCE, .05);
        SHADE.stat(Stat.MAX_HEALTH, 5).stat(Stat.MOVE_SPEED, .1).stat(Stat.CRIT_CHANCE, .1).stat(Stat.DODGE, .06);
        PYROMANCER.stat(Stat.MAX_HEALTH, 5).stat(Stat.ABILITY_DAMAGE, .15);
        STORMCALLER.stat(Stat.MAX_HEALTH, 6).stat(Stat.CHAIN_CHANCE, .15);
    }

    static {
        VANGUARD.plays(1, "Stand in the doorway and hit it until it stops.", "Charge down a line of them and stun it.", "A shield for you and anyone close.", "Leap, and land on all of them.");
        BERSERKER.plays(2, "Hits hardest when nearly dead. Judge it well.", "Spin for three seconds.", "Trade blood for damage and speed.", "Roots split the ground in six directions.");
        RANGER.plays(2, "Keep away from them and they stay easy.", "Seven arrows in a fan.", "Spring back, leaving a puddle that slows.", "Arrows rain on one spot.");
        SHADE.plays(3, "Get behind it, hit it, be somewhere else.", "Appear behind your target.", "Go unseen. The first hit out is triple.", "Five cuts to everything near you.");
        PYROMANCER.plays(2, "Burn the room and stay out of the way.", "Throw a jar that bursts into flame.", "Blink away, leaving fire at both ends.", "Drop a burning hive where you look.");
        STORMCALLER.plays(3, "Hit one, and the rest feel it.", "Lightning jumps between six of them.", "Set down a post that heals.", "A storm follows you about.");
    }

    private void plays(int hard, String how, String... skills) {
        difficulty = hard;
        plays = how;
        briefs = skills;
    }

    private PlayerClass stat(Stat s, double v) {
        stats.put(s, (float) v);
        return this;
    }

    public float statBonus(Stat s) {
        Float f = stats.get(s);
        return f == null ? 0f : f;
    }

    public static PlayerClass byName(String n) {
        for (PlayerClass c : values()) if (c.name().equalsIgnoreCase(n)) return c;
        return VANGUARD;
    }
}
