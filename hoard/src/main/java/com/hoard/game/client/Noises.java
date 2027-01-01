package com.hoard.game.client;

import com.hoard.engine.land.Vox;
import com.hoard.game.Hoard;
import com.hoard.game.world.HoardWorld;
import com.hoard.game.world.LandBlock;

import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.ISound;
import net.minecraft.client.audio.ITickableSound;
import net.minecraft.client.audio.PositionedSound;
import net.minecraft.client.audio.SoundHandler;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ResourceLocation;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * Makes a sound, straight away, on the client. Names are as in docs/SOUNDS.md.
 *
 * The card plays 26 sounds at once, up to five of them loops that are not in our count (fire, river, fall, somebody off the road, the wind), and Minecraft lets a footstep push out a sword blow, so we keep the count ourselves: when it is full the
 * least of what is playing goes, and a blow never does.
 */
public final class Noises {
    private static final int MOST = 20;
    private static final List<One> PLAYING = new ArrayList<One>();
    private static final Map<String, Boolean> KNOWN = new HashMap<String, Boolean>();
    private static final Map<String, int[]> SAID = new HashMap<String, int[]>();

    private Noises() {
    }

    /** Out in the world. */
    public static void at(String name, double x, double y, double z, float volume, float pitch) {
        Entity e = Minecraft.getMinecraft().getRenderViewEntity();
        double far = e == null ? 0 : e.getDistance(x, y, z);
        if (far > 16 * Math.max(1, volume) + 2) return;
        if (!known(name) && known("near." + name)) {
            // Made only for our own ears: then it may at least be fainter from further off.
            play(new One("near." + name, (float) (Math.min(1, volume) * Math.max(0, 1 - far / 16)), pitch, 0, 0, 0, true, weight(name) - far / 16));
            return;
        }
        play(new One(name, volume, pitch, (float) x, (float) y, (float) z, false, weight(name) - far / (16 * Math.max(1, volume))));
    }

    /** Something a long way off: heard from the side it is on, and fainter evenly over `reach` blocks, where the game itself would let go after sixteen. */
    public static void far(String name, double x, double y, double z, float volume, double reach) {
        Entity e = Minecraft.getMinecraft().getRenderViewEntity();
        if (e == null) return;
        double dx = x - e.posX, dy = y - e.posY - e.getEyeHeight(), dz = z - e.posZ, far = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (far >= reach) return;
        double k = 40 / Math.max(.5, far);
        play(new One(name, (float) (volume * (1 - far / reach)), .97f + (float) Math.random() * .06f, (float) (e.posX + dx * k), (float) (e.posY + e.getEyeHeight() + dy * k), (float) (e.posZ + dz * k), true, weight(name) + .3));
    }

    public static void at(String name, Entity e, float volume, float pitch) {
        at(name, e.posX, e.posY + e.height * .6, e.posZ, volume, pitch);
    }

    /** In our own ears: menus, and what our own hands do. */
    public static void near(String name, float volume, float pitch) {
        if (known("near." + name)) {
            play(new One("near." + name, volume, pitch, 0, 0, 0, true, weight(name) + .5));
            return;
        }
        // One channel is placed by the game even when it is ours, so it is put well ahead of our eyes, where running does not swing it from ear to ear.
        Entity e = Minecraft.getMinecraft().getRenderViewEntity();
        if (e == null) play(new One(name, volume, pitch, 0, 0, 0, true, weight(name) + .5));
        else {
            net.minecraft.util.Vec3 v = e.getLook(1);
            play(new One(name, volume, pitch, (float) (e.posX + v.xCoord * 40), (float) (e.posY + e.getEyeHeight() + v.yCoord * 40), (float) (e.posZ + v.zCoord * 40), true, weight(name) + .5));
        }
    }

    /** A swing of ours that goes from ear to ear. kind is light, heavy, knife or staff; side is -1 when it goes to the left, 1 to the right, 0 for down the middle. */
    public static void swing(String kind, int side, float volume, float pitch) {
        String n = "swing." + kind;
        play(new Ours(n, volume, pitch, side, false, weight(n) + .5));
    }

