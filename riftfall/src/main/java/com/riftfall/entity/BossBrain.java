package com.riftfall.entity;

import com.riftfall.core.Shape;
import com.riftfall.run.RunPlayer;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.EnumParticleTypes;

/**
 * Boss patterns. Each boss cycles through its attacks in shuffled order, never the same twice in a row, and adds
 * new ones in its second phase at half health. Every attack can be avoided by reading the floor.
 */
public class BossBrain extends MobBrain {
    private static final int RED = 0xFF3A2A, BONE = 0xE8E0C0, FIRE = 0xFF8020, VOID = 0x9CCBD9;

    private static final float HALF = .5f;

    public int phase = 1;
    private int lastAttack = -1;
    private int swing;
    /** The share of its health a boss can lose at once, and how long it takes at the least to wear all of it away. */
    private static final float BURST = .06f, WEAR = 1100;
    private float give;

    public BossBrain(EntityRiftMob mob) {
        super(mob);
        cooldown = 15;
        give = BURST;
    }

    /** A strong build shortens the fight but never skips it, and nothing carries a boss past the middle in one go. */
    @Override
    public float bear(float amount) {
        float max = mob.getMaxHealth();
        // A tenth always tells, so that no blow lands for nothing.
        float through = Math.min(amount, Math.max(give * max, amount * .1f));
        if (phase == 1) through = Math.min(through, Math.max(0, mob.getHealth() - max * HALF));
        give = Math.max(0, give - through / max);
        return through;
    }

    public void enrage() {
        if (phase == 2) return;
        phase = 2;
        // Every boss marks the moment the same way it calls for help.
        begin(4, 30);
        cooldown = 45;
        run.announce(mob.kind.label.split(",")[0], enrageLine(), RED);
        run.shockwave(mob.posX, mob.posZ, 7);
        own("toll", 2, .7f);
        own("mob.shatter", 1.5f, .5f);
        for (RunPlayer p : run.fighters()) {
            double dx = p.entity().posX - mob.posX, dz = p.entity().posZ - mob.posZ, len = Math.max(.5, Math.sqrt(dx * dx + dz * dz));
            if (len < 8) run.knock(p.entity(), dx / len, dz / len, 1.3);
        }
    }

    private String enrageLine() {
        switch (mob.kind) {
            case GRAVEWARDEN: return "Nine strokes for a man.";
            case FORGEMASTER: return "The mould cracks.";
            default: return "It has found something to hit.";
        }
    }

    /** Only ever staggered, and the marks on the floor stand. */
    @Override
    public void interrupted() {}

    @Override
    public void tick() {
        give = Math.min(BURST, give + 1 / WEAR);
        if (phase == 1 && mob.getHealth() <= mob.getMaxHealth() * HALF + .01f) enrage();
        if (swing > 0) swing--;
        super.tick();
        if (mob.ticksExisted % 3 == 0) for (RunPlayer p : run.fighters()) makeRoom(p.entity());
    }

    /** Nobody gets to stand inside a boss, whichever of them walked into the other. */
    private void makeRoom(EntityPlayerMP p) {
        double dx = p.posX - mob.posX, dz = p.posZ - mob.posZ, d = Math.hypot(dx, dz), room = mob.width * .5 + .7;
        if (d >= room || p.posY > mob.posY + mob.height || p.posY + 1.8 < mob.posY) return;
        if (d < .05) {
            dx = -Math.sin(Math.toRadians(mob.rotationYaw));
            dz = Math.cos(Math.toRadians(mob.rotationYaw));
            d = 1;
        }
        p.motionX = dx / d * .32;
        p.motionZ = dz / d * .32;
        p.velocityChanged = true;
    }

    @Override
    protected void act(EntityPlayerMP p, double dist) {
        if (cooldown > 0) {
            if (mob.kind == MobKind.SOVEREIGN) kite(p, dist, 4, 10);
            else chase(p, dist);
            return;
        }
        int options = phase == 1 ? 3 : 5;
        int a;
        do a = rand.nextInt(options); while (a == lastAttack);
        lastAttack = a;
        cooldown = phase == 1 ? 76 : 58;
        switch (mob.kind) {
            case GRAVEWARDEN: gravewarden(a, p); break;
            case FORGEMASTER: forgemaster(a, p); break;
            default: sovereign(a, p);
        }
        move = a + 1;
        windupTotal = windup;
    }

    /** Walks people down, with a short swing for anyone who stays at its feet. */
    private void chase(EntityPlayerMP p, double dist) {
        follow(p, 1);
        if (swing > 0 || cooldown < 12 || !near(p, dist, .3)) return;
        swing = 70;
        begin(0, 18);
        float yaw = faceTarget(p);
        strike(Shape.cone(mob.posX, mob.posZ, yaw, 3 + mob.width * .5, 60), 16, RED, .7f, .3);
        mob.swingItem();
    }

