package com.hoard.engine.cast;

import com.hoard.engine.model.Coat;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Paint;
import com.hoard.engine.model.Pose;

/**
 * Carried by four with their hands under it (their mood CARRY, half a block to its side, its feet a block and a half up), who are going the
 * wrong way. The one inside knows: "peep" lifts the lid, looks, and points back along the road, and nobody takes any notice.
 */
public final class Coffin extends Thing {
    private final int arm;

    public Coffin() {
        super("coffin");
        Coat oak = Coat.wood(Coat.ramp(0x6E5238)), lidWood = Coat.wood(Coat.ramp(0x82623F)), brass = Coat.plate(Coat.ramp(0xBC8C3A)), bone = Coat.bone(Coat.ramp(0xD8D0B4)), red = Coat.cloth(Coat.ramp(0x7A2F3A));
        Model.Bone b = model.root("hip", 0, 0, 0);
        // Widest at the shoulders, a third of the way down.
        b.box(-4, 0, -17, 8, 1, 34, oak).box(-6, 0, -10, 12, 1, 9, oak);
        for (int i = -1; i <= 1; i += 2) b.box(i * 5.5 - .5, 1, -10, 1, 5, 9, oak).box(i * 4.5 - .5, 1, -17, 1, 5, 7, oak).box(i * 4.5 - .5, 1, -1, 1, 5, 10, oak).box(i * 3.5 - .5, 1, 9, 1, 5, 8, oak).box(i * 6.4 - .5, 3, -7, 1, 1, 4, brass).box(i * 5.4 - .5, 3, 3, 1, 1, 4, brass);
        b.box(-4, 1, -17, 8, 5, 1, oak).box(-3, 1, 16, 6, 5, 1, oak).box(-4, 1, -16, 8, 1, 26, red);
        // Who it is all about.
        Model.Bone h = b.bone("head", 0, 3, -12);
        h.box(-3, -1, -3, 6, 5, 5, bone.ink("k", 0x1B1712).on(Paint.UP, 0, 0, ".k.k.k", "...k..", ".kk.kk", ".kk.kk", "......"));
        Model.Bone a = b.bone("arm", -3, 3, -7);
        arm = a.index;
        a.box(-.5, -.5, -.5, 1, 1, 6, bone).box(-1, -1, 5, 2, 2, 3, bone.shade(1)).box(-.5, -.5, 8, 1, 1, 2, bone);
        Model.Bone l = b.bone("lid", 5.5, 6, 0);
        l.box(-9.5, 0, -17, 8, 1, 34, lidWood).box(-11.5, 0, -10, 12, 1, 9, lidWood).box(-6.5, .6, -12, 2, 1, 18, brass).box(-8.5, .6, -8, 6, 1, 2, brass);
        ready();
        size = new Size(1, .5, .3);
        act(new Act("peep", 9, 9, 4.2, 0, 0)).walking().holds(.1, .1)
                .key(.4, "lid 0 0 -7").key(.7, 'l', "lid 0 0 -7")
                // Up; which way are we going; and who is that.
                .key(1, 'o', "lid 0 0 -58 | head 76 -40 0 | head+ 0 6.6 2").key(1.3, 'o', "head 82 -150 0 | head+ 0 7 1").key(1.65, 'l', "head 82 -150 0").key(1.85, 'o', "head 80 -84 0 | head+ 0 7 2 | arm 0 0 0")
                // The other way. That way.
                .key(2.15, 'o', "lid 0 0 -62 | arm -30 -16 0 | arm+ 0 6 0 | head 80 -84 8").key(2.32, "arm -14 -16 0 | arm+ 0 6 1").key(2.5, "arm -30 -16 0 | arm+ 0 6 3").key(2.68, "arm -14 -16 0 | arm+ 0 6 1 | head 80 -60 0").key(2.86, "arm -28 -16 0 | arm+ 0 6 3").key(3.2, 'l', "lid 0 0 -56 | arm -24 -16 0 | arm+ 0 6 2 | head 80 -84 0 | head+ 0 6.6 2")
                .key(3.6, "arm 0 0 0 | arm+ 0 0 0 | head 0 0 0 | head+ 0 0 0 | lid 0 0 -30").key(3.85, 'i', "lid 0 0 0").key(3.95, "lid 0 0 -4").key(4.05, 'i', "lid 0 0 0");
    }

    @Override
    protected void live(Pose p, Motion m, State s) {
        // Four pairs of feet, no two of them together.
        float t = m.walked * 1.1f, k = Math.min(1, Math.abs(m.forward));
        move(p, hip, 0, wave(t * 2) * .5 * k, 0);
        turn(p, hip, wave(t) * 1.4 * k, 0, wave(t + .3) * 2.4 * k);
    }

    @Override
    protected void after(Pose p, Motion m, State s) {
        // Tucked in, unless it is needed.
        if (m.act == null && m.wasLeft <= 0) for (int i = 6; i < 9; i++) p.set[arm * 9 + i] = .001f;
    }
}
