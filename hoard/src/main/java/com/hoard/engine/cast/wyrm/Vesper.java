package com.hoard.engine.cast.wyrm;

import static com.hoard.engine.cast.wyrm.Hide.*;
import static com.hoard.engine.cast.wyrm.Pull.*;

import com.hoard.engine.M4;
import com.hoard.engine.cast.Motion;
import com.hoard.engine.cast.Part;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Paint;
import com.hoard.engine.model.Pose;

/**
 * She keeps the sun. Eighty blocks of evening with gold along the edges; the last of the daylight goes down her throat and shows between
 * her scales. She swims: whatever her front does, the rest of her does after it, along {@link Motion#way}. Her own middle is where her
 * neck leaves her body: about fifteen blocks of her are ahead of that and sixty-five behind it. Eight pixels to a block.
 */
public final class Vesper extends Beast {
    static final int[] NIGHT = ramp(0x06060B, 0x0E0F1A, 0x181A2B, 0x272B42, 0x3E4563, 0x687196);
    static final int[] GOLD = ramp(0x4A2A08, 0x86520F, 0xC2831B, 0xEFB53A, 0xFFDC7C, 0xFFF7D2);
    static final int[] DUSK = ramp(0x1B1030, 0x3A1B4C, 0x6E2A56, 0xAE4350, 0xE67A3C, 0xFFC04A);
    static final int SUN = 0xFFC648, NOON = 0xFFF3C0;

    private static final int LINKS = 22, LONG = 24;
    private static final int[] WIDE = {28, 28, 28, 27, 27, 26, 26, 25, 24, 23, 22, 21, 20, 18, 17, 15, 13, 11, 9, 7, 5, 4};
    /** Which links the four crests stand on, and what the two hinder pairs of wings are joined to. */
    private static final int[] CRESTS = {1, 5, 9, 13};

    private final Wing[] more = new Wing[4];
    private final Model.Bone[] lids = new Model.Bone[2], crests = new Model.Bone[4];
    private Model.Bone crown, gorge;

    public Vesper() {
        super(new Model("vesper", 8));
        model.fine = 2;
        build();
        base[OPEN] = base[OPEN + WING] = 1;
        base[NAPE] = 26;
        base[THROAT] = 10;
        base[EAR] = .35f;
        beat = .42f;
        beatUp = 40;
        beatDown = -30;
        beatLift = .8f;
        chin = 14;
        nose = 46;
        made();
        acting();
    }

