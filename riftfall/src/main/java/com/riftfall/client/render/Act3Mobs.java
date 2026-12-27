package com.riftfall.client.render;

import com.riftfall.client.render.MobMesh.Part;
import com.riftfall.entity.EntityRiftMob;
import com.riftfall.entity.MobKind;

/** How the last six move: what lived in the pipes, on the wards and in the great halls behind them. */
final class Act3Mobs {
    private Act3Mobs() {}

    /** Runs, stops, and is a manhole cover. Then the cover says something. */
    static final class Cover extends MobModel {
        private final Part lid = part("lid"), body = part("body");
        private final Part[] stalk = pair("stalk"), claw = pair("claw"), nip = pair("nip");
        private final Leg[] leg = new Leg[6];

        Cover() {
            super(MobKind.VOIDLING);
            give = 1.4f;
            for (int i = 0; i < 6; i++) leg[i] = new Leg(mesh, i % 3 + (i < 3 ? "R" : "L"), 1, true, true);
        }

        /** 0 up on its toes, 1 flat to the floor with everything tucked under. */
        private void squat(float k) {
            body.y += 3 * k;
            lid.y += 6.2f * k;
        }

        @Override
        void pose(EntityRiftMob e, Anim a, float yaw, float pitch) {
            float w = a.windup, r = a.rush, b = a.blow() * (1 - r), g = a.go * (1 - r), s = a.dist * 9, t = a.time;
            // Three clanks to the windup, in time with what the server plays.
            float beat = a.winding ? (a.windAge + 2) % 4 : 0, clank = a.winding ? (beat < 1 ? beat : 1 - (beat - 1) / 3) : 0;
            float still = (1 - g) * (1 - w) * (1 - r) * (a.arrive < 1 ? 0 : 1), hide = ease(seg(still, .5f, 1)) * (.86f - .1f * sin(t * .09f));
            float peek = Math.max(0, sin(t * .06f)) * hide;
            squat(hide * (1 - .35f * peek));
            body.move(0, -.5f * Math.abs(sin(s)) * g - 2.6f * r + 1.2f * w, 2 * w - 3 * b).turn(.06f * g - .16f * w + .3f * r, 0, .05f * sin(s) * g - a.turn * .25f);
            // The lid is not fixed to anything. It rides along, late.
            lid.move(0, -.8f * Math.abs(sin(s - .8f)) * g - 5.5f * clank - 1.5f * r, 1.6f * w + 2 * r).turn(.10f * sin(s - .5f) * g - .20f * peek - .55f * clank - .85f * r - a.jolt * .35f + .2f * b, a.dist * .35f, .09f * sin(s * .5f) * g - a.turn * .3f);
            for (int i = 0; i < 2; i++) {
                float d = i == 0 ? -1 : 1;
                stalk[i].turn(.5f * hide * (1 - peek) - .3f * w + pitch * .4f + .16f * sin(t * .19f + i * 2), yaw * .5f, 0).size(1, 1 - .8f * blink(t, 50, i), 1);
                claw[i].turn(-.7f * w + .7f * b - .5f * r + .06f * sin(t * .13f + i), d * (.35f * w + .5f * r - .45f * b + .5f * hide), 0);
                nip[i].turn(.25f * Math.max(0, sin(t * .35f + i * 3)) * (1 - hide) - .4f * w, 0, 0);
            }
            for (int i = 0; i < 6; i++) {
                Leg l = leg[i].stand().walk(a.dist, .62f, i % 2 * .5f, 2.4f, g);
                if (r > .02f) l.free(r, 1.5f, -.5f, 0);
                l.set(body);
                if (hide > .4f) l.up.size(1 - .3f * hide);
            }
        }

        @Override
        void arrive(EntityRiftMob e, Anim a, float t) {
            // There is a cover here. It turns, it lifts, and it has legs.
            float up = ease(seg(t, .62f, .9f)), turn = ease(seg(t, .1f, .6f));
            boolean out = t > .58f;
            body.show = out;
            lid.move(0, 6.2f * (1 - up) - 2.4f * sin(seg(t, .5f, .66f) * PI), 0).turn(0, 7 * turn - a.dist * .35f, .10f * sin(t * 60) * (1 - turn) * seg(t, 0, .1f)).size(Math.max(.05f, seg(t, 0, .06f)), 1, Math.max(.05f, seg(t, 0, .06f)));
            body.move(0, 3 * (1 - up), 0);
        }

