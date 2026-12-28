package com.riftfall.client.render;

import com.riftfall.client.render.MobMesh.Part;
import com.riftfall.entity.BossBrain;
import com.riftfall.entity.EntityRiftMob;
import com.riftfall.entity.GroundskeeperBrain;
import com.riftfall.entity.MobKind;

/** A mower, a driver and a hedge, who have not been three things for a hundred years. Built in tools/riftart/groundskeeper.py. */
final class Groundskeeper extends BossModel {
    private final Part body = part("body"), frame = part("frame"), maw = part("maw"), lip = part("lip"), reel = part("reel"), cowl = part("cowl"), roller = part("roller"), pipe = part("pipe"), flap = part("flap"),
            hedge = part("hedge"), bubble = part("bubble"), bag = part("bag"), seat = part("seat"), torso = part("torso"), neck = part("neck"), head = part("head"), jaw = part("jaw"), upper = part("combU"), lower = part("combL"),
            hat = part("hat"), crown = part("shootH");
    private final Part[] arm = pair("arm0", 0), fore = pair("arm1", 0), hand = pair("arm2", 0), blade = pair("blade"), lamp = pair("lamp"), red = pair("red"), lid = pair("lid"), lever = pair("lever"), sprout = pair("shoot"),
            shoots = row("shoot", 12), crops = row("crop", 6);

    Groundskeeper() {
        super(MobKind.GROUNDSKEEPER);
    }

    /** The arms are named the other way about: side, then which length of it. */
    private Part[] pair(String name, int unused) {
        String n = name.substring(3);
        return new Part[]{part("armR" + n), part("armL" + n)};
    }

    /** One arm, on top of the way it is held at rest: how far up in front, out to the side, bent at the elbow, and the blade over forwards. */
    private void hold(int i, float up, float out, float bend, float tip, float by) {
        if (by == 0) return;
        arm[i].turn(-up * by, 0, (i == 0 ? 1 : -1) * out * by);
        fore[i].turn(-bend * by, 0, 0);
        blade[i].turn(tip * by, 0, 0);
    }

    /** How far the reel has gone round in one run across the lawn. It takes all of the lining up to get to speed. */
    private static float spun(float u, float up, float run) {
        return u < 0 ? 0 : u < up ? .9f * u * u / (2 * up) : .9f * (up / 2 + Math.min(u - up, run)) + .3f * Math.max(0, u - up - run);
    }

