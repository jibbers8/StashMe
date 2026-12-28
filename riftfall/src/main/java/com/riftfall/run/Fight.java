package com.riftfall.run;

import com.riftfall.Riftfall;
import com.riftfall.core.Objective;
import com.riftfall.core.Pact;
import com.riftfall.core.Prop;
import com.riftfall.core.Room;
import com.riftfall.core.RoomPlan;
import com.riftfall.core.RoomType;
import com.riftfall.core.Scaling;
import com.riftfall.core.Waves;
import com.riftfall.core.WeaponType;
import com.riftfall.entity.EliteTrait;
import com.riftfall.entity.EntityRiftBoss;
import com.riftfall.entity.EntityRiftMob;
import com.riftfall.entity.MobFx;
import com.riftfall.entity.MobKind;
import com.riftfall.world.RoomBuilder;

import net.minecraft.pathfinding.PathEntity;
import net.minecraft.pathfinding.PathPoint;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumParticleTypes;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Deque;
import java.util.EnumSet;
import java.util.Iterator;
import java.util.List;
import java.util.Random;
import java.util.Set;

/** The live encounter in one room. Exists from the moment the gates shut until the objective is met. */
public final class Fight {
    /** Closing time, how much nearer each one put down brings it, and the soonest it can come. */
    private static final int SURVIVE_TICKS = 20 * 35, SOONER = 20, SOONEST = 20 * 18;

    public final Room room;
    private final Run run;
    private final BlockPos center;
    /** Its own, because enemies can still ask about this room when the run has gone on to another floor. */
    private final RoomPlan plan;
    private final Random rand = new Random();
    private final List<EntityRiftMob> mobs = new ArrayList<EntityRiftMob>();
    /** Sent for, but waiting outside until there is room. */
    private final Deque<MobKind> line = new ArrayDeque<MobKind>();
    private int wave, waves, arriving, timer, since, closing = SURVIVE_TICKS;
    /** The one the room is about has lost half its health and called for company. */
    private boolean halved;
    /** Where more only come to get in the way, how long there is at the least between one lot and the next. */
    private static final int BREATH = 110;
    /** How long everyone may go without anybody being hurt. */
    private static final int IDLE_TICKS = 240;
    /** How long the thing that has to be broken may go without a scratch. */
    private static final int AIMLESS_TICKS = 900;
    /** How long one enemy may go with nobody near it and nobody hitting it: when there is no way between it and anybody, and at the most. */
    private static final int CUT_OFF = 160, FORGOTTEN = 500;
    /** After this many of those quiet spells one on the other it is not the enemies who are in the wrong place. */
    private static final int SPELLS = 3;
    private int idle, aimless;
    private float lastTotal, lastGoals;
    private EntityRiftMob key;
    private int anchorsLeft, anchorsTotal;
    /** How many enemies are winding up or in mid-rush. Counted every tick, and added to as they begin. */
    private int committed;
    boolean over;
    /** Whoever fell last. */
    EntityRiftMob fallen;

    Fight(Run run, Room room) {
        this.run = run;
        this.room = room;
        this.center = run.centerOf(room);
        this.plan = run.plan(room);
    }

    /** Somebody to stand there and be hit. There is nothing here to win. */
    EntityRiftMob dummy(double x, double z) {
        EntityRiftMob m = create(MobKind.DUMMY, x, z, null, false);
        m.setLocationAndAngles(x, floorY(x, z), z, -45, 0);
        m.renderYawOffset = m.prevRenderYawOffset = m.rotationYawHead = m.prevRotationYawHead = -45;
        return m;
    }

    // ---- geometry

    public double centerX() {
        return center.getX() + .5;
    }

    public double centerZ() {
        return center.getZ() + .5;
    }

    public double floorY() {
        return RoomBuilder.Y;
    }

    /** Height of the ground under a point. */
    public double floorY(double x, double z) {
        return run.floorY(x, z);
    }

    public double arenaRadius() {
        return Math.min(room.halfX, room.halfZ) - 1.5;
    }

    boolean inside(double x, double z, double margin) {
        return Math.abs(x - centerX()) <= room.halfX + .5 - margin && Math.abs(z - centerZ()) <= room.halfZ + .5 - margin;
    }

    public boolean standable(double x, double z) {
        if (!inside(x, z, 1)) return false;
        return plan.walkable((int) Math.floor(x) - center.getX(), (int) Math.floor(z) - center.getZ());
    }

