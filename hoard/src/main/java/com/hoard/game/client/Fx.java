package com.hoard.game.client;

import com.hoard.engine.gl.Stage;
import com.hoard.engine.land.Vox;
import com.hoard.game.Hoard;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Sparks, splinters, smoke, cracks and lightning: everything a blow or a spell leaves in the air for a moment. Kept here, put on the stage each frame. */
public final class Fx {
    static final Random R = new Random();

    /** One little thing in the air. Set what it needs and leave the rest. */
    /** A burst of fire from first to last, and tongues of flame. */
    static final String[] BLAST = {"blast_0", "blast_1", "blast_2", "blast_3", "blast_4", "blast_5"}, FIRE = {"fire_0", "fire_1", "fire_2", "fire_3"};

    static final class Bit {
        String picture;
        /** If set, these one after the other over its life. */
        String[] film;
        double x, y, z;
        float vx, vy, vz, fall, drag, size, grow, turn, spin, pitch, tumble, red = 1, green = 1, blue = 1, alpha = 1, glow, life = 1, age;
        /** Fades over the last part of its life; 0 goes out all at once. */
        float fade = .4f;
        boolean solid, bounces, lies;

        Bit at(double x, double y, double z) {
            this.x = x;
            this.y = y;
            this.z = z;
            return this;
        }

        Bit going(double x, double y, double z) {
            vx = (float) x;
            vy = (float) y;
            vz = (float) z;
            return this;
        }

        Bit colour(int rgb) {
            red = (rgb >> 16 & 255) / 255f;
            green = (rgb >> 8 & 255) / 255f;
            blue = (rgb & 255) / 255f;
            return this;
        }

        /** Blocks across, and how much that grows in a second. */
        Bit size(double size, double grow) {
            this.size = (float) size;
            this.grow = (float) grow;
            return this;
        }

        Bit life(double life) {
            this.life = (float) life;
            return this;
        }

        /** Falls so hard, and is held back so much. */
        Bit air(double fall, double drag) {
            this.fall = (float) fall;
            this.drag = (float) drag;
            return this;
        }

        Bit glow(double glow, double alpha) {
            this.glow = (float) glow;
            this.alpha = (float) alpha;
            return this;
        }

        Bit turn(double turn, double spin) {
            this.turn = (float) turn;
            this.spin = (float) spin;
            return this;
        }

        Bit fade(double part) {
            fade = (float) part;
            return this;
        }

        Bit film(String[] f) {
            film = f;
            return this;
        }

        /** Not yet, but so many seconds from now. */
        Bit later(double seconds) {
            age = (float) -seconds;
            return this;
        }

        Bit bounce() {
            bounces = true;
            return this;
        }
    }

    private static final class Spot {
        String picture;
        double x, y, z;
        float size, grow, turn, red, green, blue, alpha, glow, life, age;
    }

    private static final class Glow {
        double x, y, z;
        float red, green, blue, reach, life, age;
    }

    /** Lightning, or a beam, between two places. */
    private static final class Arc {
        double[] from, to;
        float width, red, green, blue, glow, life, age, jag;
        long seed;
    }

    private static final List<Bit> BITS = new ArrayList<Bit>();
    private static final List<Spot> SPOTS = new ArrayList<Spot>();
    private static final List<Glow> GLOWS = new ArrayList<Glow>();
    private static final List<Arc> ARCS = new ArrayList<Arc>();

    private Fx() {
    }

    static void clear() {
        BITS.clear();
        SPOTS.clear();
        GLOWS.clear();
        ARCS.clear();
    }

    // ---- the pieces

    static Bit mote(String picture) {
        Bit b = new Bit();
        b.picture = picture.equals("smoke_0") ? "smoke" : picture;
        if (BITS.size() < 3000) BITS.add(b);
        return b;
    }

    /** A solid cube that falls, bounces and lies a while. */
    static Bit chip(int rgb, double size) {
        Bit b = new Bit().colour(rgb).size(size, 0).air(22, .4).life(1.4 + R.nextFloat()).fade(.25).bounce();
        b.solid = true;
        b.turn = R.nextFloat() * 360;
        b.pitch = R.nextFloat() * 360;
        b.tumble = 300 + R.nextFloat() * 900;
        if (BITS.size() < 3000) BITS.add(b);
        return b;
    }

