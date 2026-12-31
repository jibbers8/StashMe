package com.hoard.game.client.arms;

import com.hoard.engine.gl.Renderer;
import com.hoard.engine.gl.Stage;
import com.hoard.engine.land.LandFile;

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
        int w = Integer.getInteger("wide", 640), h = w * 9 / 16;
        Display.setDisplayMode(new DisplayMode(w, h));
        Display.create();
        FileInputStream in = new FileInputStream(new File(a[0], "country.land"));
        Renderer r = new Renderer(LandFile.read(in));
        Stage s = new Stage();
        s.width = w;
        s.height = h;
        s.quality.far = a[4].equals("book") ? 12 : 64;
        s.x = Double.parseDouble(System.getProperty("x", "700"));
        s.y = Double.parseDouble(System.getProperty("y", "110"));
        s.z = Double.parseDouble(System.getProperty("z", "470"));
        s.yaw = Float.parseFloat(System.getProperty("yaw", "90"));
        String weapon = a[2], armour = a[3];
        com.hoard.rpg.Weapon f = com.hoard.rpg.Weapons.of(weapon);
        r.draw(s);
        // For the book, what lies behind them does not matter, and it takes long.
        for (int i = 0; !r.ready(s) && (i < 400 || !a[4].equals("book")); i++) Thread.sleep(5);
        Hands hands = new Hands();
        if (a[4].equals("rack")) {
            // Every one of them side by side, to see whether they can be told apart.
            java.util.List<String> all = new java.util.ArrayList<String>();
            for (com.hoard.rpg.Weapon x : com.hoard.rpg.Weapons.all()) all.add(x.id);
            all.addAll(java.util.Arrays.asList("shield", "fetch.shield", "flintsteel.off", "arrow"));
            for (int turn = 0; turn < 2; turn++) {
                s.hands.clear();
                for (int i = 0; i < all.size(); i++) {
                    com.hoard.engine.model.Pose p = new com.hoard.engine.model.Pose(com.hoard.engine.arms.Arsenal.of(all.get(i))).settle();
                    int c = i % 13, row = i / 13;
                    Stage.Actor one = new Stage.Actor(p).at(-1.95 + c * .325, row == 0 ? .35 : -.95, -2.1, 180 + (turn == 0 ? 0 : 50));
                    one.scale = .36f;
                    s.hands.add(one);
                }
                r.draw(s);
                new File(a[1], "rack").mkdirs();
                ImageIO.write(read(w, h), "png", new File(a[1], "rack/" + turn + ".png"));
            }
            System.exit(0);
        }
        if (a[4].equals("measure")) {
            // How much of the picture each takes at rest, in hundredths: from how far left, from how far up, and how wide where it is widest above the hand.
            s.quality.shadows = 0;
            Slash slash = new Slash();
            for (com.hoard.rpg.Weapon x : com.hoard.rpg.Weapons.all()) {
                s.hands.clear();
                r.draw(s);
                BufferedImage bare = read(w, h);
                hands.fill(s.hands, x, armour, Swings.rest(x, true), Swings.rest(x, false));
                java.util.Iterator<Stage.Actor> i = s.hands.iterator();
                while (i.hasNext()) if (!i.next().pose.model.name.equals(x.id)) i.remove();
                r.draw(s);
                BufferedImage held = read(w, h);
                int left = w, top = h;
                for (int q = 0; q < h; q++) for (int c = 0; c < w; c++) if (other(bare.getRGB(c, q), held.getRGB(c, q))) {
                    left = Math.min(left, c);
                    top = Math.min(top, q);
                }
                StringBuilder wide = new StringBuilder();
                for (int q = top; q < h; q += h / 20) {
                    int n = 0;
                    for (int c = 0; c < w; c++) if (other(bare.getRGB(c, q), held.getRGB(c, q))) n++;
                    wide.append(" ").append(n * 1000 / w / 10f);
                }
                System.out.println(x.id + " " + x.family + " left " + left * 100 / w + " top " + top * 100 / h + " wide" + wide);
                hands.fill(s.hands, x, armour, Swings.rest(x, true), Swings.rest(x, false));
                r.draw(s);
                new File(a[1], "measure").mkdirs();
                ImageIO.write(read(w, h), "jpg", new File(a[1], "measure/" + x.id + ".jpg"));
            }
            System.exit(0);
        }
        if (a[4].equals("book")) {
            // A page for each of the weapons named after it, or for all: at rest, guarding, drawn, and then a row for every move of its own.
            java.util.List<com.hoard.rpg.Weapon> all = new java.util.ArrayList<com.hoard.rpg.Weapon>();
            for (int i = 5; i < a.length; i++) if (com.hoard.rpg.Weapons.has(a[i])) all.add(com.hoard.rpg.Weapons.of(a[i]));
            if (all.isEmpty()) all.addAll(com.hoard.rpg.Weapons.all());
            s.quality.shadows = 0;
            Slash slash = new Slash();
            new File(a[1], "book").mkdirs();
            for (com.hoard.rpg.Weapon x : all) {
                java.util.Set<String> ids = new java.util.LinkedHashSet<String>();
                for (com.hoard.rpg.Move m : com.hoard.rpg.Moves.chain(x)) ids.add(m.id);
                if (x.family.melee()) ids.add(com.hoard.rpg.Moves.heavy(x).id);
                for (String id : new java.util.ArrayList<String>(ids)) if (Swings.of(id) == null || x.is("chandelier") && ids.size() > 2 || x.is("miller") && ids.size() > 3) ids.remove(id);
                final int cols = 8;
                BufferedImage page = new BufferedImage(w * cols, h * (1 + ids.size()), BufferedImage.TYPE_INT_RGB);
                hands = new Hands();
                float clock = 0;
                for (int i = 0; i < 3; i++) {
                    s.hands.clear();
                    for (int q = 0; q < 30; q++) {
                        s.hands.clear();
                        hands.time = clock += .02f;
                        hands.draw = i == 2 && x.family == com.hoard.rpg.Family.BOW ? .97f : 0;
                        hands.fill(s.hands, x, armour, i == 0 ? Swings.rest(x, true) : i == 1 ? Swings.guard(x, true) : Swings.drawn(x, true), i == 0 ? Swings.rest(x, false) : i == 1 ? Swings.guard(x, false) : Swings.drawn(x, false));
                    }
                    r.draw(s);
                    page.getGraphics().drawImage(read(w, h), i * w, 0, null);
                }
                int row = 1;
                for (String id : ids) {
                    com.hoard.rpg.Move m = com.hoard.rpg.Moves.of(id);
                    float str = m.falls ? .3f : m.strike, sp = m.spent, d = sp - (m.falls ? 9 : str);
                    float[] at = {str * .5f, str * .92f, m.falls ? 9 : str + d * .25f, m.falls ? 9.03f : str + d * .5f, m.falls ? 9.06f : str + d * .75f, sp + (m.falls ? .1f : 0), sp + .06f, m.open + (m.end - m.open) * .4f};
                    Swings.Swing g = Swings.of(id);
                    float t = 0;
                    for (int i = 0; i < cols; i++) {
                        // All that is between as well, for what trails behind.
                        for (t = Math.max(at[i] - .15f, 0); ; t += .008f) {
                            boolean last = t >= at[i];
                            s.hands.clear();
                            hands.time = clock += .008f;
                            for (int q = 0; q < 2; q++) hands.taut[q] = t > str - .07f && t < sp + .11f && !id.endsWith(q == 0 ? ".2" : ".1") ? 1 : 0;
                            Hand right = g.right.at(last ? at[i] : t, new Hand()), left = g.left != null ? g.left.at(last ? at[i] : t, new Hand()) : Swings.rest(x, false);
                            hands.fill(s.hands, x, armour, right, left);
                            if (last) break;
                        }
                        s.ribbons.clear();
                        for (int q = 0; q < 2; q++) slash.draw(s, x, m, g, q, at[i], 1, 1);
                        r.draw(s);
                        page.getGraphics().drawImage(read(w, h), i * w, row * h, null);
                    }
                    s.ribbons.clear();
                    row++;
                }
                ImageIO.write(page, "jpg", new File(a[1], "book/" + x.id + ".jpg"));
                System.out.println(x.id);
            }
            System.exit(0);
        }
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
                hands.time = i / (float) fps;
                hands.taut[0] = hands.taut[1] = Float.parseFloat(System.getProperty("taut", g == null ? "0" : "1"));
                hands.draw = Float.parseFloat(System.getProperty("draw", "0"));
                hands.arrow = hands.draw > 0;
                hands.fill(s.hands, com.hoard.rpg.Weapons.of(weapon), armour, right, left);
                r.draw(s);
                ImageIO.write(read(w, h), "jpg", new File(out, String.format("%04d.jpg", i)));
            }
            System.out.println(a[m] + " " + n);
        }
        System.exit(0);
    }

    /** The clouds go on moving, which does not count. */
    private static boolean other(int a, int b) {
        return Math.abs((a >> 16 & 255) - (b >> 16 & 255)) + Math.abs((a >> 8 & 255) - (b >> 8 & 255)) + Math.abs((a & 255) - (b & 255)) > 110;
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
