package com.hoard.rpg;

import com.hoard.rpg.story.When;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/** Who sells what, and for how many candle-ends. */
public final class Shops {
    public static final class Ware {
        public final String shop, id, says;
        public final int cost;
        /** When it is on the shelf. */
        public final When when;

        Ware(String shop, String id, int cost, String when, String says) {
            this.shop = shop;
            this.id = id;
            this.cost = cost;
            this.when = When.of(when);
            this.says = says;
        }

        /** Whether one of them is all there will ever be. */
        public boolean once() {
            return id.startsWith("flask") || id.startsWith("point");
        }
    }

    private static final List<Ware> ALL = new ArrayList<Ware>();

    static {
        add("smith", "weapon.heron", 220, "", "Made it for a tall man. He got shorter.");
        add("smith", "weapon.briar", 260, "freed.hawthorn", "Two. Don't put them in the same pocket.");
        add("smith", "charm.bootnail", 90, "", "Out of my own boot.");
        add("smith", "charm.thimble", 110, "", "For the thumb. You'll see.");
        add("chandler", "weapon.candlewright", 240, "", "It's for trimming wicks. Very large wicks.");
        add("chandler", "weapon.snuffer", 280, "freed.dirge", "You will put it back where you found it.");
        add("chandler", "charm.tallow", 90, "", "Burnt at both ends, that one.");
        add("chandler", "charm.mothwing", 120, "", "They come for the light. I sweep them up.");
        add("chandler", "flask", 140, "", "Holds what the others hold. That's the point of it.");
        add("chandler", "flask.b", 320, "freed.hawthorn", "The last of the good glass.");
        add("inn", "rest", 4, "", "A bed. It's been slept in, but by nice people.");
        add("inn", "weapon.poacher", 60, "", "Somebody left it behind a door. In a hurry, I'd say.");
        add("inn", "weapon.crook", 60, "", "A shepherd paid with it. He'd run out of sheep.");
        add("inn", "weapon.squire", 60, "", "It was under the good table, holding it up.");
        add("inn", "charm.fork", 100, "", "It's a fork. It sort of hums.");
        add("handcart", "flask.c", 90, "", "A flask. Somebody kept a letter in it. It's been rinsed.");
        add("handcart", "charm.yesterday", 120, "", "That's yesterday. I've only the one, and it was a nice day.");
        add("handcart", "point.1", 60, "", "It's a thought. I had it for years and never used it.");
    }

    private Shops() {
    }

    private static void add(String shop, String id, int cost, String when, String says) {
        ALL.add(new Ware(shop, id, cost, when, says));
    }

    public static List<Ware> in(String shop) {
        List<Ware> l = new ArrayList<Ware>();
        for (Ware w : ALL) if (w.shop.equals(shop)) l.add(w);
        return l;
    }

    /** Null if they do not sell it. */
    public static Ware of(String shop, String id) {
        for (Ware w : ALL) if (w.shop.equals(shop) && w.id.equals(id)) return w;
        return null;
    }

    public static List<Ware> all() {
        return new ArrayList<Ware>(ALL);
    }

    /** Whether we have it already. */
    public static boolean had(Ware w, Collection<String> weapons, Collection<Charm> charms, Collection<String> armours) {
        String what = w.id.substring(w.id.indexOf('.') + 1);
        return w.id.startsWith("weapon.") ? weapons.contains(what) : w.id.startsWith("charm.") ? charms.contains(Charm.of(what)) : w.id.startsWith("armour.") && armours.contains(what);
    }
}
