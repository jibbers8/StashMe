package com.hoard.rpg.glass;

import com.hoard.rpg.Family;
import com.hoard.rpg.Weapon;

import java.util.ArrayList;
import java.util.List;

/** How one weapon is next to another, in words. */
public final class Compare {
    private Compare() {
    }

    private static void add(List<String> l, int by, String more, String less) {
        if (by == 0) return;
        String s = by > 0 ? more : less;
        l.add(Math.abs(by) >= 3 ? "far " + s : Math.abs(by) == 2 ? "much " + s : s);
    }

    /** "Slower, much heavier, reaches further." Or that there is nothing in it. */
    public static String words(Weapon now, int nowLevel, Weapon then, int thenLevel) {
        List<String> l = new ArrayList<String>();
        add(l, then.quick - now.quick, "quicker", "slower");
        add(l, then.reach - now.reach, "longer", "shorter");
        int heavy = then.heavy - now.heavy;
        add(l, heavy == 0 && then.family == now.family ? Float.compare(Math.round(then.at(thenLevel) * 10), Math.round(now.at(nowLevel) * 10)) : heavy, "heavier", "lighter");
        if (l.isEmpty()) return "Much the same in the hand.";
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < l.size(); i++) b.append(i == 0 ? "" : i == l.size() - 1 ? " and " : ", ").append(l.get(i));
        return b.substring(0, 1).toUpperCase() + b.substring(1) + ".";
    }

    /** What holding the blow down does. */
    public static String heavy(Family f) {
        switch (f) {
            case SWORD: return "Held back, the blow comes down on their guard. The shield turns whatever it meets in time.";
            case GREAT: return "Held back, it splits the ground in front of you.";
            case KNIVES: return "Held back, you go through them and out behind.";
            case BOW: return "Let go just as the string is full, and it goes through everybody in the way.";
            default: return "Held down, it is one long beam.";
        }
    }
}
