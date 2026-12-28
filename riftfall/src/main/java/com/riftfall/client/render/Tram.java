package com.riftfall.client.render;

import com.riftfall.client.ClientState;
import com.riftfall.client.render.MobMesh.Part;
import com.riftfall.entity.BossBrain;
import com.riftfall.entity.EntityRiftMob;
import com.riftfall.entity.MobKind;
import com.riftfall.entity.TramBrain;
import com.riftfall.entity.TramLine;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.MathHelper;

/**
 * The 8:15. Three cars that go where {@link TramProps} says the line goes, and stand up out of the floor in between like something looking
 * over a wall. Nothing here walks: a car is put on its rails and everything on it follows from how fast that is and who is on board.
 */
final class Tram extends BossModel {
    /** How far down its hole the whole of it is, and how long it is getting out. */
    private static final double DOWN = 17;
    private static final float RISE = 12;
    /**
     * The curves it stands in, from the front of it back and down into the hole: how far ahead of the hole, and how high its wheels are there.
     * At rest, reared up, with its mouth on the floor, and for good.
     */
    private static final double[][] IDLE = {{6, 2.4}, {4.2, 3.2}, {2.4, 3.9}, {.7, 4.1}, {-.3, 3.3}, {-.2, 1.6}, {.6, -.2}, {1.5, -2}, {1.8, -30}},
            REAR = {{4, 7}, {2.9, 5.7}, {1.6, 4.8}, {.2, 4.3}, {-.6, 3.3}, {-.2, 1.6}, {.6, -.2}, {1.5, -2}, {1.8, -30}},
            BITE = {{8.2, .3}, {6.3, .6}, {4.4, 1.2}, {2.7, 2.2}, {1, 2.6}, {.3, 1.4}, {.9, -.4}, {1.6, -2.2}, {1.8, -30}},
            DEAD = {{7.4, .02}, {5.4, .05}, {3.5, .3}, {1.8, .9}, {.6, .9}, {.6, -.4}, {1.2, -1.8}, {1.7, -3.4}, {1.8, -30}};

    private final Part[] car = row("car", 3), rib = row("rib", 10), strap = row("strap", 4);
    private final Part jaw = part("jaw"), lamp = part("lamp"), calm = part("calm"), cross = part("cross"), unlit = part("out"), lidU = part("lidU"), lidD = part("lidD"), driver = part("driver"),
            poleA = part("poleA"), poleB = part("poleB"), bow = part("bow"), spark = part("spark"), tail = part("tail");
    /** In the order LATE, 8:15, SORRY, YOU, ALL CHANGE. */
    private final Part[] sign = {part("signL"), part("sign8"), part("signS"), part("signY"), part("signA")};
    private final Part[] horn = pair("horn"), look = pair("look");
    private final Part[][] hip = new Part[3][6], wheel = new Part[3][6], fin = new Part[3][6], door = new Part[3][2], pax = new Part[3][8], nod = new Part[3][8], wave = new Part[3][8];

    private final double[][] at = new double[3][5];
    private final boolean[] seen = new boolean[3];
    private final double[] point = new double[2];
    /** The curve it is standing in this frame, made round, with how far along it each place is. */
    private final double[][] curve = new double[8 * 6 + 1][3];

    Tram() {
        super(MobKind.TRAM);
        // It is not rocked about its feet, having none, and the far end of it would go through the wall.
        give = 0;
        for (int c = 0; c < 3; c++) {
            for (int i = 0; i < 6; i++) {
                String s = i % 2 == 0 ? "R" : "L";
                hip[c][i] = part("hip" + c + i / 2 + s);
                wheel[c][i] = part("wheel" + c + i / 2 + s);
                if (c > 0 || i < 4) fin[c][i] = part("fin" + c + i / 2 + s);
            }
            door[c] = pair("door" + c);
            for (int i = 0; i < 8; i++) {
                if (c == 0 && i > 5) continue;
                String n = c + (i % 2 == 0 ? "R" : "L") + i / 2;
                pax[c][i] = part("pax" + n);
                nod[c][i] = part("nod" + n);
                wave[c][i] = part("wave" + n);
            }
        }
    }

    // ---- where everything is

