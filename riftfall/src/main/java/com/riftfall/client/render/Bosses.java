package com.riftfall.client.render;

import com.riftfall.client.render.MobMesh.Part;
import com.riftfall.entity.EntityRiftMob;
import com.riftfall.entity.MobKind;

/**
 * The three who keep the tower, and the cracked bells. Move numbers are BossBrain's: 1 to 5, in the order it lists them.
 * A boss lands several blows in one attack, so it strikes again each time one of its marks does, see WorldFx.
 */
final class Bosses {
    private Bosses() {}

    private static float mix(float idle, float raised, float struck, Anim a, float blow) {
        return Anim.pose(idle, raised, struck, a.windup, blow);
    }

    /** The Sexton: slow, tall, and never lets the spade out of his hand. */
    static final class Sexton extends MobModel {
        private static final int FLAPS = 7;
        private final Part body = part("body"), torso = part("torso"), chest = part("chest"), neck = part("neck"), head = part("head"), clapper = part("clapper"),
                armR = part("armR"), foreR = part("foreR"), armL = part("armL"), foreL = part("foreL"), spade = part("spade"), tail = part("tail");
        private final Part[] leg = pair("leg"), shin = pair("shin"), flap = new Part[FLAPS], hem = new Part[FLAPS];

        Sexton() {
            super(MobKind.GRAVEWARDEN);
            give = .25f;
            for (int i = 0; i < FLAPS; i++) {
                flap[i] = part("flap" + i);
                hem[i] = part("hem" + i);
            }
        }

        @Override
        void pose(EntityRiftMob e, Anim a, float yaw, float pitch) {
            boolean ring = a.move >= 4, leap = a.move == 2, dig = a.move == 3;
            float t = a.time, blow = a.blow(), w = a.windup, breath = sin(t * .05f), walk = a.dist * 2, stride = cos(walk) * a.go;
            float crouch = leap ? w * (1 - blow) : 0;
            float tx, cx, armX, armZ, foreX, spadeX, turn;
            if (dig) {
                // Both feet planted and the blade straight down into the floor.
                tx = mix(.18f + breath * .015f, -.05f, .55f, a, blow);
                cx = mix(.36f + breath * .025f, .05f, .5f, a, blow);
                armX = mix(-.02f, -2.1f, -1.0f, a, blow);
                armZ = mix(.14f, -.25f, -.3f, a, blow);
                foreX = mix(-1.12f, -1.3f, -.35f, a, blow);
                spadeX = 0;
                turn = 0;
            } else if (ring) {
                // Lets the bell do it.
                float swing = sin(t * .55f) * w;
                tx = .18f + .12f * swing - .1f * w;
                cx = .36f + .16f * swing - .2f * w;
                armX = mix(-.02f, -.45f, -.6f, a, blow);
                armZ = mix(.14f, .5f, .4f, a, blow);
                foreX = -1.12f + .3f * w;
                spadeX = 0;
                turn = 0;
            } else {
                tx = mix(.18f + breath * .015f, -.12f, .5f, a, blow);
                cx = mix(.36f + breath * .025f, .02f, .55f, a, blow);
                armX = mix(-.02f + stride * .1f + breath * .02f, leap ? -3 : -2.4f, -1.15f, a, blow);
                armZ = mix(.14f, leap ? 0 : .7f, leap ? 0 : -.7f, a, blow);
                foreX = mix(-1.12f - stride * .15f, -.5f, -.15f, a, blow);
                spadeX = mix(0, -.35f, .25f, a, blow);
                turn = leap ? 0 : mix(0, .75f, -.65f, a, blow);
            }
            float lean = tx + cx;
            body.move(0, Math.abs(stride) * 1.2f + 2.5f * blow + 7 * crouch, 0).turn(0, turn, 0);
            torso.turn(tx + .25f * crouch, 0, 0);
            chest.turn(cx, 0, stride * .05f);
            float nx = mix(.5f - breath * .03f, .35f, .7f, a, ring ? 0 : blow);
            neck.turn(nx, 0, 0);
            head.turn(-(lean + nx) + .12f + pitch * .5f + .25f * blow + (ring ? .9f * sin(t * .55f) * w : 0), clamp(yaw - turn * .7f, -.9f, .9f), stride * .08f);
            clapper.turn(.1f * breath + sin(walk * 2) * a.go * .3f + .3f * w - .35f * blow - (ring ? 1.1f * sin(t * .55f - .7f) * w : 0), 0, sin(walk - .7f) * a.go * .35f + sin(t * 1.4f) * .32f * blow);
            armR.turn(armX, 0, armZ);
            foreR.turn(foreX, 0, 0);
            // At rest the spade stands upright whatever the arm does.
            float hang = -(lean + armX + foreX);
            spade.turn(dig || ring ? hang : mix(hang, spadeX, .25f, a, blow), 0, dig || ring ? -armZ : 0);
            armL.turn(dig ? mix(-.5f, -1.9f, -1.1f, a, blow) : mix(-.5f - stride * .5f - breath * .03f, ring ? -1.2f : .3f, ring ? -1 : .5f, a, blow), 0, dig ? .35f * w : mix(-.12f, -.6f, -.35f, a, blow));
            foreL.turn(mix(-.7f, ring ? -1.5f : -.9f, -.2f, a, blow), 0, 0);
            tail.turn(-lean + sin(t * .07f) * .06f + a.go * .3f, 0, cos(t * .05f) * .06f - stride * .15f);
            for (int i = 0; i < FLAPS; i++) {
                float sway = sin(t * .06f + i * 1.7f) * .03f, kick = Math.max(0, cos(walk + (i < 4 ? 0 : PI))) * a.go;
                flap[i].turn(.10f + kick * .3f + sway + .16f * blow + .25f * crouch, 0, 0);
                hem[i].turn(-.05f + kick * .12f + sway * 2 + .1f * blow, 0, 0);
            }
            for (int i = 0; i < 2; i++) {
                float d = i == 0 ? 1 : -1;
                leg[i].turn(d * (stride * .7f - .3f * blow) - .7f * crouch, 0, 0).move(0, 5 * crouch, -2 * crouch);
                shin[i].turn(Math.max(0, d * sin(walk)) * a.go * .8f + (i == 0 ? .3f * blow : 0) + 1.2f * crouch, 0, 0);
            }
        }

