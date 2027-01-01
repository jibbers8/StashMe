package com.hoard.game.fight;

import com.hoard.game.Hoard;
import com.hoard.game.hero.Hero;
import com.hoard.game.foe.EntityFoe;
import com.hoard.game.hero.Kit;
import com.hoard.game.net.Wire;
import com.hoard.game.world.HoardWorld;
import com.hoard.rpg.Move;
import com.hoard.rpg.Moves;
import com.hoard.rpg.Spell;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/** The server's end of a fight: what the client says its hands have done, and the ticks that go by. */
public final class Fights {
    private Fights() {
    }

    public static void register() {
        MinecraftForge.EVENT_BUS.register(new Fights());
        Downs.register();
        Wire.onServer("blow", (p, t) -> {
            Fighter f = Fighter.of(p);
            EntityFoe e = foe(p, t);
            Move m = Moves.of(t.getString("move"));
            if (e == null || m == null || f.isDying()) return;
            double now = System.nanoTime() / 1e9;
            if (t.hasKey("n") && m.family.melee() ? f.ration.swing(e.getEntityId(), t.getInteger("n"), t.getFloat("at"), f.kit.weapon(), m, now) : f.ration.flies(e.getEntityId(), m, now)) Combat.touched(f, e, m, t);
            else Hoard.LOG.debug("refused " + m.id);
        });
        Wire.onServer("reckon", (p, t) -> {
            Fighter f = Fighter.of(p);
            EntityFoe e = foe(p, t);
            if (e == null || f.isDying()) return;
            if (t.getBoolean("end")) {
                // Once for each time it was begun, and not by a friend who came second.
                if (f.finishing == e) Combat.reckon(f, e, Combat.vec(t, "a"), Combat.vec(t, "w"));
                f.finishing = null;
            } else if (e.open() && Fighter.free(e, f)) {
                f.finishing = e;
                f.finishingUntil = f.now + 120;
                float takes = Math.max(0, Math.min(6, t.getFloat("for")));
                f.safeUntil = f.now + Math.round(takes * 20) + 6;
                e.taken(p, takes + .15f);
            }
        });
        Wire.onServer("spell", (p, t) -> {
            Fighter f = Fighter.of(p);
            EntityFoe e = foe(p, t);
            Spell s = Spell.of(t.getString("spell"));
            if (e == null || s == null || f.isDying()) return;
            // Only what was cast, and no harder than it was.
            float much = f.casts.touch(s, e.getEntityId(), t.getFloat("much"), System.nanoTime() / 1e9);
            if (much > 0) Magic.touched(f, s, e, t, much);
            else Hoard.LOG.debug("refused " + s.id);
        });
        Wire.onServer("rise", (p, t) -> {
            if (p.getDistanceSq(t.getDouble("x"), t.getDouble("y"), t.getDouble("z")) < 50 * 50 && Fighter.of(p).casts.rise(System.nanoTime() / 1e9)) Magic.rise(p.worldObj, t.getDouble("x"), t.getDouble("y"), t.getDouble("z"), 3, 90);
        });
        Wire.onServer("cast", (p, t) -> {
            Spell s = Spell.of(t.getString("spell"));
            Fighter f = Fighter.of(p);
            if (s != null && f.kit.spells.contains(s) && !f.isDying() && f.cast(s, t.getFloat("much"))) com.hoard.game.coop.Near.deed(p, "cast", t);
        });
        Wire.onServer("prime", (p, t) -> {
            EntityFoe e = foe(p, t);
            Fighter f = Fighter.of(p);
            Blow.Prime b = Blow.Prime.values()[t.getByte("prime") & 3];
            // The ice of the one and the sparks of the other: nothing else does it without a blow.
            boolean ours = carries(f, b == Blow.Prime.CHILLED ? "floe" : b == Blow.Prime.BURNING ? "flintsteel" : "nothing");
            if (e != null && ours && !f.isDying() && e.getDistanceSqToEntity(p) < 14 * 14 && f.casts.prime(e.getEntityId(), System.nanoTime() / 1e9)) Combat.prime(f, e, b);
        });
        Wire.onServer("herd", (p, t) -> {
            EntityFoe e = foe(p, t);
            Fighter f = Fighter.of(p);
            // The two that fetch somebody, and no further than they reach.
            if (e != null && !f.isDying() && (carries(f, "crook") || carries(f, "briar")) && e.getDistanceSqToEntity(p) < 45 * 45) e.pull(p, new net.minecraft.util.Vec3(p.posX, p.posY, p.posZ));
        });
        Wire.onServer("burn", (p, t) -> {
            if (near(p, Combat.vec(t, "a")) && Fighter.of(p).casts.burn(System.nanoTime() / 1e9)) Magic.burn(Fighter.of(p), Combat.vec(t, "a"), Math.min(5, t.getFloat("wide")));
        });
        // Something of ours has hit a barrel. Only the one with the oil in it minds.
        Wire.onServer("crack", (p, t) -> {
            net.minecraft.util.Vec3 at = Combat.vec(t, "a");
            if (near(p, at) && !Fighter.of(p).isDying()) com.hoard.game.foe.Camps.spark(p.worldObj, at.xCoord, at.yCoord, at.zCoord, .55);
        });
        // The end of the Snuffer's beam: everybody in, and then out.
        Wire.onServer("snuff", (p, t) -> {
            net.minecraft.util.Vec3 at = Combat.vec(t, "a");
            Fighter f = Fighter.of(p);
            if (!near(p, at) || f.isDying()) return;
            if (t.getBoolean("in")) for (EntityFoe e : Combat.near(p.worldObj, at.xCoord, at.yCoord, at.zCoord, 5, null)) e.pull(p, at);
            else {
                // This is the whole of its blow, and counts as one: it sets off what a spell has left.
                Move m = Moves.of("snuffer.1");
                if (!f.kit.weapon().is("snuffer") || !f.ration.flies(-1, m, System.nanoTime() / 1e9)) return;
                boolean any = false;
                for (EntityFoe e : Combat.near(p.worldObj, at.xCoord, at.yCoord, at.zCoord, 3.4, null)) {
                    Blow b = new Blow(p, f.kit.weapon().harm(m, f.kit.level()), m.poise, m.shove);
                    b.by = m.id;
                    b.melee = b.heavy = true;
                    b.at = new net.minecraft.util.Vec3(e.posX, e.posY + e.height * .6, e.posZ);
                    b.way = new net.minecraft.util.Vec3(e.posX - at.xCoord, .3, e.posZ - at.zCoord).normalize();
                    any |= Combat.strike(e, b) != Blow.Outcome.MISSED;
                }
                if (any) f.fill(18);
                f.vigour();
            }
        });
        Wire.onServer("home", (p, t) -> Fighter.of(p).home());
        Wire.onServer("run", (p, t) -> Fighter.of(p).runs = t.getBoolean("on"));
        Wire.onServer("guard", (p, t) -> Fighter.of(p).guard(t.getBoolean("up"), t.getBoolean("again"), t.getBoolean("bare")));
        Wire.onServer("drink", (p, t) -> {
            Fighter.of(p).drink();
            com.hoard.game.coop.Near.deed(p, "drink", null);
        });
        Wire.onServer("swap", (p, t) -> {
            Fighter f = Fighter.of(p);
            int to = t.getInteger("to") & 1;
            if (f.kit.held == to || f.kit.hand[to].isEmpty()) return;
            f.kit.held = to;
            f.swapped = true;
            f.ration.cut();
            f.kit.changed();
        });
        Wire.onServer("land", (p, t) -> {
            Fighter f = Fighter.of(p);
            if (f.isDying() || !f.kit.wears(com.hoard.rpg.Charm.BOOTNAIL) || f.now - f.landed < 10) return;
            f.landed = f.now;
            Combat.around(f, p.posX, p.posY, p.posZ, 4, "bootnail", 8, 30, 8, null);
        });
        Wire.onServer("fall", (p, t) -> {
            Fighter f = Fighter.of(p);
            if (f.isDying()) return;
            p.setHealth(Math.max(0, p.getHealth() - Math.max(0, t.getFloat("harm"))));
            if (p.getHealth() <= 0) f.fell(null);
        });
        Wire.onServer("kit.do", (p, t) -> {
            Kit k = Kit.of(p);
            String what = t.getString("do"), id = t.getString("id");
            int slot = t.getInteger("slot");
            if (what.equals("equip")) k.equip(slot, id);
            else if (what.equals("wear")) k.wear(id);
            else if (what.equals("charm")) k.charm(slot, id);
            else if (what.equals("ready")) k.ready(slot, id);
            else if (what.equals("learn")) {
                // Nobody is told: what the tale waits for under that name is a spell.
                k.learn(id);
            } else if (what.equals("unlearn")) k.unlearn();
            else if (what.equals("upgrade")) k.upgrade(id, com.hoard.game.hero.Story.of(p).tale.flag("freed.kiln"));
            k.changed();
        });
    }

