package com.hoard.game.client;

import com.hoard.engine.gl.Stage;
import com.hoard.engine.land.Places;
import com.hoard.engine.land.Vox;
import com.hoard.engine.model.Coat;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Paint;
import com.hoard.engine.model.Pose;
import com.hoard.game.Hoard;
import com.hoard.rpg.Holds;
import com.hoard.rpg.House;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** All the cloth in the country that says whose it is: on walls, on poles, over towers, and painted on shields. Whose hangs where follows from {@link Holds}. */
public final class Banners implements Eyes.Prop {
    static final Banners I = new Banners();
    /** As far as it is drawn: one is to know from a long way off where one is going. */
    private static final double FAR = 190;
    private static final int ROWS = 6;
    private static final Map<String, Model> MADE = new HashMap<String, Model>();

    private static final class One {
        Places.Place at;
        String how;
        int nth;
        House house;
        Stage.Actor actor;
        float stir = 1;
        boolean seen, known;
    }

    private final List<One> all = new ArrayList<One>();
    private int turn = -1;
    private Object told;
    private float last;

    private Banners() {
    }

    static void register() {
        Eyes.PROPS.add(I);
    }

    /** What the story is now: it is asked again whenever that has changed. */
    private void arrange(com.hoard.rpg.story.Facts facts) {
        if (all.isEmpty()) {
            Map<String, Integer> many = new HashMap<String, Integer>();
            for (Places.Place p : Hoard.places().like("banner ")) {
                String[] w = p.name.split(" ");
                if (w.length < 3) continue;
                One o = new One();
                o.at = p;
                o.how = w[2];
                Integer n = many.get(w[1]);
                o.nth = n == null ? 0 : n;
                many.put(w[1], o.nth + 1);
                all.add(o);
            }
        }
        for (One o : all) {
            House[] h = Holds.of(o.at.name.split(" ")[1], facts);
            House now = h.length == 0 ? null : h[o.nth % h.length];
            if (now == o.house && o.known) continue;
            o.known = true;
            o.house = now;
            o.actor = null;
        }
    }

    @Override
    public void set(Stage s, float partial) {
        int now = com.hoard.game.client.tale.Ours.turn();
        if (now != turn || all.isEmpty()) {
            turn = now;
            arrange(com.hoard.game.client.tale.Ours.TALE);
        }
        hang(s);
    }

    /** The same over the country behind the title, as the last game left it. */
    public static void title(Stage s, com.hoard.rpg.story.Facts facts) {
        if (I.turn != -2 || I.told != facts) {
            I.turn = -2;
            I.told = facts;
            I.arrange(facts);
        }
        I.hang(s);
    }

    private void hang(Stage s) {
        float dt = Math.max(0, Math.min(.25f, s.time - last));
        last = s.time;
        int n = 0;
        for (One o : all) {
            n++;
            double dx = o.at.x - s.x, dz = o.at.z - s.z, far = dx * dx + dz * dz;
            if (far > FAR * FAR || Eyes.behind(s, o.at.x, o.at.z)) continue;
            if (o.actor == null) {
                Model m = model(o);
                if (m == null) continue;
                o.actor = new Stage.Actor(new Pose(m));
                o.actor.at(o.at.x, o.at.y, o.at.z, o.at.yaw);
                o.stir = roofed(o.at) ? .22f : 1;
                o.seen = false;
            }
            // Nobody can see from over there how it moves.
            if (!o.seen || far < 40 * 40 || ((int) (s.time * 20) + n) % 3 == 0) hang(o, s.time + n * 3.7f);
            o.seen = true;
            o.actor.gone = (float) Math.max(0, Math.min(1, (Math.sqrt(far) - FAR + 24) / 22));
            s.actors.add(o.actor);
        }
    }

    /** A pole that the land knows nothing of: beside a fire somebody has lit there, or in the hand of somebody on his way. */
    public static final class Pole {
        private final One o = new One();
        private final float size;
        private double last = -1;

        public Pole(float size) {
            this.size = size;
            o.how = "pole";
        }

