package com.hoard.game.client.tale;

import com.hoard.engine.arms.Arsenal;
import com.hoard.engine.model.Coat;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Paint;

import java.util.HashMap;
import java.util.Map;

import static com.hoard.engine.model.Coat.ramp;

/** What the things one can touch look like, sixteen pixels to a block. */
final class Props {
    private static final int[] OAK = ramp(0x6B4A2C), IRON = ramp(0x5A5E6A), BRASS = ramp(0xB98A3A), WAX = ramp(0xE9DDBE), GREEN = ramp(0x3E5A36), PAGE = ramp(0xDCCB9E), SHELL = ramp(0x6D4B57, 1.15), GOLD = ramp(0xD9A441, 1.1);
    private static final Map<String, Model> MADE = new HashMap<String, Model>();

    private Props() {
    }

    static synchronized Model of(String look) {
        Model m = MADE.get(look);
        if (m == null) MADE.put(look, m = look.startsWith("weapon.") ? Arsenal.of(look.substring(7)) : make(look).done());
        return m;
    }

    private static Model make(String look) {
        Model m = new Model(look, 16);
        Model.Bone r = m.root("root", 0, 0, 0);
        if (look.equals("chest")) {
            Coat wood = Coat.wood(OAK), iron = Coat.plate(IRON);
            r.box(-7, 0, -5, 14, 7, 10, wood);
            r.box(-7.5, 0, -5.5, 2, 8, 11, iron).box(5.5, 0, -5.5, 2, 8, 11, iron);
            r.box(-6, 6.2, -4, 12, 0, 8, Coat.flat(ramp(0x17111A)));
            Model.Bone lid = r.bone("lid", 0, 7, 5);
            lid.box(-7, 0, -10, 14, 3, 10, wood).box(-6, 3, -9, 12, 1, 8, wood);
            lid.box(-7.5, 0, -10.5, 2, 4, 11, iron).box(5.5, 0, -10.5, 2, 4, 11, iron);
            lid.box(-1.5, -2, -11, 3, 4, 1, Coat.plate(BRASS));
        } else if (look.equals("egg")) {
            // Standing in what is left of its box, in straw.
            Coat wood = Coat.wood(OAK);
            Paint shell = (f, x, y, z, u, v, w, h) -> {
                int k = 2 + Coat.pick(x >> 1, y >> 1, z >> 1, 3) + (y > 4 ? 1 : 0);
                // Cracks of light in it.
                return Coat.pick(x + (y >> 1), z, y >> 2, 11) == 0 ? 0xA0FFB04A : SHELL[Math.min(6, k)];
            };
            Model.Bone e = r.bone("egg", 0, 1.5, 0);
            e.box(-3, 0, -3, 6, 1, 6, shell).box(-4, 1, -4, 8, 4, 8, shell).box(-3.5, 5, -3.5, 7, 2, 7, shell).box(-2.5, 7, -2.5, 5, 1, 5, shell).box(-1.5, 8, -1.5, 3, 1, 3, shell);
            r.box(-8, 0, -6, 16, 1, 12, wood).box(-8, 1, 5, 16, 4, 1, wood).box(-8, 1, -6, 1, 3, 11, wood).box(7, 1, -6, 1, 5, 11, wood).box(-7, 1, -6, 9, 2, 1, wood);
            Coat straw = Coat.fur(ramp(0xC2A250));
            r.box(-7, 1, -5, 14, 1, 10, straw).box(-6, 2, 1, 4, 1, 3, straw).box(3, 2, -4, 3, 1, 4, straw);
        } else if (look.equals("osric")) {
            // All there is to see of Sir Osric: his boots, his shield laid over the rest, and what is left of the plume.
            Coat plate = Coat.plate(ramp(0x7C8590)), dark = Coat.plate(IRON), red = Coat.cloth(ramp(0x8E2A2C));
            for (int i = -1; i <= 1; i += 2) {
                Model.Bone leg = r.bone(i < 0 ? "left" : "right", i * 2.6, 2, -2).turned(0, i * 13, i * 9);
                leg.box(-2, -2, -10, 4, 4, 12, plate).over(-2, -2, -4, 4, 4, 3, .5, dark).box(-2, -2, -13, 4, 8, 3, plate).box(-1.5, 5, -14, 3, 1, 4, dark);
            }
            r.box(-5, 0, 0, 10, 5, 13, plate).box(-5.5, 5, -1, 11, 1, 14, red).box(-4.5, 6, 0, 9, 1, 12, red.shade(1)).box(-1, 7, 2, 2, 1, 8, Coat.flat(ramp(0xC9A25A))).box(-3, 7, 4, 6, 1, 2, Coat.flat(ramp(0xC9A25A)));
            r.box(-3.5, 0, 14, 7, 7, 7, plate).box(-4, 3, 16, 8, 1, 3, Coat.flat(ramp(0x17111A))).box(-.5, 7, 13, 1, 3, 9, red);
        } else if (look.equals("item.ring")) {
            Coat gold = Coat.flat(GOLD);
            r.box(-1.5, 0, -.5, 3, 1, 1, gold).box(-2.5, 1, -.5, 1, 3, 1, gold).box(1.5, 1, -.5, 1, 3, 1, gold).box(-1.5, 4, -.5, 3, 1, 1, gold).box(-1, 5, -1, 2, 1, 2, Coat.glow(0xFFE28A, 120));
        } else if (look.equals("item.letter")) {
            Coat page = Coat.flat(PAGE);
            r.box(-4, 0, -3, 8, 1, 6, page).box(-1, 1, -1, 2, 1, 2, Coat.flat(ramp(0xA82C26)));
        } else if (look.equals("item.ledger")) {
            Coat cover = Coat.leather(GREEN);
            r.box(-4, 0, -5, 8, 1, 10, cover).box(-3.5, 1, -4.5, 7, 2, 9, Coat.flat(PAGE)).box(-4, 3, -5, 8, 1, 10, cover).box(1, .5, 5, 1, 1, 3, Coat.flat(ramp(0xA82C26)));
        } else if (look.equals("item.longcandle")) {
            // Lying across the sill until it is lit.
            r.box(-4, 0, -4, 8, 2, 8, Coat.plate(IRON)).box(-2.5, 2, -2.5, 5, 3, 5, Coat.flat(WAX));
        } else if (look.equals("item.oil")) {
            Coat wood = Coat.wood(OAK), hoop = Coat.plate(IRON);
            r.box(-4, 0, -4, 8, 11, 8, wood).over(-4, 2, -4, 8, 1, 8, .5, hoop).over(-4, 8, -4, 8, 1, 8, .5, hoop);
        } else r.box(-2, 0, -2, 4, 4, 4, Coat.flat(PAGE));
        return m;
    }
}
