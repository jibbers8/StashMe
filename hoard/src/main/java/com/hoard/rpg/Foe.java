package com.hoard.rpg;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * One kind of thing that fights us: what it can take, how it moves and what it can do. When each move strikes and how far it reaches are
 * not here but in its body's own {@link com.hoard.engine.cast.Act}, so that what is seen and what hurts are the same.
 */
public final class Foe {
    /** How it goes about a fight. */
    public enum Way {
        /** Circles, darts in, gets out again. */
        SKIRMISH,
        /** Walks straight at us behind a shield. */
        SHIELD,
        /** Keeps far away with a clear line. */
        RANGED,
        /** Hides behind the others and makes them worse. */
        DRUM,
        /** Big and patient. Comes on, and does not care what hits it. */
        BRUTE,
        /** Runs rings round us and bites from the side. */
        PACK,
        /** Lines us up and runs us down. */
        CHARGE,
        /** Slow and will not stop. */
        SHAMBLE,
        /** A swordsman: guards, waits for the opening, answers our blows. */
        DUEL,
        /** Scuttles from cover to cover. */
        IMP,
        /** Has no mind at all: a thing that stands there, until somebody breaks it. */
        THING,
        /** Has a mind of its own; see game.foe. */
        DRAGON,
        /** One of the five great ones of the realm: a person, and the mind of his own is a game.foe.Lord. */
        LORD
    }

    /** One of the things it can do in a fight. */
    public static final class Move {
        /** The name of the {@link com.hoard.engine.cast.Act}. */
        public final String act;
        public final float harm, poise, shove;
        /** From how near to how far it will be tried, in blocks between us, edge to edge. */
        public float from, to = 2;
        /** How often, against its other moves, and seconds before it can do it again. */
        public float often = 1, rest = 2;
        /** About how many blocks it goes forward as it strikes (its Act says exactly), and degrees a second it can still turn after us while it draws back. */
        public float lunge, track = 220;
        /** Seconds before the blow falls at which it gives up turning after us, if that is sooner than it does anyway. */
        public float sure;
        /** A dragon's: how far in front of its middle it wants us when it strikes, blocks the whole of it goes forward with the blow, and degrees to the right of straight ahead it strikes. */
        public float keeps, throwing, aside;
        /** No guard holds against it: one has to be out of its way, over it or behind something. */
        public boolean red;
        /** What it lets fly at the strike, or null; and what may follow at once, and how likely. */
        public String shot, then;
        public float chance;
        /** The poise a single blow must take to knock it out of this. */
        public float steady;
        /** Hits all round itself this far out, along the ground: to be jumped. 0 if it is an ordinary blow. */
        public float ring;
        /** What it comes down on goes on burning for a little. */
        public boolean burns;
        /** A lord's: meant for whoever has gone round him at least this many degrees, and not one of those he chooses from otherwise. 0 if it is an ordinary one. */
        public float about;
        /** He goes past whoever it is for, this many blocks beside them, and does not stop at arm's length. */
        public float past;

        public Move(String act, double harm, double poise, double shove) {
            this.act = act;
            this.harm = (float) harm;
            this.poise = (float) poise;
            this.shove = (float) shove;
        }

        Move at(double from, double to) {
            this.from = (float) from;
            this.to = (float) to;
            return this;
        }

        Move often(double often, double rest) {
            this.often = (float) often;
            this.rest = (float) rest;
            return this;
        }

        Move lunge(double blocks) {
            lunge = (float) blocks;
            return this;
        }

        Move track(double degrees) {
            track = (float) degrees;
            return this;
        }

        public Move red() {
            red = true;
            return this;
        }

        /** When it stops turning after us, for a blow that falls so many seconds in: what it does from there on goes where it was going. */
        public float settles(float strike) {
            return strike - Math.max(Math.min(.16f, strike * .3f), sure);
        }

        Move keeps(double far, double throwing, double aside) {
            keeps = (float) far;
            this.throwing = (float) throwing;
            this.aside = (float) aside;
            return this;
        }

        Move sure(double seconds) {
            sure = (float) seconds;
            return this;
        }

        Move shot(String what) {
            shot = what;
            return this;
        }

        Move then(String act, double chance) {
            then = act;
            this.chance = (float) chance;
            return this;
        }

        Move steady(double poise) {
            steady = (float) poise;
            return this;
        }

        Move burns() {
            burns = true;
            return this;
        }

        Move ring(double far) {
            ring = (float) far;
            return this;
        }

        /** For whoever has gone round him so far; and it goes this many degrees to the right of where he faces, while he stays as he stands. */
        Move about(double from, double to) {
            about = (float) from;
            aside = (float) to;
            return this;
        }

        Move past(double blocks) {
            past = (float) blocks;
            return this;
        }
    }

    public final String id, name;
    public final Way way;
    /** What its sounds are called after, and what it is made of: flesh, bone, armour, stone or wood. */
    public String voice = "goblin", made = "flesh";
    public float health = 20, poise = 20;
    /** 0 is thrown about by anything, 5 by nothing. */
    public int weight = 1;
    /** Blocks across and high, and how much bigger than its model it is drawn. */
    public float wide = .7f, tall = 1.4f, scale = 1;
    /** Blocks a second, strolling and running, and degrees a second it turns. */
    public float walk = 1.6f, run = 5, turn = 420;
    /** Blocks it sees, how far from home it will follow, and where it likes to stand while it waits. */
    public float sight = 22, leash = 46, stand = 4;
    /** Seconds it is down for once its poise is gone. */
    public float down = 3;
    /** Coins it drops, give or take, and what it is worth in learning. */
    public int coins = 3, learning = 5;
    /** Has a name along the bottom of the glass. */
    public boolean boss;
    /** How soon it runs when things go badly, 0 to 1. Those that feel nothing never do. */
    public float fear;
    /** Can wade and swim as it likes. */
    public boolean wet;
    public final List<Move> moves = new ArrayList<Move>();

