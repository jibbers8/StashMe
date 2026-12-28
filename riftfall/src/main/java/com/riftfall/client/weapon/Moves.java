package com.riftfall.client.weapon;

import com.riftfall.Riftfall;
import com.riftfall.core.WeaponType;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.client.resources.IResourceManagerReloadListener;
import net.minecraft.util.ResourceLocation;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** The animations, read from assets/riftfall/poses.txt, which explains its own format. F3+T reloads it. */
final class Moves implements IResourceManagerReloadListener {
    private static final ResourceLocation FILE = new ResourceLocation(Riftfall.ID, "poses.txt");

    /** Poses at given ticks of a move played at its natural speed. */
    static final class Track {
        final float[] at;
        final char[] ease;
        final Pose[] pose;

        Track(float[] at, char[] ease, Pose[] pose) {
            this.at = at;
            this.ease = ease;
            this.pose = pose;
        }

        float end() {
            return at[at.length - 1];
        }

        /** from is wherever the hands were when the move began. */
        void sample(float t, Pose from, Pose out) {
            if (t >= end()) {
                out.set(pose[pose.length - 1]);
                return;
            }
            int i = 0;
            while (t >= at[i]) i++;
            float t0 = i == 0 ? 0 : at[i - 1], f = Math.max(0, (t - t0) / Math.max(.01f, at[i] - t0));
            switch (ease[i]) {
                case 'q': f = f * f; break;
                case 'd': f = 1 - (1 - f) * (1 - f); break;
                case 'l': break;
                default: f = f * f * (3 - 2 * f);
            }
            out.blend(i == 0 ? from : pose[i - 1], pose[i], f);
        }
    }

    private static final Pose NOWHERE = new Pose();
    private static final Map<String, Track> ALL = new HashMap<String, Track>();

    static {
        NOWHERE.v[0] = .45f;
        NOWHERE.v[1] = -.5f;
        NOWHERE.v[2] = -.8f;
        NOWHERE.v[4] = 60;
    }

    /** Null when there is no such move. */
    static Track track(WeaponType t, String name) {
        return ALL.get(t.name() + " " + name);
    }

    /** What a skill does to any weapon. */
    static Track skill(String name) {
        return ALL.get("SKILL " + name);
    }

    static Pose rest(WeaponType t, String name, String otherwise) {
        Track k = track(t, name);
        if (k == null && otherwise != null) k = track(t, otherwise);
        return k == null ? NOWHERE : k.pose[0];
    }

    @Override
    public void onResourceManagerReload(IResourceManager m) {
        Mesh.forget();
        try {
            read(new BufferedReader(new InputStreamReader(m.getResource(FILE).getInputStream(), "UTF-8")));
        } catch (IOException e) {
            Riftfall.LOG.error("Could not read the weapon animations", e);
        }
    }

    static void register() {
        ((net.minecraft.client.resources.IReloadableResourceManager) Minecraft.getMinecraft().getResourceManager()).registerReloadListener(new Moves());
    }

    static void read(BufferedReader in) throws IOException {
        ALL.clear();
        try {
            for (String line; (line = in.readLine()) != null; ) {
                int hash = line.indexOf('#'), bar = line.indexOf('|');
                if (hash >= 0 || bar < 0) continue;
                String name = line.substring(0, bar).trim().replaceAll("\\s+", " ");
                try {
                    ALL.put(name, parse(line.substring(bar + 1)));
                } catch (RuntimeException e) {
                    Riftfall.LOG.warn("Skipping the weapon animation " + name + ": " + e);
                }
            }
        } finally {
            in.close();
        }
    }

    private static Track parse(String s) {
        List<Pose> poses = new ArrayList<Pose>();
        String[] keys = s.split(";");
        float[] at = new float[keys.length];
        char[] ease = new char[keys.length];
        for (int i = 0; i < keys.length; i++) {
            String[] n = keys[i].trim().split("\\s+");
            char c = n[0].charAt(n[0].length() - 1);
            boolean tagged = Character.isLetter(c);
            ease[i] = tagged ? c : 's';
            at[i] = Float.parseFloat(tagged ? n[0].substring(0, n[0].length() - 1) : n[0]);
            Pose p = new Pose();
            for (int k = 0; k + 1 < n.length; k++) p.v[k] = Float.parseFloat(n[k + 1]);
            poses.add(p);
        }
        return new Track(at, ease, poses.toArray(new Pose[0]));
    }
}