    private static boolean carries(Fighter f, String weapon) {
        return f.kit.hand[0].equals(weapon) || f.kit.hand[1].equals(weapon);
    }

    /** Whether anything of his can have come as far as that. */
    private static boolean near(EntityPlayerMP p, net.minecraft.util.Vec3 at) {
        return p.getDistanceSq(at.xCoord, at.yCoord, at.zCoord) < 90 * 90;
    }

    private static EntityFoe foe(EntityPlayerMP p, NBTTagCompound t) {
        Entity e = p.worldObj.getEntityByID(t.getInteger("foe"));
        return e instanceof EntityFoe ? (EntityFoe) e : null;
    }

    @SubscribeEvent
    public void tick(TickEvent.PlayerTickEvent e) {
        if (e.phase == TickEvent.Phase.END && e.player instanceof EntityPlayerMP && HoardWorld.is(e.player.worldObj)) Fighter.of((EntityPlayerMP) e.player).tick();
    }

    @SubscribeEvent
    public void tick(TickEvent.ServerTickEvent e) {
        if (e.phase == TickEvent.Phase.START) Pace.keep(FMLCommonHandler.instance().getMinecraftServerInstance());
        else Magic.tick();
    }

    @SubscribeEvent
    public void in(PlayerEvent.PlayerLoggedInEvent e) {
        if (!(e.player instanceof EntityPlayerMP) || !HoardWorld.is(e.player.worldObj)) return;
        Fighter f = Fighter.of((EntityPlayerMP) e.player);
        f.kit.changed();
        f.vigour();
        if (Hero.of(f.p).page("fight").getBoolean("fell")) f.wake();
    }

