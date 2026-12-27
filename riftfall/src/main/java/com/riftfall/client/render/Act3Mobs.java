package com.riftfall.client.render;

import com.riftfall.client.render.MobMesh.Part;
import com.riftfall.entity.EntityRiftMob;
import com.riftfall.entity.MobKind;

/** How the Belfry moves: up, down, and on the end of things. */
final class Act3Mobs {
    private Act3Mobs() {}

    /** Runs, stops, knocks. The knock is its forehead on the floor. */
    static final class Beetle extends MobModel {
        private final Part body = part("body"), hood = part("hood"), head = part("head");
        private final Part[] wing = pair("wing"), fly = pair("fly"), horn = pair("horn"), leg = new Part[6], low = new Part[6];

        Beetle() {
            super(MobKind.VOIDLING);
            for (int i = 0; i < 6; i++) {
                String n = (i < 3 ? "R" : "L") + i % 3;
                leg[i] = part("leg" + n);
                low[i] = part("low" + n);
            }
            give = 1.4f;
        }

        private void wings(float open, float buzz) {
            for (int i = 0; i < 2; i++) {
                float d = i == 0 ? -1 : 1;
                wing[i].turn(-.25f * open, d * .75f * open, d * -.55f * open);
                fly[i].show = open > .08f;
                fly[i].turn(.1f, d * .25f * open, d * (-.35f + .5f * sin(buzz)) * open);
            }
        }

        @Override
        void pose(EntityRiftMob e, Anim a, float yaw, float pitch) {
            float s = a.dist * 9, w = a.windup, r = a.rush, b = a.blow();
            // Down on the beat, three to the windup, in time with what the server plays.
            float beat = a.winding ? (a.windAge + 2) % 4 : 0, knock = a.winding ? (beat < 1 ? beat : 1 - (beat - 1) / 3) : 0;
            wings(Math.max(r, .12f * w), a.time * 2.6f);
            body.move(0, .3f * sin(a.time * .1f) - 1.6f * r - .4f * w, 1.4f * w - 2 * b).turn(-.10f * w - .18f * r, 0, .03f * sin(s) * a.go);
            hood.turn(-.38f * w + .85f * knock + .2f * b, yaw * .3f, 0);
            head.turn(.5f * knock, yaw * .3f, 0);
            for (int i = 0; i < 2; i++) horn[i].turn(.18f * sin(a.time * .23f + i * 2) + .5f * r - .3f * w, .2f * sin(a.time * .17f + i), 0);
            for (int i = 0; i < 6; i++) {
                int d = i < 3 ? -1 : 1, k = i % 3;
                float p = s + ((k + (i < 3 ? 0 : 1)) % 2) * PI;
                leg[i].turn(0, d * -.42f * sin(p) * a.go, d * -(.45f * Math.max(0, cos(p)) * a.go - .3f * r));
                low[i].turn(0, 0, d * (.35f * r));
            }
        }

        @Override
        void arrive(EntityRiftMob e, Anim a, float t) {
            // Bores up through the boards and shakes itself.
            float up = 1 - ease(seg(t, .2f, .65f)), shake = sin(seg(t, .7f, 1) * PI);
            body.move(0, 17 * up, 0).turn(-1.1f * up, 6 * up, sin(t * 90) * .10f * shake);
            wings(.5f * shake, t * 90);
        }

        @Override
        void die(EntityRiftMob e, Anim a, float t) {
            float over = ease(seg(t, .02f, .26f)), kick = 1 - seg(t, .3f, .75f), rock = sin(t * 24) * .12f * (1 - seg(t, .26f, .6f)) * over;
            body.move(0, 1.2f * over - 9 * sin(over * PI), 0).turn(0, .5f * over, PI * over + rock);
            wings(.35f * over, 0);
            for (int i = 0; i < 6; i++) {
                int d = i < 3 ? -1 : 1;
                leg[i].turn(0, sin(t * 75 + i * 2.1f) * .5f * kick, d * -.35f * (1 - kick));
                low[i].turn(0, 0, d * 1.1f * (1 - kick) + sin(t * 60 + i) * .3f * kick);
            }
        }
    }

    /** Goes on all fours, hands first, and is happiest off the ground. */
    static final class Steeplejack extends MobModel {
        private static final float OUT_OF_SIGHT = 230;
        private final Part body = part("body"), ladder = part("ladder"), head = part("head"), scarf = part("scarf"), rope = part("rope");
        private final Part[] arm = pair("arm"), fore = pair("fore"), hook = pair("hook"), leg = pair("leg"), shin = pair("shin"), foot = pair("foot");

