package com.hoard.engine.cast.wyrm;

import static com.hoard.engine.cast.wyrm.Hide.*;
import static com.hoard.engine.cast.wyrm.Pull.*;

import com.hoard.engine.cast.Motion;
import com.hoard.engine.cast.Part;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Paint;
import com.hoard.engine.model.Pose;

/**
 * She keeps the spring. Bark for scales, thorns for spines, a winter tree on her head and, down her back, the only green thing left in the
 * wood. Eight pixels to a block; about twenty blocks from her nose to the end of her tail.
 */
public final class Hawthorn extends Beast {
    static final int[] BARK = ramp(0x1E1714, 0x33271F, 0x4C3A2B, 0x67503A, 0x846B4C, 0xA58C66);
    static final int[] MOSS = ramp(0x22300F, 0x364A16, 0x506B1E, 0x71902B, 0x9AB53F, 0xC6D868);
    static final int[] BIRCH = ramp(0x5C4C3F, 0x7F6C57, 0xA38E72, 0xC6B18F, 0xDFCFB0);
    static final int[] WOOD = ramp(0x4A3A31, 0x6E5949, 0x958069, 0xBCA98C, 0xDCCDB0);
    static final int[] THORN = ramp(0x2A1A1C, 0x4B2A2A, 0x7A4438, 0xB57A54, 0xE6BE8C);
    static final int[] MAY = ramp(0xB8607E, 0xE08FA6, 0xF6C3CE, 0xFFE9E8, 0xFFFFFF);
    static final int HAW = 0xFFB3202A, EYE = 0xE0C8FF5A, PUPIL = 0xFF101408;

    private final Model.Bone[] lids = new Model.Bone[2], antlers = new Model.Bone[2];

    public Hawthorn() {
        super(new Model("hawthorn", 8));
        build();
        base[NAPE] = 30;
        base[THROAT] = 22;
        base[HP] = -6;
        base[TP] = -14;
        base[TCP] = 30;
        gaits = new Gait[]{
                new Gait(.8, 2.6, .26, .5, .10, 2.4, 4, .25, .75, 0, .5),
                new Gait(3.2, 4.4, .34, .8, .16, 3, 5, .22, .72, 0, .5),
                new Gait(7, 6.5, .5, 1.1, .3, 2, 4, 0, .5, .5, 0),
                new Gait(14, 9.5, .62, 1.5, .6, 1.5, 2, .5, .62, 0, .12)};
        slack = 5;
        stepTime = .55f;
        tailQuick = 5.5f;
        tailDamp = .5f;
        made();
        acting();
    }

    private void acting() {
    }

    @Override
    protected float lookFar() {
        return 75;
    }

    @Override
    protected void living(Kept k, Motion m, float[] c) {
        float t = m.time, still = 1 - k.going, idle = still * (m.act == null && m.dead < 0 ? 1 : 0) * (1 - m.broken);
        double breath = Math.sin(t * 1.5);
        c[LUNG] += (float) breath * .5f;
        c[BY] += (float) breath * .06f;
        c[HY] += (float) Math.sin(t * 1.5 - .7) * .12f * still;
        c[HX] += (float) Math.sin(t * .61 + 1) * .35f * idle;
        c[HR] += (float) Math.sin(t * .47) * 3 * idle;
        c[TCW] += (float) Math.sin(t * .7) * 40 + (float) Math.sin(t * .33 + 2) * 20;
        c[LID] += blink(t * .6f, m.seed);
        c[LIFT] += (float) Math.sin(t * 1.5 - .4) * 1.2f;
        c[LIFT + WING] += (float) Math.sin(t * 1.5 - .4) * 1.2f;
    }

    @Override
    protected void finish(Pose p, Kept k, Motion m) {
        float shut = Math.max(.001f, Math.min(1, k.c[LID]));
        for (int i = 0; i < 2; i++) {
            p.set[lids[i].index * 9 + 7] = shut;
            if ((m.lost & 1 << i) != 0) p.grow(antlers[i].name, .001, .001, .001);
        }
    }

    // ---- paint

