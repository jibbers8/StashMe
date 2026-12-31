package com.hoard.game.client;

import com.hoard.engine.gl.Stage;
import com.hoard.game.client.arms.Hand;
import com.hoard.game.client.arms.Swings;
import com.hoard.game.fight.Fighter;
import com.hoard.game.foe.EntityFoe;
import com.hoard.game.net.Wire;
import com.hoard.game.world.HoardWorld;
import com.hoard.rpg.Armour;
import com.hoard.rpg.Charm;
import com.hoard.rpg.Family;
import com.hoard.rpg.Move;
import com.hoard.rpg.Moves;
import com.hoard.rpg.Skill;
import com.hoard.rpg.Weapon;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.entity.Entity;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.MovementInputFromOptions;
import net.minecraft.util.Vec3;
import net.minecraftforge.client.event.MouseEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Our own part in a fight: what the keys mean at this moment, what the hands are in the middle of, and whom the blade has just touched. It
 * lives from frame to frame, not from tick to tick. What it decides it shows at once, and tells the server.
 */
public final class Fight {
    static final Fight I = new Fight();
    /** How long a press waits for its turn, and how long a press may last and still be a light blow. */
    private static final float WAITS = .38f, TAP = .13f, FULL = .62f, DODGE = .3f;
    private static final float[] DODGES = {.78f, .74f, .62f, .46f, .30f, .20f};

    private final Minecraft mc = Minecraft.getMinecraft();

    // ---- the weapon
    Move move;
    /** Seconds into it, at the weapon's own pace; how much of a blow it is; how long the hand still sticks in whoever it met. */
    float t, much = 1, stuck;
    private float lastT;
    int step = -1;
    private float idle = 9;
    private boolean landed, stepped, scraped;
    private final Set<Integer> touched = new HashSet<Integer>();
    /** Drawn back for the heavy one, and for how long; what it was going to be if let go at once. */
    boolean drawing;
    float draw;
    private Move meant;
    private boolean full;
    private boolean attack, attackWas, fresh;
    private float queued;
    float hitAt = -99;
    /** Where the moves start from. */
    final Hand right = new Hand(), left = new Hand();

    // ---- the guard
    boolean guard;
    float guarded;
    private boolean useWas;
    /** Seconds since it went up, since something struck it, and since a parry. */
    float guardFor, knocked = 9, parried = 9;
    float winded;

    // ---- our feet
    float dodge = -1;
    private int dodgeTick = 9;
    private double dodgeX, dodgeZ;
    float dodgeSide, dodgeAhead;
    private boolean dodgeWas;
    private float dodgeQueued;
    private double pushX, pushZ;
    private double fell;
    private boolean grounded = true;
    float landedAgo = 9, landedHard;

    // ---- the rest
    float dying = -1;
    /** Seconds into changing weapons, or less than 0; what we see in our hand until it is out of sight. */
    float swap = -1;
    String shown = "";
    int swapTo;
    float drink = -1;
    private boolean drinkWas, firstWas, secondWas, inspectWas, drunk;
    float inspect = -1;
    float hurtAgo = 9, hurtSide;

    private Fight() {
    }

    static void register() {
        Keys.register();
        Mine.listen();
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(I);
        Wire.onClient("struck", t -> I.struck(t));
        Wire.onClient("off", t -> Offs.off(t.getString("what"), t.getDouble("ax"), t.getDouble("ay"), t.getDouble("az"), t.getInteger("on")));
        Wire.onClient("die", t -> I.die());
        Wire.onClient("wake", t -> I.wake());
        Wire.onClient("luck", t -> I.luck());
    }

    Weapon weapon() {
        return Mine.KIT.weapon();
    }

    float drawn() {
        return drawing ? Math.min(1, draw / FULL) : 0;
    }

    boolean dodging() {
        return dodge >= 0;
    }

    private void clear() {
        move = null;
        drawing = guard = false;
        step = -1;
        dodge = swap = drink = inspect = -1;
        dying = -1;
        winded = queued = dodgeQueued = 0;
        pushX = pushZ = 0;
        shown = "";
        Feel.clear();
        Fx.clear();
        Mine.clear();
    }

    // ---- every frame

    /** Before anybody is put on the stage: how much time has gone by. */
    void begin() {
        Feel.begin();
    }

    /** After everybody is on it: we strike, and are drawn. */
    void frame(Stage s) {
        EntityPlayerSP p = mc.thePlayer;
        if (p == null) return;
        Feel.walk(s, p);
        float dt = Feel.dt;
        keys(p, dt);
        advance(s, p, dt);
        Fx.step(dt);
        Hands.I.frame(s, this, dt);
        Fx.set(s);
        if (dying >= 0) fall(s);
        Feel.view(s);
    }

