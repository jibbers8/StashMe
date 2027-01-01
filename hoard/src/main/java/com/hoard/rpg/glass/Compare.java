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
    public static String heavy(Weapon w) {
        switch (w.id) {
            case "candlewright": return "Held back, all of its fire goes at once, along the ground.";
            case "gatekeeper": return "Held back, you run behind it, and so does everybody in the way.";
            case "heron": return "Held back, it is a lunge, twice as long as you are.";
            case "fetch": return "Held back, the shield stays where you sent it, and turns.";
            case "woodsplitter": return "Held back, the ground opens for thirteen steps and throws them up.";
            case "miller": return "Held down, it goes round, and round, and faster.";
            case "patience": return "Held back, it waits with you. Every blow you take goes into it.";
            case "floe": return "Held back, it freezes the ground, and whoever is on it.";
            case "wasps": return "Held back, it sticks in them. Sneak, and you are behind them.";
            case "briar": return "Held back, it catches hold, and brings them here.";
            case "threestring": return "It goes by itself. You go the other way.";
            case "kitestring": return "Held down. What sticks in a wall is sewn on as well.";
            case "crook": return "Held back, it fetches whoever you look at.";
            case "chandelier": return "Held down, it lights all seven, and the seventh makes them angry.";
            case "dowser": return "Held down, it is one long beam, and it goes on to the next.";
            case "snuffer": return "Held down, it breathes again.";
            default: return heavy(w.family);
        }
    }

    /** And of those that do as their kind does. */
    private static String heavy(Family f) {
        switch (f) {
            case SWORD: return "Held back, the blow comes down on their guard. The shield turns whatever it meets in time.";
            case GREAT: return "Held back, it splits the ground in front of you.";
            case KNIVES: return "Held back, you go through them and out behind.";
            case BOW: return "Let go just as the string is full, and it goes through everybody in the way.";
            default: return "Held down, it is one long beam.";
        }
    }
}
