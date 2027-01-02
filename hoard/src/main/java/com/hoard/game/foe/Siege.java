package com.hoard.game.foe;

import com.hoard.engine.cast.Motion;
import com.hoard.engine.cast.Roles;
import com.hoard.engine.land.Places;
import com.hoard.game.Deeds;
import com.hoard.game.Hoard;
import com.hoard.game.Scenes;
import com.hoard.game.fight.Blow;
import com.hoard.game.fight.Fighter;
import com.hoard.game.hero.Story;
import com.hoard.game.net.Wire;
import com.hoard.game.world.LandBlock;
import com.hoard.rpg.Foe;
import com.hoard.rpg.Siege.Stage;
import com.hoard.rpg.story.Facts;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.BlockPos;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * The night the Gilded came to Highwick, as it is fought: see {@link com.hoard.rpg.Siege} for who and how many. There is one of it, for all of
 * us together. It goes by the quest, so nothing of it has to be kept: whoever comes back finds the stage he left, from its beginning.
 */
public final class Siege {
    private static final String TAG = "siege", KILN = "kiln.loose";
    /** The gaps in the battlements a ladder will stand at: z of each. Outside it is one step down from the walk to the top rung. */
    private static final double[] GAPS = {487.5, 514.5, 482.5, 519.5};
    private static final double FOOT = 537.9, FOOT_Y = 112, HEAD = 536.3, HEAD_Y = 122;
    /** The bars: their plane, and the passage's width and height. */
    private static final int BARS = 539, LOW = 498, HIGH = 502, FLOOR = 112, TALL = 6;
    /** As far as this from the gate one is there. */
    private static final double NEAR = 75, GONE = 130;

    private static Siege now;
    /** Ticks until it may begin again by itself, after the driver has put an end to it. */
    private static int rest;

    private static final class Ladder {
        EntityFoe it;
        int gap, number, sent, wait = 46, empty;
        final List<EntityFoe> on = new ArrayList<EntityFoe>();
    }

    private final WorldServer w;
    /** Begun by hand, and no quest is asked about it. */
    private final boolean tried;
    private Stage stage;
    private int ticks, lone, over;
    private final List<EntityFoe> ours = new ArrayList<EntityFoe>(), theirs = new ArrayList<EntityFoe>();
    private final List<Ladder> ladders = new ArrayList<Ladder>();
    private final List<Object[]> later = new ArrayList<Object[]>();
    private int laid, wave = -1, quiet, booms;
    private boolean woken, open;
    /** Who is on the wrong side of the gate, and for how many ticks. */
    private final java.util.Map<Integer, Integer> without = new java.util.HashMap<Integer, Integer>();

    private Siege(WorldServer w, boolean tried) {
        this.w = w;
        this.tried = tried;
    }

    static void register() {
        Deeds.listen((who, what, which) -> {
            if (now != null && what.equals(Deeds.DIED) && now.near(who, GONE)) now.lost(who);
        });
    }

    static void clear() {
        now = null;
        rest = 0;
    }

    /** For trying it out: this stage from its beginning, whatever the story says. Null puts an end to it. */
    public static void start(EntityPlayerMP p, Stage s) {
        if (now != null) now.end();
        now = null;
        rest = 1200;
        sweep(p.worldObj);
        if (s == null) return;
        now = new Siege((WorldServer) p.worldObj, true);
        now.begin(s);
        double[] c = now.camp();
        p.playerNetServerHandler.setPlayerLocation(c[0], c[1], c[2], (float) c[3], 0);
    }

    /** What it is at, for whoever asks, or null. */
    public static Stage stage() {
        return now == null ? null : now.stage;
    }

    static void tick(WorldServer w) {
        if (rest > 0) rest--;
        if (now == null) {
            if (w.getTotalWorldTime() % 20 != 7 || rest > 0) return;
            for (EntityPlayer p : w.playerEntities) {
                if (!(p instanceof EntityPlayerMP) || p.getDistanceSq(534, 112, 500) > NEAR * NEAR) continue;
                sweep(w);
                Stage s = com.hoard.rpg.Siege.at(Story.of((EntityPlayerMP) p).tale.step(com.hoard.rpg.Siege.QUEST));
                if (s == null) continue;
                now = new Siege(w, false);
                now.begin(s);
                return;
            }
            return;
        }
        if (now.w == w) now.tick();
    }

