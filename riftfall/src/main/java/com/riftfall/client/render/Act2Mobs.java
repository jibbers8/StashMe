package com.riftfall.client.render;

import com.riftfall.client.render.MobMesh.Part;
import com.riftfall.entity.EntityRiftMob;
import com.riftfall.entity.MobKind;

/** How the second six move: deliveries, hire bikes, bins and playgrounds, and the desk that takes your complaint about them. */
final class Act2Mobs {
    private Act2Mobs() {}

    /** Hangs by its rotors and leans into everything. The tail comes under before it goes. */
    static final class Courier extends MobModel {
        private final Part body = part("body"), head = part("head"), iris = part("iris"), sting = part("sting");
        private final Part[] feeler = pair("feeler"), abd = new Part[4], duct = new Part[4], rotor = new Part[4], leg = new Part[4];

        Courier() {
            super(MobKind.EMBERLING);
            give = 2;
            for (int i = 0; i < 4; i++) {
                abd[i] = part("abd" + i);
                duct[i] = part("duct" + i);
                rotor[i] = part("rotor" + i);
                leg[i] = part("leg" + i);
            }
        }

        @Override
        void pose(EntityRiftMob e, Anim a, float yaw, float pitch) {
            float w = a.windup, r = a.rush, b = a.blow() * (1 - r), g = a.go * (1 - w) * (1 - r), t = a.time;
            // It never holds quite still: two slow circles that do not agree.
            body.move(sin(t * .11f) * 1.5f * (1 - r), sin(t * .17f) * 1.3f - 4 * w + 1.5f * r, 3 * w - 2 * r);
            body.turn(.42f * g - .75f * w + .20f * r - a.jolt * .5f, sin(t * .07f) * .15f * (1 - w), sin(t * .11f + 1.2f) * .14f - a.turn * .55f + sin(a.windAge * 2.4f) * .07f * w);
            head.turn(-.36f * g + .5f * w + pitch * .6f - .1f * r, yaw * .7f, sin(t * .05f) * .2f * (1 - w));
            iris.move(clamp(yaw, -.7f, .7f), sin(t * .06f) * .6f, 0).size(1 + .5f * w, (1 + .5f * w) * (1 - blink(t, 60, 0)), 1);
            for (int i = 0; i < 4; i++) {
                abd[i].turn((i == 0 ? .1f : -.02f) + .10f * sin(t * .22f - i * .6f) * (1 - w) + .20f * g - .52f * w - .34f * r, 0, .06f * sin(t * .13f - i));
                // Each pair turns against the other, as they must.
                rotor[i].turn(0, (t * (2.3f + .9f * w) + i) * (i == 0 || i == 3 ? 1 : -1), 0);
                duct[i].turn(.12f * g + (i < 2 ? -.18f : .18f) * w, 0, 0);
                leg[i].turn(.35f * g + .10f * sin(t * .2f + i * 1.7f) - (i < 2 ? .5f : -.2f) * w + .5f * r, 0, 0);
            }
            sting.size(1, 1, 1 + .8f * w + .9f * r + .5f * b);
            for (int i = 0; i < 2; i++) feeler[i].turn(.3f * g + .16f * sin(t * .31f + i * 2) - .5f * w, 0, 0);
        }

        @Override
        void arrive(EntityRiftMob e, Anim a, float t) {
            // Comes in from above on a long curve and brakes hard at the end of it.
            float left = 1 - ease(t), brake = sin(seg(t, .6f, 1) * PI);
            lift(-95 * left * left);
            body.move(26 * sin(left * 2.4f) * left, 0, 34 * left).turn(.5f * left - .7f * brake, 1.6f * left, .5f * sin(left * 4));
        }

