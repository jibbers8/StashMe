package com.riftfall.run;

import com.riftfall.core.Affix;
import com.riftfall.core.Build;
import com.riftfall.core.Shape;
import com.riftfall.core.Stat;
import com.riftfall.core.Status;
import com.riftfall.entity.EntityRiftMob;
import com.riftfall.entity.MobKind;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumParticleTypes;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * What one player's boons and relics do beyond adding to a stat. Combat, Abilities, RunPlayer, Run and Fight each call
 * in here from one marked line at the moment something happens; the counters all of this needs live here too.
 */
final class Effects {
    private static final int RINGING = 40, BOOTS = 40, HEXED = 120, BALANCED = 6, HORIZON = 6, STEW = 15, LINGER = 20, JOLT = 20;

    private final RunPlayer p;
    private final Run run;
    private int ringing, ringingTicks, balance, boots;
    private boolean ice, sheet;
    /** When a Hexed enemy last sent out lightning. */
    private int horizon = -HORIZON;
    /** How long planted feet, and settled ones, still count. */
    private int planted, settled;
    /** Health got back that has not struck anybody yet, and when it last did. */
    private float jolt;
    private int jolted;
    /** Burns and Chills put on each enemy that had the other, since they last went off. */
    private final Map<Integer, Integer> mixed = new HashMap<Integer, Integer>();
    /** Set while the last blow of a combo lands. */
    boolean finishing;
    /** Set while a skill throws lightning, which otherwise looks the same as any other. */
    boolean casting;

    Effects(RunPlayer p) {
        this.p = p;
        run = p.run;
    }

    // ---- dealing damage

    /** Added to the other damage bonuses. */
    float bonus(EntityRiftMob m) {
        float b = 0;
        if (p.build.owns("brittle")) b += p.build.value("brittle") * (m.frozenTicks > 0 ? 8 : Math.min(5, m.chillStacks));
        if (p.build.owns("last_stand")) b += p.build.value("last_stand") * (1 - p.healthFraction());
        if (p.build.owns("avalanche")) b += p.build.value("avalanche") * p.build.stat(Stat.ARMOR);
        if (p.build.owns("vitality")) b += .01f * (int) Math.max(0, (p.build.maxHealth() - Build.BASE_HEALTH) / 2);
        if (planted > 0) b += p.build.second("bastion");
        return b;
    }

    /** Multiplies one weapon hit, before crits. */
    float strike() {
        return p.build.owns("cold_snap") && p.hitCount % 9 == 0 ? 1 + p.build.value("cold_snap") : 1;
    }

    boolean sureCrit(EntityRiftMob m) {
        return m.frozenTicks > 0 && p.build.owns("night_watch");
    }

    float critChance(EntityRiftMob m) {
        float c = 0;
        if (m.hexTicks > 0) c += p.build.value("assassinate");
        if (p.build.has("hunters_lens") && p.entity().getDistanceToEntity(m) > 6) c += .12f;
        return c;
    }

    /** What On the Balance has saved up. Asking for it spends it. */
    float spendBalance() {
        float b = balance * p.build.value("entropy");
        balance = 0;
        return b;
    }

    float lifesteal(EntityRiftMob m) {
        return p.build.stat(Stat.LIFESTEAL) + (m.bleedStacks > 0 ? p.build.value("leech") : 0);
    }

    /** The most one hit can give back. It grows with the body it has to mend, or there would be no point in being struck late on. */
    float lifestealLimit() {
        return (1 + .02f * p.entity().getMaxHealth()) * (p.build.has("vampire_fang") ? 2 : 1);
    }

    void weaponHit(EntityRiftMob m, boolean crit, float proc) {
        if (p.build.owns("quickened")) {
            ringing = Math.min(ringing + 1, (int) Math.ceil(p.build.value("quickened") / .03f));
            ringingTicks = RINGING;
        }
        if (!crit && p.build.owns("entropy")) balance = Math.min(BALANCED, balance + 1);
        if (finishing && acts(Affix.INFECTIOUS)) m.hexTicks = Math.max(m.hexTicks, HEXED);
        if ((p.build.owns("cold_snap") || acts(Affix.REFRIGERATED)) && p.hitCount % 9 == 0)
            // Quick hands get to nine sooner, so they freeze for less, or nothing they hit would ever thaw.
            Combat.freeze(run, p, m, Math.min(1, proc));
    }

