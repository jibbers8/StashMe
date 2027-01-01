package com.hoard.rpg;

import java.util.Collection;

/** The board: three branches of eight, two to a row. Each is something new to do, or a rule that no longer holds. */
public enum Skill {
    RIPOSTE(Branch.BLADE, 0, "Riposte", "Strike straight after a parry: a thrust that is always critical."),
    DASHCUT(Branch.BLADE, 0, "Parting Cut", "Strike out of a sprint, and the whole run goes into it."),
    PLUNGE(Branch.BLADE, 1, "Come Down On", "Strike in the air while looking down, and arrive blade first."),
    LAUNCH(Branch.BLADE, 1, "Up You Get", "Strike as you jump. Small enemies come up with you."),
    HITBACK(Branch.BLADE, 2, "Hit Back", "Hit somebody soon after you are hurt, and some of it comes back."),
    FOLLOW(Branch.BLADE, 2, "And Another Thing", "Kill something, and the next blow comes at once and reaches further."),
    DEEPER(Branch.BLADE, 3, "To the Hilt", "Every cut of a chain lands harder than the last, for as long as nothing breaks it."),
    RECKONER(Branch.BLADE, 3, "Let Them Watch", "Break a guard, or finish off something large, and everybody who saw it loses heart."),

    HELD(Branch.CRAFT, 0, "Hold the Thought", "Keep the key down and the spell grows. It goes when you let go."),
    AFTERTASTE(Branch.CRAFT, 0, "Aftertaste", "After most spells, your next blow carries it too."),
    THIEF(Branch.CRAFT, 1, "Waste Not", "Setting something off gives back part of what it cost."),
    BOTH(Branch.CRAFT, 1, "Both at Once", "An enemy can carry two spells. Both go off."),
    LINGER(Branch.CRAFT, 2, "Slow Wick", "What you leave on them stays on them, and jumps to a neighbour when it goes off."),
    BREATH(Branch.CRAFT, 2, "No Hurry", "Time slows while you cast, and no blow breaks it off."),
    OVERFLOW(Branch.CRAFT, 3, "Overflowing", "With Focus full to the brim, a spell that strikes goes twice."),
    WEAVE(Branch.CRAFT, 3, "Three in a Row", "Three different spells, one after another: the third is free."),

    AIRSTEP(Branch.WILD, 0, "Air Step", "Jump again, where there is nothing to jump from."),
    SHOULDER(Branch.WILD, 0, "Shoulder", "Sprint into somebody small and they are the one who moves."),
    NOTTHERE(Branch.WILD, 1, "Not There", "A first blow on somebody who has not seen you counts once more, and gives back some of your Focus."),
    SLIDE(Branch.WILD, 1, "Slide", "Sneak out of a sprint and you slide, and take their feet with you."),
    EYE(Branch.WILD, 2, "Good Eye", "Hit the weak point with an arrow, and the next one is half drawn before you ask."),
    FORAGER(Branch.WILD, 2, "Forager", "Every large enemy you finish off fills a flask."),
    PACKMATE(Branch.WILD, 3, "Packmate", "Whoever your dragon has hold of, every blow is critical."),
    STRIDE(Branch.WILD, 3, "Long Stride", "Sprint for three seconds and you run faster still, and your first blow is a charge.");

    /** Done with an edge: a bow or a staff cannot. */
    public boolean edge() {
        return this == RIPOSTE || this == DASHCUT || this == PLUNGE || this == LAUNCH || this == STRIDE;
    }

    public enum Branch {
        BLADE("Blade", "Things done with an edge."), CRAFT("Craft", "Things done with the other hand."), WILD("Wild", "Things done with your feet, and your friend.");
        public final String name, says;

        Branch(String name, String says) {
            this.name = name;
            this.says = says;
        }
    }

    public final String id, name, says;
    public final Branch branch;
    /** 0 to 3. */
    public final int row;

    Skill(Branch branch, int row, String name, String says) {
        id = name().toLowerCase(java.util.Locale.ROOT);
        this.branch = branch;
        this.row = row;
        this.name = name;
        this.says = says;
    }

    /** How many of its branch must be known already. */
    public int needs() {
        return row == 0 ? 0 : row * 2 - 1;
    }

    public boolean open(Collection<Skill> known) {
        int n = 0;
        for (Skill s : known) if (s.branch == branch) n++;
        return !known.contains(this) && n >= needs();
    }

    /** Null if there is no such thing. */
    public static Skill of(String id) {
        for (Skill s : values()) if (s.id.equals(id)) return s;
        return null;
    }
}
