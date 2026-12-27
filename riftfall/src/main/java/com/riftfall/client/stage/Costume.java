package com.riftfall.client.stage;

import com.riftfall.core.PlayerClass;

import net.minecraft.client.renderer.GlStateManager;

import java.util.ArrayList;
import java.util.List;

import org.lwjgl.opengl.GL11;

/**
 * What each trade wears, measured on the ordinary player model: sixteenths of a block, up is negative, the front is -z and
 * the right arm is on the -x side. The body under the clothes and the face are only drawn on the figures in the menu; in a
 * run the clothes go over the player's own skin.
 */
final class Costume {
    static final int HEAD = 0, BODY = 1, ARM_R = 2, ARM_L = 3, LEG_R = 4, LEG_L = 5, LIMBS = 6;
    /** Where each limb hinges. */
    static final float[][] PIVOT = {{0, 0, 0}, {0, 0, 0}, {-5, 2, 0}, {5, 2, 0}, {-1.9f, 12, 0}, {1.9f, 12, 0}};

    /** How a loose piece moves. Coat tails follow the leg they hang over; the rest just sway. */
    enum Hang { FRONT_R, FRONT_L, BACK_R, BACK_L, SIDE_R, SIDE_L, SWAY, SWAY_SIDE, BOB }

    static final class Loose {
        final int limb;
        final Hang hang;
        final float x, y, z, rest;
        final Mesh mesh = new Mesh(2, false);

        Loose(int limb, Hang hang, float x, float y, float z, float rest) {
            this.limb = limb;
            this.hang = hang;
            this.x = x;
            this.y = y;
            this.z = z;
            this.rest = rest;
        }
    }

    static final class Wick {
        final int limb, seed;
        final float x, y, z, size;

        Wick(int limb, float x, float y, float z, float size, int seed) {
            this.limb = limb;
            this.x = x;
            this.y = y;
            this.z = z;
            this.size = size;
            this.seed = seed;
        }
    }

    private static final Costume[] ALL = new Costume[PlayerClass.values().length];

    static Costume of(PlayerClass c) {
        if (ALL[c.ordinal()] == null) ALL[c.ordinal()] = new Costume(c);
        return ALL[c.ordinal()];
    }

    /** Clothes, and the person inside them. */
    final Mesh[] worn = new Mesh[LIMBS], bare = new Mesh[LIMBS];
    final List<Loose> loose = new ArrayList<Loose>();
    final List<Wick> wicks = new ArrayList<Wick>();

    private Costume(PlayerClass c) {
        for (int i = 0; i < LIMBS; i++) {
            worn[i] = new Mesh(2, false);
            bare[i] = new Mesh(2, false);
        }
        switch (c) {
            case VANGUARD: verger(); break;
            case BERSERKER: breaker(); break;
            case RANGER: fowler(); break;
            case SHADE: mourner(); break;
            case PYROMANCER: chandler(); break;
            default: ringer();
        }
    }

    // ---- common pieces

    private void person(Tile face, int skin, int hair) {
        bare[HEAD].dye(skin).box(Tile.SKIN, -4, -8, -4, 8, 8, 8).dye(0xFFFFFF).decal(face, -4, -8, -4.04f, 8, 8, 16, 16);
        bare[HEAD].dye(skin).box(Tile.SKIN, -1, -4.2f, -4.9f, 2, 2.4f, 1);
        bare[HEAD].dye(hair);
        bare[BODY].dye(skin).box(Tile.SKIN, -4, 0, -2, 8, 12, 4);
        for (int a = ARM_R; a <= ARM_L; a++) bare[a].dye(skin).box(Tile.SKIN, a == ARM_R ? -3 : -1, -2, -2, 4, 12, 4);
        for (int l = LEG_R; l <= LEG_L; l++) bare[l].dye(skin).box(Tile.SKIN, -2, 0, -2, 4, 12, 4);
    }

    private Mesh loose(int limb, Hang h, float x, float y, float z, float rest) {
        Loose l = new Loose(limb, h, x, y, z, rest);
        loose.add(l);
        return l.mesh;
    }

    /** Left arm pieces are the right arm's, mirrored. */
    private Mesh arm(int a) {
        return worn[a].push().size(a == ARM_R ? 1 : -1, 1, 1);
    }

    private void sleeves(Tile t, int dye, float from, float to, float r, float flare) {
        for (int a = ARM_R; a <= ARM_L; a++) {
            float h = to - from;
            // The foot of a taper is the wide end, so the width is given at the cuff.
            arm(a).dye(dye).taper(t, -1 - (2 + r) * flare, from, -(2 + r) * flare, 2 * (2 + r) * flare, h, 2 * (2 + r) * flare, 1 / flare, 1 / flare).pop();
        }
    }

    private void legs(Tile t, int dye, float to, float r) {
        for (int l = LEG_R; l <= LEG_L; l++) worn[l].dye(dye).box(t, -2 - r, 0, -2 - r, 4 + 2 * r, to, 4 + 2 * r);
    }

    private void boots(int dye, float height, float r) {
        for (int l = LEG_R; l <= LEG_L; l++) {
            worn[l].dye(dye).box(Tile.HIDE, -2 - r, 12 - height, -2 - r, 4 + 2 * r, height, 4 + 2 * r);
            worn[l].box(Tile.HIDE, -2 - r, 9.6f, -3.6f - r, 4 + 2 * r, 2.4f, 2);
            worn[l].dye(0x2A2320).box(Tile.HIDE, -2.2f - r, 11.4f, -3.8f - r, 4.4f + 2 * r, .7f, 6.1f + 2 * r);
        }
    }

