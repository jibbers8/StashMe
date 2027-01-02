package com.hoard.engine.cast;

import com.hoard.engine.model.Coat;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Paint;

import java.util.HashMap;
import java.util.Map;

import static com.hoard.engine.model.Coat.cloth;
import static com.hoard.engine.model.Coat.fur;
import static com.hoard.engine.model.Coat.leather;
import static com.hoard.engine.model.Coat.plate;
import static com.hoard.engine.model.Coat.ramp;
import static com.hoard.engine.model.Coat.wood;
import static com.hoard.engine.model.Paint.NORTH;

/** Everybody who has a name, and some who only live here. Ask for them by who they are: "wizard", "queen", "townsman 2". */
public final class People {
    private static final Map<String, Role> MADE = new HashMap<String, Role>();
    private static final Coat LEATHER = leather(ramp(0x6E4A30)), DARK = leather(ramp(0x43332C)), LINEN = cloth(ramp(0xD2C3A0, .8)), BRASS = plate(ramp(0xBC8C3A)), STEEL = plate(ramp(0x8E959E)), WAX = Coat.skin(ramp(0xE8DAAE, .7));
    private static final Coat WHITE = fur(ramp(0xD6D2C6, .7)), GREY = fur(ramp(0x98948C, .8)), BLACK = fur(ramp(0x3A3432)), CHESTNUT = fur(ramp(0x6B4028)), GINGER = fur(ramp(0xB8622E)), STRAW = fur(ramp(0xC9A25A)), MOUSE = fur(ramp(0x7C6650));
    private static final int FLAME = 0xFFFF9A2E, HEART = 0xFFFFE39A;

    private People() {
    }

    /** Never nothing: somebody nobody has heard of is a plain townsman, always the same one. */
    public static Role role(String who) {
        Role r = find(who);
        return r != null ? r : find("townsman " + (1 + (who.hashCode() & 7)));
    }

    /** Or null. */
    static synchronized Role find(String who) {
        Role r = MADE.get(who);
        if (r == null && (r = who.startsWith("hero ") ? hero(who) : make(who)) != null) MADE.put(who, r);
        return r;
    }

    /** "hero plate great squire": what we wear, which family of weapon, and which one. */
    private static Role hero(String who) {
        String[] w = who.split(" ");
        String family = w.length > 2 ? w[2] : "sword";
        return Hero.of(w[1], family, w.length > 3 ? w[3] : first(family));
    }

    /** The one of its family that we have first. */
    private static String first(String family) {
        switch (family) {
            case "great": return "woodsplitter";
            case "knives": return "cutpurses";
            case "bow": return "poacher";
            case "staff": return "crook";
            default: return "squire";
        }
    }

    private static Role make(String who) {
        Role seen = Folk.seen(who);
        if (seen == null) seen = Court.of(who);
        if (who.startsWith("hold.")) return Leavings.of(who);
        if (seen == null) seen = Seven.of(who);
        if (seen == null) seen = Affronted.of(who);
        if (seen != null) return seen;
        // Those we meet twice: as a foe, and as a friend afterwards; and who speaks for a dragon, which has nothing to say.
        if (who.equals("wat") || who.startsWith("lord.")) {
            String to = who.equals("wat") ? "sorrel" : who.equals("lord.kiln") ? "runa" : who.equals("lord.dirge") ? "hester" : who.substring(5);
            Role r = Roster.role(to);
            return r != null ? r : find("townsman 1");
        }
        // Several of one kind, who stand about when they are not fighting: "forty 3".
        if (who.matches("(forty|[a-z]+ (guard|bowman|billman|shieldman|hammerman)) \\d+")) return Roster.role(who.substring(0, who.lastIndexOf(' ')));
        switch (who) {
            case "queen": return queen();
            case "wizard": return wizard();
            case "reeve": return reeve();
            case "child": return child();
            case "child 2": return small("child 2", Person.PALE, 0x5E7A4A, 0x3E5A6E);
            case "child 3": return small("child 3", Person.DARK_SKIN, 0x8A4A5A, 0x4A4440);
            case "smith": return smith();
            case "chandler": return chandler();
            case "innkeep": return innkeep();
            case "goblin.cook": return new GoblinCook();
            case "beekeeper": return beekeeper();
            case "ferryman": return ferryman();
            case "ghost.knight": return osric();
            case "hester": return hester();
            case "ghost.queue": return edith();
            case "ghost.wilf": return wilf();
            case "sexton": return sexton();
            case "annis": return annis();
            case "miner": return miner();
            case "penn": return mab();
            case "lampman": return lampman();
            case "keeper": return keeper();
            case "groom": return groom();
            case "townsman 3": return guard(who, 1);
            case "townsman 3 2": return guard(who, 2);
            case "townsman 3 3": return guard(who, 3);
            case "townsman 3 4": return guard(who, 4);
            case "townsman 3 5": return guard(who, 5);
            case "townswoman 3": return orla();
            default:
        }
        boolean man = who.startsWith("townsman"), woman = who.startsWith("townswoman");
        if (!man && !woman) return null;
        String n = who.substring(who.lastIndexOf(' ') + 1);
        int i = 1;
        try {
            i = Integer.parseInt(n);
        } catch (NumberFormatException e) {
            // Then the first will do.
        }
        Person own = man ? neighbour(who, i) : neighbourWoman(who, i);
        return own != null ? own : man ? townsman(who, i) : townswoman(who, i);
    }

    // ---- the castle

    /** Small, wide awake, and wearing every blanket in the castle. The crown is on top because that is where it goes. */
    private static Role queen() {
        Person q = new Person("queen", Person.PALE);
        Coat red = cloth(ramp(0x9A3038)), blue = cloth(ramp(0x43597C)), check = cloth(ramp(0xB08A56)).side(Coat.ROUND, (f, x, y, z, u, v, w, h) -> {
            int a = Math.floorMod(f == Paint.EAST || f == Paint.WEST ? z : x, 4), b = Math.floorMod(y, 4);
            return ramp(0xB08A56)[a == 0 && b == 0 ? 1 : a == 0 || b == 0 ? 2 : 4];
        });
        q.shape(10, 7, 9, 5, 3, .4).legs(2, LINEN, cloth(ramp(0x8A5A6A)), 2).top(red, red).sleeves(red, false);
        q.gown(red.bottom(1, cloth(ramp(0xD8C27A))), 9);
        // Three blankets, one over the next, each a little further out than she is.
        q.chestBone.over(-5, -3, -3.5, 10, 9, 7, .3, check.torn(1)).over(-5.5, 3, -4, 11, 5, 8, .2, blue.bottom(1, cloth(ramp(0xD8C27A))).on(NORTH, 5, 0, "3", "3", "3", "3", "3")).over(-4.5, 7, -3.5, 9, 3, 7, .85, fur(ramp(0x6A4A38, .8)));
        // Dark, that collar: under white hair a white one was taken for a beard.
        q.chestBone.over(-4, 9, 0, 8, 3, 4, .5, fur(ramp(0x6A4A38, .8)));
        q.face(0x3E6A8A, 0xA89E92, Person.FINE, 1, 2);
        q.hair(WHITE, 4, "........", ".3____3.", "3______3").headBone.box(-3, 5, 3, 6, 5, 4, WHITE).box(-2, 9, 2.6, 4, 2, 4, WHITE.shade(1));
        crown(q.headBone, 8, 4, BRASS.shade(1), 0xC23A3A);
        q.stand(q.at(1.6, 4.4, -5.4, 60, 10, 0, 0), q.at(-1.6, 3.8, -5, -60, 10, 0, 0), 0);
        return q.works(3.2, .8, "head -8 14 0 | chest -3 0 0 | handR@ 2 6 -5.4 60 30 0", 1.4, "chest* 1 1 1 | head -4 -16 0 | handL@ -2 6.4 -5.4 -60 30 0", 2.3, "head 8 0 0 | chest 4 0 0 | handR@ 1.6 4.4 -5.4 60 10 0");
    }

    private static void crown(Model.Bone head, double y, int half, Coat gold, int jewel) {
        Coat c = gold.ink("j", jewel);
        for (int i = 0; i < 2; i++) {
            head.front(-half, y, i == 0 ? -half - .5 : half - 1, 1, c, "." + (half > 4 ? "  . ..  ." : "  ..  ."), "..j..j..".substring(0, 2 * half));
            head.cut(i == 0 ? -half - .6 : half - .4, y, -half + .5, 1, c, " .  .  ", ".......");
        }
    }

    /** Ambrose. The hat has been through more than he has, and he keeps his glasses on it. */
    private static Role wizard() {
        Person p = new Person("wizard", Person.FAIR);
        p.poise = .4f;
        int[] night = ramp(0x3E4A78, .95);
        Coat robe = cloth(night).ink("s", 0xD8B25A), hem = cloth(ramp(0xC09A48));
        p.shape(13.5, 7, 11, 5, 3, 1.6).legs(2, DARK, LEATHER, 3).top(robe.on(NORTH, 2, 2, "..s", "", "s..", "", ".s."), robe).sleeves(robe, false).belt(LEATHER, 0xD8B25A);
        p.gown(robe.bottom(1, hem).on(NORTH, 1, 2, "...s", "", "s....s", "", "..s"), 13);
        p.both("fore", b -> b.box(-2, -6, -2, 4, 4, 5, robe.shade(-1).bottom(1, hem)));
        // A muffler. It has never been cold enough to take off or warm enough to notice.
        Coat scarf = cloth(ramp(0xA8482E)).band(2, 1, cloth(ramp(0xD8B25A)));
        p.chestBone.over(-3.5, 9.4, -2.5, 7, 3, 5, .7, scarf).box(1, 3, -4, 2, 7, 1, scarf.torn(1));
        p.chestBone.box(-3.4, .2, -3.8, 3, 4, 1, LEATHER).box(-3, 3.4, -3.9, 1, 3, 1, LINEN).box(-1.6, 3.6, -3.9, 1, 2, 1, BRASS);
        p.face(0x4A7A8A, 0xD6D2C6, Person.MERRY, 2, 3);
        p.hair(WHITE, 7, "........", "3______3", "3______3", "3______3").beard(WHITE, 5, 8, true);
        p.headBone.box(-4.7, 4, -5.6, 1, 1, 4, BRASS);
        // The hat: a brim, and then three goes at a cone.
        Coat hat = cloth(night).shade(0);
        p.headBone.over(-7, 7, -7, 14, 1, 14, .1, hat).over(-4.5, 8, -4.5, 9, 3, 9, .2, hat.band(2, 1, hem));
        Model.Bone t = p.headBone.bone("hat", 0, 11, 0).joined().turned(-9, 0, 7);
        t.box(-3.5, -.5, -3.5, 7, 4, 7, hat.on(NORTH, 1, 1, "s", "..", "...s").ink("s", 0xD8B25A));
        Model.Bone u = t.bone("hat2", 0, 3.5, .4).joined().turned(-20, 0, 12);
        u.box(-2.5, -.6, -2.5, 5, 4, 5, hat.shade(1));
        Model.Bone v = u.bone("hat3", 0, 3.4, .4).joined().turned(-34, 0, 24);
        v.box(-1.5, -.6, -1.5, 3, 4, 3, hat).box(-.5, 3, -.5, 1, 3, 1, hat.shade(1)).box(-1, 5.6, -1, 2, 2, 2, BRASS.shade(1));
        // Glasses, which he will ask you if you have seen.
        p.headBone.box(-3.4, 8.6, -5.6, 3, 2, 1, Coat.flat(ramp(0xAFC8D0)).edge(BRASS)).box(.4, 8.6, -5.6, 3, 2, 1, Coat.flat(ramp(0xAFC8D0)).edge(BRASS));
        Model.Bone s = p.model.get("handR").bone("staff", 0, 0, 0);
        Coat ash = Coat.shaft(ramp(0x7A5A3E));
        s.box(-.5, -.5, -14, 1, 1, 30, ash).over(-.5, -.5, -2, 1, 1, 5, .3, DARK).box(-1, -1, -17, 2, 2, 4, ash).box(-3, -.5, -19, 3, 1, 1, 0, 40, 0, ash).cut(-.5, -3, -23, 1, ash, "  ...  ", " .   . ", ".     .", ".     .", ".    ..", " .  .. ", "    .  ");
        p.flame(s, "wick", 0, 0, -19.6, 2, 0xFF6AB8FF, 0xFFE8F6FF).turned(-90, 0, 0);
        p.model.mark("tip", s, 0, 0, -20);
        p.stand(p.at(6.6, 5.4, -4.6, 0, 88, 0, 0), p.hang(-1), 1);
        p.dangle("hat2", 0, 4, 0, 130, 7, 60, 22);
        p.dangle("hat3", 0, 5, 0, 80, 5, 60, 34);
        // Reads something in the air, disagrees with it.
        return p.works(3.6, .5, "handL@ -3 9 -7 -20 40 0 | head -6 10 0", 1, "handL@ -5 10 -7 -10 50 0 | head -4 16 0", 1.5, "handL@ -2 8.6 -7.4 -30 40 0 | head -6 6 0", 2.1, "handL@ -5 11 -6 0 80 0 | head 6 8 8", 2.8, "handL@ -1.4 9.6 -6.4 -50 70 0 | head -10 0 -6 | chest -3 0 0");
    }

