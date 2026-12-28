package com.riftfall.client.weapon;

import com.riftfall.Riftfall;
import com.riftfall.block.BlockRift;
import com.riftfall.client.ClientState;
import com.riftfall.core.Blow;
import com.riftfall.core.Cadence;
import com.riftfall.core.WeaponType;
import com.riftfall.entity.EntityRiftMob;
import com.riftfall.item.ItemRiftWeapon;
import com.riftfall.net.Net;
import com.riftfall.run.Arms;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.InputEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.ReflectionHelper;

import java.lang.reflect.Field;

/**
 * Turns the mouse into blows. Presses go to the server, which decides everything; the same beat is kept here too, so that
 * the arm moves the moment the button does.
 */
public final class Controls {
    private static final Cadence BEAT = new Cadence();
    private static boolean attack, use;
    /** Ticks during which a second action begun here is still waiting for the server to agree. */
    private static int unconfirmed;
    private static int loosing;
    /** Blows rung true and second actions begun, for whoever is teaching them. */
    public static int trueBlows, seconds;
    private final Minecraft mc = Minecraft.getMinecraft();
    private Field clickDelay;

    /** Whether the player's own hands are ours to drive. */
    static boolean active(Minecraft mc) {
        EntityPlayerSP p = mc.thePlayer;
        return p != null && mc.theWorld != null && ClientState.state != null && !ClientState.state.downed && Hands.held(p) != null;
    }

    /** Whether a blow has just been caught on the raised arm. */
    public static boolean riposting(Minecraft mc) {
        return active(mc) && Hands.of(mc.thePlayer).riposte;
    }

    static Cadence beat() {
        return BEAT;
    }

    @SubscribeEvent
    public void onMouse(InputEvent.MouseInputEvent e) {
        edges();
    }

    @SubscribeEvent
    public void onKey(InputEvent.KeyInputEvent e) {
        edges();
    }

    /** Checked on every input event rather than once a tick, or a quick click would fall between two ticks. */
    private void edges() {
        boolean on = active(mc) && mc.currentScreen == null;
        boolean a = on && mc.gameSettings.keyBindAttack.isKeyDown(), u = on && mc.gameSettings.keyBindUseItem.isKeyDown();
        if (a != attack) {
            attack = a;
            send(0, a);
            if (a) BEAT.press();
            else BEAT.release();
        }
        if (u && !use && interacting()) return;
        if (u != use) {
            use = u;
            send(1, u);
            if (u) second();
            else letGo();
        }
    }

    /** Altars, doors and the like keep the right button to themselves. */
    private boolean interacting() {
        MovingObjectPosition h = mc.objectMouseOver;
        return h != null && h.typeOfHit == MovingObjectPosition.MovingObjectType.BLOCK && mc.theWorld.getBlockState(h.getBlockPos()).getBlock() instanceof BlockRift;
    }

    private static void send(int button, boolean on) {
        NBTTagCompound t = new NBTTagCompound();
        t.setInteger("b", button);
        t.setBoolean("on", on);
        Net.toServer(Net.HANDS, t);
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent e) {
        if (e.phase == TickEvent.Phase.START) {
            if (active(mc)) quiet();
            return;
        }
        if (mc.theWorld == null) {
            Hands.clear();
            WeaponFx.clear();
            attack = use = false;
            BEAT.reset();
            return;
        }
        if (mc.isGamePaused()) return;
        edges();
        Hands.tickAll(mc);
        WeaponFx.tick(mc);
        Kick.tick();
        if (!active(mc)) return;
        EntityPlayerSP p = mc.thePlayer;
        ItemStack s = Hands.held(p);
        Hands h = Hands.of(p);
        WeaponType type = ((ItemRiftWeapon) s.getItem()).type;
        BEAT.set(type);
        if (h.type != type) {
            h.play(type, Arms.DROP, 1, 1, false);
            BEAT.reset();
            unconfirmed = loosing = 0;
        }
        if (unconfirmed > 0 && --unconfirmed == 0 && h.busy()) h.play(type, Arms.DROP, 1, 1, false);
        if (h.stars >= 5) loosing = 14;
        else if (loosing > 0) loosing--;
        boolean busy = h.move >= 100 && h.move != Hands.LOOSE && h.busy() || h.away || h.out > 0 || loosing > 0 || type == WeaponType.STARWAND && h.stars > 0 && !attack;
        if (busy) BEAT.forget();
        int ev = BEAT.tick(h.haste, !busy);
        if ((ev & Cadence.STARTED) != 0) start(p, h, type, BEAT.step, BEAT.length, BEAT.hit, BEAT.rang);
        if ((ev & Cadence.LANDED) != 0) Kick.blow(BEAT.now);
    }

