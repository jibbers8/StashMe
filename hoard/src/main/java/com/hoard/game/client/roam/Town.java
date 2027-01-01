package com.hoard.game.client.roam;

import com.hoard.engine.gl.Stage;
import com.hoard.engine.land.Places;
import com.hoard.game.Hoard;
import com.hoard.game.client.Passing;

import net.minecraft.client.entity.EntityPlayerSP;

import java.util.ArrayList;
import java.util.List;

/** Whoever is out in the towns because he has something to do there. He comes out of one door and goes in at another, whether we are watching or not. */
final class Town {
    private static final String[] WHO = {"townsman 8", "townswoman 8", "townsman 15", "townswoman 13", "lantern", "child 2"};
    private static final int MOST = 3;
    private static final List<Walk> OUT = new ArrayList<Walk>();
    private static float next = 2;
    private static int turn;

    private static final class Walk {
        final Body b;
        Places.Place to;
        final double pace;
        float age, waits, hurry, usual;
        boolean nodded, met;

        Walk(Body b, Places.Place to, double pace) {
            this.b = b;
            this.to = to;
            this.pace = pace;
            usual = (float) (b.far(to.x, to.z) / pace * 2.4 + 12);
        }
    }

    private Town() {
    }

    static void clear() {
        OUT.clear();
    }

    static List<Body> everybody() {
        List<Body> l = new ArrayList<Body>();
        for (Walk w : OUT) l.add(w.b);
        return l;
    }

    private static List<Places.Place> doors(double x, double y, double z, double least, double most) {
        List<Places.Place> l = new ArrayList<Places.Place>();
        for (Places.Place d : Hoard.places().like("door ")) {
            double far = Math.hypot(d.x - x, d.z - z);
            if (far >= least && far < most && Math.abs(d.y - y) < 5 && !d.name.contains("barrow") && !d.name.contains("tower") && !d.name.contains("forge")) l.add(d);
        }
        return l;
    }

    static void frame(Stage s, EntityPlayerSP p, float dt) {
        if ((next -= dt) < 0) {
            next = 5 + (float) Math.random() * 11;
            List<Places.Place> near = doors(p.posX, p.posY, p.posZ, 5, 60);
            if (near.size() > 1 && OUT.size() < Math.min(MOST, near.size() - 1) && !Passing.beset(30)) {
                Places.Place from = near.get((int) (Math.random() * near.size()));
                List<Places.Place> to = doors(from.x, from.y, from.z, 9, 55);
                boolean free = true;
                for (Walk w : OUT) if (w.b.far(from.x, from.z) < 4) free = false;
                if (!to.isEmpty() && free) {
                    String who = WHO[turn++ % WHO.length];
                    Body b = new Body(who, from.x, from.y, from.z, from.yaw);
                    b.noise("door", .8, 1);
                    Places.Place t = to.get((int) (Math.random() * to.size()));
                    boolean small = who.startsWith("child");
                    Walk w = new Walk(b, t, small ? 3 : 1.15 + Math.random() * .4);
                    OUT.add(w);
                    if (small) {
                        // Two who run after each other are a game. They have no time for anybody else.
                        Walk o = new Walk(new Body("child 3", from.x, from.y, from.z, from.yaw), t, 3.2);
                        o.waits = 1.1f;
                        OUT.add(o);
                        w.nodded = w.met = o.nodded = o.met = true;
                    }
                }
            }
        }
        for (int i = 0; i < OUT.size(); i++) {
            Walk w = OUT.get(i);
            if (!walk(w, s, p, dt)) {
                OUT.remove(i--);
                continue;
            }
            w.b.frame(dt, p);
            w.b.show(s);
        }
    }

    /** False once he is where he was going, and the door is shut. */
    private static boolean walk(Walk w, Stage s, EntityPlayerSP p, float dt) {
        Body b = w.b;
        w.age += dt;
        double far = b.far(p);
        if (far > 80) return false;
        boolean scared = Passing.beset(22) || Passing.swinging() && far < 7;
        if (scared && w.hurry == 0) {
            // The nearest door will do.
            for (Places.Place d : doors(b.x, b.y, b.z, 0, 40)) if (b.far(d.x, d.z) < b.far(w.to.x, w.to.z)) w.to = d;
            w.waits = 0;
        }
        w.hurry = scared ? 6 : Math.max(0, w.hurry - dt);
        if (b.far(w.to.x, w.to.z) < 1.3) {
            b.noise("door", w.hurry > 0 ? 1.4 : .8, w.hurry > 0 ? 1.15 : .95);
            Hand.leaving(b);
            return false;
        }
        if (w.waits > 0) {
            w.waits -= dt;
            if (w.waits <= 0) {
                b.watches = false;
                b.eyes = null;
            }
            return true;
        }
        if (w.hurry == 0) {
            if (!w.nodded && far < 4.5) {
                // It is a small town.
                w.nodded = true;
                w.waits = 1.8f;
                b.stop().watches = true;
                b.act("nod");
                return true;
            }
            for (Walk o : OUT) if (o != w && !w.met && !o.met && o.hurry == 0 && b.far(o.b) < 3) {
                // Two who know each other. The one asks, the other complains; and then they have to be getting on.
                w.met = o.met = true;
                w.waits = 6;
                o.waits = 6.4f;
                b.stop().toward(o.b);
                o.b.stop().toward(b);
                b.eyes = o.b;
                o.b.eyes = b;
                b.act("wave");
                o.b.act("shrug");
                return true;
            }
        }
        b.go(w.to.x, w.to.z, w.hurry > 0 ? 4.6 : w.pace);
        // He has lost his way, which nobody need see.
        return w.age < w.usual || Sight.seen(s, b.x, b.y + 1, b.z);
    }
}
