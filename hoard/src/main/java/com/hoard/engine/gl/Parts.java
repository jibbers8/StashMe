package com.hoard.engine.gl;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * A model cut into as few pieces as need be, each of which hangs on no more bones than the poorest card can be told of at once. Nearly
 * everybody is one piece; a dragon is three. A bone that holds nothing is not sent at all.
 */
final class Parts {
    /** Three rows of four to a bone, and four more for the eye: 124 of the 128 that even OpenGL 2 promises. body.vert knows the same number. */
    static final int MOST = 40;
    /** Place 3, picture 2, facing 3, bone: see {@link com.hoard.engine.model.Model#corners}. */
    static final int EACH = 9;

    static final class Part {
        /** Where its corners begin and how many they are. */
        int first, many;
        /** Which bones of the model it hangs on, in the order its corners count them. */
        int[] bones = new int[0];
        private final List<Integer> squares = new ArrayList<Integer>();
    }

    final List<Part> all = new ArrayList<Part>();
    /** The corners, piece after piece, with the bones counted anew in each. */
    final float[] corners;

    Parts(float[] from) {
        int squares = from.length / (EACH * 4);
        for (int q = 0; q < squares; q++) {
            Part best = null;
            int[] with = null;
            for (Part p : all) {
                int[] more = p.bones;
                for (int c = 0; c < 4; c++) more = with(more, bone(from, q * 4 + c));
                if (more.length > MOST) continue;
                best = p;
                with = more;
                // One that has all its bones already is better than the first that has room for them.
                if (more == p.bones) break;
            }
            if (best == null) {
                all.add(best = new Part());
                with = best.bones;
                for (int c = 0; c < 4; c++) with = with(with, bone(from, q * 4 + c));
            }
            best.bones = with;
            best.squares.add(q);
        }
        corners = new float[squares * 4 * EACH];
        int n = 0;
        for (Part p : all) {
            p.first = n;
            for (int q : p.squares)
                for (int c = 0; c < 4; c++, n++) {
                    System.arraycopy(from, (q * 4 + c) * EACH, corners, n * EACH, EACH);
                    corners[n * EACH + 8] = at(p.bones, bone(from, q * 4 + c));
                }
            p.many = n - p.first;
            p.squares.clear();
        }
    }

    static int bone(float[] corners, int corner) {
        return (int) (corners[corner * EACH + 8] + .5f);
    }

    private static int at(int[] l, int b) {
        for (int i = 0; i < l.length; i++) if (l[i] == b) return i;
        return -1;
    }

    private static int[] with(int[] l, int b) {
        if (at(l, b) >= 0) return l;
        int[] n = Arrays.copyOf(l, l.length + 1);
        n[l.length] = b;
        return n;
    }
}
