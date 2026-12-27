package com.riftfall.client.living;

import com.riftfall.block.BlockLiving;
import com.riftfall.core.Prop;

import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.BlockPos;
import net.minecraft.world.EnumSkyBlock;
import net.minecraft.world.World;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static com.riftfall.client.living.Flora.*;
import static com.riftfall.client.living.Geo.*;

/** Something in the city that notices you. Its pieces are made once and shared; where each of them is gets worked out every frame. */
abstract class Actor {
    private static final Map<String, Buffer> PIECES = new HashMap<String, Buffer>();
    final Prop p;
    final double x, y, z;
    final Random rand;
    /** Where it looks, relative to the way it was put, and how much it cares: 0 for not at all. */
    float yaw, pitch, lastYaw, lastPitch, care, lastCare;
    int age;
    float block, sky = 1, sun = 1;

    Actor(Prop p, double x, double y, double z) {
        this.p = p;
        this.x = x;
        this.y = y;
        this.z = z;
        rand = new Random(p.seed);
        age = rand.nextInt(400);
    }

    static Actor of(Prop p, double x, double y, double z) {
        switch (p.sort) {
            case SUN_TREE: return new SunTree(p, x, y, z);
            case LAMP: return new Lamp(p, x, y, z);
            case FLYTRAP: return new Flytrap(p, x, y, z);
            case SHUTTER: return new Shutter(p, x, y, z);
            case COROLLA: return new Corolla(p, x, y, z);
            default: return new Valve(p, x, y, z);
        }
    }

    static void forget() {
        for (Buffer b : PIECES.values()) b.free();
        PIECES.clear();
    }

    /** One piece of a model, made the first time it is wanted. */
    interface Maker {
        void make(Geo g, Random q);
    }

    static Buffer piece(String name, Maker m) {
        Buffer b = PIECES.get(name);
        if (b == null) {
            Geo g = new Geo();
            m.make(g, new Random(name.hashCode()));
            PIECES.put(name, b = g.upload());
        }
        return b;
    }

    double radius() {
        return 4;
    }

    void tick(World w) {
        lastYaw = yaw;
        lastPitch = pitch;
        lastCare = care;
        if (age++ % 30 == 0) feel(w);
    }

    private void feel(World w) {
        BlockPos at = new BlockPos(x, y + 1.2, z);
        block = w.getLightFor(EnumSkyBlock.BLOCK, at) / 15f;
        sky = w.getLightFor(EnumSkyBlock.SKY, at) / 15f;
        float[] s = Living.INSTANCE.theme().sunWay;
        float left = 0;
        for (int k = 0; k < 3; k++) {
            float ray = 1;
            for (float t = .8f; t < 26 && ray > 0; t += .6f) {
                Block b = w.getBlockState(new BlockPos(x + s[0] * t, y + .6 + k * 1.3 + s[1] * t, z + s[2] * t)).getBlock();
                if (b instanceof BlockLiving) ray = 0;
            }
            left += ray / 3;
        }
        sun = left;
    }

    static float mix(float a, float b, float t) {
        return a + (b - a) * t;
    }

    /** Turns towards something, not quite at once. */
    void watch(double tx, double ty, double tz, double eye, float speed) {
        double dx = tx - x, dz = tz - z, dy = ty - y - eye;
        float want = (float) (Math.atan2(dx, dz) + Math.toRadians(p.yaw)), up = (float) Math.atan2(dy, Math.sqrt(dx * dx + dz * dz));
        turn(want, up, speed);
    }

    void turn(float want, float up, float speed) {
        float d = want - yaw;
        while (d > Math.PI) d -= Math.PI * 2;
        while (d < -Math.PI) d += Math.PI * 2;
        yaw += d * speed;
        if (yaw > Math.PI) {
            yaw -= Math.PI * 2;
            lastYaw -= Math.PI * 2;
        } else if (yaw < -Math.PI) {
            yaw += Math.PI * 2;
            lastYaw += Math.PI * 2;
        }
        pitch += (up - pitch) * speed;
    }

    static double near(Entity e, double x, double y, double z) {
        double a = e.posX - x, b = e.posY + e.height / 2 - y, c = e.posZ - z;
        return Math.sqrt(a * a + b * b + c * c);
    }

    abstract void draw(Living.Pen pen, Place at, float t, float now);

    // ----

