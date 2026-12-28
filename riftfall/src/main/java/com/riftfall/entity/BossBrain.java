package com.riftfall.entity;

import com.riftfall.core.City;
import com.riftfall.core.Shape;
import com.riftfall.net.Net;
import com.riftfall.run.RunPlayer;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumParticleTypes;

/**
 * Boss patterns. Each boss cycles through its attacks in shuffled order, never the same twice in a row, and adds
 * new ones in its second phase at half health. Every attack can be avoided by reading the floor.
 *
 * <p>The number of an attack goes to the client, and the body acts it out from there by the clock. The ticks here and those in
 * client/render/Bosses have to agree.
 *
 * <p>The Chef, the Queen and the Caretaker are in here. Every other boss is a class of its own that overrides the parts marked as its own.
 */
public class BossBrain extends MobBrain {
    protected static final int RED = 0xFF3A2A, STEEL = 0xE8E0C0, FIRE = 0xFF8020, LAMP = 0xFFD890;
    /** The change of phase is an attack like any other, except that nobody is aimed at. */
    public static final int CHANGE = 6, CHANGE_TICKS = 74;
    /** How far into it everybody is thrown back. */
    public static final int CHANGE_BLOW = 50;

    private static final float HALF = .5f;

    public int phase = 1;
    private int lastAttack = -1;
    private int swing;
    /** The share of its health a boss can lose at once. All of it takes half a minute at the least, and longer further down. */
    private static final float BURST = .14f;
    private float give;

    /** The mind that goes with the body. */
    static BossBrain of(EntityRiftMob mob) {
        switch (mob.kind) {
            case SWAN: return new SwanBrain(mob);
            case MATRON: return new MatronBrain(mob);
            case RESIDENTS: return new ResidentsBrain(mob);
            case TRAM: return new TramBrain(mob);
            case GROUNDSKEEPER: return new GroundskeeperBrain(mob);
            case PUMP: return new PumpBrain(mob);
            default: return new BossBrain(mob);
        }
    }

    public BossBrain(EntityRiftMob mob) {
        super(mob);
        cooldown = 15;
        give = BURST;
    }

    /** A strong build shortens the fight but never skips it, and nothing carries a boss past the middle in one go. */
    @Override
    public float bear(float amount) {
        float max = mob.getMaxHealth();
        // A tenth always tells, so that no blow lands for nothing.
        // An ultimate is what one saves up for: it goes through whole.
        float through = mob.unbraced ? amount : Math.min(amount, Math.max(give * max, amount * .1f));
        if (phase == 1) through = Math.min(through, Math.max(0, mob.getHealth() - max * HALF));
        if (!mob.unbraced) give = Math.max(0, give - through / max);
        return through;
    }

    protected double girth() {
        return ((EntityRiftBoss) mob).girth();
    }

    private String name() {
        return mob.kind.label.split(",")[0];
    }

    public void enrage() {
        if (phase == 2) return;
        phase = 2;
        ((EntityRiftBoss) mob).phase(2);
        // With the pact it comes in like this, and there is nothing to change from.
        if (mob.arriving > 0) return;
        begin(CHANGE, CHANGE_TICKS);
        cooldown = CHANGE_TICKS + 10;
        changing();
        // Its name is over its health already, and this is the best thing it does. The words come after.
        run.later(CHANGE_BLOW + 6, new Runnable() {
            @Override
            public void run() {
                if (!mob.isDead && mob.getHealth() > 0) run.caption("", changeLine(), RED);
            }
        });
        run.later(CHANGE_BLOW, new Runnable() {
            @Override
            public void run() {
                if (mob.isDead || mob.getHealth() <= 0) return;
                run.shockwave(mob.posX, mob.posZ, 7);
                com.riftfall.run.Cue.CHANGED.on(mob);
                run.jolt(mob.posX, mob.posZ, 1.4, 18);
                for (RunPlayer p : run.fighters()) {
                    double dx = p.entity().posX - mob.posX, dz = p.entity().posZ - mob.posZ, len = Math.max(.5, Math.sqrt(dx * dx + dz * dz));
                    if (len >= 8) continue;
                    double[] to = round(p.entity(), dx / len, dz / len);
                    run.knock(p.entity(), to[0], to[1], 1.3);
                }
            }
        });
    }

