package com.hoard.game.foe;

import com.hoard.engine.cast.Motion;
import com.hoard.game.Deeds;
import com.hoard.game.fight.Blow;
import com.hoard.rpg.Beaten;
import com.hoard.rpg.Foe;
import com.hoard.rpg.story.People;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.MathHelper;

import java.util.HashMap;
import java.util.Map;

/**
 * What the five great ones who are people have in common. He sits where he sits, and has something to say first if there is anything in
 * people.txt for it ("lord.sorrel"); then, or when he is struck, he stands up and fights through three acts that begin at two thirds and one
 * third of his health, and nobody can strike him past the beginning of the next. Beaten he does not die: he goes down on a knee and is talked
 * to, and when that is over, and only then, he is felled. On two feet, with {@link Legs} like everybody of our size.
 */
abstract class Lord extends Mind {
    /** His seat and how far he goes from it. */
    final double cx, cy, cz, far;
    static final int HOME = -1, SEAT = 0, YIELDED = 4, FELLED = 5;
    /** {@link #SEAT}, then 1 to 3, then {@link #YIELDED} and {@link #FELLED}; {@link #HOME} on his way back to his seat. */
    int act;
    /** Ticks until he may think of a blow, ticks since he last began one, and ticks since this act of his began. */
    int rest, idle, actFor;
    private int alone, still;
    private boolean rises;
    private final Map<String, Integer> again = new HashMap<String, Integer>();

    Lord(EntityFoe me, double cx, double cy, double cz, double far) {
        super(me);
        this.cx = cx;
        this.cy = cy;
        this.cz = cz;
        this.far = far;
    }

    // ---- what each of them says for himself

    /**
     * What to do now that he is free to: {@link #does} a move, or {@link #steps} and {@link #face}.
     *
     * @param gap blocks between us, edge to edge
     * @param side degrees to his right that we are from where he faces
     */
    abstract void fight(double gap, double side);

    /** In the middle of one of his moves, or of anything else he has begun, every tick. */
    void during(String what, float time) {
    }

    /** An act begins, 2 or 3: what happens to the room. If his body knows "turn2" and "turn3" he does that, and is not to be hurt meanwhile. */
    void turned(int act) {
    }

    /** He stands up. His body does "wake" if it can. */
    void wakes(Entity who) {
    }

    /** Nobody is left to fight, and he goes back: the room goes back to how it was. */
    void leaves() {
    }

    /** Beaten: he goes down. Whoever helped him stops. His body does "yield" if it can, and then has the mood {@link Motion#YIELD}. */
    void yields() {
    }

    /** All has been said and everybody has been told. Here he gets up, or does not; and here somebody else may come up through the floor. */
    void after(EntityPlayerMP who) {
    }

    /** How near somebody can come to his seat, if he has nothing to say, before he stands up. */
    double wakesAt() {
        return 8;
    }

    /** The same for this one of us: 0 is never. */
    double wakesAt(EntityPlayerMP p) {
        return wakesAt();
    }

    /** What he does in his seat: one of the moods of {@link Motion}. */
    int sits() {
        return Motion.STAND;
    }

    /** Whether he still follows us with his eyes when he is not fighting. */
    boolean looks() {
        return true;
    }

    /** False for one who dies in the ordinary way and is not talked to. He is felled as he falls. */
    boolean spares() {
        return true;
    }

    // ---- in his seat

    /** Told to those who show it: "wakes", "turns", "yields", "felled", "leaves". */
    private void tells(String how) {
        NBTTagCompound t = new NBTTagCompound();
        t.setString("how", how);
        t.setInteger("act", act);
        Foes.tell(me, "lord", t);
    }

    /** Whether he has anything to say, as the story stands, to this one of us. */
    private boolean speaks(EntityPlayerMP p) {
        People.Person who = People.of("lord." + me.kind.id);
        return who != null && who.news(com.hoard.game.hero.Story.of(p).tale) != null;
    }

    /** Up, and to arms. */
    void wake(Entity who) {
        if (act != SEAT && act != HOME) return;
        act = 1;
        actFor = 0;
        target = who;
        at = At.FIGHT;
        me.aware = true;
        me.safe = false;
        me.mood = Motion.STAND;
        alone = 0;
        rest = 12;
        if (has("wake")) {
            me.begin("wake");
            rises = true;
            me.safe = true;
        }
        me.sound("alert", 1);
        wakes(who);
        tells("wakes");
    }

