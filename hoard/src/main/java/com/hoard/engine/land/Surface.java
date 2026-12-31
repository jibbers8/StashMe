package com.hoard.engine.land;

import java.util.stream.IntStream;

/** The country seen from above: for each column, what the water, the mist and the map need to know without looking through the cells. */
public final class Surface {
    static final int EACH = 7;
    /** z * 1024 + x, times seven: ground height, water level (0 for none), evening sun and open sky at the top (4 bits each), water depth, flow east, flow south, kind of country. */
    public final byte[] bytes;

    Surface(byte[] bytes) {
        this.bytes = bytes;
    }

    private static int at(int x, int z) {
        return (Math.max(0, Math.min(Land.SIZE - 1, z)) * Land.SIZE + Math.max(0, Math.min(Land.SIZE - 1, x))) * EACH;
    }

    /** The highest solid block that is not a tree. */
    public int ground(int x, int z) {
        return bytes[at(x, z)] & 255;
    }

    /** The cell the top of the water is in, or 0. */
    public int water(int x, int z) {
        return bytes[at(x, z) + 1] & 255;
    }

    /** Evening sun, 0 to 15, on whatever is highest: the water if there is any. */
    public int sun(int x, int z) {
        return bytes[at(x, z) + 2] & 15;
    }

    public int sky(int x, int z) {
        return bytes[at(x, z) + 2] >> 4 & 15;
    }

    public int depth(int x, int z) {
        return bytes[at(x, z) + 3] & 255;
    }

    /** In sixteenths of a block a second. */
    public int flowEast(int x, int z) {
        return bytes[at(x, z) + 4];
    }

    public int flowSouth(int x, int z) {
        return bytes[at(x, z) + 5];
    }

    /** Whose air it is: one of the kinds in {@link Terrain}. */
    public int kind(int x, int z) {
        return bytes[at(x, z) + 6];
    }

    /** @param flow two bytes a column, east and south, or null if everything stands still */
    static Surface of(final Volume v, final byte[] flow, final Terrain t) {
        final byte[] b = new byte[Land.SIZE * Land.SIZE * EACH];
        IntStream.range(0, Land.SIZE).parallel().forEach(z -> {
            for (int x = 0; x < Land.SIZE; x++) {
                int ground = 0, water = 0, depth = 0;
                for (int y = Land.HEIGHT - 1; y >= 0; y--) {
                    int c = v.cell(x, y, z);
                    if (c == 0) continue;
                    Vox k = Vox.of(c);
                    if (k.look == Vox.Look.WATER) {
                        if (water == 0) water = y;
                        depth++;
                    } else if (k.solid && !wood(k)) {
                        ground = y;
                        if (water == 0) {
                            // Under a roof or a bridge there may still be water.
                            for (int d = y - 1; d > Math.max(0, y - 48); d--)
                                if (Vox.of(v.cell(x, d, z)).look == Vox.Look.WATER) {
                                    if (water == 0) water = d;
                                    depth++;
                                } else if (water != 0) break;
                        }
                        break;
                    }
                }
                int i = (z * Land.SIZE + x) * EACH, l = v.light(x, Math.max(ground, water) + 1, z);
                b[i] = (byte) ground;
                b[i + 1] = (byte) water;
                b[i + 2] = (byte) (l & 255);
                b[i + 3] = (byte) Math.min(255, depth);
                b[i + 6] = (byte) t.kind(x, z);
                if (flow != null && water != 0) {
                    b[i + 4] = flow[(z * Land.SIZE + x) * 2];
                    b[i + 5] = flow[(z * Land.SIZE + x) * 2 + 1];
                }
            }
        });
        return new Surface(b);
    }

    private static final boolean[] WOOD = new boolean[256];

    static {
        for (Vox k : Vox.values()) WOOD[k.ordinal()] = isWood(k);
    }

    static boolean wood(Vox k) {
        return WOOD[k.ordinal()];
    }

    private static boolean isWood(Vox k) {
        return k == Vox.FALLEN_X || k == Vox.FALLEN_Z || k == Vox.HEARTWOOD || k == Vox.OAK_MOSS || k.name().endsWith("_WOOD") || k.name().endsWith("_BARK");
    }
}
