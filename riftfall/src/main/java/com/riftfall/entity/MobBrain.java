package com.riftfall.entity;

import com.riftfall.core.Shape;
import com.riftfall.run.Fight;
import com.riftfall.run.Run;
import com.riftfall.run.RunPlayer;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.world.WorldServer;

import java.util.Random;

/** Server-side decision making for ordinary enemies. Anything that hits hard is telegraphed first. */
public class MobBrain {
    protected final EntityRiftMob mob;
    protected final Run run;
    protected final Fight fight;
    protected final Random rand;
    /** Ticks left of a committed attack during which the mob stands still. */
    public int windup;
    protected int cooldown;
    private int melee;
    private int repath;
    private int charge;
    private double chargeX, chargeZ;
    protected RunPlayer target;

    public MobBrain(EntityRiftMob mob) {
        this.mob = mob;
        this.run = mob.run;
        this.fight = mob.fight;
        this.rand = mob.getRNG();
        this.cooldown = 20 + rand.nextInt(40);
    }

    public void tick() {
        if (melee > 0) melee--;
        if (cooldown > 0) cooldown--;
        if (target == null || !target.targetable() || mob.ticksExisted % 40 == 0) target = run.nearest(mob.posX, mob.posZ, 64);
        if (target == null) {
            mob.getNavigator().clearPathEntity();
            return;
        }
        if (charge > 0) {
            tickCharge();
            return;
        }
        if (windup > 0) {
            windup--;
            stop();
            return;
        }
        EntityPlayerMP p = target.entity();
        double dist = mob.getDistanceToEntity(p);
        mob.getLookHelper().setLookPositionWithEntity(p, 30, 30);
        act(p, dist);
    }

    protected void act(EntityPlayerMP p, double dist) {
        switch (mob.kind.behavior) {
            case SHOOTER: shooter(p, dist); break;
            case BOMBER: bomber(p, dist); break;
            case LEAPER: leaper(p, dist); break;
            case CHARGER: charger(p, dist); break;
            case CASTER: caster(p, dist); break;
            case SLAMMER: slammer(p, dist); break;
            case SUMMONER: summoner(p, dist); break;
            case BLINKER: blinker(p, dist); break;
            case WARDER: warder(p, dist); break;
            case ANCHOR: break;
            default: chase(p, dist);
        }
    }

    // ---- building blocks

    protected void stop() {
        mob.getNavigator().clearPathEntity();
        mob.motionX *= .5;
        mob.motionZ *= .5;
    }

    protected void chase(EntityPlayerMP p, double dist) {
        if (--repath <= 0) {
            repath = 5 + rand.nextInt(5);
            mob.getNavigator().tryMoveToEntityLiving(p, 1);
        }
        double reach = 1.1 + mob.width * .5 + p.width * .5;
        double dy = Math.abs(p.posY - mob.posY);
        if (dist <= reach + .3 && dy < 2.5 && melee <= 0 && mob.canEntityBeSeen(p)) {
            melee = 20;
            mob.swingItem();
            hit(p, mob.damage, false);
        }
    }

    public void hit(EntityPlayerMP p, float amount, boolean ranged) {
        p.hurtResistantTime = Math.min(p.hurtResistantTime, 12);
        if (p.attackEntityFrom(new RiftDamage(mob, ranged), amount) && mob.traits.contains(EliteTrait.VAMPIRIC)) mob.heal(mob.getMaxHealth() * .08f);
    }

