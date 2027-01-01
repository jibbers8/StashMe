package com.hoard.engine.cast;

import com.hoard.engine.model.Coat;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Paint;
import com.hoard.engine.model.Pose;

/** Rank and file, whoever pays them: one frame, what is buttoned over it, and the few things a soldier is taught to do with what he was given. */
abstract class Soldier extends Plated {
    /** What is sewn on them, five or so pixels across: k the charge, s its second colour. */
    static final String[] CANDLE = {"...s...", "..sks..", "..sks..", "...s...", "..kkk..", "..kkk..", "..kkk..", "..kkk..", ".kkkkk."},
            HAMMER = {".kkkkk.", ".kkkkk.", ".kkkkk.", "...k...", "...k...", "...k...", "...k...", "..sss..", ".sssss."},
            EEL = {"..kkkk.", ".kk.ks.", ".kk....", "..kk...", "...kk..", "....kk.", ".k..kk.", ".kkkk..", "..kk..."};
    /** How far up in front the shield comes when he means it. */
    private static final float[] UP = {-1.8f, 7.5f, -9}, BACK = {7.5f, 7, 1};
    /** Whether the left arm has a shield on it. */
    private boolean shield;

    protected Soldier(String name) {
        super(name);
        restless = .7f;
        readyHunch = 7;
        walkSpeed = 1.5f;
        runSpeed = 4.8f;
        joints(13, 2.6, 2.6, 6, 8.5, 5.4, 5.4, 11, -.4);
    }

    /** Legs, a coat with skirts so far down, its sleeves, and what is on the hands. */
    protected void dress(Coat hose, Coat boots, int high, Coat coat, Coat sleeve, Coat hand, int down) {
        hipBone.box(-4, -1.5, -2.5, 8, 5, 5, hose);
        both("leg", b -> b.box(-2, -5.5, -2, 4, 6, 4, hose));
        both("shin", b -> b.box(-2, -5, -2, 4, 6, 4, hose.shade(-1)).over(-2, -5.5, -2, 4, high, 4, .4, boots).over(-2, high - 6.5, -2, 4, 1, 4, .6, boots.shade(1)));
        both("foot", b -> b.box(-2, -1.5, -4, 4, 3, 6, boots).over(-2, -1.5, -4, 4, 1, 6, .2, boots.shade(-2)));
        chestBone.box(-4.5, 0, -2.5, 9, 10, 5, coat);
        skirts(coat, 9, 5, down);
        both("arm", b -> b.box(-2, -5, -2, 4, 7, 4, sleeve));
        both("fore", b -> b.box(-1.5, -4.8, -1.5, 3, 5, 3, sleeve.shade(-1)).over(-1.5, -5, -1.5, 3, 3, 3, .45, hand.shade(-1)));
        both("hand", b -> b.box(-1.5, -1.5, -1.5, 3, 3, 3, hand.on(Paint.NORTH, 0, 0, "...", "1.1", "1.1")));
    }

    /** A head with somebody in it. beard: how far down, or 0. */
    protected void face(int flesh, int eye, int hair, boolean old, int beard) {
        Coat skin = Coat.skin(Coat.ramp(flesh, .7)).ink("wek", 0xEDE6D6, eye, 0x2A1714), h = Coat.fur(Coat.ramp(hair, .8));
        headBone.box(-4, 0, -4.5, 8, 8, 8, skin.on(Paint.NORTH, 0, 0, "........", "........", old ? ".0....0." : "........", ".we..ew.", old ? ".0....0." : "........", old ? "1......1" : "........", "..kkkk..", "........"));
        headBone.box(-1, 2.2, -5.4, 2, 3, 1, skin.shade(1));
        headBone.box(-3.4, 5, -4.9, 3, 1, 1, h).box(.4, 5, -4.9, 3, 1, 1, h);
        headBone.over(-4, 1, .5, 8, 6, 3, .35, h);
        Model.Bone jaw = headBone.bone("jaw", 0, 1.2, .5).joined();
        jaw.box(-2.5, -1.8, -5.4, 5, 2, 3, skin.shade(-1));
        if (beard > 0) jaw.over(-3, -beard, -5.4, 6, beard, 3, .3, h.torn(2)).over(-3.5, -1, -5, 7, 3, 5, .25, h.on(Paint.NORTH, 1, 0, "____", ".00."));
        model.mark("eyes", headBone, 0, 4, -5).mark("mouth", headBone, 0, 1, -5.5);
    }

    /** A shaft along the right hand, so far before the fist and so far behind it. Named bladeR. */
    protected Model.Bone shaft(int before, int behind, Coat wood) {
        return model.get("handR").bone("blade", 0, 0, 0).box(-.5, -.5, -before, 1, 1, before + behind, wood);
    }

    /** A pole in both hands, ready across the body. */
    protected void poled(double half) {
        ready();
        legs(4, 2);
        stance(1, half);
        readyTurn = -30;
    }

