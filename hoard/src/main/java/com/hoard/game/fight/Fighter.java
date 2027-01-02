package com.hoard.game.fight;

import com.hoard.game.Deeds;
import com.hoard.game.foe.EntityFoe;
import com.hoard.game.hero.Hero;
import com.hoard.game.hero.Kit;
import com.hoard.game.net.Wire;
import com.hoard.game.world.HoardWorld;
import com.hoard.rpg.Armour;
import com.hoard.rpg.Charm;
import com.hoard.rpg.story.Wayside;
import com.hoard.rpg.Skill;
import com.hoard.rpg.Spell;

import net.minecraft.entity.Entity;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.BlockPos;

import java.util.HashMap;
import java.util.Map;

/** One of us in the middle of a fight, as the server has it: what is left in the arm and in the head, and what cannot touch us just now. */
public final class Fighter {
    public static final int HEALTH = 100;
    /** Ticks: how long after it goes up a guard is a perfect parry, or at least a parry; how long we are let alone after a blow. */
    static final int PERFECT = 4, PARRY = 7, MERCY = 12;
    /** Out of a hundred: what running takes in a tick while somebody is after us, and what comes back in one. */
    public static final float RUN = .8f, REST = 2.1f;
    private static final Map<String, Fighter> ALL = new HashMap<String, Fighter>();

    public final EntityPlayerMP p;
    public final Kit kit;
    public float focus, stamina = 100;
    /** When the egg may hatch again. */
    int cuckooAt;
    /** Ticks since it began to count; everything below is measured by it. */
    int now;
    boolean guard;
    int guardSince = -99, mercyUntil, winded, safeUntil, parried = -99, strained = -99, landed = -99;
    public boolean runs;
    boolean hunted;
    int freeUntil, lastCast = -999, stillFor, soakedUntil;
    /** Health lately lost that can still be won back, and until when. */
    float owed;
    int owedUntil;
    int blows, streak, fresh, stepped = -99, swung = -1;
    /** Until when fire that has just bitten does not bite again. */
    int burnt;
    boolean magpie, swapped;
    Blow.Prime taste = Blow.Prime.NONE;
    int tasteUntil;
    boolean rabbitGone;
    /** Flasks since we came in, for whoever counts. */
    private int drunk;
    final java.util.ArrayDeque<Spell> lately = new java.util.ArrayDeque<Spell>();
    private final com.hoard.rpg.Guarding guarding = new com.hoard.rpg.Guarding();
    /** The shield is out there somewhere, and the guard is no more than an arm. */
    boolean bare;
    final com.hoard.rpg.Ration ration = new com.hoard.rpg.Ration();
    final com.hoard.rpg.Casts casts = new com.hoard.rpg.Casts();
    /** Whom we have begun to finish, and until when that holds. */
    EntityFoe finishing;
    int finishingUntil;
    /** Ticks since we fell, or -1. */
    int dying = -1;
    /** Who did it, until it is told: when we wake, and not while we still lie there looking at him. */
    private String killer;
    /** On our knees and not out yet, or null; who did it; and the number of the friend we are pulling up, or -1. While we are down we count as dying, at its very beginning. */
    com.hoard.rpg.Down down;
    String by = "";
    int pulls = -1;
    private float sentFocus = -1, sentStamina = -1;
    private double lastX, lastZ;

    private Fighter(EntityPlayerMP p) {
        this.p = p;
        kit = Kit.load(p);
        NBTTagCompound t = Hero.of(p).page("fight");
        focus = t.getFloat("focus");
        rabbitGone = t.getBoolean("rabbit");
        p.getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(HEALTH);
        if (!t.getBoolean("begun")) {
            t.setBoolean("begun", true);
            p.setHealth(HEALTH);
        }
    }

    public static Fighter of(EntityPlayerMP p) {
        Fighter f = ALL.get(p.getName());
        if (f == null || f.p != p) {
            ALL.put(p.getName(), f = new Fighter(p));
            f.kit.changed();
        }
        return f;
    }

