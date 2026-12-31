package com.hoard.engine.model;

import com.hoard.engine.M4;

/** How a model is standing at one moment. Set the turns and shifts, call {@link #settle()}, then ask where things are. */
public final class Pose {
    public final Model model;
    /** Nine for each bone, on top of how it hangs at rest: turned x y z in radians, moved x y z in pixels, and grown x y z. */
    public final float[] set;
    /** Each bone's place in the model's own space, in pixels, once settled. */
    public final float[][] at;
    /** How brightly whatever shines by itself is shining: 1 as painted, 0 gone out. */
    public float shine = 1;
    /** How much gold there is in its cracks: 0 none, 1 all of it. See {@link Paint#SEAM}. */
    public float seam;
    private final float[] spare = new float[16];

    public Pose(Model model) {
        this.model = model;
        set = new float[model.bones.size() * 9];
        at = new float[model.bones.size()][16];
        clear();
        settle();
    }

    public Pose clear() {
        for (int i = 0; i < set.length; i++) set[i] = i % 9 < 6 ? 0 : 1;
        shine = 1;
        seam = 0;
        return this;
    }

    /** Adds a turn, in degrees. */
    public Pose turn(String bone, double x, double y, double z) {
        int i = model.get(bone).index * 9;
        set[i] += (float) Math.toRadians(x);
        set[i + 1] += (float) Math.toRadians(y);
        set[i + 2] += (float) Math.toRadians(z);
        return this;
    }

    /** Adds a shift, in pixels, in the space of what it hangs from. */
    public Pose move(String bone, double x, double y, double z) {
        int i = model.get(bone).index * 9 + 3;
        set[i] += (float) x;
        set[i + 1] += (float) y;
        set[i + 2] += (float) z;
        return this;
    }

    public Pose grow(String bone, double x, double y, double z) {
        int i = model.get(bone).index * 9 + 6;
        set[i] *= (float) x;
        set[i + 1] *= (float) y;
        set[i + 2] *= (float) z;
        return this;
    }

    /** Part of the way from this to that. */
    public Pose towards(Pose to, float much) {
        for (int i = 0; i < set.length; i++) set[i] += (to.set[i] - set[i]) * much;
        return this;
    }

    public Pose copy(Pose from) {
        System.arraycopy(from.set, 0, set, 0, set.length);
        return this;
    }

    public Pose settle() {
        for (int i = 0; i < at.length; i++) settle(i);
        return this;
    }

    /** Draws nothing of this bone or of what hangs from it, until it is settled again. */
    public void hide(int bone) {
        for (int i = bone; i < at.length; i++) {
            Model.Bone b = model.bones.get(i);
            while (b != null && b.index != bone) b = b.parent;
            if (b != null) java.util.Arrays.fill(at[i], 0);
        }
    }

    /** Only this bone; what it hangs from must be settled already. */
    public void settle(int bone) {
        Model.Bone b = model.bones.get(bone);
        float[] m = at[bone];
        if (b.parent == null) M4.identity(m);
        else System.arraycopy(at[b.parent.index], 0, m, 0, 16);
        int i = bone * 9;
        M4.move(m, b.x + set[i + 3], b.y + set[i + 4], b.z + set[i + 5]);
        M4.turn(m, 2, b.rz + set[i + 2]);
        M4.turn(m, 1, b.ry + set[i + 1]);
        M4.turn(m, 0, b.rx + set[i]);
        if (set[i + 6] != 1 || set[i + 7] != 1 || set[i + 8] != 1) M4.scale(m, set[i + 6], set[i + 7], set[i + 8]);
    }

    /** Where one of the model's marks is, in blocks, in the model's space, or null if it has none of that name. */
    public float[] mark(String name) {
        float[] k = model.marks.get(name);
        if (k == null) return null;
        float[] p = M4.point(at[(int) k[0]], k[1], k[2], k[3], new float[3]);
        for (int i = 0; i < 3; i++) p[i] /= model.grain;
        return p;
    }

    /** Where a point in a bone's space is, in blocks, in the model's space. */
    public float[] point(String bone, double x, double y, double z) {
        float[] p = M4.point(at[model.get(bone).index], (float) x, (float) y, (float) z, new float[3]);
        for (int i = 0; i < 3; i++) p[i] /= model.grain;
        return p;
    }
}