        Steeplejack() {
            super(MobKind.STALKER);
        }

        @Override
        void pose(EntityRiftMob e, Anim a, float yaw, float pitch) {
            boolean climb = a.move == 2 && (a.winding || a.aloftAge >= 0);
            float s = a.dist * 3.1f, w = climb ? 0 : a.windup, b = a.move == 2 ? 0 : a.blow(), idle = sin(a.time * .05f), crouch = a.down;
            rope.show = false;
            body.move(0, -Math.abs(sin(s * 2)) * .8f * a.go + .5f * idle - 1.4f * w + 3.4f * crouch, 0).turn(-.45f * w + .20f * b + .18f * crouch, .35f * w - .5f * b, sin(s) * .07f * a.go);
            ladder.turn(.05f * sin(s * 2 - .5f) * a.go, 0, -.05f * sin(s - .6f) * a.go);
            head.turn(pitch * .5f + .3f * w - .15f * crouch, yaw * .8f, .22f * sin(a.time * .029f));
            scarf.turn(.7f * a.go + .15f * sin(a.time * .2f), 0, .1f * idle);
            for (int i = 0; i < 2; i++) {
                float d = i == 0 ? -1 : 1, c = cos(s + i * PI);
                arm[i].turn(c * .52f * a.go + .03f * idle - .25f * crouch, 0, 0);
                fore[i].turn(Math.max(0, sin(s + i * PI)) * -.6f * a.go, 0, 0);
                hook[i].turn(-Math.max(0, sin(s + i * PI)) * .7f * a.go, 0, 0);
                leg[i].turn(cos(s + i * PI + PI * .8f) * .45f * a.go - .3f * crouch, 0, 0).move(0, 3.4f * crouch, 0);
                shin[i].turn(Math.max(0, -sin(s + i * PI + PI * .8f)) * .5f * a.go + .4f * crouch, 0, 0);
                if (i == 0) {
                    arm[i].turn(-1.5f * w + .4f * b, -.5f * w + 1.1f * b, .35f * w);
                    fore[i].turn(-.6f * w + .2f * b, 0, 0);
                    hook[i].turn(-.5f * w + .4f * b, 0, 0);
                }
            }
            if (climb) hoist(a.aloftAge < 0 ? seg(a.windAge, 1, 10) : 1, a.aloftAge < 0 ? 0 : a.aloftAge < 19 ? in(seg(a.aloftAge, 0, 9)) : 1 - out(seg(a.aloftAge, 19.5f, 27.5f)), a.time);
        }

        /** Straightens up onto the rope, then goes up it. */
        private void hoist(float grip, float high, float time) {
            rope.show = grip > .15f;
            rope.move(0, 0, -7).size(1, 1, 1);
            float haul = sin(time * 1.4f) * seg(high, .01f, .1f);
            lift(-OUT_OF_SIGHT * high, rope);
            body.turn(-.62f * grip, 0, 0).move(0, -2 * grip, -2 * grip);
            for (int i = 0; i < 2; i++) {
                float d = i == 0 ? -1 : 1;
                arm[i].turn((-1.9f + .35f * haul * d) * grip, 0, d * .34f * grip);
                fore[i].turn(-.35f * grip, 0, d * .1f * grip);
                leg[i].turn((-.35f + .4f * haul * d) * grip, 0, d * .1f * grip).move(0, -2 * grip, -3 * grip);
                shin[i].turn(.5f * grip, 0, 0);
                foot[i].turn(-.3f * grip, 0, 0);
            }
            head.turn(-.4f * grip, 0, 0);
        }

        @Override
        void arrive(EntityRiftMob e, Anim a, float t) {
            float high = 1 - out(seg(t, 0, .7f));
            hoist(1 - ease(seg(t, .7f, .95f)), high, a.time);
            if (t > .7f) body.move(0, 3 * sin(seg(t, .7f, 1) * PI), 0);
        }