        @Override
        void die(EntityRiftMob e, Anim a, float t) {
            // Flipped up on its edge, and it takes its time settling.
            float fly = seg(t, 0, .24f), ring = seg(t, .24f, .78f), lean = (1 - ring) * (1 - ring) * .75f, round = 46 * ring * (1 + ring);
            body.show = t < .8f;
            body.move(0, 3 * in(fly), 0).turn(0, 0, PI * .96f * ease(fly)).size(1 - .3f * seg(t, .24f, .7f));
            for (int i = 0; i < 6; i++) leg[i].free(1, -.5f - 1.2f * fly + .15f * sin(t * 50 + i) * (1 - ring), -.9f * fly, 0).set(body);
            lid.move(9 * fly, 6.2f * in(fly) - 18 * sin(fly * PI) - 6 * sin(lean), -3 * fly).turn(5 * fly * (1 - ring) + lean * cos(round), 0, lean * sin(round) + 3 * fly * (1 - fly));
        }
    }

    /** Comes along under the floor with its neck out. When it wants you it goes down, and comes up. */
    static final class Hose extends MobModel {
        private final Part base = part("base"), hole = part("hole"), head = part("head"), iris = part("iris"), ring = part("ring");
        private final Part[] seg = new Part[10], clod = new Part[7], flap = new Part[4];

        Hose() {
            super(MobKind.STALKER);
            give = 1.5f;
            for (int i = 0; i < 10; i++) seg[i] = part("seg" + i);
            for (int i = 0; i < 7; i++) clod[i] = part("clod" + i);
            for (int i = 0; i < 4; i++) flap[i] = part("flap" + i);
        }

        @Override
        void pose(EntityRiftMob e, Anim a, float yaw, float pitch) {
            boolean dive = a.move == 2;
            float w = a.windup, b = dive ? 0 : a.blow(), g = a.go, t = a.time, s = a.dist * 3.2f, rear = dive ? 0 : w;
            // Down in the first dozen ticks of the windup, gone while it is aloft, back up when it lands.
            float under = 0, burst = 0;
            if (a.aloftAge >= 0) under = 1;
            else if (dive && a.winding) under = in(seg(a.windAge, 3, 12));
            else if (dive && a.down > 0 && a.downAge < 30) {
                burst = 1 - seg(a.downAge, 0, 16);
                under = 1 - spring(seg(a.downAge, -1, 4));
            }
            float taut = burst * .8f + (dive ? seg(a.windAge, 0, 3) * (a.winding ? 1 : 0) * .6f : 0);
            seg[0].move(0, 62 * under, 0).turn(0, a.jolt * .2f + (dive && a.winding ? a.windAge * .5f * under : 0), 0);
            for (int i = 0; i < 10; i++) {
                float k = i / 9f;
                // A bend runs up it as it goes along, like something being swallowed the wrong way.
                float wave = sin(s - i * .75f) * .14f * g + sin(t * .06f - i * .5f) * .05f, wide = sin(t * .041f - i * .4f) * .06f + cos(s * .5f - i * .6f) * .09f * g;
                float back = (i < 5 ? -.17f : .13f) * rear, lunge = (i < 5 ? .26f : -.13f) * b;
                seg[i].turn(wave * (.4f + k) + back + lunge + .05f * g - a.jolt * .10f - seg[i].builtX() * .8f * taut, i > 2 ? yaw * .09f : 0, wide * (.4f + k) - a.turn * .05f);
                float lump = Math.max(0, sin(t * .12f - i * .7f) - .7f) * .6f;
                seg[i].size(1, 1 + .06f * b, 1);
                if (i == 9) seg[i].size(1 + lump * .1f);
            }
            head.turn(pitch * .6f - .25f * rear + .35f * b - .4f * taut, yaw * .25f, .5f * sin(t * .05f) * (1 - w));
            ring.turn(0, t * .05f + (a.winding ? a.windAge * .25f : 0), 0);
            float open = .12f + .10f * sin(t * .09f) + .75f * rear + .4f * b + .9f * burst - .35f * (dive ? w : 0);
            for (Part f : flap) f.turn(-open, 0, 0);
            iris.size((1 + .5f * w + .15f * sin(t * .2f)) * (1 - .8f * blink(t, 65, 0)));
            for (int i = 0; i < 7; i++) {
                float boil = Math.max(0, sin(t * .5f + i * 2.4f)) * (g + (dive ? w : 0)) + 1.4f * burst * Math.max(0, sin(i * 1.7f + a.downAge * .4f));
                clod[i].move(0, -1.6f * boil, 0).turn(.4f * boil, 0, .3f * boil * (i % 2 == 0 ? 1 : -1));
            }
            boolean gone = a.aloftAge > 4 && a.aloftAge < 1000;
            seg[0].show = !gone;
            base.size(gone ? .85f : 1);
            hole.show = under < .5f || a.aloftAge >= 0;
        }

