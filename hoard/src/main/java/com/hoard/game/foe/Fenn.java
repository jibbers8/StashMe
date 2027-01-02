package com.hoard.game.foe;

import com.hoard.engine.cast.Motion;
import com.hoard.game.fight.Blow;
import com.hoard.game.fight.Combat;
import com.hoard.game.hero.Story;
import com.hoard.rpg.Foe;
import com.hoard.rpg.Guests;
import com.hoard.rpg.Water;
import com.hoard.rpg.story.Facts;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Lord Edric Fenn. The water in his hall is his breath: it stands as high as he is well, and it goes down with every blow that shakes him. All
 * he fights with comes out of it, and so do his bow, his going under and his tide. Break him, and it runs out through the floor; then he is a
 * gentleman with a sword on bare stone until he has called it back, and somebody heavy-handed can talk him out of that.
 */
final class Fenn extends Lord {
    private static final int SWORD = com.hoard.engine.cast.Fenn.SWORD, HOOK = com.hoard.engine.cast.Fenn.HOOK, LOW = com.hoard.engine.cast.Fenn.LOW;
    /** How high it stands, in blocks, and whether it has run out. */
    private double water = .3;
    private boolean dry;
    /** 0 here, 1 going down, 2 gone, 3 on his way up. */
    private int under, left, moves, parched, rows;
    private double px, pz;
    private final List<Wave> waves = new ArrayList<Wave>();
    /** How supper went: whether he owes us something, whether the sluice is open, and how high his water stands for it. */
    private boolean obliged, leaks;
    private double deep = 1;
    /** Who gets up with him, by name, and who has. */
    private List<String> cross = new ArrayList<String>();
    private final List<EntityFoe> court = new ArrayList<EntityFoe>();

    /** What runs over the water: round and outwards from a place, or all in one line. */
    private static final class Wave {
        double x, z, wayX, wayZ, at, far, speed;
        boolean line;
        Blow blow;
        final List<Entity> had = new ArrayList<Entity>();
    }

    Fenn(EntityFoe me, double x, double y, double z, double far) {
        super(me, x, y, z, far);
        me.extra = (float) water;
    }

    @Override
    int sits() {
        return Motion.SIT;
    }

    @Override
    void wakes(Entity who) {
        me.lost = 0;
        dry = false;
        moves = rows = 0;
        supped(who instanceof EntityPlayerMP ? (EntityPlayerMP) who : null);
        rest("under", 8);
        rest("tide", 4);
    }

    @Override
    void turned(int act) {
        // That was the wrong thing for it. He lets go of what he has and puts his hand down for something better.
        here();
        dry = false;
        me.lost = 0;
        rest("under", 2);
        rest("tide", 2);
        rest("wells", 5);
        rows = 0;
        if (act == 2 && obliged) says("No hook. I did *say*.");
    }

    @Override
    void leaves() {
        for (EntityFoe f : court) f.setDead();
        court.clear();
        here();
        dry = false;
        me.lost = 0;
        waves.clear();
    }

    @Override
    void yields() {
        for (EntityFoe f : court) if (!f.isDead && f.dying < 0) f.peace = true;
        here();
        waves.clear();
        dry = true;
        me.lost = 0;
    }

    @Override
    void brokenUp() {
        super.brokenUp();
        here();
        dry = true;
        me.lost &= ~LOW;
        rows = parched = 0;
        Foes.noise(me.worldObj, "splash", me.posX, me.posY, me.posZ, 2.4f, .5f);
    }

    @Override
    void upAgain() {
        super.upAgain();
        me.begin("gasp");
    }

    @Override
    void struck(Blow b) {
        super.struck(b);
        if (act < 1 || act > 3) return;
        // Everybody who has been out on the mere in a storm knows that.
        if ((b.prime == Blow.Prime.CHARGED || b.had == Blow.Prime.CHARGED) && water > .2) {
            b.poise *= 1.6f;
            Kiln.shows(me, "charged", me.posX, me.posY + 1, me.posZ);
        }
        // It does not come to somebody who is being hit.
        if (b.heavy && me.acting() && me.move == null && me.act.name.equals("call")) {
            me.drop();
            me.begin("reel");
            parched = 0;
        }
    }

    /** Nobody finds him down there. */
    @Override
    boolean slips(Blow b, double wx, double wz) {
        return under == 2 || super.slips(b, wx, wz);
    }

    /** Back among us, wherever he was. */
    private void here() {
        if (under == 2) {
            me.setPosition(px, cy, pz);
            me.legs.still();
        }
        if (under > 0) me.away = me.safe = false;
        under = 0;
    }

