package com.riftfall.client;

import com.riftfall.core.Unlock;
import com.riftfall.core.Unlock.Kind;
import com.riftfall.core.Unlocks;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.ResourceLocation;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;

import org.lwjgl.opengl.GL11;

/**
 * The plant on the Seedling's page, trained up a lamp post and out along wires the way fruit is grown against a wall. The wires are there from the
 * start, with everything that could ever hang on them; the wood reaches as far along each as something has been grown. Drawn pixel by pixel, one to
 * a unit, and only again when it has changed.
 */
final class Seedling {
    static final int W = Page.W, H = Page.H, MID = W / 2, GROUND = 209;
    /** How near the trunk and how near the edge things may hang. */
    private static final float NEAR = 20, FAR = 204;
    private static final int TOP = 24, HEAD = 10;
    /** What is always on the same side of the trunk, from the top. Anything else goes where there is room for it. */
    private static final Kind[] LEFT = {Kind.TOOL, Kind.SKILLS, Kind.HELP}, RIGHT = {Kind.GRAFTS, Kind.PROPERTY};

    private static final int[] BARK = {0x17120E, 0x2A2119, 0x403225, 0x594634, 0x735C45, 0x8F765A, 0xAD9474}, COPPER = {0x3A2016, 0x5F3522, 0x8A4D2F, 0xB06C40, 0xD29058, 0xF2BD86},
            LEAF = {0x0F2017, 0x1C3A26, 0x2C5832, 0x43793A, 0x68A045, 0x9CC75A, 0xCFE88C}, TILE = {0x1D2725, 0x33413D, 0x4C5C56, 0x6B7B72, 0x8D9A8C};
    private static final int INK = 0x0B0C0B, SAP = 0xFFFFE08A;

    /** Something hanging from a wire. */
    static final class Pod {
        final Unlock u;
        final float x, y, w, h, size;
        final int side, row;

        private Pod(Unlock u, float x, float y, float w, float h, float size, int side, int row) {
            this.u = u;
            this.x = x;
            this.y = y;
            this.w = w;
            this.h = h;
            this.size = size;
            this.side = side;
            this.row = row;
        }
    }

    /** The name of a kind, over where it hangs. x is its outer end. */
    static final class Sign {
        final Kind kind;
        final float x, y;
        /** first is false if this is only the rest of them. */
        final boolean left, first;

        private Sign(Kind kind, float x, float y, boolean left, boolean first) {
            this.kind = kind;
            this.x = x;
            this.y = y;
            this.left = left;
            this.first = first;
        }
    }

    /** One wire, and how far along it the wood has got. */
    private static final class Wire {
        final int side;
        final float y;
        float reach, to;

        Wire(int side, float y) {
            this.side = side;
            this.y = y;
        }
    }

    final List<Pod> pods = new ArrayList<Pod>();
    final List<Sign> signs = new ArrayList<Sign>();
    private final List<Wire> wires = new ArrayList<Wire>();
    private float share, shareTo, time, crownX, crownY;
    private final int[] px = new int[W * H];
    private DynamicTexture tex;
    private ResourceLocation at;
    private boolean stale = true;

    Seedling(Set<String> grown) {
        hang();
        grow(grown);
        for (Wire w : wires) w.reach = w.to;
        share = shareTo;
    }

    /**
     * Shares out the wall, so that however many there are of anything they all fit, at the largest size that does. The last few kinds can go on
     * either side, and may share a wire with whatever is before them.
     */
    private void hang() {
        List<Kind> loose = new ArrayList<Kind>();
        for (Kind k : Kind.values()) if (!Arrays.asList(LEFT).contains(k) && !Arrays.asList(RIGHT).contains(k) && !Unlocks.of(k).isEmpty()) loose.add(k);
        List<List<List<Unlock>>> best = null;
        float most = 0;
        for (int way = 0; way < 1 << loose.size(); way++) {
            List<Kind> left = new ArrayList<Kind>(Arrays.asList(LEFT)), right = new ArrayList<Kind>(Arrays.asList(RIGHT));
            for (int i = 0; i < loose.size(); i++) ((way >> i & 1) == 0 ? left : right).add(loose.get(i));
            List<List<Unlock>> a = pack(left), b = pack(right);
            float fit = Math.min(size(a), size(b));
            if (fit < most + .02f) continue;
            most = fit;
            best = new ArrayList<List<List<Unlock>>>();
            best.add(a);
            best.add(b);
        }
        for (int side = 0; side < 2; side++) hang(side, best.get(side), most > .93f ? 1 : most);
    }

