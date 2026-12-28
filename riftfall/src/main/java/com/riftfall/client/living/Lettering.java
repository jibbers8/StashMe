package com.riftfall.client.living;

/** The city's own hand, for its notices: five pixels wide, seven high, and cut out of whatever it is asked for in. */
final class Lettering {
    private static final String ORDER = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789.,!?'-:";
    /** Rows from the top, each five bits with the left one highest. */
    private static final int[][] SHAPES = {
            {14, 17, 17, 31, 17, 17, 17}, {30, 17, 17, 30, 17, 17, 30}, {14, 17, 16, 16, 16, 17, 14}, {30, 17, 17, 17, 17, 17, 30}, {31, 16, 16, 30, 16, 16, 31}, {31, 16, 16, 30, 16, 16, 16},
            {14, 17, 16, 19, 17, 17, 14}, {17, 17, 17, 31, 17, 17, 17}, {14, 4, 4, 4, 4, 4, 14}, {3, 1, 1, 1, 1, 17, 14}, {17, 18, 20, 24, 20, 18, 17}, {16, 16, 16, 16, 16, 16, 31},
            {17, 27, 21, 21, 17, 17, 17}, {17, 25, 25, 21, 19, 19, 17}, {14, 17, 17, 17, 17, 17, 14}, {30, 17, 17, 30, 16, 16, 16}, {14, 17, 17, 17, 21, 18, 13}, {30, 17, 17, 30, 20, 18, 17},
            {15, 16, 16, 14, 1, 1, 30}, {31, 4, 4, 4, 4, 4, 4}, {17, 17, 17, 17, 17, 17, 14}, {17, 17, 17, 17, 17, 10, 4}, {17, 17, 17, 21, 21, 27, 17}, {17, 17, 10, 4, 10, 17, 17},
            {17, 17, 10, 4, 4, 4, 4}, {31, 1, 2, 4, 8, 16, 31},
            {14, 17, 17, 17, 17, 17, 14}, {4, 12, 4, 4, 4, 4, 14}, {14, 17, 1, 6, 8, 16, 31}, {30, 1, 1, 14, 1, 1, 30}, {2, 6, 10, 18, 31, 2, 2}, {31, 16, 30, 1, 1, 17, 14}, {14, 16, 16, 30, 17, 17, 14},
            {31, 1, 2, 4, 4, 4, 4}, {14, 17, 17, 14, 17, 17, 14}, {14, 17, 17, 15, 1, 1, 14},
            {0, 0, 0, 0, 0, 0, 4}, {0, 0, 0, 0, 0, 4, 8}, {4, 4, 4, 4, 4, 0, 4}, {14, 17, 1, 6, 4, 0, 4}, {4, 4, 0, 0, 0, 0, 0}, {0, 0, 0, 14, 0, 0, 0}, {0, 0, 4, 0, 4, 0, 0}};

    private Lettering() {}

    /** Without the gap after the last letter. */
    static int wide(String s) {
        int w = 0;
        for (int i = 0; i < s.length(); i++) w += step(s.charAt(i));
        return Math.max(0, w - 1);
    }

    private static int step(char c) {
        return c == ' ' ? 3 : c == 'I' || c == '1' ? 4 : ".,!':".indexOf(c) >= 0 ? 2 : 6;
    }

    private static int left(char c) {
        return c == 'I' || c == '1' ? 1 : ".,!':".indexOf(c) >= 0 ? 2 : 0;
    }

    /** One line facing +z, about its middle, with y its foot. Everything in blocks but the text. */
    static void line(Geo g, String s, double x, double y, double z, double pixel) {
        double at = x - wide(s) * pixel / 2;
        for (int i = 0; i < s.length(); i++) {
            int k = ORDER.indexOf(s.charAt(i));
            if (k >= 0) for (int r = 0; r < 7; r++) {
                int bits = SHAPES[k][r];
                for (int a = 0; a < 5; a++) {
                    if ((bits >> 4 - a & 1) == 0) continue;
                    int b = a;
                    while (b < 5 && (bits >> 4 - b & 1) == 1) b++;
                    g.sheet(at + (a - left(s.charAt(i))) * pixel, y + (6 - r) * pixel, z, (b - a) * pixel, pixel, a * 2 + 4, r * 2 + 4, b * 2 + 4, r * 2 + 6);
                    a = b;
                }
            }
            at += step(s.charAt(i)) * pixel;
        }
    }
}
