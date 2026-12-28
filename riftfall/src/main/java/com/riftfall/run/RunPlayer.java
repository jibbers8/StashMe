package com.riftfall.run;

import com.riftfall.Riftfall;
import com.riftfall.core.Boons;
import com.riftfall.core.Build;
import com.riftfall.core.City;
import com.riftfall.core.Ability;
import com.riftfall.core.Pact;
import com.riftfall.core.Patron;
import com.riftfall.core.PlayerClass;
import com.riftfall.core.Relic;
import com.riftfall.core.Relics;
import com.riftfall.core.Fx;
import com.riftfall.core.Boon;
import com.riftfall.core.Boons;
import com.riftfall.core.Rarity;
import com.riftfall.core.Stat;
import com.riftfall.core.Unlock;
import com.riftfall.core.Unlocks;
import com.riftfall.core.Weapon;
import com.riftfall.item.ItemRiftWeapon;
import com.riftfall.net.Net;

import com.riftfall.world.RiftTeleporter;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.ai.attributes.IAttributeInstance;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.potion.PotionEffect;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.EnumChatFormatting;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

/** One player's state inside a run. */
public final class RunPlayer {
    private static final UUID HEALTH_ID = UUID.fromString("5b1f6f3e-6f0f-4c80-9d25-0c1f8e6a1b01");
    private static final UUID SPEED_ID = UUID.fromString("5b1f6f3e-6f0f-4c80-9d25-0c1f8e6a1b02");
    private static final UUID KNOCK_ID = UUID.fromString("5b1f6f3e-6f0f-4c80-9d25-0c1f8e6a1b03");
    static final int DASH_COOLDOWN = 50;

    /** A reward that has been earned but not yet chosen. */
    static final class Pending {
        String type;
        Patron patron;
        /** Fixed on first viewing so closing the screen is not a free reroll. */
        List<String> options;

        Pending(String type, Patron patron) {
            this.type = type;
            this.patron = patron;
        }
    }

    public final Run run;
    public final UUID uuid;
    public final String name;
    public final Build build;
    Random rand = new Random();
    public final Arms arms = new Arms(this);

    int gold, rerolls, revives;
    float goldFraction;
    final Deque<Pending> pending = new ArrayDeque<Pending>();
    /** What could already be grown when the shift began, or null if nobody wrote it down; and that with what they have been told of since. */
    Set<String> before;
    final Set<String> told = new HashSet<String>();
    Choice choice;
    /** Offers from caches already opened this floor. */
    final Map<Integer, Choice> offers = new HashMap<Integer, Choice>();
    final Set<Integer> claimed = new HashSet<Integer>();
    final Map<Integer, Offers.Shelf> shelves = new HashMap<Integer, Offers.Shelf>();

    // Skills
    final int[] cooldown = new int[2];
    final int[] cooldownMax = {1, 1};
    float ult;
    int dashes, dashTimer;

    // Timed states, in ticks
    /** How much of being untouchable is owed to a dash, and how long nothing else can land after a blow has. */
    int slipping, mercy;
    int filtered;
    int invuln, undying, veil, ambush, rage, whirlwind, tempest, frenzyTicks, downTicks;
    boolean downed, sureCrit, momentum, undyingUsed, phoenixUsed;
    float revive;
    /** How long they have been inside something solid. */
    int buried;

    // Counters
    /** What of theirs has landed this tick, see Contact. */
    int contacts, contactAt = -1;
    int hitCount, frenzy, mask, stillTicks, nextShot, alight;
    int kills;
    float damageDone, vented;
    int ventedAt;
    /** What hit them last, and how hard. */
    String blame = "";
    float blameFor;
    float carriedHealth = -1;
    /** Where the feet were last put down. */
    private double lastX, lastZ;
    /** How much of the Packed Lunch has been eaten. */
    int stew;
    /** Packs grown since the last shift and not come across in this one yet, and hybrids that have been shown. */
    final Set<String> fresh = new java.util.LinkedHashSet<String>(), crossed = new HashSet<String>();
    private boolean healing;
    final Effects fx;

    RunPlayer(Run run, UUID uuid, String name, Build build) {
        this.run = run;
        this.uuid = uuid;
        this.name = name;
        this.build = build;
        fx = new Effects(this);
    }

