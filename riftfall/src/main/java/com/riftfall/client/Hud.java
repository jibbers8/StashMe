package com.riftfall.client;

import com.riftfall.client.ClientState.Member;
import com.riftfall.client.ClientState.State;
import com.riftfall.core.Ability;
import com.riftfall.core.Boon;
import com.riftfall.core.Patron;
import com.riftfall.core.PlayerClass;
import com.riftfall.core.Stat;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;

import java.util.Arrays;
import java.util.List;

/**
 * In-run overlay. Zones, so nothing collides with vanilla: run info and party top left (above chat), boss and
 * objective top centre, map and prompts top right, skills beside the hotbar, dash pips where the xp bar was, health
 * above them.
 */
final class Hud {
    private static final int CHAT_TOP = 122, PARTY_TOP = 45;
    private static final int HEALTH = 0xB04A38, SHIELD = 0x8FB9C4;
    private static final int[] HEARD = new int[Patron.values().length];
    private static final float[] DENIED = {-100, -100, -100};

    private static float shownUlt, shownHealth = 1, shownBoss = 1, ghostBoss = 1, lastFrame;
    private static String shownBossName;

    private Hud() {}

    static void reset() {
        shownUlt = 0;
        shownBossName = null;
    }

    /** Flash a slot red after pressing its key too early. */
    static void deny(int slot) {
        DENIED[slot] = ClientState.now();
    }

    static void draw(Minecraft mc, ScaledResolution res) {
        State s = ClientState.state;
        if (s == null || mc.gameSettings.hideGUI || mc.thePlayer == null) return;
        int w = res.getScaledWidth(), h = res.getScaledHeight();
        float now = ClientState.now(), dt = Draw.clamp(now - lastFrame, 0, 5);
        lastFrame = now;

        Draw.begin();
        vignette(mc, s, w, h);
        float mapSize = Draw.clamp(w * .17f, 58, 108);
        float sideWidth = Math.max(mapSize + 10, Math.min(130, w * .3f));
        float barWidth = Math.min(182, w - 2 * sideWidth - 12);
        float leftWidth = Math.min(130, (w - barWidth) / 2 - 12);
        if (!mc.gameSettings.showDebugInfo) {
            info(s, leftWidth);
            if (s.party.size() > 1) party(s, h, leftWidth);
            minimap(s, w, mapSize);
            top(s, w / 2f, barWidth, dt);
        }
        health(mc, w, h, dt);
        skills(s, w, h, dt);
        dash(s, w, h);
        if (s.downed) downed(s, w, h);
        else title(w, h);
        Draw.end();
    }

    // ---- corners

    private static void info(State s, float width) {
        boolean time = width >= 80;
        int[] boons = heard();
        boolean any = boons != null;
        int soot = Draw.argb(Draw.SOOT, .75f), clear = Draw.argb(Draw.SOOT, .1f);
        Draw.gradient(2, 2, width + 6, any ? 39 : 26, soot, clear, clear, soot);
        Draw.rect(2, 2, 1.5, any ? 39 : 26, 0xFF000000 | Draw.BRONZE);
        Draw.fitted(s.title, 7, 5, width - 4, 1f, Draw.TALLOW);
        Draw.item(Draw.stack("gold_nugget"), 6, 14, .7f);
        String gold = Integer.toString(s.gold);
        Draw.text(gold, 18, 16, Draw.BRASS);
        if (time) {
            StringBuilder b = new StringBuilder(Draw.time(s.time + (int) ClientState.sinceState()));
            if (s.heat > 0) b.append("  ").append(EnumChatFormatting.GOLD).append("Weight ").append(s.heat);
            float x = 18 + Draw.width(gold, 1) + 8;
            Draw.fitted(b.toString(), x, 16, width + 4 - x, 1f, Draw.ASH);
        }
        if (!any) return;
        float x = 6, each = Math.min(21, width / Patron.values().length);
        for (Patron p : Patron.values()) {
            int n = boons[p.ordinal()];
            if (n == 0) continue;
            Draw.crest(p, x, 27, 12, p.color, 1);
            Draw.text(Integer.toString(n), x + 12, 31, .7f, Draw.TALLOW, 1f);
            x += each;
        }
    }

