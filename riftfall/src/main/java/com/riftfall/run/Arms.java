package com.riftfall.run;

import com.riftfall.core.Ability;
import com.riftfall.core.Blow;
import com.riftfall.core.Cadence;
import com.riftfall.core.Fx;
import com.riftfall.core.PlayerClass;
import com.riftfall.core.Shape;
import com.riftfall.core.Stat;
import com.riftfall.core.Weapon;
import com.riftfall.core.WeaponType;
import com.riftfall.entity.EntityRiftBolt;
import com.riftfall.entity.EntityRiftMob;
import com.riftfall.entity.RiftDamage;
import com.riftfall.item.ItemRiftWeapon;
import com.riftfall.net.Net;

import net.minecraft.entity.Entity;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * What one player is doing with their weapon. The client only says which buttons are down; when blows start, when they
 * land and what they touch are all worked out here.
 */
public final class Arms {
    /** Moves in a SWING message past the chain itself: the second action begun, let go, and dropped. */
    public static final int SECOND = 100, LET_GO = 101, DROP = 102;
    static final float TRUE_BONUS = 1.2f;
    private static final int MAX_STARS = 5, MAX_HUM = 5, PARRY = 7, SWEET = 7, HUM_LIFE = 160;
    /** How far past its reach a blow still counts, to forgive a target seen a moment late. */
    private static final double GRACE = .3;

    private final RunPlayer p;
    private final Cadence beat = new Cadence();
    private WeaponType type;

    private boolean secondHeld;
    /** Presses of the second button are remembered this long. */
    private int secondWanted;
    /** Ticks into the second action, or -1. For the held ones it counts from letting go. */
    private int second = -1;
    /** Ticks a held second action has been held, or 0. */
    private int holding;
    private int cooldown, cooldownMax = 1;
    private float lifted;

    private int riposte;
    /** Blows that found somebody, for the Verger. */
    private int struck;
    private EntityRiftBolt thrown;
    private float heat;
    private int cold, gutter;
    private int stars, loosing, volley;
    private float ramp;
    private int beamTarget = -1;
    private boolean beam;
    private double beamX, beamY, beamZ;
    private int dart;
    private final Set<Integer> darted = new HashSet<Integer>();
    /** Live insulator: enemies left charged, as {blows stored, tick it fades}. */
    private final Map<Integer, int[]> hums = new HashMap<Integer, int[]>();

    private int sentAt;
    private int sentHash;

    Arms(RunPlayer p) {
        this.p = p;
    }

    // ---- input

    void input(NBTTagCompound t) {
        boolean on = t.getBoolean("on");
        if (t.getInteger("b") == 0) {
            if (on) beat.press();
            else beat.release();
        } else {
            secondHeld = on;
            if (on) secondWanted = 5;
        }
    }

    /** A plain attack click from somewhere other than our own client code counts as one press. */
    void tap() {
        beat.press();
        beat.release();
    }

    void reset() {
        beat.reset();
        secondHeld = false;
        secondWanted = holding = dart = loosing = stars = 0;
        second = -1;
        beam = false;
        beamTarget = -1;
        hums.clear();
    }

    // ---- questions from the rest of the run

    /** Share of walking speed lost to whatever the hands are doing. */
    double slow() {
        if (type == null || holding == 0) return beam ? .25 : 0;
        return type == WeaponType.OATHBLADE ? .4 : type == WeaponType.GRAVEHAMMER ? .45 : .2;
    }

    /** Whether whatever was thrown still has somebody to come back to. */
    public boolean wielded() {
        return p.standing() && thrown != null;
    }

    private boolean guarding(DamageSource src) {
        if (holding == 0 || type != WeaponType.OATHBLADE || !(src instanceof RiftDamage)) return false;
        Entity from = src.getEntity();
        return from != null && ahead(from);
    }

    private boolean ahead(Entity from) {
        EntityPlayerMP e = p.entity();
        double dx = from.posX - e.posX, dz = from.posZ - e.posZ, d = Math.sqrt(dx * dx + dz * dz), r = Math.toRadians(e.rotationYaw);
        return d < .3 || (dx * -Math.sin(r) + dz * Math.cos(r)) / d > .2;
    }

    /** True if the blow was caught on the raised blade and never arrives. */
    boolean parry(DamageSource src) {
        if (holding > PARRY || !guarding(src)) return false;
        Entity from = src.getEntity();
        if (!(from instanceof EntityRiftMob)) return false;
        EntityRiftMob m = (EntityRiftMob) from;
        ringParry();
        if (!((RiftDamage) src).ranged) {
            if (!m.kind.boss()) m.stunTicks = Math.max(m.stunTicks, 34);
            Combat.deal(p.run, p, m, weapon().damage() * .8f, Run.N_NORMAL);
        }
        return true;
    }

