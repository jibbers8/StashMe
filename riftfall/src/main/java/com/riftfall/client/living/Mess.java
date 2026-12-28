package com.riftfall.client.living;

import com.riftfall.core.Prop;
import com.riftfall.core.StaffRoom;

import java.util.Random;

import static com.riftfall.client.living.Flora.*;
import static com.riftfall.client.living.Geo.*;

/** What the Staff Room is furnished with. All of it was somebody's once, and none of it matches. */
final class Mess {
    static final int CREAM = 0xE8DDB8, OXBLOOD = 0x8C3626, BOTTLE = 0x2C7058, MUSTARD = 0xC48A2C, INK = 0x2A2E30, NAVY = 0x34506C, STRAW = 0xE0B060;

    private Mess() {}

    static void grow(Geo g, Random q, Prop p) {
        // Tiles do not breathe. What is screwed to them had better not either.
        g.hang(0);
        switch (p.kind) {
            case StaffRoom.TABLE: table(g, q); break;
            case StaffRoom.ARMCHAIR: armchair(g, q, p.x < -8); break;
            case StaffRoom.KITCHEN: kitchen(g, q); break;
            case StaffRoom.TOOLS: tools(g); break;
            case StaffRoom.MANTEL: mantel(g, q); break;
            case StaffRoom.DESK: desk(g, q); break;
            case StaffRoom.BOARD: board(g, q); break;
            case StaffRoom.CARDS: cards(g); break;
            case StaffRoom.LOST: lost(g, q); break;
            case StaffRoom.STREET: street(g, q); break;
            case StaffRoom.CAGE: cage(g, q); break;
            case StaffRoom.MAT: mat(g, q); break;
            case StaffRoom.KERB: kerb(g, q); break;
            case StaffRoom.GIRDER: girder(g); break;
            case StaffRoom.RUN: run(g, q, p.path); break;
            case StaffRoom.STRAY: stray(g, q); break;
            case StaffRoom.BUCKET: bucket(g); break;
            case StaffRoom.RUG: rug(g); break;
            case StaffRoom.WET: wet(g); break;
            default:
        }
    }

    static void mug(Geo g, double x, double y, double z, int rgb) {
        g.push();
        g.at().move(x / 16, y / 16, z / 16);
        g.skin(SKIN, rgb).px(-1.5, 0, -1.5, 1.5, 4, 1.5).px(1.5, 1, -.5, 2.5, 3, .5);
        g.skin(SKIN, 0x4A2A16).px(-1, 4, -1, 1, 4.05, 1);
        g.pop();
    }

    /** Paper with something typed on it. */
    static void paper(Geo g, double x, double y, double z, double w, double h, int rgb, double lean, int lines) {
        g.push();
        g.at().move(x / 16, y / 16, z / 16).z(lean);
        g.skin(SKIN, rgb).px(0, 0, 0, w, h, .25);
        for (int i = 0; i < lines; i++) g.skin(SKIN, shade(rgb, i == 0 ? .3 : .55)).px(1, h - 2.4 - i * 1.6, .25, w - 1 - (i * 5 + (int) w) % 4, h - 1.6 - i * 1.6, .3);
        g.pop();
    }

    private static void chair(Geo g, double x, double z, double turn, int rgb) {
        g.push();
        g.at().move(x / 16, 0, z / 16).y(turn);
        g.skin(DARK, 0);
        for (int i = 0; i < 4; i++) g.px(i % 2 == 0 ? -5 : 4, 0, i < 2 ? -5 : 4, i % 2 == 0 ? -4 : 5, i < 2 ? 17 : 8, i < 2 ? -4 : 5);
        g.skin(SKIN, rgb).px(-5.5, 8, -5.5, 5.5, 9.5, 5.5).px(-5.5, 12, -5.6, 5.5, 18, -4.4);
        g.pop();
    }