    /** Four coat tails, split down the front and back, so a stride opens them instead of passing through. */
    private void tails(Tile t, int dye, float length, float flare, int trim) {
        for (int s = -1; s <= 1; s += 2) {
            Mesh f = loose(BODY, s < 0 ? Hang.FRONT_R : Hang.FRONT_L, s * 2.3f, 11.4f, -2.2f, -4 * flare);
            f.dye(dye).taper(t, -2.7f, 0, -.7f, 5.4f, length, 1.2f, .9f, 1);
            if (trim != 0) f.dye(trim).box(Tile.WOOL, s < 0 ? 1.2f : -2.4f, 0, -1.05f, 1.2f, length, .5f);
            loose(BODY, s < 0 ? Hang.BACK_R : Hang.BACK_L, s * 2.3f, 11.4f, 2.2f, 5 * flare).dye(dye).taper(t, -2.7f, 0, -.5f, 5.4f, length, 1.2f, .9f, 1);
            loose(BODY, s < 0 ? Hang.SIDE_R : Hang.SIDE_L, s * 4.3f, 11.4f, 0, 5 * flare).dye(dye).taper(t, -.6f, 0, -2.7f, 1.2f, length - .4f, 5.4f, 1, .9f);
        }
    }

    private static void strap(Mesh m, int dye, boolean fromLeft, float y, float width, float out) {
        // Over one shoulder and down to the other hip, front and back.
        for (int side = -1; side <= 1; side += 2) {
            m.push().at(0, y + 5.4f, side * (2.5f + out)).turn(0, 0, (fromLeft ? 1 : -1) * 38).dye(dye).box(Tile.HIDE, -width / 2, -7.2f, -.35f, width, 14.4f, .7f).pop();
        }
    }

    private static void coil(Mesh m, Tile t, int dye, float rx, float ry, float rz, int n, float thick) {
        m.dye(dye);
        for (int i = 0; i < n; i++) {
            double a = i * 2 * Math.PI / n, b = (i + 1) * 2 * Math.PI / n;
            float x0 = (float) Math.cos(a) * rx, y0 = (float) Math.sin(a) * ry, x1 = (float) Math.cos(b) * rx, y1 = (float) Math.sin(b) * ry;
            float len = (float) Math.hypot(x1 - x0, y1 - y0) + thick * .45f, ang = (float) Math.toDegrees(Math.atan2(y1 - y0, x1 - x0));
            m.push().at((x0 + x1) / 2, (y0 + y1) / 2, rz * (float) Math.sin((a + b) / 2)).turn(0, 0, ang).box(t, -len / 2, -thick / 2, -thick / 2, len, thick, thick).pop();
        }
    }

    private static void handbell(Mesh m, float size) {
        m.dye(0xFFFFFF).taper(Tile.BRASS, -1.3f * size, 0, -1.3f * size, 2.6f * size, 2.4f * size, 2.6f * size, .55f, .55f);
        m.box(Tile.BRONZE, -1.5f * size, 2.2f * size, -1.5f * size, 3 * size, .5f * size, 3 * size);
        m.dye(0x5A3A24).box(Tile.HIDE, -.4f * size, -1.8f * size, -.4f * size, .8f * size, 1.9f * size, .8f * size);
    }

    // ---- the six trades

    /** Walks in front of processions with a stick. Good gown, forty years old, looked after. */
    private void verger() {
        int gown = 0x4A5B86, velvet = 0x33406A, linen = 0xF2EBD8, white = 0xDAD6CA;
        person(Tile.FACE_VERGER, 0xD8B297, white);
        bare[HEAD].box(Tile.HAIR, -4.6f, -7.4f, -2.4f, 1, 5.6f, 6.8f).box(Tile.HAIR, 3.6f, -7.4f, -2.4f, 1, 5.6f, 6.8f).box(Tile.HAIR, -4.4f, -7.4f, 3.4f, 8.8f, 6.4f, 1.2f);
        // Side whiskers, the last word in church fashion some time ago.
        bare[HEAD].box(Tile.HAIR, -4.9f, -4.2f, -4.4f, 1.6f, 4, 2.6f).box(Tile.HAIR, 3.3f, -4.2f, -4.4f, 1.6f, 4, 2.6f).box(Tile.HAIR, -2.2f, -2.5f, -5, 4.4f, 1, 1);

        Mesh h = worn[HEAD];
        h.push().at(0, -8, 0).turn(-6, 0, 0);
        h.dye(velvet).box(Tile.WOOL, -4.5f, -1.6f, -4.5f, 9, 2.2f, 9);
        h.dye(0x3E4E7A).box(Tile.FELT, -5.6f, -3, -5.6f, 11.2f, 1.7f, 11.2f).box(Tile.FELT, -4.4f, -3.7f, -4.4f, 8.8f, .8f, 8.8f);
        h.dye(0xFFFFFF).box(Tile.BRASS, -.7f, -4.4f, -.7f, 1.4f, 1, 1.4f).pop();

        Mesh b = worn[BODY];
        b.dye(gown).box(Tile.FOLDS, -4.5f, -.3f, -2.5f, 9, 12.4f, 5);
        b.dye(linen).box(Tile.LINEN, -1.6f, 0, -2.8f, 3.2f, 11.6f, .6f);
        b.dye(velvet).box(Tile.WOOL, -4.2f, -.4f, -3, 2.6f, 12.5f, .8f).box(Tile.WOOL, 1.6f, -.4f, -3, 2.6f, 12.5f, .8f);
        b.box(Tile.WOOL, -4.7f, -.9f, -2.8f, 9.4f, 1.6f, 5.7f);
        b.dye(linen).box(Tile.LINEN, -2.4f, -1, -3, 4.8f, 1.2f, 1.6f);
        b.push().at(-.75f, .3f, -3.3f).turn(0, 0, 8).box(Tile.LINEN, -.6f, 0, -.2f, 1.2f, 4, .5f).pop();
        b.push().at(.75f, .3f, -3.3f).turn(0, 0, -8).box(Tile.LINEN, -.6f, 0, -.2f, 1.2f, 4, .5f).pop();
        // Chain of office, and what hangs on it.
        for (int s = -1; s <= 1; s += 2)
            for (int i = 0; i < 6; i++) b.dye(0xFFFFFF).box(i % 2 == 0 ? Tile.BRASS : Tile.BRONZE, s * (3.4f - i * .56f) - .45f, .6f + i * 1.2f, -3.6f, .9f, 1, .5f);
        b.push().at(0, 7.6f, -3.6f);
        handbell(b, .8f);
        b.pop();
        b.dye(0x3B2A1E).box(Tile.HIDE, -4.7f, 10.6f, -2.8f, 9.4f, 1.4f, 5.6f).dye(0xFFFFFF).box(Tile.BRASS, -1, 10.4f, -3.2f, 2, 1.8f, .5f);
        // The verge itself, across the back until it is needed.
        b.push().at(0, 5, 3.3f).turn(0, 0, 32).dye(0x8A6A48).box(Tile.TIMBER, -.6f, -13, -.6f, 1.2f, 25, 1.2f);
        b.dye(0xFFFFFF).box(Tile.BRASS, -1.1f, -14.6f, -1.1f, 2.2f, 2, 2.2f).box(Tile.BRASS, -.8f, -6, -.8f, 1.6f, .8f, 1.6f).box(Tile.BRASS, -.8f, 11.4f, -.8f, 1.6f, 1.4f, 1.6f);
        b.at(0, -17.6f, 0);
        handbell(b, 1.1f);
        b.pop();

        sleeves(Tile.FOLDS, gown, -2.4f, 8, .5f, 1.38f);
        for (int a = ARM_R; a <= ARM_L; a++) {
            arm(a).dye(velvet).box(Tile.WOOL, -3.9f, -3, -2.8f, 5.6f, 3, 5.6f).box(Tile.WOOL, -4.6f, 6.9f, -3.6f, 7.2f, 1.3f, 7.2f);
            worn[a].dye(linen).box(Tile.LINEN, -3.3f, 7, -2.3f, 4.6f, 1.9f, 4.6f).pop();
        }
        legs(Tile.CLOTH, 0x4C4C55, 11, .3f);
        boots(0x4A3A30, 3, .35f);
        for (int l = LEG_R; l <= LEG_L; l++) worn[l].dye(0xFFFFFF).box(Tile.BRASS, -1, 9.4f, -4.2f, 2, 1.3f, .4f);
        tails(Tile.FOLDS, gown, 10.2f, 1, velvet);
        loose(BODY, Hang.SWAY_SIDE, 4.6f, 11.4f, -2.6f, 0).dye(0xFFFFFF).decal(Tile.KEYS, -3, 0, -1.2f, 6, 9, 18, 28);
    }

