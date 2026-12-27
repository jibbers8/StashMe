package com.riftfall.client.stage;

import com.riftfall.core.PlayerClass;

import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.GlStateManager;

import org.lwjgl.opengl.GL11;

/** Puts a costume on a player in the world, limb by limb, in the pose their own model has just been drawn in. */
public final class Worn {
    private static final float[][] POSE = new float[Costume.LIMBS][6];

    private Worn() {}

    public static void draw(PlayerClass c, ModelBiped m, boolean sneaking, float time, float moving) {
        copy(Costume.HEAD, m.bipedHead);
        copy(Costume.BODY, m.bipedBody);
        copy(Costume.ARM_R, m.bipedRightArm);
        copy(Costume.ARM_L, m.bipedLeftArm);
        copy(Costume.LEG_R, m.bipedRightLeg);
        copy(Costume.LEG_L, m.bipedLeftLeg);
        GlStateManager.pushMatrix();
        if (sneaking) GlStateManager.translate(0, .2f, 0);
        GlStateManager.scale(.0625f, .0625f, .0625f);
        GlStateManager.color(1, 1, 1, 1);
        GlStateManager.enableTexture2D();
        GlStateManager.disableCull();
        boolean smooth = GL11.glGetInteger(GL11.GL_SHADE_MODEL) == GL11.GL_SMOOTH;
        if (!smooth) GlStateManager.shadeModel(GL11.GL_SMOOTH);
        GL11.glEnable(GL11.GL_NORMALIZE);
        Stage.bind();
        Stage.inWorld(true);
        Costume.of(c).draw(POSE, -1, time, Math.min(1, moving), 0);
        Stage.inWorld(false);
        GL11.glDisable(GL11.GL_NORMALIZE);
        if (!smooth) GlStateManager.shadeModel(GL11.GL_FLAT);
        GlStateManager.enableCull();
        GlStateManager.popMatrix();
        // Display lists set colours behind the state manager's back.
        GlStateManager.resetColor();
        GlStateManager.color(1, 1, 1, 1);
    }

    private static void copy(int limb, ModelRenderer from) {
        float[] p = POSE[limb];
        p[0] = from.rotateAngleX;
        p[1] = from.rotateAngleY;
        p[2] = from.rotateAngleZ;
        p[3] = from.rotationPointX;
        p[4] = from.rotationPointY;
        p[5] = from.rotationPointZ;
    }
}
