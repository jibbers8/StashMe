package com.riftfall.client;

import com.riftfall.Riftfall;
import com.riftfall.block.BlockRift;

import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GLAllocation;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.client.resources.model.IBakedModel;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;

import org.lwjgl.opengl.GL11;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The Meter, which runs the shop, and whatever else in a room moves by itself: the Help Point's head, the Repair Stand's jaws, the
 * cuttings, the lid on the stairs and the locker that will not shut. The blocks only draw what holds still.
 */
final class Keeper {
    /** Joints are written in tools/riftart/fixtures.py, in sixteenths of a block from the block's corner. */
    static final String[] MODELS = {"part_meter_body", "part_meter_head", "part_meter_arm", "part_meter_ticket", "part_help_head", "part_vice_low", "part_vice_top",
            "part_cutting_a", "part_cutting_b", "part_cutting_c", "part_iris", "part_door"};
    private static final int BODY = 0, HEAD = 1, ARM = 2, TICKET = 3, HELP = 4, LOW = 5, TOP = 6, CUTTING = 7, IRIS = 10, DOOR = 11;
    private static final int FAR = 48;
    private static final int[] LISTS = new int[MODELS.length];
    /** Which way each head was last looking. */
    private static final Map<BlockPos, Float> LOOKING = new HashMap<BlockPos, Float>();
    private static float now, last;

    private Keeper() {}

    /** Resources were loaded again, so everything has to be drawn again from the new models. */
    static void bake(IBakedModel[] models) {
        for (int i = 0; i < models.length; i++) {
            if (LISTS[i] != 0) GLAllocation.deleteDisplayLists(LISTS[i]);
            LISTS[i] = 0;
            if (models[i] == null) continue;
            WorldRenderer w = Tessellator.getInstance().getWorldRenderer();
            w.begin(GL11.GL_QUADS, DefaultVertexFormats.ITEM);
            for (EnumFacing f : EnumFacing.values()) for (BakedQuad q : models[i].getFaceQuads(f)) w.addVertexData(q.getVertexData());
            for (BakedQuad q : models[i].getGeneralQuads()) w.addVertexData(q.getVertexData());
            LISTS[i] = GLAllocation.generateDisplayLists(1);
            GL11.glNewList(LISTS[i], GL11.GL_COMPILE);
            Tessellator.getInstance().draw();
            GL11.glEndList();
        }
    }

    static void draw(Minecraft mc, Collection<Scenery.Patch> near, double cx, double cy, double cz) {
        now = ClientState.now();
        float passed = Math.max(0, Math.min(4, now - last));
        last = now;
        if (LOOKING.size() > 64) LOOKING.clear();
        for (Scenery.Patch p : near) {
            for (BlockPos b : p.of(Scenery.Mark.FIXTURE)) if (b.distanceSq(cx, cy, cz) < FAR * FAR) fixture(mc, b, cx, cy, cz, passed);
            // The one who used to stand behind the counter has been replaced as well.
            for (BlockPos b : p.of(Scenery.Mark.KEEPER)) if (b.distanceSq(cx, cy, cz) < FAR * FAR) {
                at(mc, b, cx, cy, cz);
                turn(face(mc, b, passed, .04f));
                meter(b);
                GlStateManager.popMatrix();
            }
        }
        GlStateManager.resetColor();
        GlStateManager.color(1f, 1f, 1f, 1f);
    }

    private static void fixture(Minecraft mc, BlockPos b, double cx, double cy, double cz, float passed) {
        IBlockState s = mc.theWorld.getBlockState(b);
        if (s.getBlock() != Riftfall.block) return;
        BlockRift.Type t = s.getValue(BlockRift.TYPE);
        at(mc, b, cx, cy, cz);
        // No two of a kind keep time with each other.
        float own = (b.getX() * 7 + b.getZ() * 13) % 100;
        switch (t) {
            case SHOP:
                turn(face(mc, b, passed, .04f));
                meter(b);
                break;
            case MYSTERY: {
                turn(face(mc, b, passed, .14f));
                // Leans in, thinks better of it, and leans in again.
                float lean = (float) Math.sin((now + own) * .045) * 5 + (float) Math.sin((now + own) * .017) * 4;
                part(HELP, 0, 26, 0, 8, 0, 8, lean, 0, (float) Math.sin((now + own) * .031) * 7);
                break;
            }
            case FORGE: {
                turn(face(mc, b, passed, .03f));
                float c = (now + own) % 150, open = c < 24 ? 26 * Math.abs((float) Math.sin(c * Math.PI / 8)) : 9 + 5 * (float) Math.sin((now + own) * .06);
                part(LOW, 0, 13, 0, 8, 0, 8, 0, 0, 0);
                part(TOP, 0, 22, 0, 8, 0, 14, open, 0, 0);
                break;
            }
            case SHRINE:
                for (int i = 0; i < 3; i++) {
                    double k = now * .05 + own + i * 2.1;
                    part(CUTTING + i, -9 + i * 9, 13, 0, 8, 0, 8, (float) Math.sin(k) * 6, i == 1 ? (float) Math.sin(k * .4) * 40 : 0, (float) Math.cos(k * .8) * 7);
                }
                break;
            case PORTAL: {
                // Half shut, and breathing, until somebody comes close enough to be let in.
                double d = Math.sqrt(mc.thePlayer.getDistanceSqToCenter(b));
                float lean = 24 + 6 * (float) Math.sin((now + own) * .05) - (float) Math.max(0, Math.min(1, (9 - d) / 5)) * 72;
                for (int i = 0; i < 8; i++) {
                    GlStateManager.pushMatrix();
                    turn(i * 45);
                    part(IRIS, 0, 3, -17.5f, 8, 0, 8, lean + (i % 2) * 5, 0, 0);
                    GlStateManager.popMatrix();
                }
                break;
            }
            case CACHE:
                part(DOOR, 3.8f, 2.6f, 1, 0, 0, 0, 0, 34 + 16 * (float) Math.sin((now + own) * .035), 0);
                break;
            default:
        }
        GlStateManager.popMatrix();
    }

