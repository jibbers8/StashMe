package com.riftfall.entity;

import com.riftfall.core.City;
import com.riftfall.core.Shape;
import com.riftfall.run.RunPlayer;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.EnumParticleTypes;

/**
 * The Pump stays where it is and keeps time. Everything it does lands on a beat, one after the next, and where it has just landed
 * is the safest place in the room: the whole fight is stepping over a line in time with somebody else's heart, which speeds up.
 *
 * <p>Acted out in client/render/Pump and PumpProps, which are told of each beat as it happens.
 */
public final class PumpBrain extends BossBrain {
    /** Where one ring of the floor stops and the next begins. */
    private static final double[] RINGS = {0, 5, 9, 13, 17, 23};
    /** How far in is too close when it lets go. */
    private static final double CHAMBER = 8.5, WIDE = 4;
    /** Beats that each attack takes, in each half. Those only seen in the second have no first. */
    public static final int[][] BEATS = {{9, 12}, {7, 10}, {6, 10}, {8, 8}, {7, 7}};

    private int tempo = 28, chain;
    private float yaw;
    /** Which of the coming beats are not to be heard, the next one first. */
    private int hush;
    private boolean due, started;

    PumpBrain(EntityRiftMob mob) {
        super(mob);
    }

    // ---- keeping time

    /** Slower than anybody's at first. At the end of either half it is quicker than it was at the start of it. */
    private int pace() {
        float left = mob.getHealth() / mob.getMaxHealth();
        return phase == 1 ? Math.round(21 + 7 * Math.max(0, Math.min(1, (left - .5f) * 2))) : Math.round(16 + 3 * Math.min(1, left * 2));
    }

    private void start(int wait) {
        final int mine = ++chain;
        run.later(wait, new Runnable() {
            @Override
            public void run() {
                if (mine != chain || mob.isDead || mob.getHealth() <= 0) return;
                beat();
                run.later(tempo, this);
            }
        });
    }

    private void beat() {
        // It never changes its mind in the middle of something.
        if (windup <= 0) tempo = pace();
        boolean quiet = (hush & 1) != 0;
        hush >>= 1;
        ((EntityRiftBoss) mob).beat(tempo, quiet);
        due = true;
        if (quiet) return;
        own(phase == 1 ? "boss.pump.beat" : "boss.pump.double", 3, phase == 1 ? 1.28f - .01f * tempo : 1.5f - .025f * tempo);
        for (int i = 0; i < 4; i++) {
            double a = Math.toRadians(yaw + 22.5 + i * 90), x = mob.posX - Math.sin(a) * 3.2, z = mob.posZ + Math.cos(a) * 3.2;
            world().spawnParticle(EnumParticleTypes.CLOUD, x, mob.posY + .4, z, 1, .1, .1, .1, .03);
        }
    }

    @Override
    public void tick() {
        hold();
        super.tick();
        due = false;
    }

    /** It is plumbed in. */
    private void hold() {
        double x = fight.centerX(), z = fight.centerZ();
        mob.motionX = mob.motionZ = 0;
        mob.rotationYaw = yaw;
        if (Math.abs(mob.posX - x) + Math.abs(mob.posZ - z) > .05) mob.setPosition(x, fight.floorY(x, z), z);
    }

    @Override
    protected void act(EntityPlayerMP p, double dist) {
        if (due) super.act(p, dist);
    }

    @Override
    protected void roam(EntityPlayerMP p, double dist) {}

    // ---- what it does

    @Override
    protected void attack(int a, EntityPlayerMP p) {
        switch (a) {
            case 0: waves(); break;
            case 1: spokes(p); break;
            case 2: breathe(); break;
            case 3: flutter(p); break;
            default: miss(p);
        }
        int beats = BEATS[a][phase - 1];
        windup = beats * tempo - 2;
        ((EntityRiftBoss) mob).begin();
        cooldown = (beats + (phase == 1 ? 3 : 2)) * tempo - 2;
        if (rand.nextInt(3) == 0) cue(6, "boss.pump.say", 2, 1);
    }

    /** Marked on one beat and gone on another, counting from the one this began on. */
    private void on(int from, final int to, final Shape s, final float mul, final double knock) {
        final int ticks = (to - from) * tempo;
        if (from == 0) strike(s, ticks, RED, mul, knock);
        else strikeLater(from * tempo, s, ticks, RED, mul, knock);
    }

