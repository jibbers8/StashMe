package com.riftfall.client.weapon;

import com.riftfall.Riftfall;
import com.riftfall.client.ClientState;
import com.riftfall.client.Draw;
import com.riftfall.core.Fx;
import com.riftfall.core.WeaponType;
import com.riftfall.run.Arms;

import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ActiveRenderInfo;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.Entity;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.BlockPos;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import org.lwjgl.opengl.GL11;

/** Draws what {@link Fx} describes: shapes in the world, and the sparks, chips and soot thrown off them. */
public final class WeaponFx {
    static final ResourceLocation SHEET = new ResourceLocation(Riftfall.ID, "textures/entity/fx.png");
    private static final ResourceLocation CRACK = new ResourceLocation(Riftfall.ID, "textures/entity/crack.png");
    /** Cells of the sheet, see fx() in tools/riftart/weapons.py. */
    static final int GLOW = 0, CHIP = 1, FLAME = 2, STAR = 3, PUFF = 4, LEAF = 5, ICE = 6, SPARK = 7, HOOP = 8, SLASH = 9, DROP = 10, FLECK = 11, PETAL = 12, BEE = 13, DAISY = 14, CELL = 15;
    private static final int FIRE = 0xF7A63C, RIME = 0xC9E4EA, IRON = 0x4A534E, BRASS = 0xF0CF8A;
    private static final int MAX_SHOWS = 120, MAX_MOTES = 900;

    private static final class Show {
        Fx kind;
        double x, y, z, bx, by, bz;
        float a, b, yaw, pitch;
        int ticks, color, start, entity = -1;
        long seed;
    }

    /** One loose sprite. */
    private static final class Mote {
        double x, y, z, px, py, pz;
        float vx, vy, vz, fall, drag, size, grow, spin, turn, alpha;
        int sprite, color, age, life;
        /** lit ignores the dark; bright adds to what is behind it as well. */
        boolean lit, bright, bounce;
    }

    private static final List<Show> SHOWS = new ArrayList<Show>();
    private static final Mote[] MOTES = new Mote[MAX_MOTES];
    private static int motes;
    private static final Random RAND = new Random();

    private static WorldRenderer out;
    private static double camX, camY, camZ;
    private static int red, green, blue;

    private WeaponFx() {}

    static void clear() {
        SHOWS.clear();
        motes = 0;
    }

    // ---- incoming

    public static void show(NBTTagCompound t) {
        Fx[] all = Fx.values();
        int k = t.getByte("k");
        if (k < 0 || k >= all.length) return;
        Show s = new Show();
        s.kind = all[k];
        s.x = t.getFloat("x");
        s.y = t.getFloat("y");
        s.z = t.getFloat("z");
        s.a = t.getFloat("a");
        s.b = t.getFloat("b");
        s.yaw = t.getFloat("yaw");
        s.pitch = t.getFloat("pitch");
        s.bx = t.getFloat("bx");
        s.by = t.getFloat("by");
        s.bz = t.getFloat("bz");
        s.ticks = Math.max(1, t.getShort("t"));
        s.color = t.getInteger("c");
        if (t.hasKey("e")) s.entity = t.getInteger("e");
        s.start = ClientState.tick;
        s.seed = RAND.nextLong();
        if (s.kind == Fx.IMPACT) {
            impact(s);
            return;
        }
        begin(s);
        if (SHOWS.size() >= MAX_SHOWS) SHOWS.remove(0);
        SHOWS.add(s);
    }

    /** Somebody rolled a crit there. Whoever's weapon it was most likely looks up. */
    public static void crit(double x, double y, double z) {
        Minecraft mc = Minecraft.getMinecraft();
        Hands best = null;
        double near = 26 * 26;
        for (Hands h : Hands.all()) {
            Entity e = h.type == null || h.move < 0 || h.age() > 30 ? null : mc.theWorld.getEntityByID(h.id);
            double d = e == null ? near : e.getDistanceSq(x, y, z);
            if (d < near) {
                near = d;
                best = h;
            }
        }
        if (best != null) best.startle();
    }

    // ---- motes

    private static Mote mote(int sprite, double x, double y, double z, double vx, double vy, double vz, float size, int color, int life) {
        Mote m;
        if (motes < MAX_MOTES) {
            m = MOTES[motes];
            if (m == null) m = MOTES[motes] = new Mote();
            motes++;
        } else m = MOTES[RAND.nextInt(MAX_MOTES)];
        m.x = m.px = x;
        m.y = m.py = y;
        m.z = m.pz = z;
        m.vx = (float) vx;
        m.vy = (float) vy;
        m.vz = (float) vz;
        m.sprite = sprite;
        m.size = size;
        m.color = color;
        m.life = Math.max(2, life);
        m.age = 0;
        m.fall = 0;
        m.drag = .92f;
        m.grow = 0;
        m.turn = 0;
        m.spin = 0;
        m.alpha = 1;
        m.lit = sprite == GLOW || sprite == FLAME || sprite == STAR || sprite == SPARK || sprite == HOOP;
        m.bright = m.lit && sprite != FLAME && sprite != STAR;
        m.bounce = false;
        return m;
    }

    private static double r(double s) {
        return (RAND.nextDouble() - .5) * 2 * s;
    }

    /** Hard bits that fall and skitter. */
    private static void chips(int n, double x, double y, double z, double speed, double up, int sprite, int color, float size) {
        for (int i = 0; i < n; i++) {
            Mote m = mote(sprite, x + r(.15), y, z + r(.15), r(speed), up * (.4 + RAND.nextDouble()), r(speed), size * (.6f + RAND.nextFloat() * .8f), Draw.mix(color, 0x0E1110, RAND.nextFloat() * .35f), 16 + RAND.nextInt(14));
            m.fall = .055f;
            m.drag = .96f;
            m.turn = RAND.nextFloat() * 360;
            m.spin = (float) r(28);
            m.bounce = true;
        }
    }

    private static void sparks(int n, double x, double y, double z, double speed, int color) {
        for (int i = 0; i < n; i++) {
            Mote m = mote(SPARK, x, y, z, r(speed), r(speed) + speed * .4, r(speed), .1f + RAND.nextFloat() * .1f, color, 5 + RAND.nextInt(6));
            m.fall = .02f;
            m.drag = .88f;
        }
    }

    private static void flame(double x, double y, double z, double vx, double vy, double vz, float size, int life) {
        Mote m = mote(FLAME, x, y, z, vx, vy, vz, size * (.7f + RAND.nextFloat() * .6f), RAND.nextInt(6) == 0 ? 0xFFD98A : RAND.nextBoolean() ? FIRE : 0xE8743B, life);
        m.grow = -.4f;
        m.fall = -.004f;
    }