    /** Bark in overlapping scales, moss creeping down from the top, and pale smooth birch along the bottom. */
    private static Paint bark(int moss, int belly) {
        return (f, x, y, z, u, v, w, h) -> {
            if (f == Paint.DOWN) return of(BIRCH, wrap(z, 4) == 0 ? 0 : 1 + (pick(x / 3, z / 4, 5) & 1));
            int a = along(f, x, z), b = f == Paint.UP ? x : y;
            if (f == Paint.UP && moss > 0) return moss(x, z);
            if (moss > 0) {
                int drip = moss + pick(Math.floorDiv(a, 2), 3, 7) % 5 - 2;
                if (v < drip) return v == drip - 1 ? of(MOSS, 1) : moss(a, y);
                if (v == drip) return of(BARK, 0);
            }
            if (v >= h - belly) {
                int r = v - h + belly;
                return r == 0 ? of(BIRCH, 1) : of(BIRCH, wrap(a, 5) == 0 ? 1 : 2 + (r == 1 ? 1 : 0));
            }
            int s = scale(a, b, 6, 5), row = Math.floorDiv(b, 5), shade = pick(Math.floorDiv(a + (row & 1) * 3, 6), row, 1) % 5;
            int i = 2 + s + (shade == 0 ? 1 : shade == 1 ? -1 : 0);
            if (v == 0) i++;
            if (v == h - 1) i--;
            return of(BARK, i);
        };
    }

    private static int moss(int a, int b) {
        // Small round clumps, lit from above.
        int row = Math.floorDiv(b, 3), u = wrap(a + (row & 1) * 2, 4), v = 2 - wrap(b, 3), kind = pick(Math.floorDiv(a + (row & 1) * 2, 4), row, 3) % 7;
        int i = v == 0 ? u == 0 ? 2 : 3 : v == 1 ? u == 3 ? 1 : 2 : 1;
        if (kind == 0 && v < 2) i++;
        if (kind == 1) i--;
        if (kind == 2 && v == 0 && u == 1) return MAY[3];
        return of(MOSS, i);
    }

    private static final Paint THORNS = (f, x, y, z, u, v, w, h) -> of(THORN, h - 1 - v >= h * 3 / 4 ? 4 : h - 1 - v >= h / 2 ? 3 : h - 1 - v >= h / 4 ? 2 : 1);
    private static final Paint BLOSSOM = (f, x, y, z, u, v, w, h) -> {
        // Five petals and a red eye, over and over, with holes at the corners so that a box of it looks like a bunch.
        boolean corner = (u == 0 || u == w - 1) && (v == 0 || v == h - 1);
        if (corner) return 0;
        int a = wrap(u + (v / 3 & 1), 3), b = v % 3;
        if (a == 1 && b == 1) return 0xFFC24A5E;
        if (a != 1 && b != 1) return pick(u / 3, v / 3, f) % 3 == 0 ? MOSS[3] : MAY[f == Paint.DOWN ? 0 : 1];
        return MAY[f == Paint.DOWN ? 1 : pick(u / 3, v / 3, f + 9) % 4 == 0 ? 2 : 3];
    };
    private static final Paint PLATE = (f, x, y, z, u, v, w, h) -> {
        if (f == Paint.DOWN) return BARK[0];
        boolean edge = u == 0 || u == w - 1 || v == h - 1;
        int i = edge ? 1 : v == 0 ? 5 : wrap(u + pick(v / 2, 1, 4) % 2, 3) == 0 ? 2 : 3 + pick(u / 3, v / 3, 8) % 2;
        return of(BARK, i);
    };

    private static Paint wood(int[] r) {
        return (f, x, y, z, u, v, w, h) -> of(r, (wrap(v + u * 2, 5) == 0 ? 1 : 2) + (v < h / 2 ? 1 : 0) + (u == 0 ? 1 : 0));
    }

    // ---- boxes

    private void thorn(Model.Bone b, double x, double y, double z, double lean, double out, double length, int thick) {
        double[] way = v(out, 1, lean), at = stick(b, v(x, y - 1, z), way, length * .6, thick, THORNS);
        if (thick > 1) stick(b, at, v(out, 1, lean * 1.5), length * .5, thick - 1, plain(THORN[4]));
    }

