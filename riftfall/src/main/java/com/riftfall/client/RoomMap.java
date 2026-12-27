package com.riftfall.client;

import com.riftfall.client.ClientState.MapView;
import com.riftfall.client.ClientState.RoomView;
import com.riftfall.core.FloorLayout;
import com.riftfall.core.RewardType;
import com.riftfall.core.Room;
import com.riftfall.core.RoomType;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.Entity;

import org.lwjgl.opengl.GL11;

/**
 * The floor plan: a brass plate with rooms punched into it. Unfinished rooms are holes, finished ones are rubbed
 * bright. Used small on the HUD and large on the build screen.
 */
final class RoomMap {
    private RoomMap() {}

    /**
     * Fills a square and returns the room under the mouse, or null. If the floor does not fit at minCell pixels a
     * room, only the part around the current room is shown.
     */
    static RoomView draw(MapView m, int current, float x, float y, float size, float minCell, float mx, float my) {
        int cols = m.maxX - m.minX + 1, rows = m.maxZ - m.minZ + 1;
        // Never zoom in so far that the first two rooms fill the plate.
        float cell = Math.max(minCell, Math.min(size / 4, size / Math.max(cols, rows)));
        int fits = Math.max(1, (int) (size / cell + .01f));
        RoomView here = current >= 0 && current < m.rooms.size() ? m.rooms.get(current) : null;
        int x0 = start(m.minX, m.maxX, fits, here == null ? m.minX : here.x), z0 = start(m.minZ, m.maxZ, fits, here == null ? m.minZ : here.z);
        int x1 = Math.min(m.maxX, x0 + fits - 1), z1 = Math.min(m.maxZ, z0 + fits - 1);
        float left = x + (size - cell * (x1 - x0 + 1)) / 2 - x0 * cell, top = y + (size - cell * (z1 - z0 + 1)) / 2 - z0 * cell;
        float body = cell * .78f, pad = (cell - body) / 2, lane = Math.max(1.5f, cell * .22f);
        RoomView hover = null;

        // Setting-out marks, so that the plate is not bare before there is anything on it.
        float mark0 = left + x0 * cell, top0 = top + z0 * cell;
        for (float gx = mark0 - (float) Math.floor((mark0 - x) / cell) * cell; gx <= x + size; gx += cell)
            for (float gy = top0 - (float) Math.floor((top0 - y) / cell) * cell; gy <= y + size; gy += cell) Draw.rect(gx - .5, gy - .5, 1, 1, 0xFF000000 | Draw.BRONZE_DARK);

        for (int i = 0; i < m.rooms.size(); i++) {
            RoomView r = m.rooms.get(i);
            if (r.seen < 2 || outside(r, x0, z0, x1, z1)) continue;
            float cx = left + (r.x + .5f) * cell, cy = top + (r.z + .5f) * cell;
            for (int d = 0; d < 4; d++) {
                if ((r.doors & 1 << d) == 0) continue;
                // Reaches from the room's edge to its neighbour's.
                float len = pad * 2 + 1, near = body / 2 - .5f;
                float w = Room.DX[d] == 0 ? lane : len, h = Room.DZ[d] == 0 ? lane : len;
                float rx = Room.DX[d] == 0 ? cx - lane / 2 : Room.DX[d] > 0 ? cx + near : cx - near - w;
                float ry = Room.DZ[d] == 0 ? cy - lane / 2 : Room.DZ[d] > 0 ? cy + near : cy - near - h;
                Draw.rect(rx, ry, w, h, 0xFF000000 | Draw.SOOT);
            }
        }
        for (int i = 0; i < m.rooms.size(); i++) {
            RoomView r = m.rooms.get(i);
            if (r.seen == 0 || outside(r, x0, z0, x1, z1)) continue;
            float rx = left + r.x * cell + pad, ry = top + r.z * cell + pad;
            boolean visited = r.seen >= 2;
            // Light comes from the top left: a hole is dark on that side, a rubbed boss is bright there.
            Draw.rect(rx, ry, body, body, 0xFF000000 | (r.cleared ? Draw.BRASS : Draw.SOOT));
            Draw.rect(rx + 1, ry + 1, body - 1, body - 1, 0xFF000000 | (r.cleared ? Draw.BRONZE : Draw.BRONZE_LIGHT));
            Draw.rect(rx + 1, ry + 1, body - 2, body - 2, 0xFF000000 | (r.cleared ? Draw.BRONZE_LIGHT : visited ? Draw.SLATE : Draw.BRONZE_DARK));
            if (i == current) Draw.outline(rx - 1, ry - 1, body + 2, body + 2, 1, Draw.argb(Draw.TALLOW, .6f + .4f * Draw.pulse(30)));

            boolean danger = r.type == RoomType.BOSS || r.type == RoomType.ELITE;
            int mark = r.cleared ? Draw.BRONZE_DARK : danger ? Draw.DANGER : visited ? Draw.TALLOW : Draw.ASH;
            float ms = Math.min(body - 1, body >= 26 ? 24 : 12);
            Draw.roomMark(r.type, rx + (body - ms) / 2, ry + (body - ms) / 2, ms, mark);

            if (r.reward != RewardType.NONE && !r.cleared) {
                float p = Math.max(4, body * .3f);
                Draw.rect(rx + body - p + 1, ry - 1, p, p, 0xFF000000 | Draw.SOOT);
                Draw.rect(rx + body - p + 2, ry, p - 2, p - 2, 0xFF000000 | r.color);
            }
            if (mx >= rx && my >= ry && mx < rx + body && my < ry + body) hover = r;
        }

        Entity p = Minecraft.getMinecraft().thePlayer;
        if (p != null) {
            float gx = (float) (p.posX - m.ox) / FloorLayout.CELL, gz = (float) (p.posZ - m.oz) / FloorLayout.CELL;
            if (gx >= x0 - .1f && gz >= z0 - .1f && gx <= x1 + 1.1f && gz <= z1 + 1.1f)
                arrow(left + gx * cell, top + gz * cell, Math.max(2.5f, cell * .15f), p.rotationYaw);
        }
        return hover;
    }