    /** Turns its leaves to the sun, until somebody more interesting walks by. */
    static final class SunTree extends Actor {
        SunTree(Prop p, double x, double y, double z) {
            super(p, x, y, z);
            yaw = (float) (Math.atan2(Living.INSTANCE.theme().sunWay[0], Living.INSTANCE.theme().sunWay[2]) + Math.toRadians(p.yaw));
        }

        @Override
        double radius() {
            return 7;
        }

        @Override
        void tick(World w) {
            super.tick(w);
            Entity me = Minecraft.getMinecraft().thePlayer;
            boolean seen = me != null && near(me, x, y + 2, z) < 9;
            care += ((seen ? 1 : 0) - care) * .06f;
            float[] s = Living.INSTANCE.theme().sunWay;
            if (seen) watch(me.posX, me.posY + 1.5, me.posZ, 5.2 * p.size, .045f);
            else turn((float) (Math.atan2(s[0], s[2]) + Math.toRadians(p.yaw)), .75f, .02f);
        }

        private static final Maker TRUNK = new Maker() {
            @Override
            public void make(Geo g, Random q) {
                for (int i = 0; i < 5; i++) {
                    double a = i * 1.257, c = Math.cos(a), s = Math.sin(a);
                    g.skin(i % 2 == 0 ? BARK : CABLE, i % 2 == 0 ? 0xE6D6B4 : 0xFFFFFF);
                    g.tube(Geo.curve(18, new double[]{c * 1.15, -.35, s * 1.15, .10}, new double[]{c * .66, .04, s * .66, .20}, new double[]{c * .30, .9, s * .30, .24},
                            new double[]{Math.cos(a + 1.1) * .24, 2.4, Math.sin(a + 1.1) * .24, .19}, new double[]{Math.cos(a + 2.2) * .17, 3.8, Math.sin(a + 2.2) * .17, .14}, new double[]{Math.cos(a + 3) * .07, 5.0, Math.sin(a + 3) * .07, .11}), 8);
                }
                for (double h = 1.5; h < 4.6; h += 1.45) {
                    g.push();
                    g.at().move(0, h, 0);
                    double k = .47 - h * .045;
                    g.skin(COPPER, 0xB4A494).lathe(new double[][]{{k, -.12}, {k + .05, -.09}, {k + .05, .09}, {k, .12}}, 12);
                    g.pop();
                }
                for (int i = 0; i < 12; i++) {
                    double h = .8 + i * .33, a = i * 2.4;
                    g.push();
                    g.at().move(Math.cos(a) * .28, h, Math.sin(a) * .28).y(Math.PI / 2 - a).x(-.4);
                    g.skin(LEAF, green(q)).bend(0, .1).leaf(.5 + q.nextDouble() * .3, .32, HEART, 4, 1.2, .2);
                    g.pop();
                }
            }
        };
        /** Faces +z. */
        private static final Maker HUB = new Maker() {
            @Override
            public void make(Geo g, Random q) {
                g.push();
                g.at().x(Math.PI / 2);
                g.skin(CERAMIC, 0xA49C8E).lathe(new double[][]{{.12, -.55}, {.34, -.42}, {.50, -.12}, {.52, .06}, {.44, .16}}, 14);
                g.skin(COPPER, 0xB4A494).lathe(new double[][]{{.44, .14}, {.48, .20}, {.42, .27}, {.34, .24}}, 14);
                g.pop();
            }
        };
        private static final Maker EYE_ = new Maker() {
            @Override
            public void make(Geo g, Random q) {
                g.push();
                g.at().move(0, 0, .14);
                eyeball(g, .34, .55);
                g.pop();
            }
        };
        private static final Maker LEAF_ = new Maker() {
            @Override
            public void make(Geo g, Random q) {
                g.skin(SOLAR, 0xA8ACA8).leaf(2.5, 1.35, OVAL, 8, .35, .14);
                g.at().move(0, -.035, 0);
                g.skin(COPPER, 0xB4A494).tube(new double[][]{{0, 0, .0, .07}, {0, -.03, .8, .05}, {0, -.12, 1.6, .035}, {0, -.28, 2.2, .02}}, 5);
            }
        };

