package com.riftfall.client.living;

import com.riftfall.Riftfall;
import com.riftfall.client.ClientState;
import com.riftfall.client.Icons;
import com.riftfall.client.Staff;
import com.riftfall.client.stage.Break;
import com.riftfall.core.PlayerClass;
import com.riftfall.core.Prop;
import com.riftfall.core.Relic;
import com.riftfall.core.Relics;
import com.riftfall.core.StaffRoom;
import com.riftfall.entity.EntityRiftMob;
import com.riftfall.entity.MobKind;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.world.World;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static com.riftfall.client.living.Flora.*;
import static com.riftfall.client.living.Geo.*;
import static com.riftfall.client.living.Mess.*;

/** Whatever in the Staff Room moves, and whatever is only there because of something you did. */
final class Shift {
    private Shift() {}

    static Actor of(Prop p, double x, double y, double z) {
        switch (p.kind) {
            case StaffRoom.LAMP: return new Pendant(p, x, y, z);
            case StaffRoom.PLANT: return new Potted(p, x, y, z);
            case StaffRoom.PERSON: return new Person(p, x, y, z);
            case StaffRoom.LOCKER: return new Locker(p, x, y, z);
            case StaffRoom.TOOL: return new Tool(p, x, y, z);
            case StaffRoom.TROPHY: return new Trophy(p, x, y, z);
            case StaffRoom.FOUND: return new Found(p, x, y, z);
            case StaffRoom.GATE: return new Gate(p, x, y, z);
            case StaffRoom.DUMMY: return new Manager(p, x, y, z);
            case StaffRoom.CLERK: return new Clerk(p, x, y, z);
            case StaffRoom.POLISHER: return new Polisher(p, x, y, z);
            case StaffRoom.POST: return new Post(p, x, y, z);
            case StaffRoom.HORN: return new Horn(p, x, y, z);
            case StaffRoom.URN: return new Urn(p, x, y, z);
            case StaffRoom.PUNCH: return new Punch(p, x, y, z);
            case StaffRoom.VINE: return new Vine(p, x, y, z);
            case StaffRoom.STRING: return new Bulbs(p, x, y, z);
            default: return new Drip(p, x, y, z);
        }
    }

    private abstract static class Fixture extends Actor {
        final int which;

        Fixture(Prop p, double x, double y, double z) {
            super(p, x, y, z);
            which = (int) p.tx;
        }

        /** How far off whoever is looking is. */
        double off() {
            Entity me = Minecraft.getMinecraft().thePlayer;
            return me == null ? 99 : near(me, x, y + 1, z);
        }

        @Override
        double ahead() {
            return p.kind == StaffRoom.LOCKER || p.kind == StaffRoom.TOOL || p.kind == StaffRoom.TROPHY || p.kind == StaffRoom.FOUND || p.kind == StaffRoom.CLERK || p.kind == StaffRoom.HORN || p.kind == StaffRoom.PUNCH || p.kind == StaffRoom.URN ? 1.1 : 0;
        }

        /** Where a point of the model has got to in the world. */
        void glow(List<double[]> to, double gx, double gy, double gz, double wide) {
            double a = -Math.toRadians(p.yaw), c = Math.cos(a), s = Math.sin(a);
            to.add(new double[]{x + gx * c + gz * s, y + gy, z + gz * c - gx * s, wide});
        }
    }

    /** Hung from the ceiling on a flex, and never quite still. There is no wind down here. */
    private static final class Pendant extends Fixture {
        Pendant(Prop p, double x, double y, double z) {
            super(p, x, y, z);
        }

        @Override
        double chest() {
            return 0;
        }

        @Override
        double radius() {
            return 7;
        }

        @Override
        void shine(List<double[]> glows) {
            // The last two: how strong it is, and how far down its floor is.
            glows.add(new double[]{x, y - .1, z, which == 0 ? 2.4 : 1.5, 2.2, p.kind == StaffRoom.LAMP && which == 0 ? y - 62.95 : y - 63.95});
        }

        /** Each with its bulb at the origin. */
        private static final Maker[] SHADES = {new Maker() {
            @Override
            public void make(Geo g, Random q) {
                g.skin(SKIN, BOTTLE).lathe(new double[][]{{.12, .62}, {.2, .5}, {.34, .36}, {.8, .02}, {.84, -.08}}, 12);
                g.skin(SKIN, 0xFFE49A).glow(1).lathe(new double[][]{{.74, -.10}, {.74, -.14}}, 12).glow(0);
                g.skin(COPPER, 0).lathe(new double[][]{{.10, .62}, {.14, .7}, {.06, .85}}, 8);
                g.skin(GLOW, 0).glow(1).ball(.2, .2, .2, 8).glow(0);
            }
        }, new Maker() {
            @Override
            public void make(Geo g, Random q) {
                g.skin(GLOW, 0).glow(1).px(-2, -3, -2, 2, 3, 2).glow(0).skin(COPPER, 0).px(-3, 3, -3, 3, 7, 3);
                for (int i = 0; i < 4; i++) g.px(i % 2 == 0 ? -4 : 3, -5, i < 2 ? -4 : 3, i % 2 == 0 ? -3 : 4, 4, i < 2 ? -3 : 4);
                g.px(-4, -5, -4, 4, -4, 4).px(-4, 0, -4, 4, .8, -3).px(-4, 0, 3, 4, .8, 4);
            }
        }, new Maker() {
            @Override
            public void make(Geo g, Random q) {
                // From somebody's front room.
                g.skin(CLOTH, 0xD88A3C).glow(.45).lathe(new double[][]{{.22, .42}, {.26, .36}, {.52, .0}, {.56, -.14}}, 12).glow(0).skin(CLOTH, OXBLOOD).lathe(new double[][]{{.58, -.14}, {.58, -.2}}, 12);
                g.skin(SKIN, STRAW);
                for (int i = 0; i < 20; i++) {
                    double a = i * .314;
                    g.push();
                    g.at().move(Math.cos(a) * .53, 0, Math.sin(a) * .53);
                    g.block(-.03, -.32, -.03, .03, -.2, .03);
                    g.pop();
                }
                g.skin(GLOW, 0).glow(1).ball(.14, .16, .14, 8).glow(0).skin(COPPER, 0).px(-1.5, 6, -1.5, 1.5, 9, 1.5);
            }
        }};

        @Override
        void draw(Living.Pen pen, Place at, float t, float now) {
            final double up = p.ty - p.y;
            double a = Math.sin(now * .031 + p.seed) * .035, b = Math.cos(now * .023 + p.seed * 3) * .025;
            Place top = pen.copy(at).move(0, up, 0).x(a).z(b);
            pen.draw(piece("staff.flex" + (int) (up * 16), new Maker() {
                @Override
                public void make(Geo g, Random q) {
                    g.skin(DARK, 0).block(-.03, -up + .3, -.03, .03, 0, .03).skin(COPPER, 0).block(-.16, -.1, -.16, .16, 0, .16);
                }
            }), top);
            pen.draw(piece("staff.lamp" + which, SHADES[which]), pen.copy(top).move(0, -up, 0));
        }
    }

    /** One of the six on their break. Whoever is not here is either you or has not started yet. */
    private static final class Person extends Fixture {
        private float turned, lastTurned, talk;
        private int doing;

        Person(Prop p, double x, double y, double z) {
            super(p, x, y, z);
        }

        @Override
        void tick(World w) {
            super.tick(w);
            Entity me = Minecraft.getMinecraft().thePlayer;
            boolean seen = off() < 12, close = off() < 5.5;
            care += ((seen ? 1 : 0) - care) * .1f;
            if (seen) watch(me.posX, me.posY + me.getEyeHeight(), me.posZ, 1.6, .15f);
            else turn(0, 0, .06f);
            talk += ((close ? 1 : .35f) - talk) * .08f;
            lastTurned = turned;
            // They get up out of their business for you, but not out of a chair.
            float want = Break.sits(which) ? 0 : Math.max(-1.2f, Math.min(1.2f, yaw)) * care * talk;
            turned += (want - turned) * .12f;
            doing++;
        }

