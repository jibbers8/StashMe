package com.riftfall.core;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static com.riftfall.core.Rarity.*;

public final class Relics {
    private static final Map<String, Relic> ALL = new LinkedHashMap<String, Relic>();

    private Relics() {}

    private static Relic add(String id, String name, Rarity r, String text) {
        Relic x = new Relic(id, name, r, text);
        ALL.put(id, x);
        return x;
    }

    static {
        add("whetstone", "Tuner's Shavings", COMMON, "+1% damage now, and again for every room you clear.").stat(Stat.DAMAGE, .01);
        add("lucky_coin", "Bent Penny", COMMON, "+30% gold and +20% luck.").stat(Stat.GOLD, .3).stat(Stat.LUCK, .2).gives(Tag.GOLD);
        add("old_boots", "Bearers' Boots", COMMON, "+8% move speed, and another 20% for 2 seconds after a kill.").stat(Stat.MOVE_SPEED, .08).wants(Tag.KILL);
        add("rabbit_foot", "Mole's Foot", COMMON, "+7% dodge. Dodging an attack heals 2.").stat(Stat.DODGE, .07).gives(Tag.HEAL);
        add("hearty_stew", "Funeral Biscuits", COMMON, "+4 max health, and 1 more for each elite or boss that dies while you carry them.").stat(Stat.MAX_HEALTH, 4).gives(Tag.HEALTH);
        add("hunters_lens", "The Squint", COMMON, "+6% crit chance, or +18% against anything more than 6 blocks away.").stat(Stat.CRIT_CHANCE, .06).gives(Tag.CRIT);
        add("spiked_collar", "Dog Tongs", COMMON, "Whoever hits you up close takes 6 damage, 40% more each floor, and is thrown back.").stat(Stat.THORNS, 6).wants(Tag.HURT);
        add("sand_glass", "Pulpit Glass", COMMON, "Skills recover 12% faster. Dashing takes another half second off both.").stat(Stat.COOLDOWN, .12).gives(Tag.SKILL).wants(Tag.DASH);
        add("bandage", "Spare Winding-Sheet", COMMON, "+20% healing received. Once a fight, falling below 30% health heals 5.").stat(Stat.HEALING, .2).gives(Tag.HEAL);
        add("field_rations", "Dole Loaf", COMMON, "Clearing a room heals 5% of your max health and turns up 5 gold.").stat(Stat.ROOM_HEAL, .05).gives(Tag.HEAL, Tag.GOLD);

        add("giant_slayer", "Beadle's Staff", RARE, "+25% damage to elites and bosses, and take 15% less from them.").stat(Stat.ELITE_DAMAGE, .25);
        add("winged_sandals", "Steeplejack's Strop", RARE, "+1 dash charge.").stat(Stat.DASH_CHARGES, 1).gives(Tag.DASH);
        add("wide_prism", "Longer Rope", RARE, "+25% area. Blasts, sweeps and lightning all reach further.").stat(Stat.AREA, .25);
        add("war_drum", "Ringers' Gotch", RARE, "Your ultimate charges 30% faster, and using it heals 15% of your max health.").stat(Stat.ULT_CHARGE, .3).gives(Tag.ULTIMATE, Tag.HEAL);
        add("opening_gambit", "Turf Spade", RARE, "+60% damage to anything above 90% health.");
        add("momentum_core", "Red Sally", RARE, "After you dash, your next hit deals 75% more damage.").wants(Tag.DASH);
        add("soul_jar", "Save-All", RARE, "Each kill takes half a second off both skills.").gives(Tag.SKILL).wants(Tag.KILL);
        add("merchants_seal", "Tithe Receipt", RARE, "Shop and crucible prices are 30% lower.").gives(Tag.GOLD);
        add("mirror_shard", "Collection Plate", RARE, "20% chance to bat a shot back at whoever sent it.");
        add("adrenal_gland", "Sluggard's Pole", RARE, "Below half health, gain 25% attack and move speed.").wants(Tag.LOW).gives(Tag.HITS);

        add("vampire_fang", "Leech Jar", EPIC, "Heal 8% of the weapon damage you deal, up to 1 a hit and less from quick weapons. All other healing is 30% weaker.").stat(Stat.LIFESTEAL, .08).gives(Tag.HEAL);
        add("executioners_hood", "Coffin Nails", EPIC, "Anything but a boss dies at once below 10% health.").stat(Stat.EXECUTE, .1).gives(Tag.EXECUTE);
        add("twin_souls", "Pair of Handbells", EPIC, "One time in four, a skill costs no cooldown.").gives(Tag.SKILL);
        add("golden_idol", "Churchwarden's Purse", EPIC, "+1% damage for every 10 gold you carry, up to 60%.").wants(Tag.GOLD);
        add("second_heart", "Heart Casket", EPIC, "+10 max health, and heal 1 every 5 seconds.").stat(Stat.MAX_HEALTH, 10).gives(Tag.HEALTH, Tag.HEAL);
        add("storm_bottle", "Thunderstone", EPIC, "Every 4 seconds in a fight, lightning strikes an enemy at random.").gives(Tag.LIGHTNING);
        add("hoarders_ring", "Overfull Reliquary", EPIC, "+3% damage for every relic you carry, this one included.");

        add("glass_heart", "Cast Too Thin", LEGENDARY, "+100% damage. Your max health is halved.").stat(Stat.DAMAGE, 1).gives(Tag.LOW);
        add("rift_crown", "Borrowed Mitre", LEGENDARY, "Every boon counts as one level higher.");
        add("phylactery", "Coffin Bell", LEGENDARY, "Ring it from the inside: once a run, come back from death at full health.");
        add("time_shard", "Broken Stay", LEGENDARY, "Using your ultimate only spends 60% of its charge.").gives(Tag.ULTIMATE);
        add("berserk_mask", "Peal Board", LEGENDARY, "Each weapon hit adds 3% attack speed, up to 45%. Being hit ends the peal.").gives(Tag.HITS);
    }

    public static Relic get(String id) {
        return ALL.get(id);
    }

    public static Collection<Relic> all() {
        return Collections.unmodifiableCollection(ALL.values());
    }

    public static List<Relic> offer(Random rand, Build build, int count, float luck, Rarity minimum) {
        List<Relic> pool = new ArrayList<Relic>();
        for (Relic r : ALL.values())
            if (!build.has(r.id) && r.rarity.ordinal() >= minimum.ordinal()) pool.add(r);
        if (pool.size() < count)
            for (Relic r : ALL.values()) if (!build.has(r.id) && !pool.contains(r)) pool.add(r);
        List<Relic> out = new ArrayList<Relic>();
        while (out.size() < count && !pool.isEmpty()) {
            float total = 0;
            for (Relic r : pool) total += r.rarity.weight(luck);
            float x = rand.nextFloat() * total;
            int pick = pool.size() - 1;
            for (int i = 0; i < pool.size(); i++) {
                x -= pool.get(i).rarity.weight(luck);
                if (x <= 0) { pick = i; break; }
            }
            out.add(pool.remove(pick));
        }
        return out;
    }
}
