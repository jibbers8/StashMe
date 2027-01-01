package com.hoard.game.fight;

import com.hoard.game.Deeds;
import com.hoard.game.coop.Near;
import com.hoard.game.foe.EntityFoe;
import com.hoard.game.foe.Ways;
import com.hoard.game.net.Wire;
import com.hoard.game.world.HoardWorld;
import com.hoard.rpg.Armour;
import com.hoard.rpg.Charm;
import com.hoard.rpg.Family;
import com.hoard.rpg.Move;
import com.hoard.rpg.Skill;
import com.hoard.rpg.Together;
import com.hoard.rpg.Weapon;
import com.hoard.rpg.Weapons;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Where every blow in the game is settled, on the server. Our own hands say what they touched ("blow"); what that costs whoever was
 * touched is worked out here, and so is what theirs cost us.
 */
public final class Combat {
    /** With "Both at Once", the second spell somebody is carrying. */
    private static final Map<Integer, Blow.Prime> SECOND = new HashMap<Integer, Blow.Prime>();
    /** Whom our dragon has just had hold of, and until when that counts. */
    private static final Map<Integer, Long> HELD = new HashMap<Integer, Long>();

    private Combat() {
    }

    public static boolean isSafe(EntityPlayerMP p) {
        Fighter f = Fighter.of(p);
        return f.safe() || f.dying >= 0;
    }

    public static boolean isGuarding(EntityPlayerMP p) {
        return Fighter.of(p).guard;
    }

    public static int weight(EntityFoe e) {
        return e.kind.weight;
    }

    public static boolean boss(EntityFoe e) {
        return e.boss();
    }

    // ---- what our weapon touched

    static void forget() {
        SECOND.clear();
        HELD.clear();
    }

