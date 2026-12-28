package com.riftfall.client;

import com.riftfall.client.ClientState.Member;
import com.riftfall.client.ClientState.State;
import com.riftfall.core.Ability;
import com.riftfall.core.Boon;
import com.riftfall.core.FloorLayout;
import com.riftfall.core.Patron;
import com.riftfall.core.PlayerClass;
import com.riftfall.core.Stat;
import com.riftfall.core.Status;
import com.riftfall.core.Unlock;
import com.riftfall.core.Unlocks;
import com.riftfall.item.ItemRiftWeapon;
import com.riftfall.net.Net;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.Entity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.EnumChatFormatting;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * In-run overlay. Everything needed mid-fight sits in one row at the bottom centre: two skills, health with the dash
 * under it and whatever is on you above it, then the ultimate. Run info and party go top left, the boss or the
 * objective top centre, the map top right. The hotbar is hidden, since a run has only the one weapon in it.
 *
 * Whatever is lit is ready and whatever is moving is alive: health is sap in a tube, the dash is pods on a stem, a skill that is recovering
 * has its lids shut over it, and the ultimate is a bud.
 */
final class Hud {
    private static final int CHAT_TOP = 122, PARTY_TOP = 48;
    private static final int HEALTH = 0xC23A34, HEALED = 0x8CC95E, SHIELD = 0xB9A06C;
    private static final int[] HEARD = new int[Patron.values().length];
    private static final float[] DENIED = {-100, -100, -100}, READY = {-100, -100, -100};
    private static final boolean[] WAS_READY = {true, true, true};

    private static float shownUlt, shownHealth = 1, shownBoss = 1, ghostBoss = 1, lastFrame;
    private static float lastHealth = -1, lastMax, hurtAt = -100, healAt = -100, hurt, healed, goldAt = -100;
    private static int lastGold = -1;
    private static final List<Unlock> SPROUTS = new ArrayList<Unlock>();
    private static float sproutAt;
    private static boolean heardSprout;
    private static String shownBossName, note;
    private static int noteColor;
    private static float noteAt = -100;
    /** How far the top of the sap has been thrown out of true, and how fast it is coming back. */
    private static float slosh, sloshing, lastBeat;
    private static double lastX, lastZ;
    private static float swayed;
    /** What the sign says, and when it last turned over. */
    private static String objective = "", told = "";
    private static float turnedAt = -100, bossAt = -100, bossEye, petals;

    private Hud() {}

    static void reset() {
        shownUlt = 0;
        TO_SAY.clear();
        saying = "";
        opened = fighting = false;
        shownBossName = null;
        objective = "";
        petals = bossEye = 0;
        SPROUTS.clear();
        lastHealth = lastGold = -1;
        Arrays.fill(WAS_READY, true);
    }

    /** Flash a slot red after pressing its key too early. */
    static void deny(int slot) {
        DENIED[slot] = ClientState.now();
    }

    /** A word over the health bar about something that just happened to the player. */
    static void note(String s, int color) {
        note = s;
        noteColor = color;
        noteAt = ClientState.now();
    }

    /** Something has just become possible to grow. It waits its turn if there are several. */
    static void sprout(String id) {
        Unlock u = Unlocks.get(id);
        if (u == null) return;
        if (SPROUTS.isEmpty()) {
            sproutAt = ClientState.now();
            heardSprout = false;
        }
        SPROUTS.add(u);
    }

    /** Under the map, small, and gone again before it can be in the way. */
    private static void sprouts(int w) {
        if (SPROUTS.isEmpty()) return;
        float age = ClientState.now() - sproutAt, stay = SPROUTS.size() > 1 ? 60 : 100;
        if (age < 0) return;
        if (age > stay) {
            SPROUTS.remove(0);
            sproutAt = ClientState.now();
            heardSprout = false;
            return;
        }
        if (!heardSprout) Draw.sound("chime", .3f, 1.3f);
        heardSprout = true;
        Unlock u = SPROUTS.get(0);
        float in = Math.min(1, age / 6), out = Draw.clamp((stay - age) / 8, 0, 1), k = 1 - (1 - in) * (1 - in);
        String over = "New on the Seedling";
        float wide = Math.max(Draw.width(over, .8f), Draw.width(u.label, 1)) + 28, x = w - (wide + 5) * k, y = Draw.clamp(w * .17f, 58, 108) + 38;
        Draw.rect(x, y, wide, 22, Draw.argb(Draw.SOOT, .72f * out));
        Draw.rect(x, y, 2, 22, Draw.argb(0x68A045, out));
        if (out > .5f) Thing.in(u).get(0).draw(x + 5, y + 3, 16, 1);
        Draw.text(over, x + 25, y + 3, .8f, Draw.VERDIGRIS_LIGHT, out);
        Draw.text(u.label, x + 25, y + 11, 1, Draw.TALLOW, out);
    }

    static void draw(Minecraft mc, ScaledResolution res) {
        State s = ClientState.state;
        if (s == null || mc.gameSettings.hideGUI || mc.thePlayer == null || mc.currentScreen instanceof RiftScreen) return;
        int w = res.getScaledWidth(), h = res.getScaledHeight();
        float now = ClientState.now(), dt = Draw.clamp(now - lastFrame, 0, 5);
        lastFrame = now;

        Draw.begin();
        vignette(mc, s, w, h);
        if (s.fell) {
            // Not until they have landed: the word for it comes when they have.
            if (fellAt >= 0 && ClientState.titleTick > fellAt) fell(mc, s, w, h, dt);
            Draw.end();
            return;
        }
        float mapSize = Draw.clamp(w * .17f, 58, 108);
        float sideWidth = Math.max(mapSize + 10, Math.min(130, w * .3f));
        float topWidth = Math.min(200, w - 2 * sideWidth - 12);
        float leftWidth = Math.min(130, (w - topWidth) / 2 - 12);
        // Practice counts for nothing, so there is nothing up here to count it.
        if (!mc.gameSettings.showDebugInfo && !ClientState.inHub()) {
            info(s, leftWidth);
            if (s.party.size() > 1) party(s, h, leftWidth);
            minimap(s, w, mapSize, res.getScaleFactor(), dt);
            top(s, w / 2f, topWidth, res.getScaleFactor(), dt);
        }
        bottom(mc, s, w, h, res.getScaleFactor(), dt);
        if (s.downed) downed(s, w, h);
        else {
            if (!ClientState.inHub()) {
                title(s, w, h);
                notice(w);
            }
            rewards(mc, s, w, h);
            sprouts(w);
        }
        Draw.end();
    }

    /** The weapon is all there is to hold, and with the hotbar gone nothing would show that it had been put away. */
    static void holdWeapon(Minecraft mc) {
        ItemStack held = mc.thePlayer.inventory.getCurrentItem();
        if (held != null && held.getItem() instanceof ItemRiftWeapon) return;
        for (int i = 0; i < 9; i++) {
            ItemStack s = mc.thePlayer.inventory.mainInventory[i];
            if (s != null && s.getItem() instanceof ItemRiftWeapon) {
                mc.thePlayer.inventory.currentItem = i;
                return;
            }
        }
    }

    // ---- corners

    private static final float[] thrown = {-100, -100, -100, -100, -100, -100};
    private static int toss, run, coins;

