package com.riftfall.core;

import com.riftfall.core.Unlock.Deed;
import com.riftfall.core.Unlock.Kind;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Everything there is to grow, in the order it is shown. */
public final class Unlocks {
    private static final Map<String, Unlock> ALL = new LinkedHashMap<String, Unlock>();
    /** The one that holds a graft, a relic or a weapon back. What is not in here is there from the start. */
    private static final Map<String, String> HELD = new HashMap<String, String>();
    /** What owning a trade counts as, for the tool that comes with it. */
    private static final String TRADE = "trade_";

    private Unlocks() {}

    private static void add(Kind kind, String id, String label, int cost, Deed deed, int needs, String text, String... holds) {
        Unlock u = new Unlock(kind, id, label, cost, deed, needs, text, holds);
        if (ALL.put(id, u) != null) throw new IllegalStateException("Two unlocks called " + id);
        if (kind == Kind.SKILLS || kind == Kind.HELP) return;
        for (String h : holds) if (HELD.put(h, id) != null) throw new IllegalStateException(h + " is held twice");
    }

    static {
        for (PlayerClass c : PlayerClass.values()) if (c.unlockCost > 0) HELD.put(c.weapon.name(), trade(c));
        add(Kind.TOOL, "tool_scythe", "Verge Cutter", 60, Deed.FLOOR, 2, "Slow, wide, and sharpest at the far edge.", "SOUL_SCYTHE");
        add(Kind.TOOL, "tool_sprayer", "Spore Sprayer", 60, Deed.BOSS, 2, "Hold it on one thing and it digs.", "VOID_REPEATER");
        add(Kind.TOOL, "tool_maul", "Hydrant Maul", 80, Deed.BOSS, 1, "The slowest thing in the city, and the last thing in most fights.", "GRAVEHAMMER");
        add(Kind.TOOL, "tool_pole", "Lamplighter's Pole", 80, Deed.BOSS, 3, "Call fireflies. Let them all go at once.", "STARWAND");

        add(Kind.SKILLS, "cover_VANGUARD", "Conductor's cover", 50, Deed.SHIFTS, 2, "Move Down, Please and Doors Closing, for everybody.", "VANGUARD");
        add(Kind.SKILLS, "cover_BERSERKER", "Surgeon's cover", 50, Deed.SHIFTS, 2, "Crown Thinning and Hard Prune, for everybody.", "BERSERKER");
        add(Kind.SKILLS, "cover_RANGER", "Cleaner's cover", 50, Deed.SHIFTS, 3, "Clean Sweep and Wet Floor, for everybody.", "RANGER");
        add(Kind.SKILLS, "cover_SHADE", "Medic's cover", 80, Deed.FLOOR, 4, "House Call and Quiet Ward, for everybody.", "SHADE");
        add(Kind.SKILLS, "cover_PYROMANCER", "Beekeeper's cover", 80, Deed.FLOOR, 5, "Hot Honey and Beeline, for everybody.", "PYROMANCER");
        add(Kind.SKILLS, "cover_STORMCALLER", "Electrician's cover", 80, Deed.FLOOR, 6, "Daisy Chain and Charging Point, for everybody.", "STORMCALLER");

        add(Kind.GRAFTS, "cut_ember", "Prescribed burn", 60, Deed.FOUND, 5, "Fires that spread, and deaths that go off.", "combustion", "wildfire", "fever_pitch");
        add(Kind.GRAFTS, "cut_frost", "Hard frost", 60, Deed.FOUND, 10, "Ice that breaks, and passes it on.", "shatter", "cold_snap", "permafrost");
        add(Kind.GRAFTS, "cut_storm", "Overtime at the substation", 60, Deed.FOUND, 15, "More current, further.", "arc_reach", "overload", "thunderstep");
        add(Kind.GRAFTS, "cut_blood", "Donor drive", 60, Deed.BOSS, 2, "Pay in health. Get it back.", "crimson_pact", "last_stand", "hemorrhage");
        add(Kind.GRAFTS, "cut_void", "Night bloomers", 60, Deed.BOSS, 3, "For whoever would rather not be there.", "phase", "null_field", "singularity");
        add(Kind.GRAFTS, "cut_stone", "Foundations", 60, Deed.FLOOR, 4, "Stand still. Be hit. Enjoy it.", "aftershock", "retaliate", "avalanche");
        add(Kind.GRAFTS, "hybrids_1", "Companion planting", 90, Deed.FOUND, 20, "Five hybrids: two systems that take to each other.", "boiling_blood", "event_horizon", "obsidian_skin", "blood_moon", "night_watch");
        add(Kind.GRAFTS, "hybrids_2", "Unwise crosses", 120, Deed.FLOOR, 6, "Five more, and stranger.", "tenebrae", "struck_rope", "anchorite", "blood_mortar", "rolling_thunder");
        add(Kind.GRAFTS, "once_a_century", "Once a century", 150, Deed.WINS, 1, "Six that only flower for somebody who has seen the bottom.", "phoenix_down", "absolute_zero", "stormlord", "undying_rage", "echoes", "colossus");

        add(Kind.PROPERTY, "lost_commute", "Left on the tram", 50, Deed.BOSS, 4, "For people in a hurry.", "winged_sandals", "momentum_core", "sand_glass");
        add(Kind.PROPERTY, "lost_desk", "Cleared desks", 50, Deed.PROPERTY, 5, "For people with something to say.", "giant_slayer", "opening_gambit", "executioners_hood");
        add(Kind.PROPERTY, "lost_purse", "Down the back of the sofa", 60, Deed.PROPERTY, 10, "For people who hang on to things.", "golden_idol", "hoarders_ring", "merchants_seal");
        add(Kind.PROPERTY, "lost_park", "Under the park bench", 60, Deed.BOSS, 5, "For fine weather, and otherwise.", "storm_bottle", "mirror_shard", "wide_prism");
        add(Kind.PROPERTY, "lost_risks", "Do not hand in", 120, Deed.BOSS, 6, "Each of these cost its owner something.", "glass_heart", "berserk_mask", "vampire_fang");
        add(Kind.PROPERTY, "lost_hours", "The last day of work", 120, Deed.WINS, 1, "Nobody came back for them, and somebody should have.", "time_shard", "phylactery", "rift_crown");

        add(Kind.HELP, "habit_second_look", "Second look", 80, Deed.SHIFTS, 3, "Ask for other cuttings twice a floor instead of once.");
        add(Kind.HELP, "habit_heirloom", "Heirloom", 120, Deed.PROPERTY, 8, "Start each shift by choosing one of three pieces of lost property.");
    }