    /** Takes things down. Arms like a hoist, and she brought the hoist. */
    private void breaker() {
        int shirt = 0xD6C29C, apron = 0x9A6840, scarf = 0xB8463A;
        person(Tile.FACE_BREAKER, 0xDB9F7C, 0x8E3E20);
        bare[HEAD].box(Tile.HAIR, -4.5f, -6.4f, -4.5f, 9, 1.4f, 3);
        bare[HEAD].box(Tile.HAIR, -4.5f, -6.6f, -1.8f, 1, 3.6f, 5).box(Tile.HAIR, 3.5f, -6.6f, -1.8f, 1, 3.6f, 5);
        for (int i = 0; i < 4; i++) bare[HEAD].push().at(2.6f, -1 + i * 2, 4.2f + i * .15f).turn(0, 0, i % 2 == 0 ? 14 : -14).box(Tile.HAIR, -1.2f, -1.2f, -1, 2.4f - i * .25f, 2.4f, 2).pop();
        bare[HEAD].dye(scarf).box(Tile.WOOL, 1.4f, 6.4f, 3.8f, 2, 1.2f, 1.6f);

        Mesh h = worn[HEAD];
        h.dye(scarf).box(Tile.WOOL, -4.6f, -8.7f, -4.7f, 9.2f, 2.9f, 9.4f).box(Tile.WOOL, -4.3f, -9.2f, -3.9f, 8.6f, .8f, 7.8f);
        h.box(Tile.WOOL, -4.6f, -6, .5f, 9.2f, 2.4f, 4.2f);
        h.push().at(-1.5f, -5, 4.6f).turn(24, 0, 26).box(Tile.WOOL, -1, 0, -.4f, 2, 4.6f, .8f).pop();
        h.push().at(-2.4f, -5.2f, 4.6f).turn(30, 0, 52).box(Tile.WOOL, -.9f, 0, -.4f, 1.8f, 3.8f, .8f).pop();

        Mesh b = worn[BODY];
        b.dye(shirt).box(Tile.LINEN, -4.7f, -.3f, -2.6f, 9.4f, 12.3f, 5.2f);
        b.box(Tile.LINEN, -3, -1.2f, -2.9f, 6, 1.5f, 5.6f);
        b.dye(apron).box(Tile.HIDE, -3.6f, 1.8f, -3.3f, 7.2f, 5, 1).box(Tile.HIDE, -4.7f, 6.2f, -3.4f, 9.4f, 6.2f, 1.2f);
        b.dye(0x6B452A).box(Tile.HIDE, -3.4f, -.5f, -3, 1.2f, 3, .8f).box(Tile.HIDE, 2.2f, -.5f, -3, 1.2f, 3, .8f);
        b.push().at(0, 5, 2.8f).turn(0, 0, 40).box(Tile.HIDE, -.7f, -7, -.3f, 1.4f, 14, .7f).pop().push().at(0, 5, 2.8f).turn(0, 0, -40).box(Tile.HIDE, -.7f, -7, -.3f, 1.4f, 14, .7f).pop();
        b.box(Tile.HIDE, -5, 9.6f, -3.8f, 10, 1.8f, 7.2f).dye(0xFFFFFF).box(Tile.IRON, -1.4f, 9.2f, -4.2f, 2.8f, 2.6f, .7f);
        // Wedges along the belt.
        for (int i = 0; i < 3; i++) b.dye(0xC8CCC4).taper(Tile.METAL, -4.6f + i * 1.5f, 11, -4.2f, .4f, 2.8f, .8f, 3, 1);
        // Two turns of rope from the right shoulder to the left hip.
        for (int k = 0; k < 2; k++) {
            b.push().at(.2f, 5.2f + k * .4f, 0).turn(0, 0, -36).size(1, 1, 1);
            for (int s = -1; s <= 1; s += 2) b.dye(0xFFFFFF).box(Tile.ROPE, -1.5f + k * 1.8f, -8.2f, s * 3.6f - .9f, 1.7f, 16, 1.8f);
            b.box(Tile.ROPE, -1.5f + k * 1.8f, -9, -4, 1.7f, 1.8f, 8).box(Tile.ROPE, -1.5f + k * 1.8f, 7, -4, 1.7f, 1.8f, 8).pop();
        }
        sleeves(Tile.LINEN, shirt, -2.4f, 3, .55f, 1.05f);
        for (int a = ARM_R; a <= ARM_L; a++) {
            arm(a).dye(shirt).box(Tile.LINEN, -4, 2.4f, -3, 6, 1.7f, 6).dye(0x5C3C26).box(Tile.HIDE, -3.35f, 6.4f, -2.35f, 4.7f, 2.6f, 4.7f);
            worn[a].dye(0xFFFFFF).box(Tile.IRON, -3.5f, 7.2f, -2.5f, 5, .8f, 5).pop();
        }
        legs(Tile.CLOTH, 0x6A5C4C, 11, .35f);
        boots(0x4E3626, 5, .45f);
        for (int l = LEG_R; l <= LEG_L; l++) {
            worn[l].dye(0xFFFFFF).box(Tile.IRON, -2.5f, 9.4f, -4.3f, 5, 1.9f, 1.4f);
            worn[l].dye(0x8A7252).box(Tile.WOOL, -2, 3.6f, -2.7f, 4, 3, .6f);
        }
        for (int s = -1; s <= 1; s += 2)
            loose(BODY, s < 0 ? Hang.FRONT_R : Hang.FRONT_L, s * 2.35f, 12, -2.8f, -3).dye(apron).box(Tile.HIDE, -2.35f, 0, -.7f, 4.7f, 8, 1);
        // Block and tackle at the hip.
        Mesh p = loose(BODY, Hang.SWAY_SIDE, -5.6f, 10.8f, 0, 0);
        p.dye(0x8A6A48).box(Tile.TIMBER, -1.4f, 1.4f, -1.9f, 2.6f, 4.8f, 3.8f).dye(0xFFFFFF).box(Tile.IRON, -1.7f, 2.8f, -.9f, 3.2f, 1.8f, 1.8f);
        p.box(Tile.IRON, -.5f, -.4f, -.5f, .8f, 2, 1).box(Tile.IRON, -.5f, 6, -.5f, .8f, 1.8f, 1).box(Tile.IRON, -.5f, 7.2f, -.5f, .8f, .8f, 2.4f);
    }

