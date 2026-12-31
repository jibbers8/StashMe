package com.hoard.engine.gl;

import com.hoard.engine.land.Form;
import com.hoard.engine.land.Land;
import com.hoard.engine.land.Vox;

import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.atomic.AtomicInteger;

/** Draws the land: cuts it into pieces 16 x 16 x its whole height, turns each into triangles on other threads, and keeps those that are near. */
public final class Ground {
    /** Bytes a corner: place 3f, tile 2 x u16 in sixteenths, layer and spring layer 2 x u16, sun sky ao sway 4 x u8, red green blue facing 4 x u8. */
    static final int STRIDE = 28;
    static final String[] ATTRIBUTES = {"aAt", "aTile", "aLayer", "aLight", "aGlow"};
    private static final int[][] WAY = {{0, 1, 0}, {0, -1, 0}, {0, 0, -1}, {0, 0, 1}, {-1, 0, 0}, {1, 0, 0}};

    private static final class Piece {
        int solid, cut, water, buffer;
        boolean ready;
    }

    private static final class Made {
        int key;
        ByteBuffer data;
        int solid, cut, water;
    }

    private final Land land;
    private final Tiles tiles;
    private final Map<Integer, Piece> pieces = new HashMap<Integer, Piece>();
    private final ConcurrentLinkedQueue<Made> made = new ConcurrentLinkedQueue<Made>();
    private final AtomicInteger busy = new AtomicInteger();
    private final ExecutorService hands = Executors.newFixedThreadPool(Math.max(1, Runtime.getRuntime().availableProcessors() - 1), new ThreadFactory() {
        @Override
        public Thread newThread(Runnable r) {
            Thread t = new Thread(r, "Hoard land");
            t.setDaemon(true);
            t.setPriority(Thread.MIN_PRIORITY);
            return t;
        }
    });

    public Ground(Land land, Tiles tiles) {
        this.land = land;
        this.tiles = tiles;
    }

    public void close() {
        hands.shutdownNow();
        for (Piece p : pieces.values()) if (p.buffer != 0) GL15.glDeleteBuffers(p.buffer);
        pieces.clear();
    }

    /** How many pieces are still being made. */
    public int waiting() {
        return busy.get();
    }