    private static void info(State s, float width) {
        int[] grafts = heard();
        boolean any = grafts != null;
        int soot = Draw.argb(Draw.SOOT, .8f), clear = Draw.argb(Draw.SOOT, .1f);
        Draw.gradient(14, 3, width - 6, any ? 41 : 23, soot, clear, clear, soot);
        // Which stop this is, on a sign of its own.
        String stop = Integer.toString(s.floor + 1);
        Draw.plate(2, 2, 24, 25, false);
        Draw.titleFit(stop, 14, 6, 20, 1, Draw.TALLOW, 1, 1);
        Draw.fitted(s.title, 30, 5, width - 26, 1f, Draw.TALLOW);

        float now = ClientState.now();
        if (lastGold >= 0 && s.gold > lastGold) {
            if (now - goldAt > 14) {
                run = 0;
                coins = 0;
            }
            goldAt = now;
            run += s.gold - lastGold;
            coins++;
            thrown[toss++ % thrown.length] = now;
        } else if (s.gold < lastGold) coins = 0;
        lastGold = s.gold;
        float jump = Draw.clamp(1 - (now - goldAt) / 7, 0, 1);
        Icons.named("hud/gold", 29, 15 - 2 * jump, 10);
        String gold = Integer.toString(s.gold);
        Draw.text(gold, 41, 16, Draw.mix(Draw.BRASS, 0xFFFFFF, jump * .7f));
        for (float at : thrown) {
            // Up out of the picture and into the corner.
            float f = (now - at) / 7;
            if (f < 0 || f >= 1) continue;
            float e = 1 - (1 - f) * (1 - f), up = 90 * (1 - e);
            Icons.named("hud/gold", 29 + 70 * (1 - e) * (1 - f * .4f), 15 + up, 10);
        }
        float x = 41 + Draw.width(gold, 1) + 7;
        float told = 1 - (now - goldAt) / 30;
        if (coins >= 5 && told > 0) {
            String all = "+" + run;
            Draw.text(all, x, 16 - Math.max(0, (told - .85f) * 20), 1, Draw.mix(Draw.BRASS, 0xFFFFFF, Draw.clamp((told - .8f) * 5, 0, 1)), Math.min(1, told * 4));
            x += Draw.width(all, 1) + 7;
        }
        String time = Draw.time(s.time + (int) ClientState.sinceState());
        if (x + Draw.width(time, 1) < width + 6) {
            Draw.text(time, x, 16, Draw.ASH);
            x += Draw.width(time, 1) + 7;
        }
        if (s.heat > 0 && x + 20 < width + 10) {
            Icons.named("hud/weight", x, 15, 10);
            Draw.text(Integer.toString(s.heat), x + 12, 16, 0xE08A78);
        }
        if (!any) return;
        x = 4;
        float each = Math.min(21, width / Patron.values().length);
        for (Patron p : Patron.values()) {
            int n = grafts[p.ordinal()];
            if (n == 0) continue;
            Draw.crest(p, x, 30, 12, p.color, 1);
            Draw.text(Integer.toString(n), x + 13, 33, .8f, Draw.TALLOW, 1f);
            x += each;
        }
    }

    /** Grafts held from each system, or null before the first. A hybrid counts for both. */
    static int[] heard() {
        ClientState.BuildView b = ClientState.build;
        if (b == null || b.boons.isEmpty()) return null;
        Arrays.fill(HEARD, 0);
        for (int i = 0; i < b.boons.size(); i++) {
            Boon v = b.boons.get(i).boon;
            HEARD[v.patron.ordinal()]++;
            if (v.isDuo()) HEARD[v.patron2.ordinal()]++;
        }
        return HEARD;
    }

    private static void party(State s, int h, float width) {
        int room = (Math.max(h / 2, h - CHAT_TOP) - PARTY_TOP) / 22;
        float bar = Math.min(92, width - 24);
        String me = Minecraft.getMinecraft().thePlayer.getName();
        for (int i = 0, n = 0; i < s.party.size() && n < room; i++) {
            Member m = s.party.get(i);
            // The player's own health is the large bar at the bottom.
            if (m.name.equals(me)) continue;
            float y = PARTY_TOP + n++ * 22, f = m.hp / m.max;
            boolean low = !m.downed && f < .3f;
            Draw.rect(2, y, bar + 27, 20, Draw.argb(m.downed ? 0x3A0C08 : Draw.SOOT, .75f));
            Draw.rect(2, y, 2, 20, 0xFF000000 | (m.cls == null ? Draw.BRONZE : m.cls.color));
            if (m.cls != null) Icons.named(Icons.key(m.cls.abilities[2]), 5, y + 2, 16, m.downed ? 0x777777 : 0xFFFFFF, 1);
            Draw.fitted(m.name, 24, y + 2, m.downed ? bar - 22 : bar, 1f, m.downed ? Draw.ASH : Draw.TALLOW);
            if (m.downed) {
                Draw.right(m.down > 0 ? (int) Math.ceil(m.down) + "s" : "Down", 24 + bar, y + 2, 1f, Draw.mix(Draw.DANGER, Draw.TALLOW, Draw.pulse(16)));
                Draw.bar(24, y + 12, bar, 6, m.down / 30, Draw.DANGER);
                continue;
            }
            Draw.bar(24, y + 12, bar, 6, f, low ? Draw.mix(HEALTH, Draw.DANGER, Draw.pulse(16)) : HEALTH);
            if (m.shield > 0) Draw.rect(25, y + 13, (bar - 2) * Math.min(1, m.shield / m.max), 1.5, 0xFF000000 | SHIELD);
        }
    }

    private static float mapX, mapZ;

    private static void minimap(State s, int w, float size, int factor, float dt) {
        if (ClientState.map == null) return;
        float x = w - size - 5, y = 5;
        Entity p = Minecraft.getMinecraft().thePlayer;
        float ax = (float) (p.posX - ClientState.map.ox) / FloorLayout.CELL, az = (float) (p.posZ - ClientState.map.oz) / FloorLayout.CELL;
        // Follows, rather than sticks, unless it has been left on another floor.
        float ease = Math.abs(ax - mapX) + Math.abs(az - mapZ) > 1.5f ? 1 : Math.min(1, dt * .45f);
        mapX += (ax - mapX) * ease;
        mapZ += (az - mapZ) * ease;
        Draw.plate(x, y, size, size, false);
        Draw.clip(x + 2, y + 2, size - 4, size - 4, factor);
        new RoomMap(ClientState.map, s, x, y, size, size, size * .37f, mapX, mapZ, factor).draw(null, false);
        Draw.unclip();
        Draw.rim(x, y, size, size);
        String key = Keys.name(Keys.BUILD);
        Draw.right(key, w - 6, y + size + 3, .8f, Draw.ASH);
        steps(ClientState.map, x + 1, y + size + 6, size - Draw.width(key, .8f) - 8);
    }

    /** How far it is to the boss: a pip for every room, and thorns for what is at the end of them. */
    private static void steps(ClientState.MapView m, float x, float y, float width) {
        int n = m.steps - 1, at = m.been.size() - 1;
        if (n < 2) return;
        float gap = Math.min(7, (width - 6) / (n - 1));
        for (int i = 1; i < n; i++) {
            float px = x + 2 + (i - 1) * gap;
            boolean now = i == at;
            float r = now ? 1.8f + .4f * Draw.pulse(30) : 1.3f;
            Draw.rect(px - r - .6, y - r - .6, 2 * r + 1.2, 2 * r + 1.2, Draw.argb(Draw.SOOT, .85f));
            Draw.rect(px - r, y - r, 2 * r, 2 * r, 0xFF000000 | (now ? 0xFFE08A : i < at ? 0xEA8A1F : 0x55625B));
        }
        float px = x + 2 + (n - 1) * gap;
        Draw.rect(px - 3.5, y - .7, 7, 1.4, 0xFF000000 | Draw.DANGER);
        Draw.rect(px - .7, y - 3.5, 1.4, 7, 0xFF000000 | Draw.DANGER);
        Draw.rect(px - 2, y - 2, 4, 4, 0xFF000000 | (at >= n ? 0xFFE08A : Draw.DANGER));
    }