        @Override
        void arrive(EntityRiftMob e, Anim a, float t) {
            // The floor lifts, twice, and the third time it is through.
            float push = Math.max(sin(seg(t, .02f, .2f) * PI), sin(seg(t, .24f, .42f) * PI)), up = spring(seg(t, .5f, .72f));
            for (int i = 0; i < 7; i++) clod[i].move(0, -1.8f * push, 0).turn(.5f * push - 1.1f * (1 - seg(t, .46f, .54f)), 0, 0);
            hole.show = t > .5f;
            seg[0].move(0, 64 * (1 - up), 0).show = t > .48f;
            float taut = 1 - seg(t, .7f, 1);
            for (Part p : seg) p.turn(-p.builtX() * .9f * taut, 0, 0);
            for (Part f : flap) f.turn(-1.1f * sin(seg(t, .66f, 1) * PI), 0, 0);
        }

        @Override
        void die(EntityRiftMob e, Anim a, float t) {
            // The pressure goes. It thrashes, and then it is only hose.
            float mad = 1 - seg(t, .1f, .44f), k = ease(seg(t, .16f, .56f)), rock = sin(seg(t, .56f, .68f) * PI) * .03f;
            for (int i = 0; i < 10; i++) {
                float want = i == 0 ? .55f : i == 1 ? .5f : i == 2 ? .4f : i == 3 ? .14f : 0;
                seg[i].turn((want - seg[i].builtX()) * k - rock + .30f * mad * sin(t * 46 - i * .9f) * seg(t, 0, .04f), 0, .28f * mad * cos(t * 39 - i * .8f) * seg(t, 0, .04f) + .16f * k * (i % 2 == 0 ? 1 : -1));
                seg[i].size(1 + .05f * k, 1, 1 - .10f * k);
            }
            seg[0].move(0, -1.5f * k, 0);
            head.turn(-.9f * k, 0, .4f * k);
            for (Part f : flap) f.turn(-1.2f * k, 0, 0);
            iris.size(Math.max(.05f, 1 - seg(t, .4f, .6f)));
        }
    }

    /** Hangs from its feed. Nothing it does starts anywhere but in the tube. */
    static final class Replacement extends MobModel {
        private final Part hang = part("hang"), line = part("line"), body = part("body"), waist = part("waist"), neck = part("neck"), head = part("head"), eyeL = part("eyeL"), mouth = part("mouth");
        private final Part[] pod = pair("pod"), arm = pair("arm"), fore = pair("fore"), hand = pair("hand"), thigh = pair("thigh"), shin = pair("shin"), foot = pair("foot");

        Replacement() {
            super(MobKind.NULL_SEER);
            give = 1.8f;
        }

