package com.riftfall.entity;

import com.riftfall.core.City;
import com.riftfall.core.Shape;
import com.riftfall.run.RunPlayer;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.util.EnumParticleTypes;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * The Groundskeeper mows. Lanes and squares of the lawn are marked and then cut, and the ones between are safe: the whole fight is
 * one step to the side, asked for in more and more ways.
 *
 * <p>The ticks here are acted out in client/render/Groundskeeper and LawnProps.
 */
public final class GroundskeeperBrain extends BossBrain {
    /** One run across the lawn: how long it lines up, how long it takes, and how long until the next. Shorter in the second half. */
    public static final int[] LINE_UP = {30, 24}, RUN = {15, 13}, PASS = {56, 46};
    /** When each volley of woods is let go, and how long the mark has been there by the time they arrive. */
    public static final int BOWL = 32, BOWL_NEXT = 22;
    public static final int GROW = 34, GROW_NEXT = 32, SIDE = 32, SIDE_NEXT = 30;
    /** Half as wide as the reel. */
    private static final double SWATH = 2.3;
    private static final int GRASS = 0xE8E0C0;

    private int running, runFor;
    private double fromX, fromZ, runX, runZ;
    private final Set<RunPlayer> mown = new HashSet<RunPlayer>();

    GroundskeeperBrain(EntityRiftMob mob) {
        super(mob);
    }

    private int half() {
        return phase - 1;
    }

    @Override
    public void tick() {
        super.tick();
        if (running > 0) drive();
    }

    // ---- what it does

    @Override
    protected void attack(int a, EntityPlayerMP p) {
        switch (a) {
            case 0: mow(p); break;
            case 1: bowl(); break;
            case 2: grow(false, p); break;
            case 3: grow(true, p); break;
            default: sides(p);
        }
        // Time to look at the lawn.
        cooldown = windup + (phase == 1 ? 30 : 18);
        if (rand.nextInt(3) == 0) cue(1, "boss.keep.say", 1.8f, 1);
    }

    /** Lines up on somebody, and takes the whole of the lane they are standing in. Then turns round and does the one they went to. */
    private void mow(final EntityPlayerMP first) {
        final int pass = PASS[half()], runs = phase == 1 ? 2 : 3;
        windup = pass * runs - 8;
        lane(first);
        for (int i = 1; i < runs; i++) run.later(pass * i, new Runnable() {
            @Override
            public void run() {
                if (mob.isDead || mob.getHealth() <= 0) return;
                RunPlayer t = run.nearest(mob.posX, mob.posZ, 64);
                if (t != null) lane(t.entity());
            }
        });
    }

    private void lane(EntityPlayerMP p) {
        float yaw = yawTo(mob.posX, mob.posZ, p.posX, p.posZ);
        final double rad = Math.toRadians(yaw), fx = -Math.sin(rad), fz = Math.cos(rad), len = Math.max(4, toEdge(fx, fz));
        face(yaw);
        int warn = LINE_UP[half()];
        own("boss.keep.engine", 2.2f, phase == 1 ? 1 : 1.12f);
        final Shape s = Shape.line(mob.posX, mob.posZ, yaw, len + 2.6, SWATH);
        run.telegraph(mob, s, warn, RED, new Runnable() {
            @Override
            public void run() {
                mown.clear();
                fromX = mob.posX;
                fromZ = mob.posZ;
                runX = fx * len;
                runZ = fz * len;
                running = runFor = RUN[half()];
                own("boss.keep.mow", 2.6f, phase == 1 ? 1 : 1.1f);
            }
        });
    }

    /** From here to where it would leave the grass, going that way. */
    private double toEdge(double fx, double fz) {
        double r = fight.arenaRadius() - 2.6, dx = mob.posX - fight.centerX(), dz = mob.posZ - fight.centerZ(), l = 60;
        if (Math.abs(fx) > 1e-4) l = Math.min(l, ((fx > 0 ? r : -r) - dx) / fx);
        if (Math.abs(fz) > 1e-4) l = Math.min(l, ((fz > 0 ? r : -r) - dz) / fz);
        return l;
    }