        @Override
        void die(EntityRiftMob e, Anim a, float t) {
            // Missed his footing at last. The ladder stands a moment longer than he does.
            float k = in(seg(t, .02f, .32f)), over = in(seg(t, .34f, .62f));
            body.move(0, 15.5f * k, 0).turn(1.05f * k, 0, .06f * k);
            head.turn(-.5f * k, .6f * k, .3f * k);
            ladder.turn(-1.35f * k + 1.5f * over, 0, .3f * over).move(0, -2 * k, 2 * k);
            for (int i = 0; i < 2; i++) {
                float d = i == 0 ? -1 : 1;
                arm[i].turn(-1.75f * k, 0, -d * .7f * k);
                fore[i].turn(.45f * k, 0, -d * .3f * k);
                leg[i].turn(1.45f * k, 0, -d * .35f * k).move(0, 14.5f * k, 0);
                shin[i].turn(-.7f * k, 0, 0);
            }
        }
    }

    /** Both hands on the rope. It pulls him up, he pulls it down, and in between he looks at you. */
    static final class Ringer extends MobModel {
        private final Part line = part("line"), hang = part("hang"), grip = part("grip"), tail = part("tail"), body = part("body"), skirts = part("skirts"), head = part("head");
        private final Part[] leg = pair("leg"), shin = pair("shin");

        Ringer() {
            super(MobKind.NULL_SEER);
            give = 1.2f;
        }

        @Override
        void pose(EntityRiftMob e, Anim a, float yaw, float pitch) {
            float w = a.windup, b = a.blow(), bob = sin(a.time * .075f), kick = Math.max(0, -bob);
            float y = -2 + 2.2f * bob - 13 * w + 9 * b;
            line.move(0, y, 0);
            hang.move(0, y, 0).turn(.30f * a.go - .06f * w + .05f * cos(a.time * .075f), .12f * sin(a.time * .04f), .09f * sin(a.dist * 1.8f) * a.go + .03f * sin(a.time * .05f));
            line.turn(.03f * a.go, 0, 0);
            tail.turn(.25f * a.go + .12f * sin(a.time * .075f - 1), 0, .1f * sin(a.time * .06f));
            body.turn(-.16f * w + .28f * b, 0, 0).move(0, 0, .6f * w);
            skirts.turn(.35f * a.go + .10f * bob + .45f * w - .5f * b, 0, 0);
            head.turn(pitch * .4f - .35f * w + .3f * b, yaw * .5f, .10f * sin(a.time * .033f));
            for (int i = 0; i < 2; i++) {
                leg[i].turn(.20f * kick - .35f * w + 1.0f * b + .08f * sin(a.time * .1f + i * 2) + .25f * a.go, 0, 0);
                shin[i].turn(-.35f * kick + .3f * w - .7f * b, 0, 0);
            }
        }

        @Override
        void arrive(EntityRiftMob e, Anim a, float t) {
            float y = -200 * (1 - out(seg(t, 0, .8f))) + 7 * sin(seg(t, .7f, 1) * PI);
            line.move(0, y, 0);
            hang.move(0, y, 0).turn(0, 7 * (1 - out(t)), 0);
        }

        @Override
        void die(EntityRiftMob e, Anim a, float t) {
            // He lets go. The rope does not wait.
            float up = in(seg(t, .04f, .4f)), k = in(seg(t, .04f, .28f)), lie = ease(seg(t, .26f, .5f));
            line.move(0, -260 * up, 0);
            grip.move(0, -260 * up, 0);
            grip.show = up < 1;
            line.show = up < 1;
            hang.rx = hang.rz = 0;
            body.move(0, 11 * k + 9 * lie, 0).turn(.4f * k + 1.0f * lie, 0, .15f * lie);
            part("armR").turn(.6f * lie, 0, -1.6f * lie);
            part("armL").turn(.4f * lie, 0, 1.9f * lie);
            head.turn(-.3f * lie, .6f * lie, 0);
            for (int i = 0; i < 2; i++) {
                leg[i].turn(1.1f * k + .1f * lie, 0, (i == 0 ? 1 : -1) * .2f * lie);
                shin[i].turn(-1.2f * k, 0, 0);
            }
        }
    }

    /** Processes. Two beats and a pause, whatever the rest are doing. */
    static final class Deacon extends MobModel {
        private final Part pole = part("pole"), mast = part("mast"), banner = part("banner"), low = part("low"), snuff = part("snuff"), arm = part("arm"), chain = part("chain"), censer = part("censer"), tassel = part("tassel");
        private final Part[] foot = pair("foot");

        Deacon() {
            super(MobKind.HERALD);
            give = .7f;
        }