    /** Rounds off the curve, being this much of each. */
    private void bend(float rear, float bite, float dead, float breath) {
        double[][] p = new double[9][2];
        for (int i = 0; i < 9; i++)
            for (int k = 0; k < 2; k++) {
                double v = IDLE[i][k];
                v += (REAR[i][k] - v) * rear;
                v += (BITE[i][k] - v) * bite;
                v += (DEAD[i][k] - v) * dead;
                // Lives in the front end of it and not where it goes through the floor.
                if (i < 5) v += (k == 0 ? .10 : .16) * breath * (5 - i) / 5;
                p[i][k] = v;
            }
        int n = 0;
        for (int i = 0; i < 8; i++) {
            double[] a = p[Math.max(0, i - 1)], b = p[i], c = p[i + 1], d = p[Math.min(8, i + 2)];
            for (int j = 0; j < 6; j++) {
                double t = j / 6., x, y;
                if (i >= 6) {
                    x = b[0] + (c[0] - b[0]) * t;
                    y = b[1] + (c[1] - b[1]) * t;
                } else {
                    x = round(a[0], b[0], c[0], d[0], t);
                    y = round(a[1], b[1], c[1], Math.max(d[1], c[1] - 2.5), t);
                }
                put(n++, x, y);
            }
        }
        put(n, p[8][0], p[8][1]);
    }

    private void put(int n, double x, double y) {
        curve[n][0] = x;
        curve[n][1] = y;
        curve[n][2] = n == 0 ? 0 : curve[n - 1][2] + Math.hypot(x - curve[n - 1][0], y - curve[n - 1][1]);
    }

    private static double round(double a, double b, double c, double d, double t) {
        return .5 * (2 * b + (c - a) * t + (2 * a - 5 * b + 4 * c - d) * t * t + (3 * b - a - 3 * c + d) * t * t * t);
    }

    private void along(double s) {
        int i = 0;
        while (i < curve.length - 2 && s > curve[i + 1][2]) i++;
        double u = (s - curve[i][2]) / Math.max(.01, curve[i + 1][2] - curve[i][2]);
        point[0] = curve[i][0] + (curve[i + 1][0] - curve[i][0]) * u;
        point[1] = curve[i][1] + (curve[i + 1][1] - curve[i][1]) * u;
    }

    /** One car standing up. out of 1 is all the way. */
    private void stand(TramProps.Stand s, int c, double out, double yaw, double[] to) {
        double mid = TramLine.CAR / 2 + c * TramLine.PITCH + (1 - out) * DOWN;
        along(mid - TramLine.WHEELS);
        double fx = point[0], fy = point[1];
        along(mid + TramLine.WHEELS);
        double ahead = (fx + point[0]) / 2, high = (fy + point[1]) / 2;
        to[0] = s.x - Math.sin(yaw) * ahead;
        to[1] = s.y + high;
        to[2] = s.z + Math.cos(yaw) * ahead;
        to[3] = yaw;
        to[4] = Math.atan2(fy - point[1], fx - point[0]);
    }

    private static double near(double a, double b, double t) {
        double d = b - a;
        return a + Math.atan2(Math.sin(d), Math.cos(d)) * t;
    }

    /** Puts a piece that hangs from nothing at a place in the world. */
    private static void place(Part p, double[] w, double ex, double ey, double ez, double yaw) {
        double x = w[0] - ex, y = w[1] - ey, z = w[2] - ez, fx = -Math.sin(yaw), fz = Math.cos(yaw);
        p.move((float) ((x * fz - z * fx) * 8) - p.atX(), (float) (24 - y * 8) - p.atY(), (float) (-(x * fx + z * fz) * 8) - p.atZ());
        p.turn((float) -w[4], (float) (w[3] - yaw), 0);
    }

