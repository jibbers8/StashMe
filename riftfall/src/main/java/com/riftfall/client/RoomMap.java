package com.riftfall.client;

import com.riftfall.client.ClientState.MapView;
import com.riftfall.client.ClientState.Member;
import com.riftfall.client.ClientState.RoomView;
import com.riftfall.client.ClientState.State;
import com.riftfall.core.FloorLayout;
import com.riftfall.core.Patron;
import com.riftfall.core.RewardType;
import com.riftfall.core.Room;
import com.riftfall.core.RoomType;
import com.riftfall.core.Scaling;
import com.riftfall.entity.EntityRiftBoss;
import com.riftfall.entity.EntityRiftMob;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;

import org.lwjgl.opengl.GL11;

/**
 * The floor as the party knows it: a rubbing of every room they have stood in, joined up on one sheet of black paper. A room
 * that has only been glimpsed through a door is a pencilled box with what is said to be in it. Small on the HUD, large on
 * its own page.
 */
final class RoomMap {
    private static final int MOB = 0xE8604A;

    final MapView map;
    private final State s;
    /** Where the middle of the first cell of the floor falls, and how large a cell is. */
    private final float left, top, cell;
    private final float x0, y0, x1, y1;
    private final int k;

    /** Puts a point of the floor, in cells, in the middle of a box. px is screen pixels to one unit. */
    RoomMap(MapView map, State s, float x, float y, float w, float h, float cell, float atX, float atZ, float px) {
        this.map = map;
        this.s = s;
        this.cell = cell;
        x0 = x;
        y0 = y;
        x1 = x + w;
        y1 = y + h;
        left = x + w / 2 - atX * cell;
        top = y + h / 2 - atZ * cell;
        k = (int) Draw.clamp((float) Math.ceil(cell * px / FloorLayout.CELL - .15f), 1, 4);
    }

    /** The whole floor, as large as it will go. */
    static RoomMap whole(MapView m, State s, float x, float y, float w, float h, float most, float px) {
        int cols = m.maxX - m.minX + 1, rows = m.maxZ - m.minZ + 1;
        float cell = Math.min(most, Math.min(w / (cols - .2f), h / (rows - .2f)));
        return new RoomMap(m, s, x, y, w, h, cell, (m.minX + m.maxX + 1) / 2f, (m.minZ + m.maxZ + 1) / 2f, px);
    }

    private float cx(RoomView r) {
        return left + (r.x + .5f) * cell;
    }

    private float cy(RoomView r) {
        return top + (r.z + .5f) * cell;
    }

    private boolean outside(RoomView r) {
        float h = cell / 2;
        return r.seen == 0 || cx(r) + h < x0 || cy(r) + h < y0 || cx(r) - h > x1 || cy(r) - h > y1;
    }

    /** Half the width of the box around a room nobody has been in. */
    private float box() {
        return cell * .3f;
    }

    RoomView at(float mx, float my) {
        for (int i = 0; i < map.rooms.size(); i++) {
            RoomView r = map.rooms.get(i);
            float h = r.seen >= 2 ? cell * .42f : box();
            if (r.seen > 0 && Math.abs(mx - cx(r)) <= h && Math.abs(my - cy(r)) <= h) return r;
        }
        return null;
    }

    private RoomView next(RoomView r, int d) {
        for (int i = 0; i < map.rooms.size(); i++) {
            RoomView n = map.rooms.get(i);
            if (n.x == r.x + Room.DX[d] && n.z == r.z + Room.DZ[d]) return n;
        }
        return null;
    }

