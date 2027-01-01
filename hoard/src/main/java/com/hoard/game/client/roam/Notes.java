package com.hoard.game.client.roam;

import com.hoard.engine.cast.Motion;
import com.hoard.engine.cast.Roles;
import com.hoard.engine.gl.Stage;
import com.hoard.engine.land.Places;
import com.hoard.game.Hoard;
import com.hoard.game.client.Noises;
import com.hoard.game.client.Passing;
import com.hoard.rpg.Haunts;

import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.util.MathHelper;

/** All the small things there are to notice. */
final class Notes {
    /** The way to the sun, in degrees: west, and a little north. */
    static final float SUN = 106.7f;
    private static final String FIELDS = "vale mirrormere westering downs", TOWNS = "highwick underwick";

    private Notes() {
    }

    private static EntityPlayerSP p() {
        return net.minecraft.client.Minecraft.getMinecraft().thePlayer;
    }

    /** One of the places off the way that we have not come to yet, more or less in front of us, or null. */
    private static double[] unfound(EntityPlayerSP p, float heading, double least, double most, double aside) {
        double[] best = null;
        double near = most;
        for (com.hoard.engine.land.Places.Place a : Hoard.places().like("aside ")) {
            double dx = a.x - p.posX, dz = a.z - p.posZ, d = Math.hypot(dx, dz);
            float off = net.minecraft.util.MathHelper.wrapAngleTo180_float((float) Math.toDegrees(Math.atan2(-dx, dz)) - heading);
            if (d < least || d > near || Math.abs(off) > aside || a.y < 64 || Passing.flag("found." + a.name)) continue;
            near = d;
            best = new double[]{a.x, a.y, a.z};
        }
        return best;
    }

    /** Left or right, as it falls. */
    private static int side() {
        return Math.random() < .5 ? -1 : 1;
    }

    /** Whoever lives hereabouts and has no name, a man or a woman. */
    private static String anybody() {
        int[] who = {1, 2, 5, 6, 7, 8};
        return (Math.random() < .5 ? "townsman " : "townswoman ") + who[(int) (Math.random() * who.length)];
    }

    /** Out of the haze and into it again: nobody ever sees a bird begin, or stop. */
    private static void haze(Body b, EntityPlayerSP p, float age) {
        b.actor.gone = (float) Math.max(0, Math.min(1, Math.max(1 - age / 1.3, (b.far(p) - 70) / 13)));
    }

    /** The same for one that only comes out of it. */
    private static void comes(Note n) {
        if (n.age < 1.5f) for (Body b : n.cast) b.actor.gone = Math.max(0, 1 - n.age / 1.3f);
    }

