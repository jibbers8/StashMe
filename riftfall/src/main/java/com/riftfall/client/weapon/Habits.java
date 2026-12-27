package com.riftfall.client.weapon;

import com.riftfall.client.ClientState;

/**
 * What the living half of each weapon does by itself. Parts are found by name, as tools/riftart/weapons.py gives them: eyes open on a crit, veins fill
 * with whatever the weapon is holding, leaves trail behind a swing, and the rest of it breathes.
 */
final class Habits {
    /** How wide awake each rarity is when nothing is going on. */
    private static final float[] AWAKE = {.0f, .16f, .6f, .85f}, EMBERS = {.0f, .12f, .28f, .5f};

    private Habits() {}

    /** h is null for a weapon that nobody is holding. */
    static void pose(Mesh m, Look k, int tier, Hands h) {
        m.reset();
        float t = ClientState.now() + (h == null ? 0 : h.id * 13), fill = h == null ? 0 : h.fill();
        float open = AWAKE[tier] + (h == null ? 0 : (1 - AWAKE[tier]) * h.stare());
        // Blinks, now and then two at once.
        float blink = t % 97;
        if (blink < 6 && open < .95f) open *= Math.abs(blink - 3) / 3;
        float breath = Pose.sin(t * .09f), beat = Math.max(0, Pose.sin(t * .18f)), bend = h == null ? 0 : h.whip(), hum = h == null ? 0 : h.hum();
        for (int i = 0; i < m.parts.size(); i++) {
            Mesh.Part p = m.parts.get(i);
            String n = p.name;
            if (n.startsWith("vein")) vein(p, n, k, tier, fill, t);
            else if (n.endsWith("_u") || n.endsWith("_d")) lid(p, n, k, open, h);
            else if (n.startsWith("leaf") || n.startsWith("pane") || n.startsWith("husk") || n.startsWith("sepal") && k != Look.GRAVEHAMMER) {
                p.rx = .05f * Pose.sin(t * .11f + i) + bend * .5f;
                p.rz = .04f * Pose.sin(t * .083f + i * 2.1f);
            } else if (n.equals("needle")) p.rx = -4.4f * Math.min(1, fill) + .08f * Pose.sin(t * (1 + 2 * fill));
            else if (n.equals("lung")) {
                // A bellows: what goes out of the spout has to come from somewhere.
                float squeeze = h == null ? 0 : h.jolt();
                p.sz = 1 + .06f * breath - .5f * squeeze;
                p.sx = p.sy = 1 - .02f * breath + .08f * squeeze;
            } else if (n.equals("lid")) p.rx = -.16f * Math.max(0, fill - .6f) / .4f * (.7f + .3f * Pose.sin(t * 1.9f));
            else if (n.equals("pod") || n.equals("sac") || n.equals("sponge") || n.equals("clock") || n.startsWith("jar")) {
                p.size(1 + .045f * breath);
                p.rx = bend * .25f;
            } else if (n.startsWith("petal")) p.rx = -(.12f + .1f * breath + tier * .05f) - 1.15f * Math.max(hum, h == null ? 0 : h.jolt());
            else if (n.equals("veil")) {
                p.sx = p.sz = 1 + .05f * breath + .35f * hum;
                p.ry = t * .01f;
            } else if (n.startsWith("sepal") || n.startsWith("bloom")) p.rx = -.07f * breath - .3f * fill;
            else if (n.startsWith("blade") && k == Look.FROSTBRAND) p.rx = -.05f * breath - .35f * fill + bend * .3f;
            else if (n.equals("blade2")) p.rx = .10f * breath + bend * .5f + (h != null && h.cutting() > 0 ? .3f : 0);
            else if (n.equals("arm2")) p.rx = -.05f * breath + (h != null && (h.holding() || h.riposte) ? 1.15f : 0);
            else if (n.startsWith("fan")) p.rx = -.04f * breath - .3f * beat * fill;
            else if (n.startsWith("ray")) {
                p.sy = 1 + .05f * Pose.sin(t * .13f + p.number) + .22f * fill;
                p.light = .55f + .45f * Math.max(fill, .5f + .5f * Pose.sin(t * .13f + p.number));
            } else if (n.startsWith("wheel")) p.rx = k == Look.GALEBOW && h != null ? h.drawn() * 2.2f : 0;
            else if (n.equals("spark")) {
                p.ry = t * .16f;
                p.y = -.7f * Pose.sin(t * .1f);
                p.size(1 + .5f * fill);
            } else if (n.startsWith("lamp")) {
                p.rx = bend * .8f + .06f * Pose.sin(t * .07f + p.number * 2);
                p.rz = .07f * Pose.sin(t * .053f + p.number);
            } else if (n.startsWith("shed")) p.light = .7f + .3f * Pose.sin(t * .2f - p.number);
            else if (n.equals("wheel")) p.ry = t * .004f + fill * 2;
            else if (n.startsWith("limb") && h != null) p.rx = (n.endsWith("U") ? 1 : -1) * .22f * Math.min(1, h.drawn());
            else if (n.equals("glow_stop")) p.light = h != null && h.holding() ? 1 : .55f + .1f * breath;
            else if (n.equals("glow_go")) p.light = h != null && h.riposte ? 1 : .5f + .1f * breath;
        }
        if (k == Look.FROSTBRAND)
            for (int i = 0; i < m.parts.size(); i++) if (m.parts.get(i).name.equals("wheel")) m.parts.get(i).ry = t * .004f + fill * 2;
    }

    /** Lit up to where it is full, with a pulse running along whatever is not. */
    private static void vein(Mesh.Part p, String n, Look k, int tier, float fill, float t) {
        int of = k == Look.GALEBOW ? 3 : k == Look.TWIN_FANGS || k == Look.STARWAND ? 5 : k == Look.STORM_MACE ? new int[]{3, 4, 4, 5}[tier] : k == Look.GRAVEHAMMER || k == Look.SOUL_SCYTHE ? 7 : 6;
        float here = Math.max(0, Math.min(1, fill * of - p.number)), run = t * .22f % (of + 9) - p.number;
        float pulse = run > 0 && run < 2 ? 1 - Math.abs(run - 1) : 0;
        p.light = Math.max(here * (fill >= .99f ? .85f + .15f * Pose.sin(t * 1.1f) : 1), EMBERS[tier] + pulse * (.25f + .15f * tier));
    }

    private static void lid(Mesh.Part p, String n, Look k, float open, Hands h) {
        if (n.startsWith("stop")) open = h != null && (h.holding() || h.riposte) ? 1 : open;
        else if (n.startsWith("go")) open = h != null && h.riposte ? 1 : open * .8f;
        p.sy = 1 - .93f * open;
    }
}