    /** Moll. She worries for three hundred households, in ink. */
    private static Role reeve() {
        Person p = new Person("reeve", Person.BROWN);
        p.poise = -.5f;
        Coat coat = cloth(ramp(0x4E5A4A)), grey = cloth(ramp(0x7A7468));
        p.shape(12, 7, 10, 4, 3, 1.4).legs(3, grey, DARK, 4).top(LINEN, grey).sleeves(coat, false);
        p.chestBone.over(-3.5, -1, -2, 7, 11, 4, .4, coat.on(NORTH, 2, 0, "0_0", "0_0", "0_0", "0_0", "0_0", "0b0", "0.0", "0b0", "0.0").ink("b", 0xBC8C3A));
        p.gown(coat, 8).belt(LEATHER, 0xBC8C3A);
        p.both("fore", b -> b.over(-1.5, -5, -1.5, 3, 4, 3, .55, Coat.flat(ramp(0x2C2A30))));
        p.chestBone.box(-2, 9, -2.8, 4, 2, 1, LINEN.shade(1)).box(2.2, .6, -2.8, 1, 3, 1, BRASS);
        p.face(0x3A2A20, 0x35302F, 2, 1, 2);
        p.hair(BLACK, 5, "33333333", "2__33__2", "3______3").headBone.box(-2, 4.6, 3.6, 4, 4, 3, BLACK).box(2, 7, 2, 1, 1, 6, 0, 30, 20, fur(ramp(0xE6E0D0, .7)));
        // Tired: under the eyes.
        p.headBone.box(-3, 2.6, -4.7, 2, 1, 1, p.skin.shade(-1)).box(1, 2.6, -4.7, 2, 1, 1, p.skin.shade(-1));
        Model.Bone book = p.model.get("handL").bone("ledger", 0, 0, 0);
        book.box(-4, 0, -5, 8, 1, 6, 10, 0, 0, leather(ramp(0x7A2E2A)).edge(BRASS)).box(-3.5, .8, -4.6, 7, 1, 5, 10, 0, 0, LINEN.shade(1).on(Paint.UP, 0, 0, "...1...", ".11111.", "...1...", ".11111.", "...1...")).box(-.5, 1, -7.4, 1, 1, 3, 30, 0, 0, cloth(ramp(0xA8302E)));
        Model.Bone quill = p.model.get("handR").bone("quill", 0, 0, 0);
        quill.box(-.5, -.5, -3, 1, 1, 4, WHITE).box(-.5, -.5, 1, 1, 2, 4, 20, 0, 0, WHITE.shade(1));
        p.stand(p.hang(1), p.at(-1.6, 4.4, -6, 10, 14, 0, 0), -1);
        return p.works(3, .4, "handR@ 1.6 6.4 -7 40 -40 0 | head -18 0 0 | chest -4 0 0", .7, "handR@ -.6 6.4 -7 40 -40 0", 1, "handR@ 1.6 6 -7.6 40 -40 0", 1.3, "handR@ -.8 6 -7.6 40 -40 0", 1.9, "handR@ 2.6 9.6 -6 30 70 0 | head 4 8 6", 2.5, "handR@ .6 6 -7 40 -40 0 | head -18 0 0");
    }

    /** Pip, who is eight, and has questions. */
    private static Role child() {
        Person p = new Person("child", Person.TAN);
        p.poise = .8f;
        Coat jersey = cloth(ramp(0xB8742E)).band(3, 1, cloth(ramp(0x7A3A2A))).band(5, 1, cloth(ramp(0x7A3A2A)));
        p.runSpeed = 5.4f;
        p.restless = 2.6f;
        p.walkStride = .95f;
        p.runStride = 1.9f;
        p.runLift = 4;
        p.bob = 1.1f;
        p.shape(6.8, 6, 7, 4, 2, 0).legs(2, cloth(ramp(0x5A5F6E)), LEATHER, 2).top(jersey, cloth(ramp(0x5A5F6E))).sleeves(jersey, false);
        // His mum's scarf's little brother, and a wooden sword he made himself.
        p.chestBone.over(-3, 5.6, -2, 6, 2, 4, .5, cloth(ramp(0x4C78A8))).box(1, 1, -3.2, 2, 5, 1, cloth(ramp(0x4C78A8)).torn(1));
        p.face(0x4A3020, 0x6B4028, 0, 1, 1);
        p.hair(CHESTNUT, 4, "........", "..3..33.", "3_3__2_3", "________").headBone.box(1, 8, -1, 2, 2, 2, 20, 0, -20, CHESTNUT).box(-2, 8.2, -3, 2, 1, 3, 0, 20, 10, CHESTNUT.shade(1));
        Model.Bone s = p.hipBone.bone("toy", -3.6, 0, 1).turned(28, 0, 0);
        s.box(-.5, -5, -.5, 1, 8, 1, wood(ramp(0x9A7A4E))).box(-.5, 1, -2, 1, 1, 4, wood(ramp(0x7A5A38)));
        p.model.get("handR").bone("blade", 0, 0, 0).box(-.5, -.5, -9, 1, 1, 11, wood(ramp(0x9A7A4E))).box(-.5, -2, -2.6, 1, 4, 1, wood(ramp(0x7A5A38)));
        p.stand(p.hang(1), p.hang(-1), 0).takes("toy", "bladeR");
        p.size = new Size(.55, 1.45, 1.2);
        // Sword fights with nobody, and wins.
        return p.works(2.6, .14, "handR@ -4 2 -2 40 -40 0", .16, "#tool 1", .4, "handR@ 5 8 0 0 80 0 | chest 4 -14 0", .55, "handR@ 1 3 -6 30 -20 0 | chest -6 14 0 | hip+ 0 -1 -1", .85, "handR@ -4 6 -4 90 10 0 | chest 0 20 0", 1.1, "handR@ 5 5 -5 -30 10 0 | chest 0 -16 0 | hip+ 0 0 0", 1.6, "handR@ 4 13 -1 0 90 0 | handL@ -4 13 -1 0 90 0 | hip+ 0 2 0 | head 14 0 0 | jaw -20 0 0", 2, "hip+ 0 -.6 0 | head 8 0 0", 2.3, "handR@ -4 2 -2 40 -40 0 | handL@ -4 1 -1 0 0 0", 2.32, "#tool 0");
    }

    /** One of those Pip will not play with, because they only ever run. */
    private static Role small(String who, int skin, int wool, int hose) {
        Person p = new Person(who, skin);
        p.poise = .8f;
        p.runSpeed = 5.4f;
        p.restless = 2.8f;
        p.walkStride = .95f;
        p.runStride = 1.9f;
        p.runLift = 4;
        p.bob = 1.1f;
        Coat jersey = cloth(ramp(wool)), legs = cloth(ramp(hose)), hair = who.endsWith("2") ? CHESTNUT.shade(-1) : CHESTNUT;
        p.shape(6.6, 6, 7, 4, 2, 0).legs(2, legs, LEATHER, 2).top(jersey, legs).sleeves(jersey, false);
        p.face(0x3A2A20, 0x4B3020, 0, 1, 1);
        p.hair(hair, 4, "........", "..3..33.", "3_3__2_3", "________");
        p.stand(p.hang(1), p.hang(-1), 0);
        p.size = new Size(.55, 1.4, 1.2);
        // Jumps up and down, because it is not their turn yet.
        return p.works(1.2, .15, "hip+ 0 -1.4 0 | head 6 0 0", .35, "handR@ 4 14 -1 0 90 0 | handL@ -4 14 -1 0 90 0 | hip+ 0 2.4 0 | head -10 0 0", .55, "hip+ 0 -.8 0", .8, "handR@ 4 13 -1 0 90 0 | hip+ 0 2 0", 1, "hip+ 0 -.6 0");
    }

    // ---- the town

    /** Marrow. The biggest person for forty miles and the quietest. */
    private static Role smith() {
        Person p = new Person("smith", Person.DARK_SKIN);
        p.poise = .3f;
        Coat shirt = cloth(ramp(0x9C8A6E)), hose = cloth(ramp(0x4A4440)), burnt = leather(ramp(0x5E3E2C)).patches(5, true, Coat.flat(ramp(0x2C2220)));
        p.restless = .5f;
        p.walkStride = 1.6f;
        p.runStride = 2.8f;
        p.sway = 1;
        p.shape(13.5, 12, 12, 7, 5, .6).legs(5, hose, DARK, 5).top(shirt, hose).sleeves(shirt, true);
        p.belt(DARK, 0x8E959E).apron(burnt, 10, 11, 9);
        // Forearms, and what is on them: old burns, wraps, a hammer hung at the hip.
        p.both("fore", b -> b.over(-2.5, -7, -2.5, 5, 3, 5, .35, LEATHER.band(1, 1, DARK)));
        p.chestBone.box(2, 5, -4.6, 2, 2, 1, Coat.flat(ramp(0x2C2220)));
        Model.Bone ham = p.hipBone.bone("hammer", 7, 1, 1).turned(6, 0, -6);
        ham.box(-.5, -9, -.5, 1, 11, 1, wood(ramp(0x8A6A44))).box(-1.5, 1, -3, 3, 3, 6, STEEL.shade(-1));
        p.model.get("handR").bone("maul", 0, 0, 0).box(-.5, -.5, -9, 1, 1, 12, wood(ramp(0x8A6A44))).box(-1.5, -3, -11, 3, 6, 3, STEEL.shade(-1));
        p.face(0x2A1A12, 0x2C2523, 2, 2, 2);
        p.hair(BLACK, 6, "33333333", "3______3", "2______2").headBone.over(-4, 5, -4.5, 8, 2, 8, .65, cloth(ramp(0xA8482E))).box(-1.5, 4, 3.8, 3, 3, 2, BLACK);
        Model.Bone plait = p.headBone.bone("tress", 0, 4, 5).joined();
        for (int i = 0; i < 4; i++) plait.over(-1.5, -3 - i * 3, -1, 3, 3, 2, i % 2 == 0 ? .1 : -.15, BLACK.shade(i % 2));
        // Soot, on one cheek.
        p.headBone.box(2, 1.6, -4.75, 2, 2, 1, Coat.flat(ramp(0x3A2822)));
        p.stand(p.onHip(1), p.onHip(-1), 0).takes("hammer", "maulR");
        p.size = new Size(1, 2.25, 1.9);
        return p.works(1.7, .22, "handR@ 7 2 0 0 -30 0", .24, "#tool 1", .46, "chest 10 -12 0 | handR@ 5 13 -1 0 110 0 | handL@ -4 2 -7 -10 -20 0 | head -10 8 0", .62, "chest -14 6 0 | hip+ 0 -1.6 0 | handR@ 3 2 -9 4 -10 0", .72, "chest -11 6 0 | handR@ 3 3.4 -8.6 4 6 0", 1.1, "chest 8 -10 0 | hip+ 0 0 0 | handR@ 5 12 -2 0 104 0", 1.32, "chest -14 6 0 | hip+ 0 -1.6 0 | handR@ 3 2 -9 4 -10 0", 1.42, "chest -11 6 0 | handR@ 3 3.4 -8.6 4 6 0", 1.56, "handR@ 7 2 0 0 -30 0 | chest 0 0 0 | hip+ 0 0 0", 1.58, "#tool 0");
    }

    /** Tansy Wick, richest woman in the country, in wax to the elbow. */
    private static Role chandler() {
        Person p = new Person("chandler", Person.PALE);
        p.poise = -.7f;
        Coat plum = cloth(ramp(0x6A3E5C)), apron = cloth(ramp(0xC4B48C, .8)).patches(5, true, WAX);
        p.shape(13.5, 6, 10, 4, 2, .8).legs(2, DARK, LEATHER, 3).top(plum.on(NORTH, 2, 0, "11", "", "11", "", "11"), plum).sleeves(plum, true).gown(plum.bottom(1, BRASS), 12).apron(apron, 6, 10, 6);
        p.both("fore", b -> b.over(-1, -5.6, -1, 2, 4, 2, .5, WAX.torn(1)));
        p.both("hand", b -> b.over(-1.5, -1.5, -1.5, 3, 3, 3, .2, WAX.on(NORTH, 0, 1, "1.1")).box(-1, -2.6, -.5, 1, 2, 1, WAX));
        p.chestBone.over(-3, 8, -2, 6, 2, 4, .5, LINEN);
        // A belt of candles by the pound, wicks up.
        for (int i = 0; i < 4; i++) p.hipBone.box(3 + i % 2, -3.4 - i % 3, -1.6 + i, 1, 5, 1, WAX.shade(i % 2)).box(3 + i % 2, 1.6 - i % 3, -1.6 + i, 1, 1, 1, DARK);
        p.face(0x5E7A4A, 0xB8622E, 1, 1, 3);
        p.hair(GINGER, 4, "33333333", "33____33", "3______3").headBone.box(-3, 7.6, -2, 6, 4, 6, GINGER).box(-2, 11, -1, 4, 2, 4, GINGER.shade(1));
        // One behind each ear, and one alight on top, for working by.
        p.headBone.box(3.6, 6, -2, 1, 5, 1, 24, 0, -8, WAX).box(-4.6, 6, -2, 1, 5, 1, 24, 0, 8, WAX).box(-1, 12.6, 0, 2, 3, 2, WAX);
        p.flame(p.headBone, "wick", 0, 15.6, 1, 1, FLAME, HEART).joined();
        p.stand(p.folded(1), p.folded(-1), 0);
        // Dips, lifts, lets it drip, looks at it.
        return p.works(3, .5, "handR@ 2.6 6 -6 0 -40 0 | handL@ -2.6 6 -6 0 -40 0 | head -14 0 0", 1, "handR@ 2.6 1.4 -6.4 0 -40 0 | handL@ -2.6 1.4 -6.4 0 -40 0 | chest -6 0 0", 1.6, "handR@ 2.6 8.6 -6 0 -40 0 | handL@ -2.6 8.6 -6 0 -40 0 | chest 0 0 0 | head 0 0 0", 2.4, "head -2 0 10 | handR@ 2.6 8.8 -5.6 0 -40 0");
    }

    /** Bodkin. One eye, no beer, and a great deal of waistcoat. */
    private static Role innkeep() {
        Person p = new Person("innkeep", Person.FAIR);
        p.poise = .4f;
        Coat shirt = LINEN, waist = cloth(ramp(0x8A3A30)), hose = cloth(ramp(0x5E5040));
        p.hunch = -3;
        p.sway = 1.2f;
        p.shape(10.5, 12, 11, 9, 4, .2).legs(4, hose, DARK, 4).top(shirt, hose).sleeves(shirt, true);
        // The belly gets there first.
        p.chestBone.over(-6, 0, -4.5, 12, 9, 9, .3, waist.on(NORTH, 5, 0, "1b", "1.", "1b", "1.", "1b", "1.", "1b").ink("b", 0xD8B25A)).box(-5, .4, -6, 10, 6, 2, waist.on(NORTH, 4, 0, "1b", "1.", "1b", "1.", "1b").ink("b", 0xD8B25A));
        p.apron(LINEN.shade(1).patches(6, true, Coat.flat(ramp(0xB08A56))), 11, 8, 0);
        p.chestBone.over(-3, 9.6, -3, 6, 2, 6, .3, shirt.shade(1)).box(3.4, 5, -5.2, 1, 5, 4, 0, 0, -8, shirt.shade(1));
        p.face(0x5A4630, 0x7C6650, 2, 2, 2);
        // The patch, and its string.
        p.headBone.box(.6, 3.6, -5, 3, 3, 1, DARK).over(-4, 5, -4.5, 8, 1, 8, .12, 0, 0, -8, DARK);
        p.headBone.over(-4, 2, -1, 8, 4, 5, .35, MOUSE).box(-4.4, 2, -4, 1, 4, 3, MOUSE).box(3.4, 2, -4, 1, 4, 3, MOUSE);
        p.headBone.box(-3, 1.8, -5.9, 3, 1, 1, 0, 0, 14, MOUSE.shade(1)).box(0, 1.8, -5.9, 3, 1, 1, 0, 0, -14, MOUSE.shade(1));
        Model.Bone mug = p.model.get("handL").bone("mug", 0, 0, 0);
        mug.box(-1.5, -1.5, -4, 3, 4, 3, wood(ramp(0x8A6238)).band(1, 1, STEEL)).box(-1, 2.5, -3.5, 2, 1, 2, Coat.flat(ramp(0x2A1C14)));
        Model.Bone rag = p.model.get("handR").bone("rag", 0, 0, 0);
        rag.box(-1.5, -4, -2, 3, 4, 2, LINEN.torn(2));
        p.stand(p.at(3.4, 4.4, -8.6, 50, 0, 0, 0), p.at(-2.6, 4.4, -8.6, -30, 0, 0, 0), -1);
        p.size = new Size(.95, 1.9, 1.6);
        return p.works(2.2, .3, "handR@ .4 6.8 -10 70 -40 0 | head -14 -6 0", .6, "handR@ -.8 6 -10.6 80 -60 0", .9, "handR@ .4 6.8 -10 70 -40 0", 1.2, "handR@ -.8 6 -10.6 80 -60 0", 1.7, "handL@ -3 9.6 -8 -20 10 0 | handR@ 4 4.4 -8.6 50 0 0 | head 6 -6 -8");
    }

