package com.riftfall.entity;

import com.riftfall.core.City;
import com.riftfall.core.Shape;
import com.riftfall.run.RunPlayer;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.EnumParticleTypes;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/**
 * Matron plays nursery games, and all of them are about where you put yourself. Her copies of you walk where you have just walked, so
 * the floor is only as clear as you have left it. When her hands are over her face you may move, and when they come away you may not.
 * The mobile comes down and is walked round with, and being tucked in is safe until the last corner.
 *
 * <p>The ticks here and those in client/render/Matron and MatronProps have to agree.
 */
public final class MatronBrain extends BossBrain {
    /** The colours of the marks also say which game it is: a copy setting out, one coming back the same way, and hands off the eyes. */
    public static final int COPY = 0xFFB3A2, BACK = 0xFFB3A3, STILL = 0x6C8CFF, MOBILE = 0xFFD84E, SHEET = 0xF0E8D8;
    /** Before a copy sets out, and the blocks it covers in a tick after that. */
    public static final int WAKE = 28;
    public static final double PACE = .5;
    /** Her hands come away from her eyes at the first of these and at every one of the second after it, for so long. */
    public static final int LOOK = 34, AGAIN = 36, STARE = 8;
    /** How long a hand takes to come down. */
    public static final int PAT = 20;
    /** The mobile: warning, arms, and how far out it gets. */
    public static final int LOWER = 24, BOOMS = 4;
    private static final double BOOM = 10, FAR = 6.6;
    /** Where everybody has been, one step every so many ticks, latest first. */
    private static final int STEP = 4, STEPS = 26;

    private static final Runnable NOTHING = new Runnable() {
        @Override
        public void run() {}
    };

    private final Map<RunPlayer, double[]> trails = new IdentityHashMap<RunPlayer, double[]>();
    private int swing;
    private boolean told;

    MatronBrain(EntityRiftMob mob) {
        super(mob);
    }

    // ---- what is heard and said

    @Override
    protected void changing() {
        cue(1, "boss.matron.hurt", 2.4f, .8f);
        cue(8, "boss.matron.hush", 2.4f, .8f);
        for (int i = 0; i < 8; i++) cue(14 + i * 3, "boss.matron.latch", 1.8f, .8f + i * .06f);
        cue(36, "boss.matron.servo", 2.4f, .6f);
        cue(CHANGE_BLOW - 2, "boss.matron.scream", 3, 1);
        cue(CHANGE_BLOW + 10, "boss.matron.tune", 2, .7f);
    }

    @Override
    protected String changeLine() {
        return "Somebody is overtired.";
    }

    @Override
    protected void arriving(int t) {
        if (t == 4) own("boss.matron.tune", 2, 1);
        if (t == 26 || t == 34 || t == 42) own("boss.matron.latch", 1.6f, 1 + (t - 26) * .01f);
        if (t == 46) own("boss.matron.servo", 2.2f, .8f);
        if (t == 74) tell("There you are, %n.", "We have been growing you for weeks.");
        if (t == 80) own("boss.matron.coo", 2.4f, 1);
    }

    @Override
    protected void dying(int t) {
        if (t == 2) own("boss.matron.hurt", 2.6f, .7f);
        if (t == 20) own("boss.matron.tune", 2, .55f);
        if (t == 44) own("boss.matron.servo", 2, .5f);
        if (t == 62) own("boss.matron.flump", 2.2f, .8f);
        if (t == 74) tell("", "Sleep well, %n. The other ones are already down.");
        if (t == 80 || t == 90) own("boss.matron.pat", 1.4f, .8f);
        if (t == 98) own("boss.matron.hush", 2, .7f);
    }

    // ---- getting about

    @Override
    public void tick() {
        if (swing > 0) swing--;
        if (run.time % STEP == 0)
            for (RunPlayer p : run.fighters()) {
                double[] t = trails.get(p);
                double x = p.entity().posX, z = p.entity().posZ;
                // Somebody who was carried off somewhere did not walk it.
                if (t == null || Math.hypot(t[0] - x, t[1] - z) > 7) {
                    trails.put(p, t = new double[STEPS * 2]);
                    for (int i = 0; i < STEPS; i++) {
                        t[i * 2] = x;
                        t[i * 2 + 1] = z;
                    }
                } else {
                    System.arraycopy(t, 0, t, 2, t.length - 2);
                    t[0] = x;
                    t[1] = z;
                }
            }
        super.tick();
    }

