package com.riftfall.client.render;

import com.riftfall.client.render.MobMesh.Part;
import com.riftfall.entity.EntityRiftMob;
import com.riftfall.entity.MobKind;

/** How the first six move: what stood about in the squares, the flats and the food hall, and has since learnt to walk. */
final class Act1Mobs {
    private Act1Mobs() {}

    /** One leg, so it hops: down, off, over and down again, with its arms a moment behind. */
    static final class Meter extends MobModel {
        private final Part body = part("body"), neck = part("neck"), head = part("head"), iris = part("iris"), flag = part("flag");
        private final Part[] arm = pair("arm"), fore = pair("fore"), jaw = pair("jaw");
        private final Leg leg = new Leg(mesh, "", 1, false, false);

        Meter() {
            super(MobKind.HUSK);
        }

        @Override
        void pose(EntityRiftMob e, Anim a, float yaw, float pitch) {
            final float hop = 1.25f, land = .42f;
            float f = frac(a.dist / hop), w = a.windup, b = a.blow(), g = a.go, half = hop * 8 * land;
            boolean floor = f < land;
            float t = floor ? f / land : (f - land) / (1 - land), sink = floor ? sin(t * PI) * 3.4f : 0, air = floor ? 0 : sin(t * PI) * 5;
            float rest = 1 - g, breath = sin(a.time * .09f);
            // Thrown forward off the floor, caught by the next landing.
            float lean = floor ? -.12f + .34f * t : .22f - .34f * t;
            body.move(0, (sink - air) * g + breath * .35f * rest + 2.6f * w - 1.5f * b, -2.5f * b + 1.2f * w);
            body.turn(lean * g - .24f * w + .42f * b + a.jolt * .25f, sin(a.time * .031f) * .12f * rest, sin(a.time * .047f) * .05f * rest - a.turn * .14f);
            leg.stand().by(0, floor ? 0 : -air * g * 1.15f - sin(t * PI) * 1.6f * g, (floor ? -half + 2 * half * t : half - 2 * half * ease(t)) * g);
            leg.toe = floor ? 0 : .7f * (1 - 2 * t) * g;
            leg.set(body);
            neck.turn(-lean * .6f * g + .16f * w - .2f * b, yaw * .5f, sin(a.dist * 5 - .6f) * .05f * g);
            head.turn(pitch * .5f, yaw * .4f, (floor ? -.05f : .05f) * g);
            // The needle goes round a second at a time, except when it has found you.
            float tick = (int) (a.time / 14) * 1.9f, still = 1 - Math.min(1, w * 3);
            iris.move(clamp(yaw * 2.4f + sin(tick) * 1.3f * rest * still, -2, 2), clamp(sin(tick * 1.7f) * .8f * still, -.8f, .8f), 0);
            iris.size(1 + .45f * w, (1 + .25f * w) * (1 - blink(a.time, 90, e.getEntityId() & 7)), 1);
            flag.move(0, 6.4f * (1 - (w > 0 ? spring(a.winding ? a.windAge / 7 : w) : 0)), 0);
            for (int i = 0; i < 2; i++) {
                float d = i == 0 ? -1 : 1, late = (floor ? .30f * t : .5f * (1 - 2 * t)) * g;
                arm[i].turn(late + breath * .05f - .75f * w - .5f * b, 0, d * (-.62f * w + .62f * b - .16f * (floor ? 0 : 1) * g));
                fore[i].turn(-late * .6f + .35f * w - .15f * b, 0, d * (-.55f * w + .75f * b));
                jaw[i].turn(0, 0, d * (-.5f * w + .35f * b + .1f * breath * rest));
            }
        }

        @Override
        void arrive(EntityRiftMob e, Anim a, float t) {
            // Screws itself up out of the ground, pole first, and then puts its arms on.
            float up = 1 - out(seg(t, 0, .72f)), spin = up * 9, out = ease(seg(t, .6f, 1));
            lift(38 * up);
            leg.up.ry += spin;
            body.ry += spin;
            for (int i = 0; i < 2; i++) arm[i].size(.3f + .7f * out).turn(1.1f * (1 - out), 0, 0);
            flag.move(0, -6.4f * sin(seg(t, .72f, 1) * PI), 0);
        }

