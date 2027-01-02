package com.hoard.engine.land.build;

import com.hoard.engine.land.Country;
import com.hoard.engine.land.Form;
import com.hoard.engine.land.Places;
import com.hoard.engine.land.Vox;

import java.util.ArrayList;

/** The small things beside the road: the wagon at the start, hearths, standing stones, beacons, shrines. */
final class Wayside extends Home {
    Wayside(Country c) {
        super(c, 0, 0, 0);
    }

    void build(int x0, int z0, int x1, int z1) {
        for (Places.Place p : new ArrayList<Places.Place>(c.places.all)) {
            int x = (int) p.x, z = (int) p.z;
            if (x < x0 + 8 || z < z0 + 8 || x > x1 - 8 || z > z1 - 8) continue;
            String[] n = p.name.split(" ");
            if (n[0].equals("hearth")) {
                int k = Integer.parseInt(n[1]);
                if (k == 2 || k == 3) continue;
                // the fire goes to one side of the mark, so that the mark's own spot can be the road
                grade(x - 3, z - 3, x + 3, z + 3, (int) p.y - 1, 3);
                rest(x, (int) p.y, z, k, k % 2 == 0 ? S : E);
            } else if (n[0].equals("stones")) stones(x, z, (int) p.y, Integer.parseInt(n[1]));
            else if (n[0].equals("beacon") && !n[1].equals("1") && !n[1].equals("5") && !n[1].equals("6")) {
                round(x, z, 3, (int) p.y - 1, 3);
                beacon(x, (int) p.y - 1, z, Integer.parseInt(n[1]));
            }
        }
        if (700 > x0 && 700 < x1 && 470 > z0 && 470 < z1) start();
        shrines(x0, z0, x1, z1);
        lamps(x0, z0, x1, z1);
    }

    // ---- where it begins

    private void start() {
        int x = 691, z = 476, y = stand(698, 472);
        grade(x - 3, z - 4, x + 9, z + 5, y - 1, 4);
        // It stands left of the way west, so that the first thing one sees past it is the castle.
        // It has gone over on the side with no wheel. The bed climbs away from the road half a block at a time
        for (int a = 0; a < 7; a++) {
            set(x + a, y, z, Vox.PLANK_OLD, Form.LAYER1);
            set(x + a, y, z + 1, Vox.PLANK_OLD, Form.SLAB);
            set(x + a, y, z + 2, Vox.PLANK_OLD, Form.SLAB_TOP);
            set(x + a, y + 1, z + 3, Vox.PLANK_OLD, Form.SLAB);
            set(x + a, y + 1, z + 4, a == 0 || a == 6 ? Vox.TIMBER_LIE : Vox.PLANK_OLD, Form.FLAT_N);
            set(x + a, y + 2, z + 3, a == 0 || a == 6 ? Vox.TIMBER_LIE : Vox.PLANK_OLD, Form.SHELF_S);
            // the near side has come away and lies in the road
            if (a > 1) set(x + a + 1, y, z - 1, Vox.PLANK, luck(a, 1, 1) < .3 ? Form.LAYER2 : Form.LAYER1);
        }
        set(x, y, z + 3, Vox.TIMBER, Form.POST);
        set(x + 6, y, z + 3, Vox.TIMBER, Form.POST);
        wheel(x + 1, y, z + 5, true);
        wheel(x + 5, y, z + 5, true);
        // hoops lean with it. The cloth has held on to three of them
        int[][] arc = {{3, 2}, {3, 3}, {2, 4}, {1, 4}, {0, 3}, {-1, 2}};
        Form[] skin = {Form.WALL_S, Form.STAIR_N, Form.SLAB, Form.SLAB, Form.STAIR_S, Form.STAIR_S};
        for (int a = 0; a < 7; a++) for (int k = 0; k < arc.length; k++) {
            boolean cloth = a < 4 && !(k == 5 && a > 1) || a == 4 && k < 3;
            if (cloth) set(x + a, y + arc[k][1], z + arc[k][0], Vox.CLOTH_CREAM, skin[k]);
        }
        for (int a = 5; a < 7; a++) {
            for (int h = 2; h < 5; h++) set(x + a, y + h, z + 3, Vox.TIMBER, Form.POST);
            for (int b = 1; b < 3; b++) set(x + a, y + 4, z + b, Vox.TIMBER_LIE, Form.BEAM_Z);
            for (int h = a == 5 ? 1 : 3; h < 5; h++) set(x + a, y + h, z, Vox.TIMBER, Form.POST);
        }
        set(x + 1, y + 1, z - 1, Vox.CLOTH_CREAM, Form.WALL_N);
        set(x, y + 1, z - 1, Vox.CLOTH_CREAM, Form.WALL_N);
        for (int[] p : new int[][]{{5, 0}, {6, 0}, {7, 1}, {7, 0}}) add(x + p[0], y + (p[0] < 7 ? 1 : 0), z + p[1] + (p[0] < 7 ? 1 : 0), Vox.CLOTH_CREAM, Form.LAYER1);
        // the wheel that did it, on its own at last
        wheel(x - 2, y, z - 1, false);
        for (int a = 1; a < 4; a++) set(x - a, y, z + 1, Vox.TIMBER_LIE, Form.ROD_X);
        set(x - 3, y, z + 2, Vox.ROPE, Form.LAYER1);
        lantern(x + 6, y + 3, z + 1);
        // what it carried
        Object[][] load = {{1, 2, Vox.CRATE, Form.FULL}, {3, 2, Vox.BARREL, Form.THICK}, {4, 2, Vox.SACK, Form.LOW}, {5, -2, Vox.CRATE, Form.FULL}, {7, -3, Vox.SACK, Form.LOW}, {4, -2, Vox.SACK, Form.LOW},
            {8, 1, Vox.CRATE, Form.FULL}, {9, 2, Vox.BARREL, Form.THICK}, {3, -3, Vox.CABBAGE, Form.FULL}, {10, 2, Vox.CABBAGE, Form.FULL}, {2, -2, Vox.CLOTH_BLUE, Form.LAYER2}};
        for (Object[] l : load) {
            int a = x + (Integer) l[0], b = z + (Integer) l[1];
            for (int h = 0; h < 3; h++) if (empty(a, y + h, b) && solid(a, y + h - 1, b)) {
                set(a, y + h, b, (Vox) l[2], (Form) l[3]);
                break;
            }
        }
        // what the dead knight carried, laid out by nobody
        // in a half circle before whoever has just opened his eyes, so that all three are there to be chosen from
        mark("kit sword", x + 4.6, y, z - 5.6, W, 0);
        mark("kit staff", x + 5.4, y, z - 4.4, W, 0);
        mark("kit bow", x + 6.5, y, z - 3.2, W, 0);
        mark("kit knight", x + 9.5, y, z - .5, W, 0);
    }

