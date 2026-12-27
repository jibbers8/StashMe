package com.riftfall.run;

import com.riftfall.core.Ability;
import com.riftfall.core.Shape;
import com.riftfall.core.Stat;
import com.riftfall.core.WeaponType;
import com.riftfall.entity.EntityRiftBolt;
import com.riftfall.entity.EntityRiftMob;
import com.riftfall.item.ItemRiftWeapon;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.play.server.S12PacketEntityVelocity;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;

import java.util.List;
import java.util.Random;

/** Skills, ultimates, dashing, and ranged weapon fire. */
final class Abilities {
    private static final Random RAND = new Random();

    private Abilities() {}

    // ---- input

    static void use(RunPlayer p, int slot) {
        if (slot < 0 || slot > 2 || !p.standing()) return;
        Run run = p.run;
        Ability a = p.build.cls.abilities[slot];
        if (slot == 2) {
            if (p.ult < 100) return;
            p.ult = p.build.has("time_shard") ? 40 : 0;
        } else {
            if (p.cooldown[slot] > 0) return;
            p.cooldownMax[slot] = Math.max(1, p.build.cooldown(a));
            boolean free = p.build.has("twin_souls") && RAND.nextFloat() < .25f;
            // A free cast still gets a beat of cooldown, or a held key would burn through several.
            p.cooldown[slot] = free ? 8 : p.cooldownMax[slot];
        }
        cast(run, p, a);
        // Nothing to aim at, so nothing happened and nothing is owed.
        if (slot < 2 && p.cooldown[slot] == 10) return;
        p.fx.cast(slot); // hook: Effects
        EntityPlayerMP e = p.entity();
        if (p.build.owns("singularity")) {
            for (EntityRiftMob m : Combat.within(run, e.posX, e.posZ, p.build.value("singularity"))) {
                pull(m, e.posX, e.posZ, .8);
                m.hexTicks = Math.max(m.hexTicks, 120);
            }
            run.world().spawnParticle(EnumParticleTypes.SPELL_INSTANT, e.posX, e.posY + 1, e.posZ, 60, 2, 1, 2, 1d);
        }
        if (slot == 2 && p.build.owns("absolute_zero"))
            for (EntityRiftMob m : Combat.mobs(run)) {
                Combat.freeze(run, p, m);
                if (!m.kind.boss()) m.frozenTicks = Math.max(m.frozenTicks, Math.round(p.build.value("absolute_zero") * 20));
            }
    }

