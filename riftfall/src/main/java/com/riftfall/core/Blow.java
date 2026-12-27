package com.riftfall.core;

/** One stroke of a weapon: when it lands, how long it takes, and the ground it covers. */
public final class Blow {
    /** ARC, LINE and SPIN start at the wielder; SLAM lands ahead of them. SHOT, STAR and BEAT are not melee. */
    public enum Form { ARC, LINE, SPIN, SLAM, SHOT, STAR, BEAT }

    public final Form form;
    /** Ticks until it lands, and until the next one may start. */
    public final int hit, length;
    public final float power;
    /** Reach in blocks; for SLAM the distance to its centre. */
    public final float reach;
    /** Half angle in degrees, half width, or the radius of a SLAM. */
    public final float width;
    public final float knock, lift;
    /** How far the wielder steps into it. */
    public final float step;
    /** 0 to 1: how much the hit shakes the hand and stops the arm. */
    public final float weight;

    Blow(Form form, int hit, int length, double power, double reach, double width, double knock, double lift, double step, double weight) {
        this.form = form;
        this.hit = hit;
        this.length = length;
        this.power = (float) power;
        this.reach = (float) reach;
        this.width = (float) width;
        this.knock = (float) knock;
        this.lift = (float) lift;
        this.step = (float) step;
        this.weight = (float) weight;
    }

    /** A straight line for a move that is not part of a chain. */
    public static Blow line(double length, double halfWidth) {
        return new Blow(Form.LINE, 1, 2, 1, length, halfWidth, 0, 0, 0, 0);
    }

    /**
     * Whether something of half width r standing at dx, dz from the wielder is struck. area scales the shape. Yaw follows
     * Minecraft: 0 faces +z, 90 faces -x.
     */
    public boolean touches(double dx, double dz, double r, float yaw, double area) {
        double rad = Math.toRadians(yaw), fx = -Math.sin(rad), fz = Math.cos(rad);
        double along = dx * fx + dz * fz, across = Math.abs(dx * fz - dz * fx), dist = Math.sqrt(dx * dx + dz * dz);
        switch (form) {
            case SPIN:
                return dist <= reach * area + r;
            case LINE:
                return along >= -r && along <= reach * area + r && across <= width * area + r;
            case SLAM: {
                double ax = dx - fx * reach, az = dz - fz * reach;
                return Math.sqrt(ax * ax + az * az) <= width * area + r;
            }
            case ARC: {
                if (dist > reach * area + r) return false;
                if (dist <= r + .4) return along > -r;
                double off = Math.toDegrees(Math.acos(Math.max(-1, Math.min(1, along / dist))));
                return off <= width + Math.toDegrees(Math.asin(Math.min(1, r / dist)));
            }
            default:
                return false;
        }
    }
}
