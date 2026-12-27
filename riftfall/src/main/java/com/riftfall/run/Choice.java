package com.riftfall.run;

import com.riftfall.core.Patron;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;

import java.util.ArrayList;
import java.util.List;

/** A decision put to one player. The callbacks stay on the server; the client only ever returns an index. */
final class Choice {
    private static int nextId = 1;

    static final class Card {
        ItemStack icon;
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

        Card icon(ItemStack s) {
            icon = s;
            return this;
        }

        Card icon(String vanilla) {
            Item i = Item.getByNameOrId("minecraft:" + vanilla);
            return i == null ? this : icon(new ItemStack(i));
        }

        /** Tells the client whose bell this is. The second is null unless the boon is a chord. */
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
        NBTTagList a = new NBTTagList(), b = new NBTTagList();
        for (Card c : cards) a.appendTag(c.write());
        for (Card c : footer) b.appendTag(c.write());
        t.setTag("cards", a);
        t.setTag("footer", b);
        return t;
    }
}
