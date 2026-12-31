package com.hoard.rpg;

import org.junit.Test;

import static org.junit.Assert.assertTrue;

/** Nobody can be kept down for good, however hard and often we strike and however many finishers we have the time for. */
public class FootingTest {
    @Test
    public void nobodyIsKeptDown() {
        for (Foe f : Foe.all()) for (int how = 0; how < 2; how++) {
            Footing foot = new Footing();
            float poise = f.poise;
            int broken = 0, lay = 0, breaks = 0, stood = 0, least = 9999;
            for (int t = 0; t < 20 * 120; t++) {
                foot.tick();
                if (broken > 0) {
                    lay++;
                    // A finisher as soon as there can be one: it takes some time in which its own time does not run.
                    if (how == 1 && broken > Footing.RISES) broken = foot.finished(f.grand(), broken);
                    if (--broken == 0) {
                        poise = f.poise;
                        stood = 0;
                    }
                    continue;
                }
                stood++;
                // Far more than anybody can really do.
                if (foot.gives()) poise -= 30;
                if (poise <= 0) {
                    if (breaks++ > 0) least = Math.min(least, stood);
                    broken = Math.round(f.down * 20);
                    foot.broke(f.grand(), broken);
                }
            }
            assertTrue(f.id + " lay for " + lay + " of 2400", lay < 2400 * .45);
            assertTrue(f.id + " stood for only " + least, least >= (f.grand() ? 160 : 55));
        }
    }
}
