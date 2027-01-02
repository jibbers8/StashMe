package com.hoard.game.foe;

import com.hoard.engine.cast.Motion;
import com.hoard.game.fight.Fighter;
import com.hoard.rpg.Garrison;
import com.hoard.rpg.Guise;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;

import java.util.HashMap;
import java.util.Map;

/**
 * One of the captain's people at home. He has his evening, and whoever wears their coat is part of it until he has looked at him for too
 * long: then he leaves off what he was doing, and follows him with his eyes, and at last he comes over and asks. See {@link Guise}.
 */
final class Mate extends Mind {
    /** What he is about: his own evening; looking; on his way over; standing there waiting for an answer; and now he knows. */
    static final int HOME = 0, LOOKS = 1, COMES = 2, ASKS = 3, FINDS = 4;
    final Garrison.Soul soul;
    private final Map<String, Guise> thinks = new HashMap<String, Guise>();
    private final Map<String, Boolean> sees = new HashMap<String, Boolean>();
    int stage;
    private int stageFor, hush, stop, stopFor, goesFor, does, scared, aside;
    EntityPlayerMP whom;
    /** Somebody before the gate who is none of them: he is looked at, and told. */
    private EntityPlayerMP stranger;
    private int tells;
    /** It has been called out already. */
    boolean told;
    private final Guise.Sight s = new Guise.Sight();
    final double cx, cy, cz;

    Mate(EntityFoe me, Garrison.Soul soul, double cx, double cy, double cz) {
        super(me);
        this.soul = soul;
        this.cx = cx;
        this.cy = cy;
        this.cz = cz;
        does = 60 + r.nextInt(120);
    }

    Guise of(EntityPlayer p) {
        Guise g = thinks.get(p.getName());
        if (g == null) thinks.put(p.getName(), g = new Guise());
        return g;
    }

    // ---- whom he would raise a hand to

    @Override
    protected boolean fair(Entity e) {
        return !(e instanceof EntityPlayerMP && (Inside.aside() || Inside.trusted((EntityPlayerMP) e) || Inside.outside((EntityPlayerMP) e))) && super.fair(e);
    }

    @Override
    void rouse(Entity who, int how) {
        if (Inside.aside()) return;
        boolean first = at != At.FIGHT && scared == 0;
        if (soul.fights) super.rouse(who, how);
        else {
            // He was never much of a soldier, or is not one any more.
            if (scared == 0) me.sound("flee", 1);
            scared = 500;
            go(At.IDLE);
            target = who;
        }
        if (first && who instanceof EntityPlayerMP) Inside.out((EntityPlayerMP) who, this);
    }

    boolean roused() {
        return at == At.FIGHT || at == At.SEARCH || scared > 0;
    }

    private int sore;

    /** Struck while it is none of his business: he says whose it is, and gets out of the way. */
    @Override
    boolean tapped(com.hoard.game.fight.Blow b) {
        if (b.from == null || me.ticksExisted < sore) return false;
        sore = me.ticksExisted + 90;
        me.sound("hurt", 1);
        me.drop();
        double d = Math.max(.1, b.from.getDistanceToEntity(me));
        me.motionX += (me.posX - b.from.posX) / d * .35;
        me.motionZ += (me.posZ - b.from.posZ) / d * .35;
        Inside.says(me, "him");
        return false;
    }

    /** Nothing has been. */
    void calm() {
        thinks.clear();
        scared = 0;
        stage = HOME;
        whom = null;
    }

    // ---- looking

    @Override
    protected Entity stares() {
        return stage != HOME ? whom : scared > 0 ? target : Inside.aside() ? Inside.captain() : stranger;
    }

