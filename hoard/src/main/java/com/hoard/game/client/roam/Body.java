package com.hoard.game.client.roam;

import com.hoard.engine.cast.Act;
import com.hoard.engine.cast.Motion;
import com.hoard.engine.cast.Role;
import com.hoard.engine.cast.Roles;
import com.hoard.engine.cast.Roster;
import com.hoard.engine.gl.Stage;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Pose;
import com.hoard.game.client.Noises;
import com.hoard.game.foe.Ways;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

/**
 * Somebody with a part to play: told where to go, what to do and what to say, and does it like anybody who lives here. Only ever on our
 * side of the wire. Nothing can hurt them; what comes of trying is up to the {@link Play} they are in.
 */
class Body {
    final String kind;
    final Role role;
    final Pose pose;
    final Motion m = new Motion();
    final Stage.Actor actor;
    double x, y, z, rise;
    float yaw, speed;
    /** Where it is going, a place after another, x y z each, and the next of them. */
    private double[] way;
    private int next;
    private double gait, endX, endZ;
    private float thinks, cut;
    /** It has found no way and goes by its nose; and how often it has had to think again. */
    private boolean lost;
    private int tries;
    private final Legs legs = new Legs();
    private final boolean beast;
    /** Which way it faces when it is standing, or NaN for as it is. */
    float face = Float.NaN;
    /** Looks at us, or at this one, or straight ahead. */
    boolean watches;
    Body eyes;
    /** In the air by itself; or put where it is by somebody else, every frame. */
    boolean flies, held;
    /** Not to be drawn, though it is there. */
    boolean hidden;
    /** Is heard even while there is fighting. */
    boolean loud;
    private int mood = Motion.STAND;
    String says;
    float said, saysFor;
    /** How far off its words can still be heard. */
    float carries = 30;
    /** Seconds until another swing of ours can meet it. */
    float mercy;
    double tall;
    /** How near we can come to its middle; 0 and it can be walked through. */
    double girth = .75;
    /** Whether it wades instead of stopping at water. */
    boolean wet;

    Body(String kind, double x, double y, double z, float yaw) {
        this(kind, Roles.of(kind), x, y, z, yaw);
    }

    Body(String kind, Role role, double x, double y, double z, float yaw) {
        this.kind = kind;
        this.role = role;
        pose = new Pose(role.model());
        actor = new Stage.Actor(pose);
        this.x = x;
        this.y = y;
        this.z = z;
        this.yaw = yaw;
        m.seed = (int) (Math.random() * 9999);
        m.time = (float) Math.random() * 20;
        m.moodIn = 0;
        tall = role.size().height;
        beast = kind.matches("deer|stag|wolf|boar|hare|fox|sheep|cat|horse");
        m.ground = (right, ahead) -> {
            double a = Math.toRadians(this.yaw), px = this.x - Math.sin(a) * ahead - Math.cos(a) * right, pz = this.z + Math.cos(a) * ahead - Math.sin(a) * right;
            return Ways.step(world(), px, this.y, pz);
        };
    }

    static World world() {
        return Minecraft.getMinecraft().theWorld;
    }

    // ---- told what to do

    /** Off it goes, at so many blocks a second. */
    Body go(double tx, double tz, double pace) {
        gait = pace;
        double moved = Math.abs(endX - tx) + Math.abs(endZ - tz);
        if (way != null && moved < .2) return this;
        endX = tx;
        endZ = tz;
        // After something that runs: the way there is only thought over now and then, and its end goes along with it.
        if (way != null && moved < 2 && thinks < 1e6f) {
            thinks = Math.min(thinks, .4f);
            if (next * 3 + 3 >= way.length) {
                way[next * 3] = tx;
                way[next * 3 + 2] = tz;
            }
            return this;
        }
        tries = 0;
        plan();
        return this;
    }

    /** What the way we are on was thought out for. */
    private double planX, planZ;

    /** Whether the way ends short of where it is to go, because nobody could think further than that in one go. */
    private boolean partly() {
        return Math.hypot(way[way.length - 3] - endX, way[way.length - 1] - endZ) > 1.6;
    }