    @Override
    void pose(EntityRiftMob e, Anim a, float look_, float pitch) {
        TramProps.Service s = TramProps.of(e);
        float now = ClientState.now(), partial = now - ClientState.tick, t = a.time;
        double ex = e.lastTickPosX + (e.posX - e.lastTickPosX) * partial, ey = e.lastTickPosY + (e.posY - e.lastTickPosY) * partial, ez = e.lastTickPosZ + (e.posZ - e.lastTickPosZ) * partial;
        double yaw = Math.toRadians(e.prevRenderYawOffset + MathHelper.wrapAngleTo180_float(e.renderYawOffset - e.prevRenderYawOffset) * partial);
        boolean two = second(e);
        float dead = a.dead * 116;

        if (e.arriving > 0 && !s.arrived) {
            // Straight through without stopping, to begin with. Then it thinks again.
            float began = now - a.arrive * e.kind.arrive;
            double r = yaw;
            s.arrived = true;
            s.tracks.add(TramProps.straight(e.worldObj, began, began + 16, e.posX + Math.sin(r) * 12, e.posY, e.posZ - Math.cos(r) * 12, (float) Math.toDegrees(r), 24, 1.25, 0, TramLine.CARS));
            TramProps.Stand n = new TramProps.Stand();
            n.x = e.posX;
            n.y = e.posY;
            n.z = e.posZ;
            n.at = began + 60;
            s.next = n;
            s.holes.add(TramProps.hole(e.worldObj, n.x, n.y, n.z, began + 46, Float.MAX_VALUE, true));
        }
        if (s.next != null && now >= s.next.at - 3) {
            s.stand = s.next;
            s.next = null;
        }
        boolean caught = a.dead > 0 && (s.stand == null || s.stand.left < now);
        if (caught || s.stand == null && s.next == null && s.tracks.isEmpty() && !e.flag(EntityRiftMob.F_ALOFT)) {
            // Somebody who came in late, or a mark that was missed. Or it was got on the way to somewhere, and has it out there.
            s.stand = new TramProps.Stand();
            s.stand.x = e.posX;
            s.stand.y = e.posY;
            s.stand.z = e.posZ;
            s.stand.at = caught ? now : now - 30;
            s.holes.add(TramProps.hole(e.worldObj, e.posX, e.posY, e.posZ, now, Float.MAX_VALUE, true));
        }

        float change = since(a, BossBrain.CHANGE, BossBrain.CHANGE_TICKS + 6);
        float bite = now - s.bite, beam = now - s.beam, up = s.stand == null ? 99 : now - s.stand.at;
        float snap = env(bite, -999, -998, -998, -997), wind = 0;
        if (bite > -TramBrain.BITE && bite < 22) {
            wind = ease(seg(bite, -TramBrain.BITE, -7)) * (1 - in(seg(bite, -4, 0)));
            snap = in(seg(bite, -4, 0)) * (1 - ease(seg(bite, 6, 20)));
        }
        float glare = beam > -TramBrain.BEAM_AT && beam < 16 ? ease(seg(beam, -TramBrain.BEAM_AT, -12)) * (1 - ease(seg(beam, 5, 15))) : 0;
        float rage = env(change, 34, 46, 62, 78), crouch = env(change, 0, 16, 34, 44), boast = e.arriving > 0 ? env(a.arrive * e.kind.arrive, 68, 75, 84, 90) : 0;
        float shake = Math.max(env(change, 4, 10, 30, 44), a.hurt * .5f) + a.stun * .6f;
        float gone = a.dead > 0 ? ease(seg(dead, 16, 47)) : 0;
        float rears = clamp(wind * .75f + rage + boast + .25f * glare + (a.dead > 0 ? .5f * env(dead, 0, 6, 12, 22) : 0), 0, 1) * (1 - gone);
        bend(rears, clamp(snap + .35f * crouch, 0, 1), gone, sin(t * .06f));

        // Standing, the hole is what it turns about.
        double out = 0;
        if (s.stand != null) {
            out = up < 0 ? .25 * (1 + up / 3) : up < RISE ? .25 + .75 * spring(up / RISE) : 1;
            if (now > s.stand.left && a.dead <= 0) out *= 1 - in(seg(now, s.stand.left, s.stand.left + TramBrain.DOWN));
            if (a.dead > 0) out *= 1 - ease(seg(dead, 100, 116));
        }
        double sway = yaw + .07 * sin(t * .043f) * (1 - gone) + .05 * shake * sin(t * 1.9f);
        double[] c = new double[5];
        for (int i = 0; i < 3; i++) {
            TramProps.Track on = a.dead > 0 || s.stand != null && now > s.stand.at - 3 && now < s.stand.left + TramBrain.DOWN && s.stand.left < Float.MAX_VALUE ? null : s.on(i, now, c);
            Object by = on;
            if (on == null) {
                if (s.stand == null || out <= .01) {
                    seen[i] = false;
                    s.by[i] = null;
                    s.speed[i] = 0;
                    continue;
                }
                stand(s.stand, i, out, sway, c);
                by = s.stand;
            }
            if (s.by[i] != by) {
                // Only ever from one to another when it has been stopped halfway. Otherwise it is under the floor at the time.
                if (s.by[i] != null && s.was[i][1] > ey - 5 && c[1] > ey - 9) {
                    System.arraycopy(s.was[i], 0, s.from[i], 0, 5);
                    s.moved[i] = now;
                }
                s.by[i] = by;
            }
            float over = seg(now, s.moved[i], s.moved[i] + 11);
            if (over < 1) {
                over = ease(over);
                for (int k = 0; k < 3; k++) c[k] = s.from[i][k] + (c[k] - s.from[i][k]) * over;
                for (int k = 3; k < 5; k++) c[k] = near(s.from[i][k], c[k], over);
            }
            double step = Math.sqrt((c[0] - s.was[i][0]) * (c[0] - s.was[i][0]) + (c[1] - s.was[i][1]) * (c[1] - s.was[i][1]) + (c[2] - s.was[i][2]) * (c[2] - s.was[i][2]));
            if (step < 4) s.rolled[i] += step;
            s.speed[i] += ((on != null ? 1 : 0) - s.speed[i]) * .2f;
            System.arraycopy(c, 0, s.was[i], 0, 5);
            System.arraycopy(c, 0, at[i], 0, 5);
            seen[i] = true;
            place(car[i], c, ex, ey, ez, yaw);
            // Rolls a little into whatever it is doing, and never sits quite still on its springs.
            float jolt = on == null ? 0 : s.speed[i];
            car[i].turn(.012f * jolt * sin(now * 1.3f + i * 2), 0, .03f * jolt * sin(now * .55f - i * 1.4f) + .05f * shake * sin(t * 2.3f + i));
        }
        for (int i = 0; i < 3; i++) car[i].show = seen[i];
        if (seen[0]) {
            double cp = Math.cos(at[0][4]), sp = Math.sin(at[0][4]), ahead = 2.8 * cp - 1.95 * sp;
            s.lamp[0] = at[0][0] - Math.sin(at[0][3]) * ahead;
            s.lamp[1] = at[0][1] + 2.8 * sp + 1.95 * cp;
            s.lamp[2] = at[0][2] + Math.cos(at[0][3]) * ahead;
        }
        for (int g = 0; g < 2; g++) {
            boolean joined = seen[g] && seen[g + 1] && s.by[g] == s.by[g + 1];
            for (int k = 0; k < 5; k++) {
                Part p = rib[g * 5 + k];
                p.show = joined;
                if (!joined) continue;
                float u = (k + .5f) / 5;
                double ca = Math.cos(at[g][4]), cb = Math.cos(at[g + 1][4]), half = TramLine.CAR / 2 - .1;
                double[] w = new double[5], from = {at[g][0] + Math.sin(at[g][3]) * ca * half, at[g][1] - Math.sin(at[g][4]) * half, at[g][2] - Math.cos(at[g][3]) * ca * half},
                        to = {at[g + 1][0] - Math.sin(at[g + 1][3]) * cb * half, at[g + 1][1] + Math.sin(at[g + 1][4]) * half, at[g + 1][2] + Math.cos(at[g + 1][3]) * cb * half};
                double gap = 0;
                for (int j = 0; j < 3; j++) {
                    w[j] = from[j] * (1 - u) + to[j] * u;
                    gap += (to[j] - from[j]) * (to[j] - from[j]);
                }
                w[3] = near(at[g][3], at[g + 1][3], u);
                w[4] = near(at[g][4], at[g + 1][4], u);
                place(p, w, ex, ey, ez, yaw);
                float swell = .04f * sin(t * .13f - (g * 5 + k) * .8f);
                // It gives as much as it has to, and more where it is bent and the middle of it is not all there is.
                double bent = Math.abs(at[g][4] - at[g + 1][4]);
                p.size(1 + swell, 1 + swell, (float) Math.max(1.35, Math.min(3.4, 1.05 * Math.sqrt(gap) + 1.1 * bent)));
            }
        }

        board(s, a, t, two, shake, gone, dead, rage);
        front(e, s, a, t, two, wind, snap, glare, rage + boast, crouch, gone, dead, change, ex, ez, yaw);
    }