    /** One blow of the weapon in our hand, as the client says it fell. */
    static Blow.Outcome touched(Fighter f, EntityFoe to, Move m, NBTTagCompound t) {
        // Not through a wall or up through the floor, from the chest or, over something low, from the eye.
        Vec3 at = vec(t, "a");
        if (to.getDistanceSq(at.xCoord, at.yCoord, at.zCoord) > 64 * 64) return Blow.Outcome.MISSED;
        if (!Ways.blow(f.p.worldObj, f.p.posX, f.p.posY + 1.2, f.p.posZ, at.xCoord, at.yCoord, at.zCoord) && !Ways.blow(f.p.worldObj, f.p.posX, f.p.posY + 1.62, f.p.posZ, at.xCoord, at.yCoord, at.zCoord) && m.family.melee())
            return Blow.Outcome.MISSED;
        String held = f.kit.hand[f.kit.held], other = f.kit.hand[1 - f.kit.held];
        // What flies may have left the other hand before we changed.
        boolean was = !m.id.equals("shoulder") && !does(Weapons.of(held), m) && !other.isEmpty() && does(Weapons.of(other), m);
        Weapon w = Weapons.of(was ? other : held);
        float grown = Math.max(.3f, Math.min(2.2f, t.getFloat("much"))), harm = w.harm(m, f.kit.level(was ? other : held)) * grown, poise = m.poise * (1 + (grown - 1) * .6f);
        Blow b = new Blow(f.p, harm, poise, m.shove);
        com.hoard.rpg.Rhythm.Beat beat = com.hoard.rpg.Rhythm.of(w);
        if (beat != null && t.hasKey("ring")) {
            b.harm *= 1 + beat.more(t.getByte("ring"));
            b.poise *= 1 + beat.more(t.getByte("ring"));
        }
        b.at = vec(t, "a");
        b.way = vec(t, "w");
        b.part = t.getString("part");
        b.by = m.id;
        // Running into somebody is no blow of the weapon, and uses up nothing that waits for one.
        boolean arm = !m.id.equals("shoulder");
        b.melee = arm;
        b.heavy = m.heavy;
        boolean weak = b.part.toLowerCase(java.util.Locale.ROOT).contains("head") || t.getBoolean("weak");
        if (weak && !m.family.melee()) b.critical = true;
        if (to.isBroken() && m.heavy || t.getBoolean("crit")) b.critical = true;
        Long until = HELD.get(to.getEntityId());
        if (until != null && until > to.worldObj.getTotalWorldTime() && f.kit.knows(Skill.PACKMATE)) b.critical = true;
        // Counted by swings, and not by how many were in the way.
        if (arm && (!t.hasKey("n") || t.getInteger("n") != f.swung)) f.blows++;
        if (arm && t.hasKey("n")) f.swung = t.getInteger("n");
        if (arm && f.blows % 7 == 0 && f.kit.wears(Charm.DICE)) b.critical = true;
        if (arm && f.magpie) {
            f.magpie = false;
            if (f.kit.wears(Charm.MAGPIE)) b.critical = true;
        }
        if (arm && f.kit.knows(Skill.DEEPER)) {
            if (f.now - f.fresh > 50) f.streak = 0;
            b.harm *= 1 + .08f * Math.min(8, f.streak);
            // By time and not by touches, or whatever strikes ten times a second has it all at once.
            if (f.now - f.stepped >= 6) {
                f.streak++;
                f.stepped = f.now;
            }
            f.fresh = f.now;
        }
        if (arm && !was && f.swapped && f.kit.wears(Charm.WHETSTONE)) {
            b.heavy = true;
            b.poise = Math.max(b.poise, 30);
            b.harm *= 1.5f;
        }
        if (arm && !was) f.swapped = false;
        if (arm && f.now < f.tasteUntil && f.taste != Blow.Prime.NONE) {
            b.prime = f.taste;
            f.taste = Blow.Prime.NONE;
        }
        if (arm && f.kit.wears(Armour.DROWNED) && f.now < f.soakedUntil && !f.p.isInWater()) {
            b.prime = Blow.Prime.CHILLED;
            f.soakedUntil = 0;
        }
        if (t.hasKey("prime")) b.prime = Blow.Prime.values()[t.getByte("prime") & 3];
        if (b.critical) b.harm *= 1.6f;
        // What his own hands have shown him already. Anything else that goes off he is told about, or a shot would use it up in silence.
        b.shown = t.getByte("off");
        Blow.Outcome o = strike(to, b);
        if (o == Blow.Outcome.MISSED) return o;
        float focus = m.family == Family.GREAT ? 12 : m.family == Family.KNIVES ? 4 : m.family == Family.SWORD ? 8 : m.family == Family.BOW ? m.id.endsWith("stave") ? 7 : m.heavy ? 16 : 4 * grown : 4;
        // What strikes often brings a little each time, and what strikes seldom a lot.
        if (m.weapon != null) focus = Math.max(.9f, Math.min(20, m.takes * (m.family == Family.GREAT ? 15 : 18)));
        // Five arrows are one shot, and a beam touches ten times a second.
        if (m.id.equals("threestring.1")) focus /= 5;
        if (m.id.equals("dowser.1")) focus = .9f;
        if (m.id.equals("shoulder")) focus = 2;
        f.fill((m.heavy && m.family != Family.BOW ? focus * 1.7f : focus) * (o == Blow.Outcome.GUARDED ? .4f : 1));
        if (arm && f.owed > 0 && f.now < f.owedUntil && f.kit.knows(Skill.HITBACK)) {
            float back = Math.min(f.owed, b.harm * .45f);
            f.owed -= back;
            f.heal(back);
        }
        if (o == Blow.Outcome.KILLED && f.kit.knows(Skill.FOLLOW)) f.ration.cut();
        if (o != Blow.Outcome.KILLED && o != Blow.Outcome.GUARDED) {
            if (t.getFloat("up") > 0) to.throwUp(f.p, Math.min(16, t.getFloat("up")));
            if (t.getBoolean("pull")) to.pull(f.p, new Vec3(f.p.posX, f.p.posY, f.p.posZ));
        }
        if (m.id.equals("knives.open") && w.is("cutpurses")) f.stamina = Math.min(100, f.stamina + 27);
        f.vigour();
        return o;
    }

    private static boolean does(Weapon w, Move m) {
        return m.weapon != null ? w.is(m.weapon) : w.family == m.family;
    }

    /** Whether something that flies has just met a ward of ours. It is gone if so. */
    public static boolean warded(World w, double x, double y, double z) {
        return Magic.eats(w, x, y, z);
    }

