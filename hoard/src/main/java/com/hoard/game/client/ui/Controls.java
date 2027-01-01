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
        // One of ours that was put on a key they walk or fight with would be all that key does. We ask the board ourselves, so it still hears it.
        List<KeyBinding> legs = country ? legs() : java.util.Collections.<KeyBinding>emptyList();
        if (country) for (KeyBinding k : inTheWay()) if (k.getKeyCode() != 0 && hash.lookup(k.getKeyCode()) == k) hash.removeObject(k.getKeyCode());
        for (KeyBinding k : Minecraft.getMinecraft().gameSettings.keyBindings)
            if (k.getKeyCode() != 0 && OURS.equals(k.getKeyCategory()) == country && !(country && shares(k, legs))) {
                if (hash.lookup(k.getKeyCode()) != k) hash.addKey(k.getKeyCode(), k);
            }
        for (KeyBinding k : legs) if (k.getKeyCode() != 0 && hash.lookup(k.getKeyCode()) != k) hash.addKey(k.getKeyCode(), k);
    }

    private static List<KeyBinding> legs() {
        GameSettings g = Minecraft.getMinecraft().gameSettings;
        return java.util.Arrays.asList(g.keyBindForward, g.keyBindBack, g.keyBindLeft, g.keyBindRight, g.keyBindJump, g.keyBindAttack, g.keyBindUseItem);
    }

    private static boolean shares(KeyBinding k, List<KeyBinding> with) {
        for (KeyBinding o : with) if (o.getKeyCode() == k.getKeyCode()) return true;
        return false;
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
        GameSettings g = Minecraft.getMinecraft().gameSettings;
        // Whether they still want to be told how to open the inventory is for their other worlds.
        boolean hint = g.showInventoryAchievementHint;
        g.showInventoryAchievementHint = hint || Glass.hintWas();
        g.saveOptions();
        g.showInventoryAchievementHint = hint;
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

    /** Once, before the first step: we sneak and sprint with the keys they are used to, and none of ours lies on one they walk or fight with. */
    static void settleIn() {
        if (Choices.kept("keys") != null) return;
        Choices.keep("keys", "settled");
        GameSettings g = Minecraft.getMinecraft().gameSettings;
        KeyBinding sneak = find("key.hoard.sneak"), sprint = find("key.hoard.sprint");
        if (sneak == null || sprint == null) return;
        if (g.keyBindSneak.getKeyCode() != 0 && sneak.getKeyCode() == sneak.getKeyCodeDefault()) sneak.setKeyCode(g.keyBindSneak.getKeyCode());
        if (g.keyBindSprint.getKeyCode() != 0 && sprint.getKeyCode() == sprint.getKeyCodeDefault()) sprint.setKeyCode(g.keyBindSprint.getKeyCode());
        List<Integer> theirs = new ArrayList<Integer>();
        for (KeyBinding k : new KeyBinding[]{g.keyBindForward, g.keyBindBack, g.keyBindLeft, g.keyBindRight, g.keyBindJump, g.keyBindAttack, g.keyBindUseItem, sneak, sprint}) theirs.add(k.getKeyCode());
        List<Integer> all = new ArrayList<Integer>(theirs);
        for (KeyBinding k : g.keyBindings) if (OURS.equals(k.getKeyCategory())) all.add(k.getKeyCode());
        for (KeyBinding k : g.keyBindings) {
            if (!OURS.equals(k.getKeyCategory()) || k == sneak || k == sprint || k.getKeyCode() == 0 || !theirs.contains(k.getKeyCode())) continue;
            for (int c : new int[]{Keyboard.KEY_W, Keyboard.KEY_T, Keyboard.KEY_V, Keyboard.KEY_X, Keyboard.KEY_Z, Keyboard.KEY_H, Keyboard.KEY_B, Keyboard.KEY_N, Keyboard.KEY_Y}) {
                if (all.contains(c)) continue;
                all.add(c);
                k.setKeyCode(c);
                break;
            }
        }
        KeyBinding.resetKeyBindingArrayAndHash();
        save();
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
            case Keyboard.KEY_LBRACKET: return "[";
            case Keyboard.KEY_RBRACKET: return "]";
            case Keyboard.KEY_SEMICOLON: return ";";
            case Keyboard.KEY_APOSTROPHE: return "'";
            case Keyboard.KEY_COMMA: return ",";
            case Keyboard.KEY_PERIOD: return ".";
            case Keyboard.KEY_SLASH: return "/";
            case Keyboard.KEY_BACKSLASH: return "\\";
            case Keyboard.KEY_MINUS: return "-";
            case Keyboard.KEY_EQUALS: return "=";
            case Keyboard.KEY_PRIOR: return "PgUp";
            case Keyboard.KEY_NEXT: return "PgDn";
            default:
        }
        if (code < 0) return "Mouse " + (code + 101);
        String s = GameSettings.getKeyDisplayString(code);
        if (s.length() == 1) return s.toUpperCase(java.util.Locale.ROOT);
        s = s.replace("NUMPAD", "Num ");
        return s.substring(0, 1).toUpperCase(java.util.Locale.ROOT) + s.substring(1).toLowerCase(java.util.Locale.ROOT);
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
