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
    float block, sky = 1;
    /** How far down the stream it stands: when the beat gets here. */
    float along;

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
            case FAN: return new Fan(p, x, y, z);
            case SCALES: return new Scales(p, x, y, z);
            case DRINKER: case STOPCOCK: case GREETER: case HANDSET: case TANNOY: case PEEPER: case DAISY: return Tank.of(p, x, y, z);
            case HEART: return new Timber.Heart(p, x, y, z);
            case CABBAGE: return new Crops.Cabbage(p, x, y, z);
            case GOURD: return new Crops.Gourd(p, x, y, z);
            case SCARECROW: return new Crops.Scarecrow(p, x, y, z);
            case GRAFTER: return new Repairs.Grafter(p, x, y, z);
            case LOOKER: return new Repairs.Looker(p, x, y, z);
            case HAMMOCK: return new Repairs.Hammock(p, x, y, z);
            case AWNING: case WATCHER: case CLOCK: return Street.of(p, x, y, z);
            case PANEL: case PILE: return Sunward.of(p, x, y, z);
            case CAROUSEL: case TILL: case HATCH: return Stores.of(p, x, y, z);
            case FIXTURE: return Shift.of(p, x, y, z);
            case WAY_DOWN: return new Green.Reveal(p, x, y, z);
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

    /** How high up it is lit from. */
    double chest() {
        return 1.2;
    }

    /** How far in front of it that is. What hangs on a wall is otherwise lit by the inside of the wall. */
    double ahead() {
        return 0;
    }

    private void feel(World w) {
        double a = Math.toRadians(p.yaw), o = ahead();
        BlockPos at = new BlockPos(x - Math.sin(a) * o, y + chest(), z + Math.cos(a) * o);
        block = w.getLightFor(EnumSkyBlock.BLOCK, at) / 15f;
        sky = w.getLightFor(EnumSkyBlock.SKY, at) / 15f;
    }

    /** Adds whatever light it gives that comes and goes: x, y, z and width of each. */
    void shine(List<double[]> glows) {}

    /** 1 as the beat goes by, and fading. */
    float beat() {
        return Living.INSTANCE.pulsed(along);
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

    /** Whatever of it is drawn the game's own way and not the city's, after the rest. Relative to the eye. */
    void solid(double dx, double dy, double dz, float t, float now) {}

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
            if (p.dead) turn(yaw, -1.1f, .02f);
            else if (seen) watch(me.posX, me.posY + 1.5, me.posZ, 5.2 * p.size, .045f);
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
                eyeball(g);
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
            float c = mix(lastCare, care, t), hit = p.dead ? 0 : beat(), sway = (float) Math.sin(now * .021 + p.seed) * .05f;
            Place head = pen.copy(at).move(0, 5.0, 0).y(mix(lastYaw, yaw, t) + sway).x(-mix(lastPitch, pitch, t) + sway).move(0, 0, .25);
            pen.draw(piece("tree.hub", HUB), head);
            pen.draw(piece("tree.eye", EYE_), pen.copy(head).scale(1 + hit * .22, 1 + hit * .22, .25 + .75 * Math.min(1, c * 1.3 + hit)));
            Buffer l = piece("tree.leaf", LEAF_);
            // The leaves lie open to the sun, and fold forward round whatever it is looking at.
            for (int i = 0; i < 13; i++) {
                // It has seen better days, and more petals.
                if (i == 3 || i == 6 || i == 11 || p.dead && i % 3 != 0) continue;
                boolean in = i >= 8;
                double a = in ? (i - 8) * 1.2566 + .3 : i * .7854, fold = (in ? .55 : .16) + c * (in ? .25 : .42) + Math.sin(now * .04 + i * 1.7) * .035 - hit * .22;
                pen.draw(l, pen.copy(head).z(a).move(0, .42, in ? .1 : 0).x(-Math.PI / 2).x(fold).scale(in ? .62 : 1));
            }
        }
    }

    /** An eye looking along +z, a few pixels across. */
    static void eyeball(Geo g) {
        g.skin(SKIN, 0xD8C8A8).px(-5, -6, -5, 5, 6, 5).px(-6, -5, -5, 6, 5, 4);
        g.skin(EYELET, 0xFFFFFF).glow(.45).sheet(-6 / 16., -6 / 16., 5.2 / 16, .75, .75, 0, 0, 12, 12);
    }

    /** Cladding. It was put up to keep the weather out, and is now more in the way of keeping something in. */
    static final class Scales extends Actor {
        Scales(Prop p, double x, double y, double z) {
            super(p, x, y, z);
        }

        @Override
        double chest() {
            return 0;
        }

        /** Five blocks across and two high, its middle at the origin, facing +z. */
        private static final Maker UNDER = new Maker() {
            @Override
            public void make(Geo g, Random q) {
                g.skin(FLESH, 0).px(-40, -16, 0, 40, 16, 1.5);
                for (int i = 0; i < 6; i++) {
                    double x = -2.2 + i * .86;
                    g.skin(GULLET, 0).tube(new double[][]{{x, -1, .1, .09}, {x + .22, -.3, .13, .11}, {x - .12, .4, .13, .09}, {x + .15, 1, .1, .1}}, 4);
                    if (i % 2 == 0) g.skin(SAP, 0).tube(new double[][]{{x + .4, -1, .14, .04}, {x + .3, -.2, .14, .04}, {x + .6, .4, .14, .04}, {x + .45, 1, .14, .04}}, 4);
                }
            }
        };
        /** Hangs from its top edge. */
        private static final Maker PLATE = new Maker() {
            @Override
            public void make(Geo g, Random q) {
                g.skin(COPPER, 0).px(-7, -11, 2, 7, 0, 3.5).px(-5, -13, 2, 5, -11, 3.5);
                g.skin(VERDIGRIS, 0).px(-7, -4, 3.5, 7, -1, 4).px(-6, -11, 3.5, -4, -4, 4);
                g.skin(COPPER, 0).px(-5, -2, 4, -3, 0, 5).px(3, -2, 4, 5, 0, 5);
            }
        };

        @Override
        void draw(Living.Pen pen, Place at, float t, float now) {
            pen.draw(piece("scales.under", UNDER), at);
            Buffer b = piece("scales.plate", PLATE);
            for (int row = 0; row < 3; row++) for (int i = 0; i < 6 - row % 2; i++) {
                int k = row * 6 + i, h = (p.seed + k * 7919 >>> 3) % 11;
                if (h == 0) continue;
                // They lift one after another as it goes by underneath.
                float hit = Living.INSTANCE.pulsed(along + (i - 2.5f) * .5f), up = .10f + (h == 1 ? .9f : 0) + .05f * (float) Math.sin(now * .05 + k) + hit * .75f;
                pen.draw(b, pen.copy(at).move(-2.18 + i * .87 + row % 2 * .43, .98 - row * .62, 0).x(-up));
            }
        }
    }

    /** Great leaves folded up against a trunk. They open for whoever comes near, and shut behind them. */
    static final class Fan extends Actor {
        Fan(Prop p, double x, double y, double z) {
            super(p, x, y, z);
        }

        @Override
        double chest() {
            return 0;
        }

        @Override
        void tick(World w) {
            super.tick(w);
            Entity me = Minecraft.getMinecraft().thePlayer;
            care += ((me != null && near(me, x, y - 1, z) < 7.5 ? 1 : 0) - care) * .055f;
        }

        private static Maker blade(final int rgb) {
            return new Maker() {
                @Override
                public void make(Geo g, Random q) {
                    g.skin(LEAF, rgb).bend(0, .10).leaf(2.3, 1.05, OVAL, 8, 1.0, .22);
                    g.skin(STEM, shade(rgb, 1.25)).bend(0, .05).tube(new double[][]{{0, -.05, -.1, .06}, {0, -.06, .7, .05}, {0, -.20, 1.4, .03}}, 4);
                }
            };
        }

        private static final Maker[] BLADE = {blade(0x5E9A48), blade(0x86AE4A), blade(0x3F8450)};
        private static final Maker BUD = new Maker() {
            @Override
            public void make(Geo g, Random q) {
                g.skin(FLESH, 0).px(-3, -3, 0, 3, 3, 4);
                g.skin(GLOW, 0).glow(.8).px(-1, -1, 4, 1, 1, 6);
            }
        };

        @Override
        void draw(Living.Pen pen, Place at, float t, float now) {
            float c = mix(lastCare, care, t);
            pen.draw(piece("fan.bud", BUD), at);
            for (int i = 0; i < 9; i++) {
                boolean in = i > 5;
                double a = (in ? (i - 6) * 2.094 + .5 : i * 1.047) + p.seed % 7, open = (in ? .30 : .38) + c * (in ? .45 : .85) + Math.sin(now * .045 + i * 1.9 + p.seed) * .07 + beat() * .28;
                int k = (p.seed + i & 0x7FFFFFFF) % 3;
                pen.draw(piece("fan.blade" + k, BLADE[k]), pen.copy(at).z(a).move(0, .10, .05).x(-open).scale(in ? .6 : .85 + (i * 5 % 3) * .12));
            }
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
        double chest() {
            return -1.5;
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
            // Where the beat is going. It opens for it.
            float c = mix(lastCare, care, t), got = Living.INSTANCE.pulsed(32.5f), b = (float) Math.sin(now * .0475) + got * 2.4f;
            pen.draw(piece("corolla", CROWN), at);
            pen.glow(.7f + .9f * got);
            pen.draw(piece("corolla.heart", HEART), pen.copy(at).move(0, -.1, 0).scale(1 + b * .04, 1 - b * .03, 1 + b * .04));
            pen.glow(1);
            Buffer l = piece("corolla.petal", PETAL_);
            for (int i = 0; i < 14; i++) {
                // It has seen better days, and more petals.
                if (i == 3 || i == 6 || i == 11) continue;
                boolean in = i >= 8;
                double a = in ? (i - 8) * 1.0472 + .2 : i * .7854, open = (in ? 1.10 : .66 + (i * 7 % 5) * .09) + b * .05 - c * .22 - got * .16 + Math.sin(now * .03 + i * 2.1) * .03;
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
                    g.skin(PETAL, 0xC08850).glow(.2).leaf(.85, .46, OVAL, 8, -.95, .42);
                    g.pop();
                }
                g.skin(STEM, 0x7CA048).ball(.17, .17, .2, 8);
                g.push();
                g.at().move(0, 0, .30);
                g.skin(GLOW, 0).glow(1).ball(.13, .16, .13, 14);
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
            pen.glow(p.dead ? 0 : .65f + .1f * (float) Math.sin(now * .13 + p.seed) + c * .2f + beat() * .7f);
            pen.draw(piece("lamp.head", HEAD), n);
            pen.glow(1);
        }
    }

    /** Rooted, patient, and not particular. When it bites, and where, is up to the server: this only acts it out. */
    static final class Flytrap extends Actor {
        private float open = .8f, lastOpen = .8f, reach, lastReach, dip, lastDip;
        /** Ticks since it leaned back, and how long the lean and the chewing after it take. */
        private int since = 1000, lean = 1, chew = 1;
        private double bx, bz;

        Flytrap(Prop p, double x, double y, double z) {
            super(p, x, y, z);
        }

        @Override
        double radius() {
            return 6;
        }

        void bite(double bx, double bz, int lean, int chew) {
            this.bx = bx;
            this.bz = bz;
            this.lean = Math.max(1, lean);
            this.chew = Math.max(1, chew);
            since = 0;
        }

        @Override
        void tick(World w) {
            super.tick(w);
            lastOpen = open;
            lastReach = reach;
            lastDip = dip;
            since++;
            if (since <= lean + 6) {
                // Back, wide open, and shaking. Then all of it at once, down on the spot that was marked.
                boolean go = since >= lean - 1;
                watch(bx, y + (go ? .4 : 1.2), bz, 1.9 * p.size, go ? .8f : .45f);
                open += ((since >= lean ? 0 : 1.55f) - open) * (since >= lean ? 1 : .3f);
                reach += ((go ? (float) Math.min(1.35, Math.hypot(bx - x, bz - z) / 2.4) : -.75f) - reach) * (go ? .85f : .28f);
                dip += ((go ? 1 : 0) - dip) * (go ? .85f : .3f);
                care = 1;
                return;
            }
            if (since < lean + chew) {
                // It has to think about each mouthful.
                float k = (since - lean) / (float) chew;
                reach += (.1f - reach) * .10f;
                dip += (0 - dip) * .10f;
                open += ((k < .75f ? .10f + .12f * (float) Math.sin(since * .8f) : .6f) - open) * .35f;
                turn(yaw, -.25f, .08f);
                return;
            }
            EntityLivingBase best = null;
            double least = 7.5 * p.size;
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
            if (best != null) watch(best.posX, best.posY + best.height * .6, best.posZ, 1.9 * p.size, .16f);
            else turn((float) Math.sin(age * .013 + p.seed) * .8f, (float) Math.sin(age * .021) * .2f + .15f, .05f);
            open += ((best != null ? 1.05f : .7f) - open) * .11f;
            reach += ((best != null ? -.18f : 0) - reach) * .12f;
            dip += (0 - dip) * .2f;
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
            g.skin(LEAF, 0x8CA850).px(-11, -5, 5, 11, -1, 21).px(-8, -5, 1, 8, -1, 5).px(-8, -5, 21, 8, -1, 25).px(-6, -7, 6, 6, -5, 20);
            g.skin(GULLET, 0).px(-9, -1, 5, 9, -.4, 21).px(-6, -1, 2, 6, -.4, 5).px(-6, -1, 21, 6, -.4, 23);
            g.skin(FLESH, 0).px(-11, -1, 5, -9, 1, 21).px(9, -1, 5, 11, 1, 21).px(-8, -1, 23, 8, 1, 25).px(-9, -1, 21, -6, 1, 23).px(6, -1, 21, 9, 1, 23);
            // Teeth all round but the hinge.
            for (int i = 0; i < 15; i++) {
                double x = i < 5 ? -10.5 : i > 9 ? 10.5 : (i - 7) * 3.6, z = i < 5 ? 6 + i * 3.6 : i > 9 ? 6 + (14 - i) * 3.6 : 24.5;
                g.push();
                g.at().move(x / 16, 0, z / 16).y(i < 5 ? -Math.PI / 2 : i > 9 ? Math.PI / 2 : 0).x(.42);
                g.skin(TOOTH, 0).px(-1, 0, -1, 1, 5, 1).px(-.5, 5, -.5, .5, i % 2 == 0 ? 9 : 7, .5);
                g.pop();
            }
            for (int i = 0; i < 3; i++) g.skin(TOOTH, 0).px(-4 + i * 4, -.4, 10 + i % 2 * 5, -3.4 + i * 4, 3, 10.6 + i % 2 * 5);
        }

        private static final Maker STALK = new Maker() {
            @Override
            public void make(Geo g, Random q) {
                g.skin(STEM, 0xA4C850).tube(Geo.curve(8, new double[]{0, 0, 0, .05}, new double[]{0, .7, .1, .04}, new double[]{0, 1.05, .6, .035}, new double[]{0, .85, 1.1, .03}), 4);
            }
        };
        private static final Maker BAIT = new Maker() {
            @Override
            public void make(Geo g, Random q) {
                g.skin(GLOW, 0).glow(1).block(-.14, .52, .98, .14, .86, 1.24);
            }
        };

        private static final Maker JAW = new Maker() {
            @Override
            public void make(Geo g, Random q) {
                jaw(g, q);
            }
        };

        @Override
        void draw(Living.Pen pen, Place at, float t, float now) {
            pen.draw(piece("trap", BASE), at);
            float yaw = mix(lastYaw, this.yaw, t), pitch = mix(lastPitch, this.pitch, t), o = mix(lastOpen, open, t), far = mix(lastReach, reach, t), down = mix(lastDip, dip, t);
            if (since < lean) yaw += Math.sin(now * 2.6) * .05f * since / lean;
            Place n = pen.copy(at).move(0, .42, 0).y(yaw);
            Buffer neck = piece("trap.neck", NECK);
            // An S that straightens when it strikes.
            float bent = 0;
            float[] s = {-.35f + far * .75f + down * .10f, -.18f + far * .55f + down * .15f, .30f + far * .10f + down * .20f, .42f - far * .22f};
            for (int i = 0; i < 4; i++) {
                float a = s[i] + (float) Math.sin(now * .045 + i * 1.1 + p.seed) * .06f * (1 - Math.min(1, Math.abs(far)));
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
            // It carries a light, and it is not there to help anybody see.
            Place bait = pen.copy(n).move(0, .30, .35).x(-.5 + Math.sin(now * .06 + p.seed) * .12 + far * .9);
            pen.draw(piece("trap.stalk", STALK), bait);
            pen.glow(.8f + beat() * .5f);
            pen.draw(piece("trap.bait", BAIT), bait);
            pen.glow(1);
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
                g.skin(CERAMIC, 0).px(-22, -16, 0, -17, 16, 5).px(17, -16, 0, 22, 16, 5).px(-22, 16, 0, 22, 21, 5).px(-24, -20, 0, 24, -16, 6);
                g.skin(COPPER, 0).px(-24, 21, 0, 24, 23, 6).px(-17, 14, 0, 17, 16, 4);
                g.skin(FLESH, 0).px(-17, -16, .2, 17, 16, .8);
            }
        };
        private static final Maker BALL = new Maker() {
            @Override
            public void make(Geo g, Random q) {
                g.skin(EYE, 0xFFFFFF).glow(.25).sheet(-10 / 16., -10 / 16., 1 / 16., 1.25, 1.25, 6, 6, 26, 26);
            }
        };
        private static final int SLATS = 10;
        private static final Maker SLAT = new Maker() {
            @Override
            public void make(Geo g, Random q) {
                g.skin(CERAMIC, 0).px(-17, 0, 1.5, 17, 2, 3);
                g.skin(COPPER, 0).px(-17, 2, 1.5, 17, 3, 2.5);
            }
        };

        @Override
        void draw(Living.Pen pen, Place at, float t, float now) {
            pen.draw(piece("shutter", FRAME), at);
            // It goes from side to side in its hole, a pixel at a time.
            pen.draw(piece("shutter.ball", BALL), pen.copy(at).move(Math.round(Math.sin(mix(lastYaw, yaw, t)) * 9) / 16., Math.round(Math.sin(mix(lastPitch, pitch, t)) * 6) / 16., 0));
            int shut = Math.round(mix(lastLid, lid, t) * (1 - beat() * .9f) * SLATS);
            Buffer slat = piece("shutter.slat", SLAT);
            for (int i = 0; i < shut; i++) pen.draw(slat, pen.copy(at).move(0, i % 3 == 2 ? (-16 + i / 3 * 3) / 16. : (11 - (i - i / 3) * 3) / 16., 0));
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

        private static final Maker KNOT = new Maker() {
            @Override
            public void make(Geo g, Random q) {
                g.skin(FLESH, 0x7A4A44).px(-11, -7, -5, 11, 7, 5).px(-7, -11, -5, 7, 11, 5);
                g.skin(GULLET, 0).px(-6, -3, -7, 6, 3, 7).px(-3, -6, -7, 3, 6, 7);
                g.skin(DARK, 0).px(-1, -4, -7.4, 1, 4, 7.4);
                g.skin(COPPER, 0);
                for (int i = 0; i < 8; i++) {
                    g.push();
                    g.at().z(i * Math.PI / 4);
                    g.px(-1.5, 7, -6, 1.5, 11, 6);
                    g.pop();
                }
            }
        };

        /** Lies along +y with its root at the origin and curves over towards +x as it goes. */
        private static final Maker PETAL_ = new Maker() {
            @Override
            public void make(Geo g, Random q) {
                g.push();
                g.at().x(-Math.PI / 2);
                // Bark outside, and a red edge of what is under it.
                g.skin(FLESH, 0x8C4A42).leaf(4.3, 3.0, LANCE, 10, .0, .10);
                g.at().move(-.22, .14, -.1);
                g.skin(ROOT, 0xB8A890).leaf(4.0, 2.5, LANCE, 9, .0, .16);
                g.at().move(.1, .12, 0);
                g.skin(COPPER, 0x9A7A62).tube(new double[][]{{0, 0, 0, .12}, {.1, 0, 1.4, .09}, {.35, -.05, 3.0, .03}}, 6);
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
            float s = mix(lastShut, shut, t), e = s * s * (3 - 2 * s), breathe = (float) Math.sin(now * .07 + p.seed) * .03f + beat() * .10f;
            Buffer b = piece("valve", PETAL_);
            // Seven blades of an iris, no two alike, each laid over the next and past the middle rather than at it.
            for (int i = 0; i < 7; i++) {
                double a = i * .8976 + ((p.seed >> i & 3) - 1.5) * .07, long_ = .94 + (p.seed >> i + 3 & 3) * .05;
                pen.draw(b, pen.copy(at).move(0, 1.9, (i % 3) * .09 - .09).z(a).move(0, 3.75, 0).z(Math.PI + .40 * e + breathe * e).x((1 - e) * 1.5).scale(1, (.22 + .78 * e) * long_, 1));
            }
            // Shut means shut.
            if (e > .1f) pen.draw(piece("valve.knot", KNOT), pen.copy(at).move(0, 1.9, 0).z(now * .004).scale(e * (1 - breathe), e * (1 - breathe), 1));
        }
    }
}