    private double[] spot(double keepAway) {
        for (int i = 0; i < 60; i++) {
            double x = centerX() + (rand.nextDouble() * 2 - 1) * (room.halfX - 1), z = centerZ() + (rand.nextDouble() * 2 - 1) * (room.halfZ - 1);
            RunPlayer near = run.nearest(x, z, i < 40 ? keepAway : 2);
            if (near == null && roomy(x, z) && (i >= 40 || !trapped(x, z))) return new double[]{x, z};
        }
        BlockPos f = run.focusOf(room);
        return new double[]{f.getX() + .5, f.getZ() + .5};
    }

    /** Where somebody comes in: far enough off to be seen coming and near enough to matter soon. Those who keep their distance start further back. */
    private double[] entrance(MobKind k) {
        double most = k.behavior == MobKind.Behavior.SHOOTER || k.behavior == MobKind.Behavior.CASTER || k.behavior == MobKind.Behavior.WARDER ? 15 : 10;
        for (int i = 0; i < 30; i++) {
            double[] s = spot(5);
            if (run.nearest(s[0], s[1], most) != null) return s;
        }
        return spot(5);
    }

    /** Close enough to a flytrap to be taken for part of it, or eaten by it on arrival. */
    private boolean trapped(double x, double z) {
        for (Prop p : plan.props) if (p.sort == Prop.Sort.FLYTRAP && Math.hypot(centerX() + p.x - x, centerZ() + p.z - z) < 5) return true;
        return false;
    }

    /** Somewhere even a big enemy fits and can walk away from. */
    private boolean roomy(double x, double z) {
        return inside(x, z, 2) && plan.berth((int) Math.floor(x) - center.getX(), (int) Math.floor(z) - center.getZ());
    }

    /** Returns strays to the floor, so nothing can be knocked out of reach and stall the room. */
    public void contain(EntityRiftMob m) {
        RoomPlan p = plan;
        int x = (int) Math.floor(m.posX) - center.getX(), y = (int) Math.floor(m.posY + .01) - RoomBuilder.Y, z = (int) Math.floor(m.posZ) - center.getZ();
        // A shove or a long fall can leave one inside the stone, where nobody could ever reach it.
        boolean buried = RoomPlan.solid(p.at(x, y, z)) && RoomPlan.solid(p.at(x, y + 1, z));
        if (!buried && inside(m.posX, m.posZ, -.8) && (m.posY > floorY(m.posX, m.posZ) - 3 || p.ground(x, y, z))) return;
        double[] s = buried && standable(m.posX, m.posZ) ? new double[]{m.posX, m.posZ} : spot(3);
        m.motionX = m.motionY = m.motionZ = 0;
        m.setPositionAndUpdate(s[0], floorY(s[0], s[1]), s[1]);
    }

    /**
     * Nobody has drawn blood for a while, so somebody cannot get to somebody. The gates are shut, and a fight like that would
     * never end: whoever is left makes a second entrance, close by.
     */
    private void seek() {
        float total = 0, goals = 0;
        for (EntityRiftMob m : mobs) {
            total += m.getHealth();
            if (goal(m)) goals += m.getHealth();
        }
        boolean hurt = total < lastTotal - .01f;
        for (RunPlayer p : run.fighters()) hurt |= p.entity().hurtTime > 0;
        idle = hurt ? 0 : idle + 1;
        // Where more keep coming there is always blood, so what has to be broken is watched by itself.
        aimless = goals <= 0 || goals < lastGoals - .01f ? 0 : aimless + 1;
        lastTotal = total;
        lastGoals = goals;
        if (run.fighters().isEmpty()) return;
        boolean all = idle > 0 && idle % IDLE_TICKS == 0, aim = aimless > 0 && aimless % AIMLESS_TICKS == 0;
        if (all && mobs.isEmpty()) arriving = 0;
        if (all && idle % (SPELLS * IDLE_TICKS) == 0) run.gather();
        if (!all && !aim) return;
        for (EntityRiftMob m : mobs) {
            if (m.kind.boss() || m.arriving > 0) continue;
            // A bell stays where it hangs unless it really cannot be reached.
            if (!(aim && goal(m)) && !(all && m.kind != MobKind.ANCHOR)) continue;
            bring(m);
        }
    }

