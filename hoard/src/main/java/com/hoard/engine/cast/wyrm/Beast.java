package com.hoard.engine.cast.wyrm;

import static com.hoard.engine.cast.wyrm.Pull.*;

import com.hoard.engine.cast.Act;
import com.hoard.engine.cast.Bulk;
import com.hoard.engine.cast.Motion;
import com.hoard.engine.cast.Part;
import com.hoard.engine.cast.Role;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Paint;
import com.hoard.engine.model.Pose;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * What all the dragons have in common: a body carried on feet that stay where they are put, a head that is held somewhere on purpose with
 * the neck finding its own way there, a tail that follows, wings that fold. A kind of dragon builds its boxes, says how it stands, and
 * writes down its acting as {@link Track}s. What it has to remember is in {@link Motion#kept}.
 */
abstract class Beast implements Role, Part.Has, Bulk {
    protected final Model model;
    /** Pixels to a block. */
    protected final float g;
    protected Model.Bone hips, waist, chest, head, jaw;
    /** Bones that swell as it breathes. They must have nothing hanging from them. */
    protected Model.Bone[] ribs = {};
    protected Model.Bone[] neck = {}, tail = {};
    protected final Limb[] legs = new Limb[4];
    /** Left, right. */
    protected final Wing[] wings = new Wing[2];
    /** How it stands when nothing is happening. */
    protected final float[] base = new float[MANY];
    /** The head's ordinary place, in pixels, in the space of the whole, and where the neck leaves the chest. */
    protected float headX, headY, headZ;
    /** How far its lower jaw reaches ahead of where the head turns, and how far below that it is when shut, in pixels. 0 for one whose jaw nobody minds. */
    protected float jawLong, jawDeep;
    /** How far its chin hangs below where the head is held, and how far ahead of that its nose is: so that neither goes into the ground. */
    protected float chin = 3, nose = 8;
    private final float[] root = new float[3];
    private float neckLong;

    /** How it walks and how it runs: blocks a second, length of a stride in blocks, the share of it a foot is in the air, how high, and when each foot goes. */
    protected Gait[] gaits = {};
    /** How far a foot may be from its place before it steps there by itself, in pixels, and how many seconds a step takes when nothing hurries it. */
    protected float slack = 2, stepTime = .25f;
    /** The spring in the tail: how quick, and how much of the swing is lost; and degrees up at each bone. */
    protected float tailQuick = 11, tailDamp = .55f;
    protected float[] tailRest = {}, tailThick = {};
    /** Beats a second when it works hard, and how far the wings go up and down, in degrees. */
    protected float beat = 1.2f, beatUp = 48, beatDown = -34, beatLift = .4f;
    /** Where the feet are drawn up to in the air: right (of a right foot), up, back, in pixels from where they stand. */
    protected float[] tuckFront = {0, 4, 4}, tuckBack = {0, 4, 8};

    private final Map<String, Track> tracks = new LinkedHashMap<String, Track>();
    private final List<Act> acts = new ArrayList<Act>();
    protected Track broken, dying;

    protected static final class Gait {
        final float speed, stride, air, high;
        final float[] when;
        /** How far the body goes up and down with it, and rolls and sways, in blocks and degrees. */
        final float bob, roll, sway;
        /** Whether the hind feet go together: then the body is thrown up once in a stride and not twice. */
        final boolean leaps;

        Gait(double speed, double stride, double air, double high, double bob, double roll, double sway, double fl, double fr, double bl, double br) {
            this.speed = (float) speed;
            this.stride = (float) stride;
            this.air = (float) air;
            this.high = (float) high;
            this.bob = (float) bob;
            this.roll = (float) roll;
            this.sway = (float) sway;
            leaps = Math.abs(bl - br) < .2;
            when = new float[]{(float) fl, (float) fr, (float) bl, (float) br};
        }
    }

    protected Beast(Model model) {
        this.model = model;
        g = model.grain;
    }

    @Override
    public final Model model() {
        return model;
    }

    @Override
    public final Act[] acts() {
        return acts.toArray(new Act[0]);
    }

    @Override
    public Part[] parts() {
        return new Part[0];
    }

    // ---- what is solid

    private String[] bulks;
    /** For each solid thing the boxes it is made of, in pixels on its bones: bone, then two corners. */
    private float[][][] solid;
    private Pose felt;
    private final float[] corner = new float[3];

    @Override
    public final String[] bulks() {
        if (bulks == null) weigh();
        return bulks;
    }

    @Override
    public final float[][] bulk(Motion m, float[][] out) {
        if (felt == null) felt = new Pose(model);
        pose(felt, m);
        return bulk(felt, out);
    }

    @Override
    public final float[][] bulk(Pose p, float[][] out) {
        if (bulks == null) weigh();
        if (out == null || out.length != solid.length) out = new float[solid.length][6];
        for (int i = 0; i < solid.length; i++) {
            float[] o = out[i];
            o[0] = o[1] = o[2] = 1e6f;
            o[3] = o[4] = o[5] = -1e6f;
            for (float[] b : solid[i]) {
                float[] at = p.at[(int) b[0]];
                for (int c = 0; c < 8; c++) {
                    com.hoard.engine.M4.point(at, b[(c & 1) == 0 ? 1 : 4], b[(c & 2) == 0 ? 2 : 5], b[(c & 4) == 0 ? 3 : 6], corner);
                    for (int k = 0; k < 3; k++) {
                        float v = corner[k] / g;
                        if (v < o[k]) o[k] = v;
                        if (v > o[k + 3]) o[k + 3] = v;
                    }
                }
            }
        }
        return out;
    }

    /** Out of the places where it can be hit: everything that is not a wing, a breakable thing or a light. */
    private void weigh() {
        List<String> names = new ArrayList<String>();
        List<float[][]> boxes = new ArrayList<float[][]>();
        String[] kinds = {"head", "neck", "body", "waist", "hips", "back", "tail"}, called = {"head", "neck", "chest", "belly", "haunches", "back", "tail"};
        for (int i = 0; i < kinds.length; i++) {
            List<float[]> all = new ArrayList<float[]>();
            for (Part a : parts()) if (a.name.equals(kinds[i])) all.add(new float[]{model.get(a.bone).index, a.x0, a.y0, a.z0, a.x1, a.y1, a.z1});
            for (int n = 0; n < all.size(); n++) {
                names.add(i == 1 || i > 4 ? called[i] + (n + 1) : called[i]);
                boxes.add(new float[][]{all.get(n)});
            }
        }
        for (int i = 0; i < 4; i++) {
            if (legs[i] == null) continue;
            names.add((i < 2 ? "forefoot" : "hindfoot") + (i % 2 == 0 ? "L" : "R"));
            Limb l = legs[i];
            // Somebody who walks on his wrists has only the last of the forearm down here.
            boxes.add(l.toes != null ? new float[][]{{l.toes.index, -5, 0, -9, 5, 5, 4}, {l.lower.index, -4, -l.b, -4, 4, -l.b / 3, 4}}
                    : new float[][]{{wings[i].fore.index, wings[i].side < 0 ? -wings[i].b - 3 : wings[i].b * .4f, -3, -3, wings[i].side < 0 ? -wings[i].b * .4f : wings[i].b + 3, 3, 3}});
        }
        // The legs above the feet: nobody is hit by them or for them, but nobody stands inside of one.
        for (int i = 0; i < 4; i++) {
            Limb l = legs[i];
            if (l == null) continue;
            if (l.toes != null) {
                names.add((i < 2 ? "foreleg" : "hindleg") + (i % 2 == 0 ? "L" : "R"));
                boxes.add(new float[][]{{l.upper.index, -4, -l.a, -4, 4, -l.a * .3f, 4}, {l.lower.index, -4, -l.b, -4, 4, 0, 4}, {l.foot.index, -3, -l.c, -3, 3, 0, 3}});
            } else {
                // And a wing that is walked on, from the elbow down, and its fingers while they lie folded along its side.
                Wing w = wings[i];
                int n = w.near.length - 1;
                names.add("wing" + (i % 2 == 0 ? "L" : "R"));
                boxes.add(new float[][]{{w.fore.index, Math.min(0, w.side * w.b), -3, -3, Math.max(0, w.side * w.b), 3, 3}});
                names.add("wingtip" + (i % 2 == 0 ? "L" : "R"));
                boxes.add(new float[][]{{w.near[n].index, Math.min(0, w.side * w.c[n]), -1, -1, Math.max(0, w.side * w.c[n]), 1, 1},
                        {w.far[n].index, Math.min(0, w.side * w.d[n]), -1, -1, Math.max(0, w.side * w.d[n]), 1, 1}});
            }
        }
        solid = boxes.toArray(new float[0][][]);
        bulks = names.toArray(new String[0]);
    }

    /** Something it can do that a fight or the game can ask for. */
    protected Track act(String name, double strike, double spent, double end, double reach, double wide) {
        Act a = new Act(name, strike, spent, end, reach, wide);
        acts.add(a);
        Track t = new Track(a);
        tracks.put(name, t);
        return t;
    }

    public final Act act(String name) {
        Track t = tracks.get(name);
        return t == null ? null : t.act;
    }

    protected final Track track(String name) {
        return tracks.get(name);
    }

    /**
     * The end of an attack: still leaning into it with its head down in front of it, getting its breath, until it takes itself in hand again.
     * This is when it can be hit, so it is long, and it is level, low, and in the middle.
     */
    protected Track spent(String name, double from, double to, double up, double bz, double pitch, double by, double hy, double hz) {
        double mid = (from + to) / 2;
        return track(name).key(from, BZ, bz, PITCH, pitch, BY, by, HY, hy, HZ, hz, HP, -6, HX, 0, HW, 0, HR, 3, JAW, 18, LUNG, 2).key(mid, JAW, 9, LUNG, 0, HY, hy + .12, HR, -1)
                .key(to, BZ, bz * .7, PITCH, pitch * .9, BY, by, HY, hy, HZ, hz, HP, -6, HX, 0, HW, 0, HR, 2, JAW, 18, LUNG, 2, OPEN2, .55, LIFT2, 0, TWIRL2, 40).rest(up);
    }

    /** Out of breath: its head hangs down in front of it with the jaw open, and its wings hang at both sides of that. Three breaths, and then it means it again. */
    protected Track pant(double by, double pitch, double bz, double hy, double hz, double jaw, double open, double lift) {
        Track t = act("pant", .3, 1.7, 2.2, 0, 0).key(.3, BY, by, PITCH, pitch, BZ, bz, HY, hy, HZ, hz, HP, -5, HR, 5, JAW, jaw, LID, .3, OPEN2, open, LIFT2, lift, BENT2, -14, TWIRL2, 58, LUNG, 2.5, TP, -8);
        for (int i = 0; i < 5; i++) t.key(.58 + i * .28, HY, hy + (i % 2 == 0 ? .16 : 0), JAW, i % 2 == 0 ? jaw * .55 : jaw, LUNG, i % 2 == 0 ? -.5 : 2.5, LIFT2, i % 2 == 0 ? lift + 5 : lift, BY, i % 2 == 0 ? by + .08 : by, HR, i % 2 == 0 ? 2 : 5);
        return t.key(1.74, HY, hy, HP, -5, LID, .25, PITCH, pitch, BZ, bz, HZ, hz, OPEN2, open, BENT2, -14, TWIRL2, 58, TP, -8).rest(2.15).cue(.3, "pant", "mouth", 1).cue(.86, "pant", "mouth", .8).cue(1.42, "pant", "mouth", .7);
    }

    /** Everything is built: measures it. */
    protected void made() {
        model.done();
        Pose p = new Pose(model);
        if (neck.length > 0) {
            float[] m = p.at[neck[0].index];
            root[0] = m[12];
            root[1] = m[13];
            root[2] = m[14];
            for (int i = 1; i < neck.length; i++) neckLong += Math.abs(neck[i].z);
            neckLong += Math.abs(head.z);
        }
        if (tailRest.length < tail.length) tailRest = java.util.Arrays.copyOf(tailRest, tail.length);
    }

    // ---- one moment

    @Override
    public final void pose(Pose p, Motion m) {
        Kept k = m.kept instanceof Kept ? (Kept) m.kept : null;
        if (k == null) m.kept = k = new Kept();
        float dt = m.time - k.time;
        if (dt < 0 || dt > .5f) k.fresh = true;
        if (k.fresh) dt = 0;
        k.dt = dt;
        k.time = m.time;
        follow(k, m);
        float[] c = k.c;
        System.arraycopy(base, 0, c, 0, MANY);
        look(k, m, c);
        living(k, m, c);
        going(k, m, c);
        flying(k, m, c);
        acting(k, m, c);
        if (m.struck > 0) {
            float a = (float) Math.toRadians(m.struckYaw), s = m.struck * m.struck;
            flinch(c, (float) Math.sin(a) * s, (float) Math.cos(a) * s);
        }
        smooth(k, m);
        p.clear();
        p.shine = Math.max(0, 1 + c[SHINE]);
        // Broken open, the light shows in the cracks, and it goes and comes slowly, as breath does.
        p.seam = m.dead >= 0 ? 0 : m.broken * (.7f + .3f * (float) Math.sin(m.time * 2.4f));
        body(p, k);
        if (neck.length > 0) head(p, k, m);
        if (tail.length > 0) tail(p, k, m);
        feet(k, m);
        for (int i = 0; i < 4; i++) if (legs[i] != null) leg(p, k, m, i);
        for (int i = 0; i < 2; i++) if (wings[i] != null) wing(p, k, m, wings[i], i, i);
        finish(p, k, m);
        boolean open = m.broken > .3f && m.dead < 0;
        if (gilt != null && !open) p.grow(gilt.name, .001, .001, .001);
        p.settle();
        run(p, m, open);
        if (k.cues != null && !k.fresh) {
            Track t = k.cues;
            for (int i = 0; i < t.cueAt.length; i++) {
                if (t.cueAt[i] <= k.cuesFrom || t.cueAt[i] > k.cuesTo) continue;
                float[] at = p.at[model.get(t.cueBone[i]).index];
                felt(m, t.cueWhat[i], at[12], at[13], at[14], t.cueHard[i]);
            }
        }
        k.fresh = false;
    }

    /** Speeds and looks, taken a little slower than they are given. */
    private void follow(Kept k, Motion m) {
        float v = (float) Math.sqrt(m.forward * m.forward + m.left * m.left), quick = k.fresh ? 1 : 1 - (float) Math.exp(-k.dt * 8);
        k.speed += (v - k.speed) * quick;
        k.going += (Math.min(1, v / .4f) - k.going) * quick;
        k.turn += (m.turning - k.turn) * quick;
        k.air += ((m.grounded || m.dead >= 0 ? 0 : 1) - k.air) * (k.fresh ? 1 : 1 - (float) Math.exp(-k.dt * 9));
        quick = k.fresh ? 1 : 1 - (float) Math.exp(-k.dt * 9);
        k.lookYaw += (Math.max(-lookFar(), Math.min(lookFar(), m.lookYaw)) - k.lookYaw) * quick;
        k.lookPitch += (Math.max(-70, Math.min(70, m.lookPitch)) - k.lookPitch) * quick;
    }

    /** How far it can turn its head, in degrees. */
    protected float lookFar() {
        return 100;
    }

    protected void look(Kept k, Motion m, float[] c) {
        c[HW] -= k.lookYaw;
        c[HP] -= k.lookPitch;
        // The head is carried round with the look, so that the neck bends and does not only twist.
        float a = (float) Math.toRadians(-k.lookYaw * .5f), x = headX - root[0], z = headZ - root[2];
        c[HX] += (x * Math.cos(a) + z * Math.sin(a) - x) / g;
        c[HZ] += (z * Math.cos(a) - x * Math.sin(a) - z) / g;
    }

    /** Breathing and fidgeting: anything it does because it is alive. */
    protected void living(Kept k, Motion m, float[] c) {
    }

    /** The body's part in walking; the feet look after themselves. */
    protected void going(Kept k, Motion m, float[] c) {
        if (gaits.length == 0 || k.going < .01f) return;
        float much = k.going * (1 - k.air), bob = gait(k.speed, 4), roll = gait(k.speed, 5), sway = gait(k.speed, 6);
        double t = k.gait * Math.PI * 2;
        int n = 0;
        while (n < gaits.length && !gaits[n].leaps) n++;
        float run = n == 0 || n == gaits.length ? 0 : Math.max(0, Math.min(1, (k.speed - gaits[n - 1].speed) / (gaits[n].speed - gaits[n - 1].speed)));
        // Highest just after the hind feet have pushed off.
        double push = run > 0 ? t - gaits[n].when[2] * Math.PI * 2 : t;
        float y = (float) -(Math.cos(t * 2 + 1.2) * (1 - run) + Math.cos(push + 2.3) * run) * bob * much;
        c[BY] += y;
        // The head is steadier than the body it is on.
        c[HY] -= y * .8f;
        c[ROLL] += (float) Math.sin(t + .4) * roll * much;
        c[BEND] += (float) Math.sin(t - .3) * sway * much;
        c[YAW] -= (float) Math.sin(t - .3) * sway * .5f * much;
        c[TCW] -= (float) Math.sin(t - .9) * sway * 3f * much;
        c[BEND] -= Math.max(-14, Math.min(14, k.turn * .12f)) * much;
    }

    protected final float gait(float speed, int what) {
        Gait a = gaits[0], b = a;
        for (Gait q : gaits) {
            b = q;
            if (q.speed >= speed) break;
            a = q;
        }
        float u = a == b ? 0 : Math.max(0, Math.min(1, (speed - a.speed) / (b.speed - a.speed)));
        switch (what) {
            case 0: return a.stride + (b.stride - a.stride) * u;
            case 1: return a.air + (b.air - a.air) * u;
            case 2: return a.high + (b.high - a.high) * u;
            case 4: return a.bob + (b.bob - a.bob) * u;
            case 5: return a.roll + (b.roll - a.roll) * u;
            default: return a.sway + (b.sway - a.sway) * u;
        }
    }

    private Gait nearest(float speed) {
        Gait best = gaits[0];
        for (Gait q : gaits) if (Math.abs(q.speed - speed) < Math.abs(best.speed - speed)) best = q;
        return best;
    }

    /** Beating its wings. It works harder the slower it goes and the faster it climbs, and rests on the air when it can. */
    protected void flying(Kept k, Motion m, float[] c) {
        if (k.air < .005f) return;
        float work = Math.max(0, Math.min(1, .75f + m.up * .12f - k.speed * .035f));
        k.effort += (work - k.effort) * (k.fresh ? 1 : 1 - (float) Math.exp(-k.dt * 2.5));
        k.beat += k.dt * beat * (.55f + .45f * k.effort);
        // The working stroke begins at nought, and is the one that is heard.
        if (k.beat >= 1 && k.effort > .35f && k.air > .5f) felt(m, "beat", 0, 0, 0, k.effort);
        k.beat -= (float) Math.floor(k.beat);
        // Down for a little less than half of it: the working stroke is the quick one.
        float u = k.beat < .45f ? k.beat / .45f * .5f : .5f + (k.beat - .45f) / .55f * .5f, a = u * 2 * (float) Math.PI, amp = (.25f + .75f * k.effort) * Math.min(1, k.effort * 4) * k.air;
        float up = (float) Math.cos(a), rising = Math.max(0, -(float) Math.sin(a)), falling = Math.max(0, (float) Math.sin(a));
        float glide = 1 - amp;
        for (int i = 0; i < 2; i++) {
            int w = i * WING;
            c[OPEN + w] += (1 - c[OPEN + w]) * k.air;
            c[OPEN + w] -= rising * .30f * amp;
            c[LIFT + w] += amp * ((beatUp + beatDown) / 2 + up * (beatUp - beatDown) / 2) + 8 * glide * k.air;
            c[TWIRL + w] += amp * (rising * 22 - falling * 16);
            c[SWEEP + w] += amp * (falling * 10 - rising * 10);
            // Banking is done with the wings as well.
            c[LIFT + w] += (i == 0 ? 1 : -1) * Math.max(-20, Math.min(20, k.turn * .12f)) * k.air;
        }
        // The body is thrown up by each stroke and sinks between them.
        float throwUp = (float) Math.sin(a - .9f) * amp;
        c[BY] += throwUp * beatLift;
        c[HY] -= throwUp * beatLift * .6f;
        float level = Math.min(1, k.speed / 8);
        c[PITCH] += k.air * (Math.max(-60, Math.min(50, m.up * 5)) * level + 32 * (1 - level) + throwUp * 4);
        c[ROLL] -= k.air * Math.max(-50, Math.min(50, k.turn * .5f)) * level;
    }

    private void acting(Kept k, Motion m, float[] c) {
        float pop = 0, before = k.actTime;
        k.cues = null;
        if (m.dead >= 0) {
            if (!k.dying) {
                pop = .3f;
                before = -1;
            }
            k.cues = dying;
            k.cuesFrom = before;
            k.cuesTo = k.actTime = m.dead;
            k.dying = true;
            k.act = null;
            if (dying != null) dying.add(m.dead, 1, c);
        } else {
            k.dying = false;
            if (m.act != k.act || m.act != null && m.actTime < k.actTime - .05f) {
                pop = .22f;
                before = -1;
            }
            if (m.mood != k.mood) pop = .45f;
            k.act = m.act;
            k.actTime = m.actTime;
            k.mood = m.mood;
            if (m.act != null) {
                Track t = tracks.get(m.act.name);
                if (t != null) t.add(m.actTime, 1 - m.broken, c);
                k.cues = t;
                k.cuesFrom = before;
                k.cuesTo = m.actTime;
            }
            if (m.broken > 0 && broken != null) broken.add(m.time, m.broken, c);
        }
        if (pop > 0 && !k.fresh) {
            // Something new: what it was doing is let go of over a moment instead of all at once.
            for (int i = 0; i < MANY; i++) k.off[i] = k.last[i] - c[i];
            k.offAge = 0;
            k.offFor = pop;
        }
    }

    private void smooth(Kept k, Motion m) {
        if (k.offAge < k.offFor) {
            k.offAge += k.dt;
            float u = Math.min(1, k.offAge / k.offFor), left = 1 - u * u * (3 - 2 * u);
            for (int i = 0; i < MANY; i++) k.c[i] += k.off[i] * left;
        }
        System.arraycopy(k.c, 0, k.last, 0, MANY);
    }

    /** Thrown by a blow: so much to its right and so much ahead. */
    protected void flinch(float[] c, float right, float ahead) {
        c[HX] += right * .5f;
        c[HZ] -= ahead * .4f;
        c[HR] -= right * 18;
        c[HP] += ahead * 10;
        c[ROLL] -= right * 5;
        c[BEND] -= right * 8;
    }

    // ---- turning strings into bones

    private void body(Pose p, Kept k) {
        float[] c = k.c;
        int i = hips.index * 9;
        p.set[i] = rad(c[PITCH]);
        p.set[i + 1] = rad(c[YAW]);
        p.set[i + 2] = rad(c[ROLL]);
        p.set[i + 3] = c[BX] * g;
        p.set[i + 4] = c[BY] * g;
        p.set[i + 5] = c[BZ] * g;
        Joint.place(p, hips);
        bend(p, waist, c, .45f);
        bend(p, chest, c, .55f);
        for (int r = 0; r < ribs.length; r++) {
            float b = 1 + c[LUNG] * .06f;
            i = ribs[r].index * 9;
            p.set[i + 6] = b;
            p.set[i + 7] = b;
            Joint.place(p, ribs[r]);
        }
    }

    private static void bend(Pose p, Model.Bone b, float[] c, float share) {
        if (b == null) return;
        int i = b.index * 9;
        p.set[i] += rad(c[ARCH] * share);
        p.set[i + 1] += rad(c[BEND] * share);
        p.set[i + 2] += rad(c[TWIST] * share);
        Joint.place(p, b);
    }

    protected static float rad(float degrees) {
        return degrees * .017453292f;
    }

    static void column(float[] m, int c, float by, float[] out) {
        out[0] = m[c * 4] * by;
        out[1] = m[c * 4 + 1] * by;
        out[2] = m[c * 4 + 2] * by;
    }

    /** The head goes where it is wanted, and the neck is a curve of just its own length from the chest to the back of the skull. */
    private void head(Pose p, Kept k, Motion m) {
        float[] c = k.c, body = p.at[chest.index], a = k.p, d = k.q, e = k.r, up = k.s, right = k.t, top = k.u;
        com.hoard.engine.M4.point(body, neck[0].x, neck[0].y, neck[0].z, a);
        float x = headX + c[HX] * g + a[0] - root[0], y = headY + c[HY] * g + a[1] - root[1], z = headZ + c[HZ] * g + a[2] - root[2];
        float gape = Math.max(0, c[JAW]), hang = 0;
        if (jawLong > 0 && k.air < 1) {
            // Low down there is a floor under the jaw: it lies on that, opens as far as there is room, and lifts the head by the rest.
            float room = y - Math.max(under(m, x, z), under(m, x, z - jawLong)) - jawDeep + .45f * g, fits = (float) Math.toDegrees(Math.asin(Math.max(-.2f, Math.min(1, room / jawLong))));
            float most = Math.max(9, (fits + c[HP]) / .7f);
            if (gape > most) gape += (most - gape) * (1 - k.air);
            hang = jawDeep + jawLong * Math.max(0, (float) Math.sin(rad(gape * .7f - c[HP]))) + 4 * Math.abs((float) Math.sin(rad(c[HR])));
        }
        // Which way the head faces.
        float hp = rad(c[HP] + gape * .3f), hw = rad(c[HW]), hr = rad(c[HR]);
        e[0] = 0;
        e[1] = (float) Math.sin(hp);
        e[2] = -(float) Math.cos(hp);
        top[0] = 0;
        top[1] = (float) Math.cos(hp);
        top[2] = (float) Math.sin(hp);
        Joint.about(e, 0, 1, 0, hw);
        Joint.about(top, 0, 1, 0, hw);
        Joint.about(top, e, -hr);
        float ex = e[0], ey = e[1], ez = e[2], tx = top[0], ty = top[1], tz = top[2];
        float least = Math.max(under(m, x, z), under(m, x + ex * nose, z + ez * nose)) + Math.max(hang, chin * Math.abs(ty) + Math.max(0, -ey) * nose);
        if (y < least) y += (least - y) * (1 - k.air);
        // Out of the chest ahead and up, and into the skull from behind and below.
        column(body, 2, -1, d);
        column(body, 0, 1, right);
        column(body, 1, 1, up);
        float nape = rad(c[NAPE]);
        Joint.about(d, right, nape);
        Joint.about(up, right, nape);
        float throat = rad(c[THROAT]), ct = (float) Math.cos(throat), st = (float) Math.sin(throat);
        float ix = ex * ct + tx * st, iy = ey * ct + ty * st, iz = ez * ct + tz * st;
        float gx = x - a[0], gy = y - a[1], gz = z - a[2], far = (float) Math.sqrt(gx * gx + gy * gy + gz * gz), most = neckLong * .985f;
        if (far > most) {
            x = a[0] + gx * most / far;
            y = a[1] + gy * most / far;
            z = a[2] + gz * most / far;
        }
        float lo = 0, hi = neckLong * 2.2f;
        for (int i = 0; i < 11; i++) {
            float s = (lo + hi) / 2;
            if (curve(k.curve, a, d, x, y, z, ix, iy, iz, s) < neckLong) lo = s;
            else hi = s;
        }
        curve(k.curve, a, d, x, y, z, ix, iy, iz, (lo + hi) / 2);
        // That is only where to begin: from there it is a chain of bones that are as long as they are, held at both ends.
        int n = neck.length;
        float[] j = k.joints;
        spread(k.curve, j, n);
        for (int go = 0; go < 14; go++) {
            // Every joint wants to be between its neighbours, and the ends to run on out of the chest and into the skull.
            float ease = go < 9 ? .3f : 0;
            for (int i = 1; i < n && ease > 0; i++)
                for (int q = 0; q < 3; q++) j[i * 3 + q] += ((j[i * 3 - 3 + q] + j[i * 3 + 3 + q]) / 2 - j[i * 3 + q]) * ease;
            if (ease > 0) {
                float l0 = link(0), ln = link(n - 1);
                for (int q = 0; q < 3; q++) {
                    float in = q == 0 ? ix : q == 1 ? iy : iz, end = q == 0 ? x : q == 1 ? y : z;
                    j[3 + q] += (a[q] + d[q] * l0 - j[3 + q]) * ease;
                    j[n * 3 - 3 + q] += (end - in * ln - j[n * 3 - 3 + q]) * ease;
                }
            }
            j[n * 3] = x;
            j[n * 3 + 1] = y;
            j[n * 3 + 2] = z;
            for (int i = n - 1; i > 0; i--) hold(j, i + 1, i, link(i));
            j[0] = a[0];
            j[1] = a[1];
            j[2] = a[2];
            for (int i = 1; i <= n; i++) hold(j, i - 1, i, link(i - 1));
        }
        float px = a[0], py = a[1], pz = a[2], dx = d[0], dy = d[1], dz = d[2];
        float twist = 0;
        for (int pass = 0; pass < 2; pass++) {
            // The first time only finds how much the neck has to twist by the time it gets to the head.
            px = a[0];
            py = a[1];
            pz = a[2];
            dx = d[0];
            dy = d[1];
            dz = d[2];
            float vx = up[0], vy = up[1], vz = up[2];
            for (int i = 0; i < n; i++) {
                float len = link(i), qx = (k.joints[i * 3 + 3] - k.joints[i * 3]) / len, qy = (k.joints[i * 3 + 4] - k.joints[i * 3 + 1]) / len, qz = (k.joints[i * 3 + 5] - k.joints[i * 3 + 2]) / len;
                // The top of the neck is carried round by each bend and no further.
                float ax = dy * qz - dz * qy, ay = dz * qx - dx * qz, az = dx * qy - dy * qx, s = (float) Math.sqrt(ax * ax + ay * ay + az * az);
                if (s > 1e-5f) {
                    float[] v = k.v;
                    v[0] = vx;
                    v[1] = vy;
                    v[2] = vz;
                    Joint.about(v, ax / s, ay / s, az / s, (float) Math.atan2(s, dx * qx + dy * qy + dz * qz));
                    vx = v[0];
                    vy = v[1];
                    vz = v[2];
                }
                dx = qx;
                dy = qy;
                dz = qz;
                if (pass == 1) {
                    float[] v = k.v;
                    v[0] = vx;
                    v[1] = vy;
                    v[2] = vz;
                    Joint.about(v, dx, dy, dz, twist * (i + 1) / n);
                    Joint.aim(p, neck[i], Joint.AHEAD, px, py, pz, dx, dy, dz, v[0], v[1], v[2], k.m);
                }
                px += dx * len;
                py += dy * len;
                pz += dz * len;
            }
            if (pass == 0) {
                // The angle from our top to the head's, about the way the neck runs.
                float dot = tx * dx + ty * dy + tz * dz, wx = tx - dot * dx, wy = ty - dot * dy, wz = tz - dot * dz;
                float cx = vy * wz - vz * wy, cy = vz * wx - vx * wz, cz = vx * wy - vy * wx;
                twist = (float) Math.atan2(cx * dx + cy * dy + cz * dz, vx * wx + vy * wy + vz * wz);
                if (Math.abs(twist) > 2.4f) twist = 0;
            }
        }
        Joint.aim(p, head, Joint.AHEAD, px, py, pz, ex, ey, ez, tx, ty, tz, k.m);
        if (jaw != null) {
            p.set[jaw.index * 9] = -rad(gape);
            Joint.place(p, jaw);
        }
    }

    /** How long the neck is from this joint to the next, or to the skull. */
    private float link(int i) {
        return Math.abs(i + 1 < neck.length ? neck[i + 1].z : head.z);
    }

    /** One joint moved straight towards or away from another, until it is this far off. */
    private static void hold(float[] j, int from, int which, float length) {
        int f = from * 3, w = which * 3;
        float x = j[w] - j[f], y = j[w + 1] - j[f + 1], z = j[w + 2] - j[f + 2], l = length / Math.max(.001f, (float) Math.sqrt(x * x + y * y + z * z));
        j[w] = j[f] + x * l;
        j[w + 1] = j[f + 1] + y * l;
        j[w + 2] = j[f + 2] + z * l;
    }

    /** So many joints at even distances along the curve. */
    private static void spread(float[] curve, float[] j, int n) {
        float all = 0, gone = 0;
        for (int i = 0; i < 32; i++) all += apart(curve, i);
        int at = 0;
        for (int i = 0; i <= n; i++) {
            float want = all * i / n, here = apart(curve, at);
            while (at < 31 && gone + here < want) {
                gone += here;
                here = apart(curve, ++at);
            }
            float u = here < 1e-5f ? 0 : Math.max(0, Math.min(1, (want - gone) / here));
            for (int q = 0; q < 3; q++) j[i * 3 + q] = curve[at * 3 + q] + (curve[at * 3 + 3 + q] - curve[at * 3 + q]) * u;
        }
    }

    private static float apart(float[] c, int i) {
        float x = c[i * 3 + 3] - c[i * 3], y = c[i * 3 + 4] - c[i * 3 + 1], z = c[i * 3 + 5] - c[i * 3 + 2];
        return (float) Math.sqrt(x * x + y * y + z * z);
    }

    private static float curve(float[] out, float[] a, float[] d, float x, float y, float z, float ix, float iy, float iz, float s) {
        float px = a[0], py = a[1], pz = a[2], long_ = 0;
        float bx = px + d[0] * s, by = py + d[1] * s, bz = pz + d[2] * s, cx = x - ix * s, cy = y - iy * s, cz = z - iz * s;
        out[0] = px;
        out[1] = py;
        out[2] = pz;
        for (int i = 1; i <= 32; i++) {
            float u = i / 32f, v = 1 - u, q0 = v * v * v, q1 = 3 * v * v * u, q2 = 3 * v * u * u, q3 = u * u * u;
            float nx = a[0] * q0 + bx * q1 + cx * q2 + x * q3, ny = a[1] * q0 + by * q1 + cy * q2 + y * q3, nz = a[2] * q0 + bz * q1 + cz * q2 + z * q3;
            long_ += Math.sqrt((nx - px) * (nx - px) + (ny - py) * (ny - py) + (nz - pz) * (nz - pz));
            out[i * 3] = px = nx;
            out[i * 3 + 1] = py = ny;
            out[i * 3 + 2] = pz = nz;
        }
        return long_;
    }

    /** Each bone wants to carry on from the one before it, bent a little, and gets there late and goes past: so a turn of the hips runs down it like a whip. */
    protected void tail(Pose p, Kept k, Motion m) {
        float[] c = k.c;
        int n = tail.length;
        if (k.tail == null) {
            k.tail = new float[n * 3];
            k.tailGoes = new float[n * 3];
        }
        float turned = rad(m.turning) * k.dt;
        if (turned != 0) {
            float ct = (float) Math.cos(turned), st = (float) Math.sin(turned);
            for (int i = 0; i < n * 3; i += 3) {
                float x = k.tail[i], z = k.tail[i + 2];
                k.tail[i] = x * ct + z * st;
                k.tail[i + 2] = z * ct - x * st;
            }
        }
        int steps = k.fresh ? 1 : Math.max(1, (int) Math.ceil(k.dt * 100));
        float h = k.dt / steps;
        float[] back = k.p, up = k.q, right = k.r, at = k.s, want = k.t;
        for (int s = 0; s < steps; s++) {
            float[] hip = p.at[tail[0].parent.index];
            column(hip, 2, 1, back);
            column(hip, 1, 1, up);
            com.hoard.engine.M4.point(hip, tail[0].x, tail[0].y, tail[0].z, at);
            for (int i = 0; i < n; i++) {
                float pitch = rad(tailRest[i] + c[TCP] / n + (i == 0 ? c[TP] : 0)), yaw = rad(c[TCW] / n + (i == 0 ? c[TW] : 0));
                right[0] = up[1] * back[2] - up[2] * back[1];
                right[1] = up[2] * back[0] - up[0] * back[2];
                right[2] = up[0] * back[1] - up[1] * back[0];
                Joint.unit(right);
                want[0] = back[0];
                want[1] = back[1];
                want[2] = back[2];
                Joint.about(want, right, -pitch);
                Joint.about(want, up, -yaw);
                int j = i * 3;
                if (k.fresh) {
                    k.tail[j] = want[0];
                    k.tail[j + 1] = want[1];
                    k.tail[j + 2] = want[2];
                    k.tailGoes[j] = k.tailGoes[j + 1] = k.tailGoes[j + 2] = 0;
                } else {
                    float w = (tailQuick + c[QUICK]) * (1.5f - .7f * i / n), stiff = w * w, loss = 2 * tailDamp * w;
                    for (int x = 0; x < 3; x++) {
                        k.tailGoes[j + x] += ((want[x] - k.tail[j + x]) * stiff - k.tailGoes[j + x] * loss) * h;
                        k.tail[j + x] += k.tailGoes[j + x] * h;
                    }
                }
                back[0] = k.tail[j];
                back[1] = k.tail[j + 1];
                back[2] = k.tail[j + 2];
                Joint.unit(back);
                float len = i + 1 < n ? Math.abs(tail[i + 1].z) : 4, thick = i < tailThick.length ? tailThick[i] : 1;
                float ey = at[1] + back[1] * len, floor = under(m, at[0] + back[0] * len, at[2] + back[2] * len) + thick;
                if (k.air < .5f && ey < floor) {
                    // It lies on the ground instead of going into it.
                    float sy = Math.max(-.95f, Math.min(.95f, (floor - at[1]) / len)), flat = (float) Math.sqrt(back[0] * back[0] + back[2] * back[2]), to = (float) Math.sqrt(1 - sy * sy);
                    if (flat > 1e-4f) {
                        back[0] *= to / flat;
                        back[2] *= to / flat;
                        back[1] = sy;
                        if (k.tailGoes[j + 1] < 0) k.tailGoes[j + 1] = 0;
                    }
                }
                k.tail[j] = back[0];
                k.tail[j + 1] = back[1];
                k.tail[j + 2] = back[2];
                float dot = up[0] * back[0] + up[1] * back[1] + up[2] * back[2];
                up[0] -= dot * back[0];
                up[1] -= dot * back[1];
                up[2] -= dot * back[2];
                Joint.unit(up);
                if (s == steps - 1) Joint.aim(p, tail[i], Joint.BACK, at[0], at[1], at[2], back[0], back[1], back[2], up[0], up[1], up[2], k.m);
                at[0] += back[0] * len;
                at[1] += back[1] * len;
                at[2] += back[2] * len;
            }
        }
    }

    /** The ground there, in pixels above its own feet. */
    protected final float under(Motion m, float x, float z) {
        return m.ground == null ? 0 : m.ground.height(x / g, -z / g) * g;
    }

    /** Decides where each foot stands. A foot that is down stays exactly where it is while the body goes over it. */
    private void feet(Kept k, Motion m) {
        if (legs[0] == null && legs[2] == null) return;
        float gone = m.walked - k.walked, v = (float) Math.sqrt(m.forward * m.forward + m.left * m.left);
        k.walked = m.walked;
        if (k.fresh || gone < 0 || gone > 6) gone = 0;
        if (gone == 0 && v > .1f) gone = v * k.dt;
        float vx = v < .02f ? 0 : -m.left / v, vz = v < .02f ? -1 : -m.forward / v, turned = rad(m.turning) * k.dt;
        float ct = (float) Math.cos(turned), st = (float) Math.sin(turned), dx = vx * gone * g, dz = vz * gone * g;
        Gait way = nearest(k.speed);
        float stride = gait(k.speed, 0) * g, air = gait(k.speed, 1), high = gait(k.speed, 2) * g;
        float round = 0;
        for (Limb l : legs) if (l != null) round = Math.max(round, (float) Math.hypot(l.homeX, l.homeZ));
        float along = gone * g + Math.abs(turned) * round, step = along / stride;
        k.gait += step;
        k.gait -= (float) Math.floor(k.gait);
        boolean moving = v > .15f || Math.abs(m.turning) > 25;
        int up = 0;
        for (int i = 0; i < 4; i++) if (k.step[i] >= 0) up++;
        for (int i = 0; i < 4; i++) {
            Limb l = legs[i];
            if (l == null) continue;
            if (k.fresh) {
                k.fx[i] = l.homeX;
                k.fz[i] = l.homeZ;
                k.fy[i] = under(m, l.homeX, l.homeZ);
                k.fw[i] = 0;
                k.step[i] = -1;
                k.told[i] = 0;
            }
            // Stay where you are in the world: go backwards in the body's.
            float x = k.fx[i] - dx, z = k.fz[i] - dz;
            k.fx[i] = x * ct + z * st;
            k.fz[i] = z * ct - x * st;
            k.fw[i] += turned;
            if (k.step[i] >= 0) {
                x = k.gx[i] - dx;
                z = k.gz[i] - dz;
                k.gx[i] = x * ct + z * st;
                k.gz[i] = z * ct - x * st;
                k.gw[i] += turned;
            }
            k.heel[i] = 0;
            if (k.air >= .5f) {
                // Nothing to stand on: they wait where they will be wanted.
                float quick = Math.min(1, k.dt * 14);
                k.fx[i] += (l.homeX - k.fx[i]) * quick;
                k.fz[i] += (l.homeZ - k.fz[i]) * quick;
                k.fy[i] += (under(m, l.homeX, l.homeZ) - k.fy[i]) * quick;
                k.fw[i] -= k.fw[i] * quick;
                k.step[i] = -1;
                continue;
            }
            // Each goes when its turn comes round. Between two gaits the turns slide over, or a foot would miss its own.
            float turn = way.when[i] - k.when[i];
            turn -= Math.round(turn);
            k.when[i] += turn * (k.fresh ? 1 : 1 - (float) Math.exp(-k.dt * 4));
            float phase = k.gait - k.when[i];
            phase -= (float) Math.floor(phase);
            float off = (float) Math.hypot(k.fx[i] - l.homeX, k.fz[i] - l.homeZ), limit = (l.a + l.b) * .75f;
            if (k.step[i] < 0 && k.air < .5f) {
                boolean due = moving && phase < air * .6f && off > slack * .4f;
                boolean late = off > Math.max(limit, stride * (1 - air) * .75f);
                boolean settle = !moving && up == 0 && (off > slack || Math.abs(k.fw[i]) > .5f);
                if (due || late || settle) {
                    k.step[i] = 0;
                    k.gx[i] = k.fx[i];
                    k.gy[i] = k.fy[i];
                    k.gz[i] = k.fz[i];
                    k.gw[i] = k.fw[i];
                    up++;
                }
            }
            if (k.step[i] >= 0) {
                k.step[i] += Math.max(step / air, k.dt / stepTime * (moving ? .5f : 1));
                float ahead = moving ? stride * (1 - air) / 2 : 0, spin = v > .3f ? -rad(m.turning) * Math.min(.5f, ahead / g / v) : -rad(m.turning) * stepTime * .6f;
                float cs = (float) Math.cos(spin), ss = (float) Math.sin(spin);
                float hx = l.homeX * cs + l.homeZ * ss, hz = l.homeZ * cs - l.homeX * ss;
                if (v > .15f) {
                    hx += vx * ahead;
                    hz += vz * ahead;
                }
                float u = Math.min(1, k.step[i]), e = u * u * (3 - 2 * u), ground = under(m, hx, hz);
                k.fx[i] = k.gx[i] + (hx - k.gx[i]) * e;
                k.fz[i] = k.gz[i] + (hz - k.gz[i]) * e;
                k.fw[i] = k.gw[i] + (spin - k.gw[i]) * e;
                // Up quickly, and set down from above.
                float arc = (float) Math.sin(Math.PI * Math.pow(u, .8)), lift = moving ? high : Math.min(high, slack);
                k.fy[i] = k.gy[i] + (ground - k.gy[i]) * e + arc * lift;
                k.heel[i] = u < .5f ? (float) Math.sin(u * 2 * Math.PI) * 38 : -(float) Math.sin((u - .5f) * 2 * Math.PI) * 14;
                if (u >= 1) {
                    k.step[i] = -1;
                    k.fy[i] = ground;
                    k.heel[i] = 0;
                    up--;
                    if (k.air < .3f) felt(m, "step", k.fx[i], ground, k.fz[i], Math.min(2, .6f + k.speed * .12f));
                }
            }
        }
    }

    protected final void felt(Motion m, String what, float x, float y, float z, float strength) {
        if (m.felt.size() < 32) m.felt.add(new Motion.Felt(what, x / g, y / g, -z / g, strength));
    }

    /** Where a foot really is, once the acting and the air have had their say: into k.bx, by, bz and heel. */
    private void foothold(Pose p, Kept k, Motion m, int i) {
        Limb l = legs[i];
        float[] c = k.c;
        int f = i * FOOT;
        float x = k.fx[i], y = k.fy[i], z = k.fz[i], told = Math.max(0, Math.min(1, c[FW + f])), heel = k.heel[i] + c[FP + f];
        k.roll[i] = k.heel[i] * (1 - told) * (1 - k.air);
        if (told > 0) {
            if (k.told[i] <= 0) {
                k.tx[i] = x;
                k.ty[i] = y;
                k.tz[i] = z;
            }
            if (told >= k.told[i]) {
                float wx = l.homeX + c[FX + f] * g, wy = c[FY + f] * g, wz = l.homeZ + c[FZ + f] * g;
                x = k.tx[i] + (wx - k.tx[i]) * told;
                y = k.ty[i] + (wy - k.ty[i]) * told;
                z = k.tz[i] + (wz - k.tz[i]) * told;
                // When it is let go of, it stands where it has got to.
                k.fx[i] = x;
                k.fy[i] = Math.max(under(m, x, z), Math.min(y, k.fy[i]));
                k.fz[i] = z;
                k.step[i] = -1;
            } else {
                k.fy[i] = Math.max(under(m, x, z), k.fy[i] - k.dt * 30 * g / 16);
                // Let go of in the air, it comes down with the act and does not drop out of it.
                y = Math.max(k.fy[i], k.fy[i] + (c[FY + f] * g - k.fy[i]) * told);
            }
        }
        k.told[i] = told;
        if (k.air > .001f) {
            float[] t = i < 2 ? tuckFront : tuckBack, h = p.at[hips.index], q = k.p;
            com.hoard.engine.M4.point(h, l.homeX + Math.signum(l.homeX) * t[0] - hips.x, t[1] - hips.y, l.homeZ + t[2] - hips.z, q);
            float a = k.air * (1 - told);
            x += (q[0] - x) * a;
            y += (q[1] - y) * a;
            z += (q[2] - z) * a;
            heel += 55 * a;
        }
        k.bx[i] = x;
        k.by[i] = y;
        k.bz[i] = z;
        k.heel[i] = heel;
    }

    private void leg(Pose p, Kept k, Motion m, int i) {
        foothold(p, k, m, i);
        Limb l = legs[i];
        if (l.upper == null) return;
        float x = k.bx[i], y = k.by[i], z = k.bz[i], heel = k.heel[i], yaw = k.fw[i], told = k.told[i];
        float[] hang = p.at[l.from.index], hip = k.q;
        com.hoard.engine.M4.point(hang, l.upper.x, l.upper.y, l.upper.z, hip);
        // The long part of the foot, leaning back from the toes.
        // In a step it rolls up over them, heel first; what the acts and the air ask for goes the other way.
        float lean = rad(l.lean + heel - 1.7f * k.roll[i]), sy = (float) Math.sin(yaw), cy = (float) Math.cos(yaw);
        float ux = (float) Math.sin(lean) * sy, uy = (float) Math.cos(lean), uz = (float) Math.sin(lean) * cy;
        float ax = x + ux * l.c, ay = y + uy * l.c, az = z + uz * l.c;
        float dx = ax - hip[0], dy = ay - hip[1], dz = az - hip[2], d = (float) Math.sqrt(dx * dx + dy * dy + dz * dz), most = (l.a + l.b) * .995f, least = Math.abs(l.a - l.b) * 1.05f + .1f;
        // At the end of its stride it comes up on its toes before it is pulled off its place, and is down again a quarter into the step.
        float still = k.step[i] < 0 ? 1 : Math.max(0, 1 - k.step[i] * 4);
        if (told <= 0 && k.air < .01f && still > 0 && az > hip[2] && d > most * .93f) {
            float r = Math.min(1, (d / most - .93f) / .09f);
            lean -= r * r * (3 - 2 * r) * still * rad(l.lean + 18);
            ux = (float) Math.sin(lean) * sy;
            uy = (float) Math.cos(lean);
            uz = (float) Math.sin(lean) * cy;
            ax = x + ux * l.c;
            ay = y + uy * l.c;
            az = z + uz * l.c;
            dx = ax - hip[0];
            dy = ay - hip[1];
            dz = az - hip[2];
            d = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
        }
        if (d > most || d < least) {
            float to = Math.max(least, Math.min(most, d)), s = to / Math.max(d, .001f) - 1;
            ax += dx * s;
            ay += dy * s;
            az += dz * s;
            x += dx * s;
            y += dy * s;
            z += dz * s;
            dx *= 1 + s;
            dy *= 1 + s;
            dz *= 1 + s;
            d = to;
        }
        dx /= d;
        dy /= d;
        dz /= d;
        // The knee: in the plane of ahead and a little out.
        float[] body = p.at[hips.index];
        float px = body[8] * l.bends + body[0] * Math.signum(l.homeX) * l.out, py = body[9] * l.bends + body[1] * Math.signum(l.homeX) * l.out, pz = body[10] * l.bends + body[2] * Math.signum(l.homeX) * l.out;
        float dot = px * dx + py * dy + pz * dz;
        px -= dot * dx;
        py -= dot * dy;
        pz -= dot * dz;
        float s = (float) Math.sqrt(px * px + py * py + pz * pz);
        px /= s;
        py /= s;
        pz /= s;
        float along = (l.a * l.a - l.b * l.b + d * d) / (2 * d), off = (float) Math.sqrt(Math.max(0, l.a * l.a - along * along));
        float kx = hip[0] + dx * along + px * off, ky = hip[1] + dy * along + py * off, kz = hip[2] + dz * along + pz * off;
        // The front of the leg is the side the knee is on, or for an elbow the other.
        float hx = px * -l.bends, hy = py * -l.bends, hz = pz * -l.bends;
        Joint.aim(p, l.upper, Joint.DOWN, hip[0], hip[1], hip[2], (kx - hip[0]) / l.a, (ky - hip[1]) / l.a, (kz - hip[2]) / l.a, hx, hy, hz, k.m);
        Joint.aim(p, l.lower, Joint.DOWN, kx, ky, kz, (ax - kx) / l.b, (ay - ky) / l.b, (az - kz) / l.b, hx, hy, hz, k.m);
        Joint.aim(p, l.foot, Joint.DOWN, ax, ay, az, -ux, -uy, -uz, -sy, 0, -cy, k.m);
        // Toes lie flat while the heel comes up, and hang when the foot is off the ground.
        float point = rad(Math.max(0, heel) * (told > 0 || k.air > 0 ? .8f : .45f) - Math.max(0, -heel) * .8f), sp = (float) Math.sin(-point), cp = (float) Math.cos(-point);
        Joint.aim(p, l.toes, Joint.AHEAD, x, y, z, -sy * cp, sp, -cy * cp, sy * sp, cp, cy * sp, k.m);
    }

    /** One wing: moved by the strings for this side, and remembered in this place. */
    protected final void wing(Pose p, Kept k, Motion m, Wing w, int side, int i) {
        // If the tips would go into the ground, the arm is held higher, until they do not.
        float held = 0, long_ = w.a + w.b + w.c[0] + w.d[0];
        for (int go = 0; go < 4; go++) {
            float deep = wing(p, k, m, w, side, i, held, go == 0);
            if (deep <= .2f || k.air > .6f) break;
            held += Math.toDegrees(Math.atan2(deep, long_ * .7f));
        }
    }

    /** Returns how far its lowest finger is under the ground. */
    private float wing(Pose p, Kept k, Motion m, Wing w, int side, int i, float held, boolean first) {
        float[] c = k.c, body = p.at[w.body.index], out = k.w[0], up = k.w[1], ahead = k.w[2], d = k.w[3], at = k.w[4];
        int s = side * WING;
        float open = Math.max(0, Math.min(1.1f, c[OPEN + s])), lift = c[LIFT + s], shut = 1 - open, deep = 0;
        // The tips come after the arm: how fast it goes up or down bends them the other way.
        float speed = k.fresh || k.dt <= 0 || !first ? 0 : (lift - k.lift[i]) / k.dt;
        k.lift[i] = lift;
        lift += held;
        int steps = Math.max(1, (int) Math.ceil(k.dt * 100));
        for (int q = 0; q < steps && !k.fresh && first; q++) {
            float h = k.dt / steps;
            k.lagGoes[i] += ((Math.max(-60, Math.min(60, -speed * .16f)) - k.lag[i]) * 260 - k.lagGoes[i] * 20) * h;
            k.lag[i] += k.lagGoes[i] * h;
        }
        float lag = k.lag[i] * Math.min(1, open);
        column(body, 0, w.side, out);
        column(body, 1, 1, up);
        column(body, 2, -1, ahead);
        if (shut > 0 && w.foldRise != 0) {
            // Folded, the points of them are carried up clear of the back, for as long as it is up itself.
            float rise = w.foldRise * shut * (m.dead >= 0 ? Math.max(0, 1 - m.dead / 2) : 1) * (m.mood == Motion.SLEEP ? 1 - Math.min(1, m.moodIn) : 1);
            Joint.about(ahead, out, -rad(rise) * w.side);
            Joint.about(up, out, -rad(rise) * w.side);
        }
        // Right-handed turns on the right side are left-handed ones on the left.
        float hand = w.side;
        float sweep = rad((c[SWEEP + s] * open + w.foldSweep * shut)) * hand, raise = rad(lift + w.foldLift * shut) * hand, twirl = rad(c[TWIRL + s] * open) * hand;
        Joint.about(out, up, sweep);
        Joint.about(ahead, up, sweep);
        // Raising is about the way ahead: out goes to up.
        Joint.about(out, ahead, -raise);
        Joint.about(up, ahead, -raise);
        Joint.about(ahead, out, twirl);
        Joint.about(up, out, twirl);
        com.hoard.engine.M4.point(body, w.arm.x, w.arm.y, w.arm.z, at);
        float bent = c[BENT + s] * open;
        // Walking on it: the wrist is a foot, and the fingers lie back and up out of the way.
        float stand = w.knuckle > 0 && legs[side] != null ? Math.max(0, Math.min(1, 1 - open * 1.5f)) * (1 - k.air) : 0;
        stand = stand * stand * (3 - 2 * stand);
        float[] sa = k.w[9], sb = k.w[10], so = k.w[11], sf = k.w[12], su = k.w[13];
        if (stand > 0) propped(p, k, w, side, at, sa, sb, so, sf, su);
        plane(d, out, ahead, w.folded[0] + (w.opened[0] - w.folded[0]) * open);
        lean(d, sa, stand);
        lean(up, su, stand);
        Joint.aim(p, w.arm, w.side > 0 ? Joint.RIGHT : Joint.LEFT, at[0], at[1], at[2], d[0], d[1], d[2], up[0], up[1], up[2], k.m);
        at[0] += d[0] * w.a;
        at[1] += d[1] * w.a;
        at[2] += d[2] * w.a;
        float by = rad(bent + lag * .35f) * hand;
        Joint.about(out, ahead, -by);
        Joint.about(up, ahead, -by);
        plane(d, out, ahead, w.folded[1] + (w.opened[1] - w.folded[1]) * open);
        lean(d, sb, stand);
        Joint.aim(p, w.fore, w.side > 0 ? Joint.RIGHT : Joint.LEFT, at[0], at[1], at[2], d[0], d[1], d[2], up[0], up[1], up[2], k.m);
        float ex = at[0], ey = at[1], ez = at[2];
        at[0] += d[0] * w.b;
        at[1] += d[1] * w.b;
        at[2] += d[2] * w.b;
        by = rad(bent * .8f + lag * .45f) * hand;
        Joint.about(out, ahead, -by);
        Joint.about(up, ahead, -by);
        lean(out, so, stand);
        lean(ahead, sf, stand);
        if (w.knuckle > 0 && legs[side] != null && stand < .5f && !k.fresh) {
            // Wherever it comes down is where it will stand.
            k.fx[i] = at[0];
            k.fz[i] = at[2];
            k.fy[i] = under(m, at[0], at[2]);
            k.step[i] = -1;
        }
        float[] o = k.w[5], n = k.w[6];
        by = rad(bent * .7f + lag * .9f) * hand;
        int count = w.near.length;
        float lx = 0, ly = 0, lz = 0, mx = 0, my = 0, mz = 0;
        for (int f = 0; f < count; f++) {
            float angle = w.folded[f + 2] + (w.opened[f + 2] - w.folded[f + 2]) * open;
            plane(d, out, ahead, angle);
            Joint.aim(p, w.near[f], w.side > 0 ? Joint.RIGHT : Joint.LEFT, at[0], at[1], at[2], d[0], d[1], d[2], up[0], up[1], up[2], k.m);
            float x = at[0] + d[0] * w.c[f], y = at[1] + d[1] * w.c[f], z = at[2] + d[2] * w.c[f];
            // The outer half bends on, and lies a little further back.
            o[0] = out[0];
            o[1] = out[1];
            o[2] = out[2];
            n[0] = up[0];
            n[1] = up[1];
            n[2] = up[2];
            Joint.about(o, ahead, -by);
            Joint.about(n, ahead, -by);
            plane(d, o, ahead, angle - 7 * open);
            Joint.aim(p, w.far[f], w.side > 0 ? Joint.RIGHT : Joint.LEFT, x, y, z, d[0], d[1], d[2], n[0], n[1], n[2], k.m);
            float tx = x + d[0] * w.d[f], ty = y + d[1] * w.d[f], tz = z + d[2] * w.d[f];
            deep = Math.max(deep, Math.max(under(m, tx, tz) - ty, under(m, x, z) - y) + 1);
            if (f == count - 1) {
                mx = x;
                my = y;
                mz = z;
                lx = x + d[0] * w.d[f];
                ly = y + d[1] * w.d[f];
                lz = z + d[2] * w.d[f];
            }
        }
        // Two places in the slack of the skin between the last finger and the flank.
        float[] a = k.w[7], b = k.w[8];
        com.hoard.engine.M4.point(body, w.seam[0], w.seam[1], w.seam[2], a);
        com.hoard.engine.M4.point(p.at[w.hips.index], w.seam[3], w.seam[4], w.seam[5], b);
        float sag = -lag / 60 * .25f * (w.c[count - 1] + w.d[count - 1]);
        // Folded, there is too much of it, and it hangs down over the flank.
        float hang = Math.max(0, shut) * w.drape * (w.c[count - 1] + w.d[count - 1]), wide = hang * .35f * w.side;
        slack(p, w.web, k, (mx + a[0]) / 2 * .8f + ex * .2f + wide, (my + a[1]) / 2 * .8f + ey * .2f + sag * .5f - hang * .6f, (mz + a[2]) / 2 * .8f + ez * .2f, w);
        slack(p, w.hem, k, (lx + b[0]) / 2 * .72f + ex * .28f + wide, (ly + b[1]) / 2 * .72f + ey * .28f + sag - hang, (lz + b[2]) / 2 * .72f + ez * .28f, w);
        return deep;
    }

    /** The arm and forearm of a wing that is being walked on, and the plane its fingers are folded in. */
    private void propped(Pose p, Kept k, Wing w, int i, float[] at, float[] sa, float[] sb, float[] so, float[] sf, float[] su) {
        float x = k.bx[i], y = k.by[i] + w.knuckle, z = k.bz[i];
        float dx = x - at[0], dy = y - at[1], dz = z - at[2], d = (float) Math.sqrt(dx * dx + dy * dy + dz * dz), to = Math.max(Math.abs(w.a - w.b) + 1, Math.min((w.a + w.b) * .99f, d));
        dx /= d;
        dy /= d;
        dz /= d;
        // Elbows up, back and out, like a bat's.
        float px = w.side * .75f, py = .8f, pz = .9f, dot = px * dx + py * dy + pz * dz;
        px -= dot * dx;
        py -= dot * dy;
        pz -= dot * dz;
        float l = (float) Math.sqrt(px * px + py * py + pz * pz), along = (w.a * w.a - w.b * w.b + to * to) / (2 * to), off = (float) Math.sqrt(Math.max(0, w.a * w.a - along * along)) / l;
        float ex = dx * along + px * off, ey = dy * along + py * off, ez = dz * along + pz * off;
        sa[0] = ex / w.a;
        sa[1] = ey / w.a;
        sa[2] = ez / w.a;
        sb[0] = (dx * to - ex) / w.b;
        sb[1] = (dy * to - ey) / w.b;
        sb[2] = (dz * to - ez) / w.b;
        sf[0] = -w.side * .2f;
        sf[1] = -.62f;
        sf[2] = -.76f;
        so[0] = w.side * .16f;
        so[1] = .75f;
        so[2] = -.64f;
        Joint.unit(sf);
        dot = so[0] * sf[0] + so[1] * sf[1] + so[2] * sf[2];
        for (int j = 0; j < 3; j++) so[j] -= dot * sf[j];
        Joint.unit(so);
        su[0] = w.side * (so[1] * sf[2] - so[2] * sf[1]);
        su[1] = w.side * (so[2] * sf[0] - so[0] * sf[2]);
        su[2] = w.side * (so[0] * sf[1] - so[1] * sf[0]);
    }

    /** v goes this much of the way to another direction. */
    private static void lean(float[] v, float[] to, float much) {
        if (much <= 0) return;
        for (int i = 0; i < 3; i++) v[i] += (to[i] - v[i]) * much;
        Joint.unit(v);
    }

    private static void slack(Pose p, Model.Bone b, Kept k, float x, float y, float z, Wing w) {
        float[] h = p.at[w.body.index], m = k.m;
        System.arraycopy(h, 0, m, 0, 16);
        m[12] = x;
        m[13] = y;
        m[14] = z;
        Joint.put(p, b, m);
    }

    private static void plane(float[] d, float[] out, float[] ahead, float degrees) {
        float c = (float) Math.cos(rad(degrees)), s = (float) Math.sin(rad(degrees));
        for (int i = 0; i < 3; i++) d[i] = out[i] * c + ahead[i] * s;
    }

    // ---- what runs out of it when it is broken

    /** The same eyes in gold, a hair in front of the others. */
    protected Model.Bone gilt;
    private Model.Bone[] sap = {};

    /** Out of a crack here, in pixels in that bone's space, it runs when it is broken. */
    protected final void leak(Model.Bone from, double x, double y, double z, Paint drop) {
        sap = java.util.Arrays.copyOf(sap, sap.length + 1);
        sap[sap.length - 1] = from.bone("sap" + sap.length, x, y, z).box(-.5, -2, -.5, 1, 2, 1, drop);
    }

    /** A drop swells and draws out, lets go, and falls to the ground; whichever way what it hangs from is turned, down is down. */
    private void run(Pose p, Motion m, boolean open) {
        // One without legs has no floor under it, and what it loses goes on falling.
        boolean floor = legs[0] != null || legs[2] != null;
        for (int i = 0; i < sap.length; i++) {
            float[] a = p.at[sap[i].index];
            float every = 1.7f + i % 3 * .45f, u = m.time / every + i * .37f, wide = .001f, long_ = .001f, down = 0;
            u -= (float) Math.floor(u);
            if (open) {
                float full = Math.min(1, u / .62f), fell = Math.max(0, u - .62f) * every;
                wide = .5f + full * .7f;
                long_ = fell > 0 ? 1.1f : .3f + full * full * 1.5f;
                down = 9 * g * fell * fell;
                if (floor && a[13] - down < 1) wide = long_ = .001f;
            }
            for (int j = 0; j < 12; j++) a[j] = 0;
            a[0] = a[10] = wide;
            a[5] = long_;
            a[13] -= down;
        }
    }

    /** Eyes, ears and anything else of its own, once the rest is in its place. */
    protected void finish(Pose p, Kept k, Motion m) {
    }

    // ---- small change for fidgeting: the same every time for the same moment and the same creature

    static float chance(int seed, int n) {
        int h = seed * 374761393 + n * 668265263;
        h = (h ^ h >>> 13) * 1274126177;
        return ((h ^ h >>> 16) & 0xFFFFFF) / 16777216f;
    }

    /** Holds one value for a while and then goes quickly to another, -1 to 1, as an animal's head does. Changes about every so many seconds. */
    static float glance(float time, int seed, float every) {
        float t = time / every;
        int n = (int) Math.floor(t);
        float u = t - n, at = chance(seed, n) * .6f, quick = .22f / every, a = chance(seed + 7, n - 1) * 2 - 1, b = chance(seed + 7, n) * 2 - 1;
        float s = Math.max(0, Math.min(1, (u - at) / quick));
        return a + (b - a) * s * s * (3 - 2 * s);
    }

    /** 0 to 1 and back while its eyes are shut. */
    static float blink(float time, int seed) {
        float every = 3.4f, t = time / every;
        int n = (int) Math.floor(t);
        float u = (t - n - chance(seed + 3, n) * .8f) * every;
        return u < 0 || u > .22f ? 0 : u < .07f ? u / .07f : u < .11f ? 1 : 1 - (u - .11f) / .11f;
    }
}