        @Override
        void pose(EntityRiftMob e, Anim a, float yaw, float pitch) {
            float s = a.dist * 3.6f, w = a.windup, spin = a.strikeAge < 13 ? out(a.strikeAge / 13) : 0, swing = sin(a.time * .16f), halt = sin(s) * Math.abs(sin(s));
            pole.move(0, -Math.abs(sin(s)) * .9f * a.go, 0).turn(.05f * a.go + .06f * w, -1.1f * w + (spin > 0 ? 2 * PI * spin : 0), halt * .07f * a.go + .10f * w);
            mast.turn(.02f * sin(a.time * .05f), 0, -.03f * halt * a.go);
            banner.turn(-.16f * a.go + .05f * sin(a.time * .06f), 0, 0);
            low.turn(-.14f * a.go + .09f * sin(a.time * .06f - .9f) - .25f * spin * (1 - spin) * 4, .04f * sin(a.time * .05f), 0);
            snuff.turn(0, a.time * .01f, .03f * sin(a.time * .07f)).move(0, -.8f * w, 0);
            float fling = a.strikeAge < 13 ? sin(spin * PI) : 0;
            // Out to arm's length on the way round.
            arm.turn(0, 0, 1.25f * fling + .35f * w);
            chain.turn(.42f * swing * (1 - w) + .25f * a.go, 0, .10f * cos(a.time * .16f) + .30f * fling);
            censer.turn(.25f * sin(a.time * .16f - .8f), a.time * .04f, 0);
            tassel.turn(.2f * a.go + .08f * sin(a.time * .09f), 0, -1.1f * fling);
            for (int i = 0; i < 2; i++) {
                float c = cos(s + i * PI), up = Math.max(0, -sin(s + i * PI));
                foot[i].move(0, -up * 1.6f * a.go, -c * 2.6f * a.go).turn(up * -.2f * a.go, 0, 0);
            }
        }

        @Override
        void arrive(EntityRiftMob e, Anim a, float t) {
            // The pole first, then the cloth let down, then the light lit.
            float up = 1 - ease(seg(t, 0, .6f)), unroll = ease(seg(t, .5f, .85f));
            lift(58 * up);
            banner.size(1, Math.max(.06f, unroll), 1 + 2 * (1 - unroll));
            chain.turn(0, 0, .8f * sin(t * 13) * (1 - t));
            pole.turn(0, 1.2f * up, 0);
        }

        @Override
        void die(EntityRiftMob e, Anim a, float t) {
            // Nobody is holding it after all.
            float k = in(seg(t, .04f, .4f)), settle = ease(seg(t, .36f, .7f));
            pole.turn(1.46f * k, .2f * k, 0).move(0, -3.4f * k, 5 * k);
            banner.turn(.12f * k, 0, 0).size(1, 1, 1);
            low.turn(-.4f * sin(settle * PI), 0, 0);
            snuff.move(0, -9 * k - 2 * settle, 0).turn(.4f * settle, 0, 1.1f * settle);
            chain.turn(-1.3f * k, 0, .5f * settle);
            for (int i = 0; i < 2; i++) foot[i].turn(.6f * k, (i == 0 ? 1 : -1) * .6f * k, 0).move(0, 0, 2 * k);
        }
    }

    /** Stone, and in no hurry until it is. */
    static final class Gargoyle extends MobModel {
        private final Part body = part("body"), keep = part("keep"), neck = part("neck"), head = part("head"), jaw = part("jaw"), jet = part("jet"), tail = part("tail");
        private final Part[] wing = pair("wing"), ear = pair("ear"), arm = pair("arm"), fore = pair("fore"), paw = pair("paw"), leg = pair("leg"), shin = pair("shin");

        Gargoyle() {
            super(MobKind.SENTINEL);
            give = .3f;
        }

