package com.hoard.engine.cast;

import com.hoard.engine.model.Coat;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Paint;

/** The plain sort, of whom there are always more. No face was handed out to these: it ran, and they have gone on without. Two and a half times as long as himself, what he holds, and it is always level. */
public final class GildedPike extends Gilded {
    public GildedPike() {
        super("gilded pike");
        uniform(pale, 8, false);
        runSpeed = 4.8f;
        headBone.box(-4, 0, -4, 8, 8, 8, soot);
        // Poured over the top of him, and let run.
        headBone.over(-4, 1, -4, 8, 8, 8, .5, poured(lacquer).on(Paint.NORTH, 0, 0, "........", "........", "........", "........", "........", "........", "........", "........")).box(-3, 8.6, -3, 6, 1, 6, gold);
        headBone.front(-3.5, .5, -5.3, 1, gold.ink("sk", EMBER, INK), "..444..", ".44444.", ".4kkk4.", ".4ksk4.", ".4kkk4.", ".44444.", "..4.4..", "..3.4..", "....3..");
        chestBone.over(-4.5, 6, -2.5, 9, 4, 5, .6, gold.ink("sk", EMBER, INK).on(Paint.NORTH, 2, 0, "..k..", ".kk..", ".sk..", "..k.."));
        // A half sun at each shoulder, flat as plates.
        for (int i = 1; i >= -1; i -= 2) pad(i).over(-2.5, -.5, -2.5, 5, 2, 5, .6, gold).box(-1, 1.4, -2, 2, 2, 4, gold.shade(-1));
        Model.Bone s = model.get("handR").bone("blade", 0, 0, 0).box(-.5, -.5, -25, 1, 1, 42, Coat.shaft(Coat.ramp(0x4A3430)));
        s.cut(-.5, -2.5, -34, 1, gold.ink("e", 0xF6D898), "   eeee..", " ee.....1", "e........", " 11.....1", "   1111..").box(-1, -1, -25, 2, 2, 3, gold).over(-.5, -5, -22, 1, 5, 6, 0, wine.torn(2));
        model.mark("tip", s, 0, 0, -34).mark("root", s, 0, 0, -14);
        ready();
        legs(4, 2);
        stance(1, 9);
        readyTurn = -30;
        dressed(8);
        size = new Size(.7, 2, 1.65).part("head", -4.5, 0, -5, 9, 9, 9, 1.6).part("chest", -4.5, 0, -3, 9, 11, 6, 1).part("hip", -4.5, -13, -3, 9, 15, 6, .8);
        thrust(.7, 1.4, 4.4, 1, 1.4);
        sweep(.74, 1.5, 3.7, 1, .5);
        climb();
    }
}