    private void keys(EntityPlayerSP p, float dt) {
        // On our dragon's back its teeth and its breath are what the hands command.
        boolean rides = Pup.riding();
        attack = !rides && Keys.down(mc.gameSettings.keyBindAttack);
        boolean use = !rides && Keys.down(mc.gameSettings.keyBindUseItem), dodgeKey = !rides && Keys.down(Keys.DODGE), drinkKey = Keys.down(Keys.DRINK);
        boolean first = Keys.down(Keys.FIRST), second = Keys.down(Keys.SECOND), look = Keys.down(Keys.INSPECT);
        if (dying >= 0) {
            attackWas = attack;
            return;
        }
        if (attack && !attackWas) {
            queued = WAITS;
            fresh = true;
        }
        if (!attack) fresh = false;
        if (dodgeKey && !dodgeWas) dodgeQueued = .25f;
        if (first && !firstWas) swap(0);
        if (second && !secondWas) swap(1);
        if (drinkKey && !drinkWas && drink < 0 && Mine.KIT.flasks > 0 && Mine.health() < Mine.maxHealth() - .5f) {
            drink = 0;
            drunk = false;
            Noises.near("drink", 1, 1);
        }
        if (look && !inspectWas && move == null && !drawing && !guard) inspect = 0;

        // The feet come first: a dodge gets out of anything.
        if (dodgeQueued > 0) {
            dodgeQueued -= dt;
            if (dodge < 0 && Mine.stamina >= 14 || dodge > DODGE * .7f && Mine.stamina >= 14) dodge(p);
        }
        boolean may = winded <= 0 && swap < 0 && !drawing && (move == null || t >= move.spent || t < move.strike * .7f) && dodge < 0 && drink < 0;
        if (use && !guard && may) guard(true);
        else if (guard && (!use || dodge >= 0 || winded > 0)) guard(false);
        if (use && !useWas && move != null && !may) queued = 0;

        if (queued > 0) {
            queued -= dt;
            if (ready()) strike(p);
        }
        if (drawing && !attack) let(p);

        attackWas = attack;
        useWas = use;
        dodgeWas = dodgeKey;
        drinkWas = drinkKey;
        firstWas = first;
        secondWas = second;
        inspectWas = look;
    }

    /** Whether the hands may begin something new. */
    private boolean ready() {
        return !drawing && (move == null || t >= move.open) && (dodge < 0 || dodge > .1f) && swap < 0 && (drink < 0 || drink > .55f);
    }

    /** What a light press does just now. */
    private void strike(EntityPlayerSP p) {
        queued = 0;
        Weapon w = weapon();
        List<Move> chain = Moves.chain(w.family);
        step = idle < .55f || move != null ? (step + 1) % chain.size() : 0;
        if (guard) guard(false);
        play(chain.get(step), 1);
    }

    void play(Move m, float much) {
        Hands.I.hold(right, left);
        move = m;
        this.much = much;
        t = lastT = 0;
        stuck = 0;
        landed = stepped = scraped = false;
        touched.clear();
        drawing = false;
        idle = 0;
        drink = inspect = -1;
        Hands.I.fresh();
    }

    /** The button is up, and what was drawn back goes. */
    private void let(EntityPlayerSP p) {
        drawing = false;
        if (draw < TAP) {
            Move m = meant;
            play(m, 1);
            t = lastT = m.strike * .9f;
        } else {
            float k = Math.min(1, draw / FULL);
            play(Moves.of(weapon().family.name().toLowerCase(java.util.Locale.ROOT) + ".heavy"), .72f + .38f * k + (full ? .15f : 0));
            step = -1;
        }
    }

