package com.riftfall.client;

import com.riftfall.Riftfall;
import com.riftfall.block.BlockFurniture;
import com.riftfall.client.Scenery.Mark;
import com.riftfall.client.Scenery.Patch;
import com.riftfall.core.Furniture;

import net.minecraft.block.material.Material;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import org.lwjgl.opengl.GL11;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/**
 * Whatever still lives down here, and the air it moves in. All of it is only on this client and none of it can be touched.
 * It works from what {@link Scenery} has found nearby, so it costs nothing where there is nothing.
 */
public final class Ambience {
    static final Ambience INSTANCE = new Ambience();
    private static final ResourceLocation SHEET = new ResourceLocation(Riftfall.ID, "textures/environment/life.png");
    private static final int BIRDS = 14, RUNNERS = 9, FISH = 6, DROPS = 24, MOTHS = 18, MIST = 22, HALOS = 48;
    private static final int FULL = 15 << 20 | 15 << 4;
    private static final double RANGE = 26;

    private static class Beast {
        double x, y, z, px, py, pz, vx, vy, vz;
        float yaw, was;
        int age, life;

        void keep() {
            px = x;
            py = y;
            pz = z;
            was = yaw;
            age++;
        }
    }

    private static final class Bird extends Beast {
        BlockPos home;
        /** Ticks left in the air. On its perch at 0. */
        int air, peck;
        boolean pale;
    }

    private static final class Runner extends Beast {
        int way;
        boolean beetle;
    }

    /** Daylight through a hole in a roof. */
    private static final class Shaft {
        double x, y, z, radius, dx, dy = 24, dz;
    }

    private final List<Bird> birds = new ArrayList<Bird>();
    private final List<Runner> runners = new ArrayList<Runner>();
    private final List<Beast> fish = new ArrayList<Beast>(), drops = new ArrayList<Beast>(), rings = new ArrayList<Beast>(), embers = new ArrayList<Beast>();
    private final List<Shaft> shafts = new ArrayList<Shaft>();
    /** Glows and shafts of the living city, which knows where its own are. */
    private final List<double[]> glows = new ArrayList<double[]>(), days = new ArrayList<double[]>();
    private final List<BlockPos> flames = new ArrayList<BlockPos>(), water = new ArrayList<BlockPos>(), molten = new ArrayList<BlockPos>(), nests = new ArrayList<BlockPos>(), furnaces = new ArrayList<BlockPos>(), timbers = new ArrayList<BlockPos>();
    private final Random rand = new Random();
    private int nextSound = 100, nextToll = 500, nextRoar;

    private Ambience() {}

    private void clear() {
        birds.clear();
        runners.clear();
        fish.clear();
        drops.clear();
        rings.clear();
        embers.clear();
        shafts.clear();
        glows.clear();
        flames.clear();
        water.clear();
    }