    /** An old parking meter in a council jacket. It has grown into the job, and into the ground. */
    private static void meter(BlockPos b) {
        float own = (b.getX() * 7 + b.getZ() * 13) % 100, breath = (float) Math.sin((now + own) * .06) * .4f;
        // Every so often it checks what it is owed.
        float c = (now + own) % 170, nod = c < 30 ? 20 * (float) Math.sin(c / 30 * Math.PI) : 3 * (float) Math.sin((now + own) * .025);
        part(BODY, 0, breath, 0, 8, 0, 8, 0, 0, 0);
        part(HEAD, 0, 28 + breath, 0, 8, 0, 8, -nod, (float) Math.sin((now + own) * .021) * 9, (float) Math.sin((now + own) * .033) * 5);
        for (int s = -1; s <= 1; s += 2) {
            float a = (s < 0 ? 34 : 9) + (float) Math.sin((now + own) * .05 + s) * 4;
            GlStateManager.pushMatrix();
            joint(s * 9.6f, 25 + breath - 16, 0, 8, 16, 8, a, 0, s * 5);
            GlStateManager.callList(LISTS[ARM]);
            if (s < 0) part(TICKET, 0, -2, 0, 8, 0, 8, -a + (float) Math.sin((now + own) * .09) * 6, 0, 0);
            GlStateManager.popMatrix();
        }
    }

    private static void at(Minecraft mc, BlockPos b, double cx, double cy, double cz) {
        int l = mc.theWorld.getCombinedLight(b.up(), 0);
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, l & 65535, l >> 16 & 65535);
        GlStateManager.pushMatrix();
        GlStateManager.translate(b.getX() - cx, b.getY() - cy, b.getZ() - cz);
    }

    private static void turn(float yaw) {
        GlStateManager.translate(.5f, 0, .5f);
        GlStateManager.rotate(yaw, 0f, 1f, 0f);
        GlStateManager.translate(-.5f, 0, -.5f);
    }

    /** Turns towards the player, a share of what is left each tick, so that nothing here ever seems to hurry. */
    private static float face(Minecraft mc, BlockPos b, float passed, float share) {
        double dx = mc.thePlayer.posX - b.getX() - .5, dz = mc.thePlayer.posZ - b.getZ() - .5;
        float want = (float) Math.toDegrees(Math.atan2(-dx, -dz));
        Float was = LOOKING.get(b);
        float yaw = was == null ? want : was, off = net.minecraft.util.MathHelper.wrapAngleTo180_float(want - yaw);
        yaw += off * (1 - (float) Math.pow(1 - share, passed));
        LOOKING.put(b, yaw);
        return yaw;
    }

    private static void part(int i, float x, float y, float z, float px, float py, float pz, float pitch, float yaw, float roll) {
        GlStateManager.pushMatrix();
        joint(x, y, z, px, py, pz, pitch, yaw, roll);
        GlStateManager.callList(LISTS[i]);
        GlStateManager.popMatrix();
    }

    /** Moves by (x, y, z) and turns about the joint at (px, py, pz), all in sixteenths. */
    private static void joint(float x, float y, float z, float px, float py, float pz, float pitch, float yaw, float roll) {
        GlStateManager.translate((x + px) / 16, (y + py) / 16, (z + pz) / 16);
        if (yaw != 0) GlStateManager.rotate(yaw, 0f, 1f, 0f);
        if (roll != 0) GlStateManager.rotate(roll, 0f, 0f, 1f);
        if (pitch != 0) GlStateManager.rotate(pitch, 1f, 0f, 0f);
        GlStateManager.translate(-px / 16, -py / 16, -pz / 16);
    }
}
