package com.riftfall.client.render;

import com.riftfall.block.BlockLiving;
import com.riftfall.client.Draw;
import com.riftfall.entity.EliteTrait;
import com.riftfall.entity.EntityRiftMob;
import com.riftfall.entity.MobKind;

import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.culling.ICamera;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;

import java.nio.ByteBuffer;
import java.util.EnumMap;
import java.util.Map;

import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;

/** Every enemy: one body per kind, then the health bar or elite name plate. */
public class RenderRiftMob extends Render<EntityRiftMob> {
    private final Map<MobKind, Living> bodies = new EnumMap<MobKind, Living>(MobKind.class);

    public RenderRiftMob(RenderManager m) {
        super(m);
        for (MobKind k : MobKind.values()) bodies.put(k, new Living(m, model(k)));
    }

    private static MobModel model(MobKind k) {
        switch (k) {
            case HUSK: return new Act1Mobs.Meter();
            case BONE_ARCHER: return new Act1Mobs.PillarBox();
            case BLASTLING: return new Act1Mobs.Balloon();
            case WEAVER: return new Act1Mobs.Parasol();
            case GRAVEKNIGHT: return new Act1Mobs.Vending();
            case CULTIST: return new Act1Mobs.Crossing();
            case EMBERLING: return new Act2Mobs.Courier();
            case ASHEN_GUARD: return new Act2Mobs.Bicycle();
            case CINDERMAGE: return new Act2Mobs.Frog();
            case SLAGBOMB: return new Act2Mobs.Battery();
            case FORGE_GOLEM: return new Act2Mobs.Gorilla();
            case FLAMECALLER: return new Act2Mobs.Helpdesk();
            case VOIDLING: return new Act3Mobs.Cover();
            case STALKER: return new Act3Mobs.Hose();
            case NULL_SEER: return new Act3Mobs.Replacement();
            case HERALD: return new Act3Mobs.NightLight();
            case SENTINEL: return new Act3Mobs.Bath();
            case DREADNOUGHT: return new Act3Mobs.Basket();
            case GRAVEWARDEN: return new Bosses.HeadChef();
            case RESIDENTS: return new Residents();
            case TRAM: return new Tram();
            case GROUNDSKEEPER: return new Groundskeeper();
            case FORGEMASTER: return new Bosses.Queen();
            case PUMP: return new Pump();
            case SOVEREIGN: return new Bosses.Caretaker();
            case SWAN: return new Swan();
            case MATRON: return new Matron();
            default: return new Bosses.Loudspeaker();
        }
    }

    @Override
    protected ResourceLocation getEntityTexture(EntityRiftMob e) {
        return bodies.get(e.kind).texture;
    }

    /** What hangs has a chain or a tube above it that is still in view when the box is not, and so has anything falling from the roof. */
    @Override
    public boolean shouldRender(EntityRiftMob e, ICamera camera, double x, double y, double z) {
        if (super.shouldRender(e, camera, x, y, z)) return true;
        return (e.kind.hangs() || e.arriving > 0 || e.kind == MobKind.STALKER || e.getHealth() <= 0) && camera.isBoundingBoxInFrustum(e.getEntityBoundingBox().expand(1.5, 0, 1.5).addCoord(0, 14, 0));
    }

    @Override
    public void doRender(EntityRiftMob e, double x, double y, double z, float yaw, float partial) {
        // Part of the furniture, and drawn with it.
        if (e.kind == MobKind.DUMMY && BlockLiving.wrapped) return;
        Anim a = Anim.of(e);
        a.update(e, partial);
        // Shadows come in and go out with the body, and go while it is under the floor.
        shadowSize = Math.min(e.kind.boss() ? 2.4f : 1.6f, (e.kind.boss() ? 2 : 1) * e.kind.width * e.sizeMul * .75f) * a.arrive * Math.max(0, 1 - a.dead * 1.2f);
        if (e.kind == MobKind.TRAM && (e.arriving > 0 || e.flag(EntityRiftMob.F_ALOFT))) shadowSize = 0;
        // Whoever is standing inside somebody else would rather see what is behind them.
        boolean inside = within(e, x, y, z);
        if (inside) {
            GL11.glEnable(GL11.GL_POLYGON_STIPPLE);
            GL11.glPolygonStipple(SCREEN);
        }
        bodies.get(e.kind).doRender(e, x, y, z, yaw, partial);
        if (e.kind.boss()) BossProps.draw(e, a, x, y, z, partial);
        if (inside) GL11.glDisable(GL11.GL_POLYGON_STIPPLE);
        if (e.kind == MobKind.ANCHOR && e.getHealth() > 0) BossProps.caption(e, x, y, z, partial, renderManager);
        if (e.getHealth() > 0 && e.arriving <= 0 && !e.flag(EntityRiftMob.F_ALOFT)) plate(e, x, y, z);
    }

    /** One pixel in four, in twos: a mesh, not a mist. */
    private static final ByteBuffer SCREEN = BufferUtils.createByteBuffer(128);

