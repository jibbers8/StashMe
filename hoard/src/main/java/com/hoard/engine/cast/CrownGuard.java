package com.hoard.engine.cast;

import com.hoard.engine.model.Coat;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Paint;

/** One of the thirty-nine hats that are still worn in Highwick. He has a mother in the town, he has never done this before, and he stays where he was put. */
public final class CrownGuard extends Soldier {
    static final int[] BLUE = Coat.ramp(0x2C437E, .95), GOLD = Coat.ramp(0xCF9A3A);
    static final Coat MAIL = Coat.mail(Coat.ramp(0x7E848C));

    public CrownGuard() {
        super("crown guard");
        wears(this, 9);
        face(0xC99472, 0x3E5A6A, 0x6B4028, false, 0);
        // The hat. It is a good hat, and everybody in the world knows what it is for.
        Coat hat = Coat.plate(STEEL);
        headBone.over(-4, 1, -2, 8, 5, 6, .4, MAIL).over(-4, 6, -4.5, 8, 3, 8, .5, hat).over(-5.5, 6, -6, 11, 1, 11, .2, hat.shade(1)).over(-2.5, 9, -3, 5, 1, 5, .3, hat.shade(1));
        pauldrons(Coat.plate(STEEL), 5, .35);
        Model.Bone s = shaft(20, 15, Coat.shaft(Coat.ramp(0x7A5A3E)));
        s.cut(-.5, -1.5, -27, 1, Coat.plate(STEEL), "  .....", "55555555", "  .....").box(-1, -1, -21, 2, 2, 2, Coat.plate(BRASS)).over(-.5, -4, -19, 1, 4, 5, 0, Coat.cloth(BLUE).torn(1));
        model.mark("tip", s, 0, 0, -27).mark("root", s, 0, 0, -10);
        // Straight at the top and a point at the foot, and the candle on it as large as it will go.
        Coat field = Coat.cloth(BLUE).ink("ksg", 0xF4E3B0, 0xE88F2E, 0xC08A34);
        model.get("handL").bone("shield", 0, 0, 0).front(-5.5, -8, -2.5, 1, field,
                "ggggggggggg", "g.........g", "g....s....g", "g...sks...g", "g...sks...g", "g....s....g", "g...kkk...g", "g...kkk...g", "g...kkk...g", "g...kkk...g", "g..kkkkk..g", " g.......g ", " g.......g ", "  g.....g  ", "   gg.gg   ", "     g     ")
                .box(-3, -.5, -1.6, 6, 1, 1, Coat.leather(DARK));
        shielded();
        hangSkirts(9);
        sized(1.95, 1);
        stab(.6, 1.25, 3.1, .9);
        bash(.74, 1.5, 2, 1);
        cheer();
    }

    /** What the Queen's people have on, bowmen and all: mail, and over it her blue with the candle. */
    static void wears(Soldier o, int down) {
        Coat blue = Coat.cloth(BLUE), hose = Coat.cloth(Coat.ramp(0x4E4A44)), glove = Coat.leather(LEATHER);
        o.dress(hose, Coat.leather(DARK), 5, MAIL, MAIL, glove, down);
        o.chestBone.over(-4, 0, -2.5, 8, 10, 5, .55, blue.on(Paint.NORTH, 1, 1, CANDLE).ink("ks", 0xF0DDA8, 0xE88F2E).bottom(1, Coat.cloth(GOLD)));
        o.hipBone.over(-4, 1, -2.5, 8, 2, 5, .7, Coat.leather(LEATHER).ink("b", 0xBC8C3A).on(Paint.NORTH, 3, 0, "bb", "bb"));
        // The blue goes on below the belt, and the mail shows under that.
        o.model.get("skirt").over(-4, -down + 2, -.9, 8, down - 1, 1, .1, blue.bottom(1, Coat.cloth(GOLD)).torn(1));
        o.model.get("train").over(-4, -down + 2, -.1, 8, down - 1, 1, .1, blue.shade(-1).bottom(1, Coat.cloth(GOLD)).torn(1));
    }
}
