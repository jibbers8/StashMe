package com.riftfall.run;

import com.riftfall.core.Boons;
import com.riftfall.core.Fx;
import com.riftfall.core.PlayerClass;
import com.riftfall.core.Relics;
import com.riftfall.core.Shape;
import com.riftfall.core.Stat;
import com.riftfall.entity.EliteTrait;
import com.riftfall.entity.EntityRiftBolt;
import com.riftfall.entity.EntityRiftMob;
import com.riftfall.entity.EntityRiftOrb;
import com.riftfall.entity.MobKind;
import com.riftfall.entity.RiftDamage;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.MathHelper;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/**
 * All damage. Player hits flow weaponHit/abilityHit, then deal, then on-hit effects. On-hit effects call deal
 * directly and never re-enter the first step, which is what stops lightning from triggering lightning.
 */
public final class Combat {
    private static final Random RAND = new Random();

    private Combat() {}

    // ---- queries

    public static List<EntityRiftMob> mobs(Run run) {
        if (run.fight() == null) return Collections.emptyList();
        List<EntityRiftMob> l = run.fight().mobs();
        List<EntityRiftMob> out = new ArrayList<EntityRiftMob>(l.size());
        for (EntityRiftMob m : l) if (alive(m)) out.add(m);
        return out;
    }

    private static boolean alive(EntityRiftMob m) {
        return !m.isDead && m.getHealth() > 0;
    }

    public static EntityRiftMob nearestMob(Run run, double x, double y, double z, double range, Collection<Integer> skip) {
        EntityRiftMob best = null;
        double bd = range * range;
        for (EntityRiftMob m : mobs(run)) {
            double d = m.getDistanceSq(x, y, z);
            if (d < bd && !skip.contains(m.getEntityId())) {
                bd = d;
                best = m;
            }
        }
        return best;
    }

    /** Distance is measured to the edge of the enemy, so big ones are not harder to hit. */
    static List<EntityRiftMob> within(Run run, double x, double z, double radius) {
        List<EntityRiftMob> out = new ArrayList<EntityRiftMob>();
        for (EntityRiftMob m : mobs(run)) if (flat(m, x, z) <= radius + m.width / 2) out.add(m);
        return out;
    }

    static double flat(Entity e, double x, double z) {
        return Math.sqrt((e.posX - x) * (e.posX - x) + (e.posZ - z) * (e.posZ - z));
    }

    static double area(RunPlayer p) {
        return 1 + p.build.stat(Stat.AREA);
    }

    // ---- weapon hits

    /**
     * A plain attack that did not come from a weapon's own blows, such as another mod's. It counts, but no more than once
     * every half second on the same enemy.
     */
    public static boolean melee(Run run, RunPlayer p, EntityRiftMob mob, float amount) {
        if (!p.standing()) return false;
        Integer next = mob.nextHit.get(p.uuid);
        if (next != null && run.time < next) return false;
        mob.nextHit.put(p.uuid, run.time + 10);
        weaponHit(run, p, mob, amount, 1);
        return true;
    }

    public static void boltHit(Run run, RunPlayer p, EntityRiftMob m, EntityRiftBolt b) {
        if (p == null || !p.present()) return;
        if (b.ability) abilityHit(run, p, m, b.damage);
        else weaponHit(run, p, m, b.damage, p.build.weapon().type.proc());
        if (b.style == EntityRiftBolt.Style.FROST) chill(run, p, m, 2);
    }

    public static void boltSplash(Run run, RunPlayer p, EntityRiftBolt b, EntityRiftMob direct) {
        if (p == null || !p.present()) return;
        double r = b.splash * area(p);
        if (b.style == EntityRiftBolt.Style.FIREBALL) {
            double floor = run.floorY(b.posX, b.posZ);
            boolean low = Math.abs(floor - b.posY) < 2.2;
            Effects.at(run, Fx.RING, b.posX, low ? floor : b.posY, b.posZ).size(r + .5, .8).ticks(11).color(0xE8743B).send();
            if (low) Effects.at(run, Fx.CRACK, b.posX, floor, b.posZ).size(r * .7, 1).ticks(60).send();
            Effects.at(run, Fx.BURST, b.posX, b.posY, b.posZ).size(.6, 2).ticks(18).color(0xF7A63C).send();
            Effects.at(run, Fx.SMOKE, b.posX, b.posY, b.posZ).size(1.6, 0).ticks(26).send();
            run.world().playSoundEffect(b.posX, b.posY, b.posZ, "riftfall:gout", 1f, .7f);
        } else {
            Effects.at(run, Fx.BURST, b.posX, b.posY, b.posZ).size(.16 + r * .06, 2).ticks(11).color(0xF7A63C).send();
            run.world().playSoundEffect(b.posX, b.posY, b.posZ, "riftfall:flame", .5f, .7f);
        }
        for (EntityRiftMob m : within(run, b.posX, b.posZ, r)) {
            if (m == direct) continue;
            if (b.ability) abilityHit(run, p, m, b.damage * .8f);
            else deal(run, p, m, b.damage * .5f * (1 + p.build.stat(Stat.DAMAGE)), Run.N_NORMAL);
        }
    }