    private void waters() {
        double want = act == SEAT || act == HOME ? .3 : act >= YIELDED || dry || me.isBroken() ? 0 : stands(Math.max(0, me.poise / me.kind.poise));
        if (dry && me.acting() && me.act.name.equals("call")) want = stands(1) * Math.min(1, me.actTime / 1.15);
        water += Math.max(-.07, Math.min(.05, want - water));
        me.extra = (float) Math.max(0, water);
    }

    private double stands(double poise) {
        return Math.min(.95, Water.stands(act, poise) * deep);
    }

    // ---- supper

    /** Before anybody is near enough to see them: who sits there this evening, and which of them is alive. */
    private void lays() {
        EntityPlayerMP p = null;
        for (EntityPlayer o : me.worldObj.playerEntities) if (o instanceof EntityPlayerMP) {
            if (Guests.alive(Story.of((EntityPlayerMP) o).tale) != null) return;
            if (!o.isSpectator() && Legs.sq(o.posX - cx, o.posZ - cz) < 60 * 60) p = (EntityPlayerMP) o;
        }
        if (p == null || !Guests.may(Story.of(p).tale)) return;
        for (String f : Guests.deal(r)) Story.of(p).tale.raise(f);
        Story.of(p).tale.raise("sup.set");
    }

    /** Somebody has drawn at his table, and not for the first time. */
    static void rude(EntityPlayerMP p) {
        if (!Guests.on(Story.of(p).tale)) return;
        for (EntityFoe f : Foes.all()) if (f.worldObj == p.worldObj && f.mind instanceof Fenn && f.getDistanceSqToEntity(p) < 45 * 45) ((Fenn) f.mind).affront(p);
    }

    private void affront(EntityPlayerMP p) {
        if (act != SEAT || !Guests.on(Story.of(p).tale)) return;
        for (String f : new String[]{"sup.rude", "sup.done", "met.fenn"}) Story.of(p).tale.raise(f);
        says("Not at *table*.");
        rise(p);
    }

    @Override
    void hurt(Blow b) {
        if (act == SEAT && b.from instanceof EntityPlayerMP) affront((EntityPlayerMP) b.from);
        super.hurt(b);
    }

    /** He does not get up while there is still something to be said, or to be found. */
    @Override
    void talked(EntityPlayerMP p) {
        if (act != SEAT || !Guests.on(Story.of(p).tale)) super.talked(p);
    }

    private void supped(EntityPlayerMP p) {
        for (EntityPlayer o : me.worldObj.playerEntities) if (p == null && o instanceof EntityPlayerMP) p = (EntityPlayerMP) o;
        if (p == null) return;
        Facts f = Story.of(p).tale;
        obliged = Guests.obliged(f);
        leaks = Guests.friend(f);
        deep = Guests.water(f);
        cross = Guests.against(f);
    }

    /** What he says goes over the whole hall. */
    private void says(String words) {
        NBTTagCompound t = new NBTTagCompound();
        t.setString("words", words);
        Foes.tell(me, "says", t);
    }

    /** What came of it, a little after he is on his feet. */
    private void consequences() {
        if (act != 1) return;
        if (actFor == 90 && leaks) says("Somebody has left the sluice open. At *my* table.");
        if (actFor != 70 || court.size() > 0) return;
        int n = 0;
        for (String w : cross) {
            EntityFoe f = new EntityFoe(me.worldObj);
            double a = Math.toRadians(70 + n * 220), x = cx + Math.cos(a) * 6, z = cz + Math.sin(a) * 6;
            f.setLocationAndAngles(x, cy, z, me.yawTo(x, z) + 180, 0);
            f.become("fenn " + w);
            f.home(x, cy, z, f.rotationYaw);
            f.forceSpawn = true;
            me.worldObj.spawnEntityInWorld(f);
            if (f.mind.has("rise")) f.begin("rise");
            if (target != null) f.mind.hearOf(target, 20 + n * 30);
            court.add(f);
            n++;
        }
    }

    @Override
    void tick() {
        sitsOn("fenn chair");
        if (act == SEAT && me.ticksExisted % 10 == 0) lays();
        consequences();
        waters();
        for (int i = waves.size() - 1; i >= 0; i--) if (!runs(waves.get(i))) waves.remove(i);
        if (under > 1 && act >= 1 && act <= 3) {
            since++;
            goesUnder();
            return;
        }
        super.tick();
    }

