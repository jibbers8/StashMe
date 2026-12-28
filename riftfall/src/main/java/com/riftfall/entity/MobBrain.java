package com.riftfall.entity;

import com.riftfall.Riftfall;
import com.riftfall.core.Shape;
import com.riftfall.run.Fight;
import com.riftfall.run.Run;
import com.riftfall.run.RunPlayer;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.world.WorldServer;

import java.util.HashSet;
import java.util.Random;
import java.util.Set;

/**
 * Server-side decision making for ordinary enemies. Every blow is wound up first, so there is always something to read,
 * and anything that hits hard or covers ground is marked on the floor as well. Each enemy has one thing only it does.
 *
 * <p>Attacks are numbered per enemy and the number goes to the client with the windup, which is how the body knows
 * what to do. The numbers here and in client/render/Act1Mobs, Act2Mobs and Act3Mobs have to agree.
 */
public class MobBrain {
    private static final int WARN = 0xFF5030;
    private static final int SLOWNESS = 2;

    protected final EntityRiftMob mob;
    protected final Run run;
    protected final Fight fight;
    protected final Random rand;
    /** Ticks left of a committed attack during which the mob stands still. */
    public int windup;
    public int windupTotal;
    public int move;
    /** Ticks left of lying winded, or shut up tight, after an attack. */
    public int down;
    /** Gone under the floor and not yet up again. */
    public boolean aloft;
    protected int cooldown;
    protected RunPlayer target;
    private int melee;
    private int repath;
    /** Raised when an attack is broken off, so what it had planned comes to nothing. */
    private int attempt;
    private Float facing;
    /** Enough of the others are already at it. Nothing starts a blow while this is set. */
    private boolean waiting;

    private int rush, rushBack;
    private double rushX, rushZ;
    private float rushDamage;
    private final Set<RunPlayer> rushed = new HashSet<RunPlayer>();
    private Runnable afterRush;
    private boolean split;
    /** It has gone off already, so there is nothing left in it to go off when it dies. */
    private boolean spent;
    private float heard = -1;
    private int bark;

    public MobBrain(EntityRiftMob mob) {
        this.mob = mob;
        this.run = mob.run;
        this.fight = mob.fight;
        this.rand = mob.getRNG();
        // The way in was warning enough. Whoever has arrived has something to do.
        this.cooldown = 4 + rand.nextInt(14);
    }

    public void tick() {
        if (melee > 0) melee--;
        if (cooldown > 0) cooldown--;
        if (target == null || !target.targetable() || mob.ticksExisted % 40 == 0) target = run.nearest(mob.posX, mob.posZ, 64);
        if (rush > 0) {
            tickRush();
            return;
        }
        if (windup > 0) {
            windup--;
            stop();
            if (facing != null) face(facing);
            return;
        }
        facing = null;
        // Nothing stays out of sight, where it cannot be hit, once it is done with what it went there for.
        if (!mob.kind.boss()) aloft = false;
        if (down > 0) {
            down--;
            stop();
            return;
        }
        if (mob.kind == MobKind.DUMMY) {
            stop();
            // It never holds anything against anybody for long.
            if (mob.hurtTime == 0) mob.setHealth(mob.getMaxHealth());
            return;
        }
        if (target == null) {
            mob.getNavigator().clearPathEntity();
            return;
        }
        EntityPlayerMP p = target.entity();
        double dist = mob.getDistanceToEntity(p);
        mob.getLookHelper().setLookPositionWithEntity(p, 30, 30);
        waiting = !mob.kind.boss() && !mob.elite() && fight.crowded();
        // Every special attack looks at its cooldown first, so this is all it takes to hold one back.
        if (waiting && cooldown == 0) cooldown = 1;
        act(p, dist);
    }

    protected void act(EntityPlayerMP p, double dist) {
        switch (mob.kind) {
            case HUSK: meter(p, dist); break;
            case BONE_ARCHER: pillarBox(p, dist); break;
            case BLASTLING: balloon(p, dist); break;
            case WEAVER: parasol(p, dist); break;
            case GRAVEKNIGHT: vending(p, dist); break;
            case CULTIST: crossing(p, dist); break;
            case EMBERLING: courier(p, dist); break;
            case ASHEN_GUARD: bicycle(p, dist); break;
            case CINDERMAGE: frog(p, dist); break;
            case SLAGBOMB: battery(p, dist); break;
            case FORGE_GOLEM: gorilla(p, dist); break;
            case FLAMECALLER: helpDesk(p, dist); break;
            case VOIDLING: cover(p, dist); break;
            case STALKER: hose(p, dist); break;
            case NULL_SEER: replacement(p, dist); break;
            case HERALD: nightLight(p, dist); break;
            case SENTINEL: bath(p, dist); break;
            case DREADNOUGHT: basket(p, dist); break;
            case ANCHOR: speaker(); break;
            default:
        }
    }

    // ---- what the rest of the fight may ask

    public boolean rushing() {
        return rush > 0;
    }

    /** Neither winding up, nor in the middle of anything, nor getting over it. */
    boolean idle() {
        return windup <= 0 && rush <= 0 && down <= 0 && !aloft;
    }

    void goAtOnce() {
        cooldown = melee = repath = 0;
    }

    public boolean untouchable() {
        return aloft;
    }

    /** What is left of a blow after everything else. */
    public float bear(float amount) {
        return mob.kind == MobKind.DUMMY ? Math.min(amount, mob.getHealth() - 1) : amount;
    }

