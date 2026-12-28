package com.riftfall.client.weapon;

import com.riftfall.client.Draw;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.World;

import java.util.Random;

/** What the six workers leave standing about when they use a skill: things off the street, built out of blocks. See docs/SKILLS.md. */
final class SkillFx {
    private static final int GLASS = 0x7FB49A, COPPER = 0x9A5A34, SIGNAL = 0xC8402E, WHITE = 0xE9E1D2, BARK = 0x5A4632, DARK = 0x23282A, HONEY = 0xE8A030, COMB = 0xC47A1E, TEAL = 0x2E6F72, YELLOW = 0xE8C23A, GAUZE = 0xE9E1D2;

    // The corner everything is measured from, and which way is across, up and ahead from it.
    private static double ox, oy, oz, rx, ry, rz, ux, uy, uz, fx, fy, fz;
    private static float lit, alpha = 1;

    private SkillFx() {}

    /** Turned to a yaw, then tipped forwards by pitch and over sideways by roll. */
    private static void frame(double x, double y, double z, double yaw, double pitch, double roll) {
        double a = Math.toRadians(yaw), p = Math.toRadians(pitch), q = Math.toRadians(roll), ca = Math.cos(a), sa = Math.sin(a), cp = Math.cos(p), sp = Math.sin(p), cq = Math.cos(q), sq = Math.sin(q);
        ox = x;
        oy = y;
        oz = z;
        double upx = -sa * sp, upy = cp, upz = ca * sp, rtx = -ca, rtz = -sa;
        fx = -sa * cp;
        fy = -sp;
        fz = ca * cp;
        rx = rtx * cq + upx * sq;
        ry = upy * sq;
        rz = rtz * cq + upz * sq;
        ux = upx * cq - rtx * sq;
        uy = upy * cq;
        uz = upz * cq - rtz * sq;
    }

    private static void put(double r, double u, double f, double s, double t) {
        WeaponFx.tex(ox + rx * r + ux * u + fx * f, oy + ry * r + uy * u + fy * f, oz + rz * r + uz * u + fz * f, s / 4, t / 4, alpha);
    }

    /** One side, with the grain laid on it at sixteen to the block. The last corner is across from the second. */
    private static void quad(double r0, double u0, double f0, double r1, double u1, double f1, double r2, double u2, double f2, double r3, double u3, double f3) {
        double w = Math.abs(r3 - r0) + Math.abs(u3 - u0) + Math.abs(f3 - f0), h = Math.abs(r1 - r0) + Math.abs(u1 - u0) + Math.abs(f1 - f0), s = Math.floor((r0 * 5 + u0 * 3 + f0 * 7) * 16) / 16, t = Math.floor((r0 * 2 + u0 * 9 + f0 * 5) * 16) / 16;
        put(r0, u0, f0, s, t);
        put(r1, u1, f1, s, t + h);
        put(r2, u2, f2, s + w, t + h);
        put(r3, u3, f3, s + w, t);
    }

    /** A block in the current frame: across, up and ahead, from one corner to the other. */
    private static void block(double r0, double u0, double f0, double r1, double u1, double f1, int c, float l) {
        WeaponFx.color(Draw.mix(0, c, l));
        quad(r0, u1, f0, r0, u1, f1, r1, u1, f1, r1, u1, f0);
        WeaponFx.color(Draw.mix(0, c, l * .86f));
        quad(r0, u0, f0, r1, u0, f0, r1, u1, f0, r0, u1, f0);
        quad(r0, u0, f1, r0, u1, f1, r1, u1, f1, r1, u0, f1);
        WeaponFx.color(Draw.mix(0, c, l * .66f));
        quad(r0, u0, f0, r0, u1, f0, r0, u1, f1, r0, u0, f1);
        quad(r1, u0, f0, r1, u0, f1, r1, u1, f1, r1, u1, f0);
    }

    private static void block(double r0, double u0, double f0, double r1, double u1, double f1, int c) {
        block(r0, u0, f0, r1, u1, f1, c, lit);
    }

    /** For whoever is standing inside one, it is only there for a blink and never thick. */
    private static boolean mine(WeaponFx.Show s) {
        Minecraft mc = Minecraft.getMinecraft();
        return mc.gameSettings.thirdPersonView == 0 && mc.thePlayer != null && mc.thePlayer.getDistanceSq(s.x, s.y, s.z) < 2.6;
    }

    private static float clamp(double v) {
        return (float) Math.max(0, Math.min(1, v));
    }

    // ---- solid

