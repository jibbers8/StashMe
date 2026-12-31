package com.hoard.game.client.ui;

import com.hoard.engine.glass.Board;
import com.hoard.engine.glass.Inks;
import com.hoard.engine.glass.Letters;
import com.hoard.engine.glass.Sheets;
import com.hoard.game.Hoard;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiDisconnected;
import net.minecraft.client.multiplayer.GuiConnecting;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.network.LanServerDetector;
import net.minecraft.util.IChatComponent;
import net.minecraft.world.WorldSettings;
import net.minecraftforge.fml.relauncher.ReflectionHelper;
import org.lwjgl.input.Keyboard;

import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Letting friends into our country, and going into theirs. Nobody has to type a command. */
public final class Doors {
    private static String at = "";

    private Doors() {
    }

    // ---- ours

    /** Whether this country is ours to open. */
    static boolean ours() {
        return Minecraft.getMinecraft().isIntegratedServerRunning();
    }

    static boolean open() {
        return ours() && Minecraft.getMinecraft().getIntegratedServer().getPublic();
    }

    /** What a friend has to type, if his game does not find ours by itself. */
    static String address() {
        return at;
    }

    /** Opens it. False if this machine will not have it. */
    static boolean let() {
        if (!ours() || open()) return open();
        String port = Minecraft.getMinecraft().getIntegratedServer().shareToLAN(WorldSettings.GameType.ADVENTURE, false);
        if (port == null) return false;
        at = home() + ":" + port;
        Hoard.LOG.info("friends may come in at port " + port);
        return true;
    }

    /** This machine's own number in its own house. */
    private static String home() {
        String other = null;
        try {
            for (NetworkInterface n : Collections.list(NetworkInterface.getNetworkInterfaces())) {
                if (!n.isUp() || n.isLoopback() || n.isVirtual()) continue;
                for (InetAddress a : Collections.list(n.getInetAddresses())) {
                    if (a instanceof Inet4Address && a.isSiteLocalAddress()) return a.getHostAddress();
                    if (a instanceof Inet4Address) other = a.getHostAddress();
                }
            }
            return other != null ? other : InetAddress.getLocalHost().getHostAddress();
        } catch (java.io.IOException e) {
            return "this machine";
        }
    }

    // ---- theirs

    /** Goes and knocks. */
    static void knock(String address) {
        Minecraft mc = Minecraft.getMinecraft();
        mc.gameSettings.lastServer = address;
        mc.gameSettings.saveOptions();
        Curtain.words = "Knocking";
        mc.displayGuiScreen(new Knock(mc, address));
    }

    /** Minecraft's own way in, with our own dark over it. */
    private static final class Knock extends GuiConnecting {
        Knock(Minecraft mc, String address) {
            super(new Title(), mc, new ServerData("Hoard", address, false));
        }

        private final long since = System.nanoTime();

        @Override
        public void initGui() {
        }

        @Override
        protected void keyTyped(char letter, int code) throws java.io.IOException {
            if (code == Keyboard.KEY_ESCAPE) actionPerformed(new net.minecraft.client.gui.GuiButton(0, 0, 0, ""));
        }

        @Override
        public void drawScreen(int x, int y, float partial) {
            Window w = Window.GLASS.begin();
            Curtain.paint(w);
            w.fill(0, 0, w.wide, w.high, Inks.alpha(Inks.NIGHT, Math.max(0, 1 - (System.nanoTime() - since) / 3e8f)));
            w.end();
        }

        @Override
        public void onGuiClosed() {
            Curtain.words = "";
        }
    }

    /** What Minecraft says when it did not work, or when it is over, on a page of ours. */
    static net.minecraft.client.gui.GuiScreen shut(GuiDisconnected g) {
        String why = "";
        try {
            IChatComponent m = ReflectionHelper.getPrivateValue(GuiDisconnected.class, g, "message", "field_146304_f");
            if (m != null) why = m.getUnformattedText();
        } catch (RuntimeException e) {
            Hoard.LOG.warn("nobody knows why: " + e);
        }
        return new Title(new Shut(why));
    }

    private static final class Shut extends Board {
        private final String why;

        Shut(String why) {
            // Minecraft's words for it are for whoever wrote Minecraft.
            this.why = why.contains("refused") || why.contains("timed out") || why.contains("Unknown host") || why.contains("no further information") ? "Nobody answered. Is the address right, and is their game open to friends?"
                    : why.isEmpty() || why.contains("Server closed") || why.contains("closed") || why.contains("reset") || why.contains("End of stream") ? "The country you were in has been closed for the night." : why;
        }

        @Override
        protected void draw() {
            int pw = 210, ph = 104, x = (w - pw) / 2, y = (h - ph) / 2;
            float in = in();
            // We come out of the dark.
            if (!leaving()) c.fill(0, 0, w, h, Inks.alpha(Inks.NIGHT, Math.max(0, 1 - time * 2.5f)));
            c.fill(0, 0, w, h, Inks.alpha(0xFF150D16, .5f * in));
            c.push(0, 8 * (1 - in), in);
            c.pic(Sheets.vellum(pw, ph, 33), x, y);
            Letters.QUILL.middle(c, "The door is shut", w / 2, y + 12, Inks.WAX);
            Sheets.rule(c, x + 14, y + 31, pw - 29, Inks.INK_FAINT);
            int line = y + 40;
            for (String s : Letters.PLAIN.wrap(why, pw - 34)) {
                if (line > y + ph - 34) break;
                Letters.PLAIN.middle(c, s, w / 2, line, Inks.INK_SOFT);
                line += 11;
            }
            boolean hot = spot("back", w / 2 - 40, y + ph - 26, 80, 18, () -> host.close());
            Letters.QUILL.middle(c, "Very well", w / 2, y + ph - 24, hot ? Inks.INK : Inks.INK_SOFT);
            c.pop();
            if (on == null) look("back");
        }
    }