        @Override
        void pose(EntityRiftMob e, Anim a, float yaw, float pitch) {
            float s = a.dist * 3, w = a.windup, b = a.blow(), pounce = a.move == 1 ? w : 0, spout = a.move == 2 ? w : 0, claw = a.move == 3 ? w : 0, swipe = a.move == 3 ? b : 0, spit = a.move == 2 && a.strikeAge < 10 ? 1 - a.strikeAge / 10 : 0;
            float air = a.rush, land = a.down, breath = sin(a.time * .045f), sit = Math.max(pounce, land);
            body.move(0, .3f * breath - Math.abs(sin(s)) * a.go + 5 * sit - 2 * air, 2 * pounce - 1.5f * swipe).turn(.12f * pounce - .34f * air + .10f * land - .10f * claw + .08f * swipe, 0, sin(s) * .06f * a.go);
            neck.turn(-.55f * spout + .30f * Math.min(1, spit * 2) + .10f * sit + .04f * breath + pitch * .4f - .2f * claw + .4f * swipe, yaw * .45f, 0).size(1 + .22f * spout, 1 + .22f * spout, 1);
            head.turn(.45f * spout - .35f * Math.min(1, spit * 2) + pitch * .2f, yaw * .35f, .05f * sin(a.time * .031f));
            jaw.turn(.10f * breath + .25f * claw + .45f * Math.min(1, spit * 2) - .3f * spout + .3f * air, 0, 0);
            jet.show = spit > .15f;
            jet.size(.7f + spit, .7f + spit, Math.min(1, (10 - spit * 10) * .5f) * 4.9f);
            tail.turn(0, .3f * sin(a.time * .06f) + .3f * sin(s) * a.go, 0);
            keep.turn(0, 0, .02f * sin(s) * a.go);
            for (int i = 0; i < 2; i++) {
                float d = i == 0 ? -1 : 1, c = cos(s + i * PI);
                wing[i].turn(.10f * breath * .5f - .3f * pounce, 0, d * (.10f * a.go * sin(s * 2) + .35f * pounce + .85f * air + .25f * land));
                ear[i].turn(0, d * .5f * spout, d * .06f * sin(a.time * .2f + i * 3));
                arm[i].turn(c * .45f * a.go - .55f * sit + .9f * air * (1 - seg(a.rushAge, 8, 13)) - .9f * seg(a.rushAge, 7, 13) * air, 0, 0).move(0, 5 * sit - 3 * air, 0);
                fore[i].turn(Math.max(0, sin(s + i * PI)) * -.7f * a.go + .75f * sit - .6f * air, 0, 0);
                paw[i].turn(Math.max(0, sin(s + i * PI)) * .5f * a.go - .2f * sit + .5f * air, 0, 0);
                leg[i].turn(cos(s + i * PI + PI) * .45f * a.go - .5f * sit + .8f * air, 0, 0).move(0, 4.6f * sit - 3 * air, 0);
                shin[i].turn(Math.max(0, -sin(s + i * PI + PI)) * .6f * a.go + .6f * sit - .6f * air, 0, 0);
            }
            arm[0].turn(-1.25f * claw - .1f * swipe, .3f * claw, 0).move(0, -2 * claw, -3 * swipe);
            fore[0].turn(-.5f * claw + .2f * swipe, 0, 0);
        }

        @Override
        void arrive(EntityRiftMob e, Anim a, float t) {
            // Comes off its ledge in one piece, folded up. Lands, and only then unfolds.
            float drop = 1 - in(seg(t, 0, .5f)), fold = 1 - ease(seg(t, .62f, .95f));
            lift(-230 * drop);
            body.move(0, 5 * fold, 0).turn(.05f * fold, 0, 0);
            neck.turn(.3f * fold, 0, 0);
            for (int i = 0; i < 2; i++) {
                float d = i == 0 ? -1 : 1;
                arm[i].turn(-.55f * fold, 0, 0).move(0, 5 * fold, 0);
                fore[i].turn(.75f * fold, 0, 0);
                leg[i].turn(-.5f * fold, 0, 0).move(0, 4.6f * fold, 0);
                shin[i].turn(.6f * fold, 0, 0);
                wing[i].turn(0, 0, d * (-.2f * fold + .9f * sin(seg(t, .7f, 1) * PI)));
            }
        }

        @Override
        void die(EntityRiftMob e, Anim a, float t) {
            // It was only ever stone. Head, wings, then the rest of the wall.
            float k = in(seg(t, .14f, .42f));
            jet.show = false;
            fall(neck, t, .02f, 13, -3, -7, .9f, .5f, .9f);
            body.move(0, 10.4f * k, 0).turn(.20f * k, 0, .22f * k);
            fall(keep, t, .1f, 5, 2, 8, -.7f, .4f, 0);
            for (int i = 0; i < 2; i++) {
                float d = i == 0 ? -1 : 1;
                fall(wing[i], t, .05f + .1f * i, 9, d * 8, 3, .3f, 0, d * 1.3f);
                arm[i].turn(-1.0f * k, d * -.3f * k, d * -.75f * k).move(d * 2 * k, 10 * k, -3 * k);
                leg[i].turn(.9f * k, 0, d * -.6f * k).move(d * 2 * k, 7 * k, 2 * k);
            }
        }
    }

