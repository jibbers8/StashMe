package com.hoard.game.client.ui;

import com.hoard.engine.glass.Canvas;
import com.hoard.engine.glass.Inks;
import com.hoard.engine.glass.Pic;
import com.hoard.game.net.Wire;

import java.util.Random;

/**
 * What somebody has got into our eyes: a handful of the floor, or his coat. Neither shuts us out altogether. Under the hem of the coat there
 * are his boots, and who watches those knows enough.
 */
public final class Veil {
    private static String how = "";
    private static float age, lasts;
    private static Pic cloth, sleeve, grit, lid, under;

    private Veil() {
    }

    static void register() {
        Wire.onClient("blind", t -> {
            how = t.getString("how");
            lasts = t.getFloat("for");
            age = 0;
        });
    }

    static void clear() {
        lasts = 0;
    }

    /** Under everything that is written on the glass. */
    static void draw(Canvas c, int w, int h, float step) {
        if (age >= lasts) return;
        age += step;
        if (how.equals("coat")) coat(c, w, h);
        else sand(c, w, h);
    }

    private static float soft(float k) {
        k = Math.max(0, Math.min(1, k));
        return k * k * (3 - 2 * k);
    }

    // ---- the coat

    private static void coat(Canvas c, int w, int h) {
        if (cloth == null) {
            cloth = cloth(300, 190, 3);
            sleeve = cloth(64, 170, 8);
        }
        // It lands, clings, is got hold of, and goes: over the left shoulder, faster and faster.
        float in = soft(age / .11f), off = Math.max(0, age - (lasts - .5f)) / .5f, go = off * off * off, grip = soft((age - .5f) / .3f) * (1 - go);
        float times = w * 1.5f / cloth.w, big = times * (.55f + .45f * in), sway = (float) Math.sin(age * 9) * 4 + (float) Math.sin(age * 23) * 2 * grip;
        float x = w / 2f - cloth.w * big / 2 + sway - go * w * 1.35f - grip * 10, y = -h * .42f + (1 - in) * h * .3f - go * h * .9f + (float) Math.sin(age * 7 + 1) * 3 - grip * 7;
        c.fill(0, 0, w, h, Inks.alpha(0xFF0A0506, .34f * in * (1 - soft(off * 1.3f))));
        c.big(cloth, x, y, big, -1);
        float s = times * .8f, lag = Math.max(0, off - .16f) / .84f;
        c.big(sleeve, w * .66f + sway * 1.8f - lag * lag * lag * w * 1.5f, -h * .34f + (1 - in) * h * .5f - lag * lag * h * .8f + grip * 12, s, 0xFFE8DCD4);
    }

