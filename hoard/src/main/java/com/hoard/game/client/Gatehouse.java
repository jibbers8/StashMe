package com.hoard.game.client;

import com.hoard.engine.cast.KilnBars;
import com.hoard.engine.cast.Motion;
import com.hoard.engine.cast.Role;
import com.hoard.engine.cast.Roles;
import com.hoard.engine.gl.Stage;
import com.hoard.engine.land.Places;
import com.hoard.engine.model.Pose;
import com.hoard.game.Hoard;
import com.hoard.game.client.tale.Ours;
import com.hoard.game.world.HoardWorld;
import com.hoard.rpg.Bars;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/** The iron in the way into Kilnhall, as one sees it, and as one stands before it. */
final class Gatehouse implements Eyes.Prop {
    private static final Gatehouse I = new Gatehouse();
    /** How far it goes up. Its feet stay in sight. */
    private static final double LIFT = 5.2;
    private World world;
    private Stage.Actor bars;
    /** 0 down, 1 up. */
    private double up = -1, lastX, lastZ;
    private float shaken, clank;
    private boolean goes;

    private Gatehouse() {
    }

    static void register() {
        Eyes.PROPS.add(I);
        FMLCommonHandler.instance().bus().register(I);
    }

    private static boolean down(EntityPlayerSP p) {
        // Before anything has come from the server we do not know how the story stands.
        return Ours.TALE.step("road") != 0 && Bars.down(Ours.TALE) && !Bars.behind(p.posX, p.posZ);
    }

    @SubscribeEvent
    public void walk(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof EntityPlayerSP) || !HoardWorld.is(e.player.worldObj)) return;
        EntityPlayerSP p = (EntityPlayerSP) e.player;
        if (Math.abs(p.posX - lastX) + Math.abs(p.posZ - lastZ) < 6 && p.posY > 165 && p.posY < 186 && down(p) && up < .5) {
            double z = Bars.hold(p.posX, lastZ, p.posZ);
            if (z != p.posZ) {
                boolean stood = p.onGround;
                p.setPosition(p.posX, p.posY, z);
                p.onGround = stood;
                if (p.motionZ < 0) {
                    if (p.motionZ < -.08 && clank <= 0) {
                        Noises.at("chain.rattle", Bars.X, p.posY + 2, Bars.Z, .8f, 1.1f);
                        shaken = 1;
                        clank = 3;
                    }
                    p.motionZ = 0;
                }
            }
        }
        lastX = p.posX;
        lastZ = p.posZ;
    }

    @Override
    public void set(Stage s, float partial) {
        Minecraft mc = Minecraft.getMinecraft();
        EntityPlayerSP p = mc.thePlayer;
        if (p == null || Hoard.places() == null || !HoardWorld.is(mc.theWorld)) return;
        if (mc.theWorld != world) {
            world = mc.theWorld;
            up = -1;
        }
        Places.Place door = Hoard.places().one("door forge");
        if (door == null || Math.abs(s.x - Bars.X) > 130 || Math.abs(s.z - Bars.Z) > 130) {
            up = -1;
            return;
        }
        float dt = Feel.dt;
        double to = down(p) ? 0 : 1, was = up;
        // Nobody has seen it move who has only just come.
        up = up < 0 ? to : to > up ? Math.min(to, up + dt * .34) : Math.max(to, up - dt * .5);
        if (up != was && was >= 0) {
            if (!goes) Noises.at("chain.drag", Bars.X, door.y + 4, Bars.Z, 2, .8f);
            goes = true;
        } else if (goes) {
            goes = false;
            Noises.at(up > .5 ? "chain.taut" : "land", Bars.X, door.y + 3, Bars.Z, 1.6f, .8f);
        }
        clank = Math.max(0, clank - dt);
        shaken = Math.max(0, shaken - dt * 2.4f);
        if (bars == null) {
            Role r = Roles.of("kiln bars");
            Pose pose = new Pose(r.model());
            r.pose(pose, new Motion());
            bars = new Stage.Actor(pose);
            bars.scale = KilnBars.SCALE;
        }
        double k = up * up * (3 - 2 * up), rock = Math.sin(shaken * 40) * shaken * .05 + (goes ? Math.sin(s.time * 50) * .015 : 0);
        s.actors.add(bars.at(Bars.X, door.y + k * LIFT, Bars.Z + rock, 0));
    }
}