        @Override
        void arrive(EntityRiftMob e, Anim a, float t) {
            // Sits up out of the floor as though somebody had called him, which somebody has.
            float up = 1 - ease(seg(t, .1f, .8f)), reach = 1 - ease(seg(t, .55f, .95f));
            lift(72 * up);
            torso.turn(.5f * reach, 0, .05f * sin(t * 30) * (1 - t));
            armR.turn(-1.6f * reach, 0, 0);
            armL.turn(-1.5f * reach, 0, 0);
            head.turn(-.4f * reach, 0, sin(t * 24) * .14f * (1 - t));
            clapper.turn(sin(t * 24 - .6f) * .5f * (1 - t), 0, 0);
        }

        @Override
        void die(EntityRiftMob e, Anim a, float t) {
            // Goes back to being ground. The bell is the last to know.
            float knees = in(seg(t, .04f, .2f)), k = ease(seg(t, .18f, .55f)), drop = seg(t, .34f, .52f), low = 1 - .55f * k;
            body.move(0, 12 * knees + 11 * k, 2 * k).turn(.15f * k, 0, 0);
            torso.turn(.5f * k, 0, .12f * k).size(1 + .35f * k, low, 1 + .5f * k);
            chest.turn(.35f * k, 0, 0);
            neck.move(0, 9 * k, 0);
            armR.turn(.6f * k, 0, -.8f * k).move(0, 5 * k, 0);
            armL.turn(.5f * k, 0, .9f * k).move(0, 5 * k, 0);
            spade.turn(1.2f * k, 0, 0);
            fall(head, t, .34f, 10 * k, 5, -10, .9f, .8f, .9f);
            head.size(1 / (1 + .35f * k), 1 / low, 1 / (1 + .5f * k));
            clapper.turn(0, 0, sin(t * 40) * .5f * drop * (1 - seg(t, .55f, .8f)));
            for (int i = 0; i < FLAPS; i++) {
                flap[i].turn(-1.15f * k, 0, 0);
                hem[i].turn(-.2f * k, 0, 0);
            }
            for (int i = 0; i < 2; i++) {
                leg[i].turn(-1.35f * knees, 0, (i == 0 ? 1 : -1) * .2f * knees).move(0, 12 * knees + 6 * k, 0);
                shin[i].turn(2.3f * knees, 0, 0);
            }
        }
    }

