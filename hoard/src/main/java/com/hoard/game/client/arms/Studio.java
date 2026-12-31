package com.hoard.game.client.arms;

import com.hoard.engine.gl.Renderer;
import com.hoard.engine.gl.Stage;
import com.hoard.engine.land.LandFile;
import com.hoard.rpg.Family;

import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.Display;
import org.lwjgl.opengl.DisplayMode;
import org.lwjgl.opengl.GL11;

import java.awt.image.BufferedImage;
import java.io.File;
import java.io.FileInputStream;
import java.nio.ByteBuffer;

import javax.imageio.ImageIO;

/** Films a move from behind the eyes without starting the game: Studio land pictures weapon armour move fps, or "rest", "guard", "drawn" in place of a move. */
public final class Studio {
    private Studio() {
    }

    public static void main(String[] a) throws Exception {
        int w = 640, h = 360;
        Display.setDisplayMode(new DisplayMode(w, h));
        Display.create();
        FileInputStream in = new FileInputStream(new File(a[0], "country.land"));
        Renderer r = new Renderer(LandFile.read(in));
        Stage s = new Stage();
        s.width = w;
        s.height = h;
        s.far = 64;
        s.x = Double.parseDouble(System.getProperty("x", "700"));
        s.y = Double.parseDouble(System.getProperty("y", "110"));
        s.z = Double.parseDouble(System.getProperty("z", "470"));
        s.yaw = Float.parseFloat(System.getProperty("yaw", "90"));
        String weapon = a[2], armour = a[3];
        Family f = com.hoard.rpg.Weapons.of(weapon).family;
        r.draw(s);
        r.ground.follow(s.x, s.z, 64, 1000);
        while (r.ground.waiting() > 0) {
            Thread.sleep(5);
            r.ground.follow(s.x, s.z, 64, 1000);
        }
        Rig rig = new Rig();
        for (int m = 4; m < a.length - 1; m++) {
            File out = new File(a[1], a[m]);
            out.mkdirs();
            for (File old : out.listFiles()) old.delete();
            int fps = Integer.parseInt(a[a.length - 1]);
            Swings.Swing g = Swings.of(a[m]);
            int n = g == null ? 1 : (int) Math.ceil(g.right.end() * fps) + 1;
            for (int i = 0; i < n; i++) {
                Hand right, left;
                if (g != null) {
                    right = g.right.at(i / (float) fps, new Hand());
                    left = g.left != null ? g.left.at(i / (float) fps, new Hand()) : Swings.rest(f, false);
                } else {
                    boolean guard = a[m].equals("guard"), drawn = a[m].equals("drawn");
                    right = guard ? Swings.guard(f, true) : drawn ? Swings.drawn(f, true) : Swings.rest(f, true);
                    left = guard ? Swings.guard(f, false) : drawn ? Swings.drawn(f, false) : Swings.rest(f, false);
                }
                s.hands.clear();
                Hands.fill(s.hands, rig, com.hoard.rpg.Weapons.of(weapon), armour, right, left, 0);
                r.draw(s);
                ImageIO.write(read(w, h), "jpg", new File(out, String.format("%04d.jpg", i)));
            }
            System.out.println(a[m] + " " + n);
        }
        System.exit(0);
    }

    private static BufferedImage read(int w, int h) {
        ByteBuffer b = BufferUtils.createByteBuffer(w * h * 4);
        GL11.glReadPixels(0, 0, w, h, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, b);
        BufferedImage i = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < h; y++)
            for (int x = 0; x < w; x++) {
                int k = (x + (h - 1 - y) * w) * 4;
                i.setRGB(x, y, (b.get(k) & 255) << 16 | (b.get(k + 1) & 255) << 8 | b.get(k + 2) & 255);
            }
        return i;
    }
}