    /** proc scales every on-hit chance, so that slow weapons light as many fires as quick ones. */
    static void weaponHit(final Run run, final RunPlayer p, final EntityRiftMob mob, float base, float proc) {
        if (!alive(mob)) return;
        EntityPlayerMP e = p.entity();
        p.hitCount++;
        float amount = base * bonus(p, mob);
        if (p.momentum) {
            p.momentum = false;
            amount *= 1.75f;
        }
        if (p.veil > 0) {
            p.veil = 1;
            amount *= 3;
        }
        boolean crit = rollCrit(p, mob);
        if (crit) amount *= critMultiplier(p);
        final float dealt = amount;

        deal(run, p, mob, dealt, crit ? Run.N_CRIT : Run.N_NORMAL);
        float steal = p.build.stat(Stat.LIFESTEAL);
        if (steal > 0) p.heal(Math.min(dealt * steal, 4), true);
        p.charge(1.1f * proc);
        if (p.build.has("berserk_mask")) p.mask = Math.min(15, p.mask + 1);
        onHit(run, p, mob, dealt, crit, proc);

        if (p.build.owns("overload") && p.hitCount % 8 == 0) {
            run.bolt(mob.posX, mob.posZ);
            deal(run, p, mob, dealt * p.build.value("overload"), Run.N_CHAIN);
        }
        if (p.build.owns("aftershock") && p.hitCount % 5 == 0) {
            double r = 3.5 * area(p);
            run.shockwave(mob.posX, mob.posZ, r);
            for (EntityRiftMob m : within(run, mob.posX, mob.posZ, r)) deal(run, p, m, dealt * p.build.value("aftershock"), Run.N_NORMAL);
            thunder(run, p, mob, dealt);
        }
        if (p.build.owns("echoes"))
            run.later(10, new Runnable() {
                @Override
                public void run() {
                    if (alive(mob) && p.present()) deal(run, p, mob, dealt * p.build.value("echoes"), Run.N_NORMAL);
                }
            });
        if (p.build.owns("colossus") && dealt > 10 && !mob.kind.boss()) mob.stunTicks = Math.max(mob.stunTicks, 10);
        if (mob.frozenTicks > 0 && p.build.owns("glacier")) p.addShield(1, e.getMaxHealth() / 2);
    }

    /** damage is already in absolute terms; callers scale it from {@link #power}. */
    static void abilityHit(Run run, RunPlayer p, EntityRiftMob mob, float damage) {
        if (!alive(mob)) return;
        float amount = damage * (bonus(p, mob) + p.build.stat(Stat.ABILITY_DAMAGE));
        boolean crit = rollCrit(p, mob);
        if (crit) amount *= critMultiplier(p);
        deal(run, p, mob, amount, crit ? Run.N_CRIT : Run.N_NORMAL);
        if (p.build.owns("pyre_heart")) burn(run, p, mob, Math.round(p.build.value("pyre_heart")), amount);
        onHit(run, p, mob, amount, crit, 1);
    }

    /** Baseline for abilities and status effects: they scale with the weapon in hand. */
    static float power(RunPlayer p) {
        return p.build.weapon().power();
    }