    /** Boons held from each bell, or null before the first. A chord counts for both. */
    private static int[] heard() {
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

    /** Replaces the hearts, which run to several rows at the health a run reaches. */
    private static void health(Minecraft mc, int w, int h, float dt) {
        float hp = mc.thePlayer.getHealth(), max = Math.max(1, mc.thePlayer.getMaxHealth()), extra = mc.thePlayer.getAbsorptionAmount();
        float f = Draw.clamp(hp / max, 0, 1), x = w / 2f - 91, y = h - 42;
        // The pale part is what the last blow took.
        shownHealth = f > shownHealth ? f : Math.max(f, shownHealth - dt * .015f);
        Draw.bar(x, y, 182, 12, shownHealth, Draw.TALLOW);
        Draw.fill(x + 2, y + 2, 178 * f, 8, f < .3f ? Draw.mix(HEALTH, Draw.DANGER, Draw.pulse(16)) : HEALTH);
        if (extra > 0) Draw.fill(x + 2, y + 2, 178 * Math.min(1, extra / max), 3, SHIELD);
        String t = (int) Math.ceil(hp) + " / " + (int) Math.ceil(max) + (extra > 0 ? "  +" + (int) Math.ceil(extra) : "");
        Draw.centered(t, w / 2f, y + 2, 1f, Draw.TALLOW, 1f);
    }

    private static void party(State s, int h, float width) {
        int room = (Math.max(h / 2, h - CHAT_TOP) - PARTY_TOP) / 18;
        float bar = Math.min(90, width - 4);
        for (int i = 0; i < s.party.size() && i < room; i++) {
            Member m = s.party.get(i);
            float y = PARTY_TOP + i * 18, f = m.hp / m.max;
            Draw.rect(2, y - 2, bar + 9, 17, Draw.argb(Draw.SOOT, .55f));
            Draw.fitted(m.name, 6, y, m.downed ? bar - 32 : bar, 1f, m.downed ? Draw.ASH : Draw.TALLOW);
            if (m.downed) {
                Draw.right("DOWN", 6 + bar, y, 1f, Draw.pulse(20) > .5f ? Draw.DANGER : Draw.TALLOW);
                Draw.bar(6, y + 9.5, bar, 5, 0, Draw.DANGER);
                continue;
            }
            Draw.bar(6, y + 9.5, bar, 5, f, f > .3f ? HEALTH : Draw.DANGER);
            if (m.shield > 0) Draw.rect(7, y + 10.5, (bar - 2) * Math.min(1, m.shield / m.max), 1, 0xFF000000 | SHIELD);
        }
    }

    private static void minimap(State s, int w, float size) {
        float x = w - size - 5, y = 5;
        if (ClientState.map != null) {
            Draw.plate(x - 2, y - 2, size + 4, size + 4, false);
            RoomMap.draw(ClientState.map, s.room, x + 3, y + 3, size - 6, 11, -1, -1);
            y += size + 7;
        }
        if (s.pending <= 0) return;
        String key = "[" + Keys.name(Keys.REWARDS) + "]", text = s.pending == 1 ? "Reward" : s.pending + " rewards";
        float k = Draw.fit(key + " " + text, size + 24, 1f), tw = Draw.width(key + " " + text, k), px = w - tw - 11;
        Draw.plate(px - 6, y, tw + 12, 18, true);
        Draw.text(key, px, y + 9 - 4 * k, k, Draw.BRASS, 1f);
        Draw.text(text, px + Draw.width(key + " ", k), y + 9 - 4 * k, k, Draw.TALLOW, 1f);
    }

    // ---- top centre

    private static void top(State s, float cx, float width, float dt) {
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
            Draw.titleFit(comma < 0 ? s.bossName : s.bossName.substring(0, comma), cx, y - 2, width, .75f, worse ? Draw.mix(Draw.DANGER, Draw.TALLOW, .3f) : Draw.TALLOW, 1);
            y += 12;
            float x = cx - width / 2, in = width - 4;
            Draw.bar(x, y, width, 10, ghostBoss, Draw.TALLOW);
            Draw.fill(x + 2, y + 2, in * shownBoss, 6, worse ? Draw.DANGER : HEALTH);
            if (!worse) Draw.rect(cx - .5, y + 2, 1, 6, 0xFF000000 | Draw.BRASS);
            y += 13;
        } else shownBossName = null;
        if (s.objective.isEmpty()) return;
        Draw.fittedCentered(s.objective, cx, y, width, 1f, s.fight ? Draw.TALLOW : Draw.ASH);
        if (s.progress >= 0) {
            float bw = width * .6f;
            Draw.bar(cx - bw / 2, y + 11, bw, 4, s.progress, Draw.BRONZE_LIGHT);
        }
    }

