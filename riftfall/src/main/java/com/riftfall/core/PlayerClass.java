package com.riftfall.core;

import java.util.EnumMap;
import java.util.Map;

public enum PlayerClass {
    VANGUARD("Verger", 0x4F8FE0, 0, WeaponType.OATHBLADE, "Walks in front. It is the whole job.",
            "Every 4th hit cleaves everyone in front of you.",
            Ability.SHIELD_RUSH, Ability.BULWARK, Ability.JUDGEMENT),
    BERSERKER("Breaker", 0xD0392E, 0, WeaponType.WORLDSPLITTER, "Was hired to take the bell down. Still means to.",
            "Gain up to 30% attack speed as your health falls.",
            Ability.WHIRLWIND, Ability.BLOOD_RAGE, Ability.CATACLYSM),
    RANGER("Fowler", 0x57B04A, 0, WeaponType.GALEBOW, "Kept the pigeons out of the tower.",
            "Deal up to 30% more damage the farther away your target is.",
            Ability.VOLLEY, Ability.VAULT, Ability.ARROW_STORM),
    SHADE("Mourner", 0x7A4FB5, 150, WeaponType.TWIN_FANGS, "Paid to stand at the back of funerals.",
            "Hits from behind always crit.",
            Ability.SHADOWSTEP, Ability.SMOKE_VEIL, Ability.DEATH_BLOSSOM),
    PYROMANCER("Chandler", 0xF08A24, 150, WeaponType.CINDER_STAFF, "Makes candles. Brought all of them.",
            "Every hit Burns.",
            Ability.FIREBALL, Ability.FLASH_STEP, Ability.METEOR),
    STORMCALLER("Ringer", 0x38C6C6, 300, WeaponType.STORM_MACE, "Knows every bell by its voice.",
            "Healing you do also heals the most wounded ally for half.",
            Ability.CHAIN_LIGHTNING, Ability.HEALING_TOTEM, Ability.TEMPEST);

    public final String label;
    public final int color;
    public final int unlockCost;
    public final WeaponType weapon;
    public final String tagline;
    public final String passive;
    public final Ability[] abilities;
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
        BERSERKER.stat(Stat.MAX_HEALTH, 6).stat(Stat.LIFESTEAL, .03);
        RANGER.stat(Stat.MAX_HEALTH, 2).stat(Stat.MOVE_SPEED, .06).stat(Stat.CRIT_CHANCE, .05);
        SHADE.stat(Stat.MOVE_SPEED, .1).stat(Stat.CRIT_CHANCE, .1).stat(Stat.DODGE, .06);
        PYROMANCER.stat(Stat.ABILITY_DAMAGE, .15);
        STORMCALLER.stat(Stat.MAX_HEALTH, 4).stat(Stat.CHAIN_CHANCE, .15);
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
