package com.hoard.game.foe;

import com.hoard.engine.cast.Motion;
import com.hoard.game.Hoard;
import com.hoard.game.coop.Country;
import com.hoard.game.hero.Hero;
import com.hoard.game.hero.Story;
import com.hoard.game.net.Wire;
import com.hoard.rpg.Holds;
import com.hoard.rpg.House;
import com.hoard.rpg.quarrel.Hold;
import com.hoard.rpg.quarrel.Lines;
import com.hoard.rpg.quarrel.Party;
import com.hoard.rpg.quarrel.Quarrel;
import com.hoard.rpg.story.Facts;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * The quarrel of the houses, where one of us is near enough to be in it. Far away it is a line in {@link Quarrel}; from {@link #NEAR} on those who
 * walk there are real, keep step with the line, and what becomes of them is written back into it.
 */
public final class Parties {
    private static final double NEAR = 68, FAR = 104;
    static final String TAG = "quarrel", PAGE = "quarrel";
    /** What their blows are worth to each other: a fight on the road is over in well under a minute. */
    private static final float AMONG = .95f;
    private static Parties I;

    /** Those of one party, or those at one holding, who are there. */
    private static final class Crew {
        final House house;
        /** Everybody at the place he walks in; whoever is dead or gone has left a gap. */
        final List<EntityFoe> men = new ArrayList<EntityFoe>();
        Party p;
        Hold h;
        /** Ticks until somebody has something to say again, and until they calm down. */
        int quiet, cross;
        /** They have drawn on each other; they would have gone for us in any case. */
        boolean fought, foes;
        String said = "";

        Crew(House house) {
            this.house = house;
        }

        int living() {
            int n = 0;
            for (EntityFoe f : men) if (on(f)) n++;
            return n;
        }

        EntityFoe first() {
            for (EntityFoe f : men) if (on(f)) return f;
            return null;
        }

        /** Whether they are after one of us. */
        boolean angry() {
            for (EntityFoe f : men) if (on(f) && !f.peaceful()) return true;
            return false;
        }

        double far(EntityPlayer p) {
            double d = 1e9;
            for (EntityFoe f : men) if (on(f)) d = Math.min(d, f.getDistanceToEntity(p));
            return d;
        }
    }

    private static boolean on(EntityFoe f) {
        return f != null && !f.isDead && f.dying < 0 && f.getHealth() > 0;
    }

    private final WorldServer w;
    private final Quarrel q;
    private final Map<Integer, Crew> crews = new HashMap<Integer, Crew>();
    private final Map<Hold, Crew> posts = new HashMap<Hold, Crew>();
    /** Whose party is over, and whose holding is somebody else's: they are taken over by whatever comes next of their house, or go when nobody looks. */
    private final List<Crew> loose = new ArrayList<Crew>();
    private final List<EntityFoe> strays = new ArrayList<EntityFoe>();
    /** How far off we were from each holding half a second ago: whoever is suddenly there has not been looking. */
    private final double[] seen = new double[Hold.values().length];
    private int ticks;
    private String sent = "";

    private Parties(WorldServer w, EntityPlayerMP p) {
        this.w = w;
        q = new Quarrel(w.getSeed() ^ 0x51A3D0L);
        q.read(Country.page(p, PAGE).getString("as"));
        java.util.Arrays.fill(seen, 1e9);
    }

    static void register() {
        Wire.onServer("quarrel", (p, t) -> {
            if (I != null && I.w == p.worldObj) I.asked(p, t);
        });
    }

    static void clear() {
        I = null;
    }

    /** What it costs there today. */
    public static int price(EntityPlayerMP p, String shop, int cost) {
        return I == null ? cost : I.q.price(shop, cost, Story.of(p).tale);
    }

    /** For whoever wants to try something out. */
    public static Quarrel quarrel() {
        return I == null ? null : I.q;
    }

    static void tick(WorldServer w) {
        EntityPlayerMP one = null;
        for (EntityPlayer p : w.playerEntities) if (one == null && p instanceof EntityPlayerMP && !p.isDead) one = (EntityPlayerMP) p;
        if (one == null || Hoard.places() == null) return;
        if (I == null || I.w != w) I = new Parties(w, one);
        I.tick(one);
    }

    private void tick(EntityPlayerMP one) {
        Facts f = Story.of(one).tale;
        boolean whole = ++ticks % 20 == 0;
        if (whole) {
            List<Party> had = new ArrayList<Party>(q.parties);
            House[] held = new House[Hold.values().length];
            for (Hold h : Hold.values()) held[h.ordinal()] = q.has(h);
            q.tick(f, this::far);
            change(had, held);
            Country.page(one, PAGE).setString("as", q.write());
        }
        for (Party p : q.parties) party(p, f);
        if (ticks % 10 == 0) for (Hold h : Hold.values()) post(h, f);
        for (Crew c : posts.values()) man(c, f);
        if (ticks % 20 == 5) strays();
        if (whole || ticks % 20 == 10 && !now().equals(sent)) tell(null);
    }

    private double far(double x, double z) {
        double d = 1e9;
        for (EntityPlayer p : w.playerEntities) if (!p.isSpectator()) d = Math.min(d, Math.hypot(p.posX - x, p.posZ - z));
        return d;
    }

    /** What has come of the last second: whose party is gone, and who has somebody else's place now. */
    private void change(List<Party> had, House[] held) {
        for (Party p : had) {
            if (q.parties.contains(p)) continue;
            Crew c = crews.remove(p.id);
            if (c == null) continue;
            c.p = null;
            loose.add(c);
        }
        for (Hold h : Hold.values()) {
            if (held[h.ordinal()] == q.has(h)) continue;
            Crew c = posts.remove(h);
            if (c != null) {
                c.h = null;
                loose.add(c);
            }
        }
    }

    /** Those of that house who have nothing to do and stand about near there, or nobody. */
    private Crew idle(House house, double x, double z) {
        for (Iterator<Crew> i = loose.iterator(); i.hasNext(); ) {
            Crew c = i.next();
            EntityFoe f = c.first();
            if (f == null || c.house != house || Math.hypot(f.posX - x, f.posZ - z) > 40) continue;
            i.remove();
            for (EntityFoe m : c.men) if (on(m)) {
                m.field = 0;
                m.march = null;
                m.eyes = null;
            }
            List<EntityFoe> l = new ArrayList<EntityFoe>();
            for (EntityFoe m : c.men) if (on(m)) l.add(m);
            c.men.clear();
            c.men.addAll(l);
            return c;
        }
        return null;
    }

    // ---- who they are

    public static String kind(House h, int i) {
        switch (h) {
            case CROWN: return i == 2 ? "crown bowman" : "crown guard";
            case MARROW: return i % 2 == 0 ? "marrow hammerman" : "marrow shieldman";
            case FENN: return i == 0 ? "fenn knight" : "fenn spear";
            case LEAVINGS: return i == 2 ? "leaving bowman" : "leaving billman";
            default: return i == 0 ? "gilded lamp" : "gilded pike";
        }
    }

    private EntityFoe put(Crew c, int i, double x, double y, double z, double yaw, boolean hostile) {
        EntityFoe f = Foes.put(w, kind(c.house, i), x, y + 1.5, z, TAG, !hostile);
        f.rotationYaw = f.rotationYawHead = f.renderYawOffset = (float) yaw;
        f.side(TAG + "." + c.house.name());
        f.among = AMONG;
        c.men.add(f);
        return f;
    }

    /** Somebody with a great one on his hands has no eyes for a cart. */
    private boolean busy() {
        for (EntityPlayer p : w.playerEntities) if (Lairs.busy(p) || Seats.busy(p)) return true;
        return false;
    }

    private void away(Crew c) {
        for (EntityFoe f : c.men) if (f != null) f.setDead();
    }

    // ---- on the road

    private double at(Party p) {
        return Math.min(p.track.far, p.at + (p.state == Party.State.WALK && p.held <= 0 ? Party.PACE * (ticks % 20) / 20 : 0));
    }

    /** Blocks to the nearest others on the road who are not of this house. */
    private double others(Party p, double x, double z) {
        double d = 1e9, a[] = new double[4];
        for (Party o : q.parties) if (o != p && o.house != p.house && o.state != Party.State.THERE) {
            o.track.at(at(o), a);
            d = Math.min(d, Math.hypot(a[0] - x, a[2] - z));
        }
        return d;
    }

    private void party(Party p, Facts f) {
        double[] a = new double[4], s = new double[2];
        double now = at(p);
        p.track.at(now, a);
        double near = far(a[0], a[2]);
        Crew c = crews.get(p.id);
        if (c == null) {
            if (ticks % 10 != 0 || near > NEAR || p.men <= 0 || busy()) return;
            crews.put(p.id, c = of(p, a, f));
        }
        int living = c.living();
        if (near > FAR) {
            for (EntityFoe m : c.men) if (on(m) && far(m.posX, m.posZ) < NEAR) near = 0;
            if (near > FAR) {
                away(c);
                crews.remove(p.id);
                return;
            }
        }
        p.men = living;
        boolean walks = p.state == Party.State.WALK && p.held <= 0;
        double verge = p.state == Party.State.MEET && p.way != Party.Way.PASS ? 0 : Party.verge(others(p, a[0], a[2]));
        EntityPlayer by = null;
        for (EntityPlayer o : w.playerEntities) if (!o.isSpectator() && (by == null || c.far(o) < c.far(by))) by = o;
        boolean talks = (p.state == Party.State.MEET || p.state == Party.State.CLAIM) && p.way == Party.Way.BARGAIN;
        for (int i = 0; i < c.men.size(); i++) {
            EntityFoe m = c.men.get(i);
            if (!on(m)) continue;
            p.place(i, s);
            // Whoever speaks for them goes to meet the other.
            double back = s[0] - (talks && m == c.first() ? 1.9 + s[0] : 0);
            p.spot(now + (walks ? Mind.MARCH : 0), back, s[1] + verge, a);
            if (m.march == null) m.march = new double[5];
            m.march[0] = a[0];
            m.march[1] = a[1];
            m.march[2] = a[2];
            m.march[3] = a[3];
            m.march[4] = walks ? Party.PACE : 0;
            m.home(a[0], a[1], a[2], (float) a[3]);
            m.mind.job = p.errand == Party.Errand.COFFIN ? Motion.CARRY : talks && m == c.first() ? Motion.TALK : Motion.STAND;
            m.eyes = by != null && m.getDistanceSqToEntity(by) < 81 && m.facing(by.posX - m.posX, by.posZ - m.posZ) > -.2 ? by : null;
        }
        if (ticks % 20 != 0) {
            if (ticks % 4 == 0) speak(c, p, f, by);
            return;
        }
        // Once a second: what goes on, and whether the rest of it has to wait for that.
        boolean busy = false, behind = false;
        for (int i = 0; i < c.men.size(); i++) {
            EntityFoe m = c.men.get(i);
            if (!on(m)) continue;
            if (m.mind.at == Mind.At.FIGHT || m.mind.at == Mind.At.SEARCH || m.mind.at == Mind.At.FLEE) busy = true;
            if (Math.hypot(m.posX - m.homeX, m.posZ - m.homeZ) > 7) behind = true;
        }
        if (c.angry()) {
            if (!c.foes && !posing(c)) q.struck(p);
            calm(c, busy);
        }
        boolean draws = p.way == Party.Way.DRAW && (p.state == Party.State.MEET || p.state == Party.State.CLAIM);
        Crew o = draws ? p.state == Party.State.MEET ? crews.get(p.with) : posts.get(Party.hold(p.to)) : null;
        boolean both = o != null && o.living() > 0 && living > 0;
        // A word first, and then they go for each other.
        if (draws && both && p.since >= 3) {
            fight(c, o);
            runs(c, o, p);
            runs(o, c, null);
            busy = true;
        } else if (!draws || !both) peace(c);
        if (draws && o != null && c.fought && living > 0 && o.living() == 0) won(c, o, by, f);
        if (busy || behind) p.held = 2;
    }

    private Crew of(Party p, double[] a, Facts f) {
        Crew c = p.errand == Party.Errand.HOME ? idle(p.house, a[0], a[2]) : null;
        // However many are left of them, those are the ones who go home.
        if (c != null) p.men = Math.min(p.men, c.men.size());
        else c = new Crew(p.house);
        c.p = p;
        c.h = null;
        boolean hostile = q.regard(p.house) <= -2 && !p.errand.mild();
        if (c.men.isEmpty()) c.foes = hostile;
        double[] s = new double[2];
        while (c.men.size() > p.men) {
            EntityFoe m = c.men.remove(c.men.size() - 1);
            strays.add(m);
        }
        for (int i = c.men.size(); i < p.men; i++) {
            p.place(i, s);
            p.spot(at(p), s[0], s[1], a);
            put(c, i, a[0], a[1], a[2], a[3], hostile);
        }
        return c;
    }

    private void fight(Crew c, Crew o) {
        for (Crew x : new Crew[]{c, o}) {
            x.fought = true;
            for (EntityFoe m : x.men) if (on(m)) m.field = 24;
        }
    }

    private void peace(Crew c) {
        for (EntityFoe m : c.men) if (on(m) && m.field > 0) {
            m.field = 0;
            m.mind.go(Mind.At.HOME);
        }
    }

    /** The last of them has seen enough. */
    private void runs(Crew c, Crew from, Party p) {
        EntityFoe m = c.first();
        if (c.living() != 1 || c.men.size() < 2 || from.living() < 2 || m.health01() > .75f || m.mind.at == Mind.At.FLEE) return;
        double[] a = new double[4];
        if (p != null) p.track.at(Math.max(0, p.at - 46), a);
        else {
            double r = w.rand.nextDouble() * 6.28;
            a[0] = m.posX + Math.cos(r) * 46;
            a[2] = m.posZ + Math.sin(r) * 46;
        }
        m.field = 0;
        m.march = null;
        c.men.set(c.men.indexOf(m), null);
        strays.add(m);
        m.runOff(from.first(), a[0], Ways.floor(w, a[0], m.posY + 8, a[2], 30), a[2], () -> {
        });
    }

    /** It is over, and they are still standing. Whoever of us had a hand in it on their side is thanked. */
    private void won(Crew c, Crew lost, EntityPlayer by, Facts f) {
        c.fought = false;
        boolean ours = lost.p != null ? lost.p.is(Party.STRUCK) : lost.cross > 0;
        boolean friend = ours && by != null && c.far(by) < 26 && !c.angry() && (c.p != null ? q.helped(c.p) : help(c.h));
        say(c, Lines.of(friend ? "thanks" : "won", c.house, w.rand.nextInt(9)), 120);
        if (friend) for (EntityPlayer p : w.playerEntities) if (p instanceof EntityPlayerMP && c.far(p) < 30) Foes.spill((EntityPlayerMP) p, c.first().posX, c.first().posY + 1, c.first().posZ, 22 + w.rand.nextInt(10));
    }

    private boolean help(Hold h) {
        if (h != null) q.helped(h);
        return h != null;
    }

    /** Whether whoever they are after wears the coat of the Leavings: then it is those who are blamed for it. */
    private static boolean posing(Crew c) {
        if (c.house != House.LEAVINGS) for (EntityFoe m : c.men) if (on(m) && !m.peaceful() && m.mind.target instanceof EntityPlayerMP && Inside.passes((EntityPlayerMP) m.mind.target)) return true;
        return false;
    }

    /** Nobody of ours is there to be angry with any more. */
    private void calm(Crew c, boolean busy) {
        c.cross = busy ? 200 : Math.max(0, c.cross - 20);
        if (busy || c.cross > 0) return;
        if (q.regard(c.house) <= -2) return;
        c.foes = false;
        for (EntityFoe m : c.men) if (on(m) && !m.peaceful()) m.atPeace();
    }

    private void strays() {
        for (Iterator<Crew> i = loose.iterator(); i.hasNext(); ) {
            Crew c = i.next();
            boolean seen = false;
            for (EntityFoe m : c.men) if (on(m)) {
                if (m.field > 0) m.field = 0;
                if (far(m.posX, m.posZ) < 60) seen = true;
            }
            if (seen && c.living() > 0) continue;
            away(c);
            i.remove();
        }
        for (Iterator<EntityFoe> i = strays.iterator(); i.hasNext(); ) {
            EntityFoe m = i.next();
            if (on(m) && far(m.posX, m.posZ) < (m.mind.at == Mind.At.FLEE ? 60 : 34)) continue;
            m.setDead();
            i.remove();
        }
    }

    // ---- at a holding

    /** Where the so-manieth of those who have it stands when nothing is the matter: at the fire, by the pole, and where he can see the road. */
    public static double[] stand(Hold h, int i) {
        double a = Math.toRadians(h.yaw()), fx = -Math.sin(a), fz = Math.cos(a), ahead = i == 0 ? 2.3 : i == 1 ? .4 : i == 2 ? 4.2 : 3.7, right = i == 0 ? 1.5 : i == 1 ? -1.6 : i == 2 ? -1 : 1.3;
        double x = h.x() + fx * ahead - fz * right, z = h.z() + fz * ahead + fx * right;
        // The one at the fire looks into it, which is two steps before the pole.
        double yaw = i == 0 ? Math.toDegrees(Math.atan2(-(h.x() + fx * 2.3 - x), h.z() + fz * 2.3 - z)) : h.yaw();
        return new double[]{x, h.y(), z, yaw, 0};
    }

    private void post(Hold h, Facts f) {
        Crew c = posts.get(h);
        double near = far(h.x(), h.z());
        if (c == null) {
            double was = seen[h.ordinal()];
            seen[h.ordinal()] = near;
            if (near > NEAR || q.guard(h) <= 0 || Quarrel.hush(f) || busy() || Holds.fallen(q.has(h), f)) return;
            c = idle(q.has(h), h.x(), h.z());
            if (c == null) c = new Crew(q.has(h));
            c.p = null;
            c.h = h;
            if (c.men.isEmpty()) c.foes = q.regard(c.house) <= -2;
            for (int i = c.men.size(); i < q.guard(h); i++) {
                // Whoever comes to make up their number comes when nobody looks.
                if (i > 0 && near < 30 && was < NEAR) break;
                double[] s = stand(h, i);
                put(c, i, s[0], s[1], s[2], s[3], q.regard(c.house) <= -2);
            }
            posts.put(h, c);
        }
        seen[h.ordinal()] = near;
        if (near > FAR) {
            q.left(h, c.living());
            away(c);
            posts.remove(h);
            return;
        }
        if (ticks % 20 == 0) q.left(h, c.living());
    }

    private void man(Crew c, Facts f) {
        Party to = null;
        for (Party p : q.parties) if (p.state == Party.State.CLAIM && p.to.equals(c.h.id) && crews.containsKey(p.id)) to = p;
        double[] a = new double[4];
        EntityPlayer by = null;
        for (EntityPlayer o : w.playerEntities) if (!o.isSpectator() && (by == null || c.far(o) < c.far(by))) by = o;
        boolean talks = to != null && to.way == Party.Way.BARGAIN;
        for (int i = 0; i < c.men.size(); i++) {
            EntityFoe m = c.men.get(i);
            if (!on(m)) continue;
            double[] s = stand(c.h, i);
            if (to != null) {
                // Out on the road, before those who have come for it.
                to.track.at(to.track.far, a);
                double r = Math.toRadians(a[3]), back = m == c.first() ? talks ? -1.4 : 0 : 1.7, right = m == c.first() ? -.5 : i % 2 == 0 ? .9 : -1.8;
                s = new double[]{a[0] - Math.sin(r) * back - Math.cos(r) * right, a[1], a[2] + Math.cos(r) * back - Math.sin(r) * right, a[3] + 180, 0};
            }
            m.march = s;
            m.home(s[0], s[1], s[2], (float) s[3]);
            m.mind.job = to != null ? talks && m == c.first() ? Motion.TALK : Motion.STAND : i == 0 ? Motion.SIT : Motion.STAND;
            m.eyes = to != null ? null : by != null && m.getDistanceSqToEntity(by) < 81 && m.facing(by.posX - m.posX, by.posZ - m.posZ) > -.2 ? by : null;
        }
        if (ticks % 4 == 0) speak(c, to, f, by);
        if (ticks % 20 != 0) return;
        boolean busy = false;
        for (EntityFoe m : c.men) if (on(m) && (m.mind.at == Mind.At.FIGHT || m.mind.at == Mind.At.SEARCH)) busy = true;
        if (c.angry()) {
            if (c.cross == 0 && busy && !c.foes && !posing(c)) q.struck(c.h);
            calm(c, busy);
        }
        Crew o = to == null ? null : crews.get(to.id);
        if (c.fought && c.living() > 0 && (o == null || o.living() == 0)) {
            peace(c);
            c.fought = false;
            say(c, Lines.of("won", c.house, w.rand.nextInt(9)), 120);
        } else if (to == null || to.way != Party.Way.DRAW) peace(c);
    }

    // ---- what they say

    private void say(Crew c, String words, int quiet) {
        EntityFoe f = c.first();
        if (f == null || words.isEmpty()) return;
        say(f, words);
        c.quiet = quiet / 4;
    }

    private void say(EntityFoe f, String words) {
        NBTTagCompound t = new NBTTagCompound();
        t.setInteger("who", f.getEntityId());
        t.setString("says", words);
        for (EntityPlayer p : w.playerEntities) if (p instanceof EntityPlayerMP && p.getDistanceSqToEntity(f) < 34 * 34) Wire.to((EntityPlayerMP) p, "quarrel", t);
    }

    /** Every fifth of a second: p is their own party if they are one, or whoever stands before their holding. */
    private void speak(Crew c, Party p, Facts f, EntityPlayer by) {
        if (c.quiet > 0) c.quiet--;
        if (c.first() == null) return;
        if (p != null && (p.state == Party.State.MEET || p.state == Party.State.CLAIM)) {
            // Who came speaks first, and who is asked answers; on the road it is whoever set out first.
            boolean asks = c.h == null && (p.state == Party.State.CLAIM || p.id < p.with);
            Party o = c.h == null && p.state == Party.State.MEET ? q.party(p.with) : null;
            String what = "";
            if (p.way == Party.Way.DRAW) what = asks ? p.since >= 1 ? "draw" : "" : p.since >= 2 ? "draw" : "";
            else if (p.way == Party.Way.BARGAIN) what = asks ? p.since >= 3 ? "terms" : "" : p.since >= 10 ? "yes" : "";
            else if (p.state == Party.State.CLAIM) what = asks ? p.since >= 2 && p.since < 5 ? "terms" : "" : p.since >= 7 ? "turned" : "";
            else if (o != null && o.errand == Party.Errand.COFFIN) what = "bow";
            else if (p.errand != Party.Errand.COFFIN) what = asks && p.since >= 1 ? "pass" : "";
            String key = what + p.id;
            if (what.isEmpty() || c.said.equals(key)) return;
            c.said = key;
            // What they would say to one of us is not what they say to one of those.
            List<String> any = Lines.of("pass");
            say(c, what.equals("pass") ? any.get(w.rand.nextInt(any.size())) : Lines.of(what, c.house, p.id), 120);
            return;
        }
        if (c.quiet > 0 || by == null || c.angry() || c.far(by) > 6.5) return;
        int r = q.regard(c.house), n = (c.p == null ? c.h.ordinal() + q.clock / 600 : c.p.id) + by.getName().hashCode();
        String words;
        boolean coat = Inside.passes((EntityPlayerMP) by);
        if (c.h != null && r >= 2 && !coat && gift(c, (EntityPlayerMP) by)) return;
        if (coat && (c.house == House.LEAVINGS || c.house == House.CROWN || c.house == House.MARROW)) words = Lines.of("coat", c.house, n);
        else if (r > 0 && w.rand.nextInt(3) > 0) words = Lines.of("like", c.house, n);
        else if (r < 0 && (c.p == null || !c.p.errand.mild())) words = Lines.of("cross", c.house, n);
        else if (c.h != null) words = Lines.of("hold", c.house, n);
        else words = Lines.of(c.p.errand == Party.Errand.TITHE || c.p.errand == Party.Errand.CLAIM ? "pass" : c.p.errand.name().toLowerCase(), c.house, n);
        EntityFoe who = null;
        for (EntityFoe m : c.men) if (on(m) && (who == null || m.getDistanceSqToEntity(by) < who.getDistanceSqToEntity(by))) who = m;
        if (who == null || words.isEmpty() || !who.mind.canSee(by)) return;
        say(who, words);
        // One of them, once; and not again for as long as one is likely to walk beside them.
        c.quiet = 400;
    }

    /** From time to time, from those who like us, by their fire. */
    private boolean gift(Crew c, EntityPlayerMP p) {
        NBTTagCompound g = Country.page(p, PAGE);
        String key = "gift." + c.house.name() + "." + p.getName();
        if (g.hasKey(key) && q.clock - g.getInteger(key) < 1500 || c.far(p) > 4) return false;
        g.setInteger(key, q.clock);
        say(c, Lines.of("gift", c.house, q.clock), 400);
        Foes.spill(p, c.first().posX, c.first().posY + 1, c.first().posZ, 24 + w.rand.nextInt(12));
        return true;
    }

    // ---- what we do

    private void asked(EntityPlayerMP p, NBTTagCompound t) {
        String what = t.getString("do");
        if (what.equals("take")) take(p, q.party(t.getInteger("id")));
        else if (what.equals("give")) give(p, t.getString("to"));
        else if (what.equals("hello")) {
            tell(p);
            haul(p, haul(p), false, false);
        }
    }

    /** What one has on one's back, or "". */
    private static String haul(EntityPlayerMP p) {
        return Hero.of(p).page(PAGE).getString("haul");
    }

    private void haul(EntityPlayerMP p, String what, boolean got, boolean free) {
        Hero.of(p).page(PAGE).setString("haul", what);
        NBTTagCompound t = new NBTTagCompound();
        t.setString("haul", what);
        t.setBoolean("got", got);
        t.setBoolean("free", free);
        Wire.to(p, "quarrel", t);
    }

    /** Whoever falls lets go of what was not his, and if those it came from are still about, it is back on their cart. */
    public static void fell(EntityPlayerMP p) {
        if (I == null) return;
        String had = haul(p);
        if (had.isEmpty()) return;
        I.haul(p, "", false, false);
        Party near = null;
        double best = 68, a[] = new double[4];
        for (Party it : I.q.parties) {
            if (!it.errand.cart || !it.load.isEmpty()) continue;
            it.spot(I.at(it), 0, 0, a);
            double far = Math.hypot(a[0] - p.posX, a[2] - p.posZ);
            if (far < best) {
                best = far;
                near = it;
            }
        }
        if (near != null) near.load = had;
        I.tell(null);
    }

    private void take(EntityPlayerMP p, Party it) {
        if (it == null || it.load.isEmpty() || !it.errand.cart) return;
        double[] a = new double[4];
        it.spot(at(it), it.cartBack(), .7, a);
        if (Math.hypot(a[0] - p.posX, a[2] - p.posZ) > 5.5 || Math.abs(a[1] - p.posY) > 4 || !haul(p).isEmpty()) return;
        Crew c = crews.get(it.id);
        EntityFoe sees = null;
        boolean coat = Inside.passes(p), theirs = coat && it.house == House.LEAVINGS;
        if (c != null) for (EntityFoe m : c.men) if (on(m) && m.mind.at != Mind.At.FIGHT && m.getDistanceToEntity(p) < 13 && (m.facing(p.posX - m.posX, p.posZ - m.posZ) > 0 || !p.isSneaking() && m.getDistanceToEntity(p) < 4) && m.mind.canSee(p)) sees = m;
        // One of their own fetches something from their own cart; and what one of Sorrel's does on the road is Sorrel's doing.
        String had = q.robbed(it, sees != null && !coat, coat && !theirs ? House.LEAVINGS : null);
        if (had.isEmpty()) return;
        haul(p, had, true, sees == null || theirs);
        if (theirs) {
            if (sees != null) say(sees, Lines.of("fetch", c.house, it.id));
        } else if (sees != null) {
            say(sees, Lines.of("caught", c.house, it.id));
            sees.provoke(p);
        }
        tell(null);
    }

    private void give(EntityPlayerMP p, String to) {
        String had = haul(p);
        if (had.isEmpty()) return;
        if (to.equals("inn")) {
            com.hoard.engine.land.Places.Place d = Hoard.places().one("door inn");
            if (d == null || p.getDistance(d.x, d.y, d.z) > 7) return;
            haul(p, "", false, false);
            Foes.spill(p, d.x, d.y + 1, d.z, 34);
            return;
        }
        Hold h = Party.hold(to);
        Crew c = h == null ? null : posts.get(h);
        if (c == null || c.first() == null || c.angry() || c.far(p) > 5) return;
        haul(p, "", false, false);
        q.brought(c.house);
        say(c, Lines.of("take", c.house, q.clock), 200);
        Foes.spill(p, c.first().posX, c.first().posY + 1, c.first().posZ, 18);
        tell(null);
    }

    // ---- telling the client

    private String now() {
        StringBuilder b = new StringBuilder();
        for (Party p : q.parties) b.append(p.id).append(p.state).append(p.way).append(p.load).append(p.men).append(p.held > 0);
        for (Hold h : Hold.values()) b.append(q.has(h));
        return b.toString();
    }

    private void tell(EntityPlayerMP only) {
        NBTTagCompound t = new NBTTagCompound();
        // Whoever reads what is on its way knows no more than what is on the road.
        t.setString("as", q.write().replaceFirst(";-?\\d+;", ";0;"));
        for (Party p : q.parties) {
            if (p.held > 0) t.setBoolean("held" + p.id, true);
            if (crews.containsKey(p.id)) t.setIntArray("real" + p.id, ids(crews.get(p.id)));
        }
        for (Crew c : posts.values()) t.setIntArray("post" + c.h.ordinal(), ids(c));
        t.setInteger("lap", ticks % 20);
        // Said again every second: whoever has just come in may have asked before there was anybody to answer.
        for (EntityPlayer p : w.playerEntities) if (p instanceof EntityPlayerMP && !haul((EntityPlayerMP) p).isEmpty()) t.setString("haul" + p.getName(), haul((EntityPlayerMP) p));
        sent = now();
        if (only != null) Wire.to(only, "quarrel", t);
        else Wire.toAll(w, "quarrel", t);
    }

    private static int[] ids(Crew c) {
        int[] l = new int[c.men.size()];
        for (int i = 0; i < l.length; i++) l[i] = on(c.men.get(i)) ? c.men.get(i).getEntityId() : -1;
        return l;
    }
}
