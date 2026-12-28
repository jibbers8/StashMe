package com.riftfall.client;

import com.riftfall.Riftfall;
import com.riftfall.client.weapon.Kick;
import com.riftfall.client.weapon.WeaponFx;
import com.riftfall.core.Ability;
import com.riftfall.core.Status;

import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.ISound;
import net.minecraft.client.audio.SoundCategory;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.chunk.RenderChunk;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.EntityViewRenderEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.event.sound.PlaySoundEvent;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import org.lwjgl.opengl.GL11;

/**
 * What happens to the player's own eyes, ears and balance: a dash, a fall, a rage, the floor going. Nothing here changes the game. It only says what
 * the game has just done, to the one person it was done to. Blows move the camera through {@link Kick}.
 */
public final class Feel {
    static final Feel INSTANCE = new Feel();
    private static final float NEVER = -10000;
    /** How long the floor takes to go after the lids are told to close, and the longest anybody is kept behind them. */
    private static final int LIDS = 12, KEPT = 140;

    /** How much the camera may move, 0 to 1. See Settings. */
    public static float shake = 1;

    private final Minecraft mc = Minecraft.getMinecraft();

    private static float dashAt = NEVER, dashSide, dashAhead;
    private static boolean scuffed = true;
    private static float ultAt = NEVER, againAt = NEVER, guardAt = NEVER, flashAt = NEVER, riseAt = NEVER, paidAt = NEVER;
    private static float flashFor, flashAlpha, duck = 1, duckUntil = NEVER;
    private static int flashColor;

    private static float fallAt = NEVER, upAt = NEVER;
    private static boolean over, held, dropped;
    private static int beat;

    private static float sinkAt = NEVER;
    private static int sinkFor, leaving, builtAt, still, counted;
    private static double sinkX, sinkZ;

    /** How far gone in each, 0 to 1, now and a tick ago, and how long is left. */
    private static float rage, rageWas, rageLeft, veil, veilWas, veilLeft;

    private Feel() {}

    static void clear() {
        dashAt = ultAt = againAt = guardAt = flashAt = riseAt = fallAt = upAt = sinkAt = duckUntil = NEVER;
        rage = rageWas = veil = veilWas = 0;
        scuffed = true;
        if (held) Minecraft.getMinecraft().getSoundHandler().resumeSounds();
        held = false;
        EntityPlayerSP p = Minecraft.getMinecraft().thePlayer;
        if (p != null) p.eyeHeight = p.getDefaultEyeHeight();
    }

    private static float since(float at) {
        return ClientState.now() - at;
    }

    // ---- told

    /** The key is down and there is a dash to spend. dir is where to, in degrees from straight ahead. */
    static void dash(Minecraft mc, float dir) {
        if (since(dashAt) < 4) return;
        dashAt = ClientState.now();
        double r = Math.toRadians(dir);
        dashSide = (float) Math.sin(r);
        dashAhead = (float) Math.cos(r);
        scuffed = false;
        Draw.sound("dash", .8f, .95f + .1f * mc.theWorld.rand.nextFloat());
        WeaponFx.rush(mc, mc.thePlayer.rotationYaw + dir);
    }

    /** A skill goes off, as far as anybody can tell from here. */
    static void cast(Minecraft mc, int slot, Ability a) {
        WeaponFx.cast(mc.thePlayer, a);
        if (slot != 2) return;
        ultAt = ClientState.now();
        quiet(.4f, 14);
        ClientState.State s = ClientState.state;
        Draw.sound("inhale", .9f, .82f + .07f * (s == null ? 2 : s.cls.ordinal()));
        Hud.burst();
    }

    public static void flash(int rgb, float alpha, float ticks) {
        flashAt = ClientState.now();
        flashColor = rgb;
        flashAlpha = alpha;
        flashFor = ticks;
    }

