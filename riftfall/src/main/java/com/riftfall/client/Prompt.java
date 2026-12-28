package com.riftfall.client;

import com.riftfall.Riftfall;
import com.riftfall.block.BlockRift;
import com.riftfall.core.Scaling;

import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.util.MovingObjectPosition;

import java.util.ArrayList;
import java.util.List;

/**
 * Says, under the crosshair, what can be done with the thing it is on. Either button does it: there is nothing on a locker to hit, and hitting is
 * the first thing anybody down here is taught.
 */
final class Prompt {
    private static List<String[]> words = new ArrayList<String[]>();
    private static BlockRift.Type said;
    private static boolean used, holding;
    private static int pending;
    private static float shown;
    private static boolean on;
    /** Ticks since the last fight. Whoever is still swinging does not mean to go shopping. */
    private static int calm;

    private Prompt() {}

    /** Once a client tick. */
    static void tick(Minecraft mc) {
        ClientState.State s = ClientState.state;
        MovingObjectPosition h = mc.objectMouseOver;
        boolean down = mc.gameSettings.keyBindAttack.isKeyDown(), pressed = down && !holding;
        holding = down;
        on = false;
        calm = s == null || s.fight ? 0 : calm + 1;
        if (s == null || ClientState.inHub() || s.fight || s.downed || s.fell || mc.thePlayer == null || mc.currentScreen != null || h == null || h.typeOfHit != MovingObjectPosition.MovingObjectType.BLOCK) return;
        IBlockState b = mc.theWorld.getBlockState(h.getBlockPos());
        if (b.getBlock() != Riftfall.block) return;
        BlockRift.Type t = b.getValue(BlockRift.TYPE);
        if (t != said || s.used != used || s.pending != pending || words.isEmpty()) {
            said = t;
            used = s.used;
            pending = s.pending;
            words = say(mc.gameSettings, s, t);
        }
        on = !words.isEmpty();
        if (on && pressed && calm > 30 && !words.get(0)[0].isEmpty())
            mc.playerController.onPlayerRightClick(mc.thePlayer, mc.theWorld, mc.thePlayer.getHeldItem(), h.getBlockPos(), h.sideHit, h.hitVec);
    }

    /** One thing at a time: whatever else there is to say about buttons waits for this. */
    static boolean showing() {
        return on;
    }

    private static List<String[]> say(GameSettings g, ClientState.State s, BlockRift.Type t) {
        List<String[]> l = new ArrayList<String[]>();
        String key = Hints.name(g.keyBindUseItem);
        switch (t) {
            case SHRINE:
                if (s.pending > 0) l.add(new String[]{key, "to choose " + (s.found ? "lost property" : "a graft")});
                break;
            case SHOP: l.add(new String[]{key, "to see what it sells"}); break;
            case FORGE: l.add(new String[]{key, "to work on your weapon"}); break;
            case FONT: l.add(s.used ? new String[]{"", "You have had yours."} : new String[]{key, "to use the fountain"}); break;
            case MYSTERY: l.add(s.used ? new String[]{"", "It has helped you already."} : new String[]{key, "to ask for help"}); break;
            case CACHE: l.add(s.used ? new String[]{"", "Empty now."} : new String[]{key, "to open the lockers"}); break;
            case PORTAL: l.add(new String[]{key, Scaling.great(s.floor) ? "to go down, or home" : "to go down"}); break;
            default:
        }
        return l;
    }

    static void draw(Minecraft mc, ScaledResolution r) {
        shown = Draw.clamp(shown + (on ? .16f : -.2f), 0, 1);
        if (shown <= .02f || words.isEmpty() || mc.currentScreen != null) return;
        float k = Hints.size(mc, r);
        Hints.sign(words, r.getScaledWidth() / 2f, r.getScaledHeight() / 2f + 16 + 24 * k, k, shown);
    }
}