    private void advance(Stage s, EntityPlayerSP p, float dt) {
        float real = Feel.real;
        idle = move == null && !drawing ? idle + dt : 0;
        winded = Math.max(0, winded - dt);
        guarded += ((guard ? 1 : 0) - guarded) * (1 - (float) Math.exp(-dt * (guard ? 26 : 13)));
        guardFor = guard ? guardFor + dt : 0;
        knocked += dt;
        parried += dt;
        hurtAgo += dt;
        landedAgo += dt;
        for (int i = 0; i < Mine.REST.length; i++) Mine.REST[i] = Math.max(0, Mine.REST[i] - dt);
        if (dodge >= 0 && (dodge += dt) > DODGE) dodge = -1;
        if (inspect >= 0 && ((inspect += dt) > 3.2f || move != null || drawing || guard || swap >= 0)) inspect = -1;
        if (drink >= 0) {
            drink += dt;
            if (drink > .5f && !drunk) {
                drunk = true;
                Wire.toServer("drink", null);
                Feel.flash(.5f, 1, .6f, .12f, .25f);
            }
            if (drink > .85f || dodge >= 0 && !drunk) drink = -1;
        }
        if (swap >= 0) {
            swap += dt;
            if (swap > .13f && !shown.equals(Mine.KIT.hand[swapTo])) {
                shown = Mine.KIT.hand[swapTo];
                NBTTagCompound tag = new NBTTagCompound();
                tag.setInteger("to", swapTo);
                Wire.toServer("swap", tag);
                Mine.KIT.held = swapTo;
                Noises.near("ui.equip", 1, 1.1f);
            }
            if (swap > .34f) swap = -1;
        } else if (!shown.equals(Mine.KIT.hand[Mine.KIT.held])) shown = Mine.KIT.hand[Mine.KIT.held];
        if (drawing) {
            draw += dt * weapon().pace;
            if (!full && draw >= FULL) {
                full = true;
                Noises.near("focus.full", 1, 1.5f);
                Hands.I.glint();
            }
        }
        if (move == null) return;
        // Stuck in somebody: the hand stays while the world goes on, then drags itself through.
        if (stuck > 0) {
            stuck -= real;
            return;
        }
        Move m = move;
        lastT = t;
        t += dt * weapon().pace;
        if (fresh && attack && !landed && t >= m.strike * .9f && step >= 0 && m == Moves.chain(m.family).get(step)) {
            // Still held: this was never going to be a light one.
            Hands.I.hold(right, left);
            Hands.I.fresh();
            drawing = true;
            draw = 0;
            full = false;
            meant = m;
            move = null;
            return;
        }
        if (!stepped && t >= m.strike * .8f) {
            stepped = true;
            stepIn(p, m);
            Swings.Swing w = Swings.of(m.id);
            Noises.swing(m.family == Family.KNIVES ? "knife" : m.family == Family.STAFF ? "staff" : m.heavy || m.family == Family.GREAT ? "heavy" : "light", w == null || Math.abs(w.yaw) < .3f ? 0 : w.yaw < 0 ? -1 : 1, 1, .95f + Fx.R.nextFloat() * .1f);
        }
        if (t >= m.strike && lastT < m.spent) sweep(s, p, m);
        if (t >= m.end) {
            move = null;
            idle = 0;
        }
    }

    // ---- the blade and what it meets

    private void stepIn(EntityPlayerSP p, Move m) {
        float ahead = p.movementInput == null ? 0 : p.movementInput.moveForward;
        double far = m.step;
        EntityFoe near = ahead(p, m.reach + 1.6);
        if (near != null) far = Math.min(m.step * 1.7 + .3, Math.max(0, near.getDistanceToEntity(p) - near.width / 2 - 1.5));
        else if (ahead <= 0) far *= .3;
        if (ahead < 0) far = 0;
        double yaw = Math.toRadians(p.rotationYaw);
        push(-Math.sin(yaw) * far, Math.cos(yaw) * far);
        Swings.Swing w = Swings.of(m.id);
        if (w != null) Feel.kick(w.yaw * .7f * much, w.pitch * .7f * much, w.roll * much);
    }

    /** Carries us so many blocks. */
    void push(double x, double z) {
        pushX += x;
        pushZ += z;
    }

    /** Whoever is most in front of us, no further than this. */
    EntityFoe ahead(EntityPlayerSP p, double reach) {
        Vec3 look = p.getLook(1);
        EntityFoe best = null;
        double most = .72;
        for (EntityFoe e : foes(p, reach + 1)) {
            double dx = e.posX - p.posX, dy = e.posY + e.height * .5 - p.posY - p.getEyeHeight(), dz = e.posZ - p.posZ, l = Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (l - e.width / 2 > reach) continue;
            double k = (dx * look.xCoord + dy * look.yCoord + dz * look.zCoord) / Math.max(.01, l) + .2 / (1 + l);
            if (k > most) {
                most = k;
                best = e;
            }
        }
        return best;
    }

    List<EntityFoe> foes(Entity from, double reach) {
        List<EntityFoe> l = new ArrayList<EntityFoe>();
        for (Entity e : mc.theWorld.loadedEntityList)
            if (e instanceof EntityFoe && !e.isDead && ((EntityFoe) e).health() > 0 && e.getDistanceToEntity(from) < reach + e.width) l.add((EntityFoe) e);
        return l;
    }

