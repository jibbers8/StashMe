package com.riftfall.entity;

import com.riftfall.core.City;
import com.riftfall.core.Shape;
import com.riftfall.run.RunPlayer;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.EnumParticleTypes;

/**
 * The Residents' Association: six neighbours grown into one round settee, facing outwards, a sixth of the room each. What a member
 * puts a hand up for is done to that member's sixth, so the vote is the thing to read, and the feet go round the table.
 *
 * <p>It never turns to face anybody. Member 0 looks along its yaw and the others follow every sixty degrees, here and in
 * client/render/Residents, which acts all of this out by the same ticks.
 */
public final class ResidentsBrain extends BossBrain {
    private static final int ROSE = 0xFF5470, GILT = 0xF7C03A;
    /** How far a sixth of the room goes, which is as far out as anybody can still walk from one to the next in the time, and how far a sleeve does. */
    private static final double FAR = 18, SLEEVE = 26;
    /** A show of hands is a few counts, this far apart. In each the hands are up first, then the floor is marked, then it is carried. */
    public static final int COUNT = 26, MARKED = 8, CARRIED = 32;
    /** Members as bits, one row to a way of voting: with everybody seated, and then on their feet, when only two places are ever left alone. */
    public static final int[][] SEATED = {{21, 42}, {42, 21}}, STANDING = {{27, 45, 54}, {27, 54, 45}};
    /** Everybody moves round: how long before the first wall stands, and how long to the next. */
    public static final int ROUND_FIRST = 26, ROUND_STEP = 5, ROUND_TURN = 15;
    /** Is this seat taken: how far apart, when it leaves the floor and when it is down again. */
    public static final int SEAT = 32, SEAT_UP = 9, SEAT_DOWN = 28;
    /** All but one. */
    public static final int ALL_MARKED = 8, ALL_CARRIED = 62;

    private boolean placed;
    private float home;
    private int kicked;

    ResidentsBrain(EntityRiftMob mob) {
        super(mob);
    }

    /** Where the member who looks this way sits. */
    private int member(double yaw) {
        return (int) Math.floorMod(Math.round((yaw - home) / 60), 6L);
    }

    @Override
    public void tick() {
        if (!placed) {
            placed = true;
            home = mob.rotationYaw;
        }
        if (kicked > 0) kicked--;
        super.tick();
        // There is somebody looking every way already.
        mob.rotationYaw = mob.renderYawOffset = mob.rotationYawHead = home;
        double r = Math.toRadians(home);
        mob.getLookHelper().setLookPosition(mob.posX - Math.sin(r) * 9, mob.posY + mob.getEyeHeight(), mob.posZ + Math.cos(r) * 9, 360, 360);
    }

    // ---- what is said

    @Override
    protected void arriving(int t) {
        if (t == 4 || t == 11 || t == 15 || t == 34) own("boss.res.lamp", 1.8f, t == 34 ? 1 : 1.3f);
        if (t == 34) own("boss.res.rise", 2.4f, 1);
        if (t >= 42 && t < 72 && t % 5 == 2) own("boss.res.spring", 1.5f, .8f + (t - 42) * .012f);
        if (t == 76) own("boss.res.gavel", 2.4f, 1);
        if (t == 80) own("boss.res.say", 2.2f, 1);
        if (t == 77) run.announce("", "Item one on the agenda: you. All those in favour?", City.VOICE);
    }

    @Override
    protected void changing() {
        own("boss.res.hurt", 2.6f, .8f);
        for (int i = 0; i < 6; i++) cue(8 + i * 5, "boss.res.hand", 1.8f, .8f + i * .08f);
        cue(38, "boss.res.lamp", 2.4f, .6f);
        cue(40, "boss.res.rise", 3, .8f);
        cue(CHANGE_BLOW - 2, "boss.res.aye", 3, .85f);
        cue(CHANGE_BLOW, "boss.res.gavel", 3, .7f);
    }

    @Override
    protected String changeLine() {
        return "The motion is carried. Please be upstanding.";
    }

    @Override
    protected void dying(int t) {
        if (t == 2) own("boss.res.hurt", 2.8f, .7f);
        if (t >= 10 && t <= 50 && t % 8 == 2) own("boss.res.spring", 1.6f, 1 - t * .008f);
        if (t == 18 || t == 27 || t == 33 || t == 58) own("boss.res.lamp", 2, 1.2f - t * .006f);
        if (t == 62) own("boss.res.sit", 3, .7f);
        if (t == 92) own("boss.res.gavel", 1.6f, .8f);
        if (t == 74) run.announce("", "Meeting closed. Next door has asked about your flat.", City.VOICE);
    }