    private void heard(int beat, String s, float volume, float pitch) {
        cue(Math.max(1, beat * tempo), s, volume, pitch);
    }

    private Shape ring(int k) {
        return k == 0 ? Shape.circle(mob.posX, mob.posZ, RINGS[1]) : Shape.ring(mob.posX, mob.posZ, RINGS[k], RINGS[k + 1]);
    }

    /** Pressure, going out through the floor one ring to a beat, and more of it coming behind. Step in over it as it goes by. */
    private void waves() {
        int gap = phase == 1 ? 3 : 2, waves = phase == 1 ? 2 : 4;
        for (int w = 0; w < waves; w++) for (int k = 0; k + 1 < RINGS.length; k++) {
            int to = 2 + w * gap + k;
            on(to == 2 ? 0 : to - 1, to, ring(k), 1, .15);
            if (k == 0) heard(to, "boss.pump.slam", 1.6f, 1.2f);
        }
        for (int i = 2; i < BEATS[0][phase - 1]; i++) heard(i, "boss.pump.jet", 1.7f, 1.1f - i * .02f);
    }

    /** Three mouths going round, a notch to a beat. Halfway through the second kind it changes its mind. */
    private void spokes(EntityPlayerMP p) {
        int n = BEATS[1][phase - 1] - 1, way = rand.nextBoolean() ? 1 : -1, at = 0;
        float first = yawTo(mob.posX, mob.posZ, p.posX, p.posZ);
        for (int i = 0; i < n; i++) {
            for (int k = 0; k < 3; k++) on(i == 0 ? 0 : i + 1, i + 2, Shape.cone(mob.posX, mob.posZ, first + at * 40 + k * 120, 24, phase == 1 ? 18 : 21), 1, .1);
            heard(i == 0 ? 0 : i + 1, "boss.pump.turn", 1.8f, 1 + i * .02f);
            heard(i + 2, "boss.pump.jet", 2, 1);
            if (phase == 2 && i == n / 2) way = -way;
            at += way;
        }
    }

    /** In, by as much of the room as will come, and then out. Then everywhere that was far enough away. */
    private void breathe() {
        for (int r = 0; r < (phase == 1 ? 1 : 2); r++) {
            int from = r * 6, to = r == 0 ? 4 : 8;
            on(from, to, Shape.circle(mob.posX, mob.posZ, CHAMBER), 1.5f, .8);
            on(to, to + 2, Shape.ring(mob.posX, mob.posZ, CHAMBER, 23), 1.2f, .1);
            for (int b = from + 1; b < to; b++) {
                heard(b, "boss.pump.pull", 2.2f, .9f + (b - from) * .1f);
                run.later(b * tempo, new Runnable() {
                    @Override
                    public void run() {
                        if (!mob.isDead && mob.getHealth() > 0) pull();
                    }
                });
            }
            heard(to, "boss.pump.slam", 3, .9f);
            heard(to + 2, "boss.pump.jet", 2.6f, .8f);
        }
    }

    private void pull() {
        for (RunPlayer q : run.fighters()) {
            EntityPlayerMP e = q.entity();
            double dx = mob.posX - e.posX, dz = mob.posZ - e.posZ, d = Math.sqrt(dx * dx + dz * dz);
            if (d < 4.5 || d > 22) continue;
            run.knock(e, dx / d, dz / d, .28);
            for (int i = 1; i < 5; i++) world().spawnParticle(EnumParticleTypes.CLOUD, e.posX + dx / d * i * 1.4, e.posY + .2 + rand.nextDouble() * .5, e.posZ + dz / d * i * 1.4, 0, dx / d, 0, dz / d, .4);
        }
    }

    /** All of the small pieces at once, and then all of the others. It is not keeping time any more, only counting. */
    private void flutter(EntityPlayerMP p) {
        float first = yaw + 22.5f;
        if (!Shape.gauge(mob.posX, mob.posZ, first, WIDE, 22).contains(p.posX, p.posZ)) first += 45;
        for (int b = 2; b <= BEATS[3][1]; b++) {
            on(b == 2 ? 0 : b - 1, b, Shape.gauge(mob.posX, mob.posZ, first + b % 2 * 45, WIDE, 22), 1, .05);
            heard(b, "boss.pump.jet", 2, 1.2f + b % 2 * .12f);
        }
    }