    /** Minds the horses, and is minded by them. */
    private static Role groom() {
        Person p = new Person("groom", Person.FAIR);
        p.poise = 1;
        Coat green = cloth(ramp(0x66763E)), hose = cloth(ramp(0x7A5E40));
        p.shape(11.5, 7, 9, 4, 3, .2).legs(3, hose, LEATHER, 5).top(LINEN, hose).sleeves(LINEN, true).belt(LEATHER, 0xBC8C3A);
        p.chestBone.over(-3.5, 0, -2, 7, 9, 4, .35, green.on(NORTH, 2, 0, "0_0", "0_0", "0_0", "0_0", "0_0", "0.0", "0.0"));
        p.face(0x4A6A3A, 0xC9A25A, 1, 1, 2).hair(STRAW, 5, "........", "3._..33.", "3______3").tresses(STRAW, 3, 5);
        p.headBone.box(-3, 6, -5.4, 1, 1, 3, 0, 30, 20, STRAW.shade(1)).box(2, 8, -2, 1, 2, 1, 0, 0, 40, STRAW.shade(1));
        Model.Bone brush = p.model.get("handR").bone("brush", 0, 0, 0);
        brush.box(-1.5, -2.6, -3, 3, 1, 5, wood(ramp(0x8A6238))).box(-1.5, -3.6, -3, 3, 1, 5, DARK);
        p.stand(p.hang(1), p.onHip(-1), 0);
        return p.works(1.8, .3, "handR@ 3 9 -8 0 0 0 | head 0 -10 0 | chest -3 10 0", .7, "handR@ 5 4 -8 0 -10 0 | chest -6 4 0", 1, "handR@ 2 9 -8 0 0 0 | chest -3 10 0", 1.4, "handR@ 4 4 -8.4 0 -10 0 | chest -6 4 0");
    }

    /** Corporal Tibb, who has guarded this gate since it was Tuesday. */
    private static Role guard(String who, int n) {
        Person p = new Person(who, n == 2 ? Person.PALE : n == 3 ? Person.DARK_SKIN : n == 4 ? Person.FAIR : Person.TAN);
        p.poise = n == 2 ? .9f : n == 3 ? -.9f : n == 4 ? .5f : -.35f;
        Coat wool = cloth(ramp(0x2C437E, .95)), mail = Coat.mail(ramp(0x7E848C)), hose = cloth(ramp(0x4E4A44));
        p.restless = n == 2 ? 1.5f : .5f;
        p.shape(12.5, 8, 10, 5, 4, .1).legs(4, hose, DARK, 5).top(mail, hose).sleeves(mail, false);
        // The castle's colours: a candle, on blue.
        p.chestBone.over(-3.5, 0, -2.5, 7, 10, 5, .55, wool.on(NORTH, 2, 1, ".f.", "fgf", ".g.", "www", "www", "www", "www").ink("fgw", 0xE8902E, 0xFFE39A, 0xF0DDA8));
        p.gown(wool.bottom(1, BRASS), 7).belt(LEATHER, 0xBC8C3A);
        p.both("arm", b -> b.over(-2, 0, -2, 4, 2, 4, .6, STEEL).over(-2, -2, -2, 4, 2, 4, .35, STEEL.shade(-1)));
        if (n == 2) p.face(0x4A6A7A, 0xB08A48, 1, 1, 2).set(1, 0, 8).freckles();
        else if (n == 3) p.face(0x2A1A12, 0x2C2523, 2, 3, 2).set(0, 0, -6).beard(BLACK, 6, 2, true);
        else if (n == 4) p.face(0x5E7A80, 0xC8C2B4, Person.STERN, 2, 3).set(-1, -1, -5).beard(WHITE, 4, 4, false);
        else if (n == 5) p.face(0x46667E, 0x98948C, 2, 2, 3).set(-1, -1, 6);
        else p.face(0x3E3020, 0x6B4028, 2, 2, 2).headBone.box(-3, 1.8, -5.9, 6, 1, 1, CHESTNUT);
        if (n != 2) p.headBone.over(-4, 1, -2, 8, 5, 6, .4, mail);
        else p.headBone.over(-4, 2, -1, 8, 4, 5, .35, STRAW);
        // The boy's hat has come down to his brows, the broad one has a plain cap with a ridge, the old one only his mail and a strip of blue.
        double low = n == 2 ? -.6 : 0;
        if (n == 3) p.headBone.over(-4, 5.6, -4.5, 8, 4, 8, .5, STEEL).box(-.5, 9.6, -4.4, 1, 1, 8, STEEL.shade(1)).box(-1, 3.4, -5.4, 2, 3, 1, STEEL.shade(1));
        else if (n == 4) p.headBone.over(-4, 5.4, -4.5, 8, 3, 8, .5, mail).over(-4, 5.4, -4.5, 8, 1, 8, .65, wool);
        else if (n == 5) p.headBone.over(-4, 5.6, -4.5, 8, 3, 8, .45, mail); // He has lost his hat, and thirty-eight others.
        else p.headBone.over(-4, 6 + low, -4.5, 8, 3, 8, .5, STEEL).over(-5.5, 6 + low, -6, 11, 1, 11, .2, STEEL.shade(1)).over(-2.5, 9 + low, -3, 5, 1, 5, .3, STEEL.shade(1));
        Model.Bone s = p.model.get("handR").bone("spear", 0, 0, 0);
        s.box(-.5, -.5, -21, 1, 1, 34, Coat.shaft(ramp(0x7A5A3E))).cut(-.5, -1.5, -28, 1, STEEL, "  .....", "55555555", "  ....."). box(-1, -1, -22, 2, 2, 2, BRASS).over(-.5, -4, -20, 1, 4, 4, 0, wool.torn(1));
        p.model.mark("tip", s, 0, 0, -28);
        p.stand(p.at(7.4, 3.4, -4, 0, 89, 0, 0), n == 3 ? p.inBelt(-1) : n == 4 ? p.behindBack(-1) : p.hang(-1), 1);
        return p.works(4, .7, "head 0 40 0 | chest 0 8 0", 1.6, "head 0 40 0", 2.2, "head 0 -38 0 | chest 0 -8 0", 3, "head -14 -10 6 | chest -4 0 0", 3.4, "head 6 0 0 | chest 3 0 0");
    }

    /** Dame Orla. She has put her sword down, and it was heavier than it looked. */
    private static Role orla() {
        Person p = new Person("townswoman 3", 0xBE8A68);
        Coat blue = cloth(ramp(0x5E6E84)), mail = Coat.mail(ramp(0x7E848C));
        p.restless = .4f;
        p.shape(12.5, 8, 10, 4, 3, 1.8).legs(3, blue, LEATHER, 5).top(blue, blue).sleeves(blue, false).gown(blue.bottom(1, LINEN), 11);
        p.chestBone.over(-4, 6, -2, 8, 4, 4, .5, mail.torn(1)).over(-4.5, 1, -2.5, 9, 9, 5, .45, fur(ramp(0x7A6A54)).on(NORTH, 2, 0, "_____", "_____", "_____", "_____", "_____", "_____", "_____", "_____", "_____").torn(2));
        p.model.get("armR").over(-1.5, -.5, -1.5, 3, 3, 3, .7, STEEL.patches(6, true, Coat.flat(ramp(0x83492C))));
        p.face(0x8AA0A8, 0x8A8680, Person.KEEN, 1, 3).hair(WHITE, 5, "33333333", "3______3", "3______3").headBone.box(3, 1, -4.72, 1, 5, 1, Coat.flat(ramp(0xB87A66)));
        Model.Bone plait = p.headBone.bone("tress", 0, 4, 4).joined();
        for (int i = 0; i < 4; i++) plait.over(-1, -2 - i * 3, -.5, 2, 3, 2, i % 2 == 0 ? .2 : -.05, WHITE.shade(-i % 2));
        // Her stick was a lance.
        Model.Bone s = p.model.get("handR").bone("stick", 0, 0, 0);
        s.box(-.5, -.5, -4, 1, 1, 18, Coat.shaft(ramp(0xA8A090))).box(-1, -1, -5, 2, 2, 2, BRASS).box(-.5, -.5, 4, 1, 1, 2, cloth(ramp(0xA8302E)));
        p.stand(p.at(5.4, 2.4, -5, 0, 84, 0, 0), p.behindBack(-1), 1);
        return p.works(3.6, 1, "head 8 -20 0 | chest 3 0 0", 2, "head 10 14 4", 2.8, "head -14 0 0 | chest -4 0 0");
    }

    // ---- out in the country

    /** Fennel Ash: a veil against bees, of which there are none, and a smoker, in case. */
    private static Role beekeeper() {
        Person p = new Person("beekeeper", Person.BROWN);
        p.poise = -.7f;
        Coat smock = cloth(ramp(0xD6C08A, .8)), straw = Coat.shaft(ramp(0xC49A4A));
        p.shape(12, 8, 10, 5, 3, .4).legs(3, LINEN, LEATHER, 4).top(smock.on(NORTH, 3, 0, ".1.", "1.1", ".1.", "1.1", ".1."), smock).sleeves(smock, false).gown(smock.bottom(1, cloth(ramp(0xA8782E))), 9).belt(LEATHER, 0xBC8C3A);
        p.both("hand", b -> b.over(-1.5, -1.5, -1.5, 3, 4, 3, .3, LEATHER.shade(1)));
        p.face(0x3E5A2E, 0x35302F, 1, 1, 2).hair(BLACK, 6, "33333333", "3__33__3", "3______3", "2______2");
        p.headBone.box(3.6, 0, -3, 2, 6, 3, BLACK).box(-5.6, 0, -3, 2, 6, 3, BLACK);
        p.headBone.over(-7.5, 7.4, -8, 15, 1, 15, .1, straw).over(-4, 8.4, -4.5, 8, 3, 8, .3, straw.shade(1).bottom(1, cloth(ramp(0x66763E)))).over(-3, 11.6, -3.5, 6, 1, 6, .1, straw.shade(1));
        // The veil is thrown back over the hat to talk, and hangs behind.
        Coat veil = cloth(ramp(0x9AA08C)).side(Coat.ALL, (f, x, y, z, u, v, w, h) -> u % 2 == 0 && v % 2 == 0 ? 0 : ramp(0xC8C2A6)[v % 4 == 1 ? 4 : 3]);
        Model.Bone v = p.headBone.bone("tress", 0, 7.4, 7).joined();
        v.over(-7, -9, -.5, 14, 9, 1, 0, veil).over(-7.4, -7, -6, 1, 7, 7, 0, veil).over(6.4, -7, -6, 1, 7, 7, 0, veil);
        Model.Bone can = p.model.get("handR").bone("smoker", 0, 0, 0);
        can.box(-1.5, -4, -5, 3, 5, 3, STEEL.shade(-1)).box(-1, 1, -4.5, 2, 1, 2, STEEL).box(-.5, 1.4, -6.4, 1, 1, 3, 30, 0, 0, STEEL).box(-1.5, -4, -2, 3, 4, 1, LEATHER);
        p.model.mark("smoke", can, 0, 2, -6.6);
        p.stand(p.at(5.4, -.4, -3, 0, -10, 0, 0), p.hang(-1), 1);
        return p.works(3, .5, "chest -16 0 0 | hip+ 0 -2 0 | handR@ 3 3 -8 0 0 0 | head -4 0 0", 1, "handR@ 1 4 -8 20 0 0", 1.5, "handR@ 4 4 -8 -10 0 0", 2.1, "handR@ 5.4 1 -4 0 0 0 | chest -20 0 0 | head 6 20 14 | handL@ -5 8 -4 -30 80 0");
    }

    /** Osk, in the longest coat in the south. */
    private static Role ferryman() {
        Person p = new Person("ferryman", Person.TAN);
        Coat oil = cloth(ramp(0x3E4E54)), wet = oil.bottom(4, oil.shade(-1));
        p.restless = .3f;
        p.shape(14.5, 7, 12, 5, 3, 1.2).legs(3, DARK, DARK, 6).top(oil.on(NORTH, 3, 0, "0", "b", "0", "0", "b", "0", "0", "b").ink("b", 0xB8A070), oil).sleeves(oil, false).gown(wet.torn(1), 13).belt(Coat.mail(ramp(0x9A8A62)), 0x9A8A62);
        // Two capes and a collar turned up.
        p.chestBone.over(-5, 7, -3, 10, 4, 6, .6, oil.torn(1)).over(-4.5, 9.4, -3, 9, 3, 6, .5, oil.shade(1).on(NORTH, 2, 0, "_____", "_____", ".___."));
        p.face(0x5E7A80, 0x98948C, Person.WEATHERED, 2, 3).beard(GREY, 7, 4, true);
        p.headBone.over(-4, 6, -4.5, 8, 3, 8, .5, oil).over(-6, 6, -7, 12, 1, 13, .1, oil.shade(1)).over(-4, 1, 1, 8, 5, 3, .4, GREY);
        p.headBone.box(-6, 5, 4, 12, 1, 4, 24, 0, 0, oil);
        Model.Bone s = p.model.get("handR").bone("pole", 0, 0, 0);
        s.box(-1, -1, -30, 2, 2, 46, Coat.shaft(ramp(0x7A6448)).patches(12, false, DARK)).box(-1.5, -1.5, -31, 3, 3, 2, STEEL.shade(-1)).box(-.5, 0, -34, 1, 1, 3, STEEL.shade(-1));
        // A lamp on a hook, for the people who are not there.
        Model.Bone lamp = p.hipBone.bone("lamp", -4.6, 1, -2);
        lamp.box(-1.5, -5, -1.5, 3, 1, 3, BRASS).box(-1, -4, -1, 2, 3, 2, Coat.glow(0xFFB84A, 170)).box(-1.5, -1, -1.5, 3, 1, 3, BRASS).box(-.5, 0, -.5, 1, 1, 1, BRASS);
        p.model.mark("light", lamp, 0, -2.5, 0);
        p.stand(p.at(6.4, 7, -4.6, 0, 88, 0, 0), p.hang(-1), 1);
        p.twoHands("poleR", 0, 0, 5, 0);
        p.dangle("lamp", 0, -5, 0, 30, 3, 300, 30);
        p.size = new Size(.75, 2.2, 1.85);
        return p.works(3.4, .8, "chest 6 -10 0 | hip+ 0 0 1 | handR@ 4 12 -6 0 80 0 | #grip 1", 1.6, "chest -18 6 0 | hip+ 0 -2 -1 | handR@ 4 6 -7 0 64 0 | head 10 0 0 | #grip 1", 2.4, "chest -10 0 0 | hip+ 0 -1 1 | handR@ 4 8 -6 0 70 0 | #grip 1");
    }

