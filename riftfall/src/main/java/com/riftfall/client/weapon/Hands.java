package com.riftfall.client.weapon;

import com.riftfall.client.ClientState;
import com.riftfall.core.Ability;
import com.riftfall.core.Blow;
import com.riftfall.core.Relic;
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
    /** Drawn on the weapon: how full its vein is, how wide its eye, and how hard its leaves are dragged about. */
    private float fill, fillWas, stare, stareWas, whip, whipWas, lastAz, lastEl;
    /** The skill being shown over whatever else they are doing, when it began, and when a swing took over from it. */
    private Casts cast;
    private Ability casting;
    private float castAt, yielded;
    private final Pose castFrom = new Pose(), castFromLeft = new Pose(), over = new Pose(), free = new Pose();
    /** Something has just taken root: in what colour, and what is being held up to be looked at. */
    int graftColor;
    Relic shown;
    private float graftAt = -100;
    /** Overgrown with it, and wide awake. */
    boolean furious;
    /** The most any enemy still hums, from this player's blows. */
    int hummed, hummedFor;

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
            // Put away, so that it is taken up afresh next time.
            if (h.type != null && e instanceof EntityPlayer && held((EntityLivingBase) e) == null) {
                h.type = null;
                h.move = -1;
                // Or a skill would go on being shown with nothing to show it with.
                h.cast = null;
                h.casting = null;
            }
            h.shownRamp += ((h.beam ? .35f + .65f * h.ramp : 0) - h.shownRamp) * .4f;
            h.live();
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

    private void live() {
        fillWas = fill;
        stareWas = stare;
        whipWas = whip;
        float to = filling();
        fill += (to - fill) * (to > fill ? .45f : .2f);
        if (stare > 0) stare = Math.max(0, stare - (stare > .9f ? .012f : .06f));
        if (holding() || hum() > .3f || furious) stare = Math.max(stare, .7f);
        if (hummedFor > 0 && --hummedFor == 0) hummed = 0;
        pose();
        float az = now.v[3] + now.v[6], el = now.v[4], d = Math.max(-60, Math.min(60, az - lastAz)) + Math.max(-60, Math.min(60, el - lastEl));
        lastAz = az;
        lastEl = el;
        // Springy: thrown back by the swing, then past the middle and home.
        whip += (d * .03f - whip) * .35f;
    }

    /** What the vein shows: whatever the weapon is holding, and failing that how far along its chain it is. */
    private float filling() {
        if (type == null) return 0;
        if (grafting() >= 0) return Math.min(1, grafting() * 1.2f);
        switch (type) {
            case CINDER_STAFF: return out > 0 ? 0 : heat;
            case STARWAND: return stars / 5f;
            case VOID_REPEATER: return beam ? Math.max(.17f, ramp) : 0;
            case STORM_MACE: return hummed / 5f;
            case GALEBOW:
            case GRAVEHAMMER: if (holding()) return Math.min(1, drawn()); break;
            case OATHBLADE: if (riposte) return 1; break;
            default:
        }
        Blow b = blow();
        return b == null || age() > length + 8 ? 0 : (move + 1f) / type.chain.length;
    }

    private static float lerp(float a, float b) {
        return a + (b - a) * ClientState.partial;
    }

    float fill() {
        return lerp(fillWas, fill);
    }

    float stare() {
        return lerp(stareWas, stare);
    }

    float whip() {
        return lerp(whipWas, whip);
    }

    /** A crit: it looks up. */
    void startle() {
        stare = 1.25f;
    }

    /** 1 at the moment a shot goes off, and quickly less. */
    float jolt() {
        if (move < 0) return 0;
        float t = age() - hit;
        return t < -2 || t > 6 ? 0 : t < 0 ? 1 + t / 2 : 1 - t / 6;
    }

    float hum() {
        return shownRamp;
    }

    void play(WeaponType t, int m, int length, int hit, boolean rang) {
        if (cast != null && !cast.heavy && yielded < 0 && m != Arms.DROP) yielded = ClientState.now();
        pose();
        from.set(now);
        fromLeft.set(left);
        boolean fresh = type != t;
        if (fresh) {
            cast = null;
            casting = null;
        }
        type = t;
        sampledAt = Float.NaN;
        if (m == Arms.DROP) {
            move = -1;
            started = seen = ClientState.now();
            if (!fresh) return;
            // A weapon just taken up comes from below the edge of the screen.
            from.set(Moves.rest(t, "idle", null));
            fromLeft.set(Moves.rest(t, "idle left", "idle"));
            lower(from);
            lower(fromLeft);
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

    private static void lower(Pose p) {
        p.v[1] -= .7f;
        p.v[2] += .12f;
        p.v[4] += 34;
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

    // ---- skills

    /** The hands go up for a skill at once. The server says so too, for everybody else, and for ours if we did not see it coming. */
    void cast(Ability a) {
        float t = ClientState.now();
        if (type == null || casting == a && t - castAt < 20) return;
        pose();
        Casts c = Casts.of(a);
        castFrom.set(now);
        castFromLeft.set(left);
        if (Look.of(type).leftHanded()) castFrom.mirror();
        casting = a;
        cast = c;
        castAt = t;
        yielded = -1;
        sampledAt = Float.NaN;
        Moves.Track k = track(c, "");
        if (k == null) return;
        castFrom.unwind(k.pose[0]);
        castFromLeft.unwind(k.pose[0]);
    }

    /** It has landed, whatever we thought. Arms that are still on the way get there now. */
    void land(Ability a) {
        if (cast == null || casting != a) return;
        float t = ClientState.now() - castAt;
        if (t < cast.hit - .6f) castAt -= cast.hit - .6f - t;
    }

    private Moves.Track track(Casts c, String hand) {
        if (c == Casts.LOOSE && type == WeaponType.GALEBOW && hand.isEmpty()) return Moves.track(type, "0");
        return Moves.skill(c.name() + hand);
    }

    /** Lays the skill over the pose. */
    private void overlay(float at, Pose right, Pose leftOut) {
        float gone = at - cast.end, f = gone <= 0 ? 1 : 1 - Math.min(1, gone / 7);
        if (yielded >= 0) f *= Math.max(0, 1 - (ClientState.now() - yielded) / 2);
        f *= f * (3 - 2 * f);
        if (f <= 0) return;
        Moves.Track k = track(cast, "");
        if (k == null) return;
        boolean lefty = Look.of(type).leftHanded(), own = lefty && cast == Casts.LOOSE;
        if (own) castFrom.mirror();
        lay(k, at, castFrom, f, right, lefty && !own);
        if (own) castFrom.mirror();
        if (type == WeaponType.TWIN_FANGS) {
            Moves.Track l = track(cast, " free");
            lay(l == null ? k : l, at, castFromLeft, f, leftOut, false);
        }
    }

    private void lay(Moves.Track k, float at, Pose begin, float f, Pose o, boolean mirrored) {
        k.sample(at, begin, over);
        if (cast == Casts.WHIRL) over.v[6] = -36 * Math.max(0, Math.min(cast.end, at) - 1);
        else if (cast == Casts.CLENCH) {
            // Shaking with it.
            over.v[0] += .012f * Pose.sin(at * 5.3f);
            over.v[3] += 2.5f * Pose.sin(at * 6.1f);
        }
        if (mirrored) over.mirror();
        if (f < 1) over.unwind(o);
        o.blend(o, over, f);
    }

    /**
     * An empty hand on its way out to do something, or the other one off a long haft. Gives how far out it is, 0 for not at all, with the
     * place it is at in o, on the side away from the weapon.
     */
    float free(Pose o) {
        if (type == null) return 0;
        Moves.Track k = null;
        float at = 0;
        if (cast != null && yielded < 0 && type != WeaponType.TWIN_FANGS) {
            k = track(cast, " free");
            at = ClientState.now() - castAt;
        }
        if (k == null && shown != null) {
            k = Moves.skill("SHOW free");
            at = ClientState.now() - graftAt;
        }
        if (k == null || at < 0 || at >= k.end()) return 0;
        k.sample(at, AWAY, free);
        o.set(free);
        if (!Look.of(type).leftHanded()) o.mirror();
        return Math.min(1, Math.min(at / 1.5f, (k.end() - at) / 3));
    }

    private static final Pose AWAY = new Pose();

    static {
        AWAY.v[0] = .42f;
        AWAY.v[1] = -1.15f;
        AWAY.v[2] = -.6f;
        AWAY.v[4] = 60;
    }

    // ---- grafts

    void graft(int color, Relic r) {
        graftColor = color;
        shown = r;
        graftAt = ClientState.now();
        startle();
    }

    /** 0 to 1 while a new graft climbs the weapon, or below 0. */
    float grafting() {
        float t = (ClientState.now() - graftAt) / 18;
        return t < 0 || t > 1.4f ? -1 : t;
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
        if (cast != null) {
            overlay(t - castAt, now, left);
            if (t - castAt > cast.end + 7 || yielded >= 0 && t - yielded > 2) {
                cast = null;
                casting = null;
            }
        }
        float g = grafting();
        if (g >= 0) {
            // Held up, and turned to the light.
            float s = Pose.sin(Math.min(1, g / 1.2f) * (float) Math.PI), turn = Look.of(type == null ? WeaponType.OATHBLADE : type).leftHanded() ? -1 : 1;
            for (int i = 0; i < 2; i++) {
                Pose p = i == 0 ? now : left;
                p.v[1] += .15f * s;
                p.v[0] -= .10f * s * turn;
                p.v[4] += 12 * s;
                p.v[5] += 64 * s * turn;
            }
        } else if (shown != null && t - graftAt > 26) shown = null;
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
        if (cast != null || grafting() >= 0) return 0;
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
        if (sweeping()) {
            float at = ClientState.now() - castAt - ticks;
            if (at < 0) return null;
            sample(clock, trail, trailLeft);
            overlay(at, trail, trailLeft);
        } else {
            float at = clock - ticks;
            if (move < 0 || at < 0) return null;
            sample(at, trail, trailLeft);
        }
        if (!leftHand) return trail;
        trailLeft.mirror();
        return trailLeft;
    }

    /** Whether it is a skill and not a swing that the weapon is moving for. */
    boolean sweeping() {
        return cast != null && yielded < 0;
    }

    boolean whirling() {
        return cast == Casts.WHIRL;
    }

    /** 0 to 1 while the weapon is really cutting the air. */
    float cutting() {
        if (cast != null && yielded < 0) {
            if (!cast.cuts) return 0;
            float t = ClientState.now() - castAt;
            if (cast == Casts.WHIRL) return Math.max(0, Math.min(1, Math.min((t - 2) / 3, (cast.end - t) / 4)));
            if (cast == Casts.BLOSSOM) {
                float c = (t - 3.6f) % 5;
                return t < 3.6f || t > 28.6f || c > 4 ? 0 : Math.min(1, Math.min(c * 1.2f, (4 - c) / 2));
            }
            t -= cast.hit - 3;
            return t < 0 || t > 5.5f ? 0 : Math.min(1, Math.min(t * 1.2f, (5.5f - t) / 2));
        }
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