    private void strike(final Shape s, int delay, int color, final float mul, final double knock) {
        run.telegraph(mob, s, delay, color, new Runnable() {
            @Override
            public void run() {
                if (mob.isDead || mob.getHealth() <= 0) return;
                run.hitPlayers(mob, s, mob.damage * mul, knock);
                run.burstShape(s, mob.kind == MobKind.FORGEMASTER ? EnumParticleTypes.FLAME : mob.kind == MobKind.SOVEREIGN ? EnumParticleTypes.CRIT : EnumParticleTypes.CLOUD);
            }
        });
    }

    private void strikeLater(int wait, final Shape s, final int delay, final int color, final float mul, final double knock) {
        run.later(wait, new Runnable() {
            @Override
            public void run() {
                if (!mob.isDead) strike(s, delay, color, mul, knock);
            }
        });
    }

    // ---- Act 1: reads as a duel. Wide swings, one big leap, bone lines.

    private void gravewarden(int a, EntityPlayerMP p) {
        float yaw = yawTo(mob.posX, mob.posZ, p.posX, p.posZ);
        switch (a) {
            case 0: { // Two-hit cleave
                windup = 40;
                face(yaw);
                strike(Shape.cone(mob.posX, mob.posZ, yaw, 7, 65), 20, RED, 1.2f, .6);
                strikeLater(18, Shape.cone(mob.posX, mob.posZ, yaw + 180, 7, 65), 18, RED, 1.2f, .6);
                sound("mob.irongolem.throw", .5f);
                break;
            }
            case 1: { // Leaping slam
                windup = 34;
                double[] t = clampToArena(p.posX, p.posZ);
                strike(Shape.circle(t[0], t[1], 4.5), 26, RED, 1.6f, 1);
                leapTo(t[0], t[1], 26);
                if (phase == 2) strikeLater(26, Shape.ring(t[0], t[1], 4.5, 9), 16, RED, 1.2f, .8);
                sound("mob.enderdragon.wings", .7f);
                break;
            }
            case 2: { // Bone spikes in a fan
                windup = 30;
                face(yaw);
                int n = phase == 1 ? 1 : 2;
                for (int i = -n; i <= n; i++) strike(Shape.line(mob.posX, mob.posZ, yaw + i * 28, 16, 1), 26 + Math.abs(i) * 4, BONE, 1.1f, .4);
                own("mob.grind", 1.4f, .7f);
                break;
            }
            case 3: { // Raise the dead
                windup = 25;
                for (int i = 0; i < 3 + run.fighters().size(); i++) fight.spawnRandom(i % 2 == 0 ? MobKind.HUSK : MobKind.BONE_ARCHER);
                own("bell", 1.5f, .5f);
                cooldown = 70;
                break;
            }
            default: rain(BONE, 10, 2.4, 26);
        }
    }

    // ---- Act 2: expanding rings and lines of fire. Movement in and out rather than side to side.

    private void forgemaster(int a, EntityPlayerMP p) {
        float yaw = yawTo(mob.posX, mob.posZ, p.posX, p.posZ);
        switch (a) {
            case 0: { // Hammer slam with rolling rings
                windup = 50;
                double x = mob.posX, z = mob.posZ;
                strike(Shape.circle(x, z, 4), 22, RED, 1.5f, 1);
                strikeLater(10, Shape.ring(x, z, 4, 8), 24, FIRE, 1.1f, .6);
                strikeLater(22, Shape.ring(x, z, 8, 12), 24, FIRE, 1.1f, .6);
                if (phase == 2) strikeLater(34, Shape.circle(x, z, 6), 22, RED, 1.4f, 1);
                sound("random.anvil_land", .5f);
                own("mob.clank", 1.4f, .5f);
                break;
            }
            case 1: { // Fan of molten bolts
                windup = 30;
                int shots = phase == 1 ? 7 : 11;
                for (int v = 0; v < (phase == 1 ? 1 : 2); v++) {
                    final int half = shots / 2, shift = v * 7;
                    final EntityPlayerMP t = p;
                    run.later(14 + v * 14, new Runnable() {
                        @Override
                        public void run() {
                            if (!ready()) return;
                            for (int i = -half; i <= half; i++) bolt(t, EntityRiftBolt.Style.FIRE, .6, i * 14 + shift, mob.damage * .8f);
                            own("mob.gust", 1.4f, .8f);
                        }
                    });
                }
                break;
            }
            case 2: { // Lava cross
                windup = 34;
                for (int i = 0; i < 4; i++) {
                    final Shape s = Shape.line(mob.posX, mob.posZ, yaw + i * 90, 17, 1.6);
                    strike(s, 26, FIRE, 1.2f, .4);
                    final double rad = Math.toRadians(yaw + i * 90);
                    run.later(26, new Runnable() {
                        @Override
                        public void run() {
                            for (int d = 3; d < 16; d += 3) run.fireZone(null, s.x - Math.sin(rad) * d, s.z + Math.cos(rad) * d, 1.6, 70, mob.damage * .3f);
                        }
                    });
                }
                sound("random.fizz", .6f);
                break;
            }
            case 3: { // Stoke: emberlings
                windup = 20;
                for (int i = 0; i < 4 + run.fighters().size(); i++) fight.spawnRandom(MobKind.EMBERLING);
                cooldown = 60;
                break;
            }
            default: rain(FIRE, 12, 2.6, 28);
        }
    }