        /** There, this way round, with this house's cloth on it. Lowered: 0 it is up, 1 it is down and gone. */
        public void show(Stage s, House h, double x, double y, double z, float yaw, float lowered) {
            double dx = x - s.x, dz = z - s.z, far = dx * dx + dz * dz;
            if (far > FAR * FAR || Eyes.behind(s, x, z)) return;
            o.at = new Places.Place("", x, y, z, yaw, size);
            if (o.actor == null || o.house != h) {
                o.house = h;
                o.actor = new Stage.Actor(new Pose(model(o)));
                last = -1;
            }
            o.actor.at(x, y, z, yaw);
            if (last < 0 || far < 40 * 40 || s.time - last > .12) {
                hang(o, s.time + (float) (x + z));
                if (lowered > 0 && h != null) {
                    // Down the pole it comes, and is rolled up at the foot of it.
                    Pose p = o.actor.pose;
                    for (int j = 0; j <= ROWS; j++) for (int i = 0; i < 3; i++) p.move("c" + j + "." + i, 0, (j * size * .62 * 16 / ROWS) * lowered - size * 12 * lowered, 0);
                    p.settle();
                }
                last = s.time;
            }
            o.actor.gone = (float) Math.max(0, Math.min(1, (Math.sqrt(far) - FAR + 24) / 22));
            s.actors.add(o.actor);
        }
    }

    private static boolean roofed(Places.Place p) {
        for (int y = (int) p.y + 1; y < p.y + 40 && y < 255; y++) if (Vox.of(Hoard.land().cell((int) Math.floor(p.x), y, (int) Math.floor(p.z))).solid) return true;
        return false;
    }

    // ---- how it moves

    /** Wind that comes and goes, 0 to 1, over the whole country at once, and a little later further east. */
    private static float wind(float t, double x) {
        double a = t - x * .03;
        return (float) Math.max(0, Math.min(1, .42 + .3 * Math.sin(a * .31) + .22 * Math.sin(a * .83 + 1) + .12 * Math.sin(a * 1.9)));
    }

    private static void hang(One o, float t) {
        Pose p = o.actor.pose.clear();
        if (o.house != null && !o.how.equals("shield")) {
            float w = wind(t, o.at.x) * o.stir;
            boolean flies = o.how.equals("fly");
            int cols = flies ? 7 : 3, rows = flies ? 2 : ROWS + 1;
            float size = o.at.size * 16;
            for (int j = 0; j < rows; j++) for (int i = 0; i < cols; i++) {
                String b = "c" + j + "." + i;
                if (flies) {
                    // Out from the mast it runs in waves, and hangs a little more the less wind there is.
                    double k = i / 6., a = k * size * .055 * Math.sin(t * (3.2 + w * 2) - i * 1.15 - j * .35) * (.35 + w);
                    p.move(b, -k * k * size * .22 * (1 - w), -k * k * size * .42 * (1 - w), a);
                } else {
                    // Held at the top, free at the foot. It may come out from the wall, and not go into it.
                    double k = j / (double) ROWS, a = k * k * size * .05 * (.3 + w) * (Math.sin(t * 1.25 - j * .85 + i * .5) + .5 * Math.sin(t * 2.3 - j * 1.3 - i * .9));
                    double out = k * size * .05 * w + Math.max(a, o.how.equals("hang") ? -k * 1.2 : -99);
                    p.move(b, Math.sin(t * .9 - j * .5) * k * w * 1.6, out * .22 * k, -out);
                }
            }
        }
        p.settle();
    }

    // ---- what it is made of

    private static Model model(One o) {
        String key = o.how + " " + o.at.size + " " + o.house;
        Model m = MADE.get(key);
        if (m != null) return m;
        m = o.how.equals("fly") ? flag(o.house, o.at.size) : o.how.equals("shield") ? shield(o.house, o.at.size) : cloth(o.house, o.at.size, o.how.equals("pole"));
        if (m != null) MADE.put(key, m.done());
        return m;
    }

    private static Paint cut(int[] p, int wide, int x0, int y0) {
        return (f, x, y, z, u, v, w, h) -> {
            int at = (y0 + v) * wide + x0 + u;
            return at < 0 || at >= p.length || x0 + u >= wide ? 0 : p[at];
        };
    }

    private static final Coat OAK = Coat.shaft(Coat.ramp(0x6B4A2C)), IRON = Coat.plate(Coat.ramp(0x4A4C58)), BRASS = Coat.plate(Coat.ramp(0xB98A3A));