        @Override
        void die(EntityRiftMob e, Anim a, float t) {
            // Loses one rotor, and then the argument with the other three.
            float k = seg(t, 0, .42f), down = in(k), hop = sin(seg(t, .42f, .56f) * PI) * 2.4f;
            body.move(sin(k * 8) * 6 * k, 5.4f * down - 5 * sin(k * PI) - hop, cos(k * 8) * 5 * k - 5 * k).turn(.5f * sin(k * 9) * (1 - k) - .25f * k, 15 * out(k), 1.1f * sin(k * PI) + .5f * k);
            duct[1].move(16 * seg(t, 0, .5f), -11 * sin(seg(t, 0, .5f) * PI) + 5 * seg(t, .2f, .5f), -9 * seg(t, 0, .5f)).turn(6 * seg(t, 0, .5f), 0, 4 * seg(t, 0, .5f));
            for (Part r : rotor) if (t > .55f) r.size(1, 1, .8f);
            float curl = ease(seg(t, .45f, .75f));
            for (int i = 0; i < 4; i++) {
                abd[i].turn(-.35f * curl, 0, 0);
                leg[i].turn((i < 2 ? -1 : 1) * 1.2f * curl, 0, 0);
            }
        }
    }

    /** All its weight is in front, and it has worked out what that is for. */
    static final class Bicycle extends MobModel {
        /** Turn of a wheel for a block covered, and how far apart the axles are. */
        private static final float ROLL = 2.35f, BASE = 19, AXLE = 6.8f;
        private final Part frame = part("frame"), back = part("wheelB"), front = part("wheelF"), fork = part("fork"), crank = part("crank"), lamp = part("lamp"), iris = part("iris"), basket = part("basket"), coals = part("coals"), pack = part("pack");

        Bicycle() {
            super(MobKind.ASHEN_GUARD);
            give = .8f;
        }

        /** Tips it about one axle or the other, and sideways about the floor. */
        private void stand(float wheelie, float nose, float side) {
            frame.turn(nose - wheelie, 0, side).move(AXLE * sin(side), -BASE * sin(nose) + AXLE * (1 - cos(side)), -BASE * (1 - cos(nose)));
        }

        @Override
        void pose(EntityRiftMob e, Anim a, float yaw, float pitch) {
            boolean charge = a.move == 1;
            float w = a.windup, b = a.blow(), big = charge ? w : 0, jab = charge ? 0 : w, hit = charge ? 0 : b, tip = charge ? a.down : 0, g = a.go, still = (1 - g) * (1 - w) * (1 - tip);
            float s = a.dist * 2.2f, breath = sin(a.time * .08f);
            // Standing, it leans on nothing and fidgets. Moving, it rides like something with nobody on it.
            float side = .16f * still + .05f * sin(a.time * .033f) * still + .09f * sin(s) * g - a.turn * .42f;
            stand(.06f * breath * still * .4f + .62f * jab - .10f * hit + .13f * a.rush + .05f * Math.max(0, sin(s * 2)) * g, .10f * big + .62f * tip + .20f * hit, side);
            frame.move(0, .9f * big, 4.5f * big + 1.5f * jab - 4 * hit);
            // The back wheel is going long before the bike is.
            float spin = big > .15f ? a.windAge * a.windAge * .045f : 0;
            back.turn(a.dist * ROLL + spin + (tip > .3f ? a.downAge * .8f * Math.max(0, 1 - a.downAge / 26) : 0), 0, 0);
            front.turn(a.dist * ROLL + 2.2f * jab, 0, 0);
            crank.turn(a.dist * ROLL * .5f + spin * .4f, 0, 0);
            float scrape = sin(a.windAge * .62f) * big;
            fork.turn(0, yaw * .55f * (1 - big) + .34f * scrape + .5f * still * (.6f + .4f * sin(a.time * .025f)) - .24f * sin(s + .8f) * g + a.turn * .3f, 0);
            lamp.turn(pitch * .5f + .25f * big, 0, 0).size(1 + .18f * w);
            iris.size(1 + .4f * w, (1 - .45f * w) * (1 - blink(a.time, 90, 0)), 1);
            // The coals hop when it hits anything, and go over the front when it stops.
            coals.move(0, -.7f * Math.abs(sin(s * 3)) * g - 1.6f * big - 3.4f * tip * (1 - seg(a.downAge, 12, 26)), -4 * tip * (1 - seg(a.downAge, 12, 26))).size(1 + .06f * sin(a.time * .3f), 1 + .5f * big + .12f * sin(a.time * .23f), 1);
            basket.turn(.05f * sin(s * 3) * g + .3f * tip - .16f * w + a.jolt * .3f, 0, 0);
            pack.turn(-.05f * Math.abs(sin(s * 3)) * g + .02f * breath, 0, 0);
        }

