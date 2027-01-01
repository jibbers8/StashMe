package com.hoard.rpg;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** Small ones fly and heavy ones hardly, a row of them comes to rest, and it is never worth more than the blow that did it. */
public class BowlTest {
    @Test
    public void theSmallFly() {
        float hard = Moves.of("sword.heavy").shove;
        for (Foe f : Foe.all()) {
            double v = Bowl.speed(hard, f.weight, false);
            if (f.weight <= 1) assertTrue(f.id, Bowl.flies(v, f.weight) && Bowl.lift(v, f.weight, true) > 0);
            if (f.weight >= 3) assertTrue(f.id, Bowl.lift(v, f.weight, true) == 0);
            if (f.weight >= 5) assertFalse(f.id, Bowl.flies(Bowl.speed(30, f.weight, true), f.weight));
        }
        for (int w = 1; w < 6; w++) assertTrue(Bowl.speed(hard, w, false) < Bowl.speed(hard, w - 1, false));
        assertEquals("a quick cut throws nobody", false, Bowl.flies(Bowl.speed(Moves.of("sword.1").shove, 1, false), 1));
        assertEquals("nor into the air", 0, Bowl.lift(9, 1, false), 0);
    }

    /** One after another, all as light as can be, and shoved as hard as anything can shove. */
    @Test
    public void aRowComesToRest() {
        for (int w = 1; w < 5; w++) {
            double v = Bowl.speed(20, w, true);
            int n = 0;
            while (Bowl.flies(v, w)) {
                double next = Bowl.speed(Bowl.on(v), w, false);
                assertTrue(next < v);
                v = next;
                assertTrue("weight " + w, ++n < 8);
            }
        }
    }

    @Test
    public void itHurtsALittle() {
        for (Foe f : Foe.all()) for (Move m : Moves.all()) {
            double v = Bowl.speed(m.shove, f.weight, true);
            if (!Bowl.flies(v, f.weight)) continue;
            assertTrue(f.id + " " + m.id, Bowl.harm(v) <= f.health * .41f && Bowl.harm(v) >= 3);
            assertTrue(Bowl.poise(v) <= 26);
        }
    }

    @Test
    public void downIsWorse() {
        assertEquals(0, Bowl.drop(1), 0);
        assertEquals(0, Bowl.drop(2), 0);
        assertTrue(Bowl.drop(4) > 20 && Bowl.drop(6) > Bowl.drop(4) && Bowl.drop(6) >= 52);
        assertTrue(Bowl.drop(100) <= 90);
    }
}