    static RunPlayer create(Run run, EntityPlayerMP p, Profile profile) {
        Build b = new Build(profile.cls, profile.known());
        Profile.Kit k = profile.kit(profile.cls);
        b.setSkill(k.first);
        b.setSkill(k.second);
        b.setWeapon(new Weapon(k.tool, Rarity.COMMON, 0));
        RunPlayer rp = new RunPlayer(run, p.getUniqueID(), p.getName(), b);
        rp.remember(profile);
        if (b.habit("habit_heirloom")) rp.pending.add(new Pending("heirloom", null));
        rp.gold = 60;
        rp.revives = 1;
        rp.pending.add(new Pending(run.heat() >= Pact.GREETING ? "greeting" : "boon", null));
        // It is the next shift that is owed what has just been grown, not the dummy.
        if (run.practising()) return rp;
        for (String id : profile.fresh) {
            Unlock u = Unlocks.get(id);
            // Whoever sets out with it in their hand has come across it.
            if (u != null && !u.holds.contains(k.tool.name())) rp.fresh.add(id);
        }
        if (!profile.fresh.isEmpty()) {
            profile.fresh.clear();
            profile.save(p);
        }
        return rp;
    }

    // ---- presence

    /** Null when offline. */
    public EntityPlayerMP online() {
        return MinecraftServer.getServer().getConfigurationManager().getPlayerByUUID(uuid);
    }

    /** Only valid while {@link #present()}. */
    public EntityPlayerMP entity() {
        return online();
    }

    /** Whoever has left is not, though the Staff Room is in the same dimension as the runs. */
    boolean present() {
        EntityPlayerMP p = run.player(uuid) != this ? null : online();
        return p != null && p.dimension == Riftfall.dimension && !p.isDead;
    }

    public boolean standing() {
        return !downed && present();
    }

    /** Whether shots go through as if there were nobody there. */
    public boolean filtered() {
        return filtered > 0;
    }

    public boolean targetable() {
        return standing() && veil <= 0;
    }

    // ---- outfit and attributes

    void equip() {
        EntityPlayerMP p = entity();
        p.inventory.clear();
        p.inventory.currentItem = 0;
        p.inventory.setInventorySlotContents(0, ItemRiftWeapon.stack(build.weapon()));
        Item[] set = {Items.leather_boots, Items.leather_leggings, Items.leather_chestplate, Items.leather_helmet};
        for (int i = 0; i < 4; i++) {
            ItemStack s = new ItemStack(set[i]);
            ((ItemArmor) set[i]).setColor(s, build.cls.color);
            s.setStackDisplayName(EnumChatFormatting.RESET + build.cls.label + "'s Uniform");
            s.getTagCompound().setBoolean("Unbreakable", true);
            p.inventory.armorInventory[i] = s;
        }
        p.playerNetServerHandler.sendPacket(new net.minecraft.network.play.server.S09PacketHeldItemChange(0));
        p.inventoryContainer.detectAndSendChanges();
    }

    void setWeapon(Weapon w) {
        build.setWeapon(w);
        if (present()) {
            EntityPlayerMP p = entity();
            for (int i = 0; i < p.inventory.mainInventory.length; i++) p.inventory.mainInventory[i] = null;
            p.inventory.setInventorySlotContents(p.inventory.currentItem, ItemRiftWeapon.stack(w));
            p.inventoryContainer.detectAndSendChanges();
        }
        changed();
    }

    /** Call after anything in the build changes. */
    void changed() {
        if (!present()) return;
        refreshAttributes();
        Net.send(entity(), Net.BUILD, buildTag());
    }

    private void refreshAttributes() {
        EntityPlayerMP p = entity();
        float before = p.getMaxHealth();
        apply(p.getEntityAttribute(SharedMonsterAttributes.maxHealth), HEALTH_ID, build.maxHealth() - 20, 0);
        apply(p.getEntityAttribute(SharedMonsterAttributes.movementSpeed), SPEED_ID, speedBonus(), 2);
        apply(p.getEntityAttribute(SharedMonsterAttributes.knockbackResistance), KNOCK_ID, build.owns("ironhide") || arms.braced() ? 1 : 0, 0);
        float after = p.getMaxHealth();
        // Gaining max health also grants the health itself; losing it only clamps.
        if (after > before && !downed) rawHeal(after - before);
        else if (p.getHealth() > after) p.setHealth(after);
    }