    @SubscribeEvent
    public void out(PlayerEvent.PlayerLoggedOutEvent e) {
        // Friends who stay keep what they were at: only what was this one's goes.
        for (EntityPlayerMP p : FMLCommonHandler.instance().getMinecraftServerInstance().getConfigurationManager().playerEntityList)
            if (p != e.player) {
                Fighter.forget(e.player);
                Magic.forget(e.player);
                com.hoard.game.Hardness.next(p);
                return;
            }
        Fighter.forget();
        Magic.forget();
        Combat.forget();
        com.hoard.game.roam.Roads.forget();
    }

    /** Minecraft has no say in what hurts us here. */
    @SubscribeEvent
    public void hurt(LivingAttackEvent e) {
        if (e.entityLiving instanceof EntityPlayerMP && HoardWorld.is(e.entityLiving.worldObj)) e.setCanceled(true);
    }

    @SubscribeEvent
    public void die(LivingDeathEvent e) {
        if (!(e.entityLiving instanceof EntityPlayerMP) || !HoardWorld.is(e.entityLiving.worldObj)) return;
        e.setCanceled(true);
        e.entityLiving.setHealth(1);
        Fighter.of((EntityPlayerMP) e.entityLiving).fell(e.source.getEntity());
    }

    @SubscribeEvent
    public void fall(LivingFallEvent e) {
        if (e.entityLiving instanceof net.minecraft.entity.player.EntityPlayer && HoardWorld.is(e.entityLiving.worldObj)) e.setCanceled(true);
    }
}