    private void bunch(Model.Bone b, double x, double y, double z, int size) {
        b.box(x - size / 2.0, y - 1, z - size / 2.0, size, size - 1, size, BLOSSOM);
    }

    private void build() {
        Paint flank = bark(5, 5), back = bark(7, 0), limb = bark(0, 0), knee = bark(2, 0), low = bark(3, 4);
        hips = model.root("hips", 0, 30, 15);
        hips.box(-9, -9, -9, 18, 19, 19, flank).box(-11, -6, -5, 22, 13, 13, back).box(-6, 9, -9, 12, 3, 18, bark(3, 0));
        waist = hips.bone("waist", 0, 1, -8);
        waist.box(-8, -9, -13, 16, 17, 15, flank).box(-5, 7, -13, 10, 3, 14, bark(3, 0));
        chest = waist.bone("body", 0, 0, -12);
        chest.box(-10, -11, -21, 20, 22, 23, flank).box(-7, -15, -19, 14, 5, 17, bark(0, 3)).box(-13, -5, -17, 26, 14, 14, back).box(-7, 10, -20, 14, 4, 22, bark(3, 0));
        ribs = new Model.Bone[]{chest.bone("ribs", 0, -1, -4).box(-10.5, -9, -7, 21, 15, 12, flank)};
        // Thorns down the ridge, longest over the shoulders, may blossom at their feet.
        double[][] ridge = {{-17, 13, 9}, {-10, 14, 12}, {-3, 14, 11}};
        for (double[] r : ridge) {
            thorn(chest, 3.5, r[1], r[0], .55, .35, r[2], 3);
            thorn(chest, -3.5, r[1], r[0] + 2, .6, -.35, r[2] - 1, 3);
        }
        bunch(chest, 0, 14, -13, 7);
        bunch(chest, -6, 12, -6, 6);
        bunch(chest, 7, 11, -16, 6);
        bunch(chest, 5, 13, -1, 5);
        thorn(waist, 2.5, 9, -7, .7, .3, 9, 2);
        thorn(waist, -2.5, 9, -4, .7, -.3, 8, 2);
        bunch(waist, 1, 10, -10, 6);
        bunch(waist, -4, 9, -1, 5);
        thorn(hips, 3, 11, -4, .8, .35, 9, 3);
        thorn(hips, -3, 11, 1, .8, -.35, 9, 3);
        thorn(hips, 2, 11, 6, .9, .3, 7, 2);
        bunch(hips, 0, 12, -7, 6);
        bunch(hips, 6, 9, 2, 6);
        bunch(hips, -5, 11, 7, 5);
        // The skirts of moss that hang off her flanks.
        Paint skirt = (f, x, y, z, u, v, w, h) -> {
            int a = along(f, x, z), hang = h - 2 - pick(Math.floorDiv(a, 2), 1, 21) % Math.max(1, h - 3);
            return v > hang ? 0 : v == hang ? of(MOSS, 1) : moss(a, y);
        };
        for (int s = -1; s <= 1; s += 2) {
            chest.box(s < 0 ? -13.6 : 12.6, -6, -17, 1, 12, 14, skirt);
            chest.box(s < 0 ? -10.8 : 9.8, -5, -3, 1, 14, 6, skirt);
            waist.box(s < 0 ? -8.8 : 7.8, -4, -10, 1, 12, 12, skirt);
            hips.box(s < 0 ? -11.6 : 10.6, -4, -5, 1, 11, 13, skirt);
        }
        neck = new Model.Bone[8];
        Model.Bone at = chest;
        for (int i = 0; i < 8; i++) {
            at = i == 0 ? chest.bone("neck1", 0, 3, -18) : at.bone("neck" + (i + 1), 0, 0, -5);
            int w = 15 - i * 5 / 7, h = 17 - i * 6 / 7;
            neck[i] = at.box(-w / 2.0, -h / 2.0, -6, w, h, 7, bark(3, 3)).box(-w / 2.0 + 2, h / 2.0 - 1, -5, w - 4, 2, 5, PLATE);
            if (i % 2 == 0) thorn(at, i % 4 == 0 ? 1.5 : -1.5, h / 2.0, -2, .8, i % 4 == 0 ? .2 : -.2, 8 - i / 2, 2);
            else bunch(at, i % 4 == 1 ? -3 : 3, h / 2.0, -3, 5);
            // The dewlap of moss under her throat.
            if (i > 2) at.box(-.5, -h / 2.0 - 5, -5, 1, 6, 5, skirt);
        }
        head();
        tail = new Model.Bone[11];
        tailThick = new float[11];
        tailRest = new float[]{-6, -4, -2, 0, 2, 3, 4, 4, 4, 4, 4};
        for (int i = 0; i < 11; i++) {
            at = i == 0 ? hips.bone("tail1", 0, 2, 8) : at.bone("tail" + (i + 1), 0, 0, i < 3 ? 7 : 6.5);
            int w = Math.max(3, 14 - i * 11 / 9), h = Math.max(3, 15 - i * 12 / 9);
            tail[i] = at.box(-w / 2.0, -h / 2.0, -1, w, h, 9, i < 8 ? bark(Math.max(1, 3 - i / 3), i < 6 ? 3 : 1) : limb);
            if (i < 9) at.box(-w / 2.0 + 1.5, h / 2.0 - 1, 0, w - 3, 2, 6, PLATE);
            if (i < 10) thorn(at, i % 2 == 0 ? 1 : -1, h / 2.0, 3, .9, i % 2 == 0 ? .25 : -.25, 9 - i / 2.0, i < 6 ? 2 : 1);
            if (i % 3 == 1) bunch(at, i % 2 == 0 ? 3 : -3, h / 2.0 - 1, 5, 5);
            tailThick[i] = h / 2f;
        }
        // A root ball bristling with thorns.
        at.box(-4, -4, 5, 8, 8, 8, bark(2, 0));
        for (double[] d : new double[][]{{1, .2, .3}, {-1, .3, .2}, {.2, 1, .4}, {-.3, -.8, .5}, {.6, .6, 1}, {-.7, .5, 1}, {0, -.2, 1}, {.9, -.5, .6}, {-.8, -.4, .8}}) stick(at, stick(at, v(0, 0, 9), d, 8, 2, THORNS), d, 4, 1, plain(THORN[4]));
        for (int i = 0; i < 4; i++) leg(i, limb, knee, low);
        for (int i = 0; i < 2; i++) wing(i);
        chest.bone("saddle", 0, 14, -10);
    }