    /** How much of a blow gets through. */
    public float guard(EntityPlayerMP by) {
        if (down <= 0) return 1;
        // Flat on its face, or shut up tight.
        if (mob.kind == MobKind.GRAVEKNIGHT) return 1.3f;
        if (mob.kind == MobKind.BONE_ARCHER && by != null) {
            double r = Math.toRadians(mob.renderYawOffset);
            if ((by.posX - mob.posX) * -Math.sin(r) + (by.posZ - mob.posZ) * Math.cos(r) > 0) return .5f;
        }
        return 1;
    }

    /** Stunned or frozen. The big ones shrug off a short stun, or one hammer would hold them for ever. */
    public void interrupted() {
        if (heavy() && mob.frozenTicks <= 0 && mob.stunTicks < 20) {
            if (windup > 0) windup--;
            return;
        }
        attempt++;
        windup = rush = rushBack = 0;
        aloft = false;
        afterRush = null;
    }

    private boolean heavy() {
        return mob.kind.cost >= 2.5f;
    }

    protected boolean ready() {
        return !mob.isDead && mob.getHealth() > 0 && mob.frozenTicks <= 0 && mob.stunTicks <= 0;
    }

    // ---- building blocks

    /** Something an attack will do later, provided nobody interrupts it first. */
    protected abstract class Blow implements Runnable {
        private final int mine = attempt;

        @Override
        public final void run() {
            if (mine == attempt && !mob.isDead && mob.getHealth() > 0 && mob.frozenTicks <= 0 && (heavy() || mob.stunTicks <= 0)) land();
        }

        abstract void land();
    }

    /** Commits to an attack: stand still for this long, showing which one it is. */
    protected void begin(int move, int ticks) {
        if (windup <= 0) fight.commit();
        this.move = move;
        windup = windupTotal = ticks;
    }

    private void warn(Shape s, int ticks, Blow b) {
        run.telegraph(mob, s, ticks, WARN, b);
    }

    protected void stop() {
        mob.getNavigator().clearPathEntity();
        mob.motionX *= .5;
        mob.motionZ *= .5;
    }

    protected void face(float yaw) {
        facing = yaw;
        mob.rotationYaw = mob.renderYawOffset = mob.rotationYawHead = yaw;
    }

    protected float faceTarget(EntityPlayerMP p) {
        float yaw = yawTo(mob.posX, mob.posZ, p.posX, p.posZ);
        face(yaw);
        return yaw;
    }

    /** Hangs about just out of reach, where it can be seen, until there is room to join in. */
    private void circle(EntityPlayerMP p) {
        repath = 12 + rand.nextInt(8);
        double a = Math.atan2(mob.posZ - p.posZ, mob.posX - p.posX) + (mob.getEntityId() % 2 == 0 ? .5 : -.5);
        double x = p.posX + Math.cos(a) * 3.6, z = p.posZ + Math.sin(a) * 3.6;
        if (fight.standable(x, z)) mob.getNavigator().tryMoveToXYZ(x, fight.floorY(x, z), z, .9);
        else mob.getNavigator().clearPathEntity();
    }

    protected void follow(EntityPlayerMP p, double speed) {
        // Close enough to hit is close enough. Any nearer and all the player can see is its paint.
        if (!waiting && Math.hypot(p.posX - mob.posX, p.posZ - mob.posZ) < reach(p) - .1 && Math.abs(p.posY - mob.posY) < 1.5) {
            mob.getNavigator().clearPathEntity();
            repath = 0;
            return;
        }
        if (--repath > 0) return;
        if (waiting && Math.hypot(p.posX - mob.posX, p.posZ - mob.posZ) < 4.5) {
            circle(p);
            return;
        }
        repath = 5 + rand.nextInt(5);
        mob.getNavigator().tryMoveToEntityLiving(p, speed);
    }

    private double reach(EntityPlayerMP p) {
        return (mob.kind.boss() ? 2.2 : 1.1) + mob.width * .5 + p.width * .5;
    }

    protected boolean near(EntityPlayerMP p, double dist, double extra) {
        return dist <= reach(p) + extra && Math.abs(p.posY - mob.posY) < 2.5 && mob.canEntityBeSeen(p);
    }

    /** Close in and swing. The swing takes a moment, and stepping back out of it works. */
    protected void chase(EntityPlayerMP p, double dist, int move, int ticks, final double extra, final float mul, final int slow) {
        follow(p, 1);
        if (melee > 0 || waiting || !near(p, dist, .2 + extra)) return;
        melee = ticks + 16;
        begin(move, ticks);
        faceTarget(p);
        final EntityPlayerMP t = p;
        run.later(ticks, new Blow() {
            @Override
            void land() {
                if (!near(t, mob.getDistanceToEntity(t), .7 + extra)) return;
                hit(t, mob.damage * mul, false);
                if (slow > 0) t.addPotionEffect(new PotionEffect(SLOWNESS, slow, 2, true, false));
            }
        });
    }

    public void hit(EntityPlayerMP p, float amount, boolean ranged) {
        p.hurtResistantTime = Math.min(p.hurtResistantTime, 12);
        if (p.attackEntityFrom(new RiftDamage(mob, ranged), amount) && mob.traits.contains(EliteTrait.VAMPIRIC)) mob.heal(mob.getMaxHealth() * .08f);
    }

    /** How long something that keeps its distance has to go without a scratch before it stops keeping it. */
    private static final int BOLD = 300;

