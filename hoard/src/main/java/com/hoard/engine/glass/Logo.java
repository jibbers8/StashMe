package com.hoard.engine.glass;

/** The name of the game, cut by hand: old gold letters, and for the O the sun, with somebody asleep around it. */
public final class Logo {
    private static final String[][] LETTERS = {
            {   "#######....#######",
                ".######....######.",
                "..#####....#####..",
                "..####......####..",
                "..####......####..",
                "..####......####..",
                "..####......####..",
                "..####......####..",
                "..####.....#####..",
                "..#############...",
                "..##############..",
                "..####....######..",
                "..####......####..",
                "..####......####..",
                "..####......####..",
                "..####......####..",
                "..####......####..",
                "..####......####..",
                "..####......####..",
                "..#####....#####..",
                ".######....######.",
                "#######....#######",
                ".#####......####..",
                "...##........##...",
                ".............#....",
                "............#....."},
            {   ".......####.......",
                "......#####.......",
                "......######......",
                ".....#######......",
                ".....##.####......",
                "....###.#####.....",
                "....##...####.....",
                "....##...####.....",
                "...###...#####....",
                "...##.....####....",
                "...##.....####....",
                "..###..########...",
                "..#############...",
                "..##......#####...",
                "..##.......####...",
                ".###.......#####..",
                ".##.........####..",
                ".##.........####..",
                "###.........#####.",
                "###..........####.",
                "####........######",
                "#####......#######",
                ".###........#####.",
                "..#..........###.."},
            {   "############......",
                ".##############...",
                "..####....######..",
                "..####......####..",
                "..####......#####.",
                "..####.......####.",
                "..####.......####.",
                "..####......#####.",
                "..####......####..",
                "..####....######..",
                "..############....",
                "..###########.....",
                "..####..#####.....",
                "..####...#####....",
                "..####....####....",
                "..####....#####...",
                "..####.....####...",
                "..####.....#####..",
                "..####......####..",
                "..#####.....#####.",
                ".######......#####",
                "#######.......####",
                ".#####.........##.",
                "...##...........##"},
            {   "###########.......",
                ".#############....",
                "..####...#######..",
                "..####.....#####..",
                "..####......#####.",
                "..####.##....####.",
                "..####.##....#####",
                "..####.##.....####",
                "..####.##.....####",
                "..####.##.....####",
                "..####.##.....####",
                "..####.##.....####",
                "..####.##.....####",
                "..####.##.....####",
                "..####.##.....####",
                "..####.##....#####",
                "..####.##....####.",
                "..####......#####.",
                "..####......####..",
                "..####....######..",
                ".#############....",
                "############......",
                ".######...........",
                "...##............."}};

    public static final Pic HOARD = make();

    private Logo() {
    }

    private static Pic make() {
        Pic p = new Pic(120, 40);
        int[] at = {2, 55, 77, 99};
        for (int i = 0; i < 4; i++) letter(p, LETTERS[i], at[i], 7);
        sun(p, 38, 19);
        // One dark line round everything, thick underneath, as if it had been cut out and laid down.
        Pic out = new Pic(p.w, p.h);
        for (int y = 0; y < p.h; y++)
            for (int x = 0; x < p.w; x++) {
                if (p.get(x, y) != 0) {
                    out.set(x, y, p.get(x, y));
                    continue;
                }
                boolean near = false;
                for (int a = -1; a <= 1; a++) for (int b = -2; b <= 1; b++) near |= p.get(x + a, y + b) != 0;
                if (near) out.set(x, y, 0xFF1A0F16);
            }
        return out;
    }

    private static void letter(Pic p, String[] rows, int ox, int oy) {
        for (int y = 0; y < rows.length; y++)
            for (int x = 0; x < rows[y].length(); x++) {
                if (!on(rows, x, y)) continue;
                boolean up = on(rows, x, y - 1), left = on(rows, x - 1, y), down = on(rows, x, y + 1), right = on(rows, x + 1, y);
                float t = y / (float) rows.length;
                int body = t < .3f ? 0xFFF2C868 : t < .62f ? 0xFFDFA243 : 0xFFB8712C;
                int c = !up || !left ? t < .5f ? 0xFFFFEDB0 : 0xFFF0C878 : !down || !right ? t < .5f ? 0xFFA8652A : 0xFF7A3E22 : body;
                // Worn: here and there the gold has gone and there is iron under it.
                if (up && down && left && right && Sheets.at(x / 2, y / 2, ox) > .9f) c = 0xFF96602E;
                p.set(ox + x, oy + y, c);
            }
    }

    private static boolean on(String[] r, int x, int y) {
        return y >= 0 && y < r.length && x >= 0 && x < r[y].length() && r[y].charAt(x) == '#';
    }

    /** The sun, and round it a dragon with its chin on its own tail. */
    private static void sun(Pic p, int cx, int cy) {
        for (int y = -9; y <= 9; y++)
            for (int x = -9; x <= 9; x++) {
                double d = Math.hypot(x, y);
                if (d > 9.3) continue;
                p.set(cx + x, cy + y, d < 4 ? 0xFFFFF8D8 : d < 6.4 + ((x + y & 1) == 0 ? .5 : 0) ? 0xFFFFE28A : d < 8 + ((x + y & 1) == 0 ? .5 : 0) ? 0xFFFFB648 : 0xFFF08030);
            }
        // The body goes once round, thick behind the head and thinner towards the tail.
        for (int i = 0; i <= 720; i++) {
            double t = i / 720.0, a = Math.toRadians(-38 + 342 * t), r = 12.2 + .6 * Math.sin(t * Math.PI * 5), thick = 3.1 - 2.5 * Math.pow(t, 1.5) - 1.1 * Math.max(0, .12 - t) * 8;
            double x = cx + Math.cos(a) * r, y = cy - Math.sin(a) * r;
            for (int j = -4; j <= 4; j++)
                for (int k = -4; k <= 4; k++) {
                    double d = Math.hypot(j, k);
                    if (d > thick) continue;
                    int px = (int) Math.round(x) + j, py = (int) Math.round(y) + k;
                    double out = Math.hypot(px - cx, py - cy) - r;
                    int c = out < -thick * .35 ? 0xFFE08A38 : out > thick * .45 ? 0xFF2A1A28 : 0xFF5A2C38;
                    if (c == 0xFF5A2C38 && (int) (t * 46) % 2 == 0) c = 0xFF743840;
                    p.set(px, py, c);
                }
            // Spines along the back.
            if (i % 48 == 24 && t < .85) {
                double s = r + thick + 1;
                p.set((int) Math.round(cx + Math.cos(a) * s), (int) Math.round(cy - Math.sin(a) * s), 0xFFE0A048);
                p.set((int) Math.round(cx + Math.cos(a) * (s - 1)), (int) Math.round(cy - Math.sin(a) * (s - 1)), 0xFF74384A);
            }
        }
        String[] head = {
                "......g....",
                ".....gm....",
                "..g.gmm....",
                "...gmmmm...",
                "..mmmmmmmm.",
                ".mmymmmmmmk",
                ".mmmmmmkkk.",
                "..mmmmmm...",
                "...kkk....."};
        for (int y = 0; y < head.length; y++)
            for (int x = 0; x < head[y].length(); x++) {
                char k = head[y].charAt(x);
                if (k != '.') p.set(cx + 5 + x - 3, cy + 7 + y, k == 'g' ? 0xFFE0A048 : k == 'y' ? 0xFFFFF0A0 : k == 'k' ? 0xFF2A1A28 : y < 5 ? 0xFF8A4650 : 0xFF6A3440);
            }
    }
}