        @Override
        void arrive(EntityRiftMob e, Anim a, float t) {
            // Dropped off, with both wheels already turning.
            float down = in(seg(t, 0, .42f)), bounce = Math.abs(sin(seg(t, .42f, .86f) * 2 * PI)) * 5 * (1 - seg(t, .42f, .86f));
            lift(-100 * (1 - down) - bounce);
            frame.turn(-.35f * (1 - down) + .16f * sin(seg(t, .42f, .7f) * PI), 0, .12f * sin(t * 26) * (1 - seg(t, .42f, .9f)));
            back.turn(26 * (1 - out(t)), 0, 0);
            front.turn(-19 * (1 - out(t)), 0, 0);
        }

        @Override
        void die(EntityRiftMob e, Anim a, float t) {
            // Falls on its side and lies there with one wheel going round.
            float k = in(seg(t, .04f, .30f)), rock = sin(seg(t, .30f, .44f) * PI) * .12f, side = 1.38f * k - rock;
            frame.turn(0, .25f * k, side).move(AXLE * sin(side) + 4 * k, AXLE * (1 - cos(side)) - 2 * k, -2 * k);
            front.turn(30 * out(seg(t, 0, .95f)), 0, 0);
            fork.turn(0, .7f * k, 0);
            float spill = out(seg(t, .24f, .5f));
            coals.move(5 * spill, -5 * spill, -6 * spill).size(1 - .75f * spill, 1 + 1.6f * spill, 1 + .7f * spill);
            pack.move(2 * spill, 0, 5 * spill).turn(0, .6f * spill, 0);
        }
    }

    /** Sits, hops, sits. The bag under its chin has to fill before anything can come out. */
    static final class Frog extends MobModel {
        private static final float HOP = 1.6f, LAND = .5f;
        private final Part body = part("body"), head = part("head"), sac = part("sac"), tongue = part("tongue");
        private final Part[] eye = pair("eye"), lid = pair("lid");
        private final Leg[] hind = {new Leg(mesh, "HR", 1, false, false), new Leg(mesh, "HL", 1, false, false)}, fore = {new Leg(mesh, "FR", -1, false, false), new Leg(mesh, "FL", -1, false, false)};

        Frog() {
            super(MobKind.CINDERMAGE);
            give = 1.2f;
        }

        @Override
        void pose(EntityRiftMob e, Anim a, float yaw, float pitch) {
            float w = a.windup, b = a.blow(), g = a.go, f = frac(a.dist / HOP), half = HOP * 8 * LAND;
            boolean floor = f < LAND, gust = a.move == 2;
            float t = floor ? f / LAND : (f - LAND) / (1 - LAND), air = floor ? 0 : sin(t * PI) * g, sink = floor ? sin(t * PI) * g : 0;
            body.move(0, 2.2f * sink - 9 * air + 1.4f * w - 1.5f * b, 2.4f * w - 3.5f * b);
            body.turn((floor ? .10f * (1 - t) - .28f * t : -.28f + .56f * t) * g - .20f * w + .16f * b + a.jolt * .15f, 0, -a.turn * .12f);
            for (int i = 0; i < 2; i++) {
                float d = i == 0 ? -1 : 1, foot = (floor ? -half + 2 * half * t : half - 2 * half * ease(t)) * g * .8f;
                hind[i].stand().by(0, -9 * air, foot);
                // Kicks out straight behind, then gathers.
                if (air > 0) hind[i].free(sin(seg(t, 0, .7f) * PI) * g, 1.15f, .25f, d * -.3f);
                hind[i].set(body);
                fore[i].stand().by(0, -9 * air - 1.5f * air, foot * .8f - 2 * air);
                fore[i].set(body);
            }
            // Croaks to itself while it waits, and swallows the wind before it spits.
            float croak = Math.max(0, sin(a.time * .10f)) * Math.max(0, sin(a.time * .021f)) * (1 - w) * (1 - g), full = Math.max(croak * .75f, w * (gust ? 1.25f : 1) + .10f * sin(a.windAge * 1.1f) * w) * (1 - b * .8f);
            sac.size(1 + .85f * full, 1 + .75f * full, 1 + 1.15f * full).move(0, .8f * full, 0);
            float gape = (gust ? .15f * w + .75f * b : .30f * w + .55f * b) + .10f * Math.max(0, sin(a.time * .045f)) * (1 - g) + .22f * air;
            head.turn(.36f - gape + pitch * .25f, yaw * .22f, 0);
            tongue.move(0, .4f, -7 * b).turn(-.3f * b + .06f * sin(a.time * .2f), 0, .05f * sin(a.time * .17f)).size(1, 1, 1 + .8f * b);
            for (int i = 0; i < 2; i++) {
                float shut = Math.max(blink(a.time, 75, i == 0 ? 0 : (e.getEntityId() & 1)), Math.max(.8f * b, .5f * croak));
                eye[i].turn(.1f - pitch * .3f, yaw * .5f, 0).move(0, 1.6f * shut - .8f * w, 0).size(1 + .12f * w);
                lid[i].turn(.05f + .75f * shut + .25f * w, 0, 0).move(0, 1.2f * shut, 0);
            }
        }