    private boolean runs(Wave w) {
        double was = w.at;
        w.at += w.speed / 20;
        for (EntityPlayer p : me.worldObj.playerEntities) {
            if (!(p instanceof EntityPlayerMP) || w.had.contains(p)) continue;
            double dx = p.posX - w.x, dz = p.posZ - w.z, d = w.line ? dx * w.wayX + dz * w.wayZ : Math.sqrt(dx * dx + dz * dz);
            if (d > w.at + .3 || d < was - .9 || d < 0 || Math.abs(p.posY - cy) > 2.6 || w.line && Math.abs(dx * w.wayZ - dz * w.wayX) > far + 4) continue;
            // Over it, or on something; or with stone before one, on which it breaks.
            if (p.posY - cy > (w.line ? .5 : .3)) continue;
            double back = w.line ? 3 : d, ux = w.line ? w.wayX : dx / Math.max(.1, d), uz = w.line ? w.wayZ : dz / Math.max(.1, d);
            if (!Ways.blow(me.worldObj, p.posX - ux * back, cy + 1.2, p.posZ - uz * back, p.posX, cy + 1, p.posZ)) continue;
            w.had.add(p);
            w.blow.way = new Vec3(ux, 0, uz);
            w.blow.at = new Vec3(p.posX, p.posY + .5, p.posZ);
            landed(Combat.strike((EntityPlayerMP) p, w.blow), w.blow, (EntityPlayerMP) p);
        }
        return w.at < w.far;
    }

    private void wave(Foe.Move m, boolean line) {
        Wave w = new Wave();
        double a = Math.toRadians(me.rotationYaw);
        w.x = me.posX;
        w.z = me.posZ;
        w.wayX = -Math.sin(a);
        w.wayZ = Math.cos(a);
        w.line = line;
        w.at = .8;
        w.speed = line ? Water.TIDE : Water.BOW;
        w.far = line ? far * 2 + 4 : far + 4;
        w.blow = me.blow(m, 1);
        waves.add(w);
        NBTTagCompound t = new NBTTagCompound();
        t.setDouble("x", w.x);
        t.setDouble("z", w.z);
        t.setDouble("wx", w.wayX);
        t.setDouble("wz", w.wayZ);
        t.setBoolean("line", line);
        t.setFloat("speed", (float) w.speed);
        t.setFloat("far", (float) w.far);
        Foes.tell(me, "wave", t);
        Foes.noise(me.worldObj, "splash", me.posX, me.posY, me.posZ, line ? 3 : 2, line ? .45f : .7f);
    }

    @Override
    void strikes(Foe.Move m) {
        if (m.act.equals("wells")) return;
        if (m.act.equals("swirl") && !dry) Foes.noise(me.worldObj, "splash", me.posX, me.posY, me.posZ, 1.6f, .8f);
        if (m.act.equals("bow")) wave(m, false);
        else if (m.act.equals("tide")) wave(m, true);
        else super.strikes(m);
    }

    /** What the hook has hold of comes with it. */
    @Override
    void landed(Blow.Outcome o, Blow b, EntityPlayerMP p) {
        super.landed(o, b, p);
        if (o != Blow.Outcome.HURT || !b.by.endsWith(" haul")) return;
        rest = 0;
        rest("butt", 0);
        NBTTagCompound t = new NBTTagCompound();
        t.setInteger("who", p.getEntityId());
        Foes.tell(me, "hauls", t);
    }

    @Override
    void during(String what, float t) {
        if (what.equals("wake")) leavesChair(t, 1.2, 2.6, 2.2);
        if (what.equals("fetch") && t > .88 && me.lost == 0) {
            me.lost = act == 2 && !obliged ? HOOK : SWORD;
            Foes.noise(me.worldObj, "splash", me.posX, me.posY, me.posZ, 1.4f, 1.1f);
        }
        if (what.equals("call") && t > 1.15) dry = false;
        if (what.equals("wells") && target != null) for (int i = 0; i < 3; i++) if (t >= .9f + i * .34f && t < .9f + i * .34f + .05f * me.slow()) spring();
        if (what.equals("glide") && t > .5f && t < 1.05f && !dry && me.ticksExisted % 3 == 0) Foes.noise(me.worldObj, "splash", me.posX, me.posY, me.posZ, .7f, 1.3f);
    }

    /** One of them, where whoever it is will be if nothing occurs to him. */
    private void spring() {
        double x = target.posX + Shots.goingX(target) * .8, z = target.posZ + Shots.goingZ(target) * .8;
        if (Legs.sq(x - cx, z - cz) > (far + 2) * (far + 2) || Ways.solid(me.worldObj, x, cy + .6, z)) {
            x = target.posX;
            z = target.posZ;
        }
        Shots.erupt(me, "spout", x, cy + water, z, com.hoard.rpg.Rise.WELL.wait, com.hoard.rpg.Rise.WELL.wide, me.blow(me.kind.move("wells"), 1));
    }