    /** A pendulum. It has never once been still, and it loses a slab each time you take a fifth of it. */
    static final class Weight extends MobModel {
        private final Part line = part("line"), hang = part("hang"), foot = part("foot");
        private final Part[] arm = pair("arm"), hook = pair("hook"), slab = new Part[5];

        Weight() {
            super(MobKind.DREADNOUGHT);
            for (int i = 0; i < 5; i++) slab[i] = part("slab" + i);
            give = .35f;
        }

        @Override
        void pose(EntityRiftMob e, Anim a, float yaw, float pitch) {
            float w = a.windup, b = a.blow(), idle = sin(a.time * .07f), tilt, y = -2 + .8f * sin(a.time * .05f);
            // Out on the first swing, back on the second.
            if (a.move == 1) tilt = .62f * w - .75f * a.rush;
            else if (a.move == 3) tilt = -.62f * w + .75f * a.rush;
            else tilt = 0;
            tilt += .26f * a.go * (1 - a.rush) * (1 - w) + .05f * idle;
            if (a.move == 2) y += -26 * w + (a.strikeAge < 2 ? 0 : 0) + 4.4f * Math.max(b, a.down);
            float side = .07f * cos(a.time * .055f) + .05f * sin(a.dist * 2) * a.go;
            line.move(0, y, 0).turn(tilt * .25f, 0, side * .3f);
            hang.move(0, y, 0).turn(tilt, .16f * sin(a.time * .027f), side);
            int left = Math.max(1, (int) Math.ceil(health(e) * 5));
            for (int i = 0; i < 5; i++) {
                slab[i].show = i >= 5 - left;
                slab[i].turn(0, .05f * sin(a.time * .09f - i * .7f) + .16f * sin(a.strikeAge * .8f - i * .6f) * Math.max(0, 1 - a.strikeAge / 14), 0).move(0, -Math.max(0, sin(a.strikeAge * .9f)) * (a.strikeAge < 3.5f ? 5 - i : 0) * .8f, 0);
            }
            foot.turn(0, .04f * idle, 0);
            for (int i = 0; i < 2; i++) {
                float d = i == 0 ? -1 : 1;
                arm[i].turn(-tilt * .7f + .12f * sin(a.time * .08f + i), 0, d * (-.10f - .35f * w - .5f * a.rush) - side);
                hook[i].turn(-.3f * tilt, .2f * sin(a.time * .06f + i * 2), 0);
            }
        }

        @Override
        void arrive(EntityRiftMob e, Anim a, float t) {
            // Let down hand over hand.
            float k = seg(t, 0, .85f), notch = clamp(k - .03f * sin(k * 40), 0, 1), y = -210 * (1 - out(notch));
            line.move(0, y, 0);
            hang.move(0, y, 0).turn(.08f * sin(t * 20) * (1 - t), 2 * (1 - t), 0);
        }

        @Override
        void die(EntityRiftMob e, Anim a, float t) {
            float up = in(seg(t, .02f, .3f)), k = in(seg(t, .02f, .12f)), over = in(seg(t, .16f, .46f));
            line.move(0, -260 * up, 0).turn(.5f * sin(t * 40) * up, 0, .4f * sin(t * 33) * up);
            line.show = up < 1;
            hang.rx = hang.ry = hang.rz = 0;
            hang.move(0, 9.5f * k, 0);
            // The rod goes over and the slabs slide off the end of it.
            hang.turn(0, .2f * over, 0);
            foot.turn(0, 0, .06f * over);
            for (int i = 0; i < 5; i++) {
                slab[i].show = true;
                float f = in(seg(t, .12f + i * .03f, .40f + i * .03f)), d = i % 2 == 0 ? 1 : -1;
                slab[i].turn(.15f * f * d, .5f * d * f, d * (.5f - .08f * i) * f).move(d * (13 - i) * f, Math.max(0, 21 - i * 5) * f, (i - 2) * 3 * f);
            }
            for (int i = 0; i < 2; i++) arm[i].turn(0, 0, (i == 0 ? -1 : 1) * -.9f * over);
        }
    }
}
