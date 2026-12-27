package com.riftfall.client.stage;

import net.minecraft.client.renderer.GlStateManager;

/** The one plant down here that is on your side. Five sizes of it, from a split seed in a pot to something that looks back. */
final class Seedling {
    private static final Mesh[] GROWN = new Mesh[5];
    private static final Mesh POT = Mesh.room();
    private static final float[] TALL = {.3f, .52f, .82f, 1.08f, 1.3f};

    private Seedling() {}

    /** Stands at the origin of whatever is set up already. fresh is 1 just after it has grown and runs down to 0. */
    static void draw(int stage, float time, float fresh) {
        if (POT.isEmpty()) build();
        POT.draw();
        GlStateManager.pushMatrix();
        GlStateManager.translate(0, .5f, 0);
        float k = 1 + .22f * fresh * (float) Math.sin(fresh * 9), breath = 1 + .012f * (float) Math.sin(time * .07f);
        GlStateManager.rotate(1.6f * (float) Math.sin(time * .041f) + 7 * fresh * (float) Math.sin(time * .9f), 0, 0, 1);
        GlStateManager.scale(1 / k, k * breath, 1 / k);
        GROWN[stage].draw();
        GlStateManager.popMatrix();
    }

    static void glows(int stage, float x, float y, float z, float time, float fresh) {
        float beat = Stage.beat(time);
        Stage.glow(x, y + .5f + TALL[stage], z + .1f, .35f + .13f * stage + fresh, stage == 4 ? 0xFFC060 : 0xA8E070, .2f + .16f * beat + .5f * fresh);
        // Whatever it breathes out goes up.
        for (int i = 0; i < 3 + stage * 2; i++) {
            float t = (time * .006f + i * .37f) % 1;
            Stage.mote(x + .3f * (float) Math.sin(i * 2.4f + time * .02f), y + .6f + t * 1.3f, z + .3f * (float) Math.cos(i * 1.9f), .022f, 0xD8F090, .8f * (float) Math.sin(t * Math.PI));
        }
    }

    private static void build() {
        // Somebody's teapot-coloured planter, chipped, with the roots already through the bottom of it.
        POT.dye(0xFFFFFF).taper(Tile.CERAMIC, -.24f, .06f, -.24f, .48f, .4f, .48f, 1.35f, 1.35f).box(Tile.CERAMIC, -.36f, .43f, -.36f, .72f, .09f, .1f).box(Tile.CERAMIC, -.36f, .43f, .26f, .72f, .09f, .1f).box(Tile.CERAMIC, -.36f, .43f, -.36f, .1f, .09f, .72f).box(Tile.CERAMIC, .26f, .43f, -.36f, .1f, .09f, .72f);
        POT.box(Tile.RUST, -.28f, .4f, -.28f, .56f, .08f, .56f).box(Tile.COPPER, -.29f, .24f, -.29f, .58f, .05f, .58f);
        for (int i = 0; i < 6; i++) {
            float a = i * 1.05f + .3f, c = (float) Math.cos(a), s = (float) Math.sin(a);
            POT.limb(Tile.BARK, Mesh.p(c * .18f, .1f, s * .18f, .09f), Mesh.p(c * .36f, .05f, s * .36f, .07f), Mesh.p(c * .56f, .02f, s * .5f, .045f));
        }
        for (int i = 0; i < 5; i++) {
            Mesh m = GROWN[i] = Mesh.room();
            float h = TALL[i];
            m.dye(0x8FBF5A).limb(Tile.STEM, Mesh.curve(4, Mesh.p(0, -.05f, 0, .07f + .02f * i), Mesh.p(.05f * (i > 1 ? 1 : 0), h * .5f, .02f, .06f + .015f * i), Mesh.p(0, h, 0, .05f + .01f * i)));
            if (i == 0) {
                m.dye(0x8A6238).push().at(0, h, 0).ball(Tile.PLUME, .07f, .06f, .07f).pop();
                for (int s = -1; s <= 1; s += 2) m.push().at(0, h, 0).turn(0, 0, s * -62).dye(0xB8DC6A).leaf(Tile.LEAF, .26f, .17f, Mesh.OVAL, 20, 18).pop();
                continue;
            }
            for (int k = 0; k < 2 + i * 2; k++) {
                // Every third leaf is a panel. It is trying to help.
                float a = k * 137.5f, y = h * (.18f + .62f * k / (2 + i * 2));
                boolean panel = i > 1 && k % 3 == 2;
                m.push().at(0, y, 0).turn(0, a, 0).turn(-40 + k * 2, 0, 0).dye(panel ? 0xFFFFFF : k % 2 == 0 ? 0x7FB052 : 0xA6CE62).leaf(panel ? Tile.SOLAR : Tile.LEAF, .34f + .055f * i, .24f + .035f * i, panel ? Mesh.LANCE : Mesh.OVAL, 40, 24).pop();
            }
            if (i < 3) for (int k = 0; k < 4; k++) m.push().at(0, h, 0).turn(0, k * 90, 0).turn(-28, 0, 0).dye(0xC4E07A).leaf(Tile.LEAF, .2f, .12f, Mesh.LANCE, 20, 20).pop();
            if (i == 3) {
                m.push().at(0, h + .12f, 0).dye(0xFF8A5A).ball(Tile.POD, .13f, .17f, .13f).pop();
                for (int k = 0; k < 5; k++) m.push().at(0, h - .02f, 0).turn(0, k * 72, 0).at(0, 0, -.1f).turn(-4, 0, 0).dye(0x7FB052).leaf(Tile.LEAF, .26f, .14f, Mesh.OVAL, -14, 10).pop();
            }
            if (i == 4) {
                m.push().at(0, h + .06f, .13f).turn(8, 0, 0);
                for (int k = 0; k < 11; k++) m.push().turn(0, 0, k * 32.7f).at(0, .12f, k % 2 * .02f).dye(k % 2 == 0 ? 0xF0583C : 0xFF9A52).leaf(Tile.PETAL, .31f, .2f, Mesh.OVAL, 16, 14).pop();
                m.dye(0xFFFFFF).push().at(0, 0, .02f).ball(Tile.SEEDS, .15f, .15f, .05f).pop().glow(true).decal(Tile.IRIS, -.14f, -.14f, .09f, .28f, .28f).glow(false).pop();
            }
        }
    }
}
