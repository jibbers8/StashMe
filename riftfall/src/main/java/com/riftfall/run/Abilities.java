package com.riftfall.run;

import com.riftfall.core.Ability;
import com.riftfall.core.Fx;
import com.riftfall.core.Shape;
import com.riftfall.core.Stat;
import com.riftfall.entity.EntityRiftBolt;
import com.riftfall.entity.EntityRiftMob;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.play.server.S12PacketEntityVelocity;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;

import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/** Skills, ultimates and dashing, and the shots that weapons share with them. */
final class Abilities {
    private static final Random RAND = new Random();

    private Abilities() {}

    // ---- input

    static void use(RunPlayer p, int slot) {
        if (slot < 0 || slot > 2 || !p.standing()) return;
        Run run = p.run;
        Ability a = p.build.skill(slot);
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
        p.arms.cast(a);
        p.fx.cast(slot); // hook: Effects
        EntityPlayerMP e = p.entity();
        if (p.build.owns("singularity")) {
            for (EntityRiftMob m : Combat.within(run, e.posX, e.posZ, p.build.value("singularity"))) {
                pull(m, e.posX, e.posZ, .8);
                m.hexTicks = Math.max(m.hexTicks, 120);
            }
            Show.ground(run, Fx.HUSH, e.posX, e.posZ).size(p.build.value("singularity"), 0).ticks(24).send();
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
                p.invuln = Math.max(p.invuln, 12);
                sound(run, e, "riftfall:swing_heavy", .7f);
                final double len = Math.max(.01, Math.sqrt(look.xCoord * look.xCoord + look.zCoord * look.zCoord)), dx = look.xCoord / len, dz = look.zCoord / len;
                final Set<Integer> hit = new HashSet<Integer>();
                final float yaw = e.rotationYaw;
                for (int i = 0; i < 7; i++) {
                    final int n = i;
                    run.later(i, new Runnable() {
                        @Override
                        public void run() {
                            if (!p.standing()) return;
                            push(e, dx, dz, n < 5 ? 1.35 : .5, n == 0 ? .1 : e.motionY);
                            for (EntityRiftMob m : Combat.within(run, e.posX + dx, e.posZ + dz, 1.9 * area)) {
                                if (Math.abs(m.posY - e.posY) > 3 || !hit.add(m.getEntityId())) continue;
                                Combat.abilityHit(run, p, m, power * 1.8f, Ability.SHIELD_RUSH);
                                if (m.kind.boss()) continue;
                                m.stunTicks = Math.max(m.stunTicks, 35);
                                // Thrown to whichever side of the aisle they were nearer.
                                double side = (m.posX - e.posX) * -dz + (m.posZ - e.posZ) * dx < 0 ? -1 : 1;
                                Arms.knock(m, -dz * side + dx * .4, dx * side + dz * .4, .8, .3, dx, dz);
                            }
                            if (n == 0) Show.on(run, Fx.TRAM, e).size(2.4 * area, 0).facing(yaw, 0).ticks(15).send();
                            if (n % 2 == 0) Show.at(run, Fx.BURST, e.posX, e.posY + .15, e.posZ).size(.2, 0).ticks(8).color(0xFFC98A).send();
                        }
                    });
                }
                break;
            }
            case BULWARK:
                Show.ground(run, Fx.RING, e.posX, e.posZ).size(8 * area, .5).ticks(12).color(0xC8402E).send();
                for (RunPlayer o : run.fighters())
                    if (o == p || o.entity().getDistanceToEntity(e) < 8 * area) {
                        o.addShield(8, 8);
                        Show.on(run, Fx.BELL, o.entity()).size(1.05, 2.5).ticks(26).send();
                    }
                sound(run, e, "riftfall:doors", 1f);
                break;
            case JUDGEMENT: {
                Vec3 at = lookPoint(run, e, 14);
                final double x = at.xCoord, z = at.zCoord, dx = x - e.posX, dz = z - e.posZ, far = Math.max(.01, Math.sqrt(dx * dx + dz * dz)), back = Math.min(2.2, far);
                // A step short of it, or whoever brings it down never sees it land.
                // Nor may they come down inside whatever they were looking at.
                final Vec3 down = run.footing(e, x - dx / far * back, z - dz / far * back);
                final double lx = down.xCoord, lz = down.zCoord;
                p.invuln = Math.max(p.invuln, 30);
                e.motionY = 0;
                e.motionX = (lx - e.posX) * .075;
                e.motionZ = (lz - e.posZ) * .075;
                velocity(e, e.motionX, 1.0, e.motionZ);
                sound(run, e, "riftfall:rope", .8f);
                run.telegraph(null, Shape.circle(x, z, 6 * area), 20, 0xC8402E, new Runnable() {
                    @Override
                    public void run() {
                        if (!p.present()) return;
                        e.playerNetServerHandler.setPlayerLocation(lx, down.yCoord, lz, e.rotationYaw, e.rotationPitch);
                        for (EntityRiftMob m : Combat.within(run, lx, lz, 3)) Arms.knock(m, m.posX - lx, m.posZ - lz, .9, .2, dx / far, dz / far);
                        blast(run, p, x, z, 6 * area, power * 5.5f, Ability.JUDGEMENT);
                        Show.ground(run, Fx.BUFFER, x, z).size(4.4 * area, 0).facing(e.rotationYaw, 0).ticks(46).send();
                        Show.ground(run, Fx.CRACK, x, z).size(5 * area, 0).ticks(110).send();
                        Show.ground(run, Fx.RING, x, z).size(6 * area, 1.6).ticks(11).color(0xFF8A6A).send();
                        Show.ground(run, Fx.RING, x, z).size(8.5 * area, .7).ticks(20).color(0xC8402E).send();
                        run.world().playSoundEffect(x, run.floorY(x, z), z, "riftfall:buffer", 1.4f, 1);
                        run.world().playSoundEffect(x, run.floorY(x, z), z, "riftfall:slam", 1f, .7f);
                    }
                });
                break;
            }
            case WHIRLWIND:
                p.whirlwind = 60;
                Show.on(run, Fx.WHIRL, e).size(3.6 * area, 0).ticks(60).color(0xD8E0A8).send();
                break;
            case BLOOD_RAGE:
                e.setHealth(Math.max(1, e.getHealth() - e.getMaxHealth() * .15f));
                p.rage = 140;
                sound(run, e, "riftfall:catch", .6f);
                sound(run, e, "riftfall:hush", 1.4f);
                Show.on(run, Fx.AURA, e).ticks(140).color(0xC9402F).send();
                Show.at(run, Fx.BURST, e.posX, e.posY + 1.1, e.posZ).size(.3, 10).ticks(16).color(0x9C2A20).send();
                Show.ground(run, Fx.RING, e.posX, e.posZ).size(2.6, .8).ticks(9).color(0xC9402F).send();
                break;
            case CATACLYSM:
                sound(run, e, "riftfall:slam", .8f);
                Show.ground(run, Fx.CRACK, e.posX, e.posZ).size(2.6 * area, 1).ticks(100).send();
                for (int i = 0; i < 6; i++) {
                    final double way = Math.toRadians(e.rotationYaw + i * 60), ox = e.posX, oz = e.posZ;
                    final Shape s = Shape.line(ox, oz, e.rotationYaw + i * 60, 13, 1.5 * area);
                    run.telegraph(null, s, 12, 0xD0592E, new Runnable() {
                        @Override
                        public void run() {
                            if (!p.present()) return;
                            for (EntityRiftMob m : Combat.mobs(run)) if (s.contains(m.posX, m.posZ)) Combat.ultimateHit(run, p, m, power * 3.6f, Ability.CATACLYSM);
                            // The split runs outwards, slab after slab.
                            for (int k = 0; k < 5; k++) {
                                final double d = 1.8 + k * 2.6;
                                final double x = ox - Math.sin(way) * d, z = oz + Math.cos(way) * d;
                                if (run.world().getBlockState(new BlockPos(x, run.floorY(x, z) + 1, z)).getBlock().getMaterial().blocksMovement()) break;
                                run.later(k, new Runnable() {
                                    @Override
                                    public void run() {
                                        Show.ground(run, Fx.CRACK, x, z).size(1.7 * area, 1).ticks(90).send();
                                        Show.ground(run, Fx.ROOTS, x, z).size(1.1, 1.7).ticks(40).send();
                                    }
                                });
                            }
                        }
                    });
                }
                run.later(12, new Runnable() {
                    @Override
                    public void run() {
                        if (!p.present()) return;
                        sound(run, e, "riftfall:slam", .6f);
                        run.jolt(e.posX, e.posZ, 1.1, 16);
                    }
                });
                break;
            case VOLLEY:
                for (int i = -3; i <= 3; i++) shoot(run, p, EntityRiftBolt.Style.ARROW, 1.9, i * 6, power * .8f, true).pierce = 1;
                Show.on(run, Fx.WIPE, e).size(2.3, 0).facing(e.rotationYaw, 0).ticks(20).send();
                sound(run, e, "riftfall:loose", .8f);
                sound(run, e, "riftfall:swing_light", .7f);
                break;
            case VAULT:
                p.invuln = Math.max(p.invuln, 10);
                Show.ground(run, Fx.LIME, e.posX, e.posZ).size(3 * area, 0).ticks(84).send();
                run.zone(new Run.Zone(e.posX, e.posZ, 3 * area, 80, 10) {
                    @Override
                    void pulse() {
                        for (EntityRiftMob m : Combat.within(run, x, z, radius)) {
                            Combat.chill(run, p, m, 1);
                            Combat.deal(run, p, m, power * .25f, Run.N_NORMAL);
                        }
                    }
                });
                push(e, -look.xCoord, -look.zCoord, 1.5, .45);
                sound(run, e, "riftfall:swing", .8f);
                Cue.SPLASH.on(e);
                break;
            case ARROW_STORM: {
                Vec3 at = lookPoint(run, e, 24);
                Show.at(run, Fx.RAIN, at.xCoord, at.yCoord, at.zCoord).size(5.5 * area, 0).ticks(80).send();
                sound(run, e, "riftfall:draw", .8f);
                run.zone(new Run.Zone(at.xCoord, at.zCoord, 5.5 * area, 80, 4) {
                    @Override
                    void pulse() {
                        Cue.THUNK.at(run.world(), x + RAND.nextGaussian() * 2, run.floorY(x, z), z + RAND.nextGaussian() * 2);
                        for (EntityRiftMob m : Combat.within(run, x, z, radius)) Combat.ultimateHit(run, p, m, power * .42f, Ability.ARROW_STORM);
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
                // With its back to a wall, whichever side of it there is room on.
                for (int i = 1; i < 8 && run.fight() != null && !run.fight().standable(x, z); i++) {
                    double turn = r + (i % 2 == 0 ? -1 : 1) * (i + 1) / 2 * Math.PI / 4;
                    x = t.posX + Math.sin(turn) * (1.2 + t.width / 2);
                    z = t.posZ - Math.cos(turn) * (1.2 + t.width / 2);
                }
                Vec3 at = run.fight() != null ? run.footing(e, x, z) : new Vec3(x, run.floorY(x, z), z);
                x = at.xCoord;
                z = at.zCoord;
                smoke(run, e, 1);
                double fx = e.posX, fy = e.posY + 1, fz = e.posZ;
                float yaw = (float) Math.toDegrees(Math.atan2(-(t.posX - x), t.posZ - z));
                e.playerNetServerHandler.setPlayerLocation(x, at.yCoord, z, yaw, 5);
                Show.at(run, Fx.THREAD, fx, fy, fz).to(x, at.yCoord + 1, z).size(.12, 1).ticks(9).send();
                Show.on(run, Fx.CUT, t).size(1.9, 38).facing(yaw, 0).ticks(8).color(0xE0303A).send();
                smoke(run, e, .7);
                p.sureCrit = true;
                p.invuln = Math.max(p.invuln, 8);
                sound(run, e, "riftfall:snuff", .8f);
                break;
            }
            case SMOKE_VEIL:
                p.veil = 80;
                e.setInvisible(true);
                smoke(run, e, 1.5);
                Show.ground(run, Fx.CURTAIN, e.posX, e.posZ).size(1.5, 0).ticks(24).send();
                sound(run, e, "riftfall:hush", 1.2f);
                break;
            case DEATH_BLOSSOM:
                p.invuln = Math.max(p.invuln, 32);
                run.later(DRAWN, new Runnable() {
                    @Override
                    public void run() {
                        if (p.present()) Show.ground(run, Fx.WREATH, e.posX, e.posZ).size(6.5 * area, 0).ticks(60).send();
                    }
                });
                for (int i = 0; i < 5; i++) {
                    final int n = i;
                    run.later(DRAWN + i * 5, new Runnable() {
                        @Override
                        public void run() {
                            if (!p.present()) return;
                            boolean last = n == 4;
                            int cuts = 0;
                            for (EntityRiftMob m : Combat.within(run, e.posX, e.posZ, 6.5 * area)) {
                                m.hexTicks = 160;
                                Combat.ultimateHit(run, p, m, power * 1.5f, Ability.DEATH_BLOSSOM);
                                if (cuts++ > 8) continue;
                                Show.at(run, Fx.CUT, m.posX, m.posY + m.height * .55, m.posZ).size(last ? 5 : 2.6, 35 + n * 72).facing(e.rotationYaw + n * 40, 0).ticks(last ? 12 : 8).color(n % 2 == 0 ? 0xF4EEE6 : 0xE0303A).send();
                                Show.at(run, Fx.BURST, m.posX, m.posY + m.height * .6, m.posZ).size(.16, 10).ticks(14).color(0xA8202C).send();
                            }
                            sound(run, e, "riftfall:edge_snip", .9f + n * .08f);
                            sound(run, e, last ? "riftfall:hit_heavy" : "riftfall:swing_light", last ? .8f : 1 + n * .08f);
                            if (last) run.jolt(e.posX, e.posZ, .8, 10);
                        }
                    });
                }
                break;
            case FIREBALL: {
                EntityRiftBolt b = shoot(run, p, EntityRiftBolt.Style.FIREBALL, 1.1, 0, power * 2.6f, true);
                b.splash = 3.4;
                sound(run, e, "riftfall:gout", 1.2f);
                break;
            }
            case FLASH_STEP: {
                double fromX = e.posX, fromZ = e.posZ;
                Vec3 to = blinkPoint(run, e, 8);
                pillar(run, p, fromX, fromZ, power, area);
                e.playerNetServerHandler.setPlayerLocation(to.xCoord, to.yCoord, to.zCoord, e.rotationYaw, e.rotationPitch);
                pillar(run, p, to.xCoord, to.zCoord, power, area);
                Show.at(run, Fx.BEELINE, fromX, to.yCoord + 1, fromZ).to(to.xCoord, to.yCoord + 1, to.zCoord).size(.18, 0).ticks(12).send();
                sound(run, e, "riftfall:kindle", .8f);
                p.invuln = Math.max(p.invuln, 8);
                break;
            }
            case METEOR: {
                Vec3 at = lookPoint(run, e, 26);
                final double x = at.xCoord, z = at.zCoord;
                sound(run, e, "riftfall:rope", .7f);
                Show.ground(run, Fx.CHANDELIER, x, z).size(6.5 * area, 0).ticks(26).send();
                run.telegraph(null, Shape.circle(x, z, 6.5 * area), 26, 0xF08A24, new Runnable() {
                    @Override
                    public void run() {
                        if (!p.present()) return;
                        Show.ground(run, Fx.RING, x, z).size(6.5 * area, 1.4).ticks(12).color(0xF7A63C).send();
                        Show.ground(run, Fx.CRACK, x, z).size(4.5 * area, 1).ticks(100).send();
                        run.world().playSoundEffect(x, run.floorY(x, z), z, "riftfall:slam", 1.3f, .8f);
                        run.world().playSoundEffect(x, run.floorY(x, z), z, "riftfall:crack", 1f, 1.2f);
                        run.world().playSoundEffect(x, run.floorY(x, z), z, "riftfall:gout", 1.2f, .6f);
                        blast(run, p, x, z, 6.5 * area, power * 6.5f, Ability.METEOR);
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
                run.beam(e.posX, e.posY + 1.2, e.posZ, t.posX, t.posY + t.height / 2, t.posZ, 0xE9E05B);
                Combat.abilityHit(run, p, t, power * .6f, Ability.CHAIN_LIGHTNING);
                p.fx.casting = true; // hook: Effects
                Combat.chain(run, p, t, power * 1.5f * (1 + p.build.stat(Stat.DAMAGE) + p.build.stat(Stat.ABILITY_DAMAGE)), 5);
                p.fx.casting = false; // hook: Effects
                Show.on(run, Fx.DAISY, t).size(1.2, t.height * .7).ticks(18).send();
                Show.on(run, Fx.PEAL, t).size(1, 4).ticks(12).color(0xE9E05B).send();
                // Six of them, one after another, down the scale.
                float[] scale = {1.68f, 1.5f, 1.335f, 1.26f, 1.12f, 1};
                for (int i = 0; i < 6; i++) {
                    final float pitch = scale[i];
                    run.later(i * 2, new Runnable() {
                        @Override
                        public void run() {
                            if (p.present()) sound(run, e, "riftfall:star", pitch * .9f);
                        }
                    });
                }
                break;
            }
            case HEALING_TOTEM:
                // It runs off whatever is going on, or every empty room would be a place to stand and mend.
                if (run.fight() == null) {
                    p.cooldown[1] = 10;
                    run.title(p, "", "No current here. It needs a fight.", 0x8FC2AE);
                    return;
                }
                Show.ground(run, Fx.POST, e.posX, e.posZ).size(5 * area, 0).ticks(160).send();
                run.zone(new Run.Zone(e.posX, e.posZ, 5 * area, 160, 20) {
                    @Override
                    void pulse() {
                        for (RunPlayer o : run.fighters()) if (Combat.flat(o.entity(), x, z) <= radius) o.heal(1 + o.entity().getMaxHealth() * .025f, false);
                    }
                });
                break;
            case TEMPEST:
                p.tempest = 140;
                Show.on(run, Fx.STORM, e).size(9 * area, 0).ticks(140).send();
                sound(run, e, "riftfall:charge", .5f);
                break;
            default:
        }
    }

    /** Between the press and the first cut of five. */
    private static final int DRAWN = 5;

    /** Channels that run for a while after the key press. */
    static void tick(final RunPlayer p) {
        Run run = p.run;
        EntityPlayerMP e = p.entity();
        if (p.whirlwind > 0) {
            p.whirlwind--;
            if (p.whirlwind % 6 == 0) {
                double r = 3.6 * Combat.area(p);
                sound(run, e, "riftfall:swing_heavy", 1.25f);
                for (EntityRiftMob m : Combat.within(run, e.posX, e.posZ, r)) Combat.abilityHit(run, p, m, Combat.power(p) * .7f, Ability.WHIRLWIND);
            }
        }
        if (p.tempest > 0) {
            p.tempest--;
            if (p.tempest % 8 == 0) {
                List<EntityRiftMob> near = Combat.within(run, e.posX, e.posZ, 9 * Combat.area(p));
                for (int i = 0; i < 2 && !near.isEmpty(); i++) {
                    p.fx.casting = true; // hook: Effects
                    EntityRiftMob m = near.remove(RAND.nextInt(near.size()));
                    m.unbraced = true;
                    strike(p, m, Combat.power(p) * 1.1f, p.build.stat(Stat.ABILITY_DAMAGE));
                    m.unbraced = false;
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
        p.run.beam(m.posX, m.posY + 8, m.posZ, m.posX, m.posY, m.posZ, 0xE9E05B);
        Show.on(p.run, Fx.PEAL, m).size(.8, 2).ticks(9).color(0xE9E05B).send();
        p.run.world().playSoundAtEntity(m, "riftfall:bell", .5f, 1.2f + RAND.nextInt(4) * .18f);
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
        p.slipping = 7;
        // Whoever dashes has heard it already, see client/Feel.
        run.world().playSoundToNearExcept(e, "riftfall:dash", .8f, 1);
        Show.ground(run, Fx.SMOKE, sx, sz).size(.55, 0).ticks(12).send();
        if (p.build.has("momentum_core")) p.momentum = true;

        p.fx.dashed(sx, sz, -Math.sin(r), Math.cos(r)); // hook: Effects
        if (p.build.owns("hoarfrost_step")) {
            for (EntityRiftMob m : Combat.within(run, sx, sz, 4 * Combat.area(p))) {
                boolean already = m.chillStacks > 0;
                Combat.chill(run, p, m, Math.round(p.build.value("hoarfrost_step")));
                if (already) Combat.freeze(run, p, m);
            }
            run.world().spawnParticle(EnumParticleTypes.SNOWBALL, sx, e.posY + .5, sz, 30, 1.5, .3, 1.5, .1);
        }
        if (p.build.owns("thunderstep")) {
            run.bolt(sx, sz);
            for (EntityRiftMob m : Combat.within(run, sx, sz, 3.5 * Combat.area(p)))
                Combat.arc(run, p, m, p.build.value("thunderstep") * Combat.power(p) * (1 + p.build.stat(Stat.DAMAGE) + p.build.stat(Stat.CHAIN_DAMAGE)));
        }
        if (p.build.owns("null_field")) {
            double range = p.build.value("null_field");
            p.filtered = 10;
            for (EntityRiftBolt b : run.world().getEntitiesWithinAABB(EntityRiftBolt.class, e.getEntityBoundingBox().expand(range, 3, range)))
                if (b.hostile()) {
                    run.world().spawnParticle(EnumParticleTypes.SMOKE_NORMAL, b.posX, b.posY, b.posZ, 6, .1, .1, .1, 0);
                    b.reflect(p);
                    b.damage = Combat.power(p);
                    p.charge(4);
                }
        }
    }

    // ---- shots

    static EntityRiftBolt shoot(Run run, RunPlayer p, EntityRiftBolt.Style style, double speed, double spread, float damage, boolean ability) {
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

    private static void blast(Run run, RunPlayer p, double x, double z, double r, float d, Ability by) {
        for (EntityRiftMob m : Combat.within(run, x, z, r))
            if (by.slot == 2) Combat.ultimateHit(run, p, m, d, by);
            else Combat.abilityHit(run, p, m, d, by);
    }

    private static void pillar(Run run, RunPlayer p, double x, double z, float power, double area) {
        Show.ground(run, Fx.PILLAR, x, z).size(.7, 3.4).ticks(14).send();
        blast(run, p, x, z, 2.6 * area, power * 1.3f, Ability.FLASH_STEP);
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

    private static void smoke(Run run, EntityPlayerMP e, double size) {
        Show.at(run, Fx.SMOKE, e.posX, e.posY + 1, e.posZ).size(size, 0).ticks(26).color(0x6E8C80).send();
    }

    private static void sound(Run run, EntityPlayerMP e, String s, float pitch) {
        run.world().playSoundAtEntity(e, s, .8f, pitch);
    }

    /** How nearly someone is looking at an enemy: the cosine of the angle between. */
    static double aim(EntityPlayerMP e, EntityRiftMob m) {
        Vec3 look = e.getLookVec();
        double dx = m.posX - e.posX, dy = m.posY + m.height / 2 - e.posY - e.getEyeHeight(), dz = m.posZ - e.posZ;
        return (dx * look.xCoord + dy * look.yCoord + dz * look.zCoord) / Math.max(.1, Math.sqrt(dx * dx + dy * dy + dz * dz));
    }

    /** The enemy closest to the crosshair, forgiving within about twelve degrees. */
    static EntityRiftMob lookTarget(Run run, EntityPlayerMP e, double range) {
        EntityRiftMob best = null;
        double bestDot = .978;
        for (EntityRiftMob m : Combat.mobs(run)) {
            if (e.getDistanceToEntity(m) > range) continue;
            double dot = aim(e, m);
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
    static Vec3 lookPoint(Run run, EntityPlayerMP e, double range) {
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