        @Override
        void die(EntityRiftMob e, Anim a, float t) {
            // Time. The flag goes up, the leg goes, and the post comes down like the pole it was.
            float k = in(seg(t, .16f, .42f)), rock = t > .42f ? sin(seg(t, .42f, .56f) * PI) * .1f : 0, shake = (1 - seg(t, .1f, .2f)) * sin(t * 90) * .06f;
            flag.move(0, -6.4f * spring(seg(t, 0, .12f)), 0);
            body.move(0, 9.4f * k, 0).turn(-.2f * k, 0, 1.5f * k - rock + shake);
            head.turn(0, .5f * k, .25f * seg(t, .42f, .5f));
            leg.up.move(0, 8.6f * k, 0);
            leg.up.rx += -.9f * k;
            leg.low.rx += .9f * k;
            leg.foot.rx -= .2f * k;
            for (int i = 0; i < 2; i++) {
                arm[i].turn(-.6f * k + .5f * seg(t, .42f, .55f), 0, (i == 0 ? 1 : -1) * .5f * k);
                jaw[i].turn(0, 0, (i == 0 ? 1 : -1) * .7f * k);
            }
        }
    }

    /** Waddles, with its lid a beat behind, and when it is empty sits down and is a letterbox. */
    static final class PillarBox extends MobModel {
        private final Part box = part("box"), cap = part("cap"), jaw = part("jaw"), tongue = part("tongue"), eyes = part("eyes");
        private final Part[] eye = pair("eye");
        private final Leg[] leg = {new Leg(mesh, "R", 1, false, false), new Leg(mesh, "L", 1, false, false)};

        PillarBox() {
            super(MobKind.BONE_ARCHER);
            give = .7f;
        }

        @Override
        void pose(EntityRiftMob e, Anim a, float yaw, float pitch) {
            final float stride = 1.15f;
            float s = a.dist / stride * 2 * PI, w = a.windup, b = a.blow(), g = a.go, shut = Math.max(a.down, a.arrive < 1 ? 1 - ease(seg(a.arrive, .7f, 1)) : 0);
            float gulp = a.winding ? Math.max(0, sin(a.windAge * .8f)) * w : 0, breath = sin(a.time * .07f);
            box.move(0, -Math.abs(sin(s)) * 1.3f * g + 6 * shut + 1.6f * w * (1 - b) - .4f * breath * (1 - shut), 1.6f * w + 3.4f * b * (1 - shut));
            box.turn((.10f * g - .14f * w - .30f * b) * (1 - shut) + a.jolt * .2f, cos(s) * .10f * g, sin(s) * .15f * g - a.turn * .12f);
            for (int i = 0; i < 2; i++) {
                leg[i].stand().walk(a.dist, stride, i * .5f, 2.6f, g);
                leg[i].set(box);
                leg[i].up.show = shut < .55f;
            }
            // Lifts its lid to look at you.
            float peek = Math.max(0, sin(a.time * .035f)) * (1 - g) * (1 - shut) * (1 - w);
            cap.move(0, -1.6f * peek - 2.6f * gulp - Math.abs(sin(s - .7f)) * .8f * g - 5 * b * (1 - shut), 0).turn(-.12f * peek - .5f * b * (1 - shut), 0, sin(s - .8f) * .06f * g);
            eyes.move(sin(a.time * .043f) * .8f * (1 - w) + yaw, -.5f * peek, -.6f * w);
            for (int i = 0; i < 2; i++) eye[i].size(1 + .3f * w, Math.max(.12f, (1 - .85f * shut) * (1 - blink(a.time, 80, e.getEntityId() & 3)) * (1 + .3f * w)), 1);
            jaw.turn((.05f + .10f * Math.abs(sin(s)) * g + .03f * breath) * (1 - shut) + (.95f * w + .1f * gulp + .85f * b) * (1 - shut), 0, 0);
            tongue.turn(-.5f + .4f * w + 1.7f * b * (1 - shut) + .12f * sin(a.time * .13f), 0, .1f * sin(a.time * .09f)).size(1, .75f + .25f * w + .5f * b, 1);
        }

