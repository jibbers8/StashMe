package com.riftfall.client.render;

import com.riftfall.client.render.MobMesh.Part;
import com.riftfall.entity.BossBrain;
import com.riftfall.entity.EntityRiftMob;
import com.riftfall.entity.MobKind;
import com.riftfall.entity.Tannoy;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.model.ModelHumanoidHead;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;

/** The Head Chef, the Queen and the Caretaker, and the loudspeakers. Built in tools/riftart/bosses.py. */
final class Bosses {
    private Bosses() {}

    /** The heads are only his hands. He is the oven, and he does not open it until halfway. */
    static final class HeadChef extends BossModel {
        private final Part cloche = part("cloche"), stove = part("stove"), door = part("door"), flue = part("flue"), bulb = part("bulb"), head = part("head"), up = part("jawU"), low = part("jawL"),
                tongue = part("tongue"), hat = part("hat"), puff = part("puff"), cleaver = part("cleaver"), pan = part("pan"), fry = part("fry"), maw = part("maw");
        private final Part[] teeth = row("doort", 6), knobs = row("knob", 5), flames = row("flame", 4), leaves = row("leaf", 9), neck = row("neck", 4), roots = row("root", 8), toes = row("toe", 8),
                right = row("armR", 4), left = row("armL", 4), whisk = pair("whisk");
        private final Part[] grip = {part("gripRU"), part("gripRL"), part("gripLU"), part("gripLL")};
        /** Turns of the four lengths of the neck: at rest, down through the floor, hanging, and up in a rage. */
        private static final float[] REST = {-.36f, .10f, .52f, .58f}, DIVE = {1.10f, 1.0f, .60f, .20f}, SLUMP = {.62f, .85f, .75f, .45f}, ROAR = {-.50f, -.28f, .12f, .20f};

        HeadChef() {
            super(MobKind.GRAVEWARDEN);
        }

        /** Each head hangs off four joints, and the last one puts it level again. */
        private void hold(float[] to, float by) {
            for (int i = 0; i < 4; i++) neck[i].rx = mix(neck[i].rx, to[i], by);
        }

        private static void arm(Part[] a, float x0, float x1, float x2, float hand) {
            a[0].turn(x0, 0, 0);
            a[1].turn(x1, 0, 0);
            a[2].turn(x2, 0, 0);
            a[3].turn(hand - x0 - x1 - x2, 0, 0);
        }