    /** lit is a room to bring up, under the mouse or pointed out from a list. */
    void draw(RoomView lit, boolean names) {
        RoomView here = s != null && s.room >= 0 && s.room < map.rooms.size() ? map.rooms.get(s.room) : null;
        int act = s == null ? 0 : Scaling.act(s.floor);
        for (int i = 0; i < map.rooms.size(); i++) {
            RoomView r = map.rooms.get(i);
            if (outside(r) || r.plan == null) continue;
            float x = cx(r) - cell / 2, y = cy(r) - cell / 2;
            boolean now = r == here;
            if (now || r == lit) Draw.picture(Draw.GLOW, cx(r) - cell * .8, cy(r) - cell * .8, cell * 1.6, cell * 1.6, Draw.BRONZE_LIGHT, now ? .24f + .06f * Draw.pulse(40) : .18f);
            int wax = now ? 0xFFF6E2 : r.cleared ? Draw.BRASS : Draw.TALLOW;
            RoomArt.draw(r.plan, act, k, x, y, cell, r == lit && !now ? Draw.mix(wax, 0xFFFFFF, .5f) : wax, now || r == lit || r.cleared ? 1 : .6f);
            for (int d = 0; d < 4; d++) {
                RoomView n = (r.doors & 1 << d) == 0 ? null : next(r, d);
                if (n != null && n.seen == 1) way(r, d);
            }
        }
        for (int i = 0; i < map.rooms.size(); i++) {
            RoomView r = map.rooms.get(i);
            if (outside(r)) continue;
            if (r.seen < 2) glimpsed(r, r == lit);
            else if (r != here && !r.type.fight && r.type != RoomType.START || r.type == RoomType.BOSS && !r.cleared && r != here) landmark(r);
        }
        if (s != null && s.fight) foes();
        people(names);
    }

    /** Pencilled from the far side of a doorway to the box it leads to. */
    private void way(RoomView r, int d) {
        float from = cell / 2 + 1, to = cell - box() - 1;
        for (float t = from; t < to; t += 3) {
            float x = cx(r) + Room.DX[d] * t, y = cy(r) + Room.DZ[d] * t;
            Draw.rect(x - .5, y - .5, 1, 1, Draw.argb(Draw.ASH, .8f));
        }
    }

    private void glimpsed(RoomView r, boolean lit) {
        float x = cx(r), y = cy(r), b = box();
        boolean danger = r.type == RoomType.BOSS || r.type == RoomType.ELITE;
        int c = Draw.argb(lit ? Draw.BRASS : danger ? Draw.mix(Draw.DANGER, Draw.ASH, .3f) : Draw.ASH, lit ? 1 : .6f);
        if (lit) Draw.rect(x - b, y - b, b * 2, b * 2, Draw.argb(Draw.BRONZE_LIGHT, .18f));
        // Corners only: it is a guess at a room, not a room.
        float arm = b * .5f;
        for (int i = -1; i <= 1; i += 2)
            for (int j = -1; j <= 1; j += 2) {
                Draw.rect(i < 0 ? x - b : x + b - arm, j < 0 ? y - b : y + b - 1, arm, 1, c);
                Draw.rect(i < 0 ? x - b : x + b - 1, j < 0 ? y - b : y + b - arm, 1, arm, c);
            }
        int mark = lit ? 0xFFF4D8 : danger ? Draw.DANGER : Draw.TALLOW;
        if (r.reward == RewardType.NONE) {
            float m = Draw.clamp(b * 1.2f, 7, 18);
            Draw.roomMark(r.type, x - m / 2, y - m / 2, m, mark);
            return;
        }
        // What it is, and over its shoulder what it pays.
        float m = Draw.clamp(b * .85f, 6, 14), pay = Draw.clamp(b * 1.05f, 7, 16);
        Draw.roomMark(r.type, x - b * .85f, y - b * .85f, m, danger ? Draw.DANGER : Draw.ASH);
        reward(r, x + b * .85f - pay, y + b * .85f - pay, pay);
    }

    /** A room worth coming back to keeps its mark, on a scrap of clean paper so that it can be read. */
    private void landmark(RoomView r) {
        float m = Draw.clamp(cell * .26f, 7, 13);
        Draw.seal(cx(r), cy(r), m * .82, Draw.SLATE, .92f);
        Draw.roomMark(r.type, cx(r) - m / 2, cy(r) - m / 2, m, Draw.mix(r.type.color, Draw.TALLOW, .4f));
    }