    /** Somebody has heard this line of his, and wants the next. */
    void heard(int node) {
    }

    /** Somebody has heard him out. */
    void talked(EntityPlayerMP p) {
        if (act == SEAT) rise(p);
        else if (act == YIELDED) felled(p);
    }

    /** Whether the scene of his getting up is being shown. He is not to be struck in it, and he strikes nobody. */
    private boolean shown;

    boolean shown() {
        return shown;
    }

    /** He gets up with everybody looking, the first time; whoever has seen that is spared it. His scene is words/scenes/<name>.rise. */
    final void rise(EntityPlayerMP p) {
        if (shown) return;
        String seen = "rose." + me.kind.id;
        if (Seats.page(p).getBoolean(seen) || !com.hoard.game.Scenes.has(me.kind.id + ".rise")) {
            wake(p);
            return;
        }
        for (EntityPlayer o : me.worldObj.playerEntities) if (o instanceof EntityPlayerMP && o.getDistanceSqToEntity(p) < com.hoard.game.Scenes.NEAR * com.hoard.game.Scenes.NEAR) Seats.page((EntityPlayerMP) o).setBoolean(seen, true);
        shown = me.safe = true;
        com.hoard.game.Scenes.play(p, me.kind.id + ".rise", () -> {
            shown = me.safe = false;
            // Nobody is left who saw it: then he sits down again.
            if (act == SEAT && !p.isDead) wake(p);
        });
    }

    /** He has a chair of his own, and it does not stand in the middle of where he fights. For as long as he sits. */
    final void sitsOn(String mark) {
        com.hoard.engine.land.Places.Place p = act != SEAT || shown ? null : com.hoard.game.Hoard.places().one(mark);
        if (p == null || Legs.sq(p.x - cx, p.z - cz) > 30 * 30 || Legs.sq(p.x - me.homeX, p.z - me.homeZ) < .01) return;
        me.home(p.x, Math.floor(p.y), p.z, p.yaw);
        me.setPosition(me.homeX, me.homeY, me.homeZ);
        me.rotationYaw = p.yaw;
    }

    /** Out of it, while he gets up: so far before it, and down whatever steps there are. */
    final void leavesChair(float t, double from, double to, double far) {
        double k = Math.max(0, Math.min(1, (t - from) / (to - from))), a = Math.toRadians(me.homeYaw), x = me.homeX - Math.sin(a) * far * k, z = me.homeZ + Math.cos(a) * far * k;
        if (t < from || Legs.sq(me.posX - me.homeX, me.posZ - me.homeZ) > (far + 1) * (far + 1)) return;
        me.setPosition(x, k < .25 ? me.homeY : Ways.floor(me.worldObj, x, me.homeY + 1, z, 5), z);
    }

    /** Back in his seat, as if nothing had been. */
    void calm() {
        if (act >= YIELDED) return;
        boolean was = act != SEAT;
        act = SEAT;
        at = At.IDLE;
        target = null;
        me.aware = me.guard = false;
        me.safe = rises = false;
        me.drop();
        me.legs.still();
        me.setHealth(me.kind.health);
        me.poise = me.kind.poise;
        me.setPosition(me.homeX, me.homeY, me.homeZ);
        me.rotationYaw = me.homeYaw;
        me.mood = sits();
        again.clear();
        alone = 0;
        Shots.clear(me);
        if (was) leaves();
    }

    /** Whoever was here has gone. He goes back on his own feet. */
    private void homeward() {
        act = HOME;
        alone = 0;
        at = At.IDLE;
        target = null;
        me.aware = me.guard = false;
        me.safe = true;
        me.drop();
        Shots.clear(me);
        leaves();
        tells("leaves");
    }

    private void walkHome() {
        me.setHealth(Math.min(me.kind.health, me.getHealth() + me.kind.health / 300));
        EntityPlayer p = nearest();
        if (p != null && from(p) < far - 3) {
            wake(p);
            return;
        }
        me.legs.go(me.homeX, me.homeY, me.homeZ, me.kind.walk * 1.5, .4);
        faceWalk();
        if (me.legs.there() || ++alone > 300) calm();
    }