    /** A second entrance, a few paces from whoever is nearest. */
    private void bring(EntityRiftMob m) {
        RunPlayer near = run.nearest(m.posX, m.posZ, 200);
        if (near == null) return;
        double[] at = beside(near.entity().posX, near.entity().posY, near.entity().posZ);
        m.getNavigator().clearPathEntity();
        m.motionX = m.motionY = m.motionZ = 0;
        m.setPositionAndUpdate(at[0], floorY(at[0], at[1]), at[1]);
        m.arriving = m.kind.arrive;
        m.apart = 0;
    }

    /**
     * The same for one by itself, whatever the rest are up to. Something that shoots from a ledge nobody can climb would keep the
     * whole room from ever being quiet, and the room from ever being won.
     */
    private void strays() {
        if (timer % 10 != 0) return;
        for (EntityRiftMob m : mobs) {
            if (m.kind.boss() || m.kind == MobKind.ANCHOR || m.arriving > 0 || m.brain == null || m.brain.aloft) continue;
            float left = m.getHealth() + m.shield;
            boolean met = left < m.lastLeft - .01f;
            m.lastLeft = left;
            m.unhurt = met ? 0 : m.unhurt + 10;
            for (RunPlayer p : run.fighters()) met |= p.entity().getDistanceToEntity(m) < 5 && m.canEntityBeSeen(p.entity());
            m.apart = met ? 0 : m.apart + 10;
            if (m.apart >= FORGOTTEN || m.apart >= CUT_OFF && m.apart % 40 == 0 && m.brain.windup <= 0 && !m.brain.rushing() && cutOff(m)) bring(m);
        }
    }

    /** Whether there is no way on foot from here to whoever is nearest. */
    private boolean cutOff(EntityRiftMob m) {
        RunPlayer p = run.nearest(m.posX, m.posZ, 200);
        // Somebody in the air is not anywhere yet.
        if (p == null || !p.entity().onGround || !m.onGround) return false;
        PathEntity way = m.getNavigator().getPathToEntityLiving(p.entity());
        PathPoint end = way == null ? null : way.getFinalPathPoint();
        return end == null || Math.hypot(end.xCoord + .5 - p.entity().posX, end.zCoord + .5 - p.entity().posZ) > 2.5 || Math.abs(end.yCoord - p.entity().posY) > 2;
    }

    /** What the room is won by breaking, while other things get in the way. */
    private boolean goal(EntityRiftMob m) {
        return m.kind == MobKind.ANCHOR || m == key && !m.kind.boss();
    }

    /** A few paces from somebody and on their level, if there is any such place. */
    private double[] beside(double x, double y, double z) {
        double[] best = null;
        double least = Double.MAX_VALUE;
        for (int i = 0; i < 60; i++) {
            double a = rand.nextDouble() * Math.PI * 2, d = 3.5 + rand.nextDouble() * 5, bx = x + Math.cos(a) * d, bz = z + Math.sin(a) * d;
            if (!roomy(bx, bz)) continue;
            double off = Math.abs(floorY(bx, bz) - y);
            if (off < least) {
                least = off;
                best = new double[]{bx, bz};
            }
            if (off <= .5) break;
        }
        return best != null ? best : spot(2);
    }

    // ---- roster

    public List<EntityRiftMob> mobs() {
        return new ArrayList<EntityRiftMob>(mobs);
    }

    public boolean over() {
        return over;
    }

    public int count() {
        return mobs.size() + arriving + line.size();
    }

    EntityRiftMob bossMob() {
        return key != null && key.kind.boss() ? key : null;
    }

    EntityRiftMob keyMob() {
        return key;
    }

    public void spawnRandom(MobKind kind) {
        double[] s = spot(5);
        arrive(kind, s[0], s[1], null, false);
    }

    /** Beside whoever called it. Null when the fight is already over. */
    public EntityRiftMob spawnAt(MobKind kind, double x, double z) {
        if (!standable(x, z)) {
            double[] s = spot(4);
            x = s[0];
            z = s[1];
        }
        return create(kind, x, z, null, false);
    }

    /** Sends for an enemy. A wave comes in over a second rather than all on the same tick; the entrance itself is the enemy's own. */
    private void arrive(final MobKind kind, final double x, final double z, final Set<EliteTrait> traits, final boolean champion) {
        arriving++;
        run.later(1 + rand.nextInt(16), new Runnable() {
            @Override
            public void run() {
                arriving--;
                create(kind, x, z, traits, champion);
            }
        });
    }

