package com.riftfall.core;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

/** Random weapon properties. */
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
    WARDING("Warding", Stat.ARMOR, .07f);

    public final String label;
    public final Stat stat;
    public final float amount;

    Affix(String label, Stat stat, float amount) {
        this.label = label;
        this.stat = stat;
        this.amount = amount;
    }

    public static List<Affix> roll(Random rand, int count) {
        List<Affix> pool = new ArrayList<Affix>(Arrays.asList(values()));
        List<Affix> out = new ArrayList<Affix>();
        while (out.size() < count && !pool.isEmpty()) out.add(pool.remove(rand.nextInt(pool.size())));
        return out;
    }
}