        @Override
        void draw(Living.Pen pen, Place at, float t, float now) {
            pen.draw(piece("tree", TRUNK), at);
            float c = mix(lastCare, care, t), sway = (float) Math.sin(now * .021 + p.seed) * .05f;
            Place head = pen.copy(at).move(0, 5.0, 0).y(mix(lastYaw, yaw, t) + sway).x(-mix(lastPitch, pitch, t) + sway).move(0, 0, .25);
            pen.draw(piece("tree.hub", HUB), head);
            pen.draw(piece("tree.eye", EYE_), pen.copy(head).scale(1, 1, .25 + .75 * Math.min(1, c * 1.3)));
            Buffer l = piece("tree.leaf", LEAF_);
            // The leaves lie open to the sun, and fold forward round whatever it is looking at.
            for (int i = 0; i < 13; i++) {
                // It has seen better days, and more petals.
                if (i == 3 || i == 6 || i == 11) continue;
                boolean in = i >= 8;
                double a = in ? (i - 8) * 1.2566 + .3 : i * .7854, fold = (in ? .55 : .16) + c * (in ? .25 : .42) + Math.sin(now * .04 + i * 1.7) * .035;
                pen.draw(l, pen.copy(head).z(a).move(0, .42, in ? .1 : 0).x(-Math.PI / 2).x(fold).scale(in ? .62 : 1));
            }
        }
    }

    /** An eye looking along +z. */
    static void eyeball(Geo g, double r, double glow) {
        int rows = 6, sides = 14;
        g.skin(EYE, 0xFFFFFF).glow(glow);
        int first = g.points;
        for (int i = 0; i <= rows; i++) {
            double a = i * .27, k = Math.sin(a) * r, z = Math.cos(a) * r;
            for (int s = 0; s <= sides; s++) {
                double b = Math.PI * 2 * s / sides, x = Math.cos(b), y = Math.sin(b);
                g.point(x * k, y * k, z, x * k, y * k, z, .5 + x * i / rows * .5, .5 - y * i / rows * .5, 0);
            }
        }
        for (int i = 0; i < rows; i++) for (int s = 0; s < sides; s++) {
            int a = first + i * (sides + 1) + s, b = a + sides + 1;
            g.quad(a, b, b + 1, a + 1);
        }
    }

    /** Hangs over the pool like a chandelier, mouth down, and feeds it. */
    static final class Corolla extends Actor {
        Corolla(Prop p, double x, double y, double z) {
            super(p, x, y, z);
        }

        @Override
        double radius() {
            return 6;
        }

        @Override
        void tick(World w) {
            super.tick(w);
            Entity me = Minecraft.getMinecraft().thePlayer;
            care += ((me != null && Math.hypot(me.posX - x, me.posZ - z) < 6 ? 1 : 0) - care) * .05f;
        }