    @Override
    void pose(EntityRiftMob e, Anim a, float yaw, float pitch) {
        float t = a.time;
        boolean two = second(e);
        int h = two ? 1 : 0;
        float snip = since(a, 0, 32), mow = since(a, 1, 170), bowl = since(a, 2, 110), grow = Math.max(since(a, 3, 130), since(a, 4, 100)), sides = since(a, 5, 126), change = since(a, BossBrain.CHANGE, BossBrain.CHANGE_TICKS + 6);
        boolean cross = a.move == 4;
        float stall = env(change, 0, 5, 44, 47), slump = env(change, 3, 14, 42, 48), rage = env(change, 44, 50, 64, 80), wild = two ? change >= 0 ? seg(change, 26, 60) : 1 : 0;

        // ---- driving
        float idle = (1 - stall) * (.10f + .05f * a.go), shake = sin(t * 2.9f) * idle, spin = t * .10f * (1 - stall) + a.dist * 1.5f, aim = 0, go = 0, skid = 0, late = 0;
        if (mow >= 0) {
            int runs = two ? 3 : 2, i = Math.min(runs - 1, (int) (mow / GroundskeeperBrain.PASS[h]));
            float up = GroundskeeperBrain.LINE_UP[h], run = GroundskeeperBrain.RUN[h], u = mow - i * GroundskeeperBrain.PASS[h];
            aim = env(u, 1, up * .55f, up - 1, up + 3);
            go = env(u, up - 1, up + 3, up + run - 3, up + run + 4);
            skid = env(u, up + run - 3, up + run + 1, up + run + 2, up + run + 14);
            late = i % 2 == 0 ? 1 : -1;
            spin += spun(u, up, run);
            shake += sin(t * 2.9f) * .5f * aim;
        }
        float bump = sin(a.dist * 2.3f) * .5f * a.go, sway = sin(t * .055f), breath = sin(t * .075f);
        body.move(shake * .4f, -Math.abs(bump) + shake * .6f + 1.4f * slump, 6 * aim - 5 * go + 2.5f * skid).turn(-.05f * aim + .05f * go - .09f * skid + .03f * slump - .10f * rage, 0, .02f * bump + .05f * late * skid);
        reel.turn(spin, 0, 0);
        roller.turn(a.dist * 1.03f, 0, 0);
        // The bonnet is the top lip.
        float bite = Math.max(Math.max(.9f * aim, .5f * go), .85f * rage) + .06f * Math.max(0, sin(t * .09f)) + .25f * a.stun;
        cowl.turn(-.62f * bite, 0, .02f * shake);
        lip.turn(.35f * bite, 0, 0).move(0, .5f * bite, 0);
        maw.size(1, 1 + .02f * breath, 1);
        pipe.turn(.04f * shake, 0, .05f * shake);
        flap.turn(-.35f * (1 - stall) - .35f * Math.max(0, sin(t * 1.45f)) * (1 - stall) - .5f * (aim + rage), 0, 0);

        // ---- the hedge on it, a moment behind
        hedge.turn(.045f * a.jolt + .10f * aim - .10f * go + .14f * skid + .10f * slump - .16f * rage, .05f * sin(a.dist * 1.1f) * a.go, .02f * sway - .05f * a.turn);
        hedge.size(1 + .010f * breath, 1 + .016f * breath, 1);
        bubble.move(-2.6f * clamp(hedge.rz * 8 + body.rz * 8 + .3f * sway, -1, 1), 0, 0);
        bag.turn(-.05f * a.jolt - .20f * aim + .28f * go + .03f * breath, 0, .03f * sin(t * .05f)).size(1 + .02f * breath, 1 + .03f * breath, 1);
        for (int i = 0; i < 6; i++) crops[i].turn(.10f * sin(t * .13f + i) + .5f * go, 0, .10f * sin(t * .11f + i * 2));

        // ---- the driver
        torso.turn(.04f * breath - .26f * aim + .42f * go - .30f * skid + .55f * slump - .55f * rage, yaw * .25f, .05f * sway + .16f * late * skid);
        neck.turn(pitch * .35f + .10f * aim - .22f * go + .25f * slump - .20f * rage, yaw * .30f, 0);
        head.turn(pitch * .4f + .12f * aim - .15f * go + .30f * slump - .16f * rage, yaw * .35f, .09f * sin(t * .031f) + .06f * sway);
        float say = Math.max(0, sin(t * .8f)) * (env(bowl, 0, 2, 12, 18) + env(sides, 0, 3, 20, 26) + env(grow, 0, 3, 14, 20) + .7f * aim) * .3f;
        float gape = .05f + .03f * breath + say + .42f * go + .20f * aim + rage * (.62f + .08f * sin(t * 2.1f)) + .22f * a.stun + env(snip, 8, 13, 16, 24) * .3f;
        jaw.turn(gape, 0, 0);
        // Clippers. They run even when it has nothing to say.
        float cut = sin(t * 1.7f) * (.35f + say * 2 + rage);
        upper.move(cut * .8f, 0, 0);
        lower.move(-cut * .8f, 0, 0);
        hat.turn(.05f * sin(t * .055f - 1) - .22f * go + .10f * aim, 0, .04f * sway);
        hat.move(0, -1.6f * hit(mow < 0 ? -1 : mow % GroundskeeperBrain.PASS[h], GroundskeeperBrain.LINE_UP[h] + GroundskeeperBrain.RUN[h] + 1, 4) - 2.4f * rage, 0);
        boolean angry = two && (change < 0 || change > 45), shut = blink(t, 130, 3) > .5f || slump > .6f;
        for (int i = 0; i < 2; i++) {
            lamp[i].show = !angry && !shut;
            red[i].show = angry;
            lamp[i].size(1, 1 - .3f * aim, 1);
            lid[i].move(0, shut && !angry ? 3 : angry ? .5f : .9f * aim, 0).turn(0, 0, angry ? (i == 0 ? .22f : -.22f) : 0);
            lever[i].turn(.12f * sin(t * .3f + i * 2) * (1 - stall) + (i == 0 ? .5f : -.4f) * aim - (i == 0 ? .4f : -.5f) * go, 0, .02f * shake);
        }

        // ---- the shears. At rest they are never quite still.
        for (int i = 0; i < 2; i++) hold(i, .05f * sin(t * .06f + i * 1.9f), .05f * sin(t * .05f + i * 2.3f), .06f * sin(t * .07f + i), .10f * sin(t * .045f + i * 1.4f) - .10f, 1);
        // In front: open, and shut.
        float open = env(snip, 0, 9, 13, 16), close = env(snip, 13, 16, 20, 31);
        for (int i = 0; i < 2; i++) {
            float s = i == 0 ? 1 : -1;
            hold(i, .35f, .55f, -.1f, .85f, open);
            hold(i, .35f, -.30f, .1f, 1.0f, close);
            blade[i].turn(0, 0, s * (.60f * open - .85f * close));
            // Laid back along its sides while it lines up, and behind it as it goes.
            hold(i, -.35f, .45f, -.55f, -.55f, aim + go);
            hold(i, .3f, .5f, .2f, -.4f, skid * (i == 0 == late > 0 ? 1 : .3f));
            hold(i, 1.5f, .35f, -.4f, -.65f, rage);
            hold(i, -.45f, -.35f, -.75f, .9f, slump);
        }
        // Whatever it is that has come up, it would like it off. It cannot quite reach.
        float reach = env(change, 25, 31, 37, 43);
        hold(0, 1.5f, -.15f, .75f, -.35f + .5f * sin(t * .9f), reach);
        head.turn(-.55f * reach, 0, .22f * reach * sin(t * .5f));

        // Woods, hit with the flat of the blade: one hand and then the other.
        if (bowl >= 0) for (int k = 0; k < (two ? 3 : 2); k++) {
            float u = bowl - 1 - k * GroundskeeperBrain.BOWL_NEXT, at = GroundskeeperBrain.BOWL - 14;
            int i = k % 2;
            float s = i == 0 ? 1 : -1, back = env(u, 2, at - 5, at - 3, at + 1), swing = env(u, at - 3, at + 1, at + 4, at + 14);
            hold(i, -.70f, .10f, -.55f, .35f, back);
            hold(i, .95f, -.25f, -.35f, 1.15f, swing);
            torso.turn(.10f * back + .18f * swing, s * (.45f * back - .60f * swing), 0);
        }

        // Up, into the ground, and turned.
        if (grow >= 0) {
            int volleys = a.move == 3 && two ? 3 : 2;
            for (int k = 0; k < volleys; k++) {
                float land = GroundskeeperBrain.GROW + 1 + k * GroundskeeperBrain.GROW_NEXT, stab = land - (k == 0 ? 22 : 18);
                float raise = env(grow, stab - 12, stab - 4, stab - 2, stab + 2), down = env(grow, stab - 2, stab + 2, land - 1, land + 4), up = env(grow, land - 1, land + 4, land + 5, land + 12), strain = down * seg(grow, stab, land);
                for (int i = 0; i < 2; i++) {
                    float s = i == 0 ? 1 : -1, wring = strain * .10f * sin(t * 2.4f + i);
                    hold(i, 1.35f, .10f, -.25f, -.45f, raise);
                    hold(i, .20f, cross ? -.42f : .10f, -.35f, 1.75f + wring, down);
                    hold(i, 1.0f, .45f, .2f, -.6f, up);
                    if (cross) blade[i].turn(0, 0, s * -.45f * down);
                    hand[i].turn(0, s * .5f * strain, 0);
                }
                torso.turn(-.35f * raise + .42f * down - .35f * up, 0, .03f * strain * sin(t * 2.4f));
                body.turn(-.05f * raise + .05f * down, 0, 0).move(0, 1.2f * down - 2.5f * up, 0);
                neck.turn(-.25f * down, 0, 0);
            }
        }

        // One side and then the other, from as high as it can reach.
        if (sides >= 0) for (int k = 0; k < 3; k++) {
            float land = GroundskeeperBrain.SIDE + 1 + k * GroundskeeperBrain.SIDE_NEXT;
            int i = k % 2;
            float s = i == 0 ? 1 : -1, raise = env(sides, land - 26, land - 10, land - 4, land), down = env(sides, land - 4, land, land + 7, land + 17);
            hold(i, 1.15f, 1.05f, -.75f, -.75f, raise);
            hold(i, -.45f, .70f, -1.05f, 1.25f, down);
            blade[i].turn(0, 0, s * .7f * down);
            hold(1 - i, -.3f, .3f, -.2f, -.2f, raise);
            torso.turn(-.12f * raise + .10f * down, s * (.25f * raise - .30f * down), s * (.20f * raise - .42f * down));
            body.turn(0, 0, s * (.035f * raise - .06f * down));
            head.turn(0, -s * .3f * raise, s * -.15f * raise);
        }

        // ---- what it was keeping down
        for (int i = 0; i < 12; i++) grown(shoots[i], change, wild, 32 + i * 1.6f, t, i, 1 + (i * 5 % 4) * .14f);
        for (int i = 0; i < 2; i++) grown(sprout[i], change, wild, 36 + i * 5, t, i * 3, 1.15f);
        grown(crown, change, wild, 24, t, 5, 1);
    }

