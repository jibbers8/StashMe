package com.hoard.game.client.roam;

import com.hoard.engine.cast.Motion;
import com.hoard.engine.cast.Role;
import com.hoard.engine.cast.wyrm.Lodger;
import com.hoard.engine.gl.Stage;
import com.hoard.game.client.Eyes;
import com.hoard.game.client.Noises;
import com.hoard.game.client.Passing;
import com.hoard.game.client.ui.Controls;
import com.hoard.game.client.ui.Glass;
import com.hoard.game.client.ui.Hold;
import com.hoard.game.world.HoardWorld;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/**
 * The mill of Underwick, out for a walk. One of it is drawn, and one, twenty times a second, is stood on; whoever is up there is carried
 * along in between the two, so that nothing shakes that ought to be holding still.
 */
public final class Mill implements Eyes.Prop {
    private static final String[] DACE = {
            "Lovely view. Different every morning. I put it down to the weather.",
            "Somebody keeps moving the town.",
            "You came up by the rope? I only hung it out for the milk.",
            "It's a good dry mill. Creaks a bit. They all do that.",
            "My father said, never build on a slope. So I didn't. It was flat when I built it."};
    /** What he has noticed since, each once, as soon as there is something to notice. */
    private static final String[][] SINCE = {
            {"freed.hawthorn", "It's gone green out there. I expect that's the damp."},
            {"freed.dirge", "Somebody's hung a lot of lamps up. Very high. I don't know who they think will light them."},
            {"dawn", "Sun's moved. I've lived here all my life and I've never seen it do that."}};
    private static final String ROUND = "You've been round the lot, then. I watched your lantern. I used to do that walk.";
    private static final String[] LOT = {"oak", "scarecrow", "door", "choir", "notches", "boat", "supper", "grave", "lanterns", "duel", "chalk", "table"};
    private static final Mill I = new Mill();
    private final boolean[] noticed = new boolean[SINCE.length];
    private final Minecraft mc = Minecraft.getMinecraft();
    private Role role;
    /** What we see, and what we stand on. */
    private Body shown, felt;
    private Body dace;
    private World world;
    /** The back of it before and after the last tick: where its middle is, and where right, up and ahead of that go to. */
    private double[] was, is;
    private double clock, before;
    private float last = -1, creak = 3, peep = 20, sails;
    /** Where we are on it, before and after; whether it carries us, and how long we have been in the air above it. */
    private double[] standsWas, stands;
    private int air = 99;
    private boolean told, keyWas, folding, watched;
    private float climb = -1;
    private int said;
    private double fold, steps;

    private Mill() {
    }

    private String line() {
        said++;
        // Somebody did see it. That is all there is for it, and nobody else says a word.
        if (!watched) {
            watched = true;
            for (String a : LOT) watched &= Passing.flag("aside." + a);
            if (watched) return ROUND;
        }
        for (int i = SINCE.length - 1; i >= 0; i--) if (!noticed[i] && Passing.flag(SINCE[i][0])) {
            noticed[i] = true;
            return SINCE[i][1];
        }
        return DACE[(said - 1) % DACE.length];
    }

    public static void register() {
        Eyes.PROPS.add(0, I);
        FMLCommonHandler.instance().bus().register(I);
        Hand.OTHERS.add(() -> I.dace);
    }

    private boolean ready() {
        if (mc.thePlayer == null || !HoardWorld.is(mc.theWorld) || com.hoard.game.Hoard.land() == null || Round.of() == null) {
            shown = null;
            return false;
        }
        if (shown == null || world != mc.theWorld) {
            world = mc.theWorld;
            if (role == null) role = new Lodger();
            shown = body();
            felt = body();
            felt.m.seed = shown.m.seed;
            dace = new Body("townsman 14", 0, 0, 0, 0);
            dace.held = true;
            dace.girth = 0;
            clock = before = world.getTotalWorldTime() / 20.0;
            put(felt, clock, 0);
            was = is = frame(felt);
            standsWas = stands = null;
            air = 99;
            climb = -1;
            last = -1;
            told = false;
        }
        return true;
    }

    private Body body() {
        Body b = new Body("lodger", role, 0, 0, 0, 0);
        b.held = true;
        b.girth = 0;
        b.m.seed = 77;
        b.m.time = 0;
        b.m.ground = (right, ahead) -> {
            double a = Math.toRadians(b.yaw), px = b.x - Math.sin(a) * ahead - Math.cos(a) * right, pz = b.z + Math.cos(a) * ahead - Math.sin(a) * right;
            return (float) MathHelper.clamp_double(com.hoard.rpg.Haunts.ground(com.hoard.game.Hoard.land(), (int) px, (int) pz) - b.y, -2, 2);
        };
        return b;
    }