    static void reward(RoomView r, float x, float y, float size) {
        switch (r.reward) {
            case BOON:
                for (Patron p : Patron.values()) {
                    if (p.color != r.color) continue;
                    Draw.seal(x + size / 2, y + size / 2, size / 2, Draw.mix(p.color, Draw.SOOT, .45f), 1);
                    Draw.crest(p, x + size * .12, y + size * .12, size * .76, Draw.mix(p.color, 0xFFFFFF, .45f), 1);
                    return;
                }
                Icons.named("choice/patron", x, y, size);
                break;
            case GOLD: Icons.named("hud/gold", x, y, size); break;
            case VITALITY: Icons.named("hud/heart", x, y, size); break;
            case TEMPER: Icons.named("upgrade/sharpened", x, y, size); break;
            case RELIC: Icons.named("relic/golden_idol", x, y, size); break;
            default:
        }
    }

    // ---- who is where

    private float px(Entity e) {
        return left + (float) (e.posX - map.ox) / FloorLayout.CELL * cell;
    }

    private float py(Entity e) {
        return top + (float) (e.posZ - map.oz) / FloorLayout.CELL * cell;
    }

    private void foes() {
        for (Object o : Minecraft.getMinecraft().theWorld.loadedEntityList) {
            if (!(o instanceof EntityRiftMob) || !((EntityRiftMob) o).isEntityAlive()) continue;
            dot(px((Entity) o), py((Entity) o), o instanceof EntityRiftBoss ? 3 : 1.4f, MOB);
        }
    }

    private void people(boolean names) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer == null) return;
        for (Object o : mc.theWorld.playerEntities) {
            EntityPlayer p = (EntityPlayer) o;
            if (p == mc.thePlayer || s == null) continue;
            for (Member m : s.party) {
                if (!m.name.equals(p.getName())) continue;
                int c = m.downed ? Draw.mix(Draw.DANGER, Draw.TALLOW, Draw.pulse(16)) : m.cls == null ? Draw.TALLOW : Draw.mix(m.cls.color, 0xFFFFFF, .25f);
                dot(px(p), py(p), 2.2f, c);
                if (names) Draw.centered(m.name, px(p), py(p) + 4, .7f, c, 1);
            }
        }
        // On the map south is down and yaw turns clockwise, so an arrow pointing down needs no conversion.
        GlStateManager.pushMatrix();
        GlStateManager.translate(px(mc.thePlayer), py(mc.thePlayer), 0);
        GlStateManager.rotate(mc.thePlayer.rotationYaw, 0f, 0f, 1f);
        GlStateManager.disableTexture2D();
        GlStateManager.disableCull();
        float r = Draw.clamp(cell * .1f, 3.2f, 5);
        arrow(r + 1.3f, Draw.SOOT);
        arrow(r, Draw.DANGER);
        GlStateManager.enableCull();
        GlStateManager.enableTexture2D();
        GlStateManager.popMatrix();
        GlStateManager.color(1f, 1f, 1f, 1f);
    }

    private static void dot(float x, float y, float r, int c) {
        Draw.rect(x - r - .7, y - r - .7, 2 * r + 1.4, 2 * r + 1.4, Draw.argb(Draw.SOOT, .85f));
        Draw.rect(x - r, y - r, 2 * r, 2 * r, 0xFF000000 | c);
    }

    /** Notched at the back, so that which end is the front is never in doubt. */
    private static void arrow(float r, int c) {
        Tessellator t = Tessellator.getInstance();
        WorldRenderer w = t.getWorldRenderer();
        w.begin(GL11.GL_TRIANGLES, DefaultVertexFormats.POSITION_COLOR);
        for (int i = -1; i <= 1; i += 2) {
            w.pos(0, r * 1.15, 0).color(c >> 16 & 255, c >> 8 & 255, c & 255, 255).endVertex();
            w.pos(i * r * .8, -r * .85, 0).color(c >> 16 & 255, c >> 8 & 255, c & 255, 255).endVertex();
            w.pos(0, -r * .35, 0).color(c >> 16 & 255, c >> 8 & 255, c & 255, 255).endVertex();
        }
        t.draw();
    }
}