        @Override
        void draw(Living.Pen pen, Place at, float t, float now) {}

        @Override
        void solid(double dx, double dy, double dz, float t, float now) {
            if (!Staff.here(which)) return;
            int cycle = 210 + which * 24, k = (age + which * 71) % cycle;
            float turn = mix(lastTurned, turned, t), look = mix(lastYaw, yaw, t) - turn;
            Break.draw(which, dx, dy, dz, (float) Math.toDegrees(turn) - p.yaw, now, k > 80, Math.max(-1, Math.min(1, look)), -mix(lastPitch, pitch, t), block, sky);
        }
    }

    /** A door for each trade. Yours is the one standing open. */
    private static final class Locker extends Fixture {
        private float open, lastOpen;

        Locker(Prop p, double x, double y, double z) {
            super(p, x, y, z);
        }

        @Override
        void tick(World w) {
            super.tick(w);
            lastOpen = open;
            open += ((Staff.trade() == which ? 1 : 0) - open) * .16f;
            care += ((off() < 2.4 && Staff.trade() != which ? 1 : 0) - care) * .2f;
        }

        private int paint(boolean has) {
            return has ? shade(PlayerClass.values()[which].color, .62) : 0x4C4840;
        }

        private final Maker body = new Maker() {
            @Override
            public void make(Geo g, Random q) {
                int c = paint(true);
                g.skin(SKIN, shade(c, .7)).px(-8, 0, 0, -7, 38, 9).px(7, 0, 0, 8, 38, 9).px(-8, 38, 0, 8, 40, 10).px(-8, 0, 0, 8, 2, 9);
                g.skin(DARK, 0).px(-7, 2, 0, 7, 38, .6);
                g.skin(SKIN, shade(c, .5)).px(-7, 29, .6, 7, 30, 8);
                // What they keep in it, whether they are here or not.
                g.skin(CLOTH, c).px(-5, 12, 2, 1, 27, 5).px(1, 14, 2, 3.5, 26, 4.5).skin(COPPER, 0).px(-6, 27, 3, 6, 27.8, 4);
                g.skin(SKIN, INK).px(-5.5, 2, 2, -1.5, 6, 8).px(.5, 2, 2, 4.5, 6, 8);
                g.skin(SKIN, STRAW).px(-4, 30, 2, 0, 35, 6).skin(SKIN, CREAM).px(2, 30, 3, 5, 33.5, 6);
            }
        };

        private Maker door(final boolean has) {
            return new Maker() {
                @Override
                public void make(Geo g, Random q) {
                    // Hung on its left, facing +z.
                    int c = paint(has);
                    g.skin(SKIN, c).px(0, 0, 0, 14, 36, 1.2).skin(SKIN, shade(c, .72)).px(1, 1, 1.2, 13, 2, 1.5).px(1, 34, 1.2, 13, 35, 1.5).px(1, 2, 1.2, 2, 34, 1.5).px(12, 2, 1.2, 13, 34, 1.5);
                    for (int i = 0; i < 4; i++) g.skin(DARK, 0).px(3.5, 25 + i * 2, 1.1, 10.5, 26 + i * 2, 1.35);
                    g.skin(COPPER, 0).px(11, 15, 1.2, 12.6, 19, 2.4);
                    g.skin(SKIN, has ? CREAM : 0xA89C78).px(3.5, 19.5, 1.2, 10.5, 23, 1.7).skin(SKIN, INK).px(4.5, 21.6, 1.7, 9.5, 22.2, 1.8).px(4.5, 20.4, 1.7, has ? 8.5 : 6, 21, 1.8);
                    if (!has) {
                        // Nobody has had it open since the last one left.
                        g.skin(DARK, 0).tube(new double[][]{{0, 1.05, .11, .035}, {.44, .85, .16, .035}, {.875, 1.0, .11, .035}}, 4);
                        g.skin(ROOT, 0).tube(curve(6, new double[]{.1, 0, .12, .05}, new double[]{.3, .7, .13, .035}, new double[]{.2, 1.5, .12, .02}), 4);
                        for (int i = 0; i < 5; i++) {
                            g.push();
                            g.at().move(.12 + i * .05 % .2, .3 + i * .26, .13).y(i * 1.9 - 1.5).x(-.4);
                            g.skin(LEAF, shade(green(q), .8)).leaf(.24, .18, HEART, 2, .6, .1);
                            g.pop();
                        }
                    } else {
                        g.skin(SKIN, shade(c, 1.5)).px(4, 8, 1.2, 10, 14, 1.6).skin(SKIN, c).px(5.5, 9.5, 1.5, 8.5, 12.5, 1.9);
                    }
                }
            };
        }

        @Override
        void draw(Living.Pen pen, Place at, float t, float now) {
            boolean has = Staff.owned(which);
            float o = mix(lastOpen, open, t);
            top(pen, at);
            pen.draw(piece("staff.locker" + which, body), at);
            pen.draw(piece("staff.door" + which + has, door(has)), pen.copy(at).move(-7 / 16., 2 / 16., 8 / 16.).y(-o * 1.95 - mix(lastCare, care, t) * (has ? .16 : 0)));
            if (o > .3) pen.draw(piece("staff.locker.light", new Maker() {
                @Override
                public void make(Geo g, Random q) {
                    g.skin(GLOW, 0).glow(1).px(-4, 36.6, 3, 4, 37.8, 5);
                }
            }), at);
        }

        /** What the shelves by the street door had no more room for. */
        private void top(Living.Pen pen, Place at) {
            List<Relic> l = Staff.property();
            for (int i = 0; i < 2; i++) {
                int n = which * 2 + i;
                if (n < l.size()) pen.draw(piece("staff.relic." + l.get(n).id, Found.cut(l.get(n))), pen.copy(at).move(-.24 + i * .48, 2.5, .36).y((n * 37 % 11 - 5) * .07).scale(.55));
            }
        }

        @Override
        void shine(List<double[]> glows) {
            if (open > .5f) glow(glows, 0, 2, .5, 1.3);
        }
    }

    /** A hook, and either the thing itself or where it goes, painted round. */
    private static final class Tool extends Fixture {
        Tool(Prop p, double x, double y, double z) {
            super(p, x, y, z);
        }

        @Override
        void tick(World w) {
            super.tick(w);
            care += ((off() < 2.6 ? 1 : 0) - care) * .15f;
        }

        @Override
        void draw(Living.Pen pen, Place at, float t, float now) {
            pen.draw(piece("staff.hook", new Maker() {
                @Override
                public void make(Geo g, Random q) {
                    g.skin(COPPER, 0).px(-1, -1, -1.5, 1, 2, 2).px(-1, -1.5, 1, 1, -.4, 4);
                }
            }), at);
            // The one that goes down with you has a ticket on it.
            if (Staff.tool() == which) pen.draw(piece("staff.tag", new Maker() {
                @Override
                public void make(Geo g, Random q) {
                    g.skin(SKIN, INK).px(-.3, -6, 3.4, .3, -1, 3.8).skin(SKIN, 0xE8B040).glow(.35).px(-3, -12, 3.2, 3, -6, 3.8).skin(SKIN, INK).glow(0).px(-2, -8.6, 3.8, 2, -8, 3.9).px(-2, -10.4, 3.8, 1, -9.8, 3.9);
                }
            }), pen.copy(at).z(Math.sin(now * .05 + p.seed) * .08));
        }

        @Override
        void solid(double dx, double dy, double dz, float t, float now) {
            Break.tool(which, dx, dy, dz, -p.yaw, Staff.has(which), mix(lastCare, care, t), now, block, sky);
        }
    }

    // ---- what was brought back

    private static final class Trophy extends Fixture {
        private float shown = -1, lastShown;