    static void mark(String picture, double x, double y, double z, double size, double grow, double turn, int rgb, double alpha, double glow, double life) {
        Spot s = new Spot();
        s.picture = picture;
        s.x = x;
        s.y = y;
        s.z = z;
        s.size = (float) size;
        s.grow = (float) grow;
        s.turn = (float) turn;
        s.red = (rgb >> 16 & 255) / 255f;
        s.green = (rgb >> 8 & 255) / 255f;
        s.blue = (rgb & 255) / 255f;
        s.alpha = (float) alpha;
        s.glow = (float) glow;
        s.life = (float) life;
        if (SPOTS.size() > 90) SPOTS.remove(0);
        SPOTS.add(s);
    }

    static void lamp(double x, double y, double z, int rgb, double bright, double reach, double life) {
        Glow g = new Glow();
        g.x = x;
        g.y = y;
        g.z = z;
        g.red = (rgb >> 16 & 255) / 255f * (float) bright;
        g.green = (rgb >> 8 & 255) / 255f * (float) bright;
        g.blue = (rgb & 255) / 255f * (float) bright;
        g.reach = (float) reach;
        g.life = (float) life;
        GLOWS.add(g);
    }

    /** jag: how far it strays, in blocks. 0 is a straight beam. */
    static void arc(double[] from, double[] to, double width, double jag, int rgb, double glow, double life) {
        Arc a = new Arc();
        a.from = from;
        a.to = to;
        a.width = (float) width;
        a.jag = (float) jag;
        a.red = (rgb >> 16 & 255) / 255f;
        a.green = (rgb >> 8 & 255) / 255f;
        a.blue = (rgb & 255) / 255f;
        a.glow = (float) glow;
        a.life = (float) life;
        a.seed = R.nextLong();
        ARCS.add(a);
    }

    static double spread(double much) {
        return (R.nextDouble() - R.nextDouble()) * much;
    }

    // ---- every frame

    static Vox cell(double x, double y, double z) {
        return Vox.of(Hoard.land().cell((int) Math.floor(x), (int) Math.floor(y), (int) Math.floor(z)));
    }

    static boolean solid(double x, double y, double z) {
        return cell(x, y, z).solid;
    }

    /** The top of whatever is under here, no more than so far down; or NaN. */
    static double ground(double x, double y, double z, int far) {
        int by = (int) Math.floor(y + .3);
        for (int i = 0; i <= far; i++) if (solid(x, by - i, z) && !solid(x, by - i + 1, z)) return by - i + 1;
        return Double.NaN;
    }

    static void step(float dt) {
        for (int i = BITS.size() - 1; i >= 0; i--) {
            Bit b = BITS.get(i);
            // What is only a blink is over in a blink, however long the blow holds the world.
            b.age += b.life <= .16f ? Math.max(dt, Feel.real) : dt;
            if (b.age < 0) continue;
            if (b.age >= b.life || b.size <= 0) {
                BITS.set(i, BITS.get(BITS.size() - 1));
                BITS.remove(BITS.size() - 1);
                continue;
            }
            b.size += b.grow * dt;
            if (b.lies) continue;
            b.vy -= b.fall * dt;
            if (b.drag > 0) {
                float k = (float) Math.exp(-b.drag * dt);
                b.vx *= k;
                b.vy *= k;
                b.vz *= k;
            }
            double nx = b.x + b.vx * dt, ny = b.y + b.vy * dt, nz = b.z + b.vz * dt;
            if (b.bounces && solid(nx, ny - b.size / 2, nz)) {
                if (!solid(b.x, ny - b.size / 2, b.z)) {
                    b.vx *= -.4f;
                    b.vz *= -.4f;
                    nx = b.x;
                    nz = b.z;
                } else {
                    ny = b.y;
                    b.vy *= -.38f;
                    b.vx *= .55f;
                    b.vz *= .55f;
                    b.tumble *= .5f;
                    if (Math.abs(b.vy) < 1.2f) {
                        ny = Math.floor(ny - b.size / 2 + .3) + b.size / 2;
                        b.lies = true;
                        b.pitch = Math.round(b.pitch / 90) * 90;
                    }
                }
            }
            b.x = nx;
            b.y = ny;
            b.z = nz;
            b.turn += (b.solid ? b.tumble * .3f : b.spin) * dt;
            b.pitch += b.tumble * dt;
        }
        for (int i = SPOTS.size() - 1; i >= 0; i--) {
            Spot s = SPOTS.get(i);
            s.size += s.grow * dt;
            s.grow *= (float) Math.exp(-dt * 5);
            if ((s.age += dt) >= s.life) SPOTS.remove(i);
        }
        for (int i = GLOWS.size() - 1; i >= 0; i--) if ((GLOWS.get(i).age += dt) >= GLOWS.get(i).life) GLOWS.remove(i);
        for (int i = ARCS.size() - 1; i >= 0; i--) if ((ARCS.get(i).age += dt) >= ARCS.get(i).life) ARCS.remove(i);
    }

