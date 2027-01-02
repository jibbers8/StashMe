package com.hoard.game.client.ui;

import com.hoard.engine.gl.Renderer;
import com.hoard.engine.glass.Option;
import com.hoard.engine.glass.SettingsBoard;
import com.hoard.game.Hoard;

import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.SoundCategory;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.client.settings.KeyBinding;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

/** Everything the player has set for themselves, kept in config/hoard.properties. Minecraft's own are left in Minecraft's own place. */
public final class Choices {
    /** Real light, or what Minecraft would draw. */
    public static boolean rich = true;
    /** 0 gentle, 1 as it was meant, 2 cruel. */
    public static int hard = 1;
    /** Whether a word tells what each key does the first times it is of use. */
    public static boolean hints = true;
    /** What our blows cost is written over them: 0 never, 1 where it is worth knowing, 2 always. */
    public static int numbers = 2;
    /** Whether the edge of the picture shows from where somebody is about to strike whom one can only hear. */
    public static boolean warned;
    /** Whether the wheel changes what is in our hand. */
    public static boolean wheel = true;
    /** 0 near, 1 far, 2 as far as there is. */
    public static int sight = 1;
    /** How much the machine is asked to do for a picture, 0 to 2, or -1 to leave it to the renderer. */
    public static int work = -1;
    /** Large marks over whoever is burning, chilled or charged, for eyes that do not tell the colours apart. */
    public static boolean marks;
    /** Whether one press of the key for sneaking lasts until the next. */
    public static boolean latch;
    /** Nobody has chosen how much work yet, so the first minute decides. */
    static boolean unsure;
    /** Everything any part of the game has added to the settings, by the name of its page. */
    private static final List<Option> LOOK = new ArrayList<Option>(), FEEL = new ArrayList<Option>();
    private static final Properties KEPT = new Properties();
    private static File file;

    private Choices() {
    }

    /** A setting that is simply a number of somebody's, with what it is at first. */
    public interface Dial {
        float get();

        void set(float v);
    }

    static Option kept(final String id, String label, String says, final Dial d, String... names) {
        String v = KEPT.getProperty(id);
        if (v != null) try {
            d.set(Float.parseFloat(v));
        } catch (NumberFormatException e) {
            Hoard.LOG.warn("config/hoard.properties: " + id + " is not a number");
        }
        return new Option(id, label, says, names) {
            @Override
            public float get() {
                return d.get();
            }

            @Override
            public String says() {
                return id.equals("look") && Renderer.poor() ? "This card cannot draw the rich look, so it is Classic either way." : super.says();
            }

            @Override
            public void set(float v) {
                d.set(v);
                KEPT.setProperty(id, "" + v);
                if (id.equals("work") || id.equals("look") || id.equals("sight")) {
                    // From here on it is theirs, and nobody argues with it.
                    KEPT.setProperty("chose", "yes");
                    unsure = climbing = false;
                    Spare.again();
                }
            }
        };
    }

    /** For whoever owns the picture: a choice of names on the first page. */
    public static void look(String id, String label, String says, Dial d, String... names) {
        LOOK.add(kept(id, label, says, d, names));
    }

    /** For whoever owns how things feel: a slider, 0 to 1, on the second page. */
    public static void feel(String id, String label, String says, Dial d, String... names) {
        FEEL.add(kept(id, label, says, d, names));
    }

