package com.hoard.game.client.roam;

import com.hoard.game.foe.Ways;

import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

/**
 * How anything that lives only on our side gets over the ground. Where its feet have got to and where it is drawn are two things: the feet
 * go up a step at once, and the body goes up it in a slope, or it would be thrown up a block between two pictures. It turns as fast as
 * something with weight can, sees a tree before it is against it, and tells its legs only how far it has really come.
 */
public final class Legs {
    /** Sides it looks to, in degrees from where it would like to go. */
    private static final int[] SIDES = {0, 18, -18, 38, -38, 62, -62, 90, -90, 125, -125, 165, -165};
    private static final double SEES = 6, STEP = .45;
    public double x, y, z;
    public float yaw;
    /** Blocks a second it is trying for, and that it has really made. */
    public float speed, made;
    /** How many cells high it is, how many it can go up at once and drop down, and whether it wades. */
    public int high = 1, up = 1, down = 3;
    public boolean wet;
    /** How fast it can turn, in degrees a second. */
    public float nimble = 200;
    /** Seconds it has wanted to go on and could not. */
    public float stuck;
    /** Degrees it leans with the slope it is on: nose up is less than 0. */
    public float pitch;
    private float steep;
    private boolean settled;
    private float turning, look, away, falls;
    private double lean;
    private int feet;
    private double wasX = Double.NaN, wasY, wasZ;

    /** Somebody else may have put it down somewhere since. */
    private void found(World w) {
        if (x == wasX && y == wasY && z == wasZ) return;
        feet = (int) Math.round(Ways.floor(w, x, y + .3, z, 3) * 8);
        stuck = 0;
        look = 0;
        settled = false;
    }

    /**
     * A moment of going.
     *
     * @param to   which way it would like to go or stand, in degrees
     * @param want how fast
     * @param free it only wants to be off that way, and may go round whatever is there as it likes
     */
    public void go(World w, float to, float want, boolean free, float dt) {
        if (dt <= 0) return;
        found(w);
        if (settled && want == 0 && Math.abs(MathHelper.wrapAngleTo180_float(to - yaw)) < .5f) return;
        if (want > 0) {
            if ((look -= dt) < 0) {
                look = .12f;
                lean = away > 0 ? lean : side(w, to, free);
            }
            if (away > 0) {
                // It is done with that corner: out of it, whatever it had in mind.
                away -= dt;
                to = (float) lean;
            } else to += (float) lean;
        } else {
            lean = 0;
            away = 0;
        }
        float off = MathHelper.wrapAngleTo180_float(to - yaw), most = nimble * (speed > 3 ? 1.3f : 1);
        turning += (MathHelper.clamp_float(off * 7, -most, most) - turning) * Math.min(1, dt * 12);
        yaw += turning * dt;
        off = Math.abs(off);
        want *= off > 100 ? .15f : off > 50 ? .5f : 1;
        speed += (want - speed) * Math.min(1, dt * (want > speed ? 5 : 7));
        if (speed < .02f && want == 0) speed = 0;
        double r = Math.toRadians(yaw), nx = x - Math.sin(r) * speed * dt, nz = z + Math.cos(r) * speed * dt, ox = x, oz = z;
        if (speed > 0) {
            int s = foot(w, nx, nz, feet);
            if (s == Ways.NO && (s = foot(w, nx, z, feet)) != Ways.NO) nz = z;
            else if (s == Ways.NO && (s = foot(w, x, nz, feet)) != Ways.NO) nx = x;
            if (s != Ways.NO) {
                x = nx;
                z = nz;
                feet = s;
            }
        }
        float came = (float) (Math.sqrt((x - ox) * (x - ox) + (z - oz) * (z - oz)) / dt);
        made += (came - made) * Math.min(1, dt * 16);
        if (made < .02f && came == 0) made = 0;
        if (came < speed * .6f) speed += (Math.max(came, Math.min(want, .8f)) - speed) * Math.min(1, dt * 10);
        stuck = want > .1f && came < want * .3f && off < 60 ? stuck + dt : Math.max(0, stuck - dt * 2);
        if (stuck > .35f && free && away <= 0) {
            lean = open(w);
            away = .9f;
            stuck = 0;
        }
        // Never deeper in a ledge than a shin, however far down it goes on the other side.
        double t = MathHelper.clamp_double(slope(w), feet / 8.0 - .55, feet / 8.0 + .55), most2 = Math.max(4.5, speed * 1.5), d = (t - y) * Math.min(1, dt * 18);
        // Off a ledge it falls, faster and faster; it does not float down.
        falls = t < y - .9 ? Math.min(22, falls + 28 * dt) : Math.max((float) most2, falls - 60 * dt);
        y += Math.abs(t - y) > 12 ? t - y : MathHelper.clamp_double(d, -falls * dt, most2 * dt);
        pitch += (steep - pitch) * Math.min(1, dt * 9);
        settled = speed == 0 && made == 0 && Math.abs(t - y) < .004 && Math.abs(turning) < 1 && Math.abs(steep - pitch) < .3f;
        wasX = x;
        wasY = y;
        wasZ = z;
    }

