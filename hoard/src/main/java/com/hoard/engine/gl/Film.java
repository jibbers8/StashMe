package com.hoard.engine.gl;

import com.hoard.engine.cast.Act;
import com.hoard.engine.cast.Motion;
import com.hoard.engine.cast.Role;
import com.hoard.engine.land.LandFile;
import com.hoard.engine.land.Vox;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Pose;

import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.lang.reflect.Field;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import javax.imageio.ImageIO;

/**
 * The commands of the {@link Viewer}. Films go next to the pictures, in ../drive/films, where the strip and flicker tools look.
 */
final class Film {
    /** A role being played: who, where, and what they are up to. */
    private static final class Player {
        Role role;
        final Motion m = new Motion();
        Stage.Actor a;
        String repeat;
        boolean moves;
    }

    private final int w, h;
    private final LandFile land;
    private final File out;
    private final Renderer r;
    private final Stage s = new Stage();
    private final List<Player> players = new ArrayList<Player>();
    private final List<Stage.Actor> still = new ArrayList<Stage.Actor>();
    /** Where the eye will be at the end of the next film, and what else changes over it. */
    private double[] go;
    private final List<Object[]> over = new ArrayList<Object[]>();

    Film(LandFile land, File out, int w, int h) {
        this.land = land;
        this.out = out;
        this.w = w;
        this.h = h;
        out.mkdirs();
        r = new Renderer(land);
        s.quality.all(2);
        s.width = w;
        s.height = h;
    }

    void burn(com.hoard.engine.land.Places places) {
        r.burn(places);
    }

    private static float f(String s) {
        return Float.parseFloat(s);
    }

    /** x y z from here on in the line; y below 0 is that far above the ground. */
    private double[] at(String[] c, int i) {
        double x = Double.parseDouble(c[i]), y = Double.parseDouble(c[i + 1]), z = Double.parseDouble(c[i + 2]);
        return new double[]{x, y < 0 || c[i + 1].equals("-0") ? ground(x, z) - y : y, z};
    }

    private double ground(double x, double z) {
        int y = 255;
        while (y > 0 && (!Vox.of(land.cell((int) x, y, (int) z)).solid || Vox.of(land.cell((int) x, y, (int) z)).look == Vox.Look.LEAF)) y--;
        return y + 1;
    }

