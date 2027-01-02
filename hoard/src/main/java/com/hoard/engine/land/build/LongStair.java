package com.hoard.engine.land.build;

import com.hoard.engine.land.Country;
import com.hoard.engine.land.Form;
import com.hoard.engine.land.Vox;

/**
 * The way a light is carried up to Kilnhall: the giants' old lamps, the cutting in the ice at the top of their stair, and on the flat above it
 * the few things that stand between the wind and whoever walks there.
 */
final class LongStair extends Home {
    /** The cutting: its west side, how wide it is, and where it comes out. */
    private static final int X = 551, WIDE = 5, OUT = 234;

    LongStair(Country c) {
        super(c, 0, 0, 0);
    }

    void build() {
        foot();
        head();
        cutting();
        bowl(1, 550, 311);
        bowl(2, 552, 286);
        bowl(3, 549, 262);
        stone(555, 219, 5);
        cart();
        seat();
        stone(558, 183, 5);
        bowl(5, 560, 166);
        int[][] poles = {{557, 305}, {557, 293}, {557, 279}, {557, 266}, {559, 232}, {564, 222}, {567, 211}, {567, 198}, {567, 187}};
        for (int i = 0; i < poles.length; i++) rag(i + 1, poles[i][0], poles[i][1]);
    }

    /** A few broad steps up from the road to a floor before the lowest notch, and the first lamp on it. */
    private void foot() {
        for (int z = 309; z <= 318; z++) for (int x = 548; x <= 560; x++) {
            boolean paved = x >= 549 && x <= 556;
            int top = (z <= 313 ? 107 : 107 - (z - 313)) + (paved ? 0 : x < 549 ? 1 : x - 556), g = ground(x, z);
            if (!paved && g <= top) continue;
            for (int y = top + 1; y <= Math.max(g, top) + 5; y++) set(x, y, z, AIR);
            for (int y = Math.min(g, top) - 2; y < top; y++) set(x, y, z, paved ? Mix.FORGE : Mix.of(Vox.GRANITE));
            if (!paved) set(x, top, z, Mix.of(Vox.GRANITE));
            else if (z > 313) set(x, top, z, Vox.FORGE_TRIM, Form.STAIR_N);
            else {
                set(x, top, z, Mix.FORGE);
                if (luck(x, top, z) < .3) set(x, top + 1, z, Vox.SNOW, Form.layer(1));
            }
        }
        claim(548, 309, 560, 318);
    }

    /** The last three notches, up to the landing. */
    private void head() {
        for (int z = 268; z >= 266; z--) for (int x = 545; x <= 555; x++) {
            int top = x < 554 ? 149 : 147 + 268 - z;
            for (int y = 144; y <= 149 + 20; y++) {
                if (y > top) set(x, y, z, AIR);
                else if (x < 554) set(x, y, z, Mix.FORGE);
                else set(x, y, z, y == top ? Vox.FORGE_TRIM : Vox.FORGE, y == top ? Form.STAIR_N : Form.FULL);
            }
        }
    }

    /** From the landing at the top of the stair up through the ice to the flat, half a block at a time, as somebody cut it who had to carry things. */
    private void cutting() {
        int from = stand(553, 262), to = stand(553, OUT), n = Math.max(2, (to - from) * 2), foot = OUT + n;
        for (int i = 0; i < n; i++) {
            int z = foot - i, y = from + i / 2;
            for (int x = X - 3; x < X + WIDE + 3; x++) {
                int g = ground(x, z);
                boolean in = x >= X && x < X + WIDE;
                if (in) {
                    for (int h = y; h <= Math.max(g, y) + 20; h++) set(x, h, z, AIR);
                    for (int h = y - 3; h < y; h++) set(x, h, z, Vox.SNOWROCK);
                    boolean edge = x == X || x == X + WIDE - 1;
                    set(x, y, z, edge ? Mix.of(Vox.SNOW) : Mix.FORGE, i % 2 == 0 ? Form.SLAB : Form.FULL);
                } else {
                    // old ice, leaning in a little at the top
                    int top = Math.max(g, y + 4);
                    for (int h = y - 1; h <= top; h++) set(x, h, z, h == top ? Vox.SNOW : Vox.ICE);
                    for (int h = top + 1; h < top + 20; h++) set(x, h, z, AIR);
                }
            }
        }
        for (int z = foot + 1; z < 262; z++) for (int x = X - 3; x < X + WIDE + 3; x++) {
            for (int h = from; h < from + 20; h++) set(x, h, z, AIR);
            if (empty(x, from - 1, z)) set(x, from - 1, z, Mix.FORGE);
        }
        claim(X - 4, OUT, X + WIDE + 3, foot + 4);
        mark("ice names", X + WIDE / 2.0, from, foot, N, n);
    }