        @Override
        void arrive(EntityRiftMob e, Anim a, float t) {
            // One long jump from somewhere you were not looking.
            float air = seg(t, 0, .55f), up = sin(air * PI) * 26, squash = sin(seg(t, .55f, .75f) * PI);
            body.move(0, 2.4f * squash, 0).turn(.5f * (air - .5f) * (air < 1 ? 1 : 0), 0, 0);
            head.turn(-.45f * squash, 0, 0);
            for (int i = 0; i < 2; i++) {
                hind[i].free(sin(air * PI), 1.2f, .2f, (i == 0 ? -1 : 1) * -.3f);
                hind[i].set(body);
                fore[i].free(sin(air * PI), -1.0f, .5f, (i == 0 ? -1 : 1) * -.2f);
                fore[i].set(body);
            }
            lift(-up + 30 * (1 - seg(t, 0, .18f)));
        }

        @Override
        void die(EntityRiftMob e, Anim a, float t) {
            // Croaks. Everything in it goes out at once and the lid falls off.
            float burst = sin(seg(t, 0, .12f) * PI * .5f), flat = ease(seg(t, .12f, .42f));
            sac.size(1 + 1.2f * burst * (1 - flat), 1 + burst * (1 - flat), 1 + 1.4f * burst * (1 - flat));
            body.move(0, 1.6f * flat, 0).turn(0, 0, .16f * flat).size(1 + .10f * flat, 1 - .28f * flat, 1 + .08f * flat);
            fall(head, t, .14f, 7, 3, 8, -2.3f, .2f, .4f);
            head.y -= 11 * sin(seg(t, .1f, .36f) * PI);
            tongue.size(1, 1, 1 + 1.4f * flat).turn(.35f * flat, 0, 0);
            for (int i = 0; i < 2; i++) {
                float d = i == 0 ? -1 : 1;
                hind[i].free(flat, .5f, 1.0f, d * -1.0f);
                hind[i].set(body);
                fore[i].free(flat, -.9f, .2f, d * -.9f);
                fore[i].set(body);
                lid[i].turn(.8f * flat, 0, 0);
            }
        }
    }

    /** Flows. The thing on its back does not, and gets there late. */
    static final class Battery extends MobModel {
        private final Part head = part("head"), cell = part("cell"), split = part("split"), pool = part("pool");
        private final Part[] slug = new Part[4], stalk = pair("stalk"), term = pair("term");

        Battery() {
            super(MobKind.SLAGBOMB);
            give = 1.4f;
            for (int i = 0; i < 4; i++) slug[i] = part("slug" + i);
        }

