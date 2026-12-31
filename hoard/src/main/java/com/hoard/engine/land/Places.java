package com.hoard.engine.land;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.List;

/**
 * Named spots in the country, marked by whoever built it so that the game never needs to know a coordinate: "start", "goblin camp 3",
 * "smith". A name can be used more than once.
 */
public final class Places {
    public static final class Place {
        public final String name;
        public final double x, y, z;
        /** Degrees, as Minecraft has them: 0 south, 90 west. */
        public final float yaw;
        /** How far it reaches, in blocks, where that means anything. */
        public final float size;

        public Place(String name, double x, double y, double z, float yaw, float size) {
            this.name = name;
            this.x = x;
            this.y = y;
            this.z = z;
            this.yaw = yaw;
            this.size = size;
        }
    }

    public final List<Place> all = new ArrayList<Place>();

    public synchronized void mark(String name, double x, double y, double z, float yaw, float size) {
        all.add(new Place(name, x, y, z, yaw, size));
    }

    /** The first of this name, or null. */
    public Place one(String name) {
        for (Place p : all) if (p.name.equals(name)) return p;
        return null;
    }

    /** Every one whose name starts like this. */
    public List<Place> like(String start) {
        List<Place> l = new ArrayList<Place>();
        for (Place p : all) if (p.name.startsWith(start)) l.add(p);
        return l;
    }

    public void write(PrintWriter w) {
        for (Place p : all) w.println(p.name + "\t" + p.x + "\t" + p.y + "\t" + p.z + "\t" + p.yaw + "\t" + p.size);
        w.close();
    }

    public static Places read(InputStream in) throws IOException {
        Places all = new Places();
        BufferedReader r = new BufferedReader(new InputStreamReader(in, "UTF-8"));
        for (String l; (l = r.readLine()) != null; ) {
            String[] a = l.split("\t");
            all.mark(a[0], Double.parseDouble(a[1]), Double.parseDouble(a[2]), Double.parseDouble(a[3]), Float.parseFloat(a[4]), Float.parseFloat(a[5]));
        }
        r.close();
        return all;
    }
}
