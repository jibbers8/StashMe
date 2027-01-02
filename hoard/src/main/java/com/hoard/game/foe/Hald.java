package com.hoard.game.foe;

import com.hoard.engine.land.Places;
import com.hoard.game.Hoard;
import com.hoard.game.fight.Blow;
import com.hoard.game.fight.Combat;
import com.hoard.rpg.Flail;
import com.hoard.rpg.Foe;
import com.hoard.rpg.Rise;
import com.hoard.rpg.Tables;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;

/**
 * Lord Hald: three ways to use one hammer. As it is, slowly. Then out of the fire, when every blow leaves something burning and takes some of the heat with it,
 * until he has to go and put it back in, and that is when to be near him. Then on the chain he has had round his arm for eleven years: in close it goes round
 * over our heads, and if there is a post between us and it, it goes round that.
 */
final class Hald extends Lord {
    private static final Foe.Move BELOW = new Foe.Move("below", 24, 36, 6).red();
    /** Somebody has carried a light through his hall, and all three hundred have got up for it. Now he calls for the bellows, and there is nobody at them. */
    private boolean alone() {
        for (Object o : me.worldObj.playerEntities) if (o instanceof EntityPlayerMP && me.getDistanceToEntity((EntityPlayerMP) o) < 80 && com.hoard.game.hero.Story.of((EntityPlayerMP) o).tale.flag("light.brought")) return true;
        return false;
    }

    /** As hot as it gets by itself. */
    private static final float DULL = .34f;
    private boolean alone;

    /** 0 cold, 1 white. */
    private float heat;
    private boolean chained, done, second;
    private double reach = 9;
    /** Ticks for which he has been on his way to the fire, and where that is. */
    private int going;
    private Places.Place fire;
    private final double[] now = new double[3], was = new double[3];
    private boolean flew;
    /** When each of us was last struck by what goes round. */
    private final java.util.Map<Integer, Integer> hit = new java.util.HashMap<Integer, Integer>();

    Hald(EntityFoe me, double cx, double cy, double cz, double far) {
        super(me, cx, cy, cz, far);
    }

    private void shows() {
        me.extra = chained ? (float) (com.hoard.engine.cast.Hald.CHAINED + reach) : heat;
    }

    private void cold() {
        heat = 0;
        chained = false;
        going = 0;
        fire = null;
        shows();
    }

    @Override
    void calm() {
        cold();
        super.calm();
    }

    @Override
    void yields() {
        cold();
    }

    @Override
    boolean shuffles() {
        return false;
    }

    @Override
    void leaves() {
        cold();
    }

    /** What he has had round his arm for eleven years goes tight, and there is something on the other end that has heard all of it. */
    @Override
    void after(EntityPlayerMP who) {
        // Nobody on the other end any more.
        if (Lairs.dead(who, "kiln")) return;
        fire = Hoard.places().one("furnace");
        last = who;
        if (fire == null || Legs.sq(fire.x - me.posX, fire.z - me.posZ) > 48 * 48) {
            Lairs.climbs(who);
            return;
        }
        double fx = fire.x - cx, fz = fire.z - cz, fd = Math.max(1, Math.sqrt(fx * fx + fz * fz));
        in = new double[]{fire.x + fx / fd * Lairs.IN, fire.z + fz / fd * Lairs.IN};
        me.rotationYaw = me.yawTo(in[0], in[1]);
        slid = 0;
        me.begin("dragged");
        me.mood = com.hoard.engine.cast.Motion.STAND;
    }

    private EntityPlayerMP last;
    private double slid;
    /** How far he is taken. */
    private double[] in;