    /** Weapon and skill hits alike, before the hit's own status effects. */
    void onHit(EntityRiftMob m, boolean crit) {
        if (!crit || m.burnStacks <= 0 || m.getHealth() <= 0 || !p.build.owns("fever_pitch")) return;
        // Every tick that was still to come, all at once.
        float left = burnDamage(m) * Math.max(1, m.burnTicks / 10) * (1 + p.build.value("fever_pitch"));
        m.burnStacks /= 2;
        if (m.burnStacks == 0) m.burnTicks = 0;
        run.world().spawnParticle(EnumParticleTypes.LAVA, m.posX, m.posY + m.height * .6, m.posZ, 12, .3, .4, .3, 0);
        run.world().playSoundAtEntity(m, "random.fizz", .7f, 1.3f);
        burned(Combat.deal(run, p, m, left, Run.N_BURN));
    }

    private boolean acts(Affix a) {
        return p.build.weapon().acts(a);
    }

    /** Whether a hit on a Hexed enemy may send out lightning again. Asking for it uses it. */
    boolean horizon() {
        if (run.time - horizon < HORIZON) return false;
        horizon = run.time;
        return true;
    }

    /** Whether hot and cold meeting on this enemy go off: the first time, and every fifth after that. */
    boolean mixes(EntityRiftMob m) {
        Integer n = mixed.get(m.getEntityId());
        mixed.put(m.getEntityId(), n == null ? 1 : n + 1);
        return n == null || n % 5 == 0;
    }

    void executed() {
        if (p.build.owns("reaper")) p.gold += 2;
    }

    // ---- status effects

    int burnCap() {
        return 8 + Math.round(p.build.second("kindling"));
    }

    /** One tick of the Burn on this enemy. */
    float burnDamage(EntityRiftMob m) {
        float d = Combat.power(p) * .055f * m.burnStacks * (1 + p.build.stat(Stat.BURN_DAMAGE));
        return m.hexTicks > 0 && p.build.owns("tenebrae") ? d * (1 + p.build.value("tenebrae")) : d;
    }

    void burned(float dealt) {
        if (p.build.owns("boiling_blood")) p.heal(dealt * p.build.value("boiling_blood"), true);
    }

    /** True while a Burn should not run down. */
    boolean holdsBurn(EntityRiftMob m) {
        return m.hexTicks > 0 && p.build.owns("tenebrae");
    }

    void froze(EntityRiftMob m) {
        if (p.build.owns("night_watch")) m.hexTicks = Math.max(m.hexTicks, HEXED);
        if (p.build.owns("permafrost") && !m.kind.boss()) {
            // One short of freezing again, whatever the level.
            m.chillStacks = Math.min(4, Math.round(p.build.second("permafrost")));
            m.chillTicks = m.frozenTicks + 100;
        }
    }

    /** Multiplies lightning about to land, however it was thrown. */
    float arc(EntityRiftMob m) {
        return 1 + p.build.value("plasma") * m.burnStacks;
    }

    void arced(EntityRiftMob m, float d) {
        if (casting && p.build.owns("pyre_heart")) Combat.burn(run, p, m, Math.round(p.build.value("pyre_heart")), d);
    }

    // ---- kills

    /** For everybody, whoever struck the blow. */
    static void died(Run run, EntityRiftMob m) {
        if (!m.champion && !m.kind.boss()) return;
        for (RunPlayer p : run.present())
            if (p.build.has("hearty_stew") && p.stew < STEW) {
                p.stew++;
                p.build.addExtra(Stat.MAX_HEALTH, 1);
                p.changed();
            }
    }

    void killed(final EntityRiftMob m) {
        if (p.build.has("old_boots")) boots = BOOTS;
        if (m.bleedStacks > 0 && p.build.owns("hemorrhage")) {
            run.world().spawnParticle(EnumParticleTypes.REDSTONE, m.posX, m.posY + m.height / 2, m.posZ, 40, 1d, .6, 1d, 0d);
            for (EntityRiftMob o : Combat.within(run, m.posX, m.posZ, p.build.value("hemorrhage") * Combat.area(p)))
                for (int i = 0; i < m.bleedStacks; i++) Combat.bleed(run, p, o);
        }
        if (acts(Affix.LIVE) && m.kind != MobKind.ANCHOR) next(m, 4, 1, false);
        if (p.build.owns("struck_rope") && m.kind != MobKind.ANCHOR) next(m, 4, p.build.value("struck_rope"), true);
    }