    static void solid(World w, WeaponFx.Show s, float now) {
        float age = now - s.start, end = clamp((s.ticks - age) / 6);
        lit = Math.max(.6f, WeaponFx.light(w, s.x, s.y + 1, s.z));
        alpha = 1;
        switch (s.kind) {
            case TRAM: tram(s, age, end); break;
            case BELL: doors(s, age, end); break;
            case BUFFER: buffer(s, age, end); break;
            case ROOTS: roots(s, age, end); break;
            case AURA: shoots(s, age, end); break;
            case CURTAIN: curtain(s, age, end); break;
            case LIME: if (age > 3) sign(s, age - 3, end); break;
            case RAIN: rain(w, s, age); break;
            case WREATH: cuts(s, age, end); break;
            case CHANDELIER: hive(s, age); break;
            case POST: socket(s, age, end); break;
            case STORM: wires(s, now, end); break;
            case THREAD: if (s.b > 0) gauze(s, age, end); break;
            default:
        }
        alpha = 1;
    }

    /** The front of a tram with nothing behind it. The driver's window is at eye height, so the one pushing it can see out. */
    private static void tram(WeaponFx.Show s, float age, float end) {
        frame(s.x, s.y + .12, s.z, s.yaw, 0, 0);
        double h = s.a / 2, d = 1.9;
        alpha = .92f * clamp(age / 2) * end;
        lit = .95f;
        block(-h, .25, d, h, 1, d + .14, 0x35506E);
        block(-h, .72, d + .14, h, .84, d + .17, SIGNAL);
        block(-h, 1, d, -h + .14, 2.35, d + .14, COPPER);
        block(h - .14, 1, d, h, 2.35, d + .14, COPPER);
        block(-h, 2.2, d - .04, h, 2.5, d + .2, 0x2A4059);
        block(-.5, 2.26, d + .2, .5, 2.44, d + .23, 0xFFD27A, 1);
        block(-h - .06, .02, d, h + .06, .25, d + .24, DARK);
        block(-.2, .4, d + .14, .2, .68, d + .26, 0xFFF3CC, 1);
        // What has grown over the wing of it.
        for (int i = 0; i < 5; i++) block(h - .3 + i * .05, .95 + i * .2, d + .14, h - .12 + i * .05, 1.1 + i * .2, d + .2, i % 2 == 0 ? 0x4E7A3A : 0x3A5E30);
        alpha *= .16f;
        block(-h + .14, 1, d + .04, h - .14, 2.2, d + .06, GLASS, 1);
    }

    /** Two pairs, one before and one behind, folding shut. */
    private static void doors(WeaponFx.Show s, float age, float end) {
        boolean in = mine(s);
        float shut = clamp(age / 4);
        shut *= shut;
        double r = s.a, h = s.b * .92;
        if (in) end = Math.min(end, clamp((13 - age) / 5)) * .6f;
        if (end <= 0) return;
        for (int side = 0; side < 2; side++) {
            for (int half = -1; half <= 1; half += 2) {
                for (int leaf = 0; leaf < 2; leaf++) {
                    // Folded flat against the post when open, straight across when shut.
                    double fold = (1 - shut) * 80 * (leaf == 0 ? 1 : -1), wide = r / 2, c = Math.cos(Math.toRadians(fold)), from = r - (leaf == 0 ? 0 : wide * c);
                    frame(s.x, s.y + .03, s.z, side * 180, 0, 0);
                    double cx = half * from, cz = r + (leaf == 0 ? 0 : wide * Math.sin(Math.toRadians(80 * (1 - shut))));
                    double x = s.x + rx * cx + fx * cz, z = s.z + rz * cx + fz * cz;
                    frame(x, s.y + .03, z, side * 180 + half * fold, 0, 0);
                    double a = half > 0 ? -wide : 0, b = half > 0 ? 0 : wide;
                    alpha = end;
                    block(a, 0, -.05, a + .09, h, .05, COPPER);
                    block(b - .09, 0, -.05, b, h, .05, COPPER);
                    block(a, 0, -.05, b, .3, .05, 0x35506E);
                    block(a, h - .12, -.05, b, h, .05, COPPER);
                    block(a, h * .5, -.05, b, h * .5 + .08, .05, COPPER);
                    alpha = end * (in ? .16f : .42f);
                    block(a + .09, .3, -.02, b - .09, h - .12, .02, GLASS, Math.max(lit, .7f));
                }
            }
            frame(s.x, s.y + .03, s.z, side * 180, 0, 0);
            alpha = end;
            block(-r - .05, h, r - .1, r + .05, h + .2, r + .1, 0x35506E);
            block(-.16, h + .03, r + .1, .16, h + .17, r + .15, shut >= 1 ? 0xFF4A34 : 0x5FE08A, 1);
        }
    }