        Trophy(Prop p, double x, double y, double z) {
            super(p, x, y, z);
        }

        @Override
        void tick(World w) {
            super.tick(w);
            float want = Staff.felled(which) ? 1 : 0;
            if (shown < 0) shown = want;
            lastShown = shown;
            shown += (want - shown) * .1f;
            Entity me = Minecraft.getMinecraft().thePlayer;
            if (me != null && off() < 5) watch(me.posX, me.posY + 1.6, me.posZ, .5, .06f);
            yaw = Math.max(-.7f, Math.min(.7f, yaw));
        }

        private static final Maker EMPTY = new Maker() {
            @Override
            public void make(Geo g, Random q) {
                g.push();
                g.at().move(0, 0, .1).x(-.25);
                g.skin(SKIN, CREAM).px(-3.5, 0, 0, 3.5, 5, .4).skin(SKIN, 0x8C7C58).px(-2, 3, .4, 2, 3.6, .5).px(-2.6, 1.6, .4, 2.6, 2.2, .5);
                g.pop();
            }
        };

        /** Each stands about its middle, no more than a block high. */
        private static final Maker[] ALL = {new Maker() {
            // The Groundskeeper: the reel off his mower, set in turf, and one flower it missed.
            @Override
            public void make(Geo g, Random q) {
                g.skin(LOAM, 0).px(-5.5, 0, -5, 5.5, 2, 5).skin(MOWN, 0).px(-5.5, 2, -5, 5.5, 3.5, 5);
                g.skin(SKIN, 0xC03828).px(-5.5, 3.5, -1.5, -4.3, 12, 1.5).px(4.3, 3.5, -1.5, 5.5, 12, 1.5);
                for (int i = 0; i < 6; i++) {
                    g.push();
                    g.at().move(0, 8 / 16., 0).x(i * 1.047);
                    g.skin(SLATE, 0).px(-4.3, 2.6, -.4, 4.3, 4, .5);
                    g.pop();
                }
                g.skin(COPPER, 0).px(-6, 7.4, -.6, 6, 8.6, .6).skin(STEM, 0x5C9A3C).px(2.5, 3.5, 3.4, 3, 6.6, 3.9).skin(SKIN, 0xF2E8C0).px(1.8, 6.5, 2.8, 3.8, 7.3, 4.6).skin(GLOW, 0).px(2.4, 7.3, 3.4, 3.2, 7.7, 4);
            }
        }, new Maker() {
            // The Residents' Association: three hands, all still up.
            @Override
            public void make(Geo g, Random q) {
                g.skin(WOOD, 0).px(-6, 0, -4, 6, 2, 4).skin(COPPER, 0).px(-3, .5, 4, 3, 1.6, 4.3);
                int[] skin = {0xC88A68, 0x9AB080, 0xE0B898}, cuff = {NAVY, OXBLOOD, MUSTARD};
                for (int i = 0; i < 3; i++) {
                    double x = -4 + i * 4, h = 6 + (i == 1 ? 3 : 0);
                    g.skin(CLOTH, cuff[i]).px(x - 1.6, 2, -1.6, x + 1.6, h - 1, 1.6).skin(SKIN, CREAM).px(x - 1.7, h - 1.6, -1.7, x + 1.7, h - .8, 1.7).skin(SKIN, skin[i]).px(x - 1.4, h - 1, -.9, x + 1.4, h + 2, .9);
                    for (int k = 0; k < 4; k++) g.px(x - 1.5 + k * .8, h + 2, -.5, x - .9 + k * .8, h + 4 + (k == 1 || k == 2 ? .8 : 0), .5);
                    g.px(x + 1.4, h - .2, -.5, x + 2.2, h + 1.6, .5);
                }
            }
        }, new Maker() {
            // The Head Chef: his hat, and a ladle he will not be wanting.
            @Override
            public void make(Geo g, Random q) {
                g.skin(SKIN, 0xE8E4D4).lathe(new double[][]{{.22, 0}, {.22, .28}}, 8).lathe(new double[][]{{.27, .28}, {.38, .42}, {.38, .62}, {.28, .74}, {.12, .78}}, 8);
                g.skin(SKIN, OXBLOOD).lathe(new double[][]{{.235, .02}, {.235, .09}}, 8);
                g.skin(SKIN, 0x8E3A20).px(2, 5, 3.6, 4.5, 8, 6.3);
                g.push();
                g.at().move(.36, 0, .2).z(.22);
                g.skin(COPPER, 0).px(-.5, 2, -.5, .5, 14, .5).px(-2, 0, -2, 2, 2.6, 2);
                g.pop();
            }
        }, new Maker() {
            // The 8:15: what it said on the front, and one of its eyes.
            @Override
            public void make(Geo g, Random q) {
                g.skin(SKIN, OXBLOOD).px(-6.5, 0, -2.5, 6.5, 9, 1.5).skin(COPPER, 0).px(-6.5, 9, -2.5, 6.5, 10, 2).px(-6.5, 0, 1.5, 6.5, .8, 2.2);
                g.skin(DARK, 0).px(-5.6, 4.6, 1.5, 5.6, 8.6, 1.8).skin(GLOW, 0).glow(1);
                Lettering.line(g, "8:15", 0, 4.95 / 16, 1.9 / 16, .025);
                g.glow(0).skin(COPPER, 0).px(-2, .8, 1.5, 2, 4.2, 2.8).skin(GLOW, 0).glow(1).px(-1.3, 1.5, 2.8, 1.3, 3.6, 3.2).glow(0);
            }
        }, new Maker() {
            // The Swan: the neck of it, and the number it was hired under.
            @Override
            public void make(Geo g, Random q) {
                g.skin(SKIN, 0x5C8C98).px(-5, 0, -4, 5, 2, 4).skin(SKIN, 0xE4E0D0).px(-3, 2, -3, 3, 5, 2).px(-2, 5, -3, 2, 9, -.2).px(-1.7, 9, -2.6, 1.7, 13, .2).px(-2, 12, -2, 2, 15.5, 3);
                g.skin(SKIN, 0xE08030).px(-1.2, 12.4, 3, 1.2, 13.8, 6).skin(SKIN, INK).px(-2.1, 13.4, .8, 2.1, 14.4, 2).px(-1.2, 13.8, 3, 1.2, 14.4, 4);
                g.skin(SKIN, OXBLOOD);
                Lettering.line(g, "9", 0, 2.4 / 16, 2.15 / 16, .021);
            }
        }, new Maker() {
            // The Queen: a jar of what she ran on, and her crown on it.
            @Override
            public void make(Geo g, Random q) {
                g.skin(HONEY, 0).glow(.5).px(-4, .5, -4, 4, 7, 4).glow(0).skin(HIVE, 0).px(-4.4, 0, -4.4, 4.4, 1, 4.4).skin(GLASS, 0).px(-3, 7, -3, 3, 8, 3).skin(WOOD, 0).px(-4.3, 8, -4.3, 4.3, 9, 4.3);
                g.skin(COPPER, 0).px(-3.4, 9, -3.4, 3.4, 10.5, 3.4).skin(GLOW, 0);
                for (int i = 0; i < 8; i++) {
                    double a = i * .785, c = Math.round(Math.cos(a) * 3), s = Math.round(Math.sin(a) * 3);
                    g.skin(COPPER, 0).px(c - .5, 10.5, s - .5, c + .5, 13 - i % 2, s + .5).skin(SKIN, i % 2 == 0 ? 0xF05A30 : 0x50C0C8).glow(.6).px(c - .6, 13 - i % 2, s - .6, c + .6, 14 - i % 2, s + .6).glow(0);
                }
            }
        }, new Maker() {
            // Matron: a syringe of the usual size, on a cushion.
            @Override
            public void make(Geo g, Random q) {
                g.skin(CLOTH, 0x9AB8B0).px(-6, 0, -4, 6, 2.5, 4).skin(SKIN, CREAM).px(-6.2, 1, -4.2, 6.2, 1.6, 4.2);
                g.push();
                g.at().move(0, 7.6 / 16, 0).z(.78);
                g.skin(GLASS, 0).px(-1.8, -4, -1.8, 1.8, 4, 1.8).skin(SKIN, 0x58E0A0).glow(.7).px(-1.3, -4.2, 1.6, 1.3, 1, 2.1).glow(0);
                g.skin(COPPER, 0).px(-2.4, 4, -2.4, 2.4, 5, 2.4).px(-.6, 5, -.6, .6, 8, .6).px(-2, 8, -2, 2, 9, 2).px(-1.2, -5, -1.2, 1.2, -4, 1.2).px(-.3, -9, -.3, .3, -5, .3);
                g.pop();
            }
        }, new Maker() {
            // The Pump: a valve of it, under glass. The rest of it is in PUMPING.
            @Override
            public void make(Geo g, Random q) {
                g.skin(SLATE, 0).px(-5, 0, -5, 5, 2, 5).skin(COPPER, 0).px(-5.4, 1.4, -5.4, 5.4, 2.4, 5.4);
                for (int i = 0; i < 4; i++) g.skin(COPPER, 0).px(i % 2 == 0 ? -5 : 4.3, 2, i < 2 ? -5 : 4.3, i % 2 == 0 ? -4.3 : 5, 13, i < 2 ? -4.3 : 5);
                g.px(-5.3, 13, -5.3, 5.3, 14, 5.3).px(-1, 14, -1, 1, 15.5, 1);
            }
        }, new Maker() {
            // The Caretaker: every key there is, on the one ring, and what he watched the door with.
            @Override
            public void make(Geo g, Random q) {
                g.skin(WOOD, 0).px(-5, 0, -3, 5, 1.5, 3).px(-1, 1.5, -2, 1, 14, -1).px(-1, 13, -2, 1, 14, 3);
                g.skin(COPPER, 0);
                for (int i = 0; i < 12; i++) {
                    double a = i * .5236;
                    g.px(Math.cos(a) * 3.4 - .7, 9.5 + Math.sin(a) * 3.4 - .7, 1.6, Math.cos(a) * 3.4 + .7, 9.5 + Math.sin(a) * 3.4 + .7, 2.6);
                }
                for (int i = 0; i < 6; i++) {
                    g.push();
                    g.at().move((-2.6 + i * 1.05) / 16, (6.8 - (i == 0 || i == 5 ? -1 : 0)) / 16, (2 + i % 2 * .8) / 16).z((i - 2.5) * .13);
                    g.skin(i % 3 == 1 ? RUST : i % 3 == 0 ? COPPER : VERDIGRIS, 0).px(-.9, -1.6, -.2, .9, 0, .3).px(-.3, -5, -.2, .3, -1.6, .3).px(.3, -5, -.2, 1.2, -4.2, .3).px(.3, -3.6, -.2, 1, -3, .3);
                    g.pop();
                }
            }
        }};
        private static final Maker BULB = new Maker() {
            // Each box has its own light, and it is only on for somebody.
            @Override
            public void make(Geo g, Random q) {
                g.skin(COPPER, 0).px(-3, 20, 2, 3, 21.5, 6).skin(SKIN, 0xFFDF98).glow(1).px(-2, 18.6, 2.6, 2, 20, 5.4);
                g.skin(SKIN, 0xB0522C).glow(.5).px(-6.2, 0, -6.6, 6.2, 20, -6.3).glow(0);
            }
        };
        private static final Maker HEART_ = new Maker() {
            @Override
            public void make(Geo g, Random q) {
                g.skin(FLESH, 0).glow(.3).px(-3, -2, -2.5, 3, 3, 2.5).px(-2, -4, -2, 2, -2, 2).glow(0).skin(GULLET, 0).px(-2, 3, -1, -.5, 5, 1).px(.6, 3, -1, 2, 6, .6);
            }
        };