    /** The end of a finisher. */
    static void reckon(Fighter f, EntityFoe to, Vec3 at, Vec3 way) {
        Weapon w = f.kit.weapon();
        int weight = weight(to);
        float harm = weight <= 2 ? to.getMaxHealth() * 4 : to.getMaxHealth() * (boss(to) ? .07f : .16f) + 40 * w.at(f.kit.level());
        Blow b = new Blow(f.p, harm, 0, 12);
        b.at = at;
        b.way = way;
        b.melee = b.heavy = b.critical = b.reckoning = true;
        b.by = "reckoning";
        Blow.Outcome o = strike(to, b);
        to.finished();
        f.heal(20);
        f.fill(25);
        if (f.kit.knows(Skill.FORAGER) && f.kit.flasks < f.kit.flasksMost) {
            f.kit.flasks++;
            f.kit.changed();
        }
        if (f.kit.knows(Skill.RECKONER)) around(f, to.posX, to.posY + 1, to.posZ, 9, "reckoner", 0, 40, 3, to);
        if (o != Blow.Outcome.KILLED) to.outlived();
        Deeds.tell(f.p, Deeds.RECKONED, to.getName());
        f.vigour();
    }

    // ---- anybody of ours strikes a foe

    /** Somebody of ours strikes a foe: us, our dragon, or a spell. The blow says how hard; what is primed goes off here. */
    public static Blow.Outcome strike(EntityFoe to, Blow b) {
        if (to.isDead || to.worldObj.isRemote || to.ours()) return Blow.Outcome.MISSED;
        Fighter f = b.from instanceof EntityPlayerMP ? Fighter.of((EntityPlayerMP) b.from) : null;
        if ("dragon".equals(b.by)) HELD.put(to.getEntityId(), to.worldObj.getTotalWorldTime() + 60);
        if ("dragon".equals(b.by) && f != null && f.kit.wears(Charm.SLIPPER)) b.melee = true;
        Blow.Prime had = b.melee ? to.prime() : Blow.Prime.NONE, other = b.melee ? SECOND.remove(to.getEntityId()) : null;
        b.had = had;
        // The one on top has run out, and with it whatever was under it.
        if (had == Blow.Prime.NONE) other = null;
        // Out of the blue. By our own hand, that is: a fire that creeps up on somebody is no great feat.
        if (f != null && (b.melee && !"dragon".equals(b.by) && (to.sleeps() || b.from.getDistanceToEntity(to) < 7) || com.hoard.rpg.Spell.of(b.by) != null) && to.ambushed() > 1) {
            boolean not = f.kit.knows(Skill.NOTTHERE);
            int times = to.ambushed() + (not ? 1 : 0);
            b.harm *= times;
            b.poise *= times;
            if (not) f.fill(30);
            tell(f, "ambush", b.at != null ? b.at : new Vec3(to.posX, to.posY + to.height * .6, to.posZ), to);
        }
        String left = to.primer;
        boolean both = had != Blow.Prime.NONE && f != null && Together.is(left, f.p.getName());
        if (both) {
            b.harm += Together.MORE;
            b.poise += Together.MORE;
        }
        if (had != Blow.Prime.NONE) {
            to.prime(Blow.Prime.NONE, 0);
            if (had == Blow.Prime.CHILLED) {
                b.harm += b.heavy ? 34 : 14;
                b.poise += b.heavy ? 60 : 30;
            } else {
                b.harm += 14;
                b.poise += 24;
            }
        }
        Vec3 at = b.at != null ? b.at : new Vec3(to.posX, to.posY + to.height * .6, to.posZ);
        boolean wasBurning = had == Blow.Prime.BURNING || to.prime() == Blow.Prime.BURNING, stood = !to.isBroken();
        Blow.Outcome o = to.take(b);
        if (f != null && (o == Blow.Outcome.HURT || o == Blow.Outcome.KILLED) && b.harm > 0) cost(f, to, b, at, o == Blow.Outcome.KILLED);
        if (f != null && o != Blow.Outcome.MISSED) Near.landed(f.p, to, to.kind.made, at, b.way, b.harm, b.heavy, b.critical, b.melee ? had.name() : "");
        if (had != Blow.Prime.NONE) goOff(f, to, had, at, b.shown != had.ordinal(), both);
        if (both) together(f, left, at, to);
        if (other != null && other != had) {
            goOff(f, to, other, at, true, false);
            // Both at once, and then what they make of each other.
            mix(f, to, com.hoard.rpg.Mix.of(had.ordinal(), other.ordinal()), at);
        }
        // Less than an end, but it is seen more often. Whoever only breaks at the sight of it impresses nobody further.
        if (stood && f != null && o != Blow.Outcome.KILLED && to.isBroken() && !"reckoner".equals(b.by) && f.kit.knows(Skill.RECKONER)) {
            tell(f, "reckoner", at, to);
            around(f, to.posX, to.posY + 1, to.posZ, 7, "reckoner", 0, 20, 2, to);
        }
        if (o == Blow.Outcome.KILLED && f != null) {
            // By hand or by spell: the feather does not ask.
            if (!"dragon".equals(b.by)) f.magpie = true;
            if (wasBurning && f.kit.wears(Charm.TALLOW)) {
                tell(f, "tallow", at, to);
                for (EntityFoe e : near(to.worldObj, at.xCoord, at.yCoord, at.zCoord, 4, to)) {
                    hurtBy(f, e, "tallow", 12, 14, 5, at);
                    prime(f, e, Blow.Prime.BURNING);
                }
            }
        } else if (b.prime != Blow.Prime.NONE && o != Blow.Outcome.MISSED) prime(f, to, b.prime);
        return o;
    }

