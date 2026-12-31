package com.hoard.game.client;

import com.hoard.engine.land.Places;
import com.hoard.engine.land.Vox;
import com.hoard.game.Hoard;
import com.hoard.game.foe.EntityFoe;
import com.hoard.game.world.HoardWorld;

import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.ISound;
import net.minecraft.client.audio.MovingSound;
import net.minecraft.client.audio.SoundHandler;
import net.minecraft.entity.Entity;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * Music and air. Knows by itself where we are and plays that place's piece, once through, then leaves the place to its own sounds for a
 * minute or two. It sees for itself when somebody is after us ({@link #fight} can say more), and is told of dragons with {@link #boss}.
 */
public final class Music {
    private static final List<Line> LINES = new ArrayList<Line>();
    private static String region, given, boss, forced;
    private static float fight, wanted, seen;
    private static int calmSince, restUntil = 60, bossGone = -10000;
    private static float eased, dip = 1, duck = 1, duckTo = 1;
    private static int duckUntil;

    private Music() {
    }

    // ---- what others say

    /** Where we are, if somebody knows better than the map: vale, town, wood, marsh, mountain, coast, cave, cathedral, or "" for no music at all. Null leaves it to the map. */
    public static void region(String name) {
        given = name;
    }

    /** How much danger: 0 none, .5 a scrap, 1 a battle. Say it again as it changes; it is let go of by saying 0. */
    public static void fight(float level) {
        wanted = MathHelper.clamp_float(level, 0, 1);
    }

    /** What it makes of that itself, or was told: 0 is peace. */
    static float danger() {
        return boss != null ? 1 : Math.max(wanted, seen);
    }

    /** hawthorn, dirge, kiln, vesper; null when it is over. */
    public static void boss(String dragon) {
        if (dragon == null && boss != null) bossGone = Client.ticks();
        boss = dragon;
    }

    /** The Rustwood and the vale have their birds back. */
    public static void spring(boolean come) {
        Air.spring = come;
    }

    /** Plays this above all else ("freed", "dawn", "dead", "title") until null, or for the ones that end, until they do. */
    public static void only(String piece) {
        if (piece == null && forced != null) restUntil = Client.ticks() + 100;
        forced = piece;
        if (piece != null) for (Line l : LINES) if (l.name.equals("music." + piece)) l.ended = false;
    }

    /** Holds music and air down to `to` (0 to 1) for this long: at once, and slowly back. The breath before a blow. */
    public static void duck(double seconds, double to) {
        duckTo = (float) to;
        duckUntil = Client.ticks() + (int) Math.round(seconds * 20);
    }

    /** A blow has landed: everything else steps back from it for a moment. how: .85 for a cut, .5 for something that breaks. */
    static void dip(float how) {
        dip = Math.min(dip, how);
    }

    // ---- every tick

    static void tick() {
        Minecraft mc = Minecraft.getMinecraft();
        int now = Client.ticks();
        if (now < duckUntil) duck = Math.max(duckTo, duck - .5f);
        else duck = Math.min(1, duck + .035f);

        dip = Math.min(1, dip + .055f);
        boolean here = HoardWorld.is(mc.theWorld) && mc.getRenderViewEntity() != null;
        String music = null, air = null;
        boolean once = false;
        float airLoud = 1;
        if (here) {
            if (now % 20 == 0 || region == null) look(mc.getRenderViewEntity());
            if (now % 10 == 0) seen = danger(mc.getRenderViewEntity());
            float d = Math.max(wanted, seen);
            if (d > 0) {
                fight = Math.max(d, fight - .004f);
                calmSince = now;
            } else if (now - calmSince > 50) fight = 0; // three breaths before we believe it
            if (forced != null) {
                music = forced;
                once = ends(forced);
            } else if (boss != null) music = "dragon." + boss;
            else if (fight > 0) music = "fight";
            else if (now - bossGone < 400) music = null;
            else {
                String r = given != null ? given : region;
                if (r != null && !r.isEmpty() && now >= restUntil) {
                    music = piece(r);
                    once = true;
                }
            }
            air = AIR.get(given != null && AIR.containsKey(given) ? given : region);
            airLoud = roofed ? .45f : 1;
            if ("cave".equals(air) || "cathedral".equals(air)) airLoud = 1;
            if (boss != null) airLoud *= .5f;
        } else if (mc.theWorld == null) {
            // Whoever left in the middle of a dragon does not want it at the front door, nor waiting for him when he comes back.
            if (!"title".equals(forced)) forced = null;
            boss = given = null;
            wanted = seen = fight = 0;
            music = "title";
        } else music = forced;

        // The pieces that tell something wait for the hush they are told in to be over, and then begin with their first note, not with a fade.
        boolean telling = forced != null && ends(forced);
        if (telling && now < duckUntil && !playing("music." + forced)) music = null;
        Line m = music == null ? null : line("music." + music, !once);
        if (telling && m != null && m.began == 0) {
            m.now = 1;
            duck = 1;
        }
        if (m != null && m.ended) {
            // Played through. Now the place itself, for as long again as it would take to miss it.
            m.ended = false;
            LINES.remove(m);
            m = null;
            if (forced != null) forced = null;
            restUntil = now + 900 + (int) (Math.random() * 1500);
        }
        Echo.tick(here);
        Air.tick(air, roofed, fight > 0 || boss != null, duck * (roofed ? .8f : 1));
        Line high = "fight".equals(music) && Noises.known("music.fight.high") ? line("music.fight.high", true) : null;
        if (high != null && m != null && high.began > 0 && m.began > 0 && high.began != m.began) high = null; // out of step: the small one does alone
        Line a = air == null ? null : line("air." + air, true);
        for (Iterator<Line> i = LINES.iterator(); i.hasNext(); ) {
            Line l = i.next();
            boolean on = l == m || l == a || l == high;
            // The same bars with everybody in them run beside the small fight all the time, so that either can take over from the other in the middle of a note.
            float full = high == null ? 0 : ease(fight * 2.5f - 1.2f);
            l.aim = !on ? 0 : l == a ? airLoud : l == high ? full : high != null ? 1 - full : 1;
            l.always = l == high || l == m && high != null;
            // A fight comes in at once and leaves slowly; places melt into one another.
            l.rate = l == m && (l.name.startsWith("music.fight") || l.name.startsWith("music.dragon")) ? .1f : l == high ? .1f : l.name.startsWith("air.") ? .012f : on ? .02f : music != null && (music.startsWith("fight") || music.equals("dead") || boss != null) ? .07f : .016f;
            l.keep(mc.getSoundHandler(), now);
            if (l.over(now)) i.remove();
        }
    }

    private static boolean playing(String name) {
        for (Line l : LINES) if (l.name.equals(name) && l.began > 0) return true;
        return false;
    }

    private static float ease(float to) {
        eased += MathHelper.clamp_float(MathHelper.clamp_float(to, 0, 1) - eased, -.02f, .04f);
        return eased;
    }

    private static boolean ends(String piece) {
        return piece.equals("freed") || piece.equals("dawn") || piece.equals("dead");
    }

    private static Line line(String name, boolean loop) {
        if (!Noises.known(name)) return null;
        for (Line l : LINES) if (l.name.equals(name)) return l;
        // Two streams that take turns on six channels: the oldest silent one makes room.
        if (LINES.size() >= 6) {
            Line o = null;
            for (Line l : LINES) if (l.aim == 0 && (o == null || l.now < o.now)) o = l;
            if (o == null) return null;
            o.stop();
            LINES.remove(o);
        }
        Line l = new Line(name, loop);
        LINES.add(l);
        return l;
    }

    // ---- where are we

    private static final Map<String, String> AIR = new HashMap<String, String>();
    private static boolean roofed;

    static {
        String[] m = {"vale", "vale", "downs", "vale", "mirrormere", "vale", "highwick", "town", "underwick", "town", "town", "town", "rustwood", "wood", "wood", "wood", "sorrow", "wood", "sallows", "marsh", "marsh", "marsh",
                "cold", "mountain", "mountain", "mountain", "westering", "coast", "coast", "coast", "cave", "cave", "cathedral", "cathedral"};
        for (int i = 0; i < m.length; i += 2) AIR.put(m[i], m[i + 1]);
    }

    private static String piece(String r) {
        if (r.equals("sorrow") || r.equals("cave") || r.equals("cathedral")) return null; // the lairs keep quiet until they are woken
        return AIR.containsKey(r) ? AIR.get(r) : r;
    }

    /** Everybody near who knows we are here, by how much there is of him. One goblin is a scrap; four, or one with a name, is a battle. */
    private static float danger(Entity me) {
        float all = 0;
        for (Object o : me.worldObj.loadedEntityList) {
            if (!(o instanceof EntityFoe)) continue;
            EntityFoe f = (EntityFoe) o;
            if (f.isDead || f.health() <= 0 || !f.knowsUs() || f.getDistanceSqToEntity(me) > 26 * 26) continue;
            if (f.boss()) return 1;
            all += .22f + Math.min(.5f, f.healthMost() / 500);
        }
        return Math.min(1, all);
    }

    /** The region whose circle we are deepest in; small ones win inside big ones. */
    private static void look(Entity e) {
        Places all = Hoard.places();
        String best = null;
        double deep = 1.25;
        for (Places.Place p : all.all) {
            boolean lair = p.name.equals("lair dirge") || p.name.equals("lair kiln");
            if (!lair && !p.name.startsWith("region ")) continue;
            double far = Math.hypot(e.posX - p.x, e.posZ - p.z), size = Math.max(p.size, lair ? 24 : 1), d = far / size;
            if (lair && Math.abs(e.posY - p.y) > 30) continue;
            // well inside something small counts for more than the middle of something big
            d *= d < 1 && size <= 60 ? .25 : 1;
            // and we do not leave a place until we have left it
            String n = lair ? p.name.equals("lair dirge") ? "cathedral" : "cave" : p.name.substring(7);
            if (n.equals(region)) d -= .12;
            if (d < deep) {
                deep = d;
                best = n;
            }
        }
        int over = 0;
        int x = MathHelper.floor_double(e.posX), y = MathHelper.floor_double(e.posY + 2), z = MathHelper.floor_double(e.posZ);
        for (int i = 0; i < 48 && y + i < 256; i++) {
            Vox v = Vox.of(Hoard.land().cell(x, y + i, z));
            if (v.solid && v != Vox.BARRIER) over++;
        }
        roofed = over > 0;
        if (over > 9 && !"cathedral".equals(best) && !"sorrow".equals(best)) best = "cave";
        if (best != null) region = best;
    }

    // ---- one stream

    private static final class Line {
        final String name;
        final boolean loop;
        Tune tune;
        /** Music sits this far under what it accompanies. */
        final float level;
        float now, aim, rate = .02f;
        int began, still;
        /** Goes on although nobody hears it, to stay in step. */
        boolean ended, always;

        Line(String name, boolean loop) {
            this.name = name;
            this.loop = loop;
            level = name.startsWith("music.fight") ? .56f : name.startsWith("music.dragon") ? .68f : name.startsWith("air.") ? 1 : name.equals("music.title") || ends(name.substring(6)) ? 1 : .75f;
        }

        void keep(SoundHandler h, int tick) {
            now += MathHelper.clamp_float(aim - now, -rate, rate);
            if (now > 0 || always) still = tick;
            if (tune != null && tick - began > 40 && !h.isSoundPlaying(tune)) {
                // Either it came to its end, or the player had the slider at nothing, or the sound was started afresh.
                if (!loop && tick - began > 600) ended = true;
                tune = null;
            }
            if (tune == null && (aim > 0 || always) && !ended && (began == 0 || tick - began > 40)) {
                tune = new Tune(name, loop, this);
                began = tick;
                h.playSound(tune);
            }
        }

        /** Silent for forty seconds: a scrap is not worth starting a tune again for, a journey is. */
        boolean over(int tick) {
            if (aim > 0 || now > 0 || always) return false;
            if (tune != null && tick - still < 800) return false;
            stop();
            return true;
        }

        void stop() {
            if (tune != null) Minecraft.getMinecraft().getSoundHandler().stopSound(tune);
            tune = null;
        }
    }

    private static final class Tune extends MovingSound {
        private final Line line;

        Tune(String name, boolean loop, Line line) {
            super(new ResourceLocation(Hoard.ID, name));
            this.line = line;
            repeat = loop;
            repeatDelay = 0;
            attenuationType = ISound.AttenuationType.NONE;
            pitch = 1;
            volume = .002f; // nothing at all would not be started
        }

        @Override
        public void update() {
            if (line.tune != this) donePlaying = true;
            float v = line.now * duck;
            volume = v * v * (3 - 2 * v) * line.level * dip;
        }
    }
}
