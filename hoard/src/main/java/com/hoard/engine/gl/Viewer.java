package com.hoard.engine.gl;

import com.hoard.engine.land.LandFile;
import com.hoard.engine.land.Places;

import org.lwjgl.opengl.Display;
import org.lwjgl.opengl.DisplayMode;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStreamReader;

/**
 * Looks at the country and the models without starting Minecraft, with the same renderer: Viewer folderWithLand folderForPictures.
 * Reads a command a line from the input. {@link Film#run} says what they are.
 */
public final class Viewer {
    private Viewer() {
    }

    public static void main(String[] a) throws Exception {
        int w = Integer.getInteger("w", 1280), h = Integer.getInteger("h", 720);
        Display.setDisplayMode(new DisplayMode(w, h));
        Display.create();
        Film film = new Film(LandFile.read(new FileInputStream(new File(a[0], "country.land"))), new File(a[1]), w, h);
        film.burn(Places.read(new FileInputStream(new File(a[0], "places.txt"))));
        BufferedReader lines = new BufferedReader(new InputStreamReader(System.in));
        for (String l; (l = lines.readLine()) != null; ) {
            String[] c = l.trim().split("\\s+");
            if (c[0].isEmpty() || c[0].startsWith("#")) continue;
            try {
                film.run(c);
            } catch (Exception e) {
                System.out.println("ERR " + l);
                e.printStackTrace(System.out);
            }
        }
        System.exit(0);
    }
}