    /** Wheels, doors, leaves and everybody on it. */
    private void board(TramProps.Service s, Anim a, float t, boolean two, float shake, float gone, float dead, float rage) {
        for (int c = 0; c < 3; c++) {
            if (!seen[c]) continue;
            float go = s.speed[c], spin = (float) (s.rolled[c] * 2.6 % (2 * Math.PI)), idle = 1 - go;
            for (int i = 0; i < 6; i++) {
                float side = i % 2 == 0 ? -1 : 1, ph = t * .22f + i / 2 * 1.5f + c + (side > 0 ? PI : 0);
                // Along the rails they run, and in the air they feel about for some.
                hip[c][i].turn(idle * .28f * sin(ph) * (1 - gone) + go * .06f * sin(t * 1.7f + i), 0, side * (idle * (.16f + .12f * sin(ph * .7f + 1)) + .4f * gone));
                wheel[c][i].turn(spin + idle * t * .06f, 0, 0);
            }
            for (int i = 0; i < 6; i++) {
                if (fin[c][i] == null) continue;
                float side = i % 2 == 0 ? -1 : 1, wave_ = .5f + .5f * sin(t * (two ? .20f : .09f) - (c * 3 + i / 2) * .9f);
                float lift = (two ? .55f : .22f) + .16f * wave_ + .7f * rage + .5f * shake * wave_ + .12f * go * sin(t * 1.1f - i - c * 6);
                lift = mix(lift, .02f, gone);
                fin[c][i].turn(lift, 0, side * (.10f - .45f * lift));
            }
            float open = c == 0 ? idle * (1 - gone) * .55f : idle * .8f;
            if (a.dead > 0) open = Math.max(open * (1 - gone), ease(seg(dead, 58 + c * 3, 66 + c * 3)));
            for (int i = 0; i < 2; i++) {
                float side = i == 0 ? -1 : 1, rattle = .04f * sin(t * .8f + c * 2 + i) * idle;
                door[c][i].move(side * 1.5f * Math.min(1, open * 5), 0, 7.6f * open + rattle * 8);
            }
            for (int i = 0; i < 8; i++) {
                if (pax[c][i] == null) continue;
                float own = c * 2.3f + i * 1.7f, side = i % 2 == 0 ? -1 : 1;
                // In the second half they have the windows out, and have decided to enjoy it.
                float lean = two ? .55f + .45f * go : 0, fun = two ? go * .9f + rage : rage * .5f;
                float off = a.dead > 0 ? seg(dead, 66 + Math.floorMod(c * 7 + i * 5, 11) * 3, 74 + Math.floorMod(c * 7 + i * 5, 11) * 3) : 0;
                if (a.dead > 0) lean = mix(lean, 0, gone);
                pax[c][i].move(0, .3f * sin(t * .07f + own) - 3 * off, -4.2f * lean);
                pax[c][i].turn(.06f * sin(t * .05f + own) + .2f * lean, side * .35f * go, .05f * sin(t * .061f + own) + .14f * shake * sin(t * 1.7f + own));
                pax[c][i].size(i > (c == 0 ? 3 : 5) ? .86f * (1 - .9f * off) : 1 - .9f * off);
                pax[c][i].show = off < .98f;
                nod[c][i].turn(.10f * sin(t * .083f + own * 2), .45f * sin(t * .031f + own) * (1 - fun), .12f * sin(t * .047f + own));
                wave[c][i].show = fun > .1f || off > 0;
                wave[c][i].turn(.25f * sin(t * .9f + own) * fun, 0, .2f * sin(t * .7f + own * 2) * fun).size(1, Math.max(.05f, Math.max(fun, off)), 1);
            }
        }
        tail.turn(.25f * sin(t * .3f), .5f * sin(t * .23f), 0);
    }

