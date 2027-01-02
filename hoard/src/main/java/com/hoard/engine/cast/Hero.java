package com.hoard.engine.cast;

import com.hoard.engine.arms.Arsenal;
import com.hoard.engine.model.Coat;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Paint;
import com.hoard.engine.model.Pose;

import java.util.HashMap;
import java.util.Map;

import static com.hoard.engine.model.Coat.cloth;
import static com.hoard.engine.model.Coat.leather;
import static com.hoard.engine.model.Coat.plate;
import static com.hoard.engine.model.Coat.ramp;
import static com.hoard.engine.model.Paint.NORTH;

/**
 * Us, seen from outside: on the title, riding, and as the double who takes the blows. A squire's body in whatever we wear, holding whatever
 * we hold. The red scarf stays on whatever goes over it, so that we always know ourselves from behind. Its acts are called what the moves are.
 */
public final class Hero extends Person {
    private static final Map<String, Hero> MADE = new HashMap<String, Hero>();
    /** strike, spent, end and step of each move, as the hands do them. */
    private static final Object[][] TIMES = {
            {"sword.1", .10, .20, .60, .35}, {"sword.2", .09, .19, .60, .35}, {"sword.3", .17, .28, .84, 1.1}, {"sword.heavy", .06, .19, .84, .9}, {"sword.thrust", .07, .22, .80, 1.4}, {"sword.riposte", .06, .18, .70, 1.4}, {"sword.throw", .10, .14, .60, 0.},
            {"great.1", .26, .42, 1.12, .5}, {"great.2", .22, .38, 1.10, .5}, {"great.3", .32, .46, 1.30, 1.2}, {"great.heavy", .09, .21, 1.24, .9}, {"great.whirl", .02, .44, .90, 0.},
            {"knives.1", .05, .12, .40, .25}, {"knives.2", .05, .12, .40, .25}, {"knives.3", .05, .12, .40, .25}, {"knives.4", .05, .12, .40, .25}, {"knives.5", .10, .20, .62, .8}, {"knives.heavy", .05, .17, .66, 1.6}, {"knives.open", .05, .14, .62, .6},
            {"staff.1", .11, .14, .62, 0.}, {"staff.2", .11, .14, .62, 0.}, {"staff.3", .16, .20, .80, 0.}, {"staff.beam", .10, .12, .40, 0.}, {"staff.shove", .07, .17, .66, 0.},
            {"bow.loose", .02, .06, .52, 0.}, {"bow.perfect", .02, .06, .52, 0.}, {"bow.stave", .08, .17, .64, .3},
            {"dashcut", .03, .22, .60, 0.}, {"launch", .06, .17, .66, .3}, {"plunge", .35, .5, 1.1, 0.}};

    private static final int[] QUILT = ramp(0x7D6A4C), WOOL = ramp(0xA8362C), STEEL = ramp(0x8E97A3, 1.15), IRON = ramp(0x565D68), LEAF = ramp(0x8A4A22), BARK = ramp(0x4A3626), VELVET = ramp(0x3C3A66), TEAL = ramp(0x48636B), SLAG = ramp(0x453E42), BRASS = ramp(0xB98A3A, 1.1), WEED = ramp(0x3F5148);

    private final String family;
    private Bow bow;
    private int draw = -1, nock;
    private float[] block;

    public Hero() {
        this("quilt", "sword", "squire");
    }

    /** armour and weapon by their ids, family in small letters. */
    public static synchronized Hero of(String armour, String family, String weapon) {
        String key = armour + " " + family + " " + weapon;
        Hero h = MADE.get(key);
        if (h == null) MADE.put(key, h = new Hero(armour, family, weapon));
        return h;
    }

    private Hero(String armour, String family, String weapon) {
        super("hero", FAIR);
        this.family = family;
        walkSpeed = 1.8f;
        runSpeed = 5.6f;
        walkStride = 1.6f;
        runStride = 3.1f;
        readyHunch = 9;
        runHunch = 20;
        restless = .8f;
        shape(12, 8, 10, 4, 4, .3);
        wear(armour);
        // The scarf: once round, and two ends that never lie still.
        Coat red = cloth(WOOL);
        chestBone.over(-3, 8.6, -2.5, 6, 2, 5, .7, red.band(1, 1, red.shade(-1)));
        Model.Bone a = chestBone.bone("scarf", 1.4, 9.4, 3), b = a.bone("scarf2", 0, -5, 0), c = b.bone("scarf3", 0, -5, 0);
        a.over(-1.5, -5, -.5, 3, 6, 1, .1, red);
        b.over(-1.5, -5, -.5, 3, 5, 1, .05, red.shade(-1));
        c.over(-1.5, -4, -.5, 3, 4, 1, .05, red.torn(2).band(0, 1, cloth(ramp(0xD8B25A))));
        Model.Bone d = chestBone.bone("scarfB", -.6, 9.2, 2.8);
        d.over(-1.5, -7, -.5, 3, 8, 1, .1, red.shade(-1).torn(2));
        arm(weapon);
        ready();
        legs(3.5, 1.5);
        stances();
        dangle("scarf", 0, -5, 0, 16, 2.6, 190, 74);
        dangle("scarf2", 0, -5, 0, 12, 2.2, 170, 50);
        dangle("scarf3", 0, -4, 0, 10, 2, 160, 50);
        dangle("scarfB", 0, -6, 0, 18, 3, 200, 70);
        if (model.has("skirt")) hangSkirts(8);
        if (model.has("tress")) dangle("tress", 0, -4, 0, 90, 7, 260, 30);
        if (model.has("pack")) dangle("pack", 0, -4, 0, 160, 9, 200, 14);
        behind(.02, "head");
        moves();
    }

    // ---- what we wear