    /** Hold a distance band: back off when close, approach when far or out of sight. */
    protected void kite(EntityPlayerMP p, double dist, double near, double far) {
        if (--repath > 0) return;
        repath = 8 + rand.nextInt(8);
        // Left alone for long enough it stops backing off, or whoever wades after it never gets there.
        if (dist < near && mob.unhurt < BOLD) {
            double dx = mob.posX - p.posX, dz = mob.posZ - p.posZ, len = Math.max(.1, Math.sqrt(dx * dx + dz * dz));
            double side = rand.nextBoolean() ? 2.5 : -2.5;
            double x = mob.posX + dx / len * 5 - dz / len * side, z = mob.posZ + dz / len * 5 + dx / len * side;
            if (fight.standable(x, z)) mob.getNavigator().tryMoveToXYZ(x, fight.floorY(x, z), z, 1.1);
            else mob.getNavigator().tryMoveToXYZ(fight.centerX(), fight.floorY(fight.centerX(), fight.centerZ()), fight.centerZ(), 1.1);
        } else if (dist > far || !mob.canEntityBeSeen(p)) {
            mob.getNavigator().tryMoveToEntityLiving(p, 1);
        } else if (rand.nextInt(3) == 0) {
            double x = mob.posX + rand.nextInt(7) - 3, z = mob.posZ + rand.nextInt(7) - 3;
            if (fight.standable(x, z)) mob.getNavigator().tryMoveToXYZ(x, fight.floorY(x, z), z, .8);
        }
    }

    protected static float yawTo(double fx, double fz, double tx, double tz) {
        return (float) Math.toDegrees(Math.atan2(-(tx - fx), tz - fz));
    }

    protected EntityRiftBolt bolt(EntityPlayerMP p, EntityRiftBolt.Style style, double speed, double spread, float dmg) {
        return bolt(p.posX, p.posY + p.height * .5, p.posZ, mob.height * .75, 0, style, speed, spread, dmg);
    }

    /** Fired from a point on the body: this high, and this far out in front. */
    private EntityRiftBolt bolt(double x, double y, double z, double high, double out, EntityRiftBolt.Style style, double speed, double spread, float dmg) {
        double sy = mob.posY + high, dx = x - mob.posX, dz = z - mob.posZ, dy = y - sy;
        double yaw = Math.atan2(dz, dx) + Math.toRadians(spread);
        double flat = Math.sqrt(dx * dx + dz * dz), len = Math.max(.1, Math.sqrt(flat * flat + dy * dy));
        EntityRiftBolt b = new EntityRiftBolt(mob.worldObj, run, style, mob, null, dmg);
        b.setPosition(mob.posX + Math.cos(yaw) * out, sy, mob.posZ + Math.sin(yaw) * out);
        b.launch(Math.cos(yaw) * flat / len * speed, dy / len * speed, Math.sin(yaw) * flat / len * speed);
        mob.worldObj.spawnEntityInWorld(b);
        return b;
    }

    protected void sound(String s, float pitch) {
        sound(s, 1, pitch);
    }

    protected void sound(String s, float volume, float pitch) {
        mob.worldObj.playSoundAtEntity(mob, s, volume, pitch * (.95f + rand.nextFloat() * .1f));
    }

    /** One of the mod's own. */
    protected void own(String s, float volume, float pitch) {
        sound(Riftfall.ID + ":" + s, volume, pitch);
    }

    protected WorldServer world() {
        return (WorldServer) mob.worldObj;
    }

    private void dust(Block b, int count, double wide) {
        dust(b, mob.posX, mob.posY, mob.posZ, count, wide);
    }

    private void dust(Block b, double x, double y, double z, int count, double wide) {
        world().spawnParticle(EnumParticleTypes.BLOCK_DUST, x, y + .2, z, count, wide, .1, wide, .12, Block.getStateId(b.getDefaultState()));
    }

    /** Jumps to a point and comes down on it whatever happened on the way. */
    protected void leapTo(final double x, final double z, final int ticks) {
        double t = Math.max(1, ticks);
        mob.motionY = .08 * t / 2;
        // Air drag is roughly .91 per tick horizontally; this lands close, and the slam snaps to the marker anyway.
        double k = (1 - .91) / (1 - Math.pow(.91, t));
        mob.motionX = (x - mob.posX) * k;
        mob.motionZ = (z - mob.posZ) * k;
        run.later(ticks, new Runnable() {
            @Override
            public void run() {
                if (!mob.isDead && mob.getHealth() > 0) mob.setPositionAndUpdate(x, fight.floorY(x, z), z);
            }
        });
    }

    /** Runs in a straight line, hitting each player once. A run with no damage in it is a jump. It stops at a wall and at the edge of a drop. */
    private void rush(float yaw, double speed, int ticks, float damage, Runnable after) {
        rushX = -Math.sin(Math.toRadians(yaw)) * speed;
        rushZ = Math.cos(Math.toRadians(yaw)) * speed;
        rush = ticks;
        rushDamage = damage;
        rushed.clear();
        afterRush = after;
    }

    /** Through the air to a marked spot, over anything in between. */
    private void hop(double x, double z, int air) {
        leapTo(x, z, air);
        rush(0, 0, air, 0, null);
        rushX = (x - mob.posX) / air;
        rushZ = (z - mob.posZ) / air;
    }

    private void tickRush() {
        rush--;
        double len = Math.max(.01, Math.sqrt(rushX * rushX + rushZ * rushZ)), ux = rushX / len, uz = rushZ / len;
        boolean flying = rushDamage <= 0, edge = !flying && !fight.standable(mob.posX + ux * 1.1, mob.posZ + uz * 1.1);
        mob.motionX = edge ? 0 : rushX;
        mob.motionZ = edge ? 0 : rushZ;
        if (!flying) for (RunPlayer t : run.fighters())
            if (!rushed.contains(t) && t.entity().getDistanceToEntity(mob) < 1.3 + mob.width / 2) {
                rushed.add(t);
                hit(t.entity(), rushDamage, false);
                run.knock(t.entity(), ux, uz, mob.kind.cost >= 2 ? 1.1 : .4);
            }
        if (!flying && mob.isCollidedHorizontally || edge) rush = 0;
        if (rush > 0) return;
        if (afterRush != null) {
            Runnable r = afterRush;
            afterRush = null;
            r.run();
        }
    }