    /**
     * What one weapon alone sounds like: "swing", "heavy", "hit", "hit.heavy", "draw", "idle" for every one of them, and what each has besides (docs/SOUNDS.md).
     * side as for a swing. "beam" and "fall" go on until hush, and the beam also stops by itself when nobody has asked for it for a fifth of a second.
     */
    public static void arm(String weapon, String what, int side, float volume, float pitch) {
        if (what.equals("light")) {
            // which candle, from 0 to 6: each has its own note
            what = "light." + Math.max(0, Math.min(6, side));
            side = 0;
        }
        String n = "arm." + weapon + "." + what;
        if (!known(n)) {
            if (what.equals("swing") || what.equals("heavy")) {
                com.hoard.rpg.Weapon w = com.hoard.rpg.Weapons.of(weapon);
                com.hoard.rpg.Family f = w == null ? com.hoard.rpg.Family.SWORD : w.family;
                if (f != com.hoard.rpg.Family.BOW) swing(f == com.hoard.rpg.Family.KNIVES ? "knife" : f == com.hoard.rpg.Family.STAFF ? "staff" : f == com.hoard.rpg.Family.GREAT || what.equals("heavy") ? "heavy" : "light", side, volume, pitch);
            }
            return;
        }
        if (what.equals("beam") || what.equals("fall")) {
            for (One o : PLAYING) if (o.name.equals(n) && o instanceof Ours && !((Ours) o).isDonePlaying()) {
                ((Ours) o).asked = System.nanoTime();
                return;
            }
            play(new Ours(n, volume, pitch, 0, true, 2.5));
            return;
        }
        if (what.equals("swing") || what.equals("heavy")) busy = Client.ticks();
        // The two of them click as the hands start, not where they arrive: that is the beat, and it is played by ear.
        if (weapon.equals("flintsteel") && what.equals("swing")) {
            clicks = !clicks;
            String c = clicks ? "arm.flintsteel.one" : "arm.flintsteel.two";
            play(new Ours(c, 1, 1, 0, false, 2.5));
        }
        play(new Ours(n, volume, pitch, side, false, weight(n) + .5));
    }

    /** Whatever of this weapon's was going round stops. */
    public static void hush(String weapon) {
        for (One o : PLAYING) if (o instanceof Ours && ((Ours) o).round && o.name.startsWith("arm." + weapon + ".")) ((Ours) o).asked = 0;
    }

    /** One foot of somebody's on whatever he is standing on. */
    public static void step(Entity e, float volume, float pitch) {
        String s = under(e);
        if (s == null) return;
        if (e == Minecraft.getMinecraft().getRenderViewEntity()) near("step." + s, volume, pitch);
        else at("step." + s, e.posX, e.posY, e.posZ, volume, pitch);
    }

    /** What it sounds like underfoot: grass, leaf, stone, wood, sand, snow, water, gravel, or null for nothing at all. */
    public static String under(Entity e) {
        if (e.isInWater()) return "water";
        Vox v = LandBlock.under(e);
        return v == null ? null : ground(v);
    }

    /** Whether a room of this rings. */
    static boolean hard(Vox v) {
        return "stone".equals(ground(v));
    }

    private static String ground(Vox v) {
        String n = v.name();
        switch (v) {
            case AIR: return null;
            case WATER: case WATERFALL: return "water";
            case LITTER: case COPPER: case NEEDLES: return "leaf";
            case GRAVEL: case SHINGLE: case RUT: case PATH: return "gravel";
            case SAND: case MUD: case PEAT: return "sand";
            default:
        }
        if (has(n, "SNOW")) return "snow";
        if (has(n, "LEAF", "BUSH", "THATCH", "HAY", "STRAW", "SACK", "BLOSSOM", "WILLOW_HANG")) return "leaf";
        if (has(n, "PLANK", "WOOD", "BARK", "TIMBER", "OAK", "BARREL", "ROOF", "BEAM", "FLOOR", "BOARD", "CRATE", "BOOKS", "SHAKE", "LADDER", "WHEEL", "CHART", "LOAVES")) return "wood";
        if (has(n, "RUBBLE", "ASH", "CINDER", "BONE")) return "gravel";
        if (has(n, "GRASS", "MEADOW", "SEDGE", "HEATH", "ALP", "DOWN", "MOSS", "DIRT", "ROOTS", "CLOTH", "LINEN", "RUG", "SOIL")) return n.equals("MOSSTONE") ? "stone" : "grass";
        return "stone";
    }

    private static boolean has(String name, String... any) {
        for (String a : any) if (name.contains(a)) return true;
        return false;
    }

    /** What was asked for and is not there, each said once. */
    private static final java.util.Set<String> MISSING = new java.util.HashSet<String>();