    @Override
    protected String swat() {
        return "boss.res.kick";
    }

    // ---- between items

    /** Shuffles about the middle of the room on twelve slippers, any way round, and kicks whoever stays at its feet. */
    @Override
    protected void roam(EntityPlayerMP p, double dist) {
        mob.getNavigator().clearPathEntity();
        double cx = fight.centerX(), cz = fight.centerZ(), tx = p.posX, tz = p.posZ, out = Math.hypot(tx - cx, tz - cz), leash = Math.min(4.5, fight.arenaRadius() * .35);
        if (out > leash) {
            tx = cx + (tx - cx) / out * leash;
            tz = cz + (tz - cz) / out * leash;
        }
        double dx = tx - mob.posX, dz = tz - mob.posZ, d = Math.hypot(dx, dz), pace = phase == 1 ? .032 : .055;
        if (d > .6 && dist > girth() + 1.6) {
            mob.motionX = dx / d * pace;
            mob.motionZ = dz / d * pace;
        }
        if (kicked > 0 || cooldown < 14 || dist > girth() + 2.4) return;
        kicked = 66;
        begin(0, 20);
        float yaw = home + 60 * member(yawTo(mob.posX, mob.posZ, p.posX, p.posZ));
        strike(Shape.cone(mob.posX, mob.posZ, yaw, girth() + 3, 32), 18, RED, .8f, .8);
        cue(16, swat(), 1.8f, 1);
    }

    /** The settee's own sort of wreckage. */
    @Override
    protected void strike(final Shape s, int delay, int color, final float mul, final double knock) {
        run.telegraph(mob, s, delay, color, new Runnable() {
            @Override
            public void run() {
                if (mob.isDead || mob.getHealth() <= 0) return;
                run.hitPlayers(mob, s, mob.damage * mul, knock);
                if (s.type == Shape.Type.CIRCLE) run.burstShape(s, EnumParticleTypes.CLOUD);
            }
        });
    }

    private void sixth(int wait, int i, int delay, float mul) {
        strikeLater(wait, Shape.cone(mob.posX, mob.posZ, home + i * 60, FAR, 30), delay, ROSE, mul, .5);
    }

    // ---- the agenda

    @Override
    protected void attack(int a, EntityPlayerMP p) {
        switch (a) {
            case 0: show(); break;
            case 1: neighbour(); break;
            case 2: round(); break;
            case 3: unanimous(p); break;
            default: seat();
        }
    }

    /** A show of hands. Every sixth that is voted for goes, and then the count is taken again. */
    private void show() {
        int[][] ways = phase == 1 ? SEATED : STANDING;
        int way = rand.nextInt(ways.length);
        int[] counts = ways[way];
        // Which way it was is all the body needs to be told.
        windup = (counts.length - 1) * COUNT + CARRIED + 8 + way;
        for (int c = 0; c < counts.length; c++) {
            int at = c * COUNT;
            for (int i = 0; i < 6; i++) if ((counts[c] >> i & 1) != 0) sixth(at + MARKED, i, CARRIED - MARKED, 1.15f);
            cue(at + 1, "boss.res.hand", 1.8f, 1 + c * .1f);
            cue(at + CARRIED - 1, "boss.res.gavel", 2.2f, 1 + c * .06f);
            cue(at + CARRIED, "boss.res.spring", 2.6f, 1 - c * .08f);
        }
        own("boss.res.say", 2, 1);
    }

    /** Love thy neighbour: a sleeve under the carpet for each of them, three times over, and it pulls. */
    private void neighbour() {
        final int times = phase == 1 ? 3 : 4, apart = phase == 1 ? 22 : 18;
        windup = times * apart + 16;
        for (int n = 0; n < times; n++) {
            run.later(3 + n * apart, new Runnable() {
                @Override
                public void run() {
                    if (mob.isDead || mob.getHealth() <= 0) return;
                    for (RunPlayer t : run.fighters()) reach(yawTo(mob.posX, mob.posZ, t.entity().posX, t.entity().posZ));
                    own("boss.res.hand", 1.8f, .7f);
                }
            });
            cue(3 + n * apart + 20, "boss.res.grab", 2.4f, .9f + rand.nextFloat() * .2f);
        }
        own("boss.res.say", 2, 1.2f);
    }