    void run(String[] c) throws Exception {
        switch (c[0]) {
            // cam x y z yaw pitch [fov]: y below 0 is that far above the ground
            case "cam": {
                double[] p = at(c, 1);
                s.x = p[0];
                s.y = p[1];
                s.z = p[2];
                s.yaw = f(c[4]);
                s.pitch = f(c[5]);
                s.fov = c.length > 6 ? f(c[6]) : 70;
                break;
            }
            // go x y z yaw pitch [fov]: where the next film ends up
            case "go": {
                double[] p = at(c, 1);
                go = new double[]{p[0], p[1], p[2], f(c[4]), f(c[5]), c.length > 6 ? f(c[6]) : s.fov};
                break;
            }
            // set name value: any number or switch on the Stage, such as hurt, springFar, rich. quality name value: the same for its Quality
            case "set": set(s, c[1], c[2]); break;
            case "quality": set(s.quality, c[1], c[2]); break;
            // over name from to: changes evenly during the next film
            case "over": over.add(new Object[]{c[1], f(c[2]), f(c[3])}); break;
            // mood shaft|shadow|gust|mist|window and its numbers: see Stage.Mood. Stays until "mood none"
            case "mood": {
                if (c[1].equals("none")) s.mood.clear();
                else if (c[1].equals("shaft")) s.mood.shaft(f(c[2]), at(c, 2)[1], f(c[4]), f(c[5]), f(c[6]));
                else if (c[1].equals("shadow")) s.mood.shadow(f(c[2]), f(c[3]), f(c[4]), f(c[5]));
                else if (c[1].equals("gust")) s.mood.gust(f(c[2]), f(c[3]), f(c[4]), f(c[5]), f(c[6]));
                else if (c[1].equals("night")) s.mood.night(f(c[2]));
                else if (c[1].equals("star")) s.mood.star(f(c[2]), f(c[3]), f(c[4]));
                else if (c[1].equals("mist")) s.mood.mist(f(c[2]), at(c, 2)[1], f(c[4]), f(c[5]), f(c[6]), f(c[7]));
                else s.mood.window(f(c[2]), f(c[3]), f(c[4]), f(c[5]));
                break;
            }
            case "drift": driftX = f(c[1]); driftZ = f(c[2]); break;
            case "level": s.quality = c[1].equals("bare") ? new Quality().all(0).bare() : new Quality().all(Integer.parseInt(c[1])); break;
            // timed what: how long three pictures of this place take, one after another
            case "timed": {
                play(0);
                ready();
                r.draw(s);
                org.lwjgl.opengl.GL11.glFinish();
                long t = System.nanoTime();
                for (int i = 0; i < 3; i++) r.draw(s);
                org.lwjgl.opengl.GL11.glFinish();
                System.out.println("timed " + c[1] + " " + (System.nanoTime() - t) / 3000000 + " ms, " + r.count());
                break;
            }
            case "far": s.quality.far = f(c[1]); break;
            case "rich": s.rich = c[1].equals("1"); break;
            case "time": s.time = f(c[1]); break;
            case "spring":
                s.springX = f(c[1]);
                s.springZ = f(c[2]);
                s.springFar = f(c[3]);
                break;
            // lamp x y z red green blue reach
            // ring x z how long ago how hard
            case "ring": s.rings.add(new Stage.Ring(f(c[1]), f(c[2]), s.time - f(c[3]), f(c[4]))); break;
            case "lamp": {
                double[] p = at(c, 1);
                s.lamps.add(new Stage.Lamp(p[0], p[1], p[2], f(c[4]), f(c[5]), f(c[6]), f(c[7])));
                break;
            }
            // mote picture x y z size turn red green blue alpha glow; mark the same
            case "mote": {
                double[] p = at(c, 2);
                s.motes.add(new Stage.Mote(c[1], p[0], p[1], p[2], f(c[5]), f(c[6]), f(c[7]), f(c[8]), f(c[9]), f(c[10]), f(c[11])));
                break;
            }
            case "mark": {
                double[] p = at(c, 2);
                s.marks.add(new Stage.Mark(c[1], p[0], p[1], p[2], f(c[5]), f(c[6]), f(c[7]), f(c[8]), f(c[9]), f(c[10]), f(c[11])));
                break;
            }
            // chip x y z size yaw pitch roll red green blue glow
            case "chip": {
                double[] p = at(c, 1);
                s.chips.add(new Stage.Chip(p[0], p[1], p[2], f(c[4]), f(c[5]), f(c[6]), f(c[7]), f(c[8]), f(c[9]), f(c[10]), f(c[11])));
                break;
            }
            // ribbon picture|- width red green blue glow x y z x y z ...
            case "ribbon": {
                int n = (c.length - 7) / 3;
                double[] at = new double[n * 3];
                float[] width = new float[n], alpha = new float[n];
                for (int i = 0; i < n; i++) {
                    System.arraycopy(at(c, 7 + i * 3), 0, at, i * 3, 3);
                    width[i] = f(c[2]);
                    alpha[i] = (i + 1) / (float) n;
                }
                Stage.Ribbon b = new Stage.Ribbon(at, width, alpha, f(c[3]), f(c[4]), f(c[5]), f(c[6]));
                b.picture = c[1].equals("-") ? null : c[1];
                s.ribbons.add(b);
                break;
            }
            // burst x y z [many]: some of everything, to see that it all works
            case "burst": burst(at(c, 1), c.length > 4 ? Integer.parseInt(c[4]) : 60); break;
            case "clear": s.clear(); s.rings.clear(); players.clear(); still.clear(); break;
            // model a.b.Class x y z yaw [scale]: calls its public static Model model(), or takes a Role's
            case "model": {
                double[] p = at(c, 2);
                Stage.Actor a = new Stage.Actor(new Pose(model(c[1]))).at(p[0], p[1], p[2], f(c[5]));
                if (c.length > 6) a.scale = f(c[6]);
                still.add(a);
                break;
            }
            // hold a.b.Class x y z yaw: in our own hands
            case "hold": s.hands.add(new Stage.Actor(new Pose(model(c[1]))).at(f(c[2]), f(c[3]), f(c[4]), f(c[5]))); break;
            // role a.b.Class x y z yaw [scale]: somebody who moves. Then motion and act say how
            case "role": {
                double[] p = at(c, 2);
                Player y = new Player();
                y.role = role(c[1]);
                y.a = new Stage.Actor(new Pose(y.role.model())).at(p[0], p[1], p[2], f(c[5]));
                if (c.length > 6) y.a.scale = f(c[6]);
                y.m.seed = players.size() * 7919 + 17;
                players.add(y);
                break;
            }
            // motion name value: any number of the last role's Motion (forward, turning, alert, dead, extra...)
            case "motion": set(last().m, c[1], c[2]); break;
            // moves 1: the last role really gets somewhere instead of walking on the spot
            case "moves": last().moves = c[1].equals("1"); break;
            // act name [seconds in] [again]: the last role does this
            case "act": {
                Player y = last();
                y.m.act = act(y.role, c[1]);
                y.m.actTime = c.length > 2 ? f(c[2]) : 0;
                y.repeat = c.length > 3 ? c[1] : null;
                break;
            }
            // shot name: waits until everything that can be seen has been made
            case "shot": {
                play(0);
                ready();
                r.settle();
                long t = System.nanoTime();
                r.draw(s);
                GL11.glFinish();
                t = (System.nanoTime() - t) / 1000000;
                ImageIO.write(read(w, h), "png", new File(out, c[1] + ".png"));
                System.out.println("shot " + c[1] + " " + t + " ms " + r.count());
                break;
            }
            // cost: what each part of the picture from here takes, at each level and in the plain look
            case "cost": {
                Quality was = s.quality;
                boolean rich = s.rich;
                play(0);
                for (int i = 0; i < 4; i++) {
                    s.rich = i < 3;
                    s.quality = new Quality().all(Math.min(i, 2));
                    ready();
                    r.draw(s);
                    Target.passes = 0;
                    r.draw(s);
                    int still = Target.passes;
                    r.settle();
                    r.cost = new StringBuilder();
                    Target.passes = 0;
                    r.draw(s);
                    System.out.println((i == 3 ? "plain" : "fine " + i) + ": " + still + " passes standing still, " + Target.passes + " when all shadows are made again; " + r.count());
                    System.out.print(r.cost);
                    r.cost = null;
                }
                s.rich = rich;
                s.quality = was;
                break;
            }
            // film name frames fps [every]
            case "film": film(c[1], Integer.parseInt(c[2]), c.length > 3 ? f(c[3]) : 30, c.length > 4 ? Integer.parseInt(c[4]) : 1); break;
            // turntable a.b.Class shot [act seconds]: six sides of it in one picture, standing on the ground in front of the eye
            case "turntable": turntable(c); break;
            // acts a.b.Class shot act [many]: one move from drawing back to recovered, in one picture, seen from its front corner
            case "acts": acts(c); break;
            default: System.out.println("what is " + c[0]);
        }
    }