    /** Its own: what is heard while it changes. */
    protected void changing() {
        switch (mob.kind) {
            case GRAVEWARDEN:
                cue(1, "boss.chef.hurt", 2.4f, .7f);
                cue(26, "boss.rumble", 2, 1);
                cue(33, "boss.chef.door", 2.4f, 1);
                cue(CHANGE_BLOW - 4, "boss.chef.roar", 3, .8f);
                break;
            case FORGEMASTER:
                own("boss.queen.crash", 3, 1);
                cue(34, "boss.queen.boot", 2.6f, 1);
                cue(CHANGE_BLOW - 2, "boss.queen.scream", 3, 1);
                break;
            default:
                cue(2, "boss.care.shut", 2, .8f);
                cue(12, "boss.care.shut", 2, .7f);
                cue(24, "boss.care.knock", 3, .8f);
                cue(38, "boss.care.door", 3, .8f);
                cue(CHANGE_BLOW - 2, "boss.care.groan", 3, .8f);
        }
    }

    /** Its own: what is said of it as it does. */
    protected String changeLine() {
        switch (mob.kind) {
            case GRAVEWARDEN: return "Somebody has sent something back.";
            case FORGEMASTER: return "The Queen has stopped responding.";
            default: return "Come in. Look who is here.";
        }
    }

    // ---- coming and going

    /** Its own: called for every tick of the entrance, counting up from nothing. */
    protected void arriving(int t) {
        switch (mob.kind) {
            case GRAVEWARDEN:
                if (t == 2) own("boss.rumble", 2, 1.2f);
                if (t == 34) own("boss.chef.lid", 2.4f, 1);
                if (t == 58) own("boss.chef.door", 1.6f, 1.4f);
                if (t == 74) own("boss.chef.roar", 2.6f, 1.1f);
                if (t == 72) run.announce("", "Table for " + (run.fighters().size() == 1 ? "one" : count(run.fighters().size())) + ". You are the special.", City.VOICE);
                break;
            case FORGEMASTER:
                if (t >= 8 && t <= 50 && t % 6 == 2) own("boss.queen.blip", 1.6f, .7f + t * .012f);
                if (t == 56) own("boss.chef.door", 1.8f, .8f);
                if (t == 62) own("boss.queen.boot", 2.4f, 1);
                if (t == 84) own("boss.queen.scream", 2.4f, 1.2f);
                if (t == 72) run.announce("", "You are visitor number one. You are always number one.", City.VOICE);
                break;
            default:
                if (t == 8) own("boss.care.knock", 3, 1);
                if (t == 26) own("boss.care.door", 1.6f, 1.6f);
                if (t == 46) own("boss.rumble", 3, .7f);
                if (t > 46 && t < 96 && t % 10 == 6) own("boss.care.slam", 2, .7f + t * .003f);
                if (t == 98) own("boss.care.groan", 2.6f, 1);
                // It is not a stranger, and it does not speak to everybody at once.
                if (t == 70) tell("There you are, %n.", "You have been " + minutes() + " getting home.");
        }
    }

    private String minutes() {
        int m = Math.max(1, run.time / 1200);
        return m == 1 ? "one minute" : count(m) + " minutes";
    }

    protected static String count(int n) {
        String[] small = {"no", "one", "two", "three", "four", "five", "six", "seven", "eight", "nine", "ten", "eleven", "twelve"};
        return n < small.length ? small[n] : Integer.toString(n);
    }

    /** Its own: called for every tick of dying. By then the fight is over, so nothing can be left with it for later. */
    protected void dying(int t) {
        switch (mob.kind) {
            case GRAVEWARDEN:
                if (t == 2) own("boss.chef.hurt", 2.6f, .6f);
                if (t == 40) own("boss.chef.door", 2, .8f);
                if (t == 66) own("boss.chef.lid", 1.6f, .8f);
                break;
            case FORGEMASTER:
                if (t == 2) own("boss.queen.crash", 3, .8f);
                if (t == 52) own("boss.care.slam", 2.4f, .8f);
                if (t == 74) run.announce("", "It is now safe to turn off your Queen.", City.VOICE);
                break;
            default:
                if (t < 60 && t % 7 == 3) own("boss.care.shut", 2, 1.1f - t * .006f);
                if (t == 64) own("boss.rumble", 2.4f, .7f);
                if (t == 88) own("boss.care.door", 2, 1);
                if (t == 78) tell("", "Goodnight, %n. Mind the step.");
        }
    }