    static void forget() {
        ALL.clear();
    }

    /** Whether no friend is finishing that one already. */
    static boolean free(EntityFoe e, Fighter but) {
        for (Fighter f : ALL.values()) if (f != but && f.finishing == e && f.now < f.finishingUntil && !f.isDying()) return false;
        return true;
    }

    static void forget(net.minecraft.entity.player.EntityPlayer p) {
        ALL.remove(p.getName());
    }

    // ---- every tick

    void tick() {
        now++;
        p.getFoodStats().setFoodLevel(6);
        p.getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(.1301);
        p.stepHeight = 1.05f;
        p.extinguish();
        p.setAir(300);
        if (down != null) {
            Downs.tick(this);
            return;
        }
        if (dying >= 0) {
            if (++dying == 64) wake();
            return;
        }
        boolean moved = Math.abs(p.posX - lastX) + Math.abs(p.posZ - lastZ) > .02;
        lastX = p.posX;
        lastZ = p.posZ;
        stillFor = moved ? 0 : stillFor + 1;
        if (p.isInWater()) soakedUntil = now + 80;
        if (now % 10 == 0) hunted = hunted();
        if (runs && hunted && moved) {
            stamina = Math.max(0, stamina - RUN * (kit.wears(Charm.MOTHWING) ? .5f : 1));
            strained = now;
        }
        if (now - strained > 9 && now > winded) {
            float back = !guard ? REST : kit.wears(Charm.SNAIL) ? REST * .8f : 0;
            stamina = Math.min(100, stamina + back);
        }
        if (kit.wears(Armour.CHANDLER) && stillFor > 20) fill(.6f);
        if (kit.weapon().family == com.hoard.rpg.Family.STAFF) fill(.16f);
        if (now > owedUntil) owed = 0;
        if (p.posY < -10) fell(null);
        // The moment a free spell is free no longer, or the hand would still believe it.
        if (Math.abs(sentFocus - focus) > .4f || freeUntil > 0 && now == freeUntil || Math.abs(sentStamina - stamina) > .9f || now % 40 == 0) vigour();
    }

    void vigour() {
        sentFocus = focus;
        sentStamina = stamina;
        NBTTagCompound t = new NBTTagCompound();
        t.setFloat("f", focus);
        t.setFloat("s", stamina);
        t.setFloat("o", now > owedUntil ? 0 : owed);
        t.setInteger("free", Math.max(0, freeFor()));
        t.setBoolean("rabbit", rabbitGone);
        Wire.to(p, "vigour", t);
        Hero.of(p).page("fight").setFloat("focus", focus);
    }

    /** Ticks for which the next spell costs nothing. */
    int freeFor() {
        if (kit.wears(Charm.BUTTON) && now - lastCast > 160) return 20;
        return freeUntil - now;
    }

    // ---- what fills and empties

    public void fill(float much) {
        focus = Math.max(0, Math.min(100, focus + much));
    }

    public void heal(float much) {
        if (dying < 0) p.setHealth(Math.min(p.getMaxHealth(), p.getHealth() + much));
    }

    /** Just come in, or not in yet: nothing touches us, nothing notices us, and it is never with one foot in the grave. */
    public void settle(int ticks) {
        mercyUntil = settledAt = now + ticks;
        if (dying < 0 && p.getHealth() < p.getMaxHealth() * .4f) p.setHealth(p.getMaxHealth() * .4f);
    }

    private int settledAt;

    public boolean settling() {
        return now < settledAt;
    }

    /** In the middle of a cloud of steam, until then. */
    int hiddenUntil;

    /** In the very moment the cloud goes up. */
    public boolean vanishing() {
        return hiddenUntil - now > com.hoard.rpg.Mix.HIDDEN - 8;
    }

    /** Whether nobody who does not already have hold of us can make us out. */
    public boolean unseen() {
        return settling() || now < hiddenUntil;
    }

