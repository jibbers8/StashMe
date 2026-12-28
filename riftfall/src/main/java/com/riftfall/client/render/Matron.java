package com.riftfall.client.render;

import com.riftfall.client.ClientState;
import com.riftfall.client.Draw;
import com.riftfall.client.render.MobMesh.Part;
import com.riftfall.entity.BossBrain;
import com.riftfall.entity.EntityRiftMob;
import com.riftfall.entity.MatronBrain;
import com.riftfall.entity.MobKind;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.MathHelper;

import org.lwjgl.opengl.GL11;

import java.util.List;

/**
 * Matron. Every hand is told where to be, and the arm works itself out behind it, so that a pat on the floor lands on the mark and two
 * hands can meet over her eyes. Made in tools/riftart/matron.py, and timed by {@link MatronBrain}.
 */
final class Matron extends BossModel {
    private static final int PAIRS = 5;
    private static final float UPPER = 12, LOWER = 12, ROD = 10.4f, FLARE = .16f, BAR = 15, STAND = 7;
    /** Hand turned to face the floor, or to point at the ceiling. */
    private static final float FLAT = PI / 2, UPRIGHT = PI;
    /** Where each pair takes hold of the rail, round from the front of it. */
    private static final float[] RAIL = {.35f, 1.1f, 1.9f, 2.3f, 2.7f}, RAGE_Y = {-4, -16, -34, -12, -30}, RAGE_Z = {-18, -14, -6, 4, 4};
    private static final String[] MOODS = {"calm", "shut", "look", "cross", "lost"};
    private static final int CALM = 0, SHUT = 1, LOOK = 2, CROSS = 3, LOST = 4, YOU = 5;

    private final Part cage = part("cage"), egg = part("egg"), waist = part("waist"), neck = part("neck"), head = part("head"), cap = part("cap"), mobile = part("mobile");
    private final Part[] legs = row("leg", 8), shins = row("shin", 8), stilts = row("stilt", 8), stiles = row("stile", 8), castors = row("castor", 8);
    private final Part[][] arms = limbs("arm"), fores = limbs("fore"), slides = limbs("slide"), mids = limbs("mid"), reaches = limbs("reach"), hands = limbs("hand"), fingers = limbs("fingers"), thumbs = limbs("thumb");
    private final Part[] booms = row("boom", 4), boomA = row("booma", 4), boomB = row("boomb", 4);
    private final Part[][] swings = toys("swing"), cords = toys("cord"), toys = toys("toy");
    private final Part[] faces = new Part[MOODS.length];

    /** For each hand: where it is wanted from the waist, which way its elbow goes, how it is held and how much of that is meant, and its fingers. */
    private final float[][][] want = new float[2][PAIRS][7];
    private int mood;
    /** How far the bars are out, and how high she stands on them. */
    private float splay, rise;

    Matron() {
        super(MobKind.MATRON);
        give = .06f;
        for (int i = 0; i < MOODS.length; i++) faces[i] = part("face_" + MOODS[i]);
    }

    private Part[][] limbs(String name) {
        return new Part[][]{row(name + "R", PAIRS), row(name + "L", PAIRS)};
    }

    private Part[][] toys(String name) {
        Part[][] p = new Part[4][];
        for (int i = 0; i < 4; i++) p[i] = row(name + i, 3);
        return p;
    }

    // ---- hands

    private void hand(int side, int i, float x, float y, float z, float elbow, float held, float meant, float curl, float much) {
        if (much <= 0) return;
        float[] w = want[side][i];
        float k = Math.min(1, much);
        w[0] += (x - w[0]) * k;
        w[1] += (y - w[1]) * k;
        w[2] += (z - w[2]) * k;
        w[3] += (elbow - w[3]) * k;
        w[4] += (held - w[4]) * k;
        w[5] += (meant - w[5]) * k;
        w[6] += (curl - w[6]) * k;
    }

    /** The same for both of a pair, x being out to the side. */
    private void hands(int i, float x, float y, float z, float elbow, float held, float meant, float curl, float much) {
        hand(0, i, -x, y, z, elbow, held, meant, curl, much);
        hand(1, i, x, y, z, elbow, held, meant, curl, much);
    }