    private void plan() {
        World w = world();
        int high = Math.max(1, (int) Math.ceil(tall));
        thinks = 1.2f;
        double[] p = null;
        if (!Ways.straight(w, x, y, z, endX, endZ, 0, high, wet)) p = Ways.steps(w, x, y, z, endX, Ways.floor(w, endX, y + 2, endZ, 14), endZ, high, wet ? 0 : 30);
        else p = new double[]{endX, 0, endZ};
        lost = p == null;
        way = p != null ? p : new double[]{endX, 0, endZ};
        next = 0;
        planX = endX;
        planZ = endZ;
        if (lost || partly()) thinks = 3;
    }

    /** Through these, x z each, without thinking about it. */
    Body along(double pace, double... xz) {
        way = new double[xz.length / 2 * 3];
        for (int i = 0; i < xz.length / 2; i++) {
            way[i * 3] = xz[i * 2];
            way[i * 3 + 2] = xz[i * 2 + 1];
        }
        endX = way[way.length - 3];
        endZ = way[way.length - 1];
        next = 0;
        gait = pace;
        lost = false;
        tries = 0;
        thinks = 1e9f;
        return this;
    }

    Body stop() {
        way = null;
        return this;
    }

    boolean there() {
        return way == null;
    }

    Body mood(int mood) {
        this.mood = mood;
        return this;
    }

    Body toward(double tx, double tz) {
        face = (float) Math.toDegrees(Math.atan2(-(tx - x), tz - z));
        return this;
    }

    Body toward(Body b) {
        return toward(b.x, b.z);
    }

    /** Does something it knows how to do; whoever does not know how just goes on standing there. */
    boolean act(String name) {
        Act a = Roster.act(role, name);
        if (a == null) return false;
        if (m.act != null) {
            m.was = m.act;
            m.wasTime = m.actTime;
            m.wasLeft = 1;
        }
        m.act = a;
        m.actTime = 0;
        return true;
    }

    boolean busy() {
        return m.act != null;
    }

    Body say(String words) {
        says = words;
        said = 0;
        saysFor = 1.6f + words.length() * .055f;
        return this;
    }

    double far(double ox, double oz) {
        return Math.sqrt((ox - x) * (ox - x) + (oz - z) * (oz - z));
    }

    double far(Body b) {
        return far(b.x, b.z);
    }

    double far(EntityPlayerSP p) {
        return far(p.posX, p.posZ);
    }

    double eyes() {
        return pose.model.marks.containsKey("eyes") ? y + pose.mark("eyes")[1] * actor.scale : y + tall * .85;
    }

    // ---- through the air

    private double[] air;
    private double pace;

    /** Up and over to there, and down on its feet if there is something to stand on. */
    Body fly(double tx, double ty, double tz, double pace) {
        air = new double[]{tx, ty, tz};
        this.pace = pace;
        flies = true;
        way = null;
        return this;
    }

    boolean flying() {
        return air != null;
    }

    private void wing(float dt) {
        double dx = air[0] - x, dy = air[1] - y, dz = air[2] - z, d = Math.sqrt(dx * dx + dz * dz), v = Math.min(pace, 1.2 + d * 1.6);
        if (d > .3) {
            float turn = MathHelper.wrapAngleTo180_float((float) Math.toDegrees(Math.atan2(-dx, dz)) - yaw), most = dt * (d < 6 ? 400 : 160);
            yaw += MathHelper.clamp_float(turn * Math.min(1, dt * 5), -most, most);
            // Too near to come round to it: slower, until it can.
            if (Math.abs(turn) > 60 && d < 8) v *= .4;
        }
        speed += (v - speed) * Math.min(1, dt * 3);
        rise += (MathHelper.clamp_double(dy / Math.max(.5, d / Math.max(1, speed)), -6, 5) - rise) * Math.min(1, dt * 3);
        double r = Math.toRadians(yaw);
        x -= Math.sin(r) * speed * dt;
        z += Math.cos(r) * speed * dt;
        y += rise * dt;
        m.grounded = false;
        m.forward = speed;
        m.up = (float) rise;
        m.walked += speed * dt;
        if (d < .45 && Math.abs(dy) < .35) {
            // Nothing to stand on here: down to the ground a little further on, or on its way if there is none.
            if (Ways.under(world(), x, y + .4, z, 2) < y - 1.5) {
                double ax = x - Math.sin(r) * 4, az = z + Math.cos(r) * 4, g = Ways.under(world(), ax, y, az, 14);
                boolean land = g > y - 13.5 && !Ways.water(MathHelper.floor_double(ax), MathHelper.floor_double(g), MathHelper.floor_double(az));
                air = land ? new double[]{ax, g, az} : new double[]{x - Math.sin(r) * 40, y + 6, z + Math.cos(r) * 40};
                return;
            }
            air = null;
            rise = 0;
            speed = 0;
            y = Ways.floor(world(), x, y + .4, z, 2);
            flies = false;
        }
    }