    /** The end with the face. */
    private void front(EntityRiftMob e, TramProps.Service s, Anim a, float t, boolean two, float wind, float snap, float glare, float rage, float crouch, float gone, float dead, float change, double ex, double ez, double yaw) {
        if (!seen[0]) return;
        float go = s.speed[0], since = now(s);
        float open = Math.max(Math.max(wind * .95f, rage), go * (.35f + .25f * sin(t * .9f))) + .08f + .06f * sin(t * .07f);
        if (snap > 0) open = mix(open, 0, seg(since, -2, 0)) + .25f * ease(seg(since, 3, 8)) * snap;
        open = mix(open, .36f + .05f * sin(t * .9f) * (1 - seg(dead, 60, 90)), gone);
        jaw.turn(.80f * clamp(open, 0, 1.1f), 0, .03f * sin(t * .9f) * go);
        for (int i = 0; i < 4; i++) strap[i].turn(.3f * sin(t * .13f + i) + .5f * go * sin(t * .8f + i), 0, .25f * sin(t * .11f + i * 2));

        // The lamp is most of its expression: half shut when it is only waiting, wide when it has seen somebody.
        float wide = mix(.66f, 1, Math.max(Math.max(go, glare), Math.max(rage, wind)));
        if (two) wide = Math.max(wide, .84f);
        wide *= 1 - blink(t, 83, e.getEntityId() & 7) * (1 - glare);
        wide = mix(wide * (1 - .7f * crouch), .16f * (1 - seg(dead, 70, 92)), gone);
        lidU.move(0, -6.8f * wide, 2.2f * wide).turn(-.35f * wide, 0, two ? .10f : 0);
        lidD.move(0, 5.4f * wide, 1.8f * wide).turn(.35f * wide, 0, 0);
        boolean flick = change >= 0 && change < 40 && ((int) (change * .9f) * 5 % 7) < 3 || a.dead > 0 && (dead > 88 || dead > 20 && ((int) (dead * .6f) * 5 % 7) < 2);
        cross.show = two && !flick;
        calm.show = !two && !flick;
        unlit.show = flick;
        lamp.size(1 + .18f * glare + .04f * sin(t * .2f), 1 + .18f * glare + .04f * sin(t * .2f), 1 + .3f * glare);

        int says = a.dead > 0 && dead > 40 ? 4 : e.arriving > 0 ? 0 : glare > .1f || wind > .1f || snap > .1f ? 3 : two ? ((int) (t / 46)) % 2 == 0 ? 2 : 0 : go > .5f ? 0 : ((int) (t / 70)) % 3 == 2 ? 0 : 1;
        for (int i = 0; i < sign.length; i++) sign[i].show = i == says && !(flick && a.dead <= 0) && (a.dead <= 0 || dead < 104 && ((int) dead % 13) != 3);

        EntityPlayer p = e.worldObj.getClosestPlayerToEntity(e, 40);
        double by = p == null ? 0 : Math.atan2(-(p.posX - at[0][0]), p.posZ - at[0][2]) - at[0][3];
        float to = clamp((float) Math.atan2(Math.sin(by), Math.cos(by)), -1.1f, 1.1f) * (1 - gone);
        for (int i = 0; i < 2; i++) {
            float side = i == 0 ? -1 : 1;
            // Laid back like ears when it runs.
            horn[i].turn(.10f * sin(t * .09f + i * 2) - .35f * rage + .25f * go + .7f * gone, side * (.45f * go - .15f * wind) + .2f * to, side * (.08f * sin(t * .07f + i) + .3f * gone));
            look[i].move(-1.1f * to, .8f * sin(t * .037f + i), 0);
            if (blink(t, 61, 3 + i) > .5f || a.dead > 0 && dead > 60) look[i].size(1, .12f, 1);
        }
        driver.turn(.05f * sin(t * .1f) - .15f * go + .5f * gone, .5f * to, .06f * sin(t * .3f) * go);
        // Folded flat along the roof to run, and up against nothing when it stops. There has not been a wire for years.
        float up = (1 - go) * (1 - gone);
        poleA.turn(mix(1.42f, .55f + .05f * sin(t * .08f), up), 0, .03f * sin(t * .4f));
        poleB.turn(mix(-2.75f, -1.05f - .08f * sin(t * .08f + 1), up), 0, 0);
        bow.turn(mix(1.3f, .5f, up), 0, .06f * sin(t * .5f));
        spark.show = a.dead <= 0 && ((int) (t * .8f) * 7 % 5) < 2;
        spark.size(.7f + .6f * Math.abs(sin(t * 2.1f)));
    }

    private static float now(TramProps.Service s) {
        return ClientState.now() - s.bite;
    }

    /** Both of these are in the pose already, which goes by the same clock. */
    @Override
    void arrive(EntityRiftMob e, Anim a, float t) {}

    @Override
    void die(EntityRiftMob e, Anim a, float t) {}
}
