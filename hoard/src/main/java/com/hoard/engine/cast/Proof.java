package com.hoard.engine.cast;

import com.hoard.engine.M4;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Pose;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.IntStream;

import javax.imageio.ImageIO;

/**
 * Pictures of creatures without the game or a graphics card, for whoever makes them: Proof out.png sheet "goblin cutter", or film
 * "goblin cutter" slash 12 from to view, walk "goblin cutter" speed 12 view, mood, struck, broken, dead. The light is the evening's.
 */
public final class Proof {
    private Proof() {
    }

    private static final float[] SUN = unit(-.75f, .62f, -.55f);

    private static float[] unit(float x, float y, float z) {
        float l = (float) Math.sqrt(x * x + y * y + z * z);
        return new float[]{x / l, y / l, z / l};
    }

    /** One creature as it stands, with its corners already in blocks. */
    static final class Still {
        final Model m;
        final float[] at, facing;
        final float shift, oz;

        /** along: blocks it has gone north, so that the ground slides under it. */
        Still(Pose p, float along) {
            this(p, along, 0, 0);
        }

        /** ox, oz: what is to be in the middle of the picture. */
        Still(Pose p, float along, float ox, float oz) {
            m = p.model;
            shift = along;
            this.oz = oz;
            int n = m.corners.length / 9;
            at = new float[n * 3];
            facing = new float[n * 3];
            float[] o = new float[3];
            for (int i = 0; i < n; i++) {
                float[] b = p.at[(int) m.corners[i * 9 + 8]];
                M4.point(b, m.corners[i * 9], m.corners[i * 9 + 1], m.corners[i * 9 + 2], o);
                for (int k = 0; k < 3; k++) at[i * 3 + k] = o[k] / m.grain - (k == 0 ? ox : k == 2 ? oz : 0);
                float nx = m.corners[i * 9 + 5], ny = m.corners[i * 9 + 6], nz = m.corners[i * 9 + 7];
                for (int k = 0; k < 3; k++) facing[i * 3 + k] = b[k] * nx + b[4 + k] * ny + b[8 + k] * nz;
            }
            for (int f = 0; f < n; f += 4) {
                if (Math.abs(facing[f * 3]) + Math.abs(facing[f * 3 + 1]) + Math.abs(facing[f * 3 + 2]) > 1e-6) continue;
                float ax = at[f * 3 + 3] - at[f * 3], ay = at[f * 3 + 4] - at[f * 3 + 1], az = at[f * 3 + 5] - at[f * 3 + 2], bx = at[f * 3 + 6] - at[f * 3], by = at[f * 3 + 7] - at[f * 3 + 1], bz = at[f * 3 + 8] - at[f * 3 + 2];
                float[] u = unit(ay * bz - az * by, az * bx - ax * bz, ax * by - ay * bx);
                for (int c = 0; c < 4; c++) System.arraycopy(u, 0, facing, (f + c) * 3, 3);
            }
        }
    }

    private static final int SHADOW = 700;

    /** -Dlost: what it has lost, or what it holds, by the bits of {@link Motion#lost}; -Dextra the same for that. */
    private static Motion one() {
        Motion m = new Motion();
        m.lost = Integer.getInteger("lost", 0);
        m.extra = Float.parseFloat(System.getProperty("extra", "0"));
        return m;
    }