    private void dragged(float t) {
        double dx = in[0] - me.posX, dz = in[1] - me.posZ, d = Math.sqrt(dx * dx + dz * dz);
        me.extra = (float) (com.hoard.engine.cast.Hald.CHAINED + d);
        if (t < 1.5 || me.isDead) return;
        // By jerks, each longer than the last, as it takes up what it has of the chain.
        double pull = (t - 1.5) * 1.15 % 1;
        slid = Math.min(d, (pull < .55 ? Math.sin(pull / .55 * Math.PI) : .06) * Math.min(.95, .35 + (t - 1.5) * .22));
        if (d > .01) {
            double nx = me.posX + dx / d * slid, nz = me.posZ + dz / d * slid;
            // Over the lip of it, and down where it goes down.
            me.setPosition(nx, Ways.floor(me.worldObj, nx, me.posY + 1, nz, 4), nz);
        }
        if (d > 1.2 && t < 14) return;
        Shots.flash((net.minecraft.world.WorldServer) me.worldObj, "vent", fire.x, fire.y, fire.z);
        Foes.noise(me.worldObj, "erupt", fire.x, fire.y, fire.z, 3, .7f);
        me.setDead();
        Lairs.climbs(last);
    }

    /** What is under the floor has heard that. */
    private void below(float loud) {
        Foes.noise(me.worldObj, "kiln.hurt", cx, cy - 9, cz, 2.6f * loud, .62f + r.nextFloat() * .08f);
    }

    @Override
    void turned(int act) {
        below(1);
        if (act == 2) {
            going = 1;
            rest("stoke", 0);
        } else {
            going = 0;
            heat = 0;
            shows();
        }
    }

    @Override
    void struck(Blow b) {
        // Bent over the fire he has no hand free for anybody.
        boolean bent = me.act != null && (me.act.name.equals("stoke") && me.actTime > 1.1f && me.actTime < 3.3f || me.act.name.equals("caught"));
        if (bent) {
            b.harm *= 1.3f;
            b.poise *= 1.4f;
        }
        if (b.prime != Blow.Prime.CHILLED || heat < .45f || chained) return;
        // Cold on hot bone, and he of all people ought to have known.
        heat = 0;
        shows();
        b.poise += Tables.CRACK;
        Kiln.shows(me, "chilled", me.posX, me.posY + 2.4, me.posZ);
    }

    @Override
    void brokenUp() {
        super.brokenUp();
        if (me.act == null) going = 0;
        if (heat > 0 && !chained) heat = Math.min(heat, .3f);
        shows();
    }

    @Override
    void fight(double gap, double side) {
        second = false;
        double off = Math.abs(side);
        if (act == 3 && !chained) {
            // Something broke him off in the middle of it. He has it round his arm all the same.
            chained = true;
            shows();
        }
        if (act == 2 && going == 0 && heat < .14f && ready("stoke")) going = 1;
        if (going > 0) {
            stokes();
            return;
        }
        if (about(gap, side)) return;
        if (rest > 0 || off > 35) {
            face(me.kind.turn);
            steps(gap > me.kind.stand + 1 ? me.kind.walk : 0, 0);
            return;
        }
        if (act == 3) {
            if (ready("whirl") && gap < 11 && open(9.4) && (gap > 2 || r.nextInt(3) == 0)) {
                does("whirl");
                return;
            }
            if (gap > 4.5 && gap < 13 && ready("cast") && canSee(target)) {
                does("cast");
                return;
            }
        }
        Foe.Move m = any(gap);
        if (m != null && !m.act.equals("whirl") && !m.act.equals("cast")) {
            does(m.act);
            return;
        }
        face(me.kind.turn);
        steps(gap > 9 ? me.kind.run : gap > 2.6 ? me.kind.walk * 1.5 : 0, 0);
    }

    /** Whether nothing stands so near that it would be in the way of a chain. He is not a fool; he has to be walked into that. */
    private boolean open(double far) {
        for (int i = 0; i < 24; i++) {
            double a = i * Math.PI / 12;
            for (double d = 2; d < far; d += .8) if (Ways.solid(me.worldObj, me.posX - Math.sin(a) * d, me.posY + 1.3, me.posZ + Math.cos(a) * d)) return false;
        }
        return true;
    }

