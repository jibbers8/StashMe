package com.hoard.game.client.arms;

/** Where one hand is and which way it holds what is in it, seen from the eye: x right, y up, z behind us, in blocks; degrees. */
public final class Hand {
    public float x, y, z;
    /** Which way the thing in it points: 0 0 is straight ahead, az to the right, el up (past 90 is back over our shoulder). */
    public float az, el;
    /** Turned about its own length. At 0 its edges are level, at 90 upright. */
    public float roll;
    /** 0 a fist, 1 an open hand. */
    public float open;

    public Hand() {
    }

    public Hand(double x, double y, double z, double az, double el, double roll) {
        this.x = (float) x;
        this.y = (float) y;
        this.z = (float) z;
        this.az = (float) az;
        this.el = (float) el;
        this.roll = (float) roll;
    }

    public Hand open(double much) {
        open = (float) much;
        return this;
    }

    public Hand set(Hand h) {
        x = h.x;
        y = h.y;
        z = h.z;
        az = h.az;
        el = h.el;
        roll = h.roll;
        open = h.open;
        return this;
    }

    /** Part of the way to that. */
    public Hand towards(Hand h, float k) {
        x += (h.x - x) * k;
        y += (h.y - y) * k;
        z += (h.z - z) * k;
        az += (h.az - az) * k;
        el += (h.el - el) * k;
        roll += near(roll, h.roll) * k;
        open += (h.open - open) * k;
        return this;
    }

    /** From one roll to another the short way: a blade has two edges, so half a turn is no turn at all. Shields and staves never differ by that much. */
    static float near(float from, float to) {
        float d = (to - from) % 180;
        return d > 90 ? d - 180 : d < -90 ? d + 180 : d;
    }

    /** Along the thing held. */
    public float[] along() {
        double a = Math.toRadians(az), e = Math.toRadians(el);
        return new float[]{(float) (Math.sin(a) * Math.cos(e)), (float) Math.sin(e), (float) (-Math.cos(a) * Math.cos(e))};
    }

    /** Its +x side: the way its edge looks. */
    public float[] edge() {
        double a = Math.toRadians(az), e = Math.toRadians(el), r = Math.toRadians(roll), c = Math.cos(r), s = Math.sin(r);
        // Level, to the right of where it points; and upright, square to both.
        double ux = -Math.sin(a) * Math.sin(e), uy = Math.cos(e), uz = Math.cos(a) * Math.sin(e);
        return new float[]{(float) (Math.cos(a) * c + ux * s), (float) (uy * s), (float) (Math.sin(a) * c + uz * s)};
    }
}