    /** What a blow of his has cost somebody, all told, for the number he sees. */
    private static void cost(Fighter f, EntityFoe on, Blow b, Vec3 at, boolean last) {
        NBTTagCompound t = new NBTTagCompound();
        t.setInteger("on", on.getEntityId());
        put(t, "a", at);
        t.setFloat("harm", b.harm);
        t.setByte("had", (byte) b.had.ordinal());
        // Whose own it is: a hand's, or what goes on by itself, our dragon's among it.
        t.setBoolean("hand", b.melee && !"dragon".equals(b.by));
        t.setBoolean("heavy", b.heavy);
        t.setBoolean("good", b.critical);
        t.setBoolean("end", b.reckoning);
        t.setBoolean("last", last);
        t.setString("by", b.by);
        Wire.to(f.p, "cost", t);
    }

    /** Leaves a spell on them, for the next blow to set off. */
    public static void prime(Fighter f, EntityFoe to, Blow.Prime p) {
        float seconds = f != null && f.kit.knows(Skill.LINGER) ? 14 : 7;
        boolean both = f != null && f.kit.knows(Skill.BOTH);
        com.hoard.rpg.Mix mix = com.hoard.rpg.Mix.comes(to.prime().ordinal(), p.ordinal(), both);
        if (mix != com.hoard.rpg.Mix.NONE) {
            to.prime(Blow.Prime.NONE, 0);
            SECOND.remove(to.getEntityId());
            mix(f, to, mix, new Vec3(to.posX, to.posY + to.height * .6, to.posZ));
            return;
        }
        // The one on top has run out, and with it whatever was under it.
        if (to.prime() == Blow.Prime.NONE) SECOND.remove(to.getEntityId());
        if (both && to.prime() != Blow.Prime.NONE && to.prime() != p) SECOND.put(to.getEntityId(), to.prime());
        to.prime(p, seconds);
        to.primer = f == null ? null : f.p.getName();
        if (p == Blow.Prime.CHILLED) to.chill(.45f, 3.5f);
    }

    /** Two spells on the same one have met. Both are gone by now, and nothing here leaves another, so it ends with this. */
    private static void mix(Fighter f, EntityFoe on, com.hoard.rpg.Mix m, Vec3 at) {
        if (m == com.hoard.rpg.Mix.NONE) return;
        if (f != null) {
            tell(f, m.name().toLowerCase(java.util.Locale.ROOT), at, on);
            if (f.kit.knows(Skill.THIEF)) f.fill(12);
        }
        List<EntityFoe> near = near(on.worldObj, at.xCoord, at.yCoord, at.zCoord, m.reach, on);
        // Still first: whoever the harm breaks is down, and not also frozen.
        if (m == com.hoard.rpg.Mix.STOP) on.freeze(com.hoard.rpg.Mix.STILL);
        hurtBy(f, on, m == com.hoard.rpg.Mix.BLAST ? "blast" : m == com.hoard.rpg.Mix.STOP ? "stop" : "steam", m.harm, m.poise, 0, at);
        if (m == com.hoard.rpg.Mix.STOP) return;
        for (EntityFoe e : near) hurtBy(f, e, m == com.hoard.rpg.Mix.BLAST ? "blast" : "steam", m.harmNear, m.poiseNear, m == com.hoard.rpg.Mix.BLAST ? 11 : 0, at);
        if (m != com.hoard.rpg.Mix.STEAM) return;
        near.add(on);
        for (EntityFoe e : near) e.stagger(com.hoard.rpg.Mix.UNSTEADY);
        // Only whoever is near enough to step into it is hidden by it.
        if (f == null || f.p.getDistanceSq(at.xCoord, at.yCoord, at.zCoord) > 8 * 8) return;
        f.hiddenUntil = f.now + com.hoard.rpg.Mix.HIDDEN;
        for (EntityFoe e : near(on.worldObj, at.xCoord, at.yCoord, at.zCoord, 20, null)) e.loses(f.p);
    }