    private EntityRiftMob create(MobKind kind, double x, double z, Set<EliteTrait> traits, boolean champion) {
        if (over) return null;
        EntityRiftMob m = kind.boss() ? new EntityRiftBoss(run.world()) : new EntityRiftMob(run.world());
        int party = Math.max(1, run.fighters().size());
        float hp = Scaling.mobHealth(run.floor(), party, run.pacts) * (kind.boss() ? Scaling.bossHealth(party) : 1);
        m.setup(run, this, kind, hp, Scaling.mobDamage(run.floor(), run.pacts) * (kind.boss() ? Scaling.bossDamage(run.floor()) : Scaling.welcome(run.floor(), room.depth)), Scaling.mobSpeed(run.pacts));
        if (traits == null && !kind.boss() && kind != MobKind.ANCHOR && kind != MobKind.DUMMY && kind.cost >= 1 && rand.nextFloat() < Scaling.eliteChance(run.floor(), run.pacts))
            traits = EnumSet.of(randomTrait());
        if (traits != null) m.empower(traits);
        m.champion = champion;
        if (champion && !kind.boss()) m.lead(Scaling.lead(run.floor(), kind.cost));
        m.arriving = kind.arrive;
        // Facing whoever it came for, so nobody is met by a back.
        RunPlayer near = run.nearest(x, z, 64);
        float yaw = near == null ? rand.nextFloat() * 360 : (float) Math.toDegrees(Math.atan2(x - near.entity().posX, near.entity().posZ - z));
        m.setLocationAndAngles(x, floorY(x, z), z, yaw, 0);
        m.renderYawOffset = m.rotationYawHead = yaw;
        run.world().spawnEntityInWorld(m);
        mobs.add(m);
        String sound = MobFx.voice(kind, MobFx.ARRIVE);
        if (sound != null) run.world().playSoundAtEntity(m, sound, .7f, .85f + rand.nextFloat() * .3f);
        return m;
    }

    void split(EntityRiftMob dead) {
        for (int i = -1; i <= 1; i += 2) {
            EntityRiftMob m = create(dead.kind, dead.posX + i * .6, dead.posZ, EnumSet.noneOf(EliteTrait.class), false);
            if (m == null) return;
            m.noSplit = true;
            m.arriving = 0;
            m.resize(.7f);
            m.setHealth(m.getMaxHealth() * .4f);
        }
    }

    private EliteTrait randomTrait() {
        EliteTrait[] t = EliteTrait.values();
        return t[rand.nextInt(t.length)];
    }

    private Set<EliteTrait> traits(int n) {
        List<EliteTrait> l = new ArrayList<EliteTrait>(Arrays.asList(EliteTrait.values()));
        Collections.shuffle(l, rand);
        return EnumSet.copyOf(l.subList(0, n));
    }

    private void wave(float scale) {
        int party = Math.max(1, run.fighters().size());
        float budget = Scaling.waveBudget(run.floor(), party, run.pacts) * scale * Scaling.climb(room.depth, run.layout().steps.size());
        boolean easy = run.floor() == 0 && room.depth <= 2;
        List<MobKind> who = new ArrayList<MobKind>();
        List<String> set = room.type == RoomType.COMBAT && (wave == 0 || room.objective == Objective.SLAY) ? Waves.opening(run.floor(), room.depth, wave) : null;
        // The opening is written for one. Anybody more is met with what they would have brought to any other wave.
        if (set != null) budget *= 1 - 1 / (1 + .3f * (party - 1));
        else {
            Waves.Recipe r = Waves.pick(rand, run.act(), budget, easy, run.lastWave);
            if (r != null) {
                run.lastWave = r;
                set = r.kinds;
                budget -= r.cost;
            }
        }
        if (set != null) for (String k : set) who.add(MobKind.valueOf(k));
        while (budget > .5f && who.size() < 16) {
            MobKind k = MobKind.pick(rand, run.act(), budget, easy);
            budget -= Math.max(.6f, k.cost);
            who.add(k);
        }
        reachOut(who, easy);
        since = 0;
        line.addAll(who);
        admit();
    }

