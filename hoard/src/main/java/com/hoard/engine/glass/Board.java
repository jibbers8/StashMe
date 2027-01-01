package com.hoard.engine.glass;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Anything on the glass that can be used: a menu, the pack, a talk. A page draws itself every frame and says as it goes which parts of
 * it can be chosen; the mouse and the arrow keys both work on whatever it said. It knows nothing of Minecraft.
 */
public abstract class Board {
    /** What a page needs from whoever shows it. */
    public interface Host {
        void noise(String name, float volume, float pitch);

        void close();

        /** The name on the key for one of the game's own controls: "key.hoard.talk" gives "E". */
        String key(String control);

        /** Whether this is that key, whatever is written on it. */
        default boolean is(String control, char letter, int code) {
            return String.valueOf(letter).equalsIgnoreCase(key(control));
        }

        /** Whether the key or the button that was pressed last is still down. */
        default boolean held() {
            return true;
        }
    }

    public static final int UP = 0, DOWN = 1, LEFT = 2, RIGHT = 3;

    private static final class Spot {
        String id;
        float x, y, w, h;
        Runnable act, second;
    }

    public Host host;
    protected Canvas c;
    protected int w, h;
    protected float mx, my, time, step;
    private List<Spot> spots = new ArrayList<Spot>(), before = new ArrayList<Spot>();
    private final Map<String, float[]> warmth = new HashMap<String, float[]>();
    protected String on;
    private boolean byMouse = true;
    private float lastX = -1, lastY = -1;

    /** How long a page takes to come and to go. */
    private static final float COMES = .2f, GOES = .15f;
    private float age, going = -1, from = 1;
    private boolean asleep;

    protected abstract void draw();

    /** 0 to 1 and back: how much of the page is there. It should be drawn with this. */
    protected final float in() {
        return going >= 0 ? from * fall(going) : rise(age);
    }

    protected static float rise(float t) {
        float k = 1 - Math.min(1, t / COMES);
        return 1 - k * k;
    }

    protected static float fall(float t) {
        float k = Math.min(1, t / GOES);
        return 1 - k * k;
    }

    /** Whether it is to be seen going. Not if it has already put out the light itself. */
    protected boolean bows() {
        return true;
    }

    /** It has been closed, or another has come: from here on it is a picture of itself, and nothing on it can be used. */
    public final boolean bow() {
        if (going >= 0 || age <= 0 || !bows()) return false;
        from = in();
        going = 0;
        final Host was = host;
        host = new Host() {
            @Override
            public void noise(String name, float volume, float pitch) {
            }

            @Override
            public void close() {
            }

            @Override
            public String key(String control) {
                return was.key(control);
            }
        };
        return true;
    }

    protected final boolean leaving() {
        return going >= 0;
    }

    public final boolean gone() {
        return going >= GOES;
    }

    /** Draws what is only there because it has not quite gone. */
    protected final void ghost(Runnable r) {
        asleep = true;
        r.run();
        asleep = false;
    }

    /** Whether the country behind is to be seen both ways at once, Rich on the left and Classic on the right. */
    public boolean halves() {
        return false;
    }

    /** @param seconds since the last frame */
    public final void frame(Canvas canvas, float mouseX, float mouseY, float seconds) {
        c = canvas;
        w = canvas.wide;
        h = canvas.high;
        step = Math.min(.25f, seconds);
        // One slow picture, the first, must not swallow the whole of it.
        float part = Math.min(.05f, step);
        if (going >= 0) {
            going += part;
            step = 0;
            if (gone()) return;
            spots.clear();
            draw();
            return;
        }
        time += step;
        age += part;
        if (Math.abs(mouseX - lastX) + Math.abs(mouseY - lastY) > .6f) {
            byMouse = lastX >= 0;
            lastX = mouseX;
            lastY = mouseY;
        }
        mx = mouseX;
        my = mouseY;
        if (byMouse) {
            Spot s = under(before, mx, my);
            choose(s == null ? null : s.id);
        }
        spots.clear();
        draw();
        List<Spot> t = before;
        before = spots;
        spots = t;
        for (Map.Entry<String, float[]> e : warmth.entrySet()) {
            float[] v = e.getValue();
            float to = e.getKey().equals(on) ? 1 : 0;
            v[0] += (to - v[0]) * Math.min(1, step * (to > v[0] ? 18 : 9));
        }
    }