    /** One of us had left it there and another set it off: everybody hears that, and the two of them have something from it. */
    private static void together(Fighter f, String left, Vec3 at, EntityFoe on) {
        tell(f, "together", at, on);
        f.fill(Together.FOCUS);
        net.minecraft.entity.player.EntityPlayer o = on.worldObj.getPlayerEntityByName(left);
        if (!(o instanceof EntityPlayerMP) || Fighter.of((EntityPlayerMP) o).isDying()) return;
        Fighter.of((EntityPlayerMP) o).fill(Together.FOCUS);
        Fighter.of((EntityPlayerMP) o).vigour();
    }

    /** What was on them goes off. The one who struck has been shown it already, unless told. both: it was a friend who had left it there. */
    private static void goOff(Fighter f, EntityFoe on, Blow.Prime p, Vec3 at, boolean told, boolean both) {
        World w = on.worldObj;
        float more = both ? Together.HARM : 1;
        if (f != null) tell(f, p.name().toLowerCase(java.util.Locale.ROOT), at, on, told);
        // A mark that has jumped once does not jump again.
        boolean may = !on.passed;
        List<EntityFoe> near = near(w, at.xCoord, at.yCoord, at.zCoord, (p == Blow.Prime.CHARGED ? 8 : p == Blow.Prime.BURNING ? 3.6 : 3) * (both ? Together.REACH : 1), on);
        switch (p) {
            case BURNING:
                for (EntityFoe e : near) hurtBy(f, e, "erupt", 16 * more, 26 * more, 7, at);
                break;
            case CHILLED:
                if (both || may && f != null && f.kit.wears(Charm.SALT)) for (EntityFoe e : near) {
                    hurtBy(f, e, "shatter", 6 * more, 10 * more, 2, at);
                    prime(f, e, Blow.Prime.CHILLED);
                    if (!both && e.prime() == Blow.Prime.CHILLED) e.passed = true;
                }
                break;
            default:
                int n = 0;
                for (EntityFoe e : near) if (n++ < 5) {
                    hurtBy(f, e, "arc", 12 * more, 16 * more, 2, at);
                    e.hold(.35f);
                }
        }
        if (f == null) return;
        if (f.kit.knows(Skill.THIEF)) f.fill(12);
        if (may && f.kit.knows(Skill.LINGER)) for (EntityFoe e : near) if (!e.isDead && e.getHealth() > 0 && e.prime() == Blow.Prime.NONE) {
            prime(f, e, p);
            if (e.prime() == p) e.passed = true;
            break;
        }
    }

    /** One whom somebody of ours has thrown has run into a friend of his, or, with null, into a wall. */
    public static void bowled(EntityPlayerMP by, EntityFoe one, EntityFoe into, double speed) {
        Fighter f = Fighter.of(by);
        Vec3 from = new Vec3(one.posX, one.posY + one.height * .5, one.posZ);
        float harm = com.hoard.rpg.Bowl.harm(speed), poise = com.hoard.rpg.Bowl.poise(speed);
        Vec3 at = into == null ? from : new Vec3((one.posX + into.posX) / 2, one.posY + Math.min(one.height, into.height) * .6, (one.posZ + into.posZ) / 2);
        tell(f, into == null ? "wall" : "bowl", at, one);
        if (into != null) {
            hurtBy(f, into, "bowl", harm, poise, com.hoard.rpg.Bowl.on(speed), from);
            into.stagger(com.hoard.rpg.Bowl.STAGGERS);
        }
        hurtBy(f, one, into == null ? "wall" : "bowl", harm, poise, 0, at);
        one.stagger(com.hoard.rpg.Bowl.STAGGERS);
    }

    /** And one who was thrown off something has arrived below. */
    public static void dropped(EntityPlayerMP by, EntityFoe one, double blocks) {
        Fighter f = Fighter.of(by);
        Vec3 at = new Vec3(one.posX, one.posY + .2, one.posZ);
        tell(f, "drop", at, one);
        hurtBy(f, one, "drop", com.hoard.rpg.Bowl.drop(blocks), 20, 0, at);
        one.stagger(com.hoard.rpg.Bowl.STAGGERS);
    }

