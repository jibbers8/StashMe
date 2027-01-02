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

import java.util.List;

/** Somebody has sat down in the high seat, or nobody has. It is still dark; and then there is the other thing. */
final class Ending extends Freed {
    /** The dark; the light coming; everybody, one after another. */
    private static final float NIGHT = 11, DAWN = 14, LAST = 7;
    private final List<String[]> after = After.of(Ours.TALE, Ours.dragon);
    private final Shot east, vale;
    /** Who is awake in the dark. */
    private final Acted night = Acted.part("after.night");
    /** What one sees of each of them, in turn. */
    private Acted one;
    private int card = -1;
    private float waited;
    private boolean holds;
    /** When each of them begins, and after them the end: who has more said about him stays longer. */
    private final float[] begins;
    private final float all;
    private boolean out, birds;
    /** Begun before, and left in the middle of it. */
    private final boolean again;

    Ending(boolean again) {
        super("dawn");
        this.again = again;
        east = shot("sight vale", 262, 2, 2);
        vale = shot("sight vale", Float.NaN, -1, 1.2f);
        int n = after.size();
        begins = new float[n + 1];
        for (int i = 0; i < n; i++) begins[i + 1] = begins[i] + Math.max(4.8f, 2.6f + .24f * (after.get(i)[0] + " " + after.get(i)[1]).split(" ").length);
        all = NIGHT + DAWN + begins[n] + LAST;
        shots.clear();
    }

    /** Which of them it is so long after the night, or how many there are if it is the end. */
    private int card(float at) {
        int i = 0;
        while (i < after.size() && at >= begins[i + 1]) i++;
        return i;
    }

    static Shot shot(String mark, float yaw, float pitch, float up) {
        Places.Place p = Hoard.places().one(mark);
        if (p == null) p = Hoard.places().one("start");
        return new Shot(p.x, p.y + 1.7 + up, p.z, p.x, p.y + 1.7 + up, p.z, Float.isNaN(yaw) ? p.yaw : yaw, pitch, 0, 0, 62, 1);
    }

    static void from(Stage s, Shot o, float k, float turn, float rise) {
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
        hurry(step);
        s.hands.clear();
        s.roll = s.hurt = s.grey = 0;
        s.bars = 1;
        float dark = 0, n = NIGHT, d = n + DAWN;
        if (t < n) {
            Sky.night = 1;
            Sky.dawn = 0;
            if (t > 4.4f) {
                // Until then it is as dark as it can be, and there is time to build a town in.
                if (night != null) night.look(s, t < 5 ? 0 : step);
            }
            dark = Math.max(1 - (t - 5) / 1.6f, (t - n + 1.4f) / 1.4f);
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
            if (i != card) {
                card = i;
                one = i < after.size() && !after.get(i)[2].isEmpty() ? Acted.part(after.get(i)[2]) : null;
                waited = 0;
                holds = !com.hoard.game.client.Eyes.shut;
            }
            float many = i < after.size() ? begins[i + 1] - begins[i] : LAST, k = Math.min(1, (t - d - begins[i]) / many);
            if (one != null) {
                one.look(s, holds ? 0 : step);
                // The words are at the bottom: whoever they are about is not to stand behind them.
                s.pitch += s.fov * .035f;
            }
            else from(s, vale, k, 4, .8f);
            // What is built is known only of the last picture drawn, so one at least is dark.
            if (holds && (waited == 0 || waited < 2 && !com.hoard.game.client.Eyes.built())) {
                waited += Math.max(step, .001f);
                // Never back over its own beginning: then it would be the one before it again, and that would have to be built, and so on for ever.
                t = Math.max(t - step, d + begins[Math.min(i, begins.length - 1)]);
                s.dark = 1;
                return;
            }
            holds = false;
            float edge = Math.min(k, 1 - k) * many;
            dark = Math.max(0, 1 - edge * 1.6f);
        }
        if (t > all - 2.5f) dark = Math.max(dark, (t - all + 2.5f) / 2);
        s.dark = Math.max(0, Math.min(1, dark));
    }

    static float about(float t, float from, float to) {
        return Math.max(0, Math.min(1, Math.min((t - from) * 1.3f, (to - t) * 1.3f)));
    }

    static void line(Window w, String s, float a, int y) {
        if (a > 0) Letters.PLAIN.rimmed(w, s, (w.wide - Letters.PLAIN.width(s)) / 2, y, Inks.alpha(Inks.PALE, a));
    }

    @Override
    public void draw(Window w, float step) {
        int y = w.high - w.high / 4;
        float n = NIGHT, d = n + DAWN;
        line(w, Ours.TALE.flag("crown.mine") ? "You sat down. It was only a chair, and it was cold, and it was yours." : Ours.TALE.flag("crown.none") ? "Nobody sat down." : "She sat down. She did not let go of your hand.", about(t, .8f, 5), w.high / 2);
        line(w, "It was dark for nine hours. Nobody slept.", about(t, 6, n - .6f), y);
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
        hint(w, again && t < 5 || t > d + 1 && t < d + 6);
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