        @Override
        void draw(Living.Pen pen, Place at, float t, float now) {
            float s = mix(lastShown, shown, t);
            if (s < .5f) {
                pen.draw(piece("staff.reserved", EMPTY), at);
                return;
            }
            pen.draw(piece("staff.trophy.bulb", BULB), at);
            Place q = pen.copy(at).move(0, 0, -.02).scale(s);
            if (which == 4) q.y(mix(lastYaw, yaw, t));
            pen.draw(piece("staff.trophy" + which, ALL[which]), q);
            if (which == 7) pen.draw(piece("staff.trophy.heart", HEART_), pen.copy(q).move(0, .48, 0).scale(1 + .22 * beat()));
        }

        @Override
        void shine(List<double[]> glows) {
            if (shown > .5f) glow(glows, 0, .8, .5, 1.1);
        }
    }

    /** Lost property, cut out of the same pictures that say what it is. */
    private static final class Found extends Fixture {
        private static final int ACROSS = 9;

        Found(Prop p, double x, double y, double z) {
            super(p, x, y, z);
        }

        @Override
        double radius() {
            return 6;
        }

        @Override
        double chest() {
            return 2;
        }

        /** One pixel of the picture to a pixel of the thing, two deep. */
        private static Maker cut(final Relic r) {
            return new Maker() {
                @Override
                public void make(Geo g, Random q) {
                    BufferedImage i = Icons.cut("relic/" + r.id);
                    if (i == null) return;
                    for (int y = 0; y < 16; y++) for (int x = 0; x < 16; ) {
                        int c = i.getRGB(x, y), to = x + 1;
                        if (c >>> 24 < 128) {
                            x++;
                            continue;
                        }
                        while (to < 16 && i.getRGB(to, y) == c) to++;
                        g.skin(SKIN, shade(c & 0xFFFFFF, 1.25)).px(x - 8, 15 - y, -1, to - 8, 16 - y, 1);
                        x = to;
                    }
                }
            };
        }

        @Override
        void draw(Living.Pen pen, Place at, float t, float now) {
            int i = 0;
            for (Relic r : Relics.all()) {
                int n = i++;
                Place q = pen.copy(at).move((-43 + n % ACROSS * 10.75) / 16., (48 - n / ACROSS * 10.5) / 16., 6 / 16.);
                if (Staff.found(r.id)) pen.draw(piece("staff.relic." + r.id, cut(r)), q.y(((n * 37) % 11 - 5) * .06).scale(.58));
                else pen.draw(piece("staff.label", new Maker() {
                    @Override
                    public void make(Geo g, Random q) {
                        g.skin(SKIN, 0x8E8464).px(-1.6, 0, 3, 1.6, 2, 3.4).skin(SKIN, 0x4C4430).px(-1, 1, 3.4, 1, 1.4, 3.5);
                    }
                }), q);
            }
        }
    }

    /** Where the Seedling has got to when it was not being watched: one way along the pipes for each of these, and further with every stage. */
    private static final class Vine extends Fixture {
        /** From the box, in the room's own measure. */
        private static final double[][][] WAY = {
                {{-1.6, -.9, -1.4}, {-3.2, -.6, -3}, {-4.2, .2, -4.3}, {-4.36, 2.5, -4.4}, {-4.4, 4.9, -4.4}, {-3.4, 5.5, -5.38}, {0, 5.25, -5.36}, {3.4, 5.6, -5.38}, {4.4, 5.2, -4.9}},
                {{1.6, -.9, -1.4}, {3.0, -.6, -3}, {4.2, .2, -4.3}, {4.38, 2.5, -4.36}, {5.0, 4.75, -4.3}, {6.6, 4.8, -6}, {7.2, 4.85, -8.6}, {9, 4.88, -9.2}, {10.7, 4.8, -9.2}, {10.8, 3.4, -9.35}, {10.75, 1.4, -9.35}},
                {{1.6, -.9, 1.2}, {3.6, -.4, 1.2}, {5.2, .05, .4}, {8.4, .05, -.4}, {10.7, .2, .3}, {10.75, 2.6, .4}, {10.85, 2.7, 3.2}, {10.85, 2.75, 6.4}, {10.8, 4.4, 7.5}}};
        private static final double[][] HOW = {{0, .52, 1, 1, 1}, {0, 0, .55, 1, 1}, {0, 0, 0, .62, 1}};

