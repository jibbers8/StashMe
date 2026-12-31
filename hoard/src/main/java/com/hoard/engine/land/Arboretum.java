package com.hoard.engine.land;

import java.io.File;
import java.io.FileOutputStream;
import java.io.PrintWriter;

/** One of every tree at every age on flat ground, to walk round and look at: Arboretum folder. */
public final class Arboretum {
    private Arboretum() {
    }

    public static void main(String[] a) throws Exception {
        Country c = new Country();
        Terrain t = Country.last = c.terrain = new Terrain(80.5f);
        for (int z = 0; z < 330; z++)
            for (int x = 0; x < 330; x++) {
                c.v.set(x, 79, z, Vox.DIRT);
                c.v.set(x, 80, z, z / 32 % 3 == 0 ? Vox.GRASS : z / 32 % 3 == 1 ? Vox.LITTER : Vox.MEADOW);
            }
        Tree k = new Tree(t, 64, 72);
        Woods w = new Woods(c, new Stones(c));
        for (int i = 0; i < 9; i++) {
            int x = 24 + i * 32;
            double age = i / 8.0;
            Tree.Grown[] g = {
                    k.oak(x, 81, 24, i, age, Vox.OAK_LEAF, Vox.OAK_GOLD), k.oak(x, 81, 58, i + 20, .5 + age / 2, Vox.RED_LEAF, Vox.OAK_LEAF), k.beech(x, 81, 92, i, age, Vox.BEECH_LEAF, Vox.OAK_GOLD), k.birch(x, 81, 124, i, Vox.BIRCH_LEAF),
                    k.pine(x, 81, 148, i, age, i % 2), k.coast(x, 81, 172, i, age), k.willow(x, 81, 200, i, age, i % 3 == 0 ? 0 : i % 3 == 1 ? .4 : .95), k.apple(x, 81, 222, i, Vox.APPLE_LEAF),
                    k.snag(x, 81, 240, i, age, i % 2 == 0), k.fallen(x, 81, 262, i, i < 3 ? .5 : i < 6 ? 1 : 1.5, 7 + i), k.stump(x, 81, 280, i, i % 2 == 0 ? 1 : 1.5), k.bush(x, 81, 296, i, age, Vox.APPLE_BARK, Vox.BUSH)};
            for (Tree.Grown q : g) w.put(q, 0, 0, 1023, 1023);
        }
        Light.bake(c.v, 0, 0, 330, 330);
        File out = new File(a[0]);
        out.mkdirs();
        LandFile.write(c.v, Coarse.of(c.v), Surface.of(c.v, new byte[Land.SIZE * Land.SIZE * 2], t), new FileOutputStream(new File(out, "country.land")));
        c.places.write(new PrintWriter(new File(out, "places.txt"), "UTF-8"));
    }
}