    /**
     * What she does, and how to be somewhere else.
     * bite: drop, or to the side as her head comes back. breath: the crown opens and the light comes up her neck first; it goes from her
     * left to her right, slowly enough to run ahead of or duck under a wall. gust: hold on, or be behind a crest. flares: a scale falls where
     * each of five lights was; keep off them. shake: she rolls one way then the other; be behind a crest, or crouch and hold.
     */
    private void acting() {
        act("bite", 1.0, 1.15, 2.2, 14, 40).key(.45, HZ, 2.6, HY, 1.0, HP, 8, EAR, .3).key(.8, HZ, 4.6, HY, 2.2, HP, 16, JAW, 38, HR, 10, EAR, 1, SHINE, .5).slam(1.08, HZ, -3.6, HY, -1.6, HP, -10, JAW, 58, HR, -8, EAR, -.3).slam(1.15, JAW, 0).key(1.4, HR, 14, HZ, -2.6).key(1.6, HR, -10).rest(2.15).cue(1.14, "snap", "mouth", 2.5);
        // The crown opens, the light comes up her neck, and then the sun.
        act("breath", 1.4, 4.4, 5.6, 60, 40).cue(.55, "inhale", "mouth", 1).key(.5, EAR, 1, HZ, 2.4, HY, 1.4, HP, 14, LUNG, 2, SHINE, .8).key(1.25, HZ, 4.2, HY, 2.2, HP, 22, LUNG, 5, SHINE, 2.4, JAW, 14, HW, 24, OWN, 1).slam(1.5, HZ, -2.2, HY, -.6, HP, -6, JAW, 62, HW, 26, HX, -1.4, SHINE, 2.0).key(2.9, HW, 0, HX, 0, JAW, 66, HP, -9).key(4.3, HW, -26, HX, 1.4, JAW, 60, HP, -6, SHINE, 1.2, LUNG, 0, OWN, .6)
                .key(4.7, JAW, 12, SHINE, -.3, OWN, 0).rest(5.5).cue(.5, "inhale", "mouth", 2).cue(1.45, "breath", "mouth", 5);
        // All six at once, and everybody has to hold on to something.
        act("gust", 1.1, 1.35, 2.5, 26, 120).key(.9, LIFT2, 62, OPEN2, 0, SWEEP2, -8, BENT2, 12, PITCH, 24, BZ, 1.4, HP, -14, HY, 1.2, EAR, .6).slam(1.22, LIFT2, -46, SWEEP2, 26, BENT2, -12, PITCH, -8, BZ, -1.2, HP, 4, HY, -.8, JAW, 30).key(1.6, LIFT2, -30, SWEEP2, 14).rest(2.45).cue(1.15, "gust", "body", 6);
        Track flares = act("flares", 1.2, 3.0, 4.0, 40, 360).key(.6, EAR, 1, SHINE, 1.0, HY, 1.2, HP, 26, LIFT2, 24);
        for (int i = 0; i < 12; i++) flares.key(1.1 + i * .16, ROLL, i % 2 == 0 ? 10 : -10, SHINE, i % 2 == 0 ? 2.2 : 1.2, OWN + 1, i % 2 == 0 ? 1 : -1);
        flares.key(3.2, SHINE, .3, HP, 0, ROLL, 0, OWN + 1, 0).rest(3.95);
        for (int i = 0; i < 5; i++) flares.cue(1.2 + i * .34, "shed", "link" + (2 + i * 4), 2);
        act("coil", 2.0, 60, 61, 0, 0).key(1.5, EAR, .4, HP, -14, HY, 1.4, LID, .3, OPEN2, -.55, LIFT2, 10).key(60, LID, .3).rest(61);
        Track roar = act("roar", .9, 2.6, 3.5, 0, 0).cue(.05, "inhale", "mouth", 1).key(.8, HZ, 3.0, HY, 1.8, HP, 24, LUNG, 3, EAR, .3).slam(1.0, HZ, -1.8, HY, 0, HP, 2, JAW, 60, EAR, 1.1, SHINE, 1.2, OWN, .5, LIFT2, 20);
        for (int i = 0; i < 9; i++) roar.key(1.15 + i * .15, HR, i % 2 == 0 ? 6 : -6, JAW, i % 2 == 0 ? 56 : 64);
        roar.key(2.7, JAW, 14, SHINE, .2, OWN, 0, LUNG, 0).rest(3.4).cue(.95, "roar", "mouth", 5);
        // Somebody is on her back. OWN + 2 is how far she rolls, link after link.
        act("shake", 1.0, 3.2, 4.0, 0, 0).key(.7, OWN + 2, .18, HW, 40, HX, -2, HY, 1).key(1.0, OWN + 2, -.12).key(1.5, OWN + 2, 1).key(2.1, OWN + 2, -1, HW, -30, HX, 2).key(2.7, OWN + 2, .8, HW, 10).key(3.2, OWN + 2, -.25).rest(3.95).cue(1.0, "roar", "mouth", 2);
        act("reel", .1, 1.0, 2.2, 0, 0).ease(.2, HR, 40, HX, 2, HP, 26, JAW, 50, SHINE, 1.4, EAR, .8, OWN + 2, .25).key(.7, HR, -20, HY, -2, OWN + 2, -.2, SHINE, -.4).key(1.3, HR, 8, OWN + 2, .06).rest(2.1).cue(.05, "crack", "head", 3);
        act("wake", 3.0, 4.6, 5.6, 0, 0).key(0, LID, 1, HP, -30, HY, -2, EAR, -.5, OPEN2, -.8, SHINE, -.8).key(1.2, LID, 1, SHINE, -.6).ease(1.5, LID, 0).key(2.4, HP, -20, HY, -1.4, SHINE, .2, OPEN2, -.4).key(3.0, HY, 2, HP, 26, HZ, 2, OPEN2, 0, EAR, .6, SHINE, 1).slam(3.3, HP, 0, HZ, -1.4, JAW, 58, EAR, 1.1, SHINE, 1.6).key(4.4, JAW, 40).rest(5.5).cue(3.2, "roar", "mouth", 5);

        broken = new Track(null).key(0, HY, -6.4, HZ, -.6, HP, -8, HR, 14, HX, .8, JAW, 20, LID, .5, EAR, -.35, SHINE, -.5, OPEN2, -.25, LIFT2, -22, NAPE, -46, THROAT, 0, ROLL, 5).key(1.2, JAW, 28, SHINE, -.2, HY, -6.2).key(2.4, JAW, 20, SHINE, -.5, HY, -6.4).loop(0, 2.4);
        // OWN + 3 is how much of her has gone to light, from the end of her tail forwards; the last to go is her face, and she watches.
        dying = new Track(null).ease(.4, HP, 40, HY, 2, JAW, 56, EAR, 1.1, SHINE, 2.4, OWN + 2, .3).key(1.2, HR, 12, OWN + 2, -.3).key(1.6, OWN + 3, 0).key(2.4, HP, -6, HY, -1.5, JAW, 14, HR, -6, OWN + 2, 0, SHINE, 1.4, LIFT2, -14).key(3.6, HP, -16, HW, 46, HX, -2.6, HY, 0, SHINE, 2.2, LID, .3).key(5.0, HW, 52, HP, -10, OWN + 3, .72)
                .key(5.8, HW, 8, HX, 0, HY, 2.4, HP, 40, LID, .6, SHINE, 3, JAW, 8).key(6.6, LID, 1, OWN + 3, 1, SHINE, 4)
                .cue(.1, "cry", "mouth", 4).cue(1.7, "shed", "link20", 3).cue(2.4, "shed", "link17", 3).cue(3.1, "shed", "link13", 4).cue(3.8, "shed", "link9", 4).cue(4.5, "shed", "link5", 5).cue(5.1, "shed", "link1", 5).cue(6.5, "light", "head", 8);
    }

    // ---- how she swims

    @Override
    protected float lookFar() {
        return 95;
    }

    @Override
    protected void living(Kept k, Motion m, float[] c) {
        float t = m.time;
        c[LID] += blink(t * .5f, m.seed);
        if (m.dead > 6) return;
        c[LUNG] += (float) Math.sin(t * .9) * .5f;
        c[SHINE] += (float) Math.sin(t * .9) * .12f;
        c[JAW] += 3 + (float) Math.sin(t * .9 + 1) * 2;
        c[EAR] += m.alert * .25f + (float) Math.sin(t * .7) * .05f;
        // Her head goes from side to side a little ahead of the rest of her, as a snake's does.
        float idle = m.act == null && m.dead < 0 ? 1 - m.broken : .4f * (1 - m.broken);
        c[HX] += (float) Math.sin(t * .8) * 1.1f * idle;
        c[HW] += (float) Math.sin(t * .8 + 2.2) * 5 * idle;
        c[HY] += (float) Math.sin(t * .55) * .7f * idle;
        c[HR] += (float) Math.sin(t * .8 + .8) * 5 * idle;
    }

    @Override
    protected void going(Kept k, Motion m, float[] c) {
    }