    private static void cast(final Run run, final RunPlayer p, Ability a) {
        final EntityPlayerMP e = p.entity();
        final float power = Combat.power(p);
        final double area = Combat.area(p);
        Vec3 look = e.getLookVec();
        switch (a) {
            case SHIELD_RUSH: {
                p.invuln = Math.max(p.invuln, 10);
                push(e, look.xCoord, look.zCoord, 1.9, .15);
                sound(run, e, "mob.horse.gallop", .8f);
                final Shape path = Shape.line(e.posX, e.posZ, e.rotationYaw, 8, 1.8 * area);
                for (EntityRiftMob m : Combat.mobs(run))
                    if (path.contains(m.posX, m.posZ)) {
                        Combat.abilityHit(run, p, m, power * 1.8f);
                        if (!m.kind.boss()) m.stunTicks = Math.max(m.stunTicks, 35);
                    }
                run.burstShape(path, EnumParticleTypes.CLOUD);
                break;
            }
            case BULWARK:
                for (RunPlayer o : run.fighters())
                    if (o == p || o.entity().getDistanceToEntity(e) < 8 * area) {
                        o.addShield(8, 8);
                        run.world().spawnParticle(EnumParticleTypes.CRIT_MAGIC, o.entity().posX, o.entity().posY + 1, o.entity().posZ, 30, .4, .7, .4, .1);
                    }
                sound(run, e, "random.anvil_use", 1.4f);
                break;
            case JUDGEMENT: {
                Vec3 at = lookPoint(run, e, 14);
                final double x = at.xCoord, z = at.zCoord;
                p.invuln = Math.max(p.invuln, 30);
                e.motionY = 0;
                e.motionX = (x - e.posX) * .075;
                e.motionZ = (z - e.posZ) * .075;
                velocity(e, e.motionX, 1.0, e.motionZ);
                run.telegraph(null, Shape.circle(x, z, 6 * area), 20, 0x4F8FE0, new Runnable() {
                    @Override
                    public void run() {
                        if (!p.present()) return;
                        e.playerNetServerHandler.setPlayerLocation(x, run.floorY(x, z), z, e.rotationYaw, e.rotationPitch);
                        blast(run, p, x, z, 6 * area, power * 5.5f);
                        run.shockwave(x, z, 6 * area);
                        run.bolt(x, z);
                    }
                });
                break;
            }
            case WHIRLWIND:
                p.whirlwind = 60;
                break;
            case BLOOD_RAGE:
                e.setHealth(Math.max(1, e.getHealth() - e.getMaxHealth() * .15f));
                p.rage = 140;
                sound(run, e, "mob.wolf.growl", .7f);
                run.world().spawnParticle(EnumParticleTypes.REDSTONE, e.posX, e.posY + 1, e.posZ, 40, .5, .8, .5, 0);
                break;
            case CATACLYSM:
                sound(run, e, "random.explode", .6f);
                for (int i = 0; i < 6; i++) {
                    final Shape s = Shape.line(e.posX, e.posZ, e.rotationYaw + i * 60, 13, 1.5 * area);
                    run.telegraph(null, s, 12, 0xD0392E, new Runnable() {
                        @Override
                        public void run() {
                            if (!p.present()) return;
                            run.burstShape(s, EnumParticleTypes.LAVA);
                            for (EntityRiftMob m : Combat.mobs(run)) if (s.contains(m.posX, m.posZ)) Combat.abilityHit(run, p, m, power * 3.6f);
                        }
                    });
                }
                break;
            case VOLLEY:
                for (int i = -3; i <= 3; i++) shoot(run, p, EntityRiftBolt.Style.ARROW, 1.9, i * 6, power * .8f, true).pierce = 1;
                sound(run, e, "random.bow", .9f);
                break;
            case VAULT:
                p.invuln = Math.max(p.invuln, 10);
                run.zone(new Run.Zone(e.posX, e.posZ, 3 * area, 80, 10) {
                    @Override
                    void pulse() {
                        run.world().spawnParticle(EnumParticleTypes.SNOW_SHOVEL, x, run.floorY(x, z) + .1, z, 14, radius / 2, .05, radius / 2, 0);
                        for (EntityRiftMob m : Combat.within(run, x, z, radius)) {
                            Combat.chill(run, p, m, 1);
                            Combat.deal(run, p, m, power * .25f, Run.N_NORMAL);
                        }
                    }
                });
                push(e, -look.xCoord, -look.zCoord, 1.5, .45);
                sound(run, e, "mob.bat.takeoff", 1f);
                break;
            case ARROW_STORM: {
                Vec3 at = lookPoint(run, e, 24);
                run.zone(new Run.Zone(at.xCoord, at.zCoord, 5.5 * area, 80, 4) {
                    @Override
                    void pulse() {
                        run.world().spawnParticle(EnumParticleTypes.CRIT, x, run.floorY(x, z) + 3, z, 40, radius / 2, 1.5, radius / 2, .1);
                        run.world().playSoundEffect(x, run.floorY(x, z), z, "random.bowhit", .6f, 1.2f);
                        for (EntityRiftMob m : Combat.within(run, x, z, radius)) Combat.abilityHit(run, p, m, power * .42f);
                    }
                });
                break;
            }
            case SHADOWSTEP: {
                EntityRiftMob t = lookTarget(run, e, 16);
                if (t == null) t = Combat.nearestMob(run, e.posX, e.posY, e.posZ, 12, java.util.Collections.<Integer>emptySet());
                if (t == null) {
                    p.cooldown[0] = 10;
                    return;
                }
                double r = Math.toRadians(t.renderYawOffset);
                double x = t.posX + Math.sin(r) * (1.2 + t.width / 2), z = t.posZ - Math.cos(r) * (1.2 + t.width / 2);
                if (run.fight() != null && !run.fight().standable(x, z)) {
                    x = t.posX;
                    z = t.posZ;
                }
                smoke(run, e);
                float yaw = (float) Math.toDegrees(Math.atan2(-(t.posX - x), t.posZ - z));
                e.playerNetServerHandler.setPlayerLocation(x, run.floorY(x, z), z, yaw, 5);
                smoke(run, e);
                p.sureCrit = true;
                p.invuln = Math.max(p.invuln, 8);
                sound(run, e, "mob.endermen.portal", 1.3f);
                break;
            }
            case SMOKE_VEIL:
                p.veil = 80;
                e.setInvisible(true);
                smoke(run, e);
                break;
            case DEATH_BLOSSOM:
                p.invuln = Math.max(p.invuln, 26);
                for (int i = 0; i < 5; i++)
                    run.later(i * 5, new Runnable() {
                        @Override
                        public void run() {
                            if (!p.present()) return;
                            for (EntityRiftMob m : Combat.within(run, e.posX, e.posZ, 6.5 * area)) {
                                m.hexTicks = 160;
                                Combat.abilityHit(run, p, m, power * 1.5f);
                                run.beam(e.posX, e.posY + 1, e.posZ, m.posX, m.posY + m.height / 2, m.posZ, 0x8A7BB0);
                            }
                            sound(run, e, "mob.bat.hurt", 1.6f);
                        }
                    });
                break;
            case FIREBALL: {
                EntityRiftBolt b = shoot(run, p, EntityRiftBolt.Style.FIREBALL, 1.1, 0, power * 2.6f, true);
                b.splash = 3.4;
                sound(run, e, "mob.ghast.fireball", 1f);
                break;
            }
            case FLASH_STEP: {
                double fromX = e.posX, fromZ = e.posZ;
                Vec3 to = blinkPoint(run, e, 8);
                pillar(run, p, fromX, fromZ, power, area);
                e.playerNetServerHandler.setPlayerLocation(to.xCoord, to.yCoord, to.zCoord, e.rotationYaw, e.rotationPitch);
                pillar(run, p, to.xCoord, to.zCoord, power, area);
                p.invuln = Math.max(p.invuln, 8);
                break;
            }
            case METEOR: {
                Vec3 at = lookPoint(run, e, 26);
                final double x = at.xCoord, z = at.zCoord;
                sound(run, e, "mob.ghast.scream", .5f);
                for (int i = 0; i < 24; i += 2) {
                    final double h = 14 - i * .58;
                    run.later(i, new Runnable() {
                        @Override
                        public void run() {
                            run.world().spawnParticle(EnumParticleTypes.FLAME, x, run.floorY(x, z) + h, z, 40, .7, .5, .7, .04);
                            run.world().spawnParticle(EnumParticleTypes.SMOKE_LARGE, x, run.floorY(x, z) + h + 1.2, z, 8, .5, .5, .5, .02);
                        }
                    });
                }
                run.telegraph(null, Shape.circle(x, z, 6.5 * area), 26, 0xF08A24, new Runnable() {
                    @Override
                    public void run() {
                        if (!p.present()) return;
                        run.explosion(x, run.floorY(x, z) + 1, z);
                        blast(run, p, x, z, 6.5 * area, power * 6.5f);
                        run.fireZone(p, x, z, 4.5 * area, 100, power * .5f);
                    }
                });
                break;
            }
            case CHAIN_LIGHTNING: {
                EntityRiftMob t = lookTarget(run, e, 20);
                if (t == null) t = Combat.nearestMob(run, e.posX, e.posY, e.posZ, 14, java.util.Collections.<Integer>emptySet());
                if (t == null) {
                    p.cooldown[0] = 10;
                    return;
                }
                run.beam(e.posX, e.posY + 1.2, e.posZ, t.posX, t.posY + t.height / 2, t.posZ, 0xFFF27A);
                Combat.abilityHit(run, p, t, power * .6f);
                p.fx.casting = true; // hook: Effects
                Combat.chain(run, p, t, power * 1.5f * (1 + p.build.stat(Stat.DAMAGE) + p.build.stat(Stat.ABILITY_DAMAGE)), 5);
                p.fx.casting = false; // hook: Effects
                break;
            }
            case HEALING_TOTEM:
                sound(run, e, "random.levelup", 1.4f);
                run.zone(new Run.Zone(e.posX, e.posZ, 5 * area, 160, 20) {
                    @Override
                    void pulse() {
                        run.world().spawnParticle(EnumParticleTypes.VILLAGER_HAPPY, x, run.floorY(x, z) + .6, z, 20, radius / 2, .4, radius / 2, 0);
                        run.world().spawnParticle(EnumParticleTypes.SPELL_INSTANT, x, run.floorY(x, z) + 1, z, 12, .1, .8, .1, 0);
                        for (RunPlayer o : run.fighters()) if (Combat.flat(o.entity(), x, z) <= radius) o.heal(1 + o.entity().getMaxHealth() * .025f, false);
                    }
                });
                break;
            case TEMPEST:
                p.tempest = 140;
                sound(run, e, "ambient.weather.thunder", 1f);
                break;
            default:
        }
    }

