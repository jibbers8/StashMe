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
    /** The one that holds a graft, a relic, a weapon or a place back. What is not in here is there from the start. */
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
        // The first of these need nothing done, so that whoever dies on their first shift comes home to something they can grow. After
        // that the deeds are what anybody does by playing on, and the last few are to be aimed at.
        add(Kind.PLACES, "place_raffle", "Raffle night", 20, Deed.NONE, 0, "Some Help Points sell tickets. Double or quits, more or less.", "RAFFLE");
        add(Kind.PLACES, "place_bounty", "Marked for removal", 20, Deed.SHIFTS, 2, "Some fights are over when one marked champion is.", "BOUNTY");
        add(Kind.PLACES, "place_staff", "Staff only", 50, Deed.FLOOR, 2, "Some walls sound hollow. There is a room behind, and it is stocked for staff.", "SECRET");
        add(Kind.PLACES, "place_pool", "The wishing pool", 60, Deed.SHIFTS, 5, "A Help Point with credit at the bottom. Reach in, or make a wish.", "POOL");
        add(Kind.PLACES, "place_exchange", "Returns desk", 75, Deed.FOUND, 24, "A Help Point that takes a graft back and gives you a rarer one.", "EXCHANGE");
        add(Kind.PLACES, "place_parcel", "Unclaimed", 110, Deed.PROPERTY, 12, "A Help Point with a parcel on it. It has your name on. Opening it costs you.", "PARCEL");

        add(Kind.TOOL, "tool_scythe", "Verge Cutter", 65, Deed.KILLS, 200, "Slow, wide, and sharpest at the far edge.", "SOUL_SCYTHE");
        add(Kind.TOOL, "tool_maul", "Hydrant Maul", 85, Deed.BOSS, 1, "The slowest thing in the city, and the last thing in most fights.", "GRAVEHAMMER");
        add(Kind.TOOL, "tool_sprayer", "Spore Sprayer", 100, Deed.BOSS, 3, "Hold it on one thing and it digs.", "VOID_REPEATER");
        add(Kind.TOOL, "tool_pole", "Lamplighter's Pole", 120, Deed.BOSS, 4, "Call fireflies. Let them all go at once.", "STARWAND");

        add(Kind.SKILLS, "cover_VANGUARD", "Conductor's cover", 25, Deed.SHIFTS, 1, "Move Down, Please and Doors Closing, for everybody.", "VANGUARD");
        add(Kind.SKILLS, "cover_BERSERKER", "Surgeon's cover", 25, Deed.SHIFTS, 3, "Crown Thinning and Hard Prune, for everybody.", "BERSERKER");
        add(Kind.SKILLS, "cover_RANGER", "Cleaner's cover", 35, Deed.SHIFTS, 4, "Clean Sweep and Wet Floor, for everybody.", "RANGER");
        add(Kind.SKILLS, "cover_SHADE", "Medic's cover", 60, Deed.FLOOR, 3, "House Call and Quiet Ward, for everybody.", "SHADE");
        add(Kind.SKILLS, "cover_PYROMANCER", "Beekeeper's cover", 60, Deed.FLOOR, 4, "Hot Honey and Beeline, for everybody.", "PYROMANCER");
        add(Kind.SKILLS, "cover_STORMCALLER", "Electrician's cover", 70, Deed.FLOOR, 5, "Daisy Chain and Charging Point, for everybody.", "STORMCALLER");

        // Each has a graft of its own in it, because a hybrid may take several shifts to come up.
        add(Kind.GRAFTS, "cut_ember", "Dry season", 25, Deed.FOUND, 5, "Fires that spread, fires that go off, and what to stand behind.", "wildfire", "fever_pitch", "obsidian_skin");
        add(Kind.GRAFTS, "cut_frost", "Cold chain", 40, Deed.FOUND, 10, "Leave ice behind you. Keep count of your blows.", "hoarfrost_step", "cold_snap", "blood_moon");
        add(Kind.GRAFTS, "cut_storm", "Overtime at the substation", 55, Deed.FOUND, 17, "More current than anything here is rated for.", "overload", "plasma", "superconductor");
        add(Kind.GRAFTS, "cut_blood", "Donor week", 75, Deed.BOSS, 2, "Pay in health. Get it back.", "crimson_pact", "grave_pact");
        add(Kind.GRAFTS, "cut_stone", "Hard standing", 85, Deed.FLOOR, 4, "Wear more. Be hit. Enjoy it.", "retaliate", "avalanche", "rolling_thunder", "blood_mortar");
        add(Kind.GRAFTS, "cut_void", "Public meeting", 100, Deed.BOSS, 5, "Everybody is asked to gather round, and nobody is to throw anything.", "singularity", "null_field", "night_watch", "tenebrae");
        add(Kind.GRAFTS, "once_a_century", "Once a century", 150, Deed.WINS, 1, "Two that only flower for somebody who has seen the bottom.", "stormlord", "undying_rage");

        add(Kind.PROPERTY, "lost_park", "Under the park bench", 20, Deed.NONE, 0, "Left behind by people who came for the day.", "hunters_lens", "mirror_shard");
        add(Kind.PROPERTY, "lost_canteen", "The canteen floor", 40, Deed.PROPERTY, 4, "Lunch, and the bill for it.", "field_rations", "adrenal_gland");
        add(Kind.PROPERTY, "lost_purse", "Down the back of the sofa", 70, Deed.PROPERTY, 8, "For people who hang on to things.", "golden_idol", "twin_souls");
        add(Kind.PROPERTY, "lost_risks", "Do not hand in", 110, Deed.BOSS, 6, "Each of these cost its owner something.", "vampire_fang", "berserk_mask");
        add(Kind.PROPERTY, "lost_hours", "The last day of work", 140, Deed.HEAT, 3, "Nobody came back for them, and somebody should have.", "time_shard", "rift_crown");

        add(Kind.HELP, "habit_second_look", "Second look", 65, Deed.SHIFTS, 6, "Ask for other cuttings twice a floor instead of once.");
        add(Kind.HELP, "habit_heirloom", "Heirloom", 120, Deed.PROPERTY, 15, "Start each shift by choosing one of three pieces of lost property.");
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

    /** Whether somebody who has these can come across this graft, relic, weapon or place. Null has everything. */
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