    @Override
    protected void flying(Kept k, Motion m, float[] c) {
        k.air = 1;
        // Coiled, there are people standing on her back who have to get at her head; out in the air it can hang as it likes.
        c[HY] += 4.2f * m.broken * (1 - Math.min(1, m.extra));
        remember(k, m);
        // Which way her front is pointing: along where it has just been.
        float[] a = k.p, b = k.q;
        place(k, m, 0, 0, a);
        place(k, m, 0, 5 * g, b);
        float x = a[0] - b[0], y = a[1] - b[1], z = a[2] - b[2], flat = (float) Math.sqrt(x * x + z * z), nose = (float) Math.toDegrees(Math.atan2(y, flat)), left = (float) Math.toDegrees(Math.atan2(-x, -z));
        if (flat < .5f) left = 0;
        c[PITCH] += nose;
        c[YAW] += left;
        // The neck goes most of the way with it, and the head is held to where it looks.
        float r = rad(nose * .8f), w = rad(left * .8f), oy = 0, oz = headZ - neck[0].z;
        float up = oy * (float) Math.cos(r) - oz * (float) Math.sin(r), back = oz * (float) Math.cos(r) + oy * (float) Math.sin(r);
        c[HY] += (up - oy) / g;
        c[HX] += back * (float) Math.sin(w) / g;
        c[HZ] += (back * (float) Math.cos(w) - oz) / g;
        c[HP] += nose * .7f;
        c[HW] += left * .8f;
        float work = Math.max(.15f, Math.min(1, .55f + m.up * .06f - k.speed * .012f));
        k.effort += (work - k.effort) * (k.fresh ? 1 : 1 - (float) Math.exp(-k.dt * 1.5));
        k.beat += k.dt * beat * (.6f + .6f * k.effort);
        if (k.beat >= 1 && k.effort > .35f) felt(m, "beat", 0, 0, 0, k.effort);
        k.beat -= (float) Math.floor(k.beat);
        float[] f = k.own;
        flap(k.beat, k.effort, f);
        for (int i = 0; i < 2; i++) for (int j = 0; j < 5; j++) c[OPEN + j + i * WING] += f[j];
        float throwUp = (float) Math.sin(k.beat * Math.PI * 2 - 1.6) * k.effort;
        c[BY] += throwUp * beatLift;
        c[HY] -= throwUp * beatLift * .5f;
    }

    /** What a stroke of the wings does, at this point in it, to each string: into the first five of these. */
    private void flap(float at, float hard, float[] f) {
        at -= (float) Math.floor(at);
        float u = at < .45f ? at / .45f * .5f : .5f + (at - .45f) / .55f * .5f, a = u * 2 * (float) Math.PI, rising = Math.max(0, -(float) Math.sin(a)), falling = Math.max(0, (float) Math.sin(a));
        f[0] = -rising * .22f * hard;
        f[1] = hard * ((beatUp + beatDown) / 2 + (float) Math.cos(a) * (beatUp - beatDown) / 2) + 6 * (1 - hard);
        f[2] = hard * (falling * 9 - rising * 9);
        f[3] = hard * (rising * 18 - falling * 14);
        f[4] = 0;
    }

    /** Where her front has been, if nobody else is keeping count: a string of places a block apart, carried backwards as she goes. */
    private void remember(Kept k, Motion m) {
        if (m.way != null) return;
        int n = 80;
        if (k.trail == null || k.fresh) {
            if (k.trail == null) k.trail = new float[n * 3];
            for (int i = 0; i < n; i++) {
                k.trail[i * 3] = k.trail[i * 3 + 1] = 0;
                k.trail[i * 3 + 2] = i * g;
            }
            k.trailAge = 0;
        }
        float dx = -m.left * k.dt * g, dy = m.up * k.dt * g, dz = -m.forward * k.dt * g, turned = rad(m.turning) * k.dt, ct = (float) Math.cos(turned), st = (float) Math.sin(turned);
        for (int i = 0; i < n; i++) {
            float x = k.trail[i * 3] - dx, y = k.trail[i * 3 + 1] - dy, z = k.trail[i * 3 + 2] - dz;
            k.trail[i * 3] = x * ct + z * st;
            k.trail[i * 3 + 1] = y;
            k.trail[i * 3 + 2] = z * ct - x * st;
        }
        while (true) {
            float d = (float) Math.sqrt(k.trail[0] * k.trail[0] + k.trail[1] * k.trail[1] + k.trail[2] * k.trail[2]);
            k.trailAge = d;
            if (d < g) break;
            System.arraycopy(k.trail, 0, k.trail, 3, n * 3 - 3);
            float s = (d - g) / d;
            k.trail[0] *= s;
            k.trail[1] *= s;
            k.trail[2] *= s;
        }
    }

    /** Where the middle of her is, so many pixels back, in the space of the model, with the wave that is always running down her added. */
    private void place(Kept k, Motion m, float wave, float back, float[] out) {
        float[] w = k.w[14];
        if (m.way != null) {
            m.way.at(back / g, w);
            out[0] = w[0] * g;
            out[1] = w[1] * g;
            out[2] = -w[2] * g;
        } else {
            float at = back - k.trailAge;
            if (at <= 0) {
                float u = k.trailAge < .01f ? 0 : back / k.trailAge;
                for (int i = 0; i < 3; i++) out[i] = k.trail[i] * u;
            } else {
                at /= g;
                int i = Math.min(78, (int) at);
                float u = Math.min(1, at - i);
                for (int j = 0; j < 3; j++) out[j] = k.trail[i * 3 + j] + (k.trail[i * 3 + 3 + j] - k.trail[i * 3 + j]) * u;
            }
        }
        if (wave > 0) {
            // More of it towards her tail, one bend in every thirty blocks or so.
            float far = back / g, much = wave * Math.min(1, far / 45) * (.6f + far * .035f), at = far * .21f - m.time * 1.9f;
            out[0] += (float) Math.sin(at) * much * 1.15f * g;
            out[1] += (float) Math.sin(at * .8f + 1.3f) * much * .75f * g;
        }
    }

