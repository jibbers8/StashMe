package com.hoard.engine.cast;

import com.hoard.engine.model.Coat;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Paint;
import com.hoard.engine.model.Pose;

/**
 * One of the forty, once there is nobody left who calls them: the same bones in the same plate, but standing straight, with his own light in him
 * and nobody else's. {@link Motion#extra} is how much of it there still is. Bit 1 of {@link Motion#lost}: he has his helmet under his arm.
 */
public final class Forty extends Bones {
    private final int under, own;

    public Forty() {
        super("forty", false);
        sword("handR", 17, plate(), Coat.plate(BRASS).patches(4, true, Coat.flat(RED_RUST)), Coat.leather(DARK), true);
        hunch = 0;
        breath = .3f;
        restless = .15f;
        Model.Bone u = model.get("handL").bone("under", 1, 0, 0);
        Coat helm = plate().on(Paint.NORTH, 0, 0, "5444443.", "3______2", "________", "________", "________");
        u.over(-4, -2, -4, 8, 5, 8, .5, helm.side(Paint.DOWN, NOTHING)).over(-3, 2.7, -3, 6, 1, 6, .4, plate()).over(-.5, 3.4, -3.5, 1, 1, 7, .2, plate().shade(1));
        under = u.index;
        own = chestBone.bone("own", 0, 5, -.5).joined().box(-1.5, -2, -.5, 3, 4, 1, Coat.glow(0xFFD9A0, 150)).index;
        finish();
    }

    /** At attention: the point down before him, and both hands on it. */
    @Override
    protected void holds() {
        arms(hand(1, 5.5, -6, 0, -84, 0), hand(1, 5.5, -6, 0, -84, 0), hand(6.4, 3, -3.6, 0, 74, 0), hand(-1, 6.4, -6, 30, -10, 0), hand(-1, 6.4, -6, 30, -10, 0), hand(-6.5, 1, -1, 0, 0, 0));
    }

    @Override
    protected void moves() {
        act(new Act("salute", 9, 9, 2.4, 0, 0)).holds(.5, 1.5)
                .key(.5, 's', "handR@ 3 9 -6 0 86 0 | handL@ -5.5 1 0 0 0 0 | head -4 0 0 | chest 3 0 0")
                .key(1.5, 's', "handR@ 3 9.4 -6 0 86 0 | handL@ -5.5 1 0 0 0 0 | head -4 0 0 | chest 3 0 0");
        act(new Act("bare", 9, 9, 2.6, 0, 0)).holds(1.5, 2.2)
                .key(.55, 's', "handL@ -4.6 15.5 -3 0 60 0 | head -10 0 0 | chest -2 0 0")
                .key(.85, "handL@ -5.5 16.5 -5 0 50 0 | head -14 0 0")
                .key(1.5, 's', "handL@ -6 2 -3.5 0 0 0 | head 8 0 0 | chest 4 0 0");
    }

    @Override
    protected void live(Pose p, Motion m, State s) {
        super.live(p, m, s);
        // Once he has it there he keeps it there.
        if ((m.lost & 1) != 0 && m.act == null) {
            aim(s, handL, new float[]{-6, 2, -3.5f}, 1, 0, 0, 0);
            turn(p, head, 8, 0, 0);
        }
    }

    @Override
    protected void after(Pose p, Motion m, State s) {
        super.after(p, m, s);
        float k = Math.max(.001f, m.extra * (1 + .1f * wave(m.time * .6 + m.seed)));
        for (int i = 6; i < 9; i++) {
            p.set[own * 9 + i] = k;
            for (int g : glare) p.set[g * 9 + i] = Math.max(.001f, Math.min(1, m.extra));
        }
        boolean off = (m.lost & 1) != 0 || m.act != null && m.act.name.equals("bare") && m.actTime > .6f;
        for (int i = 6; i < 9; i++) p.set[(off ? helmBone.index : under) * 9 + i] = .001f;
    }
}