    private static void soot(double x, double y, double z, double speed, float size, int color, int life) {
        Mote m = mote(PUFF, x, y, z, r(speed), RAND.nextDouble() * speed, r(speed), size * (.7f + RAND.nextFloat() * .6f), color, life + RAND.nextInt(8));
        m.grow = .8f;
        m.fall = -.002f;
        m.turn = RAND.nextFloat() * 360;
        m.spin = (float) r(3);
        m.alpha = .7f;
    }

    private static int stoneAt(World w, double x, double y, double z) {
        Block b = w.getBlockState(new BlockPos(x, y - .5, z)).getBlock();
        int c = b.getMaterial().getMaterialMapColor().colorValue;
        return Draw.mix(c == 0 ? 0x5C6560 : c, 0x6A716B, .5f);
    }

    private static void impact(Show s) {
        Minecraft mc = Minecraft.getMinecraft();
        WeaponType[] all = WeaponType.values();
        WeaponType t = s.b < 0 || s.b >= all.length ? null : all[(int) s.b];
        float w = s.a;
        if (mc.thePlayer != null && s.color == mc.thePlayer.getEntityId()) {
            Kick.hit(w);
            // The arm stops for a moment in whatever it struck.
            if (t != null && t.kind == WeaponType.Kind.MELEE) Hands.of(mc.thePlayer).freeze(.5f + 2.4f * w);
        }
        if (motes < MAX_MOTES * 3 / 4) spray(s, t, w);
        Sounds.impact(s.x, s.y, s.z, w, t);
    }

    private static void spray(Show s, WeaponType t, float w) {
        if (t == null) {
            chips(4, s.x, s.y, s.z, .08, .1, CHIP, 0x7D857E, .07f);
            sparks(3, s.x, s.y, s.z, .12, BRASS);
            return;
        }
        Mote m = mote(GLOW, s.x, s.y, s.z, 0, 0, 0, .35f + .5f * w, Look.of(t).color, 4);
        m.alpha = .7f;
        switch (t) {
            case GRAVEHAMMER:
                chips(9, s.x, s.y, s.z, .2, .22, CHIP, 0x6B736D, .13f);
                soot(s.x, s.y, s.z, .05, .5f, 0x8A8D82, 14);
                break;
            case STORM_MACE:
                sparks(7, s.x, s.y, s.z, .24, 0xE9CF5B);
                m = mote(HOOP, s.x, s.y, s.z, 0, 0, 0, .25f, BRASS, 8);
                m.grow = 3;
                break;
            case FROSTBRAND:
                chips(6, s.x, s.y, s.z, .13, .14, ICE, RIME, .13f);
                break;
            case TWIN_FANGS:
                chips(3, s.x, s.y, s.z, .08, .08, FLECK, 0x1A1715, .08f);
                sparks(2, s.x, s.y, s.z, .16, 0xFFF1C4);
                break;
            case SOUL_SCYTHE:
                m = mote(SLASH, s.x, s.y, s.z, 0, 0, 0, .7f, 0xE6E7DA, 6);
                m.turn = (float) r(25);
                m.lit = true;
                chips(3, s.x, s.y, s.z, .1, .12, LEAF, 0x9A9C8E, .1f);
                break;
            case CINDER_STAFF:
                for (int i = 0; i < 5; i++) flame(s.x, s.y, s.z, r(.08), .05, r(.08), .22f, 10);
                break;
            case WORLDSPLITTER:
                chips(5, s.x, s.y, s.z, .16, .18, CHIP, 0x8B6A40, .1f);
                sparks(4, s.x, s.y, s.z, .2, 0xE6E7DA);
                break;
            default:
                sparks(5, s.x, s.y, s.z, .18, 0xFFF1C4);
        }
    }

    // ---- once, when something begins

    private static void begin(Show s) {
        World w = Minecraft.getMinecraft().theWorld;
        switch (s.kind) {
            case CRACK: {
                int c = stoneAt(w, s.x, s.y, s.z), n = Math.min(26, 6 + (int) (s.a * 5));
                for (int i = 0; i < n; i++) {
                    double a = RAND.nextDouble() * 6.283, d = Math.sqrt(RAND.nextDouble()) * s.a * .8;
                    chips(1, s.x + Math.cos(a) * d, s.y + .1, s.z + Math.sin(a) * d, .07, .24, CHIP, c, .16f);
                }
                for (int i = 0; i < 4; i++) soot(s.x + r(s.a * .8), s.y + .15, s.z + r(s.a * .8), .04, .45f, 0x7E8278, 12);
                break;
            }
            case BURST: {
                int sprite = Math.max(0, Math.min(FLECK, (int) s.b));
                for (int i = 0, n = sprite == FLAME ? 6 + (int) (s.a * 26) : 16; i < n; i++) {
                    if (sprite == GLOW) {
                        sparks(1, s.x, s.y, s.z, s.a, s.color);
                        continue;
                    }
                    double a = RAND.nextDouble() * 6.283, v = s.a * (.4 + RAND.nextDouble() * .7);
                    if (sprite == FLAME) flame(s.x, s.y, s.z, Math.cos(a) * v, r(v * .7), Math.sin(a) * v, .16f + s.a * .5f, s.ticks);
                    else {
                        Mote m = mote(sprite, s.x, s.entity >= 0 ? s.y + 1.1 : s.y, s.z, Math.cos(a) * v, r(v * .4) + .05, Math.sin(a) * v, .2f, s.color, s.ticks);
                        m.spin = (float) r(20);
                        m.fall = sprite == STAR ? 0 : .02f;
                    }
                }
                break;
            }
            case SMOKE:
                for (int i = 0; i < 10; i++) soot(s.x + r(s.a * .4), s.y + r(s.a * .5), s.z + r(s.a * .4), .035 * s.a, s.a * .8f, RAND.nextBoolean() ? 0x2A2725 : 0x3F3B37, s.ticks);
                break;
            case SPIKES: {
                double a = Math.toRadians(s.yaw);
                for (int i = 0; i < 14; i++) {
                    double d = RAND.nextDouble() * s.a;
                    chips(1, s.x - Math.sin(a) * d, s.y + .2, s.z + Math.cos(a) * d, .09, .2, ICE, RIME, .13f);
                }
                break;
            }
            case GATHER: {
                for (int i = 0; i < 26; i++) {
                    double a = Math.toRadians(s.yaw + r(s.b)), d = s.a * (.35 + RAND.nextDouble() * .65), v = -d / s.ticks;
                    Mote m = mote(i % 3 == 0 ? LEAF : FLECK, s.x - Math.sin(a) * d, s.y + .3 + RAND.nextDouble() * 1.4, s.z + Math.cos(a) * d, -Math.sin(a) * v * 1.4, .02, Math.cos(a) * v * 1.4, .13f, 0xA9A78F, s.ticks);
                    m.spin = (float) r(24);
                    m.drag = .97f;
                }
                break;
            }
            case CHANDELIER:
            case RAIN:
                break;
            case PEAL:
                if (s.b > 0) sparks(6 + (int) s.b * 3, s.x, s.y + 1, s.z, .3, s.color);
                break;
            default:
        }
    }

