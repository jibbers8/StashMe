package com.riftfall.run;

import com.riftfall.core.Patron;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;

import java.util.ArrayList;
import java.util.List;

/** A decision put to one player. The callbacks stay on the server; the client only ever returns an index. */
final class Choice {
    private static int nextId = 1;

    static final class Card {
        /** Only a weapon is shown as itself. Everything else has a picture, by its key on the icon sheet. */
        ItemStack icon;
        String picture = "";
        /** Where taking this would leave a graft, and how far it goes. Zero when there are no levels in it. */
        int level, levels;
        /** What it does for the build it is offered to. */
        final List<String> with = new ArrayList<String>();
        String missing = "", opens = "", story = "", swap = "";
        String title;
        String tag = "";
        int color = 0xFFFFFF;
        final List<String> lines = new ArrayList<String>();
        String cost = "";
        Patron patron, patron2;
        boolean on = true;
        Runnable action;

        Card(String title, int color, Runnable action) {
            this.title = title;
            this.color = color;
            this.action = action;
        }

        Card tag(String t) {
            tag = t;
            return this;
        }

        Card line(String l) {
            lines.add(l);
            return this;
        }

        /** It has been bought. What it would do if it were bought again is nobody's business. */
        Card taken() {
            lines.clear();
            with.clear();
            missing = opens = story = swap = tag = "";
            level = levels = 0;
            return line("Yours now.");
        }

        /** Not rules: something to read. */
        Card story(String s) {
            story = s;
            return this;
        }

        Card icon(ItemStack s) {
            icon = s;
            return this;
        }

        Card icon(String key) {
            picture = key;
            return this;
        }

        Card level(int now, int max) {
            level = now;
            levels = max;
            return this;
        }

        /** Tells the client which system this comes from. The second is null unless it is a hybrid. */
        Card patron(Patron a, Patron b) {
            patron = a;
            patron2 = b;
            return this;
        }

        Card cost(String c, boolean affordable) {
            cost = c;
            on &= affordable;
            return this;
        }

        Card enabled(boolean b) {
            on &= b;
            return this;
        }

        private NBTTagCompound write() {
            NBTTagCompound t = new NBTTagCompound();
            if (icon != null) t.setTag("icon", icon.writeToNBT(new NBTTagCompound()));
            if (!picture.isEmpty()) t.setString("ico", picture);
            if (levels > 1) {
                t.setInteger("lvl", level);
                t.setInteger("max", levels);
            }
            if (!with.isEmpty()) t.setTag("with", Profile.strings(with));
            if (!missing.isEmpty()) t.setString("missing", missing);
            if (!swap.isEmpty()) t.setString("swap", swap);
            if (!opens.isEmpty()) t.setString("opens", opens);
            if (!story.isEmpty()) t.setString("story", story);
            t.setString("title", title);
            t.setString("tag", tag);
            t.setInteger("color", color);
            t.setTag("lines", Profile.strings(lines));
            t.setString("cost", cost);
            t.setBoolean("on", on);
            if (patron != null) t.setString("patron", patron.name());
            if (patron2 != null) t.setString("patron2", patron2.name());
            return t;
        }
    }

    final int id = nextId++;
    final String title;
    final String sub;
    final int color;
    boolean closable = true;
    /** What it is called to walk away from it. */
    String shut = "Leave it";
    final List<Card> cards = new ArrayList<Card>();
    final List<Card> footer = new ArrayList<Card>();

    Choice(String title, String sub, int color) {
        this.title = title;
        this.sub = sub;
        this.color = color;
    }

    Card card(String t, int c, Runnable r) {
        Card x = new Card(t, c, r);
        cards.add(x);
        return x;
    }

    Card foot(String t, int c, Runnable r) {
        Card x = new Card(t, c, r);
        footer.add(x);
        return x;
    }

    Card at(int i) {
        if (i < 0) return null;
        if (i < cards.size()) return cards.get(i);
        i -= cards.size();
        return i < footer.size() ? footer.get(i) : null;
    }

    NBTTagCompound write() {
        NBTTagCompound t = new NBTTagCompound();
        t.setInteger("id", id);
        t.setString("title", title);
        t.setString("sub", sub);
        t.setInteger("color", color);
        t.setBoolean("closable", closable);
        t.setString("shut", shut);
        NBTTagList a = new NBTTagList(), b = new NBTTagList();
        for (Card c : cards) a.appendTag(c.write());
        for (Card c : footer) b.appendTag(c.write());
        t.setTag("cards", a);
        t.setTag("footer", b);
        return t;
    }
}
