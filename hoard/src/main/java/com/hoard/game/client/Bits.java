package com.hoard.game.client;

import com.hoard.engine.M4;
import com.hoard.engine.gl.Stage;
import com.hoard.engine.model.Model;
import com.hoard.game.foe.Ways;

import net.minecraft.client.Minecraft;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.List;

/**
 * A body that has come apart. Every limb, hat and weapon of it is a hard box with a weight, thrown the way the blow went; it tumbles,
 * knocks against the ground and the walls, comes to rest on one of its sides, lies there a while and is gone.
 */
final class Bits {
    private static final List<Bits> ALL = new ArrayList<Bits>();
    private static final int MOST = 16;

    private static final class Piece {
        int[] bones;
        /** Each of those bones as it was at the moment of death, about the middle of the piece, in pixels. */
        float[][] was;
        /** The eight corners of its box about its middle, and where each was a moment ago, in blocks. */
        final double[] corner = new double[24], before = new double[24];
        double x, y, z, vx, vy, vz, wx, wy, wz, inertia, small;
        /** How it is turned: three rows. */
        final double[] q = {1, 0, 0, 0, 1, 0, 0, 0, 1};
        double still, knocked;
        boolean asleep;
    }

    private final List<Piece> pieces = new ArrayList<Piece>();
    private final Stage.Actor actor;
    private final double x, y, z;
    private final float grain, scale;
    private final String made;
    private float age, left;
    /** White for a moment: it was the blow itself that broke it. */
    private boolean fresh = true;

    /**
     * @param a    the body as it was last drawn. Its pose is ours from now on
     * @param way  which way it was struck and how hard, in blocks a second
     * @param hit  where the blow landed, or null
     * @param lies seconds until it fades
     */
    static void burst(Stage.Actor a, double[] way, double[] hit, String made, float lies) {
        int n = 0;
        for (Bits b : ALL) if (b.left > .3f) n++;
        for (int i = 0; i < ALL.size() && n >= MOST; i++) if (ALL.get(i).left > .3f) {
            ALL.get(i).left = .3f;
            n--;
        }
        ALL.add(new Bits(a, way, hit, made, lies));
    }

    /** Only this bone of it, and whatever hangs from that. The rest of it goes on as before. */
    static void off(Stage.Actor a, String bone, double[] way, String made, float lies) {
        com.hoard.engine.model.Pose p = new com.hoard.engine.model.Pose(a.pose.model);
        Model.Bone root = a.pose.model.get(bone);
        for (int i = 0; i < p.at.length; i++) {
            Model.Bone b = a.pose.model.bones.get(i);
            while (b != null && b != root) b = b.parent;
            if (b == null) java.util.Arrays.fill(p.at[i], 0);
            else System.arraycopy(a.pose.at[i], 0, p.at[i], 0, 16);
        }
        Stage.Actor o = new Stage.Actor(p).at(a.x, a.y, a.z, a.yaw);
        o.scale = a.scale;
        o.pitch = a.pitch;
        o.roll = a.roll;
        burst(o, way, null, made, lies);
    }

    /** The one that came apart last keeps this colour over its own. */
    static void last(float red, float green, float blue, float much) {
        Bits b = ALL.get(ALL.size() - 1);
        b.actor.flashRed = red;
        b.actor.flashGreen = green;
        b.actor.flashBlue = blue;
        b.stained = much;
    }

    /** Nobody struck the one that came apart last just then. */
    static void quiet() {
        ALL.get(ALL.size() - 1).fresh = false;
    }

    private float stained;

    static void clear() {
        ALL.clear();
    }