        private static final Maker CROWN = new Maker() {
            @Override
            public void make(Geo g, Random q) {
                g.skin(CERAMIC, 0x9C9486).lathe(new double[][]{{.10, 2.6}, {.34, 2.3}, {.42, 1.9}, {.86, 1.55}, {1.32, 1.0}, {1.42, .55}, {1.20, .2}}, 20);
                g.skin(COPPER, 0xB4A494).lathe(new double[][]{{1.40, .62}, {1.56, .56}, {1.56, .40}, {1.36, .30}}, 20);
                g.lathe(new double[][]{{.42, 2.02}, {.54, 1.95}, {.54, 1.84}, {.40, 1.78}}, 14);
                for (int i = 0; i < 9; i++) {
                    double a = i * .698, c = Math.cos(a), s = Math.sin(a);
                    g.skin(i % 3 == 0 ? CABLE : BARK, i % 3 == 0 ? 0xFFFFFF : 0xC8B48C);
                    g.tube(Geo.curve(12, new double[]{c * .2, 3.2, s * .2, .08}, new double[]{c * .55, 2.2, s * .55, .11}, new double[]{Math.cos(a + .4) * 1.2, 1.35, Math.sin(a + .4) * 1.2, .12}, new double[]{Math.cos(a + .7) * 1.52, .5, Math.sin(a + .7) * 1.52, .08}, new double[]{Math.cos(a + .8) * 1.3, -.4, Math.sin(a + .8) * 1.3, .02}), 6);
                }
                for (int i = 0; i < 14; i++) {
                    double a = i * 2.4, h = .9 + (i % 5) * .32;
                    g.push();
                    g.at().move(Math.cos(a) * (1.5 - h * .4), h, Math.sin(a) * (1.5 - h * .4)).y(Math.PI / 2 - a).x(.2);
                    g.skin(LEAF, green(q)).bend(0, .1).leaf(.7 + q.nextDouble() * .7, .4, OVAL, 5, 1.5, .2);
                    g.pop();
                }
                // What it feeds with.
                for (int i = 0; i < 11; i++) {
                    double a = i * 2.399, r = .25 + (i % 4) * .22, l = 1.6 + (i * 7 % 5) * .55;
                    g.skin(HONEY, 0xB89868).glow(.15).bend(0, .06).tube(new double[][]{{Math.cos(a) * r, .4, Math.sin(a) * r, .035}, {Math.cos(a) * r * 1.3, -l * .5, Math.sin(a) * r * 1.3, .028}, {Math.cos(a) * r * 1.5, -l, Math.sin(a) * r * 1.5, .02}}, 5);
                    g.push();
                    g.at().move(Math.cos(a) * r * 1.5, -l - .1, Math.sin(a) * r * 1.5);
                    g.skin(GLOW, 0xD0A868).glow(.45).bend(.06, .06).ball(.10, .16, .10, 8);
                    g.pop();
                    g.bend(0, 0);
                }
            }
        };
        private static final Maker HEART = new Maker() {
            @Override
            public void make(Geo g, Random q) {
                g.skin(HONEY, 0xC09050).glow(.26).ball(.88, 1.0, .88, 16);
                for (int i = 0; i < 8; i++) {
                    double a = i * .7854, c = Math.cos(a), s = Math.sin(a);
                    g.skin(COPPER, 0xB4A494).tube(Geo.curve(10, new double[]{c * .5, .9, s * .5, .05}, new double[]{c * .95, .3, s * .95, .05}, new double[]{c * .92, -.4, s * .92, .04}, new double[]{c * .2, -1.05, s * .2, .02}), 5);
                }
            }
        };
        private static final Maker PETAL_ = new Maker() {
            @Override
            public void make(Geo g, Random q) {
                g.skin(FLESH, 0x9C7468).bend(0, .05).leaf(3.5, 1.55, OVAL, 12, -.9, .30);
                g.skin(FLESH, 0x8C6054).tube(new double[][]{{0, -.03, 0, .10}, {0, .10, 1.2, .07}, {0, .62, 2.3, .04}, {0, 1.35, 3.1, .015}}, 6);
                g.at().move(0, .05, 0);
                g.skin(SOLAR, 0xA8ACA8).leaf(3.4, 1.4, OVAL, 10, -.9, .22);
            }
        };

        @Override
        void draw(Living.Pen pen, Place at, float t, float now) {
            float c = mix(lastCare, care, t), b = (float) Math.sin(now * .0475);
            pen.draw(piece("corolla", CROWN), at);
            pen.glow(.85f + .15f * b);
            pen.draw(piece("corolla.heart", HEART), pen.copy(at).move(0, -.1, 0).scale(1 + b * .04, 1 - b * .03, 1 + b * .04));
            pen.glow(1);
            Buffer l = piece("corolla.petal", PETAL_);
            for (int i = 0; i < 14; i++) {
                // It has seen better days, and more petals.
                if (i == 3 || i == 6 || i == 11) continue;
                boolean in = i >= 8;
                double a = in ? (i - 8) * 1.0472 + .2 : i * .7854, open = (in ? 1.10 : .66 + (i * 7 % 5) * .09) + b * .07 - c * .22 + Math.sin(now * .03 + i * 2.1) * .03;
                pen.draw(l, pen.copy(at).y(a).move(0, .35, in ? .85 : 1.2).x(open).scale(in ? .72 : 1.05));
            }
        }
    }

    /** A street lamp that has come into flower, and leans over to see who is there. */
    static final class Lamp extends Actor {
        Lamp(Prop p, double x, double y, double z) {
            super(p, x, y, z);
        }

        @Override
        void tick(World w) {
            super.tick(w);
            Entity me = Minecraft.getMinecraft().thePlayer;
            boolean seen = me != null && near(me, x, y + 1.5, z) < 7.5;
            care += ((seen ? 1 : 0) - care) * .09f;
            if (seen) watch(me.posX, me.posY + 1.2, me.posZ, 3.2 * p.size, .10f);
            else turn((float) Math.sin(age * .011 + p.seed) * .6f, -.9f, .04f);
        }

