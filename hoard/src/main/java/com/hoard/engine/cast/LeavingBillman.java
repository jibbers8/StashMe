package com.hoard.engine.cast;

import com.hoard.engine.model.Coat;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Paint;

/** Somebody else's soldier once. He has turned the coat inside out, so that it is nobody's: pale lining, all its seams showing, and the old red only where the cuffs are folded back. The hook is for getting a better man off his feet. */
public final class LeavingBillman extends Soldier {
    static final int[] RED = Coat.ramp(0x8E3F24), LINING = Coat.ramp(0xB59C72, .95);

    public LeavingBillman() {
        this("leaving billman", 0xB98A66, 0x5A4A2E, 0x3A2A20, true, 0, true, false);
    }

    /** One of them by name, with a face of his own. home: among his own people, where nobody needs to cover it. */
    LeavingBillman(String name, int flesh, int eye, int hair, boolean old, int beard, boolean hat, boolean home) {
        super(name);
        restless = 1.6f;
        hunch = 7;
        readyHunch = 13;
        runHunch = 24;
        runSpeed = 5.4f;
        wears(this, 11);
        face(flesh, eye, hair, old, beard);
        if (home) lowered(this, RED, hair, !hat);
        else scarf(this, RED);
        // A hat that was good enough for the other army.
        Coat felt = Coat.leather(Coat.ramp(0x4A3A30));
        if (hat) headBone.over(-4, 6, -4.5, 8, 3, 8, .4, felt).box(-6.5, 5.8, -6.5, 13, 1, 12, 6, 0, -5, felt.shade(-1).torn(1)).box(3.6, 6.4, -3, 1, 5, 2, 0, 0, -16, Coat.cloth(Coat.ramp(0x7A8A4A)));
        // One shoulder of a good suit of armour. It did not say whose.
        pad(-1).over(-2.5, -.5, -2.5, 5, 3, 5, .6, 0, 0, 8, Coat.plate(STEEL).patches(4, true, Coat.flat(Coat.ramp(0x83492C))));
        if (home) {
            // For his supper: a wooden spoon, and a bowl that has been sat on.
            Coat wood = Coat.wood(Coat.ramp(0xD2AE78)), dark = Coat.wood(Coat.ramp(0x6B4E30));
            spoon = model.get("handR").bone("spoon", 0, 0, 0).box(-.5, -1, -8, 1, 1, 10, wood).box(-1.5, -1.5, -11, 3, 2, 3, wood);
            bowl = hipBone.bone("bowl", -1, 2.6, -8.5).box(-3, -1, -6, 6, 1, 6, dark).box(-3.5, 0, -6.5, 7, 2, 1, dark).box(-3.5, 0, -.5, 7, 2, 1, dark).box(-3.5, 0, -5.5, 1, 2, 5, dark).box(2.5, 0, -5.5, 1, 2, 5, dark).box(-2.5, .9, -5.5, 5, 0, 5, Coat.flat(Coat.ramp(0xB98A4A)));
        }
        Coat iron = Coat.plate(Coat.ramp(0x777C82)).patches(7, true, Coat.flat(Coat.ramp(0x7A4A30))).ink("e", 0xD8DEE0);
        Model.Bone s = shaft(18, 15, Coat.shaft(Coat.ramp(0x8A6A48)));
        if (home) bill = s;
        // Hook below, edge above, a spike for the rest.
        s.cut(-.5, -4, -29, 1, iron, "      eee   ", "    ee....  ", "ee....1...  ", "  ee......1.", "   .  ......", "  e.    ..  ", "  ee.       ", "   eee      ");
        model.mark("tip", s, 0, 0, -28).mark("root", s, 0, 0, -12);
        poled(8);
        hangSkirts(11);
        dangle("scarf", 0, -6, 0, 40, 4, 280, 80);
        sized(1.9, 0);
        chop(.66, 1.35, 3, 1, 4, .9);
        thrust(.56, 1.2, 3.6, 1, 1.2);
        hook(.74, 1.45, 3.4);
        cheer();
    }

    private Model.Bone bill, spoon, bowl;

    @Override
    protected void after(com.hoard.engine.model.Pose p, Motion m, State s) {
        super.after(p, m, s);
        if (bill == null) return;
        // Nobody eats with a billhook.
        boolean eats = m.mood == Motion.EAT;
        if (eats) Orla.hide(p, bill.index);
        else {
            Orla.hide(p, spoon.index);
            Orla.hide(p, bowl.index);
        }
    }