    /** Sum of every damage bonus that applies to this target. Bonuses add together, then crits multiply. */
    private static float bonus(RunPlayer p, EntityRiftMob m) {
        EntityPlayerMP e = p.entity();
        float b = 1 + p.build.stat(Stat.DAMAGE);
        if (m.burnTicks > 0) b += p.build.value("fever_pitch");
        if (m.chilled()) b += p.build.value("brittle");
        if (p.build.owns("last_stand")) b += p.build.value("last_stand") * (1 - p.healthFraction());
        if (p.build.owns("avalanche")) b += p.build.value("avalanche") * p.build.stat(Stat.ARMOR);
        if (p.rage > 0) b += .4f;
        if (m.elite() || m.kind.boss()) b += p.build.stat(Stat.ELITE_DAMAGE);
        if (p.build.has("opening_gambit") && m.getHealth() > m.getMaxHealth() * .9f) b += .6f;
        if (p.build.has("golden_idol")) b += Math.min(.6f, p.gold / 1000f);
        if (p.build.cls == PlayerClass.RANGER) b += .3f * MathHelper.clamp_float((e.getDistanceToEntity(m) - 3) / 12f, 0, 1);
        return b;
    }

    private static boolean rollCrit(RunPlayer p, EntityRiftMob m) {
        if (p.sureCrit) {
            p.sureCrit = false;
            return true;
        }
        if (p.build.cls == PlayerClass.SHADE && behind(p.entity(), m)) return true;
        float c = p.build.stat(Stat.CRIT_CHANCE);
        if (m.bleedTicks > 0 && p.build.owns("blood_moon")) c += p.build.value("blood_moon");
        return RAND.nextFloat() < c;
    }

    static float critMultiplier(RunPlayer p) {
        return 1.6f + p.build.stat(Stat.CRIT_DAMAGE);
    }

    private static boolean behind(EntityPlayerMP p, EntityRiftMob m) {
        double r = Math.toRadians(m.renderYawOffset);
        return (p.posX - m.posX) * -Math.sin(r) + (p.posZ - m.posZ) * Math.cos(r) < -.3;
    }

    private static void onHit(Run run, RunPlayer p, EntityRiftMob m, float dealt, boolean crit, float proc) {
        if (p.build.cls == PlayerClass.PYROMANCER && (proc >= 1 || RAND.nextFloat() < proc) || roll(p, Stat.BURN_CHANCE, proc)) burn(run, p, m, 1, dealt);
        if (roll(p, Stat.CHILL_CHANCE, proc)) chill(run, p, m, 1);
        if (roll(p, Stat.BLEED_CHANCE, proc)) bleed(run, p, m);
        if (roll(p, Stat.MARK_CHANCE, proc)) m.hexTicks = 120;
        if (roll(p, Stat.CHAIN_CHANCE, proc) || m.hexTicks > 0 && p.build.owns("event_horizon")) chain(run, p, m, dealt * .5f, 2);
        if (crit && p.build.owns("cold_snap") && RAND.nextFloat() < p.build.value("cold_snap")) freeze(run, p, m);
        if (crit && m.bleedTicks > 0 && p.build.owns("hemorrhage")) {
            deal(run, p, m, dealt * p.build.value("hemorrhage"), Run.N_BLEED);
            run.world().spawnParticle(EnumParticleTypes.REDSTONE, m.posX, m.posY + m.height / 2, m.posZ, 20, .4, .4, .4, 0);
        }
    }

    private static boolean roll(RunPlayer p, Stat s, float proc) {
        float c = p.build.stat(s) * proc;
        return c > 0 && RAND.nextFloat() < c;
    }

    // ---- the one place enemies lose health

    static float deal(Run run, RunPlayer p, EntityRiftMob m, float amount, int style) {
        if (!alive(m) || amount <= 0) return 0;
        if (m.hexTicks > 0) amount *= 1.25f;
        float max = m.getMaxHealth();
        float lost = m.hurtDirect(p == null ? null : p.online(), amount);
        run.number(m.posX + (RAND.nextDouble() - .5) * m.width, m.posY + m.height + .2, m.posZ + (RAND.nextDouble() - .5) * m.width,
                lost > 0 ? amount : 0, lost > 0 ? style : Run.N_BLOCKED);
        if (p == null) return lost;
        p.damageDone += lost;
        if (alive(m) && !m.kind.boss() && m.kind != MobKind.ANCHOR && m.getHealth() / max <= p.build.stat(Stat.EXECUTE)) {
            run.number(m.posX, m.posY + m.height + .5, m.posZ, m.getHealth(), Run.N_EXECUTE);
            p.damageDone += m.hurtDirect(p.online(), 1e6f);
            if (p.build.owns("grave_pact")) p.healPercent(p.build.value("grave_pact"));
        }
        return lost;
    }

