package com.hoard.game.client;

import com.hoard.engine.gl.Renderer;
import com.hoard.engine.gl.Stage;
import com.hoard.game.Hoard;
import com.hoard.game.world.HoardWorld;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.EntityRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.entity.Entity;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;

/** Stands in for the part of Minecraft that draws the world. In the country it draws ours; anywhere else it does what it always did. */
public final class Eyes extends EntityRenderer {
    /** Something that has things to put on the stage each frame. */
    public interface Prop {
        void set(Stage s, float partial);
    }

    public static final java.util.List<Prop> PROPS = new java.util.ArrayList<Prop>();
    private final Minecraft mc;
    private static Renderer renderer;
    /** Everything happens, but nothing is drawn: so that a fight can be tried out faster than it could be watched. */
    public static boolean shut;
    private long last;
    public final Stage stage = new Stage();

    public Eyes(Minecraft mc) {
        super(mc, mc.getResourceManager());
        this.mc = mc;
    }

    /** In the country Minecraft never knows what we look at, or its own hands would hit it. */
    @Override
    public void getMouseOver(float partial) {
        if (!HoardWorld.is(mc.theWorld) || mc.thePlayer == null) {
            super.getMouseOver(partial);
            return;
        }
        mc.pointedEntity = null;
        mc.objectMouseOver = new net.minecraft.util.MovingObjectPosition(net.minecraft.util.MovingObjectPosition.MovingObjectType.MISS, mc.thePlayer.getLook(1), net.minecraft.util.EnumFacing.UP, new net.minecraft.util.BlockPos(mc.thePlayer));
    }

    @Override
    public void renderWorld(float partial, long until) {
        if (!HoardWorld.is(mc.theWorld) || mc.getRenderViewEntity() == null) {
            super.renderWorld(partial, until);
            return;
        }
        Fight.I.begin();
        Entity e = mc.getRenderViewEntity();
        stage.clear();
        stage.roll = stage.hurt = stage.grey = stage.punch = stage.flash = stage.bars = stage.dark = 0;
        stage.sun = 1;
        stage.width = mc.displayWidth;
        stage.height = mc.displayHeight;
        stage.time = (mc.theWorld.getTotalWorldTime() % 720000 + partial) / 20;
        stage.x = e.lastTickPosX + (e.posX - e.lastTickPosX) * partial;
        stage.y = e.lastTickPosY + (e.posY - e.lastTickPosY) * partial + e.getEyeHeight();
        stage.z = e.lastTickPosZ + (e.posZ - e.lastTickPosZ) * partial;
        stage.yaw = e.prevRotationYaw + (e.rotationYaw - e.prevRotationYaw) * partial;
        stage.pitch = e.prevRotationPitch + (e.rotationPitch - e.prevRotationPitch) * partial;
        stage.fov = mc.gameSettings.fovSetting;
        Cast.fill(stage, mc.theWorld, partial);
        Fight.I.frame(stage);
        for (Prop p : PROPS) p.set(stage, partial);

        com.hoard.game.client.ui.Glass.dress(stage);
        long t = System.nanoTime();
        com.hoard.game.client.ui.Hold.look(stage, com.hoard.game.client.ui.Glass.steady(last == 0 ? 0 : (t - last) / 1e9f));
        last = t;
        look(stage);
    }

    /** Whether the country round us is built, so that a curtain may lift. After a jump it is not until some pictures have been drawn from the new place. */
    public static boolean built() {
        return renderer != null && renderer.built();
    }

    /** Where the last picture was really taken from: a scene moves the eye only when everybody is in his place already. */
    private static double eyeX, eyeZ;
    private static float eyeYaw, eyePitch;

    /** Whether this is so far behind whoever looks that not even its shadow falls into the picture. */
    public static boolean behind(Stage s, double x, double z) {
        return behind(x - s.x, z - s.z, s.yaw, s.pitch) && behind(x - eyeX, z - eyeZ, eyeYaw, eyePitch);
    }

    private static boolean behind(double dx, double dz, float yaw, float pitch) {
        double way = Math.toRadians(yaw);
        return dx * dx + dz * dz > 36 * 36 && Math.abs(pitch) < 50 && dz * Math.cos(way) - dx * Math.sin(way) < -4;
    }

    /** Draws this, in a world or out of one, and leaves everything of Minecraft's as it was. */
    public static void look(Stage stage) {
        if (shut) return;
        eyeX = stage.x;
        eyeZ = stage.z;
        eyeYaw = stage.yaw;
        eyePitch = stage.pitch;
        com.hoard.game.client.ui.Spare.drawing();
        GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
        GL11.glPushClientAttrib(GL11.GL_ALL_CLIENT_ATTRIB_BITS);
        try {
            if (renderer == null) renderer = new Renderer(Hoard.land()).burn(Hoard.places());
            renderer.draw(stage);
        } finally {
            OpenGlHelper.glUseProgram(0);
            GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, 0);
            GL11.glPopClientAttrib();
            GL11.glPopAttrib();
            // Minecraft remembers what it has switched on and does not ask again. Forge's loading screen leaves textures off behind its back,
            // and with a title screen of our own nothing puts that right, so we do: off and on, which it cannot take for done already.
            GlStateManager.setActiveTexture(OpenGlHelper.defaultTexUnit);
            GlStateManager.disableTexture2D();
            GL11.glEnable(GL11.GL_TEXTURE_2D);
            GlStateManager.enableTexture2D();
        }
    }
}