    // ---- the ground it is fought on

    private static Places.Place mark(String name) {
        return Hoard.places().one(name);
    }

    /** Where whoever falls gets up again, and where it is begun from: x y z yaw. */
    private double[] camp() {
        Places.Place d = mark("door court");
        return stage.ground.equals("wall") ? new double[]{533.2, 121.05, 514.5, -72} : stage == Stage.HALL ? new double[]{d.x + 6, d.y + .05, d.z, 90} : new double[]{522.5, 112.05, 503.5, -95};
    }

    /** Whoever was behind bars that are not there any more. */
    private static void sweep(World w) {
        bars(w, false);
    }

    private static void bars(World w, boolean shut) {
        for (int z = LOW; z <= HIGH; z++)
            for (int y = FLOOR; y < FLOOR + TALL; y++) {
                BlockPos p = new BlockPos(BARS, y, z);
                boolean is = w.getBlockState(p).getBlock() == Hoard.LAND && w.getBlockState(p).getValue(LandBlock.SORT) == 1;
                if (shut && w.isAirBlock(p)) w.setBlockState(p, Hoard.LAND.getDefaultState().withProperty(LandBlock.SORT, 1), 2);
                if (!shut && is) w.setBlockToAir(p);
            }
    }

    // ---- who is there

    private boolean near(EntityPlayer p, double far) {
        return p.worldObj == w && p.getDistanceSq(534, 112, 500) < far * far;
    }

    /** Those of us who are in it. */
    private List<EntityPlayerMP> us() {
        List<EntityPlayerMP> l = new ArrayList<EntityPlayerMP>();
        for (EntityPlayer p : w.playerEntities) if (p instanceof EntityPlayerMP && !p.isSpectator() && near(p, GONE)) l.add((EntityPlayerMP) p);
        return l;
    }

    private EntityFoe add(String kind, double x, double y, double z, float yaw, boolean us) {
        EntityFoe f = Foes.put(w, kind, x, y, z, TAG);
        f.rotationYaw = f.rotationYawHead = f.renderYawOffset = yaw;
        f.home(f.posX, f.posY, f.posZ, yaw);
        f.among = com.hoard.rpg.Siege.AMONG;
        if (us) {
            f.ally();
            f.field = stage.ground.equals("wall") ? 9 : 13;
            ours.add(f);
        } else {
            f.side("gilded");
            f.field = 99;
            theirs.add(f);
        }
        return f;
    }

    private void tell(String what, double x, double y, double z, double much) {
        NBTTagCompound t = new NBTTagCompound();
        t.setString("what", what);
        t.setString("stage", stage.name());
        t.setInteger("t", ticks);
        t.setDouble("x", x);
        t.setDouble("y", y);
        t.setDouble("z", z);
        t.setDouble("much", much);
        t.setBoolean("open", open);
        t.setBoolean("kiln", facts().flag(KILN));
        Wire.toAll(w, "siege", t);
    }

    private void tell(String what) {
        tell(what, 0, 0, 0, 0);
    }

    private Facts facts() {
        for (EntityPlayerMP p : us()) return Story.of(p).tale;
        for (EntityPlayer p : w.playerEntities) return Story.of((EntityPlayerMP) p).tale;
        return new com.hoard.rpg.story.Tale();
    }

    private void later(int ticks, Runnable r) {
        later.add(new Object[]{ticks, r});
    }

    // ---- one stage after another