        Vine(Prop p, double x, double y, double z) {
            super(p, x, y, z);
        }

        @Override
        double radius() {
            return 12;
        }

        @Override
        double chest() {
            return 0;
        }

        @Override
        void draw(Living.Pen pen, Place at, float t, float now) {
            final int stage = Staff.stage();
            if (HOW[which][stage] == 0) return;
            pen.draw(piece("staff.vine" + which + stage, new Maker() {
                @Override
                public void make(Geo g, Random q) {
                    double[][] k = new double[WAY[which].length][];
                    for (int i = 0; i < k.length; i++) k[i] = new double[]{WAY[which][i][0] - p.x, WAY[which][i][1] - p.y, WAY[which][i][2] - p.z, (.05 + stage * .022) * (1 - .6 * i / k.length)};
                    double[][] all = curve(64, k), way = java.util.Arrays.copyOf(all, (int) Math.max(4, all.length * HOW[which][stage]));
                    way[way.length - 1][3] = .012;
                    g.skin(ROOT, 0).tube(way, 5);
                    for (int i = 3; i < way.length; i++) {
                        double[] a = way[i];
                        boolean up = a[1] + p.y > 3.4;
                        for (int j = 0; j < (up ? 3 : 1); j++)
                            Potted.leaf(g, a[0] + (q.nextDouble() - .5) * .2, a[1] + (q.nextDouble() - .5) * .16, a[2] + .06, (q.nextDouble() - .5) * 2.6, .1 + q.nextDouble() * .8, .30 + stage * .06 + q.nextDouble() * .16, .24 + stage * .04, Potted.GREEN[q.nextInt(5)]);
                        // What hangs down, hangs down further every time you look.
                        if (up && i % (stage > 2 ? 4 : 6) == 0 && (which != 1 || a[2] + p.z > -8)) {
                            double l = .5 + q.nextDouble() * .3 * stage;
                            g.skin(STEM, 0x6FA648).tube(new double[][]{{a[0], a[1], a[2] + .05, .03}, {a[0] + .05, a[1] - l * .5, a[2] + .1, .025}, {a[0] - .02, a[1] - l, a[2] + .08, .012}}, 4);
                            for (double d = .15; d < l; d += .17) Potted.leaf(g, a[0], a[1] - d, a[2] + .09, d * 14, .7, .28, .2, Potted.GREEN[q.nextInt(5)]);
                        }
                        if (stage > 2 && up && i % 5 == 2) g.skin(PETAL, 0xF2C868).glow(.5).px(a[0] * 16 - 1.6, a[1] * 16 - 2.4, a[2] * 16 + 2, a[0] * 16 + 1.6, a[1] * 16 + .8, a[2] * 16 + 4).glow(0);
                    }
                }
            }), at);
        }
    }

    /** Strung across under the roof by whoever got the job: one bulb for each thing that has been grown, and sockets for the rest. */
    private static final class Bulbs extends Fixture {
        private static final int EACH = 9;
        private static final int[] TINT = {0xFFD080, 0xFF8A50, 0xFFE8B0, 0x9CE0A0, 0xFFB050};

        Bulbs(Prop p, double x, double y, double z) {
            super(p, x, y, z);
        }

        @Override
        double radius() {
            return 6;
        }

        @Override
        double chest() {
            return -1;
        }

        private int lit(int i) {
            // From the middle out, so that few of them do not look like a fault.
            int k = i <= 4 ? (4 - i) * 2 : (i - 4) * 2 - 1;
            return k * 3 + which;
        }

        private static double sag(int i) {
            double u = (i - 4) / 4.7;
            return -.75 * (1 - u * u);
        }

        @Override
        void draw(Living.Pen pen, Place at, float t, float now) {
            if (which > 0 && Staff.bulbs() <= which) return;
            pen.draw(piece("staff.string", new Maker() {
                @Override
                public void make(Geo g, Random q) {
                    double[][] w = new double[19][];
                    for (int i = 0; i < 19; i++) {
                        double u = (i - 9) / 9.;
                        w[i] = new double[]{u * 5.5, -.78 * (1 - u * u), 0, .022};
                    }
                    g.skin(DARK, 0).tube(w, 4);
                    for (int i = 0; i < EACH; i++) g.skin(COPPER, 0).px((i - 4) * 18 - 1, sag(i) * 16 - 2.6, -1, (i - 4) * 18 + 1, sag(i) * 16 + .3, 1);
                }
            }), at);
            for (int i = 0; i < EACH; i++) if (lit(i) < Staff.bulbs()) {
                final int c = TINT[lit(i) % TINT.length];
                pen.draw(piece("staff.bulb" + lit(i) % TINT.length, new Maker() {
                    @Override
                    public void make(Geo g, Random q) {
                        g.skin(SKIN, c).glow(1).px(-1.4, -6, -1.4, 1.4, -2.4, 1.4).px(-.8, -6.8, -.8, .8, -6, .8).skin(SKIN, 0xFFF6D8).px(-.6, -5, -1.6, .6, -3.4, 1.6);
                    }
                }), pen.copy(at).move((i - 4) * 18 / 16., sag(i), 0).z(Math.sin(now * .04 + i * 1.7) * .1));
            }
        }

        @Override
        void shine(List<double[]> glows) {
            for (int i = 0; i < EACH; i++) if (lit(i) < Staff.bulbs()) glow(glows, (i - 4) * 18 / 16., sag(i) - .27, 0, .55);
        }
    }

    // ---- the way down

    /** Folds itself away to the sides as somebody comes. */
    private static final class Gate extends Fixture {
        private float open, last;

        Gate(Prop p, double x, double y, double z) {
            super(p, x, y, z);
        }

        @Override
        void tick(World w) {
            super.tick(w);
            last = open;
            boolean want = off() < 5.5;
            if (want && open < .02f || !want && open > .98f) Minecraft.getMinecraft().theWorld.playSound(x, y + 1, z, Riftfall.ID + ":doors", .5f, want ? 1.1f : .9f, false);
            open = Math.max(0, Math.min(1, open + (want ? .09f : -.06f)));
        }

        /** The one light in the place that is never turned down. */
        @Override
        void shine(List<double[]> glows) {
            glow(glows, 0, 3.55, .5, 1.6);
            double[] b = glows.get(glows.size() - 1);
            glows.set(glows.size() - 1, new double[]{b[0], b[1], b[2], b[3], 2.4, 3.5});
        }

        private static final Maker BAR = new Maker() {
            @Override
            public void make(Geo g, Random q) {
                g.skin(COPPER, 0).px(-.7, 1, -.7, .7, 57, .7).skin(DARK, 0).px(-1, 0, -1, 1, 1.4, 1).px(-1, 56.5, -1, 1, 58, 1);
            }
        };
        /** From the foot of one bar to the head of the next but one, and back. */
        private static final Maker SLAT = new Maker() {
            @Override
            public void make(Geo g, Random q) {
                g.skin(COPPER, 0).px(-.5, -7, -.4, .5, 7, .4);
            }
        };

