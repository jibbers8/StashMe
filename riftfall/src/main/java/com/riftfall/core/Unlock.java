package com.riftfall.core;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Something that is not in the game until somebody grows it on the Seedling. These add choices, never strength: whoever
 * has all of them should be no harder to kill than whoever has none.
 */
public final class Unlock {
    public enum Kind {
        TOOL("Tools", "Turns up on shift, and anybody can start with it."),
        SKILLS("Cover shifts", "Any trade may take these skills down in place of its own."),
        GRAFTS("Cuttings", "Grafts the city can offer from now on."),
        PROPERTY("Lost property", "Turns up in lockers and shops from now on."),
        PLACES("Places", "Somewhere to come across on shift. One person in a party who has grown it is enough."),
        HELP("Habits", "A small change to how a shift goes.");

        public final String label, text;

        Kind(String label, String text) {
            this.label = label;
            this.text = text;
        }
    }

    /** What has to have happened first. */
    public enum Deed {
        NONE("", ""), SHIFTS("Finish %d shift", "Finish %d shifts"), FLOOR("Reach floor %d", "Reach floor %d"), BOSS("", ""), KILLS("See to %d", "See to %d"),
        WINS("Get to the bottom", "Get to the bottom %d times"), HEAT("Get to the bottom with %d complaint", "Get to the bottom with %d complaints"),
        FOUND("Find %d graft", "Find %d different grafts"), PROPERTY("Find %d piece of lost property", "Find %d different pieces of lost property");

        private final String one, many;

        Deed(String one, String many) {
            this.one = one;
            this.many = many;
        }
    }

    public final String id, label, text;
    public final Kind kind;
    public final int cost;
    public final Deed deed;
    /** How much of the deed; for BOSS, whose floor, counted from one. */
    public final int needs;
    /** Ids of grafts or relics, or names of weapons, trades or places, by kind. */
    public final List<String> holds;

    Unlock(Kind kind, String id, String label, int cost, Deed deed, int needs, String text, String... holds) {
        this.kind = kind;
        this.id = id;
        this.label = label;
        this.cost = cost;
        this.deed = deed;
        this.needs = needs;
        this.text = text;
        this.holds = Collections.unmodifiableList(Arrays.asList(holds));
    }

    public boolean ready(Tally t) {
        return progress(t) >= needs;
    }

    /** How far along the deed is, never more than it needs. */
    public int progress(Tally t) {
        int n;
        switch (deed) {
            case SHIFTS: n = t.runs; break;
            case FLOOR: n = t.bestFloor; break;
            case BOSS: return t.felled(needs - 1) ? needs : 0;
            case KILLS: n = t.kills; break;
            case WINS: n = t.wins; break;
            case HEAT: n = t.maxHeat; break;
            case FOUND: n = t.grafts; break;
            case PROPERTY: n = t.property; break;
            default: return needs;
        }
        return Math.min(n, needs);
    }

    /** "Reach floor 4". Empty if nothing has to be done. bosses are their names by floor, which core does not know. */
    public String deed(String[] bosses) {
        if (deed == Deed.NONE) return "";
        if (deed == Deed.BOSS) return "Put an end to " + bosses[needs - 1];
        return String.format(needs == 1 ? deed.one : deed.many, needs);
    }
}