    /** To each of them by name. */
    protected void tell(String a, String b) {
        for (RunPlayer p : run.fighters()) {
            if (p.online() == null) continue;
            NBTTagCompound t = new NBTTagCompound();
            t.setString("a", a.replace("%n", p.name));
            t.setString("b", b.replace("%n", p.name));
            t.setInteger("color", a.isEmpty() ? City.VOICE : LAMP);
            Net.send(p.online(), Net.TITLE, t);
        }
    }

    protected void cue(int wait, final String s, final float volume, final float pitch) {
        run.later(wait, new Runnable() {
            @Override
            public void run() {
                if (!mob.isDead && mob.getHealth() > 0) own(s, volume, pitch);
            }
        });
    }

    /** Only ever staggered, and the marks on the floor stand. */
    @Override
    public void interrupted() {}

    @Override
    public void tick() {
        give = Math.min(BURST, give + 1 / (700f + 100 * run.act()));
        if (phase == 1 && mob.getHealth() <= mob.getMaxHealth() * HALF + .01f) enrage();
        if (swing > 0) swing--;
        super.tick();
        if (mob.ticksExisted % 3 == 0 && !aloft) for (RunPlayer p : run.fighters()) makeRoom(p.entity());
    }

    /** Which way to push somebody who ought to go this way. The nearer they are to the edge of the room, the more it is round and not out: some rooms have a drop there. */
    final double[] round(EntityPlayerMP p, double x, double z) {
        double cx = fight.centerX() - p.posX, cz = fight.centerZ() - p.posZ, d = Math.max(.1, Math.hypot(cx, cz));
        cx /= d;
        cz /= d;
        double out = -(x * cx + z * cz) * Math.max(0, Math.min(1, d / fight.arenaRadius() * 2 - .6));
        if (out <= 0) return new double[]{x, z};
        x += cx * out;
        z += cz * out;
        double l = Math.hypot(x, z);
        return l < .1 ? new double[]{-cz, cx} : new double[]{x / l, z / l};
    }

    /** Nobody gets to stand inside a boss, whichever of them walked into the other. */
    private void makeRoom(EntityPlayerMP p) {
        double dx = p.posX - mob.posX, dz = p.posZ - mob.posZ, d = Math.hypot(dx, dz), room = girth() + .5;
        if (d >= room || p.posY > mob.posY + mob.height || p.posY + 1.8 < mob.posY) return;
        if (d < .05) {
            dx = -Math.sin(Math.toRadians(mob.rotationYaw));
            dz = Math.cos(Math.toRadians(mob.rotationYaw));
            d = 1;
        }
        double[] to = round(p, dx / d, dz / d);
        p.motionX = to[0] * .32;
        p.motionZ = to[1] * .32;
        p.velocityChanged = true;
    }

    @Override
    protected void act(EntityPlayerMP p, double dist) {
        if (cooldown > 0) {
            roam(p, dist);
            return;
        }
        int options = attacks();
        int a;
        do a = rand.nextInt(options); while (a == lastAttack);
        lastAttack = a;
        cooldown = phase == 1 ? 76 : 58;
        // The last of them leaves less time between one thing and the next.
        if (mob.kind == MobKind.SOVEREIGN) cooldown -= 14;
        attack(a, p);
        move = a + 1;
        windupTotal = windup;
    }

    /** Its own: how many attacks it chooses between, from the first. */
    protected int attacks() {
        return phase == 1 ? 3 : 5;
    }

    /** Its own: what it does between attacks. */
    protected void roam(EntityPlayerMP p, double dist) {
        if (mob.kind == MobKind.SOVEREIGN) kite(p, dist, 4, 10);
        else chase(p, dist);
    }

    /** Its own: starts one of its attacks. It sets windup to how long it lasts, and may set cooldown to more or less than usual. */
    protected void attack(int a, EntityPlayerMP p) {
        switch (mob.kind) {
            case GRAVEWARDEN: chef(a, p); break;
            case FORGEMASTER: queen(a, p); break;
            default: caretaker(a, p);
        }
    }

