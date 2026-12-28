package com.riftfall.client.render;

import com.riftfall.client.render.MobMesh.Part;
import com.riftfall.entity.BossBrain;
import com.riftfall.entity.EntityRiftMob;
import com.riftfall.entity.MobKind;
import com.riftfall.entity.SwanBrain;

/**
 * The Swan. All of it is in the neck and the wings. Each of those is a set of joints that is blended from one carriage to the next, so
 * that whatever it does next begins from however it was sitting. Made in tools/riftart/swan.py, and timed by {@link SwanBrain}.
 */
final class Swan extends BossModel {
    /** Ways to hold a neck, root to head, in turns forward from the one below. */
    private static final float[] REST = {.70f, -.20f, -.52f, -.48f, -.12f, .34f, .55f, .50f},
            TALL = {.42f, -.16f, -.22f, -.16f, -.06f, .10f, .22f, .30f},
            COIL = {-.55f, -.55f, -.35f, .55f, .95f, .75f, .45f, .20f},
            DART = {1.62f, .24f, .04f, -.04f, -.06f, -.06f, -.02f, .04f},
            // Laid back between the wings with the bill down, which in a swan is not a sulk.
            BUSK = {-.10f, -.62f, -.42f, .10f, .55f, .85f, .80f, .45f},
            // Low, and out in front, over the water.
            REACH = {1.10f, .16f, -.10f, -.22f, -.26f, -.10f, .10f, .30f},
            LAID = {1.45f, .52f, .34f, .02f, -.20f, -.24f, -.16f, .02f};
    private static final float RAD = PI / 180;

    private final Part hull = part("hull"), pond = part("pond"), crank = part("crank"), bar = part("bar"), belt = part("belt"), tail = part("tail"),
            head = part("head"), skull = part("skull"), billU = part("billU"), billL = part("billL"), tongue = part("tongue");
    private final Part[] neck = row("neck", 8), ruff = row("ruff", 8), ripples = row("ripple", 3), tails = row("tail", 5);
    private final Part[] masks = pair("mask"), eyes = pair("eye"), riders = pair("rider"), reeds = pair("reed"), wheels = pair("wheel"), arms = pair("arm"), fores = pair("fore"), hands = pair("hand");
    private final Part[][] shells = {row("shellR", 8), row("shellL", 8)}, sleeves = {pair("arm", "w"), pair("fore", "w"), pair("hand", "w")},
            terts = {row("tertR", 3), row("tertL", 3)}, secs = {row("secR", 6), row("secL", 6)}, prims = {row("primR", 7), row("primL", 7)};
    /** The two coats of every feather: as it was sold, and as it is. */
    private final Part[][] white = {coat(terts[0], "w"), coat(terts[1], "w"), coat(secs[0], "w"), coat(secs[1], "w"), coat(prims[0], "w"), coat(prims[1], "w"), coat(tails, "w")},
            black = {coat(terts[0], "b"), coat(terts[1], "b"), coat(secs[0], "b"), coat(secs[1], "b"), coat(prims[0], "b"), coat(prims[1], "b"), coat(tails, "b")};
    private final float[] joint = new float[8];
    /** Each wing: how far it is opened, how much it is on edge, how high it is held, and how far round to the front. */
    private final float[] open = new float[2], edge = new float[2], high = new float[2], fore = new float[2];

    Swan() {
        super(MobKind.SWAN);
        give = .08f;
    }

    private Part[] pair(String a, String b) {
        return new Part[]{part(a + "R" + b), part(a + "L" + b)};
    }

    private Part[] coat(Part[] of, String which) {
        Part[] p = new Part[of.length];
        for (int i = 0; i < p.length; i++) p[i] = part(of[i].name + which);
        return p;
    }

    private void hold(float[] how, float much) {
        for (int i = 0; i < 8; i++) joint[i] += (how[i] - joint[i]) * much;
    }

    private void wing(int i, float o, float e, float h, float f, float much) {
        open[i] += (o - open[i]) * much;
        edge[i] += (e - edge[i]) * much;
        high[i] += (h - high[i]) * much;
        fore[i] += (f - fore[i]) * much;
    }

    private void wings(float o, float e, float h, float f, float much) {
        wing(0, o, e, h, f, much);
        wing(1, o, e, h, f, much);
    }

