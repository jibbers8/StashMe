package com.hoard.game.client.arms;

import com.hoard.engine.arms.Arsenal;
import com.hoard.engine.gl.Stage;
import com.hoard.rpg.Family;
import com.hoard.rpg.Move;
import com.hoard.rpg.Weapon;

/**
 * What a blow leaves in the air: a sickle painted in square pixels on the view itself, bright along the outside and broken up towards the
 * inside. The true path of a blade looks like a straight bar from where we stand, so this one is bent on purpose, and only its ends are the blade's.
 */
public final class Slash {
    /** The size of a pixel and how far in front of the eyes they are, in blocks. */
    private static final float CELL = .0175f, AWAY = .78f;
    /** Half as many of them across as there can be. */
    private static final int ACROSS = 96, UP = 56, MANY = 64;

    /** How well it rings, from 0 to 3. */
    public int ring;

    private final byte[] cells = new byte[(ACROSS * 2 + 1) * (UP * 2 + 1)];
    private final Hand hand = new Hand();
    private final float[] was = new float[2], along = new float[MANY + 1], xs = new float[MANY + 1], ys = new float[MANY + 1];

    /** From where to where the blade is, in blocks from the hand. */
    public static float mark(Weapon w, String name, float or) {
        float[] m = Arsenal.of(w.id).marks.get(name);
        return m == null ? or : m[2] / 16;
    }

    private static float tip(Weapon w, float flame) {
        return (w.is("briar") ? 4.6f : w.is("candlewright") ? .45f + 1.1f * flame : mark(w, "tip", 1.6f)) * Rig.SIZE;
    }

    /** First the edge, then what is behind it. */
    public static int[] air(Weapon w) {
        switch (w.id) {
            case "floe": return new int[]{0xF4FEFF, 0x9FE6FF, 0x4AA0E0};
            case "candlewright": return new int[]{0xFFF8D0, 0xFFB040, 0xEE5A1C};
            case "flintsteel": return new int[]{0xFFF4D8, 0xFFC868, 0xC07038};
            case "briar": return new int[]{0xF4FFD8, 0xA4D860, 0x4C8A38};
            case "wasps": return new int[]{0xFFFFF0, 0xFFE68A, 0xB09040};
            case "miller": return new int[]{0xFFFAEA, 0xDCC080, 0x8E6E3C};
            case "longdrop": return new int[]{0xFFF4DC, 0xCCA868, 0x74562E};
            case "patience": return new int[]{0xFFFFFF, 0xB4AE9C, 0x625E54};
            case "woodsplitter": return new int[]{0xFFF6E8, 0xD4B080, 0x80603C};
            case "cutpurses": return new int[]{0xFFFFFF, 0xF0C860, 0xA87828};
            case "heron": return new int[]{0xFFFFFF, 0xD8F4FF, 0x90C4E0};
            default: return new int[]{0xFFFFFF, 0xB8CCE4, 0x6880A4};
        }
    }

    /** Where the end of it is on the picture, as x and y at a distance of one block. */
    private void on(Track t, Weapon w, float at, float length, float[] to) {
        t.at(w.is("briar") ? at - .06f : at, hand);
        float[] d = hand.along();
        float x = hand.x + d[0] * length, y = hand.y + d[1] * length, z = -(hand.z + d[2] * length);
        // What is beside us or behind is off the picture on the side it is on.
        if (z < .45f) {
            float far = Math.max(.01f, (float) Math.sqrt(x * x + y * y));
            float k = Math.max(1, 1.5f / (far / .45f));
            x *= k;
            y *= k;
            z = .45f;
        }
        to[0] = Math.max(-1.45f, Math.min(1.45f, x / z));
        to[1] = Math.max(-.95f, Math.min(.95f, y / z));
    }