    /** Its own: the sound of the short swing. */
    protected String swat() {
        return mob.kind == MobKind.GRAVEWARDEN ? "boss.chef.pan" : "boss.queen.stab";
    }

    /** Its own: the sound of each thing that lands in a rain. */
    protected String drop() {
        return mob.kind == MobKind.GRAVEWARDEN ? "boss.chef.pan" : "boss.drop";
    }

    /** Walks people down, with a short swing for anyone who stays at its feet. */
    protected void chase(EntityPlayerMP p, double dist) {
        follow(p, 1);
        // It may be wide, but it has to reach as far past its own sides as something narrow would.
        double wide = girth() - mob.width * .5;
        if (swing > 0 || cooldown < 12 || !near(p, dist, .3 + wide)) return;
        swing = 70;
        begin(0, 18);
        float yaw = faceTarget(p);
        strike(Shape.cone(mob.posX, mob.posZ, yaw, 3 + girth(), 60), 16, RED, .7f, .3);
        cue(12, swat(), 1.6f, 1);
        mob.swingItem();
    }

    protected void strike(final Shape s, int delay, int color, final float mul, final double knock) {
        run.telegraph(mob, s, delay, color, new Runnable() {
            @Override
            public void run() {
                if (mob.isDead || mob.getHealth() <= 0) return;
                run.hitPlayers(mob, s, mob.damage * mul, knock);
                run.burstShape(s, mob.kind == MobKind.FORGEMASTER ? EnumParticleTypes.FIREWORKS_SPARK : EnumParticleTypes.SMOKE_NORMAL);
            }
        });
    }

    protected void strikeLater(int wait, final Shape s, final int delay, final int color, final float mul, final double knock) {
        run.later(wait, new Runnable() {
            @Override
            public void run() {
                if (!mob.isDead) strike(s, delay, color, mul, knock);
            }
        });
    }

    // ---- The Head Chef: reads as a duel. Wide swings, a bite out of the floor, the cutlery drawer.

    private void chef(int a, EntityPlayerMP p) {
        float yaw = yawTo(mob.posX, mob.posZ, p.posX, p.posZ);
        switch (a) {
            case 0: { // Chopped twice: in front, then whoever went round the back
                windup = 40;
                face(yaw);
                strike(Shape.cone(mob.posX, mob.posZ, yaw, 7, 65), 20, RED, 1.2f, .6);
                strikeLater(18, Shape.cone(mob.posX, mob.posZ, yaw + 180, 7, 65), 18, RED, 1.2f, .6);
                own("boss.chef.say", 2, 1.1f);
                cue(19, "boss.chef.chop", 2, 1);
                cue(35, "boss.chef.chop", 2, .9f);
                break;
            }
            case 1: { // Goes down through the floor and comes up under somebody
                windup = 46;
                double[] t = clampToArena(p.posX, p.posZ);
                face(yaw);
                strike(Shape.circle(t[0], t[1], 4.5), 26, RED, 1.6f, 1);
                if (phase == 2) strikeLater(26, Shape.ring(t[0], t[1], 4.5, 9), 16, RED, 1.2f, .8);
                cue(8, "boss.chef.dive", 2, 1);
                soundAt(24, t[0], t[1], "boss.chef.bite", 2.4f, .9f);
                break;
            }
            case 2: { // The cutlery drawer, in a fan
                windup = 34;
                face(yaw);
                int n = phase == 1 ? 1 : 2;
                for (int i = -n; i <= n; i++) strike(Shape.line(mob.posX, mob.posZ, yaw + i * 28, 16, 1), 26 + Math.abs(i) * 4, STEEL, 1.1f, .4);
                cue(3, "boss.chef.drawer", 2, 1);
                cue(24, "boss.chef.cutlery", 2.2f, 1);
                break;
            }
            case 3: { // Order up
                windup = 25;
                for (int i = 0; i < 3 + run.fighters().size(); i++) fight.spawnRandom(i % 2 == 0 ? MobKind.HUSK : MobKind.BONE_ARCHER);
                cue(7, "boss.chef.pan", 2.2f, 1.2f);
                cue(14, "boss.chef.pan", 2.2f, 1.1f);
                run.announce("", "Service!", City.VOICE);
                cooldown = 70;
                break;
            }
            default: // Everything on the top shelf
                rain(STEEL, 10, 2.4, 26);
                own("boss.chef.roar", 2, 1.2f);
        }
    }