        @Override
        void pose(EntityRiftMob e, Anim a, float yaw, float pitch) {
            float t = a.time;
            boolean two = second(e);
            float swat = since(a, 0, 34), chop = since(a, 1, 54), bite = since(a, 2, 56), drawer = since(a, 3, 48), order = since(a, 4, 30), shelf = since(a, 5, 76), change = since(a, BossBrain.CHANGE, BossBrain.CHANGE_TICKS + 6);
            float open = two ? change >= 0 ? spring(seg(change, 32, 39)) : 1 : 0, slump = env(change, 2, 13, 43, 49), rage = env(change, 45, 50, 64, 78), fire = 1 - .85f * slump + rage * .9f;
            cloche.show = false;

            // The walk: roots go over one another in two sets, and the range tips from corner to corner on them.
            float step = a.dist * 2.1f, breath = sin(t * .07f);
            for (int i = 0; i < 8; i++) {
                float s = i < 4 ? -1 : 1, ph = step + (i % 2 == 0 ? 0 : PI) + (i < 4 ? 0 : .6f), raise = Math.max(0, sin(ph)) * a.go;
                roots[i].turn(-.42f * raise - .03f * sin(t * .06f + i) - .22f * rage, s * -.30f * cos(ph) * a.go, 0);
                toes[i].turn(.40f * raise + .3f * rage, 0, 0);
            }
            float hop = env(drawer, 21, 24, 24, 27) + env(order, 5, 7, 7, 9) * .5f + env(order, 12, 14, 14, 16) * .5f;
            stove.move(0, -2.2f * Math.abs(sin(step)) * a.go - 4 * hop - 5 * rage + breath * .25f, 0).turn(.03f * sin(step * 2) * a.go + .06f * rage, 0, .05f * sin(step) * a.go + rage * .03f * sin(t * 2.6f));
            flue.turn(.04f * sin(t * .3f), 0, .05f * breath);

            // The neck.
            for (int i = 0; i < 4; i++) neck[i].rx = REST[i];
            float dive = env(bite, 5, 12, 31, 44), back = env(chop, 22, 32, 41, 52);
            hold(ROAR, Math.max(rage, Math.max(env(bite, 0, 4, 5, 9), env(shelf, 1, 9, 52, 68) * .9f)));
            hold(SLUMP, slump);
            hold(DIVE, dive);
            float loose = 1 - dive, sum = 0;
            for (int i = 0; i < 4; i++) {
                neck[i].turn(sin(t * .055f - i * .8f) * .07f * loose, (yaw * .22f + sin(t * .041f - i * .7f) * .07f) * loose, sin(t * .047f - i * .9f) * .06f * loose + .05f * sin(step - i * .5f) * a.go);
                if (i > 0) neck[i].move(0, -7.5f * dive - .7f * Math.max(0, sin(t * .055f - i)), 0);
                sum += neck[i].rx;
            }
            // He goes down to one side, so as not to be in front of what opens.
            neck[0].turn(0, 2.7f * back + 1.25f * slump, 0);
            // Down, it follows the neck. Otherwise it stays level whatever the neck is doing.
            head.turn(mix(mix(pitch * .8f + .05f, 1.15f, slump), PI / 2, dive) - sum, yaw * .2f * loose, sin(t * .033f) * .10f * loose);
            float say = Math.max(0, sin(t * .9f)) * (env(chop, 0, 3, 14, 18) + env(order, 0, 3, 20, 26) + env(drawer, 0, 3, 10, 16)) * .3f;
            float gape = .10f + .05f * sin(t * .09f) + say + env(bite, 1, 5, 40, 46) * .75f + (env(shelf, 2, 8, 50, 66) + rage) * (.75f + .08f * sin(t * 2.3f)) + env(drawer, 20, 23, 28, 34) * .4f + .18f * a.stun;
            up.turn(-gape * .62f, 0, 0);
            low.turn(gape, 0, 0);
            tongue.turn(-.2f * gape + .10f * sin(t * .2f), .25f * sin(t * .13f) * gape, 0);
            // All the way through the floor, hat too, before he comes up somewhere else.
            head.move(0, 0, -23 * env(bite, 10, 15, 30, 35));
            hat.turn(.05f * sin(t * .055f - 2) - .10f * gape, 0, .05f * sin(t * .047f - 3) + .04f * sin(step) * a.go);
            float steam = 1 + .035f * breath + .10f * gape;
            puff.size(1 + .05f * gape - .02f * breath, steam, 1 + .05f * gape - .02f * breath);
            for (int i = 0; i < 2; i++) whisk[i].turn(0, 0, (i == 0 ? -1 : 1) * (.07f * sin(t * .11f) - .35f * gape));

            // The hands. The right one has the cleaver, the left one the pan.
            float droop = slump * .9f;
            float lift1 = env(chop, 2, 15, 17, 20), down1 = env(chop, 17, 20, 24, 30), lift2 = env(chop, 23, 32, 35, 38), down2 = env(chop, 35, 38, 43, 52);
            float both = env(drawer, 2, 17, 20, 24), slam = env(drawer, 20, 24, 30, 42), clap = hit(order, 7, 4) + hit(order, 14, 4), toss = env(shelf, 2, 10, 54, 68), sway = sin(t * .06f), sway2 = sin(t * .06f + 1.7f);
            float r = Math.max(Math.max(lift1, lift2), Math.max(both, rage)), h = Math.max(Math.max(down1, down2), slam);
            right[0].turn(0, PI * back, -.34f + .5f * clap - .25f * droop);
            right[1].turn(0, 0, .14f + .05f * sway);
            arm(right, .10f - .45f * r + .75f * h + droop + .2f * clap - .3f * toss, .42f - .5f * r + .55f * h + droop + .04f * sway - .3f * toss, .55f - .8f * r + .40f * h + .5f * droop - .4f * toss,
                    .12f + .08f * sway2 - 1.5f * r + .75f * h + .9f * droop - (.6f + .5f * sin(t * .7f)) * toss);
            float cock = env(swat, 0, 9, 11, 15), sweep = env(swat, 11, 16, 20, 32), l = Math.max(both, rage);
            left[0].turn(0, -1.25f * cock + 1.15f * sweep, .34f - .5f * clap + .25f * droop);
            left[1].turn(0, 0, -.14f + .05f * sway2);
            arm(left, .10f - .45f * l + .75f * slam + droop + .55f * (cock + sweep) + .2f * clap - .3f * toss, .42f - .5f * l + .55f * slam + droop + .3f * (cock + sweep) + .04f * sway2 - .3f * toss,
                    .55f - .8f * l + .4f * slam + .5f * droop - .2f * (cock + sweep) - .4f * toss, .06f * sway - .8f * l + .4f * slam + .5f * droop - (.6f - .5f * sin(t * .7f)) * toss);
            pan.turn(0, 0, -1.1f * cock + .9f * sweep);
            cleaver.turn(-.12f + .06f * sway, 0, 0);
            for (int i = 0; i < 4; i++) grip[i].turn(i % 2 == 0 ? -.10f : .10f, 0, 0);
            fry.size(1, (.8f + .3f * sin(t * .8f)) * fire, 1);
            for (int i = 0; i < 4; i++) flames[i].size(1, Math.max(.05f, fire * (.75f + .3f * sin(t * .63f + i * 2) + .8f * hop)), 1).turn(0, t * .05f + i, 0);
            for (int i = 0; i < 9; i++) leaves[i].turn(.05f * sin(t * .08f + i * 1.3f) - .20f * rage + .14f * slump, .04f * sin(t * .05f + i), 0);

            // And the one who has been doing the talking.
            float jaw = open * (1.32f + .13f * sin(t * .16f) + .22f * rage + .25f * say - .55f * env(drawer, 16, 22, 26, 34));
            door.turn(jaw, 0, 0);
            for (int i = 0; i < 6; i++) teeth[i].turn(-1.15f * open, 0, 0);
            for (int i = 0; i < 5; i++) {
                float seen = two ? change >= 0 ? spring(seg(change, 37 + i * 2, 43 + i * 2)) : 1 : 0;
                boolean shut = seen == 1 && (t + i * 17) % 90 < 4;
                knobs[i].turn(0, PI * seen + (seen == 1 ? yaw * .4f : 0), seen == 1 ? 0 : sin(t * .02f + i * 2) * .8f * (1 - seen)).size(1 + .22f * seen, shut ? .2f : 1 + .22f * seen, 1 + .22f * seen);
            }
            maw.size(1, 1, 1 + .02f * sin(t * .3f));
        }