    /** Its boxes as they are drawn at this moment; or the one Minecraft has, if nobody has drawn it yet. */
    static EntityFoe.Touch touch(EntityFoe e, double[] a, double[] b, double thick) {
        if (e.glimpse != null) return e.touch(a[0], a[1], a[2], b[0], b[1], b[2], thick);
        AxisAlignedBB box = e.getEntityBoundingBox().expand(thick, thick, thick);
        Vec3 from = new Vec3(a[0], a[1], a[2]), to = new Vec3(b[0], b[1], b[2]);
        if (box.isVecInside(from)) return new EntityFoe.Touch("chest", a[0], a[1], a[2], 0);
        MovingObjectPosition m = box.calculateIntercept(from, to);
        return m == null ? null : new EntityFoe.Touch(m.hitVec.yCoord > e.posY + e.height * .72 ? "head" : "chest", m.hitVec.xCoord, m.hitVec.yCoord, m.hitVec.zCoord, m.hitVec.distanceTo(from) / Math.max(1e-6, from.distanceTo(to)));
    }

    /** Follows the blade from where it was last frame to where it is now. What is tested is the line on the screen the blade covers, out as far as it reaches. */
    private void sweep(Stage s, EntityPlayerSP p, Move m) {
        Weapon w = weapon();
        double reach = m.reach * w.length, thick = m.thick;
        List<EntityFoe> all = foes(p, reach + 2);
        Swings.Swing swing = Swings.of(m.id);
        float from = Math.max(m.strike, lastT), to = Math.min(m.spent, t);
        int n = Math.max(1, (int) Math.ceil((to - from) / .007f));
        Hand h = new Hand();
        double[] a = new double[3], b = new double[3], was = null;
        float middle = (m.strike + m.spent) / 2;
        for (int i = 1; i <= n; i++) {
            float at = from + (to - from) * i / n;
            if (swing != null) {
                swing.right.at(at, h);
                line(s, h, reach, a, b);
            } else {
                look(s, .3, 0, 0, a);
                look(s, reach, 0, 0, b);
            }
            for (EntityFoe e : all) {
                if (touched.contains(e.getEntityId())) continue;
                EntityFoe.Touch q = touch(e, a, b, thick);
                // Whoever is right in the middle of the view as the blade goes through it is struck, wherever the blade is to a finger's breadth.
                if (q == null && at >= middle && at - (to - from) / n < middle + .01f) q = touch(e, look(s, .2, 0, 0, new double[3]), look(s, reach, 0, 0, new double[3]), thick * 1.3);
                if (q == null || !clear(s, q)) continue;
                double[] way = was == null ? new double[]{b[0] - a[0], 0, b[2] - a[2]} : new double[]{b[0] - was[0], b[1] - was[1], b[2] - was[2]};
                touched.add(e.getEntityId());
                land(s, p, m, e, q, way);
            }
            if (was == null) was = new double[3];
            System.arraycopy(b, 0, was, 0, 3);
        }
        if (!landed && !scraped && t >= middle) scrape(s, m);
    }

    /** The line in the world that lies under the blade in the view: from the hand out to as far as it reaches. */
    private static void line(Stage s, Hand h, double reach, double[] a, double[] b) {
        float[] d = h.along();
        double wide = Math.tan(Math.toRadians(s.fov / 2)) / Math.tan(Math.toRadians(31));
        double x = h.x + d[0] * 1.25, y = h.y + d[1] * 1.25, z = h.z + d[2] * 1.25;
        out(s, h.x * wide, h.y * wide, h.z, .5, a);
        out(s, x * wide, y * wide, z, reach, b);
    }

    /** From the eye towards a place in the space of the eye, so many blocks. */
    static void out(Stage s, double x, double y, double z, double far, double[] to) {
        double l = far / Math.sqrt(x * x + y * y + z * z);
        turn(s, x * l, y * l, z * l, to);
    }

    /** A place in the space of the eye (x right, y up, z behind), in the world. */
    static double[] turn(Stage s, double x, double y, double z, double[] to) {
        double yaw = Math.toRadians(s.yaw), pitch = Math.toRadians(s.pitch), cy = Math.cos(yaw), sy = Math.sin(yaw), cp = Math.cos(pitch), sp = Math.sin(pitch);
        // Ahead, right and up.
        double fx = -sy * cp, fy = -sp, fz = cy * cp, rx = -cy, rz = -sy, ux = -sy * sp, uy = cp, uz = cy * sp;
        to[0] = s.x + rx * x + ux * y - fx * z;
        to[1] = s.y + uy * y - fy * z;
        to[2] = s.z + rz * x + uz * y - fz * z;
        return to;
    }

