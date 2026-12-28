package com.riftfall.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Random weapon properties. Most add to a number; the last few do something, and only the better weapons have one. */
public enum Affix {
    KEEN("Keen", Stat.CRIT_CHANCE, .08f),
    BRUTAL("Brutal", Stat.CRIT_DAMAGE, .30f),
    SWIFT("Swift", Stat.ATTACK_SPEED, .12f),
    HEAVY("Heavy", Stat.DAMAGE, .12f),
    SMOULDERING("Smouldering", Stat.BURN_CHANCE, .20f),
    CHARGED("Charged", Stat.CHAIN_CHANCE, .15f),
    SERRATED("Serrated", Stat.BLEED_CHANCE, .20f),
    HEXING("Hexing", Stat.MARK_CHANCE, .15f),
    THIRSTING("Thirsting", Stat.LIFESTEAL, .04f),
    ARCANE("Arcane", Stat.ABILITY_DAMAGE, .20f),
    KINGSLAYING("Kingslaying", Stat.ELITE_DAMAGE, .20f),
    WARDING("Warding", Stat.ARMOR, .07f),

    REFRIGERATED("Refrigerated", "Every ninth hit Freezes", Tag.CHILL),
    LIVE("Live", "Each kill calls a bolt down on the next nearest enemy", Tag.LIGHTNING),
    INFECTIOUS("Infectious", "The last blow of a combo Hexes", Tag.HEX),
    PUNCTUAL("Punctual", "The first hit after a dash is sure to crit", Tag.CRIT);

    public final String label;
    /** Null for one that acts. */
    public final Stat stat;
    public final float amount;
    private final String text;
    /** What one that acts gives a build. */
    public final Tag tag;

    Affix(String label, Stat stat, float amount) {
        this.label = label;
        this.stat = stat;
        this.amount = amount;
        text = null;
        tag = null;
    }

    Affix(String label, String text, Tag tag) {
        this.label = label;
        this.text = text;
        this.tag = tag;
        stat = null;
        amount = 0;
    }

    public boolean acts() {
        return stat == null;
    }

    public String describe() {
        return acts() ? text : stat.format(amount);
    }

    /** Fills a weapon up to what its rarity allows, leaving what it has. From epic up one of them acts, and the weapon is named after it. */
    public static void fill(Random rand, Weapon w) {
        List<Affix> plain = new ArrayList<Affix>(), acting = new ArrayList<Affix>();
        boolean acts = w.rarity.ordinal() < Rarity.EPIC.ordinal();
        for (Affix a : w.affixes) acts |= a.acts();
        for (Affix a : values())
            // Some weapons have no combo to come to the end of.
            if (!w.affixes.contains(a) && (a != INFECTIOUS || w.type.chain.length > 1)) (a.acts() ? acting : plain).add(a);
        int count = Weapon.affixCount(w.rarity);
        if (!acts && w.affixes.size() < count) w.affixes.add(0, acting.get(rand.nextInt(acting.size())));
        while (w.affixes.size() < count) w.affixes.add(plain.remove(rand.nextInt(plain.size())));
    }
}