    /** Easy to miss in a corner, so between fights it is put where the player is looking. */
    private static void rewards(Minecraft mc, State s, int w, int h) {
        if (s.pending <= 0 || mc.currentScreen != null) return;
        String key = Keys.name(Keys.REWARDS);
        if (!s.fight) {
            if (titled() || Prompt.showing()) return;
            String what = s.found ? "lost property" : "a graft";
            Hints.sign(Collections.singletonList(new String[]{key, "to choose " + (s.pending == 1 ? what : what + ". " + s.pending + " waiting")}), w / 2f, above(h) - 2, Hints.size(mc, new ScaledResolution(mc)), 1);
            return;
        }
        // Beneath the map, out of the way of the room.
        float size = 14, x = w - 5 - size, y = Draw.clamp(w * .17f, 58, 108) + 16, left = x - Draw.keyWidth(key) - 2;
        Icons.named("choice/patron", x, y, size);
        Draw.key(key, left, y + 1);
        if (s.pending > 1) Draw.right(Integer.toString(s.pending), left - 4, y + 4, 1, Draw.TALLOW);
    }

    /** How far the chat has to go up to be clear of the skills, which reach further left than the hotbar did, and of any sign over the health. */
    static float lift(int h) {
        State s = ClientState.state;
        if (s == null) return 24;
        float sign = Math.max(Hints.tall(), Prompt.showing() || titled() || s.fight || s.pending <= 0 ? 0 : 26 * Hints.size(Minecraft.getMinecraft(), new ScaledResolution(Minecraft.getMinecraft())));
        return Math.max(24, sign <= 0 ? 0 : h - above(h) + sign - 24);
    }

    /** Where there is room again over the health and whatever is on the player. */
    static float above(int h) {
        State s = ClientState.state;
        return h - 38 - (s != null && s.fx.length >= 4 ? 22 : 0);
    }

    // ---- top centre

    private static void top(State s, float cx, float width, int factor, float dt) {
        float y = 5, now = ClientState.now();
        if (s.bossName != null) {
            float f = Draw.clamp(s.bossHp / s.bossMax, 0, 1);
            if (!s.bossName.equals(shownBossName)) {
                shownBossName = s.bossName;
                shownBoss = 0;
                bossAt = now;
                ghostBoss = f;
            }
            shownBoss += (f - shownBoss) * Math.min(1, dt * .35f);
            ghostBoss = Math.max(f, ghostBoss - dt * .008f);
            boolean worse = s.bossPhase >= 2;
            // Only the name, whatever else it calls itself: the rest is unreadable at this size.
            int comma = s.bossName.indexOf(',');
            String name = comma < 0 ? s.bossName : s.bossName.substring(0, comma);
            Draw.titleFit(name, cx, y - 2, width, .8f, worse ? Draw.DANGER : Draw.TALLOW, 1, worse ? 1 : (now - bossAt) / 14);
            y += 15;
            float x = cx - width / 2, in = width - 8;
            int thorn = 0xFF000000 | (worse ? 0x7C2222 : Draw.BRONZE_DARK);
            for (int i = 1; i < 12; i++) {
                float tx = x + width * i / 12, len = i % 2 == 0 ? 4 : 3;
                if (Math.abs(tx - cx) < 9) continue;
                Draw.rect(tx - 1.5, y - 1, 3, 1, thorn);
                Draw.rect(tx - .5, y - len, 1, len, thorn);
                Draw.rect(tx + 2.5, y + 12, 3, 1, thorn);
                Draw.rect(tx + 3.5, y + 12, 1, len, thorn);
            }
            Draw.glass(x, y, width, 12);
            Draw.rect(x + 4, y + 2, in * ghostBoss, 8, 0xFFB09478);
            liquid(x + 4, y + 2, in, 8, shownBoss, worse ? 0xE0362C : 0xA3302C, 0, worse ? 2 : 1);
            Draw.shine(x, y, width, 12);
            for (int i = 1; i < 4; i += 2) Draw.rect(x + 4 + in * i / 4, y + 2, 1, 3, Draw.argb(Draw.SOOT, .8f));
            // The halfway mark is an eye. It opens when that is passed.
            bossEye += ((worse ? 1 : 0) - bossEye) * Math.min(1, dt * .2f);
            float px = factor, size = 16 * Math.max(1, Math.round(px * 1.1f)) / px;
            Draw.eye(cx, y + 6, size, worse && Draw.blinks(1) ? .2f : bossEye, 0, 40, true, 1);
            y += 17;
            float icon = Icons.snap(16, factor);
            WorldFx.bossStatuses(cx, y, icon);
            if (!s.objective.isEmpty()) y += icon + 5;
        } else shownBossName = null;
        if (!s.objective.equals(objective)) {
            // Only a different job turns the sign over. A smaller number on the same one is just written in.
            if (!kind(s.objective).equals(kind(objective))) {
                told = objective;
                turnedAt = now;
            }
            objective = s.objective;
        }
        float turn = Draw.clamp((now - turnedAt) / 8, 0, 1);
        String shows = turn < .5f ? told : s.objective;
        topEnds = s.bossName == null ? 0 : s.objective.isEmpty() ? y + 21 : y;
        if (shows.isEmpty() || addressed(s)) return;
        topEnds = y + (s.progress >= 0 ? 25 : 17);
        sign(s, shows, cx, y, width, (float) Math.abs(Math.cos(turn * Math.PI)), now);
    }

    private static String kind(String s) {
        int cut = s.indexOf("  -  ");
        return cut < 0 ? s : s.substring(0, cut);
    }

    /** "Wave 2 of 3  -  5 left": what to do, then how much of it there is. On a sign hung from two stems, which turns over for a new one. */
    private static void sign(State s, String text, float cx, float y, float width, float squash, float now) {
        int cut = text.indexOf("  -  ");
        String what = kind(text), left = cut < 0 ? "" : text.substring(cut + 5);
        boolean bar = s.progress >= 0;
        float a = Draw.width(what, 1), b = left.isEmpty() ? 0 : Draw.width(left, 1) + 8, k = Math.min(1, (width + 10) / (a + b)), half = Math.round(Math.max((a + b) * k / 2 + 9, bar ? 50 : 0)), tall = bar ? 25 : 17;
        if (s.bossName == null) for (int i = -1; i <= 1; i += 2) {
            Draw.rect(cx + i * (half - 10) - 1, 0, 3, y + 1, 0xFF000000 | Draw.SOOT);
            Draw.rect(cx + i * (half - 10), 0, 1, y + 1, 0xFF000000 | Draw.BRONZE);
        }
        GlStateManager.pushMatrix();
        GlStateManager.translate(0, y, 0);
        GlStateManager.scale(1, Math.max(.06f, squash), 1);
        Draw.plate(cx - half, 0, half * 2, tall, false);
        float x = cx - (a + b) * k / 2;
        Draw.text(what, x, 5 + 4 * (1 - k), k, s.fight ? Draw.TALLOW : Draw.ASH, 1f);
        if (!left.isEmpty()) Draw.text(left, x + (a + 8) * k, 5 + 4 * (1 - k), k, Draw.BRASS, 1f);
        if (bar) Draw.bar(cx - half + 6, 16, half * 2 - 12, 5, s.progress, 0xEA8A1F);
        GlStateManager.popMatrix();
    }

    // ---- bottom centre