    /** Never hurries, and has a flat hand for whoever is climbing on the furniture. */
    @Override
    protected void roam(EntityPlayerMP p, double dist) {
        follow(p, phase == 1 ? 1 : 1.12);
        double flat = Math.hypot(p.posX - mob.posX, p.posZ - mob.posZ);
        if (swing > 0 || cooldown < 14 || flat > girth() + 2.6) return;
        swing = 80;
        begin(0, 20);
        float yaw = faceTarget(p);
        strike(Shape.cone(mob.posX, mob.posZ, yaw, 4 + girth(), 45), 18, RED, .7f, .4);
        own("boss.matron.servo", 1.2f, 1.4f);
        cue(17, "boss.matron.pat", 2, 1.2f);
    }

    // ---- attacks

    @Override
    protected void attack(int a, EntityPlayerMP p) {
        switch (a) {
            case 0: rounds(p); break;
            case 1: another(); break;
            case 2: peekaboo(p); break;
            case 3: mobile(p); break;
            default: tuck(p);
        }
    }

    /** Between one pat and the next. */
    public static int beat(int phase) {
        return phase == 1 ? 9 : 7;
    }

    /** Hand over hand, wherever anybody is, and then both at once. */
    private void rounds(EntityPlayerMP p) {
        final int n = phase == 1 ? 6 : 9, every = beat(phase);
        windup = n * every + PAT + 16;
        cooldown = windup + 20;
        faceTarget(p);
        for (int i = 0; i < n; i++) {
            final int k = i;
            run.later(1 + i * every, new Runnable() {
                @Override
                public void run() {
                    if (!ready()) return;
                    List<RunPlayer> all = run.fighters();
                    if (all.isEmpty()) return;
                    RunPlayer t = all.get(k % all.size());
                    double[] w = trails.get(t);
                    double x = t.entity().posX, z = t.entity().posZ, lead = k % 3 * .9;
                    // Where they are, or a little further along the way they were going.
                    if (w != null) {
                        x += (x - w[2]) * lead;
                        z += (z - w[3]) * lead;
                    }
                    pat(x, z, k == n - 1 ? 3.2 : 2, PAT, k == n - 1 ? 1.3f : 1);
                }
            });
        }
        own("boss.matron.coo", 2, 1.1f);
    }

    /** As far out as she can reach. */
    private void pat(double x, double z, double r, int wait, float mul) {
        double dx = x - mob.posX, dz = z - mob.posZ, d = Math.hypot(dx, dz), k = d > FAR ? FAR / d : 1;
        final Shape s = Shape.circle(mob.posX + dx * k, mob.posZ + dz * k, r);
        fall(s, wait, RED, mul, .35);
        soundAt(wait, s.x, s.z, "boss.matron.pat", 1.6f, .9f + rand.nextFloat() * .25f);
    }

    /** One for each of you, grown where you were and sent along behind. */
    private void another() {
        int long_ = 0;
        for (RunPlayer p : run.fighters()) {
            double[] w = trails.get(p);
            if (w != null) long_ = Math.max(long_, walk(w));
        }
        windup = long_ + 8;
        cooldown = Math.max(phase == 1 ? 70 : 56, windup + 14);
        own("boss.matron.servo", 1.8f, 1.1f);
        cue(6, "boss.matron.pod", 2, 1);
        cue(WAKE - 2, "boss.matron.gasp", 2, 1);
    }

    /** Sends one along where somebody has been. Gives how long it is all going to take. */
    private int walk(double[] w) {
        List<double[]> at = new ArrayList<double[]>();
        int back = phase == 1 ? 17 : STEPS - 1;
        for (int i = back; i >= 0; i -= 3) {
            double[] q = {w[i * 2], w[i * 2 + 1]}, last = at.isEmpty() ? null : at.get(at.size() - 1);
            if (last == null || Math.hypot(q[0] - last[0], q[1] - last[1]) > 1.3) at.add(q);
        }
        double[] end = {w[0], w[1]};
        if (at.size() > 1) at.set(at.size() - 1, end);
        else at.set(0, end);
        int t = road(at, WAKE, COPY);
        if (phase == 1 || at.size() < 2) return t;
        // It has forgotten something.
        final List<double[]> home = new ArrayList<double[]>();
        for (int i = at.size() - 1; i >= 0; i--) home.add(at.get(i));
        run.later(t, new Runnable() {
            @Override
            public void run() {
                if (!mob.isDead && mob.getHealth() > 0 && ready()) road(home, WAKE - 8, BACK);
            }
        });
        return t + t - 8;
    }