    private static void table(Geo g, Random q) {
        g.skin(COPPER, 0);
        for (int i = 0; i < 4; i++) g.px(i % 2 == 0 ? -22 : 20, 0, i < 2 ? -13 : 11, i % 2 == 0 ? -20 : 22, 14, i < 2 ? -11 : 13);
        // Oilcloth, in checks, hanging over at both sides.
        for (int i = 0; i < 12; i++) for (int j = 0; j < 7; j++) {
            boolean lit = (i + j) % 2 == 0;
            g.skin(SKIN, lit ? CREAM : 0xA8402E).px(-24 + i * 4, 14, -14 + j * 4, -20 + i * 4, 15, -10 + j * 4);
            if (j == 0 || j == 6) g.px(-24 + i * 4, 10 + (i * 7 + j) % 3 * .5, j == 0 ? -14.5 : 14, -20 + i * 4, 15, j == 0 ? -14 : 14.5);
        }
        // The pot. It has a cosy, which is a compliment to nobody.
        g.push();
        g.at().move(-.15, 15 / 16., -.1);
        g.skin(CLOTH, BOTTLE).px(-4, 0, -4, 4, 6, 4).skin(CLOTH, MUSTARD).px(-4.3, 2, -4.3, 4.3, 3.5, 4.3).px(-3, 6, -3, 3, 7.5, 3).skin(SKIN, CREAM).px(-1, 7.5, -1, 1, 9, 1);
        g.skin(SKIN, 0x7A4A34).px(4, 2, -1, 7, 3.5, 1).px(6, 3.5, -1, 7.5, 5.5, 1).px(-7, 1.5, -.75, -4, 2.5, .75).px(-7, 2.5, -.75, -6, 5, .75).px(-7, 5, -.75, -4, 6, .75);
        g.pop();
        int[] cups = {CREAM, NAVY, OXBLOOD, MUSTARD};
        for (int i = 0; i < 4; i++) mug(g, new double[]{-17, -9, 9, 18}[i], 15, new double[]{4, -9, 8, -6}[i], cups[i]);
        g.skin(SKIN, CREAM).px(10, 15, -9, 16, 15.6, -3).skin(SKIN, 0xB0793E).px(11, 15.6, -8, 15, 17, -5).skin(SKIN, 0x6E9A3C).px(11, 16, -8.3, 15, 16.5, -5);
        // A paper, open at the crossword, which has one answer in it.
        g.push();
        g.at().move(.35, 15.1 / 16, .35).y(.35);
        g.skin(SKIN, 0xC8C2A8).px(-6, 0, -4, 0, .5, 4).px(.3, 0, -4, 6, .5, 4).skin(SKIN, INK).px(-5, .5, -3.4, -1, .6, -2.4).px(1, .5, -3, 5, .6, 1);
        g.skin(SKIN, CREAM).px(2, .6, -2, 4, .7, -1).px(3, .6, -1, 4, .7, 0);
        g.pop();
        for (int i = 0; i < 3; i++) {
            g.push();
            g.at().move(-.7 + i * .16, 15.1 / 16, .45).y(i * .5 - .4);
            g.skin(SKIN, i == 1 ? 0xB8402E : CREAM).px(-1.5, 0, -2, 1.5, .3 + i * .1, 2);
            g.pop();
        }
        chair(g, 17, 23, Math.PI - .35, BOTTLE);
        chair(g, -31, -2, 1.7, MUSTARD);
    }

    private static void armchair(Geo g, Random q, boolean other) {
        int c = other ? 0x7C5A3A : BOTTLE, d = shade(c, .7);
        g.skin(DARK, 0).px(-10, 0, -8, -8, 3, -6).px(8, 0, -8, 10, 3, -6).px(-10, 0, 8, -8, 3, 10).px(8, 0, 8, 10, 3, 10);
        g.skin(CLOTH, c).px(-11, 3, -9, 11, 9, 10).px(-13, 3, -8, -8, 14, 10).px(8, 3, -8, 13, 14, 10);
        g.skin(CLOTH, shade(c, 1.12)).px(-13.5, 14, -8, -7.5, 16, 10.5).px(7.5, 14, -8, 13.5, 16, 10.5);
        g.skin(CLOTH, c).px(-11, 8, -11, 11, 28, -6).skin(CLOTH, shade(c, 1.15)).px(-12, 28, -11.5, 12, 30, -5.5);
        g.skin(CLOTH, d).px(-13, 16, -11, -10, 27, -2).px(10, 16, -11, 13, 27, -2);
        g.skin(PATCHWORK, 0).px(-8, 9, -6, 8, 11.5, 10.5);
        for (int i = 0; i < 6; i++) g.skin(SKIN, d).px(-7 + i % 3 * 6, 16 + i / 3 * 6, -6, -5.5 + i % 3 * 6, 17.5 + i / 3 * 6, -5.4);
        // Horsehair, coming out to see who it is.
        g.skin(SKIN, STRAW).px(9, 6, 10, 12, 8, 11).px(10, 8, 10, 11, 9.5, 11.5);
        if (other) {
            g.push();
            g.at().move(.95, 0, .1);
            g.skin(WOOD, 0).px(-5, 0, -5, 5, 12, 5).skin(DARK, 0).px(-4, 2, 5, 4, 5, 5.2).px(-4, 7, 5, 4, 10, 5.2);
            mug(g, 1, 12, 1, CREAM);
            g.skin(SKIN, OXBLOOD).px(-4, 12, -4, 0, 13, 1).skin(SKIN, NAVY).px(-4, 13, -3.6, .3, 14, 1.4);
            g.pop();
        }
    }

