package com.riftfall.client.render;

import com.riftfall.client.render.MobMesh.Part;
import com.riftfall.entity.EntityRiftMob;
import com.riftfall.entity.MobKind;

/** How the Casting Floor moves: tools, waste, and one man who has become a tool. */
final class Act2Mobs {
    private Act2Mobs() {}

    /** Rolls. When it is near enough it stops the right way up and opens. */
    static final class Clinker extends MobModel {
        private final Part lump = part("lump"), base = part("base"), lid = part("lid");

        Clinker() {
            super(MobKind.EMBERLING);
            give = 1.6f;
        }

        @Override
        void pose(EntityRiftMob e, Anim a, float yaw, float pitch) {
            float w = a.windup, air = a.rush, b = a.blow(), rattle = sin(a.windAge * 2.6f) * w;
            float spin = (1 - w) * (1 - air);
            lump.turn(a.roll * (spin > .4f ? 1 : 0), 0, sin(a.roll) * .12f * a.go);
            lump.move(rattle * .4f, -Math.abs(sin(a.roll * 1.5f)) * 1.6f * a.go + 1 * w, 1.6f * w - 2 * air);
            lump.turn(-.35f * w - .3f * air, rattle * .06f, 0);
            float gape = 1.05f * w + 1.15f * air * (1 - seg(a.rushAge, 5, 8)) + .05f * Math.max(0, sin(a.time * .1f)) * (1 - a.go);
            lid.turn(-gape + .1f * b, 0, 0);
            base.turn(.25f * w, 0, 0);
        }

        @Override
        void arrive(EntityRiftMob e, Anim a, float t) {
            // A drip that sets.
            float k = ease(seg(t, .1f, .7f)), wide = out(seg(t, 0, .3f)) * (1.5f - .5f * k);
            lump.move(0, 6 * (1 - k), 0).size(Math.max(.05f, wide), .12f + .88f * k, Math.max(.05f, wide));
            lump.turn(0, 0, sin(t * 30) * .06f * (1 - t));
        }

        @Override
        void die(EntityRiftMob e, Anim a, float t) {
            float k = out(seg(t, 0, .35f));
            fall(lid, t, 0, 4, 3, 7, -2.5f, .7f, .5f);
            lid.y -= 6 * sin(k * PI);
            base.turn(.5f * k, -.3f * k, .3f * k).move(-1 * k, 1.6f * k, -2 * k);
        }
    }

    /** Bent to the handles. Everything he does starts in the legs and ends in the barrow. */
    static final class Stoker extends MobModel {
        private final Part body = part("body"), load = part("load"), head = part("head"), barrow = part("barrow"), wheel = part("wheel"), tray = part("tray"), bed = part("bed");
        private final Part[] arm = pair("arm"), fore = pair("fore"), leg = pair("leg"), shin = pair("shin");

        Stoker() {
            super(MobKind.ASHEN_GUARD);
            give = .6f;
        }