    @Override
    protected void tail(Pose p, Kept k, Motion m) {
        float[] c = k.c, at = k.p, to = k.q, up = k.r, way = k.s, w = k.w[14], hip = p.at[chest.index];
        float wave = 1 - .55f * Math.min(1, m.broken), done = 6;
        M4.point(hip, tail[0].x, tail[0].y, tail[0].z, at);
        column(hip, 1, 1, up);
        column(hip, 2, 1, way);
        float roll = 0;
        for (int i = 0; i < LINKS; i++) {
            done += LONG;
            place(k, m, wave, done, to);
            to[1] += c[BY] * g * Math.max(0, 1 - i * .25f);
            float dx = to[0] - at[0], dy = to[1] - at[1], dz = to[2] - at[2], l = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
            // No joint of hers bends further than a rope would.
            float ox = way[0], oy = way[1], oz = way[2], dot = (dx * ox + dy * oy + dz * oz) / Math.max(l, .01f), least = .80f;
            dx /= l;
            dy /= l;
            dz /= l;
            if (dot < least) {
                float sx = dx - ox * dot, sy = dy - oy * dot, sz = dz - oz * dot, sl = Math.max(1e-4f, (float) Math.sqrt(sx * sx + sy * sy + sz * sz)), s = (float) Math.sqrt(1 - least * least) / sl;
                dx = ox * least + sx * s;
                dy = oy * least + sy * s;
                dz = oz * least + sz * s;
            }
            // Her back is up, or away from what she is wound round; she leans into a turn, and rolls when she means to.
            float ux = 0, uy = 1, uz = 0;
            if (m.way != null && w[3] * w[3] + w[4] * w[4] + w[5] * w[5] > .01f) {
                ux = w[3];
                uy = w[4];
                uz = -w[5];
            }
            float side = (oz * dx - ox * dz) * -160;
            roll += (Math.max(-40, Math.min(40, side)) - roll) * .5f;
            float buck = c[OWN + 2] * 75 * (float) Math.sin(1.5 - i * .22) + c[OWN + 1] * 9 * (i % 2 == 0 ? 1 : -1);
            float ud = ux * dx + uy * dy + uz * dz, flat = 1 - Math.min(1, Math.abs(ud)), keep = Math.max(.08f, Math.min(.6f, flat * 2)), px = up[0], py = up[1], pz = up[2];
            float pd = px * dx + py * dy + pz * dz;
            up[0] = (px - pd * dx) * (1 - keep) + (ux - ud * dx) * keep;
            up[1] = (py - pd * dy) * (1 - keep) + (uy - ud * dy) * keep;
            up[2] = (pz - pd * dz) * (1 - keep) + (uz - ud * dz) * keep;
            Joint.unit(up);
            float[] v = k.v;
            v[0] = up[0];
            v[1] = up[1];
            v[2] = up[2];
            Joint.about(v, dx, dy, dz, rad(roll + buck));
            Joint.aim(p, tail[i], Joint.BACK, at[0], at[1], at[2], dx, dy, dz, v[0], v[1], v[2], k.m);
            at[0] += dx * LONG;
            at[1] += dy * LONG;
            at[2] += dz * LONG;
            way[0] = dx;
            way[1] = dy;
            way[2] = dz;
        }
    }

    @Override
    protected void finish(Pose p, Kept k, Motion m) {
        // The second and third pairs do what the first did, a little later.
        float[] c = k.c, f = k.own, now = k.w[15], then = k.w[16];
        flap(k.beat, k.effort, now);
        for (int pair = 0; pair < 2; pair++) {
            flap(k.beat - .13f * (pair + 1), k.effort, then);
            for (int s = 0; s < 2; s++) {
                for (int j = 0; j < 5; j++) {
                    f[j] = c[OPEN + j + s * WING];
                    c[OPEN + j + s * WING] += then[j] - now[j];
                }
                wing(p, k, m, more[pair * 2 + s], s, 2 + pair * 2 + s);
                System.arraycopy(f, 0, c, OPEN + s * WING, 5);
            }
        }
        float ear = Math.max(-.2f, Math.min(1.15f, c[EAR]));
        // The rays lie back along her neck, or stand up all round her face.
        p.set[crown.index * 9] = rad(-58 + ear * 62);
        float shut = Math.max(.001f, Math.min(1, c[LID]));
        for (int i = 0; i < 2; i++) p.set[lids[i].index * 9 + 7] = shut;
        float glow = 1 + c[LUNG] * .05f;
        p.grow(gorge.name, glow, glow, 1);
        for (int i = 0; i < 4; i++) if ((m.lost & 1 << i) != 0) p.grow(crests[i].name, .001, .001, .001);
        // Going, from the tail end. What hangs from a bone goes with it, so only the last still there is ever smaller than it was.
        float gone = c[OWN + 3];
        if (gone > .001f) {
            float left = (1 - gone) * (LINKS + 2);
            for (int i = 0; i < LINKS; i++) {
                float s = Math.max(.001f, Math.min(1, left - i));
                if (s >= 1) continue;
                // One smaller, and nothing beyond it.
                p.grow(tail[i].name, s, s, s);
                if (i + 1 < LINKS) p.grow(tail[i + 1].name, .001, .001, .001);
                break;
            }
            if (gone > .985f) p.grow(hips.name, .001, .001, .001);
        }
    }

    // ---- paint

    /** Black glass from close by: a bevel down each scale and a point of light where it is roundest. */
    private static final Grain JET = (f, a, b, i, v, h) -> {
        int row = Math.floorDiv(b, 12), in = wrap(a + (row & 1) * 8, 16), up = wrap(b, 12), kind = pick(Math.floorDiv(a + (row & 1) * 8, 16), row, 63) % 9;
        if (i == 0 && open(a, b, 64, 2)) return CRACK;
        if (kind == 0 && in + up == 14 && up > 3 && up < 10) return -2;
        if (in == 4 && up == 8 || in == 5 && up == 8 || in == 4 && up == 7) return 3;
        return in == 8 ? 1 : in > 11 ? -1 : 0;
    };
    /** Beaten gold: small dimples, and engraving round the edge. */
    private static final Grain LEAF = (f, a, b, i, v, h) -> {
        int x = wrap(a + (Math.floorDiv(b, 4) & 1) * 2, 4), y = wrap(b, 4);
        if (v == 2 && h > 8) return wrap(a, 6) < 4 ? -3 : 0;
        if (i == 0 && open(a, b, 65, 2)) return CRACK;
        return x == 1 && y == 2 ? 2 : x == 2 && y == 1 ? -1 : v == 0 ? 2 : 0;
    };

    /** Black scales, each with a thread of gold under it where the light gets out; and here and there a star. */
    private static Paint night(int gold) {
        return near((f, x, y, z, u, v, w, h) -> {
            int a = along(f, x, z), b = f == Paint.UP || f == Paint.DOWN ? x : y, row = Math.floorDiv(b, 6), s = scale(a, b, 8, 6), kind = pick(Math.floorDiv(a + (row & 1) * 4, 8), row, 61) % 16;
            if (s < 0 && kind < gold) return s == -2 ? glow(NOON, 190) : glow(SUN, 130);
            int i = 1 + (s == 1 ? 2 : s < 0 ? -1 : 0) + (kind == 12 ? 1 : 0) + (f == Paint.UP ? 1 : 0) - (f == Paint.DOWN ? 1 : 0);
            return of(NIGHT, i);
        }, JET, NIGHT);
    }

