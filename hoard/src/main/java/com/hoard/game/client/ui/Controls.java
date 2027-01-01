package com.hoard.game.client.ui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.util.IntHashMap;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.relauncher.ReflectionHelper;
import org.lwjgl.input.Keyboard;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** The keys, and what is written on them. While we are in the country Minecraft's own that would get in the way are taken off, and put back when we leave. */
public final class Controls {
    public static final String OURS = "Hoard";
    public static final KeyBinding TALK = new KeyBinding("key.hoard.talk", Keyboard.KEY_E, OURS), PACK = new KeyBinding("key.hoard.pack", Keyboard.KEY_TAB, OURS),
            MAP = new KeyBinding("key.hoard.map", Keyboard.KEY_M, OURS);
    private static Map<KeyBinding, Integer> kept;

    private Controls() {
    }

    static void register() {
        ClientRegistry.registerKeyBinding(TALK);
        ClientRegistry.registerKeyBinding(PACK);
        ClientRegistry.registerKeyBinding(MAP);
    }

    private static List<KeyBinding> inTheWay() {
        GameSettings g = Minecraft.getMinecraft().gameSettings;
        List<KeyBinding> l = new ArrayList<KeyBinding>();
        KeyBinding[] all = {g.keyBindSneak, g.keyBindSprint, g.keyBindInventory, g.keyBindDrop, g.keyBindChat, g.keyBindPlayerList, g.keyBindPickBlock, g.keyBindCommand, g.keyBindSmoothCamera,
                g.keyBindStreamStartStop, g.keyBindStreamPauseUnpause, g.keyBindStreamCommercials, g.keyBindStreamToggleMic, g.keyBindSpectatorOutlines};
        for (KeyBinding k : all) if (k != null) l.add(k);
        for (KeyBinding k : g.keyBindsHotbar) l.add(k);
        return l;
    }

    private static List<KeyBinding> stream() {
        GameSettings g = Minecraft.getMinecraft().gameSettings;
        List<KeyBinding> l = new ArrayList<KeyBinding>();
        for (KeyBinding k : new KeyBinding[]{g.keyBindStreamStartStop, g.keyBindStreamPauseUnpause, g.keyBindStreamCommercials, g.keyBindStreamToggleMic}) if (k != null) l.add(k);
        return l;
    }

    /** Called every tick with whether we are in the country. Minecraft knows one binding for each key, whichever was put in last: there it is ours, anywhere else everybody else's. */
    static void in(boolean country) {
        if (!told || country != (kept != null)) {
            told = true;
            if (country) {
                // These are looked at by their number, wherever they stand.
                kept = new HashMap<KeyBinding, Integer>();
                for (KeyBinding k : stream()) {
                    kept.put(k, k.getKeyCode());
                    k.setKeyCode(Keyboard.KEY_NONE);
                }
            } else if (kept != null) {
                for (Map.Entry<KeyBinding, Integer> e : kept.entrySet()) e.getKey().setKeyCode(e.getValue());
                kept = null;
            }
            KeyBinding.unPressAllKeys();
            KeyBinding.resetKeyBindingArrayAndHash();
        }
        IntHashMap<KeyBinding> hash = hash();
        if (country) for (KeyBinding k : inTheWay()) if (k.getKeyCode() != 0 && hash.lookup(k.getKeyCode()) == k) hash.removeObject(k.getKeyCode());
        for (KeyBinding k : Minecraft.getMinecraft().gameSettings.keyBindings)
            if (k.getKeyCode() != 0 && OURS.equals(k.getKeyCategory()) == country) {
                if (hash.lookup(k.getKeyCode()) != k) hash.addKey(k.getKeyCode(), k);
            }
    }

    private static boolean told;
    private static IntHashMap<KeyBinding> hash;

    /** Looked for once: it is always the same one, and this is asked every tick. */
    private static IntHashMap<KeyBinding> hash() {
        if (hash == null) hash = ReflectionHelper.<IntHashMap<KeyBinding>, KeyBinding>getPrivateValue(KeyBinding.class, null, "hash", "field_74514_b");
        return hash;
    }

    /** Minecraft's settings saved with everybody's own keys on them, whichever way they are now. */
    static void save() {
        boolean out = kept != null;
        if (out) in(false);
        Minecraft.getMinecraft().gameSettings.saveOptions();
        if (out) in(true);
    }

    static KeyBinding find(String name) {
        for (KeyBinding k : Minecraft.getMinecraft().gameSettings.keyBindings) if (k.getKeyDescription().equals(name)) return k;
        return null;
    }

    /** What is written on the key for this. */
    public static String name(String control) {
        KeyBinding k = find(control);
        return k == null ? "?" : name(k.getKeyCode());
    }

    static String name(int code) {
        switch (code) {
            case 0: return "none";
            case -100: return "LMB";
            case -99: return "RMB";
            case -98: return "MMB";
            case Keyboard.KEY_LSHIFT: return "Shift";
            case Keyboard.KEY_RSHIFT: return "R Shift";
            case Keyboard.KEY_LCONTROL: return "Ctrl";
            case Keyboard.KEY_RCONTROL: return "R Ctrl";
            case Keyboard.KEY_LMENU: return "Alt";
            case Keyboard.KEY_RMENU: return "R Alt";
            case Keyboard.KEY_CAPITAL: return "Caps";
            case Keyboard.KEY_TAB: return "Tab";
            case Keyboard.KEY_SPACE: return "Space";
            case Keyboard.KEY_RETURN: return "Enter";
            case Keyboard.KEY_GRAVE: return "`";
            default:
        }
        if (code < 0) return "Mouse " + (code + 101);
        String s = GameSettings.getKeyDisplayString(code);
        if (s.length() == 1) return s.toUpperCase();
        s = s.replace("NUMPAD", "Num ");
        return s.substring(0, 1).toUpperCase() + s.substring(1).toLowerCase();
    }

    /** Fills in {key.hoard.talk} and the like with [E]. */
    public static String words(String s) {
        for (int i; (i = s.indexOf('{')) >= 0; ) {
            int j = s.indexOf('}', i);
            if (j < 0) break;
            s = s.substring(0, i) + "[" + name(s.substring(i + 1, j)) + "]" + s.substring(j + 1);
        }
        return s;
    }
}