    private static void grown(Part p, float change, float wild, float when, float t, int i, float size) {
        float k = wild == 0 && change < 0 ? 0 : change >= 0 ? spring(seg(change, when, when + 7)) : 1;
        p.show = k > .01f;
        p.size(k * size).turn(.07f * sin(t * .08f + i * 1.7f), 0, .08f * sin(t * .067f + i * 2.1f));
    }

    @Override
    void arrive(EntityRiftMob e, Anim a, float t) {
        // Comes up out of the lawn as a hedge, and a very good one. Then somebody pulls the cord.
        float rise = 1 - ease(seg(t, 0, .30f)), wake = spring(seg(t, .56f, .70f)), hands = ease(seg(t, .60f, .76f)), cough = hit(t, .375f, .02f) + hit(t, .485f, .02f) + env(t, .56f, .58f, .62f, .70f);
        lift(66 * rise);
        body.turn(-.05f * cough, 0, .04f * cough * sin(a.time * 2.9f)).move(0, -1.5f * cough, 0);
        hedge.size(1, .92f + .08f * wake, 1);
        torso.turn(1.05f * (1 - wake), 0, 0);
        neck.turn(.45f * (1 - wake), 0, 0);
        head.turn(.35f * (1 - wake), 0, 0);
        // Until then the whole of it is something you might walk past.
        for (int i = 0; i < 2; i++) {
            hold(i, -.35f, -.75f, -1.0f, 1.5f, 1 - hands);
            arm[i].size(.55f + .45f * hands);
            lamp[i].size(1, Math.max(.04f, seg(t, .64f, .67f) * (Math.abs(t - .70f) < .012f ? .1f : 1)), 1);
            red[i].size(1, Math.max(.04f, seg(t, .64f, .67f)), 1);
        }
        cowl.turn(-.5f * env(t, .57f, .62f, .74f, .84f), 0, 0);
        // Shut, once, over its head, so that everybody knows what they are for.
        float show = env(t, .72f, .79f, .92f, 1), shut = env(t, .795f, .815f, .92f, 1);
        for (int i = 0; i < 2; i++) {
            hold(i, 1.45f, .15f, -.35f, -.55f, show);
            blade[i].turn(0, 0, (i == 0 ? 1 : -1) * (.55f * show - 1.15f * shut));
        }
        torso.turn(-.25f * show, 0, 0);
        jaw.turn(.45f * env(t, .80f, .84f, .92f, .98f), 0, 0);
        hat.move(0, -3 * hit(t, .70f, .05f), 0);
    }