    private void leg(int i, Paint limb, Paint knee, Paint low) {
        boolean front = i < 2;
        int s = i % 2 == 0 ? -1 : 1;
        String n = (front ? "F" : "B") + (s < 0 ? "L" : "R");
        Model.Bone up = (front ? chest : hips).bone("thigh" + n, s * (front ? 11 : 9), front ? -3 : -1, front ? -11 : 1);
        double a = front ? 15 : 15, b = front ? 13 : 14, c = front ? 5 : 8;
        up.box(-5, -a, -6, 10, (int) a + 5, front ? 11 : 13, knee).box(s < 0 ? -6 : 4, -9, -4, 2, 11, 8, PLATE);
        Model.Bone low2 = up.bone("shin" + n, 0, -a, 0).box(-4, -b - 1, -4, 8, (int) b + 4, 8, limb).box(-3, -7, front ? 3 : -5, 6, 8, 2, PLATE);
        if (front) stick(low2, v(0, -1, 3), v(0, .5, 1), 7, 2, THORNS);
        Model.Bone heel = low2.bone("heel" + n, 0, -b, 0).box(-3.5, -c, -3.5, 7, (int) c + 3, 7, limb);
        if (!front) stick(heel, v(0, 0, 2), v(0, .4, 1), 6, 2, THORNS);
        Model.Bone toe = heel.bone("foot" + n, 0, -c, 0);
        toe.box(-5, 0, -4, 10, 5, 9, limb);
        for (int t = -1; t <= 1; t++) {
            toe.box(t * 4 - 2, 0, -10 - (t == 0 ? 1 : 0), 4, 4, 7, 0, -t * 10, 0, limb);
            toe.box(t * 5 - 1, 0, -14 - (t == 0 ? 1 : 0), 2, 3, 5, 14, -t * 10, 0, horn(THORN, 2, -3, 5, false));
        }
        toe.box(-1.5, 0, 4, 3, 3, 4, limb);
        legs[i] = new Limb(up, low2, heel, toe, s * (front ? 12f : 11f), front ? -14 : 15, front ? 1 : -1, .22f, front ? 8 : 30);
    }