    /** A shot caught the same way goes back where it came from. */
    public boolean turns(EntityRiftBolt b) {
        if (holding == 0 || holding > PARRY || type != WeaponType.OATHBLADE || !ahead(b)) return false;
        ringParry();
        return true;
    }

    private void ringParry() {
        EntityPlayerMP e = p.entity();
        riposte = 50;
        // Raised steel stays ready for a flurry, so one good read is not punished by the next arrow.
        holding = 1;
        e.hurtResistantTime = Math.max(e.hurtResistantTime, 8);
        double r = Math.toRadians(e.rotationYaw);
        Show.at(p.run, Fx.BURST, e.posX - Math.sin(r) * .8, e.posY + 1.3, e.posZ + Math.cos(r) * .8).size(.35, 0).color(0x8CF0A8).ticks(16).send();
        Show.ground(p.run, Fx.RING, e.posX, e.posZ).size(2.6, .35).ticks(9).color(0x5FE08A).send();
        p.run.world().playSoundAtEntity(e, "riftfall:parry", 1f, 1f);
        Show.on(p.run, Fx.GUARD, e).size(1, 0).facing(e.rotationYaw, 0).send();
        p.charge(4);
    }

    float softened(DamageSource src) {
        if (!guarding(src)) return 1;
        braced = p.run.time + 2;
        // Before the game gets round to pushing them, see RunPlayer.
        p.brace();
        Show.on(p.run, Fx.GUARD, p.entity()).facing(p.entity().rotationYaw, 0).send();
        return .35f;
    }

    private int braced = -1;

    /** Set against something that has just hit the blade. */
    boolean braced() {
        return braced >= p.run.time;
    }

    /** In the middle of landing a blow by hand, give or take three ticks. */
    boolean landing() {
        return type != null && type.kind == WeaponType.Kind.MELEE && beat.now != null && Math.abs(beat.elapsed() - beat.hit) <= 3;
    }

    /** Skills that take over the hands. */
    private boolean seized() {
        return p.whirlwind > 0;
    }

    // ---- every tick

    void tick() {
        EntityPlayerMP e = p.entity();
        WeaponType now = weapon().type;
        if (now != type) {
            reset();
            type = now;
            heat = 0;
            gutter = cooldown = 0;
            riposte = 0;
            thrown = null;
        }
        beat.set(type);
        ItemStack s = e.getHeldItem();
        if (p.downed || s == null || !(s.getItem() instanceof ItemRiftWeapon) || ((ItemRiftWeapon) s.getItem()).type != type) {
            if (holding > 0 || beat.now != null || beam || stars > 0) {
                reset();
                swing(DROP, 1, 1, false);
            }
            sync();
            return;
        }
        if (cooldown > 0) cooldown--;
        if (riposte > 0) riposte--;
        if (secondWanted > 0 && !secondHeld) secondWanted--;
        cool();
        if (thrown != null && (thrown.isDead || thrown.worldObj != e.worldObj)) caught();

        secondTick();
        boolean busy = seized() || holding > 0 || second >= 0 || thrown != null || gutter > 0 || loosing > 0 || stars >= MAX_STARS || dart > 0;
        if (busy) beat.forget();
        int ev = beat.tick(p.attackSpeed(), !busy);
        if ((ev & Cadence.STARTED) != 0) swing(beat.step, beat.length, beat.hit, beat.rang);
        if ((ev & Cadence.LANDED) != 0) land(beat.now, beat.rang);
        if (type == WeaponType.STARWAND) wand();
        if (type == WeaponType.VOID_REPEATER && beam && beat.now == null) {
            beam = false;
            beamTarget = -1;
            ramp = 0;
        }
        if (dart > 0) darting();
        fadeHums();
        sync();
    }

    private Weapon weapon() {
        return p.build.weapon();
    }

    private void cool() {
        cold++;
        if (gutter > 0 && --gutter == 0) sound("riftfall:kindle", 1f);
        if (heat > 0 && cold > 14) heat = Math.max(0, heat - .02f);
    }

    // ---- blows

