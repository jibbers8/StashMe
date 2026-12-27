package com.riftfall.client.weapon;

import com.riftfall.client.ClientState;
import com.riftfall.core.Blow;
import com.riftfall.core.WeaponType;
import com.riftfall.item.ItemRiftWeapon;
import com.riftfall.run.Arms;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/** What one player's hands are doing, as far as this client can see. Every drawing of a weapon starts here. */
final class Hands {
    /** Ticks at which a finished blow starts to settle, and how long that takes. */
    private static final float LINGER = 3, SETTLE = 9;
    static final int LOOSE = 103;

    private static final Map<Integer, Hands> ALL = new HashMap<Integer, Hands>();

    final int id;
    WeaponType type;

    // The move being shown.
    int move = -1;
    private int length = 1, hit = 1;
    boolean rang;
    private float started;
    /** Animation time, which stops for an instant when something heavy connects and then catches up. */
    private float clock, seen, frozenUntil;
    private final Pose from = new Pose(), fromLeft = new Pose(), now = new Pose(), left = new Pose(), rest = new Pose();
    private float sampledAt = Float.NaN;

    // Told by the server.
    float haste, heat, ramp;
    int out, stars, cooldown, cooldownMax = 1;
    boolean away, riposte, beam;
    int beamTarget = -1;
    double beamX, beamY, beamZ;
    private float shownRamp;

    private Hands(int id) {
        this.id = id;
    }

    // ---- everybody

    static Hands of(Entity e) {
        Hands h = ALL.get(e.getEntityId());
        if (h == null) ALL.put(e.getEntityId(), h = new Hands(e.getEntityId()));
        return h;
    }

    static Iterable<Hands> all() {
        return ALL.values();
    }

    static void clear() {
        ALL.clear();
    }

    static void tickAll(Minecraft mc) {
        for (Iterator<Hands> it = ALL.values().iterator(); it.hasNext(); ) {
            Hands h = it.next();
            Entity e = mc.theWorld.getEntityByID(h.id);
            if (e == null) {
                it.remove();
                continue;
            }
            h.shownRamp += ((h.beam ? .35f + .65f * h.ramp : 0) - h.shownRamp) * .4f;
            if (h.cooldown > 0) h.cooldown--;
            if (h.out > 0) h.out--;
        }
    }

    /** The rift weapon someone is holding, or null. */
    static ItemStack held(EntityLivingBase e) {
        ItemStack s = e instanceof EntityPlayer ? e.getHeldItem() : null;
        return s != null && s.getItem() instanceof ItemRiftWeapon ? s : null;
    }

    // ---- messages

    void read(NBTTagCompound t) {
        int had = stars;
        haste = t.getFloat("haste");
        heat = t.getFloat("heat");
        out = t.getShort("out");
        stars = t.getByte("stars");
        away = t.getBoolean("away");
        riposte = t.getBoolean("riposte");
        cooldown = t.getShort("cd");
        cooldownMax = Math.max(1, t.getShort("cdMax"));
        beam = t.hasKey("on");
        if (beam) {
            beamTarget = t.getInteger("on");
            beamX = t.getFloat("bx");
            beamY = t.getFloat("by");
            beamZ = t.getFloat("bz");
            ramp = t.getFloat("ramp");
        } else ramp = 0;
        if (stars < had && move != Arms.SECOND && move != LOOSE) play(type, LOOSE, 12, 2, false);
    }

    float hum() {
        return shownRamp;
    }

    void play(WeaponType t, int m, int length, int hit, boolean rang) {
        pose();
        from.set(now);
        fromLeft.set(left);
        type = t;
        sampledAt = Float.NaN;
        if (m == Arms.DROP) {
            move = -1;
            started = seen = ClientState.now();
            return;
        }
        move = m;
        this.length = Math.max(1, length);
        this.hit = hit;
        this.rang = rang;
        started = seen = ClientState.now();
        clock = 0;
        frozenUntil = 0;
    }

    /** Ticks since the move began, by the wall clock. */
    float age() {
        return ClientState.now() - started;
    }

    int length() {
        return length;
    }

    boolean busy() {
        return move >= 0 && (holding() || age() < length);
    }

    boolean holding() {
        return move == Arms.SECOND && type != null && type.secondHolds();
    }

    void freeze(float ticks) {
        frozenUntil = Math.max(frozenUntil, ClientState.now() + ticks);
    }

