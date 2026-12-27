package com.riftfall.client.render;

import com.riftfall.client.render.MobMesh.Part;
import com.riftfall.entity.EntityRiftMob;
import com.riftfall.entity.MobKind;

/** How the Undercroft moves: things that were buried, and the building they were buried in. */
final class Act1Mobs {
    private Act1Mobs() {}

    /** Wades rather than walks, arms trailing, and never lifts its head. */
    static final class Parishioner extends MobModel {
        private final Part body = part("body"), neck = part("neck"), head = part("head"), hair = part("hair"), hat = part("hat"), tail = part("tail"), pool = part("pool");
        private final Part[] arm = pair("arm"), fore = pair("fore"), hand = pair("hand"), leg = pair("leg"), shin = pair("shin");

        Parishioner() {
            super(MobKind.HUSK);
        }

        @Override
        void pose(EntityRiftMob e, Anim a, float yaw, float pitch) {
            float s = a.dist * 3.9f, w = a.windup, b = a.blow(), slosh = sin(a.time * .05f);
            pool.show = false;
            body.move(0, -Math.abs(sin(s)) * 1.3f * a.go + slosh * .3f, 0);
            body.turn(slosh * .03f + .10f * a.go - .55f * w + .38f * b, sin(s) * .14f * a.go, sin(s) * .11f * a.go);
            neck.turn(-.1f * w, yaw * .5f, 0);
            head.turn(.35f * w - .3f * b + pitch * .4f, yaw * .3f, sin(a.time * .043f) * .10f - sin(s) * .10f * a.go);
            hair.turn(sin(a.time * .06f) * .06f + .18f * a.go - .3f * b, 0, sin(s - .8f) * .1f * a.go);
            hat.turn(.05f * b, 0, sin(s - .5f) * .05f * a.go);
            tail.turn(.25f * a.go + slosh * .06f, 0, sin(s - .9f) * .12f * a.go);
            for (int i = 0; i < 2; i++) {
                float d = i == 0 ? -1 : 1, c = cos(s + i * PI);
                leg[i].turn(c * .55f * a.go, 0, 0);
                shin[i].turn(Math.max(0, -sin(s + i * PI)) * .7f * a.go, 0, 0);
                // The arms come after the rest of it, like weed in a current.
                arm[i].turn(cos(s + i * PI + PI - .7f) * .30f * a.go + sin(a.time * .05f + i) * .07f - 1.15f * w - .25f * b, 0, d * (-.34f * w + .42f * b));
                fore[i].turn(-.35f * w - .5f * b + sin(a.time * .05f + i - .6f) * .08f, 0, d * .5f * b);
                hand[i].turn(.7f * w - .9f * b, 0, 0);
            }
        }

        @Override
        void arrive(EntityRiftMob e, Anim a, float t) {
            float up = 1 - ease(seg(t, .15f, .85f)), wide = out(seg(t, 0, .25f)) * (1 - in(seg(t, .75f, 1)));
            pool.show = true;
            pool.size(wide, 1, wide);
            lift(34 * up, pool);
            // One hand over the edge first.
            float reach = 1 - seg(t, .45f, .8f);
            arm[0].turn(-1.5f * reach, 0, 0);
            arm[1].turn(-1.1f * reach * seg(t, .15f, .4f), 0, 0);
            body.turn(.3f * reach, 0, .12f * reach * sin(t * 14));
        }

        @Override
        void die(EntityRiftMob e, Anim a, float t) {
            // Goes back into the water it came with. The hat floats.
            float k = in(seg(t, .02f, .60f)), down = 31 * k, give = seg(t, 0, .3f);
            pool.show = true;
            pool.size(.4f + 1.1f * out(t), 1, .4f + 1.1f * out(t));
            body.move(0, down, 0).turn(-.30f * give, 0, .12f * sin(t * 20) * (1 - k)).size(1 + .12f * k, 1, 1 + .12f * k);
            head.turn(-.45f * give, 0, 0);
            float up = Math.max(0, down - 26);
            hat.move(0, -up, 0).turn(.6f * k, sin(t * 7) * .5f * k, .08f * sin(t * 30) * k);
            for (int i = 0; i < 2; i++) {
                leg[i].move(0, down, 0);
                arm[i].turn(-1.2f * give, 0, (i == 0 ? 1 : -1) * 1.0f * give);
            }
        }
    }