    private void land(Blow b, boolean rang) {
        switch (b.form) {
            case SHOT: candle(); return;
            case BEAT: hum(); return;
            case STAR:
                stars = Math.min(MAX_STARS, stars + 1);
                sound("riftfall:star", .8f + stars * .12f);
                return;
            default:
        }
        EntityPlayerMP e = p.entity();
        Run run = p.run;
        float amount = weapon().damage() * b.power * (rang ? TRUE_BONUS : 1);
        if (riposte > 0) {
            riposte = 0;
            amount *= 1.6f;
        }
        List<EntityRiftMob> hit = struck(b);
        double r = Math.toRadians(e.rotationYaw), fx = -Math.sin(r), fz = Math.cos(r);
        boolean slam = b.form == Blow.Form.SLAM;
        double cx = slam ? e.posX + fx * b.reach : e.posX, cz = slam ? e.posZ + fz * b.reach : e.posZ;
        if (slam) {
            Show.ground(run, Fx.CRACK, cx, cz).size(b.width * Combat.area(p), 0).ticks(50).send();
            Show.ground(run, Fx.RING, cx, cz).size(b.width * Combat.area(p) + .4, .5).ticks(8).color(0xB39B74).send();
            run.world().playSoundEffect(cx, e.posY, cz, "riftfall:slam", 1f, b.power > 1.2f ? .8f : 1f);
        }
        int n = 0;
        p.fx.finishing = type.chain.length > 1 && b == type.chain[type.chain.length - 1]; // hook: Effects
        for (EntityRiftMob m : hit) {
            float d = amount;
            if (type == WeaponType.WORLDSPLITTER && n > 0) d *= .75f;
            if (type == WeaponType.SOUL_SCYTHE) d *= Combat.flat(m, e.posX, e.posZ) - m.width / 2 > 2.3 ? 1.4f : 1;
            int went = Combat.weaponHit(run, p, m, d, type.proc()) | (rang ? Fx.TRUE : 0);
            n++;
            Contact.on(p, m, b.weight, type.ordinal(), went);
            if (type == WeaponType.STORM_MACE) addHum(m);
            if (type == WeaponType.GRAVEHAMMER && !m.kind.boss()) m.stunTicks = Math.max(m.stunTicks, b.power > 1.2f ? 26 : 14);
            knock(m, m.posX - cx, m.posZ - cz, b.knock, b.lift, fx, fz);
        }
        p.fx.finishing = false; // hook: Effects
        if (!hit.isEmpty() && p.build.cls == PlayerClass.VANGUARD && ++struck % 4 == 0) cleave(hit, amount);
        if (hit.isEmpty() && !slam) wall(b);
    }

    /** Everything a blow touches, nearest first. */
    private List<EntityRiftMob> struck(Blow b) {
        final EntityPlayerMP e = p.entity();
        List<EntityRiftMob> out = new ArrayList<EntityRiftMob>();
        double area = Combat.area(p);
        // Looking up or down tilts a blow, which is what reaches things on steps or in the air.
        double tilt = -Math.sin(Math.toRadians(e.rotationPitch)) * 2.2;
        for (EntityRiftMob m : Combat.mobs(p.run)) {
            double dy = m.posY - e.posY;
            if (dy > 2.6 + Math.max(0, tilt) || dy + m.height < -.8 + Math.min(0, tilt)) continue;
            if (!b.touches(m.posX - e.posX, m.posZ - e.posZ, m.width / 2 + GRACE, e.rotationYaw, area)) continue;
            if (Combat.flat(m, e.posX, e.posZ) > 1.5 && !e.canEntityBeSeen(m)) continue;
            out.add(m);
        }
        Collections.sort(out, new Comparator<EntityRiftMob>() {
            @Override
            public int compare(EntityRiftMob a, EntityRiftMob b) {
                return Double.compare(a.getDistanceSqToEntity(e), b.getDistanceSqToEntity(e));
            }
        });
        return out;
    }

    /** The Verger's passive: every fourth hit carries on through whoever else is in front. */
    private void cleave(List<EntityRiftMob> already, float amount) {
        EntityPlayerMP e = p.entity();
        Shape arc = Shape.cone(e.posX, e.posZ, e.rotationYaw, 4.5 * Combat.area(p), 60);
        for (EntityRiftMob m : Combat.mobs(p.run))
            if (!already.contains(m) && arc.contains(m.posX, m.posZ)) Combat.deal(p.run, p, m, amount * (1 + p.build.stat(Stat.DAMAGE)), Run.N_NORMAL);
        double r = Math.toRadians(e.rotationYaw);
        Show.at(p.run, Fx.CUT, e.posX - Math.sin(r) * 2.6, e.posY + .8, e.posZ + Math.cos(r) * 2.6).size(4.6, 6).facing(e.rotationYaw, 0).ticks(9).color(0x8CF0A8).send();
    }