    /** The Founder: the mould does the walking and he holds on to the rim of it. */
    static final class Founder extends MobModel {
        private static final float RADIUS_OPEN = 1.6f;
        private final Part mould = part("mould"), crane = part("crane"), jib = part("jib"), boom = part("boom"), ladle = part("ladle"), melt = part("melt"), spill = part("spill"), pool = part("pool");
        private final Part[] leg = new Part[3], thigh = new Part[3], shin = new Part[3], half = new Part[6];

        Founder() {
            super(MobKind.FORGEMASTER);
            give = .15f;
            for (int i = 0; i < 3; i++) {
                leg[i] = part("leg" + i);
                thigh[i] = part("thigh" + i);
                shin[i] = part("shin" + i);
                half[i * 2] = part("half" + i + "R");
                half[i * 2 + 1] = part("half" + i + "L");
            }
        }

        /** Parts the two halves of the front, more towards the bottom. */
        private void open(float wide) {
            for (int i = 0; i < half.length; i++) {
                float d = i % 2 == 0 ? -1 : 1, k = wide * (.7f + .25f * (i / 2));
                half[i].move(d * k, 0, -.16f * k).turn(0, -d * k * .07f, 0);
            }
        }

        @Override
        void pose(EntityRiftMob e, Anim a, float yaw, float pitch) {
            boolean slam = a.move == 1, cross = a.move == 3, stoke = a.move >= 4;
            float t = a.time, blow = a.blow(), w = a.windup, breath = sin(t * .045f), walk = a.dist * 2, rock = sin(walk) * a.go;
            float shake = sin(t * 1.3f) * w, heave = slam ? w * (1 - blow) : 0, mx, jx, bx, tip;
            pool.show = false;
            if (slam) mx = mix(breath * .012f, -.34f, .30f, a, blow);
            else if (stoke) mx = breath * .012f + .10f * sin(t * .5f) * w;
            else mx = mix(breath * .012f, -.14f, .26f, a, blow);
            mx += cos(walk * 2) * a.go * .04f;
            float mz = rock * .11f + shake * (stoke ? .05f : .02f);
            float my = breath * .4f - Math.abs(rock) * 1.5f + (slam ? 9 : 2) * blow - 7 * heave;
            mould.move(0, my, 0).turn(mx, 0, mz);
            float hurt = 1 - health(e);
            open(hurt * .55f + (hurt >= .5f ? 1.2f + .15f * sin(t * .12f) : 0) + (cross ? 1.2f * w : .4f * w) + .8f * blow);

            crane.turn(0, (cross ? .25f + .35f * w : mix(-.25f + sin(t * .03f) * .12f, -.9f, .2f, a, blow)) - yaw * .3f, 0);
            jx = slam ? mix(-.3f + breath * .03f, -.9f, .25f, a, blow) : mix(-.3f + breath * .03f, -1, .1f, a, blow);
            bx = mix(.55f, .3f, .35f, a, blow);
            tip = a.move == 2 ? mix(0, -.35f, 1.25f, a, blow) : cross ? 1.1f * Math.max(w, blow) : 0;
            jib.turn(jx, 0, 0);
            boom.turn(bx, 0, 0);
            ladle.turn(-(mx + jx + bx) + tip + rock * .25f, 0, -mz + sin(t * .06f) * .08f + rock * .2f);
            melt.size(1 + .04f * sin(t * .2f), 1, 1 + .04f * cos(t * .23f)).move(0, sin(t * .15f) * .25f, 0);
            spill.show = tip > .7f;
            spill.turn(-tip, 0, 0).size(1 + .1f * sin(t * 1.5f), 1, 1);

            for (int i = 0; i < 3; i++) {
                float p = walk + i * 2 * PI / 3, lift = Math.max(0, sin(p)) * a.go;
                // The feet stay where they are whatever the rest of him does.
                float dip = clamp(my / 12, -.7f, .8f);
                leg[i].move(0, my * .8f, 0).turn(0, cos(p) * a.go * .28f * (i == 1 ? 1 : -1), 0);
                thigh[i].turn(-.5f - lift * .45f - dip * .55f, 0, 0);
                shin[i].turn(.32f + lift * .2f + dip * .45f, 0, 0);
            }
        }

