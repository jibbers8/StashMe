package com.hoard.rpg.glass;

import com.hoard.engine.glass.Board;
import com.hoard.engine.glass.Icons;
import com.hoard.engine.glass.Inks;
import com.hoard.engine.glass.Letters;
import com.hoard.engine.glass.Marks;
import com.hoard.engine.glass.Sheets;
import com.hoard.rpg.Charm;
import com.hoard.rpg.Items;
import com.hoard.rpg.Shops;
import com.hoard.rpg.Weapon;
import com.hoard.rpg.Weapons;

import java.util.ArrayList;
import java.util.List;

/** Somebody's counter. What is on it, what it costs, and at the smith's what she could do about what we have already. */
public final class ShopPage extends Board {
    public interface Acts {
        /** What the smith wants for the next step. */
        int price(int level);

        /** What they want for that today; what it is made of comes by road. */
        default int cost(Shops.Ware v) {
            return v.cost;
        }

        /** What they say when that is more than it was, or "". */
        default String dear() {
            return "";
        }

        /** The smith brings the hammer down. */
        void clang();

        void out();
    }

    private static final class Spark {
        float x, y, vx, vy, age, life;
    }

    private final String shop, keeper;
    private final Bag bag;
    private final Acts acts;
    private final List<Spark> sparks = new ArrayList<Spark>();
    private float struck = 9, no = 9, bought = 9, ends;
    private String done = "";
    private boolean first = true;
    /** What was clicked on, and what the right side is about: what is under the mouse, or that, or the last that was. */
    private String picked = "", shown = "";

    public ShopPage(String shop, String keeper, Bag bag, Acts acts) {
        this.shop = shop;
        this.keeper = keeper;
        this.bag = bag;
        this.acts = acts;
        ends = bag.ends;
    }

    private static String title(String shop) {
        return shop.equals("smith") ? "At the forge" : shop.equals("chandler") ? "Wick & Wick" : shop.equals("handcart") ? "Off the handcart" : "The Second Candle";
    }

    @Override
    protected void draw() {
        struck += step;
        no += step;
        bought += step;
        if (on != null && (on.startsWith("up:") || on.startsWith("b:"))) shown = on;
        else if (!picked.isEmpty()) shown = picked;
        int pw = Math.min(w - 14, 336), ph = Math.min(h - 14, 206), x = (w - pw) / 2, y = (h - ph) / 2;
        float in = in(), jolt = struck < .12f ? 2 : 0;
        c.push(0, 12 * (1 - in) + jolt, in);
        c.pic(Sheets.vellum(pw, ph, 70), x, y);
        Letters.QUILL.draw(c, title(shop), x + 14, y + 10, Inks.WAX);
        ends += (bag.ends - ends) * Math.min(1, step * 9);
        if (Math.abs(bag.ends - ends) < .6f) ends = bag.ends;
        int have = Math.round(ends), ew = Parts.priceWide(have);
        int shake = no < .3f ? (int) (Math.sin(no * 70) * 2) : 0;
        Parts.price(c, have, x + pw - 16 - ew + shake, y + 14, no > .5f);
        c.fill(x + 10, y + 28, pw - 20, 1, Inks.VELLUM_EDGE);
        int lw = pw * 52 / 100, at = y + 35;
        c.fill(x + 14 + lw - 6, y + 34, 1, ph - 44, 0x60836A54);
        if (shop.equals("smith")) {
            Letters.PLAIN.draw(c, "Make better", x + 14, at, Inks.INK_FAINT);
            at += 12;
            // Closer together when there are many, or nothing is left for the wall.
            int wide = bag.weapons.size() > 14 ? 18 : 21, pip = wide == 18 ? 3 : 4, cols = (lw - 10) / wide, i = 0;
            for (final String id : bag.weapons.keySet()) {
                int gx = x + 14 + i % cols * wide, gy = at + i / cols * (wide + 4);
                i++;
                spot("up:" + id, gx, gy, wide - 1, wide + 3, () -> raise(id));
                Parts.thing(c, "weapon." + id, gx, gy, wide - 1, warm("up:" + id), false, false);
                int l = bag.level(id);
                for (int k = 0; k < Weapon.MOST; k++) c.fill(gx + 1 + k * pip, gy + wide, pip - 1, 2, k < l ? Inks.WAX : 0x50836A54);
            }
            at += Math.max(1, (i + cols - 1) / cols) * (wide + 4) + 4;
            Letters.PLAIN.draw(c, "On the wall", x + 14, at, Inks.INK_FAINT);
            at += 12;
        }
        List<Shops.Ware> l = new ArrayList<Shops.Ware>();
        for (Shops.Ware v : Shops.in(shop)) if (v.when.holds(bag.tale)) l.add(v);
        int each = Math.min(21, (y + ph - 10 - at) / Math.max(1, l.size()));
        for (final Shops.Ware v : l) {
            boolean had = had(v);
            String id = "b:" + v.id;
            spot(id, x + 10, at, lw - 6, each, () -> buy(v));
            float m = warm(id);
            if (m > .02f) c.fill(x + 10, at, lw - 6, each - 1, Inks.alpha(0x40A07F54, m));
            c.pic(Icons.of(icon(v)), x + 13, at + each / 2 - 8, had ? 0x60503C30 : -1);
            Letters.PLAIN.draw(c, name(v), x + 33, at + each / 2 - 4, had ? Inks.INK_FAINT : Inks.INK_SOFT);
            if (had) c.pic(Marks.of("done"), x + lw - 8, at + each / 2 - 4);
            else Parts.price(c, acts.cost(v), x + lw - Parts.priceWide(acts.cost(v)) + 1, at + each / 2 - 4, bag.ends >= acts.cost(v));
            at += each;
        }
        int rx = x + 14 + lw + 4, rw = pw - lw - 32;
        details(rx, y + 35, rw, y + ph);
        for (int i = sparks.size() - 1; i >= 0; i--) {
            Spark s = sparks.get(i);
            s.age += step;
            if (s.age > s.life) {
                sparks.remove(i);
                continue;
            }
            s.vy += 420 * step;
            s.x += s.vx * step;
            s.y += s.vy * step;
            float k = s.age / s.life;
            c.fill(Math.round(s.x), Math.round(s.y), k < .5f ? 2 : 1, k < .5f ? 2 : 1, Inks.alpha(k < .25f ? 0xFFFFFBE0 : k < .6f ? Inks.FLAME : Inks.FLAME_DEEP, 1.4f - k));
        }
        if (h - y - ph >= 14) {
            String s = "[Esc] Leave";
            boolean out = spot("out", w / 2 - 34, h - 15, 68, 14, acts::out);
            Letters.PLAIN.rimmed(c, s, w / 2 - Letters.PLAIN.width(s) / 2f, h - 13, out ? Inks.PALE : Inks.DIM);
        }
        c.pop();
        if (struck < .14f) c.fill(0, 0, w, h, Inks.alpha(0xFFFFE0A0, .22f * (1 - struck / .14f)));
        if (first && time > .1f) {
            first = false;
            if (on == null) go(DOWN);
        }
    }

