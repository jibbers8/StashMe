package com.riftfall.client.render;

import com.riftfall.Riftfall;
import com.riftfall.client.Draw;
import com.riftfall.entity.EliteTrait;
import com.riftfall.entity.EntityRiftMob;
import com.riftfall.entity.MobKind;

import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelBlaze;
import net.minecraft.client.model.ModelCreeper;
import net.minecraft.client.model.ModelEnderMite;
import net.minecraft.client.model.ModelSilverfish;
import net.minecraft.client.model.ModelSpider;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.entity.layers.LayerBipedArmor;
import net.minecraft.client.renderer.entity.layers.LayerHeldItem;
import net.minecraft.client.renderer.entity.layers.LayerRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;

import java.util.EnumMap;
import java.util.Map;

import org.lwjgl.opengl.GL11;

/** Every enemy. Picks a sub-renderer by look, then adds the health bar or elite name plate. */
public class RenderRiftMob extends Render<EntityRiftMob> {
    private static final Map<MobKind, ResourceLocation> TEXTURES = new EnumMap<MobKind, ResourceLocation>(MobKind.class);

    static {
        for (MobKind k : MobKind.values())
            TEXTURES.put(k, k.texture == null ? new ResourceLocation(Riftfall.ID, "textures/entity/" + k.look.name().toLowerCase() + ".png")
                    : new ResourceLocation("textures/entity/" + k.texture + ".png"));
    }

    private final Map<MobKind.Look, Living> looks = new EnumMap<MobKind.Look, Living>(MobKind.Look.class);

    public RenderRiftMob(RenderManager m) {
        super(m);
        Living zombie = new Living(m, new RiftModels.Zombie(0f, false));
        zombie.add(new LayerHeldItem(zombie));
        zombie.add(new LayerBipedArmor(zombie) {
            @Override
            protected void initArmor() {
                modelLeggings = new RiftModels.Zombie(.5f, true);
                modelArmor = new RiftModels.Zombie(1f, true);
            }
        });
        Living skeleton = new Living(m, new RiftModels.Skeleton(0f, false));
        skeleton.add(new LayerHeldItem(skeleton));
        skeleton.add(new LayerBipedArmor(skeleton) {
            @Override
            protected void initArmor() {
                modelLeggings = new RiftModels.Skeleton(.5f, true);
                modelArmor = new RiftModels.Skeleton(1f, true);
            }
        });
        Living spider = new Living(m, new ModelSpider());
        spider.add(new Eyes(spider, "textures/entity/spider_eyes.png"));
        Living enderman = new Living(m, new RiftModels.Enderman());
        enderman.add(new Eyes(enderman, "textures/entity/enderman/enderman_eyes.png"));

        looks.put(MobKind.Look.ZOMBIE, zombie);
        looks.put(MobKind.Look.SKELETON, skeleton);
        looks.put(MobKind.Look.CREEPER, new Living(m, new ModelCreeper()));
        looks.put(MobKind.Look.SPIDER, spider);
        looks.put(MobKind.Look.BLAZE, new Living(m, new ModelBlaze()));
        looks.put(MobKind.Look.WITCH, new Living(m, new RiftModels.Witch()));
        looks.put(MobKind.Look.GOLEM, new Living(m, new RiftModels.Golem()));
        looks.put(MobKind.Look.ENDERMAN, enderman);
        looks.put(MobKind.Look.ENDERMITE, new Living(m, new ModelEnderMite()));
        looks.put(MobKind.Look.SILVERFISH, new Living(m, new ModelSilverfish()));
        looks.put(MobKind.Look.ANCHOR, new Living(m, new BossModel.Anchor()));
        looks.put(MobKind.Look.GRAVEWARDEN, new Living(m, new BossModel.Gravewarden()));
        looks.put(MobKind.Look.FORGEMASTER, new Living(m, new BossModel.Forgemaster()));
        looks.put(MobKind.Look.SOVEREIGN, new Living(m, new BossModel.Sovereign()));
    }

    @Override
    protected ResourceLocation getEntityTexture(EntityRiftMob e) {
        return TEXTURES.get(e.kind);
    }

    @Override
    public void doRender(EntityRiftMob e, double x, double y, double z, float yaw, float partial) {
        Anim.of(e).update(e, partial);
        shadowSize = Math.min(1.6f, e.kind.width * e.kind.scale * e.sizeMul * .75f);
        looks.get(e.kind.look).doRender(e, x, y, z, yaw, partial);
        if (e.getHealth() > 0) plate(e, x, y, z);
    }

    // ---- name plates