    void brace() {
        apply(entity().getEntityAttribute(SharedMonsterAttributes.knockbackResistance), KNOCK_ID, 1, 0);
    }

    private static void apply(IAttributeInstance a, UUID id, double amount, int op) {
        AttributeModifier old = a.getModifier(id);
        if (old != null) {
            if (Math.abs(old.getAmount() - amount) < 1e-4) return;
            a.removeModifier(old);
        }
        if (amount != 0) a.applyModifier(new AttributeModifier(id, "riftfall", amount, op).setSaved(false));
    }

    static void clearAttributes(EntityPlayerMP p) {
        apply(p.getEntityAttribute(SharedMonsterAttributes.maxHealth), HEALTH_ID, 0, 0);
        apply(p.getEntityAttribute(SharedMonsterAttributes.movementSpeed), SPEED_ID, 0, 2);
        apply(p.getEntityAttribute(SharedMonsterAttributes.knockbackResistance), KNOCK_ID, 0, 0);
    }

    private double speedBonus() {
        if (downed) return -.85;
        double s = build.stat(Stat.MOVE_SPEED) + fx.speed();
        if (rage > 0) s += .25;
        if (veil > 0) s += .3;
        if (whirlwind > 0) s += .15;
        s -= arms.slow();
        if (lowHealth() && build.has("adrenal_gland")) s += .25;
        return s;
    }

    float attackSpeed() {
        float s = build.stat(Stat.ATTACK_SPEED) + frenzy * build.value("frenzy") + mask * .03f + fx.attackSpeed();
        if (build.cls == PlayerClass.BERSERKER) s += .30f * (1 - healthFraction());
        if (lowHealth() && build.has("adrenal_gland")) s += .25f;
        return Math.max(-.5f, s);
    }

    float healthFraction() {
        EntityPlayerMP p = entity();
        return p == null ? 1 : p.getHealth() / p.getMaxHealth();
    }

    private boolean lowHealth() {
        return healthFraction() < .5f;
    }

    // ---- healing

    /** All healing in a run comes through here; vanilla regeneration is switched off. */
    void heal(float amount, boolean lifesteal) {
        if (!standing() || amount <= 0) return;
        amount *= 1 + build.stat(Stat.HEALING);
        if (!lifesteal && build.has("vampire_fang")) amount *= .7f;
        float before = entity().getHealth();
        rawHeal(amount);
        float got = entity().getHealth() - before;
        fx.overflow(amount - got);
        if (got >= .5f) run.number(entity().posX, entity().posY + 1.6, entity().posZ, got, Run.N_HEAL);
        if (build.cls == PlayerClass.STORMCALLER) {
            RunPlayer worst = null;
            for (RunPlayer o : run.fighters()) if (o != this && (worst == null || o.healthFraction() < worst.healthFraction())) worst = o;
            if (worst == null) fx.mended(got); // hook: Effects
            else if (worst.healthFraction() < 1) worst.rawHeal(amount * .5f);
        }
    }

    void healPercent(float f) {
        if (standing()) heal(entity().getMaxHealth() * f, false);
    }

    void rawHeal(float amount) {
        healing = true;
        entity().heal(amount);
        healing = false;
    }

    boolean healingNow() {
        return healing;
    }

    void addShield(float amount, float max) {
        EntityPlayerMP p = entity();
        p.setAbsorptionAmount(Math.min(Math.max(max, p.getAbsorptionAmount()), p.getAbsorptionAmount() + amount));
    }

    void charge(float percent) {
        if (tempest > 0) return;
        ult = Math.min(100, ult + percent * (1 + build.stat(Stat.ULT_CHARGE)));
    }

    /** Coins in a row climb a scale, so that a pile of them is a tune and not a rattle. */
    void coin() {
        streak = run.time - coinAt > 12 ? 0 : Math.min(streak + 1, SCALE.length - 1);
        coinAt = run.time;
        EntityPlayerMP p = entity();
        run.world().playSoundAtEntity(p, Riftfall.ID + ":coin", .3f, SCALE[streak]);
    }