    private static void start(EntityPlayerSP p, Hands h, WeaponType type, int step, int length, int hit, boolean rang) {
        h.play(type, step, length, hit, rang);
        Blow b = type.chain[step];
        if (rang) trueBlows++;
        Sounds.swing(p, type, b, rang);
        // Stepping in is the client's own business: it owns its movement.
        if (b.step > 0 && p.onGround && !p.isSneaking() && p.moveForward >= 0 && room(p, b)) {
            float r = p.rotationYaw * (float) Math.PI / 180;
            p.motionX -= MathHelper.sin(r) * b.step * .55;
            p.motionZ += MathHelper.cos(r) * b.step * .55;
        }
    }

    /** Steps close a gap to somebody, or carry on a walk. They never shove a standing player about. */
    private static boolean room(EntityPlayerSP p, Blow b) {
        double r = Math.toRadians(p.rotationYaw), fx = -Math.sin(r), fz = Math.cos(r), nearest = Double.MAX_VALUE;
        for (net.minecraft.entity.Entity e : p.worldObj.loadedEntityList) {
            if (!(e instanceof EntityRiftMob)) continue;
            double dx = e.posX - p.posX, dz = e.posZ - p.posZ, d = Math.sqrt(dx * dx + dz * dz);
            if ((dx * fx + dz * fz) > d * .7) nearest = Math.min(nearest, d - e.width / 2);
        }
        return nearest > 1.4 && (nearest < b.reach + 1.5 || p.moveForward > 0);
    }

    // ---- the second action, shown at once and confirmed by the server a moment later

    private void second() {
        Hands h = Hands.of(mc.thePlayer);
        WeaponType t = h.type;
        if (t == null || h.away || h.out > 0 || h.cooldown > 0 || h.move >= 100 && h.move != Hands.LOOSE && h.busy()) return;
        if (t == WeaponType.CINDER_STAFF && h.heat < .15f || t == WeaponType.STARWAND && h.stars == 0) return;
        if (BEAT.now != null && BEAT.elapsed() < BEAT.hit) return;
        BEAT.cut();
        h.play(t, Arms.SECOND, t.secondLength(), t.secondHit(), false);
        seconds++;
        unconfirmed = 15;
    }

    private void letGo() {
        Hands h = Hands.of(mc.thePlayer);
        if (!h.holding()) return;
        boolean sweet = h.drawn() > 1;
        h.play(h.type, Arms.LET_GO, h.type.secondLength(), h.type.secondHit(), sweet);
        unconfirmed = 15;
    }

    /** The server's word on our own hands. */
    private static void confirm(EntityPlayerSP p, WeaponType t, int move, int length, int hit, boolean rang) {
        Hands h = Hands.of(p);
        unconfirmed = 0;
        if (move == Arms.DROP) {
            BEAT.reset();
            h.play(t, move, 1, 1, false);
        } else if (move >= 100) {
            BEAT.cut();
            if (h.move != move || h.age() > 25 && !h.holding()) h.play(t, move, length, hit, rang);
            Sounds.second(p, t, move);
        } else if (BEAT.now == null || BEAT.step != move) {
            // Out of step, usually because a lag spike swallowed a press. Follow the server from here.
            if (BEAT.now == null || BEAT.elapsed() > 4) {
                BEAT.next(move + 1);
                h.play(t, move, length, hit, rang);
            }
        } else if (rang) h.rang = true;
    }

    public static void swing(NBTTagCompound t) {
        Minecraft mc = Minecraft.getMinecraft();
        net.minecraft.entity.Entity e = mc.theWorld.getEntityByID(t.getInteger("e"));
        WeaponType[] all = WeaponType.values();
        int w = t.getByte("w"), move = t.getByte("m");
        if (e == null || w < 0 || w >= all.length) return;
        if (e == mc.thePlayer) confirm(mc.thePlayer, all[w], move, t.getShort("l"), t.getShort("h"), t.getBoolean("r"));
        else {
            Hands.of(e).play(all[w], move, t.getShort("l"), t.getShort("h"), t.getBoolean("r"));
            if (move >= 100) Sounds.second(e, all[w], move);
            else if (move < all[w].chain.length) Sounds.swing(e, all[w], all[w].chain[move], t.getBoolean("r"));
        }
    }

    public static void arms(NBTTagCompound t) {
        net.minecraft.entity.Entity e = Minecraft.getMinecraft().theWorld.getEntityByID(t.getInteger("e"));
        if (e != null) Hands.of(e).read(t);
    }

    /** Stops vanilla from punching or digging with the same button. */
    private void quiet() {
        try {
            if (clickDelay == null) clickDelay = ReflectionHelper.findField(Minecraft.class, "leftClickCounter", "field_71429_W");
            clickDelay.setInt(mc, 10);
        } catch (Exception ex) {
            Riftfall.LOG.warn("Could not hold back the vanilla swing: " + ex);
        }
    }
}