        @Override
        void pose(EntityRiftMob e, Anim a, float yaw, float pitch) {
            boolean charge = a.move == 1;
            float s = a.dist * 4.4f, w = a.windup, b = a.blow(), big = charge ? w : 0, jab = charge ? 0 : w, hit = charge ? 0 : b, r = a.rush, tip = a.down * (charge ? 1 : 0);
            float puff = sin(a.time * (.09f + .2f * tip));
            wheel.turn(a.dist * 3.6f - 1.2f * big, 0, 0);
            float jolt = sin(a.dist * 9) * .5f * a.go;
            barrow.move(0, jolt * .5f, 4.5f * big + 3 * jab - 6 * hit).turn(-.06f * a.go - .14f * r - .42f * jab + .25f * hit + .62f * tip, 0, sin(s) * .05f * a.go);
            barrow.y -= 3 * tip;
            bed.move(0, -.5f * Math.abs(jolt) - 1.2f * big + 1 * tip, -2.5f * tip).turn(.16f * tip, 0, 0);
            body.move(0, -Math.abs(sin(s)) * a.go + 1.6f * big + 1.4f * tip, 3.4f * big + 2 * jab - 3 * hit).turn(.03f * puff + .10f * a.go + .34f * r - .22f * big - .20f * jab + .24f * hit + .22f * tip, 0, sin(s) * .06f * a.go);
            load.turn(-.08f * r + .06f * sin(s * 2 - .6f) * a.go, 0, .05f * sin(s) * a.go);
            head.turn(pitch * .4f - .2f * r + .25f * big + .3f * tip, yaw * .5f, .04f * puff);
            // One boot rakes the floor before he goes.
            float rake = big * Math.max(0, sin(a.windAge * .75f));
            for (int i = 0; i < 2; i++) {
                float c = cos(s + i * PI);
                leg[i].turn(c * .62f * a.go + .35f * big * (i == 0 ? 1 : -1) + (i == 0 ? .5f * rake : 0) + .2f * r, 0, 0).move(0, 0, 2 * big);
                shin[i].turn(Math.max(0, -sin(s + i * PI)) * .8f * a.go + .5f * big + .25f * tip, 0, 0);
                arm[i].turn(-.16f * big + .10f * a.go - .3f * jab + .2f * tip + .02f * puff, 0, 0);
                fore[i].turn(.25f * big - .1f * r - .1f * tip, 0, 0);
            }
        }

        @Override
        void arrive(EntityRiftMob e, Anim a, float t) {
            // Up on the ash hoist, two stops, whole load and all.
            float k = t < .4f ? .5f * ease(t / .4f) : t < .5f ? .5f : .5f + .5f * ease((t - .5f) / .4f);
            lift(40 * (1 - clamp(k, 0, 1)) + (t > .9f ? sin(seg(t, .9f, 1) * PI) * 1.5f : 0));
        }

        @Override
        void die(EntityRiftMob e, Anim a, float t) {
            // Folds over his own barrow, and the wheel goes on without him.
            float k = ease(seg(t, .02f, .4f)), kneel = in(seg(t, .02f, .3f));
            body.turn(.72f * k, .1f * k, .16f * k).move(0, 7 * kneel, -2 * k);
            head.turn(.4f * k, 0, .2f * k);
            for (int i = 0; i < 2; i++) {
                leg[i].turn(-.9f * kneel, 0, (i == 0 ? 1 : -1) * .15f * k).move(0, 6 * kneel, 2 * kneel);
                shin[i].turn(1.9f * kneel, 0, 0);
                arm[i].turn(.3f * k, 0, (i == 0 ? 1 : -1) * .4f * k);
            }
            tray.turn(.34f * k, 0, .20f * k).move(0, 1 * k, 0);
            bed.move(0, .8f * k, -3 * k);
            load.turn(-.5f * k, 0, .4f * k).move(0, 2 * k, 3 * k);
            float run = out(seg(t, .12f, .7f)), over = in(seg(t, .6f, .78f));
            wheel.move(4 * run, .6f * run + 3.6f * over, -18 * run).turn(7 * run, 0, 1.5f * over);
        }
    }

    /** All lung. It hops from tong to tong and cannot do anything until it has breathed in. */
    static final class Bellows extends MobModel {
        private final Part body = part("body"), under = part("under"), lid = part("lid"), flap = part("flap"), throat = part("throat"), mouth = part("mouth");
        private final Part[] fold = {part("fold0"), part("fold1"), part("fold2")}, leg = pair("leg"), shin = pair("shin"), foot = pair("foot");

        Bellows() {
            super(MobKind.CINDERMAGE);
            give = 1.3f;
        }

        private void breath(float open) {
            lid.turn(.30f * (open - 1), 0, 0);
            for (int i = 0; i < 3; i++) fold[i].turn((.06f + i * .09f) * (open - 1), 0, 0).size(1 + .05f * (open - 1), 1 + .9f * Math.max(-.6f, open - 1), 1);
        }