    private void wear(String armour) {
        Coat hose = cloth(ramp(0x54463A)), boots = leather(ramp(0x5A4030)), hair = Coat.fur(ramp(0x6B4028));
        face(0x3E6A8A, 0x5A3422, 1, 1, 2);
        boolean helm = false;
        switch (armour) {
            case "plate": {
                Coat s = plate(STEEL), t = plate(BRASS);
                legs(4, Coat.mail(IRON), s, 0).top(Coat.mail(IRON), hose).sleeves(s, false);
                both("shin", b -> b.over(-2, -6, -2, 4, 6, 4, .5, s.on(NORTH, 1, 1, "55", "55", "55")).over(-2, -1, -2, 4, 3, 4, .8, s.shade(1).band(1, 1, t)));
                both("leg", b -> b.over(-2, -4, -2, 4, 4, 4, .45, s));
                chestBone.over(-4, 0, -2, 8, 10, 4, .7, s.on(NORTH, 3, 1, "56", "56", "56", "56", "56", "56").on(Paint.SOUTH, 3, 0, "22", "22", "22", "22", "22", "22", "22", "22").band(8, 1, s.shade(-2)));
                tassets(s.band(4, 1, t), 4, 5);
                hipBone.over(-4, 0, -2.2, 8, 3, 4, .8, leather(ramp(0x43332C)).ink("b", 0xC0913F).on(NORTH, 3, 0, "bb", "bb"));
                pauldrons(s.band(2, 1, t), 6, .5);
                both("hand", b -> b.over(-2, -2, -2, 4, 4, 4, .3, s.on(NORTH, 0, 0, "5555", "1111", "4444")).over(-2, .6, -2, 4, 2, 4, .6, s.shade(1)));
                // The visor is up. The plume was the other man's.
                headBone.over(-4, 3, -4.5, 8, 6, 8, .6, s.on(NORTH, 0, 0, "........", "........", "1______1", "0______0", "0______0", "0______0").side(Paint.DOWN, NOTHING).band(5, 1, t).on(NORTH, 1, 5, "______")).over(-4, 0, -1, 8, 4, 5, .5, s.shade(-1)).over(-3, 7, -6.4, 6, 3, 2, .3, -18, 0, 0, s.on(NORTH, 0, 1, "0.00.0")).box(-.5, 9.4, -4, 1, 1, 8, s.shade(1));
                Model.Bone p = headBone.bone("tress", 0, 10, 3).joined();
                p.box(-1, -1, -3, 2, 3, 4, cloth(WOOL)).box(-1, -6, 1, 2, 8, 2, cloth(WOOL).torn(2));
                helm = true;
                break;
            }
            case "rustleaf": {
                Coat l = leather(LEAF), bark = leather(BARK), moss = cloth(ramp(0x4F5230));
                legs(3, moss, bark, 5).top(moss, moss).sleeves(moss, false).belt(bark, 0xB98A3A);
                // Leaves of leather, laid like slates.
                for (int i = 0; i < 4; i++) chestBone.over(-4, i * 2.4 - .4, -2, 8, 3, 4, .85 - i * .12, l.shade(i % 2).torn(1));
                both("arm", b -> b.over(-2, -1.4, -2, 4, 3, 4, .8, 0, 0, -8, l.shade(1).torn(1)).over(-2, -3.6, -2, 4, 3, 4, .55, 0, 0, -4, l.torn(1)));
                both("fore", b -> b.over(-2, -5, -2, 4, 4, 4, .3, bark.band(1, 1, l).band(3, 1, l)));
                skirts(l.torn(3), 8, 5, 7);
                headBone.over(-4, 1, -4.5, 8, 8, 8, .75, l.on(NORTH, 0, 0, "........", ".______.", "________", "________", "________", "________", "________", "________").side(Paint.DOWN, NOTHING).torn(1)).box(-2, 8.6, 1, 4, 2, 5, 24, 0, 0, l.shade(1)).box(2, 8, -3, 1, 4, 3, -30, 0, -20, l.shade(1));
                chestBone.over(-4.5, 7, -3, 9, 3, 6, .6, l.shade(-1).torn(2));
                helm = true;
                break;
            }
            case "coat": {
                // As the Leavings have it: the lining outwards, all its seams, and the old red at the cuffs and along the hem.
                Coat lining = cloth(ramp(0xB59C72, .95)).patches(7, true, cloth(ramp(0x94805E))), red = cloth(ramp(0x8E3F24)), dark = leather(BARK);
                legs(3, hose, dark, 5).top(lining.ink("rk", 0x8E3F24, 0x5A4630).on(NORTH, 0, 0, "rr.kk.rr", "r..k...r", "...kk...", "...k....", "..kk....", "...k....", "...kk...", "...k...."), hose).sleeves(lining, false).belt(dark, 0xA9AEB0);
                both("fore", b -> b.over(-1.5, -5, -1.5, 3, 3, 3, .5, red));
                skirts(lining.bottom(1, red).torn(1), 8, 5, 9);
                chestBone.over(-4, 8.6, -2, 8, 3, 4, .8, red.shade(-1));
                hair(hair, 6, "........", "33.3_333", "3______3").headBone.box(0, 8.2, -2, 3, 1, 4, 0, 20, 8, hair.shade(1)).box(-3, 8, 0, 2, 2, 2, 10, 0, 24, hair);
                break;
            }
            case "chandler": {
                Coat v = cloth(VELVET), g = plate(BRASS), wax = Coat.skin(ramp(0xE8D9A8, .7));
                legs(3, cloth(ramp(0x2E2A3A)), boots, 4).top(cloth(ramp(0xB8A98A)), v).sleeves(v, false);
                chestBone.over(-4, 0, -2, 8, 10, 4, .5, v.on(NORTH, 3, 0, "__", "__", "g.", "..", "g.", "..", "g.", "..", "g.").ink("g", BRASS[4]));
                chestBone.over(-3.5, 9, -.5, 7, 3, 3, .5, v.shade(1).band(0, 1, g));
                both("fore", b -> b.over(-2, -5, -2, 4, 4, 4, .7, v.bottom(1, g).patches(7, true, wax)));
                belt(leather(BARK), BRASS[4]);
                skirts(v.bottom(1, g).patches(9, true, wax), 8, 5, 11);
                hair(hair, 5, "........", "33.33_33", "3______3");
                // One candle on the shoulder, for reading maps by.
                model.get("armL").box(-1, 1.6, -1, 2, 1, 2, g).box(-.5, 2.4, -.5, 1, 3, 1, wax);
                flame(model.get("armL"), "wick", 0, 5.4, 0, 1, 0xFFFF9A2E, 0xFFFFE39A);
                break;
            }
            case "drowned": {
                Coat m = Coat.mail(TEAL), g = plate(ramp(0x6B6A4A)), w = Coat.fur(WEED);
                legs(4, cloth(ramp(0x3A4440)), leather(ramp(0x3A4440)), 4).top(m, m).sleeves(m, false).belt(leather(ramp(0x3A4440)), 0x8A8A5E);
                skirts(m.torn(2), 8, 5, 8);
                chestBone.over(-4, 5, -2, 8, 5, 4, .7, g.on(NORTH, 2, 1, "5..5", ".55.", ".55.")).box(-5, 1, -3, 1, 8, 2, w.torn(2));
                pauldrons(g.shade(-1), 5, .4);
                model.get("armL").box(-3, -4, -2.6, 2, 7, 1, w.torn(3));
                headBone.over(-4, 0, -4.5, 8, 9, 8, .55, m.on(NORTH, 0, 0, "........", "........", ".______.", ".______.", ".______.", ".______.", ".______.", "..____..").side(Paint.DOWN, NOTHING)).over(-4, 7, -4.5, 8, 1, 8, .85, g).box(2, -4, 3.4, 2, 11, 1, w.torn(3));
                helm = true;
                break;
            }
            case "slag": {
                Coat s = Coat.rock(SLAG).ink("h", 0xC8FF6A20), dark = cloth(ramp(0x3A2C28));
                Paint hot = Coat.glow(0xFF6A20, 200);
                legs(4, dark, s, 0).top(dark, dark).sleeves(dark, false);
                both("shin", b -> b.over(-2, -6, -2, 4, 5, 4, .7, s.on(NORTH, 1, 1, "h.", ".h", ".h", "h.")).over(-2, -1, -2, 4, 2, 4, .9, s.shade(1)));
                both("leg", b -> b.over(-2, -5, -2, 4, 4, 4, .55, s));
                chestBone.over(-4, 5, -2, 8, 5, 4, .95, s.on(NORTH, 1, 1, "h.....", ".h..h.", "..hh.h").on(Paint.SOUTH, 1, 1, "..h...", ".h.h..", "h...hh")).box(-4, 4, -2.4, 8, 1, 5, hot).over(-4, 0, -2, 8, 4, 4, .6, s.shade(-1).on(NORTH, 2, 1, "h..h", ".hh."));
                pauldrons(s.shade(1), 6, .5);
                both("arm", b -> b.box(0, 2, -1, 2, 3, 2, 0, 0, -24, s).box(1.4, 1.2, 1.4, 2, 2, 2, 0, 0, -30, s.shade(1)));
                both("fore", b -> b.over(-2, -5, -2, 4, 4, 4, .8, s.on(NORTH, 1, 1, "h.", ".h")));
                hipBone.over(-4, -1, -2, 8, 3, 4, .8, s.shade(-1));
                headBone.over(-4, 3, -4.5, 8, 6, 8, .7, s.on(NORTH, 0, 0, "........", "...h....", "..______", "________", "________", "________").on(NORTH, 0, 2, ".______.", ".______.").on(Paint.SOUTH, 2, 1, "h...", ".h.h", "..h.").side(Paint.DOWN, NOTHING)).over(-4, 0, 0, 8, 4, 4, .6, s.shade(-1)).box(-5, 7, -1, 2, 4, 3, 0, 0, 24, s).box(3, 7, -1, 2, 5, 3, 0, 0, -24, s.shade(1)).box(-1, 9, -3, 2, 2, 5, s.shade(1));
                helm = true;
                break;
            }
            default: {
                Coat q = cloth(QUILT).side(Coat.ROUND, (f, x, y, z, u, v, w, h) -> {
                    int c = f == Paint.EAST || f == Paint.WEST ? z : x;
                    boolean seam = Math.floorMod(c, 3) == 0, tuft = Math.floorMod(y + (Math.floorMod(c, 6) < 3 ? 0 : 2), 4) == 0;
                    return QUILT[seam && tuft ? 1 : seam || tuft ? 2 : 3 + (Coat.pick(c, y, 3, 5) == 0 ? 1 : 0)];
                });
                legs(3, hose, boots, 5).top(q, q).sleeves(q, false).belt(leather(ramp(0x43332C)), 0xC0913F);
                hipBone.over(-4, -3, -2, 8, 5, 4, .5, q.torn(1));
                both("fore", b -> b.over(-2, -5, -2, 4, 2, 4, .45, cloth(ramp(0x7A2F2A))));
                both("hand", b -> b.over(-2, -2, -2, 4, 4, 4, .2, leather(ramp(0x6B4A33)).on(NORTH, 0, 1, "ssss", "1.1.").ink("s", 0xCF9670)));
                hair(hair, 6, "........", "33.3_333", "3______3").headBone.box(0, 8.2, -2, 3, 1, 4, 0, 20, 8, hair.shade(1)).box(-3, 8, 0, 2, 2, 2, 10, 0, 24, hair).box(-1, 4, 3.6, 2, 3, 2, 30, 0, 0, hair);
                // A satchel, and a blanket rolled on top of it.
                Model.Bone p = chestBone.bone("pack", -1, 6, 2.6);
                p.box(-3, -6, -.4, 6, 6, 3, leather(ramp(0x6E4A30)).on(Paint.SOUTH, 2, 2, "b.", "b.").ink("b", 0xC0913F)).box(-4, 0, -.4, 8, 3, 3, cloth(ramp(0x5E6E4A)).on(Paint.SOUTH, 1, 0, "0....0", "0....0", "0....0"));
                chestBone.over(-4, 1, -2, 8, 1, 4, .75, 0, 0, 40, leather(ramp(0x43332C)).open());
            }
        }
        if (!helm && !model.has("tress")) headBone.box(-1.5, 2, 3.4, 3, 3, 2, hair.shade(-1));
    }