    private static void hurtBy(Fighter f, EntityFoe e, String by, float harm, float poise, float shove, Vec3 from) {
        Blow b = new Blow(f == null ? null : f.p, harm, poise, shove);
        b.by = by;
        b.at = new Vec3(e.posX, e.posY + e.height * .6, e.posZ);
        b.way = new Vec3(e.posX - from.xCoord, .3, e.posZ - from.zCoord).normalize();
        strike(e, b);
    }

    /** Everybody around a place is struck, away from it. */
    static void around(Fighter f, double x, double y, double z, double reach, String by, float harm, float poise, float shove, EntityFoe but) {
        for (EntityFoe e : near(f.p.worldObj, x, y, z, reach, but)) hurtBy(f, e, by, harm, poise, shove, new Vec3(x, y, z));
    }

    /** The nearest first. */
    static List<EntityFoe> near(World w, final double x, final double y, final double z, double reach, EntityFoe but) {
        List<EntityFoe> l = new ArrayList<EntityFoe>();
        for (Entity e : w.loadedEntityList)
            if (e instanceof EntityFoe && e != but && !e.isDead && !((EntityFoe) e).ours() && e.getDistanceSq(x, y - e.height / 2, z) < (reach + e.width / 2) * (reach + e.width / 2)
                    // What bursts does not burst through walls.
                    && (reach > 10 || Ways.blow(w, x, y + .4, z, e.posX, e.posY + e.height * .6, e.posZ))) l.add((EntityFoe) e);
        l.sort((a, b) -> Double.compare(a.getDistanceSq(x, y, z), b.getDistanceSq(x, y, z)));
        return l;
    }

    private static void tell(Fighter f, String what, Vec3 at, Entity on) {
        tell(f, what, at, on, true);
    }

    /** him: he has not been shown it by his own hands already. The others never have. */
    private static void tell(Fighter f, String what, Vec3 at, Entity on, boolean him) {
        NBTTagCompound t = new NBTTagCompound();
        t.setString("what", what);
        t.setInteger("on", on == null ? -1 : on.getEntityId());
        put(t, "a", at);
        if (him) Wire.to(f.p, "off", t);
        Near.others(f.p, "off", t);
    }

    // ---- a foe strikes us

    /** Tells him how it went, and whoever is near what it looked like. */
    private static void struck(EntityPlayerMP to, NBTTagCompound t) {
        Wire.to(to, "struck", t);
        Near.deed(to, "struck", t);
    }

