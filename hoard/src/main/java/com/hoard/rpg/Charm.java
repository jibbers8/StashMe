package com.hoard.rpg;

/** Small things worn on a string, three at a time. Each changes a rule, and none of them is a percentage. */
public enum Charm {
    KETTLE("Cracked Kettle", "Drinking lets off steam: everybody near is thrown back."),
    BOOTNAIL("Bootnail", "Land from a height and the ground passes it on to whoever is standing there."),
    MOTHWING("Moth Wing", "Sprinting in a fight costs half the wind."),
    TALLOW("Tallow Stub", "Burning enemies burst when they die, and pass it on."),
    RABBIT("Rabbit's Other Foot", "The blow that should kill you does not. Once, until you next rest."),
    THIMBLE("Thimble", "Blows taken on a guard fill Focus, and take half as much out of your arm."),
    WISHBONE("Wishbone", "A spell cast straight after a perfect parry is free."),
    CUCKOO("Cuckoo's Egg", "When you are nearly done for, a Second Self turns up by itself."),
    HOURGLASS("Stopped Hourglass", "A perfect parry stops everybody but you, for a second."),
    MAGPIE("Magpie Feather", "The last thing you killed makes your next blow a critical one."),
    SALT("Pinch of Salt", "Whatever shatters chills everybody beside it."),
    FORK("Toasting Fork", "Set off somebody charged, and for a while everything you do is quicker."),
    WHETSTONE("Wet Whetstone", "Change weapons, and the first blow of the new one lands like a heavy one."),
    DICE("Loaded Dice", "Every seventh blow is critical. Count."),
    PEBBLE("Pebble From Your Shoe", "Nothing knocks a drawn blow out of your hands."),
    BUTTON("Wizard's Button", "Go eight seconds without casting, and the next spell is free."),
    SLIPPER("Chewed Slipper", "Your dragon's blows set off whatever is burning, chilled or charged."),
    SNAIL("Snail Shell", "Your wind comes back even while the guard is up."),
    CORK("The Thirty-Ninth's Cork", "Every third flask you drink is still full afterwards. Count."),
    YESTERDAY("Jar of Yesterday", "Drink, and for two seconds nothing that happens to you has happened.");

    public final String id, name, says;
    public static final int WORN = 3;

    Charm(String name, String says) {
        id = name().toLowerCase(java.util.Locale.ROOT);
        this.name = name;
        this.says = says;
    }

    /** Null if there is no such thing. */
    public static Charm of(String id) {
        for (Charm c : values()) if (c.id.equals(id)) return c;
        return null;
    }
}
