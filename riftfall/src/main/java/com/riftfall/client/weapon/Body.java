package com.riftfall.client.weapon;

import com.riftfall.Riftfall;
import com.riftfall.core.WeaponType;
import com.riftfall.item.ItemRiftWeapon;
import com.riftfall.run.Arms;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelPlayer;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.entity.RenderPlayer;
import net.minecraft.client.renderer.entity.RendererLivingEntity;
import net.minecraft.client.renderer.entity.layers.LayerBipedArmor;
import net.minecraft.client.renderer.entity.layers.LayerCustomHead;
import net.minecraft.client.renderer.entity.layers.LayerHeldItem;
import net.minecraft.client.renderer.entity.layers.LayerRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.relauncher.ReflectionHelper;

import java.lang.reflect.Field;
import java.util.List;
import java.util.Map;

/**
 * Everybody's arms and weapons as others see them. The arms follow the same poses as the hands on screen: each points
 * from its shoulder at where the hand should be, and the weapon is drawn in the hand.
 */
final class Body {
    /** The eye above the neck, and a pixel, in the units the body is drawn in. */
    private static final float EYE = 3.65f / 16, PX = 1 / 16f, REACH = 10.2f * PX, GROWN = 1 / .9375f;
    private static final float DEG = (float) Math.PI / 180;

    private static final Pose POSE = new Pose(), LEFT = new Pose(), FREE = new Pose();
    private static final float[] RIGHT_AT = new float[3], LEFT_AT = new float[3], TIP = new float[3];

    private Body() {}

    // ---- fitting it to vanilla's renderers

    @SuppressWarnings("unchecked")
    static void install() {
        try {
            Field model = ReflectionHelper.findField(RendererLivingEntity.class, "mainModel", "field_77045_g");
            Field layers = ReflectionHelper.findField(RendererLivingEntity.class, "layerRenderers", "field_177097_h");
            for (Map.Entry<String, RenderPlayer> e : Minecraft.getMinecraft().getRenderManager().getSkinMap().entrySet()) {
                RenderPlayer r = e.getValue();
                // Somebody else's renderer is left alone; its players just hold their weapons the plain way.
                if (r.getClass() != RenderPlayer.class || r.getMainModel().getClass() != ModelPlayer.class) continue;
                PosedPlayer posed = new PosedPlayer("slim".equals(e.getKey()));
                model.set(r, posed);
                List<LayerRenderer<?>> l = (List<LayerRenderer<?>>) layers.get(r);
                for (int i = 0; i < l.size(); i++) {
                    Class<?> c = l.get(i).getClass();
                    if (c == LayerBipedArmor.class) l.set(i, new PosedArmor(r));
                    else if (c == LayerHeldItem.class) l.set(i, new HeldWeapon(r));
                    else if (c == LayerCustomHead.class) l.set(i, new LayerCustomHead(posed.bipedHead));
                }
            }
        } catch (Exception e) {
            Riftfall.LOG.warn("Players will hold weapons the vanilla way", e);
        }
    }

    private static final class PosedPlayer extends ModelPlayer {
        PosedPlayer(boolean slim) {
            super(0, slim);
        }

        @Override
        public void setRotationAngles(float swing, float amount, float age, float headYaw, float headPitch, float scale, Entity e) {
            super.setRotationAngles(swing, amount, age, headYaw, headPitch, scale, e);
            if (!apply(this, e, headYaw, headPitch)) return;
            copyModelAngles(bipedRightArm, bipedRightArmwear);
            copyModelAngles(bipedLeftArm, bipedLeftArmwear);
            copyModelAngles(bipedBody, bipedBodyWear);
        }

        @Override
        public void render(Entity e, float swing, float amount, float age, float headYaw, float headPitch, float scale) {
            GlStateManager.pushMatrix();
            spin(e);
            super.render(e, swing, amount, age, headYaw, headPitch, scale);
            GlStateManager.popMatrix();
        }
    }

    private static final class PosedBiped extends ModelBiped {
        PosedBiped(float grow) {
            super(grow);
        }

        @Override
        public void setRotationAngles(float swing, float amount, float age, float headYaw, float headPitch, float scale, Entity e) {
            super.setRotationAngles(swing, amount, age, headYaw, headPitch, scale, e);
            apply(this, e, headYaw, headPitch);
        }

        @Override
        public void render(Entity e, float swing, float amount, float age, float headYaw, float headPitch, float scale) {
            GlStateManager.pushMatrix();
            spin(e);
            super.render(e, swing, amount, age, headYaw, headPitch, scale);
            GlStateManager.popMatrix();
        }
    }

