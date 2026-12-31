package com.hoard.engine.land;

/** Repeatable noise: the same country every time. */
public final class Noise {
    private Noise() {
    }

    /** How far away that is. Java's own is ten times slower. */
    public static double far(double x, double z) {
        return Math.sqrt(x * x + z * z);
    }

    public static int hash(int x, int y, int z) {
        int h = x * 374761393 + y * 668265263 + z * 1274126177;
        h = (h ^ h >>> 13) * 1274126177;
        h ^= h >>> 16;
        h *= 0x85EBCA6B;
        return h ^ h >>> 13;
    }

    /** 0 to 1, different everywhere. */
    public static float at(int x, int y, int z) {
        return (hash(x, y, z) >>> 8) / 16777216f;
    }

    private static final float[] EAST = new float[64], SOUTH = new float[64];

    static {
        for (int i = 0; i < 64; i++) {
            EAST[i] = (float) Math.cos(i * Math.PI / 32);
            SOUTH[i] = (float) Math.sin(i * Math.PI / 32);
        }
    }

    private static double lean(int ix, int iz, int seed, double dx, double dz) {
        int h = hash(ix, seed, iz) >>> 9 & 63;
        return EAST[h] * dx + SOUTH[h] * dz;
    }

    /** Smooth, 0 to 1, half on average, and with no lines running along the axes. */
    public static float value(double x, double z, int seed) {
        int ix = (int) Math.floor(x), iz = (int) Math.floor(z);
        double dx = x - ix, dz = z - iz;
        double fx = dx * dx * dx * (dx * (dx * 6 - 15) + 10), fz = dz * dz * dz * (dz * (dz * 6 - 15) + 10);
        double a = lean(ix, iz, seed, dx, dz) * (1 - fx) + lean(ix + 1, iz, seed, dx - 1, dz) * fx;
        double b = lean(ix, iz + 1, seed, dx, dz - 1) * (1 - fx) + lean(ix + 1, iz + 1, seed, dx - 1, dz - 1) * fx;
        return (float) Math.max(0, Math.min(1, .5 + .85 * (a * (1 - fz) + b * fz)));
    }

    public static float value(double x, double y, double z, int seed) {
        int iy = (int) Math.floor(y);
        double f = y - iy;
        f = f * f * (3 - 2 * f);
        return (float) (value(x, z, seed + iy * 7919) * (1 - f) + value(x, z, seed + (iy + 1) * 7919) * f);
    }

    /** Several sizes of it on top of one another, 0 to 1. */
    public static float layers(double x, double z, int many, int seed) {
        float sum = 0, all = 0, much = 1;
        for (int i = 0; i < many; i++) {
            sum += value(x, z, seed + i * 101) * much;
            all += much;
            much *= .5f;
            x = x * 2.03 + 17.1;
            z = z * 2.03 - 9.7;
        }
        return sum / all;
    }

    /** Sharp along the top, like mountains, 0 to 1. */
    public static float ridges(double x, double z, int many, int seed) {
        float sum = 0, all = 0, much = 1, carry = 1;
        for (int i = 0; i < many; i++) {
            float n = 1 - Math.abs(value(x, z, seed + i * 131) * 2 - 1);
            n *= n * carry;
            carry = Math.min(1, n * 1.6f);
            sum += n * much;
            all += much;
            much *= .5f;
            x = x * 2.07 + 31.3;
            z = z * 2.07 + 5.9;
        }
        return sum / all;
    }
}
