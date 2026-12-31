package com.hoard.engine.glass;

import java.awt.image.BufferedImage;
import java.util.ArrayDeque;
import java.util.Deque;

/** A canvas in memory: for tests, and for looking at a page without the game. */
public final class Paper extends Canvas {
    public final BufferedImage image;
    private final int times;
    private final Deque<int[]> cuts = new ArrayDeque<int[]>();

    public Paper(BufferedImage over, int times) {
        image = over;
        this.times = times;
        wide = (over.getWidth() + times - 1) / times;
        high = (over.getHeight() + times - 1) / times;
        cuts.push(new int[]{0, 0, over.getWidth(), over.getHeight()});
    }

    @Override
    public float grain() {
        return times;
    }

    @Override
    protected void put(Pic p, float x, float y, float w, float h, int u, int v, int uw, int vh, int colour) {
        int[] c = cuts.peek();
        int x0 = Math.round(x * times), y0 = Math.round(y * times), x1 = Math.round((x + w) * times), y1 = Math.round((y + h) * times);
        for (int j = Math.max(c[1], y0); j < Math.min(c[3], y1); j++)
            for (int i = Math.max(c[0], x0); i < Math.min(c[2], x1); i++) {
                int a = p.get(u + (int) ((i - x0 + .5f) * uw / (x1 - x0)), v + (int) ((j - y0 + .5f) * vh / (y1 - y0)));
                if (a >>> 24 == 0) continue;
                image.setRGB(i, j, Inks.over(image.getRGB(i, j) | 0xFF000000, Inks.times(a, colour)));
            }
    }

    @Override
    protected void cut(float x, float y, float w, float h) {
        int[] c = cuts.peek();
        cuts.push(new int[]{Math.max(c[0], Math.round(x * times)), Math.max(c[1], Math.round(y * times)), Math.min(c[2], Math.round((x + w) * times)), Math.min(c[3], Math.round((y + h) * times))});
    }

    @Override
    public void unclip() {
        cuts.pop();
    }
}