    /** Keeps the pigeons out of the tower. Has come round to one of them. */
    private void fowler() {
        int coat = 0x71824C, hat = 0x6A6A44, net = 0xE8D9B4;
        person(Tile.FACE_FOWLER, 0x8E6146, 0x241914);
        bare[HEAD].box(Tile.HAIR, -4.5f, -7.6f, -1.4f, 1, 5, 5.4f).box(Tile.HAIR, 3.5f, -7.6f, -1.4f, 1, 5, 5.4f).box(Tile.HAIR, -4.4f, -7.6f, 3.4f, 8.8f, 5.6f, 1.2f);
        bare[HEAD].box(Tile.HAIR, -2.6f, -1.6f, -4.7f, 5.2f, 2.4f, 1.2f);

        Mesh h = worn[HEAD];
        h.push().at(0, -7, 0).turn(-7, 0, 5);
        h.dye(hat).box(Tile.FELT, -8.4f, -.8f, -8, 16.8f, .9f, 16);
        h.push().at(-8.2f, -.5f, 0).turn(0, 0, 22).box(Tile.FELT, -2.4f, -.4f, -6.6f, 2.6f, .8f, 13.2f).pop();
        h.taper(Tile.FELT, -4.7f, -5.6f, -4.7f, 9.4f, 5, 9.4f, .84f, .84f).dye(0x54532F).taper(Tile.FELT, -2, -6.4f, -4, 4, 1, 8, 1, 1);
        h.dye(0x6B4A2C).box(Tile.HIDE, -4.9f, -2.3f, -4.9f, 9.8f, 1.5f, 9.8f);
        h.push().at(4.8f, -1.6f, 1).turn(18, 0, 14).dye(0xC9CED4).box(Tile.PLUME, -.2f, -8, -1.1f, .5f, 8, 2.2f).pop();
        h.push().at(5.1f, -1.4f, 2.2f).turn(36, 0, 24).dye(0x7E8A9A).box(Tile.PLUME, -.2f, -6.4f, -.9f, .5f, 6.4f, 1.8f).pop();
        h.pop();

        Mesh b = worn[BODY];
        b.dye(coat).box(Tile.WOOL, -4.5f, -.3f, -2.5f, 9, 12.4f, 5);
        b.dye(0x5C6B3E).box(Tile.WOOL, -4.6f, 0, -2.9f, 3.4f, 12, .8f).box(Tile.WOOL, 1.2f, 0, -2.9f, 3.4f, 12, .8f);
        b.dye(0xB98A4A).box(Tile.LINEN, -3.2f, -1.2f, -3.2f, 6.4f, 1.8f, 6.2f);
        b.push().at(0, .4f, -3.2f).turn(0, 0, 45).box(Tile.LINEN, -1.5f, -1.5f, -.4f, 3, 3, .8f).pop();
        // A net worn as a shawl: that is where a fowler's hands expect it.
        b.dye(coat).box(Tile.WOOL, -5.4f, -.5f, -3.1f, 10.8f, 3.6f, 6.2f);
        b.dye(net).box(Tile.NETTING, -5.8f, -.8f, -3.5f, 11.6f, 6.2f, 7);
        for (int i = 0; i < 6; i++) b.dye(0xFFFFFF).box(Tile.IRON, -5.6f + i * 2.1f, 5.2f, -3.9f, .8f, 1.1f, .8f);
        strap(b, 0x6E4A2C, true, 1.4f, 1.3f, .7f);
        b.dye(0x6E4A2C).box(Tile.HIDE, -4.9f, 10.2f, -3, 9.8f, 1.5f, 6).dye(0xFFFFFF).box(Tile.BRASS, -1, 10, -3.4f, 2, 1.9f, .6f);
        // The cage on his back, and who lives in it.
        b.push().at(0, 1.2f, 6.6f);
        b.dye(0xFFFFFF).box(Tile.WICKER, -4.2f, 8, -3, 8.4f, 1.6f, 6).box(Tile.WICKER, -4.2f, -1.4f, -3, 8.4f, 1.6f, 6);
        for (int i = 0; i < 5; i++) for (int s = -1; s <= 1; s += 2) b.box(Tile.WICKER, -4.1f + i * 1.9f, 0, s * 2.7f - .3f, .6f, 8.2f, .6f);
        for (int i = 0; i < 2; i++) for (int s = -1; s <= 1; s += 2) b.box(Tile.WICKER, s * 3.9f - .3f, 0, -1 + i * 2, .6f, 8.2f, .6f);
        b.box(Tile.ROPE, -.6f, -3, -.6f, 1.2f, 1.8f, 1.2f);
        b.push().at(0, 7.9f, 0).turn(0, 90, 0);
        pigeon(b, 0x8D97A6, true);
        b.pop().pop();

        sleeves(Tile.WOOL, coat, -2.4f, 7.4f, .5f, 1.06f);
        arm(ARM_R).dye(0x5C6B3E).box(Tile.WOOL, -3.7f, 6, -2.7f, 5.4f, 1.6f, 5.4f).pop();
        // Gauntlet on the arm the bird prefers.
        arm(ARM_L).dye(0x8C5E38).box(Tile.HIDE, -3.6f, 4, -2.6f, 5.2f, 6.4f, 5.2f).box(Tile.HIDE, -4.2f, 3, -3.2f, 6.4f, 1.8f, 6.4f).pop();
        legs(Tile.CLOTH, 0x6E5D42, 11, .3f);
        for (int l = LEG_R; l <= LEG_L; l++) for (int i = 0; i < 4; i++) worn[l].dye(i % 2 == 0 ? 0xCBBB94 : 0xB4A37C).box(Tile.LINEN, -2.6f, 5 + i * 1.3f, -2.6f, 5.2f, 1.2f, 5.2f);
        boots(0x54402E, 2.8f, .5f);
        tails(Tile.WOOL, coat, 6.4f, 1.3f, 0);
        Mesh s = loose(BODY, Hang.SWAY_SIDE, -5.4f, 9.4f, .4f, 0);
        s.dye(0x7A5434).box(Tile.HIDE, -1.6f, 0, -2.8f, 2.4f, 5.4f, 5.6f).dye(0x65432A).box(Tile.HIDE, -1.9f, -.3f, -3, 3, 2.8f, 6).dye(0xFFFFFF).box(Tile.BRASS, -2.2f, 1.6f, -.5f, .5f, 1.4f, 1);
    }

