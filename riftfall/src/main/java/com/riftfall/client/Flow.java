package com.riftfall.client;

import com.riftfall.Riftfall;
import com.riftfall.core.PlayerClass;
import com.riftfall.net.Net;
import com.riftfall.run.Hub;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.multiplayer.GuiConnecting;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.CompressedStreamTools;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.server.integrated.IntegratedServer;
import net.minecraft.world.WorldSettings;
import net.minecraft.world.WorldType;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.SocketException;
import java.util.Collections;

/** Gets from one place to another: into the hub, down, back up, to a friend's, to the title. */
final class Flow {
    private enum Want { NOTHING, RESUME, HOST }

    private static Want want = Want.NOTHING;
    /** Where friends can join, once the hub has been opened to them, or null. */
    static String address;
    private static int idle;

    private Flow() {}

    // ---- the hub's folder

    /** The marked folder if there is one, or the first free name. A folder without our mark is somebody's world. */
    private static File folder() {
        File saves = new File(Minecraft.getMinecraft().mcDataDir, "saves");
        File free = null;
        for (int i = 1; i < 50; i++) {
            File f = new File(saves, Hub.FOLDER + (i == 1 ? "" : "-" + i));
            if (new File(f, Hub.MARK).isFile()) return f;
            if (free == null && !f.exists()) free = f;
        }
        return free;
    }

    /** What can be read of the player's progress without starting the world. */
    static final class Glance {
        int bronze, runs, stage;
        PlayerClass cls = PlayerClass.VANGUARD, savedCls;
        int savedFloor, savedTime;
    }

    static Glance glance() {
        Glance g = new Glance();
        File dir = folder();
        if (dir == null || !dir.isDirectory()) return g;
        String id = String.valueOf(Minecraft.getMinecraft().getSession().getProfile().getId()), name = Minecraft.getMinecraft().getSession().getUsername();
        try {
            File level = new File(dir, "level.dat");
            if (!level.isFile()) level = new File(dir, "level.dat_old");
            NBTTagCompound kept = read(level).getCompoundTag("Data").getCompoundTag("Player").getCompoundTag("ForgeData").getCompoundTag(EntityPlayer.PERSISTED_NBT_TAG);
            NBTTagCompound p = kept.getCompoundTag("riftfall");
            g.bronze = p.getInteger("shards");
            g.runs = p.getInteger("runs");
            g.cls = PlayerClass.byName(p.getString("cls"));
            g.stage = Menu.stage(Menu.ranks(p.getIntArray("upgrades")));
            if (!kept.hasKey("riftfallBackup")) return g;
            NBTTagCompound runs = read(new File(dir, "data/riftfall_runs.dat")).getCompoundTag("data").getCompoundTag("runs");
            for (String k : runs.getKeySet()) {
                NBTTagCompound r = runs.getCompoundTag(k);
                NBTTagList l = r.getTagList("players", 10);
                for (int i = 0; i < l.tagCount(); i++) {
                    NBTTagCompound x = l.getCompoundTagAt(i);
                    if (!x.getString("uuid").equals(id) && !x.getString("name").equals(name)) continue;
                    g.savedCls = PlayerClass.byName(x.getString("cls"));
                    g.savedFloor = r.getInteger("floor");
                    g.savedTime = r.getInteger("time");
                }
            }
        } catch (IOException e) {
            Riftfall.LOG.warn("Could not look at the saved run, so the title will not mention it", e);
        }
        return g;
    }

    private static NBTTagCompound read(File f) throws IOException {
        if (!f.isFile()) return new NBTTagCompound();
        FileInputStream in = new FileInputStream(f);
        try {
            return CompressedStreamTools.readCompressed(in);
        } finally {
            in.close();
        }
    }

    // ---- going places

    static void play() {
        enter(Want.NOTHING);
    }

    static void resume() {
        enter(Want.RESUME);
    }

    static void host() {
        enter(Want.HOST);
    }

    private static void enter(final Want w) {
        if (Curtain.isDown()) return;
        Curtain.drop(w == Want.RESUME, new Runnable() {
            @Override
            public void run() {
                want = w;
                address = null;
                open();
            }
        });
    }