    private void idle(float t, boolean two) {
        for (int s = 0; s < 2; s++)
            for (int i = 0; i < PAIRS; i++) {
                float o = s == 0 ? -1 : 1, a = sin(t * .05f + i * 1.3f + s * 2), b = sin(t * .037f + i * 2.1f + s);
                switch (i) {
                    case 0:
                        // Folded, while she waits for you to finish.
                        if (two) hand(s, i, o * (9 + a), -8 + b, -15, -1, UPRIGHT * .8f, .7f, .8f, 1);
                        else hand(s, i, o * 2.4f, -4.5f + .4f * a, -11.4f, -1, FLAT, .5f, .5f, 1);
                        break;
                    case 1:
                        hand(s, i, o * (17 + a), 1 + 1.2f * b, -8 + 2 * a, .5f, FLAT, .8f, .2f, 1);
                        break;
                    case 2:
                        hand(s, i, o * (20 + 1.5f * b), -23 + 2 * a, -5 + 2 * b, -.9f, UPRIGHT * .9f, .6f, .25f + .2f * a, 1);
                        break;
                    case 3:
                        hand(s, i, o * (25 + a), -14 + 2 * b, 2 + 2 * a, -.8f, FLAT, .3f, .5f + .2f * b, 1);
                        break;
                    default:
                        hand(s, i, o * (21 + 2 * b), -31 + 2 * a, 6, -.8f, UPRIGHT, .5f, .4f + .2f * a, 1);
                }
            }
    }

    /** Works each arm out from where its hand is wanted. */
    private void reach(float grown) {
        for (int s = 0; s < 2; s++)
            for (int i = 0; i < PAIRS; i++) {
                Part arm = arms[s][i];
                arm.show = i < 3 || grown > .02f;
                if (!arm.show) continue;
                if (i > 2) arm.size(Math.max(.05f, spring(grown)));
                float[] w = want[s][i];
                float dx = w[0] - arm.atX(), dy = w[1] - arm.atY(), dz = w[2] - arm.atZ(), d = Math.max(3, MathHelper.sqrt_float(dx * dx + dy * dy + dz * dz));
                float out = clamp(d - UPPER - LOWER + 1.2f, 0, 3 * ROD), lower = LOWER + out;
                float to = acos(dy / d), q = (float) Math.atan2(dx, dz);
                float a = acos((UPPER * UPPER + d * d - lower * lower) / (2 * UPPER * d)), c = acos((UPPER * UPPER + lower * lower - d * d) / (2 * UPPER * lower));
                float p = to + w[3] * a, bend = -w[3] * (PI - c);
                arm.turn(p, q, 0);
                fores[s][i].turn(bend, 0, 0);
                slides[s][i].move(0, out / 3, 0);
                mids[s][i].move(0, out / 3, 0);
                reaches[s][i].move(0, out / 3, 0);
                hands[s][i].turn(clamp((w[4] - (p + bend)) * w[5], -1.9f, 1.9f), 0, 0);
                fingers[s][i].turn(-1.1f * w[6], 0, 0);
                thumbs[s][i].turn(-.5f * w[6], 0, 0);
            }
    }

    private static float acos(float v) {
        return (float) Math.acos(clamp(v, -1, 1));
    }

    /** From a place in the room to a place from her waist. */
    private float[] local(EntityRiftMob e, double x, double z, float up) {
        float yaw = e.renderYawOffset * PI / 180, dx = (float) (x - e.posX) * 8, dz = (float) (z - e.posZ) * 8;
        float mx = dx * cos(yaw) + dz * sin(yaw), mz = dx * sin(yaw) - dz * cos(yaw), my = 24 - up - (cage.atY() - rise + waist.atY());
        return new float[]{mx, my, mz};
    }

    /** One hand for each mark: up over it, and down on it as it lands. */
    private void pats(EntityRiftMob e, boolean two, boolean busy) {
        List<MatronProps.Mark> all = MatronProps.marks();
        float now = ClientState.now();
        for (int k = 0; k < all.size(); k++) {
            MatronProps.Mark m = all.get(k);
            if (m.owner != e.getEntityId() || m.look != MatronProps.Look.PAT) continue;
            float left = m.start + m.ticks - now, age = now - m.start;
            float much = ease(seg(age, 0, 7)) * (1 - ease(seg(-left, 5, 15)));
            if (much <= 0) continue;
            float down = in(seg(left, 5, 0)), hop = 2.2f * hit(-left, 3, 3);
            boolean both = m.a > 3;
            // Not the ones that are over her eyes.
            int i = busy ? two && m.seq % 2 == 0 ? 3 : 1 : m.seq % (two ? PAIRS : 3);
            float[] at = local(e, m.x, m.z, 5 + 20 * (1 - down) + hop);
            // The wrist stops short, so that the palm is what lands.
            float d = Math.max(1, MathHelper.sqrt_float(at[0] * at[0] + at[2] * at[2])), in = (d - 5) / d;
            for (int s = 0; s < 2; s++) {
                if (!both && s == 0 != at[0] < 0) continue;
                float o = both ? s == 0 ? -4 : 4 : 0;
                hand(s, i, at[0] * in + o, at[1], at[2] * in, 1, mix(UPRIGHT * .72f, FLAT, down), 1, -.1f, much);
            }
        }
    }