    /** Wool, the wrong way out: it hangs in folds from above, the light comes through where it is thin, and every seam is to be seen. */
    private static Pic cloth(int w, int h, int seed) {
        Pic p = new Pic(w, h);
        Random r = new Random(seed);
        double[] at = new double[9], deep = new double[9], lean = new double[9];
        for (int i = 0; i < 9; i++) {
            at[i] = (i + r.nextDouble() * .8) / 9 * w;
            deep[i] = .5 + r.nextDouble() * .5;
            lean[i] = (at[i] - w / 2.0) / w * (.4 + r.nextDouble() * .6) + (r.nextDouble() - .5) * .12;
        }
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
            double hem = h - 7 - 5 * Math.sin(x * .045 + seed) - 3 * Math.sin(x * .13 + 1), side = 3 + 2 * Math.sin(y * .09 + seed);
            if (y > hem || x < side || x > w - side) continue;
            double fold = 0;
            for (int i = 0; i < 9; i++) {
                double d = x - at[i] - lean[i] * y - 4 * Math.sin(y * .03 + i), wide = 5 + y * .035;
                // Each one a dark line with a light back beside it.
                fold += deep[i] * (Math.exp(-(d - wide) * (d - wide) / (wide * wide)) * .8 - Math.exp(-d * d / (wide * wide * .35)));
            }
            double mx = (x - w / 2.0) / w * 2, my = (y - h * .62) / h * 2, through = Math.exp(-(mx * mx * 2.2 + my * my * 1.6)) * .5;
            double l = .5 + fold * .26 + through + ((x + y) % 2 == 0 ? .05 : -.03) + ((x * 7 + y * 13) % 11 == 0 ? .05 : 0) + (r.nextDouble() - .5) * .05;
            int c = Inks.mix(0xFF1E0B0A, 0xFF9C4A2A, (float) l);
            if (l > 1) c = Inks.mix(c, 0xFFD98A52, (float) (l - 1) * 1.5f);
            // The seams, with their thread, and a patch of something better.
            int seam = Math.floorMod(x + (int) (3 * Math.sin(y * .05)), 74) - 30;
            if (seam == 0 || seam == 5) c = Inks.mix(c, 0xFF140807, .55f);
            if (seam > 0 && seam < 5 && y % 4 < 2) c = Inks.mix(c, 0xFFCDB891, seam == 2 || seam == 3 ? .5f : .12f);
            if (w > 100 && x > w * .24 && x < w * .36 && y > h * .5 && y < h * .68) {
                c = Inks.mix(c, 0xFF2A3350, .5f);
                if ((x < w * .24 + 2 || x > w * .36 - 2 || y < h * .5 + 2 || y > h * .68 - 2) && (x + y) % 3 > 0) c = Inks.mix(c, 0xFFCDB891, .6f);
            }
            if (y > hem - 3) c = Inks.mix(c, 0xFF120606, .5f);
            p.set(x, y, c);
        }
        return p;
    }

    // ---- the floor

    private static void sand(Canvas c, int w, int h) {
        if (grit == null) {
            grit = grit(240, 135);
            lid = lid(120, 40);
            under = new Pic(lid.w, lid.h);
            for (int y = 0; y < lid.h; y++) System.arraycopy(lid.px, y * lid.w, under.px, (lid.h - 1 - y) * lid.w, lid.w);
        }
        float k = age / lasts, left = 1 - soft(k);
        c.fill(0, 0, w, h, Inks.alpha(0xFF8A6E4A, .5f * left * left));
        float times = Math.max(w / (float) grit.w, h / (float) grit.h) * 1.04f;
        c.push((float) Math.sin(age * 31) * 2 * left, 0, Math.min(1, left * 1.5f));
        c.big(grit, (w - grit.w * times) / 2, (h - grit.h * times) / 2, times, -1);
        c.pop();
        // One cannot help it: shut, and shut again, and again, each time for less long.
        float shut = age < .07f ? soft(age / .07f) : age < .5f ? .62f + .38f * soft(1 - (age - .07f) / .2f) * 1 : 0;
        shut = Math.max(shut, .62f * soft(1 - (age - .5f) / .3f) * (age >= .5f ? 1 : 0));
        for (float at : new float[]{.95f, 1.45f}) shut = Math.max(shut, soft(1 - Math.abs(age - at) / .13f) * (at < 1 ? .9f : .7f));
        if (shut <= 0) return;
        float s = w * 1.2f / lid.w, high = lid.h * s, down = shut * (h * .56f + high * .3f);
        int dark = 0xFF120A08;
        c.fill(0, 0, w, Math.max(0, down - high + 1), dark);
        c.big(lid, w / 2f - lid.w * s / 2, down - high, s, -1);
        float up = h - shut * (h * .46f + high * .3f);
        c.fill(0, up + high - 1, w, Math.max(0, h - up - high + 1), dark);
        c.big(under, w / 2f - lid.w * s / 2, up, s, -1);
    }

    private static Pic grit(int w, int h) {
        Pic p = new Pic(w, h);
        Random r = new Random(5);
        for (int i = 0; i < 5200; i++) {
            double a = r.nextDouble() * 6.283, d = 1 - Math.pow(r.nextDouble(), 1.7) * .95;
            int x = (int) (w / 2 + Math.cos(a) * d * w * .64), y = (int) (h / 2 + Math.sin(a) * d * h * .66), n = r.nextInt(9) == 0 ? 3 : 1 + r.nextInt(2);
            int c = new int[]{0xFF5A452E, 0xFF7C6140, 0xFFA08258, 0xFF3A2A1E, 0xFFC4A677}[r.nextInt(5)];
            p.fill(x, y, n, Math.max(1, n - r.nextInt(2)), Inks.alpha(c, d > .7 ? .95f : .6f));
        }
        return p;
    }

    /** The edge of an eyelid, from inside. */
    private static Pic lid(int w, int h) {
        Pic p = new Pic(w, h);
        for (int x = 0; x < w; x++) {
            double m = (x - w / 2.0) / w * 2, edge = h - 3 - m * m * (h * .62);
            for (int y = 0; y < h; y++) p.set(x, y, Inks.alpha(0xFF120A08, (float) Math.max(0, Math.min(1, (edge - y) / 5 + .5))));
        }
        return p;
    }
}