    @Override
    void pose(EntityRiftMob e, Anim a, float yaw, float pitch) {
        float t = a.time;
        boolean two = second(e);
        int stage = two ? 2 : 1;
        float snap = since(a, 0, 30), beat = since(a, 1, 90), cross = since(a, 2, 150), lunge = since(a, 3, 90), plug = since(a, 4, 84), land = since(a, 5, 92), change = since(a, BossBrain.CHANGE, BossBrain.CHANGE_TICKS + 8);
        float roll = -.10f * a.turn + .025f * sin(t * .061f), dip = .02f * sin(t * .047f) - .05f * a.jolt, up = .8f * sin(t * .061f + 1), spin = a.dist * 1.1f, aim = 0, gape = 0, shake = 0, wet = 1;
        // Rowing on past, with one eye on you.
        float look = clamp(yaw, -1.2f, 1.2f);
        for (int i = 0; i < 8; i++) joint[i] = REST[i];
        float breath = .10f * sin(t * .04f), stroke = sin(t * .11f);
        float carry = two ? .55f : .22f;
        for (int i = 0; i < 2; i++) {
            open[i] = carry + .05f * sin(t * .05f + i);
            edge[i] = 1.65f;
            high[i] = .06f + .05f * stroke + (two ? .22f : 0);
            fore[i] = 0;
        }
        hold(BUSK, a.go * (two ? .75f : .45f) + breath);

        if (snap >= 0) {
            hold(COIL, env(snap, 0, 9, 14, 17));
            float out = env(snap, 14, 18, 20, 29);
            hold(DART, out * .9f);
            gape = Math.max(env(snap, 2, 10, 17, 18), 0);
            aim = .25f * out;
        }

        if (beat >= 0) {
            // One goes up and over while the other is held out of the way, and then they change places.
            int every = SwanBrain.beat(stage), first = every + 2, beats = two ? 3 : 2;
            boolean right = (a.long_ & 1) == 1;
            float over = env(beat, 0, 8, first + every * (beats - 1) + 6, first + every * (beats - 1) + 20);
            wings(.75f, 1.55f, .35f, 0, over);
            hold(BUSK, over);
            for (int k = 0; k < beats; k++) {
                int i = right == (k % 2 == 0) ? 0 : 1;
                float at = first + every * k, lift = env(beat, at - every + 4, at - 7, at - 4, at), down = ease(seg(beat, at - 4, at)) * (1 - ease(seg(beat, at + 7, at + 15)));
                wing(i, 1, 1.45f, 1.25f, -.25f, lift);
                wing(i, 1.08f, .12f, -.40f, .35f, down);
                float s = i == 0 ? -1 : 1;
                roll += s * (-.20f * lift + .22f * down);
                up += 3 * lift - 2.5f * down;
                // The head goes over to the side that is safe.
                look += (s * .55f - look) * Math.max(lift, down);
                shake += hit(beat, at, 4);
            }
            gape = .6f * over;
        }

        if (cross >= 0) {
            int end = SwanBrain.CAST_OFF;
            float off = env(cross, 2, 16, Math.max(end + 20, a.long_ - 6), a.long_ + 12), way = seg(cross, end - 8, end) * off;
            hold(cross < end - 4 ? COIL : REACH, off * (cross < end - 4 ? .8f : 1));
            wings(.62f, 1.75f, .55f, -.1f, off);
            dip -= .20f * way;
            up += 3 * way;
            roll -= .34f * a.turn * way;
            spin += cross * .7f * off;
            gape = .8f * way;
            look *= 1 - off;
        }

        if (lunge >= 0) {
            int every = SwanBrain.lunge(stage);
            float over = env(lunge, 0, 8, every * 3, every * 3 + 14);
            wings(.8f, 1.6f, .75f, -.35f, over);
            for (int k = 0; k < 3; k++) {
                float at = every * (k + 1) - 2, back = env(lunge, at - every + 6, at - 6, at - 3, at), out = ease(seg(lunge, at - 3, at)) * (1 - ease(seg(lunge, at + 3, at + 11)));
                hold(COIL, back);
                hold(DART, out);
                gape = Math.max(gape, Math.max(back * .9f, 1.2f * hit(lunge, at - 2, 3)));
                aim += .20f * out;
                dip += -.10f * back + .16f * out;
                up -= 2 * out;
            }
            look *= 1 - over;
        }

        if (plug >= 0) {
            float over = env(plug, 0, 12, 40, 46), slam = env(plug, 38, 44, 54, 72), sunk = env(plug, 6, 38, 41, 46);
            wings(1, .55f, -.02f + .10f * sin(plug * .8f), .1f, over);
            hold(REACH, over);
            // Following its own tail round.
            look += (.9f - look) * over;
            up -= 7 * sunk;
            up += 9 * hit(plug, 47, 7);
            wings(1.08f, .10f, -.42f, .2f, slam);
            hold(TALL, slam);
            gape = Math.max(gape, slam);
            spin += plug * .9f * over;
            shake += hit(plug, 44, 5);
        }

        if (land >= 0) {
            float flap = sin((land - 4) * 2 * PI / 5), go = env(land, 0, 6, SwanBrain.GONE + 4, SwanBrain.GONE + 8), rise = in(seg(land, 10, SwanBrain.GONE + 8));
            float in = ease(seg(land, SwanBrain.OVER - 8, SwanBrain.DOWN)), brake = env(land, SwanBrain.OVER - 9, SwanBrain.OVER - 6, SwanBrain.DOWN + 14, SwanBrain.DOWN + 32);
            boolean away = land > SwanBrain.GONE + 8 && land < SwanBrain.OVER - 8;
            hull.show = !away;
            wings(1.05f, .35f + .3f * flap, .25f + .75f * flap, -.1f, go);
            hold(REACH, go * .8f);
            up += 150 * (land < SwanBrain.OVER - 8 ? rise : 0);
            dip -= .30f * go * rise;
            if (land >= SwanBrain.OVER - 8) up += 110 * (1 - in) * (1 - in);
            // Feet first, leaning back on both wings.
            wings(1.1f, 1.15f, .30f + .10f * sin(land * .9f), -.45f, brake);
            hold(TALL, brake);
            dip -= .34f * brake;
            up += 4 * brake;
            aim += .2f * brake;
            spin += land * .8f * go;
            wet = land < SwanBrain.OVER - 8 ? 1 - seg(land, 10, 18) : seg(land, SwanBrain.DOWN - 3, SwanBrain.DOWN + 4);
            look *= 1 - Math.max(go, brake);
            gape = Math.max(gape, brake);
            shake += hit(land, SwanBrain.DOWN, 5);
        }

        float shed = two ? 1 : 0;
        if (change >= 0) {
            // It puts both wings over its head. When they come away, the other one is under them.
            float hide = env(change, 0, 14, 45, 50), rage = env(change, 46, 51, 66, 80);
            wings(.70f, 2.05f, 0, 1.80f, hide);
            hold(BUSK, hide);
            wings(1.12f, 1.4f, .85f + .08f * sin(change * 1.4f), -.2f, rage);
            hold(TALL, rage);
            gape = Math.max(gape, 1.2f * rage);
            shake += hide * .45f * (.4f + seg(change, 8, 44)) + hit(change, BossBrain.CHANGE_BLOW, 6);
            shed = change / BossBrain.CHANGE_BLOW;
            look *= 1 - Math.max(hide, rage);
            up += -3 * hide + 5 * rage;
        }

        rig(e, a, t, look, pitch, gape, aim, shed);
        float rattle = shake * sin(t * 4.1f);
        hull.move(.5f * rattle, -up, 0).turn(dip, .02f * rattle, roll + .03f * rattle);
        works(t, spin, a);
        water(t, wet, Math.max(a.go, Math.max(cross >= 0 ? 1 : 0, plug >= 0 ? 1.6f : 0)));
        float k = plug >= 0 ? plug * .16f * env(plug, 0, 14, 46, 70) : 0;
        pond.turn(0, k, 0);
    }