    private static final Paint GILT = near((f, x, y, z, u, v, w, h) -> {
        int a = along(f, x, z), i = 2 + (v == 0 || f == Paint.UP ? 1 : 0) - (v == h - 1 && f != Paint.UP ? 1 : 0) - (f == Paint.DOWN ? 1 : 0), k = pick(Math.floorDiv(a, 3), Math.floorDiv(y, 3), f + 7) % 9;
        return of(GOLD, k == 0 ? i + 1 : k == 1 ? i - 1 : i);
    }, LEAF, GOLD);
    /** Belly: broad plates of old gold, light in the joints. */
    private static final Paint SCUTE = near((f, x, y, z, u, v, w, h) -> {
        int a = wrap(f == Paint.UP || f == Paint.DOWN || f == Paint.EAST || f == Paint.WEST ? z : x, 8);
        if (a == 0) return glow(SUN, 200);
        return of(GOLD, a == 7 ? 3 : a > 4 ? 2 : a == 1 ? 0 : 1);
    }, LEAF, GOLD);
    /** The way along her back: black slabs let into gold. */
    private static final Paint ROAD = near((f, x, y, z, u, v, w, h) -> {
        if (f != Paint.UP) return GILT.at(f, x, y, z, u, v, w, h);
        int a = wrap(z, 12), c = Math.abs(2 * u - w + 1) / 2;
        if (u < 2 || u > w - 3) return of(GOLD, a == 0 ? 1 : 3);
        if (a == 0) return glow(SUN, 150);
        if (c + a / 2 == 6 || c + a / 2 == 7) return of(GOLD, 2);
        return of(NIGHT, a == 11 ? 3 : a == 1 ? 1 : 2);
    }, JET, NIGHT, GOLD);
    private static final Paint RAY = (f, x, y, z, u, v, w, h) -> {
        int up = h - 1 - v;
        return up > h * 3 / 4 ? glow(NOON, 235) : up > h / 2 ? glow(SUN, 160) : of(GOLD, 1 + up * 5 / h);
    };

    private static int dusk(double at, int u, int v, int seed) {
        // Steps, not a fade; each step's edge is broken by a row of single pixels of the next.
        double d = at * 6;
        int i = (int) d;
        if (d - i > .8 && (u + v) % 2 == 0) i++;
        int c = of(DUSK, i);
        if (i < 3 && pick(u, v, seed) % 90 == 0) return glow(NOON, 210);
        return glow(c, i < 2 ? 40 : i < 4 ? 80 : 130);
    }

    private static Wing.Skin sail(int seed) {
        return (bay, across, along, u, v) -> {
            double edge = 1 - .10 * Math.sin(across * Math.PI);
            if (along > edge) return 0;
            if (along > edge - .025) return glow(NOON, 200);
            if (across < .03 || across > .97) return GOLD[2];
            double vein = Math.abs((along * 7 + across * 2) % 1 - .5);
            return vein > .46 ? glow(DUSK[4], 110) : dusk(Math.pow(along / edge, 1.5), u, v, seed + bay);
        };
    }

    private static Paint fin(int seed) {
        return (f, x, y, z, u, v, w, h) -> {
            double at = 1 - (v + .5) / h;
            if (v == 0) return u % 3 == 0 ? 0 : glow(NOON, 200);
            if (u % 8 == 0) return GOLD[at > .5 ? 3 : 1];
            return dusk(at, u, v, seed);
        };
    }

    // ---- boxes

    private void build() {
        hips = model.root("hips", 0, 0, 0);
        chest = hips.bone("body", 0, 0, 0);
        trunk(chest, 26, 28, -20, 30, true);
        for (int s = -1; s <= 1; s += 2) chest.box(s < 0 ? -18 : 6, -4, -16, 12, 13, 24, 0, 0, s * -14, GILT);
        neck = new Model.Bone[7];
        Model.Bone at = chest;
        for (int i = 0; i < 7; i++) {
            at = i == 0 ? chest.bone("neck1", 0, 0, -16) : at.bone("neck" + (i + 1), 0, 0, -13);
            int w = 23 - i, h = 25 - i;
            trunk(neck[i] = at, w, h, -13, 15, false);
            if (i > 0) model.sheet(13, 11, fin(71 + i), neck[i], 0, h / 2.0 + 10, 0, i < 6 ? neck[i] : at, 0, h / 2.0 + 10, -13, neck[i], 0, h / 2.0 - 1, -13, neck[i], 0, h / 2.0 - 1, 0);
        }
        head();
        tail = new Model.Bone[LINKS];
        for (int i = 0; i < LINKS; i++) {
            at = i == 0 ? chest.bone("link1", 0, 0, 6) : at.bone("link" + (i + 1), 0, 0, LONG);
            tail[i] = at;
            int w = WIDE[i], h = w + (i < 14 ? 3 : 5);
            trunk(at, w, h, -2, LONG + 3, i < 15);
            if (i < 15) for (int s = -1; s <= 1; s += 2) {
                // Rails: two thorns of gold to each link, leaning back and out.
                stick(at, v(s * (w / 2.0 - 1), h / 2.0 - 3, 6), v(s * .55, 1, .8), 11 - i / 3, 3, horn(GOLD, 1, -5, 10, true));
                stick(at, v(s * (w / 2.0 - 1), h / 2.0 - 3, 18), v(s * .55, 1, .8), 9 - i / 3, 2, horn(GOLD, 1, -4, 9, true));
            }
        }
        // From where the road ends: fins above and below, getting taller, to a great leaf at the end of her.
        int[] high = {0, 6, 12, 18, 26, 34, 38, 30, 12};
        for (int i = 14; i < LINKS; i++) {
            Model.Bone a = tail[i], b = i + 1 < LINKS ? tail[i + 1] : tail[i];
            double z = i + 1 < LINKS ? 0 : LONG, ha = WIDE[i] / 2.0 + 1, hb = i + 1 < LINKS ? WIDE[i + 1] / 2.0 + 1 : 1;
            int p = high[i - 14], q = high[i - 13], tall = Math.max(3, (p + q) / 2);
            model.sheet(LONG, tall, fin(81 + i), a, 0, ha + p, 4, b, 0, hb + q, z + 4, b, 0, hb, z, a, 0, ha, 0);
            if (i > 15) model.sheet(LONG, Math.max(3, tall * 3 / 4), fin(91 + i), a, 0, -ha - p * .75, 4, b, 0, -hb - q * .75, z + 4, b, 0, -hb, z, a, 0, -ha, 0);
        }
        for (int i = 0; i < 4; i++) crest(crests[i] = tail[CRESTS[i]].bone("crest" + (i + 1), 0, WIDE[CRESTS[i]] / 2.0 + 1, 10), i);
        double[] open = {8, -8, -18, -36, -58}, shut = {-62, 118, -78, -87, -96}, open2 = {8, -8, -20, -52}, shut2 = {-62, 118, -80, -94};
        for (int s = 0; s < 2; s++) {
            wings[s] = wing("", s, chest, tail[0], 12, 34, 44, new double[]{58, 50, 40}, new double[]{84, 60, 34}, open, shut, 3);
            more[s] = wing("2", s, tail[2], tail[3], 11, 28, 36, new double[]{48, 36}, new double[]{66, 34}, open2, shut2, 17);
            more[2 + s] = wing("3", s, tail[5], tail[6], 10, 22, 28, new double[]{38, 28}, new double[]{50, 27}, open2, shut2, 31);
        }
        offered();
        chest.bone("saddle", 0, 15, 0);
    }