    private static final float[] SCALE = {.75f, .842f, .944f, 1.122f, 1.26f, 1.5f, 1.682f, 1.888f};
    int streak, coinAt = -99;

    int maxDashes() {
        return 1 + Math.round(build.stat(Stat.DASH_CHARGES));
    }

    /** A dash has gone through something that would have hurt. Once a dash, however much it went through. */
    void slipped() {
        if (slipping <= 0) return;
        slipping = 0;
        if (dashes < maxDashes()) dashTimer += fx.dashCooldown() / 2;
        charge(4);
        run.world().playSoundAtEntity(entity(), "riftfall:star", .5f, 1.7f);
    }

    /** Remembers the blow, and tells its owner which way it came from. */
    void hurtBy(net.minecraft.entity.Entity from) {
        mercy = 8;
        NBTTagCompound t = new NBTTagCompound();
        t.setDouble("x", from.posX);
        t.setDouble("z", from.posZ);
        Net.send(entity(), Net.HURT, t);
    }

    // ---- ticking

    void tick() {
        if (!present()) return;
        EntityPlayerMP p = entity();
        // Skills only come back in a fight, and are always there at the start of one, so nobody is paid for waiting.
        for (int i = 0; i < 2; i++) if (cooldown[i] > 0 && (run.fight() != null || cooldown[i] <= 10)) cooldown[i]--;
        if (filtered > 0) filtered--;
        if (invuln > 0) invuln--;
        if (slipping > 0) slipping--;
        if (mercy > 0) mercy--;
        if (undying > 0) undying--;
        if (rage > 0) rage--;
        if (veil > 0 && --veil == 0) p.setInvisible(false);
        if (ambush > 0) ambush--;
        if (frenzyTicks > 0 && --frenzyTicks == 0) frenzy = 0;
        if (dashes < maxDashes() && ++dashTimer >= fx.dashCooldown()) {
            dashTimer = 0;
            dashes++;
        }
        // Vanilla lets one step in the bronze burn for fifteen seconds, which is most of a life down here.
        alight = p.isBurning() && !p.isInLava() ? alight + 1 : 0;
        if (alight > 30) p.extinguish();
        double dx = p.posX - lastX, dz = p.posZ - lastZ;
        // Most blows take a step of their own. Planted feet are allowed that much.
        if (dx * dx + dz * dz < .64) stillTicks++;
        else {
            stillTicks = 0;
            lastX = p.posX;
            lastZ = p.posZ;
        }

        fx.tick();
        if (!downed) Abilities.tick(this);
        arms.tick();
        if (run.time % 4 == 0) refreshAttributes();
        if (run.time % 20 == 0) {
            p.getFoodStats().addStats(20, .5f);
            if (!holdsWeapon(p)) setWeapon(build.weapon());
        }
        if (run.time % 100 == 0 && run.fight() != null && build.has("second_heart")) heal(1, false);
        if (build.has("storm_bottle") && run.time % 40 == 0 && run.fight() != null && !downed) Abilities.randomBolt(this, 1f);
        if (run.time % 20 == 0) RiftTeleporter.recover(p);
        if (run.time % 5 == 0) Net.send(p, Net.STATE, run.stateFor(this));
    }

    private boolean holdsWeapon(EntityPlayerMP p) {
        if (p.inventory.getItemStack() != null) return true;
        for (ItemStack s : p.inventory.mainInventory)
            if (s != null && s.getItem() == Riftfall.WEAPONS.get(build.weapon().type)) return true;
        return false;
    }

    void goDown() {
        EntityPlayerMP p = entity();
        downed = true;
        downTicks = 600;
        revive = 0;
        whirlwind = tempest = rage = veil = ambush = 0;
        p.setInvisible(false);
        p.setHealth(1);
        p.setAbsorptionAmount(0);
        p.addPotionEffect(new PotionEffect(15, 40, 0, true, false));
        refreshAttributes();
    }

    void getUp(float fraction) {
        downed = false;
        revive = 0;
        invuln = 40;
        refreshAttributes();
        entity().setHealth(Math.max(1, entity().getMaxHealth() * fraction));
    }

    // ---- choices

    void open(Choice c) {
        choice = c;
        Net.send(online(), Net.CHOICE, c.write());
    }