    private Bits(Stage.Actor a, double[] way, double[] hit, String made, float lies) {
        Model m = a.pose.model;
        grain = m.grain;
        scale = a.scale;
        this.made = made;
        left = lies;
        x = a.x;
        y = a.y;
        z = a.z;
        // From here on its own turning is in the bones, so that the pieces can be reckoned in the world's directions.
        float[] whole = M4.identity();
        M4.turn(whole, 1, (float) Math.toRadians(180 - a.yaw));
        M4.turn(whole, 0, (float) Math.toRadians(-a.pitch));
        M4.turn(whole, 2, (float) Math.toRadians(a.roll));
        float[][] at = new float[m.bones.size()][16];
        for (int i = 0; i < at.length; i++) M4.times(whole, a.pose.at[i], at[i]);
        int[] of = m.pieces();
        double k = scale / grain, tall = .4;
        for (int i = 0; i < at.length; i++) if (m.bounds(i) != null) tall = Math.max(tall, at[i][13] * k);
        for (int i = 0; i < at.length; i++) {
            if (of[i] != i) continue;
            List<Integer> l = new ArrayList<Integer>();
            int main = -1;
            double most = 0;
            for (int j = 0; j < at.length; j++) {
                if (of[j] != i) continue;
                l.add(j);
                float[] b = m.bounds(j);
                if (b == null) continue;
                double v = (b[3] - b[0]) * (b[4] - b[1]) * (b[5] - b[2]) * Math.abs(det(at[j]));
                if (v > most) {
                    most = v;
                    main = j;
                }
            }
            if (main < 0 || most < .5) {
                for (int j : l) java.util.Arrays.fill(at[j], 0);
                continue;
            }
            Piece p = new Piece();
            float[] b = m.bounds(main), c = M4.point(at[main], (b[0] + b[3]) / 2, (b[1] + b[4]) / 2, (b[2] + b[5]) / 2, new float[3]), t = new float[3];
            for (int j = 0; j < 8; j++) {
                M4.point(at[main], b[(j & 1) == 0 ? 0 : 3], b[(j & 2) == 0 ? 1 : 4], b[(j & 4) == 0 ? 2 : 5], t);
                for (int n = 0; n < 3; n++) p.corner[j * 3 + n] = (t[n] - c[n]) * k;
            }
            p.bones = new int[l.size()];
            p.was = new float[l.size()][];
            for (int j = 0; j < p.bones.length; j++) {
                p.bones[j] = l.get(j);
                p.was[j] = at[p.bones[j]].clone();
                for (int n = 0; n < 3; n++) p.was[j][12 + n] -= c[n];
            }
            p.x = x + c[0] * k;
            p.y = y + c[1] * k;
            p.z = z + c[2] * k;
            double r = Math.sqrt(sq(p.corner[0], p.corner[1], p.corner[2]));
            p.inertia = Math.max(.004, r * r * .55);
            p.small = Math.max(.35, Math.min(1.6, .32 / Math.max(.05, r)));
            // What was near the blow, and what is light, goes furthest; what stood below it hardly leaves the ground.
            double near = hit == null ? .8 : Math.max(.45, 1.35 - .55 * Math.sqrt(sq(p.x - hit[0], p.y - hit[1], p.z - hit[2]))), high = Math.max(.35, Math.min(1.1, .35 + .8 * c[1] * k / tall));
            double f = near * high * (.75 + Dust.R.nextDouble() * .5) * (.7 + .3 * p.small);
            p.vx = way[0] * f + (p.x - x) * 2.2 + Dust.off(.8);
            p.vy = way[1] * (.5 + .8 * high) * (.7 + Dust.R.nextDouble() * .6) + Dust.off(.5);
            p.vz = way[2] * f + (p.z - z) * 2.2 + Dust.off(.8);
            // Tumbling over forwards, the way it was thrown, and a little of any other.
            double turn = 1.1 * p.small;
            p.wx = way[2] * turn * (.5 + Dust.R.nextDouble()) + Dust.off(4);
            p.wy = Dust.off(5);
            p.wz = -way[0] * turn * (.5 + Dust.R.nextDouble()) + Dust.off(4);
            for (int j = 0; j < 8; j++) for (int n = 0; n < 3; n++) p.before[j * 3 + n] = (n == 0 ? p.x : n == 1 ? p.y : p.z) + p.corner[j * 3 + n];
            pieces.add(p);
        }
        for (int i = 0; i < at.length; i++) System.arraycopy(at[i], 0, a.pose.at[i], 0, 16);
        actor = new Stage.Actor(a.pose).at(x, y, z, 180);
        actor.scale = scale;
    }

