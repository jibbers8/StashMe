package com.hoard.engine.cast;

import com.hoard.engine.model.Model;
import com.hoard.engine.model.Paint;
import com.hoard.engine.model.Pose;

/** Somebody plain, for any kind that has no body of its own. It has two arms, two legs and can make itself understood. */
public final class StandIn implements Role {
    private static final Act[] NONE = new Act[0];
    private final String kind;
    private Model model;

    public StandIn(String kind) {
        this.kind = kind;
    }

    @Override
    public synchronized Model model() {
        if (model != null) return model;
        model = new Model(kind + " (stand-in)", 16);
        final int tone = 0xFF000000 | (kind.hashCode() * 7919 & 0x3F3F3F) + 0x506040;
        final Paint skin = (f, x, y, z, u, v, w, h) -> (x * 7 + y * 13 + z * 5 & 7) == 0 ? tone - 0x101010 : tone, rag = (f, x, y, z, u, v, w, h) -> (y & 3) == 0 ? 0xFF4A3426 : 0xFF5C4230,
                iron = (f, x, y, z, u, v, w, h) -> x == 0 ? 0xFFB8C0C8 : 0xFF8A94A0;
        Model.Bone hip = model.root("hip", 0, 9, 0);
        Model.Bone chest = hip.box(-4, 0, -3, 8, 3, 6, rag).bone("chest", 0, 3, 0).box(-5, 0, -3, 10, 7, 6, rag);
        chest.bone("head", 0, 7, -1).box(-4, 0, -5, 8, 7, 8, (f, x, y, z, u, v, w, h) -> f == Paint.NORTH && v == 3 && (u == 1 || u == 6) ? 0x80FFD040 : skin.at(f, x, y, z, u, v, w, h))
                .box(4, 3, -1, 4, 2, 1, skin).box(-8, 3, -1, 4, 2, 1, skin);
        for (int i = -1; i <= 1; i += 2) {
            String s = i < 0 ? "L" : "R";
            Model.Bone arm = chest.bone("arm" + s, -i * 6.5, 6, 0).box(-1.5, -4, -1.5, 3, 5, 3, skin).bone("hand" + s, 0, -4, 0).box(-1.5, -5, -1.5, 3, 5, 3, skin);
            if (i > 0) arm.bone("weapon", 0, -4, 0).box(-.5, -.5, -11, 1, 2, 11, iron);
            hip.bone("leg" + s, -i * 2.5, 0, 0).box(-1.5, -5, -1.5, 3, 5, 3, rag).bone("foot" + s, 0, -5, 0).box(-1.5, -4, -2.5, 3, 4, 4, rag);
        }
        return model.done();
    }

    @Override
    public Act[] acts() {
        return NONE;
    }

    @Override
    public void pose(Pose p, Motion m) {
        p.clear();
        double speed = Math.hypot(m.forward, m.left), much = Math.min(1, speed / 3) * 42, step = m.walked * 2.6, way = m.forward < 0 ? -1 : 1;
        p.turn("legL", Math.sin(step) * much * way, 0, 0).turn("legR", -Math.sin(step) * much * way, 0, 0).turn("armL", -Math.sin(step) * much * .7, 0, 0);
        p.turn("footL", Math.max(0, Math.cos(step)) * -much, 0, 0).turn("footR", Math.max(0, -Math.cos(step)) * -much, 0, 0);
        p.move("hip", 0, Math.abs(Math.sin(step)) * much / 40 + Math.sin(m.time * 2 + m.seed) * .15, 0);
        p.turn("chest", -6 * m.alert - m.forward * 2, 0, 0).turn("head", 0, -m.lookYaw * .7, 0).turn("head", -m.lookPitch * .6, 0, 0);
        p.turn("armR", 25 + 20 * m.alert, 0, -8).turn("armL", 20 * m.alert, 0, 8).turn("handR", 40 * m.alert, 0, 0);
        if (m.act != null) act(p, m.act, m.actTime, 1);
        if (m.was != null && m.wasLeft > 0) act(p, m.was, m.wasTime, m.wasLeft);
        if (m.aim > 0) p.turn("armL", 80 * m.aim, 0, 0).turn("armR", 60 * m.aim, 40 * m.aim, 0);
        if (m.guard > 0) p.turn("armL", 70 * m.guard, -30 * m.guard, 0);
        double a = Math.toRadians(m.struckYaw);
        p.turn("chest", Math.cos(a) * -35 * m.struck, 0, Math.sin(a) * 30 * m.struck).turn("head", Math.cos(a) * -25 * m.struck, 0, 0);
        p.turn("chest", -30 * m.broken, Math.sin(m.time * 5) * 14 * m.broken, 0).turn("head", -25 * m.broken, 0, Math.sin(m.time * 5) * 12 * m.broken);
        float k = m.moodIn;
        if (m.mood == Motion.SIT || m.mood == Motion.EAT) p.move("hip", 0, -5 * k, 0).turn("legL", 80 * k, 0, 0).turn("legR", 80 * k, 0, 0);
        if (m.mood == Motion.SLEEP) p.move("hip", 0, -6 * k, 0).turn("hip", 84 * k, 0, 0);
        if (m.mood == Motion.TALK) p.turn("armR", 50 * k * Math.max(0, Math.sin(m.time * 6)), 0, 0);
        if (m.mood == Motion.DANCE) p.turn("hip", 0, Math.sin(m.time * 7) * 25 * k, 0).turn("armL", 120 * k, 0, 0).turn("armR", 120 * k, 0, 0);
        if (m.mood == Motion.COWER) p.move("hip", 0, -3 * k, 0).turn("chest", -45 * k, 0, 0).turn("armL", 120 * k, 0, 0).turn("armR", 120 * k, 0, 0);
        p.settle();
    }

    private static void act(Pose p, Act a, float t, float much) {
        float up = Math.min(1, t / (a.strike * .7f)), down = Math.max(0, Math.min(1, (t - a.strike * .85f) / (a.strike * .15f + .06f))), over = Math.max(0, Math.min(1, (t - a.spent) / Math.max(.05f, a.end - a.spent)));
        float raise = (up * 130 - down * 165) * (1 - over) * much;
        p.turn("armR", raise, 0, 0).turn("chest", (up * 14 - down * 40) * (1 - over) * much, (up * -25 + down * 50) * (1 - over) * much, 0);
    }
}