    @Override
    protected void watch() {
        if (Inside.aside()) return;
        super.watch();
        if (hush > 0) hush--;
        if (tells > 0) tells--;
        if (at != At.IDLE) {
            stage = HOME;
            stranger = null;
            return;
        }
        if ((me.ticksExisted + me.getEntityId()) % 8 == 0) strangers();
        EntityPlayerMP most = null;
        float worst = 0;
        for (EntityPlayer o : me.worldObj.playerEntities) {
            if (!(o instanceof EntityPlayerMP) || !Inside.passes((EntityPlayerMP) o)) continue;
            EntityPlayerMP p = (EntityPlayerMP) o;
            Guise g = of(p);
            double d = p.getDistanceToEntity(me);
            if (d > 24) {
                g.doubt = Math.max(0, g.doubt - .01f);
                continue;
            }
            if ((me.ticksExisted + me.getEntityId()) % 4 == 0) sees.put(p.getName(), d < 15 && me.mood != Motion.SLEEP && canSee(p));
            Inside.Guest in = Inside.of(p);
            double dx = p.posX - me.posX, dz = p.posZ - me.posZ, a = Math.toRadians(p.rotationYaw), l = Math.max(.1, Math.sqrt(dx * dx + dz * dz)), speed = Math.sqrt(Legs.sq(Shots.goingX(p), Shots.goingZ(p)));
            s.far = d;
            s.sees = Boolean.TRUE.equals(sees.get(p.getName()));
            // Whoever has turned his head has turned his eyes.
            s.his = Math.cos(Math.toRadians(net.minecraft.util.MathHelper.wrapAngleTo180_float(me.yawTo(p.posX, p.posZ) - me.rotationYaw - me.lookYaw * .7f)));
            s.ours = (Math.sin(a) * dx - Math.cos(a) * dz) / l;
            s.runs = Fighter.of(p).runs && speed > 2;
            s.sneaks = p.isSneaking();
            s.armed = !in.away;
            s.laden = !in.load.isEmpty();
            s.odd = Garrison.odd(p.posX - cx, p.posZ - cz, p.posY - cy);
            // While we stand there and answer, nobody thinks the worse of us for it.
            if (!in.talking) g.look(s, soul.sharp / (1 + .4 * in.right));
            if (g.doubt > worst) {
                worst = g.doubt;
                most = p;
            }
            if (g.doubt >= 1 && s.armed && s.sees && stage != FINDS) {
                Inside.found(p, this);
                return;
            }
        }
        if (stage >= COMES) return;
        if (most == null || worst < (stage == LOOKS ? Guise.LOOKS * .5f : Guise.LOOKS) || hush > 60) {
            turnTo(HOME, null);
            return;
        }
        whom = most;
        if (stage == HOME) {
            turnTo(LOOKS, most);
            if (r.nextInt(3) > 0) Inside.says(me, "looks");
        }
        Inside.Guest in = Inside.of(most);
        if (worst >= Guise.COMES && hush == 0 && in.asker == null && in.quiet == 0 && !in.talking && Math.abs(most.posY - me.posY) < 1.5) {
            in.asker = this;
            // Whatever he has in his hands can wait.
            me.drop();
            turnTo(COMES, most);
            Inside.says(me, "comes");
        }
    }

    private void strangers() {
        stranger = null;
        if (me.mood == Motion.SLEEP || soul.sharp <= 0) return;
        double near = 15;
        for (EntityPlayer o : me.worldObj.playerEntities) {
            double d = o.getDistanceToEntity(me);
            if (d > near || !(o instanceof EntityPlayerMP) || Inside.trusted((EntityPlayerMP) o) || !Inside.outside((EntityPlayerMP) o) || me.facing(o.posX - me.posX, o.posZ - me.posZ) < 0 || !canSee(o)) continue;
            near = d;
            stranger = (EntityPlayerMP) o;
        }
        if (stranger == null || tells > 0 || near > 11 || Inside.of(stranger).talking || !soul.who.equals("hold.dob")) return;
        tells = 500;
        Inside.says(me, "gate");
    }

    private void turnTo(int to, EntityPlayerMP who) {
        if (stage != to) stageFor = 0;
        stage = to;
        whom = who;
    }

    /** What we said to him was right. Or it was not. */
    void answered(boolean good) {
        EntityPlayerMP p = whom;
        if (p == null) return;
        if (good) of(p).believes();
        else of(p).doubt = .5f;
        hush = good ? 100 : 160;
        turnTo(HOME, null);
    }

    /** He has seen through one of us. He hears him out, he calls it across the yard, he makes room for his arm, and then it begins. */
    void finds(EntityPlayerMP p) {
        if (at == At.IDLE && stage != FINDS) turnTo(FINDS, p);
    }