        @Override
        void draw(Living.Pen pen, Place at, float t, float now) {
            float o = mix(last, open, t);
            o = o * o * (3 - 2 * o);
            double wide = 1.42, gap = wide / 4 * (1 - .84 * o), lean = Math.asin(Math.min(1, gap / .875));
            for (int s = -1; s <= 1; s += 2) for (int i = 0; i <= 4; i++) {
                double x = s * (wide - i * gap);
                pen.draw(piece("staff.gate.bar", BAR), pen.copy(at).move(x, 0, -.08));
                if (i == 4) continue;
                for (int k = 0; k < 4; k++) for (int d = -1; d <= 1; d += 2)
                    pen.draw(piece("staff.gate.slat", SLAT), pen.copy(at).move(x - s * gap / 2, .5 + k * .86, -.08 + d * .03).z(d * lean));
            }
            // Which floor it is on: a brass hand over a half circle. It is always on its way.
            pen.draw(piece("staff.gate.dial", new Maker() {
                @Override
                public void make(Geo g, Random q) {
                    g.skin(COPPER, 0).px(-1, -1, 0, 1, 1, 1).px(-.5, 0, .4, .5, 6, 1);
                }
            }), pen.copy(at).move(1.45, 4.2, .52).scale(.8).z(Math.sin(now * .013) * 1.2));
        }

    }

    // ---- company

    /** Head office sent it. It takes everything on board. */
    private static final class Manager extends Fixture {
        private EntityRiftMob body;

        Manager(Prop p, double x, double y, double z) {
            super(p, x, y, z);
        }

        @Override
        void tick(World w) {
            super.tick(w);
            if (body != null && (body.isDead || body.worldObj != w)) body = null;
            if (body == null && age % 10 == 0) for (Object o : w.loadedEntityList) if (o instanceof EntityRiftMob && ((EntityRiftMob) o).kind == MobKind.DUMMY) body = (EntityRiftMob) o;
        }

        private static final Maker FOOT = new Maker() {
            @Override
            public void make(Geo g, Random q) {
                g.skin(SLATE, 0).lathe(new double[][]{{.5, 0}, {.5, .12}, {.34, .2}}, 10);
                for (int i = 0; i < 5; i++) g.skin(i % 2 == 0 ? COPPER : RUST, 0).lathe(new double[][]{{.2 + i % 2 * .05, .2 + i * .1}, {.2 + i % 2 * .05, .28 + i * .1}}, 8);
            }
        };
        private static final Maker SUIT = new Maker() {
            @Override
            public void make(Geo g, Random q) {
                int suit = 0x56606C;
                // Stuffed with straw and the best intentions.
                g.skin(CLOTH, suit).px(-5.5, 0, -3.5, 5.5, 3, 3.5).px(-6.5, 3, -4, 6.5, 14, 4).px(-8, 13, -3.5, 8, 17, 3.5);
                g.skin(CLOTH, shade(suit, .75)).px(-6.6, 3, 3.9, -2, 15, 4.5).px(2, 3, 3.9, 6.6, 15, 4.5).skin(SKIN, CREAM).px(-2, 5, 3.6, 2, 17, 4.2);
                g.skin(SKIN, 0xC03828).px(-1, 6, 4.2, 1, 15, 4.8).px(-1.4, 14.6, 4.2, 1.4, 16.6, 5).skin(SKIN, CREAM).px(3, 10.6, 4.5, 5.6, 12, 4.8);
                for (int s = -1; s <= 1; s += 2) {
                    g.push();
                    g.at().move(s * 9 / 16., 16 / 16., 0).z(s * .32);
                    g.skin(CLOTH, suit).px(-1.8, -11, -2, 1.8, 0, 2).skin(SKIN, STRAW).px(-1.4, -14, -1.4, 1.4, -11, 1.4).px(-2.1, -12.4, -.6, 2.1, -11.6, .6);
                    g.pop();
                }
                g.skin(SKIN, STRAW).px(-4, -1, -3, -2, 0, -1).px(1, -1.4, 1, 3.5, 0, 3).px(5, 7, 4, 7.4, 8, 5.2);
                // A patch, where somebody meant it.
                g.skin(PATCHWORK, 0).px(-6.7, 5, -4.2, -2, 10, -3.7);
                g.skin(SKIN, 0x8A6A44).px(-13.4, 3.6, 1, -8.4, 10.6, 2).skin(SKIN, CREAM).px(-12.9, 4, 2, -8.9, 10, 2.4).skin(COPPER, 0).px(-11.9, 9.8, 2, -9.9, 11, 2.8);
            }
        };
        private static final Maker HEAD_ = new Maker() {
            @Override
            public void make(Geo g, Random q) {
                g.skin(CLOTH, 0xD8C08C).px(-4, 0, -4, 4, 8.5, 4).px(-3, 8.5, -3, 3, 9.5, 3).skin(SKIN, 0x6A4A2C).px(-4.2, 0, -4.2, 4.2, 1, 4.2);
                // Drawn on, by a colleague.
                g.skin(SKIN, INK).px(-2.8, 4.6, 4, -1.2, 6.4, 4.3).px(1.2, 4.6, 4, 2.8, 6.4, 4.3).px(-2.4, 2.4, 4, 2.4, 3.1, 4.3).px(-3.1, 2.9, 4, -2.3, 3.9, 4.3).px(2.3, 2.9, 4, 3.1, 3.9, 4.3);
                g.skin(SKIN, 0xE8B030).px(-4.8, 8, -4.8, 4.8, 9.4, 6).px(-4.2, 9.4, -4.2, 4.2, 12, 4.2).px(-1, 12, -4, 1, 12.8, 4);
            }
        };

        @Override
        void draw(Living.Pen pen, Place at, float t, float now) {
            float hit = body == null ? 0 : Math.max(0, body.hurtTime - t) / 10f;
            Entity me = Minecraft.getMinecraft().thePlayer;
            double turn = body == null ? 0 : -Math.toRadians(body.renderYawOffset) + Math.toRadians(p.yaw);
            // Away from whoever did it, back past the middle, and so on until it has forgotten.
            double wob = hit * Math.cos((1 - hit) * 9) * .75 + Math.sin(now * .04) * .03, away = me == null ? 0 : Math.atan2(me.posX - x, me.posZ - z) + Math.toRadians(p.yaw);
            double face = me != null && off() < 7 ? away : turn;
            pen.draw(piece("staff.boss.foot", FOOT), at);
            Place up = pen.copy(at).move(0, .2, 0).y(away).x(-wob).y(face - away).move(0, .48, 0);
            pen.draw(piece("staff.boss.suit", SUIT), up);
            pen.draw(piece("staff.boss.head", HEAD_), pen.copy(up).move(0, 17 / 16., 0).x(-wob * .8).z(wob * .5 + Math.sin(now * .03) * .04));
        }
    }

    /** Two eyes, a long way back. They have your form. They have everybody's form. */
    private static final class Clerk extends Fixture {
        private float up, lastUp;

        Clerk(Prop p, double x, double y, double z) {
            super(p, x, y, z);
        }

        @Override
        void tick(World w) {
            super.tick(w);
            Entity me = Minecraft.getMinecraft().thePlayer;
            if (me != null) watch(me.posX, me.posY + 1.5, me.posZ, 1.7, .12f);
            lastUp = up;
            up += ((off() < 5 ? 1 : .35f) - up) * .07f;
        }

        private static final Maker EYE_ = new Maker() {
            @Override
            public void make(Geo g, Random q) {
                g.skin(SKIN, 0xE8E0B0).glow(.75).px(-3, -2.5, 0, 3, 2.5, .6).px(-2, -3.5, 0, 2, 3.5, .6);
            }
        };
        private static final Maker PUPIL = new Maker() {
            @Override
            public void make(Geo g, Random q) {
                g.skin(SKIN, 0xD87A20).glow(.8).px(-1.8, -1.8, .5, 1.8, 1.8, .8).skin(SKIN, 0x100C08).glow(0).px(-.7, -1.6, .8, .7, 1.6, 1);
            }
        };