        @Override
        void arrive(EntityRiftMob e, Anim a, float t) {
            // There has always been a letterbox here. Then it stands up.
            float up = 1 - out(seg(t, 0, .55f));
            box.move(0, 36 * up - 2 * sin(seg(t, .55f, .66f) * PI), 0).turn(0, 0, .05f * sin(t * 50) * up);
            cap.move(0, -5 * sin(seg(t, .72f, .95f) * PI), 0);
        }

        @Override
        void die(EntityRiftMob e, Anim a, float t) {
            // Overfull. The lid goes up on a column of post, and the rest of it goes over backwards.
            float swell = sin(seg(t, 0, .14f) * PI * .5f), k = in(seg(t, .16f, .44f)), rock = t > .44f ? sin(seg(t, .44f, .58f) * PI) * .09f : 0;
            float fly = seg(t, .12f, .62f), land = seg(t, .62f, .74f);
            box.size(1 + .14f * swell * (1 - k), 1, 1 + .14f * swell * (1 - k)).turn(-1.52f * k + rock, 0, .05f * sin(t * 80) * (1 - k)).move(0, -4.4f * k, 3 * k);
            jaw.turn(.5f * swell + .7f * k, 0, 0);
            cap.move(6 * fly, -34 * sin(Math.min(1, fly) * PI * .92f) * (1 - k * .4f), -8 * fly).turn(7 * fly, 0, 3 * fly - .3f * land);
            tongue.turn(1.6f * k, 0, .6f * k);
            for (int i = 0; i < 2; i++) {
                leg[i].up.show = t < .8f;
                leg[i].up.move(0, -.6f * k, 1.5f * k);
                leg[i].up.rx += (-1.5f + .3f * sin(t * 30 + i * 2) * (1 - seg(t, .4f, .8f))) * k;
            }
        }
    }

    /** Hangs in the air, leans the way it is going, and smiles. */
    static final class Balloon extends MobModel {
        private final Part sack = part("sack"), knot = part("knot"), grin = part("grin"), tag = part("tag");
        private final Part[] eye = pair("eye"), cord = new Part[4], sepal = new Part[6];

        Balloon() {
            super(MobKind.BLASTLING);
            give = 2.4f;
            for (int i = 0; i < 4; i++) cord[i] = part("cord" + i);
            for (int i = 0; i < 6; i++) sepal[i] = part("sepal" + i);
        }

        @Override
        void pose(EntityRiftMob e, Anim a, float yaw, float pitch) {
            float w = a.windup, bob = sin(a.time * .075f), breathe = .03f * sin(a.time * .13f);
            sack.move(sin(a.time * .031f) * .9f, bob * 2 - 1.5f * a.go - 2.5f * w, 0).turn(.24f * a.go - .10f * w - a.jolt * .7f, sin(a.time * .027f) * .18f * (1 - w), .09f * sin(a.time * .05f) - a.turn * .3f);
            // Fills in gulps, and the last one is one too many.
            float gulp = w <= 0 ? 0 : w * .34f + .06f * sin(a.windAge * .95f) * w;
            sack.size(1 + breathe + gulp, 1 - breathe + gulp * .75f, 1 + breathe + gulp);
            float wide = seg(w, .08f, .6f);
            grin.show = wide > 0;
            grin.size(.5f + .55f * wide, .15f + .95f * wide, 1);
            for (int i = 0; i < 2; i++) eye[i].size(1 + .2f * w, (1 + .5f * w) * (1 - .9f * blink(a.time, 70, i == 0 || (e.getEntityId() & 1) == 0 ? 0 : 1) * (1 - w)), 1);
            for (int i = 0; i < 6; i++) sepal[i].turn(.10f * sin(a.time * .09f + i) + .3f * a.go + .5f * w, 0, 0);
            knot.turn(-.2f * a.go, 0, .1f * sin(a.time * .05f - 1)).size(1 - .2f * w, 1, 1 - .2f * w);
            // The string finds out later than the rest of it.
            for (int i = 0; i < 4; i++)
                cord[i].turn(.20f * a.go + a.jolt * (.5f + .25f * i) + .10f * sin(a.time * .1f - i * .9f), 0, .12f * sin(a.time * .083f - i * .8f) + a.turn * .16f);
            tag.turn(.1f * bob, a.time * .06f, 0).size(1 + .12f * Math.max(0, sin(a.time * .2f)) * (.4f + w));
        }