    // ---- The Queen: rings that roll outwards and lines that stay live. In and out rather than side to side.

    private void queen(int a, EntityPlayerMP p) {
        float yaw = yawTo(mob.posX, mob.posZ, p.posX, p.posZ);
        switch (a) {
            case 0: { // Plugs herself in
                windup = 50;
                double x = mob.posX, z = mob.posZ;
                strike(Shape.circle(x, z, 4), 22, RED, 1.5f, 1);
                strikeLater(10, Shape.ring(x, z, 4, 8), 24, FIRE, 1.1f, .6);
                strikeLater(22, Shape.ring(x, z, 8, 12), 24, FIRE, 1.1f, .6);
                if (phase == 2) strikeLater(34, Shape.circle(x, z, 6), 22, RED, 1.4f, 1);
                own("boss.queen.say", 2, .8f);
                cue(20, "boss.queen.zap", 2.4f, .8f);
                cue(33, "boss.queen.zap", 1.8f, 1);
                cue(45, "boss.queen.zap", 1.6f, 1.2f);
                break;
            }
            case 1: { // Lets the staff out
                windup = 30;
                int shots = phase == 1 ? 7 : 11;
                own("boss.queen.say", 2, 1.3f);
                for (int v = 0; v < (phase == 1 ? 1 : 2); v++) {
                    final int half = shots / 2, shift = v * 7;
                    final EntityPlayerMP t = p;
                    run.later(14 + v * 14, new Runnable() {
                        @Override
                        public void run() {
                            if (!ready()) return;
                            for (int i = -half; i <= half; i++) bolt(t, EntityRiftBolt.Style.BEE, .6, i * 14 + shift, mob.damage * .8f);
                            own("boss.queen.swarm", 2, 1);
                        }
                    });
                }
                break;
            }
            case 2: { // Four cables under the floor, and the floor over them
                windup = 34;
                for (int i = 0; i < 4; i++) {
                    final Shape s = Shape.line(mob.posX, mob.posZ, yaw + i * 90, 17, 1.6);
                    strike(s, 26, FIRE, 1.2f, .4);
                    final double rad = Math.toRadians(yaw + i * 90);
                    run.later(26, new Runnable() {
                        @Override
                        public void run() {
                            for (int d = 3; d < 16; d += 3) run.fireZone(null, s.x - Math.sin(rad) * d, s.z + Math.cos(rad) * d, 1.6, 70, mob.damage * .3f);
                        }
                    });
                }
                own("boss.queen.cable", 2, 1);
                cue(25, "boss.queen.zap", 2.4f, .7f);
                break;
            }
            case 3: { // Asks for more of them
                windup = 20;
                for (int i = 0; i < 4 + run.fighters().size(); i++) fight.spawnRandom(MobKind.EMBERLING);
                own("boss.queen.boot", 2, 1.3f);
                run.announce("", "Loading more.", City.VOICE);
                cooldown = 60;
                break;
            }
            default: // Dropped packets
                rain(FIRE, 12, 2.6, 28);
                own("boss.queen.say", 2.4f, 1);
        }
    }

    // ---- The Caretaker: the whole room at once. Safe places, lights, and the post.