    // ---- told by his body

    @Override
    void hurt(Blow b) {
        if (act == SEAT && b.from != null) wake(b.from);
        // Every act of his is fought, whatever anybody carries: a blow takes him to the end of this one and no further.
        if (act >= 1 && act < 3) me.setHealth(Math.max(me.getHealth(), me.kind.health * (act == 1 ? .655f : .325f)));
    }

    @Override
    void struck(Blow b) {
    }

    @Override
    void guarded(Blow b) {
    }

    @Override
    void enough() {
    }

    @Override
    void brokenUp() {
        rest = 8;
    }

    @Override
    void upAgain() {
        rest = 8;
    }

    @Override
    void friendFell(EntityFoe f) {
    }

    @Override
    void hearOf(Entity who, int in) {
    }

    @Override
    void startled() {
    }

    @Override
    void landed(Blow.Outcome o, Blow b, EntityPlayerMP p) {
    }

    @Override
    boolean runs() {
        return true;
    }

    /** What follows on a blow is for him to say, in this. By default as it stands in {@link Foe}, and only if we are still there. */
    @Override
    void finished(Foe.Move m, boolean goesOn) {
        if (m == null) {
            if (rises) me.safe = rises = false;
            return;
        }
        rest(m.act, m.rest);
        if (act < 1 || act > 3) return;
        if (goesOn && goes(m)) {
            does(m.then);
            return;
        }
        rest = Math.max(rest, 15 - act * 3 + r.nextInt(10));
    }

    /** Down on a knee. From here on he is beaten, whatever becomes of us. */
    @Override
    boolean lastGasp(Blow b) {
        if (!spares()) {
            won(winner());
            return false;
        }
        me.setHealth(1);
        act = YIELDED;
        actFor = still = 0;
        at = At.IDLE;
        target = winner();
        me.aware = me.guard = false;
        me.safe = true;
        rises = false;
        Shots.clear(me);
        me.legs.still();
        com.hoard.game.fight.Downs.all(me.worldObj);
        for (EntityPlayer p : me.worldObj.playerEntities) if (p instanceof EntityPlayerMP) {
            Seats.page((EntityPlayerMP) p).setBoolean(Beaten.beaten(me.kind.id), true);
            com.hoard.game.hero.Story.of((EntityPlayerMP) p).tale.raise("down." + me.kind.id);
        }
        if (has("yield")) me.begin("yield");
        else me.mood = Motion.YIELD;
        me.sound("die", 1);
        yields();
        tells("yields");
        return true;
    }

    private EntityPlayerMP winner() {
        if (me.by != null) return me.by;
        for (EntityPlayer p : me.worldObj.playerEntities) if (p instanceof EntityPlayerMP) return (EntityPlayerMP) p;
        return null;
    }

    /** He was beaten when we left, and nobody has talked to him yet. */
    void kneelsStill() {
        act = YIELDED;
        me.safe = true;
        me.mood = Motion.YIELD;
    }

    private void felled(EntityPlayerMP p) {
        act = FELLED;
        actFor = 0;
        won(p);
        after(p);
        tells("felled");
    }

    /** It is over, and everybody is told, once. */
    private void won(EntityPlayerMP who) {
        for (EntityPlayer o : me.worldObj.playerEntities) if (o instanceof EntityPlayerMP) {
            EntityPlayerMP p = (EntityPlayerMP) o;
            Seats.page(p).setBoolean(Beaten.beaten(me.kind.id), true);
            Seats.page(p).setBoolean(Beaten.dead(me.kind.id), true);
            Foes.reward(p, me);
            if (spares()) Deeds.tell(p, Deeds.KILLED, me.kind.id);
            if (!com.hoard.game.hero.Story.of(p).tale.flag("felled." + me.kind.id)) Deeds.tell(p, Deeds.FELLED, me.kind.id);
        }
    }

    /** Whether he may be taken away: it is over, and nobody is there to see him go. */
    boolean gone() {
        if (act != FELLED) return false;
        for (EntityPlayer p : me.worldObj.playerEntities) if (p.getDistanceSqToEntity(me) < 50 * 50) return false;
        return true;
    }

