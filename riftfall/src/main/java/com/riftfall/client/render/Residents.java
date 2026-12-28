package com.riftfall.client.render;

import com.riftfall.client.render.MobMesh.Part;
import com.riftfall.entity.BossBrain;
import com.riftfall.entity.EntityRiftMob;
import com.riftfall.entity.MobKind;
import com.riftfall.entity.ResidentsBrain;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.MathHelper;

/**
 * The Residents' Association: a round settee, six people it has kept, and the lamp they grew up. Member i faces sixty degrees further
 * round than the last. Hands go up before anything happens to anybody, and the ticks are the ones in {@link ResidentsBrain}.
 */
final class Residents extends BossModel {
    private static final int CHAIR = 0, TELLY = 1, WASHER = 2, CLOCK = 3, PLANT = 4, WINDOW = 5;
    /** How far the seat comes up off the floor when they stand. */
    private static final float TALL = 7;
    private final Part sofa = part("sofa"), under = part("under"), pole = part("pole"), shade = part("shade"), calm = part("calm"), cross = part("cross"), unlit = part("off"), gavel = part("gavel"), tongue = part("tongue"),
            eye = part("tvEye"), aye = part("tvAye"), no = part("tvNo"), drum = part("drum"), big = part("big"), small = part("small"), cuckoo = part("cuckoo"), weights = part("weights"), shoot = part("shoot"), nosy = part("nosy"), sill = part("sill");
    private final Part[] who = row("who", 6), body = row("body", 6), neck = row("neck", 6), head = row("head", 6), plate = row("plate", 6), lit = row("buzz", 6), mute = row("mute", 6), cords = row("cord", 6), leaves = row("leafy", 9),
            aerial = pair("aerial"), dial = pair("dial"), shut = pair("shut"), nets = pair("net"), drapes = pair("drape");
    /** By member, right and then left. */
    private final Part[] arm = both("arm"), fore = both("fore"), hand = both("hand"), fingers = both("fing"), card = both("card");
    private final Leg[] legs = new Leg[12];
    /** The length of the attack under way, which says which way the vote goes. */
    private int told;
    /** How far down the one toward() last found is, being close: 0 to 1. */
    private float below;
    private final float[] up = new float[6], down = new float[6];

    Residents() {
        super(MobKind.RESIDENTS);
        give = .08f;
        for (int i = 0; i < 12; i++) legs[i] = new Leg(mesh, i / 2 + (i % 2 == 0 ? "R" : "L"), 1, true, true);
    }

    private Part[] both(String name) {
        Part[] p = new Part[12];
        for (int i = 0; i < 12; i++) p[i] = part(name + i / 2 + (i % 2 == 0 ? "R" : "L"));
        return p;
    }

    /** Where the nearest person is from this member's front: the turn to them, or 9 when they are nobody this one can see. */
    private float toward(EntityRiftMob e, int i) {
        EntityPlayer p = null;
        double best = 900;
        float at = 9;
        below = 0;
        for (Object o : e.worldObj.playerEntities) {
            p = (EntityPlayer) o;
            double dx = p.posX - e.posX, dz = p.posZ - e.posZ, d = dx * dx + dz * dz;
            float by = MathHelper.wrapAngleTo180_float((float) Math.toDegrees(Math.atan2(-dx, dz)) - e.renderYawOffset - i * 60);
            if (d >= best || Math.abs(by) > 100) continue;
            best = d;
            at = by * PI / 180;
            below = clamp((8 - (float) Math.sqrt(d)) / 5, 0, 1);
        }
        return at;
    }

    /** One arm: how far up and round the shoulder, how far the elbow, and the hand turned about its own length. */
    private void arm(int i, int side, float x, float out, float bend, float turn, float curl) {
        int k = i * 2 + side;
        float s = side == 0 ? 1 : -1;
        arm[k].turn(x, 0, s * out);
        fore[k].turn(bend, 0, 0);
        hand[k].turn(turn * .24f, turn, 0);
        fingers[k].turn(curl, 0, 0);
    }

