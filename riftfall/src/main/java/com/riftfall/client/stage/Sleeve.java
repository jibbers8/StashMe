package com.riftfall.client.stage;

import com.riftfall.core.PlayerClass;

import net.minecraft.client.renderer.GlStateManager;

import org.lwjgl.opengl.GL11;

/**
 * The arms of a costume as whoever is in it sees them: a forearm that runs on until it is out of sight, and a hand closed round
 * something. Measured in pixels of the skin. An arm starts at the middle of the hand and goes up; a hand has its haft along y.
 */
public final class Sleeve {
    /** Long enough to be off the screen whatever the shape of the window. */
    private static final float END = 64;
    private static final Sleeve[] ALL = new Sleeve[PlayerClass.values().length * 2];

    private final Mesh arm = new Mesh(2, true), hand = new Mesh(2, true);
    /** 1 on the right and -1 on the left. */
    private final float s;

    /** Goes over the skin in the space it was drawn in. The caller has set up light. */
    public static void draw(PlayerClass c, boolean left, boolean hand) {
        int i = c.ordinal() * 2 + (left ? 1 : 0);
        if (ALL[i] == null) ALL[i] = new Sleeve(c, left);
        boolean smooth = GL11.glGetInteger(GL11.GL_SHADE_MODEL) == GL11.GL_SMOOTH;
        if (!smooth) GlStateManager.shadeModel(GL11.GL_SMOOTH);
        Stage.bind();
        Stage.inWorld(true);
        (hand ? ALL[i].hand : ALL[i].arm).draw();
        Stage.inWorld(false);
        if (!smooth) GlStateManager.shadeModel(GL11.GL_FLAT);
        // Display lists set colours behind the state manager's back.
        GlStateManager.resetColor();
        GlStateManager.color(1, 1, 1, 1);
    }

    private Sleeve(PlayerClass c, boolean left) {
        s = left ? -1 : 1;
        switch (c) {
            case VANGUARD:
                ring(Tile.LINEN, 0xEDE8D8, .3f, 6, .3f);
                ring(Tile.LINEN, 0xEDE8D8, 5.4f, 6.5f, .7f);
                ring(Tile.CLOTH, 0x3A5878, 6.3f, END, .5f);
                for (int i = 0; i < 3; i++) ring(i == 1 ? Tile.CLOTH : Tile.COPPER, i == 1 ? 0xB4382A : 0xFFFFFF, 7.4f + i, 8.3f + i, .8f);
                // Two buttons, and a ticket that has come up through the seam.
                for (int i = 0; i < 2; i++) arm.dye(0xFFFFFF).box(Tile.COPPER, -.5f, 11.4f + i * 2.2f, -2.7f, 1, 1, .6f);
                fist(Tile.LINEN, 0xEDE8D8, .2f);
                break;
            case BERSERKER:
                if (left) wood();
                else {
                    ring(Tile.HIDE, 0xC89A4C, .3f, 6.6f, .35f);
                    ring(Tile.HIDE, 0xD9682B, 6, 7.6f, .75f);
                    ring(Tile.CLOTH, 0xC0AA80, 12.6f, 14.6f, .85f);
                    ring(Tile.CLOTH, 0xA8926A, 14.4f, END, .5f);
                    fist(Tile.HIDE, 0xC89A4C, .25f);
                }
                break;
            case RANGER:
                ring(Tile.STEM, 0x5C8A3C, .3f, 7, .3f);
                ring(Tile.LINEN, 0xE4DCC4, 9, 10.6f, .8f);
                for (int i = 0; i < 27; i++) ring(Tile.LINEN, i % 2 == 0 ? 0x35485A : 0xE4DCC4, 10.4f + i * 2, 12.4f + i * 2, .4f);
                for (int i = 0; i < 3; i++) arm.dye(0xFFFFFF).limb(Tile.BARK, Mesh.p(-1.9f * s, 9.4f - i * 1.4f, -1.4f + i * 1.3f, .9f), Mesh.p(-2.5f * s, 6.8f - i, -1.8f + i * 1.4f, .7f), Mesh.p(-2.1f * s, 3.6f - i * .5f, -1.9f + i * 1.7f, .5f));
                fist(Tile.STEM, 0x86B04A, .15f);
                // What he holds on with.
                for (int i = 0; i < 4; i++) hand.dye(0xB0CC68).box(Tile.PAD, 1.1f * s - .75f, 1.05f - i * 1.1f, -2.75f, 1.5f, 1, 1.2f);
                break;
            case SHADE:
                ring(Tile.RUBBER, 0x9AC0B4, .3f, 5.6f, .25f);
                ring(Tile.RUBBER, 0x9AC0B4, 5.2f, 6.3f, .6f);
                ring(Tile.LINEN, 0xA9BEB0, 11.6f, 13, .85f);
                ring(Tile.LINEN, 0x6E8C80, 12.8f, END, .5f);
                if (left) {
                    ring(Tile.GAUZE, 0xE4E2D4, 7, 10.6f, .35f);
                    arm.glow(true).dye(0xE8483C).box(Tile.WHITE, -.9f, 8, -2.5f, 1.8f, 1.4f, .5f).limb(Tile.WHITE, Mesh.p(0, 8.8f, -2.5f, .7f), Mesh.p(-.7f, 14, -3.1f, .7f), Mesh.p(.4f, 22, -3, .7f), Mesh.p(0, 34, -2.7f, .7f)).glow(false);
                }
                fist(Tile.RUBBER, 0x9AC0B4, .12f);
                break;
            case PYROMANCER:
                ring(Tile.HIDE, 0xA8783C, .3f, 9, .5f);
                ring(Tile.HIDE, 0x8A5E2C, 8.4f, 9.8f, 1.1f);
                ring(Tile.LINEN, 0xDCD3BA, 9.6f, END, .8f);
                // The seam has gone, and there is comb in it.
                arm.dye(0xFFFFFF).box(Tile.HIVE, -1.6f, 12, -3, 3.2f, 7, .8f).glow(true).box(Tile.COMB, -1.2f, 12.5f, -3.1f, 2.4f, 5.8f, .3f).glow(false);
                fist(Tile.HIDE, 0xA8783C, .35f);
                break;
            default:
                ring(Tile.RUBBER, 0xC4512C, .3f, 8.4f, .6f);
                ring(Tile.RUBBER, 0xDD6A3C, 7.6f, 9.6f, 1.15f);
                ring(Tile.RUBBER, 0x2F7072, 9.4f, END, .45f);
                ring(Tile.WEBBING, 0xE8DFB8, 14, 15.6f, .7f);
                fist(Tile.RUBBER, 0xC4512C, .35f);
        }
    }