    // ---- what we hold

    private Model.Bone held(String hand, String name, Model m) {
        // The smith's things stand on end; a fist points forward, with the edge down.
        Model.Bone b = model.get(hand).bone(name, 0, 0, 0).turned(-90, 0, 90);
        b.hang(name + " ", m);
        for (String at : new String[]{"tip", "heel"}) if (model.marks.containsKey(name + " " + at)) model.marks.put(at + (name.equals("other") ? " 2" : ""), model.marks.get(name + " " + at));
        return b;
    }

    private void arm(String weapon) {
        // With nothing in our hands, for once.
        if (family.equals("none")) return;
        if (family.equals("bow")) {
            bow = new Bow(model, model.get("handL"), model.get("handR"), Coat.wood(ramp(0x8A5A34)), leather(ramp(0x43332C)), cloth(WOOL), 15);
            Model.Bone q = hipBone.bone("quiver", 4.6, 1, 1).turned(24, 0, 0);
            q.box(-1.5, -7, -1.5, 3, 8, 3, leather(ramp(0x6E4A30)));
            for (int i = 0; i < 3; i++) q.box(-1.3 + i * .8, 1, -1.2 + i % 2, 1, 2 + i % 2, 1, cloth(WOOL));
            model.mark("tip", model.get("arrowR"), 0, 0, -19);
            return;
        }
        if (family.equals("candle")) {
            held("handR", "held", com.hoard.engine.arms.LongCandle.model());
            return;
        }
        Model m = Arsenal.of(weapon);
        held("handR", "held", m);
        if (family.equals("knives")) held("handL", "other", m);
        if (family.equals("sword")) model.get("handL").bone("shield", 0, 0, -1).hang("shield ", Arsenal.of("shield"));
    }