    private static void kitchen(Geo g, Random q) {
        // Cupboards, each painted in whatever was left.
        int[] doors = {0x6E8E78, 0x6E8E78, 0xC0AC78, 0x6E8E78};
        g.skin(DARK, 0).px(-39, 0, 0, 39, 2, 12);
        for (int i = 0; i < 4; i++) {
            double x = -39 + i * 19.5;
            g.skin(SKIN, doors[i]).px(x, 2, 0, x + 19, 14, 13).skin(SKIN, shade(doors[i], .7)).px(x + 1, 3, 13, x + 18, 13, 13.4).skin(SKIN, doors[i]).px(x + 2.5, 4.5, 13.2, x + 16.5, 11.5, 13.7);
            g.skin(COPPER, 0).px(x + 14, 11.6, 13.5, x + 17, 12.6, 14.6);
        }
        g.skin(CERAMIC, 0).px(-40, 14, 0, 40, 16, 14.5);
        // A sink, with what everybody said they would do later.
        g.skin(SKIN, CREAM).px(-14, 16, 1, 6, 18, 3).px(-14, 16, 12, 6, 18, 14).px(-14, 16, 3, -12, 18, 12).px(4, 16, 3, 6, 18, 12).skin(DARK, 0).px(-12, 16, 3, 4, 16.2, 12);
        for (int i = 0; i < 6; i++) g.skin(SKIN, i % 2 == 0 ? CREAM : 0x9CB4B0).px(-9 + i % 2, 16.2 + i * 1.3, 4 + i % 3 * .6, -2 + i % 2, 17.3 + i * 1.3, 11);
        g.skin(COPPER, 0).px(-4, 18, 1, -3, 28, 2).px(-4, 27, 2, -3, 28, 7).px(-4, 25, 6, -3, 27, 7).px(-6.5, 21, .5, -.5, 22, 2.5);
        // Its shelf, and hooks under it with a mug for everybody and one more.
        g.skin(WOOD, 0).px(-38, 33, 0, 8, 35, 8);
        for (int i = 0; i < 7; i++) {
            g.push();
            g.at().move((-34 + i * 6) / 16., 26.5 / 16, 5 / 16.).z(.25);
            mug(g, 0, 0, 0, new int[]{0x4F8FE0, 0xD0392E, 0x57B04A, 0x7A4FB5, 0xF08A24, 0x38C6C6, 0x15181A}[i]);
            g.pop();
            g.skin(COPPER, 0).px(-34.5 + i * 6, 30, 4.5, -33.5 + i * 6, 33, 5.5);
        }
        int[] tins = {OXBLOOD, BOTTLE, MUSTARD, NAVY, CREAM};
        for (int i = 0; i < 5; i++) {
            double x = -36 + i * 8.5, h = 6 + i * 5 % 4;
            g.skin(SKIN, tins[i]).px(x, 35, 1, x + 6, 35 + h, 7).skin(SKIN, shade(tins[i], .6)).px(x - .3, 34.7 + h, .7, x + 6.3, 36 + h, 7.3).skin(SKIN, i == 4 ? OXBLOOD : CREAM).px(x + 1, 37, 7, x + 5, 39.5, 7.3);
        }
        g.skin(SKIN, INK).px(-36, 48, 0, 6, 56, 2).skin(SKIN, CREAM);
        Lettering.line(g, "WASH YOUR OWN", -.94, 3.1, .14, .034);
        // The one ring that works.
        g.skin(DARK, 0).px(-37, 16, 2, -21, 17, 13).skin(RUST, 0).px(-33, 17, 4, -25, 18, 11);
        for (int i = 0; i < 4; i++) g.skin(SKIN, 0x5AB0E8).glow(1).px(-32 + i * 1.8, 18, 5 + i % 2 * 4, -31 + i * 1.8, 20, 6 + i % 2 * 4);
        g.glow(0);
        g.push();
        g.at().move(-29 / 16., 20 / 16., 7.5 / 16);
        g.skin(SKIN, 0x4A6C88).px(-5, 0, -5, 5, 5, 5).skin(SKIN, 0x5C82A0).px(-6, 1, -4, 6, 4, 4).px(-3, 5, -3, 3, 6, 3).skin(DARK, 0).px(-1, 6, -1, 1, 7.5, 1).px(-6, 9, -.7, 6, 10, .7).px(-6, 4, -.7, -5, 9, .7).px(5, 4, -.7, 6, 9, .7);
        g.pop();
    }

    /** A lamp on a bent arm, over whatever it was put up to show. */
    private static void swanNeck(Geo g, double x, double y) {
        g.skin(COPPER, 0).px(x - 1.5, y, 0, x + 1.5, y + 5, 1.5).px(x - .5, y + 3, 1.5, x + .5, y + 4, 12).px(x - .5, y + 1, 11, x + .5, y + 4, 12);
        g.skin(SKIN, BOTTLE).px(x - 2, y, 9.5, x + 2, y + 2, 13.5).px(x - 3.5, y - 1.6, 8, x + 3.5, y, 15).skin(GLOW, 0).glow(1).px(x - 2.5, y - 2.4, 9, x + 2.5, y - 1.6, 14).glow(0);
    }