    /** One great scale: black, with the gold of the one below it along its edge. */
    private static Paint door(int which) {
        return near((f, x, y, z, u, v, w, h) -> {
            if (f == Paint.DOWN) return glow(SUN, 190);
            if (f == Paint.UP) return NIGHT[4];
            return v == h - 1 ? of(GOLD, u == 0 || u == w - 1 ? 1 : 3) : of(NIGHT, 1 + which % 2 + (v == 0 ? 2 : v == 1 ? 1 : 0) + (u == 0 ? 1 : 0) - (u == w - 1 ? 1 : 0));
        }, JET, NIGHT, GOLD);
    }

    private static final int[] SILVER = ramp(0x2B3037, 0x4D565E, 0x7F8B93, 0xB9C4C8, 0xEAF2F2);

    /** A little sun on a string, such as they sell to pilgrims. */
    private static void charm(Model.Bone b, double x, double y, double z, int s) {
        b.over(x - .5, y - 5, z - .5, 1, 5, 1, -.28, plain(GOLD[1]));
        Paint sun = (f, x0, y0, z0, u, v, w, h) -> w < 3 || h < 3 ? GOLD[3] : (u == 0 || u == w - 1) && (v == 0 || v == h - 1) ? 0 : u > 0 && v > 0 && u < w - 1 && v < h - 1 ? glow(NOON, 210) : GOLD[4];
        b.over(x - .5, y - 9, z - 2, 1, 4, 4, -.15, 0, 0, s * 4, sun);
    }

    /** She has been prayed to for a long time, and been shot at for some of it. */
    private void offered() {
        for (int s = -1; s <= 1; s += 2) {
            int out = s < 0 ? Paint.WEST : Paint.EAST;
            // Scales as big as doors, standing off her sides above and below the line of light.
            for (int i = 0; i < 7; i++) {
                double w = (23 - i) / 2.0;
                for (int j = 0; j < 2; j++) Litter.plate(neck[i], out, s * (w + .3), 5 - i * .3, -3 - j * 6.5, 7, 6, 1, 13, s * 5, door(i * 3 + j));
                Litter.plate(neck[i], out, s * (w + .2), -5, -6, 8, 5, 1, 9, s * -4, door(i * 3 + 7));
            }
            for (int j = 0; j < 4; j++) Litter.plate(chest, out, s * 13.4, 6, -15 + j * 7, 8, 8, 2, 13, s * 5, door(j)); 
            for (int j = 0; j < 3; j++) Litter.plate(chest, out, s * 13.3, -6, -13 + j * 9, 9, 6, 2, 9, s * -4, door(j + 5));
            for (int i = 0; i < 16; i++) {
                double w = WIDE[i] / 2.0;
                for (int j = 0; j < 3; j++) Litter.plate(tail[i], out, s * (w + .3), w * .42, 3 + j * 8, 9, Math.max(3, (int) (w * .55)), i < 10 ? 2 : 1, 13, s * -5, door(i * 5 + j));
                for (int j = 0; j < 2; j++) Litter.plate(tail[i], out, s * (w + .2), -w * .42, 6 + j * 12, 10, Math.max(3, (int) (w * .45)), 1, 9, s * 4, door(i * 5 + j + 3));
                if (i % 2 == (s < 0 ? 0 : 1) && i < 12) charm(tail[i], s * (w + 2.4), 1, 13, s);
            }
            for (int i = 1; i < 7; i += 2) charm(neck[i], s * ((23 - i) / 2.0 + 1.8), 1, -6, s);
            // Studs down the edge of her jaw.
            for (int i = 0; i < 6; i++) Litter.rivet(head, out, s * (i < 2 ? 4.4 : i < 4 ? 5.4 : 7), 2.4, -44 + i * 6.4, GOLD);
        }
        Litter.spear(chest, v(11, 9, -6), v(.9, 1, .4), 14, 0x3A4F78);
        Litter.spear(tail[1], v(-11, 10, 8), v(-.8, 1, .3), 13, 0x8E2F3A);
        Litter.spear(tail[4], v(10, 10, 12), v(.7, 1, .5), 12, 0x2E5A3A);
        Litter.sword(neck[3], v(-9, 6, -6), v(-.8, 1, .2), 8, 0x7A2430);
        Litter.sword(tail[2], v(12, 7, 16), v(1, .8, .3), 8, 0x3A4F78);
        for (int i = 0; i < 6; i++) {
            int s = i % 2 == 0 ? -1 : 1;
            Litter.arrow(i < 2 ? neck[2 + i * 2] : tail[i - 1], v(s * 10.5, 7, i < 2 ? -5 : 9), v(s, .8, i % 3 * .3 - .2), 8, i % 3 == 0 ? 0xD8D2C0 : i % 3 == 1 ? 0xB23A34 : 0x6B7FA8);
        }
        Litter.chain(neck[0], 0, -13, -6, 3, 0, GOLD);
        Litter.lock(neck[0], 0, -19, -6, 7, SILVER);
        Paint drop = plain(glow(SUN, 230));
        // She has nearly as many bones as there can be, so there are only four of these.
        leak(jaw, 3, -6, -40, drop);
        leak(jaw, -4, -6, -26, drop);
        leak(neck[4], 0, -10, -6, drop);
        leak(tail[1], -10, -10, 8, drop);
        gilt = head.bone("gilt", 0, 0, 0);
        for (int s = -1; s <= 1; s += 2) gilt.over(s < 0 ? -8 : 7, 1, -20, 1, 2, 5, .2, plain(glow(0xFF9A1E, 250))).over(s < 0 ? -7.4 : 5.4, .6, -26.4, 2, 2, 1, .2, plain(glow(0xFF9A1E, 250)));
    }