    private static void bottom(Minecraft mc, State s, int w, int h, int factor, float dt) {
        // Sizes come from the pictures, so that those are never blurred.
        float skill = Icons.snap(24, factor), great = Icons.snap(32, factor), slot = skill + 6, big = great + 6;
        float bar = Math.min(176, w - 2 * slot - big - 24), total = 2 * slot + 3 + bar + big + 10, x = Math.round(w / 2f - total / 2), base = h - 5;
        for (int i = 0; i < 2; i++) skill(s, i, x + i * (slot + 3), base - slot, slot, skill);
        float hx = x + 2 * slot + 8;
        corolla(hx + bar + 5 + big / 2, base - big / 2, big, factor);
        health(mc, hx, base - 25, bar, dt, mc.thePlayer.getHealth());
        dash(s, hx, base - 8, bar);
        ultimate(s, hx + bar + 5, base - big, big, great, dt);
        statuses(s, hx, base - 27, bar, factor);
        float age = ClientState.now() - noteAt;
        if (note != null && age < 22) Draw.centered(note, hx + bar / 2, above(h) - 10 - Hints.tall() - Math.min(6, age), 1f, noteColor, Draw.clamp((22 - age) / 8, 0, 1));
    }

    private static void health(Minecraft mc, float x, float y, float width, float dt, float hp) {
        float max = Math.max(1, mc.thePlayer.getMaxHealth()), extra = mc.thePlayer.getAbsorptionAmount(), now = ClientState.now();
        float f = Draw.clamp(hp / max, 0, 1);
        if (lastHealth >= 0 && max == lastMax) {
            if (hp < lastHealth - .05f) {
                hurt = (now - hurtAt < 12 ? hurt : 0) + lastHealth - hp;
                if (Feel.guarded()) spared = now;
                hurtAt = now;
            } else if (hp > lastHealth + .05f) {
                healed = (now - healAt < 20 ? healed : 0) + hp - lastHealth;
                healAt = now;
            }
        }
        lastHealth = hp;
        lastMax = max;
        // The pale part is what the last blow took. It waits a moment, so the size of the blow can be read.
        if (f > shownHealth) shownHealth = f;
        else if (now - hurtAt > 8) shownHealth = Math.max(f, shownHealth - dt * .02f);
        float blow = Draw.clamp(1 - (now - hurtAt) / 6, 0, 1), mend = Draw.clamp(1 - (now - healAt) / 14, 0, 1);
        if (blow > 0) x += Math.sin(now * 2.6f) * 3 * blow * Math.min(1, .4f + hurt / max * 3);
        boolean low = f < .3f;
        if (low && now - lastBeat > 26 && f > 0) {
            lastBeat = now;
            Draw.sound("heart", .3f, 1.1f - f);
        }
        slosh(mc, dt, blow, mend);
        float thump = low ? thump(now) : 0;
        if (low) Draw.outline(x - 1, y - 1, width + 2, 16, 1, Draw.argb(Draw.DANGER, .35f + .65f * thump));
        Draw.glass(x, y, width, 14);
        float in = width - 8, at = x + 4;
        Draw.rect(at, y + 2, in * shownHealth, 10, 0xFF8F6E58);
        int fill = low ? Draw.mix(HEALTH, 0xFF4A3A, thump) : HEALTH;
        fill = Draw.mix(fill, 0xFFB09A, blow * .7f);
        liquid(at, y + 2, in, 10, f, fill, slosh, low ? 2 : 1);
        // What has just been put back is still green.
        float back = Math.min(f, healed / max);
        if (mend > 0) Draw.rect(at + in * (f - back), y + 2, in * back, 10, Draw.argb(HEALED, .7f * mend));
        if (extra > 0) bark(at, y + 1, in * Math.min(1, extra / max));
        Draw.shine(x, y, width, 14);
        if (f < .45f) {
            // Never through the number.
            float side = width * .36f, a = Draw.clamp((.45f - f) / .2f, 0, 1);
            Draw.cracks(x, y + 1, side, 12, a);
            Draw.cracks(x + width - side, y + 1, side, 12, a);
        }
        if (low) for (int i = 0; i < 2; i++) {
            // It has started to come out of the cracks.
            float t = (now * .045f + i * .5f) % 1, dx = Math.round(x + width * (.2f + .33f * i));
            Draw.rect(dx, y + 12 + t * t * 13, 2, t < .15f ? 1 : 3, Draw.argb(fill, 1 - t * t));
        }
        String t = (int) Math.ceil(hp) + " / " + (int) Math.ceil(max);
        float tw = Draw.width(t, 1), tx = x + width / 2 - (tw + (extra > 0 ? 16 : 0)) / 2;
        Draw.text(t, tx, y + 3, 0xFFF6E2);
        if (extra > 0) Draw.text("+" + (int) Math.ceil(extra), tx + tw + 3, y + 3, 0xF0DDAA);
        if (now - hurtAt < 24) Draw.text("-" + Stat.trim(hurt), x + 7, y + 3, 1f, 0xFFC4B0, Draw.clamp((24 - now + hurtAt) / 8, 0, 1));
        if (now - healAt < 24) {
            String g = "+" + Stat.trim(healed);
            Draw.text(g, x + width - 7 - Draw.width(g, 1), y + 3, 1f, 0xD8F2B0, Draw.clamp((24 - now + healAt) / 8, 0, 1));
        }
    }

    /** Two knocks close together and a rest, 0 to 1. */
    private static float thump(float now) {
        float t = (now - lastBeat) / 26, a = Math.max(0, 1 - Math.abs(t - .08f) / .1f), b = Math.max(0, 1 - Math.abs(t - .3f) / .12f);
        return Math.max(a, b * .75f);
    }

    /** Thrown about by running, turning and being hit. */
    private static void slosh(Minecraft mc, float dt, float blow, float mend) {
        double dx = mc.thePlayer.posX - lastX, dz = mc.thePlayer.posZ - lastZ, yaw = Math.toRadians(mc.thePlayer.rotationYaw);
        lastX = mc.thePlayer.posX;
        lastZ = mc.thePlayer.posZ;
        float side = dt <= 0 ? swayed : (float) Draw.clamp((float) ((dx * Math.cos(yaw) + dz * Math.sin(yaw)) / dt), -.6f, .6f);
        sloshing += (side - swayed) * 5 + (blow > .9f ? .5f : 0) * dt - mend * .02f * dt;
        swayed = side;
        for (float left = Math.min(5, dt); left > 0; left -= .5f) {
            float d = Math.min(.5f, left);
            sloshing += (-.16f * slosh - .09f * sloshing) * d;
            slosh = Draw.clamp(slosh + sloshing * d, -4, 4);
        }
    }

    /** Something thick lying in a tube: dark underneath, a curved face at the end of it, bubbles, and a brighter band each time it is pumped. */
    private static void liquid(float x, float y, float w, float h, float f, int rgb, float lean, int rush) {
        if (f <= 0) return;
        float end = w * Math.min(1, f), beat = (Draw.beat() * rush) % 1, band = beat * (w + 40) - 20;
        int rows = Math.round(h);
        for (int i = 0; i < rows; i++) {
            float v = (i + .5f) / rows, bulge = (float) Math.sqrt(Math.max(0, 1 - (2 * v - 1) * (2 * v - 1))) * 2.5f - 1.5f;
            float to = f >= .995f ? w : Draw.clamp(end + bulge + lean * (1 - 2 * v), Math.min(2, end), w);
            int c = v < .16f ? Draw.mix(rgb, 0xFFFFFF, .38f) : v < .36f ? Draw.mix(rgb, 0xFFFFFF, .14f) : v > .84f ? Draw.mix(rgb, Draw.SOOT, .5f) : v > .62f ? Draw.mix(rgb, Draw.SOOT, .25f) : rgb;
            Draw.rect(x, y + i * h / rows, to, h / rows, 0xFF000000 | c);
            float from = Math.max(0, band - 9 + i * .8f), until = Math.min(to, band + 5 + i * .8f);
            if (until > from) Draw.rect(x + from, y + i * h / rows, until - from, h / rows, Draw.argb(0xFFC9A0, .22f));
            // Its face, where there is still some way for it to go.
            if (f < .995f && to > 3) Draw.rect(x + to - 1, y + i * h / rows, 1, h / rows, Draw.argb(0xFFD9C4, .55f));
        }
        float now = ClientState.now();
        for (int i = 0; i < 6; i++) {
            float t = (now * (.004f + i % 3 * .0016f) + i * .29f) % 1, bx = w * t;
            if (bx < end - 4) Draw.rect(x + Math.round(bx), y + 2 + (i * 5 + 1) % Math.max(1, rows - 4), 1, 1, Draw.argb(0xFFE2D0, .7f));
        }
    }