    private static void tools(Geo g) {
        g.skin(WOOD, 0).px(-76, 9, -.5, 76, 71, 1).skin(SKIN, 0x2E4A44);
        for (int i = 0; i < 9; i++) g.px(-74 + i * 16.5, 11, 1, -58.4 + i * 16.5, 69, 1.6);
        g.skin(COPPER, 0).px(-76, 69, 1, 76, 71, 3).px(-76, 9, 1, 76, 11, 3).px(-76, 11, 1, -74, 69, 3).px(74, 11, 1, 76, 69, 3);
        g.skin(SKIN, CREAM);
        Lettering.line(g, "PUT IT BACK", 0, 3.98, .125, .045);
        for (int s = -1; s <= 1; s += 2) swanNeck(g, s * 36, 72);
        g.skin(DARK, 0).px(-76, 0, 0, 76, 2, 6).skin(WOOD, 0).px(-74, 2, 0, 74, 4, 8);
        for (int i = 0; i < 5; i++) g.skin(i % 2 == 0 ? RUST : VERDIGRIS, 0).px(-66 + i * 29, 4, 1, -52 + i * 29 + i % 2 * 6, 8 + i % 2, 7).skin(COPPER, 0).px(-61 + i * 29, 8 + i % 2, 3, -57 + i * 29, 9.5 + i % 2, 5);
    }

    private static void mantel(Geo g, Random q) {
        g.skin(WOOD, 0).px(-73, 2, 0, 73, 17, 12).skin(DARK, 0).px(-72, 0, 0, 72, 2, 10);
        for (int i = 0; i < 9; i++) {
            double x = -72 + i * 16;
            g.skin(SHELF, 0).px(x + 2, 4, 12, x + 14, 15, 12.8);
            g.skin(COPPER, 0).px(x + 7, 12, 12.8, x + 9, 13.6, 14);
            // What each is for. Nobody has been told to expect all of them.
            g.skin(COPPER, 0).px(x + 4, 17.6, 15, x + 12, 19.6, 15.4).skin(SKIN, 0x1C1208);
            Lettering.line(g, String.valueOf(i + 1), (x + 8) / 16, 17.75 / 16, .968, .0145);
        }
        g.skin(WOOD, 0).px(-75, 17, 0, 75, 20, 15);
        // Nine boxes, lined, open to the front.
        g.skin(CLOTH, 0x54201C).px(-72, 20, 0, 72, 47, 1);
        for (int i = 0; i <= 9; i++) g.skin(WOOD, 0).px(-73 + i * 16, 20, 0, -71 + i * 16, 47, 11);
        g.skin(WOOD, 0).px(-75, 47, 0, 75, 50, 13).px(-70, 50, 0, 70, 59, 8).skin(COPPER, 0).px(-70, 59, 0, 70, 60, 9).px(-70, 50, 8, 70, 50.6, 8.6);
        for (int s = -1; s <= 1; s += 2) swanNeck(g, s * 50, 60);
        g.skin(SKIN, STRAW).glow(.6);
        Lettering.line(g, "IN MEMORY OF MANAGEMENT", 0, 3.22, .51, .05);
        g.glow(0);
    }

    private static void desk(Geo g, Random q) {
        g.skin(SHELF, 0).px(-24, 0, 0, 24, 14, 13).skin(DARK, 0).px(-24, 0, 13, 24, 2, 13.3);
        for (int i = 0; i < 6; i++) g.skin(WOOD, 0).px(-23 + i * 8, 3, 13, -17 + i * 8, 13, 13.8);
        g.skin(WOOD, 0).px(-26, 14, 0, 26, 16, 15);
        // The hatch, and as much of the dark behind it as they let you see.
        g.skin(DARK, 0).px(-20, 16, 0, 20, 40, .4);
        g.skin(COPPER, 0).px(-23, 16, 0, -20, 44, 4).px(20, 16, 0, 23, 44, 4).px(-23, 41, 0, 23, 44, 4);
        for (int i = 0; i < 4; i++) g.skin(VERDIGRIS, 0).px(-20, 38.5 - i * 2.6, .5, 20, 41 - i * 2.6, 3 - (i % 2) * .6);
        g.skin(SKIN, INK).px(-27, 45, 0, 27, 55, 3).skin(COPPER, 0).px(-28, 44, 0, 28, 45, 3.6).px(-28, 55, 0, 28, 56, 3.6);
        g.skin(SKIN, STRAW).glow(.55);
        Lettering.line(g, "COMPLAINTS", 0, 2.93, .2, .048);
        g.glow(0);
        // Forms, a spike for them, and what you are to write with if it has not dried up.
        for (int i = 0; i < 8; i++) g.skin(SKIN, i % 3 == 2 ? 0xD8A8A0 : CREAM).px(8 + i % 3 * .5, 16 + i * .45, 5 + i % 2 * .4, 15 + i % 3 * .5, 16.5 + i * .45, 14 + i % 2 * .4);
        g.skin(DARK, 0).px(-17, 16, 7, -12, 17, 12).skin(COPPER, 0).px(-14.8, 17, 9.2, -14.2, 25, 9.8);
        for (int i = 0; i < 4; i++) g.skin(SKIN, i == 2 ? 0xD8A8A0 : CREAM).px(-17 + i % 2, 18 + i * 1.5, 7 + i % 2, -12 + i % 2, 18.4 + i * 1.5, 12);
        g.skin(SKIN, NAVY).px(-5, 16, 11, 0, 16.8, 11.8);
    }