    private Foe(String id, String name, Way way) {
        this.id = id;
        this.name = name;
        this.way = way;
    }

    public Move move(String act) {
        for (Move m : moves) if (m.act.equals(act)) return m;
        return null;
    }

    /** What anybody will throw at somebody they cannot get at. */
    public static final Move STONE = new Move("throw", 9, 10, 3).shot("stone"), BOULDER = new Move("throw", 26, 40, 8).shot("boulder");

    private static final Map<String, Foe> ALL = new LinkedHashMap<String, Foe>();

    /** A kind by its id. Never null: an unknown one is a goblin. */
    public static Foe of(String id) {
        Foe f = ALL.get(id);
        return f != null ? f : ALL.get("goblin cutter");
    }

    public static boolean known(String id) {
        return ALL.containsKey(id);
    }

    public static Collection<Foe> all() {
        return ALL.values();
    }

    /** Big or grand enough that its end is a scene of its own. Everybody else just falls. */
    public boolean grand() {
        return weight >= 4;
    }

    private static Foe add(String id, String name, Way way, double health, double poise, int weight) {
        Foe f = new Foe(id, name, way);
        f.health = (float) health;
        f.poise = (float) poise;
        f.weight = weight;
        ALL.put(id, f);
        return f;
    }

    private Foe body(double wide, double tall, String voice, String made) {
        this.wide = (float) wide;
        this.tall = (float) tall;
        this.voice = voice;
        this.made = made;
        return this;
    }

    private Foe pace(double walk, double run, double turn, double stand) {
        this.walk = (float) walk;
        this.run = (float) run;
        this.turn = (float) turn;
        this.stand = (float) stand;
        return this;
    }

    private Foe worth(int coins, int learning) {
        this.coins = coins;
        this.learning = learning;
        return this;
    }

    private Foe fear(double fear) {
        this.fear = (float) fear;
        return this;
    }

    private Foe boss(double down, double leash) {
        boss = true;
        this.down = (float) down;
        this.leash = (float) leash;
        return this;
    }

    private Move does(String act, double harm, double poise, double shove) {
        Move m = new Move(act, harm, poise, shove);
        moves.add(m);
        return m;
    }