    private Player last() {
        if (players.isEmpty()) throw new IllegalStateException("there is no role yet");
        return players.get(players.size() - 1);
    }

    private static void set(Object on, String name, String value) throws Exception {
        Field f = on.getClass().getField(name);
        if (f.getType() == boolean.class) f.setBoolean(on, value.equals("1") || value.equals("true"));
        else if (f.getType() == int.class) f.setInt(on, Integer.parseInt(value));
        else if (f.getType() == double.class) f.setDouble(on, Double.parseDouble(value));
        else f.setFloat(on, f(value));
    }

    /** A class, or @ and the name somebody goes by, with _ for a space: @goblin_cutter, @hero_plate_great. */
    private static Role role(String name) throws Exception {
        if (name.startsWith("@")) return com.hoard.engine.cast.Roster.role(name.substring(1).replace('_', ' '));
        java.lang.reflect.Constructor<?> k = Class.forName(name).getDeclaredConstructor();
        k.setAccessible(true);
        return (Role) k.newInstance();
    }

    private static Model model(String name) throws Exception {
        if (name.startsWith("@")) return role(name).model();
        Class<?> k = Class.forName(name);
        return Role.class.isAssignableFrom(k) ? role(name).model() : (Model) k.getMethod("model").invoke(null);
    }