        @Override
        void pose(EntityRiftMob e, Anim a, float yaw, float pitch) {
            float s = a.dist * 5.6f, w = a.windup, b = a.blow(), wheeze = sin(a.time * .11f) + .35f * sin(a.time * .37f), big = a.move == 2 ? 1.25f : 1;
            breath(1 + .16f * wheeze * (1 - w) + 1.25f * w * big - .85f * b + .05f * sin(a.windAge * 1.6f) * w);
            body.move(0, -Math.abs(sin(s)) * 1.6f * a.go + .3f * wheeze - 1.2f * w + 1.6f * b, 3 * w - 4 * b);
            body.turn(-.30f * w * big + .24f * b + pitch * .3f, yaw * .25f, sin(s) * .10f * a.go);
            flap.turn(.12f * wheeze + .8f * w - .3f * b + .15f * sin(a.windAge * 2.2f) * w, 0, 0);
            throat.turn(.12f * w - .1f * b, yaw * .3f, 0).size(1 + .12f * b, 1 + .12f * b, 1 + .2f * b - .1f * w);
            float m = .55f + .15f * sin(a.time * .5f) + .4f * w + 1.6f * b;
            mouth.size(m, m, 1);
            for (int i = 0; i < 2; i++) {
                float c = cos(s + i * PI), lift = Math.max(0, -sin(s + i * PI)) * a.go;
                leg[i].turn(c * .55f * a.go - .5f * lift - .2f * w, 0, 0);
                shin[i].turn(.7f * lift + .3f * w, 0, 0);
                foot[i].turn(-c * .3f * a.go + .3f * lift - .1f * w, 0, 0);
            }
        }

        @Override
        void arrive(EntityRiftMob e, Anim a, float t) {
            // Flat on the floor, then a leg, then the other, then air.
            float up = ease(seg(t, 0, .3f)), stand = ease(seg(t, .4f, .8f)), low = 1 - stand;
            breath(.1f + .9f * seg(t, .7f, 1));
            lift(16 * (1 - up));
            body.move(0, 11 * low, 0).turn(-.16f * low, 0, sin(t * 26) * .08f * low);
            for (int i = 0; i < 2; i++) {
                leg[i].turn(-1.7f * low, 0, (i == 0 ? 1 : -1) * .3f * low).move(0, 11 * low, 0);
                shin[i].turn(2.1f * low, 0, 0);
            }
        }

        @Override
        void die(EntityRiftMob e, Anim a, float t) {
            // One long breath out. The legs give before it is finished.
            float k = ease(seg(t, 0, .55f)), drop = in(seg(t, .18f, .42f));
            breath(1 - .95f * k + .1f * sin(t * 60) * (1 - k));
            body.move(0, 12.4f * drop, 0).turn(-.16f * drop, .3f * drop, 0);
            under.turn(0, 0, .04f * drop);
            for (int i = 0; i < 2; i++) {
                float d = i == 0 ? 1 : -1;
                leg[i].turn(-1.2f * drop, 0, d * 1.1f * drop).move(0, 12.6f * drop, 0);
                shin[i].turn(1.2f * drop, 0, 0);
            }
            flap.turn(.6f * sin(t * 50) * (1 - k), 0, 0);
        }
    }

    /** Slumps along on what has not set. The bell part is only a passenger. */
    static final class Pour extends MobModel {
        private final Part skirt = part("skirt"), bell = part("bell"), split = part("split"), blister = part("blister"), pool = part("pool");
        private final Part[] toe = new Part[6];

        Pour() {
            super(MobKind.SLAGBOMB);
            for (int i = 0; i < 6; i++) toe[i] = part("toe" + i);
            give = .5f;
        }

