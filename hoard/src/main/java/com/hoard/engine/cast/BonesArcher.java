package com.hoard.engine.cast;

import com.hoard.engine.model.Coat;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Pose;

/** The same company's bowman, hood and all. Out of arrows eleven years ago; it uses its own ribs. */
public class BonesArcher extends Bones {
    private static final float[] DRAWN = {5, 10, -2.6f}, OUT = {-9, 10, -8};
    private Bow bow;
    private final int point;
    private int draw, nock;

    public BonesArcher() {
        super("bones archer", true);
        Coat hood = Coat.cloth(Coat.ramp(0x4E5640));
        headBone.over(-4, 1, -5, 8, 7, 8, .5, hood.on(com.hoard.engine.model.Paint.NORTH, 0, 0, "44444444", "3______3", "2______2", "2______2", "1______1", "1______1", "________").side(com.hoard.engine.model.Paint.DOWN, NOTHING).torn(1));
        chestBone.over(-5, 7, -3, 10, 4, 6, .9, hood.torn(2));
        // Its point goes back in three pieces, each lower than the last.
        headBone.box(-3, 7.6, -3.5, 6, 3, 6, -14, 0, 0, hood).box(-2, 9, 0, 4, 3, 5, -32, 0, 0, hood).box(-1, 9, 4, 2, 2, 4, -58, 0, 0, hood.shade(-1));
        Model.Bone quiver = chestBone.bone("quiver", 2, 5, 3.8).turned(0, 0, -20);
        quiver.box(-1.5, -5, -1, 3, 9, 3, Coat.leather(DARK));
        for (int i = 0; i < 4; i++) quiver.box(-2 + i, 3.5, -.5, 1, 6 + i % 2 * 2, 1, 0, 0, 12 - i * 8, Coat.bone(BONE)).box(-3 + i * 1.7, 9 + i % 2 * 2, -1.5, 1, 1, 2, Coat.bone(BONE));
        bow = new Bow(model, model.get("handL"), model.get("handR"), Coat.bone(OLD_BONE), Coat.leather(DARK), Coat.fur(WEED), 15);
        // The point of it, sharpened on a stair for eleven years, takes the light as it is drawn.
        point = model.get("arrowR").bone("point", 0, 0, -20).joined().box(-.5, -.5, -3, 1, 1, 3, Coat.glow(0xD8FFF4, 220)).over(-.5, -1, -1, 1, 2, 2, .2, Coat.glow(WISP, 170)).index;
        model.mark("tip", model.get("arrowR"), 0, 0, -19);
        // Stooped and dragging its feet until there is something to shoot at; then it remembers how one stands.
        hunch = 15;
        readyHunch = 2;
        runHunch = 27;
        walkLift = 1.1f;
        bob = 1;
        sway = 1.1f;
        twist = 7;
        finish();
    }

    @Override
    protected void finish() {
        draw = dial("draw");
        nock = dial("nock");
        super.finish();
        // At rest the bow lies across him, clear of the ground, and is seen to be one.
        float[] h = hanging(handL);
        h[1] = -.5f;
        h[2] = -2.5f;
        h[5] = 50;
        readyTurn = -34;
        limbs.get(footL).readyFront = 3.5f;
    }

    @Override
    protected void moves() {
        archery(this, .8);
    }

    /** Drawing a bow, for anybody of our size: nock by .5, full by .85 of the way, loosed at this time. */
    static void archery(Human who, double at) {
        double k = at;
        who.act(new Act("shoot", k, k + .05, k + .6, 28, 5)).holds(.12, .3)
                .key(.18 * k, "chest 2 -8 0 | head 0 6 0 | handR@ 4 13 5 0 80 0 | handL@ -7 5 -7 -10 20 10 | #nock 0")
                .key(.27 * k, 'l', "#nock 1 | handR@ 4 13 4.5 0 86 0")
                .key(.48 * k, "chest 0 -14 0 | head 0 12 0 | handR@ -3 8 -8 38 0 0 | handL@ -7 9 -10 38 0 0 | #draw 0")
                .key(.5 * k, 'l', "#draw 1")
                .key(.86 * k, "chest 4 -46 0 | hip 0 -8 0 | hip+ 0 -.4 .8 | head -2 42 5 | handR@ 5 10 -2.6 64 0 0 | handL@ -9 10 -8 64 0 0")
                .key(k, "chest 5 -48 0 | hip 0 -9 0 | hip+ 0 -.5 1 | head -2 44 6 | handR@ 5.4 10 -2.2 66 0 0 | handL@ -9.1 10 -8 66 0 0 | #draw 1 | #nock 1")
                .key(k + .015, 'l', "#draw 0 | #nock 0")
                .key(k + .08, 'o', "chest 2 -52 0 | head -2 46 3 | handR@ 8 10.5 2 50 20 0 | handL@ -9.5 8.5 -8 68 -20 0")
                .key(k + .3, 's', "chest 0 -40 0 | head 0 34 0 | handR@ 7 7 0 30 0 0 | handL@ -9 7 -7 50 0 0");
        who.act(new Act("kick", .5, .62, 1.05, 1.9, 60).going(.4, .58, .3))
                .key(.24, "chest -6 -10 0 | hip -3 -20 0 | hip+ -1 -1 1.5 | head 4 24 0 | footR@ 0 3 4 0 -30")
                .key(.4, "chest 4 -10 0 | hip 0 -24 0 | hip+ -1.6 -.6 1 | head -2 28 0 | footR@ -1 6 1 0 10 | handR@ 9 7 0 20 20 0")
                .key(.52, 'i', "chest 20 10 0 | hip 10 14 0 | hip+ -1 .5 -1.5 | head -16 -18 0 | footR@ -2 9 -18 0 50 | handR@ 9 6 4 -20 0 0 | handL@ -10 7 2 20 40 0")
                .key(.62, 's', "chest 18 8 0 | hip 8 12 0 | head -14 -16 0 | footR@ -2 8.5 -18 0 50")
                .key(.8, "chest -4 0 0 | hip -2 6 0 | hip+ 0 -1.2 -1 | head 2 -4 0 | footR@ 0 0 -8 0 0 | footL@ 0 0 -1");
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
        float k = winding(m);
        grow(p, point, k, k, k);
        bow.bend(p, limbs.get(handR).c, d, s.dial(nock) > .5f || m.act == null && m.aim > .1f, s.point);
    }
}