    private void plate(EntityRiftMob e, double x, double y, double z) {
        boolean elite = e.elite() || e.champion;
        float hp = e.getHealth() / Math.max(1, e.getMaxHealth());
        if (e.kind.boss() || !elite && hp >= .999f && !e.flag(EntityRiftMob.F_SHIELD | EntityRiftMob.F_WARDED)) return;
        double dist = x * x + y * y + z * z;
        if (dist > (elite ? 48 * 48 : 28 * 28)) return;

        float s = .0225f * Math.max(1, (float) Math.sqrt(dist) / 14);
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y + e.height + .35, z);
        RenderRiftBolt.faceCamera(renderManager);
        GlStateManager.scale(-s, -s, s);
        Draw.fullLight();
        GlStateManager.disableLighting();
        GlStateManager.depthMask(false);
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO);

        float half = elite ? 26 : 15, tall = elite ? 3 : 2;
        int edge = e.flag(EntityRiftMob.F_WARDED) ? Draw.VERDIGRIS_LIGHT : e.flag(EntityRiftMob.F_SHIELD) ? 0x9CCBD9 : elite ? Draw.BRONZE : Draw.SOOT;
        int fill = e.champion ? Draw.BRASS : elite ? Draw.BRONZE_LIGHT : 0xB8483A;
        GlStateManager.disableTexture2D();
        Tessellator t = Tessellator.getInstance();
        WorldRenderer w = t.getWorldRenderer();
        w.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
        quad(w, -half - 1, -1, half + 1, tall + 1, edge, edge == Draw.SOOT ? 170 : 255);
        quad(w, -half, 0, half, tall, Draw.SOOT, 255);
        quad(w, -half, 0, -half + 2 * half * Math.min(1, hp), tall, fill, 255);
        t.draw();
        if (e.champion) {
            // The bounty target is marked through walls.
            float cy = -26 + MathHelper.sin(e.ticksExisted * .15f) * 2;
            GlStateManager.disableDepth();
            GlStateManager.disableCull();
            w.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
            diamond(w, cy, 8, Draw.BRONZE_DARK);
            diamond(w, cy, 6.5, Draw.BRASS);
            t.draw();
            GlStateManager.enableCull();
            GlStateManager.enableDepth();
        }
        GlStateManager.enableTexture2D();
        if (elite) names(e);

        GlStateManager.disableBlend();
        GlStateManager.depthMask(true);
        GlStateManager.enableLighting();
        Draw.restoreLight();
        GlStateManager.color(1f, 1f, 1f, 1f);
        GlStateManager.popMatrix();
    }

    /** Each trait in its own colour, then the kind. */
    private static void names(EntityRiftMob e) {
        FontRenderer f = Draw.font();
        float total = f.getStringWidth(e.kind.label);
        for (EliteTrait t : e.traits) total += f.getStringWidth(t.label) + 4;
        float x = -total / 2;
        for (EliteTrait t : e.traits) {
            f.drawStringWithShadow(t.label, x, -11, 0xFF000000 | t.color);
            x += f.getStringWidth(t.label) + 4;
        }
        f.drawStringWithShadow(e.kind.label, x, -11, 0xFF000000 | (e.champion ? Draw.BRASS : Draw.TALLOW));
    }

    private static void quad(WorldRenderer w, double x0, double y0, double x1, double y1, int c, int a) {
        int r = c >> 16 & 255, g = c >> 8 & 255, b = c & 255;
        w.pos(x0, y1, 0).color(r, g, b, a).endVertex();
        w.pos(x1, y1, 0).color(r, g, b, a).endVertex();
        w.pos(x1, y0, 0).color(r, g, b, a).endVertex();
        w.pos(x0, y0, 0).color(r, g, b, a).endVertex();
    }

    private static void diamond(WorldRenderer w, double cy, double r, int c) {
        int red = c >> 16 & 255, g = c >> 8 & 255, b = c & 255;
        w.pos(0, cy + r * 1.2, 0).color(red, g, b, 255).endVertex();
        w.pos(r * .75, cy, 0).color(red, g, b, 255).endVertex();
        w.pos(0, cy - r * 1.2, 0).color(red, g, b, 255).endVertex();
        w.pos(-r * .75, cy, 0).color(red, g, b, 255).endVertex();
    }

    // ---- bodies

    private static final class Living extends RenderLiving<EntityRiftMob> {
        Living(RenderManager m, ModelBase model) {
            super(m, model, 0f);
        }

        <V extends EntityLivingBase, U extends LayerRenderer<V>> void add(U layer) {
            addLayer(layer);
        }

        @Override
        protected ResourceLocation getEntityTexture(EntityRiftMob e) {
            return TEXTURES.get(e.kind);
        }

        @Override
        protected boolean canRenderName(EntityRiftMob e) {
            return false;
        }

        @Override
        protected void preRenderCallback(EntityRiftMob e, float partial) {
            float s = e.kind.scale * e.sizeMul, wide = s;
            if (e.kind.behavior == MobKind.Behavior.BOMBER) {
                float w = Anim.of(e).windup;
                s *= 1 + .12f * w;
                wide = s * (1 + .22f * w + .05f * w * MathHelper.sin((e.ticksExisted + partial) * 2));
            }
            if (e.deathTime > 0 && !topples(e)) {
                float left = Math.max(.02f, 1 - (e.deathTime + partial) / 20);
                s *= left;
                wide *= left;
            }
            GlStateManager.scale(wide, s, wide);
        }

        @Override
        protected float getDeathMaxRotation(EntityRiftMob e) {
            return topples(e) ? 90f : 0f;
        }

        /** Blazes have nothing to fall over, so they shrink away. */
        private static boolean topples(EntityRiftMob e) {
            return e.kind.look != MobKind.Look.BLAZE;
        }

        @Override
        protected void renderModel(EntityRiftMob e, float limbSwing, float limbAmount, float age, float yaw, float pitch, float scale) {
            int c = e.kind.tint;
            boolean bright = e.kind.look == MobKind.Look.BLAZE;
            // Bosses are the one thing in the room that always has to be readable.
            float block = OpenGlHelper.lastBrightnessX, sky = OpenGlHelper.lastBrightnessY;
            if (e.kind.boss()) OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, Math.max(block, 176f), sky);
            if (bright) Draw.fullLight();
            GlStateManager.color((c >> 16 & 255) / 255f, (c >> 8 & 255) / 255f, (c & 255) / 255f, 1f);
            super.renderModel(e, limbSwing, limbAmount, age, yaw, pitch, scale);
            GlStateManager.color(1f, 1f, 1f, 1f);
            if (bright) Draw.restoreLight();
            if (e.kind.boss()) OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, block, sky);
        }

        /** Status overlay. The alpha byte is how much of the texture is kept, so a lower value is a stronger tint. */
        @Override
        protected int getColorMultiplier(EntityRiftMob e, float brightness, float partial) {
            float t = e.ticksExisted + partial;
            // The overlay ignores world light, so in a dark room it would drown the model unless it is dimmed to match.
            float light = Math.min(1, .3f + brightness);
            // Bosses announce a blow with their whole body and need less of it.
            if (e.flag(EntityRiftMob.F_WINDUP)) return overlay(Draw.DANGER, light, (e.kind.boss() ? .4f : 1) * (.14f + .28f * (.5f + .5f * MathHelper.sin(t * .9f))));
            if (e.flag(EntityRiftMob.F_FROZEN)) return overlay(0x9CCBD9, light, .55f);
            if (e.flag(EntityRiftMob.F_BURNING)) return overlay(0xE8743B, light, .22f + .08f * MathHelper.sin(t * .5f));
            if (e.flag(EntityRiftMob.F_CHILLED)) return overlay(0x9CCBD9, light, .25f);
            return 0;
        }

        private static int overlay(int rgb, float light, float strength) {
            return (int) (255 * (1 - strength)) << 24 | Draw.mix(0, rgb, light);
        }
    }

    /** Glowing eyes over the finished model. */
    private static final class Eyes implements LayerRenderer<EntityRiftMob> {
        private final Living owner;
        private final ResourceLocation texture;

        Eyes(Living owner, String texture) {
            this.owner = owner;
            this.texture = new ResourceLocation(texture);
        }

        @Override
        public void doRenderLayer(EntityRiftMob e, float limbSwing, float limbAmount, float partial, float age, float yaw, float pitch, float scale) {
            owner.bindTexture(texture);
            GlStateManager.enableBlend();
            GlStateManager.disableAlpha();
            GlStateManager.blendFunc(GL11.GL_ONE, GL11.GL_ONE);
            GlStateManager.color(1f, 1f, 1f, 1f);
            Draw.fullLight();
            owner.getMainModel().render(e, limbSwing, limbAmount, age, yaw, pitch, scale);
            Draw.restoreLight();
            GlStateManager.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GlStateManager.disableBlend();
            GlStateManager.enableAlpha();
        }

        @Override
        public boolean shouldCombineTextures() {
            return false;
        }
    }
}