    static {
        Foe f;
        // ---- the Rustwood
        f = add("goblin cutter", "Goblin Cutter", Way.SKIRMISH, 52, 42, 1).body(.7, 1.3, "goblin", "flesh").pace(1.7, 5.4, 540, 3.6).worth(3, 5).fear(.5);
        f.does("slash", 24, 20, 3).at(0, 3).often(3, 0).lunge(2.9).then("backslash", .55);
        f.does("backslash", 21, 16, 3).at(0, 1.8).often(0, 0).lunge(2);
        f.does("leap", 30, 28, 6).at(2.6, 5.8).often(1.6, 5).lunge(4.7).track(300).then("slash", .4);
        f = add("goblin shield", "Goblin Doorman", Way.SHIELD, 78, 72, 2).body(.8, 1.5, "goblin", "wood").pace(1.4, 3.8, 260, 3).worth(4, 8).fear(.25);
        f.does("stab", 19, 16, 3).at(0, 2.2).often(3, 0).lunge(.7);
        f.does("bash", 12, 34, 9).at(0, 1.6).often(1, 5).lunge(1.4).red().sure(.5);
        f = add("goblin archer", "Goblin Archer", Way.RANGED, 32, 24, 1).body(.7, 1.7, "goblin", "flesh").pace(1.7, 5, 540, 13).worth(3, 6).fear(.7);
        f.sight = 30;
        f.does("shoot", 22, 10, 2).at(4, 26).often(3, 2.2).track(400).shot("arrow");
        f.does("kick", 6, 20, 8).at(0, 1.2).often(5, 4);
        f = add("goblin drummer", "Goblin Drummer", Way.DRUM, 54, 38, 2).body(.9, 1.4, "goblin", "flesh").pace(1.5, 4.4, 420, 15).worth(8, 10).fear(.9);
        f.does("bonk", 9, 26, 7).at(0, 1.4).often(1, 4);
        f = add("goblin lobber", "Goblin Lobber", Way.RANGED, 40, 24, 1).body(.7, 1.25, "goblin", "flesh").pace(1.7, 4.8, 540, 11).worth(5, 8).fear(.6);
        f.does("lob", 17, 20, 4).at(5, 17).often(3, 4.2).track(400).shot("firepot");
        f.does("shove", 5, 20, 9).at(0, 1.2).often(5, 4);
        f = add("ogre", "Ogre", Way.BRUTE, 700, 260, 5).body(1.8, 3.4, "ogre", "flesh").pace(1.7, 4.4, 200, 4).worth(60, 80).boss(2.7, 60);
        f.does("swipe", 26, 34, 9).at(0, 2.6).often(3, 0).lunge(1).track(110).steady(60).then("club", .35);
        f.does("club", 38, 50, 8).at(0, 3.4).often(2, 4).lunge(1.6).track(120).steady(90);
        f.does("stomp", 22, 40, 10).at(0, 3).often(1.4, 9).track(60).steady(120).red().ring(6.5);
        // The same club at a run, for whoever thinks that six blocks off is far enough.
        f.does("pound", 34, 50, 10).at(4, 8).often(3, 5).lunge(6).track(150).steady(120).ring(3);
        f.does("grab", 34, 60, 4).at(0, 2.4).often(1, 12).lunge(1.8).track(160).steady(60).red().sure(.5);
        f = add("wolf", "Rust Wolf", Way.PACK, 38, 30, 1).body(.9, 1.1, "wolf", "flesh").pace(1.8, 7.4, 480, 5.5).worth(0, 5).fear(.35);
        f.does("bite", 18, 12, 2).at(0, 1.3).often(3, 0).lunge(1.2);
        f.does("pounce", 23, 30, 6).at(2.6, 5.5).often(2, 6).lunge(4.6).track(260);
        f = add("boar", "Boar", Way.CHARGE, 90, 80, 3).body(1.1, 1.2, "boar", "flesh").pace(1.3, 8.6, 200, 8).worth(0, 7).fear(.1);
        f.does("gore", 22, 40, 11).at(0, 1.5).often(1, 0).lunge(1.2).track(60).steady(40).red().sure(.47);
        f = add("goblin miner", "Goblin Miner", Way.SKIRMISH, 68, 50, 2).body(.75, 1.35, "goblin", "flesh").pace(1.5, 4.8, 420, 5).worth(6, 9).fear(.3);
        f.does("pick", 28, 26, 4).at(0, 1.8).often(3, 0).lunge(.9);
        f.does("swing", 20, 18, 5).at(0, 1.7).often(2, 0).lunge(.6);
        f.does("erupt", 26, 34, 9).often(0, 9);
        // ---- the Sallows
        f = add("leech hound", "Leech Hound", Way.PACK, 72, 38, 2).body(.95, 1.1, "wolf", "flesh").pace(1.6, 6.4, 420, 5).worth(0, 8).fear(.15);
        f.does("latch", 20, 16, 1).at(0, 1.5).often(3, 0).lunge(1.6);
        f.does("rear", 26, 32, 6).at(0, 1.9).often(1.4, 5).lunge(.9).track(160).steady(18);
        f.does("spit", 15, 14, 2).at(4, 11).often(1.6, 6).track(300).shot("ooze");
        f = add("will o wisps", "Will-o'-Wisps", Way.IMP, 54, 200, 0).body(.9, 1.7, "imp", "stone").pace(1.8, 5.2, 600, 7).worth(3, 8);
        f.does("dart", 19, 10, 1).at(0, 3).often(3, 0).lunge(2.6).track(260);
        f.does("flare", 28, 26, 6).at(0, 2.4).often(1.5, 7).red();
        f = add("bones", "Drowned Knight's Bones", Way.DUEL, 78, 60, 2).body(.7, 1.9, "bones", "bone").pace(1.3, 4.2, 300, 3.2).worth(4, 9);
        f.does("cut", 23, 20, 4).at(0, 2).often(3, 0).lunge(.9).then("lunge", .35);
        f.does("lunge", 30, 26, 6).at(1.6, 4.6).often(2, 4).lunge(3).track(140);
        f = add("bones archer", "Archer, Retired", Way.RANGED, 62, 32, 1).body(.7, 1.9, "bones", "bone").pace(1.3, 3.8, 320, 14).worth(4, 9);
        f.sight = 30;
        f.does("shoot", 15, 10, 2).at(4, 28).often(3, 3).track(300).shot("arrow").then("shoot", .5);
        f.does("kick", 9, 22, 8).at(0, 1.3).often(5, 4);
        f = add("drowned", "Low Sallow Man", Way.SHAMBLE, 145, 100, 3).body(.8, 1.8, "drowned", "flesh").pace(1.1, 2.4, 180, 1.4).worth(2, 9);
        f.wet = true;
        f.does("swing", 24, 26, 6).at(0, 1.7).often(3, 0).lunge(.8).track(130).steady(16);
        f.does("grab", 19, 40, 1).at(0, 1.8).often(1.4, 7).lunge(1.6).track(120).steady(20).red().sure(.45);
        f = add("candle wight", "The Candle-Wight", Way.DUEL, 880, 225, 4).body(.9, 2.4, "wight", "bone").pace(1.5, 4.6, 240, 6).worth(70, 90).boss(4, 60);
        f.does("swipe", 24, 30, 6).at(0, 3).often(3, 0).lunge(1.6).track(180).steady(50).then("swipe", .3);
        f.does("wail", 14, 50, 12).at(0, 6).often(1.2, 11).steady(200).red().ring(6);
        f.does("snuff", 18, 20, 3).at(4, 18).often(2, 6).track(300).steady(50).shot("candle");
        // ---- the Cold Hearths
        f = add("frost imp", "Frost Imp", Way.IMP, 30, 14, 0).body(.6, .8, "imp", "stone").pace(2.4, 6.6, 700, 8).worth(2, 5).fear(.4);
        f.does("throw", 14, 8, 2).at(4, 15).often(3, 2.6).track(400).shot("ice");
        f.does("claw", 12, 6, 1).at(0, 1.2).often(3, 0).lunge(1);
        f = add("hollow armour", "Nobody", Way.DUEL, 185, 145, 4).body(.9, 2.1, "armour", "armour").pace(1.2, 3.4, 190, 3).worth(8, 15);
        f.does("chop", 36, 36, 6).at(0, 2.4).often(3, 0).lunge(1).track(130).steady(40).then("sweep", .35);
        f.does("sweep", 30, 30, 9).at(0, 2.6).often(2, 0).lunge(.6).track(120).steady(40);
        f.does("thrust", 34, 30, 7).at(1.8, 4.4).often(2, 4).lunge(2.4).track(110).steady(40).red().sure(.45);
        f = add("armour captain", "The Captain of Nobody", Way.DUEL, 1320, 280, 5).body(1.1, 2.6, "armour", "armour").pace(1.4, 4.2, 220, 4).worth(90, 110).boss(4.5, 60);
        f.does("chop", 33, 44, 8).at(0, 3).often(3, 0).lunge(1.2).track(160).steady(90).then("sweep", .5);
        f.does("sweep", 28, 34, 10).at(0, 3.2).often(2, 0).lunge(1).track(150).steady(90).then("thrust", .3);
        f.does("thrust", 32, 36, 8).at(2, 5.5).often(2, 4).lunge(4).track(140).steady(90);
        f.does("plunge", 38, 60, 10).at(4, 9).often(1.5, 9).lunge(7).track(200).steady(200).red().ring(4);
        f = add("stone troll", "Stone Troll", Way.BRUTE, 1450, 340, 5).body(2.2, 4, "troll", "stone").pace(1.5, 3.8, 110, 5).worth(80, 100).boss(5, 60);
        f.does("punch", 31, 44, 11).at(0, 3).often(3, 0).lunge(1.4).track(100).steady(120).then("punch", .3);
        f.does("slam", 40, 60, 9).at(0, 3.6).often(2, 5).lunge(1).track(80).steady(200).red().ring(7);
        f.does("throw", 33, 50, 10).at(7, 26).often(3, 4).track(160).steady(120).shot("boulder");
        f = add("ice wolf", "Hearth-Eater", Way.PACK, 86, 42, 2).body(1, 1.2, "wolf", "flesh").pace(1.8, 7.2, 460, 6).worth(0, 9).fear(.2);
        f.does("bite", 23, 16, 2).at(0, 1.4).often(1, 0).lunge(1.2);
        f.does("pounce", 28, 34, 7).at(2.6, 5.6).often(2, 6).lunge(4.8).track(260);
        f.does("breath", 24, 24, 3).at(1, 3.4).often(4, 5).track(110).red().sure(.55);
        f = add("hedge mage", "Hedge-Mage", Way.RANGED, 108, 48, 2).body(.7, 1.9, "human", "cloth").pace(1.4, 3.8, 360, 12).worth(18, 20).fear(.2);
        f.sight = 30;
        f.does("bolt", 23, 14, 2).at(3, 24).often(3, 1.8).track(420).shot("bolt");
        f.does("fan", 19, 14, 3).at(2, 14).often(1.6, 6).track(260).shot("bolt");
        // ---- the Westering
        f = add("sun cultist", "Sun-Cultist", Way.DUEL, 175, 90, 2).body(.8, 1.9, "human", "cloth").pace(1.4, 5, 340, 3.6).worth(10, 15).fear(.05);
        f.does("thrust", 35, 26, 5).at(.6, 3.2).often(3, 0).lunge(1.6).track(200).steady(8).then("sweep", .45);
        f.does("sweep", 31, 26, 8).at(0, 2.6).often(2, 0).lunge(.8).track(170).steady(8);
        f.does("charge", 38, 44, 11).at(4, 8.2).often(2, 7).lunge(6).track(90).steady(60).red().sure(.25);
        f = add("gilded knight", "Gilded Knight", Way.DUEL, 250, 130, 3).body(.8, 1.95, "gilded", "armour").pace(1.4, 4.8, 320, 3.2).worth(14, 18);
        f.does("cut", 31, 26, 5).at(0, 2.2).often(3, 0).lunge(1.1).track(200).steady(16).then("backcut", .6);
        f.does("backcut", 27, 24, 5).at(0, 2.2).often(0, 0).lunge(.9).track(160).steady(16).then("thrust", .4);
        f.does("thrust", 36, 30, 7).at(1.6, 4.8).often(2, 3).lunge(3).track(140).steady(16).red().sure(.45);
        f = add("gilded archer", "Gilded Archer", Way.RANGED, 125, 56, 2).body(.8, 1.95, "gilded", "armour").pace(1.4, 4.6, 360, 16).worth(12, 16);
        f.sight = 34;
        f.does("shoot", 36, 34, 8).at(4, 32).often(3, 2.6).track(260).sure(.35).shot("gold arrow");
        f.does("kick", 12, 26, 9).at(0, 1.3).often(5, 4);
        f = add("gilded champion", "The Gilded Champion", Way.DUEL, 1950, 320, 4).body(1, 2.4, "gilded", "armour").pace(1.7, 5.6, 340, 4).worth(140, 160).boss(4, 60);
        f.does("cut", 32, 32, 6).at(0, 2.8).often(3, 0).lunge(1.4).track(220).steady(90).then("backcut", .75);
        f.does("backcut", 30, 30, 6).at(0, 2.8).often(0, 0).lunge(1.2).track(180).steady(90).then("spin", .5);
        f.does("thrust", 38, 36, 8).at(2.4, 5.4).often(2, 3).lunge(5).track(160).steady(90);
        f.does("spin", 31, 44, 11).at(0, 3).often(1, 6).lunge(1).track(120).steady(200).red();
        f.does("plunge", 40, 60, 10).at(4, 10).often(1.5, 8).lunge(8).track(220).steady(200).red().ring(4.5);
        // ---- Captain Sorrel, and Dame Orla: how they go about it is in game.foe
        f = add("sorrel", "Captain Wat Sorrel", Way.LORD, 2800, 350, 4).body(.8, 2.1, "human", "flesh").pace(1.6, 5, 420, 2.9).worth(90, 110).boss(4, 50);
        f.does("cut", 20, 24, 5).at(0, 2.9).often(3, 0).lunge(1.1).track(220).steady(60).then("backcut", .6);
        f.does("backcut", 18, 22, 5).at(0, 2.8).often(0, 0).lunge(.9).track(180).steady(60).then("gut", .3);
        f.does("gut", 26, 26, 5).at(1.2, 4).often(2, 3).lunge(1.7).track(170).steady(60);
        f.does("lantern", 19, 30, 6).at(0, 3).often(2, 5).lunge(1.3).track(170).steady(60);
        f.does("boot", 8, 40, 11).at(0, 2).often(0, 3).lunge(.7).track(220);
        f.does("sand", 3, 4, 0).at(.8, 4.4).often(0, 9).track(120).shot("own");
        f.does("stick", 13, 14, 2).at(0, 2).often(3, 0).lunge(1).track(260).steady(60).then("cut", .55);
        f.does("shears", 26, 34, 7).at(0, 3.4).often(2, 4).lunge(1.6).track(150).steady(120);
        f.does("shoulder", 16, 56, 12).at(0, 3.6).often(0, 6).lunge(2.9).track(120).steady(120);
        f.does("heel", 11, 40, 12).at(0, 1.6).often(3, 3.5).about(105, 180).track(0);
        f.does("sham", 0, 0, 0).at(0, 2.4).often(1.4, 7).track(200).shot("own").then("boot", .7);
        f.does("toss", 15, 14, 3).at(3.4, 11).often(2.2, 5).track(300).shot("own");
        f.does("coat", 2, 6, 0).at(1.8, 7.5).often(0, 7).track(240).shot("own");
        f = add("orla", "Dame Orla", Way.LORD, 4650, 540, 4).body(.8, 2.2, "human", "armour").pace(1.3, 3.9, 300, 2.9).worth(200, 220).boss(4.2, 50);
        f.does("cut", 32, 26, 5).at(0, 3.1).often(3, 0).lunge(.9).track(230).steady(90).then("back", .7);
        f.does("back", 29, 24, 5).at(0, 3).often(0, 0).lunge(.5).track(190).steady(90).then("thrust", .25);
        f.does("thrust", 41, 32, 7).at(2, 5.2).often(2, 4).lunge(2.5).track(190).steady(90);
        f.does("late", 37, 30, 6).at(0, 3.1).often(1.6, 5).lunge(1.1).track(210).steady(90).then("back", .4);
        f.does("rise", 35, 40, 7).at(0, 3.4).often(4, 0).lunge(1.5).track(210).steady(90).then("wheel", .6);
        f.does("wheel", 28, 34, 8).at(0, 3).often(2, 7).lunge(.5).about(55, 0).track(200).steady(140).then("thrust", .35);
        f.does("past", 34, 30, 7).at(0, 2.4).often(3, 4).about(115, 180).track(0).steady(90);
        f.does("answer", 37, 34, 6).at(0, 3.8).often(0, 0).lunge(1.5).track(240).steady(90);
        f.does("pommel", 17, 60, 10).at(0, 2.6).often(0, 3).lunge(1.3).track(230).steady(90);
        f.does("fall", 46, 50, 8).at(0, 3.6).often(2, 4).lunge(1.3).track(150).steady(140);
        f.does("reap", 34, 40, 8).at(0, 3).often(2, 5).lunge(.9).track(110).steady(140);
        f.does("one", 34, 28, 5).at(0, 3.8).often(3, 5).lunge(1.4).track(200).steady(140).then("two", .8);
        f.does("two", 31, 26, 5).at(0, 9).often(0, 0).lunge(1).track(190).steady(140).then("three", .8);
        f.does("three", 48, 56, 10).at(0, 9).often(0, 0).lunge(2).track(130).steady(200).ring(4);
        // ---- Lord Fenn, in what he drowned in
        f = add("fenn", "Lord Edric Fenn", Way.LORD, 3250, 500, 4).body(.9, 2.6, "human", "flesh").pace(1.5, 4.6, 260, 2.8).worth(200, 220).boss(4.5, 60);
        f.does("lunge", 40, 28, 5).at(2.2, 5.6).often(3, 2).lunge(2.5).track(190).steady(90);
        f.does("cut", 35, 26, 5).at(0, 3.2).often(3, 0).lunge(1.1).track(190).steady(90).then("backcut", .6);
        f.does("backcut", 32, 24, 5).at(0, 3.2).often(0, 0).lunge(.9).track(160).steady(90).then("lunge", .35);
        f.does("glide", 39, 30, 5).at(1.4, 7).often(3, 2.5).lunge(6).past(1.1).track(200).steady(90).then("swirl", .55);
        f.does("swirl", 38, 32, 8).at(0, 3.4).often(2, 4.5).lunge(.3).about(55, 0).track(170).steady(90).then("lunge", .3);
        f.does("wells", 37, 40, 9).at(0, 14).often(2, 13).track(200).steady(120).shot("own").red();
        f.does("bow", 37, 40, 9).at(0, 9).often(1.2, 8).track(60).steady(200).shot("own").red();
        f.does("haul", 35, 30, 2).at(2.6, 6).often(3, 2.4).lunge(1.2).track(170).steady(90).then("butt", .8);
        f.does("reap", 43, 44, 9).at(0, 5).often(2, 3).lunge(.7).track(150).steady(200);
        f.does("butt", 22, 30, 9).at(0, 2.2).often(2, 1).lunge(.8).track(240).steady(60);
        f.does("up", 41, 46, 11).at(0, 6).often(0, 0).track(0).shot("own");
        f.does("tide", 45, 56, 13).at(2, 20).often(0, 12).track(60).steady(200).shot("own");
        // ---- Amaranth, and those who hold the light for him
        f = add("amaranth", "Amaranth", Way.LORD, 4800, 560, 4).body(.9, 2.6, "gilded", "armour").pace(1.4, 5, 280, 3.4).worth(240, 0).boss(4.5, 60);
        f.does("stab", 43, 30, 6).at(2, 6.2).often(3, 1.6).lunge(1.5).track(180).steady(90).red().sure(.45).then("again", .45);
        f.does("again", 42, 26, 5).at(0, 6.2).often(0, 0).lunge(1).track(150).steady(90);
        f.does("round", 47, 40, 9).at(0, 4.4).often(2, 5).about(60, 0).track(120).steady(140);
        f.does("sweep", 44, 40, 9).at(0, 4.8).often(3, 2).lunge(.5).track(120).steady(120).then("stab", .4);
        f.does("cast", 50, 36, 8).at(5, 30).often(2.4, 4).track(260).sure(.3).shot("gold shaft");
        f.does("noon", 57, 60, 12).at(0, 5).often(0, 11).track(0).steady(200).shot("own");
        f.does("gaze", 19, 16, 2).at(3, 16).often(0, 14).track(90).steady(200).shot("own");
        f.does("slash", 42, 30, 5).at(0, 3).often(3, 0).lunge(1.3).track(230).steady(60).then("return", .7);
        f.does("return", 40, 28, 5).at(0, 3).often(0, 0).lunge(.9).track(190).steady(60).then("rush", .3);
        f.does("scoop", 45, 36, 6).at(0, 3.2).often(2.6, 1).lunge(1.4).track(210).steady(60).then("hew", .45);
        f.does("hew", 59, 56, 9).at(0, 4.4).often(2.2, 5).lunge(2.4).track(150).steady(140).red().sure(.55);
        f.does("spin", 47, 36, 8).at(0, 3.2).often(2, 4).lunge(.6).about(55, 0).track(200).steady(90);
        f.does("rush", 52, 40, 8).at(3, 7).often(2, 3).lunge(3.6).track(150).steady(90).sure(.2);
        f = add("gilded mirror", "One Who Holds the Light", Way.DUEL, 110, 400, 3).body(1.1, 1.6, "gilded", "armour").pace(0, 0, 90, 3).worth(0, 0);
        // ---- soldiers. Each house has a few kinds, and they stand against us or beside us as it has been settled, see game.foe.Siege.
        // The Crown's: they hold a line, and that is all they were ever taught.
        f = add("crown guard", "Crown Guard", Way.SHIELD, 190, 110, 2).body(.8, 1.95, "human", "armour").pace(1.5, 4.8, 320, 2.8).worth(6, 8).fear(.1);
        f.does("stab", 26, 20, 4).at(0, 2.6).often(3, 0).lunge(.9).track(200);
        f.does("bash", 14, 34, 9).at(0, 1.6).often(1, 6).lunge(1).track(160);
        f = add("crown bowman", "Crown Bowman", Way.RANGED, 105, 46, 1).body(.75, 1.9, "human", "cloth").pace(1.5, 4.8, 400, 18).worth(6, 8).fear(.1);
        f.sight = 40;
        f.does("shoot", 30, 14, 3).at(4, 38).often(3, 2.4).track(300).shot("arrow");
        f.does("kick", 10, 24, 8).at(0, 1.2).often(5, 4);
        // The Leavings: whoever is off his feet or has his back turned. Alone they would rather not.
        f = add("leaving billman", "Leaving Billman", Way.SKIRMISH, 118, 58, 1).body(.75, 1.9, "human", "cloth").pace(1.6, 5.4, 420, 4.4).worth(6, 9).fear(.4);
        f.does("thrust", 26, 20, 4).at(1, 3.6).often(3, 0).lunge(1.2).track(220);
        f.does("chop", 31, 26, 5).at(0, 2.6).often(2, 1).lunge(.9).track(190);
        // It brings one nearer, and does not hurt much: what comes after it does.
        f.does("hook", 13, 44, -7).at(1.2, 3).often(1.6, 5).lunge(.5).track(170).steady(20).then("chop", .7);
        f = add("leaving bowman", "Leaving Bowman", Way.RANGED, 84, 36, 1).body(.75, 1.85, "human", "cloth").pace(1.7, 5.4, 480, 15).worth(6, 9).fear(.5);
        f.sight = 34;
        f.does("shoot", 24, 10, 2).at(4, 30).often(3, 2.8).track(380).shot("arrow").then("snap", .6);
        f.does("snap", 20, 8, 2).at(4, 30).often(0, 0).track(300).shot("arrow");
        f.does("kick", 8, 22, 9).at(0, 1.3).often(5, 3);
        // House Marrow: slow, dear, and made to go through things.
        f = add("marrow shieldman", "Marrow Shieldman", Way.SHIELD, 245, 190, 3).body(.9, 1.95, "human", "armour").pace(1.2, 3.4, 190, 2.6).worth(10, 14);
        f.does("smash", 32, 34, 6).at(0, 2.3).often(3, 0).lunge(.8).track(150).steady(24);
        f.does("bash", 16, 46, 12).at(0, 1.9).often(1.4, 5).lunge(1.3).track(110).steady(30).red().sure(.5);
        f = add("marrow hammerman", "Marrow Hammerman", Way.DUEL, 270, 165, 4).body(.9, 2, "human", "armour").pace(1.3, 4, 210, 3.2).worth(12, 16);
        f.does("sweep", 33, 42, 12).at(0, 2.8).often(2, 0).lunge(.7).track(140).steady(40).then("chop", .35);
        f.does("chop", 42, 56, 8).at(.4, 3).often(3, 3).lunge(.9).track(130).steady(60).ring(3.2);
        // House Fenn: the dead. They are in no hurry and nobody has ever seen one of them blink.
        f = add("fenn spear", "Eel-Spear", Way.DUEL, 185, 95, 2).body(.8, 1.95, "drowned", "flesh").pace(1.2, 4.2, 240, 4.6).worth(8, 12);
        f.wet = true;
        f.does("thrust", 31, 26, 5).at(1.6, 4.4).often(3, 0).lunge(1.5).track(170).steady(14).then("sweep", .4);
        f.does("sweep", 24, 30, 9).at(0, 3).often(2, 0).lunge(.5).track(150).steady(14);
        // His guests, if they have been given cause.
        for (String[] w : new String[][]{{"aunt", "Lady Ottoline"}, {"bride", "Miss Loveday Marsh"}, {"captain", "Captain Wade"}, {"fiddler", "Jem Tarry"}, {"pedlar", "Mother Corrie"}, {"steward", "Mr. Purslow"}, {"tides", "Doctor Hobday"}}) {
            f = add("fenn " + w[0], w[1], Way.DUEL, 210, 105, 2).body(.8, 1.95, "drowned", "flesh").pace(1.2, 4.2, 240, 4.6).worth(10, 14);
            f.wet = true;
            f.does("thrust", 31, 26, 5).at(1.6, 4.4).often(3, 0).lunge(1.5).track(170).steady(14).then("sweep", .4);
            f.does("sweep", 24, 30, 9).at(0, 3).often(2, 0).lunge(.5).track(150).steady(14);
        }
        f = add("fenn knight", "Drowned Knight", Way.DUEL, 265, 150, 3).body(.9, 2.05, "armour", "armour").pace(1.3, 4, 210, 3.4).worth(14, 18);
        f.wet = true;
        f.does("chop", 36, 36, 6).at(0, 2.5).often(3, 0).lunge(.9).track(150).steady(30).then("sweep", .45);
        f.does("sweep", 30, 32, 9).at(0, 2.6).often(2, 0).lunge(.7).track(140).steady(30);
        f.does("thrust", 35, 32, 7).at(1.6, 4).often(2, 4).lunge(1.5).track(130).steady(30).red().sure(.45);
        // And the Gilded's, for when they come all together.
        f = add("gilded pike", "Gilded Pike", Way.DUEL, 150, 70, 2).body(.75, 1.95, "gilded", "cloth").pace(1.5, 4.8, 300, 4.6).worth(8, 12);
        f.does("thrust", 30, 24, 5).at(1.6, 4.4).often(3, 0).lunge(1.4).track(170).steady(8).then("sweep", .3);
        f.does("sweep", 24, 28, 9).at(0, 3).often(2, 0).lunge(.5).track(150).steady(8);
        f = add("gilded lamp", "Lampbearer", Way.DUEL, 210, 110, 3).body(.8, 2, "gilded", "armour").pace(1.3, 4, 240, 4).worth(14, 18);
        // Where it comes down it stays alight.
        f.does("chop", 34, 40, 7).at(0, 3).often(3, 2).lunge(.8).track(140).steady(20).burns();
        f.does("sweep", 28, 32, 10).at(0, 3).often(2, 0).lunge(.6).track(140).steady(20);
        // No soldier, but it is in the way and it can be broken.
        f = add("siege ladder", "Ladder", Way.THING, 130, 900, 5).body(1.1, 10.2, "bones", "wood").pace(0, 0, 0, 1).worth(0, 0);
        f.does("raise", 0, 0, 0).at(0, .1).often(0, 0);
        // ---- the four who keep things. What they do with these is their own affair: see game.foe.Wyrm. A shot called "own" is one they see to themselves.
        f = add("hawthorn", "Hawthorn, Who Keeps the Spring", Way.DRAGON, 1750, 210, 5).body(3.2, 4.4, "hawthorn", "wood").pace(2, 9, 95, 6).worth(400, 400).boss(5.5, 90);
        f.does("bite", 28, 40, 8).at(3, 10).often(3, 0).track(70).keeps(12.6, 0, 0);
        f.does("clawL", 24, 32, 9).at(0, 7).often(3, 0).track(40).keeps(11.2, 1.2, -25);
        f.does("clawR", 24, 32, 9).at(0, 7).often(3, 0).track(40).keeps(11.2, 1.2, 25);
        f.does("tail", 24, 44, 11).at(0, 10).often(2, 3).track(0).shot("own");
        f.does("stomp", 20, 50, 10).at(0, 8).often(1, 8).track(30).red().ring(11).keeps(10.6, 2, 0);
        f.does("uproot", 32, 50, 10).at(9, 40).often(1, 7).track(150).shot("own");
        f.does("roots", 20, 34, 4).at(8, 30).often(1, 10).track(60).shot("own").red();
        f.does("breath", 14, 20, 4).at(4, 11).often(1, 10).track(60).shot("own").red();
        f.does("gore", 38, 60, 14).at(0, 10).often(0, 0).track(50).red().sure(.3);
        f = add("dirge", "Dirge, Who Keeps the Dead", Way.DRAGON, 3000, 290, 5).body(2.8, 4, "dirge", "bone").pace(2.2, 8, 110, 7).worth(500, 500).boss(5, 90);
        f.does("bite", 31, 44, 8).at(4, 12.5).often(3, 0).track(80).keeps(14.4, 0, 0);
        f.does("wingL", 27, 38, 10).at(0, 11).often(3, 0).track(50).keeps(10.5, 1.5, -32);
        f.does("wingR", 27, 38, 10).at(0, 11).often(3, 0).track(50).keeps(10.5, 1.5, 32);
        f.does("tail", 26, 44, 11).at(0, 11).often(2, 3).track(0).shot("own");
        f.does("breath", 15, 20, 3).at(4, 14).often(1, 10).track(60).shot("own").red();
        f.does("wail", 0, 0, 0).at(0, 40).often(1, 22).track(40).shot("own").red();
        f.does("dive", 0, 0, 0).at(0, 60).often(1, 9).track(20).shot("own");
        f.does("burst", 36, 60, 12).at(0, 6).often(0, 0).track(0).shot("own");
        f = add("kiln", "Kiln, Who Keeps the Fire", Way.DRAGON, 3500, 290, 5).body(3.6, 4.2, "kiln", "stone").pace(1.8, 6, 80, 6).worth(650, 600).boss(6, 90);
        f.does("bite", 33, 46, 10).at(0, 8).often(3, 0).track(60).keeps(10.6, 0, 0);
        f.does("hammer", 40, 60, 10).at(0, 8).often(2, 5).track(50).red().ring(10).keeps(8.6, 2.6, 0).sure(.8);
        f.does("stamp", 26, 40, 9).at(0, 6).often(2, 4).track(30).red().ring(8).keeps(8.6, 2.6, 0);
        f.does("tail", 30, 48, 12).at(0, 9).often(2, 3).track(0).shot("own");
        f.does("roll", 44, 70, 16).at(8, 40).often(1, 10).track(110).shot("own").red().sure(Rush.ROLL.sure);
        f.does("slide", 36, 60, 14).at(6, 20).often(1, 7).track(110).shot("own").red().sure(Rush.SLIDE.sure);
        f.does("breath", 17, 24, 4).at(3, 13).often(1, 10).track(50).shot("own").red();
        f.does("spit", 24, 40, 8).at(8, 40).often(1, 5).track(120).shot("own");
        f.does("lash", 34, 52, 14).at(4, 10).often(3, 6).track(70).shot("own");
        f.does("vent", 45, 80, 16).at(0, 9).often(1, 12).track(0).shot("own").red();
        f.does("drum", 0, 0, 0).at(0, 60).often(1, 24).track(20).shot("own");
        f = add("vesper", "Vesper, Who Keeps the Sun", Way.DRAGON, 3600, 400, 5).body(3.2, 4.4, "vesper", "armour").pace(10, 16, 160, 6).worth(900, 0).boss(5, 200);
        f.does("bite", 32, 50, 14).at(0, 21).often(3, 3).track(0).shot("own");
        f.does("breath", 14, 20, 4).at(0, 60).often(1, 9).track(0).shot("own").red();
        f.does("gust", 12, 30, 22).at(0, 28).often(1, 8).track(0).shot("own").red();
        f.does("flares", 20, 30, 6).at(0, 60).often(1, 8).track(0).shot("own");
        f.does("shake", 0, 0, 0).at(0, 60).often(1, 11).track(0).shot("own").red();
        // ---- the great ones of the realm. What they do with these is for their minds: see game.foe.Lord.
        // Hald: with the hammer as it is, with the hammer out of the fire, and with it on a chain.
        f = add("hald", "Lord Hald Marrow", Way.LORD, 3150, 480, 5).body(1.7, 4.5, "ogre", "armour").pace(1.9, 5, 150, 4).worth(450, 480).boss(5, 60);
        f.does("sweep", 32, 44, 11).at(0, 4).often(3, 0).lunge(1.2).track(120).steady(120).then("backhand", .6);
        f.does("backhand", 30, 40, 11).at(0, 4).often(0, 0).lunge(1).track(120).steady(120).then("drop", .35);
        f.does("drop", 44, 70, 9).at(1, 4.6).often(2, 5).lunge(1.5).track(120).steady(200).red().sure(.5).ring(6.5);
        f.does("butt", 23, 40, 12).at(0, 1.6).often(3, 2).lunge(.8).track(150).steady(90);
        f.does("cuff", 23, 34, 8).at(0, 2).often(2, 1).lunge(1).track(170).steady(90).then("sweep", .45);
        f.does("stamp", 24, 50, 10).at(0, 1.8).often(1, 12).about(80, 0).track(40).steady(150).red().ring(3.4);
        f.does("heel", 24, 44, 13).at(0, 2.4).often(2.4, 5).about(120, 180).track(0).steady(120);
        f.does("wade", 36, 56, 12).at(5, 10).often(3, 5).lunge(6.2).track(110).steady(160);
        f.does("stoke", 0, 0, 0).at(0, 99).often(0, 4).track(0).shot("own");
        f.does("cast", 34, 50, 9).at(5, 14).often(4, 3.4).track(130).steady(120).shot("own");
        f.does("whirl", 31, 46, 12).at(0, 12).often(3, 11).track(0).steady(260).shot("own");
    }
}
