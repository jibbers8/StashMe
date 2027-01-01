package com.hoard.rpg;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;

/** Things one carries for somebody, by id: what they are called and what is to be said about them. */
public final class Items {
    public static final class Item {
        public final String id, name, says;

        Item(String id, String name, String says) {
            this.id = id;
            this.name = name;
            this.says = says;
        }
    }

    private static final Map<String, Item> BY = new LinkedHashMap<String, Item>();

    static {
        add("egg", "An Egg", "Warm. It turns over when you are not looking.");
        add("bolt", "A Blue-Feathered Bolt", "Castle work. Everything else they shot at us had chicken on it.");
        add("eel", "The Eel Ring", "Lord Fenn's. Wet on the inside, however long one wears it.");
        add("token", "The Hammer Token", "Lord Marrow's. It is warmer than the hand that holds it.");
        add("ring", "A Knight's Ring", "There are initials inside. Somebody has worn them nearly smooth.");
        add("ledger", "The Reeve's Ledger", "Eleven years of what everybody owes. It has a ribbon.");
        add("letter", "A Small Private Letter", "It begins \"Your Majesty\" nine times, and eight of them are crossed out.");
        add("ladle", "A Ladle With a Dent", "The dent was a good soup.");
        add("sample", "A Faulty Candle", "There is nothing wrong with it at all.");
        add("pipe", "The Lowest Note", "It hums, near water. You feel it in your teeth.");
        add("longcandle", "The Long Candle", "Four feet of beeswax. House Marrow may not turn away whoever brings a light.");
        add("oil", "Lamp Oil", "From the wreck. It smells of herring.");
        add("flask", "A Flask", "One more swallow between hearths.");
        add("point", "Something Learned", "A skill to choose.");
    }

    private Items() {
    }

    private static void add(String id, String name, String says) {
        BY.put(id, new Item(id, name, says));
    }

    /** Never null. */
    public static Item of(String id) {
        Item i = BY.get(id);
        return i == null ? new Item(id, id, "") : i;
    }

    public static Collection<Item> all() {
        return BY.values();
    }
}
