package com.hoard.engine.cast;

import com.hoard.engine.model.Coat;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Paint;
import com.hoard.engine.model.Pose;

/**
 * They went west to see it set, and it did not. Eleven years of standing in front of the sun: black as a wick behind, and before, where it
 * shone on them, gold, which has been soft more than once and has run. No two of them have the same thing where the face was.
 */
abstract class Gilded extends Plated {
    /** Red gold, by hand: a ramp goes to lemon in its light tones, and then they are yellow knights. */
    static final int[] GOLD = {0xFF2A121A, 0xFF4E211E, 0xFF7E3A20, 0xFFAA5826, 0xFFC97C34, 0xFFE2A552, 0xFFF6D898};
    static final int[] BONE_WHITE = Coat.ramp(0xB9A07E, .95), WINE = Coat.ramp(0x6C1F32, .95), CHAR = Coat.ramp(0x35222A, .9), SINGED = Coat.ramp(0x40262A, 1.1);
    static final int SUN = 0xFFFF9A2E, EMBER = 0xD8FF7A22, INK = 0xFF150A10;

    /** Whatever light there is, it gives a little of its own back. Without it gold in the shade is olive green. */
    private static int[] shining() {
        int[] g = GOLD.clone();
        for (int i = 1; i < g.length; i++) g[i] = g[i] & 0xFFFFFF | 14 + 4 * i << 24;
        return g;
    }

    /**
     * Metal that has been soft and has set again: one even tone, a lit edge above and a dark one below, and nothing else on it. Hammered plate
     * has a light and a shadow for every other pixel, and from ten blocks a whole man in it is a heap of sparks and no longer a man.
     */
    private static Coat molten(int[] tones, int much) {
        return Coat.flat(tones).side(Coat.ROUND, (f, x, y, z, u, v, w, h) -> h > 1 && v == 0 ? tones[much + 1] : v == h - 1 && h > 3 ? tones[much - 1] : tones[much]);
    }

    protected final Coat lacquer = molten(CHAR, 3);
    /** Gold where the sun was, and black on the back. */
    protected final Coat gold = molten(shining(), 4).side(Paint.SOUTH, lacquer);
    protected final Coat pale = Coat.cloth(BONE_WHITE), wine = Coat.cloth(WINE), soot = Coat.cloth(SINGED), burnt = Coat.skin(CHAR);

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

    /** What gold does when it has been poured over the top of something and has run: every line as long as it likes. */
    protected static Coat poured(Coat on) {
        return on.ink("gh", GOLD[4], GOLD[5]).on(Coat.ROUND, 0, 0, "hhhhhhhhhhhh", "gggggggggggg", "gg.ggg..gg.g", "gg.gg...gg.g", ".g.gg...gg..", "...gg...g...", "....g.......");
    }