    /** Channels that run for a while after the key press. */
    static void tick(final RunPlayer p) {
        Run run = p.run;
        EntityPlayerMP e = p.entity();
        if (p.whirlwind > 0) {
            p.whirlwind--;
            if (p.whirlwind % 6 == 0) {
                double r = 3.6 * Combat.area(p);
                e.swingItem();
                sound(run, e, "mob.bat.takeoff", 1.5f);
                for (int i = 0; i < 14; i++) {
                    double a = i / 14.0 * Math.PI * 2;
                    run.world().spawnParticle(EnumParticleTypes.CRIT_MAGIC, e.posX + Math.cos(a) * r * .8, e.posY + .9, e.posZ + Math.sin(a) * r * .8, 1, 0, 0, 0, 0d);
                }
                for (EntityRiftMob m : Combat.within(run, e.posX, e.posZ, r)) Combat.abilityHit(run, p, m, Combat.power(p) * .7f);
            }
        }
        if (p.tempest > 0) {
            p.tempest--;
            if (p.tempest % 8 == 0) {
                run.world().spawnParticle(EnumParticleTypes.CLOUD, e.posX, e.posY + 3.6, e.posZ, 20, 2, .2, 2, 0d);
                List<EntityRiftMob> near = Combat.within(run, e.posX, e.posZ, 9 * Combat.area(p));
                for (int i = 0; i < 2 && !near.isEmpty(); i++) {
                    p.fx.casting = true; // hook: Effects
                    strike(p, near.remove(RAND.nextInt(near.size())), Combat.power(p) * 1.1f, p.build.stat(Stat.ABILITY_DAMAGE));
                    p.fx.casting = false; // hook: Effects
                }
            }
        }
    }