    /** What is keeping some of it off you has grown over the glass, a plate at a time. */
    private static void bark(float x, float y, float w) {
        for (float i = 0; i < w; i += 9) {
            float n = Math.min(8, w - i);
            int k = (int) (i / 9) % 3;
            Draw.rect(x + i, y, n, 5 + k % 2, 0xFF000000 | Draw.SOOT);
            Draw.rect(x + i, y, n, 4 + k % 2, 0xFF000000 | (k == 1 ? 0x9A8152 : SHIELD));
            Draw.rect(x + i, y, n, 1, 0xFFE6D3A0);
            if (n > 4) Draw.rect(x + i + 2 + k, y + 2, 2, 1, 0xFF6B5636);
        }
    }

    private static void skill(State s, int i, float x, float y, float size, float icon) {
        Ability a = s.skills[i];
        float now = ClientState.now(), left = ClientState.cooldown(i), in = (size - icon) / 2;
        boolean ready = left <= 0;
        if (ready && !WAS_READY[i]) {
            READY[i] = now;
            Draw.sound("blink", .5f, 1.3f);
        }
        WAS_READY[i] = ready;
        float shine = Draw.clamp(1 - (now - READY[i]) / 9, 0, 1), flash = Draw.clamp(1 - (now - DENIED[i]) / 8, 0, 1);
        if (shine > 0) {
            float o = 2 + 5 * (1 - shine);
            Draw.outline(x - o, y - o, size + 2 * o, size + 2 * o, 1.5, Draw.argb(Draw.BRASS, shine));
        }
        Draw.plate(x, y, size, size, ready);
        Icons.named(Icons.key(a), x + in, y + in, icon, ready ? 0xFFFFFF : 0xB4B8B0, 1);
        if (shine > 0) Draw.rect(x + 3, y + 3, size - 6, size - 6, Draw.argb(0xFFF6DC, shine * .55f));
        if (left > 0) {
            lids(x + 2, y + 2, size - 4, Math.min(1, left / Math.max(1, s.cdMax[i])), flash);
            String t = left >= 100 ? Integer.toString((int) Math.ceil(left / 20)) : tenths(left);
            float half = Math.min(size / 2 - 2, Draw.width(t, 1) / 2 + 2);
            Draw.rect(x + size / 2 - half, y + size / 2 - 6, half * 2, 11, Draw.argb(Draw.SOOT, .8f));
            Draw.centered(t, x + size / 2 + .5f, y + size / 2 - 4, 1f, Draw.TALLOW, 1f);
        }
        if (flash > 0) Draw.rect(x + 2, y + 2, size - 4, size - 4, Draw.argb(Draw.DANGER, flash * .45f));
        keyName(Keys.name(Keys.SKILLS[i]), x, y, size, ready);
    }

    /** Two leaves shut over something that is resting. What can be seen between them is how far it has got. */
    private static void lids(float x, float y, float side, float shut, float flash) {
        float half = side / 2 * shut;
        int dark = 0xFF14271C, mid = 0xFF22432C, rib = 0xFF2F5A38, edge = 0xFF000000 | Draw.mix(0x9C2E28, 0xFF7A60, flash);
        if (half < .5f) return;
        for (int k = 0; k < 2; k++) {
            float top = k == 0 ? y : y + side - half;
            Draw.rect(x, top, side, half, mid);
            Draw.rect(x, k == 0 ? top : top + half - Math.min(3, half), side, Math.min(3, half), dark);
            for (float i = side / 8; i < side; i += side / 4) Draw.rect(x + i - .5, top, 1, half, rib);
            Draw.rect(x, k == 0 ? top + half - 1 : top, side, 1, edge);
        }
    }

    /** The petals round the ultimate: only there once it is full, and never quite still. */
    private static void corolla(float cx, float cy, float slot, int factor) {
        if (petals < .1f) return;
        float size = 64 * Math.max(1, Math.round(slot * 1.75f * factor / 64)) / factor;
        Draw.corolla(petals < .5f ? 0 : petals < .9f ? 1 : 2, cx, cy, size, 1);
    }

    /** A bud that fills with sap from the bottom, and opens when it is full. */
    private static void ultimate(State s, float x, float y, float size, float icon, float dt) {
        float now = ClientState.now(), in = (size - icon) / 2, flash = Draw.clamp(1 - (now - DENIED[2]) / 8, 0, 1);
        shownUlt = s.ult < shownUlt - .3f ? s.ult : shownUlt + (s.ult - shownUlt) * Math.min(1, dt * .3f);
        boolean ready = s.ult >= 1;
        if (ready && !WAS_READY[2]) {
            READY[2] = now;
            Draw.sound("grow", .8f, 1.1f);
        }
        WAS_READY[2] = ready;
        petals += ((ready ? 1 : 0) - petals) * Math.min(1, dt * .25f);
        float shine = Draw.clamp(1 - (now - READY[2]) / 16, 0, 1);
        if (shine > 0)
            for (int i = 0; i < 2; i++) {
                float o = (1 - shine) * (12 + 10 * i) + 1;
                Draw.outline(x - o, y - o, size + 2 * o, size + 2 * o, 2, Draw.argb(i == 0 ? 0xFFF3C4 : s.cls.color, shine * .8f));
            }
        if (ready) {
            // A slow swell of the class's colour round the slot, so that it can be seen without being looked at.
            float o = 1 + 1.5f * Draw.pulse(24);
            Draw.rect(x - o, y - o, size + 2 * o, size + 2 * o, Draw.argb(s.cls.color, .85f));
        }
        Draw.plate(x, y, size, size, ready);
        float f = Draw.clamp(shownUlt, 0, 1), inner = size - 4;
        if (!ready) {
            sap(x + 2, y + 2, inner, f, now);
            Icons.named(Icons.key(s.skills[2]), x + in, y + in, icon, 0x9C9C96, 1);
            Draw.rect(x + 2, y + 2, inner, inner * (1 - f), Draw.argb(Draw.SOOT, .45f));
            Draw.centered((int) (s.ult * 100) + "%", x + size / 2, y + size / 2 - 4, 1f, Draw.TALLOW, 1f);
        } else {
            Icons.named(Icons.key(s.skills[2]), x + in, y + in, icon);
            // Light running along the rim.
            Draw.runner(x + 2, y + 2, inner, inner, now * .0125f, inner * .3f, 0xFFFFF3C4);
            Draw.runner(x + 2, y + 2, inner, inner, now * .0125f + .5f, inner * .3f, 0xFFFFF3C4);
            if (shine > 0) Draw.rect(x + 3, y + 3, size - 6, size - 6, Draw.argb(0xFFF6DC, shine * .7f));
        }
        if (flash > 0) Draw.rect(x + 2, y + 2, inner, inner, Draw.argb(Draw.DANGER, flash * .55f));
        keyName(Keys.name(Keys.SKILLS[2]), x, y, size, ready);
        float since = now - burstAt;
        if (since < 0 || since > 16) return;
        // Everything the flower had, all at once.
        float cx = x + size / 2, cy = y + size / 2;
        for (int i = 0; i < 18; i++) {
            float a = i * .698f + (i % 3) * .21f, out = size * .5f + (2.2f + i % 4 * .8f) * since * (1 - since / 48), left = 1 - since / 16, big = i % 3 == 0 ? 4 : 3;
            float px = Math.round(cx + (float) Math.cos(a) * out), py = Math.round(cy + (float) Math.sin(a) * out + since * since * .09f);
            int c = Draw.argb(i % 3 == 0 ? 0xFFF3C4 : i % 3 == 1 ? s.cls.color : Draw.mix(s.cls.color, 0xFFFFFF, .4f), Math.min(1, left * 2));
            Draw.rect(px - big / 2, py - 1, big, 2, c);
            Draw.rect(px - 1, py - big / 2, 2, big, c);
        }
    }