        @Override
        void pose(EntityRiftMob e, Anim a, float yaw, float pitch) {
            float w = a.windup, g = a.go, s = a.dist * 7, t = a.time, idle = .3f * (1 - g);
            // A ripple goes down it from front to back, and lifts each piece as it passes.
            for (int i = 0; i < 4; i++) {
                float p = sin(s - i * 1.3f) * g + sin(t * .09f - i) * idle;
                slug[i].size(1 + .07f * p + .10f * w, 1 - .16f * p - .08f * w, 1 + .13f * p).move(0, -.5f * Math.max(0, p) * g, -1.2f * p * g);
                slug[i].turn(0, a.turn * .12f * (i - 1.5f), 0);
            }
            float p = sin(s - 1.8f) * g;
            pool.show = false;
            cell.move(0, -.8f * p - .4f * sin(t * .08f) + .8f * w, .6f * w - 1.2f * p).turn(.09f * cos(s - 1.8f) * g - a.jolt * .6f - .10f * w, 0, .10f * sin(s * .5f) * g + .03f * sin(t * .05f) + a.turn * .16f);
            // Charging. It was only ever rated for one more.
            float shake = sin(a.windAge * 2.9f) * .035f * w, fat = .05f * sin(t * .1f) + w * (.26f + .05f * sin(a.windAge * .9f));
            cell.size(1 + fat, 1 + fat * .7f, 1 + fat).turn(shake, 0, shake * 1.4f);
            split.size(1 + .03f * sin(t * .2f) + .10f * w, 1 + .10f * w, 1 + .03f * sin(t * .2f) + .10f * w);
            head.move(0, -1.2f * w - .3f * sin(t * .07f), -1.4f * sin(s + 1) * g + 2.4f * w).turn(pitch * .4f - .25f * w, yaw * .6f, 0);
            for (int i = 0; i < 2; i++) {
                float d = i == 0 ? -1 : 1, look = sin(t * (i == 0 ? .043f : .061f) + i);
                stalk[i].turn(.30f * look * (1 - w) + .25f * g + a.jolt * 1.2f - .7f * w, 0, d * (.10f * sin(t * .07f + i * 2) - .30f * w));
                term[i].turn(pitch * .3f - .25f * look, yaw * .4f + .3f * look, 0).size((1 + .30f * w) * (1 - .8f * blink(t, 70, i)));
            }
        }

        @Override
        void arrive(EntityRiftMob e, Anim a, float t) {
            // Wells up through the floor first, and the rest of it is delivered after.
            float up = out(seg(t, 0, .45f)), drop = in(seg(t, .3f, .62f)), squash = sin(seg(t, .62f, .84f) * PI);
            for (int i = 0; i < 4; i++) slug[i].size(up, Math.max(.05f, up * (1 - .4f * squash)), up);
            head.size(up).move(0, 3 * (1 - up), 0);
            cell.move(0, -80 * (1 - drop) + 2 * squash, 0).turn(.4f * (1 - drop), 0, .3f * (1 - drop));
        }

        @Override
        void die(EntityRiftMob e, Anim a, float t) {
            if (a.burst) {
                cell.show = t < .05f;
                cell.size(1.5f);
                float k = out(seg(t, 0, .2f));
                for (int i = 0; i < 4; i++) slug[i].size(1 + .7f * k, Math.max(.12f, 1 - .85f * k), 1 + .6f * k);
                head.show = t < .05f;
            } else {
                // Drains. What was in it goes across the floor and so does what was under it.
                float k = ease(seg(t, .05f, .5f)), over = in(seg(t, .12f, .4f));
                cell.turn(-.1f * over, .2f * over, -.95f * over).move(3 * over, 2.4f * over, 0).size(1 - .12f * k, 1 - .1f * k, 1 - .12f * k);
                split.size(1 - .08f * k);
                for (int i = 0; i < 4; i++) slug[i].size(1 + .25f * k, 1 - .62f * k, 1 + .1f * k);
                head.move(0, 2.2f * k, -1.5f * k).turn(.3f * k, 0, 0).size(1, 1 - .4f * k, 1);
                for (int i = 0; i < 2; i++) stalk[i].turn(1.3f * k, 0, (i == 0 ? -1 : 1) * .7f * k);
            }
            float wide = out(seg(t, a.burst ? 0 : .15f, a.burst ? .2f : .65f)) * (1 - seg(t, .85f, 1));
            pool.show = wide > .02f;
            pool.size(Math.max(.02f, wide), 1, Math.max(.02f, wide));
        }
    }

