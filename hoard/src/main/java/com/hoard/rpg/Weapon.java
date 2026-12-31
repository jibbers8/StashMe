package com.hoard.rpg;

/** A weapon with a name. What sets it apart from its family is a rule, kept by its id wherever that rule matters. */
public final class Weapon {
    /** How much harder it strikes for each visit to the smith, and how many of those there are. */
    public static final int MOST = 5;
    public final String id, name, says;
    /** How to use it, in five words or so. */
    public final String how;
    public final Family family;
    /** One to five, to compare by. */
    public final int quick, reach, heavy;
    /** How hard, how fast and how long it is at what its whole family does. Its own moves say so themselves. */
    public final float harm, pace, length;

    Weapon(String id, String name, Family family, String how, String says, double harm, double pace, double length) {
        this.id = id;
        this.name = name;
        this.family = family;
        this.says = says;
        this.how = how;
        this.harm = (float) harm;
        this.pace = (float) pace;
        this.length = (float) length;
        float time = 0, far = 0, hard = 0;
        java.util.List<Move> c = Moves.chain(id, family);
        for (Move m : c) {
            time += m.takes / c.size();
            hard += m.harm / c.size();
            far = Math.max(far, m.reach);
        }
        if (id.equals("threestring")) hard *= 5;
        quick = time < .2f ? 5 : time < .32f ? 4 : time < .55f ? 3 : time < 1 ? 2 : 1;
        reach = far < 3.2f ? 1 : far < 4.5f ? 2 : far < 8 ? 3 : far < 25 ? 4 : 5;
        heavy = hard < 7 ? 1 : hard < 13 ? 2 : hard < 28 ? 3 : hard < 50 ? 4 : 5;
    }

    /** What everything it does is multiplied by when the smith has seen to it so many times. */
    public float at(int level) {
        return 1 + .2f * Math.max(0, Math.min(MOST, level));
    }

    /** Whether there is a shield on the other arm. */
    public boolean shield() {
        return family == Family.SWORD && !is("candlewright") && !is("gatekeeper") && !is("heron");
    }

    /** Seconds until it is drawn back as far as it goes. */
    public float full() {
        return is("longwait") ? 1.5f : is("patience") ? 1 : is("gatekeeper") ? .5f : is("crook") ? .4f : .62f;
    }

    /** The harm of one of its blows. */
    public float harm(Move m, int level) {
        return m.harm * at(level) * (m.weapon == null ? harm : 1);
    }

    public float pace(Move m) {
        return m.weapon == null ? pace : 1;
    }

    public float reach(Move m) {
        return m.reach * (m.weapon == null ? length : 1);
    }

    public boolean is(String id) {
        return this.id.equals(id);
    }
}