    static final Note[] ALL = {
            // ---- the weather, which has been shown where to go
            new Note("a gust comes over the field", Note.AIR, FIELDS + " rustwood", 0, 60) {
                private double fx, fz;
                private float much;

                @Override
                void set() {
                    // From in front of us and to one side, so that one sees it coming a long way.
                    double r = Math.toRadians(heading + 180 + side() * rand(18, 50));
                    fx = -Math.sin(r);
                    fz = Math.cos(r);
                }

                @Override
                void play(float dt, EntityPlayerSP p) {
                    if (when(.2, dt)) Passing.gust();
                    much = (float) Math.max(0, Math.min(1, Math.min(t / 1.5, (11 - t) / 2.5)));
                }

                @Override
                void show(Stage s, float dt) {
                    double far = t * 11 - 62, gx = x + fx * far, gz = z + fz * far;
                    if (much > 0) s.mood.gust(gx, gz, gx + fx, gz + fz, much);
                }

                @Override
                double[] eye() {
                    double far = Math.min(-8, t * 11 - 62);
                    return t < 11 ? new double[]{x + fx * far, y + 2, z + fz * far} : null;
                }
            },
            new Note("light through a gap in the cloud", Note.AIR, FIELDS + " mirrormere rustwood sallows cold", 0, 200) {
                private double[] at;

                @Override
                boolean fits() {
                    return (at = unfound(p(), heading, 45, 170, 34)) != null;
                }

                @Override
                void set() {
                }

                @Override
                void play(float dt, EntityPlayerSP p) {
                }

                @Override
                void show(Stage s, float dt) {
                    // It rests there for a while on something we have not been to. Nobody says anything.
                    s.mood.shaft(at[0], at[1], at[2], 12, (float) Math.max(0, Math.min(1, Math.min(t / 4, (18 - t) / 4))));
                }

                @Override
                double[] eye() {
                    return t < 18 ? new double[]{at[0], at[1] + 9, at[2]} : null;
                }
            },
            new Note("a star comes down behind something", Note.AIR, FIELDS + " mirrormere rustwood sallows cold", 0, 400) {
                private double[] at;

                @Override
                boolean fits() {
                    // Near the sun nobody would see it.
                    float a = ((heading % 360) + 360) % 360;
                    return a > 190 && a < 350 && (at = unfound(p(), heading, 60, 420, 30)) != null;
                }

                @Override
                void set() {
                }

                @Override
                void play(float dt, EntityPlayerSP p) {
                }

                @Override
                void show(Stage s, float dt) {
                    if (t < 3.2f) s.mood.star(at[0], at[2], t / 3.2f);
                }

                @Override
                double[] eye() {
                    double dx = at[0] - x, dz = at[2] - z, l = Math.max(1, Math.hypot(dx, dz));
                    return t < 3.2f ? new double[]{x + dx / l * 30, y + 24, z + dz / l * 30} : null;
                }
            },
            // ---- beasts, on their own business
            new Note("hare", Note.COMES, FIELDS + " rustwood", 13, 30, "hare") {
                {
                    tail = 2.8;
                }

                private Body b, c;
                /** Never twice running the same: one is a clod of earth, two are after each other, one sits up with the light in its ears. */
                private int turn = (int) rand(0, 3);

                @Override
                void set() {
                    turn = (turn + 1) % 3;
                    b = come("hare", 0, 0).go(x, z, turn == 1 ? 8 : 5.5);
                    c = turn == 1 ? come("hare", 0, 2.8) : null;
                }

                @Override
                void play(float dt, EntityPlayerSP p) {
                    if (c != null) {
                        chase(dt, p);
                        return;
                    }
                    if (beat == 0 && (b.there() || t > 5)) {
                        b.stop();
                        if (turn == 0) b.act("freeze");
                        else b.mood(Motion.SIT);
                        b.watches = true;
                        beat(1);
                    }
                    if (beat == 1 && turn == 0 && when(2.4, dt) && near(b, p) > 12) b.act("wash");
                    if (beat == 1 && (near(b, p) < 9.5 || t > (turn == 0 ? 5.5 : 7.5))) {
                        b.m.act = null;
                        b.mood(Motion.STAND).watches = false;
                        // Whoever has had a good look at us need not run.
                        on(b, turn == 0 || near(b, p) < 12 ? 9.5 : 2.2);
                        beat(2);
                    }
                    if (beat == 2) further(b, turn == 0 || near(b, p) < 12 ? 6 : 2.2);
                }

                private void chase(float dt, EntityPlayerSP p) {
                    if (beat == 0) {
                        if (t > .1f) c.go(b.x, b.z, 8);
                        if (b.there() || t > 5) {
                            b.stop();
                            beat(1);
                        }
                    }
                    if (beat == 1) {
                        // It has turned round. That was not in the plan.
                        if (b.far(c) > 1.2 && t < 1.6f) c.go(b.x, b.z, 5);
                        else c.stop();
                        b.toward(c);
                        c.toward(b);
                        if (t > 2.6f || Math.min(near(b, p), near(c, p)) < 8) {
                            c.go(inX, inZ, 8);
                            beat(2);
                        }
                    }
                    // And now the other way about.
                    if (beat == 2) {
                        further(c, 7);
                        if (t > .4f) b.go(c.x, c.z, 7.4);
                    }
                }
            },
            new Note("fox crossing", Note.COMES, FIELDS + " rustwood", 14, 34, "fox") {
                {
                    tail = 5;
                }

                private static final float SMALL = .62f;
                private Body b, cub;
                /** It looks at us; or sits down to it; or it is not us it has stopped for. */
                private int turn = (int) rand(0, 3);

                @Override
                void set() {
                    turn = (turn + 1) % 3;
                    b = come("fox", 0, 0).go(x, z, 2.6);
                    cub = null;
                    if (turn != 2) return;
                    cub = come("fox", 0, 5);
                    cub.actor.scale = SMALL;
                }

                @Override
                void play(float dt, EntityPlayerSP p) {
                    // Halfway over it stops, and has a good look at us. Then it remembers what it was about.
                    if (cub != null) {
                        after(dt, p);
                        return;
                    }
                    if (beat == 0 && (b.there() || t > 9)) {
                        b.stop();
                        b.watches = true;
                        if (turn == 1 && near(b, p) > 14) b.mood(Motion.SIT);
                        beat(1);
                    }
                    if (beat == 1 && t > (near(b, p) < 10 ? .5 : turn == 1 ? 4.2 : 2.2)) {
                        b.mood(Motion.STAND).watches = false;
                        on(b, near(b, p) < 12 ? 7 : 2.8);
                        beat(2);
                    }
                    if (beat == 2) further(b, 2.8);
                }

                /** Somebody small has found something to smell at, and is called, without a word. */
                private void after(float dt, EntityPlayerSP p) {
                    boolean near = Math.min(near(b, p), near(cub, p)) < 12;
                    // Short legs have further to go.
                    cub.m.walked += cub.m.forward * dt * (1 / SMALL - 1);
                    if (beat == 0) {
                        if (t > 2.2f && t < 4.6f && !near) {
                            cub.stop();
                            if (when(2.3, dt)) cub.act("sniff");
                        } else if (!cub.busy()) cub.go(b.x, b.z, t > 4.6f ? 5 : 2.4);
                        if (b.there()) b.toward(cub);
                        if (b.there() && cub.far(b) < 1.5 || t > 14 || near) {
                            cub.m.act = null;
                            on(b, near ? 7 : 2.8);
                            beat(1);
                        }
                    }
                    if (beat == 1) {
                        further(b, near ? 6 : 2.8);
                        if (cub.far(b) > 1.3) cub.go(b.x, b.z, near ? 7 : 3.4);
                        else cub.stop();
                    }
                }
            },
            new Note("fox at a mousehole", Note.WAITS, FIELDS + " rustwood", 13, 30, "fox") {
                private Body b;

                {
                    green = true;
                }

                @Override
                void set() {
                    b = put("fox", 0, 0, (float) rand(60, 120));
                }

                @Override
                void play(float dt, EntityPlayerSP p) {
                    if (beat == 0 && when(.6, dt)) b.act("sniff");
                    if (beat == 0 && t > 5) t = 0;
                    if (beat == 0 && inView > 1.2f && !b.busy()) {
                        b.act("pounce");
                        beat(1);
                    }
                    if (beat < 2 && near(b, p) < 9) beat(2);
                    // Nothing. It walks off as if that had been the idea.
                    if (beat == 1 && t > 4.5f) beat(2);
                    if (beat == 2) further(b, near(b, p) < 12 ? 7 : 2.2);
                }
            },
            new Note("deer looks back", Note.WAITS, FIELDS + " rustwood cold", 24, 58, "deer") {
                private Body b;

                {
                    sky = true;
                    high = 2;
                }

                @Override
                void set() {
                    b = put("deer", 0, 0, 70).mood(Motion.EAT);
                }

                @Override
                void play(float dt, EntityPlayerSP p) {
                    if (beat == 0 && (inView > .8f || near(b, p) < 18)) {
                        b.mood(Motion.STAND).act("back");
                        beat(1);
                    }
                    if (beat == 1 && t > (near(b, p) < 18 ? .6 : 4)) {
                        b.watches = false;
                        beat(2);
                    }
                    if (beat == 2) further(b, near(b, p) < 22 ? 7 : 1.5);
                }
            },
            new Note("two deer cross", Note.COMES, "vale mirrormere rustwood downs", 18, 40, "deer") {
                private Body a, b;

                {
                    high = 2;
                }

                @Override
                void set() {
                    a = come("deer", 0, 0).go(x, z, 7.5);
                    b = come("deer", 1.4, 0);
                }

                @Override
                void play(float dt, EntityPlayerSP p) {
                    // The second one always thinks about it.
                    if (when(1.9, dt)) b.go(x, z, 8.2);
                    if (a.there() && beat == 0) {
                        on(a, 7.5);
                        beat = 1;
                    } else if (a.there()) further(a, 5);
                    if (t > 2.2f) further(b, 6);
                }
            },
            new Note("stag against the sky", Note.WAITS, "rustwood cold downs", 30, 62, "stag") {
                private Body b;

                {
                    sky = true;
                    high = 2;
                }

                @Override
                void set() {
                    b = put("stag", 0, 0, 90);
                }

                @Override
                void play(float dt, EntityPlayerSP p) {
                    if (beat == 0 && when(4, dt)) b.watches = true;
                    // He does not run. He has decided to be somewhere else.
                    if (beat == 0 && (near(b, p) < 24 || inView > 14)) {
                        b.watches = false;
                        beat(1);
                    }
                    if (beat == 1) further(b, near(b, p) < 16 ? 6 : 1.4);
                }
            },
            new Note("late sheep", Note.COMES, FIELDS, 12, 34, "sheep") {
                private Body b;

                @Override
                void set() {
                    b = come("sheep", 0, 0).go(x, z, 2.8);
                }

                @Override
                void play(float dt, EntityPlayerSP p) {
                    // The others are over there somewhere. One of them answers.
                    if (beat == 0 && b.there()) {
                        b.act("bleat");
                        b.noise("life.bleat", 1.3, 1.1);
                        beat(1);
                    }
                    if (beat == 1 && when(2.2, dt)) Noises.at("life.bleat", outX, y + 1, outZ, 1.6f, .85f);
                    if (beat == 1 && t > 3) {
                        on(b, 3.6);
                        beat(2);
                    }
                    if (beat == 2) further(b, 2.6);
                }
            },
            new Note("sheep in a line", Note.COMES, FIELDS, 20, 48, "sheep") {
                {
                    tail = 8.5;
                }

                private int many;

                @Override
                void set() {
                    many = 3 + (int) rand(0, 4);
                    for (int i = 0; i < many; i++) come("sheep", 0, i * 1.7);
                }

                @Override
                void play(float dt, EntityPlayerSP p) {
                    for (int i = 0; i < cast.size(); i++) {
                        Body b = cast.get(i);
                        if (i > 0) {
                            // Each after the one before; the last has just noticed how far off they are.
                            Body o = cast.get(i - 1);
                            double d = b.far(o);
                            if (d > 1.7) b.go(o.x, o.z, i == many - 1 && d > 2.6 ? 3.2 : 1.35);
                            else b.stop();
                        } else if (beat == 0) {
                            b.go(x, z, 1.2);
                            if (b.far(x, z) < 1) beat(1);
                        } else if (beat == 1) {
                            on(b, 1.2);
                            if (b.far(outX, outZ) < 1) beat(2);
                        } else further(b, 1.2);
                    }
                    if (when(6, dt) && !cast.isEmpty()) cast.get(cast.size() - 1).noise("life.bleat", 1.2, 1.15);
                }
            },
            new Note("sheep on the road", Note.WAITS, FIELDS, 14, 40, "sheep") {
                private Body b;

                {
                    road = true;
                }

                @Override
                void set() {
                    b = put("sheep", 0, 0, 80).mood(Motion.SLEEP);
                }

                @Override
                void play(float dt, EntityPlayerSP p) {
                    if (beat == 0 && b.far(p) < 3) {
                        b.mood(Motion.STAND).act("bleat");
                        b.noise("life.bleat", 1, .8);
                        b.watches = true;
                        beat(1);
                    }
                    if (beat == 1 && t > 1.6f) {
                        // Two steps. That will have to do.
                        b.go(b.x + (b.x - p.posX) * 1.4, b.z + (b.z - p.posZ) * 1.4, 1.1);
                        beat(2);
                    }
                    if (beat == 2 && t > 4) b.mood(Motion.SLEEP).watches = false;
                }
            },
            new Note("cat", Note.WAITS, TOWNS + " vale", 7, 24, "cat") {
                private Body b;

                @Override
                void set() {
                    b = put("cat", 0, 0, 20).mood(Motion.SIT);
                    b.girth = 0;
                }

                @Override
                void play(float dt, EntityPlayerSP p) {
                    if (beat == 0 && inView > 1 && t > 6) {
                        b.act("wash");
                        t = 0;
                    }
                    if (beat == 0 && b.far(p) < 4) {
                        b.watches = true;
                        b.mood(Motion.STAND);
                        beat(1);
                    }
                    if (beat == 1 && t > .8f) {
                        // Not because of us. It was going anyway.
                        b.watches = false;
                        further(b, b.far(p) < 2 ? 5.5 : 1.3);
                    }
                }
            },
            new Note("hen crossing the road", Note.COMES, "underwick vale highwick", 8, 24, "chicken") {
                private Body b;

                {
                    road = true;
                }

                @Override
                void set() {
                    b = come("chicken", 0, 0).go(x, z, 1.5);
                }

                @Override
                void play(float dt, EntityPlayerSP p) {
                    if (beat == 0 && b.there()) {
                        b.act("flap");
                        b.noise("life.cluck", 1, 1.1);
                        beat(1);
                    }
                    if (beat == 1 && when(1, dt)) b.go((x + inX) / 2, (z + inZ) / 2, 2.4);
                    if (beat == 1 && t > 2.4f && b.there()) {
                        b.noise("life.cluck", 1, .9);
                        on(b, 3);
                        beat(2);
                    }
                    if (beat == 2) further(b, 1.2);
                }
            },
            new Note("ducklings", Note.COMES, "mirrormere vale sallows", 9, 28, "duck", "duckling") {
                private Body[] small;
                private boolean fell;

                @Override
                void set() {
                    come("duck", 0, 0).go(x, z, 1.1);
                    small = new Body[4];
                    for (int i = 0; i < 4; i++) small[i] = come("duckling", 0, .7 + i * .55);
                    fell = false;
                }

                @Override
                void play(float dt, EntityPlayerSP p) {
                    if (cast.isEmpty()) return;
                    Body first = cast.get(0);
                    if (first.there() && first.kind.equals("duck")) {
                        if (beat == 0) on(first, 1.1);
                        else further(first, 1.1);
                        beat(1);
                    }
                    Body o = first;
                    for (int i = 0; i < 4; i++) {
                        double d = small[i].far(o);
                        if (i == 3 && !fell && beat == 1 && t > 1.2f) {
                            fell = true;
                            small[3].stop().act("trip");
                            small[3].noise("life.ducklings", .8, 1.2);
                        } else if (small[i].busy()) small[i].stop();
                        else if (d > .6) small[i].go(o.x, o.z, d > 1.4 ? 2.6 : 1.2);
                        else small[i].stop();
                        o = small[i];
                    }
                    if (when(1, dt)) first.act("quack");
                }
            },
            new Note("frog", Note.WAITS, "mirrormere sallows rustwood", 7, 18, "frog") {
                private Body b;
                private float sits;
                private int hops;

                @Override
                void set() {
                    b = put("frog", 0, 0, 90);
                    b.girth = 0;
                    hops = 0;
                }

                @Override
                void play(float dt, EntityPlayerSP p) {
                    if (beat == 0 && when(1.5, dt)) {
                        b.act("croak");
                        b.noise("life.frog", .8, 1);
                    }
                    if (beat == 0 && t > 6) t = 0;
                    if (beat == 0 && near(b, p) < 4) beat(1);
                    if (beat == 1 && (sits -= dt) < 0 && b.there()) {
                        sits = .5f;
                        double a = Math.atan2(b.z - p.posZ, b.x - p.posX) + off(.5);
                        b.go(b.x + Math.cos(a) * 1.7, b.z + Math.sin(a) * 1.7, 2.4);
                        if (++hops > 6 && near(b, p) > 6) beat(0);
                    }
                }
            },
            new Note("wolf between the trees", Note.WAITS, "rustwood cold", 30, 50, "wolf") {
                private Body b;

                @Override
                void set() {
                    b = put("wolf", 0, 0, 40);
                    b.m.alert = .6f;
                }

                @Override
                void play(float dt, EntityPlayerSP p) {
                    b.watches = beat == 0;
                    if (beat == 0 && (inView > 3.4f || near(b, p) < 24)) beat(1);
                    if (beat == 1) further(b, near(b, p) < 24 ? 7 : 2);
                }
            },
            new Note("squabble", Note.THERE, FIELDS + " sorrow", 16, 36, "crow") {
                private Stuff thing;

                @Override
                void set() {
                    thing = new Stuff("crust", x, y, z, 20);
                    for (int i = 0; i < 3; i++) {
                        double a = i * 2.1;
                        Body b = new Body("crow", x + Math.cos(a) * 44, y + 20 + i * 3, z + Math.sin(a) * 44, 0);
                        b.girth = 0;
                        cast.add(b.fly(x + Math.cos(a) * 1.1, y, z + Math.sin(a) * 1.1, 8));
                    }
                }

                @Override
                void play(float dt, EntityPlayerSP p) {
                    if (cast.size() < 3 || beat == 2) {
                        thing.gone = true;
                        return;
                    }
                    comes(this);
                    boolean down = true;
                    for (Body b : cast) {
                        down &= !b.flies;
                        if (!b.flies) b.toward(x, z);
                    }
                    if (down && beat == 0) beat(1);
                    if (beat == 1) {
                        int n = (int) (t / 1.7f) % 3;
                        if ((int) (t / 1.7f) != (int) ((t - dt) / 1.7f)) {
                            cast.get(n).act("caw");
                            cast.get(n).noise("life.caw", 1.2, 1 + n * .06);
                            cast.get(n).go(x, z, 2);
                            Body o = cast.get((n + 1) % 3);
                            o.go(x + (o.x - x) * 1.7, z + (o.z - z) * 1.7, 2);
                        }
                    }
                    if (far(p) < 10 || beat == 1 && t > 16) {
                        // Whoever was nearest has it now.
                        for (Body b : cast) {
                            double a = Math.atan2(b.z - p.posZ, b.x - p.posX) + off(.6);
                            // Far beyond where anybody can still see it: a crow that has arrived in the air stands in it.
                            b.fly(b.x + Math.cos(a) * 140, b.y + 48, b.z + Math.sin(a) * 140, 8);
                        }
                        cast.get(0).noise("life.caw", 1.4, 1.1);
                        beat(2);
                    }
                }

                @Override
                void show(Stage s, float dt) {
                    thing.show(s);
                }
            },

            // ---- people, on their way home
            new Note("guard with a lantern", Note.COMES, FIELDS + " " + TOWNS, 24, 60, "lantern", "sentry") {
                private Walker w;

                @Override
                void set() {
                    w = new Walker(this, Math.random() < .6 ? "lantern" : "sentry");
                }

                @Override
                void play(float dt, EntityPlayerSP p) {
                    w.play(dt, p, 1.45);
                }

                @Override
                void show(Stage s, float dt) {
                    w.show(s);
                }
            },
            new Note("somebody going home", Note.COMES, FIELDS, 24, 60) {
                private Walker w;
                private double pace;
                private int greets;

                @Override
                void set() {
                    w = new Walker(this, anybody());
                    pace = rand(1.25, 1.95);
                    greets = (greets + 1 + (int) rand(0, 2)) % 3;
                }

                @Override
                void play(float dt, EntityPlayerSP p) {
                    w.play(dt, p, pace);
                    if (inView > 2.5 && !w.waved && w.b.far(p) < 34) {
                        w.waved = true;
                        // One waves, one nods, and one has had a day and has not seen us at all.
                        w.b.watches = greets != 2;
                        w.b.act(greets == 0 ? "wave" : greets == 1 ? "nod" : "sigh");
                    }
                }

                @Override
                void show(Stage s, float dt) {
                    w.show(s);
                }
            },
            new Note("a hat, and its owner", Note.COMES, FIELDS, 14, 34) {
                {
                    tail = 9;
                }

                private Body man;
                private Stuff hat;
                private double hx, hz, hy, hop;
                private float pace;
                private int who;

                @Override
                void set() {
                    // One who has nothing on his head, and can run.
                    man = come(new String[]{"townsman 7", "townswoman 5", "townswoman 7"}[who = (who + 1 + (int) rand(0, 2)) % 3], 0, 9);
                    hat = new Stuff("hat", inX, y, inZ, 0);
                    hx = inX;
                    hz = inZ;
                    hy = floor(hx, hz);
                    hop = pace = 0;
                }

                @Override
                void play(float dt, EntityPlayerSP p) {
                    if (beat == 2) {
                        man.watches = man.far(p) < 20;
                        if (when(1.2, dt)) man.act("shrug");
                        if (t > 3) {
                            man.watches = false;
                            further(man, 1.5);
                        }
                        return;
                    }
                    // It goes when there is wind in it, and waits until he is nearly there.
                    double d = man.far(hx, hz), tx = beat == 0 ? x : outX, tz = beat == 0 ? z : outZ, dx = tx - hx, dz = tz - hz, l = Math.hypot(dx, dz);
                    if (l < .8 && beat == 0) {
                        beat(1);
                        return;
                    }
                    boolean blown = beat == 0 || beat == 1 && t > .4f && d < 2.2 || beat == 1 && pace > 1;
                    pace += ((blown && l > .8 ? 5 : 0) - pace) * Math.min(1, dt * 2.5);
                    if (l > .01) {
                        hx += dx / l * Math.min(l, pace * dt);
                        hz += dz / l * Math.min(l, pace * dt);
                    }
                    hop = pace > .6 ? Math.abs(Math.sin(t * 5.2)) * .55 * Math.min(1, pace / 4) : Math.max(0, hop - dt * 2);
                    hy += (floor(hx, hz) - hy) * Math.min(1, dt * 10);
                    hat.roll += pace * dt * 70;
                    hat.yaw += pace * dt * 40;
                    if (d > 1.1) man.go(hx, hz, 4.6);
                    else if (pace < .7 && (beat == 1 && l < 1.2 || t > 12)) {
                        man.stop().act("work");
                        hat.gone = true;
                        beat(2);
                    }
                }

                @Override
                void show(Stage s, float dt) {
                    hat.x = hx;
                    hat.z = hz;
                    hat.y = hy + hop + .1;
                    hat.show(s);
                }
            },
            new Note("goose and a man", Note.COMES, "vale mirrormere westering underwick", 16, 40, "goose") {
                {
                    tail = 3.2;
                }

                private Body man, goose;

                @Override
                void set() {
                    man = come("townsman 4", 0, 0).go(x, z, 4.4);
                    goose = come("goose", 0, 3.2);
                }

                @Override
                void play(float dt, EntityPlayerSP p) {
                    if (inView > 1 && beat < 3 && man.far(p) < 24) {
                        man.say("I only looked at it.");
                        beat = 3;
                        on(man, 4.4);
                    } else if (beat == 0 && man.there()) {
                        on(man, 4.4);
                        beat = 2;
                    } else if (beat > 0) further(man, 4);
                    // It is not even running. It knows where he lives.
                    if (goose.far(man) > 1.6) goose.go(man.x, man.z, 3.6);
                    if (t % 3 < dt) {
                        goose.act("hiss");
                        goose.noise("life.geese", .9, 1.1);
                    }
                }
            },
            new Note("goblin with too much in his sack", Note.COMES, "rustwood sallows westering downs", 26, 48) {
                private Body b;
                private Stuff sack;
                private float still;

                @Override
                void set() {
                    b = come("goblin cutter", 0, 0).go(x, z, 1.3);
                    sack = new Stuff("sack", b.x, b.y, b.z, 0);
                    still = 0;
                }

                @Override
                void play(float dt, EntityPlayerSP p) {
                    boolean looked = inView > 1.5f && unseen < .1f;
                    if (beat == 0 && b.there()) beat = 1;
                    if (beat == 1) further(b, 1.3);
                    // If he does not move, he cannot be seen. If he is not seen, he can move.
                    if (looked && b.far(p) < 44 && still >= 0 && still < 3.4f && beat < 3) {
                        still += dt;
                        b.stop();
                        b.watches = true;
                    } else if (still >= 3.4f) {
                        still = -1;
                        b.watches = false;
                        on(b, 1);
                        beat = 1;
                    }
                    if (b.far(p) < 18 && beat < 3) {
                        sack.gone = true;
                        b.watches = false;
                        b.noise("goblin.flee", 1, 1);
                        Passing.puff(b.x, b.y, b.z, .8);
                        beat = 3;
                    }
                    if (beat == 3) further(b, 6);
                }

                @Override
                void show(Stage s, float dt) {
                    double r = Math.toRadians(b.yaw);
                    sack.x = b.x + Math.sin(r) * .45;
                    sack.z = b.z - Math.cos(r) * .45;
                    sack.y = b.y + .55 + Math.abs(Math.sin(b.m.walked * 3)) * .06;
                    sack.yaw = b.yaw;
                    sack.pitch = 14;
                    sack.show(s);
                }
            },

            new Note("one goblin on another", Note.COMES, "rustwood sallows westering downs", 24, 46, "pickaback") {
                private Body b;

                @Override
                void set() {
                    b = come("pickaback", 0, 0).go(x, z, 1.3);
                    high = 2;
                }

                @Override
                void play(float dt, EntityPlayerSP p) {
                    // The upper one knows the way. The lower one has the legs.
                    if (beat == 0 && b.there()) {
                        b.act("argue");
                        b.noise("goblin.idle", 1.2, 1);
                        beat(1);
                    }
                    if (beat == 1 && t > 4 && !b.busy()) {
                        on(b, 1.3);
                        beat(2);
                    }
                    if (beat == 2) further(b, b.far(p) < 14 ? 5 : 1.3);
                }
            },

            // ---- in the air
            new Note("geese across the sun", Note.AIR, "", 0, 90) {
                private double bx, by, bz, ax, az, lag;
                private Body[] all;
                private int to = side(), shape;

                @Override
                boolean may() {
                    return Math.abs(MathHelper.wrapAngleTo180_float(heading - SUN)) < 70;
                }

                @Override
                void set() {
                    // From one side of it to the other, next time the other way, and in no hurry. As high as it stands, so that they cross it.
                    double r = Math.toRadians(SUN), far = rand(42, 50);
                    to = -to;
                    shape = (shape + 1) % 3;
                    ax = -Math.cos(r) * to;
                    az = -Math.sin(r) * to;
                    bx = x - Math.sin(r) * far - ax * 42;
                    bz = z + Math.cos(r) * far - az * 42;
                    by = y + 1.6 + far * .345 + rand(-.5, 2);
                    lag = 7;
                    all = new Body[5 + (int) rand(0, 5)];
                    for (int i = 0; i < all.length; i++) {
                        Body b = new Body(Roles.has("goose") ? "goose" : "crow", bx, by, bz, 0);
                        b.actor.scale = 1.5f;
                        cast.add(all[i] = b);
                    }
                }

                @Override
                void play(float dt, EntityPlayerSP p) {
                    // A wedge; or one long line; or a wedge, and one who has overslept and would like them to wait.
                    lag = Math.max(0, lag - dt * .7);
                    for (int i = 0; i < all.length; i++) {
                        Body b = all[i];
                        boolean late = shape == 2 && i == all.length - 1;
                        int row = shape == 1 ? i : (i + 1) / 2, side = shape == 1 || i % 2 == 0 ? 1 : -1;
                        double go = t * 6.6 - row * (shape == 1 ? 1.5 : 1.8) - (late ? lag : 0), out = side * row * (shape == 1 ? .8 : 1.5) + Math.sin(t * .7 + i) * .3;
                        double nx = bx + ax * go - az * out, nz = bz + az * go + ax * out, ny = by + Math.sin(t * .5 + i * .8) * .5 - (late ? lag * .2 : 0);
                        if (age <= dt * 1.5) {
                            b.x = nx;
                            b.y = ny;
                            b.z = nz;
                        }
                        drive(b, nx, ny, nz, dt);
                        haze(b, p, age);
                        if (late && when(4, dt)) b.act("honk");
                    }
                    if (when(5, dt)) Noises.at("life.geese", p.posX + (bx - p.posX) * .3, p.posY + 10, p.posZ + (bz - p.posZ) * .3, 1.4f, shape == 2 ? 1.12f : 1);
                    if (t > 45) cast.clear();
                }
            },
            new Note("swallows", Note.AIR, FIELDS + " " + TOWNS + " sallows", 0, 60, "swallow") {
                private Body[] all;
                private double r;
                private int to = side();

                @Override
                void set() {
                    // The way we were going when they came: where we look afterwards is nothing to them.
                    r = Math.toRadians(heading + off(14));
                    to = -to;
                    all = new Body[3 + (int) rand(0, 4)];
                    for (int i = 0; i < all.length; i++) cast.add(all[i] = new Body("swallow", x, y + 40, z, 0));
                }

                @Override
                void play(float dt, EntityPlayerSP p) {
                    // Out from behind us, low over the way, once round, and away.
                    double fx = -Math.sin(r), fz = Math.cos(r), round = 2 * Math.PI / .07;
                    for (int i = 0; i < all.length; i++) {
                        Body b = all[i];
                        double u = t * 9.5 - i * 2.2 - 14, k = Math.max(0, Math.min(round, u - 46)), side = Math.sin(u * .09 + i * 1.3) * (4 + i), ahead = Math.min(u, 46) + Math.sin(k * .07) * 15 + Math.max(0, u - 46 - round), bend = (1 - Math.cos(k * .07)) * 15 * (i % 2 == 0 ? to : -to), up = 1.7 + Math.sin(u * .16 + i) * .9 + Math.max(0, u - 90) * .22;
                        double nx = x + fx * ahead - fz * (side + bend), nz = z + fz * ahead + fx * (side + bend), g = Haunts.ground(Hoard.land(), (int) nx, (int) nz);
                        if (age <= dt * 1.5) {
                            b.x = nx;
                            b.y = Math.max(y, g) + up;
                            b.z = nz;
                        }
                        double want = Math.max(g, y - 8) + up, ny = b.y + Math.max(-7 * dt, Math.min(9 * dt, want - b.y));
                        drive(b, nx, ny, nz, dt);
                        haze(b, p, age);
                        // Because it can.
                        if (i == all.length - 1 && when(9, dt)) b.act("roll");
                    }
                    if (when(1.2, dt)) Noises.at("life.swallow", p.posX, p.posY + 2, p.posZ, .7f, 1);
                    if (t > 70) cast.clear();
                }
            },
            new Note("bats", Note.AIR, "highwick sorrow sallows rustwood", 0, 40, "bat") {
                private Body[] all;
                private double r;

                @Override
                void set() {
                    r = Math.toRadians(heading + side() * rand(16, 34));
                    all = new Body[4 + (int) rand(0, 5)];
                    for (int i = 0; i < all.length; i++) cast.add(all[i] = new Body("bat", x, y + 30, z, 0));
                }

                @Override
                void play(float dt, EntityPlayerSP p) {
                    double fx = -Math.sin(r), fz = Math.cos(r);
                    for (int i = 0; i < all.length; i++) {
                        Body b = all[i];
                        double u = t * 6 - i * 1.7 - 16, side = Math.sin(u * .35 + i * 2) * 3, nx = x + fx * u - fz * side, nz = z + fz * u + fx * side, ny = y + 6 + i % 3 + Math.sin(u * .5 + i) * 1.4 + Math.max(0, u - 20) * .12;
                        if (age <= dt * 1.5) {
                            b.x = nx;
                            b.y = ny;
                            b.z = nz;
                        }
                        drive(b, nx, ny, nz, dt);
                        haze(b, p, age);
                    }
                    if (when(2, dt)) Noises.at("life.bat", p.posX, p.posY + 6, p.posZ, .5f, 1);
                    if (t > 70) cast.clear();
                }
            },
            new Note("owl on its round", Note.COMES, "rustwood sallows sorrow mirrormere vale", 14, 34, "owl") {
                private Body b;

                @Override
                void set() {
                    b = come("owl", 0, 0);
                    b.y += 4.5;
                }

                @Override
                void play(float dt, EntityPlayerSP p) {
                    // Without a sound. It looks down at us as it goes over.
                    if (cast.isEmpty()) return;
                    b.watches = true;
                    double tx = beat == 0 ? x : outX, tz = beat == 0 ? z : outZ, d = Math.hypot(tx - b.x, tz - b.z), r = Math.toRadians(b.yaw);
                    if (beat == 0 && d < 2) beat(1);
                    if (beat == 1 && d < 2) {
                        outX -= Math.sin(r) * 16;
                        outZ += Math.cos(r) * 16;
                    }
                    double turn = MathHelper.wrapAngleTo180_double(Math.toDegrees(Math.atan2(-(tx - b.x), tz - b.z)) - b.yaw);
                    r += Math.toRadians(Math.max(-60 * dt, Math.min(60 * dt, turn)));
                    double nx = b.x - Math.sin(r) * 4.6 * dt, nz = b.z + Math.cos(r) * 4.6 * dt, want = Math.max(floor(nx, nz), y) + 3.4 + (beat == 1 ? Math.min(6, t * .5) : 0);
                    drive(b, nx, b.y + (want - b.y) * Math.min(1, dt), nz, dt);
                    // Nobody sees where it ends, either.
                    if (beat == 1) b.actor.gone = (float) Math.max(b.actor.gone, Math.min(1, (b.far(p) - 56) / 14));
                    if (b.actor.gone >= 1 || t > 120) cast.clear();
                }
            },
            new Note("crows go up", Note.THERE, FIELDS + " rustwood sorrow sallows cold", 20, 60, "crow") {
                private double top;
                private int to;
                private Body[] all;

                @Override
                boolean fits() {
                    top = Sight.crown(x, y, z);
                    return !Double.isNaN(top) && top - y > 5;
                }

                @Override
                void set() {
                    to = side();
                    all = new Body[4 + (int) rand(0, 5)];
                    for (int i = 0; i < all.length; i++) {
                        Body b = new Body("crow", x + off(1.6), top - 1.4, z + off(1.6), 0);
                        b.girth = 0;
                        b.held = true;
                        cast.add(all[i] = b);
                    }
                }

                @Override
                void play(float dt, EntityPlayerSP p) {
                    // One tree has had enough of them. The next one has not been asked yet.
                    // And they wait until somebody is looking.
                    if (beat == 0) {
                        if (inView > .5f || t > 9) beat(1);
                        return;
                    }
                    for (int i = 0; i < all.length; i++) {
                        Body b = all[i];
                        // The last of them was asleep.
                        if (when(.2 + i * .22 + (i == all.length - 1 ? 1.9 : 0), dt)) {
                            double r = Math.toRadians(yaw + (to > 0 ? -28 : -152) + off(14));
                            b.fly(x + Math.cos(r) * 140, top + 30 + i * 2, z + Math.sin(r) * 140, 7.5);
                            if (i % 2 == 0) b.noise("life.caw", 2, .9 + i * .04);
                        }
                    }
                    if (t > 24) cast.clear();
                }

                @Override
                double[] eye() {
                    return beat == 0 ? new double[]{x, top + .6, z} : null;
                }
            },
            new Note("crow with something bright", Note.THERE, FIELDS + " rustwood " + TOWNS, 11, 26, "crow") {
                private Body b;

                {
                    road = true;
                }

                @Override
                void set() {
                    double r = Math.toRadians(yaw + 80);
                    b = new Body("crow", x + Math.cos(r) * 40, y + 17, z + Math.sin(r) * 40, 0);
                    b.girth = 0;
                    cast.add(b.fly(x, y, z, 8));
                }

                @Override
                void play(float dt, EntityPlayerSP p) {
                    comes(this);
                    if (beat < 3 && (int) (t * 2) != (int) ((t - dt) * 2) && Math.random() < .5) Passing.mote("star", x, y + .08, z, 0, 0, 0, .16, 0, 0xFFE6A0, .9, 1.4, 0, 0, .35);
                    if (beat == 0 && !b.flies) {
                        b.go(x + off(1), z + off(1), 1);
                        beat(1);
                    }
                    if (beat == 1 && t > 2.4f) {
                        b.watches = true;
                        b.go(x, z, 1);
                        beat(2);
                    }
                    if (beat == 2 && (t > 3 || b.far(p) < 6)) {
                        double r = Math.toRadians(yaw - 60);
                        b.fly(x + Math.cos(r) * 140, y + 50, z + Math.sin(r) * 140, 8);
                        b.noise("life.caw", 1.2, 1.1);
                        beat(3);
                    }
                }
            },
            new Note("heron over", Note.AIR, "mirrormere sallows vale downs", 0, 60, "heron") {
                private Body b, crow;
                private double r, q, off;
                private int to = side(), times = (int) rand(0, 2);

                @Override
                void set() {
                    to = -to;
                    q = Math.toRadians(heading);
                    r = Math.toRadians(heading + to * rand(66, 84));
                    off = rand(20, 30);
                    cast.add(b = new Body("heron", x, y + 40, z, 0));
                    // Every other time somebody has an opinion about it.
                    crow = ++times % 2 == 0 && Roles.has("crow") ? new Body("crow", x, y + 40, z, 0) : null;
                    if (crow != null) cast.add(crow);
                }

                @Override
                void play(float dt, EntityPlayerSP p) {
                    // A crow comes down on it from behind, is never quite near enough, and goes up to try again. It sinks a little each time.
                    double fx = -Math.sin(r), fz = Math.cos(r), u = t * 4 - 54, dive = crow == null ? 0 : Math.pow(Math.max(0, Math.sin(t * 1.15)), 3);
                    double nx = x - Math.sin(q) * off + fx * u, nz = z + Math.cos(q) * off + fz * u, ny = y + 11 + Math.sin(t * .4) - dive * .8;
                    boolean first = age <= dt * 1.5;
                    if (first) {
                        b.x = nx;
                        b.y = ny;
                        b.z = nz;
                    }
                    drive(b, nx, ny, nz, dt);
                    haze(b, p, age);
                    if (when(13, dt)) b.noise("life.heron", 1.4, 1);
                    if (crow != null) {
                        double back = 3.4 - dive * 2.5, aside = Math.sin(t * .8) * 1.5 * (1 - dive), cx = nx - fx * back - fz * aside, cz = nz - fz * back + fx * aside, cy = ny + 3.1 - dive * 2.3;
                        if (first) {
                            crow.x = cx;
                            crow.y = cy;
                            crow.z = cz;
                        }
                        drive(crow, cx, cy, cz, dt);
                        haze(crow, p, age);
                        if (when(10, dt) || when(15.5, dt) || when(21, dt)) crow.noise("life.caw", 1.3, 1.1);
                    }
                    if (t > 42) cast.clear();
                }
            },

            // ---- on the water
            new Note("ducks come down", Note.WATER, "mirrormere sallows vale", 10, 44, "duck") {
                @Override
                void set() {
                    double r = Math.toRadians(yaw + 70);
                    for (int i = 0; i < 3; i++) {
                        Body b = new Body("duck", x + Math.cos(r) * (44 + i * 2), y + 14 + i, z + Math.sin(r) * (44 + i * 2), 0);
                        b.girth = 0;
                        b.held = true;
                        cast.add(b);
                    }
                }

                @Override
                void play(float dt, EntityPlayerSP p) {
                    for (int i = 0; i < cast.size(); i++) {
                        Body b = cast.get(i);
                        double r = Math.toRadians(yaw + 70), len = 44 + i * 2, k = Math.min(1, (t - i * .5) * 7.5 / len);
                        double tx = x + Math.cos(r + 1.6) * (i - 1) * 1.6, tz = z + Math.sin(r + 1.6) * (i - 1) * 1.6;
                        // The next one is still on its way, and not hanging up there.
                        b.hidden = k <= 0;
                        if (b.hidden) continue;
                        if (k < 1) b.actor.gone = (float) Math.max(0, 1 - k * 7);
                        if (k < 1) {
                            drive(b, tx + Math.cos(r) * len * (1 - k), y + 14 * Math.pow(1 - k, 1.4), tz + Math.sin(r) * len * (1 - k), dt);
                            continue;
                        }
                        if (!b.m.swimming) {
                            b.m.swimming = true;
                            b.noise("life.splash", 1, 1.2);
                            for (int j = 0; j < 8; j++) Passing.chip(b.x + off(.2), y, b.z + off(.2), off(1.6), rand(1, 2.4), off(1.6), .05, 0xD8E8EC, .6);
                            Passing.ring(b.x, y + .03, b.z, .3, 2, 1.1);
                        }
                        double go = Math.min(.5, 5 / (1 + (t - i * .5) * (t - i * .5) * .1)) * dt, a = Math.toRadians(b.yaw + Math.sin(t * .3 + i) * 20 * dt);
                        double nx = b.x - Math.sin(a) * go, nz = b.z + Math.cos(a) * go;
                        if (Double.isNaN(Sight.water(nx - Math.sin(a), y, nz + Math.cos(a)))) {
                            nx = b.x;
                            nz = b.z;
                            b.yaw += 60 * dt;
                        }
                        drive(b, nx, y, nz, dt);
                        b.flies = false;
                        b.m.up = 0;
                        if (((int) (t / 6) + i) % 4 == 0 && t % 6 < dt) b.act("dabble");
                    }
                    if (when(9, dt) && !cast.isEmpty()) cast.get(0).act("quack");
                }
            },
            new Note("fish in a row", Note.WATER, "", 8, 30, "fish") {
                private int leaps;

                @Override
                void set() {
                    leaps = 0;
                }

                @Override
                void play(float dt, EntityPlayerSP p) {
                    // Four times out of the water, further and further off, as if something were after it. Perhaps something is.
                    if (leaps < 4 && t > leaps * 1.15f) {
                        double a = Math.toRadians(yaw + 35), px = x + Math.cos(a) * leaps * 2.4, pz = z + Math.sin(a) * leaps * 2.4;
                        if (Double.isNaN(Sight.water(px, y, pz))) {
                            leaps = 4;
                            return;
                        }
                        Body b = new Body("fish", px, y, pz, yaw - 55);
                        b.held = true;
                        b.girth = 0;
                        b.m.grounded = false;
                        b.act("leap");
                        cast.add(b);
                        wet(px, pz);
                        leaps++;
                    }
                    for (int i = 0; i < cast.size(); i++) {
                        Body b = cast.get(i);
                        float k = b.m.act == null ? 1 : b.m.actTime / 1.05f;
                        double r = Math.toRadians(b.yaw);
                        if (k >= 1) {
                            wet(b.x, b.z);
                            cast.remove(i--);
                            continue;
                        }
                        b.x -= Math.sin(r) * 1.5 * dt;
                        b.z += Math.cos(r) * 1.5 * dt;
                        b.y = y + 5.2 * k * (1 - k);
                    }
                }

                private void wet(double px, double pz) {
                    Noises.at("life.splash", px, y, pz, .8f, 1);
                    for (int i = 0; i < 7; i++) Passing.chip(px + off(.2), y, pz + off(.2), off(1.4), rand(1.2, 2.6), off(1.4), .05, 0xD8E8EC, .6);
                    Passing.ring(px, y + .04, pz, .2, 1.8, 1);
                }

                @Override
                double[] eye() {
                    return leaps < 4 || !cast.isEmpty() ? new double[]{x, y + .8, z} : null;
                }
            },
            new Note("fisherman", Note.WAITS, "mirrormere sallows vale", 20, 52, "fisher") {
                private Body b;
                private double wx, wz;

                @Override
                boolean fits() {
                    for (int i = 0; i < 12; i++) {
                        double a = i * .5236;
                        wx = x + Math.cos(a) * 3.4;
                        wz = z + Math.sin(a) * 3.4;
                        if (!Double.isNaN(Sight.water(wx, y, wz)) && !Double.isNaN(Sight.water(x + Math.cos(a) * 6, y, z + Math.sin(a) * 6))) return true;
                    }
                    return false;
                }

                @Override
                void set() {
                    b = put("fisher", 0, 0, 0);
                    b.toward(wx, wz);
                    b.yaw = b.face;
                }

                @Override
                void play(float dt, EntityPlayerSP p) {
                    if (t > 16) {
                        t = 0;
                        b.act("bite");
                        double w = Sight.water(wx, y, wz);
                        if (!Double.isNaN(w)) Passing.ring(wx, w + .02, wz, .1, .8, 1.4);
                    }
                    if (beat == 0 && b.far(p) < 4) {
                        b.watches = true;
                        b.say("Shh. It's nearly thought of biting.");
                        beat(1);
                    }
                    if (beat == 1 && b.far(p) > 8) b.watches = false;
                }
            },

            // ---- nobody at all
            new Note("leaves dance", Note.THERE, FIELDS + " rustwood " + TOWNS, 7, 20) {
                private double cx, cz, spin;
                private int[] of;

                {
                    road = true;
                }

                @Override
                void set() {
                    cx = x;
                    cz = z;
                    spin = side();
                    // What there is to dance with: last year's in the red wood, chaff and seed between the fields, and whatever has been dropped in town.
                    String here = Finder.region(x, z);
                    of = here.equals("rustwood") ? new int[]{0xC8742C, 0xB8482A, 0xA23A26} : here.contains("wick") ? new int[]{0xCDB27A, 0xB59A62, 0xDAD2BC} : new int[]{0xB9A04E, 0x8C9A48, 0xC8742C};
                }

                @Override
                void play(float dt, EntityPlayerSP p) {
                    double much = Math.min(1, Math.min(t / 1.5, (11 - t) / 2)), r = Math.toRadians(yaw + 70);
                    cx += Math.cos(r) * dt * .7 + Math.sin(t * 1.1) * dt * .5;
                    cz += Math.sin(r) * dt * .7 + Math.cos(t * .9) * dt * .5;
                    double g = floor(cx, cz);
                    if (much > 0 && Math.random() < dt * 34 * much) {
                        double a = Math.random() * 6.283, d = rand(.3, 1.1);
                        Passing.mote("leaf", cx + Math.cos(a) * d, g + .1, cz + Math.sin(a) * d, -Math.sin(a) * 3.2 * spin, rand(1.2, 2.6), Math.cos(a) * 3.2 * spin, rand(.16, .25), 0, of[(int) (Math.random() * of.length)], 1, 0, .7, .9, 1.7);
                    }
                    if (when(.5, dt)) Noises.at("cloth", cx, g + 1, cz, .5f, .7f);
                }

                @Override
                double[] eye() {
                    return t < 11 ? new double[]{cx, y + 1, cz} : null;
                }
            },
            new Note("seeds on the light", Note.AIR, FIELDS, 0, 30) {
                private double wx, wz, hx, hz, rise;

                @Override
                boolean may() {
                    // With the light behind us they are nothing but dust.
                    return Math.abs(MathHelper.wrapAngleTo180_float(heading - SUN)) < 75;
                }

                @Override
                void set() {
                    // The wind has its own way, whichever way we turn. Some days it lifts them, some days it lets them down.
                    double r = Math.toRadians(heading), w = r + side() * rand(1.1, 1.9), v = rand(.5, 1.1);
                    hx = -Math.sin(r);
                    hz = Math.cos(r);
                    wx = -Math.sin(w) * v;
                    wz = Math.cos(w) * v;
                    rise = rand(-.12, .3);
                }

                @Override
                void play(float dt, EntityPlayerSP p) {
                    double much = Math.min(1, Math.min(t / 3, (13 - t) / 4));
                    if (much > 0 && Math.random() < dt * 11 * much) {
                        double d = rand(4, 16), a = off(9);
                        Passing.mote("dot", p.posX + hx * d - hz * a - wx * 5, p.posY + rand(.4, 4), p.posZ + hz * d + hx * a - wz * 5, wx + off(.2), rise + rand(-.05, .15), wz + off(.2), rand(.05, .1), 0, 0xFFF0D0, .9, .5, -.01, 0, 7);
                    }
                    x = p.posX + hx * 9;
                    y = p.posY + 2;
                    z = p.posZ + hz * 9;
                }

                @Override
                double[] eye() {
                    return t < 16 ? new double[]{x, y, z} : null;
                }
            },
            new Note("smoke beyond the trees", Note.WAITS, "rustwood vale downs westering sallows cold", 40, 75) {
                @Override
                void set() {
                }

                @Override
                void play(float dt, EntityPlayerSP p) {
                    // Somebody has lit a fire over there. He is as surprised as anybody that it burns.
                    double much = Math.min(1, Math.min(t / 6, (70 - t) / 14));
                    if (t < 70 && Math.random() < dt * 5 * much) Passing.mote("smoke", x + off(.3), y + 1, z + off(.3), .35 + off(.1), rand(1.6, 2.1), .2 + off(.1), .9, .5, 0x8A8490, .5, 0, -.02, .03, 9);
                }

                @Override
                double[] eye() {
                    return t < 80 ? new double[]{x, y + 13, z} : null;
                }
            },
            new Note("a star falls", Note.AIR, "", 0, 90) {
                private double ax, ay, az, bx, by, bz;
                /** One in three is not the only one. */
                private boolean two;

                @Override
                boolean may() {
                    return Math.abs(MathHelper.wrapAngleTo180_float(heading - SUN)) > 80;
                }

                @Override
                void set() {
                    double a = Math.toRadians(heading + rand(-20, 20)), b = a + side() * rand(.18, .4);
                    two = Math.random() < .33;
                    ax = -Math.sin(a) * 90;
                    az = Math.cos(a) * 90;
                    ay = rand(50, 62);
                    bx = -Math.sin(b) * 90;
                    bz = Math.cos(b) * 90;
                    by = ay - rand(14, 26);
                }

                @Override
                void play(float dt, EntityPlayerSP p) {
                    x = p.posX;
                    y = p.posY;
                    z = p.posZ;
                }

                @Override
                void show(Stage s, float dt) {
                    streak(s, (t - 1.5) / 1.1, 0, .5f);
                    // A small one after it, a little higher, as if it had been told to.
                    if (two) streak(s, (t - 2.5) / .8, 7, .3f);
                }

                private void streak(Stage s, double k, double up, float thick) {
                    if (k < 0 || k > 1.35) return;
                    int n = 9;
                    double[] at = new double[n * 3];
                    float[] wide = new float[n], alpha = new float[n];
                    for (int i = 0; i < n; i++) {
                        double u = Math.max(0, Math.min(1, k - .35 + i * .35 / (n - 1)));
                        at[i * 3] = s.x + ax + (bx - ax) * u;
                        at[i * 3 + 1] = s.y + up + ay + (by - ay) * u;
                        at[i * 3 + 2] = s.z + az + (bz - az) * u;
                        wide[i] = thick * i / n;
                        alpha[i] = (float) (i / (double) n * Math.min(1, (1.35 - k) * 3));
                    }
                    s.ribbons.add(new Stage.Ribbon(at, wide, alpha, 1, .95f, .85f, 1.6f));
                }

                @Override
                double[] eye() {
                    return t < 4 ? new double[]{x + ax * .2, y + ay * .2, z + az * .2} : null;
                }
            },
            new Note("something drops", Note.THERE, "rustwood vale mirrormere", 4, 12) {
                private double from, ny, vy, nx, nz;
                private int bounces;
                private Stuff nut;

                @Override
                boolean fits() {
                    from = Sight.bough(x, y, z);
                    return !Double.isNaN(from);
                }

                @Override
                void set() {
                    nut = new Stuff("nut", x, from, z, 0);
                    nx = x;
                    nz = z;
                    ny = from;
                    vy = 0;
                    bounces = 0;
                }

                @Override
                void play(float dt, EntityPlayerSP p) {
                    if (when(.1, dt)) for (int i = 0; i < 4; i++) Passing.mote("leaf", x + off(.4), from, z + off(.4), off(.3), -.3, off(.3), .2, 0, 0xB86A30, 1, 0, .5, .6, 3.5);
                    if (bounces > 3) return;
                    vy -= 18 * dt;
                    ny += vy * dt;
                    if (ny < y && vy < 0) {
                        ny = y;
                        vy = -vy * .42;
                        bounces++;
                        Noises.at("step.wood", nx, y, nz, 1.2f / bounces, 1.7f);
                    }
                    if (bounces > 0) {
                        double r = Math.toRadians(yaw + 40);
                        nx += Math.cos(r) * dt * 1.2;
                        nz += Math.sin(r) * dt * 1.2;
                    }
                    nut.yaw += dt * 300;
                }

                @Override
                void show(Stage s, float dt) {
                    nut.x = nx;
                    nut.y = ny;
                    nut.z = nz;
                    nut.show(s);
                }

                @Override
                double[] eye() {
                    return t < 25 ? new double[]{nx, ny + .2, nz} : null;
                }
            },
            new Note("lights that agree", Note.THERE, "sallows mirrormere rustwood sorrow", 8, 22) {
                private double[] at;

                {
                    green = true;
                }

                @Override
                void set() {
                    at = new double[16 * 3];
                    for (int i = 0; i < 16; i++) {
                        at[i * 3] = x + off(4);
                        at[i * 3 + 2] = z + off(4);
                        at[i * 3 + 1] = floor(at[i * 3], at[i * 3 + 2]) + rand(.4, 1.8);
                    }
                }

                @Override
                void play(float dt, EntityPlayerSP p) {
                }

                @Override
                void show(Stage s, float dt) {
                    // Each to its own time; then, for a little while, all together; then nobody can say how it was done.
                    float all = (float) Math.min(1, Math.min(Math.max(0, t - 5) / 3, Math.max(0, 19 - t) / 3)), in = Math.min(1, Math.min(t / 2, (24 - t) / 3));
                    if (in <= 0) return;
                    for (int i = 0; i < 16; i++) {
                        double own = Math.max(0, Math.sin(t * (1.6 + i % 5 * .2) + i * 1.9)), one = Math.max(0, Math.sin(t * 2.4));
                        float g = (float) Math.pow(own + (one - own) * all, 2) * in;
                        double ox = Math.sin(t * .4 + i) * .4, oy = Math.sin(t * .7 + i * 2) * .2;
                        s.motes.add(new Stage.Mote("glow", at[i * 3] + ox, at[i * 3 + 1] + oy, at[i * 3 + 2], .34f, 0, .85f, 1, .45f, g, 1.4f));
                    }
                }

                @Override
                double[] eye() {
                    return t < 24 ? new double[]{x, y + 1, z} : null;
                }
            },
            new Note("a light, going somewhere", Note.THERE, "sallows cold rustwood downs westering", 45, 80) {
                private Body b;

                @Override
                void set() {
                    // Too far off to be anybody. But it stops, and then it goes on.
                    b = put("townsman 6", 0, 0, 90);
                    b.hidden = true;
                    b.go(outX, outZ, 1.3);
                }

                @Override
                void play(float dt, EntityPlayerSP p) {
                    if (when(7, dt)) b.stop();
                    if (t > 10) further(b, 1.3);
                    if (b.far(p) < 34) b.hidden = false;
                }

                @Override
                void show(Stage s, float dt) {
                    float k = Math.min(1, age / 3) * (1 - b.actor.gone);
                    double[] h = b.at("handL", 0, -2, 0);
                    s.motes.add(new Stage.Mote("glow", h[0], h[1], h[2], .7f, 0, 1, .72f, .35f, .9f * k, 1.6f));
                    s.lamps.add(new Stage.Lamp(h[0], h[1], h[2], k, .66f * k, .3f * k, 6));
                }
            },
            new Note("snow lets go", Note.THERE, "cold", 10, 30) {
                private double from;

                @Override
                boolean fits() {
                    from = Sight.bough(x, y, z);
                    return !Double.isNaN(from);
                }

                @Override
                void set() {
                }

                @Override
                void play(float dt, EntityPlayerSP p) {
                    if (t > .3 && t < 1.2 && Math.random() < dt * 60) Passing.mote("flake", x + off(1.2), from + off(.4), z + off(1.2), off(.3), -1.5, off(.3), rand(.2, .5), 0, 0xEAF2FF, .95, .1, 7, .4, 1.6);
                    if (when(1.3, dt)) {
                        Noises.at("step.snow", x, y, z, 2.4f, .6f);
                        for (int i = 0; i < 16; i++) Passing.mote("smoke", x + off(1), y + .2, z + off(1), off(1.4), rand(.3, 1.1), off(1.4), .6, .8, 0xE6EEFA, .5, .1, .4, 1.4, 1.8);
                    }
                }

                @Override
                double[] eye() {
                    return t < 4 ? new double[]{x, y + 1.5, z} : null;
                }
            },
            new Note("a candle goes upstairs", Note.THERE, TOWNS, 8, 22) {
                private double[] one, other;

                @Override
                boolean may() {
                    // By day nobody carries one about.
                    return !Passing.flag("freed.vesper");
                }

                @Override
                boolean fits() {
                    // Two dark windows that we can see, not in the same frame. She begins at the lower one.
                    one = other = null;
                    EntityPlayerSP p = p();
                    for (int i = 0; i < 900 && other == null; i++) {
                        double a = Math.floor(x + off(9)) + .5, b = Math.floor(y + rand(0, 8)) + .5, c = Math.floor(z + off(9)) + .5;
                        if (!Sight.dark(a, b, c)) continue;
                        double dx = p.posX - a, dy = p.posY + 1.6 - b, dz = p.posZ - c, l = Math.sqrt(dx * dx + dy * dy + dz * dz);
                        if (l < 6 || l > 26 || !Sight.clear(p.posX, p.posY + 1.6, p.posZ, a + dx / l * 1.2, b + dy / l * 1.2, c + dz / l * 1.2)) continue;
                        double[] w = {a, b, c};
                        if (one == null) one = w;
                        else if (Math.hypot(Math.hypot(one[0] - a, one[2] - c), one[1] - b) > 4.5) other = w;
                    }
                    if (other != null && other[1] < one[1]) {
                        double[] w = one;
                        one = other;
                        other = w;
                    }
                    return other != null;
                }

                @Override
                void set() {
                }

                @Override
                void play(float dt, EntityPlayerSP p) {
                    // She has found what she came for, and waits until somebody might wonder who is at home.
                    if (beat == 0 && t > 4 && (inView > 2.5f || t > 20)) beat(1);
                    if (beat == 1 && t > 3.6f) beat(2);
                    if (beat == 2 && t > 11) beat(3);
                }

                @Override
                void show(Stage s, float dt) {
                    float much = beat == 0 ? Math.min(1, t / 1.2f) : beat == 2 ? Math.min(1, t / .8f) : Math.max(0, 1 - t / .45f);
                    double[] w = beat < 2 ? one : other;
                    if (much > 0) s.mood.window(w[0], w[1], w[2], much);
                }

                @Override
                double[] eye() {
                    return beat == 3 && t > 1 ? null : beat < 2 ? one : other;
                }
            },
    };