    /** A length of her: eight-sided as near as boxes come to it, black, gold below, a line of light down each flank, and a way to walk on top. */
    private static void trunk(Model.Bone b, int w, int h, double z, int l, boolean road) {
        int cut = Math.max(1, w / 6);
        Paint hide = night(3);
        b.box(-w / 2.0, -h / 2.0 + cut, z, w, h - 2 * cut, l, hide).box(-w / 2.0 + cut, -h / 2.0, z, w - 2 * cut, h, l, hide);
        if (w > 6) {
            b.box(-w / 2.0 + cut + 1, -h / 2.0 - 1, z, w - 2 * cut - 2, 3, l, SCUTE);
            Paint line = (f, x, y, zz, u, v, ww, hh) -> v == 0 ? GOLD[4] : v == hh - 1 ? GOLD[1] : glow(wrap(zz, 6) < 2 ? NOON : SUN, 215);
            for (int s = -1; s <= 1; s += 2) b.box(s < 0 ? -w / 2.0 - .6 : w / 2.0 - .4, -1.5, z, 1, 3, l, line);
        }
        if (road) b.box(-w / 2.0 + cut - 1, h / 2.0 - 2, z, w - 2 * cut + 2, 3, l, ROAD);
    }

    /** A gate of rays across her back, that somebody can stand behind. */
    /** One by itself, as it falls. */
    private static Model shed(int i) {
        Model m = new Model("vesper_crest" + (i + 1), 8);
        m.fine = 2;
        crest(m.root("crest", 0, 2, 0), i);
        return m.done();
    }

    private static void crest(Model.Bone b, int i) {
        int big = 30 - i * 3;
        b.box(-6, -2, -4, 12, 7, 8, GILT).box(-3, 4, -3, 6, 6, 6, plain(glow(SUN, 170))).box(-2, 5, -3.5, 4, 4, 7, plain(glow(NOON, 190)));
        for (int r = -3; r <= 3; r++) {
            double a = Math.toRadians(r * 24);
            int l = r == 0 ? big : Math.abs(r) == 2 ? big * 3 / 4 : big / 2;
            stick(b, v(Math.sin(a) * 5, 4 + Math.cos(a) * 4, 0), v(Math.sin(a), Math.cos(a), .25), l, Math.abs(r) % 2 == 0 ? 4 : 3, RAY);
        }
    }

    private Wing wing(String which, int side, Model.Bone on, Model.Bone next, double x, int a, int b, double[] near, double[] far, double[] open, double[] shut, int seed) {
        int s = side == 0 ? -1 : 1;
        Wing w = new Wing(which, s, on, next, x, 5, 2, a, b, near, far, open, shut);
        w.foldLift = 24;
        w.foldSweep = -4;
        w.seam(x + 1, 2, 20, x, 2, 22);
        w.skin(model, sail(seed));
        int t = a > 30 ? 8 : a > 25 ? 7 : 6;
        w.arm.box(s < 0 ? -a - 1 : -3, -t / 2.0, -t / 2.0, a + 4, t, t, night(4)).box(s < 0 ? -a - 3 : a - 4, -t / 2.0 - 1, -t / 2.0 - 1, 7, t + 2, t + 2, GILT);
        w.fore.box(s < 0 ? -b : 0, -t / 2.0 + 1, -t / 2.0 + 1, b, t - 2, t - 2, night(4)).box(s < 0 ? -b - 2 : b - 3, -t / 2.0, -t / 2.0, 5, t, t, GILT);
        stick(w.fore, v(s * b, 0, -2), v(s * .4, .2, -1), 10, 3, horn(GOLD, 1, -5, 10, true));
        for (int f = 0; f < near.length; f++) {
            int n = (int) near[f], d = (int) far[f];
            w.near[f].box(s < 0 ? -n : 0, -1.5, -1.5, n, 3, 3, f == 0 ? night(5) : GILT);
            w.far[f].box(s < 0 ? -d : 0, -1, -1, d, 2, 2, GILT);
        }
        return w;
    }