        @Override
        void pose(EntityRiftMob e, Anim a, float yaw, float pitch) {
            float s = a.dist * 4.6f, w = a.windup, g = a.go, heave = sin(s), boil = sin(a.windAge * 1.5f) * w;
            pool.show = w > .05f;
            pool.size(.45f + .75f * w, 1, .45f + .75f * w);
            skirt.size(1 - .10f * heave * g + .22f * w, 1 + .10f * heave * g - .35f * w + .06f * sin(a.time * .06f), 1 + .16f * heave * g + .22f * w);
            for (int i = 0; i < 6; i++) {
                float at = i * 1.05f + .3f, reach = Math.max(0, sin(s - cos(at) * 1.4f)) * 2.4f * g + 3 * w + .5f * sin(a.time * .07f + i * 2);
                toe[i].move(-sin(at) * reach, 0, -cos(at) * reach).size(1, 1 - .3f * w + .05f * sin(a.time * .1f + i), 1 + .1f * reach);
            }
            // Drags behind, then catches up all at once.
            bell.move(boil * .5f, -.8f * heave * g + 4.4f * w, 1.6f * heave * g).turn(.18f * heave * g + .05f * sin(a.time * .05f), yaw * .3f * (1 - w), .05f * sin(a.time * .04f) - .34f * w + .06f * boil);
            split.size(1, 1 + .5f * Math.max(0, sin(a.time * .09f)) + 1.4f * w, 1);
            float p = .85f + .2f * sin(a.time * .13f) + 1.1f * w + .2f * boil;
            blister.size(p);
        }

        @Override
        void arrive(EntityRiftMob e, Anim a, float t) {
            // Wells up through the floor as metal and does its best to be a bell.
            float spread = out(seg(t, 0, .3f)), up = ease(seg(t, .25f, .85f)), dry = seg(t, .7f, 1);
            pool.show = t < 1;
            pool.size(spread * (1 - .7f * dry), 1, spread * (1 - .7f * dry));
            skirt.size(.3f + .7f * up, Math.max(.05f, up), .3f + .7f * up);
            bell.move(0, 20 * (1 - up), 0).turn(0, 1.4f * (1 - up), .5f * (1 - up));
            for (Part p : toe) p.size(1, Math.max(.05f, seg(t, .5f, .9f)), Math.max(.05f, seg(t, .5f, .9f)));
        }

        @Override
        void die(EntityRiftMob e, Anim a, float t) {
            pool.show = true;
            if (a.burst) {
                float k = seg(t, 0, .06f);
                pool.size(1.2f * (1 - seg(t, .3f, .9f)), 1, 1.2f * (1 - seg(t, .3f, .9f)));
                skirt.size(1 + .4f * k, 1 - .8f * k, 1 + .4f * k);
                bell.move(0, -70 * out(seg(t, 0, .5f)) + 76 * in(seg(t, .4f, .82f)), 9 * t).turn(9 * t, 3 * t, 5 * t);
                blister.show = false;
                for (Part p : toe) p.show = t < .06f;
                return;
            }
            // Goes cold. The bell part rolls clear, which is what it wanted all along.
            float k = ease(seg(t, .05f, .5f)), roll = in(seg(t, .12f, .45f));
            pool.size(.8f * (1 - k), 1, .8f * (1 - k));
            skirt.size(1 + .15f * k, 1 - .72f * k, 1 + .15f * k);
            for (Part p : toe) p.size(1, 1 - .6f * k, 1);
            bell.turn(0, .4f * roll, 1.25f * roll).move(8 * roll, 2.4f * roll, -1);
        }
    }

    /** A man inside a box shaped like a man. Past half way the box comes off and he is much better at this. */
    static final class MouldMan extends MobModel {
        private final Part hips = part("hips"), body = part("body"), cope = part("cope"), head = part("head"), mask = part("mask");
        private final Part[] arm = pair("arm"), cuff = pair("cuff"), fist = pair("fist"), leg = pair("leg");

