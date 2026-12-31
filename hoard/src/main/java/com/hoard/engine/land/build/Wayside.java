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
            else if (n[0].equals("beacon") && !n[1].equals("1") && !n[1].equals("5")) {
                round(x, z, 3, (int) p.y - 1, 3);
                beacon(x, (int) p.y - 1, z, Integer.parseInt(n[1]));
            }
        }
        if (700 > x0 && 700 < x1 && 470 > z0 && 470 < z1) start();
        shrines(x0, z0, x1, z1);
    }

    // ---- where it begins

    private void start() {
        int x = 694, z = 474, y = stand(x, z);
        // the wagon on its side: its bed stands up, one wheel in the air
        for (int a = 0; a < 5; a++) for (int h = 0; h < 2; h++) {
            int g = stand(x + a, z);
            set(x + a, g + h, z, a == 0 || a == 4 ? Vox.TIMBER_LIE : Vox.PLANK_OLD, Form.WALL_N);
            if (h == 1 && a < 4) set(x + a, g + 1, z + 1, Vox.CLOTH_CREAM, a % 2 == 0 ? Form.SLAB_TOP : Form.LAYER6);
            if (h == 0) set(x + a, g, z + 1, a == 0 || a == 4 ? Vox.CLOTH_CREAM : AIR, a == 0 ? Form.WALL_W : a == 4 ? Form.WALL_E : Form.FULL);
        }
        set(x, y, z - 1, Vox.WHEEL, Form.FLAT_S);
        set(x + 4, stand(x + 4, z - 1), z - 1, Vox.WHEEL, Form.FLAT_S);
        set(x + 6, stand(x + 6, z + 2), z + 2, Vox.WHEEL, Form.LAYER1);
        for (int k = 1; k < 4; k++) add(x + 4 + k, stand(x + 4 + k, z), z, Vox.TIMBER_LIE, Form.ROD_X);
        int[][] spill = {{-1, 2}, {2, 3}, {3, 4}, {5, 3}, {1, 5}, {6, 4}, {-2, 1}};
        for (int i = 0; i < spill.length; i++) {
            int a = x + spill[i][0], b = z + spill[i][1];
            set(a, stand(a, b), b, i % 3 == 0 ? Vox.CRATE : i % 3 == 1 ? Vox.SACK : Vox.BARREL, i % 3 == 0 ? Form.FULL : i % 3 == 1 ? Form.LOW : Form.THICK);
        }
        lamp(x + 3, stand(x + 3, z - 2), z - 2);
        claim(x - 3, z - 3, x + 8, z + 6);
        // what the dead knight carried, laid out by nobody
        String[] kit = {"sword", "staff", "bow"};
        for (int i = 0; i < 3; i++) mark("kit " + kit[i], x + .5 + i * 1.6, stand(x + i * 2, z - 4), z - 3.5, W, 0);
        mark("kit knight", x + 7.5, stand(x + 7, z - 2), z - 1.5, N, 0);
        lampPost(704, stand(704, 473), 473, N);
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

    private static final int[][] SHRINES = {{668, 486}, {640, 536}, {720, 578}, {800, 676}, {568, 640}, {548, 780}, {346, 380}, {240, 430}, {590, 380}, {332, 560}, {900, 560}, {760, 470}};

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
