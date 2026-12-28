package com.riftfall.client.weapon;

import com.riftfall.Riftfall;
import com.riftfall.client.ClientState;
import com.riftfall.client.Draw;
import com.riftfall.client.Feel;
import com.riftfall.core.Ability;
import com.riftfall.core.Fx;
import com.riftfall.core.Relic;
import com.riftfall.core.Relics;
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
    private static final ResourceLocation CRACK = new ResourceLocation(Riftfall.ID, "textures/entity/crack.png"), ROOTS = new ResourceLocation(Riftfall.ID, "textures/entity/roots.png"), GRAIN = new ResourceLocation(Riftfall.ID, "textures/entity/grain.png");
    /** Cells of the sheet, see fx() in tools/riftart/weapons.py. */
    static final int GLOW = 0, CHIP = 1, FLAME = 2, STAR = 3, PUFF = 4, LEAF = 5, ICE = 6, SPARK = 7, HOOP = 8, SLASH = 9, DROP = 10, FLECK = 11, PETAL = 12, BEE = 13, DAISY = 14, CELL = 15;
    private static final int FIRE = 0xF7A63C, RIME = 0xC9E4EA, SAP = 0xC0303A, LEAFY = 0x5E8C42, CURRENT = 0xE9E05B, SPORE = 0xB79BE0, WATER = 0x9CD0DC;
    private static final int MAX_SHOWS = 120, MAX_MOTES = 900;

    static final class Show {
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
        /** lit ignores the dark; bright adds to what is behind it as well; streak is drawn along its own flight in perspective. */
        boolean lit, bright, bounce, streak;
    }

    private static final List<Show> SHOWS = new ArrayList<Show>();
    private static final Mote[] MOTES = new Mote[MAX_MOTES];
    private static int motes;
    private static final Random RAND = new Random();

    private static WorldRenderer out;
    private static double camX, camY, camZ;
    private static int red, green, blue;
    private static boolean grain;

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
        if (once(s)) return;
        if (s.kind == Fx.PEAL) count(s);
        begin(s);
        if (SHOWS.size() >= MAX_SHOWS) SHOWS.remove(0);
        SHOWS.add(s);
    }

    /** Things with nothing to draw for longer than a moment, or that only matter to whoever they happen to. */
    private static boolean once(Show s) {
        Minecraft mc = Minecraft.getMinecraft();
        boolean me = mc.thePlayer != null && s.entity == mc.thePlayer.getEntityId();
        Entity e = s.entity < 0 ? null : mc.theWorld.getEntityByID(s.entity);
        switch (s.kind) {
            case IMPACT: impact(s); return true;
            case JOLT: Kick.at(s.x, s.y, s.z, s.a, s.b); return true;
            case QUIET: Feel.quiet(s.a, s.ticks); return true;
            case FELLED:
                Feel.flash(0xFFF0D8, .32f, 4);
                Kick.jolt(1.5f, 0);
                if (mc.thePlayer != null) Hands.of(mc.thePlayer).freeze(6);
                return true;
            case GUARD: {
                double a = Math.toRadians(s.yaw), x = s.x - Math.sin(a) * .8, z = s.z + Math.cos(a) * .8;
                if (s.a <= 0) {
                    sparks(7, x, s.y + 1.3, z, .2, 0xFFEFC4);
                    chips(3, x, s.y + 1.3, z, .12, .14, CHIP, 0xD8CDB0, .06f);
                    Sounds.at(s.x, s.y + 1.2, s.z, "clank", 1, .8f);
                }
                if (!me) return true;
                Feel.guard();
                Kick.jolt(s.a > 0 ? -.5f : .25f, s.a > 0 ? .5f : 0);
                if (s.a > 0) Hands.of(e).freeze(3);
                return true;
            }
            case FALL: if (me) Feel.fall(s.a > 0); return true;
            case SINK: Feel.sink(s.x, s.z, s.ticks); return true;
            case GRAFT:
                if (e != null) {
                    Relic[] all = Relics.all().toArray(new Relic[0]);
                    Hands.of(e).graft(s.color, s.b > 0 && s.b <= all.length ? all[(int) s.b - 1] : null);
                }
                if (me && s.a >= 2) Kick.jolt(-.4f, 0);
                return false;
            case AGAIN: if (me) Feel.again(s.color); return false;
            case BUFFER:
                Kick.at(s.x, s.y, s.z, 1.3f, 18);
                for (Hands h : Hands.all()) land(h, Ability.JUDGEMENT, s, 5);
                return false;
            case TRAM: if (me) Kick.jolt(-.5f, 0); return false;
            case AURA:
                if (!me) return false;
                Feel.paid();
                Kick.jolt(.8f, .4f);
                Sounds.at(s.x, s.y + 1, s.z, "boss.rumble", .7f, 1.4f);
                return false;
            default: return false;
        }
    }

    private static void land(Hands h, Ability a, Show s, double near) {
        Entity e = Minecraft.getMinecraft().theWorld.getEntityByID(h.id);
        if (e != null && e.getDistanceSq(s.x, s.y, s.z) < near * near) h.land(a);
    }

    // ---- told by the player's own hands

    public static void cast(Entity e, Ability a) {
        Hands.of(e).cast(a);
    }

    public static void furious(boolean on) {
        Entity e = Minecraft.getMinecraft().thePlayer;
        if (e != null) Hands.of(e).furious = on;
    }

    /** The floor going by at both edges of the picture. */
    public static void rush(Minecraft mc, float way) {
        Entity e = mc.thePlayer;
        double a = Math.toRadians(way), fx = -Math.sin(a), fz = Math.cos(a), look = Math.toRadians(e.rotationYaw), lx = -Math.sin(look), lz = Math.cos(look);
        int c = Draw.mix(stoneAt(mc.theWorld, e.posX, e.posY, e.posZ), 0xFFF8E8, .7f);
        for (int i = 0; i < 16; i++) {
            // To either side of whatever is being looked at, never across the middle of it.
            double side = (i % 2 == 0 ? 1 : -1) * (.9 + RAND.nextDouble() * .9), up = .1 + RAND.nextDouble() * 2.5, on = 1.3 + RAND.nextDouble() * 3.2;
            Mote m = mote(SPARK, e.posX + lx * on - lz * side + fx, e.posY + up, e.posZ + lz * on + lx * side + fz, -fx * (.42 + RAND.nextDouble() * .3), 0, -fz * (.42 + RAND.nextDouble() * .3), .07f + RAND.nextFloat() * .06f, c, 5 + RAND.nextInt(4));
            m.bright = false;
            m.streak = true;
            m.drag = .96f;
            m.alpha = .85f;
        }
        for (int i = 0; i < 9; i++) chips(1, e.posX + r(.3), e.posY + .08, e.posZ + r(.3), .07, .13, CHIP, c, .09f);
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

    /** Whoever hit it with a live insulator can read off the horns how much is stored in it. */
    private static void count(Show s) {
        Minecraft mc = Minecraft.getMinecraft();
        for (Hands h : Hands.all()) {
            Entity e = h.type == WeaponType.STORM_MACE ? mc.theWorld.getEntityByID(h.id) : null;
            if (e == null || e.getDistanceSq(s.x, s.y, s.z) > 100) continue;
            h.hummed = s.b < 0 ? Math.max(h.hummed, (int) -s.b) : 0;
            h.hummedFor = s.b < 0 ? 120 : 0;
        }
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
        m.lit = sprite == GLOW || sprite == FLAME || sprite == STAR || sprite == SPARK || sprite == HOOP || sprite == CELL || sprite == BEE || sprite == DAISY;
        m.bright = sprite == GLOW || sprite == SPARK || sprite == HOOP;
        m.bounce = false;
        m.streak = false;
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

    /** What has landed since the last tick: a crowd struck at once is one blow, not eight. */
    private static int hitTick, hits, kills;

    private static void impact(Show s) {
        Minecraft mc = Minecraft.getMinecraft();
        WeaponType[] weapons = WeaponType.values();
        Ability[] skills = Ability.values();
        int b = s.b < 0 ? -1 : (int) s.b, what = b < 0 ? -1 : b % Fx.FLAGS, flags = b < 0 ? 0 : b / Fx.FLAGS;
        WeaponType t = what < 0 || what >= weapons.length ? null : weapons[what];
        Ability a = what < Fx.SKILLS || what - Fx.SKILLS >= skills.length ? null : skills[what - Fx.SKILLS];
        boolean crit = (flags & Fx.CRIT) != 0, kill = (flags & Fx.KILL) != 0, far = (flags & Fx.FAR) != 0 || t != null && t.kind != WeaponType.Kind.MELEE;
        float w = s.a;
        if (hitTick != ClientState.tick) {
            hitTick = ClientState.tick;
            hits = kills = 0;
        }
        if (mc.thePlayer != null && s.color == mc.thePlayer.getEntityId()) {
            float felt = (far ? .5f : 1) * (crit ? 2 : 1) / (1 + hits);
            Kick.hit(w * felt);
            if (kill && kills == 0) Kick.jolt(far ? .35f : .6f, 0);
            // The arm stops for a moment in whatever it struck.
            if (!far && t != null) Hands.of(mc.thePlayer).freeze(kill ? 3 : (.5f + 2.4f * w) * (crit ? 1.5f : 1));
        }
        if (motes < MAX_MOTES * 3 / 4) {
            if (a != null) spray(s, a, w);
            else spray(s, t, w);
            int c = t == null ? a == null ? 0xFFFFFF : light(a) : Look.of(t).color;
            if (crit) {
                Mote m = mote(STAR, s.x, s.y, s.z, 0, 0, 0, 1.6f * (.45f + .5f * w), c, 5);
                m.turn = (float) r(12);
                m = mote(STAR, s.x, s.y, s.z, 0, 0, 0, .9f * (.45f + .5f * w), 0xFFFFFF, 4);
                m.turn = 45;
            }
            if (kill) {
                sparks(8, s.x, s.y, s.z, .32, Draw.mix(c, 0xFFF0D8, .5f));
                if (kills == 0) {
                    Mote m = mote(HOOP, s.x, s.y, s.z, 0, 0, 0, .5f, 0xFFF0D8, 6);
                    m.grow = 3.2f;
                    m.alpha = .8f;
                }
            }
        }
        Sounds.impact(s.x, s.y, s.z, w, t, a, hits++, crit);
        if (kill) Sounds.kill(s.x, s.y, s.z, kills++);
    }

    /** Three skills to a trade. */
    private static final int[] LIGHTS = {0xFFB070, 0xE86A4A, 0xE8FBFF, 0xFFFFFF, FIRE, CURRENT};

    /** The colour of the light a skill lands with. */
    private static int light(Ability a) {
        return LIGHTS[a.ordinal() / 3 % LIGHTS.length];
    }

    private static void spray(Show s, Ability a, float w) {
        Mote m = mote(GLOW, s.x, s.y, s.z, 0, 0, 0, .35f + .5f * w, light(a), 4);
        m.alpha = .7f;
        switch (a) {
            case SHIELD_RUSH:
                chips(5, s.x, s.y, s.z, .22, .22, CHIP, 0x35506E, .12f);
                sparks(5, s.x, s.y, s.z, .26, 0xFFC98A);
                break;
            case JUDGEMENT:
                chips(5, s.x, s.y, s.z, .22, .26, CHIP, 0x6A716B, .14f);
                sparks(5, s.x, s.y, s.z, .28, 0xFFB070);
                break;
            case WHIRLWIND:
                chips(3, s.x, s.y, s.z, .16, .16, CHIP, 0xB08A54, .09f);
                chips(3, s.x, s.y, s.z, .16, .18, LEAF, LEAFY, .12f);
                break;
            case CATACLYSM:
                chips(4, s.x, s.y, s.z, .16, .26, CHIP, 0x7A6244, .13f);
                chips(3, s.x, s.y, s.z, .14, .2, DROP, SAP, .1f);
                break;
            case VOLLEY:
            case VAULT:
            case ARROW_STORM:
                chips(4, s.x, s.y, s.z, .13, .14, CHIP, 0xC9A06A, .06f);
                sparks(2, s.x, s.y, s.z, .16, 0xE8FBFF);
                break;
            case SHADOWSTEP:
            case SMOKE_VEIL:
            case DEATH_BLOSSOM:
                chips(5, s.x, s.y, s.z, .14, .16, DROP, SAP, .1f);
                m = mote(STAR, s.x, s.y, s.z, 0, 0, 0, .55f, 0xFFFFFF, 4);
                m.turn = 45;
                break;
            case FIREBALL:
            case FLASH_STEP:
            case METEOR:
                for (int i = 0; i < 4; i++) flame(s.x, s.y, s.z, r(.1), .06, r(.1), .24f, 10);
                chips(2, s.x, s.y, s.z, .1, .12, DROP, 0xE8A030, .09f);
                break;
            default:
                sparks(6, s.x, s.y, s.z, .24, CURRENT);
        }
    }

    private static void spray(Show s, WeaponType t, float w) {
        if (t == null) {
            chips(4, s.x, s.y, s.z, .08, .1, CHIP, 0x7D857E, .07f);
            sparks(3, s.x, s.y, s.z, .12, 0xFFD98A);
            return;
        }
        Mote m = mote(GLOW, s.x, s.y, s.z, 0, 0, 0, .35f + .5f * w, Look.of(t).color, 4);
        m.alpha = .7f;
        switch (t) {
            case GALEBOW:
                chips(4, s.x, s.y, s.z, .13, .14, CHIP, 0xC9A06A, .06f);
                sparks(w > .8f ? 7 : 3, s.x, s.y, s.z, .2, 0xE8FBFF);
                break;
            case OATHBLADE:
                sparks(4, s.x, s.y, s.z, .2, 0xFF9A7A);
                chips(2, s.x, s.y, s.z, .1, .12, DROP, SAP, .09f);
                break;
            case GRAVEHAMMER:
                chips(6, s.x, s.y, s.z, .2, .22, CHIP, 0x6B736D, .13f);
                chips(7, s.x, s.y, s.z, .22, .28, DROP, WATER, .1f);
                break;
            case STORM_MACE:
                sparks(9, s.x, s.y, s.z, .26, CURRENT);
                break;
            case FROSTBRAND:
                chips(6, s.x, s.y, s.z, .13, .14, ICE, RIME, .13f);
                break;
            case TWIN_FANGS:
                chips(3, s.x, s.y, s.z, .08, .1, DROP, SAP, .08f);
                sparks(2, s.x, s.y, s.z, .16, 0xFFFFFF);
                break;
            case SOUL_SCYTHE:
                m = mote(SLASH, s.x, s.y, s.z, 0, 0, 0, .7f, 0xE4F2B0, 6);
                m.turn = (float) r(25);
                m.lit = true;
                chips(5, s.x, s.y, s.z, .12, .16, LEAF, LEAFY, .1f);
                break;
            case CINDER_STAFF:
                for (int i = 0; i < 5; i++) flame(s.x, s.y, s.z, r(.08), .05, r(.08), .22f, 10);
                chips(2, s.x, s.y, s.z, .08, .1, DROP, 0xE8A030, .09f);
                break;
            case WORLDSPLITTER:
                chips(5, s.x, s.y, s.z, .16, .18, CHIP, 0xB08A54, .1f);
                chips(2, s.x, s.y, s.z, .12, .16, LEAF, LEAFY, .12f);
                break;
            case VOID_REPEATER:
                chips(2, s.x, s.y, s.z, .05, .06, PETAL, SPORE, .08f);
                break;
            case STARWAND:
                sparks(5, s.x, s.y, s.z, .18, 0xDDF07E);
                break;
            default:
                sparks(5, s.x, s.y, s.z, .18, 0xE8FBFF);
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
                int sprite = Math.max(0, Math.min(CELL, (int) s.b));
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
                for (int i = 0; i < 10; i++) soot(s.x + r(s.a * .4), s.y + r(s.a * .5), s.z + r(s.a * .4), .035 * s.a, s.a * .8f, Draw.mix(s.color == 0 ? 0x55504A : s.color, 0x1C1A17, RAND.nextInt(4) * .2f), s.ticks);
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
                    Mote m = mote(i % 3 == 0 ? FLECK : LEAF, s.x - Math.sin(a) * d, s.y + .3 + RAND.nextDouble() * 1.4, s.z + Math.cos(a) * d, -Math.sin(a) * v * 1.4, .02, Math.cos(a) * v * 1.4, .15f, i % 4 == 0 ? 0xB4D86A : LEAFY, s.ticks);
                    m.spin = (float) r(24);
                    m.drag = .97f;
                }
                break;
            }
            case GRAFT:
                for (int i = 0; i < 14; i++) {
                    // In from all round, to where the hands are.
                    double a = RAND.nextDouble() * 6.283, d = 1.2 + RAND.nextDouble() * .7, h = s.y + .5 + RAND.nextDouble() * 1.6, v = d / 14;
                    Mote m = mote(i % 3 == 0 ? PETAL : FLECK, s.x + Math.cos(a) * d, h, s.z + Math.sin(a) * d, -Math.cos(a) * v, (s.y + 1.25 - h) / 14, -Math.sin(a) * v, i % 3 == 0 ? .13f : .08f, s.color, 14);
                    m.drag = 1;
                    m.lit = true;
                    m.spin = (float) r(14);
                }
                break;
            case AGAIN:
                sparks(16, s.x, s.y + 1.1, s.z, .3, s.color);
                break;
            case PEAL:
                if (s.b > 0) sparks(6 + (int) s.b * 3, s.x, s.y + 1, s.z, .3, s.color);
                break;
            case ROOTS:
                chips(5, s.x, s.y + .2, s.z, .1, .3, CHIP, stoneAt(w, s.x, s.y, s.z), .15f);
                chips(3, s.x, s.y + .2, s.z, .1, .26, DROP, SAP, .1f);
                break;
            case BUFFER:
                chips(18, s.x, s.y + .2, s.z, .3, .34, CHIP, 0x6A716B, .17f);
                sparks(22, s.x, s.y + .3, s.z, .4, 0xFFB070);
                break;
            case AURA:
                chips(9, s.x, s.y + 1.1, s.z, .16, .2, DROP, SAP, .12f);
                break;
            case LIME:
                for (int i = 0; i < 22; i++) {
                    double a = RAND.nextDouble() * 6.283, v = .1 + RAND.nextDouble() * .16;
                    chips(1, s.x + Math.cos(a) * .4, s.y + .3, s.z + Math.sin(a) * .4, v, .2, DROP, WATER, .13f);
                }
                break;
            case WIPE: {
                double a = Math.toRadians(s.yaw);
                for (int i = 0; i < 16; i++) {
                    double b = a + (i / 15.0 - .5) * 2;
                    Mote m = mote(DROP, s.x - Math.sin(b) * s.a, s.y + .05, s.z + Math.cos(b) * s.a, -Math.sin(b) * .03, .02, Math.cos(b) * .03, .1f, 0xD6F2F2, 18);
                    m.fall = .02f;
                    m.lit = true;
                }
                break;
            }
            case DAISY: {
                Mote m = mote(DAISY, s.x, s.y + s.b, s.z, 0, .012, 0, .75f * s.a, 0xFFFFFF, s.ticks);
                m.grow = .25f;
                m.drag = 1;
                m = mote(FLECK, s.x, s.y + s.b, s.z, 0, .012, 0, .5f * s.a, 0xF2C22E, s.ticks);
                m.grow = .25f;
                m.drag = 1;
                m.lit = true;
                sparks(8, s.x, s.y + s.b * .6, s.z, .2, CURRENT);
                for (int i = 0; i < 4; i++) chips(1, s.x, s.y + s.b, s.z, .08, .1, PETAL, 0xF4F2E6, .1f);
                break;
            }
            case BEELINE: {
                double dx = s.bx - s.x, dy = s.by - s.y, dz = s.bz - s.z;
                for (int i = 0; i < 22; i++) {
                    double u = i / 22.0;
                    Mote m = mote(BEE, s.x + dx * u, s.y + dy * u + r(.05), s.z + dz * u, dx * .012, dy * .012, dz * .012, .3f, 0xFFC95E, 12 + i / 2);
                    m.drag = 1;
                    if (i % 2 == 0) sparks(1, m.x, m.y, m.z, .05, FIRE);
                }
                break;
            }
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
                    Mote m = mote(age % 4 == 0 ? PETAL : PUFF, s.x + Math.cos(b) * d, s.y + .2 + RAND.nextDouble() * .5, s.z + Math.sin(b) * d, 0, .035, 0, .28f, age % 4 == 0 ? 0xD9C4F2 : 0x7A5FA6, 34);
                    m.drag = 1;
                    m.alpha = .35f;
                    m.grow = .5f;
                }
                break;
            case AURA:
                if (age % 3 == 0) chips(1, s.x + r(.3), s.y + 1.3, s.z + r(.3), .02, .05, DROP, SAP, .08f);
                if (age % 5 == 0) chips(1, s.x + r(.4), s.y + 1.8, s.z + r(.4), .03, .04, LEAF, 0x7DAA4A, .12f);
                break;
            case WHIRL:
                for (int i = 0; i < 3; i++) {
                    double b = RAND.nextDouble() * 6.283, d = s.a * (.6 + RAND.nextDouble() * .4);
                    Mote m = mote(i == 0 ? CHIP : LEAF, s.x + Math.cos(b) * d, s.y + .9 + r(.2), s.z + Math.sin(b) * d, Math.sin(b) * .22, .04, -Math.cos(b) * .22, i == 0 ? .08f : .16f, i == 0 ? 0xD9B878 : i == 1 ? LEAFY : 0x8FB24E, 22);
                    m.fall = .012f;
                    m.spin = (float) r(20);
                    m.bounce = true;
                }
                break;
            case AGAIN:
                for (int i = 0; i < 3; i++) {
                    double b = age * .5 + i * 2.094, d = .9 - age * .02;
                    Mote m = mote(i == 0 ? LEAF : FLECK, s.x + Math.cos(b) * d, s.y + age * .09, s.z + Math.sin(b) * d, 0, .05, 0, .13f, s.color, 14);
                    m.lit = true;
                    m.drag = 1;
                    m.spin = (float) r(16);
                }
                break;
            case STORM:
                if (age % 7 == 0) sparks(5, s.x + r(2.4), s.y + 3 + r(1), s.z + r(2.4), .18, CURRENT);
                break;
            case WREATH:
                if (age > 8) for (int i = 0; i < 2; i++) {
                    double b = RAND.nextInt(10) * .628 + .12, d = RAND.nextDouble() * s.a;
                    Mote m = mote(FLECK, s.x + Math.cos(b) * d, s.y + .1, s.z + Math.sin(b) * d, r(.01), .05, r(.01), .11f, SPORE, 24);
                    m.lit = true;
                    m.drag = .99f;
                }
                break;
            case CHANDELIER:
                if (age < s.ticks) {
                    double h = SkillFx.drop(s, age);
                    for (int i = 0; i < 4; i++) {
                        double b = RAND.nextDouble() * 6.283;
                        flame(s.x + Math.cos(b) * 1.3, s.y + h + .7 + RAND.nextDouble() * 2, s.z + Math.sin(b) * 1.3, 0, .16, 0, .5f, 9);
                    }
                } else if (age == s.ticks) {
                    for (int i = 0; i < 60; i++) {
                        double b = RAND.nextDouble() * 6.283, v = .15 + RAND.nextDouble() * .4;
                        flame(s.x, s.y + .4, s.z, Math.cos(b) * v, .05 + RAND.nextDouble() * .2, Math.sin(b) * v, .55f, 14 + RAND.nextInt(8));
                    }
                    chips(16, s.x, s.y + .4, s.z, .32, .4, CELL, 0xE8A030, .2f);
                    chips(20, s.x, s.y + .4, s.z, .3, .45, DROP, 0xE8A030, .13f);
                    for (int i = 0; i < 26; i++) {
                        Mote m = mote(BEE, s.x, s.y + 1, s.z, r(.3), .05 + RAND.nextDouble() * .2, r(.3), .26f, 0xFFC95E, 26 + RAND.nextInt(20));
                        m.drag = .97f;
                    }
                    for (int i = 0; i < 9; i++) soot(s.x + r(1.5), s.y + .6, s.z + r(1.5), .1, 1.6f, 0x2A2725, 26);
                    Kick.at(s.x, s.y, s.z, 1.3f, 24);
                }
                break;
            case RAIN:
                if (age < s.ticks && age % 5 == 0) Sounds.at(s.x + r(s.a), s.y, s.z + r(s.a), "loose", .35f, 1.5f);
                break;
            case POST:
                if (age % 20 == 0) {
                    Sounds.at(s.x, s.y + 1, s.z, "charge", .5f, 1);
                    for (int i = 0; i < 8; i++) {
                        double b = RAND.nextDouble() * 6.283, d = Math.sqrt(RAND.nextDouble()) * s.a;
                        Mote m = mote(FLECK, s.x + Math.cos(b) * d, s.y + .1, s.z + Math.sin(b) * d, 0, .05, 0, .09f, 0xB6F08A, 22);
                        m.lit = true;
                        m.drag = 1;
                    }
                }
                break;
            default:
        }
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
        mc.getTextureManager().bindTexture(GRAIN);
        open(DefaultVertexFormats.POSITION_TEX_COLOR);
        grain = true;
        for (int i = 0; i < SHOWS.size(); i++) solid(mc.theWorld, SHOWS.get(i), now);
        Tessellator.getInstance().draw();
        grain = false;

        GlStateManager.depthMask(false);
        GlStateManager.enablePolygonOffset();
        GlStateManager.doPolygonOffset(-1, -2);
        mc.getTextureManager().bindTexture(CRACK);
        open(DefaultVertexFormats.POSITION_TEX_COLOR);
        for (int i = 0; i < SHOWS.size(); i++) if (SHOWS.get(i).kind == Fx.CRACK) crack(SHOWS.get(i), now);
        Tessellator.getInstance().draw();
        mc.getTextureManager().bindTexture(ROOTS);
        open(DefaultVertexFormats.POSITION_TEX_COLOR);
        for (int i = 0; i < SHOWS.size(); i++) if (SHOWS.get(i).kind == Fx.CRACK) roots(mc.theWorld, SHOWS.get(i), now);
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

    static void color(int rgb) {
        red = rgb >> 16 & 255;
        green = rgb >> 8 & 255;
        blue = rgb & 255;
    }

    static void at(double x, double y, double z, float a) {
        out.pos(x - camX, y - camY, z - camZ);
        // The first texel of the grain is white.
        if (grain) out.tex(.004, .004);
        out.color(red, green, blue, (int) (Draw.clamp(a, 0, 1) * 255)).endVertex();
    }

    static void tex(double x, double y, double z, double u, double v, float a) {
        out.pos(x - camX, y - camY, z - camZ).tex(u, v).color(red, green, blue, (int) (Draw.clamp(a, 0, 1) * 255)).endVertex();
    }

    /** From the eye. */
    static double away(double x, double y, double z) {
        double dx = x - camX, dy = y - camY - 1.6, dz = z - camZ;
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    /** How bright a spot is, for things that do not make their own light. */
    static float light(World w, double x, double y, double z) {
        return .3f + .7f * w.getLightBrightness(new BlockPos(x, y, z));
    }

    private static void facing(int sprite, double x, double y, double z, float w, float h, float turn, float a) {
        // A light somebody is standing in must not be a veil over everything they can see.
        if (sprite == GLOW) {
            a *= Draw.clamp((float) (away(x, y, z) - .8) / 1.6f, 0, 1);
            if (a <= 0) return;
        }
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
        float s = m.size * (1 + m.grow * t), a = m.alpha * (t < .6f ? 1 : (1 - t) / .4f) * Draw.clamp((float) away(x, y, z) - .6f, 0, 1);
        if (m.streak) {
            streak(x, y, z, m.vx, m.vy, m.vz, s * .8, a);
        } else if (m.sprite == SPARK) {
            // Lies along its own flight.
            double vx = m.vx, vy = m.vy, vz = m.vz, sp = Math.sqrt(vx * vx + vy * vy + vz * vz);
            double rx = ActiveRenderInfo.getRotationX(), rz = ActiveRenderInfo.getRotationZ(), ux = ActiveRenderInfo.getRotationYZ(), uy = ActiveRenderInfo.getRotationXZ(), uz = ActiveRenderInfo.getRotationXY();
            float turn = sp < .01 ? 0 : (float) Math.toDegrees(Math.atan2(vx * ux + vy * uy + vz * uz, vx * rx + vz * rz)) - 90;
            facing(SPARK, x, y, z, s, s * (1.6f + (float) sp * 9), turn, a);
        } else facing(m.sprite, x, y, z, s, m.sprite == FLAME ? s * 1.3f : s, m.turn + m.spin * partial, a);
    }

    /** Drawn between two real places, so that a lot of them run away from wherever is being headed for. */
    private static void streak(double x, double y, double z, double vx, double vy, double vz, double half, float a) {
        double lx = vx * 1.1, ly = vy * 1.1, lz = vz * 1.1, ex = x - camX, ey = y - camY - 1.6, ez = z - camZ;
        double nx = ly * ez - lz * ey, ny = lz * ex - lx * ez, nz = lx * ey - ly * ex, n = Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (n < 1e-4) return;
        nx *= half / n;
        ny *= half / n;
        nz *= half / n;
        double u = SPARK % 4 / 4.0 + .004, v = SPARK / 4 / 4.0 + .004, s = .242;
        tex(x - lx - nx, y - ly - ny, z - lz - nz, u, v + s, a);
        tex(x - lx + nx, y - ly + ny, z - lz + nz, u + s, v + s, a);
        tex(x + lx + nx, y + ly + ny, z + lz + nz, u + s, v, a);
        tex(x + lx - nx, y + ly - ny, z + lz - nz, u, v, a);
    }

    // ---- shapes

    private static void crack(Show s, float now) {
        float age = now - s.start, f = Math.min(1, age / 3), left = Draw.clamp((s.ticks - age) / 14, 0, 1);
        color(0x0E1110);
        patch(s, s.a * (.6f + .4f * f) * 1.15f, .9f * left, 0, 1, 0, 1);
    }

    /** What was under the paving. Struck hot it glows, and otherwise there is a little sap in it for a moment. */
    private static void roots(World w, Show s, float now) {
        float age = now - s.start, f = Draw.clamp((age - 2) / 7, 0, 1), left = Draw.clamp((s.ticks - age) / 14, 0, 1);
        int cold = Draw.mix(0, 0x7A6244, light(w, s.x, s.y + 1, s.z));
        color(Draw.mix(s.b > 0 ? 0xFFA24A : 0xD8483C, cold, Math.min(1, age / (s.b > 0 ? 40 : 16))));
        patch(s, s.a * (.3f + .7f * f) * .95f, left * Math.min(1, age), 0, 1, 0, 1);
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
                color(0x1A1022);
                patch(s, s.a * 1.25, .75f * left * in, .004, .246, .004, .246);
                patch(s, s.a * 1.25, .75f * left * in, .004, .246, .004, .246);
                break;
            case LIME: {
                // Suds, drifting about on top of the puddle.
                float l = Math.max(.5f, light(w, s.x, s.y + 1, s.z));
                for (int i = 0; i < 9; i++) {
                    double a = r.nextDouble() * 6.283 + age * .004 * (i % 2 == 0 ? 1 : -1), d = Math.sqrt(r.nextDouble()) * s.a * .8, z = .12 + r.nextDouble() * .2;
                    color(Draw.mix(0, 0xF4FBFB, l));
                    lay(i % 3 == 0 ? HOOP : PUFF, s.x + Math.cos(a) * d * in, s.y + .05 + i * .002, s.z + Math.sin(a) * d * in, z, a, .9f * left);
                }
                break;
            }
            case RAIN: {
                // The shadow of each thing, a moment before the thing.
                int n = s.ticks * 2;
                color(0x0B1012);
                for (int i = 0; i < n; i++) {
                    double a = r.nextDouble() * 6.283, d = Math.sqrt(r.nextDouble()) * s.a;
                    r.nextDouble();
                    r.nextDouble();
                    float t = age - i * .5f;
                    if (t < -7 || t > 1) continue;
                    lay(CELL, s.x + Math.cos(a) * d, s.y + .03, s.z + Math.sin(a) * d, (i % 3 == 0 ? .42 : .2) * (8 + t) / 8, i, .6f);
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
            case PILLAR:
                color(FIRE);
                facing(GLOW, s.x, s.y + s.b * .4, s.z, s.a * 3.4f, s.b * 1.5f, 0, .5f * (1 - t));
                break;
            case POST:
                color(0xB6F08A);
                facing(GLOW, s.x, s.y + 1.9, s.z, .9f, .9f, 0, .5f);
                break;
            case CHANDELIER:
                color(FIRE);
                facing(GLOW, s.x, s.y + SkillFx.drop(s, age) + 1.4, s.z, 7, 7, 0, .5f);
                break;
            case TRAM: {
                double a = Math.toRadians(s.yaw);
                color(0xFFE7A6);
                facing(GLOW, s.x - Math.sin(a) * 2.3, s.y + .66, s.z + Math.cos(a) * 2.3, 2.6f, 2.6f, 0, .8f * (1 - t));
                break;
            }
            case BUFFER:
                color(0xFF6A4A);
                facing(GLOW, s.x - Math.sin(Math.toRadians(s.yaw)) * 1.8 + Math.cos(Math.toRadians(s.yaw)) * 1.38, s.y + 1.4, s.z + Math.cos(Math.toRadians(s.yaw)) * 1.8 + Math.sin(Math.toRadians(s.yaw)) * 1.38, 1.5f, 1.5f, 0, .7f * (1 - t));
                break;
            default:
        }
    }

    /** Untextured light: rings and arcs. */
    private static void glow(Show s, float now) {
        float age = now - s.start, t = age / s.ticks;
        if (t >= 1) return;
        float ease = 1 - (1 - t) * (1 - t);
        color(s.color);
        switch (s.kind) {
            case RING: {
                double r = s.a * (.15 + .85 * ease), in = Math.max(0, r - .35 - .5 * (1 - t));
                float a = (1 - t) * .9f;
                ring(s, in, r, a, s.color);
                wall(s, r, s.y, s.b * (1 - t * .6), a * .7f);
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
            case WHIRL:
                whirl(s, now, Math.min(1, (s.ticks - age) / 6));
                break;
            case LIME: {
                float in = Math.min(1, age / 5), a = .30f * Math.min(1, (s.ticks - age) / 10);
                ring(s, 0, s.a * in, a, 0x5E9AA6);
                ring(s, s.a * in - .25, s.a * in, a, 0xBFEAF0);
                break;
            }
            case HUSH: {
                float a = .38f * Math.min(1, age / 5) * Math.min(1, (s.ticks - age) / 10);
                for (int i = 0; i < 3; i++) {
                    // Rings that shrink: whatever goes in does not come out.
                    double f = (age * .03 + i / 3.0) % 1, r = s.a * (1 - f);
                    ring(s, Math.max(0, r - .3), r, a * 1.6f * (float) (1 - f), 0x9A7BC8);
                }
                ring(s, s.a - .25, s.a, a * 1.8f, 0xC9B0F0);
                color(0x9A7BC8);
                wall(s, s.a, s.y, 1.1, a);
                break;
            }
            case THREAD:
                if (s.b <= 0) ribbon(s.x, s.y, s.z, s.bx, s.by, s.bz, s.a, (1 - t) * .9f);
                break;
            default: SkillFx.glow(s, now);
        }
    }

    /** A flat ring laid in quarter blocks, some a little brighter than others, like everything else that is made of blocks here. */
    static void ring(Show s, double in, double out, float a, int c) {
        color(c);
        int n = Math.min(44, (int) Math.ceil(out * 4) + 1);
        double ox = Math.floor(s.x * 4) / 4, oz = Math.floor(s.z * 4) / 4, y = s.y + .04, i2 = in <= 0 ? -1 : in * in, o2 = out * out;
        for (int i = -n; i < n; i++)
            for (int j = -n; j < n; j++) {
                double x = ox + i * .25, z = oz + j * .25, dx = x + .125 - s.x, dz = z + .125 - s.z, d = dx * dx + dz * dz;
                if (d > o2 || d < i2) continue;
                float k = a * (.72f + .28f * ((i * 7 + j * 13 & 3) / 3f));
                at(x, y, z, k);
                at(x, y, z + .25, k);
                at(x + .25, y, z + .25, k);
                at(x + .25, y, z, k);
            }
    }

    /** Two arms of sawdust going round at axe height, in quarter blocks, thinning out behind the edge. */
    private static void whirl(Show s, float now, float a) {
        int n = Math.min(30, (int) Math.ceil(s.a * 4) + 1);
        double base = -now * 58 * Math.PI / 180, y = s.y + 1;
        for (int i = -n; i < n; i++)
            for (int j = -n; j < n; j++) {
                double dx = (i + .5) * .25, dz = (j + .5) * .25, d = Math.sqrt(dx * dx + dz * dz) / s.a;
                if (d > 1 || d < .42) continue;
                double back = ((Math.atan2(dz, dx) - base) % Math.PI + Math.PI) % Math.PI / 2.4;
                int grit = i * 7 + j * 13 + (int) (now * .5f) & 7;
                if (back > 1 || grit / 8f < back * .9) continue;
                float k = a * (float) (Math.ceil((1 - back) * 4) / 4 * (d > .86 ? .85 : .32));
                double x = s.x + dx - .125, z = s.z + dz - .125, h = y + (grit & 3) * .04;
                at(x, h, z, k);
                at(x, h, z + .25, k);
                at(x + .25, h, z + .25, k);
                at(x + .25, h, z, k);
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

    /** Two courses, the upper one fainter. */
    private static void wall(Show s, double r, double y, double h, float a) {
        for (int i = 0; i < 36; i++) {
            double a0 = i * Math.PI / 18, a1 = (i + 1) * Math.PI / 18;
            // It passes through whoever sent it out, and should not be seen doing it.
            float near = Draw.clamp((float) away(s.x + Math.cos(a0) * r, y + .8, s.z + Math.sin(a0) * r) / 2 - .8f, 0, 1);
            for (int k = 0; k < 3; k++) {
                float f = near * a * (1 - k * .36f) * ((i + k & 1) == 0 ? .5f : 1);
                at(s.x + Math.cos(a0) * r, y + h * k / 3, s.z + Math.sin(a0) * r, f);
                at(s.x + Math.cos(a1) * r, y + h * k / 3, s.z + Math.sin(a1) * r, f);
                at(s.x + Math.cos(a1) * r, y + h * (k + 1) / 3, s.z + Math.sin(a1) * r, f);
                at(s.x + Math.cos(a0) * r, y + h * (k + 1) / 3, s.z + Math.sin(a0) * r, f);
            }
        }
    }

    static void ribbon(double ax, double ay, double az, double bx, double by, double bz, double w, float a) {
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
            default: SkillFx.solid(w, s, now);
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

    // ---- what the staves hold in the air

    private static void stars(Entity e, Hands h, float partial, float now) {
        if (e == null) return;
        double x = e.lastTickPosX + (e.posX - e.lastTickPosX) * partial, y = e.lastTickPosY + (e.posY - e.lastTickPosY) * partial, z = e.lastTickPosZ + (e.posZ - e.lastTickPosZ) * partial;
        float yaw = e.prevRotationYaw + (e.rotationYaw - e.prevRotationYaw) * partial;
        double[] p = new double[3];
        for (int i = 0; i < h.stars; i++) {
            Arms.starAt(i, h.stars, yaw, p);
            double bob = .05 * Math.sin(now * .2 + i * 1.7);
            float s = .3f + .09f * Pose.sin(now * .37f + i * 2);
            color(0xB9D85A);
            facing(GLOW, x + p[0], y + p[1] + bob, z + p[2], s * 2, s * 2, 0, .5f);
            color(0xF6FFC0);
            facing(FLECK, x + p[0], y + p[1] + bob, z + p[2], s * .8f, s * .8f, 0, 1);
        }
    }

    private static final float[] HEAD = new float[3];

    /** Spores on the wind: three strands that wander about each other, tighter and thicker the longer it holds, with grains running down the middle. */
    private static void beam(Minecraft mc, Entity e, Hands h, float partial, float now) {
        if (e == null || h.type != WeaponType.VOID_REPEATER) return;
        double x = e.lastTickPosX + (e.posX - e.lastTickPosX) * partial, y = e.lastTickPosY + (e.posY - e.lastTickPosY) * partial, z = e.lastTickPosZ + (e.posZ - e.lastTickPosZ) * partial;
        double yaw = Math.toRadians(e.rotationYaw), pitch = Math.toRadians(e.rotationPitch), fx = -Math.sin(yaw) * Math.cos(pitch), fy = -Math.sin(pitch), fz = Math.cos(yaw) * Math.cos(pitch);
        boolean own = e == mc.thePlayer && mc.gameSettings.thirdPersonView == 0;
        double side = .28, ahead = 1.05;
        double ax = x + fx * ahead - Math.cos(yaw) * side, ay = y + 1.62 + fy * ahead, az = z + fz * ahead - Math.sin(yaw) * side;
        if (own) {
            // Out of the flower as it is seen. The hand is drawn with an angle of view of its own, so its place is stretched to the world's.
            Look k = Look.VOID_REPEATER;
            Pose o = h.right();
            o.point((18 - k.grip) * k.scale * k.near / 16, 0, HEAD);
            double wide = Math.tan(Math.toRadians(mc.gameSettings.fovSetting / 2)) / Math.tan(Math.toRadians(35)), r = (o.v[0] + HEAD[0]) * wide, u = (o.v[1] + HEAD[1]) * wide, f = -(o.v[2] + HEAD[2]);
            ax = x + fx * f - Math.cos(yaw) * r - Math.sin(yaw) * -fy * u;
            ay = y + e.getEyeHeight() + fy * f + Math.cos(pitch) * u;
            az = z + fz * f - Math.sin(yaw) * r + Math.cos(yaw) * -fy * u;
        }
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
            color(k == 0 ? 0xF0E4FF : k == 1 ? SPORE : 0x7A5FA6);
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
        for (int i = 0; i < 12; i++) {
            double u = (i / 12.0 + now * .07) % 1, v = u + Math.min(.5, .14 / len), q = Math.sin(i * 2.4 + now * .4) * .1 * (.4 + f);
            color(i % 3 == 0 ? 0xFFFFFF : 0xD9C4F2);
            ribbon(ax + dx * u + sx * q, ay + dy * u + Math.cos(i * 1.9 + now * .3) * q, az + dz * u + sz * q, ax + dx * v + sx * q, ay + dy * v + Math.cos(i * 1.9 + now * .3) * q, az + dz * v + sz * q, .05 + .04 * f, f);
        }
        if (t != null) {
            color(0xD9C4F2);
            double r = t.width * .5 + .25 + .1 * Math.sin(now * 1.4);
            for (int i = 0; i < 12; i++) {
                double a0 = i * .5236 + now * .15, a1 = a0 + .5236;
                ribbon(bx + Math.cos(a0) * r, by, bz + Math.sin(a0) * r, bx + Math.cos(a1) * r, by, bz + Math.sin(a1) * r, .05, f * .5f);
            }
        }
    }
}