    /** Whether there is a sound of this name. */
    public static boolean known(String name) {
        Boolean b = KNOWN.get(name);
        if (b == null) {
            b = Minecraft.getMinecraft().getSoundHandler().getSound(new ResourceLocation(Hoard.ID, name)) != null;
            KNOWN.put(name, b);
        }
        return b;
    }

    /** How much would be missed. Three for what the hands feel, none for feet. */
    private static double weight(String name) {
        if (name.startsWith("hit.") || name.startsWith("parry") || name.startsWith("reckoning") || name.startsWith("break") || name.startsWith("guard") || name.equals("foe.glint") || name.equals("kill") || name.equals("hurt")) return 3;
        if (name.startsWith("step.") || name.endsWith(".step") || name.endsWith(".idle")) return 0;
        if (name.startsWith("arm.")) return name.contains(".hit") || name.endsWith(".slam") || name.endsWith(".toll") || name.endsWith(".clap") || name.endsWith(".spark") || name.endsWith(".nine") ? 3 : 2;
        if (name.endsWith(".alert") || name.endsWith(".attack") || name.endsWith(".roar") || name.endsWith(".die") || name.startsWith("spell.") || name.startsWith("swing.") || name.equals("erupt") || name.equals("shatter") || name.equals("arc")) return 2;
        return 1;
    }

    private static void play(One s) {
        SoundHandler h = Minecraft.getMinecraft().getSoundHandler();
        if (s.getVolume() <= .001f) return;
        if (!known(s.name)) {
            if (MISSING.add(s.name)) System.err.println("[hoard] no sound " + s.name);
            return;
        }
        // Not our own ticks: those stand still while a page stops the game, and then every sound would be at the same moment as the last.
        int now = (int) (System.currentTimeMillis() / 50 & 0x3FFFFFFF), same = 0;
        if (s.name.endsWith(".alert") || s.name.endsWith(".flee") || s.name.equals("foe.call")) {
            // A camp that wakes is two or three voices one after another, and then they have said it.
            int[] said = SAID.get(s.name);
            if (said == null) SAID.put(s.name, said = new int[]{-1000, 0});
            if (now - said[0] > 45 || now < said[0]) {
                said[0] = now;
                said[1] = 0;
            }
            if (++said[1] > 3) return;
        }
        One least = s;
        int many = 0;
        for (Iterator<One> i = PLAYING.iterator(); i.hasNext(); ) {
            One o = i.next();
            if (now - o.since > 3 && !h.isSoundPlaying(o)) {
                i.remove();
                continue;
            }
            many++;
            if (o.name.equals(s.name) && now - o.since <= 1) same++;
            // What has been going a while is mostly its own echo by now.
            if (o.worth(now) < least.worth(now)) least = o;
        }
        // A blow that goes through five of them is one louder blow, not five on top of each other.
        if (same >= 3) return;
        if (same > 0) s.softer(same == 1 ? .7f : .5f);
        if (many >= MOST) {
            if (least == s) return;
            h.stopSound(least);
            PLAYING.remove(least);
        }
        s.since = now;
        PLAYING.add(s);
        h.playSound(s);
        room(s.name.startsWith("near.") ? s.name.substring(5) : s.name);
    }

    /** Music and air make way: a hair for a cut, a breath for a parry, and before a reckoning there is nothing at all. */
    private static void room(String n) {
        if (n.equals("reckoning.start")) Music.duck(.62, 0);
        else if (n.equals("parry.perfect") || n.equals("break")) Music.duck(.32, .25);
        else if (n.equals("parry")) Music.duck(.15, .4);
        else if (n.equals("reckoning.end") || n.equals("kill") || n.equals("hit.critical")) Music.dip(.4f);
        else if (n.startsWith("arm.")) {
            if (n.endsWith(".slam") || n.endsWith(".clap") || n.endsWith(".toll") || n.equals("arm.longwait.loose") || n.startsWith("arm.patience.hit")) Music.dip(.45f);
            else if (n.endsWith(".hit.heavy")) Music.dip(.6f);
        } else if (n.endsWith(".heavy") || n.equals("hurt") || n.endsWith(".roar")) Music.dip(.55f);
        else if (n.startsWith("hit.") || n.equals("guard")) Music.dip(.8f);
    }

    private static class One extends PositionedSound {
        final String name;
        final double weight;
        int since;

        One(String name, float volume, float pitch, float x, float y, float z, boolean flat, double weight) {
            super(new ResourceLocation(Hoard.ID, name));
            this.name = name;
            this.weight = weight;
            this.volume = volume;
            this.pitch = pitch;
            xPosF = x;
            yPosF = y;
            zPosF = z;
            attenuationType = flat ? ISound.AttenuationType.NONE : ISound.AttenuationType.LINEAR;
        }