    private void put(Body b, double seconds, float dt) {
        double[] a = Round.of().at(seconds);
        double step = a[5] - b.m.walked;
        float from = b.yaw;
        b.x = a[0];
        b.y = a[1];
        b.z = a[2];
        b.yaw = (float) a[3];
        b.m.walked = (float) a[5];
        b.m.extra = (float) a[4];
        b.frame(dt, mc.thePlayer);
        b.m.forward = b.speed = dt > 0 && step >= 0 && step < 1 ? (float) step / dt : 0;
        b.m.turning = dt > 0 ? MathHelper.wrapAngleTo180_float(b.yaw - from) / dt : 0;
        b.role.pose(b.pose, b.m);
        fold = a[4];
    }

    // ---- from it to the world and back

    /** Middle, right, up, ahead. */
    private static double[] frame(Body b) {
        double[] o = b.at(Lodger.BACK, 0, 0, 0), r = b.at(Lodger.BACK, 8, 0, 0), u = b.at(Lodger.BACK, 0, 8, 0), a = b.at(Lodger.BACK, 0, 0, -8);
        return new double[]{o[0], o[1], o[2], r[0] - o[0], r[1] - o[1], r[2] - o[2], u[0] - o[0], u[1] - o[1], u[2] - o[2], a[0] - o[0], a[1] - o[1], a[2] - o[2]};
    }

    private static double[] out(double[] f, double r, double u, double a) {
        return new double[]{f[0] + f[3] * r + f[6] * u + f[9] * a, f[1] + f[4] * r + f[7] * u + f[10] * a, f[2] + f[5] * r + f[8] * u + f[11] * a};
    }

    private static double[] in(double[] f, double x, double y, double z) {
        double dx = x - f[0], dy = y - f[1], dz = z - f[2];
        return new double[]{dx * f[3] + dy * f[4] + dz * f[5], dx * f[6] + dy * f[7] + dz * f[8], dx * f[9] + dy * f[10] + dz * f[11]};
    }

    // ---- standing on it. In its own space nothing about it ever moves, so there it is all plain boxes.

    private static double[][] boxes;

    private static double[][] boxes() {
        if (boxes != null) return boxes;
        float[] f = Lodger.FLOORS, w = Lodger.WALLS;
        double[][] b = new double[f.length / 5 + w.length / 6][];
        int n = 0;
        for (int i = 0; i < f.length; i += 5) b[n++] = new double[]{f[i], f[i + 4] - .3, f[i + 1], f[i + 2], f[i + 4], f[i + 3]};
        for (int i = 0; i < w.length; i += 6) b[n++] = new double[]{w[i], w[i + 1], w[i + 2], w[i + 3], w[i + 4], w[i + 5]};
        return boxes = b;
    }

    /** How far one gets along one of the three ways before something is there. */
    private static double slide(double[] at, int way, double far) {
        for (double[] b : boxes()) {
            boolean beside = false;
            for (int i = 0; i < 3 && !beside; i++) {
                double low = i == 1 ? at[1] : at[i] - .3, high = i == 1 ? at[1] + 1.8 : at[i] + .3;
                if (i != way && (high <= b[i] + 1e-6 || low >= b[i + 3] - 1e-6)) beside = true;
            }
            if (beside) continue;
            double low = way == 1 ? at[1] : at[way] - .3, high = way == 1 ? at[1] + 1.8 : at[way] + .3;
            if (far > 0 && high <= b[way] + 1e-6) far = Math.min(far, b[way] - high);
            else if (far < 0 && low >= b[way + 3] - 1e-6) far = Math.max(far, b[way + 3] - low);
        }
        return far;
    }

    /** From one place on it to another as far as walls and floors let us, a step up included. The fourth is 1 with a floor under us, 2 with a ceiling over us. */
    private static double[] move(double[] from, double[] to, boolean stood) {
        double[] at = from.clone();
        double dx = to[0] - from[0], dy = to[1] - from[1], dz = to[2] - from[2], down = slide(at, 1, dy);
        at[1] += down;
        boolean floor = dy < 0 && down > dy + 1e-7, roof = dy > 0 && down < dy - 1e-7;
        double[] low = at.clone();
        low[0] += slide(low, 0, dx);
        low[2] += slide(low, 2, dz);
        double most = Math.abs(low[0] - at[0]) + Math.abs(low[2] - at[2]);
        if ((stood || floor) && most < Math.abs(dx) + Math.abs(dz) - 1e-6) {
            double[] high = at.clone();
            high[1] += slide(high, 1, .6);
            high[0] += slide(high, 0, dx);
            high[2] += slide(high, 2, dz);
            high[1] += slide(high, 1, -.6);
            if (Math.abs(high[0] - at[0]) + Math.abs(high[2] - at[2]) > most + 1e-6) low = high;
        }
        return new double[]{low[0], low[1], low[2], floor ? 1 : roof ? 2 : 0};
    }