    /** The stop at the end of the track, and the track not quite stopping. */
    private static void buffer(WeaponFx.Show s, float age, float end) {
        // Whoever brought it down is standing right behind it, so for them it goes under again early.
        if (mine(s)) end = Math.min(end, clamp((24 - age) / 8));
        double y = s.y - 1.7 * (1 - end), fall = Math.max(0, 2 - age) * 1.6;
        Random r = new Random(s.seed);
        for (int i = 0; i < 9; i++) {
            double grow = clamp((age - .5) / 4), ang = s.yaw + 20 + i * 40 + r.nextInt(16) - 8, len = s.a * (.7 + r.nextDouble() * .5) * grow, lift = 18 + r.nextInt(30);
            if (grow <= 0) continue;
            for (int k = -1; k <= 1; k += 2) {
                frame(s.x, y + .06, s.z, ang, -4, 0);
                block(k * .28 - .05, 0, .8, k * .28 + .05, .12, len, 0x8C9490);
                block(k * .28 - .05, .12, .8, k * .28 + .05, .14, len, 0xC6CCC6);
                // The ends have been driven back on themselves.
                double ex = ox + fx * len + rx * k * .28, ey = oy + fy * len, ez = oz + fz * len + rz * k * .28;
                frame(ex, ey, ez, ang + k * 9, -lift * grow, 0);
                block(-.05, 0, 0, .05, .12, len * .5, 0x8C9490);
            }
            frame(s.x, y + .02, s.z, ang, -4, 0);
            for (int k = 0; k < 3; k++) if (len > 1.4 + k) block(-.5, 0, 1.2 + k, .5, .08, 1.45 + k, BARK);
        }
        frame(s.x, y + fall, s.z, s.yaw, 0, 0);
        for (int k = -1; k <= 1; k += 2) {
            block(k * 1.05 - .14, 0, 1.55, k * 1.05 + .14, 1.4, 1.85, BARK);
            block(k * 1.05 - .1, 0, 1.0, k * 1.05 + .1, .9, 1.55, 0x4A3A2A);
            block(k * .8 - .22, .74, 1.95, k * .8 + .22, 1.18, 2.3, DARK);
            block(k * .8 - .27, .69, 2.3, k * .8 + .27, 1.23, 2.4, 0x9AA29C);
        }
        block(-1.6, .7, 1.7, 1.6, 1.25, 1.96, SIGNAL);
        block(-.35, .7, 1.69, .35, 1.25, 1.97, WHITE);
        block(-1.52, 1.25, 1.72, -1.24, 1.5, 1.94, 0xFF5A3C, 1);
    }

    private static void roots(WeaponFx.Show s, float age, float end) {
        Random r = new Random(s.seed);
        // Never up through the middle of somebody's view.
        float up = clamp(age / 2.5) * end * (.25f + .75f * clamp((WeaponFx.away(s.x, s.y + 1, s.z) - 1.2) / 2.2));
        // Slabs first, tipped up on either side.
        for (int k = -1; k <= 1; k += 2) {
            frame(s.x, s.y, s.z, s.yaw + 90 * k + r.nextInt(30) - 15, 0, 0);
            double x = s.x + fx * s.a * .7, z = s.z + fz * s.a * .7;
            frame(x, s.y - .12, z, s.yaw + 90 * k + r.nextInt(40) - 20, -(24 + r.nextInt(22)) * up, r.nextInt(20) - 10);
            block(-.45, 0, -.35, .45, .16, .5, s.color == 0 ? 0x6A716B : s.color);
        }
        for (int i = 0; i < 3; i++) {
            double yaw = s.yaw + i * 120 + r.nextInt(50), tilt = 62 + r.nextInt(16), x = s.x + (r.nextDouble() - .5) * s.a * .8, y = s.y - .15, z = s.z + (r.nextDouble() - .5) * s.a * .8, len = s.b / 3.2 * (.8 + r.nextDouble() * .5) * up, half = .19 - i * .025;
            for (int k = 0; k < 5; k++) {
                frame(x, y, z, yaw + k * 9, -tilt, 0);
                block(-half, -half, 0, half, half, len + .04, k % 2 == 0 ? BARK : 0x6B543C);
                // Sap, where the bark has split.
                block(-half * .35, half, len * .2, half * .35, half + .02, len * .8, 0xE0503C, Math.max(lit, .9f));
                x += fx * len;
                y += fy * len;
                z += fz * len;
                tilt -= 34;
                half *= .78;
            }
        }
    }

    /** New growth out of the back and shoulders, held up for as long as it lasts. */
    private static void shoots(WeaponFx.Show s, float age, float end) {
        double yaw = s.yaw;
        net.minecraft.entity.Entity e = s.entity < 0 ? null : Minecraft.getMinecraft().theWorld.getEntityByID(s.entity);
        if (e instanceof net.minecraft.entity.EntityLivingBase) yaw = ((net.minecraft.entity.EntityLivingBase) e).renderYawOffset;
        if (mine(s)) return;
        float up = Math.min(clamp(age / 5), end);
        up *= 1 + .06f * Pose.sin(age * .25f);
        for (int i = 0; i < 5; i++) {
            double side = (i - 2) * .2;
            frame(s.x, s.y + 1.36, s.z, yaw, 0, 0);
            double x = s.x + rx * side - fx * .18, y = s.y + 1.36, z = s.z + rz * side - fz * .18, tilt = 118 + (i % 2) * 14, len = (.42 - Math.abs(i - 2) * .06) * up;
            for (int k = 0; k < 3; k++) {
                frame(x, y, z, yaw + (i - 2) * 24, -tilt, 0);
                double h = .055 - k * .013;
                block(-h, -h, 0, h, h, len, k == 2 ? 0x7DAA4A : BARK);
                if (k > 0) {
                    block(h, -.02, len * .3, h + .16 * up, .02, len * .65, 0x5E9440);
                    block(-h - .16 * up, -.02, len * .6, -h, .02, len * .95, 0x76AC4C);
                }
                x += fx * len;
                y += fy * len;
                z += fz * len;
                tilt -= 22;
            }
            block(-.05, -.05, 0, .05, .05, .1, 0xE0503C, 1);
        }
    }

