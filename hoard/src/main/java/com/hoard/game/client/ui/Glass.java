package com.hoard.game.client.ui;

import com.hoard.engine.gl.Renderer;
import com.hoard.engine.gl.Stage;
import com.hoard.engine.glass.Board;
import com.hoard.engine.glass.Hud;
import com.hoard.engine.glass.Inks;
import com.hoard.engine.land.Places;
import com.hoard.game.Hoard;
import com.hoard.game.client.Eyes;
import com.hoard.game.fight.Blow;
import com.hoard.game.world.HoardWorld;
import com.hoard.rpg.Lands;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.gui.GuiChat;
import net.minecraft.client.gui.GuiDownloadTerrain;
import net.minecraft.client.gui.GuiGameOver;
import net.minecraft.client.gui.GuiIngameMenu;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.client.gui.GuiMultiplayer;
import net.minecraft.client.gui.GuiSelectWorld;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraftforge.client.GuiIngameForge;
import net.minecraftforge.client.event.GuiOpenEvent;
import net.minecraftforge.client.event.GuiScreenEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.InputEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.lwjgl.input.Keyboard;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Everything on the glass while one plays, and the one place the rest of the client tells it things. In the country Minecraft's own is
 * never drawn at all.
 */
public final class Glass {
    /** What fills in the {@link Hud.Now} each frame. Each part of the game that has something to show adds its own. */
    public interface Teller {
        void tell(Hud.Now now, float partial);
    }

    public static final List<Teller> TELLERS = new ArrayList<Teller>();
    /** If not 0, the time each frame is to take, for films made on a slow machine. */
    public static float frame;
    static Hud hud = new Hud();
    private static final List<Said> SAID = new ArrayList<Said>();
    private static String here = "", hint, hintKey;
    private static int hintLeft;
    /** Whether Minecraft still wants to tell them how to open the inventory. Not while we are in the country. */
    private static boolean was, hintWas;

    /** What it was before we came, or false if we have not touched it. */
    static boolean hintWas() {
        return was && hintWas;
    }

    private static final class Said {
        final Hud.Word word = new Hud.Word();
        double x, y, z;
    }

    private Glass() {
    }

    public static void register() {
        Controls.register();
        Tally.register();
        Veil.register();
        MinecraftForge.EVENT_BUS.register(new Glass());
    }

    public static void ready() {
        Choices.load();
        Pane.ready();
        Spare.ready();
    }

    /** The same for every picture of our country: what the player has chosen about how it looks. */
    public static void dress(Stage s) {
        s.rich = Choices.rich;
        s.quality.all(Choices.work < 0 ? Renderer.usual() : Choices.work);
        s.quality.far = Choices.sight == 0 ? 448 : Choices.sight == 1 ? 960 : 1536;
        Spare.dress(s.quality);
    }

    public static float steady(float step) {
        return frame > 0 ? frame : Math.min(.25f, step);
    }

    // ---- told by the rest of the game

    /** Something has come to us: "weapon", "spell", "charm", "armour", "item"; n of them. */
    public static void took(String kind, String id, String name, int n) {
        hud.note(kind + "." + id, n > 1 ? name + " × " + n : name);
    }

    public static void note(String icon, String words) {
        hud.note(icon, words);
    }

    /** Something found that changes how one plays: shown large for a moment. */
    public static void found(String icon, String name, String says, String kind) {
        hud.found(icon, name, says, kind);
    }

    /** A blow of a friend's has landed somewhere in the world. Shown if it is worth knowing; ours are in {@link Tally}. */
    public static void hurt(double x, double y, double z, float amount, boolean critical, Blow.Prime prime) {
        if (Choices.numbers == 0 || !critical && prime == Blow.Prime.NONE) return;
        int c = Tally.colour(prime, critical ? Inks.FLAME : Inks.PALE);
        word("" + Math.max(1, Math.round(amount)), x, y, z, c, critical || prime != Blow.Prime.NONE);
    }

    /** A word in the world, rising. */
    public static void word(String text, double x, double y, double z, int colour, boolean large) {
        Said s = new Said();
        s.word.text = text;
        s.word.colour = colour;
        s.word.large = large;
        s.word.life = large ? 1 : .7f;
        s.x = x + (Math.random() - .5) * .5;
        s.y = y;
        s.z = z + (Math.random() - .5) * .5;
        SAID.add(s);
        if (SAID.size() > 24) SAID.remove(0);
    }

    /** Arriving somewhere. */
    public static void place(String name, String says, boolean first) {
        hud.place(name, says, first);
    }

