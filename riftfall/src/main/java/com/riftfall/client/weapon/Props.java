package com.riftfall.client.weapon;

import com.riftfall.client.ClientState;
import com.riftfall.client.Draw;
import com.riftfall.core.WeaponType;
import com.riftfall.run.Arms;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;

import org.lwjgl.opengl.GL11;

/** Everything drawn on a held weapon besides its model: the bowstring, and whatever is coming off it. */
final class Props {
    private static final float[] AT = new float[3];
    private static float unit, grip;
    private static Pose pose;

    private Props() {}

    /**
     * Drawn with the hand at the origin and nothing rotated yet, which on screen means squares already face the viewer.
     * faceY and faceX turn them there otherwise.
     */
    static void lights(Hands h, Look k, Pose p, float scale, int tier, float faceY, float faceX) {
        float t = ClientState.now() + h.id * 7, fill = h.fill();
        unit = scale / 16;
        pose = p;
        grip = k.grip;
        Trail.glow();
        Minecraft.getMinecraft().getTextureManager().bindTexture(WeaponFx.SHEET);
        switch (k) {
            case OATHBLADE:
                if (h.riposte) {
                    at(4.2f, 4.4f, faceY, faceX);
                    float s = unit * (9 + 2 * Pose.sin(t * .8f));
                    WeaponFx.square(WeaponFx.GLOW, 0, 0, s, s, 0x3CD07A, .8f);
                    WeaponFx.square(WeaponFx.STAR, 0, 0, s * .8f, s * .8f, 0xEAFFDC, .9f);
                    end();
                } else if (h.holding()) spark(4.9f, -4.7f, unit * 8, 0xEA4D3E, .6f, faceY, faceX);
                break;
            case CINDER_STAFF: spout(h, t, fill, faceY, faceX); break;
            case STORM_MACE: {
                // It jumps from horn to horn, as often as there is somebody to jump at.
                float top = new float[]{15.7f, 18.4f, 18.4f, 21.1f}[tier] + 7.5f;
                if (Math.floorMod((int) (t * .7f), 9) < 1 + Math.round(fill * 7)) arc(top, (int) t, faceY, faceX);
                if (fill > .05f) spark(top - 5, 0, unit * (6 + 10 * fill), 0xE4DA4A, .35f + .3f * fill, faceY, faceX);
                break;
            }
            case VOID_REPEATER:
                if (h.hum() > .02f) spark(19, 0, unit * (7 + 9 * h.hum()) * (1 + .1f * Pose.sin(t * 2.6f)), 0xC3A6EA, .8f * h.hum(), faceY, faceX);
                break;
            case STARWAND:
                spark(14.4f, -5.8f, unit * (9 + 5 * fill) * (1 + .06f * Pose.sin(t * .4f)), 0xCDEE6E, .35f + .5f * fill, faceY, faceX);
                // The ones that have not been sent anywhere yet.
                for (int i = 0; i < 1 + tier; i++) {
                    float a = t * (.06f + i * .013f) + i * 2.1f;
                    at(15 + 4 * Pose.sin(a * 1.3f), -5 + 4 * Pose.cos(a), faceY, faceX);
                    float s = unit * 2.2f * (.5f + .5f * Pose.sin(t * .3f + i * 2));
                    WeaponFx.square(WeaponFx.FLECK, 3 * unit * Pose.sin(a * .7f), 0, s, s, 0xF6FFC6, 1);
                    end();
                }
                break;
            case FROSTBRAND:
                if (fill > .9f) spark(29, 0, unit * 9, 0xC4F0F6, .6f, faceY, faceX);
                break;
            case GRAVEHAMMER:
                if (h.holding()) {
                    float d = Math.min(1, h.drawn());
                    spark(18.4f, 0, unit * (10 + 14 * d), 0xFFAE48, .25f + .4f * d, faceY, faceX);
                }
                break;
            default:
        }
        if (tier == Look.TIERS - 1) shed(k, t, faceY, faceX);
        if (h.grafting() >= 0) graft(h, k, h.grafting(), faceY, faceX);
        Trail.glowEnd();
    }