    @Override
    boolean may(Foe.Move m) {
        boolean hook = (me.lost & HOOK) != 0, low = (me.lost & LOW) != 0 && !hook;
        switch (m.act) {
            case "haul": case "butt": return hook;
            case "reap": return hook;
            case "cut": return !hook && !low;
            case "lunge": return !hook;
            case "glide": return low && !dry;
            case "swirl": return !hook;
            case "bow": return !dry && !hook && water > .15;
            case "wells": return act >= (obliged ? 3 : 2) && !dry && water > .15;
            default: return false;
        }
    }

    @Override
    void finished(Foe.Move m, boolean goesOn) {
        if (m == null && under == 1) {
            sinks();
            return;
        }
        if (m != null) moves++;
        super.finished(m, goesOn);
        // With the water round his knees he is at home, and does not wait to be asked.
        if (m != null && !dry) rest = rest * 3 / 5;
        if (m != null && !goesOn && !dry && (me.lost & HOOK) == 0 && ++rows % 2 == 0) {
            me.lost ^= LOW;
            rest = Math.max(rest, 9);
        }
    }

    @Override
    void fight(double gap, double side) {
        if (under == 3) {
            under = 0;
            me.safe = false;
        }
        if (under == 1) {
            // Knocked out of it before he was gone.
            under = 0;
            me.safe = false;
        }
        if (me.lost == 0) {
            me.begin("fetch");
            return;
        }
        double off = Math.abs(side);
        if (dry) {
            // He has had enough of standing on stone.
            if (++parched > (leaks ? 130 : 70) + act * 10 && gap > 2.2 || parched > (leaks ? 250 : 170)) {
                parched = 0;
                me.begin("call");
                return;
            }
        } else if (rest <= 0) {
            if (act >= 2 && !obliged && ready("under") && (gap > 7 || moves >= 4)) {
                moves = 0;
                rest("under", 11);
                me.legs.stop();
                me.begin("under");
                under = 1;
                Foes.noise(me.worldObj, "splash", me.posX, me.posY, me.posZ, 1.2f, .6f);
                return;
            }
            if (act == 3 && ready("tide") && off < 25 && gap > 2.5) {
                does("tide");
                return;
            }
        }
        if (gap < 5 && about(gap, side)) return;
        face(me.kind.turn);
        Foe.Move m = rest > 0 || off > 40 ? null : any(gap);
        if (m != null) {
            does(m.act);
            return;
        }
        double stand = act == 2 ? 4.4 : me.kind.stand;
        // He does not run after anybody. He walks, and the floor is his.
        steps(gap > stand + 4 ? me.kind.run : gap > stand ? 2.6 : gap < stand - 1.3 ? -1.5 : 0, gap < stand + 2 ? (me.ticksExisted / 90 % 2 == 0 ? 1.3 : -1.3) : 0);
    }

    private void sinks() {
        under = 2;
        left = Water.UNDER;
        px = me.posX;
        pz = me.posZ;
        me.away = me.safe = true;
        me.setPosition(px, cy - 40, pz);
    }

    /** All there is to be seen of him is where the water moves. Then he makes up his mind, and it shows where. */
    private void goesUnder() {
        if (under == 3) {
            if (me.acting()) return;
            under = 0;
            me.safe = false;
            rest = 12;
            return;
        }
        me.motionX = me.motionY = me.motionZ = 0;
        me.legs.still();
        left--;
        int wait = (int) Math.round(com.hoard.rpg.Rise.WELL.wait * 20);
        if (target == null || target.isDead) target = me.worldObj.getClosestPlayer(cx, cy, cz, far + 8);
        if (left > wait && target != null) {
            double dx = target.posX - px, dz = target.posZ - pz, d = Math.sqrt(dx * dx + dz * dz), v = Math.min(d, 9.5 / 20);
            if (d > .3) put(px + dx / d * v, pz + dz / d * v);
        } else if (left == wait) {
            Shots.erupt(me, "spout", px, cy + water, pz, com.hoard.rpg.Rise.WELL.wait, com.hoard.rpg.Rise.WELL.wide, me.blow(me.kind.move("up"), 1));
        }
        me.setPosition(px, cy - 40, pz);
        if (left > 0) return;
        me.setPosition(px, cy, pz);
        me.away = false;
        if (target != null) me.rotationYaw = me.yawTo(target.posX, target.posZ);
        me.begin("up");
        under = 3;
    }

    /** There, if anybody could stand there. */
    private void put(double x, double z) {
        if (Legs.sq(x - cx, z - cz) > far * far || Ways.solid(me.worldObj, x, cy + .6, z) || Ways.solid(me.worldObj, x, cy + 1.6, z)) return;
        px = x;
        pz = z;
    }
}