        private static final Maker POST = new Maker() {
            @Override
            public void make(Geo g, Random q) {
                g.skin(CERAMIC, 0xA49C8E).lathe(new double[][]{{.34, 0}, {.36, .08}, {.24, .20}, {.15, .5}, {.13, 1.25}, {.10, 1.32}}, 12);
                g.skin(COPPER, 0xB4A494).lathe(new double[][]{{.15, 1.24}, {.17, 1.30}, {.13, 1.40}, {.09, 1.42}}, 12);
                double[][] v = new double[30][];
                for (int i = 0; i < 30; i++) v[i] = new double[]{Math.cos(i * .55) * (.36 - i * .006), i * .062, Math.sin(i * .55) * (.36 - i * .006), .03};
                g.skin(STEM, 0x86B050).tube(v, 5);
                for (int i = 3; i < 28; i += 3) {
                    g.push();
                    g.at().move(v[i][0], v[i][1], v[i][2]).y(Math.PI / 2 - i * .55).x(-.3);
                    g.skin(LEAF, green(q)).leaf(.32, .24, HEART, 3, .9, .15);
                    g.pop();
                }
            }
        };
        private static final Maker NECK = new Maker() {
            @Override
            public void make(Geo g, Random q) {
                g.skin(STEM, 0x9CC060).tube(new double[][]{{0, 0, 0, .085}, {0, .22, 0, .075}, {0, .46, 0, .07}}, 7);
            }
        };
        private static final Maker HEAD = new Maker() {
            @Override
            public void make(Geo g, Random q) {
                for (int i = 0; i < 6; i++) {
                    g.push();
                    g.at().z(i * 1.0472).x(-.62);
                    g.skin(PETAL, 0xB08860).glow(.03).leaf(.85, .46, OVAL, 8, -.95, .42);
                    g.pop();
                }
                g.skin(STEM, 0x7CA048).ball(.17, .17, .2, 8);
                g.push();
                g.at().move(0, 0, .30);
                g.skin(HONEY, 0xD8B078).glow(.5).ball(.13, .13, .24, 14);
                g.pop();
            }
        };

        @Override
        void draw(Living.Pen pen, Place at, float t, float now) {
            pen.draw(piece("lamp", POST), at);
            float c = mix(lastCare, care, t), yaw = mix(lastYaw, this.yaw, t), pitch = mix(lastPitch, this.pitch, t);
            if (p.dead) {
                c = 2.2f;
                yaw = p.seed;
                pitch = -.9f;
            }
            Place n = pen.copy(at).move(0, 1.38, 0).y(yaw);
            Buffer neck = piece("lamp.neck", NECK);
            for (int i = 0; i < 5; i++) {
                n.x((i < 2 ? -.06 : .22 + c * .10) + Math.sin(now * .05 + i * .9 + p.seed) * .035);
                pen.draw(neck, pen.copy(n).scale(1 - i * .07, 1, 1 - i * .07));
                n.move(0, .44, 0);
            }
            // Whatever the neck does, the face keeps looking.
            float bent = -.12f + 3 * (.22f + c * .10f);
            n.x(-bent).x(-pitch).move(0, 0, .12);
            pen.glow(p.dead ? 0 : .8f + .2f * (float) Math.sin(now * .13 + p.seed) + c * .25f);
            pen.draw(piece("lamp.head", HEAD), n);
            pen.glow(1);
        }
    }

    /** Rooted, patient, and not particular. */
    static final class Flytrap extends Actor {
        private float open = 1, lastOpen = 1;
        private int shut;
        private float reach, lastReach;

        Flytrap(Prop p, double x, double y, double z) {
            super(p, x, y, z);
        }

        @Override
        double radius() {
            return 5;
        }

        @Override
        void tick(World w) {
            super.tick(w);
            lastOpen = open;
            lastReach = reach;
            EntityLivingBase best = null;
            double least = 6.5 * p.size;
            List<Entity> all = w.loadedEntityList;
            for (int i = 0; i < all.size(); i++) {
                Entity e = all.get(i);
                if (!(e instanceof EntityLivingBase) || e.isDead || Math.abs(e.posX - x) > 8) continue;
                double d = near(e, x, y + 1, z);
                if (d < least) {
                    least = d;
                    best = (EntityLivingBase) e;
                }
            }
            care += ((best != null ? 1 : 0) - care) * .12f;
            if (best != null) watch(best.posX, best.posY + best.height * .6, best.posZ, 1.9 * p.size, shut > 0 ? .02f : .16f);
            else turn((float) Math.sin(age * .013 + p.seed) * .8f, (float) Math.sin(age * .021) * .2f + .15f, .05f);
            if (shut > 0) shut--;
            else if (best != null && least < 2.9 * p.size) {
                shut = 26;
                w.playSound(x, y + 1.5, z, "riftfall:snap", 1.1f, .8f + rand.nextFloat() * .25f, false);
            }
            boolean lunge = shut > 14;
            open += ((lunge ? 0 : best != null ? 1.18f : .8f) - open) * (lunge ? .75f : .11f);
            reach += ((lunge ? 1 : best != null ? -.18f : 0) - reach) * (lunge ? .6f : .12f);
        }