    // ---- the rest of her

    /** The bars: shut, or let out from inside themselves and walked on. */
    private void stand(float t, float dist, float go) {
        cage.move(0, -rise, 0);
        for (int k = 0; k < 8; k++) {
            float a = legs[k].builtY(), ph = dist * 1.7f + k * 2.36f, lift = splay * go * Math.max(0, sin(ph)), stride = splay * go * cos(ph);
            float up = mix(FLARE, 1.92f + .03f * sin(t * .06f + k), splay) + .22f * lift, shin = mix(FLARE, .05f, splay) - .10f * stride * cos(a);
            legs[k].aim(up);
            legs[k].turn(0, .16f * stride * sin(a), 0);
            shins[k].turn(shin - up, 0, 0);
            float out = Math.max(0, (14.8f + rise - BAR * cos(up)) / cos(shin) - 5 * lift);
            stilts[k].move(0, out / 2, 0);
            stiles[k].move(0, out / 2, 0);
            castors[k].turn(-shin, sin(t * .02f + k * 2) * .6f * (1 - go), 0);
        }
        egg.turn(.03f * sin(t * .07f), 0, .035f * sin(t * .053f + 1));
    }

    /** The mobile: which way it points, how far out it has been let, and how fast it is going. */
    private void turn(float t, float angle, float out, float speed) {
        mobile.turn(.05f * sin(t * .041f) * (1 - out), angle, .05f * sin(t * .053f + 1) * (1 - out));
        // Down to where a head is.
        float hung = 24 - (cage.atY() + cage.y + waist.atY() + waist.y + mobile.atY()) - 12;
        for (int k = 0; k < 4; k++) {
            boomA[k].move(0, 0, 22 * out);
            boomB[k].move(0, 0, 22 * out);
            booms[k].turn(-.04f * out, 0, 0);
            for (int i = 0; i < 3; i++) {
                float rest = 8.4f - 3 * i + (k + i) % 2 * 1.4f, l = mix(rest, hung, out);
                swings[k][i].turn(.24f * Math.abs(speed) + .06f * sin(t * .08f + k + i * 1.4f) * (1 - .7f * out), 0, -.20f * speed + .05f * sin(t * .07f + k * 2 + i));
                cords[k][i].size(1, l / 8, 1);
                toys[k][i].move(0, l - 8, 0).turn(0, .5f * sin(t * .03f + k * 1.7f + i), 0);
            }
        }
    }

