package com.hoard.engine.cast;

import com.hoard.engine.model.Coat;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Paint;
import com.hoard.engine.model.Pose;

/**
 * Two wheels, a pair of shafts and a painted cover. It rolls by how far it has been pulled ({@link Motion#walked}). With {@link Motion#extra}
 * from 0 to 1 its right wheel comes off: that side goes down in the road and the wheel lies next to it.
 */
public final class Cart extends Body {
    private final int left, right, loose, cover;

    public Cart() {
        super("cart");
        Coat plank = Coat.wood(Coat.ramp(0x9A6E42)), dark = Coat.wood(Coat.ramp(0x6A4A30)), iron = Coat.plate(Coat.ramp(0x6A6E76)), red = Coat.flat(Coat.ramp(0xB0443A)), cream = Coat.cloth(Coat.ramp(0xE0CFA0, .6)), green = Coat.wood(Coat.ramp(0x4E7A56));
        Model.Bone b = model.root("hip", 0, 8, 2).bone("body", 0, 0, 0);
        b.box(-8, 0, -14, 16, 2, 28, plank).box(-8, 2, -14, 1, 5, 28, green.top(1, red)).box(7, 2, -14, 1, 5, 28, green.top(1, red)).box(-7, 2, 13, 14, 5, 1, green.top(1, red)).box(-10, -1, -1, 20, 2, 2, dark);
        for (int i = -1; i <= 1; i += 2) b.box(i * 6 - 1, .2, -32, 2, 2, 19, dark).box(i * 6 - 1, -7.4, -13, 2, 8, 2, dark);
        // The cover, on three hoops: hand-striped, and mended once in the wrong colour.
        Model.Bone c = b.bone("cover", 0, 7, 0);
        Coat stripe = cream.side(Coat.ALL, (f, x, y, z, u, v, w, h) -> (Math.floorMod(z, 8) < 4 ? cream : Coat.cloth(Coat.ramp(0x4E8A86))).at(f, x, y, z, u, v, w, h));
        c.box(-8, 0, -12, 1, 6, 25, stripe).box(7, 0, -12, 1, 6, 25, stripe).box(-7, 6, -12, 2, 2, 25, stripe).box(5, 6, -12, 2, 2, 25, stripe).box(-5, 8, -12, 10, 1, 25, stripe);
        c.box(-7, 0, 12, 14, 6, 1, stripe.shade(-1)).box(-5, 6, 12, 10, 2, 1, stripe.shade(-1)).over(7, 1, -3, 1, 4, 5, .2, Coat.cloth(Coat.ramp(0xC8843A)));
        // What can be seen in the front of it.
        b.box(-6, 2, -9, 5, 6, 5, Coat.wood(Coat.ramp(0x8A5E38)).edge(iron)).box(0, 2, -10, 6, 4, 6, Coat.cloth(Coat.ramp(0x8A4A5E))).box(1, 6, -9, 4, 3, 4, 0, 20, 0, Coat.mail(Coat.ramp(0xB08A4A))).box(-5, 8, -8, 3, 3, 3, Coat.plate(Coat.ramp(0xB86A3A)));
        Model.Bone l = b.bone("lamp", -7.5, 9, -14);
        l.box(-.5, -1, -.5, 1, 1, 1, iron).box(-1.5, -5, -1.5, 3, 4, 3, Coat.plate(Coat.ramp(0xBC8C3A)).side(Coat.ROUND, (f, x, y, z, u, v, w, h) -> u == 1 && v > 0 && v < 3 ? 0xFFFFD88A : Coat.ramp(0xBC8C3A)[2]));
        model.mark("light", l, 0, -3, 0);
        wheel(b.bone("wheelR", 9.5, 0, 0), 0, plank, iron, red);
        wheel(b.bone("wheelL", -9.5, 0, 0), -1, plank, iron, red);
        // On its back in the road.
        wheel(model.root("loose", 17, .6, 9).turned(0, 30, 90), -.5, plank, iron, red);
        ready();
        left = model.get("wheelL").index;
        right = model.get("wheelR").index;
        loose = model.get("loose").index;
        cover = model.get("cover").index;
        dangle("lamp", 0, -4, 0, 20, 2, 320, 50);
        size = new Size(1.2, 1.5, 1.2);
    }

    private static void wheel(Model.Bone b, double x, Coat wood, Coat iron, Coat hub) {
        b.cut(x, -8, -8, 1, wood.ink("ih", 0x7A7E86, 0xB0443A),
                "     iiiiii     ",
                "   ii444444ii   ",
                "  i4433  3344i  ",
                " i443 3  3 344i ",
                " i43  3  3  34i ",
                "i433   33   334i",
                "i4  33 33 33  4i",
                "i4    3hh3    4i",
                "i4    3hh3    4i",
                "i4  33 33 33  4i",
                "i433   33   334i",
                " i43  3  3  34i ",
                " i443 3  3 344i ",
                "  i4433  3344i  ",
                "   ii444444ii   ",
                "     iiiiii     ");
        b.box(x - .5, -1, -1, 2, 2, 2, hub);
    }

    @Override
    protected void live(Pose p, Motion m, State s) {
        float off = m.extra, k = off * off, turn = (float) ((m.walked * 2) % (2 * Math.PI)), jolt = Math.min(1, Math.abs(m.forward));
        p.set[left * 9] -= turn;
        p.set[right * 9] -= turn;
        // Every stone in the road.
        float t = m.walked * 1.3f;
        turn(p, hip, wave(t * .7) * 1.2 * jolt, 0, wave(t * .43) * 1.6 * jolt - 16 * k);
        turn(p, cover, 0, 0, wave(t * .43 + .1) * 1.4 * jolt);
        move(p, hip, 0, Math.abs(wave(t)) * .3 * jolt - 2.7 * k, 0);
        if (off > .5f) for (int i = 6; i < 9; i++) p.set[right * 9 + i] = .001f;
        else for (int i = 6; i < 9; i++) p.set[loose * 9 + i] = .001f;
    }

    /** Kick it as hard as you like. */
    @Override
    protected void react(Pose p, Motion m, State s) {
        turn(p, hip, 0, 0, wave(m.struck * 2) * 2 * m.struck);
    }
}