    private static void curtain(WeaponFx.Show s, float age, float end) {
        boolean in = mine(s);
        double r = s.a, top = 2.35, round = clamp(age / 5), drop = clamp((s.ticks - age) / 5);
        alpha = in ? .16f * clamp((12 - age) / 5) : 1;
        if (alpha <= 0) return;
        int n = 26;
        for (int i = 0; i < n; i++) {
            double a0 = i * 360.0 / n, a1 = (i + 1) * 360.0 / n, q0 = r + (i % 2 == 0 ? .1 : -.1), q1 = r + (i % 2 == 0 ? -.1 : .1);
            double x0 = s.x + Math.cos(Math.toRadians(a0)) * r, z0 = s.z + Math.sin(Math.toRadians(a0)) * r;
            // The rail stays a moment longer than the cloth.
            frame(x0, s.y + top, z0, a0 + 180 / n, 0, 0);
            block(-.03, 0, -.02, .03, .06, r * 6.3 / n, 0x9AA29C);
            if ((double) i / n > round) continue;
            double c0 = Math.cos(Math.toRadians(a0)) * q0, n0 = Math.sin(Math.toRadians(a0)) * q0, c1 = Math.cos(Math.toRadians(a1)) * q1, n1 = Math.sin(Math.toRadians(a1)) * q1, hi = s.y + .04 + (top - .04) * drop, lo = s.y + .04;
            // A darker hem, and a darker band across the top where the hooks are.
            double g = i * .37 % 1, wide = r * 6.3 / n / 4;
            for (int k = 0; k < 3; k++) {
                double y0 = k == 0 ? lo : k == 1 ? lo + .14 * drop : hi - .1 * drop, y1 = k == 0 ? lo + .14 * drop : k == 1 ? hi - .1 * drop : hi;
                WeaponFx.color(Draw.mix(0, Draw.mix(k == 1 ? 0x7E9E90 : 0x4E6A5E, 0x35453F, i % 2 * .45f), lit));
                WeaponFx.tex(s.x + c0, y0, s.z + n0, g, y0 / 4 % 1, alpha);
                WeaponFx.tex(s.x + c1, y0, s.z + n1, g + wide, y0 / 4 % 1, alpha);
                WeaponFx.tex(s.x + c1, y1, s.z + n1, g + wide, y0 / 4 % 1 + (y1 - y0) / 4, alpha);
                WeaponFx.tex(s.x + c0, y1, s.z + n0, g, y0 / 4 % 1 + (y1 - y0) / 4, alpha);
            }
        }
    }

    /** Small, folding, yellow. */
    private static void sign(WeaponFx.Show s, float age, float end) {
        double pop = clamp(age / 2) * end, yaw = (s.seed & 255) * 1.4;
        for (int k = 0; k < 2; k++) {
            frame(s.x, s.y + .9 * pop, s.z, yaw + k * 180, 0, 0);
            double top = oy;
            frame(s.x, top, s.z, yaw + k * 180, -20, 0);
            block(-.26, -.92 * pop, -.03, .26, 0, .02, YELLOW, Math.max(lit, .6f));
            block(-.05, -.42 * pop, -.05, .05, -.16 * pop, -.03, DARK);
            block(-.05, -.6 * pop, -.05, .05, -.5 * pop, -.03, DARK);
            block(-.2, -.78 * pop, -.05, .2, -.7 * pop, -.03, DARK);
        }
    }