    /** Somebody who fights from across the room should be answered from across the room. */
    private void reachOut(List<MobKind> who, boolean easy) {
        boolean far = false;
        for (RunPlayer p : run.fighters()) far |= p.build.weapon().type.kind != WeaponType.Kind.MELEE;
        for (MobKind k : who) if (k.reaches()) return;
        if (!far || who.isEmpty()) return;
        for (int i = 0; i < 20; i++) {
            MobKind k = MobKind.pick(rand, run.act(), 2.4f, easy);
            if (!k.reaches()) continue;
            who.set(who.size() - 1, k);
            return;
        }
    }

    /** Lets in whoever there is room for. */
    private void admit() {
        int most = Scaling.alive(run.floor(), Math.max(1, run.fighters().size()));
        while (!line.isEmpty() && mobs.size() + arriving < most) {
            MobKind k = line.poll();
            double[] s = entrance(k);
            arrive(k, s[0], s[1], null, false);
        }
    }

    /** Whether enough of them are attacking already. More than a few at once cannot be read, only suffered. */
    public boolean crowded() {
        return committed >= Scaling.attackers(run.floor(), Math.max(1, run.fighters().size()), run.pacts);
    }

    public void commit() {
        committed++;
    }

    // ---- flow

    void start() {
        run.gates(room, true);
        run.toll(1, .8f);
        for (RunPlayer p : run.fighters()) {
            p.undyingUsed = false;
            p.fx.fightStarted(); // hook: Effects
        }
        if (room.type == RoomType.BOSS) {
            MobKind k = MobKind.bossOf(run.floor());
            key = create(k, centerX(), centerZ() - 6, null, true);
            if (run.pacts[Pact.EXTREMITY.ordinal()] > 0) ((com.riftfall.entity.BossBrain) key.brain).enrage();
            run.caption(k.label.split(", ")[0], k.label.contains(", ") ? k.label.split(", ")[1] : "", 0xD8432F);
            run.world().playSoundEffect(centerX(), floorY(), centerZ(), Riftfall.ID + ":toll", 3f, .5f);
            return;
        }
        if (room.type == RoomType.ELITE) {
            waves = 1 + run.pacts[Pact.ENDURANCE.ordinal()];
            MobKind k = heavy();
            double[] s = spot(5);
            Set<EliteTrait> t = traits(run.floor() >= 3 ? 2 : 1);
            arrive(k, s[0], s[1], t, true);
            wave(.6f);
            wave = 1;
            run.announce("Elite", rules(t), RoomType.ELITE.color);
            return;
        }
        String how = room.objective.how;
        switch (room.objective) {
            case ANCHORS:
                anchorsTotal = anchorsLeft = 3;
                for (int i = 0; i < 3; i++) {
                    double a = Math.PI * 2 * i / 3 + rand.nextDouble() * .6;
                    double r = Math.min(room.halfX, room.halfZ) * .62;
                    double x = centerX() + Math.cos(a) * r, z = centerZ() + Math.sin(a) * r;
                    if (!roomy(x, z)) {
                        double[] s = spot(5);
                        x = s[0];
                        z = s[1];
                    }
                    create(MobKind.ANCHOR, x, z, null, false);
                }
                wave(.7f);
                break;
            case BOUNTY: {
                double[] s = spot(6);
                Set<EliteTrait> t = traits(run.floor() >= 2 ? 2 : 1);
                arrive(heavy(), s[0], s[1], t, true);
                how += "\n" + rules(t);
                wave(.8f);
                break;
            }
            case SURVIVE:
                wave(.8f);
                break;
            default:
                waves = 2 + (run.floor() >= 2 ? 1 : 0) + (rand.nextInt(4) == 0 ? 1 : 0) + run.pacts[Pact.ENDURANCE.ordinal()];
                wave(1);
        }
        // Where it is not waves that are counted, the extra ones come on top of whatever else turns up.
        if (room.objective != Objective.SLAY)
            for (int i = 0; i < run.pacts[Pact.ENDURANCE.ordinal()]; i++)
                run.later(100 + 80 * i, new Runnable() {
                    @Override
                    public void run() {
                        if (!over) wave(.6f);
                    }
                });
        wave = 1;
        // Only a change of rules is worth writing across the enemies.
        if (room.objective != Objective.SLAY) run.announce(room.objective.label, how, RoomType.COMBAT.color);
    }

