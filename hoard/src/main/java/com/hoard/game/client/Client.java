package com.hoard.game.client;

import com.hoard.game.Common;
import com.hoard.game.world.HoardWorld;

import net.minecraft.client.Minecraft;
import net.minecraft.world.WorldSettings;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

public final class Client extends Common {
    private static int ticks;

    /** Twentieths of a second since the game was started, whatever world we are in. */
    public static int ticks() {
        return ticks;
    }

    @SubscribeEvent
    public void sound(net.minecraftforge.fml.common.gameevent.TickEvent.ClientTickEvent e) {
        if (e.phase != net.minecraftforge.fml.common.gameevent.TickEvent.Phase.END || Minecraft.getMinecraft().isGamePaused()) return;
        ticks++;
        Noises.tick();
        Music.tick();
    }

    /** Minecraft's own music has no place here, and nor have the feet it thinks we have. */
    @SubscribeEvent
    public void quiet(net.minecraftforge.client.event.sound.PlaySoundEvent e) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.theWorld != null && !HoardWorld.is(mc.theWorld) || !e.sound.getSoundLocation().getResourceDomain().equals("minecraft")) return;
        if (e.category == net.minecraft.client.audio.SoundCategory.MUSIC || mc.theWorld != null && (e.name.startsWith("step.") || e.name.startsWith("game.") || e.name.startsWith("dig."))) e.result = null;
    }

    @Override
    public void before() {
        org.lwjgl.opengl.ContextCapabilities can = org.lwjgl.opengl.GLContext.getCapabilities();
        if (!can.OpenGL20 || !can.OpenGL30 && !can.GL_EXT_texture_array || "CARD".equals(System.getProperty("hoard.refuse"))) throw tooOld();
        // As many as Minecraft asks for, 32, but six of them for music and air instead of four.
        paulscode.sound.SoundSystemConfig.setNumberStreamingChannels(6);
        paulscode.sound.SoundSystemConfig.setNumberNormalChannels(26);
        Round.use();
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(new Round.Again());
        // Neither is ever drawn by Minecraft, so there is no model for it to look for.
        net.minecraft.client.renderer.block.statemap.StateMapperBase none = new net.minecraft.client.renderer.block.statemap.StateMapperBase() {
            @Override
            protected net.minecraft.client.resources.model.ModelResourceLocation getModelResourceLocation(net.minecraft.block.state.IBlockState s) {
                return new net.minecraft.client.resources.model.ModelResourceLocation("minecraft:stone", "normal");
            }
        };
        net.minecraftforge.client.model.ModelLoader.setCustomStateMapper(com.hoard.game.Hoard.LAND, none);
        net.minecraftforge.client.model.ModelLoader.setCustomStateMapper(com.hoard.game.Hoard.WATER, none);
    }

    /** Neither look can be drawn without layers in a picture. Forge shows this in place of the title. */
    private static RuntimeException tooOld() {
        final String[] says = {"Hoard needs a graphics card with OpenGL 3, or the driver its maker has for it.", "This one says:",
                String.valueOf(org.lwjgl.opengl.GL11.glGetString(org.lwjgl.opengl.GL11.GL_RENDERER)), String.valueOf(org.lwjgl.opengl.GL11.glGetString(org.lwjgl.opengl.GL11.GL_VERSION))};
        return new net.minecraftforge.fml.client.CustomModLoadingErrorDisplayException(says[0] + " " + says[1] + " " + says[2] + ", " + says[3], null) {
            @Override
            public void initGui(net.minecraft.client.gui.GuiErrorScreen g, net.minecraft.client.gui.FontRenderer font) {
            }

            @Override
            public void drawScreen(net.minecraft.client.gui.GuiErrorScreen g, net.minecraft.client.gui.FontRenderer font, int x, int y, float t) {
                for (int i = 0; i < says.length; i++) g.drawCenteredString(font, says[i], g.width / 2, g.height / 2 - 30 + i * 14, 0xFFFFFF);
            }
        };
    }

    @Override
    public void during() {
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(this);
        Fight.register();
        com.hoard.game.client.ui.Glass.register();
        Cast.register();
        Candle.register();
        Blown.register();
        IceNames.register();
        Gatehouse.register();
        com.hoard.game.client.tale.Folk.register();
    }

    @Override
    public void after() {
        Minecraft mc = Minecraft.getMinecraft();
        mc.entityRenderer = new Eyes(mc);
        com.hoard.game.client.ui.Glass.ready();
        // Every body is built and painted once, while there is still only a menu: in the middle of a fight it would hold up the picture.
        Thread t = new Thread(() -> {
            for (com.hoard.rpg.Foe f : com.hoard.rpg.Foe.all()) com.hoard.engine.cast.Roles.of(f.id);
            for (String k : Life.kinds()) com.hoard.engine.cast.Roles.of(k);
        }, "Hoard bodies");
        t.setDaemon(true);
        t.setPriority(Thread.MIN_PRIORITY);
        t.start();
    }

    @Override
    public void soon(Runnable r) {
        Minecraft.getMinecraft().addScheduledTask(r);
    }

    /** Goes into the country, making it first if this is the first time. */
    public static void begin(String folder) {
        Minecraft mc = Minecraft.getMinecraft();
        WorldSettings s = new WorldSettings(11, WorldSettings.GameType.ADVENTURE, false, false, HoardWorld.TYPE);
        s.enableCommands();
        mc.launchIntegratedServer(folder, "Hoard", s);
    }
}