    /** Mother Lull: a veil, a spade, and all the time in the world. */
    private static Role sexton() {
        Person p = new Person("sexton", Person.DARK_SKIN);
        Coat black = cloth(ramp(0x3C3A44)), white = cloth(ramp(0xCFC8B8, .8));
        p.restless = .35f;
        p.shape(12.5, 8, 10, 5, 3, 1.4).legs(3, black, DARK, 4).top(black, black).sleeves(black, false).gown(black.bottom(3, cloth(ramp(0x4E4A3A))), 11).belt(Coat.mail(ramp(0x9A8A62)), 0xBC8C3A);
        p.chestBone.over(-4.5, 6, -2.5, 9, 4, 5, .5, white.torn(1)).box(-1, 3, -3.6, 2, 3, 1, BRASS).box(-2, 4, -3.6, 4, 1, 1, BRASS);
        p.face(0x2A1A12, 0x98948C, Person.WORN, 2, 2);
        p.headBone.over(-4, 6.4, -4.5, 8, 2, 8, .35, white).over(-4, 0, -2, 8, 6, 6, .35, white);
        Model.Bone v = p.headBone.bone("tress", 0, 8.4, 0).joined();
        v.over(-4.5, -1, -4.5, 9, 1, 9, .3, black).over(-4.5, -13, 3.6, 9, 13, 1, .3, black.torn(1)).over(-5.4, -9, -2, 1, 9, 6, .1, black.torn(1)).over(4.4, -9, -2, 1, 9, 6, .1, black.torn(1));
        Model.Bone s = p.model.get("handR").bone("spade", 0, 0, 0);
        s.box(-.5, -.5, -3, 1, 1, 19, Coat.shaft(ramp(0x7A5A3E))).box(-2.5, -.5, -4, 5, 1, 1, wood(ramp(0x7A5A3E))).box(-2.5, -.5, 14, 5, 1, 7, STEEL.shade(-1).patches(5, false, cloth(ramp(0x4E4A3A))));
        // A lit candle in a jar at her belt.
        p.hipBone.box(-5.4, -2, -3, 2, 3, 2, Coat.glow(0xFFB84A, 120)).box(-5.4, 1, -3, 2, 1, 2, BRASS);
        p.model.mark("light", p.hipBone, -4.4, 0, -2);
        p.stand(p.at(5.4, 5.6, -5.4, 0, 88, 0, 0), p.hang(-1), 1);
        p.twoHands("spadeR", 0, 0, 8, 0);
        return p.works(2.8, .5, "chest -20 -10 0 | hip+ 0 -2 -1 | handR@ 4 8 -6 -6 50 0 | #grip 1", .9, "chest -24 -8 0 | hip+ 0 -3 -2 | handR@ 4 6 -7 -6 40 0 | #grip 1", 1.4, "chest 4 -10 0 | hip+ 0 0 1 | handR@ 4 9 -4 0 -20 0 | #grip 1", 1.8, "chest 4 26 0 | handR@ 1 10 -6 50 -30 0 | #grip 1", 2.2, "chest -4 0 0 | handR@ 5 7 -5 0 60 0 | #grip .6");
    }

    /** The lady on the bank. Good cloth, eleven years old, and his coat over it; a mallet, for the fence. Her mouth is as full of nails as it will go. */
    private static Role annis() {
        Person p = new Person("annis", Person.PALE);
        Coat gown = cloth(ramp(0x4F6A68)), coat = cloth(ramp(0x3A4454)), shawl = cloth(ramp(0xB79A6A));
        Coat grey = cloth(ramp(0x8C8078)).shade(1);
        p.restless = .4f;
        p.shape(12, 8, 10, 5, 3, .6).legs(3, gown, DARK, 4).top(gown, gown).sleeves(coat, false).gown(gown.bottom(2, cloth(ramp(0x6A5F46))), 11).belt(LEATHER, 0x8E959E);
        // A man's: too wide, and the cuffs turned back.
        p.chestBone.over(-5, 1, -2.5, 3, 10, 5, .6, coat).over(2, 1, -2.5, 3, 10, 5, .6, coat).over(-5, 1, 1.5, 10, 10, 1, .5, coat).over(-4, 8, -2.5, 8, 3, 5, .8, shawl.torn(1));
        p.both("fore", b -> b.over(-2, -6, -2, 4, 2, 4, .6, coat.shade(1)));
        p.face(0x4A5A5E, 0x6E645E, 2, 1, 2);
        p.hair(grey, 4, "3......3", "3______3", "2______2").headBone.box(-2.5, 4, 3.6, 5, 4, 3, grey).box(-3, 6.5, 5.6, 6, 1, 1, wood(ramp(0x7A5A3E)));
        p.headBone.box(.4, -.1, -5.2, 2, 1, 1, STEEL);
        Model.Bone s = p.model.get("handR").bone("mallet", 0, 0, 0);
        s.box(-.5, -.5, -9, 1, 1, 12, wood(ramp(0x8A6A44))).box(-2, -3.5, -12, 4, 7, 4, wood(ramp(0x6E4A30)));
        p.stand(p.hang(1), p.hang(-1), -1);
        // Two for the post, and one look along it. It leans.
        return p.works(4.4, .5, "chest 4 20 0 | handR@ 7 13 -3 30 60 0 | head -10 -14 0", .8, "chest -12 -8 0 | handR@ 4 8 -9 0 0 0 | head -14 0 0", 1.3, "chest 4 20 0 | handR@ 7 13 -3 30 60 0 | head -10 -14 0", 1.6, "chest -12 -8 0 | handR@ 4 8 -9 0 0 0 | head -14 0 0", 2.5, "chest 2 0 0 | handR@ 7 4 -3 0 20 0 | head -4 0 14", 3.7, "chest 2 4 0 | handR@ 7 4 -3 0 20 0 | head -2 0 -12");
    }

    /** Garrick. He was the one who shut the forges, and he has stayed up here with them. Frost in his beard since. */
    private static Role miner() {
        Person p = new Person("miner", 0xC08A78);
        Coat pelt = fur(ramp(0x6E5644)), quilt = leather(ramp(0x7A5E44));
        p.shape(11.5, 10, 11, 6, 4, 1.4).legs(4, quilt.shade(-1), DARK, 5).top(quilt, quilt).sleeves(quilt, false).belt(DARK, 0x8E959E);
        p.chestBone.over(-5, 5, -3, 10, 6, 6, .7, pelt.torn(2)).over(-5, 0, -3, 10, 5, 6, .35, quilt.on(NORTH, 4, 0, "00", "b.", "00", "b.").ink("b", 0xBC8C3A));
        p.both("fore", b -> b.over(-2, -6, -2, 4, 3, 4, .5, pelt));
        p.both("hand", b -> b.over(-2, -2, -2, 4, 4, 4, .3, DARK.shade(1)));
        p.face(0x6E8E9E, 0xD6D2C6, 2, 2, 2).beard(fur(ramp(0xA06844)).bottom(2, HollowArmour.RIME), 8, 6, false);
        // The frost stops at the chin: on his cheeks it would be all one sees of him.
        for (int i = -1; i <= 1; i += 2) p.headBone.box(i > 0 ? 2.4 : -4.4, .4, -4.9, 2, 2, 4, fur(ramp(0xA06844)).shade(-1));
        p.headBone.box(-1.02, 2.4, -6.3, 2, 1, 1, Coat.flat(ramp(0xB04A44)));
        p.headBone.over(-4, 5.6, -4.5, 8, 4, 8, .6, pelt.shade(-1)).over(-4, 5.6, -4.5, 8, 2, 8, 1, pelt.shade(1)).box(3.8, .6, -2, 2, 6, 4, pelt).box(-5.8, .6, -2, 2, 6, 4, pelt).box(-2, 10, -2, 4, 1, 4, HollowArmour.RIME);
        // A pick, over one shoulder; it is as much a part of him as the shoulder.
        Model.Bone s = p.model.get("handR").bone("pick", 0, 0, 0);
        s.box(-.5, -.5, -14, 1, 1, 18, Coat.shaft(ramp(0x7A5A3E))).cut(-1, -8, -16, 2, STEEL, " .. ", "..  ", "... ", "... ", " ...", " ...", " ...", " ...", " ...", " ...", "... ", "... ", "..  ", " .. ");
        p.stand(p.at(5, 5, -6, 0, 128, 0, 0), p.hang(-1), 1);
        p.size = new Size(.85, 1.95, 1.6);
        p.twoHands("pickR", 0, 0, 3, 0);
        return p.works(1.9, .6, "chest 12 -8 0 | handR@ 4 15 -2 0 126 0 | #grip 1", .86, "chest -16 4 0 | hip+ 0 -2 -1 | handR@ 2 4 -9 0 -6 0 | #grip 1", .98, "chest -12 4 0 | handR@ 2 6 -9 0 10 0", 1.4, "chest -2 0 0 | hip+ 0 0 0 | handR@ 4 6 -7 0 60 0 | #grip .4");
    }

    /** Old Aldous, who kept the giants' lamps. Three coats, a hook to pull a lid down with, and eyebrows that have been on fire. */
    private static Role lampman() {
        Person p = new Person("lampman", Person.PALE);
        Coat coat = cloth(ramp(0x6A4A3A)), lower = coat.bottom(4, coat.shade(-1)), soot = leather(ramp(0x3A3236)), red = cloth(ramp(0xA8442E));
        p.restless = .2f;
        p.hunch = 9;
        p.shape(12.5, 8, 11, 5, 3, 1.3).legs(3, DARK, soot, 5).top(coat, coat).sleeves(coat, false).gown(lower.torn(1), 11).belt(soot, 0xBC8C3A);
        p.chestBone.over(-4.5, 0, -2.5, 9, 11, 5, .5, coat.on(NORTH, 4, 1, "b", "", "", "b", "", "", "b").ink("b", 0xBC8C3A));
        // A muffler that somebody knitted for a taller man.
        p.chestBone.over(-3.5, 9.2, -2.8, 7, 3, 5, .8, red.band(3, 1, cloth(ramp(0xD8B25A)))).box(-3, 1, -4.1, 2, 9, 1, red.torn(1));
        p.both("fore", b -> b.over(-1.5, -6, -1.5, 3, 3, 3, .6, fur(ramp(0x8A7A68))));
        p.both("hand", b -> b.over(-1.5, -2, -1.5, 3, 3, 3, .3, soot.shade(1)));
        p.face(0x6E8E9E, 0xD6D2C6, 3, 2, 3).beard(WHITE, 7, 5, true);
        p.headBone.over(-4, 0, 1, 8, 5, 3, .3, WHITE).over(-4, 5.6, -4.5, 8, 4, 8, .5, soot).over(-4.4, 5.4, -6.6, 9, 1, 3, .1, soot.shade(1)).box(-1, 9.6, -1, 2, 1, 2, BRASS);
        Model.Bone s = p.hipBone.bone("hook", 4.8, 2, 2).turned(18, 0, -6);
        s.box(-.5, -15, -.5, 1, 22, 1, Coat.shaft(ramp(0x7A5A3E))).box(-.5, 7, -.5, 1, 3, 1, STEEL).box(-.5, 9, -2.5, 1, 1, 2, STEEL);
        // What falls on whoever sits still.
        Coat rime = HollowArmour.RIME;
        p.headBone.bone("snow0", 0, 9.4, -.5).joined().box(-4.4, -.6, -4.4, 9, 2, 9, rime).box(-3, 1.2, -3, 6, 1, 6, rime).box(-4.2, -3.4, -6.4, 8, 1, 3, rime);
        p.chestBone.bone("snow1", 0, 10.4, 0).joined().box(-6.4, -1, -3, 4, 2, 6, rime).box(2.4, -1, -3, 4, 2, 6, rime).box(-3, -8, -4.6, 6, 7, 1, rime.torn(2));
        p.hipBone.bone("snow2", 0, 1, -5).joined().box(-4, -.6, -5, 8, 2, 8, rime);
        p.stand(p.hang(1), p.hang(-1), 1);
        return p.works(3.2, .6, "chest 4 0 0 | head 8 0 0 | handR@ 3 8 -7 20 40 0 | handL@ -2 8 -7 -20 40 0", 1.6, "handR@ 2 9 -7 30 50 0 | handL@ -3 9 -7 -30 50 0", 2.4, "chest 0 0 0 | head 0 0 0");
    }