    /** Walks like a wardrobe being moved: one corner, then the other. */
    static final class Watch extends MobModel {
        private final Part box = part("box"), roof = part("roof"), watch = part("watch"), gun = part("gun"), shutter = part("shutter");
        private final Part[] leg = pair("leg");

        Watch() {
            super(MobKind.BONE_ARCHER);
            give = .8f;
        }

        @Override
        void pose(EntityRiftMob e, Anim a, float yaw, float pitch) {
            float s = a.dist * 5.2f, w = a.windup, b = a.blow(), shut = a.down;
            box.move(0, -Math.abs(sin(s)) * 1.1f * a.go + 1.6f * shut, 0);
            box.turn(.07f * w - .26f * b + .02f * sin(a.time * .04f), cos(s) * .12f * a.go, sin(s) * .15f * a.go + (a.hurt > 0 ? sin(a.hurt * 14) * .03f : 0));
            roof.turn(0, 0, sin(s - .6f) * .03f * a.go).move(0, -1.4f * Math.max(0, sin(a.strikeAge * .7f)) * (a.strikeAge < 5 ? 1 : 0), 0);
            for (int i = 0; i < 2; i++) {
                float step = sin(s + i * PI) * a.go;
                leg[i].move(0, -Math.max(0, step) * 2.6f, cos(s + i * PI) * -2.2f * a.go).turn(Math.max(0, step) * .3f, 0, 0);
            }
            watch.move(sin(a.time * .035f) * .8f * (1 - w), .6f * sin(a.time * .06f) + 3.5f * shut - .6f * w, -.8f * w + 2 * shut);
            watch.turn(pitch * .5f, yaw * .7f + sin(a.time * .035f) * .15f, .12f * w);
            shutter.turn(1.42f * shut - .25f * w - .5f * b * (1 - shut) + .04f * sin(a.time * .11f) * (1 - shut), 0, 0);
            gun.move(0, 0, 5.2f - 6.8f * w + 9 * b + 7 * shut).turn(pitch * .6f * (1 - shut) - .16f * b, yaw * .25f * (1 - w), 0);
        }

        @Override
        void arrive(EntityRiftMob e, Anim a, float t) {
            // Heaved up out of the ground crooked, then set down square; the feet come out last.
            float up = 1 - out(seg(t, 0, .6f)), set = seg(t, .6f, .78f);
            box.move(0, 40 * up + (t < .6f ? 5 : 5 * (1 - ease(seg(t, .8f, 1)))) - sin(set * PI) * 4, 0);
            box.turn(.1f * (1 - set), 0, (.22f + .05f * sin(t * 40)) * (1 - set));
            float legs = ease(seg(t, .8f, 1));
            for (Part l : leg) {
                l.show = legs > 0;
                l.move(0, 5 * (1 - legs), 0);
            }
            shutter.turn(1.42f * (1 - seg(t, .85f, 1)), 0, 0);
            gun.move(0, 0, 8 * (1 - seg(t, .85f, 1)));
        }