    /** Stands on y = 0 facing -z, about seven long. */
    static void pigeon(Mesh m, int dye, boolean folded) {
        m.push().at(0, -3.6f, 0).turn(-16, 0, 0);
        m.dye(dye).box(Tile.PLUME, -1.6f, -1.6f, -2.4f, 3.2f, 3, 5);
        m.dye(0xB9C0C9).box(Tile.PLUME, -1.3f, -.2f, -3, 2.6f, 1.8f, 1.4f);
        m.dye(0x59626F).box(Tile.PLUME, -1.2f, -1.2f, 2.2f, 2.4f, .8f, 3.4f);
        if (folded) for (int s = -1; s <= 1; s += 2) m.dye(0x707B8B).box(Tile.PLUME, s * 1.8f - .35f, -1.5f, -1.4f, .7f, 2.2f, 5).dye(0x3C434D).box(Tile.PLUME, s * 1.85f - .35f, -.4f, 1.6f, .7f, .8f, 1.6f);
        m.pop();
        // Neck with the green on it, then the head.
        m.dye(0x5F8F7C).box(Tile.PLUME, -1.1f, -6.6f, -3.1f, 2.2f, 2.4f, 2).dye(dye).box(Tile.PLUME, -1, -8.1f, -3.5f, 2, 1.9f, 2.2f);
        m.dye(0x3B3A38).box(Tile.METAL, -.35f, -7.2f, -4.6f, .7f, .6f, 1.2f).dye(0xE07B3C).box(Tile.METAL, -1.1f, -7.6f, -3, 2.2f, .5f, .5f);
        m.dye(0xB0553C).box(Tile.METAL, -1, -2.4f, -.4f, .5f, 2.4f, .5f).box(Tile.METAL, .5f, -2.4f, -.4f, .5f, 2.4f, .5f);
    }

