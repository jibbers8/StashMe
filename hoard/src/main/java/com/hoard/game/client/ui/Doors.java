package com.hoard.game.client.ui;

import com.hoard.engine.glass.Inks;
import com.hoard.engine.glass.JoinBoard;
import com.hoard.engine.glass.PauseBoard;
import com.hoard.engine.glass.ShutBoard;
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
        return new Title(new ShutBoard(why));
    }

    /** The page on the title, with an ear at the door. */
    static JoinBoard join() {
        final LanServerDetector.LanServerList found = new LanServerDetector.LanServerList();
        return new JoinBoard(Minecraft.getMinecraft().gameSettings.lastServer, new JoinBoard.Acts() {
            private Thread ear = listen(found);

            @Override
            public List<String> found() {
                List<String> l = new ArrayList<String>();
                for (Object o : found.getLanServers()) l.add(((LanServerDetector.LanServer) o).getServerMotd().replaceFirst(" - Hoard$", "") + "'s");
                return l;
            }

            @Override
            public String where(int i) {
                return ((LanServerDetector.LanServer) found.getLanServers().get(i)).getServerIpPort();
            }

            @Override
            public String pasted(int code) {
                boolean held = Keyboard.isKeyDown(Keyboard.KEY_LCONTROL) || Keyboard.isKeyDown(Keyboard.KEY_RCONTROL) || Keyboard.isKeyDown(Keyboard.KEY_LMETA) || Keyboard.isKeyDown(Keyboard.KEY_RMETA);
                return code == Keyboard.KEY_V && held ? net.minecraft.client.gui.GuiScreen.getClipboardString().trim() : null;
            }

            @Override
            public void deaf() {
                if (ear != null) ear.interrupt();
                ear = null;
            }

            @Override
            public void knock(final String address) {
                Glass.later(() -> Doors.knock(address));
            }
        });
    }

    private static Thread listen(LanServerDetector.LanServerList found) {
        try {
            Thread t = new LanServerDetector.ThreadLanServerFind(found);
            t.start();
            return t;
        } catch (java.io.IOException e) {
            // No network to listen to: there is still the line to write on.
            Hoard.LOG.warn("cannot listen for open doors: " + e);
            return null;
        }
    }

    /** What may be done while the game stands still. */
    static PauseBoard pause() {
        return new PauseBoard(new PauseBoard.Acts() {
            @Override
            public boolean ours() {
                return Doors.ours();
            }

            @Override
            public boolean open() {
                return Doors.open();
            }

            @Override
            public boolean let() {
                return Doors.let();
            }

            @Override
            public String address() {
                return Doors.address();
            }

            @Override
            public boolean pack() {
                // Not in the middle of a scene, and not for the dying: as with its key.
                return !Hold.on() && !com.hoard.game.client.Mine.dying();
            }

            @Override
            public void act(String id) {
                if (id.equals("settings")) Minecraft.getMinecraft().displayGuiScreen(new Show(Choices.board(() -> Show.open(pause()))));
                else if (id.equals("pack")) com.hoard.game.client.tale.Bags.pack(-1);
                else if (id.equals("home")) com.hoard.game.net.Wire.toServer("home", null);
                else Glass.later(Glass::leave);
            }
        });
    }
}