    static void load() {
        file = new File(Minecraft.getMinecraft().mcDataDir, "config/hoard.properties");
        boolean first = !file.exists();
        if (!first) try (FileInputStream in = new FileInputStream(file)) {
            KEPT.load(in);
        } catch (IOException | IllegalArgumentException e) {
            Hoard.LOG.warn("cannot read " + file, e);
        }
        unsure = !KEPT.containsKey("chose");
        // Until the fifth preview a stay on the title, where Minecraft draws thirty times a second, passed for a slow machine. What was decided there is decided anew.
        if (unsure && !KEPT.containsKey("fair")) {
            KEPT.remove("work");
            KEPT.remove("sight");
        }
        KEPT.setProperty("fair", "yes");
        final GameSettings g = Minecraft.getMinecraft().gameSettings;
        look("look", "The country", "The same country. Classic is whole cubes and clear air, and quick.", new Dial() {
            public float get() {
                return rich ? 0 : 1;
            }

            public void set(float v) {
                rich = v < .5f;
            }
        }, "Rich", "Classic");
        // A card that has to be spared everything else is spared the distance as well.
        if (Renderer.usual() == 0) sight = 0;
        look("sight", "How far you see", "Further is finer, and harder work.", new Dial() {
            public float get() {
                return sight;
            }

            public void set(float v) {
                sight = Math.round(v);
            }
        }, "Near", "Far", "Furthest");
        look("work", "How fine it is drawn", "Rich: shadows, still water, mist. Both: smooth edges, far grass.", new Dial() {
            public float get() {
                return work < 0 ? Renderer.usual() : work;
            }

            public void set(float v) {
                work = Math.round(v);
            }
        }, "Plain", "Fine", "Finest");
        // Nobody can tell from its name what a card can do. So the first time we begin with the least, and add to it for as long as it stays quick.
        // And each time after that one step more is tried: what was too much on a bad day need not be too much for good.
        climbing = unsure && work < Renderer.most() && Spare.on();
        if (climbing && work < 0) work = 0;
        feel("hard", "How hard it is", "Squire is kinder. Knight is how it was meant. Dragon is unkind.", new Dial() {
            public float get() {
                return hard;
            }

            public void set(float v) {
                hard = Math.round(v);
                if (Minecraft.getMinecraft().thePlayer != null) com.hoard.game.Hardness.say(hard);
            }
        }, "Squire", "Knight", "Dragon");
        feel("hints", "Show me the keys", "Only when one is of use, and only until you know it.", new Dial() {
            public float get() {
                return hints ? 1 : 0;
            }

            public void set(float v) {
                // Turned on again: then from the beginning, for whoever plays now.
                if (v > .5f && !hints) for (Object k : KEPT.keySet().toArray()) if (k.toString().startsWith("knows.")) KEPT.remove(k);
                hints = v > .5f;
            }
        }, "No", "Yes");
        feel("tally", "Numbers on blows", "What each of yours has cost them: every one, or only the great ones.", new Dial() {
            public float get() {
                return numbers;
            }

            public void set(float v) {
                numbers = Math.round(v);
            }
        }, "None", "Few", "All");
        feel("marks", "Marks on enemies", "Large ones can be told apart by shape, not only by colour.", new Dial() {
            public float get() {
                return marks ? 1 : 0;
            }

            public void set(float v) {
                marks = v > .5f;
            }
        }, "Small", "Large");
        feel("latch", "Sneaking", "As long as you hold the key, or from one press to the next.", new Dial() {
            public float get() {
                return latch ? 1 : 0;
            }

            public void set(float v) {
                latch = v > .5f;
            }
        }, "Hold", "Press");
        feel("shake", "Shaking", "How much a blow shakes what you see.", new Dial() {
            public float get() {
                return com.hoard.game.client.Feel.shake;
            }

            public void set(float v) {
                com.hoard.game.client.Feel.shake = v;
            }
        });
        feel("warned", "Blows from behind", "A red mark at the edge of the picture, for whoever does not hear them coming.", new Dial() {
            public float get() {
                return warned ? 1 : 0;
            }

            public void set(float v) {
                warned = v > .5f;
            }
        }, "Heard", "Shown");
        feel("wheel", "The wheel", "Whether turning it changes your weapon. The keys always do.", new Dial() {
            public float get() {
                return wheel ? 1 : 0;
            }

            public void set(float v) {
                wheel = v > .5f;
            }
        }, "Does nothing", "Changes");
        feel("slow", "Slow time", "Whether time holds its breath for the best blows.", new Dial() {
            public float get() {
                return com.hoard.game.client.Feel.slow;
            }

            public void set(float v) {
                com.hoard.game.client.Feel.slow = v;
            }
        }, "No", "Yes");
        feel("bob", "Swaying", "How much walking and swinging move your head and hands.", new Dial() {
            public float get() {
                return com.hoard.game.client.Feel.bob;
            }

            public void set(float v) {
                com.hoard.game.client.Feel.bob = v;
            }
        });
        feel("flash", "Flashes", "How bright the bright moments are.", new Dial() {
            public float get() {
                return com.hoard.game.client.Feel.flash;
            }

            public void set(float v) {
                com.hoard.game.client.Feel.flash = v;
            }
        });
        if (first) {
            fresh = true;
            save();
        }
    }

    private static boolean fresh;

