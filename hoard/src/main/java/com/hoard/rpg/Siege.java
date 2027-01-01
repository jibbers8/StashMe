package com.hoard.rpg;

import com.hoard.rpg.story.Facts;

import java.util.ArrayList;
import java.util.List;

/**
 * The night the Gilded came to Highwick, as far as it can be reckoned out beforehand: in what order things happen, who stands beside us, and
 * who comes, and how many at a time. Where and how is {@link com.hoard.game.foe.Siege}.
 */
public final class Siege {
    /** What it is called in quests.txt and on every flag. */
    public static final String QUEST = "siege";

    /** One after another. Whoever loses begins the one he is in again, and never an earlier one. */
    public enum Stage {
        /** Nothing, and then lights. */
        NIGHT("", "wall"),
        /** Ladders. */
        WALL("causeway", "wall"),
        /** It holds. */
        GATE("gate", "court"),
        /** It was opened. */
        COURT("court", "court"),
        /** Somebody is in there already. */
        HALL("", "hall"),
        WON("", "court");

        /** What is ours once it is over, as {@code Deeds.HELD} says it, or nothing. */
        public final String holds;
        /** Where it is fought. */
        public final String ground;

        Stage(String holds, String ground) {
            this.holds = holds;
            this.ground = ground;
        }

        public Stage next() {
            return values()[Math.min(ordinal() + 1, values().length - 1)];
        }

        public static Stage of(String name) {
            for (Stage s : values()) if (s.name().equalsIgnoreCase(name)) return s;
            return null;
        }
    }

    private Siege() {
    }

    /** What the quest's step means for us: 1 is the council, 6 the Queen afterwards. Null when there is nothing to fight. */
    public static Stage at(int step) {
        return step == 2 ? Stage.NIGHT : step == 3 ? Stage.GATE : step == 4 ? Stage.COURT : step == 5 ? Stage.HALL : null;
    }

    /** Never more of our own than this, or there is nothing left for us to do and nowhere to stand. */
    public static final int MOST = 9, MOST_UP = 7;

    /**
     * Who stands beside us, the front ones first. The Queen has a few of her own; all the rest are there because of what one has done. Those one has
     * won over all stand where one put them at the council, and half of them anywhere else.
     */
    public static List<String> ours(Stage s, Facts f) {
        List<String> l = new ArrayList<String>(), won = new ArrayList<String>();
        boolean wall = s.ground.equals("wall");
        for (String k : wall ? new String[]{"crown guard", "crown bowman", "crown guard", "crown bowman"} : new String[]{"crown guard", "crown guard", "crown bowman"}) l.add(k);
        if (s == Stage.HALL) return l;
        if (f.flag("sorrel.spared")) for (String k : new String[]{"leaving bowman", "leaving billman", "leaving bowman"}) won.add(k);
        if (f.flag("felled.hald")) for (String k : new String[]{"marrow hammerman", "marrow shieldman"}) won.add(won.size() / 2, k);
        if (f.flag("dead.sworn")) for (String k : new String[]{"fenn knight", "fenn knight", "fenn knight"}) won.add(won.size() / 2, k);
        // Three places she offers, and the wall has the causeway under it: that is two of them.
        boolean here = f.flag("plan.court") ? !wall : f.flag("plan.wall") || f.flag("plan.causeway") ? wall : wall;
        int many = here ? won.size() : (won.size() + 1) / 2;
        for (int i = 0; i < many && l.size() < (wall ? MOST_UP : MOST); i++) l.add(won.get(i));
        return l;
    }

    /** How many of them may be at it at once, for so many of us. Few who matter are worth more than a crowd. */
    public static int atOnce(Stage s, int players) {
        int n = s == Stage.WALL ? 6 : s == Stage.GATE ? 6 : s == Stage.COURT ? 8 : 4;
        return n + 2 * (Math.max(1, Math.min(4, players)) - 1);
    }

    /** How many ladders are laid against the wall in all, and how many stand there at a time. */
    public static int ladders(Stage s, int players) {
        return (s == Stage.WALL ? 5 : s == Stage.GATE ? 3 : 0) + Math.max(0, Math.min(4, players) - 1);
    }

    public static int laddersAtOnce(Stage s, int players) {
        return s == Stage.WALL && players > 2 ? 3 : 2;
    }

    /** Who comes up this ladder, one after another. */
    public static String[] crew(Stage s, int ladder) {
        if (s == Stage.GATE) return ladder == 1 ? new String[]{"gilded pike", "gilded knight"} : new String[]{"gilded pike", "gilded pike"};
        return ladder == 0 ? new String[]{"gilded pike", "gilded pike"} : ladder % 2 == 1 ? new String[]{"gilded pike", "gilded knight", "gilded pike"} : new String[]{"gilded pike", "gilded pike", "gilded pike"};
    }

    /** Who comes through the gate, all of one line at once, the next when most of these are down. */
    public static String[][] waves(Stage s, int players) {
        String[][] w = s == Stage.COURT ? new String[][]{
                {"gilded pike", "gilded pike", "gilded lamp", "gilded pike"},
                {"gilded knight", "gilded pike", "gilded archer", "gilded pike", "gilded lamp"},
                {"gilded champion", "gilded pike", "gilded archer", "gilded pike"}}
                : s == Stage.HALL ? new String[][]{{"gilded knight", "gilded lamp", "gilded pike"}} : new String[0][];
        int more = Math.max(0, Math.min(4, players) - 1);
        for (int i = 0; i < w.length; i++) {
            String[] n = java.util.Arrays.copyOf(w[i], w[i].length + more);
            for (int k = 0; k < more; k++) n[w[i].length + k] = k % 2 == 0 ? "gilded pike" : "gilded knight";
            w[i] = n;
        }
        return w;
    }

    /** What a soldier's blow does to another soldier, as against what it does to us: they hold one another up, and we decide it. */
    public static final float AMONG = .3f;

    /** Seconds the night before takes, from the first light to the first ladder, and when in it the horn goes. */
    public static final double NIGHT = 46, FIRST = 5, HORN = 33;

    /** How fast they come, in blocks a second, and how long after one lamp the next behind it is lit. */
    public static final double MARCH = 2.9, KINDLES = .42;

    /** How far the first of them still has to go, so many seconds into the night. */
    public static double left(double seconds) {
        return Math.max(0, NIGHT - seconds) * MARCH;
    }

    /** How bright this one of their lamps burns by then, 0 to 1, the first being 0. They are lit from the front to the back, so that the line grows out into the dark. */
    public static double lit(int lamp, double seconds) {
        return Math.max(0, Math.min(1, (seconds - FIRST - lamp * KINDLES) / .8));
    }
}