    // ---- living

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent e) {
        Minecraft mc = Minecraft.getMinecraft();
        if (e.phase != TickEvent.Phase.END || mc.isGamePaused()) return;
        if (!Scenery.here(mc)) {
            clear();
            return;
        }
        if (com.riftfall.client.living.Living.here()) {
            clear();
            days.clear();
            com.riftfall.client.living.Living.INSTANCE.shining(mc.thePlayer.posX, mc.thePlayer.posZ, glows, days);
            for (double[] d : days) {
                Shaft s = new Shaft();
                s.x = d[0];
                s.y = d[1];
                s.z = d[2];
                s.radius = d[3];
                s.dx = d[4];
                s.dy = d[5];
                s.dz = d[6];
                shafts.add(s);
            }
            return;
        }
        World w = mc.theWorld;
        double x = mc.thePlayer.posX, y = mc.thePlayer.posY, z = mc.thePlayer.posZ;
        int act = ClientState.state == null ? 0 : ClientState.state.act % 3;
        if (ClientState.tick % 20 == 0) gather(x, y, z, act);
        List<Entity> all = mc.theWorld.loadedEntityList;
        birds(w, all, x, y, z);
        runners(w, x, y, z, act);
        fish(w);
        drops(w, x, z, act);
        embers();
        for (int i = rings.size() - 1; i >= 0; i--) if (++rings.get(i).age > 26) rings.remove(i);
        sounds(w, x, y, z, act);
        MovingObjectPosition at = mc.objectMouseOver;
        if (ClientState.tick % 10 == 0 && at != null && at.typeOfHit == MovingObjectPosition.MovingObjectType.BLOCK && BlockFurniture.type(w.getBlockState(at.getBlockPos())) == Furniture.SALLY)
            mc.ingameGUI.setRecordPlaying("Right-click to pull the cord. It stuns whatever is near.", false);
    }

    private void near(List<BlockPos> to, Mark m, double x, double y, double z, double range, int most) {
        to.clear();
        int n = 0;
        for (Patch p : Scenery.near())
            for (BlockPos b : p.of(m)) {
                double dx = b.getX() - x, dy = b.getY() - y, dz = b.getZ() - z;
                if (dx * dx + dy * dy + dz * dz > range * range) continue;
                // A fair draw, so that a full list is not all from one side.
                n++;
                if (to.size() < most) to.add(b);
                else {
                    int k = rand.nextInt(n);
                    if (k < most) to.set(k, b);
                }
            }
    }

    private void gather(double x, double y, double z, int act) {
        near(flames, Mark.FLAME, x, y, z, RANGE, HALOS);
        near(water, Mark.WATER, x, y, z, 22, 80);
        near(molten, Mark.MOLTEN, x, y, z, 24, 60);
        near(nests, Mark.NEST, x, y, z, 30, 12);
        near(furnaces, Mark.FURNACE, x, y, z, 18, 8);
        near(timbers, Mark.TIMBER, x, y, z, 20, 16);
        shafts.clear();
        if (act == 2) return;
        Set<BlockPos> left = new HashSet<BlockPos>();
        for (Patch p : Scenery.near()) left.addAll(p.of(Mark.DAYLIGHT));
        while (!left.isEmpty() && shafts.size() < 8) {
            BlockPos first = left.iterator().next();
            left.remove(first);
            Deque<BlockPos> open = new ArrayDeque<BlockPos>();
            open.add(first);
            double sx = 0, sz = 0, low = 999;
            int n = 0;
            while (!open.isEmpty()) {
                BlockPos b = open.poll();
                n++;
                sx += b.getX() + .5;
                sz += b.getZ() + .5;
                low = Math.min(low, b.getY());
                // Neighbouring columns can end at different heights: a slope of rubble, or a bell.
                for (int d = 0; d < 4; d++) for (int k = -4; k <= 4; k++) {
                    BlockPos o = new BlockPos(b.getX() + (d == 1 ? 1 : d == 3 ? -1 : 0), b.getY() + k, b.getZ() + (d == 0 ? -1 : d == 2 ? 1 : 0));
                    if (left.remove(o)) open.add(o);
                }
            }
            if (n < 4 || n > 180) continue;
            Shaft s = new Shaft();
            s.x = sx / n;
            s.z = sz / n;
            s.y = low;
            s.radius = Math.sqrt(n / Math.PI);
            shafts.add(s);
        }
    }

    /** Whether the nest a bird belongs to is still there. A floor can be replaced under it. */
    private boolean roosts(BlockPos home) {
        for (BlockPos n : nests) if (Math.abs(home.getX() - n.getX()) <= 2 && Math.abs(home.getZ() - n.getZ()) <= 2) return true;
        return false;
    }

    private void birds(World w, List<Entity> all, double x, double y, double z) {
        for (int i = birds.size() - 1; i >= 0; i--) {
            Bird b = birds.get(i);
            b.keep();
            double dx = b.x - x, dz = b.z - z;
            if (dx * dx + dz * dz > 46 * 46 || b.age % 40 == 39 && !roosts(b.home)) {
                birds.remove(i);
                continue;
            }
            if (b.air == 0) {
                if (b.peck > 0) b.peck--;
                else if (rand.nextInt(70) == 0) b.peck = 12;
                if (rand.nextInt(90) == 0) b.yaw += (rand.nextFloat() - .5f) * 140;
                if (rand.nextInt(900) == 0) w.playSound(b.x, b.y, b.z, Riftfall.ID + ":pigeon", .35f, .9f + rand.nextFloat() * .2f, false);
                if (b.age % 3 != 0) continue;
                for (int k = 0; k < all.size(); k++) {
                    Entity e = all.get(k);
                    if (!(e instanceof EntityLivingBase)) continue;
                    double ex = b.x - e.posX, ey = b.y - e.posY, ez = b.z - e.posZ, d = ex * ex + ey * ey + ez * ez;
                    double speed = Math.abs(e.posX - e.lastTickPosX) + Math.abs(e.posZ - e.lastTickPosZ);
                    if (d > (speed > .15 ? 36 : 6)) continue;
                    startle(w, b, ex, ez);
                    // One goes, they all go.
                    for (Bird o : birds) if (o.air == 0 && Math.abs(o.x - b.x) + Math.abs(o.z - b.z) < 7) startle(w, o, ex, ez);
                    break;
                }
                continue;
            }
            b.air--;
            if (b.air > 60) {
                b.vy += (.13 - b.vy) * .1;
                double turn = Math.sin(b.age * .06 + b.home.getX()) * .05, c = Math.cos(turn), s = Math.sin(turn), vx = b.vx * c - b.vz * s;
                b.vz = b.vx * s + b.vz * c;
                b.vx = vx;
            } else {
                double hx = b.home.getX() + .5 - b.x, hy = b.home.getY() + .15 - b.y, hz = b.home.getZ() + .5 - b.z, d = Math.sqrt(hx * hx + hy * hy + hz * hz);
                if (d < .35) {
                    b.air = 0;
                    b.x = b.home.getX() + .5;
                    b.y = b.home.getY() + .15;
                    b.z = b.home.getZ() + .5;
                    b.vx = b.vy = b.vz = 0;
                    continue;
                }
                double speed = Math.min(.26, .06 + d * .05);
                b.vx += (hx / d * speed - b.vx) * .14;
                b.vy += (hy / d * speed - b.vy) * .14;
                b.vz += (hz / d * speed - b.vz) * .14;
                if (b.air == 1) b.air = 2;
            }
            // They know this place well enough not to hit it, but they do go round what they can.
            BlockPos ahead = new BlockPos(b.x + b.vx * 4, b.y + b.vy * 4, b.z + b.vz * 4);
            if (b.air > 60 && w.getBlockState(ahead).getBlock().getMaterial().blocksMovement()) {
                b.vx *= -.6;
                b.vz *= -.6;
                b.vy = w.getBlockState(new BlockPos(b.x, b.y + 1.5, b.z)).getBlock().getMaterial().blocksMovement() ? -.04 : .1;
            }
            b.x += b.vx;
            b.y += b.vy;
            b.z += b.vz;
            b.yaw = (float) Math.toDegrees(Math.atan2(-b.vx, b.vz));
        }
        if (birds.size() < BIRDS && !nests.isEmpty() && ClientState.tick % 10 == 0) {
            BlockPos n = nests.get(rand.nextInt(nests.size()));
            int there = 0;
            for (Bird b : birds) if (Math.abs(b.home.getX() - n.getX()) + Math.abs(b.home.getZ() - n.getZ()) <= 2) there++;
            if (there >= 3) return;
            BlockPos p = there == 0 ? n : n.add(rand.nextInt(3) - 1, 0, rand.nextInt(3) - 1);
            // Beside the nest only if there is something to stand on.
            if (there > 0 && (w.getBlockState(p.down()).getBlock().getMaterial().blocksMovement() ? w.getBlockState(p).getBlock().getMaterial() != Material.air : true)) return;
            Bird b = new Bird();
            b.home = p;
            b.x = b.px = p.getX() + .5;
            b.y = b.py = p.getY() + .15;
            b.z = b.pz = p.getZ() + .5;
            b.yaw = b.was = rand.nextInt(360);
            b.pale = rand.nextInt(5) == 0;
            birds.add(b);
        }
    }

    private void startle(World w, Bird b, double ex, double ez) {
        double d = Math.sqrt(ex * ex + ez * ez) + .1;
        b.air = 110 + rand.nextInt(90);
        b.vx = ex / d * .17 + (rand.nextDouble() - .5) * .16;
        b.vz = ez / d * .17 + (rand.nextDouble() - .5) * .16;
        b.vy = .16;
        w.playSound(b.x, b.y, b.z, Riftfall.ID + ":flutter", .5f, .9f + rand.nextFloat() * .3f, false);
    }

    /** Rats along the foot of a wall, and beetles anywhere there is a crack to come out of. */
    private void runners(World w, double x, double y, double z, int act) {
        for (int i = runners.size() - 1; i >= 0; i--) {
            Runner r = runners.get(i);
            r.keep();
            EnumFacing f = EnumFacing.getHorizontal(r.way);
            double speed = r.beetle ? .035 : Math.sin(r.age * .13) > -.55 ? .2 : 0;
            r.x += f.getFrontOffsetX() * speed;
            r.z += f.getFrontOffsetZ() * speed;
            r.yaw = r.way * 90 + (float) Math.sin(r.age * .7) * (r.beetle ? 14 : 5);
            BlockPos at = new BlockPos(r.x + f.getFrontOffsetX() * .3, r.y + .1, r.z + f.getFrontOffsetZ() * .3);
            if (r.age > r.life || w.getBlockState(at).getBlock().getMaterial() != Material.air || !w.getBlockState(at.down()).getBlock().isFullCube()) runners.remove(i);
        }
        if (act == 2 || runners.size() >= RUNNERS || rand.nextInt(14) > 0) return;
        BlockPos p = new BlockPos(x + rand.nextGaussian() * 9, y + rand.nextInt(5) - 2, z + rand.nextGaussian() * 9);
        if (p.distanceSq(x, y, z) < 9 || w.getBlockState(p).getBlock().getMaterial() != Material.air || !w.getBlockState(p.down()).getBlock().isFullCube()) return;
        for (EnumFacing f : EnumFacing.HORIZONTALS) {
            if (!w.getBlockState(p.offset(f)).getBlock().isFullCube()) continue;
            boolean beetle = rand.nextInt(3) == 0;
            for (int i = 0; i < (beetle ? 3 : 1); i++) {
                Runner r = new Runner();
                r.beetle = beetle;
                r.way = (rand.nextBoolean() ? f.rotateY() : f.rotateYCCW()).getHorizontalIndex();
                r.life = beetle ? 120 : 90;
                r.x = r.px = p.getX() + .5 + f.getFrontOffsetX() * .34 + (beetle ? (rand.nextDouble() - .5) * .5 : 0);
                r.y = r.py = p.getY();
                r.z = r.pz = p.getZ() + .5 + f.getFrontOffsetZ() * .34 + (beetle ? (rand.nextDouble() - .5) * .5 : 0);
                r.yaw = r.was = r.way * 90;
                runners.add(r);
            }
            if (!beetle && rand.nextInt(4) == 0) w.playSound(p.getX(), p.getY(), p.getZ(), Riftfall.ID + ":rat", .3f, .9f + rand.nextFloat() * .3f, false);
            return;
        }
    }

    private void fish(World w) {
        for (int i = fish.size() - 1; i >= 0; i--) {
            Beast f = fish.get(i);
            f.keep();
            f.yaw += (float) Math.sin(f.age * .05 + f.life) * 2.2f;
            double a = Math.toRadians(f.yaw), nx = f.x - Math.sin(a) * .035, nz = f.z + Math.cos(a) * .035;
            if (w.getBlockState(new BlockPos(nx, f.y - .5, nz)).getBlock() == Riftfall.deep) {
                f.x = nx;
                f.z = nz;
            } else f.yaw += 24;
            if (f.age > f.life) fish.remove(i);
        }
        if (fish.size() >= FISH || water.isEmpty() || rand.nextInt(12) > 0) return;
        BlockPos b = water.get(rand.nextInt(water.size()));
        if (w.getBlockState(b).getBlock() != Riftfall.deep) return;
        Beast f = new Beast();
        f.x = f.px = b.getX() + .5;
        f.y = f.py = b.getY() + .885;
        f.z = f.pz = b.getZ() + .5;
        f.yaw = f.was = rand.nextInt(360);
        f.life = 300 + rand.nextInt(300);
        fish.add(f);
    }

    private void drops(World w, double x, double z, int act) {
        for (int i = drops.size() - 1; i >= 0; i--) {
            Beast d = drops.get(i);
            d.keep();
            d.vy -= .03;
            d.y += d.vy;
            // Where it lands was worked out when it let go.
            if (d.y > d.vx) continue;
            drops.remove(i);
            if (d.vz > 0) {
                Beast r = new Beast();
                r.x = d.x;
                r.y = d.vx + .012;
                r.z = d.z;
                rings.add(r);
            }
            w.playSound(d.x, d.y, d.z, Riftfall.ID + ":drip", d.vz > 0 ? .5f : .25f, .8f + rand.nextFloat() * .5f, false);
        }
        if (act == 1 || drops.size() >= DROPS || rand.nextInt(5) > 0) return;
        BlockPos b;
        boolean wet = !water.isEmpty() && rand.nextInt(4) > 0;
        if (wet) b = water.get(rand.nextInt(water.size()));
        else {
            b = new BlockPos(x + rand.nextGaussian() * 8, 70, z + rand.nextGaussian() * 8);
            while (b.getY() > 56 && !w.getBlockState(b.down()).getBlock().getMaterial().blocksMovement()) b = b.down();
        }
        double floor = wet ? b.getY() + (w.getBlockState(b).getBlock() == Riftfall.deep ? .875 : .125) : b.getY();
        BlockPos up = b.up();
        int n = 0;
        while (n++ < 18 && !w.getBlockState(up).getBlock().getMaterial().blocksMovement()) up = up.up();
        if (n >= 18 || n < 3) return;
        Beast d = new Beast();
        d.x = d.px = b.getX() + rand.nextDouble();
        d.z = d.pz = b.getZ() + rand.nextDouble();
        d.y = d.py = up.getY() - .05;
        d.vx = floor;
        d.vz = wet ? 1 : 0;
        drops.add(d);
    }

    private void embers() {
        for (int i = embers.size() - 1; i >= 0; i--) {
            Beast b = embers.get(i);
            b.keep();
            b.vx += (rand.nextDouble() - .5) * .006;
            b.vz += (rand.nextDouble() - .5) * .006;
            b.x += b.vx;
            b.y += b.vy;
            b.z += b.vz;
            if (b.age > b.life) embers.remove(i);
        }
        for (int k = 0; k < 2 && embers.size() < 70; k++) {
            BlockPos b;
            if (!molten.isEmpty() && rand.nextInt(3) > 0) b = molten.get(rand.nextInt(molten.size()));
            else if (!furnaces.isEmpty()) b = furnaces.get(rand.nextInt(furnaces.size()));
            else return;
            Beast s = new Beast();
            s.x = s.px = b.getX() + rand.nextDouble();
            s.y = s.py = b.getY() + .9;
            s.z = s.pz = b.getZ() + rand.nextDouble();
            s.vy = .015 + rand.nextDouble() * .035;
            s.life = 40 + rand.nextInt(60);
            embers.add(s);
        }
    }

    /** Never a loop: single sounds, some way off, with silence between them. */
    private void sounds(World w, double x, double y, double z, int act) {
        if (--nextSound < 0) {
            nextSound = 90 + rand.nextInt(220);
            double a = rand.nextDouble() * Math.PI * 2, d = 8 + rand.nextInt(8), sx = x + Math.cos(a) * d, sz = z + Math.sin(a) * d;
            String s = act == 0 ? rand.nextInt(3) == 0 ? "groan" : "drip" : act == 1 ? rand.nextInt(3) == 0 ? "groan" : "clink" : rand.nextInt(3) == 0 ? "creak" : "wind";
            if (!timbers.isEmpty() && rand.nextInt(3) == 0) {
                BlockPos b = timbers.get(rand.nextInt(timbers.size()));
                sx = b.getX();
                sz = b.getZ();
                s = "creak";
            }
            w.playSound(sx, y + 4, sz, Riftfall.ID + ":" + s, s.equals("wind") ? .7f : .5f, .85f + rand.nextFloat() * .3f, false);
        }
        if (--nextToll < 0) {
            nextToll = 1100 + rand.nextInt(1400);
            double a = rand.nextDouble() * Math.PI * 2;
            w.playSound(x + Math.cos(a) * 14, y + 10, z + Math.sin(a) * 14, Riftfall.ID + ":fartoll", .8f, .9f + rand.nextFloat() * .15f, false);
        }
        if (--nextRoar < 0 && (!furnaces.isEmpty() || !molten.isEmpty())) {
            nextRoar = 70;
            BlockPos b = furnaces.isEmpty() ? molten.get(rand.nextInt(molten.size())) : furnaces.get(rand.nextInt(furnaces.size()));
            w.playSound(b.getX() + .5, b.getY() + .5, b.getZ() + .5, Riftfall.ID + ":roar", .45f, .9f + rand.nextFloat() * .15f, false);
        }
    }

    // ---- drawing. Everything is in one of three batches: solid, see-through and glowing.

    private static WorldRenderer out;
    private static double camX, camY, camZ, rightX, rightZ, upX, upY, upZ;
    private static int light;

    void draw(Minecraft mc, double cx, double cy, double cz, float t) {
        camX = cx;
        camY = cy;
        camZ = cz;
        double yaw = Math.toRadians(mc.getRenderManager().playerViewY), pitch = Math.toRadians(mc.getRenderManager().playerViewX);
        rightX = Math.cos(yaw);
        rightZ = Math.sin(yaw);
        upX = Math.sin(yaw) * Math.sin(pitch);
        upY = Math.cos(pitch);
        upZ = -Math.cos(yaw) * Math.sin(pitch);
        double eye = cy + mc.thePlayer.getEyeHeight(), now = ClientState.now();
        int act = ClientState.state == null ? 0 : ClientState.state.act % 3;
        mc.getTextureManager().bindTexture(SHEET);
        GlStateManager.disableCull();

        open();
        for (int i = 0; i < birds.size(); i++) bird(mc.theWorld, birds.get(i), t);
        for (int i = 0; i < runners.size(); i++) runner(mc.theWorld, runners.get(i), t);
        int moths = 0;
        for (int i = 0; i < flames.size() && moths < MOTHS && act != 1; i++) {
            BlockPos b = flames.get(i);
            int h = b.hashCode();
            if ((h & 3) == 0 || b.distanceSq(cx, cy, cz) > 200) continue;
            for (int k = 0; k <= (h >> 3 & 1); k++, moths++) moth(b, h + k * 77, now);
        }
        close();

        GlStateManager.enableBlend();
        GlStateManager.disableAlpha();
        GlStateManager.depthMask(false);
        GlStateManager.shadeModel(GL11.GL_SMOOTH);
        GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO);
        open();
        for (int i = 0; i < fish.size(); i++) shadow(fish.get(i), t);
        for (int i = 0; i < rings.size(); i++) ring(rings.get(i), t);
        light = FULL;
        for (int i = 0; i < drops.size(); i++) {
            Beast d = drops.get(i);
            double y = d.py + (d.y - d.py) * t;
            sprite(d.x, y, d.z, .02, .07, 56, 16, 64, 24, 0xB9D3CC, .6);
        }
        if (act == 0) for (int i = 0; i < water.size() && i < MIST; i++) {
            BlockPos b = water.get(i);
            int h = b.hashCode();
            double f = now * .006 + (h & 255) / 40.0, a = .10 * Math.sin((f % 1) * Math.PI);
            light = mc.theWorld.getCombinedLight(b.up(), 0);
            sprite(b.getX() + .5 + Math.sin(f) * 2, b.getY() + .75, b.getZ() + .5 + Math.cos(f * .8) * 2, 2.4, .9, 0, 0, 32, 32, 0xC4D6D2, a);
        }
        close();

        GlStateManager.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
        // Fog would add its own colour to things that are only light.
        GlStateManager.disableFog();
        open();
        light = FULL;
        for (int i = 0; i < flames.size(); i++) {
            BlockPos b = flames.get(i);
            double d = b.distanceSq(cx, cy, cz), a = (.13 + .02 * Math.sin(now * .4 + i * 2)) * Math.max(0, 1 - d / (RANGE * RANGE));
            sprite(b.getX() + .5, b.getY() + .75, b.getZ() + .5, 1.15, 1.15, 0, 0, 32, 32, 0xF2A85A, a);
        }
        for (int i = 0; i < glows.size(); i++) {
            double[] b = glows.get(i);
            double d = (b[0] - cx) * (b[0] - cx) + (b[1] - cy) * (b[1] - cy) + (b[2] - cz) * (b[2] - cz), a = (.15 + .02 * Math.sin(now * .09 + i * 2)) * Math.max(0, 1 - d / 1600);
            sprite(b[0], b[1], b[2], b[3], b[3], 0, 0, 32, 32, 0xF2A85A, b.length > 4 ? a * b[4] : a);
            if (b.length > 5) cone(b[0], b[1], b[2], b[5], a);
        }
        for (int i = 0; i < shafts.size(); i++) shaft(shafts.get(i), act, now, cx, eye, cz);
        for (int i = 0; i < embers.size(); i++) {
            Beast b = embers.get(i);
            double life = (b.age + t) / b.life, x = b.px + (b.x - b.px) * t, y = b.py + (b.y - b.py) * t, z = b.pz + (b.z - b.pz) * t;
            sprite(x, y, z, .035, .035, 56, 16, 64, 24, life < .4 ? 0xFFC868 : 0xE8641C, 1 - life);
        }
        close();
        GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO);
        GlStateManager.shadeModel(GL11.GL_FLAT);
        GlStateManager.enableCull();
    }

    private static void open() {
        out = Tessellator.getInstance().getWorldRenderer();
        out.begin(GL11.GL_QUADS, DefaultVertexFormats.BLOCK);
    }

    private static void close() {
        Tessellator.getInstance().draw();
        out = null;
    }

    private static void at(double x, double y, double z, double u, double v, int rgb, double shade, double alpha) {
        out.pos(x - camX, y - camY, z - camZ).color((int) ((rgb >> 16 & 255) * shade), (int) ((rgb >> 8 & 255) * shade), (int) ((rgb & 255) * shade), (int) (Math.max(0, Math.min(1, alpha)) * 255))
                .tex(u / 64, v / 64).lightmap(light >> 16 & 65535, light & 65535).endVertex();
    }

    /** Always turned to the eye. */
    private static void sprite(double x, double y, double z, double w, double h, int u0, int v0, int u1, int v1, int rgb, double alpha) {
        if (alpha < .004) return;
        double rx = rightX * w, rz = rightZ * w, ux = upX * h, uy = upY * h, uz = upZ * h;
        at(x - rx - ux, y - uy, z - rz - uz, u0, v1, rgb, 1, alpha);
        at(x + rx - ux, y - uy, z + rz - uz, u1, v1, rgb, 1, alpha);
        at(x + rx + ux, y + uy, z + rz + uz, u1, v0, rgb, 1, alpha);
        at(x - rx + ux, y + uy, z - rz + uz, u0, v0, rgb, 1, alpha);
    }

    /** A lamp in a dark room: what it throws down through the dust, and where that lands. */
    private static void cone(double x, double y, double z, double drop, double a) {
        double r = drop * .62, top = .3, foot = y - drop + .03;
        for (int i = 0; i < 2; i++) {
            double k = 1 - i * .4, rl = Math.max(.01, Math.sqrt(rightX * rightX + rightZ * rightZ)), rx = rightX / rl, rz = rightZ / rl;
            at(x - rx * r * k, foot, z - rz * r * k, 0, 63, 0xF2B468, 1, a * .15);
            at(x + rx * r * k, foot, z + rz * r * k, 31, 63, 0xF2B468, 1, a * .15);
            at(x + rx * top * k, y, z + rz * top * k, 31, 33, 0xF2B468, 1, a * 1.1);
            at(x - rx * top * k, y, z - rz * top * k, 0, 33, 0xF2B468, 1, a * 1.1);
        }
        double w = r * 1.5;
        at(x - w, foot, z - w, 0, 0, 0xE89A50, 1, a * 1.5);
        at(x - w, foot, z + w, 0, 32, 0xE89A50, 1, a * 1.5);
        at(x + w, foot, z + w, 32, 32, 0xE89A50, 1, a * 1.5);
        at(x + w, foot, z - w, 32, 0, 0xE89A50, 1, a * 1.5);
    }

    private static void shaft(Shaft s, int act, double now, double cx, double cy, double cz) {
        double dx = s.x - cx, dz = s.z - cz, d = Math.sqrt(dx * dx + dz * dz), top = s.y + s.dy;
        if (d > 40) return;
        // Across the line of sight, and across the light itself where that leans.
        double sx = s.dy * -dz + s.dz * (s.y - cy), sy = s.dz * -dx - s.dx * -dz, sz = s.dy * dx - s.dx * (s.y - cy), l = Math.max(.01, Math.sqrt(sx * sx + sy * sy + sz * sz));
        sx /= l;
        sy /= l;
        sz /= l;
        int rgb = act == 1 ? 0x9DA9B8 : 0x9CC4C6;
        // Standing in it, there is nothing to see but the dust.
        double a = .17 * Math.min(1, Math.max(0, d - s.radius * .6) / 4);
        for (int i = 0; i < 3; i++) {
            double w = s.radius * (1.25 - i * .32), lean = Math.sin(now * .004 + i * 2) * .25;
            double x = s.x + sx * lean, z = s.z + sz * lean;
            at(x - sx * w, s.y - sy * w, z - sz * w, 0, 63, rgb, 1, a * .35);
            at(x + sx * w, s.y + sy * w, z + sz * w, 31, 63, rgb, 1, a * .35);
            at(x + s.dx + sx * w * .8, top + sy * w * .8, z + s.dz + sz * w * .8, 31, 33, rgb, 1, a);
            at(x + s.dx - sx * w * .8, top - sy * w * .8, z + s.dz - sz * w * .8, 0, 33, rgb, 1, a);
        }
        Random r = new Random((long) (s.x * 31 + s.z * 17));
        for (int i = 0; i < 46; i++) {
            double q = r.nextDouble() * Math.PI * 2, k = Math.sqrt(r.nextDouble()) * s.radius, speed = .2 + r.nextDouble() * .5, y0 = r.nextDouble() * 11, turn = r.nextDouble() * 6;
            double y = (y0 - now * .008 * speed) % 11;
            if (y < 0) y += 11;
            sprite(s.x + s.dx * y / s.dy + Math.cos(q) * k + Math.sin(now * .01 * speed + turn) * .4, s.y + y, s.z + s.dz * y / s.dy + Math.sin(q) * k + Math.cos(now * .013 * speed + turn) * .4, .018, .018, 56, 16, 64, 24, rgb,
                    .75 * Math.max(0, .5 + .5 * Math.sin(now * .03 * speed + turn)));
        }
    }

    private static void moth(BlockPos b, int seed, double now) {
        double p = (seed & 1023) / 100.0, k = now * (.09 + (seed >> 4 & 7) * .006) + p;
        double r = .35 + .22 * Math.sin(k * .7), x = b.getX() + .5 + Math.cos(k * 1.7) * r, y = b.getY() + 1 + Math.sin(k * 2.3) * .28, z = b.getZ() + .5 + Math.sin(k * 1.3) * r;
        light = 13 << 20 | 13 << 4;
        double flap = Math.sin(now * 1.9 + p) * .055, a = k * 1.7, fx = -Math.sin(a) * .035, fz = Math.cos(a) * .035, sx = Math.cos(a) * .065, sz = Math.sin(a) * .065;
        for (int s = -1; s <= 1; s += 2) {
            at(x + fx, y, z + fz, 48, 16, 0xFFFFFF, 1, 1);
            at(x + sx * s + fx, y + flap, z + sz * s + fz, 56, 16, 0xFFFFFF, 1, 1);
            at(x + sx * s - fx, y + flap, z + sz * s - fz, 56, 24, 0xFFFFFF, 1, 1);
            at(x - fx, y, z - fz, 48, 24, 0xFFFFFF, 1, 1);
        }
    }

    private static void ring(Beast r, float t) {
        light = FULL;
        double f = (r.age + t) / 26, w = .08 + f * .55;
        for (int i = 0; i < 2; i++, w *= .55) {
            at(r.x - w, r.y, r.z - w, 32, 0, 0xB9D3CC, 1, (1 - f) * .5);
            at(r.x - w, r.y, r.z + w, 32, 16, 0xB9D3CC, 1, (1 - f) * .5);
            at(r.x + w, r.y, r.z + w, 48, 16, 0xB9D3CC, 1, (1 - f) * .5);
            at(r.x + w, r.y, r.z - w, 48, 0, 0xB9D3CC, 1, (1 - f) * .5);
        }
    }

    /** Seen from above, as a shape in dark water. */
    private static void shadow(Beast f, float t) {
        light = FULL;
        double fade = Math.min(1, Math.min(f.age, f.life - f.age) / 40.0), a = Math.toRadians(f.was + (f.yaw - f.was) * t), wag = Math.sin((f.age + t) * .35) * .12;
        double x = f.px + (f.x - f.px) * t, z = f.pz + (f.z - f.pz) * t, fx = -Math.sin(a) * .42, fz = Math.cos(a) * .42, sx = Math.cos(a) * .15, sz = Math.sin(a) * .15, tx = Math.cos(a) * wag, tz = Math.sin(a) * wag;
        at(x + fx - sx, f.y, z + fz - sz, 32, 16, 0xFFFFFF, 1, .6 * fade);
        at(x + fx + sx, f.y, z + fz + sz, 32, 24, 0xFFFFFF, 1, .6 * fade);
        at(x - fx + sx + tx, f.y, z - fz + sz + tz, 48, 24, 0xFFFFFF, 1, .6 * fade);
        at(x - fx - sx + tx, f.y, z - fz - sz + tz, 48, 16, 0xFFFFFF, 1, .6 * fade);
    }

    // Boxes turned about their own middle, in sixteenths.
    private static double ox, oy, oz, turnS, turnC;

    private static void box(double x, double y, double z, double dx, double dy, double dz, int rgb) {
        double[] lx = {x / 16, (x + dx) / 16}, ly = {y / 16, (y + dy) / 16}, lz = {z / 16, (z + dz) / 16};
        for (int f = 0; f < 6; f++)
            for (int i = 0; i < 4; i++) {
                int a = i == 1 || i == 2 ? 1 : 0, b = i > 1 ? 1 : 0;
                double px = f < 2 ? lx[f] : lx[a], py = f < 2 ? ly[b] : f < 4 ? ly[f - 2] : ly[b], pz = f < 2 ? lz[a] : f < 4 ? lz[b] : lz[f - 4];
                at(ox + px * turnC - pz * turnS, oy + py, oz + px * turnS + pz * turnC, 60, 20, rgb, f < 2 ? .7 : f == 2 ? .55 : f == 3 ? 1 : .84, 1);
            }
    }

    private static void stand(World w, Beast b, float t) {
        ox = b.px + (b.x - b.px) * t;
        oy = b.py + (b.y - b.py) * t;
        oz = b.pz + (b.z - b.pz) * t;
        float d = b.yaw - b.was;
        while (d > 180) d -= 360;
        while (d < -180) d += 360;
        double a = Math.toRadians(b.was + d * t);
        turnS = Math.sin(a);
        turnC = Math.cos(a);
        light = w.getCombinedLight(new BlockPos(ox, oy + .3, oz), 0);
    }

    private static void bird(World w, Bird b, float t) {
        stand(w, b, t);
        int body = b.pale ? 0xC9C4B4 : 0x5E666B, wing = b.pale ? 0xA49F90 : 0x7A8286, neck = b.pale ? 0xB9B09A : 0x3F5A50;
        double age = b.age + t;
        if (b.air > 0) {
            double flap = Math.sin(age * 1.3) * 3.2;
            box(-1.5, 1, -3, 3, 2.6, 6, body);
            box(-1.1, 2, 3, 2.2, 2.2, 2, neck);
            box(-1.6, 1.8, -5.6, 3.2, .6, 3, wing);
            for (int s = -1; s <= 1; s += 2) {
                // Two joints are enough for a wing at this size.
                box(s > 0 ? 1.5 : -4.5, 3 + Math.max(0, flap) * .3, -1.8, 3, .6, 3.8, wing);
                box(s > 0 ? 4.5 : -7.5, 3 + flap * .8, -2, 3, .6, 3.2, body);
            }
            return;
        }
        double dip = b.peck > 0 ? Math.abs(Math.sin(b.peck * .9)) * 2.6 : 0, bob = Math.sin(age * .12) * .15;
        box(-1.7, 1.2 + bob, -3, 3.4, 3, 5.4, body);
        box(-1.9, 2.4 + bob, -3.6, 3.8, 1.8, 4.4, wing);
        box(-1.2, 1.7 + bob, -5.6, 2.4, .7, 3, 0x3A4044);
        box(-1.1, 3.6 + bob - dip * .5, 1.4 + dip * .2, 2.2, 2.6, 2.2, neck);
        box(-1, 5.6 + bob - dip, 2 + dip * .5, 2, 1.8, 2.2, body);
        box(-.4, 5.9 + bob - dip, 4.2 + dip * .5, .8, .6, 1, 0x9B7B5A);
        box(-1.05, 6.4 + bob - dip, 3 + dip * .5, 2.1, .6, .6, 0xD08A3C);
        box(-1, 0, 0, .5, 1.4, .5, 0xA4584A);
        box(.5, 0, 0, .5, 1.4, .5, 0xA4584A);
    }

    private static void runner(World w, Runner r, float t) {
        stand(w, r, t);
        if (r.beetle) {
            box(-.55, .15, -.9, 1.1, .6, 1.8, 0x1B1712);
            box(-.35, .15, .9, .7, .4, .5, 0x2E251B);
            return;
        }
        double k = Math.sin((r.age + t) * 1.7) * .35;
        box(-1.2, .5 + Math.abs(k) * .4, -2.6, 2.4, 2, 5, 0x3A3029);
        box(-.9, .7, 2.2, 1.8, 1.5, 2, 0x453A31);
        box(-.4, .8, 4.2, .8, .7, .8, 0x8A6A5C);
        box(-1.3, 2, 2.4, .8, .9, .4, 0x7A5E52);
        box(.5, 2, 2.4, .8, .9, .4, 0x7A5E52);
        box(-.25 + k, .6, -5.4, .5, .5, 3, 0x7A5E52);
        box(-.25 - k, .5, -7.6, .4, .4, 2.4, 0x7A5E52);
    }
}