    /** A line of the squire's own, at the foot of the picture. */
    public static void say(String words) {
        hud.say(words);
    }

    /** Something about the game and not in it, small and once. It waits until there is a glass to put it on. */
    static void small(String words) {
        small = words;
        smallAge = 0;
    }

    /** The same over the title, where there is no glass to put it on. */
    static void aside(Window w, float step) {
        if (small == null) return;
        smallAge += Math.min(.5f, step);
        com.hoard.engine.glass.Letters l = com.hoard.engine.glass.Letters.PLAIN;
        int line = 8;
        for (String s : l.wrap(small, Math.min(190, w.wide / 2 - 20))) {
            l.rimmed(w, s, w.wide - 8 - l.width(s), line, com.hoard.engine.glass.Inks.alpha(com.hoard.engine.glass.Inks.DIM, Math.min(1, Math.min(smallAge * 2, 11 - smallAge))));
            line += 11;
        }
        if (smallAge > 10.8f) small = null;
    }

    private static float smallAge;

    private static String small;

    /** Whether anybody has already said this tick what a key would do. */
    public static boolean hinted() {
        return hintLeft > 2;
    }

    /** Something we cannot see is about to strike. way: degrees to the right of where we look. */
    public static void warn(float way) {
        hud.warn(way);
    }

    /** Somebody has hit us from where we do not look. way: the same. */
    public static void struck(float way) {
        hud.struck(way);
    }

    /** What a key would do now: "{key.hoard.talk} Talk to the reeve". Said again every tick for as long as it is so. */
    public static void hint(String words) {
        hint = words;
        hintLeft = 3;
    }

    /** Whether something on the glass has the mouse and the keys, so that nothing else should listen to them. */
    public static boolean busy() {
        return Minecraft.getMinecraft().currentScreen != null || Hold.on();
    }

    static Stage stage() {
        Minecraft mc = Minecraft.getMinecraft();
        return mc.entityRenderer instanceof Eyes ? ((Eyes) mc.entityRenderer).stage : null;
    }

    /** Where a place in the world is on the glass: x, y and how far in front, which is less than 0 for behind us. */
    public static float[] see(double x, double y, double z) {
        Stage s = stage();
        ScaledResolution r = new ScaledResolution(Minecraft.getMinecraft());
        double w = r.getScaledWidth_double(), h = r.getScaledHeight_double();
        double dx = x - s.x, dy = y - s.y, dz = z - s.z, yaw = Math.toRadians(s.yaw), pitch = Math.toRadians(s.pitch), roll = Math.toRadians(s.roll);
        double ahead = -dx * Math.sin(yaw) + dz * Math.cos(yaw), side = -dx * Math.cos(yaw) - dz * Math.sin(yaw);
        double far = ahead * Math.cos(pitch) - dy * Math.sin(pitch), up = ahead * Math.sin(pitch) + dy * Math.cos(pitch);
        double k = h / 2 / Math.tan(Math.toRadians(s.fov) / 2) / Math.max(.05, Math.abs(far)), a = side * k, b = -up * k;
        return new float[]{(float) (w / 2 + a * Math.cos(roll) - b * Math.sin(roll)), (float) (h / 2 + b * Math.cos(roll) + a * Math.sin(roll)), (float) far};
    }

    private static double wasX, wasZ;
    private static Runnable later;

    /** Done at the start of the next tick, because nobody may change worlds in the middle of drawing one. */
    static void later(Runnable r) {
        later = r;
    }

    static void leave() {
        Minecraft mc = Minecraft.getMinecraft();
        net.minecraft.server.integrated.IntegratedServer s = mc.getIntegratedServer();
        if (mc.isIntegratedServerRunning() && s != null && !s.isServerStopped()) {
            // Our own country is told to stop before we hang up, and not after, as Minecraft does it. It stops by itself as soon as it sees us gone,
            // and then never comes to the thing Minecraft asks of it next and waits for: with friends here, where nothing stands still, the game could freeze on leaving.
            mc.loadingScreen.displayLoadingString("");
            s.initiateShutdown();
            while (!s.isServerStopped()) try {
                Thread.sleep(10);
            } catch (InterruptedException e) {
                break;
            }
        }
        if (mc.theWorld != null) mc.theWorld.sendQuittingDisconnectingPacket();
        mc.loadWorld(null);
        mc.displayGuiScreen(new Title());
    }

    // ---- drawing

