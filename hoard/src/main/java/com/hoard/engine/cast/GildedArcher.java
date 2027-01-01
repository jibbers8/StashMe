package com.hoard.engine.cast;

import com.hoard.engine.model.Coat;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Paint;
import com.hoard.engine.model.Pose;

/** Looked longest, and has one eye from it, which does not shut. A long pale gown, a long bow, a ring to look through, and always with the sun behind it. */
public final class GildedArcher extends Gilded {
    private static final float[] DRAWN = {5, 10, -2.6f}, OUT = {-9, 10, -8};
    private final Bow bow;
    private final int draw, nock;

    public GildedArcher() {
        super("gilded archer");
        uniform(pale, 10, false);
        headBone.box(-4, 0, -4, 8, 8, 8, pale.shade(-1).side(Paint.NORTH, soot)).over(-4, 3, -4, 8, 5, 8, .4, pale.side(Paint.DOWN, NOTHING).side(Paint.NORTH, soot)).box(-3, 8, -2, 6, 2, 6, pale);
        headBone.front(-4.5, -.5, -5.4, 1, gold.ink("skw", SUN & 0xFFFFFF | 0xF0000000, INK, WINE[3]),
                "  55555  ", " 4.....3 ", "4..www..2", "4.wkkkw.2", "4wkksskw2", "4wkksskw2", "3.wkkkw.2", " 3.www.1 ", "  22222  ");
        // A cloth where there was a mouth.
        headBone.over(-2.5, -6, -5.2, 5, 7, 1, .05, pale.shade(1).torn(3));
        headBone.front(-8, 0, 3, 1, gold,
                "     ......     ", "   ...    ...   ", "  ..        ..  ", " ..          .. ", " .            . ", "..            ..", ".              .", "................",
                "..            ..", " .            . ", " ..          .. ", "  .          .  ");
        chestBone.over(-4.5, 7.4, -2.5, 9, 3, 5, .7, poured(pale));
        Model.Bone q = hipBone.bone("quiver", 4.6, 1, 1).turned(24, 0, 0);
        q.box(-1.5, -8, -1.5, 3, 9, 4, wine.band(0, 1, gold).band(7, 1, gold));
        for (int i = 0; i < 4; i++) q.box(-1.3 + i % 2 * 1.3, 1, -1.2 + i / 2 * 1.6, 1, 2 + i % 2, 1, Coat.cloth(BONE_WHITE));
        chestBone.over(-4.5, 1, -2.5, 9, 2, 5, .3, 0, 0, 34, Coat.leather(DARK).open());
        bow = new Bow(model, model.get("handL"), model.get("handR"), gold, Coat.leather(WINE), Coat.cloth(BONE_WHITE), 17);
        model.mark("tip", model.get("arrowR"), 0, 0, -19);
        ready();
        draw = dial("draw");
        nock = dial("nock");
        legs(4, 2);
        readyTurn = -36;
        limbs.get(footL).readyFront = 3.5f;
        limbs.get(footR).readyFront = -3;
        limbs.get(footR).readyOut = 1.4f;
        arms(hand(6.6, -2, -1.5, 0, -44, 0), hand(5, 4, -6, 14, 20, 0), hand(7, 2, -1, 0, 0, 0), hand(-6.8, 0, -2.5, 0, 0, 50), hand(-6, 3.5, -6.5, 30, 10, 20), hand(-6.5, 1, -1, 0, 0, 0));
        dressed(10);
        dangle("quiver", 0, -8, 0, 120, 8, 200, 18);
        size = new Size(.7, 2.05, 1.7).part("head", -4.5, 0, -5, 9, 9, 9, 1.7).part("chest", -4.5, 0, -3, 9, 11, 6, 1.1).part("hip", -4.5, -13, -3, 9, 15, 6, .9);
        BonesArcher.archery(this, 1.5);
    }

    @Override
    protected void live(Pose p, Motion m, State s) {
        super.live(p, m, s);
        float k = m.aim * (1 - s.rooted);
        if (k <= 0) return;
        turn(p, chest, 4 * k, -12 * k, 0);
        aim(s, handR, DRAWN, k, 64, 0, 0);
        aim(s, handL, OUT, k, 64, 0, 0);
    }

    @Override
    protected void after(Pose p, Motion m, State s) {
        super.after(p, m, s);
        float d = Math.max(s.dial(draw), m.act == null ? Ease.over(m.aim, .3f, .6f) : 0);
        bow.bend(p, limbs.get(handR).c, d, s.dial(nock) > .5f || m.act == null && m.aim > .1f, s.point);
    }
}