    /** Whatever plays in the background is turned down to this much for a while. */
    public static void quiet(float left, int ticks) {
        duck = since(duckUntil) < 0 ? Math.min(duck, left) : left;
        duckUntil = Math.max(since(duckUntil) < 0 ? duckUntil : NEVER, ClientState.now() + ticks);
    }

    /** The blow that comes with this was met, so it must not look or sound like one that was not. */
    public static void guard() {
        guardAt = ClientState.now();
    }

    /** Paid for, rather than taken: no reeling from it. */
    public static void paid() {
        paidAt = ClientState.now();
    }

    static boolean guarded() {
        return since(guardAt) < 4;
    }

    /** last when there is nobody left to pull them up again. */
    public static void fall(boolean last) {
        over = last;
        fallAt = ClientState.now();
        upAt = NEVER;
        beat = 0;
        dropped = false;
        Kick.jolt(1.5f, .6f);
        // For a moment there is nothing at all to hear.
        Minecraft.getMinecraft().getSoundHandler().pauseSounds();
        held = true;
    }

    /** Somebody who should be dead is on their feet. */
    public static void again(int color) {
        againAt = ClientState.now();
        flash(color, .35f, 7);
        Kick.jolt(-1.4f, .5f);
        quiet(.2f, 24);
    }

    public static void sink(double x, double z, int ticks) {
        sinkAt = ClientState.now();
        sinkX = x;
        sinkZ = z;
        sinkFor = Math.max(LIDS, ticks);
        leaving = ClientState.state == null ? -1 : ClientState.state.floor;
        builtAt = 0;
        Draw.sound("fall", .9f, 1);
    }