    /** One tick of going across the lawn. Only what is in front of the reel is cut, so the lane is safe again behind it. */
    private void drive() {
        double was = 1 - running / (double) runFor;
        running--;
        double now = 1 - running / (double) runFor, len = Math.hypot(runX, runZ), fx = runX / len, fz = runZ / len;
        was = was * was * (3 - 2 * was);
        now = now * now * (3 - 2 * now);
        double x = fromX + runX * now, z = fromZ + runZ * now;
        mob.motionX = mob.motionZ = 0;
        mob.setPosition(x, fight.floorY(x, z), z);
        for (RunPlayer q : run.fighters()) {
            EntityPlayerMP e = q.entity();
            double dx = e.posX - fromX, dz = e.posZ - fromZ, along = dx * fx + dz * fz, across = dx * fz - dz * fx;
            if (Math.abs(across) > SWATH + .1 || along < len * was - 1 || along > len * now + 2.6 || e.posY > mob.posY + 3 || !mown.add(q)) continue;
            hit(e, mob.damage * 1.5f, false);
            // Out to the side, like everything else it cuts.
            double side = across < 0 ? -1 : 1;
            run.knock(e, fx * .4 + fz * side, fz * .4 - fx * side, .9);
        }
        for (int i = 0; i < 3; i++) clippings(x - fx * 2 + (rand.nextDouble() - .5) * 4, z - fz * 2 + (rand.nextDouble() - .5) * 4, 4, .5);
        if (running == 0) own("boss.keep.turn", 1.8f, 1);
    }

    /** Sends a jack to where somebody is, and three woods after it. */
    private void bowl() {
        int balls = phase == 1 ? 2 : 3;
        windup = 14 + BOWL + BOWL_NEXT * (balls - 1);
        List<RunPlayer> all = run.fighters();
        if (all.isEmpty()) return;
        int from = rand.nextInt(all.size());
        for (int i = 0; i < balls; i++) {
            final RunPlayer t = all.get((from + i) % all.size());
            run.later(1 + i * BOWL_NEXT, new Runnable() {
                @Override
                public void run() {
                    if (mob.isDead || mob.getHealth() <= 0 || !t.targetable()) return;
                    double[] at = clampToArena(t.entity().posX, t.entity().posZ);
                    float yaw = yawTo(mob.posX, mob.posZ, at[0], at[1]);
                    face(yaw);
                    strike(Shape.line(mob.posX, mob.posZ, yaw, Math.max(1, Math.hypot(at[0] - mob.posX, at[1] - mob.posZ)), 1.1), BOWL, RED, .9f, .5);
                    strike(Shape.circle(at[0], at[1], 3.4), BOWL, RED, 1.2f, .7);
                    own("boss.keep.jack", 1.8f, 1);
                    cue(BOWL - 14, "boss.keep.bowl", 2.2f, 1);
                    soundAt(BOWL - 1, at[0], at[1], "boss.keep.crack", 2.2f, .9f + rand.nextFloat() * .2f);
                }
            });
        }
    }

    /** Shears into the turf, and every other lane of the lawn stands up on end. Then the ones between. */
    private void grow(boolean cross, EntityPlayerMP p) {
        int volleys = phase == 1 || cross ? 2 : 3;
        windup = GROW + GROW_NEXT * (volleys - 1) + 12;
        double wide = cross ? 5 : 4, edge = 14.5;
        faceTarget(p);
        // Along the lawn or across it, whichever is less like the way they are looking at it.
        float yaw = Math.abs(p.posX - mob.posX) > Math.abs(p.posZ - mob.posZ) ? 90 : 0;
        double rad = Math.toRadians(yaw), fx = -Math.sin(rad), fz = Math.cos(rad);
        double x = fight.centerX() + (fz - fx) * edge, z = fight.centerZ() + (fz + fx) * edge;
        // The first is always the one somebody is standing in.
        Shape s = cross ? Shape.checks(x, z, yaw, wide, 44) : Shape.stripes(x, z, yaw, wide, 44);
        double shift = s.contains(p.posX, p.posZ) ? 0 : wide;
        for (int i = 0; i < volleys; i++) {
            double by = shift + i * wide, ox = x + fz * by, oz = z - fx * by;
            strikeLater(1 + (i == 0 ? 0 : GROW + GROW_NEXT * (i - 1)), cross ? Shape.checks(ox, oz, yaw, wide, 44) : Shape.stripes(ox, oz, yaw, wide, 44), i == 0 ? GROW : GROW_NEXT, RED, 1.3f, .1);
            cue(i == 0 ? GROW : GROW + GROW_NEXT * i, "boss.keep.grow", 2.6f, 1 + i * .08f);
        }
        cue(12, "boss.keep.blade", 2, .8f);
    }

