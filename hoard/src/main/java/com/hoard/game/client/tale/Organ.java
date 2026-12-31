package com.hoard.game.client.tale;

import com.hoard.engine.gl.Stage;
import com.hoard.engine.land.Places;
import com.hoard.engine.model.Pose;
import com.hoard.game.Hoard;
import com.hoard.game.client.Noises;
import com.hoard.game.client.ui.Hold;
import com.hoard.game.client.ui.Window;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;

import java.util.ArrayList;
import java.util.List;

/** The lowest pipe goes back into Saint Orrin's organ, one key goes down, and something under the water knows the note. */
final class Organ implements Hold.Scene {
    private static final float SET = 1.5f, PRESS = 2.4f, NOTE = PRESS + .9f, STILL = PRESS + 3.8f, ANSWER = PRESS + 4.9f, ALL = ANSWER + 3.2f;
    private final double x, y, z, dx, dz, px, py, pz;
    private final Stage.Actor pipe = new Stage.Actor(new Pose(Props.of("item.pipe")).clear());
    private final float pipeYaw;
    private final List<Stage.Ring> rings = new ArrayList<Stage.Ring>();
    private final double wetX, wetZ;
    private float t, next = NOTE;
    private int did;
    private boolean sent;

    private Organ(Places.Place at) {
        x = at.x;
        y = at.y;
        z = at.z;
        double yaw = Math.toRadians(at.yaw);
        dx = -Math.sin(yaw);
        dz = Math.cos(yaw);
        Places.Place gap = Hoard.places().one("organ pipe"), lair = Hoard.places().one("lair dirge");
        px = gap == null ? x + dx * 1.6 : gap.x;
        py = gap == null ? y + 1 : gap.y;
        pz = gap == null ? z + dz * 1.6 : gap.z;
        pipeYaw = gap == null ? at.yaw + 180 : gap.yaw;
        boolean apart = lair != null && Math.hypot(lair.x - x, lair.z - z) > 6;
        wetX = apart ? lair.x : x - dx * 14;
        wetZ = apart ? lair.z : z - dz * 14;
    }

    static void begin() {
        Places.Place at = Hoard.places().one("organ");
        if (at == null) Ours.send("touch", "id", "organ");
        else Hold.take(new Organ(at));
    }

    /** Once each, as the time for it comes. */
    private boolean now(int n, float when) {
        if (did != n || t < when) return false;
        did++;
        return true;
    }

    @Override
    public void look(Stage s, float step) {
        t += step;
        if (now(0, SET - .35f)) Noises.at("guard", px, py + 1, pz, .8f, .7f);
        if (now(1, PRESS)) Noises.at("organ.note", px, py + 2, pz, 1, 1);
        if (now(2, ANSWER)) Noises.at("organ.answer", wetX, y, wetZ, 1, 1);

        // It is let down into its place, and gives a little when it is home.
        float down = Math.min(1, t / SET), in = down * down * (3 - 2 * down);
        float sounding = t < NOTE || t > STILL ? 0 : Math.min(1, Math.min((t - NOTE) * 4, (STILL - t) * 1.1f));
        double shake = sounding * .012 * Math.sin(t * 61);
        s.actors.add(pipe.at(px + shake * dz, py + 7 * (1 - in), pz - shake * dx, pipeYaw));

        // The water has it before the ear does: rings from the foot of the case, and then from everywhere.
        if (t >= NOTE && t < STILL && t >= next) {
            next += .34f;
            rings.add(new Stage.Ring(px - dx * .8, pz - dz * .8, s.time, .9f));
            for (int i = 0; i < 3; i++) {
                double a = (rings.size() * 2.39996 + i * 2.1) % (Math.PI * 2), d = 3 + (rings.size() * 1.7 + i * 5) % 13;
                rings.add(new Stage.Ring(x - dx * 7 + Math.cos(a) * d, z - dz * 7 + Math.sin(a) * d, s.time, .3f));
            }
        }
        // And one, a good deal bigger, that is not ours.
        if (t >= ANSWER && next < ANSWER) next = ANSWER;
        if (t >= ANSWER && t >= next) {
            next += .5f;
            rings.add(new Stage.Ring(wetX, wetZ, s.time, 1));
        }
        for (int i = rings.size() - 1; i >= 0; i--) if (s.time - rings.get(i).began > 4) rings.remove(i);
        s.rings.addAll(rings);
        s.dark = Math.max(s.dark, .16f * sounding);
        // Every candle in the place lies over flat while it lasts, and trembles.
        s.hush = Math.max(s.hush, sounding * (.88f + .12f * (float) Math.sin(t * 23)));

        // The whole height of it first, going home; then the keys, with the sun behind them; and when it has stopped, round, to where the answer comes from.
        float keys = Camera.smooth((t - PRESS + .7f) / 1.5f), turn = Camera.smooth((t - STILL - .3f) / 1.1f);
        double back = 8.5 + (3.2 - Math.min(.8, Math.max(0, t - PRESS) * .2) - 8.5) * keys, side = 1.2 * keys;
        double cx = x - dx * back + dz * side, cz = z - dz * back - dx * side, cy = y + 2.3;
        double free = Camera.clear(x, y + 1.9, z, cx, cy, cz), far = Math.sqrt((cx - x) * (cx - x) + (cz - z) * (cz - z) + .16);
        double k = Math.min(1, Math.max(.05, free / far));
        cx = x + (cx - x) * k;
        cz = z + (cz - z) * k;
        cy = y + 1.9 + (cy - y - 1.9) * k;
        double lx = px + (x + dx * 3 - px) * keys, ly = py + 6.5 + (y + 4.2 - py - 6.5) * keys, lz = pz + (z + dz * 3 - pz) * keys;
        double tx = lx + (wetX - lx) * turn, ty = ly + (y + .4 - ly) * turn, tz = lz + (wetZ - lz) * turn;
        // Looked round the near side, never through the middle of ourselves.
        double bend = Math.sin(turn * Math.PI) * 5;
        Camera c = new Camera().at(cx, cy, cz).towards(tx + dz * bend, ty, tz - dx * bend);
        c.fov = 66 - 14 * turn;
        float ease = Math.min(Camera.smooth(t / .9f), 1 - Camera.smooth((t - ALL + .7f) / .7f));
        c.ease(s, ease);
        s.roll += (float) (Math.sin(t * 53) * .16 * sounding);
        s.hands.clear();
        s.bars = Math.max(s.bars, ease * .6f);
    }

    @Override
    public void draw(Window w, float step) {
    }

    @Override
    public void tick() {
        // We are turned to face her by the time we have our own eyes back.
        EntityPlayerSP p = Minecraft.getMinecraft().thePlayer;
        if (p != null && t > ANSWER && !sent) {
            sent = true;
            p.rotationYaw = p.prevRotationYaw = (float) Math.toDegrees(Math.atan2(-(wetX - p.posX), wetZ - p.posZ));
            p.rotationPitch = p.prevRotationPitch = 4;
            // Only now, so that whoever leaves in the middle of it still has the pipe in the bag.
            Ours.send("touch", "id", "organ");
        }
    }

    @Override
    public boolean over() {
        return t >= ALL;
    }
}