    static void set(Stage s) {
        net.minecraft.client.entity.EntityPlayerSP p = net.minecraft.client.Minecraft.getMinecraft().thePlayer;
        for (Bit b : BITS) {
            if (b.age < 0) continue;
            if (b.film != null) b.picture = b.film[Math.min(b.film.length - 1, (int) (b.age / b.life * b.film.length))];
            float left = 1 - b.age / b.life, a = b.fade > 0 && left < b.fade ? left / b.fade : 1;
            if (b.solid && p != null) {
                // One that flies past our nose would be a wall for a frame: it is gone before it gets there.
                double dx = b.x - p.posX, dy = b.y - p.posY - p.getEyeHeight(), dz = b.z - p.posZ;
                a *= (float) Math.max(0, Math.min(1, (Math.sqrt(dx * dx + dy * dy + dz * dz) - .4) / .7));
                if (a <= 0) continue;
            }
            else if (b.size > .6f && (b.film != null || b.picture.startsWith("smoke"))) {
                // A cloud or a burst right before our eyes would be all there is to see: it thins out as we come into it.
                double dx = b.x - s.x, dy = b.y - s.y, dz = b.z - s.z;
                a *= (float) Math.max(0, Math.min(1, (Math.sqrt(dx * dx + dy * dy + dz * dz) / b.size - .3) / .6));
                if (a <= 0) continue;
            }
            if (b.solid) s.chips.add(new Stage.Chip(b.x, b.y, b.z, b.size * a, b.turn, b.pitch, 0, b.red, b.green, b.blue, b.glow));
            else s.motes.add(new Stage.Mote(b.picture, b.x, b.y, b.z, b.size, b.turn, b.red, b.green, b.blue, b.alpha * a, b.glow));
        }
        for (Spot b : SPOTS) {
            float left = 1 - b.age / b.life, a = b.alpha * Math.min(1, left * 3);
            s.marks.add(new Stage.Mark(b.picture, b.x, b.y, b.z, b.size, b.turn, b.red, b.green, b.blue, a, b.glow * Math.max(0, 1 - b.age * 2.2f)));
        }
        for (Glow g : GLOWS) {
            float left = 1 - g.age / g.life;
            left *= left;
            s.lamps.add(new Stage.Lamp(g.x, g.y, g.z, g.red * left, g.green * left, g.blue * left, g.reach * (.6f + .4f * left)));
        }
        for (Arc a : ARCS) lightning(s, a);
    }

    private static void lightning(Stage s, Arc a) {
        double dx = a.to[0] - a.from[0], dy = a.to[1] - a.from[1], dz = a.to[2] - a.from[2], l = Math.sqrt(dx * dx + dy * dy + dz * dz);
        int n = a.jag == 0 ? 2 : Math.max(4, Math.min(28, (int) (l * 2.2) + 2));
        // It jumps to a new path fifteen times a second.
        Random r = new Random(a.seed + (int) (a.age * 15));
        double[] at = new double[n * 3];
        float[] w = new float[n], al = new float[n], thin = new float[n];
        float left = 1 - a.age / a.life;
        for (int i = 0; i < n; i++) {
            double k = i / (n - 1.0), px = a.from[0] + dx * k - s.x, py = a.from[1] + dy * k - s.y, pz = a.from[2] + dz * k - s.z;
            // By our own hand it is a thread, or it would be all there is to see.
            float near = (float) Math.min(1, .12 + Math.sqrt(px * px + py * py + pz * pz) / 7);
            double j = i == 0 || i == n - 1 ? 0 : a.jag * near;
            at[i * 3] = a.from[0] + dx * k + (r.nextDouble() - .5) * j;
            at[i * 3 + 1] = a.from[1] + dy * k + (r.nextDouble() - .5) * j;
            at[i * 3 + 2] = a.from[2] + dz * k + (r.nextDouble() - .5) * j;
            w[i] = a.width * near * (.5f + .5f * left);
            thin[i] = w[i] * .35f;
            al[i] = Math.min(1, left * 1.6f);
        }
        s.ribbons.add(new Stage.Ribbon(at, w, al, a.red, a.green, a.blue, a.glow));
        s.ribbons.add(new Stage.Ribbon(at, thin, al, 1, 1, 1, a.glow + 1));
    }

