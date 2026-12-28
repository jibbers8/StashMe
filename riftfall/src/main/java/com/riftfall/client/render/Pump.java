package com.riftfall.client.render;

import com.riftfall.client.ClientState;
import com.riftfall.client.render.MobMesh.Part;
import com.riftfall.entity.BossBrain;
import com.riftfall.entity.EntityRiftBoss;
import com.riftfall.entity.EntityRiftMob;
import com.riftfall.entity.MobKind;
import com.riftfall.entity.PumpBrain;

/** Something that was a heart on one side and a pump on the other, in a cage that has grown to fit it. Built in tools/riftart/pump.py. */
final class Pump extends BossModel {
    private final Part bed = part("bed"), turret = part("turret"), legs = part("legs"), heart = part("heart"), left = part("ventL"), right = part("ventR"), plate = part("plate"), raw = part("raw"), valve = part("valve"),
            gauge = part("gauge"), needle = part("needle"), bellows = part("bellows"), head = part("head"), spine = part("spine"), arch = part("arch");
    private final Part[] atrium = pair("atr"), mast = pair("mast"), leaf = row("leaf", 3), mouth = row("mouth", 3), upper = new Part[3], lower = new Part[3], back = {spine, arch, mast[0], mast[1]};
    private final Part[][] ribs = {row("ribR", 5), row("ribL", 5)};
    /** How tall the bellows were built. */
    private static final float BELLOWS = 11.2f;

    Pump() {
        super(MobKind.PUMP);
        give = .05f;
        for (int i = 0; i < 3; i++) {
            upper[i] = part("lip" + i + "U");
            lower[i] = part("lip" + i + "D");
        }
    }

    /** What comes down, this many units below where it rests, with the bellows always just under it. */
    private void press(float down) {
        head.y = down;
        bellows.sx = bellows.sz = 1 + .012f * down;
        bellows.sy = Math.max(.12f, (BELLOWS - down) / BELLOWS);
    }

    /** One side of the cage, swung out from the back. */
    private void open(int side, float by) {
        for (int k = 0; k < 5; k++) ribs[side][k].turn(0, (side == 0 ? 1 : -1) * by * (1 + .10f * (k - 2)), 0);
    }

    /** Ticks since it last beat, or less than nothing if it never has. */
    private static float since(EntityRiftBoss b) {
        float now = ClientState.now();
        return b.beatAt < 0 ? -1 : b.ticksExisted + now - (float) Math.floor(now) - b.beatAt;
    }

    /** All at once, and let go slowly. */
    private static float tight(float t) {
        return t < 0 ? 0 : t < 1.2f ? t / 1.2f : (float) Math.exp(-(t - 1.2f) / 4.2f);
    }

