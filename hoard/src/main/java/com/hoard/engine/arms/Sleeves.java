package com.hoard.engine.arms;

import com.hoard.engine.model.Coat;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Paint;

import java.util.HashMap;
import java.util.Map;

import static com.hoard.engine.model.Coat.ramp;
import static com.hoard.engine.model.Paint.*;

/**
 * Our own arms, as we see them: from the fist to past the elbow, one pair for each thing that can be worn. The fist is closed round
 * whatever stands along +y through 0 0 0, and the arm goes away from it along +z. The bones "fist" and "flat" are the same hand shut and open: show one.
 */
public final class Sleeves {
    private static final Map<String, Model> MADE = new HashMap<String, Model>();
    private static final int[] SKIN = ramp(0xC98F68, .8), GLOVE = ramp(0x6B4A33), QUILT = ramp(0x7D6A4C), WOOL = ramp(0x7A2F2A), STEEL = ramp(0x949594, 1.15), IRON = ramp(0x5A5B5E),
            LEAF = ramp(0x8A4A22), BARK = ramp(0x4A3626), VELVET = ramp(0x3C3A66), LINEN = ramp(0xB8A98A), WAX = ramp(0xE8D9A8, .7), WEED = ramp(0x3F5148), TEAL = ramp(0x48636B), SLAG = ramp(0x3A3436),
            BRASS = ramp(0xB98A3A, 1.1);

    private Sleeves() {
    }

    /** side: 1 the right, -1 the left. */
    public static synchronized Model of(String armour, int side) {
        String key = armour + side;
        Model m = MADE.get(key);
        if (m == null) MADE.put(key, m = make(armour, side));
        return m;
    }

