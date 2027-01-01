package com.hoard.engine.gl;

import com.hoard.engine.land.LandFile;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.PriorityBlockingQueue;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Draws the land, all of it. The country is a square of pieces with cells of 8 blocks; where the eye is near, a piece gives way to its
 * four quarters with cells half the size, and so on down to single blocks. One dissolves into the other as we walk, and nothing gives
 * way before what takes its place is ready, so there is never a hole.
 */
public final class Ground {
    /** How near a piece of each size has to be before it is drawn finer, in blocks. The first is never. */
    private static final float[] NEAR = {0, 144, 288, 576};
    /** Changes nearer than this make the near picture from the sun anew; it must lie inside the ring where the finest pieces come and go. */
    private float touch = 130;
    private static final float DISSOLVE = .35f, AT_ONCE = 64, ROUND_US = 160;

    private static final class Node {
        final int level, x, z;
        /** Its corner and how wide it is, in blocks. */
        final int left, north, wide;
        int buffer;
        final int[] many = new int[3];
        float low, high;
        boolean asked, ready, split, on;
        /** How much of it is there while it dissolves in or out. */
        float there;
        double far;
        long used;
        /** Its four quarters, once they have been asked for. One that is gone has given back what it had and must be made anew. */
        final Node[] kids = new Node[4];
        boolean gone;

        Node(int level, int x, int z, int origin) {
            this.level = level;
            this.x = x;
            this.z = z;
            wide = 16 << level;
            left = origin + x * wide;
            north = origin + z * wide;
        }

        double distance(double ex, double ez) {
            double dx = Math.max(0, Math.max(left - ex, ex - left - wide)), dz = Math.max(0, Math.max(north - ez, ez - north - wide));
            return Math.sqrt(dx * dx + dz * dz);
        }
    }

    private abstract static class Job implements Runnable, Comparable<Job> {
        double worth;

        @Override
        public int compareTo(Job o) {
            return Double.compare(worth, o.worth);
        }
    }

    private static final class Done {
        Node n;
        Mesher.Made made;
    }

    private final LandFile land;
    private final Tiles tiles;
    private final Map<Integer, Node> nodes = new HashMap<Integer, Node>();
    private final List<Node> shown = new ArrayList<Node>();
    private final ConcurrentLinkedQueue<Done> done = new ConcurrentLinkedQueue<Done>();
    private final AtomicInteger busy = new AtomicInteger();
    /** How many pieces have been built and how much work that was, in millionths of a second. For counting. */
    final AtomicInteger pieces = new AtomicInteger(), work = new AtomicInteger();
    private final ThreadPoolExecutor hands = threads();
    private long frame;
    /** How near the nearest piece is that ought to be here, or finer, and is not yet. */
    private double lacking;
    /** Since we came here out of nowhere: until all is built round us nothing dissolves, it is just there. */
    private boolean arriving = true;
    private double lastX = Double.NaN, lastZ;
    /** Goes up whenever what is drawn near us has changed, so that whoever keeps a picture of it knows to make it again. */
    int changes;
    /** What the last frame drew. */
    int draws, quads;

    public Ground(LandFile land, Tiles tiles) {
        this.land = land;
        this.tiles = tiles;
    }

    private static ThreadPoolExecutor threads() {
        int n = Math.max(1, Math.min(4, Runtime.getRuntime().availableProcessors() - 1));
        return new ThreadPoolExecutor(n, n, 1, TimeUnit.SECONDS, new PriorityBlockingQueue<Runnable>(), new ThreadFactory() {
            @Override
            public Thread newThread(Runnable r) {
                Thread t = new Thread(r, "Hoard land");
                t.setDaemon(true);
                t.setPriority(Thread.MIN_PRIORITY);
                return t;
            }
        });
    }

    public void close() {
        hands.shutdownNow();
        for (Node n : nodes.values()) if (n.buffer != 0) GL15.glDeleteBuffers(n.buffer);
        nodes.clear();
        shown.clear();
    }

    /** Whether everything that has been asked for is there. */
    boolean settled() {
        return busy.get() == 0 && done.isEmpty();
    }

    private Node node(int level, int x, int z) {
        int key = level << 28 | x << 14 | z;
        Node n = nodes.get(key);
        if (n == null) nodes.put(key, n = new Node(level, x, z, land.grids[level].origin));
        n.used = frame;
        return n;
    }

    /** One of its four quarters, when its first is there among the finer ones. */
    private Node kid(Node n, int i, int cx, int cz) {
        Node c = n.kids[i];
        if (c == null || c.gone) c = n.kids[i] = node(n.level - 1, cx + (i & 1), cz + (i >> 1));
        c.used = frame;
        return c;
    }