    @Override
    void pose(EntityRiftMob e, Anim a, float yaw, float pitch) {
        float t = a.time;
        if (a.winding) told = e.windupTicks();
        boolean two = second(e);
        float swat = since(a, 0, 34), show = since(a, 1, 110), reach = since(a, 2, 100), round = since(a, 3, 130), all = since(a, 4, 125), seat = since(a, 5, 112), change = since(a, BossBrain.CHANGE, BossBrain.CHANGE_TICKS + 6);
        float tall = two ? change >= 0 ? ease(seg(change, 38, 49)) : 1 : 0, rage = env(change, 44, 50, 62, 76);

        // Who is for it.
        int out = -1, asleep = -1;
        for (int i = 0; i < 6; i++) up[i] = down[i] = 0;
        if (show >= 0) {
            int[][] ways = two ? ResidentsBrain.STANDING : ResidentsBrain.SEATED;
            int[] counts = ways[Math.floorMod(told - (ways[0].length - 1) * ResidentsBrain.COUNT - ResidentsBrain.CARRIED - 8, ways.length)];
            for (int c = 0; c < counts.length; c++)
                for (int i = 0; i < 6; i++) {
                    if ((counts[c] >> i & 1) == 0) continue;
                    float from = c * ResidentsBrain.COUNT + (i * 5 % 6) * .9f, land = c * ResidentsBrain.COUNT + ResidentsBrain.CARRIED;
                    up[i] = Math.max(up[i], env(show, from, from + 5, land - 3, land));
                    down[i] = Math.max(down[i], env(show, land - 2, land, land + 4, land + 11));
                }
        }
        if (all >= 0) {
            out = asleep = Math.floorMod(told - ResidentsBrain.ALL_CARRIED - 34, 6);
            for (int i = 0; i < 6; i++) {
                float from = 1 + Math.floorMod(i - out, 6) * 2.2f;
                if (i == out) continue;
                up[i] = env(all, from, from + 5, ResidentsBrain.ALL_CARRIED - 3, ResidentsBrain.ALL_CARRIED);
                down[i] = env(all, ResidentsBrain.ALL_CARRIED - 2, ResidentsBrain.ALL_CARRIED, ResidentsBrain.ALL_CARRIED + 4, ResidentsBrain.ALL_CARRIED + 12);
            }
        }
        if (change >= 0) for (int i = 0; i < 6; i++) up[i] = env(change, 8 + i * 5, 14 + i * 5, 58, 72);
        float doze = asleep < 0 ? 0 : env(all, 4, 12, ResidentsBrain.ALL_CARRIED + 2, ResidentsBrain.ALL_CARRIED + 7), accuse = asleep < 0 ? 0 : env(all, ResidentsBrain.ALL_CARRIED + 5, ResidentsBrain.ALL_CARRIED + 11, ResidentsBrain.ALL_CARRIED + 28, ResidentsBrain.ALL_CARRIED + 34);

        // Is this seat taken: gathered in, up, and down on whoever it was.
        float crouch = 0, air = 0, kick = 0, bump = 0;
        if (seat >= 0 && seat < 3 * ResidentsBrain.SEAT + 8) {
            float k = seat - Math.min(2, (int) (seat / ResidentsBrain.SEAT)) * ResidentsBrain.SEAT;
            crouch = env(k, 0, 6, 7, ResidentsBrain.SEAT_UP + 1);
            air = seg(k, ResidentsBrain.SEAT_UP, ResidentsBrain.SEAT_DOWN);
            kick = sin(air * PI);
            bump = env(k, ResidentsBrain.SEAT_DOWN - 1, ResidentsBrain.SEAT_DOWN, ResidentsBrain.SEAT_DOWN + 1, ResidentsBrain.SEAT_DOWN + 7);
        }
        float clump = 0;
        for (int i = 0; i < 6; i++) clump += down[i] / 6;
        float breath = sin(t * .063f), pulse = env(t % 100, 0, 5, 6, 26);
        float hop = kick * 30, height = TALL * tall - 5 * crouch + hop - 6.5f * bump - 1.6f * clump + rage * 1.5f + breath * .3f;
        sofa.move(0, -height, 0).turn(.035f * sin(t * .041f) * (1 + tall), 0, .035f * sin(t * .035f + 1) * (1 + tall));
        under.size(1 + .05f * pulse, 1 + .3f * bump, 1 + .05f * pulse).turn(0, .06f * sin(t * .3f) * a.go, 0);

        // Twelve feet that go whichever way it is going, and never all at once.
        double vx = e.posX - e.lastTickPosX, vz = e.posZ - e.lastTickPosZ, v = Math.sqrt(vx * vx + vz * vz), r = Math.toRadians(e.renderYawOffset);
        float ahead = v < .005 ? 0 : (float) ((-Math.sin(r) * vx + Math.cos(r) * vz) / v), aside = v < .005 ? 0 : (float) ((Math.cos(r) * vx + Math.sin(r) * vz) / v);
        for (int i = 0; i < 12; i++) {
            float ph = frac(a.dist * .55f + (i * 5 % 12) / 12f), stride = 5 * a.go * (1 - kick), swing = ph < .6f ? ph / .6f * 2 - 1 : 1 - (ph - .6f) / .4f * 2, lift = ph < .6f ? 0 : sin((ph - .6f) / .4f * PI) * 3 * a.go;
            // Backwards along the floor while it is down. In the model x is the other way about, and ahead is less z.
            float fidget = (i * 7 + (int) (t / 46)) % 12 == 0 ? Math.max(0, sin(t * .5f)) * 1.4f * (1 - tall) : 0;
            legs[i].stand().by(aside * swing * stride, -lift - fidget, ahead * swing * stride);
            legs[i].free(kick, -1.35f + .5f * sin(t * .8f + i * 2), .5f + .5f * sin(t * .8f + i * 2 + 1), 0);
            legs[i].set(sofa);
        }

        // Everybody move round. It goes the whole way in the end, so nobody loses their place.
        float spin = 0;
        int walls = two ? 3 : 2;
        if (round >= 0) {
            float steps = 360 / walls / ResidentsBrain.ROUND_TURN, end = ResidentsBrain.ROUND_FIRST + steps * ResidentsBrain.ROUND_STEP;
            spin = 360f / walls * seg(round, ResidentsBrain.ROUND_FIRST, end) + (360 - 360f / walls) * ease(seg(round, end, end + 17));
            sofa.turn(0, spin * PI / 180, 0);
        }
        float wheel = env(round, 4, 16, ResidentsBrain.ROUND_FIRST + 360f / walls / 3, ResidentsBrain.ROUND_FIRST + 360f / walls / 3 + 9);

        float talk = Math.max(0, sin(t * .8f)) * Math.max(env(show, 0, 3, 16, 22), Math.max(env(reach, 0, 3, 16, 22), Math.max(env(seat, 0, 3, 16, 22), env(all, 0, 4, 20, 30))));
        for (int i = 0; i < 6; i++) {
            boolean holds = i % (6 / walls) == 0;
            float grab = ResidentsProps.reaching(e, e.renderYawOffset + i * 60, false), boot = swat >= 0 ? ResidentsProps.reaching(e, e.renderYawOffset + i * 60, true) : 99;
            float point = env(grab, -20, -13, -3, -1), lunge = env(grab, -2, 0, 4, 13), aim = grab < 50 ? ResidentsProps.aside(e, e.renderYawOffset + i * 60) * PI / 180 : 0, wind = env(boot, -18, -8, -4, -1), kicked = env(boot, -3, 0, 2, 9);
            float see = toward(e, i), nose = below * (1 - up[i]), sway = sin(t * .05f + i * 1.9f), sleepy = i == asleep ? doze : 0, turned = accuse * (i == asleep ? 0 : 1);
            float look = see > 5 ? .35f * sin(t * .021f + i * 2.3f) : clamp(see, -1.1f, 1.1f) * (1 - sleepy);
            // The ones either side lean over and stare at whoever did not put their hand up.
            float blame = 0;
            if (turned > 0) {
                int round_ = Math.floorMod(asleep - i, 6);
                blame = (round_ == 1 ? 1.1f : round_ == 5 ? -1.1f : round_ == 2 ? 1.4f : round_ == 4 ? -1.4f : 0) * turned;
            }
            float laugh = clump * .12f * sin(t * 1.4f + i);
            body[i].turn(.05f * sway + .20f * up[i] * -1 + .45f * down[i] + .22f * lunge + .10f * point + .35f * sleepy - .18f * kick + .30f * bump - .25f * rage + laugh, aim * .5f * (point + lunge) + blame * .5f + .06f * sin(t * .037f + i), .05f * sin(t * .043f + i * 2.1f));
            body[i].size(1, 1 + .02f * sin(t * .07f + i) + .10f * up[i] + .10f * tall - .12f * bump - .08f * crouch, 1);
            neck[i].move(0, -1.5f * up[i] - 1.2f * tall, 0).turn(-.05f * sway - .1f * up[i] + .1f * lunge, look * .4f + blame * .3f, 0);
            head[i].turn(-.06f + .5f * nose - .08f * tall + .55f * sleepy + .16f * down[i] - .25f * rage + .05f * sin(t * .08f + i), look * .5f + blame * .4f, .10f * sin(t * .031f + i * 1.3f) + .25f * sleepy + .07f * talk * (i == CHAIR ? 1 : 0));
            boolean on = up[i] > .3f || point > .3f || down[i] > .3f || wind > .3f;
            lit[i].show = on;
            mute[i].show = !on;
            plate[i].size(1 + .25f * up[i], 1 + .25f * up[i], 1);

            // Hands in laps. One goes up to vote, both when they mean it.
            for (int k = 0; k < 2; k++) {
                float vote = k == ((i + 1) % 2) || two ? up[i] : 0, slap = k == ((i + 1) % 2) || two ? down[i] : 0;
                float x = .30f + .05f * sin(t * .06f + i + k), o = .22f, b = -1.45f + .06f * sin(t * .071f + i * 2 + k), turn = 0, curl = .5f + .15f * sin(t * .11f + i + k * 2);
                x = mix(x, -2.5f + .06f * sin(t * .5f + i * 2), vote);
                o = mix(o, i == CHAIR || two ? .50f : .30f, vote);
                b = mix(b, -.10f, vote);
                turn = mix(turn, PI, vote);
                curl = mix(curl, .05f * sin(t * .4f + i), vote);
                x = mix(x, -1.05f, slap);
                b = mix(b, .05f, slap);
                // Under the edge of the carpet, up to the shoulder.
                x = mix(x, -1.60f, point);
                b = mix(b, .05f, point);
                curl = mix(curl, .3f * sin(t * .9f + k), point);
                x = mix(x, -.80f, lunge);
                b = mix(b, .10f, lunge);
                if (holds) {
                    x = mix(x, -1.45f, wheel);
                    b = mix(b, .08f, wheel);
                    o = mix(o, -.10f, wheel);
                }
                x = mix(x, -2.0f + .5f * sin(t * 1.1f + i + k), Math.max(kick, a.stun * .5f));
                o = mix(o, .9f, kick);
                x = mix(x, -.25f, sleepy);
                b = mix(b, -.2f, sleepy);
                x = mix(x, -1.5f, turned * (k == (blame > 0 ? 0 : 1) ? 1 : 0));
                arm(i, k, x, o, b, turn, curl);
                card[i * 2 + k].size(vote > .02f ? Math.max(.02f, spring(vote)) : 1);
                card[i * 2 + k].show = vote > .02f;
            }
            for (int k = 0; k < 2; k++) {
                Leg l = legs[i * 2 + k];
                if (k == 0 && (wind > 0 || kicked > 0)) {
                    l.up.turn(-.25f * wind - .1f * kicked, 0, 0);
                    l.low.turn(.7f * wind - 1.25f * kicked, 0, 0);
                }
            }
        }
        // The chair has the gavel, and brings it down on every count.
        gavel.turn(-.5f * up[CHAIR], 0, 0);

        faces(e, a, t, two, talk, clump, show, all);

        // The lamp they all grew up.
        float flick = change >= 0 && change < 50 ? 1 : 0;
        boolean dead = flick > 0 && change > 36 || change >= 4 && change < 36 && ((int) (change * .7f) * 7 % 5) == 0;
        cross.show = two && !dead && (change < 0 || change > 47);
        calm.show = !dead && !cross.show;
        unlit.show = dead;
        float bob = -height * .012f * kick;
        pole.turn(.05f * sin(t * .047f) - .10f * crouch + .12f * bump * sin(t), 0, .05f * sin(t * .039f + 2) + .04f * a.turn + .06f * clump).size(1, 1 - .10f * crouch - .16f * bump + .04f * kick + .02f * breath, 1);
        shade.turn(-.07f * sin(t * .047f - .8f) + .05f * rage * sin(t * 2.1f) + bob, -spin * PI / 360, -.07f * sin(t * .039f + 1.2f)).size(1 + .02f * pulse + .08f * bump, 1 - .06f * bump + .05f * kick, 1 + .02f * pulse + .08f * bump);
        for (int i = 0; i < 6; i++) cords[i].turn(.12f * sin(t * .09f + i * 1.7f) - .5f * kick * (1 - air) + .3f * bump - .5f * wheel, 0, .12f * sin(t * .083f + i * 2.3f));
    }