    static void randomBolt(RunPlayer p, float mul) {
        List<EntityRiftMob> all = Combat.mobs(p.run);
        if (!all.isEmpty()) strike(p, all.get(RAND.nextInt(all.size())), Combat.power(p) * mul, 0);
    }

    private static void strike(RunPlayer p, EntityRiftMob m, float d, float extra) {
        p.run.beam(m.posX, m.posY + 8, m.posZ, m.posX, m.posY, m.posZ, 0xFFF27A);
        p.run.world().playSoundAtEntity(m, "fireworks.largeBlast", .6f, 1.5f);
        Combat.arc(p.run, p, m, d * (1 + p.build.stat(Stat.DAMAGE) + p.build.stat(Stat.CHAIN_DAMAGE) + extra));
    }

    // ---- dash

    static void dash(final RunPlayer p, float dir) {
        if (!p.standing() || p.dashes <= 0 || Float.isNaN(dir) || Float.isInfinite(dir)) return;
        final Run run = p.run;
        final EntityPlayerMP e = p.entity();
        p.dashes--;
        double r = Math.toRadians(e.rotationYaw + dir);
        double sx = e.posX, sz = e.posZ;
        push(e, -Math.sin(r), Math.cos(r), 1.45, .12);
        p.invuln = Math.max(p.invuln, 7);
        sound(run, e, "mob.enderdragon.wings", 1.8f);
        run.world().spawnParticle(EnumParticleTypes.CLOUD, sx, e.posY + .3, sz, 8, .3, .2, .3, .02);
        if (p.build.has("momentum_core")) p.momentum = true;

        p.fx.dashed(sx, sz, -Math.sin(r), Math.cos(r)); // hook: Effects
        if (p.build.owns("hoarfrost_step")) {
            for (EntityRiftMob m : Combat.within(run, sx, sz, 4 * Combat.area(p))) Combat.chill(run, p, m, Math.round(p.build.value("hoarfrost_step")));
            run.world().spawnParticle(EnumParticleTypes.SNOWBALL, sx, e.posY + .5, sz, 30, 1.5, .3, 1.5, .1);
        }
        if (p.build.owns("thunderstep")) {
            run.bolt(sx, sz);
            for (EntityRiftMob m : Combat.within(run, sx, sz, 3.5 * Combat.area(p)))
                Combat.arc(run, p, m, p.build.value("thunderstep") * (1 + run.floor() * .25f) * (1 + p.build.stat(Stat.CHAIN_DAMAGE)));
        }
        if (p.build.owns("null_field")) {
            double range = p.build.value("null_field");
            for (EntityRiftBolt b : run.world().getEntitiesWithinAABB(EntityRiftBolt.class, e.getEntityBoundingBox().expand(range, 3, range)))
                if (b.hostile()) {
                    run.world().spawnParticle(EnumParticleTypes.SPELL_WITCH, b.posX, b.posY, b.posZ, 6, .1, .1, .1, 0);
                    b.setDead();
                    p.charge(4);
                }
        }
    }

