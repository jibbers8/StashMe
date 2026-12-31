package com.hoard.game.foe;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.MathHelper;

import java.util.List;

/**
 * How one of them gets about, on the server: it is told where to be or which way to go, and this takes it there round corners, over
 * steps, past its friends, and without ever sliding or getting wedged. Speeds are in blocks a second.
 */
final class Legs {
    private final EntityFoe me;
    /** How fast it is walking, and how it is being thrown about, kept apart so that neither spoils the other. */
    double vx, vz, thrownX, thrownZ, vy;
    private double goalX, goalY, goalZ, goalSpeed, near;
    private boolean going, drifting;
    private double driftX, driftZ;
    private Ways.Path path;
    private int pathAge, straightAge, patience;
    private boolean straight;
    private double markX, markZ;
    private int markAge, stuck;
    /** The last way that was looked for could not get all the way there. */
    boolean cannotReach;

    Legs(EntityFoe me) {
        this.me = me;
    }

    /** Get to within so far of there. Say it again every tick as long as it is wanted. */
    void go(double x, double y, double z, double speed, double near) {
        if (going && path != null && sq(x - goalX, z - goalZ) > 6) pathAge = Math.max(pathAge, 14);
        goalX = x;
        goalY = y;
        goalZ = z;
        goalSpeed = speed;
        this.near = near;
        going = true;
        drifting = false;
    }

    /** Go this way, watching the ground but not where it leads. */
    void drift(double x, double z, double speed) {
        double l = Math.sqrt(x * x + z * z);
        if (l < 1e-6) {
            stop();
            return;
        }
        driftX = x / l * speed;
        driftZ = z / l * speed;
        drifting = true;
        going = false;
    }

    void stop() {
        going = drifting = false;
    }

    boolean there() {
        return sq(goalX - me.posX, goalZ - me.posZ) <= near * near + .05;
    }

    /** Has not got anywhere for a while although it has been trying to. */
    boolean stuck() {
        return stuck > 60;
    }

    static double sq(double x, double z) {
        return x * x + z * z;
    }

    void shove(double x, double z) {
        thrownX += x;
        thrownZ += z;
    }