    private void finds() {
        me.mood = Motion.STAND;
        me.turn(me.yawTo(whom.posX, whom.posZ), 260);
        if (Inside.of(whom).talking && !whom.isDead) {
            me.legs.stop();
            stageFor = 0;
            return;
        }
        if (stageFor == 1) {
            me.drop();
            me.sound("alert", 1);
            Inside.says(me, "out");
        }
        double d = Math.max(.1, whom.getDistanceToEntity(me));
        if (stageFor < 24 && d < 3.6) me.legs.go(me.posX - (whom.posX - me.posX) / d * 2, me.posY, me.posZ - (whom.posZ - me.posZ) / d * 2, me.kind.walk * 1.5, .1);
        else me.legs.stop();
        if (stageFor < 30) return;
        EntityPlayerMP p = whom;
        turnTo(HOME, null);
        Inside.known(p);
        told = true;
        rouse(p, 2);
        told = false;
    }

    void caught(EntityPlayerMP p, float much) {
        double d = p.getDistanceToEntity(me);
        if (at != At.IDLE || me.mood == Motion.SLEEP || d > 9 || me.facing(p.posX - me.posX, p.posZ - me.posZ) < .25 || !canSee(p)) return;
        of(p).caught(much * (float) Math.min(1.2, soul.sharp * 1.1));
    }

    // ---- his evening

    @Override
    void tick() {
        if (Inside.aside()) {
            if (at != At.IDLE) {
                me.drop();
                me.guard = false;
                go(At.IDLE);
            }
            stage = HOME;
            scared = 0;
            me.safe = true;
            aside++;
        } else if (aside > 0) {
            aside = 0;
            me.safe = false;
        }
        super.tick();
    }

    @Override
    protected void idle() {
        stageFor++;
        boolean sits = soul.job == Motion.SIT && soul.sharp == 0, up = !soul.on.equals(Garrison.MARK);
        if (Inside.aside()) {
            // It is his business now, and they stand round and watch. Who cannot stand sits and watches.
            if (sits) rest();
            else if (up) watches(Inside.captain());
            else if (walk(cx + soul.asideX, cz + soul.asideZ, me.kind.walk * 1.9)) watches(Inside.captain());
            return;
        }
        if (scared > 0) {
            scared--;
            if (sits || walk(cx + soul.asideX, cz + soul.asideZ, me.kind.run * .8)) {
                me.mood = sits ? soul.job : Motion.COWER;
                if (target != null) me.turn(me.yawTo(target.posX, target.posZ), 200);
            }
            if (scared == 0) target = null;
            return;
        }
        if (stage == FINDS) {
            finds();
            return;
        }
        if (stage == COMES || stage == ASKS) {
            asks();
            return;
        }
        if (stage == LOOKS) {
            looks();
            return;
        }
        if (soul.walks != null) rounds();
        else rest();
    }

    /** Where he was, with his mouth full. He does not get up for it yet. */
    private void looks() {
        me.legs.stop();
        if (me.mood != Motion.SIT && me.mood != Motion.STAND) me.mood = me.mood == Motion.EAT ? Motion.SIT : Motion.STAND;
        float off = net.minecraft.util.MathHelper.wrapAngleTo180_float(me.yawTo(whom.posX, whom.posZ) - me.rotationYaw);
        // First the head, and then the rest of him.
        if (stageFor > 14 && Math.abs(off) > 25) me.turn(me.yawTo(whom.posX, whom.posZ), 110);
    }

    private void asks() {
        Inside.Guest in = whom == null ? null : Inside.of(whom);
        if (in == null || in.asker != this || whom.isDead || !Inside.passes(whom)) {
            if (in != null && in.asker == this) in.asker = null;
            turnTo(HOME, null);
            return;
        }
        me.mood = Motion.STAND;
        double d = whom.getDistanceToEntity(me);
        if (in.talking) {
            me.legs.stop();
            me.turn(me.yawTo(whom.posX, whom.posZ), 200);
            stageFor = Math.min(stageFor, 20);
            return;
        }
        if (stage == COMES) {
            if (stageFor < 16) {
                me.legs.stop();
                me.turn(me.yawTo(whom.posX, whom.posZ), 200);
            } else if (d > 2.3) {
                me.legs.go(whom.posX, whom.posY, whom.posZ, me.kind.walk * 1.7, 1.9);
                faceWalk();
            }
            if (d < 2.5) {
                turnTo(ASKS, whom);
                me.sound("idle", 1);
            }
        } else {
            me.legs.stop();
            me.turn(me.yawTo(whom.posX, whom.posZ), 200);
            if (d > 4) turnTo(COMES, whom);
        }
        // Whoever walks off while he is spoken to has answered as well.
        if (stageFor > (stage == ASKS ? 160 : 200) || d > 11) Inside.unanswered(whom, this);
    }