    // ---- status effects

    static void burn(Run run, RunPlayer p, EntityRiftMob m, int stacks, float hit) {
        if (!alive(m)) return;
        if (m.burnTicks <= 0 && m.chilled()) thermal(run, p, m, hit);
        m.burnStacks = Math.min(8, m.burnStacks + stacks);
        m.burnTicks = 80;
        m.burnOwner = p;
    }

    public static void burnTick(Run run, EntityRiftMob m) {
        RunPlayer p = m.burnOwner;
        if (p == null || !p.present()) return;
        float d = power(p) * .055f * m.burnStacks * (1 + p.build.stat(Stat.BURN_DAMAGE));
        float lost = deal(run, p, m, d, Run.N_BURN);
        if (p.build.owns("boiling_blood")) p.heal(lost * p.build.value("boiling_blood"), true);
        if (p.build.owns("wildfire") && m.burnTicks % 40 == 0)
            for (EntityRiftMob o : within(run, m.posX, m.posZ, p.build.value("wildfire")))
                if (o != m && o.burnTicks <= 0) {
                    burn(run, p, o, Math.max(1, m.burnStacks / 2), d);
                    break;
                }
    }

    static void bleed(Run run, RunPlayer p, EntityRiftMob m) {
        m.bleedStacks = Math.min(5, m.bleedStacks + 1);
        m.bleedTicks = 90;
        m.bleedOwner = p;
        if (p.build.owns("blood_moon")) chill(run, p, m, 1);
    }

    public static void bleedTick(Run run, EntityRiftMob m) {
        RunPlayer p = m.bleedOwner;
        if (p != null && p.present()) deal(run, p, m, power(p) * .11f * m.bleedStacks * (1 + p.build.stat(Stat.BLEED_DAMAGE)), Run.N_BLEED);
    }

    static void chill(Run run, RunPlayer p, EntityRiftMob m, int stacks) {
        if (!alive(m) || m.frozenTicks > 0) return;
        if (m.chillStacks == 0 && m.burnTicks > 0) thermal(run, p, m, power(p));
        m.chillStacks += stacks;
        m.chillTicks = 100;
        if (m.chillStacks >= 5) freeze(run, p, m);
    }

    /** Bosses only stagger, so a frost build helps against them without locking them down. */
    static void freeze(Run run, RunPlayer p, EntityRiftMob m) {
        if (!alive(m) || m.frozenTicks > 0) return;
        m.chillStacks = 0;
        m.frozenTicks = m.kind.boss() ? 14 : Math.round(45 * (1 + p.build.stat(Stat.FREEZE_TIME)));
        run.world().playSoundAtEntity(m, "dig.glass", 1f, 1.4f);
        run.world().spawnParticle(EnumParticleTypes.SNOWBALL, m.posX, m.posY + m.height / 2, m.posZ, 20, .4, .5, .4, .1);
    }

    private static void thermal(Run run, RunPlayer p, EntityRiftMob m, float hit) {
        if (!p.build.owns("thermal_shock")) return;
        run.explosion(m.posX, m.posY + 1, m.posZ);
        for (EntityRiftMob o : within(run, m.posX, m.posZ, 2.5 * area(p))) deal(run, p, o, hit * p.build.value("thermal_shock"), Run.N_BURN);
    }

    static void chain(Run run, RunPlayer p, EntityRiftMob from, float damage, int jumps) {
        jumps += Math.round(p.build.stat(Stat.CHAIN_JUMPS));
        damage *= 1 + p.build.stat(Stat.CHAIN_DAMAGE);
        Set<Integer> seen = new HashSet<Integer>();
        seen.add(from.getEntityId());
        EntityRiftMob cur = from;
        run.world().playSoundAtEntity(from, "fireworks.blast", .7f, 1.8f);
        arc(run, p, cur, damage);
        for (int i = 0; i < jumps; i++) {
            EntityRiftMob next = nearestMob(run, cur.posX, cur.posY, cur.posZ, 7 * area(p), seen);
            if (next == null) break;
            run.beam(cur.posX, cur.posY + cur.height / 2, cur.posZ, next.posX, next.posY + next.height / 2, next.posZ, 0xE9CF5B);
            seen.add(next.getEntityId());
            arc(run, p, next, damage);
            cur = next;
        }
    }