    /** Whatever was going to burst still does, if it was put down at arm's length: smaller, a moment later, and with no side. */
    void fell() {
        if (spent || mob.arriving > 0 || fight.over() || mob.kind != MobKind.BLASTLING && mob.kind != MobKind.SLAGBOMB) return;
        if (run.nearest(mob.posX, mob.posZ, 3) == null) return;
        spent = true;
        final Shape s = Shape.circle(mob.posX, mob.posZ, 1.8);
        final boolean hot = mob.kind == MobKind.SLAGBOMB;
        own(hot ? "mob.charge" : "mob.inflate", 1, 1.6f);
        run.telegraph(null, false, s, 15, WARN, new Runnable() {
            @Override
            public void run() {
                run.hitPlayers(mob, s, mob.damage * .55f, .4);
                for (EntityRiftMob m : fight.mobs())
                    if (m != mob && m.kind != MobKind.ANCHOR && s.contains(m.posX, m.posZ)) m.hurtDirect(null, mob.damage * 1.2f);
                run.burstShape(s, hot ? EnumParticleTypes.FLAME : EnumParticleTypes.CLOUD);
                mob.worldObj.playSoundEffect(s.x, fight.floorY(s.x, s.z), s.z, Riftfall.ID + (hot ? ":mob.zap" : ":mob.pop"), 1.2f, 1.1f);
            }
        });
    }

    /** Turned up, everybody near it hurries. It does not care to be touched, either. */
    private void speaker() {
        if (mob.ticksExisted % 10 == 0)
            for (EntityRiftMob m : fight.mobs()) if (m != mob && m.kind != MobKind.ANCHOR && m.getDistanceToEntity(mob) < 8) m.urged = 15;
        if (bark > 0) bark--;
        float now = mob.getHealth();
        boolean struck = heard >= 0 && now < heard - .01f;
        if (bark > 0) return;
        heard = now;
        if (!struck) return;
        bark = 80;
        own("mob.hum", 1.6f, .6f);
        final Shape s = Shape.circle(mob.posX, mob.posZ, 4);
        warn(s, 24, new Blow() {
            @Override
            void land() {
                run.hitPlayers(mob, s, mob.damage, 1);
                run.shockwave(s.x, s.z, 4);
            }
        });
    }

    // ---- Act 1

    /** Clamps on. Being held by one is a nuisance; being held by one while the others arrive is not. */
    private void meter(EntityPlayerMP p, double dist) {
        chase(p, dist, 1, 12, 0, 1, 16);
        if (windup == 12) own("mob.tick", .8f, .9f);
    }

    /** Opens up along a line, spits the last post down it, and shuts while the next lot comes up. */
    private void pillarBox(EntityPlayerMP p, double dist) {
        kite(p, dist, 6, 13);
        if (cooldown > 0 || dist > 17 || !mob.canEntityBeSeen(p)) return;
        cooldown = 65 + rand.nextInt(25);
        begin(1, 24);
        final float yaw = faceTarget(p);
        final double x = p.posX, y = p.posY + p.height * .5, z = p.posZ;
        own("mob.slot", .9f, .8f);
        warn(Shape.line(mob.posX, mob.posZ, yaw, 16, .45), 24, new Blow() {
            @Override
            void land() {
                bolt(x, y, z, 1, .9, EntityRiftBolt.Style.ARROW, 1.5, 0, mob.damage).life = 16;
                own("mob.spit", 1.2f, .8f);
                own("mob.paper", 1, 1);
                world().spawnParticle(EnumParticleTypes.CLOUD, mob.posX - Math.sin(Math.toRadians(yaw)), mob.posY + 1.1, mob.posZ + Math.cos(Math.toRadians(yaw)), 6, .15, .15, .15, .03);
                double bx = Math.sin(Math.toRadians(yaw)), bz = -Math.cos(Math.toRadians(yaw));
                if (fight.standable(mob.posX + bx * 1.5, mob.posZ + bz * 1.5)) {
                    mob.motionX = bx * .35;
                    mob.motionZ = bz * .35;
                }
                down = 34;
                own("mob.slot", 1, .7f);
            }
        });
    }

    /** Drifts up and goes off. The burst does not choose sides, so a good shove sends it back among its friends. */
    private void balloon(EntityPlayerMP p, double dist) {
        if (dist > 2.6 || waiting || Math.abs(p.posY - mob.posY) > 3) {
            follow(p, 1);
            return;
        }
        begin(1, 26);
        own("mob.inflate", 1, 1.1f);
        warn(Shape.circle(mob.posX, mob.posZ, 3.2), 25, new Blow() {
            @Override
            void land() {
                run.hitPlayers(mob, Shape.circle(mob.posX, mob.posZ, 3.2), mob.damage, .7);
                for (EntityRiftMob m : fight.mobs())
                    if (m != mob && m.kind != MobKind.ANCHOR && m.getDistanceToEntity(mob) < 3.2) m.hurtDirect(null, mob.damage * 1.6f);
                spent = true;
                own("mob.pop", 1.6f, .7f);
                com.riftfall.run.Cue.BLAST.on(mob);
                // It was a fruit after all. Pulp, and the skin.
                world().spawnParticle(EnumParticleTypes.BLOCK_CRACK, mob.posX, mob.posY + .9, mob.posZ, 70, .9, .5, .9, .2, Block.getStateId(Blocks.melon_block.getDefaultState()));
                world().spawnParticle(EnumParticleTypes.EXPLOSION_NORMAL, mob.posX, mob.posY + .8, mob.posZ, 14, .9, .4, .9, .12);
                mob.hurtDirect(null, 1e6f);
            }
        });
    }