    @Override
    void pose(EntityRiftMob e, Anim a, float yaw, float pitch) {
        EntityRiftBoss b = (EntityRiftBoss) e;
        float t = a.time, beatLong = b.tempo, since = since(b), change = since(a, BossBrain.CHANGE, BossBrain.CHANGE_TICKS + 4);
        boolean two = second(e), going = since >= 0 && a.dead <= 0, stuck = change >= 0 && change < BossBrain.CHANGE_BLOW + 4;
        // How many beats into an attack it is. They all begin on one.
        int move = going && a.move >= 1 && a.move <= 5 && since(a, a.move, 400) >= 0 ? a.move : 0;
        float n = Math.round((a.windAge - since) / beatLong) + Math.min(1, since / beatLong);
        if (move > 0 && n > PumpBrain.BEATS[move - 1][two ? 1 : 0] + .9f) move = 0;

        // ---- one beat: it comes down, everything goes tight, and then it fills again
        boolean quiet = b.hushed || stuck;
        float pulse = !going || quiet ? 0 : tight(since), twice = !going || quiet || !two ? 0 : .7f * tight(since - beatLong * .5f), beat = Math.max(pulse, twice);
        float u = going ? clamp(since / beatLong, 0, 1.4f) : 0, load = going ? ease(seg(u, .25f, .92f)) * (1 - pulse) : 0;
        float down = !going ? .4f : quiet && move != 5 ? .3f : 1 - ease(seg(since, 4, beatLong - 4)) + in(seg(since, beatLong - 3, beatLong)), hold = 0, slam = 0;
        float wide = !two ? 0 : change < 0 ? .20f : .20f * seg(change, 49, 53), swell = 0, clench = 0, twist = 0, idle = sin(t * .05f);
        if (move == 5) {
            // Up, and it stays up.
            for (int i = 0; i < 3; i++) {
                float at = 3 + i * 2, from = i == 0 ? 0 : at - 2;
                hold = Math.max(hold, env(n, from + .15f, from + (i == 0 ? 1.2f : .9f), at - .10f, at - .01f));
                slam = Math.max(slam, env(n, at - .10f, at, at + .3f, at + .8f));
            }
            down = slam * 1.35f;
            pulse = beat = beat * 1.8f;
            load = hold;
        }
        if (move == 3) for (int r = 0; r < (two ? 2 : 1); r++) {
            // Breaths in, one on top of the other, and one out.
            float from = r * 6, to = r == 0 ? 4 : 8, k = n - from, steps = to - from;
            float in = k < 0 ? 0 : Math.min(1, ((float) Math.floor(Math.min(k, steps)) + ease(seg(k % 1, 0, .4f))) / steps);
            swell = Math.max(swell, in * (1 - seg(n, to - .06f, to + .02f)));
            clench = Math.max(clench, env(n, to - .06f, to + .02f, to + 1.6f, to + 2));
        }
        if (move == 4) twist = ((int) n % 2 == 0 ? 1 : -1) * tight(since) * (n > 1.9f ? 1 : .4f);
        if (stuck) {
            // It cannot get all the way down, and it keeps trying.
            float strain = seg(change, 5, 48);
            down = .55f + .12f * sin(change * 1.3f) * strain - .5f * in(seg(change, 47, 50));
            swell = .3f * seg(change, 3, 14) + .9f * strain;
            hold = strain;
        }
        float shake = sin(t * 2.7f) * (.25f * hold + .30f * swell * swell), blown = env(change, 48, 51, 58, 72);
        press(9.5f * down - 3 - 4.5f * hold - 5 * swell * (1 - down) - 5 * blown);
        head.move(.4f * shake, 0, 0).turn(0, 0, .010f * shake + .03f * blown * sin(t * 1.7f));

        // ---- the chambers. The small ones go first.
        float big = 1 + .045f * load + .14f * swell - .13f * clench + (two ? .05f : 0), small = going && !quiet ? seg(u, .80f, .95f) * (1 - seg(u, 1, 1.05f)) : 0;
        heart.size(big).move(0, 1.2f * beat + 3 * clench, 0).turn(.03f * beat + clamp(pitch, -.25f, .25f) * .4f, clamp(yaw, -.55f, .55f) * .6f, .02f * idle + .02f * shake + .05f * a.jolt + .13f * twist);
        left.size(1 - .15f * beat, 1 + .05f * beat, 1 - .13f * beat).turn(0, .12f * beat, 0);
        right.size(1 - .04f * beat, 1 + .02f * beat, 1 - .04f * beat).move(-.35f * Math.abs(shake), .25f * shake, 0);
        for (int i = 0; i < 2; i++) atrium[i].size(1 + .09f * load - .20f * small - .06f * beat).turn(0, 0, (i == 0 ? -1 : 1) * (.05f * load + .05f * beat));
        legs.size(1 - .07f * beat + .05f * load, 1, 1 - .07f * beat + .05f * load).turn(0, .05f * twist, 0);

        // ---- the nearest thing to a face
        float gape = move == 5 ? .02f + slam * 1.2f : Math.max(.75f * beat, Math.max(.95f * clench, .25f * a.stun)) + .06f + .04f * idle + blown;
        for (int i = 0; i < 3; i++) leaf[i].turn(-Math.min(1.45f, gape) + .16f * load, 0, .05f * sin(t * .11f + i * 2) * (1 - load));
        valve.size(1 + .05f * load - .04f * beat, 1 + .05f * load - .04f * beat, 1).move(0, 0, .8f * (beat - load));
        needle.turn(0, 0, Math.min(2.35f, (two ? -.4f : -1.2f) + 1.1f * load + 1.4f * swell + 1.7f * hold - .5f * beat) + .05f * sin(t * 1.9f) * (1 + 3 * hold + (two ? 1 : 0)));
        gauge.turn(0, 0, .06f * a.jolt + .04f * beat);

        // ---- the cage
        float out = wide + (move == 1 ? .125f : .055f) * beat + .22f * swell - .13f * clench + .13f * hold + .35f * blown;
        for (int i = 0; i < 2; i++) {
            float s = i == 0 ? 1 : -1;
            open(i, out + .012f * sin(t * .06f + i) + .13f * Math.max(0, s * twist));
            // One pair to a creak.
            if (stuck) for (int k = 0; k < 5; k++) ribs[i][k].turn(0, s * .16f * spring(seg(change, 14 + k * 7, 17 + k * 7)), 0);
        }
        if (two) {
            // Two of them never went back.
            float off = change < 0 ? 1 : ease(seg(change, 50, 58));
            ribs[0][2].turn(.55f * off, .30f * off, .10f * off + .04f * sin(t * .09f) * off);
            ribs[1][3].turn(-.30f * off, -.22f * off, 0);
        }
        spine.turn(-.012f * beat - .02f * swell, 0, 0);
        arch.size(1 + .03f * beat, 1, 1 + .03f * beat).turn(0, 0, .012f * twist);
        bed.move(0, .35f * beat, 0);

        // ---- its other mouths
        turret.turn(0, (PumpProps.aim() - e.rotationYaw) * PI / 180, 0).move(0, .3f * beat, 0);
        float purse = move == 2 ? load : 0, spit = move == 2 && n >= 1.95f ? env((n + .05f) % 1, 0, .06f, .25f, .6f) : 0;
        for (int i = 0; i < 3; i++) {
            float lips = .15f + .10f * sin(t * .07f + i * 2) + .5f * purse + 1.5f * spit;
            upper[i].move(0, -1.9f * lips, 0).turn(-.35f * lips, 0, 0);
            lower[i].move(0, 1.9f * lips, 0).turn(.35f * lips, 0, 0);
            mouth[i].size(1 + .16f * purse, 1 + .16f * purse, 1 - .05f * purse + .16f * spit);
        }

        // ---- what the plate was for
        raw.show = two && (change < 0 || change > 48);
        raw.size(1 + .16f * beat + .10f * load + .4f * blown);
        plate.show = !two || change >= 0 && change < 66;
        if (change >= 0) {
            float fly = seg(change, 49, 66);
            plate.move(-.3f * shake - 3 * fly, -14 * sin(fly * PI) + 24 * fly * fly, -1.2f * seg(change, 20, 48) - 62 * fly).turn(9 * fly, 0, 3 * fly);
        }
    }