    /** To the nearest of the channels in the floor, where there is metal running, and if it is too far to go, then through the floor here. */
    private void stokes() {
        if (fire == null) {
            double near = 15 * 15;
            for (int i = 1; i <= 28; i++) {
                Places.Place c = Hoard.places().one("channel " + i);
                double d = c == null ? 1e9 : Legs.sq(c.x - me.posX, c.z - me.posZ);
                if (d < near && Math.abs(c.y - me.posY) < 3) {
                    near = d;
                    fire = c;
                }
            }
        }
        double d = fire == null ? 0 : Math.sqrt(Legs.sq(fire.x - me.posX, fire.z - me.posZ));
        if (fire == null || d < 2.9 || ++going > 90) {
            float to = fire == null ? me.rotationYaw : me.yawTo(fire.x, fire.z);
            me.legs.stop();
            me.turn(to, 260);
            if (Math.abs(MathHelper.wrapAngleTo180_float(to - me.rotationYaw)) > 9 && ++going < 140) return;
            going = 0;
            fire = null;
            done = false;
            does("stoke");
            return;
        }
        goes(fire.x, fire.z, me.kind.run, 2.5);
        me.turn(me.yawTo(fire.x, fire.z), me.kind.turn);
    }

    @Override
    boolean does(String move) {
        flew = false;
        done = false;
        return super.does(move);
    }

    /** What a hot hammer leaves behind it where it has been. */
    private void leaves(double ahead, double aside, double wide, double seconds) {
        double a = Math.toRadians(me.rotationYaw), x = me.posX - Math.sin(a) * ahead - Math.cos(a) * aside, z = me.posZ + Math.cos(a) * ahead - Math.sin(a) * aside;
        if (!Ways.solid(me.worldObj, x, me.posY + .6, z)) Shots.fire(me, x, Ways.floor(me.worldObj, x, me.posY + 1, z, 3), z, wide, seconds, 7);
    }

    /** Some of what is on it goes on when it stops. */
    private void slag(int n, double far) {
        double a = Math.toRadians(me.rotationYaw);
        for (int i = 0; i < n; i++) {
            double b = a + (i - (n - 1) / 2.0) * .5 + (r.nextDouble() - .5) * .2, d = far + r.nextDouble() * 3;
            Shots.loose(me, "slag", me.posX - Math.sin(a) * 3, me.posY + 3.4, me.posZ + Math.cos(a) * 3, me.posX - Math.sin(b) * d, me.posY, me.posZ + Math.cos(b) * d, 0, 0, me.blow(BELOW, .8f));
        }
    }

    @Override
    void strikes(Foe.Move m) {
        super.strikes(m);
        if (m.act.equals("drop") || m.act.equals("wade")) below(.7f);
        if (act != 2 || heat < .1f) return;
        if (m.act.equals("sweep") || m.act.equals("backhand")) {
            for (int i = -1; i <= 1; i++) leaves(3.9, i * 2.3, 1.1, 2.6);
            if (heat > .6f) slag(2, 9);
            heat -= .2f;
        } else if (m.act.equals("drop")) {
            leaves(3.6, 0, 2.3, 5);
            slag(heat > .5f ? 4 : 2, 7);
            heat -= .3f;
        } else if (m.act.equals("wade")) {
            for (int i = 0; i < 3; i++) leaves(-1.5 - i * 1.7, 1.2, .9, 3);
            heat -= .2f;
        }
        heat = Math.max(0, heat);
        shows();
    }