    // ---- skills

    private static void skills(State s, int w, int h, float dt) {
        float x = w / 2f + 95, room = w - x - 3;
        // Three slots fit beside the hotbar down to the 320 pixel minimum.
        float size = Math.min(24, (room - 4) / 3), y = h - size - 1, now = ClientState.now();
        shownUlt += (s.ult - shownUlt) * Math.min(1, dt * .3f);
        for (int i = 0; i < 3; i++, x += size + 2) {
            Ability a = s.cls.abilities[i];
            boolean ult = i == 2;
            float left = ult ? 0 : ClientState.cooldown(i);
            boolean ready = ult ? s.ult >= 1 : left <= 0;
            float flash = Draw.clamp(1 - (now - DENIED[i]) / 8, 0, 1);
            Draw.plate(x, y, size, size, ready);
            if (flash > 0) Draw.rect(x + 2, y + 2, size - 4, size - 4, Draw.argb(Draw.DANGER, flash * .6f));
            float k = (size - 6) / 16;
            Icons.ability(a, x + 3, y + 3, k * 16);
            if (ult) {
                if (!ready) Draw.rect(x + 2, y + 2, size - 4, (size - 4) * (1 - Draw.clamp(shownUlt, 0, 1)), Draw.argb(Draw.SOOT, .75f));
                if (!ready) Draw.centered((int) (s.ult * 100) + "%", x + size / 2, y + size / 2 - 3, .7f, Draw.TALLOW, 1f);
            } else if (left > 0) {
                Draw.sweep(x + 2, y + 2, size - 4, left / Math.max(1, s.cdMax[i]), Draw.argb(Draw.SOOT, .75f));
                String t = left >= 100 ? Integer.toString((int) Math.ceil(left / 20)) : tenths(left);
                Draw.centered(t, x + size / 2, y + size / 2 - 4, .9f, Draw.TALLOW, 1f);
            }
            String key = Keys.name(Keys.SKILLS[i]);
            float kk = Math.min(.8f, (size - 3) / Math.max(1, Draw.width(key, 1)));
            Draw.text(key, x + size - 1 - Draw.width(key, kk), y + size - 8 * kk, kk, ready ? Draw.TALLOW : Draw.ASH, 1f);
        }
    }

    private static String tenths(float ticks) {
        int t = (int) Math.ceil(ticks / 2);
        return t / 10 + "." + t % 10;
    }

    /** One segment per charge, in the row the experience bar left empty. */
    private static void dash(State s, int w, int h) {
        if (s.dashMax <= 0) return;
        String key = Keys.name(Keys.DASH);
        float label = Math.min(24, Draw.width(key, .6f) + 4), x = w / 2f - 91, y = h - 28, total = 182 - label;
        float seg = (total - 2 * (s.dashMax - 1)) / s.dashMax;
        float part = 1 - Draw.clamp((s.dashCd - ClientState.sinceState()) / s.dashCdMax, 0, 1);
        Draw.text(key, x + 1, y - .5f, .6f, s.dash > 0 ? Draw.TALLOW : Draw.ASH, 1f);
        x += label;
        for (int i = 0; i < s.dashMax; i++, x += seg + 2) {
            Draw.rect(x, y, seg, 4, Draw.argb(Draw.SOOT, .8f));
            float f = i < s.dash ? 1 : i == s.dash ? part : 0;
            Draw.rect(x + 1, y + 1, (seg - 2) * f, 2, 0xFF000000 | (i < s.dash ? Draw.BRASS : Draw.BRONZE));
        }
    }

    // ---- centre and edges

