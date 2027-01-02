package com.hoard.rpg.glass;

import com.hoard.engine.glass.Canvas;
import com.hoard.engine.glass.Inks;
import com.hoard.engine.glass.Letters;
import com.hoard.engine.glass.Sheets;
import com.hoard.rpg.story.People;

import java.util.List;

/**
 * How a question looks that is answered once and for good. The words are large and stand side by side under whoever it is about, nothing is
 * chosen beforehand, there is all the time in the world, and no single press will do it.
 */
final class Verdict {
    /** Seconds before anything can be answered, and how long an answer has to be held. */
    static final float THINK = 1.3f, BURNS = 1.5f;
    private static final String[] WEIGH = {"+sorrel.", "+kiln.", "+dead.", "+prince.", "+crown."};
    /** And one among others that cannot be taken back, in the middle of an ordinary talk. */
    static boolean grave(People.Answer a) {
        if (a.effects != null) for (String e : a.effects) if (e.startsWith("+sup.")) return true;
        return false;
    }

    private final Canvas c;
    private final int w, h;
    private final float time, in, asked;

    Verdict(Canvas c, int w, int h, float time, float in, float asked) {
        this.c = c;
        this.w = w;
        this.h = h;
        this.time = time;
        this.in = in;
        this.asked = asked;
    }

    /** It is one if what is answered settles somebody's fate. */
    static boolean is(List<People.Answer> l) {
        if (l.size() < 2) return false;
        for (People.Answer a : l) {
            boolean heavy = false;
            if (a.effects != null) for (String e : a.effects) for (String f : WEIGH) heavy |= e.startsWith(f);
            if (!heavy) return false;
        }
        return true;
    }

    private boolean small;

    /** On a small glass large letters do not find room, and then none of the answers has them. */
    void answers(List<People.Answer> l) {
        for (People.Answer a : l) small |= lines(Letters.QUILL, a.words, wide(l.size()) - 18).size() > 3;
    }

    /** Where a sentence ends is the best place for a line to end. */
    private static List<String> lines(Letters f, String words, int wide) {
        String[] l = words.split("(?<=[.?!]) ");
        for (String s : l) if (f.width(s) > wide) return f.even(words, wide);
        return java.util.Arrays.asList(l);
    }

    int wide(int n) {
        return Math.min(n > 2 ? 142 : 170, (w - 20) / n);
    }

    int left(int i, int n) {
        return (w - wide(n) * n) / 2 + i * wide(n);
    }

    int top() {
        return h - 76;
    }

    /** It gets dark from all sides, and what was said last stays, over a line of gold. */
    void question(String line) {
        // Darker towards the foot and the sides; whoever it is about stays in what light there is.
        for (int i = 0; i < 44; i++) c.fill(0, h - 176 + i * 4, w, 4, Inks.alpha(0xFF09070D, in * Math.min(.93f, i * .034f)));
        for (int i = 0; i < 24; i++) {
            float a = in * (1 - i / 24f) * (1 - i / 24f) * .6f, s = w / 76f;
            c.fill(i * s, 0, s, h, Inks.alpha(0xFF09070D, a));
            c.fill(w - (i + 1) * s, 0, s, h, Inks.alpha(0xFF09070D, a));
        }
        List<String> l = Letters.PLAIN.even(line, Math.min(300, w - 40));
        int y = top() - 20 - l.size() * 12;
        c.push(0, 0, in);
        for (String s : l) {
            Letters.PLAIN.draw(c, s, (w - Letters.PLAIN.width(s)) / 2, y, Inks.PALE, Inks.FLAME, 0xFF120D16);
            y += 12;
        }
        c.pop();
        float a = Math.min(1, Math.max(0, asked * 1.4f - .2f));
        int half = Math.round(Math.min(150, w / 2f - 20) * a);
        Sheets.rule(c, w / 2 - half, top() - 14, half * 2, Inks.alpha(0xFFC79A4A, .8f * in));
    }

    /** @param k how much it is the one looked at, how much of it has burnt already, and how much of another */
    void answer(String words, int i, int n, float k, float burnt, float other) {
        float a = Math.max(0, Math.min(1, asked * 1.6f - .9f - i * .35f));
        int x = left(i, n), wide = wide(n), mid = x + wide / 2;
        if (i > 0) c.fill(x, top() + 2, 1, 40, Inks.alpha(0xFFC79A4A, .45f * a * in));
        c.push(0, 4 * (1 - a), a * in * (1 - .7f * other));
        Letters f = small ? Letters.PLAIN : Letters.QUILL;
        List<String> l = lines(f, words, wide - 18);
        int line = small ? 12 : 16, y = top() + Math.max(-2, 21 - l.size() * line / 2);
        int ink = Inks.mix(Inks.mix(0xFFBFAF95, 0xFFFFF6E0, k), Inks.FLAME, burnt);
        for (String s : l) {
            f.rimmed(c, s, mid - f.width(s) / 2, y, ink);
            y += line;
        }
        y = top() + 48;
        float half = wide / 2f - 16;
        c.fill(mid - half, y, half * 2, 1, Inks.alpha(0xFF8A7454, .25f + .6f * k));
        if (burnt > 0) {
            // From both ends to the middle, and where it burns there are sparks.
            float b = half * Math.min(1, burnt);
            c.fill(mid - half, y - 1, b, 3, Inks.alpha(Inks.FLAME_RED, .55f));
            c.fill(mid + half - b, y - 1, b, 3, Inks.alpha(Inks.FLAME_RED, .55f));
            c.fill(mid - half, y, b, 1, Inks.FLAME);
            c.fill(mid + half - b, y, b, 1, Inks.FLAME);
            for (int s = -1; s <= 1; s += 2) {
                float at = mid + s * (half - b);
                c.fill(at - 1, y - 1, 3, 3, 0xFFFFF6D8);
                for (int j = 0; j < 4; j++) {
                    float t = (time * 2.3f + j * .27f + s * .1f) % 1;
                    c.fill(at + (float) Math.sin(j * 5 + Math.floor(time * 2.3f + j * .27f) * 3) * 7 * t, y - 12 * t, 1, 1, Inks.alpha(Inks.FLAME, 1 - t));
                }
            }
        }
        c.pop();
    }

    /** Under such a one in an ordinary talk there is a thread, and it burns along it for as long as one holds on. */
    static void line(Canvas c, float time, float x, float y, float wide, float k, float burnt) {
        c.fill(x, y, wide, 1, Inks.alpha(0xFF8A7454, .25f + .5f * k));
        if (burnt <= 0) return;
        float b = wide * burnt;
        c.fill(x, y - 1, b, 3, Inks.alpha(Inks.FLAME_RED, .5f));
        c.fill(x, y, b, 1, Inks.FLAME);
        c.fill(x + b - 1, y - 1, 3, 3, 0xFFFFF6D8);
        for (int j = 0; j < 4; j++) {
            float t = (time * 2.3f + j * .27f) % 1;
            c.fill(x + b + (float) Math.sin(j * 5 + Math.floor(time * 2.3f + j * .27f) * 3) * 5 * t, y - 10 * t, 1, 1, Inks.alpha(Inks.FLAME, 1 - t));
        }
    }

    void hint(boolean held) {
        float a = Math.max(0, Math.min(1, asked - 1.6f)) * in * (held ? .3f : .85f);
        String s = "Hold to decide";
        Letters.PLAIN.rimmed(c, s, (w - Letters.PLAIN.width(s)) / 2, h - 16, Inks.alpha(Inks.DIM, a));
    }
}