    private void begin(Stage s) {
        for (EntityFoe f : ours) f.setDead();
        for (EntityFoe f : theirs) f.setDead();
        for (Ladder l : ladders) l.it.setDead();
        // Those who were left lying about by a world that was put away in the middle of it.
        for (EntityFoe f : Foes.all()) if (f.tag.equals(TAG)) f.setDead();
        ours.clear();
        theirs.clear();
        ladders.clear();
        later.clear();
        stage = s;
        ticks = laid = over = quiet = booms = lone = 0;
        wave = -1;
        woken = false;
        open = s.ordinal() > Stage.GATE.ordinal();
        // In the night before one may still come home by the front door.
        bars(w, !open && s != Stage.NIGHT);
        List<String> who = com.hoard.rpg.Siege.ours(s, facts());
        int front = 0, back = 0;
        for (String k : who) {
            boolean shoots = Foe.of(k).way == Foe.Way.RANGED;
            double[] at = s == Stage.HALL ? hall(front++) : s == Stage.WON ? court(front++) : s.ground.equals("wall") ? wall(shoots ? 10 + back++ : front++) : shoots ? new double[]{517.5 - back % 2 * 2, 112, 494.5 + back++ * 4.2} : court(front++);
            EntityFoe f = add(k, at[0], at[1], at[2], s == Stage.HALL ? 90 : -90, true);
            f.job(Motion.STAND);
        }
        double[] c = camp();
        for (EntityPlayerMP p : us()) Fighter.of(p).camp(c[0], c[1], c[2], (float) c[3]);
        if (s == Stage.COURT || s == Stage.HALL) wave(0);
        if (s == Stage.HALL && Foe.known("orla")) for (EntityPlayerMP p : us()) Story.of(p).tale.raise("orla.waits");
        tell("stage");
    }

    /** Places on the walk: the hand-to-hand ones beside the gaps, and whoever shoots between them. */
    private static double[] wall(int i) {
        double[][] front = {{532.4, 121, 485}, {532.2, 121, 518}, {531.8, 121, 489.4}, {531.8, 121, 521.6}, {531.8, 121, 481}, {531.8, 121, 511.8}, {531.8, 121, 487}};
        double[][] back = {{533.8, 121, 484.7}, {533.8, 121, 516.9}, {533.8, 121, 489.6}, {533.8, 121, 521.6}, {533.8, 121, 480.4}};
        return i >= 10 ? back[(i - 10) % back.length] : front[i % front.length];
    }

    private static double[] court(int i) {
        return new double[]{524.5 - i / 4 * 2.6, 112, 500.5 + (i % 2 == 0 ? 1 : -1) * (1.8 + i % 4 / 2 * 3)};
    }

    private static double[] hall(int i) {
        Places.Place d = mark("door court");
        return new double[]{d.x + 4.5 + i / 2 * 2, d.y, d.z + (i % 2 == 0 ? -3.4 : 3.4)};
    }

    private void won() {
        if (!stage.holds.isEmpty() && !tried) for (EntityPlayerMP p : us()) Deeds.tell(p, Deeds.HELD, stage.holds);
        Stage next = stage.next();
        if (next == Stage.WON) {
            finish();
            return;
        }
        begin(next);
    }

    /** Everybody of theirs who is left has seen enough, and everybody of ours may shout. */
    private void finish() {
        stage = Stage.WON;
        ticks = 0;
        for (EntityFoe f : theirs) if (!f.isDead) f.setDead();
        theirs.clear();
        tell("stage");
        cheer();
    }

    private void end() {
        for (EntityFoe f : ours) f.setDead();
        for (EntityFoe f : theirs) f.setDead();
        for (Ladder l : ladders) l.it.setDead();
        bars(w, false);
        tell("end");
        if (now == this) now = null;
    }

    /** One of us is down. If nobody else is on his feet it begins again, from where this stage began. */
    private void lost(EntityPlayerMP who) {
        for (EntityPlayerMP p : us()) if (p != who && !Fighter.of(p).isDying() && p.isEntityAlive() && p.getHealth() > 0) return;
        if (stage == Stage.WON) return;
        // The lights have been seen: nobody has to wait for them a second time.
        begin(stage == Stage.NIGHT ? Stage.NIGHT : stage);
        for (EntityPlayerMP p : us()) Fighter.of(p).settle(40);
    }

    private void cheer() {
        for (EntityFoe f : ours) if (!f.isDead && !f.acting() && f.mind.has("taunt")) later(w.rand.nextInt(16), () -> {
            if (f.isDead || f.acting()) return;
            f.begin("taunt");
            f.sound("attack", 1);
        });
    }

    // ---- every tick