    // ---- ranged weapons

    static void staff(RunPlayer p, ItemRiftWeapon item) {
        if (!p.standing() || p.run.time < p.nextShot) return;
        WeaponType t = item.type;
        p.nextShot = p.run.time + Math.max(2, Math.round(t.interval / (1 + p.attackSpeed())));
        EntityPlayerMP e = p.entity();
        e.swingItem();
        float d = p.build.weapon().damage();
        switch (t) {
            case VOID_REPEATER:
                shoot(p.run, p, EntityRiftBolt.Style.VOID, 1.5, RAND.nextGaussian() * 1.5, d, false);
                sound(p.run, e, "random.click", 1.8f);
                break;
            case STARWAND: {
                EntityRiftBolt b = shoot(p.run, p, EntityRiftBolt.Style.STAR, .85, 0, d, false);
                b.homing = .16;
                sound(p.run, e, "random.orb", 1.7f);
                break;
            }
            default: {
                EntityRiftBolt b = shoot(p.run, p, EntityRiftBolt.Style.CINDER, 1.25, 0, d, false);
                b.splash = 1.8;
                sound(p.run, e, "fire.ignite", 1.5f);
            }
        }
    }

    static void bow(RunPlayer p, int drawn) {
        if (!p.standing()) return;
        // Attack speed shortens the draw; an unhasted full draw takes 16 ticks.
        float f = Math.min(1, drawn * (1 + Math.max(0, p.attackSpeed())) / 16f);
        if (f < .2f) return;
        EntityRiftBolt b = shoot(p.run, p, EntityRiftBolt.Style.ARROW, 1 + 1.6 * f, 0, p.build.weapon().damage() * (.3f + 1.1f * f), false);
        if (f >= 1) b.pierce = 2;
        sound(p.run, p.entity(), "random.bow", .8f + f * .4f);
    }

    private static EntityRiftBolt shoot(Run run, RunPlayer p, EntityRiftBolt.Style style, double speed, double spread, float damage, boolean ability) {
        EntityPlayerMP e = p.entity();
        double yaw = Math.toRadians(e.rotationYaw + spread), pitch = Math.toRadians(e.rotationPitch);
        EntityRiftBolt b = new EntityRiftBolt(run.world(), run, style, null, p, damage);
        b.ability = ability;
        b.setPosition(e.posX, e.posY + e.getEyeHeight() - .15, e.posZ);
        b.launch(-Math.sin(yaw) * Math.cos(pitch) * speed, -Math.sin(pitch) * speed, Math.cos(yaw) * Math.cos(pitch) * speed);
        run.world().spawnEntityInWorld(b);
        return b;
    }

    // ---- helpers

    private static void blast(Run run, RunPlayer p, double x, double z, double r, float d) {
        for (EntityRiftMob m : Combat.within(run, x, z, r)) Combat.abilityHit(run, p, m, d);
    }

    private static void pillar(Run run, RunPlayer p, double x, double z, float power, double area) {
        run.world().spawnParticle(EnumParticleTypes.FLAME, x, run.floorY(x, z) + 1.2, z, 60, .5, 1.2, .5, .03);
        blast(run, p, x, z, 2.6 * area, power * 1.3f);
        run.fireZone(p, x, z, 2 * area, 60, power * .3f);
    }