    private void reach(float yaw) {
        final Shape s = Shape.line(mob.posX, mob.posZ, yaw, SLEEVE, 1.25);
        run.telegraph(mob, s, 21, GILT, new Runnable() {
            @Override
            public void run() {
                if (mob.isDead || mob.getHealth() <= 0) return;
                for (RunPlayer t : run.fighters()) {
                    EntityPlayerMP e = t.entity();
                    if (!s.contains(e.posX, e.posZ)) continue;
                    float before = e.getHealth();
                    hit(e, mob.damage, false);
                    double dx = mob.posX - e.posX, dz = mob.posZ - e.posZ, d = Math.max(.1, Math.hypot(dx, dz));
                    if (e.getHealth() < before && d > girth() + 2) run.knock(e, dx / d, dz / d, Math.min(1.3, d * .14));
                }
            }
        });
    }

    /** Everybody move round: walls from their flats go round the room, and each only stands for a moment, so what it has just left is safe. */
    private void round() {
        int walls = phase == 1 ? 2 : 3, steps = 360 / walls / ROUND_TURN + 1;
        windup = ROUND_FIRST + steps * ROUND_STEP + 18;
        for (int k = 0; k < steps; k++) {
            for (int w = 0; w < walls; w++) strikeLater(k * ROUND_STEP, Shape.cone(mob.posX, mob.posZ, home + w * 360f / walls + k * ROUND_TURN, FAR, 8.5), ROUND_FIRST, STEEL, 1.1f, .3);
            cue(ROUND_FIRST + k * ROUND_STEP, "boss.res.wall", 1.5f, .8f + k * .03f);
        }
        own("boss.res.rise", 2, 1.3f);
        cue(ROUND_FIRST + steps * ROUND_STEP, "boss.res.sit", 1.8f, 1.2f);
    }

    /** Unanimous, but for one, and that is where to be. Then they turn on that one. */
    private void unanimous(EntityPlayerMP p) {
        // Never more than a third of the way round from somebody.
        int out = Math.floorMod(member(yawTo(mob.posX, mob.posZ, p.posX, p.posZ)) + 1 + rand.nextInt(2) * 4 + (rand.nextInt(3) == 0 ? 1 : 0), 6);
        windup = ALL_CARRIED + 34 + out;
        for (int i = 0; i < 6; i++) if (i != out) sixth(ALL_MARKED, i, ALL_CARRIED - ALL_MARKED, 1.8f);
        run.announce("", "Carried, with one abstention.", City.VOICE);
        cue(2, "boss.res.hand", 2.4f, .8f);
        cue(14, "boss.res.aye", 2.4f, 1);
        cue(ALL_CARRIED - 1, "boss.res.gavel", 3, .8f);
        cue(ALL_CARRIED, "boss.res.spring", 3, .8f);
        run.later(ALL_CARRIED + 4, new Runnable() {
            @Override
            public void run() {
                if (mob.isDead || mob.getHealth() <= 0) return;
                for (RunPlayer t : run.fighters()) strike(Shape.circle(t.entity().posX, t.entity().posZ, 2.3), 22, ROSE, 1.3f, .6);
            }
        });
        cue(ALL_CARRIED + 25, "boss.res.bed", 2.6f, 1);
        cooldown = 66;
    }

    /** Is this seat taken? */
    private void seat() {
        final int times = 3;
        windup = times * SEAT + 10;
        for (int n = 0; n < times; n++) {
            run.later(n * SEAT, new Runnable() {
                @Override
                public void run() {
                    if (mob.isDead || mob.getHealth() <= 0 || run.fighters().isEmpty()) return;
                    EntityPlayerMP t = run.fighters().get(rand.nextInt(run.fighters().size())).entity();
                    double[] to = clampToArena(t.posX, t.posZ);
                    if (fight.standable(to[0], to[1])) hop(to[0], to[1]);
                    else hop(fight.centerX(), fight.centerZ());
                }
            });
            cue(n * SEAT + SEAT_UP, "boss.res.rise", 1.8f, 1.2f);
            cue(n * SEAT + SEAT_DOWN, "boss.res.sit", 3, 1);
        }
        own("boss.res.say", 2, .8f);
    }

    private void hop(final double x, final double z) {
        final double fx = mob.posX, fz = mob.posZ;
        strike(Shape.circle(x, z, 3.9), SEAT_DOWN, RED, 1.5f, .9);
        for (int i = SEAT_UP; i <= SEAT_DOWN; i++) {
            final double k = (i - SEAT_UP) / (double) (SEAT_DOWN - SEAT_UP);
            run.later(i, new Runnable() {
                @Override
                public void run() {
                    if (mob.isDead || mob.getHealth() <= 0) return;
                    double nx = fx + (x - fx) * k, nz = fz + (z - fz) * k;
                    mob.setPosition(nx, fight.floorY(nx, nz), nz);
                    mob.motionX = mob.motionZ = 0;
                }
            });
        }
    }
}