    void openPending() {
        if (choice == null && !pending.isEmpty() && !downed) Offers.next(this);
    }

    void pick(int id, int index) {
        if (choice == null || choice.id != id) return;
        Choice.Card c = choice.at(index);
        if (c == null || !c.on) return;
        choice = null;
        c.action.run();
        if (choice != null) return;
        Net.send(online(), Net.CLOSE, null);
        if (moreAt > run.time) return;
        run.later(12, new Runnable() {
            @Override
            public void run() {
                bloom();
            }
        });
    }

    void dismiss(int id) {
        if (choice == null || choice.id != id || !choice.closable) return;
        choice = null;
        bloom();
    }

    // ---- a new graft, once the player is back to look at it

    private int rootColor, rootRarity = -1, rootRelic;
    private float rootPitch;
    /** When the next of several choices comes up. Until then this is not over. */
    int moreAt = -1;

    /** Of several taken one after another, the best is the one that shows. */
    private void root(int color, Rarity r, int relic, float pitch) {
        if (r.ordinal() < rootRarity) return;
        rootColor = color;
        rootRarity = r.ordinal();
        rootRelic = relic;
        rootPitch = pitch;
    }

    void bloom() {
        if (rootRarity < 0 || choice != null) return;
        final EntityPlayerMP e = online();
        final int rare = rootRarity;
        final float pitch = rootPitch;
        rootRarity = -1;
        if (e == null) return;
        Show.on(run, Fx.GRAFT, e).size(rare, rootRelic).ticks(18).color(rootColor).send();
        run.world().playSoundAtEntity(e, "riftfall:chime", .8f, pitch);
        run.world().playSoundAtEntity(e, "riftfall:stem", .5f, 1.1f);
        run.later(8, new Runnable() {
            @Override
            public void run() {
                run.world().playSoundAtEntity(e, "riftfall:chime", .6f, pitch * 2);
            }
        });
        if (rare >= Rarity.EPIC.ordinal()) Show.ground(run, Fx.RING, e.posX, e.posZ).size(2.8, .7).ticks(12).color(rootColor).send();
    }

    void gainBoon(String id) {
        int before = build.followed();
        build.addBoon(id);
        if (before < Boons.FOLLOWED && build.followed() >= Boons.FOLLOWED) run.title(this, "", "Three systems have taken. The rest will leave you alone.", City.VOICE);
        discover(id, true);
        changed();
        Boon b = Boons.get(id);
        if (b != null) root(b.patron == null ? b.rarity.color : b.patron.color, b.rarity, 0, b.patron == null ? 1 : b.patron.pitch);
    }

    void gainRelic(String id) {
        build.addRelic(id);
        discover(id, false);
        changed();
        int i = 1;
        for (Relic r : Relics.all()) {
            if (r.id.equals(id)) root(r.rarity.color, r.rarity, i, 1);
            i++;
        }
    }

    private void discover(String id, boolean boon) {
        EntityPlayerMP p = online();
        if (p == null) return;
        Profile f = Profile.load(p);
        if (!(boon ? f.boons : f.relics).add(id)) return;
        f.save(p);
        run.sprout(this);
    }

    // ---- serialisation

    NBTTagCompound buildTag() {
        NBTTagCompound t = new NBTTagCompound();
        writeBuild(t);
        List<String> stats = new ArrayList<String>();
        for (Stat s : Stat.values()) {
            float v = build.stat(s);
            if (s == Stat.MAX_HEALTH) stats.add(Stat.trim(build.maxHealth()) + " " + s.label);
            else if (Math.abs(v) > .0005f) stats.add(s.format(v));
        }
        t.setTag("stats", Profile.strings(stats));
        return t;
    }

    private void writeBuild(NBTTagCompound t) {
        t.setString("cls", build.cls.name());
        NBTTagList b = new NBTTagList();
        for (Map.Entry<String, Integer> e : build.boons().entrySet()) {
            NBTTagCompound x = new NBTTagCompound();
            x.setString("id", e.getKey());
            x.setInteger("lvl", e.getValue());
            b.appendTag(x);
        }
        t.setTag("boons", b);
        t.setTag("relics", Profile.strings(build.relics()));
        t.setTag("weapon", ItemRiftWeapon.write(build.weapon()));
        t.setIntArray("skills", new int[]{build.skill(0).ordinal(), build.skill(1).ordinal(), build.skill(2).ordinal()});
    }