    private static void pull(EntityRiftMob m, double x, double z, double strength) {
        if (m.kind.boss() || !m.canBePushed()) return;
        double dx = x - m.posX, dz = z - m.posZ, d = Math.max(1, Math.sqrt(dx * dx + dz * dz));
        m.motionX += dx / d * strength;
        m.motionZ += dz / d * strength;
        m.motionY = .2;
    }

    static void push(EntityPlayerMP e, double x, double z, double strength, double up) {
        double len = Math.max(.01, Math.sqrt(x * x + z * z));
        velocity(e, x / len * strength, up, z / len * strength);
    }

    private static void velocity(EntityPlayerMP e, double x, double y, double z) {
        e.motionX = x;
        e.motionY = y;
        e.motionZ = z;
        e.fallDistance = 0;
        e.playerNetServerHandler.sendPacket(new S12PacketEntityVelocity(e));
    }

    private static void smoke(Run run, EntityPlayerMP e) {
        run.world().spawnParticle(EnumParticleTypes.SMOKE_LARGE, e.posX, e.posY + 1, e.posZ, 25, .4, .7, .4, .02);
    }

    private static void sound(Run run, EntityPlayerMP e, String s, float pitch) {
        run.world().playSoundAtEntity(e, s, .8f, pitch);
    }

    /** The enemy closest to the crosshair, forgiving within about twelve degrees. */
    private static EntityRiftMob lookTarget(Run run, EntityPlayerMP e, double range) {
        Vec3 look = e.getLookVec();
        EntityRiftMob best = null;
        double bestDot = .978;
        for (EntityRiftMob m : Combat.mobs(run)) {
            double dx = m.posX - e.posX, dy = m.posY + m.height / 2 - e.posY - e.getEyeHeight(), dz = m.posZ - e.posZ;
            double d = Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (d > range || d < .1) continue;
            double dot = (dx * look.xCoord + dy * look.yCoord + dz * look.zCoord) / d;
            if (dot > bestDot && e.canEntityBeSeen(m)) {
                bestDot = dot;
                best = m;
            }
        }
        return best;
    }

    private static MovingObjectPosition trace(Run run, EntityPlayerMP e, double range) {
        Vec3 from = new Vec3(e.posX, e.posY + e.getEyeHeight(), e.posZ), look = e.getLookVec();
        return run.world().rayTraceBlocks(from, from.addVector(look.xCoord * range, look.yCoord * range, look.zCoord * range), false, true, false);
    }

    /** Where the player is looking, at floor level and inside the current room. */
    private static Vec3 lookPoint(Run run, EntityPlayerMP e, double range) {
        EntityRiftMob t = lookTarget(run, e, range);
        double x, z;
        if (t != null) {
            x = t.posX;
            z = t.posZ;
        } else {
            MovingObjectPosition hit = trace(run, e, range);
            Vec3 l = e.getLookVec();
            double r = Math.min(range, 12);
            x = hit != null ? hit.hitVec.xCoord : e.posX + l.xCoord * r;
            z = hit != null ? hit.hitVec.zCoord : e.posZ + l.zCoord * r;
        }
        Fight f = run.fight();
        if (f != null) {
            x = Math.max(f.centerX() - f.room.halfX + 1, Math.min(f.centerX() + f.room.halfX - 1, x));
            z = Math.max(f.centerZ() - f.room.halfZ + 1, Math.min(f.centerZ() + f.room.halfZ - 1, z));
        }
        return new Vec3(x, run.floorY(x, z), z);
    }

    /** Furthest open spot along the look direction, stepping so it cannot pass through a wall. */
    private static Vec3 blinkPoint(Run run, EntityPlayerMP e, double range) {
        double r = Math.toRadians(e.rotationYaw);
        double x = e.posX, z = e.posZ;
        for (double d = .5; d <= range; d += .5) {
            double nx = e.posX - Math.sin(r) * d, nz = e.posZ + Math.cos(r) * d;
            if (!run.world().getCollidingBoundingBoxes(e, e.getEntityBoundingBox().offset(nx - e.posX, .1, nz - e.posZ)).isEmpty()) break;
            x = nx;
            z = nz;
        }
        return new Vec3(x, e.posY, z);
    }
}
