package com.hoard.engine.cast.wyrm;

import com.hoard.engine.cast.Bulk;
import com.hoard.engine.cast.Motion;
import com.hoard.engine.cast.Room;
import org.junit.Test;

import static org.junit.Assert.assertTrue;

/** Nobody is thrown, shaken or kept by a dragon that he stands against while it turns. */
public class RoomTest {
    @Test
    public void nobodyIsThrown() {
        for (Beast b : new Beast[]{new Hawthorn(), new Dirge(), new Kiln()}) round(b, b.getClass().getSimpleName());
    }

    private void round(Bulk b, String who) {
        Room room = new Room();
        Motion m = new Motion();
        m.alert = 1;
        float[][] bulk = null;
        // Four seconds in every place round it, walking at its middle while it turns away under him.
        for (int start = 0; start < 12; start++) {
            double at = start * Math.PI / 6, x = Math.cos(at) * 9, z = Math.sin(at) * 9, inside = 0;
            for (int t = 0; t < 160; t++) {
                m.time += .05f;
                bulk = b.bulk(m, bulk);
                double a = Math.toRadians(2.8), nx = x * Math.cos(a) - z * Math.sin(a), nz = x * Math.sin(a) + z * Math.cos(a), l = Math.max(.1, Math.hypot(nx, nz)), wx = nx - nx / l * .2, wz = nz - nz / l * .2;
                room.look(b.bulks(), bulk, (float) wx, 0, (float) wz, 1.8f, (float) nx, (float) nz, .05f);
                double s = Math.hypot(room.moveX, room.moveZ);
                assertTrue(who + " moves him " + s, s <= Room.WALK / 20 + .201);
                x = wx + room.moveX;
                z = wz + room.moveZ;
                for (int i = 0; i < bulk.length; i++) {
                    String n = b.bulks()[i];
                    float[] o = bulk[i];
                    if ((n.equals("chest") || n.equals("belly") || n.equals("haunches")) && t > 20 && x > o[0] && x < o[3] && z > o[2] && z < o[5]) inside++;
                }
            }
            assertTrue(who + " had him inside for " + inside + " ticks", inside < 6);
        }
    }
}