    // ---- rings of leaning stones

    private void stones(int x, int z, int y, int n) {
        round(x, z, 7, y - 1, 3);
        int many = 7 + n % 3;
        for (int i = 0; i < many; i++) {
            double a = Math.PI * 2 * (i + luck(n, i, 1) * .3) / many;
            int u = x + (int) Math.round(Math.cos(a) * 5.4), w = z + (int) Math.round(Math.sin(a) * 5.4), s = side(u - x, w - z);
            int tall = 2 + pick(4, n, i, 2);
            if (luck(n, i, 3) < .16) {
                // this one has gone over
                for (int k = 0; k < 3; k++) set(u + DU[(s + 1) & 3] * (k - 1), y, w + DW[(s + 1) & 3] * (k - 1), Mix.MENHIR, k == 2 ? Form.LAYER6 : Form.FULL);
                continue;
            }
            set(u, y - 2, w, Mix.MENHIR);
            for (int k = -1; k <= tall; k++) {
                int lean = k > tall / 2 && luck(n, i, 4) < .55 ? 1 : 0, p = u + DU[s] * lean, q = w + DW[s] * lean;
                if (lean == 1 && k == tall / 2 + 1) set(u, y + k, w, Mix.MENHIR, STAIR[s]);
                set(p, y + k, q, k == 1 && i % 2 == 0 ? Mix.of(Vox.RUNE) : Mix.MENHIR, k == tall ? STAIR[luck(n, i, 5) < .5 ? s : s ^ 2] : Form.FULL);
                if (k < 1) set(u + DU[(s + 1) & 3], y + k, w + DW[(s + 1) & 3], Mix.MENHIR, k == 0 ? STAIR[(s + 3) & 3] : Form.FULL);
            }
            if (lean(n, i) && tall > 2) set(u + DU[s], y + tall / 2, w + DW[s], Mix.MENHIR, OVER[s ^ 2]);
        }
        // a flat one in the middle, to stand on
        for (int b = -1; b <= 1; b++) for (int a = -1; a <= 1; a++) set(x + a, y - 1, z + b, a == 0 && b == 0 ? Vox.SIGIL : Vox.TOMB);
        for (int s = 0; s < 4; s++) candles(x + DU[s] * 2, y, z + DW[s] * 2);
        instead("stones " + n);
        mark("stones " + n, x + .5, y, z + .5, W, 6);
    }

    private boolean lean(int n, int i) {
        return luck(n, i, 4) < .55;
    }

    // ---- shrines: somebody still puts the candles out

    private static final int[][] SHRINES = {{668, 486}, {642, 530}, {720, 578}, {800, 676}, {568, 640}, {548, 780}, {346, 380}, {240, 430}, {590, 380}, {332, 560}, {900, 560}, {760, 470}};

    /** Where the red wood shuts over the road, and somebody has had a reason to put a light: at a climb, at a grave, and where Sorrel's men stand. */
    private static final int[][] LAMPS = {{829, 414}, {879, 408}, {888, 488}};