    static double[] look(Stage s, double far, double right, double up, double[] to) {
        return turn(s, right, up, -far, to);
    }

    private boolean clear(Stage s, EntityFoe.Touch q) {
        MovingObjectPosition m = mc.theWorld.rayTraceBlocks(new Vec3(s.x, s.y, s.z), new Vec3(q.x, q.y, q.z), false, true, false);
        return m == null || m.hitVec.squareDistanceTo(new Vec3(q.x, q.y, q.z)) < .3;
    }

    /** It lands. Everything that makes it feel like something happens here, in this frame. */
    private void land(Stage s, EntityPlayerSP p, Move m, EntityFoe e, EntityFoe.Touch q, double[] way) {
        double l = Math.max(1e-6, Math.sqrt(way[0] * way[0] + way[2] * way[2])), yaw = Math.toRadians(p.rotationYaw), out = .85, over = .75;
        double wx = way[0] / l * over - Math.sin(yaw) * out, wz = way[2] / l * over + Math.cos(yaw) * out, wy = MathHelper.clamp_double(way[1] / l * .5, -.6, .6);
        l = Math.sqrt(wx * wx + wz * wz);
        wx /= l;
        wz /= l;
        boolean head = q.part.toLowerCase(java.util.Locale.ROOT).contains("head"), broken = e.isBroken();
        com.hoard.game.fight.Blow.Prime prime = e.prime();
        float weight = (m.heavy ? 1 : .45f) * much * (m.family == Family.GREAT ? 1.35f : m.family == Family.KNIVES ? .75f : 1);
        boolean kills = e.health() <= m.harm * weapon().at(Mine.KIT.level()) * much;
        float hold = m.stop * (kills ? 1.5f : 1) * (prime != com.hoard.game.fight.Blow.Prime.NONE ? 1.5f : 1);

        NBTTagCompound tag = new NBTTagCompound();
        tag.setInteger("foe", e.getEntityId());
        tag.setString("move", m.id);
        tag.setString("part", q.part);
        tag.setFloat("much", much);
        put(tag, "a", q.x, q.y, q.z);
        put(tag, "w", wx, wy, wz);
        Wire.toServer("blow", tag);

        e.feel(wx, wz, Math.min(1, weight), hold);
        e.hold(hold);
        String flesh = e.kind.made;
        Fx.hit(q.x, q.y, q.z, wx, wy, wz, flesh, weight, head || broken);
        Noises.at("hit." + flesh + (m.heavy ? ".heavy" : ""), q.x, q.y, q.z, 1, (m.heavy ? .92f : 1) + Fx.R.nextFloat() * .1f);
        if (head || broken) Noises.at("hit.critical", q.x, q.y, q.z, 1, 1);
        if (kills) Noises.at("kill", q.x, q.y, q.z, 1, 1);
        if (prime != com.hoard.game.fight.Blow.Prime.NONE) Offs.off(prime.name().toLowerCase(java.util.Locale.ROOT), q.x, q.y, q.z, e.getEntityId());
        if (!landed) {
            // The hand sticks for the first of them; the rest go by in the same breath.
            stuck = hold;
            if (m.heavy || kills) {
                Feel.stop(hold * .8f);
                Feel.punch = Math.max(Feel.punch, .35f * weight);
                Feel.rattle(.28f * weight);
            }
            Swings.Swing w = Swings.of(m.id);
            float side = w == null ? 0 : Math.signum(w.yaw);
            Feel.kick(side * -1.1f * weight, -.7f * weight, side * 1.4f * weight);
            Feel.nudge(0, 0, .035f * weight);
        } else stuck = Math.min(.12f, stuck + .018f);
        landed = true;
        hitAt = Feel.now();
        Mine.target = e;
    }

    static void put(NBTTagCompound t, String key, double x, double y, double z) {
        t.setDouble(key + "x", x);
        t.setDouble(key + "y", y);
        t.setDouble(key + "z", z);
    }

