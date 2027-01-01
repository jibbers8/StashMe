package com.hoard.rpg.story;

import java.util.List;
import java.util.function.Predicate;

/** What has become of the two people on the road who needed somebody: a knight against a tree, and a woman with a handcart. */
public final class Wayside {
    /** The shelf that is only ever open once, in the road. */
    public static final String CART = "handcart";

    /** Against his tree; at the castle, and has not seen us yet; at the castle for good; or gone, and his helmet is there. */
    public enum Knight {TREE, WAITS, HOME, HELMET}

    private Wayside() {
    }

    /** What we did for him counts, whatever became of the rest of it. */
    public static Knight knight(Predicate<String> flag) {
        if (flag.test("knight.helped")) return flag.test("got.knight") || flag.test("knight.paid") ? Knight.HOME : Knight.WAITS;
        return flag.test("play.knight") ? Knight.HELMET : Knight.TREE;
    }

    /** He can be given one flask, by one of us, once. */
    public static boolean gives(Predicate<String> flag, int flasks) {
        return flasks > 0 && knight(flag) == Knight.TREE;
    }

    /** What he brings: a ring is no use to anybody once they have all been counted. */
    public static String[] brings(String[] all, boolean counted) {
        if (!counted) return all;
        List<String> l = new java.util.ArrayList<String>();
        for (String e : all) if (!e.equals("give:item.ring") && !e.equals("begin:forty")) l.add(e);
        return l.toArray(new String[0]);
    }

    /** With his cork in it, every third flask is still full. Count. */
    public static boolean stays(boolean cork, int drunk) {
        return cork && drunk > 0 && drunk % 3 == 0;
    }
}
