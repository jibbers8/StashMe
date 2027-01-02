package com.hoard.engine.model;

import org.junit.Assert;
import org.junit.Test;

public class ModelTest {
    /** A shaft of light seventy long and one thick once threw everybody out of the last fight. */
    @Test
    public void whateverIsLongAndThinCanBePainted() {
        for (int fine = 1; fine <= 2; fine++)
            for (int l : new int[]{1, 62, 63, 70, 126, 300}) {
                Model m = new Model("shaft", 16);
                m.root("all", 0, 0, 0).box(-.5, -.5, -l / 2., 1, 1, l, (f, x, y, z, u, v, w, h) -> 0xFF000001 + z);
                m.done();
                Assert.assertTrue(m.pictureWidth >= l + 2);
                Assert.assertEquals(m.pictureWidth * m.pictureHeight, m.picture.length);
                java.util.Set<Integer> seen = new java.util.HashSet<Integer>();
                for (int c : m.picture) seen.add(c);
                for (int z = 0; z < l; z++) Assert.assertTrue(l + " long, nothing of " + z, seen.contains(0xFF000001 + z));
            }
    }
}