        private static final Maker BASE = new Maker() {
            @Override
            public void make(Geo g, Random q) {
                for (int i = 0; i < 9; i++) {
                    g.push();
                    g.at().y(i * .698 + q.nextDouble() * .3).x(-.35 - q.nextDouble() * .4);
                    g.skin(LEAF, i % 3 == 0 ? 0xA8C84C : 0x6CA03C).bend(0, .06).leaf(1.2 + q.nextDouble() * .5, .52, STRAP, 6, 1.3, .3);
                    g.pop();
                }
                g.skin(BARK, 0xC8D8A0).lathe(new double[][]{{.62, -.05}, {.46, .12}, {.30, .34}, {.24, .5}}, 10);
            }
        };
        private static final Maker NECK = new Maker() {
            @Override
            public void make(Geo g, Random q) {
                g.skin(STEM, 0xA4C850).tube(new double[][]{{0, -.05, 0, .19}, {0, .25, 0, .165}, {0, .55, 0, .18}}, 9);
                g.skin(COPPER, 0xB4A494).lathe(new double[][]{{.17, .20}, {.205, .23}, {.205, .30}, {.17, .33}}, 9);
                for (int s = -1; s <= 1; s += 2) {
                    g.push();
                    g.at().move(s * .16, .3, 0).y(s * 1.57).x(-.3);
                    g.skin(TOOTH, 0xFFF0D0).leaf(.22, .10, LANCE, 2, .3, .5);
                    g.pop();
                }
            }
        };

        /** One half of the mouth: hinged at the origin, reaching along +z, with its inside facing up. */
        static void jaw(Geo g, Random q) {
            int rows = 8, sides = 12;
            for (int side = 0; side < 2; side++) {
                g.skin(side == 0 ? GULLET : LEAF, side == 0 ? 0xFFFFFF : 0x8CB844).glow(side == 0 ? .16 : 0);
                int first = g.points;
                for (int i = 0; i <= rows; i++)
                    for (int s = 0; s <= sides; s++) {
                        double t = (double) i / rows, a = Math.PI * 2 * s / sides, dip = (1 - t * t) * .34, ox = Math.cos(a) * t * .74, oz = .74 + Math.sin(a) * t * .80;
                        double k = side == 0 ? 1 : 1.0, y = -dip * k - (side == 0 ? 0 : .05 + .05 * (1 - t));
                        double nx = -Math.cos(a) * t * .9, nz = -Math.sin(a) * t * .9;
                        g.point(ox, y, oz, side == 0 ? nx : -nx, side == 0 ? 1 : -1, side == 0 ? nz : -nz, side == 0 ? t : (Math.cos(a) * t + 1) / 2, side == 0 ? (double) s / sides : (1 - Math.sin(a) * t) / 2, 0);
                    }
                for (int i = 0; i < rows; i++) for (int s = 0; s < sides; s++) {
                    int a = first + i * (sides + 1) + s, b = a + sides + 1;
                    g.quad(a, b, b + 1, a + 1);
                }
            }
            double[][] lip = new double[25][];
            for (int i = 0; i <= 24; i++) {
                double a = Math.PI * 2 * i / 24;
                lip[i] = new double[]{Math.cos(a) * .74, -.02, .74 + Math.sin(a) * .80, .05};
            }
            g.skin(FLESH, 0xFF9080).tube(lip, 6);
            for (int i = 0; i < 17; i++) {
                double a = -.55 + i * (Math.PI + 1.1) / 16;
                g.push();
                g.at().move(Math.cos(a) * .76, 0, .74 + Math.sin(a) * .82).y(Math.PI / 2 - a).x(-1.0);
                g.skin(TOOTH, 0xFFF8E0).tube(new double[][]{{0, 0, 0, .05}, {0, .02, .20, .036}, {0, .09, .40, .008}}, 5);
                g.pop();
            }
            for (int i = 0; i < 3; i++) {
                double a = .5 + i * 2.1;
                g.push();
                g.at().move(Math.cos(a) * .26, -.29, .72 + Math.sin(a) * .26);
                g.skin(TOOTH, 0xFFD0A0).tube(new double[][]{{0, 0, 0, .025}, {.01, .14, 0, .004}}, 4);
                g.pop();
            }
        }

