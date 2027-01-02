package com.hoard.rpg;

import com.hoard.engine.cast.Motion;
import com.hoard.engine.land.Land;
import com.hoard.engine.land.Places;
import com.hoard.engine.land.Vox;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Who lives where, and what they are doing when nobody is looking. Only that: {@link com.hoard.game.foe.Camps} puts them there. */
public final class Haunts {
    /** One of them, and what it does with its evening. */
    public static final class One {
        public final String kind;
        public final int job;
        /** From the middle, or from {@link #by} if that is not null. */
        public final double dx, dz;
        public String by;
        public double[] walks;
        public int friend = -1;
        public double ambush;
        public boolean outward;
        public double[] bait;
        /** Whom it stands with, if it has a quarrel with others than us. */
        public String side;
        /** Somebody in particular, with a name and a face: see {@link Garrison}. */
        public String who;

        One(String kind, int job, double dx, double dz) {
            this.kind = kind;
            this.job = job;
            this.dx = dx;
            this.dz = dz;
        }

        /** Stands by this mark, not in the camp's middle. */
        One by(String mark) {
            by = mark;
            return this;
        }

        /** Walks from one to the next and back, dx dz each, from the middle. */
        One walks(double... to) {
            walks = to;
            return this;
        }

        /** Has eyes only for that one, by its number here from 0. */
        One with(int friend) {
            this.friend = friend;
            return this;
        }

        /** Nobody would know it was there until he is this near. */
        One hides(double near) {
            ambush = near;
            return this;
        }

        /** Keeps a look-out. */
        One out() {
            outward = true;
            return this;
        }

        One side(String with) {
            side = with;
            return this;
        }

        /** Screams when it sees us and runs to there, where its friends are. */
        One bait(double dx, double dz) {
            bait = new double[]{dx, dz};
            return this;
        }
    }

    public static final class Camp {
        public final String name;
        public double x, y, z;
        /** One of the places with a name, which can be cleared for good. */
        public final boolean named;
        public final List<One> all = new ArrayList<One>();
        /** Nobody is there any more once this flag is up, or null: soldiers go home when it is settled with their lord. */
        public String until;

        Camp(String name, boolean named, One... all) {
            this.name = name;
            this.named = named;
            for (One o : all) this.all.add(o);
        }
    }

    private static final Map<String, Camp> CAMPS = new LinkedHashMap<String, Camp>();

    private Haunts() {
    }

    public static Collection<Camp> all() {
        return CAMPS.values();
    }

    public static Camp of(String name) {
        return name == null ? null : CAMPS.get(name);
    }

    private static One one(String kind, int job, double dx, double dz) {
        return new One(kind, job, dx, dz);
    }

    private static void camp(String name, One... all) {
        CAMPS.put(name, new Camp(name, true, all));
    }

    /** Somewhere without a name: they are back when we have rested. */
    private static void wild(String name, double x, double z, One... all) {
        Camp c = new Camp(name, false, all);
        c.x = x + .5;
        c.z = z + .5;
        CAMPS.put(name, c);
    }

    /** Soldiers of one of the houses, on a road that is not theirs. */
    private static void post(String name, double x, double z, String until, One... all) {
        wild(name, x, z, all);
        CAMPS.get(name).until = until;
    }

    /** Those who keep away from a flame that somebody carries. */
    public static final java.util.Set<String> SHY = new java.util.HashSet<String>(java.util.Arrays.asList("ice wolf", "wolf", "frost imp", "hollow armour", "armour captain"));

    private static final int STAND = Motion.STAND, SIT = Motion.SIT, SLEEP = Motion.SLEEP, EAT = Motion.EAT, TALK = Motion.TALK, DANCE = Motion.DANCE, COWER = Motion.COWER, STILL = Motion.DEAD_STILL;