    private static void arc(Run run, RunPlayer p, EntityRiftMob m, float d) {
        if (m.chilled()) d *= 1 + p.build.value("superconductor");
        int style = Run.N_CHAIN;
        if (p.build.owns("stormlord")) {
            if (RAND.nextFloat() < p.build.stat(Stat.CRIT_CHANCE)) d *= critMultiplier(p);
            if (RAND.nextFloat() < p.build.value("stormlord")) p.cooldown[RAND.nextInt(2)] = 0;
        }
        deal(run, p, m, d, style);
        if (p.build.owns("plasma")) burn(run, p, m, 1, d);
    }

    private static void thunder(Run run, RunPlayer p, EntityRiftMob m, float d) {
        if (p.build.owns("rolling_thunder") && alive(m)) chain(run, p, m, d * p.build.value("rolling_thunder"), 2);
    }

    // ---- kills

    public static void onKill(Run run, EntityRiftMob m, Entity killer) {
        Fight f = run.fight();
        RunPlayer p = killer == null ? null : run.player(killer.getUniqueID());
        if (m.traits.contains(EliteTrait.SPLITTING) && !m.noSplit && f != null) f.split(m);
        if (m.traits.contains(EliteTrait.MOLTEN)) run.fireZone(null, m.posX, m.posZ, 2.4, 70, m.damage * .4f);
        run.kills++;
        if (m.elite() && m.champion) run.elites++;

        float gold = m.kind.boss() ? 70 : (m.kind.cost * 1.7f + .6f) * (m.elite() ? 3 : 1);
        int orbs = m.kind.boss() ? 14 : m.elite() ? 5 : 1;
        for (int i = 0; i < orbs; i++) run.world().spawnEntityInWorld(new EntityRiftOrb(run.world(), run, m.posX, m.posY + m.height / 2, m.posZ, gold / orbs, false));
        if (RAND.nextFloat() < (m.elite() ? .5f : .055f))
            run.world().spawnEntityInWorld(new EntityRiftOrb(run.world(), run, m.posX, m.posY + m.height / 2, m.posZ, 2 + run.floor() * .3f, true));

        if (p == null || !p.present()) return;
        p.kills++;
        p.charge(m.elite() ? 10 : 2.5f);
        if (p.build.has("soul_jar")) for (int i = 0; i < 2; i++) p.cooldown[i] = Math.max(0, p.cooldown[i] - 10);
        if (p.build.owns("frenzy")) {
            p.frenzy = Math.min(5, p.frenzy + 1);
            p.frenzyTicks = 120;
        }
        if (m.burnTicks > 0 && p.build.owns("combustion")) {
            run.explosion(m.posX, m.posY + .5, m.posZ);
            for (EntityRiftMob o : within(run, m.posX, m.posZ, 3.2 * area(p))) deal(run, p, o, m.getMaxHealth() * p.build.value("combustion"), Run.N_BURN);
        }
        if (m.frozenTicks > 0 && p.build.owns("shatter")) {
            run.world().playSoundAtEntity(m, "dig.glass", 1.5f, .6f);
            run.world().spawnParticle(EnumParticleTypes.SNOWBALL, m.posX, m.posY + 1, m.posZ, 50, 1.2, .8, 1.2, .2);
            for (EntityRiftMob o : within(run, m.posX, m.posZ, 3.2 * area(p))) {
                deal(run, p, o, m.getMaxHealth() * p.build.value("shatter"), Run.N_NORMAL);
                chill(run, p, o, 1);
            }
        }
    }

    // ---- damage to players

    /** Returns true when the attack should not happen at all. */
    static boolean negate(Run run, RunPlayer p, DamageSource src) {
        if (p.downed || p.undying > 0) return true;
        if (src == DamageSource.fall || src == DamageSource.outOfWorld || src == DamageSource.inWall || src == DamageSource.cactus) return true;
        if (p.invuln > 0) return true;
        if (src.getEntity() instanceof EntityPlayerMP) return true;
        if (!(src instanceof RiftDamage) || p.entity().hurtResistantTime > 10) return false;
        if (p.arms.parry(src)) return true;
        if (RAND.nextFloat() < p.build.stat(Stat.DODGE)) {
            run.number(p.entity().posX, p.entity().posY + 2, p.entity().posZ, 0, Run.N_DODGE);
            p.entity().hurtResistantTime = 14;
            return true;
        }
        return false;
    }