    private static float burstAt = -100;

    /** The key has been pressed with the flower open. */
    static void burst() {
        burstAt = ClientState.now();
    }

    /** Amber, up to a line that rocks. */
    private static void sap(float x, float y, float side, float f, float now) {
        if (f <= .01f) return;
        int cols = 6;
        for (int i = 0; i < cols; i++) {
            float top = f > .97f ? 0 : Draw.clamp(side * (1 - f) + (float) Math.sin(now * .16f + i * 1.1f) * 1.2f, 0, side), cx = x + side * i / cols;
            Draw.gradient(cx, y + top, side / cols, side - top, 0xD0EA8A1F, 0xD0EA8A1F, 0xE06B2C0A, 0xE06B2C0A);
            Draw.rect(cx, y + top, side / cols, 1, 0xFFFFE08A);
        }
        for (int i = 0; i < 3; i++) {
            float t = (now * .012f + i * .37f) % 1, by = side - t * side * f;
            if (t < .92f) Draw.rect(x + side * (.2f + .3f * i), y + by, 1, 1, Draw.argb(0xFFF0C0, .8f));
        }
    }

    private static void keyName(String key, float x, float y, float size, boolean ready) {
        float k = Math.min(.9f, (size - 6) / Math.max(1, Draw.width(key, 1))), w = Draw.width(key, k), h = 8 * k + 1;
        Draw.rect(x + size - w - 4, y + size - h - 1, w + 4, h + 1, 0xFF000000 | Draw.SOOT);
        if (ready) Draw.rect(x + size - w - 3, y + size - h, w + 2, h - 1, 0xFFE6DCC0);
        GlStateManager.pushMatrix();
        GlStateManager.translate(x + size - 1.6f - w, y + size - h + .7f, 0);
        GlStateManager.scale(k, k, 1);
        Draw.font().drawString(key, 0, 0, ready ? 0xFF101A18 : 0xFF000000 | Draw.ASH);
        GlStateManager.popMatrix();
        GlStateManager.color(1, 1, 1, 1);
    }

    private static String tenths(float ticks) {
        int t = (int) Math.ceil(ticks / 2);
        return t / 10 + "." + t % 10;
    }

    /** One pod per charge, on a stem under the health. */
    private static int lastDash = -1, ripe;
    private static float ripeAt = -100;

    private static void dash(State s, float x, float y, float width) {
        if (s.dashMax <= 0) return;
        String key = Keys.name(Keys.DASH);
        float cap = Draw.width(key, .8f) + 4, label = cap + Draw.width("Dash", .8f) + 7, total = width - label, seg = (total - 2 * (s.dashMax - 1)) / s.dashMax;
        float part = 1 - Draw.clamp((s.dashCd - ClientState.sinceState()) / s.dashCdMax, 0, 1);
        // The same white cap as on everything else that has a key, and what it is for: this is the one that keeps people alive.
        Draw.rect(x, y - 1, cap, 8.5, 0xFF000000 | Draw.SOOT);
        Draw.rect(x + .5, y - .5, cap - 1, 7.5, 0xFF000000 | (s.dash > 0 ? 0xE6DCC0 : 0x55625B));
        GlStateManager.pushMatrix();
        GlStateManager.translate(x + 2.2f, y + .1f, 0);
        GlStateManager.scale(.8f, .8f, 1);
        Draw.font().drawString(key, 0, 0, 0xFF101A18);
        GlStateManager.popMatrix();
        GlStateManager.color(1, 1, 1, 1);
        Draw.text("Dash", x + cap + 3, y, .8f, s.dash > 0 ? Draw.TALLOW : Draw.ASH, 1f);
        x += label;
        Draw.rect(x, y + 2.5, total, 1, 0xFF3A2C1E);
        float now = ClientState.now();
        if (s.dash > lastDash && lastDash >= 0) {
            ripeAt = now;
            ripe = s.dash - 1;
        }
        lastDash = s.dash;
        for (int i = 0; i < s.dashMax; i++, x += seg + 2) {
            pod(x, y, seg, i < s.dash ? 1 : i == s.dash ? part : 0, i < s.dash);
            float lit = 1 - (now - ripeAt) / 7;
            if (i == ripe && lit > 0 && lit <= 1) {
                Draw.outline(x - 1, y - 1, seg + 2, 8, 1, Draw.argb(0xF4FFD0, lit));
                Draw.rect(x + 2, y + 1, seg - 4, 4, Draw.argb(0xF4FFD0, lit * .6f));
            }
        }
    }

    private static void pod(float x, float y, float w, float f, boolean ripe) {
        Draw.rect(x + 2, y, w - 4, 6, 0xFF000000 | Draw.SOOT);
        Draw.rect(x, y + 1, w, 4, 0xFF000000 | Draw.SOOT);
        Draw.rect(x + 2, y + 1, w - 4, 4, 0xFF16241C);
        float in = (w - 2) * f;
        if (in <= 0) return;
        Draw.rect(x + 1, y + 2, in, 2, 0xFF000000 | (ripe ? 0x79B04E : 0x3F6B3A));
        if (in > 2) {
            float mid = Math.min(in - 1, w - 4);
            Draw.rect(x + 2, y + 1, mid, 1, 0xFF000000 | (ripe ? 0xCFE88C : 0x5C8A4A));
            Draw.rect(x + 2, y + 4, mid, 1, 0xFF000000 | (ripe ? 0x43793A : 0x2C5832));
        }
        // Seeds showing through, when it is ready to go.
        if (ripe) for (float i = 5; i < w - 4; i += 7) Draw.rect(x + i, y + 2, 2, 2, 0xFFB6DC72);
    }

    /** What is on you, newest rules first. The clock is the part still lit. */
    private static void statuses(State s, float x, float bottom, float width, int factor) {
        float icon = Icons.snap(16, factor), cell = icon + 4;
        int most = Math.min(s.fx.length / 4, (int) (width / (cell + 2)));
        float left = x + width / 2 - (most * (cell + 2) - 2) / 2, y = bottom - cell;
        for (int i = 0; i < most; i++, left += cell + 2) {
            Status t = ClientState.pick(Status.values(), s.fx[i * 4]);
            int of = s.fx[i * 4 + 2], n = s.fx[i * 4 + 3];
            Draw.rect(left, y, cell, cell, Draw.argb(Draw.SOOT, .8f));
            Draw.rect(left, y + cell - 1, cell, 1, 0xFF000000 | Draw.STONE);
            float f = of <= 0 ? 1 : Draw.clamp((s.fx[i * 4 + 1] - ClientState.sinceState()) / of, 0, 1);
            Draw.rect(left, y + cell - 1, cell * f, 1, 0xFF000000 | t.color);
            Icons.status(t, left + 2, y + 1.5f, icon);
            if (of > 0 && f < .25f && Draw.pulse(8) > .5f) Draw.rect(left, y, cell, cell, Draw.argb(Draw.SOOT, .45f));
            if (n > 0) {
                String c = Integer.toString(n);
                Draw.text(c, left + cell - Draw.width(c, .8f), y + cell - 8, .8f, 0xFFFFFF, 1f);
            }
        }
    }