    /** A post of the giants' own stone with an iron bowl on it. Nobody living has seen one burn. */
    private void bowl(int n, int x, int z) {
        int y = stand(x, z);
        claim(x - 1, z - 1, x + 1, z + 1);
        set(x, y, z, Vox.FORGE_TRIM, Form.THICK);
        // The lowest is there to be seen from the road, over the edge of the floor it stands on.
        int high = n == 1 ? 3 : n == 2 ? 2 : 1;
        for (int i = 1; i <= high; i++) set(x, y + i, z, Vox.FORGE, Form.PILLAR);
        set(x, y + high + 1, z, Vox.IRON, Form.LOW);
        mark("long lamp " + n, x + .5, y + high + 1.6, z + .5, S, 0);
    }

    /** One of the giants' way-stones, as long as a cart and broadside to the west. */
    private void stone(int x, int z, int high) {
        claim(x - 2, z - 1, x + 2, z + 5);
        for (int k = 0; k < 4; k++) for (int b = 0; b < 2; b++) {
            int y = stand(x - b, z + k);
            int top = high - (k == 0 || k == 3 ? 1 : 0) - b;
            for (int h = -3; h < top; h++) set(x - b, y + h, z + k, h == top - 1 ? Mix.FORGE_TRIM : Mix.FORGE);
            set(x - b, y + top, z + k, Vox.SNOW, Form.layer(2 + pick(3, x - b, 3, z + k)));
        }
        int y = stand(x + 1, z + 2);
        if (get(x, y + 2, z + 2) != AIR) set(x, y + 2, z + 2, Vox.RUNE);
    }

    /** It was bringing coal up, in a wind like this one. */
    private void cart() {
        int x = 556, z = 207, y = stand(x, z + 1);
        claim(x - 3, z - 2, x + 3, z + 4);
        for (int a = -2; a <= 3; a++) for (int b = -1; b <= 4; b++) {
            int g = ground(x + a, z + b);
            if (Math.abs(g - y + 1) <= 3) level(x + a, z + b, g, y - 1);
        }
        cart(x, y, z, N, Vox.COAL);
        for (int b = 0; b < 3; b++) for (int a = 0; a < 2; a++) set(x + a, y + 2, z + b, b == 1 || a == 0 ? Vox.SNOW : Vox.COAL, Form.layer(4 + pick(3, a, 5, b)));
        // what the wind has piled against it
        for (int b = 0; b < 3; b++) {
            set(x - 2, y, z + b, Vox.SNOW);
            set(x - 2, y + 1, z + b, Vox.SNOW, Form.layer(3 + pick(3, 7, 5, b)));
        }
    }

    /** One of somebody's ribs, lying where he threw it. In the lee of it a lamp, and a place where one could sit down for a moment. */
    private void seat() {
        int x = 556, z = 196, y = stand(x + 2, z + 2);
        claim(x - 3, z - 3, x + 5, z + 7);
        for (int k = -2; k <= 6; k++) {
            int g = stand(x, z + k);
            double t = (k + 2) / 8.0, h = 1.2 + 2.6 * Math.sin(Math.PI * t);
            for (int a = 0; a < 2; a++) for (int i = -2; i < Math.round(h); i++) set(x - a, Math.max(g, y) + i, z + k, Vox.BONE);
            if (h > 2) set(x, Math.max(g, y) + (int) Math.round(h), z + k, Vox.SNOW, Form.layer(3));
        }
        bowl(4, x + 2, z - 1);
        mark("long seat", x + 1.9, stand(x + 1, z + 2), z + 2.5, E, 0);
    }

    private void rag(int n, int x, int z) {
        int y = stand(x, z);
        for (int h = 0; h < 5; h++) set(x, y + h, z, Vox.TIMBER, Form.POST);
        set(x, y, z, Vox.RUBBLE, Form.PILLAR);
        claim(x, z, x, z);
        mark("long rag " + n, x + .5, y + 4.8, z + .5, S, 0);
    }
}