    private void head() {
        head = neck[6].bone("head", 0, 0, -13);
        headX = 0;
        headY = 30;
        headZ = -96;
        Paint hide = night(2), lit = plain(glow(SUN, 230));
        // Long and narrow, a pike's; every line of it runs back into the crown.
        head.box(-8, -5, -14, 16, 13, 16, hide).box(-6.5, -4, -26, 13, 10, 13, hide).box(-5, -4, -40, 10, 8, 15, hide).box(-4, -4, -49, 8, 6, 10, hide).box(-3, -6, -52, 6, 7, 4, GILT);
        head.box(-2, 6, -26, 4, 3, 26, GILT).box(-1.5, 3, -41, 3, 2, 16, GILT).box(-5, -5.5, -46, 10, 2, 44, GILT).box(-4, -6, -40, 8, 1, 36, lit);
        for (int s = -1; s <= 1; s += 2) {
            head.box(s < 0 ? -9 : 5, 4.5, -23, 4, 3, 20, 5, s * 5, s * -10, GILT).box(s < 0 ? -9.5 : 5.5, -4, -11, 4, 6, 12, 0, s * -6, 0, GILT);
            head.box(s < 0 ? -7.6 : 5.6, 0, -21, 2, 4, 7, plain(NIGHT[0])).box(s < 0 ? -8 : 7, 1, -20, 1, 2, 5, plain(glow(NOON, 254))).box(s < 0 ? -8.2 : 7.2, 1, -18, 1, 2, 1, plain(NIGHT[0]));
            // Seen from the front as well.
            head.box(s < 0 ? -7.4 : 5.4, .6, -26.4, 2, 2, 1, plain(glow(NOON, 254)));
            lids[s < 0 ? 0 : 1] = head.bone(s < 0 ? "lidL" : "lidR", s * 7, 5, -17.5).box(-1.4, -5, -3.5, 3, 5, 7, hide);
            head.box(s < 0 ? -3.6 : 1.6, -1, -52.3, 2, 2, 2, plain(NIGHT[0]));
            // Long needles, up and down in turn, outside her lips.
            int[] l = {9, 4, 7, 4, 6, 4, 5, 3, 4};
            for (int i = 0; i < l.length; i++) head.box(s * (i < 2 ? 3.2 : i < 5 ? 4.4 : 5.4) - .5, -5 - l[i], -50.5 + i * 4.4, i == 0 ? 2 : 1, l[i], i == 0 ? 2 : 1, plain(GOLD[5]));
        }
        jaw = head.bone("jaw", 0, -5, -4);
        jaw.box(-7, -6, -10, 14, 6, 12, hide).box(-5.5, -5, -26, 11, 4, 17, hide).box(-4, -4.5, -42, 8, 3, 17, hide).box(-3, -4.5, -47, 6, 4, 6, GILT).box(-4.5, -6, -30, 9, 2, 28, SCUTE).box(-4, -1.6, -40, 8, 1, 36, lit);
        for (int s = -1; s <= 1; s += 2) {
            int[] l = {8, 4, 6, 4, 5, 3, 4, 3};
            for (int i = 0; i < l.length; i++) jaw.box(s * (i < 3 ? 2.8 : i < 5 ? 3.8 : 4.8) - .5, -1.5, -45.6 + i * 4.6, 1, l[i], 1, plain(GOLD[5]));
            // Feelers, trailing.
            double[] e = stick(jaw, v(s * 3, -4, -44), v(s * .5, -.7, .8), 16, 2, GILT);
            e = stick(jaw, e, v(s * .35, -.15, 1), 18, 1, GILT);
            stick(jaw, e, v(s * .15, .25, 1), 14, 1, lit);
        }
        // Tongue: a flame that never leaves the lamp.
        jaw.box(-2, -.8, -36, 4, 2, 30, plain(glow(0xFF8A2A, 220))).box(-1, -.4, -41, 2, 1, 6, plain(glow(NOON, 250)));
        gorge = head.bone("gorge", 0, -5, -6).box(-5, -3, -4, 10, 6, 9, plain(glow(NOON, 250)));
        head.bone("mouth", 0, -5, -46);
        // The sun going down behind her own face.
        crown = head.bone("crown", 0, 3, 0);
        Paint ring = (f, x, y, z, u, v, w, h) -> glow((x + y) % 3 == 0 ? NOON : SUN, 235);
        for (int r = -4; r <= 4; r++) {
            double a = Math.toRadians(r * 27);
            int l = Math.abs(r) % 2 == 0 ? 34 - Math.abs(r) * 2 : 22;
            stick(crown, v(Math.sin(a) * 8, Math.cos(a) * 7, 0), v(Math.sin(a), Math.cos(a), .12), l, Math.abs(r) % 2 == 0 ? 4 : 3, RAY);
            if (r < 4) {
                double b = Math.toRadians(r * 27 + 27);
                model.sheet(9, 18, (f, x, y, z, u, v, w, h) -> v < 1 ? glow(NOON, 220) : dusk(1 - v / (double) h, u, v, 101), crown, Math.sin(a) * 25, Math.cos(a) * 24, 2, crown, Math.sin(b) * 25, Math.cos(b) * 24, 2, crown, Math.sin(b) * 8, Math.cos(b) * 7, 0, crown, Math.sin(a) * 8, Math.cos(a) * 7, 0);
            }
            double q = Math.toRadians(r * 27 + 13.5);
            if (r < 4) crown.box(Math.sin(q) * 11 - 2.5, Math.cos(q) * 10 - 1.5, -1, 5, 3, 3, 0, 0, -Math.toDegrees(q), ring);
        }
    }

    // ---- where she can be hit

    private static final Part[] PARTS = parts0();

    private static Part[] parts0() {
        java.util.List<Part> l = new java.util.ArrayList<Part>();
        for (int i = 0; i < 4; i++) l.add(new Part("crest" + (i + 1), "crest" + (i + 1), -16, -2, -4, 16, 30 - i * 3, 9, 1.3, .10, shed(i)));
        l.add(new Part("mouth", "gorge", -5, -4, -30, 5, 4, 5, 2, 0, null));
        l.add(new Part("head", "head", -9, -7, -52, 9, 9, 3, 1.3, 0, null));
        l.add(new Part("jaw", "jaw", -7, -7, -47, 7, 1, 2, 1.1, 0, null));
        for (int i = 1; i <= 7; i += 2) l.add(new Part("neck", "neck" + i, -12, -12, -26, 12, 12, 2, 1, 0, null));
        l.add(new Part("body", "body", -18, -15, -20, 18, 16, 10, .9, 0, null));
        for (int i = 0; i < LINKS; i++) l.add(new Part("back", "link" + (i + 1), -WIDE[i] / 2.0, -WIDE[i] / 2.0 - 2, -2, WIDE[i] / 2.0, WIDE[i] / 2.0 + 3, LONG, .8, 0, null));
        return l.toArray(new Part[0]);
    }

    @Override
    public Part[] parts() {
        return PARTS;
    }
}