    private void details(int rx, int y, int rw, int bottom) {
        String at = shown;
        if (at.startsWith("up:")) {
            String id = at.substring(3);
            Weapon v = Weapons.of(id);
            int l = bag.level(id), py = y;
            c.big(Icons.of("weapon." + id), rx + rw / 2 - 16, py, 2, -1);
            if (struck < .5f && id.equals(done)) c.big(Icons.of("weapon." + id), rx + rw / 2 - 16, py, 2, Inks.alpha(0xFFFFD070, 1 - struck * 2));
            py += 38;
            for (String s : Letters.QUILL.wrap(v.name, rw)) {
                Letters.QUILL.middle(c, s, rx + rw / 2, py, Inks.INK);
                py += 15;
            }
            Parts.pips(c, l, rx + rw / 2 - 15, py + 1, Weapon.MOST);
            py += 13;
            String[] says = {"It has an edge. Of a sort.", "That's more like it.", "Now it's paying attention.", "I'd not leave that lying about.", "One more and it's better than I am.", "There's nothing left to do to it."};
            py += Parts.words(c, says[Math.min(l, 5)], rx, py, rw, Inks.INK_SOFT) + 4;
            if (l < Weapon.MOST) {
                int cost = acts.price(l);
                Parts.words(c, "Every blow lands a fifth harder.", rx, py, rw, Inks.WAX);
                foot(rx, rw, bottom, "Hammer it", cost);
            }
            return;
        }
        if (!at.startsWith("b:")) {
            String dear = acts.dear();
            Parts.words(c, !dear.isEmpty() ? dear : shop.equals("smith") ? "Don't lean on that." : shop.equals("chandler") ? "Everything here is wax, and so is the price." : "Wipe your feet.", rx, y, rw, Inks.INK_FAINT);
            return;
        }
        Shops.Ware v = Shops.of(shop, at.substring(2));
        if (v == null) return;
        int py = y;
        c.big(Icons.of(icon(v)), rx + rw / 2 - 16, py, 2, -1);
        py += 38;
        for (String s : Letters.QUILL.wrap(name(v), rw)) {
            Letters.QUILL.middle(c, s, rx + rw / 2, py, Inks.INK);
            py += 15;
        }
        py += 3;
        String what = v.id.substring(v.id.indexOf('.') + 1), about = v.id.startsWith("weapon.") ? Weapons.of(what).says : v.id.startsWith("charm.") ? Charm.of(what).says : v.id.startsWith("flask") ? "One more swallow between hearths." : v.id.startsWith("point") ? Items.of("point").says : "Mends you, and fills your flasks. Nobody you have put down gets up again, as they do when you sit by a hearth.";
        // Whoever asks more than last time says so.
        String says = acts.cost(v) > v.cost && !had(v) && !acts.dear().isEmpty() ? acts.dear() : v.says;
        // What it does comes before what somebody has to say about it, where there is no room for both.
        int need = 11 * (Letters.PLAIN.wrap(about, rw).size() + (v.id.startsWith("weapon.") ? Letters.PLAIN.wrap(Weapons.of(what).how, rw).size() : 0));
        if (py + 11 * Letters.PLAIN.wrap("\"" + says + "\"", rw).size() + 4 + need <= bottom - 44) py += Parts.words(c, "\"" + says + "\"", rx, py, rw, Inks.INK_FAINT) + 4;
        if (v.id.startsWith("weapon.")) for (String s : Letters.PLAIN.wrap(Weapons.of(what).how, rw)) {
            Letters.PLAIN.draw(c, s, rx, py, Inks.WAX);
            py += 11;
        }
        for (String s : Letters.PLAIN.wrap(about, rw)) {
            if (py > bottom - 53) break;
            Letters.PLAIN.draw(c, s, rx, py, Inks.INK_SOFT, Inks.WAX);
            py += 11;
        }
        if (had(v)) Letters.PLAIN.middle(c, "Yours already", rx + rw / 2, bottom - 20, Inks.INK_FAINT);
        else foot(rx, rw, bottom, v.id.equals("rest") ? "Lie down" : "I'll take it", acts.cost(v));
    }

