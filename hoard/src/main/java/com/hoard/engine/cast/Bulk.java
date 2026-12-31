package com.hoard.engine.cast;

import com.hoard.engine.model.Pose;

/** Something big enough to be walked into: the solid mass of it, box by box. */
public interface Bulk {
    /** Always the same names in the same order: head, neck1, neck2, chest, belly, haunches, tail1, tail2, tail3, forefootL, forefootR, hindfootL, hindfootR. */
    String[] bulks();

    /** For whoever has no picture of it. Each box is x0 y0 z0 x1 y1 z1 in blocks in its own space: x to its right, y up, z behind it. */
    float[][] bulk(Motion m, float[][] out);

    /** From the pose that has been drawn, so that what stops us is what we see. */
    float[][] bulk(Pose p, float[][] out);
}