    /** Puts the joints where they have been told to be. shed is 0 with all of the moulding on, 1 with none. */
    private void rig(EntityRiftMob e, Anim a, float t, float look, float pitch, float gape, float aim, float shed) {
        float sum = 0;
        for (int i = 0; i < 8; i++) {
            float r = joint[i] + .025f * sin(t * .05f - i * .7f);
            neck[i].aim(r);
            neck[i].turn(0, look * (i < 3 ? .04f : .09f), .05f * a.turn + .015f * sin(t * .037f - i * .5f));
            sum += r;
            ruff[i].size(1 + .10f * gape, 1, 1 + .10f * gape);
        }
        belt.turn(joint[0] * .3f - .2f, 0, .03f * sin(t * .06f));
        head.aim(-sum + clamp(pitch, -.2f, .9f) * .6f + aim + .26f);
        head.turn(0, look * .5f, .06f * sin(t * .031f) + look * .08f);
        gape = clamp(gape + .05f * Math.max(0, sin(t * .07f)), 0, 1.3f);
        billU.turn(-.16f * gape, 0, 0);
        billL.turn(.52f * gape, 0, 0);
        tongue.turn(-.18f * gape + .06f * gape * sin(t * 1.3f), .05f * sin(t * .9f) * gape, 0);
        for (int i = 0; i < 2; i++) eyes[i].size(1, 1 - .92f * blink(t, 130, 0), 1);

        for (int i = 0; i < 2; i++) {
            float s = i == 0 ? -1 : 1, o = open[i], lag = .05f * sin(t * .09f + i) + .10f * a.jolt;
            arms[i].turn(edge[i], -s * (mix(64, 6, o) * RAD - fore[i]), -s * high[i]);
            fores[i].turn(0, -s * (mix(18, -6, o) * RAD - Math.min(.4f, fore[i]) * .5f), -s * (high[i] * .12f + lag * .5f));
            hands[i].turn(0, -s * (mix(14, 10, o) * RAD - Math.min(.4f, fore[i]) * .4f), -s * lag);
            for (int k = 0; k < 3; k++) terts[i][k].turn(.03f * sin(t * .1f + k), -s * (mix(66 - k * 3, 96 - k * 3, o) - 90) * RAD, 0);
            for (int k = 0; k < 6; k++) secs[i][k].turn(.03f * sin(t * .1f + 1 + k * .6f), -s * (mix(56 - k * 3, 92 - k * 3, o) - 90) * RAD, 0);
            for (int k = 0; k < 7; k++) prims[i][k].turn(.05f * sin(t * .13f + 3 + k * .5f) + lag * .4f, -s * (mix(36 - k * 3.4f, 78 - k * 12, o) - 90) * RAD, 0);
        }
        for (int i = 0; i < 5; i++) tails[i].turn(.05f * sin(t * .3f) * a.go, (i - 2) * (.16f + .10f * a.go + .12f * gape), 0);
        tail.turn(-.10f * gape, .08f * sin(t * .21f) - .15f * a.turn, 0);
        shed(shed);
    }