    @SubscribeEvent
    public void tick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END || mc.isGamePaused() || !ready()) return;
        EntityPlayerSP p = mc.thePlayer;
        before = clock;
        double real = world.getTotalWorldTime() / 20.0;
        clock = Math.abs(real - clock) > 3 ? real : clock + .05 + (real - clock - .05) * .02;
        was = is;
        put(felt, clock, .05f);
        felt.m.felt.clear();
        is = frame(felt);
        double far = Math.hypot(p.posX - is[0], p.posZ - is[2]);
        if (far > 40 || Math.abs(p.posY - is[1]) > 40 || Math.abs(clock - before) > 1) {
            stands = standsWas = null;
            air = 99;
            climb = -1;
            return;
        }
        if (climb >= 0) up(p);
        else carry(p);
        if (stands == null && climb < 0) aside(p, far);
        keys(p, far);
    }

    private void carry(EntityPlayerSP p) {
        double[] l = in(was, p.posX, p.posY, p.posZ), from = stands != null ? stands : in(was, p.lastTickPosX, p.lastTickPosY, p.lastTickPosZ);
        if (Math.abs(l[0]) > 7 || Math.abs(l[2]) > 7 || l[1] > 18 || l[1] < -3 || Math.abs(from[0] - l[0]) + Math.abs(from[1] - l[1]) + Math.abs(from[2] - l[2]) > 4) {
            off(p);
            return;
        }
        double[] r = move(from, l, stands != null && air == 0);
        boolean on = r[3] == 1, met = Math.abs(r[0] - l[0]) + Math.abs(r[1] - l[1]) + Math.abs(r[2] - l[2]) > 1e-6;
        // Jumping on it is still being on it; so it will be there when we come down.
        air = on ? 0 : air + 1;
        boolean riding = on || stands != null && air < 60 && !p.onGround;
        if (!riding && !met) {
            off(p);
            return;
        }
        double[] to = out(riding ? is : was, r[0], r[1], r[2]);
        p.setPosition(to[0], to[1], to[2]);
        if (r[3] == 2) p.motionY = Math.min(0, p.motionY);
        if (on) {
            p.onGround = true;
            p.motionY = 0;
            p.fallDistance = 0;
            if ((steps += Math.hypot(r[0] - from[0], r[2] - from[2])) > 2.1) {
                steps = 0;
                Noises.at(r[1] < 1 ? "step.grass" : "step.wood", to[0], to[1], to[2], .4f, 1);
            }
            if (world.getTotalWorldTime() % 5 == 0) Passing.ask("aboard", "");
        }
        if (!riding) {
            off(p);
            return;
        }
        float turn = MathHelper.wrapAngleTo180_float((float) Math.toDegrees(Math.atan2(-is[9], is[11]) - Math.atan2(-was[9], was[11])));
        p.rotationYaw += turn;
        p.renderYawOffset += turn;
        standsWas = from;
        stands = new double[]{r[0], r[1], r[2]};
        if (!Passing.flag("found.mill")) {
            Passing.ask("flag", "found.mill");
            Passing.cue("wonder");
        }
    }

    private void off(EntityPlayerSP p) {
        if (stands != null) Passing.ask("aboard", "");
        stands = standsWas = null;
        air = 99;
    }

    /** Up the rope that was hung out for the milk. */
    private void up(EntityPlayerSP p) {
        climb += .05f;
        double[] foot = felt.at(Lodger.BACK, 18, -30, 42), top = felt.at(Lodger.BACK, 18, 5, 31);
        double k = Math.min(1, climb / 1.9), side = Math.min(1, k * 1.25), over = Math.max(0, k - .8) / .2;
        double x = foot[0] + (top[0] - foot[0]) * over * over, y = foot[1] + (top[1] + .4 - foot[1]) * side, z = foot[2] + (top[2] - foot[2]) * over * over;
        p.setPosition(x, y, z);
        p.motionX = p.motionY = p.motionZ = 0;
        p.fallDistance = 0;
        if ((int) (climb / .35f) != (int) ((climb - .05f) / .35f)) Noises.at("cloth", x, y, z, .7f, .8f);
        standsWas = stands == null ? in(was, x, y, z) : stands;
        stands = in(is, x, y, z);
        if (k < 1) return;
        climb = -1;
        air = 0;
    }

    /** It would rather not sit on anybody. */
    private void aside(EntityPlayerSP p, double far) {
        if (fold < .15 || fold > .75 || far > 5.6 || p.posY > is[1] + .3) return;
        double dx = p.posX - is[0], dz = p.posZ - is[2], l = Math.max(.1, Math.hypot(dx, dz));
        p.motionX += dx / l * .16;
        p.motionZ += dz / l * .16;
    }

    private void keys(EntityPlayerSP p, double far) {
        boolean key = Controls.TALK.isKeyDown() && mc.currentScreen == null, press = key && !keyWas;
        keyWas = key;
        if (Hold.on() || mc.currentScreen != null || Passing.busy() || climb >= 0) return;
        double[] foot = felt.at(Lodger.BACK, 18, -30, 42);
        if (stands == null && fold < .02 && Math.hypot(p.posX - foot[0], p.posZ - foot[2]) < 2 && p.posY < is[1]) {
            Glass.hint("{key.hoard.talk}  Climb up");
            if (press) climb = 0;
        } else if (dace.far(p) < 2.6 && Math.abs(dace.y - p.posY) < 2) {
            Glass.hint("{key.hoard.talk}  Good evening");
            if (press) {
                p.swingItem();
                dace.say(line());
                if (said == 2) Passing.ask("gift", "lodger");
            }
        }
    }

    // ---- being seen

    @Override
    public void set(Stage s, float partial) {
        if (!ready() || is == null) return;
        float dt = last < 0 ? 0 : Math.max(0, Math.min(.1f, s.time - last));
        last = s.time;
        put(shown, before + (clock - before) * partial, dt);
        EntityPlayerSP p = mc.thePlayer;
        if (stands != null && standsWas != null) {
            // Where we stand on the one that is drawn.
            double[] f = frame(shown), w = out(f, standsWas[0] + (stands[0] - standsWas[0]) * partial, standsWas[1] + (stands[1] - standsWas[1]) * partial, standsWas[2] + (stands[2] - standsWas[2]) * partial);
            s.x += w[0] - (p.lastTickPosX + (p.posX - p.lastTickPosX) * partial);
            s.y += w[1] - (p.lastTickPosY + (p.posY - p.lastTickPosY) * partial);
            s.z += w[2] - (p.lastTickPosZ + (p.posZ - p.lastTickPosZ) * partial);
        }
        double far = Math.hypot(shown.x - s.x, shown.z - s.z);
        noises(s, p, far, dt);
        shown.actor.at(shown.x, shown.y, shown.z, shown.yaw);
        s.actors.add(shown.actor);
        if (far > 60) return;
        double[] d = shown.at(Lodger.BACK, 10, 3, 33);
        dace.x = d[0];
        dace.y = d[1];
        dace.z = d[2];
        dace.yaw = shown.yaw + 180;
        dace.watches = dace.far(p) < 6;
        dace.frame(dt, p);
        dace.show(s);
        if (!told && (stands != null || far < 34 && fold < .5 && Sight.seen(s, shown.x, shown.y + 9, shown.z))) {
            told = true;
            Passing.ask("lodger", "");
        }
    }

    private void noises(Stage s, EntityPlayerSP p, double far, float dt) {
        for (Motion.Felt f : shown.m.felt) {
            double r = Math.toRadians(shown.yaw), x = shown.x - Math.sin(r) * f.ahead - Math.cos(r) * f.right, z = shown.z + Math.cos(r) * f.ahead - Math.sin(r) * f.right, y = shown.y + f.up;
            Passing.far(f.what.equals("settle") ? "lodger.settle" : "lodger.step", x, y, z, f.what.equals("settle") ? 1 : .8f, 90);
            if (far < 40) {
                for (int i = 0; i < 5; i++) Passing.puff(x + Passing.off(1), y + .2, z + Passing.off(1), .7);
                double near = Math.hypot(x - s.x, z - s.z);
                if (near < 26) Passing.rattle((f.what.equals("settle") ? .35 : .16) * (1 - near / 26));
            }
        }
        shown.m.felt.clear();
        double[] next = Round.of().next(clock);
        // Seven seconds before it goes, it gets up.
        boolean waking = next[1] == 1 && next[0] < Lodger.FOLD;
        if (waking && !folding) Passing.far("lodger.wake", shown.x, shown.y + 1, shown.z, 1, 90);
        folding = waking;
        if (far > 70) return;
        if ((creak -= dt) < 0) {
            creak = 4 + (float) Math.random() * 5;
            if (fold < 1) Passing.far("lodger.creak", shown.x, shown.y + 7, shown.z, .7f, 60);
        }
        if ((sails -= dt) < 0) {
            sails = 3.7f;
            Passing.far("lodger.sails", shown.x, shown.y + 11, shown.z, .6f, 50);
        }
        if ((peep -= dt) < 0) {
            peep = 25 + (float) Math.random() * 30;
            if (fold == 1 && far > 9 && far < 30) shown.act("peep");
            else if (fold == 0 && far < 24 && stands == null) shown.act("listen");
        }
    }
}