    /** Mab, who reads the cards, and they read her back. */
    private static Role mab() {
        Person p = new Person("penn", Person.FAIR);
        Coat shawl = cloth(ramp(0x7A3A5E)).side(Coat.ROUND, (f, x, y, z, u, v, w, h) -> ramp(v % 3 == 2 ? 0xC48A3A : (u + v / 3) % 4 == 0 ? 0x3E7A74 : 0x7A3A5E)[3 + (u % 2)]), skirt = cloth(ramp(0x3E6A66));
        p.restless = .5f;
        p.hunch = 14;
        p.shape(9.5, 8, 9, 5, 3, 2.4).legs(3, skirt, LEATHER, 2).top(LINEN, skirt).sleeves(LINEN, false).gown(skirt.bottom(1, cloth(ramp(0xC48A3A))).torn(1), 8);
        p.chestBone.over(-5, 3, -3, 10, 7, 6, .5, shawl.torn(2)).over(-2, 1, -4, 4, 3, 1, 0, shawl.torn(1));
        p.face(0x3E5A4A, 0xB8B0A6, 3, 2, 3);
        p.headBone.box(-.9, 2.4, -6.6, 1, 1, 1, p.skin.shade(1));
        p.headBone.over(-4, 5, -4.5, 8, 4, 8, .5, cloth(ramp(0xB8742E)).on(NORTH, 1, 2, "1.1.1.")).over(-4, 1, -1, 8, 5, 5, .45, cloth(ramp(0xB8742E)).shade(-1)).box(-1, .2, 3.6, 3, 3, 2, 0, 0, 20, cloth(ramp(0xB8742E)));
        p.headBone.box(-4.4, 4, -4.8, 2, 3, 1, WHITE).box(2.4, 4, -4.8, 2, 3, 1, WHITE).box(4.2, .4, -1, 1, 2, 1, BRASS).box(-5.2, .4, -1, 1, 2, 1, BRASS);
        Model.Bone c = p.model.get("handL").bone("cards", 0, 0, 0);
        for (int i = 0; i < 4; i++) c.box(-1.5, -.5, -4, 3, 1, 4, 0, i * 18 - 27, i * 2, LINEN.shade(1).on(Paint.UP, 0, 0, "...", ".r.", ".r.", "...").ink("r", i % 2 == 0 ? 0xA8302E : 0x3C3A44));
        p.stand(p.at(1.8, 4, -5.6, 40, 0, 0, 0), p.at(-1.8, 4.4, -6, -10, 40, 0, 0), -1);
        p.size = new Size(.75, 1.65, 1.35);
        return p.works(3, .5, "handR@ -.6 6 -7.4 30 20 0 | head -12 6 0", 1, "handR@ 5 3 -8 -10 -20 0 | head -16 -12 0", 1.5, "handR@ -.6 6 -7.4 30 20 0 | head -12 6 0", 2, "handR@ 3 3 -8.6 0 -20 0 | head -16 -6 0", 2.5, "head 8 0 12");
    }

    /** Hob Lantry, who has kept the light all this time, in case the dark came back for it. */
    private static Role keeper() {
        Person p = new Person("keeper", Person.PALE);
        Coat oil = leather(ramp(0xB88A34, .9)), navy = Coat.mail(ramp(0x44546C));
        p.restless = .4f;
        p.hunch = 10;
        p.shape(11.5, 8, 10, 5, 3, 2.4).legs(3, cloth(ramp(0x4E4A44)), DARK, 6).top(navy, navy).sleeves(oil, false).gown(oil.bottom(2, oil.shade(-1)), 9);
        p.chestBone.over(-4, 0, -2.5, 8, 10, 5, .5, oil.on(NORTH, 3, 0, "0_0", "0_0", "0_0", "0_0", "0_0", "0b0", "0.0", "0b0", "0.0", "0b0").ink("b", 0xD8C8A0)).over(-4.5, 8.4, -3, 9, 2, 6, .4, oil.shade(1).open());
        p.face(0x5E92A8, 0xE8E4D8, Person.WEATHERED, 2, 3).beard(WHITE, 8, 6, true);
        // A sou'wester, long behind.
        p.headBone.over(-4, 5.8, -4.5, 8, 3, 8, .5, oil).over(-5, 5.8, -6, 10, 1, 10, .15, oil.shade(1)).box(-5, 3.6, 3.4, 10, 1, 6, 28, 0, 0, oil).over(-3, 9, -3.5, 6, 1, 6, .2, oil.shade(1));
        Model.Bone l = p.model.get("handL").bone("lantern", 0, -1, 0);
        l.box(-.5, -2, -.5, 1, 2, 1, STEEL).box(-2, -3, -2, 4, 1, 4, BRASS).box(-1.5, -7, -1.5, 3, 4, 3, Coat.glow(0xFFC46A, 190)).box(-2, -8, -2, 4, 1, 4, BRASS);
        for (int i = 0; i < 4; i++) l.box(i % 2 == 0 ? -2 : 1, -7, i < 2 ? -2 : 1, 1, 4, 1, BRASS);
        p.model.mark("light", l, 0, -5, 0);
        p.stand(p.hang(1), p.at(-6.4, 3.4, -6, 0, 0, 0, 0), -1);
        p.dangle("lanternL", 0, -6, 0, 24, 2.6, 320, 50);
        return p.works(3.4, .8, "handL@ -5 11 -7 0 0 0 | head 10 10 0 | chest 5 8 0", 1.6, "handL@ -4 12 -7 0 0 0 | head 12 16 0 | handR@ 3 11 -6.4 50 30 0", 2.4, "handL@ -4 11 -7 0 0 0 | head 8 -14 0");
    }

    // ---- the polite dead

    /** Their colours have gone wherever the rest of them was going. */
    private static int thin(int c) {
        int light = ((c >> 16 & 255) * 3 + (c >> 8 & 255) * 5 + (c & 255) * 2) / 10, a = c >>> 24;
        // What little is left of the colour they had.
        int r = (int) (light * .52 + (c >> 16 & 255) * .16 + 14), g = (int) (light * .82 + (c >> 8 & 255) * .12 + 28), b = (int) (light * .88 + (c & 255) * .2 + 34);
        return (a < 255 ? Math.max(a, 170) : 104) << 24 | Math.min(255, r) << 16 | Math.min(255, g) << 8 | Math.min(255, b);
    }

    /** No feet to speak of: whatever they wear is drawn out thin below the knee. */
    private static void drift(Person p, Coat cloth) {
        Coat faded = cloth.side(Coat.ALL, (f, x, y, z, u, v, w, h) -> v > h - 7 && Coat.pick(u, z + x, v / 2, 7) < v - h + 7 ? 0 : cloth.at(f, x, y, z, u, v, w, h));
        p.gown(faded, (int) p.hipBone.y - 1);
    }

    private static Role osric() {
        Person p = new Ghost("ghost.knight", Person.FAIR);
        Coat plate = STEEL, sur = cloth(ramp(0x7A4A44));
        p.shape(13, 9, 11, 6, 4, .4).top(plate, sur).sleeves(plate, false);
        p.model.wash = People::thin;
        drift(p, sur.ink("w", 0xE8E0C8).on(NORTH, 2, 1, "w.w.w", "wwwww", ".www.", ".www.", ".w.w."));
        p.chestBone.over(-4.5, 4, -3, 9, 6, 6, .5, plate.shade(1)).over(-4.5, 0, -3, 9, 5, 6, .25, sur);
        p.both("arm", b -> b.over(-2.5, -.5, -2.5, 5, 3, 5, .5, 0, 0, -10, plate.shade(1)).over(-2, -2, -2, 4, 2, 4, .5, plate));
        p.both("fore", b -> b.over(-2, -5, -2, 4, 4, 4, .4, plate.band(1, 1, plate.shade(-2))));
        p.face(0x3A5A6A, 0x8A7A6A, 2, 2, 3).hair(MOUSE, 5, "33333333", "3______3");
        p.headBone.box(-3, 1.8, -5.9, 6, 1, 1, MOUSE).box(-3.6, .8, -5.7, 1, 2, 1, MOUSE).box(2.6, .8, -5.7, 1, 2, 1, MOUSE);
        // His hat, which is a helmet, and is on straight.
        p.headBone.over(-4, 6, -4.5, 8, 3, 8, .5, plate).over(-6, 6, -6.4, 12, 1, 12, .1, plate.shade(1)).box(-.5, 9.4, -4, 1, 2, 9, plate.shade(1)).box(-1, 10, 3, 2, 5, 3, -30, 0, 0, sur.torn(1));
        p.stand(p.hang(1), p.at(-2.4, 2.4, -5.4, -50, 0, 0, 0), 0);
        return p.works(3.4, .6, "handR@ 5.4 13.6 -3 30 60 0 | chest 2 0 0", 1.2, "handR@ 3.4 11.6 -5 40 40 0 | head -12 0 0 | chest -8 0 0", 2, "handR@ 3.4 12 -5 40 40 0 | head 4 0 0 | chest 2 0 0");
    }

    private static Role hester() {
        Person p = new Ghost("hester", Person.TAN);
        Coat sur = cloth(ramp(0x3E5A8E));
        p.shape(13.5, 8, 11, 5, 4, .1).top(STEEL, sur).sleeves(STEEL, false);
        p.model.wash = People::thin;
        drift(p, sur.bottom(1, BRASS));
        Court.hester(p);
        return p.works(4, .8, "head 0 20 0", 1.6, "head 0 22 0", 2.4, "head 0 -20 0", 3.2, "head 0 0 0");
    }

    private static Role edith() {
        Person p = new Ghost("ghost.queue", Person.TAN);
        Coat dress = cloth(ramp(0x8A7A62)), scarf = cloth(ramp(0x3E7ED0));
        p.shape(12, 7, 10, 4, 3, .4).top(dress, dress).sleeves(dress, false);
        // The scarf is the one thing that has kept its colour.
        p.model.wash = c -> (c & 255) > (c >> 16 & 255) + 60 ? (c & 0xFFFFFF) | 0xC0000000 : thin(c);
        drift(p, dress);
        p.apron(LINEN, 6, 6, 5);
        p.chestBone.over(-3.5, 8.4, -2, 7, 2, 4, .8, scarf).box(-3, 2, -3.6, 2, 7, 1, scarf.torn(1)).box(-1, 3.6, -3.7, 2, 5, 1, scarf.shade(-1).torn(1));
        p.face(0x4A3020, 0x6B4028, 2, 1, 2).hair(CHESTNUT, 6, "33333333", "33____33", "3______3").tresses(CHESTNUT, 6, 5);
        p.stand(p.clasped(1), p.clasped(-1), 0);
        return p.works(4, 1, "head 4 8 8 | chest 0 4 2", 2, "head 4 -8 -8 | chest 0 -4 -2", 3, "head 4 8 8 | chest 0 4 2");
    }

    private static Role wilf() {
        Person p = new Ghost("ghost.wilf", Person.FAIR);
        Coat coat = cloth(ramp(0x6E6048)), boots = leather(ramp(0x54463A)).band(1, 1, Coat.flat(ramp(0x9AB8BC)));
        p.shape(11.5, 9, 10, 6, 4, 1).legs(4, coat.shade(-1), boots, 5).top(LINEN, coat.shade(-1)).sleeves(coat, false);
        p.model.wash = People::thin;
        p.chestBone.over(-4.5, -2, -3, 9, 12, 6, .4, coat.on(NORTH, 3, 0, "0_0", "0_0", "0_0", "0.0", "0b0", "0.0", "0b0", "0.0", "0b0").ink("b", 0xD8C8A0).torn(1));
        p.face(0x4A5A5A, 0x7C6650, 2, 2, 2).beard(MOUSE, 6, 2, true);
        p.headBone.over(-4, 6, -4.5, 8, 2, 8, .5, coat).box(-4, 6, -7, 8, 1, 3, coat.shade(1)).over(-4, 2, 0, 8, 4, 4, .35, MOUSE);
        // Drips that never land.
        for (int i = 0; i < 3; i++) p.model.get(i == 0 ? "footR" : "footL").box(i - 1, -1.4 - i, 2 + i * .6, 1, 1, 1, Coat.glow(0xBFF4FF, 160));
        p.stand(p.hang(1), p.hang(-1), 0);
        return p.works(3.2, .6, "head -26 0 0 | chest -8 0 0 | footR@ 0 3 -4 0 20", 1.1, "footR@ 0 3.4 -4 0 -10", 1.5, "footR@ 0 3 -4 0 20", 2.1, "footR@ 0 0 0 0 0 | head 4 0 10");
    }

    /** Floats, a little, and never quite still. */
    private static final class Ghost extends Person {
        Ghost(String name, int flesh) {
            super(name, flesh);
            restless = .5f;
            bob = .2f;
            sway = 0;
            hunch = 0;
        }

        @Override
        protected void live(com.hoard.engine.model.Pose p, Motion m, State s) {
            super.live(p, m, s);
            move(p, hip, 0, .7 + wave(m.time * .21 + m.seed * .1) * .8, 0);
        }
    }

    // ---- everybody else

    private static final int[] WOOLS = {0x7A4A38, 0x5E6E4A, 0x4E6478, 0x8A6E3E, 0x6E4A5E, 0x7A7468, 0x9A5A34, 0x4A6A66}, FLESHES = {Person.FAIR, Person.TAN, Person.PALE, Person.BROWN, Person.DARK_SKIN, Person.FAIR, Person.BROWN, Person.PALE};
    private static final int[] OLDS = {Person.WEATHERED, Person.MERRY, Person.WORN, Person.STERN, Person.DRY};
    private static final int[] EYES = {0x4A3A2A, 0x3E5A6A, 0x4A5E3A, 0x2E221A};
    private static final Coat[] HAIRS = {CHESTNUT, MOUSE, GINGER, BLACK, STRAW, GREY};
    private static final int[] BROWS = {0x6B4028, 0x7C6650, 0xA8562A, 0x35302F, 0xB08A48, 0x98948C};