    private void hang(int side, List<List<Unlock>> rows, float size) {
        // Close up under the wire if that is what it takes to stay off the names below.
        float tall = tall(rows), y = TOP, down = Draw.clamp(tall - 21, 14.5f, 17) * size;
        int dir = side == 0 ? -1 : 1;
        for (List<Unlock> l : rows) {
            boolean headed = headed(l);
            float open = open(l), room = Math.min(1.09f, open), out = NEAR + (room < open ? 4 : 0), hung = y + (headed ? HEAD : 0) + down;
            for (int i = 0; i < l.size(); i++) {
                Unlock u = l.get(i);
                float w = wide(u.kind) * room;
                pods.add(new Pod(u, MID + dir * (out + w / 2), hung, w, Math.min(tall, 40), size, side, wires.size()));
                out += w;
                // Its name goes at the outer end of it, and again if it goes on beside something else.
                boolean last = i == l.size() - 1;
                if (headed && (last || l.get(i + 1).kind != u.kind)) signs.add(new Sign(u.kind, MID + dir * (last ? FAR : out - 3), y + 1.5f, side == 0, l.contains(Unlocks.of(u.kind).get(0))));
            }
            if (headed) y += HEAD;
            wires.add(new Wire(side, y));
            y += tall;
        }
    }

    /** The largest that one side can be made to come out, as rows from the top. */
    private static List<List<Unlock>> pack(List<Kind> kinds) {
        List<List<Unlock>> best = null;
        for (int most = 4; most < 10; most++) {
            List<List<Unlock>> rows = new ArrayList<List<Unlock>>();
            for (Kind k : kinds) {
                List<Unlock> l = Unlocks.of(k), last = rows.isEmpty() ? null : rows.get(rows.size() - 1);
                if (l.isEmpty()) continue;
                // On the end of the wire before, if there is room for its name there as well.
                if (last != null && last.size() + l.size() <= most && Draw.width(k.label, 1) + 18 < l.size() * wide(k)) {
                    last.addAll(l);
                    continue;
                }
                int n = (l.size() + most - 1) / most, each = (l.size() + n - 1) / n;
                for (int i = 0; i < l.size(); i += each) rows.add(new ArrayList<Unlock>(l.subList(i, Math.min(l.size(), i + each))));
            }
            if (best == null || size(rows) > size(best) + .02f) best = rows;
        }
        return best;
    }

    /** How large everything can be if it is hung like this, 1 being as large as it is drawn. */
    private static float size(List<List<Unlock>> rows) {
        float k = 1, tall = tall(rows);
        for (int i = 0; i < rows.size(); i++) {
            List<Unlock> l = rows.get(i);
            k = Math.min(k, open(l));
            // It may hang down past the next wire as far as the names on it.
            k = Math.min(k, (tall - 10 + (i == rows.size() - 1 ? 5 : headed(rows.get(i + 1)) ? 6 : 0)) / 29);
        }
        return k;
    }

    private static float tall(List<List<Unlock>> rows) {
        int heads = 0;
        for (List<Unlock> l : rows) if (headed(l)) heads++;
        return Math.min(44, (GROUND - 5 - TOP - heads * HEAD) / (float) Math.max(1, rows.size()));
    }

    /** How much more room there is on a wire than what hangs from it takes up. */
    private static float open(List<Unlock> row) {
        float w = 0;
        for (Unlock u : row) w += wide(u.kind);
        return (FAR - NEAR) / w;
    }

    private static float wide(Kind k) {
        return k == Kind.SKILLS || k == Kind.TOOL ? 43 : k == Kind.PROPERTY ? 41 : k == Kind.HELP ? 31 : 36;
    }

    /** Whether some kind starts on this wire, and has to be named over it. */
    private static boolean headed(List<Unlock> row) {
        for (Unlock u : row) if (Unlocks.of(u.kind).get(0) == u) return true;
        return false;
    }

    /** Sets what there is, and lets the wood catch up with it. */
    void grow(Set<String> grown) {
        for (Wire w : wires) w.to = 0;
        int n = 0;
        for (Pod p : pods) {
            if (!grown.contains(p.u.id)) continue;
            n++;
            Wire w = wires.get(p.row);
            w.to = Math.max(w.to, Math.abs(p.x - MID) + 4);
        }
        shareTo = n / (float) Math.max(1, pods.size());
        stale = true;
    }

    float share() {
        return shareTo;
    }

    void close() {
        if (at != null) Minecraft.getMinecraft().getTextureManager().deleteTexture(at);
        at = null;
        tex = null;
        stale = true;
    }

