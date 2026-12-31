package com.hoard.game.client.roam;

import com.hoard.engine.gl.Stage;
import com.hoard.game.client.Passing;

import net.minecraft.client.entity.EntityPlayerSP;

import java.util.ArrayList;
import java.util.List;

/** The twelve places off the way: which of them we are near, and which our dragon can smell. */
final class Asides {
    private static final Aside[] ALL = {new Oak(), new Scarecrow(), new Door(), new Choir(), new Notches(), new Boat(), new Supper(), new Grave(), new Lanterns(), new Duel(), new Chalk(), new Table()};
    private static final int NEAR = 110, GONE = 135;
    private static final List<Play> HERE = new ArrayList<Play>();
    private static float looks, sniffs = 20;

    private Asides() {
    }

    static List<Play> here() {
        return HERE;
    }

    static void clear() {
        HERE.clear();
        looks = 0;
    }

    static void frame(Stage s, EntityPlayerSP p, float dt) {
        if ((looks -= dt) < 0) {
            looks = .7f;
            for (Aside a : ALL) {
                if (!a.built()) continue;
                double d = Math.hypot(Aside.spot(a.mark).x - p.posX, Aside.spot(a.mark).z - p.posZ);
                if (d < NEAR && !HERE.contains(a)) {
                    a.here();
                    HERE.add(a);
                } else if (d > GONE && HERE.remove(a)) a.left();
                if (HERE.contains(a)) a.look(p);
            }
        }
        nose(p, dt);
        for (Play a : new ArrayList<Play>(HERE)) {
            a.t += dt;
            ((Aside) a).frame(s, p, dt);
            Hand.run(a, s, p, dt);
        }
    }

    /** What we have not found and it has. The nearer, the more often it says so. */
    private static void nose(EntityPlayerSP p, float dt) {
        if ((sniffs -= dt) > 0) return;
        sniffs = 2;
        if (Hand.I.sinceFight < 12) return;
        Aside best = null;
        double near = 60;
        for (Play a : HERE) {
            double d = a.far(p);
            if (d < near && !Passing.flag("found.aside " + ((Aside) a).id)) {
                near = d;
                best = (Aside) a;
            }
        }
        if (best != null && Passing.nose(best.x, best.z)) sniffs = 7 + (float) near * .55f;
    }
}