    private static int start(int min, int max, int fits, int focus) {
        return max - min < fits ? min : Math.max(min, Math.min(max - fits + 1, focus - fits / 2));
    }

    private static boolean outside(RoomView r, int x0, int z0, int x1, int z1) {
        return r.x < x0 || r.z < z0 || r.x > x1 || r.z > z1;
    }

    /** On the map south is down and yaw turns clockwise, so an arrow pointing down needs no conversion. */
    private static void arrow(float x, float y, float r, float yaw) {
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, 0);
        GlStateManager.rotate(yaw, 0f, 0f, 1f);
        GlStateManager.disableTexture2D();
        GlStateManager.disableCull();
        triangle(r + 1, Draw.SOOT);
        triangle(r, 0xFFFFFF);
        GlStateManager.enableCull();
        GlStateManager.enableTexture2D();
        GlStateManager.popMatrix();
        GlStateManager.color(1f, 1f, 1f, 1f);
    }

    private static void triangle(float r, int c) {
        Tessellator t = Tessellator.getInstance();
        WorldRenderer w = t.getWorldRenderer();
        w.begin(GL11.GL_TRIANGLES, DefaultVertexFormats.POSITION_COLOR);
        w.pos(0, r, 0).color(c >> 16 & 255, c >> 8 & 255, c & 255, 255).endVertex();
        w.pos(r * .75, -r * .8, 0).color(c >> 16 & 255, c >> 8 & 255, c & 255, 255).endVertex();
        w.pos(-r * .75, -r * .8, 0).color(c >> 16 & 255, c >> 8 & 255, c & 255, 255).endVertex();
        t.draw();
    }
}