    /** Nobody was there, but a wall was. */
    private void scrape(Stage s, Move m) {
        scraped = true;
        if (!m.family.melee()) return;
        double[] b = look(s, Math.min(2.6, m.reach * .75), 0, 0, new double[3]);
        MovingObjectPosition q = mc.theWorld.rayTraceBlocks(new Vec3(s.x, s.y, s.z), new Vec3(b[0], b[1], b[2]), false, true, false);
        if (q == null || q.typeOfHit != MovingObjectPosition.MovingObjectType.BLOCK) return;
        double x = q.hitVec.xCoord, y = q.hitVec.yCoord, z = q.hitVec.zCoord;
        int c = Fx.ground(Fx.cell(q.getBlockPos().getX() + .5, q.getBlockPos().getY() + .5, q.getBlockPos().getZ() + .5));
        boolean stone = c == 0x77726C;
        for (int i = 0; i < (m.heavy ? 14 : 7); i++)
            Fx.chip(Fx.shade(c, .8 + Fx.R.nextDouble() * .5), .0625 + Fx.R.nextInt(2) * .05).at(x, y, z).going(q.sideHit.getFrontOffsetX() * 2 + Fx.spread(2.5), q.sideHit.getFrontOffsetY() * 2 + Fx.R.nextDouble() * 3, q.sideHit.getFrontOffsetZ() * 2 + Fx.spread(2.5));
        if (stone) for (int i = 0; i < 9; i++)
            Fx.mote("ember").at(x, y, z).going(q.sideHit.getFrontOffsetX() * 3 + Fx.spread(5), q.sideHit.getFrontOffsetY() * 3 + Fx.spread(4), q.sideHit.getFrontOffsetZ() * 3 + Fx.spread(5)).size(.09, -.1).air(14, 1).colour(0xFFC050).glow(2, 1).life(.15 + Fx.R.nextDouble() * .2).bounce();
        Noises.at("hit." + (stone ? "stone" : "wood"), x, y, z, .6f, 1.1f);
        Feel.kick(0, -.5f, .5f);
        Feel.rattle(m.heavy ? .3f : .12f);
        stuck = .03f;
    }

    // ---- guard, dodge, change

    private void guard(boolean up) {
        guard = up;
        if (up) {
            if (move != null) {
                Hands.I.hold(right, left);
                Hands.I.fresh();
                move = null;
            }
            queued = 0;
            inspect = -1;
            guardFor = 0;
            Noises.near("ui.equip", 1, .8f);
        }
        NBTTagCompound tag = new NBTTagCompound();
        tag.setBoolean("up", up);
        Wire.toServer("guard", tag);
    }

    private void dodge(EntityPlayerSP p) {
        dodgeQueued = 0;
        float f = 0, r = 0;
        if (Keys.down(mc.gameSettings.keyBindForward)) f++;
        if (Keys.down(mc.gameSettings.keyBindBack)) f--;
        if (Keys.down(mc.gameSettings.keyBindRight)) r++;
        if (Keys.down(mc.gameSettings.keyBindLeft)) r--;
        if (f == 0 && r == 0) f = -1;
        float l = (float) Math.sqrt(f * f + r * r);
        dodgeAhead = f / l;
        dodgeSide = r / l;
        double yaw = Math.toRadians(p.rotationYaw);
        dodgeX = -Math.sin(yaw) * dodgeAhead - Math.cos(yaw) * dodgeSide;
        dodgeZ = Math.cos(yaw) * dodgeAhead - Math.sin(yaw) * dodgeSide;
        dodge = 0;
        dodgeTick = 0;
        if (move != null || drawing) {
            Hands.I.hold(right, left);
            Hands.I.fresh();
            move = null;
            drawing = false;
        }
        if (guard) guard(false);
        Mine.stamina = Math.max(0, Mine.stamina - Fighter.DODGE_COSTS);
        Wire.toServer("dodge", null);
        Noises.near("dodge", 1, .95f + Fx.R.nextFloat() * .1f);
        Feel.kick(0, .8f, dodgeSide * 2.6f);
        Feel.nudge(0, -.1f, 0);
        Feel.wide = dodgeAhead > 0 ? 7 : dodgeAhead < 0 ? -4 : 2;
        if (p.onGround) Fx.dust(p.posX, p.posY, p.posZ, .7, 1.6);
    }

    void swap(int to) {
        if (Mine.KIT.hand[to].isEmpty() || Mine.KIT.held == to || dying >= 0) return;
        if (move != null && t < move.spent && t > move.strike) return;
        if (move != null || drawing) {
            Hands.I.hold(right, left);
            Hands.I.fresh();
        }
        move = null;
        drawing = false;
        if (guard) guard(false);
        swap = 0;
        swapTo = to;
        step = -1;
    }

    // ---- what the server says has happened to us