        private static final Maker JAW = new Maker() {
            @Override
            public void make(Geo g, Random q) {
                jaw(g, q);
            }
        };

        @Override
        void draw(Living.Pen pen, Place at, float t, float now) {
            pen.draw(piece("trap", BASE), at);
            float yaw = mix(lastYaw, this.yaw, t), pitch = mix(lastPitch, this.pitch, t), o = mix(lastOpen, open, t), far = mix(lastReach, reach, t);
            Place n = pen.copy(at).move(0, .42, 0).y(yaw);
            Buffer neck = piece("trap.neck", NECK);
            // An S that straightens when it strikes.
            float bent = 0;
            float[] s = {-.35f + far * .75f, -.18f + far * .55f, .30f + far * .10f, .42f - far * .22f};
            for (int i = 0; i < 4; i++) {
                float a = s[i] + (float) Math.sin(now * .045 + i * 1.1 + p.seed) * .06f * (1 - Math.abs(far));
                bent += a;
                n.x(a);
                pen.draw(neck, pen.copy(n).scale(1 - i * .06, 1 + Math.max(0, far) * .22, 1 - i * .06));
                n.move(0, .50 * (1 + Math.max(0, far) * .22), 0);
            }
            n.x(-bent - pitch).z(Math.sin(now * .03 + p.seed) * .10).move(0, 0, -.05);
            Buffer jaw = piece("trap.jaw", JAW);
            float gape = .06f + o * .62f + (float) Math.sin(now * .09 + p.seed) * .03f * o;
            pen.draw(jaw, pen.copy(n).x(gape));
            pen.draw(jaw, pen.copy(n).z(Math.PI).x(gape));
        }
    }

    /** A window that is an eye. The lids are the shutters. */
    static final class Shutter extends Actor {
        private int blink = 60;
        private float lid = 1, lastLid = 1;

        Shutter(Prop p, double x, double y, double z) {
            super(p, x, y, z);
        }

        @Override
        void tick(World w) {
            super.tick(w);
            lastLid = lid;
            Entity me = Minecraft.getMinecraft().thePlayer;
            double d = me == null ? 99 : near(me, x, y, z);
            boolean seen = d < 17;
            care += ((seen ? 1 : 0) - care) * .1f;
            if (seen) watch(me.posX, me.posY + 1.5, me.posZ, 0, .18f);
            yaw = Math.max(-.75f, Math.min(.75f, yaw));
            pitch = Math.max(-.6f, Math.min(.6f, pitch));
            if (--blink < 0) blink = 50 + rand.nextInt(150);
            boolean shut = blink < 5 || !seen && blink < 30;
            lid += ((shut ? 1 : seen ? .10f : .62f) - lid) * .42f;
        }

        private static final Maker FRAME = new Maker() {
            @Override
            public void make(Geo g, Random q) {
                g.push();
                g.at().scale(1.18, .86, 1);
                double[][] k = new double[29][], m = new double[29][];
                for (int i = 0; i <= 28; i++) {
                    double a = Math.PI * 2 * i / 28;
                    k[i] = new double[]{Math.cos(a) * .98, Math.sin(a) * .98, .06, .17};
                    m[i] = new double[]{Math.cos(a) * .84, Math.sin(a) * .84, .16, .055};
                }
                g.skin(CERAMIC, 0xA49C8E).tube(k, 9);
                g.skin(COPPER, 0xB4A494).tube(m, 7);
                g.pop();
            }
        };
        private static final Maker BALL = new Maker() {
            @Override
            public void make(Geo g, Random q) {
                eyeball(g, .92, .30);
            }
        };
        private static final Maker LID = new Maker() {
            @Override
            public void make(Geo g, Random q) {
                int rows = 5, sides = 16;
                for (int k = 0; k < 4; k++) {
                    g.skin(k % 2 == 0 ? CERAMIC : COPPER, 0xA49C8E);
                    int first = g.points;
                    double from = k * .39, to = from + .41, rr = .985 - k * .008;
                    for (int i = 0; i <= 2; i++)
                        for (int s = 0; s <= sides; s++) {
                            double a = Math.PI * s / sides, b = from + (to - from) * i / 2;
                            double px = Math.cos(a), in = Math.sin(a), py = Math.cos(b) * in, pz = Math.sin(b) * in;
                            g.point(px * rr, py * rr, pz * rr, px, py, pz, (double) s / sides, i / 2., 0);
                        }
                    for (int i = 0; i < 2; i++) for (int s = 0; s < sides; s++) {
                        int a = first + i * (sides + 1) + s, b = a + sides + 1;
                        g.quad(a, b, b + 1, a + 1);
                    }
                }
                // Lashes, or stamens.
                for (int i = 1; i < 10; i++) {
                    double a = Math.PI * i / 10, b = 1.57, px = Math.cos(a), in = Math.sin(a);
                    g.push();
                    g.at().move(px * .96, Math.cos(b) * in * .96, Math.sin(b) * in * .96).y(Math.atan2(px, in));
                    g.skin(STEM, 0x7CA048).tube(new double[][]{{0, 0, 0, .02}, {0, -.02, .14, .014}, {0, .06, .27, .006}}, 4);
                    g.pop();
                }
            }
        };