        @Override
        void draw(Living.Pen pen, Place at, float t, float now) {
            float u = mix(lastUp, up, t), a = mix(lastYaw, yaw, t), b = mix(lastPitch, pitch, t);
            double shut = now % 97 < 5 || now % 211 < 4 ? .1 : 1;
            for (int s = -1; s <= 1; s += 2) {
                Place e = pen.copy(at).move(s * .3 + Math.sin(a) * .25, 1.02 + u * .55, .05).scale(1, shut, 1);
                pen.draw(piece("staff.clerk.eye", EYE_), pen.copy(e).move(0, 0, .18));
                pen.draw(piece("staff.clerk.pupil", PUPIL), pen.copy(e).move(Math.max(-.08, Math.min(.08, Math.sin(a) * .12)), Math.max(-.05, Math.min(.05, b * .1)), .185));
            }
            int n = Math.min(99, Staff.complaints());
            // How many are on file.
            final String s = (n < 10 ? "0" : "") + n;
            pen.draw(piece("staff.clerk.count" + s, new Maker() {
                @Override
                public void make(Geo g, Random q) {
                    g.skin(DARK, 0).px(24, 26, 0, 33, 35, 3).skin(COPPER, 0).px(23.5, 35, 0, 33.5, 36, 3.6).px(23.5, 25, 0, 33.5, 26, 3.6);
                    g.skin(SKIN, 0xF06030).glow(1);
                    Lettering.line(g, s, 28.6 / 16, 28 / 16., 3.2 / 16, .038);
                }
            }), at);
        }
    }

    /** Has been told to do the floor round the plant, and will. */
    private static final class Polisher extends Fixture {
        Polisher(Prop p, double x, double y, double z) {
            super(p, x, y, z);
        }

        private double where(float now) {
            return now * .011 % (Math.PI * 2);
        }

        private static final Maker BODY_ = new Maker() {
            @Override
            public void make(Geo g, Random q) {
                // Driving towards +z.
                g.skin(SKIN, OXBLOOD).lathe(new double[][]{{.34, .1}, {.36, .22}, {.26, .34}}, 8).skin(COPPER, 0).lathe(new double[][]{{.38, .06}, {.38, .12}}, 8);
                g.skin(SKIN, CREAM).px(-2, 5.5, -2.5, 2, 7, 1.5).skin(GLOW, 0).glow(1).px(-1.4, 3, 5, 1.4, 4.6, 6).glow(0);
                for (int s = -1; s <= 1; s += 2) g.skin(STEM, 0x7AA050).tube(new double[][]{{s * .1, .4, .1, .02}, {s * .15, .62, .22, .02}}, 4).skin(SKIN, CREAM).px(s * 2.4 - .9, 9.6, 3, s * 2.4 + .9, 11.4, 4.6).skin(SKIN, INK).px(s * 2.4 - .4, 10.1, 4.5, s * 2.4 + .4, 11, 4.8);
            }
        };
        private static final Maker BRUSH = new Maker() {
            @Override
            public void make(Geo g, Random q) {
                g.skin(SKIN, STRAW);
                for (int i = 0; i < 10; i++) {
                    g.push();
                    g.at().y(i * .628);
                    g.px(-.7, 0, 5, .7, 1.4, 8.4);
                    g.pop();
                }
            }
        };

        @Override
        void draw(Living.Pen pen, Place at, float t, float now) {
            double a = where(now), r = 2.55 + Math.sin(a * 3) * .12;
            Place q = pen.copy(at).move(Math.cos(a) * r, 0, Math.sin(a) * r).y(-a);
            // It stops and backs up where the tile is loose.
            pen.draw(piece("staff.polisher.brush", BRUSH), pen.copy(q).y(now * .5));
            pen.draw(piece("staff.polisher", BODY_), pen.copy(q).y(Math.sin(now * .11) * .12).move(0, Math.abs(Math.sin(now * .4)) * .015, 0));
        }

        @Override
        void shine(List<double[]> glows) {
            double a = where(ClientState.now()), r = 2.75;
            glows.add(new double[]{x + Math.cos(a + .1) * r, y + .25, z + Math.sin(a + .1) * r, .7});
        }
    }

    /** The internal post. It goes round and round, and nobody has ever seen it arrive. */
    private static final class Post extends Fixture {
        Post(Prop p, double x, double y, double z) {
            super(p, x, y, z);
        }

        @Override
        double radius() {
            return 13;
        }

        /** Behind the signs at the lift's end, which have to be read. */
        private static final double[][] WAY = {{-10.4, .05, -10.3}, {-10.4, .05, 9.55}, {10.4, .05, 9.55}, {10.4, .05, -10.3}};
        private static final Maker TUBE = new Maker() {
            @Override
            public void make(Geo g, Random q) {
                for (int i = 0; i < 4; i++) {
                    double[] a = WAY[i], b = WAY[(i + 1) % 4];
                    double dx = b[0] - a[0], dz = b[2] - a[2], l = Math.hypot(dx, dz);
                    for (int s = -1; s <= 1; s += 2) {
                        g.skin(COPPER, 0).tube(new double[][]{{a[0], a[1] + s * .14, a[2], .025}, {b[0], b[1] + s * .14, b[2], .025}}, 4);
                    }
                    for (double d = .4; d < l; d += 1.6) {
                        g.push();
                        g.at().move(a[0] + dx * d / l, a[1], a[2] + dz * d / l);
                        g.skin(COPPER, 0).box(.12, .36, .12).skin(DARK, 0).block(-.025, .1, -.025, .025, .7, .025);
                        g.pop();
                    }
                }
            }
        };
        private static final Maker CAN = new Maker() {
            @Override
            public void make(Geo g, Random q) {
                g.skin(SKIN, OXBLOOD).px(-1.7, -1.7, -4, 1.7, 1.7, 4).skin(COPPER, 0).px(-2, -2, -5, 2, 2, -4).px(-2, -2, 4, 2, 2, 5).skin(SKIN, CREAM).px(-1.9, -1, -2, 1.9, 1, 2);
            }
        };

        @Override
        void draw(Living.Pen pen, Place at, float t, float now) {
            pen.draw(piece("staff.post", TUBE), at);
            for (int k = 0; k < 2; k++) {
                // It rushes a while, and then waits at a joint to be let through.
                double u = now * .0021 + k * .43, whole = Math.floor(u * 8), part = u * 8 - whole, v = (whole + Math.min(1, part * 2.4)) / 8 % 1 * 4;
                int i = (int) v % 4;
                double[] a = WAY[i], b = WAY[(i + 1) % 4];
                double f = v - Math.floor(v);
                pen.draw(piece("staff.post.can", CAN), pen.copy(at).move(a[0] + (b[0] - a[0]) * f, a[1], a[2] + (b[2] - a[2]) * f).y(Math.atan2(b[0] - a[0], b[2] - a[2])));
            }
        }
    }

    /** Has something to say about your last shift. */
    private static final class Horn extends Fixture {
        private float loud, lastLoud;

        Horn(Prop p, double x, double y, double z) {
            super(p, x, y, z);
        }

        @Override
        void tick(World w) {
            super.tick(w);
            Entity me = Minecraft.getMinecraft().thePlayer;
            boolean on = Staff.speaking();
            lastLoud = loud;
            loud += ((on ? 1 : 0) - loud) * .2f;
            if (me != null && on) watch(me.posX, me.posY + 1.5, me.posZ, 0, .1f);
            else turn(.2f, -.2f, .03f);
            yaw = Math.max(-1, Math.min(1, yaw));
        }

        private static final Maker ARM = new Maker() {
            @Override
            public void make(Geo g, Random q) {
                g.skin(COPPER, 0).px(-3, -4, -1.6, 3, 4, 0).px(-1, -1, 0, 1, 1, 9);
            }
        };
        private static final Maker HORN_ = new Maker() {
            @Override
            public void make(Geo g, Random q) {
                g.push();
                g.at().x(Math.PI / 2);
                g.skin(DARK, 0).lathe(new double[][]{{.16, -.12}, {.18, .1}}, 8);
                g.skin(SKIN, 0x8FA898).lathe(new double[][]{{.10, .1}, {.13, .25}, {.24, .45}, {.46, .66}}, 10);
                g.skin(COPPER, 0).lathe(new double[][]{{.48, .64}, {.48, .70}}, 10);
                g.pop();
                g.skin(DARK, 0).px(-5, -5, 11.2, 5, 5, 11.5).px(-6.5, -3, 11.2, 6.5, 3, 11.5).px(-3, -6.5, 11.2, 3, 6.5, 11.5);
                g.skin(COPPER, 0).px(-1.6, -1.6, 9, 1.6, 1.6, 13);
            }
        };