    // ---- centre and edges

    /** Who has just come in, or what they have just done, small and under the middle, where it is not in front of them. */
    private static void caption(String a, String b, int w, int h, float age) {
        if (age < 0 || age > 70) return;
        float alpha = Draw.clamp(Math.min(age / 4, (70 - age) / 14), 0, 1), cx = w / 2f, y = h * .66f, max = w * .6f;
        float ka = a.isEmpty() ? 0 : Draw.fit(a, max, 1.6f), kb = b.isEmpty() ? 0 : Draw.fit(b, max, 1);
        float half = Math.max(a.isEmpty() ? 0 : Draw.width(a, ka), b.isEmpty() ? 0 : Draw.width(b, kb)) / 2 + 6, tall = (a.isEmpty() ? 0 : 10 * ka + 3) + (b.isEmpty() ? 0 : 10 * kb);
        int soot = Draw.argb(Draw.SOOT, .72f * alpha), clear = Draw.argb(Draw.SOOT, 0);
        // Over whatever is being said about buttons, and not behind it.
        y = Math.min(y, above(h) - 2 - Hints.tall() - tall - 6);
        Draw.rect(cx - half, y - 4, half * 2, tall + 7, soot);
        Draw.gradient(cx - half - 24, y - 4, 24, tall + 7, clear, soot, soot, clear);
        Draw.gradient(cx + half, y - 4, 24, tall + 7, soot, clear, clear, soot);
        if (!a.isEmpty()) {
            Draw.centered(a, cx, y, ka, ClientState.titleColor, alpha);
            y += 10 * ka + 3;
        }
        if (!b.isEmpty()) Draw.centered(b, cx, y, kb, a.isEmpty() ? Draw.mix(ClientState.titleColor, Draw.TALLOW, .45f) : Draw.TALLOW, alpha);
    }

    private static void title(State s, int w, int h) {
        String a = ClientState.titleA, b = ClientState.titleB;
        float age = ClientState.now() - ClientState.titleTick, span = span();
        if (a.isEmpty() && b.isEmpty()) return;
        if (ClientState.titleLow) {
            caption(a, b, w, h, age);
            return;
        }
        if (age < 0 || age > span) return;
        // Whoever is already reading a door has heard it.
        if (!s.fight && age > 26 && age < span - 18 && DoorSigns.looking()) ClientState.titleTick -= Math.round(span - 18 - age);
        float alpha = age < 4 ? age / 4 : age > span - 18 ? (span - age) / 18 : 1;
        float cx = w / 2f, y = h * .24f;
        // Between the edges of the map and its mirror image, so that nothing is written over it.
        float max = Math.max(w * .5f, w - 2 * (Draw.clamp(w * .17f, 58, 108) + 14));
        if (!a.isEmpty()) {
            // The paint comes up at once, so that it can be read, and the sap goes across it after.
            float k = Draw.titleFit(a, cx, y, max, 1.8f, ClientState.titleColor, alpha, (age - 1) / 11), wide = Draw.titleWidth(a, k);
            Draw.rule(cx, y + 31, (wide * .8f + 60) * Math.min(1, .3f + age / 14), alpha);
            y += 43;
        }
        if (b.isEmpty()) return;
        String longest = "";
        for (String l : b.split("\n")) if (Draw.width(l, 1) > Draw.width(longest, 1)) longest = l;
        float k = Math.max(1, Draw.fit(longest, max, a.isEmpty() ? 1.6f : 1.15f));
        // Lines of about the same length, rather than one word left over.
        int lines = Draw.wrap(b, max + .5f, k).size();
        float wide = lines == 1 || b.indexOf('\n') >= 0 ? max : Math.min(max, Draw.width(b, k) / lines * 1.12f);
        if (Draw.wrap(b, wide + .5f, k).size() > lines) wide = max;
        if (a.isEmpty()) {
            float half = wide / 2 + 30, tall = lines * 11 * k + 6;
            int soot = Draw.argb(Draw.SOOT, .7f * alpha), clear = Draw.argb(Draw.SOOT, 0);
            Draw.gradient(cx - half, y - 4, half, tall, clear, soot, soot, clear);
            Draw.gradient(cx, y - 4, half, tall, soot, clear, clear, soot);
        }
        for (String line : Draw.wrap(b, wide + .5f, k)) {
            Draw.centered(line, cx, y, k, a.isEmpty() ? ClientState.titleColor : Draw.TALLOW, alpha);
            y += 11 * k;
        }
    }

    /** Where the boss and the sign leave off. */
    private static float topEnds;
    /** What the city has left to say, and what it is saying. */
    private static final List<String> TO_SAY = new ArrayList<String>();
    private static String saying = "";
    private static List<String> said = new ArrayList<String>();
    private static float saidIn, saidFor, closing, noticeOpen;
    private static boolean curtain, opened, fighting;
    /** When the last of them went down, or -1. */
    private static int fellAt = -1;

    /** The city has something to say. It waits for the curtain, for any title and for whatever page is open: nobody can hear two things at once. */
    static void say(String text) {
        // In a fight it is about the fight, and no use later.
        if (ClientState.state != null && ClientState.state.fight) TO_SAY.clear();
        TO_SAY.add(text);
    }

    /**
     * There is a title to go up while the city is still talking. A heading is worth breaking off for, and what was left unsaid can be read in the
     * chat. A line without one is said after, by the same voice. True if it was put off like that.
     */
    static boolean wait(String a, String b) {
        State s = ClientState.state;
        if (s == null || s.fight || saying.isEmpty() || closing > 0 || a.isEmpty() && b.isEmpty()) return false;
        if (a.isEmpty()) {
            say(b);
            return true;
        }
        breakOff(Minecraft.getMinecraft());
        return false;
    }

    private static void breakOff(Minecraft mc) {
        if (saidFor < life(saying) * .7f) mc.ingameGUI.getChatGUI().printChatMessage(new ChatComponentText(EnumChatFormatting.GRAY + saying));
        closing = 1;
    }

    /** Whoever was speaking is no longer able to. */
    static void hush() {
        TO_SAY.clear();
        closing = 1;
    }

    /** How long a sentence stays: as long as it takes to say, and then to read. */
    private static float life(String text) {
        return 34 + .85f * text.length();
    }

    /** How long a title stays. A rule to be read under it buys it more. */
    private static float span() {
        return 64 + Math.min(56, Math.max(0, ClientState.titleB.length() - 24) * .8f);
    }

    static boolean titled() {
        float age = ClientState.tick - ClientState.titleTick;
        return age >= 0 && age <= span() && !(ClientState.titleA.isEmpty() && ClientState.titleB.isEmpty());
    }

