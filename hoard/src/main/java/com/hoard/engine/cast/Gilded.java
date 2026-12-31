package com.hoard.engine.cast;

import com.hoard.engine.model.Coat;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Paint;

/**
 * They went west to see it set, and it did not. Eleven years of standing in front of the sun: gold to the skin, white cloth gone the
 * colour of cream, and a mask, because after a while the face is not the part of you that is looking.
 */
abstract class Gilded extends Plated {
    static final int[] GOLD = Coat.ramp(0xDC8F38, 1.05), CREAM = Coat.ramp(0xD8C6A2, .85), WINE = Coat.ramp(0x7C2A38, .95), BURNT = Coat.ramp(0x6E4636);
    static final int SUN = 0xFFFF9A2E;
    /** Whatever light there is, it gives a little of its own back. Without it gold in the shade is olive green. */
    private static int[] shining() {
        int[] g = GOLD.clone();
        for (int i = 1; i < g.length; i++) g[i] = g[i] & 0xFFFFFF | 14 + 4 * i << 24;
        return g;
    }

    protected final Coat gold = Coat.plate(shining()), cream = Coat.cloth(CREAM), wine = Coat.cloth(WINE), lacquer = Coat.plate(Coat.ramp(0x43262E)), burnt = Coat.skin(BURNT);

    protected Gilded(String name) {
        super(name);
        // Very upright. It is a parade that never ended.
        restless = .25f;
        breath = .7f;
        hunch = -3;
        readyHunch = 4;
        runHunch = 15;
        bob = .8f;
        sway = .3f;
        twist = 5;
    }

    /** The same body in the same uniform, armoured this much: 0 a tunic and a collar, 1 breast and shoulders, 2 everything. */
    protected void uniform(int much) {
        joints(13, 2.5, 2.5, 5.8, 8.6, 5.4, 5.4, 11, -.3);
        hipBone.box(-4, -1, -2.5, 8, 4, 5, cream.shade(-1));
        hipBone.over(-4, 1, -2.5, 8, 2, 5, .6, wine.ink("g", GOLD[4]).on(Paint.NORTH, 3, 0, "gg", "gg").band(0, 1, gold));
        both("leg", b -> b.box(-1.5, -5.5, -1.5, 3, 6, 3, burnt));
        both("shin", b -> b.box(-1.5, -5, -1.5, 3, 6, 3, burnt).over(-1.5, -5, -1.5, 3, 5, 3, .45, gold.band(0, 1, lacquer).on(Paint.NORTH, 1, 1, "5", "5", "5")));
        both("foot", b -> b.box(-1.5, -1.5, -4, 3, 2, 6, burnt.shade(-1)).over(-1.5, -1.5, -4, 3, 1, 6, .3, gold.shade(-1)));
        skirts(cream.bottom(2, gold).ink("w", WINE[3]).on(Paint.NORTH, 1, 2, ".w.ww.w.", ".w.ww.w.", ".w.ww.w.", ".w.ww.w.", ".w.ww.w."), 9, 5, 9);
        chestBone.box(-4.5, 0, -2.5, 9, 10, 5, cream.ink("w", WINE[3]).on(Paint.NORTH, 3, 2, "w.w", "w.w", "w.w", "w.w", "w.w", "w.w"));
        chestBone.box(-1.5, 9, -1.5, 3, 2, 3, burnt);
        chestBone.over(-5, 8, -3, 10, 2, 6, .5, gold.ink("r", WINE[4]).on(Paint.NORTH, 1, 0, "r..rr..r"));
        if (much > 0) {
            chestBone.over(-4.5, 3, -2.5, 9, 6, 5, .5, gold.on(Paint.NORTH, 0, 0, "...5555..", "..5.66.5.", "..5.66.5.", "...5555..", "2..2..2.2").shade(0));
            chestBone.box(-1.5, 4.6, -3.8, 3, 3, 1, Coat.glow(SUN & 0xFFFFFF, 60)).over(-1.5, 4.6, -3.6, 3, 3, 1, .6, gold.shade(1).open());
        }
        both("arm", b -> b.box(-1.5, -5, -1.5, 3, 6, 3, burnt).over(-1.5, -2, -1.5, 3, 3, 3, .4, cream.bottom(1, gold)));
        if (much > 0) pauldrons(gold.band(2, 1, lacquer), 5, .6);
        both("fore", b -> b.box(-1.5, -4.6, -1.5, 3, 5, 3, burnt).over(-1.5, -4, -1.5, 3, 4, 3, .4, gold.band(1, 1, lacquer).band(3, 1, gold.shade(1))));
        both("hand", b -> b.box(-1.5, -1.5, -1.5, 3, 3, 3, burnt.on(Paint.NORTH, 0, 0, "...", "1.1", "1.1")));
        mask(much == 2);
        model.mark("eyes", headBone, 0, 4, -5).mark("mouth", headBone, 0, 1.5, -5);
    }

    /** A face of gold, calm, with the sun coming out of its eyes; and the sun's own rays standing up behind it. */
    private void mask(boolean great) {
        Coat hood = wine;
        headBone.box(-4, 0, -4, 8, 8, 8, hood);
        headBone.over(-4, 4, -4, 8, 4, 8, .4, hood.shade(1).bottom(1, gold).side(Paint.DOWN, NOTHING));
        Coat face = gold.ink("elk", 0xF0FFB648, GOLD[1], 0x2A1410);
        headBone.box(-3.5, .5, -5, 7, 7, 1, face.on(Paint.NORTH, 0, 0, "5.....5", "1.....1", "kkl.lkk", ".ek5ke.", "5..5..5", "..lkl..", "..555.."));
        headBone.box(-.5, 2.6, -5.7, 1, 3, 1, gold.shade(1));
        headBone.box(-3, -.4, -4.8, 6, 1, 1, gold.shade(-1));
        // The rays.
        headBone.front(great ? -10 : -7, great ? 0 : 2, 1.6, 1, gold.ink("w", WINE[3]),
                great ? new String[]{
                        "         ..         ", "    .    ..    .    ", "    ..   ..   ..    ", " .   .. .... ..   . ", " ..  ..........  .. ", "   ..............   ", "   ....wwwwww....   ",
                        "    ..wwwwwwww..    ", "......wwwwwwww......", "......wwwwwwww......", "    ..wwwwwwww..    ", "   ....wwwwww....   ", "  .... wwwwww ....  ", " ..  .        .  .. "}
                        : new String[]{"      ..      ", "  .   ..   .  ", "  ..  ..  ..  ", "   ........   ", "   ..wwww..   ", ".  .wwwwww.  .", "....wwwwww....", "   .wwwwww.   ", "  ..wwwwww..  ", "  .        .  "});
    }

    protected void dressed() {
        hangSkirts(9);
        behind(.03, "head");
    }
}