    @Override
    void pose(EntityRiftMob e, Anim a, float yaw, float pitch) {
        float t = a.time;
        boolean two = second(e);
        float smack = since(a, 0, 32), pat = since(a, 1, a.long_ + 14), grow = since(a, 2, 40), boo = since(a, 3, a.long_ + 12), round = since(a, 4, a.long_ + 14), bed = since(a, 5, 100), change = since(a, BossBrain.CHANGE, BossBrain.CHANGE_TICKS + 8);
        float lean = .05f * a.go, tilt = .05f * sin(t * .033f), look = clamp(yaw, -1.1f, 1.1f), nod = clamp(pitch, -.4f, .8f) * .7f, shake = 0, grown = two ? 1 : 0, out = 0, speed = 0, angle = t * .012f, twist = 0;
        rise = two ? STAND + .8f * sin(t * .08f) : .25f * Math.abs(sin(t * .5f)) * a.go;
        splay = two ? 1 : 0;
        mood = blink(t, 110, 1) > .2f ? SHUT : two ? YOU : CALM;
        idle(t, two);

        if (change >= 0) {
            // Not looking. Then up on all of them, and then looking.
            float hide = env(change, 0, 10, 46, 50), rage = env(change, 47, 51, 66, 82);
            splay = ease(seg(change, 41, 50));
            rise = change < 41 ? 20 * ease(seg(change, 14, 38)) : mix(20, STAND, splay);
            grown = seg(change, 44, 54);
            eyes(hide, t);
            for (int i = 0; i < PAIRS; i++) hands(i, 26 - Math.abs(i - 2) * 2, RAGE_Y[i], RAGE_Z[i], -.5f, UPRIGHT * .8f, .5f, .7f, rage);
            mood = change < 10 ? CROSS : change < 48 ? SHUT : YOU;
            shake = hide * .5f * seg(change, 8, 44) + hit(change, BossBrain.CHANGE_BLOW, 7);
            nod += .3f * hide - .35f * rage;
            look *= 1 - Math.max(hide, rage);
            lean += .16f * rage - .05f * hide;
        }
        if (smack >= 0) {
            // Both sides at once, and shut.
            float back = env(smack, 0, 9, 14, 17), clap = env(smack, 14, 17, 22, 31);
            hands(1, 25, -12, -16, .4f, FLAT, .5f, 0, back);
            hands(1, 4, 8, -28, .6f, FLAT, .9f, 0, clap);
            lean += -.08f * back + .16f * clap;
            shake += hit(smack, 18, 3) * .5f;
        }
        if (pat >= 0) {
            float over = env(pat, 0, 8, a.long_ - 4, a.long_ + 10);
            lean += .13f * over;
            nod += .15f * over;
            twist = .10f * sin(pat * .35f) * over;
        }
        if (grow >= 0) {
            // Something out of the oven.
            float over = env(grow, 0, 9, 22, 36);
            hands(0, 5, 11, -15, -1, FLAT, .4f, .3f, over);
            hands(1, 11, 13, -13, .6f, FLAT, .4f, .3f, over);
            nod += .35f * over;
            look *= 1 - over;
            shake += .15f * over;
            egg.size(1 + .05f * over * sin(grow * .9f));
        }
        if (boo >= 0) {
            int n = MatronBrain.looks(two ? 2 : 1);
            float over = env(boo, 0, 8, a.long_ - 4, a.long_ + 10), stare = 0;
            for (int i = 0; i < n; i++) {
                float at = MatronBrain.LOOK + MatronBrain.AGAIN * i;
                stare = Math.max(stare, env(boo, at - 2, at, at + MatronBrain.STARE, at + MatronBrain.STARE + 5));
            }
            eyes(over * (1 - stare), t);
            // Out to both sides, and very wide awake.
            hands(0, 17, -25, -11, -.8f, UPRIGHT, 1, -.25f, over * stare);
            hands(2, 25, -30, -8, -.8f, UPRIGHT, 1, -.25f, over * stare);
            hands(1, 22, -12, -14, -.6f, UPRIGHT * .8f, 1, -.25f, over * stare);
            mood = stare > .4f ? LOOK : over > .5f ? SHUT : mood;
            lean += .10f * over * stare;
            tilt += .16f * over * (1 - stare) * sin(boo * .16f);
            look *= 1 - over * (1 - stare);
            nod += .1f * over;
            shake += stare * .10f;
        }
        if (round >= 0) {
            out = env(round, 2, MatronBrain.LOWER - 4, a.long_ - 8, a.long_ + 12);
            // All of them up, to keep it going.
            for (int i = 1; i < PAIRS; i++) hands(i, 13 + i * 2.4f, -40 + (i % 2) * 5, -4 + i * 2, -.7f, UPRIGHT, .6f, .3f, out);
            nod -= .25f * out;
        }
        if (bed >= 0) {
            float over = env(bed, 0, 10, 60, 76);
            for (int i = 1; i < 3; i++) hands(i, 14 + 4 * i, 2 - 24 * sin(seg(bed, 14 + i * 8, 30 + i * 8) * PI), -26, .5f, FLAT, .9f, .4f, over);
            lean += .14f * over;
            tilt += .10f * over;
        }
        if (pat >= 0 || boo >= 0 || bed >= 0) pats(e, two, boo >= 0);
        if (a.hurt > .5f && change < 0) mood = LOST;

        // Everything that is hung from her turns the way the marks on the floor do.
        Float set = round >= 0 ? MatronProps.spin(e) : null;
        if (set != null) {
            float to = PI + (set - e.renderYawOffset) * PI / 180 - PI / 4, off = (to - angle) % (PI / 2);
            if (off > PI / 4) off -= PI / 2;
            if (off < -PI / 4) off += PI / 2;
            angle += off * Math.min(1, out * 1.6f);
            speed = MatronProps.pace(e) * out;
        }
        float rattle = shake * sin(t * 4.3f);
        waist.turn(lean + .012f * sin(t * .06f), twist + look * .18f, .03f * sin(t * .047f) - .05f * a.turn + .03f * rattle);
        // The mobile is fixed to her, but what it is doing is fixed to the floor.
        if (set != null) angle -= waist.ry * out;
        cage.move(.4f * rattle, 0, 0).turn(0, 0, .02f * a.turn + .01f * rattle);
        neck.turn(nod * .3f - lean, look * .3f, 0);
        head.turn(nod * .7f - .05f * a.jolt, look * .5f, tilt - .05f * a.turn);
        cap.turn(-.06f * a.jolt, 0, .03f * sin(t * .09f));
        stand(t, a.dist, a.go);
        turn(t, angle, out, speed);
        reach(grown);
        show();
    }

