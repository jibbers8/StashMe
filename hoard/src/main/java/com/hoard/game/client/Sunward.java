package com.hoard.game.client;

import com.hoard.engine.cast.wyrm.Course;
import com.hoard.engine.gl.Stage;
import com.hoard.game.client.tale.Sky;
import com.hoard.engine.land.Places;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Paint;
import com.hoard.engine.model.Pose;
import com.hoard.game.Hoard;
import com.hoard.game.client.ui.Glass;
import com.hoard.game.client.ui.Hold;
import com.hoard.game.foe.EntityFoe;
import com.hoard.game.foe.Vesper;
import com.hoard.game.net.Wire;
import com.hoard.game.world.HoardWorld;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.entity.Entity;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.MathHelper;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/** Out at the sun: the thing itself, the way there, and the dragon round it that can be walked on. */
public final class Sunward {
    static final Sunward I = new Sunward();
    private static final int[] WIDE = {28, 28, 28, 27, 27, 26, 26, 25, 24, 23, 22, 21, 20, 18, 17};
    private static final int LONG = 24;
    private final Minecraft mc = Minecraft.getMinecraft();
    private Stage.Actor sun;
    /** Whether she may be gone to, and whether we are there. */
    private boolean open, there;
    private float white, hot, falling, dusk, sunk;
    private Seen her;
    /** Which link of her we are standing on, or -1, and where on it. */
    private int link = -1;
    private double lx, lz;
    private boolean hinted, asked;

    private Sunward() {
    }

    static void register() {
        Wire.onClient("west", new Wire.ToClient() {
            @Override
            public void got(NBTTagCompound t) {
                I.there = t.getBoolean("there");
                I.white = 1.6f;
                I.asked = false;
                I.link = -1;
                Noises.near("spring", 1, .6f);
                EntityPlayerSP p = I.mc.thePlayer;
                if (p == null) return;
                if (I.there) {
                    Pup.I.carry(p, 90, 17);
                    I.hinted = false;
                } else if (Pup.riding()) Ride.I.off(true);
            }
        });
        Wire.onClient("thrown", new Wire.ToClient() {
            @Override
            public void got(NBTTagCompound t) {
                I.thrown(t.getDouble("x"), t.getDouble("y"), t.getDouble("z"));
            }
        });
    }

    void clear() {
        there = false;
        open = false;
        her = null;
        link = -1;
        white = dusk = sunk = 0;
        asked = hinted = false;
        falling = 0;
    }

    void open(boolean yes) {
        open = yes;
    }

    static boolean there() {
        return I.there;
    }

    private static Model sphere() {
        // Two blocks to a pixel: a sun has no business being smooth.
        Model m = new Model("sun", .5f);
        Model.Bone b = m.root("sun", 0, 0, 0);
        double r = Vesper.SUN / 2;
        Paint fire = (f, x, y, z, u, v, w, h) -> {
            int k = Math.floorMod(x * 7 + y * 13 + z * 5 + (x * y - z) * 3, 11);
            return 0xFF000000 | (k < 2 ? 0xFFF9D8 : k < 6 ? 0xFFD873 : k < 9 ? 0xFFBE4A : 0xFF9A2E) & 0xFFFFFF;
        };
        Paint lit = (f, x, y, z, u, v, w, h) -> 0xFA000000 | fire.at(f, x, y, z, u, v, w, h) & 0xFFFFFF;
        for (int y = -7; y < 7; y++) {
            double c = Math.sqrt(Math.max(0, r * r - (y + .5) * (y + .5)));
            for (int z = -7; z < 7; z++) {
                int half = (int) Math.round(Math.sqrt(Math.max(0, c * c - (z + .5) * (z + .5))));
                if (half > 0) b.box(-half, y, z, half * 2, 1, 1, lit);
            }
        }
        return m.done();
    }

