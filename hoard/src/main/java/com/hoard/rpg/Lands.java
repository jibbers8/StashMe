package com.hoard.rpg;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;

/** What people call the places, and what they say about them. Kept by the name each is marked with in the country. */
public final class Lands {
    public static final class Land {
        /** As it is marked. */
        public final String mark;
        public final String name, says;
        /** A place within a region, so that leaving it is arriving back there. */
        public final boolean small;

        Land(String mark, String name, String says, boolean small) {
            this.mark = mark;
            this.name = name;
            this.says = says;
            this.small = small;
        }
    }

    private static final Map<String, Land> BY = new LinkedHashMap<String, Land>(), SINCE = new LinkedHashMap<String, Land>();

    static {
        add("region vale", "The Vale", "What is left of the afternoon", false);
        add("region highwick", "Highwick", "Four thousand candles, all of them paid for", true);
        add("region mirrormere", "Wickwater", "Good fishing, if you like to be watched", true);
        add("region underwick", "Underwick", "A market town, short of market", true);
        add("region rustwood", "The Rustwood", "Eleven years into the same autumn", false);
        add("region sorrow", "Old Sorrow", "The greatest oak there is. Somebody lives under it", true);
        add("region sallows", "The Sallows", "Mind the edge. There are several", false);
        add("region cold", "The Cold Hearths", "Nothing here will burn", false);
        add("region westering", "The Westering", "Where the evening is kept", false);
        add("region downs", "The Empty Downs", "Nobody was ever sure whose these were", false);
        add("camp westering 1", "The Last Beach", "Somebody has left a statue on it", true);
        add("camp rustwood 1", "The Wrecked Caravan", "Under new management", true);
        add("camp rustwood 2", "The Ring of Roots", "Goblins, and a fence they are proud of", true);
        add("camp rustwood 3", "Bodkin's Mill", "It used to do flour", true);
        add("camp cold 1", "The Miners' Camp", "Everybody left. Mostly", true);
        add("lair hawthorn", "Hawthorn's Hollow", "Walk softly. Then do not", true);
        add("lair dirge", "Saint Orrin's", "Services are suspended", true);
        add("lair kiln", "Kilnhall", "Kneel, and be warm", true);
        add("seat sorrel", "Sorrel's Hold", "Sixty of them, and one good chair", true);
        add("seat fenn", "Fenn's Court", "Supper is laid for everybody", true);
        add("seat amaranth", "The Evenhall", "Nobody here is ever late", true);
        add("lair vesper", "The Setting Sun", "It has been setting for some time", true);
        // And once whoever kept it is gone
        since("lair hawthorn", "hawthorn", "Hawthorn's Hollow", "It smells of flowers");
        since("region rustwood", "hawthorn", "The Rustwood", "It will have to be called something else");
        since("lair dirge", "dirge", "Saint Orrin's", "Nobody is waiting");
        since("lair kiln", "kiln", "Kilnhall", "The door is open. It has been taken off");
        since("region cold", "kiln", "The Cold Hearths", "Something here is burning");
        since("lair vesper", "vesper", "Where the Sun Was", "It has gone up");
        since("region westering", "vesper", "The Westering", "Where the evening was kept");
    }

    private Lands() {
    }

    private static void add(String mark, String name, String says, boolean small) {
        BY.put(mark, new Land(mark, name, says, small));
    }

    private static void since(String mark, String freed, String name, String says) {
        SINCE.put(mark + " " + freed, new Land(mark, name, says, BY.get(mark).small));
    }

    /** Null if nobody calls it anything. */
    public static Land of(String mark) {
        return BY.get(mark);
    }

    /** What is said of it now that these are free: "hawthorn", "kiln". */
    public static Land of(String mark, java.util.function.Predicate<String> freed) {
        for (String d : Beaten.ALL) if (SINCE.containsKey(mark + " " + d) && freed.test(d)) return SINCE.get(mark + " " + d);
        return of(mark);
    }

    public static Collection<Land> all() {
        return new ArrayList<Land>(BY.values());
    }
}