    /** Stands where Minecraft's own hearts and hunger were. */
    private static final class Over extends GuiIngameForge {
        private final Minecraft mc;
        private long last;

        Over(Minecraft mc) {
            super(mc);
            this.mc = mc;
        }

        @Override
        public void renderGameOverlay(float partial) {
            if (!HoardWorld.is(mc.theWorld)) {
                super.renderGameOverlay(partial);
                return;
            }
            long t = System.nanoTime();
            float step = steady(last == 0 ? 0 : (t - last) / 1e9f);
            last = t;
            mc.entityRenderer.setupOverlayRendering();
            Window w = Window.GLASS.begin();
            try {
                if (!mc.isGamePaused() && mc.thePlayer != null) fill(w, partial, step);
                if (mc.currentScreen != null || Hold.on() || Curtain.down()) Choices.settle(5);
                else Choices.judge(step);
                if (small != null && !Hold.on() && !Curtain.down()) {
                    hud.small(small);
                    small = null;
                }
                boolean hidden = mc.gameSettings.hideGUI || mc.currentScreen instanceof Show && ((Show) mc.currentScreen).board.stops() || Hold.on();
                float part = Math.min(.05f, step);
                hud.now.seen = hidden ? Math.max(0, hud.now.seen - part / .15f) : Math.min(1, hud.now.seen + part / .2f);
                Veil.draw(w, w.wide, w.high, mc.isGamePaused() ? 0 : step);
                if (!mc.gameSettings.hideGUI) {
                    // Nothing on it moves while the world stands still, but it does not vanish either.
                    if (!mc.isGamePaused()) hud.draw(w, step);
                    else if (hud.now.seen > 0) hud.draw(w, 0);
                    Hold.draw(w, step);
                    if (!Hold.on() && !mc.isGamePaused()) com.hoard.game.client.tale.Greeting.draw(w, step);
                    if (!(mc.currentScreen instanceof Show)) Show.parting(w, step);
                }
                Curtain.over(w, step);
            } finally {
                w.end();
            }
        }
    }

    private static void fill(Window w, float partial, float step) {
        Hud.Now n = hud.now;
        EntityPlayerSP p = Minecraft.getMinecraft().thePlayer;
        n.foes.clear();
        n.words.clear();
        n.tips.clear();
        n.heard = null;
        n.shapes = Choices.marks;
        n.wide = w.wide;
        n.high = w.high;
        n.health = p.getHealth();
        n.most = p.getMaxHealth();
        boolean stands = p.motionX * p.motionX + p.motionZ * p.motionZ < 4e-4 && !p.isSwingInProgress;
        n.still = stands ? n.still + step : 0;
        n.aim = 0;
        n.draw = 0;
        n.hint = hintLeft > 0 && hint != null ? Controls.words(hint) : null;
        n.spellKeys[0] = Controls.name("key.hoard.spell1");
        n.spellKeys[1] = Controls.name("key.hoard.spell2");
        n.spellKeys[2] = Controls.name("key.hoard.spell3");
        n.drink = Controls.name("key.hoard.drink");
        n.dragonKey = Controls.name("key.hoard.dragon");
        n.dragonReady = com.hoard.game.client.Pup.ready();
        n.dragonDoes = com.hoard.game.client.Pup.does();
        n.dragonEnds = com.hoard.game.client.Pup.ends();
        for (Iterator<Said> i = SAID.iterator(); i.hasNext(); ) {
            Said s = i.next();
            s.word.age += step;
            if (s.word.age >= s.word.life) {
                i.remove();
                continue;
            }
            float[] at = see(s.x, s.y, s.z);
            if (at[2] < .3f) continue;
            s.word.x = at[0];
            s.word.y = at[1];
            n.words.add(s.word);
        }
        Tally.fill(n.words, step);
        for (Teller t : TELLERS) t.tell(n, partial);
    }

    // ---- Minecraft's own screens