    /** Both hands over the screen, with the next pair over those. */
    private void eyes(float much, float t) {
        float k = .3f * sin(t * .3f);
        hands(0, 3.4f, -21 + k, -12.4f, -.8f, UPRIGHT, 1, 0, much);
        hands(2, 5.6f, -24 - k, -14.6f, -.7f, UPRIGHT, 1, .1f, much);
    }

    private void show() {
        for (int i = 0; i < faces.length; i++) faces[i].show = i == mood;
    }

    @Override
    void arrive(EntityRiftMob e, Anim a, float t) {
        // A cot, by itself, with its mobile going round. Then a hand on the rail, and then the other five.
        float now = t * 100, up = ease(seg(now, 0, 24)), sit = ease(seg(now, 46, 72)), show = env(now, 72, 82, 90, 100);
        boolean two = second(e);
        mesh.reset();
        splay = two ? ease(seg(now, 74, 84)) : 0;
        rise = STAND * splay;
        float under = 43 * (1 - sit);
        idle(a.time, two);
        for (int i = 0; i < 3; i++)
            for (int s = 0; s < 2; s++) {
                // Over the rail, one after another.
                float at = 26 + i * 6 + s * 3, k = ease(seg(now, at, at + 6)), o = s == 0 ? -1 : 1;
                hand(s, i, o * sin(RAIL[i]) * 12.5f, 3 - under + 10 * (1 - k), -cos(RAIL[i]) * 12.5f, 1, FLAT * .4f, .8f, .9f * k, 1 - seg(now, 60, 72));
            }
        for (int i = 0; i < 3; i++) hands(i, 20 + 3 * i, -8 - 10 * i, -13, -.7f, UPRIGHT * .75f, .8f, -.2f, show);
        cage.move(0, 34 * (1 - up), 0);
        waist.move(0, under, 0).turn(.12f * show, 0, 0);
        head.turn(.35f * (1 - ease(seg(now, 64, 78))), 0, .14f * show);
        mood = now < 74 || now > 86 && now < 89 ? SHUT : two ? YOU : CALM;
        stand(a.time, 0, 0);
        turn(a.time, a.time * .03f, 0, 0);
        reach(two ? seg(now, 78, 90) : 0);
        for (int i = 0; i < 3; i++) for (int s = 0; s < 2; s++) arms[s][i].show = now > 26 + i * 6 + s * 3;
        show();
    }