    /** Whether he turns on his knee after whoever walks round him. */
    boolean shuffles() {
        return true;
    }

    private void kneels() {
        EntityPlayer p = near();
        if (!me.acting()) me.mood = act == YIELDED ? Motion.YIELD : me.mood;
        if (p != null && act == YIELDED && !me.acting() && shuffles() && p.getDistanceSqToEntity(me) < 100) me.turn(me.yawTo(p.posX, p.posZ), 120);
        if (act != YIELDED || ++still % 20 != 0) return;
        EntityPlayerMP who = p instanceof EntityPlayerMP ? (EntityPlayerMP) p : null;
        if (who == null) return;
        // Nothing to say to anybody, or it has been said, and whoever it was went before the last word: nobody is kept waiting for that.
        com.hoard.rpg.story.Tale t = com.hoard.game.hero.Story.of(who).tale;
        if (!speaks(who) && still > 160 || !t.flags(me.kind.id + ".").isEmpty() && still > 900) felled(who);
    }

    // ---- every tick

    @Override
    void tick() {
        since++;
        actFor++;
        eyes();
        if (act >= YIELDED) {
            me.legs.stop();
            if (me.acting()) during(me.act.name, me.actTime);
            kneels();
            return;
        }
        if (act == SEAT) {
            me.legs.stop();
            me.mood = sits();
            if (shown) return;
            EntityPlayer p = nearest();
            if (p instanceof EntityPlayerMP && p.getDistanceToEntity(me) < wakesAt((EntityPlayerMP) p) && Math.abs(p.posY - me.posY) < 5 && canSee(p) && !com.hoard.game.fight.Fighter.of((EntityPlayerMP) p).unseen() && !speaks((EntityPlayerMP) p)) rise((EntityPlayerMP) p);
            return;
        }
        if (act == HOME) {
            walkHome();
            return;
        }
        EntityPlayer p = nearest();
        if (p == null || from(p) > far + 6) {
            if (++alone > 100) {
                homeward();
                return;
            }
        } else alone = 0;
        if (me.lure != null && me.lureLeft > 0) target = me.lure;
        else if (p != null && (me.worldObj.playerEntities.size() < 2 || !fair(target))) target = p;
        else if (p != null && me.ticksExisted % 40 == 0 && !me.acting() && pick() != null) target = pick();
        if (target == null || me.isBroken() || me.flinching()) {
            me.guard = false;
            me.legs.stop();
            return;
        }
        idle = me.move != null ? 0 : idle + 1;
        if (me.acting()) {
            me.guard = false;
            me.legs.stop();
            during(me.act.name, me.actTime);
            return;
        }
        int now = me.getHealth() > me.kind.health * .66f ? 1 : me.getHealth() > me.kind.health * .33f ? 2 : 3;
        if (now > act) {
            act++;
            actFor = 0;
            again.clear();
            rest = 10;
            me.guard = false;
            String turn = has("turn" + act) ? "turn" + act : has("roar") ? "roar" : null;
            if (turn != null) {
                me.begin(turn);
                me.safe = rises = true;
            }
            me.sound("alert", 1 - .05f * act);
            turned(act);
            tells("turns");
            return;
        }
        if (rest > 0) rest--;
        rounds();
        fight(gap(), MathHelper.wrapAngleTo180_float(me.yawTo(target.posX, target.posZ) - me.rotationYaw));
    }

    private double from(EntityPlayer p) {
        return Math.sqrt(Legs.sq(p.posX - cx, p.posZ - cz));
    }

    /** Whoever is nearest, whatever they are about. */
    private EntityPlayer near() {
        EntityPlayer best = null;
        for (EntityPlayer p : me.worldObj.playerEntities) if (!p.isSpectator() && (best == null || p.getDistanceSqToEntity(me) < best.getDistanceSqToEntity(me))) best = p;
        return best;
    }