    private void lamps(int x0, int z0, int x1, int z1) {
        for (int i = 0; i < LAMPS.length; i++) {
            int x = LAMPS[i][0], z = LAMPS[i][1], bx = -1, bz = 0, face = 0;
            if (x < x0 + 8 || z < z0 + 8 || x > x1 - 8 || z > z1 - 8) continue;
            for (int r = 0; r < 9 && bx < 0; r++) for (int k = 0; k < 16 && bx < 0; k++) {
                int a = x + (int) Math.round(Math.cos(k * Math.PI / 8) * r), b = z + (int) Math.round(Math.sin(k * Math.PI / 8) * r), off = c.terrain.off[b * 1024 + a], y = stand(a, b);
                if (off < 2 || off > 3 || c.terrain.wet(a, b) != 0) continue;
                boolean free = true;
                for (int v = -1; v <= 1; v++) for (int u = -1; u <= 1; u++) free &= Math.abs(stand(a + u, b + v) - y) < 2 && empty(a + u, y + 1, b + v) && empty(a + u, y + 3, b + v);
                if (!free) continue;
                bx = a;
                bz = b;
            }
            if (bx < 0) continue;
            for (int s = 1, best = c.terrain.off[(bz + DW[0] * 2) * 1024 + bx + DU[0] * 2]; s < 4; s++) {
                int off = c.terrain.off[(bz + DW[s] * 2) * 1024 + bx + DU[s] * 2];
                if (off >= best) continue;
                best = off;
                face = s;
            }
            // South is towards the road.
            Home p = new Home(c, bx, bz, face ^ 2);
            int y = stand(bx, bz);
            p.grade(-1, -1, 1, 1, y - 1, 1);
            if (i == 1) {
                // No name on it. There is oil in the lamp, though, and somebody must bring that.
                p.set(0, y, -1, Vox.MENHIR_B, Form.THICK);
                p.set(0, y + 1, -1, Vox.MENHIR_B, Form.LOW);
                p.set(0, y, 0, Vox.RUBBLE_MOSS, Form.LAYER3);
                p.set(0, y, 1, Vox.RUBBLE_MOSS, Form.LAYER2);
                p.set(1, y, -1, Vox.LANTERN, Form.LAMP);
                continue;
            }
            p.lampPost(0, y, 0, S);
            if (i == 0) {
                // Wood for the beacon. It is a long way up, and here is where one puts it down.
                for (int u = -1; u < 2; u += 2) p.set(u, y, -1, Vox.TIMBER_LIE, Form.BEAM_X);
                p.set(-1, y, 0, Vox.TIMBER_LIE, Form.LOW);
            } else {
                p.set(0, y + 2, 0, Vox.CLOTH_RED, Form.THICK);
                p.set(-1, y, 0, Vox.TIMBER, Form.LOW);
                p.set(1, y, -1, Vox.CRATE);
            }
        }
    }

    private void shrines(int x0, int z0, int x1, int z1) {
        for (int i = 0; i < SHRINES.length; i++) {
            int x = SHRINES[i][0], z = SHRINES[i][1];
            if (x < x0 + 8 || z < z0 + 8 || x > x1 - 8 || z > z1 - 8) continue;
            // find somewhere just off the road
            int bx = -1, bz = 0;
            for (int r = 0; r < 12 && bx < 0; r++) for (int k = 0; k < 16 && bx < 0; k++) {
                int a = x + (int) Math.round(Math.cos(k * Math.PI / 8) * r), b = z + (int) Math.round(Math.sin(k * Math.PI / 8) * r), off = c.terrain.off[b * 1024 + a];
                if (off >= 2 && off <= 4 && c.terrain.wet(a, b) == 0 && Math.abs(c.terrain.top(a, b) - c.terrain.top(a + 1, b)) < 2) {
                    bx = a;
                    bz = b;
                }
            }
            if (bx < 0) continue;
            int face = 0, best = 99;
            for (int s = 0; s < 4; s++) {
                int off = c.terrain.off[(bz + DW[s] * 2) * 1024 + bx + DU[s] * 2];
                if (off < best) {
                    best = off;
                    face = s;
                }
            }
            Home p = new Home(c, bx, bz, face ^ 2);
            int y = stand(bx, bz);
            p.grade(-1, -1, 1, 1, y - 1, 1);
            p.set(0, y, 0, Vox.RUBBLE_MOSS);
            for (int k = 1; k < 3; k++) {
                p.set(0, y + k, -1, Vox.RUBBLE);
                p.set(-1, y + k, 0, Vox.RUBBLE_B, Form.WALL_W);
                p.set(1, y + k, 0, Vox.RUBBLE, Form.WALL_E);
            }
            p.set(0, y, -1, Vox.RUBBLE);
            p.set(-1, y, 0, Vox.RUBBLE);
            p.set(1, y, 0, Vox.RUBBLE_B);
            p.candles(0, y + 1, 0);
            for (int w = -1; w <= 1; w++) {
                p.set(-1, y + 3, w, Mix.SLATE, Form.STAIR_E);
                p.set(1, y + 3, w, Mix.SLATE, Form.STAIR_W);
                p.set(0, y + 3, w, Mix.SLATE);
                p.set(0, y + 4, w, Mix.SLATE, Form.SLAB);
            }
            p.set(0, y, 1, Vox.RUBBLE, Form.STAIR_N);
            p.add(1, y, 1, Vox.HERBS, Form.FULL);
            p.spot("shrine " + (i + 1), 0, y, 2, N);
        }
    }
}