        MouldMan() {
            super(MobKind.FORGE_GOLEM);
            give = .3f;
        }

        @Override
        void pose(EntityRiftMob e, Anim a, float yaw, float pitch) {
            boolean bare = health(e) < .5f, slam = a.move == 1;
            float s = a.dist * (bare ? 3.4f : 2.9f), w = a.windup, b = a.blow(), up = slam ? w : 0, jab = slam ? 0 : w, hit = slam ? b : 0, punch = slam ? 0 : b, stiff = bare ? 1 : .55f;
            cope.show = mask.show = cuff[0].show = cuff[1].show = fist[0].show = fist[1].show = !bare;
            hips.move(0, -Math.abs(sin(s)) * 1.4f * a.go + 2.4f * hit, 0).turn(0, sin(s) * .10f * a.go, sin(s) * .07f * a.go);
            body.turn(.04f * sin(a.time * .05f) - .30f * up + .42f * hit + .08f * punch, .55f * jab - .75f * punch, 0);
            // The front of the flask swings open when he puts his back into it, and claps to when he lands.
            cope.turn(0, .05f * Math.abs(sin(s)) * a.go + 1.05f * up + .3f * jab - .02f * sin(a.time * .3f), 0);
            head.turn(pitch * .4f + .2f * up - .2f * hit, yaw * .6f - .4f * jab + .5f * punch, 0);
            for (int i = 0; i < 2; i++) {
                float d = i == 0 ? -1 : 1, c = cos(s + i * PI + PI);
                leg[i].turn(cos(s + i * PI) * .5f * a.go * stiff + .06f * hit, 0, 0).move(0, -Math.max(0, -sin(s + i * PI)) * 1.6f * a.go, 0);
                arm[i].turn(c * .38f * a.go * stiff - 2.5f * up - .85f * hit, 0, d * (.10f * up + .03f * sin(a.time * .06f) - .18f * hit));
                if (i == 0) arm[i].turn(.85f * jab - 1.75f * punch, 0, .15f * jab);
                else arm[i].turn(-.5f * jab + .3f * punch, 0, 0);
            }
        }

        @Override
        void arrive(EntityRiftMob e, Anim a, float t) {
            // Winched up out of the pit, shut tight, then a knock from inside.
            float k = seg(t, 0, .72f), notch = k - .03f * sin(k * 38), knock = t > .74f ? Math.abs(sin((t - .74f) * 26)) * (1 - seg(t, .92f, 1)) : 0;
            lift(48 * (1 - clamp(notch, 0, 1)));
            cope.turn(0, .28f * knock, 0);
            body.turn(-.03f * knock, 0, sin(t * 50) * .012f);
        }

        @Override
        void die(EntityRiftMob e, Anim a, float t) {
            float k = in(seg(t, .16f, .5f)), knees = in(seg(t, .02f, .22f));
            boolean bare = health(e) < .5f || a.dead > 0;
            // The last of the clay goes and the casting drops in its pieces.
            cope.show = mask.show = cuff[0].show = cuff[1].show = fist[0].show = fist[1].show = !bare;
            hips.move(0, 6 * knees + 3 * k, 0);
            body.turn(-1.42f * k, .12f * k, .1f * k);
            fall(head, t, .1f, 12, -9, -9, 2.2f, .8f, .6f);
            fall(arm[0], t, .04f, 13, -6, -5, -.9f, .4f, .5f);
            fall(arm[1], t, .20f, 14, 7, 3, .9f, -.5f, -.6f);
            for (int i = 0; i < 2; i++) leg[i].turn(-.7f * knees, 0, (i == 0 ? 1 : -1) * .25f * knees).move(0, 2 * knees, 0);
        }
    }

    /** Waddles, slops and pours. The lid on its chimney never stops talking. */
    static final class Tapster extends MobModel {
        private final Part belly = part("belly"), door = part("door"), tap = part("tap"), key = part("key"), pour = part("pour"), neck = part("neck"), cap = part("cap"), rod = part("rod"), jug = part("jug");
        private final Part[] arm = pair("arm"), fore = pair("fore"), leg = pair("leg");