    /** On its knuckles, all shoulder. Loses the frame at half health and is no smaller for it. */
    static final class Gorilla extends MobModel {
        private static final float STRIDE = 2.7f;
        private final Part torso = part("torso"), chest = part("chest"), head = part("head"), jaw = part("jaw"), bloom = part("bloom");
        private final Part[] eye = pair("eye"), cage = {part("cageF"), part("cageB"), part("cageT")}, cuff = pair("cuff"), band = pair("band");
        private final Leg[] leg = {new Leg(mesh, "LR", 1, false, false), new Leg(mesh, "LL", 1, false, false)}, arm = {new Leg(mesh, "AR", -1, false, false), new Leg(mesh, "AL", -1, false, false)};

        Gorilla() {
            super(MobKind.FORGE_GOLEM);
            give = .25f;
        }

        /** Puts the frame where it would be if it had come off and were part way to the floor. */
        private void shed(float k) {
            for (int i = 0; i < 3; i++) loose(cage[i], k, i == 0 ? 0 : i == 1 ? 0 : 9, i == 0 ? -17 : i == 1 ? 17 : 3, i == 2 ? 1.9f : i == 0 ? 1.4f : -1.4f);
            for (int i = 0; i < 2; i++) {
                loose(cuff[i], k, i == 0 ? -9 : 9, 0, .8f);
                loose(band[i], k, i == 0 ? -7 : 7, -4, -.7f);
            }
        }

        private static void loose(Part p, float k, float x, float z, float spin) {
            if (k <= 0) return;
            p.show = k < 1;
            p.move(x * k, 32 * k * k - 9 * sin(Math.min(1, k * 1.6f) * PI), z * k).turn(spin * k, 0, spin * .5f * k);
        }

        @Override
        void pose(EntityRiftMob e, Anim a, float yaw, float pitch) {
            boolean slam = a.move == 1;
            float w = a.windup, b = a.blow(), g = a.go * (1 - w), s = a.dist / STRIDE * 2 * PI, up = slam ? ease(w) : 0, hit = slam ? b : 0, swing = slam ? 0 : w, back = slam ? 0 : b, breath = sin(a.time * .05f);
            // The shoulders roll over whichever fist is down.
            torso.move(0, -.6f * Math.abs(sin(s)) * g - .5f * breath * (1 - g) - 3.5f * up + 3 * hit, 1.5f * up - 4 * hit - 2 * back);
            torso.turn(.03f * breath - .52f * up + .28f * hit + .05f * sin(s * 2 + .6f) * g, .12f * sin(s) * g + .45f * swing - .55f * back, .07f * sin(s) * g - a.turn * .06f);
            chest.turn(.02f * breath - .08f * up + .05f * hit, 0, -.03f * sin(s) * g);
            // Two loud beats on the chest, now and then, for its own reasons.
            float drum = Math.max(0, sin(a.time * .017f + e.getEntityId()) - .93f) * 14 * (1 - a.go) * (1 - w) * (1 - b);
            head.turn(pitch * .3f + .25f * up - .3f * hit - .06f * sin(s * 2) * g, yaw * .55f, .04f * breath);
            jaw.turn(.10f + .05f * breath + .55f * w + .5f * b + .35f * Math.min(1, drum), 0, 0);
            for (int i = 0; i < 2; i++) {
                float d = i == 0 ? -1 : 1;
                leg[i].stand().walk(a.dist, STRIDE, .75f + i * .5f, 3, g);
                leg[i].set(torso);
                Leg l = arm[i].stand().walk(a.dist, STRIDE, i * .5f, 5.5f, g);
                float beat = Math.min(1, drum) * (.5f + .5f * sin(a.time * .8f + i * PI));
                if (up > 0 || hit > 0) l.free(up * (1 - hit), -2.75f, -.45f, d * -.12f).by(-d * 2, 0, -9 * hit);
                else if (i == 0 && (swing > 0 || back > 0)) l.free(Math.max(swing, back), .5f * swing * (1 - back) - 1.45f * back, -.7f * (1 - back) - .1f, 1.2f * swing * (1 - back) - .5f * back);
                else if (drum > 0) l.free(Math.min(1, drum), -.75f, -1.75f + .35f * beat, d * .35f);
                l.set(torso);
                eye[i].size(1, (1 - blink(a.time, 85, 0)) * (1 - .35f * w), 1);
            }
            bloom.size(1 + .025f * breath + .05f * w);
            shed(a.shed);
            // Rattles while it is still on.
            if (a.shed <= 0) for (int i = 0; i < 3; i++) cage[i].move(0, .3f * sin(s * 2 + i) * g + a.jolt * .5f, 0).turn(.02f * sin(a.windAge * 2.2f + i) * w, 0, 0);
        }