    private static void board(Geo g, Random q) {
        g.skin(WOOD, 0).px(-30, 15, 0, 30, 49, 1.5).skin(SKIN, 0x9C7440).px(-28, 17, 1.4, 28, 47, 1.8);
        g.skin(SKIN, INK).px(-14, 47, 1.5, 14, 55, 3).skin(SKIN, CREAM);
        Lettering.line(g, "NOTICES", 0, 2.99, .19, .036);
        paper(g, -25, 30, 1.8, 13, 15, CREAM, .04, 7);
        paper(g, -9, 27, 1.8, 17, 18, 0xF0D070, -.02, 3);
        g.skin(SKIN, 0x7A2A18);
        Lettering.line(g, "TODAY", -.02, 2.35, .137, .028);
        paper(g, 12, 33, 1.8, 12, 12, 0xBFD0C0, -.07, 5);
        paper(g, -26, 18, 1.8, 11, 10, 0xE0A890, .08, 4);
        paper(g, -11, 18, 1.8, 9, 7, CREAM, -.12, 3);
        paper(g, 2, 18.5, 1.8, 10, 7, 0xA8C0D0, .06, 3);
        paper(g, 15, 18, 1.8, 11, 13, CREAM, .03, 6);
        for (int i = 0; i < 7; i++) g.skin(SKIN, i % 2 == 0 ? 0xD03A28 : 0x3E8E5A).px(new double[]{-19, -1, 17, -21, -7, 6, 20}[i], new double[]{43.5, 44, 43, 27, 24, 24.5, 30}[i], 2, new double[]{-18, 0, 18, -20, -6, 7, 21}[i], new double[]{44.5, 45, 44, 28, 25, 25.5, 31}[i], 3);
        // Red string. Somebody has been putting two and two together.
        g.skin(SKIN, 0xC03020).tube(new double[][]{{-19 / 16., 43 / 16., .17, .012}, {-6.5 / 16, 24 / 16., .17, .012}, {6 / 16., 24.5 / 16, .17, .012}, {20 / 16., 30.5 / 16, .17, .012}}, 4);
        g.skin(COPPER, 0).px(-13, 58, 0, 13, 59.5, 5).px(-12, 57, 3, 12, 58, 6).skin(GLOW, 0).glow(1).px(-11, 56.6, 3.4, 11, 57.2, 5.4).glow(0);
    }

    private static void cards(Geo g) {
        // The clock is alive, so it is not here. This is what it punches.
        for (int s = -1; s <= 1; s += 2) {
            double x = s * 21;
            g.skin(WOOD, 0).px(x - 9, 14, 0, x + 9, 44, 3);
            for (int i = 0; i < 6; i++) g.skin(SHELF, 0).px(x - 8, 15 + i * 4.6, 3, x + 8, 17.6 + i * 4.6, 5);
            g.skin(SKIN, INK).px(x - 7, 45, 0, x + 7, 50, 2).skin(SKIN, CREAM);
            Lettering.line(g, s < 0 ? "IN" : "OUT", x / 16, 2.86, .13, .03);
        }
        g.skin(WOOD, 0).px(-10, 8, 0, 10, 48, 4).skin(SHELF, 0).px(-9, 9, 4, 9, 16, 7);
    }

    private static void lost(Geo g, Random q) {
        g.skin(WOOD, 0).px(-49, 0, 0, 49, 16, 3).px(-49, 14, 0, 49, 16, 15).px(-49, 0, 0, -46, 14, 14).px(46, 0, 0, 49, 14, 14).px(-1, 0, 0, 1, 14, 14);
        // What nobody could find a shelf for.
        int[] wool = {OXBLOOD, NAVY, MUSTARD, BOTTLE, 0x8A6A8C};
        for (int i = 0; i < 9; i++) {
            g.push();
            g.at().move((-41 + i * 10) / 16., 0, (6 + i % 3 * 2) / 16.).y(i * 1.3).x(.1 * (i % 3 - 1));
            g.skin(CLOTH, wool[i * 3 % 5]).px(-4, 0, -3, 4, 4 + i % 3, 4).skin(CLOTH, wool[(i + 1) % 5]).px(-3, 4 + i % 3, -3, 4, 6.5 + i % 3, 2);
            g.pop();
        }
        for (int i = 0; i < 4; i++) {
            g.push();
            g.at().move((-44 + i * 2.6) / 16., .1, .5).z(-.12 + i * .05).x(-.2);
            g.skin(COPPER, 0).px(-.5, 0, -.5, .5, 13, .5).skin(CLOTH, wool[i]).px(-1.2, 3, -1.2, 1.2, 12, 1.2);
            g.pop();
        }
        g.skin(SHELF, 0).px(-49, 16, 0, 49, 58, .8);
        for (int i = 0; i < 4; i++) g.skin(WOOD, 0).px(-49, 16 + i * 10.5 - (i == 0 ? 0 : 1.2), .8, 49, 16.2 + i * 10.5, 10);
        g.skin(WOOD, 0).px(-51, 16, 0, -49, 60, 11).px(49, 16, 0, 51, 60, 11).px(-51, 58, 0, 51, 60, 12);
        for (int s = -1; s <= 1; s += 2) swanNeck(g, s * 38, 61);
        g.skin(SKIN, INK).px(-30, 60, 0, 30, 70, 4).skin(SKIN, CREAM);
        Lettering.line(g, "LOST PROPERTY", 0, 3.87, .26, .045);
    }