    /** Every stretch lands as it comes to the middle of it, and at the end it wants to be picked up. */
    private int road(List<double[]> at, int wake, int color) {
        double gone = 0;
        for (int i = 0; i + 1 < at.size(); i++) {
            double[] a = at.get(i), b = at.get(i + 1);
            double d = Math.hypot(b[0] - a[0], b[1] - a[1]);
            fall(Shape.line(a[0], a[1], yawTo(a[0], a[1], b[0], b[1]), d, 1), wake + (int) Math.round((gone + d / 2) / PACE), color, 1, .4);
            gone += d;
        }
        double[] e = at.get(at.size() - 1);
        int t = wake + (int) Math.round(gone / PACE) + 4;
        fall(Shape.circle(e[0], e[1], 2.2), t, color, 1.1f, .3);
        soundAt(t - 2, e[0], e[1], "boss.matron.gasp", 1.4f, 1.3f);
        return t;
    }

    public static int looks(int phase) {
        return phase == 1 ? 2 : 3;
    }

    /** Hands over her eyes: get out from under. Hands away: not a finger. */
    private void peekaboo(EntityPlayerMP p) {
        int n = looks(phase);
        windup = LOOK + AGAIN * (n - 1) + STARE + 6;
        cooldown = windup + 18;
        faceTarget(p);
        // The rules are only read out once.
        run.announce("", told ? "Peekaboo." : "Peekaboo. Keep still when we look.", City.VOICE);
        told = true;
        own("boss.matron.hush", 2, 1.1f);
        for (int i = 0; i < n; i++) {
            final int at = LOOK + AGAIN * i;
            run.later(at - 24, new Runnable() {
                @Override
                public void run() {
                    if (!ready()) return;
                    final Shape room = Shape.circle(mob.posX, mob.posZ, 20);
                    MatronBrain.this.run.telegraph(mob, room, 24, STILL, new Runnable() {
                        @Override
                        public void run() {
                            if (ready()) stare();
                        }
                    });
                }
            });
            cue(at - 1, "boss.matron.peek", 2.6f, 1 + i * .08f);
            if (i == n - 1) continue;
            // Something to have moved for, with time to stop again after it.
            for (int k = 0; k < phase; k++) {
                final int far = k;
                run.later(at + STARE + k * 5, new Runnable() {
                    @Override
                    public void run() {
                        if (!ready()) return;
                        for (RunPlayer t : run.fighters()) {
                            double[] w = trails.get(t);
                            double x = t.entity().posX, z = t.entity().posZ;
                            if (far > 0 && w != null) {
                                x += (x - w[2]) * 2;
                                z += (z - w[3]) * 2;
                            }
                            pat(x, z, 2, 18, .8f);
                        }
                    }
                });
            }
        }
    }

    /** Whoever is found out of place while she is looking is found once. */
    private void stare() {
        final Map<RunPlayer, double[]> was = new IdentityHashMap<RunPlayer, double[]>();
        for (int i = 2; i <= STARE; i += 2)
            run.later(i, new Runnable() {
                @Override
                public void run() {
                    if (!ready()) return;
                    for (RunPlayer p : run.fighters()) {
                        EntityPlayerMP e = p.entity();
                        double[] w = was.get(p);
                        if (w == null) was.put(p, w = new double[]{e.posX, e.posZ, 0});
                        // Creeping is allowed. So is being shoved.
                        if (w[2] == 0 && Math.hypot(e.posX - w[0], e.posZ - w[1]) > .2 && e.hurtTime == 0) {
                            w[2] = 1;
                            // Shown on the floor as well, so that nobody wonders what that was.
                            Shape here = Shape.circle(e.posX, e.posZ, .9);
                            MatronBrain.this.run.telegraph(mob, here, 4, STILL, NOTHING);
                            run.hitPlayers(mob, Shape.circle(e.posX, e.posZ, .4), mob.damage * 1.2f, 0);
                            own("boss.matron.found", 2, 1);
                        }
                        w[0] = e.posX;
                        w[1] = e.posZ;
                    }
                }
            });
    }