    private int foot(World w, double px, double pz, int from) {
        int cx = MathHelper.floor_double(px), cz = MathHelper.floor_double(pz), s = Ways.stand(w, cx, cz, from, up, down, 0, high);
        return s != Ways.NO && !wet && Ways.water(cx, s >> 3, cz) ? Ways.NO : s;
    }

    /** The ground under the length of it and a little ahead, levelled out: longer the faster it goes. */
    private double slope(World w) {
        double r = Math.toRadians(yaw), sx = -Math.sin(r), sz = Math.cos(r), half = Math.min(1.1, .5 + made * .08), mid = made / 18;
        double sum = feet, front = 0;
        for (int way = -1; way <= 1; way += 2) {
            int at = feet, lx = MathHelper.floor_double(x), lz = MathHelper.floor_double(z);
            double part = 0;
            for (int i = 1; i <= 4; i++) {
                double a = way * half * i / 4 + mid * i / 4;
                int cx = MathHelper.floor_double(x + sx * a), cz = MathHelper.floor_double(z + sz * a);
                if (cx != lx || cz != lz) {
                    int s = Ways.stand(w, cx, cz, at, up, down, 0, high);
                    if (s != Ways.NO) at = s;
                    lx = cx;
                    lz = cz;
                }
                part += at;
            }
            sum += part;
            front += part * way;
        }
        // The middles of the two halves are that far apart.
        steep = (float) MathHelper.clamp_double(-Math.toDegrees(Math.atan2(front / 32, half * 1.25)) * .8, -32, 32);
        return sum / 72;
    }

    /** How far it could go that way before something is in it, up to what it can see. */
    private double clear(World w, double degrees) {
        double r = Math.toRadians(degrees), sx = -Math.sin(r) * STEP, sz = Math.cos(r) * STEP;
        int at = feet, lx = MathHelper.floor_double(x), lz = MathHelper.floor_double(z);
        for (int i = 1; i * STEP <= SEES; i++) {
            int cx = MathHelper.floor_double(x + sx * i), cz = MathHelper.floor_double(z + sz * i);
            if (cx == lx && cz == lz) continue;
            if (cx != lx && cz != lz && (foot(w, cx + .5, lz + .5, at) == Ways.NO || foot(w, lx + .5, cz + .5, at) == Ways.NO)) return (i - 1) * STEP;
            if ((at = foot(w, cx + .5, cz + .5, at)) == Ways.NO) return (i - 1) * STEP;
            lx = cx;
            lz = cz;
        }
        return SEES;
    }

    /** How far to one side of where it would like to go it had better go. */
    private double side(World w, float to, boolean free) {
        if (!free) return 0;
        double best = -99, side = 0;
        for (int o : SIDES) {
            double c = clear(w, to + o);
            // It would rather go on as it goes than change its mind.
            double worth = c - Math.abs(o) * .028 - Math.abs(MathHelper.wrapAngleTo180_double(to + o - yaw)) * .012 - (c < 1.3 ? 6 : 0);
            if (worth > best) {
                best = worth;
                side = o;
            }
        }
        return side;
    }

    /** The way that is open the farthest, wherever that is. */
    private double open(World w) {
        double best = -1, way = yaw + 180;
        for (int o = 0; o < 360; o += 20) {
            double c = clear(w, yaw + 180 + o) - Math.abs(180 - Math.abs(180 - o)) * .002;
            if (c > best) {
                best = c;
                way = yaw + 180 + o;
            }
        }
        return way;
    }
}
