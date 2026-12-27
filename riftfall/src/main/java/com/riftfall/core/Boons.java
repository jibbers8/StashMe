package com.riftfall.core;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static com.riftfall.core.Patron.*;
import static com.riftfall.core.Rarity.*;

public final class Boons {
    private static final Map<String, Boon> ALL = new LinkedHashMap<String, Boon>();

    private Boons() {}

    private static Boon add(String id, String name, Patron p, Rarity r, int max, double base, double step, String text) {
        Boon b = new Boon(id, name, p, null, r, max, (float) base, (float) step, text);
        ALL.put(id, b);
        return b;
    }

    private static Boon duo(String id, String name, Patron p, Patron q, double value, String text) {
        Boon b = new Boon(id, name, p, q, DUO, 1, (float) value, 0f, text);
        ALL.put(id, b);
        return b;
    }

    static {
        add("ember_touch", "Ember Touch", EMBER, COMMON, 4, .25, .12, "Hits have a {p} chance to Burn.").stat(Stat.BURN_CHANCE, 1);
        add("kindling", "Kindling", EMBER, COMMON, 4, .30, .20, "Burns deal {p} more damage.").stat(Stat.BURN_DAMAGE, 1);
        add("fever_pitch", "Fever Pitch", EMBER, COMMON, 4, .15, .10, "Deal {p} more damage to Burning enemies.");
        add("scorched_earth", "Scorched Earth", EMBER, RARE, 3, 3, 1.5, "Dashing leaves a trail of fire dealing {v} damage a second.");
        add("combustion", "Combustion", EMBER, RARE, 3, .30, .15, "Burning enemies explode on death for {p} of their max health.");
        add("pyre_heart", "Pyre Heart", EMBER, RARE, 3, 2, 1, "Your abilities apply {v} stacks of Burn.");
        add("wildfire", "Wildfire", EMBER, EPIC, 2, 3.5, 1.5, "Burn leaps to unburnt enemies within {v} blocks.");
        add("phoenix_down", "Phoenix Down", EMBER, LEGENDARY, 1, .5, 0, "Once per floor, rise from death with {p} health in a burst of flame.");

        add("rime_edge", "Rime Edge", FROST, COMMON, 4, .25, .12, "Hits have a {p} chance to Chill. Five Chills Freeze.").stat(Stat.CHILL_CHANCE, 1);
        add("brittle", "Brittle", FROST, COMMON, 4, .15, .10, "Deal {p} more damage to Chilled or Frozen enemies.");
        add("permafrost", "Permafrost", FROST, COMMON, 3, .35, .25, "Freezes last {p} longer.").stat(Stat.FREEZE_TIME, 1);
        add("glacial_shell", "Glacial Shell", FROST, RARE, 3, 4, 2, "Start every fight with a {v} health ice shield.");
        add("hoarfrost_step", "Hoarfrost Step", FROST, RARE, 3, 2, 1, "Dashing Chills enemies around you {v} times.");
        add("shatter", "Shatter", FROST, EPIC, 2, .35, .20, "Frozen enemies shatter on death for {p} of their max health.");
        add("cold_snap", "Cold Snap", FROST, EPIC, 2, .20, .15, "Critical hits have a {p} chance to Freeze outright.");
        add("absolute_zero", "Absolute Zero", FROST, LEGENDARY, 1, 3, 0, "Your ultimate also Freezes the whole room for {v} seconds.");

        add("static_charge", "Static Charge", STORM, COMMON, 4, .20, .10, "Hits have a {p} chance to arc lightning.").stat(Stat.CHAIN_CHANCE, 1);
        add("conductor", "Conductor", STORM, COMMON, 4, .30, .20, "Lightning deals {p} more damage.").stat(Stat.CHAIN_DAMAGE, 1);
        add("tailwind", "Tailwind", STORM, COMMON, 3, .08, .05, "Move {p} faster.").stat(Stat.MOVE_SPEED, 1);
        add("quickened", "Quickened", STORM, COMMON, 4, .10, .07, "Attack {p} faster.").stat(Stat.ATTACK_SPEED, 1);
        add("arc_reach", "Arc Reach", STORM, RARE, 3, 1, 1, "Lightning jumps to {v} more targets.").stat(Stat.CHAIN_JUMPS, 1);
        add("thunderstep", "Thunderstep", STORM, RARE, 3, 6, 3, "Lightning strikes where you dash from for {v} damage.");
        add("overload", "Overload", STORM, EPIC, 2, 1.5, .75, "Every 8th hit calls down a bolt dealing {p} of its damage.");
        add("stormlord", "Stormlord", STORM, LEGENDARY, 1, .15, 0, "Lightning can crit, and each arc has a {p} chance to refresh a skill.");

        add("leech", "Leech", BLOOD, COMMON, 4, .03, .02, "Heal for {p} of weapon damage dealt.").stat(Stat.LIFESTEAL, 1);
        add("open_wounds", "Open Wounds", BLOOD, COMMON, 4, .20, .12, "Hits have a {p} chance to cause Bleeding.").stat(Stat.BLEED_CHANCE, 1);
        add("transfusion", "Transfusion", BLOOD, COMMON, 3, .06, .04, "Heal {p} of max health when a room is cleared.").stat(Stat.ROOM_HEAL, 1);
        add("frenzy", "Frenzy", BLOOD, RARE, 3, .06, .03, "Each kill grants {p} attack speed for 6 seconds, stacking 5 times.");
        add("crimson_pact", "Crimson Pact", BLOOD, RARE, 2, .30, .20, "Deal {p} more damage, but lose 4 max health.").stat(Stat.DAMAGE, 1);
        add("last_stand", "Last Stand", BLOOD, EPIC, 2, .60, .30, "Deal up to {p} more damage the closer you are to death.");
        add("hemorrhage", "Hemorrhage", BLOOD, EPIC, 2, .50, .25, "Critical hits on Bleeding enemies rupture for {p} extra damage.");
        add("undying_rage", "Undying Rage", BLOOD, LEGENDARY, 1, 4, 0, "Once per room, a killing blow makes you unkillable for {v} seconds instead.");

        add("hex", "Hex", VOID, COMMON, 4, .20, .10, "Hits have a {p} chance to Hex. Hexed enemies take 25% more damage.").stat(Stat.MARK_CHANCE, 1);
        add("assassinate", "Assassinate", VOID, COMMON, 4, .08, .05, "Gain {p} critical chance.").stat(Stat.CRIT_CHANCE, 1);
        add("entropy", "Entropy", VOID, COMMON, 4, .25, .15, "Critical hits deal {p} more damage.").stat(Stat.CRIT_DAMAGE, 1);
        add("phase", "Phase", VOID, RARE, 3, .08, .04, "{p} chance to slip through any attack.").stat(Stat.DODGE, 1);
        add("reaper", "Reaper", VOID, RARE, 2, .12, .06, "Execute non-boss enemies below {p} health.").stat(Stat.EXECUTE, 1);
        add("null_field", "Null Field", VOID, RARE, 2, 4, 2, "Dashing erases enemy projectiles within {v} blocks.");
        add("singularity", "Singularity", VOID, EPIC, 2, 7, 3, "Your abilities drag enemies within {v} blocks together.");
        add("echoes", "Echoes", VOID, LEGENDARY, 1, .5, 0, "Every weapon hit is repeated half a second later for {p} damage.");

        add("ironhide", "Ironhide", STONE, COMMON, 4, .08, .05, "Take {p} less damage.").stat(Stat.ARMOR, 1);
        add("bramble", "Bramble", STONE, COMMON, 4, 4, 3, "Attackers take {v} damage.").stat(Stat.THORNS, 1);
        add("vitality", "Vitality", STONE, COMMON, 4, 4, 2, "Gain {v} max health.").stat(Stat.MAX_HEALTH, 1);
        add("aftershock", "Aftershock", STONE, RARE, 3, .60, .30, "Every 5th hit shakes the ground for {p} of its damage.");
        add("bastion", "Bastion", STONE, RARE, 3, .20, .08, "Take {p} less damage while standing still.");
        add("avalanche", "Avalanche", STONE, EPIC, 2, .80, .40, "Deal bonus damage equal to {p} of your armor.");
        add("retaliate", "Retaliate", STONE, EPIC, 2, 8, 5, "Being hit releases a nova dealing {v} damage.");
        add("colossus", "Colossus", STONE, LEGENDARY, 1, 12, 0, "Gain {v} max health. Hits above 10 damage stun.").stat(Stat.MAX_HEALTH, 1);

        duo("thermal_shock", "Thermal Shock", EMBER, FROST, 1.2, "Burning a Chilled enemy, or the reverse, detonates for {p} of the hit.");
        duo("plasma", "Plasma", EMBER, STORM, 1, "Lightning arcs also apply Burn.");
        duo("superconductor", "Superconductor", FROST, STORM, 1, "Lightning deals {p} more damage to Chilled enemies and jumps twice more.").stat(Stat.CHAIN_JUMPS, 2);
        duo("boiling_blood", "Boiling Blood", EMBER, BLOOD, .12, "Heal for {p} of all Burn damage you deal.");
        duo("grave_pact", "Grave Pact", VOID, BLOOD, .04, "Execute at {p} more health, and executions heal {p} of max health.").stat(Stat.EXECUTE, 1);
        duo("event_horizon", "Event Horizon", VOID, STORM, 1, "Hits on Hexed enemies always arc lightning.");
        duo("obsidian_skin", "Obsidian Skin", EMBER, STONE, .10, "Gain {p} armor, and anything that touches you Burns.").stat(Stat.ARMOR, 1);
        duo("glacier", "Glacier", FROST, STONE, 1, "Hitting a Frozen enemy grants {v} shield, up to half your health.");
        duo("blood_moon", "Blood Moon", BLOOD, FROST, .20, "Bleeding enemies are always Chilled, and you crit them {p} more often.");
        duo("rolling_thunder", "Rolling Thunder", STORM, STONE, .5, "Aftershocks and novas arc lightning for {p} damage.");
    }

