package com.hoard.engine.cast;

import com.hoard.engine.model.Pose;

/**
 * Something big enough that one cannot walk through it: where the solid of it is at any moment of anything it does. There is nothing of the
 * screen in this, so the server asks it the same question as we do and gets the same answer.
 */
public interface Bulk {
    /** What each box is, always the same and in the same order: head, neck1, neck2, chest, belly, haunches, tail1, and so on, forefootL, forefootR, hindfootL, hindfootR. One that is all snake has back1, back2 and so on instead of belly, haunches and tail. */
    String[] bulks();

    /**
     * The boxes, each x0 y0 z0 x1 y1 z1 in blocks in its own space, as {@link Part#touch} has it: x to its right, y up from its feet, z behind it.
     * Works out for itself how it stands from the motion, which must be kept from one moment to the next, as for {@link Role#pose}. Pass the same
     * array again and nothing is made. Whoever asks from another thread needs a role of his own to ask.
     */
    float[][] bulk(Motion m, float[][] out);

    /** The same for a pose that has been worked out already. */
    float[][] bulk(Pose p, float[][] out);
}