    /** A little off the sides. Half of the lawn, and then the other half. */
    private void sides(EntityPlayerMP p) {
        windup = SIDE + SIDE_NEXT * 2 + 14;
        float yaw = faceTarget(p);
        for (int i = 0; i < 3; i++) {
            strikeLater(1 + (i == 0 ? 0 : SIDE + SIDE_NEXT * (i - 1)), Shape.cone(mob.posX, mob.posZ, yaw + (i % 2 == 0 ? 90 : -90), 24, 90), i == 0 ? SIDE : SIDE_NEXT, RED, 1.5f, .4);
            cue(i == 0 ? 10 : SIDE + SIDE_NEXT * (i - 1) + 12, "boss.keep.blade", 2, 1);
            cue(SIDE + SIDE_NEXT * i, "boss.keep.chop", 2.8f, 1);
        }
    }

    @Override
    protected String swat() {
        return "boss.keep.snip";
    }

    @Override
    protected void strike(final Shape s, int delay, int color, final float mul, final double knock) {
        run.telegraph(mob, s, delay, color, new Runnable() {
            @Override
            public void run() {
                run.hitPlayers(mob, s, mob.damage * mul, knock);
                scatter(s);
            }
        });
    }

    private void scatter(Shape s) {
        double x0 = fight.centerX(), z0 = fight.centerZ(), r = 15;
        if (s.type == Shape.Type.CIRCLE || s.type == Shape.Type.LINE || s.type == Shape.Type.CONE && s.b < 90) {
            x0 = s.x;
            z0 = s.z;
            r = s.a;
        }
        for (int i = 0; i < 70; i++) {
            double x = x0 + (rand.nextDouble() * 2 - 1) * r, z = z0 + (rand.nextDouble() * 2 - 1) * r;
            if (s.contains(x, z)) clippings(x, z, 2, .3);
        }
    }

    private void clippings(double x, double z, int n, double up) {
        world().spawnParticle(EnumParticleTypes.BLOCK_CRACK, x, fight.floorY(x, z) + .3, z, n, .3, .2, .3, up, Block.getStateId(Blocks.leaves.getDefaultState()));
    }

    // ---- what is heard and said

    @Override
    protected void arriving(int t) {
        if (t == 2) own("boss.rumble", 1.8f, 1.4f);
        if (t == 12 || t == 20 || t == 26) own("boss.keep.snip", 1.8f, .9f + t * .01f);
        if (t == 34 || t == 44) own("boss.keep.pull", 2, t == 34 ? 1 : 1.06f);
        if (t == 53) own("boss.keep.engine", 2.6f, .9f);
        if (t == 60) run.announce("", "Keep off the grass.", City.VOICE);
        if (t == 74) own("boss.keep.chop", 2.6f, 1.1f);
        if (t == 78) own("boss.keep.say", 2.4f, .9f);
    }

    @Override
    protected void changing() {
        own("boss.keep.stall", 2.6f, 1);
        cue(24, "boss.keep.pop", 2.4f, 1);
        for (int i = 0; i < 5; i++) cue(32 + i * 3, "boss.keep.pop", 1.8f, .8f + i * .1f);
        cue(CHANGE_BLOW - 6, "boss.keep.roar", 3, 1);
    }

    @Override
    protected String changeLine() {
        return "There is a daisy on the lawn.";
    }

    @Override
    protected void dying(int t) {
        if (t == 2) own("boss.keep.stall", 3, .8f);
        if (t == 20) own("boss.keep.chop", 2, .7f);
        if (t == 38) own("boss.keep.say", 2, .7f);
        if (t >= 44 && t < 76 && t % 5 == 4) own("boss.keep.pop", 1.4f, .7f + t * .006f);
        if (t == 74) run.announce("", "A hundred years without a day off. Take one.", City.VOICE);
        if (t == 92) own("boss.rumble", 1.6f, 1.2f);
        rollOff(t);
    }

    /** Off whatever is under the middle of the lawn. It has always known what was there. */
    private void rollOff(int t) {
        double x = mob.posX - fight.centerX(), z = mob.posZ - fight.centerZ(), d = Math.sqrt(x * x + z * z), k = Math.min(.24, t * .02);
        if (t > 46 || d > 6.4) return;
        if (d < .2) {
            x = Math.sin(Math.toRadians(mob.rotationYaw));
            z = -Math.cos(Math.toRadians(mob.rotationYaw));
            d = 1;
        }
        mob.moveEntity(x / d * k, 0, z / d * k);
    }
}
