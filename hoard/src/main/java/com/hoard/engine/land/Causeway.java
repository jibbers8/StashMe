package com.hoard.engine.land;

/**
 * The climb from the vale to the castle gate: old treads worn down and grown over at the edges, rock on the left hand and the lake on the
 * right, a landing half way with a seat that looks back to where one came from, and a low wall nobody has mended. Candles stand along it.
 */
final class Causeway {
    /** The middle of the landing, and how high it is. */
    static final double LAND_X = 584.5, LAND_Z = 471.5, LAND = 3.7;
    static final int LAND_Y = 98;

    private final Country c;
    private final Terrain t;
    private final Volume v;
    private final double[] s;

    Causeway(Country c) {
        this.c = c;
        t = c.terrain;
        v = c.v;
        s = c.roads.all.get(1).steps;
    }

    void lay(int x0, int z0, int x1, int z1) {
        if (x0 > 545 || z0 > 460 || x1 < 625 || z1 < 512) return;
        for (int z = 464; z < 510; z++)
            for (int x = 548; x < 619; x++) {
                if (c.claimed(x, z)) continue;
                int near = 0;
                double least = 1e9;
                for (int i = 0; i + 5 < s.length; i += 3) {
                    double d = Noise.far(x + .5 - s[i], z + .5 - s[i + 2]);
                    if (d < least) {
                        least = d;
                        near = i;
                    }
                }
                // From where it leaves the road north, to the gate
                if (s[near] > 611 && s[near + 2] > 477.5 || s[near + 2] > 490 && s[near] > 590 || least > 7) continue;
                if (t.road(x, z) != 0) tread(x, z, least);
                else if (Noise.far(x + .5 - LAND_X, z + .5 - LAND_Z) < LAND + 1) landing(x, z);
                else wall(x, z, near, least);
            }
        even();
        // A seat with its back to the climb. From it one sees the wagon
        for (int z = 470; z < 473; z++) v.set(582, LAND_Y + 1, z, Vox.HEW, Form.STAIR_W);
        v.set(582, LAND_Y + 1, 473, Vox.CANDLES, Form.CANDLES);
        v.set(585, LAND_Y + 1, 469, Vox.CANDLES, Form.CANDLES);
        candles(603, 477, 0, 1);
        candles(604, 477, 0, 1);
        candles(563, 495, -1, 0);
        candles(566, 492, -1, 0);
    }

    /** Where the road turns, treads of two heights come to lie side by side. None of them is more than one step above the next. */
    private void even() {
        for (boolean any = true; any; ) {
            any = false;
            for (int z = 464; z < 510; z++)
                for (int x = 548; x < 619; x++) {
                    int here = half(x, z), most = here;
                    if (here == 0) continue;
                    for (int k = 0; k < 4; k++) most = Math.max(most, half(x + (k == 0 ? 1 : k == 1 ? -1 : 0), z + (k == 2 ? 1 : k == 3 ? -1 : 0)) - 2);
                    if (most == here) continue;
                    // One half more: the slab is filled up, or one is laid
                    Vox on = Vox.of(v.cell(x, (here - 1) / 2, z));
                    v.set(x, here / 2, z, on, here % 2 == 0 ? Form.SLAB : Form.FULL);
                    any = true;
                }
        }
    }

    /** How high the way is here, in halves, or 0 where it is none. */
    private int half(int x, int z) {
        if (t.road(x, z) == 0 || c.claimed(x, z)) return 0;
        int y = t.top(x, z) + 3;
        while (!v.vox(x, y, z).solid) y--;
        return y * 2 + (v.cell(x, y, z) >> 8 == 0 ? 2 : 1);
    }