    @Override
    void during(String a, float t) {
        if (a.equals("stamp")) {
            // The end of it on the floor: whatever lies there jumps, as far out as the boot is going to be felt, and comes down again cracked.
            if (!done && t >= .34f) {
                done = true;
                NBTTagCompound n = new NBTTagCompound();
                n.setFloat("far", me.move == null ? 3.4f : me.move.ring);
                n.setFloat("for", .78f);
                Foes.tell(me, "jumps", n);
                Foes.noise(me.worldObj, "hit.stone.heavy", me.posX, me.posY, me.posZ, 1.8f, .8f);
                Foes.noise(me.worldObj, "land", me.posX, me.posY, me.posZ, 1.2f, .5f);
            }
        } else if (a.equals("dragged")) dragged(t);
        else if (a.equals("yield")) {
            // So that he does not get up again in between.
            if (t > 2.5) me.mood = com.hoard.engine.cast.Motion.YIELD;
        }
        else if (a.equals("stoke")) {
            if (t < 1.15f) return;
            if (!done) {
                done = true;
                alone = alone();
                if (alone) com.hoard.game.hero.Light.nobody(me);
                Foes.noise(me.worldObj, "hit.stone.heavy", me.posX, me.posY, me.posZ, 2.4f, .5f);
                below(1);
            }
            // In the second half of it the whole of the floor is answering.
            if (t < 3.05f) {
                heat = Math.min(alone ? DULL : 1, heat + .05f / 1.8f);
                if (!alone && me.ticksExisted % 14 == 0) erupts(3 + r.nextDouble() * 6);
            } else if (!second && t > 3.36f) {
                second = true;
                if (!alone) slag(5, 6);
            }
            shows();
        } else if (a.equals("turn3")) {
            if (t > 2.9f && !chained) {
                chained = true;
                reach = 9;
                shows();
            }
            if (me.actTime > 1.2f && me.actTime < 1.26f || me.actTime > 2.1f && me.actTime < 2.16f) below(1.3f);
        } else if (a.equals("cast")) {
            if (t > .9f && !done) {
                done = true;
                // From here he does not turn any more, and it goes as far as there is room for it.
                double y = Math.toRadians(me.rotationYaw);
                for (reach = 3.5; reach < Flail.FAR; reach += .5) if (Ways.solid(me.worldObj, me.posX - Math.sin(y) * (reach + .7), me.posY + 1, me.posZ + Math.cos(y) * (reach + .7))) break;
                shows();
            }
            if (Flail.cast(t, reach, now)) flies(Flail.flies(t, reach), me.move, Flail.WIDE);
            else flew = false;
            double lands = Flail.LOOSED + reach / Flail.SPEED;
            if (t >= lands && t < lands + .05) below(.6f);
        } else if (a.equals("whirl")) {
            double d = Math.sqrt(Legs.sq(target.posX - me.posX, target.posZ - me.posZ));
            // He goes where we go, slowly, with his eyes on us and not on what is between.
            if (t > 1.6 && t < Flail.IN && d > 3.5) steps(2.3, 0);
            if (!Flail.whirl(t, now)) {
                flew = false;
                return;
            }
            if (Flail.whirls(t) && winds(t)) return;
            flies(Flail.whirls(t), me.move, Flail.WIDE);
        } else if (a.equals("caught")) {
            if (me.ticksExisted % 15 == 0 && t > 1 && t < 3.3f) below(.8f);
        }
    }

    /** Whether the chain has met something between this tick and the last. Then it goes round that, and he is made fast to it. */
    private boolean winds(float t) {
        for (double k = 0; k < .05; k += .01) {
            double a = Math.toRadians(me.rotationYaw - Flail.round(t - k)), out = Flail.out(t - k);
            for (double d = 3; d <= out; d += .4) {
                double x = me.posX - Math.sin(a) * d, z = me.posZ + Math.cos(a) * d;
                if (!Ways.solid(me.worldObj, x, me.posY + 1.35, z)) continue;
                // To the middle of it, whatever it is.
                x = Math.floor(x) + .5;
                z = Math.floor(z) + .5;
                reach = Math.max(3, Math.sqrt(Legs.sq(x - me.posX, z - me.posZ)));
                me.drop();
                me.rotationYaw = me.yawTo(x, z);
                rest("whirl", 14);
                rest("cast", 5);
                shows();
                me.legs.stop();
                me.begin("caught");
                Foes.noise(me.worldObj, "hit.stone.heavy", x, me.posY + 1.4, z, 2.4f, .9f);
                Kiln.jolt(me, .3f);
                return true;
            }
        }
        return false;
    }