    // ---- Act 3: space itself. Safe zones, beams, spirals of slow bolts.

    private void sovereign(int a, EntityPlayerMP p) {
        switch (a) {
            case 0: { // Blink and cut
                double[] t = clampToArena(p.posX, p.posZ);
                mob.blinkNear(t[0], t[1], 5);
                float yaw = yawTo(mob.posX, mob.posZ, p.posX, p.posZ);
                face(yaw);
                windup = 26;
                strike(Shape.cone(mob.posX, mob.posZ, yaw, 9, 40), 20, VOID, 1.3f, .5);
                if (phase == 2) strikeLater(20, Shape.circle(mob.posX, mob.posZ, 5), 16, VOID, 1.3f, .8);
                break;
            }
            case 1: { // Spiral
                windup = 70;
                final int arms = phase == 1 ? 3 : 5;
                for (int i = 0; i < 20; i++) {
                    final int step = i;
                    run.later(8 + i * 3, new Runnable() {
                        @Override
                        public void run() {
                            if (!ready()) return;
                            for (int k = 0; k < arms; k++) spiralBolt(step * 11 + k * 360.0 / arms);
                            if (step % 3 == 0) own("bell", .5f, 1.3f);
                        }
                    });
                }
                break;
            }
            case 2: { // Rotating beams
                windup = 60;
                final float start = rand.nextInt(360);
                int sweeps = phase == 1 ? 3 : 5;
                for (int i = 0; i < sweeps; i++)
                    for (int k = 0; k < 4; k++)
                        strikeLater(i * 13, Shape.line(mob.posX, mob.posZ, start + i * 20 + k * 90, 20, 1.1), 22, VOID, .9f, .3);
                own("mob.chain", 2, .6f);
                own("toll", 1.4f, 1.1f);
                break;
            }
            case 3: { // Collapse: only one pocket is safe
                windup = 60;
                double angle = rand.nextDouble() * Math.PI * 2, r = fight.arenaRadius() * .5;
                double x = fight.centerX() + Math.cos(angle) * r, z = fight.centerZ() + Math.sin(angle) * r;
                strike(Shape.ring(x, z, 4, 40), 56, VOID, 2.2f, 0);
                run.announce("", "Find the quiet spot!", VOID);
                own("toll", 2, .55f);
                cooldown = 70;
                break;
            }
            default: rain(VOID, 14, 2.6, 24);
        }
    }

    private void spiralBolt(double deg) {
        double r = Math.toRadians(deg);
        EntityRiftBolt b = new EntityRiftBolt(mob.worldObj, run, EntityRiftBolt.Style.VOID, mob, null, mob.damage * .7f);
        b.setPosition(mob.posX, fight.floorY(mob.posX, mob.posZ) + 1.1, mob.posZ);
        b.launch(Math.cos(r) * .36, 0, Math.sin(r) * .36);
        mob.worldObj.spawnEntityInWorld(b);
    }

    /** Scattered impacts, half of them aimed at players so standing still is never the answer. */
    private void rain(int color, int count, double radius, int delay) {
        windup = 40;
        for (int i = 0; i < count; i++) {
            double x, z;
            if (i % 2 == 0 && !run.fighters().isEmpty()) {
                RunPlayer t = run.fighters().get(rand.nextInt(run.fighters().size()));
                x = t.entity().posX + rand.nextGaussian() * 2;
                z = t.entity().posZ + rand.nextGaussian() * 2;
            } else {
                double r = fight.arenaRadius();
                x = fight.centerX() + (rand.nextDouble() * 2 - 1) * r;
                z = fight.centerZ() + (rand.nextDouble() * 2 - 1) * r;
            }
            strikeLater(i * 4, Shape.circle(x, z, radius), delay, color, 1f, .4);
        }
        own("mob.grind", 1.6f, .5f);
    }

    private double[] clampToArena(double x, double z) {
        double r = fight.arenaRadius() - 1;
        return new double[]{
                Math.max(fight.centerX() - r, Math.min(fight.centerX() + r, x)),
                Math.max(fight.centerZ() - r, Math.min(fight.centerZ() + r, z))};
    }
}