    /** Whether anybody is after us. Out on the road running costs nothing. */
    private boolean hunted() {
        for (Object o : p.worldObj.loadedEntityList) if (o instanceof com.hoard.game.foe.EntityFoe && !((com.hoard.game.foe.EntityFoe) o).isDead && ((com.hoard.game.foe.EntityFoe) o).knowsUs() && ((com.hoard.game.foe.EntityFoe) o).getDistanceToEntity(p) < 30) return true;
        return false;
    }

    /** Nothing touches us: in the middle of a last blow. */
    boolean safe() {
        return now < safeUntil;
    }

    /** again: it only comes back behind a blow, without having been asked for anew. */
    void guard(boolean up, boolean again, boolean bare) {
        if (up && !guard) guardSince = guarding.up(now, again, parried);
        guard = up;
        this.bare = bare;
    }

    void drink() {
        if (kit.flasks <= 0 || dying >= 0) return;
        if (!Wayside.stays(kit.wears(Charm.CORK), ++drunk)) kit.flasks--;
        kit.changed();
        // With the broth in it, from whoever was brought the letter about closing time.
        heal(com.hoard.game.hero.Story.of(p).tale.step("soup") < 0 ? 55 : 45);
        if (kit.wears(Charm.YESTERDAY)) mercyUntil = Math.max(mercyUntil, now + 36);
        if (kit.wears(Charm.KETTLE)) Combat.around(this, p.posX, p.posY + 1, p.posZ, 4.5, "kettle", 6, 34, 12, null);
    }

    // ---- falling, and getting up

    /** Our health is gone. */
    void fell(Entity by) {
        if (dying >= 0) return;
        if (kit.wears(Charm.RABBIT) && !rabbitGone && p.posY > 0) {
            rabbitGone = true;
            Hero.of(p).page("fight").setBoolean("rabbit", true);
            p.setHealth(1);
            mercyUntil = now + 40;
            NBTTagCompound t = new NBTTagCompound();
            t.setString("what", "rabbit");
            Wire.to(p, "luck", t);
            return;
        }
        p.setHealth(1);
        dying = 0;
        // Written down, or leaving the game while we lie there would undo it.
        Hero.of(p).page("fight").setBoolean("fell", true);
        guard = false;
        if (!Downs.begin(this, by)) die(by == null ? "" : by.getName());
    }

    void die(String by) {
        com.hoard.game.foe.Parties.fell(p);
        NBTTagCompound t = new NBTTagCompound();
        t.setString("by", by);
        Wire.to(p, "die", t);
        killer = by;
    }

    /** At the last hearth, with everything but our pride. */
    void wake() {
        dying = -1;
        NBTTagCompound t = Hero.of(p).page("fight");
        // Or whoever it was left the game while lying there, and nobody knows any more what did it.
        if (killer == null && t.getBoolean("fell")) killer = "";
        t.removeTag("fell");
        double x, y, z;
        float yaw = t.getFloat("yaw");
        if (t.hasKey("x")) {
            x = t.getDouble("x");
            y = t.getDouble("y");
            z = t.getDouble("z");
            // The land may have been made anew since.
            y = com.hoard.game.foe.Ways.floor(p.worldObj, x, y, z, 6) + .05;
        } else {
            BlockPos s = HoardWorld.start();
            x = s.getX() + .5;
            y = s.getY() + .1;
            z = s.getZ() + .5;
            yaw = com.hoard.game.Hoard.places().one("start").yaw;
        }
        p.playerNetServerHandler.setPlayerLocation(x, y, z, yaw, 0);
        p.fallDistance = 0;
        p.motionX = p.motionY = p.motionZ = 0;
        restore();
        mercyUntil = now + 60;
        Wire.to(p, "wake", null);
        if (killer == null) return;
        String by = killer;
        killer = null;
        Deeds.tell(p, Deeds.DIED, by);
    }