    /** It is on its way from where it was a tick ago to where it is now, and whoever is between the two has it in the ribs. */
    private void flies(boolean hurts, Foe.Move m, double wide) {
        double a = Math.toRadians(me.rotationYaw), s = Math.sin(a), c = Math.cos(a);
        double x = me.posX - c * now[0] - s * now[2], y = me.posY + now[1], z = me.posZ - s * now[0] + c * now[2];
        if (flew && hurts && m != null) for (EntityPlayer p : me.worldObj.playerEntities) {
            if (!(p instanceof EntityPlayerMP) || p.isSpectator() || !p.isEntityAlive()) continue;
            Integer last = hit.get(p.getEntityId());
            if (last != null && me.ticksExisted - last < 17 && me.ticksExisted >= last) continue;
            double dx = x - was[0], dy = y - was[1], dz = z - was[2], l = dx * dx + dy * dy + dz * dz;
            double k = l < 1e-6 ? 0 : Math.max(0, Math.min(1, ((p.posX - was[0]) * dx + (p.posY + .9 - was[1]) * dy + (p.posZ - was[2]) * dz) / l));
            double ex = p.posX - was[0] - dx * k, ez = p.posZ - was[2] - dz * k, ey = was[1] + dy * k;
            if (ex * ex + ez * ez > (wide + .3) * (wide + .3) || ey < p.posY - .7 || ey > p.posY + p.height + .6) continue;
            hit.put(p.getEntityId(), me.ticksExisted);
            Blow b = me.blow(m, 1);
            double far = Math.max(.01, Math.sqrt(dx * dx + dz * dz)), ox = p.posX - me.posX, oz = p.posZ - me.posZ, o = Math.max(.1, Math.sqrt(ox * ox + oz * oz));
            b.way = new Vec3(dx / far * .7 + ox / o * .5, 0, dz / far * .7 + oz / o * .5).normalize();
            b.at = new Vec3(p.posX, p.posY + .9, p.posZ);
            landed(Combat.strike((EntityPlayerMP) p, b), b, (EntityPlayerMP) p);
        }
        flew = true;
        was[0] = x;
        was[1] = y;
        was[2] = z;
    }

    /** Somewhere about so far from him the floor gives a little, and what comes up through it is not air. */
    private void erupts(double far) {
        double a = r.nextDouble() * 6.283, x = me.posX + Math.cos(a) * far, z = me.posZ + Math.sin(a) * far;
        if (Ways.solid(me.worldObj, x, me.posY + .8, z)) return;
        Shots.erupt(me, "vent", x, Ways.floor(me.worldObj, x, me.posY + 1, z, 3), z, 1.3, Rise.FLARE.wide, me.blow(BELOW, 1));
    }

    @Override
    void tick() {
        super.tick();
        // While he has it out of the fire, what he took it out of does not go to sleep again.
        if (act == 2 && !alone && target != null && heat > .1f && !me.isBroken() && actFor % 110 == 60) {
            double x = target.posX + r.nextGaussian() * 2.5, z = target.posZ + r.nextGaussian() * 2.5;
            if (!Ways.solid(me.worldObj, x, me.posY + .8, z)) Shots.erupt(me, "vent", x, Ways.floor(me.worldObj, x, me.posY + 1, z, 3), z, 1.3, Rise.FLARE.wide, me.blow(BELOW, 1));
        }
        if (act == 3 && !me.isBroken() && actFor % 130 == 90) below(1);
    }
}
