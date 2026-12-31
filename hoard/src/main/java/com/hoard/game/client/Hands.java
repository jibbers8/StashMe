package com.hoard.game.client;

import com.hoard.engine.gl.Stage;
import com.hoard.game.client.arms.Hand;
import com.hoard.game.client.arms.Rig;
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
    final Hand right = new Hand(), left = new Hand();
    private final Hand to = new Hand(), spare = new Hand();
    /** Where they were when something new began, and how long ago that was. */
    private final Hand wasRight = new Hand(), wasLeft = new Hand();
    private float since = 9, over = .1f, glint = 9;
    private float heft, sink, paceWas;
    private final float[][] off = new float[2][3];
    private float breath;

    /** One moment of the blade's path: from its heel to its tip, in the space of the eye. */
    private static final class Edge {
        final float[] heel, tip;
        float age;
        /** 0 the right hand, 1 the left. */
        final int hand;

        Edge(int hand, float[] heel, float[] tip) {
            this.hand = hand;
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

    /** The end of what the right hand holds, in the world. */
    double[] end() {
        float[] d = right.along();
        double k = wide(Flights.s), l = tip(Mine.KIT.weapon()) * Rig.SIZE;
        return Fight.turn(Flights.s, (right.x + d[0] * l) * k, (right.y + d[1] * l) * k, right.z + d[2] * l, new double[3]);
    }

    /** On the way down with it over our head. */
    void falling(net.minecraft.client.entity.EntityPlayerSP p) {
        if (Fx.R.nextFloat() > Feel.dt * 60) return;
        double[] at = end();
        Fx.mote("dot").at(at[0] + Fx.spread(.6), at[1] + .4, at[2] + Fx.spread(.6)).going(0, 6, 0).size(.08, 0).colour(0xFFFFFF).glow(.6, .7).life(.16);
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
            else left.set(Swings.rest(w, false));
            over = Math.min(.09f, f.move.strike * .75f);
            loose = f.t < f.move.spent ? .15f : smooth((f.t - f.move.spent) / (f.move.end - f.move.spent));
        } else {
            right.set(Swings.rest(w, true));
            left.set(Swings.rest(w, false));
            over = .16f;
            boolean bow = family == Family.BOW, staff = family == Family.STAFF;
            if (f.drawing && (bow || staff)) {
                // Up, and there it stays.
                float k = bow ? smooth(f.draw / .22f) : 1, shake = (bow ? Math.max(0, f.drawn() - .8f) * 5 : .6f) * .0022f;
                left.towards(Swings.drawn(w, false), k);
                right.towards(Swings.drawn(w, true), staff ? 1 : k);
                over = .12f;
                left.x += (float) Math.sin(breath * 53) * shake;
                left.y += (float) Math.sin(breath * 41) * shake;
                if (staff) {
                    left.set(Swings.rest(w, false));
                    left.x += .22f;
                    left.y += .24f;
                    left.z -= .12f;
                    right.x += (float) Math.sin(breath * 37) * .004f;
                    right.y += (float) Math.sin(breath * 43) * .004f;
                }
                loose = .3f;
            } else if (bow && f.loosed < .34f) {
                // It jumps in the hand as the string goes, and sinks.
                float k = 1 - smooth((f.loosed - .08f) / .26f), jump = (float) Math.exp(-f.loosed * 26);
                left.towards(Swings.drawn(w, false), k);
                left.z += .06f * jump;
                left.el += 12 * jump;
                right.towards(Swings.drawn(w, true), k * .7f);
                right.z += .10f * smooth(f.loosed / .07f) * k;
                right.x += .12f * k;
                over = .02f;
            } else if (f.drawing) {
                right.set(Swings.drawn(w, true));
                left.set(Swings.drawn(w, false));
                over = .13f;
                // Further and further back the longer we hold on, and once it is all there the arm shakes with it.
                float k = f.drawn(), k2 = smooth(k), full = Math.max(0, Math.min(1, (f.draw - .56f) * 9)), great = family == Family.GREAT ? 1.5f : 1;
                float shiver = (.0015f * k + .0075f * full) * great;
                right.x += (float) Math.sin(breath * 83) * shiver + .03f * k2;
                right.y += (float) Math.sin(breath * 67) * shiver + (family == Family.GREAT ? .08f : .07f) * k2;
                right.z += .09f * k2;
                right.az += 15 * k2 + (float) Math.sin(breath * 71) * 130 * shiver;
                right.el += 16 * k2;
                if (family == Family.KNIVES) {
                    left.x -= .08f * k2;
                    left.z += .14f * k2;
                    left.y += (float) Math.sin(breath * 73) * shiver + .06f * k2;
                } else if (family == Family.SWORD) {
                    // The other arm comes up in front, as one does to take aim.
                    left.x += .05f * k2;
                    left.y -= .06f * k2;
                }
                loose = .4f;
            }
            float g = f.guarded;
            if (g > .001f) {
                right.towards(Swings.guard(w, true), g);
                left.towards(Swings.guard(w, false), g);
                loose = 1 - .7f * g;
                // Pushed out to meet the blow, for as long as that still counts for something.
                float push = Math.max(0, 1 - f.guardFor / .22f);
                left.z -= .16f * push * push * g;
            }
        }
        boolean cast = Spells.pose(family == Family.BOW ? right : left, spare);
        if (cast) over = .06f;
        arms.free = cast && family != Family.BOW;
        if (cast && family == Family.KNIVES) left.open = 0;
        arms.flask = f.drink >= 0;
        if (f.drink >= 0) {
            // Up from the belt, tipped back, and gone.
            Hand h = family == Family.BOW ? right : left;
            int side = family == Family.BOW ? 1 : -1;
            float up = smooth(f.drink / .2f), tip = smooth((f.drink - .2f) / .16f) * (1 - smooth((f.drink - .56f) / .1f)), away = smooth((f.drink - .6f) / .22f);
            h.x = side * (.34f - .20f * up);
            h.y = -.86f + .54f * up + .12f * tip - .7f * away;
            h.z = -.56f + .06f * tip;
            h.az = side * -12;
            h.el = 78 + 62 * tip;
            h.roll = 0;
            h.open = 0;
            arms.free = family != Family.BOW;
            over = 0;
        }
        if (since < over) {
            // The nearer way round.
            wasRight.az += 360 * Math.round((right.az - wasRight.az) / 360);
            wasLeft.az += 360 * Math.round((left.az - wasLeft.az) / 360);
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
        float real = Math.min(.05f, Feel.real);
        sink += (Feel.pace - paceWas) * 1.5f;
        paceWas = Feel.pace;
        sink -= (heft * 80 + sink * 6) * real;
        heft += sink * real;
        // Where the hand is beside where the blow alone would have it: what trails behind the blade has to start from the blade.
        if (swing != null) for (int i = 0; i < 2; i++) {
            Hand h = i == 0 ? right : left;
            if (i == 0 || swing.left != null) (i == 0 ? swing.right : swing.left).at(f.t, to);
            else to.set(h);
            off[i][0] = -to.x;
            off[i][1] = -to.y;
            off[i][2] = -to.z;
        }
        sway(right, 1, loose, f);
        sway(left, -1, loose, f);

        if (swing != null) for (int i = 0; i < 2; i++) {
            Hand h = i == 0 ? right : left;
            off[i][0] += h.x;
            off[i][1] += h.y;
            off[i][2] += h.z;
        }
        if (f.move != null) trail(f, swing);
        else trail.clear();
        for (Edge e : trail) e.age += f.stuck > 0 ? Feel.real * .4f : Math.max(dt, Feel.real * .5f);
        while (!trail.isEmpty() && trail.peekFirst().age > LASTS) trail.removeFirst();

        if (Minecraft.getMinecraft().gameSettings.thirdPersonView != 0 || f.dying >= 0 || Mine.KIT.bare() && f.shown.isEmpty()) return;
        arms.time = breath;
        if (family == Family.BOW) {
            boolean reckon = f.move != null && f.move.id.equals("bow.reckon.1");
            float d = f.drawing ? f.drawn() : reckon ? smooth((f.t - .34f) / .2f) * (f.t < .605f ? 1 : 0) : 0;
            arms.draw = d * (1.6f - .6f * d) * .97f;
            arms.arrow = f.drawing || reckon && f.t > .34f && f.t < .605f || f.loosed > .2f && f.move == null && !cast;
            arms.twang = reckon && f.t > .605f ? f.t - .605f : f.loosed;
        }
        arms.flame += ((w.is("candlewright") ? 1 + .13f * f.flame : 1) - arms.flame) * Math.min(1, dt * 14);
        boolean pulls = w.is("briar") && (f.move != null && f.t > f.move.strike - .07f && f.t < f.move.spent + .11f || f.drawing);
        for (int i = 0; i < 2; i++) {
            boolean now = pulls && (f.move == null || !f.move.id.equals(i == 0 ? "briar.2" : "briar.1"));
            arms.taut[i] += ((now ? 1 : 0) - arms.taut[i]) * Math.min(1, dt * (now ? 40 : 7));
        }
        arms.fill(s.hands, w, Mine.KIT.armour, right, left);
        if (w.is("candlewright")) burn(s, f);
        ribbon(s, f, 0);
        ribbon(s, f, 1);
        if (glint < .22f) {
            float[] d = right.along();
            double[] at = family == Family.BOW ? Flights.tip() : Fight.turn(s, (right.x + d[0] * .9) * wide(s), (right.y + d[1] * .9) * wide(s), right.z + d[2] * .9, new double[3]);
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
        // What is heavy hangs in the hands: it goes slower and further, and sinks when we stop.
        boolean great = f.weapon().family == Family.GREAT;
        double slow = great ? 1.15 : 1.9;
        float deep = great ? 2.2f : 1;
        h.y += (float) Math.sin(breath * slow + side * .4) * .006f * deep * rest;
        h.x += (float) Math.sin(breath * slow / 2 + side) * .004f * deep * rest;
        h.el += (float) Math.sin(breath * slow + side * .4 - .6) * .9f * deep * rest;
        if (great) {
            h.y += heft * .5f * (.3f + .7f * much);
            h.el += heft * 60 * (.3f + .7f * much);
            h.az += Feel.trailX * 9 * much;
        }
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

    /** The flame on Candlewright lights whatever is near, and loses sparks. */
    private void burn(Stage s, Fight f) {
        double[] at = end();
        float k = .5f + .13f * f.flame, lick = .92f + .08f * (float) Math.sin(breath * 31);
        s.lamps.add(new Stage.Lamp(at[0], at[1], at[2], 1.5f * k * lick, .8f * k * lick, .28f * k * lick, 4 + .5f * f.flame));
        if (Fx.R.nextFloat() < Feel.dt * (5 + 7 * f.flame)) Fx.mote("ember").at(at[0] + Fx.spread(.06), at[1], at[2] + Fx.spread(.06)).going(Fx.spread(.5), .7 + Fx.R.nextDouble(), Fx.spread(.5)).size(.04 + .004 * f.flame, -.04).colour(Fx.R.nextBoolean() ? 0xFFD070 : 0xFF8A30).glow(2.2, 1).life(.4);
    }

    // ---- the path of the blade

    private void trail(Fight f, Swings.Swing swing) {
        Move m = f.move;
        if (swing == null || f.weapon().is("gatekeeper") || f.weapon().is("heron") && m.weapon != null || m.reach > 8 || !m.family.melee() && !m.id.contains("reckon") && !m.id.endsWith("stave") && !m.id.endsWith("shove")) return;
        float from = Math.max(trailTo, m.strike * .82f), end = Math.min(f.t, m.spent + (f.weapon().is("briar") ? .1f : .035f));
        while (from < end) {
            from = Math.min(end, from + .003f);
            for (int hand = 0; hand < 2; hand++) {
                if (swing.lead != 0 && (swing.lead < 0) != (hand == 1) || hand == 1 && swing.left == null) continue;
                // The end of a whip is where the hand was a while ago.
                (hand == 0 ? swing.right : swing.left).at(f.weapon().is("briar") ? from - .07f : from, to);
                float[] d = to.along();
                float a = heel(f.weapon()) * Rig.SIZE, b = tip(f.weapon()) * Rig.SIZE;
                trail.addLast(new Edge(hand, new float[]{to.x + d[0] * a, to.y + d[1] * a, to.z + d[2] * a}, new float[]{to.x + d[0] * b, to.y + d[1] * b, to.z + d[2] * b}));
            }
        }
        trailTo = Math.max(trailTo, from);
    }

    static double wide(Stage s) {
        return Math.tan(Math.toRadians(s.fov / 2)) / Math.tan(Math.toRadians(31));
    }

    /** Seconds until the last of it is gone. */
    private static final float LASTS = .12f;

    /** From where to where the blade is, in blocks from the hand. */
    private static float mark(Weapon w, String name, float or) {
        float[] m = com.hoard.engine.arms.Arsenal.of(w.id).marks.get(name);
        return m == null ? or : m[2] / 16;
    }

    private static float heel(Weapon w) {
        if (w.is("briar")) return 3.4f;
        return mark(w, "heel", .4f);
    }

    private static float tip(Weapon w) {
        if (w.is("briar")) return 4.8f;
        if (w.is("candlewright")) return .45f + 1.2f * I.arms.flame;
        return mark(w, "tip", 1.6f);
    }

    /** What the air behind it looks like: first where the blade is, then where it was. */
    private static int[] air(Weapon w) {
        switch (w.id) {
            case "floe": return new int[]{0xF2FDFF, 0x9FE2FF, 0x4E9AD8};
            case "candlewright": return new int[]{0xFFF6D8, 0xFFB548, 0xE0561C};
            case "flintsteel": return new int[]{0xFFF0D0, 0xFFC060, 0x9A5A30};
            case "gatekeeper": return new int[]{0xF0F0F4, 0xA8AAB8, 0x5C5E70};
            case "briar": return new int[]{0xF4FFE0, 0xA8D070, 0x4E7A38};
            case "wasps": return new int[]{0xFFFFF0, 0xF0E6B0, 0xB0A070};
            case "miller": return new int[]{0xFFF8E6, 0xDCCAA2, 0x8E7650};
            case "longdrop": return new int[]{0xFFF4DC, 0xCDB182, 0x7A6244};
            case "patience": return new int[]{0xF6F4EC, 0xB8B2A2, 0x6E6A60};
            case "woodsplitter": return new int[]{0xFFF6E8, 0xCDBCA0, 0x7C6A54};
            default: return new int[]{0xFFFFFF, 0xDCE2EA, 0x8E98A8};
        }
    }

    /**
     * A crescent of hard steps, brightest at the blade and narrower the further back, until only a line along the outside is left. Each step is
     * so many pixels wide, as if somebody had painted it.
     */
    private void ribbon(Stage s, Fight f, int hand) {
        int n = 0;
        for (Edge e : trail) if (e.hand == hand) n++;
        if (n < 3) return;
        Weapon w = f.weapon();
        boolean heavy = f.move != null && f.move.heavy, great = w.family == Family.GREAT, small = w.family == Family.KNIVES, burns = w.is("candlewright") || w.is("floe");
        int[] air = air(w);
        double k = wide(s);
        Edge[] all = new Edge[n];
        int i = 0;
        for (Edge e : trail) if (e.hand == hand) all[i++] = e;
        // How much of the length each step takes, the newest first: from the outside in.
        float[][] deep = small ? new float[][]{{.62f, .20f}, {.34f, .10f}, {.14f, 0}} : great ? new float[][]{{.92f, .50f}, {.62f, .26f}, {.32f, .08f}, {.14f, 0}} : new float[][]{{.78f, .34f}, {.46f, .16f}, {.22f, .06f}, {.10f, 0}};
        float strong = (heavy ? 1 : .8f) * (great ? .9f : 1), glow = burns ? 1.8f : great ? .55f : heavy ? 1.25f : .95f;
        int steps = deep.length, from = n - 1;
        for (int step = 0; step < steps && from > 0; step++) {
            float until = LASTS * (step + 1) / steps * (step == 0 ? .8f : 1);
            int to = from;
            while (to > 0 && all[to].age < until) to--;
            if (to == from) continue;
            int c = step == 0 ? air[0] : step == 1 ? air[1] : air[2];
            float a = strong * (step == 0 ? .74f : step == 1 ? .52f : step == 2 ? .36f : .22f);
            // The outer part of the step, and a fainter one inside it.
            band(s, all, to, from, hand, k, 1 - deep[step][0] * .5f, 1, c, a, glow);
            band(s, all, to, from, hand, k, 1 - deep[step][0], 1 - deep[step][0] * .5f, step == 0 ? air[1] : c, a * .45f, glow);
            from = to;
        }
        // And what comes off it as it goes.
        if (!great && !burns || f.stuck > 0 || all[n - 1].age > .02f) return;
        for (int j = Math.max(0, n - 8); j < n; j += 2) {
            Edge e = all[j];
            float along = .55f + Fx.R.nextFloat() * .45f;
            double[] at = Fight.turn(s, (e.heel[0] + (e.tip[0] - e.heel[0]) * along) * k, (e.heel[1] + (e.tip[1] - e.heel[1]) * along) * k, e.heel[2] + (e.tip[2] - e.heel[2]) * along, new double[3]);
            Fx.Bit b = Fx.mote(burns ? w.is("floe") ? "flake" : "ember" : "dot").at(at[0], at[1], at[2]).going(Fx.spread(1.6), Fx.spread(1.2), Fx.spread(1.6)).colour(air[Fx.R.nextInt(3)]).life(.18 + Fx.R.nextDouble() * .25);
            if (burns) b.size(.09, -.1).glow(1.8, 1).air(2, 2);
            else b.size(.045 + Fx.R.nextDouble() * .04, 0).glow(.3, .8).air(5, 3);
        }
    }

    private void band(Stage s, Edge[] all, int from, int to, int hand, double k, float in, float out, int colour, float much, float glow) {
        int n = to - from + 1;
        double[] at = new double[n * 3], one = new double[3], two = new double[3];
        float[] across = new float[n * 3], width = new float[n], alpha = new float[n];
        for (int i = 0; i < n; i++) {
            Edge e = all[from + i];
            float[] a = new float[3], b = new float[3];
            for (int j = 0; j < 3; j++) {
                a[j] = e.heel[j] + (e.tip[j] - e.heel[j]) * in + off[hand][j];
                b[j] = e.heel[j] + (e.tip[j] - e.heel[j]) * out + off[hand][j];
            }
            Fight.turn(s, a[0] * k, a[1] * k, a[2], one);
            Fight.turn(s, b[0] * k, b[1] * k, b[2], two);
            double l = 0;
            for (int j = 0; j < 3; j++) {
                at[i * 3 + j] = (one[j] + two[j]) / 2;
                across[i * 3 + j] = (float) (two[j] - one[j]);
                l += (two[j] - one[j]) * (two[j] - one[j]);
            }
            width[i] = (float) Math.sqrt(l);
            alpha[i] = much;
        }
        Stage.Ribbon r = new Stage.Ribbon(at, width, alpha, (colour >> 16 & 255) / 255f, (colour >> 8 & 255) / 255f, (colour & 255) / 255f, glow);
        r.across = across;
        s.ribbons.add(r);
    }
}