        @Override
        void die(EntityRiftMob e, Anim a, float t) {
            // Goes over backwards with a slam, and the roof comes off.
            float k = in(seg(t, .04f, .36f)), rock = t > .36f ? sin(seg(t, .36f, .5f) * PI) * .08f : 0;
            box.turn(-1.5f * k + rock, 0, .06f * k).move(0, 1.4f * k, 2 * k);
            roof.move(0, -9 * k * (1 - .4f * seg(t, .36f, .7f)), 0).turn(.5f * k, .5f * k, .4f * k);
            shutter.turn(-.6f * k + 1.2f * seg(t, .4f, .6f), 0, .25f * k);
            gun.move(0, -3 * k, -3 * k).turn(-.5f * k, .3f * k, 0);
            watch.move(0, 9 * seg(t, .1f, .5f), 0);
            watch.show = t < .5f;
            for (int i = 0; i < 2; i++) leg[i].turn(-1.2f * k, 0, 0).move(0, -1.4f * k + 1.4f * seg(t, .36f, .5f), 3 * k);
        }
    }

    /** Hangs in the air like something in a bath, and leans the way it is going. */
    static final class Bloat extends MobModel {
        private final Part sack = part("sack"), knot = part("knot"), fist = part("fist"), tag = part("tag");
        private final Part[] leg = pair("leg");

        Bloat() {
            super(MobKind.BLASTLING);
            give = 2.4f;
        }

        @Override
        void pose(EntityRiftMob e, Anim a, float yaw, float pitch) {
            float w = a.windup, bob = sin(a.time * .09f), breathe = 1 + .025f * sin(a.time * .13f);
            sack.move(0, bob * 1.6f - 2 * w, 0).turn(.22f * a.go - .12f * w, sin(a.time * .031f) * .3f * (1 - w), .07f * sin(a.time * .07f));
            // Fills in gulps, and the last one is one too many.
            float gulp = w <= 0 ? 0 : w * .34f + .05f * sin(a.windAge * .95f) * w;
            sack.size(breathe + gulp, breathe + gulp * .8f, breathe + gulp);
            knot.turn(-.15f * a.go, 0, .10f * sin(a.time * .07f - 1)).size(1 - .25f * w, 1 + .5f * w, 1 - .25f * w);
            float poke = Math.max(0, sin(a.time * .045f)) * Math.max(0, sin(a.time * .4f));
            fist.move(-.9f * poke, 0, -1.4f * poke - 1.6f * w);
            for (int i = 0; i < 2; i++)
                leg[i].turn(.55f * a.go + .16f * sin(a.time * .1f + i * 1.7f) - .3f * w, 0, (i == 0 ? 1 : -1) * .8f * w + .08f * bob);
            tag.turn(.6f * a.go + .2f * bob, a.time * .05f, 0);
        }

        @Override
        void arrive(EntityRiftMob e, Anim a, float t) {
            float up = 1 - ease(seg(t, 0, .7f)), fill = .35f + .65f * ease(seg(t, .3f, 1));
            sack.move(0, 30 * up, 0).size(fill, .5f + .5f * fill, fill).turn(0, 3 * (1 - t), 0);
        }

        @Override
        void die(EntityRiftMob e, Anim a, float t) {
            if (a.burst) {
                // Gone, but for the rag and the rope.
                float k = seg(t, 0, .06f);
                sack.size(1 + k * .5f).turn(0, t * 3, .6f * t);
                sack.show = t < .06f;
                return;
            }
            // Somebody else let the air out: round the room and down.
            float left = 1 - ease(seg(t, 0, .7f)), fly = seg(t, 0, .7f) * (1 - seg(t, .7f, .85f));
            sack.size(.35f + .65f * left, .12f + .88f * left, .35f + .65f * left);
            sack.move(sin(t * 26) * 13 * fly, -(sin(fly * PI) * 14) + 16.4f * in(seg(t, .4f, .8f)), cos(t * 26) * 13 * fly - 13 * fly);
            sack.turn(sin(t * 40) * .8f * fly, t * 22 * (1 - seg(t, .6f, .8f)), sin(t * 31) * .9f * fly);
            for (Part l : leg) l.turn(sin(t * 60) * .5f * fly, 0, 0);
        }
    }