    private static Act act(Role r, String name) {
        StringBuilder b = new StringBuilder();
        for (Act a : r.acts()) {
            if (a.name.equals(name)) return a;
            b.append(' ').append(a.name);
        }
        throw new IllegalArgumentException("it can only do" + b);
    }

    /** Everybody moves on by this much and gets on the stage. */
    /** How the gust and the shadow of the cloud go on, in blocks a second. */
    private double driftX, driftZ;

    private void play(float dt) {
        s.time += dt;
        s.mood.gustX += driftX * dt;
        s.mood.gustZ += driftZ * dt;
        s.mood.shadowX += driftX * dt;
        s.mood.shadowZ += driftZ * dt;
        s.actors.clear();
        s.actors.addAll(still);
        for (Player y : players) {
            Motion m = y.m;
            m.time += dt;
            m.walked += dt * (float) Math.hypot(m.forward, m.left);
            if (y.moves) {
                double t = Math.toRadians(y.a.yaw);
                y.a.x += dt * (-Math.sin(t) * m.forward + Math.cos(t) * m.left);
                y.a.z += dt * (Math.cos(t) * m.forward + Math.sin(t) * m.left);
                y.a.yaw += m.turning * dt;
            }
            if (m.dead >= 0) m.dead += dt;
            if (m.act != null) {
                m.actTime += dt;
                if (m.actTime > m.act.end) {
                    m.was = m.act;
                    m.wasTime = m.act.end;
                    m.wasLeft = 1;
                    m.act = y.repeat == null ? null : act(y.role, y.repeat);
                    m.actTime = 0;
                }
            }
            m.wasLeft = Math.max(0, m.wasLeft - dt * 6);
            y.role.pose(y.a.pose, m);
            s.actors.add(y.a);
        }
    }

    private void ready() throws InterruptedException {
        r.draw(s);
        for (int i = 0; i < 60000 && !r.ready(s); i++) Thread.sleep(5);
        System.out.println(r.landWork());
        r.settle();
        // Once for whether there is any water in view, and once with what that tells.
        for (int i = 0; i < 2; i++) {
            r.draw(s);
            GL11.glFinish();
        }
    }

    private void film(String name, int frames, float fps, int every) throws Exception {
        File d = new File(out, "../drive/films/" + name);
        d.mkdirs();
        for (File f : d.listFiles()) f.delete();
        double[] from = {s.x, s.y, s.z, s.yaw, s.pitch, s.fov};
        ready();
        long t = System.nanoTime();
        for (int i = 0; i < frames; i++) {
            double k = frames < 2 ? 0 : i / (double) (frames - 1);
            if (go != null) {
                s.x = from[0] + (go[0] - from[0]) * k;
                s.y = from[1] + (go[1] - from[1]) * k;
                s.z = from[2] + (go[2] - from[2]) * k;
                s.yaw = (float) (from[3] + (go[3] - from[3]) * k);
                s.pitch = (float) (from[4] + (go[4] - from[4]) * k);
                s.fov = (float) (from[5] + (go[5] - from[5]) * k);
            }
            for (Object[] o : over) set(s, (String) o[0], String.valueOf((Float) o[1] + ((Float) o[2] - (Float) o[1]) * k));
            play(i == 0 ? 0 : 1 / fps);
            // Slow as this machine is, the film shows what a quick one would: nothing half made.
            for (int j = 0; j < 400 && !r.ready(s); j++) Thread.sleep(5);
            r.draw(s);
            if (i % every == 0) ImageIO.write(read(w, h), "jpg", new File(d, String.format("%04d.jpg", i / every)));
        }
        System.out.println("film " + name + " " + frames + " frames, " + (System.nanoTime() - t) / 1000000 / Math.max(1, frames) + " ms each " + r.count());
        go = null;
        over.clear();
    }