    /** The mould splits up the seam from the bottom, and then all the way along both wings. */
    private void shed(float k) {
        for (int i = 0; i < 8; i++) {
            float off = seg(k, .26f + i * .05f, .52f + i * .05f);
            for (int j = 0; j < 2; j++) drop(shells[j][i], off, j == 0 ? -1 : 1);
            ruff[i].show = k > .24f + i * .05f;
            ruff[i].size(.6f + .4f * spring(off));
        }
        for (int j = 0; j < 2; j++) drop(masks[j], seg(k, .74f, 1), j == 0 ? -1 : 1);
        skull.show = k > .7f;
        for (Part[] two : sleeves) for (Part p : two) p.show = k < .9f;
        for (int i = 0; i < white.length; i++)
            for (int j = 0; j < white[i].length; j++) {
                white[i][j].show = k < .9f;
                black[i][j].show = k >= .9f;
            }
    }

    private static void drop(Part p, float k, float s) {
        p.show = k < 1;
        if (k <= 0) return;
        p.move(s * (2 * Math.min(1, k * 5) + 16 * k), 30 * k * k - 8 * k, 0).turn(k * 1.2f, s * k * .8f, s * k * 2.2f);
    }

    /** What goes round, and who it is that is still making it go round. */
    private void works(float t, float spin, Anim a) {
        for (int i = 0; i < 2; i++) {
            float s = i == 0 ? -1 : 1;
            wheels[i].turn(spin + t * .02f, 0, 0);
            riders[i].turn(.05f * sin(spin + i * PI) + .10f * a.jolt, .04f * sin(t * .03f + i * 2), .05f * sin(t * .045f + i * 1.7f) - .12f * a.turn);
            reeds[i].turn(.05f * sin(t * .06f + i) - .10f * a.go, 0, .06f * sin(t * .05f + i * 2.4f) - .10f * a.turn);
        }
        crank.turn(spin * 1.5f, 0, 0);
        bar.turn(.04f * sin(t * .19f), 0, 0);
    }

