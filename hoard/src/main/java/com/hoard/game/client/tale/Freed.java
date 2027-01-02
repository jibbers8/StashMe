package com.hoard.game.client.tale;

import com.hoard.engine.gl.Stage;
import com.hoard.engine.glass.Big;
import com.hoard.engine.glass.Inks;
import com.hoard.engine.glass.Letters;
import com.hoard.engine.land.Places;
import com.hoard.game.Hoard;
import com.hoard.game.client.Hedges;
import com.hoard.game.client.Music;
import com.hoard.game.client.Noises;
import com.hoard.game.client.ui.Hold;
import com.hoard.game.client.ui.Window;
import com.hoard.rpg.Locks;

import org.lwjgl.input.Keyboard;

import java.util.List;

/** What a dragon took goes home, and we watch it go: a few looks at the country while it happens to all of it at once. */
class Freed implements Hold.Scene {
    /** One look: from a mark, so far above it and to the side, turning and moving slowly, for so many seconds. */
    static final class Shot {
        final double x, y, z, toX, toY, toZ;
        final float yaw, pitch, turn, tilt, fov, long_;

        Shot(double x, double y, double z, double toX, double toY, double toZ, double yaw, double pitch, double turn, double tilt, double fov, double seconds) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.toX = toX;
            this.toY = toY;
            this.toZ = toZ;
            this.yaw = (float) yaw;
            this.pitch = (float) pitch;
            this.turn = (float) turn;
            this.tilt = (float) tilt;
            this.fov = (float) fov;
            long_ = (float) seconds;
        }
    }

    protected final String who;
    protected final List<Shot> shots = new java.util.ArrayList<Shot>();
    protected float t;
    private float all;
    /** How long we look at something else before the country has any of it. */
    private float before;
    private String word = "", under = "";
    private int beacons;
    private float skip;
    /** Those that look at a beacon. */
    private final List<Shot> lit = new java.util.ArrayList<Shot>();

    Freed(String who) {
        this.who = who;
        Sky.coming = who;
        Sky.come = 0;
        // A road that opens is no triumph: somebody has just been judged for it.
        if (!who.equals("sorrel") && !who.equals("siege")) Music.only(who.equals("dawn") ? "dawn" : "freed");
        if (who.equals("hawthorn")) {
            word = "Spring";
            under = "Nobody had asked for it";
            Places.Place l = Hoard.places().one("lair hawthorn");
            add(l.x + 26, l.y + 24, l.z + 20, 0, 9, 0, 135, 28, 14, -10, 62, 5.5);
            add(l.x - 60, l.y + 72, l.z - 10, -70, 14, -8, 95, 26, 4, -6, 66, 6);
            add("sight vale", -2, 5, 0, -5, 3, 0, 94, 5, 4, 0, 60, 5.5);
        } else if (who.equals("dirge")) {
            word = "The Dead";
            under = Ours.TALE.flag("dead.sworn") ? "All but forty" : "All of them";
            if (Muster.stands()) {
                // First those in the nave, who are the reason for it: their faces, and then from behind them, against the window.
                boolean sworn = Ours.TALE.flag("dead.sworn");
                double[] f = Muster.front();
                add(f[0] - 3, f[1] + 2.3, f[2] + 5.5, 1.2, -.2, -1.5, -108, 6, 16, -2, 58, sworn ? 4.6 : 5.4);
                if (sworn) add(f[0] + 27.5, f[1] + 1.5, f[2] + 3.4, .6, .3, .6, 97, 0, 8, -3, 60, 8.4);
                else add(f[0] + 26, f[1] + 3.4, f[2] + 4, -2, 2.5, -1, 98, 3, -4, -18, 64, 7.6);
                for (Shot s : shots) before += s.long_;
                Muster.told(sworn);
            }
            add("sight sallows", 0, 5, 0, 0, 3, 8, 172, -2, 8, -12, 66, 6);
            Places.Place l = Hoard.places().one("lair dirge");
            add(l.x + 70, l.y + 34, l.z + 30, -6, 12, 0, 110, 0, -8, -20, 68, 6);
            // And those we know by name, from where the queue was.
            if (Ours.TALE.step("dead") < 0 || Ours.TALE.step("dead") > 2) {
                add("person quill", 10, 3, 5.5, -1.5, 1, 0, 106, 19, -3, -14, 62, 6.5);
                named = shots.size() - 1;
            }
            add("sight vale", 0, 6, 0, 0, 2, 0, 120, -10, 14, -18, 70, 6);
        } else if (who.equals("kiln")) {
            word = "Fire";
            under = Ours.TALE.flag("kiln.loose") ? "It was his. He left it behind" : "It went home without him";
            // The one above his door, then the town, where there is something on the boil at last, then the castle's own.
            for (String[] s : new String[][]{{"beacon 3", "4"}, {"beacon 1", "5"}}) {
                if (s[0].equals("beacon 1")) add("sight square", 0, 1, 0, 0, 2.4, 0, 84, 0, 10, -8, 64, 4.5);
                Places.Place b = Hoard.places().one(s[0]);
                Places.Place c = Hoard.places().one("hearth 3");
                if (b == null) continue;
                // From behind it, looking over it towards the castle; the castle's own from the east, against the sun.
                double dx = c.x - b.x, dz = c.z - b.z, d = Math.sqrt(dx * dx + dz * dz);
                if (s[0].equals("beacon 1")) {
                    dx = -1;
                    dz = .25;
                    d = 1;
                }
                double yaw = Math.toDegrees(Math.atan2(-dx, dz));
                add(b.x - dx / d * 13 + dz / d * 4, b.y + 5, b.z - dz / d * 13 - dx / d * 4, 0, 1.2, 0, yaw + 12, 9, -5, 1, 60, Double.parseDouble(s[1]));
                lit.add(shots.get(shots.size() - 1));
            }
        }
        // What stood in our way: the ring and the token open two roads at once, and what the Gilded came out of goes when they do.
        if (who.equals("sorrel")) {
            over(Locks.BRAMBLES, 455, 735, 0, -1, "The brambles know the ring", "You can walk down into the Sallows");
            over(Locks.IRON, 526, 291, 0, 1, "The iron knows the token", "You can walk up to Kilnhall");
        } else if (who.equals("siege")) over(Locks.LIGHT, 265, 500, 1, 0, "There is nobody left to hold it", "You can walk out to the Westering");
        for (Shot s : shots) all += s.long_;
        until = opens.isEmpty() ? all : 0;
    }

    /** What opens, when we look at it, and what there is to say about it: the last looks there are, one for each. */
    private final List<Locks> opens = new java.util.ArrayList<Locks>();
    private final List<String[]> says = new java.util.ArrayList<String[]>();
    private int gone;
    /** How long there is room for the word itself. */
    private final float until;
    /** Which look is at the dead we have talked to. */
    private int named = -1;
    /** The look that is on, for how long it has been kept dark, and whether it still is: until its country is there to be seen. */
    private int shot = -1;
    private float waited;
    private boolean holds;

    /** When the look at the so manieth of them begins. */
    private float from(int i) {
        float at = 0;
        for (int k = 0; k < shots.size() - opens.size() + i; k++) at += shots.get(k).long_;
        return at;
    }

    /** From our side of the line, low, and a little past the one who would be standing there. */
    private void over(Locks l, double x, double z, int outX, int outZ, String says, String where) {
        double cx = x + outX * 15 + outZ * 5, cz = z + outZ * 15 - outX * 5, y = Math.max(Hedges.top(cx, cz), Hedges.top(x, z)) + 4.5;
        add(cx, y, cz, -outX * 5, .8, -outZ * 5, Math.toDegrees(Math.atan2(cx - x, z - cz)), 15, 5, -6, 64, 7.5);
        opens.add(l);
        this.says.add(new String[]{says, where});
    }

    protected void add(double x, double y, double z, double dx, double dy, double dz, double yaw, double pitch, double turn, double tilt, double fov, double seconds) {
        shots.add(new Shot(x, y, z, x + dx, y + dy, z + dz, yaw, pitch, turn, tilt, fov, seconds));
    }

    protected void add(String mark, double x, double y, double z, double dx, double dy, double dz, double yaw, double pitch, double turn, double tilt, double fov, double seconds) {
        Places.Place p = Hoard.places().one(mark);
        if (p != null) add(p.x + x, p.y + 1.6 + y, p.z + z, dx, dy, dz, yaw, pitch, turn, tilt, fov, seconds);
    }

    /** How far the country has got with it, so many seconds in. */
    protected float come(float t) {
        if (who.equals("hawthorn")) {
            // How far the edge has got, in blocks: slowly in the looks from above, past us in the one over the vale, and away to the sea.
            double far = t < 11.5f ? 245 * Math.pow(t / 11.5, 1.5) : 245 + 15 * (t - 11.5) * (t - 11.5);
            return (float) Math.min(1, Math.sqrt(far / 1300));
        }
        if (who.equals("dirge")) return Math.max(0, Math.min(1, (t - before) / 26));
        // Each beacon as we come to it.
        float at = t;
        for (int i = 0; i < shots.size(); at -= shots.get(i++).long_)
            if (at < shots.get(i).long_) return (i + Camera.smooth(Math.max(0, Math.min(1, (at - .7f) / .9f)))) / shots.size();
        return 1;
    }

    /** On with it, and faster for whoever has seen it. */
    protected void hurry(float step) {
        t += step * (skip > .4f ? 9 : 1);
        skip = Keyboard.isKeyDown(Keyboard.KEY_SPACE) ? skip + step : 0;
    }

    protected void hint(Window w, boolean now) {
        if (!now && skip <= .05f) return;
        String s = "Hold Space to hurry";
        Letters.PLAIN.rimmed(w, s, w.wide - Letters.PLAIN.width(s) - 10, w.high - 14, Inks.alpha(Inks.DIM, .6f));
    }

    @Override
    public void look(Stage s, float step) {
        hurry(step);
        if (t < before) Muster.at(t);
        Sky.come = Math.max(Sky.come, come(t));
        float at = t;
        if (gone < opens.size() && t > from(gone) + .9f) Hedges.goes(opens.get(gone++));
        for (int i = 0; i < shots.size(); i++) {
            Shot o = shots.get(i);
            if (at > o.long_ && i < shots.size() - 1) {
                at -= o.long_;
                continue;
            }
            float k = Math.min(1.2f, at / o.long_), e = k;
            s.x = o.x + (o.toX - o.x) * e;
            s.y = o.y + (o.toY - o.y) * e;
            s.z = o.z + (o.toZ - o.z) * e;
            s.yaw = o.yaw + o.turn * e;
            s.pitch = o.pitch + o.tilt * e;
            s.fov = o.fov;
            if (i != shot) {
                shot = i;
                waited = 0;
                holds = !com.hoard.game.client.Eyes.shut;
            }
            // What is built is known only of the last picture drawn, so one at least is dark.
            if (holds && (waited == 0 || waited < 2 && !com.hoard.game.client.Eyes.built())) {
                waited += Math.max(step, .001f);
                // Never back into the one before it, or the two of them take turns and neither is ever built.
                t -= Math.min(step, at * .9f);
                s.dark = 1;
                break;
            }
            holds = false;
            if (i == named) Folk.rise();
            // A blink between one look and the next.
            s.dark = Math.max(s.dark, 1 - Math.min(1, Math.min(at * 3.2f, i == shots.size() - 1 ? 1 : (o.long_ - at) * 3.2f)));
            if (beacons <= i && lit.contains(o) && at > .8f && t < until) {
                beacons = i + 1;
                Noises.near("beacon", 1, .9f + i * .04f);
            }
            break;
        }
        s.hands.clear();
        s.roll = s.hurt = s.grey = 0;
        s.bars = 1;
        if (t > all - .7f) s.dark = Math.max(s.dark, Math.min(1, (t - all + .7f) / .6f));
    }

    @Override
    public void draw(Window w, float step) {
        hint(w, t > 6 && t < 11);
        for (int i = 0; i < opens.size(); i++) {
            float from = from(i), to = from(i + 1);
            if (t <= from || t > to) continue;
            String says = this.says.get(i)[0], where = this.says.get(i)[1];
            float b = Math.max(0, Math.min(1, Math.min((t - from - 1.8f) * 1.2f, (to - .9f - t) * 1.6f)));
            if (b <= 0) return;
            int low = w.high - w.high / 5 - 20;
            w.push(0, 0, b);
            Letters.QUILL.rimmed(w, says, (w.wide - Letters.QUILL.width(says)) / 2, low, Inks.PALE);
            Letters.PLAIN.rimmed(w, where, (w.wide - Letters.PLAIN.width(where)) / 2, low + 18, Inks.DIM);
            w.pop();
            return;
        }
        float a = Math.max(0, Math.min(1, Math.min((t - before - 1.6f) * .8f, (until - 1.2f - t) * 1.2f)));
        if (a <= 0 || word.isEmpty()) return;
        int len = Letters.QUILL.width(word) * 2, y = w.high - w.high / 5 - 34;
        w.push(0, 0, a);
        Big.rimmed(w, word, (w.wide - len) / 2f, y, Inks.PALE);
        Letters.PLAIN.rimmed(w, under, (w.wide - Letters.PLAIN.width(under)) / 2, y + 32, Inks.alpha(Inks.DIM, Math.max(0, Math.min(1, t - before - 2.8f))));
        w.pop();
    }

    @Override
    public void tick() {
        if (over()) end();
    }

    /** We have our own eyes back: whatever is after us may be after us again, in a moment. */
    static void up() {
        com.hoard.game.net.Wire.toServer("up", new net.minecraft.nbt.NBTTagCompound());
    }

    protected void end() {
        up();
        Music.only(null);
        if (Sky.coming.equals(who) && !who.equals("dirge")) Sky.coming = "";
        else after = true;
    }

    /** The lanterns are still on their way up when we have our own eyes back. */
    static boolean after;

    static void late(float step) {
        if (!after) return;
        Sky.come = Math.min(1, Sky.come + step / 26);
        if (Sky.come >= 1) {
            Sky.coming = "";
            after = false;
        }
    }

    @Override
    public boolean over() {
        return t > all;
    }
}