    /** Out past somebody's knee, and home again with him. */
    private void hook(double at, double end, double reach) {
        double a = at;
        act(new Act("hook", a, a + .16, end, reach, 70).going(a * .4, a * .85, .5))
                .key(a * .42, "chest -6 -16 0 | hip 0 -8 0 | hip+ 0 -1.6 -1 | head 4 14 0 | handR@ 4 6 -9 4 -10 60")
                .key(a * .86, "chest -16 -10 -6 | hip -8 -6 0 | hip+ 1 -3.4 -3.4 | head 14 8 4 | handR@ 4.4 4 -11.4 -12 -24 90 | footL@ 0 0 -9")
                .key(a + .03, 'i', "chest 6 -30 0 | hip 2 -14 0 | hip+ .6 -2 2 | head -4 26 0 | handR@ 7 4 -1 30 -18 90 | footL@ 0 0 -4")
                .key(a + .16, 'o', "chest 12 -44 0 | hip 4 -20 0 | hip+ .8 -1.6 3.6 | head -9 40 0 | handR@ 7.4 4.6 3 46 -14 90 | footL@ 0 0 -2")
                .key(a + .42, 's', "chest 8 -34 0 | hip 2 -14 0 | hip+ .6 -1.2 2.4 | head -6 30 0 | handR@ 7 4 0 36 0 70");
    }

    static void wears(Soldier o, int down) {
        Coat lining = Coat.cloth(LINING), red = Coat.cloth(RED), hose = Coat.leather(Coat.ramp(0x54443A)), glove = Coat.leather(Coat.ramp(0x6A4E38));
        Coat coat = lining.ink("rk", RED[3], 0x5A4630).on(Paint.NORTH, 0, 0, "rr.kk.rrr", "rr.kk..rr", ".r.k...r.", "..kk.....", "...k..k..", "..kk.....", "...k.....", "..kk..k..", "...k.....", "..kk.....").on(Paint.SOUTH, 0, 1, "....k....", "..k.k....", "....k..k.", "....k....", ".k..k....", "....k....", "....k..k.");
        o.dress(hose, Coat.leather(DARK), 5, coat, lining.ink("k", 0x5A4630).on(Coat.ROUND, 1, 2, "k", "k", "k", "k"), glove, down);
        // Cuffs folded back, and there is the colour it used to be.
        o.both("fore", b -> b.over(-1.5, -3.4, -1.5, 3, 3, 3, .7, red));
        o.hipBone.over(-4, 1, -2.5, 8, 2, 5, .65, Coat.leather(DARK).ink("b", 0xA9AEB0).on(Paint.NORTH, 2, 0, "bb", "bb"));
        o.hipBone.box(-5.6, -2, -1.5, 2, 4, 3, Coat.leather(LEATHER)).box(-5.8, 0, -1.7, 2, 1, 3, Coat.leather(DARK));
        o.model.get("skirt").box(-4, -down - .2, -.8, 2, down, 1, red.torn(1)).box(-.5, -down + 1, -.8, 1, down - 1, 1, Coat.flat(Coat.ramp(0x5A4630)));
    }

    /** Round the neck, by one's own fire, and whatever hair there is. */
    static void lowered(Soldier o, int[] red, int hair, boolean bare) {
        Coat c = Coat.cloth(red), h = Coat.fur(Coat.ramp(hair, .8));
        o.chestBone.over(-3.5, 8.6, -3, 7, 3, 6, .5, c);
        Model.Bone end = o.headBone.bone("scarf", 2.5, -1, 3.4);
        end.box(-1.5, -6, -.5, 3, 6, 1, c.torn(2));
        if (bare) o.headBone.over(-4, 5, -4.5, 8, 3, 8, .4, h.on(Paint.NORTH, 0, 0, "33333333", "3______3", "________").side(Paint.DOWN, NOTHING)).box(-2, 8, -1, 4, 1, 4, 0, 18, 6, h.shade(1));
    }

    /** Up over the nose: none of them cares to be known. */
    static void scarf(Soldier o, int[] red) {
        Coat c = Coat.cloth(red);
        o.headBone.over(-4, -.6, -4.5, 8, 4, 8, .7, c.on(Paint.NORTH, 0, 0, "........", ".1..1...", "..1..1..", "1...1..1"));
        Model.Bone end = o.headBone.bone("scarf", 2.5, 1, 4.2);
        end.box(-1.5, -7, -.5, 3, 7, 1, c.torn(2));
    }
}