    /** One tick of it. */
    void tick() {
        double wx = 0, wz = 0;
        boolean footing = me.onGround || me.isInWater(), busy = me.held() || me.isBroken() || me.flinching() || me.acting();
        if (!busy && drifting) {
            wx = driftX;
            wz = driftZ;
            double[] d = feel(wx, wz);
            wx = d[0];
            wz = d[1];
        } else if (!busy && going && !there()) {
            double[] d = way();
            wx = d[0];
            wz = d[1];
        }
        if (!busy) {
            double[] d = room(wx, wz);
            wx = d[0];
            wz = d[1];
        }
        if (me.lunging) {
            wx = me.lungeX;
            wz = me.lungeZ;
        }
        // Light ones start and stop at once, heavy ones lean into it.
        double can = (me.lunging ? 200 : 46 - me.kind.weight * 5) / 20;
        if (footing || me.lunging) {
            double ax = wx - vx, az = wz - vz, a = Math.sqrt(ax * ax + az * az);
            if (a > can) {
                ax *= can / a;
                az *= can / a;
            }
            vx += ax;
            vz += az;
        }
        double hold = footing ? .74 : .95;
        thrownX *= hold;
        thrownZ *= hold;
        if (sq(thrownX, thrownZ) < .04) thrownX = thrownZ = 0;
        if (me.held()) return;
        boolean wet = me.isInWater();
        if (wet && !me.kind.wet) vy += (me.posY < 62.2 - me.height * .6 ? 2.2 - vy : -vy) * .25;
        else vy = Math.max(-40, vy - (me.lunging && me.move != null && me.move.air > 0 ? 24 : 28) / 20.0);
        double x = me.posX, z = me.posZ;
        double mx = (vx + thrownX) / 20, mz = (vz + thrownZ) / 20;
        // Nobody walks off a cliff by himself, or is shoved off one that the player cannot follow him down.
        if (me.onGround && !me.lunging && mx * mx + mz * mz > 1e-6) {
            double l = Math.sqrt(mx * mx + mz * mz), k = (.35 + l) / l;
            if (Ways.stand(me.worldObj, MathHelper.floor_double(x + mx * k), MathHelper.floor_double(z + mz * k), (int) Math.round(me.posY * 8), 1, sq(thrownX, thrownZ) > 1 ? 6 : 3, 0, 1) == Ways.NO
                    && !me.isInWater()) {
                mx = mz = 0;
                vx = vz = 0;
            }
        }
        me.moveEntity(mx, vy / 20, mz);
        double dx = me.posX - x, dz = me.posZ - z;
        me.walked += Math.sqrt(dx * dx + dz * dz);
        if (me.onGround && vy < 0) vy = 0;
        if (me.isCollidedVertically && vy > 0) vy = 0;
        if (me.isCollidedHorizontally) {
            thrownX *= .4;
            thrownZ *= .4;
        }
        keepOff();
        // Trying to and getting nowhere?
        if (!busy && (going && !there() || drifting) && !(wx == 0 && wz == 0)) {
            if (++markAge >= 20) {
                double got = Math.sqrt(sq(me.posX - markX, me.posZ - markZ)), meant = Math.sqrt(sq(wx, wz));
                if (got < meant * .2) stuck += 20;
                else stuck = 0;
                markX = me.posX;
                markZ = me.posZ;
                markAge = 0;
                if (stuck == 20) path = null;
                if (stuck >= 40 && me.onGround) {
                    // Over whatever it is, a little to one side.
                    vy = 8.4;
                    double s = me.getRNG().nextBoolean() ? 1.5 : -1.5;
                    shove(-wz * s, wx * s);
                }
            }
        } else {
            markAge = 0;
            markX = me.posX;
            markZ = me.posZ;
            if (!busy) stuck = 0;
        }
    }

    private int wide() {
        return me.width > 1.5f ? 1 : 0;
    }

    private int high() {
        return MathHelper.ceiling_double_int(me.height);
    }

    /** Which way to go now to get to the goal, at the speed that was asked for. */
    private double[] way() {
        double tx = goalX, tz = goalZ;
        if (--straightAge <= 0) {
            straightAge = 6 + (me.getEntityId() & 3);
            straight = sq(goalX - me.posX, goalZ - me.posZ) < 400 && Math.abs(goalY - me.posY) < 8 && Ways.straight(me.worldObj, me.posX, me.posY, me.posZ, goalX, goalZ, wide(), high(), me.kind.wet);
            if (straight) {
                path = null;
                cannotReach = false;
            }
        }
        if (!straight) {
            pathAge++;
            if (path == null && patience-- <= 0 || path != null && pathAge > 30) {
                Ways.Path p = Ways.find(me.worldObj, me.posX, me.posY, me.posZ, goalX, goalY, goalZ, wide(), high(), me.kind.wet ? 0 : 30, near > 1.5 ? 1 : 0);
                patience = 8 + (me.getEntityId() & 7);
                pathAge = 0;
                if (p != null) {
                    path = p;
                    cannotReach = sq(p.endX() - goalX, p.endZ() - goalZ) > 9;
                } else if (path == null) cannotReach = true;
            }
            if (path != null) {
                while (path.next < path.size() - 1 && sq(path.at[path.next * 3] - me.posX, path.at[path.next * 3 + 2] - me.posZ) < .3) path.next++;
                // Straight to the furthest place along it that can be walked to: no zigzags.
                if ((me.ticksExisted + me.getEntityId()) % 3 == 0)
                    for (int i = Math.min(path.size() - 1, path.next + 7); i > path.next; i--)
                        if (Ways.straight(me.worldObj, me.posX, me.posY, me.posZ, path.at[i * 3], path.at[i * 3 + 2], wide(), high(), me.kind.wet)) {
                            path.next = i;
                            break;
                        }
                tx = path.at[path.next * 3];
                tz = path.at[path.next * 3 + 2];
                if (path.next == path.size() - 1 && sq(tx - me.posX, tz - me.posZ) < .12) return new double[]{0, 0};
            } else {
                double[] d = {goalX - me.posX, goalZ - me.posZ};
                double l = Math.max(.01, Math.sqrt(sq(d[0], d[1])));
                return feel(d[0] / l * goalSpeed, d[1] / l * goalSpeed);
            }
        }
        double dx = tx - me.posX, dz = tz - me.posZ, l = Math.sqrt(dx * dx + dz * dz);
        if (l < .01) return new double[]{0, 0};
        // Slowing down as it arrives rather than stopping dead.
        double left = Math.sqrt(sq(goalX - me.posX, goalZ - me.posZ)) - near, s = Math.min(goalSpeed, Math.max(.9, left * 5));
        return new double[]{dx / l * s, dz / l * s};
    }