    /** What each of them does with the face they have ended up with. */
    private void faces(EntityRiftMob e, Anim a, float t, boolean two, float talk, float clump, float show, float all) {
        tongue.move(0, 0, -2.4f * Math.max(talk, clump)).turn(.14f * talk + .2f * clump + .03f * sin(t * .09f), 0, 0);
        boolean voting = show >= 0 || all >= 0;
        aye.show = up[TELLY] > .3f || down[TELLY] > .3f;
        no.show = !aye.show && voting && show < 86;
        eye.show = !aye.show && !no.show;
        float see = toward(e, TELLY);
        if (blink(t, 97, 1) > .5f) eye.size(1, .12f, 1);
        eye.move(see > 5 ? 0 : clamp(see, -1, 1) * -.5f, 0, 0);
        for (int i = 0; i < 2; i++) {
            float s = i == 0 ? 1 : -1;
            aerial[i].turn(.05f * sin(t * .21f + i * 2) - .3f * up[TELLY], 0, s * (.22f * up[TELLY] + .05f * sin(t * .17f + i)));
            dial[i].turn(0, 0, s * (.5f * sin(t * .04f) + 2 * up[WASHER] + .3f * sin(t * .9f) * clump));
            if (blink(t, 121, 2 + i) > .5f) dial[i].size(1, .2f, 1);
            shut[i].turn(0, s * -1.9f * Math.max(up[CLOCK], clump), 0);
            // Has been watching you since you came in.
            float peek = .5f + .5f * sin(t * .023f + 1);
            nets[i].size(.45f + .5f * peek * (1 - up[WINDOW]), 1, 1);
            drapes[i].turn(.06f * sin(t * .07f + i), 0, s * (.05f * sin(t * .06f + i) - .25f * up[WINDOW]));
        }
        drum.turn(0, 0, t * (two ? .34f : .16f));
        big.turn(0, 0, -t * (two ? .5f : .11f));
        small.turn(0, 0, -t * (two ? .5f : .11f) / 12);
        cuckoo.move(0, 0, -7.5f * Math.max(up[CLOCK] * (.8f + .2f * sin(t * 1.1f)), clump)).turn(.2f * sin(t * 1.1f) * up[CLOCK], 0, 0);
        weights.turn(.10f * sin(t * .1f), 0, .16f * sin(t * .1f));
        shoot.size(1, .25f + 1.0f * Math.max(up[PLANT], clump), 1).turn(.08f * sin(t * .13f), 0, .10f * sin(t * .11f));
        for (int i = 0; i < 9; i++) leaves[i].turn(.05f * sin(t * .07f + i * 1.3f) - .16f * up[PLANT] + .3f * down[PLANT], .05f * sin(t * .05f + i), 0);
        float who_ = toward(e, WINDOW);
        nosy.move(who_ > 5 ? 2.4f * sin(t * .03f) : -2.2f * clamp(who_, -1, 1), .5f * Math.abs(sin(t * .09f)), 0).turn(0, 0, .05f * sin(t * .05f));
        sill.turn(-.10f * talk + .28f * Math.max(up[WINDOW], clump), 0, 0);
    }