        @Override
        void draw(Living.Pen pen, Place at, float t, float now) {
            float l = mix(lastLoud, loud, t);
            double k = 1 + l * .14 * Math.abs(Math.sin(now * 1.3)) * (.5 + .5 * Math.sin(now * .37));
            pen.draw(piece("staff.horn.arm", ARM), at);
            pen.draw(piece("staff.horn", HORN_), pen.copy(at).move(0, 0, .56).y(mix(lastYaw, yaw, t)).x(-mix(lastPitch, pitch, t)).scale(k, k, 1));
        }
    }

    /** Has just boiled. */
    private static final class Urn extends Fixture {
        Urn(Prop p, double x, double y, double z) {
            super(p, x, y, z);
        }

        private static final Maker BODY_ = new Maker() {
            @Override
            public void make(Geo g, Random q) {
                g.skin(DARK, 0).px(-5, 0, -5, 5, 1.5, 5).skin(COPPER, 0).lathe(new double[][]{{.36, .09}, {.40, .2}, {.40, .9}, {.30, 1.02}, {.10, 1.08}}, 10);
                g.skin(CERAMIC, 0).lathe(new double[][]{{.42, .28}, {.42, .34}}, 10).lathe(new double[][]{{.42, .82}, {.42, .88}}, 10);
                g.skin(DARK, 0).px(-1, 17, -1, 1, 19, 1).skin(COPPER, 0).px(-.8, 5, 6, .8, 6.4, 9).px(-.6, 3.6, 8, .6, 5, 9).skin(DARK, 0).px(-.4, 6.4, 7, .4, 8.4, 7.8);
                g.skin(GLASS, 0).px(-1.2, 7.5, 6.2, 1.2, 12.5, 6.8);
            }
        };
        private static final Maker PUFF = new Maker() {
            @Override
            public void make(Geo g, Random q) {
                g.skin(SKIN, 0xC8C4B4).glow(.12).px(-1.5, -1.5, -1.5, 1.5, 1.5, 1.5);
            }
        };
        private static final Maker LID = new Maker() {
            @Override
            public void make(Geo g, Random q) {
                g.skin(COPPER, 0).lathe(new double[][]{{.32, 0}, {.20, .08}}, 8);
            }
        };

        @Override
        void draw(Living.Pen pen, Place at, float t, float now) {
            pen.draw(piece("staff.urn", BODY_), at);
            pen.draw(piece("staff.urn.lid", LID), pen.copy(at).move(0, 1.0 + Math.max(0, Math.sin(now * .9)) * .03, 0).z(Math.sin(now * 1.7) * .03));
            for (int i = 0; i < 6; i++) {
                double u = (now * .018 + i / 6.) % 1, k = Math.sin(u * Math.PI);
                pen.draw(piece("staff.urn.puff", PUFF), pen.copy(at).move(Math.sin(u * 5 + i * 2) * .10, 1.12 + u * 1.1, .1 + Math.cos(u * 4 + i) * .08).scale(Math.max(.02, k * (.5 + u * .7))));
            }
        }
    }

    /** What time it is, and how many times you have come in. */
    private static final class Punch extends Fixture {
        Punch(Prop p, double x, double y, double z) {
            super(p, x, y, z);
        }

        private static final Maker FACE = new Maker() {
            @Override
            public void make(Geo g, Random q) {
                g.push();
                g.at().move(0, 0, .25).x(Math.PI / 2);
                g.skin(COPPER, 0).lathe(new double[][]{{.48, 0}, {.48, .1}}, 12).skin(SKIN, CREAM).lathe(new double[][]{{.40, .1}, {.40, .13}}, 12);
                g.pop();
                for (int i = 0; i < 12; i++) {
                    g.push();
                    g.at().move(0, 0, 7 / 16.).z(i * .5236);
                    g.skin(SKIN, i % 3 == 0 ? 0xA03020 : INK).px(-.5, i % 3 == 0 ? 3.9 : 4.6, 0, .5, 5.7, .3);
                    g.pop();
                }
                g.skin(COPPER, 0).px(-2, -21, 1, 2, -12, 3);
            }
        };

        private static Maker hand(final double l, final double w) {
            return new Maker() {
                @Override
                public void make(Geo g, Random q) {
                    g.skin(SKIN, INK).px(-w, -1, 0, w, l, .3);
                }
            };
        }

        @Override
        void draw(Living.Pen pen, Place at, float t, float now) {
            Place q = pen.copy(at).move(0, 1.1, 0);
            pen.draw(piece("staff.clock", FACE), q);
            // Four, more or less, however long you look at it.
            double tick = Math.floor(now / 20) * .1047 + Math.min(1, now % 20 / 2) * .1047;
            pen.draw(piece("staff.clock.hour", hand(3, .6)), pen.copy(q).move(0, 0, .46).z(-2.09));
            pen.draw(piece("staff.clock.minute", hand(4.8, .4)), pen.copy(q).move(0, 0, .48).z(Math.sin(tick) * .1));
            pen.draw(piece("staff.clock.pendulum", new Maker() {
                @Override
                public void make(Geo g, Random q) {
                    g.skin(COPPER, 0).px(-.4, -14, 0, .4, 0, .5).px(-2, -17, -.3, 2, -13, .8);
                }
            }), pen.copy(q).move(0, -.4, .30).z(Math.sin(now * .157) * .22));
            // One card for every shift, until there is no more room in the rack.
            final int n = Math.min(48, Staff.shifts());
            if (n > 0) pen.draw(piece("staff.cards" + n, new Maker() {
                @Override
                public void make(Geo g, Random q) {
                    for (int i = 0; i < n; i++) {
                        double x = i % 4 * 3.8 - 7.3 + (i < 24 ? -21 : 21), y = 16.4 + (5 - i % 24 / 4) * 4.6 - 38.4, z = 3.2 + (i * 5 % 3) * .4;
                        g.skin(SKIN, new int[]{CREAM, 0xD8B888, 0xB8C8B0}[i % 3]).px(x, y, z, x + 3.2, y + 5 + i * 7 % 3 * .4, z + .4);
                    }
                }
            }), q);
        }
    }

    /** From a pipe nobody will own up to. */
    private static final class Drip extends Fixture {
        private static final int EVERY = 54;

        Drip(Prop p, double x, double y, double z) {
            super(p, x, y, z);
        }

        @Override
        void tick(World w) {
            super.tick(w);
            if (age % EVERY == 18 && off() < 12) w.playSound(x, y + .5, z, Riftfall.ID + ":drip", .25f, 1.1f, false);
        }

        private static final Maker DROP = new Maker() {
            @Override
            public void make(Geo g, Random q) {
                g.skin(SKIN, 0x9CCCC4).glow(.3).px(-.6, 0, -.6, .6, 2.2, .6);
            }
        };

        @Override
        void draw(Living.Pen pen, Place at, float t, float now) {
            float a = (age % EVERY + t) / 18;
            if (a < 1) pen.draw(piece("staff.drop", DROP), pen.copy(at).move(0, 4.7 - 4.3 * a * a, 0));
            else if (a < 1.5) for (int i = 0; i < 4; i++) {
                double u = (a - 1) * 2, d = u * .22;
                pen.draw(piece("staff.drop", DROP), pen.copy(at).move((i % 2 * 2 - 1) * d, .42 + Math.sin(u * Math.PI) * .28, (i / 2 * 2 - 1) * d).scale(.6));
            }
        }
    }
}