    public static String trade(PlayerClass c) {
        return TRADE + c.name();
    }

    public static Unlock get(String id) {
        return ALL.get(id);
    }

    public static Collection<Unlock> all() {
        return Collections.unmodifiableCollection(ALL.values());
    }

    public static List<Unlock> of(Kind k) {
        List<Unlock> l = new ArrayList<Unlock>();
        for (Unlock u : ALL.values()) if (u.kind == k) l.add(u);
        return l;
    }

    /** What has to be grown before this graft, relic or weapon turns up. Null if nothing has to, or if it comes with a trade. */
    public static Unlock by(String what) {
        return ALL.get(HELD.get(what));
    }

    /** What has to be grown before anybody but its own trade can use this skill. */
    public static Unlock by(Ability a) {
        PlayerClass o = owner(a);
        return a.slot < 2 ? ALL.get("cover_" + o.name()) : null;
    }

    /** The trade a skill belongs to. */
    public static PlayerClass owner(Ability a) {
        for (PlayerClass c : PlayerClass.values()) if (c.abilities[a.slot] == a) return c;
        throw new IllegalArgumentException(a + " belongs to nobody");
    }

    /** Whether somebody who has these can come across this graft, relic or weapon. Null has everything. */
    public static boolean open(Set<String> has, String what) {
        String by = HELD.get(what);
        return has == null || by == null || has.contains(by);
    }

    /** Whether a trade may take this skill down. The last skill always stays with its own. */
    public static boolean open(Set<String> has, PlayerClass c, Ability a) {
        PlayerClass o = owner(a);
        return o == c || a.slot < 2 && has != null && has.contains("cover_" + o.name());
    }
}