    /** Scuttles in bursts, knees higher than its back. */
    static final class Spider extends MobModel {
        private final Part body = part("body"), head = part("head"), vault = part("vault"), thread = part("thread");
        private final Part[] fang = pair("fang"), leg = new Part[8], up = new Part[8], low = new Part[8];

        Spider() {
            super(MobKind.WEAVER);
            for (int i = 0; i < 8; i++) {
                leg[i] = part("leg" + i);
                up[i] = part("up" + i);
                low[i] = part("low" + i);
            }
        }

        @Override
        void pose(EntityRiftMob e, Anim a, float yaw, float pitch) {
            boolean leap = a.move == 2;
            float s = a.dist * 5.5f, w = a.windup, b = a.blow(), crouch = leap ? w : 0, rear = leap ? 0 : w, air = a.rush;
            thread.show = false;
            body.move(0, 4.6f * crouch - 1.4f * rear + .5f * sin(a.time * .08f) + Math.abs(sin(s)) * .8f * a.go, -3.5f * (leap ? 0 : b) + 2 * crouch);
            body.turn(-.42f * rear + .22f * b - .12f * crouch - .35f * air, 0, sin(s) * .05f * a.go);
            head.turn(pitch * .4f, yaw * .6f, 0);
            vault.turn(.05f * sin(a.time * .08f) + .25f * rear - .2f * crouch + .15f * air, sin(s * .5f) * .08f * a.go, 0);
            for (int i = 0; i < 2; i++) fang[i].turn(-.5f * w + .5f * b + .1f * sin(a.time * .4f + i * 2), 0, (i == 0 ? 1 : -1) * .35f * w);
            for (int i = 0; i < 8; i++) {
                int d = i < 4 ? -1 : 1, k = i % 4;
                float p = s + ((k + (i < 4 ? 0 : 1)) % 2) * PI + k * .5f, lift = Math.max(0, cos(p)) * a.go;
                // Now and then one foot feels about on its own.
                float idle = sin(a.time * .021f + i * 1.9f) > .93f ? Math.max(0, sin(a.time * .5f)) * .3f * (1 - a.go) : 0;
                float front = k == 0 ? rear : 0;
                leg[i].turn(0, d * -(sin(p) * .30f * a.go) + d * .5f * air * (k - 1.5f) * -.3f, 0);
                up[i].turn(0, 0, d * -(.42f * lift + idle + .9f * front + .5f * crouch - .55f * air) + d * .5f * (k == 0 && !leap ? b : 0));
                low[i].turn(0, 0, d * (.2f * lift + .55f * crouch - .5f * front - .8f * air));
            }
        }

        @Override
        void arrive(EntityRiftMob e, Anim a, float t) {
            // Down its own thread with its legs drawn in, turning.
            float drop = 1 - out(seg(t, 0, .75f)), open = ease(seg(t, .62f, .85f)), land = sin(seg(t, .75f, 1) * PI);
            thread.show = t < .85f;
            thread.y -= 110 * drop;
            body.move(0, -110 * drop + 3 * land, 0).turn(-.5f * (1 - open), 5 * drop, 0);
            for (int i = 0; i < 8; i++) {
                int d = i < 4 ? -1 : 1;
                up[i].turn(0, 0, d * -.55f * (1 - open));
                low[i].turn(0, 0, d * .95f * (1 - open));
            }
        }

        @Override
        void die(EntityRiftMob e, Anim a, float t) {
            float over = ease(seg(t, .05f, .4f)), curl = ease(seg(t, .3f, .62f)), hop = sin(over * PI);
            body.move(0, 1 * over - 9 * hop, 0).turn(0, .4f * over, PI * over);
            for (int i = 0; i < 8; i++) {
                int d = i < 4 ? -1 : 1;
                float kick = sin(t * 70 + i * 2) * .2f * seg(t, .1f, .3f) * (1 - curl);
                up[i].turn(0, 0, d * -(.5f * curl) + kick);
                low[i].turn(0, 0, d * 1.0f * curl + kick);
            }
        }
    }

