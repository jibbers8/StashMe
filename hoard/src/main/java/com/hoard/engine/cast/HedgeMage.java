package com.hoard.engine.cast;

import com.hoard.engine.model.Coat;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Pose;

import static com.hoard.engine.model.Coat.*;

/** Ambrose Tull's last apprentice but two. Left with the hat, the good spellbook and a grievance. Goes out like a lamp in one place and comes on in another. */
public final class HedgeMage extends Person {
    private final int gone;

    public HedgeMage() {
        super("hedge mage", FAIR);
        restless = 2;
        walkSpeed = 1.6f;
        runSpeed = 4.6f;
        readyHunch = 14;
        int[] robe = ramp(0x4E6A58, .95), patch = ramp(0xB0703A), plum = ramp(0x7A3E62);
        Coat cloth = cloth(robe), other = cloth(patch);
        shape(12, 7, 10, 4, 3, 1);
        legs(3, cloth(ramp(0x40384A)), leather(LEATHER), 3).top(cloth(ramp(0x8E8468)), cloth).sleeves(cloth.patches(7, false, other), false);
        chestBone.over(-3.5, 0, -2, 7, 10, 4, .5, cloth.on(com.hoard.engine.model.Paint.NORTH, 2, 0, "___", "___", "_._", "_._", "...", "...", "pp.", "pp.").ink("p", patch[3]));
        skirts(cloth.patches(9, false, other).bottom(1, cloth(plum)).torn(2), 8, 5, 10);
        belt(leather(DARK), 0xC0913F);
        // Bottles, and none of them labelled.
        hipBone.box(3.6, -3, -1.6, 2, 3, 2, Coat.glow(0x9BE05A, 120)).box(4.1, 0, -1.1, 1, 1, 1, wood(ramp(0x9A7A4E))).box(3.8, -2, 1, 2, 2, 2, Coat.glow(0xE0589A, 110)).box(4.3, 0, 1.5, 1, 1, 1, wood(ramp(0x9A7A4E)));
        face(0x5E8A3E, 0x6A3A22, 1, 1, 3).hair(fur(ramp(0xA85A2A)), 6, "3......3", "33.33.33", "3_3__3_3");
        beard(fur(ramp(0xA85A2A)), 2, 1, false);
        // The hat was made for a larger head, and has been mended with a fork.
        Coat felt = cloth(plum);
        headBone.box(-7, 7, -7, 14, 1, 13, 4, 0, 5, felt.shade(-1).torn(1)).over(-4, 7.6, -4, 8, 3, 8, .5, 4, 0, 5, felt.band(2, 1, leather(DARK)));
        Model.Bone point = headBone.bone("point", 0, 10.6, 0).joined().turned(-14, 0, 8);
        point.box(-3, 0, -3, 6, 4, 6, felt).box(-1.6, 1, -3.4, 3, 3, 1, other).box(-3.6, -.6, -1, 1, 4, 1, plate(STEEL));
        Model.Bone flop = point.bone("flop", 0, 4, .6).joined().turned(-40, 0, 12);
        flop.box(-2, 0, -2, 4, 4, 4, felt.shade(1)).box(-1, 4, -1, 2, 3, 2, felt);
        // A branch with somebody's doorknob on it, and the doorknob is annoyed.
        Model.Bone w = model.get("handR").bone("wand", 0, 0, 0);
        w.box(-.5, -.5, -8, 1, 1, 11, wood(ramp(0x6A4A32))).box(-.5, .4, -10, 1, 1, 3, wood(ramp(0x6A4A32))).box(-1.5, -.5, -10, 1, 1, 3, wood(ramp(0x6A4A32)));
        Model.Bone knob = w.bone("knob", 0, 0, -11);
        knob.box(-1.5, -1.5, -1.5, 3, 3, 3, flat(ramp(0x9ED84A, .8)).side(ALL, Coat.glow(0x9ED84A, 170)).ink("wk", 0xF0F6FFD0, 0x3A5A1E).on(com.hoard.engine.model.Paint.NORTH, 0, 0, "w.k", "...", "kk.").on(com.hoard.engine.model.Paint.UP, 0, 0, "ww.", "w..")).box(-1, -1, 1.4, 2, 2, 1, plate(BRASS));
        // The good spellbook, open on the other hand.
        Model.Bone book = model.get("handL").bone("book", 0, 1.8, -1.6).joined().turned(20, 0, 0);
        Coat page = flat(ramp(0xE6DAB8, .5)).ink("k", 0x5A4636);
        book.box(-4, -1, -3, 8, 1, 6, leather(plum)).box(-3.6, -.4, -2.6, 3, 1, 5, 0, 0, 8, page.on(com.hoard.engine.model.Paint.UP, 0, 1, "kk.", "...", ".kk")).box(.6, -.4, -2.6, 3, 1, 5, 0, 0, -8, page.on(com.hoard.engine.model.Paint.UP, 0, 0, "k.k", "...", "kkk"));
        model.mark("tip", knob, 0, 0, 0).mark("middle", chestBone, 0, 3, 0);
        ready();
        gone = dial("gone");
        legs(3.5, 1.5);
        readyTurn = -16;
        arms(hand(6, -.6, -2, 0, -20, 0), hand(6, 6, -5, 10, 60, 0), hand(6.4, 3, -2, 0, 40, 0), hand(-5, 3, -6, -10, 0, 0), hand(-4, 5, -7.4, -10, 0, 0), hand(-5, 5, -5, -10, 0, 0));
        hangSkirts(10);
        dangle("flop", 0, 6, 0, 90, 6, 120, 60);
        dangle("point", 0, 4, 0, 200, 9, 60, 24);
        behind(.03, "head");
        size = new Size(.75, 1.9, 1.6).part("head", -4.5, 0, -5, 9, 10, 9, 1.6).part("chest", -4, 0, -3, 8, 11, 6, 1).part("hip", -4, -12, -3, 8, 14, 6, .8);
        act(new Act("bolt", .62, .68, 1.2, 20, 6)).walking()
                .key(.25, "chest 6 -26 0 | hip+ 0 -.6 1.6 | head -4 24 0 | handR@ 7.5 9 0 -10 90 0").key(.52, "chest 10 -34 0 | hip+ 0 -1 2.2 | head -8 32 0 | handR@ 7 12 2.5 0 130 0 | jaw -16 0 0")
                .key(.63, 'i', "chest -8 16 0 | hip+ 0 -1.6 -2.6 | head 6 -14 0 | handR@ 2.4 9 -10 6 6 0 | jaw -30 0 0").key(.85, 's', "chest -6 12 0 | head 4 -10 0 | handR@ 2.6 8.4 -9.4 8 12 0 | jaw -8 0 0");
        // Three, out of the book. He has to read it out.
        act(new Act("fan", 1, 1.3, 2, 14, 60)).walking()
                .key(.3, "chest -8 10 0 | head -10 14 0 | handL@ -1.6 8 -7.6 -20 -20 0 | handR@ 6 5 -4 0 80 0 | jaw -10 0 0").key(.7, "chest -10 14 0 | head -14 16 4 | handR@ 7 13 -2 0 100 0 | jaw -26 0 0 | hip+ 0 -1 1").key(.92, "chest 8 -44 0 | hip 0 -14 0 | head -4 40 0 | handR@ 8 9 2 -70 20 0 | hip+ 0 -1 2")
                .key(1.04, 'i', "chest -4 -10 0 | head 4 8 0 | handR@ 6 8 -8 -34 8 0 | jaw -34 0 0 | hip+ 0 -2 -1").key(1.28, 'l', "chest -6 44 4 | hip 0 14 0 | head 4 -38 0 | handR@ -4 8 -8.4 44 8 0").key(1.55, 's', "chest -4 34 2 | head 2 -28 0 | jaw -6 0 0");
        // Down into the hat; where he comes out he says hah.
        act(new Act("blink", 9, 9, .42, 0, 0)).holds(.03, .02).key(.14, 'o', "chest -20 0 0 | hip+ 0 -5 0 | head 16 0 0 | handR@ 3 10 -6 30 90 0 | handL@ -3 10 -6 -10 0 0").key(.41, 'i', "chest -10 0 0 | hip+ 0 2 0 | hip 0 200 0 | #gone 1 | handR@ 2 14 -3 0 90 0 | handL@ -2 14 -3 0 0 0 | footR@ -1.6 4 0 200 -40 | footL@ 1.6 4 0 200 -40");
        act(new Act("appear", 9, 9, .55, 0, 0)).holds(.001, .2).key(.001, 'l', "#gone 1 | hip 0 -160 0 | hip+ 0 3 0 | footR@ -1.6 4 0 -160 -40 | footL@ 1.6 4 0 -160 -40 | handR@ 2 14 -3 0 90 0 | handL@ -2 14 -3 0 0 0").key(.16, 'o', "#gone 0 | hip 0 0 0 | hip+ 0 -3 0 | footR@ 1 0 1 0 0 | footL@ -1 0 -1 0 0 | handR@ 9 11 -2 -40 60 0 | handL@ -9 9 -2 20 0 0 | jaw -40 0 0 | head 14 0 0").key(.34, 's', "hip+ 0 -1 0 | jaw -20 0 0");
    }

    @Override
    protected void after(Pose p, Motion m, State s) {
        super.after(p, m, s);
        float g = s.dial(gone);
        if (g <= 0) return;
        // Thinner and taller until there is only a line.
        p.set[hip * 9 + 6] = p.set[hip * 9 + 8] = Math.max(.001f, 1 - g);
        p.set[hip * 9 + 7] = 1 + g * .5f;
    }
}