    /** Smoke while it idles, a tongue of flame once it is hot, and nothing but soot when it has gone out. */
    private static void spout(Hands h, float t, float heat, float faceY, float faceX) {
        at(11.4f, -13.4f, faceY, faceX);
        if (h.out <= 0) {
            float tall = unit * (3 + 7 * heat) * (1 + .12f * Pose.sin(t * 1.3f)) + unit * 4 * h.jolt(), lean = unit * .5f * Pose.sin(t * .7f);
            WeaponFx.square(WeaponFx.GLOW, 0, tall * .3f, tall * 2.4f, tall * 2.4f, 0xEE9A26, .3f + .3f * heat);
            WeaponFx.square(WeaponFx.FLAME, lean, tall * .45f, tall * .8f, tall, Draw.mix(0xEC6A1E, 0xFFC95E, heat), 1);
        }
        GlStateManager.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        for (int i = 0; i < 3; i++) {
            float f = (t * .02f + i / 3f) % 1, s = unit * (2 + 5 * f);
            WeaponFx.square(WeaponFx.PUFF, unit * (1.5f * Pose.sin(f * 5 + i) - 2 * f), unit * (1 + 11 * f), s, s, h.out > 0 ? 0x4A4440 : 0xB9B2A0, (h.out > 0 ? .8f : .34f) * (1 - f));
        }
        GlStateManager.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
        end();
    }

    private static void arc(float y, int seed, float faceY, float faceX) {
        at(y, 0, faceY, faceX);
        GlStateManager.disableTexture2D();
        WorldRenderer r = Tessellator.getInstance().getWorldRenderer();
        r.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
        float x0 = -5 * unit, y0 = 0;
        for (int i = 1; i <= 6; i++) {
            float x1 = (-5 + i * 10 / 6f) * unit, y1 = i == 6 ? 0 : ((seed * 31 + i * 17) % 7 - 3) * .6f * unit, w = .28f * unit;
            r.pos(x0, y0 - w, 0).color(248, 244, 154, 255).endVertex();
            r.pos(x1, y1 - w, 0).color(248, 244, 154, 255).endVertex();
            r.pos(x1, y1 + w, 0).color(248, 244, 154, 255).endVertex();
            r.pos(x0, y0 + w, 0).color(248, 244, 154, 255).endVertex();
            x0 = x1;
            y0 = y1;
        }
        Tessellator.getInstance().draw();
        GlStateManager.enableTexture2D();
        end();
    }

    /** What the best of them cannot help giving off. */
    private static void shed(Look k, float t, float faceY, float faceX) {
        int sprite = k == Look.CINDER_STAFF ? WeaponFx.BEE : k == Look.SOUL_SCYTHE ? WeaponFx.FLECK : k == Look.FROSTBRAND ? WeaponFx.ICE : k == Look.WORLDSPLITTER || k == Look.GALEBOW ? WeaponFx.LEAF : k == Look.OATHBLADE || k == Look.TWIN_FANGS ? WeaponFx.PETAL : WeaponFx.FLECK;
        for (int i = 0; i < 4; i++) {
            float f = (t * .011f + i * .25f) % 1, along = k.from + (k.to - k.from) * ((i * .37f + .2f) % 1);
            at(along, k.edge * .4f, faceY, faceX);
            boolean bee = sprite == WeaponFx.BEE;
            float x = bee ? 9 * Pose.sin(t * .05f + i * 1.6f) : 3 * Pose.sin(f * 6 + i * 2), y = bee ? 5 * Pose.sin(t * .083f + i) + 4 : (k == Look.FROSTBRAND || k == Look.OATHBLADE ? -1 : 1) * 12 * f;
            float s = unit * (bee ? 2.6f : 1.8f), a = bee ? 1 : Math.min(1, 4 * f * (1 - f) + .1f);
            if (!bee) GlStateManager.rotate(t * 3 + i * 90, 0, 0, 1);
            WeaponFx.square(sprite, bee ? x * unit : 0, bee ? y * unit : 0, s, s, bee ? 0xFFC95E : k.color, a);
            if (!bee) WeaponFx.square(WeaponFx.GLOW, 0, 0, s * 2.4f, s * 2.4f, k.color, a * .4f);
            end();
        }
    }

