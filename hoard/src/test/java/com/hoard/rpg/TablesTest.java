package com.hoard.rpg;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class TablesTest {
    /** As game.foe.Vesper has them. */
    private static final double[] CRESTS = {5, 17, 29, 41};

    @Test
    public void lightningFetchesHimFromWhereverHeIs() {
        assertTrue(Tables.fetches(true, false, true, false));
        assertTrue(Tables.fetches(false, true, true, false));
        assertFalse("on his elbows it is only lightning", Tables.fetches(false, false, true, true));
        assertTrue("no light to fly by", Tables.fetches(true, false, false, true));
        assertFalse("he needs none to swim", Tables.fetches(false, true, false, true));
    }

    @Test
    public void onlyADarkOneCanBeCreptAwayFrom() {
        assertTrue(Tables.hears(true, true));
        assertTrue(Tables.hears(false, false));
        assertFalse(Tables.hears(false, true));
    }

    @Test
    public void coldCracksHimOnlyWhileHeIsHotAndNotForEver() {
        assertFalse(Tables.cracks(true, .1f));
        assertFalse(Tables.cracks(false, 1));
        float heat = 1, poise = 0;
        while (Tables.cracks(true, heat)) {
            heat -= Tables.COOLS;
            poise += Tables.CRACK;
        }
        assertTrue("cold alone does not put him down: " + poise, poise < Foe.of("kiln").poise * .7f);
        for (float h = 0; h <= 1; h += .1f) assertTrue(Tables.plate(h, true) > Tables.plate(h, false));
    }

    /** From anywhere behind a crest that stands there is the time to walk into its lee, half a second to understand it included. */
    @Test
    public void nobodyIsShakenOffUnwarned() {
        for (int lost = 0; lost < 15; lost++) for (double at = 0; at < 53; at += .25) {
            double run = Tables.run(at, CRESTS, lost);
            if (run < 0) continue;
            double has = Tables.gathers(run) / 20.0 + 1.5;
            if (run < 15) assertTrue(lost + " at " + at + ": " + run + " in " + has, .5 + run / 5.6 <= has + .05);
            assertTrue(Tables.lee(at - run - .01, CRESTS, lost));
        }
        assertEquals(-1, Tables.run(3, CRESTS, 0), 0);
    }

    /** A crest that has come off still leaves something to lie down behind when she breathes, if less, and nothing to hold on to. */
    @Test
    public void aStumpIsCoverFromHerMouthOnly() {
        for (int i = 0; i < CRESTS.length; i++) {
            double behind = CRESTS[i] + 1;
            assertTrue(Tables.lee(behind, CRESTS, 0) && !Tables.stump(behind, CRESTS, 0));
            assertTrue(!Tables.lee(behind, CRESTS, 15) && Tables.stump(behind, CRESTS, 15));
            assertTrue(!Tables.stump(CRESTS[i] + Tables.STUMP + .1, CRESTS, 15));
        }
        assertTrue(Tables.STUMP < Tables.LEE);
    }

    @Test
    public void theSunSinksWithEachCrest() {
        for (int act = 1; act <= 3; act++) for (int g = 1; g <= 4; g++) {
            assertTrue(Tables.breath(g) < Tables.breath(g - 1));
            assertTrue(Tables.flares(act, g) <= Tables.flares(act, g - 1));
            assertTrue(Tables.flares(act, g) >= 3);
        }
        assertEquals(2, Tables.gone(5));
    }
}
