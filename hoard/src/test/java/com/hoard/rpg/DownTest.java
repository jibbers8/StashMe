package com.hoard.rpg;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class DownTest {
    private final Down down = new Down();

    private Down.Now ticks(int n, boolean held) {
        Down.Now now = Down.Now.DOWN;
        for (int i = 0; i < n && now == Down.Now.DOWN; i++) now = down.tick(held, 1, true);
        return now;
    }

    /** Alone it is as it always was, and so it is with everybody else on the ground, or with none under us. */
    @Test
    public void onlyWithAFriendStanding() {
        assertTrue(Down.goes(1, true));
        assertFalse(Down.goes(0, true));
        assertFalse(Down.goes(3, false));
    }

    @Test
    public void nobodyLiesThereForEver() {
        assertEquals(Down.Now.DOWN, ticks(Down.LASTS - 1, false));
        assertEquals(0, down.left(), .06);
        assertEquals(Down.Now.OUT, ticks(1, false));
    }

    @Test
    public void aFriendPullsUsUp() {
        ticks(100, false);
        assertEquals(Down.Now.DOWN, ticks(Down.PULL - 1, true));
        assertEquals(1, down.pulled(), .03);
        assertEquals(Down.Now.UP, ticks(1, true));
    }

    @Test
    public void lettingGoBeginsItAllAgain() {
        ticks(Down.PULL - 1, true);
        ticks(1, false);
        assertEquals(0, down.pulled(), 0);
        assertEquals(Down.Now.DOWN, ticks(Down.PULL - 1, true));
        assertEquals(Down.Now.UP, ticks(1, true));
    }

    /** Taken hold of in the last moment is soon enough; let go of then, it is over. */
    @Test
    public void nobodyGoesWhileHeIsHeld() {
        ticks(Down.LASTS - 1, false);
        assertEquals(Down.Now.DOWN, ticks(Down.PULL - 1, true));
        assertEquals(Down.Now.OUT, ticks(1, false));
    }

    /** The friend falls or leaves, or the ground does, even in the middle of it. */
    @Test
    public void withNobodyLeftItIsOverAtOnce() {
        ticks(10, true);
        assertEquals(Down.Now.OUT, down.tick(false, 0, true));
        assertEquals(Down.Now.OUT, new Down().tick(true, 1, false));
    }

    @Test
    public void togetherIsTwo() {
        assertTrue(Together.is("a", "b"));
        assertFalse(Together.is("a", "a"));
        assertFalse(Together.is(null, "a"));
        assertFalse(Together.is("a", null));
    }
}