    /** Paid to be sad at a distance. Very good at it. */
    private void mourner() {
        int coat = 0x4B4658, crape = 0xFFFFFF, sash = 0x8E76B2, linen = 0xE6E0D6;
        person(Tile.FACE_MOURNER, 0xCDC1B4, 0x2A2526);
        bare[HEAD].box(Tile.HAIR, -4.5f, -7.6f, -2.6f, 1, 7.4f, 6.6f).box(Tile.HAIR, 3.5f, -7.6f, -2.6f, 1, 7.4f, 6.6f).box(Tile.HAIR, -4.4f, -7.6f, 3.4f, 8.8f, 7.8f, 1.2f);

        Mesh h = worn[HEAD];
        h.push().at(0, -7.4f, 0).turn(4, 0, -3);
        h.dye(0x3A3743).box(Tile.FELT, -6.3f, -.6f, -6.3f, 12.6f, .9f, 12.6f);
        // Wider at the top than the bottom, as such hats were.
        h.taper(Tile.FELT, -4.6f, -8, -4.6f, 9.2f, 7.6f, 9.2f, 1.1f, 1.1f);
        h.dye(crape).taper(Tile.CRAPE, -4.9f, -4.2f, -4.9f, 9.8f, 3.8f, 9.8f, 1.05f, 1.05f);
        h.dye(sash).box(Tile.LINEN, 4.6f, -3.6f, -1.2f, .9f, 2.2f, 2.2f);
        h.pop();
        h.dye(0xFFFFFF).taper(Tile.VEIL, -4.9f, -7.2f, -5.1f, 9.8f, 9, 9.6f, .96f, .98f);
        for (int s = -1; s <= 1; s += 2) loose(HEAD, Hang.SWAY, s * 1.7f, -10.4f, 5.6f, 8).dye(crape).taper(Tile.CRAPE, -1.4f, 0, -.3f, 2.8f, 17 - s, .6f, .8f, 1);

        Mesh b = worn[BODY];
        b.dye(coat).box(Tile.CLOTH, -4.4f, -.3f, -2.4f, 8.8f, 12.4f, 4.8f);
        b.dye(0x5A5468).box(Tile.CLOTH, -4.5f, 2, -2.8f, 4.3f, 10, .8f).box(Tile.CLOTH, .2f, 2, -2.8f, 4.3f, 10, .8f);
        for (int i = 0; i < 4; i++) for (int s = -1; s <= 1; s += 2) b.dye(0xBFC4CC).box(Tile.METAL, s * 1.7f - .45f, 5 + i * 1.7f, -3.1f, .9f, .9f, .5f);
        b.dye(coat).taper(Tile.FOLDS, -6, -.6f, -3.8f, 12, 5, 7.6f, .82f, .8f).dye(0x5A5468).box(Tile.WOOL, -4.3f, -2, -3.1f, 8.6f, 2, 6.2f);
        b.push().at(0, 6, 0).turn(0, 0, 38).dye(sash);
        for (int s = -1; s <= 1; s += 2) b.box(Tile.LINEN, -1.2f, -6.8f, s * 3.5f - .4f, 2.4f, 13, .8f);
        b.pop();
        b.dye(0x2E2B36).box(Tile.HIDE, -4.6f, 10.8f, -2.9f, 9.2f, 1.2f, 5.6f);

        sleeves(Tile.CLOTH, coat, -2.4f, 7.6f, .4f, 1.05f);
        for (int a = ARM_R; a <= ARM_L; a++) {
            arm(a).dye(0x5A5468).box(Tile.CLOTH, -3.6f, 5.6f, -2.6f, 5.2f, 2.2f, 5.2f).dye(linen).box(Tile.LINEN, -3.45f, 7.6f, -2.45f, 4.9f, .9f, 4.9f);
            worn[a].dye(0x34313C).box(Tile.HIDE, -3.25f, 8.3f, -2.25f, 4.5f, 2, 4.5f).pop();
        }
        legs(Tile.CLOTH, 0x3C3946, 11, .3f);
        boots(0x302B2B, 4, .35f);
        tails(Tile.FOLDS, coat, 9.8f, 1.1f, 0);
        // The bow of the sash, and its ends.
        b.push().at(4.4f, 10.6f, -1.6f).dye(sash).turn(0, 60, 24).box(Tile.LINEN, -3, -1, -.5f, 2.8f, 2, 1).turn(0, 0, -48).box(Tile.LINEN, .2f, -1, -.5f, 2.8f, 2, 1).pop();
        for (int k = 0; k < 2; k++) loose(BODY, Hang.SWAY_SIDE, 5, 11, -2 + k * 1.8f, -4).dye(sash).taper(Tile.LINEN, -.3f, 0, -.9f, .7f, 9 - 2 * k, 1.8f, 1, .8f);
    }