    /** Somebody on the way home, who gets there: in at the nearest door, and it shuts. */
    static final class Walker {
        final Body b;
        private final Note note;
        private Places.Place door;
        boolean waved;
        private float stopped = 5, home;
        private double[] pane;

        Walker(Note n, String who) {
            b = n.come(who, 0, 0);
            note = n;
            double best = 95;
            for (Places.Place p : Hoard.places().like("door ")) {
                double d = b.far(p.x, p.z);
                // Not back the way he came, and nobody lives in a barrow.
                if (p.name.contains("barrow") || p.name.contains("forge") || p.name.contains("gate") || d > best || Math.hypot(p.x - n.outX, p.z - n.outZ) > d + 6) continue;
                best = d;
                door = p;
            }
        }

        void play(float dt, EntityPlayerSP p, double pace) {
            if (b.hidden) return;
            if (Hand.I.sinceFight < 1 && b.far(p) < 34) {
                // No manners now.
                pace = 4.6;
                stopped = 0;
            }
            // Good manners: he gives us room, and a look.
            if (b.far(p) < 5 && stopped > 0) {
                stopped -= dt;
                b.stop();
                b.watches = true;
                if (!waved) b.act("nod");
                waved = true;
                return;
            }
            if (b.far(p) > 9) stopped = 5;
            if (!b.busy()) b.watches = false;
            if (door != null) {
                b.go(door.x, door.z, pace);
                if (b.far(door.x, door.z) > 1.4) return;
                b.hidden = true;
                b.noise("door", 1, .95);
            } else if (b.there()) {
                if (note.beat == 0) note.on(b, pace);
                else note.further(b, pace);
                note.beat(1);
            }
        }