    static void knock(EntityRiftMob m, double dx, double dz, double strength, double lift, double fx, double fz) {
        if (m.kind.boss() || !m.canBePushed()) return;
        strength *= 1 - m.getEntityAttribute(SharedMonsterAttributes.knockbackResistance).getAttributeValue();
        double d = Math.sqrt(dx * dx + dz * dz);
        if (d < .2) {
            dx = fx;
            dz = fz;
            d = 1;
        }
        m.motionX += dx / d * strength;
        m.motionZ += dz / d * strength;
        if (lift > 0 && strength > 0) m.motionY = Math.max(m.motionY, lift);
        m.isAirBorne = true;
    }

    /** Missing everybody and meeting a wall. Also how a bricked-up door is found. */
    private void wall(Blow b) {
        EntityPlayerMP e = p.entity();
        Vec3 from = new Vec3(e.posX, e.posY + e.getEyeHeight(), e.posZ), l = e.getLookVec();
        double reach = Math.max(4.5, b.reach);
        MovingObjectPosition h = p.run.world().rayTraceBlocks(from, from.addVector(l.xCoord * reach, l.yCoord * reach, l.zCoord * reach), false, true, false);
        if (h == null) return;
        if (h.hitVec.distanceTo(from) < Math.min(3.2, b.reach)) Contact.send(p, h.hitVec.xCoord, h.hitVec.yCoord, h.hitVec.zCoord, b.weight * .5f, -1, 0);
        p.run.breakHidden(e, h.getBlockPos());
    }

    // ---- candle, hum and stars

    private void candle() {
        cold = 0;
        float d = weapon().damage() * (1 + .6f * heat);
        EntityRiftBolt b = Abilities.shoot(p.run, p, EntityRiftBolt.Style.CINDER, 1.25 + .35 * heat, 0, d, false);
        b.splash = 1.6 + .8 * heat;
        b.bulk = 1 + heat;
        sound("riftfall:flame", 1.3f - .4f * heat);
        heat += .1f;
        if (heat < 1) return;
        heat = 0;
        gutter = Math.max(24, Math.round(55 / (1 + Math.max(0, p.attackSpeed()))));
        beat.cut();
        sound("riftfall:snuff", .8f);
        EntityPlayerMP e = p.entity();
        Vec3 l = e.getLookVec();
        Show.at(p.run, Fx.SMOKE, e.posX + l.xCoord, e.posY + 1.7 + l.yCoord, e.posZ + l.zCoord).size(.6, 0).ticks(24).send();
    }

    private void hum() {
        Run run = p.run;
        EntityPlayerMP e = p.entity();
        double reach = beat.now.reach;
        EntityRiftMob t = null;
        // Once it has hold of something it takes more than a twitch to lose it.
        for (EntityRiftMob m : Combat.mobs(run))
            if (m.getEntityId() == beamTarget && e.getDistanceToEntity(m) < reach + 2 && Abilities.aim(e, m) > .92 && e.canEntityBeSeen(m)) t = m;
        if (t == null) t = Abilities.lookTarget(run, e, reach);
        beam = true;
        if (t == null) {
            beamTarget = -1;
            ramp = Math.max(0, ramp - .2f);
            Vec3 from = new Vec3(e.posX, e.posY + e.getEyeHeight(), e.posZ), l = e.getLookVec(), to = from.addVector(l.xCoord * reach, l.yCoord * reach, l.zCoord * reach);
            MovingObjectPosition h = run.world().rayTraceBlocks(from, to, false, true, false);
            if (h != null) to = h.hitVec;
            beamX = to.xCoord;
            beamY = to.yCoord;
            beamZ = to.zCoord;
            return;
        }
        if (t.getEntityId() != beamTarget) ramp *= .35f;
        beamTarget = t.getEntityId();
        beamX = t.posX;
        beamY = t.posY + t.height * .55;
        beamZ = t.posZ;
        int went = Combat.weaponHit(run, p, t, weapon().damage() * (.6f + .55f * ramp), type.proc());
        Contact.on(p, t, .12f + .13f * ramp, type.ordinal(), went | Fx.FAR);
        ramp = Math.min(1, ramp + 1 / 14f);
    }

    private void wand() {
        if (loosing == 0 && stars > 0 && beat.now == null && (stars >= MAX_STARS || !beat.held())) {
            loosing = 1;
            volley = stars;
        }
        if (loosing == 0) return;
        if (loosing++ % 2 == 0 && stars > 0) {
            star(volley >= MAX_STARS ? 1.3f : 1);
            stars--;
        }
        if (stars == 0 && loosing > volley * 2 + 5) loosing = 0;
    }

