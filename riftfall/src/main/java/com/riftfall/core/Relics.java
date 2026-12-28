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

    private static Relic add(String id, String name, Rarity r, String text, String story) {
        Relic x = new Relic(id, name, r, text, story);
        ALL.put(id, x);
        return x;
    }

    static {
        add("whetstone", "Height Chart", COMMON, "+1% damage now, and again for every room you clear.", "Pencil marks up a door frame. The last one is above the door.").stat(Stat.DAMAGE, .01);
        add("lucky_coin", "Lottery Ticket", COMMON, "+30% credit and +20% luck.", "Every number came up. There was nobody left to pay it.").stat(Stat.GOLD, .3).stat(Stat.LUCK, .2).gives(Tag.GOLD);
        add("old_boots", "Running Shoes", COMMON, "+8% move speed, and another 20% for 2 seconds after a kill.", "Still laced. Whoever it was went straight up.").stat(Stat.MOVE_SPEED, .08).wants(Tag.KILL);
        add("rabbit_foot", "Cat Collar", COMMON, "+7% dodge. Dodging an attack heals 2.", "'If found, please return Biscuit.' Do not return Biscuit.").stat(Stat.DODGE, .07).gives(Tag.HEAL);
        add("hearty_stew", "Packed Lunch", COMMON, "+4 max health, and 1 more, up to 15, for each marked champion or boss that dies while you carry it.", "Made by somebody who loved them. The sandwich has a pulse.").stat(Stat.MAX_HEALTH, 4).gives(Tag.HEALTH);
        add("hunters_lens", "Binoculars", COMMON, "+6% crit chance, or +18% against anything more than 6 blocks away.", "The notebook with them ends: 'That is not a heron.'").stat(Stat.CRIT_CHANCE, .06).gives(Tag.CRIT);
        add("spiked_collar", "Broken Umbrella", COMMON, "Whoever hits you up close takes 80% weapon damage, and is thrown back.", "Opened once, indoors. The indoors took it badly.").stat(Stat.THORNS, .8).wants(Tag.HURT);
        add("sand_glass", "Egg Timer", COMMON, "Skills recover 12% faster. Dashing takes another half second off both.", "Set for four minutes. It hatched in three.").stat(Stat.COOLDOWN, .12).gives(Tag.SKILL).wants(Tag.DASH);
        add("bandage", "Sticking Plasters", COMMON, "+20% healing received. Once a fight, falling below 30% health heals 5.", "The kind with dinosaurs. The knee they were for is a tree now.").stat(Stat.HEALING, .2).gives(Tag.HEAL);
        add("field_rations", "Meal Voucher", COMMON, "Clearing a room heals 5% of your max health and turns up 5 credit.", "Valid until the end of lunch. Nobody has called the end of lunch.").stat(Stat.ROOM_HEAL, .05).gives(Tag.HEAL, Tag.GOLD);

        add("giant_slayer", "Very Stern Letter", RARE, "+25% damage to elites and bosses, and take 15% less from them.", "It opens with 'Dear Sir' and gets less polite from there.").stat(Stat.ELITE_DAMAGE, .25);
        add("winged_sandals", "Roller Skate", RARE, "+1 dash charge.", "One. The other went round the corner and is still going.").stat(Stat.DASH_CHARGES, 1).gives(Tag.DASH);
        add("wide_prism", "Megaphone", RARE, "+25% area. Blasts, sweeps and lightning all reach further.", "For clearing the beach. There used to be a beach.").stat(Stat.AREA, .25);
        add("war_drum", "Thermos Flask", RARE, "Your ultimate charges 30% faster, and using it heals 15% of your max health.", "Packed eleven years ago. Still too hot to drink.").stat(Stat.ULT_CHARGE, .3).gives(Tag.ULTIMATE, Tag.HEAL);
        add("opening_gambit", "Business Card", RARE, "+60% damage to anything above 90% health.", "'First impressions count', under a photograph of some leaves.");
        add("momentum_core", "Bus Pass", RARE, "After you dash, your next hit deals 75% more damage.", "Good for any bus you can catch. The buses have got faster.").wants(Tag.DASH);
        add("soul_jar", "Loyalty Card", RARE, "Each kill takes half a second off both skills.", "Nine stamps out of ten. He went back for the tenth.").gives(Tag.SKILL).wants(Tag.KILL);
        add("merchants_seal", "Staff Discount", RARE, "Shop and repair prices are 30% lower.", "The photograph on it blinks. The discount is still good.").gives(Tag.GOLD);
        add("mirror_shard", "Tennis Racket", RARE, "35% chance to bat a shot back at whoever sent it.", "Left on court two. The match is still on.");
        add("adrenal_gland", "Final Demand", RARE, "Below half health, gain 25% attack and move speed.", "For one sunset, viewed. Overdue.").wants(Tag.LOW).gives(Tag.HITS);

        add("vampire_fang", "Loose Tooth", EPIC, "Heal 8% of the weapon damage you deal, and one hit can heal twice as much as usual. All other healing is 30% weaker.", "Wrapped in a note for the tooth fairy. The tooth fairy wrote back.").stat(Stat.LIFESTEAL, .08).gives(Tag.HEAL);
        add("executioners_hood", "Red Pen", EPIC, "Anything but a boss dies at once below 10% health.", "A teacher's. Nobody passed.").stat(Stat.EXECUTE, .1).gives(Tag.EXECUTE);
        add("twin_souls", "Photo Booth Strip", EPIC, "One time in four, a skill costs no cooldown.", "Four photographs of a man. He is only in three.").gives(Tag.SKILL);
        add("golden_idol", "Piggy Bank", EPIC, "+1% damage for every 15 credit you carry, up to 40%.", "It has been feeding itself.").wants(Tag.GOLD);
        add("second_heart", "Pacemaker", EPIC, "+10 max health, and heal 1 every 5 seconds of a fight.", "Handed in by its owner, who said he had grown a better one.").stat(Stat.MAX_HEALTH, 10).gives(Tag.HEALTH, Tag.HEAL);
        add("storm_bottle", "Kite", EPIC, "Every 2 seconds in a fight, lightning strikes an enemy at random.", "Forty yards of string. Something up there is holding on.").gives(Tag.LIGHTNING);
        add("hoarders_ring", "Handbag", EPIC, "+3% damage for every piece of lost property you carry, this one included.", "Keys, tissues, keys, somebody else's keys, a smaller handbag.");

        add("glass_heart", "Snow Globe", LEGENDARY, "+100% damage. Your max health is halved.", "The whole city, very small. Somebody in it is waving.").stat(Stat.DAMAGE, 1).gives(Tag.LOW);
        add("rift_crown", "Paper Crown", LEGENDARY, "Every graft counts as one level higher.", "From an office party. They made her king, and it stuck.");
        add("phylactery", "Answering Machine", LEGENDARY, "Once a shift, come back from death at full health.", "One new message. It is you, saying you are nearly home.");
        add("time_shard", "Stopped Watch", LEGENDARY, "Using your ultimate only spends 60% of its charge.", "Stopped at five to five. He never did get to go home.").gives(Tag.ULTIMATE);
        add("berserk_mask", "Accident Board", LEGENDARY, "Each weapon hit adds 3% attack speed, up to 45%. Being hit sets it back to nothing.", "'Days since our last accident.' The nought has been screwed on.").gives(Tag.HITS);
    }

    public static Relic get(String id) {
        return ALL.get(id);
    }

    public static Collection<Relic> all() {
        return Collections.unmodifiableCollection(ALL.values());
    }

    public static List<Relic> offer(Random rand, Build build, int count, float luck, Rarity minimum, String... due) {
        List<Relic> pool = new ArrayList<Relic>();
        for (Relic r : ALL.values())
            if (!build.has(r.id) && build.open(r.id) && r.rarity.ordinal() >= minimum.ordinal()) pool.add(r);
        if (pool.size() < count)
            for (Relic r : ALL.values()) if (!build.has(r.id) && build.open(r.id) && !pool.contains(r)) pool.add(r);
        List<Relic> out = new ArrayList<Relic>();
        // What is due comes whatever it is worth.
        for (String id : due)
            if (out.isEmpty() && !build.has(id) && build.open(id)) {
                out.add(ALL.get(id));
                pool.remove(ALL.get(id));
            }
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