        /** The dark window nearest to his door: middle of the pane, or null. */
        private double[] window() {
            double[] best = null;
            double near = 7;
            for (int x = -6; x <= 6; x++) for (int y = 0; y < 5; y++) for (int z = -6; z <= 6; z++) {
                double d = Math.sqrt(x * x + y * y + z * z);
                if (d >= near || !Sight.dark(door.x + x, door.y + y, door.z + z)) continue;
                near = d;
                best = new double[]{Math.floor(door.x + x) + .5, Math.floor(door.y + y) + .5, Math.floor(door.z + z) + .5};
            }
            return best;
        }

        /** His light, if he has one; and once he is in, the one in his window. */
        void show(Stage s) {
            if (b.hidden && door != null) {
                if (home == 0) pane = window();
                home += Passing.dt();
                if (pane != null && home > 2) s.mood.window(pane[0], pane[1], pane[2], Math.min(1, (home - 2) / .6f));
                return;
            }
            if (b.hidden || !b.pose.model.marks.containsKey("light")) return;
            float[] h = b.pose.mark("light");
            double r = Math.toRadians(180 - b.yaw), c = Math.cos(r), n = Math.sin(r);
            float f = (1 - b.actor.gone) * (.94f + .06f * (float) Math.sin(b.m.time * 9));
            s.lamps.add(new Stage.Lamp(b.x + h[0] * c + h[2] * n, b.y + h[1], b.z - h[0] * n + h[2] * c, 1.25f * f, .8f * f, .38f * f, 8));
        }
    }
}
