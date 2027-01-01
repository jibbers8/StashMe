package com.hoard.engine.cast;

import com.hoard.engine.model.Coat;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Paint;
import com.hoard.engine.model.Pose;

/**
 * One of those who hold the light for him, on both knees, with a mirror as big as a cartwheel over her head. She has held it for eleven years and
 * there is gold down both her arms. Bit 1 of {@link Motion#lost}: it is broken, and she has been let go and is as old as she is.
 */
public final class GildedMirror extends Gilded {
    private final int mirror, hood, hair;

    public GildedMirror() {
        super("gilded mirror");
        uniform(pale, 9, false);
        Coat skin = Coat.skin(Coat.ramp(0xC9A888, .7));
        headBone.box(-3.5, 0, -4, 7, 8, 7, skin.ink("kg", INK, GOLD[4]).on(Paint.NORTH, 0, 0, "ggggggg", "ggg.ggg", "gg...gg", ".......", ".kk.kk.", "...g...", ".......", "..222.."));
        Model.Bone h = headBone.bone("hood", 0, 0, 0);
        h.over(-3.5, 2, -3, 7, 6, 6, .7, pale.shade(-1).side(Paint.NORTH, NOTHING).side(Paint.DOWN, NOTHING)).box(-4, -5, 3, 8, 11, 1, pale.shade(-1).torn(2));
        Model.Bone g = headBone.bone("white", 0, 0, 0);
        Coat white = Coat.fur(Coat.ramp(0xC4C0B8, .7));
        g.over(-3.5, 4, -4, 7, 4, 7, .4, white.on(Paint.NORTH, 0, 0, ".......", "._._.._", "_______", "_______").side(Paint.DOWN, NOTHING)).box(-3.5, -7, 2.6, 7, 13, 1, white.torn(4)).box(3.4, -5, -2, 1, 10, 3, white.torn(3)).box(-4.4, -5, -2, 1, 10, 3, white.torn(3));
        Model.Bone m = chestBone.bone("mirror", 0, 16, -4).joined();
        int[] glass = {0xFFE8A04C, 0xFFFFD48A, 0xFFFFF2CC};
        m.front(-9, -3, 0, 1, gold.side(Paint.NORTH, (f, x, y, z, u, v, w, hh) -> {
            double r = Math.hypot(x + .5, y - 5.5);
            return r > 7.4 ? GOLD[r > 8.4 ? 5 : 3] : glass[x + y < 3 ? 1 : x + y < 8 ? 2 : 0] & 0xFFFFFF | 0xB4000000;
        }), disc());
        m.box(-.5, -5, -.5, 1, 3, 2, gold);
        ready();
        legs(4, 2);
        arms(hand(5, 15, -4, 0, 90, 0), hand(5, 15, -4, 0, 90, 0), hand(5, 15, -4, 0, 90, 0), hand(-5, 15, -4, 0, 90, 0), hand(-5, 15, -4, 0, 90, 0), hand(-5, 15, -4, 0, 90, 0));
        dressed(9);
        model.mark("mirror", m, 0, 6, -.5);
        mirror = m.index;
        hood = h.index;
        hair = g.index;
        size = new Size(1, 2, 1.4).part("mirror", -9, -3, -1.5, 18, 18, 3, 1).part("head", -4, 0, -4.5, 8, 9, 8, 1).part("chest", -5, 0, -3.5, 10, 11, 6.5, 1);
    }

    private static String[] disc() {
        String[] rows = new String[18];
        for (int j = 0; j < 18; j++) {
            StringBuilder b = new StringBuilder();
            for (int i = 0; i < 18; i++) b.append(Math.hypot(i - 8.5, j - 8.5) < 9.1 ? '.' : ' ');
            rows[j] = b.toString();
        }
        return rows;
    }

    @Override
    protected void live(Pose p, Motion m, State s) {
        super.live(p, m, s);
        boolean done = (m.lost & 1) != 0;
        float t = m.time + m.seed * .1f, tire = wave(t * .23f);
        // On both knees.
        move(p, hip, 0, done ? -7.6f : -5.4f, done ? 1.5f : 0);
        foot(s, footR, .4f, 0, 4.6f, -80);
        foot(s, footL, -.4f, 0, 4.6f, -80);
        if (done) {
            turn(p, chest, -34 + 2 * tire, 0, 0);
            turn(p, head, -22, 8, 6);
            aim(s, handR, new float[]{4.6f, 1, -6}, 1, 10, -50, 0);
            aim(s, handL, new float[]{-3.6f, 1, -6.6f}, 1, -10, -50, 0);
            return;
        }
        turn(p, chest, 2 + tire, 0, tire * .8f);
        turn(p, head, -14, 0, 0);
    }

    @Override
    protected void after(Pose p, Motion m, State s) {
        super.after(p, m, s);
        boolean done = (m.lost & 1) != 0;
        for (int i = 6; i < 9; i++) {
            if (done) p.set[mirror * 9 + i] = p.set[hood * 9 + i] = .001f;
            else p.set[hair * 9 + i] = .001f;
        }
    }
}