    private void head() {
        head = neck[7].bone("head", 0, 0, -5);
        headX = 0;
        headY = 43;
        headZ = -50;
        Paint skin = bark(0, 0), top = bark(2, 0);
        // A wedge: broad behind, stepped down to the nose.
        head.box(-7, -4, -11, 14, 10, 13, top);
        head.box(-5.5, -3, -19, 11, 7, 9, skin).box(-4.5, -3, -26, 9, 5, 8, skin).box(-3.5, -3, -28, 7, 4, 3, skin);
        head.box(-3, 3, -20, 6, 2, 10, PLATE).box(-2, 1.4, -26, 4, 2, 7, PLATE);
        head.box(-8, -3, -6, 16, 6, 7, skin);
        for (int s = -1; s <= 1; s += 2) {
            // Brow over the eye, cheek under it, a nostril.
            head.box(s < 0 ? -8.2 : 4.2, 3.6, -14, 4, 3, 10, 7, s * 6, s * -8, PLATE);
            head.box(s < 0 ? -7.4 : 2.4, 0, -13.4, 5, 4, 3, drawn(plain(BARK[0]), "ep", new int[]{EYE, PUPIL}, Paint.NORTH, ".....", s < 0 ? "..pe." : ".ep..", s < 0 ? "..pe." : ".ep.."));
            head.box(s < 0 ? -7.6 : 6.6, .8, -13, 1, 3, 4, drawn(plain(BARK[0]), "ep", new int[]{EYE, PUPIL}, Paint.WEST, ".ep.", ".ee."));
            lids[s < 0 ? 0 : 1] = head.bone(s < 0 ? "lidL" : "lidR", s * 5.2, 4.2, -11.5).box(-2.8, -4, -2.2, 6, 4, 5, skin);
            head.box(s < 0 ? -3.9 : 1.9, 1.2, -28.4, 2, 2, 2, drawn(skin, "n", new int[]{BARK[0]}, Paint.NORTH, "..", "nn"));
            thorn(head, s * 7, 1, -1, .9, s * 1.1, 7, 2);
            thorn(head, s * 7, -2, 0, .9, s * 1.3, 5, 2);
            // Teeth: uneven, two of them long.
            double[] z = {-27, -25, -22, -20, -17, -15};
            int[] l = {2, 4, 2, 3, 2, 2};
            for (int i = 0; i < z.length; i++) {
                double x = i < 2 ? 3.2 : i < 4 ? 4 : 4.6;
                head.box(s < 0 ? -x - .5 : x - .5, -3 - l[i] + .5, z[i], 1, l[i], 1, plain(i % 2 == 0 ? BIRCH[4] : BIRCH[3]));
            }
        }
        jaw = head.bone("jaw", 0, -3, -3);
        Paint gum = (f, x, y, z, u, v, w, h) -> f == Paint.UP ? (u == 0 || u == w - 1 ? 0xFF5A2430 : 0xFF7E3440) : bark(0, 2).at(f, x, y, z, u, v, w, h);
        jaw.box(-6, -4, -9, 12, 4, 11, gum).box(-4.5, -3.6, -20, 9, 3, 12, gum).box(-3.5, -4, -24, 7, 3, 5, gum);
        for (int s = -1; s <= 1; s += 2) for (int i = 0; i < 5; i++) jaw.box(s * (i < 2 ? 2.6 : 3.7) - .5, i < 2 ? -1.4 : -.8, -23.4 + i * 3.2, 1, i == 1 ? 4 : 2, 1, plain(BIRCH[3]));
        Paint beard = (f, x, y, z, u, v, w, h) -> v > h - 2 - pick(u / 2, f, 6) % (h - 2) ? 0 : moss(along(f, x, z), y);
        jaw.box(-3, -12, -22, 1, 9, 7, beard).box(2, -11, -21, 1, 8, 7, beard).box(-3, -13, -22, 6, 10, 1, beard);
        jaw.bone("tongue", 0, 0, -4).box(-2, 0, -13, 4, 1, 13, plain(0xFFA84452));
        head.bone("mouth", 0, -3, -27);
        for (int i = 0; i < 2; i++) antler(i);
    }

