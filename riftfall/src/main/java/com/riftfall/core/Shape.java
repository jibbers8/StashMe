package com.riftfall.core;

/**
 * A telegraphed ground area. The server tests hits with it and the client draws it, so what you see on the floor
 * is exactly what hurts. Yaw follows Minecraft: 0 faces +z, 90 faces -x.
 */
public final class Shape {
    public enum Type { CIRCLE, RING, LINE, CONE, ARC }

    /** Half of what an arc turns through, in degrees. Longer bends are several of them end to end. */
    public static final float BEND = 30;

    public final Type type;
    public final double x;
    public final double z;
    /** Radius, inner radius, or length. For an arc, how far out its middle line is, less than nothing when it is travelled the other way round. */
    public final float a;
    /** Unused, outer radius, half width, or half angle in degrees. */
    public final float b;
    public final float yaw;

    public Shape(Type type, double x, double z, float a, float b, float yaw) {
        this.type = type;
        this.x = x;
        this.z = z;
        this.a = a;
        this.b = b;
        this.yaw = yaw;
    }

    public static Shape circle(double x, double z, double r) {
        return new Shape(Type.CIRCLE, x, z, (float) r, 0, 0);
    }

    public static Shape ring(double x, double z, double inner, double outer) {
        return new Shape(Type.RING, x, z, (float) inner, (float) outer, 0);
    }

    public static Shape line(double x, double z, float yaw, double length, double halfWidth) {
        return new Shape(Type.LINE, x, z, (float) length, (float) halfWidth, yaw);
    }

    public static Shape cone(double x, double z, float yaw, double radius, double halfAngle) {
        return new Shape(Type.CONE, x, z, (float) radius, (float) halfAngle, yaw);
    }

    /** A sixth of a ring, in the direction of yaw from its middle. way is 1 to be travelled with the yaw growing, -1 for the other way. */
    public static Shape arc(double x, double z, float yaw, double radius, double halfWidth, int way) {
        return new Shape(Type.ARC, x, z, (float) radius * way, (float) halfWidth, yaw);
    }

    public boolean contains(double px, double pz) {
        double dx = px - x, dz = pz - z;
        double dist = Math.sqrt(dx * dx + dz * dz);
        double rad = Math.toRadians(yaw);
        double fx = -Math.sin(rad), fz = Math.cos(rad);
        switch (type) {
            case CIRCLE:
                return dist <= a;
            case RING:
                return dist >= a && dist <= b;
            case ARC:
                return Math.abs(dist - Math.abs(a)) <= b && dx * fx + dz * fz >= dist * Math.cos(Math.toRadians(BEND));
            case LINE: {
                double along = dx * fx + dz * fz;
                double across = Math.abs(dx * fz - dz * fx);
                return along >= 0 && along <= a && across <= b;
            }
            default: {
                if (dist > a) return false;
                if (dist < .01) return true;
                double cos = (dx * fx + dz * fz) / dist;
                return cos >= Math.cos(Math.toRadians(b));
            }
        }
    }
}