    private static Person townsman(String who, int n) {
        int i = Math.abs(n - 1);
        boolean old = i % 4 == 1, stout = i % 4 == 0, fisher = n == 4;
        // The ninth is not the first over again.
        int dyed = i + i / 8 * 3;
        Coat coat = cloth(ramp(WOOLS[dyed % 8])), hose = cloth(ramp(WOOLS[(dyed * 3 + 5) % 8])).shade(-1);
        int hair = old ? 5 : (i * 3 + i / 4 + 1) % 5;
        Person p = new Person(who, fisher ? Person.TAN : FLESHES[dyed * 3 % 8]);
        p.restless = old ? .4f : 1.2f;
        p.poise = old ? -.5f : i % 3 == 0 ? .8f : -.8f;
        if (old) p.hunch = 12;
        if (stout) p.shape(11.5, 10, 10, 7, 4, .3).legs(4, hose, DARK, 3);
        else if (old) p.shape(11, 7, 10, 4, 3, 2).legs(3, hose, LEATHER, 3);
        else p.shape(12.5, 8, 10, 5, 3 + i % 2, .4).legs(3 + i % 2, hose, LEATHER, 4 + i % 2);
        int w = p.w, d = p.d;
        p.top(LINEN, hose).sleeves(i % 3 == 1 ? LINEN : coat, i % 3 == 1).belt(DARK, 0xBC8C3A);
        if (fisher) p.chestBone.over(-w / 2.0, 0, -d / 2.0, w, 10, d, .35, Coat.mail(ramp(0x4E6478)).band(8, 1, cloth(ramp(0xD8C8A0))));
        else p.chestBone.over(-w / 2.0, -2, -d / 2.0, w, 12, d, .4, coat.on(NORTH, w / 2 - 1, 0, "__", "__", "__", "__", "b_", "..", "b.", "..", "b.").ink("b", 0xBC8C3A));
        p.face(EYES[i % 4], BROWS[hair], old ? OLDS[i / 4 % OLDS.length] : i % 3 == 0 ? 2 : 1, 1 + i % 2, 2 + i % 2);
        Coat h = HAIRS[hair];
        switch (i % 4) {
            case 0:
                // Mr Arkwright: mutton chops and a good hat.
                p.hair(h, 4, "33333333", "3______3", "3______3").headBone.box(-4.5, .6, -4, 1, 4, 3, h).box(3.5, .6, -4, 1, 4, 3, h).over(-5.5, 7.4, -6, 11, 1, 11, .1, DARK).over(-4, 8.4, -4.5, 8, 4, 8, .1, DARK.bottom(1, coat));
                break;
            case 1:
                // Old Dunmore: not much on top, and a stick.
                p.headBone.over(-4, 2, -1, 8, 4, 5, .4, h);
                p.beard(h, 5, 3, false).chestBone.over(-4, 8, -2.5, 8, 2, 5, .6, cloth(ramp(0x8A6E3E)));
                break;
            case 3:
                p.beard(h, 6, 3, true).headBone.over(-4, 5.6, -4.5, 8, 4, 8, .4, Coat.mail(ramp(0x8A3A30)).bottom(1, Coat.mail(ramp(0xD8C8A0)))).box(-1, 9.8, -1.5, 2, 2, 2, Coat.mail(ramp(0xD8C8A0)));
                break;
            default:
                p.hair(h, 5, "33333333", "33_____3", "3______3").beard(h, 4, 2, false);
        }
        Model.Bone r = p.model.get("handR");
        if (old) {
            r.bone("stick", 0, 0, 0).box(-.5, -.5, -2, 1, 1, 16, Coat.shaft(ramp(0x7A5A3E))).box(-.5, -.5, -3, 1, 3, 1, Coat.shaft(ramp(0x7A5A3E)));
            p.stand(p.at(5, 1.6, -5, 0, 84, 0, 0), p.behindBack(-1), 1);
            return p.works(4, 1.2, "head 6 24 0", 2.2, "head 8 -20 4", 3, "head -12 0 0 | chest -4 0 0");
        }
        if (fisher) {
            Model.Bone rod = r.bone("rod", 0, 0, 0);
            // A cork grip, a reel under it, and a cane that thins and bows towards its end.
            rod.over(-.5, -.5, -1, 1, 1, 8, .12, cloth(ramp(0xC09A6A))).over(-.5, -.5, -14, 1, 1, 13, -.14, Coat.shaft(ramp(0x7A5A38)));
            rod.box(-1, -2.6, -3, 2, 2, 2, BRASS).over(.9, -2.1, -2.5, 1, 1, 1, -.2, Coat.shaft(ramp(0x3A2C24)));
            Model.Bone mid = rod.bone("rodMid", 0, 0, -13.8).turned(-5, 0, 0);
            mid.over(-.5, -.5, -11, 1, 1, 11, -.24, Coat.shaft(ramp(0x9A7A4E))).over(-.5, -.5, -11, 1, 1, 1, -.1, BRASS);
            Model.Bone tip = mid.bone("rodTip", 0, 0, -10.8).turned(-9, 0, 0);
            tip.over(-.5, -.5, -10, 1, 1, 10, -.33, Coat.shaft(ramp(0xD8C08A)));
            // The line hangs from the end, with its float and its hook.
            Model.Bone line = tip.bone("line", 0, 0, -9.7);
            line.over(-.5, -17, -.5, 1, 17, 1, -.42, Coat.flat(ramp(0xE8E4D8)));
            line.bone("float", 0, -12, 0).box(-1, 0, -1, 2, 1, 2, Coat.flat(ramp(0xE8E4D8))).box(-1, 1, -1, 2, 1, 2, Coat.flat(ramp(0xC8402E)));
            line.bone("hook", 0, -17, 0).over(-.5, -1, -.5, 1, 1, 1, -.2, BRASS);
            p.model.mark("line", line, 0, -17, 0);
            p.stand(p.at(5, 4, -6, 0, 58, 0, 0), p.hang(-1), 1);
            p.twoHands("rodR", 0, 0, 4, 0);
            p.line = p.model.get("lineR").index;
            p.rodR = p.model.get("rodR").index;
            p.slack = (float) Math.toRadians(14);
            return p.works(4, .8, "handR@ 4 6 -6 0 50 0 | #grip 1", 1.4, "handR@ 4 8 -5 0 80 0 | chest 6 0 0 | #grip 1", 1.9, "handR@ 4 5 -7 0 40 0 | chest -4 0 0 | #grip 1", 3, "handR@ 4 5 -6 0 50 0 | head -6 10 4 | #grip 1");
        }
        p.stand(stout ? p.at(3.2, 7, -5, 40, 30, 0, 0) : p.hang(1), stout ? p.at(-3.2, 7, -5, -40, 30, 0, 0) : p.onHip(-1), 0);
        return p.works(3, .6, "handR@ 3 9 -7 20 20 0 | head -6 -8 0", 1.2, "handR@ -1 9 -7 40 20 0 | head -6 8 0", 1.8, "handR@ 3 5 -7 20 0 0 | handL@ -3 5 -7 -20 0 0 | chest -6 0 0", 2.4, "head 6 0 0 | chest 2 0 0");
    }

    private static Person townswoman(String who, int n) {
        int i = Math.abs(n - 1);
        boolean girl = i % 4 == 1, stout = i % 4 == 3;
        int dyed = i + i / 8 * 3;
        Coat dress = cloth(ramp(WOOLS[(dyed * 3 + 4) % 8])), bodice = cloth(ramp(WOOLS[(dyed * 5 + 2) % 8]));
        int hair = (i * 2 + (girl ? 2 : 1)) % 5;
        int flesh = FLESHES[(dyed * 5 + 2) % 8];
        if (flesh == Person.BROWN || flesh == Person.DARK_SKIN) hair = i % 3 == 0 ? 0 : 3;
        Person p = new Person(who, flesh);
        p.restless = girl ? 1.8f : 1;
        p.poise = girl ? 1 : stout ? -.5f : .6f;
        if (stout) p.shape(11.5, 9, 10, 7, 4, .4);
        else if (girl) p.shape(11, 6, 9, 4, 2, .1);
        else p.shape(12, 7, 10, 4, 3, .4);
        p.legs(p.thick, LINEN, LEATHER, 3).top(LINEN, dress).sleeves(i % 2 == 0 ? LINEN : dress, i % 2 == 0).gown(dress.bottom(1, bodice), stout ? 10 : girl ? 8 : 10);
        p.chestBone.over(-p.w / 2.0, 0, -p.d / 2.0, p.w, 7, p.d, .35, bodice.on(NORTH, p.w / 2 - 1, 0, "11", "", "11", "", "11"));
        if (!girl) p.apron(LINEN.shade(1), p.w - 1, 8, 0);
        p.face(EYES[(i + 1) % 4], BROWS[hair], girl ? 1 : 2, 1, 2);
        Coat h = HAIRS[hair];
        if (girl) {
            p.hair(h, 6, "33333333", "3_333__3", "3______3", "2______2").tresses(h, 7, 6).headBone.over(-4, 6, -4.5, 8, 1, 8, .55, cloth(ramp(0xB8742E)));
            Model.Bone b = p.model.get("handL").bone("basket", 0, 0, 0);
            b.box(-3, -8, -3, 6, 4, 6, Coat.mail(ramp(0xB08A4A))).box(-3, -4, -.5, 1, 4, 1, wood(ramp(0x9A7A4E))).box(2, -4, -.5, 1, 4, 1, wood(ramp(0x9A7A4E))).box(-3, -.6, -.5, 6, 1, 1, wood(ramp(0x9A7A4E))).box(-2, -4.6, -2, 2, 2, 2, Coat.flat(ramp(0xB03A2E))).box(0, -4.8, -1, 2, 2, 2, Coat.flat(ramp(0xC48A3A))).box(-1, -4.6, .4, 2, 2, 2, Coat.flat(ramp(0x7A8A3E)));
            p.stand(p.hang(1), p.at(-4.6, 3, -3, 0, 0, 0, -10), -1);
            p.dangle("basketL", 0, -6, 0, 30, 4, 300, 30);
            return p.works(3, .7, "head -16 14 0 | handR@ -3 4 -6 60 -20 0", 1.3, "handR@ 1 8.6 -6 30 60 0 | head 2 0 0", 2, "handR@ 1 9 -5.6 30 60 0 | head 6 0 8");
        }
        if (stout) p.headBone.over(-4, 4, -4.5, 8, 5, 8, .5, LINEN.shade(1).on(NORTH, 1, 1, "______", "______", "______", "______").side(Paint.DOWN, NOTHING)).over(-5, 5, -5.4, 10, 5, 1, 0, LINEN.shade(1).on(NORTH, 1, 1, "________", "________", "________", "________"));
        else p.hair(h, 6, "33333333", "33____33", "3______3").headBone.box(-2.5, 6, 2.6, 5, 4, 4, h.shade(1)).box(-3.4, 8, 3, 7, 1, 1, wood(ramp(0x7A5A38)));
        p.stand(p.clasped(1), p.clasped(-1), 0);
        // Sweeping, without a broom: she has lent it to somebody.
        return p.works(3, .5, "handR@ 2.6 4 -7 20 0 0 | handL@ -2.6 4 -7 -20 0 0 | chest -8 8 0 | head -8 0 0", 1, "handR@ 4 4 -6 0 0 0 | handL@ -1 4 -7 -20 0 0 | chest -8 -10 0", 1.5, "handR@ 1 4 -7 20 0 0 | handL@ -4 4 -6 0 0 0 | chest -8 10 0", 2.2, "handR@ 3.4 10.6 -5 40 60 0 | handL@ -5 .8 -1 -50 -20 0 | chest 6 0 0 | head 4 0 8");
    }

