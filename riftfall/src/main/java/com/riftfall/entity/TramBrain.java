package com.riftfall.entity;

import com.riftfall.core.City;
import com.riftfall.core.Shape;
import com.riftfall.run.RunPlayer;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.MathHelper;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The 8:15. It is never in the room for long: it goes down its own hole, comes through on whatever line it has just laid, and then stops
 * somewhere, standing up out of the floor, and that is when it can be boarded. So the feet read rails, get off them, and run for the stop.
 *
 * <p>Where the cars are is worked out in {@link TramLine}, here to hit people with and in client/render/TramProps to draw. The client
 * lays its lines from the marks on the floor alone, so the sizes of the marks say what they are.
 */
public final class TramBrain extends BossBrain {
    private static final int AMBER = 0xFFB428, BEAM = 0xFFF0B0;
    /** Half the width of a line for the whole of it, of a line for one car (a hundredth more for each it is not the first of), and of the headlamp. */
    public static final float RAILS = 2.1f, SINGLE = 1.95f, LAMP_WIDE = 1.35f;
    /** How wide the marks are where it lands from a leap, where it will stop, along a line it is making up as it goes, and where luggage falls. */
    public static final float LANDING = 3.4f, STOP = 3.2f, NODE = 2, LUGGAGE = 2.3f;
    /** How fast it goes: through the room, one car at a time, and round the circle, which is so many laps on rails this wide. */
    public static final double EXPRESS = 1.35, ALONE = 1.25, ROUND = 1, LAPS = 1.55;
    public static final float CIRCLE_WIDE = 4.1f;
    /** How long it takes to get down its hole, how long a leap is in the air, and how long before it stands up anywhere that is marked. */
    public static final int DOWN = 11, FLIGHT = 17, WARN_STOP = 24;
    /** The bite and the headlamp, from the start of each. */
    public static final int BITE = 20, BEAM_AT = 24;

    private static final Runnable NOTHING = new Runnable() {
        @Override
        public void run() {}
    };

    private final List<TramLine> lines = new ArrayList<TramLine>();
    private final Map<UUID, Integer> struck = new HashMap<UUID, Integer>();
    /** Goes up whenever the timetable is torn up, so that nothing planned before then happens. */
    private int service;
    private int now, bite = 20, under;
    private boolean placed, stood = true;
    private double stopX, stopZ;
    private float yaw, want, last;

    TramBrain(EntityRiftMob mob) {
        super(mob);
        cooldown = 60;
    }

    /** Something on the timetable. */
    private abstract class Due implements Runnable {
        private final int mine = service;

        @Override
        public final void run() {
            if (mine == service && !mob.isDead && mob.getHealth() > 0) go();
        }

        abstract void go();
    }

    @Override
    public void tick() {
        now++;
        if (!placed) {
            placed = true;
            stopX = mob.posX;
            stopZ = mob.posZ;
            yaw = want = mob.rotationYaw;
        }
        if (bite > 0) bite--;
        super.tick();
        if (stood) {
            mob.setPosition(stopX, fight.floorY(stopX, stopZ), stopZ);
            float most = phase == 1 ? 5 : 7;
            yaw += Math.max(-most, Math.min(most, MathHelper.wrapAngleTo180_float(want - yaw)));
        } else ride();
        mob.motionX = mob.motionZ = 0;
        mob.rotationYaw = mob.renderYawOffset = mob.rotationYawHead = yaw;
        double r = Math.toRadians(yaw);
        mob.getLookHelper().setLookPosition(mob.posX - Math.sin(r) * 9, mob.posY + mob.getEyeHeight(), mob.posZ + Math.cos(r) * 9, 360, 360);
        collide();
    }

    /** What can be hit goes with the car the driver is in, for as long as that is above ground. */
    private void ride() {
        double[] c = new double[5];
        boolean up = false;
        for (TramLine l : lines) {
            if (!l.has(0) || !l.car(0, now, c) || c[1] < fight.floorY(c[0], c[2]) - 2) continue;
            double[] in = clampToArena(c[0], c[2]);
            mob.setPosition(in[0], fight.floorY(in[0], in[1]), in[1]);
            yaw = want = (float) Math.toDegrees(c[3]);
            up = true;
        }
        under = up ? 0 : under + 1;
        // It can still be hit on its way down.
        aloft = under > DOWN - 3;
    }