    /** Circles at arm's length, then shuts, jumps, and opens over a marked spot. Getting out from under it takes a moment. */
    private void parasol(EntityPlayerMP p, double dist) {
        if (cooldown > 0 || dist < 3 || dist > 9 || !mob.onGround) {
            if (dist < 6 && dist > 2.4 && melee <= 0 && rand.nextInt(4) == 0) {
                double a = Math.atan2(mob.posZ - p.posZ, mob.posX - p.posX) + (mob.getEntityId() % 2 == 0 ? .9 : -.9);
                double x = p.posX + Math.cos(a) * 2, z = p.posZ + Math.sin(a) * 2;
                if (fight.standable(x, z)) mob.getNavigator().tryMoveToXYZ(x, fight.floorY(x, z), z, 1.1);
                repath = 6;
            }
            chase(p, dist, 1, 12, 0, 1, 0);
            return;
        }
        final double x = p.posX + p.motionX * 5, z = p.posZ + p.motionZ * 5;
        if (!fight.standable(x, z)) return;
        cooldown = 80 + rand.nextInt(30);
        begin(2, 14);
        faceTarget(p);
        own("mob.canopy", 1, 1.3f);
        final int air = 11;
        run.later(14, new Blow() {
            @Override
            void land() {
                hop(x, z, air);
            }
        });
        final Shape s = Shape.circle(x, z, 1.7);
        warn(s, 14 + air, new Blow() {
            @Override
            void land() {
                run.hitPlayers(mob, s, mob.damage * 1.3f, 0);
                for (RunPlayer t : run.fighters())
                    if (s.contains(t.entity().posX, t.entity().posZ)) t.entity().addPotionEffect(new PotionEffect(SLOWNESS, 45, 2, true, false));
                world().spawnParticle(EnumParticleTypes.CLOUD, x, fight.floorY(x, z) + .3, z, 16, .9, .1, .9, .04);
                own("mob.canopy", 1.4f, .7f);
            }
        });
    }

    /** Falls on you, as these do, and then has to get up. */
    private void vending(EntityPlayerMP p, double dist) {
        if (cooldown > 0 || dist > 4) {
            chase(p, dist, 2, 14, 0, .7f, 0);
            return;
        }
        cooldown = 95 + rand.nextInt(30);
        begin(1, 28);
        final Shape s = Shape.line(mob.posX, mob.posZ, faceTarget(p), 4.4, 1.15);
        own("mob.hum", 1.4f, .8f);
        warn(s, 28, new Blow() {
            @Override
            void land() {
                run.hitPlayers(mob, s, mob.damage * 1.5f, .5);
                double r = Math.toRadians(s.yaw);
                for (int i = 1; i < 5; i++) {
                    double x = mob.posX - Math.sin(r) * i, z = mob.posZ + Math.cos(r) * i;
                    world().spawnParticle(EnumParticleTypes.BLOCK_DUST, x, fight.floorY(x, z) + .1, z, 14, .6, .05, .6, .1, Block.getStateId(Blocks.stone.getDefaultState()));
                }
                com.riftfall.run.Cue.SHOCK.on(mob);
                own("mob.crash", 1.4f, .6f);
                own("mob.drop", 1, .9f);
                down = 44;
            }
        });
    }

    /** Red, amber, green, each where you were going to be. */
    private void crossing(EntityPlayerMP p, double dist) {
        kite(p, dist, 7, 14);
        // Whoever is marked can see who by. It walks until they do.
        if (cooldown > 0 || dist > 18 || !mob.canEntityBeSeen(p)) return;
        cooldown = 115 + rand.nextInt(35);
        begin(1, 46);
        faceTarget(p);
        final EntityPlayerMP t = p;
        final float[] notes = {1.5f, 1.2f, 1f};
        for (int i = 0; i < 3; i++) {
            final float note = notes[i];
            // Three marks in a row are there to keep somebody moving, not to take half of whoever is slow off the first.
            final float dmg = mob.damage * (i == 0 ? 1 : .55f);
            run.later(1 + i * 12, new Blow() {
                @Override
                void land() {
                    final Shape s = Shape.circle(t.posX + t.motionX * 5, t.posZ + t.motionZ * 5, 2.1);
                    own("mob.beep", 1.3f, note);
                    warn(s, 24, new Blow() {
                        @Override
                        void land() {
                            run.hitPlayers(mob, s, dmg, .3);
                            double y = fight.floorY(s.x, s.z);
                            dust(Blocks.dirt, s.x, y, s.z, 30, .9);
                            world().playSoundEffect(s.x, y, s.z, Riftfall.ID + ":mob.roots", 1.2f, note * .8f);
                        }
                    });
                }
            });
        }
    }

    // ---- Act 2

