package com.hoard.game.client;

import com.hoard.engine.land.Vox;
import com.hoard.game.Hoard;

import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.SoundHandler;
import net.minecraft.client.audio.SoundManager;
import net.minecraft.entity.Entity;
import net.minecraftforge.fml.relauncher.ReflectionHelper;

import org.lwjgl.openal.AL10;
import org.lwjgl.openal.AL11;
import org.lwjgl.openal.EFX10;
import org.lwjgl.openal.EFXUtil;

import paulscode.sound.Channel;
import paulscode.sound.Library;
import paulscode.sound.SoundSystem;
import paulscode.sound.SoundSystemConfig;
import paulscode.sound.libraries.ChannelLWJGLOpenAL;

import java.util.List;

/**
 * The room we are standing in, put behind every sound in the world: a blow in the drowned cathedral hangs there for four seconds and the same blow in a
 * meadow is over at once. We look round with a few rays, and tell the sound card. Where the card or its driver cannot do it nothing happens and nothing
 * is missing that anybody was promised. Music and air have their own rooms and are left out.
 */
final class Echo {
    private static final int RAYS = 26, FAR = 44;
    private static final double[][] WAYS = new double[RAYS][];
    private static boolean broken;
    private static SoundSystem ours;
    private static int slot, effect, at;
    private static final double[] HIT = new double[RAYS];
    private static final boolean[] HARD = new boolean[RAYS];
    private static float wet, decay = 1, bright = .5f, sentWet = -1, sentDecay = -1;

    static {
        // spread evenly, more of them upwards than down
        for (int i = 0; i < RAYS; i++) {
            double y = 1 - (i + .5) / RAYS * 1.35, a = i * 2.399963, q = Math.sqrt(1 - y * y);
            WAYS[i] = new double[]{Math.cos(a) * q, y, Math.sin(a) * q};
            HIT[i] = FAR;
        }
    }

    private Echo() {
    }

    static void tick(boolean here) {
        if (broken) return;
        try {
            Entity e = Minecraft.getMinecraft().getRenderViewEntity();
            if (here && e != null) for (int k = 0; k < 4; k++) look(e, at = (at + 1) % RAYS);
            if (Client.ticks() % 5 == 0) tell(here && e != null);
        } catch (Throwable t) {
            // Any of this belongs to somebody else's machine: once is enough.
            broken = true;
            Hoard.LOG.info("No echoes on this sound card: " + t);
        }
    }

    private static void look(Entity e, int i) {
        double x = e.posX, y = e.posY + e.getEyeHeight(), z = e.posZ;
        double[] w = WAYS[i];
        double far = FAR;
        boolean hard = false;
        for (double d = .7; d < FAR; d += d < 8 ? .7 : 1) {
            int cy = (int) Math.floor(y + w[1] * d);
            if (cy > 254 || cy < 1) break;
            Vox v = Vox.of(Hoard.land().cell((int) Math.floor(x + w[0] * d), cy, (int) Math.floor(z + w[2] * d)));
            if (v == Vox.BARRIER || !v.solid && v != Vox.WATER) continue;
            far = d;
            hard = v == Vox.WATER || Noises.hard(v);
            break;
        }
        HIT[i] = far;
        HARD[i] = hard;
    }

