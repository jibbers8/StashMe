package com.hoard.rpg;

import com.hoard.engine.glass.Board;
import com.hoard.engine.glass.Hud;
import com.hoard.engine.glass.JoinBoard;
import com.hoard.engine.glass.Letters;
import com.hoard.engine.glass.LookBoard;
import com.hoard.engine.glass.Option;
import com.hoard.engine.glass.PauseBoard;
import com.hoard.engine.glass.Pic;
import com.hoard.engine.glass.Ruler;
import com.hoard.engine.glass.SettingsBoard;
import com.hoard.engine.glass.ShutBoard;
import com.hoard.engine.glass.TitleBoard;
import com.hoard.engine.land.Places;
import com.hoard.rpg.glass.Bag;
import com.hoard.rpg.glass.Chart;
import com.hoard.rpg.glass.HearthPage;
import com.hoard.rpg.glass.NameBoard;
import com.hoard.rpg.glass.PackBoard;
import com.hoard.rpg.glass.ShopPage;
import com.hoard.rpg.glass.TalkBoard;
import com.hoard.rpg.story.After;
import com.hoard.rpg.story.Facts;
import com.hoard.rpg.story.Heard;
import com.hoard.rpg.story.People;
import com.hoard.rpg.story.Quests;
import com.hoard.rpg.story.Tale;
import com.hoard.rpg.story.Things;

import org.junit.Test;

import java.io.File;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/** Every page is drawn at every size a glass can have, with as much on it as there can be, and measured: no word leaves the glass or its leaf, and none lies on another. */
public class FitsTest {
    /** The least there is; the usual windows; whole screens at every size of words; and a tall one. */
    private static final int[][] GLASS = {{320, 240}, {427, 240}, {480, 270}, {512, 288}, {640, 360}, {960, 540}, {1920, 1080}, {360, 640}, {320, 256}};
    /** As long as what stands on a key gets. */
    private static final String KEY = "R Shift";
    private static final String NAME = "WWWWWWWWWWWWWW", FRIEND = "WWWWWWWWWWWWWWWW";

    private final Map<String, Set<String>> wrong = new TreeMap<String, Set<String>>();

    private static final Board.Host HOST = new Board.Host() {
        @Override
        public void noise(String name, float volume, float pitch) {
        }

        @Override
        public void close() {
        }

        @Override
        public String key(String control) {
            return KEY;
        }
    };

    private void tell(String page, Ruler r) {
        for (String s : r.wrong()) {
            String k = page + ": " + s;
            if (!wrong.containsKey(k)) wrong.put(k, new LinkedHashSet<String>());
            wrong.get(k).add(r.wide + "x" + r.high);
        }
    }

    private void none() {
        StringBuilder b = new StringBuilder();
        for (Map.Entry<String, Set<String>> e : wrong.entrySet()) b.append('\n').append(e.getKey()).append("  at ").append(e.getValue());
        assertTrue(wrong.size() + " do not fit:" + b, wrong.isEmpty());
    }

    private static void still(Board b, Ruler r, float mx, float my, int frames) {
        for (int i = 0; i < frames; i++) {
            r.clean();
            b.frame(r, mx, my, .1f);
        }
    }