    void set(Stage s, float dt) {
        EntityPlayerSP p = mc.thePlayer;
        if (p == null) return;
        if (white > 0) {
            white -= dt;
            Feel.flash(1, .93f, .7f, Math.min(1, white), .2f);
        }
        if (open && !there && !asked && Pup.riding() && p.posX < 24 && !Hold.on()) {
            asked = true;
            white = 1;
            Wire.toServer("west", null);
        }
        if (there && Math.abs(p.posX - Vesper.X) + Math.abs(p.posZ - Vesper.Z) > 175) {
            // Not there any more, and nobody took us back: we have woken up beside some fire or other.
            there = false;
            falling = 0;
        }
        if (!there) {
            Sky.dusk = -1;
            return;
        }
        s.sun = 0;
        s.vesper = 0;
        her = find();
        boolean dying = her != null && her.motion.dead >= 0;
        if (her != null && dt > 0) {
            // While she is still going round nobody sets foot on her: what was under him is three blocks further on before he is down.
            double v = Math.hypot(her.x - herX, her.z - herZ) / dt;
            stillFor = v > 1.5 ? 0 : stillFor + dt;
            herX = her.x;
            herZ = her.z;
        }
        // She is what kept it up there. The looser she holds it, the lower it burns, and the darker it gets.
        float left = her == null ? 1 : her.foe.health01(), want = dying ? .72f : left < .33f ? .6f : left < .66f ? .3f : 0;
        // And with every crest that comes off her it goes down a little in the water, there and then.
        int gone = her == null ? 0 : com.hoard.rpg.Tables.gone(her.motion.lost);
        if (!dying) want = Math.min(.72f, want + .06f * gone);
        sunk += (gone * .5f - sunk) * Math.min(1, dt * .8f);
        dusk += (want - dusk) * Math.min(1, dt * .35f);
        Sky.dusk = dusk;
        hot += ((dying ? .25f : 1 - dusk * .55f) - hot) * Math.min(1, dt * .5f);
        if (sun == null) sun = new Stage.Actor(new Pose(sphere()).settle());
        sun.at(Vesper.X, Vesper.Y - sunk, Vesper.Z, s.time * 3);
        sun.scale = .92f + .08f * hot + .012f * (float) Math.sin(s.time * 2.1);
        s.actors.add(sun);
        s.lamps.add(new Stage.Lamp(Vesper.X, Vesper.Y - sunk, Vesper.Z, 5 * hot, 3 * hot, 1.1f * hot, 60));
        s.motes.add(new Stage.Mote("glow", Vesper.X, Vesper.Y - sunk, Vesper.Z, 62, 0, 1, .62f, .2f, .5f * hot, 1.4f));
        for (float n = dt * 34; n > Dust.R.nextFloat(); n--) {
            double a = Dust.R.nextDouble() * 6.283, u = Dust.R.nextDouble() * 2 - 1, q = Math.sqrt(1 - u * u), x = Math.cos(a) * q, z = Math.sin(a) * q, r = Vesper.SUN * .97, v = 1 + Dust.R.nextDouble() * 3;
            Dust.mote("flame", Vesper.X + x * r, Vesper.Y - sunk + u * r, Vesper.Z + z * r, x * v - z * 2, u * v + 1, z * v + x * 2, 1.2 + Dust.R.nextDouble() * 1.6, -.5, Dust.R.nextBoolean() ? 0xFFE08A : 0xFF9A3C, .9, 2, 0, .2, 1.6);
        }
        double d = Math.sqrt(p.getDistanceSq(Vesper.X, Vesper.Y, Vesper.Z));
        if (dying && her.motion.dead < 6.8f) {
            // Whoever did this ought to see it. Our dragon looks round, and we with it.
            double[] at = her.bone("head");
            if (at == null) at = new double[]{her.x, her.y, her.z};
            double hx = at[0] - p.posX, hy = at[1] - p.posY - p.getEyeHeight(), hz = at[2] - p.posZ;
            float e = 1 - (float) Math.exp(-dt * 2.2f);
            float dy = MathHelper.wrapAngleTo180_float((float) Math.toDegrees(Math.atan2(-hx, hz)) - p.rotationYaw) * e, dp = ((float) -Math.toDegrees(Math.atan2(hy, Math.sqrt(hx * hx + hz * hz))) - p.rotationPitch) * e;
            p.rotationYaw += dy;
            p.prevRotationYaw += dy;
            p.rotationPitch += dp;
            p.prevRotationPitch += dp;
        }
        if (d > Vesper.FAR && Pup.riding() && !asked && !Hold.on()) {
            // That is far enough.
            asked = true;
            Wire.toServer("east", null);
        }
        if (d > Vesper.FAR - 25 && d <= Vesper.FAR && Pup.riding()) Glass.hint("Any further, and we are going home");
        caught(p, dt);
        if (her != null && !hinted && her.motion.extra < .3f && her.foe.health01() < .67f && Pup.riding() && d < 60) {
            hinted = true;
            hintFor = 9;
        }
        if (hintFor > 0) {
            hintFor -= dt;
            if (!Pup.riding()) hintFor = 0;
            else Glass.hint(under(p, 9) ? "{key.hoard.dragon} to get down on her back" : stillFor < .8f ? "She is winding herself round the sun" : "She has wound herself up. Fly low over her back");
        }
    }

    private float hintFor, stillFor;
    private double herX, herZ;