    /** A bolt on whoever stands nearest to the dead, a beat later, so that a run of kills is seen to jump from one to the next. */
    private void next(final EntityRiftMob m, int beat, final float share, final boolean bleeds) {
        run.later(beat, new Runnable() {
            @Override
            public void run() {
                if (!p.standing()) return;
                EntityRiftMob next = Combat.nearestMob(run, m.posX, m.posY, m.posZ, 24, Collections.<Integer>emptySet());
                if (next == null) return;
                run.bolt(next.posX, next.posZ);
                if (bleeds) Combat.bleed(run, p, next);
                Combat.arc(run, p, next, Combat.power(p) * share);
            }
        });
    }

    // ---- being hit

    void dodged() {
        if (p.build.owns("phase")) p.sureCrit = true;
        if (p.build.has("rabbit_foot")) p.heal(2, false);
    }

    /** After armor. Returns what gets through. */
    float incoming(DamageSource src, float amount) {
        EntityPlayerMP e = p.entity();
        if (planted > 0) amount *= 1 - p.build.value("bastion");
        if (src.getEntity() instanceof EntityRiftMob) {
            EntityRiftMob m = (EntityRiftMob) src.getEntity();
            if ((m.elite() || m.kind.boss()) && p.build.has("giant_slayer")) amount *= .85f;
            if (m.burnStacks > 0 && p.build.owns("obsidian_skin")) amount *= .8f;
            if (ice && e.getAbsorptionAmount() > 0) Combat.chill(run, p, m, 2);
        }
        if (p.build.owns("colossus")) amount = Math.min(amount, e.getMaxHealth() * .15f);
        return amount;
    }

    /** Someone within reach has just been hurt by this player's thorns. */
    void pricked(EntityRiftMob m, float dealt) {
        if (p.build.owns("bramble")) Combat.statuses(run, p, m, dealt, 1);
        if (p.build.has("spiked_collar") && !m.kind.boss() && m.canBePushed()) {
            double dx = m.posX - p.entity().posX, dz = m.posZ - p.entity().posZ, d = Math.max(.1, Math.sqrt(dx * dx + dz * dz));
            m.motionX = dx / d * .9;
            m.motionZ = dz / d * .9;
            m.motionY = .25;
        }
    }

    // ---- acting

    /** A skill or the ultimate has gone off. */
    void cast(int slot) {
        EntityPlayerMP e = p.entity();
        // Practising in an empty room is free.
        if (p.build.owns("crimson_pact") && run.fight() != null) {
            e.setHealth(Math.max(1, e.getHealth() * .92f));
            run.world().spawnParticle(EnumParticleTypes.REDSTONE, e.posX, e.posY + 1, e.posZ, 16, .4, .6, .4, 0);
        }
        if (slot == 2 && p.build.has("war_drum")) p.healPercent(.15f);
    }

    /** dx and dz are the direction, x and z where it started. */
    void dashed(final double x, final double z, double dx, double dz) {
        if (p.build.has("sand_glass")) for (int i = 0; i < 2; i++) p.cooldown[i] = Math.max(0, p.cooldown[i] - 10);
        if (acts(Affix.PUNCTUAL)) p.sureCrit = true;
        if (!p.build.owns("scorched_earth")) return;
        final Shape trail = Shape.line(x, z, (float) Math.toDegrees(Math.atan2(-dx, dz)), 6, 1.6 * Combat.area(p));
        final float each = p.build.value("scorched_earth") * Combat.might(p) / 2;
        final double ux = dx, uz = dz;
        run.zone(new Run.Zone(x, z, 6, 60, 10) {
            @Override
            void pulse() {
                if (!p.present()) return;
                for (int i = 0; i < 6; i++) {
                    double fx = x + ux * i, fz = z + uz * i;
                    run.world().spawnParticle(EnumParticleTypes.FLAME, fx, run.floorY(fx, fz) + .15, fz, 5, .5, .05, .5, .01);
                }
                for (EntityRiftMob m : Combat.mobs(run)) if (trail.contains(m.posX, m.posZ)) Combat.deal(run, p, m, each, Run.N_BURN);
            }
        });
    }

    int dashCooldown() {
        return Math.round(RunPlayer.DASH_COOLDOWN / (1 + p.build.second("tailwind")));
    }

    float speed() {
        return boots > 0 ? .2f : 0;
    }

    float attackSpeed() {
        return ringing == 0 ? 0 : Math.min(p.build.value("quickened"), ringing * .03f);
    }

    /** Healing there was no room for. */
    void overflow(float amount) {
        if (amount > 0 && p.build.owns("blood_mortar")) p.addShield(amount, p.entity().getMaxHealth() * p.build.value("blood_mortar"));
    }

    /** For the Electrician with nobody to pass it on to. */
    void mended(float amount) {
        jolt += amount;
    }