    private void foot(int rx, int rw, int bottom, String s, int cost) {
        boolean can = bag.ends >= cost;
        Parts.price(c, cost, rx + (rw - Parts.priceWide(cost)) / 2, bottom - 42, can);
        // A click on the thing takes it in hand; a second one, or the seal, pays.
        boolean hot = spot("pay", rx + rw / 2 - 45, bottom - 29, 90, 18, this::pay);
        Parts.seal(c, can ? s : "Not enough ends", rx + rw / 2 - 45, bottom - 29, 90, hot || shown.equals(picked), can);
    }

    /** For what is shown above the seal. */
    private void pay() {
        picked = shown;
        if (shown.startsWith("up:")) raise(shown.substring(3));
        else {
            Shops.Ware v = Shops.of(shop, shown.substring(2));
            if (v != null) buy(v);
        }
    }

    /** Whether this one is in hand already. If not, it is now, and nothing is paid yet. */
    private boolean picks(String id) {
        if (id.equals(picked)) return true;
        picked = id;
        host.noise("ui.click", .6f, 1);
        return false;
    }

    private boolean had(Shops.Ware v) {
        return Shops.had(v, bag.weapons.keySet(), bag.charms, bag.armours) || bag.tale.flag("bought." + shop + "." + v.id);
    }

    private static String icon(Shops.Ware v) {
        return v.id.startsWith("flask") ? "item.flask" : v.id.startsWith("point") ? "item.point" : v.id.equals("rest") ? "item.bed" : v.id;
    }

    private static String name(Shops.Ware v) {
        String what = v.id.substring(v.id.indexOf('.') + 1);
        return v.id.startsWith("weapon.") ? Weapons.of(what).name : v.id.startsWith("charm.") ? Charm.of(what).name : v.id.startsWith("flask") ? "Another Flask" : v.id.startsWith("point") ? Items.of("point").name : "A Bed";
    }

    private void buy(Shops.Ware v) {
        // The last press of the talk before is not one of ours.
        if (time < .5f || !picks("b:" + v.id) || had(v) || bought < .25f) return;
        if (bag.ends < acts.cost(v)) {
            no = 0;
            host.noise("ui.deny", .8f, 1);
            return;
        }
        bought = 0;
        bag.asks.buy(shop, v.id);
        host.noise("ui.buy", 1, 1);
    }

    private void raise(String id) {
        if (time < .5f || !picks("up:" + id)) return;
        int l = bag.level(id);
        if (l >= Weapon.MOST || struck < .5f) return;
        if (bag.ends < acts.price(l)) {
            no = 0;
            host.noise("ui.deny", .8f, 1);
            return;
        }
        struck = 0;
        done = id;
        bag.asks.ask("upgrade", id, 0);
        acts.clang();
        int pw = Math.min(w - 14, 336), lw = pw * 52 / 100, rx = (w - pw) / 2 + 14 + lw + 4, rw = pw - lw - 32, y = (h - Math.min(h - 14, 206)) / 2 + 51;
        for (int i = 0; i < 46; i++) {
            Spark s = new Spark();
            double a = Math.random() * Math.PI * 2, fast = 60 + Math.random() * 190;
            s.x = rx + rw / 2f;
            s.y = y;
            s.vx = (float) (Math.cos(a) * fast);
            s.vy = (float) (Math.sin(a) * fast - 90);
            s.life = .3f + (float) Math.random() * .7f;
            sparks.add(s);
        }
    }

    /** The key that brought us here takes us away again, though not in the same breath. */
    @Override
    public boolean key(char letter, int code) {
        if (!host.is("key.hoard.talk", letter, code)) return false;
        if (time > .8f) acts.out();
        return true;
    }

    @Override
    public boolean back() {
        acts.out();
        return true;
    }

    @Override
    public boolean stops() {
        return false;
    }
}