    /** A winter tree in miniature: a beam that sweeps out, back and up, and boughs that fork twice. */
    private void antler(int i) {
        double s = i == 0 ? -1 : 1;
        Model.Bone b = antlers[i] = head.bone(i == 0 ? "antlerL" : "antlerR", s * 4, 5, -3);
        Paint bough = wood(WOOD);
        b.box(-3, -1, -3, 6, 3, 6, wood(BARK));
        double[] a = stick(b, v(0, 0, 0), v(s * .75, 1, .5), 10, 4, bough), c = stick(b, a, v(s * .9, 1, .15), 10, 3, bough), d = stick(b, c, v(s * .35, 1, -.15), 10, 3, bough), e = stick(b, d, v(s * -.1, 1, -.35), 8, 2, bough);
        // Forward from the first bend, over the brow.
        double[] f = stick(b, a, v(s * .35, .55, -1), 9, 2, bough);
        stick(b, f, v(s * .1, 1, -.7), 6, 1, bough);
        stick(b, f, v(s * .7, .5, -.6), 5, 1, bough);
        double[] g = stick(b, c, v(s * 1, .5, .5), 9, 2, bough);
        stick(b, g, v(s * .7, 1, .2), 7, 1, bough);
        stick(b, g, v(s * 1, .3, 1), 6, 1, bough);
        double[] h = stick(b, c, v(s * .2, .8, .9), 8, 2, bough);
        stick(b, h, v(s * .1, 1, .3), 6, 1, bough);
        stick(b, h, v(s * -.4, .7, 1), 5, 1, bough);
        double[] j = stick(b, d, v(s * .95, .9, -.1), 8, 2, bough);
        stick(b, j, v(s * .4, 1, -.5), 6, 1, bough);
        stick(b, j, v(s * 1, .5, .4), 5, 1, bough);
        stick(b, e, v(s * .5, 1, .1), 5, 1, bough);
        stick(b, e, v(s * -.6, 1, -.3), 6, 1, bough);
        stick(b, d, v(s * -.7, .8, .2), 6, 1, bough);
        // A little lichen and a few haws still hanging.
        b.box(g[0] - 1.5, g[1] - 4, g[2] - .5, 3, 4, 1, (q, x, y, z, u, v, w, hh) -> v == 3 && u != 1 ? 0 : of(MOSS, 4 - v));
        b.box(j[0] - 1, j[1] - 3, j[2] - .5, 2, 3, 1, (q, x, y, z, u, v, w, hh) -> v == 2 && u == 0 ? 0 : of(MOSS, 4 - v));
        b.box(f[0] - .5, f[1] - 2, f[2] - .5, 1, 2, 1, plain(HAW)).box(h[0] - .5, h[1] - 2, h[2] - .5, 1, 2, 1, plain(HAW));
    }