    static {
        for (int row = 0; row < 32; row++) for (int i = 0; i < 4; i++) SCREEN.put((byte) (row % 8 < 2 ? 0xCC : row % 8 >= 4 && row % 8 < 6 ? 0x33 : 0));
        SCREEN.flip();
    }

    /** x, y and z are from the camera to its feet. */
    private boolean within(EntityRiftMob e, double x, double y, double z) {
        if (renderManager.livingPlayer == null || renderManager.options != null && renderManager.options.thirdPersonView != 0) return false;
        double r = e.width / 2 + .3, eye = renderManager.livingPlayer.getEyeHeight();
        return Math.abs(x) < r && Math.abs(z) < r && eye > y - .3 && eye < y + e.height + .3;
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
        private final ResourceLocation texture;
        /** How white the last blow still leaves it, kept here because the timer is hidden while the overlay is worked out. */
        private float flash;
        private boolean last;

        Living(RenderManager m, MobModel model) {
            super(m, model, 0f);
            texture = model.mesh.texture;
        }

        @Override
        protected ResourceLocation getEntityTexture(EntityRiftMob e) {
            return texture;
        }

        @Override
        protected boolean canRenderName(EntityRiftMob e) {
            return false;
        }

        @Override
        protected void preRenderCallback(EntityRiftMob e, float partial) {
            float s = e.sizeMul, shake = 0;
            // Ice holds everything but the shivering.
            if (e.flag(EntityRiftMob.F_FROZEN)) shake = MathHelper.sin((e.ticksExisted + partial) * 2.7f) * .012f;
            GlStateManager.translate(shake, 0, 0);
            GlStateManager.scale(s, s, s);
        }

        /** Each body does its own dying, so nothing here tips over. */
        @Override
        protected void rotateCorpse(EntityRiftMob e, float age, float yaw, float partial) {
            GlStateManager.rotate(180 - yaw, 0, 1, 0);
        }

        @Override
        protected void renderModel(EntityRiftMob e, float limbSwing, float limbAmount, float age, float yaw, float pitch, float scale) {
            // Bosses are the one thing in the room that always has to be readable, and the rest have to be findable.
            float block = OpenGlHelper.lastBrightnessX, sky = OpenGlHelper.lastBrightnessY;
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, Math.max(block, e.kind.boss() ? 176f : 112f), sky);
            super.renderModel(e, limbSwing, limbAmount, age, yaw, pitch, scale);
            GlStateManager.color(1f, 1f, 1f, 1f);
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, block, sky);
        }

        /** Vanilla would paint a hurt or dying mob red from head to foot, and there is more to see here than that. */
        @Override
        protected boolean setBrightness(EntityRiftMob e, float partial, boolean combine) {
            int hurt = e.hurtTime, dead = e.deathTime;
            // The last blow leaves it whiter than any of the others did, and for all of four ticks.
            last = e.getHealth() <= 0 && e.gone > 0;
            flash = last ? Math.max(0, Math.min(1, 1.25f - (e.gone + partial) / 4f)) : hurt > 0 && dead == 0 ? Math.max(0, (hurt - partial - 4) / 6f) : 0;
            e.hurtTime = e.deathTime = 0;
            try {
                return super.setBrightness(e, partial, combine);
            } finally {
                e.hurtTime = hurt;
                e.deathTime = dead;
            }
        }

        /** Status overlay. The alpha byte is how much of the texture is kept, so a lower value is a stronger tint. */
        @Override
        protected int getColorMultiplier(EntityRiftMob e, float brightness, float partial) {
            float t = e.ticksExisted + partial;
            // The overlay ignores world light, so in a dark room it would drown the model unless it is dimmed to match.
            float light = Math.min(1, .3f + brightness);
            if (flash > 0) return overlay(0xFFF0D8, last ? 1 : Math.min(1, light + .2f), (last ? .95f : .55f) * flash);
            if (e.sore > 0) return overlay(e.soreColor, Math.min(1, light + .2f), .28f);
            if (e.flag(EntityRiftMob.F_FROZEN)) return overlay(0x9CCBD9, light, .5f);
            // The body says which blow is coming. This only says that one is, and quickens.
            if (e.flag(EntityRiftMob.F_WINDUP)) return overlay(Draw.DANGER, light, (e.kind.boss() ? .4f : .8f) * (.06f + .26f * Anim.of(e).windup * (.5f + .5f * MathHelper.sin(t * .9f))));
            if (e.flag(EntityRiftMob.F_BURNING)) return overlay(0xE8743B, light, .22f + .08f * MathHelper.sin(t * .5f));
            if (e.flag(EntityRiftMob.F_CHILLED)) return overlay(0x9CCBD9, light, .25f);
            return 0;
        }

        private static int overlay(int rgb, float light, float strength) {
            return (int) (255 * (1 - strength)) << 24 | Draw.mix(0, rgb, light);
        }
    }
}