    /** Makes the candles, wears the stock. */
    private void chandler() {
        int shirt = 0xE3C08A, apron = 0xE4D8B8, breeches = 0x7A5A3C, cap = 0xC0702C;
        person(Tile.FACE_CHANDLER, 0xE6B696, 0x8A6236);
        bare[HEAD].box(Tile.HAIR, -4.6f, -5.6f, -2, 1.1f, 4.8f, 4.6f).box(Tile.HAIR, 3.5f, -5.6f, -2, 1.1f, 4.8f, 4.6f).box(Tile.HAIR, -4.4f, -5, 3.4f, 8.8f, 3.6f, 1.2f);
        bare[HEAD].dye(0xE09A7E).box(Tile.SKIN, -3.4f, -1, -4.6f, 6.8f, 1.8f, 2);

        Mesh h = worn[HEAD];
        h.dye(cap).box(Tile.WOOL, -4.6f, -8.6f, -4.6f, 9.2f, 2.6f, 9.2f);
        h.push().at(0, -8.4f, 1).turn(-10, 0, 0).box(Tile.WOOL, -5.2f, -1.6f, -4.6f, 10.4f, 2.4f, 10).pop();
        h.dye(0x8A4A1C).box(Tile.HIDE, -3.8f, -6.6f, -6.8f, 7.6f, .8f, 2.6f);
        // One candle on the cap, stuck in its own drippings.
        h.dye(0xFFFFFF).box(Tile.WAX, -1.8f, -9.6f, -4.9f, 3.6f, 1.2f, 3).box(Tile.WAX, -1, -13, -4.2f, 2, 3.8f, 2).box(Tile.WAX, .8f, -11, -3.9f, .7f, 2, .8f).box(Tile.DARK, -.15f, -13.9f, -3.4f, .4f, 1, .4f);
        wicks.add(new Wick(HEAD, 0, -13.6f, -3.2f, 3.6f, 0));

        Mesh b = worn[BODY];
        b.dye(shirt).box(Tile.LINEN, -4.8f, -.3f, -2.7f, 9.6f, 12.3f, 5.4f).box(Tile.LINEN, -4.5f, 4, -4, 9, 7.6f, 2);
        b.dye(apron).box(Tile.LINEN, -3.6f, 1, -3.6f, 7.2f, 3.6f, 1.4f).box(Tile.LINEN, -4.8f, 4, -4.9f, 9.6f, 8.2f, 1.6f);
        b.dye(0xFFFFFF).decal(Tile.STAINS, -4.4f, 3.8f, -4.96f, 9, 9, 32, 32);
        b.dye(0x9C7A4E).box(Tile.HIDE, -3.4f, -.6f, -3.1f, 1.1f, 2.4f, .8f).box(Tile.HIDE, 2.3f, -.6f, -3.1f, 1.1f, 2.4f, .8f);
        b.dye(0x6A4526).box(Tile.HIDE, -5.1f, 9, -5.2f, 10.2f, 1.4f, 8.2f);
        // A sheaf of tapers through the belt.
        for (int i = 0; i < 4; i++) b.push().at(-3.6f + i * .9f, 9, -5.7f).turn(0, 0, -10 + i * 6).dye(0xFFFFFF).box(Tile.WAX, -.35f, -4.4f + i % 2, -.35f, .7f, 7, .7f).pop();
        // The rack: two poles, two rails, and a day's dips hung by their wicks.
        b.push().at(0, 0, 4.4f);
        for (int s = -1; s <= 1; s += 2) b.dye(0x9A7650).box(Tile.TIMBER, s * 6 - .6f, -9.6f, -.7f, 1.2f, 20, 1.4f);
        for (int r = 0; r < 2; r++) {
            float y = -9 + r * 9.4f;
            b.dye(0x9A7650).box(Tile.TIMBER, -9, y, -.5f, 18, 1.1f, 1.1f);
            for (int i = 0; i < 8; i++) {
                float x = -8.1f + i * 2.3f, l = 5 + (i * 5 + r * 3) % 4 * .5f;
                if (Math.abs(Math.abs(x) - 6) < .8f) continue;
                b.dye(0x3A3026).box(Tile.DARK, x - .15f, y + 1, .1f, .3f, 1, .3f).dye(i % 3 == 0 ? 0xF3E2B4 : 0xFFFFFF).taper(Tile.WAX, x - .75f, y + 1.8f, -.6f, 1.5f, l, 1.5f, .7f, .7f);
            }
        }
        for (int s = -1; s <= 1; s += 2) b.dye(0x6A4526).box(Tile.HIDE, s * 3.6f - .7f, -.6f, -7.1f, 1.4f, 1, 7).pop().push().at(0, 0, 4.4f);
        b.pop();

        sleeves(Tile.LINEN, shirt, -2.4f, 4, .5f, 1.12f);
        for (int a = ARM_R; a <= ARM_L; a++) arm(a).dye(shirt).box(Tile.LINEN, -4, 3.4f, -3, 6, 1.6f, 6).pop();
        legs(Tile.WOOL, breeches, 7.4f, .5f);
        for (int l = LEG_R; l <= LEG_L; l++) worn[l].dye(0xD8D0BC).box(Tile.LINEN, -2.3f, 7, -2.3f, 4.6f, 3.4f, 4.6f).dye(0xB08A5A).box(Tile.TIMBER, -2.5f, 9.8f, -4, 5, 2.2f, 6.6f).box(Tile.TIMBER, -2, 9, -4.6f, 4, 2.6f, 1.4f);
        for (int s = -1; s <= 1; s += 2)
            loose(BODY, s < 0 ? Hang.FRONT_R : Hang.FRONT_L, s * 2.4f, 11.8f, -4, -2).dye(apron).box(Tile.LINEN, -2.4f, 0, -.8f, 4.8f, 6.4f, 1);
        // Snuffed ends, saved.
        Mesh p = loose(BODY, Hang.SWAY_SIDE, 5.4f, 10, -1.4f, 0);
        p.dye(0x8C6238).box(Tile.HIDE, -1.2f, 0, -1.8f, 2.2f, 3.8f, 3.6f).dye(0xFFFFFF).box(Tile.WAX, -.7f, -1.4f, -1.2f, .8f, 2, .8f).box(Tile.WAX, -.4f, -1, .2f, .8f, 1.6f, .8f);
    }

