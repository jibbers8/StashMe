package com.hoard.engine.model;

/** Chooses the colour of one pixel on the outside of a box. */
public interface Paint {
    int UP = 0, DOWN = 1, NORTH = 2, SOUTH = 3, WEST = 4, EAST = 5;
    /** Nothing there at all. */
    int HOLE = 0;

    /**
     * @param face which side of the box: UP, DOWN, NORTH (-z, the front of anything that faces us), SOUTH, WEST (-x), EAST
     * @param x    where, in pixels in the bone's own space, so that a pattern can run on from one box to the next
     * @param u    pixels from the left edge of this face as it is looked at
     * @param v    pixels from its top edge
     * @param w    how wide this face is
     * @param h    how high
     * @return 0xAARRGGBB. Alpha 255 is lit like anything else; 1 to 254 shines by itself, more the higher it is; 0 is a hole
     */
    int at(int face, int x, int y, int z, int u, int v, int w, int h);
}