    @Override
    void arrive(EntityRiftMob e, Anim a, float t) {
        // It was only a settee when they came in, with the lamp pulled down over it.
        float on = ease(seg(t, .345f, .47f)), legsOut = ease(seg(t, .70f, .80f)), rattle = hit(t, .345f, .04f) + hit(t, .72f, .04f) * .5f;
        sofa.move(0, 7.2f * (1 - legsOut) - 1.4f * rattle, 0).turn(0, 0, .03f * rattle);
        for (int i = 0; i < 12; i++) {
            float k = ease(seg(t, .68f + (i % 6) * .012f, .76f + (i % 6) * .012f));
            legs[i].up.size(Math.max(.02f, k)).turn(.5f * (1 - k), 0, 0);
        }
        pole.move(0, 17 * (1 - spring(on)), 0);
        boolean lampOn = t > .345f || t > .04f && t < .06f || t > .11f && t < .13f || t > .15f && t < .18f;
        calm.show = lampOn && !second(e);
        cross.show = lampOn && second(e);
        unlit.show = !lampOn;
        for (int i = 0; i < 6; i++) {
            // Out from between the cushions, one at a time, and round a different way from the last.
            float k = seg(t, .43f + (i * 5 % 6) * .052f, .52f + (i * 5 % 6) * .052f), s = k <= 0 ? .001f : spring(k);
            who[i].size(.35f + .65f * s, s, .35f + .65f * s).move(0, 0, 6 * (1 - s));
            who[i].show = k > 0;
            neck[i].turn(.7f * (1 - ease(seg(t, .74f, .82f))), 0, 0);
            plate[i].show = t > .45f;
        }
    }

