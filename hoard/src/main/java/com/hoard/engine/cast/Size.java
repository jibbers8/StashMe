package com.hoard.engine.cast;

import com.hoard.engine.M4;
import com.hoard.engine.model.Pose;

import java.util.ArrayList;
import java.util.List;

/** How much room a creature takes, in blocks, and the boxes on its bones that can be hit. */
public final class Size {
    public static final Size PERSON = new Size(.7, 1.85, 1.65);

    public final float width, height, eyes;
    public final List<Part> parts = new ArrayList<Part>();

    /** One box on one bone, in that bone's own pixels, and how much a blow there counts for. */
    public static final class Part {
        public final String bone;
        public final float x0, y0, z0, x1, y1, z1, harm;

        Part(String bone, double x0, double y0, double z0, double x1, double y1, double z1, double harm) {
            this.bone = bone;
            this.x0 = (float) x0;
            this.y0 = (float) y0;
            this.z0 = (float) z0;
            this.x1 = (float) x1;
            this.y1 = (float) y1;
            this.z1 = (float) z1;
            this.harm = (float) harm;
        }
    }

    public Size(double width, double height, double eyes) {
        this.width = (float) width;
        this.height = (float) height;
        this.eyes = (float) eyes;
    }

    /** From one corner, so big, as boxes are given to a model. harm: 1 for the body, more where it is soft, less where it is armoured. */
    public Size part(String bone, double x, double y, double z, double w, double h, double d, double harm) {
        parts.add(new Part(bone, x, y, z, x + w, y + h, z + d, harm));
        return this;
    }

    /**
     * Which part a straight line meets first. From and to are in blocks in the model's own space (north is its front); give is how much bigger
     * to take every box, in blocks. how[0] becomes how far along, 0 to 1.
     */
    public Part hit(Pose pose, float[] from, float[] to, float give, float[] how) {
        Part best = null;
        float nearest = 1.0001f, g = give * pose.model.grain;
        float[] inverse = new float[16], a = new float[3], b = new float[3];
        for (Part p : parts) {
            if (!pose.model.has(p.bone) || !M4.invert(pose.at[pose.model.get(p.bone).index], inverse)) continue;
            float k = pose.model.grain;
            M4.point(inverse, from[0] * k, from[1] * k, from[2] * k, a);
            M4.point(inverse, to[0] * k, to[1] * k, to[2] * k, b);
            float in = 0, out = 1;
            float[] low = {p.x0 - g, p.y0 - g, p.z0 - g}, high = {p.x1 + g, p.y1 + g, p.z1 + g};
            for (int i = 0; i < 3 && in <= out; i++) {
                float d = b[i] - a[i];
                if (Math.abs(d) < 1e-6f) {
                    if (a[i] < low[i] || a[i] > high[i]) in = 2;
                    continue;
                }
                float s = (low[i] - a[i]) / d, t = (high[i] - a[i]) / d;
                in = Math.max(in, Math.min(s, t));
                out = Math.min(out, Math.max(s, t));
            }
            if (in <= out && in < nearest) {
                nearest = in;
                best = p;
            }
        }
        if (how != null) how[0] = nearest;
        return best;
    }
}