        @Override
        void arrive(EntityRiftMob e, Anim a, float t) {
            // Comes up from below under a cover, all of him folded in on the hob.
            float under = 48 * (1 - ease(seg(t, 0, .32f))), off = in(seg(t, .355f, .54f)), rattle = hit(t, .345f, .035f);
            cloche.show = t < .6f;
            cloche.move(6 * off, under - 118 * off - 2 * rattle, 20 * off).turn(-1.9f * off, 0, .10f * rattle + .9f * off);
            stove.move(0, under, 0);
            float tall = spring(seg(t, .42f, .66f)), hands = spring(seg(t, .50f, .72f)), feet = ease(seg(t, .38f, .52f));
            for (int i = 0; i < 4; i++) {
                neck[i].turn((1 - tall) * (i % 2 == 0 ? .5f : -.5f), 0, 0);
                if (i > 0) neck[i].move(0, 7 * (1 - tall), 0);
            }
            neck[0].size(.34f + .66f * tall);
            for (int i = 0; i < 2; i++) (i == 0 ? right : left)[0].size(Math.max(.02f, .1f + .9f * hands));
            for (int i = 0; i < 8; i++) roots[i].size(.55f + .45f * feet, 1, .45f + .55f * feet);
            for (int i = 0; i < 9; i++) leaves[i].turn(-1.1f * (1 - feet), 0, 0);
            // The hat goes up last.
            float pop = spring(seg(t, .68f, .78f));
            puff.size(1, .12f + .88f * pop, 1);
            float roar = env(t, .76f, .82f, .92f, 1);
            up.turn(-.55f * roar, 0, 0);
            low.turn(.8f * roar, 0, 0);
            neck[1].turn(-.35f * roar, 0, 0);
            neck[2].turn(-.30f * roar, 0, 0);
        }

        @Override
        void die(EntityRiftMob e, Anim a, float t) {
            float shock = env(t, 0, .04f, .10f, .18f), limp = ease(seg(t, .12f, .36f)), fall = in(seg(t, .20f, .44f)), out = 1 - seg(t, .06f, .34f), bump = hit(t, .46f, .03f);
            hold(ROAR, shock);
            hold(DIVE, fall * .86f);
            float sum = 0;
            for (int i = 0; i < 4; i++) sum += neck[i].rx;
            // Chin on the floor in front of the oven, hat still on.
            head.rx = mix(-sum, -sum + .22f, fall);
            head.turn(-.8f * shock - .2f * bump, 0, .35f * fall);
            up.turn(-.5f * shock, 0, 0);
            low.turn(.7f * shock - .1f * fall, 0, 0);
            for (int i = 0; i < 2; i++) {
                Part[] arm = i == 0 ? right : left;
                float s = i == 0 ? -1 : 1, late = in(seg(t, .16f + i * .08f, .40f + i * .08f));
                arm[0].turn(.2f * late, 0, s * 1.15f * late);
                arm[1].turn(.2f * late, 0, s * .55f * late);
                arm[2].turn(.1f * late, 0, s * .35f * late);
            }
            cleaver.turn(.6f * limp, 0, 0);
            pan.turn(.8f * limp, 0, 0);
            fry.size(1, Math.max(.02f, out), 1);
            for (int i = 0; i < 4; i++) flames[i].size(1, Math.max(.02f, out), 1);
            // He shuts the door himself.
            door.turn(-door.rx * ease(seg(t, .30f, .37f)), 0, 0);
            for (int i = 0; i < 5; i++) knobs[i].size(1, 1 - .85f * ease(seg(t, .24f + i * .02f, .32f + i * .02f)), 1);
            // The hat has one more go at staying up.
            float slip = in(seg(t, .50f, .62f));
            hat.move(-13 * slip, -4 * hit(t, .55f, .05f) + 3 * slip, -3 * slip).turn(0, 0, -1.35f * slip);
            puff.size(1, 1 - .45f * ease(seg(t, .60f, .80f)), 1);
            for (int i = 0; i < 9; i++) leaves[i].turn(.35f * limp, 0, 0);
            lift(62 * in(seg(t, .80f, 1)));
        }
    }

    /** She drags the data centre about behind her. Halfway through she stops responding, and is turned off and on again. */
    static final class Queen extends BossModel {
        private final Part body = part("body"), neck = part("neck"), head = part("head"), crown = part("crown"), plug = part("plug"), arc = part("arc"), cab = part("cab"), hips = part("hips");
        private final Part[] cables = row("cable", 5), ab = row("ab", 5), legs = row("leg", 6), thighs = row("thigh", 6), shins = row("shin", 6), feet = row("foot", 6), rows = row("row", 8),
                on = pair("on"), off = pair("off"), mand = pair("mand"), ant = pair("ant"), ant2 = pair("ant2"), doors = pair("cab"), eye = pair("eye");
        private final Part[] wait = {part("waitR0"), part("waitR1"), part("waitR2"), part("waitR3"), part("waitL0"), part("waitL1"), part("waitL2"), part("waitL3")};
        private final Part[] wings = {part("wingR0"), part("wingR1"), part("wingL0"), part("wingL1")};

        Queen() {
            super(MobKind.FORGEMASTER);
        }

        /** 0 looking, 1 blue, 2 thinking about it. */
        private void screens(int what, float t) {
            for (int i = 0; i < 2; i++) {
                on[i].show = what == 0;
                off[i].show = what == 1;
            }
            int lit = (int) (t * .28f) & 3;
            for (int i = 0; i < 8; i++) wait[i].show = what == 2 && (i & 3) != (i < 4 ? lit : 3 - lit);
        }