    /** It has died, or as good as. */
    void fall() {
        m.dead = 0;
        way = null;
        m.act = null;
    }

    // ---- a moment of its life

    void frame(float dt, EntityPlayerSP p) {
        m.time += dt;
        if (mercy > 0) mercy -= dt;
        if (says != null && (said += dt) > saysFor) says = null;
        if (m.struck > 0) m.struck = Math.max(0, m.struck - dt * 2.6f);
        if (m.act != null && (m.actTime += dt) >= m.act.end) {
            m.was = m.act;
            m.wasTime = m.act.end;
            m.wasLeft = 1;
            m.act = null;
        }
        if (m.was != null && (m.wasLeft -= dt * 5) <= 0) {
            m.was = null;
            m.wasLeft = 0;
        }
        float from = yaw;
        if (m.dead >= 0) {
            m.dead += dt;
            speed = m.forward = 0;
        } else if (air != null) wing(dt);
        else if (!held) walk(dt);
        m.turning = dt > 0 ? MathHelper.wrapAngleTo180_float(yaw - from) / dt : 0;
        boolean settled = speed < .1f && (mood != Motion.EAT || m.act == null);
        // One thing is left before the next is begun.
        if (m.mood != mood) {
            m.moodIn = Math.max(0, m.moodIn - dt * 2.4f);
            if (m.moodIn == 0) m.mood = mood;
        } else m.moodIn += ((settled && mood != Motion.STAND ? 1 : 0) - m.moodIn) * Math.min(1, dt * 3);
        m.mouth += ((says != null && said < says.length() * .045f ? .45f + .45f * (float) Math.sin(m.time * 23) : 0) - m.mouth) * Math.min(1, dt * 16);
        float look = 0, down = 0;
        if (watches || eyes != null) {
            double dx = (eyes != null ? eyes.x : p.posX) - x, dz = (eyes != null ? eyes.z : p.posZ) - z, d = Math.sqrt(dx * dx + dz * dz);
            look = MathHelper.wrapAngleTo180_float((float) Math.toDegrees(Math.atan2(-dx, dz)) - yaw);
            if (Math.abs(look) > 95) look = 0;
            else down = MathHelper.clamp_float((float) -Math.toDegrees(Math.atan2((eyes != null ? eyes.eyes() : p.posY + p.getEyeHeight()) - eyes(), Math.max(.6, d))), -35, 35);
        }
        m.lookYaw += (MathHelper.clamp_float(look, -75, 75) - m.lookYaw) * Math.min(1, dt * 5);
        m.lookPitch += (down - m.lookPitch) * Math.min(1, dt * 5);
    }