    /** The coarsest ones, which are never thrown away. */
    private Node[] tops;

    private void ask(final Node n, double worth) {
        if (n.asked) return;
        n.asked = true;
        busy.incrementAndGet();
        Job j = new Job() {
            @Override
            public void run() {
                try {
                    long t = java.lang.management.ManagementFactory.getThreadMXBean().getCurrentThreadCpuTime();
                    Done d = new Done();
                    d.n = n;
                    d.made = Mesher.make(land.grids[n.level], tiles, n.x, n.z);
                    done.add(d);
                    pieces.incrementAndGet();
                    work.addAndGet((int) ((java.lang.management.ManagementFactory.getThreadMXBean().getCurrentThreadCpuTime() - t) / 1000));
                } catch (Throwable t) {
                    t.printStackTrace();
                } finally {
                    busy.decrementAndGet();
                }
            }
        };
        // Near before far, but the coarse ones, which are quick and fill the picture, before anything.
        j.worth = worth - n.level * 400;
        hands.execute(j);
    }

    /**
     * Works out what is to be drawn from here.
     *
     * @param dt     seconds since the last time
     * @param upload bytes that may go to the card in this frame
     */
    void follow(double x, double z, float far, float detail, float dt, int upload) {
        frame++;
        if (!(Math.abs(x - lastX) + Math.abs(z - lastZ) < 40)) arriving = true;
        lastX = x;
        lastZ = z;
        lacking = Double.MAX_VALUE;
        touch = Math.min(130, NEAR[1] * detail * .8f);
        if (arriving) upload = (int) Math.min(Integer.MAX_VALUE, upload * 4L);
        for (Done d; upload > 0 && (d = done.poll()) != null; ) {
            Node n = d.n;
            int size = d.made.data.remaining();
            upload -= size + 4096;
            if (size > 0) {
                n.buffer = GL15.glGenBuffers();
                GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, n.buffer);
                GL15.glBufferData(GL15.GL_ARRAY_BUFFER, d.made.data, GL15.GL_STATIC_DRAW);
                GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, 0);
                System.arraycopy(d.made.many, 0, n.many, 0, 3);
                n.low = d.made.low << n.level;
                n.high = d.made.high + 1 << n.level;
            }
            n.ready = true;
        }
        for (Node n : shown) n.on = false;
        int many = 0;
        int top = land.grids.length - 1, across = land.grids[top].across;
        if (tops == null) {
            tops = new Node[across * across];
            for (int i = 0; i < tops.length; i++) tops[i] = node(top, i / across, i % across);
        }
        for (Node n : tops) visit(n, x, z, far, detail);
        // The coarsest of the whole country, last of all and then for good: wherever we are carried there is ground to stand in for what is not built.
        if (frame == 1) for (Node n : tops) ask(n, 1e6);
        if (lacking > ROUND_US) arriving = false;
        for (Node n : shown) n.far = n.distance(x, z);
        for (Iterator<Node> it = shown.iterator(); it.hasNext(); ) {
            Node n = it.next();
            float step = arriving || n.far < AT_ONCE ? 1 : dt / DISSOLVE;
            if (n.on) n.there = Math.min(1, n.there + step);
            else if ((n.there -= step) <= 0) {
                n.there = 0;
                it.remove();
                if (n.far < touch) changes++;
            }
        }
        Collections.sort(shown, new Comparator<Node>() {
            @Override
            public int compare(Node a, Node b) {
                return Double.compare(a.far, b.far);
            }
        });
        // What nobody has needed for a while goes, a few at a time, or after a long walk it would be hundreds in one picture.
        if (frame % 10 == 0)
            for (Iterator<Node> it = nodes.values().iterator(); it.hasNext() && many < 8; ) {
                Node n = it.next();
                if (n.level > 1 || !n.ready || n.on || n.there > 0 || frame - n.used < 900) continue;
                if (n.buffer != 0) GL15.glDeleteBuffers(n.buffer);
                n.gone = true;
                it.remove();
                many++;
            }
    }

    /** Puts this piece, or whatever finer ones stand for it, on the list. False if it is not there yet. */
    private boolean visit(Node n, double x, double z, float far, float detail) {
        double d = n.distance(x, z);
        if (d > far) return true;
        ask(n, d);
        // A little slower to give up what it has than to ask for it, or a step back and forth would make it dither.
        n.split = n.level > 0 && d < NEAR[n.level] * detail * (n.split ? 1.06f : 1);
        if (n.split) {
            LandFile.Grid g = land.grids[n.level - 1];
            int cx = (n.left - g.origin) / (n.wide / 2), cz = (n.north - g.origin) / (n.wide / 2);
            if (cx >= 0 && cz >= 0 && n.left >= g.origin && n.north >= g.origin && cx + 1 < g.across && cz + 1 < g.across) {
                boolean all = true;
                for (int i = 0; i < 4; i++) {
                    Node c = kid(n, i, cx, cz);
                    ask(c, c.distance(x, z));
                    all &= c.ready;
                }
                if (all) {
                    for (int i = 0; i < 4; i++) visit(n.kids[i], x, z, far, detail);
                    return true;
                }
                lacking = Math.min(lacking, d);
            }
        }
        if (!n.ready) {
            lacking = Math.min(lacking, d);
            return false;
        }
        n.on = true;
        if (n.there <= 0) {
            n.there = 1e-3f;
            if (d < touch) changes++;
            shown.add(n);
        }
        return true;
    }

    /** Whether all there is to see within 160 blocks is built, and as fine as it will be. */
    boolean built() {
        return !arriving;
    }

    /** Everything that is dissolving is all there or gone at once. For pictures that are not part of a film. */
    void settle() {
        for (Iterator<Node> it = shown.iterator(); it.hasNext(); ) {
            Node n = it.next();
            n.there = n.on ? 1 : 0;
            if (!n.on) it.remove();
        }
        changes++;
    }

    /** What of the land to draw: {@link #SOLID} hides what is behind it, {@link #CUT} has holes in it, {@link #BUSH} is the leaf cards of the rich look. */
    static final int SOLID = 0, CUT = 1, BUSH = 2;

    /**
     * @param fading null to draw everything with s; otherwise what is dissolving goes to this one instead, which must be able to
     * @param within nothing further than this
     */
    void draw(int what, Shader s, Shader fading, Planes seen, double x, double y, double z, float within) {
        draw(what, s, fading, seen, x, y, z, within, -1);
    }

    /** @param above nothing that lies wholly below this height */
    void draw(int what, Shader s, Shader fading, Planes seen, double x, double y, double z, float within, float above) {
        for (int pass = 0; pass < (fading == null ? 1 : 2); pass++) {
            Shader use = pass == 0 ? s : fading;
            boolean begun = false;
            for (int k = 0; k < shown.size(); k++) {
                Node n = shown.get(k);
                if (n.many[what] == 0 || n.far > within || n.high < above) continue;
                if (fading != null && n.there < 1 != (pass == 1)) continue;
                float ox = (float) (n.left - x), oz = (float) (n.north - z);
                if (seen != null && !seen.box(ox, (float) (n.low - y), oz, ox + n.wide, (float) (n.high - y), oz + n.wide)) continue;
                if (!begun) {
                    if (fading != null) use.use();
                    for (int i = 0; i < 6; i++) GL20.glEnableVertexAttribArray(i);
                    begun = true;
                }
                use.set("uOrigin", ox, (float) -y, oz, (1 << n.level) / 64f);
                // Coming in it takes these pixels, going out it keeps those: between them every one is covered.
                use.set("uThere", n.on ? n.there : -n.there);
                GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, n.buffer);
                GL20.glVertexAttribPointer(0, 3, GL11.GL_SHORT, false, Mesher.STRIDE, 0);
                GL20.glVertexAttribPointer(1, 2, GL11.GL_UNSIGNED_BYTE, false, Mesher.STRIDE, 6);
                GL20.glVertexAttribPointer(2, 2, GL11.GL_SHORT, false, Mesher.STRIDE, 8);
                GL20.glVertexAttribPointer(3, 2, GL11.GL_UNSIGNED_SHORT, false, Mesher.STRIDE, 12);
                GL20.glVertexAttribPointer(4, 4, GL11.GL_UNSIGNED_BYTE, true, Mesher.STRIDE, 16);
                GL20.glVertexAttribPointer(5, 4, GL11.GL_UNSIGNED_BYTE, true, Mesher.STRIDE, 20);
                int from = 0;
                for (int i = 0; i < what; i++) from += n.many[i];
                GL11.glDrawArrays(GL11.GL_QUADS, from, n.many[what]);
                draws++;
                quads += n.many[what] / 4;
            }
            if (begun) for (int i = 0; i < 6; i++) GL20.glDisableVertexAttribArray(i);
        }
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, 0);
    }
}