    /** Everybody the tram is touching. */
    private void collide() {
        double[] c = new double[5];
        for (int i = lines.size() - 1; i >= 0; i--) {
            TramLine l = lines.get(i);
            if (l.size() > 1 && now > l.gone() + 8) {
                lines.remove(i);
                continue;
            }
            for (int k = l.first; k < l.first + l.count; k++) {
                if (!l.car(k, now, c)) continue;
                double fx = -Math.sin(c[3]), fz = Math.cos(c[3]), reach = TramLine.CAR / 2 * Math.cos(c[4]) + .5;
                for (RunPlayer p : run.fighters()) {
                    EntityPlayerMP e = p.entity();
                    double dx = e.posX - c[0], dz = e.posZ - c[2], along = dx * fx + dz * fz, across = dx * fz - dz * fx;
                    double low = c[1] + along * Math.tan(Math.max(-1.2, Math.min(1.2, c[4])));
                    // Over their heads, or under their feet.
                    if (Math.abs(along) > reach || Math.abs(across) > TramLine.HALF || e.posY + 1.7 < low || e.posY > low + 3.6) continue;
                    Integer free = struck.get(p.uuid);
                    if (free != null && now < free) continue;
                    struck.put(p.uuid, now + 22);
                    hit(e, mob.damage * 1.35f, false);
                    double side = across >= 0 ? 1 : -1;
                    double kx = fz * side * .8 + fx * .35, kz = -fx * side * .8 + fz * .35, ox = e.posX - fight.centerX(), oz = e.posZ - fight.centerZ(), o = Math.max(.1, Math.hypot(ox, oz)), out = (kx * ox + kz * oz) / o;
                    // Off the line, but not off the edge of the room, which on this floor is generally on fire.
                    if (o > fight.arenaRadius() * .55 && out > 0) {
                        kx -= ox / o * out;
                        kz -= oz / o * out;
                    }
                    run.knock(e, kx, kz, 1);
                    own("boss.tram.hit", 2, 1);
                }
            }
        }
    }

    // ---- the timetable

    private void leave() {
        if (stood) own("boss.tram.down", 2.4f, 1);
        stood = false;
        under = 0;
    }

    /** Where it will stand up next. at is ticks from now. */
    private void stop(final double x, final double z, int at) {
        run.later(Math.max(1, at - WARN_STOP), new Due() {
            @Override
            void go() {
                final int mine = service;
                final Shape s = Shape.circle(x, z, STOP);
                run.telegraph(mob, s, WARN_STOP, AMBER, new Runnable() {
                    @Override
                    public void run() {
                        if (mine != service || mob.isDead || mob.getHealth() <= 0) return;
                        stood = true;
                        aloft = false;
                        stopX = x;
                        stopZ = z;
                        bite = 30;
                        // Anything still running by then was cut short.
                        for (int i = lines.size() - 1; i >= 0; i--) if (lines.get(i).size() == 0 || lines.get(i).gone() > now + 6) lines.remove(i);
                        mob.setPosition(x, fight.floorY(x, z), z);
                        run.hitPlayers(mob, s, mob.damage * 1.2f, .9);
                        run.burstShape(s, EnumParticleTypes.SMOKE_LARGE);
                        own("boss.tram.up", 2.6f, 1);
                        if (target != null && target.targetable()) yaw = want = yawTo(x, z, target.entity().posX, target.entity().posZ);
                    }
                });
                soundAt(1, x, z, "boss.tram.rails", 1.6f, .8f);
            }
        });
    }

    /** Stops wherever is best by the time that has to be decided. */
    private void halt(int back) {
        run.later(back - WARN_STOP - 1, new Due() {
            @Override
            void go() {
                double[] s = platform();
                stop(s[0], s[1], 0);
            }
        });
    }

    /** Somewhere they are not, but could be. */
    private double[] platform() {
        double r = Math.min(8, fight.arenaRadius() * .6), most = -99;
        double[] best = {fight.centerX(), fight.centerZ()};
        for (int i = 0; i < 12; i++) {
            double a = rand.nextDouble() * Math.PI * 2, d = Math.sqrt(rand.nextDouble()) * r, x = fight.centerX() + Math.cos(a) * d, z = fight.centerZ() + Math.sin(a) * d;
            if (!fight.standable(x, z)) continue;
            RunPlayer p = run.nearest(x, z, 64);
            double near = p == null ? 6 : p.entity().getDistance(x, p.entity().posY, z), good = Math.min(4, Math.hypot(x - stopX, z - stopZ) * .4) - Math.abs(near - 5.5);
            if (good > most) {
                most = good;
                best = new double[]{x, z};
            }
        }
        return best;
    }