    /** Where a gathered star hangs, from the feet of whoever lit it: a low arch in front, just above the eyes. */
    public static void starAt(int i, int of, float yaw, double[] out) {
        double r = Math.toRadians(yaw), k = (i - (of - 1) / 2.0) * .42, side = Math.sin(k) * 1.15, ahead = .95 + .25 * Math.cos(k);
        out[0] = -Math.sin(r) * ahead + Math.cos(r) * side;
        out[1] = 1.62 + .12 + .36 * Math.cos(k);
        out[2] = Math.cos(r) * ahead + Math.sin(r) * side;
    }

    /** Each star leaves from where it was hanging. */
    private void star(float mul) {
        EntityPlayerMP e = p.entity();
        EntityRiftBolt b = Abilities.shoot(p.run, p, EntityRiftBolt.Style.STAR, .95, 0, weapon().damage() * mul, false);
        double[] at = new double[3];
        starAt(stars - 1, stars, e.rotationYaw, at);
        b.setPosition(e.posX + at[0], e.posY + at[1], e.posZ + at[2]);
        b.homing = .22;
        EntityRiftMob t = b.seek = Abilities.lookTarget(p.run, e, 22);
        if (t != null) {
            // Off at a slant towards its mark, so that five of them fan out and close in.
            double dx = t.posX - b.posX, dy = t.posY + t.height * .55 - b.posY, dz = t.posZ - b.posZ, d = Math.max(.5, Math.sqrt(dx * dx + dy * dy + dz * dz));
            double wide = Math.min(.35, d * .05), r = Math.toRadians(e.rotationYaw), side = (stars - (volley + 1) / 2.0) * wide;
            b.launch((dx / d + Math.cos(r) * side) * .95, (dy / d + wide * .5) * .95, (dz / d + Math.sin(r) * side) * .95);
        }
        sound("riftfall:star", 1.1f + .1f * stars);
    }

    // ---- the second action

    private void secondTick() {
        if (second >= 0) {
            second++;
            if (second == type.secondHit()) act();
            if (second >= type.secondLength()) second = -1;
            return;
        }
        if (holding > 0) {
            holding++;
            if (!secondHeld && (type != WeaponType.OATHBLADE || holding > 5)) {
                lifted = Math.min(1, holding * (1 + Math.max(0, p.attackSpeed())) / type.fullAt());
                boolean sweet = type == WeaponType.GALEBOW && lifted >= 1 && holding * (1 + Math.max(0, p.attackSpeed())) < type.fullAt() + 1 + SWEET * (1 + Math.max(0, p.attackSpeed()));
                if (sweet) lifted = 2;
                holding = 0;
                second = 0;
                spend();
                swing(LET_GO, type.secondLength(), type.secondHit(), sweet);
            }
            return;
        }
        if (secondWanted == 0 || cooldown > 0 || seized() || dart > 0) return;
        // The axe answers a second call by coming straight home.
        if (thrown != null) {
            thrown.recall();
            secondWanted = 0;
            return;
        }
        if (gutter > 0 || loosing > 0 || beat.now != null && beat.elapsed() < beat.hit) return;
        if (type == WeaponType.CINDER_STAFF && heat < .15f || type == WeaponType.STARWAND && stars == 0) {
            secondWanted = 0;
            return;
        }
        secondWanted = 0;
        beat.cut();
        if (type.secondHolds()) {
            if (!secondHeld && type != WeaponType.OATHBLADE) return;
            holding = 1;
        } else {
            second = 0;
            spend();
        }
        swing(SECOND, type.secondLength(), type.secondHit(), false);
    }

    private void spend() {
        cooldownMax = Math.max(1, Math.round(type.secondCooldown() / (1 + Math.max(0, p.build.stat(Stat.COOLDOWN)))));
        cooldown = type.secondCooldown() == 0 ? 0 : Math.max(cooldownMax, type.secondLength());
    }