    /** One hand for what he strikes with and the other for what he stands behind. */
    protected void shielded() {
        shield = true;
        ready();
        legs(4, 2);
        readyTurn = -24;
        limbs.get(footL).readyFront = 3.5f;
        limbs.get(footR).readyFront = -3;
        limbs.get(footR).readyOut = 1.5f;
        limbs.get(footL).readyOut = .7f;
        arms(hand(6.8, -1.6, -2, 0, 62, 0), hand(7.4, 6, -2, 8, 24, 0), hand(7.2, 4, -1, 0, 50, 0), hand(-6.8, .4, -2, 50, 0, 0), hand(-4, 5, -7.5, 24, 0, 0), hand(-6, 4, -6, 30, 0, 0));
    }

    /** The point, over the rim: shown above his ear for as long as he draws it back. */
    protected void stab(double at, double end, double reach, double step) {
        double a = at, f = -16 * step;
        act(new Act("stab", a, a + .13, end, reach, 26).going(a - .15, a + .07, step))
                .key(a * .45, "chest 4 -24 0 | hip 0 -10 0 | hip+ .5 -.6 2 | head -4 24 0 | handR@ 8.6 12 2 8 4 0 | handL@ -3.4 5.6 -8 22 0 0")
                .key(a * .8, "chest 8 -36 0 | hip 0 -14 0 | hip+ .8 -1.2 3 | head -8 36 0 | handR@ 8 13.4 4.4 14 -4 0 | handL@ -3 6 -8 28 0 0 | footL@ 0 1 -2")
                .key(a + .02, 'i', "chest -10 20 0 | hip -6 10 0 | hip+ 0 -2 -3.6 | head 11 -18 0 | handR@ 3.4 10 -10 -18 -10 0 | handL@ -7.4 5 -2 60 0 0 | footL@ 0 0 " + f + " | footR@ 0 0 0 0 -24")
                .key(a + .13, 'o', "chest -12 24 0 | hip -7 12 0 | hip+ 0 -2.4 -4.2 | head 12 -22 0 | handR@ 3 9.6 -10.6 -22 -12 0 | footR@ 0 0 " + f * .3 + " 0 -24")
                .key(a + .4, 's', "chest -7 10 0 | hip -4 6 0 | hip+ 0 -1.6 -2 | head 8 -8 0 | handR@ 5.4 8 -7 -8 0 0 | handL@ -5 5 -6 36 0 0 | footR@ 0 0 " + f * .85 + " 0 0");
    }

    /** All of him behind it, edge first. */
    protected void bash(double at, double end, double reach, double step) {
        double a = at, f = -16 * step;
        act(new Act("bash", a, a + .15, end, reach, 60).going(a - .12, a + .14, step))
                .key(a * .42, "chest 6 16 0 | hip 0 8 0 | hip+ 0 -1.4 3 | head -6 -14 0 | handL@ -5 6 -5 30 -8 0 | handR@ 8 3 2 -10 40 0 | footL@ 0 0 2")
                .key(a * .8, "chest 12 30 0 | hip 0 14 0 | hip+ 0 -2.6 4.4 | head -10 -26 0 | handL@ -6 5.4 -3.4 44 -14 0 | handR@ 8 2 4 -20 50 0 | footR@ 0 1 -3")
                .key(a + .02, 'i', "chest -16 -18 0 | hip -8 -8 0 | hip+ 0 -1.6 -4 | head 16 16 0 | handL@ -1 7 -11.4 2 6 0 | handR@ 8.4 3 4 -30 40 0 | footR@ 0 0 " + f + " | footL@ 0 0 0")
                .key(a + .15, 'o', "chest -19 -26 0 | hip -9 -12 0 | hip+ 0 -2 -4.6 | head 18 24 0 | handL@ -.4 7 -12 -4 8 0 | footL@ 0 0 " + f * .4 + " 0 -20")
                .key(a + .4, 's', "chest -12 -14 0 | hip -6 -6 0 | hip+ 0 -1.6 -2.2 | head 12 12 0 | handL@ -3 5.6 -8.6 14 2 0 | footL@ 0 0 " + f * .9 + " 0 0");
    }

    /** One-handed, from straight above, and no finesse about it. */
    protected void smash(double at, double end, double reach, double step) {
        double a = at, f = -16 * step;
        act(new Act("smash", a, a + .13, end, reach, 44).going(a - .14, a + .05, step))
                .key(a * .4, "chest 6 -24 -3 | hip 0 -10 0 | hip+ .5 -.6 2 | head -5 22 0 | handR@ 8 13 1 0 100 0 | handL@ -3.4 5.6 -8 22 0 0")
                .key(a * .84, "chest 15 -30 -5 | hip 4 -12 0 | hip+ .6 .2 3 | head -13 28 0 | handR@ 7 16 3.4 0 142 0 | handL@ -3 6 -8 26 0 0 | footL@ 0 1.4 -2")
                .key(a + .02, 'i', "chest -14 16 3 | hip -7 8 0 | hip+ 0 -2.4 -3.2 | head 13 -14 0 | handR@ 3.4 5 -10 6 2 0 | handL@ -7.4 5 -2 60 0 0 | footL@ 0 0 " + f + " | footR@ 0 0 0")
                .key(a + .08, 'l', "chest -18 20 4 | hip+ 0 -3.4 -3.6 | head 15 -18 0 | handR@ 2.4 2.6 -9.6 12 -16 0")
                .key(a + .36, 's', "chest -13 12 2 | hip -6 6 0 | hip+ 0 -2.6 -2.6 | head 11 -10 0 | handR@ 3.4 3 -8.6 10 -8 0 | handL@ -6 5 -5 40 0 0 | footR@ 0 0 " + f * .5 + " 0 -16");
    }