    /** So that only what is new gets mentioned. */
    void remember(Profile f) {
        if (before != null) return;
        before = f.ready();
        told.addAll(before);
    }

    NBTTagCompound save() {
        NBTTagCompound t = new NBTTagCompound();
        writeBuild(t);
        t.setString("uuid", uuid.toString());
        t.setString("name", name);
        if (build.known() != null) t.setTag("known", Profile.strings(build.known()));
        if (before != null) {
            t.setTag("before", Profile.strings(before));
            t.setTag("told", Profile.strings(told));
        }
        NBTTagCompound extra = new NBTTagCompound();
        for (Stat s : Stat.values()) if (build.extra(s) != 0) extra.setFloat(s.name(), build.extra(s));
        t.setTag("extra", extra);
        t.setInteger("gold", gold);
        t.setInteger("revives", revives);
        t.setInteger("stew", stew);
        t.setTag("fresh", Profile.strings(fresh));
        t.setTag("crossed", Profile.strings(crossed));
        t.setFloat("ult", ult);
        t.setInteger("kills", kills);
        t.setFloat("damage", damageDone);
        t.setFloat("health", present() ? healthFraction() : 1);
        NBTTagList l = new NBTTagList();
        for (Pending x : pending) {
            NBTTagCompound c = new NBTTagCompound();
            c.setString("type", x.type);
            if (x.patron != null) c.setString("patron", x.patron.name());
            if (x.options != null) c.setTag("options", Profile.strings(x.options));
            l.appendTag(c);
        }
        t.setTag("pending", l);
        return t;
    }

    static RunPlayer load(Run run, NBTTagCompound t) {
        // A shift begun before there was anything to unlock carries on with everything.
        java.util.Set<String> known = t.hasKey("known", 9) ? new java.util.LinkedHashSet<String>() : null;
        if (known != null) Profile.read(t.getTagList("known", 8), known);
        Build b = new Build(PlayerClass.byName(t.getString("cls")), known);
        for (int i : t.getIntArray("skills")) if (i >= 0 && i < Ability.values().length) b.setSkill(Ability.values()[i]);
        NBTTagList bl = t.getTagList("boons", 10);
        for (int i = 0; i < bl.tagCount(); i++) b.setBoon(bl.getCompoundTagAt(i).getString("id"), bl.getCompoundTagAt(i).getInteger("lvl"));
        List<String> relics = new ArrayList<String>();
        Profile.read(t.getTagList("relics", 8), relics);
        for (String r : relics) if (Relics.get(r) != null) b.addRelic(r);
        NBTTagCompound extra = t.getCompoundTag("extra");
        for (String k : extra.getKeySet()) b.addExtra(Stat.valueOf(k), extra.getFloat(k));
        b.setWeapon(ItemRiftWeapon.read(t.getCompoundTag("weapon")));
        RunPlayer p = new RunPlayer(run, UUID.fromString(t.getString("uuid")), t.getString("name"), b);
        if (t.hasKey("before", 9)) {
            Profile.read(t.getTagList("before", 8), p.before = new HashSet<String>());
            Profile.read(t.getTagList("told", 8), p.told);
        }
        p.gold = t.getInteger("gold");
        p.revives = t.getInteger("revives");
        p.stew = t.getInteger("stew");
        Profile.read(t.getTagList("fresh", 8), p.fresh);
        Profile.read(t.getTagList("crossed", 8), p.crossed);
        p.ult = t.getFloat("ult");
        p.kills = t.getInteger("kills");
        p.damageDone = t.getFloat("damage");
        p.carriedHealth = t.getFloat("health");
        NBTTagList l = t.getTagList("pending", 10);
        for (int i = 0; i < l.tagCount(); i++) {
            NBTTagCompound c = l.getCompoundTagAt(i);
            Pending x = new Pending(c.getString("type"), c.hasKey("patron") ? Patron.valueOf(c.getString("patron")) : null);
            if (c.hasKey("options")) Profile.read(c.getTagList("options", 8), x.options = new ArrayList<String>());
            p.pending.add(x);
        }
        return p;
    }
}
