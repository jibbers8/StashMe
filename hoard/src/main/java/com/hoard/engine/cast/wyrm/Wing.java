package com.hoard.engine.cast.wyrm;

import com.hoard.engine.model.Model;
import com.hoard.engine.model.Paint;

/**
 * One wing: an arm, a forearm, long fingers that open like a fan, and skin between them. All of it lies in one plane that is bent a little
 * at the elbow and the wrist, so the skin can never pass through itself: the fingers keep their order from the leading edge back.
 */
final class Wing {
    /** Colours one pixel of the skin: which bay (0 is the foremost; the one against the body is -1), 0 to 1 across it and out along it. */
    interface Skin {
        int at(int bay, double across, double along, int u, int v);
    }

    /** 1 for the right, -1 for the left. */
    final int side;
    final Model.Bone arm, fore;
    final Model.Bone[] near, far;
    /** Two bones with nothing on them that hold the skin between the last finger and the body. */
    final Model.Bone web, hem;
    final Model.Bone body, hips;
    final float a, b;
    final float[] c, d;
    /** Degrees in the plane of the wing, ahead of straight out: opened, and folded. */
    final float[] opened, folded;
    /** How far the arm is raised and swept when folded, on top of the strings. */
    float foldLift = 72, foldSweep = 0;
    /** How far the ends of the folded fingers are tipped up behind. */
    float foldRise = 0;
    /** How far the loose skin between the last finger and the flank hangs down when it is folded, as a share of that finger. */
    float drape = .34f;
    /** More than 0 if it is walked on: how far its wrist is above the ground then. */
    float knuckle;
    /** Where the skin is sewn to the flank: x y z on the chest, then on the hips. */
    final float[] seam = new float[6];

    /** opened and folded: arm, forearm, then each finger. */
    Wing(int side, Model.Bone body, Model.Bone hips, double x, double y, double z, double a, double b, double[] near, double[] far, double[] opened, double[] folded) {
        this("", side, body, hips, x, y, z, a, b, near, far, opened, folded);
    }

    /** For more than two of them: this goes before the L or the R in the names of its bones. */
    Wing(String which, int side, Model.Bone body, Model.Bone hips, double x, double y, double z, double a, double b, double[] near, double[] far, double[] opened, double[] folded) {
        String s = which + (side < 0 ? "L" : "R");
        this.side = side;
        this.body = body;
        this.hips = hips;
        this.a = (float) a;
        this.b = (float) b;
        arm = body.bone("wing" + s, x * side, y, z);
        fore = arm.bone("elbow" + s, a * side, 0, 0);
        int n = near.length;
        this.near = new Model.Bone[n];
        this.far = new Model.Bone[n];
        c = new float[n];
        d = new float[n];
        for (int i = 0; i < n; i++) {
            this.near[i] = fore.bone("finger" + (i + 1) + s, b * side, 0, 0);
            this.far[i] = this.near[i].bone("tip" + (i + 1) + s, near[i] * side, 0, 0);
            c[i] = (float) near[i];
            d[i] = (float) far[i];
        }
        web = fore.bone("web" + s, 0, 0, 0);
        hem = fore.bone("hem" + s, 0, 0, 0);
        this.opened = new float[n + 2];
        this.folded = new float[n + 2];
        for (int i = 0; i < n + 2; i++) {
            this.opened[i] = (float) opened[i];
            this.folded[i] = (float) folded[i];
        }
    }

    Wing seam(double bodyX, double bodyY, double bodyZ, double hipX, double hipY, double hipZ) {
        seam[0] = (float) bodyX * side;
        seam[1] = (float) bodyY;
        seam[2] = (float) bodyZ;
        seam[3] = (float) hipX * side;
        seam[4] = (float) hipY;
        seam[5] = (float) hipZ;
        return this;
    }

    /** One piece of the skin: across and down it, from the middle of the pixel, whatever size pixels are. */
    private interface Piece {
        int at(double u, double v, double w, double h);
    }

    private static Paint sewn(Piece p) {
        return new Paint() {
            @Override
            public int at(int f, int x, int y, int z, int u, int v, int w, int h) {
                return p.at(u + .5, v + .5, w, h);
            }

            @Override
            public int close(int q, int f, int x, int y, int z, int u, int v, int w, int h) {
                double k = 1.0 / q;
                return p.at((u + .5) * k, (v + .5) * k, w * k, h * k);
            }
        };
    }

    /** Sews the skin on. */
    Wing skin(Model m, Skin skin) {
        int n = near.length;
        for (int i = 0; i + 1 < n; i++) {
            double open = Math.toRadians(opened[i + 2] - opened[i + 3]);
            int mid = Math.max(2, (int) Math.round((c[i] + c[i + 1]) / 2 * open)), end = Math.max(3, (int) Math.round((c[i] + d[i] + c[i + 1] + d[i + 1]) / 2 * open));
            final int bay = i;
            final float whole = (c[i] + d[i] + c[i + 1] + d[i + 1]) / 2, inner = (c[i] + c[i + 1]) / 2 / whole;
            // The bay comes to a point at the wrist, so only half of this picture is ever seen: the half below the slope from top left to bottom right.
            m.sheet(mid, Math.round(inner * whole), sewn((u, v, w, h) -> {
                        double down = Math.min(1, (v + .5) / h), over = Math.min(1, u / w / down);
                        return skin.at(bay, over, down * inner, (int) u, (int) v);
                    }),
                    near[i], 0, 0, 0, far[i], 0, 0, 0, far[i + 1], 0, 0, 0, near[i + 1], 0, 0, 0);
            m.sheet((mid + end) / 2, Math.round((1 - inner) * whole), sewn((u, v, w, h) -> skin.at(bay, u / w, inner + (1 - inner) * v / h, (int) u, (int) v + Math.round(inner * whole))),
                    far[i], 0, 0, 0, far[i], d[i] * side, 0, 0, far[i + 1], d[i + 1] * side, 0, 0, far[i + 1], 0, 0, 0);
        }
        // From the last finger in to the body: two bones float between them and keep it slack.
        int l = n - 1;
        int wide = Math.max(3, Math.round(b * .7f)), in = Math.max(3, Math.round(a * .8f)), tall = Math.max(3, Math.round(c[l])), low = Math.max(3, Math.round(d[l]));
        m.sheet(wide, tall, sewn((u, v, w, h) -> skin.at(-1, u / w * .5, v / h * c[l] / (c[l] + d[l]), (int) u, (int) v)),
                near[l], 0, 0, 0, far[l], 0, 0, 0, web, 0, 0, 0, fore, 0, 0, 0);
        m.sheet(wide, low, sewn((u, v, w, h) -> skin.at(-1, u / w * .5, (c[l] + v / h * d[l]) / (c[l] + d[l]), (int) u, (int) v + tall)),
                far[l], 0, 0, 0, far[l], d[l] * side, 0, 0, hem, 0, 0, 0, web, 0, 0, 0);
        m.sheet(in, tall, sewn((u, v, w, h) -> skin.at(-1, .5 + u / w * .5, v / h * c[l] / (c[l] + d[l]), (int) u + wide, (int) v)),
                fore, 0, 0, 0, web, 0, 0, 0, body, seam[0], seam[1], seam[2], arm, 0, 0, 0);
        m.sheet(in, low, sewn((u, v, w, h) -> skin.at(-1, .5 + u / w * .5, (c[l] + v / h * d[l]) / (c[l] + d[l]), (int) u + wide, (int) v + tall)),
                web, 0, 0, 0, hem, 0, 0, 0, hips, seam[3], seam[4], seam[5], body, seam[0], seam[1], seam[2]);
        return this;
    }
}
