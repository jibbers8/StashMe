package com.riftfall.client;

import com.riftfall.core.WeaponType;
import com.riftfall.core.Words;
import com.riftfall.net.Net;

import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.MovementInput;
import net.minecraftforge.fml.client.registry.ClientRegistry;

import org.lwjgl.input.Keyboard;

public final class Keys {
    public static final KeyBinding SKILL1 = key("skill1", Keyboard.KEY_R);
    public static final KeyBinding SKILL2 = key("skill2", Keyboard.KEY_F);
    public static final KeyBinding ULTIMATE = key("ultimate", Keyboard.KEY_G);
    public static final KeyBinding DASH = key("dash", Keyboard.KEY_V);
    public static final KeyBinding REWARDS = key("rewards", Keyboard.KEY_B);
    public static final KeyBinding BUILD = key("build", Keyboard.KEY_M);
    static final KeyBinding[] SKILLS = {SKILL1, SKILL2, ULTIMATE};
    private static final KeyBinding[] ALL = {SKILL1, SKILL2, ULTIMATE, DASH, REWARDS, BUILD};

    private Keys() {}

    private static KeyBinding key(String name, int code) {
        return new KeyBinding("key.riftfall." + name, code, "key.categories.riftfall");
    }

    static void register() {
        for (KeyBinding k : ALL) ClientRegistry.registerKeyBinding(k);
    }

    /** What each button does with this in hand, the one that does the damage first. Named as the hints name them, since a bow has them the other way about. */
    public static String[] hands(WeaponType t) {
        GameSettings g = Minecraft.getMinecraft().gameSettings;
        String left = Hints.name(g.keyBindAttack) + ": " + stop(t.primary), right = Hints.name(g.keyBindUseItem) + ": " + stop(t.secondary);
        return Words.rightHanded(t) ? new String[]{right, left} : new String[]{left, right};
    }

    private static String stop(String s) {
        return s.endsWith(".") ? s : s + ".";
    }

    public static String name(KeyBinding k) {
        return GameSettings.getKeyDisplayString(k.getKeyCode());
    }

    /** Runs once a tick, so bindings on mouse buttons work as well. */
    static void poll(Minecraft mc) {
        if (ClientState.state == null || mc.thePlayer == null || mc.currentScreen != null) {
            for (KeyBinding k : ALL) while (k.isPressed()) { /* drain */ }
            return;
        }
        ClientState.State s = ClientState.state;
        for (int i = 0; i < SKILLS.length; i++)
            if (pressed(SKILLS[i]) && !s.downed) {
                if (i < 2 && ClientState.cooldown(i) > 2 || i == 2 && s.ult < 1) Hud.deny(i);
                else Feel.cast(mc, i, s.skills[i]);
                NBTTagCompound t = new NBTTagCompound();
                t.setInteger("slot", i);
                Net.toServer(Net.SKILL, t);
            }
        if (pressed(DASH) && !s.downed) {
            NBTTagCompound t = new NBTTagCompound();
            float dir = direction(mc.thePlayer.movementInput);
            t.setFloat("dir", dir);
            if (s.dash > 0) Feel.dash(mc, dir);
            Net.toServer(Net.DASH, t);
        }
        if (pressed(REWARDS) && s.pending > 0) Net.toServer(Net.PENDING, new NBTTagCompound());
        if (pressed(BUILD) && !ClientState.inHub()) mc.displayGuiScreen(new GuiMap(false));
    }

    private static boolean pressed(KeyBinding k) {
        boolean any = false;
        while (k.isPressed()) any = true;
        return any;
    }

    /** moveStrafe is positive to the left, while yaw grows to the right. */
    private static float direction(MovementInput in) {
        if (in == null || in.moveForward == 0 && in.moveStrafe == 0) return 0;
        return (float) Math.toDegrees(Math.atan2(-in.moveStrafe, in.moveForward));
    }
}