    private void tick() {
        ticks++;
        List<EntityPlayerMP> us = us();
        if (us.isEmpty()) {
            // Nobody there to see it: it waits for whoever comes back, from the beginning.
            if (++lone > 100) {
                end();
                rest = 0;
            }
            return;
        }
        lone = 0;
        if (!tried && ticks % 20 == 0 && stage != Stage.WON) {
            // The quest has gone another way, or is over: so are we.
            Stage is = com.hoard.rpg.Siege.at(facts().step(com.hoard.rpg.Siege.QUEST));
            if (is == null) {
                if (stage == Stage.HALL) finish();
                else end();
                return;
            }
        }
        for (Iterator<Object[]> i = new ArrayList<Object[]>(later).iterator(); i.hasNext(); ) {
            Object[] o = i.next();
            o[0] = (Integer) o[0] - 1;
            if ((Integer) o[0] > 0) continue;
            later.remove(o);
            ((Runnable) o[1]).run();
        }
        ours.removeIf(f -> f.isDead);
        theirs.removeIf(f -> f.isDead);
        for (EntityFoe f : theirs) drowns(f);
        // One of ours has gone over the edge after somebody. He has climbed up again, somehow.
        for (EntityFoe f : ours) if (f.posY < 104) f.setPosition(f.homeX, f.homeY, f.homeZ);
        if (!open && stage != Stage.NIGHT) for (EntityPlayerMP p : us) outside(p);
        int n = us.size();
        switch (stage) {
            case NIGHT: night(us); break;
            case WALL: climbed(n); break;
            case GATE: gate(n); break;
            case COURT: entered(n); break;
            case HALL: inside(us); break;
            default: if (ticks > 20 * 40) end();
        }
        if (now == this && ticks % 40 == 0) tell("stage");
    }

    /** Whoever is before the gate when it is shut, or has gone over the wall, is seen from up there, and somebody lets down a rope. */
    private void outside(EntityPlayerMP p) {
        // (the ledge at the foot of the wall, either side of the gatehouse, is where one comes down)
        boolean out = (p.posX > 540.2 || p.posX > 535.4 && Math.abs(p.posZ - 500.5) > 8) && p.posY < 119 && p.getDistanceSq(541, 112, 500.5) < 40 * 40 && !Fighter.of(p).isDying();
        Integer was = without.get(p.getEntityId());
        if (!out) without.remove(p.getEntityId());
        else if (was == null || was < 50) without.put(p.getEntityId(), was == null ? 1 : was + 1);
        else {
            without.remove(p.getEntityId());
            double[] c = camp();
            p.playerNetServerHandler.setPlayerLocation(c[0], c[1], c[2], (float) c[3], 0);
            Fighter.of(p).settle(40);
            Foes.noise(w, "land", c[0], c[1], c[2], 1, 1);
        }
    }

    /** Off the rock, and into the lake or the dark: nobody has to go and look for him. */
    private void drowns(EntityFoe f) {
        if (f.rungs == null && f.posY < 104 && stage.ordinal() < Stage.COURT.ordinal() && f.ticksExisted > 60) f.take(falls(f, null));
    }

    private static Blow falls(EntityFoe f, EntityPlayerMP by) {
        Blow b = new Blow(by, 9999, 10, 3);
        b.heavy = true;
        b.by = "fall";
        b.at = new Vec3(f.posX, f.posY + 1, f.posZ);
        b.way = new Vec3(.3, 0, 0);
        return b;
    }

    /** It is quiet until somebody is up there to see it. Nobody waits for that for ever. */
    private void night(List<EntityPlayerMP> us) {
        if (!woken) {
            boolean up = ticks > 20 * 100;
            for (EntityPlayerMP p : us) up |= p.posY > 118.5 && p.posX > 524 && p.posX < 540;
            if (!up) {
                ticks = Math.min(ticks, 20 * 100);
                return;
            }
            woken = true;
            ticks = 1;
            tell("night");
            return;
        }
        double s = ticks / 20.0;
        if (ticks == (int) (20 * com.hoard.rpg.Siege.HORN)) horn(us);
        if (ticks == (int) (20 * com.hoard.rpg.Siege.HORN) + 90) {
            horn(us);
            cheer();
        }
        if (s < com.hoard.rpg.Siege.NIGHT) return;
        begin(Stage.WALL);
    }

    /** From down there. One hears where it is. */
    private void horn(List<EntityPlayerMP> us) {
        tell("horn", 600, 104, 474, 1);
    }