    /** The page on the title: who has left a door open near by, and a line for an address. */
    static final class Join extends Board {
        private final LanServerDetector.LanServerList found = new LanServerDetector.LanServerList();
        private Thread ear;
        private String typed, to;
        /** Into the dark, and then we knock. */
        private float out = -1;
        /** What stands there is from last time, and gives way to the first letter. */
        private boolean old = true;

        Join() {
            typed = Minecraft.getMinecraft().gameSettings.lastServer;
            try {
                ear = new LanServerDetector.ThreadLanServerFind(found);
                ear.start();
            } catch (java.io.IOException e) {
                // No network to listen to: there is still the line to write on.
                Hoard.LOG.warn("cannot listen for open doors: " + e);
            }
        }

        private void deaf() {
            if (ear != null) ear.interrupt();
            ear = null;
        }

        private void go(final String address) {
            if (address.trim().isEmpty()) {
                host.noise("ui.deny", .8f, 1);
                return;
            }
            deaf();
            host.noise("ui.open", .8f, 1);
            if (out >= 0) return;
            to = address.trim();
            out = 0;
        }

        @Override
        protected void draw() {
            float in = in();
            c.fill(0, 0, w, h, Inks.alpha(0xFF150D16, .5f * in));
            int pw = 230, ph = 172, x = (w - pw) / 2, y = (h - ph) / 2;
            c.push(0, 8 * (1 - in), in);
            c.pic(Sheets.vellum(pw, ph, 32), x, y);
            Letters.QUILL.middle(c, "Whose country?", w / 2, y + 12, Inks.WAX);
            Sheets.rule(c, x + 14, y + 31, pw - 29, Inks.INK_FAINT);
            List<LanServerDetector.LanServer> l = new ArrayList<LanServerDetector.LanServer>(found.getLanServers());
            if (l.isEmpty()) {
                String dots = "...".substring(0, 1 + (int) (time * 2) % 3);
                Letters.PLAIN.draw(c, "Listening for an open door near by" + dots, x + 20, y + 44, Inks.INK_FAINT);
                Letters.PLAIN.draw(c, "A friend opens theirs with Escape,", x + 20, y + 58, Inks.INK_FAINT);
                Letters.PLAIN.draw(c, "Let friends in.", x + 20, y + 69, Inks.INK_FAINT);
            }
            for (int i = 0; i < l.size() && i < 3; i++) {
                final LanServerDetector.LanServer o = l.get(i);
                String id = "found" + i, name = o.getServerMotd().replaceFirst(" - Hoard$", "") + "'s";
                int ly = y + 40 + i * 19;
                boolean hot = spot(id, x + 14, ly - 3, pw - 28, 18, () -> go(o.getServerIpPort()));
                float m = warm(id);
                if (m > .05f) c.pic(Sheets.flame(time, i), x + 20, ly, Inks.alpha(-1, m));
                Letters.QUILL.draw(c, name, x + 34, ly, hot ? Inks.INK : Inks.INK_SOFT);
            }
            Letters.PLAIN.draw(c, "Or an address:", x + 20, y + 103, Inks.INK_SOFT);
            boolean line = spot("line", x + 18, y + 113, pw - 36, 16, () -> go(typed));
            c.fill(x + 18, y + 128, pw - 36, 1, line ? Inks.WAX : Inks.INK_FAINT);
            Letters.PLAIN.draw(c, typed + (time % 1 < .55f ? "|" : ""), x + 20, y + 117, Inks.INK);
            boolean knock = spot("knock", x + 30, y + ph - 30, 70, 19, () -> go(typed)), back = spot("back", x + pw - 100, y + ph - 30, 70, 19, () -> {
                back();
                host.close();
            });
            Letters.QUILL.middle(c, "Knock", x + 65, y + ph - 27, knock ? Inks.INK : Inks.INK_SOFT);
            Letters.QUILL.middle(c, "Back", x + pw - 65, y + ph - 27, back ? Inks.INK : Inks.INK_SOFT);
            c.pop();
            if (on == null && time > .1f) look(l.isEmpty() ? "line" : "found0");
            if (out < 0) return;
            out += step * 4;
            c.fill(0, 0, w, h, Inks.alpha(Inks.NIGHT, Math.min(1, out)));
            if (out > 1.1f && to != null) {
                final String there = to;
                to = null;
                Glass.later(() -> knock(there));
            }
        }

        @Override
        protected boolean bows() {
            return out < 0;
        }

        @Override
        public boolean key(char letter, int code) {
            if (code == Keyboard.KEY_BACK) {
                old = false;
                if (!typed.isEmpty()) typed = typed.substring(0, typed.length() - 1);
                return true;
            }
            if (code == Keyboard.KEY_V && (Keyboard.isKeyDown(Keyboard.KEY_LCONTROL) || Keyboard.isKeyDown(Keyboard.KEY_LMETA))) {
                for (char k : net.minecraft.client.gui.GuiScreen.getClipboardString().trim().toCharArray()) write(k);
                return true;
            }
            return write(letter);
        }

        private boolean write(char k) {
            if (k <= ' ' || k > '~' || !old && typed.length() > 60) return false;
            typed = old ? "" + k : typed + k;
            old = false;
            look("line");
            return true;
        }

        @Override
        public boolean back() {
            deaf();
            return false;
        }
    }
}