    /** Back there because we ask for it: out of a hole that nobody has found yet. Not out of a fight, and it mends nothing. */
    void home() {
        if (down != null || isDying()) return;
        // Out over the sea there is no hearth to go back to but by the beach.
        boolean sea = com.hoard.rpg.Beaten.outAtSea(p.posX);
        if (sea || hunted()) {
            NBTTagCompound t = new NBTTagCompound();
            t.setBoolean("sea", sea);
            Wire.to(p, "stay", t);
            return;
        }
        float health = p.getHealth(), breath = stamina;
        int flasks = kit.flasks;
        boolean gone = rabbitGone;
        p.mountEntity(null);
        wake();
        p.setHealth(health);
        stamina = breath;
        kit.flasks = flasks;
        rabbitGone = gone;
        if (gone) Hero.of(p).page("fight").setBoolean("rabbit", true);
        kit.changed();
    }

    private void restore() {
        p.setHealth(p.getMaxHealth());
        stamina = 100;
        owed = 0;
        rabbitGone = false;
        Hero.of(p).page("fight").removeTag("rabbit");
        kit.flasks = kit.flasksMost;
        kit.changed();
        vigour();
    }

    /** This is where we wake next time. */
    public void camp(double x, double y, double z, float yaw) {
        NBTTagCompound t = Hero.of(p).page("fight");
        t.setDouble("x", x);
        t.setDouble("y", y);
        t.setDouble("z", z);
        t.setFloat("yaw", yaw);
    }

    /** Sits down at a hearth: whole again, flasks filled, and this is where we wake next time. */
    public void rest(double x, double y, double z, float yaw) {
        camp(x, y, z, yaw);
        restore();
    }

    public boolean isDying() {
        return dying >= 0;
    }

    /** On our knees, where a friend can still pull us up, or null. */
    public com.hoard.rpg.Down down() {
        return down;
    }

    /** What a spell costs us now, or less than 0 if there is not that much Focus. */
    int cost(Spell s, float grown) {
        int c = Math.round(s.cost * (gift(s) ? grown - 1 : grown));
        return focus + .5f >= c ? c : -1;
    }

    /** Whether the spell itself is free. What it has grown by never is. */
    private boolean gift(Spell s) {
        // It may have been free still when it left the hand.
        if (freeFor() > 0 || freeUntil > 0 && freeFor() > -6) return true;
        return kit.knows(Skill.WEAVE) && lately.size() == 2 && !lately.contains(s) && lately.peekFirst() != lately.peekLast();
    }

    boolean cast(Spell s, float grown) {
        grown = grown > 1 ? Math.min(2, grown) : 1;
        int c = cost(s, grown);
        if (c < 0) return false;
        boolean gift = gift(s), twice = !gift && focus > 98 && kit.knows(Skill.OVERFLOW);
        casts.cast(s, grown, twice, System.nanoTime() / 1e9);
        if (gift && lately.size() == 2) lately.clear();
        else {
            lately.addLast(s);
            if (lately.size() > 2) lately.removeFirst();
        }
        focus = Math.max(0, focus - c);
        freeUntil = 0;
        lastCast = now;
        if (kit.knows(Skill.AFTERTASTE)) {
            // One that leaves nothing does not take away what is still waiting.
            Blow.Prime left = s == Spell.LANCE || s == Spell.STARFALL ? Blow.Prime.BURNING : s == Spell.RIME || s == Spell.WARD ? Blow.Prime.CHILLED : s == Spell.CHAIN || s == Spell.HOOK ? Blow.Prime.CHARGED : Blow.Prime.NONE;
            if (left != Blow.Prime.NONE) {
                taste = left;
                tasteUntil = now + 100;
            }
        }
        if (s == Spell.WARD) Magic.ward(this, grown);
        if (s == Spell.DOUBLE) Second.send(this, grown, 0);
        vigour();
        return true;
    }
}