    /** Sheets of glass and the odd arrow. Each is announced by its own shadow, see floor below. */
    private static void rain(World w, WeaponFx.Show s, float age) {
        Random r = new Random(s.seed);
        int n = s.ticks * 2;
        for (int i = 0; i < n; i++) {
            double a = r.nextDouble() * 6.283, d = Math.sqrt(r.nextDouble()) * s.a, x = s.x + Math.cos(a) * d, z = s.z + Math.sin(a) * d, spin = r.nextDouble() * 360, lean = r.nextDouble() * 24 - 12;
            float t = age - i * .5f;
            if (t < -7 || t > 22) continue;
            double y = s.y + (t < 0 ? -t * 1.5 : 0);
            if (i % 3 == 0) {
                if (t < 0) {
                    frame(x, y + .5, z, spin, 20 + t * 22, t * 15);
                    alpha = .75f;
                    block(-.42, -.5, -.03, .42, .5, .03, 0xBFE4E0, Math.max(lit, .8f));
                    alpha = 1;
                    block(-.46, .44, -.04, .46, .52, .04, WHITE);
                    block(-.46, -.52, -.04, .46, -.44, .04, WHITE);
                } else {
                    // What is left of it.
                    float f = t > 14 ? (22 - t) / 8 : 1;
                    alpha = .8f;
                    for (int k = 0; k < 3; k++) {
                        frame(x + (k - 1) * .22, y - .04, z + (k % 2) * .2, spin + k * 130, 24, lean * 2);
                        block(-.1 + k * .03, 0, -.02, .1, (.5 - k * .13) * f, .02, 0xBFE4E0, Math.max(lit, .8f));
                    }
                    alpha = 1;
                }
                continue;
            }
            float f = t > 16 ? (22 - t) / 6 : 1;
            frame(x, y - .1, z, spin, 0, lean);
            block(-.03, 0, -.03, .03, 1.1 * f, .03, 0xB9A98A);
            block(-.13, .78 * f, -.02, .13, 1.08 * f, .02, SIGNAL);
            block(-.02, .78 * f, -.13, .02, 1.08 * f, .13, WHITE);
        }
        alpha = 1;
    }

    /** Five cuts across the one circle, opened one after another and closed again behind the knife. */
    private static void cuts(WeaponFx.Show s, float age, float end) {
        for (int i = 0; i < 5; i++) {
            float open = clamp((age - i * 4) / 3), sew = clamp((age - i * 4 - 8) / 8);
            if (open <= 0) continue;
            frame(s.x, s.y + .028 + i * .002, s.z, 36 * i + 7, 0, 0);
            double len = s.a * .96, to = -len + 2 * len * open, wide = .11 * (1 - .6 * sew) * end;
            alpha = end;
            // In steps, wide in the middle and narrow at the ends.
            for (int k = 0; k < 12; k++) {
                double f0 = -len + k * len / 6, f1 = Math.min(to, f0 + len / 6), h = wide * (k == 0 || k == 11 ? .35 : k == 1 || k == 10 ? .7 : 1);
                if (f1 <= f0) break;
                WeaponFx.color(0x3A0A0F);
                quad(-h - .05, 0, f0, h + .05, 0, f0, h + .05, 0, f1, -h - .05, 0, f1);
                WeaponFx.color(k % 3 == 1 ? 0xB01E2A : 0xC8262F);
                quad(-h, .004, f0, h, .004, f0, h, .004, f1, -h, .004, f1);
            }
            int n = (int) (len * 1.6);
            for (int k = -n; k <= n; k++) {
                if ((double) (k + n) / (2 * n) > sew) break;
                double f = k * len / (n + .6), slant = (k & 1) == 0 ? .05 : -.05;
                block(-.26, 0, f - .035 + slant, .26, .05, f + .035 + slant, 0xE6DEC8);
            }
        }
    }

    private static final int[] BOARDS = {0xD9CFB4, 0xC9BE9E, 0xE2D9C0};

    static double drop(WeaponFx.Show s, float age) {
        float f = Math.min(1, age / s.ticks);
        return 13 * (1 - f * f) + .2;
    }

    private static void hive(WeaponFx.Show s, float age) {
        if (age < s.ticks) {
            double h = drop(s, age);
            float l = Math.max(lit, .8f);
            frame(s.x, s.y + h, s.z, s.seed & 255, 7 * Pose.sin(age * .3f), 6 * Pose.sin(age * .23f));
            block(-1.25, -.16, -1.25, 1.25, 0, 1.25, BARK, l);
            for (int i = 0; i < 3; i++) {
                double y = i * .82, w = 1.08 - i * .04;
                block(-w, y, -w, w, y + .74, w, BOARDS[i], l);
                block(-w + .05, y + .74, -w + .05, w - .05, y + .82, w - .05, COMB, 1);
                // Comb that has pushed its way out through the joins.
                for (int k = 0; k < 4; k++) {
                    double a = (k * .5 - .9) * w;
                    block(a, y + .1 + (k + i) % 2 * .2, w, a + .3, y + .5, w + .16, k % 2 == 0 ? HONEY : 0xFFC95E, 1);
                    block(-w - .14, y + .15, a, -w, y + .55, a + .3, k % 2 == 0 ? 0xFFC95E : HONEY, 1);
                    block(w, y + .2, a, w + .12, y + .5, a + .26, HONEY, 1);
                }
            }
            block(-.3, .08, -1.12, .3, .2, -1.06, DARK, 1);
            block(-1.2, 2.46, -1.2, 1.2, 2.62, 1.2, 0x7E6A4A, l);
            return;
        }
        // Slabs of comb, on their edges in what ran out of them.
        float left = clamp((s.ticks + 60 - age) / 14), glow = .55f + .45f * clamp((s.ticks + 40 - age) / 40);
        Random r = new Random(s.seed);
        for (int i = 0; i < 11; i++) {
            double a = r.nextDouble() * 6.283, d = .4 + r.nextDouble() * s.a * .5, fly = clamp((age - s.ticks) / 4), w = .28 + r.nextDouble() * .34;
            frame(s.x + Math.cos(a) * d * fly, s.y - .1 - .5 * (1 - left), s.z + Math.sin(a) * d * fly, r.nextInt(360), 0, r.nextInt(50) - 25);
            block(-w, 0, -.09, w, w * 1.5, .09, COMB, glow);
            for (int k = 0; k < 4; k++) block(-w + .06 + (k % 2) * w, .1 + k / 2 * w * .7, -.12, -.06 + (k % 2) * w, w * .62 + k / 2 * w * .7, .12, k == i % 4 ? DARK : 0xFFC95E, k == i % 4 ? .8f : glow);
        }
        for (int i = 0; i < 4; i++) {
            double a = i * 1.57 + (s.seed & 7);
            frame(s.x + Math.cos(a) * 1.5, s.y - .05 - .3 * (1 - left), s.z + Math.sin(a) * 1.5, r.nextInt(360), 62, r.nextInt(30));
            block(-.9, 0, -.06, .9, .5, .06, BOARDS[i % 3]);
        }
    }

