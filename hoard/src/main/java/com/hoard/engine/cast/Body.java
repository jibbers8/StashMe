package com.hoard.engine.cast;

import com.hoard.engine.M4;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Pose;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * What every creature that walks has in common: feet that stay where they are put, hands that go where they are told, acts written as
 * {@link Clip}s, things that swing by themselves. A kind of creature makes its model in its constructor, calls {@link #ready()}, names its
 * limbs and writes its acts; {@link Biped} and {@link Beast} know how two and four legs go.
 */
public abstract class Body implements Role {
    protected final Model model;
    protected final List<Limb> limbs = new ArrayList<Limb>();
    private final List<Act> acts = new ArrayList<Act>();
    private final Map<String, Clip> clips = new HashMap<String, Clip>();
    private final List<Dangle> dangles = new ArrayList<Dangle>();
    private final List<String> dials = new ArrayList<String>();
    private final Map<Integer, Float> behind = new HashMap<Integer, Float>();
    /** For each limb that is an arm: where its hand is held when it hangs, when it is ready to fight, and when it runs. x y z yaw pitch roll elbow. */
    private final List<float[][]> held = new ArrayList<float[][]>();
    /** The one bone everything hangs from. */
    protected int hip;
    protected Size size = Size.PERSON;
    /** Blocks a second at an easy walk and flat out, and how far a whole cycle of steps goes at each. */
    protected float walkSpeed = 1.4f, runSpeed = 5, walkStride = 1.2f, runStride = 2.6f;
    /** How much of the cycle a foot is down, walking and running, and how high it is lifted, in pixels. */
    protected float walkDown = .62f, runDown = .4f, walkLift = 2, runLift = 4;
    protected float grain = 16;
    /** Hands' pitch and roll are from level ground; if not, from wherever the chest has leant to. */
    protected boolean level = true;

    private boolean finished;

    /** Asked once, after all of its own: what everybody of its kind can do as well. */
    protected void others() {
    }

    protected Body(String name) {
        this(name, 16);
    }

    protected Body(String name, float grain) {
        model = new Model(name, grain);
        this.grain = grain;
    }

    @Override
    public final Model model() {
        return model;
    }

    @Override
    public final synchronized Act[] acts() {
        if (!finished) {
            finished = true;
            others();
        }
        return acts.toArray(new Act[0]);
    }

    @Override
    public Size size() {
        return size;
    }

    // ---- telling it what it is

    private Pose still;

    /** After the last box: paints it and finds where everything is at rest. */
    protected void ready() {
        model.done();
        still = new Pose(model);
        for (Model.Bone b : model.bones) if (b.parent == null) {
            hip = b.index;
            break;
        }
    }

    private final List<Integer> flames = new ArrayList<Integer>();

    /** A small fire: square tongues inside each other, the hottest in the middle. It gutters by itself, and leans away from where it is going. */
    protected Model.Bone flame(Model.Bone on, String name, double x, double y, double z, int size, int outer, int inner) {
        Model.Bone f = on.bone(name, x, y, z);
        com.hoard.engine.model.Paint a = com.hoard.engine.model.Coat.glow(outer, 170), b = com.hoard.engine.model.Coat.glow(inner, 235);
        double h = size / 2.0;
        if (size > 1) f.box(-h, 0, -h, size, size, size, a).over(-h, 0, -h, size, size - 1, size, .15, b).box(-h + .5, size, -h + .5, size - 1, size - 1, size - 1, 0, 45, 0, a);
        else f.box(-.5, 0, -.5, 1, 1, 1, b).box(-.5, 1, -.5, 1, 1, 1, a);
        flames.add(f.index);
        return f;
    }

    protected Limb leg(String a, String b, String c, double toe, double heel, double walkBeat, double runBeat) {
        Limb l = new Limb(c, true, still, a, b, c);
        l.toe = (float) toe;
        l.heel = (float) heel;
        l.ankle = l.rest[1];
        l.walkBeat = (float) walkBeat;
        l.runBeat = (float) runBeat;
        limbs.add(l);
        held.add(null);
        return l;
    }

    /** An arm, and where its hand is held: seven numbers each, in the space of what the shoulder hangs from. See {@link Clip}. */
    protected Limb arm(String a, String b, String c, float[] hanging, float[] ready, float[] running) {
        Limb l = new Limb(c, false, still, a, b, c);
        l.bends(model.get(a).side * .55, -.35, .75);
        limbs.add(l);
        held.add(new float[][]{hanging, ready, running == null ? ready : running});
        return l;
    }

    protected static float[] hand(double... v) {
        float[] f = new float[7];
        for (int i = 0; i < v.length; i++) f[i] = (float) v[i];
        return f;
    }

    protected void dangle(String bone, double x, double y, double z, double stiff, double drag, double weight, double most) {
        dangles.add(new Dangle(model, bone, x, y, z, stiff, drag, weight, most));
    }

    /** This bone keeps up with an act so many seconds late, so that the body leads and the rest follows. */
    protected void behind(double seconds, String... bones) {
        for (String b : bones) behind.put(model.get(b).index, (float) seconds);
    }

    protected Clip act(Act a) {
        Clip c = new Clip(this, a);
        acts.add(a);
        clips.put(a.name, c);
        return c;
    }

    final int limb(String name) {
        for (int i = 0; i < limbs.size(); i++) if (limbs.get(i).name.equals(name)) return i;
        throw new IllegalArgumentException(model.name + " has no limb that ends in " + name);
    }

    final int dial(String name) {
        int i = dials.indexOf(name);
        if (i < 0) {
            dials.add(name);
            i = dials.size() - 1;
            if (i >= 12) throw new IllegalStateException("too many dials");
        }
        return i;
    }

    final float[] ready(int limb) {
        return held.get(limb)[1];
    }

    final float[] hanging(int limb) {
        return held.get(limb)[0];
    }

    final float late(int track) {
        if (track >= Clip.LIMBS) return 0;
        Float f = behind.get(track / 9);
        return f == null ? 0 : f;
    }

    // ---- moving

    /** What one of them remembers, and room to work in. */
    protected static final class State {
        Body of;
        float time = Float.NaN, dt;
        boolean fresh;
        /** Where in its steps it is, 0 to 1 and round again; blocks a second over the ground; how much of a walk and how much of a run that is. */
        protected float cycle, pace, going, running, ready;
        /** Which way each elbow points: by itself, and with its hand put on something. */
        final float[] elbows;
        final float[] aim, lift, dial = new float[12], springs, weight;
        /** How much higher than the rest of it the ground is that each foot stands on. */
        final float[] soil;
        final Limb.Room room = new Limb.Room();
        final float[] end = new float[16], turn = new float[16], point = new float[3];
        /** 0 to 1: how much an act has hold of its feet, and blocks the act has gone forward. */
        protected float rooted, moved;
        protected float dead;
        /** The dead: how much of it lies on the ground, how far it has bounced off that, and for each limb how far it has gone slack. */
        protected float flat, bounce;
        final float[] slack;
        final float[] limp;
        /** For each hand, how far what it holds is turned up so as not to be in the ground (about x, about z), and how much higher the hand is. */
        final float[] clear;

        State(Body b) {
            slack = new float[b.limbs.size()];
            limp = new float[b.limbs.size() * 4];
            clear = new float[b.limbs.size() * 3];
            of = b;
            elbows = new float[b.limbs.size() * 8];
            aim = new float[b.limbs.size() * 8];
            lift = new float[b.limbs.size()];
            weight = new float[b.limbs.size()];
            soil = new float[b.limbs.size()];
            springs = new float[b.dangles.size() * 6];
        }

        protected float dial(int i) {
            return dial[i];
        }
    }

    /** The step it takes at this many blocks a second. */
    private float stride(float pace) {
        if (pace < walkSpeed) return walkStride * Math.max(.35f, pace / walkSpeed);
        return Ease.mix(walkStride, runStride, Ease.clamp((pace - walkSpeed) / (runSpeed - walkSpeed)));
    }

    @Override
    public final synchronized void pose(Pose p, Motion m) {
        State s = m.own instanceof State && ((State) m.own).of == this ? (State) m.own : null;
        if (s == null) m.own = s = new State(this);
        s.dt = m.time - s.time;
        s.fresh = !(s.dt >= 0 && s.dt < .3f);
        if (s.fresh) {
            s.dt = 0;
            java.util.Arrays.fill(s.elbows, 0);
            java.util.Arrays.fill(s.clear, 0);
        }
        s.time = m.time;
        float wide = 0;
        // Counted, and not "for each": that would leave something behind in every picture.
        for (int i = 0; i < limbs.size(); i++) {
            Limb l = limbs.get(i);
            if (l.foot) wide = Math.max(wide, Math.max(Math.abs(l.rest[0]), Math.abs(l.rest[2])));
        }
        s.pace = (float) Math.sqrt(m.forward * m.forward + m.left * m.left) + (float) Math.toRadians(Math.abs(m.turning)) * wide / grain;
        if (m.dead >= 0 || !m.grounded && !m.swimming) s.pace *= .3f;
        s.cycle += s.pace * s.dt / stride(s.pace);
        s.cycle -= Math.floor(s.cycle);
        s.going = Ease.soft(s.pace / (walkSpeed * .45f)) * (1 - m.broken * .5f);
        s.running = Ease.soft((s.pace - walkSpeed * 1.15f) / (runSpeed * .8f - walkSpeed * 1.15f));
        java.util.Arrays.fill(s.aim, 0);
        java.util.Arrays.fill(s.lift, 0);
        java.util.Arrays.fill(s.dial, 0);
        s.rooted = s.moved = 0;
        s.dead = m.dead < 0 ? 0 : 1;
        s.flat = s.bounce = 0;
        java.util.Arrays.fill(s.slack, 0);
        p.clear();

        Clip now = m.act == null ? null : clips.get(m.act.name), before = m.was == null || m.wasLeft <= 0 ? null : clips.get(m.was.name);
        float hold = 0;
        if (now != null) {
            hold = now.hold(m.actTime);
            if (!now.walking) s.rooted = hold;
            if (!m.act.flies()) s.moved = m.act.moved(m.actTime);
        }
        if (before != null) {
            float still = before.hold(m.wasTime) * Ease.soft(m.wasLeft);
            hold = Math.max(hold, still);
            if (!before.walking) s.rooted = Math.max(s.rooted, still);
            if (!m.was.flies()) s.moved += m.was.moved(m.wasTime) * Ease.soft(m.wasLeft);
        }
        s.ready = Math.max(Math.max(m.alert, m.guard), Math.max(hold, m.aim)) * (1 - m.broken) * (1 - s.dead);

        hold(m, s);
        live(p, m, s);
        if (now != null) {
            now.add(s, p.set, m.actTime, 1);
            raise(p, s, m.act.raised(m.actTime) * grain);
        }
        if (before != null) {
            before.add(s, p.set, m.wasTime, Ease.soft(m.wasLeft));
            raise(p, s, m.was.raised(m.wasTime) * grain * Ease.soft(m.wasLeft));
        }
        react(p, m, s);
        step(p, m, s);
        p.settle();
        support(p, s);
        if (s.dead > 0) lie(p, s);
        finish(p, m, s);
        for (int i = 0; i < limbs.size(); i++) solve(p, s, i, 0, 0, 0);
        if (s.dead == 0) for (int i = 0; i < limbs.size(); i++) if (!limbs.get(i).foot) clear(p, m, s, i, Ease.mix(.2f, 2.6f, Ease.clamp(hold)));
        after(p, m, s);
        for (int i = 0; i < flames.size(); i++) {
            int f = flames.get(i);
            float t = m.time + i * .37f + m.seed * .11f, up = .85f + .22f * wave(t * 5.3) + .14f * wave(t * 8.9 + .3), on = p.set[f * 9 + 7];
            p.set[f * 9 + 7] = on * up;
            p.set[f * 9 + 6] *= 1.12f - .12f * up;
            p.set[f * 9 + 8] *= 1.12f - .12f * up;
            turn(p, f, wave(t * 1.7) * 6 + Math.min(40, m.forward * 8), 0, wave(t * 2.3) * 7);
        }
        p.settle();
        if (!dangles.isEmpty()) {
            float turning = -(float) Math.toRadians(m.turning), going = m.act == null || s.dt <= 0 ? 0 : (m.act.moved(m.actTime) - m.act.moved(m.actTime - s.dt)) / s.dt;
            float ahead = going == 0 ? m.forward : Math.max(m.forward, going);
            for (int i = 0; i < dangles.size(); i++) dangles.get(i).swing(p, s.springs, i * 6, s.dt, s.fresh, -m.left * grain, m.up * grain, -ahead * grain, turning, s.room);
            p.settle();
        }
    }

    private void raise(Pose p, State s, float up) {
        if (up == 0) return;
        p.set[hip * 9 + 4] += up;
        for (int i = 0; i < limbs.size(); i++) if (limbs.get(i).foot) s.aim[i * 8 + 1] += up;
    }

    /** Seconds from its death until its back, or whatever comes down first, meets the ground. */
    public float lands(int how) {
        return .45f;
    }

    private int[] inHand;

    /** What it holds in its hands, by the bones all of that hangs from: what is dropped when nobody is holding it any more. */
    public synchronized final int[] inHand() {
        if (inHand != null) return inHand;
        List<Integer> l = new ArrayList<Integer>();
        for (Model.Bone b : model.bones) if (b.parent != null && !b.joined && b.parent.name.startsWith("hand")) l.add(b.index);
        int[] o = new int[l.size()];
        for (int i = 0; i < o.length; i++) o[i] = l.get(i);
        return inHand = o;
    }

    /** From now on this foot belongs to the body and not to the ground: held here from the hip, so. */
    protected final void slack(State s, int foot, float much, double x, double y, double z, double pitch) {
        s.slack[foot] = much;
        s.limp[foot * 4] = (float) x;
        s.limp[foot * 4 + 1] = (float) y;
        s.limp[foot * 4 + 2] = (float) z;
        s.limp[foot * 4 + 3] = (float) Math.toRadians(pitch);
    }

    private int trunk = -1, skull = -1;

    /** Whatever is down lies on the ground: not in it, and not above it. */
    private void lie(Pose p, State s) {
        if (trunk < 0) {
            trunk = model.has("chest") ? model.get("chest").index : hip;
            skull = model.has("head") ? model.get("head").index : hip;
        }
        float low = Math.min(Math.min(lowest(p, hip, s.point), lowest(p, trunk, s.point)), lowest(p, skull, s.point) + 1.5f), up = Math.max(-low, (s.bounce * 1.6f - low) * s.flat);
        if (up != 0) {
            p.set[hip * 9 + 4] += up;
            p.settle();
        }
        for (int i = 0; i < limbs.size(); i++) {
            Limb l = limbs.get(i);
            if (s.slack[i] <= 0) continue;
            int a = i * 8, b = i * 4;
            float[] at = p.at[l.above];
            if (l.foot) {
                Model.Bone k = model.bones.get(l.a);
                M4.point(at, k.x + s.limp[b], k.y + s.limp[b + 1], k.z + s.limp[b + 2], s.point);
                float floor = l.ankle * .9f, y = s.point[1];
                y = Math.max(floor, Ease.mix(y, floor, s.flat * .8f));
                s.aim[a] = Ease.mix(s.aim[a], s.point[0], s.slack[i]);
                s.aim[a + 1] = Ease.mix(s.aim[a + 1], y, s.slack[i]);
                s.aim[a + 2] = Ease.mix(s.aim[a + 2], s.point[2], s.slack[i]);
                s.aim[a + 4] = Ease.mix(s.aim[a + 4], s.limp[b + 3], s.slack[i]);
            } else {
                // The same for a hand, there and back again: it is told where to be in the space of the chest.
                M4.point(at, s.aim[a], s.aim[a + 1], s.aim[a + 2], s.point);
                float floor = 1.7f, y = s.point[1], to = Math.max(floor, Ease.mix(y, floor, s.flat)), by = (to - y) * s.slack[i], n = at[1] * at[1] + at[5] * at[5] + at[9] * at[9];
                s.aim[a] += at[1] * by / n;
                s.aim[a + 1] += at[5] * by / n;
                s.aim[a + 2] += at[9] * by / n;
            }
        }
    }

    /** The lowest corner of what is drawn on this bone, in the model's space. */
    private float lowest(Pose p, int bone, float[] t) {
        float[] b = model.bounds(bone);
        if (b == null) return p.at[bone][13];
        float low = Float.MAX_VALUE;
        for (int i = 0; i < 8; i++) low = Math.min(low, M4.point(p.at[bone], b[(i & 1) * 3], b[1 + (i >> 1 & 1) * 3], b[2 + (i >> 2) * 3], t)[1]);
        return low;
    }

    /** Hands to where they hang, or are held ready, or go when running. */
    private void hold(Motion m, State s) {
        for (int i = 0; i < limbs.size(); i++) {
            float[][] h = held.get(i);
            if (h == null) continue;
            float run = s.running * (1 - s.rooted);
            for (int j = 0; j < 7; j++) {
                float v = Ease.mix(h[0][j], h[1][j], s.ready);
                v = Ease.mix(v, h[2][j], run);
                s.aim[i * 8 + j] = j > 2 ? (float) Math.toRadians(v) : v;
            }
        }
    }

    /** Breathing, looking about, how its back and arms go as it walks. */
    protected abstract void live(Pose p, Motion m, State s);

    /** Being hit, reeling, dying. */
    protected abstract void react(Pose p, Motion m, State s);

    /** Its feet are where they will be; anything to be done before its arms and legs are bent to reach. */
    protected void finish(Pose p, Motion m, State s) {
    }

    /** Its limbs are where they will be; the last chance, before cloth and tails swing: faces, a second hand on a shaft. */
    protected void after(Pose p, Motion m, State s) {
    }

    /** Where each foot goes: the ground slides back under the body, and a foot that is down goes with it. */
    private void step(Pose p, Motion m, State s) {
        float turn = (float) Math.toRadians(m.turning), stride = stride(s.pace), down = Ease.mix(walkDown, runDown, s.running), lift = Ease.mix(walkLift, runLift, s.running);
        float stand = s.pace < .01f ? 0 : down * stride / s.pace;
        float air = m.grounded || m.swimming ? 0 : 1;
        for (int i = 0; i < limbs.size(); i++) {
            Limb l = limbs.get(i);
            if (!l.foot) continue;
            float out = Math.signum(l.rest[0]) * l.readyOut * s.ready * (1 - s.running), front = -l.readyFront * s.ready * (1 - s.running);
            float gx = (m.left * grain + l.rest[2] * turn) * stand, gz = (m.forward * grain - l.rest[0] * turn) * stand;
            float beat = l.walkBeat + (l.runBeat - l.walkBeat) * s.running, f = s.cycle + beat;
            f -= Math.floor(f);
            float along, up = 0, pitch, weight = 1, quick = Ease.clamp(s.pace / runSpeed);
            if (f < down) {
                float k = f / down;
                along = .5f - k;
                pitch = (1 - Ease.soft(k / .22f)) * 16 - Ease.soft((k - .62f) / .38f) * (22 + 22 * quick);
            } else {
                float k = (f - down) / (1 - down), slope = -(1 - down) / down, k2 = k * k, k3 = k2 * k;
                along = (2 * k3 - 3 * k2 + 1) * -.5f + (k3 - 2 * k2 + k) * slope + (-2 * k3 + 3 * k2) * .5f + (k3 - k2) * slope;
                up = lift * (float) Math.sin(Math.PI * Math.pow(k, .85));
                pitch = Ease.mix(-22 - 22 * quick, 16, Ease.soft(k * 1.15f));
                weight = 1 - (float) Math.sin(Math.PI * k);
            }
            float going = s.going * (1 - s.rooted), forwards = m.forward < -.1f ? -.5f : 1;
            int a = i * 8;
            // Standing for an act: over the ground as it was when the act began.
            s.aim[a] += (-gx * along) * going + l.rest[0] + out;
            s.aim[a + 1] += up * going * (1 - air) + s.lift[i] + l.rest[1];
            s.aim[a + 2] += (-gz * along) * going + l.rest[2] + front + s.moved * grain;
            s.aim[a + 4] += (float) Math.toRadians(pitch * going * forwards);
            s.weight[i] = Ease.mix(1, weight, going) * (1 - air) * (1 - Ease.clamp((s.aim[a + 1] - l.rest[1]) / 3));
            // Turned about the ankle, the toe or the heel would go into the ground: lift the ankle by as much.
            float pt = s.aim[a + 4], reach = pt > 0 ? l.heel : l.toe;
            s.aim[a + 1] += Math.abs((float) Math.sin(pt)) * reach - l.ankle * (1 - (float) Math.cos(pt));
            // The country is made of steps, and each foot stands on its own, or it would stand on nothing.
            float soil = 0;
            if (m.ground != null && air == 0 && !m.swimming && s.dead == 0) {
                soil = m.ground.height(s.aim[a] / grain, -s.aim[a + 2] / grain);
                soil = Math.max(-.62f, Math.min(.62f, soil)) * grain;
            }
            s.soil[i] = s.fresh ? soil : s.soil[i] + (soil - s.soil[i]) * Math.min(1, s.dt * 13);
            s.aim[a + 1] += s.soil[i];
        }
    }

    /** Lets the hips down far enough for every foot that has weight on it to reach the ground. */
    private void support(Pose p, State s) {
        float sink = 0;
        for (int i = 0; i < limbs.size(); i++) {
            Limb l = limbs.get(i);
            if (!l.foot || s.weight[i] <= 0) continue;
            Model.Bone b = model.bones.get(l.a);
            M4.point(p.at[l.above], b.x + p.set[l.a * 9 + 3], b.y + p.set[l.a * 9 + 4], b.z + p.set[l.a * 9 + 5], s.point);
            float dx = s.aim[i * 8] - s.point[0], dz = s.aim[i * 8 + 2] - s.point[2], long_ = (l.upper + l.lower) * .995f;
            float tall = (float) Math.sqrt(Math.max(long_ * long_ * .42f, long_ * long_ - dx * dx - dz * dz));
            sink = Math.max(sink, (s.point[1] - s.aim[i * 8 + 1] - tall) * s.weight[i]);
        }
        if (sink > 0) {
            p.set[hip * 9 + 4] -= sink;
            p.settle();
        }
    }

    private int[][] carried;

    /** For each hand, itself and everything it carries, in the order in which they hang from each other: not what swings or burns by itself. */
    private int[][] carried() {
        if (carried != null) return carried;
        int[][] to = new int[limbs.size()][];
        for (int i = 0; i < to.length; i++) {
            List<Integer> l = new ArrayList<Integer>();
            if (!limbs.get(i).foot) for (Model.Bone b : model.bones) {
                if (b.index != limbs.get(i).c && (b.parent == null || !l.contains(b.parent.index) || flames.contains(b.index) || b.name.startsWith("line"))) continue;
                boolean swings = false;
                for (Dangle d : dangles) swings |= d.bone == b.index;
                if (!swings) l.add(b.index);
            }
            to[i] = new int[l.size()];
            for (int j = 0; j < to[i].length; j++) to[i][j] = l.get(j);
        }
        return carried = to;
    }

    /** How deep the lowest corner of it is in the ground, in pixels; where that corner is goes into the point. */
    private float sunk(Pose p, Motion m, State s, int[] what) {
        float worst = -1e9f, x = 0, y = 0, z = 0;
        for (int j = 0; j < what.length; j++) {
            int k = what[j];
            if (j > 0) p.settle(k);
            float[] b = model.bounds(k), at = p.at[k];
            // Put away: it has no size.
            if (b == null || at[0] * at[0] + at[1] * at[1] + at[2] * at[2] < .01f) continue;
            for (int i = 0; i < 8; i++) {
                M4.point(at, b[(i & 1) * 3], b[1 + (i >> 1 & 1) * 3], b[2 + (i >> 2) * 3], s.point);
                if (-s.point[1] <= worst) continue;
                worst = -s.point[1];
                x = s.point[0];
                y = s.point[1];
                z = s.point[2];
            }
        }
        if (m.ground != null && worst > -10) {
            float soil = m.ground.height(x / grain, -z / grain);
            // A wall is not something one lifts a sword over.
            if (Math.abs(soil) <= .62f) worst += soil * grain;
        }
        s.point[0] = x;
        s.point[1] = y;
        s.point[2] = z;
        return worst;
    }

    /**
     * Whoever bends, sits or reels takes what he holds down with him, and then half of a sword is in the grass. It is turned up about the
     * fist until its end lies on the ground, and the fist comes up where that is not enough. may: how deep it may go, for blows that are meant to.
     */
    private void clear(Pose p, Motion m, State s, int i, float may) {
        int[] what = carried()[i];
        int c = i * 3, hand = limbs.get(i).c;
        // Coming up out of the ground, or going into it, all of him.
        float on = Ease.clamp(p.at[hip][13] / 2);
        float deep = (sunk(p, m, s, what) - may) * on;
        float x = 0, z = 0, up = 0;
        if (deep > 0) {
            float[] h = p.at[hand];
            float dx = s.point[0] - h[12], dy = s.point[1] - h[13], dz = s.point[2] - h[14];
            float flat = (float) Math.sqrt(dx * dx + dz * dz), far = Math.max(.01f, (float) Math.sqrt(flat * flat + dy * dy));
            // What hangs straight down is lifted a little first; what sticks out is turned.
            up = Math.max(Math.min(deep, 4) * (1 - Ease.soft(flat / far * 2)), Math.min(deep, 6) * Ease.soft((4 - far) / 2));
            float left = deep - up, side = Math.signum(limbs.get(i).rest[0]);
            if (left > 0 && far > 2) {
                float was = (float) Math.asin(Math.max(-1, Math.min(1, -dy / far))), to = (float) Math.asin(Math.max(-.6f, Math.min(1, (-dy - left) / far))), by = Math.max(0, was - to);
                float ox = dx + side * .5f, oz = dz - 1.2f, l = (float) Math.sqrt(ox * ox + oz * oz);
                if (l < .1f) l = .1f;
                x = -oz / l * by;
                z = ox / l * by;
            }
        }
        float quick = s.fresh ? 1 : Math.min(1, s.dt * 16);
        s.clear[c] += (x - s.clear[c]) * quick;
        s.clear[c + 1] += (z - s.clear[c + 1]) * quick;
        s.clear[c + 2] += (up - s.clear[c + 2]) * quick;
        if (Math.abs(s.clear[c]) + Math.abs(s.clear[c + 1]) + Math.abs(s.clear[c + 2]) < 1e-3f) return;
        solve(p, s, i, s.clear[c], s.clear[c + 1], s.clear[c + 2]);
        deep = (sunk(p, m, s, what) - may) * on;
        if (deep <= 0) return;
        solve(p, s, i, s.clear[c], s.clear[c + 1], s.clear[c + 2] + Math.min(deep, 9));
        for (int j = 1; j < what.length; j++) p.settle(what[j]);
    }

    /** rx, rz: a hand turned by so much more about the level line through these two, in radians; up: and held so much higher. */
    private void solve(Pose p, State s, int i, float rx, float rz, float up) {
        Limb l = limbs.get(i);
        int a = i * 8;
        M4.identity(s.turn);
        if (l.foot) {
            // A foot with nobody on it goes with its leg.
            if (s.slack[i] > 0) Limb.turns(p.at[l.above], s.turn);
            M4.turn(s.turn, 1, s.aim[a + 3]);
            M4.turn(s.turn, 0, s.aim[a + 4]);
            if (s.aim[a + 5] != 0) M4.turn(s.turn, 2, s.aim[a + 5]);
            l.reach(p, s.aim[a], s.aim[a + 1], s.aim[a + 2], s.aim[a + 6], s.turn, s.room, null, 0, 0);
            return;
        }
        float[] chest = p.at[l.above];
        M4.point(chest, s.aim[a], s.aim[a + 1], s.aim[a + 2], s.point);
        if (level && s.dead == 0) {
            // What a hand holds turns with the chest but does not lean with it, so that level is level however it bends.
            M4.identity(s.end);
            M4.turn(s.end, 1, (float) Math.atan2(chest[8], chest[10]));
        } else Limb.turns(chest, s.end);
        s.end[3] = s.end[7] = s.end[11] = 0;
        M4.turn(s.end, 1, s.aim[a + 3]);
        M4.turn(s.end, 0, s.aim[a + 4]);
        M4.turn(s.end, 2, s.aim[a + 5]);
        float by = (float) Math.sqrt(rx * rx + rz * rz);
        if (by > 1e-4f) {
            float ax = rx / by, az = rz / by, sn = (float) Math.sin(by), cs = (float) Math.cos(by);
            for (int k = 0; k < 12; k += 4) {
                float vx = s.end[k], vy = s.end[k + 1], vz = s.end[k + 2], d = (ax * vx + az * vz) * (1 - cs);
                s.end[k] = vx * cs - az * vy * sn + ax * d;
                s.end[k + 1] = vy * cs + (az * vx - ax * vz) * sn;
                s.end[k + 2] = vz * cs + ax * vy * sn + az * d;
            }
        }
        l.reach(p, s.point[0], s.point[1] + up, s.point[2], s.aim[a + 6], s.end, s.room, s.elbows, i * 8, s.dt * 26);
    }

    /** Puts a hand on a place on another bone: the far end of a shaft, the rim of a drum. much: 0 leaves the hand where it was. */
    protected void hold(Pose p, State s, int limb, int bone, float x, float y, float z, float much) {
        if (much <= 0) return;
        // The arm that carries it has been bent since, and it has gone along.
        p.settle(bone);
        Limb l = limbs.get(limb);
        M4.point(p.at[bone], x, y, z, s.point);
        float[] was = p.at[l.c];
        Limb.turns(p.at[bone], s.end);
        l.reach(p, Ease.mix(was[12], s.point[0], much), Ease.mix(was[13], s.point[1], much), Ease.mix(was[14], s.point[2], much), s.aim[limb * 8 + 6], much > .5f ? s.end : null, s.room, s.elbows, limb * 8 + 4, s.dt * 26);
    }

    // ---- small things for whoever moves it

    protected static void turn(Pose p, int bone, double x, double y, double z) {
        int i = bone * 9;
        p.set[i] += (float) Math.toRadians(x);
        p.set[i + 1] += (float) Math.toRadians(y);
        p.set[i + 2] += (float) Math.toRadians(z);
    }

    protected static void move(Pose p, int bone, double x, double y, double z) {
        int i = bone * 9 + 3;
        p.set[i] += (float) x;
        p.set[i + 1] += (float) y;
        p.set[i + 2] += (float) z;
    }

    protected static float wave(double turns) {
        return (float) Math.sin(turns * 2 * Math.PI);
    }
}
