package com.hoard.rpg;

/**
 * What one of them thinks of one of us who goes about in their coat. It is not a matter of being seen, for everybody is seen: it is a matter
 * of being looked at for too long, or of doing what nobody does at home. There is one of these for each of them and each of us.
 */
public final class Guise {
    /** From here on he stops what he is doing and follows us with his eyes; from here on he gets up and comes over. */
    public static final float LOOKS = .24f, COMES = .72f;
    /** How sure he is that he does not know us, 0 to 1. */
    public float doubt;
    /** We have given him a good answer once: now he knows us. */
    public boolean known;

    /** What there is to be seen of us just now. */
    public static final class Sight {
        public double far;
        /** Cosine of how far we are to the side of where he faces, and he of where we do. */
        public double his, ours;
        public boolean sees, runs, sneaks, armed, odd, laden;
    }

    /** What a twentieth of a second of that does to it. */
    public static float more(Sight s, double sharp, boolean known) {
        if (sharp <= 0) return -.01f;
        // Two paces behind his back, somebody running is heard.
        boolean heard = s.runs && s.far < 3.5;
        if (!s.sees && !heard || s.far > 15 || s.his < .15 && !heard) return -.0035f;
        double near = Math.pow(Math.max(0, 1 - s.far / 7.5), 1.4), wide = Math.max(0, 1 - s.far / 15);
        // Somebody walking by is somebody walking by. Nose to nose is another matter.
        double a = .017 * near * (s.ours > .7 ? 1.5 : .7);
        // Who sneaks at home?
        if (s.sneaks) a += .016 * wide;
        if (s.runs) a += .013 * wide;
        if (s.odd) a += .007 * wide;
        // Somebody with a sack has been sent by somebody.
        if (s.laden) a *= s.sneaks || s.runs ? .6 : .045;
        if (known) a *= .06;
        // But a sword is a sword.
        if (s.armed) a += .05 * wide;
        a *= sharp;
        return a < .0008 ? -.002f : (float) a;
    }

    /** That long a look, and how he feels about it now. */
    public void look(Sight s, double sharp) {
        doubt = Math.max(0, Math.min(1, doubt + more(s, sharp, known)));
    }

    /** He has seen us at something. */
    public void caught(float much) {
        doubt = Math.min(1, doubt + much * (known ? .5f : 1));
    }

    public void believes() {
        known = true;
        doubt = 0;
    }
}