        @Override
        void pose(EntityRiftMob e, Anim a, float yaw, float pitch) {
            float w = a.windup, b = a.blow(), g = a.go, t = a.time, sway = sin(t * .043f), late = sin(t * .043f - .8f), twitch = Math.max(0, sin(t * .037f + e.getEntityId()) - .96f) * 22 * sin(t * 2.3f);
            // Reeled up a little, let down a little.
            hang.move(1.4f * sway, sin(t * .06f) * 1.6f - 4 * w + 3 * b, 0).turn(.16f * g - a.jolt * .9f - .12f * w + .22f * b, .12f * sin(t * .029f), .05f * sway - a.turn * .25f);
            line.turn(-.12f * g + a.jolt * .6f, 0, -.05f * sway).size(1, 1, 1);
            body.turn(.10f * g - .34f * w + .40f * b, 0, .04f * late + .1f * twitch);
            waist.turn(-.12f * g - a.jolt * .5f + .20f * w - .25f * b, 0, .05f * late);
            // The head only comes up to look at you when it means it.
            neck.turn(.30f - .75f * w + .1f * sin(t * .043f - 1.2f) + pitch * .3f - .1f * b, yaw * .35f, .12f * late + .4f * twitch);
            head.turn(-.10f * w, yaw * .45f, .20f * sin(t * .031f) * (1 - w) + .06f * sin(a.windAge * 2.4f) * w);
            eyeL.size((1 + .6f * w) * (1 - blink(t, 110, 0)));
            mouth.size(1 + .15f * w, .35f + 1.5f * w + .8f * b, 1);
            for (int i = 0; i < 2; i++) {
                float d = i == 0 ? -1 : 1, own = sin(t * .05f + i * 1.9f);
                arm[i].turn(.10f * own + .25f * g + a.jolt * .5f - 1.35f * w - .5f * b, 0, d * (-.04f * own - .28f * w + .2f * b) + .3f * twitch);
                fore[i].turn(-.10f - .06f * own - .30f * w + .30f * b, 0, d * .15f * w);
                hand[i].turn(.12f * own - .55f * w + .8f * b, 0, 0);
                thigh[i].turn(.30f * g + .08f * own + a.jolt * .7f - .35f * w + .3f * b, 0, d * -.04f);
                shin[i].turn(.12f * sin(t * .05f + i * 1.9f - .8f) + .25f * g + .45f * w, 0, 0);
                foot[i].turn(.10f * own + .2f * g, 0, 0);
                // The doors never did latch.
                pod[i].turn(0, d * -(.55f + .10f * sin(t * .05f - 1 + i) + .55f * w - .3f * b + .3f * a.jolt), 0);
            }
        }

        @Override
        void arrive(EntityRiftMob e, Anim a, float t) {
            // Lowered, shut. It opens when it gets here.
            float down = 1 - out(seg(t, 0, .62f)), shut = 1 - ease(seg(t, .66f, .92f));
            hang.move(0, -150 * down - 3 * sin(seg(t, .6f, .78f) * PI), 0).turn(0, 0, .10f * sin(t * 16) * (1 - t));
            for (int i = 0; i < 2; i++) {
                float d = i == 0 ? -1 : 1;
                pod[i].turn(0, d * .55f * shut, 0);
                arm[i].turn(-.2f * shut, 0, d * -.12f * shut);
                thigh[i].turn(-.9f * shut, 0, 0);
                shin[i].turn(1.4f * shut, 0, 0);
            }
            neck.turn(.45f * shut, 0, 0);
        }

        @Override
        void die(EntityRiftMob e, Anim a, float t) {
            // The feed parts. The tube goes back up without it.
            float k = in(seg(t, .08f, .28f)), fold = ease(seg(t, .24f, .5f)), rock = sin(seg(t, .5f, .62f) * PI) * .06f;
            line.move(0, -190 * in(seg(t, .06f, .5f)), 0).turn(.3f * sin(t * 40) * (1 - seg(t, .1f, .5f)), 0, .3f * cos(t * 33) * seg(t, 0, .1f));
            line.show = t < .5f;
            hang.move(0, 3 * k + 15.5f * fold, 3 * fold).turn(.5f * fold - rock, 0, .22f * fold);
            body.turn(.55f * fold, 0, 0);
            neck.turn(.5f * fold, 0, .5f * fold);
            eyeL.size(Math.max(.05f, 1 - seg(t, .35f, .45f)));
            for (int i = 0; i < 2; i++) {
                float d = i == 0 ? -1 : 1;
                thigh[i].turn(-1.5f * fold, 0, d * -.25f * fold);
                shin[i].turn(1.9f * fold, 0, 0);
                arm[i].turn(-.5f * fold + .7f * sin(t * 34 + i) * (1 - fold) * k, 0, d * -.4f * fold);
                fore[i].turn(-.6f * fold, 0, 0);
                pod[i].turn(0, d * -.9f * fold, 0);
            }
        }
    }

    /** A tall slow thing on three legs with its head down, looking after somebody. */
    static final class NightLight extends MobModel {
        private final Part stem = part("stem"), lamp = part("lamp"), bulb = part("bulb"), iris = part("iris");
        private final Part[] neck = new Part[6], petal = new Part[6], leaf = {part("leaf0R"), part("leaf0L"), part("leaf2R"), part("leaf2L")};
        private final Leg[] leg = new Leg[3];