    private void climbed(int n) {
        furnace();
        ladders(n);
        // The ones with bows stand off on the rock before the gate, where only somebody else with a bow has anything to say to them.
        int bows = 0;
        for (EntityFoe f : theirs) if (f.kind.way == Foe.Way.RANGED) bows++;
        if (bows < (n > 2 ? 3 : 2) && ticks % 240 == 60 && laid < many(n)) {
            EntityFoe f = add("gilded archer", 551.5, 112, 497.5 + w.rand.nextInt(3) * 3, 90, false);
            f.home(549.5 - w.rand.nextInt(3), f.posY, f.posZ, 90);
        }
        if (!laddersDone(n)) return;
        boolean left = false;
        for (EntityFoe f : theirs) left |= f.kind.way != Foe.Way.RANGED;
        if (left) return;
        if (++over == 20) cheer();
        if (over > 110) won();
    }

    /** So many ladders in all: one of them never gets across the causeway if Kiln is awake above it. */
    private int many(int n) {
        return com.hoard.rpg.Siege.ladders(stage, n) - (facts().flag(KILN) ? 1 : 0);
    }

    /** He leans out now and then, and whoever stands before the gate wishes he stood somewhere else. */
    private void furnace() {
        if (ticks % 460 != 130 || !facts().flag(KILN)) return;
        tell("kiln");
        for (int i = 32; i < 78; i += 11) later(i, () -> {
            for (EntityFoe f : theirs) {
                if (f.isDead || f.rungs != null || f.posX < 542 || Math.abs(f.posZ - 500.5) > 9) continue;
                Blow b = new Blow(null, 16, 20, 2);
                b.by = "fire";
                b.at = new Vec3(f.posX, f.posY + 1, f.posZ);
                b.way = new Vec3(1, 0, 0);
                f.take(b);
            }
        });
    }

    private boolean laddersDone(int n) {
        return ladders.isEmpty() && laid >= many(n);
    }

    private void ladders(int n) {
        if (ladders.size() < com.hoard.rpg.Siege.laddersAtOnce(stage, n) && laid < many(n) && ticks > 30 && ticks >= quiet) {
            int gap = -1;
            for (int i = 0; i < GAPS.length; i++) {
                int g = (laid + i) % GAPS.length;
                boolean free = true;
                for (Ladder l : ladders) free &= l.gap != g;
                if (free && gap < 0) gap = g;
            }
            lay(gap);
            // Long enough apart that one can be seen to before one has to run to the next.
            quiet = ticks + (laid == 1 ? 260 : 150);
        }
        int about = 0;
        for (EntityFoe f : theirs) if (f.kind.way != Foe.Way.RANGED) about++;
        for (Iterator<Ladder> i = ladders.iterator(); i.hasNext(); ) {
            Ladder l = i.next();
            if (l.it.isDead) {
                i.remove();
                for (EntityFoe f : l.on) if (!f.isDead && f.rungs != null) {
                    f.rungs = null;
                    f.legs.vx = 5;
                    f.legs.vy = 1;
                    f.take(falls(f, l.it.by));
                }
                continue;
            }
            l.on.removeIf(f -> f.isDead || f.rungs == null);
            String[] crew = com.hoard.rpg.Siege.crew(stage, l.number);
            if (l.wait > 0) l.wait--;
            if (l.wait == 0 && l.sent < crew.length && about < com.hoard.rpg.Siege.atOnce(stage, n)) {
                EntityFoe f = add(crew[l.sent++], FOOT, FOOT_Y + 1, GAPS[l.gap], 90, false);
                f.setPosition(FOOT, FOOT_Y, GAPS[l.gap]);
                f.climbs(FOOT, FOOT_Y, HEAD, HEAD_Y, GAPS[l.gap], 90, 2.1);
                // Where they mean to get to: down the stairs, and to the bars from the inside.
                if (stage == Stage.GATE) f.home(525.5, 112, 500.5, -90);
                else f.home(533, 121, GAPS[l.gap], 90);
                l.on.add(f);
                l.wait = 74;
                about++;
            }
            // Nobody left on it, and nobody to come: one of ours sees to it, if we do not.
            if (l.sent >= crew.length && l.on.isEmpty() && ++l.empty > 120) l.it.take(falls(l.it, null));
        }
    }