    private static void socket(WeaponFx.Show s, float age, float end) {
        double up = Math.min(clamp(age / 4), end);
        up = up * (1.7 - .7 * up);
        float yaw = (s.seed & 255) * 1.4f;
        for (int i = 0; i < 4; i++) {
            frame(s.x, s.y, s.z, yaw + 45 + i * 90, 16, 0);
            block(-.13, 0, .2, .13, .3 * up, .55 + .1 * (i % 2), BARK);
            block(-.09, -.02, .5, .09, .2 * up, 1.05 + .2 * (i % 2), 0x6B543C);
        }
        frame(s.x, s.y + .1 * up, s.z, yaw, 0, 0);
        block(-.36, 0, -.3, .36, 1.02 * up, .3, TEAL);
        block(-.42, 1.02 * up, -.36, .42, 1.14 * up, .36, 0x255A5C);
        block(-.1, 1.14 * up, -.1, .1, 1.3 * up, .1, 0x9BF08A, 1);
        for (int k = 0; k < 2; k++) {
            frame(s.x, s.y + .1 * up, s.z, yaw + k * 180, 0, 0);
            block(-.26, .42 * up, .3, .26, .92 * up, .34, 0xDDE0D4);
            block(-.15, .6 * up, .34, -.05, .76 * up, .36, DARK);
            block(.05, .6 * up, .34, .15, .76 * up, .36, DARK);
            block(-.05, .48 * up, .34, .05, .54 * up, .36, 0xE9E05B, 1);
            block(-.3, .06, .3, .3, .3 * up, .33, 0x1F4C4E);
        }
    }

    private static void wires(WeaponFx.Show s, float now, float end) {
        double yaw = 0;
        net.minecraft.entity.Entity e = s.entity < 0 ? null : Minecraft.getMinecraft().theWorld.getEntityByID(s.entity);
        if (e instanceof net.minecraft.entity.EntityLivingBase) yaw = ((net.minecraft.entity.EntityLivingBase) e).renderYawOffset;
        for (int i = 0; i < 4; i++) {
            double[] p = wire(s, now, yaw, i, 0), q = new double[3];
            for (int k = 1; k <= 9; k++) {
                boolean face = k < 4 && mine(s);
                double[] n = wire(s, now, yaw, i, k / 9.0);
                System.arraycopy(n, 0, q, 0, 3);
                alpha = end * (k > 6 ? (9.6f - k) / 3.6f : 1);
                if (!face) strand(p, q, .035, 0x1C2022);
                p = n;
            }
        }
        alpha = 1;
    }

    /** A point on one of the four wires, 0 at the shoulder and 1 where it is lost. */
    private static double[] wire(WeaponFx.Show s, float now, double yaw, int i, double u) {
        double a = Math.toRadians(yaw + (i < 2 ? 90 : -90) + (i % 2 == 0 ? 28 : -28)), out = .3 + 4.2 * u, sag = -1.5 * Math.sin(u * Math.PI) + .08 * Math.sin(now * .3 + i * 2 + u * 5);
        return new double[]{s.x - Math.sin(a) * out, s.y + 1.45 + 4.2 * u + sag, s.z + Math.cos(a) * out};
    }