    // ---- ticking

    static void tick(Minecraft mc) {
        World w = mc.theWorld;
        for (int i = SHOWS.size() - 1; i >= 0; i--) {
            Show s = SHOWS.get(i);
            int age = ClientState.tick - s.start;
            if (s.entity >= 0) {
                Entity e = w.getEntityByID(s.entity);
                if (e != null) {
                    s.x = e.posX;
                    s.y = e.posY;
                    s.z = e.posZ;
                }
            }
            if (age > s.ticks + (s.kind == Fx.CHANDELIER ? 60 : s.kind == Fx.RAIN ? 24 : 0)) SHOWS.remove(i);
            else during(s, age);
        }
        for (int i = 0; i < motes; i++) {
            Mote m = MOTES[i];
            if (++m.age >= m.life) {
                MOTES[i--] = MOTES[--motes];
                MOTES[motes] = m;
                continue;
            }
            m.px = m.x;
            m.py = m.y;
            m.pz = m.z;
            m.vy -= m.fall;
            if (m.bounce && m.vy < 0 && w.getBlockState(new BlockPos(m.x, m.y + m.vy, m.z)).getBlock().getMaterial().blocksMovement()) {
                m.vy *= -.3f;
                m.vx *= .5f;
                m.vz *= .5f;
                m.spin *= .4f;
            }
            m.x += m.vx;
            m.y += m.vy;
            m.z += m.vz;
            m.vx *= m.drag;
            m.vy *= m.drag;
            m.vz *= m.drag;
            m.turn += m.spin;
        }
    }

    private static void during(Show s, int age) {
        double a = Math.toRadians(s.yaw);
        switch (s.kind) {
            case GOUT:
                if (age > 5) return;
                for (int i = 0; i < 12; i++) {
                    double b = a + Math.toRadians(r(s.b)), v = s.a / 9 * (.55 + RAND.nextDouble() * .6), p = Math.toRadians(s.pitch);
                    flame(s.x, s.y, s.z, -Math.sin(b) * v * Math.cos(p), -Math.sin(p) * v + r(.03), Math.cos(b) * v * Math.cos(p), .5f, 9 + RAND.nextInt(5));
                }
                if (age % 2 == 0) soot(s.x - Math.sin(a) * s.a * .6, s.y + .3, s.z + Math.cos(a) * s.a * .6, .05, .8f, 0x2A2725, 14);
                break;
            case PILLAR:
                for (int i = 0; i < 4; i++) {
                    double b = RAND.nextDouble() * 6.283, d = Math.sqrt(RAND.nextDouble()) * s.a;
                    flame(s.x + Math.cos(b) * d, s.y + .2, s.z + Math.sin(b) * d, 0, s.b / 12 * (.6 + RAND.nextDouble() * .7), 0, .5f, 12);
                }
                break;
            case HUSH:
                if (age % 2 == 0) {
                    double b = RAND.nextDouble() * 6.283, d = Math.sqrt(RAND.nextDouble()) * s.a;
                    Mote m = mote(PUFF, s.x + Math.cos(b) * d, s.y + 1.6 + RAND.nextDouble(), s.z + Math.sin(b) * d, 0, -.03, 0, .35f, 0xAAA396, 34);
                    m.drag = 1;
                    m.alpha = .35f;
                    m.grow = .5f;
                }
                break;
            case AURA:
                for (int i = 0; i < 2; i++) {
                    Mote m = mote(FLECK, s.x + r(.4), s.y + .3 + RAND.nextDouble() * 1.3, s.z + r(.4), r(.01), .05, r(.01), .07f, s.color, 14);
                    m.lit = true;
                }
                if (age % 4 == 0) soot(s.x + r(.3), s.y + 1.4, s.z + r(.3), .02, .3f, 0x3A2420, 12);
                break;
            case STORM: {
                for (int i = 0; i < 2; i++) {
                    double b = RAND.nextDouble() * 6.283, d = Math.sqrt(RAND.nextDouble()) * 2.6;
                    Mote m = mote(PUFF, s.x + Math.cos(b) * d, s.y + 4.1 + r(.25), s.z + Math.sin(b) * d, -Math.sin(b) * .05, 0, Math.cos(b) * .05, 1.2f, RAND.nextInt(3) == 0 ? 0x6F7770 : 0x454C48, 26);
                    m.alpha = .75f;
                    m.drag = 1;
                    m.turn = RAND.nextFloat() * 360;
                }
                break;
            }
            case CHANDELIER:
                if (age < s.ticks) {
                    double h = drop(s, age);
                    for (int i = 0; i < 3; i++) {
                        double b = RAND.nextDouble() * 6.283;
                        flame(s.x + Math.cos(b) * 2.1, s.y + h + .7, s.z + Math.sin(b) * 2.1, 0, .12, 0, .25f, 8);
                    }
                } else if (age == s.ticks) {
                    for (int i = 0; i < 60; i++) {
                        double b = RAND.nextDouble() * 6.283, v = .15 + RAND.nextDouble() * .4;
                        flame(s.x, s.y + .4, s.z, Math.cos(b) * v, .05 + RAND.nextDouble() * .2, Math.sin(b) * v, .55f, 14 + RAND.nextInt(8));
                    }
                    chips(22, s.x, s.y + .4, s.z, .32, .4, CHIP, IRON, .17f);
                    chips(12, s.x, s.y + .4, s.z, .3, .45, DROP, 0xE9E1CC, .1f);
                    for (int i = 0; i < 9; i++) soot(s.x + r(1.5), s.y + .6, s.z + r(1.5), .1, 1.6f, 0x2A2725, 26);
                    Kick.add(.8f, 0);
                }
                break;
            case RAIN:
                if (age < s.ticks && age % 5 == 0) Sounds.at(s.x + r(s.a), s.y, s.z + r(s.a), "loose", .35f, 1.5f);
                break;
            case POST:
                if (age % 20 == 0) {
                    Sounds.at(s.x, s.y + 1, s.z, "bell", .55f, 1.6f);
                    for (int i = 0; i < 8; i++) {
                        double b = RAND.nextDouble() * 6.283, d = Math.sqrt(RAND.nextDouble()) * s.a;
                        Mote m = mote(STAR, s.x + Math.cos(b) * d, s.y + .1, s.z + Math.sin(b) * d, 0, .05, 0, .09f, BRASS, 22);
                        m.drag = 1;
                    }
                }
                break;
            default:
        }
    }

    /** Height of the falling chandelier: slow off the rope, then not. */
    private static double drop(Show s, float age) {
        float f = Math.min(1, age / s.ticks);
        return 13 * (1 - f * f) + .2;
    }

    // ---- drawing