    /** Sap of the graft's own colour, from the hand to the tip, bead by bead. */
    private static void graft(Hands h, Look k, float f, float faceY, float faceX) {
        float up = Math.min(1, f / .8f), left = Math.min(1, (1.4f - f) / .4f), a = k.grip + 2, b = k.to;
        int n = 14;
        for (int i = 0; i < n; i++) {
            float u = (i + .5f) / n;
            if (u > up) break;
            boolean head = u > up - .16f && f < .9f;
            at(a + (b - a) * u, k.edge * .3f * u, faceY, faceX);
            float s = unit * (head ? 3.4f : 2);
            WeaponFx.square(WeaponFx.GLOW, 0, 0, s * 2.6f, s * 2.6f, h.graftColor, (head ? .8f : .45f) * left);
            WeaponFx.square(WeaponFx.FLECK, 0, 0, s, s, head ? 0xFFFFFF : Draw.mix(h.graftColor, 0xFFFFFF, .25f), left);
            end();
        }
        if (f < .7f || f > 1.2f) return;
        // Out at the tip.
        at(b, k.edge * .3f, faceY, faceX);
        float s = unit * 13 * (1 - Math.abs(f - .95f) * 3);
        WeaponFx.square(WeaponFx.STAR, 0, 0, s, s, Draw.mix(h.graftColor, 0xFFFFFF, .4f), 1);
        end();
    }

    private static void spark(float y, float z, float s, int color, float alpha, float faceY, float faceX) {
        at(y, z, faceY, faceX);
        WeaponFx.square(WeaponFx.GLOW, 0, 0, s, s, color, alpha);
        end();
    }

    /** To a height and depth on the weapon, turned to the viewer. */
    private static void at(float y, float z, float faceY, float faceX) {
        pose.point(y * unit - grip * unit, z * unit, AT);
        GlStateManager.pushMatrix();
        GlStateManager.translate(AT[0], AT[1], AT[2]);
        GlStateManager.rotate(faceY, 0, 1, 0);
        GlStateManager.rotate(faceX, 1, 0, 0);
    }

    private static void end() {
        GlStateManager.popMatrix();
    }

    /** How far the string is back, in model units from its rest. */
    static float pull(Hands h) {
        if (h == null || h.type != WeaponType.GALEBOW) return 0;
        if (h.move == Arms.LET_GO) return h.age() < 3 ? -1.2f * Pose.sin(h.age() * 4) : 0;
        return Math.min(1, h.drawn()) * 9;
    }

    /** How far behind the grip the string lies. */
    static final float STRING = 5;

    /** Drawn inside the bow's own space, grip at the origin. */
    static void bow(Hands h, float scale) {
        float drawn = h == null ? 0 : h.drawn(), bend = Math.min(1, drawn), u = scale / 16, z = (STRING + 2.4f * bend) * u, top = (15.3f - .7f * bend) * u, back = (STRING + pull(h)) * u, w = .28f * u;
        GlStateManager.disableTexture2D();
        GlStateManager.disableCull();
        GlStateManager.disableLighting();
        Tessellator t = Tessellator.getInstance();
        WorldRenderer r = t.getWorldRenderer();
        r.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
        // Rope, not thread, and full it has light in it.
        int c = Draw.mix(0xC9C5AA, 0xC4F0F6, bend), d = Draw.mix(c, 0, .3f);
        for (int i = -1; i <= 1; i += 2) {
            put(r, -w, i * top, z, c);
            put(r, w, i * top, z, c);
            put(r, w, 0, back, c);
            put(r, -w, 0, back, c);
            put(r, 0, i * top, z - w, d);
            put(r, 0, i * top, z + w, d);
            put(r, 0, 0, back + w, d);
            put(r, 0, 0, back - w, d);
        }
        t.draw();
        GlStateManager.enableLighting();
        GlStateManager.enableCull();
        GlStateManager.enableTexture2D();
        GlStateManager.color(1, 1, 1, 1);
        if (drawn <= 0) return;
        GlStateManager.pushMatrix();
        GlStateManager.translate(0, .9f * u, back);
        Look.drawArrow(scale * .95f);
        if (drawn > 1) {
            // Full, and for a moment perfect.
            GlStateManager.translate(0, 0, -22 * u);
            Trail.glow();
            Minecraft.getMinecraft().getTextureManager().bindTexture(WeaponFx.SHEET);
            WeaponFx.square(WeaponFx.STAR, 0, 0, .3f * scale, .3f * scale, 0xE8FBFF, 1);
            Trail.glowEnd();
        }
        GlStateManager.popMatrix();
    }

    private static void put(WorldRenderer r, float x, float y, float z, int c) {
        r.pos(x, y, z).color(c >> 16 & 255, c >> 8 & 255, c & 255, 255).endVertex();
    }
}