    /** It misses a beat, and another. The next one has all of them in it, and there are two places where it does not go. */
    private void miss(EntityPlayerMP p) {
        int way = rand.nextBoolean() ? 1 : -1;
        float safe = yawTo(mob.posX, mob.posZ, p.posX, p.posZ) + way * (50 + rand.nextInt(20));
        int[] at = {0, 3, 5, 7};
        for (int i = 0; i < 3; i++) {
            for (int k = -1; k < 2; k += 2) on(at[i], at[i + 1], Shape.cone(mob.posX, mob.posZ, safe + k * 90, 24, 62), 1.7f, .6);
            heard(at[i + 1], "boss.pump.slam", 3.4f, .8f);
            heard(at[i + 1], "boss.pump.jet", 2.4f, .7f);
            safe += way * 60;
        }
        // The first, the second, the fourth and the sixth.
        hush = 0x2B;
        heard(0, "boss.pump.hold", 2.6f, 1);
    }

    @Override
    protected void strike(final Shape s, int delay, int color, final float mul, final double knock) {
        run.telegraph(mob, s, delay, color, new Runnable() {
            @Override
            public void run() {
                run.hitPlayers(mob, s, mob.damage * mul, knock);
                for (int i = 0; i < 50; i++) {
                    double x = mob.posX + (rand.nextDouble() * 2 - 1) * 15, z = mob.posZ + (rand.nextDouble() * 2 - 1) * 15;
                    if (s.contains(x, z)) world().spawnParticle(i % 3 == 0 ? EnumParticleTypes.CLOUD : EnumParticleTypes.FLAME, x, fight.floorY(x, z) + .3, z, 0, 0, 1, 0, .25);
                }
            }
        });
    }

    // ---- what is heard and said

    @Override
    protected void arriving(int t) {
        if (!started) {
            started = true;
            RunPlayer q = run.nearest(mob.posX, mob.posZ, 64);
            yaw = q == null ? 0 : Math.round(yawTo(fight.centerX(), fight.centerZ(), q.entity().posX, q.entity().posZ) / 45) * 45;
            start(76);
        }
        hold();
        if (t == 2) own("boss.rumble", 3, .8f);
        if (t == 6) own("boss.pump.rise", 2.8f, 1);
        if (t == 34 || t == 42 || t == 49) own("boss.pump.creak", 2.2f, .8f + t * .004f);
        if (t == 58 || t == 67) own("boss.pump.pull", 2, 1.2f);
        if (t == 76) own("boss.pump.slam", 2.6f, 1);
        if (t == 66) run.announce("", "Do try to relax. It can tell.", City.VOICE);
    }

    @Override
    protected void changing() {
        // Stuck.
        chain++;
        hush = 0;
        own("boss.pump.hold", 3, 1.2f);
        for (int i = 0; i < 5; i++) cue(14 + i * 7, "boss.pump.creak", 2 + i * .2f, .8f + i * .12f);
        cue(CHANGE_BLOW, "boss.pump.burst", 3.4f, 1);
        cue(CHANGE_BLOW - 1, "boss.pump.roar", 3, 1);
        start(CHANGE_BLOW + 6);
    }

    @Override
    protected String changeLine() {
        return "Somebody has got its heart rate up.";
    }

    @Override
    protected void dying(int t) {
        // Three more, each of them further off.
        if (t == 2 || t == 22 || t == 50) {
            ((EntityRiftBoss) mob).beat(31, false);
            own("boss.pump.beat", t == 2 ? 3 : t == 22 ? 2 : 1.3f, t == 2 ? .8f : t == 22 ? .7f : .6f);
        }
        if (t == 4) own("boss.pump.stop", 3, 1);
        if (t == 34 || t == 41 || t == 47) own("boss.pump.creak", 1.8f, .7f);
        if (t == 56) own("boss.pump.pull", 2.4f, .6f);
        if (t == 74) run.announce("", "It was only ever beating for you.", City.VOICE);
        if (t == 84) own("boss.rumble", 2, .9f);
    }
}