    private void walk(float dt) {
        World w = world();
        float to = face, want = 0;
        if (way != null) {
            double dx = way[next * 3] - x, dz = way[next * 3 + 2] - z, d = Math.sqrt(dx * dx + dz * dz);
            while (true) {
                boolean last = next * 3 + 3 >= way.length;
                if (d >= (last ? .22 : .75)) break;
                if (last) {
                    way = null;
                    break;
                }
                next++;
                dx = way[next * 3] - x;
                dz = way[next * 3 + 2] - z;
                d = Math.sqrt(dx * dx + dz * dz);
            }
            if (way != null) {
                to = (float) Math.toDegrees(Math.atan2(-dx, dz));
                want = (float) gait;
                if (next * 3 + 3 >= way.length) want = Math.min(want, (float) Math.max(.7, d * 3));
                if ((thinks -= dt) < 0 && !flies) {
                    if (lost || partly() || Math.abs(planX - endX) + Math.abs(planZ - endZ) > 1) plan();
                    else thinks = 1.2f;
                }
                // From the middle of one cell to the middle of the next is how a chessman goes. Straight to the farthest it can walk to.
                if (thinks < 1e6f && (cut -= dt) < 0) {
                    cut = .2f;
                    for (int far = Math.min(way.length / 3 - 1, next + 7); far > next; far -= 2)
                        if (Ways.straight(w, x, y, z, way[far * 3], way[far * 3 + 2], 0, Math.max(1, (int) Math.ceil(tall)), wet)) {
                            next = far;
                            break;
                        }
                }
            }
        }
        if (!flies) {
            tread(to, want, dt);
            return;
        }
        if (!Float.isNaN(to)) {
            float turn = MathHelper.wrapAngleTo180_float(to - yaw), most = dt * (speed > 3 ? 330 : 200);
            yaw += MathHelper.clamp_float(turn * Math.min(1, dt * 6), -most, most);
        }
        speed += (want - speed) * Math.min(1, dt * (want > speed ? 4 : 6));
        if (speed < .02f && want == 0) speed = 0;
        double r = Math.toRadians(yaw);
        m.up = (float) rise;
        x -= Math.sin(r) * speed * dt;
        z += Math.cos(r) * speed * dt;
        y += rise * dt;
        m.grounded = false;
        m.forward = speed;
        m.walked += speed * dt;
    }

    /** The feet do it; we say where to. */
    private void tread(float to, float want, float dt) {
        legs.x = x;
        legs.y = y;
        legs.z = z;
        legs.yaw = yaw;
        legs.speed = speed;
        legs.high = Math.max(1, (int) Math.ceil(tall));
        legs.wet = wet;
        legs.nimble = want > 3 ? 260 : 200;
        legs.go(world(), Float.isNaN(to) ? yaw : to, want, lost && want > 0, dt);
        x = legs.x;
        y = legs.y;
        z = legs.z;
        yaw = legs.yaw;
        speed = legs.speed;
        // Only what goes on four feet lies along a slope.
        if (beast) actor.pitch = legs.pitch;
        if (way != null && legs.stuck > .4f) {
            legs.stuck = 0;
            // Somebody is in the way, or something is. Another way; and if that was the other way, near enough is good enough.
            if (++tries > 6) way = null;
            else {
                plan();
                if (!lost && next * 3 + 3 >= way.length) lost = true;
            }
        }
        m.up = 0;
        m.grounded = true;
        m.forward = legs.made;
        m.walked += legs.made * dt;
    }

    void show(Stage s) {
        actor.at(x, y, z, yaw);
        role.pose(pose, m);
        if (!hidden) s.actors.add(actor);
    }

    /** A place on one of its bones, in pixels from its joint: where that is in the world. */
    double[] at(String bone, double px, double py, double pz) {
        if (!pose.model.has(bone)) return new double[]{x, y + tall * .6, z};
        Model.Bone b = pose.model.get(bone);
        float[] a = pose.at[b.index];
        double g = pose.model.grain / actor.scale, qx = (a[0] * px + a[4] * py + a[8] * pz + a[12]) / g, qy = (a[1] * px + a[5] * py + a[9] * pz + a[13]) / g, qz = (a[2] * px + a[6] * py + a[10] * pz + a[14]) / g;
        double r = Math.toRadians(180 - yaw), c = Math.cos(r), n = Math.sin(r);
        return new double[]{x + qx * c + qz * n, y + qy, z - qx * n + qz * c};
    }

    /** Our own blade has gone through it. Nothing comes of it here but a start. */
    void jolt(double wx, double wz) {
        m.struck = 1;
        m.struckYaw = MathHelper.wrapAngleTo180_float((float) Math.toDegrees(Math.atan2(-wx, wz)) - yaw);
        mercy = .5f;
    }

    void noise(String name, double volume, double pitch) {
        Noises.at(name, x, y + tall * .7, z, (float) volume, (float) pitch);
    }
}
