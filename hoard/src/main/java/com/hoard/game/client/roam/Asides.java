package com.hoard.game.client.roam;

import com.hoard.engine.gl.Stage;
import com.hoard.game.client.Passing;

import net.minecraft.client.entity.EntityPlayerSP;

import java.util.ArrayList;
import java.util.List;

/** The twelve places off the way: which of them we are near, and which our dragon can smell. */
final class Asides {
    private static final Aside[] ALL = {new Oak(), new Scarecrow(), new Door(), new Choir(), new Notches(), new Boat(), new Supper(), new Lampman(), new Bellows(), new Grave(), new Lanterns(), new Duel(), new Chalk(), new Table(), new Knight.Home(), new Knight.Helmet(), new Signs.Fall(), new Signs.Ribs()};
    private static final List<Play> HERE = new ArrayList<Play>();
    private static float looks, sniffs = 20, leaving, caws = 5;
    private static final List<Body> CROWS = new ArrayList<Body>();
    /** The place they are over. */
    private static Aside over;

    private Asides() {
    }

    static List<Play> here() {
        return HERE;
    }

    static void clear() {
        HERE.clear();
        CROWS.clear();
        looks = 0;
    }

    static void frame(Stage s, EntityPlayerSP p, float dt) {
        if ((looks -= dt) < 0) {
            looks = .7f;
            for (Aside a : ALL) {
                if (!a.built()) continue;
                double d = a.away(p);
                if (d < a.shows && !HERE.contains(a)) {
                    a.here();
                    HERE.add(a);
                } else if (d > a.shows + 25 && HERE.remove(a)) a.left();
                if (HERE.contains(a)) a.look(p);
            }
        }
        nose(p, dt);
        crows(s, p, dt);
        for (Play a : new ArrayList<Play>(HERE)) {
            a.t += dt;
            ((Aside) a).frame(s, p, dt);
            Hand.run(a, s, p, dt);
        }
    }

    /** Over a place that nobody has found there are crows, as there are over anything worth knowing. Once it is found they have somewhere else to be. */
    private static void crows(Stage s, EntityPlayerSP p, float dt) {
        Aside best = null;
        double near = 95;
        for (Play a : HERE) {
            double d = a.far(p);
            if (d < near && " scarecrow door grave chalk duel table ".contains(" " + a.id + " ") && !Passing.flag("found.aside " + a.id)) {
                near = d;
                best = (Aside) a;
            }
        }
        if (CROWS.isEmpty()) {
            if (best == null || near < 24) return;
            over = best;
            leaving = 0;
            for (int i = 0; i < 3; i++) CROWS.add(new Body("crow", best.x, best.y + 14, best.z, i * 120));
        }
        if (best != over) leaving += dt;
        for (int i = 0; i < CROWS.size(); i++) {
            Body b = CROWS.get(i);
            double u = b.m.time * .42 + i * 2.1, wide = 6 + 2 * Math.sin(b.m.time * .17 + i) + leaving * 6, a = leaving > 0 ? b.m.time * .1 + i : u;
            Note.drive(b, over.x + Math.cos(a) * wide, over.y + 13 + 2.5 * Math.sin(u * .7 + i) + leaving * 1.6, over.z + Math.sin(a) * wide, dt);
            b.frame(dt, p);
            b.show(s);
        }
        if ((caws -= dt) < 0) {
            caws = 9 + (float) Math.random() * 16;
            Passing.far("life.caw", over.x, over.y + 13, over.z, .7f, 90);
        }
        if (leaving > 14) CROWS.clear();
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
            if (d < near && !(a instanceof Knight.After) && !Passing.flag("found.aside " + ((Aside) a).id)) {
                near = d;
                best = (Aside) a;
            }
        }
        if (best != null && Passing.nose(best.x, best.z)) sniffs = 7 + (float) near * .55f;
    }
}