    // ---- what a blow does, by what it met

    private static final int[][] STUFF = {{0x8E1B1B, 0x6B1216, 0xB02A22, 0x4A0D12}, {0xE8E0C8, 0xC9BC9A, 0x9A8C6E}, {0x9AA4B0, 0x6E7684, 0xC8D0D8}, {0x8A8580, 0x5F5B58, 0xA8A39A}, {0x8A6238, 0x5E4024, 0xB58A52}};

    private static int[] stuff(String of) {
        return STUFF["bone".equals(of) ? 1 : "armour".equals(of) ? 2 : "stone".equals(of) ? 3 : "wood".equals(of) ? 4 : 0];
    }

    /** Right where the blade met it. w is the way the blade was going; weight 0 to 1.5. */
    static void hit(double x, double y, double z, double wx, double wy, double wz, String of, float weight, boolean critical) {
        int[] c = stuff(of);
        boolean hard = "armour".equals(of) || "stone".equals(of);
        // A cross of light, there for a few frames.
        mote("star").at(x, y, z).size((critical ? .5 : .3) + .3 * weight, -1.5).turn(R.nextFloat() * 90, 0).colour(critical ? 0xFFE08A : 0xFFFFFF).glow(2, 1).life(.06 + .025 * weight).fade(0);
        mote("glow").at(x, y, z).size(.5 + .45 * weight, 3).colour(hard ? 0xFFC070 : 0xFFE6C8).glow(1.1, .35).life(.08);
        lamp(x, y, z, hard ? 0xFFB060 : 0xFFD8B0, .6 + .8 * weight, 3 + 2 * weight, .12);
        int n = (int) (7 + 11 * weight);
        for (int i = 0; i < n; i++) {
            double k = 2.4 + R.nextDouble() * (4 + 3 * weight);
            chip(c[R.nextInt(c.length)], R.nextInt(3) == 0 ? .125 : .0625).at(x + spread(.12), y + spread(.12), z + spread(.12)).going(wx * k + spread(2.2), wy * k * .6 + 1.4 + R.nextDouble() * 2.6, wz * k + spread(2.2));
        }
        n = hard ? (int) (10 + 10 * weight) : (int) (3 + 5 * weight);
        for (int i = 0; i < n; i++) {
            double k = 3 + R.nextDouble() * 7;
            mote("ember").at(x, y, z).going(wx * k + spread(5), wy * k + spread(4) + 1, wz * k + spread(5)).size(.1, -.12).air(14, 1.5).colour(i % 3 == 0 ? 0xFFF4C0 : 0xFFB040).glow(2, 1).life(.2 + R.nextDouble() * .25).bounce();
        }
    }

    /** Dust where a foot, a fall or a blow meets the ground. */
    static void dust(double x, double y, double z, double much, double push) {
        int n = (int) (4 + 9 * much);
        for (int i = 0; i < n; i++) {
            double a = R.nextDouble() * Math.PI * 2, k = push * (.5 + R.nextDouble());
            mote("smoke_" + R.nextInt(3)).at(x + Math.cos(a) * .2, y + .1, z + Math.sin(a) * .2).going(Math.cos(a) * k, .3 + R.nextDouble() * .8 * much, Math.sin(a) * k).size(.22 + .3 * much, .9 * much).air(-.3, 3.5).colour(0xBFA98C)
                    .glow(0, .5).turn(R.nextInt(4) * 90, spread(40)).life(.4 + R.nextDouble() * .5 * much).fade(.8);
        }
    }