        @Override
        void pose(EntityRiftMob e, Anim a, float yaw, float pitch) {
            float t = a.time;
            boolean two = second(e);
            float stab = since(a, 0, 34), sting = since(a, 1, 66), staff = since(a, 2, 50), cross = since(a, 3, 52), more = since(a, 4, 30), post = since(a, 5, 80), change = since(a, BossBrain.CHANGE, BossBrain.CHANGE_TICKS + 6);
            float crash = env(change, 5, 13, 45, 53), up = two ? change >= 0 ? ease(seg(change, 48, 60)) : 1 : 0, rage = env(change, 47, 52, 64, 78);
            cab.show = false;
            screens(change >= 0 && change < 34 ? change < 6 && ((int) change & 1) == 0 ? 0 : 1 : change >= 34 && change < 47 || more >= 0 && more < 20 ? 2 : 0, t);

            float curl = env(sting, 3, 18, 48, 62), drive = env(sting, 19, 22, 40, 50), over = env(staff, 2, 11, 32, 46), crouch = env(cross, 2, 14, 27, 42), rear = env(post, 2, 12, 56, 74);
            float step = a.dist * 2.6f, go = a.go * (1 - up), hover = up * (sin(t * .11f) * 1.8f);
            body.move(sin(step) * .8f * go, -13 * up - hover - 9 * curl + 9 * drive + 8 * crouch + 22 * crash - 6 * rage - Math.abs(sin(step)) * 1.2f * go + sin(t * .06f) * .6f, 0)
                    .turn(.16f * over + .30f * crouch + .34f * crash - .24f * rear - .30f * rage + .10f * up * a.go + sin(t * .05f) * .02f, 0, sin(step) * .04f * go + .10f * crash + up * .05f * sin(t * .07f));

            // Head: keeps looking at you whatever she does with the rest.
            neck.turn(pitch * .3f - .16f * over - .30f * crouch - .20f * crash + .1f * rear, yaw * .35f, 0);
            head.turn(pitch * .5f - .12f * crash - .2f * rage, yaw * .45f, .07f * sin(t * .037f) + .34f * crash + (more >= 0 ? .25f * env(more, 0, 4, 16, 22) : 0));
            for (int i = 0; i < 2; i++) {
                float s = i == 0 ? -1 : 1, chew = Math.max(0, sin(t * .5f + i)) * .10f + (rage + over + rear) * (.35f + .15f * sin(t * 1.7f));
                mand[i].turn(0, 0, s * -chew);
                ant[i].turn(.12f * sin(t * .13f + i * 2) - .7f * env(more, 0, 5, 18, 26) + .7f * crash, 0, s * (.10f * sin(t * .10f + i) + .2f * rear * sin(t * 2.2f)));
                ant2[i].turn(.15f * sin(t * .19f + i * 1.4f) - .5f * env(more, 0, 5, 18, 26) + .3f * crash, 0, 0);
                eye[i].size(1 + .03f * rage);
            }
            crown.turn(.02f * sin(t * .3f), 0, 0);

            // The four she stands on, in two pairs, and the two in front.
            hips.turn(-body.rx * .8f, 0, 0);
            for (int i = 0; i < 6; i++) {
                float s = i < 3 ? -1 : 1;
                int j = i % 3;
                if (j == 0) {
                    float mine = i == 3 ? 1 : 0, raise = env(stab, 0, 9, 12, 15) * mine + .8f * rage + .5f * rear + env(more, 0, 5, 14, 20) * .3f, jab = env(stab, 12, 16, 20, 32) * mine;
                    legs[i].turn(0, s * (.10f + .05f * sin(t * .08f + i)) - s * .35f * jab, 0);
                    thighs[i].turn(.10f * sin(t * .09f + i * 2) - 1.0f * raise + .75f * jab + .5f * crash - .4f * crouch, 0, 0);
                    shins[i].turn(.12f * sin(t * .11f + i) + .5f * raise - 1.0f * jab + .7f * crash + .3f * up, 0, 0);
                } else {
                    float ph = step + ((i < 3) == (j == 1) ? 0 : PI), raise = Math.max(0, sin(ph)) * go, splay = crash * .55f + crouch * .28f - (curl - drive) * .16f;
                    legs[i].turn(0, s * -.32f * cos(ph) * go, 0);
                    // In the air they hang and trail.
                    thighs[i].turn(-.40f * raise + splay + up * (.42f + .06f * sin(t * .09f + i)), 0, 0);
                    shins[i].turn(.35f * raise - splay * 1.5f + up * (.35f + .08f * sin(t * .09f + i * 2)), 0, 0);
                    feet[i].turn(splay * .8f + up * .4f, 0, 0);
                }
            }

            // The hive.
            float[] under = {-.10f, -.50f, -.62f, -.60f, -.45f}, high = {.42f, .46f, .50f, .50f, .55f};
            for (int i = 0; i < 5; i++) {
                float pulse = .5f + .5f * sin(t * .063f - i * .8f), shot = i > 0 ? hit(staff, 14 + i, 5) + hit(staff, 28 + i, 5) * (two ? 1 : 0) : 0;
                ab[i].turn(under[i] * curl + high[i] * over + .02f * sin(t * .05f - i * .7f) + up * (.05f * sin(t * .10f - i * .8f) - (i < 3 ? .10f : 0)) + (i == 0 ? .25f * crash : 0),
                        .05f * sin(t * .04f - i * .9f) + .09f * sin(step - i * .7f) * a.go, .02f * sin(t * .045f - i));
                float s = 1 + .022f * pulse * (1 - crash) + .10f * shot;
                ab[i].size(s, s, 1 + .03f * shot);
            }
            float live = Math.max(env(sting, 14, 20, 48, 56), Math.max(rage, .001f));
            arc.show = live > .1f || two && ((int) (t / 3) % 11) == 0;
            arc.size(.6f + live + .3f * sin(t * 3), .6f + live, .5f + live).turn(0, 0, t * 1.7f);
            plug.turn(0, 0, .1f * sin(t * .07f));

            // Wings: folded until they are needed, and a blur when they are.
            float buzz = Math.max(up, Math.max(over * .7f, Math.max(rear * .8f, rage))) * (1 - crash);
            for (int i = 0; i < 4; i++) {
                float s = i < 2 ? -1 : 1, fore = i % 2 == 0 ? 1 : -1;
                wings[i].turn(-.10f * buzz + .12f * crash, s * (.10f * (1 - buzz) + .02f * sin(t * .05f + i)), s * (sin(t * 2.35f + i * .6f) * .40f * buzz + .9f * crash + .05f * sin(t * .07f) - .10f * fore * buzz));
            }
            // She has pulled the wiring out of the ceiling with her.
            for (int i = 0; i < 5; i++) {
                float torn = two ? change >= 0 ? spring(seg(change, 49 + i, 58 + i)) : 1 : 0;
                cables[i].size(1, 1 - .80f * torn, 1).turn(torn * (-.9f - .2f * (i % 3)) + .02f * sin(t * .06f + i) + .10f * torn * sin(t * .4f + i * 2) + .05f * crouch * sin(t * 1.9f + i), 0, torn * (i - 2) * .35f + .02f * sin(t * .05f + i * 2));
            }
        }