    @Override
    void arrive(EntityRiftMob e, Anim a, float t) {
        // The cage first, shut, like a hand coming up. Then what is in it, which has to be started.
        float cage = 74 * (1 - ease(seg(t, .02f, .44f))), core = 74 * (1 - ease(seg(t, .14f, .54f))), grip = 1 - ease(seg(t, .50f, .66f));
        float up = Math.max(spring(seg(t, .72f, .80f)), .35f * env(t, .555f, .575f, .60f, .64f) + .55f * env(t, .64f, .665f, .69f, .725f));
        // It has been standing with the weight on it. Off, and down for the first time.
        if (t < .74f) press(8 - 13 * ease(seg(t, .60f, .715f)) + 14 * in(seg(t, .715f, .73f)));
        lift(core);
        for (Part p : back) p.y += cage - core;
        for (int s = 0; s < 2; s++) for (int k = 0; k < 5; k++) {
            ribs[s][k].y += cage - core + 20 * (1 - ease(seg(t, .02f + k * .03f, .36f + k * .045f)));
            ribs[s][k].turn(0, (s == 0 ? -1 : 1) * .34f * grip, 0);
        }
        bed.y = 6 * (1 - ease(seg(t, .02f, .12f)));
        heart.size(.70f + .30f * up).turn(.16f * (1 - up), 0, .10f * (1 - up));
        legs.size(.75f + .25f * up, 1, .75f + .25f * up);
    }

    @Override
    void die(EntityRiftMob e, Anim a, float t) {
        float last = tight(since((EntityRiftBoss) e)) * (1 - seg(t, .46f, .62f)), limp = ease(seg(t, .05f, .46f)), let = ease(seg(t, .28f, .52f)), gone = 86 * in(seg(t, .47f, .64f)), away = 84 * in(seg(t, .74f, 1));
        press(-3 + 11 * limp + 2.5f * last);
        heart.size(1 - .30f * limp - .10f * last, 1 - .20f * limp, 1 - .30f * limp - .10f * last).move(0, 7 * limp, 0).turn(.22f * limp, 0, .24f * limp);
        left.size(1 - .10f * last);
        raw.size(1 - .4f * limp);
        for (int i = 0; i < 2; i++) atrium[i].size(1 - .3f * limp).turn(0, 0, (i == 0 ? -1 : 1) * .35f * limp);
        needle.turn(0, 0, -1.2f * limp);
        for (int i = 0; i < 3; i++) {
            // The door of it open, and nobody in.
            leaf[i].turn(-1.2f * let - .5f * last * (1 - let), 0, .12f * let);
            upper[i].move(0, -1.5f * limp, 0);
            lower[i].move(0, 2.6f * limp, 0);
        }
        // The cage lets go of it, from the top down.
        for (int s = 0; s < 2; s++) for (int k = 0; k < 5; k++) {
            float late = (4 - k) * .022f, own = ease(seg(t, .30f + late, .46f + late));
            ribs[s][k].turn(.30f * own, (s == 0 ? 1 : -1) * .85f * own, 0);
            ribs[s][k].y += 70 * in(seg(t, .72f + late, .92f + late * .8f));
        }
        // And it goes back down where it came from, and leaves the way open.
        for (Part p : new Part[]{heart, legs, turret, bed, bellows, head}) p.y += gone;
        for (Part p : back) p.y += away;
    }
}
