package com.hoard.rpg;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class CastsTest {
    private final Casts casts = new Casts();

    @Test
    public void nothingComesOfNothing() {
        for (Spell s : Spell.values()) assertEquals(s.id, 0, casts.touch(s, 1, 1, 0), 0);
        assertFalse(casts.rise(0));
        casts.cast(Spell.RIME, 1, false, 0);
        assertEquals(0, casts.touch(Spell.LANCE, 1, 1, 0), 0);
        assertFalse(casts.rise(0));
    }

    @Test
    public void aLanceIsForOneAndAGreatOneForThree() {
        casts.cast(Spell.LANCE, 1, false, 0);
        assertEquals(1, casts.touch(Spell.LANCE, 1, 1, 2), 0);
        assertEquals(0, casts.touch(Spell.LANCE, 1, 1, 2), 0);
        assertEquals(0, casts.touch(Spell.LANCE, 2, 1, 2), 0);
        casts.cast(Spell.LANCE, 2, false, 3);
        for (int i = 1; i <= 3; i++) assertEquals(2, casts.touch(Spell.LANCE, i, 2, 4), 0);
        assertEquals(0, casts.touch(Spell.LANCE, 4, 2, 4), 0);
    }

    /** As the client reckons it: each a little weaker than the last. */
    @Test
    public void aChainGoesThroughTwelveAtMostAndNobodyTwice() {
        casts.cast(Spell.CHAIN, 1, false, 0);
        for (int i = 0; i < 12; i++) assertEquals(1 - .06f * i, casts.touch(Spell.CHAIN, i, 1 - .06f * i, i * .1), 1e-5);
        assertEquals(0, casts.touch(Spell.CHAIN, 0, 1, 1.2), 0);
        assertEquals(0, casts.touch(Spell.CHAIN, 12, 1, 1.2), 0);
    }

    /** Five small stars and the great one, on the same head, in whatever order they are heard of. */
    @Test
    public void starsFallSixTimes() {
        casts.cast(Spell.STARFALL, 1.5f, false, 0);
        for (int foe = 1; foe <= 8; foe++) {
            for (int i = 0; i < 3; i++) assertTrue(casts.touch(Spell.STARFALL, foe, .16f, 1) > 0);
            assertEquals(1.5f, casts.touch(Spell.STARFALL, foe, 1.5f, 1.6), 0);
            for (int i = 0; i < 2; i++) assertTrue(casts.touch(Spell.STARFALL, foe, .16f, 1.7) > 0);
            assertEquals(0, casts.touch(Spell.STARFALL, foe, .16f, 1.8), 0);
            assertEquals(0, casts.touch(Spell.STARFALL, foe, 1.5f, 1.8), 0);
        }
    }

    @Test
    public void noHarderThanItWasCast() {
        casts.cast(Spell.HOOK, 1.2f, false, 0);
        assertEquals(1.2f, casts.touch(Spell.HOOK, 1, 2.5f, 0), 0);
        casts.cast(Spell.HOOK, 1, false, 0);
        assertEquals(0, casts.touch(Spell.HOOK, 1, Float.NaN, 0), 0);
    }

    @Test
    public void whatOverflowsGoesTwice() {
        casts.cast(Spell.LANCE, 1, true, 0);
        assertTrue(casts.touch(Spell.LANCE, 1, 1, .1) > 0);
        assertTrue(casts.touch(Spell.LANCE, 1, 1, .4) > 0);
        assertEquals(0, casts.touch(Spell.LANCE, 1, 1, .4), 0);
    }

    /** Late is well enough; next time is not. */
    @Test
    public void thereIsTimeButNotForEver() {
        casts.cast(Spell.UPTHRUST, 1, false, 0);
        assertTrue(casts.rise(6));
        assertFalse(casts.rise(6));
        assertTrue(casts.touch(Spell.UPTHRUST, 1, 1, 6) > 0);
        assertEquals(0, casts.touch(Spell.UPTHRUST, 2, 1, Casts.LASTS + .1), 0);
    }

    /** No lance, no fire; one lance, one. */
    @Test
    public void aLanceSetsFireToOnePlace() {
        assertFalse(casts.burn(0));
        casts.cast(Spell.RIME, 1, false, 0);
        assertFalse(casts.burn(0));
        casts.cast(Spell.LANCE, 1, false, 0);
        assertTrue(casts.burn(1));
        assertFalse(casts.burn(1));
    }

    @Test
    public void iceIsNotLaidTwiceInAMoment() {
        assertTrue(casts.prime(1, 0));
        assertFalse(casts.prime(1, .1));
        assertTrue(casts.prime(2, .1));
        assertTrue(casts.prime(1, .5));
    }
}
