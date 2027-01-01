package com.hoard.game.client.tale;

import com.hoard.engine.gl.Stage;
import com.hoard.engine.glass.Big;
import com.hoard.engine.glass.Inks;
import com.hoard.engine.glass.Letters;
import com.hoard.engine.land.Places;
import com.hoard.game.Hoard;
import com.hoard.game.client.Music;
import com.hoard.game.client.Noises;
import com.hoard.game.client.ui.Window;
import com.hoard.rpg.story.After;

import org.lwjgl.input.Keyboard;

import java.util.List;

/** The sun goes down. Then there is a night, the first there has been; and then the other thing. */
final class Ending extends Freed {
    /** The sun going; the dark; the light coming; everybody, one after another. */
    private static final float SUNSET = 11, NIGHT = 10, DAWN = 14, LAST = 7;
    private final List<String[]> after = After.of(Ours.TALE, Ours.dragon);
    private final Shot sea, sky, east;
    /** One for each of them, and one for the end. */
    private final Shot[] morning;
    /** When each of them begins, and after them the end: who has more said about him stays longer. */
    private final float[] begins;
    private final float all;
    private boolean out, birds;
    private float skip;
    /** Begun before, and left in the middle of it. */
    private final boolean again;

    Ending(boolean again) {
        super("vesper");
        this.again = again;
        sea = shot("sight sea", 90, 3, .5f);
        sky = shot("sight vale", 92, -34, 3);
        east = shot("sight vale", 262, 2, 2);
        int n = after.size();
        morning = new Shot[n + 1];
        begins = new float[n + 1];
        for (int i = 0; i <= n; i++) {
            String mark = i == n ? "sight vale" : home(after.get(i)[0], i);
            morning[i] = Hoard.places().one(mark) == null ? east : shot(mark, Float.NaN, -1, 1.2f);
            if (i < n) begins[i + 1] = begins[i] + 2.2f + .3f * (after.get(i)[0] + " " + after.get(i)[1]).split(" ").length;
        }
        all = SUNSET + NIGHT + DAWN + begins[n] + LAST;
        shots.clear();
    }

    /** Where we look while we hear of them. Not at them: nobody is put on the stage so far from where we stand. */
    private static String home(String who, int i) {
        switch (who) {
            case "Queen Maud": return "sight castle";
            case "Ambrose Tull": return "sight keep";
            case "Reeve Moll": return "sight square";
            case "Fennel Ash": return "sight sorrow";
            case "Osk": return "sight sallows";
            case "Mother Lull": return "sight village";
            case "Garrick Stull": return "sight cold";
            case "Hob Lantry": return "sight light";
            case "Sir Osric Vane": return "start";
            case "And you": return "sight castle";
            default: return i % 3 == 0 ? "sight lake" : i % 3 == 1 ? "sight square" : "sight falls";
        }
    }

    /** Which of them it is so long after the night, or how many there are if it is the end. */
    private int card(float at) {
        int i = 0;
        while (i < after.size() && at >= begins[i + 1]) i++;
        return i;
    }

    private static Shot shot(String mark, float yaw, float pitch, float up) {
        Places.Place p = Hoard.places().one(mark);
        if (p == null) p = Hoard.places().one("start");
        return new Shot(p.x, p.y + 1.7 + up, p.z, p.x, p.y + 1.7 + up, p.z, Float.isNaN(yaw) ? p.yaw : yaw, pitch, 0, 0, 62, 1);
    }

    private void from(Stage s, Shot o, float k, float turn, float rise) {
        double side = Math.toRadians(o.yaw);
        s.x = o.x + Math.cos(side) * (k - .5) * 5;
        s.z = o.z + Math.sin(side) * (k - .5) * 5;
        s.y = o.y + rise * k;
        s.yaw = o.yaw + turn * (k - .5f);
        s.pitch = o.pitch;
        s.fov = o.fov;
    }