        @Override
        void arrive(EntityRiftMob e, Anim a, float t) {
            // Somebody is blowing it up. It takes three breaths.
            float up = 1 - ease(seg(t, 0, .8f)), fill = .18f + .82f * (seg(t, .05f, .3f) + seg(t, .38f, .6f) + seg(t, .68f, .92f)) / 3;
            sack.move(0, 14 * up, 0).size(fill, .4f + .6f * fill, fill).turn(1.1f * (1 - fill), 0, .3f * sin(t * 30) * (1 - fill));
        }

        @Override
        void die(EntityRiftMob e, Anim a, float t) {
            if (a.burst) {
                // Gone.
                sack.size(1 + seg(t, 0, .06f) * .5f);
                sack.show = t < .06f;
                return;
            }
            // Somebody else let the air out: round the room and down.
            float left = 1 - ease(seg(t, 0, .7f)), fly = seg(t, 0, .7f) * (1 - seg(t, .7f, .85f));
            sack.size(.35f + .65f * left, .12f + .88f * left, .35f + .65f * left);
            sack.move(sin(t * 26) * 13 * fly, -(sin(fly * PI) * 14) + 17.4f * in(seg(t, .4f, .8f)), cos(t * 26) * 13 * fly - 13 * fly);
            sack.turn(sin(t * 40) * .8f * fly, t * 22 * (1 - seg(t, .6f, .8f)), sin(t * 31) * .9f * fly);
            for (Part c : cord) c.turn(.35f * sin(t * 60) * fly, 0, .4f * seg(t, .5f, .8f));
        }
    }

    /** Scuttles open and leaps shut. The awning is carried by the legs, so whatever they do it does. */
    static final class Parasol extends MobModel {
        private final Part body = part("body"), bulb = part("bulb"), head = part("head");
        private final Part[] fang = pair("fang"), hem = new Part[8];
        private final Leg[] leg = new Leg[8];

        Parasol() {
            super(MobKind.WEAVER);
            for (int i = 0; i < 8; i++) {
                leg[i] = new Leg(mesh, "" + i, 1, true, true);
                hem[i] = part("hem" + i);
            }
        }

        @Override
        void pose(EntityRiftMob e, Anim a, float yaw, float pitch) {
            boolean leap = a.move == 2;
            float w = a.windup, b = leap ? 0 : a.blow(), g = a.go * (1 - a.rush), rear = leap ? 0 : w, s = a.dist * 7;
            // Sinks, then goes up on its toes and shuts: that is the warning, and it can be seen from anywhere.
            float dip = leap ? sin(seg(w, 0, .5f) * PI) : 0, shut = leap ? ease(seg(w, .35f, 1)) * (1 - a.rush) : 0;
            // In the air it is a spear for the first half and a lid for the second.
            float spear = a.rush * (1 - ease(seg(a.rushAge, 4, 8))), open = a.rush * ease(seg(a.rushAge, 4, 8));
            float pump = sin(a.time * .08f) * (1 - g);
            body.move(0, 4.5f * dip - 5.5f * shut - 1.6f * rear + .6f * pump - Math.abs(sin(s)) * .9f * g, 2 * rear - 5 * b);
            body.turn(-.36f * rear + .30f * b + .10f * g, 0, sin(s * .5f) * .06f * g - a.turn * .12f);
            bulb.turn(a.jolt * .8f + .1f * sin(a.time * .06f), 0, .1f * sin(a.time * .045f)).move(0, 1.4f * shut, 0);
            head.turn(pitch * .4f - .2f * w, yaw * .7f, 0);
            for (int i = 0; i < 2; i++) fang[i].turn(-.6f * w + .5f * b + .14f * Math.max(0, sin(a.time * .3f + i)), 0, (i == 0 ? 1 : -1) * .35f * w);
            for (int i = 0; i < 8; i++) {
                Leg l = leg[i].stand();
                l.walk(a.dist, .8f, (i % 2) * .5f + (i / 2 % 2) * .06f, 3.2f, g);
                boolean front = i == 0 || i == 7;
                float tap = Math.max(0, sin(a.time * .05f + i * 2.4f) - .9f) * 10 * (1 - g) * (1 - w);
                l.by(0, -1.4f * tap, 0);
                float in = .72f * shut;
                l.by(-l.up.atX() * 5.2f * in, 0, -l.up.atZ() * 5.2f * in);
                if (a.rush > .02f) l.free(a.rush, -.16f * spear - 1.72f * open, .12f * spear + .75f * open, 0);
                else if (front && (rear > 0 || b > 0)) l.free(Math.max(rear, b), -2.15f + 1.0f * b, -.5f + .7f * b, 0);
                l.set(body);
                hem[i].turn(.12f * sin(a.time * .11f + i * 1.9f) + .25f * g * sin(s + i) + .5f * open - .3f * a.jolt, 0, 0);
            }
        }