    // ---- ticking

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END || mc.isGamePaused()) return;
        EntityPlayerSP p = mc.thePlayer;
        if (p == null || mc.theWorld == null) return;
        ClientState.State s = ClientState.state;
        if (!scuffed && since(dashAt) >= 6) {
            scuffed = true;
            if (p.onGround) Draw.sound("scuff", .55f, 1);
        }
        statuses(s);
        falling(s);
        sinking(p, s);
        // A name is read against the place it belongs to, not against the lids.
        if (Curtain.covers() && ClientState.titleTick > ClientState.tick - 12) ClientState.titleTick = ClientState.tick;
    }

    private static void statuses(ClientState.State s) {
        rageWas = rage;
        veilWas = veil;
        rageLeft = veilLeft = 0;
        if (s != null) for (int i = 0; i + 3 < s.fx.length; i += 4) {
            float left = s.fx[i + 1] - ClientState.sinceState();
            if (s.fx[i] == Status.RAGE.ordinal()) rageLeft = left;
            else if (s.fx[i] == Status.VEIL.ordinal()) veilLeft = left;
        }
        rage += (lit(rageLeft) - rage) * .4f;
        veil += (lit(veilLeft) - veil) * .4f;
        WeaponFx.furious(rageLeft > 0);
    }

    /** On, and in the last second on and off, so that the end does not come as a surprise. */
    private static float lit(float left) {
        return left <= 0 ? 0 : left < 20 && (int) left / 3 % 2 == 0 ? .25f : 1;
    }

    private void falling(ClientState.State s) {
        float t = since(fallAt);
        if (held && (t > 6 || t < 0)) {
            mc.getSoundHandler().resumeSounds();
            held = false;
        }
        if (fallAt < 0) return;
        if (upAt < 0) {
            if (!dropped && t > 12) {
                dropped = true;
                Draw.sound("clank", .8f, .75f);
                Kick.jolt(.9f, -.5f);
            }
            // Slower each time, and then not.
            if (beat < BEATS.length && t > BEATS[beat]) Draw.sound("heart", .9f - beat * .15f, .95f - beat++ * .09f);
            if (!over && (s == null || !s.downed && t > 24)) upAt = ClientState.now();
        } else if (since(upAt) > 14) fallAt = NEVER;
    }

    private static final int[] BEATS = {8, 19, 33, 50, 70};

    private void sinking(EntityPlayerSP p, ClientState.State s) {
        if (sinkAt < 0) return;
        float t = since(sinkAt);
        boolean there = s != null && s.floor != leaving;
        if (!there && t < sinkFor + 4) {
            double dx = sinkX - p.posX, dz = sinkZ - p.posZ, f = Math.min(1, t / 6) * .22;
            if (dx * dx + dz * dz < 64) {
                p.motionX = p.motionX * .5 + dx * f;
                p.motionZ = p.motionZ * .5 + dz * f;
            }
        }
        if (t >= sinkFor - LIDS && !Curtain.isDown() && builtAt == 0) Curtain.drop(true, null);
        if (Curtain.isDown()) Curtain.moving();
        if (there && builtAt == 0) builtAt = ClientState.tick;
        int drawn = RenderChunk.renderChunksUpdated;
        still = drawn == counted ? still + 1 : 0;
        counted = drawn;
        int waited = builtAt == 0 ? 0 : ClientState.tick - builtAt;
        // Until the first room is really there to be seen.
        if (waited > 14 && (still > 4 || waited > 50) || t > KEPT || s == null) {
            sinkAt = NEVER;
            riseAt = ClientState.now();
            Curtain.lift();
        }
    }

    // ---- the eye

    /** Quick up, slow down: 0 at a, 1 at b, 0 again at c. */
    private static float bump(float t, float a, float b, float c) {
        if (t <= a || t >= c) return 0;
        float f = t < b ? (t - a) / (b - a) : (c - t) / (c - b);
        return f * f * (3 - 2 * f);
    }

    @SubscribeEvent
    public void onView(EntityViewRenderEvent.FOVModifier e) {
        if (mc.getRenderViewEntity() != mc.thePlayer) return;
        float t = since(ultAt), d = since(dashAt), partial = ClientState.partial;
        float wide = 9 * bump(d, 0, 2, 9) - 5 * bump(t, 0, 5, 8) + 8 * bump(t, 6, 9, 18) + 11 * bump(since(againAt), 0, 3, 18) + 4 * (rageWas + (rage - rageWas) * partial);
        if (sinkAt >= 0) wide += 14 * Draw.clamp(since(sinkAt) / sinkFor, 0, 1);
        if (wide != 0) e.setFOV(Math.min(160, e.getFOV() + wide * shake));
    }

    /** Before anything asks where the eye is. */
    @SubscribeEvent
    public void onFrame(TickEvent.RenderTickEvent e) {
        EntityPlayerSP p = mc.thePlayer;
        if (e.phase != TickEvent.Phase.START || p == null) return;
        // The game reels from anything that costs health. These it should not.
        if (guarded() || since(paidAt) < 4) p.hurtTime = 0;
        float full = p.getDefaultEyeHeight(), down = 0;
        if (fallAt >= 0) down = 1.27f * lying();
        if (sinkAt >= 0 && (ClientState.state == null || ClientState.state.floor == leaving)) {
            float f = Draw.clamp(since(sinkAt) / sinkFor, 0, 1);
            down = Math.max(down, 1.45f * f * f);
        }
        p.eyeHeight = full - down;
    }

    /** 0 standing, 1 on the floor. */
    private static float lying() {
        float t = since(fallAt), f = Draw.clamp((t - 2) / 11, 0, 1);
        f *= f;
        // One small bounce.
        if (t > 13 && t < 18) f -= .10f * MathHelper.sin((t - 13) / 5 * (float) Math.PI);
        if (upAt >= 0) {
            float u = Draw.clamp(since(upAt) / 12, 0, 1);
            f *= 1 - u * u * (3 - 2 * u);
        }
        return f;
    }

    /** Degrees the head is over to one side. */
    public static float roll() {
        float r = 1.2f * dashSide * bump(since(dashAt), 0, 2, 8) * shake;
        if (fallAt >= 0) r += 24 * lying() * Math.max(.25f, shake);
        return r;
    }

    /** What all of that does to whatever is in the hands: right, up, back, and degrees of tilt. */
    public static void hand(float[] o) {
        o[0] = o[1] = o[2] = o[3] = 0;
        float d = since(dashAt);
        if (d < 10) {
            // It trails behind the shoulder that is doing the running.
            float f = bump(d, 0, 2, 9);
            o[0] -= .12f * dashSide * f;
            o[1] -= .12f * f;
            o[2] += .12f * dashAhead * f;
            o[3] -= 7 * f;
        }
        float g = since(guardAt);
        if (g < 5) o[2] += .10f * bump(g, -.5f, 1, 5);
        if (fallAt >= 0) {
            float t = since(fallAt), f = Draw.clamp((t - 2) / 11, 0, 1), u = upAt < 0 ? 0 : Draw.clamp(since(upAt) / 14, 0, 1);
            f = f * f * (1 - u * u);
            o[1] -= 1.5f * f;
            o[0] += .3f * f;
            o[3] -= 46 * f;
        }
        if (sinkAt >= 0 && ClientState.state != null && ClientState.state.floor != leaving) o[1] -= 1;
        float r = since(riseAt);
        if (r < 14) {
            float f = 1 - Draw.clamp((r - 2) / 12, 0, 1);
            o[1] -= f * f * f;
        }
    }

    // ---- the edges of the picture

    @SubscribeEvent(priority = EventPriority.HIGH)
    public void onOverlay(RenderGameOverlayEvent.Post e) {
        if (e.type != RenderGameOverlayEvent.ElementType.ALL || ClientState.state == null) return;
        ScaledResolution r = e.resolution;
        int w = r.getScaledWidth(), h = r.getScaledHeight();
        float now = ClientState.now(), partial = ClientState.partial, dim = bump(since(ultAt), 0, 5, 14);
        float red = rageWas + (rage - rageWas) * partial, grey = veilWas + (veil - veilWas) * partial, f = 1 - since(flashAt) / Math.max(1, flashFor);
        if (dim <= 0 && red < .02f && grey < .02f && (f <= 0 || f > 1)) return;
        Draw.begin();
        if (dim > 0) corners(w, h, dim * .3f);
        // Two beats close together and a rest, at double the usual rate.
        float beat = Math.max(bump(now % 11, 0, 1.5f, 4), .7f * bump(now % 11, 3.5f, 5, 8));
        if (red > .02f) briar(w, h, 0xB3241C, 0xFF6A48, red * (.42f + .30f * beat), 1 + .35f * beat, now);
        if (grey > .02f) briar(w, h, 0x4A4558, 0xB9B2C8, grey * .5f, 1 + .12f * MathHelper.sin(now * .12f), now * .4f);
        if (f > 0 && f <= 1) Draw.rect(0, 0, w, h, Draw.argb(flashColor, flashAlpha * (float) Math.ceil(f * 3) / 3));
        Draw.end();
    }

    /** Each corner in a few hard steps. */
    private static void corners(int w, int h, float a) {
        float sx = w * .11f, sy = h * .13f;
        for (int i = 0; i < 4; i++) {
            float dx = sx * (4 - i), dy = sy * (i + 1);
            int c = Draw.argb(0x070A08, a);
            Draw.rect(0, 0, dx, dy, c);
            Draw.rect(w - dx, 0, dx, dy, c);
            Draw.rect(0, h - dy, dx, dy, c);
            Draw.rect(w - dx, h - dy, dx, dy, c);
        }
    }

    /** Stubby growth in from all four sides, in two pixel steps, each sprig with a brighter end. It breathes. */
    private static void briar(int w, int h, int dark, int tip, float a, float reach, float now) {
        GlStateManager.disableTexture2D();
        WorldRenderer r = Tessellator.getInstance().getWorldRenderer();
        r.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
        int around = 2 * (w + h) / 6;
        for (int i = 0; i < around; i++) {
            float at = i * 6 + 3;
            boolean flat = at < w || at >= w + h && at < 2 * w + h;
            float along = at < w ? at : at < w + h ? at - w : at < 2 * w + h ? at - w - h : at - 2 * w - h, side = flat ? w : h;
            int seed = i * 7919 ^ i >> 3;
            // Longest in the corners, and hardly there half way along, where there is something to look at.
            float mid = Math.abs(along / side - .5f) * 2, len = (3 + 13 * mid * mid) * (.45f + .55f * ((seed >> 2 & 7) / 7f)) * reach + 1.2f * MathHelper.sin(now * .13f + i);
            int steps = Math.max(1, Math.round(len / 2));
            for (int k = 0; k < steps; k++) {
                float half = k > steps - 3 ? 1 : k == 0 ? 3 : 2, off = (seed >> 5 & 1) == 0 ? k / 2 : -(k / 2);
                boolean end = k == steps - 1 && steps > 3;
                int c = end ? tip : dark;
                float d0 = k * 2, d1 = d0 + 2, x0, y0, x1, y1;
                if (flat) {
                    boolean top = at < w;
                    x0 = along + off - half;
                    x1 = along + off + half;
                    y0 = top ? d0 : h - d1;
                    y1 = top ? d1 : h - d0;
                } else {
                    boolean right = at < w + h;
                    y0 = along + off - half;
                    y1 = along + off + half;
                    x0 = right ? w - d1 : d0;
                    x1 = right ? w - d0 : d1;
                }
                int alpha = (int) (255 * Math.min(1, a * (end ? 1.3f : 1 - .3f * k / steps)));
                put(r, x0, y1, c, alpha);
                put(r, x1, y1, c, alpha);
                put(r, x1, y0, c, alpha);
                put(r, x0, y0, c, alpha);
            }
        }
        Tessellator.getInstance().draw();
        GlStateManager.enableTexture2D();
    }

    private static void put(WorldRenderer r, float x, float y, int c, int a) {
        r.pos(x, y, 0).color(c >> 16 & 255, c >> 8 & 255, c & 255, a).endVertex();
    }

    // ---- the ear

    @SubscribeEvent
    public void onSound(PlaySoundEvent e) {
        if (e.name == null || e.result == null || !mc.isCallingFromMinecraftThread()) return;
        if (e.name.equals("game.player.hurt") && (guarded() || since(paidAt) < 4)) {
            e.result = null;
            return;
        }
        if (since(duckUntil) >= 0 || e.category != SoundCategory.AMBIENT && e.category != SoundCategory.MUSIC && e.category != SoundCategory.WEATHER) return;
        e.result = new Hushed(e.result, duck);
    }

    /** The same sound with a hand over it. */
    private static final class Hushed implements ISound {
        private final ISound of;
        private final float left;

        Hushed(ISound of, float left) {
            this.of = of;
            this.left = left;
        }

        @Override
        public ResourceLocation getSoundLocation() {
            return of.getSoundLocation();
        }

        @Override
        public boolean canRepeat() {
            return of.canRepeat();
        }

        @Override
        public int getRepeatDelay() {
            return of.getRepeatDelay();
        }

        @Override
        public float getVolume() {
            return of.getVolume() * left;
        }

        @Override
        public float getPitch() {
            return of.getPitch();
        }

        @Override
        public float getXPosF() {
            return of.getXPosF();
        }

        @Override
        public float getYPosF() {
            return of.getYPosF();
        }

        @Override
        public float getZPosF() {
            return of.getZPosF();
        }

        @Override
        public AttenuationType getAttenuationType() {
            return of.getAttenuationType();
        }
    }

    @SubscribeEvent
    public void onWorld(WorldEvent.Load e) {
        if (e.world.isRemote) clear();
    }
}