    /** True once he is there. */
    private boolean walk(double x, double z, double speed) {
        if (Legs.sq(x - me.posX, z - me.posZ) < 1.1 || me.legs.stuck() && goesFor > 100) {
            me.legs.stop();
            return true;
        }
        goesFor++;
        me.mood = Motion.STAND;
        me.legs.go(x, cy, z, speed, .8);
        faceWalk();
        return false;
    }

    private void watches(Entity e) {
        me.mood = Motion.STAND;
        if (e != null) me.turn(me.yawTo(e.posX, e.posZ), 160);
    }

    private void rest() {
        goesFor = 0;
        if (soul.job == Motion.SIT && soul.sharp == 0) {
            // Whoever jostles him puts him back. He cannot do it himself.
            me.mood = soul.job;
            me.legs.stop();
            if (Legs.sq(me.homeX - me.posX, me.homeZ - me.posZ) > .01) me.setPosition(me.posX + (me.homeX - me.posX) * .2, me.posY, me.posZ + (me.homeZ - me.posZ) * .2);
            me.turn(me.homeYaw, 160);
            return;
        }
        if (Legs.sq(me.homeX - me.posX, me.homeZ - me.posZ) > 1.1) {
            me.mood = Motion.STAND;
            me.legs.go(me.homeX, me.homeY, me.homeZ, me.kind.walk * 1.3, .6);
            faceWalk();
            return;
        }
        me.legs.stop();
        me.turn(me.homeYaw, 160);
        me.mood = soul.job;
        busy();
    }

    /** Whatever he does with his hands. */
    private void busy() {
        if (me.mood != Motion.STAND || --does > 0) return;
        does = 70 + r.nextInt(90);
        if (has("work")) me.begin("work");
    }

    private void rounds() {
        int n = soul.walks.length / 2;
        double x = cx + soul.walks[stop * 2], z = cz + soul.walks[stop * 2 + 1];
        boolean carries = soul.who.equals("hold.sim"), shoots = soul.kind.endsWith("bowman");
        if (Legs.sq(x - me.posX, z - me.posZ) > 1 && goesFor < 600) {
            goesFor++;
            stopFor = 0;
            // Out with a full sack and back with nothing.
            boolean full = carries && stop > 0 && stop <= n / 2;
            me.extra = full ? 1 : 0;
            me.mood = full ? Motion.CARRY : Motion.STAND;
            me.legs.go(x, cy, z, me.kind.walk, .8);
            faceWalk();
            return;
        }
        me.legs.stop();
        me.mood = Motion.STAND;
        // On the way one does not stop.
        int stays = carries && stop != 0 && stop != n / 2 ? 0 : soul.stays;
        if (carries && stop == n / 2 && stopFor > 20) me.extra = 0;
        if (shoots) {
            me.turn(0, 160);
            if (stop == 0 && stopFor % 62 == 24 && stopFor < stays - 30) {
                me.begin("shoot");
                shot = 1;
            }
            if (stop == 1) stays = 90;
        }
        if (++stopFor < stays) return;
        stopFor = goesFor = 0;
        stop = (stop + 1) % n;
    }

    private int shot;

    @Override
    protected void acting() {
        super.acting();
        if (shot == 1 && me.act != null && me.act.name.equals("shoot")) {
            me.aim = Math.max(0, Math.min(1, me.actTime < me.act.strike ? me.actTime / (me.act.strike * .7f) : 0));
            if (me.actTime < me.act.strike) return;
            shot = 0;
            me.aim = 0;
            Foes.noise(me.worldObj, "bow.loose", me.posX, me.posY + 1.4, me.posZ, .8f, 1);
        }
    }

    @Override
    void friendFell(EntityFoe f) {
        // None of them runs from here. There is nowhere to run to.
    }
}