    /** The ones nobody introduces. Each has a trade or an evening of their own, and a shape one knows again. Null if there is nobody with that number. */
    private static Person neighbour(String who, int n) {
        switch (n) {
            case 5: {
                // A carter: bald as his own wheel hub, all beard, with a rope across him.
                Person p = new Person(who, Person.DARK_SKIN);
                Coat shirt = cloth(ramp(0x8E7440)), hose = cloth(ramp(0x4E4438)), hemp = Coat.shaft(ramp(0xB09458));
                p.restless = .6f;
                p.poise = -.7f;
                p.shape(12, 11, 11, 7, 5, .6).legs(4, hose, DARK, 4).top(shirt, hose).sleeves(shirt, true).thumbs().belt(DARK, 0x8E959E);
                p.chestBone.over(-5.5, -1, -3.5, 11, 12, 7, .45, leather(ramp(0x5E4030)).on(NORTH, 4, 0, "___", "___", "_s_", "___", "_s_", "___", "_s_", "___", "_s_", "___", "___", "___").ink("s", 0xB09458));
                p.chestBone.box(-1, -1.5, -4.8, 2, 14, 1, 0, 0, 40, hemp).box(-1, -1.5, 3.8, 2, 14, 1, 0, 0, 40, hemp);
                p.face(0x2A1A12, 0x2C2523, 2, 3, 2).set(0, 0, -8).beard(BLACK, 7, 5, true);
                p.headBone.box(4, 1.8, -.9, 1, 1, 1, BRASS);
                p.stand(p.inBelt(1), p.inBelt(-1), 0);
                return p.works(3.2, .6, "handR@ 1.6 9 -7 40 50 0 | head 8 0 4", 1.2, "handR@ 1.4 6.4 -7.4 40 30 0 | head 4 0 6", 1.7, "handR@ 1.6 9 -7 40 50 0 | head 8 6 2", 2.4, "handR@ 1.4 6.4 -7.4 40 30 0 | head -8 10 0");
            }
            case 6: {
                // Never warm. The blanket goes where he goes.
                Person p = new Person(who, Person.TAN);
                Coat hose = cloth(ramp(0x5A5048)), wool = cloth(ramp(0x5A6272)).side(Coat.ROUND, (f, x, y, z, u, v, w, h) -> ramp(v % 5 == 1 ? 0xA89A78 : 0x5A6272)[u % 4 == 2 ? 2 : 3]);
                p.restless = .5f;
                p.hunch = 11;
                p.heavy = .3f;
                p.poise = -.4f;
                p.shape(11, 7, 9, 4, 3, 2).legs(3, hose, LEATHER, 2).top(LINEN, hose).sleeves(cloth(ramp(0x6A4A42)), false).thumbs();
                p.chestBone.over(-4.5, 1, -2.5, 9, 7, 5, .7, wool.on(NORTH, 3, 0, "...", "._.", "._.", "___", "___", "___", "___").torn(1)).over(-3.5, 7.4, -2, 7, 2, 4, .9, wool.shade(1));
                p.face(0x3E5A6A, 0xC8C2B4, Person.WORN, 3, 2).set(-1, -1, 14);
                p.headBone.over(-4, 2, -1, 8, 4, 5, .4, WHITE).box(-3, 0, -5.8, 1, 2, 1, WHITE).box(2, 0, -5.8, 1, 2, 1, WHITE).box(-2.5, 1.9, -5.7, 5, 1, 1, WHITE.shade(1));
                p.stand(p.clasped(1), p.clasped(-1), 0);
                return p.works(3.6, .6, "handR@ 2.2 6 -7.4 20 40 0 | handL@ -2.2 6 -7.4 -20 40 0", 1, "handR@ 1 7.6 -5.6 60 50 0 | handL@ -1 7.6 -5.6 -60 50 0 | head -8 0 0", 1.3, "handR@ .6 8 -5.6 60 50 0 | handL@ -1.4 7.2 -5.6 -60 50 0", 1.6, "handR@ 1.4 7.2 -5.6 60 50 0 | handL@ -.6 8 -5.6 -60 50 0", 1.9, "handR@ .6 8 -5.6 60 50 0 | handL@ -1.4 7.2 -5.6 -60 50 0", 2.7, "handR@ 2.2 6 -7.4 20 40 0 | handL@ -2.2 6 -7.4 -20 40 0 | head 2 0 0");
            }
            case 7: {
                // Grew out of everything he owns last spring, and is hungry.
                Person p = new Person(who, Person.PALE);
                Coat shirt = cloth(ramp(0xA89468)), hose = cloth(ramp(0x54603E));
                p.restless = 1.7f;
                p.hunch = 7;
                p.poise = 1;
                p.shape(13.5, 6, 10, 4, 2, .8).legs(2, hose, DARK, 2).top(shirt, hose).sleeves(shirt, true).thumbs();
                for (int i = -1; i <= 1; i += 2) p.chestBone.over(i * 1.8 - .5, 0, -2, 1, 10, 4, .35, LEATHER);
                p.face(0x4A5E3A, 0xB08A48, 1, 1, 3).set(1, 0, 4).freckles();
                // Cut round a bowl, and not by a friend.
                p.hair(STRAW, 4, "33333333", "23333233", "3_33_3_3").headBone.box(3.7, 4, -3.4, 1, 3, 7, STRAW).box(-4.7, 4, -3.4, 1, 3, 7, STRAW).box(4, 2.4, -1.6, 1, 2, 2, p.skin.shade(1)).box(-5, 2.4, -1.6, 1, 2, 2, p.skin.shade(1)).box(-1, 8, 1, 1, 2, 1, 20, 0, 12, STRAW.shade(1));
                p.stand(p.hang(1), p.at(-3.4, 2.4, -4, -40, 10, 0, 0), 0);
                return p.works(2.8, .4, "handR@ 2 15.4 2 20 90 0 | head -6 0 -6", .7, "handR@ 2.6 14.6 2.6 20 90 0", 1, "handR@ 2 15.4 2 20 90 0", 1.3, "handR@ 2.6 14.6 2.6 20 90 0 | head -4 0 -8", 2, "head 4 18 0 | chest 3 6 0");
            }
            case 8: {
                // Sticks for somebody's fire, more of them than he has back.
                Person p = new Person(who, Person.BROWN);
                Coat jerkin = cloth(ramp(0x6E4232)), hose = cloth(ramp(0x6A6450)), stick = Coat.shaft(ramp(0x6E5438));
                p.hunch = 14;
                p.poise = -.6f;
                p.shape(11.5, 8, 10, 5, 3, 1).legs(3, hose, LEATHER, 5).top(jerkin, hose).sleeves(LINEN, true).thumbs().belt(DARK, 0xBC8C3A);
                p.face(0x3A2A20, 0x35302F, 1, 2, 2).set(-1, 0, 0).hair(BLACK, 5, "33333333", "3_3__3_3").headBone.over(-4, 6.4, -4, 8, 2, 8, .7, cloth(ramp(0x54603E)));
                for (int i = 0; i < 7; i++) p.chestBone.box(-8 + i * 7 % 3, 2 + i / 3 * 2.1, 3 + i % 3 * 1.8, 15, 2, 2, 0, i % 3 * 4 - 4, i % 2 * 5 - 2, stick.shade(i % 3 - 1));
                for (int i = -1; i <= 1; i += 2) p.chestBone.over(i * 2.6 - .5, .6, -2.5, 1, 9, 6, .55, Coat.shaft(ramp(0xB09458)));
                p.stand(p.at(2.8, 6.4, -4.6, 20, 60, 0, 20), p.at(-2.8, 6.4, -4.6, -20, 60, 0, -20), 0);
                return p.works(2.4, .5, "chest -8 0 0 | hip+ 0 -1.4 0", .8, "chest 5 0 0 | hip+ 0 .8 0 | head 6 0 0", 1.1, "chest -2 0 0 | hip+ 0 0 0", 1.7, "head 0 30 0");
            }
            case 9: {
                // Has been asked to sit down twice.
                Person p = new Person(who, Person.FAIR);
                Coat hose = cloth(ramp(0x3E4E54)), vest = cloth(ramp(0xA87830)), red = cloth(ramp(0x9A3A30));
                p.restless = 2;
                p.hunch = -3;
                p.poise = .9f;
                p.shape(10.5, 11, 10, 8, 4, .1).legs(4, hose, LEATHER, 5).top(LINEN, hose).sleeves(LINEN, false).thumbs();
                p.chestBone.box(-4, .2, -5.2, 8, 6, 2, LINEN).over(-5.5, 0, -4, 11, 10, 8, .4, vest.on(NORTH, 2, 0, "_______", "_______", "_______", "_______", "_______", "_______", "_______", "_______", "_______", "_______"));
                p.hipBone.over(-5, 1, -4, 10, 2, 8, .6, red).box(3.4, -4, -4.9, 2, 6, 1, 0, 0, -8, red.torn(1));
                p.face(0x4A3A2A, 0xA8562A, 2, 3, 2).set(1, 1, 6).hair(GINGER, 4, "33333333", "3______3", "3______3");
                Coat glow = Coat.flat(ramp(0xC4705A));
                p.headBone.box(-3.6, 2.2, -4.7, 2, 1, 1, glow).box(1.6, 2.2, -4.7, 2, 1, 1, glow).box(-3.4, 1.9, -5.7, 3, 1, 1, 0, 0, -14, GINGER.shade(1)).box(.4, 1.9, -5.7, 3, 1, 1, 0, 0, 14, GINGER.shade(1));
                p.headBone.over(-4.5, 6.8, -5.4, 9, 2, 9, .4, 0, 0, 11, cloth(ramp(0x54463E)));
                p.stand(p.hang(1), p.onHip(-1), 0);
                return p.works(2, .25, "footR@ 0 2.4 -2 0 20 | head 6 0 8", .5, "footR@ 0 0 -1.4 0 0 | head 0 0 -4", .75, "footR@ 0 2.4 -2 0 20 | head 6 0 8", 1, "footR@ 0 0 -1.4 0 0 | head 0 0 -4", 1.25, "footR@ 0 2.4 -2 0 20 | head 6 0 8", 1.6, "footR@ 0 0 0 0 0 | head 0 0 0");
            }
            case 10: {
                // All hood. Somewhere at the back of it he is asleep.
                Person p = new Person(who, Person.BROWN);
                Coat hood = cloth(ramp(0x74402E)), green = cloth(ramp(0x4E5A3C)).patches(6, true, cloth(ramp(0x8A6E3E))), hose = cloth(ramp(0x4A4654));
                p.restless = .3f;
                p.hunch = 8;
                p.heavy = .5f;
                p.poise = .8f;
                p.shape(11.5, 8, 10, 5, 4, 1.2).legs(3, hose, DARK, 2).top(green, hose).sleeves(green, false).thumbs().gown(green.torn(1), 4).belt(Coat.shaft(ramp(0xB09458)), 0xB09458);
                p.chestBone.over(-4.5, 6.6, -3, 9, 4, 6, .6, hood.torn(2));
                p.face(0x2E221A, 0x35302F, 2, 2, 3).set(-1, -1, 6).beard(BLACK, 4, 1, false);
                p.headBone.over(-4, -.4, -3.4, 8, 9, 7, .55, hood).box(-4.4, 7.2, -5.4, 9, 2, 3, hood.shade(-1));
                Model.Bone t = p.headBone.bone("tress", 0, 7, 4).joined();
                t.box(-1.5, -2, -1, 3, 3, 3, hood.shade(-1)).box(-1, -10, -.4, 2, 9, 2, hood.torn(1));
                p.stand(p.behindBack(1), p.behindBack(-1), 0);
                return p.works(4, 1, "head -18 0 6 | chest -5 0 0", 1.9, "head -26 0 10 | chest -7 0 0", 2.1, "head 6 0 0 | chest 2 0 0", 2.6, "head 2 24 0", 3.2, "head -6 0 4");
            }
            case 11: {
                // Plaster, as far as the elbows and a little beyond.
                Person p = new Person(who, Person.TAN);
                Coat shirt = cloth(ramp(0x6E6A72)), hose = cloth(ramp(0x6A5A48)), dust = Coat.flat(ramp(0xBEB6A6));
                p.restless = .9f;
                p.poise = -1;
                p.shape(12.5, 8, 10, 5, 4, .6).legs(4, hose.patches(4, true, dust), DARK, 3).top(shirt, hose).sleeves(shirt, true).thumbs().apron(leather(ramp(0x80603E)).patches(4, true, dust), 8, 9, 6);
                p.both("fore", b -> b.over(-2, -5.4, -2, 4, 4, 4, .15, dust.patches(3, false, NOTHING).open()));
                p.face(0x3E5A3A, 0x35302F, 2, 2, 3).set(0, 1, -6).hair(BLACK, 5, "33333333", "________", "3______3");
                p.headBone.box(-3, 1.6, -5.8, 6, 2, 1, BLACK).over(-4, 5.6, -4.5, 8, 3, 8, .55, cloth(ramp(0x4A6A72))).box(-2.5, 4.4, 3.8, 2, 3, 1, 0, 0, 30, cloth(ramp(0x4A6A72))).box(.5, 4.4, 3.8, 2, 3, 1, 0, 0, -30, cloth(ramp(0x4A6A72))).box(1.4, 3, -4.7, 1, 1, 1, dust);
                p.hipBone.box(4.2, -3, -1.5, 1, 4, 3, STEEL).box(4.2, 1, -.5, 1, 3, 1, wood(ramp(0x8A6238)));
                p.stand(p.hang(1), p.inBelt(-1), 0);
                return p.works(3, .5, "handR@ 2 5 -7 40 0 0 | handL@ -2 5 -7 -40 0 0 | head -14 0 0", .8, "handR@ 1 5.8 -7 40 0 0 | handL@ -1 4.2 -7 -40 0 0", 1.1, "handR@ 1 4.2 -7 40 0 0 | handL@ -1 5.8 -7 -40 0 0", 1.4, "handR@ 1 5.8 -7 40 0 0 | handL@ -1 4.2 -7 -40 0 0", 2.1, "handR@ 5 10 -7 10 60 0 | head 12 -14 0 | chest 3 -6 0");
            }
            case 12: {
                // A cooper, with a cold pipe, a mallet and an opinion of other people's barrels.
                Person p = new Person(who, Person.PALE);
                Coat shirt = cloth(ramp(0x465A72)), hose = cloth(ramp(0x4A4440));
                p.restless = .6f;
                p.poise = .5f;
                p.shape(12, 9, 11, 6, 5, .8).legs(4, hose, DARK, 5).top(shirt, hose).sleeves(shirt, true).thumbs().belt(DARK, 0x8E959E).apron(leather(ramp(0x6A4630)), 9, 12, 8);
                p.face(0x46667E, 0x98948C, 2, 2, 2).set(0, -1, -10).hair(GREY, 4, "33333333", "3______3");
                Model.Bone b = p.model.get("jaw").bone("beard", 0, -.6, -4.6).joined();
                b.over(-3.5, -3, -1, 7, 3, 2, .15, GREY.torn(1));
                p.headBone.box(-4.5, 0, -4.4, 1, 5, 3, GREY).box(3.5, 0, -4.4, 1, 5, 3, GREY);
                p.headBone.box(1.2, .9, -7.4, 1, 1, 3, DARK).box(.7, .7, -9.2, 2, 2, 2, wood(ramp(0x5A3A2A)));
                Model.Bone ham = p.hipBone.bone("mallet", 5.4, 1, 1).turned(6, 0, -6);
                ham.box(-.5, -7, -.5, 1, 8, 1, wood(ramp(0x8A6A44))).box(-1.5, 1, -2.5, 3, 3, 5, wood(ramp(0xA88254)));
                p.model.get("handR").bone("maul", 0, 0, 0).box(-.5, -.5, -7, 1, 1, 9, wood(ramp(0x8A6A44))).box(-1.5, -2.5, -9, 3, 5, 3, wood(ramp(0xA88254)));
                p.stand(p.hang(1), p.inBelt(-1), 0).takes("mallet", "maulR");
                // Three taps, and an ear to it.
                return p.works(2.6, .22, "handR@ 6 2 0 0 -30 0", .24, "#tool 1", .44, "handR@ 4.6 9.6 -6 0 80 0 | handL@ -2.6 3 -8 -20 0 0 | chest -6 0 0 | head -8 0 0", .58, "handR@ 3.6 5 -8 4 4 0 | chest -9 0 0", .76, "handR@ 4.4 8 -6.4 0 56 0", .88, "handR@ 3.6 5 -8 4 4 0", 1.06, "handR@ 4.4 8 -6.4 0 56 0", 1.18, "handR@ 3.6 5 -8 4 4 0", 1.5, "chest -14 0 8 | head -4 0 26 | handR@ 5 5 -5 0 20 0", 2.1, "chest -14 0 8 | head -4 0 24", 2.34, "handR@ 6 2 0 0 -30 0 | handL@ -4 1 -4 0 0 0 | chest 0 0 0 | head 0 0 0", 2.36, "#tool 0");
            }
            case 13: {
                // Counted candles for the castle until there was no more need to.
                Person p = new Person(who, Person.FAIR);
                Coat black = cloth(ramp(0x38343E));
                p.restless = .5f;
                p.hunch = 6;
                p.heavy = .3f;
                p.poise = -.6f;
                p.shape(12.5, 7, 11, 4, 3, 1.8).legs(2, cloth(ramp(0x6A6458)), DARK, 3).top(black, black).sleeves(black, false).thumbs().gown(black.bottom(1, cloth(ramp(0x6E4A30))), 6);
                p.chestBone.box(-1.5, 7.6, -2.8, 3, 3, 1, LINEN.shade(1)).over(-3.5, 9.6, -2, 7, 1, 4, .5, LINEN.shade(1));
                p.face(0x5E7A80, 0x98948C, Person.DRY, 1, 3).set(-1, 1, 8).hair(GREY, 7, "33333333", "3______3", "3______3", "3______3");
                // Half-moon glasses, a flat black cap, and the pen he keeps in it.
                p.headBone.box(-3.4, 2.4, -5.2, 3, 1, 1, BRASS).box(.4, 2.4, -5.2, 3, 1, 1, BRASS).over(-4.5, 7, -4.5, 9, 2, 9, .4, black.shade(1)).box(4.7, 5, -4, 1, 1, 7, -24, 0, 0, WHITE);
                p.stand(p.clasped(1), p.at(-1.4, 3.4, -d(p) - 2, -50, 0, 0, 0), 0);
                // One, two, three, four; and one that has gone out.
                return p.works(3.4, .5, "handR@ 2 8.6 -8 10 40 0 | head 6 -8 0", .9, "handR@ 1 8.6 -8.2 10 20 0 | head 6 0 0", 1.2, "handR@ 1 8.8 -8 10 40 0", 1.5, "handR@ 0 8.6 -8.2 10 20 0 | head 6 8 0", 1.8, "handR@ 0 8.8 -8 10 40 0", 2.4, "head -8 0 8 | chest -3 0 0 | handR@ 1.1 1.6 -4 50 0 0");
            }
            case 14: {
                // Flour, a hundredweight of it, and some on him.
                Person p = new Person(who, Person.FAIR);
                Coat smock = cloth(ramp(0xA89E8A, .8)), hose = cloth(ramp(0x5A4A5A)), sack = cloth(ramp(0xB89A64));
                p.restless = .5f;
                p.poise = -.5f;
                p.shape(11.5, 9, 10, 6, 4, .8).legs(4, hose, DARK, 3).top(smock, hose).sleeves(smock, true).thumbs().gown(smock.torn(1), 5).belt(DARK, 0xBC8C3A);
                p.face(0x3E5A6A, 0x6B4028, 1, 2, 2).set(-1, 0, 0).hair(CHESTNUT, 5, "33333333", "3______3").headBone.over(-4, 6.2, -4.5, 8, 3, 8, .5, LINEN);
                // It lies over his shoulder and hangs down behind, and it is tied in front with two ears.
                p.chestBone.box(4.8, 9.8, -6, 7, 6, 11, 0, 0, -6, sack.patches(7, true, Coat.flat(ramp(0xD8CCA8)))).box(5, 4.6, 3, 7, 10, 5, -10, 0, -6, sack.shade(-1)).box(7, 11, -7.4, 3, 3, 2, 0, 0, -6, sack.shade(-1)).over(7, 11, -7, 3, 3, 1, .3, 0, 0, -6, DARK)
                        .box(5.4, 12, -9.4, 3, 2, 2, 14, 24, 10, sack.shade(1)).box(8.6, 11.6, -9.4, 3, 2, 2, 14, -24, -20, sack.shade(1));
                p.stand(p.at(8, 9, -6.6, 0, 70, 0, 30), p.hang(-1), 1);
                return p.works(2.6, .5, "chest 0 0 6 | hip+ 0 -1.2 0", .8, "chest 2 0 -5 | hip+ 0 1 0 | head 0 0 8", 1.1, "chest 0 0 0 | hip+ 0 0 0", 1.9, "head -6 26 0 | handL@ -2 12 -6 -60 60 0");
            }
            default:
                return null;
        }
    }