        NightLight() {
            super(MobKind.HERALD);
            for (int i = 0; i < 3; i++) leg[i] = new Leg(mesh, "" + i, 1, true, false);
            for (int i = 0; i < 6; i++) {
                neck[i] = part("neck" + i);
                petal[i] = part("petal" + i);
            }
        }

        @Override
        void pose(EntityRiftMob e, Anim a, float yaw, float pitch) {
            float w = a.windup, b = a.blow(), g = a.go, t = a.time, s = a.dist / 2.1f * 2 * PI, breath = sin(t * .05f);
            stem.move(1.2f * sin(s) * g, -1.1f * Math.abs(sin(s * 1.5f)) * g - .5f * breath + 2.5f * w - 1.5f * b, 0);
            // Winds its whole neck round one way and lets it go the other.
            stem.turn(.10f * g - .10f * w, -1.15f * w + 1.9f * b, .06f * sin(s) * g - a.turn * .10f);
            for (int i = 0; i < 3; i++) leg[i].stand().walk(a.dist, 2.1f, i / 3f, 6, g).set(stem);
            float low = Math.max(w, b);
            for (int i = 0; i < 6; i++) {
                // Each joint hears about it after the one below.
                float wave = sin(t * .05f - i * .45f) * .035f + sin(s - i * .5f) * .035f * g;
                neck[i].turn(wave - a.jolt * .14f + (i < 2 ? .34f : i < 4 ? .10f : -.34f) * low, i < 4 ? yaw * .1f * (1 - low) : 0, sin(t * .037f - i * .4f) * .04f - .10f * w + .16f * b - a.turn * .04f);
            }
            lamp.turn(-.30f + pitch * .4f - .45f * low + .08f * sin(t * .05f - 3), yaw * .3f, .10f * sin(t * .041f));
            float open = .30f + .10f * sin(t * .07f) + .45f * w - .2f * b;
            for (int i = 0; i < 6; i++) petal[i].turn(-open + .05f * sin(t * .09f + i), 0, 0);
            // Flickers, like all of them.
            float dim = (int) (t * .7f) % 53 == 0 ? .7f : 1;
            bulb.size(dim * (1 + .06f * breath + .3f * w));
            iris.size(1 + .5f * w, 1, (1 - .85f * blink(t, 100, 0)) * (1 - .4f * w)).move(clamp(yaw * 2, -1.4f, 1.4f), 0, 0);
            for (int i = 0; i < 4; i++) leaf[i].turn(.14f * sin(t * .08f + i * 1.3f) + .2f * a.jolt - .25f * g, 0, 0);
        }

        @Override
        void arrive(EntityRiftMob e, Anim a, float t) {
            // A bud on a stalk, and then a long way up, and then it comes on.
            float up = spring(seg(t, .12f, .74f)), k = Math.max(.02f, up);
            stem.move(0, 11 * (1 - Math.min(1, up)), 0);
            for (int i = 0; i < 6; i++) neck[i].size(1, .15f + .85f * k, 1).turn(.55f * (1 - Math.min(1, up)), 0, 0);
            for (int i = 0; i < 3; i++) {
                leg[i].set(stem);
                leg[i].up.size(.05f + .95f * ease(seg(t, .05f, .6f)));
            }
            float bloom = ease(seg(t, .7f, .95f));
            for (Part p : petal) p.turn(.62f * (1 - bloom), 0, 0);
            bulb.show = t > .84f || t > .72f && (int) (t * 60) % 3 == 0;
        }

        @Override
        void die(EntityRiftMob e, Anim a, float t) {
            // The light first. The rest of it only stood up to hold that.
            bulb.show = t < .08f || t < .3f && (int) (t * 80) % 3 == 0;
            float droop = ease(seg(t, .08f, .4f)), k = in(seg(t, .3f, .58f)), rock = sin(seg(t, .58f, .7f) * PI) * .06f;
            for (int i = 0; i < 6; i++) neck[i].turn(.24f * droop * (1 - .4f * k) - (i < 3 ? .1f * k : 0), 0, .05f * droop);
            stem.move(0, 10.5f * k, 0).turn(1.05f * k - rock, .5f * k, .15f * k);
            for (int i = 0; i < 3; i++) leg[i].by(leg[i].up.atX() * 2.5f * k, 0, leg[i].up.atZ() * 2.5f * k).set(stem);
            float fallen = seg(t, .35f, .75f);
            for (int i = 0; i < 6; i++) {
                petal[i].turn(.7f * droop, 0, 0);
                if (i % 2 == 0) petal[i].move(0, 14 * fallen, (i - 2) * 2 * fallen).turn(0, 0, 2 * fallen);
            }
        }
    }