    /**
     * hand: 0 the right one. t: seconds into the move. wide: what the view is wider than what the hands were made for. flame: Candlewright's.
     */
    public void draw(Stage s, Weapon w, Move m, Swings.Swing g, int which, float t, float wide, float flame) {
        if (g == null || g.lead != 0 && (g.lead < 0) != (which == 1) || which == 1 && g.left == null) return;
        boolean great = w.family == Family.GREAT, small = w.family == Family.KNIVES, whip = w.is("briar"), burns = w.is("candlewright"), last = m.falls || m.heavy;
        float strike = m.falls ? 9 : m.strike, lag = great ? .11f : small ? .055f : .075f, over = m.spent + (m.falls ? .06f : 0);
        if (t < strike * .9f || t > over + lag + .03f) return;
        Track way = which == 0 ? g.right : g.left;
        float length = tip(w, flame);
        float[] a = new float[2], b = new float[2], c = new float[2], q = new float[2];
        float first = m.falls ? 8.98f : strike * .9f, end = m.falls ? over : m.spent;
        on(way, w, first, length, a);
        on(way, w, end, length, b);
        on(way, w, first + (end - first) * .45f, length, c);
        float dx = b[0] - a[0], dy = b[1] - a[1], chord = (float) Math.sqrt(dx * dx + dy * dy);
        if (chord < .12f) return;
        float nx = -dy / chord, ny = dx / chord;
        // Away from the hand is the outside.
        way.at(first + (end - first) * .5f, hand);
        float hx = hand.x / Math.max(.3f, -hand.z), hy = hand.y / Math.max(.3f, -hand.z);
        float mx = (a[0] + b[0]) / 2, my = (a[1] + b[1]) / 2;
        if ((mx - hx) * nx + (my - hy) * ny < 0) {
            nx = -nx;
            ny = -ny;
        }
        float out = (c[0] - mx) * nx + (c[1] - my) * ny, least = chord * .11f;
        out = Math.max(least, Math.min(chord * .30f, out));
        // A bow through both ends, as high as that in the middle.
        float px = mx + nx * out * 2, py = my + ny * out * 2;
        for (int i = 0; i <= MANY; i++) {
            float u = i / (float) MANY, v = 1 - u;
            xs[i] = v * v * a[0] + 2 * u * v * px + u * u * b[0];
            ys[i] = v * v * a[1] + 2 * u * v * py + u * u * b[1];
        }
        float lead = part(way, w, Math.min(t, end), length, a, dx, dy, chord), tail = t - lag <= first ? 0 : part(way, w, Math.min(t - lag, end), length, a, dx, dy, chord);
        // Once the blade has stopped the rest runs after it.
        if (t > end) tail = Math.max(tail, Math.min(1, (t - end) / lag));
        if (lead - tail < .04f) return;
        float most = (great ? .46f : whip ? .09f : small ? .17f : burns ? .17f + .05f * flame : .30f) * (last ? 1.3f : 1) * (1 + .12f * ring) * Math.min(1, chord / .8f);
        java.util.Arrays.fill(cells, (byte) 0);
        int n = (int) Math.max(24, chord * 2.4f / CELL * AWAY);
        for (int i = 0; i <= n; i++) {
            float v = i / (float) n, u = tail + (lead - tail) * v, at = u * MANY;
            int j = Math.min(MANY - 1, (int) at);
            float k = at - j, x = xs[j] + (xs[j + 1] - xs[j]) * k, y = ys[j] + (ys[j + 1] - ys[j]) * k, ex = xs[j + 1] - xs[j], ey = ys[j + 1] - ys[j], el = Math.max(1e-5f, (float) Math.sqrt(ex * ex + ey * ey));
            // Inwards, whichever way round it goes.
            float ix = -ey / el, iy = ex / el;
            if (ix * nx + iy * ny > 0) {
                ix = -ix;
                iy = -iy;
            }
            float broad = most * (float) Math.pow(v, .85) * (v > .82f ? 1 - (v - .82f) / .18f * .75f : 1), jag = burns || w.is("floe") ? noise((int) (u * 40)) * .045f * v : 0;
            for (float r = -jag; r <= broad; r += CELL / AWAY * .45f) {
                int cx = Math.round((x + ix * r) * AWAY / CELL), cy = Math.round((y + iy * r) * AWAY / CELL);
                if (Math.abs(cx) > ACROSS || Math.abs(cy) > UP) continue;
                float deep = r / Math.max(.02f, broad), old = (1 - v) * .55f;
                int band = deep + old < .14f ? 4 : deep + old < .42f ? 3 : deep + old < .72f ? 2 : 1;
                if (band == 1 && (cx + cy & 1) != 0) continue;
                int o = (cy + UP) * (ACROSS * 2 + 1) + cx + ACROSS;
                if (cells[o] < band) cells[o] = (byte) band;
            }
        }
        int[] air = air(w);
        if (ring > 1) air = new int[]{0xFFFFFF, ring > 2 ? 0xFFE9B0 : air[1], air[1]};
        paint(s, air, wide, (burns ? 1.5f : w.is("floe") ? 1.1f : great ? .72f : .8f) * (1 + .4f * ring), last || ring > 0 ? 1 : .88f);
    }