    /** Where everybody came in, and not since. */
    private static void street(Geo g, Random q) {
        g.skin(WOOD, 0).px(-20, 0, 0, -16, 50, 5).px(16, 0, 0, 20, 50, 5).px(-20, 46, 0, 20, 50, 5.5);
        for (int s = -1; s <= 1; s += 2) {
            double x = s < 0 ? -16 : .4;
            g.skin(SKIN, BOTTLE).px(x, 1, 0, x + 15.6, 46, 2.5).skin(SKIN, shade(BOTTLE, .6)).px(x + 2, 4, 2.4, x + 13.6, 18, 2.8);
            g.skin(PANE, 0).glow(.5).px(x + 3, 23, 2.4, x + 12.6, 42, 2.7).glow(0).skin(SKIN, BOTTLE).px(x + 7.3, 23, 2.7, x + 8.3, 42, 3.2).px(x + 3, 32, 2.7, x + 12.6, 33, 3.2);
            g.skin(COPPER, 0).px(s < 0 ? -3 : 2, 18, 2.5, s < 0 ? -1.6 : 3.4, 26, 4.5);
        }
        for (int i = 0; i < 3; i++) {
            g.push();
            g.at().move(0, (13 + i * 13) / 16., (3.6 + i * .3) / 16.).z(new double[]{.10, -.16, .07}[i]);
            g.skin(WOOD, 0).px(-19, -2.2, 0, 19, 2.2, 1.6).skin(IRON(), 0).px(-17.5, -.6, 1.6, -16.4, .6, 2.1).px(16.4, -.6, 1.6, 17.5, .6, 2.1);
            g.pop();
        }
        g.skin(SKIN, CREAM).px(-6, 27, 5.6, 6, 33, 6).skin(SKIN, INK);
        Lettering.line(g, "PULL", 0, 1.74, .38, .024);
        // It has been getting in underneath.
        for (int i = 0; i < 5; i++) {
            double x = -13 + i * 6.4;
            g.skin(ROOT, 0).tube(curve(6, new double[]{x / 16, .05, .1, .05}, new double[]{(x + 2) / 16, .06, .4, .05}, new double[]{(x - 2 + i) / 16, .03, .7 + i % 3 * .2, .02}), 4);
        }
        for (int i = 0; i < 7; i++) {
            g.push();
            g.at().move(-1.1 + i * .36, .05, .3 + i % 3 * .2).y(i * 2.1).x(-.7);
            g.skin(LEAF, green(q)).bend(0, .1).leaf(.35, .22, HEART, 2, .6, .15);
            g.pop();
        }
    }

    private static int IRON() {
        return SLATE;
    }

    /** Stands in a hole in the wall three wide, and is the brightest thing in the room. */
    private static void cage(Geo g, Random q) {
        // Its walls: slats, and light between them.
        for (int s = -1; s <= 1; s += 2) {
            g.skin(COPPER, 0).px(s < 0 ? -24 : 22, 0, 20, s < 0 ? -22 : 24, 62, 24);
            for (int i = 0; i < 6; i++) g.skin(WOOD, 0).px(s < 0 ? -24 : 22.5, 4 + i * 9, -22, s < 0 ? -22.5 : 24, 11 + i * 9, 20);
        }
        for (int i = 0; i < 6; i++) g.skin(WOOD, 0).px(-22, 4 + i * 9, -24, 22, 11 + i * 9, -22);
        g.skin(CLOTH, OXBLOOD).px(-20, 7, -21, 20, 10, -14).skin(COPPER, 0).px(-20, 0, -20, -18, 7, -15).px(18, 0, -20, 20, 7, -15);
        g.skin(COPPER, 0).px(-22, 18, -22, 22, 20, -20).px(-22, 58, -22, 22, 62, -19);
        // A poster nobody has had the heart to take down.
        paper(g, -8, 25, -22, 16, 22, 0xD8C890, .03, 0);
        g.skin(SKIN, OXBLOOD);
        Lettering.line(g, "MIND", 0, 2.45, -1.352, .035);
        Lettering.line(g, "THE CITY", 0, 2.05, -1.352, .024);
        g.skin(SKIN, BOTTLE).px(-3, 27, -21.7, 3, 31.5, -21.5);
        // Lamp.
        g.skin(COPPER, 0).px(-7, 60, -8, 7, 64, 6).skin(GLOW, 0).glow(1).px(-5, 58.5, -6, 5, 60, 4).glow(0);
        // The front: two posts, a beam, and a word that can be read from the other side of the room.
        for (int s = -1; s <= 1; s += 2) {
            g.skin(COPPER, 0).px(s < 0 ? -28 : 23, 0, 24, s < 0 ? -23 : 28, 72, 28).px(s < 0 ? -29 : 22, 0, 24, s < 0 ? -22 : 29, 5, 29).px(s < 0 ? -29 : 22, 40, 24, s < 0 ? -22 : 29, 43, 29);
        }
        g.skin(DARK, 0).px(-28, 60, 24, 28, 75, 31).skin(COPPER, 0).px(-30, 75, 24, 30, 77, 33).px(-30, 58, 24, 30, 60, 33).px(-30, 60, 24, -28, 75, 32).px(28, 60, 24, 30, 75, 32);
        g.skin(GLOW, 0).glow(1);
        Lettering.line(g, "DOWN", 0, 3.90, 1.95, .078);
        g.glow(0);
        // Black and yellow, for anybody who still looks at their feet.
        for (int i = 0; i < 12; i++) g.skin(SKIN, i % 2 == 0 ? 0xD8A028 : INK).px(-24 + i * 4, 0, 24, -20 + i * 4, .6, 29);
    }

