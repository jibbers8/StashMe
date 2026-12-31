package com.hoard.game.client;

import com.hoard.game.Common;
import com.hoard.game.world.HoardWorld;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.world.WorldSettings;
import net.minecraftforge.client.event.GuiOpenEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.common.MinecraftForge;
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
        // As many as Minecraft asks for, 32, but six of them for music and air instead of four.
        paulscode.sound.SoundSystemConfig.setNumberStreamingChannels(6);
        paulscode.sound.SoundSystemConfig.setNumberNormalChannels(26);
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

    @Override
    public void during() {
        MinecraftForge.EVENT_BUS.register(this);
        MinecraftForge.EVENT_BUS.register(new Hands());
    }

    @Override
    public void after() {
        Minecraft mc = Minecraft.getMinecraft();
        mc.entityRenderer = new Eyes(mc);
    }

    /** Goes into the country, making it first if this is the first time. */
    public static void begin(String folder) {
        Minecraft mc = Minecraft.getMinecraft();
        WorldSettings s = new WorldSettings(11, WorldSettings.GameType.ADVENTURE, false, false, HoardWorld.TYPE);
        s.enableCommands();
        mc.launchIntegratedServer(folder, "Hoard", s);
    }

    @SubscribeEvent
    public void overlay(RenderGameOverlayEvent.Pre e) {
        if (HoardWorld.is(Minecraft.getMinecraft().theWorld) && e.type == RenderGameOverlayEvent.ElementType.CROSSHAIRS) return;
    }
}