    /** A foe strikes us. Guarding and parrying are settled here, and whoever struck finds out how it went. */
    public static Blow.Outcome strike(EntityPlayerMP to, Blow b) {
        if (!HoardWorld.is(to.worldObj) || to.capabilities.isCreativeMode) return Blow.Outcome.MISSED;
        Fighter f = Fighter.of(to);
        if (f.dying >= 0) return Blow.Outcome.MISSED;
        Vec3 way = b.way != null ? b.way : b.from != null ? new Vec3(to.posX - b.from.posX, 0, to.posZ - b.from.posZ).normalize() : new Vec3(0, 0, 0);
        NBTTagCompound t = new NBTTagCompound();
        put(t, "w", way);
        if (b.at != null) put(t, "a", b.at);
        t.setInteger("by", b.from == null ? -1 : b.from.getEntityId());
        t.setBoolean("heavy", b.heavy || b.harm >= 28);
        t.setString("with", b.by);
        if (f.safe()) {
            t.setString("how", "dodged");
            struck(to, t);
            return Blow.Outcome.DODGED;
        }
        boolean gate = f.kit.weapon().is("gatekeeper");
        // Our own share of it: the same blow may go on to somebody else.
        float hurts = b.harm;
        double yaw = Math.toRadians(to.rotationYaw), front = Math.sin(yaw) * way.xCoord - Math.cos(yaw) * way.zCoord;
        int up = f.now - f.guardSince;
        if (f.guard && f.now > f.winded && front > (gate ? -.25 : .15) && !b.unstoppable) {
            Family family = f.kit.weapon().family;
            boolean perfect = up <= Fighter.PERFECT;
            if (perfect || family == Family.SWORD && up <= Fighter.PARRY) {
                b.critical = perfect;
                f.parried = f.now;
                f.ration.cut();
                f.fill(perfect ? 20 : 10);
                f.stamina = Math.min(100, f.stamina + 15);
                if (perfect && f.kit.wears(Charm.WISHBONE)) f.freeUntil = f.now + 50;
                if (perfect && f.kit.wears(Charm.HOURGLASS)) for (EntityFoe e : near(to.worldObj, to.posX, to.posY + 1, to.posZ, 14, null)) e.hold(1.1f);
                t.setString("how", perfect ? "perfect" : "parried");
                struck(to, t);
                Deeds.tell(to, Deeds.PARRIED, b.from == null ? "" : b.from.getName());
                // What the Gatekeeper sends on through the ground.
                if (perfect && f.kit.weapon().is("gatekeeper")) {
                    tell(f, "gate", new Vec3(to.posX, to.posY, to.posZ), to);
                    Vec3 look = to.getLookVec();
                    for (EntityFoe e : near(to.worldObj, to.posX + look.xCoord * 4, to.posY + 1, to.posZ + look.zCoord * 4, 5, null)) {
                        hurtBy(f, e, "gate", 8, 45, 9, new Vec3(to.posX, to.posY, to.posZ));
                        e.throwUp(f.p, 5);
                    }
                }
                f.vigour();
                return Blow.Outcome.PARRIED;
            }
            // A shield is worth more than a blade held across, and the Gatekeeper is a door.
            boolean held = gate || f.kit.weapon().shield() && !f.bare;
            float costs = b.poise * (held ? 1.05f : 1.6f);
            if (gate) costs *= .5f;
            if (f.kit.wears(Armour.PLATE) && b.poise <= 14) costs = 0;
            if (f.kit.wears(Charm.THIMBLE)) {
                f.fill(Math.min(14, b.poise * .4f));
                costs *= .5f;
            }
            f.stamina -= costs;
            f.strained = f.now;
            if (f.stamina > 0) {
                float through = held ? 0 : b.harm * .25f;
                if (through > 0) f.p.setHealth(Math.max(1, f.p.getHealth() - through));
                t.setString("how", "guarded");
                struck(to, t);
                f.vigour();
                return Blow.Outcome.GUARDED;
            }
            f.stamina = 0;
            f.winded = f.now + 26;
            f.guard = false;
            hurts *= .5f;
            t.setBoolean("open", true);
        }
        // Fire has a clock of its own: standing in it must not keep a club off.
        boolean fire = "fire".equals(b.by);
        if (f.now < f.mercyUntil || fire && f.now < f.burnt) return Blow.Outcome.MISSED;
        f.pulls = -1;
        float harm = hurts * (1 - f.kit.armour().keeps);
        // Nobody can hold a staff and brace himself.
        if (f.kit.weapon().family == Family.STAFF) harm *= 1.2f;
        int mercy = f.now + (f.kit.wears(Armour.QUILT) ? Fighter.MERCY + 4 : Fighter.MERCY);
        if (fire) f.burnt = mercy;
        else f.mercyUntil = mercy;
        f.streak = 0;
        f.owed = Math.min(60, (f.now < f.owedUntil ? f.owed : 0) + harm * .6f);
        f.owedUntil = f.now + 70;
        to.setHealth(Math.max(0, to.getHealth() - harm));
        t.setString("how", "hurt");
        t.setFloat("harm", harm);
        t.setFloat("shove", b.shove);
        struck(to, t);
        f.vigour();
        if (f.kit.wears(Armour.SLAG) && b.from instanceof EntityFoe && b.from.getDistanceToEntity(to) < 4.5) prime(f, (EntityFoe) b.from, Blow.Prime.BURNING);
        if (to.getHealth() <= 0) {
            f.fell(b.from);
            return Blow.Outcome.KILLED;
        }
        if (to.getHealth() < 26 && f.kit.wears(Charm.CUCKOO)) Magic.cuckoo(f);
        return Blow.Outcome.HURT;
    }

    // ---- places in tags

    static void put(NBTTagCompound t, String key, Vec3 v) {
        t.setDouble(key + "x", v.xCoord);
        t.setDouble(key + "y", v.yCoord);
        t.setDouble(key + "z", v.zCoord);
    }

    static Vec3 vec(NBTTagCompound t, String key) {
        return new Vec3(t.getDouble(key + "x"), t.getDouble(key + "y"), t.getDouble(key + "z"));
    }
}
