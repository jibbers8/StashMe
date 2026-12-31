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
        add("squire", "The Squire's Sword", Family.SWORD, "The third cut carries you a step in. Issued to people who are not expected to need it.", 1, 1, 1);
        add("candlewright", "Candlewright", Family.SWORD, "The third cut sets fire to whatever it touches.", .95, 1, 1);
        add("gatekeeper", "The Gatekeeper", Family.SWORD, "A perfect parry goes on through the ground, and puts everybody behind it on their backs.", 1.05, .94, 1);
        add("heron", "Heron", Family.SWORD, "The heavy blow is a thrust, twice as long, through as many as are standing in line.", .9, 1.1, 1.12);
        add("fetch", "Fetch", Family.SWORD, "Strike with the shield up and you throw it. It goes from one to the next, and comes back.", 1, 1, 1);
        add("woodsplitter", "Woodsplitter", Family.GREAT, "The crack from a heavy blow runs three times as far, and throws whoever it goes under.", 1, 1, 1);
        add("miller", "The Miller's Arm", Family.GREAT, "Keep hold of the heavy blow and it goes round, and round, and round.", .9, 1.05, 1);
        add("patience", "Patience", Family.GREAT, "Be hit while drawing back, and the blow that follows is twice the blow.", 1, .95, 1.05);
        add("floe", "Floe", Family.GREAT, "A heavy blow leaves everything near it chilled, itself included. Do it again.", .95, 1, 1);
        add("longdrop", "The Long Drop", Family.GREAT, "Strike in the air and you come down with it. The further you fell, the wider it goes.", 1.1, .92, 1.05);
        add("cutpurses", "The Cutpurses", Family.KNIVES, "Opening a mark from behind gives you back the dodge that put you there.", 1, 1, 1);
        add("wasps", "The Wasps", Family.KNIVES, "The heavy blow throws one. Dodge while it is stuck in somebody, and you are where it is.", .95, 1.05, 1);
        add("briar", "Briar and Bramble", Family.KNIVES, "Eight cuts without being hit yourself, and the ninth tears all of them open again.", .9, 1.1, 1);
        add("flintsteel", "Flint and Steel", Family.KNIVES, "Dodge through somebody and they catch fire.", 1, 1, 1);
        add("poacher", "The Poacher's Bow", Family.BOW, "A perfect shot goes through, and on to the next one.", 1, 1, 1);
        add("threestring", "Three String", Family.BOW, "A perfect shot is three arrows.", .85, 1.05, 1);
        add("kitestring", "Kite String", Family.BOW, "Lightning runs between your arrows, wherever they are stuck.", .9, 1, 1);
        add("longwait", "The Long Wait", Family.BOW, "Draws slowly, holds its perfect moment for as long as you do, and time holds with it.", 1.3, .72, 1);
        add("crook", "The Crook", Family.STAFF, "Every fifth bolt is a big one. It was a shepherd's, and it still likes to bring things back.", 1, 1, 1);
        add("chandelier", "Chandelier", Family.STAFF, "Hold, and the bolts wait round your head, up to seven. Let go, and they stop waiting.", .95, 1.05, 1);
        add("dowser", "Dowser", Family.STAFF, "The beam goes on from whoever it touches to whoever is next.", 1, 1, 1);
        add("snuffer", "The Snuffer", Family.STAFF, "The end of the beam draws them all in together, and then goes out. Loudly.", 1.05, .95, 1);
    }

    private Weapons() {
    }

    private static void add(String id, String name, Family f, String says, double harm, double pace, double length) {
        if (BY.put(id, new Weapon(id, name, f, says, harm, pace, length)) != null) throw new IllegalStateException(id + " twice");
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
