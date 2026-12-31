package com.hoard.rpg;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** Leaving the game while a dragon is still dying must not bring it back to life, nor pay for it twice. */
public class BeatenTest {
    private static List<String> owed(String... says) {
        final Set<String> page = new HashSet<String>(Arrays.asList(says));
        return Beaten.owed(what -> page.contains(what));
    }

    @Test
    public void whoeverLeftWhileItWasDyingHasWon() {
        assertEquals(Collections.singletonList("dirge"), owed("hawthorn beaten", "hawthorn dead", "dirge beaten", "kiln open"));
    }

    @Test
    public void nobodyIsPaidTwiceOrForNothing() {
        assertTrue(owed().isEmpty());
        assertTrue(owed("vesper open", "vesper met").isEmpty());
        assertTrue(owed("vesper beaten", "vesper dead").isEmpty());
        // Saves from before this was written down only say that it is dead.
        assertTrue(owed("hawthorn dead").isEmpty());
    }

    @Test
    public void theSunIsOutAtSeaAndTheDoorToItIsNot() {
        assertTrue(Beaten.outAtSea(-26));
        assertFalse(Beaten.outAtSea(52.5));
    }
}