    /** She is dying, and our dragon stands still in the air until it is over. */
    boolean ends() {
        return there && her != null && her.motion.dead >= 0 && her.motion.dead < 6.8f;
    }

    private Seen find() {
        if (her != null && !her.foe.isDead && her.gone < 3) return her;
        for (Entity e : mc.theWorld.loadedEntityList)
            if (e instanceof EntityFoe && ((EntityFoe) e).kind.id.equals("vesper") && ((EntityFoe) e).glimpse instanceof Seen) return (Seen) ((EntityFoe) e).glimpse;
        return null;
    }

    /** Her way, for her body to lie along. Every frame, before she is posed. */
    static void swim(Seen o) {
        if (o.course == null) {
            o.course = new Course(82).start(o.x, o.y, o.z, o.yaw);
            Vesper.wind(o.course, o.x, o.y, o.z);
            o.motion.way = o.course;
        }
        o.course.went(o.x, o.y, o.z);
        o.course.stand(o.x, o.y, o.z, o.yaw);
        o.course.round(Vesper.X, Vesper.Y, Vesper.Z, Math.max(0, Math.min(1, o.motion.extra)));
    }

    /** Where her head is, or null when we are not out there or she is dead. */
    public static double[] face() {
        return !I.there || I.her == null || I.her.motion.dead >= 0 ? null : I.her.bone("head");
    }

    // ---- on her back

    private void thrown(double x, double y, double z) {
        EntityPlayerSP p = mc.thePlayer;
        if (p == null || Pup.riding()) return;
        link = -1;
        p.onGround = false;
        p.motionX = x / 20;
        p.motionY = y / 20;
        p.motionZ = z / 20;
        falling = .01f;
        Feel.rattle(.7f);
        Feel.kick(0, -4, 5);
        Noises.near("hurt", .7f, 1);
    }

    /** Off her, and nothing under us but the sea. But we have a dragon. */
    private void caught(EntityPlayerSP p, float dt) {
        if (Pup.riding() || link >= 0) {
            falling = 0;
            return;
        }
        falling += dt;
        if (falling < 1.5f && p.posY > Vesper.Y - 38 || Fight.I.fallen()) return;
        falling = 0;
        float yaw = (float) Math.toDegrees(Math.atan2(-(Vesper.X - p.posX), Vesper.Z - p.posZ));
        Pup.I.carry(p, yaw + 180 > 180 ? yaw - 180 : yaw + 180, 14);
        Feel.rattle(.5f);
        Feel.flash(1, .95f, .8f, .5f, .3f);
        Noises.near("pup.roar", 1, .8f);
        NBTTagCompound t = new NBTTagCompound();
        // Nobody pays for a fall he had no part in: she has let go of the sun and gone from under us.
        t.setFloat("harm", her != null && her.motion.extra > .35f ? 0 : Math.min(9, Math.max(0, p.getHealth() - 1)));
        Wire.toServer("fall", t);
    }

    /** Whether there is some of her under this, near enough to get down onto. Nothing that flies stands still over a road three blocks wide: beside it will do. */
    boolean under(EntityPlayerSP p, double within) {
        return beneath(p, within) >= 0;
    }

    private int beneath(EntityPlayerSP p, double within) {
        if (!there || her == null || her.motion.dead >= 0 || her.motion.extra > .35f || stillFor < .8f) return -1;
        double[] l = new double[4];
        int best = -1;
        double least = 30;
        for (int i = 0; i < WIDE.length; i++) {
            if (!local(i, p.posX, p.posY, p.posZ, l) || l[2] < -2 || l[2] > LONG + 2 || l[1] < -12 || l[1] > within * 8) continue;
            double off = Math.abs(l[0]) - WIDE[i] / 2.0;
            if (off >= least) continue;
            least = off;
            best = i;
        }
        return best;
    }

    /** Out of the saddle, and it is her we come down on and not the sea beside her. */
    void down(EntityPlayerSP p) {
        int i = beneath(p, 9);
        if (i < 0) return;
        double[] l = new double[4];
        local(i, p.posX, p.posY, p.posZ, l);
        double half = WIDE[i] / 2.0 - WIDE[i] / 6 - 3;
        double[] at = on(i, MathHelper.clamp_double(l[0], -half, half), l[2]);
        p.setPosition(at[0], Math.max(at[1] + .4, Math.min(p.posY, at[1] + 3)), at[2]);
        p.motionX = p.motionZ = 0;
    }