    private static final class PosedArmor extends LayerBipedArmor {
        PosedArmor(RendererLivingEntity<?> r) {
            super(r);
        }

        @Override
        protected void initArmor() {
            modelLeggings = new PosedBiped(.5f);
            modelArmor = new PosedBiped(1);
        }
    }

    // ---- the pose

    /** A turning blow takes the whole body round with it. */
    private static void spin(Entity e) {
        if (!(e instanceof EntityLivingBase) || Hands.held((EntityLivingBase) e) == null) return;
        float t = Hands.of(e).right().v[6];
        if (t != 0) GlStateManager.rotate(t, 0, 1, 0);
    }

    private static Look read(Entity e, float headPitch) {
        ItemStack s = e instanceof EntityLivingBase ? Hands.held((EntityLivingBase) e) : null;
        if (s == null) return null;
        Hands h = Hands.of(e);
        WeaponType type = ((ItemRiftWeapon) s.getItem()).type;
        if (h.type != type) h.play(type, Arms.DROP, 1, 1, false);
        body(h, h.right(), false, headPitch, POSE);
        if (type == WeaponType.TWIN_FANGS) body(h, h.left(), true, headPitch, LEFT);
        return Look.of(type);
    }

    /** Held loosely when idle, and aimed where the head is looking otherwise. */
    private static void body(Hands h, Pose p, boolean left, float pitch, Pose o) {
        float rest = h.rested();
        Pose idle = REST.set(Moves.rest(h.type, h.away ? "away" : "body", "idle"));
        if (left) idle.mirror();
        o.blend(p, idle, rest);
        o.v[4] -= pitch * .75f * (1 - rest);
        o.v[1] += pitch * .009f * o.v[2] * (1 - rest);
    }

    private static final Pose REST = new Pose();

    /** Where an arm of fixed length ends when it reaches for x, y, z. side is 1 for the right. */
    private static void reach(float x, float y, float z, float side, float twist, float[] out) {
        float sx = side * 5 * PX * Pose.cos(twist), sy = -(EYE + 2 * PX), sz = side * 5 * PX * Pose.sin(twist);
        float dx = x - sx, dy = y - sy, dz = z - sz, d = Math.max(.01f, (float) Math.sqrt(dx * dx + dy * dy + dz * dz));
        out[0] = sx + dx / d * REACH;
        out[1] = sy + dy / d * REACH;
        out[2] = sz + dz / d * REACH;
    }

    private static float twist(Pose p) {
        return Math.max(-.65f, Math.min(.65f, p.v[3] * .3f * DEG));
    }

    private static boolean apply(ModelBiped m, Entity e, float headYaw, float headPitch) {
        Look k = read(e, headPitch);
        if (k == null) return false;
        Hands h = Hands.of(e);
        float t = twist(POSE);
        m.bipedBody.rotateAngleY = t;
        float side = k.leftHanded() ? -1 : 1;
        reach(POSE.v[0], POSE.v[1], POSE.v[2], side, t, RIGHT_AT);
        point(k.leftHanded() ? m.bipedLeftArm : m.bipedRightArm, side, t, RIGHT_AT);
        ModelRenderer other = k.leftHanded() ? m.bipedRightArm : m.bipedLeftArm;
        if (h.free(FREE) > .3f) {
            reach(FREE.v[0], FREE.v[1] + .2f, FREE.v[2], -side, t, LEFT_AT);
            point(other, -side, t, LEFT_AT);
            return true;
        }
        if (k == Look.TWIN_FANGS) reach(LEFT.v[0], LEFT.v[1], LEFT.v[2], -1, t, LEFT_AT);
        else if (k.twoHanded() && !h.away) {
            POSE.point(k.up(k.other), 0, TIP);
            reach(RIGHT_AT[0] + TIP[0], RIGHT_AT[1] + TIP[1], RIGHT_AT[2] + TIP[2], -side, t, LEFT_AT);
        } else if (k == Look.GALEBOW && h.holding()) {
            POSE.point(0, (Props.STRING + Props.pull(h)) * k.scale / 16, TIP);
            reach(RIGHT_AT[0] + TIP[0], RIGHT_AT[1] + TIP[1], RIGHT_AT[2] + TIP[2], -side, t, LEFT_AT);
        } else {
            // Free to swing with the walk, but the shoulder still goes with the body.
            other.rotationPointX = side * 5 * Pose.cos(t);
            other.rotationPointZ = -side * 5 * Pose.sin(t);
            return true;
        }
        point(other, -side, t, LEFT_AT);
        return true;
    }