    static float incoming(Run run, RunPlayer p, DamageSource src, float amount) {
        EntityPlayerMP e = p.entity();
        amount *= (1 - p.build.stat(Stat.ARMOR)) * p.arms.softened(src);
        if (p.stillTicks > 8) amount *= 1 - p.build.value("bastion");
        run.number(e.posX, e.posY + 1.8, e.posZ, amount, Run.N_HURT);
        p.mask = 0;
        p.charge(1.5f);
        if (p.build.owns("retaliate") && amount >= 1) {
            double r = 3.5 * area(p);
            run.shockwave(e.posX, e.posZ, r);
            float d = p.build.value("retaliate") * (1 + run.floor() * .25f);
            EntityRiftMob first = null;
            for (EntityRiftMob m : within(run, e.posX, e.posZ, r)) {
                deal(run, p, m, d, Run.N_NORMAL);
                first = m;
            }
            if (first != null) thunder(run, p, first, d);
        }
        if (src.getEntity() instanceof EntityRiftMob && e.getDistanceToEntity(src.getEntity()) < 4) {
            EntityRiftMob m = (EntityRiftMob) src.getEntity();
            float thorns = p.build.stat(Stat.THORNS);
            if (thorns > 0) deal(run, p, m, thorns * (1 + run.floor() * .2f), Run.N_NORMAL);
            if (p.build.owns("obsidian_skin")) burn(run, p, m, 2, amount);
        }
        return amount;
    }

    /** Lethal damage. Tries every way out before giving up; returns true if the player is still on their feet. */
    static boolean cheatDeath(Run run, RunPlayer p) {
        EntityPlayerMP e = p.entity();
        if (p.build.owns("undying_rage") && !p.undyingUsed) {
            p.undyingUsed = true;
            p.undying = Math.round(p.build.value("undying_rage") * 20);
            e.setHealth(1);
            run.title(p, "Undying Rage", "", 0xE0304A);
            return true;
        }
        if (p.build.owns("phoenix_down") && !p.phoenixUsed) {
            p.phoenixUsed = true;
            p.getUp(p.build.value("phoenix_down"));
            run.explosion(e.posX, e.posY + 1, e.posZ);
            for (EntityRiftMob m : within(run, e.posX, e.posZ, 6)) {
                deal(run, p, m, power(p) * 4, Run.N_BURN);
                burn(run, p, m, 5, 0);
            }
            run.title(p, "Phoenix Down", "", 0xFF6B2C);
            return true;
        }
        if (p.build.has("phylactery")) {
            p.build.removeRelic("phylactery");
            p.changed();
            p.getUp(1);
            run.title(p, "Phylactery", "It crumbles to dust.", 0xFFB627);
            return true;
        }
        if (p.revives > 0) {
            p.revives--;
            p.getUp(.5f);
            run.title(p, "Second Wind", p.revives == 0 ? "That was the last one." : p.revives + " left", 0x7FE3FF);
            return true;
        }
        return false;
    }

    static {
        // Fail at startup, not mid-run, if an id used by name above is misspelled.
        for (String id : new String[]{"fever_pitch", "brittle", "last_stand", "avalanche", "overload", "aftershock", "echoes", "colossus", "glacier", "pyre_heart",
                "blood_moon", "event_horizon", "cold_snap", "hemorrhage", "grave_pact", "boiling_blood", "wildfire", "thermal_shock", "superconductor", "stormlord",
                "plasma", "rolling_thunder", "frenzy", "combustion", "shatter", "bastion", "retaliate", "obsidian_skin", "undying_rage", "phoenix_down",
                "scorched_earth", "hoarfrost_step", "thunderstep", "null_field", "singularity", "absolute_zero", "glacial_shell"})
            if (Boons.get(id) == null) throw new IllegalStateException("Unknown boon " + id);
        for (String id : new String[]{"berserk_mask", "opening_gambit", "golden_idol", "soul_jar", "phylactery", "vampire_fang", "adrenal_gland", "second_heart",
                "storm_bottle", "mirror_shard", "momentum_core", "twin_souls", "time_shard", "merchants_seal"})
            if (Relics.get(id) == null) throw new IllegalStateException("Unknown relic " + id);
    }
}
