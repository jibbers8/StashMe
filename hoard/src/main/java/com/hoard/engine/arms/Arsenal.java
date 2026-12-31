package com.hoard.engine.arms;

import com.hoard.engine.model.Coat;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Paint;

import java.util.HashMap;
import java.util.Map;

import static com.hoard.engine.model.Coat.ramp;
import static com.hoard.engine.model.Paint.*;

/**
 * Every weapon and shield, a pixel at a time. Each is held at 0 0 0 and stands up along +y. Edges are at -x and +x, flats at -z and +z.
 * A bow's string is on the +z side, towards whoever draws it; its limbs are the bones "up" and "down". Marks: "tip", and "heel" where the
 * blade begins. The second of a pair of knives is its name and ".off".
 */
public final class Arsenal {
    private static final Map<String, Model> MADE = new HashMap<String, Model>();
    static final int[] STEEL = ramp(0xA8A8A6, 1.15), DARK = ramp(0x4E5056), BRASS = ramp(0xC0913F, 1.1), HIDE = ramp(0x5A3A28), RED = ramp(0x8A2B27), OAK = ramp(0x7A5532), PALE = ramp(0xC9A877), IRON = ramp(0x6E6D6C);

    private Arsenal() {
    }

    public static synchronized Model of(String id) {
        // Most pairs are two of the same.
        if (id.endsWith(".off") && !id.equals("flintsteel.off")) id = id.substring(0, id.length() - 4);
        Model m = MADE.get(id);
        if (m == null) MADE.put(id, m = make(id).done());
        return m;
    }

    /** A straight blade: bright edges that catch the light, a groove down the middle, worn in places. */
    static Coat blade(int[] t) {
        return Coat.flat(t).side(Coat.ROUND, (f, x, y, z, u, v, w, h) -> {
            if (f == WEST || f == EAST) return t[Coat.pick(y >> 1, 3, 3, 5) == 0 ? 5 : 6];
            if (w < 3) return t[u == 0 ? 6 : 4];
            if (u == 0) return t[Coat.pick(y, 1, 2, 9) == 0 ? 4 : 6];
            if (u == w - 1) return t[Coat.pick(y, 5, 2, 9) == 0 ? 2 : 5];
            boolean groove = w > 3 && (u == w / 2 || u == (w - 1) / 2);
            int k = groove ? u == w / 2 ? 2 : 1 : 3;
            if (Coat.pick(y >> 1, u, 9, 7) == 0) k++;
            return t[k];
        });
    }

    private static Model make(String id) {
        Model m = new Model(id, 16);
        Model.Bone g = m.root("grip", 0, 0, 0);
        switch (id) {
            case "squire": {
                // Nothing on it that is not needed. Whoever made it had made a great many.
                Coat wrap = Coat.leather(HIDE).on(Coat.ROUND, 0, 0, "5.", ".5", "..", "5.", ".5", "..", "5.");
                g.box(-1, -3, -1, 2, 7, 2, wrap);
                g.box(-1.5, -6, -1, 3, 3, 2, Coat.plate(IRON)).box(-2, -5, -1, 4, 1, 2, Coat.plate(IRON)).box(-.5, -5, -1.5, 1, 1, 3, Coat.plate(BRASS));
                g.box(-5, 4, -1, 10, 1, 2, Coat.plate(IRON)).box(-1.5, 3.5, -1.5, 3, 2, 3, Coat.plate(IRON)).box(-7, 4.5, -1, 2, 1, 2, Coat.plate(IRON)).box(5, 4.5, -1, 2, 1, 2, Coat.plate(IRON));
                More.blade(g, 5, 1, STEEL, 1, 2, 2, 4, 4, 4, 4, 4, 4, 4, 4, 4, 4, 4, 4, 4, 4, 4, 4, 4, 4, 4, 4);
                m.mark("heel", g, 0, 7, 0).mark("tip", g, 0, 27, 0);
                break;
            }
            case "string":
                g.box(-.25, 0, -.25, 1, 16, 1, Coat.flat(PALE));
                break;
            case "shield": {
                // A heater with a horse on it, somebody else's. Its face is -z.
                Coat wood = Coat.wood(RED).ink("wdb", 0xD9CDB0, 0x4C1715, 0xF0E8D0);
                g.box(-6, -4, -2, 12, 11, 1, wood.on(NORTH, 2, 2,
                        "..ww....", ".wwbw...", "wwww....", "w.www...", "..wwwwww", "..wwwwwd", "..wwwwww", "..w.w.ww", "..w.w..w"));
                g.box(-5, -7, -2, 10, 3, 1, wood).box(-4, -9, -2, 8, 2, 1, wood).box(-2, -11, -2, 4, 2, 1, wood);
                Coat rim = Coat.plate(IRON).on(NORTH, 0, 1, "6").on(NORTH, -1, -2, "0");
                g.box(-7, -4, -2.5, 1, 12, 2, rim).box(6, -4, -2.5, 1, 12, 2, rim).box(-6, 7, -2.5, 12, 1, 2, rim);
                g.box(-6, -7, -2.5, 1, 3, 2, rim).box(5, -7, -2.5, 1, 3, 2, rim).box(-5, -9, -2.5, 1, 2, 2, rim).box(4, -9, -2.5, 1, 2, 2, rim);
                g.box(-4, -11, -2.5, 2, 2, 2, rim).box(2, -11, -2.5, 2, 2, 2, rim).box(-2, -12, -2.5, 4, 1, 2, rim);
                // Behind it: planks, a strap and what one holds.
                g.box(-5, -2, -1, 10, 1, 1, Coat.leather(HIDE)).box(-5, 3, -1, 10, 1, 1, Coat.leather(HIDE)).box(-1, -3, -1, 2, 7, 2, Coat.leather(HIDE));
                m.mark("tip", g, 0, 7, -2).mark("heel", g, 0, -11, -2);
                break;
            }
            default:
                if (!More.make(m, g, id)) return make("squire");
        }
        return m;
    }

    /** For looking at. */
    public static Model model() {
        return of(System.getProperty("arm", "squire"));
    }
}
