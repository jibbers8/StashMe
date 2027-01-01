package com.hoard.game.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.KeyBinding;
import net.minecraftforge.fml.client.registry.ClientRegistry;

import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

/** The keys of a fight. They are asked every frame, not every tick: a blow that comes a twentieth of a second late is a late blow. */
final class Keys {
    private static final String OURS = "Hoard";
    static final KeyBinding SPRINT = key("sprint", Keyboard.KEY_LCONTROL), SNEAK = key("sneak", Keyboard.KEY_LSHIFT), SPELL1 = key("spell1", Keyboard.KEY_Q), SPELL2 = key("spell2", Keyboard.KEY_R), SPELL3 = key("spell3", Keyboard.KEY_F),
            DRAGON = key("dragon", Keyboard.KEY_G), DRINK = key("drink", Keyboard.KEY_C), FIRST = key("first", Keyboard.KEY_1), SECOND = key("second", Keyboard.KEY_2), INSPECT = key("inspect", Keyboard.KEY_I);
    static final KeyBinding[] SPELLS = {SPELL1, SPELL2, SPELL3};

    /** Those we have seen down with our own eyes: of these we also know at once when they are up, and need not wait for Minecraft to hear of it. */
    private static final java.util.Set<KeyBinding> SEEN = new java.util.HashSet<KeyBinding>();

    private Keys() {
    }

    private static KeyBinding key(String name, int code) {
        return new KeyBinding("key.hoard." + name, code, OURS);
    }

    static void register() {
        for (KeyBinding k : new KeyBinding[]{SPRINT, SNEAK, SPELL1, SPELL2, SPELL3, DRAGON, DRINK, FIRST, SECOND, INSPECT}) ClientRegistry.registerKeyBinding(k);
    }

    /** Whether we may do anything at all just now: no screen in the way, nobody talking. */
    static boolean free() {
        Minecraft mc = Minecraft.getMinecraft();
        return mc.currentScreen == null && mc.thePlayer != null && !com.hoard.game.client.ui.Glass.busy();
    }

    private static boolean crept, pressed, ran;

    /** Whether we creep: as long as the key is held, or from one press to the next, whichever they chose. */
    static boolean sneaks() {
        boolean d = down(SNEAK);
        if (!com.hoard.game.client.ui.Choices.latch) return crept = d;
        // Whoever looks into his pack is as he was when he looks up again.
        if (!free()) return crept;
        boolean r = down(SPRINT);
        if (d && !pressed) crept = !crept;
        // To begin to run is to stand up. Not while the key is merely still held: then nobody could slide.
        else if (r && !ran) crept = false;
        pressed = d;
        ran = r;
        return crept;
    }

    /** He has begun to run by stepping forward twice. */
    static void stands() {
        if (com.hoard.game.client.ui.Choices.latch) crept = false;
    }

    static boolean down(KeyBinding k) {
        if (!free()) {
            SEEN.remove(k);
            return false;
        }
        int c = k.getKeyCode();
        // Minecraft only looks at the mouse and keys twenty times a second.
        boolean real = Minecraft.getMinecraft().inGameHasFocus && (c < 0 ? c + 100 < Mouse.getButtonCount() && Mouse.isButtonDown(c + 100) : c > 0 && c < Keyboard.KEYBOARD_SIZE && Keyboard.isKeyDown(c));
        if (real) {
            SEEN.add(k);
            return true;
        }
        if (!k.isKeyDown()) {
            SEEN.remove(k);
            return false;
        }
        return !SEEN.contains(k);
    }
}