    /** Asks for what has come near, forgets what has gone, and hands over a little of what is finished. */
    public void follow(double x, double z, float far, int upload) {
        int cx = (int) Math.floor(x / 16), cz = (int) Math.floor(z / 16), r = (int) Math.ceil(far / 16);
        for (int d = 0; d <= r && busy.get() < 64; d++)
            for (int i = -d; i <= d; i++)
                for (int k = 0; k < (Math.abs(i) == d ? 2 * d + 1 : 2); k++) {
                    int j = Math.abs(i) == d ? k - d : k == 0 ? -d : d;
                    if (i * i + j * j > r * r) continue;
                    final int px = cx + i, pz = cz + j;
                    if (px < 0 || pz < 0 || px >= Land.SIZE / 16 || pz >= Land.SIZE / 16) continue;
                    final int key = px | pz << 8;
                    if (pieces.containsKey(key)) continue;
                    pieces.put(key, new Piece());
                    busy.incrementAndGet();
                    hands.execute(new Runnable() {
                        @Override
                        public void run() {
                            try {
                                made.add(make(px, pz, key));
                            } catch (Throwable t) {
                                t.printStackTrace();
                            } finally {
                                busy.decrementAndGet();
                            }
                        }
                    });
                }
        for (Made m; upload-- > 0 && (m = made.poll()) != null; ) {
            Piece p = pieces.get(m.key);
            if (p == null) continue;
            p.buffer = GL15.glGenBuffers();
            GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, p.buffer);
            GL15.glBufferData(GL15.GL_ARRAY_BUFFER, m.data, GL15.GL_STATIC_DRAW);
            p.solid = m.solid;
            p.cut = m.cut;
            p.water = m.water;
            p.ready = true;
        }
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, 0);
        for (Iterator<Map.Entry<Integer, Piece>> it = pieces.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<Integer, Piece> e = it.next();
            int dx = (e.getKey() & 255) - cx, dz = (e.getKey() >> 8) - cz;
            if (dx * dx + dz * dz <= (r + 2) * (r + 2) || !e.getValue().ready) continue;
            GL15.glDeleteBuffers(e.getValue().buffer);
            it.remove();
        }
    }

    /** @param what 0 what hides things, 1 what is cut out, 2 water. The shader is already in use */
    public void draw(int what, Shader s, double x, double y, double z) {
        for (int i = 0; i < 5; i++) GL20.glEnableVertexAttribArray(i);
        for (Map.Entry<Integer, Piece> e : pieces.entrySet()) {
            Piece p = e.getValue();
            int many = what == 0 ? p.solid : what == 1 ? p.cut : p.water;
            if (!p.ready || many == 0) continue;
            s.set("uOrigin", (float) ((e.getKey() & 255) * 16 - x), (float) -y, (float) ((e.getKey() >> 8) * 16 - z));
            GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, p.buffer);
            GL20.glVertexAttribPointer(0, 3, GL11.GL_FLOAT, false, STRIDE, 0);
            GL20.glVertexAttribPointer(1, 2, GL11.GL_UNSIGNED_SHORT, false, STRIDE, 12);
            GL20.glVertexAttribPointer(2, 2, GL11.GL_UNSIGNED_SHORT, false, STRIDE, 16);
            GL20.glVertexAttribPointer(3, 4, GL11.GL_UNSIGNED_BYTE, true, STRIDE, 20);
            GL20.glVertexAttribPointer(4, 4, GL11.GL_UNSIGNED_BYTE, false, STRIDE, 24);
            GL11.glDrawArrays(GL11.GL_QUADS, what == 0 ? 0 : what == 1 ? p.solid : p.solid + p.cut, many);
        }
        for (int i = 0; i < 5; i++) GL20.glDisableVertexAttribArray(i);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, 0);
    }

    // ---- making one, on another thread

    private static final class Pen {
        ByteBuffer b = ByteBuffer.allocate(1 << 16).order(ByteOrder.nativeOrder());

        void room() {
            if (b.remaining() < STRIDE * 4) {
                ByteBuffer n = ByteBuffer.allocate(b.capacity() * 2).order(ByteOrder.nativeOrder());
                b.flip();
                n.put(b);
                b = n;
            }
        }

        void corner(float x, float y, float z, int u, int v, int layer, int spring, int sun, int sky, int ao, int sway, int r, int g, int bl, int face) {
            b.putFloat(x).putFloat(y).putFloat(z).putShort((short) u).putShort((short) v).putShort((short) layer).putShort((short) spring);
            b.put((byte) sun).put((byte) sky).put((byte) ao).put((byte) sway).put((byte) r).put((byte) g).put((byte) bl).put((byte) face);
        }
    }

    private Made make(int px, int pz, int key) {
        Pen solid = new Pen(), cut = new Pen(), water = new Pen();
        int ox = px * 16, oz = pz * 16;
        float[] lit = new float[6];
        for (int sy = 0; sy < Land.HEIGHT / 16; sy++) {
            if (land instanceof com.hoard.engine.land.LandFile && !((com.hoard.engine.land.LandFile) land).any(px, sy, pz)) continue;
            for (int k = 0; k < 4096; k++) {
                int x = k & 15, z = k >> 4 & 15, y = sy * 16 + (k >> 8), cell = land.cell(ox + x, y, oz + z);
                if (cell == 0) continue;
                Vox v = Vox.of(cell);
                if (v.look == Vox.Look.NONE) continue;
                if (v.look == Vox.Look.FLAT || v.look == Vox.Look.CLING) {
                    card(cut, v, ox, oz, x, y, z);
                    continue;
                }
                if (v.look == Vox.Look.PLANT) {
                    plant(cut, v, ox, oz, x, y, z, lit);
                    continue;
                }
                Pen pen = v.look == Vox.Look.SOLID ? solid : v.look == Vox.Look.WATER ? water : cut;
                int[] boxes = v.look == Vox.Look.WATER ? WATER : Form.of(cell).boxes;
                for (int i = 0; i < boxes.length; i += 6)
                    for (int f = 0; f < 6; f++) {
                        boolean edge = f == 0 ? boxes[i + 4] == 8 : f == 1 ? boxes[i + 1] == 0 : f == 2 ? boxes[i + 2] == 0 : f == 3 ? boxes[i + 5] == 8 : f == 4 ? boxes[i] == 0 : boxes[i + 3] == 8;
                        int next = land.cell(ox + x + WAY[f][0], y + WAY[f][1], oz + z + WAY[f][2]);
                        if (v.look == Vox.Look.WATER && Vox.of(next) == v) continue;
                        if (edge && next >> 8 == 0 && next != 0 && Vox.of(next).look == Vox.Look.SOLID) continue;
                        if (edge && next == cell && next >> 8 == 0 && v.look == Vox.Look.SOLID) continue;
                        face(pen, v, ox, oz, x, y, z, boxes, i, f, edge, lit);
                    }
            }
        }
        Made m = new Made();
        m.key = key;
        m.solid = solid.b.position() / STRIDE;
        m.cut = cut.b.position() / STRIDE;
        m.water = water.b.position() / STRIDE;
        m.data = BufferUtils.createByteBuffer(solid.b.position() + cut.b.position() + water.b.position());
        for (Pen p : new Pen[]{solid, cut, water}) {
            p.b.flip();
            m.data.put(p.b);
        }
        m.data.flip();
        return m;
    }

    private static final int[] WATER = {0, 0, 0, 8, 7, 8};

    private void face(Pen pen, Vox v, int ox, int oz, int x, int y, int z, int[] b, int i, int f, boolean edge, float[] lit) {
        String tile = f == 0 ? v.top : f == 1 ? v.bottom : v.side, spring = f == 0 ? v.springTop : f == 1 ? v.springBottom : v.springSide;
        int layer = tiles.layer(tile), other = tiles.layer(spring);
        pen.room();
        for (int c = 0; c < 4; c++) {
            // Top left, bottom left, bottom right, top right, as seen from outside.
            boolean left = c < 2, high = c == 0 || c == 3;
            int bx, by, bz, u, w;
            int x0 = b[i], y0 = b[i + 1], z0 = b[i + 2], x1 = b[i + 3], y1 = b[i + 4], z1 = b[i + 5];
            switch (f) {
                case 0: bx = left ? x0 : x1; by = y1; bz = high ? z0 : z1; u = bx; w = bz; break;
                case 1: bx = left ? x0 : x1; by = y0; bz = high ? z1 : z0; u = bx; w = 8 - bz; break;
                case 2: bx = left ? x1 : x0; by = high ? y1 : y0; bz = z0; u = 8 - bx; w = 8 - by; break;
                case 3: bx = left ? x0 : x1; by = high ? y1 : y0; bz = z1; u = bx; w = 8 - by; break;
                case 4: bx = x0; by = high ? y1 : y0; bz = left ? z0 : z1; u = bz; w = 8 - by; break;
                default: bx = x1; by = high ? y1 : y0; bz = left ? z1 : z0; u = 8 - bz; w = 8 - by;
            }
            light(ox + x, y, oz + z, bx, by, bz, f, edge, lit);
            pen.corner(x + bx / 8f, y + by / 8f, z + bz / 8f, u * 2, w * 2, layer, other, (int) (lit[0] * 255), (int) (lit[1] * 255), (int) (lit[2] * 255),
                    (int) (v.sway * 255), (int) (lit[3] * 255), (int) (lit[4] * 255), (int) (lit[5] * 255), f);
        }
    }

    /** What reaches one corner of a face: the four cells that meet there, on the side it looks out of. Sun, sky, how open the corner is, red, green, blue. */
    private void light(int x, int y, int z, int bx, int by, int bz, int f, boolean edge, float[] out) {
        int nx = edge ? WAY[f][0] : 0, ny = edge ? WAY[f][1] : 0, nz = edge ? WAY[f][2] : 0;
        int a = bx >= 4 ? 1 : -1, b = by >= 4 ? 1 : -1, c = bz >= 4 ? 1 : -1;
        float sun = 0, sky = 0, r = 0, g = 0, bl = 0;
        int open = 0;
        for (int i = 0; i < 4; i++) {
            int p = i & 1, q = i >> 1;
            int dx = nx, dy = ny, dz = nz;
            if (f < 2) {
                dx += p * a;
                dz += q * c;
            } else if (f < 4) {
                dx += p * a;
                dy += q * b;
            } else {
                dz += p * c;
                dy += q * b;
            }
            int n = land.cell(x + dx, y + dy, z + dz);
            if (n >> 8 == 0 && n != 0 && Vox.of(n).look == Vox.Look.SOLID) continue;
            int l = land.light(x + dx, y + dy, z + dz);
            sun += l & 15;
            sky += l >> 4 & 15;
            r += l >> 8 & 15;
            g += l >> 12 & 15;
            bl += l >> 16 & 15;
            open++;
        }
        float k = open == 0 ? 0 : 1 / (15f * open);
        out[0] = sun * k;
        out[1] = sky * k;
        out[2] = open == 0 ? .25f : .25f + .75f * open / 4;
        out[3] = r * k;
        out[4] = g * k;
        out[5] = bl * k;
    }

    /** Leaves lying about, and ivy on whatever it is beside. */
    private void card(Pen pen, Vox v, int ox, int oz, int x, int y, int z) {
        int l = land.light(ox + x, y, oz + z), turn = com.hoard.engine.land.Noise.hash(ox + x, y, oz + z) & 3, layer = tiles.layer(v.side), other = tiles.layer(v.springSide);
        for (int f = v.look == Vox.Look.FLAT ? 1 : 0; f < (v.look == Vox.Look.FLAT ? 2 : 6); f++) {
            int n = land.cell(ox + x + WAY[f][0], y + WAY[f][1], oz + z + WAY[f][2]);
            if (v.look == Vox.Look.CLING && (f == 1 || n == 0 || n >> 8 != 0 || Vox.of(n).look != Vox.Look.SOLID)) continue;
            pen.room();
            for (int c = 0; c < 4; c++) {
                float p = c < 2 ? 0 : 1, q = c == 0 || c == 3 ? 1 : 0, e = .03f;
                float ax = f < 2 ? p : f == 4 ? e : f == 5 ? 1 - e : p, ay = f == 0 ? 1 - e : f == 1 ? e : q, az = f < 2 ? 1 - q : f == 2 ? e : f == 3 ? 1 - e : p;
                float u = p, w = 1 - q;
                if (f == 1) for (int k = 0; k < turn; k++) {
                    float s = u;
                    u = 1 - w;
                    w = s;
                }
                pen.corner(x + ax, y + ay, z + az, (int) (u * 16), (int) (w * 16), layer, other, (l & 15) * 17, (l >> 4 & 15) * 17, 230, 0, (l >> 8 & 15) * 17, (l >> 12 & 15) * 17, (l >> 16 & 15) * 17, f < 2 ? 0 : f == 2 ? 3 : f == 3 ? 2 : f == 4 ? 5 : 4);
            }
        }
    }

    private void plant(Pen pen, Vox v, int ox, int oz, int x, int y, int z, float[] lit) {
        int l = land.light(ox + x, y, oz + z), h = com.hoard.engine.land.Noise.hash(ox + x, y, oz + z);
        float mx = x + .5f + ((h & 15) - 7.5f) / 50, mz = z + .5f + ((h >> 4 & 15) - 7.5f) / 50, d = .45f;
        int layer = tiles.layer(v.side), other = tiles.layer(v.springSide), sway = (int) (v.sway * 255);
        for (int i = 0; i < 4; i++) {
            float ax = (i & 1) == 0 ? -d : d, az = i < 2 ? ax : -ax;
            pen.room();
            for (int c = 0; c < 4; c++) {
                boolean left = c < 2, high = c == 0 || c == 3;
                float s = left ? 1 : -1;
                pen.corner(mx + ax * s, y + (high ? 1 : 0), mz + az * s, left ? 0 : 16, high ? 0 : 16, layer, other, (l & 15) * 17, (l >> 4 & 15) * 17, high ? 255 : 150,
                        high ? sway : 0, (l >> 8 & 15) * 17, (l >> 12 & 15) * 17, (l >> 16 & 15) * 17, 0);
            }
        }
    }
}