    /** One stiff piece. It walks its corners, and when it wants to reach you it falls. */
    static final class Effigy extends MobModel {
        private final Part slab = part("slab"), lower = part("lower"), upper = part("upper"), head = part("head"), dog = part("dog");
        private final Part[] arm = pair("arm");

        Effigy() {
            super(MobKind.GRAVEKNIGHT);
            give = .35f;
        }

        @Override
        void pose(EntityRiftMob e, Anim a, float yaw, float pitch) {
            float s = a.dist * 5, w = a.windup, b = a.blow();
            boolean topple = a.move == 1;
            slab.move(0, -Math.abs(sin(s)) * .9f * a.go, 0).turn(0, cos(s) * .26f * a.go, sin(s) * .10f * a.go);
            head.turn(0, yaw * .45f * (1 - w), 0);
            dog.turn(0, sin(a.time * .02f) > .9f ? .12f * sin(a.time * .6f) : 0, 0);
            if (!topple) {
                slab.turn(-.20f * w + .42f * b, .18f * w - .2f * b, 0).move(0, 0, 2 * w - 5 * b);
                return;
            }
            // Leans back until it could not possibly stay up, and then does not.
            float shake = sin(a.windAge * 1.9f) * .012f * w;
            slab.turn(-.30f * w, shake, shake).move(0, 0, 3 * w);
            for (int i = 0; i < 2; i++) arm[i].turn(0, 0, (i == 0 ? 1 : -1) * -.12f * w);
            float flat = 0;
            if (a.winding || a.strikeAge > 80) flat = 0;
            else if (a.strikeAge < 2.6f) flat = in(a.strikeAge / 2.6f);
            else flat = 1 - ease(seg(a.strikeAge, 30, 46));
            float bounce = a.strikeAge > 2.6f && a.strikeAge < 8 ? sin((a.strikeAge - 2.6f) / 5.4f * PI) * .05f : 0;
            float heave = a.strikeAge > 24 && a.strikeAge < 32 ? Math.abs(sin((a.strikeAge - 24) * .8f)) * .06f : 0;
            slab.turn((PI / 2 - .02f) * flat - bounce * flat - heave, 0, 0).move(0, -7.6f * flat, 0);
        }

        @Override
        void arrive(EntityRiftMob e, Anim a, float t) {
            // Straight up out of the floor, in jerks.
            float k = seg(t, 0, .9f), jerk = k - .035f * sin(k * 44);
            slab.move(0, 44 * (1 - clamp(jerk, 0, 1)), 0).turn(0, sin(t * 60) * .02f * (1 - t), sin(t * 47) * .02f * (1 - t));
        }

        @Override
        void die(EntityRiftMob e, Anim a, float t) {
            // Cracks across the middle. The top goes first and the bottom thinks about it.
            float k = in(seg(t, .02f, .34f)), low = in(seg(t, .26f, .52f));
            upper.turn(-1.62f * k, .15f * k, .12f * k).move(3 * k, 17.6f * k, 9 * k);
            lower.turn(1.50f * low, 0, 0).move(0, -4.6f * low, -4 * low);
            head.turn(-.5f * k, .6f * k, 0).move(0, -2 * sin(k * PI), -3 * k);
            fall(dog, t, .08f, 2.6f, 7, -7, 0, 2.4f, 0);
        }
    }

    /** Glides, because nobody ever told it about legs. Five throats and one breath. */
    static final class Chorister extends MobModel {
        private final Part gown = part("gown"), skirt = part("skirt"), chest = part("chest"), ruff = part("ruff"), pipes = part("pipes"), book = part("book");
        private final Part[] arm = pair("arm"), fore = pair("fore"), leaf = pair("leaf"), pipe = new Part[5];