        Tapster() {
            super(MobKind.FLAMECALLER);
            give = .5f;
        }

        @Override
        void pose(EntityRiftMob e, Anim a, float yaw, float pitch) {
            float s = a.dist * 4.6f, w = a.windup, b = a.blow(), slosh = sin(s - .5f) * a.go, chat = Math.max(0, sin(a.time * .55f)) * Math.max(0, sin(a.time * .07f));
            belly.move(0, -Math.abs(sin(s)) * 1.2f * a.go + .3f * sin(a.time * .06f), 0).turn(.22f * w + .10f * b, sin(s) * .10f * a.go, sin(s) * .13f * a.go);
            belly.size(1 + .015f * sin(a.time * .12f) + .05f * w, 1, 1 + .015f * sin(a.time * .12f) + .05f * w);
            door.turn(0, .10f * chat + .16f * slosh + .75f * w, 0);
            neck.turn(-.12f * w, yaw * .5f, -.08f * slosh);
            cap.move(0, -1.3f * chat - 2.6f * w - .5f * Math.abs(slosh), 0).turn(.1f * chat, 0, .10f * slosh + .12f * sin(a.windAge * 1.3f) * w);
            key.turn(0, 2.6f * w, 0);
            boolean open = a.winding && a.windAge > 9 || a.strikeAge < 7;
            pour.show = open;
            pour.size(1 + .12f * sin(a.time * 1.4f), 1, 1);
            tap.size(1 + .15f * w);
            for (int i = 0; i < 2; i++) {
                float d = i == 0 ? -1 : 1, c = cos(s + i * PI);
                leg[i].move(0, -Math.max(0, sin(s + i * PI)) * 2.2f * a.go, -c * 2.4f * a.go);
                arm[i].turn(-c * .16f * a.go + .05f * sin(a.time * .06f + i) - .25f * w, 0, d * -.3f * w);
                fore[i].turn(.06f * sin(a.time * .06f) + .15f * w, 0, 0);
            }
            rod.turn(.14f * a.go, 0, 0);
            jug.turn(.06f * slosh, 0, .12f * slosh);
        }

        @Override
        void arrive(EntityRiftMob e, Anim a, float t) {
            // Chimney, belly, boots.
            float k = out(seg(t, 0, .7f));
            lift(46 * (1 - k) - 5 * sin(seg(t, .7f, .9f) * PI));
            belly.turn(0, 1.6f * (1 - k), sin(t * 34) * .05f * (1 - t));
            for (int i = 0; i < 2; i++) leg[i].move(0, -3 * (1 - seg(t, .7f, .88f)), 0);
        }

        @Override
        void die(EntityRiftMob e, Anim a, float t) {
            // Legs first, then the stopper blows.
            float sit = in(seg(t, .02f, .2f)), k = ease(seg(t, .2f, .55f)), pop = seg(t, .14f, .78f);
            pour.show = t > .1f && t < .5f;
            belly.move(0, 7 * sit, 0).turn(-.24f * k, 0, .34f * k);
            door.turn(0, 1.5f * k, .3f * k);
            cap.move(9 * pop, -58 * sin(Math.min(1, pop * 1.05f) * PI) + 21 * in(pop), -6 * pop).turn(9 * pop, 0, 6 * pop);
            neck.turn(.35f * k, 0, .3f * k);
            for (int i = 0; i < 2; i++) {
                float d = i == 0 ? 1 : -1;
                leg[i].turn(0, d * -.3f * sit, d * 1.1f * sit).move(-d * 4 * sit, 3 * sit, 0);
                arm[i].turn(.4f * k, 0, d * .6f * k);
            }
            fall(rod, t, .2f, 6, -4, 0, .9f, 0, .3f);
        }
    }
}
