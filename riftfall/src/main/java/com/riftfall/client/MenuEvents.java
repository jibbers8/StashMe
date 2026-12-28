package com.riftfall.client;

import com.riftfall.Riftfall;
import com.riftfall.world.RiftWorldProvider;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiDisconnected;
import net.minecraft.client.gui.GuiDownloadTerrain;
import net.minecraft.client.gui.GuiIngameMenu;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.client.gui.inventory.GuiInventory;
import net.minecraft.client.renderer.entity.RenderPlayer;
import net.minecraft.util.IChatComponent;
import net.minecraftforge.client.event.GuiOpenEvent;
import net.minecraftforge.client.event.GuiScreenEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.lang.reflect.Field;

/** Where the menus take over from Minecraft's. */
public final class MenuEvents {
    private static final int BUTTON = 0x5249;
    private static boolean oldOnce;
    private final Minecraft mc = Minecraft.getMinecraft();
    private boolean ready;
    /** Why our connection to a friend ended, until the title has said so. */
    private volatile String cut;

    static void register() {
        Settings.load();
        MinecraftForge.EVENT_BUS.register(new MenuEvents());
        MinecraftForge.EVENT_BUS.register(new LayerCostume.Undress());
    }

    /** The next title is Minecraft's own. */
    static void keepOldTitle() {
        oldOnce = true;
    }

    /** Things that do not exist yet when the mod is set up. */
    private void prepare() {
        ready = true;
        mc.loadingScreen = new Curtain.Loader(mc);
        for (RenderPlayer r : mc.getRenderManager().getSkinMap().values()) r.addLayer(new LayerCostume(r));
    }

    @SubscribeEvent
    public void open(GuiOpenEvent e) {
        if (e.gui != null && e.gui.getClass() == GuiMainMenu.class) {
            Page.forgetScenes();
            if (oldOnce || !Settings.ownTitle) oldOnce = false;
            else e.gui = new GuiTitle(null);
        } else if (e.gui instanceof GuiDisconnected && (Menu.inHub() || mc.currentScreen instanceof GuiJoining)) {
            // Only for our own world. Anybody else's server says goodbye in its own way. This may not be the
            // game's own thread, so the screen is swapped on the next tick.
            String said = why((GuiDisconnected) e.gui);
            if (said == null) said = mc.currentScreen instanceof GuiJoining && !Menu.inHub() ? "Nobody answered at " + Settings.address + "." : "Your friend has clocked off and shut the gate.";
            cut = said;
        } else if (e.gui instanceof GuiInventory && ClientState.state != null) {
            if (ClientState.inHub()) e.setCanceled(true);
            else e.gui = new GuiBuild(false);
        } else if (e.gui instanceof GuiInventory && Menu.inHub()) {
            // There is nothing in it. The same key does whatever there is to be done with what is in front of you.
            e.setCanceled(true);
            Staff.use();
        } else if (e.gui instanceof GuiIngameMenu) {
            if (Menu.inHub() && ClientState.inHub()) e.gui = new GuiBreak();
            else if (ClientState.state != null) e.gui = new GuiPause();
        } else if (e.gui instanceof GuiDownloadTerrain) {
            boolean down = mc.theWorld != null && mc.theWorld.provider instanceof RiftWorldProvider;
            if (down || Curtain.isDown() || Menu.inHub() || ClientState.state != null) Curtain.drop(Curtain.isDown() ? Curtain.toRun() : down, null);
            Curtain.moving();
        }
    }

    /** What the vanilla screen would have said, on one line. Null if it had nothing to say, or only that there was nobody there. */
    private static String why(GuiDisconnected g) {
        for (Field f : GuiDisconnected.class.getDeclaredFields()) {
            if (f.getType() != IChatComponent.class) continue;
            try {
                f.setAccessible(true);
                IChatComponent c = (IChatComponent) f.get(g);
                String s = c == null ? "" : c.getUnformattedText().replace('\n', ' ').trim();
                if (s.isEmpty() || s.equals("Disconnected") || s.equals("Server closed")) break;
                if (s.contains("java.io.IOException") || s.contains("ConnectException") || s.contains("Connection refused") || s.contains("timed out") || s.contains("no further information") || s.contains("Unknown host") || s.contains("NoRouteToHost")) break;
                return s;
            } catch (IllegalAccessException x) {
                Riftfall.LOG.debug("No reason to give", x);
            }
        }
        return null;
    }

    @SubscribeEvent
    public void tick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        if (!ready) prepare();
        // "Press E to open your inventory", over a menu, in a game with no inventory.
        if (Menu.inHub() || ClientState.state != null || Curtain.isDown()) mc.guiAchievement.clearAchievements();
        if (cut != null && mc.currentScreen instanceof GuiDisconnected) mc.displayGuiScreen(new GuiTitle(cut));
        if (!(mc.currentScreen instanceof GuiJoining)) cut = null;
        Flow.tick(mc);
        Curtain.tick(mc);
        if (!mc.isGamePaused()) Hud.tick(mc);
        Hints.tick(mc);
    }

    /** After everything, whatever else is on the screen. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void frame(TickEvent.RenderTickEvent e) {
        if (e.phase == TickEvent.Phase.END) Curtain.frame(mc);
    }

    /** Whether a menu is up that the dials of the run would show through. */
    static boolean covered() {
        net.minecraft.client.gui.GuiScreen g = Minecraft.getMinecraft().currentScreen;
        return g instanceof Page || g instanceof GuiSummary;
    }

    /** One at a time: cancelling the lot at once would also skip Minecraft tidying up after the world. */
    @SubscribeEvent
    public void behind(RenderGameOverlayEvent.Pre e) {
        if (e.type != RenderGameOverlayEvent.ElementType.ALL && covered()) e.setCanceled(true);
    }

    @SubscribeEvent
    public void overlay(RenderGameOverlayEvent.Post e) {
        if (e.type != RenderGameOverlayEvent.ElementType.ALL || covered()) return;
        Hints.draw(mc, e.resolution);
        Staff.draw(mc, e.resolution);
        if (!ClientState.inHub()) Prompt.draw(mc, e.resolution);
    }

    // ---- Minecraft's title, for those who keep it

    @SubscribeEvent
    public void buttons(GuiScreenEvent.InitGuiEvent.Post e) {
        if (e.gui.getClass() != GuiMainMenu.class) return;
        e.buttonList.add(new GuiButton(BUTTON, e.gui.width / 2 - 100, e.gui.height / 4 + 24, "Riftfall"));
    }

    @SubscribeEvent
    public void pressed(GuiScreenEvent.ActionPerformedEvent.Post e) {
        if (e.gui.getClass() != GuiMainMenu.class || e.button.id != BUTTON) return;
        if (Settings.ownTitle) mc.displayGuiScreen(new GuiTitle(null));
        else Flow.play();
    }
}
