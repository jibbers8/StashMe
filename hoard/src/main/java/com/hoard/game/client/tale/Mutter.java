package com.hoard.game.client.tale;

import com.hoard.engine.glass.Hud;
import com.hoard.game.client.Noises;
import com.hoard.game.client.roam.Feud;
import com.hoard.game.client.ui.Glass;
import com.hoard.game.client.ui.Hold;
import com.hoard.rpg.quarrel.Lines;
import com.hoard.rpg.quarrel.News;
import com.hoard.rpg.story.Heard;

import net.minecraft.client.entity.EntityPlayerSP;

import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** People talking to themselves, and to whoever is passing. One of them at a time, and none of them twice until they have run out. */
final class Mutter {
    private static final Set<Heard> SAID = new HashSet<Heard>();
    /** By name, the tick they may speak again. */
    private static final Map<String, Integer> REST = new HashMap<String, Integer>();
    /** Who is at the inn of an evening, or on the square, and has heard something about the roads. */
    private static final List<String> HEAR = Arrays.asList("innkeep", "townsman 1", "townsman 2", "townsman 3", "townsman 4", "townswoman 1", "townswoman 2", "townswoman 4", "groom", "ferryman");
    private static final Set<String> TOLD = new HashSet<String>();
    private static Folk.One who;
    private static Heard what;
    private static int age, last, quiet = 60, now;

    private Mutter() {
    }

    static void clear() {
        who = null;
        SAID.clear();
        REST.clear();
        TOLD.clear();
        quiet = 60;
    }

    static boolean saying(Folk.One o) {
        return who == o && age < letters();
    }

    /** Somebody has something to say to somebody, and not to himself: it comes before whatever else is being said. */
    static void say(Folk.One o, Heard h, boolean shouts) {
        if (who != null && who.lord != null) who.motion.mouth = 0;
        who = o;
        what = h;
        loud = shouts;
        age = 0;
        last = 34 + h.words.length() * 11 / 10;
    }

    static boolean busy() {
        return who != null;
    }

    private static boolean loud;

    /** They speak faster than they would to our face. */
    private static int letters() {
        return what.words.length() * 2 / 3;
    }

    /** The sigh comes where it stands in the line, not before the first word. */
    private static void act() {
        if (what.how == null || age != what.at * 2 / 3) return;
        who.act(what.how.equals("sorry") ? "sigh" : what.how.equals("glad") ? "nod" : what.how);
    }

    static void tick(EntityPlayerSP p, List<Folk.One> here) {
        now++;
        if (who != null) {
            act();
            age++;
            double far = p.getDistance(who.x, who.y, who.z);
            // Whoever has a body of his own has it moved by somebody else, all but the mouth.
            if (who.lord != null) {
                who.follow();
                who.motion.mouth = age < letters() && age < last ? .45f + .45f * (float) Math.sin(age * 1.15) : 0;
            }
            if (Hold.on() || far > (loud ? 32 : 13) || age > last) who = null;
            else if (age < letters() && age % 3 == 1) Noises.at("talk." + Voices.of(who.who.id), who.x, who.y + 1.5, who.z, loud ? 1.3f : .55f, Voices.pitch(who.who.id) * (.94f + .12f * (float) Math.random()));
            if (who == null) quiet = 80 + (int) (Math.random() * 160);
            return;
        }
        if (Hold.on() || --quiet > 0) return;
        quiet = 12;
        for (Folk.One o : here) {
            double far = p.getDistance(o.x, o.y, o.z);
            Integer rest = REST.get(o.who.id);
            if (far > 8.5 || far < 1.6 || Math.abs(o.y - p.posY) > 3 || rest != null && rest > now || Math.random() < .4) continue;
            float[] at = Glass.see(o.x, o.eyes(), o.z);
            if (at[2] < 1 || Camera.clear(p.posX, p.posY + p.getEyeHeight(), p.posZ, o.x, o.eyes(), o.z) < far - 1.2) continue;
            List<Heard> l = Heard.of(o.who.id, Ours.TALE);
            // Whoever has asked for one more evening is not told how light it is.
            if (Sky.hour == 1) l.removeIf(x -> x.when.words.matches("(.* )?dawn( .*)?"));
            Heard h = HEAR.contains(o.who.id) && Math.random() < .5 ? rumour(o.who.id) : null;
            // The newest thing there is to talk about comes first.
            if (h == null) for (Heard x : l) if (!SAID.contains(x)) h = x;
            if (h == null) {
                if (l.isEmpty()) continue;
                // Most have only one thing to say. A good while of nothing, and then it may be said again.
                SAID.removeAll(l);
                REST.put(o.who.id, now + 3600 + (int) (Math.random() * 2400));
                continue;
            }
            SAID.add(h);
            REST.put(o.who.id, now + 600 + (int) (Math.random() * 600));
            who = o;
            what = h;
            loud = false;
            age = 0;
            last = 40 + h.words.length() * 5 / 4;
            return;
        }
    }

    /** The latest of what has happened between the houses, as far as anybody here knows; each thing is told once. */
    private static Heard rumour(String who) {
        List<News> l = Feud.news();
        for (int i = l.size() - 1; i >= 0 && i >= l.size() - 3; i--) {
            String s = Lines.rumour(l.get(i));
            if (!s.isEmpty() && TOLD.add(l.get(i).when + " " + l.get(i).kind)) return Heard.line(who, s);
        }
        return null;
    }

    static void tell(Hud.Now n, float partial) {
        if (who == null) return;
        float[] at = Glass.see(who.x, who.eyes() + .55, who.z);
        n.cried = loud && who.lord != null;
        // Behind us: then it is only heard, unless it is shouted.
        if (at[2] < .5f) {
            if (!n.cried) return;
            at[0] = -99;
        }
        float t = age + partial;
        n.heard = what.words;
        n.heardX = at[0];
        n.heardY = at[1];
        n.heardSeen = Math.min(1, Math.min(t / 5, (last - t) / 10));
    }
}
