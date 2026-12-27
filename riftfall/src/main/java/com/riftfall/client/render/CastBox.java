package com.riftfall.client.render;

import net.minecraft.client.model.ModelBox;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.MathHelper;

import org.lwjgl.opengl.GL11;

/** A box whose every face is cut from the four corners of its 64x64 tile, so a moulded border always meets the edges. */
final class CastBox extends ModelBox {
    private static final float TILE = 64;
    private final float x, y, z, w, h, d, u, v;

    CastBox(ModelRenderer r, int tile, float x, float y, float z, float w, float h, float d) {
        super(r, 0, 0, x, y, z, 1, 1, 1, 0f);
        this.x = x;
        this.y = y;
        this.z = z;
        this.w = w;
        this.h = h;
        this.d = d;
        u = tile % 4 * TILE;
        v = tile / 4 * TILE;
    }

    @Override
    public void render(WorldRenderer r, float s) {
        r.begin(GL11.GL_QUADS, DefaultVertexFormats.OLDMODEL_POSITION_TEX_NORMAL);
        // Origin at the top left of each face as seen from outside, then the directions of its width and height.
        face(r, s, x, y, z, 1, 0, 0, w, 0, 1, 0, h, 0, 0, -1);
        face(r, s, x + w, y, z + d, -1, 0, 0, w, 0, 1, 0, h, 0, 0, 1);
        face(r, s, x, y, z + d, 0, 0, -1, d, 0, 1, 0, h, -1, 0, 0);
        face(r, s, x + w, y, z, 0, 0, 1, d, 0, 1, 0, h, 1, 0, 0);
        face(r, s, x, y, z + d, 1, 0, 0, w, 0, 0, -1, d, 0, -1, 0);
        face(r, s, x, y + h, z, 1, 0, 0, w, 0, 0, 1, d, 0, 1, 0);
        Tessellator.getInstance().draw();
    }

    private void face(WorldRenderer r, float s, float ox, float oy, float oz, float ax, float ay, float az, float a,
                      float bx, float by, float bz, float b, float nx, float ny, float nz) {
        float a1 = Math.min(a, MathHelper.ceiling_float_int(a / 2)), b1 = Math.min(b, MathHelper.ceiling_float_int(b / 2));
        for (int i = 0; i < 4; i++) {
            boolean right = (i & 1) != 0, low = i > 1;
            float p0 = right ? a1 : 0, p1 = right ? a : a1, q0 = low ? b1 : 0, q1 = low ? b : b1;
            if (p1 <= p0 || q1 <= q0) continue;
            // Faces over 64 stretch the middle of the tile rather than reading the one beside it.
            float tw = Math.min(TILE / 2, p1 - p0), th = Math.min(TILE / 2, q1 - q0);
            float u0 = u + (right ? TILE - tw : 0), v0 = v + (low ? TILE - th : 0);
            for (int k = 0; k < 4; k++) {
                boolean far = k == 1 || k == 2, down = k > 1;
                float p = far ? p1 : p0, q = down ? q1 : q0;
                r.pos((ox + ax * p + bx * q) * s, (oy + ay * p + by * q) * s, (oz + az * p + bz * q) * s)
                        .tex((u0 + (far ? tw : 0)) / 256, (v0 + (down ? th : 0)) / 256).normal(nx, ny, nz).endVertex();
            }
        }
    }
}
