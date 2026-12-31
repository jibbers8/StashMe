package com.hoard.engine.land;

import java.io.File;
import java.io.FileOutputStream;
import java.io.PrintWriter;

/** Builds the country, lights it, and packs it: Baker outputFolder [x0 z0 x1 z1]. With corners, only that much, which is quick. */
public final class Baker {
    private Baker() {
    }

    public static void main(String[] a) throws Exception {
        long t = System.currentTimeMillis();
        int x0 = 0, z0 = 0, x1 = Land.SIZE - 1, z1 = Land.SIZE - 1;
        if (a.length >= 5) {
            x0 = Integer.parseInt(a[1]);
            z0 = Integer.parseInt(a[2]);
            x1 = Integer.parseInt(a[3]);
            z1 = Integer.parseInt(a[4]);
        }
        Country c = new Country().build(x0, z0, x1, z1);
        long b = System.currentTimeMillis();
        Light.bake(c.v, x0, z0, x1, z1);
        long l = System.currentTimeMillis();
        File out = new File(a[0]);
        out.mkdirs();
        File file = new File(out, "country.land");
        Coarse[] coarse = Coarse.of(c.v);
        Surface surface = Surface.of(c.v, c.flow, c.terrain);
        if (Boolean.getBoolean("times")) System.out.println("coarse copies and surface " + (System.currentTimeMillis() - l));
        // Whoever reads it meanwhile gets the old one whole
        File half = new File(out, "country.half");
        LandFile.write(c.v, coarse, surface, new FileOutputStream(half));
        java.nio.file.Files.move(half.toPath(), file.toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        c.places.write(new PrintWriter(new File(out, "places.txt"), "UTF-8"));
        System.out.println("built " + (b - t) + " ms, lit " + (l - b) + " ms, packed " + (System.currentTimeMillis() - l) + " ms, " + file.length() / 1024 + " KB, " + c.places.all.size() + " places");
    }
}
