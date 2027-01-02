package com.hoard.engine.cast;

import com.hoard.engine.model.Coat;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Pose;

import java.util.ArrayList;
import java.util.List;

/**
 * Somebody at Lord Fenn's table. Hair, ribbons and whatever else is loose on them hangs upwards in the water, as it does on all of his; {@link Motion#bare}
 * is how far it hangs down instead, {@link Motion#extra} how full of air they are, and bit 1 of {@link Motion#lost} that they blink.
 */
public class Guest extends Person {
    public static final int BLINKS = 1;

    /** A few bones one behind the other, hanging from where they are sewn on. */
    private static final class Strand {
        int[] bones;
        float lift, phase, sway;
        /** Lead at the end of it: it hangs for everybody. */
        boolean lead;
    }

    private final List<Strand> strands = new ArrayList<Strand>();
    /** A lid of its own for an eye that shuts by itself; the fan, and what sits on the head and would like to leave; or -1. */
    int wink = -1, fan = -1, hat = -1;
    /** What is in the hand and stays in it at table, and the glass that is only there while it is lifted. */
    private int glass = -1;

    Guest(String name, int flesh) {
        super(name, flesh);
        breath = 0;
        restless = .25f;
    }

    /** way: to which side of them it is, in degrees, 0 behind them and 90 to their right; lift: how far it stands away from hanging, 180 straight up. */
    Model.Bone[] loose(Model.Bone on, String name, double x, double y, double z, double way, int parts, double each, double lift, double sway) {
        Strand s = new Strand();
        s.bones = new int[parts];
        Model.Bone[] l = new Model.Bone[parts];
        Model.Bone b = on;
        for (int i = 0; i < parts; i++) {
            b = i == 0 ? b.bone(name, x, y, z).joined().turned(0, way, 0) : b.bone(name + i, 0, -each, 0).joined();
            l[i] = b;
            s.bones[i] = b.index;
        }
        s.lift = (float) lift;
        s.sway = (float) sway;
        s.phase = strands.size() * 1.7f + name.hashCode() % 7;
        strands.add(s);
        return l;
    }

    /** The last one that was sewn on has lead in it. */
    Guest lead() {
        strands.get(strands.size() - 1).lead = true;
        return this;
    }

    /** A head of it: so long, out of the crown, the back and both sides. */
    void locks(Coat c, int length, int wide, double lift) {
        double each = length / 3.0;
        int n = 0;
        for (int way : new int[]{0, 40, -40, 84, -84}) {
            double a = Math.toRadians(way);
            Model.Bone[] l = loose(headBone, "lock" + n, Math.sin(a) * 3.9, 6.6 - Math.abs(way) * .006, Math.cos(a) * 3.6 - .4, way, 3, each, lift - n * 5, 9);
            for (int i = 0; i < 3; i++) {
                double w = wide - i * .5 - (n > 2 ? 1 : 0);
                int k = (int) Math.ceil(each) + 1;
                l[i].box(-w / 2, -k + .5, -.5, (int) Math.max(1, Math.round(w)), k, i == 0 ? 2 : 1, i == 2 ? c.shade(1).torn(2) : c.shade(n % 2 - (i == 0 ? 1 : 0)));
            }
            n++;
        }
    }

    /** What they drink from: on the table it is somebody else's business. */
    void glass(Coat metal) {
        Model.Bone g = model.get("handR").bone("glass", 0, 0, 0);
        g.box(-1.5, -1, -3.6, 3, 1, 3, metal).box(-.5, 0, -2.6, 1, 2, 1, metal.shade(-1)).box(-1.5, 2, -3.6, 3, 3, 3, metal.shade(1));
        glass = g.index;
    }

    /** How far the glass is lifted, by the clock of whoever sits there: see {@link Motion#TABLE}. */
    public static float lifts(float time) {
        float c = time * .16f % 1;
        return Ease.over(c, .78f, .84f) * (1 - Ease.over(c, .93f, 1));
    }

    /** A few seconds of the fan, every so often. */
    public static float fans(float time) {
        float c = time % 9;
        return Ease.over(c, 2, 2.5f) * (1 - Ease.over(c, 5.6f, 6.2f));
    }

    @Override
    protected void live(Pose p, Motion m, State s) {
        super.live(p, m, s);
        float t = m.time, air = m.extra * (1 - s.dead);
        // In and out, for whoever still does.
        move(p, chest, 0, air * .55, 0);
        turn(p, chest, air * 2.4, 0, 0);
        turn(p, head, -air * 2, 0, 0);
        for (Strand r : strands) {
            float h = r.lead ? 1 : Ease.soft(Math.max(0, Math.min(1, m.bare))), up = 1 - h;
            for (int i = 0; i < r.bones.length; i++) {
                float part = i == 0 ? .62f : .38f / (r.bones.length - 1), w = wave(t * .13f + r.phase * .16f - i * .13f);
                turn(p, r.bones[i], -(r.lift * part * up + w * r.sway * (.35f + .65f * up) + (i == 0 ? 5 * h : 0)), 0, wave(t * .09f + r.phase * .3f - i * .1f) * r.sway * .7f * up);
            }
        }
        if (hat >= 0) {
            // On its string, as far up as that goes.
            float up = 1 - Ease.soft(Math.max(0, Math.min(1, m.bare)));
            move(p, hat, wave(t * .07f) * 1.6 * up, (6.5 + wave(t * .11f) * .9) * up, 1.5 * up);
            turn(p, hat, (-9 + wave(t * .09f) * 7) * up, wave(t * .05f) * 20 * up, wave(t * .13f) * 8 * up);
        }
        if (fan >= 0 && m.mood == Motion.TABLE) {
            float k = fans(t) * m.moodIn, beat = wave(t * 1.9f);
            aim(s, handL, new float[]{-6.4f, 9.6f + beat * .5f, -6.4f}, k, 34 + beat * 16, 74, 0);
        }
    }

    @Override
    protected void after(Pose p, Motion m, State s) {
        super.after(p, m, s);
        // A veil with lead in it is for down there. It was left there.
        if (m.bare == 1 && m.mood == Motion.STAND) for (Strand r : strands) if (r.lead) for (int b : r.bones) p.set[b * 9 + 6] = p.set[b * 9 + 7] = p.set[b * 9 + 8] = .001f;
        // They have stopped doing it, and have not noticed.
        if (lids >= 0) {
            float b = (m.lost & BLINKS) == 0 ? -1 : Ease.sometimes(m.time, m.seed, 2.6f, .2f);
            p.set[lids * 9 + 7] = b < 0 ? .001f : Math.max(.001f, wave(b / 2));
        }
        if (wink >= 0) {
            float b = Ease.sometimes(m.time, m.seed + 3, 4.4f, .5f);
            p.set[wink * 9 + 7] = b < 0 ? .001f : Math.max(.001f, Math.min(1, 1.6f * wave(b / 2)));
        }
        if (glass >= 0) for (int i = 6; i < 9; i++) p.set[glass * 9 + i] = m.mood == Motion.TABLE && m.moodIn > .5f && m.act == null && lifts(m.time) > .08f ? 1 : .001f;
        if (fan >= 0) for (int i = 6; i < 9; i++) p.set[fan * 9 + i] = 1;
    }
}
