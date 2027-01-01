package com.hoard.engine.gl;

import com.hoard.engine.cast.Roster;
import com.hoard.engine.model.Model;

import org.junit.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/** Whoever is cut into pieces for the card is still all there, and nobody asks more of a card than it has promised. */
public class PartsTest {
    private static String corner(float[] c, int i, int bone) {
        StringBuilder b = new StringBuilder();
        for (int k = 0; k < 8; k++) b.append(c[i * Parts.EACH + k]).append(' ');
        return b.append(bone).toString();
    }

    @Test
    public void nothingIsLost() {
        int most = 0;
        for (String n : new String[]{"vesper", "hawthorn", "kiln", "dirge", "lodger", "hatchling", "candle wight", "goblin cutter", "hero plate great", "moths"}) {
            if (Roster.role(n) == null) continue;
            Model m = Roster.role(n).model();
            m.done();
            Map<String, Integer> was = new HashMap<String, Integer>();
            for (int i = 0; i < m.corners.length / Parts.EACH; i++) was.merge(corner(m.corners, i, Parts.bone(m.corners, i)), 1, Integer::sum);
            Parts p = new Parts(m.corners);
            assertEquals(n, m.corners.length, p.corners.length);
            int next = 0;
            for (Parts.Part o : p.all) {
                assertEquals(n, next, o.first);
                next += o.many;
                assertTrue(n + " has a piece with " + o.bones.length + " bones", o.bones.length <= Parts.MOST && o.many % 4 == 0 && o.many > 0);
                for (int i = o.first; i < next; i++) was.merge(corner(p.corners, i, o.bones[Parts.bone(p.corners, i)]), -1, Integer::sum);
            }
            assertEquals(n, p.corners.length / Parts.EACH, next);
            for (Map.Entry<String, Integer> e : was.entrySet()) assertEquals(n + " " + e.getKey(), 0, (int) e.getValue());
            most = Math.max(most, p.all.size());
        }
        // Each piece more is a draw more.
        assertTrue("a body in " + most + " pieces", most > 1 && most <= 4);
    }

    @Test
    public void cardsByTheirNames() {
        String[] weak = {"amd radeon(tm) graphics", "amd radeon(tm) vega 8 graphics", "amd radeon graphics (radeonsi, renoir, llvm 15.0.7, drm 3.49)", "intel(r) arc(tm) graphics", "intel(r) iris(r) xe graphics", "geforce gt 730/pcie/sse2", "nvidia geforce mx150/pcie/sse2", "amd radeon 780m graphics"};
        String[] strong = {"nvidia geforce gtx 1060 6gb/pcie/sse2", "nvidia geforce rtx 4070/pcie/sse2", "amd radeon rx 6700 xt", "radeon rx 580 series", "intel(r) arc(tm) a770 graphics", "apple m2", "amd radeon pro 5500m opengl engine", "amd radeon rx 7900m graphics"};
        for (String c : weak) assertEquals(c, 1, Quality.usual(c));
        for (String c : strong) assertEquals(c, 2, Quality.usual(c));
        assertEquals(0, Quality.usual("intel(r) uhd graphics 620"));
    }
}
