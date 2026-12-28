package com.riftfall.client;

import com.riftfall.client.ClientState.MapView;
import com.riftfall.client.ClientState.RoomView;
import com.riftfall.core.FloorLayout;
import com.riftfall.core.Patron;
import com.riftfall.core.RewardType;
import com.riftfall.core.Room;
import com.riftfall.core.RoomType;
import com.riftfall.core.Words;
import com.riftfall.world.RoomBuilder;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.Entity;

import java.util.HashMap;
import java.util.Map;

import org.lwjgl.opengl.GL11;

/** What is behind each door, hung in the doorway once there is a choice to be made: what sort of room, and what it pays. */
final class DoorSigns {
    /** In sixteenths of a block. It hangs from the lintel, and anybody can walk under it. */
    private static final float W = 78, H = 25, TOP = 3.9f;
    /** When each door was first seen open. */
    private static final Map<Integer, Float> SINCE = new HashMap<Integer, Float>();
    private static MapView from;
    /** Whether one of them was being read in the last frame. */
    private static boolean read;
    private static int readAt;

    private DoorSigns() {}

    static void clear() {
        SINCE.clear();
        from = null;
    }

    /** The doors that can be gone through, or nothing at all while they are shut. */
    static RoomView through(MapView m, RoomView here, int d) {
        if (here == null || !here.cleared || (here.doors & 1 << d) == 0) return null;
        RoomView n = m.next(here, d);
        return n == null || n.seen != 1 ? null : n;
    }

    /** Whether the player is close to a sign and facing it, so that nothing should be put over it. */
    static boolean looking() {
        return read && ClientState.tick - readAt < 3;
    }

    static void render(Minecraft mc, float partial) {
        MapView m = ClientState.map;
        Entity v = mc.getRenderViewEntity();
        if (m == null || ClientState.state == null || v == null || ClientState.state.fight || ClientState.state.fell) return;
        RoomView here = m.room(ClientState.state.room);
        if (here == null || here.plan == null) return;
        if (from != m) {
            from = m;
            for (java.util.Iterator<Integer> i = SINCE.keySet().iterator(); i.hasNext(); ) if (m.room(i.next()) == null) i.remove();
        }
        read = false;
        readAt = ClientState.tick;
        net.minecraft.util.Vec3 look = v.getLook(partial);
        double x = m.ox + here.x * FloorLayout.CELL + FloorLayout.CELL / 2 + .5 - (v.lastTickPosX + (v.posX - v.lastTickPosX) * partial);
        double y = RoomBuilder.Y + TOP - (v.lastTickPosY + (v.posY - v.lastTickPosY) * partial);
        double z = m.oz + here.z * FloorLayout.CELL + FloorLayout.CELL / 2 + .5 - (v.lastTickPosZ + (v.posZ - v.lastTickPosZ) * partial);
        for (int d = 0; d < 4; d++) {
            RoomView n = through(m, here, d);
            // It has to have been built, or there is nothing behind the sign.
            if (n == null) continue;
            Float at = SINCE.get(n.index);
            // The name of the floor first, and then the ways out of it.
            if (at == null || m.been.size() <= 1 && Hud.titled()) SINCE.put(n.index, at = ClientState.now());
            float open = Draw.clamp((ClientState.now() - at - 4) / 9, 0, 1);
            if (open <= 0) continue;
            double out = (Room.DX[d] != 0 ? here.plan.halfX : here.plan.halfZ) + .3;
            double sx = x + Room.DX[d] * out, sy = y - .8 - v.getEyeHeight(), sz = z + Room.DZ[d] * out, far = Math.sqrt(sx * sx + sy * sy + sz * sz);
            read |= far < 11 && sx * look.xCoord + sy * look.yCoord + sz * look.zCoord > .9 * far;
            GlStateManager.pushMatrix();
            GlStateManager.translate(x + Room.DX[d] * out, y, z + Room.DZ[d] * out);
            GlStateManager.rotate(180 - d * 90, 0, 1, 0);
            GlStateManager.scale(-1 / 16f, -1 / 16f, 1 / 16f);
            draw(n, open);
            GlStateManager.popMatrix();
        }
    }

    private static int tint(RoomView r) {
        return r.type == RoomType.BOSS || r.type == RoomType.ELITE ? Draw.DANGER : r.reward != RewardType.NONE ? r.color : r.type.color;
    }