    private EntityPlayerMP somebody(int i) {
        List<RunPlayer> l = run.fighters();
        return l.isEmpty() ? null : l.get(Math.floorMod(i, l.size())).entity();
    }

    /** How far out the lines go, which is most of the room but never so far that there is no time to walk across. */
    private double far() {
        return Math.min(14, fight.arenaRadius());
    }

    /** Lays a line through a place, from one side of the room to the other. */
    private void through(double x, double z, float yaw, int delay, double speed, int first, int count) {
        double r = Math.toRadians(yaw), dx = -Math.sin(r), dz = Math.cos(r), far = far(), px = x - fight.centerX(), pz = z - fight.centerZ(), d = Math.hypot(px, pz);
        if (d > far * .85) {
            px *= far * .85 / d;
            pz *= far * .85 / d;
        }
        double along = px * dx + pz * dz, half = Math.sqrt(Math.max(16, far * far - (px * px + pz * pz - along * along)));
        double sx = fight.centerX() + px - dx * (along + half), sz = fight.centerZ() + pz - dz * (along + half);
        run.telegraph(mob, Shape.line(sx, sz, yaw, half * 2, count == 1 ? SINGLE + first * .01f : RAILS), delay, RED, NOTHING);
        lines.add(TramLine.straight(now + delay, sx, fight.floorY(sx, sz), sz, yaw, half * 2, speed, first, count));
        soundAt(1, sx, sz, "boss.tram.rails", 2, .9f + rand.nextFloat() * .2f);
        soundAt(Math.max(1, delay - 7), sx, sz, "boss.tram.pass", 3, (float) speed / 1.35f);
    }

    @Override
    protected void attack(int a, EntityPlayerMP p) {
        service++;
        leave();
        int back;
        switch (a) {
            case 0: back = express(); break;
            case 1: back = circle(); break;
            case 2: back = leapfrog(); break;
            case 3: back = divided(); break;
            default: back = diversion();
        }
        windup = back + 6;
        cooldown = back + (phase == 1 ? 120 : 108);
    }

    /** Through whoever is next, and then through whoever is after that. */
    private int express() {
        final int times = phase == 1 ? 2 : 3, beat = phase == 1 ? 42 : 38, warn = phase == 1 ? 30 : 26;
        own("boss.tram.chime", 2.4f, 1);
        for (int i = 0; i < times; i++) {
            final int turn = i + service;
            run.later(2 + i * beat, new Due() {
                @Override
                void go() {
                    EntityPlayerMP t = somebody(turn);
                    last += 55 + rand.nextInt(70);
                    through(t == null ? fight.centerX() : t.posX, t == null ? fight.centerZ() : t.posZ, last, warn, EXPRESS, 0, TramLine.CARS);
                }
            });
        }
        int back = 2 + (times - 1) * beat + warn + 34;
        halt(back);
        return back;
    }

    /** The circle line, and lost property for whoever thinks it is safe in the middle. */
    private int circle() {
        double r = Math.min(6.8, fight.arenaRadius() * .62), x = fight.centerX(), z = fight.centerZ(), turn = rand.nextDouble() * Math.PI * 2;
        int way = rand.nextBoolean() ? 1 : -1, warn = 32, lap = (int) (LAPS * 2 * Math.PI * r / ROUND);
        // A ring has no use for a direction, so its mark carries where on it the tram comes up, and which way it goes from there.
        run.telegraph(mob, new Shape(Shape.Type.RING, x, z, (float) r - CIRCLE_WIDE / 2, (float) r + CIRCLE_WIDE / 2, way * (1 + (float) Math.toDegrees(turn))), warn, RED, NOTHING);
        lines.add(TramLine.circle(now + warn, x, fight.floorY(x, z), z, r, turn, way, LAPS, ROUND));
        own("boss.tram.chime", 2.4f, .8f);
        soundAt(2, x, z, "boss.tram.rails", 2.4f, .7f);
        for (int i = 0; i * 26 < lap; i++) soundAt(warn - 6 + i * 26, x, z, "boss.tram.pass", 2.4f, .8f);
        for (int i = 0; i < lap / 15; i++) {
            run.later(warn - 4 + i * 15, new Due() {
                @Override
                void go() {
                    for (RunPlayer p : run.fighters()) {
                        double[] t = clampToArena(p.entity().posX, p.entity().posZ);
                        strike(Shape.circle(t[0], t[1], LUGGAGE), 22, AMBER, .9f, .3);
                        soundAt(21, t[0], t[1], "boss.tram.case", 1.6f, .8f + rand.nextFloat() * .4f);
                    }
                }
            });
        }
        int back = warn + lap + 22;
        halt(back);
        return back;
    }