    /** Bits of whatever the ground is made of. */
    static void crumbs(double x, double y, double z, int many, double up, double out) {
        int c = ground(cell(x, y - .2, z));
        for (int i = 0; i < many; i++) {
            double a = R.nextDouble() * Math.PI * 2, k = out * (.4 + R.nextDouble());
            chip(shade(c, .75 + R.nextDouble() * .5), R.nextInt(3) == 0 ? .19 : .1).at(x + Math.cos(a) * .3, y + .1, z + Math.sin(a) * .3).going(Math.cos(a) * k, up * (.5 + R.nextDouble() * .7), Math.sin(a) * k);
        }
    }

    /** Bits of a wall, out of the side that was struck. */
    static void splinter(net.minecraft.util.MovingObjectPosition m, int many, boolean sparks) {
        double x = m.hitVec.xCoord, y = m.hitVec.yCoord, z = m.hitVec.zCoord;
        net.minecraft.util.EnumFacing f = m.sideHit;
        int fx = f.getFrontOffsetX(), fy = f.getFrontOffsetY(), fz = f.getFrontOffsetZ(), c = ground(cell(m.getBlockPos().getX() + .5, m.getBlockPos().getY() + .5, m.getBlockPos().getZ() + .5));
        for (int i = 0; i < many; i++) chip(shade(c, .75 + R.nextDouble() * .5), R.nextInt(3) == 0 ? .11 : .06).at(x + fx * .06, y + fy * .06, z + fz * .06).going(fx * 2.6 + spread(2), fy * 2.6 + 1 + spread(1.6), fz * 2.6 + spread(2));
        for (int i = 0; i < 3; i++) mote("smoke_" + i).at(x + fx * .1, y + fy * .1, z + fz * .1).going(fx + spread(.5), .5 + fy, fz + spread(.5)).size(.16, .8).air(-.2, 3).colour(shade(c, 1.4)).glow(0, .5).life(.45).fade(.8);
        // Only stone strikes sparks.
        if (sparks && c == 0x77726C) for (int i = 0; i < many; i++) mote("ember").at(x + fx * .06, y + fy * .06, z + fz * .06).going(fx * 4 + spread(4), fy * 4 + spread(3) + 1, fz * 4 + spread(4)).size(.09, -.1).air(14, 1).colour(0xFFC860).glow(2.2, 1).life(.2 + R.nextDouble() * .2).bounce();
    }

    static int shade(int rgb, double by) {
        int r = (int) Math.min(255, (rgb >> 16 & 255) * by), g = (int) Math.min(255, (rgb >> 8 & 255) * by), b = (int) Math.min(255, (rgb & 255) * by);
        return r << 16 | g << 8 | b;
    }

    /** What colour its crumbs are, near enough, by its name. */
    static int ground(Vox v) {
        String n = v.toString().toLowerCase(java.util.Locale.ROOT);
        if (n.contains("grass") || n.contains("moss")) return 0x6B5A34;
        if (n.contains("snow") || n.contains("ice")) return 0xDCE6F2;
        if (n.contains("sand")) return 0xC8B083;
        if (n.contains("plank") || n.contains("oak") || n.contains("wood") || n.contains("beam")) return 0x7A5532;
        if (n.contains("dirt") || n.contains("path") || n.contains("mud") || n.contains("leaf")) return 0x5E4630;
        return 0x77726C;
    }

    /** Steel on steel, or on a shield. */
    static void clash(double x, double y, double z, double wx, double wz, boolean perfect) {
        mote("star").at(x, y, z).size(perfect ? 1.9 : .8, -3).turn(R.nextFloat() * 90, 0).colour(0xFFF2D0).glow(perfect ? 3 : 2, 1).life(perfect ? .13 : .08).fade(0);
        mote("ring").at(x, y, z).size(.3, perfect ? 11 : 5).colour(0xFFE3A8).glow(1.6, perfect ? .9 : .4).life(perfect ? .2 : .12);
        lamp(x, y, z, 0xFFC878, perfect ? 2.6 : 1, perfect ? 8 : 4, perfect ? .3 : .15);
        int n = perfect ? 42 : 14;
        for (int i = 0; i < n; i++) {
            double k = 2 + R.nextDouble() * (perfect ? 9 : 5);
            mote("ember").at(x, y, z).going(-wx * k * .6 + spread(6), spread(5) + 2, -wz * k * .6 + spread(6)).size(.11, -.1).air(16, 1).colour(i % 3 == 0 ? 0xFFFFE0 : 0xFFA830).glow(2.4, 1).life(.25 + R.nextDouble() * .4).bounce();
        }
    }
}