    private static double sq(double a, double b, double c) {
        return a * a + b * b + c * c;
    }

    private static double det(float[] m) {
        return m[0] * (m[5] * m[10] - m[9] * m[6]) - m[4] * (m[1] * m[10] - m[9] * m[2]) + m[8] * (m[1] * m[6] - m[5] * m[2]);
    }

    static void set(Stage s, float dt) {
        World w = Minecraft.getMinecraft().theWorld;
        for (int i = ALL.size() - 1; i >= 0; i--) {
            Bits b = ALL.get(i);
            b.age += dt;
            b.left -= dt;
            if (b.left < -.9f) {
                ALL.remove(i);
                continue;
            }
            int steps = Math.max(1, Math.min(6, (int) Math.ceil(dt / .012f)));
            for (Piece p : b.pieces) for (int k = 0; k < steps && !p.asleep; k++) b.step(w, p, dt / steps);
            b.show();
            b.actor.gone = b.left > 0 ? 0 : Math.min(1, -b.left / .9f);
            // Burnt or frozen ones keep the colour of it. The others still glow a little from the blow, and one can see what they were.
            if (b.stained > 0) b.actor.flash = b.stained;
            else {
                b.actor.flashRed = .72f;
                b.actor.flashGreen = .64f;
                b.actor.flashBlue = .52f;
                b.actor.flash = b.fresh ? Math.max(0, .26f - b.age * 5) : 0;
            }
            s.actors.add(b.actor);
        }
    }

    private void step(World w, Piece p, double dt) {
        p.vy -= 23 * dt;
        p.x += p.vx * dt;
        p.y += p.vy * dt;
        p.z += p.vz * dt;
        spin(p.q, p.wx * dt, p.wy * dt, p.wz * dt);
        double ux = 0, uy = 0, uz = 0, hard = 0;
        int touching = 0;
        for (int i = 0; i < 8; i++) {
            double a = p.corner[i * 3], b = p.corner[i * 3 + 1], c = p.corner[i * 3 + 2];
            double rx = p.q[0] * a + p.q[1] * b + p.q[2] * c, ry = p.q[3] * a + p.q[4] * b + p.q[5] * c, rz = p.q[6] * a + p.q[7] * b + p.q[8] * c;
            double cx = p.x + rx, cy = p.y + ry, cz = p.z + rz, ox = p.before[i * 3], oy = p.before[i * 3 + 1], oz = p.before[i * 3 + 2];
            p.before[i * 3] = cx;
            p.before[i * 3 + 1] = cy;
            p.before[i * 3 + 2] = cz;
            if (!Ways.solid(w, cx, cy, cz)) continue;
            touching++;
            // Which side it came in by, and how far in it is.
            double nx = 0, ny = 0, nz = 0, deep;
            if (!Ways.solid(w, cx, cy + .16, cz) || oy > cy && !Ways.solid(w, cx, oy, cz)) {
                ny = 1;
                deep = out(w, cx, cy, cz);
            } else if (!Ways.solid(w, ox, cy, cz)) {
                nx = ox > cx ? 1 : -1;
                deep = Math.min(.1, Math.abs(ox - cx));
            } else if (!Ways.solid(w, cx, cy, oz)) {
                nz = oz > cz ? 1 : -1;
                deep = Math.min(.1, Math.abs(oz - cz));
            } else if (oy < cy && !Ways.solid(w, cx, oy, cz)) {
                ny = -1;
                deep = .02;
            } else {
                ny = 1;
                deep = .04;
            }
            if (Math.abs(nx * deep) > Math.abs(ux)) ux = nx * deep;
            if (Math.abs(ny * deep) > Math.abs(uy)) uy = ny * deep;
            if (Math.abs(nz * deep) > Math.abs(uz)) uz = nz * deep;
            double vx = p.vx + p.wy * rz - p.wz * ry, vy = p.vy + p.wz * rx - p.wx * rz, vz = p.vz + p.wx * ry - p.wy * rx, vn = vx * nx + vy * ny + vz * nz;
            if (vn >= 0) continue;
            hard = Math.max(hard, -vn);
            kick(p, rx, ry, rz, nx, ny, nz, -(vn < -2 ? 1.34 : 1) * vn);
            // And it drags along whatever it is touching.
            double tx = vx - nx * vn, ty = vy - ny * vn, tz = vz - nz * vn, tl = Math.sqrt(sq(tx, ty, tz));
            if (tl > 1e-4) kick(p, rx, ry, rz, -tx / tl, -ty / tl, -tz / tl, .8 * Math.min(tl, -vn * .55 + .05));
        }
        p.x += ux * .7;
        p.y += uy * .7;
        p.z += uz * .7;
        if (hard > 3.2 && p.knocked <= 0) {
            p.knocked = .16;
            if (hard > 4.5) Dust.mote("smoke", p.x, p.y, p.z, Dust.off(.6), .5, Dust.off(.6), .3, .5, Dust.ground(p.x, p.y - .2, p.z), .35, 0, 0, .8, .5);
            if (Dust.R.nextInt(3) == 0)
                Noises.at(made.equals("armour") ? "hit.armour" : made.equals("bone") ? "hit.bone" : made.equals("stone") ? "hit.stone" : "hit.wood", p.x, p.y, p.z, (float) Math.min(.5, hard * .05), 1.1f + Dust.R.nextFloat() * .5f);
        }
        p.knocked -= dt;
        if (touching > 0) {
            double k = Math.pow(.02, dt), v = Math.pow(.25, dt);
            p.wx *= k;
            p.wy *= k;
            p.wz *= k;
            p.vx *= v;
            p.vz *= v;
        }
        if (touching >= 2 && sq(p.vx, p.vy, p.vz) < .1 && sq(p.wx, p.wy, p.wz) < .7) {
            p.still += dt;
            if (p.still > .3) p.asleep = true;
        } else p.still = 0;
        if (p.y < 0) p.asleep = true;
    }

