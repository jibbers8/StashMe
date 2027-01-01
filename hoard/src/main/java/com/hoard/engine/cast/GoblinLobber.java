package com.hoard.engine.cast;

import com.hoard.engine.model.Coat;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Paint;
import com.hoard.engine.model.Pose;

/** Small, singed and delighted: short legs, a great round head, and arms it could tie its shoes with if it had any. The basket on its back is full of fire, and it has thought no further than that. */
public final class GoblinLobber extends Goblin {
    private final int pot, held, spark;

    public GoblinLobber() {
        super("goblin lobber", Coat.ramp(0xA89C3C, .8));
        restless = 3;
        hunch = 24;
        walkStride = .74f;
        runStride = 1.5f;
        readyHunch = 14;
        runHunch = 30;
        Coat sack = Coat.cloth(Coat.ramp(0x9A8458)), dark = Coat.leather(DARK_HIDE), hide = Coat.leather(HIDE), soot = Coat.flat(Coat.ramp(0x3A332C));
        bottom(5.6, 7, 5, sack, sack.shade(-1), 2);
        loincloth(sack, 5, 2, 2.5);
        trunk(7, 6, 5, skin);
        // An apron with burns in it.
        chestBone.over(-3.5, -1, -2.5, 7, 7, 5, .35, dark.ink("ok", 0xFF8A2A, 0x1A1410).on(Paint.NORTH, 1, 2, "kk...", "k..k.", "...kk", ".....").open());
        arms(4.4, 5, 5.5, 5.5, sack);
        for (int i = -1; i <= 1; i += 2) model.get(i > 0 ? "foreR" : "foreL").over(-1, -4, -1, 2, 4, 2, .7, hide.top(1, Coat.flat(Coat.ramp(0x9A8458))));
        skull = 10;
        scowl = -20;
        tusk = 1;
        lobe = 4;
        face = new String[]{"..5....5..", "111....111", "1yk0..0ky1", "1yy1..1yy1", "322....223", "5.1....1.5"};
        head(6, -1.5, 1, 30, 1);
        // Goggles, a leather cap, and what is left of its hair, still smoking.
        headBone.over(-5, 4, -5, 10, 4, 7, .4, hide.torn(1));
        Coat rim = Coat.plate(Coat.ramp(0xB07C34)), glass = Coat.flat(Coat.ramp(0xB8742A)).ink("wg", 0x80FFF0B0, 0xFFE0A850);
        headBone.over(-5, 3.4, -5.8, 10, 1, 8, .45, dark.open());
        for (int i = -1; i <= 1; i += 2) {
            Model.Bone eye = headBone.side(i, "goggle", 2.6, 4, -6.2).joined();
            eye.box(-2.5, -2.5, -1.6, 5, 5, 2, rim.side(Paint.NORTH, glass.edge(rim).on(Paint.NORTH, 1, 1, "wg.", "g..", "..1")));
        }
        Coat hair = Coat.fur(Coat.ramp(0x4A3A30));
        headBone.front(-3, 7.8, -2, 1, hair, "4 .  .", ". . ..", "......").front(-2, 7.8, 0, 1, hair, " . . ", ". ...", ".....");
        // The basket.
        Model.Bone basket = chestBone.bone("basket", 0, 1, 3).turned(-6, 0, 0);
        Coat wicker = Coat.mail(Coat.ramp(0xA07A44)).band(1, 1, Coat.flat(Coat.ramp(0x7A5A30))).band(5, 1, Coat.flat(Coat.ramp(0x7A5A30)));
        basket.box(-4, -2, 0, 8, 8, 6, wicker.side(Paint.UP, soot)).box(-4.5, 5.6, -.5, 9, 1, 7, Coat.shaft(Coat.ramp(0xB08A50)).side(Paint.UP, soot));
        Coat clay = Coat.skin(Coat.ramp(0xA8603A)).ink("ky", 0x2A1C14, 0xC0FFC040);
        for (int i = 0; i < 3; i++) {
            double x = i == 0 ? -3.4 : i == 1 ? .6 : -1.4, z = i == 2 ? 3 : .6;
            basket.box(x, 5.5, z, 3, 3, 3, i * 7 - 6, i * 22, 9 - i * 9, clay.on(Paint.UP, 0, 0, "...", ".k.", "...")).box(x + 1, 8.4, z + 1, 1, 1, 1, Coat.flat(ROPE));
        }
        // Slow-match on canes, far over its head, and every one of them alight: whoever sees three red points at night had better move.
        double[][] cane = {{-3.4, 13, 10}, {.2, 16, -3}, {3, 11, -14}};
        for (double[] c : cane) basket.box(c[0] - .5, 5, 4.5, 1, (int) c[1], 1, -4, 0, c[2], Coat.shaft(Coat.ramp(0x8A6A40))).box(c[0] - .5 - c[2] * .1, 4.5 + c[1], 4.2, 1, 2, 1, -4, 0, c[2], Coat.glow(0xFF5A1E, 230));
        for (int i = -1; i <= 1; i += 2) chestBone.over(i > 0 ? 1.5 : -2.5, 0, -2.5, 1, 6, 5, .5, hide);
        // The one it is about to let go of.
        Model.Bone p = model.get("handR").bone("pot", 0, 0, -3);
        p.box(-2, -2, -2, 4, 4, 4, clay.band(1, 1, Coat.flat(Coat.ramp(0x6E3A26)))).box(-1, 2, -1, 2, 1, 2, clay.shade(-1)).box(-1, 1.6, -2.6, 2, 1, 1, clay);
        Model.Bone fuse = p.bone("fuse", 0, 3, 0);
        fuse.box(-.5, 0, -.5, 1, 1, 1, Coat.flat(ROPE)).box(-.5, 1, -.5, 1, 2, 1, Coat.glow(0xFFB030, 230));
        Coat torch = Coat.wood(Coat.ramp(0x6A4A30));
        Model.Bone brand = model.get("handL").bone("brand", 0, 0, 0);
        brand.box(-.5, -.5, -5, 1, 1, 8, torch).box(-1, -1, -7, 2, 2, 3, soot);
        flame(brand, "fire", 0, .6, -6, 2, 0xFF7A1E, 0xFFD060);
        model.mark("pot", p, 0, 0, 0).mark("flame", brand, 0, 0, -8).mark("tip", brand, 0, 0, -8).mark("eyes", headBone, 0, 4, -7).mark("mouth", headBone, 0, 1, -7);
        ready();
        held = p.index;
        spark = fuse.index;
        pot = dial("pot");
        legs(4, 1);
        limbs.get(footR).readyOut = limbs.get(footL).readyOut = 1;
        limbs.get(footL).readyFront = 2;
        readyTurn = -12;
        arms(hand(5.6, -2.2, -2, 0, 24, 0), hand(6, 4.5, -2, 0, 45, 0), hand(6.5, 3, 1, 0, 30, 0), hand(-5.6, -2.6, -4, 10, 24, 0), hand(-5, 3, -6, 0, 40, 0), hand(-6.5, 3, -1, 20, 50, 0));
        loose();
        behind(.03, "head");
        size = new Size(.7, 1.25, 1).part("head", -5, 0, -7, 10, 9, 9, 1.6).part("chest", -3.5, 0, -2.5, 7, 7, 6, 1).part("hip", -3.5, -5, -2.5, 7, 7, 5, 1).part("basket", -4, -2, 0, 8, 10, 6, 2);

        // The lit pot is held up as high as it goes, clear of its head, where anybody can see it. Lights it, thinks about it a moment too long, throws it as high as it can.
        act(new Act("lob", .95, 1, 1.6, 16, 10)).holds(.12, .3)
                .key(.25, "chest -6 6 0 | head 6 -10 0 | handR@ 3 4 -8 30 0 0 | handL@ -3 5 -8 -36 10 0")
                .key(.42, "chest -4 4 0 | head 8 -8 8 | handR@ 2.6 4.2 -8 30 0 0 | handL@ -1.4 6.5 -8 -40 0 0 | jaw -14 0 0")
                .key(.62, "chest 12 -16 -6 | hip 4 -6 0 | hip+ 1 -1 2 | head -4 16 6 | handR@ 9 12 0 0 26 0 | handL@ -7 6 -7 0 30 0 | footL@ 0 1.4 -2 0 14")
                .key(.84, "chest 20 -20 -8 | hip 6 -8 0 | hip+ 1.4 -1.4 2.6 | head -12 20 8 | handR@ 8.4 14.6 1.6 0 34 0 | handL@ -7 8 -6 0 40 0 | footL@ 0 2 -3 0 20 | jaw -34 0 0")
                .key(.96, 'i', "chest -10 24 8 | hip -6 14 0 | hip+ 0 1 -2 | head 16 -20 -4 | handR@ 4 13 -6 0 40 0 | handL@ -8 2 3 40 20 0 | footL@ 0 0 -4 0 0 | footR@ 0 1 1 0 -30 | #pot 0")
                .key(.965, 'l', "#pot 1")
                .key(1.1, 'o', "chest -20 36 12 | hip -8 18 0 | hip+ 0 -.6 -2 | head 26 -30 -6 | handR@ -2 5 -9 30 -30 0 | footR@ 0 1 -2 0 -20 | #pot 1")
                .key(1.3, "chest 4 6 0 | hip 0 4 0 | head 26 -6 0 | handR@ 4 9 -5 20 20 0 | handL@ -4 9 -5 -20 40 0 | hip+ 0 .6 0 | footR@ 0 0 0 0 0 | footL@ 0 0 0 | jaw -30 0 0 | #pot 1")
                .key(1.42, 'l', "#pot 1 | handR@ 5.5 4 2 0 40 0")
                .key(1.43, 'l', "#pot 0");
        act(new Act("shove", .42, .54, 1, 1.5, 80).going(.32, .5, .4))
                .key(.2, "chest 8 0 0 | hip+ 0 -1.4 2 | head -4 0 0 | handR@ 4 4 -1 0 60 0 | handL@ -4 4 -1 0 60 0")
                .key(.32, "chest 12 0 0 | hip+ 0 -2 2.6 | head -8 0 0 | handR@ 4 4 0 0 60 0 | handL@ -4 4 0 0 60 0 | footL@ 0 1 -1")
                .key(.44, 'i', "chest -14 0 0 | hip -8 0 0 | hip+ 0 -.6 -2.4 | head 14 0 0 | handR@ 3 6 -9.5 0 60 0 | handL@ -3 6 -9.5 0 60 0 | footL@ 0 0 -8 | footR@ 0 0 0 | jaw -36 0 0")
                .key(.54, 'o', "chest -18 0 0 | hip -8 0 0 | hip+ 0 -.8 -2.8 | head 18 0 0 | handR@ 3 6 -10 0 60 0 | handL@ -3 6 -10 0 60 0 | footR@ 0 0 -2 0 -20")
                .key(.74, 's', "chest -10 0 0 | hip -4 0 0 | hip+ 0 -.8 -1.4 | head 10 0 0 | handR@ 4 5 -7 0 50 0 | handL@ -4 5 -7 0 50 0 | footR@ 0 0 -6.4 0 0");
    }

    /** Cannot wait: up and down on its toes. */
    @Override
    protected void live(Pose p, Motion m, State s) {
        super.live(p, m, s);
        float k = idle(m, s) * (1 - s.going), hop = Math.abs(wave(m.time * 1.3f)) * Math.max(0, wave(m.time * .11f + m.seed * .37f));
        move(p, hip, 0, hop * 1.1 * k, 0);
        turn(p, head, hop * 7 * k, 0, 0);
    }

    @Override
    protected void after(Pose p, Motion m, State s) {
        super.after(p, m, s);
        float gone = s.dial(pot) > .5f ? .001f : 1, lit = m.alert > .3f || m.act != null ? 1 : .001f;
        for (int i = 6; i < 9; i++) {
            p.set[held * 9 + i] = gone;
            p.set[spark * 9 + i] = lit;
        }
        if (lit == 1) p.set[spark * 9 + 7] = .8f + .35f * wave(m.time * 7.3f) * wave(m.time * 4.1f + .2f);
    }
}