    private void lay(int gap) {
        Ladder l = new Ladder();
        l.gap = gap;
        l.number = laid++;
        l.it = new EntityFoe(w).become("siege ladder");
        l.it.tag = TAG;
        l.it.side("gilded");
        l.it.setLocationAndAngles(FOOT, FOOT_Y, GAPS[gap], 90, 0);
        l.it.home(FOOT, FOOT_Y, GAPS[gap], 90);
        w.spawnEntityInWorld(l.it);
        l.it.begin("raise");
        ladders.add(l);
        later(27, () -> {
            Foes.noise(w, "siege.ladder", HEAD, HEAD_Y, GAPS[gap], 2, 1);
            tell("ladder", HEAD, HEAD_Y, GAPS[gap], 1);
        });
    }

    /** They have something heavy with them. It is good iron, and Marrow's grandfather made it. */
    private void gate(int n) {
        furnace();
        ladders(n);
        if (!laddersDone(n) || booms < 5) {
            // Those who swing it have somebody breathing down their necks.
            if (ticks % (facts().flag(KILN) ? 190 : 130) == 100) {
                booms++;
                Foes.noise(w, "siege.ram", BARS, 114, 500.5, 2.6f, 1);
                tell("boom", BARS, 114, 500.5, 1);
            }
            return;
        }
        if (!theirs.isEmpty()) {
            over = 0;
            return;
        }
        over++;
        if (over == 24) cheer();
        // It is over, and everybody thinks so. Then there is a sound that nobody of theirs can be making.
        if (over != 130) return;
        for (EntityPlayerMP p : us()) {
            Scenes.play(p, "siege.bars", () -> {
                if (now != this || stage != Stage.GATE) return;
                opens();
                bars(w, false);
                won();
            });
            break;
        }
        // While one looks on, and a little after she has put her hand to it.
        later(118, this::opens);
    }

    private void opens() {
        if (open) return;
        open = true;
        tell("opens", BARS, 114, 500.5, 1);
        Foes.noise(w, "siege.bars", BARS, 115, 500.5, 2.4f, 1);
    }

    private void wave(int i) {
        wave = i;
        String[][] all = com.hoard.rpg.Siege.waves(stage, us().size());
        Places.Place d = mark("door court");
        for (int k = 0; k < all[i].length; k++) {
            String kind = all[i][k];
            if (stage == Stage.HALL) {
                // On the threshold, with their backs to the hall. Somebody in there has let them by.
                EntityFoe g = add(kind, d.x - 7 - k / 3 * 2, d.y, d.z + (k % 3 - 1) * 1.7, -90, false);
                // And there they stay, and mind the door. Whoever has got by them has somebody else to see.
                g.home(d.x + 1, d.y, d.z + (k % 3 - 1) * 1.7, -90);
                g.field = 12;
                continue;
            }
            boolean shoots = Foe.of(kind).way == Foe.Way.RANGED;
            EntityFoe f = add(kind, 544.5 + k / 3 * 2.2, 112, 500.5 + (k % 3 - 1) * 1.4, 90, false);
            f.home(shoots ? 530.5 : 522.5, 112, 500.5 + (k % 3 - 1) * 3, 90);
        }
    }

    private void entered(int n) {
        String[][] all = com.hoard.rpg.Siege.waves(stage, n);
        if (wave + 1 < all.length && theirs.size() <= 1 + n / 2 && ++quiet > 50) {
            quiet = 0;
            wave(wave + 1);
            tell("wave", 541, 112, 500.5, wave);
            return;
        }
        if (wave + 1 < all.length || !theirs.isEmpty()) return;
        if (++over == 16) cheer();
        if (over > 90) won();
    }

    private void inside(List<EntityPlayerMP> us) {
        // What is left is between her and us: see whoever sits at the mark "seat orla".
        boolean done = !Foe.known("orla"), hers = false;
        for (EntityPlayerMP p : us) hers |= Story.of(p).tale.flag("felled.orla");
        // Nobody holds a door for her after that.
        if (hers) for (EntityFoe f : new ArrayList<EntityFoe>(theirs)) if (f.health() > 0) f.take(falls(f, null));
        done |= hers;
        if (!theirs.isEmpty()) return;
        if (done && ++over > 60) finish();
    }
}