    /** Something very old and very heavy that still thinks it is a cat. */
    static final class Bath extends MobModel {
        private static final String[] LEGS = {"FR", "FL", "BR", "BL"};
        /** The order feet come down in at a walk, and how far one stride goes. */
        private static final float[] STEP = {.25f, .75f, 0, .5f};
        private static final float STRIDE = 2.2f;
        private final Part tub = part("tub"), water = part("water"), neck = part("neck"), crane = part("crane"), rose = part("rose"), plug = part("plug");
        private final Part[] tap = pair("tap"), pad = {part("pad0"), part("pad1"), part("pad2")}, tail = new Part[5];
        private final Leg[] leg = new Leg[4];

        Bath() {
            super(MobKind.SENTINEL);
            give = .3f;
            for (int i = 0; i < 4; i++) leg[i] = new Leg(mesh, LEGS[i], i < 2 ? -1 : 1, false, false);
            for (int i = 0; i < 5; i++) tail[i] = part("tail" + i);
        }

        /** What is in it stays level for as long as it can, which is not very long. */
        private void slosh(EntityRiftMob e, Anim a, float s, float g, float extra) {
            water.turn(-tub.rx * .8f + .07f * sin(s * 2 - .8f) * g + a.jolt * .25f + .02f * sin(a.time * .07f), 0, -tub.rz * .8f + .06f * sin(s - .5f) * g + .015f * sin(a.time * .05f)).move(0, .4f * sin(a.time * .06f) - extra, 0);
            for (int i = 0; i < 3; i++) pad[i].move(sin(a.time * .03f + i * 2) * .8f, -.4f * Math.abs(sin(s * 2 + i)) * g, cos(a.time * .023f + i) * .9f).turn(0, .3f * sin(a.time * .02f + i), 0);
        }

        @Override
        void pose(EntityRiftMob e, Anim a, float yaw, float pitch) {
            boolean pounce = a.move == 1, jet = a.move == 2;
            float w = a.windup, b = pounce ? 0 : a.blow(), r = pounce ? a.rush : 0, g = a.go * (1 - r) * (1 - w), s = a.dist / STRIDE * 2 * PI, t = a.time;
            float coil = pounce ? w * (1 - r) : 0, aim = jet ? w : 0, spit = jet ? b : 0, lift = pounce || jet ? 0 : w, slap = pounce || jet ? 0 : b, breath = sin(t * .05f);
            // Shoulders down, hips up, and the hips go from side to side.
            float wiggle = coil * sin(a.windAge * .9f) * seg(a.windAge, 6, 12), fly = seg(a.rushAge, 0, 14);
            tub.move(1.2f * wiggle + .8f * sin(s) * g, -.5f * Math.abs(sin(s * 2)) * g - .4f * breath + 3 * coil - 2 * r + 1.8f * aim - 1.5f * lift + .5f * slap, 5 * coil + 3 * aim - 3 * spit + 2 * lift - 3 * slap);
            tub.turn(.20f * coil + (-.34f + .62f * fly) * r - .06f * aim + .12f * spit - .22f * lift + .16f * slap + .03f * sin(s * 2) * g, .05f * sin(s) * g + .08f * wiggle + .16f * lift - .24f * slap, .05f * sin(s) * g - a.turn * .10f);
            for (int i = 0; i < 4; i++) {
                float d = i % 2 == 0 ? -1 : 1;
                Leg l = leg[i].stand().walk(a.dist, STRIDE, STEP[i], 4, g);
                l.by(0, 0, (i < 2 ? -3 : 2) * coil - (i < 2 ? 2 * aim : 0));
                if (r > .02f) l.free(r, i < 2 ? -1.15f + .7f * fly : 1.0f - .9f * fly, i < 2 ? .5f : .15f, d * -.12f);
                else if (i == 0 && (lift > 0 || slap > 0)) l.free(Math.max(lift, slap), -.5f * lift * (1 - slap) - 1.35f * slap, .9f * (1 - slap) + .15f, .55f * lift * (1 - slap) - .55f * slap);
                l.set(tub);
            }
            neck.turn(pitch * .35f - .12f * coil + .10f * sin(s * 2 + 1) * g - .20f * aim + .25f * spit, yaw * .45f, .03f * breath);
            crane.turn(-.42f * aim + .55f * spit - .30f * lift + .30f * slap - .35f * r + .05f * sin(t * .07f) + .06f * sin(s * 2) * g, 0, .05f * sin(a.windAge * 2.6f) * aim);
            rose.turn(-.55f * Math.max(aim, spit) - .35f * r, 0, .10f * sin(t * .045f)).size(1 + .20f * aim * (.6f + .4f * sin(a.windAge * .8f)) + .25f * spit);
            // The taps turn as the pressure comes up.
            for (int i = 0; i < 2; i++) tap[i].turn(0, 0, (i == 0 ? -1 : 1) * (a.winding ? a.windAge * .16f : 0) + .12f * sin(t * .04f + i)).size(1 + .16f * w, (1 + .16f * w) * (1 - .8f * blink(t, 95, 0)), 1);
            for (int i = 0; i < 5; i++) tail[i].turn(.09f * sin(t * .06f - i * .5f) - a.jolt * .3f + .16f * coil + .10f * r, 0, .16f * sin(t * .075f - i * .6f) * (1 + 1.2f * w) + a.turn * .16f);
            plug.turn(.2f * sin(t * .075f - 3), 0, .25f * sin(t * .075f - 3.4f));
            slosh(e, a, s, g, 1.4f * aim);
        }

