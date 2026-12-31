package com.hoard.game.client;

import com.hoard.engine.arms.Arsenal;
import com.hoard.engine.gl.Stage;
import com.hoard.game.client.arms.Hand;
import com.hoard.game.client.arms.Swings;
import com.hoard.rpg.Family;
import com.hoard.rpg.Move;
import com.hoard.rpg.Weapon;

import net.minecraft.client.Minecraft;

import java.util.ArrayDeque;
import java.util.Deque;

/** Where our own two hands are at this moment, and what they hold. {@link Fight} says what they are doing; everything loose about them is here. */
public final class Hands {
    static final Hands I = new Hands();
    final com.hoard.game.client.arms.Hands arms = new com.hoard.game.client.arms.Hands();
    private final Hand right = new Hand(), left = new Hand(), to = new Hand();
    /** Where they were when something new began, and how long ago that was. */
    private final Hand wasRight = new Hand(), wasLeft = new Hand();
    private float since = 9, over = .1f, glint = 9;
    private float breath;

    /** One moment of the blade's path: from its heel to its tip, in the space of the eye. */
    private static final class Edge {
        final float[] heel, tip;
        float age;

        Edge(float[] heel, float[] tip) {
            this.heel = heel;
            this.tip = tip;
        }
    }

    private final Deque<Edge> trail = new ArrayDeque<Edge>();
    private float trailTo;

    private Hands() {
    }

    /** Writes down where they are. */
    void hold(Hand r, Hand l) {
        r.set(right);
        l.set(left);
    }

    /** Something new begins from here. */
    void fresh() {
        wasRight.set(right);
        wasLeft.set(left);
        since = 0;
        trailTo = 0;
    }

    void glint() {
        glint = 0;
    }

    private static float smooth(float k) {
        k = Math.max(0, Math.min(1, k));
        return k * k * (3 - 2 * k);
    }

    void frame(Stage s, Fight f, float dt) {
        since += dt;
        glint += dt;
        breath += dt;
        Weapon w = f.shown.isEmpty() ? Mine.KIT.weapon() : com.hoard.rpg.Weapons.of(f.shown);
        Family family = w.family;
        Swings.Swing swing = f.move == null ? null : Swings.of(f.move.id);
        float loose = 1;
        if (swing != null) {
            swing.right.at(f.t, right);
            if (swing.left != null) swing.left.at(f.t, left);
            else left.set(Swings.rest(family, false));
            over = Math.min(.09f, f.move.strike * .75f);
            loose = f.t < f.move.spent ? .15f : smooth((f.t - f.move.spent) / (f.move.end - f.move.spent));
        } else {
            right.set(Swings.rest(family, true));
            left.set(Swings.rest(family, false));
            over = .16f;
            if (f.drawing) {
                right.set(Swings.drawn(family, true));
                left.set(Swings.drawn(family, false));
                over = .13f;
                // It wants to go.
                float k = f.drawn();
                right.x += (float) Math.sin(breath * 61) * .004f * k + .03f * k;
                right.y += (float) Math.sin(breath * 47) * .004f * k;
                right.az += 6 * k;
                loose = .4f;
            }
            float g = f.guarded;
            if (g > .001f) {
                right.towards(Swings.guard(family, true), g);
                left.towards(Swings.guard(family, false), g);
                loose = 1 - .7f * g;
                // Pushed out to meet the blow, for as long as that still counts for something.
                float push = Math.max(0, 1 - f.guardFor / .22f);
                left.z -= .16f * push * push * g;
            }
        }
        if (since < over) {
            float k = smooth(since / over);
            to.set(wasRight).towards(right, k);
            right.set(to);
            to.set(wasLeft).towards(left, k);
            left.set(to);
        }

        // A blow taken on the shield drives it back at us; a parry throws it out.
        if (f.knocked < .4f) {
            float k = (float) (Math.exp(-f.knocked * 11) * Math.cos(f.knocked * 24)), out = f.parried < .4f ? -1.3f : 1;
            left.z += .2f * k * out;
            left.y += .05f * k;
            left.az += 9 * k;
            left.el += 7 * k * out;
            right.z += .05f * k;
        }
        sway(right, 1, loose, f);
        sway(left, -1, loose, f);

        if (f.move != null) trail(f, swing);
        else trail.clear();
        for (Edge e : trail) e.age += Feel.real > 0 && f.stuck > 0 ? dt * .25f : dt;
        while (!trail.isEmpty() && trail.peekFirst().age > .1f) trail.removeFirst();

        if (Minecraft.getMinecraft().gameSettings.thirdPersonView != 0 || f.dying >= 0 || Mine.KIT.bare() && f.shown.isEmpty()) return;
        arms.time = breath;
        arms.fill(s.hands, w, Mine.KIT.armour, right, left);
        ribbon(s, f, w);
        if (glint < .22f) {
            float[] d = right.along();
            double[] at = Fight.turn(s, (right.x + d[0] * .9) * wide(s), (right.y + d[1] * .9) * wide(s), right.z + d[2] * .9, new double[3]);
            s.motes.add(new Stage.Mote("star", at[0], at[1], at[2], .5f * (1 - glint / .22f) + .1f, glint * 300, 1, .95f, .8f, 1, 2.6f));
        }
    }