    /** Pixels: across her, above the road, and along the link. False if it is steeper than anybody can stand on. */
    private boolean local(int i, double x, double y, double z, double[] out) {
        Model.Bone b = her.pose.model.get("link" + (i + 1));
        float[] m = her.pose.at[b.index];
        double r = Math.toRadians(180 - her.yaw), c = Math.cos(r), s = Math.sin(r), wx = (x - her.x) * 8, wy = (y - her.y) * 8, wz = (z - her.z) * 8;
        // Into her own space, and then into the bone's.
        double px = wx * c - wz * s - m[12], py = wy - m[13], pz = wx * s + wz * c - m[14];
        out[0] = px * m[0] + py * m[1] + pz * m[2];
        out[1] = px * m[4] + py * m[5] + pz * m[6] - top(i);
        out[2] = px * m[8] + py * m[9] + pz * m[10];
        return m[5] > .45f;
    }

    private static double top(int i) {
        return (WIDE[i] + (i < 14 ? 3 : 5)) / 2.0 + 1;
    }

    private double[] on(int i, double x, double z) {
        float[] m = her.pose.at[her.pose.model.get("link" + (i + 1)).index];
        double y = top(i), px = m[0] * x + m[4] * y + m[8] * z + m[12], py = m[1] * x + m[5] * y + m[9] * z + m[13], pz = m[2] * x + m[6] * y + m[10] * z + m[14];
        double r = Math.toRadians(180 - her.yaw), c = Math.cos(r), s = Math.sin(r);
        px /= 8;
        py /= 8;
        pz /= 8;
        return new double[]{her.x + px * c + pz * s, her.y + py, her.z - px * s + pz * c};
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void walk(TickEvent.PlayerTickEvent e) {
        if (!there || !(e.player instanceof EntityPlayerSP) || !HoardWorld.is(e.player.worldObj)) return;
        EntityPlayerSP p = (EntityPlayerSP) e.player;
        if (Pup.riding() || her == null || her.motion.dead >= 0) {
            link = -1;
            return;
        }
        if (e.phase == TickEvent.Phase.START) {
            if (link < 0) return;
            // She has moved since, and we with her.
            double[] at = on(link, lx, lz);
            double dx = at[0] - p.posX, dy = at[1] - p.posY, dz = at[2] - p.posZ;
            if (dx * dx + dy * dy + dz * dz < 9) p.setPosition(at[0], at[1], at[2]);
            p.onGround = true;
            p.fallDistance = 0;
            return;
        }
        boolean was = link >= 0;
        link = -1;
        if (p.motionY > .02 || her.motion.extra > .6f) return;
        double[] l = new double[3], best = null;
        for (int i = 0; i < WIDE.length; i++) {
            double half = WIDE[i] / 2.0 - WIDE[i] / 6;
            if (!local(i, p.posX, p.posY, p.posZ, l) || l[2] < (was && i == 0 ? -14 : -1) || l[2] > LONG + (was && i == WIDE.length - 1 ? 14 : 1) || Math.abs(l[0]) > half + (was ? 9 : 4) || l[1] > (was ? 7 : 1) || l[1] < -11) continue;
            if (best != null && Math.abs(l[2] - LONG / 2.0) >= Math.abs(best[2] - LONG / 2.0)) continue;
            best = l.clone();
            link = i;
        }
        if (link < 0) return;
        double half = WIDE[link] / 2.0 - WIDE[link] / 6 - 2;
        // The rail along the edge of the road is there to be leant on.
        lx = MathHelper.clamp_double(best[0], -half, half);
        lz = best[2];
        // Nor does anybody walk off either end of her: behind her head there is a ruff to stop against.
        if (link == 0) lz = Math.max(lz, 7);
        if (link == WIDE.length - 1) lz = Math.min(lz, LONG - 5);
        for (int i = 0; i < 4; i++) {
            if ((her.motion.lost >> i & 1) != 0) continue;
            // A crest stands right across the road: whoever wants past has to break it. And not so near that one looks at the inside of it.
            double along = (link - (1 + i * 4)) * LONG + lz - 10;
            if (Math.abs(along) < 19) lz += (along < 0 ? -19 : 19) - along;
        }
        double[] at = on(link, lx, lz);
        if (!was && p.motionY < -.3) Noises.near("land", .6f, .8f);
        p.setPosition(at[0], at[1], at[2]);
        p.motionY = 0;
        p.onGround = true;
        p.fallDistance = 0;
        Fight.I.stands();
        if (Math.sqrt(p.motionX * p.motionX + p.motionZ * p.motionZ) > .05 && (steps += Math.sqrt(p.motionX * p.motionX + p.motionZ * p.motionZ)) > 1.9) {
            steps = 0;
            Noises.near("hit.armour", .12f, .7f);
        }
    }

    private double steps;
}