    private static double d(Person p) {
        return p.d / 2.0;
    }

    private static Person neighbourWoman(String who, int n) {
        switch (n) {
            case 5: {
                // Knows, and will tell.
                Person p = new Person(who, Person.BROWN);
                Coat dress = cloth(ramp(0x8A4630)), shawl = cloth(ramp(0x3E6662)).ink("o", 0xC48A3A);
                p.poise = 1;
                p.shape(12, 8, 10, 5, 3, .4).legs(3, LINEN, LEATHER, 3).top(dress, dress).sleeves(dress, false).thumbs().gown(dress.bottom(1, cloth(ramp(0xC48A3A))), 10);
                p.chestBone.over(-4.5, 4, -3, 9, 6, 6, .5, shawl.band(4, 1, cloth(ramp(0xC48A3A))).torn(2)).box(-1, 2.4, -4.4, 2, 4, 1, 0, 0, 10, shawl.torn(1));
                p.face(0x2E221A, 0x35302F, 1, 2, 2).set(1, 0, -6).hair(BLACK, 5, "33333333", "33_____3", "3______3");
                // Her plait goes once round and is pinned.
                p.headBone.over(-5, 7, -5.2, 10, 2, 2, .06, BLACK.shade(1).on(NORTH, 0, 0, "3.3.3.3.3.", ".3.3.3.3.3")).box(-5, 7, -3.4, 2, 2, 7, BLACK.shade(1)).box(3, 7, -3.4, 2, 2, 7, BLACK.shade(1)).over(-5, 7, 3.2, 10, 2, 2, .06, BLACK.shade(1)).box(4, 1.8, -.9, 1, 1, 1, BRASS).box(-5, 1.8, -.9, 1, 1, 1, BRASS);
                p.stand(p.onHip(1), p.hang(-1), 0);
                return p.works(2.6, .5, "head 2 26 0 | chest 0 6 0", 1.1, "head 2 -26 0 | chest -6 -6 0", 1.6, "handL@ -1 10 -6.4 -50 70 0 | head -4 0 -8 | chest -10 0 0");
            }
            case 6: {
                // Runs a stall as others run a ship.
                Person p = new Person(who, Person.FAIR);
                Coat dress = cloth(ramp(0x55683E)), red = cloth(ramp(0xA03C30)).ink("w", 0xE8DCC0), linen = LINEN.shade(1);
                p.restless = 1.5f;
                p.poise = -.8f;
                p.shape(11.5, 7, 10, 5, 3, .3).legs(3, LINEN, LEATHER, 3).top(linen, dress).sleeves(linen, true).thumbs().gown(dress, 9);
                p.chestBone.over(-3.5, 0, -2.5, 7, 7, 5, .35, dress);
                p.apron(linen.side(NORTH, (f, x, y, z, u, v, w, h) -> ramp(u % 3 == 1 ? 0xA03C30 : 0xD2C3A0, .8)[3]), 6, 8, 6);
                p.face(0x4A6A4A, 0xA8562A, 1, 1, 2).set(1, 1, 0).freckles().hair(GINGER, 5, "33333333", "3_3__3_3", "3______3");
                p.headBone.over(-4, 5.8, -4.5, 8, 3, 8, .5, red.on(Paint.UP, 0, 0, "w..w..w.", "........", ".w..w..w", "........", "w..w..w.").on(NORTH, 0, 1, ".w..w..w")).box(-2.5, 8.2, -4.4, 2, 3, 1, 0, 0, 30, red).box(.5, 8.2, -4.4, 2, 3, 1, 0, 0, -30, red);
                for (int i = -1; i <= 1; i += 2) p.headBone.box(i > 0 ? 3.6 : -5.6, 1.4, -2, 2, 4, 3, GINGER.shade(i > 0 ? 0 : 1));
                p.stand(p.hang(1), p.onHip(-1), 0);
                return p.works(3, .4, "handR@ 5 5 -8 -10 0 0 | head -12 -12 0 | chest -6 -6 0", .8, "handR@ 1 5.6 -8 20 0 0 | handL@ -1.6 5 -8 -20 0 0 | head -12 6 0", 1.2, "handR@ 2 5 -8 0 0 0 | handL@ -5 5 -8 10 0 0 | head -12 14 0 | chest -6 8 0", 1.8, "handL@ -5 .6 -1 50 -20 0 | head 6 0 0 | chest 2 0 0", 2.3, "handR@ 4 9.6 -7 0 70 0 | head 8 0 6");
            }
            case 7: {
                // Nobody has ever finished an argument with her, and nobody has gone home hungry.
                Person p = new Person(who, Person.DARK_SKIN);
                Coat dress = cloth(ramp(0x664058)), wrap = cloth(ramp(0xB87C30));
                p.sway = 1.2f;
                p.poise = .6f;
                p.shape(11, 11, 10, 8, 5, .4).legs(4, LINEN, DARK, 3).top(dress, dress).sleeves(dress, true).thumbs().gown(dress.bottom(2, cloth(ramp(0x8E5A3A))), 9).apron(cloth(ramp(0x9AA09A, .8)), 10, 7, 0);
                p.chestBone.over(-4, 8.4, -4, 8, 2, 8, .4, wrap.shade(-1));
                p.face(0x2A1A12, 0x2C2523, 2, 3, 2).set(1, 1, -4);
                // A cloth wound high, with its end tucked in at the side.
                p.headBone.over(-4, 6.8, -4.5, 8, 3, 8, .5, wrap.band(1, 1, wrap.shade(1))).box(-3.5, 9.8, -3, 7, 3, 7, -10, 0, 0, wrap.shade(1)).box(3, 8.6, -3, 3, 3, 3, 0, 0, -20, wrap).box(4, .8, -1, 1, 2, 1, BRASS).box(-5, .8, -1, 1, 2, 1, BRASS);
                p.stand(p.onHip(1), p.onHip(-1), 0);
                return p.works(2.6, .4, "chest -12 0 0 | head -4 0 0 | handR@ 4 4 -8.6 10 0 0 | handL@ -4 4 -8.6 -10 0 0", .7, "handR@ 2.6 5.4 -9.4 30 0 0 | handL@ -4 3.4 -7.8 -10 0 0", 1, "handR@ 4 3.4 -7.8 10 0 0 | handL@ -2.6 5.4 -9.4 -30 0 0", 1.3, "handR@ 2.6 5.4 -9.4 30 0 0 | handL@ -4 3.4 -7.8 -10 0 0", 1.9, "handR@ 3 15 -6 40 80 0 | chest 2 0 0 | head 4 0 -6");
            }
            case 9: {
                // Keeps the keys of four houses, none of them hers.
                Person p = new Person(who, Person.PALE);
                Coat slate = cloth(ramp(0x3A4250));
                p.restless = .4f;
                p.hunch = -1;
                p.heavy = .4f;
                p.poise = -.3f;
                p.shape(14, 6, 11, 4, 2, .2).legs(2, DARK, DARK, 3).top(slate.on(NORTH, 2, 1, "b", "", "b", "", "b", "", "b", "", "b").ink("b", 0xBC8C3A), slate).sleeves(slate, false).thumbs().gown(slate.shade(-1), 12).belt(DARK, 0xBC8C3A);
                p.chestBone.over(-2, 10.6, -2, 4, 2, 4, .2, LINEN.shade(1));
                p.hipBone.box(2, -1.6, -3.4, 2, 2, 1, BRASS).box(1.8, -4.4, -3.3, 1, 3, 1, 0, 0, 8, STEEL).box(3, -4.8, -3.3, 1, 3, 1, 0, 0, -8, STEEL.shade(-1));
                p.face(0x46667E, 0x7C7468, 2, 1, 3).set(-1, -1, -12).hair(GREY, 5, "33333333", "3______3").headBone.box(-2, 7.6, .6, 4, 4, 4, GREY.shade(1)).box(-3.4, 9.4, 2, 7, 1, 1, STEEL);
                p.stand(p.folded(1), p.folded(-1), 0);
                return p.works(3, .8, "head 10 -20 0 | chest 3 0 0", 1.6, "head 10 20 0", 2.2, "head -4 0 0 | chest -2 0 0 | jaw -6 0 0");
            }
            case 10: {
                // A red hood, and out after dark in it on purpose.
                Person p = new Person(who, Person.TAN);
                Coat red = cloth(ramp(0x8E2E2E)), dress = cloth(ramp(0x6A6458));
                p.restless = 1.9f;
                p.poise = -1;
                p.shape(11, 6, 9, 4, 2, .2).legs(2, DARK, LEATHER, 4).top(dress, dress).sleeves(dress, false).thumbs().gown(dress.bottom(1, LINEN), 7);
                p.chestBone.over(-4, 1.4, -2.5, 8, 8, 5, .75, red.on(NORTH, 3, 1, "__", "__", "__", "__", "__", "__", "__").torn(1)).box(-1, 7.6, -3.8, 2, 1, 1, BRASS);
                p.face(0x3E5A3A, 0x6B4028, 1, 1, 1).set(1, 0, 4).hair(CHESTNUT, 0, "33333333", "3_3333_3", "3______3");
                p.headBone.over(-4, -.2, -3.2, 8, 9, 7, .7, red).box(-2, 6.6, 3.6, 4, 3, 3, -30, 0, 0, red.shade(-1)).box(-4.6, -3, -4.9, 2, 7, 1, CHESTNUT.torn(1)).box(2.6, -2, -4.9, 2, 6, 1, CHESTNUT.torn(1));
                p.stand(p.hang(1), p.at(-1, 5.4, -4.4, -50, 30, 0, 0), 0);
                return p.works(2.8, .4, "handR@ 2.4 10 -5 30 70 0 | head 2 0 0", .8, "handR@ 4 9 -4 0 80 0 | head -4 24 0", 1.4, "chest 0 24 0 | head 6 34 0 | handR@ 4.6 1 -3 0 0 0", 2, "chest 0 -20 0 | head 6 -34 0");
            }
            case 11: {
                // Water, on her head, and not a drop on the stones.
                Person p = new Person(who, Person.DARK_SKIN);
                Coat cloth = cloth(ramp(0xB09038)), under = cloth(ramp(0x7A3A2E)), clay = Coat.bone(ramp(0x9A5638));
                p.restless = .15f;
                p.level = true;
                p.hunch = -2;
                p.sway = 1.1f;
                p.bob = .3f;
                p.poise = .5f;
                p.shape(12.5, 7, 10, 4, 3, 0).legs(3, under, LEATHER, 1).top(cloth, cloth).sleeves(under, true).thumbs().gown(cloth.bottom(3, under), 10).belt(under, 0xBC8C3A);
                p.chestBone.box(-1.5, -.5, -3, 3, 12, 1, 0, 0, -32, under).box(-1.5, -.5, 2, 3, 12, 1, 0, 0, -32, under);
                p.face(0x2A1A12, 0x2C2523, 1, 2, 2).set(0, 0, 0).hair(BLACK, 5, "33333333", "2______2").tresses(BLACK, 5, 3);
                p.headBone.box(-2.5, 8.3, -2.9, 5, 1, 5, under.shade(1)).box(-2, 9.3, -2.4, 4, 1, 4, clay.shade(-1)).box(-3, 10.3, -3.4, 6, 1, 6, clay).box(-4, 11.3, -4.4, 8, 5, 8, clay.band(1, 1, Coat.flat(ramp(0xD8C0A0)))).box(-3, 16.3, -3.4, 6, 1, 6, clay).box(-1.5, 17.3, -1.9, 3, 2, 3, clay.shade(-1)).box(-2.5, 19.3, -2.9, 5, 1, 5, clay.shade(1).on(Paint.UP, 1, 1, "kkk", "kkk", "kkk").ink("k", 0x3E5E6A));
                for (int i = -1; i <= 1; i += 2) p.headBone.box(i > 0 ? 1.5 : -3.5, 18.3, -.9, 2, 1, 1, clay).box(i > 0 ? 3.5 : -4.5, 15.3, -.9, 1, 4, 1, clay);
                p.stand(p.hang(1), p.hang(-1), 0);
                return p.works(3, .6, "handR@ 6 20 -1 0 100 0", 1.4, "handR@ 6 20 -1 0 100 0 | chest 0 0 -3", 2, "handR@ 6 19.8 -1 0 100 0 | chest 0 0 2");
            }
            default:
                return null;
        }
    }

    private static final Paint NOTHING = Human.NOTHING;
}