    static {
        // The caravan on the main road: two quarrelling over what was in it, one that has drunk what was in it.
        camp("camp rustwood 1", one("goblin cutter", TALK, 3, 2).with(1), one("goblin cutter", TALK, 4.4, 2.6).with(0), one("goblin cutter", SLEEP, -4, 3.5), one("goblin archer", STAND, -2, -5).out());
        // The palisade in the ring of roots: a proper camp with a proper gate, and somebody proud of guarding it.
        camp("camp rustwood 2", one("goblin shield", STAND, -10, 1.5).out(), one("goblin shield", STAND, -10, -2.5).out(), one("goblin drummer", SIT, 2.5, 1), one("goblin cutter", DANCE, 0, 3), one("goblin cutter", EAT, -2.4, -1.6),
                one("goblin cutter", SLEEP, 5, -5), one("goblin archer", STAND, 0, 0).by("chest 11").out());
        // The mill, where dinner is being made.
        camp("camp rustwood 3", one("ogre", EAT, 0, 5), one("goblin cutter", STAND, 5, 5).walks(6, 6, -6, 7, -7, 1), one("goblin cutter", COWER, 3.5, 8), one("goblin lobber", STAND, 0, 0).by("chest 12").out(), one("goblin shield", STAND, -9, 6).out());
        // The top of the watchtower: whoever was told to keep watch there and has never been told to stop.
        camp("camp rustwood 4", one("hollow armour", STILL, 1.5, 0).hides(4));
        // Inside the dragon the hill has grown over. He found it, he swept it, and he sleeps where her heart was.
        camp("camp secret 1", one("ogre", SLEEP, 0, 0));
        camp("camp sallows 1", one("bones", STILL, 2, 1.5).hides(5), one("bones", STILL, -2, -2).hides(4.5), one("bones archer", STAND, 3, -2));
        camp("camp sallows 2", one("bones", SIT, 1.5, 2).with(1), one("bones", SIT, -1.5, 2).with(0), one("drowned", STILL, 0, -3).hides(4));
        camp("camp sallows 3", one("bones archer", STAND, 0, -3), one("bones", STAND, 2, 2).walks(2, 3, -3, 3), one("bones", STILL, -3, 0).hides(4), one("leech hound", STAND, 5, -4));
        wild("crypt 1", 0, 0, one("bones", STILL, 2.5, 2).hides(4), one("bones", STILL, 2.5, -2).hides(4), one("bones archer", STAND, -2, 0));
        wild("crypt 2", 0, 0, one("hollow armour", STILL, -2, 0).hides(4.5), one("bones", STILL, 2, 2).hides(3.5));
        wild("crypt 3", 0, 0, one("bones", STILL, 2, 2).hides(4), one("bones", STILL, -2, 2).hides(4), one("bones", STILL, 2, -1).hides(4), one("bones archer", STILL, -2, -2).hides(5));
        // The drowned village. One lamp is lit, and this is who lights it.
        camp("camp sallows 4", one("candle wight", STAND, 0, 0).by("chest 23").walks(0, 0, -6, 0, 4, 4), one("drowned", STILL, 9, 5).hides(6), one("drowned", STILL, -8, -5).hides(6));
        camp("camp cold 1", one("hollow armour", STILL, 0, 0).by("chest 30").hides(5), one("hollow armour", STAND, 6, 4).walks(7, 5, -7, 5, -7, -6, 7, -6), one("frost imp", TALK, -2, 1).with(3), one("frost imp", TALK, -3.4, 1.6).with(2),
                one("frost imp", DANCE, 2, -3), one("frost imp", SLEEP, 4, 1));

        // ---- between them
        // A goblin having its dinner in the road, all alone. It is not alone.
        wild("wild bait", 842, 474, one("goblin cutter", EAT, 0, 0).bait(13, 11), one("goblin cutter", SLEEP, 14, 13).hides(7), one("goblin cutter", SLEEP, 11, 14).hides(7), one("goblin lobber", SLEEP, 19, 15).hides(9), one("goblin shield", SLEEP, 15, 9).hides(7));
        wild("wild wolves 1", 705, 715, one("wolf", STAND, 0, 0).walks(0, 0, 16, 6, 6, 18), one("wolf", STAND, 2, 1).walks(2, 1, 17, 8, 7, 20), one("wolf", STAND, -1, 3).walks(-1, 3, 14, 8, 4, 19));
        wild("wild wolves 2", 938, 588, one("wolf", SLEEP, 0, 0), one("wolf", SLEEP, 1.6, 1), one("wolf", EAT, -2, 2), one("wolf", STAND, 3, 4).walks(3, 4, -5, 6, -4, -5));
        // Two lots who both want the same dead deer. They have at each other when somebody is there to see it, and whoever likes can wait.
        wild("wild quarrel 1", 720, 655, one("wolf", EAT, 0, 0).walks(0, 0, 9, -1).side("wolves"), one("wolf", STAND, -2, 1).walks(-2, 1, 8, 1).side("wolves"));
        wild("wild quarrel 2", 742, 655, one("goblin cutter", STAND, 0, 0).walks(0, 0, -7, 1).side("goblins"), one("goblin shield", STAND, 1.5, 1).side("goblins"));
        wild("wild boar 1", 736, 598, one("boar", EAT, 0, 0).walks(0, 0, 7, 3, -4, 6));
        wild("wild boar 2", 836, 612, one("boar", EAT, 0, 0), one("boar", EAT, 4, 3));
        wild("wild patrol 1", 806, 566, one("goblin shield", STAND, 0, 0).walks(0, 0, 14, 16, 26, 8), one("goblin cutter", STAND, -1, -2).walks(-1, -2, 13, 14, 25, 6), one("goblin archer", STAND, -3, -3).walks(-3, -3, 15, 8, 23, 5));
        wild("wild patrol 2", 770, 640, one("goblin cutter", TALK, 0, 0).with(1), one("goblin cutter", TALK, 1.4, .6).with(0), one("goblin lobber", SIT, -2, 2));
        // Two of them digging where there is nothing to dig for, and a third who has gone to look.
        wild("wild miners", 838, 704, one("goblin miner", TALK, 0, 0).with(1), one("goblin miner", TALK, 1.6, .5).with(0), one("goblin miner", STAND, 6, 5).walks(6, 5, 9, -3, 3, -4));
        wild("wild miners 2", 974, 544, one("goblin miner", SLEEP, 0, 0), one("goblin miner", EAT, 2, 1), one("goblin cutter", STAND, -3, 3).walks(-3, 3, 5, 6, 6, -4));
        // Somebody lives out here on purpose, and has asked not to be visited.
        wild("wild hermit", 742, 520, one("hedge mage", STAND, 0, 0).walks(0, 0, 4, 2, -2, 5));
        // Lights, a little way off the planks. They would like us to come and see.
        wild("wild lights 1", 452, 834, one("will o wisps", DANCE, 0, 0), one("will o wisps", DANCE, 4, 3), one("drowned", STILL, 2, 1).hides(4));
        wild("wild lights 2", 602, 906, one("will o wisps", DANCE, 0, 0), one("will o wisps", DANCE, -4, 2), one("will o wisps", DANCE, 2, -4));
        wild("wild hounds 1", 526, 812, one("leech hound", EAT, 0, 0), one("leech hound", EAT, 1.4, 1), one("leech hound", STAND, -3, 2).walks(-3, 2, 6, 5, 4, -5));
        wild("wild hounds 2", 668, 868, one("leech hound", SLEEP, 0, 0), one("leech hound", SLEEP, 1.5, .8), one("leech hound", STAND, 4, -2).walks(4, -2, -5, -3, -2, 6));
        // Hands out of the black water on both sides of the planks.
        wild("wild reeds 1", 498, 812, one("drowned", STILL, 0, 0).hides(5), one("drowned", STILL, 5, 3).hides(5.5), one("drowned", STILL, -4, 5).hides(5.5));
        wild("wild reeds 2", 570, 852, one("drowned", STILL, 0, 0).hides(5), one("drowned", STILL, 4, -4).hides(5.5));
        wild("wild march", 612, 838, one("bones", STAND, 0, 0).walks(0, 0, 18, 8, 32, 2), one("bones", STAND, -1.5, 1).walks(-1.5, 1, 16, 9, 30, 3), one("bones archer", STAND, -3, 2).walks(-3, 2, 14, 10, 28, 4));
        wild("wild march 2", 440, 806, one("bones", STAND, 0, 0).walks(0, 0, -14, 6), one("drowned", STAND, 3, 3).walks(3, 3, -9, 9));
        wild("wild imps 1", 512, 288, one("frost imp", DANCE, 0, 0), one("frost imp", TALK, 3, 2).with(2), one("frost imp", TALK, 4.2, 2.6).with(1), one("frost imp", STAND, -3, 3));
        wild("wild ice wolves 1", 432, 196, one("ice wolf", STAND, 0, 0).walks(0, 0, 14, 5, 4, 15), one("ice wolf", STAND, 2, 1).walks(2, 1, 16, 7, 5, 17), one("ice wolf", STAND, -2, 2).walks(-2, 2, 12, 7, 2, 17));
        wild("wild ice wolves 2", 612, 172, one("ice wolf", SLEEP, 0, 0), one("ice wolf", EAT, 2, 1), one("ice wolf", STAND, -3, -3).walks(-3, -3, 5, -4, 4, 6));
        // They go round and round on the flat above the giants' stair, where whoever comes up has the wind in his face. Of a light they think twice.
        post("wild ice wolves 3", 576, 216, "felled.hald", one("ice wolf", STAND, 0, 0).walks(0, 0, -6, 10, 4, 14), one("ice wolf", STAND, 2, 1).walks(2, 1, -4, 11, 6, 15), one("ice wolf", STAND, -2, 2).walks(-2, 2, -8, 12, 2, 16));
        wild("wild scholar", 384, 214, one("hedge mage", SIT, 0, 0), one("hollow armour", STILL, 2.5, 1).hides(6), one("hollow armour", STILL, -2.5, 1).hides(6));
        // There is a boulder beside the way up. It breathes.
        wild("wild troll", 506, 246, one("stone troll", SLEEP, 0, 0).hides(6.5));
        wild("wild imps 2", 470, 226, one("frost imp", STAND, 0, 0), one("frost imp", STAND, 3, 3), one("frost imp", EAT, -2, 3));
        // Near enough to be walked into, and not so near that there is no way round: whoever comes up without a light has Runa to get to behind them.
        wild("wild doormen", 0, 0, one("armour captain", STILL, 0, 7).by("door forge").hides(2.8), one("hollow armour", STILL, 7.5, 9).by("door forge").hides(2.2));
        // In step, two by two, round and round after the one with the lamp.
        post("wild gilded 1", 204, 470, "felled.amaranth", one("gilded lamp", STAND, -2, 1).walks(-2, 1, -22, 7), one("gilded pike", STAND, 0, 0).walks(0, 0, -20, 6), one("gilded pike", STAND, 0, 2).walks(0, 2, -20, 8), one("gilded knight", STAND, 2.4, 1).walks(2.4, 1, -17.6, 7),
                one("gilded archer", STAND, 4.6, 0).walks(4.6, 0, -15.4, 6));
        // ---- and those who stand about for a lord
        // Sorrel's: they stop whoever comes along, and have never yet agreed on what to ask for.
        // And those at home, in the captain's own hold. They are about his seat, wherever that is.
        Camp hold = new Camp(Garrison.CAMP, false);
        for (Garrison.Soul s : Garrison.souls()) {
            One o = one(s.kind, s.job, s.dx, s.dz).by(s.on);
            o.who = s.who;
            o.walks = s.walks;
            hold.all.add(o);
        }
        hold.until = "felled.sorrel";
        CAMPS.put(hold.name, hold);
        post("wild leavings 1", 872, 540, "felled.sorrel", one("leaving billman", TALK, 0, 0).with(1), one("leaving bowman", TALK, 1.5, .7).with(0), one("leaving billman", STAND, -3, 2).walks(-3, 2, 5, 5, 6, -3));
        post("wild leavings 2", 840, 560, "felled.sorrel", one("leaving bowman", SIT, 0, 0), one("leaving billman", SLEEP, 2, 1.4));
        // Marrow's, who have been told to bring back anything warm.
        post("wild marrow 1", 520, 244, "felled.hald", one("marrow shieldman", STAND, 0, 0).walks(0, 0, 9, 3, 12, -5), one("marrow hammerman", STAND, -2, 1.5).walks(-2, 1.5, 7, 4.5, 10, -3.5));
        // Fenn's keep the road to his door, as they did when it was a road.
        post("wild fenn 1", 444, 776, "felled.fenn", one("fenn spear", STILL, 0, 0).hides(6), one("fenn spear", STILL, 3, 2.4).hides(5), one("fenn knight", STILL, -3, 2.5).hides(7));
        wild("wild cult 1", 172, 436, one("sun cultist", DANCE, 0, 0), one("sun cultist", DANCE, 2.4, 0), one("sun cultist", DANCE, 1.2, 2.2), one("hedge mage", STAND, 1.2, -4).out());
        wild("wild cult 2", 182, 684, one("sun cultist", STAND, 0, 0).walks(0, 0, -12, 4, -4, 12), one("sun cultist", STAND, 1.5, 1.5).walks(1.5, 1.5, -10, 5, -2, 13), one("hedge mage", STAND, 6, 6).out());
        // It has been evening here for eleven years, and evening is when wolves get up.
        wild("wild wolves 3", 214, 604, one("wolf", STAND, 0, 0).walks(0, 0, 14, 8, 2, 18), one("wolf", STAND, 2, 1).walks(2, 1, 16, 9, 4, 19), one("wolf", STAND, -2, 2).walks(-2, 2, 12, 10, 0, 20), one("wolf", SLEEP, 5, -3));
        // Sparks off the sun that have blown ashore. They have not noticed that they are out.
        wild("wild lights 3", 134, 634, one("will o wisps", DANCE, 0, 0), one("will o wisps", DANCE, 3.5, 2), one("will o wisps", DANCE, -2, 4));
        // Statues along the way to the light. Not all of them.
        wild("wild statues", 142, 486, one("gilded knight", STILL, 0, 0).hides(3.2), one("gilded knight", STILL, -9, 5).hides(3.2), one("gilded archer", STILL, -16, 11).hides(9));
        camp("camp westering 1", one("gilded champion", STILL, 0, 0).hides(14), one("gilded archer", STAND, 7, -3), one("gilded archer", STAND, 5, 7));
    }