    /** One step of the mobile, in ticks and in degrees: a walk, for somebody halfway out. And how far ahead it is shown, so as to leave some floor. */
    public static final int STEPPED = 15;
    private static final int TURN = 8, AHEAD = 17;

    /** Comes down on its strings and goes round, and then the other way. */
    private void mobile(EntityPlayerMP p) {
        final int there = 7, back = 6;
        windup = LOWER + TURN * (there + back) + 14;
        cooldown = windup + 18;
        int way = rand.nextBoolean() ? 1 : -1;
        // They start between two of them.
        float yaw = yawTo(mob.posX, mob.posZ, p.posX, p.posZ) + 45 - way * 10;
        faceTarget(p);
        for (int i = 0; i < there + back; i++) {
            // It hangs for a moment before it turns round.
            int at = LOWER + TURN * i + (i < there ? 0 : 8);
            float to = yaw + way * STEPPED * (i < there ? i : 2 * there - 2 - i);
            for (int k = 0; k < BOOMS; k++) {
                final Shape s = Shape.cone(mob.posX, mob.posZ, to + k * 360f / BOOMS, BOOM, 12);
                if (i == 0) fall(s, at, MOBILE, 1.1f, .5);
                else fallLater(at - AHEAD, s, AHEAD, MOBILE, 1.1f, .5);
            }
            if (i % 2 == 0) cue(at, "boss.matron.swish", 1.4f, .9f + rand.nextFloat() * .2f);
        }
        own("boss.matron.tune", 2.6f, 1.2f);
        cue(8, "boss.matron.servo", 2, .9f);
    }

    /** Four sides, folded over one after another, and then she pats you down. */
    private void tuck(EntityPlayerMP p) {
        windup = 80;
        cooldown = windup + 18;
        faceTarget(p);
        List<EntityPlayerMP> to = new ArrayList<EntityPlayerMP>();
        to.add(p);
        for (RunPlayer q : run.fighters()) if (to.size() < 2 && q.entity() != p) to.add(q.entity());
        for (EntityPlayerMP e : to) {
            final double x = e.posX, z = e.posZ;
            float yaw = yawTo(mob.posX, mob.posZ, x, z);
            for (int i = 0; i < 4; i++) {
                double a = Math.toRadians(yaw + i * 90), dx = -Math.sin(a), dz = Math.cos(a);
                // Laid along, at right angles to the way it folds.
                Shape s = Shape.line(x + dx * 3.5 - dz * 4.9, z + dz * 3.5 + dx * 4.9, yaw + i * 90 - 90, 9.8, 1.7);
                fallLater(i * 8, s, 22, SHEET, .9f, 0);
                soundAt(i * 8 + 22, x + dx * 3.5, z + dz * 3.5, "boss.matron.flump", 1.8f, .9f + i * .08f);
            }
            run.later(42, new Runnable() {
                @Override
                public void run() {
                    if (ready()) {
                        fall(Shape.circle(x, z, 3.2), 28, RED, 1.5f, .5);
                        soundAt(28, x, z, "boss.matron.pat", 2.4f, .7f);
                    }
                }
            });
        }
        own("boss.matron.coo", 2, .85f);
        cue(44, "boss.matron.hush", 2.2f, 1);
    }

    private void fall(final Shape s, int delay, final int color, final float mul, final double knock) {
        run.telegraph(mob, s, delay, color, new Runnable() {
            @Override
            public void run() {
                if (mob.isDead || mob.getHealth() <= 0) return;
                if (color == SHEET)
                    for (RunPlayer p : run.fighters())
                        if (s.contains(p.entity().posX, p.entity().posZ)) p.entity().addPotionEffect(new PotionEffect(Potion.moveSlowdown.id, 30, 2, true, false));
                run.hitPlayers(mob, s, mob.damage * mul, knock);
                if (color == RED || color == SHEET) run.burstShape(s, EnumParticleTypes.CLOUD);
            }
        });
    }

    private void fallLater(int wait, final Shape s, final int delay, final int color, final float mul, final double knock) {
        run.later(wait, new Runnable() {
            @Override
            public void run() {
                if (!mob.isDead && mob.getHealth() > 0) fall(s, delay, color, mul, knock);
            }
        });
    }
}