    /** Where he looks: at whom he fights, and at whoever comes near him otherwise. */
    private void eyes() {
        Entity t = act >= 1 && act <= 3 ? target : looks() ? near() : null;
        float yaw = 0, pitch = 0;
        if (t != null && (act >= 1 && act <= 3 || t.getDistanceSqToEntity(me) < 12 * 12)) {
            double dx = t.posX - me.posX, dz = t.posZ - me.posZ;
            yaw = MathHelper.wrapAngleTo180_float(me.yawTo(t.posX, t.posZ) - me.rotationYaw);
            yaw = Math.abs(yaw) > 115 ? 0 : MathHelper.clamp_float(yaw, -75, 75);
            pitch = MathHelper.clamp_float((float) -Math.toDegrees(Math.atan2(t.posY + t.getEyeHeight() - me.posY - me.height * (act == YIELDED ? .6 : .88), Math.max(.5, Math.sqrt(dx * dx + dz * dz)))), -55, 55);
        }
        me.lookYaw += MathHelper.clamp_float((yaw - me.lookYaw) * .3f, -22, 22);
        me.lookPitch += MathHelper.clamp_float((pitch - me.lookPitch) * .3f, -14, 14);
    }

    // ---- what they can all do

    /** Ticks for which whoever he fights has done nothing but walk round him. */
    private int round;

    private void rounds() {
        double dx = target.posX - me.posX, dz = target.posZ - me.posZ, l = Math.max(.1, Math.sqrt(dx * dx + dz * dz)), by = Math.abs(Shots.goingX(target) * dz - Shots.goingZ(target) * dx) / l;
        round = by > 1.8 && l < 6 ? Math.min(60, round + 1) : Math.max(0, round - 2);
    }

    /** For whoever has gone round him, or does nothing but that: one of those that are meant for it. False if he has none for now. */
    boolean about(double gap, double side) {
        if (rest > 5) return false;
        double all = 0;
        for (int go = 0; go < 2; go++) {
            double k = r.nextDouble() * all;
            for (Foe.Move m : me.kind.moves) {
                if (m.about == 0 || gap < m.from || gap > m.to || !ready(m.act) || !may(m)) continue;
                if (Math.abs(side) < m.about && (round < 34 || m.aside != 0)) continue;
                if (go == 0) all += m.often;
                else if ((k -= m.often) < 0) {
                    round = 0;
                    return does(m.act);
                }
            }
            if (all == 0) return false;
        }
        return false;
    }

    @Override
    float toward(Foe.Move m) {
        return m.aside;
    }

    boolean ready(String move) {
        Integer a = again.get(move);
        return me.kind.move(move) != null && (a == null || me.ticksExisted >= a);
    }

    void rest(String move, double seconds) {
        again.put(move, me.ticksExisted + (int) (seconds * 20));
    }

    /** Begins that one. False if he has none of that name. */
    boolean does(String move) {
        Foe.Move m = me.kind.move(move);
        if (m == null) return false;
        me.guard = false;
        me.legs.stop();
        me.begin(m);
        return true;
    }

    /** Whether that one is for now: a move may belong to one act of his and not to the others. Asked by {@link #any}. */
    boolean may(Foe.Move m) {
        return true;
    }

    /** One of the moves that are ready and will do from this far, by how often they are meant to come, or null. */
    Foe.Move any(double gap) {
        double all = 0;
        for (Foe.Move m : me.kind.moves) if (m.often > 0 && m.about == 0 && gap >= m.from && gap <= m.to && ready(m.act) && may(m)) all += m.often;
        double k = r.nextDouble() * all;
        for (Foe.Move m : me.kind.moves) if (m.often > 0 && m.about == 0 && gap >= m.from && gap <= m.to && ready(m.act) && may(m) && (k -= m.often) < 0) return m;
        return null;
    }

    /** Turns to whoever he fights. */
    void face(float turn) {
        me.turn(me.yawTo(target.posX, target.posZ), turn);
    }

    /** So fast towards him (less than 0: away) and so fast round him, to his own right, with his face to him. Blocks a second. */
    void steps(double on, double round) {
        double dx = target.posX - me.posX, dz = target.posZ - me.posZ, l = Math.max(.1, Math.sqrt(dx * dx + dz * dz)), speed = Math.sqrt(on * on + round * round) * me.slow();
        if (speed < .05) me.legs.stop();
        else me.legs.drift(dx * on / l - dz * round / l, dz * on / l + dx * round / l, speed);
    }

    /** To within so far of that place, by whatever way there is. */
    void goes(double x, double z, double speed, double near) {
        me.legs.go(x, cy, z, speed * me.slow(), near);
    }
}