    /** Out of the floor and into it again, over the top, on to wherever somebody is standing. Under the middle of it is a very good place to be. */
    private int leapfrog() {
        final int times = phase == 1 ? 3 : 4, beat = phase == 1 ? 34 : 31, warn = 29;
        final double[] from = {stopX, stopZ};
        final TramLine l = new TramLine(0, TramLine.CARS);
        lines.add(l);
        for (int i = 0; i < times; i++) {
            final int turn = i;
            run.later(3 + i * beat, new Due() {
                @Override
                void go() {
                    EntityPlayerMP p = somebody(turn + service);
                    double[] t = p == null ? platform() : clampToArena(p.posX, p.posZ);
                    double dx = t[0] - from[0], dz = t[1] - from[1], d = Math.hypot(dx, dz);
                    if (d < 4) {
                        // Too near to be a leap, so it comes down on the far side of them.
                        double a = d < .3 ? rand.nextDouble() * Math.PI * 2 : Math.atan2(dz, dx), on = Math.max(4, d + 1.5);
                        t = clampToArena(from[0] + Math.cos(a) * on, from[1] + Math.sin(a) * on);
                    }
                    strike(Shape.circle(t[0], t[1], LANDING), warn, RED, 1.5f, .8);
                    l.leap(now + warn, FLIGHT, from[0], fight.floorY(from[0], from[1]), from[1], t[0], fight.floorY(t[0], t[1]), t[1]);
                    soundAt(warn - FLIGHT, from[0], from[1], "boss.tram.up", 2.2f, 1.2f);
                    soundAt(warn, t[0], t[1], "boss.tram.land", 3, 1);
                    from[0] = t[0];
                    from[1] = t[1];
                    if (turn == times - 1) stop(t[0], t[1], warn + 28);
                }
            });
        }
        own("boss.tram.chime", 2.4f, 1.15f);
        return 3 + (times - 1) * beat + warn + 28;
    }

    /** This train divides. Three lines side by side and one car on each, then across those, then across those. */
    private int divided() {
        final float yaw = rand.nextInt(360);
        final int warn = 30, beat = 33, sets = 3;
        run.announce("", "This tram divides here. Do be in the right part of it.", City.VOICE);
        own("boss.tram.split", 2.6f, 1);
        for (int i = 0; i < sets; i++) {
            final int turn = i;
            run.later(3 + i * beat, new Due() {
                @Override
                void go() {
                    float y = yaw + (turn == 1 ? 90 : turn * 22.5f);
                    double r = Math.toRadians(y), ax = Math.cos(r), az = Math.sin(r), apart = 6.6;
                    EntityPlayerMP p = somebody(turn + service);
                    // One of the three goes through somebody, and the other two are wherever that leaves them.
                    double off = p == null ? 0 : (p.posX - fight.centerX()) * ax + (p.posZ - fight.centerZ()) * az;
                    off -= apart * Math.round(off / apart);
                    for (int c = 0; c < 3; c++) {
                        double at = off + (c - 1) * apart;
                        through(fight.centerX() + ax * at, fight.centerZ() + az * at, c == 1 ? y + 180 : y, warn, ALONE, (c + turn) % 3, 1);
                    }
                }
            });
        }
        int back = 3 + (sets - 1) * beat + warn + 34;
        halt(back);
        return back;
    }

    /** A diversion is in operation: it lays the line behind whoever it is after, and comes along it. */
    private int diversion() {
        final int step = 4, nodes = 27, warn = 26;
        final double pace = 1.9;
        final TramLine l = new TramLine(0, TramLine.CARS);
        EntityPlayerMP p = somebody(service);
        final double[] tip = {stopX, stopZ, p == null ? rand.nextDouble() * 6 : Math.atan2(p.posZ - stopZ, p.posX - stopX)};
        lines.add(l);
        for (int i = 0; i < nodes; i++) {
            final int turn = i;
            run.later(2 + i * step, new Due() {
                @Override
                void go() {
                    EntityPlayerMP t = somebody(turn / 9 + service);
                    boolean out = t == null || Math.hypot(tip[0] - fight.centerX(), tip[1] - fight.centerZ()) > far() - 1.5;
                    double by = Math.atan2((out ? fight.centerZ() : t.posZ) - tip[1], (out ? fight.centerX() : t.posX) - tip[0]) - tip[2];
                    // It cannot turn as fast as somebody on foot.
                    tip[2] += Math.max(-.36, Math.min(.36, Math.atan2(Math.sin(by), Math.cos(by))));
                    tip[0] += Math.cos(tip[2]) * pace;
                    tip[1] += Math.sin(tip[2]) * pace;
                    run.telegraph(mob, Shape.circle(tip[0], tip[1], NODE), warn, RED, NOTHING);
                    l.add(now + warn, tip[0], fight.floorY(tip[0], tip[1]), tip[1]);
                    if (turn % 6 == 0) soundAt(1, tip[0], tip[1], "boss.tram.rails", 1.6f, 1.1f);
                    if (turn % 5 == 0) soundAt(warn, tip[0], tip[1], "boss.tram.pass", 2, .7f);
                }
            });
        }
        run.announce("", "A diversion is in operation. It is you.", City.VOICE);
        own("boss.tram.chime", 2.4f, .7f);
        int back = 2 + (nodes - 1) * step + warn + 30;
        halt(back);
        return back;
    }