    private void act() {
        final Run run = p.run;
        final EntityPlayerMP e = p.entity();
        final double area = Combat.area(p), r = Math.toRadians(e.rotationYaw), fx = -Math.sin(r), fz = Math.cos(r);
        float d = weapon().damage();
        switch (type) {
            case WORLDSPLITTER:
                thrown = Abilities.shoot(run, p, EntityRiftBolt.Style.AXE, 1.15, 0, d * 1.15f, false);
                thrown.pierce = 1000;
                thrown.bulk = (float) Math.min(1.8, area);
                thrown.life = 90;
                sound("riftfall:throw", 1f);
                break;
            case GALEBOW: loose(); break;
            case TWIN_FANGS:
                dart = 7;
                darted.clear();
                p.invuln = Math.max(p.invuln, 7);
                Abilities.push(e, fx, fz, 1.5, .08);
                Show.at(run, Fx.SMOKE, e.posX, e.posY + .9, e.posZ).size(.7, 0).ticks(18).send();
                sound("riftfall:snuff", 1.5f);
                break;
            case CINDER_STAFF: {
                double len = (3.2 + 4 * heat) * area;
                Shape s = Shape.cone(e.posX, e.posZ, e.rotationYaw, len, 30);
                for (EntityRiftMob m : Combat.mobs(run))
                    if ((s.contains(m.posX, m.posZ) || Combat.flat(m, e.posX, e.posZ) < 1.3 + m.width / 2) && Math.abs(m.posY - e.posY) < 3.5 && e.canEntityBeSeen(m)) {
                        Contact.on(p, m, .4f + .4f * heat, type.ordinal(), Combat.weaponHit(run, p, m, d * (1 + 3.4f * heat), 1.5f) | Fx.FAR);
                        Combat.burn(run, p, m, 1 + Math.round(3 * heat), d);
                        knock(m, m.posX - e.posX, m.posZ - e.posZ, .25 + .5 * heat, .1, fx, fz);
                    }
                Show.at(run, Fx.GOUT, e.posX + fx * .8, e.posY + 1.35, e.posZ + fz * .8).size(len, 26).facing(e.rotationYaw, e.rotationPitch).ticks(14).send();
                sound("riftfall:gout", 1.2f - .3f * heat);
                heat = 0;
                cold = 0;
                break;
            }
            case STORM_MACE: peal(d, area); break;
            case FROSTBRAND: {
                double len = 7.5 * area, wide = .95 * area;
                // struck() scales for area itself.
                for (EntityRiftMob m : struck(Blow.line(7.5, .95))) {
                    Contact.on(p, m, .5f, type.ordinal(), Combat.weaponHit(run, p, m, d * 1.6f, type.proc()));
                    Combat.chill(run, p, m, 2);
                    knock(m, 0, 0, .1, .42, fx, fz);
                }
                Show.ground(run, Fx.SPIKES, e.posX + fx * .9, e.posZ + fz * .9).size(len - .6, wide).facing(e.rotationYaw, 0).ticks(40).send();
                sound("riftfall:nail", 1f);
                break;
            }
            case SOUL_SCYTHE: {
                double len = 7.5 * area;
                Shape s = Shape.cone(e.posX, e.posZ, e.rotationYaw, len, 42);
                for (EntityRiftMob m : Combat.mobs(run)) {
                    if (!s.contains(m.posX, m.posZ) || Math.abs(m.posY - e.posY) > 3.5 || !e.canEntityBeSeen(m)) continue;
                    double far = Combat.flat(m, e.posX, e.posZ);
                    Contact.on(p, m, .4f, type.ordinal(), Combat.weaponHit(run, p, m, d * .6f, type.proc()));
                    // Just enough to arrive at the edge of the blade rather than on top of the reaper.
                    knock(m, e.posX - m.posX, e.posZ - m.posZ, Math.max(0, Math.min(1.9, (far - 2.6) * .32)), .22, -fx, -fz);
                    // Held there for as long as the next sweep takes to come round.
                    if (!m.kind.boss() && m.kind != com.riftfall.entity.MobKind.ANCHOR) m.stunTicks = Math.max(m.stunTicks, 12);
                }
                Show.ground(run, Fx.GATHER, e.posX, e.posZ).size(len, 42).facing(e.rotationYaw, 0).ticks(12).color(0xC6E86A).send();
                sound("riftfall:reap", .7f);
                break;
            }
            case GRAVEHAMMER: bringDown(d, area, fx, fz); break;
            case VOID_REPEATER: hush(d, area); break;
            case STARWAND: {
                double wide = 4.2 * area;
                for (EntityRiftMob m : Combat.within(run, e.posX, e.posZ, wide)) {
                    if (Math.abs(m.posY - e.posY) > 3.5) continue;
                    Contact.on(p, m, Math.min(.9f, .3f + .12f * stars), type.ordinal(), Combat.weaponHit(run, p, m, d * .9f * stars, 1.2f) | Fx.FAR);
                    knock(m, m.posX - e.posX, m.posZ - e.posZ, .5 + .1 * stars, .25, fx, fz);
                }
                Show.on(run, Fx.BURST, e).size(.55, 11).ticks(16).color(0xDDF07E).send();
                Show.ground(run, Fx.RING, e.posX, e.posZ).size(wide, .6).ticks(9).color(0xDDF07E).send();
                sound("riftfall:star", .6f);
                stars = 0;
                break;
            }
            default:
        }
    }