    public static Boon get(String id) {
        return ALL.get(id);
    }

    public static Collection<Boon> all() {
        return Collections.unmodifiableCollection(ALL.values());
    }

    /** Whether a boon can be offered to this build at all. */
    public static boolean eligible(Boon b, Build build) {
        if (build.level(b.id) >= b.maxLevel) return false;
        return !b.isDuo() || build.patronCount(b.patron) >= 2 && build.patronCount(b.patron2) >= 2;
    }

    /**
     * Rolls distinct boons. With a patron given, only their boons (and duos they take part in) appear until that
     * pool runs dry, after which other patrons fill the gap so the player never sees a short hand.
     */
    public static List<Boon> offer(Random rand, Build build, Patron patron, int count, float luck) {
        List<Boon> pool = new ArrayList<Boon>();
        List<Boon> rest = new ArrayList<Boon>();
        for (Boon b : ALL.values()) {
            if (!eligible(b, build)) continue;
            if (patron == null || b.patron == patron || b.patron2 == patron) pool.add(b);
            else rest.add(b);
        }
        List<Boon> out = new ArrayList<Boon>();
        while (out.size() < count) {
            if (pool.isEmpty()) {
                if (rest.isEmpty()) break;
                pool = rest;
                rest = new ArrayList<Boon>();
            }
            out.add(pickWeighted(rand, pool, luck));
        }
        return out;
    }

    private static Boon pickWeighted(Random rand, List<Boon> pool, float luck) {
        float total = 0;
        for (Boon b : pool) total += b.rarity.weight(luck);
        float r = rand.nextFloat() * total;
        for (int i = 0; i < pool.size(); i++) {
            r -= pool.get(i).rarity.weight(luck);
            if (r <= 0) return pool.remove(i);
        }
        return pool.remove(pool.size() - 1);
    }
}