    /** Knows every bell by its voice, from the inside of a lot of wool. */
    private void ringer() {
        int shirt = 0xE8DEC8, waistcoat = 0x3F8C88, trousers = 0x5E5244;
        person(Tile.FACE_RINGER, 0xBA8462, 0x2B1C16);
        bare[HEAD].box(Tile.HAIR, -4.5f, -8.7f, -4.5f, 9, 2.2f, 9).box(Tile.HAIR, -4.5f, -7, -1.6f, 1, 4, 5.8f).box(Tile.HAIR, 3.5f, -7, -1.6f, 1, 4, 5.8f).box(Tile.HAIR, -4.4f, -7, 3.4f, 8.8f, 5.4f, 1.2f);
        bare[HEAD].box(Tile.HAIR, -2.2f, -9, 4, 4.4f, 4.4f, 3).box(Tile.HAIR, -3.6f, -6.8f, -4.8f, 3.4f, 1.2f, 1);

        Mesh h = worn[HEAD];
        // Raw wool over both ears, kept there with a strap.
        h.dye(0x7A5434).box(Tile.HIDE, -4.8f, -9.2f, -.9f, 9.6f, .9f, 1.8f);
        for (int s = -1; s <= 1; s += 2) {
            h.dye(0x7A5434).box(Tile.HIDE, s * 4.8f - .4f, -9, -.9f, .8f, 4, 1.8f);
            h.dye(0xF4EDDC).box(Tile.WOOL, s * 5.4f - 1.1f, -6.2f, -2, 2.2f, 4.4f, 4).box(Tile.WOOL, s * 6 - .8f, -5.6f, -1.4f, 1.6f, 3.2f, 2.8f);
            h.push().at(s * 6, -2.4f, .8f).turn(20, 0, s * 20).box(Tile.WOOL, -.6f, -.4f, -.6f, 1.2f, 1.8f, 1.2f).pop();
        }

        Mesh b = worn[BODY];
        b.dye(shirt).box(Tile.LINEN, -4.5f, -.3f, -2.5f, 9, 12.3f, 5);
        b.dye(waistcoat).box(Tile.WOOL, -4.7f, .2f, -2.8f, 3.6f, 11, 5.6f).box(Tile.WOOL, 1.1f, .2f, -2.8f, 3.6f, 11, 5.6f).box(Tile.WOOL, -4.6f, .2f, 2, 9.2f, 11, .9f);
        for (int i = 0; i < 4; i++) b.dye(0xFFFFFF).box(Tile.BRASS, 1.3f, 3.6f + i * 1.8f, -3.2f, .8f, .8f, .5f);
        b.dye(0xC24A3E).box(Tile.LINEN, -3, -1.1f, -3, 6, 1.7f, 6).push().at(1.4f, .4f, -3).turn(0, 0, -16).box(Tile.LINEN, -.8f, 0, -.3f, 1.6f, 3.4f, .7f).pop();
        strap(b, 0x7A5434, true, .6f, 1.5f, .75f);
        // Five handbells on the strap, tuned, in order.
        for (int i = 0; i < 5; i++) {
            float t = -5.6f + i * 2.7f;
            b.push().at(-t * .62f, 6 + t * .79f, -3.9f).turn(0, 0, 14);
            handbell(b, .95f - i * .1f);
            b.pop();
        }
        // The sally wound round her middle: nobody else gets that one.
        b.dye(0xFFFFFF);
        for (int k = 0; k < 2; k++) b.push().at(0, 9.4f + k * 1.7f, 0).turn(0, 0, k == 0 ? 3 : -3).box(Tile.SALLY, -5.1f, -.9f, -3.3f, 10.2f, 1.8f, 6.6f).pop();
        b.push().at(3.4f, 10.4f, -3.4f).turn(0, 0, 20).box(Tile.SALLY, -1.2f, -1.4f, -.8f, 2.4f, 2.8f, 1.6f).pop();
        Mesh p = loose(BODY, Hang.SWAY, 3.6f, 11.4f, -3.6f, 0);
        p.dye(0xFFFFFF).box(Tile.SALLY, -.9f, 0, -.6f, 1.8f, 6.4f, 1.4f).box(Tile.ROPE, -.5f, 6.2f, -.4f, 1, 3.4f, 1).box(Tile.ROPE, -.9f, 9, -.8f, 1.8f, 1, 1.8f);

        sleeves(Tile.LINEN, shirt, -2.4f, 5, .5f, 1.14f);
        for (int a = ARM_R; a <= ARM_L; a++) {
            arm(a).dye(shirt).box(Tile.LINEN, -3.8f, 4.4f, -2.8f, 5.6f, 1.4f, 5.6f);
            worn[a].dye(0x6E7F86).box(Tile.WOOL, -3.35f, 7, -2.35f, 4.7f, 2.3f, 4.7f).pop();
        }
        legs(Tile.CLOTH, trousers, 11, .35f);
        boots(0x5E4030, 4.6f, .4f);
        for (int l = LEG_R; l <= LEG_L; l++) worn[l].dye(0x6E7F86).box(Tile.WOOL, -2.7f, 6.4f, -2.7f, 5.4f, 1.4f, 5.4f);
    }

    // ---- drawing

    /** Angles in radians, as on a vanilla model: three per limb, then three of offset in sixteenths. */
    void draw(float[][] pose, boolean withPerson, float time, float sway) {
        for (int i = 0; i < LIMBS; i++) {
            GlStateManager.pushMatrix();
            enter(pose[i]);
            if (withPerson) bare[i].draw();
            worn[i].draw();
            for (int k = 0; k < loose.size(); k++) {
                Loose l = loose.get(k);
                if (l.limb != i) continue;
                GlStateManager.pushMatrix();
                GlStateManager.translate(l.x, l.y, l.z);
                hang(l, pose, time, sway);
                l.mesh.draw();
                GlStateManager.popMatrix();
            }
            GlStateManager.popMatrix();
        }
        GlStateManager.resetColor();
        GL11.glColor4f(1, 1, 1, 1);
    }

    private static final float DEG = (float) (180 / Math.PI);

    static void enter(float[] p) {
        GlStateManager.translate(p[3], p[4], p[5]);
        if (p[2] != 0) GlStateManager.rotate(p[2] * DEG, 0, 0, 1);
        if (p[1] != 0) GlStateManager.rotate(p[1] * DEG, 0, 1, 0);
        if (p[0] != 0) GlStateManager.rotate(p[0] * DEG, 1, 0, 0);
    }

    private static void hang(Loose l, float[][] pose, float time, float sway) {
        // A leg forward is a negative angle, and so is a front tail lifting out of its way.
        float r = (pose[LEG_R][0] - pose[BODY][0]) * DEG, f = (pose[LEG_L][0] - pose[BODY][0]) * DEG;
        float s = (float) Math.sin(time * .07f + l.x + l.y * .3f) * (1.5f + sway * 6);
        switch (l.hang) {
            case FRONT_R: turn(Math.min(r, 0) * .95f + l.rest + s * .3f, 0); break;
            case FRONT_L: turn(Math.min(f, 0) * .95f + l.rest - s * .3f, 0); break;
            case BACK_R: turn(Math.max(r, 0) * .95f + l.rest + s * .4f + sway * 14, 0); break;
            case BACK_L: turn(Math.max(f, 0) * .95f + l.rest - s * .4f + sway * 14, 0); break;
            case SIDE_R: turn(0, l.rest + Math.abs(r) * .08f); break;
            case SIDE_L: turn(0, -l.rest - Math.abs(f) * .08f); break;
            case SWAY: turn(Math.max(0, -pose[l.limb][0] * DEG) + l.rest + s + sway * 25, s * .6f); break;
            case SWAY_SIDE: turn(s * 1.4f + sway * 8, l.rest + s * .5f); break;
            default: turn(0, 0);
        }
    }

    private static void turn(float x, float z) {
        GlStateManager.rotate(z, 0, 0, 1);
        GlStateManager.rotate(x, 1, 0, 0);
    }
}