        @Override
        void arrive(EntityRiftMob e, Anim a, float t) {
            // Over the wall in a ball, and stands up out of it a piece at a time with the bars still ringing.
            float down = in(seg(t, 0, .35f)), low = 1 - ease(seg(t, .5f, .9f)), rattle = sin(t * 80) * (1 - seg(t, .35f, .8f)) * seg(t, .34f, .36f);
            torso.move(0, 7 * low, 2 * low).turn(.42f * low, 0, 0);
            head.turn(.35f * low - .5f * sin(seg(t, .75f, 1) * PI), 0, 0);
            jaw.turn(.6f * sin(seg(t, .75f, 1) * PI), 0, 0);
            for (int i = 0; i < 2; i++) {
                arm[i].stand().by((i == 0 ? -1 : 1) * 3 * low, 0, 0).free(1 - down, -1.2f, -1.6f, 0);
                arm[i].set(torso);
                leg[i].stand().free(1 - down, -1.3f, 1.8f, 0);
                leg[i].set(torso);
            }
            for (Part p : cage) p.move(0, .8f * rattle, 0).turn(.04f * rattle, 0, .03f * rattle);
            lift(-120 * (1 - down));
        }

        @Override
        void die(EntityRiftMob e, Anim a, float t) {
            // Down on its face, knuckles last, and every leaf with it.
            float kneel = in(seg(t, .02f, .22f)), k = in(seg(t, .16f, .42f)), rock = sin(seg(t, .42f, .54f) * PI);
            torso.move(0, 8.5f * kneel + 3 * k - 1.4f * rock, -3 * k).turn(.62f * k, 0, .10f * k);
            head.turn(-.5f * k + .2f * rock, .4f * k, .2f * k);
            jaw.turn(.3f * k, 0, 0);
            for (int i = 0; i < 2; i++) {
                float d = i == 0 ? -1 : 1;
                leg[i].set(torso);
                arm[i].stand().by(d * 7 * k, 0, -9 * k).set(torso);
            }
            float bare = seg(t, .3f, .8f);
            bloom.size(1 - .9f * bare);
            shed(Math.max(a.shed, seg(t, .06f, .46f)));
        }
    }

    /** Four long legs and a queue. Steps with great care so as not to spill. */
    static final class Helpdesk extends MobModel {
        private static final String[] LEGS = {"FR", "FL", "BR", "BL"};
        private final Part box = part("box"), screen = part("screen"), face = part("face");
        private final Part[] drawer = new Part[3], drip = new Part[3], feeler = pair("feeler");
        private final Leg[] leg = new Leg[4];

        Helpdesk() {
            super(MobKind.FLAMECALLER);
            for (int i = 0; i < 3; i++) {
                drawer[i] = part("drawer" + i);
                drip[i] = part("drip" + i);
            }
            for (int i = 0; i < 4; i++) leg[i] = new Leg(mesh, LEGS[i], 1, true, false);
        }

