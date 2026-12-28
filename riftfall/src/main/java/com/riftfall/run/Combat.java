package com.riftfall.run;

import com.riftfall.core.Ability;
import com.riftfall.core.Boons;
import com.riftfall.core.Fx;
import com.riftfall.core.PlayerClass;
import com.riftfall.core.Relics;
import com.riftfall.core.Scaling;
import com.riftfall.core.Shape;
import com.riftfall.core.Stat;
import com.riftfall.core.WeaponType;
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
    /** Ticks for which a blow struck out of hiding, and any that follow it, hit hard: one from a maul, three from the snuffers. */
    private static final int AMBUSH = 11;
    /** What a jump of lightning is worth when there is nobody left for it to jump to. */
    private static final float ALONE = .25f;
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
        // Back along the way it came, which is the side it went in on.
        double x = b.posX - b.motionX, y = b.posY, z = b.posZ - b.motionZ;
        if (b.ability) abilityHit(run, p, m, b.damage, b.style == EntityRiftBolt.Style.FIREBALL ? Ability.FIREBALL : Ability.VOLLEY);
        else {
            WeaponType t = p.build.weapon().type;
            boolean full = b.style == EntityRiftBolt.Style.ARROW && b.damage > p.build.weapon().damage() * 1.3f, sweet = b.style == EntityRiftBolt.Style.ARROW && b.bulk > 1.2f;
            int f = weaponHit(run, p, m, b.damage, t.proc());
            Contact.on(p, m, x, y, z, b.style == EntityRiftBolt.Style.AXE ? .6f : sweet ? .9f : full ? .75f : b.style == EntityRiftBolt.Style.STAR ? .25f : .45f, t.ordinal(), f | Fx.FAR | (sweet ? Fx.TRUE : 0));
        }
        if (b.style == EntityRiftBolt.Style.FROST) chill(run, p, m, 2);
    }

    public static void boltSplash(Run run, RunPlayer p, EntityRiftBolt b, EntityRiftMob direct) {
        if (p == null || !p.present()) return;
        double r = b.splash * area(p);
        if (b.style == EntityRiftBolt.Style.FIREBALL) {
            double floor = run.floorY(b.posX, b.posZ);
            boolean low = Math.abs(floor - b.posY) < 2.2;
            Show.at(run, Fx.RING, b.posX, low ? floor : b.posY, b.posZ).size(r + .5, .8).ticks(11).color(0xE8743B).send();
            if (low) Show.at(run, Fx.CRACK, b.posX, floor, b.posZ).size(r * .7, 1).ticks(60).send();
            Show.at(run, Fx.BURST, b.posX, b.posY, b.posZ).size(.6, 2).ticks(18).color(0xF7A63C).send();
            Show.at(run, Fx.SMOKE, b.posX, b.posY, b.posZ).size(1.6, 0).ticks(26).send();
            run.world().playSoundEffect(b.posX, b.posY, b.posZ, "riftfall:gout", 1f, .7f);
        } else {
            Show.at(run, Fx.BURST, b.posX, b.posY, b.posZ).size(.16 + r * .06, 2).ticks(11).color(0xF7A63C).send();
            run.world().playSoundEffect(b.posX, b.posY, b.posZ, "riftfall:flame", .5f, .7f);
        }
        for (EntityRiftMob m : within(run, b.posX, b.posZ, r)) {
            if (m == direct) continue;
            if (b.ability) abilityHit(run, p, m, b.damage * .8f, Ability.FIREBALL);
            else deal(run, p, m, b.damage * .5f * (1 + p.build.stat(Stat.DAMAGE)), Run.N_NORMAL);
        }
    }

    /** proc scales every on-hit chance, so that slow weapons light as many fires as quick ones. Says how it went, in the flags of Fx. */
    static int weaponHit(final Run run, final RunPlayer p, final EntityRiftMob mob, float base, float proc) {
        if (!alive(mob)) return 0;
        EntityPlayerMP e = p.entity();
        p.hitCount++;
        float amount = base * bonus(p, mob) * p.fx.strike(); // hook: Effects
        if (p.momentum) {
            p.momentum = false;
            amount *= 1.75f;
        }
        if (p.veil > 0) {
            p.veil = 1;
            p.ambush = AMBUSH;
        }
        if (p.ambush > 0) amount *= 3;
        boolean crit = rollCrit(p, mob);
        if (crit) amount *= critMultiplier(p);
        final float dealt = amount;

        deal(run, p, mob, dealt, crit ? Run.N_CRIT : Run.N_NORMAL);
        float steal = p.fx.lifesteal(mob); // hook: Effects
        if (steal > 0) p.heal(Math.min(dealt * steal, p.fx.lifestealLimit()) * Math.min(1, proc), true);
        p.charge(1.1f * proc);
        if (p.build.has("berserk_mask")) p.mask = Math.min(15, p.mask + 1);
        onHit(run, p, mob, dealt, crit, proc);

        if (p.build.owns("overload") && p.hitCount % 8 == 0) {
            run.bolt(mob.posX, mob.posZ);
            arc(run, p, mob, dealt * p.build.value("overload"));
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
        if (mob.frozenTicks > 0 && p.build.owns("glacier")) p.addShield(Math.min(1, proc), e.getMaxHealth() / 2);
        p.fx.weaponHit(mob, crit, proc); // hook: Effects
        return (crit ? Fx.CRIT : 0) | (alive(mob) ? 0 : Fx.KILL);
    }

    /** damage is already in absolute terms; callers scale it from {@link #power}. */
    static void abilityHit(Run run, RunPlayer p, EntityRiftMob mob, float damage, Ability by) {
        if (!alive(mob)) return;
        float amount = damage * (bonus(p, mob) + p.build.stat(Stat.ABILITY_DAMAGE));
        boolean crit = rollCrit(p, mob);
        if (crit) amount *= critMultiplier(p);
        deal(run, p, mob, amount, crit ? Run.N_CRIT : Run.N_NORMAL);
        if (p.build.owns("pyre_heart")) burn(run, p, mob, Math.round(p.build.value("pyre_heart")), amount);
        onHit(run, p, mob, amount, crit, 1);
        Contact.skill(p, mob, by, MathHelper.clamp_float(damage / (power(p) * 4), .3f, 1), (crit ? Fx.CRIT : 0) | (alive(mob) ? 0 : Fx.KILL));
    }

    /** The same for an ultimate, which nothing can brace for. */
    static void ultimateHit(Run run, RunPlayer p, EntityRiftMob mob, float damage, Ability by) {
        mob.unbraced = true;
        abilityHit(run, p, mob, damage, by);
        mob.unbraced = false;
    }

    /** Baseline for abilities and status effects: they scale with the weapon in hand. */
    static float power(RunPlayer p) {
        return p.build.weapon().power();
    }

    /** The same with every plain damage bonus on it, for what is worked out from the weapon without being a hit of it. */
    static float might(RunPlayer p) {
        return power(p) * (1 + p.build.stat(Stat.DAMAGE));
    }

    /** Sum of every damage bonus that applies to this target. Bonuses add together, then crits multiply. */
    private static float bonus(RunPlayer p, EntityRiftMob m) {
        EntityPlayerMP e = p.entity();
        float b = 1 + p.build.stat(Stat.DAMAGE) + p.fx.bonus(m); // hook: Effects
        if (p.rage > 0) b += .4f;
        if (m.elite() || m.kind.boss()) b += p.build.stat(Stat.ELITE_DAMAGE);
        if (p.build.has("opening_gambit") && m.getHealth() > m.getMaxHealth() * .9f) b += .6f;
        if (p.build.has("golden_idol")) b += Math.min(.4f, p.gold / 1500f);
        if (p.build.cls == PlayerClass.RANGER) b += .3f * MathHelper.clamp_float((e.getDistanceToEntity(m) - 3) / 12f, 0, 1);
        return b;
    }

    private static boolean rollCrit(RunPlayer p, EntityRiftMob m) {
        if (p.sureCrit) {
            p.sureCrit = false;
            return true;
        }
        if (p.build.cls == PlayerClass.SHADE && behind(p.entity(), m)) return true;
        if (p.fx.sureCrit(m)) return true; // hook: Effects
        float c = p.build.stat(Stat.CRIT_CHANCE) + p.fx.critChance(m); // hook: Effects
        if (m.bleedTicks > 0 && p.build.owns("blood_moon")) c += p.build.value("blood_moon");
        return RAND.nextFloat() < c;
    }

    static float critMultiplier(RunPlayer p) {
        return 1.6f + p.build.stat(Stat.CRIT_DAMAGE) + p.fx.spendBalance(); // hook: Effects
    }

    private static boolean behind(EntityPlayerMP p, EntityRiftMob m) {
        double r = Math.toRadians(m.renderYawOffset);
        return (p.posX - m.posX) * -Math.sin(r) + (p.posZ - m.posZ) * Math.cos(r) < -.3;
    }

    private static void onHit(Run run, RunPlayer p, EntityRiftMob m, float dealt, boolean crit, float proc) {
        p.fx.onHit(m, crit); // hook: Effects
        statuses(run, p, m, dealt, proc);
        if (roll(p, Stat.CHAIN_CHANCE, proc) || m.hexTicks > 0 && p.build.owns("event_horizon") && p.fx.horizon()) chain(run, p, m, dealt * .5f, 2);
    }

    /** What a hit may leave behind. proc is as for {@link #weaponHit}. */
    static void statuses(Run run, RunPlayer p, EntityRiftMob m, float dealt, float proc) {
        if (p.build.cls == PlayerClass.PYROMANCER && (proc >= 1 || RAND.nextFloat() < proc) || roll(p, Stat.BURN_CHANCE, proc)) burn(run, p, m, 1, dealt);
        if (roll(p, Stat.CHILL_CHANCE, proc)) chill(run, p, m, 1);
        if (roll(p, Stat.BLEED_CHANCE, proc)) bleed(run, p, m);
        if (roll(p, Stat.MARK_CHANCE, proc)) m.hexTicks = Math.max(m.hexTicks, 120);
    }

    private static boolean roll(RunPlayer p, Stat s, float proc) {
        float c = p.build.stat(s) * proc;
        return c > 0 && RAND.nextFloat() < c;
    }

    // ---- the one place enemies lose health

    static float deal(Run run, RunPlayer p, EntityRiftMob m, float amount, int style) {
        return deal(run, p, m, amount, style, false);
    }

    /** quiet is for what goes on hurting long after the blow. */
    static float deal(Run run, RunPlayer p, EntityRiftMob m, float amount, int style, boolean quiet) {
        if (!alive(m) || amount <= 0) return 0;
        if (m.hexTicks > 0) amount *= 1.25f;
        if (m.frozenTicks > 0 && p != null && p.build.owns("permafrost")) amount *= 1.15f;
        float max = m.getMaxHealth();
        float lost = m.hurtDirect(p == null ? null : p.online(), amount, quiet);
        run.number(m.posX + (RAND.nextDouble() - .5) * m.width, m.posY + m.height + .2, m.posZ + (RAND.nextDouble() - .5) * m.width,
                lost > 0 ? m.kind.boss() ? lost : amount : 0, lost <= 0 ? Run.N_BLOCKED : m.kind.boss() && lost < amount * .6f ? Run.N_HELD : style);
        if (p == null) return lost;
        p.damageDone += lost;
        if (alive(m) && !m.kind.boss() && m.kind != MobKind.ANCHOR && m.getHealth() / max <= p.build.stat(Stat.EXECUTE)) {
            run.number(m.posX, m.posY + m.height + .5, m.posZ, m.getHealth(), Run.N_EXECUTE);
            p.damageDone += m.hurtDirect(p.online(), 1e6f);
            p.fx.executed(); // hook: Effects
            if (p.build.owns("grave_pact")) p.healPercent(p.build.value("grave_pact"));
        }
        return lost;
    }

    // ---- status effects

    static void burn(Run run, RunPlayer p, EntityRiftMob m, int stacks, float hit) {
        if (!alive(m)) return;
        if (m.chilled()) thermal(run, p, m, hit);
        m.burnStacks = Math.min(p.fx.burnCap(), m.burnStacks + stacks); // hook: Effects
        // Keeps its beat, or an enemy hit faster than twice a second would never get as far as burning.
        m.burnTicks = 80 + m.burnTicks % 10;
        m.burnOwner = p;
    }

    public static void burnTick(Run run, EntityRiftMob m) {
        RunPlayer p = m.burnOwner;
        if (p == null || !p.present()) return;
        float d = p.fx.burnDamage(m); // hook: Effects
        p.fx.burned(deal(run, p, m, d, Run.N_BURN, true)); // hook: Effects
        if (p.fx.holdsBurn(m)) m.burnTicks += 10; // hook: Effects
        if (p.build.owns("wildfire") && m.ticksExisted % 20 < 10)
            for (int i = 0; i < 2 && m.burnStacks > 0; i++) {
                EntityRiftMob to = null;
                double reach = p.build.value("wildfire");
                for (EntityRiftMob o : within(run, m.posX, m.posZ, reach))
                    if (o != m && o.burnStacks <= 0 && flat(o, m.posX, m.posZ) - o.width / 2 <= reach) {
                        reach = flat(o, m.posX, m.posZ) - o.width / 2;
                        to = o;
                    }
                if (to == null) break;
                burn(run, p, to, m.burnStacks, d);
            }
    }

    static void bleed(Run run, RunPlayer p, EntityRiftMob m) {
        m.bleedStacks = Math.min(5, m.bleedStacks + 1);
        m.bleedTicks = 90 + m.bleedTicks % 15;
        m.bleedOwner = p;
        if (p.build.owns("blood_moon")) chill(run, p, m, 1);
    }

    public static void bleedTick(Run run, EntityRiftMob m) {
        RunPlayer p = m.bleedOwner;
        if (p != null && p.present()) deal(run, p, m, power(p) * .11f * m.bleedStacks * (1 + p.build.stat(Stat.BLEED_DAMAGE)), Run.N_BLEED, true);
    }

    static void chill(Run run, RunPlayer p, EntityRiftMob m, int stacks) {
        if (!alive(m) || m.frozenTicks > 0) return;
        if (m.burnTicks > 0) thermal(run, p, m, power(p));
        m.chillStacks += stacks;
        m.chillTicks = 100;
        if (m.chillStacks >= 5) freeze(run, p, m);
    }

    /** Bosses only stagger, so a frost build helps against them without locking them down. */
    static void freeze(Run run, RunPlayer p, EntityRiftMob m) {
        freeze(run, p, m, 1);
    }

    /** share is how much of a whole freeze this one is. */
    static void freeze(Run run, RunPlayer p, EntityRiftMob m, float share) {
        if (!alive(m) || m.frozenTicks > 0) return;
        m.chillStacks = 0;
        m.frozenTicks = Math.round((m.kind.boss() ? 14 : 45 * (1 + p.build.stat(Stat.FREEZE_TIME))) * share);
        p.fx.froze(m); // hook: Effects
        if (run.voice(3)) Cue.FROZE.on(m);
        run.world().spawnParticle(EnumParticleTypes.SNOWBALL, m.posX, m.posY + m.height / 2, m.posZ, 20, .4, .5, .4, .1);
    }

    private static void thermal(Run run, RunPlayer p, EntityRiftMob m, float hit) {
        if (!p.build.owns("thermal_shock") || !p.fx.mixes(m)) return;
        run.explosion(m.posX, m.posY + 1, m.posZ);
        for (EntityRiftMob o : within(run, m.posX, m.posZ, 2.5 * area(p))) deal(run, p, o, hit * p.build.value("thermal_shock"), Run.N_BURN);
    }

    static void chain(Run run, RunPlayer p, EntityRiftMob from, float damage, int jumps) {
        jumps += Math.round(p.build.stat(Stat.CHAIN_JUMPS));
        damage *= 1 + p.build.stat(Stat.CHAIN_DAMAGE);
        Set<Integer> seen = new HashSet<Integer>();
        seen.add(from.getEntityId());
        EntityRiftMob cur = from;
        boolean again = p.build.owns("arc_reach");
        if (run.voice(3)) Cue.CHAIN.on(from);
        arc(run, p, cur, damage);
        for (int i = 0; i < jumps; i++) {
            EntityRiftMob next = nearestMob(run, cur.posX, cur.posY, cur.posZ, 7 * area(p), seen);
            if (next == null && again) {
                again = false;
                seen.clear();
                seen.add(cur.getEntityId());
                next = nearestMob(run, cur.posX, cur.posY, cur.posZ, 7 * area(p), seen);
            }
            if (next == null) {
                // Nowhere else to go, so it goes to ground where it is, and a system built on lightning still has something to say to a boss.
                // It is not a jump, so it does not grow like one.
                arc(run, p, cur, damage * ALONE);
                continue;
            }
            damage *= 1 + p.build.value("conductor");
            run.beam(cur.posX, cur.posY + cur.height / 2, cur.posZ, next.posX, next.posY + next.height / 2, next.posZ, 0xE9E05B);
            seen.add(next.getEntityId());
            arc(run, p, next, damage);
            if (p.fx.casting) Show.on(run, Fx.DAISY, next).size(1, next.height * .7).ticks(16).send();
            cur = next;
        }
    }

    /** Every stroke of lightning a player causes lands through here. */
    static void arc(Run run, RunPlayer p, EntityRiftMob m, float d) {
        d *= p.fx.arc(m); // hook: Effects
        if (m.chilled()) d *= 1 + p.build.value("superconductor");
        int style = Run.N_CHAIN;
        if (p.build.owns("stormlord")) {
            if (RAND.nextFloat() < p.build.stat(Stat.CRIT_CHANCE)) d *= critMultiplier(p);
            if (RAND.nextFloat() < p.build.value("stormlord")) p.cooldown[RAND.nextInt(2)] = 0;
        }
        deal(run, p, m, d, style);
        Contact.on(p, m, m.posX, m.posY + m.height * .6, m.posZ, .3f, Fx.SKILLS + Ability.CHAIN_LIGHTNING.ordinal(), Fx.FAR | (alive(m) ? 0 : Fx.KILL));
        if (p.build.owns("plasma")) burn(run, p, m, 1, d);
        p.fx.arced(m, d); // hook: Effects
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

        float gold = m.kind.boss() ? 70 : (m.kind.cost * 1.55f + .6f) * (m.elite() ? 3 : 1);
        int orbs = m.kind.boss() ? 14 : m.elite() ? 5 : 1;
        if (f != null) f.fallen = m;
        // What a boss had on it comes out when it comes apart, see Run.felled.
        if (!m.kind.boss()) for (int i = 0; i < orbs; i++) run.world().spawnEntityInWorld(new EntityRiftOrb(run.world(), run, m.posX, m.posY + m.height / 2, m.posZ, gold / orbs, false));
        if (RAND.nextFloat() < (m.elite() ? .5f : .05f))
            run.world().spawnEntityInWorld(new EntityRiftOrb(run.world(), run, m.posX, m.posY + m.height / 2, m.posZ, 2 + run.floor() * .3f, true));

        Effects.died(run, m); // hook: Effects
        if (p == null || !p.present()) return;
        p.kills++;
        p.fx.killed(m); // hook: Effects
        p.charge(m.elite() ? 10 : 2.2f);
        if (p.build.has("soul_jar")) for (int i = 0; i < 2; i++) p.cooldown[i] = Math.max(0, p.cooldown[i] - 10);
        if (p.build.owns("frenzy")) {
            p.frenzy = Math.min(5, p.frenzy + 1);
            p.frenzyTicks = 120;
        }
        if (m.burnStacks > 0 && p.build.owns("combustion")) {
            run.explosion(m.posX, m.posY + .5, m.posZ);
            for (EntityRiftMob o : within(run, m.posX, m.posZ, 3 * area(p))) deal(run, p, o, m.getMaxHealth() * p.build.value("combustion"), Run.N_BURN);
        }
        if ((m.frozenTicks > 0 || m.chillStacks >= 2) && p.build.owns("shatter")) {
            Cue.SHATTER.on(m);
            run.world().spawnParticle(EnumParticleTypes.SNOWBALL, m.posX, m.posY + 1, m.posZ, 50, 1.2, .8, 1.2, .2);
            for (EntityRiftMob o : within(run, m.posX, m.posZ, 3 * area(p))) {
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
        if (p.invuln > 0) {
            if (src instanceof RiftDamage && src.getEntity() != null) p.slipped();
            return true;
        }
        // One thing at a time. Two marks that overlap are still one mistake.
        if (src instanceof RiftDamage && p.mercy > 0) return true;
        if (p.filtered() && src instanceof RiftDamage && ((RiftDamage) src).ranged) return true;
        if (src.getEntity() instanceof EntityPlayerMP) return true;
        if (!(src instanceof RiftDamage) || p.entity().hurtResistantTime > 10) return false;
        if (p.arms.parry(src)) return true;
        if (RAND.nextFloat() < p.build.stat(Stat.DODGE)) {
            run.number(p.entity().posX, p.entity().posY + 2, p.entity().posZ, 0, Run.N_DODGE);
            p.entity().hurtResistantTime = 14;
            p.fx.dodged(); // hook: Effects
            return true;
        }
        return false;
    }

    static float incoming(Run run, RunPlayer p, DamageSource src, float amount) {
        EntityPlayerMP e = p.entity();
        amount *= (1 - p.build.stat(Stat.ARMOR)) * p.arms.softened(src);
        // Bosses knock people into the bronze. It should cost them, not finish them.
        if (src == DamageSource.lava) amount *= .3f;
        // Whoever has to stand in it to land a blow gets a little more out of having done so.
        if (p.arms.landing()) amount *= .75f;
        if (src instanceof RiftDamage && src.getEntity() != null) p.hurtBy(src.getEntity());
        amount = p.fx.incoming(src, amount); // hook: Effects
        if (src instanceof RiftDamage) amount = Math.min(amount, e.getMaxHealth() * Scaling.WORST_BLOW);
        run.number(e.posX, e.posY + 1.8, e.posZ, amount, Run.N_HURT);
        p.blame = blame(src);
        p.blameFor = amount;
        p.mask = 0;
        p.charge(1.5f);
        if (p.build.owns("retaliate") && amount >= 1) {
            double r = 3.5 * area(p);
            run.shockwave(e.posX, e.posZ, r);
            float d = p.build.value("retaliate") * might(p);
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
            if (thorns > 0) p.fx.pricked(m, deal(run, p, m, thorns * might(p), Run.N_NORMAL)); // hook: Effects
            if (p.build.owns("obsidian_skin")) burn(run, p, m, 2, amount);
        }
        return amount;
    }

    /** What to call whatever that was, on the screen that says what killed you. */
    private static String blame(DamageSource src) {
        if (src.getEntity() instanceof EntityRiftMob) return src.getEntity().getName();
        if (src instanceof RiftDamage) return ((RiftDamage) src).what == null ? "a stray shot" : ((RiftDamage) src).what;
        return src == DamageSource.lava ? "the lava" : src.isFireDamage() ? "the fire" : "the city";
    }

    private static void again(Run run, RunPlayer p, int color) {
        EntityPlayerMP e = p.entity();
        Show.on(run, Fx.AGAIN, e).color(color).ticks(24).send();
        Show.ground(run, Fx.RING, e.posX, e.posZ).size(4.5, 1).ticks(14).color(color).send();
        run.world().playSoundAtEntity(e, "riftfall:inhale", 1f, 1.25f);
        run.world().playSoundAtEntity(e, "riftfall:grow", .8f, 1.2f);
    }

    /** Lethal damage. Tries every way out before giving up; returns true if the player is still on their feet. */
    static boolean cheatDeath(Run run, RunPlayer p) {
        EntityPlayerMP e = p.entity();
        if (p.build.owns("undying_rage") && !p.undyingUsed) {
            p.undyingUsed = true;
            p.undying = Math.round(p.build.value("undying_rage") * 20);
            e.setHealth(1);
            again(run, p, 0xC23B3B);
            run.title(p, Boons.get("undying_rage").name, "", 0xC23B3B);
            return true;
        }
        if (p.build.owns("phoenix_down") && !p.phoenixUsed) {
            p.phoenixUsed = true;
            p.getUp(p.build.value("phoenix_down"));
            // Not an explosion like any other: this one has somebody standing in the middle of it, who would see nothing else.
            Cue.BLAST.at(run.world(), e.posX, e.posY + 1, e.posZ);
            Show.ground(run, Fx.RING, e.posX, e.posZ).size(6, 1.4).ticks(18).color(0xF0A030).send();
            Show.at(run, Fx.BURST, e.posX, e.posY + .2, e.posZ).size(.5, 0).color(0xF0A030).ticks(20).send();
            for (EntityRiftMob m : within(run, e.posX, e.posZ, 6)) {
                deal(run, p, m, power(p) * 4, Run.N_BURN);
                burn(run, p, m, 5, 0);
            }
            again(run, p, 0xE8743B);
            run.title(p, Boons.get("phoenix_down").name, "", 0xE8743B);
            return true;
        }
        if (p.build.has("phylactery")) {
            p.build.removeRelic("phylactery");
            p.changed();
            p.getUp(1);
            again(run, p, 0xF0CF8A);
            run.title(p, Relics.get("phylactery").name, "You got the message. There are no others.", 0xF0CF8A);
            return true;
        }
        if (p.revives > 0) {
            p.revives--;
            p.getUp(.5f);
            again(run, p, 0x8FC2AE);
            run.title(p, "Spare Bulb", p.revives == 0 ? "You are up again. That was your only spare." : "You are up again. " + p.revives + " left.", 0x8FC2AE);
            return true;
        }
        return false;
    }

    static {
        // Fail at startup, not mid-run, if an id used by name above is misspelled.
        for (String id : new String[]{"fever_pitch", "brittle", "last_stand", "avalanche", "vitality", "overload", "aftershock", "echoes", "colossus", "glacier", "pyre_heart",
                "blood_moon", "event_horizon", "cold_snap", "hemorrhage", "grave_pact", "boiling_blood", "wildfire", "thermal_shock", "superconductor", "stormlord",
                "plasma", "rolling_thunder", "frenzy", "combustion", "shatter", "bastion", "retaliate", "obsidian_skin", "undying_rage", "phoenix_down",
                "scorched_earth", "hoarfrost_step", "thunderstep", "null_field", "singularity", "absolute_zero", "glacial_shell",
                "assassinate", "entropy", "leech", "quickened", "kindling", "permafrost", "tailwind", "transfusion", "phase", "reaper", "bramble", "ironhide",
                "crimson_pact", "conductor", "arc_reach", "tenebrae", "night_watch", "struck_rope", "anchorite", "blood_mortar"})
            if (Boons.get(id) == null) throw new IllegalStateException("Unknown boon " + id);
        for (String id : new String[]{"berserk_mask", "opening_gambit", "golden_idol", "soul_jar", "phylactery", "vampire_fang", "adrenal_gland", "second_heart",
                "storm_bottle", "mirror_shard", "momentum_core", "twin_souls", "time_shard", "merchants_seal", "whetstone", "old_boots", "rabbit_foot", "hearty_stew",
                "hunters_lens", "spiked_collar", "sand_glass", "bandage", "field_rations", "giant_slayer", "war_drum"})
            if (Relics.get(id) == null) throw new IllegalStateException("Unknown relic " + id);
    }
}
