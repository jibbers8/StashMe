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
import com.riftfall.item.ItemRiftWeapon;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.Entity;
import net.minecraft.item.ItemStack;

import java.util.Arrays;
import java.util.List;

/**
 * In-run overlay. Everything needed mid-fight sits in one row at the bottom centre: two skills, health with the dash
 * under it and whatever is on you above it, then the ultimate. Run info and party go top left, the boss or the
 * objective top centre, the map top right. The hotbar is hidden, since a run has only the one weapon in it.
 */
final class Hud {
    private static final int CHAT_TOP = 122, PARTY_TOP = 46;
    private static final int HEALTH = 0xB04A38, HEALED = 0x6FA68F, SHIELD = 0x8FB9C4;
    private static final int[] HEARD = new int[Patron.values().length];
    private static final float[] DENIED = {-100, -100, -100}, READY = {-100, -100, -100};
    private static final boolean[] WAS_READY = {true, true, true};

    private static float shownUlt, shownHealth = 1, shownBoss = 1, ghostBoss = 1, lastFrame;
    private static float lastHealth = -1, lastMax, hurtAt = -100, healAt = -100, hurt, healed, goldAt = -100;
    private static int lastGold = -1;
    private static String shownBossName, note;
    private static int noteColor;
    private static float noteAt = -100;

    private Hud() {}