    /** The corners of the space it fills, in blocks. */
    private static float[] size(Model m, Pose p) {
        m.done();
        float[] b = {1e9f, 1e9f, 1e9f, -1e9f, -1e9f, -1e9f}, t = new float[3];
        for (int i = 0; i < m.corners.length; i += 9) {
            com.hoard.engine.M4.point(p.at[(int) m.corners[i + 8]], m.corners[i], m.corners[i + 1], m.corners[i + 2], t);
            for (int k = 0; k < 3; k++) {
                b[k] = Math.min(b[k], t[k] / m.grain);
                b[k + 3] = Math.max(b[k + 3], t[k] / m.grain);
            }
        }
        return b;
    }

    /** Looks at something this big, close enough to fill the picture. */
    private void aim(double x, double y, double z, float[] b, double yaw, double pitch) {
        double up = (b[1] + b[4]) / 2, big = Math.max(b[4] - b[1], Math.max(b[3] - b[0], b[5] - b[2]) * .62) * .62;
        s.fov = 35;
        double far = big / Math.tan(Math.toRadians(17.5)) + Math.max(b[3] - b[0], b[5] - b[2]) * .3, t = Math.toRadians(yaw), q = Math.toRadians(pitch);
        s.x = x + Math.sin(t) * Math.cos(q) * far;
        s.y = Math.max(y + .3, y + up + Math.sin(q) * far);
        s.z = z - Math.cos(t) * Math.cos(q) * far;
        s.yaw = (float) yaw;
        s.pitch = (float) pitch;
    }

    private double[] eye() {
        return new double[]{s.x, s.y, s.z, s.yaw, s.pitch, s.fov};
    }

    private void eye(double[] e) {
        s.x = e[0];
        s.y = e[1];
        s.z = e[2];
        s.yaw = (float) e[3];
        s.pitch = (float) e[4];
        s.fov = (float) e[5];
        still.clear();
    }

    private Stage.Actor alone(String name) throws Exception {
        still.clear();
        players.clear();
        double t = Math.toRadians(s.yaw), x = s.x - Math.sin(t) * 4, z = s.z + Math.cos(t) * 4;
        Stage.Actor a = new Stage.Actor(new Pose(model(name))).at(x, ground(x, z), z, 0);
        still.add(a);
        return a;
    }

    private void turntable(String[] c) throws Exception {
        double[] eye = eye();
        Stage.Actor a = alone(c[1]);
        if (Role.class.isAssignableFrom(Class.forName(c[1]))) {
            Role y = role(c[1]);
            Motion m = new Motion();
            if (c.length > 4) {
                m.act = act(y, c[3]);
                m.actTime = f(c[4]);
            }
            y.pose(a.pose, m);
        }
        List<BufferedImage> l = new ArrayList<BufferedImage>();
        for (int i = 0; i < 6; i++) {
            // We look north, so the sun comes from the left: its side, front corner, front, back, from above, from below.
            a.yaw = new float[]{90, 35, 0, 180, 60, 60}[i];
            aim(a.x, a.y, a.z, size(a.pose.model, a.pose), 180, i == 4 ? 60 : i == 5 ? -8 : 8);
            l.add(one());
        }
        sheet(l, 3, c[2]);
        eye(eye);
    }

    private void acts(String[] c) throws Exception {
        double[] eye = eye();
        Stage.Actor a = alone(c[1]);
        Role y = role(c[1]);
        Act act = act(y, c[3]);
        int many = Math.max(2, c.length > 4 ? Integer.parseInt(c[4]) : 12);
        a.yaw = 50;
        Motion m = new Motion();
        y.pose(a.pose, m);
        float[] b = size(a.pose.model, a.pose);
        m.act = act;
        for (int i = 0; i < many; i++) {
            m.actTime = m.time = act.end * i / (many - 1);
            y.pose(a.pose, m);
            float[] n = size(a.pose.model, a.pose);
            for (int k = 0; k < 3; k++) {
                b[k] = Math.min(b[k], n[k]);
                b[k + 3] = Math.max(b[k + 3], n[k + 3]);
            }
        }
        aim(a.x, a.y, a.z, b, 180, 8);
        List<BufferedImage> l = new ArrayList<BufferedImage>();
        for (int i = 0; i < many; i++) {
            m.actTime = m.time = act.end * i / (many - 1);
            y.pose(a.pose, m);
            BufferedImage p = one();
            Graphics2D g = p.createGraphics();
            g.setFont(g.getFont().deriveFont(40f));
            g.drawString(String.format("%.2f %s", m.actTime, m.actTime < act.strike ? "back" : m.actTime < act.spent ? "HURTS" : "recovering"), 24, 50);
            g.dispose();
            l.add(p);
        }
        sheet(l, 4, c[2]);
        eye(eye);
    }