    private void caretaker(int a, EntityPlayerMP p) {
        switch (a) {
            case 0: { // A house call
                double[] t = clampToArena(p.posX, p.posZ);
                mob.blinkNear(t[0], t[1], 5);
                float yaw = yawTo(mob.posX, mob.posZ, p.posX, p.posZ);
                face(yaw);
                windup = 26;
                strike(Shape.cone(mob.posX, mob.posZ, yaw, 9, 40), 20, LAMP, 1.3f, .5);
                if (phase == 2) strikeLater(20, Shape.circle(mob.posX, mob.posZ, 5), 16, LAMP, 1.3f, .8);
                own("boss.care.slam", 2.2f, 1);
                cue(19, "boss.care.slam", 2.6f, .7f);
                break;
            }
            case 1: { // The post
                windup = 70;
                final int arms = phase == 1 ? 3 : 5;
                own("boss.care.groan", 2, 1.2f);
                for (int i = 0; i < 20; i++) {
                    final int step = i;
                    run.later(8 + i * 3, new Runnable() {
                        @Override
                        public void run() {
                            if (!ready()) return;
                            for (int k = 0; k < arms; k++) spiralBolt(step * 11 + k * 360.0 / arms);
                            if (step % 2 == 0) own("boss.care.flap", 1.4f, .9f + step * .02f);
                        }
                    });
                }
                break;
            }
            case 2: { // Looks for you with the lights
                windup = 60;
                final float start = rand.nextInt(360);
                int sweeps = phase == 1 ? 3 : 5;
                for (int i = 0; i < sweeps; i++) {
                    for (int k = 0; k < 4; k++)
                        strikeLater(i * 13, Shape.line(mob.posX, mob.posZ, start + i * 20 + k * 90, 20, 1.1), 22, LAMP, .9f, .3);
                    cue(i * 13 + 21, "boss.care.lamp", 2, 1 + i * .06f);
                }
                own("boss.care.groan", 2, 1);
                break;
            }
            case 3: { // Lights out: there is one lamp left on
                windup = 60;
                double angle = rand.nextDouble() * Math.PI * 2, r = fight.arenaRadius() * .5;
                double x = fight.centerX() + Math.cos(angle) * r, z = fight.centerZ() + Math.sin(angle) * r;
                strike(Shape.ring(x, z, 4, 40), 56, LAMP, 2.2f, 0);
                run.announce("", "Lights out. Find the lamp!", City.VOICE);
                own("boss.care.shut", 3, .6f);
                cue(6, "boss.care.shut", 3, .5f);
                cue(54, "boss.care.groan", 3, .7f);
                cooldown = 70;
                break;
            }
            default: // Puts out the street furniture
                rain(LAMP, 14, 2.6, 24);
                own("boss.care.groan", 2.4f, .9f);
        }
    }

    private void spiralBolt(double deg) {
        double r = Math.toRadians(deg);
        EntityRiftBolt b = new EntityRiftBolt(mob.worldObj, run, EntityRiftBolt.Style.LETTER, mob, null, mob.damage * .7f);
        b.setPosition(mob.posX, fight.floorY(mob.posX, mob.posZ) + 1.1, mob.posZ);
        b.launch(Math.cos(r) * .36, 0, Math.sin(r) * .36);
        mob.worldObj.spawnEntityInWorld(b);
    }

    /** Scattered impacts, half of them aimed at players so standing still is never the answer. */
    protected void rain(int color, int count, double radius, int delay) {
        windup = 40;
        for (int i = 0; i < count; i++) {
            double x, z;
            if (i % 2 == 0 && !run.fighters().isEmpty()) {
                RunPlayer t = run.fighters().get(rand.nextInt(run.fighters().size()));
                x = t.entity().posX + rand.nextGaussian() * 2;
                z = t.entity().posZ + rand.nextGaussian() * 2;
            } else {
                double r = fight.arenaRadius();
                x = fight.centerX() + (rand.nextDouble() * 2 - 1) * r;
                z = fight.centerZ() + (rand.nextDouble() * 2 - 1) * r;
            }
            strikeLater(i * 4, Shape.circle(x, z, radius), delay, color, 1f, .4);
            soundAt(i * 4 + delay, x, z, drop(), 1.2f, .8f + rand.nextFloat() * .5f);
        }
    }

    protected void soundAt(int wait, final double x, final double z, final String s, final float volume, final float pitch) {
        run.later(wait, new Runnable() {
            @Override
            public void run() {
                if (!mob.isDead && mob.getHealth() > 0) mob.worldObj.playSoundEffect(x, fight.floorY(x, z) + 1, z, com.riftfall.Riftfall.ID + ":" + s, volume, pitch);
            }
        });
    }

    protected double[] clampToArena(double x, double z) {
        double r = fight.arenaRadius() - 1;
        return new double[]{
                Math.max(fight.centerX() - r, Math.min(fight.centerX() + r, x)),
                Math.max(fight.centerZ() - r, Math.min(fight.centerZ() + r, z))};
    }
}