    private static void draw(RoomView r, float open) {
        boolean danger = r.type == RoomType.BOSS || r.type == RoomType.ELITE;
        int c = tint(r);
        Minecraft.getMinecraft().entityRenderer.disableLightmap();
        GlStateManager.disableLighting();
        GlStateManager.disableFog();
        GlStateManager.disableCull();
        GlStateManager.enableBlend();
        GlStateManager.enableAlpha();
        GlStateManager.depthMask(false);
        // Light in the doorway, so that the way out can be found from the far side of a dark room.
        GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ONE, GL11.GL_ZERO);
        float beat = .8f + .2f * Draw.pulse(40);
        Draw.picture(Draw.GLOW, -64, -34, 128, 112, c, .34f * open * beat);
        GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO);
        // Unrolled from the middle.
        GlStateManager.scale(open * (2 - open), 1, 1);
        Draw.rect(-W / 2 - 1, -1, W + 2, H + 2, 0xFF000000 | Draw.SOOT);
        Draw.rect(-W / 2, 0, W, H, 0xFF000000 | (danger ? 0x24100F : Draw.SLATE));
        Draw.rect(-W / 2, 0, W, 1, 0xFF000000 | Draw.mix(c, Draw.SOOT, .25f));
        Draw.rect(-W / 2, H - 1, W, 1, 0xFF000000 | Draw.mix(c, Draw.SOOT, .55f));
        // What it hangs by.
        for (int s = -1; s <= 1; s += 2) Draw.rect(s * (W / 2 - 9) - 1, -5, 2, 5, 0xFF000000 | Draw.BRONZE_DARK);
        lift();
        float left = -W / 2 + 13;
        Draw.roundel(left, H / 2, 10.5, 0xFF000000 | c, 0xFF000000 | Draw.SOOT);
        lift();
        int mark = danger ? 0xFFB09A : Draw.mix(c, 0xFFFFFF, .55f);
        String pays = pays(r);
        float x = left + 13, room = W / 2 - x - 3;
        if (pays == null) {
            Draw.roomMark(r.type, left - 7, H / 2 - 7, 14, mark);
            Draw.fitted(r.type == RoomType.BOSS ? "The way down" : r.type.label, x, 8.5f, room, 1, 0xFFF4D8);
        } else {
            // Nearly every door has a fight behind it. What tells them apart is what it is for.
            RoomMap.reward(r, left - 7, H / 2 - 7, 14);
            Draw.fitted(pays, x, 4, room, 1, 0xFFF4D8);
            Draw.roomMark(r.type, x, 13.5, 8, danger ? 0xFF8A72 : Draw.ASH);
            Draw.fitted(danger ? r.type.label : gives(r), x + 11, 14.5f, room - 11, .8f, danger ? 0xFF8A72 : 0xD5CFB8);
        }
        GlStateManager.depthMask(true);
        GlStateManager.disableBlend();
        GlStateManager.enableCull();
        GlStateManager.color(1, 1, 1, 1);
    }

    /** A little nearer than what was drawn before it. */
    private static void lift() {
        GlStateManager.translate(0, 0, -.12f);
    }

    /** What finishing it is worth, or null if it does not say. */
    static String pays(RoomView r) {
        if (r.type == RoomType.BOSS || r.reward == RewardType.NONE) return null;
        Patron p = patron(r);
        return p != null ? p.godName : r.reward == RewardType.RELIC ? "Lost property" : r.reward == RewardType.TEMPER ? "Weapon" : r.reward == RewardType.GOLD ? "+" + Words.credit(ClientState.state.floor) : r.reward.label;
    }

    /** What that means, in as few words as will fit beside a door. */
    static String gives(RoomView r) {
        Patron p = patron(r);
        if (p != null) return Words.graft(p);
        switch (r.reward) {
            case GOLD: return "credit";
            case VITALITY: return "+" + Words.VITAMINS + " health";
            case TEMPER: return r.type == RoomType.ELITE ? "+2 levels" : "+1 level";
            case RELIC: return "take one";
            case BOON: return "any system";
            default: return "";
        }
    }

    /** The same with room to say it in: "Fight for a Coolant graft". */
    static String whole(RoomView r) {
        if (r.type == RoomType.BOSS || r.reward == RewardType.NONE) return r.type.label;
        Patron p = patron(r);
        String what;
        switch (r.reward) {
            case GOLD: what = Words.credit(ClientState.state.floor) + " credit"; break;
            case VITALITY: what = "+" + Words.VITAMINS + " max health"; break;
            case TEMPER: what = r.type == RoomType.ELITE ? "weapon +2" : "weapon +1"; break;
            case RELIC: what = "lost property"; break;
            default: what = p == null ? "a graft" : "a " + p.godName + " graft";
        }
        return r.type.fight ? r.type.label + " for " + what : r.type.label + ": " + what;
    }

    private static Patron patron(RoomView r) {
        if (r.reward == RewardType.BOON) for (Patron p : Patron.values()) if (p.color == r.color) return p;
        return null;
    }
}