    /** Once a client tick: whose turn it is to speak. */
    static void tick(Minecraft mc) {
        State s = ClientState.state;
        boolean down = Curtain.isDown();
        if (down && !curtain) ClientState.titleTick = -1000;
        // Nothing starts being said until there is somebody to see it.
        else if (down && ClientState.titleTick >= 0) ClientState.titleTick = ClientState.tick + 5;
        curtain = down;
        if (s == null) return;
        // The rest of it can be read later, by anybody who wants to.
        if (s.fight && !fighting && !saying.isEmpty() && saidFor >= 0) breakOff(mc);
        fighting = s.fight;
        if (!s.fell) fellAt = -1;
        else if (fellAt < 0) {
            fellAt = ClientState.tick;
            hush();
            SPROUTS.clear();
        }
        boolean page = mc.currentScreen instanceof RiftScreen, busy = down || page || titled() && !s.fight;
        // What has come up on the Seedling can wait until everybody else has finished, and then has the floor.
        if (!heardSprout && (busy || titled() || s.fight || !saying.isEmpty() || !TO_SAY.isEmpty())) sproutAt = ClientState.now() + 1;
        busy |= heardSprout && !SPROUTS.isEmpty();
        if (!saying.isEmpty()) {
            boolean read = !DoorSigns.looking() || s.fight;
            noticeOpen = Draw.clamp(noticeOpen + (closing > 0 || !read || saidFor > life(saying) ? -.2f : .2f), 0, 1);
            if (read) saidFor++;
            if (noticeOpen <= 0 && (closing > 0 || saidFor > life(saying))) saying = "";
            else if (s.fight && !TO_SAY.isEmpty()) saying = "";
        }
        if (saying.isEmpty() && !TO_SAY.isEmpty() && !busy) {
            saying = TO_SAY.remove(0);
            saidFor = saidIn = noticeOpen = closing = 0;
        }
        // The first graft of a shift is what everybody is here for, and there is nothing else in the lift. It is held out rather than announced.
        boolean first = s.floor == 0 && s.pending > 0 && !s.fight && ClientState.map != null && ClientState.map.been.size() <= 1;
        if (first && !opened && !busy && mc.currentScreen == null) {
            opened = true;
            Net.toServer(Net.PENDING, new NBTTagCompound());
        }
    }

    /** Whether the city is talking and nothing is being fought, in which case it takes the place of the sign. */
    private static boolean addressed(State s) {
        return !s.fight && s.bossName == null && !saying.isEmpty();
    }

    /**
     * The city has something to tell you: a strip of enamel with an eye on it, and the words said a few at a time. It hangs from the top of
     * the screen, where nothing is ever held or fought, under whatever a fight has put there.
     */
    private static void notice(int w) {
        if (saying.isEmpty() || noticeOpen <= 0) return;
        float max = Math.min(250, w - 2 * Math.max(Draw.clamp(w * .17f, 58, 108) + 10, Math.min(130, w * .3f)) - 24);
        if (saidIn != max) {
            saidIn = max;
            said = Draw.wrap(saying, max, 1);
        }
        float wide = 0, tall = said.size() * 11 + 15;
        for (String l : said) wide = Math.max(wide, Draw.width(l, 1));
        float cx = Math.round(w / 2f), y = Math.round(topEnds + 8), half = Math.round(wide / 2 + 14);
        GlStateManager.pushMatrix();
        GlStateManager.translate(cx, y + tall / 2, 0);
        GlStateManager.scale(1, Math.max(.05f, noticeOpen), 1);
        GlStateManager.translate(-cx, -y - tall / 2, 0);
        Draw.plate(cx - half, y, half * 2, tall, false);
        int left = (int) (saidFor * 2.2f);
        for (int i = 0; i < said.size() && left > 0; i++) {
            String l = said.get(i);
            Draw.text(l.substring(0, Math.min(left, l.length())), cx - Draw.width(l, 1) / 2, y + 10 + i * 11, 1, Draw.TALLOW, 1);
            left -= l.length();
        }
        GlStateManager.popMatrix();
        float px = Draw.px();
        Draw.eye(cx, y, 16 * Math.max(1, Math.round(px)) / px, Draw.blinks(5) ? .2f : noticeOpen, 0, 0, false, 1);
    }

    /** It is over. All there is to read is that it is, what did it, and what the city makes of it. */
    private static void fell(Minecraft mc, State s, int w, int h, float dt) {
        float age = ClientState.now() - ClientState.titleTick, dark = Draw.clamp(age / 24, 0, 1);
        Draw.rect(0, 0, w, h, Draw.argb(Draw.SOOT, .62f * dark));
        float bar = Math.min(176, w - 40), cx = w / 2f, y = h * .3f, max = Math.min(w - 24, 340);
        health(mc, cx - bar / 2, h - 30, bar, dt, 0);
        float k = Draw.titleFit(ClientState.titleA, cx, y, w * .8f, 2f, ClientState.titleColor, Math.min(1, age / 4), (age - 1) / 14);
        Draw.rule(cx, y + 34, (Draw.titleWidth(ClientState.titleA, k) * .8f + 60) * Math.min(1, .3f + age / 14), 1);
        y += 46;
        for (int i = 0; i < 2; i++) {
            String t = i == 0 ? s.killer : ClientState.titleB;
            float a = Draw.clamp((age - 5 - 7 * i) / 6, 0, 1);
            if (t.isEmpty() || a <= .03f) continue;
            float z = i == 0 ? Math.max(1, Draw.fit(t, max, 1.4f)) : 1;
            for (String l : Draw.wrap(t, max, z)) {
                Draw.centered(l, cx, y, z, i == 0 ? Draw.TALLOW : Draw.ASH, a);
                y += 11 * z;
            }
            y += 4;
        }
    }

    private static void downed(State s, int w, int h) {
        float cx = w / 2f, y = h * .24f;
        Draw.rect(0, 0, w, h, 0x50300804);
        // It goes out of the letters as it goes out of you, and comes back the same way.
        boolean helped = s.revive > 0;
        float left = Math.max(0, s.downTicks - ClientState.sinceState());
        Draw.titleFit("Down", cx, y, w, 1.8f, Draw.DANGER, .8f + .2f * Draw.pulse(20), helped ? s.revive : left / 600);
        y += 34;
        Draw.centered(helped ? "Somebody is getting you up" : "Gone in " + (int) Math.ceil(left / 20) + "s", cx, y, 1f, Draw.TALLOW, 1f);
        float bw = Math.min(150, w * .5f);
        Draw.bar(cx - bw / 2, y + 13, bw, 9, helped ? s.revive : left / 600, helped ? Draw.BRASS : Draw.DANGER);
    }

    /** When a blow was last met with a raised blade. Those leave no mark on the picture. */
    private static float spared = -100;

    private static void vignette(Minecraft mc, State s, int w, int h) {
        float f = mc.thePlayer.getHealth() / Math.max(1, mc.thePlayer.getMaxHealth()), now = ClientState.now();
        if (s.downed) f = 0;
        float blow = Feel.guarded() || now - spared < 10 ? 0 : Draw.clamp(1 - (now - hurtAt) / 10, 0, 1) * Math.min(.2f, hurt / Math.max(1, lastMax) * .9f);
        float a = f >= .35f ? blow : Math.max(blow, (1 - f / .35f) * (.2f + .2f * thump(now)) + .06f);
        if (a < .02f) return;
        int c = Draw.argb(0x8A1408, a), z = 0x8A1408;
        double ex = w * .16, ey = h * .2;
        Draw.gradient(0, 0, ex, h, c, z, z, c);
        Draw.gradient(w - ex, 0, ex, h, z, c, c, z);
        Draw.gradient(0, 0, w, ey, c, c, z, z);
        Draw.gradient(0, h - ey, w, ey, z, z, c, c);
    }

    /** Name, cooldown and text, for tooltips and class pages. */
    static void describe(List<String> out, Ability a) {
        out.add(a.label);
        out.add(a.slot == 2 ? "Ultimate, charged by fighting" : "Skill, ready every " + Stat.trim(a.cooldown / 20f) + " seconds");
        out.add(a.text);
    }
}