    static void reset() {
        shownUlt = 0;
        shownBossName = null;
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

    static void draw(Minecraft mc, ScaledResolution res) {
        State s = ClientState.state;
        if (s == null || mc.gameSettings.hideGUI || mc.thePlayer == null || mc.currentScreen instanceof RiftScreen) return;
        int w = res.getScaledWidth(), h = res.getScaledHeight();
        float now = ClientState.now(), dt = Draw.clamp(now - lastFrame, 0, 5);
        lastFrame = now;

        Draw.begin();
        vignette(mc, s, w, h);
        float mapSize = Draw.clamp(w * .17f, 58, 108);
        float sideWidth = Math.max(mapSize + 10, Math.min(130, w * .3f));
        float topWidth = Math.min(200, w - 2 * sideWidth - 12);
        float leftWidth = Math.min(130, (w - topWidth) / 2 - 12);
        if (!mc.gameSettings.showDebugInfo) {
            info(s, leftWidth);
            if (s.party.size() > 1) party(s, h, leftWidth);
            minimap(s, w, mapSize, res.getScaleFactor(), dt);
            top(s, w / 2f, topWidth, res.getScaleFactor(), dt);
        }
        bottom(mc, s, w, h, res.getScaleFactor(), dt);
        if (s.downed) downed(s, w, h);
        else {
            title(w, h);
            rewards(mc, s, w, h);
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

    private static void info(State s, float width) {
        int[] boons = heard();
        boolean any = boons != null;
        int soot = Draw.argb(Draw.SOOT, .78f), clear = Draw.argb(Draw.SOOT, .1f);
        Draw.gradient(2, 2, width + 6, any ? 40 : 27, soot, clear, clear, soot);
        Draw.rect(2, 2, 1.5, any ? 40 : 27, 0xFF000000 | Draw.BRONZE);
        Draw.fitted(s.title, 7, 5, width - 4, 1f, Draw.TALLOW);

        float now = ClientState.now();
        if (lastGold >= 0 && s.gold > lastGold) goldAt = now;
        lastGold = s.gold;
        float jump = Draw.clamp(1 - (now - goldAt) / 7, 0, 1);
        Icons.named("hud/gold", 6, 15 - 2 * jump, 10);
        String gold = Integer.toString(s.gold);
        Draw.text(gold, 18, 16, Draw.mix(Draw.BRASS, 0xFFFFFF, jump * .7f));
        float x = 18 + Draw.width(gold, 1) + 7;
        if (width >= 84) {
            String time = Draw.time(s.time + (int) ClientState.sinceState());
            Draw.text(time, x, 16, Draw.ASH);
            x += Draw.width(time, 1) + 7;
        }
        if (s.heat > 0 && x + 20 < width + 6) {
            Icons.named("hud/weight", x, 15, 10);
            Draw.text(Integer.toString(s.heat), x + 12, 16, 0xE08A78);
        }
        if (!any) return;
        x = 6;
        float each = Math.min(21, width / Patron.values().length);
        for (Patron p : Patron.values()) {
            int n = boons[p.ordinal()];
            if (n == 0) continue;
            Draw.crest(p, x, 28, 12, p.color, 1);
            Draw.text(Integer.toString(n), x + 12, 32, .7f, Draw.TALLOW, 1f);
            x += each;
        }
    }

    /** Boons held from each bell, or null before the first. A chord counts for both. */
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
            Draw.rect(2, y, bar + 27, 20, Draw.argb(m.downed ? 0x3A0C08 : Draw.SOOT, .7f));
            Draw.rect(2, y, 1.5, 20, 0xFF000000 | (m.cls == null ? Draw.BRONZE : m.cls.color));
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
        Draw.sheet(x, y, size, size);
        Draw.clip(x + 1, y + 1, size - 2, size - 2, factor);
        new RoomMap(ClientState.map, s, x, y, size, size, size * .37f, mapX, mapZ, factor).draw(null, false);
        Draw.unclip();
        Draw.sheetRim(x, y, size, size, 7);
        String key = Keys.name(Keys.BUILD);
        Draw.right(key, w - 5, y + size + 4, .7f, Draw.ASH);
    }

    /** Easy to miss in a corner, so between fights it is put where the player is looking. */
    private static void rewards(Minecraft mc, State s, int w, int h) {
        if (s.pending <= 0 || mc.currentScreen != null) return;
        String key = Keys.name(Keys.REWARDS), text = s.pending == 1 ? "An offer is waiting" : s.pending + " offers are waiting";
        // Beneath the map, out of the way of the room, and larger once there is time to stop and answer.
        float size = s.fight ? 14 : 18, x = w - 5 - size, y = Draw.clamp(w * .17f, 58, 108) + 16;
        Icons.named("choice/patron", x, y, size);
        if (s.fight) {
            Draw.right(s.pending + "  " + key, x - 2, y + 4, .8f, Draw.ASH);
            return;
        }
        float kw = Math.max(14, Draw.width(key, 1) + 9);
        key(key, x - kw - 3, y + 3, kw, Draw.pulse(30) > .5f);
        Draw.right(text, x - kw - 8, y + 5, .9f, Draw.TALLOW);
    }

    /** A key cap. */
    private static void key(String name, float x, float y, float w, boolean lit) {
        Draw.rect(x, y, w, 13, 0xFF000000 | Draw.SOOT);
        Draw.rect(x + 1, y + 1, w - 2, 10, 0xFF000000 | (lit ? Draw.BRASS : Draw.BRONZE_LIGHT));
        float k = Draw.fit(name, w - 4, 1f), at = x + w / 2 - Draw.width(name, k) / 2;
        Draw.font().drawString(name, (int) at, (int) (y + 2.5f), 0xFF000000 | Draw.SOOT);
        GlStateManager.color(1f, 1f, 1f, 1f);
    }

    // ---- top centre

    private static void top(State s, float cx, float width, int factor, float dt) {
        float y = 5;
        if (s.bossName != null) {
            float f = Draw.clamp(s.bossHp / s.bossMax, 0, 1);
            if (!s.bossName.equals(shownBossName)) {
                shownBossName = s.bossName;
                shownBoss = 0;
                ghostBoss = f;
            }
            shownBoss += (f - shownBoss) * Math.min(1, dt * .35f);
            ghostBoss = Math.max(f, ghostBoss - dt * .008f);
            boolean worse = s.bossPhase >= 2;
            // Only the name: "The Sexton, still keeping the hours" is unreadable at this size.
            int comma = s.bossName.indexOf(',');
            Draw.titleFit(comma < 0 ? s.bossName : s.bossName.substring(0, comma), cx, y - 2, width, .8f, worse ? Draw.mix(Draw.DANGER, Draw.TALLOW, .35f) : Draw.TALLOW, 1);
            y += 13;
            float x = cx - width / 2, in = width - 4;
            Draw.bar(x, y, width, 12, ghostBoss, Draw.TALLOW);
            Draw.fill(x + 2, y + 2, in * shownBoss, 8, worse ? Draw.DANGER : HEALTH);
            for (int i = 1; i < 4; i++) Draw.rect(x + 2 + in * i / 4, y + 2, 1, i == 2 ? 8 : 3, Draw.argb(i == 2 ? worse ? Draw.SOOT : Draw.BRASS : Draw.SOOT, .8f));
            y += 15;
            float icon = Icons.snap(16, factor);
            WorldFx.bossStatuses(cx, y, icon);
            if (!s.objective.isEmpty()) y += icon + 5;
        } else shownBossName = null;
        if (s.objective.isEmpty()) return;
        // "Wave 2 of 3  -  5 left": what to do, then how much of it there is.
        int cut = s.objective.indexOf("  -  ");
        String what = cut < 0 ? s.objective : s.objective.substring(0, cut), left = cut < 0 ? "" : s.objective.substring(cut + 5);
        float a = Draw.width(what, 1), b = left.isEmpty() ? 0 : Draw.width(left, 1) + 8, k = Math.min(1, (width + 20) / (a + b)), x = cx - (a + b) * k / 2;
        int soot = Draw.argb(Draw.SOOT, .7f), clear = Draw.argb(Draw.SOOT, 0);
        float half = (a + b) * k / 2 + 24, tall = s.progress >= 0 ? 20 : 13;
        Draw.gradient(cx - half, y - 3, half, tall, clear, soot, soot, clear);
        Draw.gradient(cx, y - 3, half, tall, soot, clear, clear, soot);
        Draw.text(what, x, y, k, s.fight ? Draw.TALLOW : Draw.ASH, 1f);
        if (!left.isEmpty()) Draw.text(left, x + (a + 8) * k, y, k, Draw.BRASS, 1f);
        if (s.progress >= 0) {
            float bw = Math.min(width * .6f, 120);
            Draw.bar(cx - bw / 2, y + 11, bw, 5, s.progress, Draw.BRONZE_LIGHT);
        }
    }

    // ---- bottom centre

    private static void bottom(Minecraft mc, State s, int w, int h, int factor, float dt) {
        // Sizes come from the pictures, so that those are never blurred.
        float skill = Icons.snap(24, factor), great = Icons.snap(32, factor), slot = skill + 6, big = great + 6;
        float bar = Math.min(176, w - 2 * slot - big - 24), total = 2 * slot + 3 + bar + big + 10, x = Math.round(w / 2f - total / 2), base = h - 5;
        for (int i = 0; i < 2; i++) skill(s, i, x + i * (slot + 3), base - slot, slot, skill);
        float hx = x + 2 * slot + 8;
        health(mc, hx, base - 25, bar, dt);
        dash(s, hx, base - 8, bar);
        ultimate(s, hx + bar + 5, base - big, big, great, dt);
        statuses(s, hx, base - 27, bar, factor);
        float age = ClientState.now() - noteAt;
        if (note != null && age < 22) Draw.centered(note, hx + bar / 2, base - 58 - Math.min(6, age), 1f, noteColor, Draw.clamp((22 - age) / 8, 0, 1));
    }

    private static void health(Minecraft mc, float x, float y, float width, float dt) {
        float hp = mc.thePlayer.getHealth(), max = Math.max(1, mc.thePlayer.getMaxHealth()), extra = mc.thePlayer.getAbsorptionAmount(), now = ClientState.now();
        float f = Draw.clamp(hp / max, 0, 1);
        if (lastHealth >= 0 && max == lastMax) {
            if (hp < lastHealth - .05f) {
                hurt = (now - hurtAt < 12 ? hurt : 0) + lastHealth - hp;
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
        if (low) Draw.outline(x - 1, y - 1, width + 2, 16, 1, Draw.argb(Draw.DANGER, .35f + .65f * Draw.pulse(16)));
        Draw.bar(x, y, width, 14, shownHealth, 0xA89C80);
        int fill = low ? Draw.mix(HEALTH, Draw.DANGER, Draw.pulse(16)) : HEALTH;
        fill = Draw.mix(fill, HEALED, mend * .7f);
        Draw.fill(x + 2, y + 2, (width - 4) * f, 10, Draw.mix(fill, 0xFFFFFF, blow * .7f));
        if (extra > 0) {
            float sw = (width - 4) * Math.min(1, extra / max);
            Draw.fill(x + 2, y + 2, sw, 4, SHIELD);
            Draw.rect(x + 2 + sw - 1, y + 2, 1, 10, 0xFF000000 | SHIELD);
        }
        String t = (int) Math.ceil(hp) + " / " + (int) Math.ceil(max);
        float tw = Draw.width(t, 1), tx = x + width / 2 - (tw + (extra > 0 ? 16 : 0)) / 2;
        Draw.text(t, tx, y + 3, Draw.TALLOW);
        if (extra > 0) Draw.text("+" + (int) Math.ceil(extra), tx + tw + 3, y + 3, 0xC4E4EC);
        if (now - hurtAt < 24) Draw.text("-" + Stat.trim(hurt), x + 5, y + 3, 1f, 0xFFB4A0, Draw.clamp((24 - now + hurtAt) / 8, 0, 1));
        if (now - healAt < 24) {
            String g = "+" + Stat.trim(healed);
            Draw.text(g, x + width - 5 - Draw.width(g, 1), y + 3, 1f, 0xB8E4CF, Draw.clamp((24 - now + healAt) / 8, 0, 1));
        }
    }

    private static void skill(State s, int i, float x, float y, float size, float icon) {
        Ability a = s.cls.abilities[i];
        float now = ClientState.now(), left = ClientState.cooldown(i), in = (size - icon) / 2;
        boolean ready = left <= 0;
        if (ready && !WAS_READY[i]) {
            READY[i] = now;
            Draw.ring("bell", .12f, 2f);
        }
        WAS_READY[i] = ready;
        float shine = Draw.clamp(1 - (now - READY[i]) / 9, 0, 1), flash = Draw.clamp(1 - (now - DENIED[i]) / 8, 0, 1);
        if (shine > 0) {
            float o = 2 + 5 * (1 - shine);
            Draw.outline(x - o, y - o, size + 2 * o, size + 2 * o, 1.5, Draw.argb(Draw.BRASS, shine));
        }
        Draw.plate(x, y, size, size, ready);
        Icons.named(Icons.key(a), x + in, y + in, icon, ready ? 0xFFFFFF : 0x9A9A94, 1);
        if (shine > 0) Draw.rect(x + 3, y + 3, size - 6, size - 6, Draw.argb(0xFFF6DC, shine * .55f));
        if (left > 0) {
            Draw.sweep(x + 2, y + 2, size - 4, left / Math.max(1, s.cdMax[i]), Draw.argb(Draw.SOOT, .72f));
            String t = left >= 100 ? Integer.toString((int) Math.ceil(left / 20)) : tenths(left);
            Draw.centered(t, x + size / 2 + .5f, y + size / 2 - 4, 1f, Draw.TALLOW, 1f);
        }
        if (flash > 0) Draw.rect(x + 2, y + 2, size - 4, size - 4, Draw.argb(Draw.DANGER, flash * .55f));
        keyName(Keys.name(Keys.SKILLS[i]), x, y, size, ready);
    }

    /** Fills with hot metal from the bottom, and rings when it is full. */
    private static void ultimate(State s, float x, float y, float size, float icon, float dt) {
        float now = ClientState.now(), in = (size - icon) / 2, flash = Draw.clamp(1 - (now - DENIED[2]) / 8, 0, 1);
        shownUlt = s.ult < shownUlt - .3f ? s.ult : shownUlt + (s.ult - shownUlt) * Math.min(1, dt * .3f);
        boolean ready = s.ult >= 1;
        if (ready && !WAS_READY[2]) {
            READY[2] = now;
            Draw.ring("bell", .7f, .75f);
        }
        WAS_READY[2] = ready;
        float shine = Draw.clamp(1 - (now - READY[2]) / 16, 0, 1);
        if (shine > 0)
            for (int i = 0; i < 2; i++) {
                float o = (1 - shine) * (12 + 10 * i) + 1;
                Draw.outline(x - o, y - o, size + 2 * o, size + 2 * o, 2, Draw.argb(i == 0 ? 0xFFF3C4 : s.cls.color, shine * .8f));
            }
        if (ready) {
            // A slow swell of the class's colour behind the slot, so that it can be seen without being looked at.
            float o = 1 + 2 * Draw.pulse(24);
            Draw.rect(x - o, y - o, size + 2 * o, size + 2 * o, Draw.argb(s.cls.color, .75f));
        }
        Draw.plate(x, y, size, size, ready);
        float f = Draw.clamp(shownUlt, 0, 1), inner = size - 4, line = y + 2 + inner * (1 - f);
        if (!ready) Draw.gradient(x + 2, line, inner, inner * f, Draw.argb(0xE8743B, .75f), Draw.argb(0xE8743B, .75f), Draw.argb(0x7A1F0C, .85f), Draw.argb(0x7A1F0C, .85f));
        Icons.named(Icons.key(s.cls.abilities[2]), x + in, y + in, icon, ready ? 0xFFFFFF : 0x8C8C86, 1);
        if (!ready) {
            Draw.rect(x + 2, y + 2, inner, inner * (1 - f), Draw.argb(Draw.SOOT, .5f));
            if (f > .02f) Draw.rect(x + 2, line, inner, 1, Draw.argb(0xFBD873, .7f + .3f * Draw.pulse(12)));
            Draw.centered((int) (s.ult * 100) + "%", x + size / 2, y + size / 2 - 4, 1f, Draw.TALLOW, 1f);
        } else {
            // Light running along the rim.
            float run = now * 2.2f % (4 * inner);
            for (int i = 0; i < 2; i++, run = (run + 2 * inner) % (4 * inner)) glint(x + 2, y + 2, inner, run);
            if (shine > 0) Draw.rect(x + 3, y + 3, size - 6, size - 6, Draw.argb(0xFFF6DC, shine * .7f));
        }
        if (flash > 0) Draw.rect(x + 2, y + 2, inner, inner, Draw.argb(Draw.DANGER, flash * .55f));
        keyName(Keys.name(Keys.SKILLS[2]), x, y, size, ready);
    }

    private static void glint(float x, float y, float side, float at) {
        float l = side * .3f, t = at % side, room = Math.min(l, side - t);
        int c = 0xFFFFF3C4;
        switch ((int) (at / side)) {
            case 0: Draw.rect(x + t, y, room, 1, c); break;
            case 1: Draw.rect(x + side - 1, y + t, 1, room, c); break;
            case 2: Draw.rect(x + side - t - room, y + side - 1, room, 1, c); break;
            default: Draw.rect(x, y + side - t - room, 1, room, c);
        }
    }

    private static void keyName(String key, float x, float y, float size, boolean ready) {
        float k = Math.min(.9f, (size - 4) / Math.max(1, Draw.width(key, 1))), w = Draw.width(key, k);
        Draw.rect(x + size - w - 3, y + size - 8 * k - 1, w + 3, 8 * k + 1, Draw.argb(Draw.SOOT, .7f));
        Draw.text(key, x + size - 1 - w, y + size - 8 * k, k, ready ? Draw.BRASS : Draw.ASH, 1f);
    }

    private static String tenths(float ticks) {
        int t = (int) Math.ceil(ticks / 2);
        return t / 10 + "." + t % 10;
    }

    /** One segment per charge, under the health. */
    private static void dash(State s, float x, float y, float width) {
        if (s.dashMax <= 0) return;
        String key = Keys.name(Keys.DASH);
        float label = Math.min(28, Draw.width(key, .8f) + 5), total = width - label, seg = (total - 2 * (s.dashMax - 1)) / s.dashMax;
        float part = 1 - Draw.clamp((s.dashCd - ClientState.sinceState()) / s.dashCdMax, 0, 1);
        Draw.text(key, x + 1, y, .8f, s.dash > 0 ? Draw.BRASS : Draw.ASH, 1f);
        x += label;
        for (int i = 0; i < s.dashMax; i++, x += seg + 2) Draw.bar(x, y, seg, 6, i < s.dash ? 1 : i == s.dash ? part : 0, i < s.dash ? Draw.BRONZE_LIGHT : 0x6B5638);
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

    private static void title(int w, int h) {
        float age = ClientState.now() - ClientState.titleTick;
        // On its own the second line is a sentence, and needs as long as it takes to read.
        float end = ClientState.titleA.isEmpty() ? Math.max(64, 34 + 1.3f * ClientState.titleB.length()) : 64;
        if (age < 0 || age > end) return;
        float alpha = age < 6 ? age / 6 : age > end - 18 ? (end - age) / 18 : 1;
        float cx = w / 2f, y = h * .24f;
        // Between the edges of the map and its mirror image, so that nothing is written over it.
        float max = Math.max(w * .5f, w - 2 * (Draw.clamp(w * .17f, 58, 108) + 14));
        String a = ClientState.titleA, b = ClientState.titleB;
        if (!a.isEmpty()) {
            float wide = Math.min(max, Draw.titleWidth(a, 1.8f));
            Draw.titleFit(a, cx, y, max, 1.8f, ClientState.titleColor, alpha);
            Draw.rule(cx, y + 31, (wide * .8f + 60) * Math.min(1, .3f + age / 14), alpha);
            y += 43;
        }
        if (b.isEmpty()) return;
        float k = Math.max(1, Draw.fit(b, max, a.isEmpty() ? 1.6f : 1.15f));
        // Lines of about the same length, rather than one word left over.
        int lines = Draw.wrap(b, max + .5f, k).size();
        float wide = lines == 1 ? max : Math.min(max, Draw.width(b, k) / lines * 1.12f);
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

    private static void downed(State s, int w, int h) {
        float cx = w / 2f, y = h * .24f;
        Draw.rect(0, 0, w, h, 0x50300804);
        Draw.title("Down", cx, y, 1.8f, Draw.DANGER, .75f + .25f * Draw.pulse(20));
        y += 34;
        boolean helped = s.revive > 0;
        float left = Math.max(0, s.downTicks - ClientState.sinceState());
        Draw.centered(helped ? "Somebody is hauling you up" : "Gone in " + (int) Math.ceil(left / 20) + "s", cx, y, 1f, Draw.TALLOW, 1f);
        float bw = Math.min(150, w * .5f);
        Draw.bar(cx - bw / 2, y + 13, bw, 9, helped ? s.revive : left / 600, helped ? Draw.BRASS : Draw.DANGER);
    }

    private static void vignette(Minecraft mc, State s, int w, int h) {
        float f = mc.thePlayer.getHealth() / Math.max(1, mc.thePlayer.getMaxHealth()), now = ClientState.now();
        if (s.downed) f = 0;
        float blow = Draw.clamp(1 - (now - hurtAt) / 10, 0, 1) * Math.min(.35f, hurt / Math.max(1, lastMax) * 1.6f);
        float a = f >= .35f ? blow : Math.max(blow, (1 - f / .35f) * (.22f + .16f * Draw.pulse(24)) + .06f);
        if (a < .02f) return;
        int c = Draw.argb(0x8A1408, a), z = 0x8A1408;
        double ex = w * .16, ey = h * .2;
        Draw.gradient(0, 0, ex, h, c, z, z, c);
        Draw.gradient(w - ex, 0, ex, h, z, c, c, z);
        Draw.gradient(0, 0, w, ey, c, c, z, z);
        Draw.gradient(0, h - ey, w, ey, z, z, c, c);
    }

    /** Name, cooldown and text, for tooltips and class pages. */
    static void describe(List<String> out, PlayerClass c, int slot) {
        Ability a = c.abilities[slot];
        out.add(a.label);
        out.add(slot == 2 ? "Ultimate, charged by fighting" : "Skill, ready every " + Stat.trim(a.cooldown / 20f) + " seconds");
        out.add(a.text);
    }
}