    /** Hold a distance band: back off when close, approach when far or out of sight. */
    protected void kite(EntityPlayerMP p, double dist, double near, double far) {
        if (--repath > 0) return;
        repath = 8 + rand.nextInt(8);
        if (dist < near) {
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
        double sy = mob.posY + mob.height * .75;
        double dx = p.posX - mob.posX, dz = p.posZ - mob.posZ, dy = p.posY + p.height * .5 - sy;
        double yaw = Math.atan2(dz, dx) + Math.toRadians(spread);
        double flat = Math.sqrt(dx * dx + dz * dz), len = Math.max(.1, Math.sqrt(flat * flat + dy * dy));
        EntityRiftBolt b = new EntityRiftBolt(mob.worldObj, run, style, mob, null, dmg);
        b.setPosition(mob.posX, sy, mob.posZ);
        b.launch(Math.cos(yaw) * flat / len * speed, dy / len * speed, Math.sin(yaw) * flat / len * speed);
        mob.worldObj.spawnEntityInWorld(b);
        return b;
    }

    protected void sound(String s, float pitch) {
        mob.worldObj.playSoundAtEntity(mob, s, 1f, pitch);
    }

    protected WorldServer world() {
        return (WorldServer) mob.worldObj;
    }

    // ---- behaviours

    private void shooter(final EntityPlayerMP p, double dist) {
        kite(p, dist, 6, 13);
        if (cooldown > 0 || dist > 18 || !mob.canEntityBeSeen(p)) return;
        cooldown = 55 + rand.nextInt(25);
        windup = 12;
        final RunPlayer t = target;
        sound(mob.kind == MobKind.BONE_ARCHER ? "random.bow" : "mob.ghast.charge", 1.4f);
        run.later(12, new Runnable() {
            @Override
            public void run() {
                if (!ready() || !t.targetable()) return;
                switch (mob.kind) {
                    case CINDERMAGE:
                        for (int i = -1; i <= 1; i++) bolt(p, EntityRiftBolt.Style.FIRE, .75, i * 14, mob.damage);
                        break;
                    case NULL_SEER:
                        bolt(p, EntityRiftBolt.Style.VOID, .42, 0, mob.damage).homing = .045;
                        break;
                    default:
                        bolt(p, EntityRiftBolt.Style.ARROW, 1.05, 0, mob.damage);
                }
            }
        });
    }

    protected boolean ready() {
        return !mob.isDead && mob.getHealth() > 0 && mob.frozenTicks <= 0 && mob.stunTicks <= 0;
    }

    private void bomber(EntityPlayerMP p, double dist) {
        if (dist > 2.6) {
            if (--repath <= 0) {
                repath = 5;
                mob.getNavigator().tryMoveToEntityLiving(p, 1);
            }
            return;
        }
        windup = 26;
        cooldown = 60;
        sound("creeper.primed", 1f);
        run.telegraph(mob, Shape.circle(mob.posX, mob.posZ, 3.2), 24, 0xFF5030, new Runnable() {
            @Override
            public void run() {
                if (mob.isDead || mob.getHealth() <= 0) return;
                run.hitPlayers(mob, Shape.circle(mob.posX, mob.posZ, 3.2), mob.damage, .7);
                run.explosion(mob.posX, mob.posY + .5, mob.posZ);
                if (mob.kind == MobKind.SLAGBOMB) run.fireZone(null, mob.posX, mob.posZ, 2.4, 80, mob.damage * .25f);
                mob.hurtDirect(null, 1e6f);
            }
        });
    }

    private void leaper(EntityPlayerMP p, double dist) {
        chase(p, dist);
        if (cooldown > 0 || dist < 3.5 || dist > 9 || !mob.onGround) return;
        cooldown = 70 + rand.nextInt(30);
        double dx = p.posX - mob.posX, dz = p.posZ - mob.posZ;
        mob.motionX = dx / dist * .95;
        mob.motionZ = dz / dist * .95;
        mob.motionY = .42;
        sound("mob.spider.say", 1.5f);
    }

    private void charger(EntityPlayerMP p, double dist) {
        if (cooldown <= 0 && dist > 3 && dist < 11 && mob.canEntityBeSeen(p)) {
            cooldown = 110 + rand.nextInt(40);
            windup = 22;
            float yaw = yawTo(mob.posX, mob.posZ, p.posX, p.posZ);
            chargeX = -Math.sin(Math.toRadians(yaw));
            chargeZ = Math.cos(Math.toRadians(yaw));
            mob.rotationYaw = mob.renderYawOffset = yaw;
            sound("mob.horse.breathe", .6f);
            run.telegraph(mob, Shape.line(mob.posX, mob.posZ, yaw, 9, 1.1), 22, 0xFF5030, new Runnable() {
                @Override
                public void run() {
                    if (ready()) charge = 9;
                }
            });
            return;
        }
        chase(p, dist);
    }

    private void tickCharge() {
        charge--;
        mob.motionX = chargeX;
        mob.motionZ = chargeZ;
        world().spawnParticle(EnumParticleTypes.CLOUD, mob.posX, mob.posY + .2, mob.posZ, 3, .2, .1, .2, .02);
        for (RunPlayer t : run.fighters())
            if (t.entity().getDistanceToEntity(mob) < 1.6 + mob.width / 2) {
                hit(t.entity(), mob.damage * 1.25f, false);
                run.knock(t.entity(), chargeX, chargeZ, 1.1);
                charge = 0;
            }
        if (mob.isCollidedHorizontally) {
            charge = 0;
            mob.stunTicks = 25;
        }
    }

    private void caster(EntityPlayerMP p, double dist) {
        kite(p, dist, 7, 14);
        if (cooldown > 0 || dist > 18) return;
        cooldown = 90 + rand.nextInt(30);
        windup = 20;
        sound("mob.wither.shoot", 1.7f);
        final Shape s = Shape.circle(p.posX + p.motionX * 6, p.posZ + p.motionZ * 6, 2.6);
        run.telegraph(mob, s, 28, 0xB060FF, new Runnable() {
            @Override
            public void run() {
                if (mob.isDead) return;
                run.hitPlayers(mob, s, mob.damage, .3);
                world().spawnParticle(EnumParticleTypes.SPELL_WITCH, s.x, fight.floorY(s.x, s.z) + .5, s.z, 60, 1.2, .8, 1.2, .1);
                world().playSoundEffect(s.x, fight.floorY(s.x, s.z), s.z, "random.explode", .6f, 1.6f);
            }
        });
    }

    private void slammer(EntityPlayerMP p, double dist) {
        if (cooldown <= 0 && dist < 5) {
            cooldown = 80;
            windup = 26;
            sound("mob.irongolem.throw", .6f);
            final Shape s = Shape.circle(mob.posX, mob.posZ, 4.6);
            run.telegraph(mob, s, 24, 0xFF5030, new Runnable() {
                @Override
                public void run() {
                    if (!ready()) return;
                    mob.swingItem();
                    run.hitPlayers(mob, s, mob.damage * 1.2f, .9);
                    run.shockwave(s.x, s.z, 4.6);
                }
            });
            return;
        }
        chase(p, dist);
    }

    private void summoner(EntityPlayerMP p, double dist) {
        kite(p, dist, 8, 15);
        if (cooldown > 0) return;
        cooldown = 150;
        if (fight.count() >= 14) return;
        windup = 25;
        sound("mob.zombiepig.zpigangry", 1.4f);
        fight.spawnAt(MobKind.EMBERLING, mob.posX + 1.5, mob.posZ);
        fight.spawnAt(MobKind.EMBERLING, mob.posX - 1.5, mob.posZ);
    }

    private void blinker(EntityPlayerMP p, double dist) {
        if (cooldown <= 0 && dist > 4) {
            cooldown = 80 + rand.nextInt(40);
            mob.blinkNear(p.posX, p.posZ, 2);
            melee = 12;
            return;
        }
        chase(p, dist);
    }

    private void warder(EntityPlayerMP p, double dist) {
        kite(p, dist, 8, 15);
        if (mob.ticksExisted % 20 != 0) return;
        for (EntityRiftMob m : fight.mobs())
            if (m != mob && m.getDistanceToEntity(mob) < 8) {
                m.wardTicks = 30;
                world().spawnParticle(EnumParticleTypes.SPELL_INSTANT, m.posX, m.posY + m.height, m.posZ, 4, .3, .2, .3, 0);
            }
    }
}