    private static void open() {
        Minecraft mc = Minecraft.getMinecraft();
        File dir = folder();
        try {
            if (dir == null) throw new IOException("no free folder name for the Riftfall world");
            File mark = new File(dir, Hub.MARK);
            if (!mark.isFile() && (!dir.isDirectory() && !dir.mkdirs() || !mark.createNewFile())) throw new IOException("could not write " + mark);
        } catch (IOException e) {
            Riftfall.LOG.error("Could not make the world that runs are kept in", e);
            Curtain.lift();
            mc.displayGuiScreen(new GuiTitle("Could not write to the saves folder. The log says why."));
            return;
        }
        WorldSettings fresh = null;
        if (mc.getSaveLoader().getWorldInfo(dir.getName()) == null) {
            fresh = new WorldSettings(0, WorldSettings.GameType.ADVENTURE, false, false, WorldType.FLAT);
            // Despite its name this sets the flat world's layers: one of air, and nothing else.
            fresh.setWorldName("3;minecraft:air;127;");
        }
        mc.launchIntegratedServer(dir.getName(), Hub.NAME, fresh);
    }

    static void join(final GuiScreen up, final String where) {
        Settings.address = where;
        Settings.save();
        address = null;
        want = Want.NOTHING;
        Minecraft mc = Minecraft.getMinecraft();
        mc.displayGuiScreen(new GuiJoining(up, mc, where));
    }

    /** Leaves whatever world this is, which saves it. */
    static void title() {
        if (Curtain.isDown()) return;
        Curtain.drop(false, new Runnable() {
            @Override
            public void run() {
                Minecraft mc = Minecraft.getMinecraft();
                if (mc.theWorld != null) {
                    mc.theWorld.sendQuittingDisconnectingPacket();
                    mc.loadWorld(null);
                }
                mc.displayGuiScreen(new GuiMainMenu());
            }
        });
    }

    /** Down with the curtain first, then ask. */
    static void descend(final String action, final String seed) {
        if (Curtain.isDown()) return;
        Curtain.drop(true, new Runnable() {
            @Override
            public void run() {
                act(action, 0, 0, seed);
            }
        });
    }

    static void act(String action, int i, int v, String s) {
        if (Minecraft.getMinecraft().thePlayer == null) return;
        NBTTagCompound t = new NBTTagCompound();
        t.setString("a", action);
        t.setInteger("i", i);
        t.setInteger("v", v);
        t.setString("s", s);
        Net.toServer(Net.ACTION, t);
    }

    static boolean connecting(GuiScreen g) {
        return g instanceof GuiConnecting;
    }

    // ---- messages

    static void menu(NBTTagCompound t) {
        Minecraft mc = Minecraft.getMinecraft();
        Menu m = Menu.now = new Menu(t);
        Want w = want;
        want = Want.NOTHING;
        if (!m.note.isEmpty()) Curtain.lift();
        if (w == Want.RESUME && m.savedCls != null) {
            act("resume", 0, 0, "");
            return;
        }
        if (w == Want.HOST) share();
        if (mc.currentScreen instanceof Page) ((Page) mc.currentScreen).refreshed();
        else if (t.getBoolean("push")) return;
        else if (m.inRun) {
            if (ClientState.state != null) mc.displayGuiScreen(new GuiPause());
        }
        else mc.displayGuiScreen(new GuiAltar());
    }

    /** Opens this world to the local network. False if it was not possible. */
    static boolean share() {
        IntegratedServer s = Minecraft.getMinecraft().getIntegratedServer();
        if (s == null || !Menu.inHub()) return false;
        if (address != null) return true;
        String port = s.shareToLAN(WorldSettings.GameType.ADVENTURE, false);
        if (port == null) return false;
        address = local() + ":" + port;
        return true;
    }

    /** This computer as others on the same network see it. */
    private static String local() {
        String any = "localhost";
        try {
            for (NetworkInterface n : Collections.list(NetworkInterface.getNetworkInterfaces())) {
                if (!n.isUp() || n.isLoopback() || n.isVirtual()) continue;
                for (InetAddress a : Collections.list(n.getInetAddresses())) {
                    if (!(a instanceof Inet4Address)) continue;
                    if (a.isSiteLocalAddress()) return a.getHostAddress();
                    if (!a.isLinkLocalAddress()) any = a.getHostAddress();
                }
            }
        } catch (SocketException e) {
            Riftfall.LOG.debug("No network to list", e);
        }
        return any;
    }

    // ---- each tick

    static void tick(Minecraft mc) {
        if (mc.theWorld == null) {
            Menu.now = null;
            idle = 0;
            if (!mc.isIntegratedServerRunning()) address = null;
            return;
        }
        // In the hub there is nothing behind the menus, so one must always be open.
        boolean stranded = Menu.inHub() && mc.currentScreen == null && ClientState.state == null && !Curtain.isDown();
        idle = stranded ? idle + 1 : 0;
        if (idle == 10 || idle > 0 && idle % 60 == 0) act("refresh", 0, 0, "");
    }
}
