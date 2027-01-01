package com.hoard.engine.cast;

import com.hoard.engine.model.Coat;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Paint;
import com.hoard.engine.model.Pose;

/** Twenty years at the same anvil, and now it is people. Her hammer has been in the fire until the minute she was sent for, and one end of it still is. */
public final class MarrowHammerman extends Soldier {
    public MarrowHammerman() {
        super("marrow hammerman");
        restless = .4f;
        hunch = 5;
        readyHunch = 10;
        runHunch = 20;
        walkSpeed = 1.3f;
        runSpeed = 4;
        MarrowShieldman.wears(this, 9);
        face(0xC08A66, 0x46667E, 0xA85A2A, false, 0);
        // Bare to the shoulder on the side she strikes with, black to the elbow, and her hair tied up in red.
        Coat cloth = Coat.cloth(MarrowShieldman.EMBER);
        headBone.over(-4, 5.4, -4.5, 8, 3, 8, .5, cloth).box(-1.5, 4, 4, 3, 5, 3, 24, 0, 0, Coat.fur(Coat.ramp(0xA85A2A))).box(1, 4, 4.4, 2, 4, 1, 0, 0, 20, cloth.torn(1));
        Coat iron = Coat.plate(STEEL), hot = Coat.plate(Coat.ramp(0xC2502A));
        Model.Bone s = shaft(20, 13, Coat.shaft(Coat.ramp(0x54402E)));
        s.box(-2.5, -6, -25, 5, 5, 6, iron).box(-2, -1, -24.5, 4, 3, 5, iron.shade(-1)).box(-2.5, 2, -25, 5, 3, 6, iron).box(-2.5, 5, -25, 5, 2, 6, hot).box(-2, 7, -24.5, 4, 1, 5, Coat.glow(0xFF8A3A, 190));
        s.box(-1, -1, -19, 2, 2, 3, Coat.plate(Coat.ramp(0xA8623C))).box(-1, -1, 11, 2, 2, 2, iron);
        model.mark("tip", s, 0, 0, -23).mark("root", s, 0, 0, -12).mark("hot", s, 0, 8, -22);
        poled(7);
        hangSkirts(9);
        sized(2, 2);
        chop(1, 1.9, 3.2, 1, 12, .9);
        sweep(.82, 1.7, 3.2, 1, .7);
        cheer();
    }
}
