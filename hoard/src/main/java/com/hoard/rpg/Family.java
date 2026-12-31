package com.hoard.rpg;

/** Five ways to fight, and each is a different game: in rhythm, reach, how one moves, and what goes wrong. */
public enum Family {
    SWORD("Sword and shield", "Three quick cuts. Raise the shield just in time and the blow is theirs to regret.", 4, 3, 3),
    GREAT("Greatsword", "Slow and wide. Swings on through being hit, and shoves crowds about.", 1, 4, 5),
    KNIVES("Twin knives", "Very quick, very near. Go through them, and open them from behind.", 5, 1, 1),
    BOW("Bow", "Draw and wait. The last instant of the draw is the one that counts.", 2, 5, 3),
    STAFF("Staff", "Bolts that find their way, a beam if you hold on. Fills Focus by itself.", 3, 5, 2);

    /** What people call it, what it is like, and one to five for how quick it is, how far it reaches and how heavy it lands. */
    public final String name, says;
    public final int quick, reach, heavy;

    Family(String name, String says, int quick, int reach, int heavy) {
        this.name = name;
        this.says = says;
        this.quick = quick;
        this.reach = reach;
        this.heavy = heavy;
    }

    public boolean melee() {
        return this == SWORD || this == GREAT || this == KNIVES;
    }
}