    /** Flies in, curls up, and delivers. */
    private void courier(EntityPlayerMP p, double dist) {
        if (cooldown > 0 || dist > 4 || dist < 1 || Math.abs(p.posY - mob.posY) > 1.6 || !mob.canEntityBeSeen(p)) {
            follow(p, dist < 2 && cooldown > 0 ? .6 : 1);
            return;
        }
        cooldown = 34 + rand.nextInt(14);
        begin(1, 13);
        final float yaw = faceTarget(p);
        own("mob.buzz", 1, 1.4f);
        run.later(13, new Blow() {
            @Override
            void land() {
                mob.motionY = .30;
                rush(yaw, .52, 8, mob.damage, null);
                own("mob.dive", 1, 1);
            }
        });
    }

    /** Nine blocks, flat out. Wherever it stops, what was in the basket goes over the front. */
    private void bicycle(EntityPlayerMP p, double dist) {
        if (cooldown > 0 || dist < 3 || dist > 11 || !mob.canEntityBeSeen(p)) {
            chase(p, dist, 2, 13, .7, .8f, 0);
            return;
        }
        cooldown = 125 + rand.nextInt(40);
        begin(1, 24);
        final float yaw = faceTarget(p);
        own("mob.freewheel", 1.3f, .9f);
        warn(Shape.line(mob.posX, mob.posZ, yaw, 9, 1.1), 24, new Blow() {
            @Override
            void land() {
                own("mob.freewheel", 1, 1.5f);
                rush(yaw, .95, 9, mob.damage * 1.25f, new Runnable() {
                    @Override
                    public void run() {
                        double r = Math.toRadians(yaw), x = mob.posX - Math.sin(r) * 1.7, z = mob.posZ + Math.cos(r) * 1.7;
                        run.fireZone(null, x, z, 1.7, 70, mob.damage * .3f);
                        world().spawnParticle(EnumParticleTypes.LAVA, x, mob.posY + .8, z, 10, .5, .2, .5, 0);
                        own("mob.brake", 1.2f, 1);
                        own("mob.bars", .7f, 1.2f);
                        down = 28;
                    }
                });
            }
        });
    }

    /** Needs a breath before it can do anything. Near to, it blows you off your feet; further away, it returns what it was fed. */
    private void frog(final EntityPlayerMP p, double dist) {
        kite(p, dist, 5.5, 12);
        if (cooldown > 0 || dist > 17 || !mob.canEntityBeSeen(p)) return;
        cooldown = 70 + rand.nextInt(30);
        final RunPlayer t = target;
        if (dist < 4.8) {
            begin(2, 20);
            final Shape s = Shape.cone(mob.posX, mob.posZ, faceTarget(p), 6, 34);
            own("mob.croak", 1.2f, .7f);
            warn(s, 20, new Blow() {
                @Override
                void land() {
                    run.hitPlayers(mob, s, mob.damage * .6f, 1.5);
                    run.burstShape(s, EnumParticleTypes.CLOUD);
                    run.burstShape(s, EnumParticleTypes.FLAME);
                    own("mob.gust", 1.2f, 1);
                }
            });
            return;
        }
        begin(1, 22);
        faceTarget(p);
        own("mob.croak", 1.1f, 1);
        run.later(22, new Blow() {
            @Override
            void land() {
                if (!t.targetable()) return;
                own("mob.spit", 1.3f, .9f);
                for (int i = -1; i <= 1; i++) bolt(p.posX, p.posY + p.height * .5, p.posZ, .75, .9, EntityRiftBolt.Style.FIRE, .7, i * 15, mob.damage);
            }
        });
    }

    /** Leaves some of itself behind wherever it goes, and all of itself where it stops. */
    private void battery(EntityPlayerMP p, double dist) {
        if (dist > 2.7 || waiting || Math.abs(p.posY - mob.posY) > 3) {
            follow(p, 1);
            if (mob.ticksExisted % 16 == 0 && mob.onGround) run.fireZone(null, mob.posX, mob.posZ, .8, 34, mob.damage * .12f);
            return;
        }
        begin(1, 30);
        own("mob.charge", 1.2f, 1);
        warn(Shape.circle(mob.posX, mob.posZ, 3.3), 29, new Blow() {
            @Override
            void land() {
                run.hitPlayers(mob, Shape.circle(mob.posX, mob.posZ, 3.3), mob.damage, .6);
                com.riftfall.run.Cue.BLAST.on(mob);
                own("mob.zap", 1.4f, .8f);
                world().spawnParticle(EnumParticleTypes.LAVA, mob.posX, mob.posY + .5, mob.posZ, 24, 1d, .3, 1d, 0d);
                world().spawnParticle(EnumParticleTypes.FLAME, mob.posX, mob.posY + .5, mob.posZ, 40, .5, .3, .5, .16);
                world().spawnParticle(EnumParticleTypes.SMOKE_LARGE, mob.posX, mob.posY + .7, mob.posZ, 20, .8, .3, .8, .05);
                spent = true;
                run.fireZone(null, mob.posX, mob.posZ, 2.5, 80, mob.damage * .25f);
                mob.hurtDirect(null, 1e6f);
            }
        });
    }

    /** Slow, inside all that railing, until enough of it is off. What is left is quicker. */
    private void gorilla(EntityPlayerMP p, double dist) {
        final boolean out = mob.getHealth() < mob.getMaxHealth() * .5f;
        if (out && !split) {
            split = true;
            mob.speedMul *= 1.3;
            dust(Blocks.leaves2, 60, .8);
            own("mob.bars", 1.5f, .8f);
            own("mob.growl", 1.2f, 1.2f);
            cooldown = Math.min(cooldown, 20);
        }
        if (cooldown > 0 || dist > 5) {
            chase(p, dist, 2, out ? 13 : 18, .5, .8f, 0);
            return;
        }
        cooldown = out ? 70 : 90;
        begin(1, out ? 24 : 30);
        faceTarget(p);
        own("mob.growl", 1.3f, .9f);
        final double r = out ? 4 : 4.8;
        final Shape s = Shape.circle(mob.posX, mob.posZ, r);
        warn(s, windup, new Blow() {
            @Override
            void land() {
                run.hitPlayers(mob, s, mob.damage * 1.2f, .9);
                run.shockwave(s.x, s.z, r);
                dust(Blocks.leaves2, 40, 1.6);
            }
        });
    }

