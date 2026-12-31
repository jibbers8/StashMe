package com.hoard.engine.gl;

import com.hoard.engine.land.LandFile;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Pose;

import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.Display;
import org.lwjgl.opengl.DisplayMode;
import org.lwjgl.opengl.GL11;

import java.awt.image.BufferedImage;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStreamReader;
import java.nio.ByteBuffer;

import javax.imageio.ImageIO;

/**
 * Looks at the country and the models without starting Minecraft, with the same renderer: Viewer folderWithLand folderForPictures.
 * Reads a command a line from the input; see the switch.
 */
public final class Viewer {
    private Viewer() {
    }

    public static void main(String[] a) throws Exception {
        int w = Integer.getInteger("w", 1280), h = Integer.getInteger("h", 720);
        Display.setDisplayMode(new DisplayMode(w, h));
        Display.create();
        FileInputStream in = new FileInputStream(new File(a[0], "country.land"));
        LandFile land = LandFile.read(in);
        File out = new File(a[1]);
        out.mkdirs();
        Renderer r = new Renderer(land);
        Stage s = new Stage();
        s.width = w;
        s.height = h;
        s.far = 192;
        BufferedReader lines = new BufferedReader(new InputStreamReader(System.in));
        for (String l; (l = lines.readLine()) != null; ) {
            String[] c = l.trim().split("\\s+");
            if (c[0].isEmpty()) continue;
            switch (c[0]) {
                // cam x y z yaw pitch [fov]: y below 0 is that far above the ground
                case "cam":
                    s.x = Double.parseDouble(c[1]);
                    s.y = Double.parseDouble(c[2]);
                    s.z = Double.parseDouble(c[3]);
                    if (s.y < 0) s.y = ground(land, s.x, s.z) - s.y;
                    s.yaw = Float.parseFloat(c[4]);
                    s.pitch = Float.parseFloat(c[5]);
                    s.fov = c.length > 6 ? Float.parseFloat(c[6]) : 70;
                    break;
                case "far": s.far = Float.parseFloat(c[1]); break;
                case "rich": s.rich = c[1].equals("1"); break;
                case "time": s.time = Float.parseFloat(c[1]); break;
                case "spring":
                    s.springX = Float.parseFloat(c[1]);
                    s.springZ = Float.parseFloat(c[2]);
                    s.springFar = Float.parseFloat(c[3]);
                    break;
                case "lamp":
                    s.lamps.add(new Stage.Lamp(Double.parseDouble(c[1]), Double.parseDouble(c[2]), Double.parseDouble(c[3]), Float.parseFloat(c[4]), Float.parseFloat(c[5]),
                            Float.parseFloat(c[6]), Float.parseFloat(c[7])));
                    break;
                case "clear": s.clear(); break;
                // model a.b.Class x y z yaw: calls its public static Model model()
                case "model": {
                    Model m = (Model) Class.forName(c[1]).getMethod("model").invoke(null);
                    double x = Double.parseDouble(c[2]), y = Double.parseDouble(c[3]), z = Double.parseDouble(c[4]);
                    s.actors.add(new Stage.Actor(new Pose(m)).at(x, y < 0 ? ground(land, x, z) : y, z, Float.parseFloat(c[5])));
                    break;
                }
                // shot name: waits until everything near has been made
                case "shot": {
                    r.draw(s);
                    while (r.ground.waiting() > 0) {
                        Thread.sleep(5);
                        r.ground.follow(s.x, s.z, Math.min(s.far, 192), 1000);
                    }
                    r.ground.follow(s.x, s.z, Math.min(s.far, 192), 1000);
                    long t = System.nanoTime();
                    r.draw(s);
                    GL11.glFinish();
                    t = (System.nanoTime() - t) / 1000000;
                    ImageIO.write(read(w, h), "png", new File(out, c[1] + ".png"));
                    System.out.println("shot " + c[1] + " " + t + " ms");
                    break;
                }
                default: System.out.println("what is " + c[0]);
            }
        }
        System.exit(0);
    }

    private static double ground(LandFile land, double x, double z) {
        int y = 255;
        while (y > 0 && !com.hoard.engine.land.Vox.of(land.cell((int) x, y, (int) z)).solid) y--;
        return y + 1;
    }

    static BufferedImage read(int w, int h) {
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