    @Override
    void die(EntityRiftMob e, Anim a, float t) {
        // Each nods off in turn, as at any meeting. Then the lamp.
        float drop = in(seg(t, .47f, .555f)), over = seg(t, .555f, .60f);
        for (int i = 0; i < 6; i++) {
            float from = .08f + (i * 5 % 6) * .066f, k = ease(seg(t, from, from + .07f)), nod = hit(t, from + .075f, .03f);
            body[i].turn(.26f * k + .06f * nod, 0, (i % 2 == 0 ? .16f : -.16f) * k);
            neck[i].turn(.32f * k, 0, 0);
            head[i].turn(.22f * k - .1f * nod, 0, (i % 2 == 0 ? -.4f : .4f) * k);
            for (int s = 0; s < 2; s++) {
                arm[i * 2 + s].turn(.35f * k, 0, (s == 0 ? .2f : -.2f) * k);
                fore[i * 2 + s].turn(.75f * k, 0, 0);
            }
            lit[i].show = t < from;
            mute[i].show = !lit[i].show;
        }
        sofa.move(0, 6 * drop, 0).turn(.10f * drop, 0, -.08f * drop);
        for (int i = 0; i < 12; i++) legs[i].up.turn(-.25f * drop, (i % 2 == 0 ? -.3f : .3f) * drop, 0);
        pole.turn(1.15f * in(seg(t, .40f, .54f)), .6f, 0);
        shade.turn(.4f * drop - .12f * sin(over * PI), 0, 0);
        boolean on = t < .15f || t > .19f && t < .23f || t > .27f && t < .285f || t > .34f && t < .50f && ((int) (t * 116) % 5) > 1;
        cross.show &= on;
        calm.show &= on;
        unlit.show = !calm.show && !cross.show;
        eye.show = t < .2f;
        aye.show = false;
        no.show = t >= .2f && t < .5f;
    }
}