    @SubscribeEvent(priority = EventPriority.LOW)
    public void open(GuiOpenEvent e) {
        Minecraft mc = Minecraft.getMinecraft();
        if (e.gui instanceof GuiMainMenu && !Title.minecrafts) {
            e.gui = new Title();
            return;
        }
        if (e.gui instanceof net.minecraft.client.gui.GuiDisconnected && !Title.minecrafts) e.gui = Doors.shut((net.minecraft.client.gui.GuiDisconnected) e.gui);
        if (e.gui instanceof Show) Title.minecrafts = false;
        if (e.gui instanceof GuiSelectWorld || e.gui instanceof GuiMultiplayer) Title.minecrafts = true;
        if (e.gui instanceof GuiDownloadTerrain && HoardWorld.is(mc.theWorld)) e.gui = new Dark(false);
        if (!HoardWorld.is(mc.theWorld) || mc.thePlayer == null) return;
        // Falling in a fight never comes to this; anything else that kills us puts us straight back.
        if (e.gui instanceof GuiGameOver) {
            e.gui = new Dark(true);
            later(() -> mc.thePlayer.respawnPlayer());
        } else if (e.gui instanceof GuiIngameMenu) e.gui = new Show(Doors.pause());
        else if (e.gui instanceof GuiContainer || e.gui instanceof GuiChat && !mc.thePlayer.capabilities.isCreativeMode) e.setCanceled(true);
    }

    private static Over over;
    private static net.minecraft.client.gui.GuiIngame theirGlass;
    private static net.minecraft.client.LoadingScreenRenderer theirCurtain;

    private static final int BACK = 48170;

    /** The way back to our title from Minecraft's. */
    @SubscribeEvent
    public void made(GuiScreenEvent.InitGuiEvent.Post e) {
        if (e.gui instanceof GuiMainMenu || e.gui instanceof GuiSelectWorld) e.buttonList.add(new net.minecraft.client.gui.GuiButton(BACK, 6, 6, 60, 20, "Hoard"));
    }

    @SubscribeEvent
    public void back(GuiScreenEvent.ActionPerformedEvent.Pre e) {
        if (e.button.id != BACK || !(e.gui instanceof GuiMainMenu || e.gui instanceof GuiSelectWorld)) return;
        e.setCanceled(true);
        Minecraft.getMinecraft().displayGuiScreen(new Title());
    }

    /** Between asking for the country and standing in it. */
    static final class Dark extends net.minecraft.client.gui.GuiScreen {
        /** Come instead of Minecraft's own page for the dead. That one it takes away itself when one lives again; this one has to go by itself. */
        private final boolean fallen;

        Dark(boolean fallen) {
            this.fallen = fallen;
        }

        @Override
        public void updateScreen() {
            if (fallen && mc.thePlayer != null && mc.thePlayer.getHealth() > 0 && !mc.thePlayer.isDead) mc.displayGuiScreen(null);
        }

        @Override
        public void drawScreen(int x, int y, float partial) {
            Window w = Window.GLASS.begin();
            Curtain.paint(w);
            w.end();
            Curtain.drop();
        }

        @Override
        protected void keyTyped(char c, int code) {
        }

        @Override
        public boolean doesGuiPauseGame() {
            return false;
        }
    }

    @SubscribeEvent
    public void pressed(InputEvent.KeyInputEvent e) {
        if (Keyboard.getEventKeyState() && !Keyboard.isRepeatEvent()) Pane.key(Keyboard.getEventKey());
    }

    @SubscribeEvent
    public void pressed(GuiScreenEvent.KeyboardInputEvent.Pre e) {
        if (!(e.gui instanceof net.minecraft.client.gui.GuiControls) && Keyboard.getEventKeyState() && !Keyboard.isRepeatEvent() && Pane.key(Keyboard.getEventKey())) e.setCanceled(true);
    }

    private long hiddenLast;

    /** Minecraft draws nothing over the world while the marks are hidden, but the dark has to come down all the same. */
    @SubscribeEvent
    public void hidden(TickEvent.RenderTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getMinecraft();
        long t = System.nanoTime();
        float step = steady((t - hiddenLast) / 1e9f);
        hiddenLast = t;
        if (!mc.gameSettings.hideGUI || mc.currentScreen != null || !Curtain.down() || !HoardWorld.is(mc.theWorld)) return;
        mc.entityRenderer.setupOverlayRendering();
        Window w = Window.GLASS.begin();
        Curtain.over(w, step);
        w.end();
    }

    // ---- where we are

    /** Carried a long way at once: looked for before the picture is drawn, and not only at the next tick, or the new place would flash up before the dark. */
    @SubscribeEvent
    public void carried(TickEvent.RenderTickEvent e) {
        Minecraft mc = Minecraft.getMinecraft();
        if (e.phase != TickEvent.Phase.START || wasX == 0 || mc.thePlayer == null || !HoardWorld.is(mc.theWorld)) return;
        if (Math.abs(mc.thePlayer.posX - wasX) + Math.abs(mc.thePlayer.posZ - wasZ) <= 40) return;
        Curtain.drop();
        wasX = mc.thePlayer.posX;
        wasZ = mc.thePlayer.posZ;
    }

