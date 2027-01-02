package com.hoard.rpg.quarrel;

import com.hoard.rpg.House;

/** Something that has happened between two houses, for whoever tells it at the inn. */
public final class News {
    /** A holding has changed hands by steel, for money, or because nobody was left there; they were turned away; a cart was robbed by others, or by one of us; they came to terms on the road; a bride went by; a dead man; a ram. */
    public enum Kind { TAKEN, BOUGHT, FOUND, HELD, ROBBED, OURS, TERMS, BRIDE, COFFIN, RAM }

    public final Kind kind;
    /** Who did it, and to whom; the same twice if there is no other. */
    public final House by, to;
    /** Where, or null for on the road. */
    public final Hold hold;
    /** What about: salt, a ram. */
    public final String what;
    /** When, in seconds of the quarrel; and a number that says what is got wrong in the telling. */
    public final int when, odd;

    News(Kind kind, House by, House to, Hold hold, String what, int when, int odd) {
        this.kind = kind;
        this.by = by;
        this.to = to;
        this.hold = hold;
        this.what = what;
        this.when = when;
        this.odd = odd;
    }
}
