package com.hoard.game.client;

import com.hoard.engine.gl.Stage;
import com.hoard.game.foe.EntityFoe;
import com.hoard.game.foe.Told;
import com.hoard.game.net.Wire;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/** Puts everybody who fights us on the stage, in the pose of this very moment, and shows what becomes of them. */
final class Cast {
    private static final Map<Integer, Seen> SEEN = new HashMap<Integer, Seen>();
    private static World world;
    /** The tick of the server that is being shown, smooth, a little behind the newest that is known. */
    private static double clock = -1;
    private static int newest = -1;
    private static float last = -1;
    /** The dragon whose music is playing. */
    private static String theme;

    private Cast() {
    }

    static void register() {
        Eyes.PROPS.add(Pup.I);
        Friends.register();
        Eyes.PROPS.add(Life.I);
        Banners.register();
        com.hoard.game.client.roam.Hand.register();
        com.hoard.game.client.roam.Feud.register();
        Sunward.register();
        Onslaught.register();
        net.minecraftforge.fml.common.FMLCommonHandler.instance().bus().register(Sunward.I);
        net.minecraftforge.fml.common.FMLCommonHandler.instance().bus().register(Ride.I);
        Wire.onClient("foe", new Wire.ToClient() {
            @Override
            public void got(NBTTagCompound t) {
                Seen s = SEEN.get(t.getInteger("id"));
                if (s == null) return;
                String what = t.getString("what");
                if (what.equals("fell")) fell(s, t);
                else if (what.equals("frozen")) s.freeze(t.getFloat("for"));
                else if (what.equals("glint")) {
                    s.glint();
                    Noises.at("foe.glint", s.x, s.y + 1, s.z, 1.2f, 1);
                    net.minecraft.entity.player.EntityPlayer p = Minecraft.getMinecraft().thePlayer;
                    if (com.hoard.game.client.ui.Choices.warned && p != null && p.getDistanceSq(s.x, s.y, s.z) < 400) {
                        float way = (float) net.minecraft.util.MathHelper.wrapAngleTo180_double(Math.toDegrees(Math.atan2(p.posX - s.x, s.z - p.posZ)) - p.rotationYaw);
                        // What is before our eyes wears its own star.
                        if (Math.abs(way) > 40) com.hoard.game.client.ui.Glass.warn(way);
                    }
                } else if (what.equals("buffet")) {
                    s.buffet(t.getFloat("reach"));
                } else if (what.equals("tight")) {
                    s.bound().tight(t.getInteger("chain"));
                } else if (what.equals("pin")) {
                    s.bound().pin(s);
                } else if (what.equals("loosed")) {
                    s.bound().loosed(s);
                } else if (what.equals("gives")) {
                    s.bound().gives(s, t.getInteger("chain"));
                } else if (what.equals("part")) {
                    Noises.at("break", s.x, s.y + 3, s.z, 1.4f, .8f);
                    s.partOff(t.getString("part"), new double[]{t.getFloat("wx"), 3, t.getFloat("wz")});
                    Feel.stop(.12f);
                    Feel.rattle(.5f);
                } else if (what.equals("slain")) {
                    // The whole of it stops, so that nobody can be in any doubt which blow that was.
                    Feel.stop(.22f);
                    Feel.slow(.22f, 1.3f, 1.1f);
                    Feel.rattle(.8f);
                    Feel.flash(1, .95f, .8f, .5f, .5f);
                    Music.duck(3.5, .15);
                    Noises.at("kill", s.x, s.y + 2, s.z, 2, .6f);
                } else if (what.equals("lord")) {
                    if (t.getString("how").equals("wakes")) com.hoard.game.client.tale.Greeting.of(s.foe.kind.id);
                    if (t.getString("how").equals("yields")) {
                        Feel.stop(.18f);
                        Feel.slow(.3f, 1, .9f);
                        Feel.rattle(.5f);
                        Music.duck(4, .1);
                    }
                } else if (Halls.hears(s, what, t) || Duels.hears(s, what, t)) {
                    return;
                } else if (what.equals("ending")) {
                    s.end(t.getDouble("px"), t.getDouble("pz"));
                } else if (what.equals("broke")) {
                    s.broke();
                    Noises.at("break", s.x, s.y + 1, s.z, 1, 1);
                }
            }
        });
        Wire.onClient("noise", new Wire.ToClient() {
            @Override
            public void got(NBTTagCompound t) {
                Noises.at(t.getString("n"), t.getFloat("x"), t.getFloat("y"), t.getFloat("z"), t.getFloat("v"), t.getFloat("p"));
            }
        });
        Flying.register();
        Homecoming.register();
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(new Cast());
    }

    /** Nobody walks through a dragon. After we have moved and not before, so that the picture goes smoothly from where we were to where we are. */
    @net.minecraftforge.fml.common.eventhandler.SubscribeEvent
    public void tick(net.minecraftforge.fml.common.gameevent.TickEvent.ClientTickEvent e) {
        Minecraft mc = Minecraft.getMinecraft();
        if (e.phase != net.minecraftforge.fml.common.gameevent.TickEvent.Phase.END || mc.thePlayer == null || mc.isGamePaused() || mc.theWorld != world) return;
        for (Seen s : SEEN.values()) s.push(mc.thePlayer);
    }

    static java.util.Collection<Seen> all() {
        return SEEN.values();
    }

    static Seen seen(EntityFoe e) {
        return SEEN.get(e.getEntityId());
    }

