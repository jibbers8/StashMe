package com.riftfall.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** A rolled weapon. Each level is worth 18% of base damage. */
public final class Weapon {
    public final WeaponType type;
    public Rarity rarity;
    public int level;
    public List<Affix> affixes = new ArrayList<Affix>();

    public Weapon(WeaponType type, Rarity rarity, int level) {
        this.type = type;
        this.rarity = rarity;
        this.level = level;
    }

    public static Weapon roll(Random rand, WeaponType type, Rarity rarity, int level) {
        Weapon w = new Weapon(type, rarity, level);
        w.affixes = Affix.roll(rand, affixCount(rarity));
        return w;
    }

    /** Dropped weapons arrive level-appropriate, so a find on a deep floor is never an instant discard. */
    public static Weapon drop(Random rand, Build build, int floor, float luck) {
        Rarity[] tiers = {Rarity.COMMON, Rarity.RARE, Rarity.EPIC, Rarity.LEGENDARY};
        float total = 0;
        for (Rarity r : tiers) total += r.weight(luck + floor * .12f);
        float x = rand.nextFloat() * total;
        Rarity pick = Rarity.COMMON;
        for (Rarity r : tiers) {
            x -= r.weight(luck + floor * .12f);
            if (x <= 0) { pick = r; break; }
        }
        List<WeaponType> types = new ArrayList<WeaponType>();
        for (WeaponType t : WeaponType.values()) if (build.open(t.name())) types.add(t);
        return roll(rand, types.get(rand.nextInt(types.size())), pick, 1 + floor / 2);
    }

    public static int affixCount(Rarity r) {
        switch (r) {
            case RARE: return 1;
            case EPIC: return 2;
            case LEGENDARY: return 3;
            default: return 0;
        }
    }

    public float damage() {
        return type.damage * growth();
    }

    /** What skills, burns and bleeds are worked out from. */
    public float power() {
        return type.power * growth();
    }

    private float growth() {
        return (1f + .18f * level) * (1f + .08f * Math.min(rarity.ordinal(), 3));
    }

    public float statBonus(Stat s) {
        float v = type.statBonus(s);
        for (Affix a : affixes) if (a.stat == s) v += a.amount;
        return v;
    }

    public String fullName() {
        String prefix = affixes.isEmpty() ? "" : affixes.get(0).label + " ";
        return prefix + type.label + (level > 0 ? " +" + level : "");
    }
}
