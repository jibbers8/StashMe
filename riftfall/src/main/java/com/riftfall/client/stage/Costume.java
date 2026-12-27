package com.riftfall.client.stage;

import com.riftfall.core.PlayerClass;

import net.minecraft.client.renderer.GlStateManager;

import java.util.ArrayList;
import java.util.List;

import org.lwjgl.opengl.GL11;

/**
 * What each worker wears, and what has grown into them, measured on the ordinary player model: sixteenths of a block, up is
 * negative, the front is -z and the right arm is on the -x side. The body under the clothes and the face are only drawn on
 * the figures in the menu; in a run the clothes go over the player's own skin.
 */
final class Costume {
    static final int HEAD = 0, BODY = 1, ARM_R = 2, ARM_L = 3, LEG_R = 4, LEG_L = 5, LIMBS = 6;
    /** Where each limb hinges. */
    static final float[][] PIVOT = {{0, 0, 0}, {0, 0, 0}, {-5, 2, 0}, {5, 2, 0}, {-1.9f, 12, 0}, {1.9f, 12, 0}};
    /** Faces, in the order they are painted. */
    static final int AWAKE = 0, BLINK = 1, PLEASED = 2, ASIDE = 3;

    /** How a loose piece moves. Coat tails follow the leg they hang over, a pole whips, a leaf twitches, and the rest just sway. */
    enum Hang { FRONT_R, FRONT_L, BACK_R, BACK_L, SIDE_R, SIDE_L, SWAY, SWAY_SIDE, WHIP, TWITCH, BREATHE }

    static final class Loose {
        final int limb;
        final Hang hang;
        final float x, y, z, rest;
        final Mesh mesh = Mesh.model();

        Loose(int limb, Hang hang, float x, float y, float z, float rest) {
            this.limb = limb;
            this.hang = hang;
            this.x = x;
            this.y = y;
            this.z = z;
            this.rest = rest;
        }
    }

    /** Somewhere light comes from, for the scenes to put a glow round. beat is how much of it goes with the city's pulse. */
    static final class Lamp {
        final int limb, rgb;
        final float x, y, z, size, beat;

        Lamp(int limb, float x, float y, float z, float size, int rgb, float beat) {
            this.limb = limb;
            this.x = x;
            this.y = y;
            this.z = z;
            this.size = size;
            this.rgb = rgb;
            this.beat = beat;
        }
    }

    private static final Costume[] ALL = new Costume[PlayerClass.values().length];

    static Costume of(PlayerClass c) {
        if (ALL[c.ordinal()] == null) ALL[c.ordinal()] = new Costume(c);
        return ALL[c.ordinal()];
    }

    /** Clothes, and the person inside them. */
    final Mesh[] worn = new Mesh[LIMBS], bare = new Mesh[LIMBS], faces = new Mesh[4];
    final List<Loose> loose = new ArrayList<Loose>();
    final List<Lamp> lamps = new ArrayList<Lamp>();
    private final PlayerClass cls;

    private Costume(PlayerClass c) {
        cls = c;
        for (int i = 0; i < LIMBS; i++) {
            worn[i] = Mesh.model();
            bare[i] = Mesh.model();
        }
        switch (c) {
            case VANGUARD: conductor(); break;
            case BERSERKER: surgeon(); break;
            case RANGER: cleaner(); break;
            case SHADE: medic(); break;
            case PYROMANCER: keeper(); break;
            default: electrician();
        }
    }

    // ---- common pieces

