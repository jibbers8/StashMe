package com.hoard.game.client;

import com.hoard.engine.arms.Sleeves;
import com.hoard.engine.gl.Stage;
import com.hoard.engine.model.Model;
import com.hoard.game.client.arms.Hand;
import com.hoard.game.client.arms.Rig;
import com.hoard.game.client.tale.Yard;

/** Something in our arms that is no weapon: a bucket by its handle, or a sack, or a coat that is somebody's. */
public final class Loads {
    private static final Rig RIG = new Rig();
    private static final Hand R = new Hand(), L = new Hand(), BOX = new Hand();

    private Loads() {
    }

    /** much: how far up it is, 0 to 1; stride and pace: where our feet are, and how fast. */
    public static void hold(Stage s, String what, String sleeve, float much, float stride, float pace, float breath) {
        hold(s, what, Yard.model(what), sleeve, much, stride, pace, breath);
    }

    /** In both arms, before us, whatever it is. */
    public static void hold(Stage s, Model m, String sleeve, float much, float stride, float pace, float breath) {
        hold(s, "", m, sleeve, much, stride, pace, breath);
    }

    private static void hold(Stage s, String what, Model m, String sleeve, float much, float stride, float pace, float breath) {
        float bob = (float) (-Math.abs(Math.sin(stride)) * .03 * pace + Math.sin(breath * 1.7) * .005), roll = (float) (Math.sin(stride) * .02 * pace), low = (1 - much) * .8f;
        RIG.elbows(-.62, -1.1, .25, .62, -1.1, .25);
        if (what.equals("water")) {
            R.set(new Hand(.40 + roll, -.30 + bob - low, -1.02, 0, 12, 90));
            BOX.set(new Hand(.40 + roll * 1.6, -.30 + bob - low - 12.5 * Rig.SIZE / 16, -1.02 + Math.sin(stride) * .03 * pace, 0, 90 + Math.sin(stride) * 5 * pace, Math.sin(stride + .6) * 4 * pace));
            RIG.held(s.hands, 0, m, BOX, Rig.SIZE);
            RIG.arm(s.hands, Sleeves.of(sleeve, 1), R, 1);
            return;
        }
        if (what.isEmpty()) {
            // Whole things, seen from above, with a hand under either end.
            BOX.set(new Hand(.02 + roll, -.64 + bob - low, -1, 0, 102, -3));
            RIG.held(s.hands, 0, m, BOX, .5f);
            R.set(new Hand(.27 + roll, -.53 + bob - low, -.84, -38, 24, 0));
            L.set(new Hand(-.23 + roll, -.55 + bob - low, -.84, 38, 24, 0));
            RIG.arm(s.hands, Sleeves.of(sleeve, 1), R, 1);
            RIG.arm(s.hands, Sleeves.of(sleeve, -1), L, -1);
            return;
        }
        boolean sack = what.equals("sack");
        BOX.set(new Hand(.02 + roll, (sack ? -.70 : -.50) + bob - low, sack ? -1.0 : -.95, 0, sack ? 84 : 76, sack ? 4 : -3));
        RIG.held(s.hands, 0, m, BOX, sack ? .9f : .8f);
        float y = (sack ? -.52f : -.47f) + bob - low, out = sack ? .40f : .34f;
        R.set(new Hand(out + roll, y, sack ? -.86 : -.80, -38, 24, 0));
        L.set(new Hand(.02 - out + roll, y - .02, sack ? -.86 : -.80, 38, 24, 0));
        RIG.arm(s.hands, Sleeves.of(sleeve, 1), R, 1);
        RIG.arm(s.hands, Sleeves.of(sleeve, -1), L, -1);
    }
}