        @Override
        void arrive(EntityRiftMob e, Anim a, float t) {
            // A mould standing on the floor, like the others. Then it stands up.
            float down = 1 - ease(seg(t, .35f, .85f)), knock = t < .4f ? Math.abs(sin(t * 32)) * .06f : 0;
            mould.move(0, 15 * down, 0).turn(0, 0, knock);
            for (int i = 0; i < 3; i++) {
                leg[i].move(0, 15 * down, 0);
                thigh[i].turn(-.55f * down, 0, 0);
                shin[i].turn(1.25f * down, 0, 0);
            }
            jib.turn(.35f * down, 0, 0);
            ladle.turn(-.35f * down, 0, 0);
        }

        @Override
        void die(EntityRiftMob e, Anim a, float t) {
            // The hoops go, the front opens, and he runs out across the floor.
            float burst = out(seg(t, .06f, .3f)), sink = in(seg(t, .22f, .5f)), spread = out(seg(t, .16f, .6f)), cool = seg(t, .7f, 1);
            pool.show = t > .16f;
            pool.size(spread * (1 - .5f * cool), 1, spread * (1 - .5f * cool));
            open(RADIUS_OPEN * 5 * burst);
            mould.move(0, 15.5f * sink, 0).turn(.12f * sink, 0, .18f * sink + sin(t * 60) * .02f * (1 - sink));
            for (int i = 0; i < 3; i++) {
                leg[i].move(0, 14 * sink, 0);
                thigh[i].turn(.35f * sink, 0, (i - 1) * .3f * sink);
                shin[i].turn(-1.1f * sink, 0, 0);
            }
            crane.turn(0, .6f * sink, 0);
            jib.turn(1.0f * in(seg(t, .3f, .55f)), 0, 0);
            ladle.turn(-.5f * sink, 0, .6f * sink);
            melt.show = t < .4f;
        }
    }

    /** The Tongue: everything it does is a swing, or the moment before one. */
    static final class Tongue extends MobModel {
        private static final int LONG = 7, SHORT = 5;
        private final Part line = part("line"), swing = part("swing"), eye = part("eye"), lids = part("lids"), struckN = part("struckN"), struckS = part("struckS");
        private final Part[] armR = new Part[LONG], armL = new Part[SHORT];

        Tongue() {
            super(MobKind.SOVEREIGN);
            give = .2f;
            for (int i = 0; i < LONG; i++) armR[i] = part("armR" + i);
            for (int i = 0; i < SHORT; i++) armL[i] = part("armL" + i);
        }

        @Override
        void pose(EntityRiftMob e, Anim a, float yaw, float pitch) {
            boolean spin = a.move == 2 || a.move == 3, still = a.move == 4;
            float t = a.time, blow = a.blow(), w = a.windup, travel = sin(a.dist * 1.6f) * a.go, idle = sin(t * .06f) * .05f + travel * .32f;
            float sx = spin ? idle * (1 - w) + .10f * w : still ? mix(idle, 0, 0, a, blow) : mix(idle, .55f, -.65f, a, blow);
            float sy = -2 * w + sin(t * .06f) * .8f - (still ? 26 * w * (1 - blow) : 0);
            float turn = sin(t * .025f) * .12f + (spin ? (a.move == 2 ? .55f : .22f) * a.windAge * w : w * .25f);
            float sz = cos(t * .043f) * .035f + cos(a.dist * 1.6f) * a.go * .08f + (spin ? .12f * sin(t * .3f) * w : 0);
            swing.move(0, sy, 0).turn(sx, turn, sz);
            line.move(0, sy, 0).turn(sx * .16f, turn * .3f, sz * .16f);
            // Narrows before it hits anything, and blinks when nothing is happening.
            float shut = Math.max(.55f * w * (1 - blow), Math.max(0, sin(t * .037f) * 30 - 29));
            lids.size(1, 1 - .55f * shut, 1);
            eye.move(clamp(yaw, -1, 1) * -1.4f, 0, 0).size(1 + .35f * blow);
            float lit = .8f + .35f * w + .8f * blow;
            struckN.size(lit, lit, 1 + .5f * blow);
            struckS.size(lit, lit, 1 + .5f * blow);
            reach(armR, -1, t, travel, a, blow, sx, spin, still);
            reach(armL, 1, t + 23, travel, a, blow, sx, spin, still);
        }