    private static void strand(double[] p, double[] q, double half, int c) {
        for (int k = 0; k < 2; k++) {
            double h = k == 0 ? half : 0, v = k == 0 ? 0 : half;
            WeaponFx.color(Draw.mix(0, c, .6f + .4f * k));
            WeaponFx.at(p[0] - h, p[1] - v, p[2] - h, alpha);
            WeaponFx.at(p[0] + h, p[1] + v, p[2] + h, alpha);
            WeaponFx.at(q[0] + h, q[1] + v, q[2] + h, alpha);
            WeaponFx.at(q[0] - h, q[1] - v, q[2] - h, alpha);
        }
    }

    /** A strip of cloth pulled straight through from one end to the other. */
    private static void gauze(WeaponFx.Show s, float age, float end) {
        double dx = s.bx - s.x, dy = s.by - s.y, dz = s.bz - s.z, len = Math.max(.1, Math.sqrt(dx * dx + dz * dz)), sx = -dz / len, sz = dx / len;
        float from = clamp((age - 3) / 5), to = clamp(age / 3);
        int n = Math.max(4, Math.min(24, (int) (len * 2)));
        for (int i = 0; i < n; i++) {
            double u0 = (double) i / n, u1 = (i + 1.0) / n;
            if (u1 < from || u0 > to) continue;
            for (int k = -1; k <= 1; k++) {
                double w0 = .16 * Math.sin(u0 * 14 + age * .8 + k), w1 = .16 * Math.sin(u1 * 14 + age * .8 + k), y = k * s.a * 2.4;
                WeaponFx.color(Draw.mix(0, k == 0 ? 0xFFFFFF : GAUZE, Math.max(lit, .55f) * (w1 > w0 ? 1 : .78f)));
                WeaponFx.at(s.x + dx * u0 + sx * w0, s.y + dy * u0 + y - s.a, s.z + dz * u0 + sz * w0, .9f);
                WeaponFx.at(s.x + dx * u1 + sx * w1, s.y + dy * u1 + y - s.a, s.z + dz * u1 + sz * w1, .9f);
                WeaponFx.at(s.x + dx * u1 + sx * w1, s.y + dy * u1 + y + s.a, s.z + dz * u1 + sz * w1, .9f);
                WeaponFx.at(s.x + dx * u0 + sx * w0, s.y + dy * u0 + y + s.a, s.z + dz * u0 + sz * w0, .9f);
            }
        }
    }

    // ---- light

    static void glow(WeaponFx.Show s, float now) {
        float age = now - s.start, end = clamp((s.ticks - age) / 8);
        alpha = 1;
        switch (s.kind) {
            case WIPE: {
                // Drawn left to right and left hanging, clean, with a hard edge above and below.
                float to = clamp(age / 3.5), left = clamp((s.ticks - age) / 9);
                int n = 18;
                for (int i = 0; i < n; i++) {
                    double u0 = (double) i / n, u1 = (i + 1.0) / n;
                    if (u0 > to) break;
                    double a0 = Math.toRadians(s.yaw - 58 + 116 * u0), a1 = Math.toRadians(s.yaw - 58 + 116 * u1), h0 = .5 * Math.sin(u0 * 3.14), h1 = .5 * Math.sin(u1 * 3.14);
                    for (int k = 0; k < 4; k++) {
                        double lo = k == 0 ? 0 : k == 1 ? .06 : k == 2 ? .52 : .58, hi = k == 0 ? .06 : k == 1 ? .52 : k == 2 ? .58 : .62, q = s.a;
                        if (k == 2) continue;
                        WeaponFx.color(k == 1 ? 0xA8D4D6 : 0xFFFFFF);
                        float al = (k == 1 ? .28f + ((i + (int) (s.seed & 3)) % 4 == 0 ? .2f : 0) : .85f) * left;
                        WeaponFx.at(s.x - Math.sin(a0) * q, s.y + h0 + lo, s.z + Math.cos(a0) * q, al);
                        WeaponFx.at(s.x - Math.sin(a1) * q, s.y + h1 + lo, s.z + Math.cos(a1) * q, al);
                        WeaponFx.at(s.x - Math.sin(a1) * q, s.y + h1 + hi, s.z + Math.cos(a1) * q, al);
                        WeaponFx.at(s.x - Math.sin(a0) * q, s.y + h0 + hi, s.z + Math.cos(a0) * q, al);
                    }
                }
                break;
            }
            case BEELINE:
                WeaponFx.color(0xFFC95E);
                for (int i = 0; i < 14; i++) {
                    double u0 = i / 14.0, u1 = u0 + .035;
                    WeaponFx.ribbon(s.x + (s.bx - s.x) * u0, s.y + (s.by - s.y) * u0, s.z + (s.bz - s.z) * u0, s.x + (s.bx - s.x) * u1, s.y + (s.by - s.y) * u1, s.z + (s.bz - s.z) * u1, s.a * .5, end * .8f);
                }
                break;
            case POST: {
                WeaponFx.ring(s, s.a - .25, s.a, .30f * Math.min(end, clamp(age / 6)), 0xB6E08A);
                World w = Minecraft.getMinecraft().theWorld;
                for (int i = 0; i < w.playerEntities.size(); i++) {
                    EntityPlayer p = w.playerEntities.get(i);
                    double dx = p.posX - s.x, dz = p.posZ - s.z;
                    if (dx * dx + dz * dz < s.a * s.a && Math.abs(p.posY - s.y) < 4) current(s.x, s.y + .05, s.z, p.posX, s.y + .05, p.posZ, now, i, .8f * end, 0xE9E05B);
                }
                break;
            }
            case STORM: {
                double yaw = 0;
                net.minecraft.entity.Entity e = s.entity < 0 ? null : Minecraft.getMinecraft().theWorld.getEntityByID(s.entity);
                if (e instanceof net.minecraft.entity.EntityLivingBase) yaw = ((net.minecraft.entity.EntityLivingBase) e).renderYawOffset;
                // Something running down each wire, and the sign everybody knows turning on the floor.
                for (int i = 0; i < 4; i++) {
                    double u = 1 - (now * .06 + i * .27) % 1;
                    double[] p = wire(s, now, yaw, i, u), q = wire(s, now, yaw, i, Math.min(1, u + .16));
                    WeaponFx.color(0xF6F0A0);
                    WeaponFx.ribbon(p[0], p[1], p[2], q[0], q[1], q[2], .09, end);
                }
                danger(s, now, end);
                break;
            }
            case PEAL: {
                float t = age / s.ticks;
                if (t >= 1) return;
                int n = s.b < 0 ? Math.min(6, 1 + (int) -s.b) : 9;
                double r = s.b < 0 ? .55 + s.a * .4 : s.a * (.5 + 1.1 * t);
                for (int i = 0; i < n; i++) {
                    double a = i * 6.283 / n + (s.seed & 63) + (s.b < 0 ? now * .5 : 0), y = s.y + (s.b < 0 ? .5 + (i * .37 + (s.seed & 7) * .1) % 1.1 : .9 + .5 * Math.sin(i * 2.3));
                    if (s.b < 0) current(s.x + Math.cos(a) * r, y, s.z + Math.sin(a) * r, s.x + Math.cos(a + 1) * r, y + .3, s.z + Math.sin(a + 1) * r, now, i, (1 - t) * .9f, s.color);
                    else current(s.x + Math.cos(a) * r * .3, y, s.z + Math.sin(a) * r * .3, s.x + Math.cos(a) * r, y + Math.sin(i * 1.7) * .5, s.z + Math.sin(a) * r, now, i, 1 - t, s.color);
                }
                break;
            }
            default:
        }
    }

