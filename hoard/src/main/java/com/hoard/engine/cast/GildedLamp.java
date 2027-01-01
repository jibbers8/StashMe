package com.hoard.engine.cast;

import com.hoard.engine.model.Coat;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Paint;

/** Every sixth of them carries a piece of it on a pole, so that the others need never be out of its light. It is not a lamp to read by. What it is put down on goes on burning. */
public final class GildedLamp extends Gilded {
    public GildedLamp() {
        super("gilded lamp");
        uniform(wine, 11, true);
        headBone.box(-4, 0, -4, 8, 8, 8, soot);
        // A cowl, and nothing under it that could be dazzled.
        headBone.over(-4, 0, -4, 8, 9, 8, .6, pale.on(Paint.NORTH, 0, 0, "44444444", "3......3", "3.____.3", "2.____.2", "2.____.2", "2.____.2", "1.____.1", "1.____.1", "1.____.1").side(Paint.DOWN, NOTHING).torn(1));
        headBone.front(-2, 1.5, -5, 1, gold.ink("sk", EMBER, INK), "4444", "4..4", "k44k", "4444", "4kk4", "3443");
        chestBone.over(-5, 7, -3, 10, 4, 6, .9, pale.torn(2).bottom(1, gold));
        Model.Bone s = model.get("handR").bone("blade", 0, 0, 0).box(-.5, -.5, -22, 1, 1, 37, Coat.shaft(Coat.ramp(0x3E2C2A)));
        // Half a sun in a cage, its flat side down.
        s.box(-1, -1, -23, 2, 2, 2, gold);
        s.front(0, 0, 0, 1, gold, " ");
        Model.Bone cage = s.bone("cage", 0, 0, -27);
        cage.box(-3, -3, -3, 6, 6, 5, Coat.glow(0xFFB04A, 235)).box(-2, -2, -4, 4, 4, 7, Coat.glow(0xFFE2A0, 250));
        for (int i = -1; i <= 1; i += 2) cage.box(i * 3.5 - .5, -3.5, -3.5, 1, 7, 6, gold.open()).box(-3.5, i * 3.5 - .5, -3.5, 7, 1, 6, gold.open());
        cage.box(-1, -1, -6, 2, 2, 2, gold).box(-.5, -.5, -8, 1, 1, 2, gold);
        for (int i = 0; i < 5; i++) {
            double a = Math.PI * i / 4;
            cage.box(Math.cos(a) * 5.4 - .5, Math.sin(a) * 5.4 - .5, -1.5, 1, 1, 2, gold);
        }
        model.mark("tip", cage, 0, 0, -4).mark("root", s, 0, 0, -12).mark("light", cage, 0, 0, 0);
        ready();
        legs(4, 2);
        stance(1, 8);
        // Carried upright and high, and never let down except on somebody.
        arms(hand(6, 4, -5, 0, 84, 0), hand(5, 6, -6, 0, 66, 0), hand(6, 5, -5, 0, 74, 0), hand(-6.5, -1.5, -2, 0, 0, 0), hand(-5, 3, -7, 0, 20, 0), hand(-6, 2, -4, 0, 0, 0));
        dressed(11);
        size = new Size(.75, 2.05, 1.7).part("head", -4.5, 0, -5, 9, 9, 9, 1.6).part("chest", -5, 0, -3.5, 10, 11, 6.5, 1).part("hip", -4.5, -13, -3, 9, 15, 6, .8);
        chop(.95, 1.85, 3.3, 1, 8, .8);
        sweep(.78, 1.6, 3.4, 1, .6);
    }
}