        @Override
        void arrive(EntityRiftMob e, Anim a, float t) {
            // Comes down like a dropped spear, stands there quivering, and opens.
            float down = in(seg(t, 0, .34f)), shut = 1 - spring(seg(t, .62f, 1));
            body.move(0, -90 * (1 - down) - 5.5f * shut, 0).turn(0, 0, .12f * sin(t * 70) * seg(t, .34f, .36f) * (1 - seg(t, .36f, .62f)));
            for (Leg l : leg) {
                l.free(Math.max(0, shut) * .999f + (t < .62f ? .001f : 0), -.14f, .12f, 0);
                l.set(body);
            }
        }

        @Override
        void die(EntityRiftMob e, Anim a, float t) {
            // Blown inside out.
            float flip = spring(seg(t, .02f, .2f)), k = in(seg(t, .16f, .44f)), rock = sin(seg(t, .44f, .6f) * PI) * .15f;
            body.move(0, 8.5f * k - 6 * sin(seg(t, 0, .3f) * PI), 0).turn(.2f * k, 1.4f * t, 1.15f * k - rock);
            for (int i = 0; i < 8; i++) {
                leg[i].free(1, -1.35f - 1.05f * flip + .12f * sin(t * 40 + i * 2) * (1 - k), .3f - .9f * k * (i % 3 * .4f), 0);
                leg[i].set(body);
            }
            bulb.size(1 - .4f * seg(t, .3f, .8f));
        }
    }

    /** Walks on its fists: both arms out, then it drags the rest of itself through. */
    static final class Vending extends MobModel {
        private final Part box = part("box"), eyes = part("eyes"), shelf = part("shelf"), flap = part("flap");
        private final Leg[] arm = {new Leg(mesh, "R", -1, false, false), new Leg(mesh, "L", -1, false, false)};

        Vending() {
            super(MobKind.GRAVEKNIGHT);
            give = .35f;
        }