    private static void mat(Geo g, Random q) {
        g.skin(CLOTH, 0x4A5C4C).px(-26, 0, -26, 26, 1, 26).skin(SKIN, 0xB8B08C);
        // A ring, chalked by eye.
        for (int i = 0; i < 40; i++) {
            double a = i * Math.PI / 20, x = Math.round(Math.cos(a) * 21), z = Math.round(Math.sin(a) * 21);
            if (i % 9 != 4) g.px(x - 1.5, 1, z - 1.5, x + 1.5, 1.15, z + 1.5);
        }
        g.skin(SKIN, STRAW);
        for (int i = 0; i < 16; i++) {
            double a = q.nextDouble() * 6.28, d = 4 + q.nextDouble() * 20;
            g.push();
            g.at().move(Math.cos(a) * d / 16, .07, Math.sin(a) * d / 16).y(a * 3);
            g.px(-2, 0, -.4, 2, .5, .4);
            g.pop();
        }
    }

    /** An enamel trough let into a floor drain, one course higher than the drain was meant to go. */
    private static void kerb(Geo g, Random q) {
        for (int i = 0; i < 4; i++) {
            g.push();
            g.at().y(i * Math.PI / 2);
            g.skin(GLAZE, 0x86A898).px(-24, 0, 19, 24, 13, 24).skin(CERAMIC, 0).px(-25, 13, 18, 25, 16, 25.5).skin(COPPER, 0).px(-24.5, 0, 24, 24.5, 1.5, 25).px(-25.3, 0, 23.3, -22.5, 13, 25.3);
            g.pop();
        }
        g.skin(LOAM, 0).px(-19, 0, -19, 19, 12, 19);
        for (int i = 0; i < 22; i++) {
            double x = q.nextInt(34) - 17, z = q.nextInt(34) - 17;
            g.skin(i % 4 == 0 ? CERAMIC : LOAM, 0).px(x - 1, 12, z - 1, x + 1 + i % 2, 12.8 + i % 3 * .4, z + 1);
        }
        g.skin(COPPER, 0).px(-13, 4, 24, 13, 11.5, 25.6).skin(SKIN, 0x1C1208);
        Lettering.line(g, "DO NOT WATER", 0, .4, 1.602, .021);
        // What used to be the lid of it, leaning where it was left.
        g.push();
        g.at().move(-1.62, .55, -.5).y(-Math.PI / 2).x(-.35);
        for (int i = 0; i < 7; i++) g.skin(RUST, 0).px(-9 + i * 2.8, -9, 0, -7.6 + i * 2.8, 9, 1);
        g.px(-10, -9, 0, 10, -7.5, 1.4).px(-10, 7.5, 0, 10, 9, 1.4);
        g.pop();
    }

    /** Along +z, eleven blocks. */
    private static void girder(Geo g) {
        g.skin(RUST, 0).block(-.06, -.28, 0, .06, .28, 11);
        g.skin(SLATE, 0).block(-.2, .28, 0, .2, .38, 11).block(-.2, -.38, 0, .2, -.28, 11);
        for (int i = 0; i < 11; i++) g.skin(SLATE, 0).block(-.16, -.28, i + .45, .16, .28, i + .55);
    }