        void softer(float k) {
            volume *= k;
        }

        double worth(int now) {
            return weight - (now - since) * .05;
        }
    }

    /** What is in our own hands. It stays with our head however we turn, and a swing goes from one ear to the other while it lasts. */
    private static final class Ours extends One implements ITickableSound {
        final int side;
        final boolean round;
        final long began = System.nanoTime();
        long asked = began;
        boolean over;

        Ours(String name, float volume, float pitch, int side, boolean round, double weight) {
            super(name, volume, pitch, 0, 0, 0, true, weight);
            this.side = side;
            this.round = round;
            repeat = round;
            place();
        }

        @Override
        public void update() {
            place();
            if (!round) return;
            Entity e = Minecraft.getMinecraft().getRenderViewEntity();
            long since = System.nanoTime() - asked;
            if (e == null || e.isDead || asked == 0 || name.endsWith(".beam") && since > 200000000L || since > 6000000000L) {
                // two ticks to nothing, so that it does not snap shut
                volume *= .4f;
                if (volume < .06f) over = true;
            }
        }

        private void place() {
            Entity e = Minecraft.getMinecraft().getRenderViewEntity();
            if (e == null) return;
            // The blade is in front of us a tenth and a half of a second after it starts.
            double u = Math.max(-1, Math.min(1, (System.nanoTime() - began) / 1e9 * pitch / .15 - 1)), a = Math.toRadians(e.rotationYaw + side * u * 70);
            xPosF = (float) (e.posX - Math.sin(a) * 8);
            yPosF = (float) (e.posY + e.getEyeHeight());
            zPosF = (float) (e.posZ + Math.cos(a) * 8);
        }

        @Override
        public boolean isDonePlaying() {
            return over;
        }
    }

    // ---- what is in the hand, when nothing is happening

    private static int busy, quiet = 200;
    private static boolean clicks;

    /** Every weapon is a little restless. Once in a while, when there is nobody to fight and nothing to say, it is heard to be there. */
    private static void idle() {
        if (Client.ticks() - busy < 160 || Client.ticks() < busy || Music.danger() > .05f || Minecraft.getMinecraft().currentScreen != null) {
            quiet = Math.max(quiet, 120);
            return;
        }
        if (--quiet > 0) return;
        quiet = 300 + (int) (Math.random() * 500);
        com.hoard.rpg.Weapon w = Fight.I.weapon();
        if (w != null) arm(w.id, "idle", 0, 1, .95f + (float) Math.random() * .1f);
    }

    private static int beat;

    /** Our own, when there is little left of us and somebody is after the rest. */
    private static void heart() {
        float h = Mine.health() / Math.max(1, Mine.maxHealth());
        if (h <= 0 || h >= .25f || Mine.dying() || Music.danger() <= 0) beat = 0;
        else if (--beat <= 0) {
            beat = 15 + (int) (50 * h);
            near("heartbeat", .75f, 1);
        }
    }

    // ---- our own feet

    private static double lastX, lastZ, fell;
    private static boolean wasUp, wasWet;

    /** Once a tick: our own landings and splashes, which Minecraft would make for blocks it does not know. Steps come from Fight, with the sway of the view. */
    static void tick() {
        EntityPlayer p = Minecraft.getMinecraft().thePlayer;
        if (p == null || !HoardWorld.is(p.worldObj) || p.isDead) return;
        double dx = p.posX - lastX, dz = p.posZ - lastZ, went = Math.sqrt(dx * dx + dz * dz);
        lastX = p.posX;
        lastZ = p.posZ;
        boolean wet = p.isInWater(), up = !p.onGround && !wet && p.ridingEntity == null;
        idle();
        heart();
        if (went > 4) {
            // moved, not walked
            wasUp = up;
            wasWet = wet;
            fell = 0;
            return;
        }
        if (up) fell = Math.max(fell, p.fallDistance);
        if (wet && !wasWet && fell > 1.2) near("splash", (float) Math.min(1, .4 + fell * .1), 1);
        else if (!up && wasUp && fell > .9) {
            near("land", (float) Math.min(1, .35 + fell * .12), (float) (1.1 - Math.min(.25, fell * .02)));
            step(p, .9f, .9f);
        }
        if (!up) fell = 0;
        wasUp = up;
        wasWet = wet;
    }
}