        @Override
        void arrive(EntityRiftMob e, Anim a, float t) {
            // Through the ceiling, full.
            float down = in(seg(t, 0, .5f)), squash = sin(seg(t, .5f, .76f) * PI);
            tub.move(0, -130 * (1 - down) + 5 * squash, 0).turn(.2f * (1 - down), 0, 0);
            water.move(0, -4 * squash, 0);
            for (int i = 0; i < 4; i++) leg[i].free(1 - seg(t, .44f, .5f), i < 2 ? -.5f : .5f, i < 2 ? .8f : -.8f, 0).set(tub);
            neck.turn(.4f * squash, 0, 0);
        }

        @Override
        void die(EntityRiftMob e, Anim a, float t) {
            // Over on its back, and the feet curl up.
            float k = ease(seg(t, .04f, .36f)), hop = sin(seg(t, .02f, .36f) * PI) * 9, rock = sin(seg(t, .36f, .7f) * 3 * PI) * .12f * (1 - seg(t, .36f, .7f)), curl = ease(seg(t, .4f, .7f));
            tub.move(4 * k, -hop + 2.6f * k, 0).turn(0, 0, PI * k + rock);
            water.show = t < .16f;
            for (int i = 0; i < 4; i++) {
                float d = i % 2 == 0 ? -1 : 1;
                leg[i].free(seg(t, .02f, .1f), (i < 2 ? -.4f : .4f) + .3f * sin(t * 40 + i * 2) * (1 - curl), (i < 2 ? .7f : -.7f) + (i < 2 ? 1.1f : -1.1f) * curl, d * .2f).set(tub);
                leg[i].up.rz = tub.rz + d * .2f;
            }
            neck.turn(.6f * k, 0, 0);
            crane.turn(.5f * k, 0, 0);
            for (Part p : tail) p.turn(.15f * k, 0, .1f * k);
        }
    }

    /** All the strength it has is its weight and the length of the chain. */
    static final class Basket extends MobModel {
        private final Part hang = part("hang"), chain = part("chain"), ball = part("ball"), maw = part("maw");
        private final Part[] eye = pair("eye"), bloom = new Part[7], vine = new Part[6], tip = new Part[6], clod = new Part[4];

        Basket() {
            super(MobKind.DREADNOUGHT);
            give = .5f;
            for (int i = 0; i < 7; i++) bloom[i] = part("bloom" + i);
            for (int i = 0; i < 6; i++) {
                vine[i] = part("vine" + i);
                tip[i] = part("tip" + i);
            }
            for (int i = 0; i < 4; i++) clod[i] = part("clod" + i);
        }

        /** Leans the chain and leaves the ball where it is: on its way across, the hook leads and then is left behind. */
        private void swing(float lean) {
            hang.turn(lean, 0, 0).move(0, 0, -114 * sin(lean));
        }

