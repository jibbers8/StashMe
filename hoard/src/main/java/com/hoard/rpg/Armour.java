package com.hoard.rpg;

/** What we go about in. Each has a rule of its own, and its own sleeves. */
public enum Armour {
    QUILT("Squire's Quilting", "Mostly stuffing. After one blow, the next takes longer to get through.", .06f),
    PLATE("Dead Knight's Plate", "A guard costs your arm nothing from small blows. You do not sprint so fast.", .3f),
    RUSTLEAF("Rustleaf Leathers", "You sprint faster than anybody should.", .1f),
    CHANDLER("Chandler's Coat", "Stand still a moment and Focus fills by itself.", .06f),
    DROWNED("Drowned Mail", "Water does not slow you, and your first blow out of it chills.", .18f),
    SLAG("Slagplate", "Whoever hits you from close enough catches fire.", .26f);

    public final String id, name, says;
    /** How much of a blow it keeps out. */
    public final float keeps;

    Armour(String name, String says, float keeps) {
        id = name().toLowerCase(java.util.Locale.ROOT);
        this.name = name;
        this.says = says;
        this.keeps = keeps;
    }

    /** Never null. */
    public static Armour of(String id) {
        for (Armour a : values()) if (a.id.equals(id)) return a;
        return QUILT;
    }
}