    private static void run(Geo g, Random q, double[][] path) {
        double[] a = path[0], b = path[1];
        boolean thick = a[3] > .15;
        g.skin(thick ? COPPER : a[3] > .13 ? VERDIGRIS : RUST, 0).tube(path, 6);
        double dx = b[0] - a[0], dy = b[1] - a[1], dz = b[2] - a[2], l = Math.sqrt(dx * dx + dy * dy + dz * dz), w = a[3] + .06;
        for (double t = 1.2; t < l; t += 3.1) {
            g.push();
            g.at().move(a[0] + dx * t / l, a[1] + dy * t / l, a[2] + dz * t / l);
            g.skin(thick ? RUST : COPPER, 0).box(dx != 0 ? .12 : w * 2, dy != 0 ? .12 : w * 2, dz != 0 ? .12 : w * 2);
            g.pop();
        }
    }

    /** There are six trades. */
    private static void stray(Geo g, Random q) {
        g.skin(RUST, 0).px(-7, 0, 0, 7, 38, 8).skin(SKIN, 0x5A4A34).px(-6, 2, 8, 6, 36, 8.8);
        for (int i = 0; i < 3; i++) g.skin(SKIN, 0x9CD84C).glow(.9).px(-3, 29 + i * 2, 8.7, 3, 30 + i * 2, 9).glow(0);
        g.skin(SKIN, CREAM).px(-2.5, 24, 8.8, 2.5, 28, 9).skin(SKIN, INK);
        Lettering.line(g, "7", 0, 1.53, .566, .024);
        g.skin(DARK, 0).tube(new double[][]{{-.45, 1.25, .56, .04}, {0, 1.12, .62, .04}, {.45, 1.3, .56, .04}}, 4).tube(new double[][]{{-.45, .8, .56, .04}, {0, .95, .62, .04}, {.45, .75, .56, .04}}, 4);
        g.skin(COPPER, 0).px(-2, 13, 9.5, 2, 17.5, 11.5);
        for (int i = 0; i < 6; i++) {
            double x = -.4 + i * .16;
            g.skin(ROOT, 0).tube(curve(6, new double[]{x, .1, .5, .04}, new double[]{x * 1.5, .04, .75, .05}, new double[]{x * 2.4, .03, 1 + i % 3 * .2, .02}), 4);
        }
    }

    /** Out of what was left over from everybody's coats. */
    private static void rug(Geo g) {
        int[] row = {OXBLOOD, MUSTARD, NAVY, CREAM, BOTTLE, OXBLOOD, 0x8A6A8C};
        for (int i = 0; i < 7; i++) {
            double w = i == 0 || i == 6 ? 27 : 30;
            for (int k = 0; k < 6; k++) g.skin(CLOTH, shade(row[(i + (k * 5 + i) % 7 / 5) % 7], 1.25 + (k * 3 + i) % 4 * .12)).px(-w + k * w / 3, .1, -17.5 + i * 5, -w + (k + 1) * w / 3, .7 + (i + k) % 2 * .15, -12.5 + i * 5);
        }
        g.skin(SKIN, STRAW);
        for (int i = 0; i < 11; i++) for (int s = -1; s <= 1; s += 2) g.px(s * 30, .1, -15 + i * 3, s * (32.5 + i % 3 * .6), .5, -14 + i * 3);
    }

    /** It is not. It has just never been moved. */
    private static void wet(Geo g) {
        for (int s = -1; s <= 1; s += 2) {
            g.push();
            g.at().move(0, 11 / 16., 0).x(s * -.26);
            g.skin(SKIN, 0xE8B428).px(-3.6, -11, -.4, 3.6, 0, .4).px(-2.6, 0, -.4, 2.6, 1, .4).skin(SKIN, INK).px(-2.8, -9, s > 0 ? .4 : -.6, 2.8, -1.2, s > 0 ? .6 : -.4).skin(SKIN, 0xE8B428);
            // Somebody going over, with a leaf where his hat was.
            double a = s > 0 ? .6 : -.8, b = a + .2;
            g.px(-.6, -3, a, .8, -1.8, b).px(-1.6, -5.4, a, .2, -3, b).px(-.2, -6.4, a, 1.4, -5, b).px(1, -8, a, 2, -6, b).px(-2.4, -7.6, a, -1.2, -5, b);
            g.pop();
        }
    }

    private static void bucket(Geo g) {
        g.skin(SKIN, 0x8CA0A0).px(-5, 0, -5, 5, 9, -4).px(-5, 0, 4, 5, 9, 5).px(-5, 0, -4, -4, 9, 4).px(4, 0, -4, 5, 9, 4).px(-4, 0, -4, 4, 1, 4).skin(SKIN, OXBLOOD).px(-5.3, 8.6, -5.3, 5.3, 9.6, -4).px(-5.3, 8.6, 4, 5.3, 9.6, 5.3).px(-5.3, 8.6, -4, -4, 9.6, 4).px(4, 8.6, -4, 5.3, 9.6, 4);
        g.skin(GLASS, 0).px(-4, 6, -4, 4, 6.4, 4);
        g.skin(COPPER, 0).tube(new double[][]{{-.32, .55, 0, .02}, {-.45, .35, .1, .02}, {-.4, .1, .2, .02}}, 4);
    }
}