    /** Once at the very first start, and not before Forge has read the keys of every mod: whoever still has Minecraft's own field of view gets ours. */
    static void arrive() {
        if (!fresh) return;
        fresh = false;
        GameSettings g = Minecraft.getMinecraft().gameSettings;
        if (!g.viewBobbing) {
            // Whoever has that turned off has a reason, and it holds for us too.
            com.hoard.game.client.Feel.bob = 0;
            KEPT.setProperty("bob", "0");
            save();
        }
        if (g.fovSetting != 70) return;
        g.fovSetting = 75;
        Controls.save();
    }

    /** Whether the player has shown that they know this key by now. */
    public static boolean knows(String lesson) {
        return KEPT.containsKey("knows." + lesson);
    }

    public static void learned(String lesson) {
        KEPT.setProperty("knows." + lesson, "yes");
        save();
    }

    /** What is written down under this name, or null. */
    static String kept(String name) {
        return KEPT.getProperty(name);
    }

    static void keep(String name, String value) {
        if (value == null) KEPT.remove(name);
        else KEPT.setProperty(name, value);
        save();
    }

    /** Whether nobody has ever been asked which of the two looks they want. */
    static boolean strange() {
        return !KEPT.containsKey("asked") && !KEPT.containsKey("look");
    }

    static void first(int look) {
        rich = look == 0;
        KEPT.setProperty("asked", "yes");
        KEPT.setProperty("look", "" + look);
        settle(6);
        save();
    }

    // ---- as much as the machine can do, and no more

    private static final float[] TOOK = new float[160];
    private static int took;
    private static float quiet = 10;

    /** Nothing that is measured in the next so many seconds says anything: the country is being built, or a page is open. */
    static void settle(float seconds) {
        quiet = Math.max(quiet, seconds);
        took = 0;
    }

    /**
     * Until somebody chooses for themselves how much work the picture may be: when the middle one of a hundred and sixty frames took
     * too long, one step less. Which of the two looks it is changes last of all, and only if it is truly slow.
     */
    static void judge(float seconds) {
        if (!unsure || !Spare.calm() || Boolean.getBoolean("hoard.steady") || !Spare.on() || !org.lwjgl.opengl.Display.isActive()) return;
        if (held()) {
            took = 0;
            return;
        }
        // Waiting for a slow screen is not being slow. 0 is a screen that does not say.
        int screen = Minecraft.getMinecraft().gameSettings.enableVsync ? org.lwjgl.opengl.Display.getDesktopDisplayMode().getFrequency() : 0;
        if (screen > 0 && screen < 45) return;
        if (quiet > 0) {
            quiet -= Math.min(.25f, seconds);
            return;
        }
        TOOK[took++] = seconds;
        // A machine that slow does not need to be asked a hundred and sixty times.
        if (took < TOOK.length && !(took >= 24 && seconds > .12f)) return;
        float[] l = java.util.Arrays.copyOf(TOOK, took);
        java.util.Arrays.sort(l);
        float middle = l[l.length / 2];
        took = 0;
        if (work < 0) work = Renderer.usual();
        if (middle < .024f || work == 0 && sight == 0 && (!rich || middle < .066f)) return;
        if (work > 0) work--;
        else if (sight > 0) sight--;
        else rich = false;
        // If we had only been trying whether there is room for more, nobody has to be told that there is not.
        boolean tell = !climbing, now = rich;
        climbing = false;
        settle(4);
        if (now != rich) Glass.small("Now drawn in Classic, to keep it smooth. Settings can change it back.");
        else if (tell) Glass.small("Drawing more simply, to keep it smooth. Settings can change it back.");
        KEPT.setProperty("work", "" + work);
        KEPT.setProperty("look", rich ? "0" : "1");
        KEPT.setProperty("sight", "" + sight);
        save();
    }

    /** Outside a world Minecraft itself holds everything to thirty pictures a second, which says nothing about the machine. */
    private static boolean held() {
        return Minecraft.getMinecraft().getLimitFramerate() < 45;
    }

    private static boolean climbing;
    private static float climbed;
    private static int quick, all;

