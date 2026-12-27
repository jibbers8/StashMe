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

    private static Relic add(String id, String name, Rarity r, String icon, String text) {
        Relic x = new Relic(id, name, r, icon, text);
        ALL.put(id, x);
        return x;
    }

    static {
        add("whetstone", "Whetstone", COMMON, "flint", "+12% damage.").stat(Stat.DAMAGE, .12);
        add("lucky_coin", "Lucky Coin", COMMON, "gold_nugget", "+30% gold and +20% luck.").stat(Stat.GOLD, .3).stat(Stat.LUCK, .2);
        add("old_boots", "Courier's Boots", COMMON, "leather_boots", "+10% move speed.").stat(Stat.MOVE_SPEED, .1);
        add("rabbit_foot", "Rabbit's Foot", COMMON, "rabbit_foot", "+7% dodge.").stat(Stat.DODGE, .07);
        add("hearty_stew", "Hearty Stew", COMMON, "mushroom_stew", "+6 max health.").stat(Stat.MAX_HEALTH, 6);
        add("hunters_lens", "Hunter's Lens", COMMON, "ender_eye", "+10% crit chance.").stat(Stat.CRIT_CHANCE, .1);
        add("spiked_collar", "Spiked Collar", COMMON, "lead", "Attackers take 6 damage.").stat(Stat.THORNS, 6);
        add("sand_glass", "Cracked Hourglass", COMMON, "clock", "Skills recover 15% faster.").stat(Stat.COOLDOWN, .15);
        add("bandage", "Clean Bandage", COMMON, "paper", "+25% healing received.").stat(Stat.HEALING, .25);
        add("field_rations", "Field Rations", COMMON, "bread", "Heal 5% of max health on room clear.").stat(Stat.ROOM_HEAL, .05);

        add("giant_slayer", "Giant Slayer", RARE, "bone", "+25% damage to elites and bosses.").stat(Stat.ELITE_DAMAGE, .25);
        add("winged_sandals", "Winged Sandals", RARE, "feather", "+1 dash charge.").stat(Stat.DASH_CHARGES, 1);
        add("wide_prism", "Wide Prism", RARE, "prismarine_crystals", "+25% area size.").stat(Stat.AREA, .25);
        add("war_drum", "War Drum", RARE, "leather", "Ultimate charges 30% faster.").stat(Stat.ULT_CHARGE, .3);
        add("opening_gambit", "Opening Gambit", RARE, "iron_sword", "+60% damage to enemies above 90% health.");
        add("momentum_core", "Momentum Core", RARE, "sugar", "After dashing, your next hit deals 75% more damage.");
        add("soul_jar", "Soul Jar", RARE, "glass_bottle", "Kills shave half a second off every skill cooldown.");
        add("merchants_seal", "Merchant's Seal", RARE, "emerald", "Shop prices are 30% lower.");
        add("mirror_shard", "Mirror Shard", RARE, "quartz", "20% chance to reflect a projectile back at its owner.");
        add("adrenal_gland", "Adrenal Gland", RARE, "fermented_spider_eye", "Below half health, gain 25% attack and move speed.");

        add("vampire_fang", "Vampire Fang", EPIC, "ghast_tear", "+8% lifesteal, but healing from other sources is reduced by 30%.").stat(Stat.LIFESTEAL, .08);
        add("executioners_hood", "Executioner's Hood", EPIC, "leather_helmet", "Executes non-boss enemies below 10% health.").stat(Stat.EXECUTE, .1);
        add("twin_souls", "Twin Souls", EPIC, "ender_pearl", "Skills have a 25% chance not to go on cooldown.");
        add("golden_idol", "Golden Idol", EPIC, "gold_ingot", "+1% damage for every 10 gold you carry, up to 60%.");
        add("second_heart", "Second Heart", EPIC, "redstone", "+10 max health and heal 1 every 5 seconds.").stat(Stat.MAX_HEALTH, 10);
        add("storm_bottle", "Storm in a Bottle", EPIC, "experience_bottle", "Every 4 seconds in combat, lightning strikes a random enemy.");
        add("hoarders_ring", "Hoarder's Ring", EPIC, "gold_ore", "+3% damage for every relic you own.");

        add("glass_heart", "Glass Heart", LEGENDARY, "diamond", "+100% damage. Your max health is halved.").stat(Stat.DAMAGE, 1);
        add("rift_crown", "Borrowed Mitre", LEGENDARY, "golden_helmet", "Every boon counts as one level higher.");
        add("phylactery", "Phylactery", LEGENDARY, "golden_apple", "Once per run, return from death at full health.");
        add("time_shard", "Shard of Yesterday", LEGENDARY, "nether_star", "Ultimates refund 40% of their charge.");
        add("berserk_mask", "Mask of the Berserk", LEGENDARY, "skull", "Hits speed up your attacks by 3%, up to 45%, until you take damage.");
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