    /** Whether somebody of this camp would come to what goes on here. What roams in the wild is never cleared, and has a smaller place of its own. */
    public static boolean near(Camp c, double x, double z) {
        return Math.hypot(c.x - x, c.z - z) < (c.named ? 26 : 16);
    }

    /** Puts every one of them where the country says it is. Asks it only once. */
    public static void place(Land land, Places p) {
        for (Camp c : CAMPS.values()) {
            Places.Place at = p.one(c.name);
            if (at == null && c.x < 1 && c.all.get(0).by != null) at = p.one(c.all.get(0).by);
            if (at != null) {
                c.x = at.x;
                c.y = at.y;
                c.z = at.z;
            } else if (c.x > 1) c.y = ground(land, (int) Math.floor(c.x), (int) Math.floor(c.z));
        }
    }

    /** How high the ground itself is here: under the trees, on top of the water. */
    public static double ground(Land land, int x, int z) {
        for (int y = 250; y > 1; y--) {
            Vox v = Vox.of(land.cell(x, y, z));
            if (v == Vox.WATER) return y + 1;
            if (!v.solid) continue;
            String n = v.name();
            if (n.contains("LEAF") || n.contains("BARK") || n.contains("WOOD") || n.contains("BUSH") || n.contains("IVY") || n.contains("GOLD") || n.contains("OAK") || n.contains("PINE_SNOW")) continue;
            return y + 1;
        }
        return 64;
    }
}
