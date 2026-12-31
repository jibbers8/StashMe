package com.hoard.engine.model;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * A creature, a person, a sword or a cart: bones with boxes on them, painted a pixel at a time, as Minecraft's own are. Everything is
 * in pixels, {@link #grain} of them to a block. A model faces north (-z), stands on y = 0, and its own right hand is at +x.
 * Things that come in pairs are made once, for the right, and {@link Bone#side} makes the left one from the same lines.
 * Build it once, call {@link #done()}, and share it.
 */
public final class Model {
    public final String name;
    public final float grain;
    public final List<Bone> bones = new ArrayList<Bone>();
    private final Map<String, Bone> byName = new HashMap<String, Bone>();
    final List<Box> boxes = new ArrayList<Box>();
    final List<Sheet> sheets = new ArrayList<Sheet>();
    /** If there is one, every pixel goes through it once it is painted: for a ghost, or something seen in another light. */
    public java.util.function.IntUnaryOperator wash;
    /** Pixels of paint along each pixel of a box: 2 for something so big that one stands against it. See {@link Paint#close}. */
    public int fine = 1;
    /** Filled in by {@link #done()}: the painted picture everything is cut from, and what to draw. */
    public int[] picture;
    public int pictureWidth, pictureHeight;
    /** Nine numbers a corner: x y z u v nx ny nz bone, four corners a face. x y z in pixels, in the space of the bone. */
    public float[] corners;
    private float[][] rest;

    public Model(String name, float grain) {
        this.name = name;
        this.grain = grain;
    }

    public final class Bone {
        public final String name;
        public final Bone parent;
        public final int index;
        /** Where it hangs from its parent, and how it is turned when nothing moves it, in radians. */
        public final float x, y, z;
        public float rx, ry, rz;
        /** 1 on the right, -1 on the left, 0 in the middle. Whatever is put on a left one is turned round as in a mirror. */
        public final int side;
        /** When the body comes to pieces it stays with what it hangs from: an ear, an eyelid, a jaw. */
        public boolean joined;

        Bone(String name, Bone parent, float x, float y, float z, int side) {
            this.name = name;
            this.side = side;
            this.parent = parent;
            this.x = x;
            this.y = y;
            this.z = z;
            index = bones.size();
            bones.add(this);
            if (byName.put(name, this) != null) throw new IllegalArgumentException(Model.this.name + " has two bones called " + name);
        }

        /** A bone on the end of this one, hung at x y z from this one's own joint. */
        public Bone bone(String name, double x, double y, double z) {
            return side == 0 ? new Bone(name, this, (float) x, (float) y, (float) z, 0) : new Bone(name + (side > 0 ? "R" : "L"), this, (float) x * side, (float) y, (float) z, side);
        }

        /** One of a pair: 1 the right, -1 the left. Say where the right one goes; "R" or "L" is put on the end of its name and of everything hung from it. */
        public Bone side(int side, String name, double x, double y, double z) {
            return new Bone(name + (side > 0 ? "R" : "L"), this, (float) x * side, (float) y, (float) z, side);
        }

        public Bone joined() {
            joined = true;
            return this;
        }

        /** How it is turned at rest, in degrees. */
        public Bone turned(double rx, double ry, double rz) {
            this.rx = (float) Math.toRadians(rx);
            this.ry = (float) Math.toRadians(side < 0 ? -ry : ry);
            this.rz = (float) Math.toRadians(side < 0 ? -rz : rz);
            return this;
        }

        /** A box from one corner, so big, in whole pixels. */
        public Bone box(double x, double y, double z, int w, int h, int d, Paint paint) {
            return box(x, y, z, w, h, d, 0, 0, 0, paint);
        }

        /** The same, turned by so many degrees about its own middle: for spikes, horns and leaning plates that never move by themselves. */
        public Bone box(double x, double y, double z, int w, int h, int d, double rx, double ry, double rz, Paint paint) {
            return add(x, y, z, w, h, d, 0, rx, ry, rz, paint);
        }

        /** A box that is so many pixels bigger all round than its picture: cloth and plate worn over something else. */
        public Bone over(double x, double y, double z, int w, int h, int d, double grow, Paint paint) {
            return add(x, y, z, w, h, d, grow, 0, 0, 0, paint);
        }

        public Bone over(double x, double y, double z, int w, int h, int d, double grow, double rx, double ry, double rz, Paint paint) {
            return add(x, y, z, w, h, d, grow, rx, ry, rz, paint);
        }

        /**
         * Something thin with a shape of its own, seen from the side: rows from the top down, the first letter furthest forward (-z). x y z is its
         * corner as for a box. '.' is the coat as it comes, a space is nothing at all, digits and letters are as in {@link Coat#on}. Cut from
         * boxes, so its edges are as thick as it is.
         */
        public Bone cut(double x, double y, double z, int thick, Coat coat, String... rows) {
            return cut(true, x, y, z, thick, coat, rows);
        }

        /** The same seen from the front: the first letter is furthest to the right hand (+x). */
        public Bone front(double x, double y, double z, int thick, Coat coat, String... rows) {
            return cut(false, x, y, z, thick, coat, rows);
        }

        /** All of another model, hung here by its root: a sword in a hand. Its bones and marks are called what they were, with this in front. */
        public Bone hang(String before, Model other) {
            Bone[] now = new Bone[other.bones.size()];
            for (Bone b : other.bones) {
                Bone n = now[b.index] = new Bone(before + b.name, b.parent == null ? this : now[b.parent.index], b.x, b.y, b.z, 0);
                n.rx = b.rx;
                n.ry = b.ry;
                n.rz = b.rz;
            }
            for (Box b : other.boxes) boxes.add(new Box(now[b.bone].index, b.x, b.y, b.z, b.w, b.h, b.d, b.rx, b.ry, b.rz, b.grow, b.mirrored, b.paint));
            for (Sheet s : other.sheets) {
                int[] on = new int[s.bone.length];
                for (int i = 0; i < on.length; i++) on[i] = now[s.bone[i]].index;
                sheets.add(new Sheet(on, s.at, s.w, s.h, s.paint));
            }
            for (Map.Entry<String, float[]> m : other.marks.entrySet()) {
                float[] at = m.getValue().clone();
                at[0] = now[(int) at[0]].index;
                marks.put(before + m.getKey(), at);
            }
            return this;
        }

        private Bone cut(boolean flank, double x, double y, double z, int thick, Coat coat, String... rows) {
            int h = rows.length, w = 0;
            for (String r : rows) w = Math.max(w, r.length());
            char[][] c = new char[h][w];
            for (int j = 0; j < h; j++) for (int i = 0; i < w; i++) c[j][i] = i < rows[j].length() ? rows[j].charAt(i) : ' ';
            char[][] picture = new char[h][];
            for (int j = 0; j < h; j++) picture[j] = c[j].clone();
            final int wide = w, x0 = (int) Math.floor(x), y0 = (int) Math.floor(y), z0 = (int) Math.floor(z);
            Paint p = (f, px, py, pz, u, v, fw, fh) -> {
                int i = flank ? pz - z0 : wide - 1 - (px - x0), j = h - 1 - (py - y0);
                if (i < 0 || j < 0 || i >= wide || j >= h) return 0;
                return coat.letter(picture[j][i], f, px, py, pz, i, j, wide, h);
            };
            // Biggest boxes first is good enough: as wide as it goes, then as far down.
            for (int j = 0; j < h; j++)
                for (int i = 0; i < w; i++) {
                    if (c[j][i] == ' ') continue;
                    int e = i, d = j + 1;
                    while (e < w && c[j][e] != ' ') e++;
                    down:
                    for (; d < h; d++) for (int k = i; k < e; k++) if (c[d][k] == ' ') break down;
                    for (int a = j; a < d; a++) for (int k = i; k < e; k++) c[a][k] = ' ';
                    if (flank) box(x, y + h - d, z + i, thick, d - j, e - i, p);
                    else box(x + w - e, y + h - d, z, e - i, d - j, thick, p);
                }
            return this;
        }

        private Bone add(double x, double y, double z, int w, int h, int d, double grow, double rx, double ry, double rz, Paint paint) {
            boolean left = side < 0;
            boxes.add(new Box(index, (float) (left ? -x - w : x), (float) y, (float) z, w, h, d, (float) Math.toRadians(rx), (float) Math.toRadians(left ? -ry : ry),
                    (float) Math.toRadians(left ? -rz : rz), (float) grow, left, paint));
            return this;
        }
    }

    static final class Box {
        final int bone, w, h, d;
        final float x, y, z, rx, ry, rz;
        float grow;
        final boolean mirrored;
        final Paint paint;

        Box(int bone, float x, float y, float z, int w, int h, int d, float rx, float ry, float rz, float grow, boolean mirrored, Paint paint) {
            this.grow = grow;
            this.mirrored = mirrored;
            this.bone = bone;
            this.x = x;
            this.y = y;
            this.z = z;
            this.w = w;
            this.h = h;
            this.d = d;
            this.rx = rx;
            this.ry = ry;
            this.rz = rz;
            this.paint = paint;
        }
    }

    /** A piece of skin or cloth held at four corners by up to four different bones, so that it stretches as they move. Seen from both sides. */
    static final class Sheet {
        final int[] bone;
        final float[] at;
        final int w, h;
        final Paint paint;

        Sheet(int[] bone, float[] at, int w, int h, Paint paint) {
            this.bone = bone;
            this.at = at;
            this.w = w;
            this.h = h;
            this.paint = paint;
        }
    }

    public Bone root(String name, double x, double y, double z) {
        return new Bone(name, null, (float) x, (float) y, (float) z, 0);
    }

    public Bone get(String name) {
        Bone b = byName.get(name);
        if (b == null) throw new IllegalArgumentException(this.name + " has no bone called " + name);
        return b;
    }

    public boolean has(String name) {
        return byName.containsKey(name);
    }

    /** A place worth knowing on somebody: "tip" of a blade, "mouth", "eyes". Ask a {@link Pose} where it is now. */
    public Model mark(String name, Bone on, double x, double y, double z) {
        marks.put(name, new float[]{on.index, (float) (on.side < 0 ? -x : x), (float) y, (float) z});
        return this;
    }

    public final Map<String, float[]> marks = new HashMap<String, float[]>();

    /** Corners go round: top left, bottom left, bottom right, top right of its picture, each x y z in the space of its own bone. */
    public void sheet(int w, int h, Paint paint, Bone a, double ax, double ay, double az, Bone b, double bx, double by, double bz,
                      Bone c, double cx, double cy, double cz, Bone d, double dx, double dy, double dz) {
        sheets.add(new Sheet(new int[]{a.index, b.index, c.index, d.index}, new float[]{(float) ax, (float) ay, (float) az, (float) bx, (float) by, (float) bz,
                (float) cx, (float) cy, (float) cz, (float) dx, (float) dy, (float) dz}, w, h, paint));
    }

    /** Two sides in one plane flicker through each other. The later box is made a hair bigger until it has a plane of its own, so what was put on last is what one sees. */
    private void part() {
        for (int j = 1; j < boxes.size(); j++) {
            Box b = boxes.get(j);
            for (int again = 0; again < 8; again++) {
                boolean fights = false;
                for (int i = 0; i < j && !fights; i++) fights = fights(boxes.get(i), b);
                if (!fights) break;
                b.grow += .045f;
            }
        }
    }

    /** Only boxes that keep their places against each other: on one bone, or on two of which one hangs straight from the other. */
    private boolean fights(Box a, Box b) {
        if (a.rx != b.rx || a.ry != b.ry || a.rz != b.rz) return false;
        boolean turned = a.rx != 0 || a.ry != 0 || a.rz != 0;
        float ox = 0, oy = 0, oz = 0;
        if (turned && (a.x != b.x || a.y != b.y || a.z != b.z || a.bone != b.bone)) return false;
        if (a.bone != b.bone) {
            Bone p = bones.get(a.bone), q = bones.get(b.bone);
            int way = q.parent == p ? 1 : p.parent == q ? -1 : 0;
            Bone low = way > 0 ? q : p;
            if (way == 0 || low.rx != 0 || low.ry != 0 || low.rz != 0) return false;
            ox = low.x * way;
            oy = low.y * way;
            oz = low.z * way;
        }
        float[] l = {a.x - a.grow, a.y - a.grow, a.z - a.grow, b.x + ox - b.grow, b.y + oy - b.grow, b.z + oz - b.grow};
        float[] h = {a.x + a.w + a.grow, a.y + a.h + a.grow, a.z + a.d + a.grow, b.x + ox + b.w + b.grow, b.y + oy + b.h + b.grow, b.z + oz + b.d + b.grow};
        for (int k = 0; k < 3; k++) {
            if (Math.abs(l[k] - l[k + 3]) > .035f && Math.abs(h[k] - h[k + 3]) > .035f) continue;
            int u = (k + 1) % 3, v = (k + 2) % 3;
            if (Math.min(h[u], h[u + 3]) - Math.max(l[u], l[u + 3]) > .3f && Math.min(h[v], h[v + 3]) - Math.max(l[v], l[v + 3]) > .3f) return true;
        }
        return false;
    }

    /** The picture at half its size, for when it is far away: what it was painted with keeps its kind (a hole, a light) and the colours are mixed. */
    public int[] half() {
        int w = pictureWidth / 2, h = pictureHeight / 2;
        int[] out = new int[w * h];
        for (int y = 0; y < h; y++)
            for (int x = 0; x < w; x++) {
                int like = picture[x * 2 + y * 2 * pictureWidth] >>> 24, red = 0, green = 0, blue = 0, n = 0;
                for (int i = 0; i < 4; i++) {
                    int c = picture[x * 2 + (i & 1) + (y * 2 + (i >> 1)) * pictureWidth];
                    if (c >>> 24 != like) continue;
                    red += c >> 16 & 255;
                    green += c >> 8 & 255;
                    blue += c & 255;
                    n++;
                }
                out[x + y * w] = like << 24 | red / n << 16 | green / n << 8 | blue / n;
            }
        return out;
    }

    /** Paints it and lays it out. */
    public Model done() {
        if (corners != null) return this;
        part();
        if (bones.size() > 100) throw new IllegalStateException(name + " has " + bones.size() + " bones, and only 100 fit");
        List<int[]> faces = new ArrayList<int[]>();
        long area = 0;
        // Twice as fine, there are two pixels round each face, and all of them begin on an even one: so half of it is a good picture too.
        final int r = fine;
        for (Box b : boxes) area += 2L * ((b.w * r + 2 * r) * (b.h * r + 2 * r) + (b.w * r + 2 * r) * (b.d * r + 2 * r) + (b.d * r + 2 * r) * (b.h * r + 2 * r));
        for (Sheet s : sheets) area += (s.w * r + 2 * r) * (s.h * r + 2 * r);
        int width = 64;
        while (width * (long) width < area * 1.25) width *= 2;
        for (int i = 0; i < boxes.size(); i++) {
            Box b = boxes.get(i);
            for (int f = 0; f < 6; f++) faces.add(new int[]{i, f, r * (f < 4 ? b.w : b.d), r * (f < 2 ? b.d : b.h), 0, 0});
        }
        for (int i = 0; i < sheets.size(); i++) faces.add(new int[]{i, 6, r * sheets.get(i).w, r * sheets.get(i).h, 0, 0});
        List<int[]> order = new ArrayList<int[]>(faces);
        order.sort((p, o) -> o[3] - p[3]);
        int px = 0, py = 0, row = 0;
        for (int[] f : order) {
            if (f[2] + 2 * r > width) throw new IllegalStateException(name + " has a face " + f[2] + " wide");
            if (px + f[2] + 2 * r > width) {
                px = 0;
                py += row + 2 * r;
                row = 0;
            }
            f[4] = px + r;
            f[5] = py + r;
            px += f[2] + 2 * r;
            row = Math.max(row, f[3]);
        }
        int height = 16;
        while (height < py + row + 2 * r) height *= 2;
        pictureWidth = width;
        pictureHeight = height;
        picture = new int[width * height];
        corners = new float[faces.size() * 36];
        int n = 0;
        for (int[] f : faces) n = f[1] == 6 ? sheet(sheets.get(f[0]), f, n) : face(boxes.get(f[0]), f, n);
        // A pixel of the same colour all round, so that nothing bleeds in from next door at an edge or when it is far away.
        for (int[] f : faces)
            for (int v = -r; v < f[3] + r; v++)
                for (int u = -r; u < f[2] + r; u++) {
                    if (u >= 0 && u < f[2] && v >= 0 && v < f[3]) continue;
                    picture[f[4] + u + (f[5] + v) * width] = picture[f[4] + Math.max(0, Math.min(f[2] - 1, u)) + (f[5] + Math.max(0, Math.min(f[3] - 1, v))) * width];
                }
        if (wash != null) for (int i = 0; i < picture.length; i++) if (picture[i] != 0) picture[i] = wash.applyAsInt(picture[i]);
        rest = new float[bones.size()][];
        return this;
    }

    private int face(Box b, int[] f, int n) {
        int w = f[2], h = f[3], q = fine, bw = b.w * q, bh = b.h * q, bd = b.d * q;
        for (int v = 0; v < h; v++)
            for (int u = 0; u < w; u++) {
                int x = 0, y = 0, z = 0;
                switch (f[1]) {
                    case Paint.UP: x = bw - 1 - u; y = bh - 1; z = bd - 1 - v; break;
                    case Paint.DOWN: x = bw - 1 - u; y = 0; z = v; break;
                    case Paint.NORTH: x = bw - 1 - u; y = bh - 1 - v; z = 0; break;
                    case Paint.SOUTH: x = u; y = bh - 1 - v; z = bd - 1; break;
                    case Paint.WEST: x = 0; y = bh - 1 - v; z = u; break;
                    default: x = bw - 1; y = bh - 1 - v; z = bd - 1 - u;
                }
                int face = f[1], px = (int) Math.floor(b.x) * q + x, pu = u;
                if (b.mirrored) {
                    face = face == Paint.WEST ? Paint.EAST : face == Paint.EAST ? Paint.WEST : face;
                    px = (int) Math.floor(-b.x - b.w) * q + bw - 1 - x;
                    pu = w - 1 - u;
                }
                picture[f[4] + u + (f[5] + v) * pictureWidth] = b.paint.close(q, face, px, (int) Math.floor(b.y) * q + y, (int) Math.floor(b.z) * q + z, pu, v, w, h);
            }
        float x0 = b.x - b.grow, y0 = b.y - b.grow, z0 = b.z - b.grow, x1 = b.x + b.w + b.grow, y1 = b.y + b.h + b.grow, z1 = b.z + b.d + b.grow;
        float[][] c;
        float[] normal;
        // Top left, bottom left, bottom right, top right, as seen from outside.
        switch (f[1]) {
            case Paint.UP: c = new float[][]{{x1, y1, z1}, {x1, y1, z0}, {x0, y1, z0}, {x0, y1, z1}}; normal = new float[]{0, 1, 0}; break;
            case Paint.DOWN: c = new float[][]{{x1, y0, z0}, {x1, y0, z1}, {x0, y0, z1}, {x0, y0, z0}}; normal = new float[]{0, -1, 0}; break;
            case Paint.NORTH: c = new float[][]{{x1, y1, z0}, {x1, y0, z0}, {x0, y0, z0}, {x0, y1, z0}}; normal = new float[]{0, 0, -1}; break;
            case Paint.SOUTH: c = new float[][]{{x0, y1, z1}, {x0, y0, z1}, {x1, y0, z1}, {x1, y1, z1}}; normal = new float[]{0, 0, 1}; break;
            case Paint.WEST: c = new float[][]{{x0, y1, z0}, {x0, y0, z0}, {x0, y0, z1}, {x0, y1, z1}}; normal = new float[]{-1, 0, 0}; break;
            default: c = new float[][]{{x1, y1, z1}, {x1, y0, z1}, {x1, y0, z0}, {x1, y1, z0}}; normal = new float[]{1, 0, 0};
        }
        if (b.rx != 0 || b.ry != 0 || b.rz != 0) {
            float mx = (x0 + x1) / 2, my = (y0 + y1) / 2, mz = (z0 + z1) / 2;
            float[] m = com.hoard.engine.M4.identity();
            com.hoard.engine.M4.turn(m, 2, b.rz);
            com.hoard.engine.M4.turn(m, 1, b.ry);
            com.hoard.engine.M4.turn(m, 0, b.rx);
            float[] t = new float[3];
            for (float[] p : c) {
                com.hoard.engine.M4.point(m, p[0] - mx, p[1] - my, p[2] - mz, t);
                p[0] = t[0] + mx;
                p[1] = t[1] + my;
                p[2] = t[2] + mz;
            }
            com.hoard.engine.M4.point(m, normal[0], normal[1], normal[2], t);
            normal = t;
        }
        for (int i = 0; i < 4; i++) n = corner(n, c[i], f, i, normal, b.bone);
        return n;
    }

    private int sheet(Sheet s, int[] f, int n) {
        for (int v = 0; v < f[3]; v++)
            for (int u = 0; u < f[2]; u++) picture[f[4] + u + (f[5] + v) * pictureWidth] = s.paint.close(fine, Paint.NORTH, u, f[3] - 1 - v, 0, u, v, f[2], f[3]);
        for (int i = 0; i < 4; i++) n = corner(n, new float[]{s.at[i * 3], s.at[i * 3 + 1], s.at[i * 3 + 2]}, f, i, new float[]{0, 0, 0}, s.bone[i]);
        return n;
    }

    private int corner(int n, float[] p, int[] f, int i, float[] normal, int bone) {
        corners[n++] = p[0];
        corners[n++] = p[1];
        corners[n++] = p[2];
        corners[n++] = (f[4] + (i < 2 ? 0 : f[2])) / (float) pictureWidth;
        corners[n++] = (f[5] + (i == 0 || i == 3 ? 0 : f[3])) / (float) pictureHeight;
        corners[n++] = normal[0];
        corners[n++] = normal[1];
        corners[n++] = normal[2];
        corners[n++] = bone;
        return n;
    }

    private float[][] bounds;

    /** The smallest box round all the boxes of one bone, in pixels in its own space: x0 y0 z0 x1 y1 z1. Null if it has none. */
    public synchronized float[] bounds(int bone) {
        if (bounds != null) return bounds[bone];
        float[][] to = new float[bones.size()][];
        float[] m = new float[16], c = new float[3];
        for (Box b : boxes) {
            float[] t = to[b.bone];
            if (t == null) to[b.bone] = t = new float[]{1e9f, 1e9f, 1e9f, -1e9f, -1e9f, -1e9f};
            com.hoard.engine.M4.identity(m);
            com.hoard.engine.M4.move(m, b.x + b.w / 2f, b.y + b.h / 2f, b.z + b.d / 2f);
            com.hoard.engine.M4.turn(m, 2, b.rz);
            com.hoard.engine.M4.turn(m, 1, b.ry);
            com.hoard.engine.M4.turn(m, 0, b.rx);
            for (int i = 0; i < 8; i++) {
                com.hoard.engine.M4.point(m, (i & 1) == 0 ? -b.w / 2f : b.w / 2f, (i & 2) == 0 ? -b.h / 2f : b.h / 2f, (i & 4) == 0 ? -b.d / 2f : b.d / 2f, c);
                for (int k = 0; k < 3; k++) {
                    t[k] = Math.min(t[k], c[k]);
                    t[3 + k] = Math.max(t[3 + k], c[k]);
                }
            }
        }
        bounds = to;
        return to[bone];
    }

    private int[] pieces;

    /**
     * For each bone, the bone whose piece it belongs to when the whole comes apart: itself, unless it is {@link Bone#joined} to what it
     * hangs from, or skin or cloth ties the two together.
     */
    public synchronized int[] pieces() {
        if (pieces != null) return pieces;
        int[] p = new int[bones.size()];
        for (Bone b : bones) p[b.index] = b.joined && b.parent != null ? p[b.parent.index] : b.index;
        for (Sheet s : sheets) {
            int low = Integer.MAX_VALUE;
            for (int b : s.bone) low = Math.min(low, p[b]);
            for (int b : s.bone) {
                int was = p[b];
                for (int i = 0; i < p.length; i++) if (p[i] == was) p[i] = low;
            }
        }
        return pieces = p;
    }
}
