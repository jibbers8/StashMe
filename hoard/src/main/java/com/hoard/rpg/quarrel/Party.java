package com.hoard.rpg.quarrel;

import com.hoard.rpg.House;

/** Some people of one house on the road, and why. */
public final class Party {
    /**
     * What they are out for. What a holding yields goes home; somebody goes to have a holding for himself; a bride goes to another house; somebody is
     * carried home; a ram that was somebody else's goes along on a rope; and those who have lost a holding walk home with what they had there.
     */
    public enum Errand {
        TITHE(3, true), CLAIM(4, false), BRIDE(2, true), COFFIN(4, false), RAM(2, false), HOME(3, false);

        /** How many of them can fight, and whether there is a cart. */
        public final int men;
        public final boolean cart;

        Errand(int men, boolean cart) {
            this.men = men;
            this.cart = cart;
        }

        /** Nobody draws on these, whatever they think of them. */
        public boolean mild() {
            return this == BRIDE || this == COFFIN || this == HOME;
        }
    }

    /** Walking; face to face with others on the road, or with those who have the holding; there; or nobody left but the cart. */
    public enum State { WALK, MEET, CLAIM, THERE, LEFT }

    /** How a meeting goes. */
    public enum Way { NONE, PASS, BARGAIN, DRAW }

    /** What may have been done to them: struck by one of us, robbed, helped, thanked for it, and one of us has been near. */
    public static final int STRUCK = 1, ROBBED = 2, HELPED = 4, THANKED = 8, SEEN = 16;
    /** How far apart the first of each stand when they have stopped for one another. */
    public static final double APART = 7;
    /** Blocks a second. */
    public static final double PACE = 1.5;

    public final int id;
    public final House house;
    public final Errand errand;
    /** Names in the tracks. */
    public final String from, to;
    /** Which of two or three ways of doing it this is. */
    public final int turn;
    public final Track track;
    /** How far along the track the first of them is, and how many of them are on their feet. */
    public double at;
    public int men;
    /** What is on the cart, or nothing. */
    public String load = "";
    public State state = State.WALK;
    public Way way = Way.NONE;
    /** Who stands before them: another party, or -1. */
    public int with = -1;
    /** Whom they have met already. */
    int met;
    /** How many seconds it has been like this. */
    public int since;
    public int marks;
    /** The game has them in hand: real ones, fighting or waiting for one another. The model lets them be while it is more than 0. */
    public int held;

    Party(int id, House house, Errand errand, String from, String to, int turn) {
        this.id = id;
        this.house = house;
        this.errand = errand;
        this.from = from;
        this.to = to;
        this.turn = turn;
        track = Track.between(from, to);
        men = errand.men;
    }

    public boolean is(int mark) {
        return (marks & mark) != 0;
    }

    void go(State s, Way w, int with) {
        state = s;
        way = w;
        this.with = with;
        since = 0;
    }

    /** The holding they come from or go to, or null. */
    public static Hold hold(String at) {
        for (Hold h : Hold.values()) if (h.id.equals(at)) return h;
        return null;
    }

    /** Whom they have with them who does not fight: a bride, a dead man, a ram; or nobody. */
    public String guest() {
        switch (errand) {
            case BRIDE: return "bride";
            case COFFIN: return "coffin";
            case RAM: return "ram";
            default: return "";
        }
    }

    /** How far behind the first of them the middle of the cart is, or what they have in its place. */
    public double cartBack() {
        return errand == Errand.COFFIN ? 3.2 : errand == Errand.RAM ? 2.6 : 4.4;
    }

    /**
     * Where the so-manieth of them walks: blocks behind the first and blocks to the right of the middle of the road. The same for those far off, who
     * are drawn, and for those near by, who are there.
     */
    public void place(int i, double[] out) {
        double back, right;
        if (errand == Errand.COFFIN) {
            // Two and two, with it on their shoulders.
            back = 2.4 + (i / 2) * 1.6;
            right = .7 + (i % 2 == 0 ? -.42 : .42);
        } else if (errand == Errand.CLAIM) {
            back = i == 0 ? 0 : 1.9 + (i - 1) / 2 * 2.1 + (i - 1) % 2 * .5;
            right = .7 + (i == 0 ? 0 : i % 2 == 0 ? .8 : -.7);
        } else if (errand == Errand.HOME) {
            back = i * 2.3;
            right = .7 + (i == 1 ? .5 : -.2);
        } else {
            back = i == 0 ? 0 : i == 1 ? 7 : 7.9;
            right = .7 + (i == 0 ? 0 : i == 1 ? -.6 : .7);
        }
        out[0] = back;
        out[1] = right;
    }

    /** Where that is when the first of them has come so far: x, about how high, z, and the way it faces. */
    public void spot(double at, double back, double right, double[] out) {
        track.round(at - back, out);
        // Before the beginning there is no road: one behind the other, straight back.
        double over = back - at, a = Math.toRadians(out[3]);
        if (over > 0) {
            out[0] += Math.sin(a) * over;
            out[2] -= Math.cos(a) * over;
        }
        out[0] -= Math.cos(a) * right;
        out[2] -= Math.sin(a) * right;
    }

    /** How many more blocks to the right they keep while others are this far off: enough for an ox and a cart. */
    public static double verge(double far) {
        double k = Math.max(0, Math.min(1, (17 - far) / 7));
        return 1.5 * k * k * (3 - 2 * k);
    }
}