    /** Breathing, walking, turning, landing and being hit: whatever moves a hand that is not doing anything. */
    private void sway(Hand h, int side, float much, Fight f) {
        double w = Feel.stride * Math.PI * 2;
        float bob = Feel.pace * (.35f + .65f * Feel.bob) * much, rest = (1 - Feel.pace) * much;
        h.x += (float) Math.sin(w + side * .3) * .028f * bob;
        h.y += -(float) Math.abs(Math.sin(w + side * .25)) * .034f * bob - .02f * bob;
        h.z += (float) Math.sin(w * 1 + (side > 0 ? 0 : Math.PI)) * .03f * bob;
        h.el += (float) Math.sin(w * 2 + side) * 1.6f * bob - 3 * bob;
        h.az += (float) Math.sin(w) * 2.2f * bob;
        h.y += (float) Math.sin(breath * 1.9 + side * .4) * .006f * rest;
        h.x += (float) Math.sin(breath * .93 + side) * .004f * rest;
        h.el += (float) Math.sin(breath * 1.9 + side * .4 - .6) * .9f * rest;
        // They come round after the eyes do.
        float t = .45f + .55f * much;
        h.x += Feel.trailX * .11f * t;
        h.az += Feel.trailX * 15 * t;
        h.y += Feel.trailY * .09f * t;
        h.el += Feel.trailY * 10 * t;
        if (f.landedAgo < .5f) {
            float k = (float) (Math.exp(-f.landedAgo * 9) * Math.sin(f.landedAgo * 22)) * f.landedHard;
            h.y -= .13f * k;
            h.el += 6 * k;
        }
        if (!Minecraft.getMinecraft().thePlayer.onGround) h.y += Math.max(-.05f, Math.min(.05f, (float) Minecraft.getMinecraft().thePlayer.motionY * -.07f));
        if (f.hurtAgo < .4f) {
            float k = (float) (Math.exp(-f.hurtAgo * 10));
            h.x += f.hurtSide * .09f * k;
            h.y -= .06f * k;
            h.el -= 9 * k;
        }
        if (f.dodge >= 0) {
            float k = (float) Math.sin(Math.min(1, f.dodge / .3f) * Math.PI);
            h.y -= .11f * k;
            h.x -= f.dodgeSide * .06f * k;
            h.z += .06f * k;
            h.roll += side * f.dodgeSide * 8 * k;
        }
        if (f.swap >= 0) {
            float k = f.swap < .13f ? smooth(f.swap / .13f) : 1 - smooth((f.swap - .13f) / .21f);
            h.y -= .75f * k;
            h.el -= 34 * k;
        }
        if (f.inspect >= 0 && side > 0) {
            // Held up to the light, turned over, and back.
            float k = smooth(f.inspect / .4f) * (1 - smooth((f.inspect - 2.7f) / .5f));
            h.x += (.12f - h.x) * k * .7f;
            h.y += (-.2f - h.y) * k;
            h.el += (74 - h.el) * k * .6f;
            h.az += -30 * k;
            h.roll += (float) Math.sin(Math.max(0, f.inspect - .4f) * 1.9) * 150 * k;
        }
    }

    // ---- the path of the blade

    private void trail(Fight f, Swings.Swing swing) {
        Move m = f.move;
        if (swing == null || !m.family.melee()) return;
        float from = Math.max(trailTo, m.strike * .82f), end = Math.min(f.t, m.spent + .035f);
        while (from < end) {
            from = Math.min(end, from + .006f);
            swing.right.at(from, to);
            float[] d = to.along();
            float a = .35f, b = 1.3f;
            trail.addLast(new Edge(new float[]{to.x + d[0] * a, to.y + d[1] * a, to.z + d[2] * a}, new float[]{to.x + d[0] * b, to.y + d[1] * b, to.z + d[2] * b}));
        }
        trailTo = Math.max(trailTo, from);
    }

    static double wide(Stage s) {
        return Math.tan(Math.toRadians(s.fov / 2)) / Math.tan(Math.toRadians(31));
    }

    private void ribbon(Stage s, Fight f, Weapon w) {
        int n = trail.size();
        if (n < 3) return;
        boolean heavy = f.move != null && f.move.heavy;
        double k = wide(s);
        double[] at = new double[n * 3], one = new double[3], two = new double[3];
        float[] across = new float[n * 3], width = new float[n], alpha = new float[n];
        int i = 0;
        for (Edge e : trail) {
            Fight.turn(s, e.heel[0] * k, e.heel[1] * k, e.heel[2], one);
            Fight.turn(s, e.tip[0] * k, e.tip[1] * k, e.tip[2], two);
            double l = 0;
            for (int j = 0; j < 3; j++) {
                at[i * 3 + j] = (one[j] + two[j]) / 2;
                across[i * 3 + j] = (float) (two[j] - one[j]);
                l += (two[j] - one[j]) * (two[j] - one[j]);
            }
            width[i] = (float) Math.sqrt(l);
            alpha[i] = Math.max(0, 1 - e.age / .1f) * (heavy ? .75f : .5f) * i / n;
            i++;
        }
        Stage.Ribbon r = new Stage.Ribbon(at, width, alpha, 1, .96f, .88f, heavy ? 1.5f : 1);
        r.across = across;
        s.ribbons.add(r);
    }
}