    private void stances() {
        limbs.get(footL).readyFront = 3.4f;
        limbs.get(footR).readyFront = -3;
        limbs.get(footR).readyOut = 1.5f;
        limbs.get(footL).readyOut = .7f;
        readyTurn = -20;
        float[] hr = hand(7, -.6, -1.4, 0, -40, 0), hl = hang(-1);
        switch (family) {
            case "great":
                arms(hand(6.6, .6, -3, 8, -34, 0), hand(5, 3.6, -6.4, 16, 50, 0), hand(6, 5, -3.6, 20, 74, 0), hl, hand(-5, 3, -7, 0, 20, 0), hand(-6, 2, -4, 0, 0, 0));
                twoHands("heldR", 0, -4, 0, 1);
                break;
            case "candle":
                // Upright before the chest in both hands, and carefully.
                readyTurn = 0;
                arms(hand(4.6, -1.6, -6, 0, 86, 0), hand(4.6, -1.2, -6.2, 0, 86, 0), hand(4.6, -1.8, -5.6, 0, 82, 0), hand(1.6, 4, -6.2, -40, 20, 60), hand(1.6, 4.4, -6.4, -40, 20, 60), hand(1.6, 3.6, -6, -40, 20, 60));
                twoHands("heldR", 0, 6, 0, 1);
                break;
            case "knives":
                readyTurn = 0;
                arms(hand(6.8, 0, -1.8, 0, -30, 0), hand(5, 3.4, -6.6, 34, 24, 0), hand(6.6, 2, 1, 0, -20, 0));
                break;
            case "staff":
                arms(hand(6.8, 3.4, -4, 0, 86, 0), hand(5.6, 4.6, -6, 6, 58, 0), hand(6.6, 3, -2, 0, 20, 0), hl, hand(-5, 4.6, -6.6, -10, 30, 60), hand(-6, 2, -3, 0, 0, 0));
                break;
            case "bow":
                readyTurn = -34;
                arms(hr, hand(5, 4, -6, 14, 20, 0), hand(7, 2, -1, 0, 0, 0), hand(-7, -.4, -1, 0, 0, 0), hand(-6, 3.6, -6.4, 30, 10, 20), hand(-6.6, 1, -1, 0, 0, 0));
                draw = dial("draw");
                nock = dial("nock");
                break;
            case "none":
                arms(hang(1), hang(1), null);
                break;
            default:
                arms(hr, hand(6, 3.6, -5.4, 14, 46, 0), hand(7, 1.6, 0, 0, 20, 0), hand(-7, 0, -1, 50, 0, 0), hand(-4, 4.6, -7, 22, 0, 0), hand(-6, 3.6, -4, 36, 0, 0));
        }
        block = family.equals("great") ? hand(4, 8, -7.4, 58, 28, 0) : family.equals("staff") ? hand(3.4, 6, -8, 50, 50, 0) : family.equals("knives") ? hand(2, 7.4, -7.6, 40, 50, 0) : null;
    }

    // ---- what we do

    private static final String OFF = " | handL@ -8 4 1 20 0 0";

