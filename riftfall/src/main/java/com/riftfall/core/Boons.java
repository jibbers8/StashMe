package com.riftfall.core;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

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
        // Solar: feed the burn, put it out all at once, or leave fire on the floor behind you.
        add("ember_touch", "Sunny Spell", EMBER, COMMON, 4, .25, .12, "Hits have a {p} chance to Burn.").stat(Stat.BURN_CHANCE, 1).gives(Tag.BURN);
        add("kindling", "South-Facing", EMBER, COMMON, 4, .20, .15, "Burn deals {p} more damage and stacks {u} higher than the usual 8.").also(2, 2).stat(Stat.BURN_DAMAGE, 1).wants(Tag.BURN);
        add("fever_pitch", "Lights Out", EMBER, RARE, 3, .30, .30, "Critical hits set off a Burn: the target takes everything it had left at once, plus {p}, and half the stacks stay lit.").wants(Tag.BURN, Tag.CRIT);
        add("scorched_earth", "Hot Pavement", EMBER, COMMON, 4, .55, .28, "Dashing leaves a trail of fire for 3 seconds. It deals {p} weapon damage a second.").gives(Tag.DASH);
        add("combustion", "Compost Fire", EMBER, RARE, 3, .30, .15, "Enemies that die Burning explode: {p} of their max health to everything within 3 blocks.").wants(Tag.BURN).gives(Tag.KILL);
        add("pyre_heart", "Patio Heater", EMBER, RARE, 3, 2, 1, "Skills and your ultimate light {v} stacks of Burn on everything they hit.").gives(Tag.BURN, Tag.SKILL);
        add("wildfire", "Dry Hedge", EMBER, EPIC, 2, 3.5, 1.5, "Every second a Burn spreads, with all its stacks, to the two nearest unlit enemies within {v} blocks.").wants(Tag.BURN);
        add("phoenix_down", "Perennial", EMBER, LEGENDARY, 1, .5, 0, "Once a floor, instead of dying, get up with {p} health and set light to everything within 6 blocks.").gives(Tag.BURN);

        // Coolant: freeze and shatter, or keep count of your blows.
        add("rime_edge", "Cold Draught", FROST, COMMON, 4, .40, .12, "Hits have a {p} chance to Chill. The fifth Chill Freezes.").stat(Stat.CHILL_CHANCE, 1).gives(Tag.CHILL);
        add("brittle", "Brittle Stems", FROST, COMMON, 4, .10, .03, "Deal {p} more damage for each Chill on the target. A Frozen one counts as eight.").wants(Tag.CHILL);
        add("permafrost", "Keep Refrigerated", FROST, COMMON, 3, .35, .25, "Freezes last {p} longer, and you deal 15% more to the Frozen. Anything but a boss thaws with {u} Chills left.").also(1, 1).stat(Stat.FREEZE_TIME, 1).wants(Tag.CHILL);
        add("glacial_shell", "Winter Coat", FROST, RARE, 3, 5, 3, "Start every fight with a {v} health shield. While it holds, anything that hits you is Chilled twice.").gives(Tag.SHIELD, Tag.CHILL);
        add("hoarfrost_step", "Ungritted Path", FROST, RARE, 3, 3, 1, "Dashing Chills everything within 4 blocks {v} times, and Freezes whatever was Chilled already.").gives(Tag.CHILL, Tag.DASH);
        add("shatter", "Burst Pipe", FROST, EPIC, 2, .40, .20, "Enemies that die Frozen, or with two Chills or more, shatter: {p} of their max health, and a Chill, to everything within 3 blocks.").wants(Tag.CHILL).gives(Tag.KILL);
        add("cold_snap", "Service Interval", FROST, EPIC, 2, 1.5, .75, "Every ninth weapon hit deals {p} more damage and Freezes.").gives(Tag.CHILL).wants(Tag.HITS);
        add("absolute_zero", "Closed for Winter", FROST, LEGENDARY, 1, 3, 0, "Your ultimate also Freezes the whole room for {v} seconds.").gives(Tag.CHILL, Tag.ULTIMATE);

        // Current: longer arcs, or a faster arm.
        add("static_charge", "Loose Connection", STORM, COMMON, 4, .20, .10, "Hits have a {p} chance to send lightning through 3 enemies for half the damage. With nobody left to jump to, it strikes the same one again at 40%.").stat(Stat.CHAIN_CHANCE, 1).gives(Tag.LIGHTNING);
        add("conductor", "Surge Pricing", STORM, COMMON, 4, .20, .12, "Each jump of your lightning hits {p} harder than the last.").wants(Tag.LIGHTNING);
        add("tailwind", "Moving Walkway", STORM, COMMON, 3, .06, .04, "Move {p} faster, and dashes recover {q} faster.").also(.25, .20).stat(Stat.MOVE_SPEED, 1).gives(Tag.DASH);
        add("quickened", "Dynamo", STORM, COMMON, 4, .15, .10, "Each hit adds 3% attack speed, up to {p}. Two seconds without one and it is gone.").gives(Tag.HITS);
        add("arc_reach", "Extension Lead", STORM, RARE, 3, 2, 1, "Lightning makes {v} more jumps, and goes round again when it has been through everybody.").stat(Stat.CHAIN_JUMPS, 1).wants(Tag.LIGHTNING);
        add("thunderstep", "Do Not Stand Here", STORM, RARE, 3, 1.10, .55, "Lightning strikes the spot you dash from: {p} weapon damage within 3.5 blocks.").gives(Tag.LIGHTNING, Tag.DASH);
        add("overload", "Blown Fuse", STORM, EPIC, 2, 1.5, .75, "Every eighth weapon hit calls down a bolt for {p} of its damage.").gives(Tag.LIGHTNING).wants(Tag.HITS);
        add("stormlord", "Mains Supply", STORM, LEGENDARY, 1, .15, 0, "Lightning can crit, and each enemy it strikes has a {p} chance to make a skill ready.").wants(Tag.LIGHTNING).gives(Tag.SKILL);

        // Sap: bleed them, spend your own, or never stop killing.
        add("leech", "Drip Feed", BLOOD, COMMON, 4, .02, .015, "Heal {p} of the weapon damage you deal, or twice that against the Bleeding. No hit heals more than 1, plus 2% of your max health, and quick weapons get less.").stat(Stat.LIFESTEAL, 1).gives(Tag.HEAL);
        add("open_wounds", "Spigot", BLOOD, COMMON, 4, .22, .12, "Hits have a {p} chance to cause a Bleed.").stat(Stat.BLEED_CHANCE, 1).gives(Tag.BLEED);
        add("transfusion", "Tea and a Biscuit", BLOOD, COMMON, 3, .06, .04, "Clearing a room heals {p} of your max health, or double if you finish it below half.").stat(Stat.ROOM_HEAL, 1).gives(Tag.HEAL);
        add("frenzy", "Sugar Rush", BLOOD, RARE, 3, .08, .04, "Each kill gives {p} attack speed for 6 seconds, up to 5 times over.").gives(Tag.HITS).wants(Tag.KILL);
        add("crimson_pact", "Donor Card", BLOOD, RARE, 2, .50, .30, "Skills and your ultimate deal {p} more damage, and each costs 8% of the health you have left.").stat(Stat.ABILITY_DAMAGE, 1).gives(Tag.SKILL, Tag.LOW);
        add("last_stand", "Late Bloomer", BLOOD, EPIC, 2, .60, .30, "Deal more damage the closer you are to death, up to {p}.").wants(Tag.LOW);
        add("hemorrhage", "Shared Plumbing", BLOOD, EPIC, 2, 4, 2, "When a Bleeding enemy dies, everything within {v} blocks takes on all of its Bleeds.").wants(Tag.BLEED).gives(Tag.KILL);
        add("undying_rage", "Your Bed Is Not Ready", BLOOD, LEGENDARY, 1, 4, 0, "Once a room, a killing blow leaves you on 1 health and unkillable for {v} seconds instead.").gives(Tag.LOW);

        // Spore: mark them, save up one perfect blow, or not be there when it lands.
        add("hex", "Early Symptoms", VOID, COMMON, 4, .20, .10, "Hits have a {p} chance to Hex. The Hexed take 25% more damage for 6 seconds.").stat(Stat.MARK_CHANCE, 1).gives(Tag.HEX);
        add("assassinate", "Soft Spot", VOID, COMMON, 4, .07, .04, "Gain {p} critical chance, twice that against the Hexed.").stat(Stat.CRIT_CHANCE, 1).gives(Tag.CRIT);
        add("entropy", "Slow Release", VOID, COMMON, 4, .15, .10, "Every weapon hit that does not crit adds {p} to your next crit, up to 6 times.").wants(Tag.CRIT);
        add("phase", "Nobody Home", VOID, RARE, 3, .08, .04, "{p} chance to slip any attack. Slip one and your next hit is sure to crit.").stat(Stat.DODGE, 1).gives(Tag.CRIT);
        add("reaper", "Early Retirement", VOID, RARE, 2, .10, .05, "Anything but a boss dies at once below {p} health, and leaves you 2 extra credit.").stat(Stat.EXECUTE, 1).gives(Tag.EXECUTE, Tag.GOLD);
        add("null_field", "Air Filter", VOID, RARE, 2, 4, 2, "Dashing sends enemy shots within {v} blocks back for your weapon damage, 4% of your ultimate each. For half a second no shot can touch you.").gives(Tag.DASH, Tag.ULTIMATE);
        add("singularity", "Town Meeting", VOID, EPIC, 2, 7, 3, "Each skill, and your ultimate, drags everything within {v} blocks to you and Hexes it.").gives(Tag.HEX, Tag.SKILL);
        add("echoes", "Follow-Up Visit", VOID, LEGENDARY, 1, .35, 0, "Every weapon hit lands again half a second later for {p} damage.").wants(Tag.HITS);

        // Bark: weigh more, answer every blow, or plant your feet.
        add("ironhide", "Load-Bearing", STONE, COMMON, 4, .08, .05, "Take {p} less damage. Nothing knocks you back.").stat(Stat.ARMOR, 1).gives(Tag.ARMOR);
        add("bramble", "Hostile Planting", STONE, COMMON, 4, .70, .40, "Whoever hits you up close takes {p} weapon damage, and it can Burn, Chill, Bleed or Hex like a hit of yours.").stat(Stat.THORNS, 1).wants(Tag.HURT);
        add("vitality", "Growth Spurt", STONE, COMMON, 4, 4, 2, "Gain {v} max health. Deal 1% more damage for every 2 max health past 30.").stat(Stat.MAX_HEALTH, 1).gives(Tag.HEALTH);
        add("aftershock", "Subsidence", STONE, RARE, 3, .60, .30, "Every fifth weapon hit shakes the ground for {p} of its damage within 3.5 blocks.").wants(Tag.HITS);
        add("bastion", "Planted", STONE, RARE, 3, .20, .08, "Half a second after you stop moving, take {p} less damage and deal {q} more, until you have been moving for a second.").also(.15, .10).gives(Tag.STILL);
        add("avalanche", "Heartwood", STONE, EPIC, 2, .80, .40, "Your armor hits back: deal bonus damage equal to {p} of it.").wants(Tag.ARMOR);
        add("retaliate", "Knock on Wood", STONE, EPIC, 2, 1.10, .70, "Being hit deals {p} weapon damage to everything within 3.5 blocks.").wants(Tag.HURT);
        add("colossus", "Listed Building", STONE, LEGENDARY, 1, 12, 0, "Gain {v} max health. No one blow can take more than 15% of your max health.").stat(Stat.MAX_HEALTH, 1).gives(Tag.HEALTH);

        // Hybrids. Every pair of systems has one.
        duo("thermal_shock", "Mixer Tap", EMBER, FROST, 1.4, "Burn a Chilled enemy, or Chill a Burning one, and both go off, and again at every fifth: {p} of the hit within 2.5 blocks.").wants(Tag.BURN, Tag.CHILL);
        duo("plasma", "Electrical Fire", EMBER, STORM, .06, "Lightning lights a Burn on what it hits, and hits {p} harder for each stack there already.").gives(Tag.BURN).wants(Tag.LIGHTNING);
        duo("superconductor", "Wet Socket", FROST, STORM, 1, "Lightning deals {p} more damage to the Chilled and jumps twice more.").stat(Stat.CHAIN_JUMPS, 2).wants(Tag.LIGHTNING, Tag.CHILL);
        duo("boiling_blood", "Photosynthesis", EMBER, BLOOD, .12, "Heal for {p} of all the Burn damage you deal.").gives(Tag.HEAL).wants(Tag.BURN);
        duo("grave_pact", "Waste Not", VOID, BLOOD, .05, "Kill outright at {p} more health, and each one that goes that way heals {p} of yours.").stat(Stat.EXECUTE, 1).gives(Tag.EXECUTE, Tag.HEAL);
        duo("event_horizon", "Mushroom Broadband", VOID, STORM, 1, "Every hit on a Hexed enemy sends out lightning, at most once in 0.3 seconds.").gives(Tag.LIGHTNING).wants(Tag.HEX);
        duo("obsidian_skin", "Fire Door", EMBER, STONE, .10, "Gain {p} armor. Whoever hits you up close Burns, and the Burning deal 20% less to you.").stat(Stat.ARMOR, 1).gives(Tag.BURN, Tag.ARMOR);
        duo("glacier", "Loft Insulation", FROST, STONE, 1, "Hitting a Frozen enemy gives {v} shield, less from quick weapons, up to half your max health.").gives(Tag.SHIELD).wants(Tag.CHILL);
        duo("blood_moon", "Cold Compress", BLOOD, FROST, .20, "A Bleed also Chills, and you crit the Bleeding {p} more often.").gives(Tag.CHILL, Tag.CRIT).wants(Tag.BLEED);
        duo("rolling_thunder", "Buried Cable", STORM, STONE, .5, "Subsidence and Knock on Wood also send out lightning, for {p} of their damage.").gives(Tag.LIGHTNING).parts("aftershock", "retaliate");
        duo("tenebrae", "Slight Temperature", EMBER, VOID, 1, "The Hexed Burn {p} harder, and their Burn does not run down until the Hex lifts.").wants(Tag.BURN, Tag.HEX);
        duo("night_watch", "Back of the Fridge", FROST, VOID, 1, "Freezing an enemy Hexes it, and hits on the Frozen always crit.").gives(Tag.HEX, Tag.CRIT).wants(Tag.CHILL);
        duo("struck_rope", "Next of Kin", STORM, BLOOD, 1, "Each kill brings a bolt down on the next nearest enemy for {p} of your weapon damage, and it Bleeds.").gives(Tag.LIGHTNING, Tag.BLEED).wants(Tag.KILL);
        duo("anchorite", "Settling In", VOID, STONE, 6, "Stand still for a second and everything within {v} blocks is Hexed, until you have been moving for a second.").gives(Tag.HEX).wants(Tag.STILL);
        duo("blood_mortar", "Healing Nicely", BLOOD, STONE, .5, "Healing you have no room for becomes shield, up to {p} of your max health.").gives(Tag.SHIELD).wants(Tag.HEAL);
    }

    public static Boon get(String id) {
        return ALL.get(id);
    }

    public static Collection<Boon> all() {
        return Collections.unmodifiableCollection(ALL.values());
    }

    /** The hybrid of these two systems, in either order. */
    public static Boon hybrid(Patron a, Patron b) {
        for (Boon x : ALL.values()) if (x.isDuo() && (x.patron == a && x.patron2 == b || x.patron == b && x.patron2 == a)) return x;
        return null;
    }

    /** Whether a boon can be offered to this build at all. */
    public static boolean eligible(Boon b, Build build) {
        if (build.level(b.id) >= b.maxLevel || !build.open(b.id) && !build.owns(b.id)) return false;
        return !b.isDuo() || build.patronCount(b.patron) >= 2 && build.patronCount(b.patron2) >= 2 && works(b, build, null);
    }

    /** Whether everything a hybrid works on is there, counting a graft about to be taken. One that would do nothing is no event. */
    static boolean works(Boon b, Build build, Boon taking) {
        Set<Tag> has = Synergy.has(build);
        if (taking != null) has.addAll(taking.gives());
        if (!has.containsAll(b.wants())) return false;
        for (String id : b.parts()) if (build.owns(id) || taking != null && taking.id.equals(id)) return true;
        return b.parts().length == 0;
    }

    /** Hybrids this build has grown into, and that this system has a part in. */
    public static List<Boon> crossed(Build build, Patron patron) {
        List<Boon> out = new ArrayList<Boon>();
        for (Boon b : ALL.values()) if (b.isDuo() && (patron == null || b.patron == patron || b.patron2 == patron) && eligible(b, build)) out.add(b);
        return out;
    }

    /**
     * Rolls distinct boons. With a patron given, only their boons (and duos they take part in) appear until that
     * pool runs dry, after which other patrons fill the gap so the player never sees a short hand. The first of those due
     * that could be in it is, and never more than one hybrid.
     */
    public static List<Boon> offer(Random rand, Build build, Patron patron, int count, float luck, String... due) {
        List<Boon> pool = new ArrayList<Boon>();
        List<Boon> rest = new ArrayList<Boon>();
        for (Boon b : ALL.values()) {
            if (!eligible(b, build)) continue;
            if (patron == null || b.patron == patron || b.patron2 == patron) pool.add(b);
            else rest.add(b);
        }
        List<Boon> out = new ArrayList<Boon>();
        for (String id : due)
            if (out.isEmpty() && pool.remove(ALL.get(id))) out.add(ALL.get(id));
        while (out.size() < count) {
            if (!out.isEmpty() && out.get(out.size() - 1).isDuo())
                for (List<Boon> l : java.util.Arrays.asList(pool, rest)) for (Iterator<Boon> it = l.iterator(); it.hasNext(); ) if (it.next().isDuo()) it.remove();
            if (pool.isEmpty()) {
                if (rest.isEmpty()) break;
                pool = rest;
                rest = new ArrayList<Boon>();
            }
            out.add(pickWeighted(rand, pool, luck, build));
        }
        return out;
    }

    /** How many systems a build follows before the rest leave it alone. */
    public static final int FOLLOWED = 3;

    /** Systems already in the body take more readily, and once there are three of them the rest do not. What has nothing to work on waits its turn. */
    private static float lean(Boon b, Build build) {
        if (b.isDuo()) return 1.5f;
        float k = Synergy.missing(build, b.wants()) == null ? 1 : .15f;
        if (build.patronCount(b.patron) > 0) return 2 * k;
        return build.followed() >= FOLLOWED ? .02f * k : k;
    }

    private static Boon pickWeighted(Random rand, List<Boon> pool, float luck, Build build) {
        float total = 0;
        for (Boon b : pool) total += b.rarity.weight(luck) * lean(b, build);
        float r = rand.nextFloat() * total;
        for (int i = 0; i < pool.size(); i++) {
            r -= pool.get(i).rarity.weight(luck) * lean(pool.get(i), build);
            if (r <= 0) return pool.remove(i);
        }
        return pool.remove(pool.size() - 1);
    }
}