    /** The first time on this machine: three seconds of frames that are nearly all quick, and there is room for one step more. */
    static void climb(float seconds) {
        if (!climbing) return;
        if (held()) {
            climbed = quick = all = 0;
            return;
        }
        int cap = Minecraft.getMinecraft().gameSettings.limitFramerate;
        climbed += seconds;
        all++;
        if (seconds < Math.max(.0205f, 1.15f / cap)) quick++;
        if (climbed < 3) return;
        boolean room = quick > all * .85f;
        climbed = quick = all = 0;
        if (!room) return;
        if (sight == 0 && Renderer.usual() > 0) {
            sight = 1;
            KEPT.setProperty("sight", "1");
            save();
            settle(1);
            return;
        }
        if (work < Renderer.most()) {
            work++;
            settle(1);
        }
        if (work < Renderer.most()) return;
        // The last step is still to be judged, but it stands.
        KEPT.setProperty("work", "" + work);
        save();
    }

    /** One step less, at once, if nobody has said that it must be as it is. */
    static boolean lower() {
        if (!unsure) return false;
        if (work < 0) work = Renderer.usual();
        if (work == 0) return false;
        work--;
        climbing = false;
        settle(4);
        KEPT.setProperty("work", "" + work);
        save();
        return true;
    }

    public static void save() {
        try {
            file.getParentFile().mkdirs();
            File t = new File(file.getPath() + ".new");
            try (FileOutputStream out = new FileOutputStream(t)) {
                KEPT.store(out, "Hoard");
            }
            java.nio.file.Files.move(t.toPath(), file.toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            Hoard.LOG.warn("cannot write " + file, e);
        }
    }

    private static Option plain(String id, String label, String says, final Dial d, final String unit, String... names) {
        return new Option(id, label, says, names) {
            @Override
            public float get() {
                return d.get();
            }

            @Override
            public void set(float v) {
                d.set(v);
            }

            @Override
            public String shown() {
                return unit == null ? super.shown() : unit.isEmpty() ? "" + Math.round(30 + 80 * get()) : unit;
            }
        };
    }

    private static Option sound(final SoundCategory c, String label, String says) {
        final GameSettings g = Minecraft.getMinecraft().gameSettings;
        return plain("sound." + c.getCategoryName(), label, says, new Dial() {
            public float get() {
                return g.getSoundLevel(c);
            }

            public void set(float v) {
                g.setSoundLevel(c, v);
            }
        }, null);
    }

    static SettingsBoard board(final Runnable after) {
        final Minecraft mc = Minecraft.getMinecraft();
        final GameSettings g = mc.gameSettings;
        List<Option> look = new ArrayList<Option>(LOOK), feel = new ArrayList<Option>(FEEL), sound = new ArrayList<Option>();
        look.add(plain("text", "Size of words", "How big everything on the glass is. Fit chooses for you.", new Dial() {
            public float get() {
                return Math.min(4, g.guiScale);
            }

            public void set(float v) {
                g.guiScale = Math.round(v);
                Resize.soon();
            }
        }, null, "Fit", "1", "2", "3", "4"));
        look.add(plain("fov", "How wide you see", "In degrees, up and down.", new Dial() {
            public float get() {
                return (g.fovSetting - 30) / 80;
            }

            public void set(float v) {
                g.fovSetting = Math.round(30 + 80 * v);
            }
        }, ""));
        look.add(plain("vsync", "Wait for the screen", "No torn pictures, and your hand is a little later.", new Dial() {
            public float get() {
                return g.enableVsync ? 1 : 0;
            }

            public void set(float v) {
                g.enableVsync = v > .5f;
                org.lwjgl.opengl.Display.setVSyncEnabled(g.enableVsync);
                settle(4);
            }
        }, null, "No", "Yes"));
        look.add(plain("limit", "Pictures a second", "At most. Fewer keep the machine cool and quiet.", new Dial() {
            public float get() {
                return g.limitFramerate < 90 ? 0 : g.limitFramerate < 250 ? 1 : 2;
            }

            public void set(float v) {
                // 260 is Minecraft's own for as many as there are.
                g.limitFramerate = v < .5f ? 60 : v < 1.5f ? 120 : 260;
                settle(4);
            }
        }, null, "60", "120", "Any"));
        if (Pane.OURS) look.add(plain("window", "The window", "Borderless fills the screen, and lets you switch to other programs at once. " + Pane.name(), new Dial() {
            public float get() {
                return Pane.asked() || mc.isFullScreen() ? 1 : 0;
            }

            public void set(float v) {
                Pane.ask(v > .5f);
            }
        }, null, "Window", "Borderless"));
        else look.add(plain("full", "The window", "", new Dial() {
            public float get() {
                return mc.isFullScreen() ? 1 : 0;
            }

            public void set(float v) {
                if (v > .5f != mc.isFullScreen()) mc.toggleFullscreen();
            }
        }, null, "Window", "Whole screen"));
        feel.add(plain("mouse", "Mouse", "How quickly you look round.", new Dial() {
            public float get() {
                return g.mouseSensitivity;
            }

            public void set(float v) {
                g.mouseSensitivity = v;
            }
        }, null));
        // What is there so that everybody can play it, on a page of its own: together they would not fit.
        List<Option> ease = new ArrayList<Option>();
        for (Option o : FEEL) if (EASE.contains(o.id)) ease.add(o);
        feel.removeAll(ease);
        ease.add(0, plain("invert", "Mouse up and down", "Turned over, pushing it away from you looks down.", new Dial() {
            public float get() {
                return g.invertMouse ? 1 : 0;
            }

            public void set(float v) {
                g.invertMouse = v > .5f;
            }
        }, null, "As it is", "Turned over"));
        sound.add(sound(SoundCategory.MASTER, "Everything", ""));
        sound.add(sound(SoundCategory.MUSIC, "Music", ""));
        sound.add(sound(SoundCategory.PLAYERS, "Blows and spells", ""));
        sound.add(sound(SoundCategory.MOBS, "Voices and creatures", "Everybody who talks, too. And your dragon."));
        sound.add(sound(SoundCategory.AMBIENT, "Wind, water, fire", "And birds. There are not many birds."));
        List<SettingsBoard.Group> groups = new ArrayList<SettingsBoard.Group>();
        groups.add(new SettingsBoard.Group("Look", "How the country is shown, and how hard that is for your machine.", look));
        groups.add(new SettingsBoard.Group("Play", "How hard it is, and how much you are told.", feel));
        groups.add(new SettingsBoard.Group("Comfort", "For hands, eyes and stomachs: whatever would keep you from playing.", ease));
        groups.add(new SettingsBoard.Group("Sound", "How loud each of them is.", sound));
        List<SettingsBoard.KeyLine> keys = new ArrayList<SettingsBoard.KeyLine>();
        for (String[] k : KEYS) if (Controls.find(k[0]) != null) keys.add(line(k[0], k[1]));
        return new SettingsBoard(groups, keys, new Runnable() {
            @Override
            public void run() {
                save();
                Controls.save();
                after.run();
            }
        });
    }

    private static final List<String> EASE = java.util.Arrays.asList("latch", "wheel", "marks", "warned", "shake", "bob", "flash");
    private static final String[][] KEYS = {{"key.forward", "Walk on"}, {"key.back", "Back away"}, {"key.left", "Left"}, {"key.right", "Right"}, {"key.jump", "Jump"}, {"key.hoard.sprint", "Sprint"}, {"key.hoard.sneak", "Sneak"},
            {"key.attack", "Strike"}, {"key.use", "Guard or aim"}, {"key.hoard.spell1", "First spell"}, {"key.hoard.spell2", "Second spell"}, {"key.hoard.spell3", "Third spell"},
            {"key.hoard.dragon", "Your dragon"}, {"key.hoard.drink", "Drink"}, {"key.hoard.first", "First weapon"}, {"key.hoard.second", "Second weapon"}, {"key.hoard.inspect", "Look at weapon"},
            {"key.hoard.talk", "Talk and take"}, {"key.hoard.pack", "Pack"}, {"key.hoard.map", "Map"}, {"key.screenshot", "Take a picture"}, {"key.togglePerspective", "See yourself"}};

    private static SettingsBoard.KeyLine line(final String id, final String label) {
        final KeyBinding k = Controls.find(id);
        return new SettingsBoard.KeyLine() {
            @Override
            public String label() {
                return label;
            }

            @Override
            public String key() {
                return Controls.name(k.getKeyCode());
            }

            @Override
            public void set(int code) {
                k.setKeyCode(code);
                KeyBinding.resetKeyBindingArrayAndHash();
            }

            @Override
            public void usual() {
                set(k.getKeyCodeDefault());
            }

            @Override
            public String clash() {
                if (k.getKeyCode() != 0) for (String[] o : KEYS) {
                    KeyBinding b = Controls.find(o[0]);
                    if (b != null && b != k && b.getKeyCode() == k.getKeyCode()) return o[1];
                }
                return null;
            }
        };
    }
}