    /** view: degrees round it, 0 from the front, 90 from its left... and 180 from behind. */
    static BufferedImage draw(Still s, int w, int h, float view, float down, float lookY, float far, float fov, int ground) {
        int W = w * 2, H = h * 2;
        float[] deep = new float[W * H];
        Arrays.fill(deep, 1e9f);
        int[] out = new int[W * H];
        double a = Math.toRadians(view), d = Math.toRadians(down);
        // Towards the eye.
        float[] back = unit((float) (Math.sin(a) * Math.cos(d)), (float) Math.sin(d), (float) (-Math.cos(a) * Math.cos(d))), right = unit(-back[2], 0, back[0]);
        float[] up = {right[1] * back[2] - right[2] * back[1], right[2] * back[0] - right[0] * back[2], right[0] * back[1] - right[1] * back[0]};
        if (up[1] < 0) for (int i = 0; i < 3; i++) up[i] = -up[i];
        right = new float[]{up[1] * back[2] - up[2] * back[1], up[2] * back[0] - up[0] * back[2], up[0] * back[1] - up[1] * back[0]};
        float[] eye = {back[0] * far, lookY + back[1] * far, back[2] * far};
        float zoom = (float) (H / 2 / Math.tan(Math.toRadians(fov) / 2));
        // What the sun sees.
        float[] sr = unit(SUN[2], 0, -SUN[0]), su = {SUN[1] * sr[2] - SUN[2] * sr[1], SUN[2] * sr[0] - SUN[0] * sr[2], SUN[0] * sr[1] - SUN[1] * sr[0]};
        float[] shade = new float[SHADOW * SHADOW];
        Arrays.fill(shade, -1e9f);
        float big = 1;
        for (float v : s.at) big = Math.max(big, Math.abs(v));
        float k = SHADOW / 2f / (big * 1.5f);
        int n = s.at.length / 3;
        float[][] p = new float[4][];
        for (int f = 0; f < n; f += 4) {
            for (int c = 0; c < 4; c++) {
                float x = s.at[(f + c) * 3], y = s.at[(f + c) * 3 + 1], z = s.at[(f + c) * 3 + 2];
                p[c] = new float[]{SHADOW / 2f + (x * sr[0] + y * sr[1] + z * sr[2]) * k, SHADOW / 2f + (x * su[0] + y * su[1] + z * su[2]) * k, x * SUN[0] + y * SUN[1] + z * SUN[2], 1, s.m.corners[(f + c) * 9 + 3], s.m.corners[(f + c) * 9 + 4]};
            }
            for (int t = 0; t < 2; t++) fill(p[0], p[1 + t], p[2 + t], SHADOW, SHADOW, (i, z, u, v) -> {
                if (sample(s.m, u, v) >>> 24 != 0) shade[i] = Math.max(shade[i], z);
            });
        }
        float[] fsu = su;
        // The ground: squares half a block across that slide with it.
        for (int y = 0; y < H; y++)
            for (int x = 0; x < W; x++) {
                float px = (x + .5f - W / 2f) / zoom, py = (H / 2f - y - .5f) / zoom;
                float rx = right[0] * px + up[0] * py - back[0], ry = right[1] * px + up[1] * py - back[1], rz = right[2] * px + up[2] * py - back[2];
                int i = x + y * W;
                if (ry >= -1e-4f || ground == 0) {
                    out[i] = mix(0x3A3650, 0xC07A52, Math.max(0, Math.min(1, .75f - ry * 2.2f)));
                    continue;
                }
                float t = -eye[1] / ry, gx = eye[0] + rx * t, gz = eye[2] + rz * t;
                boolean odd = (Math.floorMod((int) Math.floor(gx * 2), 2) ^ Math.floorMod((int) Math.floor((gz - s.shift + s.oz) * 2), 2)) == 1;
                int base = odd ? mix(ground, 0, .1f) : ground;
                out[i] = lit(base, 0, 1, 0, shadow(shade, gx, 0, gz, sr, fsu, k) ? 0 : 1);
                if (t > 26) out[i] = mix(out[i], 0x8A6258, Math.min(1, (t - 26) / 30));
                deep[i] = t;
            }
        for (int f = 0; f < n; f += 4) {
            boolean behind = false;
            for (int c = 0; c < 4; c++) {
                float x = s.at[(f + c) * 3] - eye[0], y = s.at[(f + c) * 3 + 1] - eye[1], z = s.at[(f + c) * 3 + 2] - eye[2];
                float far2 = -(x * back[0] + y * back[1] + z * back[2]);
                if (far2 < .05f) behind = true;
                p[c] = new float[]{W / 2f + (x * right[0] + y * right[1] + z * right[2]) / far2 * zoom, H / 2f - (x * up[0] + y * up[1] + z * up[2]) / far2 * zoom, far2, 1 / far2, s.m.corners[(f + c) * 9 + 3], s.m.corners[(f + c) * 9 + 4]};
            }
            if (behind) continue;
            float nx = s.facing[f * 3], ny = s.facing[f * 3 + 1], nz = s.facing[f * 3 + 2];
            float[][] q = p;
            float[] r0 = right, u0 = up;
            for (int t = 0; t < 2; t++) fill(p[0], p[1 + t], p[2 + t], W, H, (i, z, u, v) -> {
                if (z >= deep[i]) return;
                int c = sample(s.m, u, v);
                if (c >>> 24 == 0) return;
                deep[i] = z;
                float sx = (i % W + .5f - W / 2f) / zoom * z, sy = (H / 2f - i / W - .5f) / zoom * z;
                float wx = eye[0] + r0[0] * sx + u0[0] * sy - back[0] * z, wy = eye[1] + r0[1] * sx + u0[1] * sy - back[1] * z, wz = eye[2] + r0[2] * sx + u0[2] * sy - back[2] * z;
                int l = lit(c, nx, ny, nz, shadow(shade, wx + nx * .02f, wy + ny * .02f, wz + nz * .02f, sr, fsu, k) ? 0 : 1);
                out[i] = c >>> 24 == 255 ? l : mix(l, c & 0xFFFFFF, (c >>> 24) / 255f);
            });
        }
        BufferedImage o = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < h; y++)
            for (int x = 0; x < w; x++) {
                int r = 0, g = 0, b = 0;
                for (int i = 0; i < 4; i++) {
                    int c = out[x * 2 + (i & 1) + (y * 2 + (i >> 1)) * W];
                    r += c >> 16 & 255;
                    g += c >> 8 & 255;
                    b += c & 255;
                }
                o.setRGB(x, y, r / 4 << 16 | g / 4 << 8 | b / 4);
            }
        return o;
    }

    private static boolean shadow(float[] shade, float x, float y, float z, float[] sr, float[] su, float k) {
        int i = (int) (SHADOW / 2f + (x * sr[0] + y * sr[1] + z * sr[2]) * k), j = (int) (SHADOW / 2f + (x * su[0] + y * su[1] + z * su[2]) * k);
        return i >= 0 && j >= 0 && i < SHADOW && j < SHADOW && shade[i + j * SHADOW] > x * SUN[0] + y * SUN[1] + z * SUN[2] + .035f;
    }

    private static int lit(int c, float nx, float ny, float nz, float sun) {
        float d = sun * Math.max(0, nx * SUN[0] + ny * SUN[1] + nz * SUN[2]), sky = .8f + .2f * ny;
        return Math.min(255, (int) ((c >> 16 & 255) * (1.15f * d + .46f * sky))) << 16 | Math.min(255, (int) ((c >> 8 & 255) * (.86f * d + .47f * sky))) << 8 | Math.min(255, (int) ((c & 255) * (.58f * d + .6f * sky)));
    }

    private static int mix(int a, int b, float k) {
        int r = 0;
        for (int i = 0; i < 24; i += 8) r |= (int) ((a >> i & 255) * (1 - k) + (b >> i & 255) * k) << i;
        return r;
    }

    private static int sample(Model m, float u, float v) {
        int x = Math.max(0, Math.min(m.pictureWidth - 1, (int) (u * m.pictureWidth))), y = Math.max(0, Math.min(m.pictureHeight - 1, (int) (v * m.pictureHeight)));
        return m.picture[x + y * m.pictureWidth];
    }

    private interface Dot {
        void at(int i, float z, float u, float v);
    }

    private static void fill(float[] a, float[] b, float[] c, int w, int h, Dot dot) {
        float area = (b[0] - a[0]) * (c[1] - a[1]) - (b[1] - a[1]) * (c[0] - a[0]);
        if (Math.abs(area) < 1e-6f) return;
        int x0 = Math.max(0, (int) Math.floor(Math.min(a[0], Math.min(b[0], c[0])))), x1 = Math.min(w - 1, (int) Math.ceil(Math.max(a[0], Math.max(b[0], c[0]))));
        int y0 = Math.max(0, (int) Math.floor(Math.min(a[1], Math.min(b[1], c[1])))), y1 = Math.min(h - 1, (int) Math.ceil(Math.max(a[1], Math.max(b[1], c[1]))));
        for (int y = y0; y <= y1; y++)
            for (int x = x0; x <= x1; x++) {
                float px = x + .5f, py = y + .5f;
                float wb = ((px - a[0]) * (c[1] - a[1]) - (py - a[1]) * (c[0] - a[0])) / area, wc = ((b[0] - a[0]) * (py - a[1]) - (b[1] - a[1]) * (px - a[0])) / area, wa = 1 - wb - wc;
                if (wa < -1e-5f || wb < -1e-5f || wc < -1e-5f) continue;
                float q = wa * a[3] + wb * b[3] + wc * c[3];
                float z = a[3] == 1 && b[3] == 1 && c[3] == 1 ? wa * a[2] + wb * b[2] + wc * c[2] : 1 / q;
                dot.at(x + y * w, z, (wa * a[4] * a[3] + wb * b[4] * b[3] + wc * c[4] * c[3]) / q, (wa * a[5] * a[3] + wb * b[5] * b[3] + wc * c[5] * c[3]) / q);
            }
    }

    // ----

    /** Its middle, front to back. */
    private static float middle(Pose p) {
        float lo = 9, hi = -9;
        for (int i = 0; i < p.model.corners.length; i += 9) {
            float z = M4.point(p.at[(int) p.model.corners[i + 8]], p.model.corners[i], p.model.corners[i + 1], p.model.corners[i + 2], new float[3])[2] / p.model.grain;
            lo = Math.min(lo, z);
            hi = Math.max(hi, z);
        }
        return (lo + hi) / 2;
    }

    private static float height(Pose p) {
        float h = .5f;
        for (int i = 0; i < p.model.corners.length; i += 9) h = Math.max(h, M4.point(p.at[(int) p.model.corners[i + 8]], p.model.corners[i], p.model.corners[i + 1], p.model.corners[i + 2], new float[3])[1] / p.model.grain);
        return h;
    }

    /** crowd "queen,wizard,..." [view]: each of them whole, all to one scale, and their faces under them. */
    private static void crowd(File out, String[] a) throws Exception {
        String[] who = a[2].split(",");
        float view = a.length > 3 ? Float.parseFloat(a[3]) : -26;
        final BufferedImage[] v = new BufferedImage[who.length * 2];
        IntStream.range(0, who.length).parallel().forEach(i -> {
            Role r = Roster.role(who[i].trim());
            Motion m = one();
            Pose p = new Pose(r.model());
            for (int t = 0; t < 40; t++) {
                m.time = 1 + t / 30f;
                r.pose(p, m);
            }
            float[] h = p.at[r.model().get(r.model().has("head") ? "head" : "hip").index];
            float g = r.model().grain;
            v[i] = draw(new Still(p, 0), 330, 420, view, 6, 1.15f, 6.6f, 26, 0x6E6A3E);
            v[i + who.length] = draw(new Still(p, 0, h[12] / g, h[14] / g), 330, 330, view * .8f, 2, h[13] / g + .3f, 2.6f, 26, 0x6E6A3E);
        });
        BufferedImage o = new BufferedImage(330 * who.length, 750, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = o.createGraphics();
        for (int i = 0; i < who.length; i++) {
            g.drawImage(v[i], i * 330, 0, null);
            g.drawImage(v[i + who.length], i * 330, 420, null);
            g.setColor(Color.WHITE);
            g.drawString(who[i], i * 330 + 6, 14);
        }
        ImageIO.write(o, "png", out);
    }

    /** -Dextra=.8: how hot, how wet, how angry, or whatever else it is that this one has of its own. */
    public static void main(String[] a) throws Exception {
        System.setProperty("java.awt.headless", "true");
        File out = new File(a[0]);
        if (a[1].equals("crowd")) {
            crowd(out, a);
            return;
        }
        if (a[1].equals("rows")) {
            rows(out, a);
            return;
        }
        // "^goose" is one in the air, "~duck" one on the water.
        Role r = Roster.role(a[2].replaceAll("[\\^~]", ""));
        if (r == null) throw new IllegalArgumentException("nobody is called " + a[2]);
        List<BufferedImage> all;
        int across;
        if (a[1].equals("sheet")) {
            // Standing, ready, from all round, its head close to, and at the size it is met.
            Motion m = one();
            Pose p = new Pose(r.model());
            for (int i = 0; i < 40; i++) {
                m.time = i / 30f;
                r.pose(p, m);
            }
            float mid = middle(p) * .8f, tall = Math.max(height(p), Math.abs(mid) + .8f);
            Still calm = new Still(p, 0, 0, mid);
            m.alert = 1;
            for (int i = 40; i < 80; i++) {
                m.time = i / 30f;
                r.pose(p, m);
            }
            Still ready = new Still(p, 0, 0, mid);
            float[] hd = p.at[r.model().get(r.model().has("head") ? "head" : "hip").index];
            float hy = hd[13] / r.model().grain;
            Still near = new Still(p, 0, hd[12] / r.model().grain, hd[14] / r.model().grain);
            int g = 0x6E6A3E;
            float far = tall * 3.1f + .4f;
            final BufferedImage[] v = new BufferedImage[8];
            IntStream.range(0, 8).parallel().forEach(i -> {
                switch (i) {
                    case 0: v[i] = draw(calm, 480, 480, 0, 8, tall * .5f, far, 26, g); break;
                    case 1: v[i] = draw(calm, 480, 480, -40, 12, tall * .5f, far, 26, g); break;
                    case 2: v[i] = draw(calm, 480, 480, -90, 8, tall * .5f, far, 26, g); break;
                    case 3: v[i] = draw(calm, 480, 480, -150, 14, tall * .5f, far, 26, g); break;
                    case 4: v[i] = draw(ready, 480, 480, -28, 10, tall * .47f, far, 26, g); break;
                    case 5: v[i] = draw(ready, 480, 480, 45, 10, tall * .47f, far, 26, g); break;
                    case 6: v[i] = draw(near, 480, 480, -32, 6, hy + .15f, tall * 1.25f + .6f, 26, g); break;
                    default: v[i] = draw(ready, 480, 480, -20, 12, 1.1f, 5.5f, 60, g);
                }
            });
            all = Arrays.asList(v);
            across = 4;
        } else {
            // film who act frames [from] [to] [view]; walk who speed frames [view]; mood who number frames [view]; struck who yaw frames; broken who frames; dead who frames
            Motion m = one();
            Act act = a[1].equals("film") ? Roster.act(r, a[3]) : null;
            if (a[1].equals("film") && act == null) throw new IllegalArgumentException("it cannot " + a[3]);
            float what = act != null ? 0 : a.length > 3 ? Float.parseFloat(a[3]) : 0;
            int frames = a.length > 4 ? Integer.parseInt(a[4]) : 12;
            float from = act != null && a.length > 5 ? Float.parseFloat(a[5]) : 0, to = act != null ? a.length > 6 ? Float.parseFloat(a[6]) : act.end : 0;
            int at = act != null ? 7 : 5;
            float view = a.length > at ? Float.parseFloat(a[at]) : -50, zoom = a.length > at + 1 ? Float.parseFloat(a[at + 1]) : 1.35f;
            Pose p = new Pose(r.model());
            float tall = 0, gone = 0, mid = 0;
            List<Still> stills = new ArrayList<Still>();
            String kind = a[1];
            if (kind.equals("walk")) to = 2.2f / Math.max(1, what * .8f);
            if (kind.equals("mood")) to = 2.4f;
            if (kind.equals("struck")) to = .5f;
            if (kind.equals("broken")) to = 1.5f;
            if (kind.equals("dead")) to = 1;
            float step = 1 / 60f, time = -1;
            int n = 0;
            if (a[2].startsWith("^")) m.grounded = false;
            if (a[2].startsWith("~")) m.swimming = true;
            m.alert = act != null && !(r instanceof Person) || kind.equals("struck") || kind.equals("broken") || Boolean.getBoolean("ready") ? 1 : 0;
            for (; n < frames; time += step) {
                m.time = time + 1;
                if (kind.equals("walk")) {
                    m.forward = what;
                    gone += what * step;
                    m.walked = gone;
                }
                if (kind.equals("mood")) {
                    m.mood = (int) what;
                    m.moodIn = 1;
                }
                if (kind.equals("broken")) m.broken = 1;
                if (act != null && time >= 0) {
                    m.act = act;
                    m.actTime = time;
                    gone = act.moved(time);
                }
                if (kind.equals("struck")) {
                    m.struckYaw = what;
                    m.struck = time < 0 ? 0 : Math.max(0, 1 - time / .4f);
                }
                if (kind.equals("dead")) m.dead = time < 0 ? -1 : time;
                if (kind.equals("dead") && what > 0) kill(m, (int) what);
                r.pose(p, m);
                if (m.dead >= 0) for (int b : ((Body) r).inHand()) p.hide(b);
                if (time < 0) {
                    tall = Math.max(tall, height(p));
                    mid = middle(p) * .7f;
                }
                if (time >= from - 1e-4f && time + 1e-4f >= from + (to - from) * n / Math.max(1, frames - 1)) {
                    stills.add(new Still(p, gone, 0, mid));
                    n++;
                }
            }
            final float t = tall;
            all = Arrays.asList(stills.parallelStream().map(s -> draw(s, 400, 400, view, 10, t * .52f, (t * 3.4f + .8f) / zoom, 30, 0x6E6A3E)).toArray(BufferedImage[]::new));
            across = frames > 12 ? 6 : 4;
        }
        int w = all.get(0).getWidth(), h = all.get(0).getHeight();
        BufferedImage o = new BufferedImage(w * across, h * ((all.size() + across - 1) / across), BufferedImage.TYPE_INT_RGB);
        Graphics2D g = o.createGraphics();
        for (int i = 0; i < all.size(); i++) {
            g.drawImage(all.get(i), i % across * w, i / across * h, null);
            g.setColor(Color.WHITE);
            g.drawString("" + i, i % across * w + 6, i / across * h + 14);
        }
        ImageIO.write(o, "png", out);
    }

    /** 1 to 6 as in {@link Motion}; 11 is thrown forwards. */
    private static void kill(Motion m, int how) {
        m.fell = how % 10;
        m.fellTo = how == 1 || how == 2 ? -1 : 1;
        m.struckYaw = 40;
    }

    /** rows "a,b,c" "struck 90 .1,broken 1 .6,dead 0 .4,mood 1 2,walk 1.5 .4,act slash .3" [view]: a line for each of them, a picture for each moment. */
    private static void rows(File out, String[] a) throws Exception {
        String[] who = a[2].split(","), what = a[3].split(",");
        float view = a.length > 4 ? Float.parseFloat(a[4]) : -40;
        int size = 260;
        BufferedImage o = new BufferedImage(size * what.length, size * who.length, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = o.createGraphics();
        for (int i = 0; i < who.length; i++) {
            Role r = Roster.role(who[i]);
            Pose p = new Pose(r.model());
            final Still[] still = new Still[what.length];
            float tall = 0;
            for (int j = 0; j < what.length; j++) {
                String[] w = what[j].split(" ");
                Motion m = one();
                m.seed = 4 + i;
                float until = Float.parseFloat(w[2]), gone = 0;
                Act act = w[0].equals("act") ? Roster.act(r, w[1]) : null;
                float n = w[0].equals("act") ? 0 : Float.parseFloat(w[1]);
                float mid = 0;
                for (int k = -60; k <= Math.round(until * 60); k++) {
                    float t = k / 60f;
                    m.time = 3 + t;
                    if (w[0].equals("struck")) {
                        m.alert = 1;
                        m.struckYaw = n;
                        m.struck = t < 0 ? 0 : Math.max(0, 1 - t / .4f);
                    } else if (w[0].equals("broken")) m.broken = n;
                    else if (w[0].equals("dead")) {
                        m.dead = t < 0 ? -1 : t;
                        kill(m, (int) n);
                    }
                    else if (w[0].equals("mood")) {
                        m.mood = (int) n;
                        m.moodIn = 1;
                    } else if (w[0].equals("walk") || w[0].equals("fly") || w[0].equals("swim")) {
                        m.grounded = w[0].equals("walk");
                        m.swimming = w[0].equals("swim");
                        m.forward = n;
                        gone += n / 60;
                        m.walked = gone;
                    } else if (w[0].equals("bare")) m.bare = n;
                    else if (act != null && t >= 0) {
                        m.act = act;
                        m.actTime = t;
                        gone = act.moved(t);
                    }
                    r.pose(p, m);
                    if (m.dead >= 0) for (int b : ((Body) r).inHand()) p.hide(b);
                    if (k == -1) {
                        tall = Math.max(tall, height(p));
                        mid = middle(p) * .7f;
                    }
                }
                still[j] = new Still(p, gone, 0, mid);
            }
            final float t = tall;
            BufferedImage[] v = IntStream.range(0, what.length).parallel().mapToObj(j -> draw(still[j], size, size, view, 10, t * .5f, (t * 3.4f + .8f) / 1.35f, 30, 0x6E6A3E)).toArray(BufferedImage[]::new);
            for (int j = 0; j < v.length; j++) g.drawImage(v[j], j * size, i * size, null);
            g.setColor(Color.WHITE);
            g.drawString(who[i], 6, i * size + 14);
        }
        ImageIO.write(o, "png", out);
    }
}