    /** How far up it is to the open. */
    private static double out(World w, double x, double y, double z) {
        for (int i = 1; i < 10; i++) if (!Ways.solid(w, x, y + i * .04, z)) return i * .04 - .02;
        return .4;
    }

    /** A knock at r from its middle along n that changes the speed there by so much. */
    private static void kick(Piece p, double rx, double ry, double rz, double nx, double ny, double nz, double by) {
        double cx = ry * nz - rz * ny, cy = rz * nx - rx * nz, cz = rx * ny - ry * nx, j = by / (1 + sq(cx, cy, cz) / p.inertia);
        p.vx += nx * j;
        p.vy += ny * j;
        p.vz += nz * j;
        p.wx += cx * j / p.inertia;
        p.wy += cy * j / p.inertia;
        p.wz += cz * j / p.inertia;
    }

    private static void spin(double[] q, double x, double y, double z) {
        double a = Math.sqrt(sq(x, y, z));
        if (a < 1e-7) return;
        x /= a;
        y /= a;
        z /= a;
        double c = Math.cos(a), s = Math.sin(a), t = 1 - c;
        double[] m = {t * x * x + c, t * x * y - s * z, t * x * z + s * y, t * x * y + s * z, t * y * y + c, t * y * z - s * x, t * x * z - s * y, t * y * z + s * x, t * z * z + c}, o = q.clone();
        for (int r = 0; r < 3; r++) for (int k = 0; k < 3; k++) q[r * 3 + k] = m[r * 3] * o[k] + m[r * 3 + 1] * o[3 + k] + m[r * 3 + 2] * o[6 + k];
    }

    private void show() {
        float k = grain / scale;
        for (Piece p : pieces)
            for (int i = 0; i < p.bones.length; i++) {
                float[] m = actor.pose.at[p.bones[i]], w = p.was[i];
                for (int c = 0; c < 4; c++) for (int r = 0; r < 3; r++) m[c * 4 + r] = (float) (p.q[r * 3] * w[c * 4] + p.q[r * 3 + 1] * w[c * 4 + 1] + p.q[r * 3 + 2] * w[c * 4 + 2]);
                m[12] += (p.x - x) * k;
                m[13] += (p.y - y) * k;
                m[14] += (p.z - z) * k;
                m[15] = 1;
            }
    }
}