    /** How far a held second action has come: 0 to 1 is filling, and up to 2 while letting go would count double. */
    float drawn() {
        if (!holding()) return 0;
        float t = age() * (1 + Math.max(0, haste)), full = type.fullAt();
        if (t < full) return t / full;
        return type == WeaponType.GALEBOW && t < full + 7 * (1 + Math.max(0, haste)) ? 2 : 1;
    }

    Blow blow() {
        return type != null && move >= 0 && move < type.chain.length ? type.chain[move] : null;
    }

    // ---- posing

    private static String name(int move) {
        return move == Arms.SECOND ? "second" : move == Arms.LET_GO ? "let go" : move == LOOSE ? "loose" : Integer.toString(move);
    }

    private float natural() {
        Blow b = blow();
        return b != null ? b.length : type == null || holding() || move == LOOSE ? length : type.secondLength();
    }

    /** Settles the animation for this frame. */
    void pose() {
        float t = ClientState.now();
        if (t == sampledAt) return;
        float d = Math.max(0, Math.min(3, t - seen));
        seen = t;
        sampledAt = t;
        if (move >= 0) {
            float due = age();
            if (t < frozenUntil) clock += d * .06f;
            else clock = Math.min(due, clock + d * (clock < due - .02f ? 1.7f : 1));
        }
        sample(clock, now, left);
    }

    /** The pose at some moment of the current move, for trails as well as for now. */
    private void sample(float at, Pose right, Pose leftOut) {
        if (type == null) {
            right.set(Moves.rest(WeaponType.OATHBLADE, "idle", null));
            leftOut.set(right);
            return;
        }
        String base = away ? "away" : type == WeaponType.CINDER_STAFF && out > 0 ? "out" : "idle";
        rest.set(Moves.rest(type, base, "idle"));
        breathe(rest, 0);
        one(at, name(move), from, right);
        rest.set(Moves.rest(type, base + " left", base));
        breathe(rest, 1.7f);
        one(at, name(move) + " left", fromLeft, leftOut);
    }

    private void one(float at, String track, Pose begin, Pose o) {
        Moves.Track k = move < 0 ? null : Moves.track(type, track);
        float over = at;
        if (k == null) {
            // This hand has no part in the move, so it carries on with whatever it was doing.
            float f = Math.min(1, (move < 0 ? age() : at) / 5);
            o.blend(begin, rest, f * f * (3 - 2 * f));
            return;
        }
        k.sample(at * natural() / length, begin, o);
        if (holding()) return;
        over -= length + LINGER;
        if (over <= 0) return;
        o.unwind(rest);
        float f = Math.min(1, over / SETTLE);
        o.blend(o, rest, f * f * (3 - 2 * f));
    }

    /** 1 when the hands have nothing to do. */
    float rested() {
        float f = move < 0 ? age() / 5 : holding() ? 0 : (clock - length - LINGER) / SETTLE;
        f = Math.max(0, Math.min(1, f));
        return f * f * (3 - 2 * f);
    }

    private void breathe(Pose p, float phase) {
        float t = ClientState.now() * .07f + id + phase;
        p.v[1] += .008f * Pose.sin(t);
        p.v[4] += .9f * Pose.sin(t - .6f);
    }

    /** The leading hand. */
    Pose right() {
        pose();
        return now;
    }

    /** The other one, already mirrored on to its own side. */
    Pose left() {
        pose();
        leftView.set(left);
        leftView.mirror();
        return leftView;
    }

    private final Pose leftView = new Pose(), trail = new Pose(), trailLeft = new Pose();

    /** The pose a little earlier in the same move, or null if it had not begun. */
    Pose earlier(float ticks, boolean leftHand) {
        float at = clock - ticks;
        if (move < 0 || at < 0) return null;
        sample(at, trail, trailLeft);
        if (!leftHand) return trail;
        trailLeft.mirror();
        return trailLeft;
    }

    /** 0 to 1 while the weapon is really cutting the air. */
    float cutting() {
        if (move < 0) return 0;
        Blow b = blow();
        float at, end;
        if (b != null) {
            if (b.form == Blow.Form.SHOT || b.form == Blow.Form.STAR || b.form == Blow.Form.BEAT) return 0;
            at = clock - hit * .55f;
            end = hit * .45f + (b.form == Blow.Form.SPIN ? length * .32f : 3.5f);
        } else if (move == Arms.LET_GO && type == WeaponType.GRAVEHAMMER || move == Arms.SECOND && !type.secondHolds() && type.kind == WeaponType.Kind.MELEE) {
            at = clock - hit * .5f;
            end = hit * .5f + 4;
        } else return 0;
        if (at < 0 || at > end) return 0;
        return Math.min(1, Math.min(at * 1.2f, (end - at) / 2));
    }
}
