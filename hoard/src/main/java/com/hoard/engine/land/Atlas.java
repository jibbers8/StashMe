package com.hoard.engine.land;

import java.awt.image.BufferedImage;
import java.io.File;

import javax.imageio.ImageIO;

/** Draws the lie of the land from above, shaded, without building it: Atlas file.png. For looking at while shaping. */
public final class Atlas {
    private Atlas() {
    }

    public static void main(String[] a) throws Exception {
        long s = System.currentTimeMillis();
        Terrain t = new Terrain();
        System.out.println("shaped in " + (System.currentTimeMillis() - s) + " ms");
        ImageIO.write(draw(t), "png", new File(a[0]));
        if (a.length > 1) {
            java.io.DataOutputStream o = new java.io.DataOutputStream(new java.io.BufferedOutputStream(new java.io.FileOutputStream(a[1])));
            for (int i = 0; i < Terrain.N * Terrain.N; i++) o.writeFloat(t.high[i]);
            o.write(t.wet);
            o.write(t.kind);
            o.write(t.road);
            o.close();
        }
        for (int[] p : new int[][]{{500, 500}, {590, 545}, {700, 470}, {850, 380}, {905, 640}, {565, 165}, {440, 250}, {105, 520}, {70, 560}})
            System.out.println(p[0] + "," + p[1] + " stand at " + (t.top(p[0], p[1]) + 1) + " wet " + t.wet(p[0], p[1]));
        for (Roads.Bridge b : Roads.last.bridges) System.out.println("bridge " + b.x0 + "," + b.z0 + " " + b.x1 + "," + b.z1 + " y " + b.y);
    }

    static BufferedImage draw(Terrain t) {
        int n = Terrain.N;
        BufferedImage i = new BufferedImage(n, n, BufferedImage.TYPE_INT_RGB);
        int[][] kinds = {{120, 140, 70}, {170, 105, 45}, {80, 95, 80}, {215, 222, 235}, {110, 85, 110}, {150, 150, 90}}, roads = {null, {240, 215, 150}, {225, 190, 120}, {190, 140, 90}, {255, 90, 60}, {230, 170, 90}, {150, 60, 160}};
        for (int z = 0; z < n; z++)
            for (int x = 0; x < n; x++) {
                float dx = t.top(x + 1, z) - t.top(x - 1, z), dz = t.top(x, z + 1) - t.top(x, z - 1);
                double light = Math.max(.25, Math.min(1.5, .85 + (dx * .5 + dz * .28) / Math.sqrt(1 + (dx * dx + dz * dz) * .25))) * (.55 + .5 * t.high(x, z) / 160);
                int[] c = kinds[t.kind(x, z)];
                if (t.kind(x, z) == Terrain.COLD && t.high(x, z) < 116) c = new int[]{130, 140, 105};
                if (Math.hypot(dx, dz) > 4) c = new int[]{110, 105, 108};
                if (t.wet(x, z) != 0) {
                    int deep = t.wet(x, z) - t.top(x, z);
                    c = new int[]{60 - deep * 3, 110 - deep * 5, 160 - deep * 4};
                    light = 1 + (t.wet(x, z) - 62) * .012;
                }
                if (t.road(x, z) != 0) c = roads[t.road(x, z)];
                int r = 0;
                for (int k = 0; k < 3; k++) r = r << 8 | (int) Math.max(0, Math.min(255, c[k] * light));
                i.setRGB(x, z, r);
            }
        return i;
    }
}
