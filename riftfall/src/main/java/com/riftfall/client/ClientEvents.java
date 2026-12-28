package com.riftfall.client;

import com.riftfall.client.render.Anim;
import com.riftfall.client.render.RiftSky;
import com.riftfall.entity.EntityRiftBolt;
import com.riftfall.entity.EntityRiftOrb;
import com.riftfall.world.RiftWorldProvider;

import net.minecraft.client.Minecraft;
import net.minecraftforge.client.GuiIngameForge;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

public final class ClientEvents {
    private final Minecraft mc = Minecraft.getMinecraft();
    private final RiftSky sky = new RiftSky();

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        if (mc.theWorld == null) {
            if (ClientState.state != null || ClientState.map != null) ClientState.clear();
            return;
        }
        if (!mc.isGamePaused()) {
            ClientState.tick++;
            WorldFx.tick(mc);
            Prompt.tick(mc);
        }
        if (ClientState.state != null && mc.thePlayer != null) Hud.holdWeapon(mc);
        Keys.poll(mc);
    }

    @SubscribeEvent
    public void onFrame(TickEvent.RenderTickEvent e) {
        if (e.phase == TickEvent.Phase.START && !mc.isGamePaused()) ClientState.partial = e.renderTickTime;
    }

    @SubscribeEvent
    public void onOverlayPre(RenderGameOverlayEvent.Pre e) {
        if (mc.theWorld == null || !(mc.theWorld.provider instanceof RiftWorldProvider)) return;
        switch (e.type) {
            case HOTBAR:
            case HEALTH:
            case FOOD:
            case ARMOR:
            case EXPERIENCE:
            case BOSSHEALTH:
                e.setCanceled(true);
                break;
            case CROSSHAIRS:
                // Nothing left to aim at, and it is words that are in the middle.
                if (ClientState.state != null && ClientState.state.fell) e.setCanceled(true);
                break;
            case CHAT:
                // Clear of the skills, which reach further left than the hotbar did.
                ((RenderGameOverlayEvent.Chat) e).posY -= 24;
                break;
            case AIR:
                // Bubbles go above the health trough.
                GuiIngameForge.right_height = 56;
                break;
            default:
        }
    }

    @SubscribeEvent
    public void onOverlayPost(RenderGameOverlayEvent.Post e) {
        if (e.type == RenderGameOverlayEvent.ElementType.ALL && !MenuEvents.covered()) Hud.draw(mc, e.resolution);
    }

    @SubscribeEvent
    public void onWorldLast(RenderWorldLastEvent e) {
        WorldFx.render(mc, e.partialTicks);
    }

    @SubscribeEvent
    public void onWorldLoad(WorldEvent.Load e) {
        if (!e.world.isRemote) return;
        WorldFx.clear();
        Anim.clear();
        if (e.world.provider instanceof RiftWorldProvider) e.world.provider.setSkyRenderer(sky);
    }

    /** Entities this small stop rendering at about 20 blocks otherwise. */
    @SubscribeEvent
    public void onJoin(EntityJoinWorldEvent e) {
        if (e.world.isRemote && (e.entity instanceof EntityRiftBolt || e.entity instanceof EntityRiftOrb)) e.entity.renderDistanceWeight = 5;
    }
}