    private static Model make(String armour, int side) {
        Model m = new Model("sleeve " + armour + side, 16);
        Model.Bone r = m.root("root", 0, 0, 0), arm = r.side(side, "arm", 0, 0, 0);
        Coat hand, finger, sleeve;
        switch (armour) {
            case "plate":
                hand = Coat.plate(STEEL);
                finger = Coat.plate(STEEL).band(2, 1, Coat.flat(IRON[1]));
                sleeve = Coat.plate(STEEL);
                break;
            case "rustleaf":
                hand = Coat.leather(BARK);
                finger = Coat.skin(SKIN);
                sleeve = Coat.leather(LEAF);
                break;
            case "chandler":
                hand = Coat.skin(SKIN);
                finger = Coat.skin(SKIN);
                sleeve = Coat.cloth(VELVET);
                break;
            case "drowned":
                hand = Coat.leather(ramp(0x3A4440));
                finger = Coat.leather(ramp(0x3A4440));
                sleeve = Coat.mail(TEAL);
                break;
            case "coat":
                hand = Coat.leather(GLOVE);
                finger = Coat.skin(SKIN);
                sleeve = Coat.cloth(ramp(0xB59C72, .95));
                break;
            case "slag":
                hand = Coat.rock(SLAG);
                finger = Coat.rock(SLAG);
                sleeve = Coat.rock(SLAG);
                break;
            default:
                hand = Coat.leather(GLOVE);
                finger = Coat.skin(SKIN);
                sleeve = Coat.cloth(QUILT);
        }
        // The hand is there twice: shut round the grip, and open. One of the two is always grown to nothing.
        Model.Bone fist = arm.bone("fist", 0, 0, 0);
        // Knuckles run up and down the far side, and the fingers come back along the inside.
        Coat shut = hand.on(NORTH, 0, 0, "4554", "1111", "4554", "1111", "3443").on(WEST, 0, 0, "4443.", "1111.", "4443.", "1111.").on(EAST, 0, 0, "..443", "...21", "..443", "...21");
        fist.box(-2, -2, -2, 4, 4, 5, shut);
        fist.box(-2.4, .3, -2.4, 2, 2, 4, finger.on(NORTH, 0, 0, "65", "43").on(WEST, 0, 0, "6543"));
        Model.Bone flat = arm.bone("flat", 0, 0, 0);
        flat.box(-1, -2, -1, 2, 4, 4, hand);
        for (int i = 0; i < 4; i++) flat.box(-.5, 1.1 - i * 1.05, i == 0 || i == 3 ? -4 : -5, 1, 1, i == 0 || i == 3 ? 3 : 4, 0, 0, 0, finger.shade(i % 2 == 0 ? 0 : -1));
        flat.box(-2.4, .85, -1.5, 2, 1, 3, 0, 35, 0, finger);
        arm.box(-1.5, -1.5, 3, 3, 3, 2, hand.shade(-1));
        switch (armour) {
            case "plate":
                // A flared cuff in three lames, then the vambrace with a ridge along it.
                arm.over(-2.5, -2.5, 4, 5, 5, 2, .4, sleeve.edge(Coat.flat(STEEL[1], STEEL[2], BRASS[4], BRASS[5])));
                arm.over(-2.5, -2.5, 6.5, 5, 5, 2, .15, sleeve);
                arm.box(-2.5, -2.5, 9, 5, 5, 9, sleeve.on(UP, 2, 0, "6", "6", "5", "6", "6", "5", "6", "6", "5"));
                arm.box(-.5, 2.5, 8, 1, 1, 9, Coat.flat(STEEL[2], STEEL[4], STEEL[6]));
                arm.over(-3, -3, 17, 6, 6, 5, .3, sleeve.edge(Coat.flat(BRASS[1], BRASS[3], BRASS[5])));
                arm.box(2.6, -1, 18, 2, 2, 3, sleeve);
                break;
            case "rustleaf":
                arm.box(-2, -2, 5, 4, 4, 13, Coat.cloth(ramp(0x4F5230)));
                // Leaves of leather laced one over the next.
                for (int i = 0; i < 4; i++) arm.over(-2.5, 1.4, 5 + i * 3, 5, 1, 4, .1, -9, 0, 0, sleeve.shade(i % 2).on(UP, 0, 3, "..5..")).box(1.8, -2, 5.5 + i * 3, 1, 4, 3, 0, 8, 0, sleeve.shade(-1));
                arm.over(-2, -2, 6, 4, 4, 1, .35, Coat.leather(BARK)).over(-2, -2, 13, 4, 4, 1, .35, Coat.leather(BARK));
                break;
            case "chandler":
                // A wide sleeve that hangs, a lining, and wax on the cuff.
                arm.box(-1.5, -1.5, 5, 3, 3, 2, Coat.cloth(LINEN));
                arm.box(-3, -4, 7, 6, 7, 4, sleeve.ink("bg", 0x17152B, BRASS[4]).on(NORTH, 0, 0, "012210", "1bbbb1", "1bbbb1", "1bbbb1", "1bbbb1", "1bbbb1", "012210")
                        .on(UP, 0, 0, "gggggg").on(UP, 0, 3, "gggggg").on(EAST, 3, 0, "g", "g", "g", "g", "g", "g", "g").on(WEST, 0, 0, "g", "g", "g", "g", "g", "g", "g"));
                arm.box(-2.5, -5, 7.5, 5, 1, 4, sleeve.shade(-2));
                arm.box(-2.5, -3, 11, 5, 5.5 > 5 ? 6 : 5, 9, sleeve.patches(9, false, Coat.flat(WAX[2], WAX[4], WAX[5])));
                break;
            case "drowned":
                arm.box(-2.5, -2.5, 5, 5, 5, 8, sleeve.patches(5, true, Coat.flat(WEED[2], WEED[3], WEED[4])));
                arm.over(-2.5, -2.5, 5, 5, 5, 1, .3, Coat.plate(ramp(0x6B6A4A)));
                arm.box(-3, -3, 12, 6, 6, 8, sleeve.shade(-1));
                arm.box(-1, 2.5, 9, 3, 1, 5, Coat.skin(WEED).torn(2)).box(2.4, -4, 11, 1, 5, 2, Coat.skin(WEED).torn(3));
                break;
            case "coat": {
                // The lining outwards, a seam down it that was never meant to be seen, and the cuff folded back to what it used to be.
                Coat red = Coat.cloth(ramp(0x8E3F24)), thread = Coat.flat(ramp(0x5A4630));
                arm.box(-2, -2, 4.5, 4, 4, 2, Coat.leather(GLOVE));
                arm.over(-2.5, -2.5, 6, 5, 5, 4, .45, red).over(-2.5, -2.5, 9.4, 5, 5, 1, .5, red.shade(-2));
                arm.box(-2.5, -2.5, 10, 5, 5, 10, sleeve);
                for (int i = 0; i < 5; i++) arm.box(side * .6 - .5, 2.1, 10.6 + i * 2, 1, 1, 1, thread);
                arm.over(-2.5, -2.5, 15, 3, 5, 3, .15, Coat.cloth(ramp(0x8C7A5C)).torn(1));
                break;
            }
            case "slag": {
                Paint hot = Coat.glow(0xFF6A20, 200);
                arm.over(-2.5, -2.5, 4.5, 5, 5, 4, .4, sleeve.ink("h", 0xB8FF6A20).on(UP, 1, 0, "h..", ".h.", ".hh").on(EAST, 1, 1, ".h", "h."));
                arm.box(-2, -2, 8, 4, 4, 1, hot);
                arm.over(-2.5, -2.5, 9, 5, 5, 5, .3, sleeve.ink("h", 0xB8FF6A20).shade(1).on(UP, 2, 1, ".h", "h.", "h."));
                arm.box(-2, -2, 14, 4, 4, 1, hot);
                arm.over(-3, -3, 15, 6, 6, 6, .3, sleeve);
                break;
            }
            default:
                // Stitched in long panels, a red band at the wrist where the horse people sewed their colours, a strap.
                arm.over(-2, -2, 4.5, 4, 4, 2, .5, Coat.leather(GLOVE).band(0, 1, Coat.flat(GLOVE[1], GLOVE[4], GLOVE[5])));
                arm.box(-2.5, -2.5, 6.5, 5, 5, 2, Coat.cloth(WOOL));
                arm.box(-2.5, -2.5, 8.5, 5, 5, 13, (f, x, y, z, u, v, w, h) -> {
                    int c = f == UP || f == DOWN ? x : y, along = z;
                    boolean seam = Math.floorMod(c, 3) == 0, tuft = Math.floorMod(along, 4) == 0;
                    int k = f == UP ? 4 : f == DOWN ? 1 : 3;
                    return QUILT[Math.max(0, Math.min(6, seam && tuft ? k - 2 : seam || tuft ? k - 1 : k + (Coat.pick(c, along, 3, 5) == 0 ? 1 : 0)))];
                });
        }
        return m.done();
    }
}