    /** Back until it strikes, through while it hurts, and home. Each is a pose in words. */
    private void blow(String id, double reach, double wide, String back, String hit, String through) {
        String n = id.equals("dashcut") || id.equals("launch") || id.equals("plunge") ? family + "." + id : id;
        for (Object[] t : TIMES) {
            if (!t[0].equals(id)) continue;
            double a = (Double) t[1], b = (Double) t[2], e = (Double) t[3], step = (Double) t[4], f = -16 * step;
            Act act = new Act(n, a, b, e, reach, wide);
            if (step > 0) act.going(a * .5, b, step);
            String left = step > 0 ? " | footL@ 0 0 " + f + " | footR@ 0 0 0" : "", over = step > 0 ? " | footR@ 0 0 " + f * .2 + " 0 -20" : "", gather = step > 0 ? " | footR@ 0 0 " + f * .86 + " 0 0" : "";
            Clip c = act(act).holds(Math.min(.05, a), .2);
            if (step == 0) c.walking();
            c.key(a, 'o', back).key(a + (b - a) * .5, 'i', hit + left).key(b, 'l', through + over).key(b + .07, 'o', through).key(b + (e - b) * .5, 's', through + gather);
            return;
        }
        throw new IllegalArgumentException(id);
    }

    private void moves() {
        String shield = " | handL@ -5 4.6 -6.4 40 0 0";
        switch (family) {
            case "great":
                blow("great.1", 4.2, 160, "chest 5 -52 -5 | hip 0 -22 0 | hip+ 1.2 -2 2.4 | head 0 50 0 | handR@ 6.5 8 1 -84 10 80", "chest -4 0 2 | hip -3 4 0 | hip+ 0 -2 -2.4 | head 5 0 0 | handR@ 4 5.6 -9.4 -10 0 90", "chest -4 58 7 | hip -2 30 0 | hip+ -1.4 -2 -3 | head 4 -48 0 | handR@ -4 6 -8 80 2 94");
                blow("great.2", 4.2, 160, "chest -3 58 6 | hip 0 28 0 | hip+ -1.4 -2.4 1.6 | head 2 -48 0 | handR@ -4 5 -7.6 96 -6 100", "chest -2 0 -2 | hip -3 0 0 | hip+ 0 -2 -2.2 | head 3 0 0 | handR@ 4 6 -9.4 6 4 88", "chest 5 -50 -6 | hip 0 -20 0 | hip+ 1.4 -1.4 -2 | head -2 44 0 | handR@ 7.5 9.4 -1 -86 26 80");
                blow("great.3", 4.4, 36, "chest 20 -8 0 | hip 7 -4 0 | hip+ 0 1.4 3 | head -16 10 0 | handR@ 4 16.6 0 0 144 0", "chest -4 0 0 | hip -5 0 0 | hip+ 0 -1.4 -3 | head 6 0 0 | handR@ 2 10 -10.4 0 40 0", "chest -18 3 0 | hip -9 0 0 | hip+ 0 -4.6 -3.8 | head 18 0 0 | handR@ 1.5 2.4 -10.4 2 -18 0");
                blow("great.heavy", 4.6, 36, "chest 24 -8 0 | hip 9 -4 0 | hip+ 0 1.6 3.6 | head -18 10 0 | handR@ 4 17 1 0 158 0", "chest -4 0 0 | hip -5 0 0 | hip+ 0 -1.4 -3 | head 6 0 0 | handR@ 2 10 -10.4 0 40 0", "chest -21 3 0 | hip -10 0 0 | hip+ 0 -5.6 -4 | head 20 0 0 | handR@ 1.5 2 -10.4 2 -20 0");
                // Round for as long as it is held: one turn, and it can be begun again where it ends.
                act(new Act("great.whirl", .02, .44, .90, 4.3, 360)).holds(.05, .2)
                        .key(.02, 'l', "chest -3 -16 4 | hip+ 0 -2.4 0 | handR@ 4 6.4 -9.4 -30 0 90 | footL@ -1 0 0 | footR@ 1 0 0")
                        .key(.46, 'l', "chest -3 -16 4 | hip 0 360 0 | hip+ 0 -2.4 0 | handR@ 4 6.4 -9.4 -30 0 90 | footL@ -1 0 0 360 0 | footR@ 1 0 0 360 0")
                        .key(.6, 'o', "chest -3 50 6 | hip 0 380 0 | head 2 -46 0 | handR@ -4 6 -8.4 70 0 90 | footR@ 1 0 0 360 -20").key(.9, 's', "chest 0 0 0 | hip 0 360 0 | hip+ 0 0 0 | head 0 0 0 | footL@ 0 0 0 360 0 | footR@ 0 0 0 360 0 | handR~ 0 0 0 0 0 0");
                break;
            case "knives": {
                String r1 = "chest 4 -34 -3 | hip 0 -14 0 | head 0 30 0 | hip+ .6 -.6 1.4 | handR@ 8.6 8 -1 -80 10 80", r2 = "chest -5 30 4 | hip -3 14 0 | head 3 -26 0 | hip+ -.4 -1.4 -2 | handR@ -4.6 5 -7.6 84 -6 90";
                blow("knives.1", 2.8, 100, r1, "chest -2 0 0 | hip+ 0 -1 -1.6 | handR@ 2.6 7 -10 0 0 90", r2);
                blow("knives.2", 2.8, 100, flip(r1), "chest -2 0 0 | hip+ 0 -1 -1.6 | handL@ -2.6 7 -10 0 0 -90", flip(r2));
                blow("knives.3", 2.8, 70, "chest -10 14 0 | hip -4 6 0 | head 8 -10 0 | hip+ 0 -3 0 | handR@ 4 0 -5 10 -50 0", "chest -2 0 0 | hip+ 0 -1 -2 | handR@ 3 5 -10.4 6 0 0", "chest 12 -12 -4 | hip 4 -4 0 | head -8 10 0 | hip+ 0 1 -2 | handR@ 5 15 -5 -10 84 0 | handL@ -6 3 -1 -10 0 0");
                blow("knives.4", 2.8, 70, "chest 10 16 4 | hip 2 6 0 | head -8 -14 0 | hip+ 0 .6 1 | handL@ -5.6 14 1 8 120 0", "chest -2 0 0 | hip+ 0 -1 -2 | handL@ -3 9 -10 -6 20 0", "chest -16 -14 -4 | hip -7 -6 0 | head 14 12 0 | hip+ 0 -3 -2.6 | handL@ 1 0 -8 -30 -60 0 | handR@ 6.6 5 1 0 0 0");
                blow("knives.5", 3, 170, "chest -6 0 0 | hip -3 0 0 | hip+ 0 -2 1.4 | head 6 0 0 | handR@ -4 6 -7 96 0 90 | handL@ 4 7 -6 -96 0 -90", "chest 0 0 0 | hip+ 0 -1.6 -2.4 | handR@ 4 7 -10 0 4 90 | handL@ -4 7 -10 0 4 -90", "chest 14 0 0 | hip 5 0 0 | hip+ 0 -.6 -3 | head -8 0 0 | handR@ 11 8 -1 -84 14 90 | handL@ -11 8 -1 84 14 -90");
                blow("knives.heavy", 3.4, 40, "chest 10 0 0 | hip 0 0 0 | hip+ 0 -3 3 | head -6 0 0 | handR@ 6.6 5 5 0 6 90 | handL@ -6.6 5 5 0 6 -90", "chest -12 0 0 | hip -8 0 0 | hip+ 0 -1.4 -4 | head 14 0 0 | handR@ 3 7 -9.6 0 4 90 | handL@ -3 7 -9.6 0 4 -90", "chest -20 0 0 | hip -12 0 0 | hip+ 0 -2.8 -5.4 | head 24 0 0 | handR@ 1.6 8 -10.8 4 4 90 | handL@ -1.6 8 -10.8 -4 4 -90");
                blow("knives.open", 3.2, 40, "chest 12 -20 0 | hip 0 -8 0 | hip+ 0 0 1.6 | head -10 18 0 | handR@ 5 15 0 -4 130 0 | handL@ -4 5 -8 -10 10 0", "chest -8 6 0 | hip+ 0 -2 -3 | handR@ 1.6 9 -10.4 0 10 0", "chest -18 10 0 | hip -9 6 0 | hip+ 0 -4 -4 | head 16 -10 0 | handR@ 1 3 -9.6 0 -56 0 | handL@ -5 5 -6 0 20 0");
                break;
            }
            case "staff": {
                String b1 = "chest 6 -30 0 | hip 0 -12 0 | hip+ .4 0 1.4 | head -4 28 0 | handR@ 7.6 9.6 1 -16 88 -20 | handL@ -5 7 -7 -10 20 60";
                blow("staff.1", 40, 10, b1, "chest -3 10 0 | hip+ 0 -.6 -1.6 | handR@ 4 7.6 -9.6 8 24 0" + OFF, "chest -7 22 2 | hip -3 8 0 | hip+ 0 -1 -2.4 | head 6 -18 0 | handR@ 2 6.4 -10.4 18 2 0" + OFF);
                blow("staff.2", 40, 10, "chest 2 32 3 | hip 0 12 0 | hip+ -.4 -.4 1.2 | head 0 -28 0 | handR@ -2.6 9 -6 60 70 40 | handL@ -7 3 0 0 0 0", "chest -3 0 0 | hip+ 0 -.6 -1.6 | handR@ 4 8 -9.6 10 24 0", "chest -4 -14 -2 | hip -3 -4 0 | hip+ 0 -1 -2.2 | head 3 12 0 | handR@ 6.4 7 -9.4 -10 2 0 | handL@ -5 6 -6 0 20 60");
                blow("staff.3", 40, 14, "chest 18 -10 0 | hip 6 -4 0 | hip+ 0 1 2.6 | head -14 10 0 | handR@ 3.4 16 -1 0 116 0 | handL@ -3.6 13 -2 0 60 0", "chest -4 0 0 | hip+ 0 -1.4 -2.4 | handR@ 2.4 11 -10 0 40 0 | handL@ -3 9 -9 0 20 0", "chest -16 4 0 | hip -8 0 0 | hip+ 0 -3.4 -3.6 | head 16 0 0 | handR@ 2 6 -11 0 4 0 | handL@ -4 6 -8.4 10 20 0");
                act(new Act("staff.beam", .10, .12, 1.2, 22, 6)).walking().holds(.06, .2).key(.1, 'o', "chest -4 16 0 | hip+ 0 -1.8 1 | head 3 -14 0 | handR@ 3 7.4 -9.6 14 2 0 | handL@ -2 6 -7 -20 0 0").key(.5, "handR@ 3 7.1 -9.2 14 1 0").key(.9, "handR@ 3 7.5 -9.5 14 3 0");
                blow("staff.shove", 3.2, 90, "chest 6 0 0 | hip+ 0 -1.6 2 | handR@ 4 7 -3 60 60 0 | handL@ -4 5 -3 -40 10 0", "chest -4 0 0 | hip+ 0 -1.6 -2 | handR@ 4 8 -8.6 76 40 0 | handL@ -4 5 -8.6 -40 10 0", "chest -14 0 0 | hip -7 0 0 | hip+ 0 -2.6 -4 | head 13 0 0 | handR@ 4 8 -10.6 84 30 0 | handL@ -4 5 -10.6 -40 10 0");
                break;
            }
            case "bow": {
                String drawn = "chest 4 -46 0 | hip 0 -8 0 | hip+ 0 -.4 .8 | head -2 42 5 | handR@ 5 9.6 -2.6 64 0 0 | handL@ -9.6 9.6 -8 64 0 0";
                for (String n : new String[]{"bow.loose", "bow.perfect"}) {
                    boolean best = n.endsWith("t");
                    act(new Act(n, .02, .06, .52, 90, 3)).walking().holds(.02, .2).key(.001, 'l', drawn + " | #draw 1 | #nock 1").key(.02, 'l', "#draw 1 | #nock 1").key(.025, 'l', "#draw 0 | #nock 0")
                            .key(.1, 'o', "chest " + (best ? "7 -56" : "3 -52") + " 0 | head -2 46 3 | handR@ " + (best ? "9.6 11 4" : "8 10.4 1.6") + " 50 20 0 | handL@ -10 " + (best ? "8" : "9") + " -8 68 " + (best ? -30 : -16) + " 0")
                            .key(.3, 's', "chest 1 -40 0 | head 0 36 0 | handR@ 7 7 0 30 0 0 | handL@ -9 7 -7 50 0 0");
                }
                blow("bow.stave", 2.9, 120, "chest 4 34 3 | hip 0 14 0 | hip+ -.6 -1 1.6 | head 0 -30 0 | handL@ -9 9 1 80 20 0", "chest -3 0 0 | hip+ 0 -1.4 -2 | handL@ -4 7 -9.6 0 10 0", "chest -6 -36 -4 | hip -3 -14 0 | hip+ .4 -1.6 -2.6 | head 4 32 0 | handL@ 3 6 -8 -80 0 0");
                break;
            }
            default: {
                String over = "chest 6 -28 -4 | hip 1 -12 0 | hip+ .6 -.6 1.8 | head -4 26 0 | handR@ 7.4 13 1.6 -6 120 -24" + shield;
                blow("sword.1", 3.4, 100, over, "chest -5 12 3 | hip -3 6 0 | hip+ 0 -1.4 -2.2 | head 5 -10 0 | handR@ 2 6.4 -10 14 4 -40 | handL@ -7 5 -4 50 0 0", "chest -11 38 6 | hip -5 18 0 | hip+ -.4 -2 -2.8 | head 8 -32 0 | handR@ -5 1 -7 70 -32 -50" + OFF);
                blow("sword.2", 3.4, 100, "chest -6 36 5 | hip -2 16 0 | hip+ -.6 -2 .8 | head 4 -32 0 | handR@ -5 1.6 -7 86 -22 100 | handL@ -7.6 6 -2 60 0 0", "chest -1 -6 -2 | hip -2 -2 0 | hip+ .3 -1.2 -2 | head 1 5 0 | handR@ 4 6.6 -10 -4 10 80 | handL@ -5 5 -7 20 0 0", "chest 7 -36 -6 | hip 1 -14 0 | hip+ .8 -.6 -2 | head -5 32 0 | handR@ 9.4 12 -3 -74 42 70 | handL@ -3 5 -7.6 16 0 0");
                blow("sword.3", 3.7, 40, "chest 18 -14 0 | hip 6 -6 0 | hip+ 0 1.4 3 | head -14 14 0 | handR@ 4.6 16.4 0 0 138 0 | handL@ -5 8 -7 30 20 0", "chest -4 2 0 | hip -4 0 0 | hip+ 0 -1.4 -3 | head 5 0 0 | handR@ 3 9 -10.4 0 30 0" + OFF, "chest -18 8 0 | hip -9 4 0 | hip+ 0 -4 -4 | head 18 -8 0 | handR@ 2 2 -10 4 -36 0" + OFF);
                blow("sword.heavy", 3.8, 170, "chest 6 -58 -6 | hip 0 -24 0 | hip+ 1.2 -1.8 2.8 | head 0 54 0 | handR@ 9 7.6 4 -92 10 80" + shield, "chest -3 2 2 | hip -3 4 0 | hip+ 0 -2 -2.6 | head 3 0 0 | handR@ 4 7 -10 -6 0 90 | handL@ -8 5 0 60 0 0", "chest -6 60 8 | hip -4 30 0 | hip+ -1.4 -2.6 -3.4 | head 6 -52 0 | handR@ -5.4 7 -7.6 100 4 94" + OFF);
                for (String n : new String[]{"sword.thrust", "sword.riposte"})
                    blow(n, 5, 20, "chest 2 -48 0 | hip 0 -22 0 | hip+ .8 -2.4 3.2 | head -2 46 0 | handR@ 7 8.6 5 44 2 80 | handL@ -3 6 -8 34 0 0", "chest -7 6 0 | hip -5 4 0 | hip+ 0 -2.8 -3.8 | head 8 -6 0 | handR@ 3.6 8.8 -9.6 -10 2 90 | handL@ -7 5 -2 60 0 0", "chest -13 28 0 | hip -8 14 0 | hip+ 0 -3.6 -5.4 | head 13 -26 0 | handR@ 1.6 9 -11.4 -38 1 90" + OFF);
                blow("sword.throw", 18, 20, "chest 2 44 4 | hip 0 18 0 | hip+ -.4 -1 1.6 | head 0 -40 0 | handL@ 1 6.4 -7 -70 0 0", "chest -2 0 0 | hip+ 0 -1 -2 | handL@ -4 7.6 -9.6 0 0 0", "chest -4 -34 -3 | hip -2 -12 0 | hip+ .4 -1.4 -2.4 | head 3 30 0 | handL@ -10 8 -4 70 0 20");
                act(new Act("shoulder", .01, .25, .5, 1.6, 90)).walking().holds(.05, .15).key(.06, 'o', "chest -16 -30 0 | hip -8 -10 0 | hip+ 0 -3 -3 | head 14 34 0 | handL@ -3 5.6 -8 20 0 0 | handR@ 7 4 3 0 20 0").key(.3, "chest -18 -34 0");
            }
        }
        if (family.equals("sword") || family.equals("great") || family.equals("knives")) {
            blow("dashcut", 4, 180, "chest -8 -50 -4 | hip -8 -20 0 | hip+ 0 -3 1 | head 10 48 0 | handR@ 7 5 3 -80 -4 84", "chest -10 4 0 | hip -8 0 0 | hip+ 0 -3.6 -2 | head 14 0 0 | handR@ 4 5.4 -10 -4 0 90", "chest -6 60 6 | hip -4 28 0 | hip+ -1 -3 -2 | head 8 -50 0 | handR@ -5 7 -7.6 100 10 94");
            blow("launch", 4, 60, "chest -20 -14 0 | hip -10 -6 0 | hip+ 0 -5 0 | head 20 12 0 | handR@ 5 .6 -5 0 -60 0", "chest -4 0 0 | hip+ 0 -1 -2 | handR@ 3 6 -11 0 0 0", "chest 18 -8 0 | hip 7 0 0 | hip+ 0 2 -2 | head -10 6 0 | handR@ 3.6 17 -4 0 100 0");
            act(new Act(family + ".plunge", .5, .62, 1.3, 3, 360)).holds(.08, .25)
                    .key(.2, 'o', "chest 16 0 0 | hip 8 0 0 | head -10 0 0 | handR@ 2.4 17 -3 0 70 0 | footR@ 0 5 5 0 -40 | footL@ 0 7 -3 0 -20")
                    .key(.5, 'i', "chest -16 0 0 | hip -10 0 0 | hip+ 0 -4 0 | head 16 0 0 | handR@ 1 7 -8 0 -66 0 | footR@ 0 0 5 0 -20 | footL@ 0 0 -4 0 0").key(.58, 'l', "chest -22 0 0 | hip+ 0 -6 0 | handR@ 1 5.6 -8 0 -68 0").key(.95, 's', "chest -18 0 0 | hip+ 0 -5 0");
        }
        act(new Act("cast", .12, .2, .6, 20, 10)).walking().holds(.05, .2).key(.12, 'o', "chest 4 26 0 | hip+ 0 0 1 | head 0 -22 0 | handL@ -6 8 1 -30 60 0").key(.2, 'i', "chest -8 -14 0 | hip+ 0 -1.4 -2.4 | head 6 12 0 | handL@ -3.6 9 -10.6 0 30 0").key(.38, 's', "handL@ -3.8 8.8 -10 0 40 0 | chest -6 -10 0");
        act(new Act("starfall", 1.4, 1.7, 2.3, 20, 360)).holds(.12, .3).key(.5, 's', "chest -10 0 0 | hip+ 0 -3 0 | head -6 0 0 | handL@ -2 2 -7 -30 0 0 | handR@ 3 3 -7 20 30 0").key(1.2, "chest 14 0 0 | hip 4 0 0 | hip+ 0 1.6 0 | head 24 0 0 | handL@ -5 17 -2 0 90 0 | handR@ 5 17 -2 0 90 0").key(1.4, "chest 18 0 0 | hip+ 0 2 0 | head 28 0 0").key(1.52, 'i', "chest -18 0 0 | hip -8 0 0 | hip+ 0 -4.6 -1 | head 14 0 0 | handL@ -5 4 -9 0 -30 0 | handR@ 5 4 -9 0 -30 0").key(1.9, 's', "chest -14 0 0 | hip+ 0 -4 -1");
    }