    /** A crooked line that is somewhere else every other frame. */
    private static void current(double ax, double ay, double az, double bx, double by, double bz, float now, int seed, float a, int c) {
        double dx = bx - ax, dy = by - ay, dz = bz - az, len = Math.max(.1, Math.sqrt(dx * dx + dy * dy + dz * dz)), px = ax, py = ay, pz = az;
        int n = Math.max(3, Math.min(14, (int) (len * 3))), t = (int) (now * .8f) * 31 + seed * 131;
        WeaponFx.color(c);
        for (int i = 1; i <= n; i++) {
            double u = (double) i / n, j = i == n ? 0 : ((t + i * 47) * 1103515245 >>> 20 & 255) / 255.0 - .5, k = i == n ? 0 : ((t + i * 89) * 1103515245 >>> 20 & 255) / 255.0 - .5;
            double nx = ax + dx * u - dz / len * j * .4, ny = ay + dy * u + (Math.abs(dy) < .01 ? 0 : k * .3), nz = az + dz * u + dx / len * j * .4;
            WeaponFx.ribbon(px, py, pz, nx, ny, nz, .06, a);
            px = nx;
            py = ny;
            pz = nz;
        }
    }

    private static void danger(WeaponFx.Show s, float now, float end) {
        frame(s.x, s.y + .04, s.z, now * 2.4, 0, 0);
        alpha = .75f * end;
        WeaponFx.color(YELLOW);
        double r = 1.5, w = .2;
        for (int i = 0; i < 3; i++) {
            double a0 = i * 2.0944, a1 = a0 + 2.0944, c0 = Math.sin(a0), d0 = Math.cos(a0), c1 = Math.sin(a1), d1 = Math.cos(a1), q = r - w * 2;
            flat(c0 * r, d0 * r, c1 * r, d1 * r, c1 * q, d1 * q, c0 * q, d0 * q);
        }
        // The bolt in the middle of it.
        flat(-.06, .72, .14, .72, .02, .08, -.2, .08);
        flat(-.2, .16, .2, .16, .2, .04, -.2, .04);
        flat(0, .12, .2, .12, 0, -.52, -.06, -.5);
    }

    private static void flat(double... p) {
        for (int i = 0; i < 8; i += 2) WeaponFx.at(ox + rx * p[i] + fx * p[i + 1], oy, oz + rz * p[i] + fz * p[i + 1], alpha);
    }
}
