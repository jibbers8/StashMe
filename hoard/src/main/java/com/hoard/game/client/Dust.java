package com.hoard.game.client;

import com.hoard.engine.gl.Stage;
import com.hoard.engine.land.Vox;
import com.hoard.game.Hoard;
import com.hoard.game.foe.Ways;

import net.minecraft.client.Minecraft;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** What is thrown up by those who are not us: dust under heavy feet, crumbs, embers, and pictures left on the ground for a while. */
final class Dust {
    private static final class Bit {
        String picture;
        boolean chip;
        double x, y, z, vx, vy, vz;
        float size, grow, turn, spin, tip, red, green, blue, alpha, glow, drop, drag, age, life;
    }

    private static final class Stain {
        String picture;
        double x, y, z;
        float size, turn, red, green, blue, alpha, glow, age, life;
    }

    static final Random R = new Random();
    private static final List<Bit> BITS = new ArrayList<Bit>();
    private static final List<Stain> STAINS = new ArrayList<Stain>();
    private static final int MOST = 1400;

    private Dust() {
    }

    static void clear() {
        BITS.clear();
        STAINS.clear();
    }

    static double off(double much) {
        return (R.nextDouble() - .5) * 2 * much;
    }

    /** A picture that drifts. drop: blocks a second each second downwards; drag: how much of its speed it loses in a second. */
    static void mote(String picture, double x, double y, double z, double vx, double vy, double vz, double size, double grow, int colour, double alpha, double glow, double drop, double drag, double life) {
        if (BITS.size() > MOST) return;
        Bit b = add(x, y, z, vx, vy, vz, size, colour, glow, drop, drag, life);
        b.picture = picture;
        b.grow = (float) grow;
        b.alpha = (float) alpha;
        b.spin = (float) off(60);
    }

    /** A little solid cube that falls and bounces. */
    static void chip(double x, double y, double z, double vx, double vy, double vz, double size, int colour, double glow, double life) {
        if (BITS.size() > MOST) return;
        Bit b = add(x, y, z, vx, vy, vz, size, colour, glow, 20, .3, life);
        b.chip = true;
        b.spin = (float) off(700);
        b.tip = (float) off(500);
    }

    private static Bit add(double x, double y, double z, double vx, double vy, double vz, double size, int colour, double glow, double drop, double drag, double life) {
        Bit b = new Bit();
        b.x = x;
        b.y = y;
        b.z = z;
        b.vx = vx;
        b.vy = vy;
        b.vz = vz;
        b.size = (float) size;
        b.red = (colour >> 16 & 255) / 255f;
        b.green = (colour >> 8 & 255) / 255f;
        b.blue = (colour & 255) / 255f;
        b.glow = (float) glow;
        b.drop = (float) drop;
        b.drag = (float) drag;
        b.life = (float) (life * (.75 + R.nextDouble() * .5));
        b.turn = R.nextInt(4) * 90;
        BITS.add(b);
        return b;
    }

    static void stain(String picture, double x, double y, double z, double size, int colour, double alpha, double glow, double life) {
        if (STAINS.size() > 60) STAINS.remove(0);
        Stain s = new Stain();
        s.picture = picture;
        s.x = x;
        s.y = y;
        s.z = z;
        s.size = (float) size;
        s.turn = R.nextInt(360);
        s.red = (colour >> 16 & 255) / 255f;
        s.green = (colour >> 8 & 255) / 255f;
        s.blue = (colour & 255) / 255f;
        s.alpha = (float) alpha;
        s.glow = (float) glow;
        s.life = (float) life;
        STAINS.add(s);
    }

    /** What the ground here is made of, to throw about: a colour. */
    static int ground(double x, double y, double z) {
        String n = Vox.of(Hoard.land().cell((int) Math.floor(x), (int) Math.floor(y - .3), (int) Math.floor(z))).name();
        if (n.contains("SNOW") || n.contains("ICE")) return 0xDDE8F4;
        if (n.contains("SAND")) return 0xC8AE7E;
        for (String s : new String[]{"GRASS", "DIRT", "PATH", "MUD", "LEAF", "MOSS", "LITTER", "ROAD", "HEATH"}) if (n.contains(s)) return 0x6E5238;
        if (n.contains("PLANK") || n.contains("WOOD")) return 0x7A5636;
        return 0x827A78;
    }

    /** A puff at somebody's feet. */
    static void puff(double x, double y, double z, double much, int colour) {
        for (int i = 0; i < 3 + much * 5; i++) {
            double a = R.nextDouble() * Math.PI * 2, v = 1 + R.nextDouble() * 1.6 * much;
            mote("smoke", x + Math.cos(a) * .3 * much, y + .1, z + Math.sin(a) * .3 * much, Math.cos(a) * v, .3 + R.nextDouble() * .7, Math.sin(a) * v, .35 + .3 * much, .8, colour, .45, 0, -.3, .9, .7);
        }
    }

    /** Goes on by this many seconds, and shows them all. */
    static void set(Stage s, float dt) {
        World w = Minecraft.getMinecraft().theWorld;
        for (int i = BITS.size() - 1; i >= 0; i--) {
            Bit b = BITS.get(i);
            b.age += dt;
            if (b.age >= b.life) {
                BITS.set(i, BITS.get(BITS.size() - 1));
                BITS.remove(BITS.size() - 1);
                continue;
            }
            double hold = Math.pow(1 - b.drag, dt);
            b.vx *= hold;
            b.vz *= hold;
            b.vy = b.vy * (b.chip ? 1 : hold) - b.drop * dt;
            b.x += b.vx * dt;
            b.z += b.vz * dt;
            double y = b.y + b.vy * dt;
            if (b.chip && Ways.solid(w, b.x, y, b.z)) {
                b.vy = b.vy < -1.5 ? b.vy * -.35 : 0;
                b.vx *= .55;
                b.vz *= .55;
                b.spin *= .4;
                b.tip *= .3;
            } else b.y = y;
            b.turn += b.spin * dt;
            float left = 1 - b.age / b.life;
            if (b.chip) s.chips.add(new Stage.Chip(b.x, b.y + b.size / 2, b.z, b.size * Math.min(1, left * 4), b.turn, b.tip * b.age, b.turn * .6f, b.red, b.green, b.blue, b.glow * left));
            else s.motes.add(new Stage.Mote(b.picture, b.x, b.y, b.z, b.size + b.grow * b.age, b.turn, b.red, b.green, b.blue, b.alpha * Math.min(1, left * 2.2f), b.glow));
        }
        for (int i = STAINS.size() - 1; i >= 0; i--) {
            Stain t = STAINS.get(i);
            t.age += dt;
            if (t.age >= t.life) {
                STAINS.remove(i);
                continue;
            }
            float left = 1 - t.age / t.life;
            s.marks.add(new Stage.Mark(t.picture, t.x, t.y, t.z, t.size * Math.min(1, .5f + t.age * 6), t.turn, t.red, t.green, t.blue, t.alpha * Math.min(1, left * 3), t.glow * left * left));
        }
    }
}