    // ---- at the stop

    @Override
    protected void roam(EntityPlayerMP p, double dist) {
        mob.getNavigator().clearPathEntity();
        if (!stood) return;
        want = yawTo(mob.posX, mob.posZ, p.posX, p.posZ);
        if (bite > 0 || cooldown < 30) return;
        yaw = want;
        if (dist < girth() + 5) {
            // Mind the doors.
            begin(0, BITE + 4);
            bite = 46;
            strike(Shape.cone(mob.posX, mob.posZ, want, 8, 42), BITE, RED, 1.1f, .7);
            cue(BITE - 2, swat(), 2, 1);
            return;
        }
        // Whoever is waiting at the other end of the platform gets the headlamp.
        begin(0, BEAM_AT + 4);
        bite = 44;
        final int mine = service;
        final Shape s = Shape.line(mob.posX, mob.posZ, want, 24, LAMP_WIDE);
        run.telegraph(mob, s, BEAM_AT, BEAM, new Runnable() {
            @Override
            public void run() {
                if (mine != service || mob.isDead || mob.getHealth() <= 0) return;
                run.hitPlayers(mob, s, mob.damage * .9f, .2);
                run.burstShape(s, EnumParticleTypes.FIREWORKS_SPARK);
            }
        });
        cue(BEAM_AT - 1, "boss.tram.lamp", 2.4f, 1);
    }

    @Override
    protected String swat() {
        return "boss.tram.bite";
    }

    // ---- what is said

    @Override
    protected void arriving(int t) {
        if (t == 2) own("boss.tram.rails", 2.6f, .7f);
        if (t == 8) run.announce("", "The 8:15 is now approaching. We are sorry for the delay of ninety-one years.", City.VOICE);
        if (t == 12) own("boss.tram.pass", 3, .9f);
        if (t == 34) own("boss.tram.chime", 2.4f, .9f);
        if (t == 60) own("boss.tram.up", 2.8f, .9f);
        if (t == 74) own("boss.tram.horn", 3, 1);
    }

    @Override
    protected void changing() {
        service++;
        own("boss.tram.hurt", 3, .8f);
        cue(14, "boss.tram.rails", 2.4f, .6f);
        cue(30, "boss.tram.split", 3, .7f);
        cue(CHANGE_BLOW - 4, "boss.tram.horn", 3.4f, .8f);
        bite = CHANGE_TICKS + 20;
        cooldown = CHANGE_TICKS + 40;
        if (stood) return;
        // Wherever it had got to, it stops there and has it out.
        double[] s = clampToArena(mob.posX, mob.posZ);
        boolean fits = fight.standable(s[0], s[1]);
        for (int i = lines.size() - 1; i >= 0; i--) if (lines.get(i).size() == 0 || lines.get(i).begins() > now + 2) lines.remove(i);
        stop(fits ? s[0] : fight.centerX(), fits ? s[1] : fight.centerZ(), 0);
    }

    @Override
    protected String changeLine() {
        return "This service will no longer be stopping.";
    }

    @Override
    protected void dying(int t) {
        if (t == 2) own("boss.tram.hurt", 3, .7f);
        if (t == 24) own("boss.tram.brake", 3, 1);
        if (t == 48) own("boss.tram.land", 3, .8f);
        if (t == 62) own("boss.tram.doors", 2.2f, 1);
        if (t == 84) own("boss.tram.chime", 1.8f, .7f);
        if (t == 66) run.announce("", "All change, please. All change. You have all been very patient.", City.VOICE);
    }
}
