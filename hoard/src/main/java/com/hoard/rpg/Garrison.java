package com.hoard.rpg;

import com.hoard.engine.cast.Motion;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Who is at home in Captain Sorrel's hold of an evening, where each of them is, and the few things lying about there that he would miss. Everything is counted from his seat. */
public final class Garrison {
    public static final String MARK = "seat sorrel", CAMP = "wild hold";

    /** One of them. */
    public static final class Soul {
        /** Who they are in people.txt, and what they fight as, should it come to that. */
        public final String who, kind;
        /** One of the moods of {@link Motion}, and which way they are turned. */
        public final int job;
        public final double dx, dz;
        public final float yaw;
        /** Whether they take up arms when the hold wakes. The others get out of the way. */
        public boolean fights;
        /** How quick they are to wonder: 1 is anybody, 0 would never say a word. */
        public double sharp = 1;
        /** Where they walk, dx dz each, or null; how long they stay at each, in ticks. */
        public double[] walks;
        public int stays = 50;
        /** Where they stand and watch when it is the captain's business and nobody else's. */
        public double asideX, asideZ;
        /** Somewhere else than in the yard: then it is this mark, and not the captain's seat, that he is counted from, and there he stays. */
        public String on = MARK;

        Soul(String who, String kind, int job, double dx, double dz, double yaw) {
            this.who = who;
            this.kind = kind;
            this.job = job;
            this.dx = dx;
            this.dz = dz;
            this.yaw = (float) yaw;
            asideX = dx;
            asideZ = dz;
        }

        Soul fights() {
            fights = true;
            return this;
        }

        Soul sharp(double s) {
            sharp = s;
            return this;
        }

        Soul walks(int stays, double... to) {
            this.stays = stays;
            walks = to;
            return this;
        }

        Soul aside(double x, double z) {
            asideX = x;
            asideZ = z;
            return this;
        }
    }

    /** Something to be done in there that is missing when he fights. */
    public static final class Errand {
        public final String id;
        /** What is carried for it, or "" if nothing is; from where, and to where. */
        public final String load, takes, gives;
        public final double fromX, fromZ, toX, toZ;
        /** How much anybody who sees us take it, and do it, wonders. */
        public final float taken, done;

        Errand(String id, String load, double fromX, double fromZ, String takes, double taken, double toX, double toZ, String gives, double done) {
            this.id = id;
            this.load = load;
            this.fromX = fromX;
            this.fromZ = fromZ;
            this.takes = takes;
            this.taken = (float) taken;
            this.toX = toX;
            this.toZ = toZ;
            this.gives = gives;
            this.done = (float) done;
        }

        /** What is known from then on: "hold.sand". */
        public String flag() {
            return "hold." + id;
        }
    }

    private static final List<Soul> SOULS = new ArrayList<Soul>();
    private static final List<Errand> ERRANDS = new ArrayList<Errand>();
    /** The two ends of the hole that is only for him, dx dz each. */
    public static final double[][] HATCHES = {{4, -7.6}, {-4, 7.4}};
    /** How far round his seat he fights, and how far off they keep while he does. */
    public static final double YARD = 20;

    private static Soul soul(String who, String kind, int job, double dx, double dz, double yaw) {
        Soul s = new Soul("hold." + who, kind, job, dx, dz, yaw);
        SOULS.add(s);
        return s;
    }

    static {
        String bill = "leaving billman", bow = "leaving bowman";
        int stand = Motion.STAND;
        soul("dob", bill, stand, -11.6, -2.6, 62).fights().sharp(1.7).aside(-12.4, 3.4);
        soul("coyle", bill, stand, -9, 3.4, 90).fights().sharp(1.6).walks(90, -9, 3.4, -8, 9, 4, 9.4, 12, 7, 19, 1.4, 12.4, -6.4, 3, -9.4, -8.4, -4.6).aside(-9.4, -8);
        soul("marl", bill, Motion.EAT, 11.8, 2.4, 110).fights().sharp(.8).aside(12.2, 3.4);
        soul("pim", bow, stand, 0, 4.6, 0).fights().walks(200, 0, 4.6, 0, 10.2).aside(-8.6, 9.6);
        soul("nell", bow, stand, 4, 4.6, 0).fights().walks(200, 4, 4.6, 4, 10.2).aside(9, 9.4);
        soul("hobb", bill, stand, 8, 3.6, 180).sharp(.9).aside(13, 5);
        soul("sim", bill, stand, -7.4, -6.4, 180).sharp(.6).walks(70, -7.4, -6.4, 3, -9, 12.4, -4.6, 12.6, 9, 12.4, -4.6, 3, -9).aside(12.4, -4.6);
        soul("ada", bill, stand, -1.6, -10.2, -90).sharp(1.1).aside(-3.4, -12 + 1.8);
        soul("ned", bow, stand, 0, -1, 90).fights().sharp(1.2).on = "sorrel bow 1";
        soul("davy", bill, Motion.SLEEP, 11, 9.6, 90).sharp(0);
        soul("tam", bill, Motion.SLEEP, 6, -9, 90).sharp(.7).aside(11.4, -8.4);
        soul("jem", bill, Motion.SIT, 11.8, -2.2, 80).sharp(0);

        ERRANDS.add(new Errand("sand", "water", 6.4, 3.6, "Take the bucket", .18, 1.5, 1.3, "Water his bag of sand", .5));
        ERRANDS.add(new Errand("strings", "", 2, 3, "Pocket the bowstrings", .55, 2, 3, "", 0));
        ERRANDS.add(new Errand("hatch", "sack", -7.6, -8, "Take a sack", 0, HATCHES[0][0], HATCHES[0][1], "Put it down on the lid", .2));
        ERRANDS.add(new Errand("coat", "coat", 0, -7.3, "Take the captain's other coat", .35, 11, 9.6, "Lay it over him", 0));
    }

    private Garrison() {
    }

    public static List<Soul> souls() {
        return Collections.unmodifiableList(SOULS);
    }

    /** Null if nobody is called that. */
    public static Soul of(String who) {
        for (Soul s : SOULS) if (s.who.equals(who)) return s;
        return null;
    }

    public static List<Errand> errands() {
        return Collections.unmodifiableList(ERRANDS);
    }

    public static Errand errand(String id) {
        for (Errand e : ERRANDS) if (e.id.equals(id)) return e;
        return null;
    }

    /** Whether this is a place where nobody stands unless he wants something there. high: blocks above the yard. */
    public static boolean odd(double dx, double dz, double high) {
        if (high > 1.6) return true;
        for (Errand e : ERRANDS) if (!e.id.equals("coat") && Math.hypot(dx - e.toX, dz - e.toZ) < 1.7) return true;
        return Math.abs(dz) > 11.4 || dx < -9.6 && Math.abs(dz) > 5;
    }
}
