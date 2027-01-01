package com.hoard.game.client;

import paulscode.sound.ICodec;
import paulscode.sound.SoundBuffer;
import paulscode.sound.SoundSystemConfig;
import paulscode.sound.SoundSystemException;
import paulscode.sound.codecs.CodecJOrbis;

import java.net.URL;

import javax.sound.sampled.AudioFormat;

/**
 * Reads oggs as the game does, but for our long pieces that go round there is no end: the last sample is followed by the first. The game itself plays a
 * stream out, notices the silence, opens the file again and begins, and one hears the hole every time.
 */
public final class Round implements ICodec {
    private ICodec in = new CodecJOrbis();
    private boolean reverse, round;
    private URL url;

    /** Minecraft puts its own reader in when it makes its sound handler, which is after mods have begun: so again, just after it has. */
    public static final class Again {
        @net.minecraftforge.fml.common.eventhandler.SubscribeEvent
        public void made(net.minecraftforge.client.event.sound.SoundSetupEvent e) {
            use();
        }
    }

    /** Every ogg is read by this from now on. */
    static void use() {
        try {
            SoundSystemConfig.setCodec("ogg", Round.class);
        } catch (SoundSystemException e) {
            com.hoard.game.Hoard.LOG.warn("Our loops will be heard to begin again", e);
        }
    }

    static boolean round(String path) {
        return path.contains("hoard") && (path.contains("sounds/air/") || path.contains("sounds/music/title") || path.contains("sounds/music/fight") || path.contains("sounds/music/dragon."));
    }

    @Override
    public void reverseByteOrder(boolean b) {
        reverse = b;
        in.reverseByteOrder(b);
    }

    @Override
    public boolean initialize(URL u) {
        url = u;
        round = u != null && round(u.toString());
        return in.initialize(u);
    }

    @Override
    public boolean initialized() {
        return in.initialized();
    }

    @Override
    public SoundBuffer read() {
        SoundBuffer b = in.read();
        if (!round || !in.endOfStream()) return b;
        in.cleanup();
        in = new CodecJOrbis();
        in.reverseByteOrder(reverse);
        if (!in.initialize(url)) return b;
        SoundBuffer c = in.read();
        if (b == null || b.audioData == null) return c;
        if (c == null || c.audioData == null) return b;
        byte[] both = java.util.Arrays.copyOf(b.audioData, b.audioData.length + c.audioData.length);
        System.arraycopy(c.audioData, 0, both, b.audioData.length, c.audioData.length);
        return new SoundBuffer(both, b.audioFormat);
    }

    @Override
    public SoundBuffer readAll() {
        return in.readAll();
    }

    @Override
    public boolean endOfStream() {
        return !round && in.endOfStream();
    }

    @Override
    public void cleanup() {
        in.cleanup();
    }

    @Override
    public AudioFormat getAudioFormat() {
        return in.getAudioFormat();
    }
}