    /** The middle of each thing on it that can be chosen, and what it is called. */
    private static List<Object[]> spots(Board b) {
        try {
            Field f = Board.class.getDeclaredField("before");
            f.setAccessible(true);
            List<Object[]> out = new ArrayList<Object[]>();
            for (Object s : (List<?>) f.get(b)) {
                float[] v = new float[4];
                String id = null;
                for (Field g : s.getClass().getDeclaredFields()) {
                    g.setAccessible(true);
                    if (g.getName().equals("id")) id = (String) g.get(s);
                    int at = Arrays.asList("x", "y", "w", "h").indexOf(g.getName());
                    if (at >= 0) v[at] = g.getFloat(s);
                }
                out.add(new Object[]{id, v[0] + v[2] / 2, v[1] + v[3] / 2, v});
            }
            return out;
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    /** Looks at it, and then at everything on it. */
    private void look(String page, Board b, Ruler r) {
        b.host = HOST;
        still(b, r, 0, 0, 25);
        tell(page, r);
        for (Object[] s : spots(b)) {
            float[] v = (float[]) s[3];
            if (v[0] < 0 || v[1] < 0 || v[0] + v[2] > r.wide || v[1] + v[3] > r.high) {
                String k = page + ": " + s[0] + " cannot be reached";
                if (!wrong.containsKey(k)) wrong.put(k, new LinkedHashSet<String>());
                wrong.get(k).add(r.wide + "x" + r.high);
            }
            still(b, r, (Float) s[1], (Float) s[2], 3);
            tell(page, r);
        }
    }

    private static List<Ruler> glasses() {
        List<Ruler> l = new ArrayList<Ruler>();
        for (int[] g : GLASS) l.add(new Ruler(g[0], g[1]));
        return l;
    }

    // ---- what is on them

    /** The same as in the other tests: whoever asks first for the things fills the list for all of them. */
    private static Places marks() {
        Places p = new Places();
        for (int i = 1; i <= 10; i++) p.mark("hearth " + i, 0, 0, 0, 0, 0);
        for (int i = 1; i <= 7; i++) p.mark("stones " + i, 0, 0, 0, 0, 0);
        for (int i = 1; i <= 11; i++) p.mark("shrine " + i, 0, 0, 0, 0, 0);
        return p;
    }

    private static Places places() {
        Places p = new Places();
        for (int i = 1; i <= 10; i++) p.mark("hearth " + i, 90 * i, 70, 1000 - 90 * i, 0, 0);
        for (int i = 1; i <= 7; i++) p.mark("stones " + i, 120 * i, 70, 300, 0, 0);
        for (int i = 1; i <= 11; i++) p.mark("shrine " + i, 80 * i, 70, 120, 0, 0);
        int n = 0;
        for (Lands.Land l : Lands.all()) p.mark(l.mark, 100 + n % 5 * 200, 70, 100 + n++ / 5 * 220, 0, 0);
        return p;
    }

    /** A map of nothing, all of it seen: the land itself is made by something else, and takes a minute. */
    private static Chart chart() {
        try {
            Class<?> u = Class.forName("sun.misc.Unsafe");
            Field f = u.getDeclaredField("theUnsafe");
            f.setAccessible(true);
            Chart c = (Chart) u.getMethod("allocateInstance", Class.class).invoke(f.get(null), Chart.class);
            for (Field g : Chart.class.getDeclaredFields()) {
                if (java.lang.reflect.Modifier.isStatic(g.getModifiers())) continue;
                g.setAccessible(true);
                if (g.getType() == int[].class) g.set(c, new int[Chart.SIZE * Chart.SIZE]);
                else if (g.getType() == Pic.class) g.set(c, new Pic(Chart.SIZE, Chart.SIZE));
                else if (g.getType() == byte[].class) {
                    byte[] b = new byte[Chart.ACROSS * Chart.ACROSS / 8];
                    Arrays.fill(b, (byte) -1);
                    g.set(c, b);
                }
            }
            return c;
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    private static Tale tale(final boolean ledger) {
        Tale t = new Tale();
        t.hands = new Tale.Hands() {
            @Override
            public void give(String id, int n) {
            }

            @Override
            public void take(String id) {
            }

            @Override
            public void act(String what, String which) {
            }

            @Override
            public void moved(Quests.Quest q, int step) {
            }

            @Override
            public int items(String id) {
                return ledger ? 1 : 0;
            }
        };
        return t;
    }

    /** Somebody who has everything, and all of it still to do. */
    private static Bag full(int step) {
        Bag b = new Bag();
        for (Weapon w : Weapons.all()) b.weapons.put(w.id, 4);
        b.hand = new String[]{"gatekeeper", "briar"};
        b.worn = new String[]{"fork", "snail", "salt"};
        int i = 0;
        for (Spell s : Spell.values()) {
            if (i < 3) b.ready[i++] = s.id;
            b.spells.add(s);
        }
        b.charms.addAll(Arrays.asList(Charm.values()));
        for (Armour a : Armour.values()) b.armours.add(a.id);
        for (Skill s : Skill.values()) if (s.ordinal() % 3 != 1) b.skills.add(s);
        b.points = 2;
        b.ends = 88888;
        b.flasks = b.flasksMost = 5;
        b.dragon = NAME;
        b.stage = 4;
        b.x = 500;
        b.z = 500;
        b.way = new double[]{300, 70, 300};
        b.tale = tale(true);
        b.tale.raise("dawn");
        for (int k = 1; k <= 10; k++) b.tale.raise("hearth." + k);
        for (String d : new String[]{"hawthorn", "dirge", "kiln"}) b.tale.raise("freed." + d);
        for (Quests.Quest q : Quests.all()) {
            if (q.id.equals("dead") && step < 0) continue;
            for (int k = 1; k <= q.steps.size() && (step < 0 || k <= step); k++) b.tale.go(q.id, k);
            if (step < 0 || step > q.steps.size()) b.tale.finish(q.id);
        }
        b.tale.raise("found.sun");
        b.asks = new Bag.Asks() {
            @Override
            public void ask(String what, String id, int slot) {
            }

            @Override
            public void buy(String shop, String id) {
            }

            @Override
            public void follow(String quest) {
            }

            @Override
            public void go(int hearth) {
            }
        };
        return b;
    }

    // ---- the pages

    @Test
    public void thePack() {
        Chart chart = chart();
        for (Ruler r : glasses()) for (int page = 0; page < 6; page++) for (int step : page == PackBoard.JOURNAL ? new int[]{1, 2, 3, 5, 8, -1} : new int[]{1}) {
            look("pack " + page, new PackBoard(full(step), chart, places(), page), r);
        }
        for (Ruler r : glasses()) for (int page = 0; page < 5; page++) {
            Bag none = new Bag();
            none.hand = new String[]{"", ""};
            look("empty pack " + page, new PackBoard(none, chart, places(), page), r);
        }
        none();
    }

    @Test
    public void theHearth() {
        for (Ruler r : glasses()) for (int at = 1; at <= 10; at++) {
            Bag bag = full(2);
            final boolean evening = at % 2 == 0;
            HearthPage.Acts acts = new HearthPage.Acts() {
                @Override
                public void pack(int page) {
                }

                @Override
                public void burn() {
                }

                @Override
                public boolean evening() {
                    return evening;
                }

                @Override
                public void sit() {
                }
            };
            look("hearth", new HearthPage(bag, chart(), places(), at, acts), r);
            if (at > 1) continue;
            for (String go : Beaten.DREAMS ? new String[]{"To another hearth", "Take back your skills", "Dream of an old fight"} : new String[]{"To another hearth", "Take back your skills"}) {
                HearthPage p = new HearthPage(bag, chart(), places(), at, acts);
                p.host = HOST;
                still(p, r, 0, 0, 6);
                boolean found = false;
                for (Object[] s : spots(p)) if (s[0].equals(go)) {
                    found = true;
                    assertTrue(p.click((Float) s[1], (Float) s[2], 0));
                }
                assertTrue(go, found);
                look("hearth, " + go, p, r);
            }
        }
        none();
    }

    @Test
    public void theShops() {
        for (Ruler r : glasses()) for (String shop : new String[]{"smith", "chandler", "inn", "handcart"}) for (boolean rich : new boolean[]{true, false}) {
            Bag b = full(2);
            if (shop.equals("smith") && !rich) for (String w : b.weapons.keySet()) b.weapons.put(w, 1);
            if (!shop.equals("smith")) b.weapons.clear();
            b.charms.clear();
            if (!rich) b.ends = 0;
            look(shop, new ShopPage(shop, "x", b, new ShopPage.Acts() {
                @Override
                public int price(int level) {
                    return 480;
                }

                @Override
                public void clang() {
                }

                @Override
                public void out() {
                }
            }), r);
        }
        none();
    }

    private static final Facts ALL = new Facts() {
        @Override
        public int step(String quest) {
            return 1;
        }

        @Override
        public boolean flag(String name) {
            return true;
        }

        @Override
        public int items(String id) {
            return 9;
        }
    };

    @Test
    public void theTalks() {
        for (Ruler r : glasses()) {
            if (r.wide > 700) continue;
            for (People.Person p : People.all()) for (People.Say s : p.says) {
                final boolean[] over = {false};
                TalkBoard b = new TalkBoard(p.name, s.nodes, ALL, new TalkBoard.Acts() {
                    @Override
                    public void said(int node, int answer) {
                    }

                    @Override
                    public void how(String how) {
                    }

                    @Override
                    public void letter(char c) {
                    }

                    @Override
                    public void done() {
                        over[0] = true;
                    }
                });
                b.host = HOST;
                b.start();
                still(b, r, 0, 0, 5);
                for (int i = 0; i < 60 && !over[0]; i++) {
                    b.use();
                    b.click(0, 0, 0);
                    still(b, r, 0, 0, 5);
                    tell("talk, " + p.id, r);
                    b.key('1', 2);
                    still(b, r, 0, 0, 2);
                }
            }
        }
        none();
    }

    @Test
    public void theFront() {
        for (Ruler r : glasses()) for (int last = -1; last < 3; last++) {
            List<TitleBoard.Book> books = new ArrayList<TitleBoard.Book>();
            for (int i = 0; i < 3; i++) {
                TitleBoard.Book b = new TitleBoard.Book();
                b.empty = i > last;
                b.dragon = NAME;
                b.place = HearthPage.NAMES[i == 0 ? 8 : i == 1 ? 9 : 2];
                b.played = "1234 hours";
                b.freed[3] = last == 2;
                books.add(b);
            }
            final int at = last;
            TitleBoard.Acts acts = new TitleBoard.Acts() {
                @Override
                public void play(int book) {
                }

                @Override
                public void burn(int book) {
                }

                @Override
                public void settings() {
                }

                @Override
                public void minecraft() {
                }

                @Override
                public void quit() {
                }

                @Override
                public int last() {
                    return at;
                }
            };
            look("title", new TitleBoard(books, acts).awake(false), r);
            TitleBoard b = new TitleBoard(books, acts).awake(true);
            look("books", b, r);
            for (Object[] s : spots(b)) if (((String) s[0]).startsWith("burn")) b.click((Float) s[1], (Float) s[2], 0);
            look("burning", b, r);
        }
        for (Ruler r : glasses()) {
            for (final boolean open : new boolean[]{true, false}) for (final boolean ours : new boolean[]{true, false}) for (final boolean goes : new boolean[]{true, false}) {
                PauseBoard b = new PauseBoard(new PauseBoard.Acts() {
                    @Override
                    public boolean ours() {
                        return ours;
                    }

                    @Override
                    public boolean open() {
                        return open;
                    }

                    @Override
                    public boolean let() {
                        return goes;
                    }

                    @Override
                    public String address() {
                        return "255.255.255.255:55555";
                    }

                    @Override
                    public boolean pack() {
                        return true;
                    }

                    @Override
                    public void act(String id) {
                    }
                });
                look("pause", b, r);
                for (Object[] s : spots(b)) if (s[0].equals("friends")) b.click((Float) s[1], (Float) s[2], 0);
                look("pause", b, r);
            }
            for (final int many : new int[]{0, 3}) look("join", new JoinBoard("a-long-name-for-a-machine.somewhere.in.the.world.example.com:55555", new JoinBoard.Acts() {
                @Override
                public List<String> found() {
                    return Collections.nCopies(many, FRIEND + "'s");
                }

                @Override
                public String where(int found) {
                    return "";
                }

                @Override
                public String pasted(int code) {
                    return null;
                }

                @Override
                public void deaf() {
                }

                @Override
                public void knock(String address) {
                }
            }), r);
            for (String why : new String[]{"Connection refused: no further information", "Server closed", "", "Timed out", "Internal Exception: io.netty.handler.codec.DecoderException: java.lang.IndexOutOfBoundsException: readerIndex(5) + length(1) exceeds writerIndex(5)"}) look("shut", new ShutBoard(why), r);
            NameBoard n = new NameBoard(x -> {
            });
            n.host = HOST;
            for (char k : NAME.toCharArray()) n.key(k, 30);
            look("name", n, r);
        }
        none();
    }

    /** Which of the settings there are is known only inside the game, but what they say is written in one place. */
    @Test
    public void theSettings() throws Exception {
        String src = source("game/client/ui/Choices.java");
        Map<String, String> kept = new TreeMap<String, String>();
        List<Option> all = new ArrayList<Option>();
        Matcher m = Pattern.compile("\\b(?:plain|sound|look|feel)\\((?:\"(\\w+)\"|SoundCategory\\.\\w+), \"([^\"]+)\", \"([^\"]*)\"").matcher(src);
        while (m.find()) {
            // The names of its choices are the last strings before the call is over.
            int end = src.indexOf("\n        }", m.end());
            List<String> names = new ArrayList<String>();
            String rest = m.group(1) == null ? "" : src.substring(end, src.indexOf(';', end));
            Matcher q = Pattern.compile("\"([^\"]*)\"").matcher(rest);
            while (q.find()) if (!q.group(1).isEmpty()) names.add(q.group(1));
            final boolean slider = names.isEmpty();
            String id = m.group(1) == null ? "sound" + all.size() : m.group(1);
            kept.put(id, m.group(2));
            all.add(new Option(id, m.group(2), m.group(3), names.toArray(new String[0])) {
                private float v = slider ? 1 : 0;

                @Override
                public float get() {
                    return v;
                }

                @Override
                public void set(float to) {
                    v = to;
                }
            });
        }
        assertTrue("found " + kept, all.size() >= 18);
        List<SettingsBoard.KeyLine> keys = new ArrayList<SettingsBoard.KeyLine>();
        Matcher k = Pattern.compile("\\{\"key\\.[\\w.]+\", \"([^\"]+)\"\\}").matcher(src);
        List<String> labels = new ArrayList<String>();
        while (k.find()) labels.add(k.group(1));
        assertTrue("" + labels, labels.size() >= 20);
        for (final String label : labels) keys.add(new SettingsBoard.KeyLine() {
            @Override
            public String label() {
                return label;
            }

            @Override
            public String key() {
                return KEY;
            }

            @Override
            public void set(int code) {
            }

            @Override
            public void usual() {
            }

            @Override
            public String clash() {
                return "Second weapon";
            }
        });
        for (Ruler r : glasses()) {
            for (int i = 0; i < all.size(); i += 8) {
                // Eight is as many as there are on any page.
                List<Option> some = all.subList(i, Math.min(all.size(), i + 8));
                List<SettingsBoard.Group> g = new ArrayList<SettingsBoard.Group>();
                for (String n : new String[]{"Look", "Feel", "Ease", "Sound"}) g.add(new SettingsBoard.Group(n, some));
                look("settings", new SettingsBoard(g, keys, () -> {
                }), r);
            }
            SettingsBoard b = new SettingsBoard(new ArrayList<SettingsBoard.Group>(), keys, () -> {
            });
            look("keys", b, r);
            for (int turn = 0; turn < 12; turn++) b.wheel(-1);
            look("keys", b, r);
            for (Object[] s : spots(b)) if (((String) s[0]).startsWith("key")) {
                b.click((Float) s[1], (Float) s[2], 0);
                still(b, r, (Float) s[1], (Float) s[2], 2);
                tell("keys", r);
                b.back();
            }
            Matcher l = Pattern.compile("new LookBoard\\(\"([^\"]+)\", \"([^\"]+)\", \"([^\"]+)\", \"([^\"]+)\"").matcher(everything());
            assertTrue(l.find());
            look("the first question", new LookBoard(l.group(1), l.group(2), l.group(3), l.group(4), side -> {
            }), r);
        }
        none();
    }

    // ---- over the world

    private static String source(String file) throws Exception {
        File f = new File(FitsTest.class.getResource("/assets/hoard/sounds.json").toURI()).getParentFile().getParentFile().getParentFile();
        for (String at : new String[]{"../java/com/hoard/", "../../../src/main/java/com/hoard/"}) {
            File g = new File(f, at + file);
            if (g.isFile()) return new String(Files.readAllBytes(g.toPath()), StandardCharsets.UTF_8);
            if (!g.isDirectory()) continue;
            StringBuilder b = new StringBuilder();
            all(g, b);
            return b.toString();
        }
        throw new AssertionError("no source beside " + f);
    }

    private static void all(File dir, StringBuilder to) throws Exception {
        for (File g : dir.listFiles()) {
            if (g.isDirectory()) all(g, to);
            else if (g.getName().endsWith(".java")) to.append(new String(Files.readAllBytes(g.toPath()), StandardCharsets.UTF_8));
        }
    }

    private static String every;

    private static synchronized String everything() throws Exception {
        if (every == null) every = source("");
        return every;
    }

    /** All that is said by these calls anywhere in the game, as far as it is written down and not put together. */
    private static Set<String> said(String call) throws Exception {
        Set<String> l = new TreeSet<String>();
        Matcher m = Pattern.compile("\\b(?:" + call + ")\\(([^;]*);").matcher(everything());
        while (m.find()) {
            Matcher q = Pattern.compile("\"((?:[^\"\\\\]|\\\\.)*)\"").matcher(m.group(1));
            while (q.find()) l.add(q.group(1).replace("\\\"", "\"").replaceAll("\\{[^}]*\\}", "[" + KEY + "]"));
        }
        return l;
    }

    private static Hud hud(Ruler r, boolean much) {
        Hud h = new Hud();
        Hud.Now n = h.now;
        n.health = 3;
        n.most = 40;
        n.focus = 1;
        n.flasks = n.flasksMost = 5;
        n.coins = 1234;
        n.weapons[0] = "gatekeeper";
        n.weapons[1] = "briar";
        n.packKey = KEY;
        n.drink = n.dragonKey = KEY;
        n.dragon = "dragon.4";
        n.dragonDoes = "breathes";
        if (much) for (int i = 0; i < 3; i++) {
            n.spells[i] = Spell.values()[i].id;
            n.spellKeys[i] = KEY;
        }
        return h;
    }

    private void told(String what, Hud h, Ruler r, float seconds) {
        for (float t = 0; t < seconds; t += .1f) {
            r.clean();
            h.draw(r, .1f);
        }
        tell(what, r);
    }

    @Test
    public void overTheWorld() throws Exception {
        Set<String> hints = said("hint|new Lesson|w = "), lines = said("say"), notes = said("note"), small = said("small");
        for (Things.Thing t : Things.all(marks())) if (!t.words.equals("-")) hints.add("[" + KEY + "]  " + t.words);
        for (People.Person p : People.all()) hints.add("[" + KEY + "]  Talk to " + p.called);
        hints.add("[" + KEY + "]  Hold to pull " + FRIEND + " up");
        for (Quests.Quest q : Quests.all()) notes.add(q.name + ", done");
        assertTrue(hints.size() > 60 && lines.size() > 8 && notes.size() > 5 && small.size() > 1);
        for (Ruler r : glasses()) {
            for (boolean much : new boolean[]{true, false}) for (String s : hints) {
                Hud h = hud(r, much);
                h.now.hint = s;
                told("hint", h, r, 1);
            }
            for (String s : lines) {
                Hud h = hud(r, false);
                h.now.hint = "[" + KEY + "]  Talk to somebody";
                h.say(s);
                told("say", h, r, .8f);
            }
            for (String s : notes) {
                Hud h = hud(r, true);
                for (int i = 0; i < 3; i++) h.note("quest.road", s);
                told("note", h, r, 1.5f);
            }
            for (String s : small) {
                Hud h = hud(r, true);
                h.now.quest = "Ten Good Knights";
                h.now.questStep = "Find the knights' rings, mostly at shrines, for the Queen";
                h.small(s);
                told("small", h, r, 1.5f);
            }
            for (Lands.Land l : Lands.all()) {
                Hud h = hud(r, true);
                h.place(l.name, l.says);
                told("place", h, r, 2);
            }
            for (Foe f : Foe.all()) {
                if (f.way != Foe.Way.DRAGON && !f.grand()) continue;
                Hud h = hud(r, true);
                Hud.Foe o = new Hud.Foe();
                o.name = f.name;
                o.boss = true;
                h.now.foes.add(o);
                told("boss", h, r, 2);
            }
            for (Weapon w : Weapons.all()) found(r, w.name, w.how + "|" + w.says, w.family.name);
            for (Charm c : Charm.values()) found(r, c.name, c.says, "Charm");
            for (Armour a : Armour.values()) found(r, a.name, a.says, "Armour");
            for (Spell s : Spell.values()) found(r, s.name, s.says, "Spell, on [" + KEY + "]");
            for (Items.Item i : Items.all()) found(r, i.name, i.says, "");
            found(r, "You could learn something", "There is a skill to choose: [" + KEY + "]", "");
            for (String by : new String[]{"", FRIEND}) {
                Hud h = hud(r, true);
                h.now.left = 19;
                h.now.pull = by.isEmpty() ? 0 : .5f;
                h.now.puller = by;
                told("kneeling", h, r, 1);
            }
            for (int i = 0; i < 9; i++) {
                Hud h = hud(r, true);
                h.now.seen = 0;
                h.now.dying = true;
                told("dying", h, r, 3);
            }
            for (Heard o : Heard.all()) {
                Hud h = hud(r, false);
                h.now.heard = o.words;
                h.now.heardX = r.wide / 2f;
                h.now.heardY = r.high / 2f;
                h.now.heardSeen = 1;
                told("heard", h, r, .2f);
            }
        }
        none();
    }

    private void found(Ruler r, String name, String says, String kind) {
        Hud h = hud(r, true);
        h.found("weapon.squire", name, says, kind);
        h.note("quest.road", "The Long Way Round");
        told("found", h, r, 1.5f);
    }

    /** The end of it is drawn by the game, but always by the same two rules: a name in the large hand, and lines under it no wider than this. */
    @Test
    public void whatBecameOfEverybody() {
        for (String[] a : After.of(ALL, NAME)) {
            assertTrue(a[0], Letters.QUILL.width(a[0]) < 300);
            assertTrue(a[0] + " " + a[1], Letters.PLAIN.wrap(a[1], 280).size() <= 3);
        }
        assertEquals(0, wrong.size());
    }
}