        @Override
        void pose(EntityRiftMob e, Anim a, float yaw, float pitch) {
            final float stride = 1.9f;
            boolean topple = a.move == 1;
            float w = a.windup, b = a.blow(), g = a.go, f = frac(a.dist / stride), fell = Math.max(topple ? b : 0, a.down), punch = topple ? 0 : b;
            boolean hauling = f < .55f;
            float t = hauling ? f / .55f : (f - .55f) / .45f, lift = hauling ? sin(t * PI) * 3.6f : 0, breath = sin(a.time * .055f);
            // Its weight is somewhere, always: on the arms while it swings through, on its base while they reach.
            float along = hauling ? 5.5f - 11 * ease(t) : -5.5f + 11 * t, thump = hauling ? 0 : sin(seg(t, 0, .3f) * PI);
            float teeter = topple && w > .3f ? sin(a.windAge * .55f) * .06f * w : 0;
            box.move(0, (-lift + .5f * thump) * g - .4f * breath * (1 - g) - 5.2f * fell, along * g + (topple ? 3 * w : 0) - 2 * punch);
            box.turn((hauling ? -.14f + .30f * t : .16f - .30f * t) * g * .8f - (topple ? .30f * w + teeter : -.06f * w) + 1.62f * fell + (a.down > .5f ? .05f * Math.max(0, sin(a.downAge * .5f)) * seg(a.downAge, 24, 34) : 0),
                    topple ? 0 : .35f * w - .5f * punch, sin(a.dist / stride * PI) * .05f * g + sin(a.time * .04f) * .012f - a.turn * .05f);
            for (int i = 0; i < 2; i++) {
                float d = i == 0 ? -1 : 1;
                Leg l = arm[i].stand();
                // Planted while the body passes, then over and down in front.
                l.by(0, hauling ? 0 : -sin(t * PI) * 4.5f * g, (hauling ? -8.4f + 16.8f * t : 8.4f - 16.8f * ease(t)) * g - 2 + d * 1.2f * g);
                l.toe = hauling ? 0 : sin(t * PI) * .8f * g;
                if (topple && w > 0) l.free(ease(w) * (1 - fell), -2.75f, -.35f, d * -.30f);
                if (fell > .01f) l.free(fell, -1.75f + .28f * sin(a.downAge * .3f) * seg(a.downAge, 20, 30), -.2f, d * -.5f);
                if (!topple && i == 0 && (w > 0 || b > 0)) l.free(Math.max(w, b), .75f * w * (1 - b) - 1.75f * b, -1.25f * (1 - b) - .1f, .5f * w * (1 - b) - .25f * b);
                l.set(box);
            }
            eyes.show = blink(a.time, 64, e.getEntityId() & 7) < .5f;
            eyes.move(clamp(yaw * 1.4f, -1, 1), 0, 0);
            // The light goes for a moment before it does. Regulars know to stand back.
            shelf.show = !(w > .1f && (int) (a.windAge * .7f) % 4 == 0) && !((int) (a.time * .5f) % 71 == 0);
            flap.turn(.12f * Math.max(0, sin(a.time * .21f)) * Math.max(0, sin(a.time * .05f)) + .5f * w + .6f * b + .3f * thump * g, 0, 0);
        }

        @Override
        void arrive(EntityRiftMob e, Anim a, float t) {
            // Delivered from above. The floor is where it always ends up.
            float down = in(seg(t, 0, .4f)), rock = sin(seg(t, .4f, .62f) * PI * 2) * .10f * (1 - seg(t, .4f, .62f)), arms = ease(seg(t, .55f, 1));
            box.move(0, -110 * (1 - down), 0).turn(rock, 0, rock * .6f);
            for (int i = 0; i < 2; i++) {
                arm[i].free(1 - arms, -.05f - .5f * sin(seg(t, .5f, .7f) * PI), -.2f, 0);
                arm[i].set(box);
            }
            eyes.show = t > .8f;
            shelf.show = t > .62f && (t > .8f || (int) (t * 60) % 3 != 0);
        }

        @Override
        void die(EntityRiftMob e, Anim a, float t) {
            // The lights go, it thinks about it, and then it does the thing it is best at, the other way.
            float k = in(seg(t, .2f, .46f)), rock = sin(seg(t, .46f, .58f) * PI) * .06f;
            box.move(0, -4.6f * k, 0).turn(-1.57f * k + rock + .05f * sin(t * 40) * (1 - k), 0, .06f * k);
            shelf.show = t < .5f && (int) (t * 70) % 4 != 0;
            eyes.show = t < .2f;
            flap.turn(.9f * k, 0, 0);
            for (int i = 0; i < 2; i++) {
                float d = i == 0 ? -1 : 1;
                arm[i].free(seg(t, .1f, .3f), -1.5f * k - .8f * sin(seg(t, .2f, .5f) * PI), -.2f, d * -(.3f + .7f * k));
                arm[i].set(box);
            }
        }
    }

    /** Stands very straight and is carried along by its roots. */
    static final class Crossing extends MobModel {
        private final Part stem = part("stem"), mid = part("mid"), head = part("head"), knob = part("knob");
        private final Part[] root = new Part[8], tip = new Part[8], lamp = new Part[3];
        private final Part[][] fold = new Part[3][5];