    private void wing(int i) {
        int s = i == 0 ? -1 : 1;
        Wing w = wings[i] = new Wing(s, chest, hips, 9, 9, -10, 20, 24, new double[]{30, 28, 25, 22}, new double[]{30, 26, 20, 14}, new double[]{-28, 24, 0, -26, -52, -82}, new double[]{-58, 118, -80, -84, -90, -98});
        w.foldLift = 62;
        w.foldSweep = -7;
        w.seam(10.5, 4, 0, 9.5, 5, 4);
        // A torn leaf: a rib down the middle of each bay, side veins off it, brown and ragged at the edge.
        final int[] leaf = ramp(0x2E2A12, 0x4A4A18, 0x6B6A22, 0x8F8A2E, 0xB6A23C, 0xC77E2E, 0x8E4A22);
        w.skin(model, (bay, across, along, u, v) -> {
            double edge = 1 - .17 * Math.sin(across * Math.PI) - (pick((int) (across * 7), bay, 2) % 4) * .035;
            if (along > edge) return 0;
            int hole = pick((int) (across * 5), (int) (along * 9), bay + 12) % 23;
            if (hole == 0 && along > .35 && across > .15 && across < .85) return 0;
            double mid = Math.abs(across - .5), rib = Math.abs(((along * 9 - mid * 4) % 1 + 1) % 1);
            if (mid < .05 + (1 - along) * .06) return leaf[4];
            if (along > edge - .06) return leaf[6];
            if (rib < .14) return leaf[3];
            return along > edge - .15 ? leaf[5] : leaf[along < .3 ? 1 : 2 - (pick(u / 4, v / 5, bay) % 5 == 0 ? 1 : 0)];
        });
        Paint limb = bark(2, 0), bone = wood(BARK);
        w.arm.box(s < 0 ? -21 : -2, -3.5, -3.5, 23, 7, 7, limb);
        w.fore.box(s < 0 ? -25 : -1, -2.5, -2.5, 26, 5, 5, limb);
        w.fore.box(s < 0 ? -26 : 21, -3, -3, 5, 6, 6, PLATE);
        stick(w.fore, v(s * 23, 1, -2), v(s * .3, .5, -1), 8, 2, THORNS);
        int[] near = {30, 28, 25, 22}, far = {30, 26, 20, 14};
        for (int f = 0; f < 4; f++) {
            w.near[f].box(s < 0 ? -near[f] : 0, -1.5, -1.5, near[f], 3, 3, bone);
            w.far[f].box(s < 0 ? -far[f] : 0, -1, -1, far[f], 2, 2, bone);
        }
        bunch(w.arm, s * 8, 3, 0, 6);
        bunch(w.fore, s * 9, 2, 0, 5);
    }

    private static final Part[] PARTS = {
            new Part("antlerL", "antlerL", -26, 0, -12, 4, 40, 18, 1.4, .12, null), new Part("antlerR", "antlerR", -4, 0, -12, 26, 40, 18, 1.4, .12, null),
            new Part("head", "head", -8, -7, -28, 8, 7, 2, 1.5, 0, null), new Part("neck", "neck3", -7, -8, -12, 7, 8, 6, 1.1, 0, null), new Part("neck", "neck6", -6, -7, -12, 6, 7, 6, 1.1, 0, null),
            new Part("body", "body", -13, -15, -21, 13, 14, 2, 1, 0, null), new Part("waist", "waist", -9, -9, -13, 9, 10, 2, 1, 0, null), new Part("hips", "hips", -11, -9, -9, 11, 12, 10, 1, 0, null),
            new Part("leg", "thighFL", -5, -16, -6, 5, 5, 6, .8, 0, null), new Part("leg", "thighFR", -5, -16, -6, 5, 5, 6, .8, 0, null), new Part("leg", "shinFL", -4, -20, -4, 4, 3, 5, .8, 0, null), new Part("leg", "shinFR", -4, -20, -4, 4, 3, 5, .8, 0, null),
            new Part("leg", "thighBL", -5, -16, -6, 5, 5, 7, .8, 0, null), new Part("leg", "thighBR", -5, -16, -6, 5, 5, 7, .8, 0, null), new Part("leg", "shinBL", -4, -20, -4, 4, 3, 4, .8, 0, null), new Part("leg", "shinBR", -4, -20, -4, 4, 3, 4, .8, 0, null),
            new Part("tail", "tail2", -7, -7, -1, 7, 8, 15, .8, 0, null), new Part("tail", "tail5", -5, -5, -1, 5, 6, 14, .7, 0, null), new Part("tail", "tail8", -3, -3, -1, 3, 4, 20, .7, 0, null)};

    @Override
    public Part[] parts() {
        return PARTS;
    }
}
