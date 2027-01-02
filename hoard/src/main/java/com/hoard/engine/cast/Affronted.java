package com.hoard.engine.cast;

import com.hoard.engine.model.Coat;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Pose;

/** One of Lord Fenn's guests who has been told to their face that they are alive, or has had a sword drawn across their soup: up, and with the longest thing that was within reach. */
final class Affronted extends Soldier {
    private static final Coat IRON = Coat.plate(Coat.ramp(0x8E9A98)), ASH = Coat.shaft(Coat.ramp(0x6E5E48)), RED = Coat.cloth(Coat.ramp(0x7A2F2A));
    private final int[] floats = {-1, -1, -1};

    /** Null if it is none of them. */
    static Affronted of(String id) {
        if (!id.startsWith("fenn ")) return null;
        switch (id.substring(5)) {
            case "aunt": return new Affronted(id, 0x4A2F58, 0x33213F, 0xB9C0AA, 0xD8DAD0, 1.85);
            case "bride": return new Affronted(id, 0xDADCCF, 0xB8C2B8, 0xB4B6B0, 0x8E4A2A, 1.8);
            case "captain": return new Affronted(id, 0x8A7A52, 0x3A4A44, 0xA9B9A4, 0x868A82, 2);
            case "fiddler": return new Affronted(id, 0x4E6A3E, 0x5A4A3A, 0xB9C0AA, 0xA85E30, 2.02);
            case "pedlar": return new Affronted(id, 0x6A4E3A, 0x4E3A2C, 0xA9B9A4, 0x9A9A90, 1.75);
            case "steward": return new Affronted(id, 0x26302E, 0x1E2624, 0xB4B6B0, 0x6E726E, 1.98);
            case "tides": return new Affronted(id, 0x2F3E5E, 0x26324A, 0xB9C0AA, 0xCED2C8, 1.9);
            default: return null;
        }
    }