        /** How far each lump of earth has fallen. It sheds them at every quarter of its health, see MobBrain. */
        private void crumble(float gone) {
            for (int i = 0; i < 4; i++) {
                float k = seg(gone * 4 - i, 0, .5f);
                if (k <= 0) continue;
                clod[i].show = k < 1;
                clod[i].move(clod[i].atX() * .8f * k, 26 * k * k - 5 * sin(k * PI), clod[i].atZ() * .8f * k).turn(2 * k, 0, 1.5f * k);
            }
        }

        @Override
        void pose(EntityRiftMob e, Anim a, float yaw, float pitch) {
            boolean slam = a.move == 2;
            float w = a.windup, b = a.blow(), g = a.go, t = a.time, back = slam ? 0 : w, swing = slam ? 0 : b, up = slam ? w : 0, down = slam ? b : 0, sway = sin(t * .052f);
            // Hauled back on its chain, and let go.
            swing((.26f - .058f * Math.min(9, a.rushAge)) * a.rush);
            hang.turn(.10f * back - .16f * swing + .025f * sin(t * .10f) * g - a.jolt * .10f, 0, .016f * sway - a.turn * .03f).move(0, -11 * up * (1 - down) + 5 * down + .5f * sin(t * .05f), 0);
            chain.turn(0, .06f * sway, 0);
            // The ball turns over a moment behind the chain, whichever way that went.
            ball.turn(.30f * back - .55f * swing - .16f * g + a.jolt * .8f + .05f * sin(t * .10f - .8f) + pitch * .3f, yaw * .8f + .12f * sin(t * .031f) + 1.6f * up * sin(a.windAge * .05f), .07f * sin(t * .052f - .7f) - a.turn * .3f + .04f * sin(a.windAge * 2.5f) * up);
            maw.turn(.10f * sin(t * .06f) - .30f * w + .35f * b, 0, 0).size(1, 1 + .55f * w + .4f * b, 1);
            for (int i = 0; i < 2; i++) eye[i].size(1 + .15f * w, (1 - .9f * blink(t, 80, 0)) * (1 - .25f * w), 1);
            for (int i = 0; i < 7; i++) bloom[i].turn(.10f * sin(t * .06f + i * 1.8f) - .30f * w + .55f * b - a.jolt * .4f, 0, .05f * sin(t * .043f + i)).size(1 + .10f * w);
            for (int i = 0; i < 6; i++) {
                float p = sin(t * .085f + i * 1.05f);
                vine[i].turn(.20f * p - .45f * w + .9f * b + .3f * g, 0, .10f * sin(t * .06f + i));
                tip[i].turn(.30f * sin(t * .085f + i * 1.05f - .9f) + .5f * w - .6f * b, 0, 0);
            }
            crumble(1 - health(e));
        }

        @Override
        void arrive(EntityRiftMob e, Anim a, float t) {
            // Let down hand over hand, and dropped the last yard.
            float k = seg(t, 0, .7f), step = (float) (Math.floor(k * 4) + ease(frac(k * 4))) / 4;
            if (k >= 1) step = 1;
            hang.move(0, -190 * (1 - step) + 4 * sin(seg(t, .7f, .85f) * PI), 0).turn(.05f * sin(t * 22) * (1 - t), 0, .04f * sin(t * 17) * (1 - t));
            ball.turn(0, 5 * (1 - out(t)), 0);
            for (Part v : vine) v.turn(-.5f * (1 - t), 0, 0);
        }

        @Override
        void die(EntityRiftMob e, Anim a, float t) {
            // A link goes. The top half of the chain leaps up, the rest comes down on top of it.
            float k = in(seg(t, .08f, .28f)), land = seg(t, .28f, .42f), hop = sin(land * PI) * 2, roll = ease(seg(t, .3f, .7f));
            chain.move(0, -210 * in(seg(t, .06f, .55f)), 0).turn(.05f * sin(t * 60), 0, 0);
            chain.show = t < .55f;
            ball.move(0, 7.2f * k - hop, -6 * roll).turn(.55f * roll, .3f * roll, .35f * roll);
            ball.size(1 + .10f * land * (1 - roll), 1 - .16f * sin(land * PI), 1 + .10f * land * (1 - roll));
            for (int i = 0; i < 7; i++) bloom[i].turn(.8f * k, 0, 0).size(1 - .35f * seg(t, .5f, .9f));
            for (int i = 0; i < 6; i++) {
                vine[i].turn(-1.5f * k, 0, 0);
                tip[i].turn(-.5f * k, 0, 0);
            }
            crumble(Math.max(1 - health(e), seg(t, .2f, .55f)));
        }
    }
}