    /** Rings going out from under it, and the edge of the water itself never still. */
    private void water(float t, float much, float busy) {
        float swell = .5f + .5f * much;
        pond.show = much > .02f;
        pond.size(swell * (1 + .03f * sin(t * .07f)), 1, swell * (1 + .03f * sin(t * .07f + 2)));
        for (int i = 0; i < 3; i++) {
            float k = frac(t * (.012f + .012f * Math.min(1, busy)) + i / 3f);
            ripples[i].show = much > .5f;
            ripples[i].size(.55f + .75f * k + .3f * k * busy, 1, .55f + .75f * k + .3f * k * busy);
            ripples[i].move(0, .12f * k, 0);
        }
    }

    @Override
    void arrive(EntityRiftMob e, Anim a, float t) {
        // Water first, where there was a floor. Then a neck comes up out of it, and what the neck is fixed to.
        float t96 = t * 96, rise = ease(seg(t96, 14, 46)), wake = ease(seg(t96, 50, 62)), show = env(t96, 60, 70, 84, 96);
        boolean two = second(e);
        water(a.time, ease(seg(t96, 0, 14)) , 1);
        for (int i = 0; i < 8; i++) joint[i] = REST[i];
        hold(TALL, 1 - wake);
        hold(BUSK, wake * (1 - show));
        hold(TALL, show);
        for (int i = 0; i < 2; i++) {
            open[i] = 0;
            edge[i] = 1.75f;
            high[i] = -.05f;
            fore[i] = 0;
        }
        wings(1.1f, 1.45f, .75f + .06f * sin(t96), -.15f, show);
        mesh.reset();
        rig(e, a, a.time, .5f * sin(t96 * .09f) * (1 - wake), 0, show * .9f, 0, two ? 1 : 0);
        hull.move(0, 84 * (1 - rise) - 3 * sin(seg(t96, 44, 58) * PI), 0).turn(-.18f * env(t96, 22, 40, 46, 56), 0, .10f * sin(t96 * .3f) * env(t96, 30, 46, 48, 64));
        works(a.time, t96 * .35f, a);
    }

    @Override
    void die(EntityRiftMob e, Anim a, float t) {
        // Swans are supposed to sing. It gets as far as opening its mouth.
        float t116 = t * 116, shock = env(t116, 0, 5, 18, 34), limp = ease(seg(t116, 20, 50)), list = ease(seg(t116, 40, 60)), sink = in(seg(t116, 50, 100)), afloat = seg(t116, 50, 100), gone = ease(seg(t116, 98, 114));
        boolean two = second(e);
        // Nothing of what pose has done is any use here.
        mesh.reset();
        for (int i = 0; i < 8; i++) joint[i] = REST[i];
        hold(TALL, shock);
        hold(LAID, limp);
        for (int i = 0; i < 2; i++) {
            open[i] = .3f;
            edge[i] = 1.6f;
            high[i] = 0;
            fore[i] = 0;
        }
        wings(1, 1.4f, .9f + .1f * sin(t116 * .9f), 0, shock);
        wings(.9f, .20f, -.34f, .15f, limp);
        rig(e, a, a.time, .4f * limp, 0, Math.max(shock, .35f * limp), .1f * limp, two ? 1 : 0);
        float down = 58 * sink, side = .34f * list;
        hull.move(0, down, 0).turn(.16f * list, 0, side);
        works(a.time, a.time * .2f * (1 - limp), a);
        for (int i = 0; i < 2; i++) {
            // Pulled, one after the other. They are the only things aboard that still do what it says on them.
            float s = i == 0 ? -1 : 1, puff = spring(seg(t116, 60 + i * 7, 65 + i * 7)) * (t116 > 60 + i * 7 ? 1 : 0);
            riders[i].size(1 + .28f * puff);
            float rise = Math.max(0, down - 14);
            riders[i].move(s * 5 * afloat + side * rise * .6f, -rise, 3 * afloat).turn(-.16f * list, 0, -side * afloat + .12f * sin(a.time * .1f + i * 2) * afloat);
        }
        water(a.time, 1.25f - 1.25f * gone, 1 - limp * .7f);
        if (t116 > 104) for (Part r : riders) r.size(Math.max(.01f, 1 - seg(t116, 104, 114)));
    }
}