    private void struck(NBTTagCompound tag) {
        EntityPlayerSP p = mc.thePlayer;
        if (p == null) return;
        String how = tag.getString("how");
        double wx = tag.getDouble("wx"), wz = tag.getDouble("wz");
        double yaw = Math.toRadians(p.rotationYaw), side = -Math.cos(yaw) * wx - Math.sin(yaw) * wz, ahead = -Math.sin(yaw) * wx + Math.cos(yaw) * wz;
        boolean heavy = tag.getBoolean("heavy");
        Entity by = mc.theWorld.getEntityByID(tag.getInteger("by"));
        double[] at = {p.posX - Math.sin(yaw) * .9, p.posY + 1.35, p.posZ + Math.cos(yaw) * .9};
        if (how.equals("perfect") || how.equals("parried")) {
            boolean perfect = how.equals("perfect");
            parried = 0;
            knocked = 0;
            Fx.clash(at[0], at[1], at[2], wx, wz, perfect);
            Noises.near(perfect ? "parry.perfect" : "parry", 1, 1);
            Feel.kick(0, perfect ? -2.4f : -1.2f, side > 0 ? 1.2f : -1.2f);
            Feel.stop(perfect ? .09f : .045f);
            if (perfect) {
                Feel.slow(.28f, .55f, .3f);
                Feel.flash(1, .95f, .8f, .28f, .12f);
                Feel.punch = .7f;
            }
            if (by instanceof EntityFoe) Mine.target = (EntityFoe) by;
        } else if (how.equals("guarded")) {
            knocked = 0;
            Fx.clash(at[0], at[1], at[2], wx, wz, false);
            Noises.near("guard", 1, heavy ? .85f : 1);
            Feel.kick((float) side * -1.2f, -1.6f, (float) side * 2);
            Feel.nudge(0, 0, -.07f);
            Feel.rattle(heavy ? .5f : .25f);
            push(wx * (heavy ? .8 : .3), wz * (heavy ? .8 : .3));
        } else if (how.equals("last")) {
            Feel.slow(Mine.KIT.knows(Skill.NOTTHERE) ? .25f : .5f, Mine.KIT.knows(Skill.NOTTHERE) ? 1 : .35f, .25f);
            Feel.flash(.7f, .85f, 1, .16f, .15f);
            Noises.near("dodge", 1, 1.4f);
        } else if (how.equals("hurt")) {
            float harm = tag.getFloat("harm"), w = Math.min(1.5f, .45f + harm / 28);
            hurtAgo = 0;
            hurtSide = (float) side;
            Feel.hurt = Math.min(1, Feel.hurt + .35f + harm / 60);
            // Thrown the way the blow went, and turned by it.
            Feel.kick((float) side * 3.4f * w, (float) (-ahead * 2.6) * w, (float) side * 5 * w);
            Feel.nudge((float) side * .12f * w, -.05f * w, (float) ahead * -.12f * w);
            Feel.rattle(.32f + harm / 70);
            Feel.stop(.03f + harm / 900);
            float shove = tag.getFloat("shove") * .13f;
            push(wx * shove, wz * shove);
            Noises.near("hurt", 1, .95f + Fx.R.nextFloat() * .1f);
            if (tag.getBoolean("open")) {
                winded = 1.3f;
                Noises.near("break", 1, 1);
            }
            if (drawing && harm > 9 && weapon().family != Family.GREAT && !Mine.KIT.wears(Charm.PEBBLE)) {
                drawing = false;
                Hands.I.hold(right, left);
                Hands.I.fresh();
            }
        }
    }

    private void die() {
        dying = 0;
        move = null;
        drawing = guard = false;
        Feel.slow(.3f, 1.2f, .5f);
        Feel.greyTo = 1;
        Feel.hurt = 1;
        Feel.rattle(.6f);
        Noises.near("die", 1, 1);
    }

    /** On our side, in the grass, and it gets dark. */
    private void fall(Stage s) {
        dying += Feel.dt;
        float k = Math.min(1, dying / .7f);
        k = k * k * (3 - 2 * k);
        s.y -= 1.28 * k;
        s.roll += 62 * k;
        s.pitch += (8 - s.pitch) * k * .8f;
        if (dying > 1.6f) Feel.darkTo = 1;
        // In case nobody ever says that we are up again.
        if (dying > 9) wake();
    }

    private void wake() {
        dying = -1;
        Feel.greyTo = 0;
        Feel.dark = 1;
        Feel.darkTo = 0;
        Feel.hurt = 0;
        Feel.release();
        Noises.near("hearth", 1, 1);
    }

    private void luck() {
        Feel.slow(.2f, 1.2f, .5f);
        Feel.flash(1, .9f, .6f, .5f, .5f);
        Noises.near("reckoning.end", 1, 1.4f);
    }

    // ---- our feet

    /** A foot comes down. */
    void footfall(EntityPlayerSP p, float speed) {
        Noises.step(p, Math.min(1, .5f + speed * .09f), .94f + Fx.R.nextFloat() * .12f);
        if (p.isInWater()) Fx.mote("ripple").at(p.posX, Math.floor(p.posY) + 1.02, p.posZ).size(.4, 2).colour(0xCFE4EA).glow(.2, .5).life(.5);
    }