    private static void fell(Seen s, NBTTagCompound t) {
        double[] way = {t.getFloat("wx"), t.getFloat("wy"), t.getFloat("wz")}, hit = t.hasKey("ax") ? new double[]{t.getDouble("ax"), t.getDouble("ay"), t.getDouble("az")} : null;
        SEEN.remove(s.foe.getEntityId());
        // Minecraft may still have it for a tick or two, and would have it stand up again.
        s.foe.isDead = true;
        if (s.foe.kind.id.equals("siege ladder")) Onslaught.topples(s);
        else if (!Falls.begin(s, t, way)) Bits.burst(s.actor, way, hit, s.foe.kind.made, s.foe.kind.boss ? 14 : 7);
        // Crumbs of whatever it was painted with.
        int[] paint = s.pose.model.picture;
        for (int i = 0, n = (t.getBoolean("heavy") ? 26 : 16) + s.foe.kind.weight * 6; i < n && paint != null; i++) {
            int c = 0;
            for (int k = 0; k < 12 && c >>> 24 != 255; k++) c = paint[Dust.R.nextInt(paint.length)];
            if (c >>> 24 != 255) continue;
            double w = s.foe.width * .4;
            Dust.chip(s.x + Dust.off(w), s.y + s.foe.height * (.3 + Dust.R.nextDouble() * .6), s.z + Dust.off(w), way[0] * (.3 + Dust.R.nextDouble() * .8) + Dust.off(2.4), 1.5 + Dust.R.nextDouble() * 4,
                    way[2] * (.3 + Dust.R.nextDouble() * .8) + Dust.off(2.4), Dust.R.nextInt(3) == 0 ? .125 : .0625, c & 0xFFFFFF, 0, 1.6);
        }
        Dust.puff(s.x, s.y, s.z, .9 + s.foe.width * .5, Dust.ground(s.x, s.y, s.z));
        // One of our own is heard from as far as a bow reaches.
        Entity me = Minecraft.getMinecraft().thePlayer;
        if (me != null && t.hasKey("who") && t.getInteger("who") == me.getEntityId()) Noises.near("kill", (float) Math.max(.35, 1 - me.getDistance(s.x, s.y, s.z) / 40), 1);
        else Noises.at("kill", s.x, s.y + 1, s.z, 1, 1);
    }

    private static void clear(World w) {
        world = w;
        SEEN.clear();
        Bits.clear();
        Falls.clear();
        Dust.clear();
        Flying.clear();
        Halls.clear();
        Halds.forget();
        Bound.forget();
        Onslaught.clear();
        Homecoming.clear();
        Pup.I.clear();
        Sunward.I.clear();
        if (theme != null) Music.boss(theme = null);
        clock = newest = -1;
        last = -1;
        Homecoming.again(w);
    }

    static void fill(Stage s, World w, float partial) {
        if (w != world) clear(w);
        // Slow time makes this small, and a day that starts again would make it less than nothing.
        float dt = last < 0 ? 0 : Math.max(0, Math.min(.5f, s.time - last));
        last = s.time;
        hear();
        if (newest >= 0) {
            clock += dt * 20;
            double off = newest - 1.15 - clock;
            if (Math.abs(off) > 6) clock = newest - 1.15;
            else clock += off * Math.min(1, dt * 2.2);
            clock = Math.min(clock, newest + .2);
        }
        for (Iterator<Seen> i = SEEN.values().iterator(); i.hasNext(); ) {
            Seen o = i.next();
            if (o.foe.isDead || w.getEntityByID(o.foe.getEntityId()) != o.foe) {
                // It is told of its death in the same breath as it is taken away; give that a moment to arrive.
                if (o.gone++ > 4) i.remove();
                else s.actors.add(o.actor);
                continue;
            }
            if (!o.ready()) continue;
            double dx = o.foe.posX - s.x, dz = o.foe.posZ - s.z;
            o.show(s, clock, dt, (float) Math.sqrt(dx * dx + dz * dz));
        }
        danger(s);
        Falls.set(s, dt);
        Bits.set(s, dt);
        Flying.set(s, dt, clock);
        Halls.set(s, dt);
        Halds.left(s);
        Bound.left(s);
        Dust.set(s, dt);
        Homecoming.set(s, dt);
    }

    /** How much trouble we are in, for the music. */
    private static void danger(Stage s) {
        float much = 0;
        String boss = null;
        for (Seen o : SEEN.values()) {
            double dx = o.x - s.x, dz = o.z - s.z;
            if (o.ready() && (o.foe.kind.way == com.hoard.rpg.Foe.Way.DRAGON || com.hoard.rpg.Lord.of(o.foe.kind.id) != null && dx * dx + dz * dz < 48 * 48) && o.now().alert > .9f && o.now().dying < 0) boss = o.foe.kind.id;
            if (o.ready() && o.now().alert > .9f && dx * dx + dz * dz < 32 * 32) much += o.foe.kind.boss ? .7f : .12f + o.foe.kind.weight * .06f;
        }
        if (boss == null ? theme != null : !boss.equals(theme)) Music.boss(theme = boss);
        Music.fight(much == 0 ? 0 : Math.min(1, .28f + much));
    }

    private static void hear() {
        Told.News n;
        while ((n = Told.NEWS.poll()) != null) {
            if (n.tick < newest) SEEN.clear();
            newest = n.tick;
            for (int i = 0; i < n.who.length; i++) {
                Seen o = SEEN.get(n.who[i]);
                if (o == null) {
                    Entity e = Minecraft.getMinecraft().theWorld.getEntityByID(n.who[i]);
                    if (!(e instanceof EntityFoe) || e.isDead) continue;
                    SEEN.put(n.who[i], o = new Seen((EntityFoe) e));
                }
                o.told(n.how[i]);
            }
            Flying.told(n);
        }
    }
}