    /** A sprite facing the way the current space faces. x and y are its middle. */
    static void square(int sprite, float x, float y, float w, float h, int color, float alpha) {
        float u = sprite % 4 / 4f, v = sprite / 4 / 4f, e = .25f / 32;
        int a = (int) (Draw.clamp(alpha, 0, 1) * 255), cr = color >> 16 & 255, cg = color >> 8 & 255, cb = color & 255;
        Tessellator t = Tessellator.getInstance();
        WorldRenderer r = t.getWorldRenderer();
        r.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR);
        r.pos(x - w / 2, y - h / 2, 0).tex(u + e, v + .25f - e).color(cr, cg, cb, a).endVertex();
        r.pos(x + w / 2, y - h / 2, 0).tex(u + .25f - e, v + .25f - e).color(cr, cg, cb, a).endVertex();
        r.pos(x + w / 2, y + h / 2, 0).tex(u + .25f - e, v + e).color(cr, cg, cb, a).endVertex();
        r.pos(x - w / 2, y + h / 2, 0).tex(u + e, v + e).color(cr, cg, cb, a).endVertex();
        t.draw();
    }

    static void render(Minecraft mc, float partial) {
        Entity v = mc.getRenderViewEntity();
        if (v == null) return;
        boolean hands = false;
        for (Hands h : Hands.all()) if (h.stars > 0 || h.hum() > .02f) hands = true;
        if (SHOWS.isEmpty() && motes == 0 && !hands) return;
        camX = v.lastTickPosX + (v.posX - v.lastTickPosX) * partial;
        camY = v.lastTickPosY + (v.posY - v.lastTickPosY) * partial;
        camZ = v.lastTickPosZ + (v.posZ - v.lastTickPosZ) * partial;
        float now = ClientState.now();

        mc.entityRenderer.disableLightmap();
        GlStateManager.pushMatrix();
        GlStateManager.disableLighting();
        GlStateManager.disableCull();
        GlStateManager.enableDepth();
        GlStateManager.enableBlend();
        GlStateManager.disableAlpha();
        GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO);
        GlStateManager.shadeModel(GL11.GL_SMOOTH);

        // Solid things first.
        GlStateManager.disableTexture2D();
        open(DefaultVertexFormats.POSITION_COLOR);
        for (int i = 0; i < SHOWS.size(); i++) solid(mc.theWorld, SHOWS.get(i), now);
        Tessellator.getInstance().draw();

        GlStateManager.depthMask(false);
        GlStateManager.enableTexture2D();
        GlStateManager.enablePolygonOffset();
        GlStateManager.doPolygonOffset(-1, -2);
        mc.getTextureManager().bindTexture(CRACK);
        open(DefaultVertexFormats.POSITION_TEX_COLOR);
        for (int i = 0; i < SHOWS.size(); i++) if (SHOWS.get(i).kind == Fx.CRACK) crack(SHOWS.get(i), now);
        Tessellator.getInstance().draw();
        mc.getTextureManager().bindTexture(SHEET);
        open(DefaultVertexFormats.POSITION_TEX_COLOR);
        for (int i = 0; i < SHOWS.size(); i++) floor(SHOWS.get(i), now);
        Tessellator.getInstance().draw();
        GlStateManager.doPolygonOffset(0, 0);
        GlStateManager.disablePolygonOffset();
        open(DefaultVertexFormats.POSITION_TEX_COLOR);
        for (int i = 0; i < motes; i++) if (!MOTES[i].bright) draw(mc.theWorld, MOTES[i], partial);
        Tessellator.getInstance().draw();

        GlStateManager.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
        GlStateManager.disableFog();
        open(DefaultVertexFormats.POSITION_TEX_COLOR);
        for (int i = 0; i < motes; i++) if (MOTES[i].bright) draw(mc.theWorld, MOTES[i], partial);
        for (int i = 0; i < SHOWS.size(); i++) shine(SHOWS.get(i), now);
        for (Hands h : Hands.all()) if (h.stars > 0) stars(mc.theWorld.getEntityByID(h.id), h, partial, now);
        Tessellator.getInstance().draw();
        GlStateManager.disableTexture2D();
        open(DefaultVertexFormats.POSITION_COLOR);
        for (int i = 0; i < SHOWS.size(); i++) glow(SHOWS.get(i), now);
        for (Hands h : Hands.all()) if (h.hum() > .02f) beam(mc, mc.theWorld.getEntityByID(h.id), h, partial, now);
        Tessellator.getInstance().draw();
        out = null;

        GlStateManager.enableTexture2D();
        GlStateManager.shadeModel(GL11.GL_FLAT);
        GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO);
        GlStateManager.depthMask(true);
        GlStateManager.enableAlpha();
        GlStateManager.disableBlend();
        GlStateManager.enableCull();
        GlStateManager.color(1, 1, 1, 1);
        GlStateManager.popMatrix();
    }

    private static void open(net.minecraft.client.renderer.vertex.VertexFormat f) {
        out = Tessellator.getInstance().getWorldRenderer();
        out.begin(GL11.GL_QUADS, f);
    }

    private static void color(int rgb) {
        red = rgb >> 16 & 255;
        green = rgb >> 8 & 255;
        blue = rgb & 255;
    }

    private static void at(double x, double y, double z, float a) {
        out.pos(x - camX, y - camY, z - camZ).color(red, green, blue, (int) (Draw.clamp(a, 0, 1) * 255)).endVertex();
    }

    private static void tex(double x, double y, double z, double u, double v, float a) {
        out.pos(x - camX, y - camY, z - camZ).tex(u, v).color(red, green, blue, (int) (Draw.clamp(a, 0, 1) * 255)).endVertex();
    }

    /** How bright a spot is, for things that do not make their own light. */
    private static float light(World w, double x, double y, double z) {
        return .3f + .7f * w.getLightBrightness(new BlockPos(x, y, z));
    }

    private static void facing(int sprite, double x, double y, double z, float w, float h, float turn, float a) {
        double u = sprite % 4 / 4.0 + .004, v = sprite / 4 / 4.0 + .004, s = .242;
        double c = Math.cos(Math.toRadians(turn)), n = Math.sin(Math.toRadians(turn));
        double rx = ActiveRenderInfo.getRotationX(), rz = ActiveRenderInfo.getRotationZ(), ux = ActiveRenderInfo.getRotationYZ(), uy = ActiveRenderInfo.getRotationXZ(), uz = ActiveRenderInfo.getRotationXY();
        for (int i = 0; i < 4; i++) {
            double p = (i == 1 || i == 2 ? 1 : -1) * w / 2, q = (i > 1 ? 1 : -1) * h / 2, e = p * c - q * n, f = p * n + q * c;
            tex(x + rx * e + ux * f, y + uy * f, z + rz * e + uz * f, i == 1 || i == 2 ? u + s : u, i > 1 ? v : v + s, a);
        }
    }

    private static void draw(World w, Mote m, float partial) {
        float t = (m.age + partial) / m.life;
        if (t >= 1) return;
        double x = m.px + (m.x - m.px) * partial, y = m.py + (m.y - m.py) * partial, z = m.pz + (m.z - m.pz) * partial;
        color(m.lit ? m.color : Draw.mix(0, m.color, light(w, x, y, z)));
        float s = m.size * (1 + m.grow * t), a = m.alpha * (t < .6f ? 1 : (1 - t) / .4f);
        if (m.sprite == SPARK) {
            // Lies along its own flight.
            double vx = m.vx, vy = m.vy, vz = m.vz, sp = Math.sqrt(vx * vx + vy * vy + vz * vz);
            double rx = ActiveRenderInfo.getRotationX(), rz = ActiveRenderInfo.getRotationZ(), ux = ActiveRenderInfo.getRotationYZ(), uy = ActiveRenderInfo.getRotationXZ(), uz = ActiveRenderInfo.getRotationXY();
            float turn = sp < .01 ? 0 : (float) Math.toDegrees(Math.atan2(vx * ux + vy * uy + vz * uz, vx * rx + vz * rz)) - 90;
            facing(SPARK, x, y, z, s, s * (1.6f + (float) sp * 9), turn, a);
        } else facing(m.sprite, x, y, z, s, m.sprite == FLAME ? s * 1.3f : s, m.turn + m.spin * partial, a);
    }

    // ---- shapes

    private static void crack(Show s, float now) {
        float age = now - s.start, f = Math.min(1, age / 3), left = Draw.clamp((s.ticks - age) / 14, 0, 1);
        // Split hot, it glows and then goes out.
        color(s.b > 0 ? Draw.mix(0xF08A3C, 0x120D0A, Math.min(1, age / 22)) : 0x0E1110);
        patch(s, s.a * (.6f + .4f * f) * 1.15f, .85f * left, 0, 1, 0, 1);
    }

    private static void patch(Show s, double r, float a, double u0, double u1, double v0, double v1) {
        double t = (s.seed & 1023) / 1023.0 * 6.283, c = Math.cos(t) * r, n = Math.sin(t) * r, y = s.y + .03;
        tex(s.x - c + n, y, s.z - n - c, u0, v0, a);
        tex(s.x + c + n, y, s.z + n - c, u1, v0, a);
        tex(s.x + c - n, y, s.z + n + c, u1, v1, a);
        tex(s.x - c - n, y, s.z - n + c, u0, v1, a);
    }

    /** Things lying flat. */
    private static void floor(Show s, float now) {
        float age = now - s.start, left = Draw.clamp((s.ticks - age) / 10, 0, 1), in = Math.min(1, age / 4);
        Random r = new Random(s.seed);
        World w = Minecraft.getMinecraft().theWorld;
        switch (s.kind) {
            case HUSH:
                color(0x15191A);
                patch(s, s.a * 1.25, .75f * left * in, .004, .246, .004, .246);
                patch(s, s.a * 1.25, .75f * left * in, .004, .246, .004, .246);
                break;
            case LIME: {
                float l = light(w, s.x, s.y + 1, s.z);
                for (int i = 0; i < 16; i++) {
                    double a = r.nextDouble() * 6.283, d = Math.sqrt(r.nextDouble()) * s.a * .82, z = .55 + r.nextDouble() * .7;
                    color(Draw.mix(0, r.nextInt(3) == 0 ? 0xFBFAF0 : 0xD8D3BC, l));
                    lay(PUFF, s.x + Math.cos(a) * d * in, s.y + .03 + i * .002, s.z + Math.sin(a) * d * in, z * (.6 + .4 * in), a, .95f * left);
                }
                break;
            }
            case WREATH: {
                int n = Math.round(s.a * 20);
                for (int i = 0; i < n; i++) {
                    float f = (float) i / n;
                    // Laid down leaf by leaf, all the way round.
                    if (f > age / 9) break;
                    double a = f * 6.283, d = s.a * (.88 + r.nextDouble() * .14), q = r.nextDouble();
                    color(Draw.mix(0, q < .16 ? 0xE9E1CC : q < .5 ? 0x5C8056 : 0x3E5A3C, light(w, s.x + Math.cos(a) * d, s.y + 1, s.z + Math.sin(a) * d)));
                    lay(q < .16 ? STAR : LEAF, s.x + Math.cos(a) * d, s.y + .03 + (i & 3) * .004, s.z + Math.sin(a) * d, q < .16 ? .34 : .5, a + (i % 2 == 0 ? .5 : -.5) + 1.57, left);
                }
                break;
            }
            default:
        }
    }

    private static void lay(int sprite, double x, double y, double z, double half, double turn, float a) {
        double u = sprite % 4 / 4.0 + .004, v = sprite / 4 / 4.0 + .004, s = .242, c = Math.cos(turn) * half, n = Math.sin(turn) * half;
        tex(x - c + n, y, z - n - c, u, v, a);
        tex(x + c + n, y, z + n - c, u + s, v, a);
        tex(x + c - n, y, z + n + c, u + s, v + s, a);
        tex(x - c - n, y, z - n + c, u, v + s, a);
    }

    /** Sprites that shine. */
    private static void shine(Show s, float now) {
        float age = now - s.start, t = age / s.ticks;
        if (t >= 1) return;
        switch (s.kind) {
            case CUT: {
                double yaw = Math.toRadians(s.yaw), roll = Math.toRadians(s.b), half = s.a / 2;
                double cx = Math.cos(yaw), cz = Math.sin(yaw), ux = Math.cos(roll), uy = Math.sin(roll);
                // Along the cut, and across it: the sheet's crescent opens outwards.
                double ax = cx * ux * half, ay = uy * half, az = cz * ux * half, fx = -Math.sin(yaw) * half * .8, fz = Math.cos(yaw) * half * .8;
                double bx = -cx * uy * half * .5 + fx, by = ux * half * .5, bz = -cz * uy * half * .5 + fz;
                color(s.color);
                float a = (1 - t) * .7f;
                double u = .254, v = .504, w = .242;
                tex(s.x - ax - bx, s.y - ay - by, s.z - az - bz, u, v, a);
                tex(s.x + ax - bx, s.y + ay - by, s.z + az - bz, u + w, v, a);
                tex(s.x + ax + bx, s.y + ay + by, s.z + az + bz, u + w, v + w, a);
                tex(s.x - ax + bx, s.y - ay + by, s.z - az + bz, u, v + w, a);
                break;
            }
            case PEAL:
                color(s.color);
                for (int i = 0; i < 3; i++) {
                    float f = t * 1.3f - i * .16f;
                    if (f <= 0 || f >= 1) continue;
                    float d = s.a * 2 * (.3f + f);
                    facing(HOOP, s.x, s.y + 1.1, s.z, d, d, 0, (1 - f) * (s.b < 0 ? .5f : .9f));
                }
                break;
            case PILLAR:
                color(FIRE);
                facing(GLOW, s.x, s.y + s.b * .4, s.z, s.a * 3.4f, s.b * 1.5f, 0, .5f * (1 - t));
                break;
            case POST:
                color(BRASS);
                facing(GLOW, s.x, s.y + 1.3, s.z, 1.6f, 1.6f, 0, .3f);
                break;
            case CHANDELIER: {
                double h = drop(s, age);
                color(FIRE);
                facing(GLOW, s.x, s.y + h + .6, s.z, 7, 5, 0, .45f);
                for (int i = 0; i < 10; i++) {
                    double a = i * .6283 + .3;
                    facing(FLAME, s.x + Math.cos(a) * 2.1, s.y + h + .92, s.z + Math.sin(a) * 2.1, .3f, .45f, 0, 1);
                }
                break;
            }
            default:
        }
    }

    /** Untextured light: rings, arcs, the ghost of a bell. */
    private static void glow(Show s, float now) {
        float age = now - s.start, t = age / s.ticks;
        if (t >= 1) return;
        float ease = 1 - (1 - t) * (1 - t);
        color(s.color);
        switch (s.kind) {
            case RING: {
                double r = s.a * (.15 + .85 * ease), in = Math.max(0, r - .35 - .5 * (1 - t));
                float a = (1 - t) * .9f;
                arc(s, in, r, s.y + .04, 0, 360, 0, a);
                wall(s, r, s.y, s.b * (1 - t * .6), a * .7f);
                break;
            }
            case BELL: {
                float a = (t < .2f ? t * 5 : (1 - t) / .8f) * .5f;
                double k = 1 + .12 * ease;
                for (int i = 0; i < PROFILE.length - 1; i++) {
                    float band = i == PROFILE.length - 2 || i == 5 ? 1.7f : .8f;
                    lathe(s.x, s.y + .05, s.z, s.a * k, s.b, i, 0, 18, a * band * .55f, a * band);
                }
                break;
            }
            case GATHER:
                for (int i = 0; i < 3; i++) {
                    float f = t * 1.25f - i * .1f;
                    if (f <= 0 || f >= 1) continue;
                    double r = 1.6 + (s.a - 1.6) * (1 - f * f);
                    arc(s, r - .1, r + .55, s.y + .15 + i * .35, s.yaw + 90 - s.b, s.yaw + 90 + s.b, .6f * (1 - f * .6f), 0);
                }
                break;
            case WHIRL: {
                double base = -now * 58;
                float a = Math.min(1, (s.ticks - age) / 6) * .55f;
                for (int i = 0; i < 2; i++) {
                    for (int j = 0; j < 9; j++) {
                        double from = base + i * 180 + j * 16;
                        float a0 = a * (1 - j / 9f);
                        arc(s, s.a * .45, s.a, s.y + .95 + .12 * Math.sin(now * .5 + i * 3), from, from + 16, a0 * .1f, a0);
                    }
                }
                break;
            }
            case HUSH: {
                float a = .38f * Math.min(1, age / 5) * Math.min(1, (s.ticks - age) / 10);
                color(0xAAA396);
                for (int i = 0; i < 3; i++) {
                    // Rings that shrink: sound going in and not coming out.
                    double f = (age * .03 + i / 3.0) % 1, r = s.a * (1 - f);
                    arc(s, Math.max(0, r - .12), r, s.y + .05, 0, 360, 0, a * 2.2f * (float) (1 - f));
                }
                wall(s, s.a, s.y, 1.1, a);
                break;
            }
            case POST: {
                float f = age % 20 / 20;
                arc(s, s.a * f * .93, s.a * f, s.y + .05, 0, 360, 0, (1 - f) * .6f);
                arc(s, s.a - .07, s.a, s.y + .05, 0, 360, .3f, .3f);
                break;
            }
            case THREAD:
                ribbon(s.x, s.y, s.z, s.bx, s.by, s.bz, s.a, (1 - t) * .9f);
                break;
            default:
        }
    }

    /** Part of a flat ring. */
    private static void arc(Show s, double in, double out, double y, double from, double to, float aIn, float aOut) {
        int n = Math.max(2, (int) Math.ceil((to - from) / 10));
        double st = Math.toRadians(from), d = Math.toRadians(to - from) / n;
        for (int i = 0; i < n; i++) {
            double c0 = Math.cos(st + i * d), s0 = Math.sin(st + i * d), c1 = Math.cos(st + (i + 1) * d), s1 = Math.sin(st + (i + 1) * d);
            at(s.x + c0 * in, y, s.z + s0 * in, aIn);
            at(s.x + c1 * in, y, s.z + s1 * in, aIn);
            at(s.x + c1 * out, y, s.z + s1 * out, aOut);
            at(s.x + c0 * out, y, s.z + s0 * out, aOut);
        }
    }

    private static void wall(Show s, double r, double y, double h, float a) {
        for (int i = 0; i < 36; i++) {
            double a0 = i * Math.PI / 18, a1 = (i + 1) * Math.PI / 18;
            at(s.x + Math.cos(a0) * r, y, s.z + Math.sin(a0) * r, a);
            at(s.x + Math.cos(a1) * r, y, s.z + Math.sin(a1) * r, a);
            at(s.x + Math.cos(a1) * r, y + h, s.z + Math.sin(a1) * r, 0);
            at(s.x + Math.cos(a0) * r, y + h, s.z + Math.sin(a0) * r, 0);
        }
    }

    /** Half the outline of a church bell, crown to lip: radius and height as shares of the whole. */
    private static final double[][] PROFILE = {{.08, 1}, {.36, .98}, {.5, .9}, {.55, .75}, {.6, .5}, {.68, .3}, {.8, .15}, {1, 0}};

    private static void lathe(double x, double y, double z, double r, double h, int band, double lean, int sides, float a0, float a1) {
        double[] p = PROFILE[band], q = PROFILE[band + 1];
        for (int i = 0; i < sides; i++) {
            double b0 = i * 2 * Math.PI / sides, b1 = (i + 1) * 2 * Math.PI / sides;
            at(x + Math.cos(b0) * p[0] * r + (p[1] - 1) * lean, y + p[1] * h, z + Math.sin(b0) * p[0] * r, a0);
            at(x + Math.cos(b1) * p[0] * r + (p[1] - 1) * lean, y + p[1] * h, z + Math.sin(b1) * p[0] * r, a0);
            at(x + Math.cos(b1) * q[0] * r + (q[1] - 1) * lean, y + q[1] * h, z + Math.sin(b1) * q[0] * r, a1);
            at(x + Math.cos(b0) * q[0] * r + (q[1] - 1) * lean, y + q[1] * h, z + Math.sin(b0) * q[0] * r, a1);
        }
    }

    private static void ribbon(double ax, double ay, double az, double bx, double by, double bz, double w, float a) {
        double dx = bx - ax, dy = by - ay, dz = bz - az, cx = camX - (ax + bx) / 2, cy = camY + 1.6 - (ay + by) / 2, cz = camZ - (az + bz) / 2;
        double sx = dy * cz - dz * cy, sy = dz * cx - dx * cz, sz = dx * cy - dy * cx, k = w / Math.max(1e-6, Math.sqrt(sx * sx + sy * sy + sz * sz));
        sx *= k;
        sy *= k;
        sz *= k;
        for (int i = -1; i <= 1; i += 2) {
            at(ax + sx * i, ay + sy * i, az + sz * i, 0);
            at(bx + sx * i, by + sy * i, bz + sz * i, 0);
            at(bx, by, bz, a);
            at(ax, ay, az, a);
        }
    }

    // ---- solid shapes

    private static void solid(World w, Show s, float now) {
        float age = now - s.start;
        switch (s.kind) {
            case SPIKES: {
                Random r = new Random(s.seed);
                double a = Math.toRadians(s.yaw), fx = -Math.sin(a), fz = Math.cos(a);
                int n = (int) (s.a * 2.2);
                float left = Math.min(1, (s.ticks - age) / 8), l = light(w, s.x, s.y + 1, s.z);
                for (int i = 0; i < n; i++) {
                    double d = (i + r.nextDouble()) / n * s.a, side = (r.nextDouble() - .5) * 2 * s.b, tall = (.7 + r.nextDouble() * .8) * (1 - Math.abs(side) / s.b * .4) * (.75 + .5 * d / s.a);
                    double lx = r.nextDouble() * .5 - .25, half = .11 + r.nextDouble() * .1;
                    float up = Draw.clamp((age - (float) d * .7f) / 2, 0, 1) * left;
                    if (up > 0) spike(s.x + fx * d - fz * side, s.y, s.z + fz * d + fx * side, half, tall * up, fx * .25 - fz * (side * .3 + lx), fz * .25 + fx * (side * .3 + lx), l);
                }
                break;
            }
            case POST: {
                float l = light(w, s.x, s.y + 1, s.z), swing = Pose.sin(age * .314f) * .3f;
                stick(s.x - .5, s.y, s.z, .06, 1.75, 0x6F5030, l);
                box(s.x - .62, s.y + 1.7, s.z - .06, s.x + .3, s.y + 1.82, s.z + .06, 0x8B6A40, l);
                box(s.x - .8, s.y, s.z - .25, s.x - .2, s.y + .08, s.z + .25, 0x4A534E, l);
                for (int i = 0; i < PROFILE.length - 1; i++) {
                    color(Draw.mix(0, i == PROFILE.length - 2 ? 0xF0CF8A : i % 2 == 0 ? 0x8A6236 : 0xC4935A, l));
                    lathe(s.x, s.y + 1.05, s.z, .34, .62, i, swing, 10, 1, 1);
                }
                break;
            }
            case CHANDELIER: {
                double h = age < s.ticks ? drop(s, age) : -.05, tip = age < s.ticks ? 0 : .22;
                float left = age < s.ticks ? 1 : Math.min(1, (s.ticks + 60 - age) / 12);
                if (left <= 0) return;
                hoop(s.x, s.y + h, s.z, 2.1, .16, tip, 0x3A423E, left);
                hoop(s.x, s.y + h + .75, s.z, 1.05, .12, tip, 0x4A534E, left);
                for (int i = 0; i < 10; i++) {
                    double a = i * .6283 + .3, cx = s.x + Math.cos(a) * 2.1, cz = s.z + Math.sin(a) * 2.1, cy = s.y + h + .12 + Math.cos(a) * tip * 2.1;
                    box(cx - .08, cy, cz - .08, cx + .08, cy + .5 * left, cz + .08, 0xE9E1CC, 1);
                    if (i % 2 == 0) bar(cx, cy, cz, s.x, s.y + h + 1.6, s.z, .04, 0x2B322F);
                }
                if (age < s.ticks) bar(s.x, s.y + h + 1.6, s.z, s.x, s.y + h + 4, s.z, .05, 0xB79C6E);
                break;
            }
            case RAIN: {
                Random r = new Random(s.seed);
                float l = light(w, s.x, s.y + 1, s.z);
                int n = s.ticks * 2;
                for (int i = 0; i < n; i++) {
                    double a = r.nextDouble() * 6.283, d = Math.sqrt(r.nextDouble()) * s.a, x = s.x + Math.cos(a) * d, z = s.z + Math.sin(a) * d, lx = r.nextDouble() * .3 - .5, lz = r.nextDouble() * .3 - .15;
                    float t = age - i * .5f;
                    if (t < -6 || t > 22) continue;
                    double y = s.y + (t < 0 ? -t * 1.7 : 0), f = t > 16 ? (22 - t) / 6 : 1;
                    bar(x, y - .1, z, x + lx * f, y + 1.05 * f, z + lz * f, .025, Draw.mix(0, 0xB27A45, l));
                    bar(x + lx * f * .75, y + .8 * f, z + lz * f * .75, x + lx * f * 1.05, y + 1.1 * f, z + lz * f * 1.05, .075, Draw.mix(0, 0xE9E1CC, l));
                    if (t < 0) {
                        color(0xE9E1CC);
                        at(x + lx - .03, y + 1.1, z + lz, .35f);
                        at(x + lx + .03, y + 1.1, z + lz, .35f);
                        at(x + lx * 2.2, y + 3.2, z + lz * 2.2, 0);
                        at(x + lx * 2.2, y + 3.2, z + lz * 2.2, 0);
                    }
                }
                break;
            }
            default:
        }
    }

    private static void spike(double x, double y, double z, double r, double h, double lx, double lz, float l) {
        int[] shade = {0xF0FBFB, 0xC9E4EA, 0x8FB6C4, 0xB4D6DF};
        for (int i = 0; i < 4; i++) {
            double a0 = i * Math.PI / 2 + .4, a1 = a0 + Math.PI / 2;
            color(Draw.mix(0, shade[i], l));
            at(x + Math.cos(a0) * r, y, z + Math.sin(a0) * r, 1);
            at(x + Math.cos(a1) * r, y, z + Math.sin(a1) * r, 1);
            at(x + lx * h, y + h, z + lz * h, 1);
            at(x + lx * h, y + h, z + lz * h, 1);
        }
    }

    private static void stick(double x, double y, double z, double half, double h, int c, float l) {
        box(x - half, y, z - half, x + half, y + h, z + half, c, l);
    }

    private static void box(double x0, double y0, double z0, double x1, double y1, double z1, int c, float l) {
        color(Draw.mix(0, c, l));
        at(x0, y1, z0, 1); at(x0, y1, z1, 1); at(x1, y1, z1, 1); at(x1, y1, z0, 1);
        color(Draw.mix(0, c, l * .8f));
        at(x0, y0, z0, 1); at(x0, y1, z0, 1); at(x1, y1, z0, 1); at(x1, y0, z0, 1);
        at(x0, y0, z1, 1); at(x1, y0, z1, 1); at(x1, y1, z1, 1); at(x0, y1, z1, 1);
        color(Draw.mix(0, c, l * .6f));
        at(x0, y0, z0, 1); at(x0, y0, z1, 1); at(x0, y1, z1, 1); at(x0, y1, z0, 1);
        at(x1, y0, z0, 1); at(x1, y1, z0, 1); at(x1, y1, z1, 1); at(x1, y0, z1, 1);
    }

    /** A square rod between two points. */
    private static void bar(double ax, double ay, double az, double bx, double by, double bz, double half, int c) {
        for (int i = 0; i < 2; i++) {
            double ox = i == 0 ? half : 0, oz = i == 0 ? 0 : half;
            color(i == 0 ? c : Draw.mix(c, 0, .3f));
            at(ax - ox, ay, az - oz, 1);
            at(ax + ox, ay, az + oz, 1);
            at(bx + ox, by, bz + oz, 1);
            at(bx - ox, by, bz - oz, 1);
        }
    }

    private static void hoop(double x, double y, double z, double r, double h, double tip, int c, float left) {
        for (int i = 0; i < 14; i++) {
            double a0 = i * Math.PI / 7, a1 = (i + 1) * Math.PI / 7;
            color(Draw.mix(c, 0x8A6236, i % 2 == 0 ? .15f : .35f));
            for (int k = 0; k < 2; k++) {
                double q = k == 0 ? r : r - .12, y0 = y + Math.cos(a0) * tip * r, y1 = y + Math.cos(a1) * tip * r;
                at(x + Math.cos(a0) * q, y0, z + Math.sin(a0) * q, 1);
                at(x + Math.cos(a1) * q, y1, z + Math.sin(a1) * q, 1);
                at(x + Math.cos(a1) * q, y1 + h * left, z + Math.sin(a1) * q, 1);
                at(x + Math.cos(a0) * q, y0 + h * left, z + Math.sin(a0) * q, 1);
            }
        }
    }

    // ---- what the staves hold in the air

    private static void stars(Entity e, Hands h, float partial, float now) {
        if (e == null) return;
        double x = e.lastTickPosX + (e.posX - e.lastTickPosX) * partial, y = e.lastTickPosY + (e.posY - e.lastTickPosY) * partial, z = e.lastTickPosZ + (e.posZ - e.lastTickPosZ) * partial;
        float yaw = e.prevRotationYaw + (e.rotationYaw - e.prevRotationYaw) * partial;
        double[] p = new double[3];
        for (int i = 0; i < h.stars; i++) {
            Arms.starAt(i, h.stars, yaw, p);
            double bob = .05 * Math.sin(now * .2 + i * 1.7);
            float s = .3f + .05f * Pose.sin(now * .5f + i);
            color(0xF0CF8A);
            facing(GLOW, x + p[0], y + p[1] + bob, z + p[2], s * 2, s * 2, 0, .5f);
            color(0xFFF1C4);
            facing(STAR, x + p[0], y + p[1] + bob, z + p[2], s, s, now * 3 + i * 20, 1);
        }
    }

    /** The rod's hum: three strands plucked at different rates, tighter and louder the longer it holds. */
    private static void beam(Minecraft mc, Entity e, Hands h, float partial, float now) {
        if (e == null || h.type != WeaponType.VOID_REPEATER) return;
        double x = e.lastTickPosX + (e.posX - e.lastTickPosX) * partial, y = e.lastTickPosY + (e.posY - e.lastTickPosY) * partial, z = e.lastTickPosZ + (e.posZ - e.lastTickPosZ) * partial;
        double yaw = Math.toRadians(e.rotationYaw), pitch = Math.toRadians(e.rotationPitch), fx = -Math.sin(yaw) * Math.cos(pitch), fy = -Math.sin(pitch), fz = Math.cos(yaw) * Math.cos(pitch);
        boolean own = e == mc.thePlayer && mc.gameSettings.thirdPersonView == 0;
        double side = own ? .3 : .28, ahead = own ? 1.2 : 1.05;
        double ax = x + fx * ahead - Math.cos(yaw) * side, ay = y + (own ? e.getEyeHeight() - .1 : 1.62) + fy * ahead, az = z + fz * ahead - Math.sin(yaw) * side;
        double bx = h.beamX, by = h.beamY, bz = h.beamZ;
        Entity t = h.beamTarget >= 0 ? mc.theWorld.getEntityByID(h.beamTarget) : null;
        if (t != null) {
            bx = t.lastTickPosX + (t.posX - t.lastTickPosX) * partial;
            by = t.lastTickPosY + (t.posY - t.lastTickPosY) * partial + t.height * .55;
            bz = t.lastTickPosZ + (t.posZ - t.lastTickPosZ) * partial;
        }
        double dx = bx - ax, dy = by - ay, dz = bz - az, len = Math.max(.01, Math.sqrt(dx * dx + dy * dy + dz * dz)), flat = Math.max(.01, Math.sqrt(dx * dx + dz * dz));
        double sx = -dz / flat, sz = dx / flat;
        float f = h.hum();
        for (int k = 0; k < 3; k++) {
            color(k == 0 ? 0xF4EEDD : k == 1 ? 0xCBC4B4 : 0x8F9A93);
            double wave = (.05 + .09 * f) * (k + .6), px = ax, py = ay, pz = az;
            int n = 14;
            for (int i = 1; i <= n; i++) {
                double u = (double) i / n, env = Math.sin(u * Math.PI) * wave, q = Math.sin(u * (6 + k * 3) * Math.PI) * Math.cos(now * (1.9 + k * .7)) * env, v = Math.cos(u * (5 + k * 2) * Math.PI) * Math.sin(now * (1.6 + k * .6)) * env;
                double nx = ax + dx * u + sx * q, ny = ay + dy * u + v, nz = az + dz * u + sz * q;
                ribbon(px, py, pz, nx, ny, nz, (k == 0 ? .035 : .07) * (.6 + f), f * (k == 0 ? .95f : .4f));
                px = nx;
                py = ny;
                pz = nz;
            }
        }
        if (t != null) {
            color(0xF4EEDD);
            double r = t.width * .5 + .25 + .1 * Math.sin(now * 1.4);
            for (int i = 0; i < 12; i++) {
                double a0 = i * .5236 + now * .15, a1 = a0 + .5236;
                ribbon(bx + Math.cos(a0) * r, by, bz + Math.sin(a0) * r, bx + Math.cos(a1) * r, by, bz + Math.sin(a1) * r, .05, f * .5f);
            }
        }
    }
}