    /** Puts you through. Usually couriers come out; when there are enough of those, it gives you the bottom drawer instead. */
    private void helpDesk(EntityPlayerMP p, double dist) {
        kite(p, dist, 6.5, 13);
        if (cooldown > 0 || dist > 20) return;
        final boolean full = fight.count() >= 14 || dist < 5 || move == 1 && rand.nextBoolean();
        cooldown = full ? 80 : 130;
        final float yaw = faceTarget(p);
        final double r = Math.toRadians(yaw), dx = -Math.sin(r), dz = Math.cos(r);
        own("mob.line", 1.1f, 1);
        own("mob.drawer", 1, .9f);
        if (full) {
            begin(2, 26);
            final Shape s = Shape.line(mob.posX, mob.posZ, yaw, 8, 1);
            warn(s, 26, new Blow() {
                @Override
                void land() {
                    run.hitPlayers(mob, s, mob.damage, .2);
                    own("mob.ooze", 1.5f, .8f);
                    for (int d = 1; d < 8; d += 2) {
                        double x = mob.posX + dx * d, z = mob.posZ + dz * d;
                        if (!fight.standable(x, z)) break;
                        run.fireZone(null, x, z, 1.2, 60, mob.damage * .3f);
                    }
                }
            });
            return;
        }
        begin(1, 30);
        run.later(20, new Blow() {
            @Override
            void land() {
                own("mob.drawer", 1.2f, .7f);
                own("mob.buzz", 1, 1);
                for (int i = -1; i <= 1; i += 2)
                    fight.spawnAt(MobKind.EMBERLING, mob.posX + dx * 1.7 - dz * i * .8, mob.posZ + dz * 1.7 + dx * i * .8);
            }
        });
    }

    // ---- Act 3

    /** Stops. Lifts its lid and drops it, three times. Then it is across the room. */
    private void cover(EntityPlayerMP p, double dist) {
        if (cooldown <= 0 && dist > 1.2 && dist < 5.5 && mob.canEntityBeSeen(p)) {
            cooldown = 45 + rand.nextInt(20);
            begin(1, 14);
            final float yaw = faceTarget(p);
            for (int i = 0; i < 3; i++)
                run.later(2 + i * 4, new Blow() {
                    @Override
                    void land() {
                        own("mob.lid", .9f, 1.5f);
                    }
                });
            run.later(14, new Blow() {
                @Override
                void land() {
                    rush(yaw, .75, 7, mob.damage, null);
                    own("mob.claws", 1, .8f);
                }
            });
            return;
        }
        // Runs in bursts, all of them stopping together, and what has stopped is only a manhole cover.
        if (mob.worldObj.getTotalWorldTime() % 34 < 9 && dist > 2) {
            mob.getNavigator().clearPathEntity();
            repath = 0;
            return;
        }
        follow(p, cooldown > 0 && dist < 2 ? .5 : 1.1);
    }

    /** Goes down where it is and comes up where you are. */
    private void hose(EntityPlayerMP p, double dist) {
        if (cooldown > 0 || dist < 3.5 || dist > 22) {
            chase(p, dist, 1, 13, .8, 1, 0);
            return;
        }
        cooldown = 120 + rand.nextInt(50);
        begin(2, 40);
        faceTarget(p);
        own("mob.flex", 1.3f, .9f);
        final RunPlayer t = target;
        run.later(12, new Blow() {
            @Override
            void land() {
                if (!t.targetable()) {
                    windup = 0;
                    return;
                }
                double x = t.entity().posX, z = t.entity().posZ;
                if (!fight.standable(x, z)) {
                    x = mob.posX;
                    z = mob.posZ;
                }
                aloft = true;
                final Shape s = Shape.circle(x, z, 2);
                final double fx = x, fz = z;
                run.later(19, new Blow() {
                    @Override
                    void land() {
                        // Moved while out of sight, so that it can be heard coming where the mark is.
                        mob.setPositionAndUpdate(fx, fight.floorY(fx, fz), fz);
                        own("mob.rush", 1.5f, 1.4f);
                    }
                });
                warn(s, 28, new Blow() {
                    @Override
                    void land() {
                        aloft = false;
                        windup = 0;
                        down = 16;
                        run.hitPlayers(mob, s, mob.damage * 1.2f, .5);
                        dust(Blocks.stone, 24, .8);
                        own("mob.shatter", 1.2f, .8f);
                    }
                });
            }
        });
    }

    /** Breathes out, and what it breathes goes looking for you. Half dead, it turns out they had made two. */
    private void replacement(final EntityPlayerMP p, double dist) {
        kite(p, dist, 6, 13);
        if (!split && !mob.hollow && mob.getHealth() < mob.getMaxHealth() * .55f) {
            split = true;
            double a = rand.nextDouble() * Math.PI * 2;
            EntityRiftMob twin = fight.spawnAt(mob.kind, mob.posX + Math.cos(a) * 3, mob.posZ + Math.sin(a) * 3);
            if (twin != null) {
                twin.hollow = true;
                twin.noSplit = true;
                twin.damage *= .5f;
                twin.setHealth(twin.getMaxHealth() * .2f);
                own("mob.heart", 1.6f, .7f);
            }
        }
        if (cooldown > 0 || dist > 18 || !mob.canEntityBeSeen(p)) return;
        cooldown = 85 + rand.nextInt(30);
        begin(1, 26);
        faceTarget(p);
        own("mob.breath", 1.4f, 1);
        final RunPlayer t = target;
        run.later(24, new Blow() {
            @Override
            void land() {
                if (!t.targetable()) return;
                own("mob.heart", 1.4f, mob.hollow ? 1.3f : 1);
                bolt(p, EntityRiftBolt.Style.VOID, .42, 0, mob.damage).homing = .045;
            }
        });
    }