        @Override
        void arrive(EntityRiftMob e, Anim a, float t) {
            // One more cabinet, until it finds something on every shelf.
            cab.show = t < .97f;
            float up = 1 - ease(seg(t, 0, .10f)), open = spring(seg(t, .55f, .72f)), away = in(seg(t, .78f, .96f));
            cab.move(0, 56 * up + 58 * away, 0);
            boolean flicker = t > .50f && t < .56f && ((int) (t * 160) & 1) == 0;
            for (int i = 0; i < 8; i++) rows[i].show = t > .08f + i * .058f && t < .60f && !flicker;
            for (int i = 0; i < 2; i++) doors[i].turn(0, (i == 0 ? 1 : -1) * 2.0f * open, 0);
            float grow = spring(seg(t, .58f, .82f));
            body.show = t > .56f;
            body.size(.26f + .74f * grow);
            body.move(0, 10 * (1 - grow), 4 * (1 - grow));
            for (int i = 0; i < 4; i++) wings[i].turn(0, (i < 2 ? -1 : 1) * 1.1f * (1 - grow), 0);
            for (int i = 0; i < 6; i++) {
                thighs[i].turn(-.75f * (1 - grow), 0, 0);
                shins[i].turn(1.3f * (1 - grow), 0, 0);
            }
            for (int i = 1; i < 5; i++) ab[i].turn(-.7f * (1 - grow), 0, 0);
            screens(t < .74f ? 2 : 0, t * 100);
            float cry = env(t, .82f, .86f, .94f, 1);
            body.turn(-.28f * cry, 0, 0);
            for (int i = 0; i < 2; i++) mand[i].turn(0, 0, (i == 0 ? 1 : -1) * .6f * cry);
        }

        @Override
        void die(EntityRiftMob e, Anim a, float t) {
            float shock = env(t, 0, .04f, .16f, .24f), fall = in(seg(t, .20f, .44f)), bump = hit(t, .47f, .035f), curl = ease(seg(t, .46f, .68f));
            screens(t < .05f && ((int) (t * 200) & 1) == 0 ? 0 : 1, t);
            body.y = mix(body.y - 12 * shock, 25 - 3 * bump, fall);
            body.turn(-.4f * shock + .55f * fall, 0, .30f * fall);
            // Face up, so that it can be read.
            neck.turn(.10f * fall, 0, 0);
            head.turn(-.42f * fall - .4f * shock, 0, .35f * fall);
            for (int i = 0; i < 6; i++) {
                float s = i < 3 ? -1 : 1;
                // Legs draw in, the way they do.
                thighs[i].turn((i % 3 == 0 ? .3f : .62f) * fall - 1.15f * curl, 0, 0);
                shins[i].turn(-.75f * fall + 2.1f * curl, 0, 0);
                legs[i].turn(0, s * .15f * sin(t * 90 + i) * shock, 0);
            }
            for (int i = 0; i < 4; i++) wings[i].turn(.2f * fall, 0, (i < 2 ? -1 : 1) * (.95f + i % 2 * .2f) * fall);
            for (int i = 0; i < 5; i++) {
                ab[i].turn(i == 0 ? .15f * fall : 0, 0, (i % 2 == 0 ? .06f : -.08f) * fall);
                cables[i].size(1, 1 - .82f * seg(t, .02f + i * .02f, .14f + i * .02f) * (second(e) ? 0 : 1), 1).turn(-.6f * fall, 0, (i - 2) * .4f * fall);
            }
            for (int i = 0; i < 2; i++) ant[i].turn(1.1f * fall, 0, 0);
            arc.show = t < .4f && ((int) (t * 90) & 1) == 0;
            crown.move(4 * in(seg(t, .56f, .66f)), 5 * in(seg(t, .56f, .66f)), -3 * in(seg(t, .56f, .66f))).turn(0, 0, .9f * in(seg(t, .56f, .66f)));
            lift(48 * in(seg(t, .82f, 1)));
        }
    }

    /** A block of flats with somebody in the lodge. It looks out of all of its windows. */
    static final class Caretaker extends BossModel {
        private final Part base = part("base"), roof = part("roof"), neck = part("neck"), head = part("head"), door = part("door"), flap = part("flap"), knock = part("knock"), spy = part("spy"), porch = part("porch"),
                lamp = part("lamp"), beard = part("beard"), tank = part("tank");
        private final Part[] floors = row("st", 5), eyes = row("eye", 12), irises = row("iris", 12), lids = row("lid", 12), arms = pair("arm"), fores = pair("fore"), hands = pair("hand"), hair = row("hair", 11), suns = row("sun", 3);
        private final Part[][] fins = {row("finR", 5), row("finL", 5)}, tips = {row("tipR", 5), row("tipL", 5)};
        private static final ModelHumanoidHead FACE = new ModelHumanoidHead();
        /** How far the lodge is above the step, so that much of it can be under the floor with only the front door showing. */
        private static final float LODGE = 68;