        @Override
        void pose(EntityRiftMob e, Anim a, float yaw, float pitch) {
            boolean pour = a.move == 2;
            float w = a.windup, b = a.blow(), g = a.go, s = a.dist / 1.5f * 2 * PI, t = a.time, call = pour ? 0 : w, tilt = pour ? w : 0, spill = pour ? b : 0;
            box.move(.8f * sin(s) * g, -.7f * Math.abs(sin(s)) * g - .6f * sin(t * .06f) + 2.6f * call - 2 * tilt, 2.4f * tilt - 1.5f * spill);
            box.turn(-.30f * tilt + .46f * spill + .05f * g + a.jolt * .15f, 0, .05f * sin(s) * g - a.turn * .08f + .035f * sin(a.windAge * 1.9f) * call);
            for (int i = 0; i < 4; i++) {
                leg[i].stand().walk(a.dist, 1.5f, i == 0 || i == 3 ? 0 : .5f, 5, g);
                float tap = i == 1 ? Math.max(0, sin(t * .5f)) * Math.max(0, sin(t * .03f) - .5f) * 5 * (1 - g) * (1 - w) : 0;
                leg[i].by(0, -tap, 0);
                leg[i].set(box);
            }
            for (int i = 0; i < 3; i++) {
                // Top one first. When all three are out somebody is with you.
                float out = call > 0 ? spring(seg(a.windAge, 3 + (2 - i) * 6, 9 + (2 - i) * 6)) * call : 0;
                float idle = Math.max(0, sin(t * .05f + i * 2.1f) - .75f) * 3 * (1 - w), hang = pour && i == 1 ? .9f * w + .6f * b : 0;
                drawer[i].move(0, 0, -5.6f * out - 1.2f * idle - 5 * hang - .8f * b * (pour ? 0 : 1) + sin(a.windAge * 2 + i) * .25f * w);
                drawer[i].turn(.12f * hang, 0, 0);
                drip[i].size(1, .8f + .5f * Math.max(0, sin(t * .04f + i * 2)) + 1.6f * hang, 1);
            }
            screen.turn(pitch * .4f + .16f * tilt - .3f * spill, yaw * .75f, .10f * sin(t * .05f) * (1 - w) + .06f * sin(s - .6f) * g).move(0, -.4f * sin(t * .06f - .6f) - 1.5f * call, 0);
            // Looks up, looks down, nods. It is not listening.
            face.move(clamp(yaw, -.8f, .8f), .5f * sin(t * .09f), 0).size(1, (1 - .85f * blink(t, 55, 1)) * (1 + .15f * w), 1);
            for (int i = 0; i < 2; i++) feeler[i].turn(.16f * sin(t * .17f + i * 1.7f) + .2f * g - .5f * w + a.jolt * .5f, 0, (i == 0 ? -1 : 1) * .12f * sin(t * .11f + i));
        }

        @Override
        void arrive(EntityRiftMob e, Anim a, float t) {
            // The cabinet comes down with a bang, and the legs come out of it and pick it up.
            float down = in(seg(t, 0, .34f)), up = spring(seg(t, .5f, .95f)), shut = 1 - Math.max(0, up);
            box.move(0, -110 * (1 - down) + 11 * shut, 0).turn(0, 0, .08f * sin(t * 44) * seg(t, .34f, .36f) * (1 - seg(t, .36f, .5f)));
            screen.move(0, 7 * (1 - seg(t, .7f, .95f)), 0);
            for (int i = 0; i < 4; i++) {
                leg[i].free(t < .55f ? 1 : 0, -.2f, .1f, 0);
                leg[i].set(box);
                if (t < .5f) leg[i].up.size(.02f + .98f * seg(t, .42f, .5f));
            }
        }

        @Override
        void die(EntityRiftMob e, Anim a, float t) {
            // Every drawer it has, one after another, on to the floor.
            float sag = in(seg(t, .10f, .34f)), k = in(seg(t, .34f, .58f)), rock = sin(seg(t, .58f, .70f) * PI) * .07f;
            box.move(0, 10.6f * sag - 4 * k, 0).turn(.12f * sag - 1.62f * k + rock, 0, .08f * sag);
            for (int i = 0; i < 3; i++) {
                float f = seg(t, .04f + (2 - i) * .07f, .30f + (2 - i) * .07f);
                drawer[i].move((i - 1) * 6 * f, (3 + i * 5) * f * f * (1 - sag * .5f), -9 * f).turn(1.2f * f, 0, (i - 1) * .5f * f);
                if (t > .36f) drawer[i].show = false;
            }
            face.size(1, Math.max(.05f, 1 - seg(t, .3f, .4f)), 1);
            face.show = t < .45f;
            screen.turn(.5f * sag, .5f * k, .3f * sag);
            for (int i = 0; i < 4; i++) {
                leg[i].by((i % 2 == 0 ? -1 : 1) * 6 * sag, 0, 0);
                leg[i].free(k, -1.6f + .1f * sin(t * 30 + i), -1.3f, 0);
                leg[i].set(box);
            }
        }
    }
}