    /** Aims an arm at a place already worked out by reach. The body's space has x and y the other way about. */
    private static void point(ModelRenderer arm, float side, float twist, float[] at) {
        arm.rotationPointX = -side * 5 * Pose.cos(twist);
        arm.rotationPointY = 2;
        arm.rotationPointZ = side * 5 * Pose.sin(twist);
        float dx = -at[0] * 16 - arm.rotationPointX, dy = -(at[1] + EYE) * 16 - 2, dz = at[2] * 16 - arm.rotationPointZ;
        float d = Math.max(.01f, (float) Math.sqrt(dx * dx + dy * dy + dz * dz));
        arm.rotateAngleX = -(float) Math.acos(Math.max(-1, Math.min(1, dy / d)));
        arm.rotateAngleY = (float) Math.atan2(-dx, -dz);
        arm.rotateAngleZ = 0;
    }

    // ---- the weapon

    private static final class HeldWeapon extends LayerHeldItem implements Trail.Placer {
        private float pitch;
        private Hands who;
        private boolean leftSide;
        private final Pose at = new Pose();

        HeldWeapon(RendererLivingEntity<?> r) {
            super(r);
        }

        @Override
        public void doRenderLayer(EntityLivingBase e, float swing, float amount, float partial, float age, float headYaw, float headPitch, float scale) {
            ItemStack s = Hands.held(e);
            if (s == null || !(e instanceof AbstractClientPlayer)) {
                super.doRenderLayer(e, swing, amount, partial, age, headYaw, headPitch, scale);
                return;
            }
            Look k = read(e, headPitch);
            Hands h = Hands.of(e);
            if (h.away) return;
            float t = twist(POSE);
            reach(POSE.v[0], POSE.v[1], POSE.v[2], k.leftHanded() ? -1 : 1, t, RIGHT_AT);
            int tier = Look.tier(s);
            GlStateManager.pushMatrix();
            if (e.isSneaking()) GlStateManager.translate(0, .2f, 0);
            // Into the space the poses are written in: from the eye, y up.
            GlStateManager.rotate(180, 0, 0, 1);
            GlStateManager.translate(0, EYE, 0);
            GlStateManager.pushMatrix();
            GlStateManager.rotate(-POSE.v[6], 0, 1, 0);
            one(e, h, k, POSE, RIGHT_AT, tier, partial, headPitch);
            if (k == Look.TWIN_FANGS) {
                reach(LEFT.v[0], LEFT.v[1], LEFT.v[2], -1, t, LEFT_AT);
                one(e, h, k, LEFT, LEFT_AT, tier, partial, headPitch);
            }
            GlStateManager.popMatrix();
            pitch = headPitch;
            who = h;
            leftSide = false;
            Trail.draw(h, k, k.scale * GROWN, false, this);
            if (k == Look.TWIN_FANGS) {
                leftSide = true;
                Trail.draw(h, k, k.scale * GROWN, true, this);
            }
            GlStateManager.popMatrix();
        }

        private void one(EntityLivingBase e, Hands h, Look k, Pose p, float[] hand, int tier, float partial, float headPitch) {
            float scale = k.scale * GROWN;
            GlStateManager.pushMatrix();
            GlStateManager.translate(hand[0], hand[1], hand[2]);
            GlStateManager.pushMatrix();
            p.rotate();
            k.draw(h, tier, scale);
            if (k == Look.GALEBOW) Props.bow(h, scale);
            GlStateManager.popMatrix();
            // Lights turn to the viewer: undo the body's own heading, then take the camera's.
            RenderManager m = Minecraft.getMinecraft().getRenderManager();
            float yaw = e.prevRenderYawOffset + (e.renderYawOffset - e.prevRenderYawOffset) * partial;
            boolean front = Minecraft.getMinecraft().gameSettings.thirdPersonView == 2;
            Props.lights(h, k, p, scale, tier, yaw - 180 - m.playerViewY + 360 + p.v[6], front ? -m.playerViewX : m.playerViewX);
            GlStateManager.popMatrix();
        }

        @Override
        public void hand(Pose p, float[] out) {
            at.set(p);
            body(who, at, leftSide, pitch, p);
            reach(p.v[0], p.v[1], p.v[2], leftSide || who.type == WeaponType.GALEBOW ? -1 : 1, twist(p), out);
        }
    }
}
