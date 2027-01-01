package com.hoard.rpg;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/** What two spells make of each other, and that no number of them keeps anybody still for good. */
public class MixTest {
    @Test
    public void eachPairIsItsOwn() {
        assertEquals(Mix.BLAST, Mix.of(Mix.BURNING, Mix.CHARGED));
        assertEquals(Mix.STOP, Mix.of(Mix.CHARGED, Mix.CHILLED));
        assertEquals(Mix.STEAM, Mix.of(Mix.BURNING, Mix.CHILLED));
        for (int a = 0; a < 4; a++) for (int b = 0; b < 4; b++) {
            assertEquals("the order does not matter", Mix.of(a, b), Mix.of(b, a));
            assertEquals(a + " and " + b, a == b || a == 0 || b == 0, Mix.of(a, b) == Mix.NONE);
            assertEquals("whoever can leave two leaves two", Mix.NONE, Mix.comes(a, b, true));
        }
    }

    /** Frozen, shoved and broken by people who never stop, it still has more than half of its time to itself. */
    @Test
    public void nobodyIsKeptStill() {
        for (Foe f : Foe.all()) for (int how = 0; how < 2; how++) {
            Footing foot = new Footing();
            float poise = f.poise;
            int broken = 0, still = 0, lost = 0, longest = 0, run = 0;
            for (int t = 0; t < 20 * 120; t++) {
                foot.tick();
                if (broken > 0) {
                    lost++;
                    longest = Math.max(longest, ++run);
                    if (--broken == 0) poise = f.poise;
                    continue;
                }
                if (still == 0) still = foot.stops(f.grand(), Mix.STILL);
                if (still > 0) {
                    still--;
                    lost++;
                    longest = Math.max(longest, ++run);
                } else run = 0;
                if (how == 1 && foot.gives() && (poise -= 30) <= 0) {
                    broken = Math.round(f.down * 20);
                    still = 0;
                    foot.broke(f.grand(), broken);
                }
            }
            assertTrue(f.id + " could do nothing for " + lost + " of 2400", lost < 1200);
            assertTrue(f.id + " " + longest, longest <= f.down * 20 + Mix.STILL + 2);
        }
    }

    @Test
    public void notWhileItStandsFirm() {
        Footing foot = new Footing();
        foot.broke(false, 20);
        assertEquals(0, foot.stops(false, Mix.STILL));
        while (!foot.gives()) foot.tick();
        assertEquals(Mix.STILL, foot.stops(false, Mix.STILL));
        assertEquals("not twice", 0, foot.stops(false, Mix.STILL));
    }
}
