package com.hoard.rpg;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Every weapon there is. */
public final class Weapons {
    private static final Map<String, Weapon> BY = new LinkedHashMap<String, Weapon>();

    static {
        add("squire", "The Squire's Sword", Family.SWORD, "Three cuts. Block. Repeat.", "Two cuts, and a third that carries you a step in. Issued to people who are not expected to need it.", 1, 1, 1);
        add("candlewright", "Candlewright", Family.SWORD, "Keep hitting. Never be hit.", "Every cut that lands feeds the flame, and the flame is the blade. Being hit blows it out. So does the heavy blow, which throws all of it.", .9, 1.1, 1);
        add("gatekeeper", "The Gatekeeper", Family.SWORD, "Walk in behind it. Slam.", "Push with it, then bring it down. What you turn in time goes back to them through the ground.", 1.2, .8, .9);
        add("heron", "Heron", Family.SWORD, "Stab with the last inch.", "Only ever the point, and you are a step back before they look down. The last of the blade hurts twice as much as the rest.", .9, 1.1, 1.25);
        add("fetch", "Fetch", Family.SWORD, "Throw it. Catch it. Throw.", "The shield goes from one to the next and comes home. Press again just as it does, and it goes harder.", .8, 1.1, .85);
        add("woodsplitter", "Woodsplitter", Family.GREAT, "Two chops, straight down. Aim.", "It does one thing. The second time it does it, the ground opens for some way behind them.", 1.1, 1, 1);
        add("miller", "The Miller's Arm", Family.GREAT, "Do not stop.", "Each time round is quicker than the last, and it takes you with it. Starting is slow. Stopping is worse.", .85, 1.05, 1.2);
        add("patience", "Patience", Family.GREAT, "Hold it up. Take the hit. Once.", "One blow, and nothing in the world will stop it. Whatever they do to you while it is on its way up, it remembers.", 1.4, .8, 1.1);
        add("floe", "Floe", Family.GREAT, "Skate through. The third freezes.", "It lays its own ice. Go where you like on it, and cut whatever you pass.", .9, 1.1, .95);
        add("longdrop", "The Long Drop", Family.GREAT, "Up with it. Then down.", "The first blow throws you up after it. The second is the way down. The further, the wider.", 1.2, .9, 1);
        add("cutpurses", "The Cutpurses", Family.KNIVES, "Get behind them. Take everything.", "Five cuts before most people have managed one. From behind, every one of them finds something.", .9, 1.1, .9);
        add("wasps", "The Wasps", Family.KNIVES, "Throw both. Wait for them.", "Out of the hand, and home by themselves. Hold to throw one so that it sticks; sneak, and the other goes and finds it.", 1, 1, 1);
        add("briar", "Briar and Bramble", Family.KNIVES, "Whips. Count to nine.", "Five blocks of thorn. Eight cuts without being hit yourself, and the ninth tears all of them open again.", 1.1, .8, 1.6);
        add("flintsteel", "Strike-a-Light", Family.KNIVES, "Left. Right. Both. In time.", "One, two, and both together. Keep the beat and it strikes a spark. Run past somebody, and they have one too.", 1, 1, 1);
        add("poacher", "The Poacher's Bow", Family.BOW, "Let go at the glint.", "A perfect shot goes through, and on to the next one.", 1, 1, 1);
        add("threestring", "Three String", Family.BOW, "Get close. It kicks.", "Five arrows at once, in a fan, for as far as a long table. It throws you back about half as far.", .85, 1.05, 1);
        add("kitestring", "Kite String", Family.BOW, "Hold. Sew them together.", "No draw at all, just darts, and lightning between every one that sticks. A wall will do for one end.", .9, 1, 1);
        add("longwait", "The Long Wait", Family.BOW, "Stand still. One shot.", "It cannot be drawn walking, or quickly. When it is drawn, time waits too. One arrow, through everybody.", 1.3, .72, 1);
        add("crook", "The Crook", Family.STAFF, "Bolts. Hold to fetch one.", "It was a shepherd's. Hold, let go, and whoever you were looking at comes along.", 1, 1, 1);
        add("chandelier", "Chandelier", Family.STAFF, "Light seven. Then stop.", "Each press lights another over your head. Stop, and they stop waiting.", .95, 1.05, 1);
        add("dowser", "Dowser", Family.STAFF, "Hold it on them. Walk.", "One long beam that never misses, and goes on from whoever it touches to whoever is next.", 1, 1, 1);
        add("snuffer", "The Snuffer", Family.STAFF, "Breathe in. Breathe out.", "It draws in everyone in front of you, and then goes out. Loudly.", 1.05, .95, 1);
    }

    private Weapons() {
    }

    private static void add(String id, String name, Family f, String how, String says, double harm, double pace, double length) {
        if (BY.put(id, new Weapon(id, name, f, how, says, harm, pace, length)) != null) throw new IllegalStateException(id + " twice");
    }

    /** Never null: anything unknown is the squire's sword, which is what one is left with. */
    public static Weapon of(String id) {
        Weapon w = BY.get(id);
        return w == null ? BY.get("squire") : w;
    }

    public static boolean has(String id) {
        return BY.containsKey(id);
    }

    public static List<Weapon> all() {
        return Collections.unmodifiableList(new ArrayList<Weapon>(BY.values()));
    }
}