    private void discharge() {
        if (jolt < .5f || run.time - jolted < JOLT) return;
        EntityPlayerMP e = p.entity();
        EntityRiftMob m = Combat.nearestMob(run, e.posX, e.posY, e.posZ, 12, Collections.<Integer>emptySet());
        if (m == null) return;
        run.beam(e.posX, e.posY + 1.1, e.posZ, m.posX, m.posY + m.height / 2, m.posZ, 0xE9E05B);
        run.world().playSoundAtEntity(m, "fireworks.blast", .6f, 1.9f);
        Combat.arc(run, p, m, jolt * .5f * Combat.might(p));
        jolt = 0;
        jolted = run.time;
    }

    // ---- time

    void fightStarted() {
        sheet = false;
        mixed.clear();
        jolt = 0;
        // Every fight is met on the same footing, so there is nothing to be gained by waiting about between them.
        p.cooldown[0] = p.cooldown[1] = 0;
        dropShield();
        ice = p.build.owns("glacial_shell");
        if (ice) p.addShield(p.build.value("glacial_shell"), p.build.value("glacial_shell"));
    }

    /** A shield is for the fight it was put up in, unless it is made of healing. */
    private void dropShield() {
        EntityPlayerMP e = p.entity();
        float keep = p.build.owns("blood_mortar") ? e.getMaxHealth() * p.build.value("blood_mortar") : 0;
        if (e.getAbsorptionAmount() > keep) e.setAbsorptionAmount(keep);
    }

    /** The share of max health this room gives back. */
    float roomHeal() {
        return p.build.stat(Stat.ROOM_HEAL) + (p.healthFraction() < .5f ? p.build.value("transfusion") : 0);
    }

    void roomCleared() {
        dropShield();
        if (p.build.has("field_rations")) run.gold(p, 5);
        if (p.build.has("whetstone")) {
            p.build.addExtra(Stat.DAMAGE, .01f);
            p.changed();
        }
    }

    void tick() {
        if (ringingTicks > 0 && --ringingTicks == 0) ringing = 0;
        if (boots > 0) boots--;
        planted = p.stillTicks >= 10 ? LINGER : Math.max(0, planted - 1);
        settled = p.stillTicks >= 20 ? LINGER : Math.max(0, settled - 1);
        if (ice && p.entity().getAbsorptionAmount() <= 0) ice = false;
        if (p.downed || run.fight() == null) return;
        discharge();
        if (!sheet && p.healthFraction() < .3f && p.build.has("bandage")) {
            sheet = true;
            p.heal(5, false);
        }
        if (settled > 0 && run.time % 10 == 0 && p.build.owns("anchorite")) {
            EntityPlayerMP e = p.entity();
            for (EntityRiftMob m : Combat.within(run, e.posX, e.posZ, p.build.value("anchorite"))) m.hexTicks = Math.max(m.hexTicks, 12);
        }
    }

    // ---- for the HUD

    /** Four numbers for each thing on the player: which Status, ticks left, ticks it started with, and a count. */
    int[] statuses() {
        int[] out = new int[Status.values().length * 4];
        int n = 0;
        n = put(out, n, Status.UNDYING, p.undying, Math.round(p.build.value("undying_rage") * 20), 0);
        n = put(out, n, Status.RAGE, p.rage, 140, 0);
        n = put(out, n, Status.VEIL, p.veil, 80, 0);
        n = put(out, n, Status.POISED, p.sureCrit ? 1 : 0, 0, 0);
        n = put(out, n, Status.SALLY, p.momentum ? 1 : 0, 0, 0);
        if (p.build.owns("bastion")) n = put(out, n, Status.STAND, planted > 0 ? 1 : 0, 0, 0);
        n = put(out, n, Status.FRENZY, p.frenzyTicks, 120, p.frenzy);
        n = put(out, n, Status.RINGING, ringingTicks, RINGING, ringing);
        n = put(out, n, Status.PEAL, p.mask, 0, p.mask);
        n = put(out, n, Status.BALANCE, balance, 0, balance);
        if (p.build.owns("cold_snap")) n = put(out, n, Status.TELLERS, 1, 0, p.hitCount % 9);
        n = put(out, n, Status.BOOTS, boots, BOOTS, 0);
        return java.util.Arrays.copyOf(out, n);
    }

    private static int put(int[] out, int n, Status s, int left, int of, int count) {
        if (left <= 0) return n;
        out[n] = s.ordinal();
        out[n + 1] = of == 0 ? 0 : left;
        out[n + 2] = of;
        out[n + 3] = count;
        return n + 4;
    }
}
