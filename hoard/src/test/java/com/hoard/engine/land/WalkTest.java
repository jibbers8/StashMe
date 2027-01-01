package com.hoard.engine.land;

import com.hoard.engine.land.build.Walk;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** Whoever proves that one gets out of every place has to know himself what one gets out of. */
public class WalkTest {
    /** A floor whose top is at 10, with walls all round it. */
    private static Volume floor() {
        Volume v = new Volume();
        for (int z = 0; z < 24; z++) for (int x = 0; x < 24; x++) {
            boolean edge = x < 2 || z < 2 || x > 21 || z > 21;
            for (int y = 4; y < (edge ? 20 : 10); y++) v.set(x, y, z, Vox.STONE);
        }
        return v;
    }

    private static void dig(Volume v, int x0, int z0, int x1, int z1, int deep) {
        for (int z = z0; z <= z1; z++) for (int x = x0; x <= x1; x++) for (int y = 9; y > 9 - deep; y--) v.set(x, y, z, 0);
    }

    private static Walk walk(Volume v) {
        return new Walk(v, 0, 0, 23, 23).from(5.5, 10, 5.5);
    }

    @Test
    public void oneBlockIsJumpedAndTwoAreNot() {
        Volume v = floor();
        dig(v, 12, 12, 12, 12, 1);
        assertTrue(walk(v).stuck().isEmpty());
        v = floor();
        dig(v, 12, 12, 12, 12, 2);
        assertEquals("a shaft one block wide and two deep", 1, walk(v).stuck().size());
        v = floor();
        dig(v, 11, 11, 14, 14, 2);
        assertEquals("the same, as wide as a room", 16, walk(v).stuck().size());
    }

    @Test
    public void aStepInItIsAWayOut() {
        Volume v = floor();
        dig(v, 11, 11, 14, 14, 2);
        v.set(11, 8, 11, Vox.STONE);
        assertTrue(walk(v).stuck().isEmpty());
        v.set(11, 8, 11, Vox.STONE, Form.SLAB);
        assertFalse("half a block is not enough under one and a half", walk(v).stuck().isEmpty());
    }

    @Test
    public void nobodyCreeps() {
        // A way out at the bottom that is one block high is none
        Volume v = floor();
        for (int z = 11; z <= 13; z++) for (int x = 11; x <= 13; x++) for (int y = 10; y < 13; y++) if (x != 12 || z != 12) v.set(x, y, z, Vox.STONE);
        v.set(11, 10, 12, 0);
        Walk w = walk(v);
        assertFalse(w.reached(12.5, 10, 12.5, .3, .5));
        v.set(11, 11, 12, 0);
        assertTrue(walk(v).reached(12.5, 10, 12.5, .3, .5));
    }

    @Test
    public void waterHoldsWhomItsEdgeStandsOver() {
        // In the water itself one may do a little better; nobody is to depend on it.
        for (int high = 0; high < 3; high++) {
            Volume v = floor();
            dig(v, 10, 10, 15, 15, 5);
            for (int z = 10; z <= 15; z++) for (int x = 10; x <= 15; x++) for (int y = 5; y < 10 - high; y++) v.set(x, y, z, Vox.WATER);
            assertEquals("the edge is " + high + " over the water", high < 1, walk(v).stuck().isEmpty());
        }
    }
}