        Caretaker() {
            super(MobKind.SOVEREIGN);
            give = .06f;
        }

        /** How far open each window is, before anything is asked of it. */
        private static float idle(int i, float t) {
            float beat = (t + i * 53) % (110 + i * 9);
            // Some are out, and one or two are only ever half up.
            return beat < 5 ? 0 : i % 5 == 3 ? .35f : i == 8 ? 0 : 1;
        }

        private void open(int i, float o) {
            lids[i].size(1, 1 - .90f * clamp(o, 0, 1.05f), 1);
        }

        @Override
        void pose(EntityRiftMob e, Anim a, float yaw, float pitch) {
            float t = a.time;
            boolean two = second(e);
            float call = since(a, 1, 52), post = since(a, 2, 80), seek = since(a, 3, 92), dark = since(a, 4, 80), street = since(a, 5, 80), change = since(a, BossBrain.CHANGE, BossBrain.CHANGE_TICKS + 6);
            float out = two ? change >= 0 ? ease(seg(change, 38, 47)) : 1 : 0, still = env(change, 2, 10, 44, 49), rage = env(change, 47, 51, 64, 78);

            // A house call: straight down, and up through the floor somewhere else.
            float rise = call >= 0 ? spring(seg(call, 1, 11)) : 1;
            base.move(0, 98 * (1 - rise), 0);
            float step = a.dist * 1.5f, wide = env(post, 3, 12, 60, 74), search = env(seek, 2, 14, two ? 72 : 46, two ? 88 : 62), hush = env(dark, 0, 9, 53, 56), burst = env(dark, 53, 57, 64, 78),
                    lift = env(call, 5, 14, 17, 20), slap = env(call, 17, 20, 26, 38), stamp = two ? env(call, 24, 32, 34, 37) : 0, down = two ? env(call, 34, 37, 41, 52) : 0;

            // Stooped, because it was built for a street and not a room. It sways like something with a lot of floors.
            float stoop = 1 + .55f * hush + .8f * slap + .7f * down - 1.1f * lift - .9f * rage - .8f * stamp - .6f * burst - .5f * search + .35f * still + (two ? .15f : 0), sum = 0;
            for (int i = 0; i < 5; i++) {
                float bend = (i == 0 ? .02f : .06f + i * .032f) * stoop + .012f * sin(t * .045f - i * .6f) + .02f * sin(step * 2 - i * .5f) * a.go;
                // Its floors go round, one one way and the next the other, and come home again.
                float twist = post >= 0 && i > 0 ? (i % 2 == 0 ? 1 : -1) * 2 * PI * ease(seg(post, 5, 68)) : 0;
                floors[i].turn(bend, yaw * .05f + twist, .016f * sin(t * .039f - i * .7f) + .045f * sin(step - i * .45f) * a.go);
                floors[i].move(0, -.5f * Math.max(0, sin(t * .063f - i * .9f)) - 1.6f * hit(change, 50 + i * 2, 4) + (call >= 0 ? 5 * (1 - spring(seg(call, 2 + i, 12 + i))) : 0), 0);
                sum += bend;
            }
            float cap = .08f * stoop;
            roof.turn(cap, yaw * .06f, .012f * sin(t * .039f - 4));
            sum += cap + .1f;
            for (int i = 0; i < 10; i++) if (i != 0) root(i, t, step, a.go);

            // Every window it has.
            for (int i = 0; i < 12; i++) {
                float o = idle(i, t);
                o = Math.max(o, Math.max(Math.max(lift, slap), Math.max(Math.max(search, wide), Math.max(rage, burst))));
                if (change >= 0) o *= change < 47 ? 1 - ease(seg(change, 2 + i * 1.6f, 7 + i * 1.6f)) : ease(seg(change, 47, 50));
                o *= 1 - hush;
                open(i, o);
                float far = search > .1f ? sin(t * .33f) : clamp(yaw * 1.6f + .15f * sin(t * .031f + i), -1, 1);
                irises[i].move(1.9f * far, clamp(pitch * 2.2f + .5f, -.8f, 1), 0).size(1 + .4f * (rage + burst), 1, 1);
            }

            // The lodge, which is what it calls its face.
            head.turn(-sum + pitch * .7f + .10f + .22f * still, yaw * .75f + search * .7f * sin(t * .13f), .05f * sin(t * .029f) + .10f * still);
            neck.move(0, -1.2f * Math.max(0, sin(t * .05f)), 0);
            float say = Math.max(0, sin(t * 1.05f)) * wide + (rage + burst + slap) * .9f + .12f * Math.max(0, sin(t * .11f));
            flap.turn(-1.15f * clamp(say, 0, 1), 0, 0);
            knock.turn(-.9f * (hit(change, 25, 2) + hit(change, 29.6f, 2) + hit(change, 34.2f, 2)) - .1f * a.go * Math.abs(sin(step)), 0, 0);
            door.turn(0, -out * (1.75f + .16f * sin(t * .07f) + .3f * rage), 0);
            spy.size(1, (t % 97) < 4 ? .15f : 1, 1);
            porch.turn(.04f * sin(t * .05f) - .25f * rage, 0, 0);
            lamp.turn(.10f * sin(t * .09f), 0, .14f * sin(t * .07f)).size(hush > .5f ? .9f : 1);
            for (int i = 0; i < 11; i++) hair[i].turn(.10f * sin(t * .07f + i * .9f) - .12f * a.go, 0, .06f * sin(t * .06f + i * 1.7f));
            beard.turn(sum * .4f, 0, 0);
            tank.turn(.02f * sin(t * .045f - 3), 0, .03f * sin(t * .039f - 4));
            for (int i = 0; i < 3; i++) suns[i].turn(.05f * sin(t * .05f + i), 0, .06f * sin(t * .041f + i * 2));

            // Arms hang, so forward is a turn the other way.
            for (int i = 0; i < 2; i++) {
                float s = i == 0 ? -1 : 1, sway = sin(t * .05f + i * 1.9f), mine = i == 0 ? 1 : 0;
                float throwing = env(street, 2, 9, 56, 72) * (.5f + .5f * sin(t * .55f + i * PI)), raise = lift * mine + stamp, slam = slap * mine + down;
                arms[i].turn(-sum * .7f - .10f - .10f * sway - .30f * sin(step + i * PI) * a.go - 2.4f * raise - .95f * slam - 2.5f * search - 1.6f * rage - 1.2f * burst - 1.7f * throwing - .9f * hush - .1f * still, 0,
                        -s * (.10f + .04f * sway + 1.15f * wide + .55f * rage + .45f * burst - .20f * search - .25f * hush));
                fores[i].turn(-.42f - .08f * sway - .5f * raise + .35f * slam - .2f * search - .9f * hush - .5f * throwing + .30f * wide + .2f * still, 0, 0);
                hands[i].turn(.16f + .06f * sway + .5f * raise - .55f * slam + .3f * search + .4f * throwing, 0, 0);
                for (int k = 0; k < 5; k++) {
                    float grip = .10f + .07f * sin(t * .08f + k * .9f + i * 2) - .45f * (raise + rage + wide + search) + .5f * hush + .30f * still;
                    fins[i][k].turn(k == 4 ? -.3f * grip : -grip, 0, k == 4 ? 0 : (k - 1.5f) * .10f * (raise + slam + wide + rage));
                    tips[i][k].turn(-grip * 1.2f, 0, 0);
                }
            }
        }