    /** From its pole down, or if it has one of its own, standing. Faces north. */
    private static Model cloth(House h, float size, boolean stands) {
        Model m = new Model("banner", 16);
        float drop = stands ? size * .62f : size;
        int high = Math.round(drop * 16 / ROWS) * ROWS, wide = drop >= 12 ? Math.round(drop * .45f) * 16 : drop >= 9 ? 64 : drop >= 6.5 ? 48 : drop >= 3.6 ? 32 : 20, top = stands ? Math.round(size * 16) - 6 : 0;
        Model.Bone r = m.root("root", 0, top, 0);
        Coat cap = h == House.MARROW || h == House.LEAVINGS || h == null ? IRON : BRASS;
        if (stands) {
            r.box(-1, -top, -1, 2, top + 9, 2, OAK).box(-1.5, 9, -1.5, 3, 3, 3, cap).box(-2, -top, -2, 4, 2, 4, IRON);
            r.box(-wide / 2. - 3, 0, -2, wide + 6, 2, 2, OAK);
        } else r.box(-wide / 2. - 3, 0, -1, wide + 6, 2, 2, OAK);
        for (int i = -1; i <= 1; i += 2) r.box(i * (wide / 2. + 3.5) - 1.5, -.5, stands ? -2.5 : -1.5, 3, 3, 3, cap);
        // Nobody's any longer: the pole, and a rag that was nailed on too well.
        int[] p = h == null ? rag(wide, high) : h.cloth(wide, high);
        Model.Bone[][] b = new Model.Bone[ROWS + 1][3];
        float z = stands ? -2.6f : -1.3f;
        for (int j = 0; j <= ROWS; j++) for (int i = 0; i < 3; i++) b[j][i] = r.bone("c" + j + "." + i, wide / 2. - i * wide / 2., 1 - j * high / (double) ROWS, z);
        // It is looked at from the north, where its left side is our east.
        for (int j = 0; j < ROWS; j++) for (int i = 0; i < 2; i++)
            m.sheet(wide / 2, high / ROWS, cut(p, wide, i * wide / 2, j * high / ROWS), b[j][i], 0, 0, 0, b[j + 1][i], 0, 0, 0, b[j + 1][i + 1], 0, 0, 0, b[j][i + 1], 0, 0, 0);
        return m;
    }

    private static int[] rag(int wide, int high) {
        int[] p = new int[wide * high];
        for (int y = 0; y < high / 5; y++) for (int x = 0; x < wide; x++) {
            int k = x * 7919 >> 4 & 15;
            if (y < high / 16 + k / 5 && (x < wide * .3 || x > wide * .78)) p[y * wide + x] = (x + y & 1) == 0 ? 0xFF6E6258 : 0xFF645950;
        }
        return p;
    }

    /** Flying from the top of a mast that is there already, to its west side as the model lies. */
    private static Model flag(House h, float size) {
        if (h == null) return null;
        Model m = new Model("flag", 16);
        int wide = Math.round(size * 16 / 6) * 6, high = Math.round(wide * .44f);
        Model.Bone r = m.root("root", 0, 0, 0);
        int[] p = h.flag(wide, high);
        Model.Bone[][] b = new Model.Bone[2][7];
        for (int j = 0; j < 2; j++) for (int i = 0; i < 7; i++) b[j][i] = r.bone("c" + j + "." + i, -i * wide / 6. - 1, -2 - j * high, 0);
        for (int i = 0; i < 6; i++) m.sheet(wide / 6, high, cut(p, wide, i * wide / 6, 0), b[0][i], 0, 0, 0, b[1][i], 0, 0, 0, b[1][i + 1], 0, 0, 0, b[0][i + 1], 0, 0, 0);
        return m;
    }

    /** Eleven by thirteen, rounded to a point, with an iron rim; larger by being nearer to whoever carved it. */
    private static Model shield(House h, float size) {
        if (h == null) return null;
        Model m = new Model("shield", 13 / size);
        Model.Bone r = m.root("root", 0, 0, 0);
        int[] in = {5, 6, 6, 6, 6, 6, 6, 6, 5, 5, 4, 3, 1};
        Coat rim = Coat.plate(Coat.ramp(h == House.GILDED ? 0xB98A3A : 0x565B6B)), field = Coat.flat(Coat.ramp(h.field));
        for (int j = 0; j < 13; j++) {
            int y = 12 - j, n = in[j];
            final int row = j;
            r.box(-n - .5, y, -1, n * 2 + 1, 1, 1, rim);
            if (j > 0 && j < 12 && n > 1) r.box(-n + .5, y, -2, n * 2 - 1, 1, 1, (Paint) (f, x, yy, z, u, v, w, hh) -> {
                int i = u - (n - 1) + 4, k = row - 2;
                int c = f == Paint.NORTH && i >= 0 && i < 9 && k >= 0 && k < 9 ? h.ink(h.arms[k].charAt(i)) : 0;
                return c != 0 ? c : field.at(f, x, yy, z, u, v, w, hh);
            });
        }
        return m;
    }
}
