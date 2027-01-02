package com.hoard.game.client;

import com.hoard.engine.gl.Stage;
import com.hoard.game.client.arms.Hand;
import com.hoard.game.client.arms.Rig;
import com.hoard.game.client.arms.Slash;
import com.hoard.game.client.arms.Swings;
import com.hoard.rpg.Family;
import com.hoard.rpg.Move;
import com.hoard.rpg.Weapon;

import net.minecraft.client.Minecraft;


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
    private float breath;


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
        // The hand that stands in the way: the one with the shield, unless the weapon itself is what stops it, and the left one is only laid on that.
        Hand wards = family == Family.GREAT || w.is("gatekeeper") || w.is("heron") ? right : left;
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
                    left.x += .04f;
                    left.y += .08f;
                    left.z -= .04f;
                    right.x += (float) Math.sin(breath * 37) * .004f;
                    right.y += (float) Math.sin(breath * 43) * .004f;
                    // A dowsing rod pulls.
                    if (w.is("dowser")) {
                        right.el += (float) (Math.sin(breath * 6.3) * 2.2 + Math.sin(breath * 17) * .8);
                        right.roll += (float) Math.sin(breath * 4.1) * 5;
                    }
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
                right.az += (family == Family.GREAT ? 4 : 15) * k2 + (float) Math.sin(breath * 71) * 130 * shiver;
                right.el += (family == Family.GREAT ? 6 : 16) * k2;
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
                wards.z -= .16f * push * push * g;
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
            float k = (float) (Math.exp(-f.knocked * (family == Family.GREAT ? 7 : 11)) * Math.cos(f.knocked * 24)), out = f.parried < .4f ? -1.3f : 1;
            wards.z += .2f * k * out;
            wards.y += .05f * k;
            wards.az += 9 * k;
            wards.el += 7 * k * out;
            if (family == Family.KNIVES) {
                // Two blades crossed: both of them stop it.
                right.z += .12f * k * out;
                right.az -= 9 * k;
            } else if (wards == left) right.z += .05f * k;
        }
        float real = Math.min(.05f, Feel.real);
        sink += (Feel.pace - paceWas) * 1.5f;
        paceWas = Feel.pace;
        sink -= (heft * 80 + sink * 6) * real;
        heft += sink * real;
        sway(right, 1, loose, f);
        sway(left, -1, loose, f);

        if (Minecraft.getMinecraft().gameSettings.thirdPersonView == 0 && f.dying < 0 && (f.down >= 1 || Mine.KIT.bare())) load(s, dt);
        if (Minecraft.getMinecraft().gameSettings.thirdPersonView != 0 || f.dying >= 0 || Mine.KIT.bare() && f.shown.isEmpty() || f.down >= 1) return;
        arms.time = breath;
        if (family == Family.BOW) {
            boolean reckon = f.move != null && f.move.id.equals("bow.reckon.1");
            float d = f.drawing ? f.drawn() : reckon ? smooth((f.t - .34f) / .2f) * (f.t < .605f ? 1 : 0) : 0;
            arms.draw = d * (1.6f - .6f * d) * .97f;
            arms.arrow = f.drawing || reckon && f.t > .34f && f.t < .605f || f.loosed > .2f && f.move == null && !cast;
            arms.twang = reckon && f.t > .605f ? f.t - .605f : f.loosed;
        }
        arms.swings += ((f.inspect >= 0 ? 4 : 1) - arms.swings) * Math.min(1, dt * 3);
        arms.lifted = f.drawing && family == Family.GREAT ? Math.min(1, arms.lifted + dt * 6) : Math.max(0, arms.lifted - dt * 8);
        // Breathed on, it lives a moment, even where there is nothing but a wick.
        float breathed = w.is("candlewright") && f.inspect > .8f && f.inspect < 2.2f ? .7f * (float) Math.sin((f.inspect - .8f) / 1.4f * Math.PI) : 0;
        arms.flame += (breathed + (w.is("candlewright") ? f.flame <= 0 ? 0 : .6f + .17f * f.flame : 1) - arms.flame) * Math.min(1, dt * 14);
        boolean pulls = w.is("briar") && (f.move != null && f.t > f.move.strike - .07f && f.t < f.move.spent + .11f);
        for (int i = 0; i < 2; i++) {
            boolean now = pulls && (f.move == null || !f.move.id.equals(i == 0 ? "briar.2" : "briar.1"));
            arms.taut[i] += ((now ? 1 : 0) - arms.taut[i]) * Math.min(1, dt * (now ? 40 : 7));
        }
        arms.fill(s.hands, w, Mine.KIT.armour, right, left);
        if (w.is("candlewright")) burn(s, f);
        if (family == Family.STAFF) {
            // What glows at the head of a staff lights the grass and the faces near it, a little more when it is at work.
            int c = Flights.colour(w);
            float k = (1 - f.down) * (f.move != null || f.drawing ? .75f : .45f) * (1 + .06f * (float) Math.sin(breath * 2.3)) / 255;
            double[] at = Fight.turn(s, arms.tip[0] * wide(s), arms.tip[1] * wide(s), arms.tip[2], new double[3]);
            s.lamps.add(new Stage.Lamp(at[0], at[1], at[2], (c >> 16 & 255) * k, (c >> 8 & 255) * k, (c & 255) * k, 6));
        }
        if (f.move != null && swing != null && cuts(w, f.move)) {
            slash.ring = f.ring;
            for (int i = 0; i < 2; i++) slash.draw(s, w, f.move, swing, i, f.t, (float) wide(s), Math.max(.6f, arms.flame));
            if (f.stuck <= 0) scatter(s, w, f.move, f.t);
        }
        if (glint < .22f) {
            float[] d = right.along();
            double[] at = family == Family.BOW ? Flights.tip() : Fight.turn(s, (right.x + d[0] * .9) * wide(s), (right.y + d[1] * .9) * wide(s), right.z + d[2] * .9, new double[3]);
            s.motes.add(new Stage.Mote("star", at[0], at[1], at[2], .5f * (1 - glint / .22f) + .1f, glint * 300, 1, .95f, .8f, 1, 2.6f));
        }
    }

    private final Rig arms2 = new Rig();
    private final Hand lr = new Hand(), ll = new Hand(), box = new Hand();

    /** Something in our arms that is no weapon: a bucket by its handle, or a sack, or a coat that is somebody's. */
    private void load(Stage s, float dt) {
        float k = com.hoard.game.client.tale.Yard.carried();
        if (k <= 0) return;
        String what = com.hoard.game.client.tale.Yard.load();
        k = smooth(k);
        double w = Feel.stride * Math.PI * 2, pace = Feel.pace * (.35 + .65 * Feel.bob);
        float bob = (float) (-Math.abs(Math.sin(w)) * .03 * pace + Math.sin(breath * 1.7) * .005), roll = (float) (Math.sin(w) * .02 * pace), low = (1 - k) * .8f;
        String sleeve = Mine.KIT.armour;
        com.hoard.engine.model.Model m = com.hoard.game.client.tale.Yard.model(what);
        arms2.elbows(-.62, -1.1, .25, .62, -1.1, .25);
        if (what.equals("water")) {
            lr.set(new Hand(.36 + roll, -.36 + bob - low, -.98, 78, 0, 0));
            box.set(new Hand(.36 + roll * 1.6, -.36 + bob - low - 12.5 * Rig.SIZE / 16, -.98 + Math.sin(w) * .03 * pace, 0, 90 + Math.sin(w) * 5 * pace, Math.sin(w + .6) * 4 * pace));
            arms2.held(s.hands, 0, m, box, Rig.SIZE);
            arms2.arm(s.hands, com.hoard.engine.arms.Sleeves.of(sleeve, 1), lr, 1);
            return;
        }
        boolean sack = what.equals("sack");
        box.set(new Hand(.02 + roll, (sack ? -.72 : -.56) + bob - low, sack ? -.95 : -.85, 0, sack ? 84 : 76, sack ? 4 : -3));
        arms2.held(s.hands, 0, m, box, sack ? .9f : .8f);
        float y = (sack ? -.62f : -.58f) + bob - low;
        lr.set(new Hand(.36 + roll, y, sack ? -.9 : -.8, -60, 8, 90).open(1));
        ll.set(new Hand(-.34 + roll, y - .02, sack ? -.9 : -.8, 60, 8, 90).open(1));
        arms2.arm(s.hands, com.hoard.engine.arms.Sleeves.of(sleeve, 1), lr, 1);
        arms2.arm(s.hands, com.hoard.engine.arms.Sleeves.of(sleeve, -1), ll, -1);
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
        if (f.run > 0 || f.slide >= 0) {
            // Running, the hands come down and in, and pump: a fist is no good for anything else just then.
            float k = f.slide >= 0 ? 1 : f.run * f.run * (3 - 2 * f.run), b = f.slide >= 0 ? 0 : Feel.pace;
            k *= much;
            h.y -= .10f * k;
            h.x -= side * .05f * k;
            h.el -= 11 * k;
            h.az -= side * 9 * k;
            h.y += (float) Math.sin(w + (side > 0 ? 0 : Math.PI)) * .045f * k * b;
            h.z += (float) Math.cos(w + (side > 0 ? 0 : Math.PI)) * .06f * k * b;
        }
        if (f.down > 0) {
            float k = smooth(f.down);
            h.y -= .95f * k;
            h.el -= 40 * k;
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
            // What is long is held lower and further off, or the best of it is above the picture.
            h.y += ((great ? -.42f : -.2f) - h.y) * k;
            if (great) h.z -= .25f * k;
            h.el += (74 - h.el) * k * .6f;
            h.az += -30 * k;
            h.roll += (float) Math.sin(Math.max(0, f.inspect - .4f) * 1.9) * 150 * k;
        }
    }

    /** The flame on Candlewright lights whatever is near, and loses sparks. */
    private void burn(Stage s, Fight f) {
        // Until it has cut somebody it is a sword with a gutter for oil.
        if (f.flame <= 0 && arms.flame < .05f) return;
        double[] at = end();
        float k = .2f + .16f * f.flame, lick = .92f + .08f * (float) Math.sin(breath * 31);
        s.lamps.add(new Stage.Lamp(at[0], at[1], at[2], 1.5f * k * lick, .8f * k * lick, .28f * k * lick, 4 + .5f * f.flame));
        if (Fx.R.nextFloat() < Feel.dt * (5 + 7 * f.flame)) Fx.mote("ember").at(at[0] + Fx.spread(.06), at[1], at[2] + Fx.spread(.06)).going(Fx.spread(.5), .7 + Fx.R.nextDouble(), Fx.spread(.5)).size(.04 + .004 * f.flame, -.04).colour(Fx.R.nextBoolean() ? 0xFFD070 : 0xFF8A30).glow(2.2, 1).life(.4);
    }

    // ---- the path of the blade

    /** Which blows cut the air: not those that push, throw or prick. */
    private static boolean cuts(Weapon w, Move m) {
        return !w.is("gatekeeper") && !(w.is("heron") && m.weapon != null) && m.reach <= 8 && (m.family.melee() || m.id.contains("reckon") || m.id.endsWith("stave") || m.id.endsWith("shove"));
    }

    static double wide(Stage s) {
        return Math.tan(Math.toRadians(s.fov / 2)) / Math.tan(Math.toRadians(31));
    }

    private static float tip(Weapon w) {
        if (w.is("briar")) return 4.8f;
        if (w.is("candlewright")) return .45f + 1.2f * Math.max(.6f, I.arms.flame);
        return Slash.mark(w, "tip", 1.6f);
    }

    private final Slash slash = new Slash();

    /** And what comes off it as it goes. */
    private void scatter(Stage s, Weapon w, Move m, float t) {
        boolean burns = w.is("candlewright") || w.is("floe");
        if (w.family != Family.GREAT && !burns || t < m.strike || t > m.spent) return;
        int[] air = Slash.air(w);
        float[] d = right.along();
        double k = wide(s), l = tip(w) * Rig.SIZE;
        for (int j = 0; j < 3; j++) {
            double at = l * (.5 + Fx.R.nextFloat() * .5);
            double[] p = Fight.turn(s, (right.x + d[0] * at) * k, (right.y + d[1] * at) * k, right.z + d[2] * at, new double[3]);
            Fx.Bit b = Fx.mote(burns ? w.is("floe") ? "flake" : "ember" : "dot").at(p[0], p[1], p[2]).going(Fx.spread(1.6), Fx.spread(1.2), Fx.spread(1.6)).colour(air[Fx.R.nextInt(3)]).life(.18 + Fx.R.nextDouble() * .25);
            if (burns) b.size(.09, -.1).glow(1.8, 1).air(2, 2);
            else b.size(.045 + Fx.R.nextDouble() * .04, 0).glow(.3, .8).air(5, 3);
        }
    }
}