        private final Part[] roots = roots();

        private Part[] roots() {
            Part[] r = new Part[10];
            for (int i = 0; i < 10; i++) r[i] = mesh.has("root" + i) ? part("root" + i) : null;
            return r;
        }

        private void root(int i, float t, float step, float go) {
            if (roots[i] == null) return;
            float ph = step * 1.6f + i * 2.2f;
            roots[i].turn(-.30f * Math.max(0, sin(ph)) * go - .02f * sin(t * .05f + i), .22f * cos(ph) * go, 0);
        }

        /** Whoever is looking sees who is in. Nobody else at the table sees the same face. */
        @Override
        void inside(EntityRiftMob e, Anim a, float age) {
            if (door.ry > -.2f) return;
            AbstractClientPlayer me = Minecraft.getMinecraft().thePlayer;
            if (me == null) return;
            for (int i = 0; i < mesh.anchors.size(); i++) {
                MobMesh.Anchor n = mesh.anchors.get(i);
                if (!n.kind.equals("face")) continue;
                float t = a.time, near = ease(seg(-door.ry, .2f, 1.7f)), dead = seg(a.dead, .1f, .3f);
                GlStateManager.pushMatrix();
                n.place();
                GlStateManager.translate(1.1f * sin(t * .043f), 4.2f + .5f * sin(t * .09f), 3.5f - 5.2f * near);
                Minecraft.getMinecraft().getTextureManager().bindTexture(me.getLocationSkin());
                // The hall light is on.
                float block = OpenGlHelper.lastBrightnessX, sky = OpenGlHelper.lastBrightnessY;
                OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 225 - 110 * dead, sky);
                // It has nearly got the way you hold your head.
                GlStateManager.rotate(9 * sin(t * .037f) + ((int) (t / 9) % 13 == 0 ? 14 : 0), 0, 0, 1);
                FACE.render(null, 0, 0, 0, 12 * sin(t * .05f), 6 * sin(t * .061f) + 22 * dead, 1.18f);
                OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, block, sky);
                GlStateManager.popMatrix();
                Minecraft.getMinecraft().getTextureManager().bindTexture(mesh.texture);
            }
        }

        @Override
        void arrive(EntityRiftMob e, Anim a, float t) {
            // A front door, by itself, with the light on. Then the rest of the address.
            float first = ease(seg(t, 0, .06f)), k = seg(t, .40f, .83f) * 5, whole = (float) Math.floor(k), storey = Math.min(5, whole + ease(clamp((k - whole) * 1.5f, 0, 1))) / 5, straight = 1 - ease(seg(t, .82f, .96f));
            base.move(0, 34 * (1 - first) + LODGE * (1 - storey), 0);
            for (int i = 0; i < 5; i++) floors[i].rx *= 1 - straight;
            roof.rx *= 1 - straight;
            head.rx = mix(head.rx, -.1f, straight);
            head.ry *= 1 - straight * .7f;
            knock.turn(-.9f * (hit(t, .080f, .018f) + hit(t, .120f, .018f) + hit(t, .160f, .018f)), 0, 0);
            flap.turn(-1.0f * env(t, .22f, .25f, .36f, .39f), 0, 0);
            spy.size(1, t < .2f ? .1f : 1, 1);
            for (int i = 0; i < 12; i++) open(i, idle(i, a.time) * ease(seg(t, .84f + i * .008f, .88f + i * .008f)));
            float cry = env(t, .84f, .90f, .95f, 1);
            for (int i = 0; i < 2; i++) {
                arms[i].turn(-1.1f * cry + .35f * straight, 0, (i == 0 ? 1 : -1) * .35f * cry);
                fores[i].turn(-.5f * cry, 0, 0);
            }
        }

        @Override
        void die(EntityRiftMob e, Anim a, float t) {
            float shock = env(t, 0, .04f, .08f, .16f), limp = ease(seg(t, .12f, .40f)), sink = ease(seg(t, .50f, .78f)), gone = in(seg(t, .88f, 1)), up = ease(seg(t, .50f, .66f));
            // Everybody turns in, one after another.
            for (int i = 0; i < 12; i++) open(i, (shock > .1f ? 1 : idle(i, 60)) * (1 - ease(seg(t, .04f + i * .038f, .075f + i * .038f))));
            float sum = 0;
            for (int i = 0; i < 5; i++) {
                floors[i].turn(-.10f * shock + .05f * limp, 0, .03f * sin(t * 60 + i) * shock);
                floors[i].rx *= 1 - up;
                sum += floors[i].rx;
            }
            roof.rx *= 1 - up;
            head.rx = mix(-sum - roof.rx - .1f, -.1f, up) + .28f * limp * (1 - up);
            head.ry *= 1 - limp;
            base.move(0, LODGE * sink + 40 * gone, 0);
            for (int i = 0; i < 2; i++) {
                arms[i].rx = mix(arms[i].rx, -sum * .8f, limp);
                arms[i].rz = mix(arms[i].rz, 0, limp);
                fores[i].turn(.35f * limp, 0, 0);
                hands[i].turn(.3f * limp, 0, 0);
                for (int k = 0; k < 5; k++) tips[i][k].turn(.5f * limp, 0, 0);
            }
            // It shows you out.
            door.ry = mix(door.ry, -1.3f, ease(seg(t, .1f, .3f))) * (1 - ease(seg(t, .76f, .86f)));
        }
    }

    /** What the city makes its announcements with, in flower. It loses petals, then the use of its horns, and does not stop talking. */
    static final class Loudspeaker extends BossModel {
        private final Part pole = part("pole"), top = part("top"), lamp = part("lamp"), base = part("base");
        private final Part[] horns = row("horn", 4), voices = row("voice", 4), wires = row("wire", 3);
        private final Part[][] petals = {row("petal0_", 8), row("petal1_", 8), row("petal2_", 8), row("petal3_", 8)};

        Loudspeaker() {
            super(MobKind.ANCHOR);
            give = .3f;
        }

        @Override
        void pose(EntityRiftMob e, Anim a, float yaw, float pitch) {
            float t = a.time, worn = 1 - health(e), fit = worn * worn * sin(t * 2.7f);
            // Loud when it has something to say to you. The rest of the time it mutters, in sentences with a breath between them.
            boolean said = Tannoy.talking(e);
            float talk = said || (t % 74) < 58 ? (said ? .5f : .2f) + (said ? .7f : .3f) * Math.abs(sin(t * .43f) * sin(t * .19f + 1)) : 0;
            pole.turn(.03f * sin(t * .06f) + .06f * fit, 0, .16f * worn + .04f * sin(t * .05f) + .05f * fit);
            top.turn(0, .10f * sin(t * .04f) + .25f * fit, 0);
            boolean blink = (t % (worn > .6f ? 8 : 20)) < (worn > .6f ? 4 : 10);
            lamp.size(blink ? 1.12f : .92f);
            for (int i = 0; i < 4; i++) {
                // Three of them give out in turn. The last goes on to the end.
                float broke = i == 3 ? 0 : clamp((worn - .28f - i * .22f) / .05f, 0, 1), loud = talk * (1 - .8f * broke) * (1 + .2f * fit);
                horns[i].turn(broke * (1.05f - .1f * i) + .05f * sin(t * .2f + i * 2) * broke, 0, broke * (i % 2 == 0 ? .3f : -.3f)).size(1 + .07f * loud, 1 + .07f * loud, 1 + .10f * loud);
                voices[i].show = broke < .5f || ((int) (t / 2) % 7) == 0;
                voices[i].size(.7f + .8f * loud);
                for (int k = 0; k < 8; k++) {
                    int rank = (i * 5 + k * 11) % 32;
                    petals[i][k].show = worn < (rank + 7) / 40f;
                    petals[i][k].turn(.28f - .62f * loud + .06f * sin(t * .3f + k) + .5f * broke, 0, 0);
                }
            }
            for (int i = 0; i < 3; i++) {
                wires[i].show = worn > .28f + i * .22f;
                wires[i].turn(.3f * sin(t * .7f + i), .2f * sin(t * .5f + i), 0);
            }
        }

        @Override
        void arrive(EntityRiftMob e, Anim a, float t) {}

        @Override
        void die(EntityRiftMob e, Anim a, float t) {
            float over = in(seg(t, .05f, .38f)), bump = hit(t, .44f, .06f), off = ease(seg(t, .1f, .5f));
            pole.turn(.25f * over, 0, 1.38f * over - .10f * bump);
            for (int i = 0; i < 4; i++) {
                horns[i].turn(.8f * off, 0, (i - 1.5f) * .4f * off).size(1 - .1f * off);
                voices[i].show = i == 3 && t < .6f && ((int) (t * 34) & 1) == 0;
                for (int k = 0; k < 8; k++) petals[i][k].turn(.9f * off, 0, 0).size(1 - .5f * seg(t, .3f, .9f));
            }
            lamp.size(t < .5f && ((int) (t * 40) & 1) == 0 ? 1.1f : .8f);
            base.turn(0, 0, .05f * over);
        }
    }
}