        Crossing() {
            super(MobKind.CULTIST);
            give = 1.3f;
            for (int i = 0; i < 8; i++) {
                root[i] = part("root" + i);
                tip[i] = part("tip" + i);
            }
            for (int i = 0; i < 3; i++) {
                lamp[i] = part("lamp" + i);
                for (int k = 0; k < 5; k++) fold[i][k] = part("fold" + i + k);
            }
        }

        @Override
        void pose(EntityRiftMob e, Anim a, float yaw, float pitch) {
            float w = a.windup, g = a.go, t = a.time, s = a.dist * 4.4f, knock = 0;
            int at = -1;
            float since = 99;
            // Red, amber, green. Each one is a place on the floor.
            if (a.winding) {
                at = a.windAge < 1 ? -1 : Math.min(2, (int) ((a.windAge - 1) / 12));
                since = a.windAge - 1 - at * 12;
                knock = at < 0 ? 0 : sin(seg(since, 0, 7) * PI);
            }
            for (int i = 0; i < 8; i++) {
                float p = s - i * PI / 4, idle = .10f * sin(t * .06f + i * 2.1f);
                root[i].turn(.34f * sin(p) * g + idle - .10f * w, .30f * cos(p) * g, 0);
                tip[i].turn(-.45f * Math.max(0, cos(p)) * g - idle * .8f + .2f * w, 0, 0);
            }
            float sway = sin(t * .045f);
            stem.move(0, -.8f * w, 0).turn(.10f * g - a.jolt * .8f - .05f * w, 0, .035f * sway - a.turn * .10f);
            mid.turn(-a.jolt * .5f + .05f * sin(t * .045f - .7f) + .20f * knock, yaw * .4f, .05f * sin(t * .045f - .7f));
            head.turn(pitch * .4f + .16f * knock - .08f * w, yaw * .5f, .06f * sin(t * .045f - 1.3f));
            knob.move(0, 0, .8f * knock);
            // At rest it minds the crossing by itself, one lamp at a time.
            int turn = (int) (t / 46) % 3;
            for (int i = 0; i < 3; i++) {
                boolean on = a.winding ? i <= at : i == turn;
                float open = a.winding ? i < at ? .8f : i == at ? spring(since / 6) : 0 : on ? ease(seg(t % 46, 0, 8)) * (1 - ease(seg(t % 46, 38, 46))) * .45f : 0;
                float pop = i == at ? 1 + .5f * knock : 1;
                lamp[i].size(pop * (.8f + .3f * open), pop * (.8f + .3f * open), 1 + .4f * knock * (i == at ? 1 : 0));
                for (int k = 0; k < 5; k++) fold[i][k].turn(.75f - 1.45f * open + .05f * sin(t * .1f + k), 0, 0);
            }
        }

        @Override
        void arrive(EntityRiftMob e, Anim a, float t) {
            // Grown, not built, and in a hurry.
            float up = spring(seg(t, .1f, .7f)), out = ease(seg(t, .6f, .95f));
            stem.move(0, 8 * (1 - seg(t, 0, .3f)), 0).size(.5f + .5f * up, up, .5f + .5f * up).turn(0, 5 * (1 - ease(seg(t, .1f, .8f))), 0);
            head.size(.25f + .75f * out);
            for (int i = 0; i < 8; i++) root[i].size(ease(seg(t, 0, .3f + .04f * i)));
        }

        @Override
        void die(EntityRiftMob e, Anim a, float t) {
            // Goes out from the top down, and then has nothing to stand up for.
            for (int i = 0; i < 3; i++) {
                lamp[i].size(Math.max(.01f, 1 - seg(t, .08f + .1f * i, .12f + .1f * i)));
                for (Part f : fold[i]) f.turn(.7f * seg(t, .08f + .1f * i, .2f + .1f * i), 0, 0);
            }
            float k = in(seg(t, .30f, .62f)), droop = ease(seg(t, .12f, .5f));
            stem.turn(.95f * k, .3f * k, .2f * k).move(0, 3 * k, 0);
            mid.turn(.35f * droop + .2f * k, 0, 0);
            head.turn(.9f * droop - .5f * k, 0, .3f * k);
            for (int i = 0; i < 8; i++) {
                root[i].turn(-.5f * droop, 0, 0);
                tip[i].turn(-1.1f * droop, 0, 0);
            }
        }
    }
}