    /** How far along it is, by how much of the straight way there it has done. */
    private float part(Track way, Weapon w, float t, float length, float[] a, float dx, float dy, float chord) {
        on(way, w, t, length, was);
        return Math.max(0, Math.min(1, ((was[0] - a[0]) * dx + (was[1] - a[1]) * dy) / (chord * chord)));
    }

    private static float noise(int i) {
        double x = Math.sin(i * 127.1) * 43758.5453;
        return (float) (x - Math.floor(x));
    }

    private static final float[] MUCH = {0, .40f, .55f, .74f, .95f};

    private void paint(Stage s, int[] air, float wide, float glow, float strong) {
        double[] one = new double[3], two = new double[3], up = new double[3];
        turn(s, 0, 1, 0, up);
        float[] high = {(float) (up[0] - s.x), (float) (up[1] - s.y), (float) (up[2] - s.z)};
        float size = CELL * wide;
        for (int y = 0; y <= UP * 2; y++) {
            int row = y * (ACROSS * 2 + 1);
            for (int x = 0; x <= ACROSS * 2; ) {
                int c = cells[row + x], x0 = x;
                while (x <= ACROSS * 2 && cells[row + x] == c) x++;
                if (c == 0) continue;
                turn(s, (x0 - ACROSS - .5f) * size, (y - UP) * size, -AWAY, one);
                turn(s, (x - ACROSS - .5f) * size, (y - UP) * size, -AWAY, two);
                int colour = air[c == 4 ? 0 : c == 3 ? 1 : 2];
                float a = MUCH[c] * strong;
                Stage.Ribbon r = new Stage.Ribbon(new double[]{one[0], one[1], one[2], two[0], two[1], two[2]}, new float[]{size, size}, new float[]{a, a},
                        (colour >> 16 & 255) / 255f, (colour >> 8 & 255) / 255f, (colour & 255) / 255f, c == 4 ? glow * 1.25f : glow * .9f);
                r.across = new float[]{high[0], high[1], high[2], high[0], high[1], high[2]};
                s.ribbons.add(r);
            }
        }
    }

    /** From the eyes' own directions, right, up and behind, into the world. */
    public static double[] turn(Stage s, double x, double y, double z, double[] to) {
        double yaw = Math.toRadians(s.yaw), pitch = Math.toRadians(s.pitch), cy = Math.cos(yaw), sy = Math.sin(yaw), cp = Math.cos(pitch), sp = Math.sin(pitch);
        // Ahead, right and up.
        double fx = -sy * cp, fy = -sp, fz = cy * cp, rx = -cy, rz = -sy, ux = -sy * sp, uy = cp, uz = cy * sp;
        to[0] = s.x + rx * x + ux * y - fx * z;
        to[1] = s.y + uy * y - fy * z;
        to[2] = s.z + rz * x + uz * y - fz * z;
        return to;
    }
}