    private void loose() {
        if (lifted < .25f) return;
        boolean sweet = lifted > 1;
        float f = Math.min(1, lifted);
        EntityRiftBolt b = Abilities.shoot(p.run, p, EntityRiftBolt.Style.ARROW, 1 + 1.7 * f, 0, weapon().damage() * (sweet ? 1.85f : .25f + 1.2f * f), false);
        b.bulk = sweet ? 1.35f : 1;
        b.pierce = sweet ? 4 : f >= 1 ? 2 : 0;
        p.run.world().playSoundAtEntity(p.entity(), "riftfall:loose", .9f, .8f + f * .35f);
        if (sweet) sound("riftfall:true", 1f);
    }

    private void darting() {
        dart--;
        EntityPlayerMP e = p.entity();
        for (EntityRiftMob m : Combat.within(p.run, e.posX, e.posZ, 1.25)) {
            if (Math.abs(m.posY - e.posY) > 2.5 || !darted.add(m.getEntityId())) continue;
            int went = 0;
            for (int i = 0; i < 2; i++) went |= Combat.weaponHit(p.run, p, m, weapon().damage() * 1.3f, 1);
            Show.at(p.run, Fx.CUT, m.posX, m.posY + m.height * .6, m.posZ).size(1.7, 40).facing(e.rotationYaw, 0).ticks(8).color(0xE6E7DA).send();
            Show.at(p.run, Fx.CUT, m.posX, m.posY + m.height * .6, m.posZ).size(1.7, -40).facing(e.rotationYaw, 0).ticks(8).color(0xE6E7DA).send();
            Contact.on(p, m, .4f, type.ordinal(), went);
            if (m.getHealth() <= 0) {
                cooldown = 0;
                sound("riftfall:true", 1.4f);
            }
        }
    }

    private void addHum(EntityRiftMob m) {
        int[] h = hums.get(m.getEntityId());
        if (h == null) hums.put(m.getEntityId(), h = new int[2]);
        h[0] = Math.min(MAX_HUM, h[0] + 1);
        h[1] = p.run.time + HUM_LIFE;
        Show.on(p.run, Fx.PEAL, m).size(.35 + .1 * h[0], -h[0]).ticks(10).color(0xE9E05B).send();
    }

    private void fadeHums() {
        if (hums.isEmpty() || p.run.time % 20 != 0) return;
        for (Iterator<int[]> it = hums.values().iterator(); it.hasNext(); ) if (it.next()[1] < p.run.time) it.remove();
    }

    private void peal(float d, double area) {
        EntityPlayerMP e = p.entity();
        double wide = 5 * area;
        int most = 0;
        for (EntityRiftMob m : Combat.within(p.run, e.posX, e.posZ, wide)) {
            if (Math.abs(m.posY - e.posY) > 3.5) continue;
            int[] h = hums.remove(m.getEntityId());
            int n = h == null ? 0 : h[0];
            most = Math.max(most, n);
            Contact.on(p, m, Math.min(1, .35f + .15f * n), type.ordinal(), Combat.weaponHit(p.run, p, m, d * (.7f + .6f * n), type.proc()) | Fx.FAR);
            if (n > 0) {
                p.run.beam(m.posX, m.posY + 5, m.posZ, m.posX, m.posY + m.height * .5, m.posZ, 0xE9E05B);
                Show.on(p.run, Fx.PEAL, m).size(.8 + .25 * n, n).ticks(12).color(0xE9E05B).send();
            }
            if (n >= 3 && !m.kind.boss()) m.stunTicks = Math.max(m.stunTicks, 8 + 4 * n);
        }
        Show.ground(p.run, Fx.RING, e.posX, e.posZ).size(wide, .9).ticks(12).color(0xE9E05B).send();
        Show.on(p.run, Fx.PEAL, e).size(1.7, 5).ticks(14).color(0xE9E05B).send();
        p.run.world().playSoundAtEntity(e, "riftfall:discharge", .9f, .9f + .05f * most);
    }

    private void bringDown(float d, double area, double fx, double fz) {
        EntityPlayerMP e = p.entity();
        float c = Math.min(1, lifted);
        double wide = (2 + 2.8 * c) * area, cx = e.posX + fx * 2.6, cz = e.posZ + fz * 2.6;
        for (EntityRiftMob m : Combat.within(p.run, cx, cz, wide)) {
            if (Math.abs(m.posY - e.posY) > 3) continue;
            int went = Combat.weaponHit(p.run, p, m, d * (.8f + 2f * c), type.proc());
            if (!m.kind.boss()) m.stunTicks = Math.max(m.stunTicks, Math.round(14 + 30 * c));
            Contact.on(p, m, 1, type.ordinal(), went);
            knock(m, m.posX - cx, m.posZ - cz, .3 + .5 * c, .2 + .3 * c, fx, fz);
        }
        Show.ground(p.run, Fx.CRACK, cx, cz).size(wide, 0).ticks(80).send();
        Show.ground(p.run, Fx.RING, cx, cz).size(wide + .8, .5 + c).ticks(10 + Math.round(4 * c)).color(0xB39B74).send();
        p.run.world().playSoundEffect(cx, e.posY, cz, "riftfall:slam", 1f, 1 - .35f * c);
        if (c >= 1) p.run.world().playSoundEffect(cx, e.posY, cz, "riftfall:burst", .8f, .9f);
    }