        /** Ropes have no elbows: each length follows the one above it a little late. */
        private static void reach(Part[] arm, int side, float t, float travel, Anim a, float blow, float lean, boolean spin, boolean still) {
            for (int i = 0; i < arm.length; i++) {
                float late = sin(t * .06f - i * .55f), first = i == 0 ? 1 : 0;
                float x = mix(late * .06f - travel * .1f + (i > 1 ? -.07f : 0) - first * (lean * .8f), -.32f - first * 1.2f, .05f - first * 1.5f, a, blow);
                float z = mix((first > 0 ? .5f : -.05f) + late * .03f, first > 0 ? .8f : -.02f, first > 0 ? .15f : .03f, a, blow);
                if (spin) {
                    // Thrown out by the turning.
                    x = x * (1 - a.windup) - .1f * a.windup * late;
                    z = z * (1 - a.windup) + (first > 0 ? 1.45f : .02f) * a.windup;
                } else if (still) {
                    x = x * (1 - a.windup) - (first > 0 ? 2.6f : .06f) * a.windup;
                    z = z * (1 - a.windup) + (first > 0 ? .35f : -.03f) * a.windup;
                }
                arm[i].turn(x, 0, -side * z);
            }
        }

        @Override
        void arrive(EntityRiftMob e, Anim a, float t) {
            // Comes down out of the dark, already swinging.
            float up = 1 - out(seg(t, 0, .75f)), left = 1 - t;
            lift(-240 * up);
            swing.turn(sin(t * 16) * .5f * left, 2.4f * left, cos(t * 13) * .15f * left);
            line.turn(sin(t * 16) * .08f * left, 0, 0);
        }

        @Override
        void die(EntityRiftMob e, Anim a, float t) {
            // The rope parts. It stands for a moment, which it has never done before.
            float up = in(seg(t, .04f, .3f)), k = in(seg(t, .04f, .12f)), over = in(seg(t, .26f, .52f)), rock = sin(seg(t, .52f, .8f) * PI * 3) * .06f * (1 - seg(t, .52f, .8f));
            line.move(0, -300 * up, 0).turn(.4f * sin(t * 40) * up, 0, .3f * sin(t * 33) * up);
            line.show = up < 1;
            swing.rx = swing.rz = 0;
            // Topples about the foot of the ball, not the end of the rope.
            float r = 1.38f * over + rock * over, h = 72;
            swing.move(-h * sin(r), 4 * k + h * (1 - cos(r)) - 9 * over, 0).turn(0, 0, r);
            lids.size(1, 1 - .75f * over, 1);
            eye.size(1 - .8f * over);
            for (Part p : armR) p.turn(0, 0, .10f * over);
            for (Part p : armL) p.turn(0, 0, -.10f * over);
        }
    }

    /** A cracked bell in a small oak frame. It shakes harder the nearer it is to breaking. */
    static final class CrackedBell extends MobModel {
        private final Part frame = part("frame"), bell = part("bell"), clapper = part("clapper"), crack = part("crack"), chip = part("chip");

        CrackedBell() {
            super(MobKind.ANCHOR);
            give = .1f;
        }

        @Override
        void pose(EntityRiftMob e, Anim a, float yaw, float pitch) {
            float t = a.time, worn = 1 - health(e), power = .05f + .28f * worn * worn + .08f * worn;
            bell.turn(sin(t * .55f) * power, 0, sin(t * 2.3f) * .05f * worn);
            clapper.turn(sin(t * .55f - 1.1f) * Math.min(.45f, power * 1.8f) - bell.rx, 0, 0);
            frame.turn(0, 0, sin(t * 2.3f) * .025f * worn).move(sin(t * 3.1f) * .5f * worn * worn, 0, 0);
            crack.size(1 + .5f * worn, 1 + .15f * worn, 1.03f + .02f * sin(t * .3f));
        }

        @Override
        void arrive(EntityRiftMob e, Anim a, float t) {}

        @Override
        void die(EntityRiftMob e, Anim a, float t) {
            float k = in(seg(t, .02f, .3f)), side = in(seg(t, .3f, .6f));
            bell.move(0, 14.6f * k, 0).turn(0, .3f * k, 1.35f * side).move(3 * side, 3 * side, 0);
            clapper.turn(0, 0, -1.2f * side);
            crack.show = t < .35f;
            frame.turn(-.1f * k, 0, 0);
            chip.move(3 * k, 0, -2 * k);
        }
    }
}