    private void person(Tile face, int skin, int hair) {
        bare[HEAD].dye(skin).box(Tile.SKIN, -4, -8, -4, 8, 8, 8).box(Tile.SKIN, -1, -4.2f, -4.9f, 2, 2.4f, 1);
        for (int i = 0; i < 4; i++) faces[i] = Mesh.model().decal(face, -4, -8, -4.04f, 8, 8, i % 2 * 16, i / 2 * 16, 16, 16);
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

    private void lamp(int limb, float x, float y, float z, float size, int rgb, float beat) {
        lamps.add(new Lamp(limb, x, y, z, size, rgb, beat));
    }

    /** Left arm pieces are the right arm's, mirrored. */
    private Mesh arm(int a) {
        return worn[a].push().size(a == ARM_R ? 1 : -1, 1, 1);
    }

    private void sleeve(int a, Tile t, int dye, float from, float to, float r, float flare) {
        // The foot of a taper is the wide end, so the width is given at the cuff.
        arm(a).dye(dye).taper(t, -1 - (2 + r) * flare, from, -(2 + r) * flare, 2 * (2 + r) * flare, to - from, 2 * (2 + r) * flare, 1 / flare, 1 / flare).pop();
    }

    /** A cuff, or anything else that goes round an arm. */
    private void cuff(int a, Tile t, int dye, float y, float h, float r) {
        arm(a).dye(dye).box(t, -3 - r, y, -2 - r, 4 + 2 * r, h, 4 + 2 * r).pop();
    }

    private void legs(Tile t, int dye, float to, float r) {
        for (int l = LEG_R; l <= LEG_L; l++) worn[l].dye(dye).box(t, -2 - r, -r, -2 - r, 4 + 2 * r, to + r, 4 + 2 * r);
    }

    private void boots(Tile t, int dye, int sole, float height, float r) {
        for (int l = LEG_R; l <= LEG_L; l++) {
            worn[l].dye(dye).box(t, -2 - r, 12 - height, -2 - r, 4 + 2 * r, height, 4 + 2 * r).box(t, -2 - r, 9.4f, -3.8f - r, 4 + 2 * r, 2.6f, 2.2f);
            worn[l].dye(sole).box(Tile.RUBBER, -2.3f - r, 11.3f, -4.1f - r, 4.6f + 2 * r, .8f, 6.5f + 2 * r);
        }
    }

    /** Six coat tails, split all round, so a stride opens them instead of passing through. */
    private void tails(Tile t, int dye, float top, float length, float flare, int lining) {
        for (int s = -1; s <= 1; s += 2) {
            Mesh f = loose(BODY, s < 0 ? Hang.FRONT_R : Hang.FRONT_L, s * 2.4f, top, -2.4f, -4 * flare);
            f.dye(dye).taper(t, -2.6f, 0, -.7f, 5.2f, length, 1.1f, .9f, 1);
            if (lining != 0) f.dye(lining).box(Tile.LINEN, s < 0 ? 1.7f : -2.7f, .3f, -.3f, 1, length - .5f, 1.1f);
            loose(BODY, s < 0 ? Hang.BACK_R : Hang.BACK_L, s * 2.4f, top, 2.4f, 5 * flare).dye(dye).taper(t, -2.6f, 0, -.4f, 5.2f, length, 1.1f, .9f, 1);
            loose(BODY, s < 0 ? Hang.SIDE_R : Hang.SIDE_L, s * 4.4f, top, 0, 5 * flare).dye(dye).taper(t, -.6f, 0, -2.7f, 1.2f, length - .4f, 5.4f, 1, .9f);
        }
    }

    /** Over one shoulder and down to the other hip, front and back. */
    private static void strap(Mesh m, Tile t, int dye, boolean fromLeft, float y, float width, float out) {
        for (int side = -1; side <= 1; side += 2)
            m.push().at(0, y + 5.4f, side * (2.5f + out)).turn(0, 0, (fromLeft ? 1 : -1) * 38).dye(dye).box(t, -width / 2, -7.2f, -.35f, width, 14.4f, .7f).pop();
    }

    /** A hoop of straight pieces, hung flat against the +z or -z side. */
    private static void coil(Mesh m, Tile t, int dye, float rx, float ry, int n, float thick) {
        m.dye(dye);
        for (int i = 0; i < n; i++) {
            double a = i * 2 * Math.PI / n, b = (i + 1) * 2 * Math.PI / n;
            float x0 = (float) Math.cos(a) * rx, y0 = (float) Math.sin(a) * ry, x1 = (float) Math.cos(b) * rx, y1 = (float) Math.sin(b) * ry;
            float len = (float) Math.hypot(x1 - x0, y1 - y0) + thick * .45f, ang = (float) Math.toDegrees(Math.atan2(y1 - y0, x1 - x0));
            m.push().at((x0 + x1) / 2, (y0 + y1) / 2, (i % 2) * .05f).turn(0, 0, ang).mid(t, len, thick, thick).pop();
        }
    }

    /** One leaf, from (x, y, z), growing along a direction. */
    private static void leaf(Mesh m, Tile t, int dye, float x, float y, float z, float dx, float dy, float dz, float length, float width, float droop) {
        m.push().at(x, y, z).grow(dx, dy, dz).dye(dye).leaf(t, length, width, Mesh.OVAL, droop, 22).pop();
    }

    private static final int LEAF = 0x7FB052, YOUNG = 0xB0CC68, DEEP = 0x3B6E3A, SAP = 0xFF5A3A, AMBER = 0xFFB848;

    // ---- the six workers

    /**
     * Tram Conductor. The pole that took current off the wire has rooted down his back, one brass knuckle to each of his own,
     * and his ticket machine has taken to printing on leaf.
     */
    private void conductor() {
        int coat = 0x3A5878, dark = 0x26394E, red = 0xB4382A, glove = 0xEDE8D8;
        person(Tile.FACE_CONDUCTOR, 0xD8B093, 0x9A9284);
        bare[HEAD].box(Tile.HAIR, -4.5f, -7.4f, -1.4f, 1, 4, 5.6f).box(Tile.HAIR, 3.5f, -7.4f, -1.4f, 1, 4, 5.6f).box(Tile.HAIR, -4.4f, -7.4f, 3.4f, 8.8f, 5.4f, 1.2f);
        // A moustache kept to regulation width.
        for (int s = -1; s <= 1; s += 2) bare[HEAD].push().at(s * 1.6f, -2.2f, -4.7f).turn(0, 0, s * 14).mid(Tile.HAIR, 3.4f, 1.5f, 1).pop();

        Mesh h = worn[HEAD];
        h.push().at(0, -7.6f, 0).turn(-5, 0, 0);
        h.dye(red).box(Tile.CLOTH, -4.7f, -1.8f, -4.7f, 9.4f, 2.4f, 9.4f);
        h.dye(coat).taper(Tile.CLOTH, -4.8f, -4.6f, -4.8f, 9.6f, 2.9f, 9.6f, 1.22f, 1.22f).box(Tile.CLOTH, -5.7f, -5.6f, -5.7f, 11.4f, 1.2f, 11.4f);
        h.dye(0xFFFFFF).box(Tile.COPPER, -5, -.2f, -5, 10, .7f, 10);
        h.push().at(0, .4f, -4.6f).turn(-18, 0, 0).dye(0x23262A).box(Tile.RUBBER, -4.4f, -.4f, -3, 8.8f, .8f, 3.4f).pop();
        // The badge is a headlamp, from the last tram he had. It opens when something is on the line.
        h.dye(0xFFFFFF).box(Tile.COPPER, -2, -4.8f, -6, 4, 4, 1.4f).glow(true).box(Tile.LENS, -1.4f, -4.2f, -6.3f, 2.8f, 2.8f, .8f).glow(false).pop();
        lamp(HEAD, 0, -10.6f, -6.6f, 8, AMBER, .3f);

        Mesh b = worn[BODY];
        b.dye(coat).box(Tile.CLOTH, -4.6f, -.3f, -2.6f, 9.2f, 12.4f, 5.2f).box(Tile.CLOTH, -4, 0, -3.2f, 8, 11.8f, 1);
        b.dye(dark).box(Tile.CLOTH, -4.6f, -1.6f, -3, 9.2f, 2.2f, 6).dye(red).box(Tile.CLOTH, -4.7f, -1.7f, -3.15f, 2, 2.3f, 1).box(Tile.CLOTH, 2.7f, -1.7f, -3.15f, 2, 2.3f, 1);
        for (int i = 0; i < 4; i++) for (int s = -1; s <= 1; s += 2) b.dye(0xFFFFFF).box(Tile.COPPER, s * 2.7f - .55f, 1.5f + i * 2.2f, -3.6f, 1.1f, 1.1f, .6f);
        b.dye(0x3A2A1E).box(Tile.HIDE, -4.9f, 10.2f, -3.4f, 9.8f, 1.7f, 6.5f);
        strap(b, Tile.HIDE, 0x5A3C28, true, .2f, 1.5f, .95f);
        // The machine, on his right hip, and what it holds on with.
        b.push().at(-3.6f, 8.6f, -4.6f).turn(0, 14, 4);
        b.dye(0xFFFFFF).box(Tile.VERDIGRIS, -2.6f, -2.8f, -1.6f, 5.2f, 5.4f, 3.2f).box(Tile.COPPER, -2.9f, -3.2f, -1.9f, 5.8f, .9f, 3.8f).box(Tile.COPPER, -2.9f, 2.2f, -1.9f, 5.8f, .9f, 3.8f);
        b.box(Tile.CERAMIC, -1.8f, -1.8f, -2, 3.6f, 2.4f, .6f).box(Tile.DARK, -1.5f, 1.2f, -2, 3, .7f, .6f);
        b.glow(true).dye(AMBER).box(Tile.WHITE, -1.3f, -1.3f, -2.2f, .9f, 1.3f, .4f).box(Tile.WHITE, .4f, -1.3f, -2.2f, .9f, 1.3f, .4f).glow(false).dye(0xFFFFFF);
        b.box(Tile.COPPER, -3.6f, -1.2f, -.5f, 1, 1, 1).box(Tile.COPPER, -3.9f, -1.4f, -2.6f, .7f, .9f, 3).pop();
        float[][] roots = {{-1.4f, 7, -3.9f, 1.8f, 3.6f}, {-1.2f, 9.4f, -4, 3.4f, 8.6f}, {-4.4f, 6.4f, -3.4f, -3.6f, 2.4f}};
        for (float[] r : roots) b.limb(Tile.BARK, Mesh.p(r[0] - .6f, r[1], r[2], 1.3f), Mesh.p((r[0] + r[3]) / 2, (r[1] + r[4]) / 2 + .8f, r[2] - .1f, 1), Mesh.p(r[3], r[4], r[2] + .5f, .6f));

        // His back: copper and bone, turn about, and flesh between them where the coat no longer closes.
        b.box(Tile.FLESH, -1.5f, -1, 2.3f, 3, 11.4f, .7f);
        for (int i = 0; i < 5; i++) {
            float y = -1 + i * 2.2f, w = i == 1 ? 4.6f : 3.6f - i * .25f;
            b.dye(0xFFFFFF).box(i % 2 == 0 ? Tile.COPPER : Tile.TOOTH, -w / 2, y, 2.4f, w, 1.6f, 1.6f - i * .12f);
            for (int s = -1; s <= 1; s += 2) b.push().at(s * w / 2, y + .8f, 3).turn(0, 0, s * -24).box(Tile.BARK, s < 0 ? -2.2f : 0, -.5f, -.5f, 2.2f, 1, 1).pop();
        }
        b.box(Tile.PLATED, -1.9f, -.6f, 3.4f, 3.8f, 3.4f, 2.2f).box(Tile.COPPER, -1.3f, -1.4f, 3.8f, 2.6f, 1.4f, 2);
        Mesh p = loose(BODY, Hang.WHIP, 0, -.2f, 5, 0);
        p.limb(Tile.BARK, Mesh.p(0, 0, 0, 2.2f), Mesh.p(.6f, -5, 2, 1.8f), Mesh.p(1.6f, -10, 5, 1.6f));
        p.limb(Tile.COPPER, Mesh.p(1.5f, -9.4f, 4.7f, 1.1f), Mesh.p(4.4f, -21, 11, 1));
        for (int i = 0; i < 3; i++) p.push().at(.2f + i * .3f, -1.4f - i * 1.2f, .5f + i * .5f).turn(-22, 0, 7).dye(0x9AA0A0).mid(Tile.PLATED, 3.2f - i * .3f, .6f, 3.2f - i * .3f).pop();
        // The shoe that ran along the wire, and still has something in it.
        p.dye(0xFFFFFF).push().at(4.4f, -21, 11).box(Tile.PORCELAIN, -1.2f, -1.2f, -1.2f, 2.4f, 2, 2.4f).box(Tile.COPPER, -2.4f, -2.2f, -.6f, 4.8f, 1, 1.2f).box(Tile.COPPER, -2.6f, -3.6f, -.6f, .9f, 1.8f, 1.2f).box(Tile.COPPER, 1.7f, -3.6f, -.6f, .9f, 1.8f, 1.2f);
        p.glow(true).dye(0xBFE8FF).box(Tile.WHITE, -.8f, -3.4f, -.4f, 1.6f, .8f, .8f).glow(false).pop();
        leaf(p, Tile.LEAF, LEAF, 1.6f, -10, 5, -1, -.8f, .4f, 4.4f, 2.4f, 40);
        leaf(p, Tile.LEAF, YOUNG, 2.6f, -14, 7, 1, -.5f, .2f, 3.4f, 2, 40);
        leaf(p, Tile.LEAF, DEEP, 1, -6.4f, 3, 1, -.4f, 1, 4, 2.4f, 50);

        for (int a = ARM_R; a <= ARM_L; a++) {
            sleeve(a, Tile.CLOTH, coat, -2.4f, 7, .45f, 1.08f);
            for (int i = 0; i < 3; i++) cuff(a, i == 1 ? Tile.CLOTH : Tile.COPPER, i == 1 ? red : 0xFFFFFF, 4.4f + i * .9f, .8f, .75f);
            // White gloves: a signal has to be seen from a long way off.
            cuff(a, Tile.LINEN, glove, 7, 3.3f, .4f);
            cuff(a, Tile.LINEN, glove, 6.5f, 1, .8f);
            arm(a).dye(0xFFFFFF).box(Tile.COPPER, -4, -2.9f, -2.6f, 4.8f, .9f, 5.2f).dye(red).box(Tile.CLOTH, -4.1f, -2.4f, -2.7f, .8f, 1.6f, 5.4f).pop();
        }
        legs(Tile.CLOTH, 0x2B3440, 11, .3f);
        for (int l = LEG_R; l <= LEG_L; l++) worn[l].dye(red).box(Tile.CLOTH, l == LEG_R ? -2.5f : 2, 0, -.5f, .5f, 9, 1);
        boots(Tile.HIDE, 0x3A2C24, 0x1E1A18, 3.4f, .4f);
        tails(Tile.FOLDS, coat, 11.4f, 9.4f, 1.1f, red);
        // Six to a strip, and it has run on a bit.
        Mesh t = loose(BODY, Hang.SWAY, -3.9f, 10.4f, -6.6f, 0);
        t.dye(0xFFFFFF).decal(Tile.TICKET, -2, 0, 0, 4, 8, 0, 0, 16, 32).decal(Tile.TICKET, -2, 7.8f, .4f, 4, 4, 0, 0, 16, 16);
    }

    /**
     * Tree Surgeon. An oak took her left arm and, over a wet spring, gave her one of its own. She has kept it pollarded.
     */
    private void surgeon() {
        int shirt = 0xA8926A, canvas = 0x7E6A44, orange = 0xD9682B, web = 0xB43A26;
        person(Tile.FACE_SURGEON, 0xDB9F7C, 0xA04420);
        bare[HEAD].box(Tile.HAIR, -4.5f, -7, -1.8f, 1, 4.6f, 5.8f).box(Tile.HAIR, 3.5f, -7, -1.8f, 1, 4.6f, 5.8f).box(Tile.HAIR, -4.4f, -7, 3.4f, 8.8f, 6.6f, 1.2f);
        for (int i = 0; i < 5; i++) bare[HEAD].push().at(-2.6f - i * .2f, -.6f + i * 1.7f, 4.3f - i * .1f).turn(0, 0, i % 2 == 0 ? 16 : -16).mid(Tile.HAIR, 2.5f - i * .25f, 2, 2).pop();
        bare[HEAD].dye(0xE0B23C).box(Tile.LINEN, -4.4f, 6.8f, 3.1f, 1.8f, 1, 1.6f);

        Mesh h = worn[HEAD];
        h.push().turn(-4, 0, 0).dye(orange);
        h.box(Tile.RUBBER, -4.8f, -7.4f, -4.8f, 9.6f, 1.6f, 9.6f).box(Tile.RUBBER, -4.4f, -9.4f, -4.4f, 8.8f, 2.2f, 8.8f).box(Tile.RUBBER, -3.4f, -10.2f, -3.6f, 6.8f, 1, 7.4f).box(Tile.RUBBER, -.8f, -10.8f, -3.8f, 1.6f, 1.4f, 7.8f);
        h.box(Tile.RUBBER, -4.4f, -6.7f, -6.6f, 8.8f, .9f, 2.2f);
        // Both ears covered, and the visor up out of the way, where it stays until something comes down.
        for (int s = -1; s <= 1; s += 2) h.dye(0x2A2E2C).box(Tile.RUBBER, s * 5.5f - .9f, -6.4f, -1.9f, 1.8f, 4.4f, 3.8f).dye(web).box(Tile.RUBBER, s * 6.4f - .4f, -5.4f, -1, .8f, 2.4f, 2).dye(0x2A2E2C).box(Tile.PLATED, s * 5.2f - .3f, -9, -.4f, .6f, 3, .8f);
        h.push().at(0, -8.6f, -4.6f).turn(-118, 0, 0).dye(0xFFFFFF).decal(Tile.VEIL, -4.8f, 0, -.8f, 9.6f, 7.4f).dye(0x2A2E2C).box(Tile.PLATED, -5.2f, 0, -1.2f, .8f, 7.8f, .8f).box(Tile.PLATED, 4.4f, 0, -1.2f, .8f, 7.8f, .8f).box(Tile.PLATED, -5.2f, 7.2f, -1.2f, 10.4f, .8f, .8f).pop();
        h.pop();

        Mesh b = worn[BODY];
        b.dye(shirt).box(Tile.CLOTH, -4.6f, -.3f, -2.6f, 9.2f, 12.2f, 5.2f).box(Tile.CLOTH, -3.2f, -1, -2.9f, 6.4f, 1.4f, 5.7f);
        b.dye(canvas).box(Tile.HIDE, -4.8f, 7, -2.9f, 9.6f, 5.2f, 5.8f);
        for (int s = -1; s <= 1; s += 2) {
            b.dye(web).box(Tile.WEBBING, s * 2.6f - .8f, -.6f, -3.1f, 1.6f, 11, .7f).box(Tile.WEBBING, s * 2.6f - .8f, -.6f, 2.4f, 1.6f, 11, .7f).box(Tile.WEBBING, s * 2.6f - .8f, -.8f, -3, 1.6f, .7f, 6);
        }
        b.box(Tile.WEBBING, -5, 9.4f, -3.4f, 10, 2, 6.8f).box(Tile.WEBBING, -4.7f, 3.4f, -3.3f, 9.4f, 1.3f, .6f).dye(0xFFFFFF).box(Tile.IRON, -1.5f, 9, -4, 3, 2.8f, .8f).box(Tile.DARK, -.7f, 9.8f, -4.1f, 1.4f, 1.2f, .3f);
        b.dye(0xC8CCC4).box(Tile.PLATED, -.9f, 2.9f, -3.9f, 1.8f, 2.2f, .7f);
        for (int i = 0; i < 3; i++) b.dye(i == 1 ? orange : 0xC8CCC4).push().at(4.6f, 11.6f, -2 + i * 1.9f).turn(0, 0, -8 - i * 5).box(Tile.PLATED, -.3f, 0, -.6f, .7f, 2.6f, 1.3f).pop();
        // Bark over the collarbone and halfway down one side: it has not finished.
        float[][] plates = {{1.6f, -1.1f, 3.6f, 3.4f}, {3, 1.8f, 2.2f, 3.2f}, {2.2f, 1.6f, 1.4f, 2}, {3.6f, 4.6f, 1.5f, 2.6f}};
        for (int i = 0; i < plates.length; i++) b.dye(0xFFFFFF).box(Tile.BARK, plates[i][0], plates[i][1], -3.5f + i * .1f, plates[i][2], plates[i][3], 1.2f).box(Tile.BARK, plates[i][0], plates[i][1] - .3f, 2.3f - i * .1f, plates[i][2], plates[i][3] + .6f, 1.3f);
        b.limb(Tile.BARK, Mesh.p(2.6f, 4, -3.4f, 1.2f), Mesh.p(1, 6.4f, -3.6f, .9f), Mesh.p(1.4f, 8.8f, -3.5f, .6f));

        // Rope on one hip, the long saw on the other.
        for (int k = 0; k < 2; k++) {
            b.push().at(5.7f + k * 1.1f, 12.6f - k * .5f, .4f).turn(0, 90 + k * 9, 0);
            coil(b, Tile.GAUZE, k == 0 ? 0xD8C08A : 0xC87838, 2.7f, 3.7f, 8, 1.1f);
            b.pop();
        }
        Mesh saw = loose(BODY, Hang.SIDE_R, -5.5f, 9.6f, .6f, 3);
        saw.dye(web).box(Tile.WOOD, -.7f, -2.6f, -1, 1.4f, 4, 2.2f).dye(0x3A3226).box(Tile.HIDE, -.8f, 1.2f, -1.4f, 1.6f, 9.4f, 3).push().at(0, 10.4f, .1f).turn(24, 0, 0).box(Tile.HIDE, -.7f, -.6f, -1.3f, 1.4f, 3.4f, 2.6f).pop();

        // Her own arm, sleeve rolled.
        sleeve(ARM_R, Tile.CLOTH, shirt, -2.4f, 3, .5f, 1.06f);
        cuff(ARM_R, Tile.CLOTH, 0xC0AA80, 2.6f, 1.6f, .85f);
        cuff(ARM_R, Tile.HIDE, 0xC89A4C, 6, 4.3f, .45f);
        cuff(ARM_R, Tile.HIDE, orange, 5.4f, 1.4f, .8f);

        // And the other. Cut back at the shoulder, where the rings show and it still bleeds a little.
        Mesh l = worn[ARM_L].dye(0xFFFFFF);
        l.box(Tile.BARK, -1.6f, -3.6f, -3.2f, 6.2f, 5.4f, 6.4f).box(Tile.BARK, -1.4f, 1.4f, -2.7f, 5.2f, 4, 5.4f);
        l.box(Tile.BARK, -2, 4.6f, -3.3f, 6.6f, 3.6f, 6.6f).box(Tile.BARK, -1.5f, 7.6f, -2.8f, 5.6f, 2.6f, 5.6f);
        l.push().at(3.2f, -3.2f, .2f).turn(0, 0, 38).box(Tile.BARK, -2.3f, -3, -2.3f, 4.6f, 4, 4.6f).push().at(0, -3.05f, 0).turn(-90, 0, 0).decal(Tile.RINGS, -2.3f, -2.3f, 0, 4.6f, 4.6f).pop().pop();
        // Two of its fingers are branches. She files them.
        for (int i = 0; i < 3; i++) l.limb(Tile.BARK, Mesh.p(-.8f + i * 1.9f, 9.6f, -1.6f + i * .5f, 1.7f), Mesh.p(-1.2f + i * 2.2f, 12, -2.6f + i * .4f, 1.4f), Mesh.p(-.8f + i * 1.7f, 14, -2.2f + i * .3f, .9f));
        l.limb(Tile.BARK, Mesh.p(-1.4f, 8.6f, .8f, 1.6f), Mesh.p(-2.7f, 11, -.4f, 1.1f));
        for (int i = 0; i < 2; i++) l.push().at(4.4f, 2.6f + i * 2.2f, 1 - i * 1.8f).dye(0xFFFFFF).box(Tile.SHELF, -.4f, -.5f, -1.8f + i * .4f, 2.4f - i * .6f, 1, 3.6f - i * .8f).pop();
        l.glow(true).box(Tile.SAP, 1.2f, 1.6f, -2.85f, .7f, 3.6f, .4f).box(Tile.SAP, .4f, 5, -3.45f, .7f, 3, .4f).box(Tile.SAP, 1, 4.9f, -3.45f, .9f, .6f, .4f).glow(false);
        lamp(ARM_L, 1.4f, 4.4f, -4, 6, 0xF08A2A, .9f);
        l.limb(Tile.BARK, Mesh.p(1.2f, -3, 1.6f, 1.6f), Mesh.p(1.8f, -7, 2.6f, 1.2f), Mesh.p(.8f, -10.4f, 2.2f, .8f));
        Mesh twig = loose(ARM_L, Hang.TWITCH, .8f, -10, 2.2f, 0);
        for (int i = 0; i < 5; i++) leaf(twig, Tile.LEAF, i % 3 == 0 ? YOUNG : i % 3 == 1 ? LEAF : DEEP, 0, 0, 0, (float) Math.sin(i * 1.26 + .5), -.7f, (float) Math.cos(i * 1.26 + .5), 4.6f - i % 2, 2.8f, 46);
        Mesh sprig = loose(ARM_L, Hang.TWITCH, 4.2f, 5.6f, 2.6f, 0);
        for (int i = 0; i < 3; i++) leaf(sprig, Tile.LEAF, i == 1 ? YOUNG : LEAF, 0, 0, 0, 1, -.5f + i * .5f, .7f - i * .3f, 3.8f, 2.4f, 40);

        legs(Tile.HIDE, canvas, 11, .4f);
        for (int g = LEG_R; g <= LEG_L; g++) {
            int in = g == LEG_R ? -1 : 1;
            worn[g].dye(web).box(Tile.WEBBING, -2.7f, 1.6f, -2.7f, 5.4f, 1.3f, 5.4f).dye(orange).box(Tile.RUBBER, -2.7f, 5.4f, -2.8f, 5.4f, 4, 5.6f).dye(0xE8D8B0).box(Tile.LINEN, -2.8f, 6.6f, -2.9f, 5.6f, .8f, 5.8f);
            // Spikes, for going up things that would rather you did not.
            worn[g].dye(0xC8CCC4).box(Tile.PLATED, in * 2.7f - .35f, 5.8f, -.7f, .7f, 5.6f, 1.4f).push().at(in * 2.8f, 11, 0).turn(0, 0, in * -32).box(Tile.PLATED, -.4f, 0, -.5f, .8f, 1.3f, 1).pop();
        }
        boots(Tile.HIDE, 0x5A3E28, 0x241E1A, 3, .5f);
        for (int s = -1; s <= 1; s += 2) loose(BODY, s < 0 ? Hang.FRONT_R : Hang.FRONT_L, s * 2.4f, 11.8f, -3, -3).dye(canvas).box(Tile.HIDE, -2.3f, 0, -.6f, 4.6f, 5.4f, 1);
    }

    /**
     * Window Cleaner. Nobody has tied him on for years. His palms and knees do it, and what lives in the bucket is staying.
     */
    private void cleaner() {
        int overall = 0x7E9AA0, seam = 0x5F7A82, cream = 0xE4DCC4, navy = 0x35485A, green = 0x86B04A, wet = 0x5C8A3C, yellow = 0xE2B93C;
        person(Tile.FACE_CLEANER, 0x8E6146, 0x241914);
        bare[HEAD].box(Tile.HAIR, -4.4f, -7.6f, -1.2f, .9f, 4.4f, 5.2f).box(Tile.HAIR, 3.5f, -7.6f, -1.2f, .9f, 4.4f, 5.2f).box(Tile.HAIR, -4.4f, -7.6f, 3.4f, 8.8f, 6, 1.1f);

        Mesh h = worn[HEAD];
        h.push().turn(-9, 0, 0).dye(0xC8932E).box(Tile.WOOL, -4.8f, -8.2f, -4.8f, 9.6f, 2.6f, 9.6f).dye(yellow).box(Tile.WOOL, -4.5f, -10.6f, -4.5f, 9, 2.6f, 9).box(Tile.WOOL, -3.4f, -12, -3.2f, 6.8f, 1.6f, 6.8f).pop();
        // There was a bobble on it once. It has gone to seed.
        Mesh clock = loose(HEAD, Hang.TWITCH, .4f, -11.8f, 1.6f, 0);
        clock.dye(green).box(Tile.STEM, -.35f, -2.6f, -.35f, .7f, 2.8f, .7f).dye(0xF4F2E6);
        for (int i = 0; i < 9; i++) clock.push().at(0, -4.4f, 0).turn(i * 73, i * 40, i * 57).box(Tile.WHITE, -.25f, -2.6f, -.25f, .5f, 5.2f, .5f).pop();
        clock.push().at(0, -4.4f, 0).ball(Tile.PAD, 1.5f, 1.5f, 1.5f).pop();

        Mesh b = worn[BODY];
        for (int i = 0; i < 6; i++) b.dye(i % 2 == 0 ? cream : navy).box(Tile.LINEN, -4.5f, -.3f + i * 1.1f, -2.5f, 9, 1.1f, 5);
        b.dye(overall).box(Tile.CLOTH, -4.7f, 5.4f, -2.7f, 9.4f, 6.8f, 5.4f).box(Tile.CLOTH, -3.4f, 1.6f, -3.1f, 6.8f, 4.4f, 1).box(Tile.CLOTH, -3, 3, 2.3f, 6, 3, .8f);
        b.dye(seam).box(Tile.CLOTH, -2, 2.8f, -3.5f, 4, 3, .6f);
        for (int s = -1; s <= 1; s += 2) b.dye(overall).box(Tile.WEBBING, s * 2.7f - .7f, -.6f, -2.9f, 1.4f, 3, .6f).push().at(s * 1.6f, 1.4f, 2.7f).turn(0, 0, s * 24).box(Tile.WEBBING, -.7f, -2.4f, -.3f, 1.4f, 5, .6f).pop().box(Tile.WEBBING, s * 2.7f - .7f, -.8f, -2.8f, 1.4f, .7f, 5.7f).dye(0xFFFFFF).box(Tile.COPPER, s * 2.7f - .6f, 1.8f, -3.4f, 1.2f, 1.2f, .5f);
        b.dye(0x4A3A2C).box(Tile.WEBBING, -4.9f, 9.6f, -3, 9.8f, 1.6f, 6).dye(0xC8CCC4).box(Tile.PLATED, -1, 9.2f, -3.6f, 2, 2.4f, .7f);

        // The long squeegee over his right shoulder: the one shape in the city that means a clean window.
        b.push().at(-1.4f, 4, 3.6f).turn(0, 0, -17);
        b.dye(0xFFFFFF).box(Tile.COPPER, -.55f, -18, -.55f, 1.1f, 27, 1.1f).dye(0x4A3A2C).box(Tile.RUBBER, -.9f, 3, -.9f, 1.8f, 5.6f, 1.8f);
        b.dye(0xC8CCC4).box(Tile.PLATED, -1.1f, -19.6f, -1.1f, 2.2f, 2.6f, 2.2f).box(Tile.PLATED, -7.2f, -20.8f, -.9f, 14.4f, 1.4f, 1.8f).dye(0x23282A).box(Tile.RUBBER, -7.6f, -22, -.4f, 15.2f, 1.4f, .8f);
        b.pop();
        // A sponge the size of a cushion. It lets go of water when it wants to.
        Mesh sp = loose(BODY, Hang.BREATHE, 6.3f, -1, .2f, 0);
        sp.size(.94f, .94f, .94f);
        sp.dye(yellow).box(Tile.SPONGE, -3, -2.6f, -3.4f, 6.4f, 3.8f, 6.8f).box(Tile.SPONGE, -2, -4, -2.4f, 4.4f, 1.6f, 4.6f).box(Tile.SPONGE, 1, .6f, -2.2f, 2.8f, 2.6f, 4.4f);
        sp.dye(0xFFFFFF).box(Tile.MOSS, -1.4f, -4.3f, .4f, 2.8f, .8f, 2.2f).box(Tile.MOSS, 1.6f, -2.9f, -2.8f, 2.2f, .7f, 2);
        for (int i = 0; i < 3; i++) leaf(sp, Tile.BLADE, i == 1 ? YOUNG : LEAF, -.6f + i * .8f, -4.2f, 1.2f, -.5f + i * .5f, -1, .2f, 3.2f - i % 2, 1.2f, 30);

        // Sleeves to the elbow, then root, then something that has no business letting go of glass.
        for (int a = ARM_R; a <= ARM_L; a++) {
            for (int i = 0; i < 5; i++) cuff(a, Tile.LINEN, i % 2 == 0 ? navy : cream, -2.4f + i * 1.2f, 1.2f, .4f);
            cuff(a, Tile.LINEN, cream, 3.2f, 1.3f, .8f);
            cuff(a, Tile.STEM, wet, 5.4f, 3.2f, .4f);
            arm(a).dye(green).box(Tile.STEM, -3.7f, 7.8f, -2.8f, 5.4f, 2, 5.6f);
            // Flat round pads, one to a finger and one for the palm.
            Mesh p = worn[a];
            for (int i = 0; i < 4; i++) p.push().at(-3 + i * 1.35f, 9.6f, i == 0 || i == 3 ? -2.2f : -3).dye(green).box(Tile.STEM, -.45f, -.4f, -.5f, .9f, 2, 1).dye(YOUNG).box(Tile.PAD, -.95f, 1.2f, -1, 1.9f, 1.1f, 2).pop();
            p.dye(YOUNG).box(Tile.PAD, -3.3f, 9.6f, -1, 4.6f, 1.2f, 3.6f).pop();
            for (int i = 0; i < 3; i++) arm(a).limb(Tile.BARK, Mesh.p(-3.2f, 4 + i * 1.2f, -1 + i, .9f), Mesh.p(-4.6f, 5.6f + i, -1.6f + i * 1.3f, .7f), Mesh.p(-4.2f, 7.4f + i * .6f, -2 + i * 1.6f, .5f)).pop();
        }
        legs(Tile.CLOTH, overall, 11, .4f);
        for (int l = LEG_R; l <= LEG_L; l++) {
            worn[l].dye(wet).box(Tile.STEM, -2.2f, 3.6f, -3.1f, 4.4f, 4.2f, .9f).dye(YOUNG).push().at(0, 5.7f, -3.1f).box(Tile.PAD, -2.6f, -2.3f, -.9f, 5.2f, 4.6f, 1).box(Tile.PAD, -1.7f, -3, -.8f, 3.4f, 6, .8f).pop();
            worn[l].dye(seam).box(Tile.CLOTH, -2.6f, 9, -2.6f, 5.2f, 1.2f, 5.2f);
        }
        boots(Tile.RUBBER, 0x3E4A44, 0x23282A, 2.4f, .6f);
        for (int l = LEG_R; l <= LEG_L; l++) for (int i = -1; i <= 1; i++) worn[l].dye(i == 0 ? YOUNG : green).box(Tile.PAD, i * 1.8f - .8f, 10.9f, -5.7f - (i == 0 ? 1 : 0), 1.6f, 1.25f, 2.2f);
        // Bucket: water, weed, and a lodger.
        Mesh k = loose(BODY, Hang.SWAY_SIDE, 6.8f, 9.4f, -2.2f, -6);
        for (int s = -1; s <= 1; s += 2) k.dye(0xB8BEB8).push().at(0, 0, 0).turn(s * 34, 0, 0).box(Tile.PLATED, -.3f, 0, -.3f, .6f, 4.6f, .6f).pop();
        k.dye(0xA8B4B0).taper(Tile.PLATED, -2.2f, 3.6f, -2.2f, 4.4f, 5.4f, 4.4f, 1.3f, 1.3f).dye(0xC8CCC4).box(Tile.PLATED, -3, 3.2f, -3, 6, .8f, .7f).box(Tile.PLATED, -3, 3.2f, 2.3f, 6, .8f, .7f).box(Tile.PLATED, -3, 3.2f, -3, .7f, .8f, 6).box(Tile.PLATED, 2.3f, 3.2f, -3, .7f, .8f, 6);
        k.dye(0x5A8A6A).box(Tile.GLASS, -2.5f, 3.7f, -2.5f, 5, .3f, 5).dye(0xFFFFFF).box(Tile.MOSS, -2.4f, 3.5f, .6f, 2, .3f, 1.8f).box(Tile.MOSS, .8f, 3.5f, -2.3f, 1.4f, .3f, 1.4f);
    }

    /** Eyes, brow and front feet, sitting in water up to the chin at y = 0 and looking along -z. */
    static void frog(Mesh m) {
        m.dye(0x7FA83A).box(Tile.STEM, -1.6f, -1.7f, -1.6f, 3.2f, 2, 3).dye(0xC6D07A).box(Tile.PAD, -1.4f, -.8f, -1.8f, 2.8f, 1, .6f);
        for (int s = -1; s <= 1; s += 2) {
            m.dye(0x8FB846).box(Tile.STEM, s * 1.1f - .65f, -2.7f, -1.3f, 1.3f, 1.4f, 1.5f).dye(0xE8B030).box(Tile.WHITE, s * 1.1f - .45f, -2.5f, -1.5f, .9f, .9f, .4f).dye(0x14100C).box(Tile.WHITE, s * 1.1f - .35f, -2.2f, -1.6f, .7f, .3f, .3f);
            m.dye(0x8FB846).box(Tile.STEM, s * 1.7f - .4f, -.5f, -2.3f, .8f, .5f, 1);
        }
    }

    /**
     * Medic. A drip stand has taken root at the hip. The bag is a fruit now, and it is not clear any more which of them
     * is keeping the other going.
     */
    private void medic() {
        int tunic = 0x6E8C80, pale = 0xA9BEB0, cape = 0x2E4A48, red = 0x9A3236, white = 0xE4E2D4;
        person(Tile.FACE_MEDIC, 0xD8B8A4, 0x2A2224);
        bare[HEAD].box(Tile.HAIR, -4.4f, -7.4f, -3, .9f, 5.6f, 6.6f).box(Tile.HAIR, 3.5f, -7.4f, -3, .9f, 5.6f, 6.6f).box(Tile.HAIR, -4.4f, -7.4f, 3.3f, 8.8f, 6.8f, 1.2f).push().at(0, -4, 5).ball(Tile.HAIR, 2.4f, 2.2f, 1.8f).pop();

        Mesh h = worn[HEAD];
        h.push().turn(-5, 0, 0).dye(tunic).box(Tile.LINEN, -4.7f, -8.2f, -4.7f, 9.4f, 2.4f, 9.4f).box(Tile.LINEN, -4.9f, -10, -4.2f, 9.8f, 2.4f, 9.6f).box(Tile.LINEN, -3.8f, -10.8f, -2.8f, 7.6f, 1.2f, 7.4f);
        h.dye(0x3A3436).box(Tile.WEBBING, -4.9f, -7.4f, -4.9f, 9.8f, 1, 9.8f);
        // The mirror with the hole in it. It is looking down your throat from there.
        h.push().at(-1.6f, -8.8f, -5.3f).turn(-14, 0, 0).dye(0xD0D6D2).box(Tile.PLATED, -2.4f, -1.5f, -.6f, 4.8f, 3, .7f).box(Tile.PLATED, -1.5f, -2.4f, -.59f, 3, 4.8f, .68f).glow(true).dye(0xE8F4E4).box(Tile.WHITE, -1.6f, -1.6f, -.75f, 3.2f, 3.2f, .2f).glow(false).dye(0x120E10).box(Tile.WHITE, -.6f, -.6f, -.9f, 1.2f, 1.2f, .3f).pop();
        h.pop();
        h.dye(pale).box(Tile.GAUZE, -4.55f, -3.9f, -4.9f, 9.1f, 4.4f, 5).box(Tile.GAUZE, -3, -3, -5.3f, 6, 2.8f, .6f);
        for (int s = -1; s <= 1; s += 2) h.dye(white).box(Tile.GAUZE, s * 4.6f - .25f, -4.4f, -.4f, .5f, .6f, 5).box(Tile.GAUZE, s * 4.6f - .25f, -1.8f, -.4f, .5f, .6f, 5);

        Mesh b = worn[BODY];
        b.dye(tunic).box(Tile.LINEN, -4.5f, -.3f, -2.5f, 9, 12.4f, 5).dye(pale).box(Tile.LINEN, -4.2f, 3, -3, 6, 9.2f, .8f);
        for (int i = 0; i < 4; i++) b.dye(red).box(Tile.WHITE, 2.4f, 4 + i * 2, -2.9f, 1, 1, .6f);
        // A short cape, dark outside and red in, and the two straps that cross to hold it on.
        b.dye(cape).taper(Tile.FOLDS, -6.4f, -.6f, 1.8f, 12.8f, 8.6f, 2.6f, .76f, .6f).box(Tile.CLOTH, -4.7f, -1.4f, -3, 9.4f, 1.6f, 6.2f);
        for (int s = -1; s <= 1; s += 2) b.push().at(s * 5.2f, 3, -.4f).turn(0, 0, s * -9).dye(cape).box(Tile.FOLDS, s < 0 ? -.6f : -.6f, -3.6f, -2.4f, 1.2f, 7.6f, 5).pop().dye(red).box(Tile.LINEN, s * 4.4f - .3f, -.4f, -3.2f, .8f, 7, .8f);
        b.push().at(0, 1.8f, -3.4f).turn(0, 0, 45).dye(red).box(Tile.WEBBING, -.7f, -5, -.3f, 1.4f, 10, .6f).pop().push().at(0, 1.8f, -3.5f).turn(0, 0, -45).box(Tile.WEBBING, -.7f, -5, -.3f, 1.4f, 10, .6f).pop();
        b.dye(0x3A2C2E).box(Tile.HIDE, -4.8f, 9.8f, -3.3f, 9.6f, 1.6f, 6.4f);
        // Tools of the trade, in loops: probe, clamp, and something for getting roots out.
        for (int i = 0; i < 3; i++) b.dye(0xC8CCC4).box(Tile.PLATED, -3.8f + i * 1.7f, 8.4f - i % 2, -3.8f, .7f, 3.4f, .5f);

        // The stand, up her left side. Steel at the top, root at the bottom, and nobody could say where it changes.
        b.dye(0xFFFFFF).limb(Tile.BARK, Mesh.p(1.6f, 10.6f, 3.4f, 2.2f), Mesh.p(4.6f, 8, 4.6f, 2), Mesh.p(6, 3, 4.6f, 1.6f), Mesh.p(6.2f, -1, 4.4f, 1.4f));
        for (int i = 0; i < 3; i++) b.limb(Tile.BARK, Mesh.p(4.6f, 8, 4.6f, 1.2f), Mesh.p(2.4f - i * 2.2f, 6.4f + i * 2.4f, 4.8f, 1), Mesh.p(-1 - i * 1.4f, 5 + i * 3.4f, 4.2f - i * .4f, .6f));
        b.dye(0xC4CAC6).limb(Tile.PLATED, Mesh.p(6.2f, -.4f, 4.4f, 1), Mesh.p(6.2f, -16, 3.6f, 1)).limb(Tile.PLATED, Mesh.p(1.8f, -15, 3.6f, .9f), Mesh.p(4, -16.6f, 3.6f, .9f), Mesh.p(8.4f, -16.6f, 3.6f, .9f), Mesh.p(10.6f, -15, 3.6f, .9f));
        b.box(Tile.PLATED, 5.5f, -6, 3.2f, 1.6f, 1.4f, 1.6f);
        // Left: a glass bottle, nearly empty. Right: what grew once it was.
        Mesh g = loose(BODY, Hang.SWAY_SIDE, 2, -14.6f, 3.6f, 0);
        g.dye(0xFFFFFF).box(Tile.COPPER, -.6f, 0, -.6f, 1.2f, .9f, 1.2f).dye(0xA8D0C4).box(Tile.GLASS, -1.4f, .8f, -1.4f, 2.8f, 4.6f, 2.8f).dye(red).box(Tile.WHITE, -1.2f, 4.2f, -1.5f, 2.4f, 1.1f, 3);
        Mesh f = loose(BODY, Hang.SWAY_SIDE, 10.4f, -14.6f, 3.6f, 0);
        f.dye(0xFFFFFF).limb(Tile.STEM, Mesh.p(0, 0, 0, .8f), Mesh.p(0, 1.4f, 0, .8f)).glow(true).dye(0xFF7A66).push().at(0, 4.6f, 0).ball(Tile.POD, 2.5f, 3.4f, 2.5f).pop().glow(false);
        for (int i = 0; i < 5; i++) leaf(f, Tile.LEAF, i % 2 == 0 ? DEEP : LEAF, 0, 1.4f, 0, (float) Math.sin(i * 1.26), .5f, (float) Math.cos(i * 1.26), 3.2f, 2, 60);
        lamp(BODY, 10.4f, -10, 3.6f, 13, 0xE03A34, 1);
        // Down from the fruit, over the shoulder.
        b.glow(true).dye(0xE8483C).limb(Tile.WHITE, Mesh.curve(6, Mesh.p(10.4f, -6.4f, 3.6f, .7f), Mesh.p(10.6f, -2, 2.4f, .7f), Mesh.p(8.6f, 1.2f, .4f, .7f), Mesh.p(6.6f, .4f, -1.6f, .7f))).glow(false);

        for (int a = ARM_R; a <= ARM_L; a++) {
            sleeve(a, Tile.LINEN, tunic, -2.4f, 3.4f, .4f, 1.1f);
            cuff(a, Tile.LINEN, pale, 2.8f, 1.2f, .8f);
            cuff(a, Tile.RUBBER, 0x9AC0B4, 7.4f, 2.9f, .3f);
            cuff(a, Tile.RUBBER, 0x9AC0B4, 6.8f, .9f, .6f);
        }
        cuff(ARM_L, Tile.GAUZE, white, 3.8f, 3.4f, .45f);
        worn[ARM_L].glow(true).dye(0xE8483C).limb(Tile.WHITE, Mesh.p(1.6f, -1.8f, -2.3f, .7f), Mesh.p(1.2f, 1.6f, -3.2f, .7f), Mesh.p(.6f, 4.4f, -2.9f, .7f)).box(Tile.WHITE, -.4f, 4.6f, -2.6f, 1.8f, 1.2f, .4f).glow(false);
        lamp(ARM_L, .6f, 4.8f, -3.4f, 5, 0xE03A34, 1);
        loose(ARM_L, Hang.SWAY, 2.6f, 6.6f, 1.6f, 4).dye(white).taper(Tile.GAUZE, -.3f, 0, -.8f, .5f, 6.4f, 1.6f, 1, 1);

        legs(Tile.LINEN, 0x55706A, 11, .3f);
        boots(Tile.RUBBER, 0xD8D6C8, 0x8E3034, 2.6f, .35f);
        tails(Tile.LINEN, tunic, 11.4f, 5.4f, 1.2f, 0);
        Mesh bag = loose(BODY, Hang.SWAY_SIDE, -5.4f, 9, .4f, 2);
        bag.dye(white).box(Tile.HIDE, -1.8f, 0, -3, 2.8f, 5.4f, 6).dye(0xC8C4B4).box(Tile.HIDE, -2.1f, -.3f, -3.2f, 3.4f, 2, 6.4f);
        // A drop, for those who cannot read.
        bag.dye(red).box(Tile.WHITE, -2.3f, 3, -1, .5f, 1.6f, 2).box(Tile.WHITE, -2.29f, 2.3f, -.5f, .5f, 2.8f, 1);
    }

    /**
     * Beekeeper. The hat was only woven like a hive. The bees took that as an offer, and then they took the coat.
     */
    private void keeper() {
        int suit = 0xDCD3BA, straw = 0xD8B062, glove = 0xA8783C, boot = 0x4A5A3C;
        person(Tile.FACE_KEEPER, 0xC89A78, 0xE6E2D6);
        bare[HEAD].box(Tile.HAIR, -3.4f, -2.6f, -4.9f, 6.8f, 4.4f, 1.4f).box(Tile.HAIR, -2.4f, 1.4f, -4.7f, 4.8f, 1.6f, 1.2f).box(Tile.HAIR, -4.5f, -6, -1, 1, 5, 4.6f).box(Tile.HAIR, 3.5f, -6, -1, 1, 5, 4.6f);

        Mesh h = worn[HEAD];
        h.push().at(0, -7.4f, 0).turn(-4, 0, 2).dye(straw).box(Tile.GAUZE, -8.4f, -.8f, -8.4f, 16.8f, 1, 16.8f).dye(0xB88E48).box(Tile.GAUZE, -7.4f, .1f, -7.4f, 14.8f, .5f, 14.8f);
        // Coil on coil, with a door in the front.
        for (int i = 0; i < 5; i++) {
            float r = (5.8f - (i == 4 ? 3.4f : i == 3 ? 1.8f : i * .35f)), in = r * .3f, y = -2.4f - i * 1.6f;
            h.dye(i % 2 == 0 ? straw : 0xC69C50).box(Tile.GAUZE, -r, y, -r + in, 2 * r, 1.6f, 2 * (r - in)).box(Tile.GAUZE, -r + in, y + .04f, -r, 2 * (r - in), 1.52f, 2 * r);
        }
        h.dye(0xFFFFFF).box(Tile.DARK, -1.3f, -3.2f, -6, 2.6f, 2.2f, .4f).dye(0xB88E48).box(Tile.GAUZE, -2, -.9f, -7.2f, 4, .6f, 1.6f).glow(true).dye(AMBER).box(Tile.WHITE, -.9f, -2.4f, -6.1f, 1.8f, 1.2f, .3f).glow(false).pop();
        lamp(HEAD, 0, -9.4f, -6.6f, 6, AMBER, .2f);
        h.dye(0xFFFFFF);
        // Net to the shoulders.
        for (int i = 0; i < 4; i++) h.push().turn(0, i * 90, 0).decal(Tile.VEIL, -5.6f, -7, -5.6f, 11.2f, 8.2f).pop();
        h.dye(suit).box(Tile.WOOL, -5.9f, .6f, -5.9f, 11.8f, 1.2f, .9f).box(Tile.WOOL, -5.9f, .6f, 5, 11.8f, 1.2f, .9f).box(Tile.WOOL, -5.9f, .6f, -5.9f, .9f, 1.2f, 11.8f).box(Tile.WOOL, 5, .6f, -5.9f, .9f, 1.2f, 11.8f);

        Mesh b = worn[BODY];
        b.dye(suit).box(Tile.LINEN, -5, -.3f, -3, 10, 12.4f, 6).box(Tile.LINEN, -5.2f, 5.6f, -3.6f, 10.4f, 5.6f, 7.2f);
        b.dye(0xC4B994).box(Tile.LINEN, -.5f, 0, -3.4f, 1, 9.6f, .7f).dye(0x6A4A2A).box(Tile.HIDE, -5.4f, 10, -3.9f, 10.8f, 1.5f, 7.8f).dye(0xC8CCC4).box(Tile.PLATED, 1.6f, 8.6f, -4.3f, .9f, 4.4f, .6f).box(Tile.PLATED, 1.2f, 8.4f, -4.3f, 1.7f, .8f, .6f);
        // The coat gave at the left breast. Slabs of comb, each hung a bee's width from the next.
        b.dye(0xFFFFFF);
        float[][] slabs = {{1, .6f, -4.1f, 4.4f, 5.4f, 8}, {2, .2f, -4.9f, 3.4f, 4.2f, 14}, {2.9f, -.2f, -5.6f, 2.4f, 2.8f, 20}};
        for (float[] s : slabs) b.push().at(s[0], s[1], s[2]).turn(0, 0, -s[5] * .5f).box(Tile.HIVE, 0, 0, 0, s[3], s[4], .55f).glow(true).box(Tile.COMB, .3f, .3f, -.12f, s[3] - .6f, s[4] - .7f, .2f).glow(false).pop();
        b.dye(0xB8A878).box(Tile.LINEN, .4f, -.2f, -3.5f, .8f, 6.6f, 1).box(Tile.LINEN, .6f, 5.8f, -3.7f, 4.4f, .8f, 1.2f);
        lamp(BODY, 3.4f, 3, -6, 9, 0xF0A030, .5f);
        // Two storeys on his back, and an extension.
        b.push().at(0, .4f, 6.3f).dye(0xF0EAD6).box(Tile.WOOD, -4.6f, 0, -2.9f, 9.2f, 5, 5.8f).dye(0xE4DCC0).box(Tile.WOOD, -4.6f, 5.3f, -2.9f, 9.2f, 5, 5.8f).dye(0xFFFFFF).box(Tile.COPPER, -5, -1, -3.3f, 10, 1.2f, 6.6f).box(Tile.WOOD, -4.8f, 5, -3.1f, 9.6f, .5f, 6.2f).box(Tile.WOOD, -4.8f, 10.2f, -3.1f, 9.6f, .7f, 6.2f);
        b.box(Tile.DARK, -2.6f, 8.6f, 2.8f, 5.2f, 1, .3f);
        b.push().at(3.4f, 3.4f, 1.4f).turn(8, 0, 12).box(Tile.HIVE, 0, -5.4f, -2, 3.4f, 9.4f, .7f).box(Tile.HIVE, 0, -4.4f, -.6f, 4, 8, .7f).box(Tile.HIVE, 0, -5.8f, .9f, 3.2f, 8.4f, .7f).glow(true).box(Tile.COMB, 3.3f, -4.9f, -1.95f, .25f, 6, .6f).box(Tile.COMB, 3.9f, -4, -.55f, .25f, 5.4f, .6f).box(Tile.COMB, .6f, -4, 1.55f, 2.2f, 5.6f, .2f).glow(false).pop();
        b.push().at(-2, 3.4f, 2.7f).turn(0, 0, -5).box(Tile.HIVE, -1.6f, -.6f, 0, 4, 5.4f, .8f).glow(true).box(Tile.COMB, -1.3f, -.3f, .75f, 3.4f, 4.6f, .2f).glow(false).pop();
        b.glow(true).box(Tile.HONEY, 1.6f, 8.6f, 2.9f, .8f, 3.6f, .4f).box(Tile.HONEY, -.4f, 9.2f, 2.9f, .7f, 1.8f, .4f).glow(false).pop();
        for (int s = -1; s <= 1; s += 2) b.dye(0x6A4A2A).box(Tile.HIDE, s * 3.4f - .7f, -.9f, -3.3f, 1.4f, .8f, 7).box(Tile.HIDE, s * 3.4f - .7f, -.6f, -3.5f, 1.4f, s < 0 ? 8 : 1, .7f);
        lamp(BODY, 1, 6, 9.6f, 12, 0xF0A030, .5f);

        for (int a = ARM_R; a <= ARM_L; a++) {
            sleeve(a, Tile.LINEN, suit, -2.4f, 5, .8f, 1.12f);
            cuff(a, Tile.HIDE, glove, 4.4f, 5.9f, .55f);
            cuff(a, Tile.HIDE, 0x8A5E2C, 3.8f, 1.2f, 1.15f);
        }
        // Out over the shoulder as well.
        Mesh l = worn[ARM_L].dye(0xFFFFFF);
        l.push().at(1, -2.6f, 0).turn(0, 0, 14).box(Tile.HIVE, -3, -1.6f, -3.4f, 6.2f, 1, 6.8f).box(Tile.HIVE, -1.6f, -2.8f, -2.5f, 5, 1.3f, 5).box(Tile.HIVE, 2.4f, -1, -2.8f, 1, 4.6f, 5.6f).glow(true).box(Tile.COMB, -2.6f, -1.75f, -3, 5.4f, .25f, 6).box(Tile.COMB, 3.3f, -.6f, -2.4f, .25f, 3.8f, 4.8f).glow(false).pop();
        l.glow(true).box(Tile.HONEY, 2.9f, 2.6f, -1.4f, .7f, 3, .7f).box(Tile.HONEY, 2.9f, 2.6f, .9f, .6f, 1.8f, .6f).glow(false);

        legs(Tile.LINEN, 0xC8BE9E, 8, .7f);
        for (int g = LEG_R; g <= LEG_L; g++) worn[g].dye(0xC8BE9E).box(Tile.LINEN, -2.9f, 5, -2.9f, 5.8f, 2.4f, 5.8f);
        boots(Tile.RUBBER, boot, 0x2A3024, 5, .55f);
        for (int g = LEG_R; g <= LEG_L; g++) worn[g].dye(0x6A7A52).box(Tile.RUBBER, -2.8f, 6.8f, -2.8f, 5.6f, .8f, 5.6f);
        tails(Tile.LINEN, suit, 11.6f, 4, 1.4f, 0);
    }

    /** One of forty thousand, about two long, heading for -z. */
    static void bee(Mesh m) {
        m.dye(0xE8A830).box(Tile.WHITE, -.5f, -.5f, -.9f, 1, 1, .7f).dye(0x2A1A0E).box(Tile.WHITE, -.5f, -.5f, -.2f, 1, 1, .5f).dye(0xE8A830).box(Tile.WHITE, -.5f, -.5f, .3f, 1, 1, .5f).dye(0x2A1A0E).box(Tile.WHITE, -.35f, -.35f, .8f, .7f, .7f, .4f).box(Tile.WHITE, -.4f, -.4f, -1.4f, .8f, .8f, .5f);
    }

    /**
     * Electrician. She went up a pole in a storm to see to a crossarm and it came down with her. The sparrows never got off.
     */
    private void electrician() {
        int rubber = 0x2F7072, dark = 0x1F4C50, band = 0xE8DFB8, glove = 0xC4512C;
        person(Tile.FACE_SPARKS, 0xBA8462, 0x2B1C16);
        bare[HEAD].box(Tile.HAIR, -4.5f, -8.6f, -4.5f, 9, 2, 9).box(Tile.HAIR, -4.5f, -7, -2, 1, 3.6f, 6.2f).box(Tile.HAIR, 3.5f, -7, -2, 1, 3.6f, 6.2f).box(Tile.HAIR, -4.4f, -7, 3.4f, 8.8f, 6, 1.2f);

        Mesh h = worn[HEAD];
        // None of it has lain down since. In a run it is over whatever hair the player has.
        h.dye(0x3A2620);
        for (int i = 0; i < 17; i++) {
            float a = i * 2.4f, r = .8f + i * .22f, x = (float) Math.cos(a) * r, z = .4f + (float) Math.sin(a) * r;
            h.push().at(x, -8.2f, z).grow(x * .3f, -1, z * .3f).stem(Tile.HAIR, 1.7f, 3.8f + (i * 7 % 5) * .55f - i * .06f).pop();
        }
        h.dye(0x3A3430).box(Tile.WEBBING, -4.8f, -7.2f, -4.8f, 9.6f, 1.4f, 9.6f).dye(0xFFFFFF).box(Tile.COPPER, -2, -8.4f, -5.9f, 4, 3.8f, 1.4f).glow(true).dye(0xE8FBFF).box(Tile.LENS, -1.4f, -7.8f, -6.2f, 2.8f, 2.6f, .6f).glow(false);
        lamp(HEAD, 0, -6.6f, -6.6f, 8, 0xCFF4F0, .2f);
        for (int s = -1; s <= 1; s += 2) h.dye(0xFFFFFF).box(Tile.PORCELAIN, s * 4.9f - .6f, -2.6f, -.8f, 1.2f, 2.8f, 1.2f);

        Mesh b = worn[BODY];
        b.dye(rubber).box(Tile.RUBBER, -4.6f, -.3f, -2.6f, 9.2f, 12.4f, 5.2f).box(Tile.RUBBER, -3.6f, -1.2f, -3, 7.2f, 1.6f, 6).dye(band).box(Tile.WEBBING, -4.7f, 5, -2.75f, 9.4f, 1.5f, 5.5f);
        for (int s = -1; s <= 1; s += 2) b.dye(band).box(Tile.WEBBING, s * 3 - .7f, -.5f, -2.8f, 1.4f, 5.6f, .5f);
        b.dye(0x23302E).box(Tile.RUBBER, -.4f, .4f, -2.9f, .8f, 10, .5f);
        b.dye(0x6A4A30).box(Tile.HIDE, -5, 9.6f, -3.2f, 10, 1.8f, 6.4f).box(Tile.HIDE, -4.6f, 10.6f, -4.1f, 3.4f, 3.4f, 1.4f).box(Tile.HIDE, 1.4f, 10.6f, -4.1f, 3.2f, 2.8f, 1.4f);
        int[] grips = {0xE0B23C, 0xC43A2A, 0x3A8A6A};
        for (int i = 0; i < 3; i++) b.dye(grips[i]).box(Tile.RUBBER, -4.4f + i * 1.1f, 8.6f + i % 2 * .5f, -4, .8f, 2.6f, .8f);
        b.dye(0xC8CCC4).box(Tile.PLATED, 2, 9.4f, -4, .6f, 1.8f, .6f).box(Tile.PLATED, 3.2f, 9, -4, .6f, 2, .6f);

        // The crossarm. It goes in at the shoulders, and it comes out again as ribs.
        b.dye(0xFFFFFF).box(Tile.WOOD, -10.6f, -3.8f, 2.6f, 21.2f, 2.4f, 2.4f);
        for (int s = -1; s <= 1; s += 2) {
            b.box(Tile.IRON, s * 6.4f - .5f, -4, 2.4f, 1, 2.8f, 2.8f).box(Tile.IRON, s * 10.2f - .5f, -4, 2.4f, 1, 2.8f, 2.8f);
            b.limb(Tile.BARK, Mesh.p(s * 4.2f, -2.8f, 3.4f, 2.8f), Mesh.p(s * 4.4f, -1.2f, 1, 2.6f), Mesh.p(s * 3.8f, .8f, -2.4f, 1.8f), Mesh.p(s * 2.8f, 3.4f, -3, 1.1f), Mesh.p(s * 3.2f, 5.4f, -2.9f, .6f));
            b.limb(Tile.BARK, Mesh.p(s * 8, -1.8f, 3.8f, 1.2f), Mesh.p(s * 3.4f, 4.6f, 3.4f, 1.2f), Mesh.p(s * .8f, 8, 3, 1.4f));
            for (int i = 0; i < 3; i++) b.limb(Tile.BARK, Mesh.p(0, 2 + i * 2.4f, 3, 1.4f), Mesh.p(s * 3, 1.4f + i * 2.5f, 3, 1), Mesh.p(s * 4.8f, 2.6f + i * 2.5f, 1.2f, .7f));
            // Two insulators to a side, and the wire between, slack.
            for (int i = 0; i < 2; i++) insulator(b, s * (4.6f + i * 5), -3.8f, 3.8f, i == 0 ? .85f : 1);
            leaf(b, Tile.LEAF, LEAF, s * 7.4f, -3.8f, 3, s * .3f, -1, -.8f, 3, 1.8f, 50);
        }
        b.box(Tile.WOOD, -1.2f, -3.6f, 2.5f, 2.4f, 13, 1.6f);
        b.dye(0x2A2A28).limb(Tile.CABLE, Mesh.curve(6, Mesh.p(-9.6f, -8.6f, 3.8f, .6f), Mesh.p(-7.2f, -7, 3.8f, .6f), Mesh.p(-4.6f, -8, 3.8f, .6f))).limb(Tile.CABLE, Mesh.curve(6, Mesh.p(9.6f, -8.6f, 3.8f, .6f), Mesh.p(7.2f, -7, 3.8f, .6f), Mesh.p(4.6f, -8, 3.8f, .6f)));
        b.limb(Tile.CABLE, Mesh.curve(8, Mesh.p(-9.6f, -8.4f, 4.2f, .7f), Mesh.p(-8, 1, 6.4f, .7f), Mesh.p(-2, 7, 5.4f, .7f))).limb(Tile.CABLE, Mesh.curve(8, Mesh.p(9.6f, -8.4f, 4.2f, .7f), Mesh.p(8, 1, 6.4f, .7f), Mesh.p(2, 7, 5.4f, .7f)));
        // The can they all go down to. It hums.
        b.dye(0x6E8A84).box(Tile.PLATED, -2.6f, 5, 3.4f, 5.2f, 6, 3.4f).dye(0xFFFFFF).box(Tile.COPPER, -2.8f, 4.6f, 3.2f, 5.6f, .9f, 3.8f).box(Tile.PORCELAIN, -1.9f, 3, 4.4f, 1.3f, 1.8f, 1.3f).box(Tile.PORCELAIN, .6f, 3, 4.4f, 1.3f, 1.8f, 1.3f);
        b.dye(0xE9CF3B).box(Tile.WHITE, -1.4f, 9, 6.7f, 2.8f, .8f, .3f).box(Tile.WHITE, -.9f, 8, 6.7f, 1.8f, 1, .29f).box(Tile.WHITE, -.4f, 7, 6.7f, .8f, 1, .28f);
        lamp(BODY, -9.6f, -9, 3.8f, 6, 0x9FF0E8, .6f);
        lamp(BODY, 9.6f, -9, 3.8f, 6, 0x9FF0E8, .6f);

        for (int a = ARM_R; a <= ARM_L; a++) {
            sleeve(a, Tile.RUBBER, rubber, -2.4f, 5, .45f, 1.04f);
            cuff(a, Tile.WEBBING, band, 1, 1.3f, .65f);
            // Rated for more than she will admit to having picked up.
            cuff(a, Tile.RUBBER, glove, 5, 5.4f, .7f);
            cuff(a, Tile.RUBBER, 0xDD6A3C, 3.6f, 2, 1.25f);
            arm(a).dye(glove).box(Tile.RUBBER, .8f, 6.6f, -2.9f, 1.3f, 2.8f, 1.6f).pop();
        }
        legs(Tile.RUBBER, dark, 11, .35f);
        for (int l = LEG_R; l <= LEG_L; l++) worn[l].dye(band).box(Tile.WEBBING, -2.5f, 5, -2.5f, 5, 1.3f, 5);
        boots(Tile.RUBBER, 0x2A3634, 0xC4512C, 4.4f, .5f);
        // Spare wire.
        Mesh w = loose(BODY, Hang.SWAY_SIDE, -5.4f, 11, .8f, 2);
        w.push().at(-.7f, 2.6f, 0).turn(0, 90, 0);
        coil(w, Tile.WHITE, 0xC07A3A, 2.6f, 2.8f, 8, .9f);
        w.at(.2f, .3f, .9f);
        coil(w, Tile.WHITE, 0x2A2A28, 2.4f, 2.7f, 8, .8f);
        w.pop();
    }

    /** Three skirts of porcelain on a pin, lit from below by what is getting past it. */
    static void insulator(Mesh m, float x, float y, float z, float k) {
        m.push().at(x, y, z).size(k, k, k).dye(0xFFFFFF).box(Tile.IRON, -.4f, -1, -.4f, .8f, 1.4f, .8f);
        for (int i = 0; i < 3; i++) m.taper(Tile.PORCELAIN, -1.7f + i * .2f, -2 - i * 1.4f, -1.7f + i * .2f, 3.4f - i * .4f, 1.4f, 3.4f - i * .4f, .62f, .62f);
        m.glow(true).dye(0xBFFFF6).box(Tile.WHITE, -.7f, -5.4f, -.7f, 1.4f, .7f, 1.4f).glow(false).dye(0xFFFFFF).box(Tile.COPPER, -.9f, -5.9f, -.9f, 1.8f, .6f, 1.8f).pop();
    }

    /** Stands on y = 0 facing -z, about three long: small, brown, and has seen worse. */
    static void sparrow(Mesh m) {
        m.push().at(0, -1.7f, 0).turn(-20, 0, 0).dye(0xB49A74).box(Tile.PLUME, -.9f, -.8f, -1.2f, 1.8f, 1.8f, 2.6f).dye(0x8A6238).box(Tile.PLUME, -1.15f, -.9f, -.7f, 2.3f, 1.1f, 2.4f).dye(0x5E4226).box(Tile.PLUME, -.5f, -.5f, 1.4f, 1, .5f, 1.8f).pop();
        m.dye(0x8A4A2C).box(Tile.PLUME, -.8f, -3.7f, -1.7f, 1.6f, 1.5f, 1.6f).dye(0xE0D8C4).box(Tile.WHITE, -.85f, -2.9f, -1.5f, 1.7f, .5f, 1).dye(0x1E1814).box(Tile.WHITE, -.9f, -3.3f, -1.3f, 1.8f, .4f, .4f).box(Tile.WHITE, -.25f, -3, -2.2f, .5f, .4f, .6f);
        m.dye(0x7A5040).box(Tile.WHITE, -.5f, -.9f, -.2f, .25f, .9f, .25f).box(Tile.WHITE, .25f, -.9f, -.2f, .25f, .9f, .25f);
    }

    // ---- drawing

    /** Angles in radians, as on a vanilla model: three per limb, then three of offset in sixteenths. face is one of the four, or -1 for clothes only. */
    void draw(float[][] pose, int face, float time, float sway, float act) {
        for (int i = 0; i < LIMBS; i++) {
            GlStateManager.pushMatrix();
            enter(pose[i]);
            if (face >= 0) {
                bare[i].draw();
                if (i == HEAD) faces[face].draw();
            }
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
            if (i == BODY) Lodgers.draw(cls, time, sway, act);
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
            case SIDE_R: turn(Math.min(0, r) * .3f, l.rest + Math.abs(r) * .08f); break;
            case SIDE_L: turn(Math.min(0, f) * .3f, -l.rest - Math.abs(f) * .08f); break;
            case SWAY: turn(Math.max(0, -pose[l.limb][0] * DEG) + l.rest + s + sway * 25, s * .6f); break;
            case SWAY_SIDE: turn(s * 1.4f + sway * 8, l.rest + s * .5f); break;
            case WHIP: {
                // A spring at the foot of it: a slow lean, and a shiver whenever he moves.
                float shiver = (float) Math.sin(time * 1.1f) * sway * 3.5f;
                turn(-(float) Math.sin(time * .045f) * 1.6f - sway * 9 + shiver, (float) Math.sin(time * .031f + 1) * 2 + shiver * .5f);
                break;
            }
            case TWITCH: {
                float t = (time * .021f + l.x * .37f + l.y * .11f) % 1, flick = t < .06f ? (float) Math.sin(t / .06f * Math.PI * 3) * 9 : 0;
                turn(s * .8f + flick + sway * 10, s * .7f);
                break;
            }
            case BREATHE: {
                float k = 1 + .035f * (float) Math.sin(time * .06f);
                GlStateManager.scale(k, 2 - k, k);
                break;
            }
            default:
        }
    }

    private static void turn(float x, float z) {
        GlStateManager.rotate(z, 0, 0, 1);
        GlStateManager.rotate(x, 1, 0, 0);
    }
}