    private void hush(final float d, double area) {
        final Run run = p.run;
        Vec3 at = Abilities.lookPoint(run, p.entity(), 13);
        double wide = 3.6 * area;
        Show.at(run, Fx.HUSH, at.xCoord, at.yCoord, at.zCoord).size(wide, 0).ticks(110).send();
        sound("riftfall:hush", 1f);
        run.zone(new Run.Zone(at.xCoord, at.zCoord, wide, 110, 2) {
            @Override
            void pulse() {
                if (!p.present()) return;
                for (EntityRiftBolt b : run.world().getEntitiesWithinAABB(EntityRiftBolt.class, new net.minecraft.util.AxisAlignedBB(x - radius, run.floorY(x, z) - 1, z - radius, x + radius, run.floorY(x, z) + 5, z + radius)))
                    if (b.hostile() && Combat.flat(b, x, z) <= radius) b.setDead();
                if (ticks % 10 != 0) return;
                for (EntityRiftMob m : Combat.within(run, x, z, radius)) {
                    m.hexTicks = Math.max(m.hexTicks, 60);
                    Combat.deal(run, p, m, d * .8f, Run.N_NORMAL);
                }
            }
        });
    }

    /** The axe is back in the hand. The next blow is the full turn, as thanks for standing still. */
    private void caught() {
        boolean home = thrown.home;
        thrown = null;
        if (!home) return;
        beat.next(2);
        sound("riftfall:catch", 1f);
    }

    // ---- telling the clients

    private void sound(String s, float pitch) {
        p.run.world().playSoundAtEntity(p.entity(), s, .7f, pitch);
    }

    private void swing(int move, int length, int hit, boolean rang) {
        NBTTagCompound t = new NBTTagCompound();
        t.setInteger("e", p.entity().getEntityId());
        t.setByte("w", (byte) type.ordinal());
        t.setByte("m", (byte) move);
        t.setShort("l", (short) length);
        t.setShort("h", (short) hit);
        t.setBoolean("r", rang);
        for (RunPlayer o : p.run.present()) Net.send(o.entity(), Net.SWING, t);
    }

    /** What the hands do for a skill, for everybody who can see them. */
    void cast(Ability a) {
        NBTTagCompound t = new NBTTagCompound();
        t.setInteger("e", p.entity().getEntityId());
        t.setByte("s", (byte) a.ordinal());
        for (RunPlayer o : p.run.present()) Net.send(o.entity(), Net.SWING, t);
    }

    /** Everything about the weapon that has to be seen. Sent when it changes, and now and then regardless for latecomers. */
    private void sync() {
        float haste = Math.max(-.5f, p.attackSpeed());
        int h = Math.round(haste * 100) * 31 + Math.round(heat * 50);
        h = h * 31 + stars;
        h = h * 31 + (thrown == null ? 0 : 1) + (gutter > 0 ? 2 : 0) + (beam ? 4 : 0) + (riposte > 0 ? 8 : 0);
        h = h * 31 + beamTarget;
        h = h * 31 + (cooldown > 0 ? 1 : 0);
        h = h * 31 + Math.round(ramp * 14);
        int gap = p.run.time - sentAt;
        if (h == sentHash && gap < 40 && !(beam && beamTarget < 0 && gap >= 2) || gap < 1) return;
        sentHash = h;
        sentAt = p.run.time;
        NBTTagCompound t = new NBTTagCompound();
        t.setInteger("e", p.entity().getEntityId());
        t.setFloat("haste", haste);
        t.setFloat("heat", heat);
        t.setShort("out", (short) gutter);
        t.setByte("stars", (byte) stars);
        t.setBoolean("away", thrown != null);
        t.setBoolean("riposte", riposte > 0);
        t.setShort("cd", (short) cooldown);
        t.setShort("cdMax", (short) cooldownMax);
        if (beam) {
            t.setInteger("on", beamTarget);
            t.setFloat("bx", (float) beamX);
            t.setFloat("by", (float) beamY);
            t.setFloat("bz", (float) beamZ);
            t.setFloat("ramp", ramp);
        }
        for (RunPlayer o : p.run.present()) Net.send(o.entity(), Net.ARMS, t);
    }
}