        Chorister() {
            super(MobKind.CULTIST);
            for (int i = 0; i < 5; i++) pipe[i] = part("pipe" + i);
        }

        @Override
        void pose(EntityRiftMob e, Anim a, float yaw, float pitch) {
            float w = a.windup, float_ = sin(a.time * .07f), sway = sin(a.dist * 2.1f) * a.go;
            gown.move(0, -1.2f + float_ * .7f - 1.6f * w, 0).turn(.12f * a.go, 0, sway * .07f);
            gown.size(1 + .02f * sin(a.time * .11f), 1, 1 + .02f * cos(a.time * .11f));
            skirt.turn(.10f * a.go, 0, -sway * .10f).size(1 + .05f * w, 1, 1 + .05f * w);
            chest.turn(-.10f * w, yaw * .3f, 0).size(1 + .06f * w, 1, 1 + .08f * w);
            ruff.turn(0, yaw * .4f, float_ * .03f).size(1 + .10f * w);
            pipes.turn(pitch * .2f - .08f * w, 0, 0);
            for (int i = 0; i < 5; i++) {
                float hum = .4f * sin(a.time * .09f + i * 1.3f);
                // Each note is sung by its own pipes, outside in.
                int note = a.winding ? (int) (a.windAge / 12) : -1, mine = Math.abs(i - 2) == 2 - Math.min(2, note) ? 1 : 0;
                float sing = note >= 0 && note < 3 && mine == 1 ? Math.max(0, 1 - (a.windAge % 12) / 11) : 0;
                pipe[i].move(0, hum - 4.4f * sing, 0).size(1 + .22f * sing, 1 + .10f * sing, 1 + .22f * sing).turn(0, 0, (i - 2) * .05f * w);
            }
            book.move(0, -2.2f * w + .4f * float_, 0).turn(.1f * w, 0, 0);
            for (int i = 0; i < 2; i++) {
                int d = i == 0 ? -1 : 1;
                arm[i].turn(-.20f * w + .03f * float_, 0, 0);
                leaf[i].turn(0, 0, d * -(.10f * sin(a.time * .3f + i) * w));
            }
        }

        @Override
        void arrive(EntityRiftMob e, Anim a, float t) {
            // An empty gown on the floor, until somebody breathes in.
            float up = ease(seg(t, .1f, .7f));
            gown.size(1.35f - .35f * up, .06f + .94f * up, 1.35f - .35f * up).move(0, 13 * (1 - up), 0);
            book.move(0, 14 * (1 - up), 4 * (1 - up)).turn(-.6f * (1 - up), 0, 0);
            for (int i = 0; i < 5; i++) {
                float k = seg(t, .6f + i * .06f, .72f + i * .06f);
                pipe[i].show = k > 0;
                pipe[i].size(1, Math.max(.05f, k + .25f * sin(k * PI)), 1);
            }
        }

        @Override
        void die(EntityRiftMob e, Anim a, float t) {
            // Out of breath. The pipes drop where they stood.
            float k = ease(seg(t, .04f, .55f));
            gown.size(1 + .45f * k, 1 - .92f * k, 1 + .45f * k).move(0, 13 * k, 0).turn(0, .3f * k, 0);
            float undo = 1 / (1 - .92f * k);
            ruff.move(0, 1 * k, 0);
            pipes.size(1 / (1 + .45f * k), undo, 1 / (1 + .45f * k));
            for (int i = 0; i < 5; i++) {
                float f = in(seg(t, .16f + i * .04f, .46f + i * .04f)), d = i - 2;
                pipe[i].turn((i % 2 == 0 ? 1.5f : -1.45f) * f, 0, d * .5f * f).move(d * 2.6f * f, -1.4f * f, (i % 2 == 0 ? -4 : 4) * f);
            }
            fall(book, t, .06f, 9, 0, -3, .5f, .5f, .2f);
            book.y = Math.max(book.y, 0);
        }
    }
}