    /** Round the forearm, from one height to another. */
    private void ring(Tile t, int dye, float from, float to, float r) {
        arm.dye(dye).box(t, -1.7f - r, from, -1.7f - r, 3.4f + 2 * r, to - from, 3.4f + 2 * r);
    }

    /** The same hand as the skin's, a little bigger all round. */
    private void fist(Tile t, int dye, float g) {
        hand.dye(dye);
        mid(t, .5f * s, 0, .5f, 3.2f + g, 4.2f + g, 3.4f + g);
        for (int i = 0; i < 4; i++) mid(t, -.1f * s, 1.65f - i * 1.1f, i == 0 || i == 3 ? -1.5f : -1.7f, 3.8f + g, 1 + g * .3f, 1.4f + g);
        mid(t, -1.7f * s, 1.5f, .1f, 1.2f + g, 1.3f + g * .5f, 3.4f + g);
    }

    private void mid(Tile t, float x, float y, float z, float w, float h, float d) {
        hand.box(t, x - w / 2, y - h / 2, z - d / 2, w, h, d);
    }

    /** The one she grew. */
    private void wood() {
        ring(Tile.BARK, 0xFFFFFF, .3f, 7, .45f);
        ring(Tile.BARK, 0xFFFFFF, 5.6f, 12, 1.1f);
        ring(Tile.BARK, 0xFFFFFF, 11, 19, .6f);
        ring(Tile.BARK, 0xFFFFFF, 18, END, 1.5f);
        arm.glow(true).box(Tile.SAP, -.9f, 6.4f, -3, .7f, 4.6f, .4f).box(Tile.SAP, -.4f, 10.8f, -2.5f, .7f, 6.6f, .4f).box(Tile.SAP, -.9f, 10.4f, -3, 1.2f, .7f, .4f).glow(false);
        for (int i = 0; i < 2; i++) arm.box(Tile.SHELF, -s * 2.6f - 1.3f, 8.4f + i * 2.2f, -1.4f + i * .8f, 2.6f, .9f, 3 - i * .8f);
        arm.limb(Tile.BARK, Mesh.p(s, 11.6f, -1.6f, 1.3f), Mesh.p(1.8f * s, 9, -4, .9f), Mesh.p(1.4f * s, 6.6f, -5, .6f));
        for (int i = 0; i < 3; i++) arm.push().at(1.4f * s, 6.8f, -5).grow((i - 1) * .9f, -1 + i * .7f, -.6f).dye(i == 1 ? 0xB0CC68 : 0x7FB052).leaf(Tile.LEAF, 3.6f, 2.2f, Mesh.OVAL, 40, 22).pop();
        fist(Tile.BARK, 0xFFFFFF, .5f);
        // Fingers with a joint too many.
        hand.dye(0xFFFFFF);
        for (int i = 0; i < 4; i += 2) mid(Tile.BARK, 1.5f * s, 1.6f - i * 1.1f, -2.2f, 1.4f, 1.3f, 1.4f);
        hand.glow(true).box(Tile.SAP, .2f * s - .3f, -1.6f, 2.05f, .6f, 3, .4f).glow(false);
    }
}