    private void choose(String id) {
        if (id == null ? on == null : id.equals(on)) return;
        on = id;
        if (id != null) {
            host.noise("ui.hover", .35f, 1);
            chosen(id);
        }
    }

    /** Something else has just been looked at. */
    protected void chosen(String id) {
    }

    /** This part of the page can be chosen. Says whether it is the one chosen now. */
    protected final boolean spot(String id, float x, float y, float w, float h, Runnable act) {
        return spot(id, x, y, w, h, act, null);
    }

    protected final boolean spot(String id, float x, float y, float w, float h, Runnable act, Runnable second) {
        if (asleep) return false;
        Spot s = new Spot();
        s.id = id;
        s.x = x;
        s.y = y;
        s.w = w;
        s.h = h;
        s.act = act;
        s.second = second;
        spots.add(s);
        return id.equals(on);
    }

    /** 0 to 1: how lately it has been the one chosen, eased. */
    protected final float warm(String id) {
        float[] v = warmth.get(id);
        if (v == null) warmth.put(id, v = new float[1]);
        return v[0];
    }

    /** Puts the choice here, as if by the keys. */
    protected final void look(String id) {
        if (asleep || going >= 0) return;
        on = id;
        byMouse = false;
    }

    private static Spot under(List<Spot> l, float x, float y) {
        for (int i = l.size() - 1; i >= 0; i--) {
            Spot s = l.get(i);
            if (x >= s.x && y >= s.y && x < s.x + s.w && y < s.y + s.h) return s;
        }
        return null;
    }

    public boolean click(float x, float y, int button) {
        Spot s = under(before, x, y);
        if (s == null) return false;
        byMouse = true;
        on = s.id;
        Runnable r = button == 1 ? s.second : s.act;
        if (r != null) r.run();
        return true;
    }

    public void drag(float x, float y) {
    }

    public void drop() {
    }

    public void wheel(int up) {
    }

    /** What is chosen now, used: the enter key. */
    public void use() {
        for (Spot s : before) if (s.id.equals(on)) {
            if (s.act != null) s.act.run();
            return;
        }
        if (on == null) go(DOWN);
    }

    /** The nearest thing that way. */
    public void go(int way) {
        byMouse = false;
        Spot from = null;
        for (Spot s : before) if (s.id.equals(on)) from = s;
        Spot best = null;
        float least = Float.MAX_VALUE;
        for (Spot s : before) {
            if (s == from) continue;
            float d;
            if (from == null) d = s.y * 4 + s.x;
            else {
                // From edge to edge along the way we go, and how far off to the side.
                float along = way == UP ? from.y - s.y - s.h : way == DOWN ? s.y - from.y - from.h : way == LEFT ? from.x - s.x - s.w : s.x - from.x - from.w;
                float side = way < 2 ? Math.max(0, Math.max(s.x - from.x - from.w, from.x - s.x - s.w)) + Math.abs(s.x + s.w / 2 - from.x - from.w / 2) * .15f
                        : Math.max(0, Math.max(s.y - from.y - from.h, from.y - s.y - s.h)) + Math.abs(s.y + s.h / 2 - from.y - from.h / 2) * .3f;
                if (along < -2) continue;
                d = Math.max(0, along) + side * 2.5f;
            }
            if (d < least) {
                least = d;
                best = s;
            }
        }
        if (best != null) choose(best.id);
    }

    /** The escape key. Says whether the page dealt with it itself. */
    public boolean back() {
        return false;
    }

    /** Any other key, by its LWJGL number. Says whether it meant something here. */
    public boolean key(char letter, int code) {
        return false;
    }

    /** Whether a key that is held goes on meaning something here: the arrows, and the one that takes letters back. */
    public boolean repeats(int code) {
        return code == 200 || code == 208 || code == 203 || code == 205 || code == 14;
    }

    /** Whether the game stands still behind it. */
    public boolean stops() {
        return true;
    }

    protected final void later(String noise) {
        host.noise(noise, .6f, 1);
    }
}
