package com.hoard.rpg;

/** The great ones of the realm, as they are announced. By the names of their kinds, see {@link Beaten#LORDS}; and the one on the throne. */
public enum Lord {
    SORREL("sorrel", "Captain Wat Sorrel", "who walked off the wall", House.LEAVINGS),
    HALD("hald", "Lord Hald Marrow", "Lord of Kilnhall", House.MARROW),
    FENN("fenn", "Lord Edric Fenn", "nine years drowned, and still at table", House.FENN),
    ORLA("orla", "Dame Orla", "First Sword of Highwick", House.CROWN),
    AMARANTH("amaranth", "Amaranth", "who was Prince Alder", House.GILDED),
    MAUD("queen", "Queen Maud", "Lady of Highwick and the four thousand candles", House.CROWN);

    public final String id, name, seat;
    public final House house;

    Lord(String id, String name, String seat, House house) {
        this.id = id;
        this.name = name;
        this.seat = seat;
        this.house = house;
    }

    /** Null if nobody of that name has anything to be announced for. */
    public static Lord of(String id) {
        for (Lord l : values()) if (l.id.equals(id)) return l;
        return null;
    }
}