    private static void title(int w, int h) {
        float age = ClientState.now() - ClientState.titleTick;
        if (age < 0 || age > 64) return;
        float alpha = age < 6 ? age / 6 : age > 46 ? 1 - (age - 46) / 18 : 1;
        float cx = w / 2f, y = h * .27f, max = w * .8f;
        String a = ClientState.titleA, b = ClientState.titleB;
        if (!a.isEmpty()) {
            float wide = Math.min(max, Draw.titleWidth(a, 1.8f));
            Draw.titleFit(a, cx, y, max, 1.8f, ClientState.titleColor, alpha);
            Draw.rule(cx, y + 31, (wide * .8f + 60) * Math.min(1, .3f + age / 14), alpha);
            y += 43;
        }
        if (b.isEmpty()) return;
        float k = Draw.fit(b, max, a.isEmpty() ? 1.6f : 1.15f);
        Draw.centered(b, cx, y, k, a.isEmpty() ? ClientState.titleColor : Draw.TALLOW, alpha);
    }

    private static void downed(State s, int w, int h) {
        float cx = w / 2f, y = h * .27f;
        Draw.rect(0, 0, w, h, 0x50300804);
        Draw.title("Down", cx, y, 1.8f, Draw.DANGER, .75f + .25f * Draw.pulse(20));
        y += 34;
        boolean helped = s.revive > 0;
        float left = Math.max(0, s.downTicks - ClientState.sinceState());
        Draw.centered(helped ? "Somebody is hauling you up" : "Gone in " + (int) Math.ceil(left / 20) + "s", cx, y, 1f, Draw.TALLOW, 1f);
        float bw = Math.min(150, w * .5f);
        // The full bleed-out length is not sent, so the bar is only meaningful while being revived.
        if (helped) Draw.bar(cx - bw / 2, y + 13, bw, 9, s.revive, Draw.BRASS);
    }

    private static void vignette(Minecraft mc, State s, int w, int h) {
        float f = mc.thePlayer.getHealth() / Math.max(1, mc.thePlayer.getMaxHealth());
        if (s.downed) f = 0;
        if (f >= .35f) return;
        float a = (1 - f / .35f) * (.35f + .2f * Draw.pulse(24)) + .08f;
        int c = Draw.argb(0x8A1408, a), z = 0x8A1408;
        double ex = w * .22, ey = h * .28;
        Draw.gradient(0, 0, ex, h, c, z, z, c);
        Draw.gradient(w - ex, 0, ex, h, z, c, c, z);
        Draw.gradient(0, 0, w, ey, c, c, z, z);
        Draw.gradient(0, h - ey, w, ey, z, z, c, c);
    }

    // ---- icons

    static ItemStack icon(Ability a) {
        switch (a) {
            case SHIELD_RUSH: return Draw.stack("iron_chestplate");
            case BULWARK: return Draw.stack("diamond_chestplate");
            case JUDGEMENT: return Draw.stack("golden_sword");
            case WHIRLWIND: return Draw.stack("iron_axe");
            case BLOOD_RAGE: return Draw.stack("redstone");
            case CATACLYSM: return Draw.stack("tnt");
            case VOLLEY: return Draw.stack("arrow");
            case VAULT: return Draw.stack("feather");
            case ARROW_STORM: return Draw.stack("bow");
            case SHADOWSTEP: return Draw.stack("ender_pearl");
            case SMOKE_VEIL: return Draw.stack("coal");
            case DEATH_BLOSSOM: return Draw.stack("red_flower");
            case FIREBALL: return Draw.stack("fire_charge");
            case FLASH_STEP: return Draw.stack("blaze_powder");
            case METEOR: return Draw.stack("magma_cream");
            case CHAIN_LIGHTNING: return Draw.stack("prismarine_shard");
            case HEALING_TOTEM: return Draw.stack("ghast_tear");
            case TEMPEST: return Draw.stack("nether_star");
            default: return Draw.stack("paper");
        }
    }

    /** Name, cooldown and text, for tooltips and class pages. */
    static void describe(List<String> out, PlayerClass c, int slot) {
        Ability a = c.abilities[slot];
        out.add(a.label);
        out.add(slot == 2 ? "Ultimate" : "Cooldown " + Stat.trim(a.cooldown / 20f) + "s");
        out.add(a.text);
    }
}