    /** The same body in the same uniform, its cloth of this, down to so far; plated: with breast and shoulders. */
    protected void uniform(Coat cloth, int down, boolean plated) {
        joints(13, 2.5, 2.5, 5.8, 8.6, 5.4, 5.4, 11, -.3);
        hipBone.box(-4, -1, -2.5, 8, 4, 5, cloth.shade(-1));
        hipBone.over(-4, 1, -2.5, 8, 2, 5, .6, lacquer.band(0, 1, gold));
        both("leg", b -> b.box(-1.5, -5.5, -1.5, 3, 6, 3, burnt));
        both("shin", b -> b.box(-1.5, -5, -1.5, 3, 6, 3, burnt).over(-1.5, -5, -1.5, 3, 5, 3, .45, poured(lacquer)));
        both("foot", b -> b.box(-1.5, -1.5, -4, 3, 2, 6, burnt.shade(-1)).over(-1.5, -1.5, -4, 3, 1, 6, .3, gold.shade(-1)));
        skirts(poured(cloth).torn(2), 9, 5, down);
        chestBone.box(-4.5, 0, -2.5, 9, 10, 5, cloth);
        chestBone.box(-1.5, 9, -1.5, 3, 2, 3, burnt);
        if (plated) {
            chestBone.over(-5, 8, -3, 10, 2, 6, .5, gold);
            chestBone.over(-4.5, 2, -2.5, 9, 7, 5, .5, gold.ink("sk", EMBER, INK).on(Paint.NORTH, 0, 0, "...k.....", "...kk....", "....k....", "....kk...", ".....s...", ".....k...").bottom(1, lacquer));
            pauldrons(poured(lacquer), 5, .6);
        }
        both("arm", b -> b.box(-1.5, -5, -1.5, 3, 6, 3, burnt).over(-1.5, -2, -1.5, 3, 3, 3, .4, cloth));
        // To the elbows in it.
        both("fore", b -> b.box(-1.5, -4.6, -1.5, 3, 5, 3, burnt.ink("g", GOLD[4]).on(Coat.ROUND, 0, 1, ".g.", "gg.", "ggg", "ggg")));
        both("hand", b -> b.box(-1.5, -1.5, -1.5, 3, 3, 3, gold.on(Paint.NORTH, 0, 0, "...", "1.1", "1.1")));
        model.mark("eyes", headBone, 0, 4, -5).mark("mouth", headBone, 0, 1.5, -5);
    }

    /**
     * A sun cut out of plate, for {@link Model.Bone#front}: so many pixels from its middle to its edge, filled with 'k' to here, ringed with
     * 's' to there, a gold rim, and rays as long as these, one after the other, the first straight up. Only the rows from this one up.
     */
    static String[] sun(int half, double black, double light, double rim, int lowest, double... rays) {
        String[] rows = new String[half - lowest];
        for (int j = 0; j < rows.length; j++) {
            StringBuilder b = new StringBuilder();
            double y = half - j - .5;
            for (int i = 0; i < 2 * half; i++) {
                double x = i - half + .5, d = Math.hypot(x, y), turn = Math.atan2(x, y) / (2 * Math.PI) * rays.length, off = turn - Math.rint(turn);
                int n = Math.floorMod((int) Math.rint(turn), rays.length);
                double wide = 1.5 * (1 - (d - rim) / Math.max(1, rays[n] - rim)) + .4;
                b.append(d < black ? 'k' : d < light ? 's' : d < rim ? '.' : d < rays[n] && Math.abs(off) * 2 * Math.PI / rays.length * d < wide ? '.' : ' ');
            }
            rows[j] = b.toString();
        }
        return rows;
    }

    /** Left alone they stand with their faces turned up to it. That the face comes down is how one knows. */
    @Override
    protected void live(Pose p, Motion m, State s) {
        super.live(p, m, s);
        float calm = (1 - Math.max(m.alert, s.ready)) * (1 - s.dead) * (1 - s.going);
        turn(p, head, 14 * calm, 0, 0);
        turn(p, chest, 5 * calm, 0, 0);
    }

    protected void dressed(int down) {
        hangSkirts(down);
        behind(.03, "head");
    }

    /** What he does on a ladder, over and over: the hands by turns, and the feet after them. */
    protected void climb() {
        act(new Act("climb", 9, 9, .9, 0, 0)).holds(.001, .1)
                .key(.001, "chest -8 8 0 | head 22 0 0 | handR@ 4 15 -6 0 40 0 | handL@ -4 8 -7 0 40 0 | #grip -1 | footR@ 0 2 -4 0 0 | footL@ 0 8 -4 0 0")
                .key(.45, "chest -8 -8 0 | head 22 0 0 | handR@ 4 8 -7 0 40 0 | handL@ -4 15 -6 0 40 0 | #grip -1 | footR@ 0 8 -4 0 0 | footL@ 0 2 -4 0 0")
                .key(.89, "chest -8 8 0 | head 22 0 0 | handR@ 4 15 -6 0 40 0 | handL@ -4 8 -7 0 40 0 | #grip -1 | footR@ 0 2 -4 0 0 | footL@ 0 8 -4 0 0");
    }
}