    private BufferedImage one() throws Exception {
        play(0);
        ready();
        r.draw(s);
        return read(w, h);
    }

    private void sheet(List<BufferedImage> l, int across, String name) throws Exception {
        int tw = 1920 / across, th = tw * h / w;
        BufferedImage i = new BufferedImage(across * tw, (l.size() + across - 1) / across * th, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = i.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        for (int k = 0; k < l.size(); k++) g.drawImage(l.get(k), k % across * tw, k / across * th, tw, th, null);
        g.dispose();
        ImageIO.write(i, "png", new File(out, name + ".png"));
        System.out.println("sheet " + new File(out, name + ".png").getPath());
    }

    private void burst(double[] p, int many) {
        Random q = new Random(5);
        String[] pictures = {"spark", "ember", "smoke", "leaf", "star", "glow"};
        for (int i = 0; i < many; i++) {
            double x = p[0] + q.nextGaussian() * 1.2, y = p[1] + .3 + Math.abs(q.nextGaussian()) * 1.4, z = p[2] + q.nextGaussian() * 1.2;
            String n = pictures[i % pictures.length];
            boolean smoke = n.equals("smoke"), leaf = n.equals("leaf");
            s.motes.add(new Stage.Mote(n, x, y, z, smoke ? .9f : leaf ? .22f : .15f + q.nextFloat() * .15f, smoke ? 0 : q.nextInt(360), smoke ? .45f : 1, smoke ? .42f : leaf ? .55f : .6f, smoke ? .45f : .2f,
                    smoke ? .6f : 1, smoke || leaf ? 0 : 2));
            float g = .3f + q.nextFloat() * .3f;
            s.chips.add(new Stage.Chip(p[0] + q.nextGaussian(), p[1] + .1 + Math.abs(q.nextGaussian()), p[2] + q.nextGaussian(), (1 + q.nextInt(4)) / 16f, q.nextInt(360), q.nextInt(360), 0, g * 1.2f, g, g * .8f, 0));
        }
        s.marks.add(new Stage.Mark("scorch", p[0], p[1], p[2], 4, 20, .08f, .06f, .06f, .9f, 0));
        s.marks.add(new Stage.Mark("circle", p[0], p[1], p[2], 6, s.time * 10, .4f, .8f, 1, .9f, 2));
        double[] at = new double[36];
        float[] width = new float[12], alpha = new float[12];
        for (int i = 0; i < 12; i++) {
            double t = i / 11. * 2.6;
            at[i * 3] = p[0] + Math.cos(t) * 2;
            at[i * 3 + 1] = p[1] + 1 + t * .4;
            at[i * 3 + 2] = p[2] + Math.sin(t) * 2;
            width[i] = .6f * i / 11;
            alpha[i] = i / 11f;
        }
        s.ribbons.add(new Stage.Ribbon(at, width, alpha, 1, .8f, .5f, 1.5f));
        s.lamps.add(new Stage.Lamp(p[0], p[1] + 1.2, p[2], 2, 1, .4f, 9));
    }

    private static BufferedImage read(int w, int h) {
        ByteBuffer b = BufferUtils.createByteBuffer(w * h * 4);
        GL11.glPixelStorei(GL11.GL_PACK_ALIGNMENT, 1);
        GL11.glReadPixels(0, 0, w, h, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, b);
        int[] row = new int[w];
        BufferedImage i = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int k = (x + (h - 1 - y) * w) * 4;
                row[x] = (b.get(k) & 255) << 16 | (b.get(k + 1) & 255) << 8 | b.get(k + 2) & 255;
            }
            i.setRGB(0, y, w, 1, row, 0, w);
        }
        return i;
    }
}