    private Affronted(String id, int coat, int hose, int flesh, int hair, double tall) {
        super(id);
        String who = id.substring(5);
        boolean gown = who.equals("aunt") || who.equals("bride") || who.equals("pedlar") || who.equals("tides");
        restless = .4f;
        breath = 0;
        hunch = 3;
        readyHunch = 9;
        runSpeed = 4.2f;
        Coat c = Coat.cloth(Coat.ramp(coat)), h = Coat.fur(Coat.ramp(hair, .8));
        dress(Coat.cloth(Coat.ramp(hose)), Coat.leather(Coat.ramp(0x33302E)), 3, c, c, Coat.skin(Coat.ramp(flesh, .7)), gown ? 14 : 10);
        face(flesh, 0x1E2C28, hair, !who.equals("bride") && !who.equals("fiddler"), who.equals("captain") ? 5 : who.equals("tides") ? 9 : 0);
        Model.Bone s = shaft(22, 15, ASH);
        if (who.equals("aunt")) {
            headBone.over(-4, 5.8, -4.5, 8, 3, 8, .4, h).over(-3, 9, -3, 6, 3, 6, .2, h.shade(1));
            chestBone.over(-4, 9, -3, 8, 2, 6, .6, Coat.cloth(Coat.ramp(0xD6D6C8, .8)));
            // Hers, for the sun. It has been down here as long as she has.
            s.box(-3, -3, -24, 6, 6, 9, c.shade(1)).box(-2, -2, -28, 4, 4, 4, c).box(-.5, -.5, -33, 1, 1, 5, IRON);
        } else if (who.equals("bride")) {
            headBone.over(-4, 5.6, -4.5, 8, 3, 8, .35, h).over(-4.5, -4, 2, 9, 13, 3, .2, Coat.cloth(Coat.ramp(0xC2D2CA, .6)).torn(3));
            // Out of the boat.
            s.box(-2, -.5, -34, 4, 1, 12, ASH.shade(1));
        } else if (who.equals("captain")) {
            headBone.over(-4, 5.8, -4.5, 8, 3, 8, .4, h);
            chestBone.over(-4.5, 1, -2.5, 9, 9, 5, .6, Coat.plate(Coat.ramp(0x7C8078)).patches(5, true, Coat.flat(Coat.ramp(0x8E5A38)))).box(1.4, 8, -3.5, 2, 3, 1, Coat.flat(Coat.ramp(0x1C1214)));
            s.cut(-.5, -2, -32, 1, IRON, "  444  ..", "444444444", "  444  ..").box(-1, -1, -23, 2, 2, 2, RED);
        } else if (who.equals("fiddler")) {
            headBone.over(-4, 5.6, -4.5, 8, 3, 8, .5, h.torn(1));
            chestBone.over(-3, 9, -2.5, 6, 3, 5, .7, Coat.cloth(Coat.ramp(0xB8862E)));
            s.box(-.5, -.5, -33, 1, 1, 12, IRON).box(-1, -1, -23, 2, 2, 3, Coat.cloth(Coat.ramp(0xB8862E)));
        } else if (who.equals("pedlar")) {
            headBone.over(-4, 5.8, -4.5, 8, 3, 8, .6, Coat.cloth(Coat.ramp(0xB8A24A)));
            chestBone.over(-4.5, 5, -3, 9, 4, 6, .7, RED).box(-4, -1, 3.2, 8, 10, 3, Coat.wood(Coat.ramp(0x5E4A38)));
            // The pole that her pack hangs on, and everything on it.
            s.box(-.5, -.5, -33, 1, 1, 12, IRON);
            for (int i = 0; i < 3; i++) s.box(-1, -4, -27 + i * 4, 2, 3, 2, IRON.shade(i - 1));
        } else if (who.equals("steward")) {
            headBone.over(-4, 1.4, .5, 8, 4, 3, .4, h);
            chestBone.over(-2, 1, -3.1, 4, 9, 1, .1, Coat.cloth(Coat.ramp(0xD2D6C8, .8)));
            // For a whole ox, when there was one.
            s.cut(-.5, -3, -33, 1, IRON, "444444444", ".  ..    ", ".  ..444 ", "444444444").box(-1, -1, -24, 2, 2, 2, IRON.shade(1));
        } else {
            headBone.box(-5.5, 7.6, -5.5, 11, 1, 11, Coat.cloth(Coat.ramp(0x2A3348))).box(-3.5, 8.6, -3.5, 7, 5, 7, Coat.cloth(Coat.ramp(0x343F58)));
            // What he sounds the lake with, and it has numbers on it.
            for (int i = 0; i < 6; i++) s.over(-.5, -.5, -20 + i * 3, 1, 1, 1, .15, i % 2 == 0 ? RED : Coat.cloth(Coat.ramp(0xD2D6C8)));
            s.box(-1.5, -1.5, -32, 3, 3, 5, Coat.flat(Coat.ramp(0x5E6670)));
        }
        for (int i = 0; i < 3; i++) {
            Model.Bone b = headBone.bone("lock" + i, (i - 1) * 3.4, 6, 3).joined();
            b.box(-1, 0, -.5, 2, 5, 1, h).box(-.5, 4.5, -.5, 1, 4, 1, h.shade(1));
            floats[i] = b.index;
        }
        model.mark("tip", s, 0, 0, -32).mark("root", s, 0, 0, -12);
        poled(8);
        hangSkirts(gown ? 14 : 10);
        sized(tall, 0);
        thrust(.74, 1.45, 4.3, 1, 1.5);
        sweep(.72, 1.5, 3.6, 1, .5);
        FennSpear.up(this);
    }

    @Override
    protected void live(Pose p, Motion m, State s) {
        super.live(p, m, s);
        for (int i = 0; i < 3; i++) turn(p, floats[i], 24 + wave(m.time * .2 + i * .3) * 12, 0, (1 - i) * 18 + wave(m.time * .16 + i * .2) * 8);
    }
}