    @SubscribeEvent
    public void tick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        Controls.settleIn();
        if (later != null) {
            Runnable r = later;
            later = null;
            r.run();
        }
        Minecraft mc = Minecraft.getMinecraft();
        Choices.arrive();
        Pane.tick();
        boolean in = HoardWorld.is(mc.theWorld) && mc.thePlayer != null;
        // Minecraft makes these two after every mod has had its say. In any other world they are whoever's they were; on our title ours already, for the way in.
        boolean ours = HoardWorld.is(mc.theWorld) || mc.theWorld == null && !Title.minecrafts;
        if (ours && !(mc.ingameGUI instanceof Over)) {
            theirGlass = mc.ingameGUI;
            mc.ingameGUI = over == null ? over = new Over(mc) : over;
        } else if (!ours && mc.ingameGUI instanceof Over && theirGlass != null) mc.ingameGUI = theirGlass;
        if (ours && !(mc.loadingScreen instanceof Curtain)) {
            theirCurtain = mc.loadingScreen;
            mc.loadingScreen = new Curtain(mc);
        } else if (!ours && mc.loadingScreen instanceof Curtain && theirCurtain != null) mc.loadingScreen = theirCurtain;
        Controls.in(in);
        if (in) {
            // "Press E to open your inventory": not here, where E is for something else.
            mc.guiAchievement.clearAchievements();
            // Carried a long way at once, by the stones or by dying: the dark comes down until there is something to see.
            if (wasX != 0 && Math.abs(mc.thePlayer.posX - wasX) + Math.abs(mc.thePlayer.posZ - wasZ) > 40) {
                Curtain.drop();
                hud.away();
            }
            if (wasX == 0) Choices.settle(10);
            wasX = mc.thePlayer.posX;
            wasZ = mc.thePlayer.posZ;
        } else wasX = 0;
        if (in != was) {
            was = in;
            if (in) hintWas = mc.gameSettings.showInventoryAchievementHint;
            mc.gameSettings.showInventoryAchievementHint = !in && hintWas;
            if (in) com.hoard.game.Hardness.say(Choices.hard);
            if (in && !mc.isIntegratedServerRunning()) com.hoard.game.coop.Same.say();
            hud = new Hud();
            here = "";
            SAID.clear();
            NAMED.clear();
            Tally.clear();
            Hold.let();
        }
        if (!in || mc.isGamePaused()) return;
        if (hintLeft > 0) hintLeft--;
        if (mc.thePlayer.ticksExisted % 10 == 0) whereabouts(mc.thePlayer);
        Hold.tick();
    }

    private static final java.util.Map<String, Long> NAMED = new java.util.HashMap<String, Long>();

    private static void whereabouts(EntityPlayerSP p) {
        Places.Place best = null;
        float nearest = Float.MAX_VALUE;
        for (Places.Place o : Hoard.places().all) {
            Lands.Land l = Lands.of(o.name);
            if (l == null) continue;
            // Where circles overlap, the one we are deepest in; and a small place before the region it is in.
            double far = Math.hypot(p.posX - o.x, p.posZ - o.z) / Math.max(1, o.size);
            boolean same = o.name.equals(here);
            if (far > (same ? 1.15 : 1)) continue;
            float score = (float) far + (l.small ? 0 : 2) - (same ? .15f : 0);
            if (score < nearest) {
                nearest = score;
                best = o;
            }
        }
        if (best == null || best.name.equals(here)) return;
        // Not while there is a lord in the room: it is he whom one came to look at.
        if (com.hoard.game.client.Lords.by(p, 26)) return;
        here = best.name;
        // Where one goes to and fro over an edge, or fights on it, a name is not said again and again.
        long now = System.currentTimeMillis();
        Long said = NAMED.put(here, now);
        if (said != null && now - said < 180000) return;
        Lands.Land l = Lands.of(best.name, d -> com.hoard.game.client.Passing.flag("freed." + d));
        String flag = "named." + l.mark.replace(' ', '.');
        place(l.name, l.says, !com.hoard.game.client.Passing.flag(flag));
        net.minecraft.nbt.NBTTagCompound t = new net.minecraft.nbt.NBTTagCompound();
        t.setString("name", l.name);
        t.setString("flag", flag);
        com.hoard.game.net.Wire.toServer("here", t);
    }

    /** What the place we are in is marked as, or "". */
    public static String here() {
        return here;
    }
}