    @SubscribeEvent
    public void wheel(MouseEvent e) {
        if (!HoardWorld.is(mc.theWorld) || e.dwheel == 0 || !Keys.free()) return;
        e.setCanceled(true);
        swap(1 - Mine.KIT.held);
    }

    @SubscribeEvent
    public void tick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.START) return;
        if (mc.theWorld == null || mc.thePlayer == null) {
            if (dying >= 0 || Feel.slowed()) {
                clear();
                Feel.release();
            }
            return;
        }
    }

    @SubscribeEvent
    public void walk(TickEvent.PlayerTickEvent e) {
        if (!(e.player instanceof EntityPlayerSP) || !HoardWorld.is(e.player.worldObj)) return;
        EntityPlayerSP p = (EntityPlayerSP) e.player;
        if (e.phase == TickEvent.Phase.END) {
            landing(p);
            return;
        }
        if (!(p.movementInput instanceof Steps)) p.movementInput = new Steps();
        p.stepHeight = 1.05f;
        p.setSprinting(false);
        p.getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(.1301);
        if (dying >= 0) {
            p.motionX = p.motionZ = 0;
            return;
        }
        if (dodgeTick < DODGES.length) {
            double k = DODGES[dodgeTick++] * (Mine.KIT.wears(Armour.RUSTLEAF) ? 1.22 : Mine.KIT.wears(Armour.PLATE) ? .82 : 1);
            p.motionX = dodgeX * k;
            p.motionZ = dodgeZ * k;
            if (p.onGround) p.motionY = Math.min(p.motionY, 0);
            else p.motionY *= .6;
        } else if (!p.onGround && !p.isInWater() && p.movementInput.moveForward > 0) {
            // As fast through the air as over the ground.
            double yaw = Math.toRadians(p.rotationYaw);
            p.motionX -= Math.sin(yaw) * .0062;
            p.motionZ += Math.cos(yaw) * .0062;
        }
        if (pushX != 0 || pushZ != 0) {
            // What is left after each tick is a little over half, so this much now comes to the whole of it.
            double k = p.onGround ? .46 : .2;
            p.motionX += pushX * k;
            p.motionZ += pushZ * k;
            pushX = pushZ = 0;
        }
    }

    boolean fallen() {
        return dying >= 0;
    }

    /** Whatever we were falling from, it does not count. */
    void stands() {
        fell = 0;
        grounded = true;
    }

    private void landing(EntityPlayerSP p) {
        if (Pup.riding()) {
            stands();
            return;
        }
        if (p.onGround && !grounded) {
            float v = (float) fell;
            if (v > .35f) {
                landedAgo = 0;
                landedHard = Math.min(1.4f, v / .8f);
                Feel.kick(0, 1.5f * landedHard, 0);
                Feel.nudge(0, -.16f * landedHard, 0);
                Fx.dust(p.posX, p.posY, p.posZ, Math.min(1.5, v), 1.2 + v);
                if (v > .9f && Mine.KIT.wears(Charm.BOOTNAIL)) {
                    Wire.toServer("land", null);
                    Offs.off("bootnail", p.posX, p.posY, p.posZ, -1);
                } else if (v > 1.15f) {
                    NBTTagCompound tag = new NBTTagCompound();
                    tag.setFloat("harm", (v - 1.15f) * 75);
                    Wire.toServer("fall", tag);
                    Feel.hurt = .8f;
                    Feel.rattle(.7f);
                    Noises.near("hurt", 1, .9f);
                }
            }
        }
        grounded = p.onGround;
        fell = p.onGround || p.isInWater() ? 0 : Math.max(0, -p.motionY);
    }

    /** What the keys do to our feet: no creeping, and slower while the hands are busy. */
    private final class Steps extends MovementInputFromOptions {
        Steps() {
            super(mc.gameSettings);
        }

        @Override
        public void updatePlayerMoveState() {
            super.updatePlayerMoveState();
            if (sneak) {
                moveForward /= .3f;
                moveStrafe /= .3f;
                sneak = false;
            }
            float k = 1;
            if (dying >= 0 || Pup.riding()) {
                k = 0;
                jump = false;
            } else if (guard) k = .55f;
            else if (drawing) k = .6f;
            else if (move != null && t < move.spent + .05f) k = move.family == Family.GREAT ? .55f : .78f;
            else if (drink >= 0) k = .7f;
            if (moveForward < 0) k *= .82f;
            moveForward *= k;
            moveStrafe *= k;
        }
    }
}