    @Override
    void die(EntityRiftMob e, Anim a, float t) {
        // It stops. That is all that was ever wanted, and everything it kept down has been waiting.
        float shock = env(t, 0, .03f, .08f, .16f), limp = ease(seg(t, .08f, .30f)), rest = ease(seg(t, .26f, .46f)), wild = seg(t, .34f, .74f), quiet = 1 - seg(t, .02f, .30f);
        body.move(.5f * quiet * sin(a.time * 2.9f), 2.5f * limp, 0).turn(-.08f * shock + .04f * limp, 0, .03f * limp);
        torso.turn(-.45f * shock + .75f * limp, 0, .10f * limp);
        neck.turn(.30f * limp, 0, 0);
        head.turn(-.35f * shock + .28f * limp - .25f * rest, 0, .20f * rest);
        jaw.turn(.6f * shock + .08f * limp, 0, 0);
        cowl.turn(-.5f * shock, 0, 0);
        for (int i = 0; i < 2; i++) {
            float s = i == 0 ? 1 : -1, late = in(seg(t, .12f + i * .06f, .26f + i * .06f));
            hold(i, 1.1f, .6f, -.3f, -.5f, shock);
            // It lets go of them at last.
            hold(i, -.45f, -.30f, -.95f, 0, late);
            blade[i].move(-s * 2 * late, 3 * late, 0).turn(1.15f * late, 0, s * .9f * late);
            lamp[i].show = t < .5f;
            red[i].show = false;
            lamp[i].size(1, Math.max(.05f, 1 - ease(seg(t, .36f, .48f))), 1);
            lid[i].move(0, 3.2f * ease(seg(t, .36f, .48f)), 0);
        }
        for (int i = 0; i < 12; i++) over(shoots[i], .34f + i * .028f, t, a.time, i);
        for (int i = 0; i < 2; i++) over(sprout[i], .42f + i * .09f, t, a.time, i);
        over(crown, .60f, t, a.time, 4);
        hat.turn(.12f * limp, 0, .10f * limp).move(0, -1.5f * hit(t, .62f, .04f), 0);
        hedge.size(1 + .06f * wild, 1 + .05f * wild, 1 + .05f * wild);
        // And the lawn has it back.
        lift(70 * in(seg(t, .80f, 1)));
    }

    private static void over(Part p, float when, float t, float time, int i) {
        float k = spring(seg(t, when, when + .07f));
        // Whatever was out already gets longer.
        float was = p.show ? p.sx : 0, now = was + (Math.max(was, 1) * 1.6f - was) * k;
        p.show = now > .01f;
        p.sx = p.sy = p.sz = now;
        p.turn(.05f * sin(time * .08f + i), 0, 0);
    }
}