    /** Weapon up, mouth open: the whole line of them when a horn goes. */
    protected void cheer() {
        act(new Act("taunt", 9, 9, 1.5, 0, 0)).holds(.2, .35)
                .key(.3, "chest 10 -10 0 | hip+ 0 .4 0 | head 14 6 0 | handR@ 7 15 -2 0 84 0 | jaw -24 0 0")
                .key(.55, "chest 6 -6 0 | hip+ 0 -.8 0 | head 10 4 0 | handR@ 7 12 -3 0 84 0 | jaw -10 0 0")
                .key(.85, "chest 12 -10 0 | hip+ 0 .5 0 | head 16 6 0 | handR@ 7 16 -2 0 86 0 | jaw -28 0 0")
                .key(1.15, "chest 6 -6 0 | hip+ 0 -.4 0 | head 8 4 0 | handR@ 7 11 -3 0 80 0 | jaw -6 0 0");
    }

    /** As wide as any man in a coat. more: what armour adds to it. */
    protected void sized(double tall, double more) {
        behind(.03, "head");
        size = new Size(.75 + more * .1, tall, tall - .35).part("head", -4.5, 0, -5, 9, 9, 9, 1.6).part("chest", -5 - more / 2, 0, -3 - more / 2, (int) (10 + more), 11, (int) (6 + more), 1).part("hip", -4.5, -13, -3, 9, 15, 6, .8);
    }

    @Override
    protected void live(Pose p, Motion m, State s) {
        super.live(p, m, s);
        float k = shield ? m.guard * (1 - s.rooted) : 0;
        if (k <= 0) return;
        move(p, hip, 0, -1.8 * k, .6 * k);
        turn(p, chest, -4 * k, -14 * k, 0);
        turn(p, head, 4 * k, 10 * k, 0);
        aim(s, handL, UP, k, 30, 0, 0);
        aim(s, handR, BACK, k, 16, 20, 0);
    }

    /** Somebody with a bow: how it is held, and when it bends. Made last of all, before {@link #sized}. */
    protected final class Archery {
        private final Bow bow;
        private final int draw, nock;

        Archery(Coat wood, Coat wrap, Coat feather, int half, double at) {
            bow = new Bow(model, model.get("handL"), model.get("handR"), wood, wrap, feather, half);
            model.mark("tip", model.get("arrowR"), 0, 0, -half - 2);
            ready();
            draw = dial("draw");
            nock = dial("nock");
            legs(4, 2);
            readyTurn = -36;
            limbs.get(footL).readyFront = 3.5f;
            limbs.get(footR).readyFront = -3;
            limbs.get(footR).readyOut = 1.4f;
            arms(hand(6.6, -2, -1.5, 0, -44, 0), hand(5, 4, -6, 14, 20, 0), hand(7, 2, -1, 0, 0, 0), hand(-6.8, 0, -2.5, 0, 0, 50), hand(-6, 3.5, -6.5, 30, 10, 20), hand(-6.5, 1, -1, 0, 0, 0));
            BonesArcher.archery(Soldier.this, at);
        }

        void live(Pose p, Motion m, State s) {
            float k = m.aim * (1 - s.rooted);
            if (k <= 0) return;
            turn(p, chest, 4 * k, -12 * k, 0);
            aim(s, handR, DRAWN, k, 64, 0, 0);
            aim(s, handL, OUT, k, 64, 0, 0);
        }

        void after(Pose p, Motion m, State s) {
            float d = Math.max(s.dial(draw), m.act == null ? Ease.over(m.aim, .3f, .6f) : 0);
            bow.bend(p, limbs.get(handR).c, d, s.dial(nock) > .5f || m.act == null && m.aim > .1f, s.point);
        }
    }

    private static final float[] DRAWN = {5, 10, -2.6f}, OUT = {-9, 10, -8};

    /** A full quiver at the hip. */
    protected void quiver(Coat leather, Coat feather) {
        Model.Bone q = hipBone.bone("quiver", 4.8, 1, 1).turned(24, 0, 0);
        q.box(-1.5, -8, -1.5, 3, 9, 4, leather.band(0, 1, leather.shade(1)));
        for (int i = 0; i < 4; i++) q.box(-1.3 + i % 2 * 1.3, 1, -1.2 + i / 2 * 1.6, 1, 2 + i % 2, 1, feather);
        dangle("quiver", 0, -8, 0, 120, 8, 200, 18);
    }
}