    private void tread(int x, int z, double off) {
        int top = t.top(x, z);
        float wild = Noise.at(x, 701, z), patch = Noise.value(x / 3.0, z / 3.0, 702);
        boolean edge = off > 1.5 + patch;
        // Where one sees the front of a step it is stone, nearly always
        boolean front = false;
        for (int k = 0; k < 4; k++) {
            int nx = x + (k == 0 ? 1 : k == 1 ? -1 : 0), nz = z + (k == 2 ? 1 : k == 3 ? -1 : 0);
            front |= t.road(nx, nz) != 0 && t.top(nx, nz) < top;
        }
        Vox on = edge && wild < (front ? .2 : .62) ? patch > .5 ? Vox.MOSS : Vox.MEADOW : wild < .05 ? Vox.MOSS : wild < .12 ? Vox.HEW_CRACK : wild < .18 ? Vox.FLAG_B : wild < .36 ? Vox.FLAG : wild < .62 ? Vox.HEW_B : Vox.HEW;
        v.set(x, top, z, on);
        for (int y = top - 3; y < top; y++) v.set(x, y, z, wild < .4 ? Vox.RUBBLE_B : Vox.RUBBLE);
        if (v.cell(x, top + 1, z) != 0) {
            // Of the half steps some have gone altogether at the edge
            if (edge && wild > .8) v.set(x, top + 1, z, Vox.RUBBLE, Form.LAYER2);
            else v.set(x, top + 1, z, on == Vox.MEADOW ? Vox.MOSS : on, Form.SLAB);
        }
    }

    private void landing(int x, int z) {
        double d = Noise.far(x + .5 - LAND_X, z + .5 - LAND_Z);
        float wild = Noise.at(x, 703, z);
        for (int y = Math.min(LAND_Y, t.top(x, z)) - 1; y <= LAND_Y; y++) v.set(x, y, z, y < LAND_Y ? Vox.RUBBLE : wild < .2 ? Vox.MOSS : wild < .5 ? Vox.FLAG : wild < .75 ? Vox.HEW_B : Vox.HEW);
        for (int y = LAND_Y + 1; y < LAND_Y + 6; y++) v.set(x, y, z, 0);
        c.claim(x, z, x, z);
        // Open to the road, and to the east where one looks
        if (d > LAND - .5 && z < 474 && x < 587) stone(x, LAND_Y + 1, z, .5 + .5 * wild);
    }

    private void wall(int x, int z, int near, double off) {
        boolean beside = false;
        int road = 0;
        for (int k = 0; k < 4; k++) {
            int nx = x + (k == 0 ? 1 : k == 1 ? -1 : 0), nz = z + (k == 2 ? 1 : k == 3 ? -1 : 0);
            if (t.road(nx, nz) == 0) continue;
            beside = true;
            road = Math.max(road, t.top(nx, nz));
        }
        int top = t.top(x, z), ahead = Math.min(near + 12, s.length - 3), behind = Math.max(0, near - 12);
        // The road is kept from the castle down or up; which hand is which goes by the way up to the gate
        double dx = s[ahead] - s[behind], dz = s[ahead + 2] - s[behind + 2], hand = dx * (z + .5 - s[near + 2]) - dz * (x + .5 - s[near]);
        boolean lake = hand > 0;
        if (!beside || top > road + 1 || !lake && s[near] > 577) return;
        float run = Noise.value(x / 4.0, z / 4.0, 704);
        for (int y = top; y <= road; y++) v.set(x, y, z, Noise.at(x, y, z) < .3 ? Vox.RUBBLE_MOSS : Vox.RUBBLE);
        c.claim(x, z, x, z);
        if (top <= road) stone(x, road + 1, z, run);
    }

    /** One place in the wall: how much of it still stands. */
    private void stone(int x, int y, int z, double much) {
        Vox w = Noise.at(x, 705, z) < .35 ? Vox.RUBBLE_MOSS : Noise.at(x, 706, z) < .5 ? Vox.RUBBLE : Vox.RUBBLE_B;
        if (much < .3) return;
        if (much < .42) v.set(x, y, z, w, Form.SLAB);
        else {
            v.set(x, y, z, w);
            if (much > .66) v.set(x, y + 1, z, w, Form.SLAB);
        }
    }

    /** Candles beside the way, on the wall where there is one: the first place that is not road, going this way. */
    private void candles(int x, int z, int dx, int dz) {
        for (int k = 0; k < 8 && t.road(x, z) != 0; k++) {
            x += dx;
            z += dz;
        }
        int y = t.top(x, z) + 1;
        while (v.cell(x, y, z) != 0 && y < 200) y++;
        int below = v.cell(x, y - 1, z);
        if (below >> 8 != 0) v.set(x, y - 1, z, Vox.of(below));
        v.set(x, y, z, Vox.CANDLES, Form.CANDLES);
        c.claim(x, z, x, z);
    }
}