    /** The same pose with left for right. */
    private static String flip(String pose) {
        StringBuilder b = new StringBuilder();
        for (String part : pose.split("\\|")) {
            String[] w = part.trim().split(" ");
            String n = w[0];
            boolean hand = n.startsWith("hand"), move = n.endsWith("+");
            if (n.length() > 1 && (hand || n.startsWith("foot"))) n = n.substring(0, 4) + (n.charAt(4) == 'R' ? 'L' : 'R') + n.substring(5);
            b.append(b.length() > 0 ? " | " : "").append(n);
            for (int i = 1; i < w.length; i++) {
                boolean turn = hand ? i == 1 || i == 4 || i == 6 : move ? i == 1 : i != 1;
                double v = Double.parseDouble(w[i]);
                b.append(' ').append(turn ? -v : v);
            }
        }
        return b.toString();
    }

    private static final float[] DRAWN = {5, 9.6f, -2.6f}, OUT = {-9.6f, 9.6f, -8}, UP = {-1.6f, 7.4f, -9}, ASIDE = {7.4f, 6, 0};

    @Override
    protected void live(Pose p, Motion m, State s) {
        super.live(p, m, s);
        float g = m.guard * (1 - s.rooted), a = m.aim * (1 - s.rooted);
        if (g > 0) {
            move(p, hip, 0, -1.6 * g, .6 * g);
            turn(p, chest, -3 * g, -10 * g, 0);
            if (block != null) aim(s, handR, block, g, block[3], block[4], block[5]);
            else {
                aim(s, handL, UP, g, 26, 0, 0);
                aim(s, handR, ASIDE, g, 10, 30, 0);
            }
        }
        if (a > 0 && bow != null) {
            turn(p, chest, 4 * a, -12 * a, 0);
            aim(s, handR, DRAWN, a, 64, 0, 0);
            aim(s, handL, OUT, a, 64, 0, 0);
        }
    }

    @Override
    protected void after(Pose p, Motion m, State s) {
        super.after(p, m, s);
        if (bow == null) return;
        float d = Math.max(s.dial(draw), m.act == null ? Ease.over(m.aim, .3f, .6f) : 0);
        bow.bend(p, limbs.get(handR).c, d, s.dial(nock) > .5f || m.act == null && m.aim > .1f, s.point);
    }
}