    /** What is different about this one, a line for each: the moment before it arrives is the only one there is to read in. */
    private static String rules(Set<EliteTrait> l) {
        StringBuilder s = new StringBuilder();
        for (EliteTrait t : l) s.append(s.length() == 0 ? "" : "\n").append(t.label).append(": ").append(t.rule);
        return s.toString();
    }

    private MobKind heavy() {
        MobKind best = MobKind.pick(rand, run.act(), 99, false);
        for (int i = 0; i < 4; i++) {
            MobKind k = MobKind.pick(rand, run.act(), 99, false);
            if (k.cost > best.cost) best = k;
        }
        return best;
    }

    void tick() {
        timer++;
        since++;
        seek();
        strays();
        admit();
        anchorsLeft = committed = 0;
        for (Iterator<EntityRiftMob> it = mobs.iterator(); it.hasNext(); ) {
            EntityRiftMob m = it.next();
            if (m.champion && key == null) key = m;
            if (m.isDead || m.getHealth() <= 0) {
                it.remove();
                closing = Math.max(SOONEST, closing - SOONER * (m.elite() ? 4 : 1));
            }
            else if (m.kind == MobKind.ANCHOR) anchorsLeft++;
            else if (!m.kind.boss() && m.brain != null && (m.brain.windup > 0 || m.brain.rushing())) committed++;
        }
        int left = count() - anchorsLeft, few = Scaling.stragglers(run.floor(), Math.max(1, run.fighters().size()));
        boolean keyDead = key != null && (key.isDead || key.getHealth() <= 0);
        if (room.type == RoomType.BOSS) {
            if (keyDead) win();
            return;
        }
        if (key != null && !keyDead && !halved && key.getHealth() < key.getMaxHealth() / 2) {
            halved = true;
            key.stunTicks = Math.max(key.stunTicks, 20);
            wave(.4f);
        }
        switch (room.type == RoomType.ELITE ? Objective.SLAY : room.objective) {
            case SURVIVE:
                if (timer >= closing) win();
                else if (left <= few + 1) wave(run.floor() < 2 ? .45f : .6f);
                break;
            case ANCHORS:
                if (anchorsLeft == 0) win();
                else if (left <= few && since > BREATH) wave(.4f);
                break;
            case BOUNTY:
                if (keyDead) win();
                else if (left <= few && since > BREATH) wave(.45f);
                break;
            default:
                if (wave >= waves) {
                    if (left == 0) win();
                } else if (left <= few) {
                    wave(1 + .1f * wave);
                    wave++;
                }
        }
    }

    /** Ends every remaining enemy without rewards, then hands over to the run. */
    private void win() {
        over = true;
        for (EntityRiftMob m : mobs()) {
            if (m.isDead || m.getHealth() <= 0) continue;
            // Falls apart in its own way, and nobody is paid for it, unless lasting this long was the whole of the work.
            if (room.type == RoomType.COMBAT && room.objective == Objective.SURVIVE) m.hurtDirect(null, 1e6f);
            if (m.getHealth() > 0) m.setHealth(0);
        }
        mobs.clear();
        run.fightWon(this);
    }

    void forceWin() {
        if (!over) win();
    }

    void abort() {
        over = true;
        for (EntityRiftMob m : mobs()) m.setDead();
        mobs.clear();
    }

    String objectiveText() {
        if (room.type == RoomType.BOSS) return "";
        if (room.type == RoomType.ELITE) return "Kill the elite  -  " + left();
        switch (room.objective) {
            case SURVIVE: return "Hold on until closing time  -  " + Math.max(0, (closing - timer + 19) / 20) + "s";
            case ANCHORS: return "Silence the loudspeakers  -  " + anchorsLeft + " left";
            case BOUNTY: return "Kill the marked champion";
            default: return "Wave " + wave + " of " + waves + "  -  " + left();
        }
    }

    private String left() {
        return count() == 0 && wave < waves ? "more are coming" : count() + " left";
    }

    float progress() {
        if (room.type == RoomType.BOSS || room.type == RoomType.ELITE) return -1;
        switch (room.objective) {
            case SURVIVE: return Math.min(1f, timer / (float) closing);
            case ANCHORS: return anchorsTotal == 0 ? 0 : 1 - anchorsLeft / (float) anchorsTotal;
            case BOUNTY: return key == null ? 0 : 1 - key.getHealth() / key.getMaxHealth();
            default: return waves == 0 ? 0 : Math.min(1f, (wave - 1) / (float) waves);
        }
    }
}