    // ---- drawing

    /** lit is what the hand is on, or null; the plant looks at (mx, my). */
    void draw(float dt, Pod lit, float mx, float my) {
        time += dt;
        float ease = Math.min(1, dt * .13f);
        for (Wire w : wires) {
            if (w.reach == w.to) continue;
            w.reach = Math.abs(w.to - w.reach) < .5f ? w.to : w.reach + (w.to - w.reach) * ease;
            stale = true;
        }
        if (share != shareTo) {
            share = Math.abs(shareTo - share) < .002f ? shareTo : share + (shareTo - share) * ease;
            stale = true;
        }
        if (stale) bake();
        Minecraft.getMinecraft().getTextureManager().bindTexture(at);
        GlStateManager.color(1, 1, 1, 1);
        Tessellator t = Tessellator.getInstance();
        WorldRenderer r = t.getWorldRenderer();
        r.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX);
        r.pos(0, H, 0).tex(0, 1).endVertex();
        r.pos(W, H, 0).tex(1, 1).endVertex();
        r.pos(W, 0, 0).tex(1, 0).endVertex();
        r.pos(0, 0, 0).tex(0, 0).endVertex();
        t.draw();
        // What is moving inside it.
        for (int i = 0; i < wires.size(); i++) {
            Wire w = wires.get(i);
            if (w.reach < 10) continue;
            float d = (time * .55f + i * 61) % (w.reach + 70);
            if (d < w.reach) spot(MID + dir(w) * d, along(w, d), 2, SAP);
        }
        float up = Draw.beat() * (GROUND - crownY);
        spot(trunk(GROUND - up), GROUND - up, 2, SAP);
        if (lit != null) trail(lit, 1, false);
        if (share < .2f) return;
        // Once it is big enough to have opinions it has somewhere to keep them.
        Draw.eye(crownX, crownY + 2, 16, Draw.blinks(7) ? 0 : lit != null || share > .5f ? 1 : .6f, mx - crownX, my - crownY, false, 1);
    }

    /** The way from the ground to something, as far as k of it, 0 to 1. */
    void trail(Pod p, float k, boolean strong) {
        Wire w = wires.get(p.row);
        float join = w.y + 12, a = GROUND - join, b = Math.abs(p.x - MID), len = a + b, to = len * k;
        for (float d = 0; d < to; d += 2) {
            boolean hot = strong && to - d < 26;
            float x = d < a ? trunk(GROUND - d) : MID + dir(w) * (d - a), y = d < a ? GROUND - d : along(w, d - a);
            float s = hot ? 1 + 3 * (1 - (to - d) / 26) : strong ? 2 : 1;
            spot(x, y, s, hot ? 0xFFFFF6D2 : strong ? 0xFFFBB03A : (int) (d - time * 1.4f) % 12 > -4 ? SAP : 0x90FFCB6B);
        }
    }

    private static void spot(float x, float y, float size, int argb) {
        Draw.rect(Math.round(x - size / 2), Math.round(y - size / 2), Math.ceil(size), Math.ceil(size), argb);
    }

    private static int dir(Wire w) {
        return w.side == 0 ? -1 : 1;
    }

    /** Height of the wood at a distance from the trunk: it comes up out of the trunk to the wire and then follows it, more or less. */
    private static float along(Wire w, float d) {
        float k = Math.min(1, d / 22), up = (1 - k) * (1 - k) * 12;
        return w.y + up + (float) Math.sin(d * .11f + w.y) * 1.1f * k;
    }

    private static float trunk(float y) {
        float h = GROUND - y;
        return MID + (float) Math.sin(h * .042f) * 3 * Math.min(1, h / 40);
    }

    // ---- growing it

    private void bake() {
        stale = false;
        if (tex == null) {
            tex = new DynamicTexture(W, H);
            at = Minecraft.getMinecraft().getTextureManager().getDynamicTextureLocation("riftfall_espalier", tex);
        }
        Arrays.fill(px, 0);
        float tall = 26 + 128 * (float) Math.pow(share, .55f), base = 2 + 7 * share;
        for (Wire w : wires) if (w.reach > 1) tall = Math.max(tall, (GROUND - w.y - 4) * Math.min(1, w.reach / 20));
        tall = Math.min(tall, GROUND - TOP - 8);
        crownY = GROUND - tall;
        crownX = trunk(crownY);
        post();
        for (Wire w : wires) wire(w);
        ground();
        crown(true);
        for (Wire w : wires) branch(w);
        for (float y = GROUND + 2; y >= crownY; y -= .5f) {
            float k = (GROUND - y) / tall, w = base * (1 - .66f * Math.max(0, k)) + (y > GROUND - 7 ? (y - GROUND + 7) * .45f * (.4f + share) : 0);
            slice(trunk(y), y, w, k);
        }
        crown(false);
        for (Wire w : wires) leaves(w);
        outline();
        System.arraycopy(px, 0, tex.getTextureData(), 0, px.length);
        tex.updateDynamicTexture();
    }

    /** It was a lamp post first. */
    private void post() {
        for (int y = TOP + 3; y <= GROUND; y++)
            for (int x = -1; x <= 1; x++) set(MID + x, y, y % 34 < 2 ? COPPER[x + 3] : COPPER[1 - x]);
        for (int x = -3; x <= 3; x++) for (int y = 0; y < 3; y++) if (Math.abs(x) + (2 - y) < 5) set(MID + x, TOP + 1 + y, COPPER[y == 0 ? 4 : 2]);
    }

    private void wire(Wire w) {
        int y = Math.round(w.y);
        for (int d = 2; d <= FAR; d++) {
            int x = MID + dir(w) * d;
            // Two strands, so it glints as it goes.
            set(x, y, COPPER[d % 6 < 3 ? 3 : 1]);
        }
        for (int i = 0; i < 2; i++) {
            int x = MID + dir(w) * (i == 0 ? 3 : (int) FAR);
            for (int v = -1; v <= 1; v++) for (int u = -1; u <= 1; u++) set(x + u, y + v, COPPER[Math.max(0, 3 - u - v)]);
        }
    }

    private void branch(Wire w) {
        for (float d = 0; d <= w.reach; d += .5f) blob(MID + dir(w) * d, along(w, d), (1 + 1.5f * share) * (1 - .5f * d / FAR) + .6f, BARK);
    }

    private void leaves(Wire w) {
        if (w.reach < 12) return;
        int dir = dir(w), n = 0;
        for (float d = 16; d < w.reach; d += 13, n++) {
            float size = 5.5f + (n * 5 + (int) w.y) % 4;
            // Up into the gap over the wire, where there is nothing to cover.
            leaf(MID + dir * d, along(w, d), n % 2 == 0 ? dir > 0 ? -38 : 218 : dir > 0 ? -68 : 248, size);
        }
        leaf(MID + dir * w.reach, along(w, w.reach), dir > 0 ? -20 : 200, 8);
        blob(MID + dir * (w.reach + 1), along(w, w.reach), 1.7f, new int[] {0xA9500F, 0xEA8A1F, 0xFBB03A, 0xFFE08A});
    }

    private void crown(boolean back) {
        int n = 2 + Math.round(share * 12);
        for (int i = back ? 1 : 0; i < n; i += 2) {
            float deg = -90 + (i - (n - 1) / 2f) * Math.min(64, 230f / n);
            leaf(crownX, crownY + 2, deg, (back ? 15 : 12) * (.62f + .45f * share) + i % 3);
        }
        if (back || share < 1) return;
        // Everything is out, so it flowers.
        for (int i = 0; i < 7; i++) {
            double a = Math.toRadians(-172 + i * 27.4);
            flower(crownX + (float) Math.cos(a) * 21, crownY + 1 + (float) Math.sin(a) * 13, 4.6f, i);
        }
    }

    // ---- brushes

    private void set(int x, int y, int rgb) {
        if (x >= 0 && y >= 0 && x < W && y < H) px[y * W + x] = 0xFF000000 | rgb;
    }

    private static int shade(int[] ramp, float v) {
        return ramp[Math.max(0, Math.min(ramp.length - 1, (int) (v * ramp.length)))];
    }

    /** One row of the trunk, lit from the left, with the post let into it lower down. */
    private void slice(float cx, float y, float w, float k) {
        int row = Math.round(y);
        for (int x = Math.round(cx - w); x <= Math.round(cx + w); x++) {
            float u = (x - cx) / Math.max(.5f, w), v = .62f - u * .45f;
            // The metal gives out unevenly, a tongue at a time.
            float edge = .26f + .08f * (float) Math.sin(x * 1.9f) + .05f * (float) Math.sin(x * .7f + 1);
            if (w > 3 && k < edge && k > .03f) set(x, row, shade(COPPER, v + (row % 13 < 2 ? .22f : row % 13 == 2 ? -.25f : 0)));
            else if (w < 2.4f && share == 0) set(x, row, shade(LEAF, v + .1f));
            else set(x, row, shade(BARK, v + ((x * 5 + row * 3) % 11 < 2 ? -.2f : 0) + ((x * 3 + row) % 9 == 0 ? .14f : 0)));
        }
        // And the crack the sap shows through.
        if (w > 2.4f && k > .06f && (row * 7 + (int) (Math.sin(row * .4) * 3)) % 23 < 15) set(Math.round(cx + (float) Math.sin(row * .21f) * w * .35f), row, 0xEA8A1F);
    }

    private void blob(float cx, float cy, float r, int[] ramp) {
        for (int y = (int) Math.floor(cy - r); y <= cy + r; y++)
            for (int x = (int) Math.floor(cx - r); x <= cx + r; x++) {
                float dx = x - cx, dy = y - cy;
                if (dx * dx + dy * dy <= r * r) set(x, y, shade(ramp, .62f - (dx + dy) / (3.4f * r)));
            }
    }

    private void leaf(float x, float y, float deg, float len) {
        double a = Math.toRadians(deg), ux = Math.cos(a), uy = Math.sin(a);
        for (int yy = (int) (y - len - 1); yy <= y + len + 1; yy++)
            for (int xx = (int) (x - len - 1); xx <= x + len + 1; xx++) {
                double u = (xx - x) * ux + (yy - y) * uy, v = -(xx - x) * uy + (yy - y) * ux;
                if (u < 0 || u > len) continue;
                double w = len * .33 * Math.sin(Math.PI * Math.pow(u / len, .8)) + .4;
                if (Math.abs(v) > w) continue;
                boolean upper = v * (ux >= 0 ? 1 : -1) < 0;
                set(xx, yy, Math.abs(v) < .5 && u < len * .85 ? LEAF[2] : Math.abs(v) > w - 1 && w > 2 ? LEAF[upper ? 4 : 1] : upper ? u > len * .4 ? LEAF[5] : LEAF[4] : LEAF[3]);
            }
    }

    private void flower(float cx, float cy, float r, int seed) {
        for (int y = (int) (cy - r - 1); y <= cy + r + 1; y++)
            for (int x = (int) (cx - r - 1); x <= cx + r + 1; x++) {
                double dx = x - cx, dy = y - cy, d = Math.sqrt(dx * dx + dy * dy), edge = r * (.74 + .26 * Math.cos((Math.atan2(dy, dx) + seed) * 5));
                if (d < r * .36) set(x, y, 0xFFE08A);
                else if (d <= edge) set(x, y, d > edge - 1 ? 0xAD342C : dx + dy < 0 ? 0xFFAB86 : 0xE8745A);
            }
    }

    /** The street it came up through. The more of it there is, the less street. */
    private void ground() {
        int half = 112;
        for (int x = MID - half; x <= MID + half; x++) {
            float off = Math.abs(x - MID), heave = Math.max(0, 1 - off / (14 + 60 * share)) * (1.5f + 6 * share);
            int slab = (int) Math.floor((x - MID + 7) / 14.0), top = Math.round(GROUND + 1 - heave + (((x - MID + 7) - slab * 14 - 7) * (slab < 0 ? .1f : -.1f)) * heave * .25f);
            boolean joint = Math.floorMod(x - MID + 7, 14) == 0;
            for (int y = top; y < GROUND + 6; y++) {
                int d = y - top;
                set(x, y, joint ? off < 100 * share + 5 ? 0xFBB03A : TILE[0] : d == 0 ? TILE[4] : TILE[2 + ((slab * 7 + 21) % 3 == 0 ? 1 : 0)]);
            }
        }
        int roots = Math.round(share * 10);
        for (int i = 0; i < roots; i++) {
            int side = i % 2 == 0 ? 1 : -1;
            float len = (12 + i * 7) * (.6f + .6f * share);
            for (float t = 0; t <= 1; t += .02f) blob(MID + side * (2 + len * t), GROUND - 3 * share + t * (2 + i % 3) + (float) Math.sin(t * 7 + i) * 1.2f, (1 + 2 * share) * (1 - t * .75f) + .4f, BARK);
        }
    }

    private void outline() {
        for (int y = 0; y < H; y++)
            for (int x = 0; x < W; x++) {
                if (px[y * W + x] != 0) continue;
                if (x > 0 && solid(x - 1, y) || x < W - 1 && solid(x + 1, y) || y > 0 && solid(x, y - 1) || y < H - 1 && solid(x, y + 1)) px[y * W + x] = 0xFE000000 | INK;
            }
    }

    /** Ink is a shade less opaque than anything else, so that it does not count as something to go round. */
    private boolean solid(int x, int y) {
        return px[y * W + x] >>> 24 == 255;
    }
}