    private static void tell(boolean here) {
        double shut = 0, size = 0, stone = 0, up = 0, over = 0;
        for (int i = 0; i < RAYS; i++) {
            boolean hit = HIT[i] < FAR;
            double much = WAYS[i][1] > .1 ? 1 : .35;
            up += much;
            if (hit) {
                shut += much;
                size += HIT[i] * much;
                over += HARD[i] ? much : 0;
            }
        }
        size = shut > 0 ? size / shut : FAR;
        stone = shut > 0 ? over / shut : 0;
        shut /= up;
        // Out of doors two thirds of it is sky. Under a roof nearly none is.
        double in = Math.max(0, Math.min(1, (shut - .42) / .45));
        float w = here ? (float) (.035 + .42 * in * in * (.45 + .55 * stone)) : 0;
        if (size < 2.5) w *= size / 2.5 * size / 2.5; // nose to a wall, or up to it in a pond, is not a room
        float d = (float) (.5 + in * Math.min(4.2, size * .26) * (.4 + .6 * stone) + (1 - in) * .9);
        wet += (w - wet) * .25f;
        decay += (d - decay) * .25f;
        bright += ((float) (.3 + .45 * stone) - bright) * .25f;
        if (!attached()) return;
        if (Math.abs(wet - sentWet) < .004f && Math.abs(decay - sentDecay) < .05f) return;
        sentWet = wet;
        sentDecay = decay;
        synchronized (SoundSystemConfig.THREAD_SYNC) {
            EFX10.alEffectf(effect, EFX10.AL_REVERB_DECAY_TIME, Math.max(.2f, Math.min(8, decay)));
            EFX10.alEffectf(effect, EFX10.AL_REVERB_DECAY_HFRATIO, Math.max(.2f, Math.min(1, bright)));
            EFX10.alEffectf(effect, EFX10.AL_REVERB_GAIN, Math.max(0, Math.min(1, wet)));
            EFX10.alEffectf(effect, EFX10.AL_REVERB_GAINHF, Math.max(.1f, Math.min(1, bright)));
            EFX10.alEffectf(effect, EFX10.AL_REVERB_REFLECTIONS_DELAY, (float) Math.max(.004, Math.min(.28, size / 170)));
            EFX10.alEffectf(effect, EFX10.AL_REVERB_LATE_REVERB_DELAY, (float) Math.max(.008, Math.min(.09, size / 250)));
            EFX10.alAuxiliaryEffectSloti(slot, EFX10.AL_EFFECTSLOT_EFFECT, effect);
            AL10.alGetError();
        }
    }

    /** The game makes its sound system anew when packs are changed, so we look each time whether it is still the one we know. */
    @SuppressWarnings("unchecked")
    private static boolean attached() {
        SoundManager m = ReflectionHelper.getPrivateValue(SoundHandler.class, Minecraft.getMinecraft().getSoundHandler(), "sndManager", "field_147694_f");
        SoundSystem s = ReflectionHelper.getPrivateValue(SoundManager.class, m, "sndSystem", "field_148620_e");
        if (s == null || !org.lwjgl.openal.AL.isCreated()) return false;
        if (s == ours) return true;
        Library l = ReflectionHelper.getPrivateValue(SoundSystem.class, s, "soundLibrary");
        if (l == null) return false;
        List<Channel> all = ReflectionHelper.getPrivateValue(Library.class, l, "normalChannels");
        if (all == null || all.isEmpty()) return false;
        synchronized (SoundSystemConfig.THREAD_SYNC) {
            if (!EFXUtil.isEfxSupported() || !EFXUtil.isEffectSupported(EFX10.AL_EFFECT_REVERB)) {
                broken = true;
                return false;
            }
            AL10.alGetError();
            slot = EFX10.alGenAuxiliaryEffectSlots();
            effect = EFX10.alGenEffects();
            EFX10.alEffecti(effect, EFX10.AL_EFFECT_TYPE, EFX10.AL_EFFECT_REVERB);
            EFX10.alEffectf(effect, EFX10.AL_REVERB_GAIN, 0);
            EFX10.alAuxiliaryEffectSloti(slot, EFX10.AL_EFFECTSLOT_EFFECT, effect);
            for (Channel c : all) {
                if (c instanceof ChannelLWJGLOpenAL) AL11.alSource3i(((ChannelLWJGLOpenAL) c).ALSource.get(0), EFX10.AL_AUXILIARY_SEND_FILTER, slot, 0, 0);
            }
            if (AL10.alGetError() != AL10.AL_NO_ERROR) {
                broken = true;
                return false;
            }
        }
        ours = s;
        sentWet = -1;
        return true;
    }
}