    @Override
    public void look(Stage s, float step) {
        t += step * (skip > .4f ? 9 : 1);
        skip = Keyboard.isKeyDown(Keyboard.KEY_SPACE) ? skip + step : 0;
        s.hands.clear();
        s.roll = s.hurt = s.grey = 0;
        s.bars = 1;
        float dark = 0, n = SUNSET + NIGHT, d = n + DAWN;
        if (t < SUNSET) {
            Sky.night = Camera.smooth(t / (SUNSET + 2)) * .8f;
            from(s, sea, t / SUNSET, 3, 1);
            dark = Math.max(1 - t * .7f, (t - SUNSET + 1.2f) / 1.2f);
        } else if (t < n) {
            float k = (t - SUNSET) / NIGHT;
            Sky.night = .8f + .2f * Camera.smooth(k * 2);
            from(s, sky, k, 16, .5f);
            dark = Math.max(1 - (t - SUNSET) / 1.6f, (t - n + 1.4f) / 1.4f);
        } else if (t < d) {
            float k = (t - n) / DAWN;
            Sky.night = 1;
            Sky.dawn = Camera.smooth(k * 1.05f);
            from(s, east, k, 6, 2.5f);
            dark = Math.max(1 - (t - n) / 1.6f, (t - d + .8f) / .8f);
            if (!birds && k > .5f) {
                birds = true;
                Noises.near("bird", 1, 1);
            }
        } else {
            Sky.night = Sky.dawn = 1;
            int i = card(t - d);
            float many = i < after.size() ? begins[i + 1] - begins[i] : LAST, k = Math.min(1, (t - d - begins[i]) / many);
            from(s, morning[i], k, 4, .8f);
            float edge = Math.min(k, 1 - k) * many;
            dark = Math.max(0, 1 - edge * 1.6f);
        }
        if (t > all - 2.5f) dark = Math.max(dark, (t - all + 2.5f) / 2);
        s.dark = Math.max(0, Math.min(1, dark));
    }

    private static float about(float t, float from, float to) {
        return Math.max(0, Math.min(1, Math.min((t - from) * 1.3f, (to - t) * 1.3f)));
    }

    private static void line(Window w, String s, float a, int y) {
        if (a > 0) Letters.PLAIN.rimmed(w, s, (w.wide - Letters.PLAIN.width(s)) / 2, y, Inks.alpha(Inks.PALE, a));
    }

    @Override
    public void draw(Window w, float step) {
        int y = w.high - w.high / 4;
        float n = SUNSET + NIGHT, d = n + DAWN;
        line(w, "She let go of it, and it went down, the way it used to.", about(t, 3, 8.5f), y);
        line(w, "It was dark for nine hours. Nobody slept.", about(t, SUNSET + 2.4f, n - 1), y);
        line(w, "And then", about(t, n + 1.5f, n + 5), y);
        if (t > d) {
            float at = t - d;
            int i = card(at);
            float in = at - begins[i];
            if (i < after.size()) {
                String[] a = after.get(i);
                float k = about(in, .15f, begins[i + 1] - begins[i] - .1f);
                w.push(0, 4 * (1 - Math.min(1, in * 3)), k);
                // It is morning, and the country is bright.
                for (int q = 0; q < 24; q++) w.fill(0, w.high - 110 + q * 4, w.wide, q < 23 ? 4 : 30, Inks.alpha(0xFF0E0A12, Math.min(.7f, q * .05f)));
                Letters.QUILL.rimmed(w, a[0], (w.wide - Letters.QUILL.width(a[0])) / 2, y - 14, Inks.PALE);
                int r = 0;
                for (String l : Letters.PLAIN.wrap(a[1], Math.min(280, w.wide - 40))) Letters.PLAIN.rimmed(w, l, (w.wide - Letters.PLAIN.width(l)) / 2, y + 5 + 12 * r++, Inks.PALE);
                w.pop();
            } else {
                float k = about(in, .4f, LAST - .6f);
                w.push(0, 0, k);
                Big.rimmed(w, "Hoard", (w.wide - Letters.QUILL.width("Hoard") * 2) / 2f, w.high / 2 - 24, Inks.PALE);
                line(w, "Good morning.", 1, w.high / 2 + 14);
                w.pop();
            }
        }
        if (skip > .05f || again && t < 5 || t > d + 1 && t < d + 6) {
            String s = "Hold Space to hurry";
            Letters.PLAIN.rimmed(w, s, w.wide - Letters.PLAIN.width(s) - 10, w.high - 14, Inks.alpha(Inks.DIM, .6f));
        }
    }

    @Override
    protected void end() {
        if (out) return;
        out = true;
        Sky.coming = "";
        Ours.TALE.raise("dawn");
        Ours.turn++;
        Ours.send("dawn");
        up();
        Music.only(null);
    }

    @Override
    public boolean over() {
        return t > all;
    }
}