    @Override
    void die(EntityRiftMob e, Anim a, float t) {
        // Everybody has to go to bed in the end. There is nobody left to do it for her, so she does it.
        float now = t * 116, shock = env(now, 0, 4, 14, 28), fold = ease(seg(now, 18, 42)), down = ease(seg(now, 42, 64)), gone = in(seg(now, 100, 114));
        boolean two = second(e);
        mesh.reset();
        splay = two ? 1 - ease(seg(now, 24, 40)) : 0;
        rise = two ? STAND * (1 - ease(seg(now, 26, 42))) : 0;
        float under = 43 * down;
        idle(a.time * .4f, two);
        for (int i = 0; i < PAIRS; i++) {
            hands(i, 24 - i, -10 - 6 * i + 2 * sin(now * 1.7f + i), -8, -.6f, UPRIGHT * .7f, .7f, .8f, shock);
            hands(i, sin(RAIL[i]) * 12.5f, 3 - under, -cos(RAIL[i]) * 12.5f, 1, FLAT * .4f, .8f, .8f, fold);
        }
        // There, there.
        float there = env(now, 70, 76, 92, 98), tap = Math.max(hit(now, 80, 4), hit(now, 90, 4));
        hand(1, 0, 3, -43 + 8 * (1 - tap), -7, 1, FLAT, 1, 0, there);
        // And let go.
        for (int i = 0; i < PAIRS; i++) hands(i, 6, 20 - under, -3, 1, FLAT, 0, .5f, i == 0 ? ease(seg(now, 94, 102)) : ease(seg(now, 86 + i * 2, 96 + i)));
        cage.move(0, 40 * gone, 0).turn(0, 0, .03f * sin(now * 2.2f) * shock);
        waist.move(0, under, 0).turn(-.12f * shock + .10f * fold, 0, .06f * sin(now * 2) * shock);
        neck.turn(.25f * fold, 0, 0);
        head.turn(-.2f * shock + .2f * fold, 0, .22f * fold + .1f * sin(now * 1.3f) * shock);
        int awake = two ? YOU : CALM;
        mood = now < 26 ? ((int) (now / 3) & 1) == 0 ? LOST : awake : now < 46 && now % 14 < 9 ? awake : SHUT;
        stand(a.time, 0, 0);
        // It runs down.
        turn(a.time, 1.6f * (1 - (1 - t) * (1 - t)), 0, 0);
        reach(two ? 1 - ease(seg(now, 34, 46)) : 0);
        show();
    }

    // ---- whose face it is

    @Override
    void inside(EntityRiftMob e, Anim a, float age) {
        AbstractClientPlayer me = Minecraft.getMinecraft().thePlayer;
        if (me == null) return;
        float block = OpenGlHelper.lastBrightnessX, sky = OpenGlHelper.lastBrightnessY, t = a.time;
        for (int i = 0; i < mesh.anchors.size(); i++) {
            MobMesh.Anchor n = mesh.anchors.get(i);
            boolean screen = n.kind.equals("screen");
            if (screen && mood != YOU || !screen && !n.kind.equals("you")) continue;
            GlStateManager.pushMatrix();
            n.place();
            Minecraft.getMinecraft().getTextureManager().bindTexture(me.getLocationSkin());
            if (screen) {
                Draw.fullLight();
                GlStateManager.disableLighting();
                GlStateManager.disableCull();
                // It has only just been told how to do this.
                boolean slip = (int) (t / 5) % 19 == 0;
                float tear = slip ? 1.4f * sin(t * 5) : 0, near = 5.4f + .15f * sin(t * .11f);
                quad(tear, near, 8, slip);
                GlStateManager.translate(0, 0, -.06f);
                quad(tear, near, 40, slip);
                GlStateManager.enableCull();
                GlStateManager.enableLighting();
                Draw.restoreLight();
            } else {
                // Asleep, knees up, turning a little. Lit from behind.
                OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 200, sky);
                GlStateManager.color(1, .88f, .76f, 1);
                GlStateManager.rotate(6 * sin(t * .05f), 0, 0, 1);
                GlStateManager.rotate(28 + 16 * sin(t * .021f), 0, 1, 0);
                MatronProps.curled(me, .40f, t);
            }
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, block, sky);
            GlStateManager.color(1, 1, 1, 1);
            GlStateManager.popMatrix();
            Minecraft.getMinecraft().getTextureManager().bindTexture(mesh.texture);
        }
    }

    /** Eight pixels of somebody's skin by eight, as wide as the screen will take. */
    private static void quad(float x, float r, int u, boolean slip) {
        float c = slip ? .6f : 1;
        GlStateManager.color(c, 1, c, 1);
        WorldRenderer w = Tessellator.getInstance().getWorldRenderer();
        w.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX);
        w.pos(x - r, -r, 0).tex(u / 64., 8 / 64.).endVertex();
        w.pos(x - r, r, 0).tex(u / 64., 16 / 64.).endVertex();
        w.pos(x + r, r, 0).tex((u + 8) / 64., 16 / 64.).endVertex();
        w.pos(x + r, -r, 0).tex((u + 8) / 64., 8 / 64.).endVertex();
        Tessellator.getInstance().draw();
    }
}