    /** Keeps a light on over the others that blades do not like. Come close and the lamp comes round at head height. */
    private void nightLight(EntityPlayerMP p, double dist) {
        kite(p, dist, 8, 15);
        if (mob.ticksExisted % 20 == 0)
            for (EntityRiftMob m : fight.mobs())
                if (m != mob && m.kind != MobKind.ANCHOR && m.getDistanceToEntity(mob) < 8) m.wardTicks = 30;
        if (cooldown > 0 || dist > 3.6) return;
        cooldown = 80;
        begin(1, 22);
        faceTarget(p);
        own("mob.lamp", 1.2f, .8f);
        final Shape s = Shape.circle(mob.posX, mob.posZ, 3.4);
        warn(s, 22, new Blow() {
            @Override
            void land() {
                run.hitPlayers(mob, s, mob.damage, 1);
                world().spawnParticle(EnumParticleTypes.FIREWORKS_SPARK, mob.posX, mob.posY + 1, mob.posZ, 24, 1.6, .2, 1.6, .02);
                own("mob.sweep", 1.4f, 1);
            }
        });
    }

    /** Pounces when you are near, and when you are not, everything in the hot tank. */
    private void bath(EntityPlayerMP p, double dist) {
        if (cooldown > 0 || dist > 13 || !mob.canEntityBeSeen(p)) {
            chase(p, dist, 3, 16, .5, .8f, 0);
            return;
        }
        if (dist > 7 || rand.nextInt(3) == 0) {
            cooldown = 85;
            begin(2, 28);
            final Shape s = Shape.line(mob.posX, mob.posZ, faceTarget(p), 13, .95);
            own("mob.pipes", 1.4f, 1);
            own("mob.rush", 1.3f, .8f);
            warn(s, 28, new Blow() {
                @Override
                void land() {
                    run.hitPlayers(mob, s, mob.damage * .8f, .8);
                    double r = Math.toRadians(s.yaw);
                    for (int d = 1; d < 13; d++) {
                        double x = mob.posX - Math.sin(r) * d, z = mob.posZ + Math.cos(r) * d;
                        world().spawnParticle(EnumParticleTypes.WATER_SPLASH, x, fight.floorY(x, z) + .3, z, 10, .5, .2, .5, .1);
                    }
                    own("mob.splash", 1.8f, .8f);
                }
            });
            return;
        }
        final double x = p.posX, z = p.posZ;
        if (!fight.standable(x, z)) return;
        cooldown = 95;
        begin(1, 20);
        faceTarget(p);
        own("mob.pipes", 1.2f, .7f);
        final int air = 14;
        run.later(20, new Blow() {
            @Override
            void land() {
                hop(x, z, air);
            }
        });
        final Shape s = Shape.circle(x, z, 4);
        warn(s, 20 + air, new Blow() {
            @Override
            void land() {
                run.hitPlayers(mob, s, mob.damage * 1.2f, .9);
                run.shockwave(x, z, 4);
                dust(Blocks.stone, 40, 1.4);
                own("mob.tub", 1.6f, .8f);
                own("mob.splash", 1.2f, .7f);
                down = 14;
            }
        });
    }

    /** Swings out, and, being what it is, swings back. It sheds weight as it is hurt and gets quicker for it. */
    private void basket(EntityPlayerMP p, double dist) {
        follow(p, .85 + .5 * (1 - mob.getHealth() / mob.getMaxHealth()));
        if (cooldown > 0 || !mob.canEntityBeSeen(p)) return;
        if (dist < 2.8) {
            cooldown = 70;
            begin(2, 24);
            faceTarget(p);
            own("mob.chain", 1, .8f);
            final Shape s = Shape.circle(mob.posX, mob.posZ, 3.1);
            warn(s, 24, new Blow() {
                @Override
                void land() {
                    run.hitPlayers(mob, s, mob.damage * 1.2f, .8);
                    run.shockwave(s.x, s.z, 3);
                    own("mob.clank", 1, .4f);
                    dust(Blocks.dirt, 40, 1.3);
                    down = 12;
                }
            });
            return;
        }
        if (dist > 10) return;
        cooldown = 100;
        begin(1, 26);
        final float yaw = faceTarget(p);
        own("mob.chain", 1, 1);
        warn(Shape.line(mob.posX, mob.posZ, yaw, 9, 1.3), 26, new Blow() {
            @Override
            void land() {
                own("mob.sweep", 1.4f, .6f);
                rush(yaw, 1, 9, mob.damage * 1.2f, new Runnable() {
                    @Override
                    public void run() {
                        begin(3, 16);
                        final float back = yaw + 180;
                        warn(Shape.line(mob.posX, mob.posZ, back, 8, 1.3), 16, new Blow() {
                            @Override
                            void land() {
                                own("mob.sweep", 1.4f, .6f);
                                rush(back, 1, 8, mob.damage * 1.2f, null);
                            }
                        });
                    }
                });
            }
        });
    }
}
