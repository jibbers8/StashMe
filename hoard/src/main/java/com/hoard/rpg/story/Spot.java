package com.hoard.rpg.story;

/** So many blocks from a mark: {@code kit sword 0 1}. The numbers go by the country, not by the way the mark faces. */
public final class Spot {
    public final String mark;
    public final double dx, dz;

    private Spot(String mark, double dx, double dz) {
        this.mark = mark;
        this.dx = dx;
        this.dz = dz;
    }

    /** The last two words are blocks if both are numbers and there is something before them that can be a mark by itself. */
    public static Spot of(String s) {
        String[] w = Texts.words(s);
        int n = w.length;
        if (n >= 3 && number(w[n - 1]) && number(w[n - 2])) return new Spot(join(w, n - 2), Double.parseDouble(w[n - 2]), Double.parseDouble(w[n - 1]));
        return new Spot(join(w, n), 0, 0);
    }

    private static boolean number(String s) {
        return s.matches("-?\\d+(\\.\\d+)?");
    }

    private static String join(String[] w, int n) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < n; i++) b.append(i > 0 ? " " : "").append(w[i]);
        return b.toString();
    }
}