        @Override
        void draw(Living.Pen pen, Place at, float t, float now) {
            pen.draw(piece("shutter", FRAME), at);
            Place in = pen.copy(at).move(0, 0, -.42);
            pen.draw(piece("shutter.ball", BALL), pen.copy(in).y(mix(lastYaw, yaw, t)).x(-mix(lastPitch, pitch, t)));
            float l = mix(lastLid, lid, t);
            Buffer lid = piece("shutter.lid", LID);
            Place a = pen.copy(in).scale(1.16, 1, 1);
            pen.draw(lid, pen.copy(a).x(-1.15 * (1 - l)));
            pen.draw(lid, pen.copy(a).z(Math.PI).x(-.95 * (1 - l)));
        }
    }

    /** What closes a doorway: a ring of muscle and plate that draws shut while there is a fight. */
    static final class Valve extends Actor {
        private float shut, lastShut;

        Valve(Prop p, double x, double y, double z) {
            super(p, x, y, z);
        }

        @Override
        double radius() {
            return 5;
        }

        @Override
        void tick(World w) {
            super.tick(w);
            lastShut = shut;
            boolean closed = w.getBlockState(new BlockPos(x, y + 1, z)).getBlock() == net.minecraft.init.Blocks.barrier;
            shut += ((closed ? 1 : 0) - shut) * (closed ? .20f : .10f);
        }

        /** Lies along +y with its root at the origin and curves over towards +x as it goes. */
        private static final Maker PETAL_ = new Maker() {
            @Override
            public void make(Geo g, Random q) {
                g.push();
                g.at().x(-Math.PI / 2);
                g.skin(FLESH, 0xE8907C).glow(.10).leaf(3.7, 1.9, LANCE, 10, .0, .10);
                g.at().move(0, .16, -.1);
                g.skin(CERAMIC, 0xFFF4E4).leaf(2.6, 1.25, LANCE, 9, .0, .22);
                g.at().move(0, .10, 0);
                g.skin(COPPER, 0xB4A494).tube(new double[][]{{0, 0, 0, .10}, {0, 0, 1.2, .08}, {0, -.05, 2.5, .03}}, 6);
                g.pop();
                for (int i = 0; i < 7; i++) {
                    g.push();
                    g.at().move((i % 2 == 0 ? 1 : -1) * (.62 - Math.abs(i - 2) * .08), .6 + i * .42, .05).z(i % 2 == 0 ? -1.0 : 1.0);
                    g.skin(TOOTH, 0xFFF4D8).tube(new double[][]{{0, 0, 0, .05}, {0, .16, 0, .035}, {0, .32, .04, .006}}, 5);
                    g.pop();
                }
            }
        };

        @Override
        void draw(Living.Pen pen, Place at, float t, float now) {
            float s = mix(lastShut, shut, t), e = s * s * (3 - 2 * s), breathe = (float) Math.sin(now * .07 + p.seed) * .03f;
            Buffer b = piece("valve", PETAL_);
            for (int i = 0; i < 10; i++) {
                double a = i * .62832;
                // Rolled back into the wall when open, crossed over the middle when shut.
                pen.draw(b, pen.copy(at).move(0, 1.9, (i % 2) * .10 - .05).z(a).move(0, 3.75 - .1 * (i % 2), 0).z(Math.PI + .42 * e + breathe * e).x((1 - e) * 1.5).scale(1, .22 + .78 * e, 1));
            }
        }
    }
}