    /** The nearest way to this one that has ground under it. */
    private double[] feel(double x, double z) {
        double l = Math.sqrt(x * x + z * z);
        if (l < .01) return new double[]{0, 0};
        int side = (me.getEntityId() & 1) == 0 ? 1 : -1;
        for (int i = 0; i < 7; i++) {
            double a = Math.toRadians(32 * ((i + 1) / 2) * (i % 2 == 0 ? side : -side)), c = Math.cos(a), s = Math.sin(a), dx = (x * c - z * s) / l, dz = (z * c + x * s) / l;
            if (Ways.straight(me.worldObj, me.posX, me.posY, me.posZ, me.posX + dx * (.8 + me.width / 2), me.posZ + dz * (.8 + me.width / 2), wide(), high(), me.kind.wet))
                return new double[]{dx * l, dz * l};
        }
        return new double[]{0, 0};
    }

    /** Leans away from friends who are too close. */
    private double[] room(double x, double z) {
        double ax = 0, az = 0;
        List<EntityFoe> all = Foes.near(me);
        for (int i = 0; i < all.size(); i++) {
            EntityFoe o = all.get(i);
            if (o == me || o.isDead) continue;
            double dx = me.posX - o.posX, dz = me.posZ - o.posZ, r = (me.width + o.width) / 2 + .55, d = sq(dx, dz);
            if (d >= r * r || Math.abs(me.posY - o.posY) > 2.5) continue;
            d = Math.sqrt(d);
            if (d < .02) {
                dx = (me.getEntityId() & 1) == 0 ? .02 : -.02;
                d = .02;
            }
            double k = (r - d) / r * 5 * Math.min(1.6, (1 + o.kind.weight) / (1.0 + me.kind.weight));
            ax += dx / d * k;
            az += dz / d * k;
        }
        double much = Math.sqrt(sq(ax, az));
        if (much < .35) return new double[]{x, z};
        double top = Math.max(1.6, Math.sqrt(sq(x, z)));
        x += ax;
        z += az;
        double l = Math.sqrt(sq(x, z));
        if (l > top) {
            x *= top / l;
            z *= top / l;
        }
        return feel(x, z);
    }

    /** Two bodies are never in the same place: the lighter gives way. */
    private void keepOff() {
        for (EntityPlayer p : me.worldObj.playerEntities) {
            double dx = me.posX - p.posX, dz = me.posZ - p.posZ, r = me.width / 2 + .32, d = sq(dx, dz);
            if (d >= r * r || p.posY > me.posY + me.height || p.posY + p.height < me.posY || p.isSpectator()) continue;
            d = Math.max(.01, Math.sqrt(d));
            double k = (r - d) * .6;
            me.moveEntity(dx / d * k, 0, dz / d * k);
        }
    }

    /** How fast it is really going, for how it is drawn. */
    double speedX() {
        return vx + thrownX;
    }

    double speedZ() {
        return vz + thrownZ;
    }

    void still() {
        vx = vz = thrownX = thrownZ = vy = 0;
        path = null;
        stuck = 0;
        going = drifting = false;
    }

}
